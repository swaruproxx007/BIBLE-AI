package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BibleBookEntity::class,
        TranslationEntity::class,
        BibleVerseEntity::class,
        FavoriteVerseEntity::class,
        VerseHighlightEntity::class,
        VerseNoteEntity::class,
        ChapterBookmarkEntity::class,
        VerseBookmarkEntity::class,
        StudyHistoryEntity::class,
        VideoLessonProgressEntity::class,
        QuizResultEntity::class,
        SyncFailureEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class BibleDatabase : RoomDatabase() {
    abstract fun bibleDao(): BibleDao

    companion object {
        @Volatile
        private var INSTANCE: BibleDatabase? = null

        /**
         * Safe non-destructive migration preserving all existing cached Bible verses and translations
         * while adding v00.1.3 offline study tools, video progress, quiz history, and sync recovery tables.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_verses` (
                        `id` TEXT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `bookName` TEXT NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `translationCode` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verse_highlights` (
                        `id` TEXT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verse_notes` (
                        `id` TEXT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `bookName` TEXT NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chapter_bookmarks` (
                        `id` TEXT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `bookName` TEXT NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `translationCode` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `video_lesson_progress` (
                        `lessonId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `lastSceneIndex` INTEGER NOT NULL,
                        `totalScenes` INTEGER NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `subtitleLanguageCode` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`lessonId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quiz_results` (
                        `id` TEXT NOT NULL,
                        `quizId` TEXT NOT NULL,
                        `quizTitle` TEXT NOT NULL,
                        `sourceType` TEXT NOT NULL,
                        `score` INTEGER NOT NULL,
                        `totalQuestions` INTEGER NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `difficulty` TEXT NOT NULL,
                        `wrongCount` INTEGER NOT NULL,
                        `wrongSummaryJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_failures` (
                        `id` TEXT NOT NULL,
                        `translationCode` TEXT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `bookName` TEXT NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `attempts` INTEGER NOT NULL,
                        `lastError` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Safe non-destructive migration for v00.1.4 preserving all existing Bible verses,
         * favourites, highlights, notes, and chapter bookmarks from v00.1.2 and v00.1.3.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `verse_highlights` ADD COLUMN `bookName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `verse_highlights` ADD COLUMN `translationCode` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `verse_highlights` ADD COLUMN `verseText` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `verse_notes` ADD COLUMN `noteType` TEXT NOT NULL DEFAULT 'VERSE'")
                db.execSQL("ALTER TABLE `verse_notes` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `verse_notes` SET `createdAt` = `updatedAt` WHERE `createdAt` = 0")

                db.execSQL("ALTER TABLE `chapter_bookmarks` ADD COLUMN `folder` TEXT NOT NULL DEFAULT 'General'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verse_bookmarks` (
                        `id` TEXT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `bookName` TEXT NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `translationCode` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `folder` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_history` (
                        `id` TEXT NOT NULL,
                        `entryType` TEXT NOT NULL,
                        `bookId` TEXT NOT NULL,
                        `bookName` TEXT NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `translationCode` TEXT NOT NULL,
                        `previewText` TEXT NOT NULL,
                        `actionLabel` TEXT NOT NULL,
                        `visitedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Safe non-destructive migration for v00.1.5 preserving all existing Bible verses,
         * translations, and personal study data while adding accurate import tracking columns.
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `bible_translations` ADD COLUMN `importStatus` TEXT NOT NULL DEFAULT 'NOT_STARTED'")
                db.execSQL("ALTER TABLE `bible_translations` ADD COLUMN `importedChaptersCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `bible_translations` ADD COLUMN `totalChaptersCount` INTEGER NOT NULL DEFAULT 1189")
                db.execSQL("ALTER TABLE `bible_translations` ADD COLUMN `lastError` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `bible_translations` ADD COLUMN `lastUpdatedAt` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): BibleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BibleDatabase::class.java,
                    "bible_ai_scripture.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
