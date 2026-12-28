package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiBibleTeacherProvider
import com.example.data.AlignedVerseRow
import com.example.data.AppPreferencesManager
import com.example.data.AppSettingDoc
import com.example.data.AudioPlayerManager
import com.example.data.AudioPlayerState
import com.example.data.BibleCloudRepository
import com.example.data.BibleRepository
import com.example.data.BookmarkDoc
import com.example.data.CommunityCommentDoc
import com.example.data.CommunityPostDoc
import com.example.data.CommunityReportDoc
import com.example.data.CustomPlanDoc
import com.example.data.ExplainerStoryboard
import com.example.data.FetchChapterResult
import com.example.data.GeminiFirebaseAiProvider
import com.example.data.HighlightDoc
import com.example.data.LanguageCatalog
import com.example.data.LastAudioPrefs
import com.example.data.LastReaderPrefs
import com.example.data.MediaHistoryDoc
import com.example.data.NetworkMonitor
import com.example.data.NoteDoc
import com.example.data.NotificationPrefs
import com.example.data.OpenAiConfigurableAdapter
import com.example.data.ParsedScriptureRef
import com.example.data.PlanProgressDoc
import com.example.data.PrayerEntryDoc
import com.example.data.PublicDomainBibleClient
import com.example.data.QuizAttemptDoc
import com.example.data.ReadingHistoryDoc
import com.example.data.SavedDevotionalDoc
import com.example.data.ScriptureReferenceParser
import com.example.data.StudyPrefs
import com.example.data.UiLoadState
import com.example.data.UserProfile
import com.example.data.local.BibleBookEntity
import com.example.data.local.BibleQuiz
import com.example.data.local.BibleVerseEntity
import com.example.data.local.ChapterBookmarkEntity
import com.example.data.local.DailyCalendarCatalog
import com.example.data.local.DailyCalendarEntry
import com.example.data.local.FavoriteVerseEntity
import com.example.data.local.QuizQuestion
import com.example.data.local.QuizResultEntity
import com.example.data.local.StudyHistoryEntity
import com.example.data.local.SyncFailureEntity
import com.example.data.local.TranslationEntity
import com.example.data.local.TranslationImportStatus
import com.example.data.local.VerseBookmarkEntity
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.VerseNoteEntity
import com.example.data.local.VideoLesson
import com.example.data.local.VideoLessonProgressEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

const val MAX_AI_PROMPT_CHARS = 1200

enum class AppTab { HOME, BIBLE, TEACHER, PRAY, DISCOVER }

enum class DiscoverSection {
    HUB, COMPARISON, STUDY_TOOLS, FAVORITE_VERSES, BIBLE_HIGHLIGHTS, MY_NOTES, BOOKMARKS, STUDY_HISTORY,
    AUDIO, VIDEO, QUIZZES, DEVOTIONALS, WORSHIP, SERMONS, COMMUNITY, PROFILE, ADMIN
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val citations: List<String> = emptyList(),
    val references: List<ParsedScriptureRef> = emptyList(),
    val providerLabel: String = ""
)

data class QuizWrongItem(
    val question: String,
    val chosenAnswer: String,
    val correctAnswer: String,
    val reference: String,
    val explanation: String
)

data class ReaderSelection(
    val bookId: String = "PSA",
    val bookName: String = "Psalms",
    val chapter: Int = 23,
    val translationCode: String = "KJV"
)

data class BibleAiUiFeedback(
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
)

data class QuizPrepState(
    val isPreparing: Boolean = false,
    val requestedCount: Int = 0,
    val generatedCount: Int = 0,
    val topic: String = "",
    val languageCode: String = "en",
    val educationClass: String = "Degree & PG",
    val difficultyLevel: String = "Medium",
    val errorMessage: String? = null,
    val readyQuiz: BibleQuiz? = null
)

data class AutoOfflineSyncState(
    val isSyncing: Boolean = false,
    val languageCode: String = "en",
    val translationCode: String = "KJV",
    val cachedChapters: Int = 0,
    val totalChapters: Int = 1189,
    val currentLabel: String = ""
) {
    val isComplete: Boolean get() = totalChapters > 0 && cachedChapters >= totalChapters
}

@OptIn(ExperimentalCoroutinesApi::class)
class BibleAiViewModel(
    private val localRepo: BibleRepository,
    private val cloudRepo: BibleCloudRepository,
    private val audioPlayer: AudioPlayerManager,
    private val networkMonitor: NetworkMonitor,
    private val prefs: AppPreferencesManager,
    private val currentUserId: String?,
    private val currentUserName: String?
) : ViewModel() {

    private val geminiProvider: AiBibleTeacherProvider = GeminiFirebaseAiProvider()
    private val openAiAdapter: AiBibleTeacherProvider = OpenAiConfigurableAdapter()

    val isSignedIn: Boolean = !currentUserId.isNullOrBlank()
    val isAdmin: Boolean = isSignedIn && cloudRepo.isCurrentUserBootstrappedAdmin()

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _discoverSection = MutableStateFlow(DiscoverSection.HUB)
    val discoverSection: StateFlow<DiscoverSection> = _discoverSection.asStateFlow()

    private val _readerSelection = MutableStateFlow(ReaderSelection())
    val readerSelection: StateFlow<ReaderSelection> = _readerSelection.asStateFlow()

    private val _darkReaderMode = MutableStateFlow(true)
    val darkReaderMode: StateFlow<Boolean> = _darkReaderMode.asStateFlow()

    private val _readerFontSize = MutableStateFlow(18)
    val readerFontSize: StateFlow<Int> = _readerFontSize.asStateFlow()

    private val _selectedLanguage = MutableStateFlow("en")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _isTranslatingChapter = MutableStateFlow(false)
    val isTranslatingChapter: StateFlow<Boolean> = _isTranslatingChapter.asStateFlow()

    // Bilingual Audio state
    private val _primaryAudioLang = MutableStateFlow("en")
    val primaryAudioLang: StateFlow<String> = _primaryAudioLang.asStateFlow()

    private val _subAudioLang = MutableStateFlow("none")
    val subAudioLang: StateFlow<String> = _subAudioLang.asStateFlow()

    private val _speakSubLang = MutableStateFlow(false)
    val speakSubLang: StateFlow<Boolean> = _speakSubLang.asStateFlow()

    private val _searchResults = MutableStateFlow<List<BibleVerseEntity>>(emptyList())
    val searchResults: StateFlow<List<BibleVerseEntity>> = _searchResults.asStateFlow()

    private val _comparisonRows = MutableStateFlow<List<AlignedVerseRow>>(emptyList())
    val comparisonRows: StateFlow<List<AlignedVerseRow>> = _comparisonRows.asStateFlow()

    private val _comparisonTranslations = MutableStateFlow(listOf("KJV", "WEB", "ASV"))
    val comparisonTranslations: StateFlow<List<String>> = _comparisonTranslations.asStateFlow()

    private val _comparisonImportingCodes = MutableStateFlow<Set<String>>(emptySet())
    val comparisonImportingCodes: StateFlow<Set<String>> = _comparisonImportingCodes.asStateFlow()

    private val _comparisonErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val comparisonErrors: StateFlow<Map<String, String>> = _comparisonErrors.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiStreamingState = MutableStateFlow<UiLoadState<String>>(UiLoadState.Success(""))
    val aiStreamingState: StateFlow<UiLoadState<String>> = _aiStreamingState.asStateFlow()

    private val _storyboardState = MutableStateFlow<UiLoadState<ExplainerStoryboard?>>(UiLoadState.Success(null))
    val storyboardState: StateFlow<UiLoadState<ExplainerStoryboard?>> = _storyboardState.asStateFlow()

    private val _dailyReflectionState = MutableStateFlow<UiLoadState<String>>(UiLoadState.Success(""))
    val dailyReflectionState: StateFlow<UiLoadState<String>> = _dailyReflectionState.asStateFlow()

    private val _isGeneratingPlan = MutableStateFlow(false)
    val isGeneratingPlan: StateFlow<Boolean> = _isGeneratingPlan.asStateFlow()

    private val _quizPrepState = MutableStateFlow(QuizPrepState())
    val quizPrepState: StateFlow<QuizPrepState> = _quizPrepState.asStateFlow()
    private var quizPrepJob: Job? = null

    private val _autoSyncState = MutableStateFlow(AutoOfflineSyncState())
    val autoSyncState: StateFlow<AutoOfflineSyncState> = _autoSyncState.asStateFlow()
    private var autoSyncJob: Job? = null
    private var prefetchJob: Job? = null
    private var autoLoadJob: Job? = null

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private val _initialVideoLessonId = MutableStateFlow<String?>(null)
    val initialVideoLessonId: StateFlow<String?> = _initialVideoLessonId.asStateFlow()

    private val _lessonSubtitleState = MutableStateFlow<Triple<String, String, String>?>(null)
    val lessonSubtitleState: StateFlow<Triple<String, String, String>?> = _lessonSubtitleState.asStateFlow()

    private val _isTranslatingSubtitle = MutableStateFlow(false)
    val isTranslatingSubtitle: StateFlow<Boolean> = _isTranslatingSubtitle.asStateFlow()
    private val subtitleCache = mutableMapOf<String, Triple<String, String, String>>()

    private val _aiCooldownSeconds = MutableStateFlow(0)
    val aiCooldownSeconds: StateFlow<Int> = _aiCooldownSeconds.asStateFlow()
    private var lastAiPromptText: String = ""
    private var lastAiPromptAtMs: Long = 0L
    private var cooldownJob: Job? = null

    private val _feedback = MutableStateFlow(BibleAiUiFeedback())
    val feedback: StateFlow<BibleAiUiFeedback> = _feedback.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val audioState: StateFlow<AudioPlayerState> = audioPlayer.state

    // --- OFFLINE ROOM FLOWS (ALWAYS AVAILABLE) ---
    val books: StateFlow<List<BibleBookEntity>> = localRepo.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val translations: StateFlow<List<TranslationEntity>> = localRepo.observeTranslations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chapterVerses: StateFlow<List<BibleVerseEntity>> = _readerSelection
        .flatMapLatest { sel ->
            localRepo.observeChapterVerses(sel.translationCode, sel.bookId, sel.chapter)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val importedChapters: StateFlow<List<Int>> = _readerSelection
        .flatMapLatest { sel ->
            localRepo.observeImportedChapters(sel.translationCode, sel.bookId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bookCachedCounts: StateFlow<Map<String, Int>> = _readerSelection
        .flatMapLatest { sel ->
            localRepo.observeBookCachedCounts(sel.translationCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val cachedChapterCount: StateFlow<Int> = _readerSelection
        .flatMapLatest { sel ->
            localRepo.observeCachedChapterCount(sel.translationCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val audioBookCachedCounts: StateFlow<Map<String, Int>> = _primaryAudioLang
        .flatMapLatest { langCode ->
            val trCode = LanguageCatalog.byCode(langCode).defaultTranslationCode
            localRepo.observeBookCachedCounts(trCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    // Offline-first Study Tools, Video Lessons, Quiz History & Sync Failure Recovery
    val favoriteVerses: StateFlow<List<FavoriteVerseEntity>> = localRepo.observeFavoriteVerses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localHighlights: StateFlow<List<VerseHighlightEntity>> = localRepo.observeVerseHighlights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localNotes: StateFlow<List<VerseNoteEntity>> = localRepo.observeVerseNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chapterBookmarks: StateFlow<List<ChapterBookmarkEntity>> = localRepo.observeChapterBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val verseBookmarks: StateFlow<List<VerseBookmarkEntity>> = localRepo.observeVerseBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val studyHistory: StateFlow<List<StudyHistoryEntity>> = localRepo.observeStudyHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val videoLessonProgressMap: StateFlow<Map<String, VideoLessonProgressEntity>> =
        localRepo.observeVideoLessonProgress()
            .map { list -> list.associateBy { it.lessonId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val quizResults: StateFlow<List<QuizResultEntity>> = localRepo.observeQuizResults()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val syncFailures: StateFlow<List<SyncFailureEntity>> = _readerSelection
        .flatMapLatest { sel -> localRepo.observeSyncFailures(sel.translationCode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // DataStore Preferences (last read, last audio, granular notification toggles, study preferences)
    val lastAudioPrefs: StateFlow<LastAudioPrefs> = prefs.lastAudioPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LastAudioPrefs())

    val lastReaderPrefs: StateFlow<LastReaderPrefs> = prefs.lastReaderPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LastReaderPrefs())

    val notificationPrefs: StateFlow<NotificationPrefs> = prefs.notificationPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NotificationPrefs())

    val studyPrefs: StateFlow<StudyPrefs> = prefs.studyPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StudyPrefs())

    // --- ONLINE FIRESTORE FLOWS ---
    private fun <T> Flow<T>.toSafeUiState(defaultMessage: String): StateFlow<UiLoadState<T>> =
        this.map<T, UiLoadState<T>> { UiLoadState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiLoadState.Error((fsError ?: error).localizedMessage ?: defaultMessage))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiLoadState.Loading)

    private fun <T> Flow<List<T>>.toSafeList(initial: List<T> = emptyList()): StateFlow<List<T>> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w("BibleAiViewModel", "Firestore list stream error: ${(fsError ?: error).message}")
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userProfile: StateFlow<UserProfile?> = if (isSignedIn) {
        cloudRepo.observeUserProfile()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    } else MutableStateFlow(null)

    val bookmarks: StateFlow<List<BookmarkDoc>> = if (isSignedIn) cloudRepo.observeBookmarks().toSafeList() else MutableStateFlow(emptyList())
    val highlights: StateFlow<List<HighlightDoc>> = if (isSignedIn) cloudRepo.observeHighlights().toSafeList() else MutableStateFlow(emptyList())
    val notes: StateFlow<List<NoteDoc>> = if (isSignedIn) cloudRepo.observeNotes().toSafeList() else MutableStateFlow(emptyList())
    val readingHistory: StateFlow<List<ReadingHistoryDoc>> = if (isSignedIn) cloudRepo.observeReadingHistory().toSafeList() else MutableStateFlow(emptyList())
    val planProgress: StateFlow<List<PlanProgressDoc>> = if (isSignedIn) cloudRepo.observePlanProgress().toSafeList() else MutableStateFlow(emptyList())
    val customPlans: StateFlow<List<CustomPlanDoc>> = if (isSignedIn) cloudRepo.observeCustomPlans().toSafeList() else MutableStateFlow(emptyList())
    val prayersState: StateFlow<UiLoadState<List<PrayerEntryDoc>>> = if (isSignedIn) cloudRepo.observePrayers().toSafeUiState("Unable to load prayers.") else MutableStateFlow(UiLoadState.Success(emptyList()))
    val savedDevotionals: StateFlow<List<SavedDevotionalDoc>> = if (isSignedIn) cloudRepo.observeSavedDevotionals().toSafeList() else MutableStateFlow(emptyList())
    val quizAttempts: StateFlow<List<QuizAttemptDoc>> = if (isSignedIn) cloudRepo.observeQuizAttempts().toSafeList() else MutableStateFlow(emptyList())
    val mediaHistory: StateFlow<List<MediaHistoryDoc>> = if (isSignedIn) cloudRepo.observeMediaHistory().toSafeList() else MutableStateFlow(emptyList())

    val todayAiUsageCount: StateFlow<Int> = if (isSignedIn) {
        cloudRepo.observeTodayAiUsageCount()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(0)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)
    } else MutableStateFlow(0)

    val communityPostsState: StateFlow<UiLoadState<List<CommunityPostDoc>>> = if (isSignedIn) {
        cloudRepo.observeCommunityPosts().toSafeUiState("Unable to load community feed.")
    } else MutableStateFlow(UiLoadState.Success(emptyList()))

    val activePostComments: StateFlow<List<CommunityCommentDoc>> = _activeCommentsPostId
        .flatMapLatest { postId ->
            if (isSignedIn && postId != null) {
                cloudRepo.observeComments(postId).catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
            } else kotlinx.coroutines.flow.flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminReportsState: StateFlow<UiLoadState<List<CommunityReportDoc>>> = if (isAdmin) {
        cloudRepo.observeReportsAdmin().toSafeUiState("Unable to load moderation reports.")
    } else MutableStateFlow(UiLoadState.Success(emptyList()))

    val appSettings: StateFlow<AppSettingDoc> = if (isSignedIn) {
        cloudRepo.observeAppSettings()
            .map { it ?: AppSettingDoc() }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(AppSettingDoc())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettingDoc())
    } else MutableStateFlow(AppSettingDoc())

    init {
        audioPlayer.onVerseProgress = { bId, bName, ch, verseIdx ->
            viewModelScope.launch {
                prefs.saveLastAudioState(
                    bookId = bId,
                    bookName = bName,
                    chapter = ch,
                    verseIndex = verseIdx,
                    primaryLangCode = _primaryAudioLang.value,
                    subLangCode = _subAudioLang.value,
                    speakSubLang = _speakSubLang.value,
                    speed = audioState.value.speed
                )
            }
        }
        audioPlayer.onSkipChapter = { delta ->
            val allBooks = books.value.ifEmpty { com.example.data.local.SeedScriptureData.books }
            val current = audioState.value
            val idx = allBooks.indexOfFirst { it.bookId == current.bookId }.takeIf { it >= 0 } ?: 0
            val book = allBooks[idx]
            val targetCh = current.chapter + delta
            when {
                targetCh in 1..book.chapterCount -> playBilingualAudioChapter(book.bookId, book.name, targetCh)
                targetCh > book.chapterCount && idx < allBooks.lastIndex -> {
                    val next = allBooks[idx + 1]
                    playBilingualAudioChapter(next.bookId, next.name, 1)
                }
                targetCh < 1 && idx > 0 -> {
                    val prev = allBooks[idx - 1]
                    playBilingualAudioChapter(prev.bookId, prev.name, prev.chapterCount)
                }
            }
        }

        viewModelScope.launch {
            localRepo.ensureSeeded()
            // Restore last Reader & Audio preferences seamlessly
            val savedReader = prefs.lastReaderPrefs.first()
            _readerSelection.value = ReaderSelection(
                bookId = savedReader.bookId,
                bookName = savedReader.bookName,
                chapter = savedReader.chapter,
                translationCode = savedReader.translationCode
            )
            val savedAudio = prefs.lastAudioPrefs.first()
            _primaryAudioLang.value = savedAudio.primaryLangCode
            _subAudioLang.value = savedAudio.subLangCode
            _speakSubLang.value = savedAudio.speakSubLang
            audioPlayer.setSpeed(savedAudio.speed)

            refreshComparison()
            val initialLang = LanguageCatalog.byTranslationCode(savedReader.translationCode)?.code ?: "en"
            if (isOnline.value) {
                startAutomaticOfflineSync(initialLang)
            }
        }
        viewModelScope.launch {
            isOnline.collect { online ->
                if (online && books.value.isNotEmpty()) {
                    val activeLang = LanguageCatalog.byTranslationCode(_readerSelection.value.translationCode)?.code ?: _selectedLanguage.value
                    startAutomaticOfflineSync(activeLang)
                }
            }
        }
        if (isSignedIn) {
            viewModelScope.launch {
                cloudRepo.ensureUserProfile(currentUserName ?: "Believer")
            }
            viewModelScope.launch {
                userProfile.collect { profile ->
                    if (profile != null) {
                        _darkReaderMode.value = profile.darkReaderMode
                        _readerFontSize.value = profile.readerFontSize
                        _selectedLanguage.value = profile.preferredLanguage
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        if (tab != AppTab.DISCOVER) {
            _discoverSection.value = DiscoverSection.HUB
        }
    }

    fun openDiscoverSection(section: DiscoverSection) {
        _activeTab.value = AppTab.DISCOVER
        _discoverSection.value = section
        if (section == DiscoverSection.COMPARISON) {
            refreshComparison()
            ensureComparisonTranslationsLoaded()
        }
    }

    fun navigateToReader(bookId: String, bookName: String, chapter: Int, translation: String? = null) {
        val code = translation ?: _readerSelection.value.translationCode
        _readerSelection.value = ReaderSelection(bookId, bookName, chapter, code)
        _activeTab.value = AppTab.BIBLE
        refreshComparison()
        autoLoadChapterIfMissing(bookId, bookName, chapter, code)
        prefetchNeighborChapters(bookId, bookName, chapter, code)
        viewModelScope.launch {
            prefs.saveLastReaderState(bookId, bookName, chapter, code)
            localRepo.upsertStudyHistory(
                StudyHistoryEntity(
                    id = "CH_${bookId}_$chapter",
                    entryType = "CHAPTER",
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = 0,
                    translationCode = code,
                    previewText = "Opened $bookName chapter $chapter ($code)",
                    actionLabel = "Read",
                    visitedAt = System.currentTimeMillis()
                )
            )
        }
        if (isSignedIn && isOnline.value && studyPrefs.value.autoSyncStudyOnline) {
            viewModelScope.launch {
                cloudRepo.recordReadingHistory(bookId, bookName, chapter, code)
                cloudRepo.updateUserPreferences(incrementChaptersRead = true)
            }
        }
    }

    fun openScriptureReference(ref: ParsedScriptureRef) {
        navigateToReader(ref.bookId, ref.bookName, ref.chapter)
        showMessage("Opened ${ref.displayLabel}")
    }

    fun navigateAdjacentChapter(delta: Int) {
        if (delta == 0) return
        val allBooks = books.value
        if (allBooks.isEmpty()) return
        val sel = _readerSelection.value
        val currentIdx = allBooks.indexOfFirst { it.bookId == sel.bookId }
        if (currentIdx == -1) return
        val currentBook = allBooks[currentIdx]
        val nextChapter = sel.chapter + delta
        when {
            nextChapter in 1..currentBook.chapterCount -> {
                navigateToReader(currentBook.bookId, currentBook.name, nextChapter)
            }
            nextChapter > currentBook.chapterCount && currentIdx < allBooks.lastIndex -> {
                val nextBook = allBooks[currentIdx + 1]
                navigateToReader(nextBook.bookId, nextBook.name, 1)
            }
            nextChapter < 1 && currentIdx > 0 -> {
                val prevBook = allBooks[currentIdx - 1]
                navigateToReader(prevBook.bookId, prevBook.name, prevBook.chapterCount)
            }
            else -> {
                showMessage(if (delta > 0) "You are at Revelation ${currentBook.chapterCount}" else "You are at Genesis 1")
            }
        }
    }

    fun setTranslation(code: String) {
        _readerSelection.update { it.copy(translationCode = code) }
        refreshComparison()
        val sel = _readerSelection.value
        viewModelScope.launch {
            prefs.saveLastReaderState(sel.bookId, sel.bookName, sel.chapter, code)
        }
        autoLoadChapterIfMissing(sel.bookId, sel.bookName, sel.chapter, code)
        prefetchNeighborChapters(sel.bookId, sel.bookName, sel.chapter, code)
        val lang = LanguageCatalog.byTranslationCode(code) ?: LanguageCatalog.byCode("en")
        startAutomaticOfflineSync(lang.code, code)
        if (isSignedIn) {
            viewModelScope.launch { cloudRepo.updateUserPreferences(preferredTranslation = code) }
        }
    }

    fun selectReaderLanguage(languageCode: String) {
        val lang = LanguageCatalog.byCode(languageCode)
        _selectedLanguage.value = lang.code
        setTranslation(lang.defaultTranslationCode)
        if (isSignedIn) {
            viewModelScope.launch { cloudRepo.updateUserPreferences(preferredLanguage = lang.code) }
        }
    }

    private fun prefetchNeighborChapters(bookId: String, bookName: String, chapter: Int, translationCode: String) {
        if (!isOnline.value) return
        val allBooks = books.value
        if (allBooks.isEmpty()) return
        val idx = allBooks.indexOfFirst { it.bookId == bookId }
        if (idx == -1) return
        val lang = LanguageCatalog.byTranslationCode(translationCode) ?: LanguageCatalog.byCode("en")
        val neighbors = mutableListOf<Triple<String, String, Int>>()
        val book = allBooks[idx]
        if (chapter > 1) neighbors.add(Triple(book.bookId, book.name, chapter - 1))
        else if (idx > 0) {
            val prev = allBooks[idx - 1]
            neighbors.add(Triple(prev.bookId, prev.name, prev.chapterCount))
        }
        if (chapter < book.chapterCount) neighbors.add(Triple(book.bookId, book.name, chapter + 1))
        else if (idx < allBooks.lastIndex) {
            val next = allBooks[idx + 1]
            neighbors.add(Triple(next.bookId, next.name, 1))
        }
        if (chapter + 1 < book.chapterCount) neighbors.add(Triple(book.bookId, book.name, chapter + 2))

        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            for ((bId, bName, ch) in neighbors) {
                try {
                    val count = localRepo.getChapterVerseCount(translationCode, bId, ch)
                    val isSmallSample = (bId == "GEN" && ch == 1 && count < 25)
                    if (count == 0 || isSmallSample) {
                        ensureChapterInLanguage(bId, bName, ch, lang.code, translationCode)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("Prefetch", "Neighbor prefetch skipped for $bName $ch: ${e.message}")
                }
            }
        }
    }

    private fun autoLoadChapterIfMissing(bookId: String, bookName: String, chapter: Int, translationCode: String) {
        val lang = LanguageCatalog.byTranslationCode(translationCode) ?: LanguageCatalog.byCode("en")
        autoLoadJob?.cancel()
        autoLoadJob = viewModelScope.launch {
            val cached = localRepo.getChapterVersesSync(translationCode, bookId, chapter)
            if (cached.isNotEmpty() || !isOnline.value) return@launch
            _isTranslatingChapter.value = true
            try {
                val loaded = ensureChapterInLanguage(
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    langCode = lang.code,
                    preferredEnglishCode = translationCode
                )
                if (loaded.isNotEmpty()) {
                    refreshComparison()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("AutoLoad", "Could not auto-load $bookName $chapter ($translationCode): ${e.message}")
            } finally {
                _isTranslatingChapter.value = false
            }
        }
    }

    /**
     * Fetches any of the 1,189 chapters across all 66 canonical books (including full Genesis 1–50
     * and Exodus 1–40) from the free keyless public-domain API for English, or translates that chapter
     * into any of the 19 other languages via Firebase AI Logic, caching permanently in Room for offline use.
     */
    private suspend fun ensureChapterInLanguage(
        bookId: String,
        bookName: String,
        chapter: Int,
        langCode: String,
        preferredEnglishCode: String? = null
    ): List<BibleVerseEntity> {
        val lang = LanguageCatalog.byCode(langCode)
        val trCode = if (lang.hasBundledPublicDomain) {
            (preferredEnglishCode ?: _readerSelection.value.translationCode)
                .takeIf { it in setOf("KJV", "WEB", "ASV") } ?: "KJV"
        } else {
            lang.defaultTranslationCode
        }
        val cached = localRepo.getChapterVersesSync(trCode, bookId, chapter)
        if (cached.isNotEmpty()) return cached

        if (lang.hasBundledPublicDomain) {
            if (!isOnline.value) {
                localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, "Offline — reconnect to import $bookName $chapter ($trCode).")
                return emptyList()
            }
            localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.DOWNLOADING)
            return when (val result = PublicDomainBibleClient.fetchChapterDetailed(bookId, bookName, chapter, trCode)) {
                is FetchChapterResult.Success -> {
                    localRepo.saveTranslatedChapter(result.verses)
                    localRepo.clearSyncFailure(trCode, bookId, chapter)
                    result.verses
                }
                is FetchChapterResult.NotAvailable -> {
                    localRepo.recordSyncFailure(trCode, bookId, bookName, chapter, result.reason)
                    localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, result.reason)
                    emptyList()
                }
                is FetchChapterResult.RateLimited -> {
                    localRepo.recordSyncFailure(trCode, bookId, bookName, chapter, result.reason)
                    localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, result.reason)
                    emptyList()
                }
                is FetchChapterResult.Failure -> {
                    localRepo.recordSyncFailure(trCode, bookId, bookName, chapter, result.reason)
                    localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, result.reason)
                    emptyList()
                }
            }
        }

        if (!isOnline.value) {
            localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, "Offline — reconnect to translate $bookName $chapter into ${lang.englishName}.")
            return emptyList()
        }

        localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.DOWNLOADING)

        // Ensure genuine English source exists locally; fetch live if missing.
        var englishSource = localRepo.getChapterVersesSync("KJV", bookId, chapter)
            .ifEmpty { localRepo.getChapterVersesSync("WEB", bookId, chapter) }
        if (englishSource.isEmpty()) {
            when (val engResult = PublicDomainBibleClient.fetchChapterDetailed(bookId, bookName, chapter, "KJV")) {
                is FetchChapterResult.Success -> {
                    localRepo.saveTranslatedChapter(engResult.verses)
                    englishSource = engResult.verses
                }
                else -> {
                    val reason = when (engResult) {
                        is FetchChapterResult.NotAvailable -> engResult.reason
                        is FetchChapterResult.RateLimited -> engResult.reason
                        is FetchChapterResult.Failure -> engResult.reason
                        else -> "English source chapter unavailable."
                    }
                    localRepo.recordSyncFailure(trCode, bookId, bookName, chapter, reason)
                    localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, reason)
                    return emptyList()
                }
            }
        }
        if (englishSource.isEmpty()) return emptyList()

        return try {
            val translated = activeAiProvider().translateChapterVerses(
                bookId = bookId,
                bookName = bookName,
                chapter = chapter,
                targetLanguageCode = lang.code,
                targetTranslationCode = trCode,
                sourceEnglishVerses = englishSource
            )
            if (translated.isNotEmpty()) {
                localRepo.saveTranslatedChapter(translated)
                localRepo.clearSyncFailure(trCode, bookId, chapter)
                if (isSignedIn) {
                    cloudRepo.logAiUsage(activeAiProvider().providerId, lang.code, bookName.length + 10, "translate")
                }
            } else {
                val msg = "No translated verses returned for $bookName $chapter (${lang.englishName})."
                localRepo.recordSyncFailure(trCode, bookId, bookName, chapter, msg)
                localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, msg)
            }
            translated
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.localizedMessage?.take(160) ?: "AI translation unavailable right now."
            localRepo.recordSyncFailure(trCode, bookId, bookName, chapter, msg)
            localRepo.updateTranslationImportStatus(trCode, TranslationImportStatus.FAILED, msg)
            emptyList()
        }
    }

    fun translateAndCacheChapter(bookId: String, bookName: String, chapter: Int, targetLangCode: String) {
        if (!isOnline.value) {
            showError("Connect to internet to load and save $bookName $chapter offline.")
            return
        }
        val lang = LanguageCatalog.byCode(targetLangCode)
        viewModelScope.launch {
            _isTranslatingChapter.value = true
            try {
                val res = ensureChapterInLanguage(bookId, bookName, chapter, lang.code)
                if (res.isNotEmpty()) {
                    _readerSelection.update {
                        it.copy(
                            bookId = bookId,
                            bookName = bookName,
                            chapter = chapter,
                            translationCode = if (lang.hasBundledPublicDomain) it.translationCode else lang.defaultTranslationCode
                        )
                    }
                    refreshComparison()
                    showMessage("Saved $bookName $chapter in ${lang.englishName} for offline reading")
                } else {
                    showError("Could not load $bookName $chapter right now. Check connection and try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Translate", "Chapter load/translation failed", e)
                showError(e.localizedMessage ?: "Failed to load chapter. Please retry.")
            } finally {
                _isTranslatingChapter.value = false
            }
        }
    }

    /**
     * Automatically syncs all 66 canonical Bible books (Genesis 1 -> Revelation 22, 1,189 chapters)
     * in the background into local Room storage with ZERO manual import buttons.
     * Priority: current chapter -> rest of current book -> Genesis through Revelation.
     */
    private fun startAutomaticOfflineSync(languageCode: String, preferredTranslationCode: String? = null) {
        if (!isOnline.value) return
        val lang = LanguageCatalog.byCode(languageCode)
        val targetCode = if (lang.hasBundledPublicDomain) {
            (preferredTranslationCode ?: _readerSelection.value.translationCode)
                .takeIf { it in setOf("KJV", "WEB", "ASV") } ?: "KJV"
        } else {
            lang.defaultTranslationCode
        }

        // Avoid restarting if already syncing this exact language/translation.
        val currentState = _autoSyncState.value
        if (currentState.isSyncing && currentState.translationCode == targetCode) return

        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            val allBooks = books.value.ifEmpty {
                com.example.data.local.SeedScriptureData.books
            }
            val totalCh = allBooks.sumOf { it.chapterCount } // 1,189 chapters across all 66 books
            val sel = _readerSelection.value
            val cachedKeys = localRepo.getCachedChapterKeysSync(targetCode).toMutableSet()

            // Force refresh tiny bundled sample GEN 1 (5 verses) into the full 31-verse chapter.
            val gen1Count = localRepo.getChapterVerseCount(targetCode, "GEN", 1)
            if (gen1Count < 25) cachedKeys.remove("GEN_1")

            _autoSyncState.value = AutoOfflineSyncState(
                isSyncing = true,
                languageCode = lang.code,
                translationCode = targetCode,
                cachedChapters = cachedKeys.size.coerceAtMost(totalCh),
                totalChapters = totalCh,
                currentLabel = "Preparing offline Bible..."
            )

            // Build priority queue: current book first, then Genesis (1) -> Revelation (66).
            val orderedQueue = ArrayList<Triple<String, String, Int>>(totalCh)
            val currentBook = allBooks.firstOrNull { it.bookId == sel.bookId }
            if (currentBook != null) {
                for (ch in sel.chapter..currentBook.chapterCount) orderedQueue.add(Triple(currentBook.bookId, currentBook.name, ch))
                for (ch in 1 until sel.chapter) orderedQueue.add(Triple(currentBook.bookId, currentBook.name, ch))
            }
            for (b in allBooks) {
                if (b.bookId == currentBook?.bookId) continue
                for (ch in 1..b.chapterCount) orderedQueue.add(Triple(b.bookId, b.name, ch))
            }

            localRepo.updateTranslationImportStatus(targetCode, TranslationImportStatus.DOWNLOADING, "")
            try {
                for ((bId, bName, ch) in orderedQueue) {
                    if (!isOnline.value) break
                    val key = "${bId}_$ch"
                    if (key in cachedKeys) continue

                    _autoSyncState.update {
                        it.copy(
                            isSyncing = true,
                            cachedChapters = cachedKeys.size.coerceAtMost(totalCh),
                            currentLabel = "$bName $ch"
                        )
                    }

                    var extraBackoffMs = 0L
                    val loaded = try {
                        val res = if (lang.hasBundledPublicDomain) {
                            when (val fetched = PublicDomainBibleClient.fetchChapterDetailed(bId, bName, ch, targetCode)) {
                                is FetchChapterResult.Success -> {
                                    localRepo.saveTranslatedChapter(fetched.verses)
                                    localRepo.clearSyncFailure(targetCode, bId, ch)
                                    fetched.verses
                                }
                                is FetchChapterResult.RateLimited -> {
                                    extraBackoffMs = fetched.retryAfterMs.coerceIn(1_000L, 10_000L)
                                    localRepo.recordSyncFailure(targetCode, bId, bName, ch, fetched.reason)
                                    localRepo.updateTranslationImportStatus(targetCode, TranslationImportStatus.FAILED, fetched.reason)
                                    emptyList()
                                }
                                is FetchChapterResult.NotAvailable -> {
                                    localRepo.recordSyncFailure(targetCode, bId, bName, ch, fetched.reason)
                                    localRepo.updateTranslationImportStatus(targetCode, TranslationImportStatus.FAILED, fetched.reason)
                                    emptyList()
                                }
                                is FetchChapterResult.Failure -> {
                                    localRepo.recordSyncFailure(targetCode, bId, bName, ch, fetched.reason)
                                    localRepo.updateTranslationImportStatus(targetCode, TranslationImportStatus.FAILED, fetched.reason)
                                    emptyList()
                                }
                            }
                        } else {
                            val translated = ensureChapterInLanguage(bId, bName, ch, lang.code, "KJV")
                            if (translated.isEmpty()) {
                                localRepo.recordSyncFailure(targetCode, bId, bName, ch, "No verses returned")
                            } else {
                                localRepo.clearSyncFailure(targetCode, bId, ch)
                            }
                            translated
                        }
                        res
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("AutoSync", "Skipped $bName $ch ($targetCode): ${e.message}")
                        val msg = e.localizedMessage ?: "Sync error"
                        localRepo.recordSyncFailure(targetCode, bId, bName, ch, msg)
                        localRepo.updateTranslationImportStatus(targetCode, TranslationImportStatus.FAILED, msg)
                        emptyList()
                    }

                    if (loaded.isNotEmpty()) {
                        cachedKeys.add(key)
                        _autoSyncState.update {
                            it.copy(cachedChapters = cachedKeys.size.coerceAtMost(totalCh))
                        }
                    }
                    // Gentle background pacing so UI stays snappy and APIs never rate-limit.
                    delay((if (lang.hasBundledPublicDomain) 140L else 420L) + extraBackoffMs)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                localRepo.recalculateAllTranslationStatuses()
                _autoSyncState.update {
                    it.copy(
                        isSyncing = false,
                        cachedChapters = cachedKeys.size.coerceAtMost(totalCh),
                        currentLabel = ""
                    )
                }
            }
        }
    }

    fun setReaderFontSize(size: Int) {
        val clamped = size.coerceIn(14, 28)
        _readerFontSize.value = clamped
        if (isSignedIn) {
            viewModelScope.launch { cloudRepo.updateUserPreferences(readerFontSize = clamped) }
        }
    }

    fun toggleDarkReaderMode() {
        val next = !_darkReaderMode.value
        _darkReaderMode.value = next
        if (isSignedIn) {
            viewModelScope.launch { cloudRepo.updateUserPreferences(darkReaderMode = next) }
        }
    }

    fun setLanguage(langCode: String) {
        _selectedLanguage.value = langCode
        startAutomaticOfflineSync(langCode)
        if (isSignedIn) {
            viewModelScope.launch { cloudRepo.updateUserPreferences(preferredLanguage = langCode) }
        }
    }

    fun retryFailedSyncChapters() {
        if (!isOnline.value) {
            showError("Reconnect to the internet to retry failed offline chapters.")
            return
        }
        val trCode = _readerSelection.value.translationCode
        val lang = LanguageCatalog.byTranslationCode(trCode) ?: LanguageCatalog.byCode("en")
        viewModelScope.launch {
            val failed = localRepo.getRetryableSyncFailures(trCode)
            if (failed.isEmpty()) {
                startAutomaticOfflineSync(lang.code, trCode)
                showMessage("Background offline sync refreshed.")
                return@launch
            }
            var recovered = 0
            failed.take(15).forEach { f ->
                try {
                    val res = ensureChapterInLanguage(f.bookId, f.bookName, f.chapter, lang.code, trCode)
                    if (res.isNotEmpty()) {
                        localRepo.clearSyncFailure(trCode, f.bookId, f.chapter)
                        recovered++
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    localRepo.recordSyncFailure(trCode, f.bookId, f.bookName, f.chapter, e.localizedMessage ?: "Retry failed")
                }
            }
            showMessage("Recovered $recovered offline chapter(s).")
        }
    }

    fun toggleReminders(enabled: Boolean) {
        if (isSignedIn) {
            viewModelScope.launch {
                cloudRepo.updateUserPreferences(remindersEnabled = enabled)
                showMessage(if (enabled) "Daily devotional reminders enabled" else "Reminders paused")
            }
        }
    }

    fun saveNotificationPrefs(next: NotificationPrefs) {
        viewModelScope.launch {
            prefs.saveNotificationPrefs(next)
            showMessage("Notification preferences saved")
        }
    }

    fun searchScripture(query: String) {
        viewModelScope.launch {
            _searchResults.value = localRepo.lexicalSearch(query)
        }
    }

    fun toggleComparisonTranslation(code: String) {
        val normalized = code.uppercase()
        var added = false
        _comparisonTranslations.update { current ->
            when {
                normalized in current && current.size > 1 -> current - normalized
                normalized !in current && current.size < 3 -> {
                    added = true
                    current + normalized
                }
                else -> current
            }
        }
        refreshComparison()
        if (added) {
            importComparisonTranslation(normalized)
        }
    }

    fun ensureComparisonTranslationsLoaded() {
        _comparisonTranslations.value.forEach { code ->
            viewModelScope.launch {
                val sel = _readerSelection.value
                val count = localRepo.getChapterVerseCount(code, sel.bookId, sel.chapter)
                if (count == 0 && isOnline.value) {
                    importComparisonTranslation(code)
                }
            }
        }
    }

    fun importComparisonTranslation(code: String) {
        val normalized = code.uppercase()
        if (normalized in _comparisonImportingCodes.value) return
        val sel = _readerSelection.value
        val lang = LanguageCatalog.byTranslationCode(normalized) ?: LanguageCatalog.byCode("en")
        viewModelScope.launch {
            if (!isOnline.value) {
                val count = localRepo.getChapterVerseCount(normalized, sel.bookId, sel.chapter)
                if (count == 0) {
                    val msg = "Offline — connect to internet once to import $normalized for ${sel.bookName} ${sel.chapter}."
                    _comparisonErrors.update { it + (normalized to msg) }
                    localRepo.updateTranslationImportStatus(normalized, TranslationImportStatus.FAILED, msg)
                }
                return@launch
            }
            _comparisonErrors.update { it - normalized }
            _comparisonImportingCodes.update { it + normalized }
            localRepo.updateTranslationImportStatus(normalized, TranslationImportStatus.QUEUED)
            try {
                val loaded = ensureChapterInLanguage(
                    bookId = sel.bookId,
                    bookName = sel.bookName,
                    chapter = sel.chapter,
                    langCode = lang.code,
                    preferredEnglishCode = normalized
                )
                if (loaded.isNotEmpty()) {
                    refreshComparison()
                    // Keep Room status honest based on actual persisted chapters.
                    localRepo.recalculateAllTranslationStatuses()
                } else {
                    val latestErr = translations.value.firstOrNull { it.code == normalized }?.lastError
                        ?.takeIf { it.isNotBlank() }
                        ?: "Unable to import $normalized for ${sel.bookName} ${sel.chapter}. Tap Retry."
                    _comparisonErrors.update { it + (normalized to latestErr) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage?.take(160) ?: "Import failed for $normalized."
                _comparisonErrors.update { it + (normalized to msg) }
                localRepo.updateTranslationImportStatus(normalized, TranslationImportStatus.FAILED, msg)
            } finally {
                _comparisonImportingCodes.update { it - normalized }
            }
        }
    }

    fun retryComparisonTranslation(code: String) {
        _comparisonErrors.update { it - code.uppercase() }
        importComparisonTranslation(code)
    }

    fun refreshComparison() {
        viewModelScope.launch {
            val sel = _readerSelection.value
            val codes = _comparisonTranslations.value
            _comparisonRows.value = localRepo.getAlignedComparison(sel.bookId, sel.chapter, codes)
        }
    }

    // --- BILINGUAL AUDIO BIBLE (PRIMARY + SUB-LANGUAGE) ---
    fun setPrimaryAudioLang(code: String) {
        val lang = LanguageCatalog.byCode(code)
        _primaryAudioLang.value = lang.code
        if (_subAudioLang.value == lang.code) {
            _subAudioLang.value = "none"
        }
        startAutomaticOfflineSync(lang.code, lang.defaultTranslationCode)
        val sel = _readerSelection.value
        val activeAudio = audioState.value
        val targetBookId = activeAudio.bookId.ifBlank { sel.bookId }
        val targetBookName = books.value.firstOrNull { it.bookId == targetBookId }?.name ?: sel.bookName
        val targetChapter = activeAudio.chapter.takeIf { it > 0 } ?: sel.chapter
        if (activeAudio.totalVerses > 0 || activeAudio.isPlaying) {
            playBilingualAudioChapter(targetBookId, targetBookName, targetChapter)
        } else {
            showMessage("Audio Bible language set to ${lang.displayLabel}")
        }
    }

    fun setSubAudioLang(code: String) {
        _subAudioLang.value = code
        val activeAudio = audioState.value
        val sel = _readerSelection.value
        if (activeAudio.totalVerses > 0 || activeAudio.isPlaying) {
            val targetBookId = activeAudio.bookId.ifBlank { sel.bookId }
            val targetBookName = books.value.firstOrNull { it.bookId == targetBookId }?.name ?: sel.bookName
            val targetChapter = activeAudio.chapter.takeIf { it > 0 } ?: sel.chapter
            playBilingualAudioChapter(targetBookId, targetBookName, targetChapter)
        }
    }

    fun setSpeakSubLang(enabled: Boolean) {
        _speakSubLang.value = enabled
        val activeAudio = audioState.value
        val sel = _readerSelection.value
        if (activeAudio.totalVerses > 0 && activeAudio.isPlaying) {
            val targetBookId = activeAudio.bookId.ifBlank { sel.bookId }
            val targetBookName = books.value.firstOrNull { it.bookId == targetBookId }?.name ?: sel.bookName
            val targetChapter = activeAudio.chapter.takeIf { it > 0 } ?: sel.chapter
            playBilingualAudioChapter(targetBookId, targetBookName, targetChapter)
        }
    }

    fun playCurrentChapterAudio() {
        val sel = _readerSelection.value
        val activeLang = LanguageCatalog.byTranslationCode(sel.translationCode)?.code ?: "en"
        _primaryAudioLang.value = activeLang
        playBilingualAudioChapter(sel.bookId, sel.bookName, sel.chapter, startVerseIndex = 0)
    }

    fun resumeLastAudio() {
        val last = lastAudioPrefs.value
        _primaryAudioLang.value = last.primaryLangCode
        _subAudioLang.value = last.subLangCode
        _speakSubLang.value = last.speakSubLang
        audioPlayer.setSpeed(last.speed)
        openDiscoverSection(DiscoverSection.AUDIO)
        playBilingualAudioChapter(last.bookId, last.bookName, last.chapter, startVerseIndex = last.verseIndex)
    }

    fun playBilingualAudioChapter(
        bookId: String,
        bookName: String,
        chapter: Int,
        startVerseIndex: Int = 0
    ) {
        viewModelScope.launch {
            val primaryCode = _primaryAudioLang.value
            val subCode = _subAudioLang.value
            val primaryLang = LanguageCatalog.byCode(primaryCode)
            _readerSelection.update {
                it.copy(
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    translationCode = primaryLang.defaultTranslationCode
                )
            }
            try {
                _isTranslatingChapter.value = true
                val primaryVerses = ensureChapterInLanguage(bookId, bookName, chapter, primaryCode)
                if (primaryVerses.isEmpty()) {
                    showError("No text cached for $bookName $chapter in ${primaryLang.englishName}. Connect online once to cache it.")
                    return@launch
                }
                val subVerses = if (subCode != "none" && subCode != primaryCode) {
                    ensureChapterInLanguage(bookId, bookName, chapter, subCode)
                } else emptyList()

                val primaryLines = primaryVerses.map { "${it.verse}. ${it.text}" }
                val subMap = subVerses.associateBy { it.verse }
                val subLines = if (subCode != "none" && subVerses.isNotEmpty()) {
                    primaryVerses.map { p -> subMap[p.verse]?.text.orEmpty() }
                } else emptyList()

                audioPlayer.playChapterBilingual(
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    translationCode = primaryLang.defaultTranslationCode,
                    primaryLanguageCode = primaryCode,
                    primaryLines = primaryLines,
                    subLanguageCode = if (subLines.isNotEmpty()) subCode else "none",
                    subLines = subLines,
                    speakSubLanguage = _speakSubLang.value && subLines.isNotEmpty(),
                    startVerseIndex = startVerseIndex
                )
                viewModelScope.launch {
                    prefs.saveLastAudioState(
                        bookId = bookId,
                        bookName = bookName,
                        chapter = chapter,
                        verseIndex = startVerseIndex,
                        primaryLangCode = primaryCode,
                        subLangCode = subCode,
                        speakSubLang = _speakSubLang.value,
                        speed = audioState.value.speed
                    )
                }
                if (isSignedIn) {
                    cloudRepo.upsertMediaHistory(
                        mediaId = "audio_${bookId}_${chapter}_$primaryCode",
                        mediaType = "audio",
                        title = "$bookName $chapter (${primaryLang.englishName})",
                        favorite = false,
                        progressPercent = 10
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AudioBilingual", "Failed preparing bilingual audio", e)
                showError(e.localizedMessage ?: "Unable to prepare bilingual narration.")
            } finally {
                _isTranslatingChapter.value = false
            }
        }
    }

    fun toggleAudioPlayback() = audioPlayer.togglePauseStop()
    fun setAudioSpeed(speed: Float) {
        audioPlayer.setSpeed(speed)
        viewModelScope.launch { prefs.saveLastAudioState(speed = speed) }
    }
    fun setAudioSleepTimer(minutes: Int) {
        audioPlayer.setSleepTimer(minutes)
        showMessage(if (minutes > 0) "Sleep timer set for $minutes min" else "Sleep timer turned off")
    }
    fun stopAudio() = audioPlayer.stop()
    fun speakStoryboardScene(text: String, languageCode: String) = audioPlayer.speakNarrationOnce(text, languageCode)
    fun stopNarrationOnly() = audioPlayer.stopNarrationOnly()

    // --- OFFLINE-FIRST STUDY TOOLS: FAVOURITES / CHAPTER & VERSE BOOKMARKS / HIGHLIGHTS / NOTES / HISTORY ---
    private fun shouldSyncStudyOnline(): Boolean =
        isSignedIn && isOnline.value && studyPrefs.value.autoSyncStudyOnline

    fun saveStudyPrefs(
        autoSyncStudyOnline: Boolean? = null,
        defaultBookmarkFolder: String? = null
    ) {
        viewModelScope.launch {
            prefs.saveStudyPrefs(
                autoSyncStudyOnline = autoSyncStudyOnline,
                defaultBookmarkFolder = defaultBookmarkFolder
            )
            autoSyncStudyOnline?.let {
                showMessage(if (it) "Optional cloud sync enabled" else "Offline-only study mode enabled")
            }
        }
    }

    fun saveLastReaderScrollIndex(index: Int) {
        viewModelScope.launch {
            prefs.saveStudyPrefs(lastReaderScrollIndex = index)
        }
    }

    fun recordVerseStudyEvent(verse: BibleVerseEntity, actionLabel: String) {
        viewModelScope.launch {
            localRepo.upsertStudyHistory(
                StudyHistoryEntity(
                    id = "V_${verse.bookId}_${verse.chapter}_${verse.verse}",
                    entryType = "VERSE",
                    bookId = verse.bookId,
                    bookName = verse.bookName,
                    chapter = verse.chapter,
                    verse = verse.verse,
                    translationCode = verse.translationCode,
                    previewText = verse.text.take(180),
                    actionLabel = actionLabel,
                    visitedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteStudyHistoryItem(id: String) {
        viewModelScope.launch {
            localRepo.deleteStudyHistoryItem(id)
        }
    }

    fun clearStudyHistory() {
        viewModelScope.launch {
            localRepo.clearStudyHistory()
            showMessage("Study history cleared")
        }
    }

    fun toggleFavoriteVerse(verse: BibleVerseEntity) {
        val id = "${verse.bookId}_${verse.chapter}_${verse.verse}_${verse.translationCode}"
        val alreadySaved = favoriteVerses.value.any { it.id == id }
        viewModelScope.launch {
            if (alreadySaved) {
                localRepo.deleteFavoriteVerse(id)
                showMessage("Removed from favourites")
            } else {
                localRepo.upsertFavoriteVerse(
                    FavoriteVerseEntity(
                        id = id,
                        bookId = verse.bookId,
                        bookName = verse.bookName,
                        chapter = verse.chapter,
                        verse = verse.verse,
                        translationCode = verse.translationCode,
                        text = verse.text
                    )
                )
                recordVerseStudyEvent(verse, "Favourited")
                showMessage("Saved ${verse.bookName} ${verse.chapter}:${verse.verse} to Favourites (offline)")
            }
            if (shouldSyncStudyOnline()) {
                cloudRepo.toggleBookmark(
                    verse.bookId, verse.bookName, verse.chapter, verse.verse,
                    verse.translationCode, verse.text, alreadySaved
                )
            }
        }
    }

    fun removeFavoriteVerse(id: String) {
        viewModelScope.launch {
            localRepo.deleteFavoriteVerse(id)
            showMessage("Favourite removed")
        }
    }

    fun toggleChapterBookmark(folder: String? = null) {
        val sel = _readerSelection.value
        val id = "${sel.bookId}_${sel.chapter}"
        val alreadySaved = chapterBookmarks.value.any { it.id == id }
        val resolvedFolder = folder ?: studyPrefs.value.defaultBookmarkFolder
        viewModelScope.launch {
            if (alreadySaved) {
                localRepo.deleteChapterBookmark(id)
                showMessage("Chapter bookmark removed")
            } else {
                localRepo.upsertChapterBookmark(
                    ChapterBookmarkEntity(
                        id = id,
                        bookId = sel.bookId,
                        bookName = sel.bookName,
                        chapter = sel.chapter,
                        translationCode = sel.translationCode,
                        folder = resolvedFolder
                    )
                )
                showMessage("Bookmarked ${sel.bookName} ${sel.chapter} in $resolvedFolder")
            }
        }
    }

    fun updateChapterBookmarkFolder(id: String, folder: String) {
        viewModelScope.launch {
            localRepo.updateChapterBookmarkFolder(id, folder)
            showMessage("Moved bookmark to $folder")
        }
    }

    fun removeChapterBookmark(id: String) {
        viewModelScope.launch {
            localRepo.deleteChapterBookmark(id)
            showMessage("Chapter bookmark removed")
        }
    }

    fun toggleVerseBookmark(verse: BibleVerseEntity, folder: String? = null) {
        val id = "${verse.bookId}_${verse.chapter}_${verse.verse}_${verse.translationCode}"
        val alreadySaved = verseBookmarks.value.any { it.id == id }
        val resolvedFolder = folder ?: studyPrefs.value.defaultBookmarkFolder
        viewModelScope.launch {
            if (alreadySaved) {
                localRepo.deleteVerseBookmark(id)
                showMessage("Verse bookmark removed")
            } else {
                localRepo.upsertVerseBookmark(
                    VerseBookmarkEntity(
                        id = id,
                        bookId = verse.bookId,
                        bookName = verse.bookName,
                        chapter = verse.chapter,
                        verse = verse.verse,
                        translationCode = verse.translationCode,
                        text = verse.text,
                        folder = resolvedFolder
                    )
                )
                recordVerseStudyEvent(verse, "Bookmarked")
                showMessage("Bookmarked ${verse.bookName} ${verse.chapter}:${verse.verse} in $resolvedFolder")
            }
            if (shouldSyncStudyOnline()) {
                cloudRepo.toggleBookmark(
                    verse.bookId, verse.bookName, verse.chapter, verse.verse,
                    verse.translationCode, verse.text, alreadySaved
                )
            }
        }
    }

    fun updateVerseBookmarkFolder(id: String, folder: String) {
        viewModelScope.launch {
            localRepo.updateVerseBookmarkFolder(id, folder)
            showMessage("Moved verse bookmark to $folder")
        }
    }

    fun removeVerseBookmark(id: String) {
        viewModelScope.launch {
            localRepo.deleteVerseBookmark(id)
            showMessage("Verse bookmark removed")
        }
    }

    fun toggleBookmark(verse: BibleVerseEntity, currentlyBookmarked: Boolean) {
        toggleVerseBookmark(verse)
    }

    fun setHighlight(verse: BibleVerseEntity, colorKey: String?) {
        val id = "${verse.bookId}_${verse.chapter}_${verse.verse}"
        viewModelScope.launch {
            if (colorKey == null) {
                localRepo.deleteVerseHighlight(id)
            } else {
                localRepo.upsertVerseHighlight(
                    VerseHighlightEntity(
                        id = id,
                        bookId = verse.bookId,
                        chapter = verse.chapter,
                        verse = verse.verse,
                        colorHex = colorKey,
                        bookName = verse.bookName,
                        translationCode = verse.translationCode,
                        verseText = verse.text
                    )
                )
                recordVerseStudyEvent(verse, "Highlighted ($colorKey)")
            }
            showMessage(if (colorKey == null) "Highlight cleared" else "Highlighted in $colorKey (offline)")
            if (shouldSyncStudyOnline()) {
                cloudRepo.setHighlight(verse.bookId, verse.chapter, verse.verse, colorKey)
            }
        }
    }

    fun updateHighlightColor(existing: VerseHighlightEntity, newColorKey: String) {
        viewModelScope.launch {
            localRepo.upsertVerseHighlight(
                existing.copy(colorHex = newColorKey, updatedAt = System.currentTimeMillis())
            )
            showMessage("Updated highlight to $newColorKey")
            if (shouldSyncStudyOnline()) {
                cloudRepo.setHighlight(existing.bookId, existing.chapter, existing.verse, newColorKey)
            }
        }
    }

    fun removeLocalHighlight(id: String) {
        viewModelScope.launch {
            localRepo.deleteVerseHighlight(id)
            showMessage("Highlight cleared")
        }
    }

    fun saveVerseNote(verse: BibleVerseEntity, content: String) {
        val cleaned = content.trim()
        if (cleaned.isEmpty()) return
        val id = "${verse.bookId}_${verse.chapter}_${verse.verse}"
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val existing = localNotes.value.firstOrNull { it.id == id }
            localRepo.upsertVerseNote(
                VerseNoteEntity(
                    id = id,
                    bookId = verse.bookId,
                    bookName = verse.bookName,
                    chapter = verse.chapter,
                    verse = verse.verse,
                    content = cleaned,
                    updatedAt = now,
                    noteType = "VERSE",
                    createdAt = existing?.createdAt ?: now
                )
            )
            localRepo.upsertStudyHistory(
                StudyHistoryEntity(
                    id = "NOTE_$id",
                    entryType = "NOTE",
                    bookId = verse.bookId,
                    bookName = verse.bookName,
                    chapter = verse.chapter,
                    verse = verse.verse,
                    translationCode = verse.translationCode,
                    previewText = cleaned.take(160),
                    actionLabel = "Note saved",
                    visitedAt = now
                )
            )
            showMessage("Study note saved offline")
            if (shouldSyncStudyOnline()) {
                cloudRepo.saveNote(verse.bookId, verse.bookName, verse.chapter, verse.verse, cleaned)
            }
        }
    }

    fun saveChapterNote(bookId: String, bookName: String, chapter: Int, content: String) {
        val cleaned = content.trim()
        if (cleaned.isEmpty()) return
        val id = "CH_${bookId}_${chapter}_0"
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val existing = localNotes.value.firstOrNull { it.id == id }
            localRepo.upsertVerseNote(
                VerseNoteEntity(
                    id = id,
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = 0,
                    content = cleaned,
                    updatedAt = now,
                    noteType = "CHAPTER",
                    createdAt = existing?.createdAt ?: now
                )
            )
            localRepo.upsertStudyHistory(
                StudyHistoryEntity(
                    id = "NOTE_$id",
                    entryType = "NOTE",
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = 0,
                    translationCode = _readerSelection.value.translationCode,
                    previewText = cleaned.take(160),
                    actionLabel = "Chapter note",
                    visitedAt = now
                )
            )
            showMessage("Chapter note saved offline")
            if (shouldSyncStudyOnline()) {
                cloudRepo.saveNote(bookId, bookName, chapter, 0, cleaned)
            }
        }
    }

    fun updateNoteContent(noteId: String, newContent: String) {
        val cleaned = newContent.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val existing = localNotes.value.firstOrNull { it.id == noteId }
            localRepo.updateVerseNoteContent(noteId, cleaned)
            if (existing != null && shouldSyncStudyOnline()) {
                cloudRepo.saveNote(existing.bookId, existing.bookName, existing.chapter, existing.verse, cleaned)
            }
            showMessage("Note updated offline")
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            localRepo.deleteVerseNote(noteId)
            if (shouldSyncStudyOnline()) {
                cloudRepo.deleteNote(noteId)
            }
            showMessage("Study note deleted")
        }
    }

    // --- VIDEO CLASSES PROGRESS & 20-LANGUAGE SUBTITLES ---
    fun openVideoLessonFromHome(lessonId: String) {
        _initialVideoLessonId.value = lessonId
        openDiscoverSection(DiscoverSection.VIDEO)
    }

    fun clearInitialVideoLesson() {
        _initialVideoLessonId.value = null
    }

    fun saveVideoLessonProgress(
        lesson: VideoLesson,
        lastStepIndex: Int,
        isCompleted: Boolean,
        subtitleLangCode: String
    ) {
        val total = lesson.steps.size.coerceAtLeast(1)
        val safeIdx = lastStepIndex.coerceIn(0, total - 1)
        val pct = if (isCompleted) 100 else (((safeIdx + 1).toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 99)
        viewModelScope.launch {
            localRepo.upsertVideoLessonProgress(
                VideoLessonProgressEntity(
                    lessonId = lesson.id,
                    category = lesson.category,
                    title = lesson.title,
                    lastSceneIndex = safeIdx,
                    totalScenes = total,
                    progressPercent = pct,
                    isCompleted = isCompleted,
                    subtitleLanguageCode = subtitleLangCode
                )
            )
            if (isSignedIn && isOnline.value) {
                cloudRepo.upsertMediaHistory(
                    mediaId = lesson.id,
                    mediaType = "video",
                    title = lesson.title,
                    favorite = isCompleted,
                    progressPercent = pct
                )
            }
        }
    }

    fun translateLessonStepSubtitle(
        heading: String,
        scriptureQuote: String,
        narration: String,
        keyTakeaway: String,
        targetLanguageCode: String
    ) {
        if (targetLanguageCode == "en") {
            _lessonSubtitleState.value = null
            return
        }
        val cacheKey = "${heading.hashCode()}_${narration.hashCode()}_$targetLanguageCode"
        subtitleCache[cacheKey]?.let {
            _lessonSubtitleState.value = it
            return
        }
        if (!isOnline.value) {
            showMessage("Showing English subtitles while offline. Connect once to translate subtitles.")
            _lessonSubtitleState.value = null
            return
        }
        _isTranslatingSubtitle.value = true
        viewModelScope.launch {
            try {
                val translated = activeAiProvider().translateLessonStepSubtitle(
                    heading = heading,
                    scriptureQuote = scriptureQuote,
                    narration = narration,
                    keyTakeaway = keyTakeaway,
                    targetLanguageCode = targetLanguageCode
                )
                subtitleCache[cacheKey] = translated
                _lessonSubtitleState.value = translated
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("VideoSubtitles", "Subtitle translation skipped: ${e.message}")
                _lessonSubtitleState.value = null
            } finally {
                _isTranslatingSubtitle.value = false
            }
        }
    }

    // --- AI BIBLE TEACHER & ABUSE/COST PROTECTION ---
    private fun activeAiProvider(): AiBibleTeacherProvider =
        if (appSettings.value.defaultAiProvider == "openai_adapter") openAiAdapter else geminiProvider

    private fun startAiCooldown(seconds: Int = 2) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (s in seconds downTo 1) {
                _aiCooldownSeconds.value = s
                delay(1000L)
            }
            _aiCooldownSeconds.value = 0
        }
    }

    fun askAiBibleTeacher(prompt: String, requestType: String = "study") {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return
        if (cleaned.length > MAX_AI_PROMPT_CHARS) {
            _aiStreamingState.value = UiLoadState.Error("Please shorten your question to $MAX_AI_PROMPT_CHARS characters or fewer.")
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastAiPromptAtMs < 2000L || _aiCooldownSeconds.value > 0) {
            _aiStreamingState.value = UiLoadState.Error("Please wait a moment before sending another question.")
            return
        }
        if (cleaned.equals(lastAiPromptText, ignoreCase = true) && now - lastAiPromptAtMs < 6000L) {
            _aiStreamingState.value = UiLoadState.Error("That question was just answered. Try asking a follow-up question.")
            return
        }
        if (!isOnline.value) {
            _aiStreamingState.value = UiLoadState.Error("You are offline. Bible Reader & cached Audio remain available offline, while AI Bible Teacher requires internet.")
            return
        }
        lastAiPromptText = cleaned
        lastAiPromptAtMs = now
        startAiCooldown(2)

        val provider = activeAiProvider()
        val lang = _selectedLanguage.value
        val userMsg = AiChatMessage(id = "u_${System.currentTimeMillis()}", isUser = true, text = cleaned)
        _aiMessages.update { it + userMsg }
        _aiStreamingState.value = UiLoadState.Loading

        viewModelScope.launch {
            try {
                val tokens = cleaned.split(Regex("\\s+")).filter { it.length >= 4 }.take(3)
                val grounded = mutableListOf<BibleVerseEntity>()
                for (token in tokens) grounded.addAll(localRepo.lexicalSearch(token))
                val uniqueGrounded = grounded.distinctBy { "${it.translationCode}_${it.bookId}_${it.chapter}_${it.verse}" }.take(8)
                val citationLabels = uniqueGrounded.map { "${it.bookName} ${it.chapter}:${it.verse} (${it.translationCode})" }.distinct().take(4)

                val answer = provider.streamStudyAnswer(
                    prompt = cleaned,
                    languageCode = lang,
                    groundedVerses = uniqueGrounded,
                    onPartial = { partial -> _aiStreamingState.value = UiLoadState.Success(partial) }
                )
                if (answer.isBlank()) {
                    _aiStreamingState.value = UiLoadState.Error("AI returned an empty response.")
                    return@launch
                }
                val clickableRefs = ScriptureReferenceParser.extractReferences(
                    text = "$answer ${citationLabels.joinToString(" ")}",
                    maxCount = 8
                )
                _aiMessages.update {
                    it + AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = answer,
                        citations = citationLabels,
                        references = clickableRefs,
                        providerLabel = provider.displayName
                    )
                }
                _aiStreamingState.value = UiLoadState.Success("")
                if (isSignedIn) {
                    cloudRepo.logAiUsage(provider.providerId, lang, cleaned.length.coerceAtLeast(1), requestType)
                }
            } catch (e: TimeoutCancellationException) {
                _aiStreamingState.value = UiLoadState.Error("AI Bible Teacher timed out. Please try a shorter question.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiTeacher", "AI request failed", e)
                _aiStreamingState.value = UiLoadState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

    fun generateExplainerStoryboard(topic: String, languageCode: String) {
        val cleaned = topic.trim()
        if (cleaned.isEmpty()) return
        if (!isOnline.value) {
            _storyboardState.value = UiLoadState.Error("You are offline. Storyboard explainer generation needs an internet connection.")
            return
        }
        _storyboardState.value = UiLoadState.Loading
        viewModelScope.launch {
            try {
                val grounded = localRepo.lexicalSearch(cleaned.split(" ").firstOrNull().orEmpty()).take(6)
                val board = activeAiProvider().generateStoryboardExplainer(cleaned, languageCode, grounded)
                _storyboardState.value = UiLoadState.Success(board)
                if (isSignedIn) {
                    cloudRepo.logAiUsage(activeAiProvider().providerId, languageCode, cleaned.length.coerceAtLeast(1), "storyboard")
                }
            } catch (e: TimeoutCancellationException) {
                _storyboardState.value = UiLoadState.Error("Explainer storyboard timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Storyboard", "Storyboard generation failed", e)
                _storyboardState.value = UiLoadState.Error(e.localizedMessage ?: "Failed to generate explainer video storyboard.")
            }
        }
    }

    fun clearStoryboard() {
        audioPlayer.stopNarrationOnly()
        _storyboardState.value = UiLoadState.Success(null)
    }

    // --- DAILY CALENDAR REFLECTION & AUTO-GENERATED PLANS ---
    fun generateDailyReflection(entry: DailyCalendarEntry, languageCode: String) {
        if (!isOnline.value) {
            _dailyReflectionState.value = UiLoadState.Error("Connect online to generate a localized reflection.")
            return
        }
        _dailyReflectionState.value = UiLoadState.Loading
        viewModelScope.launch {
            try {
                val text = activeAiProvider().generateDailyReflection(entry, languageCode)
                _dailyReflectionState.value = UiLoadState.Success(text)
                if (isSignedIn) {
                    cloudRepo.logAiUsage(activeAiProvider().providerId, languageCode, entry.verseRef.length.coerceAtLeast(1), "devotional")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dailyReflectionState.value = UiLoadState.Error(e.localizedMessage ?: "Could not generate reflection.")
            }
        }
    }

    fun autoCreateReadingPlan(theme: String, totalDays: Int, languageCode: String) {
        if (!isSignedIn) {
            showMessage("Sign in with Google to save auto-generated plans.")
            return
        }
        val safeTheme = theme.trim().ifBlank { "Walking with Jesus" }
        val safeDays = totalDays.coerceIn(1, 366)
        _isGeneratingPlan.value = true
        viewModelScope.launch {
            try {
                val (title, items) = if (isOnline.value) {
                    try {
                        val aiPlan = activeAiProvider().generateReadingPlanSchedule(safeTheme, safeDays, languageCode)
                        if (isSignedIn) {
                            cloudRepo.logAiUsage(activeAiProvider().providerId, languageCode, safeTheme.length.coerceAtLeast(1), "plan")
                        }
                        aiPlan.title to aiPlan.dailyItems
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("PlanGen", "Falling back to offline canonical schedule", e)
                        "$safeTheme ($safeDays Days)" to DailyCalendarCatalog.generateOfflineReadingSchedule(safeTheme, safeDays)
                    }
                } else {
                    "$safeTheme ($safeDays Days)" to DailyCalendarCatalog.generateOfflineReadingSchedule(safeTheme, safeDays)
                }
                cloudRepo.createCustomPlan(title, safeTheme, languageCode, items)
                    .onSuccess { showMessage("Auto-created '$title'!") }
                    .onFailure { showError(it.localizedMessage ?: "Could not save reading plan.") }
            } finally {
                _isGeneratingPlan.value = false
            }
        }
    }

    fun advanceCustomPlan(plan: CustomPlanDoc) {
        viewModelScope.launch {
            val next = (plan.completedDays + 1).coerceAtMost(plan.totalDays)
            cloudRepo.advanceCustomPlan(plan.id, next, plan.totalDays)
                .onSuccess { showMessage("Plan progress updated: Day $next/${plan.totalDays}") }
        }
    }

    fun deleteCustomPlan(planId: String) {
        viewModelScope.launch {
            cloudRepo.deleteCustomPlan(planId)
                .onSuccess { showMessage("Reading plan deleted") }
        }
    }

    // --- CUSTOM UNLIMITED BATCHED QUIZZES (LANGUAGE + CLASS + 6 LEVELS + EXACT COUNT) ---
    fun prepareCustomQuiz(
        topic: String,
        languageCode: String,
        educationClass: String,
        difficultyLevel: String,
        questionCount: Int
    ) {
        val safeTopic = topic.trim().ifBlank { "Gospels & Faith" }
        val targetCount = questionCount.coerceAtLeast(1)
        if (!isOnline.value) {
            _quizPrepState.value = QuizPrepState(
                errorMessage = "Generating custom quizzes requires an internet connection. Verified offline quizzes remain available below."
            )
            return
        }
        quizPrepJob?.cancel()
        _quizPrepState.value = QuizPrepState(
            isPreparing = true,
            requestedCount = targetCount,
            generatedCount = 0,
            topic = safeTopic,
            languageCode = languageCode,
            educationClass = educationClass,
            difficultyLevel = difficultyLevel
        )

        quizPrepJob = viewModelScope.launch {
            try {
                val grounded = localRepo.lexicalSearch(safeTopic.split(" ").firstOrNull().orEmpty()).take(8)
                val collected = mutableListOf<QuizQuestion>()
                val existingStems = mutableListOf<String>()
                var attempts = 0
                val maxAttempts = ((targetCount + 9) / 10) + 3

                while (collected.size < targetCount && attempts < maxAttempts) {
                    attempts++
                    val remaining = targetCount - collected.size
                    val batchSize = remaining.coerceAtMost(10)
                    val batch = activeAiProvider().generateQuizBatch(
                        topic = safeTopic,
                        languageCode = languageCode,
                        educationClass = educationClass,
                        difficultyLevel = difficultyLevel,
                        batchSize = batchSize,
                        existingStems = existingStems,
                        groundedVerses = grounded
                    )
                    batch.forEach { q ->
                        val normalized = q.question.lowercase().trim()
                        if (collected.size < targetCount && normalized !in existingStems.map { it.lowercase().trim() }) {
                            collected.add(q)
                            existingStems.add(q.question)
                        }
                    }
                    _quizPrepState.update { it.copy(generatedCount = collected.size) }
                }

                if (collected.isEmpty()) {
                    _quizPrepState.update {
                        it.copy(isPreparing = false, errorMessage = "Unable to generate questions. Please try again.")
                    }
                    return@launch
                }

                val langLabel = LanguageCatalog.byCode(languageCode).englishName
                val quiz = BibleQuiz(
                    id = "custom_${System.currentTimeMillis()}",
                    title = "$safeTopic ($difficultyLevel • $langLabel)",
                    category = educationClass,
                    difficulty = difficultyLevel,
                    sourceType = "ai_generated",
                    questions = collected
                )
                _quizPrepState.update {
                    it.copy(isPreparing = false, generatedCount = collected.size, readyQuiz = quiz, errorMessage = null)
                }
                if (isSignedIn) {
                    cloudRepo.logAiUsage(activeAiProvider().providerId, languageCode, safeTopic.length.coerceAtLeast(1), "quiz")
                }
            } catch (e: CancellationException) {
                _quizPrepState.update { it.copy(isPreparing = false, errorMessage = "Quiz preparation cancelled.") }
                throw e
            } catch (e: Exception) {
                Log.e("CustomQuiz", "Batch quiz generation failed", e)
                _quizPrepState.update {
                    it.copy(isPreparing = false, errorMessage = e.localizedMessage ?: "Failed to prepare custom quiz.")
                }
            }
        }
    }

    fun cancelQuizPreparation() {
        quizPrepJob?.cancel()
        _quizPrepState.update { it.copy(isPreparing = false) }
    }

    fun recordQuizResult(
        quiz: BibleQuiz,
        score: Int,
        wrongItems: List<QuizWrongItem> = emptyList(),
        languageCode: String = _selectedLanguage.value
    ) {
        viewModelScope.launch {
            val arr = JSONArray()
            wrongItems.forEach { w ->
                arr.put(
                    JSONObject().apply {
                        put("q", w.question)
                        put("chosen", w.chosenAnswer)
                        put("correct", w.correctAnswer)
                        put("ref", w.reference)
                        put("exp", w.explanation)
                    }
                )
            }
            localRepo.insertQuizResult(
                QuizResultEntity(
                    id = "qr_${System.currentTimeMillis()}",
                    quizId = quiz.id,
                    quizTitle = quiz.title,
                    sourceType = quiz.sourceType,
                    score = score,
                    totalQuestions = quiz.questions.size,
                    languageCode = languageCode,
                    difficulty = quiz.difficulty,
                    wrongCount = wrongItems.size,
                    wrongSummaryJson = arr.toString()
                )
            )
            if (isSignedIn && isOnline.value) {
                cloudRepo.recordQuizAttempt(quiz.id, quiz.title, quiz.sourceType, score, quiz.questions.size)
            }
            showMessage("Score saved offline: $score/${quiz.questions.size}")
        }
    }

    // --- PRAYERS & DEVOTIONALS ---
    fun addPrayer(title: String, details: String, category: String, privateNote: String, shareToCommunity: Boolean) {
        if (!isSignedIn) {
            showMessage("Sign in with Google to save prayers privately.")
            return
        }
        viewModelScope.launch {
            cloudRepo.createPrayer(title, details, category, privateNote, shareToCommunity, currentUserName ?: "Believer")
                .onSuccess { showMessage(if (shareToCommunity) "Saved & shared to Community Prayer Wall" else "Saved privately to your Prayer Journal") }
                .onFailure { showError(it.localizedMessage ?: "Could not save prayer.") }
        }
    }

    fun togglePrayerAnswered(prayer: PrayerEntryDoc) {
        viewModelScope.launch {
            cloudRepo.togglePrayerStatus(prayer.id, prayer.status != "answered")
                .onFailure { showError("Failed to update prayer status.") }
        }
    }

    fun deletePrayer(prayerId: String) {
        viewModelScope.launch {
            cloudRepo.deletePrayer(prayerId).onFailure { showError("Failed to delete prayer.") }
        }
    }

    fun toggleSaveDevotional(devotionalId: String, title: String, verseRef: String, saved: Boolean) {
        if (!isSignedIn) {
            showMessage("Sign in with Google to save favorite devotionals.")
            return
        }
        viewModelScope.launch {
            cloudRepo.toggleSavedDevotional(devotionalId, title, verseRef, saved)
                .onSuccess { showMessage(if (saved) "Removed from favorites" else "Saved devotional") }
        }
    }

    fun advanceReadingPlan(planId: String, completedDays: Int, totalDays: Int) {
        if (!isSignedIn) {
            showMessage("Sign in with Google to track reading plan streaks.")
            return
        }
        viewModelScope.launch {
            cloudRepo.advancePlanProgress(planId, completedDays, totalDays)
                .onSuccess { showMessage("Reading plan progress updated!") }
        }
    }

    fun toggleMediaFavorite(mediaId: String, mediaType: String, title: String, currentlyFav: Boolean) {
        if (!isSignedIn) {
            showMessage("Sign in with Google to save favorites.")
            return
        }
        viewModelScope.launch {
            cloudRepo.upsertMediaHistory(mediaId, mediaType, title, !currentlyFav, if (currentlyFav) 0 else 100)
                .onSuccess { showMessage(if (!currentlyFav) "Added to favorites" else "Removed from favorites") }
        }
    }

    // --- COMMUNITY ---
    fun publishCommunityPost(postType: String, body: String, verseRef: String) {
        if (!isSignedIn) { showMessage("Sign in with Google to post in Community."); return }
        if (!isOnline.value) { showError("Community requires an online connection."); return }
        viewModelScope.launch {
            cloudRepo.createCommunityPost(currentUserName ?: "Believer", postType, body, verseRef)
                .onSuccess { showMessage("Shared with community") }
                .onFailure { showError(it.localizedMessage ?: "Failed to publish post.") }
        }
    }

    fun likePost(postId: String) {
        if (!isSignedIn) return
        viewModelScope.launch { cloudRepo.incrementPostLike(postId).onFailure { showError("Unable to register like.") } }
    }

    fun openPostComments(postId: String?) { _activeCommentsPostId.value = postId }

    fun submitComment(postId: String, body: String) {
        if (!isSignedIn) return
        viewModelScope.launch {
            cloudRepo.addComment(postId, currentUserName ?: "Believer", body)
                .onSuccess { showMessage("Comment posted") }
                .onFailure { showError(it.localizedMessage ?: "Failed to post comment.") }
        }
    }

    fun reportCommunityPost(postId: String, reason: String) {
        if (!isSignedIn) return
        viewModelScope.launch {
            cloudRepo.reportPost(postId, reason)
                .onSuccess { showMessage("Report submitted for admin review.") }
                .onFailure { showError(it.localizedMessage ?: "Failed to submit report.") }
        }
    }

    // --- ADMIN ---
    fun moderatePost(postId: String, hide: Boolean) {
        viewModelScope.launch {
            cloudRepo.moderatePostStatus(postId, hide)
                .onSuccess { showMessage(if (hide) "Post hidden" else "Post restored") }
                .onFailure { showError("Admin moderation failed.") }
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            cloudRepo.resolveReport(reportId, status)
                .onSuccess { showMessage("Report marked $status") }
                .onFailure { showError("Could not update report.") }
        }
    }

    fun updateGlobalSettings(dailyLimit: Int, providerId: String, communityEnabled: Boolean, maintenanceMsg: String) {
        viewModelScope.launch {
            cloudRepo.saveAppSettings(dailyLimit, providerId, communityEnabled, maintenanceMsg)
                .onSuccess { showMessage("App settings updated") }
                .onFailure { showError("Could not save admin settings.") }
        }
    }

    fun registerTranslationLicense(code: String, name: String, langCode: String, publisher: String, copyrightOwner: String, licenseStatus: String, availabilityStatus: String) {
        viewModelScope.launch {
            cloudRepo.saveTranslationLicense(code, name, langCode, publisher, copyrightOwner, licenseStatus, availabilityStatus)
                .onSuccess { showMessage("License registry entry saved") }
                .onFailure { showError("Failed to save license entry.") }
        }
    }

    fun deleteProfileData(onDone: () -> Unit) {
        viewModelScope.launch {
            cloudRepo.deleteUserAccountData()
                .onSuccess { showMessage("Profile data deleted"); onDone() }
                .onFailure { showError("Could not delete profile document.") }
        }
    }

    fun showMessage(msg: String) { _feedback.update { it.copy(snackbarMessage = msg, errorMessage = null) } }
    fun showError(msg: String) { _feedback.update { it.copy(errorMessage = msg, snackbarMessage = null) } }
    fun clearFeedback() { _feedback.value = BibleAiUiFeedback() }

    override fun onCleared() {
        super.onCleared()
        quizPrepJob?.cancel()
        autoSyncJob?.cancel()
        prefetchJob?.cancel()
        autoLoadJob?.cancel()
        cooldownJob?.cancel()
        audioPlayer.release()
    }
}
