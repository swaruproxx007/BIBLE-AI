package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.BibleShareHelper
import com.example.data.MediaHistoryDoc
import com.example.data.local.ContentCatalogData
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge

@Composable
fun WorshipScreen(
    mediaHistory: List<MediaHistoryDoc>,
    onToggleFavorite: (String, String, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Worship & Hymns", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(isOfflineCapability = false, label = "CLASSIC HYMNS")
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Timeless classic hymns for daily worship, reflection, and prayer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(ContentCatalogData.worshipHymns, key = { it.id }) { hymn ->
                val isFav = mediaHistory.any { it.mediaId == hymn.id && it.favorite }
                GoldAccentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hymn.title, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${hymn.authorOrEra} • ${hymn.collection}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    val body = "${hymn.authorOrEra} • ${hymn.collection}\n\n\"${hymn.publicDomainExcerpt}\""
                                    BibleShareHelper.shareText(
                                        context,
                                        BibleShareHelper.formatGeneral(body, heading = hymn.title)
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Share, "Share hymn", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onToggleFavorite(hymn.id, hymn.title, isFav) }) {
                                Icon(
                                    if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    "Favorite hymn",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            hymn.publicDomainExcerpt,
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SermonsScreen(
    mediaHistory: List<MediaHistoryDoc>,
    onToggleSave: (String, String, Boolean) -> Unit,
    onAskAiAboutSermon: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Sermons & Teachings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(isOfflineCapability = false, label = "ONLINE")
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ContentCatalogData.sermons, key = { it.id }) { sermon ->
                val isSaved = mediaHistory.any { it.mediaId == sermon.id && it.favorite }
                GoldAccentCard(
                    onClick = { onAskAiAboutSermon("Expand this sermon outline on ${sermon.scriptureRef}: ${sermon.title}. ${sermon.summary}") }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sermon.title, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${sermon.scriptureRef} • ${sermon.category}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    val body = "${sermon.scriptureRef} • ${sermon.category}\n\n${sermon.summary}"
                                    BibleShareHelper.shareText(
                                        context,
                                        BibleShareHelper.formatGeneral(body, heading = sermon.title)
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Share, "Share sermon", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onToggleSave(sermon.id, sermon.title, isSaved) }) {
                                Icon(
                                    if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    "Save sermon",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(sermon.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tap to expand with AI Bible Teacher", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}
