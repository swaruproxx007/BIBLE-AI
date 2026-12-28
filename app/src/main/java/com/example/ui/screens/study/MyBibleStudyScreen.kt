package com.example.ui.screens.study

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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LastReaderPrefs
import com.example.data.StudyPrefs
import com.example.data.local.StudyHistoryEntity
import com.example.ui.DiscoverSection
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge

@Composable
fun MyBibleStudyScreen(
    favoriteCount: Int,
    highlightCount: Int,
    noteCount: Int,
    bookmarkCount: Int,
    historyCount: Int,
    lastReaderPrefs: LastReaderPrefs,
    latestHistory: StudyHistoryEntity?,
    studyPrefs: StudyPrefs,
    isSignedIn: Boolean,
    isOnline: Boolean,
    onOpenSection: (DiscoverSection) -> Unit,
    onContinueReading: (String, String, Int, String) -> Unit,
    onUpdateAutoSync: (Boolean) -> Unit,
    onUpdateDefaultFolder: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Column(modifier = modifier.fillMaxSize()) {
        StudyTopHeader(
            title = "My Bible Study",
            badgeLabel = "OFFLINE READY",
            backTag = "my_bible_study_back_button",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GoldAccentCard(modifier = Modifier.testTag("study_continue_card")) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text("Continue Bible Study", style = MaterialTheme.typography.titleMedium)
                            }
                            PlatformModeBadge(isOfflineCapability = true, label = "SAVED")
                        }

                        val resumeBook = latestHistory?.bookName ?: lastReaderPrefs.bookName
                        val resumeBookId = latestHistory?.bookId ?: lastReaderPrefs.bookId
                        val resumeChapter = latestHistory?.chapter ?: lastReaderPrefs.chapter
                        val resumeTr = latestHistory?.translationCode?.ifBlank { lastReaderPrefs.translationCode }
                            ?: lastReaderPrefs.translationCode

                        Text(
                            text = if (latestHistory != null && latestHistory.verse > 0) {
                                "$resumeBook $resumeChapter:${latestHistory.verse} ($resumeTr)"
                            } else {
                                "$resumeBook $resumeChapter ($resumeTr)"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = latestHistory?.previewText?.take(120)?.ifBlank { "Pick up right where you left off offline." }
                                ?: "Resume your last reading position anytime, even offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        Button(
                            onClick = { onContinueReading(resumeBookId, resumeBook, resumeChapter, resumeTr) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("study_continue_button")
                        ) {
                            Text("Continue Reading")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudyStatTile(
                        count = favoriteCount,
                        label = "Favourites",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSection(DiscoverSection.FAVORITE_VERSES) }
                    )
                    StudyStatTile(
                        count = highlightCount,
                        label = "Highlights",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSection(DiscoverSection.BIBLE_HIGHLIGHTS) }
                    )
                    StudyStatTile(
                        count = noteCount,
                        label = "Notes",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSection(DiscoverSection.MY_NOTES) }
                    )
                }
            }

            item {
                Text(
                    "Study Library",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                StudyNavRow(
                    icon = Icons.Rounded.Favorite,
                    title = "Favourite Verses",
                    subtitle = "$favoriteCount saved • Open chapter or remove anytime",
                    tag = "nav_favorite_verses",
                    onClick = { onOpenSection(DiscoverSection.FAVORITE_VERSES) }
                )
            }
            item {
                StudyNavRow(
                    icon = Icons.Rounded.Highlight,
                    title = "Bible Highlights",
                    subtitle = "$highlightCount highlighted across 5 colours offline",
                    tag = "nav_bible_highlights",
                    onClick = { onOpenSection(DiscoverSection.BIBLE_HIGHLIGHTS) }
                )
            }
            item {
                StudyNavRow(
                    icon = Icons.Rounded.EditNote,
                    title = "My Notes",
                    subtitle = "$noteCount personal verse & chapter notes with search",
                    tag = "nav_my_notes",
                    onClick = { onOpenSection(DiscoverSection.MY_NOTES) }
                )
            }
            item {
                StudyNavRow(
                    icon = Icons.Rounded.Bookmark,
                    title = "Bookmarks",
                    subtitle = "$bookmarkCount saved chapters & verses in folders",
                    tag = "nav_bookmarks",
                    onClick = { onOpenSection(DiscoverSection.BOOKMARKS) }
                )
            }
            item {
                StudyNavRow(
                    icon = Icons.Rounded.History,
                    title = "Study History",
                    subtitle = "$historyCount recent chapters, studied verses & notes",
                    tag = "nav_study_history",
                    onClick = { onOpenSection(DiscoverSection.STUDY_HISTORY) }
                )
            }

            item {
                GoldAccentCard(modifier = Modifier.testTag("study_preferences_card")) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Study Preferences", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (studyPrefs.autoSyncStudyOnline && isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (studyPrefs.autoSyncStudyOnline && isSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text("Optional Cloud Sync", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        when {
                                            !isSignedIn -> "Sign in to sync study items (offline always works)"
                                            studyPrefs.autoSyncStudyOnline && isOnline -> "Syncing study items with your account"
                                            studyPrefs.autoSyncStudyOnline -> "Waiting for internet • saved locally"
                                            else -> "Offline-only mode active on this device"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = studyPrefs.autoSyncStudyOnline,
                                onCheckedChange = onUpdateAutoSync,
                                modifier = Modifier.testTag("study_cloud_sync_switch")
                            )
                        }

                        Text(
                            "Default Bookmark Folder",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(STUDY_BOOKMARK_FOLDERS) { folder ->
                                FilterChip(
                                    selected = studyPrefs.defaultBookmarkFolder == folder,
                                    onClick = { onUpdateDefaultFolder(folder) },
                                    label = { Text(folder) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StudyStatTile(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GoldAccentCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudyNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    GoldAccentCard(onClick = onClick, modifier = Modifier.testTag(tag)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
