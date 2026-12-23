package com.metroarxiv.app.network

import android.content.Context
import android.util.Xml
import com.metroarxiv.app.data.PaperDao
import com.metroarxiv.app.data.PaperEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.IOException
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SyncResult(
    val fetchedCount: Int,
    val newlyAddedCount: Int
)

data class DownloadResult(
    val arxivId: String,
    val localHtmlPath: String?,
    val localPdfPath: String?
)

class ArxivFetcher(
    context: Context,
    private val paperDao: PaperDao
) {
    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .build()
            chain.proceed(request)
        }
        .build()

    private val rateLimitMutex = Mutex()
    private var lastRequestAtMs: Long = 0L

    private val papersDir: File
        get() = File(appContext.filesDir, "papers").apply { if (!exists()) mkdirs() }

    suspend fun syncRecentPapers(
        category: String? = null,
        start: Int = 0,
        maxResults: Int = DEFAULT_PAGE_SIZE
    ): SyncResult = withContext(Dispatchers.IO) {
        val url = buildQueryUrl(category = category, start = start, maxResults = maxResults)
        val xmlBody = rateLimitedGetString(url)
        val parsed = parseAtomFeed(xmlBody)
        val newlyAdded = if (parsed.isNotEmpty()) {
            paperDao.upsertPreservingLocalState(parsed)
        } else {
            0
        }
        SyncResult(fetchedCount = parsed.size, newlyAddedCount = newlyAdded)
    }

    suspend fun downloadPaper(
        arxivId: String,
        preferPdfOnly: Boolean = false,
        preferHtmlOnly: Boolean = false,
        onProgress: ((Int) -> Unit)? = null
    ): DownloadResult =
        withContext(Dispatchers.IO) {
            val baseId = normalizeBaseArxivId(arxivId)
            val safeFileBase = baseId.replace("/", "_")
            var savedHtmlPath: String? = null
            var savedPdfPath: String? = null

            if (!preferPdfOnly) {
                val htmlUrl = "https://arxiv.org/html/$baseId"
                val htmlFile = File(papersDir, "$safeFileBase.html")
                if (downloadHtmlIfAvailable(htmlUrl, htmlFile, onProgress)) {
                    savedHtmlPath = htmlFile.absolutePath
                    paperDao.updateHtmlPath(baseId, savedHtmlPath)
                } else if (preferHtmlOnly) {
                    throw IOException("HTML version is not available for $baseId")
                }
            }

            if (!preferHtmlOnly && (savedHtmlPath == null || preferPdfOnly)) {
                val pdfUrl = "https://arxiv.org/pdf/$baseId.pdf"
                val pdfFile = File(papersDir, "$safeFileBase.pdf")
                downloadFile(pdfUrl, pdfFile, onProgress)
                savedPdfPath = pdfFile.absolutePath
                paperDao.updatePdfPath(baseId, savedPdfPath)
            }

            val updated = paperDao.getPaper(baseId)
            DownloadResult(
                arxivId = baseId,
                localHtmlPath = updated?.localHtmlPath ?: savedHtmlPath,
                localPdfPath = updated?.localPdfPath ?: savedPdfPath
            )
        }

    suspend fun deleteCachedFiles(arxivId: String) = withContext(Dispatchers.IO) {
        val baseId = normalizeBaseArxivId(arxivId)
        val paper = paperDao.getPaper(baseId) ?: return@withContext
        paper.localHtmlPath?.let { path ->
            runCatching { File(path).delete() }
        }
        paper.localPdfPath?.let { path ->
            runCatching { File(path).delete() }
        }
        paperDao.updateHtmlPath(baseId, null)
        paperDao.updatePdfPath(baseId, null)
    }

    private suspend fun enforceRateLimit() {
        val now = System.currentTimeMillis()
        val elapsed = now - lastRequestAtMs
        if (lastRequestAtMs > 0L && elapsed < MIN_REQUEST_INTERVAL_MS) {
            delay(MIN_REQUEST_INTERVAL_MS - elapsed)
        }
        lastRequestAtMs = System.currentTimeMillis()
    }

    private suspend fun rateLimitedGetString(url: String): String = rateLimitMutex.withLock {
        enforceRateLimit()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("arXiv request failed: HTTP ${response.code} for $url")
            }
            response.body?.string() ?: throw IOException("Empty response body from $url")
        }
    }

    private suspend fun downloadHtmlIfAvailable(
        url: String,
        target: File,
        onProgress: ((Int) -> Unit)? = null
    ): Boolean =
        rateLimitMutex.withLock {
            enforceRateLimit()
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (response.code != 200) {
                    return@withLock false
                }
                val body = response.body ?: return@withLock false
                val totalBytes = body.contentLength()
                val temp = File(target.parentFile, "${target.name}.tmp")
                copyStreamWithProgress(body.byteStream(), temp, totalBytes, onProgress)
                if (temp.length() == 0L) {
                    temp.delete()
                    return@withLock false
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
                true
            }
        }

    private suspend fun downloadFile(
        url: String,
        target: File,
        onProgress: ((Int) -> Unit)? = null
    ) = rateLimitMutex.withLock {
        enforceRateLimit()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to download PDF: HTTP ${response.code} for $url")
            }
            val body = response.body ?: throw IOException("Empty PDF response from $url")
            val totalBytes = body.contentLength()
            val temp = File(target.parentFile, "${target.name}.tmp")
            copyStreamWithProgress(body.byteStream(), temp, totalBytes, onProgress)
            if (temp.length() == 0L) {
                temp.delete()
                throw IOException("Downloaded PDF was empty: $url")
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }
    }

    private fun copyStreamWithProgress(
        input: java.io.InputStream,
        target: File,
        totalBytes: Long,
        onProgress: ((Int) -> Unit)?
    ) {
        var bytesReadTotal = 0L
        var lastPercent = -1
        val buffer = ByteArray(16 * 1024)
        input.use { stream ->
            target.outputStream().use { out ->
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    bytesReadTotal += read
                    if (totalBytes > 0 && onProgress != null) {
                        val pct = ((bytesReadTotal * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        if (pct != lastPercent) {
                            lastPercent = pct
                            onProgress(pct)
                        }
                    }
                }
            }
        }
    }

    internal fun parseAtomFeed(xml: String): List<PaperEntity> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(StringReader(xml))

        val byBaseId = LinkedHashMap<String, PaperEntity>()
        var inEntry = false
        var inAuthor = false
        var currentTag: String? = null

        var rawId = ""
        var title = ""
        var summary = ""
        var published = ""
        val authors = mutableListOf<String>()
        val categories = linkedSetOf<String>()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name
                    currentTag = name
                    when (name) {
                        "entry" -> {
                            inEntry = true
                            rawId = ""
                            title = ""
                            summary = ""
                            published = ""
                            authors.clear()
                            categories.clear()
                        }
                        "author" -> if (inEntry) inAuthor = true
                        "category" -> if (inEntry) {
                            parser.getAttributeValue(null, "term")
                                ?.trim()
                                ?.takeIf { it.isNotEmpty() }
                                ?.let(categories::add)
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val text = parser.text ?: ""
                        when {
                            inAuthor && currentTag == "name" -> {
                                val normalized = normalizeWhitespace(text)
                                if (normalized.isNotEmpty()) authors.add(normalized)
                            }
                            !inAuthor && currentTag == "id" -> rawId += text
                            !inAuthor && currentTag == "title" -> title += text
                            !inAuthor && currentTag == "summary" -> summary += text
                            !inAuthor && currentTag == "published" -> published += text
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "author" -> inAuthor = false
                        "entry" -> {
                            val baseId = normalizeBaseArxivId(rawId)
                            if (baseId.isNotEmpty() && !byBaseId.containsKey(baseId)) {
                                byBaseId[baseId] = PaperEntity(
                                    arxivId = baseId,
                                    title = normalizeWhitespace(title),
                                    authors = authors.joinToString(", "),
                                    abstract = normalizeWhitespace(summary),
                                    categories = categories.joinToString(", "),
                                    publishedDate = normalizeWhitespace(published).take(10)
                                )
                            }
                            inEntry = false
                        }
                    }
                    currentTag = null
                }
            }
            eventType = parser.next()
        }
        return byBaseId.values.toList()
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 30
        const val RECENT_QUERY_URL =
            "https://export.arxiv.org/api/query?search_query=cat:cs.AI+OR+cat:cs.LG&sortBy=submittedDate&sortOrder=descending&max_results=30"
        const val USER_AGENT = "MetroArxiv/1.0 (Android; offline-first arXiv reader)"
        const val MIN_REQUEST_INTERVAL_MS = 3_000L

        fun buildQueryUrl(
            category: String? = null,
            start: Int = 0,
            maxResults: Int = DEFAULT_PAGE_SIZE
        ): String {
            val normalizedCategory = category?.trim()?.takeIf { it.isNotEmpty() && !it.equals("All", ignoreCase = true) }
            val query = if (normalizedCategory == null) {
                "cat:cs.AI+OR+cat:cs.LG"
            } else {
                "cat:${URLEncoder.encode(normalizedCategory, "UTF-8")}"
            }
            val safeStart = start.coerceAtLeast(0)
            val safeMax = maxResults.coerceIn(1, 100)
            return "https://export.arxiv.org/api/query?search_query=$query&sortBy=submittedDate&sortOrder=descending&start=$safeStart&max_results=$safeMax"
        }

        private val WHITESPACE_REGEX = Regex("\\s+")
        private val VERSION_SUFFIX_REGEX = Regex("v\\d+$")

        fun normalizeWhitespace(input: String): String =
            input.trim().replace(WHITESPACE_REGEX, " ")

        fun normalizeBaseArxivId(raw: String): String {
            val trimmed = raw.trim()
            val afterAbs = when {
                "/abs/" in trimmed -> trimmed.substringAfter("/abs/")
                "/pdf/" in trimmed -> trimmed.substringAfter("/pdf/").removeSuffix(".pdf")
                "/html/" in trimmed -> trimmed.substringAfter("/html/")
                else -> trimmed
            }
            val withoutQuery = afterAbs.substringBefore("?").substringBefore("#").trimEnd('/')
            return withoutQuery.replace(VERSION_SUFFIX_REGEX, "")
        }
    }
}
