package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BibleRepository
import com.example.data.BibleShareHelper
import com.example.data.BibleTranslationParser
import com.example.data.local.BibleDatabase
import com.example.data.local.BibleVerseEntity
import com.example.data.local.SeedScriptureData
import com.example.data.local.TranslationImportStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BibleTranslationAndShareTest {

    @Test
    fun `bibleApiBookName maps all 66 canonical books cleanly including Song of Solomon`() {
        assertEquals(66, SeedScriptureData.books.size)
        assertEquals(1189, SeedScriptureData.books.sumOf { it.chapterCount })
        assertEquals("Song of Solomon", BibleTranslationParser.bibleApiBookName("SNG", "Song of Songs"))
        assertEquals("Psalms", BibleTranslationParser.bibleApiBookName("PSA", "Psalm"))
        assertEquals("1 John", BibleTranslationParser.bibleApiBookName("1JN", "1John"))
        assertEquals("Genesis", BibleTranslationParser.bibleApiBookName("GEN", "Genesis"))
        assertEquals("Revelation", BibleTranslationParser.bibleApiBookName("REV", "Revelation"))
    }

    @Test
    fun `parseBibleApiResponse validates, trims, deduplicates, and ignores malformed payloads`() {
        val sampleJson = """
            {
              "reference": "John 3",
              "verses": [
                {"verse": 16, "text": "  For God\nso   loved the world.  "},
                {"verse": 16, "text": "Duplicate verse 16 override"},
                {"verse": 0, "text": "Invalid verse zero"},
                {"verse": 17, "text": ""}
              ]
            }
        """.trimIndent()

        val parsed = BibleTranslationParser.parseBibleApiResponse(
            body = sampleJson,
            translationCode = "web",
            bookId = "JHN",
            bookName = "John",
            chapter = 3
        )
        assertEquals(1, parsed.size)
        assertEquals("WEB", parsed.first().translationCode)
        assertEquals(16, parsed.first().verse)
        assertEquals("Duplicate verse 16 override", parsed.first().text)

        assertTrue(BibleTranslationParser.parseBibleApiResponse("", "KJV", "GEN", "Genesis", 1).isEmpty())
        assertTrue(BibleTranslationParser.parseBibleApiResponse("<html>503</html>", "KJV", "GEN", "Genesis", 1).isEmpty())
    }

    @Test
    fun `parseAiTranslatedChapterJson strips markdown fences and aligns strictly to source verse numbers`() {
        val source = listOf(
            BibleVerseEntity("KJV", "PSA", "Psalms", 23, 1, "The LORD is my shepherd; I shall not want."),
            BibleVerseEntity("KJV", "PSA", "Psalms", 23, 2, "He maketh me to lie down in green pastures.")
        )
        val fenced = """
            ```json
            {"verses":[
              {"verse":1,"text":"యెహోవా నా కాపరి; నాకు లేమి కలుగదు."},
              {"verse":99,"text":"Invented verse that must be ignored"}
            ]}
            ```
        """.trimIndent()

        val out = BibleTranslationParser.parseAiTranslatedChapterJson(
            rawJson = fenced,
            targetTranslationCode = "tel_ai",
            bookId = "PSA",
            bookName = "Psalms",
            chapter = 23,
            sourceEnglishVerses = source
        )
        assertEquals(1, out.size)
        assertEquals("TEL_AI", out.first().translationCode)
        assertEquals(1, out.first().verse)
    }

    @Test
    fun `BibleShareHelper formats all content types with exact branding and no fabricated URL`() {
        val verse = BibleShareHelper.formatBibleVerse("The Lord is my shepherd.", "Psalms 23:1", "KJV")
        assertTrue(verse.contains("Shared via BIBLE AI"))
        assertTrue(verse.contains("Made by Armor Of The Lord Ministries"))
        assertFalse(verse.contains("http://"))
        assertFalse(verse.contains("https://"))

        val ai = BibleShareHelper.formatAiTeaching("Grace is God's unmerited favor.")
        assertTrue(ai.contains("Learn more with BIBLE AI."))
        assertTrue(ai.contains("Made by Armor Of The Lord Ministries"))

        val appShare = BibleShareHelper.formatAppShare()
        assertTrue(appShare.contains("BIBLE AI"))
        assertTrue(appShare.contains("Made by Armor Of The Lord Ministries"))
        assertFalse(appShare.contains("play.google.com"))
    }

    @Test
    fun `saveChapterAndUpdateStatus updates Room atomically and ensureSeeded preserves live status`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BibleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = BibleRepository(db.bibleDao())

        repo.ensureSeeded()
        val initialTranslations = db.bibleDao().getAllTranslationsSync()
        assertEquals(22, initialTranslations.size)

        // Persist WEB John 3:16 and verify status becomes IMPORTED with chapter count 1.
        repo.saveTranslatedChapter(
            listOf(
                BibleVerseEntity("WEB", "JHN", "John", 3, 16, "For God so loved the world..."),
                BibleVerseEntity("KJV", "JHN", "John", 3, 16, "For God so loved the world..."),
                BibleVerseEntity("KJV", "JHN", "John", 3, 17, "For God sent not his Son...")
            )
        )
        // Re-running ensureSeeded must NOT wipe live translation statuses/errors.
        repo.updateTranslationImportStatus("ASV", TranslationImportStatus.FAILED, "HTTP 503 temporary outage")
        repo.ensureSeeded()

        val after = db.bibleDao().getAllTranslationsSync().associateBy { it.code }
        assertEquals(TranslationImportStatus.IMPORTED, after["WEB"]?.importStatus)
        assertTrue((after["WEB"]?.importedChaptersCount ?: 0) >= 1)
        assertEquals(TranslationImportStatus.FAILED, after["ASV"]?.importStatus)
        assertEquals("HTTP 503 temporary outage", after["ASV"]?.lastError)

        // Comparison alignment on an unseeded chapter handles missing verses cleanly without shifting numbers.
        repo.saveTranslatedChapter(
            listOf(
                BibleVerseEntity("KJV", "ACT", "Acts", 1, 1, "The former treatise have I made..."),
                BibleVerseEntity("WEB", "ACT", "Acts", 1, 1, "The first treatise I wrote..."),
                BibleVerseEntity("KJV", "ACT", "Acts", 1, 2, "Until the day in which he was taken up...")
            )
        )
        val aligned = repo.getAlignedComparison("ACT", 1, listOf("KJV", "WEB", "ASV"))
        assertEquals(2, aligned.size)
        assertEquals(1, aligned[0].verse)
        assertTrue(aligned[0].textsByTranslation.containsKey("KJV"))
        assertTrue(aligned[0].textsByTranslation.containsKey("WEB"))
        assertFalse(aligned[0].textsByTranslation.containsKey("ASV"))
        assertEquals(2, aligned[1].verse)
        assertTrue(aligned[1].textsByTranslation.containsKey("KJV"))
        assertFalse(aligned[1].textsByTranslation.containsKey("WEB"))
        assertFalse(aligned[1].textsByTranslation.containsKey("ASV"))

        db.close()
    }
}
