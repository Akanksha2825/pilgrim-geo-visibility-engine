package com.example.data.remote

import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.net.URI
import java.util.concurrent.TimeUnit

private const val TAG = "GdeltClient"

data class ExternalEvidenceItem(
    val title: String,
    val url: String,
    val domain: String,
    val publishedAt: String,
    val language: String,
    val sourceCountry: String,
    val provider: String = "gdelt"
)

data class EvidenceFetchResult(
    val items: List<ExternalEvidenceItem>,
    val providerName: String,
    val queryUsed: String,
    val warnings: List<String> = emptyList()
)

/**
 * Modular provider interface so additional authorized news/search providers
 * can be plugged in later without changing the repository or UI layers.
 */
interface EvidenceProvider {
    val providerName: String
    suspend fun fetchEvidence(
        brandName: String,
        competitors: List<String>,
        keywords: List<String>,
        maxRecords: Int = 20
    ): Result<EvidenceFetchResult>
}

@JsonClass(generateAdapter = true)
data class GdeltDocResponse(
    @Json(name = "articles") val articles: List<GdeltArticle>? = null
)

@JsonClass(generateAdapter = true)
data class GdeltArticle(
    @Json(name = "url") val url: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "seendate") val seenDate: String? = null,
    @Json(name = "domain") val domain: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "sourcecountry") val sourceCountry: String? = null
)

interface GdeltApiService {
    @GET("api/v2/doc/doc")
    suspend fun searchArticles(
        @Query("query") query: String,
        @Query("mode") mode: String = "artlist",
        @Query("maxrecords") maxRecords: Int = 25,
        @Query("format") format: String = "json",
        @Query("sort") sort: String = "datedesc"
    ): Response<GdeltDocResponse>
}

class GdeltEvidenceProvider(
    private val apiService: GdeltApiService = createDefaultService()
) : EvidenceProvider {

    override val providerName: String = "GDELT DOC 2.0 API"

    override suspend fun fetchEvidence(
        brandName: String,
        competitors: List<String>,
        keywords: List<String>,
        maxRecords: Int
    ): Result<EvidenceFetchResult> = withContext(Dispatchers.IO) {
        val query = buildQuery(brandName, competitors, keywords)
        try {
            val response = apiService.searchArticles(
                query = query,
                maxRecords = maxRecords.coerceIn(5, 40)
            )
            if (!response.isSuccessful) {
                val msg = when (response.code()) {
                    429 -> "GDELT API rate limit reached (HTTP 429). Wait briefly and try again."
                    in 500..599 -> "GDELT API temporarily unavailable (HTTP ${response.code()})."
                    else -> "GDELT API returned HTTP ${response.code()}."
                }
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val rawArticles = response.body()?.articles.orEmpty()
            val normalized = normalizeAndDeduplicate(rawArticles)
            val warnings = mutableListOf<String>()
            if (normalized.isEmpty()) {
                warnings.add("No matching public articles returned by GDELT for this query. Try broader keywords.")
            }

            Result.success(
                EvidenceFetchResult(
                    items = normalized,
                    providerName = providerName,
                    queryUsed = query,
                    warnings = warnings
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "GDELT fetch failed for query='$query'", e)
            val message = when {
                e is java.net.SocketTimeoutException -> "GDELT API timed out. Check network connectivity and retry."
                e is java.net.UnknownHostException -> "Unable to reach GDELT API (no network connection or DNS error)."
                else -> "GDELT retrieval error: ${e.localizedMessage ?: "unknown failure"}"
            }
            Result.failure(IllegalStateException(message, e))
        }
    }

    suspend fun checkHealth(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.searchArticles(query = "technology", maxRecords = 1)
            if (response.isSuccessful) {
                Result.success("Online (HTTP ${response.code()})")
            } else {
                Result.failure(IllegalStateException("HTTP ${response.code()}"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val BASE_URL = "https://api.gdeltproject.org/"

        fun buildQuery(
            brandName: String,
            competitors: List<String>,
            keywords: List<String>
        ): String {
            val terms = buildList {
                if (brandName.isNotBlank()) add("\"${brandName.trim().replace("\"", "")}\"")
                competitors.filter { it.isNotBlank() }.take(3).forEach {
                    add("\"${it.trim().replace("\"", "")}\"")
                }
                keywords.filter { it.isNotBlank() }.take(2).forEach {
                    add("\"${it.trim().replace("\"", "")}\"")
                }
            }.distinct()
            return if (terms.isEmpty()) "brand" else "(${terms.joinToString(" OR ")})"
        }

        fun normalizeAndDeduplicate(articles: List<GdeltArticle>): List<ExternalEvidenceItem> {
            val seenUrls = mutableSetOf<String>()
            val seenTitles = mutableSetOf<String>()

            return articles.mapNotNull { art ->
                val rawUrl = art.url?.trim().orEmpty()
                if (rawUrl.isBlank() || (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://"))) {
                    return@mapNotNull null
                }
                val cleanUrl = rawUrl.substringBefore("#").trimEnd('/')
                val canonicalUrl = cleanUrl.lowercase()
                val title = art.title?.trim().orEmpty().replace(Regex("\\s+"), " ")
                if (title.isBlank()) return@mapNotNull null
                val titleKey = title.lowercase().take(90)

                if (!seenUrls.add(canonicalUrl) || !seenTitles.add(titleKey)) {
                    return@mapNotNull null
                }

                val domain = art.domain?.trim()?.lowercase()?.removePrefix("www.")
                    ?.takeIf { it.isNotBlank() }
                    ?: extractDomain(cleanUrl)

                ExternalEvidenceItem(
                    title = title,
                    url = cleanUrl,
                    domain = domain,
                    publishedAt = formatGdeltDate(art.seenDate),
                    language = art.language?.trim().orEmpty(),
                    sourceCountry = art.sourceCountry?.trim().orEmpty(),
                    provider = "gdelt"
                )
            }
        }

        fun extractDomain(url: String): String = try {
            URI(url).host?.lowercase()?.removePrefix("www.").orEmpty().ifBlank { "unknown" }
        } catch (_: Exception) {
            "unknown"
        }

        /** Converts GDELT compact date like 20261215T083000Z into 2026-12-15. */
        fun formatGdeltDate(raw: String?): String {
            val s = raw?.trim().orEmpty()
            return if (s.length >= 8 && s.take(8).all { it.isDigit() }) {
                "${s.substring(0, 4)}-${s.substring(4, 6)}-${s.substring(6, 8)}"
            } else {
                s
            }
        }

        private fun createDefaultService(): GdeltApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GdeltApiService::class.java)
        }
    }
}
