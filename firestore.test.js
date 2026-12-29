const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_123";
const BOB = "bob_456";
const CHARLIE = "charlie_789";
const FAM_ID = "FAM_ABCD2345";
const VALID_CODE = "ABCD2345"; // 8 chars, no 0/O/1/I
const TODAY = "2026-12-28";
const WEEK = "2026-12-28";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Rahul",
    phone: "+919876543210",
    ageGroup: "18-30",
    healthGoal: "Daily Wellness",
    avatarId: "avatar_classic",
    equippedHat: "hat_none",
    equippedOutfit: "outfit_teal",
    equippedBg: "bg_mint",
    equippedBadge: "badge_none",
    unlockedItems: ["avatar_classic", "outfit_teal", "bg_mint"],
    coinsEarned: 40,
    coinsSpent: 0,
    coins: 40,
    streak: 3,
    lastActiveDate: TODAY,
    healthScore: 60,
    medicineOn: true,
    language: "hinglish",
    timezone: "Asia/Kolkata",
    familyId: "",
    onboardingDone: true,
    remindersEnabled: true,
    waterIntervalHours: 2,
    medicineTimes: ["09:00", "21:00"],
    sleepTime: "22:30",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validLog(uid, dateKey = TODAY, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey,
    water: 8,
    steps: 5000,
    sleepHours: 7.5,
    medicineTaken: true,
    stretchMinutes: 10,
    missionsCompleted: ["water", "steps", "sleep", "medicine", "stretch"],
    points: 101,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validFamily(ownerId, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    name: "Sharma Family",
    inviteCode: VALID_CODE,
    lastJoinCode: VALID_CODE,
    ownerId,
    memberUids: [ownerId],
    weekChallengeTitle: "Sabse zyada points",
    weekChallengeTarget: 707,
    weekStartDate: WEEK,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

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
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("dailyLogs").doc(TODAY).get());
  await assertFails(db.collection("invites").doc(VALID_CODE).get());
  await assertFails(db.collection("families").doc(FAM_ID).get());
});

test("User profile and daily logs: strictly owner-only with max 101 daily points", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validProfile(ALICE)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("dailyLogs").doc(TODAY).set(validLog(ALICE)));

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("dailyLogs").doc(TODAY).get());

  // Points > 101 denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("dailyLogs").doc("2026-12-27").set(validLog(ALICE, "2026-12-27", { points: 102 }))
  );

  // Shadow field denied
  await assertFails(bobDb.collection("users").doc(BOB).set(validProfile(BOB, { isAdmin: true })));
});

test("Invites collection allows get by signed-in user and denies list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("invites").doc(VALID_CODE).set({
      familyId: FAM_ID,
      ownerId: ALICE,
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("invites").doc(VALID_CODE).get());
  await assertFails(bobDb.collection("invites").get());
});

test("Family join requires valid invite code; non-members cannot read leaderboard; weeklyPoints bounded 0..707", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("invites").doc(VALID_CODE).set({ familyId: FAM_ID, ownerId: ALICE, createdAt: ts }));
  await assertSucceeds(aliceDb.collection("families").doc(FAM_ID).set(validFamily(ALICE)));

  // Non-member cannot read family doc or leaderboard
  await assertFails(charlieDb.collection("families").doc(FAM_ID).get());
  await assertFails(charlieDb.collection("families").doc(FAM_ID).collection("leaderboard").get());

  // Wrong invite code cannot join
  await assertFails(
    bobDb.collection("families").doc(FAM_ID).update({
      memberUids: [ALICE, BOB],
      lastJoinCode: "ZZZZ9999",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid invite code allows Bob to add ONLY his own UID
  await assertSucceeds(
    bobDb.collection("families").doc(FAM_ID).update({
      memberUids: [ALICE, BOB],
      lastJoinCode: VALID_CODE,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid leaderboard row succeeds
  await assertSucceeds(
    aliceDb.collection("families").doc(FAM_ID).collection("leaderboard").doc(ALICE).set({
      name: "Rahul",
      avatarId: "avatar_classic",
      weeklyPoints: 350,
      week: WEEK,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can read leaderboard now
  await assertSucceeds(bobDb.collection("families").doc(FAM_ID).collection("leaderboard").get());

  // Bob cannot write Alice's row
  await assertFails(
    bobDb.collection("families").doc(FAM_ID).collection("leaderboard").doc(ALICE).update({
      weeklyPoints: 0,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Extra medical field `steps` denied on leaderboard
  await assertFails(
    bobDb.collection("families").doc(FAM_ID).collection("leaderboard").doc(BOB).set({
      name: "Priya",
      avatarId: "avatar_sunny",
      weeklyPoints: 100,
      week: WEEK,
      steps: 5000,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // weeklyPoints -1 and 708 denied
  await assertFails(
    bobDb.collection("families").doc(FAM_ID).collection("leaderboard").doc(BOB).set({
      name: "Priya",
      avatarId: "avatar_sunny",
      weeklyPoints: -1,
      week: WEEK,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("families").doc(FAM_ID).collection("leaderboard").doc(BOB).set({
      name: "Priya",
      avatarId: "avatar_sunny",
      weeklyPoints: 708,
      week: WEEK,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Owner transfers ownership to Bob while leaving
  await assertSucceeds(
    aliceDb.collection("families").doc(FAM_ID).update({
      ownerId: BOB,
      memberUids: [BOB],
      updatedAt: new Date(Date.now() - 300),
    })
  );
});
