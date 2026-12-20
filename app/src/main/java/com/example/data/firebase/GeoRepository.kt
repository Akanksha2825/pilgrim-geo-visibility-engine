package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.BrandProfile
import com.example.data.model.CompetitorProfile
import com.example.data.model.ContentDraft
import com.example.data.model.QuestionStatus
import com.example.data.model.ResearchQuestion
import com.example.data.model.ResearchRun
import com.example.data.model.SearchIntent
import com.example.data.model.SourceSignal
import com.example.data.model.VisibilityObservation
import com.example.domain.SampleDatasetBundle
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GeoRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before accessing Firestore.")
        }
        return uid
    }

    private inline fun <reified T : Any> observeCollection(collectionName: String): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(collectionName)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, collectionName)
                    }
                    throw error
                }
        )
    }

    fun observeRuns(): Flow<List<ResearchRun>> = observeCollection<ResearchRun>("research_runs")
        .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeBrands(): Flow<List<BrandProfile>> = observeCollection<BrandProfile>("brands")
    fun observeCompetitors(): Flow<List<CompetitorProfile>> = observeCollection<CompetitorProfile>("competitors")
    fun observeQuestions(): Flow<List<ResearchQuestion>> = observeCollection<ResearchQuestion>("research_questions")
        .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
    fun observeSignals(): Flow<List<SourceSignal>> = observeCollection<SourceSignal>("source_signals")
        .map { list -> list.sortedByDescending { it.publishedAt } }
    fun observeObservations(): Flow<List<VisibilityObservation>> = observeCollection<VisibilityObservation>("visibility_observations")
        .map { list -> list.sortedBy { it.observedAt?.seconds ?: 0L } }
    fun observeDrafts(): Flow<List<ContentDraft>> = observeCollection<ContentDraft>("content_drafts")
        .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun newRunDocumentId(): String = db.collection("research_runs").document().id

    suspend fun saveCompleteRunBundle(
        runId: String,
        run: ResearchRun,
        brand: BrandProfile,
        competitors: List<CompetitorProfile>,
        questions: List<ResearchQuestion>,
        signals: List<SourceSignal>,
        observation: VisibilityObservation
    ): Result<String> {
        var path = "research_runs/$runId"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.set(db.collection("research_runs").document(runId), run.toCreateMap(uid))
            batch.set(db.collection("brands").document(), brand.toCreateMap(uid))
            competitors.forEach {
                batch.set(db.collection("competitors").document(), it.toCreateMap(uid))
            }
            questions.forEach {
                batch.set(db.collection("research_questions").document(), it.toCreateMap(uid))
            }
            signals.forEach {
                batch.set(db.collection("source_signals").document(), it.toCreateMap(uid))
            }
            batch.set(
                db.collection("visibility_observations").document(),
                observation.toCreateMap(uid)
            )
            batch.commit().await()
            Result.success(runId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSampleBundle(bundle: SampleDatasetBundle, runId: String): Result<String> {
        val path = "research_runs/$runId"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.set(db.collection("research_runs").document(runId), bundle.run.toCreateMap(uid))
            batch.set(db.collection("brands").document(), bundle.brand.toCreateMap(uid))
            bundle.competitors.forEach {
                batch.set(db.collection("competitors").document(), it.toCreateMap(uid))
            }
            bundle.questions.forEach {
                batch.set(db.collection("research_questions").document(), it.toCreateMap(uid))
            }
            bundle.signals.forEach {
                batch.set(db.collection("source_signals").document(), it.toCreateMap(uid))
            }
            bundle.observations.forEach {
                batch.set(db.collection("visibility_observations").document(), it.toCreateMap(uid))
            }
            bundle.drafts.forEach {
                batch.set(db.collection("content_drafts").document(), it.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(runId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addQuestion(question: ResearchQuestion): Result<Unit> {
        val docRef = db.collection("research_questions").document()
        return try {
            val uid = requireUserId()
            require(question.questionText.trim().length >= 3) { "Question must be at least 3 characters." }
            docRef.set(question.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateQuestion(
        questionId: String,
        questionText: String,
        searchIntent: SearchIntent,
        topicCategory: String,
        status: QuestionStatus,
        evidenceSummary: String
    ): Result<Unit> {
        val path = "research_questions/$questionId"
        return try {
            requireUserId()
            require(questionId.isNotBlank()) { "Question ID is required." }
            require(questionText.trim().length >= 3) { "Question must be at least 3 characters." }
            db.document(path).update(
                mapOf(
                    "questionText" to questionText.trim().take(500),
                    "searchIntent" to searchIntent.wire,
                    "topicCategory" to topicCategory.trim().ifBlank { "General" }.take(120),
                    "status" to status.wire,
                    "evidenceSummary" to evidenceSummary.take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        val path = "research_questions/$questionId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveContentDrafts(runId: String, drafts: List<ContentDraft>): Result<Unit> {
        val path = "content_drafts"
        return try {
            val uid = requireUserId()
            // Remove existing drafts for this runId so regenerations stay clean
            val existing = db.collection("content_drafts")
                .whereEqualTo("userId", uid)
                .get()
                .await()
                .documents
                .filter { it.getString("runId") == runId }

            val batch = db.batch()
            existing.forEach { batch.delete(it.reference) }
            drafts.forEach {
                batch.set(db.collection("content_drafts").document(), it.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRunAndRelated(runId: String): Result<Unit> {
        val path = "research_runs/$runId"
        return try {
            val uid = requireUserId()
            val collections = listOf(
                "brands", "competitors", "research_questions",
                "source_signals", "visibility_observations", "content_drafts"
            )
            val batch = db.batch()
            batch.delete(db.collection("research_runs").document(runId))
            collections.forEach { col ->
                val docs = db.collection(col)
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                    .documents
                    .filter { it.getString("runId") == runId }
                docs.forEach { batch.delete(it.reference) }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun checkHealth(): Result<String> {
        return try {
            val uid = requireUserId()
            db.collection("research_runs")
                .whereEqualTo("userId", uid)
                .limit(1)
                .get()
                .await()
            Result.success("Connected (Firestore)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "research_runs")
            Result.failure(e)
        }
    }
}
