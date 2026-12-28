package com.example.data

import com.example.data.local.BibleBookEntity
import com.example.data.local.BibleDao
import com.example.data.local.BibleVerseEntity
import com.example.data.local.ChapterBookmarkEntity
import com.example.data.local.FavoriteVerseEntity
import com.example.data.local.QuizResultEntity
import com.example.data.local.SeedScriptureData
import com.example.data.local.StudyHistoryEntity
import com.example.data.local.SyncFailureEntity
import com.example.data.local.TranslationEntity
import com.example.data.local.TranslationImportStatus
import com.example.data.local.VerseBookmarkEntity
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.VerseNoteEntity
import com.example.data.local.VideoLessonProgressEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class AlignedVerseRow(
    val verse: Int,
    val textsByTranslation: Map<String, String>
)

class BibleRepository(private val dao: BibleDao) {

    fun observeBooks(): Flow<List<BibleBookEntity>> = dao.observeAllBooks()

    fun observeTranslations(): Flow<List<TranslationEntity>> = dao.observeTranslations()

    fun observeChapterVerses(
        translationCode: String,
        bookId: String,
        chapter: Int
    ): Flow<List<BibleVerseEntity>> = dao.observeChapterVerses(translationCode, bookId, chapter)

    fun observeImportedChapters(translationCode: String, bookId: String): Flow<List<Int>> =
        dao.observeImportedChapters(translationCode, bookId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getFirstBookOrNull() == null || dao.getVerseCount() == 0) {
            dao.insertBooks(SeedScriptureData.books)
            dao.insertVerses(SeedScriptureData.verses)
        }
        // Use IGNORE so existing installs never wipe live importStatus / importedChaptersCount.
        dao.insertTranslationsIgnore(SeedScriptureData.translations)
        recalculateAllTranslationStatuses()
    }

    suspend fun recalculateAllTranslationStatuses() = withContext(Dispatchers.IO) {
        val total = SeedScriptureData.books.sumOf { it.chapterCount }.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        dao.getAllTranslationsSync().forEach { tr ->
            val cached = dao.getCachedChapterCountSync(tr.code)
            val status = when {
                cached >= total -> TranslationImportStatus.IMPORTED
                tr.importStatus == TranslationImportStatus.DOWNLOADING ||
                    tr.importStatus == TranslationImportStatus.QUEUED ||
                    tr.importStatus == TranslationImportStatus.FAILED -> tr.importStatus
                cached > 0 -> TranslationImportStatus.IMPORTED
                else -> TranslationImportStatus.NOT_STARTED
            }
            // Honestly report chapter counts; only mark IMPORTED when persisted verses exist.
            val effectiveStatus = if (cached == 0 && status == TranslationImportStatus.IMPORTED) {
                TranslationImportStatus.NOT_STARTED
            } else status
            dao.updateTranslationImportState(
                code = tr.code,
                status = effectiveStatus,
                importedCount = cached,
                totalCount = total,
                lastError = if (cached >= total) "" else tr.lastError,
                updatedAt = if (tr.lastUpdatedAt > 0L) tr.lastUpdatedAt else now
            )
        }
    }

    suspend fun updateTranslationImportStatus(
        translationCode: String,
        status: String,
        lastError: String = ""
    ) = withContext(Dispatchers.IO) {
        val total = SeedScriptureData.books.sumOf { it.chapterCount }.coerceAtLeast(1)
        val cached = dao.getCachedChapterCountSync(translationCode)
        val safeStatus = if (status == TranslationImportStatus.IMPORTED && cached == 0) {
            TranslationImportStatus.FAILED
        } else {
            status
        }
        dao.updateTranslationImportState(
            code = translationCode,
            status = safeStatus,
            importedCount = cached,
            totalCount = total,
            lastError = lastError.take(240),
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun getChapterVersesSync(
        translationCode: String,
        bookId: String,
        chapter: Int
    ): List<BibleVerseEntity> = withContext(Dispatchers.IO) {
        dao.getChapterVersesSync(translationCode, bookId, chapter)
    }

    suspend fun saveTranslatedChapter(verses: List<BibleVerseEntity>) = withContext(Dispatchers.IO) {
        if (verses.isEmpty()) return@withContext
        val total = SeedScriptureData.books.sumOf { it.chapterCount }.coerceAtLeast(1)
        val byCode = verses.groupBy { it.translationCode.uppercase() }
        val now = System.currentTimeMillis()
        byCode.forEach { (code, list) ->
            dao.saveChapterAndUpdateStatus(code, list, total, now)
        }
    }

    fun observeCachedChapterCount(translationCode: String): Flow<Int> =
        dao.observeCachedChapterCount(translationCode)

    fun observeBookCachedCounts(translationCode: String): Flow<Map<String, Int>> =
        dao.observeBookCachedCounts(translationCode)
            .map { list -> list.associate { it.bookId to it.chapterCount } }

    suspend fun getCachedChapterKeysSync(translationCode: String): Set<String> = withContext(Dispatchers.IO) {
        dao.getCachedChapterKeysSync(translationCode).toSet()
    }

    suspend fun getChapterVerseCount(
        translationCode: String,
        bookId: String,
        chapter: Int
    ): Int = withContext(Dispatchers.IO) {
        dao.getChapterVerseCount(translationCode, bookId, chapter)
    }

    suspend fun lexicalSearch(query: String): List<BibleVerseEntity> = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.length < 2) emptyList() else dao.lexicalSearchVerses(cleaned)
    }

    suspend fun getAlignedComparison(
        bookId: String,
        chapter: Int,
        translationCodes: List<String>
    ): List<AlignedVerseRow> = withContext(Dispatchers.IO) {
        val rows = dao.getComparisonChapter(bookId, chapter, translationCodes)
        rows.groupBy { it.verse }
            .toSortedMap()
            .map { (verseNum, entries) ->
                AlignedVerseRow(
                    verse = verseNum,
                    textsByTranslation = entries.associate { it.translationCode to it.text }
                )
            }
    }

    // --- OFFLINE STUDY TOOLS ---
    fun observeFavoriteVerses(): Flow<List<FavoriteVerseEntity>> = dao.observeFavoriteVerses()
    suspend fun upsertFavoriteVerse(item: FavoriteVerseEntity) = withContext(Dispatchers.IO) {
        dao.upsertFavoriteVerse(item)
    }
    suspend fun deleteFavoriteVerse(id: String) = withContext(Dispatchers.IO) {
        dao.deleteFavoriteVerse(id)
    }

    fun observeVerseHighlights(): Flow<List<VerseHighlightEntity>> = dao.observeVerseHighlights()
    suspend fun upsertVerseHighlight(item: VerseHighlightEntity) = withContext(Dispatchers.IO) {
        dao.upsertVerseHighlight(item)
    }
    suspend fun deleteVerseHighlight(id: String) = withContext(Dispatchers.IO) {
        dao.deleteVerseHighlight(id)
    }

    fun observeVerseNotes(): Flow<List<VerseNoteEntity>> = dao.observeVerseNotes()
    fun searchVerseNotes(query: String): Flow<List<VerseNoteEntity>> = dao.searchVerseNotes(query)
    suspend fun upsertVerseNote(item: VerseNoteEntity) = withContext(Dispatchers.IO) {
        dao.upsertVerseNote(item)
    }
    suspend fun updateVerseNoteContent(id: String, content: String) = withContext(Dispatchers.IO) {
        dao.updateVerseNoteContent(id, content, System.currentTimeMillis())
    }
    suspend fun deleteVerseNote(id: String) = withContext(Dispatchers.IO) {
        dao.deleteVerseNote(id)
    }

    fun observeChapterBookmarks(): Flow<List<ChapterBookmarkEntity>> = dao.observeChapterBookmarks()
    suspend fun upsertChapterBookmark(item: ChapterBookmarkEntity) = withContext(Dispatchers.IO) {
        dao.upsertChapterBookmark(item)
    }
    suspend fun updateChapterBookmarkFolder(id: String, folder: String) = withContext(Dispatchers.IO) {
        dao.updateChapterBookmarkFolder(id, folder, System.currentTimeMillis())
    }
    suspend fun deleteChapterBookmark(id: String) = withContext(Dispatchers.IO) {
        dao.deleteChapterBookmark(id)
    }

    fun observeVerseBookmarks(): Flow<List<VerseBookmarkEntity>> = dao.observeVerseBookmarks()
    suspend fun upsertVerseBookmark(item: VerseBookmarkEntity) = withContext(Dispatchers.IO) {
        dao.upsertVerseBookmark(item)
    }
    suspend fun updateVerseBookmarkFolder(id: String, folder: String) = withContext(Dispatchers.IO) {
        dao.updateVerseBookmarkFolder(id, folder, System.currentTimeMillis())
    }
    suspend fun deleteVerseBookmark(id: String) = withContext(Dispatchers.IO) {
        dao.deleteVerseBookmark(id)
    }

    fun observeStudyHistory(): Flow<List<StudyHistoryEntity>> = dao.observeStudyHistory()
    suspend fun upsertStudyHistory(item: StudyHistoryEntity) = withContext(Dispatchers.IO) {
        dao.upsertStudyHistory(item)
    }
    suspend fun deleteStudyHistoryItem(id: String) = withContext(Dispatchers.IO) {
        dao.deleteStudyHistoryItem(id)
    }
    suspend fun clearStudyHistory() = withContext(Dispatchers.IO) {
        dao.clearStudyHistory()
    }

    // --- VIDEO LESSON PROGRESS ---
    fun observeVideoLessonProgress(): Flow<List<VideoLessonProgressEntity>> = dao.observeVideoLessonProgress()
    suspend fun upsertVideoLessonProgress(item: VideoLessonProgressEntity) = withContext(Dispatchers.IO) {
        dao.upsertVideoLessonProgress(item)
    }

    // --- QUIZ RESULTS HISTORY ---
    fun observeQuizResults(): Flow<List<QuizResultEntity>> = dao.observeQuizResults()
    suspend fun insertQuizResult(item: QuizResultEntity) = withContext(Dispatchers.IO) {
        dao.insertQuizResult(item)
    }

    // --- SYNC FAILURE RECOVERY ---
    fun observeSyncFailures(translationCode: String): Flow<List<SyncFailureEntity>> =
        dao.observeSyncFailures(translationCode)

    suspend fun getRetryableSyncFailures(translationCode: String): List<SyncFailureEntity> =
        withContext(Dispatchers.IO) { dao.getRetryableSyncFailures(translationCode) }

    suspend fun recordSyncFailure(
        translationCode: String,
        bookId: String,
        bookName: String,
        chapter: Int,
        errorMessage: String
    ) = withContext(Dispatchers.IO) {
        val id = "${translationCode}_${bookId}_$chapter"
        val existing = dao.getRetryableSyncFailures(translationCode).firstOrNull { it.id == id }
        dao.upsertSyncFailure(
            SyncFailureEntity(
                id = id,
                translationCode = translationCode,
                bookId = bookId,
                bookName = bookName,
                chapter = chapter,
                attempts = (existing?.attempts ?: 0) + 1,
                lastError = errorMessage.take(200),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearSyncFailure(translationCode: String, bookId: String, chapter: Int) =
        withContext(Dispatchers.IO) {
            dao.deleteSyncFailure("${translationCode}_${bookId}_$chapter")
        }
}
