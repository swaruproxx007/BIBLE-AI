package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleDao {
    @Query("SELECT * FROM bible_books ORDER BY orderIndex ASC")
    fun observeAllBooks(): Flow<List<BibleBookEntity>>

    @Query("SELECT * FROM bible_books WHERE orderIndex = 1 LIMIT 1")
    suspend fun getFirstBookOrNull(): BibleBookEntity?

    @Query("SELECT * FROM bible_translations ORDER BY languageCode ASC, code ASC")
    fun observeTranslations(): Flow<List<TranslationEntity>>

    @Query("SELECT * FROM bible_translations ORDER BY languageCode ASC, code ASC")
    suspend fun getAllTranslationsSync(): List<TranslationEntity>

    @Query(
        "SELECT * FROM bible_verses " +
            "WHERE translationCode = :translationCode AND bookId = :bookId AND chapter = :chapter " +
            "ORDER BY verse ASC"
    )
    fun observeChapterVerses(
        translationCode: String,
        bookId: String,
        chapter: Int
    ): Flow<List<BibleVerseEntity>>

    @Query(
        "SELECT * FROM bible_verses " +
            "WHERE bookId = :bookId AND chapter = :chapter AND translationCode IN (:codes) " +
            "ORDER BY verse ASC"
    )
    suspend fun getComparisonChapter(
        bookId: String,
        chapter: Int,
        codes: List<String>
    ): List<BibleVerseEntity>

    @Query(
        "SELECT * FROM bible_verses " +
            "WHERE translationCode = :translationCode AND bookId = :bookId AND chapter = :chapter " +
            "ORDER BY verse ASC"
    )
    suspend fun getChapterVersesSync(
        translationCode: String,
        bookId: String,
        chapter: Int
    ): List<BibleVerseEntity>

    @Query(
        "SELECT DISTINCT chapter FROM bible_verses " +
            "WHERE translationCode = :translationCode AND bookId = :bookId " +
            "ORDER BY chapter ASC"
    )
    fun observeImportedChapters(translationCode: String, bookId: String): Flow<List<Int>>

    @Query(
        "SELECT * FROM bible_verses " +
            "WHERE text LIKE '%' || :query || '%' OR bookName LIKE '%' || :query || '%' " +
            "LIMIT 30"
    )
    suspend fun lexicalSearchVerses(query: String): List<BibleVerseEntity>

    @Query("SELECT COUNT(*) FROM bible_verses")
    suspend fun getVerseCount(): Int

    @Query(
        "SELECT COUNT(DISTINCT verse) FROM bible_verses " +
            "WHERE translationCode = :translationCode AND bookId = :bookId AND chapter = :chapter"
    )
    suspend fun getChapterVerseCount(
        translationCode: String,
        bookId: String,
        chapter: Int
    ): Int

    @Query(
        "SELECT DISTINCT (bookId || '_' || chapter) FROM bible_verses " +
            "WHERE translationCode = :translationCode"
    )
    suspend fun getCachedChapterKeysSync(translationCode: String): List<String>

    @Query(
        "SELECT COUNT(DISTINCT (bookId || '_' || chapter)) FROM bible_verses " +
            "WHERE translationCode = :translationCode"
    )
    fun observeCachedChapterCount(translationCode: String): Flow<Int>

    @Query(
        "SELECT COUNT(DISTINCT (bookId || '_' || chapter)) FROM bible_verses " +
            "WHERE translationCode = :translationCode"
    )
    suspend fun getCachedChapterCountSync(translationCode: String): Int

    @Query(
        "SELECT bookId, COUNT(DISTINCT chapter) AS chapterCount FROM bible_verses " +
            "WHERE translationCode = :translationCode " +
            "GROUP BY bookId"
    )
    fun observeBookCachedCounts(translationCode: String): Flow<List<BookCachedCount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BibleBookEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTranslationsIgnore(translations: List<TranslationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslations(translations: List<TranslationEntity>)

    @Query(
        "UPDATE bible_translations SET " +
            "importStatus = :status, " +
            "importedChaptersCount = :importedCount, " +
            "totalChaptersCount = :totalCount, " +
            "lastError = :lastError, " +
            "lastUpdatedAt = :updatedAt " +
            "WHERE code = :code"
    )
    suspend fun updateTranslationImportState(
        code: String,
        status: String,
        importedCount: Int,
        totalCount: Int,
        lastError: String,
        updatedAt: Long
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerses(verses: List<BibleVerseEntity>)

    @Transaction
    suspend fun saveChapterAndUpdateStatus(
        translationCode: String,
        verses: List<BibleVerseEntity>,
        totalChapters: Int,
        nowMs: Long
    ): Int {
        if (verses.isNotEmpty()) {
            insertVerses(verses)
        }
        val cachedCount = getCachedChapterCountSync(translationCode)
        val status = when {
            cachedCount > 0 -> TranslationImportStatus.IMPORTED
            else -> TranslationImportStatus.NOT_STARTED
        }
        updateTranslationImportState(
            code = translationCode,
            status = status,
            importedCount = cachedCount,
            totalCount = totalChapters,
            lastError = "",
            updatedAt = nowMs
        )
        return cachedCount
    }

    // --- OFFLINE STUDY TOOLS ---
    @Query("SELECT * FROM favorite_verses ORDER BY createdAt DESC")
    fun observeFavoriteVerses(): Flow<List<FavoriteVerseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteVerse(item: FavoriteVerseEntity)

    @Query("DELETE FROM favorite_verses WHERE id = :id")
    suspend fun deleteFavoriteVerse(id: String)

    @Query("SELECT * FROM verse_highlights ORDER BY updatedAt DESC")
    fun observeVerseHighlights(): Flow<List<VerseHighlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerseHighlight(item: VerseHighlightEntity)

    @Query("DELETE FROM verse_highlights WHERE id = :id")
    suspend fun deleteVerseHighlight(id: String)

    @Query("SELECT * FROM verse_notes ORDER BY updatedAt DESC")
    fun observeVerseNotes(): Flow<List<VerseNoteEntity>>

    @Query(
        "SELECT * FROM verse_notes " +
            "WHERE content LIKE '%' || :query || '%' OR bookName LIKE '%' || :query || '%' " +
            "ORDER BY updatedAt DESC"
    )
    fun searchVerseNotes(query: String): Flow<List<VerseNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerseNote(item: VerseNoteEntity)

    @Query("UPDATE verse_notes SET content = :content, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateVerseNoteContent(id: String, content: String, updatedAt: Long)

    @Query("DELETE FROM verse_notes WHERE id = :id")
    suspend fun deleteVerseNote(id: String)

    @Query("SELECT * FROM chapter_bookmarks ORDER BY updatedAt DESC")
    fun observeChapterBookmarks(): Flow<List<ChapterBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapterBookmark(item: ChapterBookmarkEntity)

    @Query("UPDATE chapter_bookmarks SET folder = :folder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateChapterBookmarkFolder(id: String, folder: String, updatedAt: Long)

    @Query("DELETE FROM chapter_bookmarks WHERE id = :id")
    suspend fun deleteChapterBookmark(id: String)

    @Query("SELECT * FROM verse_bookmarks ORDER BY updatedAt DESC")
    fun observeVerseBookmarks(): Flow<List<VerseBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerseBookmark(item: VerseBookmarkEntity)

    @Query("UPDATE verse_bookmarks SET folder = :folder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateVerseBookmarkFolder(id: String, folder: String, updatedAt: Long)

    @Query("DELETE FROM verse_bookmarks WHERE id = :id")
    suspend fun deleteVerseBookmark(id: String)

    @Query("SELECT * FROM study_history ORDER BY visitedAt DESC LIMIT 100")
    fun observeStudyHistory(): Flow<List<StudyHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyHistory(item: StudyHistoryEntity)

    @Query("DELETE FROM study_history WHERE id = :id")
    suspend fun deleteStudyHistoryItem(id: String)

    @Query("DELETE FROM study_history")
    suspend fun clearStudyHistory()

    // --- VIDEO LESSON PROGRESS ---
    @Query("SELECT * FROM video_lesson_progress ORDER BY updatedAt DESC")
    fun observeVideoLessonProgress(): Flow<List<VideoLessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideoLessonProgress(item: VideoLessonProgressEntity)

    // --- QUIZ RESULTS HISTORY ---
    @Query("SELECT * FROM quiz_results ORDER BY createdAt DESC LIMIT 50")
    fun observeQuizResults(): Flow<List<QuizResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizResult(item: QuizResultEntity)

    // --- SYNC FAILURE RECOVERY ---
    @Query("SELECT * FROM sync_failures WHERE translationCode = :translationCode ORDER BY updatedAt ASC")
    fun observeSyncFailures(translationCode: String): Flow<List<SyncFailureEntity>>

    @Query("SELECT * FROM sync_failures WHERE translationCode = :translationCode AND attempts < 5 ORDER BY updatedAt ASC LIMIT 20")
    suspend fun getRetryableSyncFailures(translationCode: String): List<SyncFailureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncFailure(item: SyncFailureEntity)

    @Query("DELETE FROM sync_failures WHERE id = :id")
    suspend fun deleteSyncFailure(id: String)
}

data class BookCachedCount(
    val bookId: String,
    val chapterCount: Int
)
