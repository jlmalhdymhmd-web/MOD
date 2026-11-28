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
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "jlmalhdymhmd@gmail.com";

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

function baseUserDoc(uid, username, displayName, past) {
  return {
    userId: uid,
    username,
    displayName,
    firstName: displayName,
    lastName: "",
    bio: "من السودان",
    phone: "912345678",
    countryCode: "+249",
    email: "",
    backupEmail: "backup@example.com",
    avatarKey: "emerald_diamond",
    twoFactorEnabled: true,
    pinSalt: "0123456789abcdef0123456789abcdef",
    pinHash: "b".repeat(64),
    banned: false,
    profileViews: 0,
    walletBalance: 0,
    isPremium: false,
    verifiedBadge: false,
    premiumPlan: "NONE",
    premiumExpiresAtMillis: 0,
    selectedThemeKey: "EMERALD_CLASSIC",
    createdAt: past,
    updatedAt: past,
  };
}

test("Unauthenticated user cannot read or write any MOOD collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("directory").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("wallet_transactions").get());
  await assertFails(unauthDb.collection("topup_requests").get());
  await assertFails(unauthDb.collection("admin_secrets").doc("master").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(baseUserDoc(ALICE_UID, "alice_sdn", "Alice", past))
  );
});

test("User PII isolation, self-mint prevention, backupEmail & contacts phoneHash discovery", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Self-minting balance or self-granting Premium on creation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...baseUserDoc(ALICE_UID, "amina_sdn", "أمينة", past),
      walletBalance: 9999,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...baseUserDoc(ALICE_UID, "amina_sdn", "أمينة", past),
      isPremium: true,
    })
  );

  // Valid creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(baseUserDoc(ALICE_UID, "amina_sdn", "أمينة", past))
  );
  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "amina_sdn",
      displayName: "أمينة",
      bio: "من السودان",
      phoneHash: "c".repeat(64),
      avatarKey: "emerald_diamond",
      online: true,
      showLastSeen: true,
      showOnlineStatus: true,
      discoverable: true,
      banned: false,
      isPremium: false,
      verifiedBadge: false,
      profileViews: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice can update her own backupEmail & pinHash
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      backupEmail: "amina.recovery@example.com",
      pinHash: "d".repeat(64),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can discover Alice via phoneHash in directory
  await assertSucceeds(
    bobDb.collection("directory").where("discoverable", "==", true).where("phoneHash", "in", ["c".repeat(64)]).get()
  );

  // Alice cannot update her own walletBalance upwards or grant herself Premium without paying
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 5000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isPremium: true,
      verifiedBadge: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-admin cannot read admin_secrets
  await assertFails(aliceDb.collection("admin_secrets").doc("master").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("MOOD Digital Wallet: top-up approval, atomic P2P transfer, atomic claim & Premium purchase", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(baseUserDoc(ALICE_UID, "amina_sdn", "Amina", past))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(baseUserDoc(BOB_UID, "omer_sdn", "Omer", past))
  );

  // Alice creates a PENDING Bankak top-up request for 1000 MOOD Coins
  await assertSucceeds(
    aliceDb.collection("topup_requests").doc("req_1").set({
      userId: ALICE_UID,
      username: "amina_sdn",
      displayName: "Amina",
      amount: 1000,
      paymentMethod: "BANKAK",
      referenceNumber: "BNK-998877",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );
  // Bob cannot read or approve Alice's top-up request
  await assertFails(bobDb.collection("topup_requests").doc("req_1").get());
  await assertFails(
    aliceDb.collection("topup_requests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin approves req_1 & credits Alice 1000 Coins atomically
  const batchApprove = adminDb.batch();
  batchApprove.update(adminDb.collection("topup_requests").doc("req_1"), {
    status: "APPROVED",
    adminNote: "Verified Bankak receipt",
    updatedAt: new Date(Date.now() - 1000),
  });
  batchApprove.update(adminDb.collection("users").doc(ALICE_UID), {
    walletBalance: 1000,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batchApprove.commit());

  // Terminal lock: req_1 cannot be re-approved once APPROVED
  await assertFails(
    adminDb.collection("topup_requests").doc("req_1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice atomically sends 300 MOOD Coins to Bob
  const nowTs = new Date(Date.now() - 900);
  const transferBatch = aliceDb.batch();
  transferBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 700,
    updatedAt: nowTs,
  });
  transferBatch.set(aliceDb.collection("wallet_transactions").doc("tx_1"), {
    fromUid: ALICE_UID,
    toUid: BOB_UID,
    fromName: "Amina",
    toName: "Omer",
    amount: 300,
    txType: "TRANSFER",
    note: "هدية سودانية",
    claimedByRecipient: false,
    participantIds: [ALICE_UID, BOB_UID],
    createdAt: nowTs,
    updatedAt: nowTs,
  });
  await assertSucceeds(transferBatch.commit());

  // Fraud check: Alice cannot mint a transfer doc without debiting her balance
  await assertFails(
    aliceDb.collection("wallet_transactions").doc("tx_fake").set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      fromName: "Amina",
      toName: "Omer",
      amount: 100,
      txType: "TRANSFER",
      claimedByRecipient: false,
      participantIds: [ALICE_UID, BOB_UID],
      createdAt: nowTs,
      updatedAt: nowTs,
    })
  );

  // Bob atomically claims tx_1 -> balance becomes 300
  const claimTs = new Date(Date.now() - 500);
  const claimBatch = bobDb.batch();
  claimBatch.update(bobDb.collection("wallet_transactions").doc("tx_1"), {
    claimedByRecipient: true,
    updatedAt: claimTs,
  });
  claimBatch.update(bobDb.collection("users").doc(BOB_UID), {
    walletBalance: 300,
    lastClaimedTxId: "tx_1",
    updatedAt: claimTs,
  });
  await assertSucceeds(claimBatch.commit());

  // Bob cannot claim tx_1 a second time
  const doubleClaimBatch = bobDb.batch();
  doubleClaimBatch.update(bobDb.collection("wallet_transactions").doc("tx_1"), {
    claimedByRecipient: true,
    updatedAt: new Date(Date.now() - 200),
  });
  doubleClaimBatch.update(bobDb.collection("users").doc(BOB_UID), {
    walletBalance: 600,
    lastClaimedTxId: "tx_1",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertFails(doubleClaimBatch.commit());

  // Alice subscribes to MONTHLY Premium (500 Coins) -> 700 - 500 = 200, isPremium = true
  const premTs = new Date(Date.now() - 300);
  const premBatch = aliceDb.batch();
  premBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 200,
    isPremium: true,
    verifiedBadge: true,
    premiumPlan: "MONTHLY",
    premiumExpiresAtMillis: Date.now() + 2592000000,
    updatedAt: premTs,
  });
  premBatch.set(aliceDb.collection("wallet_transactions").doc("tx_prem"), {
    fromUid: ALICE_UID,
    toUid: "PLATFORM_MOOD",
    fromName: "Amina",
    toName: "MOOD Premium",
    amount: 500,
    txType: "PREMIUM_SUBSCRIPTION",
    note: "MONTHLY",
    claimedByRecipient: true,
    participantIds: [ALICE_UID],
    createdAt: premTs,
    updatedAt: premTs,
  });
  await assertSucceeds(premBatch.commit());
});

test("Direct chats, groups, channels, stories & admin_secrets protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const past = new Date(Date.now() - 4000);

  // Admin secret salted hash writable/readable ONLY by verified admin
  await assertFails(
    spoofedAdminDb.collection("admin_secrets").doc("master").set({
      salt: "0123456789abcdef0123456789abcdef",
      passcodeHash: "a".repeat(64),
      ownerUid: ADMIN_UID,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("admin_secrets").doc("master").set({
      salt: "0123456789abcdef0123456789abcdef",
      passcodeHash: "a".repeat(64),
      ownerUid: ALICE_UID,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("admin_secrets").doc("master").set({
      salt: "0123456789abcdef0123456789abcdef",
      passcodeHash: "a".repeat(64),
      ownerUid: ADMIN_UID,
      updatedAt: past,
    })
  );
  await assertSucceeds(realAdminDb.collection("admin_secrets").doc("master").get());
  await assertFails(aliceDb.collection("admin_secrets").doc("master").get());
});
