const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const OWNER_UID = "owner_clinic_1";
const BOB_UID = "bob_other_1";
const ADMIN_EMAIL = "abdulraman78dln@gmail.com";
const ADMIN_UID = "admin_super_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

function validBusinessPayload(ownerId, approvalStatus = "PENDING") {
  const ts = nowMinus(5000);
  return {
    ownerId,
    name: "Apollo Care Clinic",
    category: "HOSPITAL",
    city: "Bengaluru",
    area: "Indiranagar",
    address: "100 Feet Road, Indiranagar",
    businessPhone: "+91 80-4123-8900",
    openHours: "8:00 AM - 9:00 PM",
    description: "Multi-specialty clinic",
    branchName: "Main Branch",
    imageKey: "hospital",
    dailyTokenLimit: 100,
    avgServiceMinutes: 10,
    countersCount: 2,
    currentTokenNumber: 0,
    lastIssuedTokenNumber: 0,
    queueStatus: "OPEN",
    announcement: "",
    approvalStatus,
    ratingAvg: 4.8,
    ratingCount: 10,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTokenPayload(customerId, businessId, businessOwnerId, tokenNumber = 1) {
  const ts = nowMinus(3000);
  return {
    customerId,
    customerLabel: "Alice",
    businessId,
    businessName: "Apollo Care Clinic",
    businessOwnerId,
    businessCategory: "HOSPITAL",
    serviceId: "svc_1",
    serviceName: "General OPD",
    priceInr: 500,
    tokenNumber,
    tokenCode: "H-001",
    slotLabel: "Today • Next Available",
    queueType: "NORMAL",
    counterNumber: 1,
    status: "WAITING",
    paymentStatus: "PAY_AT_COUNTER",
    estimatedWaitMinutes: 0,
    notes: "",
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("businesses").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("tokens").where("customerId", "==", ALICE_UID).get());
});

test("User profile isolation and anti-escalation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowMinus(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      phone: "+91 9876543210",
      preferredLanguage: "en",
      elderlyMode: false,
      darkMode: false,
      favoriteBusinessIds: [],
      role: "customer",
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read/write blocked
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hijacked", updatedAt: nowMinus() }));

  // Owner cannot self-suspend or pass ghost fields
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ suspended: true, updatedAt: nowMinus() }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: nowMinus() }));

  // Valid preference update succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "hi",
      elderlyMode: true,
      updatedAt: nowMinus(),
    })
  );
});

test("Business registration moderation & verified admin approval", async () => {
  const owner = testEnv.authenticatedContext(OWNER_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();

  // Owner cannot self-approve
  await assertFails(owner.collection("businesses").doc("biz_1").set(validBusinessPayload(OWNER_UID, "APPROVED")));

  // Owner creates PENDING business
  await assertSucceeds(owner.collection("businesses").doc("biz_1").set(validBusinessPayload(OWNER_UID, "PENDING")));

  // Owner cannot approve own business
  await assertFails(owner.collection("businesses").doc("biz_1").update({ approvalStatus: "APPROVED", updatedAt: nowMinus() }));

  // Unverified email spoof rejected
  await assertFails(spoofAdmin.collection("businesses").doc("biz_1").update({ approvalStatus: "APPROVED", updatedAt: nowMinus() }));

  // Verified admin approves business
  await assertSucceeds(admin.collection("businesses").doc("biz_1").update({ approvalStatus: "APPROVED", updatedAt: nowMinus() }));

  // Approved business query succeeds for customer
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(alice.collection("businesses").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(alice.collection("businesses").get());
});

test("Smart Queue Token booking, counter increment, customer cancel, and owner call-next", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("businesses").doc("biz_1").set(validBusinessPayload(OWNER_UID, "APPROVED"));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID).firestore();

  // Customer atomically increments lastIssuedTokenNumber by 1 and creates token
  await assertSucceeds(
    alice.collection("businesses").doc("biz_1").update({
      lastIssuedTokenNumber: 1,
      updatedAt: nowMinus(),
    })
  );
  await assertSucceeds(
    alice.collection("tokens").doc("tok_1").set(validTokenPayload(ALICE_UID, "biz_1", OWNER_UID, 1))
  );

  // Customer cannot jump lastIssuedTokenNumber by more than 1
  await assertFails(
    alice.collection("businesses").doc("biz_1").update({
      lastIssuedTokenNumber: 5,
      updatedAt: nowMinus(),
    })
  );

  // Cross-customer snooping / hijacking blocked
  await assertFails(bob.collection("tokens").doc("tok_1").get());
  await assertFails(bob.collection("tokens").doc("tok_1").update({ status: "CANCELLED", updatedAt: nowMinus() }));

  // Customer cannot call themselves SERVING
  await assertFails(alice.collection("tokens").doc("tok_1").update({ status: "SERVING", updatedAt: nowMinus() }));

  // Customer filtered query succeeds; unfiltered query fails
  await assertSucceeds(alice.collection("tokens").where("customerId", "==", ALICE_UID).get());
  await assertFails(alice.collection("tokens").get());

  // Business owner filtered query succeeds and can mark SERVING & COMPLETED
  await assertSucceeds(owner.collection("tokens").where("businessOwnerId", "==", OWNER_UID).get());
  await assertSucceeds(
    owner.collection("tokens").doc("tok_1").update({
      status: "SERVING",
      estimatedWaitMinutes: 0,
      updatedAt: nowMinus(),
    })
  );
  await assertSucceeds(
    owner.collection("tokens").doc("tok_1").update({
      status: "COMPLETED",
      updatedAt: nowMinus(),
    })
  );

  // Terminal state lock: owner cannot modify COMPLETED token
  await assertFails(
    owner.collection("tokens").doc("tok_1").update({
      status: "WAITING",
      updatedAt: nowMinus(),
    })
  );
});

test("Reviews, reports, and platform settings RBAC", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("businesses").doc("biz_1").set(validBusinessPayload(OWNER_UID, "APPROVED"));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = nowMinus(4000);

  await assertSucceeds(
    alice.collection("reviews").doc("rev_1").set({
      businessId: "biz_1",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      comment: "Very fast digital token experience!",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("reports").doc("rpt_1").set({
      userId: ALICE_UID,
      reporterName: "Alice",
      businessId: "biz_1",
      businessName: "Apollo Care Clinic",
      reason: "Queue paused without notice for 30 minutes.",
      status: "OPEN",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot resolve report or change platform settings
  await assertFails(alice.collection("reports").doc("rpt_1").update({ status: "RESOLVED", adminNote: "fake", updatedAt: nowMinus() }));
  await assertFails(
    alice.collection("platform_settings").doc("global").set({
      announcementBanner: "Hacked",
      maintenanceMode: false,
      subscriptionsEnabled: false,
      supportPhone: "+91 0",
      updatedAt: ts,
    })
  );

  // Verified admin can resolve report & update settings
  await assertSucceeds(
    admin.collection("reports").doc("rpt_1").update({
      status: "RESOLVED",
      adminNote: "Warned clinic manager",
      updatedAt: nowMinus(),
    })
  );
  await assertSucceeds(
    admin.collection("platform_settings").doc("global").set({
      announcementBanner: "Welcome to SmartToken 360!",
      maintenanceMode: false,
      subscriptionsEnabled: false,
      supportPhone: "+91 1800-360-0360",
      updatedAt: ts,
    })
  );
});
