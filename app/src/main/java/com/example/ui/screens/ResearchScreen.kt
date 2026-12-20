package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ResearchRequestInput
import com.example.data.model.ResearchRun
import com.example.data.model.RunStatus
import com.example.ui.components.AnalyticsCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.viewmodel.PipelineState

@Composable
fun ResearchScreen(
    runs: List<ResearchRun>,
    selectedRunId: String?,
    pipelineState: PipelineState,
    onRunResearch: (ResearchRequestInput) -> Unit,
    onLoadSampleData: () -> Unit,
    onSelectRun: (String) -> Unit,
    onDeleteRun: (String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var brandName by remember { mutableStateOf("") }
    var websiteUrl by remember { mutableStateOf("") }
    var industry by remember { mutableStateOf("") }
    var targetMarket by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var competitorsText by remember { mutableStateOf("") }
    var keywordsText by remember { mutableStateOf("") }
    var questionsText by remember { mutableStateOf("") }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnalyticsCard(
                title = "New Brand Research Run",
                subtitle = "Queries GDELT DOC 2.0 API, analyzes evidence via Gemini AI Logic, and saves to Firestore."
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = brandName,
                        onValueChange = { brandName = it },
                        label = { Text("Brand Name *") },
                        placeholder = { Text("e.g., Pilgrim") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("research_brand_input")
                    )
                    OutlinedTextField(
                        value = websiteUrl,
                        onValueChange = { websiteUrl = it },
                        label = { Text("Website URL") },
                        placeholder = { Text("https://discoverpilgrim.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = industry,
                            onValueChange = { industry = it },
                            label = { Text("Industry *") },
                            placeholder = { Text("Skincare") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("research_industry_input")
                        )
                        OutlinedTextField(
                            value = country,
                            onValueChange = { country = it },
                            label = { Text("Country") },
                            placeholder = { Text("India") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = targetMarket,
                        onValueChange = { targetMarket = it },
                        label = { Text("Target Market") },
                        placeholder = { Text("e.g., Gen Z & Millennials") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = competitorsText,
                        onValueChange = { competitorsText = it },
                        label = { Text("Main Competitors (comma-separated)") },
                        placeholder = { Text("Minimalist, Dot & Key, Derma Co") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = keywordsText,
                        onValueChange = { keywordsText = it },
                        label = { Text("Target Keywords (comma-separated)") },
                        placeholder = { Text("retinol serum, korean skincare") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = questionsText,
                        onValueChange = { questionsText = it },
                        label = { Text("Seed Research Questions (one per line)") },
                        placeholder = { Text("Is Pilgrim redensyl serum effective?") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (pipelineState.running) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { pipelineState.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = pipelineState.stepLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = Indigo600
                        )
                    }

                    if (pipelineState.error != null) {
                        Surface(
                            color = Rose100,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pipelineState.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Rose600,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearError) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val comps = competitorsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val kws = keywordsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val qs = questionsText.lines().map { it.trim() }.filter { it.isNotBlank() }
                                onRunResearch(
                                    ResearchRequestInput(
                                        brandName = brandName.trim(),
                                        websiteUrl = websiteUrl.trim(),
                                        industry = industry.trim(),
                                        targetMarket = targetMarket.trim(),
                                        country = country.trim(),
                                        competitors = comps,
                                        targetKeywords = kws,
                                        customQuestions = qs
                                    )
                                )
                            },
                            enabled = !pipelineState.running && brandName.isNotBlank() && industry.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                            modifier = Modifier.weight(1f).testTag("start_research_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Run")
                        }
                        OutlinedButton(
                            onClick = onLoadSampleData,
                            enabled = !pipelineState.running,
                            modifier = Modifier.testTag("load_sample_button")
                        ) {
                            Icon(Icons.Outlined.Science, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sample")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Saved Research Runs (${runs.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (runs.isEmpty()) {
            item {
                Text(
                    text = "No saved runs yet. Complete the form above or load sample demonstration data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }
        } else {
            items(runs, key = { it.id }) { run ->
                val active = run.id == selectedRunId
                val st = RunStatus.fromWire(run.status)
                Surface(
                    onClick = { onSelectRun(run.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) Indigo50 else MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (active) Indigo600 else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = run.brandName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(
                                    text = if (run.sampleData) "SAMPLE" else st.label.uppercase(),
                                    bg = if (run.sampleData) Amber100 else Emerald100,
                                    fg = if (run.sampleData) Amber600 else Emerald600
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${run.industry} · Score ${String.format(java.util.Locale.US, "%.1f", run.visibilityScore)} · SoV ${String.format(java.util.Locale.US, "%.1f", run.shareOfVoice)}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                            Text(
                                text = "${run.sourceCount} sources · ${run.questionCount} questions",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500
                            )
                        }
                        IconButton(onClick = { confirmDeleteId = run.id }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete research run",
                                tint = Slate500,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    confirmDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text("Delete Research Run?") },
            text = { Text("This permanently deletes the run and all linked signals, questions, competitors, and drafts from Firestore.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRun(idToDelete)
                        confirmDeleteId = null
                    }
                ) {
                    Text("Delete", color = Rose600)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
