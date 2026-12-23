package com.metroarxiv.app.ui.reader

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.InvertColors
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.pdf.viewer.fragment.PdfViewerFragment
import com.metroarxiv.app.MetroArxivApp
import com.metroarxiv.app.data.PaperEntity
import com.metroarxiv.app.data.ReadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class ReaderMode { HTML, PDF }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    arxivId: String,
    initialModeParam: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as MetroArxivApp }
    val paperDao = remember(app) { app.database.paperDao() }
    val fetcher = remember(app) { app.arxivFetcher }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val paper by paperDao.observePaper(arxivId).collectAsStateWithLifecycle(initialValue = null)
    val prefs = remember(app) { app.getSharedPreferences("metro_arxiv_prefs", Context.MODE_PRIVATE) }

    var fontZoom by remember { mutableIntStateOf(prefs.getInt("reader_font_zoom", 100).coerceIn(70, 180)) }
    var useSerif by remember { mutableStateOf(prefs.getBoolean("reader_use_serif", false)) }
    var invertPdf by remember { mutableStateOf(prefs.getBoolean("reader_invert_pdf", false)) }
    var isDownloading by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var selectedMode by remember(initialModeParam) {
        mutableStateOf(
            when (initialModeParam?.lowercase()) {
                "pdf" -> ReaderMode.PDF
                "html" -> ReaderMode.HTML
                else -> null
            }
        )
    }

    val hasHtml = paper?.localHtmlPath?.let { File(it).exists() } == true
    val hasPdf = paper?.localPdfPath?.let { File(it).exists() } == true

    val activeMode = when {
        selectedMode == ReaderMode.PDF && hasPdf -> ReaderMode.PDF
        selectedMode == ReaderMode.HTML && hasHtml -> ReaderMode.HTML
        hasHtml -> ReaderMode.HTML
        hasPdf -> ReaderMode.PDF
        else -> null
    }

    fun persistHtmlProgress(position: Int) {
        scope.launch {
            paperDao.updateReadingProgress(
                arxivId = arxivId,
                position = position,
                readState = if (position > 0) ReadState.READING else ReadState.UNREAD
            )
        }
    }

    fun persistPdfProgress(page: Int) {
        scope.launch {
            paperDao.updatePdfProgress(
                arxivId = arxivId,
                page = page,
                readState = if (page > 0) ReadState.READING else ReadState.UNREAD
            )
        }
    }

    fun download(preferPdfOnly: Boolean) {
        if (isDownloading) return
        scope.launch {
            isDownloading = true
            try {
                val result = fetcher.downloadPaper(arxivId, preferPdfOnly = preferPdfOnly)
                if (preferPdfOnly && result.localPdfPath != null) {
                    selectedMode = ReaderMode.PDF
                }
                snackbarHostState.showSnackbar("Downloaded for offline reading")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Download failed: ${e.message ?: "Error"}")
            } finally {
                isDownloading = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = paper?.title ?: arxivId,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    if (hasHtml && hasPdf) {
                        TextButton(
                            onClick = {
                                selectedMode = if (activeMode == ReaderMode.HTML) {
                                    ReaderMode.PDF
                                } else {
                                    ReaderMode.HTML
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text(
                                text = if (activeMode == ReaderMode.HTML) "PDF" else "HTML",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    paper?.let { currentPaper ->
                        val isSeen = currentPaper.readState == ReadState.READ
                        IconButton(
                            onClick = {
                                scope.launch {
                                    paperDao.updateSaved(currentPaper.arxivId, !currentPaper.isSaved)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (currentPaper.isSaved) {
                                    Icons.Filled.Bookmark
                                } else {
                                    Icons.Outlined.BookmarkBorder
                                },
                                contentDescription = if (currentPaper.isSaved) {
                                    "Remove from Watch later"
                                } else {
                                    "Save for Watch later"
                                },
                                tint = if (currentPaper.isSaved) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Reader options"
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                if (activeMode == ReaderMode.HTML || activeMode == null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        TextButton(
                                            onClick = {
                                                val next = (fontZoom - 10).coerceAtLeast(70)
                                                fontZoom = next
                                                prefs.edit().putInt("reader_font_zoom", next).apply()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Text("A−")
                                        }
                                        Text(
                                            text = "$fontZoom%",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        TextButton(
                                            onClick = {
                                                val next = (fontZoom + 10).coerceAtMost(180)
                                                fontZoom = next
                                                prefs.edit().putInt("reader_font_zoom", next).apply()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Text("A+")
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (useSerif) "Font: Serif (tap for Sans)" else "Font: Sans (tap for Serif)",
                                                fontFamily = if (useSerif) FontFamily.Serif else FontFamily.SansSerif
                                            )
                                        },
                                        onClick = {
                                            val next = !useSerif
                                            useSerif = next
                                            prefs.edit().putBoolean("reader_use_serif", next).apply()
                                        }
                                    )
                                    HorizontalDivider()
                                }

                                if (activeMode == ReaderMode.PDF) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(if (invertPdf) "Normal PDF colors" else "Invert PDF colors")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.InvertColors,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            val next = !invertPdf
                                            invertPdf = next
                                            prefs.edit().putBoolean("reader_invert_pdf", next).apply()
                                            showMenu = false
                                        }
                                    )
                                    HorizontalDivider()
                                }

                                DropdownMenuItem(
                                    text = { Text(if (isSeen) "Restore to Feed" else "Mark as seen") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Done,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        scope.launch {
                                            val next = if (isSeen) ReadState.UNREAD else ReadState.READ
                                            paperDao.updateReadState(currentPaper.arxivId, next)
                                            snackbarHostState.showSnackbar(
                                                if (next == ReadState.READ) {
                                                    "Marked as seen (moved to History)"
                                                } else {
                                                    "Restored to Feed"
                                                }
                                            )
                                        }
                                    }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Text(if (currentPaper.personalNote.isBlank()) "Add note" else "Edit note")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.EditNote,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        noteDraft = currentPaper.personalNote
                                        showNoteDialog = true
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("Share paper") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        val shareText = buildString {
                                            append(currentPaper.title)
                                            append("\nhttps://arxiv.org/abs/")
                                            append(currentPaper.arxivId)
                                            if (currentPaper.personalNote.isNotBlank()) {
                                                append("\n\nNote: ")
                                                append(currentPaper.personalNote)
                                            }
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, currentPaper.title)
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share paper"))
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val currentPaper = paper
            when {
                currentPaper == null -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                activeMode == ReaderMode.HTML && currentPaper.localHtmlPath != null -> {
                    OfflineHtmlReader(
                        file = File(currentPaper.localHtmlPath),
                        initialScrollY = currentPaper.scrollPosition,
                        textZoom = fontZoom,
                        useSerif = useSerif,
                        bgColor = MaterialTheme.colorScheme.background,
                        textColor = MaterialTheme.colorScheme.onBackground,
                        accentColor = MaterialTheme.colorScheme.primary,
                        surfaceColor = MaterialTheme.colorScheme.surfaceVariant,
                        onScrollChanged = { y -> persistHtmlProgress(y) }
                    )
                }

                activeMode == ReaderMode.PDF && currentPaper.localPdfPath != null -> {
                    val pdfFile = File(currentPaper.localPdfPath)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        JetpackPdfViewer(
                            context = context,
                            pdfFile = pdfFile,
                            fragmentTag = "pdf_${currentPaper.arxivId.replace("/", "_")}",
                            invertColors = invertPdf,
                            onPageOpened = { page ->
                                if (page >= 0) persistPdfProgress(page)
                            }
                        )
                    } else {
                        LegacyPdfRendererViewer(
                            pdfFile = pdfFile,
                            initialPage = currentPaper.pdfScrollPage,
                            onPageChanged = { page -> persistPdfProgress(page) }
                        )
                    }
                }

                else -> {
                    AbstractFallbackView(
                        paper = currentPaper,
                        fontZoom = fontZoom,
                        useSerif = useSerif,
                        isDownloading = isDownloading,
                        onDownload = { download(preferPdfOnly = false) },
                        onDownloadPdf = { download(preferPdfOnly = true) }
                    )
                }
            }
        }
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Personal note") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("Add your thoughts, key takeaways, or follow-ups…") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = noteDraft.trim()
                        scope.launch {
                            paperDao.updateNote(arxivId, trimmed)
                            snackbarHostState.showSnackbar(
                                if (trimmed.isEmpty()) "Note cleared" else "Note saved"
                            )
                        }
                        showNoteDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun Color.toCssHex(): String {
    val argb = toArgb()
    return String.format("#%06X", 0xFFFFFF and argb)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfflineHtmlReader(
    file: File,
    initialScrollY: Int,
    textZoom: Int,
    useSerif: Boolean,
    bgColor: Color,
    textColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    onScrollChanged: (Int) -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val bgHex = bgColor.toCssHex()
    val fgHex = textColor.toCssHex()
    val accentHex = accentColor.toCssHex()
    val surfaceHex = surfaceColor.toCssHex()
    val fontFamilyCss = if (useSerif) "Georgia, serif" else "system-ui, -apple-system, sans-serif"

    val themedHtml by produceState<String?>(
        initialValue = null,
        file,
        bgHex,
        fgHex,
        accentHex,
        surfaceHex,
        fontFamilyCss
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                val raw = file.readText()
                val injectedStyle = """
                    <style id="metro-arxiv-theme">
                      html, body, main, article, .ltx_page_main, .ltx_page_content {
                        background-color: $bgHex !important;
                        color: $fgHex !important;
                        font-family: $fontFamilyCss !important;
                        line-height: 1.55 !important;
                      }
                      h1, h2, h3, h4, h5, h6, p, li, span, td, th, figcaption, div {
                        color: $fgHex !important;
                      }
                      a, a * {
                        color: $accentHex !important;
                      }
                      pre, code, blockquote, table, .ltx_framed, .ltx_note {
                        background-color: $surfaceHex !important;
                        color: $fgHex !important;
                      }
                      table {
                        border-collapse: collapse !important;
                        width: 100% !important;
                        display: block !important;
                        overflow-x: auto !important;
                      }
                      th, td {
                        padding: 6px 8px !important;
                        border-bottom: 1px solid rgba(128,128,128,0.28) !important;
                      }
                    </style>
                """.trimIndent()
                val headEnd = raw.indexOf("</head>", ignoreCase = true)
                if (headEnd >= 0) {
                    raw.substring(0, headEnd) + injectedStyle + raw.substring(headEnd)
                } else {
                    injectedStyle + raw
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { webView ->
                onScrollChanged(webView.scrollY)
                webView.destroy()
            }
        }
    }

    val htmlContent = themedHtml
    if (htmlContent == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(bgColor.toArgb())
                settings.apply {
                    allowFileAccess = true
                    allowContentAccess = false
                    blockNetworkLoads = true
                    javaScriptEnabled = false
                    builtInZoomControls = true
                    displayZoomControls = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    this.textZoom = textZoom
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        return true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (initialScrollY > 0) {
                            view?.postDelayed({ view.scrollTo(0, initialScrollY) }, 120L)
                        }
                    }
                }
                setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                    if (kotlin.math.abs(scrollY - oldScrollY) > 120) {
                        onScrollChanged(scrollY)
                    }
                }
                loadDataWithBaseURL(
                    Uri.fromFile(file).toString(),
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        },
        update = { webView ->
            webView.settings.textZoom = textZoom
            webView.setBackgroundColor(bgColor.toArgb())
        }
    )
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun JetpackPdfViewer(
    context: Context,
    pdfFile: File,
    fragmentTag: String,
    invertColors: Boolean,
    onPageOpened: (Int) -> Unit
) {
    val activity = context as? FragmentActivity
    if (activity == null) {
        LegacyPdfRendererViewer(pdfFile = pdfFile, initialPage = 0, onPageChanged = onPageOpened)
        return
    }

    val containerId = remember(fragmentTag) { View.generateViewId() }
    val contentUri = remember(pdfFile) {
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
    }

    val invertPaint = remember {
        Paint().apply {
            colorFilter = ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    LaunchedEffect(contentUri) {
        onPageOpened(1)
    }

    DisposableEffect(activity, fragmentTag) {
        onDispose {
            val fm = activity.supportFragmentManager
            val existing = fm.findFragmentByTag(fragmentTag)
            if (existing != null && !activity.isChangingConfigurations && !fm.isStateSaved) {
                fm.beginTransaction()
                    .remove(existing)
                    .commitAllowingStateLoss()
            }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            FragmentContainerView(ctx).apply {
                id = containerId
            }
        },
        update = { container ->
            container.setLayerType(
                if (invertColors) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE,
                if (invertColors) invertPaint else null
            )
            val fm = activity.supportFragmentManager
            val existing = fm.findFragmentByTag(fragmentTag) as? PdfViewerFragment
            if (existing == null) {
                val fragment = PdfViewerFragment().apply {
                    documentUri = contentUri
                }
                fm.beginTransaction()
                    .replace(container.id, fragment, fragmentTag)
                    .commitAllowingStateLoss()
            } else if (existing.documentUri != contentUri) {
                existing.documentUri = contentUri
            }
        }
    )
}

@OptIn(FlowPreview::class)
@Composable
private fun LegacyPdfRendererViewer(
    pdfFile: File,
    initialPage: Int,
    onPageChanged: (Int) -> Unit
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage.coerceAtLeast(0))

    val rendererHolder = remember(pdfFile) {
        try {
            val descriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(descriptor)
            descriptor to renderer
        } catch (_: Exception) {
            null
        }
    }

    DisposableEffect(rendererHolder) {
        onDispose {
            rendererHolder?.second?.close()
            rendererHolder?.first?.close()
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .debounce(400)
            .collect { page -> onPageChanged(page) }
    }

    if (rendererHolder == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Unable to open cached PDF file.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val renderer = rendererHolder.second
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(renderer.pageCount) { index ->
            val bitmap by produceState<Bitmap?>(initialValue = null, index, renderer) {
                value = withContext(Dispatchers.IO) {
                    synchronized(renderer) {
                        renderer.openPage(index).use { page ->
                            val scale = 2
                            val bmp = Bitmap.createBitmap(
                                page.width * scale,
                                page.height * scale,
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(
                                bmp,
                                null,
                                null,
                                PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                            )
                            bmp
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                val rendered = bitmap
                if (rendered != null) {
                    Image(
                        bitmap = rendered.asImageBitmap(),
                        contentDescription = "Page ${index + 1}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(rendered.width.toFloat() / rendered.height.toFloat()),
                        contentScale = ContentScale.FillWidth
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AbstractFallbackView(
    paper: PaperEntity,
    fontZoom: Int,
    useSerif: Boolean,
    isDownloading: Boolean,
    onDownload: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    val scale = fontZoom / 100f
    val fontFamily = if (useSerif) FontFamily.Serif else FontFamily.SansSerif
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = paper.title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = fontFamily,
                fontSize = MaterialTheme.typography.headlineSmall.fontSize * scale,
                lineHeight = MaterialTheme.typography.headlineSmall.lineHeight * scale
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = paper.authors,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = MaterialTheme.typography.bodyMedium.fontSize * scale,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * scale
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${paper.publishedDate} · ${paper.categories}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = paper.abstract,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = fontFamily,
                fontSize = MaterialTheme.typography.bodyMedium.fontSize * scale,
                lineHeight = MaterialTheme.typography.bodyMedium.fontSize * scale * 1.55f
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onDownload,
                enabled = !isDownloading
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Downloading…")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download Paper")
                }
            }
            OutlinedButton(
                onClick = onDownloadPdf,
                enabled = !isDownloading
            ) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF Only")
            }
        }
    }
}
