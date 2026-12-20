package com.example.domain

import com.example.data.model.SourceSignal
import kotlin.math.roundToInt

data class ScoreComponent(
    val label: String,
    val weightPercent: Int,
    val scoreOutOf100: Double,
    val detail: String
)

data class GeoScoreResult(
    val visibilityScore: Double,
    val shareOfVoice: Double,
    val brandMentions: Int,
    val competitorMentions: Int,
    val competitorMentionBreakdown: Map<String, Int>,
    val sourceCoverageScore: Double,
    val sentimentNormalizedScore: Double,
    val avgSentimentRaw: Double,
    val sourceDiversityScore: Double,
    val uniqueDomains: Int,
    val totalSources: Int,
    val components: List<ScoreComponent>,
    val methodologyNote: String
)

object GeoScoringEngine {

    const val METHODOLOGY_VERSION = "v1.0"
    const val PROXY_DISCLAIMER =
        "Research-based visibility proxy computed from retrieved public news/web coverage and AI analysis. " +
            "It does NOT guarantee rankings or citations in ChatGPT, Gemini, Perplexity, or other AI engines."

    /**
     * Exact Share of Voice formula requested:
     * Brand mentions / (Brand mentions + Competitor mentions) * 100
     */
    fun calculateShareOfVoice(brandMentions: Int, competitorMentions: Int): Double {
        val total = brandMentions + competitorMentions
        if (total <= 0) return 0.0
        return ((brandMentions.toDouble() / total.toDouble()) * 100.0).roundTo1()
    }

    fun calculate(
        brandName: String,
        competitors: List<String>,
        signals: List<SourceSignal>
    ): GeoScoreResult {
        val totalSources = signals.size
        val uniqueDomains = signals.map { it.domain.lowercase().trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .size

        val brandMentions = signals.count { it.brandMentioned }
        val compBreakdown = mutableMapOf<String, Int>()
        competitors.forEach { comp ->
            if (comp.isNotBlank()) compBreakdown[comp] = 0
        }

        signals.forEach { signal ->
            signal.mentionedCompetitors.forEach { comp ->
                val canonical = competitors.firstOrNull { it.equals(comp, ignoreCase = true) } ?: comp
                compBreakdown[canonical] = (compBreakdown[canonical] ?: 0) + 1
            }
        }
        val competitorMentions = compBreakdown.values.sum()

        // 1. Share of Voice (35% weight)
        val shareOfVoice = calculateShareOfVoice(brandMentions, competitorMentions)

        // 2. Mention Frequency Score (20% weight) — normalized against a 15-source benchmark window
        val brandMentionRate = if (totalSources > 0) {
            (brandMentions.toDouble() / totalSources.toDouble()) * 100.0
        } else 0.0
        val mentionFrequencyScore = brandMentionRate.coerceIn(0.0, 100.0).roundTo1()

        // 3. Relevant Source Coverage Score (20% weight) — mean relevance across retrieved signals
        val avgRelevance = if (totalSources > 0) {
            signals.map { it.relevanceScore.coerceIn(0.0, 100.0) }.average()
        } else 0.0
        val sourceCoverageScore = avgRelevance.coerceIn(0.0, 100.0).roundTo1()

        // 4. Sentiment Score (15% weight) — maps -1.0..1.0 to 0..100
        val brandOrRelevantSignals = signals.filter { it.brandMentioned }.ifEmpty { signals }
        val avgSentimentRaw = if (brandOrRelevantSignals.isNotEmpty()) {
            brandOrRelevantSignals.map { it.sentimentScore.coerceIn(-1.0, 1.0) }.average()
        } else 0.0
        val sentimentNormalizedScore = (((avgSentimentRaw + 1.0) / 2.0) * 100.0).coerceIn(0.0, 100.0).roundTo1()

        // 5. Source Diversity Score (10% weight) — ratio of unique domains to retrieved sources
        val sourceDiversityScore = if (totalSources > 0) {
            ((uniqueDomains.toDouble() / totalSources.toDouble()) * 100.0).coerceIn(0.0, 100.0).roundTo1()
        } else 0.0

        val weightedTotal =
            (shareOfVoice * 0.35) +
                (mentionFrequencyScore * 0.20) +
                (sourceCoverageScore * 0.20) +
                (sentimentNormalizedScore * 0.15) +
                (sourceDiversityScore * 0.10)

        val finalScore = weightedTotal.coerceIn(0.0, 100.0).roundTo1()

        val components = listOf(
            ScoreComponent(
                label = "Share of Voice",
                weightPercent = 35,
                scoreOutOf100 = shareOfVoice,
                detail = "$brandMentions brand vs $competitorMentions competitor mentions"
            ),
            ScoreComponent(
                label = "Mention Frequency",
                weightPercent = 20,
                scoreOutOf100 = mentionFrequencyScore,
                detail = "$brandMentions of $totalSources signals mention $brandName"
            ),
            ScoreComponent(
                label = "Source Relevance",
                weightPercent = 20,
                scoreOutOf100 = sourceCoverageScore,
                detail = "Mean topical relevance across $totalSources sources"
            ),
            ScoreComponent(
                label = "Sentiment Index",
                weightPercent = 15,
                scoreOutOf100 = sentimentNormalizedScore,
                detail = "Average polarity ${String.format(java.util.Locale.US, "%+.2f", avgSentimentRaw)} (-1 to +1)"
            ),
            ScoreComponent(
                label = "Source Diversity",
                weightPercent = 10,
                scoreOutOf100 = sourceDiversityScore,
                detail = "$uniqueDomains unique domains out of $totalSources signals"
            )
        )

        return GeoScoreResult(
            visibilityScore = finalScore,
            shareOfVoice = shareOfVoice,
            brandMentions = brandMentions,
            competitorMentions = competitorMentions,
            competitorMentionBreakdown = compBreakdown,
            sourceCoverageScore = sourceCoverageScore,
            sentimentNormalizedScore = sentimentNormalizedScore,
            avgSentimentRaw = ((avgSentimentRaw * 100.0).roundToInt() / 100.0),
            sourceDiversityScore = sourceDiversityScore,
            uniqueDomains = uniqueDomains,
            totalSources = totalSources,
            components = components,
            methodologyNote = PROXY_DISCLAIMER
        )
    }

    private fun Double.roundTo1(): Double = (this * 10.0).roundToInt() / 10.0
}
