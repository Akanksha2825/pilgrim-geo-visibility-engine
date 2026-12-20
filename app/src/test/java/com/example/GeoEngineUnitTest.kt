package com.example

import com.example.data.model.BrandProfile
import com.example.data.model.CompetitorProfile
import com.example.data.model.ContentDraft
import com.example.data.model.DraftType
import com.example.data.model.ResearchQuestion
import com.example.data.model.ResearchRun
import com.example.data.model.SourceSignal
import com.example.data.remote.GdeltArticle
import com.example.data.remote.GdeltEvidenceProvider
import com.example.domain.GeoScoringEngine
import com.example.domain.ReportExporter
import com.example.domain.SampleDataFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoEngineUnitTest {

    @Test
    fun shareOfVoice_usesExactFormulaAndHandlesZero() {
        assertEquals(0.0, GeoScoringEngine.calculateShareOfVoice(0, 0), 0.01)
        assertEquals(100.0, GeoScoringEngine.calculateShareOfVoice(5, 0), 0.01)
        assertEquals(40.0, GeoScoringEngine.calculateShareOfVoice(4, 6), 0.01)
        assertEquals(52.4, GeoScoringEngine.calculateShareOfVoice(11, 10), 0.01)
    }

    @Test
    fun scoringEngine_computesTransparentBoundedComponents() {
        val signals = listOf(
            SourceSignal(
                title = "Pilgrim launches retinol", url = "https://a.com/1", domain = "a.com",
                brandMentioned = true, mentionedCompetitors = listOf("Minimalist"),
                relevanceScore = 90.0, sentimentScore = 0.6
            ),
            SourceSignal(
                title = "Pilgrim haircare growth", url = "https://b.com/2", domain = "b.com",
                brandMentioned = true, mentionedCompetitors = emptyList(),
                relevanceScore = 80.0, sentimentScore = 0.4
            ),
            SourceSignal(
                title = "Minimalist vs Dot & Key", url = "https://c.com/3", domain = "c.com",
                brandMentioned = false, mentionedCompetitors = listOf("Minimalist", "Dot & Key"),
                relevanceScore = 70.0, sentimentScore = 0.0
            )
        )

        val result = GeoScoringEngine.calculate("Pilgrim", listOf("Minimalist", "Dot & Key"), signals)
        assertEquals(2, result.brandMentions)
        assertEquals(3, result.competitorMentions)
        assertEquals(40.0, result.shareOfVoice, 0.1)
        assertEquals(3, result.uniqueDomains)
        assertEquals(100.0, result.sourceDiversityScore, 0.1)
        assertEquals(5, result.components.size)
        assertEquals(100, result.components.sumOf { it.weightPercent })
        assertTrue(result.visibilityScore in 0.0..100.0)
    }

    @Test
    fun gdeltNormalization_deduplicatesUrlsAndTitlesAndFormatsDate() {
        val raw = listOf(
            GdeltArticle(
                url = "https://www.Example.com/news/1#frag",
                title = "  Pilgrim  Skincare   Report ",
                seenDate = "20261215T091500Z",
                domain = "www.example.com",
                language = "English",
                sourceCountry = "India"
            ),
            GdeltArticle(
                url = "https://www.example.com/news/1/",
                title = "Pilgrim Skincare Report",
                seenDate = "20261215T091500Z",
                domain = "www.example.com"
            ),
            GdeltArticle(
                url = "invalid-url",
                title = "Should be skipped"
            )
        )

        val normalized = GdeltEvidenceProvider.normalizeAndDeduplicate(raw)
        assertEquals(1, normalized.size)
        assertEquals("example.com", normalized[0].domain)
        assertEquals("2026-12-15", normalized[0].publishedAt)
        assertEquals("Pilgrim Skincare Report", normalized[0].title)
    }

    @Test
    fun reportExporter_escapesCsvAndBuildsAllSixFiles() {
        assertEquals("\"hello, \"\"world\"\"\"", ReportExporter.escapeCsv("hello, \"world\""))

        val run = ResearchRun(
            id = "r1", brandName = "Pilgrim", industry = "Skincare",
            visibilityScore = 62.5, shareOfVoice = 50.0, sampleData = false
        )
        val brand = BrandProfile(runId = "r1", name = "Pilgrim", mentionCount = 4, shareOfVoice = 50.0, sourceCoverage = 3, sentimentScore = 0.4)
        val comp = CompetitorProfile(runId = "r1", name = "Minimalist", mentionCount = 4, shareOfVoice = 50.0, sourceCoverage = 3, sentimentScore = 0.2)
        val q = ResearchQuestion(id = "q1", runId = "r1", questionText = "Is Pilgrim \"clean\" beauty, really?", searchIntent = "informational", topicCategory = "Trust", targetBrand = "Pilgrim", status = "analyzed", evidenceCount = 2)
        val sig = SourceSignal(runId = "r1", title = "Article 1", domain = "example.com", url = "https://example.com/1", provider = "gdelt", brandMentioned = true, relevanceScore = 80.0, sentiment = "positive", sentimentScore = 0.5)
        val draft1 = ContentDraft(runId = "r1", draftType = DraftType.SEO_GEO_ARTICLE.wire, title = "SEO Guide", targetKeyword = "retinol", searchIntent = "informational", bodyMarkdown = "# Guide")

        val reports = ReportExporter.buildAllReports(run, listOf(brand), listOf(comp), listOf(q), listOf(sig), listOf(draft1))
        assertEquals(
            listOf(
                "questions.csv",
                "share_of_voice.csv",
                "research_results.csv",
                "content_draft_1.md",
                "content_draft_2.md",
                "content_draft_3.md"
            ),
            reports.map { it.fileName }
        )
        assertTrue(reports[0].content.contains("\"Is Pilgrim \"\"clean\"\" beauty, really?\""))
        assertTrue(reports[1].content.contains("Pilgrim"))
        assertTrue(reports[2].content.contains("https://example.com/1"))
        assertTrue(reports[3].content.contains("# SEO Guide"))
    }

    @Test
    fun sampleDataFactory_explicitlyLabelsAllRecordsAsSample() {
        val bundle = SampleDataFactory.buildPilgrimDemo("demo_run_1", "uid_1")
        assertTrue(bundle.run.sampleData)
        assertTrue(bundle.brand.sampleData)
        assertTrue(bundle.competitors.all { it.sampleData })
        assertTrue(bundle.questions.all { it.sampleData })
        assertTrue(bundle.signals.all { it.sampleData && it.provider == "sample_demo" })
        assertTrue(bundle.observations.all { it.sampleData })
        assertTrue(bundle.drafts.all { it.sampleData })
        assertEquals(3, bundle.drafts.size)
    }
}
