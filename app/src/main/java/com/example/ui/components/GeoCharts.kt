package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VisibilityObservation
import com.example.domain.ScoreComponent
import com.example.ui.theme.Blue600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Purple500
import com.example.ui.theme.Sky400
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600

@Composable
fun VisibilityTrendChart(
    observations: List<VisibilityObservation>,
    modifier: Modifier = Modifier
) {
    if (observations.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Run brand research to populate visibility trend.",
                style = MaterialTheme.typography.bodySmall,
                color = Slate500
            )
        }
        return
    }

    val points = observations.takeLast(8)
    val visColor = Indigo600
    val sovColor = Sky400

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = visColor, label = "Visibility Proxy")
            LegendDot(color = sovColor, label = "Share of Voice %")
        }
        Spacer(modifier = Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .semantics {
                    contentDescription = "Visibility trend chart across ${points.size} observations"
                }
        ) {
            val leftPad = 8.dp.toPx()
            val rightPad = 8.dp.toPx()
            val topPad = 12.dp.toPx()
            val bottomPad = 12.dp.toPx()
            val w = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val h = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // Horizontal guide lines (0, 25, 50, 75, 100)
            for (i in 0..4) {
                val y = topPad + (h / 4f) * i
                drawLine(
                    color = Slate200,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            fun xFor(index: Int): Float =
                if (points.size == 1) leftPad + w / 2f
                else leftPad + (index.toFloat() / (points.size - 1).toFloat()) * w

            fun yFor(value: Double): Float {
                val clamped = value.coerceIn(0.0, 100.0).toFloat()
                return topPad + h - (clamped / 100f) * h
            }

            if (points.size >= 2) {
                val visPath = Path()
                val fillPath = Path()
                val sovPath = Path()

                points.forEachIndexed { idx, obs ->
                    val x = xFor(idx)
                    val yVis = yFor(obs.visibilityScore)
                    val ySov = yFor(obs.shareOfVoice)
                    if (idx == 0) {
                        visPath.moveTo(x, yVis)
                        fillPath.moveTo(x, topPad + h)
                        fillPath.lineTo(x, yVis)
                        sovPath.moveTo(x, ySov)
                    } else {
                        visPath.lineTo(x, yVis)
                        fillPath.lineTo(x, yVis)
                        sovPath.lineTo(x, ySov)
                    }
                }
                fillPath.lineTo(xFor(points.lastIndex), topPad + h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(visColor.copy(alpha = 0.22f), Color.Transparent),
                        startY = topPad,
                        endY = topPad + h
                    )
                )
                drawPath(
                    path = sovPath,
                    color = sovColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = visPath,
                    color = visColor,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            points.forEachIndexed { idx, obs ->
                val x = xFor(idx)
                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = Offset(x, yFor(obs.visibilityScore))
                )
                drawCircle(
                    color = visColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(x, yFor(obs.visibilityScore))
                )
                drawCircle(
                    color = sovColor,
                    radius = 3.dp.toPx(),
                    center = Offset(x, yFor(obs.shareOfVoice))
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { obs ->
                Text(
                    text = obs.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class ComparisonBarItem(
    val label: String,
    val valuePct: Double,
    val secondaryLabel: String,
    val isPrimaryBrand: Boolean = false
)

@Composable
fun ShareOfVoiceBarChart(
    items: List<ComparisonBarItem>,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) {
        Text(
            text = "No brand/competitor mention data yet.",
            style = MaterialTheme.typography.bodySmall,
            color = Slate500
        )
        return
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val palette = listOf(Purple500, Blue600, Emerald500, Slate400)
        items.forEachIndexed { idx, item ->
            val barColor = if (item.isPrimaryBrand) Indigo600 else palette[idx % palette.size]
            val fraction = (item.valuePct / 100.0).coerceIn(0.0, 1.0).toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (item.isPrimaryBrand) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${String.format(java.util.Locale.US, "%.1f", item.valuePct)}% · ${item.secondaryLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isPrimaryBrand) Indigo600 else Slate600
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceAtLeast(if (item.valuePct > 0) 0.03f else 0f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreBreakdownBars(
    components: List<ScoreComponent>,
    modifier: Modifier = Modifier
) {
    val barColors = listOf(Indigo600, Blue600, Purple500, Emerald500, Sky400)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        components.forEachIndexed { idx, c ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${c.label} (${c.weightPercent}%)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${String.format(java.util.Locale.US, "%.1f", c.scoreOutOf100)}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = barColors[idx % barColors.size]
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((c.scoreOutOf100 / 100.0).coerceIn(0.0, 1.0).toFloat())
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColors[idx % barColors.size])
                    )
                }
                Text(
                    text = c.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
            }
        }
    }
}

@Composable
fun IntentDistributionRing(
    intentCounts: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val total = intentCounts.values.sum()
    if (total == 0) {
        Text(
            text = "No questions analyzed yet.",
            style = MaterialTheme.typography.bodySmall,
            color = Slate500
        )
        return
    }
    val colors = mapOf(
        "informational" to Indigo500,
        "commercial" to Blue600,
        "comparison" to Purple500,
        "transactional" to Emerald500,
        "navigational" to Sky400
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
            Canvas(
                modifier = Modifier
                    .size(104.dp)
                    .semantics { contentDescription = "Search intent distribution chart for $total questions" }
            ) {
                var startAngle = -90f
                val strokeWidth = 14.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                intentCounts.entries.forEach { (intent, count) ->
                    val sweep = (count.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = colors[intent] ?: Slate400,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = total.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Qs",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            intentCounts.entries.sortedByDescending { it.value }.forEach { (intent, count) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(
                        color = colors[intent] ?: Slate400,
                        label = intent.replaceFirstChar { it.uppercase() }
                    )
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate600,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
