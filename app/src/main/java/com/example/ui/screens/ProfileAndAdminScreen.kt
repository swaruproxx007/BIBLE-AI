package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettingDoc
import com.example.data.BibleShareHelper
import com.example.data.BookmarkDoc
import com.example.data.CommunityReportDoc
import com.example.data.LanguageCatalog
import com.example.data.NoteDoc
import com.example.data.NotificationPrefs
import com.example.data.UiLoadState
import com.example.data.UserProfile
import com.example.data.local.TranslationEntity
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.PlatformModeBadge

@Composable
fun ProfileSettingsScreen(
    userProfile: UserProfile?,
    userEmail: String?,
    translations: List<TranslationEntity>,
    bookmarks: List<BookmarkDoc>,
    notes: List<NoteDoc>,
    darkReaderMode: Boolean,
    selectedLanguage: String,
    isAdmin: Boolean,
    notificationsGranted: Boolean = true,
    notificationPrefs: NotificationPrefs = NotificationPrefs(),
    onSaveNotificationPrefs: (NotificationPrefs) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GoldAccentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(userProfile?.displayName ?: "Believer", style = MaterialTheme.typography.headlineMedium)
                        Text(userEmail ?: "Signed in with Google", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Chapters read: ${userProfile?.totalChaptersRead ?: 0} • Bookmarks: ${bookmarks.size} • Notes: ${notes.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                GoldAccentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Preferences", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { showLanguagePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_language_picker_button")
                        ) {
                            Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Language: ${LanguageCatalog.byCode(selectedLanguage).displayLabel}")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Dark Sanctuary Theme", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = darkReaderMode, onCheckedChange = { onToggleTheme() })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Daily Devotional Reminders", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = userProfile?.remindersEnabled ?: true,
                                onCheckedChange = onToggleReminders
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (notificationsGranted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (notificationsGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text("App Notifications", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        if (notificationsGranted) "Allowed for daily verses & updates" else "Tap Allow to enable reminders",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (notificationsGranted) {
                                PlatformModeBadge(isOfflineCapability = true, label = "ON")
                            } else {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    modifier = Modifier.testTag("profile_allow_notifications_button")
                                ) {
                                    Text("Allow")
                                }
                            }
                        }
                    }
                }
            }

            item {
                GoldAccentCard(modifier = Modifier.testTag("profile_notification_prefs_card")) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Control which alerts you receive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Daily Bible Verse", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = notificationPrefs.dailyVerseEnabled,
                                onCheckedChange = { onSaveNotificationPrefs(notificationPrefs.copy(dailyVerseEnabled = it)) }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Reading Plan Reminders", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = notificationPrefs.readingPlanEnabled,
                                onCheckedChange = { onSaveNotificationPrefs(notificationPrefs.copy(readingPlanEnabled = it)) }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("New Video Classes", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = notificationPrefs.videoClassesEnabled,
                                onCheckedChange = { onSaveNotificationPrefs(notificationPrefs.copy(videoClassesEnabled = it)) }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Community Updates", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = notificationPrefs.communityUpdatesEnabled,
                                onCheckedChange = { onSaveNotificationPrefs(notificationPrefs.copy(communityUpdatesEnabled = it)) }
                            )
                        }
                    }
                }
            }

            if (isAdmin) {
                item {
                    Button(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.AdminPanelSettings, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Admin Dashboard")
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { BibleShareHelper.shareText(context, BibleShareHelper.formatAppShare()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_share_app_button")
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share BIBLE AI App")
                }
            }

            item {
                GoldAccentCard(modifier = Modifier.testTag("profile_coming_soon_v0015_card")) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text("BIBLE AI — VERSION ${stringResource(R.string.next_version)}", style = MaterialTheme.typography.titleMedium)
                            }
                            PlatformModeBadge(isOfflineCapability = false, label = "COMING SOON")
                        }
                        Text(
                            "Coming on ${stringResource(R.string.next_version_date)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "✨ AI Bible Teacher 2.0\n📖 Advanced Bible Explanations\n🌍 Enhanced Multilingual Learning\n🎓 Improved Bible Study & Quizzes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${stringResource(R.string.tagline)}\n${stringResource(R.string.app_creator)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                GoldAccentCard(modifier = Modifier.testTag("profile_about_credits_card")) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_bible_ai_logo),
                            contentDescription = "BIBLE AI Armor Of The Lord Ministries Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .testTag("profile_about_logo")
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Version ${stringResource(R.string.app_version)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("profile_version_label")
                        )
                        Text(
                            text = stringResource(R.string.app_creator),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("profile_creator_label")
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Scripture & Content Credits",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• King James Version (KJV), World English Bible (WEB), and American Standard Version (ASV) are sourced from Public Domain collections.\n" +
                                "• 19 additional Indian & global languages provide AI-assisted study readings derived from public-domain English Scripture for accessibility.\n" +
                                "• Classic hymn selections belong to the public domain.\n" +
                                "• Video playback uses zero camera or microphone permissions.\n" +
                                "• Private prayer notes remain strictly private and are never emailed without explicit consent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Logout, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Cloud Profile Data")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Profile Data?") },
            text = { Text("This deletes your cloud profile record from Firestore. Offline Scripture remains available.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccountData()
                }) { Text("Confirm Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            title = "Preferred App Language",
            selectedCode = selectedLanguage,
            onSelect = onSelectLanguage,
            onDismiss = { showLanguagePicker = false }
        )
    }
}

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    reportsState: UiLoadState<List<CommunityReportDoc>>,
    appSettings: AppSettingDoc,
    onResolveReport: (String, String) -> Unit,
    onModeratePost: (String, Boolean) -> Unit,
    onSaveSettings: (Int, String, Boolean, String) -> Unit,
    onRegisterLicense: (String, String, String, String, String, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Column(modifier = modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Admin access required", style = MaterialTheme.typography.headlineMedium)
            Text("Only authorized verified administrators can open moderation and platform settings.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Return") }
        }
        return
    }

    var selectedProvider by remember(appSettings.defaultAiProvider) { mutableStateOf(appSettings.defaultAiProvider) }
    var communityEnabled by remember(appSettings.communityEnabled) { mutableStateOf(appSettings.communityEnabled) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Admin Dashboard", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(isOfflineCapability = false, label = "VERIFIED ADMIN")
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GoldAccentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("AI & Platform Settings", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "AI Bible Teacher and Quizzes are set to Unlimited in v${stringResource(R.string.app_version)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedProvider == "gemini_firebase_ai",
                                onClick = { selectedProvider = "gemini_firebase_ai" },
                                label = { Text("Gemini (Firebase AI)") }
                            )
                            FilterChip(
                                selected = selectedProvider == "openai_adapter",
                                onClick = { selectedProvider = "openai_adapter" },
                                label = { Text("OpenAI Adapter") }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Community Enabled")
                            Switch(checked = communityEnabled, onCheckedChange = { communityEnabled = it })
                        }
                        Button(onClick = {
                            onSaveSettings(200, selectedProvider, communityEnabled, "")
                        }) { Text("Save Settings") }
                    }
                }
            }

            item {
                GoldAccentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Upcoming v${stringResource(R.string.next_version)} Admin Tools", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Donations & ministry support overview plus direct in-app Bible video class uploads will be added in Next Update (v${stringResource(R.string.next_version)}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text("Community Moderation Reports", style = MaterialTheme.typography.titleMedium)
            }

            when (reportsState) {
                is UiLoadState.Loading -> item { Text("Loading reports...") }
                is UiLoadState.Error -> item { Text(reportsState.message, color = MaterialTheme.colorScheme.error) }
                is UiLoadState.Success -> {
                    if (reportsState.data.isEmpty()) {
                        item { Text("No pending moderation reports.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(reportsState.data, key = { it.id }) { report ->
                            GoldAccentCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Post: ${report.targetPostId} • ${report.status.uppercase()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(report.reason, style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onModeratePost(report.targetPostId, true); onResolveReport(report.id, "reviewed") }) { Text("Hide Post") }
                                        TextButton(onClick = { onResolveReport(report.id, "dismissed") }) { Text("Dismiss") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
