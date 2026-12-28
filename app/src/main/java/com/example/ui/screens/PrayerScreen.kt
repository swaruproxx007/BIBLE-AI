package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.MINISTRY_PRAYER_EMAIL
import com.example.data.PrayerEntryDoc
import com.example.data.UiLoadState
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge
import com.example.ui.theme.SuccessEmerald

private val prayerCategories = listOf("Personal", "Praise", "Guidance", "Healing", "Family", "Intercession")

@Composable
fun PrayerScreen(
    prayersState: UiLoadState<List<PrayerEntryDoc>>,
    onAddPrayer: (String, String, String, String, Boolean) -> Unit,
    onToggleAnswered: (PrayerEntryDoc) -> Unit,
    onDeletePrayer: (String) -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("all") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val sendMinistryEmail: (String, String, String) -> Unit = { title, details, category ->
        val body = "Prayer Request Category: $category\n\nTitle: $title\n\nDetails:\n${details.ifBlank { "(No extra details provided)" }}\n\n— Sent from BIBLE AI (Armor Of The Lord Ministries)"
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$MINISTRY_PRAYER_EMAIL")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(MINISTRY_PRAYER_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, "BIBLE AI Prayer Request: $title")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Send Prayer to Ministry")) }
            .onFailure { onNotify("No email app found to send to $MINISTRY_PRAYER_EMAIL") }
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_prayer_fab")
            ) {
                Icon(Icons.Rounded.Add, "New prayer request")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Prayer Center", style = MaterialTheme.typography.headlineMedium)
                    PlatformModeBadge(isOfflineCapability = false, label = "ONLINE • PRIVATE")
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(
                        "Personal prayers are strictly private unless you opt to share to Community.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "All", "active" to "Active", "answered" to "Answered").forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            when (prayersState) {
                is UiLoadState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { CircularProgressIndicator() }
                }
                is UiLoadState.Error -> {
                    Text(
                        prayersState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(20.dp)
                    )
                }
                is UiLoadState.Success -> {
                    val items = prayersState.data.filter { filter == "all" || it.status == filter }
                    if (items.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.VolunteerActivism, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Your prayer journal is quiet", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Tap + to record a personal prayer request, track answered prayers, and add private notes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(items, key = { it.id }) { prayer ->
                                val answered = prayer.status == "answered"
                                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(onClick = { onToggleAnswered(prayer) }) {
                                                Icon(
                                                    imageVector = if (answered) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = "Mark answered",
                                                    tint = if (answered) SuccessEmerald else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(prayer.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    "${prayer.category} • ${if (answered) "Answered" else "Praying"}${if (prayer.sharedToCommunity) " • Shared" else " • Private"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (answered) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { sendMinistryEmail(prayer.title, prayer.details, prayer.category) },
                                                modifier = Modifier.testTag("email_prayer_button")
                                            ) {
                                                Icon(Icons.Rounded.Email, "Email to ministry", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { onDeletePrayer(prayer.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, "Delete prayer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (prayer.details.isNotBlank()) {
                                            Text(prayer.details, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp, bottom = 4.dp))
                                        }
                                        if (prayer.privateNote.isNotBlank()) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, top = 4.dp)
                                            ) {
                                                Text(
                                                    "Private note: ${prayer.privateNote}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(8.dp)
                                                )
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

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        var privateNote by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Personal") }
        var shareToCommunity by remember { mutableStateOf(false) }
        var sendEmailCopy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Prayer Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Prayer details") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = privateNote,
                        onValueChange = { privateNote = it },
                        label = { Text("Private reflection (never shared)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(prayerCategories) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = shareToCommunity, onCheckedChange = { shareToCommunity = it })
                        Spacer(Modifier.width(4.dp))
                        Text("Also share to Community Prayer Wall", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = sendEmailCopy,
                            onCheckedChange = { sendEmailCopy = it },
                            modifier = Modifier.testTag("prayer_send_email_checkbox")
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Send a copy to ministry email ($MINISTRY_PRAYER_EMAIL). Private reflection is never included.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddPrayer(title, details, category, privateNote, shareToCommunity)
                            if (sendEmailCopy) {
                                sendMinistryEmail(title, details, category)
                            }
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_prayer_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
