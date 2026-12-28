package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BibleDatabase
import com.example.data.local.ChapterBookmarkEntity
import com.example.data.local.FavoriteVerseEntity
import com.example.data.local.StudyHistoryEntity
import com.example.data.local.TranslationImportStatus
import com.example.data.local.VerseBookmarkEntity
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.VerseNoteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BibleDatabaseMigrationTest {

    private fun openRawDb(context: Context, name: String, version: Int, onCreate: (SupportSQLiteDatabase) -> Unit): SupportSQLiteOpenHelper {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) = onCreate(db)
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config)
    }

    @Test
    fun `migration from v1 (v00_1_2) to v3 preserves existing verses and initializes study tables`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migrate_v1_to_v3.db"
        context.deleteDatabase(dbName)

        val helper = openRawDb(context, dbName, 1) { db ->
            db.execSQL(
                "CREATE TABLE `bible_books` (`bookId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `testament` TEXT NOT NULL, `category` TEXT NOT NULL, `chapterCount` INTEGER NOT NULL, `shortSummary` TEXT NOT NULL, `hasOfflineChapters` INTEGER NOT NULL, PRIMARY KEY(`bookId`))"
            )
            db.execSQL(
                "CREATE TABLE `bible_translations` (`code` TEXT NOT NULL, `name` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `languageLabel` TEXT NOT NULL, `publisher` TEXT NOT NULL, `copyrightOwner` TEXT NOT NULL, `licenseInfo` TEXT NOT NULL, `permissionStatus` TEXT NOT NULL, `availabilityStatus` TEXT NOT NULL, `importedChaptersNote` TEXT NOT NULL, PRIMARY KEY(`code`))"
            )
            db.execSQL(
                "CREATE TABLE `bible_verses` (`translationCode` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`translationCode`, `bookId`, `chapter`, `verse`))"
            )
            db.execSQL("CREATE INDEX `index_bible_verses_bookId_chapter` ON `bible_verses` (`bookId`, `chapter`)")
            db.execSQL("CREATE INDEX `index_bible_verses_translationCode_bookId_chapter` ON `bible_verses` (`translationCode`, `bookId`, `chapter`)")

            db.execSQL("INSERT INTO `bible_books` VALUES ('PSA', 19, 'Psalms', 'OT', 'Wisdom', 150, 'Songs of praise', 1)")
            db.execSQL("INSERT INTO `bible_verses` VALUES ('KJV', 'PSA', 'Psalms', 23, 1, 'The LORD is my shepherd; I shall not want.')")
        }
        helper.writableDatabase.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, BibleDatabase::class.java, dbName)
            .addMigrations(BibleDatabase.MIGRATION_1_2, BibleDatabase.MIGRATION_2_3, BibleDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val verses = roomDb.bibleDao().getChapterVersesSync("KJV", "PSA", 23)
        assertEquals(1, verses.size)
        assertEquals("The LORD is my shepherd; I shall not want.", verses.first().text)

        roomDb.bibleDao().upsertVerseBookmark(
            VerseBookmarkEntity(
                id = "PSA_23_1_KJV",
                bookId = "PSA",
                bookName = "Psalms",
                chapter = 23,
                verse = 1,
                translationCode = "KJV",
                text = verses.first().text,
                folder = "Daily"
            )
        )
        assertEquals("Daily", roomDb.bibleDao().observeVerseBookmarks().first().first().folder)

        roomDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `migration from v2 (v00_1_3) to v3 preserves user study data and supports new study features`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migrate_v2_to_v3.db"
        context.deleteDatabase(dbName)

        val helper = openRawDb(context, dbName, 2) { db ->
            db.execSQL(
                "CREATE TABLE `bible_books` (`bookId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `testament` TEXT NOT NULL, `category` TEXT NOT NULL, `chapterCount` INTEGER NOT NULL, `shortSummary` TEXT NOT NULL, `hasOfflineChapters` INTEGER NOT NULL, PRIMARY KEY(`bookId`))"
            )
            db.execSQL(
                "CREATE TABLE `bible_translations` (`code` TEXT NOT NULL, `name` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `languageLabel` TEXT NOT NULL, `publisher` TEXT NOT NULL, `copyrightOwner` TEXT NOT NULL, `licenseInfo` TEXT NOT NULL, `permissionStatus` TEXT NOT NULL, `availabilityStatus` TEXT NOT NULL, `importedChaptersNote` TEXT NOT NULL, PRIMARY KEY(`code`))"
            )
            db.execSQL(
                "CREATE TABLE `bible_verses` (`translationCode` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`translationCode`, `bookId`, `chapter`, `verse`))"
            )
            db.execSQL("CREATE INDEX `index_bible_verses_bookId_chapter` ON `bible_verses` (`bookId`, `chapter`)")
            db.execSQL("CREATE INDEX `index_bible_verses_translationCode_bookId_chapter` ON `bible_verses` (`translationCode`, `bookId`, `chapter`)")
            db.execSQL(
                "CREATE TABLE `favorite_verses` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `translationCode` TEXT NOT NULL, `text` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `verse_highlights` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `colorHex` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `verse_notes` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `content` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `chapter_bookmarks` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `translationCode` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `video_lesson_progress` (`lessonId` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `lastSceneIndex` INTEGER NOT NULL, `totalScenes` INTEGER NOT NULL, `progressPercent` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `subtitleLanguageCode` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))"
            )
            db.execSQL(
                "CREATE TABLE `quiz_results` (`id` TEXT NOT NULL, `quizId` TEXT NOT NULL, `quizTitle` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `score` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `languageCode` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `wrongCount` INTEGER NOT NULL, `wrongSummaryJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `sync_failures` (`id` TEXT NOT NULL, `translationCode` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `attempts` INTEGER NOT NULL, `lastError` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )

            db.execSQL("INSERT INTO `favorite_verses` VALUES ('JHN_3_16_KJV', 'JHN', 'John', 3, 16, 'KJV', 'For God so loved the world...', 1000)")
            db.execSQL("INSERT INTO `verse_highlights` VALUES ('JHN_3_16', 'JHN', 3, 16, 'gold', 2000)")
            db.execSQL("INSERT INTO `verse_notes` VALUES ('JHN_3_16', 'JHN', 'John', 3, 16, 'Core gospel promise', 3000)")
            db.execSQL("INSERT INTO `chapter_bookmarks` VALUES ('JHN_3', 'JHN', 'John', 3, 'KJV', 4000)")
        }
        helper.writableDatabase.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, BibleDatabase::class.java, dbName)
            .addMigrations(BibleDatabase.MIGRATION_1_2, BibleDatabase.MIGRATION_2_3, BibleDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val dao = roomDb.bibleDao()
        val favs = dao.observeFavoriteVerses().first()
        val highlights = dao.observeVerseHighlights().first()
        val notes = dao.observeVerseNotes().first()
        val chBookmarks = dao.observeChapterBookmarks().first()

        assertEquals(1, favs.size)
        assertEquals("JHN_3_16_KJV", favs.first().id)
        assertEquals(1, highlights.size)
        assertEquals("gold", highlights.first().colorHex)
        assertEquals(1, notes.size)
        assertEquals("VERSE", notes.first().noteType)
        assertEquals(3000L, notes.first().createdAt)
        assertEquals(1, chBookmarks.size)
        assertEquals("General", chBookmarks.first().folder)

        // Verify chapter note, note editing, search, folder move, and study history
        dao.upsertVerseNote(
            VerseNoteEntity(
                id = "CH_JHN_3_0",
                bookId = "JHN",
                bookName = "John",
                chapter = 3,
                verse = 0,
                content = "Born again discourse with Nicodemus",
                noteType = "CHAPTER"
            )
        )
        dao.updateVerseNoteContent("JHN_3_16", "Updated gospel reflection", System.currentTimeMillis())
        val searchHits = dao.searchVerseNotes("Nicodemus").first()
        assertEquals(1, searchHits.size)
        assertTrue(searchHits.first().verse == 0)

        dao.updateChapterBookmarkFolder("JHN_3", "Study", System.currentTimeMillis())
        assertEquals("Study", dao.observeChapterBookmarks().first().first().folder)

        dao.upsertStudyHistory(
            StudyHistoryEntity(
                id = "CH_JHN_3",
                entryType = "CHAPTER",
                bookId = "JHN",
                bookName = "John",
                chapter = 3,
                actionLabel = "Read"
            )
        )
        assertEquals(1, dao.observeStudyHistory().first().size)

        // Verify delete does not touch other items
        dao.upsertFavoriteVerse(FavoriteVerseEntity("PSA_23_1_KJV", "PSA", "Psalms", 23, 1, "KJV", "The Lord is my shepherd"))
        dao.deleteFavoriteVerse("JHN_3_16_KJV")
        assertEquals(1, dao.observeFavoriteVerses().first().size)
        dao.upsertChapterBookmark(
            ChapterBookmarkEntity(
                id = "PSA_23",
                bookId = "PSA",
                bookName = "Psalms",
                chapter = 23,
                translationCode = "KJV",
                folder = "Prayer"
            )
        )
        dao.upsertVerseHighlight(
            VerseHighlightEntity(
                id = "PSA_23_1",
                bookId = "PSA",
                chapter = 23,
                verse = 1,
                colorHex = "emerald",
                bookName = "Psalms",
                translationCode = "KJV",
                verseText = "The Lord is my shepherd"
            )
        )
        assertEquals(2, dao.observeVerseHighlights().first().size)

        roomDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `migration from v3 (v00_1_4) to v4 (v00_1_5) preserves study data and adds translation import status columns`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migrate_v3_to_v4.db"
        context.deleteDatabase(dbName)

        val helper = openRawDb(context, dbName, 3) { db ->
            db.execSQL(
                "CREATE TABLE `bible_books` (`bookId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `testament` TEXT NOT NULL, `category` TEXT NOT NULL, `chapterCount` INTEGER NOT NULL, `shortSummary` TEXT NOT NULL, `hasOfflineChapters` INTEGER NOT NULL, PRIMARY KEY(`bookId`))"
            )
            db.execSQL(
                "CREATE TABLE `bible_translations` (`code` TEXT NOT NULL, `name` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `languageLabel` TEXT NOT NULL, `publisher` TEXT NOT NULL, `copyrightOwner` TEXT NOT NULL, `licenseInfo` TEXT NOT NULL, `permissionStatus` TEXT NOT NULL, `availabilityStatus` TEXT NOT NULL, `importedChaptersNote` TEXT NOT NULL, PRIMARY KEY(`code`))"
            )
            db.execSQL(
                "CREATE TABLE `bible_verses` (`translationCode` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`translationCode`, `bookId`, `chapter`, `verse`))"
            )
            db.execSQL("CREATE INDEX `index_bible_verses_bookId_chapter` ON `bible_verses` (`bookId`, `chapter`)")
            db.execSQL("CREATE INDEX `index_bible_verses_translationCode_bookId_chapter` ON `bible_verses` (`translationCode`, `bookId`, `chapter`)")
            db.execSQL(
                "CREATE TABLE `favorite_verses` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `translationCode` TEXT NOT NULL, `text` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `verse_highlights` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `colorHex` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `bookName` TEXT NOT NULL DEFAULT '', `translationCode` TEXT NOT NULL DEFAULT '', `verseText` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `verse_notes` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `content` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `noteType` TEXT NOT NULL DEFAULT 'VERSE', `createdAt` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `chapter_bookmarks` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `translationCode` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL DEFAULT 'General', PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `verse_bookmarks` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `translationCode` TEXT NOT NULL, `text` TEXT NOT NULL, `folder` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `study_history` (`id` TEXT NOT NULL, `entryType` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `verse` INTEGER NOT NULL, `translationCode` TEXT NOT NULL, `previewText` TEXT NOT NULL, `actionLabel` TEXT NOT NULL, `visitedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `video_lesson_progress` (`lessonId` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `lastSceneIndex` INTEGER NOT NULL, `totalScenes` INTEGER NOT NULL, `progressPercent` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `subtitleLanguageCode` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))"
            )
            db.execSQL(
                "CREATE TABLE `quiz_results` (`id` TEXT NOT NULL, `quizId` TEXT NOT NULL, `quizTitle` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `score` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `languageCode` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `wrongCount` INTEGER NOT NULL, `wrongSummaryJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `sync_failures` (`id` TEXT NOT NULL, `translationCode` TEXT NOT NULL, `bookId` TEXT NOT NULL, `bookName` TEXT NOT NULL, `chapter` INTEGER NOT NULL, `attempts` INTEGER NOT NULL, `lastError` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )

            db.execSQL("INSERT INTO `bible_translations` VALUES ('KJV', 'King James Version', 'en', 'English', 'Public Domain', 'Public Domain', 'PD', 'VERIFIED', 'AVAILABLE', 'Sample')")
            db.execSQL("INSERT INTO `bible_verses` VALUES ('KJV', 'GEN', 'Genesis', 1, 1, 'In the beginning God created the heaven and the earth.')")
            db.execSQL("INSERT INTO `favorite_verses` VALUES ('GEN_1_1_KJV', 'GEN', 'Genesis', 1, 1, 'KJV', 'In the beginning God created the heaven and the earth.', 5000)")
        }
        helper.writableDatabase.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, BibleDatabase::class.java, dbName)
            .addMigrations(BibleDatabase.MIGRATION_1_2, BibleDatabase.MIGRATION_2_3, BibleDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val dao = roomDb.bibleDao()
        val tr = dao.getAllTranslationsSync().first()
        assertEquals("KJV", tr.code)
        assertEquals(TranslationImportStatus.NOT_STARTED, tr.importStatus)
        assertEquals(0, tr.importedChaptersCount)
        assertEquals(1189, tr.totalChaptersCount)
        assertEquals("", tr.lastError)

        assertEquals(1, dao.observeFavoriteVerses().first().size)
        assertEquals(1, dao.getChapterVersesSync("KJV", "GEN", 1).size)

        roomDb.close()
        context.deleteDatabase(dbName)
    }
}
