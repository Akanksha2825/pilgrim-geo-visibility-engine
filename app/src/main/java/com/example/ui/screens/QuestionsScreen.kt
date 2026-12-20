package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.QuestionStatus
import com.example.data.model.ResearchQuestion
import com.example.data.model.ResearchRun
import com.example.data.model.SearchIntent
import com.example.domain.ExportedReportSpec
import com.example.domain.ReportExporter
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.intentBadgeColors
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600

@Composable
fun QuestionsScreen(
    activeRun: ResearchRun?,
    questions: List<ResearchQuestion>,
    onAddQuestion: (ResearchRun, String, SearchIntent, String, QuestionStatus) -> Unit,
    onUpdateQuestion: (String, String, SearchIntent, String, QuestionStatus, String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedIntent by remember { mutableStateOf<String?>(null) }
    var editingQuestion by remember { mutableStateOf<ResearchQuestion?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(questions, searchQuery, selectedIntent) {
        questions.filter { q ->
            val matchesQuery = searchQuery.isBlank() ||
                q.questionText.contains(searchQuery, ignoreCase = true) ||
                q.topicCategory.contains(searchQuery, ignoreCase = true) ||
                q.competitorRefs.any { it.contains(searchQuery, ignoreCase = true) }
            val matchesIntent = selectedIntent == null || q.searchIntent == selectedIntent
            matchesQuery && matchesIntent
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeRun?.sampleData == true) {
            item { SampleDataBanner() }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Question Research",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filtered.size} of ${questions.size} questions",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val csv = ReportExporter.buildQuestionsCsv(filtered)
                            val spec = ExportedReportSpec(
                                fileName = "questions.csv",
                                title = "Questions Export",
                                description = "Filtered research questions",
                                mimeType = "text/csv",
                                content = csv,
                                rowCountLabel = "${filtered.size} rows"
                            )
                            ReportExporter.shareReportFile(context, spec).onFailure {
                                onNotify("Export failed: ${it.localizedMessage}")
                            }
                        },
                        enabled = filtered.isNotEmpty()
                    ) {
                        Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV")
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        enabled = activeRun != null,
                        modifier = Modifier.testTag("add_question_button")
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search questions, topics, competitors...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("questions_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedIntent == null,
                    onClick = { selectedIntent = null },
                    label = { Text("All") }
                )
                SearchIntent.entries.forEach { intent ->
                    FilterChip(
                        selected = selectedIntent == intent.wire,
                        onClick = {
                            selectedIntent = if (selectedIntent == intent.wire) null else intent.wire
                        },
                        label = { Text(intent.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = if (activeRun == null) "Select or create a research run to manage questions."
                    else "No questions match the current filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate500,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(filtered, key = { it.id }) { q ->
                val (iBg, iFg) = intentBadgeColors(q.searchIntent)
                val qStatus = QuestionStatus.fromWire(q.status)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(
                                text = SearchIntent.fromWire(q.searchIntent).label.uppercase(),
                                bg = iBg,
                                fg = iFg
                            )
                            StatusBadge(
                                text = qStatus.label.uppercase(),
                                bg = when (qStatus) {
                                    QuestionStatus.GAP_IDENTIFIED -> Amber100
                                    QuestionStatus.ADDRESSED -> Emerald100
                                    else -> Indigo50
                                },
                                fg = when (qStatus) {
                                    QuestionStatus.GAP_IDENTIFIED -> Amber600
                                    QuestionStatus.ADDRESSED -> Emerald600
                                    else -> Indigo600
                                }
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(onClick = { editingQuestion = q }) {
                                Icon(Icons.Outlined.Edit, "Edit question", tint = Slate600, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteQuestion(q.id) }) {
                                Icon(Icons.Outlined.Delete, "Delete question", tint = Slate500, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = q.questionText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Topic: ${q.topicCategory} · Evidence: ${q.evidenceCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate500
                        )
                        if (q.competitorRefs.isNotEmpty()) {
                            Text(
                                text = "Competitors: ${q.competitorRefs.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Indigo600
                            )
                        }
                        if (q.evidenceSummary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = q.evidenceSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && activeRun != null) {
        QuestionEditorDialog(
            title = "Add Research Question",
            initialText = "",
            initialIntent = SearchIntent.INFORMATIONAL,
            initialTopic = "General",
            initialStatus = QuestionStatus.PENDING,
            initialSummary = "",
            showSummary = false,
            onDismiss = { showAddDialog = false },
            onSave = { text, intent, topic, status, _ ->
                onAddQuestion(activeRun, text, intent, topic, status)
                showAddDialog = false
            }
        )
    }

    editingQuestion?.let { q ->
        QuestionEditorDialog(
            title = "Edit Question",
            initialText = q.questionText,
            initialIntent = SearchIntent.fromWire(q.searchIntent),
            initialTopic = q.topicCategory,
            initialStatus = QuestionStatus.fromWire(q.status),
            initialSummary = q.evidenceSummary,
            showSummary = true,
            onDismiss = { editingQuestion = null },
            onSave = { text, intent, topic, status, summary ->
                onUpdateQuestion(q.id, text, intent, topic, status, summary)
                editingQuestion = null
            }
        )
    }
}

@Composable
private fun QuestionEditorDialog(
    title: String,
    initialText: String,
    initialIntent: SearchIntent,
    initialTopic: String,
    initialStatus: QuestionStatus,
    initialSummary: String,
    showSummary: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, SearchIntent, String, QuestionStatus, String) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var intent by remember { mutableStateOf(initialIntent) }
    var topic by remember { mutableStateOf(initialTopic) }
    var status by remember { mutableStateOf(initialStatus) }
    var summary by remember { mutableStateOf(initialSummary) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Question text") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Search Intent", style = MaterialTheme.typography.labelSmall, color = Slate500)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SearchIntent.entries.forEach { opt ->
                        FilterChip(
                            selected = intent == opt,
                            onClick = { intent = opt },
                            label = { Text(opt.label) }
                        )
                    }
                }
                Text("Status", style = MaterialTheme.typography.labelSmall, color = Slate500)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestionStatus.entries.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt.label) }
                        )
                    }
                }
                if (showSummary) {
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("Evidence summary") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text, intent, topic, status, summary) },
                enabled = text.trim().length >= 3
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Rose600)
            }
        }
    )
}
