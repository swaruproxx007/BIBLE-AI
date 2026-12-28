package com.example.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioQueueSegment(
    val verseIndex: Int,
    val text: String,
    val languageCode: String,
    val isSubLanguage: Boolean = false
)

data class AudioPlayerState(
    val isInitialized: Boolean = false,
    val isPlaying: Boolean = false,
    val currentTitle: String = "Psalm 23 (KJV)",
    val currentSubtitle: String = "Background Narration • Lock-Screen Controls",
    val bookId: String = "PSA",
    val bookName: String = "Psalms",
    val chapter: Int = 23,
    val translationCode: String = "KJV",
    val primaryLanguageCode: String = "en",
    val subLanguageCode: String = "none",
    val speakSubLanguage: Boolean = false,
    val primaryLines: List<String> = emptyList(),
    val subLines: List<String> = emptyList(),
    val speed: Float = 1.0f,
    val sleepTimerMinutes: Int = 0,
    val sleepSecondsRemaining: Int = 0,
    val currentVerseIndex: Int = 0,
    val speakingSubNow: Boolean = false,
    val totalVerses: Int = 0,
    val backgroundServiceActive: Boolean = false,
    val ttsVoiceWarning: String? = null,
    val errorMessage: String? = null
)

/**
 * Uses Android's built-in on-device TextToSpeech paired with AudioPlaybackService (MediaSession)
 * to support background narration, lock-screen controls, speed, sleep timer, bilingual captions,
 * and automatic resume from the last verse played.
 */
class AudioPlayerManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var sleepJob: Job? = null
    private var segments: List<AudioQueueSegment> = emptyList()
    private var activeSegmentIndex: Int = 0
    private var stopRequested: Boolean = false

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    var onVerseProgress: ((bookId: String, bookName: String, chapter: Int, verseIndex: Int) -> Unit)? = null
    var onSkipChapter: ((delta: Int) -> Unit)? = null

    init {
        AudioPlayerRegistry.activeManager = this
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = LanguageCatalog.localeFor("en")
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val segIdx = utteranceId?.removePrefix("seg_")?.toIntOrNull() ?: return
                        val seg = segments.getOrNull(segIdx) ?: return
                        activeSegmentIndex = segIdx
                        _state.update {
                            it.copy(
                                currentVerseIndex = seg.verseIndex,
                                speakingSubNow = seg.isSubLanguage,
                                isPlaying = true,
                                errorMessage = null
                            )
                        }
                        val st = _state.value
                        onVerseProgress?.invoke(st.bookId, st.bookName, st.chapter, seg.verseIndex)
                    }

                    override fun onDone(utteranceId: String?) {
                        val segIdx = utteranceId?.removePrefix("seg_")?.toIntOrNull() ?: return
                        scope.launch {
                            if (stopRequested) return@launch
                            val nextIdx = segIdx + 1
                            if (nextIdx in segments.indices) {
                                speakSegment(nextIdx)
                            } else {
                                _state.update {
                                    it.copy(
                                        isPlaying = false,
                                        speakingSubNow = false,
                                        currentVerseIndex = 0,
                                        backgroundServiceActive = false
                                    )
                                }
                                AudioPlaybackService.stopService(appContext)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                backgroundServiceActive = false,
                                errorMessage = "Narration engine reported an audio error. Tap Play to retry."
                            )
                        }
                    }
                })
                _state.update { it.copy(isInitialized = true, errorMessage = null) }
            } else {
                _state.update {
                    it.copy(
                        isInitialized = false,
                        errorMessage = "Device Text-to-Speech unavailable on this device."
                    )
                }
            }
        }
    }

    private fun checkAndApplyLocale(languageCode: String): String? {
        val engine = tts ?: return null
        val locale = LanguageCatalog.localeFor(languageCode)
        val result = engine.setLanguage(locale)
        return if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val label = LanguageCatalog.byCode(languageCode).displayLabel
            engine.setLanguage(LanguageCatalog.localeFor("en"))
            "Device voice pack for $label is missing. Showing live captions; install voice data in Android Settings > Text-to-Speech."
        } else {
            null
        }
    }

    private fun speakSegment(index: Int) {
        val engine = tts ?: return
        val seg = segments.getOrNull(index) ?: return
        val warn = checkAndApplyLocale(seg.languageCode)
        if (warn != null && !seg.isSubLanguage) {
            _state.update { it.copy(ttsVoiceWarning = warn) }
        }
        engine.setSpeechRate(_state.value.speed)
        engine.speak(seg.text, TextToSpeech.QUEUE_FLUSH, null, "seg_$index")
    }

    fun playChapterBilingual(
        bookId: String,
        bookName: String,
        chapter: Int,
        translationCode: String,
        primaryLanguageCode: String,
        primaryLines: List<String>,
        subLanguageCode: String = "none",
        subLines: List<String> = emptyList(),
        speakSubLanguage: Boolean = false,
        startVerseIndex: Int = 0
    ) {
        if (primaryLines.isEmpty()) {
            _state.update { it.copy(isPlaying = false, errorMessage = "No verses available for $bookName $chapter.") }
            return
        }
        val built = mutableListOf<AudioQueueSegment>()
        primaryLines.forEachIndexed { idx, line ->
            built.add(AudioQueueSegment(idx, line, primaryLanguageCode, isSubLanguage = false))
            if (speakSubLanguage && subLanguageCode != "none") {
                val sub = subLines.getOrNull(idx)
                if (!sub.isNullOrBlank()) {
                    built.add(AudioQueueSegment(idx, sub, subLanguageCode, isSubLanguage = true))
                }
            }
        }
        segments = built
        val safeVerseIdx = startVerseIndex.coerceIn(0, primaryLines.lastIndex)
        activeSegmentIndex = built.indexOfFirst { it.verseIndex == safeVerseIdx }.coerceAtLeast(0)
        stopRequested = false

        val primaryLabel = LanguageCatalog.byCode(primaryLanguageCode).englishName
        val subLabel = if (subLanguageCode != "none") " + ${LanguageCatalog.byCode(subLanguageCode).englishName}" else ""
        val warning = if (_state.value.isInitialized) checkAndApplyLocale(primaryLanguageCode) else null
        _state.update {
            it.copy(
                currentTitle = "$bookName $chapter ($translationCode)",
                currentSubtitle = "$primaryLabel$subLabel • Background Audio Ready",
                bookId = bookId,
                bookName = bookName,
                chapter = chapter,
                translationCode = translationCode,
                primaryLanguageCode = primaryLanguageCode,
                subLanguageCode = subLanguageCode,
                speakSubLanguage = speakSubLanguage,
                primaryLines = primaryLines,
                subLines = subLines,
                totalVerses = primaryLines.size,
                currentVerseIndex = safeVerseIdx,
                speakingSubNow = false,
                isPlaying = true,
                backgroundServiceActive = true,
                ttsVoiceWarning = warning,
                errorMessage = if (tts == null || !it.isInitialized) "Text-to-Speech still initializing." else null
            )
        }
        AudioPlaybackService.startOrSync(appContext)
        if (tts != null && _state.value.isInitialized) {
            tts?.stop()
            speakSegment(activeSegmentIndex)
        }
    }

    fun playChapter(
        bookId: String,
        bookName: String,
        chapter: Int,
        translationCode: String,
        verseTexts: List<String>
    ) {
        val langCode = LanguageCatalog.byTranslationCode(translationCode)?.code ?: "en"
        playChapterBilingual(bookId, bookName, chapter, translationCode, langCode, verseTexts)
    }

    fun speakNarrationOnce(text: String, languageCode: String) {
        val engine = tts ?: return
        if (!_state.value.isInitialized || text.isBlank()) return
        stopRequested = true
        engine.stop()
        val warning = checkAndApplyLocale(languageCode)
        _state.update { it.copy(ttsVoiceWarning = warning) }
        engine.setSpeechRate(_state.value.speed)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "narration_once")
    }

    fun stopNarrationOnly() {
        stopRequested = true
        tts?.stop()
        _state.update { it.copy(isPlaying = false, speakingSubNow = false) }
    }

    fun resumeOrToggleFromService(wantPlay: Boolean) {
        val current = _state.value
        if (wantPlay && !current.isPlaying) {
            togglePauseStop()
        } else if (!wantPlay && current.isPlaying) {
            togglePauseStop()
        }
    }

    fun skipChapterFromService(delta: Int) {
        scope.launch {
            onSkipChapter?.invoke(delta)
        }
    }

    fun togglePauseStop() {
        val current = _state.value
        if (current.isPlaying) {
            stopRequested = true
            tts?.stop()
            _state.update { it.copy(isPlaying = false, speakingSubNow = false) }
        } else if (segments.isNotEmpty()) {
            stopRequested = false
            val startIdx = activeSegmentIndex.coerceIn(0, segments.lastIndex)
            _state.update { it.copy(isPlaying = true, backgroundServiceActive = true, errorMessage = null) }
            AudioPlaybackService.startOrSync(appContext)
            speakSegment(startIdx)
        }
    }

    fun seekToVerse(verseIndex: Int) {
        if (segments.isEmpty()) return
        val safeVerse = verseIndex.coerceIn(0, (_state.value.totalVerses - 1).coerceAtLeast(0))
        val targetSeg = segments.indexOfFirst { it.verseIndex == safeVerse }.coerceAtLeast(0)
        activeSegmentIndex = targetSeg
        _state.update { it.copy(currentVerseIndex = safeVerse, speakingSubNow = false) }
        if (_state.value.isPlaying && tts != null && _state.value.isInitialized) {
            stopRequested = false
            tts?.stop()
            speakSegment(targetSeg)
        }
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        tts?.setSpeechRate(clamped)
        _state.update { it.copy(speed = clamped) }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutes = 0, sleepSecondsRemaining = 0) }
            return
        }
        val totalSecs = minutes * 60
        _state.update { it.copy(sleepTimerMinutes = minutes, sleepSecondsRemaining = totalSecs) }
        sleepJob = scope.launch {
            var remaining = totalSecs
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepSecondsRemaining = remaining) }
            }
            stopRequested = true
            tts?.stop()
            _state.update {
                it.copy(
                    isPlaying = false,
                    backgroundServiceActive = false,
                    sleepTimerMinutes = 0,
                    sleepSecondsRemaining = 0
                )
            }
            AudioPlaybackService.stopService(appContext)
        }
    }

    fun stop() {
        sleepJob?.cancel()
        stopRequested = true
        tts?.stop()
        _state.update {
            it.copy(
                isPlaying = false,
                speakingSubNow = false,
                backgroundServiceActive = false,
                sleepTimerMinutes = 0,
                sleepSecondsRemaining = 0
            )
        }
        AudioPlaybackService.stopService(appContext)
    }

    fun release() {
        sleepJob?.cancel()
        stopRequested = true
        tts?.stop()
        tts?.shutdown()
        tts = null
        AudioPlaybackService.stopService(appContext)
        if (AudioPlayerRegistry.activeManager === this) {
            AudioPlayerRegistry.activeManager = null
        }
    }
}
