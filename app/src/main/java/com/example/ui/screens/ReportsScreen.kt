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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.BrandProfile
import com.example.data.model.CompetitorProfile
import com.example.data.model.ContentDraft
import com.example.data.model.ResearchQuestion
import com.example.data.model.ResearchRun
import com.example.data.model.SourceSignal
import com.example.domain.ExportedReportSpec
import com.example.domain.ReportExporter
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Purple100
import com.example.ui.theme.Purple600
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600

@Composable
fun ReportsScreen(
    activeRun: ResearchRun?,
    brands: List<BrandProfile>,
    competitors: List<CompetitorProfile>,
    questions: List<ResearchQuestion>,
    signals: List<SourceSignal>,
    drafts: List<ContentDraft>,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var previewSpec by remember { mutableStateOf<ExportedReportSpec?>(null) }

    val reports = remember(activeRun, brands, competitors, questions, signals, drafts) {
        ReportExporter.buildAllReports(
            activeRun = activeRun,
            brands = brands,
            competitors = competitors,
            questions = questions,
            signals = signals,
            drafts = drafts
        )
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
            Column {
                Text(
                    text = "Reports & Downloads",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (activeRun != null) {
                        "Generated directly from Firestore records for ${activeRun.brandName}."
                    } else {
                        "Select or create a research run to populate CSV and Markdown downloads."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }
        }

        items(reports, key = { it.fileName }) { spec ->
            val isCsv = spec.fileName.endsWith(".csv")
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isCsv) Icons.Outlined.TableChart else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = if (isCsv) Indigo600 else Purple600,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.fileName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = spec.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                        StatusBadge(
                            text = spec.rowCountLabel,
                            bg = if (isCsv) Indigo50 else Purple100,
                            fg = if (isCsv) Indigo600 else Purple600
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { previewSpec = spec },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Visibility, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview")
                        }
                        Button(
                            onClick = {
                                ReportExporter.shareReportFile(context, spec).fold(
                                    onSuccess = { onNotify("Prepared ${spec.fileName} for export.") },
                                    onFailure = { onNotify("Export failed: ${it.localizedMessage}") }
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("export_${spec.fileName}")
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download")
                        }
                    }
                }
            }
        }
    }

    previewSpec?.let { spec ->
        AlertDialog(
            onDismissRequest = { previewSpec = null },
            title = { Text(spec.fileName) },
            text = {
                Text(
                    text = spec.content.take(4000),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(onClick = {
                    ReportExporter.shareReportFile(context, spec)
                    previewSpec = null
                }) {
                    Text("Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewSpec = null }) {
                    Text("Close")
                }
            }
        )
    }
}
