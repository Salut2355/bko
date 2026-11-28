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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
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

test("Unauthenticated user: cannot read or write user root or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Intruder",
      email: "intruder@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payments")
      .doc("pay_1")
      .set({
        recordId: "pay_1",
        chargeId: "chg_1",
        studentId: "stu_1",
        studentName: "Awa",
        amount: 5000,
        date: "2026-11-01",
        method: "Espèces",
        reference: "",
        paperReceipt: "",
        receivedAt: "2026-11-01T10:00:00Z",
        digitalReceiptNumber: "010",
        cancelled: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's data", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      createdAt: ts,
      updatedAt: ts,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("students")
      .doc("stu_bob")
      .set({
        recordId: "stu_bob",
        name: "Kouassi Yao",
        level: "CM2",
        parent: "Mme Yao",
        phone: "0700000000",
        group: "G1",
        startDate: "2026-10-01",
        createdAtIso: "2026-10-01T08:00:00Z",
        levelHistory: [{ level: "CM2", effectiveFrom: "2026-10-01" }],
        billingHistoryVerified: true,
        archived: false,
        registrationExempted: false,
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("students").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("students")
      .doc("stu_bob")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("students")
      .doc("stu_bob")
      .update({ name: "Hijacked", updatedAt: pastDate() })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("students")
      .doc("stu_bob")
      .delete()
  );
});

test("UserAccount: valid create & partial update succeed; future timestamp & immutable changes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Directrice Cap Savoir",
      email: "dir@capsavoir.ci",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Direction Yopougon",
      email: "dir@capsavoir.ci",
      updatedAt: pastDate(),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc("alice_future").set({
      userId: "alice_future",
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );
});

test("Students & Charges: Kotlin-mirrored create/update, sanitized doc IDs, and bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const studentsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("students");

  await assertSucceeds(
    studentsRef.doc("stu_1").set({
      recordId: "stu_1",
      name: "Awa Koné",
      level: "3e",
      parent: "M. Koné",
      phone: "0701020304",
      group: "G2",
      startDate: "2026-10-01",
      createdAtIso: "2026-10-01T09:00:00Z",
      levelHistory: [{ level: "3e", effectiveFrom: "2026-10-01" }],
      billingHistoryVerified: true,
      archived: false,
      registrationExempted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Archive update adds archivedAt
  await assertSucceeds(
    studentsRef.doc("stu_1").update({
      name: "Awa Koné",
      level: "3e",
      parent: "M. Koné",
      phone: "0701020304",
      group: "G2",
      startDate: "2026-10-01",
      levelHistory: [{ level: "3e", effectiveFrom: "2026-10-01" }],
      billingHistoryVerified: true,
      archived: true,
      archivedAt: "2026-11-15T12:00:00Z",
      registrationExempted: false,
      updatedAt: pastDate(),
    })
  );

  // Reject extra `@DocumentId`-style `id` key
  await assertFails(
    studentsRef.doc("stu_2").set({
      id: "stu_2",
      recordId: "stu_2",
      name: "Bad Field",
      level: "CM2",
      parent: "",
      phone: "",
      group: "G1",
      startDate: "2026-10-01",
      createdAtIso: "2026-10-01T09:00:00Z",
      levelHistory: [],
      billingHistoryVerified: true,
      archived: false,
      registrationExempted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable recordId tamper
  await assertFails(
    studentsRef.doc("stu_1").update({
      recordId: "stu_other",
      updatedAt: pastDate(),
    })
  );

  // Charges: sanitized ID succeeds, raw colon ID fails isValidId()
  const chargesRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("charges");
  await assertSucceeds(
    chargesRef.doc("stu_1_tuition_2026-10-01").set({
      recordId: "stu_1:tuition:2026-10-01",
      studentId: "stu_1",
      studentName: "Awa Koné",
      kind: "tuition",
      label: "Mensualité 3e",
      amount: 10000,
      periodStart: "2026-10-01",
      dueDate: "2026-10-01",
      graceUntil: "2026-10-16",
      level: "3e",
      createdAtIso: "2026-10-01T09:05:00Z",
      cancelled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    chargesRef.doc("stu_1:tuition:2026-10-01").set({
      recordId: "stu_1:tuition:2026-10-01",
      studentId: "stu_1",
      studentName: "Awa Koné",
      kind: "tuition",
      label: "Mensualité 3e",
      amount: 10000,
      periodStart: "2026-10-01",
      dueDate: "2026-10-01",
      graceUntil: "2026-10-16",
      createdAtIso: "2026-10-01T09:05:00Z",
      cancelled: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Attendance & Prospects: create/update & invalid enum rejections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  const attRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("attendance");
  await assertSucceeds(
    attRef.doc("att_2026-11-01_G1").set({
      recordId: "att_2026-11-01_G1",
      date: "2026-11-01",
      group: "G1",
      sessionStatus: "completed",
      entries: [
        {
          studentId: "stu_1",
          studentName: "Awa Koné",
          status: "present",
          reason: "",
        },
      ],
      createdAtIso: "2026-11-01T16:00:00Z",
      updatedAtIso: "2026-11-01T16:00:00Z",
      revisions: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    attRef.doc("att_2026-11-01_G1").update({
      sessionStatus: "completed",
      entries: [
        {
          studentId: "stu_1",
          studentName: "Awa Koné",
          status: "late",
          reason: "transport",
        },
      ],
      updatedAtIso: "2026-11-01T16:15:00Z",
      revisions: [
        {
          changedAt: "2026-11-01T16:15:00Z",
          sessionStatus: "completed",
          entries: [],
        },
      ],
      updatedAt: pastDate(),
    })
  );

  await assertFails(
    attRef.doc("att_bad").set({
      recordId: "att_bad",
      date: "2026-11-01",
      group: "G1",
      sessionStatus: "invalid_status",
      entries: [],
      createdAtIso: "2026-11-01T16:00:00Z",
      updatedAtIso: "2026-11-01T16:00:00Z",
      revisions: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  const prospectRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("prospects");
  await assertSucceeds(
    prospectRef.doc("prosp_1").set({
      recordId: "prosp_1",
      name: "Bamba Karim",
      phone: "0501020304",
      level: "6e",
      group: "G2",
      status: "À contacter",
      createdAtIso: "2026-11-01T10:00:00Z",
      updatedAtIso: "2026-11-01T10:00:00Z",
      notesSummary: "Parent intéressé",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    prospectRef.doc("prosp_1").update({
      name: "Bamba Karim",
      phone: "0501020304",
      level: "6e",
      group: "G2",
      status: "Inscrit",
      updatedAtIso: "2026-11-02T10:00:00Z",
      convertedStudentId: "stu_1",
      notesSummary: "Parent intéressé",
      updatedAt: pastDate(),
    })
  );
});

test("Payments: create, single compensatory cancel, and rejection of double cancel or tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const payRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("payments")
    .doc("pay_1");

  await assertSucceeds(
    payRef.set({
      recordId: "pay_1",
      chargeId: "stu_1:tuition:2026-10-01",
      studentId: "stu_1",
      studentName: "Awa Koné",
      amount: 10000,
      appliedAmount: 10000,
      creditAmount: 0,
      date: "2026-11-01",
      method: "Wave",
      reference: "WV-987654",
      paperReceipt: "",
      receivedAt: "2026-11-01T12:00:00Z",
      digitalReceiptNumber: "010",
      cancelled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Tampering amount must fail
  await assertFails(
    payRef.update({
      amount: 5000,
      updatedAt: pastDate(),
    })
  );

  // Valid single compensatory cancellation succeeds
  await assertSucceeds(
    payRef.update({
      cancelled: true,
      cancelledAt: "2026-11-02T09:00:00Z",
      cancellationReason: "Doublon saisi par erreur",
      updatedAt: pastDate(),
    })
  );

  // Second cancellation / uncancel must fail
  await assertFails(
    payRef.update({
      cancelled: false,
      cancelledAt: "",
      cancellationReason: "Restauration",
      updatedAt: pastDate(),
    })
  );
});

test("Immutable ledger records & auditEvents: create succeeds, update always denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  const checks = [
    [
      "refunds",
      "ref_1",
      {
        recordId: "ref_1",
        paymentId: "pay_1",
        creditId: "cred_1",
        chargeId: "chg_1",
        studentId: "stu_1",
        studentName: "Awa Koné",
        amount: 2000,
        creditAmount: 2000,
        chargeAmount: 0,
        date: "2026-11-02",
        method: "Espèces",
        reference: "",
        reason: "Trop perçu",
        createdAtIso: "2026-11-02T10:00:00Z",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "credits",
      "cred_1",
      {
        recordId: "cred_1",
        paymentId: "pay_1",
        studentId: "stu_1",
        studentName: "Awa Koné",
        amount: 2000,
        createdAtIso: "2026-11-01T12:00:00Z",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "creditApplications",
      "capp_1",
      {
        recordId: "capp_1",
        creditId: "cred_1",
        studentId: "stu_1",
        chargeId: "chg_2",
        amount: 2000,
        appliedAt: "2026-11-05T10:00:00Z",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "expenses",
      "exp_1",
      {
        recordId: "exp_1",
        label: "Achat craies",
        category: "Fournitures",
        amount: 3500,
        date: "2026-11-03",
        method: "Espèces",
        reference: "",
        evidence: "",
        createdAtIso: "2026-11-03T11:00:00Z",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "inflows",
      "inf_1",
      {
        recordId: "inf_1",
        label: "Vente annales",
        amount: 4000,
        date: "2026-11-03",
        source: "Librairie",
        createdAtIso: "2026-11-03T12:00:00Z",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "prospectNotes",
      "pnote_1",
      {
        recordId: "pnote_1",
        prospectId: "prosp_1",
        note: "Rappeler demain matin",
        createdAtIso: "2026-11-01T10:05:00Z",
        actor: "Direction",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "billingBaselines",
      "base_1",
      {
        recordId: "base_1",
        studentId: "stu_1",
        studentName: "Awa Koné",
        anchorDate: "2026-09-01",
        firstBillPeriod: "2026-11-01",
        level: "3e",
        registrationStatus: "paid",
        openingBalance: 0,
        evidence: "Cahier page 4",
        reconciledAt: "2026-11-01T08:00:00Z",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "groupAssignments",
      "gass_1",
      {
        recordId: "gass_1",
        studentId: "stu_1",
        studentName: "Awa Koné",
        groupCode: "G2",
        effectiveFrom: "2026-10-01",
        reason: "Inscription initiale",
        recordedAt: "2026-10-01T09:00:00Z",
        createdAt: created,
        updatedAt: created,
      },
    ],
    [
      "auditEvents",
      "aud_1",
      {
        recordId: "aud_1",
        timestampIso: "2026-11-01T12:00:00Z",
        actor: "Direction",
        role: "admin",
        action: "RECORD_PAYMENT",
        entityType: "payment",
        entityId: "pay_1",
        summary: "Paiement enregistré",
        reason: "",
        createdAt: created,
        updatedAt: created,
      },
    ],
  ];

  for (const [col, docId, payload] of checks) {
    const ref = userDoc.collection(col).doc(docId);
    await assertSucceeds(ref.set(payload));
    await assertFails(ref.update({ updatedAt: pastDate() }));
  }
});

test("GroupConfigs & CenterSettings: valid creates/updates, strict bounds & local PIN exclusion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userDoc.collection("groupConfigs").doc("group_g1").set({
      recordId: "group_g1",
      code: "G1",
      legacyKeys: ["G1"],
      label: "Groupe G1",
      scheduleDays: [1, 3, 5],
      scheduleText: "Lun · Mer · Ven",
      hours: "16 h – 18 h",
      teacherName: "M. Touré",
      capacity: 25,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    userDoc.collection("groupConfigs").doc("group_bad").set({
      recordId: "group_bad",
      code: "G2",
      legacyKeys: [],
      label: "Groupe G2",
      scheduleDays: [2, 4],
      scheduleText: "Mar · Jeu",
      hours: "16 h – 18 h",
      teacherName: "",
      capacity: 0, // invalid <= 0
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("centerSettings").doc("default").set({
      recordId: "default",
      centerName: "CAP SAVOIR",
      centerSubtitle: "Yopougon Siporex",
      phone: "0700000000",
      receiptPrefix: "REC",
      registrationFee: 2000,
      primaryMonthlyFee: 5000,
      collegeMonthlyFee: 10000,
      graceDays: 15,
      nextReceiptSequence: 10,
      activeRole: "admin",
      activeActorName: "Direction",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("centerSettings").doc("default").update({
      centerName: "CAP SAVOIR",
      centerSubtitle: "Yopougon Siporex",
      phone: "0700000000",
      receiptPrefix: "REC",
      registrationFee: 2000,
      primaryMonthlyFee: 5000,
      collegeMonthlyFee: 10000,
      graceDays: 15,
      nextReceiptSequence: 11,
      activeRole: "finance",
      activeActorName: "Comptable",
      updatedAt: pastDate(),
    })
  );

  // Reject device-local pinHash leakage to cloud
  await assertFails(
    userDoc.collection("centerSettings").doc("default_pin").set({
      recordId: "default",
      centerName: "CAP SAVOIR",
      centerSubtitle: "Yopougon Siporex",
      phone: "0700000000",
      receiptPrefix: "REC",
      registrationFee: 2000,
      primaryMonthlyFee: 5000,
      collegeMonthlyFee: 10000,
      graceDays: 15,
      nextReceiptSequence: 10,
      activeRole: "admin",
      activeActorName: "Direction",
      pinHash: "secret_hash",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid role enum
  await assertFails(
    userDoc.collection("centerSettings").doc("default").update({
      activeRole: "superadmin",
      updatedAt: pastDate(),
    })
  );
});
