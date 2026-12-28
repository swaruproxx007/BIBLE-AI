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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterBookmarkEntity
import com.example.data.local.VerseBookmarkEntity
import com.example.data.local.VerseNoteEntity
import com.example.ui.ReaderSelection
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun MyNotesScreen(
    notes: List<VerseNoteEntity>,
    currentReader: ReaderSelection,
    onOpenChapter: (String, String, Int, String?) -> Unit,
    onSaveChapterNote: (String, String, Int, String) -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, VERSE, CHAPTER
    var editingNote by remember { mutableStateOf<VerseNoteEntity?>(null) }
    var showAddChapterNote by remember { mutableStateOf(false) }

    val filtered = remember(notes, searchQuery, typeFilter) {
        val q = searchQuery.trim()
        notes.filter { note ->
            val isChapter = note.verse == 0 || note.noteType == "CHAPTER"
            val matchesType = when (typeFilter) {
                "VERSE" -> !isChapter
                "CHAPTER" -> isChapter
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                note.content.contains(q, ignoreCase = true) ||
                note.bookName.contains(q, ignoreCase = true) ||
                "${note.bookName} ${note.chapter}".contains(q, ignoreCase = true)
            matchesType && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddChapterNote = true },
                modifier = Modifier.testTag("notes_add_chapter_note_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add chapter note")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StudyTopHeader(
                title = "My Notes",
                badgeLabel = "${notes.size} NOTES",
                backTag = "notes_back_button",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search personal notes or books...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notes_search_input")
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "All (${notes.size})", "VERSE" to "Verse Notes", "CHAPTER" to "Chapter Notes").forEach { (key, label) ->
                            FilterChip(
                                selected = typeFilter == key,
                                onClick = { typeFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        StudyEmptyStateCard(
                            icon = Icons.Rounded.EditNote,
                            title = if (notes.isEmpty()) "No personal study notes yet" else "No matching notes",
                            body = if (notes.isEmpty()) {
                                "Tap any verse in Bible Reader to add a verse note, or tap + below to add a note for ${currentReader.bookName} ${currentReader.chapter}."
                            } else {
                                "Try clearing your search or switching note filters."
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { note ->
                        val isChapterNote = note.verse == 0 || note.noteType == "CHAPTER"
                        GoldAccentCard(
                            onClick = { onOpenChapter(note.bookId, note.bookName, note.chapter, null) },
                            modifier = Modifier.testTag("study_note_card_${note.id}")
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
                                            Icons.AutoMirrored.Rounded.MenuBook,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            if (isChapterNote) "${note.bookName} ${note.chapter} (Chapter)"
                                            else "${note.bookName} ${note.chapter}:${note.verse}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    PlatformModeBadge(
                                        isOfflineCapability = true,
                                        label = if (isChapterNote) "CHAPTER" else "VERSE"
                                    )
                                }
                                Text(note.content, style = MaterialTheme.typography.bodyMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        formatStudyTimestamp(note.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { editingNote = note },
                                            modifier = Modifier.testTag("edit_note_button_${note.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, "Edit note", modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteNote(note.id) },
                                            modifier = Modifier.testTag("delete_note_button_${note.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                "Delete note",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    editingNote?.let { target ->
        var updatedText by remember(target.id) { mutableStateOf(target.content) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = {
                Text(
                    if (target.verse == 0) "Edit Note — ${target.bookName} ${target.chapter}"
                    else "Edit Note — ${target.bookName} ${target.chapter}:${target.verse}"
                )
            },
            text = {
                OutlinedTextField(
                    value = updatedText,
                    onValueChange = { updatedText = it },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_note_dialog_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (updatedText.isNotBlank()) {
                            onUpdateNote(target.id, updatedText)
                            editingNote = null
                        }
                    },
                    modifier = Modifier.testTag("save_edited_note_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddChapterNote) {
        var chapterNoteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddChapterNote = false },
            title = { Text("Chapter Note — ${currentReader.bookName} ${currentReader.chapter}") },
            text = {
                OutlinedTextField(
                    value = chapterNoteText,
                    onValueChange = { chapterNoteText = it },
                    placeholder = { Text("Write reflections, outline, or prayers for this chapter...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_chapter_note_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (chapterNoteText.isNotBlank()) {
                            onSaveChapterNote(
                                currentReader.bookId,
                                currentReader.bookName,
                                currentReader.chapter,
                                chapterNoteText
                            )
                            showAddChapterNote = false
                        }
                    },
                    modifier = Modifier.testTag("save_chapter_note_button")
                ) { Text("Save Note") }
            },
            dismissButton = {
                TextButton(onClick = { showAddChapterNote = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun BookmarksScreen(
    chapterBookmarks: List<ChapterBookmarkEntity>,
    verseBookmarks: List<VerseBookmarkEntity>,
    onOpenChapter: (String, String, Int, String?) -> Unit,
    onMoveChapterFolder: (String, String) -> Unit,
    onRemoveChapterBookmark: (String) -> Unit,
    onMoveVerseFolder: (String, String) -> Unit,
    onRemoveVerseBookmark: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var tabIndex by remember { mutableIntStateOf(0) }
    var selectedFolder by remember { mutableStateOf("All") }
    var folderDialogTarget by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // isChapter to id

    val filteredChapters = remember(chapterBookmarks, selectedFolder) {
        if (selectedFolder == "All") chapterBookmarks
        else chapterBookmarks.filter { it.folder.equals(selectedFolder, ignoreCase = true) }
    }
    val filteredVerses = remember(verseBookmarks, selectedFolder) {
        if (selectedFolder == "All") verseBookmarks
        else verseBookmarks.filter { it.folder.equals(selectedFolder, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudyTopHeader(
            title = "Bookmarks",
            badgeLabel = "${chapterBookmarks.size + verseBookmarks.size} SAVED",
            backTag = "bookmarks_back_button",
            onBack = onBack
        )

        TabRow(selectedTabIndex = tabIndex, modifier = Modifier.testTag("bookmarks_tabs")) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text("Chapters (${chapterBookmarks.size})") }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text("Verses (${verseBookmarks.size})") }
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedFolder == "All",
                    onClick = { selectedFolder = "All" },
                    label = { Text("All Folders") }
                )
            }
            items(STUDY_BOOKMARK_FOLDERS) { folder ->
                FilterChip(
                    selected = selectedFolder == folder,
                    onClick = { selectedFolder = folder },
                    leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(folder) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tabIndex == 0) {
                if (filteredChapters.isEmpty()) {
                    item {
                        StudyEmptyStateCard(
                            icon = Icons.Rounded.Bookmark,
                            title = if (chapterBookmarks.isEmpty()) "No chapter bookmarks yet" else "No chapters in $selectedFolder",
                            body = "Tap the Bookmark icon inside Bible Reader's top bar to pin chapters here and organize them into folders."
                        )
                    }
                } else {
                    items(filteredChapters, key = { it.id }) { bm ->
                        GoldAccentCard(
                            onClick = { onOpenChapter(bm.bookId, bm.bookName, bm.chapter, bm.translationCode) },
                            modifier = Modifier.testTag("chapter_bookmark_card_${bm.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${bm.bookName} ${bm.chapter}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${bm.folder} • ${bm.translationCode} • Tap to read offline",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { folderDialogTarget = true to bm.id }) {
                                    Icon(Icons.Rounded.DriveFileMove, "Move folder", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onRemoveChapterBookmark(bm.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        "Remove bookmark",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (filteredVerses.isEmpty()) {
                    item {
                        StudyEmptyStateCard(
                            icon = Icons.Rounded.Bookmark,
                            title = if (verseBookmarks.isEmpty()) "No verse bookmarks yet" else "No verses in $selectedFolder",
                            body = "Tap any verse in Bible Reader and choose Bookmark Verse to save it into a folder offline."
                        )
                    }
                } else {
                    items(filteredVerses, key = { it.id }) { bm ->
                        GoldAccentCard(
                            onClick = { onOpenChapter(bm.bookId, bm.bookName, bm.chapter, bm.translationCode) },
                            modifier = Modifier.testTag("verse_bookmark_card_${bm.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${bm.bookName} ${bm.chapter}:${bm.verse} (${bm.translationCode})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    PlatformModeBadge(isOfflineCapability = true, label = bm.folder.uppercase())
                                }
                                Text(
                                    bm.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PlayfairDisplayFamily)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { folderDialogTarget = false to bm.id }) {
                                        Icon(Icons.Rounded.DriveFileMove, "Move folder", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onRemoveVerseBookmark(bm.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            "Remove verse bookmark",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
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

    folderDialogTarget?.let { (isChapter, targetId) ->
        AlertDialog(
            onDismissRequest = { folderDialogTarget = null },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    STUDY_BOOKMARK_FOLDERS.forEach { folder ->
                        OutlinedButton(
                            onClick = {
                                if (isChapter) onMoveChapterFolder(targetId, folder)
                                else onMoveVerseFolder(targetId, folder)
                                folderDialogTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(folder)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { folderDialogTarget = null }) { Text("Cancel") }
            }
        )
    }
}
