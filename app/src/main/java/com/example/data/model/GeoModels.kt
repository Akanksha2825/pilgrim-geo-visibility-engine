package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RunStatus(val wire: String, val label: String) {
    PENDING("pending", "Pending"),
    RUNNING("running", "Running"),
    COMPLETED("completed", "Completed"),
    FAILED("failed", "Failed"),
    SAMPLE("sample", "Sample Data");

    companion object {
        fun fromWire(value: String?): RunStatus =
            entries.firstOrNull { it.wire == value?.lowercase() } ?: PENDING
    }
}

enum class SearchIntent(val wire: String, val label: String) {
    INFORMATIONAL("informational", "Informational"),
    COMMERCIAL("commercial", "Commercial"),
    COMPARISON("comparison", "Comparison"),
    TRANSACTIONAL("transactional", "Transactional"),
    NAVIGATIONAL("navigational", "Navigational");

    companion object {
        fun fromWire(value: String?): SearchIntent =
            entries.firstOrNull { it.wire == value?.lowercase() } ?: INFORMATIONAL
    }
}

enum class QuestionStatus(val wire: String, val label: String) {
    PENDING("pending", "Pending"),
    ANALYZED("analyzed", "Analyzed"),
    GAP_IDENTIFIED("gap_identified", "Gap Found"),
    ADDRESSED("addressed", "Addressed");

    companion object {
        fun fromWire(value: String?): QuestionStatus =
            entries.firstOrNull { it.wire == value?.lowercase() } ?: PENDING
    }
}

enum class SignalSentiment(val wire: String, val label: String) {
    POSITIVE("positive", "Positive"),
    NEUTRAL("neutral", "Neutral"),
    NEGATIVE("negative", "Negative");

    companion object {
        fun fromWire(value: String?): SignalSentiment =
            entries.firstOrNull { it.wire == value?.lowercase() } ?: NEUTRAL
    }
}

enum class DraftType(val wire: String, val label: String, val fileName: String) {
    SEO_GEO_ARTICLE("seo_geo_article", "SEO/GEO Article", "content_draft_1.md"),
    FAQ("faq", "FAQ Content", "content_draft_2.md"),
    AUTHORITATIVE_GUIDE("authoritative_guide", "Authoritative Guide", "content_draft_3.md");

    companion object {
        fun fromWire(value: String?): DraftType =
            entries.firstOrNull { it.wire == value?.lowercase() } ?: SEO_GEO_ARTICLE
    }
}

@Keep
@IgnoreExtraProperties
data class ResearchRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brandName: String = "",
    val websiteUrl: String = "",
    val industry: String = "",
    val targetMarket: String = "",
    val country: String = "",
    val competitors: List<String> = emptyList(),
    val targetKeywords: List<String> = emptyList(),
    val customQuestions: List<String> = emptyList(),
    val status: String = RunStatus.PENDING.wire,
    val summary: String = "",
    val visibilityScore: Double = 0.0,
    val shareOfVoice: Double = 0.0,
    val brandMentions: Long = 0L,
    val competitorMentions: Long = 0L,
    val sourceCount: Long = 0L,
    val questionCount: Long = 0L,
    val avgSentimentScore: Double = 0.0,
    val sourceDiversityScore: Double = 0.0,
    val contentGaps: List<String> = emptyList(),
    val geoRecommendations: List<String> = emptyList(),
    val sampleData: Boolean = false,
    val dataSourceNote: String = "",
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        put("brandName", brandName.take(120))
        put("websiteUrl", websiteUrl.take(500))
        put("industry", industry.take(120))
        put("targetMarket", targetMarket.take(200))
        put("country", country.take(100))
        put("competitors", competitors.take(20).map { it.take(120) })
        put("targetKeywords", targetKeywords.take(30).map { it.take(100) })
        put("customQuestions", customQuestions.take(30).map { it.take(300) })
        put("status", status)
        put("summary", summary.take(4000))
        put("visibilityScore", visibilityScore.coerceIn(0.0, 100.0))
        put("shareOfVoice", shareOfVoice.coerceIn(0.0, 100.0))
        put("brandMentions", brandMentions.coerceIn(0L, 100_000L))
        put("competitorMentions", competitorMentions.coerceIn(0L, 100_000L))
        put("sourceCount", sourceCount.coerceIn(0L, 10_000L))
        put("questionCount", questionCount.coerceIn(0L, 10_000L))
        put("avgSentimentScore", avgSentimentScore.coerceIn(-1.0, 1.0))
        put("sourceDiversityScore", sourceDiversityScore.coerceIn(0.0, 100.0))
        put("contentGaps", contentGaps.take(20).map { it.take(300) })
        put("geoRecommendations", geoRecommendations.take(20).map { it.take(400) })
        put("sampleData", sampleData)
        put("dataSourceNote", dataSourceNote.take(1000))
        if (errorMessage.isNotBlank()) put("errorMessage", errorMessage.take(1000))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class BrandProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val runId: String = "",
    val name: String = "",
    val websiteUrl: String = "",
    val industry: String = "",
    val targetMarket: String = "",
    val country: String = "",
    val mentionCount: Long = 0L,
    val shareOfVoice: Double = 0.0,
    val sourceCoverage: Long = 0L,
    val sentimentScore: Double = 0.0,
    val strongestTopics: List<String> = emptyList(),
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "runId" to runId,
        "name" to name.take(120),
        "websiteUrl" to websiteUrl.take(500),
        "industry" to industry.take(120),
        "targetMarket" to targetMarket.take(200),
        "country" to country.take(100),
        "mentionCount" to mentionCount.coerceIn(0L, 100_000L),
        "shareOfVoice" to shareOfVoice.coerceIn(0.0, 100.0),
        "sourceCoverage" to sourceCoverage.coerceIn(0L, 10_000L),
        "sentimentScore" to sentimentScore.coerceIn(-1.0, 1.0),
        "strongestTopics" to strongestTopics.take(15).map { it.take(120) },
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CompetitorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val runId: String = "",
    val name: String = "",
    val mentionCount: Long = 0L,
    val shareOfVoice: Double = 0.0,
    val sourceCoverage: Long = 0L,
    val sentimentScore: Double = 0.0,
    val strongestTopics: List<String> = emptyList(),
    val contentOpportunities: List<String> = emptyList(),
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "runId" to runId,
        "name" to name.take(120),
        "mentionCount" to mentionCount.coerceIn(0L, 100_000L),
        "shareOfVoice" to shareOfVoice.coerceIn(0.0, 100.0),
        "sourceCoverage" to sourceCoverage.coerceIn(0L, 10_000L),
        "sentimentScore" to sentimentScore.coerceIn(-1.0, 1.0),
        "strongestTopics" to strongestTopics.take(15).map { it.take(120) },
        "contentOpportunities" to contentOpportunities.take(15).map { it.take(200) },
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ResearchQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val runId: String = "",
    val questionText: String = "",
    val searchIntent: String = SearchIntent.INFORMATIONAL.wire,
    val topicCategory: String = "General",
    val targetBrand: String = "",
    val competitorRefs: List<String> = emptyList(),
    val status: String = QuestionStatus.PENDING.wire,
    val evidenceSummary: String = "",
    val evidenceCount: Long = 0L,
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "runId" to runId,
        "questionText" to questionText.trim().take(500),
        "searchIntent" to SearchIntent.fromWire(searchIntent).wire,
        "topicCategory" to topicCategory.trim().ifBlank { "General" }.take(120),
        "targetBrand" to targetBrand.trim().ifBlank { "Brand" }.take(120),
        "competitorRefs" to competitorRefs.take(20).map { it.take(120) },
        "status" to QuestionStatus.fromWire(status).wire,
        "evidenceSummary" to evidenceSummary.take(2000),
        "evidenceCount" to evidenceCount.coerceIn(0L, 10_000L),
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SourceSignal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val runId: String = "",
    val title: String = "",
    val url: String = "",
    val domain: String = "",
    val publishedAt: String = "",
    val provider: String = "gdelt",
    val language: String = "",
    val sourceCountry: String = "",
    val brandMentioned: Boolean = false,
    val mentionedCompetitors: List<String> = emptyList(),
    val relevanceScore: Double = 0.0,
    val sentiment: String = SignalSentiment.NEUTRAL.wire,
    val sentimentScore: Double = 0.0,
    val analysisNote: String = "",
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "runId" to runId,
        "title" to title.trim().ifBlank { "Untitled Source" }.take(500),
        "url" to url.trim().take(1000),
        "domain" to domain.trim().ifBlank { "unknown" }.take(200),
        "publishedAt" to publishedAt.take(100),
        "provider" to if (provider == "sample_demo") "sample_demo" else "gdelt",
        "language" to language.take(60),
        "sourceCountry" to sourceCountry.take(100),
        "brandMentioned" to brandMentioned,
        "mentionedCompetitors" to mentionedCompetitors.take(20).map { it.take(120) },
        "relevanceScore" to relevanceScore.coerceIn(0.0, 100.0),
        "sentiment" to SignalSentiment.fromWire(sentiment).wire,
        "sentimentScore" to sentimentScore.coerceIn(-1.0, 1.0),
        "analysisNote" to analysisNote.take(1500),
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class VisibilityObservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val runId: String = "",
    val label: String = "",
    val brandName: String = "",
    val visibilityScore: Double = 0.0,
    val shareOfVoice: Double = 0.0,
    val brandMentions: Long = 0L,
    val competitorMentions: Long = 0L,
    val sourceCount: Long = 0L,
    val sentimentScore: Double = 0.0,
    val sourceDiversity: Double = 0.0,
    val topCompetitorName: String = "",
    val topCompetitorSov: Double = 0.0,
    val methodologyVersion: String = "v1.0",
    val sampleData: Boolean = false,
    @ServerTimestamp val observedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "runId" to runId,
        "label" to label.trim().ifBlank { "Run" }.take(100),
        "brandName" to brandName.trim().ifBlank { "Brand" }.take(120),
        "visibilityScore" to visibilityScore.coerceIn(0.0, 100.0),
        "shareOfVoice" to shareOfVoice.coerceIn(0.0, 100.0),
        "brandMentions" to brandMentions.coerceIn(0L, 100_000L),
        "competitorMentions" to competitorMentions.coerceIn(0L, 100_000L),
        "sourceCount" to sourceCount.coerceIn(0L, 10_000L),
        "sentimentScore" to sentimentScore.coerceIn(-1.0, 1.0),
        "sourceDiversity" to sourceDiversity.coerceIn(0.0, 100.0),
        "topCompetitorName" to topCompetitorName.take(120),
        "topCompetitorSov" to topCompetitorSov.coerceIn(0.0, 100.0),
        "methodologyVersion" to methodologyVersion.take(40),
        "sampleData" to sampleData,
        "observedAt" to FieldValue.serverTimestamp(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ContentDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val runId: String = "",
    val draftType: String = DraftType.SEO_GEO_ARTICLE.wire,
    val title: String = "",
    val targetKeyword: String = "",
    val searchIntent: String = SearchIntent.INFORMATIONAL.wire,
    val outline: List<String> = emptyList(),
    val bodyMarkdown: String = "",
    val recommendedSourceUrls: List<String> = emptyList(),
    val aiDisclosure: String = "AI-generated recommendation draft. Review facts and verify citations before publishing.",
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "runId" to runId,
        "draftType" to DraftType.fromWire(draftType).wire,
        "title" to title.trim().ifBlank { "Untitled Draft" }.take(300),
        "targetKeyword" to targetKeyword.trim().ifBlank { "topic" }.take(150),
        "searchIntent" to searchIntent.trim().ifBlank { "informational" }.take(80),
        "outline" to outline.take(20).map { it.take(300) },
        "bodyMarkdown" to bodyMarkdown.ifBlank { "# Draft" }.take(30_000),
        "recommendedSourceUrls" to recommendedSourceUrls.take(20).map { it.take(1000) },
        "aiDisclosure" to aiDisclosure.ifBlank {
            "AI-generated recommendation draft. Review facts before publishing."
        }.take(500),
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class ResearchRequestInput(
    val brandName: String,
    val websiteUrl: String,
    val industry: String,
    val targetMarket: String,
    val country: String,
    val competitors: List<String>,
    val targetKeywords: List<String>,
    val customQuestions: List<String>
)
