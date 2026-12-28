package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BibleShareHelper
import com.example.data.LanguageCatalog
import com.example.data.ParsedScriptureRef
import com.example.data.QuizAttemptDoc
import com.example.data.ScriptureReferenceParser
import com.example.data.local.BibleQuiz
import com.example.data.local.ContentCatalogData
import com.example.data.local.QuizResultEntity
import com.example.ui.QuizPrepState
import com.example.ui.QuizWrongItem
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.NetworkStatusBanner
import com.example.ui.components.PlatformModeBadge
import com.example.ui.theme.SuccessEmerald
import org.json.JSONArray

@Composable
fun QuizzesScreen(
    isOnline: Boolean,
    selectedLanguage: String,
    prepState: QuizPrepState,
    attempts: List<QuizAttemptDoc>,
    localResults: List<QuizResultEntity> = emptyList(),
    onPrepareCustomQuiz: (String, String, String, String, Int) -> Unit,
    onCancelPreparation: () -> Unit,
    onOpenScriptureRef: (ParsedScriptureRef) -> Unit = {},
    onFinishQuiz: (BibleQuiz, Int, List<QuizWrongItem>, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var activeQuiz by remember { mutableStateOf<BibleQuiz?>(null) }
    var questionIdx by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var quizFinished by remember { mutableStateOf(false) }
    val wrongItems = remember { mutableStateListOf<QuizWrongItem>() }
    var reviewResult by remember { mutableStateOf<QuizResultEntity?>(null) }

    // 4-step configurator state
    var quizLanguage by remember(selectedLanguage) { mutableStateOf(selectedLanguage) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var selectedClass by remember { mutableStateOf(LanguageCatalog.educationClasses[2].second) } // Degree & PG
    var selectedLevel by remember { mutableStateOf("Medium") }
    var topic by remember { mutableStateOf("Gospels & Parables") }
    var countText by remember { mutableStateOf("10") }

    val parsedCount = countText.toIntOrNull()?.coerceAtLeast(1) ?: 0
    val levelMeta = LanguageCatalog.quizLevels.firstOrNull { it.first == selectedLevel }
    val activeLang = LanguageCatalog.byCode(quizLanguage)

    val startQuiz: (BibleQuiz) -> Unit = { quiz ->
        activeQuiz = quiz
        questionIdx = 0
        selectedOpt = null
        score = 0
        quizFinished = false
        wrongItems.clear()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (activeQuiz != null) activeQuiz = null else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Text("Bible Study & Quizzes", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            PlatformModeBadge(isOfflineCapability = false, label = "ONLINE")
            Spacer(Modifier.width(8.dp))
        }

        if (!isOnline) {
            NetworkStatusBanner(isOnline = false, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        val currentQuiz = activeQuiz
        if (currentQuiz != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (quizFinished) {
                    item {
                        GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = SuccessEmerald, modifier = Modifier.size(48.dp))
                                Text("Quiz Complete!", style = MaterialTheme.typography.headlineLarge)
                                Text(
                                    "Score: $score / ${currentQuiz.questions.size}",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${currentQuiz.category} • ${currentQuiz.difficulty} • ${wrongItems.size} wrong",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { startQuiz(currentQuiz) },
                                        modifier = Modifier.testTag("retry_quiz_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Retry Quiz")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val body = "I scored $score / ${currentQuiz.questions.size} on \"${currentQuiz.title}\" (${currentQuiz.difficulty})!"
                                            BibleShareHelper.shareText(
                                                context,
                                                BibleShareHelper.formatGeneral(body, heading = "Bible Quiz Result")
                                            )
                                        },
                                        modifier = Modifier.testTag("share_quiz_result_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share")
                                    }
                                }
                                Button(onClick = { activeQuiz = null }, modifier = Modifier.fillMaxWidth()) { Text("Back to Quizzes") }
                            }
                        }
                    }

                    if (wrongItems.isNotEmpty()) {
                        item {
                            Text(
                                "Review Wrong Answers (${wrongItems.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(wrongItems) { wrong ->
                            val parsedRef = ScriptureReferenceParser.parseSingle(wrong.reference)
                            GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(wrong.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Your answer: ${wrong.chosenAnswer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                    Text("Correct answer: ${wrong.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald, fontWeight = FontWeight.Medium)
                                    if (wrong.explanation.isNotBlank()) {
                                        Text(wrong.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (parsedRef != null) {
                                        AssistChip(
                                            onClick = { onOpenScriptureRef(parsedRef) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Open ${parsedRef.displayLabel}") }
                                        )
                                    } else if (wrong.reference.isNotBlank()) {
                                        Text("Ref: ${wrong.reference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val q = currentQuiz.questions[questionIdx]
                    item {
                        LinearProgressIndicator(
                            progress = { ((questionIdx + 1).toFloat() / currentQuiz.questions.size.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(MaterialTheme.shapes.small)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${currentQuiz.title} • Q${questionIdx + 1}/${currentQuiz.questions.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    item {
                        GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(q.question, style = MaterialTheme.typography.titleLarge)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(
                                        onClick = {
                                            val opts = q.options.mapIndexed { i, s -> "${'A' + i}. $s" }.joinToString("\n")
                                            val content = "${q.question}\n\n$opts" +
                                                if (q.reference.isNotBlank()) "\n\nReference: ${q.reference}" else ""
                                            BibleShareHelper.shareText(
                                                context,
                                                BibleShareHelper.formatGeneral(content, heading = currentQuiz.title)
                                            )
                                        },
                                        modifier = Modifier.testTag("share_quiz_question_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, "Share quiz question", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                    items(q.options.size) { idx ->
                        val opt = q.options[idx]
                        val isChosen = selectedOpt == idx
                        val showAnswer = selectedOpt != null
                        val isCorrect = idx == q.correctIndex
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !showAnswer) {
                                    selectedOpt = idx
                                    if (idx == q.correctIndex) {
                                        score++
                                    } else {
                                        wrongItems.add(
                                            QuizWrongItem(
                                                question = q.question,
                                                chosenAnswer = opt,
                                                correctAnswer = q.options.getOrElse(q.correctIndex) { "" },
                                                reference = q.reference,
                                                explanation = q.explanation
                                            )
                                        )
                                    }
                                },
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                showAnswer && isCorrect -> SuccessEmerald.copy(alpha = 0.22f)
                                showAnswer && isChosen && !isCorrect -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    showAnswer && isCorrect -> SuccessEmerald
                                    showAnswer && isChosen && !isCorrect -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                        }
                    }
                    if (selectedOpt != null) {
                        val parsedRef = ScriptureReferenceParser.parseSingle(q.reference)
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        if (selectedOpt == q.correctIndex) "Correct!" else "Correct answer: ${q.options.getOrElse(q.correctIndex) { "" }}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selectedOpt == q.correctIndex) SuccessEmerald else MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        q.explanation.ifBlank { "Verified Bible reference: ${q.reference}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (parsedRef != null) {
                                        AssistChip(
                                            onClick = { onOpenScriptureRef(parsedRef) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Open ${parsedRef.displayLabel}") }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (questionIdx < currentQuiz.questions.lastIndex) {
                                        questionIdx++
                                        selectedOpt = null
                                    } else {
                                        quizFinished = true
                                        onFinishQuiz(currentQuiz, score, wrongItems.toList(), quizLanguage)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (questionIdx < currentQuiz.questions.lastIndex) "Next Question" else "Finish & Save Score")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GoldAccentCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Custom Bible Study Quiz", style = MaterialTheme.typography.titleLarge)
                            }

                            // Step 1: Language
                            Text("1. Language", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            OutlinedButton(
                                onClick = { showLanguagePicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_language_button")
                            ) {
                                Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(activeLang.displayLabel)
                            }

                            // Step 2: Class / Education Level
                            Text("2. Select Class / Group", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(LanguageCatalog.educationClasses) { (_, label) ->
                                    FilterChip(
                                        selected = selectedClass == label,
                                        onClick = { selectedClass = label },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            // Step 3: 6 Distinct Difficulty Levels
                            Text("3. Difficulty Level", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(LanguageCatalog.quizLevels) { (key, label, _) ->
                                    FilterChip(
                                        selected = selectedLevel == key,
                                        onClick = { selectedLevel = key },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            if (levelMeta != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "${levelMeta.second}: ${levelMeta.third}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }

                            // Step 4: Topic + Exact Question Count (No Upper Limit)
                            Text("4. Topic & Number of Questions", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            OutlinedTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = { Text("Bible topic or book (e.g., Romans, Creation)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = countText,
                                onValueChange = { countText = it.filter(Char::isDigit) },
                                label = { Text("Exact question count (e.g., 10, 50, 100)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_question_count_input")
                            )
                            if (parsedCount > 50) {
                                Text(
                                    "Large quiz ($parsedCount questions): BIBLE AI prepares questions in batches of 10 so every question stays unique. This may take a minute on the free tier.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            if (prepState.isPreparing) {
                                val pct = if (prepState.requestedCount > 0) {
                                    (prepState.generatedCount.toFloat() / prepState.requestedCount.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(
                                            "Preparing ${prepState.generatedCount} / ${prepState.requestedCount} questions...",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    TextButton(onClick = onCancelPreparation) { Text("Cancel") }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (parsedCount >= 1) {
                                            onPrepareCustomQuiz(topic, quizLanguage, selectedClass, selectedLevel, parsedCount)
                                        }
                                    },
                                    enabled = isOnline && parsedCount >= 1 && topic.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("submit_prepare_quiz_button")
                                ) {
                                    Text("Submit & Prepare Quiz (${if (parsedCount > 0) parsedCount else 0} Qs)")
                                }
                            }

                            if (!prepState.errorMessage.isNullOrBlank()) {
                                Text(prepState.errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }

                            val ready = prepState.readyQuiz
                            if (ready != null && !prepState.isPreparing) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = SuccessEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, SuccessEmerald),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quiz_ready_card")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Ready to Start!", style = MaterialTheme.typography.titleMedium, color = SuccessEmerald)
                                        Text(
                                            "${ready.questions.size} unique questions • ${ready.category} • ${ready.difficulty}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Button(
                                            onClick = { startQuiz(ready) },
                                            modifier = Modifier.fillMaxWidth().testTag("start_prepared_quiz_button")
                                        ) { Text("Start Quiz Now") }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Text("Verified Educational Quizzes (Offline-Ready)", style = MaterialTheme.typography.titleMedium) }

                items(ContentCatalogData.verifiedQuizzes, key = { it.id }) { quiz ->
                    GoldAccentCard(onClick = { startQuiz(quiz) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Verified, null, tint = SuccessEmerald, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quiz.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${quiz.category} • ${quiz.difficulty} • ${quiz.questions.size} questions • Verified",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (localResults.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Saved Quiz History (Offline)", style = MaterialTheme.typography.titleMedium)
                    }
                    items(localResults.take(12), key = { it.id }) { result ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { reviewResult = result }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(result.quizTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${result.difficulty} • ${LanguageCatalog.byCode(result.languageCode).englishName} • ${result.wrongCount} wrong",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${result.score}/${result.totalQuestions}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("Review", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                } else if (attempts.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Recent Scores (Synced)", style = MaterialTheme.typography.titleMedium)
                    }
                    items(attempts.take(8), key = { it.id }) { attempt ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(attempt.quizTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (attempt.sourceType == "verified") "Verified" else "AI-Generated",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("${attempt.score}/${attempt.totalQuestions}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    reviewResult?.let { res ->
        val parsedWrong = remember(res.wrongSummaryJson) {
            runCatching {
                val arr = JSONArray(res.wrongSummaryJson)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    QuizWrongItem(
                        question = o.optString("q"),
                        chosenAnswer = o.optString("chosen"),
                        correctAnswer = o.optString("correct"),
                        reference = o.optString("ref"),
                        explanation = o.optString("exp")
                    )
                }
            }.getOrDefault(emptyList())
        }
        AlertDialog(
            onDismissRequest = { reviewResult = null },
            title = { Text("${res.quizTitle} (${res.score}/${res.totalQuestions})") },
            text = {
                if (parsedWrong.isEmpty()) {
                    Text("Perfect score — no wrong answers recorded for this quiz!")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(parsedWrong) { w ->
                            val ref = ScriptureReferenceParser.parseSingle(w.reference)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(w.question, style = MaterialTheme.typography.labelLarge)
                                Text("Chosen: ${w.chosenAnswer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                Text("Correct: ${w.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                                if (w.explanation.isNotBlank()) {
                                    Text(w.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (ref != null) {
                                    TextButton(onClick = {
                                        reviewResult = null
                                        onOpenScriptureRef(ref)
                                    }) { Text("Open ${ref.displayLabel}") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { reviewResult = null }) { Text("Close") }
            }
        )
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            title = "Quiz Language",
            selectedCode = quizLanguage,
            onSelect = { quizLanguage = it },
            onDismiss = { showLanguagePicker = false }
        )
    }
}
