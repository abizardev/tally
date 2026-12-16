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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate() {
  return new Date(Date.now() + 120000);
}

test("Unauthenticated user cannot read or write any user collections or partnerLinks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("wallets").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(unauthDb.collection("partnerLinks").doc("ALICE1").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        displayName: "Anon",
        currencyCode: "USD",
        monthlyBudget: 1000,
        dailySpendLimit: 50,
        onboardingCompleted: true,
        virtualCardActive: true,
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("Owner can create, update, and read user profile; immutable & extra keys rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userRef.set({
      userId: ALICE_UID,
      displayName: "Arafat Mahfuz",
      currencyCode: "USD",
      partnerCode: "ALICE1",
      monthlyBudget: 1605.0,
      dailySpendLimit: 160.0,
      onboardingCompleted: true,
      virtualCardActive: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(userRef.get());

  await assertSucceeds(
    userRef.update({
      displayName: "Arafat M.",
      currencyCode: "USD",
      partnerCode: "ALICE1",
      monthlyBudget: 2000.0,
      dailySpendLimit: 150.0,
      onboardingCompleted: true,
      virtualCardActive: false,
      updatedAt: pastDate(500),
    })
  );

  // Reject mutating createdAt or userId
  await assertFails(
    userRef.update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    userRef.update({
      userId: BOB_UID,
      updatedAt: pastDate(200),
    })
  );
  // Reject future updatedAt
  await assertFails(
    userRef.update({
      displayName: "Future User",
      updatedAt: futureDate(),
    })
  );

  // Reject cross-user read/write
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(),
    })
  );
});

test("Wallets subcollection enforces schema, enum bounds, and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const walletRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("wallets")
    .doc("w_debit_1");

  await assertSucceeds(
    walletRef.set({
      userId: ALICE_UID,
      name: "Main Debit",
      walletType: "DEBIT",
      lastFour: "1609",
      balance: 48260.4,
      creditLimit: 0.0,
      cardArtId: "bca_everyday",
      virtualCard: true,
      active: true,
      hiddenInTotal: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").get()
  );

  await assertSucceeds(
    walletRef.update({
      name: "Main Debit",
      walletType: "DEBIT",
      lastFour: "1609",
      balance: 48255.0,
      creditLimit: 0.0,
      cardArtId: "mandiri_livin_everyday",
      virtualCard: true,
      active: false,
      hiddenInTotal: false,
      updatedAt: pastDate(500),
    })
  );

  // Reject invalid enum and extra `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wallets")
      .doc("w_bad")
      .set({
        id: "w_bad",
        userId: ALICE_UID,
        name: "Invalid",
        walletType: "BITCOIN_VAULT",
        lastFour: "0000",
        balance: 100.0,
        creditLimit: 0.0,
        virtualCard: false,
        active: true,
        hiddenInTotal: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wallets").get()
  );
});

test("Categories, Transactions, Bills, Goals, Holdings & Assets mirror Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Category
  const catRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("categories")
    .doc("cat_food");
  await assertSucceeds(
    catRef.set({
      userId: ALICE_UID,
      name: "Food & Drink",
      kind: "EXPENSE",
      iconKey: "coffee",
      monthlyLimit: 300.0,
      builtIn: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Transaction without optional targetWalletId/note (matches filterValues { it != null })
  const txRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions")
    .doc("tx_1");
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      title: "Mono Coffee",
      txType: "EXPENSE",
      amount: 5.4,
      adminFee: 0.0,
      categoryName: "Food & Drink",
      walletId: "w_debit_1",
      timestampMillis: Date.now() - 2000,
      reimbursementStatus: "NONE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject non-positive transaction amount
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_zero")
      .set({
        userId: ALICE_UID,
        title: "Invalid",
        txType: "EXPENSE",
        amount: 0.0,
        adminFee: 0.0,
        categoryName: "Food & Drink",
        walletId: "w_debit_1",
        timestampMillis: Date.now() - 2000,
        reimbursementStatus: "NONE",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Transfer transaction with optional targetWalletId and note
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_transfer")
      .set({
        userId: ALICE_UID,
        title: "Card Top Up",
        txType: "TRANSFER",
        amount: 200.0,
        adminFee: 1.5,
        categoryName: "Bills",
        walletId: "w_debit_1",
        targetWalletId: "w_ewallet",
        note: "Monthly allowance",
        timestampMillis: Date.now() - 1000,
        reimbursementStatus: "NONE",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Bill
  const billRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bills")
    .doc("bill_1");
  await assertSucceeds(
    billRef.set({
      userId: ALICE_UID,
      name: "Fiber Internet",
      amount: 65.0,
      dueDay: 12,
      frequency: "MONTHLY",
      categoryName: "Bills",
      walletId: "w_debit_1",
      reminderEnabled: true,
      autopay: false,
      lastPaidEpochMonth: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    billRef.update({
      name: "Fiber Internet",
      amount: 65.0,
      dueDay: 12,
      frequency: "MONTHLY",
      categoryName: "Bills",
      walletId: "w_debit_1",
      reminderEnabled: true,
      autopay: false,
      lastPaidEpochMonth: 24312,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    billRef.update({
      dueDay: 35,
      updatedAt: pastDate(400),
    })
  );

  // Goal
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("goals")
      .doc("goal_1")
      .set({
        userId: ALICE_UID,
        name: "Emergency Reserve",
        targetAmount: 12400.0,
        savedAmount: 8260.0,
        targetDateLabel: "Dec 2026",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Holding
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("holdings")
      .doc("hold_1")
      .set({
        userId: ALICE_UID,
        symbol: "VOO",
        name: "Vanguard S&P 500 ETF",
        assetClass: "ETF",
        quantity: 12.5,
        avgBuyPrice: 440.0,
        currentPrice: 512.0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // AssetEntry without note & with note
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assets")
      .doc("asset_1")
      .set({
        userId: ALICE_UID,
        name: "Auto Loan",
        entryType: "LIABILITY",
        category: "Loan",
        amount: 6500.0,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("holdings").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assets").get()
  );
});

test("PartnerLinks allow doc get by signed-in users, restrict list & writes to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  const aliceLink = aliceDb.collection("partnerLinks").doc("ALICE1");
  await assertSucceeds(
    aliceLink.set({
      ownerUid: ALICE_UID,
      partnerCode: "ALICE1",
      displayName: "Arafat Mahfuz",
      currencyCode: "USD",
      monthlySpent: 1027.38,
      monthlyIncome: 5200.0,
      netWorth: 62500.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob can look up Alice's snapshot directly by partner code (`allow get`)
  await assertSucceeds(bobDb.collection("partnerLinks").doc("ALICE1").get());

  // Bob cannot list unfiltered partnerLinks
  await assertFails(bobDb.collection("partnerLinks").get());

  // Owner can list filtered own partnerLinks
  await assertSucceeds(
    aliceDb.collection("partnerLinks").where("ownerUid", "==", ALICE_UID).get()
  );

  // Bob cannot modify or delete Alice's partner link
  await assertFails(
    bobDb.collection("partnerLinks").doc("ALICE1").update({
      monthlySpent: 0.0,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("partnerLinks").doc("ALICE1").delete());

  // Owner can update own partner link
  await assertSucceeds(
    aliceLink.update({
      displayName: "Arafat M.",
      currencyCode: "USD",
      monthlySpent: 1100.0,
      monthlyIncome: 5200.0,
      netWorth: 63000.0,
      updatedAt: pastDate(500),
    })
  );
});
