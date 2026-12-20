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
const CHARLIE_UID = "charlie_uid_789";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("public_profiles").doc(ALICE_UID).get());
  await assertFails(db.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(db.collection("friend_requests").where("participantUids", "array-contains", ALICE_UID).get());
});

test("Private users collection isolates email PII strictly to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ email: "hijack@example.com", updatedAt: pastDate(500) }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      role: "admin", // ghost field rejected
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Public profiles allow signed-in discovery without PII and enforce ownership on write", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Khan",
      username: "alice_k",
      bio: "Learning languages worldwide",
      country: "Pakistan",
      preferredLanguage: "ur",
      interests: ["Music", "Travel"],
      avatarColor: "#3B82F6",
      online: true,
      showOnlineStatus: true,
      showPhoto: true,
      visibility: "public",
      lastSeen: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can read Alice's public profile
  await assertSucceeds(bobDb.collection("public_profiles").doc(ALICE_UID).get());
  // Bob cannot modify Alice's public profile
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      fullName: "Hacked",
      updatedAt: pastDate(500),
    })
  );
  // Owner can partially update bio and updatedAt
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Building global friendships",
      updatedAt: pastDate(500),
    })
  );
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Time traveler",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Query with visibility == public matches rule; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(
    bobDb.collection("public_profiles").get()
  );
});

test("User settings and per-chat themes are strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("user_settings").doc(ALICE_UID).set({
      userId: ALICE_UID,
      globalThemeId: "ocean_blue",
      darkMode: true,
      appLanguage: "en",
      translationLanguage: "ur",
      notificationsEnabled: true,
      vibrationEnabled: true,
      soundEnabled: true,
      showReadReceipts: true,
      showLastSeen: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("user_settings").doc(ALICE_UID).collection("chat_themes").doc("conv_1").set({
      conversationId: "conv_1",
      themeId: "aurora_lights",
      wallpaperStyle: "gradient",
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("user_settings").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_settings").doc(ALICE_UID).collection("chat_themes").get());
});

test("Conversations and messages enforce member isolation and denormalized list queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").set({
      creatorId: ALICE_UID,
      conversationType: "direct",
      title: "Alice & Bob",
      description: "",
      avatarColor: "#3B82F6",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      lastMessageText: "",
      lastMessageSenderId: "",
      lastMessageAt: ts,
      themeId: "ocean_blue",
      pinnedBy: [],
      mutedBy: [],
      archivedBy: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list query succeeds for Alice and Bob, fails unfiltered and for Charlie
  await assertSucceeds(
    aliceDb.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("conversations").get());
  await assertFails(charlieDb.collection("conversations").doc("conv_ab").get());

  // Alice sends a message
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "Alice Khan",
      text: "Assalam-o-Alaikum Bob!",
      messageType: "text",
      reactionEntries: [],
      pinned: false,
      starredBy: [],
      edited: false,
      deleted: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can query messages with memberUids filter and add reaction
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_ab").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").update({
      reactionEntries: [`❤️:${BOB_UID}`],
      updatedAt: pastDate(500),
    })
  );
  // Bob cannot edit Alice's message text
  await assertFails(
    bobDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").update({
      text: "Tampered",
      edited: true,
      deleted: false,
      updatedAt: pastDate(500),
    })
  );
  // Charlie cannot read or create messages in Alice & Bob's chat
  await assertFails(
    charlieDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_2").set({
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      text: "Intruder",
      messageType: "text",
      reactionEntries: [],
      pinned: false,
      starredBy: [],
      edited: false,
      deleted: false,
      memberUids: [CHARLIE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Updating conversation theme succeeds for Bob
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_ab").update({
      themeId: "cyber_neon",
      updatedAt: pastDate(500),
    })
  );

  // Including @DocumentId `id` field is rejected
  await assertFails(
    aliceDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_bad").set({
      id: "msg_bad",
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Bad id",
      messageType: "text",
      reactionEntries: [],
      pinned: false,
      starredBy: [],
      edited: false,
      deleted: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Friend requests enforce sender/recipient transitions and terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("req_ab").set({
      fromUid: ALICE_UID,
      fromName: "Alice Khan",
      fromUsername: "alice_k",
      fromAvatarColor: "#3B82F6",
      toUid: BOB_UID,
      toName: "Bob Sato",
      toUsername: "bob_s",
      status: "pending",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot self-accept her own outgoing request
  await assertFails(
    aliceDb.collection("friend_requests").doc("req_ab").update({
      status: "accepted",
      updatedAt: pastDate(500),
    })
  );
  // Bob accepts
  await assertSucceeds(
    bobDb.collection("friend_requests").doc("req_ab").update({
      status: "accepted",
      updatedAt: pastDate(500),
    })
  );
  // Terminal state prevents re-opening
  await assertFails(
    bobDb.collection("friend_requests").doc("req_ab").update({
      status: "rejected",
      updatedAt: pastDate(200),
    })
  );
});

test("Owner subcollections (blocks, calls, notifications, favorite_stickers) and reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").set({
      peerUid: BOB_UID,
      peerName: "Bob Sato",
      peerAvatarColor: "#10B981",
      callType: "video",
      direction: "outgoing",
      durationSeconds: 0,
      status: "setup_required",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("calls").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calls").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorite_stickers").doc("stk_1").set({
      stickerId: "stk_1",
      emoji: "🎉",
      label: "Party Time",
      category: "Celebration",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      reportedUid: CHARLIE_UID,
      reason: "Spam",
      details: "Unwanted messages",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
});

test("Existence checks on non-existent DMs, friend requests, and call signals succeed without leaking data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  // Before creation, checking existence returns non-existing snapshot (no PERMISSION_DENIED)
  await assertSucceeds(aliceDb.collection("conversations").doc("dm_alice_bob_new").get());
  await assertSucceeds(aliceDb.collection("friend_requests").doc("fr_alice_bob_new").get());
  await assertSucceeds(aliceDb.collection("call_signals").doc("sig_alice_bob_new").get());

  // After creation, non-participant Charlie is still blocked
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("fr_alice_bob_new").set({
      fromUid: ALICE_UID,
      fromName: "Alice Khan",
      fromUsername: "alice_k",
      fromAvatarColor: "#3B82F6",
      toUid: BOB_UID,
      toName: "Bob Sato",
      toUsername: "bob_s",
      status: "pending",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(charlieDb.collection("friend_requests").doc("fr_alice_bob_new").get());
});

test("Two-user live call signaling create, list, accept, and end", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  // Alice starts a call to Bob
  await assertSucceeds(
    aliceDb.collection("call_signals").doc("sig_ab_1").set({
      callerUid: ALICE_UID,
      callerName: "Alice Khan",
      callerAvatarColor: "#3B82F6",
      calleeUid: BOB_UID,
      calleeName: "Bob Sato",
      calleeAvatarColor: "#10B981",
      callType: "audio",
      status: "ringing",
      stunServer: "stun:stun.l.google.com:19302",
      sdpOffer: "lumichat-webrtc-offer-ready",
      sdpAnswer: "",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob receives the ringing signal via array-contains query
  const bobSignals = await assertSucceeds(
    bobDb.collection("call_signals").where("participantUids", "array-contains", BOB_UID).get()
  );
  if (bobSignals.size !== 1) throw new Error("Expected Bob to see 1 call signal");

  // Charlie cannot read Bob's call signal
  await assertFails(charlieDb.collection("call_signals").doc("sig_ab_1").get());

  // Bob accepts the call
  await assertSucceeds(
    bobDb.collection("call_signals").doc("sig_ab_1").update({
      status: "connected",
      sdpAnswer: "lumichat-webrtc-answer-accepted",
      updatedAt: pastDate(500),
    })
  );

  // Alice ends the call
  await assertSucceeds(
    aliceDb.collection("call_signals").doc("sig_ab_1").update({
      status: "ended",
      updatedAt: pastDate(200),
    })
  );
});

test("Typing status, delivery/read ticks, and chunked attachment relay enforce membership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_live").set({
      creatorId: ALICE_UID,
      conversationType: "direct",
      title: "Alice & Bob",
      description: "",
      avatarColor: "#3B82F6",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      typingUids: [],
      lastMessageText: "",
      lastMessageSenderId: "",
      lastMessageAt: ts,
      themeId: "ocean_blue",
      pinnedBy: [],
      mutedBy: [],
      archivedBy: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Typing status update allowed for Bob, denied for Charlie
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_live").update({
      typingUids: [BOB_UID],
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_live").update({
      typingUids: [CHARLIE_UID],
      updatedAt: pastDate(400),
    })
  );

  // Alice sends a message with chunked attachment metadata
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_live").collection("messages").doc("msg_file").set({
      senderId: ALICE_UID,
      senderName: "Alice Khan",
      text: "Check out this PDF",
      messageType: "attachment",
      attachmentId: "att_123",
      attachmentName: "notes.pdf",
      attachmentMime: "application/pdf",
      attachmentSizeBytes: 1024,
      attachmentChunkCount: 1,
      attachmentPreviewBase64: "",
      deliveredTo: [ALICE_UID],
      readBy: [ALICE_UID],
      reactionEntries: [],
      pinned: false,
      starredBy: [],
      edited: false,
      deleted: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob marks message delivered & read; Charlie denied
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_live").collection("messages").doc("msg_file").update({
      deliveredTo: [ALICE_UID, BOB_UID],
      readBy: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(300),
    })
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_live").collection("messages").doc("msg_file").update({
      deliveredTo: [CHARLIE_UID],
      readBy: [CHARLIE_UID],
      updatedAt: pastDate(200),
    })
  );

  // Attachment chunk upload/get/list allowed for members, denied for outsider
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_live").collection("attachments").doc("att_123_0").set({
      attachmentId: "att_123",
      chunkIndex: 0,
      totalChunks: 1,
      dataBase64: "JVBERi0xLjQK",
      fileName: "notes.pdf",
      mimeType: "application/pdf",
      sizeBytes: 1024,
      senderId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_live").collection("attachments").doc("att_123_0").get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_live").collection("attachments")
      .where("memberUids", "array-contains", BOB_UID)
      .where("attachmentId", "==", "att_123")
      .get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_live").collection("attachments").doc("att_123_0").get()
  );
});

test("WebRTC 24KB SDP exchange and trickle ICE candidates enforce caller/callee isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  const largeOffer = "v=0\r\n" + "a=candidate:".padEnd(12000, "x");
  const largeAnswer = "v=0\r\n" + "a=candidate:".padEnd(12000, "y");

  await assertSucceeds(
    aliceDb.collection("call_signals").doc("sig_rtc").set({
      callerUid: ALICE_UID,
      callerName: "Alice Khan",
      callerAvatarColor: "#3B82F6",
      calleeUid: BOB_UID,
      calleeName: "Bob Sato",
      calleeAvatarColor: "#10B981",
      callType: "video",
      status: "ringing",
      stunServer: "stun:stun.l.google.com:19302",
      sdpOffer: "",
      sdpAnswer: "",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice writes full WebRTC SDP offer (> 8KB, < 24KB)
  await assertSucceeds(
    aliceDb.collection("call_signals").doc("sig_rtc").update({
      sdpOffer: largeOffer,
      updatedAt: pastDate(600),
    })
  );

  // Bob writes full WebRTC SDP answer
  await assertSucceeds(
    bobDb.collection("call_signals").doc("sig_rtc").update({
      status: "connected",
      sdpAnswer: largeAnswer,
      updatedAt: pastDate(500),
    })
  );

  // Trickle ICE candidates from both sides
  await assertSucceeds(
    aliceDb.collection("call_signals").doc("sig_rtc").collection("ice_candidates").doc("ice_a_1").set({
      senderUid: ALICE_UID,
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.0.2.1 54400 typ host",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("call_signals").doc("sig_rtc").collection("ice_candidates")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("call_signals").doc("sig_rtc").collection("ice_candidates").doc("ice_a_1").get()
  );
  await assertFails(
    charlieDb.collection("call_signals").doc("sig_rtc").collection("ice_candidates").doc("ice_c_1").set({
      senderUid: CHARLIE_UID,
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:evil",
      participantUids: [CHARLIE_UID],
      createdAt: ts,
    })
  );
});

