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
const EVE_UID = "eve_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users are denied all access", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("inviteCodes").doc("LVX123").get());
  await assertFails(unauthDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get());
});

test("Users can manage only their own profile and private PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alicia",
      statusNote: "Disponible",
      avatarColor: "coral",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alicia@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  // Listing users denied
  await assertFails(aliceDb.collection("users").get());
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alicia2",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Extra @DocumentId `id` field rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      avatarColor: "peach",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Private room creation, exact invite code join, and third-party lockout", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate();
  const roomId = "room_lovex2_001";
  const code = "LVX9A2";

  // Alice creates room + invite code
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).set({
      creatorUid: ALICE_UID,
      inviteCode: code,
      title: "Solo nosotros",
      themeKey: "lovex2",
      quickEmoji: "❤️",
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alicia" },
      memberColors: { [ALICE_UID]: "coral" },
      lastMessageText: "",
      lastMessageSenderUid: "",
      lastMessageAt: now,
      openForJoin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("inviteCodes").doc(code).set({
      code,
      roomId,
      creatorUid: ALICE_UID,
      creatorName: "Alicia",
      creatorColor: "coral",
      openForJoin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Listing invite codes is forbidden
  await assertFails(bobDb.collection("inviteCodes").get());

  // Unfiltered rooms list query is forbidden
  await assertFails(aliceDb.collection("rooms").get());

  // Filtered rooms query succeeds for Alice
  await assertSucceeds(
    aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob looks up exact invite code and joins atomically
  await assertSucceeds(bobDb.collection("inviteCodes").doc(code).get());
  const joinNow = pastDate(1000);
  const batch = bobDb.batch();
  batch.update(bobDb.collection("rooms").doc(roomId), {
    memberUids: [ALICE_UID, BOB_UID],
    [`memberNames.${BOB_UID}`]: "Bob",
    [`memberColors.${BOB_UID}`]: "peach",
    openForJoin: false,
    updatedAt: joinNow,
  });
  batch.update(bobDb.collection("inviteCodes").doc(code), {
    openForJoin: false,
    claimedByUid: BOB_UID,
    updatedAt: joinNow,
  });
  await assertSucceeds(batch.commit());

  // Eve (3rd person) cannot read room or join closed room
  await assertFails(eveDb.collection("rooms").doc(roomId).get());
  await assertFails(
    eveDb.collection("rooms").doc(roomId).update({
      memberUids: [ALICE_UID, BOB_UID, EVE_UID],
      openForJoin: false,
      updatedAt: pastDate(500),
    })
  );
});

test("Messages support send, reaction, soft-delete, and block outsiders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate();
  const roomId = "room_msg_001";
  const msgId = "msg_001";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("rooms").doc(roomId).set({
      creatorUid: ALICE_UID,
      inviteCode: "ABC123",
      title: "Nosotros",
      themeKey: "lovex2",
      quickEmoji: "❤️",
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alicia", [BOB_UID]: "Bob" },
      memberColors: { [ALICE_UID]: "coral", [BOB_UID]: "peach" },
      lastMessageText: "",
      lastMessageSenderUid: "",
      lastMessageAt: now,
      openForJoin: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).collection("messages").doc(msgId).set({
      roomId,
      senderUid: ALICE_UID,
      senderName: "Alicia",
      text: "Hola amor",
      messageType: "text",
      deleted: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can query messages with memberUids filter
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc(roomId)
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Bob can react to Alice's message
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc(roomId)
      .collection("messages")
      .doc(msgId)
      .update({
        [`reactions.${BOB_UID}`]: "❤️",
        updatedAt: pastDate(1000),
      })
  );

  // Bob cannot soft-delete Alice's message
  await assertFails(
    bobDb
      .collection("rooms")
      .doc(roomId)
      .collection("messages")
      .doc(msgId)
      .update({
        deleted: true,
        text: "",
        updatedAt: pastDate(500),
      })
  );

  // Alice can soft-delete her own message
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc(roomId)
      .collection("messages")
      .doc(msgId)
      .update({
        deleted: true,
        text: "",
        updatedAt: pastDate(500),
      })
  );

  // Eve cannot read or write messages
  await assertFails(
    eveDb.collection("rooms").doc(roomId).collection("messages").doc(msgId).get()
  );
});
