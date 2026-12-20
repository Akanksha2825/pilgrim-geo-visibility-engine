# Pilgrim GEO Visibility Engine (Android)

**Track 05: GEO Visibility Engine — Pilgrim AI Intern Challenge**

> **Platform Note:** Because this workspace is an Android project (Kotlin + Jetpack Compose), Pilgrim GEO Visibility Engine is built as a complete, native Android SaaS analytics app backed by **Firebase Firestore**, **Firebase Authentication (Google Sign-In via Credential Manager)**, **Firebase AI Logic (Gemini + App Check)**, and the live **GDELT DOC 2.0 API**.

## Features Implemented

1. **Dashboard**: Total research runs, questions analyzed, sources discovered, GEO visibility proxy score, share of voice percentage, trend line/area chart, competitor comparison bars, intent distribution ring, top cited domains, latest activity switcher, and live service health diagnostics (Firestore, GDELT, Gemini).
2. **Brand Research Pipeline**: Full input form (brand name, website URL, industry, target market, country, competitors, target keywords, seed questions) executing a 4-stage pipeline:
   - Live HTTP query to **GDELT DOC 2.0 API** with normalization & deduplication.
   - Structured JSON analysis via **Gemini (`gemini-4-hydrogen` with automatic `gemini-3.5-flash-lite` failover)** through Firebase AI Logic (no client API key).
   - Transparent proxy score computation (`Brand mentions ÷ Total brand & competitor mentions × 100` for Share of Voice).
   - Atomic batch write to **Firebase Firestore**.
3. **Question Research Manager**: Searchable, intent-filterable CRUD interface (add, edit, update status/intent, delete, CSV export).
4. **Competitor Analysis & Evidence Inspector**: Side-by-side mention/SoV/coverage/sentiment matrix, strongest topics, content opportunities, content gaps, GEO recommendations, and clickable external GDELT evidence citations.
5. **Content Recommendation Studio**: Generates 3 distinct AI-labeled drafts grounded strictly in verified retrieved sources (`SEO/GEO Article`, `FAQ Content`, `Authoritative Guide`), with copy-to-clipboard and Markdown export.
6. **Reports & Downloads**: Live preview and FileProvider share/download for all 6 files:
   - `questions.csv`
   - `share_of_voice.csv`
   - `research_results.csv`
   - `content_draft_1.md`
   - `content_draft_2.md`
   - `content_draft_3.md`
7. **Sample Demonstration Mode**: Clearly labeled `SAMPLE DATA` (`sampleData = true`, `provider = "sample_demo"`) loader so reviewers can inspect populated charts and exports without fabricating live citations.

## Setup & Execution

1. Open the project in Android Studio (or run in AI Studio Build).
2. Firebase resources (`google-services.json`, `firebase_applet_config.xml`) are provisioned for Firestore, Google Sign-In, App Check, and Firebase AI Logic — **no `GEMINI_API_KEY` is required in `.env`**.
3. Deploy/verify Firestore security rules:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
4. Build and run unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```

## Security Highlights

- Zero hardcoded API keys; Gemini calls use Firebase AI Logic with App Check attestation.
- Zero-trust multi-tenant `firestore.rules` enforce per-user ownership (`userId == request.auth.uid`), bounded string/array sizes, valid enums, server timestamps (`<= request.time`), and strict allowlisted create/update keys across all 7 collections.
- Google Sign-In exclusively via Jetpack Credential Manager (`GetSignInWithGoogleOption`).
