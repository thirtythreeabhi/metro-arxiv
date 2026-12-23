package com.metroarxiv.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "papers")
data class PaperEntity(
    @PrimaryKey
    val arxivId: String,
    val title: String,
    val authors: String,
    val abstract: String,
    val categories: String,
    val publishedDate: String,
    val localPdfPath: String? = null,
    val localHtmlPath: String? = null,
    val readState: String = ReadState.UNREAD,
    val scrollPosition: Int = 0,
    val pdfScrollPage: Int = 0,
    val isSaved: Boolean = false,
    val reaction: String = Reaction.NONE,
    val personalNote: String = ""
) {
    val isDownloaded: Boolean
        get() = !localHtmlPath.isNullOrBlank() || !localPdfPath.isNullOrBlank()

    val hasHtml: Boolean
        get() = !localHtmlPath.isNullOrBlank()

    val hasPdf: Boolean
        get() = !localPdfPath.isNullOrBlank()

    val categoryList: List<String>
        get() = categories.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

object ReadState {
    const val UNREAD = "UNREAD"
    const val READING = "READING"
    const val READ = "READ"
}

object Reaction {
    const val NONE = "NONE"
    const val LIKE = "LIKE"
    const val DISLIKE = "DISLIKE"
}
