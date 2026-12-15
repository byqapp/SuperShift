const { readFileSync } = require("node:fs");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-supershi-86944830-4bee-43aa-8ac7-d4994b11da1c";
const OWNER_UID = "uid-owner-1";
const OWNER_EMAIL = "byqapp@gmail.com";
const LEGACY_EMAIL = "rezki.dp08@gmail.com";
const ADMIN_EMAIL = "admin.ops@example.com";
const ADMIN_UID = "uid-admin-1";
const USER1_UID = "uid-user-1";
const USER1_EMAIL = "worker1@example.com";
const USER2_UID = "uid-user-2";
const USER2_EMAIL = "worker2@example.com";

let testEnv;

function ownerCtx() {
  return testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  });
}

function unverifiedOwnerCtx() {
  return testEnv.authenticatedContext("uid-fake-owner", {
    email: OWNER_EMAIL,
    email_verified: false,
  });
}

function legacyRezkiCtx() {
  return testEnv.authenticatedContext("uid-legacy-rezki", {
    email: LEGACY_EMAIL,
    email_verified: true,
  });
}

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function userCtx(uid, email) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      rules: readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

test("Unauthenticated users are denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.doc("system_config/feature_flags").get());
  await assertFails(unauthDb.doc(`users/${USER1_UID}`).get());
  await assertFails(unauthDb.doc(`registered_users/${USER1_UID}`).get());
  await assertFails(unauthDb.doc(`admin_accounts/${ADMIN_EMAIL}`).get());
});

test("User private data enforces strict uid ownership", async () => {
  const db1 = userCtx(USER1_UID, USER1_EMAIL).firestore();
  const db2 = userCtx(USER2_UID, USER2_EMAIL).firestore();

  await assertSucceeds(
    db1.doc(`users/${USER1_UID}`).set({
      uid: USER1_UID,
      email: USER1_EMAIL,
      coinBalance: 5,
    })
  );
  await assertSucceeds(
    db1.doc(`users/${USER1_UID}/attendance_logs/2026-11-29`).set({
      dateIso: "2026-11-29",
      present: true,
    })
  );

  await assertFails(db2.doc(`users/${USER1_UID}`).get());
  await assertFails(db2.doc(`users/${USER1_UID}/attendance_logs/2026-11-29`).get());
  await assertFails(
    db2.doc(`users/${USER1_UID}`).set({
      uid: USER1_UID,
      email: USER1_EMAIL,
      coinBalance: 999,
    })
  );
});

test("Owner byqapp@gmail.com requires verified email; legacy rezki.dp08@gmail.com gets zero owner privileges", async () => {
  const verifiedOwnerDb = ownerCtx().firestore();
  const unverifiedOwnerDb = unverifiedOwnerCtx().firestore();
  const legacyDb = legacyRezkiCtx().firestore();

  await assertSucceeds(
    verifiedOwnerDb.doc("system_config/feature_flags").set({
      key: "feature_flags",
      payloadJson: "{}",
      updatedByEmail: OWNER_EMAIL,
      updatedAtMillis: Date.now(),
    })
  );

  await assertFails(
    unverifiedOwnerDb.doc("system_config/feature_flags").set({
      key: "feature_flags",
      payloadJson: "{}",
    })
  );

  await assertFails(
    legacyDb.doc("system_config/feature_flags").set({
      key: "feature_flags",
      payloadJson: "{}",
    })
  );

  await assertFails(
    legacyDb.doc(`admin_accounts/${ADMIN_EMAIL}`).set({
      email: ADMIN_EMAIL,
      role: "ADMIN",
      status: "ACTIVE",
      permissions: ["VIEW_DASHBOARD"],
    })
  );
});

test("Owner cannot create admin_accounts for byqapp@gmail.com or OWNER_DEVELOPER role", async () => {
  const ownerDb = ownerCtx().firestore();

  await assertFails(
    ownerDb.doc(`admin_accounts/${OWNER_EMAIL}`).set({
      email: OWNER_EMAIL,
      role: "ADMIN",
      status: "ACTIVE",
      permissions: ["VIEW_DASHBOARD"],
    })
  );

  await assertFails(
    ownerDb.doc(`admin_accounts/${ADMIN_EMAIL}`).set({
      email: ADMIN_EMAIL,
      role: "OWNER_DEVELOPER",
      status: "ACTIVE",
      permissions: ["VIEW_DASHBOARD"],
    })
  );

  await assertSucceeds(
    ownerDb.doc(`admin_accounts/${ADMIN_EMAIL}`).set({
      email: ADMIN_EMAIL,
      role: "ADMIN_OPERATIONAL",
      status: "ACTIVE",
      permissions: ["VIEW_TICKETS", "RESPOND_TICKETS", "VIEW_USERS"],
    })
  );
});

test("Admin permissions are enforced dynamically from admin_accounts doc status and permissions array", async () => {
  const ownerDb = ownerCtx().firestore();
  const adminDb = adminCtx().firestore();
  const u1Db = userCtx(USER1_UID, USER1_EMAIL).firestore();

  await assertSucceeds(
    ownerDb.doc(`admin_accounts/${ADMIN_EMAIL}`).set({
      email: ADMIN_EMAIL,
      role: "ADMIN_OPERATIONAL",
      status: "ACTIVE",
      permissions: ["VIEW_USERS", "CHANGE_USER_STATUS", "VIEW_TICKETS", "RESPOND_TICKETS"],
    })
  );

  await assertSucceeds(
    u1Db.doc(`registered_users/${USER1_UID}`).set({
      uid: USER1_UID,
      email: USER1_EMAIL,
      accountStatus: "ACTIVE",
      restrictionReason: "",
    })
  );
  await assertSucceeds(
    u1Db.doc("support_tickets/tkt_1").set({
      id: "tkt_1",
      userId: USER1_UID,
      userEmail: USER1_EMAIL,
      title: "Need help",
      description: "Issue desc",
      status: "OPEN",
      adminResponse: "",
    })
  );

  await assertSucceeds(adminDb.collection("registered_users").get());
  await assertSucceeds(
    adminDb.doc("support_tickets/tkt_1").update({
      adminResponse: "We are checking this.",
      respondedByEmail: ADMIN_EMAIL,
      updatedAtMillis: Date.now(),
    })
  );
  await assertFails(
    adminDb.doc("support_tickets/tkt_1").update({
      status: "CLOSED",
    })
  );
  await assertFails(
    adminDb.doc(`registered_users/${USER1_UID}`).update({
      accountStatus: "SUSPENDED",
      restrictionReason: "Test",
      updatedAtMillis: Date.now(),
    })
  );
  await assertSucceeds(
    adminDb.doc(`registered_users/${USER1_UID}`).update({
      accountStatus: "RESTRICTED",
      restrictionReason: "Violation",
      updatedAtMillis: Date.now(),
    })
  );
  await assertFails(
    adminDb.doc("app_announcements/ann_1").set({
      id: "ann_1",
      title: "Hi",
      body: "Body",
      isActive: true,
    })
  );

  // Disable Admin -> previously granted reads/writes now denied immediately
  await assertSucceeds(
    ownerDb.doc(`admin_accounts/${ADMIN_EMAIL}`).update({
      status: "DISABLED",
    })
  );
  await assertFails(adminDb.collection("registered_users").get());
  await assertFails(
    adminDb.doc("support_tickets/tkt_1").update({
      adminResponse: "Should fail",
    })
  );
});

test("Regular users cannot self-escalate status, cannot list all tickets, and can only list own scoped queries", async () => {
  const u1Db = userCtx(USER1_UID, USER1_EMAIL).firestore();
  const u2Db = userCtx(USER2_UID, USER2_EMAIL).firestore();

  await assertFails(
    u1Db.doc(`registered_users/${USER1_UID}`).set({
      uid: USER1_UID,
      email: USER1_EMAIL,
      accountStatus: "RESTRICTED",
      restrictionReason: "Fake",
    })
  );

  await assertSucceeds(
    u1Db.doc(`registered_users/${USER1_UID}`).set({
      uid: USER1_UID,
      email: USER1_EMAIL,
      accountStatus: "ACTIVE",
      restrictionReason: "",
    })
  );

  await assertSucceeds(
    u1Db.doc("support_tickets/tkt_u1").set({
      id: "tkt_u1",
      userId: USER1_UID,
      title: "Ticket U1",
      description: "Details",
      status: "OPEN",
      adminResponse: "",
    })
  );

  await assertFails(u1Db.collection("support_tickets").get());
  await assertSucceeds(
    u1Db.collection("support_tickets").where("userId", "==", USER1_UID).get()
  );
  await assertFails(
    u2Db.collection("support_tickets").where("userId", "==", USER1_UID).get()
  );
});

test("Atomic voucher redemption succeeds once per user and blocks duplicate/arbitrary tampering", async () => {
  const ownerDb = ownerCtx().firestore();
  const u1Db = userCtx(USER1_UID, USER1_EMAIL).firestore();

  await assertSucceeds(
    ownerDb.doc("promo_vouchers/WELCOME10").set({
      id: "WELCOME10",
      code: "WELCOME10",
      title: "Bonus 10",
      bonusCoins: 10,
      maxRedemptions: 5,
      usedCount: 0,
      isActive: true,
    })
  );

  await assertFails(u1Db.collection("promo_vouchers").get());
  await assertSucceeds(u1Db.doc("promo_vouchers/WELCOME10").get());

  await assertFails(
    u1Db.doc("promo_vouchers/WELCOME10").update({ usedCount: 1 })
  );

  await assertSucceeds(
    u1Db.runTransaction(async (tx) => {
      const vRef = u1Db.doc("promo_vouchers/WELCOME10");
      const rRef = u1Db.doc(`voucher_redemptions/${USER1_UID}_WELCOME10`);
      const snap = await tx.get(vRef);
      tx.set(rRef, {
        id: `${USER1_UID}_WELCOME10`,
        userId: USER1_UID,
        voucherId: "WELCOME10",
        code: "WELCOME10",
        bonusCoins: 10,
        redeemedAtMillis: Date.now(),
      });
      tx.update(vRef, { usedCount: snap.data().usedCount + 1 });
    })
  );

  await assertFails(
    u1Db.doc(`voucher_redemptions/${USER1_UID}_WELCOME10`).set({
      id: `${USER1_UID}_WELCOME10`,
      userId: USER1_UID,
      voucherId: "WELCOME10",
      code: "WELCOME10",
      bonusCoins: 10,
      redeemedAtMillis: Date.now(),
    })
  );
});

test("Audit logs and backups are append-only", async () => {
  const ownerDb = ownerCtx().firestore();

  await assertSucceeds(
    ownerDb.doc("admin_activity_logs/log_1").set({
      id: "log_1",
      actorUid: OWNER_UID,
      actorEmail: OWNER_EMAIL,
      actionType: "TEST",
      summary: "Created log",
      timestampMillis: Date.now(),
    })
  );
  await assertFails(
    ownerDb.doc("admin_activity_logs/log_1").update({ summary: "Tampered" })
  );
  await assertFails(ownerDb.doc("admin_activity_logs/log_1").delete());
});

test("User custom_shift_patterns enforces strict ownerUid, cycleCount (2..5), and cross-user isolation", async () => {
  const u1Db = userCtx(USER1_UID, USER1_EMAIL).firestore();
  const u2Db = userCtx(USER2_UID, USER2_EMAIL).firestore();

  const validPattern = {
    id: "pat_custom_1",
    ownerUid: USER1_UID,
    version: 1,
    name: "Shift Pabrik A",
    schedulesJson: "[]",
    cycleCount: 3,
    startDateIso: "2026-12-01",
    isApplied: true,
    createdAtMillis: Date.now(),
    updatedAtMillis: Date.now(),
  };

  await assertSucceeds(
    u1Db.doc(`users/${USER1_UID}/custom_shift_patterns/pat_custom_1`).set(validPattern)
  );
  await assertSucceeds(
    u1Db.doc(`users/${USER1_UID}/custom_shift_patterns/pat_custom_1`).get()
  );

  // Cross-user read/write must fail
  await assertFails(
    u2Db.doc(`users/${USER1_UID}/custom_shift_patterns/pat_custom_1`).get()
  );
  await assertFails(
    u2Db.doc(`users/${USER1_UID}/custom_shift_patterns/pat_custom_1`).set({
      ...validPattern,
      ownerUid: USER2_UID,
    })
  );

  // Mismatched ownerUid or invalid cycleCount must fail
  await assertFails(
    u1Db.doc(`users/${USER1_UID}/custom_shift_patterns/pat_bad_uid`).set({
      ...validPattern,
      id: "pat_bad_uid",
      ownerUid: USER2_UID,
    })
  );
  await assertFails(
    u1Db.doc(`users/${USER1_UID}/custom_shift_patterns/pat_bad_cycle`).set({
      ...validPattern,
      id: "pat_bad_cycle",
      cycleCount: 1,
    })
  );

  // Optional manualPayAmount validation on manual_ot_logs
  await assertSucceeds(
    u1Db.doc(`users/${USER1_UID}/manual_ot_logs/ot_1`).set({
      cloudId: "ot_1",
      workDateIso: "2026-12-01",
      manualPayAmount: 150000,
    })
  );
  await assertFails(
    u1Db.doc(`users/${USER1_UID}/manual_ot_logs/ot_bad`).set({
      cloudId: "ot_bad",
      workDateIso: "2026-12-01",
      manualPayAmount: -500,
    })
  );
});

test("Account deletion requests require explicit consent checklist, preserve consent fields, and are readable by Owner/Admin", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const u1Db = userCtx(USER1_UID, USER1_EMAIL).firestore();
  const u2Db = userCtx(USER2_UID, USER2_EMAIL).firestore();
  const ownerDb = ownerCtx().firestore();
  const adminDb = adminCtx().firestore();

  // Seed admin with VIEW_USERS & UPDATE_TICKET_STATUS
  await assertSucceeds(
    ownerDb.doc(`admin_accounts/${ADMIN_EMAIL}`).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      role: "ADMIN_OPERATIONAL",
      status: "ACTIVE",
      permissions: ["VIEW_USERS", "VIEW_TICKETS", "UPDATE_TICKET_STATUS"],
    })
  );

  const now = Date.now();
  const validPayload = {
    id: "del_req_1",
    userId: USER1_UID,
    userEmail: USER1_EMAIL,
    userName: "Worker One",
    consentAccepted: true,
    consentText: "Saya menyetujui penghapusan akun Google yang terhubung di aplikasi ini beserta seluruh data terkait.",
    consentAcceptedAtMillis: now,
    accountScope: "GOOGLE_CONNECTED_ACCOUNT",
    status: "COMPLETED",
    deletedCloudAndLocal: true,
    adminNote: "",
    processedByEmail: "",
    createdAtMillis: now,
    updatedAtMillis: now,
  };

  // Unauthenticated cannot create or list
  await assertFails(unauthDb.doc("account_deletion_requests/del_req_unauth").set(validPayload));
  await assertFails(unauthDb.collection("account_deletion_requests").get());

  // Reject missing/false consentAccepted
  await assertFails(
    u1Db.doc("account_deletion_requests/del_req_no_consent").set({
      ...validPayload,
      id: "del_req_no_consent",
      consentAccepted: false,
    })
  );

  // Reject spoofing another userId
  await assertFails(
    u2Db.doc("account_deletion_requests/del_req_spoof").set({
      ...validPayload,
      id: "del_req_spoof",
    })
  );

  // Valid user submission with consent checklist checked succeeds
  await assertSucceeds(
    u1Db.doc("account_deletion_requests/del_req_1").set(validPayload)
  );

  // Another regular user cannot read user1's deletion request
  await assertFails(u2Db.doc("account_deletion_requests/del_req_1").get());
  await assertFails(u2Db.collection("account_deletion_requests").get());

  // Regular user cannot tamper with or delete their consent record
  await assertFails(
    u1Db.doc("account_deletion_requests/del_req_1").update({ consentAccepted: false })
  );
  await assertFails(u1Db.doc("account_deletion_requests/del_req_1").delete());

  // Owner and authorized Admin can read reports for Developer Center
  await assertSucceeds(ownerDb.collection("account_deletion_requests").get());
  await assertSucceeds(adminDb.collection("account_deletion_requests").get());

  // Admin with UPDATE_TICKET_STATUS can mark status REVIEWED and add adminNote without modifying consent
  await assertSucceeds(
    adminDb.doc("account_deletion_requests/del_req_1").update({
      status: "REVIEWED",
      adminNote: "Persetujuan user terverifikasi.",
      processedByEmail: ADMIN_EMAIL,
      updatedAtMillis: now + 1000,
    })
  );

  // Admin cannot tamper with immutable consentAccepted / consentText fields
  await assertFails(
    adminDb.doc("account_deletion_requests/del_req_1").update({
      consentAccepted: false,
    })
  );
});


