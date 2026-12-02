const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_owner";
const BOB_UID = "bob_other_user";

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

test("Unauthenticated users cannot read or write any store collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("checks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("stockMovements").get()
  );
});

test("Owner can create product with barcode & stock and record stock movement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const prodRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("products")
    .doc("prod_1");

  await assertSucceeds(
    prodRef.set({
      userId: ALICE_UID,
      code: 1,
      name: "کفش اسپرت",
      category: "پوشاک",
      usdValue: 1000000 / 3000000,
      initialPriceRial: 1000000,
      initialRateRial: 3000000,
      barcode: "6260123456789",
      stockQuantity: 10,
      minStockThreshold: 2,
      stockAlertEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Stock OUT partial update
  await assertSucceeds(
    prodRef.update({
      stockQuantity: 7,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative stock
  await assertFails(
    prodRef.update({
      stockQuantity: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Record stock movement
  const movRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("stockMovements")
    .doc("mov_1");

  await assertSucceeds(
    movRef.set({
      userId: ALICE_UID,
      productId: "prod_1",
      productCode: 1,
      productName: "کفش اسپرت",
      movementType: "OUT",
      quantity: 3,
      resultingStock: 7,
      note: "فروش روزانه",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Movements are immutable
  await assertFails(movRef.update({ quantity: 5 }));
});

test("Owner can register checks, update status, and create reminders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const checkRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("checks")
    .doc("chk_1");

  await assertSucceeds(
    checkRef.set({
      userId: ALICE_UID,
      checkNumber: "1405-8821",
      checkType: "PAYABLE",
      partyName: "شرکت پخش آوا",
      bankName: "ملت",
      amountRial: 25000000,
      dueDateEpochMillis: Date.now() + 86400000 * 3,
      dueDateLabel: "2026/12/05",
      status: "PENDING",
      alertDaysBefore: 3,
      note: "بابت فاکتور ۴۲",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    checkRef.update({
      status: "CLEARED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    checkRef.update({
      status: "INVALID_STATUS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const remRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reminders")
    .doc("rem_1");

  await assertSucceeds(
    remRef.set({
      userId: ALICE_UID,
      title: "تسویه حساب عمده‌فروش",
      note: "ساعت ۱۰ صبح تماس بگیرم",
      remindAtEpochMillis: Date.now() + 86400000,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    remRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation holds for checks, reminders, and stock movements", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("checks")
      .doc("alice_chk")
      .set({
        userId: ALICE_UID,
        checkNumber: "999",
        checkType: "RECEIVABLE",
        partyName: "مشتری",
        bankName: "ملی",
        amountRial: 1000000,
        dueDateEpochMillis: Date.now() + 86400000,
        dueDateLabel: "2026/12/03",
        status: "PENDING",
        alertDaysBefore: 2,
        note: "",
        createdAt: new Date(Date.now() - 5000),
        updatedAt: new Date(Date.now() - 5000),
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("checks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("checks")
      .doc("alice_chk")
      .delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sales").get()
  );
});

test("Owner can create and edit cash or check sales invoices while invalid edits fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sales").get()
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const saleRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sales")
    .doc("sale_1");

  await assertSucceeds(
    saleRef.set({
      userId: ALICE_UID,
      invoiceNumber: 1,
      buyerName: "علی رضایی",
      buyerPhone: "09121112233",
      items: [
        {
          productId: "prod_1",
          productCode: 1,
          productName: "کفش اسپرت",
          quantity: 2,
          unitPriceRial: 1000000,
          lineTotalRial: 2000000,
        },
      ],
      totalRial: 2000000,
      paymentMethod: "CHECK",
      linkedCheckId: "chk_sale_1",
      checkNumber: "554433",
      checkBankName: "سامان",
      checkDueDateEpochMillis: Date.now() + 86400000 * 10,
      checkDueDateLabel: "۲۲ آذر ۱۴۰۵",
      saleDateEpochMillis: Date.now(),
      note: "پرداخت با چک صیادی",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    saleRef.update({
      buyerName: "علی رضایی (ویرایش شده)",
      totalRial: 2500000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invoice number cannot be changed
  await assertFails(
    saleRef.update({
      invoiceNumber: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

