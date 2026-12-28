package com.example.data

import com.example.data.local.SeedScriptureData

data class ParsedScriptureRef(
    val displayLabel: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verse: Int? = null
)

/**
 * Extracts clickable canonical Bible references (e.g. "Psalm 23:1", "John 3:16",
 * "1 Corinthians 13", "Romans 8:28-30") so tapping a chip opens the exact chapter in Reader.
 */
object ScriptureReferenceParser {

    private val bookAliases: Map<String, Pair<String, String>> by lazy {
        val map = mutableMapOf<String, Pair<String, String>>()
        SeedScriptureData.books.forEach { b ->
            val pair = b.bookId to b.name
            map[b.name.lowercase()] = pair
            map[b.bookId.lowercase()] = pair
        }
        // Common singular/abbreviated aliases
        map["psalm"] = "PSA" to "Psalms"
        map["ps"] = "PSA" to "Psalms"
        map["gen"] = "GEN" to "Genesis"
        map["exo"] = "EXO" to "Exodus"
        map["exod"] = "EXO" to "Exodus"
        map["lev"] = "LEV" to "Leviticus"
        map["num"] = "NUM" to "Numbers"
        map["deut"] = "DEU" to "Deuteronomy"
        map["josh"] = "JOS" to "Joshua"
        map["judg"] = "JDG" to "Judges"
        map["prov"] = "PRO" to "Proverbs"
        map["eccl"] = "ECC" to "Ecclesiastes"
        map["isa"] = "ISA" to "Isaiah"
        map["jer"] = "JER" to "Jeremiah"
        map["ezek"] = "EZK" to "Ezekiel"
        map["dan"] = "DAN" to "Daniel"
        map["matt"] = "MAT" to "Matthew"
        map["mk"] = "MRK" to "Mark"
        map["lk"] = "LUK" to "Luke"
        map["jn"] = "JHN" to "John"
        map["rom"] = "ROM" to "Romans"
        map["1 cor"] = "1CO" to "1 Corinthians"
        map["2 cor"] = "2CO" to "2 Corinthians"
        map["gal"] = "GAL" to "Galatians"
        map["eph"] = "EPH" to "Ephesians"
        map["phil"] = "PHP" to "Philippians"
        map["col"] = "COL" to "Colossians"
        map["1 thess"] = "1TH" to "1 Thessalonians"
        map["2 thess"] = "2TH" to "2 Thessalonians"
        map["1 tim"] = "1TI" to "1 Timothy"
        map["2 tim"] = "2TI" to "2 Timothy"
        map["heb"] = "HEB" to "Hebrews"
        map["jas"] = "JAS" to "James"
        map["1 pet"] = "1PE" to "1 Peter"
        map["2 pet"] = "2PE" to "2 Peter"
        map["1 jn"] = "1JN" to "1 John"
        map["rev"] = "REV" to "Revelation"
        map["song of solomon"] = "SNG" to "Song of Solomon"
        map
    }

    private val refRegex: Regex by lazy {
        val sortedKeys = bookAliases.keys
            .filter { it.length >= 2 }
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        Regex("\\b($sortedKeys)\\.?\\s+(\\d{1,3})(?::(\\d{1,3})(?:\\s*[-–]\\s*\\d{1,3})?)?", RegexOption.IGNORE_CASE)
    }

    private val chapterCountByBookId: Map<String, Int> by lazy {
        SeedScriptureData.books.associate { it.bookId to it.chapterCount }
    }

    fun extractReferences(text: String, maxCount: Int = 8): List<ParsedScriptureRef> {
        if (text.isBlank()) return emptyList()
        val seen = mutableSetOf<String>()
        val results = mutableListOf<ParsedScriptureRef>()
        refRegex.findAll(text).forEach { match ->
            if (results.size >= maxCount) return@forEach
            val rawBook = match.groupValues[1].lowercase().trim()
            val mapped = bookAliases[rawBook] ?: return@forEach
            val ch = match.groupValues[2].toIntOrNull() ?: return@forEach
            val maxCh = chapterCountByBookId[mapped.first] ?: 150
            if (ch !in 1..maxCh) return@forEach
            val verse = match.groupValues[3].toIntOrNull()
            val key = "${mapped.first}_${ch}_${verse ?: 0}"
            if (seen.add(key)) {
                val label = if (verse != null) "${mapped.second} $ch:$verse" else "${mapped.second} $ch"
                results.add(
                    ParsedScriptureRef(
                        displayLabel = label,
                        bookId = mapped.first,
                        bookName = mapped.second,
                        chapter = ch,
                        verse = verse
                    )
                )
            }
        }
        return results
    }

    fun parseSingle(referenceText: String): ParsedScriptureRef? =
        extractReferences(referenceText, maxCount = 1).firstOrNull()
}
