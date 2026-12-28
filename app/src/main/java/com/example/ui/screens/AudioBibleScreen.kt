package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import com.example.R
import com.example.data.AudioPlayerState
import com.example.data.LanguageCatalog
import com.example.data.local.BibleBookEntity
import com.example.ui.AutoOfflineSyncState
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.PlatformModeBadge
import com.example.ui.components.SanctuaryBannerImage
import com.example.ui.theme.PlayfairDisplayFamily

private val audioQueue = listOf(
    Triple("PSA", "Psalms", 23),
    Triple("PSA", "Psalms", 1),
    Triple("PSA", "Psalms", 91),
    Triple("PSA", "Psalms", 121),
    Triple("GEN", "Genesis", 1),
    Triple("PRO", "Proverbs", 3),
    Triple("ISA", "Isaiah", 40),
    Triple("MAT", "Matthew", 5),
    Triple("JHN", "John", 1),
    Triple("JHN", "John", 3),
    Triple("JHN", "John", 14),
    Triple("ROM", "Romans", 8),
    Triple("1CO", "1 Corinthians", 13),
    Triple("PHP", "Philippians", 4),
    Triple("HEB", "Hebrews", 11)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioBibleScreen(
    audioState: AudioPlayerState,
    books: List<BibleBookEntity> = emptyList(),
    bookCachedCounts: Map<String, Int> = emptyMap(),
    autoSyncState: AutoOfflineSyncState = AutoOfflineSyncState(),
    primaryLangCode: String,
    subLangCode: String,
    speakSubLang: Boolean,
    isPreparingLanguage: Boolean,
    onSelectPrimaryLang: (String) -> Unit,
    onSelectSubLang: (String) -> Unit,
    onToggleSpeakSubLang: (Boolean) -> Unit,
    onPlaySample: (String, String, Int) -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var showPrimaryPicker by remember { mutableStateOf(false) }
    var showSubPicker by remember { mutableStateOf(false) }
    var showAllBooksPicker by remember { mutableStateOf(false) }

    val primaryLang = LanguageCatalog.byCode(primaryLangCode)
    val subLangLabel = if (subLangCode == "none") "None (Off)" else LanguageCatalog.byCode(subLangCode).displayLabel

    val stepAudioChapter: (Int) -> Unit = { delta ->
        if (books.isNotEmpty()) {
            val idx = books.indexOfFirst { it.bookId == audioState.bookId }.takeIf { it >= 0 } ?: 0
            val book = books[idx]
            val targetCh = (audioState.chapter.takeIf { it > 0 } ?: 1) + delta
            when {
                targetCh in 1..book.chapterCount -> onPlaySample(book.bookId, book.name, targetCh)
                targetCh > book.chapterCount && idx < books.lastIndex -> {
                    val nextBook = books[idx + 1]
                    onPlaySample(nextBook.bookId, nextBook.name, 1)
                }
                targetCh < 1 && idx > 0 -> {
                    val prevBook = books[idx - 1]
                    onPlaySample(prevBook.bookId, prevBook.name, prevBook.chapterCount)
                }
                else -> onPlaySample(book.bookId, book.name, targetCh.coerceIn(1, book.chapterCount))
            }
        } else {
            val currentIdx = audioQueue.indexOfFirst {
                it.first == audioState.bookId && it.third == audioState.chapter
            }.coerceAtLeast(0)
            val target = audioQueue[(currentIdx + delta + audioQueue.size) % audioQueue.size]
            onPlaySample(target.first, target.second, target.third)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Audio Bible", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(
                isOfflineCapability = true,
                label = if (autoSyncState.isComplete) "ALL 66 OFFLINE" else "AUTO ${autoSyncState.cachedChapters}/${autoSyncState.totalChapters}"
            )
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Main Audio Bible Language + Sub-Language Selector Card
            item {
                GoldAccentCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Audio Bible Language", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${LanguageCatalog.all.size} languages",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        // Prominent Main Audio Language Button
                        OutlinedButton(
                            onClick = { showPrimaryPicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_primary_lang_button")
                        ) {
                            Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Audio Language: ${primaryLang.displayLabel} (Change)",
                                maxLines = 1
                            )
                        }
                        // Quick 1-Tap Language Row for Instant Audio Switching
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val quickLangs = listOf("en", "te", "hi", "ta", "kn", "ml", "bn", "mr", "es", "fr")
                            items(quickLangs.size) { i ->
                                val lang = LanguageCatalog.byCode(quickLangs[i])
                                FilterChip(
                                    selected = primaryLangCode == lang.code,
                                    onClick = { onSelectPrimaryLang(lang.code) },
                                    label = { Text(lang.nativeName) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { showPrimaryPicker = true },
                                    label = { Text("All 20+") }
                                )
                            }
                        }
                        // Separate Sub-Language / Subtitle Selector
                        OutlinedButton(
                            onClick = { showSubPicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_sub_lang_button")
                        ) {
                            Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (subLangCode == "none") "Sub-Language / Subtitle: Off (Tap to pair)"
                                else "Sub-Language / Subtitle: ${LanguageCatalog.byCode(subLangCode).displayLabel}",
                                maxLines = 1
                            )
                        }
                        if (subLangCode != "none") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Also speak $subLangLabel after each verse",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(checked = speakSubLang, onCheckedChange = onToggleSpeakSubLang)
                            }
                        }
                        Text(
                            "Switch Main Audio Language to listen in any of the 20 languages immediately. Add a Sub-Language to see and hear both verse by verse.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Player + Dual-Language Caption Stage
            item {
                GoldAccentCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SanctuaryBannerImage(
                            drawableRes = R.drawable.img_audio_sanctuary_1798183368555,
                            contentDescription = "Candlelit Audio Bible studio",
                            aspectRatio = 16f / 9f,
                            modifier = Modifier.clip(MaterialTheme.shapes.large)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(audioState.currentTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(audioState.currentSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        PlatformModeBadge(
                            isOfflineCapability = true,
                            label = if (audioState.backgroundServiceActive) "LOCK-SCREEN CONTROLS ACTIVE" else "BACKGROUND AUDIO READY"
                        )

                        if (isPreparingLanguage) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Preparing selected language & subtitle cache...", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        // Live Dual-Language Verse Caption Stage
                        val currentPrimaryLine = audioState.primaryLines.getOrNull(audioState.currentVerseIndex)
                        val currentSubLine = audioState.subLines.getOrNull(audioState.currentVerseIndex)
                        if (!currentPrimaryLine.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audio_live_caption_stage")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${LanguageCatalog.byCode(audioState.primaryLanguageCode).displayLabel}${if (!audioState.speakingSubNow && audioState.isPlaying) " • Speaking" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = currentPrimaryLine,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = PlayfairDisplayFamily)
                                    )
                                    if (!currentSubLine.isNullOrBlank() && audioState.subLanguageCode != "none") {
                                        Text(
                                            text = "${LanguageCatalog.byCode(audioState.subLanguageCode).displayLabel}${if (audioState.speakingSubNow && audioState.isPlaying) " • Speaking" else " • Subtitle"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = currentSubLine,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        val progress = if (audioState.totalVerses > 0) {
                            ((audioState.currentVerseIndex + 1).toFloat() / audioState.totalVerses.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (audioState.totalVerses > 0) "Verse ${audioState.currentVerseIndex + 1} of ${audioState.totalVerses}" else "Select a chapter below to begin listening",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { stepAudioChapter(-1) }) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous chapter", modifier = Modifier.size(30.dp))
                            }
                            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primary) {
                                IconButton(
                                    onClick = {
                                        if (audioState.totalVerses == 0) {
                                            val first = audioQueue.first()
                                            onPlaySample(first.first, first.second, first.third)
                                        } else onTogglePlay()
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play or pause",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onStop) { Icon(Icons.Rounded.Stop, "Stop audio", modifier = Modifier.size(28.dp)) }
                            IconButton(onClick = { stepAudioChapter(1) }) {
                                Icon(Icons.Rounded.SkipNext, "Next chapter", modifier = Modifier.size(30.dp))
                            }
                        }

                        if (!audioState.ttsVoiceWarning.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(audioState.ttsVoiceWarning.orEmpty(), style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = {
                                        runCatching { context.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
                                            .onFailure {
                                                runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                                            }
                                    }) { Text("Open Device Voice Settings") }
                                }
                            }
                        }

                        if (!audioState.errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(audioState.errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Playback Speed", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                                FilterChip(selected = audioState.speed == spd, onClick = { onSetSpeed(spd) }, label = { Text("${spd}x") })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Bedtime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                if (audioState.sleepSecondsRemaining > 0) "Sleep Timer: ${audioState.sleepSecondsRemaining / 60}m ${audioState.sleepSecondsRemaining % 60}s" else "Sleep Timer",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0 to "Off", 10 to "10m", 20 to "20m", 30 to "30m", 60 to "60m")) { (mins, label) ->
                                FilterChip(selected = audioState.sleepTimerMinutes == mins, onClick = { onSetSleepTimer(mins) }, label = { Text(label) })
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("All 66 Books (Gen–Rev)", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { showAllBooksPicker = true },
                        modifier = Modifier.testTag("audio_all_books_picker_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Any Book")
                    }
                }
            }
            item { Text("Quick Listen Queue", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }

            items(audioQueue) { (id, name, ch) ->
                val isCurrent = audioState.bookId == id && audioState.chapter == ch
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlaySample(id, name, ch) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.75.dp, if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("$name $ch", style = MaterialTheme.typography.titleSmall, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium)
                            Text(
                                "${primaryLang.englishName}${if (subLangCode != "none") " + ${LanguageCatalog.byCode(subLangCode).englishName}" else ""} • On-Device Narration",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (isCurrent && audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play $name $ch",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showPrimaryPicker) {
        LanguagePickerSheet(
            title = "Select Main Audio Language",
            selectedCode = primaryLangCode,
            onSelect = { onSelectPrimaryLang(it) },
            onDismiss = { showPrimaryPicker = false }
        )
    }

    if (showSubPicker) {
        LanguagePickerSheet(
            title = "Select Sub-Language / Subtitle",
            selectedCode = subLangCode,
            includeNoneOption = true,
            onSelect = { onSelectSubLang(it) },
            onDismiss = { showSubPicker = false }
        )
    }

    if (showAllBooksPicker) {
        var bookQuery by remember { mutableStateOf("") }
        var testamentFilter by remember { mutableStateOf("ALL") }
        val filtered = books.filter { b ->
            (testamentFilter == "ALL" || b.testament == testamentFilter) &&
                (bookQuery.isBlank() || b.name.contains(bookQuery, ignoreCase = true))
        }
        ModalBottomSheet(onDismissRequest = { showAllBooksPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(520.dp)
            ) {
                Text("Listen to Any of 66 Books", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bookQuery,
                    onValueChange = { bookQuery = it },
                    placeholder = { Text("Search Genesis to Revelation...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All (66)", "OT" to "OT (39)", "NT" to "NT (27)").forEach { (k, label) ->
                        FilterChip(selected = testamentFilter == k, onClick = { testamentFilter = k }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.bookId }) { book ->
                        val cached = bookCachedCounts[book.bookId] ?: 0
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPlaySample(book.bookId, book.name, 1)
                                    showAllBooksPicker = false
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
                                    Text("${book.chapterCount} chapters • ${book.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (cached > 0) {
                                    PlatformModeBadge(
                                        isOfflineCapability = cached >= book.chapterCount,
                                        label = if (cached >= book.chapterCount) "OFFLINE" else "$cached/${book.chapterCount}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
