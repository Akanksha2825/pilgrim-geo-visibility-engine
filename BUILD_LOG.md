# BUILD_LOG — Pilgrim GEO Visibility Engine

## 1. Project Overview
Native Android application (Kotlin + Jetpack Compose + Material 3) built for the **Pilgrim AI Intern Challenge — Track 05: GEO Visibility Engine**. Enables brand marketers and analysts to research brand visibility from retrieved public news/web coverage, analyze search intent and content gaps with Gemini AI, compute transparent share-of-voice proxy metrics, and export real CSV and Markdown reports from persistent Firestore storage.

## 2. Architecture
- **UI Layer**: Jetpack Compose + Material 3 (`NavigationBar` on compact screens, `NavigationRail` on medium/expanded screens), custom `Canvas` analytics charts, bundled `Plus Jakarta Sans` + `JetBrains Mono` typography, dark navy & white SaaS palette with indigo/purple/blue accents.
- **State Layer**: Auth-scoped `GeoViewModel` (`key(uid)`) exposing `StateFlow<UiState<GeoDashboardData>>` with two-tier `CancellationException` unwrapping and explicit `PipelineState` / `HealthStatus`.
- **Domain Layer**: Pure Kotlin `GeoScoringEngine`, `ReportExporter`, and `SampleDataFactory`.
- **Data Layer**:
  - `GeoRepository` (Firebase Firestore using named database ID `R.string.firestore_database_id`).
  - `GdeltEvidenceProvider` (Retrofit + OkHttp + Moshi modular `EvidenceProvider`).
  - `GeminiGeoAnalyzer` (Firebase AI Logic `Firebase.ai` with App Check attestation).

## 3. Technology Decisions
- **Firebase AI Logic** instead of raw REST + client-side `GEMINI_API_KEY`: Eliminates exposed API keys completely on Android and pairs `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic split-timeout failover (`25s -> 35s`) to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
- **Google Sign-In via Credential Manager**: Mandatory for multi-tenant Firestore isolation with zero anonymous/weak fallbacks.
- **Root-level user-isolated collections**: Keeps the exact 7 requested collection names (`research_runs`, `brands`, `competitors`, `research_questions`, `source_signals`, `visibility_observations`, `content_drafts`) while enforcing `whereEqualTo("userId", uid)` queries and zero composite index friction.

## 4. API Integrations
- **GDELT DOC 2.0 API**: `GET https://api.gdeltproject.org/api/v2/doc/doc` (`mode=artlist`, `format=json`, `sort=datedesc`). Normalizes URLs, strips fragments, deduplicates canonical URLs & titles, formats `seendate` to `YYYY-MM-DD`, and handles HTTP 429/5xx/timeout errors gracefully.
- **Gemini via Firebase AI Logic**: Enforces strict `Schema.obj(...)` JSON output (`responseMimeType = "application/json"`) for both research analysis and 3-draft content generation. Anti-hallucination prompt rules prohibit inventing external URLs or claiming unverified presence in AI search engines.

## 5. Database Schema (`firebase-blueprint.json`)
All 7 collections require `userId`, `sampleData`, `createdAt`, and `updatedAt` (`FieldValue.serverTimestamp()`):
- `research_runs`
- `brands`
- `competitors`
- `research_questions`
- `source_signals`
- `visibility_observations`
- `content_drafts`

## 6. GEO Visibility Scoring Methodology (`v1.0`)
**Explicit Proxy Disclaimer:** Scores are research-based visibility proxies derived from retrieved public coverage and AI analysis — NOT guaranteed rankings in ChatGPT, Gemini, or Perplexity.

- **Share of Voice (35%)**: `brandMentions / (brandMentions + competitorMentions) × 100`
- **Mention Frequency (20%)**: `brandMentions / totalSignals × 100`
- **Source Relevance (20%)**: Mean topical relevance score (`0..100`) across retrieved signals
- **Sentiment Index (15%)**: Mean polarity (`-1..+1`) linearly normalized to `0..100`
- **Source Diversity (10%)**: `uniqueDomains / totalSignals × 100`

## 7. Test Cases Verified
- **Firestore Security Rules (`firestore.test.js`)**: Passed 4/4 test suites against the local Firestore emulator (port `8085`) verifying unauthenticated denial, cross-user isolation, owner create/partial-update, `@DocumentId` exclusion, future timestamp rejection, invalid enum rejection, and query alignment across all 7 collections.
- **JVM Unit Tests (`GeoEngineUnitTest.kt`)**: Tests exact Share of Voice formula, zero-division handling, weighted component sum (`100%`), GDELT normalization/deduplication/date formatting, RFC-4180 CSV escaping, all 6 report files, and sample data provenance flagging.

## 8. Known Limitations
- External coverage relies on GDELT DOC 2.0 public news indexing; sparse or highly localized brand queries may return few articles.
- Historical trend lines reflect runs executed in the app (plus clearly labeled sample points when demo mode is loaded).
- Android exports share real generated `.csv` / `.md` files via Android `FileProvider` and the system share/save sheet.

## 9. Cost Considerations
- **GDELT DOC 2.0 API**: Free public endpoint (subject to rate limiting).
- **Firebase AI Logic**: Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) fallback to minimize latency and token spend.
- **Firestore**: Scoped real-time listeners (`whereEqualTo("userId", uid)`) avoid unbounded reads and composite index overhead.

## 10. Deployment Instructions
1. Provision Firebase project with Firestore Enterprise, Google Sign-In, App Check, and AI Logic.
2. Register debug/release SHA-1 and SHA-256 certificates in Firebase Console (and set `recaptcha_site_key` for release App Check).
3. Deploy `firestore.rules` to the named Firestore database ID.
4. Build signed APK/AAB via `./gradlew :app:bundleRelease` or AI Studio Build export.
