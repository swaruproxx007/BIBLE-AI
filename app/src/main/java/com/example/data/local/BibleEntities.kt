package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "bible_books")
data class BibleBookEntity(
    @PrimaryKey val bookId: String,
    val orderIndex: Int,
    val name: String,
    val testament: String, // "OT" or "NT"
    val category: String,
    val chapterCount: Int,
    val shortSummary: String,
    val hasOfflineChapters: Boolean
)

object TranslationImportStatus {
    const val NOT_STARTED = "NOT_STARTED"
    const val QUEUED = "QUEUED"
    const val DOWNLOADING = "DOWNLOADING"
    const val IMPORTED = "IMPORTED"
    const val FAILED = "FAILED"
}

@Entity(tableName = "bible_translations")
data class TranslationEntity(
    @PrimaryKey val code: String,
    val name: String,
    val languageCode: String, // "en", "te", "hi", ...
    val languageLabel: String,
    val publisher: String,
    val copyrightOwner: String,
    val licenseInfo: String,
    val permissionStatus: String, // "READY", "PUBLIC_DOMAIN", "LICENSED", "PENDING_PERMISSION"
    val availabilityStatus: String, // "ALL_CHAPTERS_READY", "ON_DEMAND_CACHE"
    val importedChaptersNote: String,
    val importStatus: String = TranslationImportStatus.NOT_STARTED,
    val importedChaptersCount: Int = 0,
    val totalChaptersCount: Int = 1189,
    val lastError: String = "",
    val lastUpdatedAt: Long = 0L
)

@Entity(
    tableName = "bible_verses",
    primaryKeys = ["translationCode", "bookId", "chapter", "verse"],
    indices = [
        Index(value = ["bookId", "chapter"]),
        Index(value = ["translationCode", "bookId", "chapter"])
    ]
)
data class BibleVerseEntity(
    val translationCode: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verse: Int,
    val text: String
)

@Entity(tableName = "favorite_verses")
data class FavoriteVerseEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verse: Int,
    val translationCode: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "verse_highlights")
data class VerseHighlightEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapter: Int,
    val verse: Int,
    val colorHex: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val bookName: String = "",
    val translationCode: String = "",
    val verseText: String = ""
)

@Entity(tableName = "verse_notes")
data class VerseNoteEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verse: Int, // 0 represents a chapter-level note
    val content: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val noteType: String = "VERSE", // "VERSE" or "CHAPTER"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chapter_bookmarks")
data class ChapterBookmarkEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val translationCode: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val folder: String = "General"
)

@Entity(tableName = "verse_bookmarks")
data class VerseBookmarkEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verse: Int,
    val translationCode: String,
    val text: String,
    val folder: String = "General",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_history")
data class StudyHistoryEntity(
    @PrimaryKey val id: String,
    val entryType: String, // "CHAPTER", "VERSE", "NOTE"
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verse: Int = 0,
    val translationCode: String = "KJV",
    val previewText: String = "",
    val actionLabel: String = "Read",
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "video_lesson_progress")
data class VideoLessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val category: String,
    val title: String,
    val lastSceneIndex: Int,
    val totalScenes: Int,
    val progressPercent: Int,
    val isCompleted: Boolean,
    val subtitleLanguageCode: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_results")
data class QuizResultEntity(
    @PrimaryKey val id: String,
    val quizId: String,
    val quizTitle: String,
    val sourceType: String,
    val score: Int,
    val totalQuestions: Int,
    val languageCode: String,
    val difficulty: String,
    val wrongCount: Int,
    val wrongSummaryJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_failures")
data class SyncFailureEntity(
    @PrimaryKey val id: String,
    val translationCode: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val attempts: Int,
    val lastError: String,
    val updatedAt: Long = System.currentTimeMillis()
)
