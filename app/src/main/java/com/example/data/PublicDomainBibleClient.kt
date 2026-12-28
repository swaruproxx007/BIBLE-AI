package com.example.data

import android.util.Log
import com.example.data.local.BibleVerseEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class FetchChapterResult {
    data class Success(val verses: List<BibleVerseEntity>) : FetchChapterResult()
    data class NotAvailable(val httpCode: Int, val reason: String) : FetchChapterResult()
    data class RateLimited(val httpCode: Int, val retryAfterMs: Long, val reason: String) : FetchChapterResult()
    data class Failure(val reason: String, val isTransient: Boolean) : FetchChapterResult()
}

/**
 * Fetches genuine public-domain chapters (KJV, WEB, ASV) from the free keyless
 * bible-api.com service without EVER substituting one translation's text under another code.
 * Supports rate-limit detection (HTTP 429) and exponential backoff retries.
 */
object PublicDomainBibleClient {
    private const val TAG = "PublicDomainBible"
    private const val MAX_RETRIES = 3

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchChapterDetailed(
        bookId: String,
        bookName: String,
        chapter: Int,
        translationCode: String
    ): FetchChapterResult = withContext(Dispatchers.IO) {
        val savedCode = translationCode.uppercase()
        val apiSlug = BibleTranslationParser.apiSlugForCode(savedCode)
            ?: return@withContext FetchChapterResult.NotAvailable(
                httpCode = 0,
                reason = "$savedCode is not a direct public-domain API translation."
            )

        var lastResult: FetchChapterResult = FetchChapterResult.Failure("No response received", true)
        var backoffMs = 600L

        for (attempt in 1..MAX_RETRIES) {
            val result = executeFetchOnce(bookId, bookName, chapter, apiSlug, savedCode)
            when (result) {
                is FetchChapterResult.Success -> return@withContext result
                is FetchChapterResult.NotAvailable -> return@withContext result
                is FetchChapterResult.RateLimited -> {
                    lastResult = result
                    if (attempt < MAX_RETRIES) {
                        delay(result.retryAfterMs.coerceIn(1_000L, 10_000L))
                    }
                }
                is FetchChapterResult.Failure -> {
                    lastResult = result
                    if (!result.isTransient || attempt == MAX_RETRIES) {
                        return@withContext result
                    }
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(8_000L)
                }
            }
        }
        lastResult
    }

    suspend fun fetchChapter(
        bookId: String,
        bookName: String,
        chapter: Int,
        translationCode: String = "KJV"
    ): List<BibleVerseEntity> = when (val res = fetchChapterDetailed(bookId, bookName, chapter, translationCode)) {
        is FetchChapterResult.Success -> res.verses
        else -> emptyList()
    }

    private fun executeFetchOnce(
        bookId: String,
        bookName: String,
        chapter: Int,
        apiTranslation: String,
        savedCode: String
    ): FetchChapterResult {
        val apiBook = BibleTranslationParser.bibleApiBookName(bookId, bookName)
        val query = URLEncoder.encode("$apiBook $chapter", "UTF-8").replace("+", "%20")
        val url = "https://bible-api.com/$query?translation=$apiTranslation"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "BibleAI-Android/00.1.5")
            .header("Accept", "application/json")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    in 200..299 -> {
                        val body = response.body?.string().orEmpty()
                        val verses = BibleTranslationParser.parseBibleApiResponse(
                            body = body,
                            translationCode = savedCode,
                            bookId = bookId,
                            bookName = bookName,
                            chapter = chapter
                        )
                        if (verses.isEmpty()) {
                            FetchChapterResult.Failure("Server returned empty or unrecognized verses for $bookName $chapter ($savedCode).", false)
                        } else {
                            FetchChapterResult.Success(verses)
                        }
                    }
                    429 -> {
                        val retrySec = response.header("Retry-After")?.toLongOrNull() ?: 2L
                        Log.w(TAG, "Rate limited (429) for $savedCode $bookName $chapter")
                        FetchChapterResult.RateLimited(429, retrySec * 1000L, "Translation server busy (HTTP 429). Retrying...")
                    }
                    404 -> {
                        Log.w(TAG, "Chapter not found (404) for $savedCode $bookName $chapter")
                        FetchChapterResult.NotAvailable(404, "$savedCode chapter $bookName $chapter was not found on the source server.")
                    }
                    in 500..599 -> {
                        Log.w(TAG, "Server error (${response.code}) for $savedCode $bookName $chapter")
                        FetchChapterResult.Failure("Source server temporarily unavailable (HTTP ${response.code}).", true)
                    }
                    else -> {
                        Log.w(TAG, "HTTP ${response.code} for $savedCode $bookName $chapter")
                        FetchChapterResult.Failure("Unexpected server response (HTTP ${response.code}).", false)
                    }
                }
            }
        } catch (io: IOException) {
            Log.w(TAG, "Network error for $savedCode $bookName $chapter: ${io.message}")
            FetchChapterResult.Failure("Network connection interrupted while loading $savedCode.", true)
        } catch (e: Exception) {
            Log.w(TAG, "Error parsing $savedCode $bookName $chapter: ${e.message}")
            FetchChapterResult.Failure("Unable to parse response for $savedCode.", false)
        }
    }
}
