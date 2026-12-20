package com.example.domain

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.BrandProfile
import com.example.data.model.CompetitorProfile
import com.example.data.model.ContentDraft
import com.example.data.model.DraftType
import com.example.data.model.ResearchQuestion
import com.example.data.model.ResearchRun
import com.example.data.model.SourceSignal
import java.io.File

data class ExportedReportSpec(
    val fileName: String,
    val title: String,
    val description: String,
    val mimeType: String,
    val content: String,
    val rowCountLabel: String
)

object ReportExporter {

    fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun buildQuestionsCsv(questions: List<ResearchQuestion>): String {
        val sb = StringBuilder()
        sb.appendLine("question_id,run_id,question_text,search_intent,topic_category,target_brand,competitors,status,evidence_count,evidence_summary,sample_data")
        questions.forEach { q ->
            sb.appendLine(
                listOf(
                    q.id,
                    q.runId,
                    q.questionText,
                    q.searchIntent,
                    q.topicCategory,
                    q.targetBrand,
                    q.competitorRefs.joinToString("; "),
                    q.status,
                    q.evidenceCount.toString(),
                    q.evidenceSummary,
                    q.sampleData.toString()
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun buildShareOfVoiceCsv(
        brands: List<BrandProfile>,
        competitors: List<CompetitorProfile>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("entity_type,name,run_id,mentions,share_of_voice_pct,source_coverage,sentiment_score,strongest_topics,content_opportunities,sample_data")
        brands.forEach { b ->
            sb.appendLine(
                listOf(
                    "brand",
                    b.name,
                    b.runId,
                    b.mentionCount.toString(),
                    String.format(java.util.Locale.US, "%.1f", b.shareOfVoice),
                    b.sourceCoverage.toString(),
                    String.format(java.util.Locale.US, "%.2f", b.sentimentScore),
                    b.strongestTopics.joinToString("; "),
                    "",
                    b.sampleData.toString()
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        competitors.forEach { c ->
            sb.appendLine(
                listOf(
                    "competitor",
                    c.name,
                    c.runId,
                    c.mentionCount.toString(),
                    String.format(java.util.Locale.US, "%.1f", c.shareOfVoice),
                    c.sourceCoverage.toString(),
                    String.format(java.util.Locale.US, "%.2f", c.sentimentScore),
                    c.strongestTopics.joinToString("; "),
                    c.contentOpportunities.joinToString("; "),
                    c.sampleData.toString()
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun buildResearchResultsCsv(
        run: ResearchRun?,
        signals: List<SourceSignal>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("run_id,brand_name,industry,visibility_proxy_score,share_of_voice_pct,signal_title,domain,url,published_at,provider,brand_mentioned,mentioned_competitors,relevance_score,sentiment,sentiment_score,sample_data")
        if (signals.isEmpty() && run != null) {
            sb.appendLine(
                listOf(
                    run.id, run.brandName, run.industry,
                    String.format(java.util.Locale.US, "%.1f", run.visibilityScore),
                    String.format(java.util.Locale.US, "%.1f", run.shareOfVoice),
                    "", "", "", "", "", "", "", "", "", "", run.sampleData.toString()
                ).joinToString(",") { escapeCsv(it) }
            )
        } else {
            signals.forEach { s ->
                sb.appendLine(
                    listOf(
                        s.runId,
                        run?.brandName.orEmpty(),
                        run?.industry.orEmpty(),
                        run?.let { String.format(java.util.Locale.US, "%.1f", it.visibilityScore) }.orEmpty(),
                        run?.let { String.format(java.util.Locale.US, "%.1f", it.shareOfVoice) }.orEmpty(),
                        s.title,
                        s.domain,
                        s.url,
                        s.publishedAt,
                        s.provider,
                        s.brandMentioned.toString(),
                        s.mentionedCompetitors.joinToString("; "),
                        String.format(java.util.Locale.US, "%.1f", s.relevanceScore),
                        s.sentiment,
                        String.format(java.util.Locale.US, "%.2f", s.sentimentScore),
                        s.sampleData.toString()
                    ).joinToString(",") { escapeCsv(it) }
                )
            }
        }
        return sb.toString()
    }

    fun buildDraftMarkdown(draft: ContentDraft?): String {
        if (draft == null) {
            return "# Draft Not Generated Yet\n\nGenerate content recommendations in the Content Studio to populate this file.\n"
        }
        return buildString {
            appendLine("# ${draft.title}")
            appendLine()
            appendLine("> **Disclosure:** ${draft.aiDisclosure}")
            if (draft.sampleData) {
                appendLine("> **Sample Data:** This draft is demonstration data.")
            }
            appendLine()
            appendLine("- **Type:** ${DraftType.fromWire(draft.draftType).label}")
            appendLine("- **Target Keyword:** ${draft.targetKeyword}")
            appendLine("- **Search Intent:** ${draft.searchIntent}")
            appendLine()
            if (draft.outline.isNotEmpty()) {
                appendLine("## Outline")
                draft.outline.forEachIndexed { idx, item ->
                    appendLine("${idx + 1}. $item")
                }
                appendLine()
            }
            appendLine(draft.bodyMarkdown.trim())
            appendLine()
            if (draft.recommendedSourceUrls.isNotEmpty()) {
                appendLine("## Retrieved Reference Sources")
                draft.recommendedSourceUrls.forEach { url ->
                    appendLine("- $url")
                }
            }
        }
    }

    fun buildAllReports(
        activeRun: ResearchRun?,
        brands: List<BrandProfile>,
        competitors: List<CompetitorProfile>,
        questions: List<ResearchQuestion>,
        signals: List<SourceSignal>,
        drafts: List<ContentDraft>
    ): List<ExportedReportSpec> {
        val d1 = drafts.firstOrNull { it.draftType == DraftType.SEO_GEO_ARTICLE.wire }
        val d2 = drafts.firstOrNull { it.draftType == DraftType.FAQ.wire }
        val d3 = drafts.firstOrNull { it.draftType == DraftType.AUTHORITATIVE_GUIDE.wire }

        return listOf(
            ExportedReportSpec(
                fileName = "questions.csv",
                title = "Research Questions",
                description = "Intent-grouped questions, status, competitors, and evidence summaries.",
                mimeType = "text/csv",
                content = buildQuestionsCsv(questions),
                rowCountLabel = "${questions.size} rows"
            ),
            ExportedReportSpec(
                fileName = "share_of_voice.csv",
                title = "Share of Voice",
                description = "Brand vs competitor mentions, share of voice %, coverage, and sentiment.",
                mimeType = "text/csv",
                content = buildShareOfVoiceCsv(brands, competitors),
                rowCountLabel = "${brands.size + competitors.size} entities"
            ),
            ExportedReportSpec(
                fileName = "research_results.csv",
                title = "Research Results & Signals",
                description = "Normalized external source signals, domains, relevance, and proxy scores.",
                mimeType = "text/csv",
                content = buildResearchResultsCsv(activeRun, signals),
                rowCountLabel = "${signals.size} signals"
            ),
            ExportedReportSpec(
                fileName = "content_draft_1.md",
                title = "Draft 1: SEO/GEO Article",
                description = d1?.title ?: "Not generated yet — visit Content Studio.",
                mimeType = "text/markdown",
                content = buildDraftMarkdown(d1),
                rowCountLabel = if (d1 != null) "${d1.bodyMarkdown.length} chars" else "Pending"
            ),
            ExportedReportSpec(
                fileName = "content_draft_2.md",
                title = "Draft 2: FAQ Content",
                description = d2?.title ?: "Not generated yet — visit Content Studio.",
                mimeType = "text/markdown",
                content = buildDraftMarkdown(d2),
                rowCountLabel = if (d2 != null) "${d2.bodyMarkdown.length} chars" else "Pending"
            ),
            ExportedReportSpec(
                fileName = "content_draft_3.md",
                title = "Draft 3: Authoritative Guide",
                description = d3?.title ?: "Not generated yet — visit Content Studio.",
                mimeType = "text/markdown",
                content = buildDraftMarkdown(d3),
                rowCountLabel = if (d3 != null) "${d3.bodyMarkdown.length} chars" else "Pending"
            )
        )
    }

    fun shareReportFile(context: Context, spec: ExportedReportSpec): Result<Unit> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, spec.fileName)
        file.writeText(spec.content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = spec.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Pilgrim GEO Report: ${spec.fileName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Export ${spec.fileName}")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
