package com.example.data

import com.example.data.local.BibleVerseEntity
import org.json.JSONObject

/**
 * Pure-Kotlin parser and mapper for public-domain bible-api.com responses
 * and AI-assisted multilingual translation JSON payloads.
 * Strictly validates verse numbers, trims whitespace, strips accidental fences,
 * and deduplicates records without inventing missing verses.
 */
object BibleTranslationParser {

    val PUBLIC_DOMAIN_CODES: Set<String> = setOf("KJV", "WEB", "ASV")

    fun isPublicDomainCode(code: String): Boolean = code.uppercase() in PUBLIC_DOMAIN_CODES

    fun apiSlugForCode(code: String): String? = when (code.uppercase()) {
        "KJV" -> "kjv"
        "WEB" -> "web"
        "ASV" -> "asv"
        else -> null
    }

    /**
     * Maps canonical book IDs/names to exact identifiers accepted by bible-api.com.
     */
    fun bibleApiBookName(bookId: String, bookName: String): String = when (bookId.uppercase()) {
        "SNG" -> "Song of Solomon"
        "PSA" -> "Psalms"
        "1SA" -> "1 Samuel"
        "2SA" -> "2 Samuel"
        "1KI" -> "1 Kings"
        "2KI" -> "2 Kings"
        "1CH" -> "1 Chronicles"
        "2CH" -> "2 Chronicles"
        "1CO" -> "1 Corinthians"
        "2CO" -> "2 Corinthians"
        "1TH" -> "1 Thessalonians"
        "2TH" -> "2 Thessalonians"
        "1TI" -> "1 Timothy"
        "2TI" -> "2 Timothy"
        "1PE" -> "1 Peter"
        "2PE" -> "2 Peter"
        "1JN" -> "1 John"
        "2JN" -> "2 John"
        "3JN" -> "3 John"
        else -> bookName.trim()
    }

    fun parseBibleApiResponse(
        body: String,
        translationCode: String,
        bookId: String,
        bookName: String,
        chapter: Int
    ): List<BibleVerseEntity> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return emptyList()

        val json = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
        val versesArr = json.optJSONArray("verses") ?: return emptyList()

        val deduped = LinkedHashMap<Int, BibleVerseEntity>()
        val normalizedCode = translationCode.uppercase()
        for (i in 0 until versesArr.length()) {
            val item = versesArr.optJSONObject(i) ?: continue
            val vNum = item.optInt("verse", -1)
            val text = item.optString("text", "")
                .replace("\r", " ")
                .replace("\n", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (vNum > 0 && text.isNotEmpty()) {
                deduped[vNum] = BibleVerseEntity(
                    translationCode = normalizedCode,
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = vNum,
                    text = text
                )
            }
        }
        return deduped.values.sortedBy { it.verse }
    }

    fun stripMarkdownJsonFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    fun parseAiTranslatedChapterJson(
        rawJson: String,
        targetTranslationCode: String,
        bookId: String,
        bookName: String,
        chapter: Int,
        sourceEnglishVerses: List<BibleVerseEntity>
    ): List<BibleVerseEntity> {
        val cleaned = stripMarkdownJsonFences(rawJson)
        if (cleaned.isEmpty()) return emptyList()

        val obj = runCatching { JSONObject(cleaned) }.getOrNull() ?: return emptyList()
        val arr = obj.optJSONArray("verses") ?: return emptyList()

        val byVerseNum = mutableMapOf<Int, String>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val vNum = item.optInt("verse", -1)
            val vText = item.optString("text", "")
                .replace("\r", " ")
                .replace("\n", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (vNum > 0 && vText.isNotEmpty()) {
                byVerseNum[vNum] = vText
            }
        }

        val normalizedCode = targetTranslationCode.uppercase()
        return sourceEnglishVerses
            .distinctBy { it.verse }
            .sortedBy { it.verse }
            .mapNotNull { src ->
                val translated = byVerseNum[src.verse] ?: return@mapNotNull null
                BibleVerseEntity(
                    translationCode = normalizedCode,
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = src.verse,
                    text = translated
                )
            }
    }
}
