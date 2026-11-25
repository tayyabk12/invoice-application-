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

test("Unauthenticated user: denied read and write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("invoices").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("client_1")
      .set({
        userId: ALICE_UID,
        name: "HEMA DIDI GARMENTS",
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Authenticated owner: valid CloudProfile, CloudClient, CloudCatalogItem, and CloudInvoice create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // 1. CloudProfile create & update
  const profileRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("profile")
    .doc("main");
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      companyName: "SENTINEL VISION SECURITY SYSTEMS",
      tagline: "CCTV Camera Installation & Smart Surveillance Solutions",
      addressLine: "MAIN ROAD YAQUTGANJ NEAR AGB BANK 209749",
      phone: "8726098222",
      email: "sentinelvision.cctv@gmail.com",
      gstin: "09BHJPG4749P1ZK",
      stateName: "09-Uttar Pradesh",
      bankName: "STATE BANK OF INDIA, FATEHGARH",
      accountNumber: "43251399665",
      ifscCode: "SBIN0001033",
      accountHolderName: "SENTINEL VISION SECURITY SYSTEMS",
      upiId: "sentinelvision@sbi",
      nextInvoiceNumber: 642,
      defaultGstRate: 18.0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    profileRef.update({
      nextInvoiceNumber: 643,
      updatedAt: updated,
    })
  );

  // 2. CloudClient create, list, & update
  const clientRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("clients")
    .doc("client_1");
  await assertSucceeds(
    clientRef.set({
      userId: ALICE_UID,
      localId: 1,
      name: "HEMA DIDI GARMENTS",
      phone: "9839120455",
      address: "Main Market Road, Fatehgarh, UP",
      gstin: "",
      stateName: "09-Uttar Pradesh",
      email: "",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("clients").get()
  );
  await assertSucceeds(
    clientRef.update({
      phone: "9839120999",
      updatedAt: updated,
    })
  );

  // 3. CloudCatalogItem create & list
  const catalogRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("catalog")
    .doc("cat_1");
  await assertSucceeds(
    catalogRef.set({
      userId: ALICE_UID,
      localId: 1,
      name: "SA VISION 5MP IP DOM",
      warrantyNote: "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
      category: "Cameras",
      hsnSac: "8525",
      unitPrice: 2200.0,
      unitName: "Nos",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catalog").get()
  );

  // 4. CloudInvoice create, list, & payment update
  const invRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("invoices")
    .doc("inv_641");
  await assertSucceeds(
    invRef.set({
      userId: ALICE_UID,
      localId: 1,
      invoiceNumber: "641",
      invoiceDate: "16-11-2026",
      invoiceTime: "02:55 PM",
      poDate: "16-11-2026",
      clientName: "HEMA DIDI GARMENTS",
      clientAddress: "Main Market Road, Fatehgarh, UP",
      clientPhone: "9839120455",
      clientGstin: "",
      gstEnabled: false,
      gstRate: 18.0,
      subTotal: 16180.0,
      cgstAmount: 0.0,
      sgstAmount: 0.0,
      totalAmount: 16180.0,
      receivedAmount: 0.0,
      balanceAmount: 16180.0,
      totalQuantity: 50,
      itemsSummary: "SA VISION 5MP IP DOM (x2), DVR CP PLUS 4CH (x1)",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").get()
  );
  await assertSucceeds(
    invRef.update({
      receivedAmount: 16180.0,
      balanceAmount: 0.0,
      updatedAt: updated,
    })
  );
});

test("Cross-user isolation & shadow/immutable field rejection", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("invoices")
      .doc("inv_bob")
      .set({
        userId: BOB_UID,
        invoiceNumber: "700",
        invoiceDate: "17-11-2026",
        clientName: "BOB SECURITY CLIENT",
        gstEnabled: false,
        totalAmount: 5000.0,
        receivedAmount: 0.0,
        balanceAmount: 5000.0,
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Alice cannot read or modify Bob's invoices
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("invoices")
      .doc("inv_bob")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("invoices").get()
  );

  // Reject extra `@DocumentId` `id` field or ghost fields on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("client_bad")
      .set({
        id: "client_bad",
        userId: ALICE_UID,
        name: "BAD PAYLOAD",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("client_future")
      .set({
        userId: ALICE_UID,
        name: "FUTURE TIMESTAMP",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});
