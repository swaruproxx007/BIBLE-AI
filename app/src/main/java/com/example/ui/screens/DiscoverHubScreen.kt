package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BibleShareHelper
import com.example.ui.DiscoverSection
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge

private data class HubRowItem(
    val section: DiscoverSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isOffline: Boolean
)

@Composable
fun DiscoverHubScreen(
    isAdmin: Boolean,
    onOpenSection: (DiscoverSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rows = buildList {
        add(HubRowItem(DiscoverSection.STUDY_TOOLS, "My Bible Study", "Favourites, highlights, notes, bookmarks & history (offline)", Icons.Rounded.Bookmarks, true))
        add(HubRowItem(DiscoverSection.COMPARISON, "Translation Comparison", "Side-by-side KJV, WEB & ASV alignment", Icons.Rounded.CompareArrows, true))
        add(HubRowItem(DiscoverSection.AUDIO, "Audio Bible Narration", "Background playback, lock-screen controls & 20 langs", Icons.Rounded.Headphones, true))
        add(HubRowItem(DiscoverSection.VIDEO, "Video Classes & Explainers", "Category-wise step-by-step lessons & 20-lang CC", Icons.Rounded.OndemandVideo, false))
        add(HubRowItem(DiscoverSection.QUIZZES, "Bible Study & Quizzes", "Explanations, wrong-answer review & retry", Icons.Rounded.Quiz, false))
        add(HubRowItem(DiscoverSection.DEVOTIONALS, "Daily Message & Plans", "Calendar verses & auto-created plans", Icons.Rounded.WbSunny, false))
        add(HubRowItem(DiscoverSection.COMMUNITY, "Community Messages", "Fellowship posts, prayers & WhatsApp group", Icons.Rounded.Forum, false))
        add(HubRowItem(DiscoverSection.WORSHIP, "Worship & Hymns", "Classic hymn library for devotion", Icons.Rounded.LibraryMusic, false))
        add(HubRowItem(DiscoverSection.SERMONS, "Sermons & Teachings", "Study outlines & expository series", Icons.Rounded.RecordVoiceOver, false))
        add(HubRowItem(DiscoverSection.PROFILE, "Profile, Settings & Credits", "Language, notifications, licenses & version", Icons.Rounded.Person, false))
        if (isAdmin) {
            add(HubRowItem(DiscoverSection.ADMIN, "Admin Dashboard", "Moderation & platform settings", Icons.Rounded.AdminPanelSettings, false))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_bible_ai_logo),
                    contentDescription = "BIBLE AI Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
                        .testTag("discover_app_logo")
                )
                Column {
                    Text("Explore BIBLE AI", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Offline Scripture & Audio • Unlimited AI, Videos & Community",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(rows, key = { it.section.name }) { item ->
            GoldAccentCard(onClick = { onOpenSection(item.section) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PlatformModeBadge(isOfflineCapability = item.isOffline)
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            GoldAccentCard(
                onClick = { onOpenSection(DiscoverSection.VIDEO) },
                modifier = Modifier.testTag("video_classes_discover_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.OndemandVideo, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Video Classes Now Live", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Resume lessons, mark completed, and switch subtitles across all 20 languages — no camera or microphone permissions needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PlatformModeBadge(isOfflineCapability = true, label = "v${stringResource(R.string.app_version)}")
                }
            }
        }

        item {
            GoldAccentCard(
                onClick = { BibleShareHelper.shareText(context, BibleShareHelper.formatAppShare()) },
                modifier = Modifier.testTag("discover_share_app_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Share, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Share BIBLE AI App", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Invite friends and church family to read, listen, and learn Scripture in 20 languages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            GoldAccentCard(modifier = Modifier.testTag("coming_soon_v0015_discover_card")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("COMING SOON — BIBLE AI v${stringResource(R.string.next_version)}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Coming on ${stringResource(R.string.next_version_date)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "✨ AI Bible Teacher 2.0\n📖 Advanced Bible Explanations\n🌍 Enhanced Multilingual Learning\n🎓 Improved Bible Study & Quizzes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PlatformModeBadge(isOfflineCapability = false, label = "v${stringResource(R.string.next_version)}")
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Version ${stringResource(R.string.app_version)} • ${stringResource(R.string.app_creator)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
