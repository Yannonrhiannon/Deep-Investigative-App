const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_journalist_01";
const BOB_UID = "bob_journalist_02";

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

test("Unauthenticated user: denied all reads and writes on research_notes and vault_backups", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("research_notes").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("research_notes").doc("note-1").set({
      userId: ALICE_UID,
      projectId: "probe-offshore",
      title: "cipherTitle==",
      content: "cipherContent==",
      tags: ["cipherTag=="],
      encrypted: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vault_backups").get()
  );
});

test("Owner: research_notes create, partial update, filtered query, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const noteRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("research_notes")
    .doc("note-uuid-1234");

  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      projectId: "probe-offshore",
      title: "Base64CipherTitle==",
      content: "Base64CipherContentPayload==",
      tags: ["Base64CipherTags=="],
      encrypted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update matching ResearchNotesSyncRepository.pushNoteToFirestore
  await assertSucceeds(
    noteRef.update({
      title: "UpdatedCipherTitle==",
      content: "UpdatedCipherContent==",
      tags: ["UpdatedCipherTags=="],
      encrypted: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Query matching ResearchNotesSyncRepository.observeCloudNotes / syncPendingAndPullFromCloud
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("research_notes")
      .where("projectId", "==", "probe-offshore")
      .get()
  );

  await assertSucceeds(noteRef.delete());
});

test("Security bounds: rejects plaintext notes, extra id field, future timestamp, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 120000);
  const notesCol = aliceDb.collection("users").doc(ALICE_UID).collection("research_notes");

  // Reject unencrypted note
  await assertFails(
    notesCol.doc("note-plain").set({
      userId: ALICE_UID,
      projectId: "probe-offshore",
      title: "Plaintext",
      content: "Plaintext",
      tags: [],
      encrypted: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost 'id' field when @DocumentId is used
  await assertFails(
    notesCol.doc("note-extra-id").set({
      id: "note-extra-id",
      userId: ALICE_UID,
      projectId: "probe-offshore",
      title: "CipherTitle==",
      content: "CipherContent==",
      tags: [],
      encrypted: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    notesCol.doc("note-future").set({
      userId: ALICE_UID,
      projectId: "probe-offshore",
      title: "CipherTitle==",
      content: "CipherContent==",
      tags: [],
      encrypted: true,
      createdAt: future,
      updatedAt: future,
    })
  );

  // Valid create, then reject immutable createdAt modification
  await assertSucceeds(
    notesCol.doc("note-immutable").set({
      userId: ALICE_UID,
      projectId: "probe-offshore",
      title: "CipherTitle==",
      content: "CipherContent==",
      tags: [],
      encrypted: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    notesCol.doc("note-immutable").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot access or tamper with Bob's research_notes or vault_backups", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("research_notes").doc("bob-note-1").set({
      userId: BOB_UID,
      projectId: "probe-offshore",
      title: "BobCipherTitle==",
      content: "BobCipherContent==",
      tags: [],
      encrypted: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(BOB_UID).collection("vault_backups").doc("case_bob-1").set({
      userId: BOB_UID,
      recordType: "CASE",
      encryptedPayload: "BobCaseCipher==",
      checksumSha256: "abc123",
      schemaVersion: 1,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("research_notes").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("research_notes").doc("bob-note-1").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("vault_backups").doc("case_bob-1").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("vault_backups").doc("case_bob-1").delete()
  );
});

test("Owner: vault_backups create (with & without encryptedBlob), update, and list succeed; invalid recordType denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const backupsCol = aliceDb.collection("users").doc(ALICE_UID).collection("vault_backups");

  // Case backup without optional encryptedBlob
  await assertSucceeds(
    backupsCol.doc("case_case-offshore").set({
      userId: ALICE_UID,
      recordType: "CASE",
      encryptedPayload: "EncryptedCaseJson==",
      checksumSha256: "e3b0c44298fc1c149afbf4c8996fb924",
      schemaVersion: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Document backup with optional encryptedBlob
  await assertSucceeds(
    backupsCol.doc("document_doc-01").set({
      userId: ALICE_UID,
      recordType: "DOCUMENT",
      encryptedPayload: "EncryptedDocMeta==",
      encryptedBlob: "EncryptedDocContent==",
      checksumSha256: "deadbeef1234",
      schemaVersion: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Update mutable fields cleanly
  await assertSucceeds(
    backupsCol.doc("document_doc-01").update({
      encryptedPayload: "EncryptedDocMetaV2==",
      encryptedBlob: "EncryptedDocContentV2==",
      checksumSha256: "deadbeef5678",
      schemaVersion: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid recordType enum
  await assertFails(
    backupsCol.doc("bad_type_1").set({
      userId: ALICE_UID,
      recordType: "UNKNOWN_TYPE",
      encryptedPayload: "Cipher==",
      checksumSha256: "hash",
      schemaVersion: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // List subcollection
  await assertSucceeds(backupsCol.get());
});
