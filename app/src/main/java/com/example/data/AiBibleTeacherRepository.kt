package com.example.data

import android.util.Log
import com.example.data.local.BibleQuiz
import com.example.data.local.BibleVerseEntity
import com.example.data.local.DailyCalendarEntry
import com.example.data.local.QuizQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "AiBibleTeacher"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class StoryboardScene(
    val sceneNumber: Int,
    val heading: String,
    val visualTheme: String,
    val iconKey: String,
    val scriptureRef: String,
    val scriptureQuote: String,
    val narration: String,
    val keyTakeaway: String,
    val durationSec: Int
)

data class ExplainerStoryboard(
    val title: String,
    val topic: String,
    val languageCode: String,
    val youtubeQuery: String,
    val scenes: List<StoryboardScene>
)

data class GeneratedPlanPayload(
    val title: String,
    val dailyItems: List<String>
)

interface AiBibleTeacherProvider {
    val providerId: String
    val displayName: String

    suspend fun streamStudyAnswer(
        prompt: String,
        languageCode: String,
        groundedVerses: List<BibleVerseEntity>,
        onPartial: (String) -> Unit
    ): String

    suspend fun generatePracticeQuiz(
        topic: String,
        languageCode: String,
        groundedVerses: List<BibleVerseEntity>
    ): BibleQuiz

    suspend fun generateQuizBatch(
        topic: String,
        languageCode: String,
        educationClass: String,
        difficultyLevel: String,
        batchSize: Int,
        existingStems: List<String>,
        groundedVerses: List<BibleVerseEntity>
    ): List<QuizQuestion>

    suspend fun generateStoryboardExplainer(
        topic: String,
        languageCode: String,
        groundedVerses: List<BibleVerseEntity>
    ): ExplainerStoryboard

    suspend fun translateChapterVerses(
        bookId: String,
        bookName: String,
        chapter: Int,
        targetLanguageCode: String,
        targetTranslationCode: String,
        sourceEnglishVerses: List<BibleVerseEntity>
    ): List<BibleVerseEntity>

    suspend fun generateReadingPlanSchedule(
        theme: String,
        totalDays: Int,
        languageCode: String
    ): GeneratedPlanPayload

    suspend fun generateDailyReflection(
        entry: DailyCalendarEntry,
        languageCode: String
    ): String

    suspend fun translateLessonStepSubtitle(
        heading: String,
        scriptureQuote: String,
        narration: String,
        keyTakeaway: String,
        targetLanguageCode: String
    ): Triple<String, String, String>
}

/**
 * Primary production AI adapter powered by Firebase AI Logic (Gemini).
 * Uses zero client-side API keys and enforces App Check attestation.
 */
class GeminiFirebaseAiProvider : AiBibleTeacherProvider {
    override val providerId: String = "gemini_firebase_ai"
    override val displayName: String = "Gemini (Firebase AI Logic)"

    private val systemPrompt = content {
        text(
            "You are BIBLE AI Teacher, a respectful, historically grounded Christian Bible study assistant. " +
                "STRICT GROUNDING RULES:\n" +
                "1. Always cite canonical Bible references in standard form (e.g., Psalm 23:1, John 3:16, Romans 8:28) so learners can tap them directly.\n" +
                "2. Only quote Scripture directly from the provided context or clearly note when a verse is outside the currently cached chapter.\n" +
                "3. Never invent a verse reference or fabricate wording.\n" +
                "4. Always structure answers clearly step by step using these headings:\n" +
                "   • Direct Bible Quotation\n" +
                "   • Step-by-Step Verse Explanation\n" +
                "   • Historical & Cultural Background\n" +
                "   • Denominational Viewpoints\n" +
                "   • Daily Application\n" +
                "5. Respond strictly in the requested language and native script (all 20 supported Indian and global languages).\n" +
                "6. Keep tone peaceful, balanced, scholarly, and easy to understand."
        )
    }

    private fun createStudyModel(modelName: String, level: ThinkingLevel, tokens: Int = 2048): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = tokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryStudyModel by lazy { createStudyModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackStudyModel by lazy { createStudyModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        tokens: Int = 8192
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = tokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short title of the Bible study quiz"),
            "questions" to Schema.array(
                description = "List of multiple-choice Bible quiz questions",
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Question prompt in the requested language"),
                        "options" to Schema.array(items = Schema.string(), description = "Exactly 4 distinct answer options"),
                        "correctIndex" to Schema.integer(description = "Zero-based index 0-3 of correct option"),
                        "reference" to Schema.string(description = "Verified canonical Bible verse reference"),
                        "explanation" to Schema.string(description = "Concise teaching explanation citing the reference")
                    )
                )
            )
        )
    )

    private val primaryQuizModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, quizSchema, 8192) }
    private val fallbackQuizModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, quizSchema, 8192) }

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Engaging title for the visual explainer storyboard"),
            "youtubeQuery" to Schema.string(description = "Safe educational YouTube search query for this Bible topic"),
            "scenes" to Schema.array(
                description = "6 to 8 chronological visual scenes for the animated explainer player",
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1-based scene number"),
                        "heading" to Schema.string(description = "Short 3-6 word slide title"),
                        "visualTheme" to Schema.string(description = "One of: dawn, sanctuary, desert, sea, cross, olive, scroll, crown"),
                        "iconKey" to Schema.string(description = "One of: book, cross, heart, light, star, shield, flame, compass"),
                        "scriptureRef" to Schema.string(description = "Canonical Bible reference for this scene"),
                        "scriptureQuote" to Schema.string(description = "Short accurate Scripture excerpt or summary"),
                        "narration" to Schema.string(description = "2-3 natural spoken sentences narrating this scene in the target language"),
                        "keyTakeaway" to Schema.string(description = "One short memorable lesson"),
                        "durationSec" to Schema.integer(description = "Suggested slide display time in seconds (8-16)")
                    )
                )
            )
        )
    )

    private val primaryStoryboardModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, storyboardSchema, 6144) }
    private val fallbackStoryboardModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, storyboardSchema, 6144) }

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "verses" to Schema.array(
                description = "Translated verses keeping exact original verse numbers",
                items = Schema.obj(
                    properties = mapOf(
                        "verse" to Schema.integer(description = "Original verse number"),
                        "text" to Schema.string(description = "Faithful plain-language translation in the target script")
                    )
                )
            )
        )
    )

    private val primaryTranslateModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, translationSchema, 8192) }
    private val fallbackTranslateModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, translationSchema, 8192) }

    private val planSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise title for the reading plan"),
            "days" to Schema.array(
                description = "Ordered day-by-day reading items",
                items = Schema.string(description = "e.g. Day 1: Psalm 23 — Finding rest in the Shepherd")
            )
        )
    )

    private val primaryPlanModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, planSchema, 6144) }
    private val fallbackPlanModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, planSchema, 6144) }

    private val subtitleSchema = Schema.obj(
        properties = mapOf(
            "heading" to Schema.string(description = "Localized concise step heading"),
            "narration" to Schema.string(description = "Localized natural spoken narration"),
            "keyTakeaway" to Schema.string(description = "Localized one-sentence takeaway")
        )
    )

    private val primarySubtitleModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, subtitleSchema, 2048) }
    private val fallbackSubtitleModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, subtitleSchema, 2048) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String, onPartial: ((String) -> Unit)? = null): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartial?.invoke(buffer.toString())
            }
        }
        return buffer.toString()
    }

    private fun buildContextBlock(verses: List<BibleVerseEntity>): String {
        if (verses.isEmpty()) {
            return "LOCAL SCRIPTURE CONTEXT: No direct lexical matches were found in the currently imported sample chapters. Be honest and state if exact wording is outside the local database."
        }
        return buildString {
            appendLine("APPROVED PUBLIC-DOMAIN SCRIPTURE CONTEXT (retrieved from local Room database):")
            verses.take(8).forEach { v ->
                appendLine("- ${v.bookName} ${v.chapter}:${v.verse} (${v.translationCode}): \"${v.text}\"")
            }
        }
    }

    override suspend fun streamStudyAnswer(
        prompt: String,
        languageCode: String,
        groundedVerses: List<BibleVerseEntity>,
        onPartial: (String) -> Unit
    ): String {
        val langLabel = LanguageCatalog.displayForPrompt(languageCode)
        val composedPrompt = """
            Requested Output Language: $langLabel
            ${buildContextBlock(groundedVerses)}

            User Question: $prompt
        """.trimIndent()

        return runWithFallback(primaryStudyModel, fallbackStudyModel) { model ->
            streamText(model, composedPrompt, onPartial)
        }
    }

    override suspend fun generatePracticeQuiz(
        topic: String,
        languageCode: String,
        groundedVerses: List<BibleVerseEntity>
    ): BibleQuiz {
        val questions = generateQuizBatch(
            topic = topic,
            languageCode = languageCode,
            educationClass = "Degree & PG",
            difficultyLevel = "Medium",
            batchSize = 5,
            existingStems = emptyList(),
            groundedVerses = groundedVerses
        )
        return BibleQuiz(
            id = "ai_${System.currentTimeMillis()}",
            title = "AI Study: $topic",
            category = "AI Practice Quiz",
            difficulty = "Medium",
            sourceType = "ai_generated",
            questions = questions
        )
    }

    override suspend fun generateQuizBatch(
        topic: String,
        languageCode: String,
        educationClass: String,
        difficultyLevel: String,
        batchSize: Int,
        existingStems: List<String>,
        groundedVerses: List<BibleVerseEntity>
    ): List<QuizQuestion> {
        val langLabel = LanguageCatalog.displayForPrompt(languageCode)
        val classGuidance = when {
            educationClass.contains("Nursery", true) || educationClass.contains("10th", true) ->
                "Age/Class level: Nursery to 10th grade school students. Use clear, encouraging, age-appropriate wording and memorable story context."
            educationClass.contains("Inter", true) || educationClass.contains("Diploma", true) ->
                "Age/Class level: Intermediate / Diploma college students. Include character choices, parables, chapter flow, and life application."
            educationClass.contains("Senior", true) || educationClass.contains("Post-PG", true) ->
                "Age/Class level: Higher Seniors (Post-PG graduates, church elders, lifelong scholars). Write mature, reflective, deep theological and historical questions."
            else ->
                "Age/Class level: Degree & PG university learners. Balance textual accuracy, context, cross-references, and doctrinal clarity."
        }
        val levelGuidance = when (difficultyLevel.trim().lowercase()) {
            "basic" ->
                "Difficulty: BASIC. Focus strictly on foundational Bible people, famous events, key memory verses, and simple book identification."
            "medium" ->
                "Difficulty: MEDIUM. Focus on parables, chapter-level sequences, disciples' journeys, miracles, and OT/NT themes."
            "hard" ->
                "Difficulty: HARD. Focus on epistle arguments, prophetic books, covenants, kings/judges chronology, and lesser-known details."
            "very hard" ->
                "Difficulty: VERY HARD. Focus on subtle cross-testament typology, geographical routes, minor prophets, exact chapter associations, and genealogies."
            "extreme" ->
                "Difficulty: EXTREME. Focus on rare biblical names, prophetic timelines, feast symbolism, sanctuary furniture, and nuanced systematic theology."
            "god father" ->
                "Difficulty: GOD FATHER (Pastor / Seminary Scholar Master Level). Write genuinely challenging pastor-level exegetical questions involving original Hebrew/Greek terms (transliterated with accurate meanings), hermeneutics, textual/covenantal synthesis across both Testaments, intertestamental background, and doctrinal precision."
            else ->
                "Difficulty: $difficultyLevel. Tailor question rigor uniquely to this tier."
        }
        val avoidBlock = if (existingStems.isEmpty()) "" else {
            "DO NOT REPEAT OR CLOSELY PARAPHRASE any of these already-generated questions:\n" +
                existingStems.takeLast(60).joinToString("\n") { "- ${it.take(120)}" }
        }
        val composedPrompt = """
            Generate EXACTLY $batchSize UNIQUE multiple-choice Bible quiz questions about: "$topic".
            Output Language (all questions, 4 options, and explanations strictly in this language/script): $langLabel.
            $classGuidance
            $levelGuidance
            Ensure every question genuinely belongs to this exact class and difficulty level — do NOT reuse generic beginner questions for higher levels.
            Provide exactly 4 plausible options per question and a valid canonical Bible reference.
            ${buildContextBlock(groundedVerses)}
            $avoidBlock
        """.trimIndent()

        val rawJson = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            streamText(model, composedPrompt)
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty quiz batch.")
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("questions")
        return (0 until arr.length()).mapNotNull { i ->
            val q = arr.getJSONObject(i)
            val optsArr = q.optJSONArray("options") ?: return@mapNotNull null
            val opts = (0 until optsArr.length()).map { j -> optsArr.optString(j).trim() }.filter { it.isNotEmpty() }
            if (opts.size < 2) return@mapNotNull null
            QuizQuestion(
                question = q.optString("question").trim(),
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                reference = q.optString("reference", "Scripture").trim(),
                explanation = q.optString("explanation", "").trim()
            )
        }.filter { it.question.isNotEmpty() }
    }

    override suspend fun generateStoryboardExplainer(
        topic: String,
        languageCode: String,
        groundedVerses: List<BibleVerseEntity>
    ): ExplainerStoryboard {
        val langLabel = LanguageCatalog.displayForPrompt(languageCode)
        val composedPrompt = """
            Create a rich step-by-step animated Bible explainer storyboard video script on: "$topic".
            Output Language (headings, narration, key takeaways strictly in this language/script): $langLabel.
            Produce 6 to 7 clear visual scenes progressing from introduction -> historical context -> core Scripture truth -> Jesus/redemptive connection -> daily application -> closing prayer/takeaway.
            Keep scriptureQuote faithful to verified public-domain wording or clearly summarized canonical truth.
            visualTheme must be one of: dawn, sanctuary, desert, sea, cross, olive, scroll, crown.
            iconKey must be one of: book, cross, heart, light, star, shield, flame, compass.
            ${buildContextBlock(groundedVerses)}
        """.trimIndent()

        val rawJson = runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model ->
            streamText(model, composedPrompt)
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty storyboard.")
        val obj = JSONObject(rawJson)
        val title = obj.optString("title", topic).trim()
        val ytQuery = obj.optString("youtubeQuery", "Bible Project $topic").trim()
        val arr = obj.getJSONArray("scenes")
        val scenes = (0 until arr.length()).map { i ->
            val s = arr.getJSONObject(i)
            StoryboardScene(
                sceneNumber = s.optInt("sceneNumber", i + 1),
                heading = s.optString("heading", "Scene ${i + 1}").trim(),
                visualTheme = s.optString("visualTheme", "sanctuary").trim().lowercase(),
                iconKey = s.optString("iconKey", "book").trim().lowercase(),
                scriptureRef = s.optString("scriptureRef", "Scripture").trim(),
                scriptureQuote = s.optString("scriptureQuote", "").trim(),
                narration = s.optString("narration", "").trim(),
                keyTakeaway = s.optString("keyTakeaway", "").trim(),
                durationSec = s.optInt("durationSec", 10).coerceIn(6, 25)
            )
        }.filter { it.narration.isNotEmpty() || it.heading.isNotEmpty() }

        if (scenes.isEmpty()) throw IllegalStateException("Storyboard generated zero scenes.")
        return ExplainerStoryboard(
            title = title,
            topic = topic,
            languageCode = languageCode,
            youtubeQuery = ytQuery.ifBlank { "Bible explainer $topic" },
            scenes = scenes
        )
    }

    override suspend fun translateChapterVerses(
        bookId: String,
        bookName: String,
        chapter: Int,
        targetLanguageCode: String,
        targetTranslationCode: String,
        sourceEnglishVerses: List<BibleVerseEntity>
    ): List<BibleVerseEntity> {
        val langLabel = LanguageCatalog.displayForPrompt(targetLanguageCode)
        val sourceLines = sourceEnglishVerses.joinToString("\n") { "${it.verse}: ${it.text}" }
        val composedPrompt = """
            Faithfully translate every verse below from public-domain English ($bookName $chapter) into $langLabel using its native script.
            Preserve the EXACT verse numbers and do NOT add, omit, or paraphrase away meaning.
            Use reverent, clear, readable Christian Scripture style.
            Source verses:
            $sourceLines
        """.trimIndent()

        val rawJson = runWithFallback(primaryTranslateModel, fallbackTranslateModel) { model ->
            streamText(model, composedPrompt)
        }
        if (rawJson.isBlank()) throw IllegalStateException("Translation returned empty content.")
        val parsed = BibleTranslationParser.parseAiTranslatedChapterJson(
            rawJson = rawJson,
            targetTranslationCode = targetTranslationCode,
            bookId = bookId,
            bookName = bookName,
            chapter = chapter,
            sourceEnglishVerses = sourceEnglishVerses
        )
        if (parsed.isEmpty()) {
            throw IllegalStateException("Translation response did not contain valid numbered verses for $bookName $chapter.")
        }
        return parsed
    }

    override suspend fun generateReadingPlanSchedule(
        theme: String,
        totalDays: Int,
        languageCode: String
    ): GeneratedPlanPayload {
        val safeDays = totalDays.coerceIn(1, 366)
        val chunkTarget = safeDays.coerceAtMost(31)
        val langLabel = LanguageCatalog.displayForPrompt(languageCode)
        val composedPrompt = """
            Create an auto-generated Christian Bible reading plan.
            Theme / Focus: "$theme"
            Number of days to generate: $chunkTarget
            Output Language for plan title and short descriptions: $langLabel (keep canonical book/chapter references clear).
            Each entry in 'days' must be formatted like: "Day N: Book Chapter — brief focus".
            Use genuine canonical Bible references only.
        """.trimIndent()

        val rawJson = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            streamText(model, composedPrompt)
        }
        if (rawJson.isBlank()) throw IllegalStateException("Reading plan generator returned empty output.")
        val obj = JSONObject(rawJson)
        val title = obj.optString("title", "$theme ($safeDays Days)").trim()
        val arr = obj.getJSONArray("days")
        val generated = (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }
        if (generated.isEmpty()) throw IllegalStateException("Reading plan returned zero days.")

        // If user requested >31 days (e.g., 90 or 365 days), seamlessly extend from the generated cycle
        val fullDays = if (safeDays <= generated.size) {
            generated.take(safeDays)
        } else {
            (0 until safeDays).map { idx ->
                val base = generated[idx % generated.size].replace(Regex("^Day\\s+\\d+\\s*[:\\-–]\\s*"), "")
                "Day ${idx + 1}: $base"
            }
        }
        return GeneratedPlanPayload(title = title, dailyItems = fullDays)
    }

    override suspend fun generateDailyReflection(
        entry: DailyCalendarEntry,
        languageCode: String
    ): String {
        val langLabel = LanguageCatalog.displayForPrompt(languageCode)
        val composedPrompt = """
            Write a peaceful, devotional daily reflection and a 2-sentence closing prayer for this calendar date: ${entry.dateLabel}.
            Anchor Scripture: ${entry.verseRef} — "${entry.verseText}"
            Theme: ${entry.theme}
            Output Language: $langLabel (strictly in native script).
            Format cleanly using:
            • Direct Bible Quotation
            • Interpretation
            • Historical & Cultural Background
            • Denominational Viewpoints
        """.trimIndent()
        return runWithFallback(primaryStudyModel, fallbackStudyModel) { model ->
            streamText(model, composedPrompt)
        }
    }

    override suspend fun translateLessonStepSubtitle(
        heading: String,
        scriptureQuote: String,
        narration: String,
        keyTakeaway: String,
        targetLanguageCode: String
    ): Triple<String, String, String> {
        if (targetLanguageCode == "en") return Triple(heading, narration, keyTakeaway)
        val langLabel = LanguageCatalog.displayForPrompt(targetLanguageCode)
        val composedPrompt = """
            Translate this Christian Bible video lesson slide subtitle into $langLabel using its native script.
            Keep the meaning faithful, warm, clear, and concise.
            Heading: $heading
            Scripture Quote (context only): $scriptureQuote
            Narration: $narration
            Key Takeaway: $keyTakeaway
        """.trimIndent()
        val rawJson = runWithFallback(primarySubtitleModel, fallbackSubtitleModel) { model ->
            streamText(model, composedPrompt)
        }
        if (rawJson.isBlank()) throw IllegalStateException("Subtitle translation returned empty content.")
        val obj = JSONObject(rawJson)
        return Triple(
            obj.optString("heading", heading).trim().ifBlank { heading },
            obj.optString("narration", narration).trim().ifBlank { narration },
            obj.optString("keyTakeaway", keyTakeaway).trim().ifBlank { keyTakeaway }
        )
    }
}

/**
 * Optional future provider adapter placeholder — no OpenAI API keys are stored in the client.
 */
class OpenAiConfigurableAdapter : AiBibleTeacherProvider {
    override val providerId: String = "openai_adapter"
    override val displayName: String = "OpenAI Adapter (Server Endpoint Pending)"

    private fun unavailable(): Nothing = throw IllegalStateException(
        "OpenAI adapter is reserved for a secure server-side backend endpoint. Switch back to Gemini (Firebase AI Logic) in Settings or Admin."
    )

    override suspend fun streamStudyAnswer(prompt: String, languageCode: String, groundedVerses: List<BibleVerseEntity>, onPartial: (String) -> Unit): String = unavailable()
    override suspend fun generatePracticeQuiz(topic: String, languageCode: String, groundedVerses: List<BibleVerseEntity>): BibleQuiz = unavailable()
    override suspend fun generateQuizBatch(topic: String, languageCode: String, educationClass: String, difficultyLevel: String, batchSize: Int, existingStems: List<String>, groundedVerses: List<BibleVerseEntity>): List<QuizQuestion> = unavailable()
    override suspend fun generateStoryboardExplainer(topic: String, languageCode: String, groundedVerses: List<BibleVerseEntity>): ExplainerStoryboard = unavailable()
    override suspend fun translateChapterVerses(bookId: String, bookName: String, chapter: Int, targetLanguageCode: String, targetTranslationCode: String, sourceEnglishVerses: List<BibleVerseEntity>): List<BibleVerseEntity> = unavailable()
    override suspend fun generateReadingPlanSchedule(theme: String, totalDays: Int, languageCode: String): GeneratedPlanPayload = unavailable()
    override suspend fun generateDailyReflection(entry: DailyCalendarEntry, languageCode: String): String = unavailable()
    override suspend fun translateLessonStepSubtitle(heading: String, scriptureQuote: String, narration: String, keyTakeaway: String, targetLanguageCode: String): Triple<String, String, String> = unavailable()
}
