package com.example.domain

import com.example.data.model.BrandProfile
import com.example.data.model.CompetitorProfile
import com.example.data.model.ContentDraft
import com.example.data.model.DraftType
import com.example.data.model.QuestionStatus
import com.example.data.model.ResearchQuestion
import com.example.data.model.ResearchRun
import com.example.data.model.RunStatus
import com.example.data.model.SearchIntent
import com.example.data.model.SignalSentiment
import com.example.data.model.SourceSignal
import com.example.data.model.VisibilityObservation

data class SampleDatasetBundle(
    val run: ResearchRun,
    val brand: BrandProfile,
    val competitors: List<CompetitorProfile>,
    val questions: List<ResearchQuestion>,
    val signals: List<SourceSignal>,
    val observations: List<VisibilityObservation>,
    val drafts: List<ContentDraft>
)

/**
 * Generates an explicitly labeled demonstration bundle (sampleData = true, provider = "sample_demo")
 * so reviewers can explore charts, tables, and CSV exports before running a live GDELT/Gemini scan.
 * Never fabricates external URLs as live citations.
 */
object SampleDataFactory {

    fun buildPilgrimDemo(runId: String, uid: String): SampleDatasetBundle {
        val sampleUrlBase = "https://demo.example.invalid/sample-evidence"
        val signals = listOf(
            SourceSignal(
                userId = uid, runId = runId,
                title = "[SAMPLE] Indian D2C Skincare Market Momentum & Korean Beauty Demand",
                url = "$sampleUrlBase/1", domain = "demo-beauty-digest.invalid",
                publishedAt = "2026-12-12", provider = "sample_demo",
                language = "English", sourceCountry = "India",
                brandMentioned = true, mentionedCompetitors = listOf("Minimalist"),
                relevanceScore = 88.0, sentiment = SignalSentiment.POSITIVE.wire, sentimentScore = 0.65,
                analysisNote = "Sample demonstration signal highlighting ingredient-led brand positioning.",
                sampleData = true
            ),
            SourceSignal(
                userId = uid, runId = runId,
                title = "[SAMPLE] Comparing Active Serum Brands for Sensitive Skin in India",
                url = "$sampleUrlBase/2", domain = "demo-derm-review.invalid",
                publishedAt = "2026-12-10", provider = "sample_demo",
                language = "English", sourceCountry = "India",
                brandMentioned = true, mentionedCompetitors = listOf("Minimalist", "Dot & Key"),
                relevanceScore = 92.0, sentiment = SignalSentiment.POSITIVE.wire, sentimentScore = 0.50,
                analysisNote = "Sample comparison signal referencing three competing brands.",
                sampleData = true
            ),
            SourceSignal(
                userId = uid, runId = runId,
                title = "[SAMPLE] Niacinamide & Retinol Formulation Transparency Report",
                url = "$sampleUrlBase/3", domain = "demo-clinical-notes.invalid",
                publishedAt = "2026-12-08", provider = "sample_demo",
                language = "English", sourceCountry = "India",
                brandMentioned = false, mentionedCompetitors = listOf("Minimalist"),
                relevanceScore = 81.0, sentiment = SignalSentiment.NEUTRAL.wire, sentimentScore = 0.15,
                analysisNote = "Sample gap signal: competitor cited without target brand mention.",
                sampleData = true
            ),
            SourceSignal(
                userId = uid, runId = runId,
                title = "[SAMPLE] Scalp Care & Rosemary Hair Serum Trends Among Gen Z",
                url = "$sampleUrlBase/4", domain = "demo-lifestyle-wire.invalid",
                publishedAt = "2026-12-06", provider = "sample_demo",
                language = "English", sourceCountry = "India",
                brandMentioned = true, mentionedCompetitors = listOf("Dot & Key"),
                relevanceScore = 85.0, sentiment = SignalSentiment.POSITIVE.wire, sentimentScore = 0.55,
                analysisNote = "Sample category signal showing strong haircare recall.",
                sampleData = true
            ),
            SourceSignal(
                userId = uid, runId = runId,
                title = "[SAMPLE] Affordability & Clean Beauty Packaging Benchmark",
                url = "$sampleUrlBase/5", domain = "demo-retail-pulse.invalid",
                publishedAt = "2026-12-03", provider = "sample_demo",
                language = "English", sourceCountry = "India",
                brandMentioned = true, mentionedCompetitors = listOf("Derma Co"),
                relevanceScore = 76.0, sentiment = SignalSentiment.NEUTRAL.wire, sentimentScore = 0.10,
                analysisNote = "Sample retail signal evaluating price-value perception.",
                sampleData = true
            ),
            SourceSignal(
                userId = uid, runId = runId,
                title = "[SAMPLE] Sunscreen SPF Testing Debates in Consumer Beauty Forums",
                url = "$sampleUrlBase/6", domain = "demo-consumer-watch.invalid",
                publishedAt = "2026-11-29", provider = "sample_demo",
                language = "English", sourceCountry = "India",
                brandMentioned = false, mentionedCompetitors = listOf("Derma Co", "Dot & Key"),
                relevanceScore = 79.0, sentiment = SignalSentiment.NEGATIVE.wire, sentimentScore = -0.25,
                analysisNote = "Sample opportunity to publish lab-testing documentation.",
                sampleData = true
            )
        )

        val compNames = listOf("Minimalist", "Dot & Key", "Derma Co")
        val score = GeoScoringEngine.calculate("Pilgrim (Sample)", compNames, signals)

        val run = ResearchRun(
            userId = uid,
            brandName = "Pilgrim (Sample)",
            websiteUrl = "https://discoverpilgrim.com",
            industry = "Skincare & Beauty",
            targetMarket = "Gen Z & Millennials",
            country = "India",
            competitors = compNames,
            targetKeywords = listOf("korean skincare india", "redensyl hair serum", "retinol serum", "niacinamide"),
            customQuestions = listOf("Is Pilgrim redensyl serum effective?"),
            status = RunStatus.SAMPLE.wire,
            summary = "DEMONSTRATION DATA: Illustrative research run showing how GDELT signals, Gemini intent clustering, and the GEO visibility proxy score work together. Replace with a live run to query real external articles.",
            visibilityScore = score.visibilityScore,
            shareOfVoice = score.shareOfVoice,
            brandMentions = score.brandMentions.toLong(),
            competitorMentions = score.competitorMentions.toLong(),
            sourceCount = signals.size.toLong(),
            questionCount = 6L,
            avgSentimentScore = score.avgSentimentRaw,
            sourceDiversityScore = score.sourceDiversityScore,
            contentGaps = listOf(
                "Lab-backed SPF testing transparency pages",
                "Head-to-head ingredient concentration comparison tables",
                "Structured FAQ schema for sensitive-skin layering"
            ),
            geoRecommendations = listOf(
                "Publish concise ingredient efficacy FAQs with verifiable study references",
                "Add comparison guides for Redensyl & Retinol percentages vs alternatives",
                "Expand authoritative dermatologist-reviewed explainer content"
            ),
            sampleData = true,
            dataSourceNote = "DEMO DATA ONLY: Synthetic placeholder records labeled sample_demo for interface inspection."
        )

        val brand = BrandProfile(
            userId = uid, runId = runId,
            name = "Pilgrim (Sample)",
            websiteUrl = "https://discoverpilgrim.com",
            industry = "Skincare & Beauty",
            targetMarket = "Gen Z & Millennials",
            country = "India",
            mentionCount = score.brandMentions.toLong(),
            shareOfVoice = score.shareOfVoice,
            sourceCoverage = 4L,
            sentimentScore = score.avgSentimentRaw,
            strongestTopics = listOf("Korean beauty", "Hair growth serums", "Affordable luxury"),
            sampleData = true
        )

        val totalMentions = (score.brandMentions + score.competitorMentions).coerceAtLeast(1)
        val competitors = listOf(
            CompetitorProfile(
                userId = uid, runId = runId, name = "Minimalist",
                mentionCount = (score.competitorMentionBreakdown["Minimalist"] ?: 0).toLong(),
                shareOfVoice = ((score.competitorMentionBreakdown["Minimalist"] ?: 0) * 100.0) / totalMentions,
                sourceCoverage = 3L, sentimentScore = 0.43,
                strongestTopics = listOf("Ingredient transparency", "Active percentages"),
                contentOpportunities = listOf("Highlight global sourcing stories alongside active %"),
                sampleData = true
            ),
            CompetitorProfile(
                userId = uid, runId = runId, name = "Dot & Key",
                mentionCount = (score.competitorMentionBreakdown["Dot & Key"] ?: 0).toLong(),
                shareOfVoice = ((score.competitorMentionBreakdown["Dot & Key"] ?: 0) * 100.0) / totalMentions,
                sourceCoverage = 3L, sentimentScore = 0.27,
                strongestTopics = listOf("Sunscreen textures", "Barrier repair"),
                contentOpportunities = listOf("Publish climate-tested SPF performance guides"),
                sampleData = true
            ),
            CompetitorProfile(
                userId = uid, runId = runId, name = "Derma Co",
                mentionCount = (score.competitorMentionBreakdown["Derma Co"] ?: 0).toLong(),
                shareOfVoice = ((score.competitorMentionBreakdown["Derma Co"] ?: 0) * 100.0) / totalMentions,
                sourceCoverage = 2L, sentimentScore = -0.07,
                strongestTopics = listOf("Dermatologist-led claims", "Acne care"),
                contentOpportunities = listOf("Offer clear clinical test summaries for consumer trust"),
                sampleData = true
            )
        )

        val questions = listOf(
            ResearchQuestion(
                userId = uid, runId = runId,
                questionText = "Is Pilgrim Redensyl hair serum backed by clinical evidence?",
                searchIntent = SearchIntent.INFORMATIONAL.wire,
                topicCategory = "Haircare Efficacy",
                targetBrand = "Pilgrim (Sample)",
                competitorRefs = listOf("Minimalist"),
                status = QuestionStatus.ANALYZED.wire,
                evidenceSummary = "SAMPLE: Referenced in haircare trend coverage; opportunity for stronger clinical explainer.",
                evidenceCount = 1L, sampleData = true
            ),
            ResearchQuestion(
                userId = uid, runId = runId,
                questionText = "Pilgrim vs Minimalist: which retinol serum is better for beginners?",
                searchIntent = SearchIntent.COMPARISON.wire,
                topicCategory = "Product Comparison",
                targetBrand = "Pilgrim (Sample)",
                competitorRefs = listOf("Minimalist"),
                status = QuestionStatus.GAP_IDENTIFIED.wire,
                evidenceSummary = "SAMPLE: High comparison intent; needs clear concentration breakdown table.",
                evidenceCount = 2L, sampleData = true
            ),
            ResearchQuestion(
                userId = uid, runId = runId,
                questionText = "What are the best affordable Korean skincare routines in India?",
                searchIntent = SearchIntent.COMMERCIAL.wire,
                topicCategory = "Category Discovery",
                targetBrand = "Pilgrim (Sample)",
                competitorRefs = listOf("Dot & Key"),
                status = QuestionStatus.ANALYZED.wire,
                evidenceSummary = "SAMPLE: Strong brand association with Korean skincare positioning.",
                evidenceCount = 2L, sampleData = true
            ),
            ResearchQuestion(
                userId = uid, runId = runId,
                questionText = "Which Indian sunscreen has verified SPF lab testing reports?",
                searchIntent = SearchIntent.INFORMATIONAL.wire,
                topicCategory = "Trust & Compliance",
                targetBrand = "Pilgrim (Sample)",
                competitorRefs = listOf("Derma Co", "Dot & Key"),
                status = QuestionStatus.GAP_IDENTIFIED.wire,
                evidenceSummary = "SAMPLE: Target brand absent in consumer SPF debate signal.",
                evidenceCount = 1L, sampleData = true
            ),
            ResearchQuestion(
                userId = uid, runId = runId,
                questionText = "Where to buy authentic Pilgrim skincare kits with routine guides?",
                searchIntent = SearchIntent.TRANSACTIONAL.wire,
                topicCategory = "Purchase Journey",
                targetBrand = "Pilgrim (Sample)",
                competitorRefs = emptyList(),
                status = QuestionStatus.PENDING.wire,
                evidenceSummary = "SAMPLE: Transactional query for official store & bundling.",
                evidenceCount = 0L, sampleData = true
            ),
            ResearchQuestion(
                userId = uid, runId = runId,
                questionText = "How do you layer niacinamide and retinol safely for humid climates?",
                searchIntent = SearchIntent.INFORMATIONAL.wire,
                topicCategory = "Education & How-To",
                targetBrand = "Pilgrim (Sample)",
                competitorRefs = listOf("Minimalist"),
                status = QuestionStatus.ANALYZED.wire,
                evidenceSummary = "SAMPLE: Educational authority opportunity for structured FAQ markup.",
                evidenceCount = 1L, sampleData = true
            )
        )

        val observations = listOf(
            VisibilityObservation(
                userId = uid, runId = runId, label = "W1 (Sample)", brandName = "Pilgrim (Sample)",
                visibilityScore = (score.visibilityScore - 9.2).coerceAtLeast(10.0),
                shareOfVoice = (score.shareOfVoice - 8.0).coerceAtLeast(5.0),
                brandMentions = 2L, competitorMentions = 6L, sourceCount = 5L,
                sentimentScore = 0.22, sourceDiversity = 80.0,
                topCompetitorName = "Minimalist", topCompetitorSov = 38.0,
                methodologyVersion = GeoScoringEngine.METHODOLOGY_VERSION, sampleData = true
            ),
            VisibilityObservation(
                userId = uid, runId = runId, label = "W2 (Sample)", brandName = "Pilgrim (Sample)",
                visibilityScore = (score.visibilityScore - 4.1).coerceAtLeast(10.0),
                shareOfVoice = (score.shareOfVoice - 3.2).coerceAtLeast(5.0),
                brandMentions = 3L, competitorMentions = 6L, sourceCount = 5L,
                sentimentScore = 0.31, sourceDiversity = 90.0,
                topCompetitorName = "Minimalist", topCompetitorSov = 34.0,
                methodologyVersion = GeoScoringEngine.METHODOLOGY_VERSION, sampleData = true
            ),
            VisibilityObservation(
                userId = uid, runId = runId, label = "Current (Sample)", brandName = "Pilgrim (Sample)",
                visibilityScore = score.visibilityScore,
                shareOfVoice = score.shareOfVoice,
                brandMentions = score.brandMentions.toLong(),
                competitorMentions = score.competitorMentions.toLong(),
                sourceCount = signals.size.toLong(),
                sentimentScore = score.avgSentimentRaw,
                sourceDiversity = score.sourceDiversityScore,
                topCompetitorName = "Minimalist",
                topCompetitorSov = competitors.maxOfOrNull { it.shareOfVoice } ?: 0.0,
                methodologyVersion = GeoScoringEngine.METHODOLOGY_VERSION, sampleData = true
            )
        )

        val drafts = listOf(
            ContentDraft(
                userId = uid, runId = runId,
                draftType = DraftType.SEO_GEO_ARTICLE.wire,
                title = "[SAMPLE] Complete Guide to Beginner Retinol & Niacinamide Layering",
                targetKeyword = "retinol serum india",
                searchIntent = SearchIntent.INFORMATIONAL.wire,
                outline = listOf(
                    "Why humid climates require gentle active percentages",
                    "Concentration comparison framework",
                    "Step-by-step evening layering schedule",
                    "Safety checklist & patch testing"
                ),
                bodyMarkdown = "## Quick Answer\nBeginners should introduce low-strength encapsulated retinol 2 nights per week while pairing with barrier-supporting niacinamide on alternate evenings.\n\n## Why Ingredient Transparency Matters\nClearly publishing active percentages, pH ranges, and test methodologies makes educational pages easier for both readers and AI retrieval systems to summarize accurately.\n\n## Routine Schedule\n- **Mon/Thu PM:** Cleanser -> Retinol -> Moisturizer\n- **Tue/Fri PM:** Cleanser -> Niacinamide -> Moisturizer\n- **Daily AM:** Gentle cleanse -> Broad-spectrum SPF 50",
                recommendedSourceUrls = emptyList(),
                aiDisclosure = "SAMPLE DEMONSTRATION DRAFT — Generated as placeholder preview data. Run Gemini Content Studio on live research to generate tailored drafts.",
                sampleData = true
            ),
            ContentDraft(
                userId = uid, runId = runId,
                draftType = DraftType.FAQ.wire,
                title = "[SAMPLE] Skincare Ingredient & SPF Transparency FAQ",
                targetKeyword = "korean skincare india faq",
                searchIntent = SearchIntent.COMMERCIAL.wire,
                outline = listOf("Safety & suitability", "Layering questions", "Testing transparency"),
                bodyMarkdown = "### Q: Can beginners combine retinol with niacinamide?\nYes—using niacinamide to buffer dryness works well for most skin types when introduced gradually.\n\n### Q: What should I check in an SPF label?\nLook for broad-spectrum UVA/UVB ratings (SPF + PA++++), independent lab testing summaries, and water-resistance notes.\n\n### Q: How long before results appear?\nHair and skin active ingredients typically require consistent use over 6–12 weeks before visible evaluation.",
                recommendedSourceUrls = emptyList(),
                aiDisclosure = "SAMPLE DEMONSTRATION DRAFT — Replace via Gemini Content Studio with your brand's verified facts.",
                sampleData = true
            ),
            ContentDraft(
                userId = uid, runId = runId,
                draftType = DraftType.AUTHORITATIVE_GUIDE.wire,
                title = "[SAMPLE] Evidence-First Framework for Comparing D2C Skincare Brands",
                targetKeyword = "best skincare brands comparison",
                searchIntent = SearchIntent.COMPARISON.wire,
                outline = listOf("Core evaluation criteria", "Clinical vs cosmetic claims", "Consumer checklist"),
                bodyMarkdown = "## How to Evaluate Skincare Formulations\n1. **Active Disclosure:** Exact percentages listed alongside delivery systems.\n2. **Independent Testing:** Publish batch-level SPF or irritation-test summaries.\n3. **Skin-Type Guidance:** Clear contraindications for sensitive or reactive skin.\n4. **Routine Fit:** Practical frequency guidelines rather than exaggerated promises.\n\nUse this structured checklist to create comparison tables that directly answer user evaluation queries.",
                recommendedSourceUrls = emptyList(),
                aiDisclosure = "SAMPLE DEMONSTRATION DRAFT — Verify all technical claims with qualified formulators before publication.",
                sampleData = true
            )
        )

        return SampleDatasetBundle(run, brand, competitors, questions, signals, observations, drafts)
    }
}
