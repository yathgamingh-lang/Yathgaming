const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const VALID_PROOF_HASH = "2a5f06422d35ac8977cbf311a3178de243428e2c1ca836ed16477cac024360ec";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Nova Pilot",
    email: "nova@example.com",
    membershipTier: "FREE",
    languageCode: "en",
    uiThemeMode: "AUTO_TIER",
    onboardingCompleted: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validIslandConfigPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    presetId: "iphone_inspired",
    name: "Default Island",
    widthDp: 184,
    heightDp: 38,
    horizontalOffsetDp: 0,
    verticalOffsetDp: 12,
    cornerRadiusDp: 22,
    backgroundColorHex: "#06070D",
    accentColorHex: "#2979FF",
    transparencyPercent: 92,
    borderGlowEnabled: true,
    borderGlowIntensity: 65,
    animationStyle: "SPRING",
    animationSpeedMs: 320,
    iconSizeDp: 20,
    textSizeSp: 13,
    islandEnabled: false,
    chargingEnabled: true,
    notificationsEnabled: true,
    mediaEnabled: true,
    micIndicatorEnabled: true,
    quickPanelEnabled: true,
    cricketEnabled: true,
    footballEnabled: true,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write profiles or island configs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("island_configs").get()
  );
});

test("Authenticated user can create FREE profile and update preferences, but cannot read/write another user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "hi",
      onboardingCompleted: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot list root users collection
  await assertFails(aliceDb.collection("users").get());
});

test("Premium activation requires valid server-verified proof; invalid or bypassed writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Direct create as PREMIUM without proof fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validProfilePayload(ALICE_UID, { membershipTier: "PREMIUM" })
    )
  );

  // Create FREE profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Escalate to PREMIUM without activationToken fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "PREMIUM",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Escalate to PREMIUM with wrong activationToken fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "PREMIUM",
      activationToken: "0000000000000000000000000000000000000000000000000000000000000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Escalate to PREMIUM with valid proof succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "PREMIUM",
      activationToken: VALID_PROOF_HASH,
      uiThemeMode: "PREMIUM_ROYAL_GOLD",
      onboardingCompleted: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects @DocumentId 'id' leakage, future timestamps, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validProfilePayload(ALICE_UID, { id: ALICE_UID })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validProfilePayload(ALICE_UID, { ghostField: true })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validProfilePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("IslandConfig subcollection CRUD and list queries follow strict ownership and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty list query on own subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("island_configs").get()
  );

  // Create active config
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("island_configs").doc("active")
      .set(validIslandConfigPayload(ALICE_UID))
  );

  // Partial update on active config
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("island_configs").doc("active")
      .update({
        widthDp: 240,
        presetId: "royal_gold",
        accentColorHex: "#FFD54F",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Out-of-bounds width rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("island_configs").doc("active")
      .update({
        widthDp: 900,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Cross-user subcollection read/list rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("island_configs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("island_configs").doc("active").get()
  );
});
