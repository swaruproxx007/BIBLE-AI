package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.data.BibleShareHelper
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomPlanDoc
import com.example.data.LanguageCatalog
import com.example.data.LastAudioPrefs
import com.example.data.UserProfile
import com.example.data.local.ChapterBookmarkEntity
import com.example.data.local.DailyCalendarCatalog
import com.example.data.local.FavoriteVerseEntity
import com.example.data.local.VideoLessonCatalog
import com.example.data.local.VideoLessonProgressEntity
import com.example.ui.AppTab
import com.example.ui.DiscoverSection
import com.example.ui.ReaderSelection
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.NetworkStatusBanner
import com.example.ui.components.PlatformModeBadge
import com.example.ui.components.SanctuaryBannerImage

private data class ModuleShortcut(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isOffline: Boolean,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    readerSelection: ReaderSelection,
    lastAudioPrefs: LastAudioPrefs = LastAudioPrefs(),
    videoLessonProgressMap: Map<String, VideoLessonProgressEntity> = emptyMap(),
    favoriteVerses: List<FavoriteVerseEntity> = emptyList(),
    chapterBookmarks: List<ChapterBookmarkEntity> = emptyList(),
    customPlans: List<CustomPlanDoc> = emptyList(),
    isOnline: Boolean,
    isAdmin: Boolean,
    todayAiUsed: Int,
    dailyAiLimit: Int,
    cachedChaptersCount: Int = 0,
    totalBibleChapters: Int = 1189,
    onOpenTab: (AppTab) -> Unit,
    onOpenSection: (DiscoverSection) -> Unit,
    onContinueReading: () -> Unit,
    onContinueListening: () -> Unit = {},
    onOpenVideoLesson: (String) -> Unit = {},
    onOpenChapter: (String, String, Int, String?) -> Unit = { _, _, _, _ -> },
    onAskAboutDailyVerse: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayEntry = remember {
        val cal = java.util.Calendar.getInstance()
        DailyCalendarCatalog.entryForDate(
            year = cal.get(java.util.Calendar.YEAR),
            monthZeroBased = cal.get(java.util.Calendar.MONTH),
            dayOfMonth = cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    val continueLesson = remember(videoLessonProgressMap) {
        val inProgress = videoLessonProgressMap.values
            .filter { !it.isCompleted && it.progressPercent > 0 }
            .maxByOrNull { it.updatedAt }
        if (inProgress != null) {
            VideoLessonCatalog.byId(inProgress.lessonId)?.let { it to inProgress }
        } else {
            VideoLessonCatalog.lessons.firstOrNull { videoLessonProgressMap[it.id]?.isCompleted != true }
                ?.let { it to null }
        }
    }

    val recommendedLessons = remember(videoLessonProgressMap, continueLesson) {
        VideoLessonCatalog.lessons
            .filter { it.id != continueLesson?.first?.id && videoLessonProgressMap[it.id]?.isCompleted != true }
            .take(4)
            .ifEmpty { VideoLessonCatalog.lessons.take(3) }
    }

    val offlineShortcuts = listOf(
        ModuleShortcut(
            title = "Bible Reader",
            subtitle = if (cachedChaptersCount >= totalBibleChapters) "All 66 offline"
            else "66 • $cachedChaptersCount/$totalBibleChapters",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            isOffline = true,
            tag = "shortcut_bible_reader",
            onClick = { onOpenTab(AppTab.BIBLE) }
        ),
        ModuleShortcut(
            title = "Audio Bible",
            subtitle = "Background & 20 langs",
            icon = Icons.Rounded.Headphones,
            isOffline = true,
            tag = "shortcut_audio_bible",
            onClick = { onOpenSection(DiscoverSection.AUDIO) }
        ),
        ModuleShortcut(
            title = "Study Tools",
            subtitle = "${favoriteVerses.size} fav • ${chapterBookmarks.size} bm",
            icon = Icons.Rounded.Bookmarks,
            isOffline = true,
            tag = "shortcut_study_tools",
            onClick = { onOpenSection(DiscoverSection.STUDY_TOOLS) }
        )
    )

    val onlineShortcuts = buildList {
        add(ModuleShortcut("Video Classes", "Category lessons & CC", Icons.Rounded.OndemandVideo, false, "shortcut_videos") { onOpenSection(DiscoverSection.VIDEO) })
        add(ModuleShortcut("AI Bible Teacher", "Step-by-step • 20 langs", Icons.Rounded.AutoAwesome, false, "shortcut_ai_teacher") { onOpenTab(AppTab.TEACHER) })
        add(ModuleShortcut("Bible Quizzes", "Review & retry saved", Icons.Rounded.Quiz, false, "shortcut_quizzes") { onOpenSection(DiscoverSection.QUIZZES) })
        add(ModuleShortcut("Community", "Messages & WhatsApp", Icons.Rounded.Forum, false, "shortcut_community") { onOpenSection(DiscoverSection.COMMUNITY) })
        add(ModuleShortcut("Daily Plans", "Calendar & auto plans", Icons.Rounded.WbSunny, false, "shortcut_devotionals") { onOpenSection(DiscoverSection.DEVOTIONALS) })
        add(ModuleShortcut("Prayer Journal", "Private & consent-based", Icons.Rounded.VolunteerActivism, false, "shortcut_prayers") { onOpenTab(AppTab.PRAY) })
        add(ModuleShortcut("Worship", "Classic hymns library", Icons.Rounded.LibraryMusic, false, "shortcut_worship") { onOpenSection(DiscoverSection.WORSHIP) })
        add(ModuleShortcut("Compare 3x", "KJV, WEB & ASV", Icons.Rounded.CompareArrows, true, "shortcut_compare") { onOpenSection(DiscoverSection.COMPARISON) })
        add(ModuleShortcut("Sermons", "Teaching outlines", Icons.Rounded.RecordVoiceOver, false, "shortcut_sermons") { onOpenSection(DiscoverSection.SERMONS) })
        if (isAdmin) {
            add(ModuleShortcut("Admin Console", "Moderation & settings", Icons.Rounded.AdminPanelSettings, false, "shortcut_admin") { onOpenSection(DiscoverSection.ADMIN) })
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bible_ai_logo),
                        contentDescription = "BIBLE AI Armor Of The Lord Ministries Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
                            .testTag("home_app_logo")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Grace & Peace, ${userProfile?.displayName ?: "Friend"}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        Text(
                            text = "Your personalized Bible learning dashboard",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = { onOpenSection(DiscoverSection.PROFILE) },
                    modifier = Modifier.testTag("home_profile_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Profile and settings",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (!isOnline) {
            item { NetworkStatusBanner(isOnline = false) }
        }

        // 1. TODAY'S BIBLE VERSE
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                SanctuaryBannerImage(
                    drawableRes = R.drawable.img_hero_sanctuary_1798183366952,
                    contentDescription = "Today's Bible Verse banner",
                    aspectRatio = 16f / 9f
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.86f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TODAY'S BIBLE VERSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        PlatformModeBadge(isOfflineCapability = true, label = todayEntry.dateLabel)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "\"${todayEntry.verseText}\"",
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = Color(0xFFF5F1E8),
                        maxLines = 3
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = todayEntry.verseRef,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    val shareText = BibleShareHelper.formatBibleVerse(
                                        verseText = todayEntry.verseText,
                                        reference = todayEntry.verseRef,
                                        translationName = ""
                                    )
                                    BibleShareHelper.shareText(context, shareText)
                                },
                                modifier = Modifier.testTag("home_share_daily_verse_button")
                            ) {
                                Icon(Icons.Rounded.Share, "Share verse", tint = Color(0xFFF5F1E8), modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(
                                onClick = { onAskAboutDailyVerse("Explain ${todayEntry.verseRef} step by step: ${todayEntry.verseText}") },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("ask_ai_daily_verse_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ask AI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // 2. CONTINUE READING & 3. CONTINUE LISTENING
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoldAccentCard(
                    modifier = Modifier.weight(1f).testTag("home_continue_reading_card"),
                    onClick = onContinueReading
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                            Text("CONTINUE READING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${readerSelection.bookName} ${readerSelection.chapter}", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text("${readerSelection.translationCode} • Offline Ready", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                GoldAccentCard(
                    modifier = Modifier.weight(1f).testTag("home_continue_listening_card"),
                    onClick = onContinueListening
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Headphones, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                            Text("CONTINUE LISTENING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${lastAudioPrefs.bookName} ${lastAudioPrefs.chapter}", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(
                            "${LanguageCatalog.byCode(lastAudioPrefs.primaryLangCode).englishName} • v${lastAudioPrefs.verseIndex + 1}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. CONTINUE VIDEO CLASS
        continueLesson?.let { (lesson, progress) ->
            item {
                GoldAccentCard(
                    onClick = { onOpenVideoLesson(lesson.id) },
                    modifier = Modifier.fillMaxWidth().testTag("home_continue_video_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.OndemandVideo, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("CONTINUE VIDEO CLASS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            PlatformModeBadge(
                                isOfflineCapability = false,
                                label = if (progress != null) "STEP ${progress.lastSceneIndex + 1}/${lesson.steps.size}" else "${lesson.estimatedMinutes} MIN"
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lesson.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${lesson.category} • ${lesson.scriptureRef}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                Icon(Icons.Rounded.PlayArrow, "Resume video class", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(8.dp))
                            }
                        }
                        val pct = (progress?.progressPercent ?: 0) / 100f
                        LinearProgressIndicator(
                            progress = { pct.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(MaterialTheme.shapes.small)
                        )
                    }
                }
            }
        }

        // 5. TODAY'S READING PROGRESS
        item {
            val activePlan = customPlans.firstOrNull()
            val chaptersRead = userProfile?.totalChaptersRead ?: 0
            val offlinePct = if (totalBibleChapters > 0) (cachedChaptersCount.toFloat() / totalBibleChapters.toFloat()).coerceIn(0f, 1f) else 0f
            val completedLessonsCount = videoLessonProgressMap.values.count { it.isCompleted }

            GoldAccentCard(modifier = Modifier.fillMaxWidth().testTag("home_reading_progress_card")) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("TODAY'S READING PROGRESS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${userProfile?.streakCount ?: 1}-day streak", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$chaptersRead chapters read", style = MaterialTheme.typography.bodySmall)
                        Text("$completedLessonsCount/${VideoLessonCatalog.lessons.size} classes done", style = MaterialTheme.typography.bodySmall)
                    }
                    LinearProgressIndicator(
                        progress = { offlinePct },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(MaterialTheme.shapes.small)
                    )
                    Text(
                        "Offline Bible sync: $cachedChaptersCount / $totalBibleChapters chapters cached",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activePlan != null) {
                        val pPct = if (activePlan.totalDays > 0) (activePlan.completedDays.toFloat() / activePlan.totalDays.toFloat()).coerceIn(0f, 1f) else 0f
                        Text(
                            "Plan: ${activePlan.title} (${activePlan.completedDays}/${activePlan.totalDays} days)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        LinearProgressIndicator(
                            progress = { pPct },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(MaterialTheme.shapes.small)
                        )
                    }
                }
            }
        }

        // 6. MY BOOKMARKS & FAVOURITES
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Bookmarks", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { onOpenSection(DiscoverSection.STUDY_TOOLS) }) {
                    Text("View All")
                }
            }
            if (chapterBookmarks.isEmpty() && favoriteVerses.isEmpty()) {
                GoldAccentCard(onClick = { onOpenTab(AppTab.BIBLE) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Pin chapters or favourite verses in Bible Reader to see them offline right here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(chapterBookmarks.take(6), key = { "bm_${it.id}" }) { bm ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onOpenChapter(bm.bookId, bm.bookName, bm.chapter, bm.translationCode) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("${bm.bookName} ${bm.chapter}", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(bm.translationCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    items(favoriteVerses.take(6), key = { "fv_${it.id}" }) { fav ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .width(180.dp)
                                .clickable { onOpenChapter(fav.bookId, fav.bookName, fav.chapter, fav.translationCode) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Favorite, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("${fav.bookName} ${fav.chapter}:${fav.verse}", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(fav.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }

        // 7. RECOMMENDED BIBLE LESSONS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recommended Bible Lessons", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { onOpenSection(DiscoverSection.VIDEO) }) { Text("All Classes") }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(recommendedLessons, key = { it.id }) { lesson ->
                    GoldAccentCard(
                        onClick = { onOpenVideoLesson(lesson.id) },
                        modifier = Modifier.width(210.dp).testTag("recommended_lesson_${lesson.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlatformModeBadge(isOfflineCapability = false, label = lesson.category.uppercase())
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(
                                "${lesson.steps.size} steps • ${lesson.estimatedMinutes} min • ${lesson.scriptureRef}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Offline Shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Offline Scripture & Study", style = MaterialTheme.typography.titleMedium)
                PlatformModeBadge(isOfflineCapability = true, label = "OFFLINE")
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                offlineShortcuts.forEach { item ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(item.tag)
                            .clickable { item.onClick() },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(0.75.dp, Color(0xFF4CA97D).copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Icon(item.icon, null, tint = Color(0xFF4CA97D), modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }

        // More Modules
        item {
            Text("Explore All Modules", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                onlineShortcuts.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { shortcut ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(shortcut.tag)
                                    .clickable { shortcut.onClick() },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = shortcut.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(shortcut.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            shortcut.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Version Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { BibleShareHelper.shareText(context, BibleShareHelper.formatAppShare()) },
                    modifier = Modifier.testTag("home_share_app_button")
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share BIBLE AI App")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "BIBLE AI • Version ${stringResource(R.string.app_version)} • Next: v${stringResource(R.string.next_version)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.app_creator),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
