const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_stillspace_123";
const BOB_UID = "bob_stillspace_456";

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

test("Unauthenticated users are denied all Stillspace reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("journal_entries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mood_logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      preferredName: "Maya",
      streakDays: 1,
      circleWaitlist: false,
      defaultPersona: "mentor",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update UserProfile; rejects ghost fields & future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      preferredName: "Maya",
      email: "maya@stillspace.app",
      streakDays: 14,
      circleWaitlist: false,
      defaultPersona: "mentor",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      circleWaitlist: true,
      defaultPersona: "sister",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredName: "Maya2",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("MoodLog create, update, and list isolation match Kotlin repository payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mood_logs").doc("2026-12-12").set({
      userId: ALICE_UID,
      moodId: "grounded",
      contextTags: ["Need quiet", "Good music"],
      dateKey: "2026-12-12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mood_logs").doc("2026-12-12").update({
      moodId: "hopeful",
      contextTags: ["Proud of myself"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId id field inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mood_logs").doc("2026-12-13").set({
      id: "2026-12-13",
      userId: ALICE_UID,
      moodId: "grounded",
      contextTags: [],
      dateKey: "2026-12-13",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("mood_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mood_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mood_logs").doc("2026-12-12").get());
});

test("JournalEntry, SavedAffirmation, and ChikaraMessage enforce schema and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("entry_1").set({
      userId: ALICE_UID,
      title: "Late night tea & quiet",
      promptText: "What's sitting heavy on your mind tonight?",
      content: "Turned off notifications after 9pm.",
      wordCount: 6,
      fontStyle: "serif",
      soundscape: "lofi",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_affirmations").doc("aff_1").set({
      userId: ALICE_UID,
      moodId: "grounded",
      quote: "You don't have to earn your rest today.",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chikara_messages").doc("msg_1").set({
      userId: ALICE_UID,
      personaId: "mentor",
      sender: "user",
      text: "Help me prioritize tonight.",
      createdAt: ts,
    })
  );

  // Bob cannot access, spoof, overwrite, or delete Alice's private subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journal_entries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("entry_1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("entry_1").update({
    title: "Tampered",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_affirmations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chikara_messages").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chikara_messages").doc("msg_2").set({
      userId: BOB_UID,
      personaId: "mentor",
      sender: "user",
      text: "Spoof",
      createdAt: ts,
    })
  );

  // Reject invalid dateKey format and non-string/oversized contextTags
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mood_logs").doc("2026-12-14").set({
      userId: ALICE_UID,
      moodId: "grounded",
      contextTags: ["Need quiet"],
      dateKey: "../bad-key",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mood_logs").doc("2026-12-14").set({
      userId: ALICE_UID,
      moodId: "grounded",
      contextTags: ["Valid", 12345],
      dateKey: "2026-12-14",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject oversized journal content (> 10000 chars) and unauthorized userId spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("entry_big").set({
      userId: ALICE_UID,
      title: "Too big",
      content: "a".repeat(10001),
      wordCount: 1,
      fontStyle: "serif",
      soundscape: "lofi",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("entry_spoof").set({
      userId: BOB_UID,
      title: "Spoof",
      content: "Trying to assign wrong owner",
      wordCount: 5,
      fontStyle: "serif",
      soundscape: "lofi",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can delete their own records cleanly (GDPR / DPDP right to erasure)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("entry_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chikara_messages").doc("msg_1").delete());
});

