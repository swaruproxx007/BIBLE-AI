package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.R
import com.example.data.BibleShareHelper
import com.example.data.CustomPlanDoc
import com.example.data.LanguageCatalog
import com.example.data.PlanProgressDoc
import com.example.data.SavedDevotionalDoc
import com.example.data.UiLoadState
import com.example.data.local.ContentCatalogData
import com.example.data.local.DailyCalendarCatalog
import com.example.data.local.DailyCalendarEntry
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.PlatformModeBadge
import com.example.ui.components.SanctuaryBannerImage
import java.util.Calendar

private val autoPlanThemes = listOf("Peace in Psalms", "Life of Jesus", "Proverbs Wisdom", "Prayer & Faith", "New Testament Hope")
private val planDurations = listOf(7, 14, 21, 30, 90, 365)

@Composable
fun DevotionalScreen(
    isOnline: Boolean,
    selectedLanguage: String,
    savedDevotionals: List<SavedDevotionalDoc>,
    planProgress: List<PlanProgressDoc>,
    customPlans: List<CustomPlanDoc>,
    dailyReflectionState: UiLoadState<String>,
    isGeneratingPlan: Boolean,
    onGenerateDailyReflection: (DailyCalendarEntry, String) -> Unit,
    onAutoCreatePlan: (String, Int, String) -> Unit,
    onAdvanceCustomPlan: (CustomPlanDoc) -> Unit,
    onDeleteCustomPlan: (String) -> Unit,
    onToggleSave: (String, String, String, Boolean) -> Unit,
    onAdvancePlan: (String, Int, Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    val today = remember { Calendar.getInstance() }
    var year by remember { mutableIntStateOf(today.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(today.get(Calendar.MONTH)) }
    var day by remember { mutableIntStateOf(today.get(Calendar.DAY_OF_MONTH)) }

    var planTheme by remember { mutableStateOf("Peace in Psalms") }
    var planDays by remember { mutableIntStateOf(7) }
    var planLang by remember(selectedLanguage) { mutableStateOf(selectedLanguage) }
    var showLangPicker by remember { mutableStateOf(false) }

    val shiftDay: (Int) -> Unit = { delta ->
        val c = Calendar.getInstance().apply { set(year, month, day, 12, 0, 0) }
        c.add(Calendar.DAY_OF_YEAR, delta)
        year = c.get(Calendar.YEAR)
        month = c.get(Calendar.MONTH)
        day = c.get(Calendar.DAY_OF_MONTH)
    }

    val entry = remember(year, month, day) { DailyCalendarCatalog.entryForDate(year, month, day) }
    val calDevId = "cal_${year}_${month + 1}_$day"
    val isCalSaved = savedDevotionals.any { it.devotionalId == calDevId }
    val activeLang = LanguageCatalog.byCode(planLang)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Daily Message & Plans", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(isOfflineCapability = false, label = "CALENDAR")
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SanctuaryBannerImage(
                    drawableRes = R.drawable.img_devotional_dawn_1798183369190,
                    contentDescription = "Daily devotional sunrise",
                    aspectRatio = 21f / 9f,
                    modifier = Modifier.clip(MaterialTheme.shapes.large)
                )
            }

            // Day-by-Day Calendar Message Card
            item {
                GoldAccentCard(modifier = Modifier.testTag("calendar_daily_card")) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { shiftDay(-1) }) { Icon(Icons.Rounded.ChevronLeft, "Previous day") }
                            OutlinedButton(
                                onClick = {
                                    DatePickerDialog(context, { _, y, m, d ->
                                        year = y; month = m; day = d
                                    }, year, month, day).show()
                                },
                                modifier = Modifier.testTag("calendar_date_picker_button")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(entry.dateLabel)
                            }
                            IconButton(onClick = { shiftDay(1) }) { Icon(Icons.Rounded.ChevronRight, "Next day") }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${entry.theme} • ${entry.verseRef}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(
                                    onClick = {
                                        val body = "\"${entry.verseText}\" — ${entry.verseRef}\n\n${entry.reflection}\n\nPrayer: ${entry.prayer}"
                                        BibleShareHelper.shareText(
                                            context,
                                            BibleShareHelper.formatGeneral(body, heading = "Daily Bible Message • ${entry.dateLabel}")
                                        )
                                    },
                                    modifier = Modifier.testTag("devotional_share_daily_button")
                                ) {
                                    Icon(Icons.Rounded.Share, "Share daily message", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onToggleSave(calDevId, entry.theme, entry.verseRef, isCalSaved) }) {
                                    Icon(
                                        if (isCalSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        "Save daily verse",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Text("\"${entry.verseText}\"", style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic))
                        Text(entry.reflection, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            entry.prayer,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(
                            onClick = { onGenerateDailyReflection(entry, planLang) },
                            enabled = isOnline && dailyReflectionState !is UiLoadState.Loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (dailyReflectionState is UiLoadState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Preparing Reflection...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Deepen in ${activeLang.englishName}")
                            }
                        }
                        if (dailyReflectionState is UiLoadState.Success && dailyReflectionState.data.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        dailyReflectionState.data,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        IconButton(
                                            onClick = {
                                                BibleShareHelper.shareText(
                                                    context,
                                                    BibleShareHelper.formatAiTeaching(dailyReflectionState.data)
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Share, "Share reflection", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        } else if (dailyReflectionState is UiLoadState.Error) {
                            Text(dailyReflectionState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Auto-Create Reading Plan Card
            item {
                GoldAccentCard(modifier = Modifier.testTag("auto_create_plan_card")) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Auto-Create Reading Plan", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            "Choose a theme, duration, and language — BIBLE AI automatically builds your complete day-by-day reading schedule (no manual entry needed).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(autoPlanThemes) { t ->
                                FilterChip(selected = planTheme == t, onClick = { planTheme = t }, label = { Text(t) })
                            }
                        }
                        OutlinedTextField(
                            value = planTheme,
                            onValueChange = { planTheme = it },
                            label = { Text("Custom focus or theme") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Duration (days)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(planDurations) { d ->
                                FilterChip(selected = planDays == d, onClick = { planDays = d }, label = { Text("$d days") })
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                onClick = { onAutoCreatePlan(planTheme, planDays, planLang) },
                                enabled = !isGeneratingPlan,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("auto_generate_plan_button")
                            ) {
                                if (isGeneratingPlan) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Building...")
                                } else {
                                    Text("Auto-Create Plan")
                                }
                            }
                        }
                    }
                }
            }

            // User's Auto-Created Plans (Synced in Firestore)
            if (customPlans.isNotEmpty()) {
                item { Text("My Auto-Generated Plans", style = MaterialTheme.typography.headlineMedium) }
                items(customPlans, key = { it.id }) { plan ->
                    val ratio = (plan.completedDays.toFloat() / plan.totalDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    val nextDayItem = plan.dailyItems.getOrNull(plan.completedDays.coerceAtMost(plan.dailyItems.lastIndex.coerceAtLeast(0)))
                    GoldAccentCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(plan.title, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "${plan.theme} • ${LanguageCatalog.byCode(plan.languageCode).englishName} • ${plan.completedDays}/${plan.totalDays} days",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomPlan(plan.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete plan", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small)
                            )
                            if (!nextDayItem.isNullOrBlank()) {
                                Text(
                                    "Up next: $nextDayItem",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = { onAdvanceCustomPlan(plan) },
                                enabled = plan.completedDays < plan.totalDays
                            ) {
                                Text(if (plan.completedDays >= plan.totalDays) "Completed!" else "Complete Next Day")
                            }
                        }
                    }
                }
            }

            item { Text("Classic Reading Plans", style = MaterialTheme.typography.headlineMedium) }

            items(ContentCatalogData.readingPlans, key = { it.id }) { plan ->
                val progress = planProgress.firstOrNull { it.planId == plan.id }
                val completed = progress?.completedDays ?: 0
                val ratio = (completed.toFloat() / plan.totalDays.toFloat()).coerceIn(0f, 1f)
                GoldAccentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.title, style = MaterialTheme.typography.titleLarge)
                                Text(plan.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    val body = "${plan.subtitle}\nProgress: Day $completed of ${plan.totalDays}"
                                    BibleShareHelper.shareText(
                                        context,
                                        BibleShareHelper.formatGeneral(body, heading = "Reading Plan: ${plan.title}")
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Share, "Share reading plan", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Day $completed of ${plan.totalDays}", style = MaterialTheme.typography.labelMedium)
                            Button(
                                onClick = { onAdvancePlan(plan.id, (completed + 1).coerceAtMost(plan.totalDays), plan.totalDays) },
                                enabled = completed < plan.totalDays
                            ) { Text(if (completed >= plan.totalDays) "Completed" else "Complete Next Day") }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showLangPicker) {
        LanguagePickerSheet(
            title = "Plan & Reflection Language",
            selectedCode = planLang,
            onSelect = { planLang = it },
            onDismiss = { showLangPicker = false }
        )
    }
}
