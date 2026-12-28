package com.example

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferencesManager
import com.example.data.AudioPlayerManager
import com.example.data.BibleCloudRepository
import com.example.data.BibleRepository
import com.example.data.NetworkMonitor
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.findActivity
import com.example.data.local.BibleDatabase
import com.example.data.signOutUser
import kotlinx.coroutines.Job
import com.example.ui.AppTab
import com.example.ui.BibleAiViewModel
import com.example.ui.DiscoverSection
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiTeacherScreen
import com.example.ui.screens.AudioBibleScreen
import com.example.ui.screens.BibleComparisonScreen
import com.example.ui.screens.BibleReaderScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DevotionalScreen
import com.example.ui.screens.DiscoverHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingAuthScreen
import com.example.ui.screens.PrayerScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.QuizzesScreen
import com.example.ui.screens.SermonsScreen
import com.example.ui.screens.VideoAndExplainerScreen
import com.example.ui.screens.WorshipScreen
import com.example.ui.screens.study.BibleHighlightsScreen
import com.example.ui.screens.study.BookmarksScreen
import com.example.ui.screens.study.FavoriteVersesScreen
import com.example.ui.screens.study.MyBibleStudyScreen
import com.example.ui.screens.study.MyNotesScreen
import com.example.ui.screens.study.StudyHistoryScreen
import com.example.ui.theme.BibleAiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Mandatory Firebase App Check wiring with launch intent before UI/ViewModels
        configureAppCheck(this, intent)
        ensureNotificationChannel()
        enableEdgeToEdge()

        setContent {
            BibleAiTheme(darkTheme = true) {
                BibleAiRoot()
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Daily Scripture & Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily Bible verse reminders, reading plans, and MINISTRY announcements."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "bible_ai_daily"
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector
)

private val navItems = listOf(
    NavItem(AppTab.HOME, "Home", Icons.Rounded.Home),
    NavItem(AppTab.BIBLE, "Bible", Icons.AutoMirrored.Rounded.MenuBook),
    NavItem(AppTab.TEACHER, "AI Teach", Icons.Rounded.AutoAwesome),
    NavItem(AppTab.PRAY, "Pray", Icons.Rounded.VolunteerActivism),
    NavItem(AppTab.DISCOVER, "More", Icons.Rounded.Explore)
)

@Composable
private fun BibleAiRoot() {
    val context = LocalContext.current
    val activityContext = remember(context) { context.findActivity() ?: context }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(activityContext) { CredentialManager.create(activityContext) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            autoSignInJob = attemptAutoSignIn(
                context = activityContext,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        OnboardingAuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onBeforeSignIn = {
                autoSignInJob?.cancel()
                autoSignInJob = null
            }
        )
    } else {
        key(user.uid) {
            val vm: BibleAiViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val db = BibleDatabase.getInstance(context)
                        BibleAiViewModel(
                            localRepo = BibleRepository(db.bibleDao()),
                            cloudRepo = BibleCloudRepository(context),
                            audioPlayer = AudioPlayerManager(context),
                            networkMonitor = NetworkMonitor(context),
                            prefs = AppPreferencesManager(context),
                            currentUserId = user.uid,
                            currentUserName = user.displayName ?: user.email?.substringBefore("@") ?: "Believer"
                        )
                    }
                }
            )
            BibleAiMainShell(
                vm = vm,
                userEmail = user.email,
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun BibleAiMainShell(
    vm: BibleAiViewModel,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val discoverSection by vm.discoverSection.collectAsStateWithLifecycle()
    val darkReaderMode by vm.darkReaderMode.collectAsStateWithLifecycle()
    val fontSize by vm.readerFontSize.collectAsStateWithLifecycle()
    val selectedLang by vm.selectedLanguage.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val audioState by vm.audioState.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val readerSelection by vm.readerSelection.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    val translations by vm.translations.collectAsStateWithLifecycle()
    val chapterVerses by vm.chapterVerses.collectAsStateWithLifecycle()
    val importedChapters by vm.importedChapters.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val highlights by vm.highlights.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val comparisonRows by vm.comparisonRows.collectAsStateWithLifecycle()
    val comparisonTranslations by vm.comparisonTranslations.collectAsStateWithLifecycle()
    val comparisonImportingCodes by vm.comparisonImportingCodes.collectAsStateWithLifecycle()
    val comparisonErrors by vm.comparisonErrors.collectAsStateWithLifecycle()
    val aiMessages by vm.aiMessages.collectAsStateWithLifecycle()
    val aiStreamingState by vm.aiStreamingState.collectAsStateWithLifecycle()
    val storyboardState by vm.storyboardState.collectAsStateWithLifecycle()
    val dailyReflectionState by vm.dailyReflectionState.collectAsStateWithLifecycle()
    val isGeneratingPlan by vm.isGeneratingPlan.collectAsStateWithLifecycle()
    val customPlans by vm.customPlans.collectAsStateWithLifecycle()
    val quizPrepState by vm.quizPrepState.collectAsStateWithLifecycle()
    val autoSyncState by vm.autoSyncState.collectAsStateWithLifecycle()
    val bookCachedCounts by vm.bookCachedCounts.collectAsStateWithLifecycle()
    val audioBookCachedCounts by vm.audioBookCachedCounts.collectAsStateWithLifecycle()
    val cachedChapterCount by vm.cachedChapterCount.collectAsStateWithLifecycle()
    val isTranslatingChapter by vm.isTranslatingChapter.collectAsStateWithLifecycle()
    val primaryAudioLang by vm.primaryAudioLang.collectAsStateWithLifecycle()
    val subAudioLang by vm.subAudioLang.collectAsStateWithLifecycle()
    val speakSubLang by vm.speakSubLang.collectAsStateWithLifecycle()
    val todayAiUsed by vm.todayAiUsageCount.collectAsStateWithLifecycle()
    val prayersState by vm.prayersState.collectAsStateWithLifecycle()
    val savedDevotionals by vm.savedDevotionals.collectAsStateWithLifecycle()
    val planProgress by vm.planProgress.collectAsStateWithLifecycle()
    val quizAttempts by vm.quizAttempts.collectAsStateWithLifecycle()
    val mediaHistory by vm.mediaHistory.collectAsStateWithLifecycle()
    val communityPostsState by vm.communityPostsState.collectAsStateWithLifecycle()
    val activeComments by vm.activePostComments.collectAsStateWithLifecycle()
    val activeCommentsPostId by vm.activeCommentsPostId.collectAsStateWithLifecycle()
    val adminReportsState by vm.adminReportsState.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()

    // v00.1.3 offline study tools, lesson progress, quiz history, sync recovery, prefs & AI guard
    val favoriteVerses by vm.favoriteVerses.collectAsStateWithLifecycle()
    val localHighlights by vm.localHighlights.collectAsStateWithLifecycle()
    val localNotes by vm.localNotes.collectAsStateWithLifecycle()
    val chapterBookmarks by vm.chapterBookmarks.collectAsStateWithLifecycle()
    val verseBookmarks by vm.verseBookmarks.collectAsStateWithLifecycle()
    val studyHistory by vm.studyHistory.collectAsStateWithLifecycle()
    val videoLessonProgressMap by vm.videoLessonProgressMap.collectAsStateWithLifecycle()
    val quizResults by vm.quizResults.collectAsStateWithLifecycle()
    val syncFailures by vm.syncFailures.collectAsStateWithLifecycle()
    val lastAudioPrefs by vm.lastAudioPrefs.collectAsStateWithLifecycle()
    val lastReaderPrefs by vm.lastReaderPrefs.collectAsStateWithLifecycle()
    val notificationPrefs by vm.notificationPrefs.collectAsStateWithLifecycle()
    val studyPrefs by vm.studyPrefs.collectAsStateWithLifecycle()
    val initialVideoLessonId by vm.initialVideoLessonId.collectAsStateWithLifecycle()
    val lessonSubtitleState by vm.lessonSubtitleState.collectAsStateWithLifecycle()
    val isTranslatingSubtitle by vm.isTranslatingSubtitle.collectAsStateWithLifecycle()
    val aiCooldownSeconds by vm.aiCooldownSeconds.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasPromptedNotifications by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        vm.showMessage(if (granted) "Notifications enabled for daily verses & updates" else "You can enable notifications anytime in Profile & Settings.")
    }
    LaunchedEffect(Unit) {
        if (!notificationsGranted && !hasPromptedNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPromptedNotifications = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val msg = feedback.errorMessage ?: feedback.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearFeedback()
        }
    }

    BibleAiTheme(darkTheme = darkReaderMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                            if (!(activeTab == AppTab.DISCOVER && discoverSection == DiscoverSection.AUDIO)) {
                                MiniAudioPlayerBar(
                                    audioState = audioState,
                                    onTogglePlay = vm::toggleAudioPlayback,
                                    onOpenAudioScreen = { vm.openDiscoverSection(DiscoverSection.AUDIO) },
                                    onDismiss = vm::stopAudio
                                )
                            }
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                navItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = activeTab == item.tab,
                                        onClick = { vm.selectTab(item.tab) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            navItems.forEach { item ->
                                NavigationRailItem(
                                    selected = activeTab == item.tab,
                                    onClick = { vm.selectTab(item.tab) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (activeTab) {
                            AppTab.HOME -> HomeScreen(
                                userProfile = userProfile,
                                readerSelection = readerSelection,
                                lastAudioPrefs = lastAudioPrefs,
                                videoLessonProgressMap = videoLessonProgressMap,
                                favoriteVerses = favoriteVerses,
                                chapterBookmarks = chapterBookmarks,
                                customPlans = customPlans,
                                isOnline = isOnline,
                                isAdmin = vm.isAdmin,
                                todayAiUsed = todayAiUsed,
                                dailyAiLimit = appSettings.dailyAiLimit,
                                cachedChaptersCount = cachedChapterCount,
                                totalBibleChapters = autoSyncState.totalChapters,
                                onOpenTab = vm::selectTab,
                                onOpenSection = vm::openDiscoverSection,
                                onContinueReading = { vm.selectTab(AppTab.BIBLE) },
                                onContinueListening = vm::resumeLastAudio,
                                onOpenVideoLesson = vm::openVideoLessonFromHome,
                                onOpenChapter = vm::navigateToReader,
                                onAskAboutDailyVerse = { prompt ->
                                    vm.selectTab(AppTab.TEACHER)
                                    vm.askAiBibleTeacher(prompt, "explain")
                                }
                            )

                            AppTab.BIBLE -> BibleReaderScreen(
                                books = books,
                                translations = translations,
                                selection = readerSelection,
                                verses = chapterVerses,
                                importedChapters = importedChapters,
                                bookmarks = bookmarks,
                                highlights = highlights,
                                notes = notes,
                                favoriteVerses = favoriteVerses,
                                chapterBookmarks = chapterBookmarks,
                                verseBookmarks = verseBookmarks,
                                localHighlights = localHighlights,
                                localNotes = localNotes,
                                defaultBookmarkFolder = studyPrefs.defaultBookmarkFolder,
                                syncFailures = syncFailures,
                                searchResults = searchResults,
                                fontSizeSp = fontSize,
                                darkReaderMode = darkReaderMode,
                                isTranslating = isTranslatingChapter,
                                isOnline = isOnline,
                                autoSyncState = autoSyncState,
                                bookCachedCounts = bookCachedCounts,
                                onSelectChapter = { id, name, ch -> vm.navigateToReader(id, name, ch) },
                                onNavigateAdjacentChapter = vm::navigateAdjacentChapter,
                                onSelectTranslation = vm::setTranslation,
                                onSelectLanguage = vm::selectReaderLanguage,
                                onTranslateChapter = vm::translateAndCacheChapter,
                                onRetryFailedSync = vm::retryFailedSyncChapters,
                                onFontSizeChange = vm::setReaderFontSize,
                                onToggleTheme = vm::toggleDarkReaderMode,
                                onSearch = vm::searchScripture,
                                onToggleChapterBookmark = { vm.toggleChapterBookmark() },
                                onToggleFavoriteVerse = vm::toggleFavoriteVerse,
                                onToggleVerseBookmark = vm::toggleVerseBookmark,
                                onToggleBookmark = vm::toggleBookmark,
                                onSetHighlight = vm::setHighlight,
                                onSaveNote = vm::saveVerseNote,
                                onSaveChapterNote = vm::saveChapterNote,
                                onRecordVerseStudyEvent = vm::recordVerseStudyEvent,
                                onSaveScrollIndex = vm::saveLastReaderScrollIndex,
                                onOpenComparison = { vm.openDiscoverSection(DiscoverSection.COMPARISON) },
                                onPlayAudio = {
                                    vm.playCurrentChapterAudio()
                                    vm.openDiscoverSection(DiscoverSection.AUDIO)
                                },
                                onAskAiVerse = { v ->
                                    vm.selectTab(AppTab.TEACHER)
                                    vm.askAiBibleTeacher("Explain ${v.bookName} ${v.chapter}:${v.verse} (${v.translationCode}) step by step: \"${v.text}\"", "explain")
                                },
                                onNotify = vm::showMessage
                            )

                            AppTab.TEACHER -> AiTeacherScreen(
                                messages = aiMessages,
                                streamingState = aiStreamingState,
                                selectedLanguage = selectedLang,
                                isOnline = isOnline,
                                todayUsed = todayAiUsed,
                                dailyLimit = appSettings.dailyAiLimit,
                                activeProviderId = appSettings.defaultAiProvider,
                                cooldownSeconds = aiCooldownSeconds,
                                onSelectLanguage = vm::setLanguage,
                                onOpenScriptureRef = vm::openScriptureReference,
                                onAsk = { vm.askAiBibleTeacher(it, "study") }
                            )

                            AppTab.PRAY -> PrayerScreen(
                                prayersState = prayersState,
                                onAddPrayer = vm::addPrayer,
                                onToggleAnswered = vm::togglePrayerAnswered,
                                onDeletePrayer = vm::deletePrayer,
                                onNotify = vm::showMessage
                            )

                            AppTab.DISCOVER -> when (discoverSection) {
                                DiscoverSection.HUB -> DiscoverHubScreen(
                                    isAdmin = vm.isAdmin,
                                    onOpenSection = vm::openDiscoverSection
                                )
                                DiscoverSection.STUDY_TOOLS -> MyBibleStudyScreen(
                                    favoriteCount = favoriteVerses.size,
                                    highlightCount = localHighlights.size,
                                    noteCount = localNotes.size,
                                    bookmarkCount = chapterBookmarks.size + verseBookmarks.size,
                                    historyCount = studyHistory.size,
                                    lastReaderPrefs = lastReaderPrefs,
                                    latestHistory = studyHistory.firstOrNull(),
                                    studyPrefs = studyPrefs,
                                    isSignedIn = vm.isSignedIn,
                                    isOnline = isOnline,
                                    onOpenSection = vm::openDiscoverSection,
                                    onContinueReading = { id, name, ch, tr -> vm.navigateToReader(id, name, ch, tr) },
                                    onUpdateAutoSync = { vm.saveStudyPrefs(autoSyncStudyOnline = it) },
                                    onUpdateDefaultFolder = { vm.saveStudyPrefs(defaultBookmarkFolder = it) },
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.FAVORITE_VERSES -> FavoriteVersesScreen(
                                    favoriteVerses = favoriteVerses,
                                    onOpenChapter = vm::navigateToReader,
                                    onRemoveFavorite = vm::removeFavoriteVerse,
                                    onNotify = vm::showMessage,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.STUDY_TOOLS) }
                                )
                                DiscoverSection.BIBLE_HIGHLIGHTS -> BibleHighlightsScreen(
                                    books = books,
                                    highlights = localHighlights,
                                    onOpenChapter = vm::navigateToReader,
                                    onChangeHighlightColor = vm::updateHighlightColor,
                                    onRemoveHighlight = vm::removeLocalHighlight,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.STUDY_TOOLS) }
                                )
                                DiscoverSection.MY_NOTES -> MyNotesScreen(
                                    notes = localNotes,
                                    currentReader = readerSelection,
                                    onOpenChapter = vm::navigateToReader,
                                    onSaveChapterNote = vm::saveChapterNote,
                                    onUpdateNote = vm::updateNoteContent,
                                    onDeleteNote = vm::deleteNote,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.STUDY_TOOLS) }
                                )
                                DiscoverSection.BOOKMARKS -> BookmarksScreen(
                                    chapterBookmarks = chapterBookmarks,
                                    verseBookmarks = verseBookmarks,
                                    onOpenChapter = vm::navigateToReader,
                                    onMoveChapterFolder = vm::updateChapterBookmarkFolder,
                                    onRemoveChapterBookmark = vm::removeChapterBookmark,
                                    onMoveVerseFolder = vm::updateVerseBookmarkFolder,
                                    onRemoveVerseBookmark = vm::removeVerseBookmark,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.STUDY_TOOLS) }
                                )
                                DiscoverSection.STUDY_HISTORY -> StudyHistoryScreen(
                                    history = studyHistory,
                                    lastReaderPrefs = lastReaderPrefs,
                                    lastReaderScrollIndex = studyPrefs.lastReaderScrollIndex,
                                    onOpenChapter = vm::navigateToReader,
                                    onDeleteItem = vm::deleteStudyHistoryItem,
                                    onClearHistory = vm::clearStudyHistory,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.STUDY_TOOLS) }
                                )
                                DiscoverSection.COMPARISON -> BibleComparisonScreen(
                                    selection = readerSelection,
                                    availableTranslations = translations,
                                    selectedTranslations = comparisonTranslations,
                                    rows = comparisonRows,
                                    importingCodes = comparisonImportingCodes,
                                    importErrors = comparisonErrors,
                                    isOnline = isOnline,
                                    onToggleTranslation = vm::toggleComparisonTranslation,
                                    onRetryTranslation = vm::retryComparisonTranslation,
                                    onOpenVerseInReader = { id, name, ch, tr -> vm.navigateToReader(id, name, ch, tr) },
                                    onNotify = vm::showMessage,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.AUDIO -> AudioBibleScreen(
                                    audioState = audioState,
                                    books = books,
                                    bookCachedCounts = audioBookCachedCounts,
                                    autoSyncState = autoSyncState,
                                    primaryLangCode = primaryAudioLang,
                                    subLangCode = subAudioLang,
                                    speakSubLang = speakSubLang,
                                    isPreparingLanguage = isTranslatingChapter,
                                    onSelectPrimaryLang = vm::setPrimaryAudioLang,
                                    onSelectSubLang = vm::setSubAudioLang,
                                    onToggleSpeakSubLang = vm::setSpeakSubLang,
                                    onPlaySample = { id, name, ch -> vm.playBilingualAudioChapter(id, name, ch, 0) },
                                    onTogglePlay = vm::toggleAudioPlayback,
                                    onStop = vm::stopAudio,
                                    onSetSpeed = vm::setAudioSpeed,
                                    onSetSleepTimer = vm::setAudioSleepTimer,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.VIDEO -> VideoAndExplainerScreen(
                                    isOnline = isOnline,
                                    selectedLanguage = selectedLang,
                                    lessonProgressMap = videoLessonProgressMap,
                                    initialLessonId = initialVideoLessonId,
                                    subtitleTranslationState = lessonSubtitleState,
                                    isTranslatingSubtitle = isTranslatingSubtitle,
                                    storyboardState = storyboardState,
                                    onSaveLessonProgress = vm::saveVideoLessonProgress,
                                    onTranslateLessonSubtitle = vm::translateLessonStepSubtitle,
                                    onOpenScriptureRef = vm::openScriptureReference,
                                    onGenerateStoryboard = vm::generateExplainerStoryboard,
                                    onClearStoryboard = vm::clearStoryboard,
                                    onSpeakScene = vm::speakStoryboardScene,
                                    onStopNarration = vm::stopNarrationOnly,
                                    onNotify = vm::showMessage,
                                    onBack = {
                                        vm.clearInitialVideoLesson()
                                        vm.openDiscoverSection(DiscoverSection.HUB)
                                    }
                                )
                                DiscoverSection.QUIZZES -> QuizzesScreen(
                                    isOnline = isOnline,
                                    selectedLanguage = selectedLang,
                                    prepState = quizPrepState,
                                    attempts = quizAttempts,
                                    localResults = quizResults,
                                    onPrepareCustomQuiz = vm::prepareCustomQuiz,
                                    onCancelPreparation = vm::cancelQuizPreparation,
                                    onOpenScriptureRef = vm::openScriptureReference,
                                    onFinishQuiz = vm::recordQuizResult,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.DEVOTIONALS -> DevotionalScreen(
                                    isOnline = isOnline,
                                    selectedLanguage = selectedLang,
                                    savedDevotionals = savedDevotionals,
                                    planProgress = planProgress,
                                    customPlans = customPlans,
                                    dailyReflectionState = dailyReflectionState,
                                    isGeneratingPlan = isGeneratingPlan,
                                    onGenerateDailyReflection = vm::generateDailyReflection,
                                    onAutoCreatePlan = vm::autoCreateReadingPlan,
                                    onAdvanceCustomPlan = vm::advanceCustomPlan,
                                    onDeleteCustomPlan = vm::deleteCustomPlan,
                                    onToggleSave = vm::toggleSaveDevotional,
                                    onAdvancePlan = vm::advanceReadingPlan,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.WORSHIP -> WorshipScreen(
                                    mediaHistory = mediaHistory,
                                    onToggleFavorite = { id, title, fav -> vm.toggleMediaFavorite(id, "worship", title, fav) },
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.SERMONS -> SermonsScreen(
                                    mediaHistory = mediaHistory,
                                    onToggleSave = { id, title, fav -> vm.toggleMediaFavorite(id, "sermon", title, fav) },
                                    onAskAiAboutSermon = { prompt ->
                                        vm.selectTab(AppTab.TEACHER)
                                        vm.askAiBibleTeacher(prompt, "study")
                                    },
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.COMMUNITY -> CommunityScreen(
                                    isOnline = isOnline,
                                    postsState = communityPostsState,
                                    activeComments = activeComments,
                                    activeCommentsPostId = activeCommentsPostId,
                                    onCreatePost = vm::publishCommunityPost,
                                    onLikePost = vm::likePost,
                                    onOpenComments = vm::openPostComments,
                                    onSubmitComment = vm::submitComment,
                                    onReportPost = vm::reportCommunityPost,
                                    onNotify = vm::showMessage,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.PROFILE -> ProfileSettingsScreen(
                                    userProfile = userProfile,
                                    userEmail = userEmail,
                                    translations = translations,
                                    bookmarks = bookmarks,
                                    notes = notes,
                                    darkReaderMode = darkReaderMode,
                                    selectedLanguage = selectedLang,
                                    isAdmin = vm.isAdmin,
                                    notificationsGranted = notificationsGranted,
                                    notificationPrefs = notificationPrefs,
                                    onSaveNotificationPrefs = vm::saveNotificationPrefs,
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onSelectLanguage = vm::setLanguage,
                                    onToggleTheme = vm::toggleDarkReaderMode,
                                    onToggleReminders = vm::toggleReminders,
                                    onOpenAdmin = { vm.openDiscoverSection(DiscoverSection.ADMIN) },
                                    onDeleteAccountData = { vm.deleteProfileData(onSignOut) },
                                    onSignOut = onSignOut,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                                DiscoverSection.ADMIN -> AdminDashboardScreen(
                                    isAdmin = vm.isAdmin,
                                    reportsState = adminReportsState,
                                    appSettings = appSettings,
                                    onResolveReport = vm::resolveReport,
                                    onModeratePost = vm::moderatePost,
                                    onSaveSettings = vm::updateGlobalSettings,
                                    onRegisterLicense = vm::registerTranslationLicense,
                                    onBack = { vm.openDiscoverSection(DiscoverSection.HUB) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
