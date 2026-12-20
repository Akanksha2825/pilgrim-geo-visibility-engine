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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BrandProfile
import com.example.data.model.CompetitorProfile
import com.example.data.model.ResearchRun
import com.example.data.model.SourceSignal
import com.example.data.model.VisibilityObservation
import com.example.ui.components.AnalyticsCard
import com.example.ui.components.ComparisonBarItem
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.ShareOfVoiceBarChart
import com.example.ui.components.StatusBadge
import com.example.ui.components.VisibilityTrendChart
import com.example.ui.components.sentimentColors
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Purple100
import com.example.ui.theme.Purple600
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600

@Composable
fun CompetitorsScreen(
    activeRun: ResearchRun?,
    brand: BrandProfile?,
    competitors: List<CompetitorProfile>,
    signals: List<SourceSignal>,
    observations: List<VisibilityObservation>,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Competitors") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Evidence (${signals.size})") }
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (activeRun?.sampleData == true) {
                    item { SampleDataBanner() }
                }

                if (activeRun == null) {
                    item {
                        Text(
                            text = "Create or select a research run to compare brands.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate500
                        )
                    }
                    return@LazyColumn
                }

                item {
                    val itemsList = buildList {
                        add(
                            ComparisonBarItem(
                                label = brand?.name ?: activeRun.brandName,
                                valuePct = brand?.shareOfVoice ?: activeRun.shareOfVoice,
                                secondaryLabel = "${brand?.mentionCount ?: activeRun.brandMentions} mentions",
                                isPrimaryBrand = true
                            )
                        )
                        competitors.sortedByDescending { it.shareOfVoice }.forEach { comp ->
                            add(
                                ComparisonBarItem(
                                    label = comp.name,
                                    valuePct = comp.shareOfVoice,
                                    secondaryLabel = "${comp.mentionCount} mentions"
                                )
                            )
                        }
                    }
                    AnalyticsCard(
                        title = "Share of Voice Comparison",
                        subtitle = "Direct mention share across retrieved evidence"
                    ) {
                        ShareOfVoiceBarChart(itemsList)
                    }
                }

                item {
                    AnalyticsCard(
                        title = "Brand vs Competitor Matrix",
                        subtitle = "Mentions · Coverage · Mean Sentiment"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MatrixRow(
                                name = brand?.name ?: activeRun.brandName,
                                mentions = (brand?.mentionCount ?: activeRun.brandMentions).toInt(),
                                sov = brand?.shareOfVoice ?: activeRun.shareOfVoice,
                                coverage = (brand?.sourceCoverage ?: activeRun.sourceCount).toInt(),
                                sentiment = brand?.sentimentScore ?: activeRun.avgSentimentScore,
                                isTarget = true
                            )
                            competitors.forEach { c ->
                                HorizontalDivider(color = Slate200)
                                MatrixRow(
                                    name = c.name,
                                    mentions = c.mentionCount.toInt(),
                                    sov = c.shareOfVoice,
                                    coverage = c.sourceCoverage.toInt(),
                                    sentiment = c.sentimentScore,
                                    isTarget = false
                                )
                            }
                        }
                    }
                }

                if (observations.isNotEmpty()) {
                    item {
                        AnalyticsCard(
                            title = "Visibility Trend",
                            subtitle = "Historical snapshots recorded for this run"
                        ) {
                            VisibilityTrendChart(observations)
                        }
                    }
                }

                if (activeRun.contentGaps.isNotEmpty() || activeRun.geoRecommendations.isNotEmpty()) {
                    item {
                        AnalyticsCard(
                            title = "Content Gaps & GEO Opportunities",
                            subtitle = "AI-synthesized recommendations from retrieved signals"
                        ) {
                            activeRun.contentGaps.forEach { gap ->
                                Text("• Gap: $gap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            if (activeRun.geoRecommendations.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                activeRun.geoRecommendations.forEach { rec ->
                                    Text("→ Action: $rec", style = MaterialTheme.typography.bodySmall, color = Indigo600)
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }
                }

                items(competitors, key = { it.id }) { comp ->
                    AnalyticsCard(
                        title = comp.name,
                        subtitle = "${comp.mentionCount} mentions · ${String.format(java.util.Locale.US, "%.1f", comp.shareOfVoice)}% SoV"
                    ) {
                        if (comp.strongestTopics.isNotEmpty()) {
                            Text("Strongest Topics", style = MaterialTheme.typography.labelSmall, color = Slate500)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(comp.strongestTopics.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (comp.contentOpportunities.isNotEmpty()) {
                            Text("Content Opportunities", style = MaterialTheme.typography.labelSmall, color = Purple600)
                            Spacer(modifier = Modifier.height(4.dp))
                            comp.contentOpportunities.forEach { opp ->
                                Text("• $opp", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeRun?.sampleData == true) {
                    item { SampleDataBanner() }
                }
                if (signals.isEmpty()) {
                    item {
                        Text(
                            text = "No external source signals recorded for this run yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate500
                        )
                    }
                } else {
                    items(signals, key = { it.id }) { signal ->
                        val (sBg, sFg) = sentimentColors(signal.sentiment)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(
                                        text = if (signal.sampleData) "SAMPLE" else "GDELT LIVE",
                                        bg = if (signal.sampleData) Amber100 else Emerald100,
                                        fg = if (signal.sampleData) Amber600 else Emerald600
                                    )
                                    StatusBadge(
                                        text = signal.sentiment.uppercase(),
                                        bg = sBg,
                                        fg = sFg
                                    )
                                    if (signal.brandMentioned) {
                                        StatusBadge("BRAND HIT", Indigo50, Indigo600)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = signal.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${signal.domain} · ${signal.publishedAt.ifBlank { "Undated" }} · Relevance ${signal.relevanceScore.toInt()}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500
                                )
                                if (signal.mentionedCompetitors.isNotEmpty()) {
                                    Text(
                                        text = "Competitors cited: ${signal.mentionedCompetitors.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Purple600
                                    )
                                }
                                if (signal.analysisNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "AI Note: ${signal.analysisNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600
                                    )
                                }
                                if (!signal.sampleData && signal.url.startsWith("http")) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    TextButton(
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(signal.url))
                                                context.startActivity(intent)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.OpenInNew, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Source")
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

@Composable
private fun MatrixRow(
    name: String,
    mentions: Int,
    sov: Double,
    coverage: Int,
    sentiment: Double,
    isTarget: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.3f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isTarget) {
                    StatusBadge("TARGET", Indigo50, Indigo600)
                }
            }
            Text(
                text = "$coverage sources covered",
                style = MaterialTheme.typography.labelSmall,
                color = Slate500
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
            Text(
                text = "${String.format(java.util.Locale.US, "%.1f", sov)}% SoV ($mentions)",
                style = MaterialTheme.typography.labelSmall,
                color = if (isTarget) Indigo600 else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Sent ${String.format(java.util.Locale.US, "%+.2f", sentiment)}",
                style = MaterialTheme.typography.labelSmall,
                color = Slate500
            )
        }
    }
}
