package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentDraft
import com.example.data.model.DraftType
import com.example.data.model.ResearchRun
import com.example.data.model.SourceSignal
import com.example.domain.ExportedReportSpec
import com.example.domain.ReportExporter
import com.example.ui.components.AiBadge
import com.example.ui.components.AnalyticsCard
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Purple600
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600

@Composable
fun ContentStudioScreen(
    activeRun: ResearchRun?,
    signals: List<SourceSignal>,
    drafts: List<ContentDraft>,
    isGenerating: Boolean,
    onGenerateDrafts: (ResearchRun, List<SourceSignal>) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeRun?.sampleData == true) {
            item { SampleDataBanner() }
        }

        item {
            AnalyticsCard(
                title = "Content Recommendation Studio",
                subtitle = "Generate 3 distinct drafts via Gemini (Firebase AI Logic): SEO/GEO Article, FAQ, and Authoritative Guide.",
                trailing = { AiBadge() }
            ) {
                if (activeRun == null) {
                    Text(
                        text = "Select or run brand research first to generate tailored content drafts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500
                    )
                } else {
                    Text(
                        text = "Active brand: ${activeRun.brandName} · ${activeRun.contentGaps.size} content gaps identified",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onGenerateDrafts(activeRun, signals) },
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(containerColor = Purple600),
                        modifier = Modifier.fillMaxWidth().testTag("generate_drafts_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generating 3 drafts with Gemini...")
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (drafts.isEmpty()) "Generate 3 Content Drafts" else "Regenerate 3 Content Drafts")
                        }
                    }
                }
            }
        }

        if (drafts.isEmpty()) {
            item {
                Text(
                    text = "No drafts saved for this run yet. Tap the button above to create an SEO/GEO article, FAQ pack, and authoritative guide grounded only in verified sources.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else {
            items(drafts, key = { it.id }) { draft ->
                val type = DraftType.fromWire(draft.draftType)
                AnalyticsCard(
                    title = draft.title,
                    subtitle = "${type.label} · Keyword: ${draft.targetKeyword} · Intent: ${draft.searchIntent}",
                    trailing = {
                        if (draft.sampleData) {
                            StatusBadge("SAMPLE", Amber100, Amber600)
                        } else {
                            AiBadge("AI Draft")
                        }
                    }
                ) {
                    Surface(
                        color = Indigo50,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = draft.aiDisclosure,
                            style = MaterialTheme.typography.labelSmall,
                            color = Indigo600,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    if (draft.outline.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Outline", style = MaterialTheme.typography.labelSmall, color = Slate500)
                        draft.outline.forEachIndexed { idx, line ->
                            Text("${idx + 1}. $line", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Slate100,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = draft.bodyMarkdown,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (draft.recommendedSourceUrls.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Verified Retrieved References", style = MaterialTheme.typography.labelSmall, color = Slate500)
                        draft.recommendedSourceUrls.forEach { url ->
                            Text(
                                text = "• $url",
                                style = MaterialTheme.typography.labelSmall,
                                color = Indigo600
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val md = ReportExporter.buildDraftMarkdown(draft)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText(draft.title, md))
                                onNotify("Copied ${type.fileName} to clipboard.")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                val md = ReportExporter.buildDraftMarkdown(draft)
                                val spec = ExportedReportSpec(
                                    fileName = type.fileName,
                                    title = draft.title,
                                    description = type.label,
                                    mimeType = "text/markdown",
                                    content = md,
                                    rowCountLabel = "${md.length} chars"
                                )
                                ReportExporter.shareReportFile(context, spec).onFailure {
                                    onNotify("Download failed: ${it.localizedMessage}")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(type.fileName.substringBefore("."))
                        }
                    }
                }
            }
        }
    }
}
