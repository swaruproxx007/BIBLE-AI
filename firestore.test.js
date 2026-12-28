const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";
const ADMIN_EMAIL = "karanam.paulaugustine2008@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("community_posts").where("status", "==", "active").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("prayers").doc("p1").set({
      userId: ALICE_UID,
      title: "Peace",
      details: "Pray for peace",
      category: "Personal",
      status: "active",
      sharedToCommunity: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("User profile creation, partial update, immutable fields, and isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "en",
      preferredTranslation: "KJV",
      readerFontSize: 18,
      darkReaderMode: true,
      remindersEnabled: true,
      streakCount: 1,
      totalChaptersRead: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      readerFontSize: 20,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "te",
      readerFontSize: 20,
      updatedAt: updated,
    })
  );

  // Cross-user isolation
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: updated }));
});

test("Private prayer journal, notes, bookmarks, highlights, and AI usage are strictly owner-only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("prayers").doc("prayer_1").set({
      userId: ALICE_UID,
      title: "Family Guidance",
      details: "Wisdom for the week ahead.",
      category: "Family",
      status: "active",
      sharedToCommunity: false,
      privateNote: "Keep praying daily.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject @DocumentId `id` field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("prayers").doc("prayer_2").set({
      id: "prayer_2",
      userId: ALICE_UID,
      title: "Bad payload",
      details: "Has id field",
      category: "Personal",
      status: "active",
      sharedToCommunity: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      bookId: "PSA",
      bookName: "Psalms",
      chapter: 23,
      verse: 1,
      content: "The Lord is my Shepherd.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_1").set({
      userId: ALICE_UID,
      bookId: "JHN",
      bookName: "John",
      chapter: 3,
      verse: 16,
      translationCode: "KJV",
      versePreview: "For God so loved the world...",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("ai_usage").doc("u_1").set({
      userId: ALICE_UID,
      dayKey: "2026-12-24",
      provider: "gemini_firebase_ai",
      language: "en",
      promptChars: 42,
      requestType: "study",
      createdAt: ts,
    })
  );

  // Bob cannot read or list Alice's private prayer journal, notes, bookmarks, or AI logs
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("prayers").doc("prayer_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("prayers").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("ai_usage").get());

  // Alice can list her own
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("prayers").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("notes").get());
});

test("Community posts, likes, comments, reports, and verified admin enforcement", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("community_posts").doc("post_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      postType: "prayer",
      body: "Please pray for strength and wisdom.",
      verseRef: "Philippians 4:6-7",
      likesCount: 0,
      commentsCount: 0,
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list succeeds
  await assertSucceeds(bob.collection("community_posts").where("status", "==", "active").get());
  // Unfiltered list fails for non-admin
  await assertFails(bob.collection("community_posts").get());

  // Bob can like (+1) but cannot edit body
  await assertSucceeds(
    bob.collection("community_posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bob.collection("community_posts").doc("post_1").update({
      body: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob reports post
  await assertSucceeds(
    bob.collection("community_reports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetPostId: "post_1",
      reason: "Needs moderation review",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spoofed unverified admin email rejected
  await assertFails(spoofAdmin.collection("community_reports").get());
  await assertFails(
    spoofAdmin.collection("app_settings").doc("global").set({
      dailyAiLimit: 50,
      defaultAiProvider: "gemini_firebase_ai",
      communityEnabled: true,
      updatedAt: ts,
    })
  );

  // Verified admin succeeds
  await assertSucceeds(realAdmin.collection("community_reports").get());
  await assertSucceeds(
    realAdmin.collection("community_reports").doc("rep_1").update({
      status: "reviewed",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    realAdmin.collection("app_settings").doc("global").set({
      dailyAiLimit: 25,
      defaultAiProvider: "gemini_firebase_ai",
      communityEnabled: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    realAdmin.collection("community_posts").doc("post_1").update({
      status: "hidden",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("v00.1.1: strict email-only admin, 20 languages, custom_plans, and >50 quiz counts", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "other@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  // Even if admins/{uid} exists, non-owner email is strictly denied admin access
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ALICE_UID).set({ role: "admin" });
  });
  await assertFails(alice.collection("community_reports").get());
  await assertFails(
    alice.collection("app_settings").doc("global").set({
      dailyAiLimit: 50,
      defaultAiProvider: "gemini_firebase_ai",
      communityEnabled: true,
      updatedAt: ts,
    })
  );

  // New languages ("ta", "es") supported on profile and AI usage logs
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "ta",
      preferredTranslation: "TAM_AI",
      readerFontSize: 18,
      darkReaderMode: true,
      remindersEnabled: true,
      streakCount: 1,
      totalChaptersRead: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "es",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("ai_usage").doc("u_story").set({
      userId: ALICE_UID,
      dayKey: "2026-12-27",
      provider: "gemini_firebase_ai",
      language: "kn",
      promptChars: 35,
      requestType: "storyboard",
      createdAt: ts,
    })
  );

  // Auto-generated custom reading plan create, update, and owner isolation
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("custom_plans").doc("plan_1").set({
      userId: ALICE_UID,
      title: "Peace in Psalms (7 Days)",
      theme: "Peace in Psalms",
      languageCode: "te",
      totalDays: 7,
      completedDays: 0,
      dailyItems: ["Day 1: Psalm 23", "Day 2: Psalm 91"],
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("custom_plans").doc("plan_1").update({
      completedDays: 1,
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("custom_plans").get());

  // Quiz attempts allow >50 questions (no artificial cap)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("qa_100").set({
      userId: ALICE_UID,
      quizId: "custom_100",
      quizTitle: "Gospels (God Father • Telugu)",
      sourceType: "ai_generated",
      score: 75,
      totalQuestions: 100,
      createdAt: ts,
    })
  );
});

