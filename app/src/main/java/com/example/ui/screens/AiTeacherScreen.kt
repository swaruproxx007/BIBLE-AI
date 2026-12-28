package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.BibleShareHelper
import com.example.data.LanguageCatalog
import com.example.data.ParsedScriptureRef
import com.example.data.UiLoadState
import com.example.ui.AiChatMessage
import com.example.ui.MAX_AI_PROMPT_CHARS
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.NetworkStatusBanner
import com.example.ui.components.PlatformModeBadge

private val quickPrompts = listOf(
    "Explain Psalm 23 step by step",
    "Historical context of Matthew 5",
    "Compare John 1 and Genesis 1",
    "Summarize Romans 8",
    "What does Philippians 4:6-7 teach about anxiety?"
)

@Composable
fun AiTeacherScreen(
    messages: List<AiChatMessage>,
    streamingState: UiLoadState<String>,
    selectedLanguage: String,
    isOnline: Boolean,
    todayUsed: Int,
    dailyLimit: Int,
    activeProviderId: String,
    cooldownSeconds: Int = 0,
    onSelectLanguage: (String) -> Unit,
    onOpenScriptureRef: (ParsedScriptureRef) -> Unit = {},
    onAsk: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var showLanguagePicker by remember { mutableStateOf(false) }
    val activeLang = LanguageCatalog.byCode(selectedLanguage)
    val isLoading = streamingState is UiLoadState.Loading
    val streamingText = (streamingState as? UiLoadState.Success)?.data.orEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Bible Teacher", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            if (activeProviderId == "openai_adapter") "OpenAI Adapter (Server Pending)"
                            else "Gemini • Unlimited Questions • 20 Languages",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PlatformModeBadge(isOfflineCapability = false, label = "UNLIMITED AI")
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = true,
                        onClick = { showLanguagePicker = true },
                        leadingIcon = { Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(activeLang.displayLabel) },
                        modifier = Modifier.testTag("ai_teacher_language_picker")
                    )
                    Text("20 languages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (!isOnline) {
            NetworkStatusBanner(isOnline = false, modifier = Modifier.padding(12.dp))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && streamingText.isEmpty() && !isLoading) {
                item {
                    GoldAccentCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Scripture-Grounded Study Assistant", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Every response explains verses step by step across all 20 languages with clickable Bible references:\n1. Direct Bible Quotation\n2. Step-by-Step Verse Explanation\n3. Historical & Cultural Background\n4. Denominational Viewpoints\n5. Daily Application",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Suggested questions:", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickPrompts) { p ->
                                    SuggestionChip(
                                        onClick = { onAsk(p) },
                                        label = { Text(p) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            0.75.dp,
                            if (msg.isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (!msg.isUser) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                        Text(msg.providerLabel.ifBlank { "AI Bible Teacher" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = {
                                            val refs = if (msg.references.isNotEmpty()) {
                                                "\n\nReferences: " + msg.references.joinToString(", ") { it.displayLabel }
                                            } else ""
                                            BibleShareHelper.shareText(
                                                context,
                                                BibleShareHelper.formatAiTeaching(msg.text + refs)
                                            )
                                        },
                                        modifier = Modifier.testTag("ai_share_answer_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            "Share AI teaching",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            if (!msg.isUser && msg.references.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Tap a Bible reference to open chapter:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(msg.references, key = { "${msg.id}_${it.bookId}_${it.chapter}_${it.verse ?: 0}" }) { ref ->
                                        AssistChip(
                                            onClick = { onOpenScriptureRef(ref) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.MenuBook,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            label = { Text(ref.displayLabel, style = MaterialTheme.typography.labelMedium) },
                                            modifier = Modifier.testTag("ai_ref_chip_${ref.bookId}_${ref.chapter}")
                                        )
                                    }
                                }
                            } else if (msg.citations.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Grounded DB refs: ${msg.citations.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Retrieving Scripture & preparing grounded answer...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (streamingText.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(0.94f)
                    ) {
                        Text(streamingText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            if (streamingState is UiLoadState.Error) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = streamingState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { if (it.length <= MAX_AI_PROMPT_CHARS) input = it },
                        placeholder = { Text("Ask about a verse, passage, or context...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_question_input"),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            if (input.isNotBlank() && !isLoading && cooldownSeconds == 0) {
                                onAsk(input)
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank() && !isLoading && cooldownSeconds == 0,
                        modifier = Modifier.testTag("ai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Send question", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (cooldownSeconds > 0) "Ready in ${cooldownSeconds}s (abuse protection)"
                        else "Step-by-step Scripture answers • App Check protected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${input.length}/$MAX_AI_PROMPT_CHARS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (input.length >= MAX_AI_PROMPT_CHARS - 50) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            title = "AI Teacher Language",
            selectedCode = selectedLanguage,
            onSelect = onSelectLanguage,
            onDismiss = { showLanguagePicker = false }
        )
    }
}
