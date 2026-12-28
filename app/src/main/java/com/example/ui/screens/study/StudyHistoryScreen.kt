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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LastReaderPrefs
import com.example.data.local.StudyHistoryEntity
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge

@Composable
fun StudyHistoryScreen(
    history: List<StudyHistoryEntity>,
    lastReaderPrefs: LastReaderPrefs,
    lastReaderScrollIndex: Int,
    onOpenChapter: (String, String, Int, String?) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var filterType by remember { mutableStateOf("ALL") } // ALL, CHAPTER, VERSE, NOTE
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(history, filterType) {
        if (filterType == "ALL") history
        else history.filter { it.entryType == filterType }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudyTopHeader(
            title = "Study History",
            badgeLabel = "${history.size} ITEMS",
            backTag = "history_back_button",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                GoldAccentCard(modifier = Modifier.testTag("history_last_position_card")) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Last Reading Position", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${lastReaderPrefs.bookName} ${lastReaderPrefs.chapter} (${lastReaderPrefs.translationCode})",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (lastReaderScrollIndex > 0) "Saved around verse ${lastReaderScrollIndex + 1} • Ready offline"
                            else "Saved at start of chapter • Ready offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                onOpenChapter(
                                    lastReaderPrefs.bookId,
                                    lastReaderPrefs.bookName,
                                    lastReaderPrefs.chapter,
                                    lastReaderPrefs.translationCode
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Continue Previous Bible Study")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            listOf("ALL" to "All", "CHAPTER" to "Chapters", "VERSE" to "Verses", "NOTE" to "Notes")
                        ) { (key, label) ->
                            FilterChip(
                                selected = filterType == key,
                                onClick = { filterType = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.testTag("history_clear_button")
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    StudyEmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = if (history.isEmpty()) "No study history yet" else "No entries in this filter",
                        body = "As you read chapters, highlight or bookmark verses, and write notes, your activity will appear here offline."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val icon = when (item.entryType) {
                        "CHAPTER" -> Icons.AutoMirrored.Rounded.MenuBook
                        "NOTE" -> Icons.Rounded.EditNote
                        else -> Icons.Rounded.Star
                    }
                    GoldAccentCard(
                        onClick = {
                            onOpenChapter(
                                item.bookId,
                                item.bookName,
                                item.chapter,
                                item.translationCode.ifBlank { null }
                            )
                        },
                        modifier = Modifier.testTag("history_item_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (item.verse > 0) "${item.bookName} ${item.chapter}:${item.verse}"
                                        else "${item.bookName} ${item.chapter}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    PlatformModeBadge(isOfflineCapability = true, label = item.actionLabel.uppercase())
                                }
                                if (item.previewText.isNotBlank()) {
                                    Text(
                                        text = item.previewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2
                                    )
                                }
                                Text(
                                    text = formatStudyTimestamp(item.visitedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteItem(item.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    "Remove history item",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Study History?") },
            text = { Text("This clears only your recent activity list. Your favourites, highlights, notes, and bookmarks stay safely saved.") },
            confirmButton = {
                Button(onClick = {
                    showClearConfirm = false
                    onClearHistory()
                }) { Text("Clear History") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
