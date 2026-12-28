package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BibleBookEntity
import com.example.data.local.ChapterBookmarkEntity
import com.example.data.local.FavoriteVerseEntity
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.VerseNoteEntity
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge
import com.example.ui.theme.HighlightAmber
import com.example.ui.theme.HighlightEmerald
import com.example.ui.theme.HighlightGold
import com.example.ui.theme.HighlightRose
import com.example.ui.theme.HighlightSapphire
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun StudyToolsScreen(
    books: List<BibleBookEntity>,
    favoriteVerses: List<FavoriteVerseEntity>,
    chapterBookmarks: List<ChapterBookmarkEntity>,
    highlights: List<VerseHighlightEntity>,
    notes: List<VerseNoteEntity>,
    onOpenChapter: (String, String, Int, String?) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onRemoveChapterBookmark: (String) -> Unit,
    onRemoveHighlight: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Favourites (${favoriteVerses.size})",
        "Bookmarks (${chapterBookmarks.size})",
        "Highlights (${highlights.size})",
        "Notes (${notes.size})"
    )
    val bookNameMap = remember(books) { books.associate { it.bookId to it.name } }
    val highlightColorMap = remember {
        mapOf(
            "gold" to HighlightGold,
            "emerald" to HighlightEmerald,
            "sapphire" to HighlightSapphire,
            "amber" to HighlightAmber,
            "rose" to HighlightRose
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("study_tools_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Text("My Study Tools", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(isOfflineCapability = true, label = "OFFLINE SAVED")
            Spacer(Modifier.width(8.dp))
        }

        TabRow(selectedTabIndex = tabIndex, modifier = Modifier.testTag("study_tools_tabs")) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    text = {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tabIndex) {
                0 -> {
                    if (favoriteVerses.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.Favorite,
                                title = "No favourite verses yet",
                                body = "Tap any verse in Bible Reader or the Home Verse of the Day card to save it offline here."
                            )
                        }
                    } else {
                        items(favoriteVerses, key = { it.id }) { fav ->
                            GoldAccentCard(
                                onClick = { onOpenChapter(fav.bookId, fav.bookName, fav.chapter, fav.translationCode) },
                                modifier = Modifier.testTag("favorite_verse_card_${fav.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Rounded.Favorite, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "${fav.bookName} ${fav.chapter}:${fav.verse} (${fav.translationCode})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            fav.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PlayfairDisplayFamily)
                                        )
                                    }
                                    IconButton(onClick = { onRemoveFavorite(fav.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Remove favourite", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (chapterBookmarks.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.Bookmark,
                                title = "No bookmarked chapters yet",
                                body = "Tap the Bookmark icon inside the Bible Reader top bar to pin chapters for instant offline access."
                            )
                        }
                    } else {
                        items(chapterBookmarks, key = { it.id }) { bm ->
                            GoldAccentCard(
                                onClick = { onOpenChapter(bm.bookId, bm.bookName, bm.chapter, bm.translationCode) },
                                modifier = Modifier.testTag("chapter_bookmark_card_${bm.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${bm.bookName} ${bm.chapter}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Translation: ${bm.translationCode} • Tap to read offline",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRemoveChapterBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Remove bookmark", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (highlights.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.Highlight,
                                title = "No verse highlights yet",
                                body = "Tap any verse in Bible Reader and pick gold, emerald, sapphire, amber, or rose to highlight it offline."
                            )
                        }
                    } else {
                        items(highlights, key = { it.id }) { hl ->
                            val bName = bookNameMap[hl.bookId] ?: hl.bookId
                            val swatch = highlightColorMap[hl.colorHex] ?: MaterialTheme.colorScheme.primary
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChapter(hl.bookId, bName, hl.chapter, null) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("$bName ${hl.chapter}:${hl.verse}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Highlight: ${hl.colorHex.replaceFirstChar { it.uppercase() }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRemoveHighlight(hl.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Clear highlight", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (notes.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.EditNote,
                                title = "No personal study notes yet",
                                body = "Tap any verse in Bible Reader to write personal study notes stored offline on your device and synced when online."
                            )
                        }
                    } else {
                        items(notes, key = { it.id }) { note ->
                            GoldAccentCard(
                                onClick = { onOpenChapter(note.bookId, note.bookName, note.chapter, null) },
                                modifier = Modifier.testTag("study_note_card_${note.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "${note.bookName} ${note.chapter}:${note.verse}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(note.content, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete note", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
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
private fun EmptyStudyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    GoldAccentCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), modifier = Modifier.size(36.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
