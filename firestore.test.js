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
const ADMIN_UID = "admin_uid_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsNow() {
  return new Date(Date.now() - 1000);
}

function makeUserPayload(uid, code) {
  const now = tsNow();
  return {
    userId: uid,
    name: "Alice Rahman",
    email: "alice@example.com",
    phone: "01712345678",
    phoneVerified: true,
    referralCode: code,
    role: "USER",
    status: "ACTIVE",
    balance: 10,
    totalIncome: 10,
    totalDeposit: 0,
    totalWithdraw: 0,
    referralCount: 0,
    activePackagesCount: 0,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("packages").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "TAMIM111")));
  await assertFails(unauthDb.collection("deposits").get());
});

test("User registration enforces 10 BDT welcome bonus, USER role, and blocks self-privilege escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Valid atomic registration with 10 BDT welcome bonus + welcome transaction succeeds
  const regBatch = aliceDb.batch();
  regBatch.set(aliceDb.collection("users").doc(ALICE_UID), makeUserPayload(ALICE_UID, "TAMIM111"));
  regBatch.set(aliceDb.collection("transactions").doc(`welcome_${ALICE_UID}`), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 10,
    title: "Welcome Bonus",
    description: "Automatic registration welcome bonus",
    method: "WELCOME_BONUS",
    referenceId: ALICE_UID,
    status: "COMPLETED",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  await assertSucceeds(regBatch.commit());

  // Attempting to create a standalone WELCOME_BONUS transaction after registration fails
  await assertFails(
    aliceDb.collection("transactions").doc(`welcome_${ALICE_UID}_2`).set({
      userId: ALICE_UID,
      type: "EARNING",
      amount: 10,
      title: "Welcome Bonus",
      description: "Duplicate bonus attempt",
      method: "WELCOME_BONUS",
      referenceId: ALICE_UID,
      status: "COMPLETED",
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Attempting to create user with arbitrary balance (0 or 50000) or ADMIN role fails
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const zeroUser = makeUserPayload(BOB_UID, "TAMIM999");
  zeroUser.balance = 0;
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(zeroUser));

  const evilUser = makeUserPayload(BOB_UID, "TAMIM999");
  evilUser.balance = 50000;
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(evilUser));

  const adminAttempt = makeUserPayload(BOB_UID, "TAMIM999");
  adminAttempt.role = "ADMIN";
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(adminAttempt));

  // Shadow update adding ghost field or modifying balance directly fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 1000,
      updatedAt: tsNow(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice Updated",
      ghostField: true,
      updatedAt: tsNow(),
    })
  );

  // Valid profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice Rahman Pro",
      phone: "01812345678",
      updatedAt: tsNow(),
    })
  );
});

test("Cross-user isolation: Alice cannot read Bob's user profile, deposits, withdrawals, or transactions", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "TAMIM222"));
    await db.collection("deposits").doc("dep_bob").set({
      userId: BOB_UID,
      userName: "Bob",
      userPhone: "01700000000",
      method: "BKASH",
      paymentNumber: "01324321220",
      senderNumber: "01700000000",
      amount: 500,
      transactionId: "TRX12345",
      proofNote: "Sent",
      status: "PENDING",
      createdAt: tsNow(),
      updatedAt: tsNow(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("deposits").doc("dep_bob").get());
  await assertFails(aliceDb.collection("deposits").get());
  await assertFails(aliceDb.collection("deposits").where("userId", "==", BOB_UID).get());
});

test("Email spoofing test: unverified admin email is rejected; verified admin email succeeds", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "samimco520@gmail.com",
    email_verified: false,
  }).firestore();

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "samimco520@gmail.com",
    email_verified: true,
  }).firestore();

  const pkgPayload = {
    nameBn: "বেসিক প্যাকেজ",
    nameEn: "Starter Package",
    descriptionBn: "ডিজিটাল প্রোডাক্ট প্রমোশন ও যাচাইকৃত টাস্ক",
    descriptionEn: "Digital product promotion & verified tasks",
    workDetailsBn: "প্রতিদিন যাচাইকৃত মার্চেন্ট প্রমোশন ও রিভিউ কাজ সম্পন্ন করে আয়।",
    workDetailsEn: "Complete verified merchant promotion and review tasks daily.",
    price: 500,
    durationDays: 30,
    dailyTaskLimit: 5,
    rewardPerTask: 15,
    active: true,
    sortOrder: 1,
    createdAt: tsNow(),
    updatedAt: tsNow(),
  };

  await assertFails(spoofedAdminDb.collection("packages").doc("pkg_500").set(pkgPayload));
  await assertSucceeds(realAdminDb.collection("packages").doc("pkg_500").set(pkgPayload));
});

test("Deposit submission must be PENDING; user cannot self-approve; Admin can approve", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "TAMIM111"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const depPayload = {
    userId: ALICE_UID,
    userName: "Alice Rahman",
    userPhone: "01712345678",
    method: "BKASH",
    paymentNumber: "01324321220",
    senderNumber: "01712345678",
    amount: 1000,
    transactionId: "8N7K2L9M1P",
    proofNote: "bKash Send Money completed",
    status: "PENDING",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  };

  // Creating APPROVED deposit directly as user fails
  await assertFails(
    aliceDb.collection("deposits").doc("dep_evil").set({ ...depPayload, status: "APPROVED" })
  );

  // Valid PENDING deposit succeeds
  await assertSucceeds(aliceDb.collection("deposits").doc("dep_1").set(depPayload));

  // User cannot approve own deposit
  await assertFails(
    aliceDb.collection("deposits").doc("dep_1").update({ status: "APPROVED", updatedAt: tsNow() })
  );

  // Filtered query succeeds for Alice
  await assertSucceeds(aliceDb.collection("deposits").where("userId", "==", ALICE_UID).get());

  // Verified Admin can approve deposit
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "samimco520@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("deposits").doc("dep_1").update({
      status: "APPROVED",
      adminNote: "Verified bKash TrxID",
      updatedAt: tsNow(),
    })
  );
});

test("Atomic package purchase deducts exact package price and prevents price tampering", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const alice = makeUserPayload(ALICE_UID, "TAMIM111");
    alice.balance = 1500;
    alice.totalDeposit = 1500;
    await db.collection("users").doc(ALICE_UID).set(alice);
    await db.collection("packages").doc("pkg_500").set({
      nameBn: "স্টার্টার",
      nameEn: "Starter",
      descriptionBn: "বিবরণ",
      descriptionEn: "Desc",
      workDetailsBn: "কাজ",
      workDetailsEn: "Work",
      price: 500,
      durationDays: 30,
      dailyTaskLimit: 5,
      rewardPerTask: 15,
      active: true,
      sortOrder: 1,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const purchaseId = "purch_1";
  const txId = "tx_purch_1";

  // Valid atomic batch purchase succeeds
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("user_packages").doc(purchaseId), {
    userId: ALICE_UID,
    packageId: "pkg_500",
    packageNameBn: "স্টার্টার",
    packageNameEn: "Starter",
    price: 500,
    durationDays: 30,
    dailyTaskLimit: 5,
    rewardPerTask: 15,
    tasksCompleted: 0,
    earnedAmount: 0,
    status: "ACTIVE",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 1000,
    activePackagesCount: 1,
    lastPurchaseId: purchaseId,
    updatedAt: tsNow(),
  });
  batch.set(aliceDb.collection("transactions").doc(txId), {
    userId: ALICE_UID,
    type: "PACKAGE",
    amount: 500,
    title: "Starter",
    description: "Package activated",
    method: "WALLET",
    referenceId: purchaseId,
    status: "COMPLETED",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  await assertSucceeds(batch.commit());

  // Tampered price (paying 1 BDT for 500 BDT package) fails
  const evilBatch = aliceDb.batch();
  evilBatch.set(aliceDb.collection("user_packages").doc("purch_evil"), {
    userId: ALICE_UID,
    packageId: "pkg_500",
    packageNameBn: "স্টার্টার",
    packageNameEn: "Starter",
    price: 1,
    durationDays: 30,
    dailyTaskLimit: 5,
    rewardPerTask: 15,
    tasksCompleted: 0,
    earnedAmount: 0,
    status: "ACTIVE",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  evilBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 999,
    activePackagesCount: 2,
    lastPurchaseId: "purch_evil",
    updatedAt: tsNow(),
  });
  await assertFails(evilBatch.commit());
});

test("Withdrawal atomically deducts balance, blocks exceeding balance, and blocks skipping deduction", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const alice = makeUserPayload(ALICE_UID, "TAMIM111");
    alice.balance = 300;
    await ctx.firestore().collection("users").doc(ALICE_UID).set(alice);
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = tsNow();

  // Attempting to create withdrawal without deducting user balance fails
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_no_deduct").set({
      userId: ALICE_UID,
      userName: "Alice Rahman",
      method: "NAGAD",
      accountNumber: "01712345678",
      amount: 200,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attempting to withdraw more than balance fails even atomically
  const overBatch = aliceDb.batch();
  overBatch.set(aliceDb.collection("withdrawals").doc("wd_too_much"), {
    userId: ALICE_UID,
    userName: "Alice Rahman",
    method: "NAGAD",
    accountNumber: "01712345678",
    amount: 500,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  overBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: -200,
    totalWithdraw: 500,
    lastWithdrawId: "wd_too_much",
    updatedAt: now,
  });
  await assertFails(overBatch.commit());

  // Valid atomic withdrawal immediately deducts balance (300 -> 50)
  const validBatch = aliceDb.batch();
  validBatch.set(aliceDb.collection("withdrawals").doc("wd_ok"), {
    userId: ALICE_UID,
    userName: "Alice Rahman",
    method: "NAGAD",
    accountNumber: "01712345678",
    amount: 250,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  validBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 50,
    totalWithdraw: 250,
    lastWithdrawId: "wd_ok",
    updatedAt: now,
  });
  validBatch.set(aliceDb.collection("transactions").doc("tx_wd_ok"), {
    userId: ALICE_UID,
    type: "WITHDRAW",
    amount: 250,
    title: "NAGAD Withdraw",
    description: "To: 01712345678",
    method: "NAGAD",
    referenceId: "wd_ok",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(validBatch.commit());
});

test("Daily package collect credits exact dailyCollectAmount once per 24h and blocks tampering", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const alice = makeUserPayload(ALICE_UID, "TAMIM111");
    alice.balance = 0;
    alice.totalIncome = 0;
    alice.activePackagesCount = 1;
    await db.collection("users").doc(ALICE_UID).set(alice);
    await db.collection("user_packages").doc("purch_daily_1").set({
      userId: ALICE_UID,
      packageId: "pkg_500",
      packageNameBn: "স্টার্টার প্রোমোশন",
      packageNameEn: "Starter Promotion",
      price: 500,
      durationDays: 30,
      dailyTaskLimit: 5,
      rewardPerTask: 15,
      dailyCollectAmount: 50,
      tasksCompleted: 0,
      collectedDays: 0,
      earnedAmount: 0,
      status: "ACTIVE",
      createdAt: tsNow(),
      updatedAt: tsNow(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = tsNow();

  // Tampered reward amount (e.g., trying to collect 500 instead of 50) fails
  const evilBatch = aliceDb.batch();
  evilBatch.update(aliceDb.collection("user_packages").doc("purch_daily_1"), {
    collectedDays: 1,
    earnedAmount: 500,
    lastCollectedAt: now,
    status: "ACTIVE",
    updatedAt: now,
  });
  evilBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 500,
    totalIncome: 500,
    lastCollectId: "collect_evil",
    updatedAt: now,
  });
  evilBatch.set(aliceDb.collection("transactions").doc("collect_evil"), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 500,
    title: "Daily Collect",
    description: "Day 1",
    method: "DAILY_COLLECT",
    referenceId: "purch_daily_1",
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertFails(evilBatch.commit());

  // Valid Day 1 collect of 50 BDT succeeds
  const validBatch = aliceDb.batch();
  validBatch.update(aliceDb.collection("user_packages").doc("purch_daily_1"), {
    collectedDays: 1,
    earnedAmount: 50,
    lastCollectedAt: now,
    status: "ACTIVE",
    updatedAt: now,
  });
  validBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 50,
    totalIncome: 50,
    lastCollectId: "collect_1",
    updatedAt: now,
  });
  validBatch.set(aliceDb.collection("transactions").doc("collect_1"), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 50,
    title: "Starter Promotion • Daily Collect",
    description: "Day 1/30 daily collect",
    method: "DAILY_COLLECT",
    referenceId: "purch_daily_1",
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(validBatch.commit());

  // Second collect within 24h fails cooldown check
  const secondBatch = aliceDb.batch();
  secondBatch.update(aliceDb.collection("user_packages").doc("purch_daily_1"), {
    collectedDays: 2,
    earnedAmount: 100,
    lastCollectedAt: now,
    status: "ACTIVE",
    updatedAt: now,
  });
  secondBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 100,
    totalIncome: 100,
    lastCollectId: "collect_2",
    updatedAt: now,
  });
  secondBatch.set(aliceDb.collection("transactions").doc("collect_2"), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 50,
    title: "Starter Promotion • Daily Collect",
    description: "Day 2/30 daily collect",
    method: "DAILY_COLLECT",
    referenceId: "purch_daily_1",
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertFails(secondBatch.commit());
});

test("Captcha typing enforces 100 coins per solve with unlimited daily solves, daily bonus, and 1000=1 BDT conversion", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const alice = makeUserPayload(ALICE_UID, "TAMIM111");
    alice.balance = 100;
    alice.totalIncome = 100;
    alice.typingCoins = 1900;
    alice.captchaDailyCount = 19;
    alice.captchaLastDate = "2026-12-08";
    await ctx.firestore().collection("users").doc(ALICE_UID).set(alice);
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = tsNow();

  // Over-crediting coins (+500 instead of +100) fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      typingCoins: 2400,
      captchaDailyCount: 20,
      captchaLastDate: "2026-12-08",
      updatedAt: now,
    })
  );

  // Rolling date backwards fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      typingCoins: 2000,
      captchaDailyCount: 1,
      captchaLastDate: "2026-12-07",
      updatedAt: now,
    })
  );

  // Valid 20th solve of the day (+100 coins -> 2000) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      typingCoins: 2000,
      captchaDailyCount: 20,
      captchaLastDate: "2026-12-08",
      updatedAt: now,
    })
  );

  // 21st solve on same day succeeds (unlimited captcha typing enabled)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      typingCoins: 2100,
      captchaDailyCount: 21,
      captchaLastDate: "2026-12-08",
      updatedAt: now,
    })
  );

  // Daily bonus (+200 coins -> 2300) succeeds once per day, duplicate fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      typingCoins: 2300,
      captchaLastBonusDate: "2026-12-08",
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      typingCoins: 2500,
      captchaLastBonusDate: "2026-12-08",
      updatedAt: now,
    })
  );

  // Forging 5 BDT conversion with only 2300 coins fails
  const badConv = aliceDb.batch();
  badConv.update(aliceDb.collection("users").doc(ALICE_UID), {
    typingCoins: 0,
    balance: 105,
    totalIncome: 105,
    lastCoinConvertId: "conv_evil",
    updatedAt: now,
  });
  badConv.set(aliceDb.collection("transactions").doc("conv_evil"), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 5,
    title: "Captcha Coin Convert",
    description: "Evil convert",
    method: "CAPTCHA_CONVERT",
    referenceId: ALICE_UID,
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertFails(badConv.commit());

  // Valid atomic conversion (2000 coins -> 2 BDT, 300 coins remaining) succeeds
  const goodConv = aliceDb.batch();
  goodConv.update(aliceDb.collection("users").doc(ALICE_UID), {
    typingCoins: 300,
    balance: 102,
    totalIncome: 102,
    lastCoinConvertId: "conv_ok",
    updatedAt: now,
  });
  goodConv.set(aliceDb.collection("transactions").doc("conv_ok"), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 2,
    title: "Captcha Coins Converted",
    description: "Converted 2000 coins to ৳2",
    method: "CAPTCHA_CONVERT",
    referenceId: ALICE_UID,
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(goodConv.commit());
});

test("Watch Ads enforces admin-published queue, single claim per ad, exact BDT/poisha crediting with rollover, and blocks replay or over-crediting", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const alice = makeUserPayload(ALICE_UID, "TAMIM111");
    alice.balance = 100;
    alice.balancePoisha = 80;
    alice.totalIncome = 100;
    alice.totalIncomePoisha = 80;
    alice.typingCoins = 400;
    alice.adWatchDailyCount = 0;
    alice.adWatchLastDate = "2026-12-14";
    await ctx.firestore().collection("users").doc(ALICE_UID).set(alice);
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "samimco520@gmail.com",
    email_verified: true,
  }).firestore();
  const now = tsNow();

  const adPayload = {
    title: "Sponsored Promo #1",
    description: "Watch 10 seconds to earn ৳0.60",
    rewardCoins: 600,
    durationSeconds: 10,
    targetViews: 200,
    completedViews: 0,
    status: "ACTIVE",
    creatorRole: "ADMIN",
    sortOrder: 1,
    active: true,
    createdAt: now,
    updatedAt: now,
  };

  // Non-admin user cannot publish unbacked admin-style ads
  await assertFails(aliceDb.collection("sponsored_ads").doc("ad_1").set(adPayload));

  // Admin publishes ad_1 (600 units = 60 poisha = ৳0.60)
  await assertSucceeds(adminDb.collection("sponsored_ads").doc("ad_1").set(adPayload));

  // Standalone user update without matching ad_watch_claims fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 101,
      balancePoisha: 40,
      totalIncome: 101,
      totalIncomePoisha: 40,
      adWatchDailyCount: 1,
      adWatchLastDate: "2026-12-14",
      lastAdWatchClaimId: `${ALICE_UID}_ad_1`,
      updatedAt: now,
    })
  );

  // Over-crediting balance/poisha beyond ad.rewardCoins (+1.00 instead of +0.60) fails
  const evilBatch = aliceDb.batch();
  evilBatch.set(aliceDb.collection("ad_watch_claims").doc(`${ALICE_UID}_ad_1`), {
    userId: ALICE_UID,
    adId: "ad_1",
    adTitle: "Sponsored Promo #1",
    rewardCoins: 600,
    watchDate: "2026-12-14",
    createdAt: now,
  });
  evilBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 101,
    balancePoisha: 80,
    totalIncome: 101,
    totalIncomePoisha: 80,
    adWatchDailyCount: 1,
    adWatchLastDate: "2026-12-14",
    lastAdWatchClaimId: `${ALICE_UID}_ad_1`,
    updatedAt: now,
  });
  evilBatch.update(aliceDb.collection("sponsored_ads").doc("ad_1"), {
    completedViews: 1,
    active: true,
    status: "ACTIVE",
    updatedAt: now,
  });
  await assertFails(evilBatch.commit());

  // Valid first claim for ad_1 (+৳0.60 -> ৳100.80 + ৳0.60 = ৳101.40, completedViews -> 1, logs AD_WATCH tx) succeeds atomically
  const claimId = `${ALICE_UID}_ad_1`;
  const validBatch = aliceDb.batch();
  validBatch.set(aliceDb.collection("ad_watch_claims").doc(claimId), {
    userId: ALICE_UID,
    adId: "ad_1",
    adTitle: "Sponsored Promo #1",
    rewardCoins: 600,
    watchDate: "2026-12-14",
    createdAt: now,
  });
  validBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 101,
    balancePoisha: 40,
    totalIncome: 101,
    totalIncomePoisha: 40,
    adWatchDailyCount: 1,
    adWatchLastDate: "2026-12-14",
    lastAdWatchClaimId: claimId,
    updatedAt: now,
  });
  validBatch.update(aliceDb.collection("sponsored_ads").doc("ad_1"), {
    completedViews: 1,
    active: true,
    status: "ACTIVE",
    updatedAt: now,
  });
  validBatch.set(aliceDb.collection("transactions").doc("tx_adw_1"), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 0,
    amountPoisha: 60,
    title: "Sponsored Promo #1",
    description: "Ad watch reward +৳0.60",
    method: "AD_WATCH",
    referenceId: claimId,
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(validBatch.commit());

  // Replay attempt for the same ad_1 fails (no unlimited watching!)
  const replayBatch = aliceDb.batch();
  replayBatch.set(aliceDb.collection("ad_watch_claims").doc(claimId), {
    userId: ALICE_UID,
    adId: "ad_1",
    adTitle: "Sponsored Promo #1",
    rewardCoins: 600,
    watchDate: "2026-12-14",
    createdAt: tsNow(),
  });
  replayBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 102,
    balancePoisha: 0,
    totalIncome: 102,
    totalIncomePoisha: 0,
    adWatchDailyCount: 2,
    adWatchLastDate: "2026-12-14",
    lastAdWatchClaimId: claimId,
    updatedAt: tsNow(),
  });
  replayBatch.update(aliceDb.collection("sponsored_ads").doc("ad_1"), {
    completedViews: 2,
    active: true,
    status: "ACTIVE",
    updatedAt: tsNow(),
  });
  await assertFails(replayBatch.commit());
});

test("User ad posting deducts budget atomically, blocks self-watch, and auto-completes when targetViews reached", async () => {
  const CHARLIE_UID = "charlie_uid_watch";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const alice = makeUserPayload(ALICE_UID, "TAMIM111");
    alice.balance = 50;
    await ctx.firestore().collection("users").doc(ALICE_UID).set(alice);

    const bob = makeUserPayload(BOB_UID, "TAMIM222");
    bob.balance = 100;
    bob.balancePoisha = 0;
    bob.totalIncome = 100;
    bob.totalIncomePoisha = 0;
    await ctx.firestore().collection("users").doc(BOB_UID).set(bob);

    const charlie = makeUserPayload(CHARLIE_UID, "TAMIM333");
    charlie.balance = 100;
    charlie.balancePoisha = 0;
    charlie.totalIncome = 100;
    charlie.totalIncomePoisha = 0;
    await ctx.firestore().collection("users").doc(CHARLIE_UID).set(charlie);
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = tsNow();

  // Over-budget ad (totalBudget 60 > Alice balance 50) fails
  const poorBatch = aliceDb.batch();
  poorBatch.set(aliceDb.collection("sponsored_ads").doc("uad_poor"), {
    creatorUid: ALICE_UID,
    creatorName: "Alice",
    creatorRole: "USER",
    title: "Visit my channel",
    description: "Stay 30 seconds",
    actionUrl: "https://nicexmoney.netlify.app/",
    rewardCoins: 600,
    durationSeconds: 30,
    targetViews: 100,
    completedViews: 0,
    totalBudget: 60,
    status: "ACTIVE",
    sortOrder: 50,
    active: true,
    createdAt: now,
    updatedAt: now,
  });
  poorBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: -10,
    lastAdPostId: "uad_poor",
    updatedAt: now,
  });
  await assertFails(poorBatch.commit());

  // Valid ad post by Alice: 1 view x ৳1.00 = ৳1 budget (new balance = 49)
  const validPostBatch = aliceDb.batch();
  validPostBatch.set(aliceDb.collection("sponsored_ads").doc("uad_one"), {
    creatorUid: ALICE_UID,
    creatorName: "Alice",
    creatorRole: "USER",
    title: "৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে",
    description: "৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে",
    actionUrl: "https://nicexmoney.netlify.app/",
    rewardCoins: 1000,
    durationSeconds: 30,
    targetViews: 1,
    completedViews: 0,
    totalBudget: 1,
    status: "ACTIVE",
    sortOrder: 50,
    active: true,
    createdAt: now,
    updatedAt: now,
  });
  validPostBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 49,
    lastAdPostId: "uad_one",
    updatedAt: now,
  });
  validPostBatch.set(aliceDb.collection("transactions").doc("tx_adpost_1"), {
    userId: ALICE_UID,
    type: "WITHDRAW",
    amount: 1,
    title: "Ad Post",
    description: "1 x ৳1.00",
    method: "AD_POST",
    referenceId: "uad_one",
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(validPostBatch.commit());

  // Alice cannot watch her own ad
  const selfWatch = aliceDb.batch();
  selfWatch.set(aliceDb.collection("ad_watch_claims").doc(`${ALICE_UID}_uad_one`), {
    userId: ALICE_UID,
    adId: "uad_one",
    adTitle: "৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে",
    rewardCoins: 1000,
    watchDate: "2026-12-14",
    createdAt: now,
  });
  selfWatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 50,
    balancePoisha: 0,
    totalIncome: 101,
    totalIncomePoisha: 0,
    adWatchDailyCount: 1,
    adWatchLastDate: "2026-12-14",
    lastAdWatchClaimId: `${ALICE_UID}_uad_one`,
    updatedAt: now,
  });
  selfWatch.update(aliceDb.collection("sponsored_ads").doc("uad_one"), {
    completedViews: 1,
    active: false,
    status: "COMPLETED",
    updatedAt: now,
  });
  await assertFails(selfWatch.commit());

  // Bob watches uad_one (targetViews = 1, ৳1.00 reward) -> succeeds and automatically sets active: false, status: "COMPLETED"
  const bobClaimId = `${BOB_UID}_uad_one`;
  const bobWatch = bobDb.batch();
  bobWatch.set(bobDb.collection("ad_watch_claims").doc(bobClaimId), {
    userId: BOB_UID,
    adId: "uad_one",
    adTitle: "৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে",
    rewardCoins: 1000,
    watchDate: "2026-12-14",
    createdAt: now,
  });
  bobWatch.update(bobDb.collection("users").doc(BOB_UID), {
    balance: 101,
    balancePoisha: 0,
    totalIncome: 101,
    totalIncomePoisha: 0,
    adWatchDailyCount: 1,
    adWatchLastDate: "2026-12-14",
    lastAdWatchClaimId: bobClaimId,
    updatedAt: now,
  });
  bobWatch.update(bobDb.collection("sponsored_ads").doc("uad_one"), {
    completedViews: 1,
    active: false,
    status: "COMPLETED",
    updatedAt: now,
  });
  bobWatch.set(bobDb.collection("transactions").doc("tx_bob_adw"), {
    userId: BOB_UID,
    type: "EARNING",
    amount: 1,
    amountPoisha: 0,
    title: "৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে",
    description: "Ad watch reward +৳1.00",
    method: "AD_WATCH",
    referenceId: bobClaimId,
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(bobWatch.commit());

  // Charlie cannot claim uad_one once targetViews completed and status became COMPLETED
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const lateWatch = charlieDb.batch();
  lateWatch.set(charlieDb.collection("ad_watch_claims").doc(`${CHARLIE_UID}_uad_one`), {
    userId: CHARLIE_UID,
    adId: "uad_one",
    adTitle: "৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে",
    rewardCoins: 1000,
    watchDate: "2026-12-14",
    createdAt: tsNow(),
  });
  lateWatch.update(charlieDb.collection("users").doc(CHARLIE_UID), {
    balance: 101,
    balancePoisha: 0,
    totalIncome: 101,
    totalIncomePoisha: 0,
    adWatchDailyCount: 1,
    adWatchLastDate: "2026-12-14",
    lastAdWatchClaimId: `${CHARLIE_UID}_uad_one`,
    updatedAt: tsNow(),
  });
  lateWatch.update(charlieDb.collection("sponsored_ads").doc("uad_one"), {
    completedViews: 2,
    active: false,
    status: "COMPLETED",
    updatedAt: tsNow(),
  });
  await assertFails(lateWatch.commit());
});

test("Mobile recharge enforces 20 to 500 BDT range and atomically deducts balance", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const alice = makeUserPayload(ALICE_UID, "TAMIM111");
    alice.balance = 600;
    await ctx.firestore().collection("users").doc(ALICE_UID).set(alice);
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = tsNow();

  // Below 20 BDT fails
  const lowBatch = aliceDb.batch();
  lowBatch.set(aliceDb.collection("withdrawals").doc("rech_low"), {
    userId: ALICE_UID,
    userName: "Alice Rahman",
    method: "RECHARGE_GP",
    accountNumber: "01712345678",
    amount: 10,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  lowBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 590,
    totalWithdraw: 10,
    lastWithdrawId: "rech_low",
    updatedAt: now,
  });
  await assertFails(lowBatch.commit());

  // Above 500 BDT fails
  const highBatch = aliceDb.batch();
  highBatch.set(aliceDb.collection("withdrawals").doc("rech_high"), {
    userId: ALICE_UID,
    userName: "Alice Rahman",
    method: "RECHARGE_GP",
    accountNumber: "01712345678",
    amount: 550,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  highBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 50,
    totalWithdraw: 550,
    lastWithdrawId: "rech_high",
    updatedAt: now,
  });
  await assertFails(highBatch.commit());

  // Valid 20 BDT mobile recharge succeeds (600 -> 580)
  const okBatch = aliceDb.batch();
  okBatch.set(aliceDb.collection("withdrawals").doc("rech_ok"), {
    userId: ALICE_UID,
    userName: "Alice Rahman",
    method: "RECHARGE_ROBI",
    accountNumber: "01812345678",
    amount: 20,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  okBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 580,
    totalWithdraw: 20,
    lastWithdrawId: "rech_ok",
    updatedAt: now,
  });
  okBatch.set(aliceDb.collection("transactions").doc("tx_rech_ok"), {
    userId: ALICE_UID,
    type: "WITHDRAW",
    amount: 20,
    title: "Mobile Recharge • Robi",
    description: "To: 01812345678",
    method: "RECHARGE_ROBI",
    referenceId: "rech_ok",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(okBatch.commit());
});

test("Admin can send direct messages to user accounts; users can only read and mark-read their own messages", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "TAMIM111"));
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "TAMIM222"));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "samimco520@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = tsNow();

  const msgPayload = {
    userId: ALICE_UID,
    userName: "Alice Rahman",
    senderAdminUid: ADMIN_UID,
    senderEmail: "samimco520@gmail.com",
    title: "Account Verified",
    body: "Your account is active and bonus has been credited.",
    read: false,
    createdAt: now,
    updatedAt: now,
  };

  // Non-admin user cannot send direct messages
  await assertFails(
    bobDb.collection("user_messages").doc("msg_spoof").set({
      ...msgPayload,
      senderAdminUid: BOB_UID,
    })
  );

  // Admin sending to Alice succeeds
  await assertSucceeds(adminDb.collection("user_messages").doc("msg_alice_1").set(msgPayload));

  // Alice can list and read her own messages
  await assertSucceeds(aliceDb.collection("user_messages").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("user_messages").doc("msg_alice_1").get());

  // Bob cannot read Alice's message
  await assertFails(bobDb.collection("user_messages").doc("msg_alice_1").get());
  await assertFails(bobDb.collection("user_messages").where("userId", "==", ALICE_UID).get());

  // Alice can mark her own message read, but cannot alter body or delete
  await assertFails(
    aliceDb.collection("user_messages").doc("msg_alice_1").update({
      body: "Tampered",
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("user_messages").doc("msg_alice_1").update({
      read: true,
      updatedAt: tsNow(),
    })
  );
  await assertFails(aliceDb.collection("user_messages").doc("msg_alice_1").delete());

  // Admin can delete message
  await assertSucceeds(adminDb.collection("user_messages").doc("msg_alice_1").delete());
});

test("Only admin can publish/update/delete home_banners; signed-in users can read them", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "samimco520@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = tsNow();

  const bannerPayload = {
    title: "২০২৬ সেরা ইনকাম অফার",
    imageUrl: "https://example.com/banner.jpg",
    actionUrl: "https://t.me/shopxmoneyn",
    sortOrder: 1,
    active: true,
    createdAt: now,
    updatedAt: now,
  };

  // Normal user cannot create a home banner
  await assertFails(aliceDb.collection("home_banners").doc("ban_1").set(bannerPayload));

  // Admin can create valid home banner
  await assertSucceeds(adminDb.collection("home_banners").doc("ban_1").set(bannerPayload));

  // Signed-in user can list & read banners
  await assertSucceeds(aliceDb.collection("home_banners").get());
  await assertSucceeds(aliceDb.collection("home_banners").doc("ban_1").get());

  // Admin can update & delete banner; user cannot
  await assertFails(aliceDb.collection("home_banners").doc("ban_1").delete());
  await assertSucceeds(adminDb.collection("home_banners").doc("ban_1").update({
    ...bannerPayload,
    active: false,
    updatedAt: tsNow(),
  }));
  await assertSucceeds(adminDb.collection("home_banners").doc("ban_1").delete());
});

test("Admin can credit and deduct user balance safely without allowing negative balance", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "TAMIM111"));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "samimco520@gmail.com",
    email_verified: true,
  }).firestore();
  const now = tsNow();

  // Admin credits 500 BDT (100 -> 600) with transaction log
  const creditBatch = adminDb.batch();
  creditBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    balance: 600,
    totalIncome: 600,
    updatedAt: now,
  });
  creditBatch.set(adminDb.collection("transactions").doc("tx_adm_cr"), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 500,
    title: "Admin Credit",
    description: "Bonus credit",
    method: "ADMIN_CREDIT",
    referenceId: ALICE_UID,
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(creditBatch.commit());

  // Admin deducting below zero fails
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      balance: -50,
      updatedAt: tsNow(),
    })
  );

  // Admin deducts 200 BDT (600 -> 400)
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      balance: 400,
      updatedAt: tsNow(),
    })
  );
});

test("My Jobs: user can post job by deducting deposited balance, worker submits once, admin approves campaign/submission or rejects with refund", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "TAMIM111"),
      balance: 500,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "TAMIM222"),
      balance: 100,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "samimco520@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = tsNow();

  // 1. User cannot publish a job with balance < totalBudget (600 > 500)
  const poorBatch = aliceDb.batch();
  poorBatch.set(aliceDb.collection("micro_jobs").doc("job_too_high"), {
    creatorUid: ALICE_UID,
    creatorName: "Alice Rahman",
    creatorRole: "USER",
    category: "FACEBOOK",
    title: "Follow Facebook Page",
    description: "Follow page and send screenshot/name",
    rewardPerSpot: 6,
    totalSpots: 100,
    completedSpots: 0,
    totalBudget: 600,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  poorBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: -100,
    lastJobPostId: "job_too_high",
    updatedAt: now,
  });
  await assertFails(poorBatch.commit());

  // 2. Alice posts valid campaign with custom proofSteps & sampleImageBase64 (৳5 x 20 spots = ৳100; balance 500 -> 400)
  const postBatch = aliceDb.batch();
  postBatch.set(aliceDb.collection("micro_jobs").doc("job_alice_1"), {
    creatorUid: ALICE_UID,
    creatorName: "Alice Rahman",
    creatorRole: "USER",
    category: "TIKTOK",
    title: "TikTok Video Like & Follow",
    description: "Like and follow our official TikTok clip",
    actionUrl: "https://www.tiktok.com/@shopxmoney",
    rewardPerSpot: 5,
    totalSpots: 20,
    completedSpots: 0,
    totalBudget: 100,
    status: "PENDING",
    proofSteps: ["ভিডিও Play করে টাইম সহ স্ক্রিনশট দিন", "কমেন্ট করে স্ক্রিনশট দিন"],
    sampleImageBase64: "SAMPLE_BASE64_DATA_1234567890",
    createdAt: now,
    updatedAt: now,
  });
  postBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 400,
    lastJobPostId: "job_alice_1",
    updatedAt: now,
  });
  postBatch.set(aliceDb.collection("transactions").doc("tx_job_alice_1"), {
    userId: ALICE_UID,
    type: "WITHDRAW",
    amount: 100,
    title: "My Jobs Campaign",
    description: "TikTok Video Like & Follow (20 x ৳5)",
    method: "JOB_POST",
    referenceId: "job_alice_1",
    status: "COMPLETED",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(postBatch.commit());

  // 3. Pending user job is visible to creator & admin, NOT yet to Bob
  await assertSucceeds(aliceDb.collection("micro_jobs").where("creatorUid", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("micro_jobs").doc("job_alice_1").get());

  // 4. Admin approves Alice's job -> status ACTIVE
  await assertSucceeds(
    adminDb.collection("micro_jobs").doc("job_alice_1").update({
      creatorUid: ALICE_UID,
      creatorName: "Alice Rahman",
      creatorRole: "USER",
      category: "TIKTOK",
      title: "TikTok Video Like & Follow",
      description: "Like and follow our official TikTok clip",
      actionUrl: "https://www.tiktok.com/@shopxmoney",
      rewardPerSpot: 5,
      totalSpots: 20,
      completedSpots: 0,
      totalBudget: 100,
      status: "ACTIVE",
      proofSteps: ["ভিডিও Play করে টাইম সহ স্ক্রিনশট দিন", "কমেন্ট করে স্ক্রিনশট দিন"],
      sampleImageBase64: "SAMPLE_BASE64_DATA_1234567890",
      createdAt: now,
      updatedAt: tsNow(),
    })
  );

  // 5. Bob can list ACTIVE jobs and submit proof with proofImagesBase64 ONCE (alice cannot self-submit on her own job)
  await assertSucceeds(bobDb.collection("micro_jobs").where("status", "==", "ACTIVE").get());
  await assertFails(
    aliceDb.collection("micro_job_submissions").doc(`${ALICE_UID}_job_alice_1`).set({
      jobId: "job_alice_1",
      jobTitle: "TikTok Video Like & Follow",
      category: "TIKTOK",
      workerUid: ALICE_UID,
      workerName: "Alice Rahman",
      workProof: "Done by creator",
      rewardAmount: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("micro_job_submissions").doc(`${BOB_UID}_job_alice_1`).set({
      jobId: "job_alice_1",
      jobTitle: "TikTok Video Like & Follow",
      jobCreatorUid: ALICE_UID,
      category: "TIKTOK",
      workerUid: BOB_UID,
      workerName: "Bob User",
      workProof: "@bob_tiktok_verified",
      proofImageBase64: "PROOF_IMG_1_BASE64_DATA_123456",
      proofImagesBase64: ["PROOF_IMG_1_BASE64_DATA_123456", "PROOF_IMG_2_BASE64_DATA_123456"],
      rewardAmount: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject >3 screenshots in proofImagesBase64
  await assertFails(
    bobDb.collection("micro_job_submissions").doc(`${BOB_UID}_job_alice_2`).set({
      jobId: "job_alice_1",
      jobTitle: "TikTok Video Like & Follow",
      jobCreatorUid: ALICE_UID,
      category: "TIKTOK",
      workerUid: BOB_UID,
      workerName: "Bob User",
      workProof: "too many images",
      proofImagesBase64: ["IMG1", "IMG2", "IMG3", "IMG4"],
      rewardAmount: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 6. Admin publishes an official job
  await assertSucceeds(
    adminDb.collection("micro_jobs").doc("job_admin_1").set({
      creatorUid: ADMIN_UID,
      creatorName: "Admin",
      creatorRole: "ADMIN",
      category: "FACEBOOK",
      title: "Facebook Page Follow",
      description: "Follow page and drop username",
      rewardPerSpot: 10,
      totalSpots: 50,
      completedSpots: 0,
      totalBudget: 500,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("12. Micro job creator reviews pending proof, approves payout atomically, blocks self-approval/double-approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieUid = "charlie_uid_99";
  const charlieDb = testEnv.authenticatedContext(charlieUid).firestore();
  const now = tsNow();

  // Seed users + active Alice job (2 spots x ৳25 = ৳50)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "ALICE12"),
      balance: 500,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "BOB1234"),
      balance: 100,
      totalIncome: 100,
    });
    await db.collection("users").doc(charlieUid).set({
      ...makeUserPayload(charlieUid, "CHARLIE9"),
      balance: 100,
      totalIncome: 100,
    });
    await db.collection("micro_jobs").doc("job_creator_1").set({
      creatorUid: ALICE_UID,
      creatorName: "Alice Rahman",
      creatorRole: "USER",
      category: "YOUTUBE",
      title: "Watch & Comment Video",
      description: "Watch full video and leave comment",
      rewardPerSpot: 25,
      totalSpots: 2,
      completedSpots: 0,
      totalBudget: 50,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    });
  });

  // 1. Bob submits pending proof + pending tx (no money added yet)
  const subId = `${BOB_UID}_job_creator_1`;
  const txId = `mjob_${subId}`;
  const subBatch = bobDb.batch();
  subBatch.set(bobDb.collection("micro_job_submissions").doc(subId), {
    jobId: "job_creator_1",
    jobTitle: "Watch & Comment Video",
    jobCreatorUid: ALICE_UID,
    category: "YOUTUBE",
    workerUid: BOB_UID,
    workerName: "Bob User",
    workProof: "Watched and commented @bob",
    proofImageBase64: "PROOF_DATA_1234567890123456",
    proofImagesBase64: ["PROOF_DATA_1234567890123456"],
    rewardAmount: 25,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  subBatch.set(bobDb.collection("transactions").doc(txId), {
    userId: BOB_UID,
    type: "EARNING",
    amount: 25,
    title: "My Jobs: Watch & Comment Video",
    description: "Submitted proof",
    method: "MICRO_JOB",
    referenceId: subId,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(subBatch.commit());

  // 2. Alice can list pending submissions for her job; Bob CANNOT self-approve
  await assertSucceeds(
    aliceDb.collection("micro_job_submissions").where("jobCreatorUid", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("micro_job_submissions").doc(subId).update({
      status: "APPROVED",
      updatedAt: tsNow(),
    })
  );

  // 3. Alice cannot just approve submission without incrementing spot & crediting worker atomically
  await assertFails(
    aliceDb.collection("micro_job_submissions").doc(subId).update({
      status: "APPROVED",
      updatedAt: tsNow(),
    })
  );

  // 4. Alice atomically approves Bob's submission -> credits Bob ৳25 (100 -> 125), spot 0 -> 1, tx -> APPROVED
  const approveBatch = aliceDb.batch();
  approveBatch.update(aliceDb.collection("micro_job_submissions").doc(subId), {
    status: "APPROVED",
    adminNote: "Verified by creator",
    updatedAt: tsNow(),
  });
  approveBatch.update(aliceDb.collection("micro_jobs").doc("job_creator_1"), {
    completedSpots: 1,
    status: "ACTIVE",
    updatedAt: tsNow(),
  });
  approveBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    balance: 125,
    totalIncome: 125,
    lastJobEarnId: subId,
    updatedAt: tsNow(),
  });
  approveBatch.update(aliceDb.collection("transactions").doc(txId), {
    status: "APPROVED",
    description: "Approved by job creator",
    updatedAt: tsNow(),
  });
  await assertSucceeds(approveBatch.commit());

  // 5. Alice CANNOT double-approve or re-credit the same submission
  const doubleBatch = aliceDb.batch();
  doubleBatch.update(aliceDb.collection("micro_job_submissions").doc(subId), {
    status: "APPROVED",
    updatedAt: tsNow(),
  });
  doubleBatch.update(aliceDb.collection("micro_jobs").doc("job_creator_1"), {
    completedSpots: 2,
    status: "COMPLETED",
    updatedAt: tsNow(),
  });
  doubleBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    balance: 150,
    totalIncome: 150,
    lastJobEarnId: subId,
    updatedAt: tsNow(),
  });
  await assertFails(doubleBatch.commit());

  // 6. Charlie submits pending proof -> Alice rejects cleanly without crediting money
  const cSubId = `${charlieUid}_job_creator_1`;
  const cTxId = `mjob_${cSubId}`;
  await assertSucceeds(
    charlieDb.collection("micro_job_submissions").doc(cSubId).set({
      jobId: "job_creator_1",
      jobTitle: "Watch & Comment Video",
      jobCreatorUid: ALICE_UID,
      category: "YOUTUBE",
      workerUid: charlieUid,
      workerName: "Charlie",
      workProof: "Fake screenshot",
      rewardAmount: 25,
      status: "PENDING",
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    charlieDb.collection("transactions").doc(cTxId).set({
      userId: charlieUid,
      type: "EARNING",
      amount: 25,
      title: "My Jobs: Watch & Comment Video",
      description: "Submitted proof",
      method: "MICRO_JOB",
      referenceId: cSubId,
      status: "PENDING",
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  const rejectBatch = aliceDb.batch();
  rejectBatch.update(aliceDb.collection("micro_job_submissions").doc(cSubId), {
    status: "REJECTED",
    adminNote: "Screenshot did not show comment",
    updatedAt: tsNow(),
  });
  rejectBatch.update(aliceDb.collection("transactions").doc(cTxId), {
    status: "REJECTED",
    description: "Rejected by job creator",
    updatedAt: tsNow(),
  });
  await assertSucceeds(rejectBatch.commit());
});

test("Daily quiz rewards up to 25 poisha once per day and blocks replay or over-claiming", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "QUIZ111"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const dateStr = "2027-01-01";
  const txId = `quiz_${ALICE_UID}_${dateStr}`;

  // Valid claim: 5 correct answers = 25 poisha
  const okBatch = aliceDb.batch();
  okBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 10,
    balancePoisha: 25,
    totalIncome: 10,
    totalIncomePoisha: 25,
    quizLastDate: dateStr,
    quizTotalPoisha: 25,
    updatedAt: tsNow(),
  });
  okBatch.set(aliceDb.collection("transactions").doc(txId), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 0,
    amountPoisha: 25,
    title: "ডেইলি কুইজ বোনাস",
    description: "5/5 সঠিক উত্তর",
    method: "DAILY_QUIZ",
    referenceId: txId,
    status: "COMPLETED",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  await assertSucceeds(okBatch.commit());

  // Same-day replay denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 10,
      balancePoisha: 50,
      totalIncome: 10,
      totalIncomePoisha: 50,
      quizLastDate: dateStr,
      quizTotalPoisha: 50,
      updatedAt: tsNow(),
    })
  );

  // Over-claiming (>25 poisha) on next day denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 10,
      balancePoisha: 55,
      totalIncome: 10,
      totalIncomePoisha: 55,
      quizLastDate: "2027-01-02",
      quizTotalPoisha: 55,
      updatedAt: tsNow(),
    })
  );
});

test("Daily check-in awards 10 poisha on days 1-6, 100 poisha on day 7, blocks replay and streak skipping", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "CHK111"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Day 1 valid claim: 10 poisha
  const d1TxId = `checkin_${ALICE_UID}_2027-01-01`;
  const b1 = aliceDb.batch();
  b1.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 10,
    balancePoisha: 10,
    totalIncome: 10,
    totalIncomePoisha: 10,
    checkInLastDate: "2027-01-01",
    checkInStreak: 1,
    checkInTotalPoisha: 10,
    updatedAt: tsNow(),
  });
  b1.set(aliceDb.collection("transactions").doc(d1TxId), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 0,
    amountPoisha: 10,
    title: "ডেইলি চেক-ইন বোনাস",
    description: "দিন 1/7 চেক-ইন",
    method: "DAILY_CHECKIN",
    referenceId: d1TxId,
    status: "COMPLETED",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  await assertSucceeds(b1.commit());

  // Same-day replay denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 10,
      balancePoisha: 20,
      totalIncome: 10,
      totalIncomePoisha: 20,
      checkInLastDate: "2027-01-01",
      checkInStreak: 2,
      checkInTotalPoisha: 20,
      updatedAt: tsNow(),
    })
  );

  // Skipping straight to day 7 denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 11,
      balancePoisha: 10,
      totalIncome: 11,
      totalIncomePoisha: 10,
      checkInLastDate: "2027-01-02",
      checkInStreak: 7,
      checkInTotalPoisha: 110,
      updatedAt: tsNow(),
    })
  );

  // Seed day 6 streak and verify day 7 grants 100 poisha (৳1.00)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      balance: 10,
      balancePoisha: 60,
      totalIncome: 10,
      totalIncomePoisha: 60,
      checkInLastDate: "2027-01-06",
      checkInStreak: 6,
      checkInTotalPoisha: 60,
    });
  });

  const d7TxId = `checkin_${ALICE_UID}_2027-01-07`;
  const b7 = aliceDb.batch();
  b7.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 11,
    balancePoisha: 60,
    totalIncome: 11,
    totalIncomePoisha: 60,
    checkInLastDate: "2027-01-07",
    checkInStreak: 7,
    checkInTotalPoisha: 160,
    updatedAt: tsNow(),
  });
  b7.set(aliceDb.collection("transactions").doc(d7TxId), {
    userId: ALICE_UID,
    type: "EARNING",
    amount: 1,
    amountPoisha: 0,
    title: "ডেইলি চেক-ইন বোনাস",
    description: "দিন 7/7 চেক-ইন",
    method: "DAILY_CHECKIN",
    referenceId: d7TxId,
    status: "COMPLETED",
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  await assertSucceeds(b7.commit());
});

test("20. Admin can list admin-job and own-created submissions (including legacy docs missing jobCreatorRole) while user-posted jobs stay private", async () => {
  const now = tsNow();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: "samimco520@gmail.com",
      createdAt: now,
    });
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "BOB1234"));
    await db.collection("micro_jobs").doc("ajob_test").set({
      creatorUid: ADMIN_UID,
      creatorName: "Admin",
      creatorRole: "ADMIN",
      category: "FACEBOOK",
      title: "Official Admin Task",
      description: "Complete and submit proof",
      rewardPerSpot: 5,
      totalSpots: 10,
      completedSpots: 0,
      totalBudget: 50,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("micro_job_submissions").doc(`${BOB_UID}_ajob_test`).set({
      jobId: "ajob_test",
      jobTitle: "Official Admin Task",
      jobCreatorUid: ADMIN_UID,
      jobCreatorRole: "ADMIN",
      category: "FACEBOOK",
      workerUid: BOB_UID,
      workerName: "Bob User",
      workProof: "done",
      rewardAmount: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("micro_job_submissions").doc(`legacy_user_ajob_test`).set({
      jobId: "ajob_test",
      jobTitle: "Official Admin Task",
      jobCreatorUid: ADMIN_UID,
      category: "FACEBOOK",
      workerUid: "legacy_user",
      workerName: "Legacy Worker",
      workProof: "legacy proof",
      rewardAmount: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("micro_job_submissions").doc(`${BOB_UID}_ujob_priv`).set({
      jobId: "ujob_priv",
      jobTitle: "Private User Job",
      jobCreatorUid: ALICE_UID,
      jobCreatorRole: "USER",
      category: "FACEBOOK",
      workerUid: BOB_UID,
      workerName: "Bob User",
      workProof: "private proof",
      rewardAmount: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "samimco520@gmail.com", email_verified: true }).firestore();
  await assertFails(adminDb.collection("micro_job_submissions").get());

  const byRole = await assertSucceeds(
    adminDb.collection("micro_job_submissions").where("jobCreatorRole", "==", "ADMIN").get()
  );
  const roleIds = byRole.docs.map((d) => d.id);
  if (!roleIds.includes(`${BOB_UID}_ajob_test`) || roleIds.includes(`${BOB_UID}_ujob_priv`)) {
    throw new Error(`Unexpected roleIds: ${JSON.stringify(roleIds)}`);
  }

  const byCreator = await assertSucceeds(
    adminDb.collection("micro_job_submissions").where("jobCreatorUid", "==", ADMIN_UID).get()
  );
  const creatorIds = byCreator.docs.map((d) => d.id);
  if (!creatorIds.includes(`${BOB_UID}_ajob_test`) || !creatorIds.includes("legacy_user_ajob_test") || creatorIds.includes(`${BOB_UID}_ujob_priv`)) {
    throw new Error(`Unexpected creatorIds: ${JSON.stringify(creatorIds)}`);
  }
});



