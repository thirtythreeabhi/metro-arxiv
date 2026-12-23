package com.metroarxiv.app.ui.feed

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.metroarxiv.app.MetroArxivApp
import com.metroarxiv.app.data.PaperEntity
import com.metroarxiv.app.data.Reaction
import com.metroarxiv.app.data.ReadState
import com.metroarxiv.app.network.ArxivFetcher
import com.metroarxiv.app.worker.ArxivSyncWorker
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FeedFilter(val label: String) {
    ALL("All"),
    SAVED("Watch later"),
    LIKED("Liked"),
    DISLIKED("Disliked"),
    HISTORY("History")
}

data class SeenUndoEvent(
    val arxivId: String,
    val previousReadState: String
)

class FeedViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MetroArxivApp
    private val paperDao = app.database.paperDao()
    private val fetcher = app.arxivFetcher
    private val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val papers: StateFlow<List<PaperEntity>> = paperDao.observeAllPapers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedFilter = MutableStateFlow(FeedFilter.ALL)
    val selectedFilter: StateFlow<FeedFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _cardTextScale = MutableStateFlow(loadTextScale())
    val cardTextScale: StateFlow<Float> = _cardTextScale.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _downloadingIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingIds: StateFlow<Set<String>> = _downloadingIds.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Int>> = _downloadProgress.asStateFlow()

    private val _lastSyncedAtMs = MutableStateFlow(prefs.getLong(ArxivSyncWorker.KEY_LAST_SYNCED_MS, 0L))
    val lastSyncedAtMs: StateFlow<Long> = _lastSyncedAtMs.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _seenUndoEvent = MutableStateFlow<SeenUndoEvent?>(null)
    val seenUndoEvent: StateFlow<SeenUndoEvent?> = _seenUndoEvent.asStateFlow()

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectFilter(filter: FeedFilter) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun increaseTextSize() {
        updateTextScale(_cardTextScale.value + TEXT_SCALE_STEP)
    }

    fun decreaseTextSize() {
        updateTextScale(_cardTextScale.value - TEXT_SCALE_STEP)
    }

    fun resetTextSize() {
        updateTextScale(DEFAULT_TEXT_SCALE)
    }

    private fun updateTextScale(value: Float) {
        val clamped = ((value.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE)) * 10f).roundToInt() / 10f
        _cardTextScale.value = clamped
        prefs.edit().putFloat(KEY_CARD_TEXT_SCALE, clamped).apply()
    }

    private fun loadTextScale(): Float {
        return prefs.getFloat(KEY_CARD_TEXT_SCALE, DEFAULT_TEXT_SCALE)
            .coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE)
    }

    private fun offsetKey(category: String): String =
        "$KEY_OFFSET_PREFIX${category.trim().lowercase().ifEmpty { "all" }}"

    private fun getStoredOffset(category: String): Int {
        val stored = prefs.getInt(offsetKey(category), -1)
        if (stored >= 0) return stored
        return if (category == "All") {
            papers.value.size
        } else {
            papers.value.count { category in it.categoryList }
        }
    }

    private fun saveOffset(category: String, offset: Int) {
        prefs.edit().putInt(offsetKey(category), offset.coerceAtLeast(0)).apply()
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun clearSeenUndoEvent() {
        _seenUndoEvent.value = null
    }

    fun markAsSeen(paper: PaperEntity) {
        viewModelScope.launch {
            val previous = paper.readState
            paperDao.updateReadState(paper.arxivId, ReadState.READ)
            _seenUndoEvent.value = SeenUndoEvent(
                arxivId = paper.arxivId,
                previousReadState = previous
            )
        }
    }

    fun undoMarkAsSeen(event: SeenUndoEvent) {
        viewModelScope.launch {
            paperDao.updateReadState(event.arxivId, event.previousReadState)
            _seenUndoEvent.value = null
        }
    }

    fun restoreToFeed(paper: PaperEntity) {
        viewModelScope.launch {
            paperDao.updateReadState(paper.arxivId, ReadState.UNREAD)
            _statusMessage.value = "Restored ${paper.arxivId} to Feed"
        }
    }

    fun syncNow() {
        if (_isSyncing.value || _isLoadingMore.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val category = _selectedCategory.value.takeIf { it != "All" }
                val result = fetcher.syncRecentPapers(category = category, start = 0)
                val now = System.currentTimeMillis()
                prefs.edit().putLong(ArxivSyncWorker.KEY_LAST_SYNCED_MS, now).apply()
                _lastSyncedAtMs.value = now
                val targetLabel = category ?: "cs.AI / cs.LG"
                _statusMessage.value = if (result.newlyAddedCount > 0) {
                    "Synced ${result.newlyAddedCount} new papers from $targetLabel (${result.fetchedCount} checked)"
                } else {
                    "Up to date — checked ${result.fetchedCount} latest papers in $targetLabel"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Sync failed: ${e.message ?: "Network error"}"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun loadMorePapers() {
        if (_isSyncing.value || _isLoadingMore.value) return
        val activeCategory = _selectedCategory.value
        val startOffset = getStoredOffset(activeCategory)
        viewModelScope.launch {
            _isLoadingMore.value = true
            try {
                val queryCategory = activeCategory.takeIf { it != "All" }
                val result = fetcher.syncRecentPapers(
                    category = queryCategory,
                    start = startOffset,
                    maxResults = ArxivFetcher.DEFAULT_PAGE_SIZE
                )
                saveOffset(activeCategory, startOffset + result.fetchedCount)
                val label = queryCategory ?: "cs.AI / cs.LG"
                _statusMessage.value = if (result.fetchedCount == 0) {
                    "No more papers returned for $label"
                } else {
                    "Loaded ${result.newlyAddedCount} new papers from $label (${result.fetchedCount} fetched)"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Load more failed: ${e.message ?: "Network error"}"
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    fun fetchCategory(rawCategory: String) {
        val category = rawCategory.trim()
        if (category.isEmpty() || _isSyncing.value || _isLoadingMore.value) return
        _selectedCategory.value = category
        _selectedFilter.value = FeedFilter.ALL
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val result = fetcher.syncRecentPapers(
                    category = category,
                    start = 0,
                    maxResults = ArxivFetcher.DEFAULT_PAGE_SIZE
                )
                if (getStoredOffset(category) < result.fetchedCount) {
                    saveOffset(category, result.fetchedCount)
                }
                _statusMessage.value = if (result.fetchedCount == 0) {
                    "No papers found for category \"$category\""
                } else {
                    "Fetched ${result.fetchedCount} papers for $category (${result.newlyAddedCount} new)"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Failed to fetch $category: ${e.message ?: "Network error"}"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun toggleSaved(paper: PaperEntity) {
        viewModelScope.launch {
            val next = !paper.isSaved
            paperDao.updateSaved(paper.arxivId, next)
            _statusMessage.value = if (next) {
                "Saved ${paper.arxivId} to Watch later"
            } else {
                "Removed ${paper.arxivId} from Watch later"
            }
        }
    }

    fun toggleReaction(paper: PaperEntity, targetReaction: String) {
        viewModelScope.launch {
            val next = if (paper.reaction == targetReaction) Reaction.NONE else targetReaction
            paperDao.updateReaction(paper.arxivId, next)
        }
    }

    fun saveNote(arxivId: String, note: String) {
        viewModelScope.launch {
            val trimmed = note.trim()
            paperDao.updateNote(arxivId, trimmed)
            _statusMessage.value = if (trimmed.isEmpty()) {
                "Note cleared"
            } else {
                "Saved note for $arxivId"
            }
        }
    }

    fun deleteCachedFiles(paper: PaperEntity) {
        viewModelScope.launch {
            fetcher.deleteCachedFiles(paper.arxivId)
            _statusMessage.value = "Cleared cached files for ${paper.arxivId} (abstract kept)"
        }
    }

    fun downloadPaper(
        arxivId: String,
        preferPdfOnly: Boolean = false,
        preferHtmlOnly: Boolean = false
    ) {
        if (arxivId in _downloadingIds.value) return
        viewModelScope.launch {
            _downloadingIds.update { it + arxivId }
            _downloadProgress.update { it + (arxivId to 0) }
            try {
                val result = fetcher.downloadPaper(
                    arxivId = arxivId,
                    preferPdfOnly = preferPdfOnly,
                    preferHtmlOnly = preferHtmlOnly,
                    onProgress = { pct ->
                        _downloadProgress.update { it + (arxivId to pct) }
                    }
                )
                val formatLabel = when {
                    preferPdfOnly && result.localPdfPath != null -> "PDF"
                    preferHtmlOnly && result.localHtmlPath != null -> "HTML"
                    result.localHtmlPath != null -> "HTML"
                    result.localPdfPath != null -> "PDF"
                    else -> "paper"
                }
                _statusMessage.value = "Saved $arxivId ($formatLabel) for offline reading"
            } catch (e: Exception) {
                _statusMessage.value = "Download failed for $arxivId: ${e.message ?: "Error"}"
            } finally {
                _downloadingIds.update { it - arxivId }
                _downloadProgress.update { it - arxivId }
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "metro_arxiv_prefs"
        private const val KEY_CARD_TEXT_SCALE = "card_text_scale"
        private const val KEY_OFFSET_PREFIX = "cat_offset_"
        const val DEFAULT_TEXT_SCALE = 1.0f
        const val MIN_TEXT_SCALE = 0.8f
        const val MAX_TEXT_SCALE = 1.6f
        const val TEXT_SCALE_STEP = 0.1f
    }
}
