package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CommunityCommentDoc
import com.example.data.CommunityPostDoc
import com.example.data.UiLoadState
import com.example.data.WHATSAPP_GROUP_URL
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.NetworkStatusBanner
import com.example.ui.components.PlatformModeBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    isOnline: Boolean,
    postsState: UiLoadState<List<CommunityPostDoc>>,
    activeComments: List<CommunityCommentDoc>,
    activeCommentsPostId: String?,
    onCreatePost: (String, String, String) -> Unit,
    onLikePost: (String) -> Unit,
    onOpenComments: (String?) -> Unit,
    onSubmitComment: (String, String) -> Unit,
    onReportPost: (String, String) -> Unit,
    onNotify: (String) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var showComposer by remember { mutableStateOf(false) }
    var reportTargetId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposer = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_community_post_fab")
            ) {
                Icon(Icons.Rounded.Add, "Share post")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text("Community Messages", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                PlatformModeBadge(isOfflineCapability = false, label = "ONLINE")
                Spacer(Modifier.width(8.dp))
            }

            if (!isOnline) {
                NetworkStatusBanner(isOnline = false, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }

            GoldAccentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("whatsapp_fellowship_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Groups, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("WhatsApp Fellowship Group", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Join daily encouragement, prayer & community updates with Armor Of The Lord Ministries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(WHATSAPP_GROUP_URL)))
                            }.onFailure {
                                onNotify("Unable to open WhatsApp link. Install WhatsApp or a browser.")
                            }
                        },
                        modifier = Modifier.testTag("join_whatsapp_button")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Join")
                    }
                }
            }

            when (postsState) {
                is UiLoadState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { CircularProgressIndicator() }
                }
                is UiLoadState.Error -> {
                    Text(postsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                }
                is UiLoadState.Success -> {
                    if (postsState.data.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Start the fellowship", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Share an encouraging Scripture reflection, testimony, or prayer request.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(postsState.data, key = { it.id }) { post ->
                                GoldAccentCard {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(post.postType.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { reportTargetId = post.id }) {
                                                Icon(Icons.Rounded.Flag, "Report post", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(post.body, style = MaterialTheme.typography.bodyMedium)
                                        if (post.verseRef.isNotBlank()) {
                                            Text(post.verseRef, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            TextButton(onClick = { onLikePost(post.id) }) {
                                                Icon(Icons.Rounded.FavoriteBorder, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Amen (${post.likesCount})")
                                            }
                                            TextButton(onClick = { onOpenComments(post.id) }) {
                                                Icon(Icons.Rounded.ChatBubbleOutline, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Reply (${post.commentsCount})")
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
    }

    if (showComposer) {
        var postType by remember { mutableStateOf("prayer") }
        var body by remember { mutableStateOf("") }
        var verseRef by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showComposer = false },
            title = { Text("Share to Community") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("prayer", "reflection", "testimony").forEach { t ->
                            FilterChip(selected = postType == t, onClick = { postType = t }, label = { Text(t.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = verseRef, onValueChange = { verseRef = it }, label = { Text("Bible reference (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (body.isNotBlank()) {
                        onCreatePost(postType, body, verseRef)
                        showComposer = false
                    }
                }) { Text("Post") }
            },
            dismissButton = { TextButton(onClick = { showComposer = false }) { Text("Cancel") } }
        )
    }

    if (reportTargetId != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTargetId = null },
            title = { Text("Report Content") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for moderation review") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    reportTargetId?.let { onReportPost(it, reason) }
                    reportTargetId = null
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { reportTargetId = null }) { Text("Cancel") } }
        )
    }

    if (activeCommentsPostId != null) {
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { onOpenComments(null) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Community Replies", style = MaterialTheme.typography.headlineMedium)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeComments, key = { it.id }) { c ->
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(c.authorName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(c.body, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Write an encouraging reply...") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (commentText.isNotBlank()) {
                            onSubmitComment(activeCommentsPostId, commentText)
                            commentText = ""
                        }
                    }) { Text("Send") }
                }
            }
        }
    }
}
