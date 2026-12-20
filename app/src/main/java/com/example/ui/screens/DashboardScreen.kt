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
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RunStatus
import com.example.domain.GeoScoringEngine
import com.example.ui.components.AnalyticsCard
import com.example.ui.components.ComparisonBarItem
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.IntentDistributionRing
import com.example.ui.components.MetricTile
import com.example.ui.components.ProxyDisclaimerCard
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.ScoreBreakdownBars
import com.example.ui.components.ShareOfVoiceBarChart
import com.example.ui.components.StatusBadge
import com.example.ui.components.VisibilityTrendChart
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Blue600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Purple100
import com.example.ui.theme.Purple600
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600
import com.example.ui.theme.Sky100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.viewmodel.GeoDashboardData
import com.example.ui.viewmodel.HealthStatus

@Composable
fun DashboardScreen(
    data: GeoDashboardData,
    selectedRunId: String?,
    healthStatus: HealthStatus,
    isBusy: Boolean,
    onSelectRun: (String) -> Unit,
    onStartNewResearch: () -> Unit,
    onLoadSampleData: () -> Unit,
    onRunHealthCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRun = data.runs.firstOrNull { it.id == selectedRunId } ?: data.runs.firstOrNull()
    val runSignals = activeRun?.let { r -> data.signals.filter { it.runId == r.id } }.orEmpty()
    val runQuestions = activeRun?.let { r -> data.questions.filter { it.runId == r.id } }.orEmpty()
    val runCompetitors = activeRun?.let { r -> data.competitors.filter { it.runId == r.id } }.orEmpty()
    val runObservations = activeRun?.let { r -> data.observations.filter { it.runId == r.id } }.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (data.runs.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    icon = Icons.Outlined.Radar,
                    title = "Welcome to Pilgrim GEO",
                    description = "Start a live brand research run using GDELT public news coverage and Gemini AI analysis, or load clearly labeled sample data to explore all charts and CSV exports.",
                    primaryActionLabel = "New Research",
                    onPrimaryAction = onStartNewResearch,
                    secondaryActionLabel = "Load Sample Data",
                    onSecondaryAction = onLoadSampleData,
                    modifier = Modifier.testTag("empty_dashboard_card")
                )
            }
            item {
                SystemHealthCard(healthStatus, onRunHealthCheck)
            }
            item {
                ProxyDisclaimerCard(GeoScoringEngine.PROXY_DISCLAIMER)
            }
            return@LazyColumn
        }

        if (activeRun?.sampleData == true) {
            item { SampleDataBanner() }
        }

        // Top aggregate KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Visibility Proxy",
                        value = String.format(java.util.Locale.US, "%.1f", activeRun?.visibilityScore ?: 0.0),
                        caption = "out of 100",
                        icon = Icons.Outlined.Speed,
                        accentColor = Indigo600,
                        accentBg = Indigo50,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Share of Voice",
                        value = "${String.format(java.util.Locale.US, "%.1f", activeRun?.shareOfVoice ?: 0.0)}%",
                        caption = "${activeRun?.brandMentions ?: 0} brand mentions",
                        icon = Icons.Outlined.PieChart,
                        accentColor = Purple600,
                        accentBg = Purple100,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Research Runs",
                        value = data.runs.size.toString(),
                        caption = "${data.questions.size} total Qs",
                        icon = Icons.Outlined.Analytics,
                        accentColor = Blue600,
                        accentBg = Sky100,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Sources Found",
                        value = data.signals.size.toString(),
                        caption = "${runSignals.map { it.domain }.distinct().size} domains active",
                        icon = Icons.Outlined.Language,
                        accentColor = Emerald600,
                        accentBg = Emerald100,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Active Run Executive Summary
        if (activeRun != null) {
            item {
                AnalyticsCard(
                    title = activeRun.brandName,
                    subtitle = "${activeRun.industry} · ${activeRun.country.ifBlank { "Global" }}",
                    trailing = {
                        val st = RunStatus.fromWire(activeRun.status)
                        StatusBadge(
                            text = st.label.uppercase(),
                            bg = when (st) {
                                RunStatus.SAMPLE -> Amber100
                                RunStatus.FAILED -> Rose100
                                else -> Emerald100
                            },
                            fg = when (st) {
                                RunStatus.SAMPLE -> Amber600
                                RunStatus.FAILED -> Rose600
                                else -> Emerald600
                            }
                        )
                    }
                ) {
                    if (activeRun.summary.isNotBlank()) {
                        Text(
                            text = activeRun.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (activeRun.dataSourceNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeRun.dataSourceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate500
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = onStartNewResearch,
                            label = { Text("New Scan") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Insights, null, modifier = Modifier.size(16.dp))
                            }
                        )
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }

        // Visibility Trend Chart
        item {
            AnalyticsCard(
                title = "Visibility Trend Over Time",
                subtitle = "Proxy score & share of voice across recorded observations"
            ) {
                VisibilityTrendChart(observations = runObservations.ifEmpty { data.observations })
            }
        }

        // Competitor Share of Voice Comparison
        if (activeRun != null) {
            item {
                val comparisonItems = buildList {
                    add(
                        ComparisonBarItem(
                            label = activeRun.brandName,
                            valuePct = activeRun.shareOfVoice,
                            secondaryLabel = "${activeRun.brandMentions} mentions",
                            isPrimaryBrand = true
                        )
                    )
                    runCompetitors.sortedByDescending { it.shareOfVoice }.forEach { comp ->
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
                    title = "Competitor Share of Voice",
                    subtitle = "Formula: Brand Mentions ÷ (Brand + Competitor Mentions) × 100"
                ) {
                    ShareOfVoiceBarChart(items = comparisonItems)
                }
            }
        }

        // Transparent Scoring Breakdown
        if (activeRun != null) {
            item {
                val computed = GeoScoringEngine.calculate(
                    brandName = activeRun.brandName,
                    competitors = activeRun.competitors,
                    signals = runSignals
                )
                AnalyticsCard(
                    title = "Scoring Methodology Breakdown",
                    subtitle = "Weighted research proxy (${GeoScoringEngine.METHODOLOGY_VERSION})"
                ) {
                    ScoreBreakdownBars(components = computed.components)
                }
            }
        }

        // Intent Breakdown
        item {
            val intentCounts = runQuestions.groupingBy { it.searchIntent }.eachCount()
            AnalyticsCard(
                title = "Search Intent Mix",
                subtitle = "Active run questions grouped by user intent"
            ) {
                IntentDistributionRing(intentCounts = intentCounts)
            }
        }

        // Top Cited Domains
        item {
            val topDomains = runSignals
                .groupingBy { it.domain }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(6)

            AnalyticsCard(
                title = "Top Cited Domains",
                subtitle = if (activeRun?.sampleData == true) "Sample demonstration domains" else "Domains retrieved from GDELT DOC API"
            ) {
                if (topDomains.isEmpty()) {
                    Text("No external domains recorded for this run yet.", style = MaterialTheme.typography.bodySmall, color = Slate500)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        topDomains.forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${entry.key}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadge(
                                    text = "${entry.value} signal${if (entry.value == 1) "" else "s"}",
                                    bg = Indigo50,
                                    fg = Indigo600
                                )
                            }
                            if (idx < topDomains.lastIndex) {
                                HorizontalDivider(color = Slate200)
                            }
                        }
                    }
                }
            }
        }

        // Latest Research Activity
        item {
            AnalyticsCard(
                title = "Latest Research Activity",
                subtitle = "Tap any run to switch active dashboard context"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.runs.take(5).forEachIndexed { idx, run ->
                        val isSelected = run.id == activeRun?.id
                        Surface(
                            onClick = { onSelectRun(run.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) Indigo50 else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = run.brandName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${run.industry} · ${run.sourceCount} sources · ${run.questionCount} Qs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f", run.visibilityScore),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Indigo600
                                )
                            }
                        }
                    }
                }
            }
        }

        // System Health Diagnostics
        item {
            SystemHealthCard(healthStatus, onRunHealthCheck)
        }

        // Proxy Disclosure Footer
        item {
            ProxyDisclaimerCard(GeoScoringEngine.PROXY_DISCLAIMER)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SystemHealthCard(
    status: HealthStatus,
    onCheck: () -> Unit
) {
    AnalyticsCard(
        title = "Service Connectivity & Health",
        subtitle = "Live check for Firestore, GDELT DOC API, and Gemini AI Logic",
        trailing = {
            OutlinedButton(
                onClick = onCheck,
                enabled = !status.checking,
                modifier = Modifier.testTag("health_check_button")
            ) {
                if (status.checking) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Run Check")
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HealthRow("Firestore DB", status.firestore)
            HealthRow("GDELT DOC API", status.gdelt)
            HealthRow("Gemini AI Logic", status.gemini)
        }
    }
}

@Composable
private fun HealthRow(label: String, value: String) {
    val isOk = value.startsWith("Connected") || value.startsWith("Online")
    val isErr = value.startsWith("Error")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isOk) Icons.Outlined.CheckCircle else Icons.Outlined.HelpOutline,
                contentDescription = null,
                tint = when {
                    isOk -> Emerald600
                    isErr -> Rose600
                    else -> Slate500
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                isOk -> Emerald600
                isErr -> Rose600
                else -> Slate500
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
