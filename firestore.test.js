const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_player_01";
const BOB_UID = "bob_player_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function validCharacter(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    name: "Sigrun Ironbound",
    archetype: "Shield-Captain",
    campaignName: "Aesir Eruption",
    highConcept: "Oathsworn Shield-Captain of the Auxiliary Vanguard",
    troubleAspect: "Never Leaves a Fallen Comrade Behind",
    standingTitle: "Vanguard Corporal",
    spoilsSummary: "140 Crowns, Runed Heater Shield",
    bioNotes: "Veteran of the Ashfall border watch.",
    hitValue: 12,
    killValue: 17,
    gainValue: 8,
    skillValue: 10,
    fodderKills: 1,
    trooperKills: 1,
    sergeantKills: 1,
    captainKills: 0,
    wealthGain: 4,
    standingGain: 4,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSession(uid, characterId, ts = pastTimestamp()) {
  return {
    userId: uid,
    characterId,
    sessionNumber: 1,
    title: "Hold the Muddy Ford",
    notes: "Defense of the river crossing against vanguard raiders.",
    biographyRecap: "",
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validEntry(uid, characterId, sessionId, ts = pastTimestamp()) {
  return {
    userId: uid,
    characterId,
    sessionId,
    pillar: "KILL",
    summary: "Outmaneuvered the Ironclad Sergeant at the ford",
    detail: "Pinned his shield arm in the mud before breaking his guard.",
    weightPoints: 12,
    enemyRank: "SERGEANT",
    gainTrack: "NONE",
    skillTier: "NONE",
    hitCount: 0,
    source: "MANUAL",
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated access is denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("characters").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("characters")
      .doc("char_1")
      .set(validCharacter(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ledgerEntries").get()
  );
});

test("Owner can create, update dossier & column values, and delete characters; negative counters and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const chars = aliceDb.collection("users").doc(ALICE_UID).collection("characters");

  // Empty collection list succeeds
  await assertSucceeds(chars.get());

  // Valid create with full dossier and column counters
  await assertSucceeds(chars.doc("char_1").set(validCharacter(ALICE_UID)));

  // Shadow update / extra @DocumentId 'id' field fails
  await assertFails(
    chars.doc("char_bad_id").set({
      ...validCharacter(ALICE_UID),
      id: "char_bad_id",
    })
  );

  // Tampered future timestamp fails
  await assertFails(
    chars.doc("char_future").set(
      validCharacter(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Valid partial dossier update
  await assertSucceeds(
    chars.doc("char_1").update({
      archetype: "Auxiliary Commander",
      troubleAspect: "Sworn Enemy of the Iron Guild",
      standingTitle: "Order Sergeant",
      spoilsSummary: "240 Crowns, Captain's Signet",
      bioNotes: "Promoted after holding the muddy ford.",
      updatedAt: pastTimestamp(500),
    })
  );

  // Valid partial column counter update (Hit / Kill / Gain / Skill & sub-tracks)
  await assertSucceeds(
    chars.doc("char_1").update({
      hitValue: 15,
      killValue: 42,
      captainKills: 1,
      gainValue: 16,
      standingGain: 12,
      skillValue: 20,
      updatedAt: pastTimestamp(400),
    })
  );

  // Negative column value fails bounds validation
  await assertFails(
    chars.doc("char_1").update({
      hitValue: -1,
      updatedAt: pastTimestamp(300),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    chars.doc("char_1").update({
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(100),
    })
  );

  // Ghost field on update fails
  await assertFails(
    chars.doc("char_1").update({
      isAdmin: true,
      updatedAt: pastTimestamp(100),
    })
  );

  // Delete succeeds
  await assertSucceeds(chars.doc("char_1").delete());
});

test("Cross-user read and write isolation is strictly enforced", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("characters")
      .doc("bob_char")
      .set(validCharacter(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobChars = aliceDb.collection("users").doc(BOB_UID).collection("characters");

  await assertFails(bobChars.get());
  await assertFails(bobChars.doc("bob_char").get());
  await assertFails(
    bobChars.doc("bob_char").update({
      name: "Hijacked",
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(bobChars.doc("bob_char").delete());
});

test("Sessions enforce parent character existence, edit actions, and terminal ARCHIVED lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  // Orphaned session without existing parent character fails
  await assertFails(
    userDoc.collection("sessions").doc("sess_orphan").set(validSession(ALICE_UID, "missing_char"))
  );

  // Create parent character first
  await assertSucceeds(
    userDoc.collection("characters").doc("char_1").set(validCharacter(ALICE_UID))
  );

  // Create session succeeds
  await assertSucceeds(
    userDoc.collection("sessions").doc("sess_1").set(validSession(ALICE_UID, "char_1"))
  );

  // Querying sessions scoped to characterId matches Kotlin repository query
  await assertSucceeds(
    userDoc.collection("sessions").where("characterId", "==", "char_1").get()
  );

  // Update biographyRecap while ACTIVE succeeds
  await assertSucceeds(
    userDoc.collection("sessions").doc("sess_1").update({
      biographyRecap: "Twelve solid strikes in the mud broke the vanguard line.",
      updatedAt: pastTimestamp(500),
    })
  );

  // Seal session to ARCHIVED succeeds
  await assertSucceeds(
    userDoc.collection("sessions").doc("sess_1").update({
      status: "ARCHIVED",
      biographyRecap: "Final sealed chronicle chapter.",
      updatedAt: pastTimestamp(400),
    })
  );

  // Mutating an ARCHIVED session fails (Terminal State Locking)
  await assertFails(
    userDoc.collection("sessions").doc("sess_1").update({
      title: "Tampered Archive",
      updatedAt: pastTimestamp(200),
    })
  );
  await assertFails(
    userDoc.collection("sessions").doc("sess_1").update({
      status: "ACTIVE",
      updatedAt: pastTimestamp(200),
    })
  );
});

test("Ledger entries enforce parent checks, pillar enums, partial updates, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userDoc.collection("characters").doc("char_1").set(validCharacter(ALICE_UID))
  );
  await assertSucceeds(
    userDoc.collection("sessions").doc("sess_1").set(validSession(ALICE_UID, "char_1"))
  );

  // Orphaned entry referencing missing session fails
  await assertFails(
    userDoc
      .collection("ledgerEntries")
      .doc("entry_orphan")
      .set(validEntry(ALICE_UID, "char_1", "missing_sess"))
  );

  // Valid KILL entry succeeds
  await assertSucceeds(
    userDoc
      .collection("ledgerEntries")
      .doc("entry_1")
      .set(validEntry(ALICE_UID, "char_1", "sess_1"))
  );

  // Invalid pillar enum fails
  await assertFails(
    userDoc.collection("ledgerEntries").doc("entry_bad_pillar").set({
      ...validEntry(ALICE_UID, "char_1", "sess_1"),
      pillar: "GENERIC_XP",
    })
  );

  // Valid partial update of entry succeeds
  await assertSucceeds(
    userDoc.collection("ledgerEntries").doc("entry_1").update({
      summary: "Defeated the Ironclad Sergeant and seized his standard",
      weightPoints: 15,
      updatedAt: pastTimestamp(300),
    })
  );

  // Attempting to mutate immutable pillar fails
  await assertFails(
    userDoc.collection("ledgerEntries").doc("entry_1").update({
      pillar: "HIT",
      updatedAt: pastTimestamp(200),
    })
  );

  // Kotlin repository queries succeed
  await assertSucceeds(userDoc.collection("ledgerEntries").get());
  await assertSucceeds(
    userDoc.collection("ledgerEntries").where("sessionId", "==", "sess_1").get()
  );
  await assertSucceeds(
    userDoc.collection("ledgerEntries").where("characterId", "==", "char_1").get()
  );
});
