package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BibleShareHelper
import com.example.data.ExplainerStoryboard
import com.example.data.LanguageCatalog
import com.example.data.ParsedScriptureRef
import com.example.data.ScriptureReferenceParser
import com.example.data.UiLoadState
import com.example.data.local.VideoLesson
import com.example.data.local.VideoLessonCatalog
import com.example.data.local.VideoLessonProgressEntity
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.NetworkStatusBanner
import com.example.ui.components.PlatformModeBadge
import com.example.ui.components.SanctuaryBannerImage
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SuccessEmerald
import kotlinx.coroutines.delay

@Composable
fun VideoAndExplainerScreen(
    isOnline: Boolean,
    selectedLanguage: String,
    lessonProgressMap: Map<String, VideoLessonProgressEntity> = emptyMap(),
    initialLessonId: String? = null,
    subtitleTranslationState: Triple<String, String, String>? = null,
    isTranslatingSubtitle: Boolean = false,
    storyboardState: UiLoadState<ExplainerStoryboard?>,
    onSaveLessonProgress: (VideoLesson, Int, Boolean, String) -> Unit = { _, _, _, _ -> },
    onTranslateLessonSubtitle: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onOpenScriptureRef: (ParsedScriptureRef) -> Unit = {},
    onGenerateStoryboard: (String, String) -> Unit,
    onClearStoryboard: () -> Unit,
    onSpeakScene: (String, String) -> Unit,
    onStopNarration: () -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onStopNarration()
        onBack()
    }
    DisposableEffect(Unit) {
        onDispose { onStopNarration() }
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Video Classes, 1 = AI Explainer
    var category by remember { mutableStateOf("All") }
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, IN_PROGRESS, COMPLETED
    var activeLesson by remember(initialLessonId) {
        mutableStateOf(initialLessonId?.let { VideoLessonCatalog.byId(it) })
    }
    var customTopic by remember { mutableStateOf("Psalm 23 — The Lord Is My Shepherd") }
    var videoLanguage by remember(selectedLanguage) { mutableStateOf(selectedLanguage) }
    var showLangPicker by remember { mutableStateOf(false) }

    val openYouTube: (String) -> Unit = { queryOrUrl ->
        val uri = if (queryOrUrl.startsWith("http")) {
            Uri.parse(queryOrUrl)
        } else {
            Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(queryOrUrl)}")
        }
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            .onFailure { onNotify("No browser or YouTube app found on this device.") }
    }

    val filteredLessons = VideoLessonCatalog.lessons.filter { lesson ->
        val matchesCat = category == "All" || lesson.category == category
        val prog = lessonProgressMap[lesson.id]
        val matchesStatus = when (statusFilter) {
            "IN_PROGRESS" -> prog != null && !prog.isCompleted && prog.progressPercent > 0
            "COMPLETED" -> prog?.isCompleted == true
            else -> true
        }
        matchesCat && matchesStatus
    }
    val completedCount = lessonProgressMap.values.count { it.isCompleted }
    val activeStoryboard = (storyboardState as? UiLoadState.Success)?.data
    val activeLang = LanguageCatalog.byCode(videoLanguage)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onStopNarration(); onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Text("Video Classes", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(
                isOfflineCapability = true,
                label = "$completedCount/${VideoLessonCatalog.lessons.size} DONE"
            )
            Spacer(Modifier.width(8.dp))
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Bible Classes") },
                modifier = Modifier.testTag("tab_video_classes")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("AI Explainer") },
                modifier = Modifier.testTag("tab_ai_explainer")
            )
        }

        if (!isOnline && selectedTab == 1) {
            NetworkStatusBanner(isOnline = false, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val lessonNow = activeLesson
                if (lessonNow != null) {
                    item {
                        LessonPlayerCard(
                            lesson = lessonNow,
                            savedProgress = lessonProgressMap[lessonNow.id],
                            defaultSubtitleLang = selectedLanguage,
                            translatedSubtitle = subtitleTranslationState,
                            isTranslatingSubtitle = isTranslatingSubtitle,
                            isOnline = isOnline,
                            onTranslateStep = onTranslateLessonSubtitle,
                            onSaveProgress = onSaveLessonProgress,
                            onSpeak = onSpeakScene,
                            onStopNarration = onStopNarration,
                            onOpenRef = onOpenScriptureRef,
                            onWatchYouTube = { openYouTube(lessonNow.youtubeQuery) },
                            onClose = {
                                onStopNarration()
                                activeLesson = null
                            }
                        )
                    }
                } else {
                    item {
                        SanctuaryBannerImage(
                            drawableRes = R.drawable.img_video_teaching_1798183368938,
                            contentDescription = "BIBLE AI Video Classes",
                            aspectRatio = 16f / 9f,
                            modifier = Modifier.clip(MaterialTheme.shapes.large)
                        )
                    }
                }

                // Category-wise Chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VideoLessonCatalog.categories) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to "All", "IN_PROGRESS" to "In Progress", "COMPLETED" to "Completed").forEach { (key, label) ->
                                FilterChip(
                                    selected = statusFilter == key,
                                    onClick = { statusFilter = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                items(filteredLessons, key = { it.id }) { lesson ->
                    val prog = lessonProgressMap[lesson.id]
                    val completed = prog?.isCompleted == true
                    val pct = prog?.progressPercent ?: 0
                    val resumeStep = (prog?.lastSceneIndex ?: 0) + 1
                    GoldAccentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_lesson_card_${lesson.id}"),
                        onClick = { activeLesson = lesson }
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.OndemandVideo,
                                    contentDescription = null,
                                    tint = if (completed) SuccessEmerald else MaterialTheme.colorScheme.primary
                                )
                                Text(lesson.category, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.weight(1f))
                                PlatformModeBadge(
                                    isOfflineCapability = completed,
                                    label = if (completed) "COMPLETED" else "${lesson.steps.size} steps • ${lesson.estimatedMinutes}m"
                                )
                            }
                            Text(lesson.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${lesson.scriptureRef} • ${lesson.instructor}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                lesson.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (pct > 0 && !completed) {
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { activeLesson = lesson },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        when {
                                            completed -> "Replay"
                                            pct > 0 -> "Resume Step $resumeStep"
                                            else -> "Start Lesson"
                                        }
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSaveLessonProgress(
                                            lesson,
                                            if (completed) 0 else lesson.steps.lastIndex,
                                            !completed,
                                            prog?.subtitleLanguageCode ?: selectedLanguage
                                        )
                                    }
                                ) {
                                    Icon(
                                        if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        null,
                                        tint = if (completed) SuccessEmerald else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (completed) "Done" else "Mark Done")
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "No camera or microphone permission is needed to watch Bible Video Classes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GoldAccentCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Generate Custom Explainer Video", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                "Creates a step-by-step animated storyboard in any of the 20 languages with narration, subtitles, and YouTube links.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = customTopic,
                                onValueChange = { customTopic = it },
                                label = { Text("Bible topic or chapter") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("explainer_topic_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { showLangPicker = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(activeLang.englishName, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        if (customTopic.isNotBlank()) onGenerateStoryboard(customTopic, videoLanguage)
                                    },
                                    enabled = storyboardState !is UiLoadState.Loading && isOnline,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("generate_explainer_button")
                                ) {
                                    if (storyboardState is UiLoadState.Loading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Creating...")
                                    } else {
                                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Create Video")
                                    }
                                }
                            }
                            if (storyboardState is UiLoadState.Error) {
                                Text(storyboardState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                if (activeStoryboard != null) {
                    item {
                        StoryboardVideoPlayer(
                            storyboard = activeStoryboard,
                            onSpeakScene = onSpeakScene,
                            onStopNarration = onStopNarration,
                            onOpenRef = onOpenScriptureRef,
                            onWatchYouTube = { openYouTube(activeStoryboard.youtubeQuery) },
                            onClose = onClearStoryboard
                        )
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showLangPicker) {
        LanguagePickerSheet(
            title = "Explainer Video Language",
            selectedCode = videoLanguage,
            onSelect = { videoLanguage = it },
            onDismiss = { showLangPicker = false }
        )
    }
}

@Composable
private fun LessonPlayerCard(
    lesson: VideoLesson,
    savedProgress: VideoLessonProgressEntity?,
    defaultSubtitleLang: String,
    translatedSubtitle: Triple<String, String, String>?,
    isTranslatingSubtitle: Boolean,
    isOnline: Boolean,
    onTranslateStep: (String, String, String, String, String) -> Unit,
    onSaveProgress: (VideoLesson, Int, Boolean, String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopNarration: () -> Unit,
    onOpenRef: (ParsedScriptureRef) -> Unit,
    onWatchYouTube: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var stepIdx by remember(lesson.id) {
        mutableIntStateOf((savedProgress?.lastSceneIndex ?: 0).coerceIn(0, lesson.steps.lastIndex))
    }
    var subtitleLang by remember(lesson.id) {
        mutableStateOf(savedProgress?.subtitleLanguageCode?.takeIf { it.isNotBlank() } ?: defaultSubtitleLang)
    }
    var isCompleted by remember(lesson.id, savedProgress?.isCompleted) {
        mutableStateOf(savedProgress?.isCompleted == true)
    }
    var isAutoPlaying by remember(lesson.id) { mutableStateOf(false) }
    var showSubtitlePicker by remember { mutableStateOf(false) }

    val step = lesson.steps.getOrElse(stepIdx) { lesson.steps.first() }
    val showTranslated = subtitleLang != "en" && translatedSubtitle != null
    val displayHeading = if (showTranslated) translatedSubtitle!!.first else step.heading
    val displayNarration = if (showTranslated) translatedSubtitle!!.second else step.narration
    val displayTakeaway = if (showTranslated) translatedSubtitle!!.third else step.keyTakeaway

    LaunchedEffect(lesson.id, stepIdx, subtitleLang) {
        onSaveProgress(lesson, stepIdx, isCompleted || stepIdx == lesson.steps.lastIndex, subtitleLang)
        if (subtitleLang != "en" && isOnline) {
            onTranslateStep(step.heading, step.scriptureQuote, step.narration, step.keyTakeaway, subtitleLang)
        }
    }

    LaunchedEffect(isAutoPlaying, stepIdx) {
        if (isAutoPlaying) {
            onSpeak("$displayHeading. $displayNarration", subtitleLang)
            delay(step.durationSec * 1000L)
            if (stepIdx < lesson.steps.lastIndex) {
                stepIdx++
            } else {
                isAutoPlaying = false
                isCompleted = true
                onSaveProgress(lesson, stepIdx, true, subtitleLang)
            }
        }
    }

    GoldAccentCard(modifier = Modifier.testTag("video_lesson_player_card")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Step ${stepIdx + 1} of ${lesson.steps.size} • ${lesson.category}${if (isCompleted) " • Completed" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCompleted) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            val body = "${lesson.scriptureRef} • Step ${stepIdx + 1}/${lesson.steps.size}\n\n" +
                                "$displayHeading\n$displayNarration\n\nKey Takeaway: $displayTakeaway"
                            BibleShareHelper.shareText(
                                context,
                                BibleShareHelper.formatGeneral(body, heading = lesson.title)
                            )
                        },
                        modifier = Modifier.testTag("lesson_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, "Share video lesson", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { isAutoPlaying = false; onClose() }) {
                        Icon(Icons.Rounded.Close, "Close video class player")
                    }
                }
            }

            // Subtitle Language Selector (All 20 languages)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showSubtitlePicker = true },
                    modifier = Modifier.testTag("lesson_subtitle_lang_button")
                ) {
                    Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Subtitles: ${LanguageCatalog.byCode(subtitleLang).displayLabel}", maxLines = 1)
                }
                if (isTranslatingSubtitle) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            // Animated Visual Lesson Stage
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 4 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 4 })
                },
                label = "lesson_step_transition"
            ) { currentStep ->
                val palette = sceneGradient(currentStep.visualTheme)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = palette,
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                        )
                        drawCircle(
                            color = Color(0xFFFFD87A).copy(alpha = 0.14f),
                            radius = size.minDimension * 0.42f,
                            center = Offset(size.width * 0.8f, size.height * 0.22f)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = sceneIcon(currentStep.iconKey),
                            contentDescription = null,
                            tint = Color(0xFFF3CF7A),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            displayHeading,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairDisplayFamily, fontWeight = FontWeight.Bold),
                            color = Color(0xFFF9F4EA),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            currentStep.scriptureRef,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFE7C26B)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "\"${currentStep.scriptureQuote}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = Color(0xFFEAE3D2),
                            textAlign = TextAlign.Center,
                            maxLines = 3
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { ((stepIdx + 1).toFloat() / lesson.steps.size.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(MaterialTheme.shapes.small)
            )

            // Subtitle Caption Panel
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(displayNarration, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Key Takeaway: $displayTakeaway",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val parsedRef = remember(step.scriptureRef) { ScriptureReferenceParser.parseSingle(step.scriptureRef) }
                    if (parsedRef != null) {
                        AssistChip(
                            onClick = { onOpenRef(parsedRef) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Open ${parsedRef.displayLabel} in Bible Reader") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onStopNarration()
                        stepIdx = (stepIdx - 1).coerceAtLeast(0)
                    },
                    enabled = stepIdx > 0
                ) { Icon(Icons.Rounded.SkipPrevious, "Previous step") }

                Button(
                    onClick = {
                        if (isAutoPlaying) {
                            isAutoPlaying = false
                            onStopNarration()
                        } else {
                            isAutoPlaying = true
                        }
                    },
                    modifier = Modifier.testTag("lesson_play_pause_button")
                ) {
                    Icon(if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAutoPlaying) "Pause" else "Play Lesson")
                }

                IconButton(
                    onClick = { onSpeak("$displayHeading. $displayNarration", subtitleLang) }
                ) { Icon(Icons.Rounded.VolumeUp, "Narrate step") }

                IconButton(
                    onClick = {
                        onStopNarration()
                        stepIdx = (stepIdx + 1).coerceAtMost(lesson.steps.lastIndex)
                    },
                    enabled = stepIdx < lesson.steps.lastIndex
                ) { Icon(Icons.Rounded.SkipNext, "Next step") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        isCompleted = !isCompleted
                        onSaveProgress(lesson, stepIdx, isCompleted, subtitleLang)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark_lesson_completed_button")
                ) {
                    Icon(
                        if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCompleted) "Completed" else "Mark Completed")
                }
                OutlinedButton(
                    onClick = onWatchYouTube,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("YouTube")
                }
            }
        }
    }

    if (showSubtitlePicker) {
        LanguagePickerSheet(
            title = "Lesson Subtitle Language",
            selectedCode = subtitleLang,
            onSelect = { subtitleLang = it },
            onDismiss = { showSubtitlePicker = false }
        )
    }
}

@Composable
private fun StoryboardVideoPlayer(
    storyboard: ExplainerStoryboard,
    onSpeakScene: (String, String) -> Unit,
    onStopNarration: () -> Unit,
    onOpenRef: (ParsedScriptureRef) -> Unit,
    onWatchYouTube: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var sceneIdx by remember(storyboard) { mutableIntStateOf(0) }
    var isAutoPlaying by remember(storyboard) { mutableStateOf(false) }
    val scene = storyboard.scenes.getOrElse(sceneIdx) { storyboard.scenes.first() }

    LaunchedEffect(isAutoPlaying, sceneIdx) {
        if (isAutoPlaying) {
            onSpeakScene("${scene.heading}. ${scene.narration}", storyboard.languageCode)
            delay(scene.durationSec * 1000L)
            if (sceneIdx < storyboard.scenes.lastIndex) {
                sceneIdx++
            } else {
                isAutoPlaying = false
            }
        }
    }

    GoldAccentCard(modifier = Modifier.testTag("storyboard_player_card")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(storyboard.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Scene ${sceneIdx + 1} of ${storyboard.scenes.size} • ${LanguageCatalog.byCode(storyboard.languageCode).englishName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            val body = "${scene.scriptureRef}\n\n${scene.heading}\n${scene.narration}" +
                                if (scene.keyTakeaway.isNotBlank()) "\n\nTakeaway: ${scene.keyTakeaway}" else ""
                            BibleShareHelper.shareText(
                                context,
                                BibleShareHelper.formatGeneral(body, heading = storyboard.title)
                            )
                        },
                        modifier = Modifier.testTag("storyboard_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, "Share explainer", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { isAutoPlaying = false; onClose() }) {
                        Icon(Icons.Rounded.Close, "Close storyboard player")
                    }
                }
            }
            AnimatedContent(
                targetState = scene,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 4 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 4 })
                },
                label = "storyboard_scene_transition"
            ) { currentScene ->
                val palette = sceneGradient(currentScene.visualTheme)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.linearGradient(colors = palette, start = Offset.Zero, end = Offset(size.width, size.height)))
                    }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(sceneIcon(currentScene.iconKey), null, tint = Color(0xFFF3CF7A), modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            currentScene.heading,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairDisplayFamily, fontWeight = FontWeight.Bold),
                            color = Color(0xFFF9F4EA),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(currentScene.scriptureRef, style = MaterialTheme.typography.labelLarge, color = Color(0xFFE7C26B))
                        if (currentScene.scriptureQuote.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "\"${currentScene.scriptureQuote}\"",
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = Color(0xFFEAE3D2),
                                textAlign = TextAlign.Center,
                                maxLines = 3
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { ((sceneIdx + 1).toFloat() / storyboard.scenes.size.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(MaterialTheme.shapes.small)
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(scene.narration, style = MaterialTheme.typography.bodyMedium)
                    if (scene.keyTakeaway.isNotBlank()) {
                        Text("Takeaway: ${scene.keyTakeaway}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    val parsedRef = remember(scene.scriptureRef) { ScriptureReferenceParser.parseSingle(scene.scriptureRef) }
                    if (parsedRef != null) {
                        AssistChip(
                            onClick = { onOpenRef(parsedRef) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Open ${parsedRef.displayLabel}") }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onStopNarration(); sceneIdx = (sceneIdx - 1).coerceAtLeast(0) }, enabled = sceneIdx > 0) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous scene")
                }
                Button(onClick = {
                    if (isAutoPlaying) { isAutoPlaying = false; onStopNarration() } else { isAutoPlaying = true }
                }) {
                    Icon(if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAutoPlaying) "Pause" else "Play Slides")
                }
                IconButton(onClick = { onSpeakScene("${scene.heading}. ${scene.narration}", storyboard.languageCode) }) {
                    Icon(Icons.Rounded.VolumeUp, "Narrate scene")
                }
                IconButton(onClick = { onStopNarration(); sceneIdx = (sceneIdx + 1).coerceAtMost(storyboard.scenes.lastIndex) }, enabled = sceneIdx < storyboard.scenes.lastIndex) {
                    Icon(Icons.Rounded.SkipNext, "Next scene")
                }
            }
            OutlinedButton(onClick = onWatchYouTube, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Watch Related Videos on YouTube")
            }
        }
    }
}

private fun sceneGradient(theme: String): List<Color> = when (theme) {
    "dawn" -> listOf(Color(0xFF1A2238), Color(0xFF5D3A29), Color(0xFF8C6239))
    "desert" -> listOf(Color(0xFF2B2118), Color(0xFF5B3E26), Color(0xFF7A5630))
    "sea" -> listOf(Color(0xFF0E1D2F), Color(0xFF163B50), Color(0xFF1E5162))
    "cross" -> listOf(Color(0xFF181116), Color(0xFF3E1F28), Color(0xFF5D3B26))
    "olive" -> listOf(Color(0xFF141F18), Color(0xFF273F2D), Color(0xFF3D5A3D))
    "scroll" -> listOf(Color(0xFF1F1912), Color(0xFF423221), Color(0xFF634C32))
    "crown" -> listOf(Color(0xFF1A1628), Color(0xFF3B2C51), Color(0xFF6B5322))
    else -> listOf(Color(0xFF0D1424), Color(0xFF1A2847), Color(0xFF3D3422))
}

private fun sceneIcon(key: String): ImageVector = when (key) {
    "cross" -> Icons.Rounded.Star
    "heart" -> Icons.Rounded.Favorite
    "light" -> Icons.Rounded.LightMode
    "star" -> Icons.Rounded.Star
    "shield" -> Icons.Rounded.Shield
    "flame" -> Icons.Rounded.LocalFireDepartment
    "compass" -> Icons.Rounded.Explore
    else -> Icons.AutoMirrored.Rounded.MenuBook
}
