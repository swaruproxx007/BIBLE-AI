package com.example.ui.screens.study

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BibleShareHelper
import com.example.data.local.BibleBookEntity
import com.example.data.local.FavoriteVerseEntity
import com.example.data.local.VerseHighlightEntity
import com.example.ui.components.GoldAccentCard
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun FavoriteVersesScreen(
    favoriteVerses: List<FavoriteVerseEntity>,
    onOpenChapter: (String, String, Int, String?) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(favoriteVerses, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) favoriteVerses
        else favoriteVerses.filter {
            it.text.contains(q, ignoreCase = true) ||
                it.bookName.contains(q, ignoreCase = true) ||
                "${it.bookName} ${it.chapter}:${it.verse}".contains(q, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudyTopHeader(
            title = "Favourite Verses",
            badgeLabel = "${favoriteVerses.size} SAVED",
            backTag = "favorites_back_button",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (favoriteVerses.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search saved verses or books...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("favorites_search_input")
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    StudyEmptyStateCard(
                        icon = Icons.Rounded.Favorite,
                        title = if (favoriteVerses.isEmpty()) "No favourite verses yet" else "No matching favourites",
                        body = if (favoriteVerses.isEmpty()) {
                            "Tap any verse in Bible Reader and choose Favourite to save it offline here."
                        } else {
                            "Try a different book name or keyword."
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { fav ->
                    GoldAccentCard(
                        onClick = { onOpenChapter(fav.bookId, fav.bookName, fav.chapter, fav.translationCode) },
                        modifier = Modifier.testTag("favorite_verse_card_${fav.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Favorite,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "${fav.bookName} ${fav.chapter}:${fav.verse} (${fav.translationCode})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    formatStudyTimestamp(fav.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                fav.text,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = PlayfairDisplayFamily)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = {
                                        val formatted = BibleShareHelper.formatBibleVerse(
                                            verseText = fav.text,
                                            reference = "${fav.bookName} ${fav.chapter}:${fav.verse}",
                                            translationName = fav.translationCode
                                        )
                                        BibleShareHelper.copyText(context, "Bible Verse", formatted)
                                        onNotify("Verse copied")
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, "Copy verse", modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val formatted = BibleShareHelper.formatBibleVerse(
                                            verseText = fav.text,
                                            reference = "${fav.bookName} ${fav.chapter}:${fav.verse}",
                                            translationName = fav.translationCode
                                        )
                                        if (!BibleShareHelper.shareText(context, formatted)) {
                                            onNotify("No app available to share right now.")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, "Share verse", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onRemoveFavorite(fav.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        "Remove favourite",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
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
fun BibleHighlightsScreen(
    books: List<BibleBookEntity>,
    highlights: List<VerseHighlightEntity>,
    onOpenChapter: (String, String, Int, String?) -> Unit,
    onChangeHighlightColor: (VerseHighlightEntity, String) -> Unit,
    onRemoveHighlight: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var colorFilter by remember { mutableStateOf("all") }
    val bookNameMap = remember(books) { books.associate { it.bookId to it.name } }
    val filtered = remember(highlights, colorFilter) {
        if (colorFilter == "all") highlights
        else highlights.filter { it.colorHex.equals(colorFilter, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudyTopHeader(
            title = "Bible Highlights",
            badgeLabel = "${highlights.size} SAVED",
            backTag = "highlights_back_button",
            onBack = onBack
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = colorFilter == "all",
                    onClick = { colorFilter = "all" },
                    label = { Text("All (${highlights.size})") }
                )
            }
            items(STUDY_HIGHLIGHT_SWATCHES) { (key, col) ->
                val count = highlights.count { it.colorHex.equals(key, ignoreCase = true) }
                FilterChip(
                    selected = colorFilter == key,
                    onClick = { colorFilter = key },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(col)
                        )
                    },
                    label = { Text("${key.replaceFirstChar { it.uppercase() }} ($count)") }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    StudyEmptyStateCard(
                        icon = Icons.Rounded.Highlight,
                        title = if (highlights.isEmpty()) "No highlighted verses yet" else "No highlights in this colour",
                        body = "Tap any verse in Bible Reader and pick gold, emerald, sapphire, amber, or rose to highlight it offline."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { hl ->
                    val bName = hl.bookName.ifBlank { bookNameMap[hl.bookId] ?: hl.bookId }
                    val swatch = studyHighlightColorFor(hl.colorHex)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = swatch.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, swatch.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onOpenChapter(hl.bookId, bName, hl.chapter, hl.translationCode.ifBlank { null })
                            }
                            .testTag("highlight_card_${hl.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                    Text(
                                        text = buildString {
                                            append("$bName ${hl.chapter}:${hl.verse}")
                                            if (hl.translationCode.isNotBlank()) append(" (${hl.translationCode})")
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            val formatted = BibleShareHelper.formatBibleVerse(
                                                verseText = hl.verseText.ifBlank { "Scripture highlight" },
                                                reference = "$bName ${hl.chapter}:${hl.verse}",
                                                translationName = hl.translationCode
                                            )
                                            BibleShareHelper.shareText(context, formatted)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            "Share highlight",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onRemoveHighlight(hl.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            "Remove highlight",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (hl.verseText.isNotBlank()) {
                                Text(
                                    text = hl.verseText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PlayfairDisplayFamily)
                                )
                            } else {
                                Text(
                                    text = "Tap to open $bName ${hl.chapter}:${hl.verse} in Bible Reader",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Colour:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                STUDY_HIGHLIGHT_SWATCHES.forEach { (key, col) ->
                                    val selected = hl.colorHex.equals(key, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(if (selected) 24.dp else 20.dp)
                                            .clip(CircleShape)
                                            .background(col)
                                            .then(
                                                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                else Modifier
                                            )
                                            .clickable { onChangeHighlightColor(hl, key) }
                                    )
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
