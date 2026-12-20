package com.example.data.ai

import android.util.Log
import com.example.data.model.DraftType
import com.example.data.model.ResearchRequestInput
import com.example.data.model.SearchIntent
import com.example.data.model.SignalSentiment
import com.example.data.model.SourceSignal
import com.example.data.remote.ExternalEvidenceItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiGeoAnalyzer"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiGeneratedQuestion(
    val questionText: String,
    val searchIntent: String,
    val topicCategory: String,
    val competitorRefs: List<String>,
    val evidenceSummary: String,
    val status: String
)

data class AiSignalAssessment(
    val index: Int,
    val brandMentioned: Boolean,
    val mentionedCompetitors: List<String>,
    val relevanceScore: Double,
    val sentiment: String,
    val sentimentScore: Double,
    val analysisNote: String
)

data class AiCompetitorInsight(
    val name: String,
    val strongestTopics: List<String>,
    val contentOpportunities: List<String>
)

data class AiResearchAnalysis(
    val summary: String,
    val brandStrongestTopics: List<String>,
    val contentGaps: List<String>,
    val geoRecommendations: List<String>,
    val questions: List<AiGeneratedQuestion>,
    val signalAssessments: List<AiSignalAssessment>,
    val competitorInsights: List<AiCompetitorInsight>
)

data class AiContentDraftResult(
    val draftType: DraftType,
    val title: String,
    val targetKeyword: String,
    val searchIntent: String,
    val outline: List<String>,
    val bodyMarkdown: String
)

class GeminiGeoAnalyzer {

    private val researchSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Executive summary clearly noting this is proxy analysis of retrieved public evidence"),
            "brandStrongestTopics" to Schema.array(Schema.string(), "Up to 5 strongest brand topics"),
            "contentGaps" to Schema.array(Schema.string(), "Up to 6 concrete content gaps"),
            "geoRecommendations" to Schema.array(Schema.string(), "Up to 6 actionable GEO improvements"),
            "questions" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "questionText" to Schema.string(),
                        "searchIntent" to Schema.enumeration(
                            listOf("informational", "commercial", "comparison", "transactional", "navigational")
                        ),
                        "topicCategory" to Schema.string(),
                        "competitorRefs" to Schema.array(Schema.string()),
                        "evidenceSummary" to Schema.string(),
                        "status" to Schema.enumeration(listOf("pending", "analyzed", "gap_identified"))
                    )
                ),
                "8 to 12 realistic user questions"
            ),
            "signalAssessments" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "index" to Schema.integer("0-based index of the input evidence item"),
                        "brandMentioned" to Schema.boolean(),
                        "mentionedCompetitors" to Schema.array(Schema.string()),
                        "relevanceScore" to Schema.double("0 to 100"),
                        "sentiment" to Schema.enumeration(listOf("positive", "neutral", "negative")),
                        "sentimentScore" to Schema.double("-1.0 to 1.0"),
                        "analysisNote" to Schema.string()
                    )
                )
            ),
            "competitorInsights" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "strongestTopics" to Schema.array(Schema.string()),
                        "contentOpportunities" to Schema.array(Schema.string())
                    )
                )
            )
        )
    )

    private val draftSchema = Schema.obj(
        properties = mapOf(
            "drafts" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "draftType" to Schema.enumeration(
                            listOf("seo_geo_article", "faq", "authoritative_guide")
                        ),
                        "title" to Schema.string(),
                        "targetKeyword" to Schema.string(),
                        "searchIntent" to Schema.enumeration(
                            listOf("informational", "commercial", "comparison", "transactional", "navigational")
                        ),
                        "outline" to Schema.array(Schema.string()),
                        "bodyMarkdown" to Schema.string("Well-structured Markdown draft body without invented citations")
                    )
                ),
                "Exactly 3 drafts: one seo_geo_article, one faq, one authoritative_guide"
            )
        )
    )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryResearchModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, researchSchema, maxTokens = 8192)
    }
    private val fallbackResearchModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, researchSchema, maxTokens = 8192)
    }

    private val primaryDraftModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, draftSchema, maxTokens = 8192)
    }
    private val fallbackDraftModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, draftSchema, maxTokens = 8192)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            chunk.text?.let { buffer.append(it) }
        }
        return buffer.toString()
    }

    suspend fun analyzeResearch(
        input: ResearchRequestInput,
        evidence: List<ExternalEvidenceItem>
    ): Result<AiResearchAnalysis> {
        return try {
            val evidenceLines = if (evidence.isEmpty()) {
                "No external articles were returned by GDELT for this query. Do NOT invent any articles or URLs; leave signalAssessments empty and focus on realistic research questions and strategic content gaps."
            } else {
                evidence.take(20).mapIndexed { idx, item ->
                    "[$idx] Title: ${item.title} | Domain: ${item.domain} | Date: ${item.publishedAt} | URL: ${item.url}"
                }.joinToString("\n")
            }

            val prompt = """
You are a senior GEO (Generative Engine Optimization) analyst. Analyze the following brand research request and ONLY the retrieved external public news/web titles provided below.

CRITICAL INTEGRITY RULES:
- NEVER fabricate external URLs, citations, or claims that a brand appeared inside ChatGPT, Gemini, or Perplexity.
- Clearly distinguish proxy analysis of public coverage from AI engine rankings.
- Assess each provided evidence item by its exact 0-based [index]. Do not output indices that are not listed below.
- Return valid JSON strictly matching the schema.

Brand: ${input.brandName}
Website: ${input.websiteUrl.ifBlank { "Not specified" }}
Industry: ${input.industry}
Target Market: ${input.targetMarket.ifBlank { "General" }}
Country: ${input.country.ifBlank { "Global" }}
Competitors: ${input.competitors.joinToString(", ").ifBlank { "None specified" }}
Target Keywords: ${input.targetKeywords.joinToString(", ").ifBlank { "None specified" }}
Seed User Questions: ${input.customQuestions.joinToString(" | ").ifBlank { "None provided" }}

Retrieved GDELT External Evidence (${evidence.take(20).size} items):
$evidenceLines

Produce:
1. Concise executive summary (honest proxy framing, no fabricated engine claims).
2. Up to 5 strongest brand topics, up to 6 content gaps, up to 6 actionable GEO recommendations.
3. 8–10 realistic user questions grouped by searchIntent (incorporate seed questions if provided).
4. signalAssessments for every evidence item index listed above (estimate brandMentioned, mentionedCompetitors, relevanceScore 0..100, sentiment, sentimentScore -1..1, short analysisNote based on title/domain).
5. competitorInsights for each competitor listed above.
""".trimIndent()

            val rawJson = runWithFailover(primaryResearchModel, fallbackResearchModel) { model ->
                streamJson(model, prompt)
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }

            val parsed = parseResearchAnalysis(rawJson, evidence.size)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Research analysis timed out after fallback", e)
            Result.failure(IllegalStateException("AI analysis timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini research analysis failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "AI analysis failed.", e))
        }
    }

    suspend fun generateContentDrafts(
        brandName: String,
        industry: String,
        targetKeywords: List<String>,
        contentGaps: List<String>,
        verifiedSignals: List<SourceSignal>
    ): Result<List<AiContentDraftResult>> {
        return try {
            val verifiedUrls = verifiedSignals
                .filter { !it.sampleData && it.url.startsWith("http") }
                .take(8)
                .joinToString("\n") { "- ${it.title} (${it.url})" }
                .ifBlank { "No verified live external URLs attached. Do NOT invent any URLs or citations." }

            val prompt = """
You are a senior GEO content strategist creating three distinct, publication-ready Markdown drafts for **$brandName** ($industry).

CRITICAL INTEGRITY RULES:
- Do NOT fabricate statistics, studies, clinical percentages, or external URLs.
- Use clear, answer-first formatting suitable for reader comprehension and AI retrieval systems.
- Label any recommended placeholders like [Insert verified lab report link] instead of inventing links.
- Generate EXACTLY 3 drafts with draftType values:
  1. "seo_geo_article" — comprehensive SEO/GEO optimized article
  2. "faq" — concise Q&A FAQ content targeting real user questions
  3. "authoritative_guide" — structured, authoritative informational guide

Target Keywords: ${targetKeywords.joinToString(", ").ifBlank { brandName }}
Identified Content Gaps: ${contentGaps.joinToString("; ").ifBlank { "General category authority" }}

Available Verified Reference Sources (do not invent others):
$verifiedUrls
""".trimIndent()

            val rawJson = runWithFailover(primaryDraftModel, fallbackDraftModel) { model ->
                streamJson(model, prompt)
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned empty draft output."))
            }

            val parsed = parseContentDrafts(rawJson)
            if (parsed.isEmpty()) {
                return Result.failure(IllegalStateException("AI did not return any valid content drafts."))
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Draft generation timed out", e)
            Result.failure(IllegalStateException("Content generation timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Content draft generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Content generation failed.", e))
        }
    }

    suspend fun checkHealth(): Result<String> {
        return try {
            val response = withTimeout(15_000L) {
                fallbackResearchModel.generateContent("Return minimal valid JSON with summary='ok' and empty arrays for all other fields.")
            }
            if (!response.text.isNullOrBlank()) {
                Result.success("Online ($FALLBACK_MODEL)")
            } else {
                Result.failure(IllegalStateException("Empty response"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseResearchAnalysis(rawJson: String, maxSignalCount: Int): AiResearchAnalysis {
        val root = JSONObject(rawJson)
        val summary = root.optString("summary", "").ifBlank { "Analysis completed." }
        val strongestTopics = root.optJSONArray("brandStrongestTopics").toStringList(15)
        val contentGaps = root.optJSONArray("contentGaps").toStringList(20)
        val geoRecommendations = root.optJSONArray("geoRecommendations").toStringList(20)

        val questionsArr = root.optJSONArray("questions") ?: JSONArray()
        val questions = (0 until questionsArr.length()).mapNotNull { i ->
            val obj = questionsArr.optJSONObject(i) ?: return@mapNotNull null
            val qText = obj.optString("questionText").trim()
            if (qText.length < 3) return@mapNotNull null
            AiGeneratedQuestion(
                questionText = qText.take(500),
                searchIntent = SearchIntent.fromWire(obj.optString("searchIntent")).wire,
                topicCategory = obj.optString("topicCategory", "General").ifBlank { "General" }.take(120),
                competitorRefs = obj.optJSONArray("competitorRefs").toStringList(20),
                evidenceSummary = obj.optString("evidenceSummary", "").take(2000),
                status = obj.optString("status", "analyzed").lowercase().takeIf {
                    it in setOf("pending", "analyzed", "gap_identified")
                } ?: "analyzed"
            )
        }

        val assessmentsArr = root.optJSONArray("signalAssessments") ?: JSONArray()
        val assessments = (0 until assessmentsArr.length()).mapNotNull { i ->
            val obj = assessmentsArr.optJSONObject(i) ?: return@mapNotNull null
            val idx = obj.optInt("index", -1)
            if (idx !in 0 until maxSignalCount) return@mapNotNull null
            AiSignalAssessment(
                index = idx,
                brandMentioned = obj.optBoolean("brandMentioned", false),
                mentionedCompetitors = obj.optJSONArray("mentionedCompetitors").toStringList(20),
                relevanceScore = obj.optDouble("relevanceScore", 50.0).coerceIn(0.0, 100.0),
                sentiment = SignalSentiment.fromWire(obj.optString("sentiment")).wire,
                sentimentScore = obj.optDouble("sentimentScore", 0.0).coerceIn(-1.0, 1.0),
                analysisNote = obj.optString("analysisNote", "").take(1500)
            )
        }

        val compsArr = root.optJSONArray("competitorInsights") ?: JSONArray()
        val compInsights = (0 until compsArr.length()).mapNotNull { i ->
            val obj = compsArr.optJSONObject(i) ?: return@mapNotNull null
            val name = obj.optString("name").trim()
            if (name.isBlank()) return@mapNotNull null
            AiCompetitorInsight(
                name = name.take(120),
                strongestTopics = obj.optJSONArray("strongestTopics").toStringList(15),
                contentOpportunities = obj.optJSONArray("contentOpportunities").toStringList(15)
            )
        }

        return AiResearchAnalysis(
            summary = summary.take(4000),
            brandStrongestTopics = strongestTopics,
            contentGaps = contentGaps,
            geoRecommendations = geoRecommendations,
            questions = questions,
            signalAssessments = assessments,
            competitorInsights = compInsights
        )
    }

    private fun parseContentDrafts(rawJson: String): List<AiContentDraftResult> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("drafts") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val body = obj.optString("bodyMarkdown").trim()
            if (body.isBlank()) return@mapNotNull null
            val fallbackType = when (i) {
                0 -> DraftType.SEO_GEO_ARTICLE
                1 -> DraftType.FAQ
                else -> DraftType.AUTHORITATIVE_GUIDE
            }
            val typeWire = obj.optString("draftType", fallbackType.wire)
            val resolvedType = DraftType.entries.firstOrNull { it.wire == typeWire } ?: fallbackType
            AiContentDraftResult(
                draftType = resolvedType,
                title = obj.optString("title", resolvedType.label).ifBlank { resolvedType.label }.take(300),
                targetKeyword = obj.optString("targetKeyword", "topic").ifBlank { "topic" }.take(150),
                searchIntent = SearchIntent.fromWire(obj.optString("searchIntent")).wire,
                outline = obj.optJSONArray("outline").toStringList(20),
                bodyMarkdown = body.take(30_000)
            )
        }
    }

    private fun JSONArray?.toStringList(maxItems: Int): List<String> {
        if (this == null) return emptyList()
        return (0 until length().coerceAtMost(maxItems))
            .mapNotNull { optString(it)?.trim()?.takeIf { s -> s.isNotEmpty() } }
    }
}
