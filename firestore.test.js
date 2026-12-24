const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).set({
      userId: ALICE_UID,
      name: "Unauthorized",
      description: "",
      stack: "ANDROID",
      defaultModel: "gemini-4-hydrogen",
      fileCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user read and write isolation is enforced", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${BOB_UID}/projects/bob_proj`).set({
      userId: BOB_UID,
      name: "Bob Project",
      description: "Private",
      stack: "WEB",
      defaultModel: "gemini-4-hydrogen",
      fileCount: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/projects/bob_proj`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/projects`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/projects/bob_proj`).update({ name: "Hijack", updatedAt: now })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/projects/bob_proj`).delete());
});

test("Owner can create, list, partially update project, and create/update file", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(db.collection(`users/${ALICE_UID}/projects`).get());

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).set({
      userId: ALICE_UID,
      name: "Weather Compose App",
      description: "Built from mobile",
      stack: "ANDROID",
      defaultModel: "gemini-4-hydrogen",
      fileCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update: link GitHub repo
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      githubRepoFullName: "alice/weather-app",
      githubBranch: "main",
      lastCommitSha: "abc1234",
      updatedAt: updated,
    })
  );

  // Shadow field rejected
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // @DocumentId `id` field rejected on create
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_2`).set({
      id: "proj_2",
      userId: ALICE_UID,
      name: "Invalid",
      description: "",
      stack: "ANDROID",
      defaultModel: "gemini-4-hydrogen",
      fileCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_3`).set({
      userId: ALICE_UID,
      name: "Future",
      description: "",
      stack: "ANDROID",
      defaultModel: "gemini-4-hydrogen",
      fileCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Valid project file inside existing parent
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/projects/proj_1/files/file_1`).set({
      userId: ALICE_UID,
      projectId: "proj_1",
      path: "app/MainActivity.kt",
      language: "kotlin",
      content: "fun main() {}",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Orphan file without parent project fails
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/missing_proj/files/file_1`).set({
      userId: ALICE_UID,
      projectId: "missing_proj",
      path: "Main.kt",
      language: "kotlin",
      content: "fun main() {}",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Owner can save prompt sessions, messages, and templates", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/sessions/sess_1`).set({
      userId: ALICE_UID,
      title: "Architecture Chat",
      modelName: "gemini-4-hydrogen",
      thinkingLevel: "LOW",
      systemInstruction: "Be concise.",
      temperature: 0.7,
      outputMode: "TEXT",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/sessions/sess_1/messages/msg_1`).set({
      userId: ALICE_UID,
      sessionId: "sess_1",
      role: "user",
      text: "Hello Gemini",
      hasImage: false,
      latencyMs: 0,
      createdAt: created,
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/templates/tmpl_1`).set({
      userId: ALICE_UID,
      title: "Compose Screen",
      category: "CODING",
      promptText: "Generate a Material 3 screen.",
      systemInstruction: "Use Jetpack Compose.",
      recommendedModel: "gemini-4-hydrogen",
      outputMode: "TEXT",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid enum rejected
  await assertFails(
    db.doc(`users/${ALICE_UID}/templates/tmpl_bad`).set({
      userId: ALICE_UID,
      title: "Bad",
      category: "INVALID_CAT",
      promptText: "Hi",
      systemInstruction: "",
      recommendedModel: "gemini-4-hydrogen",
      outputMode: "TEXT",
      createdAt: created,
      updatedAt: created,
    })
  );
});
