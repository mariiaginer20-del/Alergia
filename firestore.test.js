const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    patientName: "María García",
    knownAllergies: "Gramíneas y ácaros",
    regularMedications: ["Cetirizina 10 mg", "Spray nasal"],
    allergistName: "Dr. López",
    reminderEnabled: true,
    reminderHour: 20,
    reminderMinute: 30,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLogPayload(uid, dateKey, ts) {
  return {
    userId: uid,
    dateKey: dateKey,
    monthKey: dateKey.slice(0, 7),
    severityLevel: 3,
    tookMedication: true,
    medications: ["Cetirizina 10 mg"],
    medicationNotes: "1 comprimido por la mañana",
    symptoms: ["Estornudos", "Congestión nasal"],
    triggers: ["Polen / Exterior"],
    notes: "Empeoró al salir al parque.",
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("allergy_logs").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("allergy_logs")
      .doc("2026-12-14")
      .set(validLogPayload(ALICE_UID, "2026-12-14", ts))
  );
});

test("Owner: valid UserProfile create and partial update succeed; ghost/immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      patientName: "María G. Pérez",
      knownAllergies: "Gramíneas, olivo y ácaros",
      reminderHour: 21,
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

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner: valid AllergyLog create, partial update, list query, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const logsRef = aliceDb.collection("users").doc(ALICE_UID).collection("allergy_logs");

  await assertSucceeds(logsRef.doc("2026-12-14").set(validLogPayload(ALICE_UID, "2026-12-14", created)));

  // List subcollection (mirrors observeAllergyLogs)
  await assertSucceeds(logsRef.get());
  await assertSucceeds(logsRef.where("monthKey", "==", "2026-12").get());

  // Partial update
  await assertSucceeds(
    logsRef.doc("2026-12-14").update({
      severityLevel: 2,
      notes: "Mejoría por la tarde.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete
  await assertSucceeds(logsRef.doc("2026-12-14").delete());
});

test("Validation bounds: reject @DocumentId id field, out-of-range severity, future timestamp, and mismatched dateKey", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 1000);
  const logsRef = aliceDb.collection("users").doc(ALICE_UID).collection("allergy_logs");

  // Extra id field forbidden
  await assertFails(
    logsRef.doc("2026-12-14").set({
      ...validLogPayload(ALICE_UID, "2026-12-14", ts),
      id: "2026-12-14",
    })
  );

  // Out of bounds severityLevel (6)
  await assertFails(
    logsRef.doc("2026-12-14").set({
      ...validLogPayload(ALICE_UID, "2026-12-14", ts),
      severityLevel: 6,
    })
  );

  // Tampered future timestamp
  await assertFails(
    logsRef.doc("2026-12-14").set(validLogPayload(ALICE_UID, "2026-12-14", new Date(Date.now() + 60000)))
  );

  // Mismatched doc ID vs dateKey
  await assertFails(
    logsRef.doc("2026-12-15").set(validLogPayload(ALICE_UID, "2026-12-14", ts))
  );
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's data", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const bobDb = ctx.firestore();
    await bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, ts));
    await bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("allergy_logs")
      .doc("2026-12-14")
      .set(validLogPayload(BOB_UID, "2026-12-14", ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("allergy_logs").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("allergy_logs").doc("2026-12-14").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("allergy_logs")
      .doc("2026-12-14")
      .update({ severityLevel: 5, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("allergy_logs").doc("2026-12-14").delete()
  );
});
