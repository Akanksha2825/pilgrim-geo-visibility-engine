const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function baseResearchRun(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    brandName: "Pilgrim",
    websiteUrl: "https://discoverpilgrim.com",
    industry: "Skincare & Beauty",
    targetMarket: "Gen Z & Millennials",
    country: "India",
    competitors: ["Minimalist", "Dot & Key"],
    targetKeywords: ["korean skincare", "retinol serum"],
    customQuestions: ["Is Pilgrim skincare worth it?"],
    status: "completed",
    summary: "Research-based proxy summary.",
    visibilityScore: 64.5,
    shareOfVoice: 52.0,
    brandMentions: 13,
    competitorMentions: 12,
    sourceCount: 10,
    questionCount: 8,
    avgSentimentScore: 0.42,
    sourceDiversityScore: 70.0,
    contentGaps: ["Clinical comparison guides"],
    geoRecommendations: ["Publish structured FAQ schema"],
    sampleData: false,
    dataSourceNote: "GDELT DOC API + Gemini analysis",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("research_runs").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("research_runs").doc("run_1").set(baseResearchRun(ALICE_UID)));
  await assertFails(unauthDb.collection("research_questions").get());
  await assertFails(unauthDb.collection("source_signals").get());
  await assertFails(unauthDb.collection("content_drafts").get());
});

test("research_runs: owner create, filtered list, partial update succeed; forged fields and unfiltered list fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("research_runs").doc("run_1").set(baseResearchRun(ALICE_UID)));

  // Filtered query matches client repository
  await assertSucceeds(
    aliceDb.collection("research_runs").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("research_runs").get());

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("research_runs").doc("run_1").update({
      status: "completed",
      summary: "Updated summary",
      visibilityScore: 68.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("research_runs").doc("run_2").set(
      baseResearchRun(ALICE_UID, { isAdmin: true })
    )
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("research_runs").doc("run_3").set(
      baseResearchRun(ALICE_UID, { id: "run_3" })
    )
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("research_runs").doc("run_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("research_runs").doc("run_4").set(
      baseResearchRun(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice records", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("research_runs").doc("alice_run").set(baseResearchRun(ALICE_UID));
  });
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("research_runs").doc("alice_run").get());
  await assertFails(
    bobDb.collection("research_runs").doc("alice_run").update({
      summary: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("research_runs").doc("alice_run").delete());
});

test("Child collections enforce owner isolation, valid enums, and bounded schemas", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("brands").doc("brand_1").set({
      userId: ALICE_UID,
      runId: "run_1",
      name: "Pilgrim",
      websiteUrl: "https://discoverpilgrim.com",
      industry: "Skincare",
      targetMarket: "India",
      country: "India",
      mentionCount: 10,
      shareOfVoice: 55.5,
      sourceCoverage: 8,
      sentimentScore: 0.4,
      strongestTopics: ["retinol"],
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("competitors").doc("comp_1").set({
      userId: ALICE_UID,
      runId: "run_1",
      name: "Minimalist",
      mentionCount: 8,
      shareOfVoice: 44.5,
      sourceCoverage: 6,
      sentimentScore: 0.3,
      strongestTopics: ["niacinamide"],
      contentOpportunities: ["ingredient transparency"],
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("research_questions").doc("q_1").set({
      userId: ALICE_UID,
      runId: "run_1",
      questionText: "What are the best retinol serums in India?",
      searchIntent: "commercial",
      topicCategory: "Product Discovery",
      targetBrand: "Pilgrim",
      competitorRefs: ["Minimalist"],
      status: "analyzed",
      evidenceSummary: "2 GDELT articles reference active serums.",
      evidenceCount: 2,
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid searchIntent rejected
  await assertFails(
    aliceDb.collection("research_questions").doc("q_bad").set({
      userId: ALICE_UID,
      runId: "run_1",
      questionText: "Bad intent question?",
      searchIntent: "unknown_intent",
      topicCategory: "General",
      targetBrand: "Pilgrim",
      status: "pending",
      evidenceCount: 0,
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("source_signals").doc("sig_1").set({
      userId: ALICE_UID,
      runId: "run_1",
      title: "Skincare brands compete on active ingredients",
      url: "https://example.com/article",
      domain: "example.com",
      publishedAt: "2026-12-10",
      provider: "gdelt",
      language: "English",
      sourceCountry: "India",
      brandMentioned: true,
      mentionedCompetitors: ["Minimalist"],
      relevanceScore: 84.0,
      sentiment: "positive",
      sentimentScore: 0.6,
      analysisNote: "Relevant industry coverage.",
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("visibility_observations").doc("obs_1").set({
      userId: ALICE_UID,
      runId: "run_1",
      label: "Run 1",
      brandName: "Pilgrim",
      visibilityScore: 64.5,
      shareOfVoice: 55.5,
      brandMentions: 10,
      competitorMentions: 8,
      sourceCount: 6,
      sentimentScore: 0.4,
      sourceDiversity: 83.3,
      topCompetitorName: "Minimalist",
      topCompetitorSov: 44.5,
      methodologyVersion: "v1.0",
      sampleData: false,
      observedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("content_drafts").doc("draft_1").set({
      userId: ALICE_UID,
      runId: "run_1",
      draftType: "seo_geo_article",
      title: "Complete Guide to Retinol Skincare",
      targetKeyword: "retinol serum India",
      searchIntent: "informational",
      outline: ["Intro", "Key Actives", "How to Use"],
      bodyMarkdown: "# Complete Guide\nDraft body text.",
      recommendedSourceUrls: ["https://example.com/article"],
      aiDisclosure: "AI-generated recommendation draft. Verify claims before publishing.",
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered queries succeed
  for (const col of [
    "brands",
    "competitors",
    "research_questions",
    "source_signals",
    "visibility_observations",
    "content_drafts",
  ]) {
    await assertSucceeds(aliceDb.collection(col).where("userId", "==", ALICE_UID).get());
    await assertFails(aliceDb.collection(col).get());
  }
});
