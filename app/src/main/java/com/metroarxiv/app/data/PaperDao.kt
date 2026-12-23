package com.metroarxiv.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PaperDao {
    @Query("SELECT * FROM papers ORDER BY publishedDate DESC, arxivId DESC")
    fun observeAllPapers(): Flow<List<PaperEntity>>

    @Query("SELECT * FROM papers WHERE arxivId = :arxivId LIMIT 1")
    fun observePaper(arxivId: String): Flow<PaperEntity?>

    @Query("SELECT * FROM papers WHERE arxivId = :arxivId LIMIT 1")
    suspend fun getPaper(arxivId: String): PaperEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(paper: PaperEntity): Long

    @Query(
        """
        UPDATE papers
        SET title = :title,
            authors = :authors,
            abstract = :abstractText,
            categories = :categories,
            publishedDate = :publishedDate
        WHERE arxivId = :arxivId
        """
    )
    suspend fun updateMetadata(
        arxivId: String,
        title: String,
        authors: String,
        abstractText: String,
        categories: String,
        publishedDate: String
    )

    @Transaction
    suspend fun upsertPreservingLocalState(papers: List<PaperEntity>): Int {
        var insertedCount = 0
        for (paper in papers) {
            val inserted = insertIgnore(paper)
            if (inserted != -1L) {
                insertedCount++
            } else {
                updateMetadata(
                    arxivId = paper.arxivId,
                    title = paper.title,
                    authors = paper.authors,
                    abstractText = paper.abstract,
                    categories = paper.categories,
                    publishedDate = paper.publishedDate
                )
            }
        }
        return insertedCount
    }

    @Query("UPDATE papers SET localHtmlPath = :path WHERE arxivId = :arxivId")
    suspend fun updateHtmlPath(arxivId: String, path: String?)

    @Query("UPDATE papers SET localPdfPath = :path WHERE arxivId = :arxivId")
    suspend fun updatePdfPath(arxivId: String, path: String?)

    @Query("UPDATE papers SET scrollPosition = :position, readState = :readState WHERE arxivId = :arxivId")
    suspend fun updateReadingProgress(arxivId: String, position: Int, readState: String)

    @Query("UPDATE papers SET pdfScrollPage = :page, readState = :readState WHERE arxivId = :arxivId")
    suspend fun updatePdfProgress(arxivId: String, page: Int, readState: String)

    @Query("UPDATE papers SET readState = :readState WHERE arxivId = :arxivId")
    suspend fun updateReadState(arxivId: String, readState: String)

    @Query("UPDATE papers SET isSaved = :isSaved WHERE arxivId = :arxivId")
    suspend fun updateSaved(arxivId: String, isSaved: Boolean)

    @Query("UPDATE papers SET reaction = :reaction WHERE arxivId = :arxivId")
    suspend fun updateReaction(arxivId: String, reaction: String)

    @Query("UPDATE papers SET personalNote = :note WHERE arxivId = :arxivId")
    suspend fun updateNote(arxivId: String, note: String)
}
