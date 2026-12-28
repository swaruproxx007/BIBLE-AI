package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.AlignedVerseRow
import com.example.data.BibleShareHelper
import com.example.data.local.TranslationEntity
import com.example.data.local.TranslationImportStatus
import com.example.ui.ReaderSelection
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.PlatformModeBadge
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun BibleComparisonScreen(
    selection: ReaderSelection,
    availableTranslations: List<TranslationEntity>,
    selectedTranslations: List<String>,
    rows: List<AlignedVerseRow>,
    importingCodes: Set<String> = emptySet(),
    importErrors: Map<String, String> = emptyMap(),
    isOnline: Boolean = true,
    onToggleTranslation: (String) -> Unit,
    onRetryTranslation: (String) -> Unit = {},
    onOpenVerseInReader: (String, String, Int, String) -> Unit = { _, _, _, _ -> },
    onNotify: (String) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val translationsByCode = remember(availableTranslations) {
        availableTranslations.associateBy { it.code.uppercase() }
    }
    val orderedCodes = remember(availableTranslations) {
        (listOf("KJV", "WEB", "ASV") + availableTranslations.map { it.code.uppercase() }).distinct()
    }
    val nameMap = remember(availableTranslations) {
        availableTranslations.associate { it.code.uppercase() to it.name }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("comparison_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Compare Translations", style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                Text(
                    "${selection.bookName} ${selection.chapter} • Pick up to 3 (${orderedCodes.size} listed)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            PlatformModeBadge(isOfflineCapability = true, label = if (isOnline) "AUTO SYNC" else "OFFLINE")
            IconButton(
                onClick = {
                    val shareText = BibleShareHelper.formatComparison(
                        bookName = selection.bookName,
                        chapter = selection.chapter,
                        rows = rows,
                        selectedCodes = selectedTranslations,
                        translationNamesByCode = nameMap
                    )
                    if (!BibleShareHelper.shareText(context, shareText)) {
                        onNotify("Unable to open share menu right now.")
                    }
                },
                modifier = Modifier.testTag("comparison_share_button")
            ) {
                Icon(Icons.Rounded.Share, "Share comparison")
            }
        }

        // Translation picker chips with live status icon
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("comparison_translation_chips")
        ) {
            items(orderedCodes, key = { it }) { code ->
                val tr = translationsByCode[code]
                val isImporting = code in importingCodes
                val hasError = code in importErrors
                val statusIcon = when {
                    isImporting -> Icons.Rounded.CloudDownload
                    hasError || tr?.importStatus == TranslationImportStatus.FAILED -> Icons.Rounded.ErrorOutline
                    tr?.importStatus == TranslationImportStatus.IMPORTED && (tr.importedChaptersCount > 0) -> Icons.Rounded.CheckCircle
                    tr?.importStatus == TranslationImportStatus.QUEUED -> Icons.Rounded.Schedule
                    else -> null
                }
                FilterChip(
                    selected = code in selectedTranslations,
                    onClick = { onToggleTranslation(code) },
                    leadingIcon = statusIcon?.let { icon ->
                        { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    },
                    label = {
                        Text(
                            text = if (tr != null && tr.importedChaptersCount > 0) {
                                "$code (${tr.importedChaptersCount})"
                            } else code,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("comparison_chip_$code")
                )
            }
        }

        // Compact status summary cards for currently selected translations
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(selectedTranslations, key = { "status_$it" }) { code ->
                val tr = translationsByCode[code]
                val isImporting = code in importingCodes
                val errorText = importErrors[code] ?: tr?.lastError?.takeIf { tr.importStatus == TranslationImportStatus.FAILED && it.isNotBlank() }
                val effectiveStatus = when {
                    isImporting -> TranslationImportStatus.DOWNLOADING
                    errorText != null -> TranslationImportStatus.FAILED
                    tr != null && tr.importedChaptersCount > 0 && tr.importStatus == TranslationImportStatus.IMPORTED -> TranslationImportStatus.IMPORTED
                    tr != null && tr.importedChaptersCount > 0 -> TranslationImportStatus.DOWNLOADING
                    tr?.importStatus == TranslationImportStatus.QUEUED -> TranslationImportStatus.QUEUED
                    else -> TranslationImportStatus.NOT_STARTED
                }
                val displayStatus = when (effectiveStatus) {
                    TranslationImportStatus.IMPORTED -> "IMPORTED"
                    TranslationImportStatus.DOWNLOADING -> "DOWNLOADING"
                    TranslationImportStatus.QUEUED -> "QUEUED"
                    TranslationImportStatus.FAILED -> "FAILED"
                    else -> "NOT STARTED"
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (effectiveStatus == TranslationImportStatus.FAILED) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr?.name ?: code,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = displayStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (effectiveStatus) {
                                    TranslationImportStatus.IMPORTED -> MaterialTheme.colorScheme.primary
                                    TranslationImportStatus.FAILED -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (tr != null) {
                            Text(
                                text = "${tr.importedChaptersCount}/${tr.totalChaptersCount} ch.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isImporting) {
                            LinearProgressIndicator(modifier = Modifier.width(120.dp))
                        }
                    }
                }
            }
        }

        // Error banners with Retry for any failed selected translation
        selectedTranslations.forEach { code ->
            val err = importErrors[code]
            if (!err.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                        .testTag("comparison_error_$code")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text(
                            text = "$code: $err",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onRetryTranslation(code) },
                            enabled = isOnline && code !in importingCodes,
                            modifier = Modifier.testTag("comparison_retry_$code")
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (importingCodes.isNotEmpty()) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("Importing ${selection.bookName} ${selection.chapter}...", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Selected translations are downloading and saving permanently offline in Room.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text("No verses loaded for ${selection.bookName} ${selection.chapter} yet", style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (isOnline) {
                                    "Tap below to download the selected translations for ${selection.bookName} ${selection.chapter} and compare them offline."
                                } else {
                                    "Connect to the internet once to import ${selection.bookName} ${selection.chapter}, or pick a pre-loaded chapter like Genesis 1, Psalm 23, Matthew 5, John 1, Romans 8, or Philippians 4."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { selectedTranslations.forEach { onRetryTranslation(it) } },
                                enabled = isOnline,
                                modifier = Modifier.testTag("comparison_load_chapter_button")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download Selected Chapter")
                            }
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val wideLayout = maxWidth >= 600.dp
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rows, key = { it.verse }) { row ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val firstAvailable = selectedTranslations.firstOrNull { !row.textsByTranslation[it].isNullOrBlank() }
                                        ?: selectedTranslations.firstOrNull()
                                        ?: "KJV"
                                    onOpenVerseInReader(selection.bookId, selection.bookName, selection.chapter, firstAvailable)
                                }
                                .testTag("comparison_verse_row_${row.verse}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${selection.bookName} ${selection.chapter}:${row.verse}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "Tap to open chapter",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                if (wideLayout) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        selectedTranslations.forEach { code ->
                                            ComparisonVerseCell(
                                                code = code,
                                                translation = translationsByCode[code],
                                                verseText = row.textsByTranslation[code],
                                                isImporting = code in importingCodes,
                                                hasError = code in importErrors,
                                                onRetry = { onRetryTranslation(code) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                } else {
                                    selectedTranslations.forEachIndexed { idx, code ->
                                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                        ComparisonVerseCell(
                                            code = code,
                                            translation = translationsByCode[code],
                                            verseText = row.textsByTranslation[code],
                                            isImporting = code in importingCodes,
                                            hasError = code in importErrors,
                                            onRetry = { onRetryTranslation(code) },
                                            modifier = Modifier.fillMaxWidth()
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
    }
}

@Composable
private fun ComparisonVerseCell(
    code: String,
    translation: TranslationEntity?,
    verseText: String?,
    isImporting: Boolean,
    hasError: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRtl = translation?.languageCode == "ar" || code == "ARA_AI"
    val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = code,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            if (translation != null) {
                Text(
                    text = translation.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        if (!verseText.isNullOrBlank()) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                Text(
                    text = verseText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PlayfairDisplayFamily)
                )
            }
        } else if (isImporting) {
            Text(
                text = "Downloading…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (hasError) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Import failed for this chapter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Retry",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onRetry() }
                )
            }
        } else {
            Text(
                text = "Not available for this verse yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
