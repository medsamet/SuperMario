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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

// --- /users/{userId} TESTS ---

test("Unauthenticated user cannot read or write user progress or leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Player One",
      totalScore: 0,
      totalCoins: 0,
      totalStars: 0,
      unlockedWorld: 1,
      unlockedStage: 1,
      soundEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb
      .collection("leaderboard")
      .where("totalScore", ">=", 0)
      .orderBy("totalScore", "desc")
      .limit(50)
      .get()
  );
});

test("Owner can create and update UserProgress, rejecting invalid bounds and shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create (matches Kotlin UserProgress payload without @DocumentId `id`)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Pixel Hero",
      totalScore: 0,
      totalCoins: 0,
      totalStars: 0,
      unlockedWorld: 1,
      unlockedStage: 1,
      soundEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial progress update (preserving createdAt and userId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalScore: 4200,
      totalCoins: 35,
      totalStars: 3,
      unlockedWorld: 1,
      unlockedStage: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid sound toggle update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      soundEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      soundEnabled: true,
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      soundEnabled: true,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject out-of-bounds stars (> 27)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalStars: 99,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user access to /users/{userId} and stageRecords is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const ts = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      totalScore: 1500,
      totalCoins: 10,
      totalStars: 2,
      unlockedWorld: 1,
      unlockedStage: 2,
      soundEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("stageRecords").doc("1-1").set({
      userId: BOB_UID,
      stageId: "1-1",
      bestScore: 1500,
      bestCoins: 10,
      stars: 2,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      totalScore: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("stageRecords").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("stageRecords").doc("1-1").get()
  );
});

// --- /users/{userId}/stageRecords/{stageId} TESTS ---

test("Owner can list, create, and update valid stageRecords", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Empty list query succeeds on user-scoped subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stageRecords").get()
  );

  // Create 1-1 record
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stageRecords").doc("1-1").set({
      userId: ALICE_UID,
      stageId: "1-1",
      bestScore: 3400,
      bestCoins: 24,
      stars: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update on 1-1 record
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stageRecords").doc("1-1").update({
      bestScore: 5100,
      bestCoins: 30,
      stars: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid stageId format
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stageRecords").doc("9-9").set({
      userId: ALICE_UID,
      stageId: "9-9",
      bestScore: 100,
      bestCoins: 1,
      stars: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// --- /leaderboard/{userId} TESTS ---

test("Leaderboard allows owner writes, rejects cross-user writes, and allows aligned global queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalScore: 8500,
      totalStars: 6,
      highestWorld: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      totalScore: 4200,
      totalStars: 3,
      highestWorld: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot overwrite Bob's leaderboard score
  await assertFails(
    aliceDb.collection("leaderboard").doc(BOB_UID).update({
      totalScore: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      totalScore: 9999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Aligned client query succeeds
  await assertSucceeds(
    aliceDb
      .collection("leaderboard")
      .where("totalScore", ">=", 0)
      .orderBy("totalScore", "desc")
      .limit(50)
      .get()
  );
});
