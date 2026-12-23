package com.metroarxiv.app.ui.feed

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.metroarxiv.app.data.PaperEntity
import com.metroarxiv.app.data.Reaction
import com.metroarxiv.app.data.ReadState
import com.metroarxiv.app.ui.theme.AppTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SUGGESTED_CATEGORIES = listOf("cs.CL", "cs.CV", "cs.RO", "cs.CR", "cs.NE", "stat.ML", "math.OC")
private val BOTTOM_BAR_FILTERS = listOf(FeedFilter.ALL, FeedFilter.SAVED, FeedFilter.LIKED, FeedFilter.DISLIKED)

private data class CardTextStyles(
    val title: TextStyle,
    val authors: TextStyle,
    val meta: TextStyle,
    val body: TextStyle,
    val chip: TextStyle
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedScreen(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onOpenPaper: (arxivId: String, mode: String?) -> Unit,
    viewModel: FeedViewModel = viewModel()
) {
    val papers by viewModel.papers.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cardTextScale by viewModel.cardTextScale.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val downloadingIds by viewModel.downloadingIds.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val lastSyncedAtMs by viewModel.lastSyncedAtMs.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val seenUndoEvent by viewModel.seenUndoEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 4 }
    }

    var notePaper by remember { mutableStateOf<PaperEntity?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var customCategoryDraft by remember { mutableStateOf("") }
    var showTextSizeMenu by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }

    // Pure GPU translation state (0f = visible, -topBarHeightPx / +bottomBarHeightPx = hidden).
    // Updating graphicsLayer translationY avoids any LazyColumn relayout during scroll.
    var topBarHeightPx by remember { mutableFloatStateOf(with(density) { 108.dp.toPx() }) }
    var bottomBarHeightPx by remember { mutableFloatStateOf(with(density) { 80.dp.toPx() }) }
    var barsHidden by remember { mutableStateOf(false) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < -16f && !showTextSizeMenu && !barsHidden) {
                    barsHidden = true
                } else if (dy > 16f && barsHidden) {
                    barsHidden = false
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(selectedFilter, selectedCategory) {
        barsHidden = false
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val typography = MaterialTheme.typography
    val cardStyles = remember(cardTextScale, typography) {
        CardTextStyles(
            title = typography.titleMedium.scaled(cardTextScale),
            authors = typography.bodySmall.scaled(cardTextScale).copy(fontWeight = FontWeight.Medium),
            meta = typography.bodySmall.scaled(cardTextScale),
            body = typography.bodyMedium.copy(
                fontSize = typography.bodyMedium.fontSize * cardTextScale,
                lineHeight = typography.bodyMedium.fontSize * cardTextScale * 1.5f
            ),
            chip = typography.labelMedium.scaled(cardTextScale)
        )
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(seenUndoEvent) {
        seenUndoEvent?.let { event ->
            val result = snackbarHostState.showSnackbar(
                message = "Marked ${event.arxivId} as seen",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoMarkAsSeen(event)
            } else {
                viewModel.clearSeenUndoEvent()
            }
        }
    }

    val availableCategories = remember(papers, selectedCategory) {
        val discovered = papers.flatMap { it.categoryList }.toSortedSet()
        buildList {
            add("All")
            add("cs.AI")
            add("cs.LG")
            if (selectedCategory != "All" && selectedCategory != "cs.AI" && selectedCategory != "cs.LG") {
                add(selectedCategory)
            }
            discovered
                .filter { it != "cs.AI" && it != "cs.LG" && it != selectedCategory }
                .forEach(::add)
        }
    }

    val savedCount = remember(papers) { papers.count { it.isSaved } }
    val likedCount = remember(papers) { papers.count { it.reaction == Reaction.LIKE } }
    val dislikedCount = remember(papers) { papers.count { it.reaction == Reaction.DISLIKE } }

    val filteredPapers = remember(papers, selectedCategory, selectedFilter, searchQuery) {
        val needle = searchQuery.trim().lowercase()
        papers.filter { paper ->
            val categoryMatch = selectedFilter != FeedFilter.ALL ||
                selectedCategory == "All" ||
                selectedCategory in paper.categoryList
            val filterMatch = when (selectedFilter) {
                FeedFilter.ALL -> paper.readState != ReadState.READ
                FeedFilter.SAVED -> paper.isSaved
                FeedFilter.LIKED -> paper.reaction == Reaction.LIKE
                FeedFilter.DISLIKED -> paper.reaction == Reaction.DISLIKE
                FeedFilter.HISTORY -> paper.readState == ReadState.READ
            }
            val searchMatch = needle.isEmpty() ||
                paper.title.lowercase().contains(needle) ||
                paper.authors.lowercase().contains(needle) ||
                paper.abstract.lowercase().contains(needle) ||
                paper.categories.lowercase().contains(needle) ||
                paper.arxivId.lowercase().contains(needle) ||
                paper.personalNote.lowercase().contains(needle)
            categoryMatch && filterMatch && searchMatch
        }
    }

    val shouldHideBars = barsHidden && filteredPapers.isNotEmpty() && !showTextSizeMenu && !isSearchActive
    val topBarOffset by animateFloatAsState(
        targetValue = if (shouldHideBars) -topBarHeightPx else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "topBarOffset"
    )
    val bottomBarOffset by animateFloatAsState(
        targetValue = if (shouldHideBars) bottomBarHeightPx else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "bottomBarOffset"
    )

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listTopPadding = with(density) { topBarHeightPx.toDp() } + 8.dp
    val listBottomPadding = with(density) { bottomBarHeightPx.toDp() } + 12.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(nestedScrollConnection)
    ) {
        // Full-bleed list canvas: never re-measured when bars hide/show.
        if (filteredPapers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = listTopPadding, bottom = listBottomPadding, start = 32.dp, end = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val emptyIcon = when {
                        searchQuery.isNotBlank() -> Icons.Outlined.SearchOff
                        selectedFilter == FeedFilter.SAVED -> Icons.Outlined.BookmarkBorder
                        selectedFilter == FeedFilter.LIKED -> Icons.Outlined.ThumbUp
                        selectedFilter == FeedFilter.DISLIKED -> Icons.Outlined.ThumbDown
                        selectedFilter == FeedFilter.HISTORY -> Icons.Outlined.History
                        else -> Icons.Outlined.CheckCircle
                    }
                    Icon(
                        imageVector = emptyIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val emptyTitle = when {
                        papers.isEmpty() -> "No papers cached yet"
                        selectedFilter == FeedFilter.SAVED -> "Nothing saved yet"
                        selectedFilter == FeedFilter.LIKED -> "No liked papers yet"
                        selectedFilter == FeedFilter.DISLIKED -> "No disliked papers"
                        selectedFilter == FeedFilter.HISTORY -> "No seen papers yet"
                        else -> "All caught up in $selectedCategory"
                    }
                    val emptyBody = when {
                        papers.isEmpty() -> "Tap the sync button above to fetch the latest cs.AI and cs.LG papers."
                        selectedFilter == FeedFilter.HISTORY -> "Papers you mark as seen appear here and are never deleted."
                        selectedFilter != FeedFilter.ALL -> "Use the bookmark, like, or dislike icon on any card."
                        else -> "Tap below to fetch the latest papers for $selectedCategory from arXiv."
                    }
                    Text(
                        text = emptyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = emptyBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (searchQuery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Text("Clear search")
                        }
                    } else if (selectedFilter == FeedFilter.ALL) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = viewModel::syncNow,
                            enabled = !isSyncing
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (selectedCategory == "All") "Sync Now" else "Fetch $selectedCategory"
                            )
                        }
                    }
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isSyncing,
                onRefresh = viewModel::syncNow,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = listTopPadding,
                        bottom = listBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredPapers,
                        key = { it.arxivId },
                        contentType = { "paper" }
                    ) { paper ->
                        val isSeen = paper.readState == ReadState.READ
                        SwipeablePaperCard(
                            paper = paper,
                            styles = cardStyles,
                            isDownloading = paper.arxivId in downloadingIds,
                            downloadPercent = downloadProgress[paper.arxivId],
                            allowSwipeToSeen = selectedFilter == FeedFilter.ALL && !isSeen,
                            onRead = { mode -> onOpenPaper(paper.arxivId, mode) },
                            onDownload = { viewModel.downloadPaper(paper.arxivId) },
                            onDownloadPdf = {
                                viewModel.downloadPaper(paper.arxivId, preferPdfOnly = true)
                            },
                            onDownloadHtml = {
                                viewModel.downloadPaper(paper.arxivId, preferHtmlOnly = true)
                            },
                            onDeleteCache = { viewModel.deleteCachedFiles(paper) },
                            onShare = {
                                val text = buildString {
                                    append(paper.title)
                                    append("\nhttps://arxiv.org/abs/")
                                    append(paper.arxivId)
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, paper.title)
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share paper"))
                            },
                            onCopyId = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("arXiv ID", paper.arxivId))
                            },
                            onToggleSaved = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleSaved(paper)
                            },
                            onLike = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleReaction(paper, Reaction.LIKE)
                            },
                            onDislike = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleReaction(paper, Reaction.DISLIKE)
                            },
                            onEditNote = {
                                noteDraft = paper.personalNote
                                notePaper = paper
                            },
                            onToggleSeen = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isSeen) {
                                    viewModel.restoreToFeed(paper)
                                } else {
                                    viewModel.markAsSeen(paper)
                                }
                            }
                        )
                    }

                    if (selectedFilter == FeedFilter.ALL) {
                        item(key = "load_more_footer", contentType = "footer") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::loadMorePapers,
                                    enabled = !isLoadingMore && !isSyncing
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Loading more…")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (selectedCategory == "All") {
                                                "Load 30 more papers"
                                            } else {
                                                "Load 30 more in $selectedCategory"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Solid status bar backing so cards never bleed behind clock/battery icons when header slides away.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarTop)
                .background(MaterialTheme.colorScheme.surface)
                .align(Alignment.TopCenter)
        )

        // GPU-translated Top bar + Category row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .graphicsLayer { translationY = topBarOffset }
                .onSizeChanged { size ->
                    if (size.height > 0 && topBarHeightPx != size.height.toFloat()) {
                        topBarHeightPx = size.height.toFloat()
                    }
                }
                .background(MaterialTheme.colorScheme.surface)
        ) {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("Search title, author, note…") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (selectedFilter) {
                                    FeedFilter.ALL -> "MetroArxiv"
                                    FeedFilter.SAVED -> "Watch later"
                                    FeedFilter.LIKED -> "Liked"
                                    FeedFilter.DISLIKED -> "Disliked"
                                    FeedFilter.HISTORY -> "History"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${filteredPapers.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    if (isSearchActive) {
                        IconButton(
                            onClick = {
                                viewModel.updateSearchQuery("")
                                isSearchActive = false
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close search"
                            )
                        }
                    } else {
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search papers",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.selectFilter(
                                    if (selectedFilter == FeedFilter.HISTORY) FeedFilter.ALL else FeedFilter.HISTORY
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = if (selectedFilter == FeedFilter.HISTORY) {
                                    "Back to Feed"
                                } else {
                                    "Seen history"
                                },
                                tint = if (selectedFilter == FeedFilter.HISTORY) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        Box {
                            IconButton(onClick = { showTextSizeMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.FormatSize,
                                    contentDescription = "Appearance",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = showTextSizeMenu,
                                onDismissRequest = { showTextSizeMenu = false }
                            ) {
                                AppearanceMenuContent(
                                    scale = cardTextScale,
                                    currentTheme = currentTheme,
                                    lastSyncedAtMs = lastSyncedAtMs,
                                    onSelectTheme = onSelectTheme,
                                    onDecrease = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.decreaseTextSize()
                                    },
                                    onIncrease = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.increaseTextSize()
                                    },
                                    onReset = viewModel::resetTextSize
                                )
                            }
                        }

                        IconButton(
                            onClick = viewModel::syncNow,
                            enabled = !isSyncing && !isLoadingMore
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Sync,
                                    contentDescription = if (selectedCategory == "All") {
                                        "Sync latest papers"
                                    } else {
                                        "Sync latest in $selectedCategory"
                                    },
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            )

            if (selectedFilter == FeedFilter.ALL) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(availableCategories, key = { it }) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { viewModel.selectCategory(category) },
                            label = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.height(32.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    item(key = "add_category") {
                        AssistChip(
                            onClick = {
                                customCategoryDraft = ""
                                showAddCategoryDialog = true
                            },
                            label = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Fetch another category",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        }

        // GPU-translated Bottom NavigationBar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .graphicsLayer { translationY = bottomBarOffset }
                .onSizeChanged { size ->
                    if (size.height > 0 && bottomBarHeightPx != size.height.toFloat()) {
                        bottomBarHeightPx = size.height.toFloat()
                    }
                }
        ) {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                BOTTOM_BAR_FILTERS.forEach { filter ->
                    val selected = selectedFilter == filter
                    val count = when (filter) {
                        FeedFilter.ALL, FeedFilter.HISTORY -> 0
                        FeedFilter.SAVED -> savedCount
                        FeedFilter.LIKED -> likedCount
                        FeedFilter.DISLIKED -> dislikedCount
                    }
                    val icon = when (filter) {
                        FeedFilter.ALL, FeedFilter.HISTORY -> if (selected) Icons.AutoMirrored.Filled.Article else Icons.AutoMirrored.Outlined.Article
                        FeedFilter.SAVED -> if (selected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
                        FeedFilter.LIKED -> if (selected) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp
                        FeedFilter.DISLIKED -> if (selected) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown
                    }
                    val label = when (filter) {
                        FeedFilter.ALL -> "Feed"
                        FeedFilter.SAVED -> "Saved"
                        FeedFilter.LIKED -> "Liked"
                        FeedFilter.DISLIKED -> "Disliked"
                        FeedFilter.HISTORY -> "History"
                    }

                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectFilter(filter) },
                        icon = {
                            if (count > 0) {
                                BadgedBox(badge = { Badge { Text("$count") } }) {
                                    Icon(imageVector = icon, contentDescription = label)
                                }
                            } else {
                                Icon(imageVector = icon, contentDescription = label)
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Scroll-to-top floating pill (appears only when deep in the feed)
        AnimatedVisibility(
            visible = showScrollToTop && filteredPapers.isNotEmpty(),
            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
            exit = fadeOut(tween(150)) + scaleOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = if (shouldHideBars) {
                        navBarBottom + 16.dp
                    } else {
                        with(density) { bottomBarHeightPx.toDp() } + 12.dp
                    }
                )
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "Scroll to top"
                )
            }
        }

        // Snackbar positioned cleanly above nav bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (shouldHideBars) navBarBottom + 8.dp else with(density) { bottomBarHeightPx.toDp() } + 4.dp)
        )
    }

    notePaper?.let { target ->
        AlertDialog(
            onDismissRequest = { notePaper = null },
            title = {
                Text(
                    text = "Note · ${target.arxivId}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        placeholder = { Text("Add your thoughts, key takeaways, or follow-ups…") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveNote(target.arxivId, noteDraft)
                        notePaper = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { notePaper = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Fetch arXiv category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = customCategoryDraft,
                        onValueChange = { customCategoryDraft = it },
                        label = { Text("Category code") },
                        placeholder = { Text("e.g. cs.CL, cs.CV, stat.ML") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Quick picks:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUGGESTED_CATEGORIES.forEach { cat ->
                            AssistChip(
                                onClick = {
                                    viewModel.fetchCategory(cat)
                                    showAddCategoryDialog = false
                                },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = customCategoryDraft.trim().isNotEmpty(),
                    onClick = {
                        viewModel.fetchCategory(customCategoryDraft)
                        showAddCategoryDialog = false
                    }
                ) {
                    Text("Fetch")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun formatRelativeSyncTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Not synced yet"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Synced just now"
        diffSec < 3600L -> "Synced ${diffSec / 60L}m ago"
        diffSec < 86_400L -> "Synced ${diffSec / 3600L}h ago"
        else -> "Synced ${diffSec / 86_400L}d ago"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceMenuContent(
    scale: Float,
    currentTheme: AppTheme,
    lastSyncedAtMs: Long,
    onSelectTheme: (AppTheme) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onReset: () -> Unit
) {
    val canDecrease = scale > FeedViewModel.MIN_TEXT_SCALE + 0.001f
    val canIncrease = scale < FeedViewModel.MAX_TEXT_SCALE - 0.001f
    val percent = (scale * 100f).roundToInt()

    Column(
        modifier = Modifier
            .width(232.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Card text size",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(36.dp)
                        .clickable(enabled = canDecrease, onClick = onDecrease)
                        .padding(horizontal = 14.dp)
                        .semantics { contentDescription = "Decrease card text size" }
                ) {
                    Text(
                        text = "A−",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (canDecrease) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        }
                    )
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clickable(onClick = onReset)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .semantics { contentDescription = "Reset card text size to 100%" }
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(36.dp)
                        .clickable(enabled = canIncrease, onClick = onIncrease)
                        .padding(horizontal = 14.dp)
                        .semantics { contentDescription = "Increase card text size" }
                ) {
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (canIncrease) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        Text(
            text = "Theme",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AppTheme.entries.forEach { theme ->
                val selected = theme == currentTheme
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(56.dp)
                        .clickable { onSelectTheme(theme) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(theme.swatchColor)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(theme.swatchAccent)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = theme.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        Text(
            text = formatRelativeSyncTime(lastSyncedAtMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun TextStyle.scaled(factor: Float): TextStyle = copy(
    fontSize = fontSize * factor,
    lineHeight = lineHeight * factor
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeablePaperCard(
    paper: PaperEntity,
    styles: CardTextStyles,
    isDownloading: Boolean,
    downloadPercent: Int?,
    allowSwipeToSeen: Boolean,
    onRead: (mode: String?) -> Unit,
    onDownload: () -> Unit,
    onDownloadPdf: () -> Unit,
    onDownloadHtml: () -> Unit,
    onDeleteCache: () -> Unit,
    onShare: () -> Unit,
    onCopyId: () -> Unit,
    onToggleSaved: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onEditNote: () -> Unit,
    onToggleSeen: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleSaved()
                    false // snap card back cleanly after toggling Watch later
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (allowSwipeToSeen) {
                        onToggleSeen()
                        true
                    } else {
                        false
                    }
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
        positionalThreshold = { it * 0.35f }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = allowSwipeToSeen,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.secondaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.primaryContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                SwipeToDismissBoxValue.Settled -> Alignment.Center
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (paper.isSaved) Icons.Outlined.BookmarkBorder else Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (paper.isSaved) "Unsave" else "Watch later",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Seen",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                imageVector = Icons.Outlined.Done,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            }
        },
        content = {
            PaperCard(
                paper = paper,
                styles = styles,
                isDownloading = isDownloading,
                downloadPercent = downloadPercent,
                onRead = onRead,
                onDownload = onDownload,
                onDownloadPdf = onDownloadPdf,
                onDownloadHtml = onDownloadHtml,
                onDeleteCache = onDeleteCache,
                onShare = onShare,
                onCopyId = onCopyId,
                onToggleSaved = onToggleSaved,
                onLike = onLike,
                onDislike = onDislike,
                onEditNote = onEditNote,
                onToggleSeen = onToggleSeen
            )
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaperCard(
    paper: PaperEntity,
    styles: CardTextStyles,
    isDownloading: Boolean,
    downloadPercent: Int?,
    onRead: (mode: String?) -> Unit,
    onDownload: () -> Unit,
    onDownloadPdf: () -> Unit,
    onDownloadHtml: () -> Unit,
    onDeleteCache: () -> Unit,
    onShare: () -> Unit,
    onCopyId: () -> Unit,
    onToggleSaved: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onEditNote: () -> Unit,
    onToggleSeen: () -> Unit
) {
    val isSeen = paper.readState == ReadState.READ
    var expanded by remember(paper.arxivId) { mutableStateOf(false) }
    var canExpand by remember(paper.arxivId) { mutableStateOf(false) }
    var showContextMenu by remember { mutableStateOf(false) }

    val saveScale by animateFloatAsState(
        targetValue = if (paper.isSaved) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "saveScale"
    )
    val likeScale by animateFloatAsState(
        targetValue = if (paper.reaction == Reaction.LIKE) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeScale"
    )
    val dislikeScale by animateFloatAsState(
        targetValue = if (paper.reaction == Reaction.DISLIKE) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dislikeScale"
    )

    val accentStripColor = when {
        paper.isSaved -> MaterialTheme.colorScheme.secondary
        paper.readState == ReadState.READING -> MaterialTheme.colorScheme.primary
        else -> null
    }

    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onRead(null) },
                    onLongClick = { showContextMenu = true }
                ),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (accentStripColor != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(
                                color = accentStripColor,
                                shape = RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)
                            )
                            .align(Alignment.CenterStart)
                    )
                }
            }
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusChip(
                        downloaded = paper.isDownloaded,
                        hasHtml = paper.hasHtml,
                        hasPdf = paper.hasPdf,
                        textStyle = styles.chip
                    )
                    if (paper.readState == ReadState.READING) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Reading",
                                style = styles.chip,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${paper.publishedDate} · ${paper.arxivId}",
                        style = styles.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onToggleSeen,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isSeen) Icons.Outlined.Restore else Icons.Outlined.Done,
                            contentDescription = if (isSeen) "Restore to Feed" else "Mark as seen",
                            tint = if (isSeen) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = paper.title,
                style = styles.title,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = paper.authors,
                style = styles.authors,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                paper.categoryList.take(4).forEach { category ->
                    Box(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = category,
                            style = styles.chip,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(180))
                    .clickable(enabled = canExpand || expanded) { expanded = !expanded }
            ) {
                Text(
                    text = paper.abstract,
                    style = styles.body,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (expanded) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { result ->
                        if (!expanded) {
                            canExpand = result.hasVisualOverflow
                        }
                    }
                )
                if (canExpand || expanded) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (expanded) "Show less" else "Show more",
                        style = styles.chip,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (paper.personalNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .clickable(onClick = onEditNote)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = paper.personalNote,
                        style = styles.meta,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleSaved,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (paper.isSaved) {
                            Icons.Filled.Bookmark
                        } else {
                            Icons.Outlined.BookmarkBorder
                        },
                        contentDescription = if (paper.isSaved) "Remove from Watch later" else "Save for Watch later",
                        tint = if (paper.isSaved) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                scaleX = saveScale
                                scaleY = saveScale
                            }
                    )
                }
                IconButton(
                    onClick = onLike,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (paper.reaction == Reaction.LIKE) {
                            Icons.Filled.ThumbUp
                        } else {
                            Icons.Outlined.ThumbUp
                        },
                        contentDescription = "Like paper",
                        tint = if (paper.reaction == Reaction.LIKE) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                scaleX = likeScale
                                scaleY = likeScale
                            }
                    )
                }
                IconButton(
                    onClick = onDislike,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (paper.reaction == Reaction.DISLIKE) {
                            Icons.Filled.ThumbDown
                        } else {
                            Icons.Outlined.ThumbDown
                        },
                        contentDescription = "Dislike paper",
                        tint = if (paper.reaction == Reaction.DISLIKE) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                scaleX = dislikeScale
                                scaleY = dislikeScale
                            }
                    )
                }
                IconButton(
                    onClick = onEditNote,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = if (paper.personalNote.isBlank()) "Add note" else "Edit note",
                        tint = if (paper.personalNote.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (downloadPercent != null && downloadPercent > 0) {
                            "Saving $downloadPercent%"
                        } else {
                            "Saving…"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (paper.hasHtml && paper.hasPdf) {
                    TextButton(
                        onClick = { onRead("html") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("HTML", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = { onRead("pdf") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    if (!paper.hasHtml && !paper.hasPdf) {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Download paper",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        TextButton(
                            onClick = onDownloadPdf,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = "Download PDF only",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (!paper.hasPdf) {
                        TextButton(
                            onClick = onDownloadPdf,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = "Download PDF",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("+PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        TextButton(
                            onClick = onDownloadHtml,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("+HTML", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    TextButton(
                        onClick = { onRead(null) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Read", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (isDownloading) {
            if (downloadPercent != null && downloadPercent > 0) {
                LinearProgressIndicator(
                    progress = { downloadPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .align(Alignment.BottomCenter)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }
        }
        }

        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false }
        ) {
            if (paper.hasHtml) {
                DropdownMenuItem(
                    text = { Text("Open HTML") },
                    onClick = {
                        showContextMenu = false
                        onRead("html")
                    }
                )
            }
            if (paper.hasPdf) {
                DropdownMenuItem(
                    text = { Text("Open PDF") },
                    onClick = {
                        showContextMenu = false
                        onRead("pdf")
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Share paper link") },
                onClick = {
                    showContextMenu = false
                    onShare()
                }
            )
            DropdownMenuItem(
                text = { Text("Copy arXiv ID") },
                onClick = {
                    showContextMenu = false
                    onCopyId()
                }
            )
            DropdownMenuItem(
                text = { Text(if (paper.personalNote.isBlank()) "Add note" else "Edit note") },
                onClick = {
                    showContextMenu = false
                    onEditNote()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isSeen) "Restore to Feed" else "Mark as seen") },
                onClick = {
                    showContextMenu = false
                    onToggleSeen()
                }
            )
            if (paper.isDownloaded) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Clear cached files (keep abstract)") },
                    onClick = {
                        showContextMenu = false
                        onDeleteCache()
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusChip(
    downloaded: Boolean,
    hasHtml: Boolean,
    hasPdf: Boolean,
    textStyle: TextStyle
) {
    val label = when {
        downloaded && hasHtml && hasPdf -> "HTML · PDF"
        downloaded && hasHtml -> "HTML"
        downloaded && hasPdf -> "PDF"
        downloaded -> "Saved"
        else -> "Abstract"
    }
    val containerColor = if (downloaded) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (downloaded) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .background(color = containerColor, shape = RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (downloaded) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = textStyle,
            color = contentColor
        )
    }
}
