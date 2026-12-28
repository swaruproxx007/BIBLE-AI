package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.BibleVerseEntity

/**
 * Centralized native Android sharing and attribution helper for BIBLE AI.
 *
 * APP_SHARE_URL is intentionally blank until a verified Google Play Store listing URL
 * is configured; never invent a placeholder or broken link.
 */
object BibleShareHelper {
    const val APP_NAME: String = "BIBLE AI"
    const val ORGANIZATION_NAME: String = "Armor Of The Lord Ministries"
    const val PACKAGE_NAME: String = "com.aistudio.bibleai.kvrtxm"

    /**
     * Configure with the real published Google Play URL once live.
     * Left empty by default so no fabricated/broken URL is ever shared.
     */
    const val APP_SHARE_URL: String = ""

    const val DEFAULT_CHOOSER_TITLE: String = "Share with"

    private fun appendUrlIfConfigured(builder: StringBuilder, label: String? = null) {
        if (APP_SHARE_URL.isNotBlank()) {
            builder.append("\n")
            if (!label.isNullOrBlank()) {
                builder.append(label).append("\n")
            }
            builder.append(APP_SHARE_URL.trim())
        }
    }

    fun formatBibleVerse(
        verseText: String,
        reference: String,
        translationName: String
    ): String {
        val sb = StringBuilder()
        sb.append(verseText.trim())
        sb.append("\n\n— ").append(reference.trim())
        if (translationName.isNotBlank()) {
            sb.append("\n— ").append(translationName.trim())
        }
        sb.append("\n\nShared via ").append(APP_NAME)
        sb.append("\n\nMade by ").append(ORGANIZATION_NAME)
        appendUrlIfConfigured(sb, "\nGet $APP_NAME:")
        return sb.toString()
    }

    fun formatBibleChapter(
        bookName: String,
        chapter: Int,
        translationName: String,
        verses: List<BibleVerseEntity>,
        maxVerses: Int = 20
    ): String {
        val snippet = verses.take(maxVerses).joinToString("\n") { "${it.verse}. ${it.text.trim()}" }
        val suffix = if (verses.size > maxVerses) "\n…(${verses.size - maxVerses} more verses in $APP_NAME)" else ""
        val sb = StringBuilder()
        sb.append("$bookName $chapter")
        if (translationName.isNotBlank()) sb.append(" ($translationName)")
        sb.append("\n\n").append(snippet).append(suffix)
        sb.append("\n\n— $bookName $chapter")
        if (translationName.isNotBlank()) sb.append("\n— $translationName")
        sb.append("\n\nShared via ").append(APP_NAME)
        sb.append("\n\nMade by ").append(ORGANIZATION_NAME)
        appendUrlIfConfigured(sb, "\nGet $APP_NAME:")
        return sb.toString()
    }

    fun formatComparison(
        bookName: String,
        chapter: Int,
        rows: List<AlignedVerseRow>,
        selectedCodes: List<String>,
        translationNamesByCode: Map<String, String> = emptyMap(),
        maxVerses: Int = 5
    ): String {
        val body = rows.take(maxVerses).joinToString("\n\n") { row ->
            val lines = selectedCodes.mapNotNull { code ->
                val txt = row.textsByTranslation[code]?.trim()
                if (txt.isNullOrEmpty()) null else {
                    val full = translationNamesByCode[code]
                    val label = if (!full.isNullOrBlank() && full != code) "$code ($full)" else code
                    "$label: $txt"
                }
            }
            if (lines.isEmpty()) "$bookName $chapter:${row.verse}"
            else "$bookName $chapter:${row.verse}\n" + lines.joinToString("\n")
        }
        val sb = StringBuilder()
        sb.append("$bookName $chapter — Translation Comparison\n\n")
        sb.append(body.ifBlank { "Compare translations side by side in $APP_NAME." })
        sb.append("\n\nShared via ").append(APP_NAME)
        sb.append("\n\nMade by ").append(ORGANIZATION_NAME)
        appendUrlIfConfigured(sb, "\nGet $APP_NAME:")
        return sb.toString()
    }

    fun formatAiTeaching(content: String): String {
        val sb = StringBuilder()
        sb.append(content.trim())
        sb.append("\n\nLearn more with ").append(APP_NAME).append(".")
        sb.append("\n\nMade by ").append(ORGANIZATION_NAME)
        appendUrlIfConfigured(sb)
        return sb.toString()
    }

    fun formatGeneral(content: String, heading: String? = null): String {
        val sb = StringBuilder()
        if (!heading.isNullOrBlank()) {
            sb.append(heading.trim()).append("\n\n")
        }
        sb.append(content.trim())
        sb.append("\n\nShared via ").append(APP_NAME)
        sb.append("\n\nMade by ").append(ORGANIZATION_NAME)
        appendUrlIfConfigured(sb, "\nGet $APP_NAME:")
        return sb.toString()
    }

    fun formatAppShare(): String {
        val sb = StringBuilder()
        sb.append(APP_NAME).append(" — Read • Listen • Watch • Learn • Pray • Grow")
        sb.append("\n\nRead Scripture offline in 20 languages, listen to Audio Bible, compare translations, study with AI Bible Teacher, watch Video Classes, take quizzes, and grow in faith.")
        sb.append("\n\nMade by ").append(ORGANIZATION_NAME)
        appendUrlIfConfigured(sb, "\nGet $APP_NAME:")
        return sb.toString()
    }

    fun shareText(
        context: Context,
        text: String,
        chooserTitle: String = DEFAULT_CHOOSER_TITLE
    ): Boolean {
        if (text.isBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, APP_NAME)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        }.getOrDefault(false)
    }

    fun shareContentUri(
        context: Context,
        contentUri: Uri,
        mimeType: String,
        captionText: String? = null,
        chooserTitle: String = DEFAULT_CHOOSER_TITLE
    ): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            if (!captionText.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, captionText)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
        true
    }.getOrDefault(false)

    fun copyText(context: Context, label: String, text: String): Boolean {
        if (text.isBlank()) return false
        return runCatching {
            val cm = context.getSystemService(ClipboardManager::class.java) ?: return@runCatching false
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }
}
