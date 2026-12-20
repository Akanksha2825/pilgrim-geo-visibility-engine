package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiGeoAnalyzer
import com.example.data.firebase.GeoRepository
import com.example.data.model.BrandProfile
import com.example.data.model.CompetitorProfile
import com.example.data.model.ContentDraft
import com.example.data.model.QuestionStatus
import com.example.data.model.ResearchQuestion
import com.example.data.model.ResearchRequestInput
import com.example.data.model.ResearchRun
import com.example.data.model.RunStatus
import com.example.data.model.SearchIntent
import com.example.data.model.SignalSentiment
import com.example.data.model.SourceSignal
import com.example.data.model.UiState
import com.example.data.model.VisibilityObservation
import com.example.data.remote.GdeltEvidenceProvider
import com.example.domain.GeoScoringEngine
import com.example.domain.SampleDataFactory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "GeoViewModel"

data class PipelineState(
    val running: Boolean = false,
    val stepLabel: String = "",
    val progress: Float = 0f,
    val error: String? = null
)

data class HealthStatus(
    val checking: Boolean = false,
    val firestore: String = "Not checked",
    val gdelt: String = "Not checked",
    val gemini: String = "Not checked",
    val allChecked: Boolean = false
)

data class GeoDashboardData(
    val runs: List<ResearchRun> = emptyList(),
    val brands: List<BrandProfile> = emptyList(),
    val competitors: List<CompetitorProfile> = emptyList(),
    val questions: List<ResearchQuestion> = emptyList(),
    val signals: List<SourceSignal> = emptyList(),
    val observations: List<VisibilityObservation> = emptyList(),
    val drafts: List<ContentDraft> = emptyList()
)

class GeoViewModel(
    private val currentUserId: String,
    private val repository: GeoRepository,
    private val evidenceProvider: GdeltEvidenceProvider = GdeltEvidenceProvider(),
    private val aiAnalyzer: GeminiGeoAnalyzer = GeminiGeoAnalyzer()
) : ViewModel() {

    private val _selectedRunId = MutableStateFlow<String?>(null)
    val selectedRunId: StateFlow<String?> = _selectedRunId.asStateFlow()

    private val _pipelineState = MutableStateFlow(PipelineState())
    val pipelineState: StateFlow<PipelineState> = _pipelineState.asStateFlow()

    private val _draftGenerating = MutableStateFlow(false)
    val draftGenerating: StateFlow<Boolean> = _draftGenerating.asStateFlow()

    private val _healthStatus = MutableStateFlow(HealthStatus())
    val healthStatus: StateFlow<HealthStatus> = _healthStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private fun <T> Flow<List<T>>.unwrapFirestoreErrors(label: String): Flow<List<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.e(TAG, "Stream error in $label", firestoreError ?: error)
            throw (firestoreError ?: error)
        }

    val dataState: StateFlow<UiState<GeoDashboardData>> = combine(
        repository.observeRuns().unwrapFirestoreErrors("runs"),
        repository.observeBrands().unwrapFirestoreErrors("brands"),
        repository.observeCompetitors().unwrapFirestoreErrors("competitors"),
        repository.observeQuestions().unwrapFirestoreErrors("questions"),
        repository.observeSignals().unwrapFirestoreErrors("signals"),
        repository.observeObservations().unwrapFirestoreErrors("observations"),
        repository.observeDrafts().unwrapFirestoreErrors("drafts")
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val data = GeoDashboardData(
            runs = values[0] as List<ResearchRun>,
            brands = values[1] as List<BrandProfile>,
            competitors = values[2] as List<CompetitorProfile>,
            questions = values[3] as List<ResearchQuestion>,
            signals = values[4] as List<SourceSignal>,
            observations = values[5] as List<VisibilityObservation>,
            drafts = values[6] as List<ContentDraft>
        )
        if (_selectedRunId.value == null || data.runs.none { it.id == _selectedRunId.value }) {
            _selectedRunId.value = data.runs.firstOrNull()?.id
        }
        UiState.Success(data) as UiState<GeoDashboardData>
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        emit(UiState.Error(root.localizedMessage ?: "Failed to load Firestore workspace."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UiState.Loading
    )

    fun selectRun(runId: String) {
        _selectedRunId.value = runId
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearPipelineError() {
        _pipelineState.value = _pipelineState.value.copy(error = null)
    }

    fun loadSampleDemo() {
        if (_pipelineState.value.running) return
        viewModelScope.launch {
            _pipelineState.value = PipelineState(
                running = true,
                stepLabel = "Saving labeled sample demonstration dataset...",
                progress = 0.6f
            )
            val runId = repository.newRunDocumentId()
            val bundle = SampleDataFactory.buildPilgrimDemo(runId, currentUserId)
            val result = repository.saveSampleBundle(bundle, runId)
            result.fold(
                onSuccess = {
                    _selectedRunId.value = it
                    _pipelineState.value = PipelineState()
                    _snackbarMessage.value = "Loaded labeled SAMPLE DATA run for exploration."
                },
                onFailure = { e ->
                    _pipelineState.value = PipelineState(error = e.localizedMessage ?: "Failed to load sample data.")
                }
            )
        }
    }

    fun runBrandResearch(input: ResearchRequestInput, onCompleted: () -> Unit = {}) {
        if (input.brandName.trim().isEmpty()) {
            _pipelineState.value = PipelineState(error = "Brand name is required.")
            return
        }
        if (input.industry.trim().isEmpty()) {
            _pipelineState.value = PipelineState(error = "Industry is required.")
            return
        }
        if (_pipelineState.value.running) return

        viewModelScope.launch {
            try {
                // Step 1: Fetch real external news coverage from GDELT DOC API
                _pipelineState.value = PipelineState(
                    running = true,
                    stepLabel = "1/4 Querying GDELT DOC API for public web coverage...",
                    progress = 0.25f
                )
                val evidenceResult = evidenceProvider.fetchEvidence(
                    brandName = input.brandName,
                    competitors = input.competitors,
                    keywords = input.targetKeywords,
                    maxRecords = 20
                )

                val evidenceItems = evidenceResult.getOrNull()?.items.orEmpty()
                val gdeltWarning = evidenceResult.exceptionOrNull()?.localizedMessage
                    ?: evidenceResult.getOrNull()?.warnings?.firstOrNull()

                // Step 2: Run Gemini AI structured analysis via Firebase AI Logic
                _pipelineState.value = PipelineState(
                    running = true,
                    stepLabel = "2/4 Analyzing evidence & generating intent questions with Gemini...",
                    progress = 0.55f
                )
                val aiResult = aiAnalyzer.analyzeResearch(input, evidenceItems)
                val analysis = aiResult.getOrElse { err ->
                    _pipelineState.value = PipelineState(
                        running = false,
                        error = "Gemini analysis failed: ${err.localizedMessage ?: "Unknown AI error"}. No fake data was saved."
                    )
                    return@launch
                }

                // Step 3: Normalize SourceSignals and compute transparent GEO score
                _pipelineState.value = PipelineState(
                    running = true,
                    stepLabel = "3/4 Computing transparent GEO visibility proxy score...",
                    progress = 0.80f
                )
                val runId = repository.newRunDocumentId()
                val assessmentByIdx = analysis.signalAssessments.associateBy { it.index }

                val signals = evidenceItems.mapIndexed { idx, item ->
                    val a = assessmentByIdx[idx]
                    val fallbackBrandHit = item.title.contains(input.brandName.trim(), ignoreCase = true)
                    val fallbackCompHits = input.competitors.filter {
                        it.isNotBlank() && item.title.contains(it.trim(), ignoreCase = true)
                    }
                    SourceSignal(
                        userId = currentUserId,
                        runId = runId,
                        title = item.title,
                        url = item.url,
                        domain = item.domain,
                        publishedAt = item.publishedAt,
                        provider = item.provider,
                        language = item.language,
                        sourceCountry = item.sourceCountry,
                        brandMentioned = a?.brandMentioned ?: fallbackBrandHit,
                        mentionedCompetitors = a?.mentionedCompetitors ?: fallbackCompHits,
                        relevanceScore = a?.relevanceScore ?: if (fallbackBrandHit) 70.0 else 45.0,
                        sentiment = a?.sentiment ?: SignalSentiment.NEUTRAL.wire,
                        sentimentScore = a?.sentimentScore ?: 0.0,
                        analysisNote = a?.analysisNote
                            ?: "Retrieved from GDELT DOC API; lexical match applied.",
                        sampleData = false
                    )
                }

                val score = GeoScoringEngine.calculate(
                    brandName = input.brandName.trim(),
                    competitors = input.competitors,
                    signals = signals
                )

                val totalEntityMentions = (score.brandMentions + score.competitorMentions).coerceAtLeast(1)
                val competitors = input.competitors.filter { it.isNotBlank() }.map { compName ->
                    val insight = analysis.competitorInsights.firstOrNull {
                        it.name.equals(compName, ignoreCase = true)
                    }
                    val count = score.competitorMentionBreakdown[compName] ?: 0
                    val compSignals = signals.filter { s ->
                        s.mentionedCompetitors.any { it.equals(compName, ignoreCase = true) }
                    }
                    val avgSent = if (compSignals.isNotEmpty()) {
                        compSignals.map { it.sentimentScore }.average().coerceIn(-1.0, 1.0)
                    } else 0.0
                    val sov = (count.toDouble() / totalEntityMentions.toDouble() * 100.0).coerceIn(0.0, 100.0)
                    CompetitorProfile(
                        userId = currentUserId,
                        runId = runId,
                        name = compName.trim(),
                        mentionCount = count.toLong(),
                        shareOfVoice = sov,
                        sourceCoverage = compSignals.size.toLong(),
                        sentimentScore = avgSent,
                        strongestTopics = insight?.strongestTopics.orEmpty(),
                        contentOpportunities = insight?.contentOpportunities.orEmpty(),
                        sampleData = false
                    )
                }

                val questions = analysis.questions.map { q ->
                    ResearchQuestion(
                        userId = currentUserId,
                        runId = runId,
                        questionText = q.questionText,
                        searchIntent = q.searchIntent,
                        topicCategory = q.topicCategory,
                        targetBrand = input.brandName.trim(),
                        competitorRefs = q.competitorRefs,
                        status = q.status,
                        evidenceSummary = q.evidenceSummary,
                        evidenceCount = signals.count { s ->
                            s.brandMentioned || q.competitorRefs.any { c ->
                                s.mentionedCompetitors.any { it.equals(c, ignoreCase = true) }
                            }
                        }.toLong(),
                        sampleData = false
                    )
                }

                val brand = BrandProfile(
                    userId = currentUserId,
                    runId = runId,
                    name = input.brandName.trim(),
                    websiteUrl = input.websiteUrl.trim(),
                    industry = input.industry.trim(),
                    targetMarket = input.targetMarket.trim(),
                    country = input.country.trim(),
                    mentionCount = score.brandMentions.toLong(),
                    shareOfVoice = score.shareOfVoice,
                    sourceCoverage = signals.count { it.brandMentioned }.toLong(),
                    sentimentScore = score.avgSentimentRaw,
                    strongestTopics = analysis.brandStrongestTopics,
                    sampleData = false
                )

                val provenanceNote = buildString {
                    append("Evidence: GDELT DOC 2.0 API (${signals.size} unique signals). ")
                    append("Analysis: Gemini via Firebase AI Logic. ")
                    if (!gdeltWarning.isNullOrBlank()) append("Note: $gdeltWarning")
                }

                val run = ResearchRun(
                    userId = currentUserId,
                    brandName = input.brandName.trim(),
                    websiteUrl = input.websiteUrl.trim(),
                    industry = input.industry.trim(),
                    targetMarket = input.targetMarket.trim(),
                    country = input.country.trim(),
                    competitors = input.competitors.filter { it.isNotBlank() },
                    targetKeywords = input.targetKeywords.filter { it.isNotBlank() },
                    customQuestions = input.customQuestions.filter { it.isNotBlank() },
                    status = RunStatus.COMPLETED.wire,
                    summary = analysis.summary,
                    visibilityScore = score.visibilityScore,
                    shareOfVoice = score.shareOfVoice,
                    brandMentions = score.brandMentions.toLong(),
                    competitorMentions = score.competitorMentions.toLong(),
                    sourceCount = signals.size.toLong(),
                    questionCount = questions.size.toLong(),
                    avgSentimentScore = score.avgSentimentRaw,
                    sourceDiversityScore = score.sourceDiversityScore,
                    contentGaps = analysis.contentGaps,
                    geoRecommendations = analysis.geoRecommendations,
                    sampleData = false,
                    dataSourceNote = provenanceNote
                )

                val topComp = competitors.maxByOrNull { it.shareOfVoice }
                val label = SimpleDateFormat("MMM d", Locale.US).format(Date())
                val observation = VisibilityObservation(
                    userId = currentUserId,
                    runId = runId,
                    label = label,
                    brandName = input.brandName.trim(),
                    visibilityScore = score.visibilityScore,
                    shareOfVoice = score.shareOfVoice,
                    brandMentions = score.brandMentions.toLong(),
                    competitorMentions = score.competitorMentions.toLong(),
                    sourceCount = signals.size.toLong(),
                    sentimentScore = score.avgSentimentRaw,
                    sourceDiversity = score.sourceDiversityScore,
                    topCompetitorName = topComp?.name.orEmpty(),
                    topCompetitorSov = topComp?.shareOfVoice ?: 0.0,
                    methodologyVersion = GeoScoringEngine.METHODOLOGY_VERSION,
                    sampleData = false
                )

                // Step 4: Save to Firestore
                _pipelineState.value = PipelineState(
                    running = true,
                    stepLabel = "4/4 Persisting records to Firestore...",
                    progress = 0.94f
                )
                val saveRes = repository.saveCompleteRunBundle(
                    runId = runId,
                    run = run,
                    brand = brand,
                    competitors = competitors,
                    questions = questions,
                    signals = signals,
                    observation = observation
                )
                saveRes.fold(
                    onSuccess = {
                        _selectedRunId.value = it
                        _pipelineState.value = PipelineState()
                        _snackbarMessage.value = if (gdeltWarning != null) {
                            "Research saved (${signals.size} sources). $gdeltWarning"
                        } else {
                            "Research run saved with ${signals.size} GDELT sources & ${questions.size} questions."
                        }
                        onCompleted()
                    },
                    onFailure = { e ->
                        _pipelineState.value = PipelineState(
                            running = false,
                            error = "Firestore save failed: ${e.localizedMessage ?: "Permission or network error"}"
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error in research pipeline", e)
                _pipelineState.value = PipelineState(
                    running = false,
                    error = e.localizedMessage ?: "Research pipeline failed."
                )
            }
        }
    }

    fun generateDraftsForRun(run: ResearchRun, signals: List<SourceSignal>) {
        if (_draftGenerating.value) return
        viewModelScope.launch {
            _draftGenerating.value = true
            try {
                val aiRes = aiAnalyzer.generateContentDrafts(
                    brandName = run.brandName,
                    industry = run.industry,
                    targetKeywords = run.targetKeywords,
                    contentGaps = run.contentGaps,
                    verifiedSignals = signals
                )
                val generated = aiRes.getOrElse { err ->
                    _snackbarMessage.value = "Draft generation failed: ${err.localizedMessage}"
                    return@launch
                }
                val verifiedUrls = signals
                    .filter { !it.sampleData && it.url.startsWith("http") }
                    .map { it.url }
                    .distinct()
                    .take(8)

                val drafts = generated.map { d ->
                    ContentDraft(
                        userId = currentUserId,
                        runId = run.id,
                        draftType = d.draftType.wire,
                        title = d.title,
                        targetKeyword = d.targetKeyword,
                        searchIntent = d.searchIntent,
                        outline = d.outline,
                        bodyMarkdown = d.bodyMarkdown,
                        recommendedSourceUrls = verifiedUrls,
                        aiDisclosure = "AI-generated recommendation draft via Gemini (Firebase AI Logic). Verify all factual claims and references before publishing.",
                        sampleData = false
                    )
                }
                repository.saveContentDrafts(run.id, drafts).fold(
                    onSuccess = {
                        _snackbarMessage.value = "Generated & saved ${drafts.size} AI content drafts."
                    },
                    onFailure = { e ->
                        _snackbarMessage.value = "Failed to save drafts: ${e.localizedMessage}"
                    }
                )
            } finally {
                _draftGenerating.value = false
            }
        }
    }

    fun addQuestion(
        run: ResearchRun,
        questionText: String,
        intent: SearchIntent,
        topic: String,
        status: QuestionStatus
    ) {
        viewModelScope.launch {
            val q = ResearchQuestion(
                userId = currentUserId,
                runId = run.id,
                questionText = questionText,
                searchIntent = intent.wire,
                topicCategory = topic,
                targetBrand = run.brandName,
                competitorRefs = run.competitors.take(5),
                status = status.wire,
                evidenceSummary = "Manually added research question.",
                evidenceCount = 0L,
                sampleData = run.sampleData
            )
            repository.addQuestion(q).fold(
                onSuccess = { _snackbarMessage.value = "Question added to Firestore." },
                onFailure = { _snackbarMessage.value = "Add failed: ${it.localizedMessage}" }
            )
        }
    }

    fun updateQuestion(
        questionId: String,
        questionText: String,
        intent: SearchIntent,
        topic: String,
        status: QuestionStatus,
        evidenceSummary: String
    ) {
        viewModelScope.launch {
            repository.updateQuestion(questionId, questionText, intent, topic, status, evidenceSummary).fold(
                onSuccess = { _snackbarMessage.value = "Question updated." },
                onFailure = { _snackbarMessage.value = "Update failed: ${it.localizedMessage}" }
            )
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch {
            repository.deleteQuestion(questionId).fold(
                onSuccess = { _snackbarMessage.value = "Question deleted." },
                onFailure = { _snackbarMessage.value = "Delete failed: ${it.localizedMessage}" }
            )
        }
    }

    fun deleteRun(runId: String) {
        viewModelScope.launch {
            repository.deleteRunAndRelated(runId).fold(
                onSuccess = {
                    if (_selectedRunId.value == runId) _selectedRunId.value = null
                    _snackbarMessage.value = "Research run deleted."
                },
                onFailure = { _snackbarMessage.value = "Delete failed: ${it.localizedMessage}" }
            )
        }
    }

    fun runHealthChecks() {
        if (_healthStatus.value.checking) return
        viewModelScope.launch {
            _healthStatus.value = HealthStatus(
                checking = true,
                firestore = "Checking...",
                gdelt = "Checking...",
                gemini = "Checking..."
            )
            val dbRes = repository.checkHealth()
            val gdeltRes = evidenceProvider.checkHealth()
            val aiRes = aiAnalyzer.checkHealth()
            _healthStatus.value = HealthStatus(
                checking = false,
                firestore = dbRes.getOrElse { "Error: ${it.localizedMessage ?: "failed"}" },
                gdelt = gdeltRes.getOrElse { "Error: ${it.localizedMessage ?: "failed"}" },
                gemini = aiRes.getOrElse { "Error: ${it.localizedMessage ?: "failed"}" },
                allChecked = true
            )
        }
    }
}
