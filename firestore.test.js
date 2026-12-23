const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUST_UID = "customer_123";
const OTHER_UID = "customer_999";
const DRIVER_UID = "driver_456";
const DRIVER_EMAIL = "agus.driver@bumenbio.id";
const DRIVER_KEY = DRIVER_EMAIL.toLowerCase().replace(/@/g, "_at_").replace(/\./g, "_dot_");
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "bukanrendy@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, role = "customer", email = `${uid}@gmail.com`, balance = 0) {
  const now = new Date(Date.now() - 2000);
  return {
    uid,
    displayName: "Budi Santoso",
    email,
    phone: "08123456789",
    role,
    vehiclePlate: role === "driver" ? "B 1234 BBJ" : "",
    vehicleType: role === "driver" ? "Motor Box" : "",
    bankName: "BCA",
    bankAccount: "1234567890",
    balance,
    driverAvailable: false,
    currentLat: -6.2088,
    currentLng: 106.8456,
    createdAt: now,
    updatedAt: now,
  };
}

function validDriverPresence(driverId, available = true) {
  return {
    driverId,
    displayName: "Agus Driver",
    vehiclePlate: "B 8888 BBJ",
    vehicleType: "Mobil Pickup",
    driverAvailable: available,
    currentLat: -6.21,
    currentLng: 106.84,
    completedPickups: 0,
    updatedAt: new Date(Date.now() - 1000),
  };
}

function validOrderPayload(customerId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    orderCode: "BBJ-261222-101",
    customerId,
    customerName: "Budi Santoso",
    customerPhone: "08123456789",
    pickupAddress: "Jl. Jenderal Sudirman No. 12, Jakarta",
    pickupLat: -6.2088,
    pickupLng: 106.8456,
    estimatedLiters: 108,
    estimatedJerigen: 6,
    pricingUnit: "jerigen",
    appliedPricePerLiter: 8500,
    appliedPricePerJerigen: 155000,
    estimatedTotal: 930000,
    scheduleLabel: "H+2 · Berangkat 08.30",
    notes: "Jerigen ada di belakang dapur",
    hasWeighProof: false,
    customerApprovedWeigh: false,
    payoutMethod: "BCA · 1234567890",
    status: "searching",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPricingPayload(overrides = {}) {
  return {
    pricePerLiter: 8500,
    pricePerJerigen: 155000,
    litersPerJerigen: 18,
    minJerigen: 5,
    minLiters: 100,
    promoBannerTitle: "Promo Akhir Tahun",
    promoBannerSubtitle: "Bonus harga spesial!",
    adminWhatsapp: "6281234567890",
    updatedBy: ADMIN_EMAIL,
    updatedAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

function validWithdrawalPayload(customerId, amount = 50000, overrides = {}) {
  const now = new Date(Date.now() - 1500);
  return {
    reqCode: "WD-261222-101",
    customerId,
    customerName: "Budi Santoso",
    amount,
    payoutMethod: "BCA · 1234567890",
    status: "pending",
    proofRef: "",
    verifiedBy: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("pricing").doc("current").get());
  await assertFails(db.collection("driver_whitelist").doc(DRIVER_KEY).get());
  await assertFails(db.collection("users").doc(CUST_UID).get());
  await assertFails(db.collection("drivers").doc(DRIVER_UID).get());
  await assertFails(db.collection("orders").where("customerId", "==", CUST_UID).get());
  await assertFails(db.collection("orders").doc("ord_1").collection("proofs").doc("weigh").get());
  await assertFails(db.collection("withdrawals").where("customerId", "==", CUST_UID).get());
  await assertFails(db.collection("orders").doc("ord_1").set(validOrderPayload(CUST_UID)));
});

test("Private driver_whitelist isolation and emailKey matching", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const drvDb = testEnv.authenticatedContext(DRIVER_UID, { email: DRIVER_EMAIL, email_verified: true }).firestore();
  const unverifiedDrvDb = testEnv.authenticatedContext(DRIVER_UID, { email: DRIVER_EMAIL, email_verified: false }).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID, { email: "cust@gmail.com", email_verified: true }).firestore();

  const entry = {
    email: DRIVER_EMAIL,
    updatedBy: ADMIN_EMAIL,
    updatedAt: new Date(Date.now() - 1000),
  };

  // Non-admin cannot write whitelist
  await assertFails(custDb.collection("driver_whitelist").doc(DRIVER_KEY).set(entry));
  // Admin cannot write mismatched key
  await assertFails(adminDb.collection("driver_whitelist").doc("wrong_key").set(entry));
  // Admin writes valid whitelist entry
  await assertSucceeds(adminDb.collection("driver_whitelist").doc(DRIVER_KEY).set(entry));

  // Verified whitelisted driver can get ONLY their own key, cannot list
  await assertSucceeds(drvDb.collection("driver_whitelist").doc(DRIVER_KEY).get());
  await assertFails(drvDb.collection("driver_whitelist").get());

  // Unverified email cannot get own whitelist doc
  await assertFails(unverifiedDrvDb.collection("driver_whitelist").doc(DRIVER_KEY).get());

  // Other customer cannot get driver's whitelist entry or list whitelist
  await assertFails(custDb.collection("driver_whitelist").doc(DRIVER_KEY).get());
  await assertFails(custDb.collection("driver_whitelist").get());

  // Admin can list whitelist
  await assertSucceeds(adminDb.collection("driver_whitelist").get());
});

test("User profile isolation, driver role whitelist enforcement, and email immutability", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID, { email: "cust@gmail.com", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@gmail.com", email_verified: true }).firestore();
  const drvDb = testEnv.authenticatedContext(DRIVER_UID, { email: DRIVER_EMAIL, email_verified: true }).firestore();

  // Seed driver whitelist
  await assertSucceeds(
    adminDb.collection("driver_whitelist").doc(DRIVER_KEY).set({
      email: DRIVER_EMAIL,
      updatedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-whitelisted customer CANNOT create profile with role == 'driver'
  await assertFails(custDb.collection("users").doc(CUST_UID).set(validUserPayload(CUST_UID, "driver", "cust@gmail.com")));

  // Customer creates own profile cleanly
  await assertSucceeds(custDb.collection("users").doc(CUST_UID).set(validUserPayload(CUST_UID, "customer", "cust@gmail.com")));

  // Cannot self-escalate to admin, driver (unlisted), balance, or change email
  await assertFails(custDb.collection("users").doc(CUST_UID).update({ role: "admin", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(custDb.collection("users").doc(CUST_UID).update({ role: "driver", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(custDb.collection("users").doc(CUST_UID).update({ balance: 999999, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(custDb.collection("users").doc(CUST_UID).update({ email: DRIVER_EMAIL, updatedAt: new Date(Date.now() - 500) }));

  // Whitelisted verified email CAN create profile as driver and switch back/forth
  await assertSucceeds(drvDb.collection("users").doc(DRIVER_UID).set(validUserPayload(DRIVER_UID, "driver", DRIVER_EMAIL)));
  await assertSucceeds(drvDb.collection("users").doc(DRIVER_UID).update({ role: "customer", updatedAt: new Date(Date.now() - 400) }));
  await assertSucceeds(drvDb.collection("users").doc(DRIVER_UID).update({ role: "driver", updatedAt: new Date(Date.now() - 300) }));

  // Cross-user PII read/list denied
  await assertFails(otherDb.collection("users").doc(CUST_UID).get());
  await assertFails(otherDb.collection("users").get());

  // Spoofed unverified admin email denied
  const spoofDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofDb.collection("users").get());
});

test("Pricing rejects driverEmails PII leak and supports adminWhatsapp", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID).firestore();

  const pricing = validPricingPayload();

  // Rejects legacy driverEmails field on public pricing/current
  await assertFails(adminDb.collection("pricing").doc("current").set({ ...pricing, driverEmails: [DRIVER_EMAIL] }));

  // Non-admin cannot change pricing
  await assertFails(custDb.collection("pricing").doc("current").set(pricing));

  // Admin writes clean pricing & customer can read it (no list)
  await assertSucceeds(adminDb.collection("pricing").doc("current").set(pricing));
  await assertSucceeds(custDb.collection("pricing").doc("current").get());
  await assertFails(custDb.collection("pricing").get());

  // Immutable ledger test
  const tx = {
    txCode: "PAY-261222-1111",
    orderId: "ord_1",
    orderCode: "BBJ-261222-101",
    customerId: CUST_UID,
    customerName: "Budi Santoso",
    driverId: DRIVER_UID,
    driverName: "Agus Driver",
    actualLiters: 108,
    actualJerigen: 6,
    amount: 930000,
    payoutMethod: "BCA · 1234567890",
    payoutProofRef: "TRF-BBJ-888",
    verifiedBy: ADMIN_EMAIL,
    createdAt: new Date(Date.now() - 1000),
  };
  await assertFails(custDb.collection("transactions").doc("tx_1").set(tx));
  await assertSucceeds(adminDb.collection("transactions").doc("tx_1").set(tx));
  await assertFails(adminDb.collection("transactions").doc("tx_1").update({ amount: 1 }));
  await assertSucceeds(
    custDb.collection("transactions")
      .where("customerId", "==", CUST_UID)
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );
  await assertSucceeds(
    adminDb.collection("transactions")
      .orderBy("createdAt", "desc")
      .limit(25)
      .get()
  );
});

test("Driver presence restricts offline GPS and requires driver role", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID, { email: "cust@gmail.com", email_verified: true }).firestore();
  const drvDb = testEnv.authenticatedContext(DRIVER_UID, { email: DRIVER_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(custDb.collection("users").doc(CUST_UID).set(validUserPayload(CUST_UID, "customer", "cust@gmail.com")));
  await assertSucceeds(
    adminDb.collection("driver_whitelist").doc(DRIVER_KEY).set({
      email: DRIVER_EMAIL,
      updatedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(drvDb.collection("users").doc(DRIVER_UID).set(validUserPayload(DRIVER_UID, "driver", DRIVER_EMAIL)));

  // Non-driver customer cannot create /drivers doc
  await assertFails(custDb.collection("drivers").doc(CUST_UID).set(validDriverPresence(CUST_UID, true)));

  // Driver creates offline presence: customer cannot get it; owner & admin can
  await assertSucceeds(drvDb.collection("drivers").doc(DRIVER_UID).set(validDriverPresence(DRIVER_UID, false)));
  await assertFails(custDb.collection("drivers").doc(DRIVER_UID).get());
  await assertSucceeds(drvDb.collection("drivers").doc(DRIVER_UID).get());
  await assertSucceeds(adminDb.collection("drivers").doc(DRIVER_UID).get());

  // Driver goes online: customer can get & list available drivers only
  await assertSucceeds(drvDb.collection("drivers").doc(DRIVER_UID).update({ driverAvailable: true, updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(custDb.collection("drivers").doc(DRIVER_UID).get());
  await assertSucceeds(custDb.collection("drivers").where("driverAvailable", "==", true).limit(30).get());
  await assertFails(custDb.collection("drivers").get());
});

test("Full pickup order lifecycle, pricing validation, proof subcollection, and terminal lock", async () => {
  const custDb = testEnv.authenticatedContext(CUST_UID, { email: "cust@gmail.com", email_verified: true }).firestore();
  const otherCustDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@gmail.com", email_verified: true }).firestore();
  const drvDb = testEnv.authenticatedContext(DRIVER_UID, { email: DRIVER_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // Seed pricing, whitelist, user roles, and driver presence
  await assertSucceeds(adminDb.collection("pricing").doc("current").set(validPricingPayload()));
  await assertSucceeds(
    adminDb.collection("driver_whitelist").doc(DRIVER_KEY).set({
      email: DRIVER_EMAIL,
      updatedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(custDb.collection("users").doc(CUST_UID).set(validUserPayload(CUST_UID, "customer", "cust@gmail.com")));
  await assertSucceeds(otherCustDb.collection("users").doc(OTHER_UID).set(validUserPayload(OTHER_UID, "customer", "other@gmail.com")));
  await assertSucceeds(drvDb.collection("users").doc(DRIVER_UID).set(validUserPayload(DRIVER_UID, "driver", DRIVER_EMAIL)));
  await assertSucceeds(drvDb.collection("drivers").doc(DRIVER_UID).set(validDriverPresence(DRIVER_UID, true)));

  // Reject order with tampered pricing or mismatched estimatedTotal
  await assertFails(custDb.collection("orders").doc("ord_bad_rate").set(validOrderPayload(CUST_UID, { appliedPricePerJerigen: 999000, estimatedTotal: 5994000 })));
  await assertFails(custDb.collection("orders").doc("ord_bad_tot").set(validOrderPayload(CUST_UID, { estimatedTotal: 1000 })));
  // Reject inline weighProofBase64 on create
  await assertFails(custDb.collection("orders").doc("ord_inline").set(validOrderPayload(CUST_UID, { weighProofBase64: "abc" })));
  // Reject extra @DocumentId 'id' key on create
  await assertFails(custDb.collection("orders").doc("ord_bad_id").set(validOrderPayload(CUST_UID, { id: "ord_bad_id" })));
  // Reject future timestamp
  await assertFails(custDb.collection("orders").doc("ord_fut").set(validOrderPayload(CUST_UID, { updatedAt: new Date(Date.now() + 60000) })));

  // Customer creates valid order
  await assertSucceeds(custDb.collection("orders").doc("ord_1").set(validOrderPayload(CUST_UID)));

  // Another customer cannot read or list searching orders
  await assertFails(otherCustDb.collection("orders").doc("ord_1").get());
  await assertFails(otherCustDb.collection("orders").where("status", "==", "searching").get());

  // Customer cannot mutate applied rates
  await assertFails(custDb.collection("orders").doc("ord_1").update({ appliedPricePerJerigen: 500000, updatedAt: new Date(Date.now() - 500) }));

  // Registered driver CAN list searching orders (ordered) and accept
  await assertSucceeds(
    drvDb.collection("orders")
      .where("status", "==", "searching")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );
  await assertSucceeds(
    drvDb.collection("orders").doc("ord_1").update({
      driverId: DRIVER_UID,
      driverName: "Agus Driver",
      driverPlate: "B 8888 BBJ",
      driverVehicle: "Mobil Pickup",
      driverLat: -6.21,
      driverLng: 106.84,
      etaMinutes: 5,
      status: "driver_found",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Driver advances to picking_up
  await assertSucceeds(
    drvDb.collection("orders").doc("ord_1").update({
      status: "en_route",
      driverLat: -6.2095,
      driverLng: 106.842,
      etaMinutes: 3,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    drvDb.collection("orders").doc("ord_1").update({
      status: "arrived",
      driverLat: -6.2088,
      driverLng: 106.8456,
      etaMinutes: 0,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    drvDb.collection("orders").doc("ord_1").update({
      status: "picking_up",
      driverLat: -6.2088,
      driverLng: 106.8456,
      etaMinutes: 0,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Driver cannot submit mismatched actualTotal
  await assertFails(
    drvDb.collection("orders").doc("ord_1").update({
      actualLiters: 108,
      actualJerigen: 6,
      actualTotal: 1000,
      hasWeighProof: false,
      status: "weighed",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Driver submits valid weighing + proof subcollection document
  const proofDoc = {
    customerId: CUST_UID,
    driverId: DRIVER_UID,
    imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
    updatedAt: new Date(Date.now() - 200),
  };
  await assertSucceeds(
    drvDb.collection("orders").doc("ord_1").update({
      actualLiters: 108,
      actualJerigen: 6,
      actualTotal: 930000,
      hasWeighProof: true,
      status: "weighed",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(drvDb.collection("orders").doc("ord_1").collection("proofs").doc("weigh").set(proofDoc));

  // Proof subcollection access control: owner, assigned driver, admin OK; other denied; list denied
  await assertSucceeds(custDb.collection("orders").doc("ord_1").collection("proofs").doc("weigh").get());
  await assertSucceeds(drvDb.collection("orders").doc("ord_1").collection("proofs").doc("weigh").get());
  await assertSucceeds(adminDb.collection("orders").doc("ord_1").collection("proofs").doc("weigh").get());
  await assertFails(otherCustDb.collection("orders").doc("ord_1").collection("proofs").doc("weigh").get());
  await assertFails(adminDb.collection("orders").doc("ord_1").collection("proofs").get());

  // Customer approves weighing
  await assertSucceeds(
    custDb.collection("orders").doc("ord_1").update({
      customerApprovedWeigh: true,
      payoutMethod: "BCA · 1234567890",
      status: "payment_processing",
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Customer cannot self-complete payment
  await assertFails(
    custDb.collection("orders").doc("ord_1").update({
      status: "completed",
      payoutProofRef: "FAKE-123",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Admin completes payment
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "completed",
      payoutProofRef: "TRF-BBJ-888",
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Terminal state lock: even admin cannot reopen completed order
  await assertFails(
    drvDb.collection("orders").doc("ord_1").update({ status: "picking_up", updatedAt: new Date(Date.now() - 10) })
  );
  await assertFails(
    custDb.collection("orders").doc("ord_1").update({ status: "cancelled", updatedAt: new Date(Date.now() - 10) })
  );
  await assertFails(
    adminDb.collection("orders").doc("ord_1").update({ status: "payment_processing", updatedAt: new Date(Date.now() - 10) })
  );

  // Ordered filtered client queries matching composite indexes succeed
  await assertSucceeds(
    custDb.collection("orders")
      .where("customerId", "==", CUST_UID)
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );
  await assertSucceeds(
    drvDb.collection("orders")
      .where("driverId", "==", DRIVER_UID)
      .orderBy("updatedAt", "desc")
      .limit(20)
      .get()
  );
  await assertSucceeds(
    adminDb.collection("orders")
      .orderBy("createdAt", "desc")
      .limit(25)
      .get()
  );
});

test("Withdrawals enforce live balance cap, blank proofRef, and one-way transition", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID, { email: "cust@gmail.com", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@gmail.com", email_verified: true }).firestore();

  // Create customer and credit balance via admin
  await assertSucceeds(custDb.collection("users").doc(CUST_UID).set(validUserPayload(CUST_UID, "customer", "cust@gmail.com")));
  await assertSucceeds(adminDb.collection("users").doc(CUST_UID).update({ balance: 100000, updatedAt: new Date(Date.now() - 500) }));

  // Reject withdrawal above balance
  await assertFails(custDb.collection("withdrawals").doc("wd_over").set(validWithdrawalPayload(CUST_UID, 150000)));
  // Reject withdrawal with prefilled proofRef or verifiedBy
  await assertFails(custDb.collection("withdrawals").doc("wd_spoof").set(validWithdrawalPayload(CUST_UID, 50000, { proofRef: "FAKE-REF" })));
  await assertFails(custDb.collection("withdrawals").doc("wd_spoof2").set(validWithdrawalPayload(CUST_UID, 50000, { verifiedBy: ADMIN_EMAIL })));

  // Valid withdrawal succeeds
  await assertSucceeds(custDb.collection("withdrawals").doc("wd_1").set(validWithdrawalPayload(CUST_UID, 60000)));

  // Cross-user read denied; owner ordered query succeeds
  await assertFails(otherDb.collection("withdrawals").doc("wd_1").get());
  await assertSucceeds(
    custDb.collection("withdrawals")
      .where("customerId", "==", CUST_UID)
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  // Admin approves pending withdrawal ONCE
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_1").update({
      status: "approved",
      proofRef: "TRF-WD-001",
      verifiedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Second update from approved is rejected (prevents double-deduction)
  await assertFails(
    adminDb.collection("withdrawals").doc("wd_1").update({
      status: "rejected",
      proofRef: "REV-001",
      verifiedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 50),
    })
  );
});
