package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BibleShareHelper
import com.example.data.BookmarkDoc
import com.example.data.HighlightDoc
import com.example.data.LanguageCatalog
import com.example.data.NoteDoc
import com.example.data.local.BibleBookEntity
import com.example.data.local.BibleVerseEntity
import com.example.data.local.ChapterBookmarkEntity
import com.example.data.local.FavoriteVerseEntity
import com.example.data.local.SyncFailureEntity
import com.example.data.local.TranslationEntity
import com.example.data.local.VerseBookmarkEntity
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.VerseNoteEntity
import com.example.ui.screens.study.STUDY_BOOKMARK_FOLDERS
import com.example.ui.AutoOfflineSyncState
import com.example.ui.ReaderSelection
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.PlatformModeBadge
import com.example.ui.theme.HighlightAmber
import com.example.ui.theme.HighlightEmerald
import com.example.ui.theme.HighlightGold
import com.example.ui.theme.HighlightRose
import com.example.ui.theme.HighlightSapphire
import com.example.ui.theme.PlayfairDisplayFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleReaderScreen(
    books: List<BibleBookEntity>,
    translations: List<TranslationEntity>,
    selection: ReaderSelection,
    verses: List<BibleVerseEntity>,
    importedChapters: List<Int>,
    bookmarks: List<BookmarkDoc>,
    highlights: List<HighlightDoc>,
    notes: List<NoteDoc>,
    favoriteVerses: List<FavoriteVerseEntity> = emptyList(),
    chapterBookmarks: List<ChapterBookmarkEntity> = emptyList(),
    verseBookmarks: List<VerseBookmarkEntity> = emptyList(),
    localHighlights: List<VerseHighlightEntity> = emptyList(),
    localNotes: List<VerseNoteEntity> = emptyList(),
    defaultBookmarkFolder: String = "General",
    syncFailures: List<SyncFailureEntity> = emptyList(),
    searchResults: List<BibleVerseEntity>,
    fontSizeSp: Int,
    darkReaderMode: Boolean,
    isTranslating: Boolean,
    isOnline: Boolean,
    autoSyncState: AutoOfflineSyncState = AutoOfflineSyncState(),
    bookCachedCounts: Map<String, Int> = emptyMap(),
    onSelectChapter: (String, String, Int) -> Unit,
    onNavigateAdjacentChapter: (Int) -> Unit = {},
    onSelectTranslation: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onTranslateChapter: (String, String, Int, String) -> Unit,
    onRetryFailedSync: () -> Unit = {},
    onFontSizeChange: (Int) -> Unit,
    onToggleTheme: () -> Unit,
    onSearch: (String) -> Unit,
    onToggleChapterBookmark: () -> Unit = {},
    onToggleFavoriteVerse: (BibleVerseEntity) -> Unit = {},
    onToggleVerseBookmark: (BibleVerseEntity, String?) -> Unit = { _, _ -> },
    onToggleBookmark: (BibleVerseEntity, Boolean) -> Unit,
    onSetHighlight: (BibleVerseEntity, String?) -> Unit,
    onSaveNote: (BibleVerseEntity, String) -> Unit,
    onSaveChapterNote: (String, String, Int, String) -> Unit = { _, _, _, _ -> },
    onRecordVerseStudyEvent: (BibleVerseEntity, String) -> Unit = { _, _ -> },
    onSaveScrollIndex: (Int) -> Unit = {},
    onOpenComparison: () -> Unit,
    onPlayAudio: () -> Unit,
    onAskAiVerse: (BibleVerseEntity) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showBookSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showChapterNoteDialog by remember { mutableStateOf(false) }
    var selectedVerse by remember { mutableStateOf<BibleVerseEntity?>(null) }
    var lastSwipeDirection by remember { mutableIntStateOf(1) }
    val activeLang = LanguageCatalog.byTranslationCode(selection.translationCode) ?: LanguageCatalog.byCode("en")

    val highlightColorMap = remember {
        mapOf(
            "gold" to HighlightGold,
            "emerald" to HighlightEmerald,
            "sapphire" to HighlightSapphire,
            "amber" to HighlightAmber,
            "rose" to HighlightRose
        )
    }

    val currentBook = books.firstOrNull { it.bookId == selection.bookId }

    Column(modifier = modifier.fillMaxSize()) {
        // Reader Top Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { showBookSheet = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("select_book_chapter_button")
                    ) {
                        Text(
                            text = "${selection.bookName} ${selection.chapter}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = selection.translationCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    val isChapterBookmarked = chapterBookmarks.any { it.id == "${selection.bookId}_${selection.chapter}" }
                    val hasChapterNote = localNotes.any {
                        it.bookId == selection.bookId && it.chapter == selection.chapter && it.verse == 0
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleChapterBookmark, modifier = Modifier.testTag("reader_chapter_bookmark_button")) {
                            Icon(
                                if (isChapterBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                "Bookmark chapter",
                                tint = if (isChapterBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { showChapterNoteDialog = true }, modifier = Modifier.testTag("reader_chapter_note_button")) {
                            Icon(
                                Icons.Rounded.EditNote,
                                "Chapter note",
                                tint = if (hasChapterNote) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { showSearchSheet = true }, modifier = Modifier.testTag("bible_search_button")) {
                            Icon(Icons.Rounded.Search, "Search Scripture", modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = onPlayAudio, modifier = Modifier.testTag("reader_play_audio_button")) {
                            Icon(Icons.Rounded.Headphones, "Listen offline audio", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = onOpenComparison, modifier = Modifier.testTag("reader_compare_button")) {
                            Icon(Icons.Rounded.CompareArrows, "Compare translations", modifier = Modifier.size(22.dp))
                        }
                        IconButton(
                            onClick = {
                                if (verses.isEmpty()) {
                                    onNotify("No verses loaded yet to share.")
                                } else {
                                    val trName = translations.firstOrNull { it.code.equals(selection.translationCode, true) }?.name
                                        ?: selection.translationCode
                                    val formatted = BibleShareHelper.formatBibleChapter(
                                        bookName = selection.bookName,
                                        chapter = selection.chapter,
                                        translationName = trName,
                                        verses = verses
                                    )
                                    if (!BibleShareHelper.shareText(context, formatted)) {
                                        onNotify("No app available to share this chapter.")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("reader_share_chapter_button")
                        ) {
                            Icon(Icons.Rounded.Share, "Share chapter", modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { showSettingsSheet = true }, modifier = Modifier.testTag("reader_settings_button")) {
                            Icon(Icons.Rounded.FormatSize, "Reading preferences", modifier = Modifier.size(22.dp))
                        }
                    }
                }

                // Language picker + quick English versions + offline badge
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        val badgeLabel = when {
                            autoSyncState.isComplete -> "ALL 66 OFFLINE"
                            autoSyncState.isSyncing -> "AUTO ${autoSyncState.cachedChapters}/${autoSyncState.totalChapters}"
                            else -> "OFFLINE ${autoSyncState.cachedChapters}/${autoSyncState.totalChapters}"
                        }
                        PlatformModeBadge(
                            isOfflineCapability = true,
                            label = badgeLabel
                        )
                    }
                    item {
                        FilterChip(
                            selected = true,
                            onClick = { showLanguageSheet = true },
                            leadingIcon = { Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${activeLang.nativeName} (${activeLang.englishName})") },
                            modifier = Modifier.testTag("reader_language_picker_button")
                        )
                    }
                    items(listOf("KJV", "WEB", "ASV")) { code ->
                        FilterChip(
                            selected = selection.translationCode == code,
                            onClick = { onSelectTranslation(code) },
                            label = { Text(code, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                    if (syncFailures.isNotEmpty() && isOnline) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = onRetryFailedSync,
                                leadingIcon = { Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Retry ${syncFailures.size} failed") },
                                modifier = Modifier.testTag("reader_retry_sync_chip")
                            )
                        }
                    }
                }

                // Compact Prev / Next + Right-to-Left Swipe Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            lastSwipeDirection = -1
                            onNavigateAdjacentChapter(-1)
                        },
                        modifier = Modifier.testTag("reader_prev_chapter_button")
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous chapter", modifier = Modifier.size(18.dp))
                        Text("Prev Ch", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Swipe, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Swipe ← → chapters",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            lastSwipeDirection = 1
                            onNavigateAdjacentChapter(1)
                        },
                        modifier = Modifier.testTag("reader_next_chapter_button")
                    ) {
                        Text("Next Ch", style = MaterialTheme.typography.labelMedium)
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next chapter", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Swipeable Chapter Container (Swipe Right -> Left = Next Chapter, Left -> Right = Prev Chapter)
        var cumulativeDrag by remember(selection.bookId, selection.chapter) { mutableFloatStateOf(0f) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selection.bookId, selection.chapter) {
                    detectHorizontalDragGestures(
                        onDragStart = { cumulativeDrag = 0f },
                        onHorizontalDrag = { _, dragAmount -> cumulativeDrag += dragAmount },
                        onDragEnd = {
                            if (cumulativeDrag < -110f) {
                                lastSwipeDirection = 1
                                onNavigateAdjacentChapter(1)
                            } else if (cumulativeDrag > 110f) {
                                lastSwipeDirection = -1
                                onNavigateAdjacentChapter(-1)
                            }
                            cumulativeDrag = 0f
                        },
                        onDragCancel = { cumulativeDrag = 0f }
                    )
                }
                .testTag("reader_swipe_container")
        ) {
            AnimatedContent(
                targetState = Triple(selection.bookId, selection.chapter, selection.translationCode),
                transitionSpec = {
                    val dir = lastSwipeDirection
                    (slideInHorizontally { if (dir >= 0) it / 5 else -it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (dir >= 0) -it / 5 else it / 5 } + fadeOut())
                },
                label = "chapter_swipe_transition"
            ) { _ ->
                val readerListState = rememberLazyListState()
                LaunchedEffect(readerListState, selection.bookId, selection.chapter) {
                    snapshotFlow { readerListState.firstVisibleItemIndex }
                        .collect { idx ->
                            if (idx > 0) onSaveScrollIndex(idx)
                        }
                }
                LazyColumn(
                    state = readerListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentBook != null && importedChapters.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Saved offline:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(importedChapters) { ch ->
                                        FilterChip(
                                            selected = ch == selection.chapter,
                                            onClick = {
                                                lastSwipeDirection = if (ch >= selection.chapter) 1 else -1
                                                onSelectChapter(currentBook.bookId, currentBook.name, ch)
                                            },
                                            label = { Text("Ch $ch") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (verses.isEmpty()) {
                        item {
                            GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (isTranslating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(34.dp),
                                            strokeWidth = 3.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = "Loading ${selection.bookName} ${selection.chapter}...",
                                            style = MaterialTheme.typography.headlineMedium,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Saving in ${activeLang.englishName} on your device so you can read and listen offline afterward.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = "Open ${selection.bookName} ${selection.chapter} (${activeLang.englishName})",
                                            style = MaterialTheme.typography.headlineMedium,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (isOnline) {
                                                "Tap below to load this chapter and save it permanently offline in ${activeLang.englishName}."
                                            } else {
                                                "Connect to the internet once to save ${selection.bookName} ${selection.chapter} (${activeLang.englishName}) offline."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Button(
                                            onClick = { onTranslateChapter(selection.bookId, selection.bookName, selection.chapter, activeLang.code) },
                                            enabled = isOnline && !isTranslating,
                                            modifier = Modifier.testTag("translate_chapter_button")
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (isOnline) "Retry Loading Chapter" else "Reconnect to Sync Automatically")
                                        }
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text("Quick chapters:", style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val quick = listOf(
                                            Triple("GEN", "Genesis", 1),
                                            Triple("EXO", "Exodus", 1),
                                            Triple("PSA", "Psalms", 23),
                                            Triple("PSA", "Psalms", 91),
                                            Triple("PRO", "Proverbs", 3),
                                            Triple("MAT", "Matthew", 5),
                                            Triple("JHN", "John", 1),
                                            Triple("ROM", "Romans", 8),
                                            Triple("1CO", "1 Corinthians", 13),
                                            Triple("PHP", "Philippians", 4)
                                        )
                                        items(quick) { (id, name, ch) ->
                                            OutlinedButton(onClick = {
                                                onSelectChapter(id, name, ch)
                                            }) {
                                                Text("$name $ch")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "${selection.bookName} ${selection.chapter}",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${translations.firstOrNull { it.code == selection.translationCode }?.name ?: selection.translationCode} • Swipe ← → for next/previous chapter",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!activeLang.hasBundledPublicDomain) {
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "AI-assisted ${activeLang.displayLabel} reading • Saved offline on your device.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        items(verses, key = { "${it.translationCode}_${it.bookId}_${it.chapter}_${it.verse}" }) { verse ->
                            val bmKey = "${verse.bookId}_${verse.chapter}_${verse.verse}_${verse.translationCode}"
                            val isFavorite = favoriteVerses.any { it.id == bmKey }
                            val isBookmarked = verseBookmarks.any { it.id == bmKey } || bookmarks.any { it.id == bmKey }
                            val hlColor = localHighlights.firstOrNull {
                                it.bookId == verse.bookId && it.chapter == verse.chapter && it.verse == verse.verse
                            }?.colorHex ?: highlights.firstOrNull {
                                it.bookId == verse.bookId && it.chapter == verse.chapter && it.verse == verse.verse
                            }?.colorHex
                            val hasNote = localNotes.any {
                                it.bookId == verse.bookId && it.chapter == verse.chapter && it.verse == verse.verse
                            } || notes.any {
                                it.bookId == verse.bookId && it.chapter == verse.chapter && it.verse == verse.verse
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedVerse = verse },
                                shape = MaterialTheme.shapes.medium,
                                color = hlColor?.let { highlightColorMap[it] } ?: Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${verse.verse}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = PlayfairDisplayFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(28.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = verse.text,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = PlayfairDisplayFamily,
                                                fontSize = fontSizeSp.sp,
                                                lineHeight = (fontSizeSp * 1.55).sp
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        if (isFavorite || isBookmarked || hasNote) {
                                            Spacer(Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (isFavorite) {
                                                    Icon(Icons.Rounded.Favorite, "Favourite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                }
                                                if (isBookmarked) {
                                                    Icon(Icons.Rounded.Bookmark, "Bookmarked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                }
                                                if (hasNote) {
                                                    Icon(Icons.Rounded.EditNote, "Has study note", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Chapter Navigation Footer
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 24.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        lastSwipeDirection = -1
                                        onNavigateAdjacentChapter(-1)
                                    }
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, null, modifier = Modifier.size(18.dp))
                                    Text("Previous")
                                }
                                Button(
                                    onClick = {
                                        lastSwipeDirection = 1
                                        onNavigateAdjacentChapter(1)
                                    }
                                ) {
                                    Text("Next Chapter")
                                    Icon(Icons.Rounded.ChevronRight, null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    // 66-Book Selector Sheet
    if (showBookSheet) {
        var testamentFilter by remember { mutableStateOf("ALL") }
        var bookQuery by remember { mutableStateOf("") }
        val filteredBooks = books.filter { b ->
            (testamentFilter == "ALL" || b.testament == testamentFilter) &&
                (bookQuery.isBlank() || b.name.contains(bookQuery, ignoreCase = true) || b.category.contains(bookQuery, ignoreCase = true))
        }

        ModalBottomSheet(onDismissRequest = { showBookSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(520.dp)
            ) {
                Text("66 Canonical Bible Books", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bookQuery,
                    onValueChange = { bookQuery = it },
                    placeholder = { Text("Search book or category...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All (66)", "OT" to "Old Testament (39)", "NT" to "New Testament (27)").forEach { (key, label) ->
                        FilterChip(
                            selected = testamentFilter == key,
                            onClick = { testamentFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filteredBooks, key = { it.bookId }) { book ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val defaultChapter = when (book.bookId) {
                                        "PSA" -> 23
                                        "PRO" -> 3
                                        "ISA" -> 40
                                        "MAT" -> 5
                                        "ROM" -> 8
                                        "1CO" -> 13
                                        "PHP" -> 4
                                        "HEB" -> 11
                                        else -> 1
                                    }
                                    onSelectChapter(book.bookId, book.name, defaultChapter)
                                    showBookSheet = false
                                },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${book.orderIndex}. ${book.name}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${book.category} • ${book.chapterCount} ch. • ${book.shortSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                val cachedCount = bookCachedCounts[book.bookId] ?: 0
                                val isFullBook = cachedCount >= book.chapterCount
                                if (cachedCount > 0) {
                                    PlatformModeBadge(
                                        isOfflineCapability = isFullBook,
                                        label = if (isFullBook) "OFFLINE" else "$cachedCount/${book.chapterCount}"
                                    )
                                } else {
                                    Text(
                                        "0/${book.chapterCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Verse Action Sheet (Favourite, Highlight, Bookmark + Folder, Personal Note, Copy, Share, Ask AI)
    selectedVerse?.let { verse ->
        val bmKey = "${verse.bookId}_${verse.chapter}_${verse.verse}_${verse.translationCode}"
        val isFavorite = favoriteVerses.any { it.id == bmKey }
        val existingBookmark = verseBookmarks.firstOrNull { it.id == bmKey }
        val isBookmarked = existingBookmark != null || bookmarks.any { it.id == bmKey }
        val existingNote = localNotes.firstOrNull {
            it.bookId == verse.bookId && it.chapter == verse.chapter && it.verse == verse.verse
        }?.content ?: notes.firstOrNull {
            it.bookId == verse.bookId && it.chapter == verse.chapter && it.verse == verse.verse
        }?.content.orEmpty()
        var noteText by remember(verse) { mutableStateOf(existingNote) }
        var selectedFolder by remember(verse) { mutableStateOf(existingBookmark?.folder ?: defaultBookmarkFolder) }

        ModalBottomSheet(onDismissRequest = { selectedVerse = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "${verse.bookName} ${verse.chapter}:${verse.verse} (${verse.translationCode})",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(verse.text, style = MaterialTheme.typography.bodyLarge)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Highlight:", style = MaterialTheme.typography.labelLarge)
                    listOf("gold" to HighlightGold, "emerald" to HighlightEmerald, "sapphire" to HighlightSapphire, "amber" to HighlightAmber, "rose" to HighlightRose).forEach { (key, col) ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(col)
                                .clickable { onSetHighlight(verse, key) }
                        )
                    }
                    TextButton(onClick = { onSetHighlight(verse, null) }) { Text("Clear") }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Bookmark folder:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(STUDY_BOOKMARK_FOLDERS) { folder ->
                            FilterChip(
                                selected = selectedFolder == folder,
                                onClick = { selectedFolder = folder },
                                label = { Text(folder, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        TextButton(
                            onClick = { onToggleFavoriteVerse(verse) },
                            modifier = Modifier.testTag("verse_menu_favorite_button")
                        ) {
                            Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isFavorite) "Favourited" else "Favourite")
                        }
                    }
                    item {
                        TextButton(
                            onClick = { onToggleVerseBookmark(verse, selectedFolder) },
                            modifier = Modifier.testTag("verse_menu_bookmark_button")
                        ) {
                            Icon(if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBookmarked) "Bookmarked" else "Bookmark")
                        }
                    }
                    item {
                        TextButton(
                            onClick = {
                                val text = BibleShareHelper.formatBibleVerse(
                                    verseText = verse.text,
                                    reference = "${verse.bookName} ${verse.chapter}:${verse.verse}",
                                    translationName = verse.translationCode
                                )
                                BibleShareHelper.copyText(context, "Bible Verse", text)
                                onRecordVerseStudyEvent(verse, "Copied")
                                onNotify("Verse copied")
                            },
                            modifier = Modifier.testTag("verse_menu_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                    }
                    item {
                        TextButton(
                            onClick = {
                                val text = BibleShareHelper.formatBibleVerse(
                                    verseText = verse.text,
                                    reference = "${verse.bookName} ${verse.chapter}:${verse.verse}",
                                    translationName = verse.translationCode
                                )
                                onRecordVerseStudyEvent(verse, "Shared")
                                if (!BibleShareHelper.shareText(context, text)) {
                                    onNotify("No app available to share right now.")
                                }
                            },
                            modifier = Modifier.testTag("verse_menu_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Personal study note (saved offline)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verse_menu_note_input"),
                    minLines = 2,
                    maxLines = 4
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onRecordVerseStudyEvent(verse, "Asked AI")
                            onAskAiVerse(verse)
                            selectedVerse = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ask AI")
                    }
                    Button(
                        onClick = {
                            if (noteText.isNotBlank()) {
                                onSaveNote(verse, noteText)
                                selectedVerse = null
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verse_menu_save_note_button")
                    ) {
                        Text("Save Note")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showChapterNoteDialog) {
        val existingChapterNote = localNotes.firstOrNull {
            it.bookId == selection.bookId && it.chapter == selection.chapter && it.verse == 0
        }?.content.orEmpty()
        var chapterNoteText by remember(selection.bookId, selection.chapter, existingChapterNote) {
            mutableStateOf(existingChapterNote)
        }
        AlertDialog(
            onDismissRequest = { showChapterNoteDialog = false },
            title = { Text("Chapter Note — ${selection.bookName} ${selection.chapter}") },
            text = {
                OutlinedTextField(
                    value = chapterNoteText,
                    onValueChange = { chapterNoteText = it },
                    placeholder = { Text("Write reflections or an outline for this chapter...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_chapter_note_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (chapterNoteText.isNotBlank()) {
                            onSaveChapterNote(selection.bookId, selection.bookName, selection.chapter, chapterNoteText)
                            showChapterNoteDialog = false
                        }
                    },
                    modifier = Modifier.testTag("reader_save_chapter_note_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showChapterNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Reading Preferences Sheet
    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Reading Preferences", style = MaterialTheme.typography.headlineMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scripture Font Size: ${fontSizeSp}sp", style = MaterialTheme.typography.bodyLarge)
                }
                Slider(
                    value = fontSizeSp.toFloat(),
                    onValueChange = { onFontSizeChange(it.toInt()) },
                    valueRange = 14f..28f
                )
                OutlinedButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(if (darkReaderMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (darkReaderMode) "Switch to Parchment Light Mode" else "Switch to Sanctuary Dark Mode")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Lexical Search Sheet
    if (showSearchSheet) {
        var query by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showSearchSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(460.dp)
            ) {
                Text("Offline Scripture Search (Lexical)", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Searches verified local SQLite verses directly using SQL LIKE matching.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearch(it)
                    },
                    placeholder = { Text("Try: shepherd, peace, light, faith...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(searchResults) { res ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTranslation(res.translationCode)
                                    onSelectChapter(res.bookId, res.bookName, res.chapter)
                                    showSearchSheet = false
                                },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "${res.bookName} ${res.chapter}:${res.verse} (${res.translationCode})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(res.text, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        LanguagePickerSheet(
            title = "Select Bible Language",
            selectedCode = activeLang.code,
            onSelect = { onSelectLanguage(it) },
            onDismiss = { showLanguageSheet = false }
        )
    }
}
