const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const MALE_UID = "male_rohan";
const MALE_OTHER_UID = "male_aarav";
const FEMALE_UID = "female_srijana";
const FEMALE_OTHER_UID = "female_anita";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function serverTimestamp() {
  return new Date(Date.now() - 1500);
}

function futureTimestamp(days = 7) {
  return new Date(Date.now() + days * 24 * 60 * 60 * 1000);
}

function makePrivateUser(uid, gender, age = 24, activeOutgoingRequestId = "") {
  return {
    uid,
    displayName: uid,
    dateOfBirthPrivate: "2001-05-14",
    age,
    ageVerified: age >= 18,
    gender,
    language: "ne",
    theme: "himalayan_dusk",
    themeMode: "system",
    useBikramSambat: true,
    reducedMotion: false,
    discoveryRadiusKm: 50,
    notificationsEnabled: true,
    discreetNotifications: true,
    quietHoursEnabled: false,
    visibility: "visible",
    activeOutgoingRequestId,
    moderationStatus: "active",
    acceptedTermsAt: serverTimestamp(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function makePublicProfile(uid, gender, age = 24) {
  return {
    uid,
    displayName: uid,
    age,
    ageVerified: age >= 18,
    gender,
    bio: "Namaste from Kathmandu",
    lookingFor: "Meaningful connection",
    photoDataList: ["data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/"],
    interests: ["Music", "Travel"],
    hobbies: ["Hiking"],
    prompts: ["Favourite momo spot?::Patan Durbar courtyard"],
    culturalBadge: "Newari heritage lover",
    province: "Bagmati",
    district: "Kathmandu",
    municipality: "Kathmandu Metro",
    publicLocationLabel: "Kathmandu, Nepal",
    visibility: "visible",
    moderationStatus: "active",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function pairId(a, b) {
  return a < b ? `${a}_${b}` : `${b}_${a}`;
}

function sortedPair(a, b) {
  return a < b ? [a, b] : [b, a];
}

async function seedUser(uid, gender) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(uid).set(makePrivateUser(uid, gender));
    await db.collection("publicProfiles").doc(uid).set(makePublicProfile(uid, gender));
  });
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

test("Unauthenticated user: denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(MALE_UID).get());
  await assertFails(db.collection("publicProfiles").where("gender", "==", "Female").get());
  await assertFails(db.collection("interestRequests").where("fromUid", "==", MALE_UID).get());
  await assertFails(db.collection("connections").where("memberUids", "array-contains", MALE_UID).get());
  await assertFails(db.collection("conversations").where("memberUids", "array-contains", MALE_UID).get());
});

test("Private PII isolation & adult gate & shadow-update rejection", async () => {
  await seedUser(MALE_UID, "Male");
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();
  // Female cannot read Male's private /users doc containing DOB
  await assertFails(femaleDb.collection("users").doc(MALE_UID).get());

  // Underage user creation rejected
  await assertFails(
    femaleDb.collection("users").doc(FEMALE_UID).set(makePrivateUser(FEMALE_UID, "Female", 17))
  );

  // Shadow update with ghost field rejected
  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  await assertFails(
    maleDb.collection("users").doc(MALE_UID).update({ isAdmin: true, updatedAt: serverTimestamp() })
  );
  await assertFails(
    maleDb.collection("users").doc(MALE_UID).update({ moderationStatus: "verified", updatedAt: serverTimestamp() })
  );
});

test("Gender eligibility: Male discovers Female only; same-gender get & request blocked", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(MALE_OTHER_UID, "Male");
  await seedUser(FEMALE_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();

  // Male can list Female profiles
  await assertSucceeds(
    maleDb.collection("publicProfiles")
      .where("gender", "==", "Female")
      .where("visibility", "==", "visible")
      .where("ageVerified", "==", true)
      .where("moderationStatus", "==", "active")
      .get()
  );

  // Male can get Female profile
  await assertSucceeds(maleDb.collection("publicProfiles").doc(FEMALE_UID).get());

  // Male CANNOT get another Male's public profile
  await assertFails(maleDb.collection("publicProfiles").doc(MALE_OTHER_UID).get());

  // Male CANNOT send interest request to another Male
  const sameGenderBatch = maleDb.batch();
  const reqId = "req_same_gender";
  sameGenderBatch.set(maleDb.collection("interestRequests").doc(reqId), {
    fromUid: MALE_UID,
    toUid: MALE_OTHER_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Aarav",
    toPhoto: "",
    toLocation: "Lalitpur",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  sameGenderBatch.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(MALE_OTHER_UID), {
    targetUid: MALE_OTHER_UID,
    requestId: reqId,
    createdAt: serverTimestamp(),
  });
  sameGenderBatch.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: reqId,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertFails(sameGenderBatch.commit());
});

test("One-active-outgoing-request rule & recipient-only approval & mutual-consent chat", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");
  await seedUser(FEMALE_OTHER_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();

  // 1. Male sends interest request #1 to Female atomically
  const req1 = "req_1";
  const b1 = maleDb.batch();
  b1.set(maleDb.collection("interestRequests").doc(req1), {
    fromUid: MALE_UID,
    toUid: FEMALE_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Srijana",
    toPhoto: "",
    toLocation: "Kathmandu",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  b1.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_UID), {
    targetUid: FEMALE_UID,
    requestId: req1,
    createdAt: serverTimestamp(),
  });
  b1.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: req1,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(b1.commit());

  // 2. Male CANNOT clear activeOutgoingRequestId while req1 is still PENDING
  await assertFails(
    maleDb.collection("users").doc(MALE_UID).update({
      activeOutgoingRequestId: "",
      updatedAt: serverTimestamp(),
    })
  );

  // 3. Male CANNOT send a second request while req1 is PENDING
  const req2 = "req_2";
  const b2 = maleDb.batch();
  b2.set(maleDb.collection("interestRequests").doc(req2), {
    fromUid: MALE_UID,
    toUid: FEMALE_OTHER_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Anita",
    toPhoto: "",
    toLocation: "Pokhara",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  b2.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_OTHER_UID), {
    targetUid: FEMALE_OTHER_UID,
    requestId: req2,
    createdAt: serverTimestamp(),
  });
  b2.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: req2,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertFails(b2.commit());

  // 4. Male CANNOT self-approve req1 or forge a connection/chat before approval
  await assertFails(
    maleDb.collection("interestRequests").doc(req1).update({
      status: "APPROVED",
      updatedAt: serverTimestamp(),
      decisionAt: serverTimestamp(),
    })
  );
  const pid = pairId(MALE_UID, FEMALE_UID);
  const members = sortedPair(MALE_UID, FEMALE_UID);
  await assertFails(
    maleDb.collection("conversations").doc(pid).collection("messages").doc("msg_1").set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "TEXT",
      text: "Hello before approval!",
      mediaData: "",
      audioDurationSec: 0,
      waveform: [],
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );

  // 5. Recipient (Female) approves req1 atomically, creating connection + conversation
  const approveBatch = femaleDb.batch();
  approveBatch.update(femaleDb.collection("interestRequests").doc(req1), {
    status: "APPROVED",
    updatedAt: serverTimestamp(),
    decisionAt: serverTimestamp(),
  });
  approveBatch.set(femaleDb.collection("connections").doc(pid), {
    memberUids: members,
    sourceRequestId: req1,
    conversationId: pid,
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  approveBatch.set(femaleDb.collection("conversations").doc(pid), {
    memberUids: members,
    userAId: members[0],
    userAName: "Srijana",
    userAPhoto: "",
    userBId: members[1],
    userBName: "Rohan",
    userBPhoto: "",
    connectionId: pid,
    status: "ACTIVE",
    lastMessageText: "",
    lastMessageAt: serverTimestamp(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  approveBatch.set(femaleDb.collection("users").doc(MALE_UID).collection("matchLock").doc("active"), {
    partnerUid: FEMALE_UID,
    partnerName: "Srijana",
    conversationId: pid,
    connectionId: pid,
    sourceRequestId: req1,
    createdAt: serverTimestamp(),
  });
  approveBatch.set(femaleDb.collection("users").doc(FEMALE_UID).collection("matchLock").doc("active"), {
    partnerUid: MALE_UID,
    partnerName: "Rohan",
    conversationId: pid,
    connectionId: pid,
    sourceRequestId: req1,
    createdAt: serverTimestamp(),
  });
  await assertSucceeds(approveBatch.commit());

  // 6. Now Male can clear activeOutgoingRequestId since req1 is APPROVED
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).update({
      activeOutgoingRequestId: "",
      updatedAt: serverTimestamp(),
    })
  );

  // 7. Both members can send messages; third party CANNOT
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc("msg_1").set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "TEXT",
      text: "Namaste Srijana!",
      mediaData: "",
      audioDurationSec: 0,
      waveform: [],
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );
  const outsiderDb = testEnv.authenticatedContext(FEMALE_OTHER_UID).firestore();
  await assertFails(
    outsiderDb.collection("conversations").doc(pid).collection("messages").doc("msg_2").set({
      senderUid: FEMALE_OTHER_UID,
      memberUids: members,
      type: "TEXT",
      text: "Intruder!",
      mediaData: "",
      audioDurationSec: 0,
      waveform: [],
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );

  // 8. Blocking immediately prevents further messages
  await assertSucceeds(
    femaleDb.collection("blocks").doc(`${FEMALE_UID}_${MALE_UID}`).set({
      blockerUid: FEMALE_UID,
      blockedUid: MALE_UID,
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    maleDb.collection("conversations").doc(pid).collection("messages").doc("msg_3").set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "TEXT",
      text: "After block",
      mediaData: "",
      audioDurationSec: 0,
      waveform: [],
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(maleDb.collection("publicProfiles").doc(FEMALE_UID).get());
});

test("Culture posts, reactions, saved notes ownership, fontStyle & bannerData", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Updating fontStyle and bannerData works for owner
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).update({
      fontStyle: "kalam",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    maleDb.collection("publicProfiles").doc(MALE_UID).update({
      bannerData: "preset:tihar",
      updatedAt: serverTimestamp(),
    })
  );

  // Create CulturePost as Male
  const postId = "post_1";
  await assertSucceeds(
    maleDb.collection("culturePosts").doc(postId).set({
      authorUid: MALE_UID,
      authorName: "Rohan",
      authorPhoto: "",
      authorLocation: "Kathmandu, Nepal",
      thoughtText: "Evening masala chiya near Patan Durbar Square.",
      imageData: "",
      culturalTag: "Chiya & Heritage",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Unauthenticated denied; Female cannot impersonate Male or delete Male's post
  await assertFails(unauthDb.collection("culturePosts").doc(postId).get());
  await assertFails(
    femaleDb.collection("culturePosts").doc("post_forged").set({
      authorUid: MALE_UID,
      authorName: "Rohan",
      authorPhoto: "",
      authorLocation: "Kathmandu",
      thoughtText: "Forged post",
      imageData: "",
      culturalTag: "Heritage",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(femaleDb.collection("culturePosts").doc(postId).delete());

  // Female can read post and toggle reaction as herself, not as Male
  await assertSucceeds(femaleDb.collection("culturePosts").doc(postId).get());
  await assertSucceeds(
    femaleDb.collection("culturePosts").doc(postId).collection("reactions").doc(FEMALE_UID).set({
      userUid: FEMALE_UID,
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    femaleDb.collection("culturePosts").doc(postId).collection("reactions").doc(MALE_UID).set({
      userUid: MALE_UID,
      createdAt: serverTimestamp(),
    })
  );

  // Saved notes are strictly owner-only
  const noteId = "note_1";
  await assertSucceeds(
    femaleDb.collection("users").doc(FEMALE_UID).collection("savedNotes").doc(noteId).set({
      title: "Patan Chiya Spot",
      noteText: "Visit Patan courtyard this Saturday evening.",
      sourcePostId: postId,
      sourceAuthorName: "Rohan",
      sourceExcerpt: "Evening masala chiya near Patan Durbar Square.",
      imageData: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    maleDb.collection("users").doc(FEMALE_UID).collection("savedNotes").doc(noteId).get()
  );
  await assertFails(
    maleDb.collection("users").doc(FEMALE_UID).collection("savedNotes").doc("note_2").set({
      title: "Intrude",
      noteText: "No access",
      sourcePostId: "",
      sourceAuthorName: "",
      sourceExcerpt: "",
      imageData: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("Message & voice delete by sender only, HD images, quick polls, scheduled posts & secret inviteCodes", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(FEMALE_OTHER_UID).firestore();

  // HD banner (>250KB, <700KB) allowed on publicProfiles
  const hdBanner = "data:image/jpeg;base64," + "A".repeat(420000);
  await assertSucceeds(
    maleDb.collection("publicProfiles").doc(MALE_UID).update({
      bannerData: hdBanner,
      updatedAt: serverTimestamp(),
    })
  );

  // Establish active mutual conversation so we can test permanent voice/text message deletion
  const pid = pairId(MALE_UID, FEMALE_UID);
  const members = sortedPair(MALE_UID, FEMALE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("connections").doc(pid).set({
      memberUids: members,
      sourceRequestId: "req_del",
      conversationId: pid,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await db.collection("conversations").doc(pid).set({
      memberUids: members,
      userAId: members[0],
      userAName: "Female",
      userAPhoto: "",
      userBId: members[1],
      userBName: "Male",
      userBPhoto: "",
      connectionId: pid,
      status: "ACTIVE",
      lastMessageText: "",
      lastMessageAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc("voice_1").set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "VOICE",
      text: "",
      mediaData: "data:audio/mp4;base64,AAAA",
      audioDurationSec: 5,
      waveform: [20, 40, 60],
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );

  // Partner cannot delete Male's voice message; Male can permanently delete his own voice message
  await assertFails(
    femaleDb.collection("conversations").doc(pid).collection("messages").doc("voice_1").delete()
  );
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc("voice_1").delete()
  );

  // Quick Poll + Scheduled future post + HD post photo
  await assertSucceeds(
    maleDb.collection("culturePosts").doc("poll_1").set({
      authorUid: MALE_UID,
      authorName: "Rohan",
      authorPhoto: "",
      authorLocation: "Kathmandu",
      thoughtText: "Best evening hangout spot in Patan?",
      imageData: hdBanner,
      culturalTag: "Quick Poll",
      postType: "POLL",
      pollOptions: ["Patan Durbar", "Jhamsikhel Chiya"],
      scheduledAt: futureTimestamp(2),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Female can cast pollVote as herself, not as Male
  await assertSucceeds(
    femaleDb.collection("culturePosts").doc("poll_1").collection("pollVotes").doc(FEMALE_UID).set({
      userUid: FEMALE_UID,
      optionIndex: 1,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    femaleDb.collection("culturePosts").doc("poll_1").collection("pollVotes").doc(MALE_UID).set({
      userUid: MALE_UID,
      optionIndex: 0,
      updatedAt: serverTimestamp(),
    })
  );

  // Secret Invite Code: Creator creates & lists; User knowing exact code can get; Unauthorized list denied
  await assertSucceeds(
    femaleDb.collection("inviteCodes").doc("MM884920").set({
      code: "MM884920",
      creatorUid: FEMALE_UID,
      creatorName: "Srijana",
      creatorPhoto: "",
      creatorLocation: "Kathmandu",
      creatorGender: "Female",
      active: true,
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(maleDb.collection("inviteCodes").doc("MM884920").get());
  await assertFails(maleDb.collection("inviteCodes").get());
  await assertFails(
    outsiderDb.collection("inviteCodes").doc("MMFORGED").set({
      code: "MMFORGED",
      creatorUid: FEMALE_UID,
      creatorName: "Spoof",
      creatorPhoto: "",
      creatorLocation: "Kathmandu",
      creatorGender: "Female",
      active: true,
      createdAt: serverTimestamp(),
    })
  );
});

test("Optional profile pictures: user can create profile with 0 photos and later add/remove photos", async () => {
  const newMaleUid = "male_optional_photo";
  const maleDb = testEnv.authenticatedContext(newMaleUid).firestore();

  const privateDoc = makePrivateUser(newMaleUid, "Male");
  const publicDocNoPhotos = {
    ...makePublicProfile(newMaleUid, "Male"),
    photoDataList: [],
  };

  // Creating private user + public profile with empty photoDataList succeeds
  const batch = maleDb.batch();
  batch.set(maleDb.collection("users").doc(newMaleUid), privateDoc);
  batch.set(maleDb.collection("publicProfiles").doc(newMaleUid), publicDocNoPhotos);
  await assertSucceeds(batch.commit());

  // Updating photoDataList to add a photo succeeds
  await assertSucceeds(
    maleDb.collection("publicProfiles").doc(newMaleUid).update({
      photoDataList: ["data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/"],
      updatedAt: serverTimestamp(),
    })
  );

  // Removing all photos back to empty array succeeds
  await assertSucceeds(
    maleDb.collection("publicProfiles").doc(newMaleUid).update({
      photoDataList: [],
      updatedAt: serverTimestamp(),
    })
  );
});

test("Disappearing media settings, Storage-backed long videos, and participant expired-media cleanup", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(FEMALE_OTHER_UID).firestore();

  // Updating disappearingMediaDurationSec on private user succeeds
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).update({
      disappearingMediaDurationSec: 300,
      updatedAt: serverTimestamp(),
    })
  );

  // Establish conversation
  const pid = pairId(MALE_UID, FEMALE_UID);
  const members = sortedPair(MALE_UID, FEMALE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("connections").doc(pid).set({
      memberUids: members,
      sourceRequestId: "req_media",
      conversationId: pid,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await db.collection("conversations").doc(pid).set({
      memberUids: members,
      userAId: members[0],
      userAName: "Female",
      userAPhoto: "",
      userBId: members[1],
      userBName: "Male",
      userBPhoto: "",
      connectionId: pid,
      status: "ACTIVE",
      lastMessageText: "",
      lastMessageAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  // Storage-backed 185-second portrait HD video with disappearing expiration succeeds
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc("vid_long_1").set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "VIDEO",
      text: "",
      mediaData: "",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/test/o/vid_long_1.mp4",
      mediaStoragePath: `conversations/${pid}/media/vid_long_1/original.mp4`,
      thumbnailData: "data:image/jpeg;base64,/9j/4AAQ",
      mediaWidth: 1080,
      mediaHeight: 1920,
      mediaDurationMs: 185000,
      mediaMimeType: "video/mp4",
      mediaSizeBytes: 24500000,
      mediaFileName: "pokhara_sunset.mp4",
      audioDurationSec: 185,
      waveform: [],
      disappearingDurationSec: 300,
      expiresAt: futureTimestamp(1),
      expired: false,
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );

  // Non-expired video cannot be deleted by recipient
  await assertFails(
    femaleDb.collection("conversations").doc(pid).collection("messages").doc("vid_long_1").delete()
  );

  // Expired disappearing photo can be cleaned up by either participant, but never by an outsider
  const pastTime = new Date(Date.now() - 60 * 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore()
      .collection("conversations").doc(pid)
      .collection("messages").doc("img_expired_1")
      .set({
        senderUid: MALE_UID,
        memberUids: members,
        type: "IMAGE",
        text: "",
        mediaData: "",
        mediaUrl: "https://firebasestorage.googleapis.com/v0/b/test/o/img_exp.jpg",
        mediaStoragePath: `conversations/${pid}/media/img_expired_1/original.jpg`,
        mediaWidth: 1200,
        mediaHeight: 1800,
        audioDurationSec: 0,
        waveform: [],
        disappearingDurationSec: 300,
        expiresAt: pastTime,
        expired: false,
        moderationStatus: "active",
        createdAt: pastTime,
      });
  });

  await assertFails(
    outsiderDb.collection("conversations").doc(pid).collection("messages").doc("img_expired_1").delete()
  );
  await assertSucceeds(
    femaleDb.collection("conversations").doc(pid).collection("messages").doc("img_expired_1").delete()
  );
});

test("1 interest per 24h day & multiple interests on same profile denied by default", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");
  await seedUser(FEMALE_OTHER_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();

  // 1. Send first interest to FEMALE_UID -> succeeds
  const req1 = "req_daily_1";
  const batch1 = maleDb.batch();
  batch1.set(maleDb.collection("interestRequests").doc(req1), {
    fromUid: MALE_UID,
    toUid: FEMALE_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Srijana",
    toPhoto: "",
    toLocation: "Kathmandu",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  batch1.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_UID), {
    targetUid: FEMALE_UID,
    requestId: req1,
    createdAt: serverTimestamp(),
  });
  batch1.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: req1,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(batch1.commit());

  // 2. Withdraw req1 so activeOutgoingRequestId becomes ""
  const withdrawBatch = maleDb.batch();
  withdrawBatch.update(maleDb.collection("interestRequests").doc(req1), {
    status: "WITHDRAWN",
    updatedAt: serverTimestamp(),
    decisionAt: serverTimestamp(),
  });
  withdrawBatch.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: "",
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(withdrawBatch.commit());

  // 3. Cannot delete or overwrite sentTargets lock
  await assertFails(
    maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_UID).delete()
  );

  // 4. Cannot send a second interest to a different profile within 24 hours (1-day rule)
  const reqSameDay = "req_daily_2";
  const sameDayBatch = maleDb.batch();
  sameDayBatch.set(maleDb.collection("interestRequests").doc(reqSameDay), {
    fromUid: MALE_UID,
    toUid: FEMALE_OTHER_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Anita",
    toPhoto: "",
    toLocation: "Pokhara",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  sameDayBatch.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_OTHER_UID), {
    targetUid: FEMALE_OTHER_UID,
    requestId: reqSameDay,
    createdAt: serverTimestamp(),
  });
  sameDayBatch.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: reqSameDay,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertFails(sameDayBatch.commit());

  // 5. Simulate 25 hours elapsed; multiple interest on FEMALE_UID STILL FAILS, while new target FEMALE_OTHER_UID SUCCEEDS
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const twentyFiveHoursAgo = new Date(Date.now() - 25 * 60 * 60 * 1000);
    await ctx.firestore().collection("users").doc(MALE_UID).update({
      lastInterestSentAt: twentyFiveHoursAgo,
    });
  });

  const duplicateProfileReq = "req_dup_profile";
  const dupBatch = maleDb.batch();
  dupBatch.set(maleDb.collection("interestRequests").doc(duplicateProfileReq), {
    fromUid: MALE_UID,
    toUid: FEMALE_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Srijana",
    toPhoto: "",
    toLocation: "Kathmandu",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  dupBatch.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: duplicateProfileReq,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertFails(dupBatch.commit());

  const nextDayNewProfileReq = "req_next_day_other";
  const nextDayBatch = maleDb.batch();
  nextDayBatch.set(maleDb.collection("interestRequests").doc(nextDayNewProfileReq), {
    fromUid: MALE_UID,
    toUid: FEMALE_OTHER_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Anita",
    toPhoto: "",
    toLocation: "Pokhara",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  nextDayBatch.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_OTHER_UID), {
    targetUid: FEMALE_OTHER_UID,
    requestId: nextDayNewProfileReq,
    createdAt: serverTimestamp(),
  });
  nextDayBatch.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: nextDayNewProfileReq,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(nextDayBatch.commit());
});

test("v7.5 EXTREME: Fixed Match lock, unmatch, scheduledMessages, customReminders & dual call approval", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");
  await seedUser(FEMALE_OTHER_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();
  const otherFemaleDb = testEnv.authenticatedContext(FEMALE_OTHER_UID).firestore();

  // 1. Male sends interest to Female -> Female approves -> Both enter Fixed Match
  const req1 = "req_fixed_1";
  const pid = pairId(MALE_UID, FEMALE_UID);
  const members = sortedPair(MALE_UID, FEMALE_UID);

  const sendB = maleDb.batch();
  sendB.set(maleDb.collection("interestRequests").doc(req1), {
    fromUid: MALE_UID,
    toUid: FEMALE_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Srijana",
    toPhoto: "",
    toLocation: "Kathmandu",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  sendB.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_UID), {
    targetUid: FEMALE_UID,
    requestId: req1,
    createdAt: serverTimestamp(),
  });
  sendB.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: req1,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(sendB.commit());

  const appB = femaleDb.batch();
  appB.update(femaleDb.collection("interestRequests").doc(req1), {
    status: "APPROVED",
    updatedAt: serverTimestamp(),
    decisionAt: serverTimestamp(),
  });
  appB.set(femaleDb.collection("connections").doc(pid), {
    memberUids: members,
    sourceRequestId: req1,
    conversationId: pid,
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  appB.set(femaleDb.collection("conversations").doc(pid), {
    memberUids: members,
    userAId: members[0],
    userAName: "Srijana",
    userAPhoto: "",
    userBId: members[1],
    userBName: "Rohan",
    userBPhoto: "",
    connectionId: pid,
    status: "ACTIVE",
    lastMessageText: "",
    lastMessageAt: serverTimestamp(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  appB.set(femaleDb.collection("users").doc(MALE_UID).collection("matchLock").doc("active"), {
    partnerUid: FEMALE_UID,
    partnerName: "Srijana",
    conversationId: pid,
    connectionId: pid,
    sourceRequestId: req1,
    createdAt: serverTimestamp(),
  });
  appB.set(femaleDb.collection("users").doc(FEMALE_UID).collection("matchLock").doc("active"), {
    partnerUid: MALE_UID,
    partnerName: "Rohan",
    conversationId: pid,
    connectionId: pid,
    sourceRequestId: req1,
    createdAt: serverTimestamp(),
  });
  await assertSucceeds(appB.commit());

  // 2. While Fixed Match active (even after 25h cooldown cleared), Male CANNOT send interest to FEMALE_OTHER_UID
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).update({
      activeOutgoingRequestId: "",
      updatedAt: serverTimestamp(),
    })
  );
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(MALE_UID).update({
      lastInterestSentAt: new Date(Date.now() - 25 * 60 * 60 * 1000),
    });
  });

  const reqBlocked = "req_blocked_by_fixed_match";
  const blockedB = maleDb.batch();
  blockedB.set(maleDb.collection("interestRequests").doc(reqBlocked), {
    fromUid: MALE_UID,
    toUid: FEMALE_OTHER_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Anita",
    toPhoto: "",
    toLocation: "Pokhara",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  blockedB.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_OTHER_UID), {
    targetUid: FEMALE_OTHER_UID,
    requestId: reqBlocked,
    createdAt: serverTimestamp(),
  });
  blockedB.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: reqBlocked,
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertFails(blockedB.commit());

  // 3. Dual Call Approval & Custom Auto-Approve fields
  const callRef = maleDb.collection("callSessions").doc("call_dual_1");
  await assertSucceeds(
    callRef.set({
      conversationId: pid,
      callerUid: MALE_UID,
      callerName: "Rohan",
      callerPhoto: "",
      calleeUid: FEMALE_UID,
      calleeName: "Srijana",
      calleePhoto: "",
      memberUids: members,
      status: "RINGING",
      callerApproved: false,
      calleeApproved: false,
      autoApproveEnabled: true,
      autoApproveDelaySec: 5,
      autoApproveAtMs: Date.now() + 5000,
      callerAudioChunk: "",
      calleeAudioChunk: "",
      callerSeq: 0,
      calleeSeq: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Male cannot approve on Female's behalf or skip straight to ACCEPTED without calleeApproved
  await assertFails(
    callRef.update({
      callerApproved: true,
      calleeApproved: true,
      status: "ACCEPTED",
      updatedAt: serverTimestamp(),
    })
  );

  // Male approves his side (still RINGING)
  await assertSucceeds(
    callRef.update({
      callerApproved: true,
      status: "RINGING",
      updatedAt: serverTimestamp(),
    })
  );

  // Female approves her side and transitions to ACCEPTED
  await assertSucceeds(
    femaleDb.collection("callSessions").doc("call_dual_1").update({
      calleeApproved: true,
      status: "ACCEPTED",
      updatedAt: serverTimestamp(),
    })
  );

  // 4. Owner-only Scheduled Messages & Custom Event Reminders
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).collection("scheduledMessages").doc("sched_1").set({
      conversationId: pid,
      partnerUid: FEMALE_UID,
      partnerName: "Srijana",
      text: "Good morning! Hope we catch up over chiya today.",
      scheduledForMs: Date.now() + 600000,
      delayLabel: "In 10 minutes",
      status: "PENDING",
      errorMessage: "",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    femaleDb.collection("users").doc(MALE_UID).collection("scheduledMessages").doc("sched_1").get()
  );
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).collection("scheduledMessages").doc("sched_1").update({
      status: "SENT",
      sentAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).collection("customReminders").doc("rem_1").set({
      title: "Patan Museum Walk",
      notes: "Bring umbrella",
      category: "Meetup",
      remindAtMs: Date.now() + 1800000,
      triggered: false,
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    otherFemaleDb.collection("users").doc(MALE_UID).collection("customReminders").doc("rem_1").get()
  );

  // 5. Unmatch ends connection & conversation and removes both Fixed Match locks atomically
  const unmatchB = maleDb.batch();
  unmatchB.update(maleDb.collection("connections").doc(pid), {
    status: "ENDED",
    updatedAt: serverTimestamp(),
  });
  unmatchB.update(maleDb.collection("conversations").doc(pid), {
    status: "ENDED",
    updatedAt: serverTimestamp(),
  });
  unmatchB.delete(maleDb.collection("users").doc(MALE_UID).collection("matchLock").doc("active"));
  unmatchB.delete(maleDb.collection("users").doc(FEMALE_UID).collection("matchLock").doc("active"));
  await assertSucceeds(unmatchB.commit());

  // Now Male can send a new interest to FEMALE_OTHER_UID!
  const postUnmatchB = maleDb.batch();
  postUnmatchB.set(maleDb.collection("interestRequests").doc("req_after_unmatch"), {
    fromUid: MALE_UID,
    toUid: FEMALE_OTHER_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Anita",
    toPhoto: "",
    toLocation: "Pokhara",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  postUnmatchB.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_OTHER_UID), {
    targetUid: FEMALE_OTHER_UID,
    requestId: "req_after_unmatch",
    createdAt: serverTimestamp(),
  });
  postUnmatchB.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: "req_after_unmatch",
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(postUnmatchB.commit());
});

test("Block permissions: blocking works without target matchLock, on re-block, and when reverse block exists; pair reads reject third parties", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");
  await seedUser(FEMALE_OTHER_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();
  const otherFemaleDb = testEnv.authenticatedContext(FEMALE_OTHER_UID).firestore();

  const pid = pairId(MALE_UID, FEMALE_UID);
  const members = sortedPair(MALE_UID, FEMALE_UID);

  // Seed active connection & conversation WITHOUT FEMALE_UID/matchLock/active (simulates legacy or toggled-off match)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("connections").doc(pid).set({
      memberUids: members,
      sourceRequestId: "req_legacy",
      conversationId: pid,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await adminDb.collection("conversations").doc(pid).set({
      memberUids: members,
      userAId: members[0],
      userAName: "Rohan",
      userAPhoto: "",
      userBId: members[1],
      userBName: "Srijana",
      userBPhoto: "",
      connectionId: pid,
      status: "ACTIVE",
      lastMessageText: "",
      lastMessageAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await adminDb.collection("users").doc(MALE_UID).collection("matchLock").doc("active").set({
      partnerUid: FEMALE_UID,
      partnerName: "Srijana",
      conversationId: pid,
      connectionId: pid,
      sourceRequestId: "req_legacy",
      createdAt: serverTimestamp(),
    });
  });

  // 1. Reading non-existent pair docs for self succeeds; probing another user's pair fails
  const nonExistentPid = pairId(MALE_UID, FEMALE_OTHER_UID);
  await assertSucceeds(maleDb.collection("connections").doc(nonExistentPid).get());
  await assertSucceeds(maleDb.collection("conversations").doc(nonExistentPid).get());
  await assertSucceeds(maleDb.collection("blocks").doc(`${MALE_UID}_${FEMALE_OTHER_UID}`).get());
  await assertFails(otherFemaleDb.collection("connections").doc(pid).get());
  await assertFails(otherFemaleDb.collection("conversations").doc(pid).get());

  // 2. Blocking succeeds cleanly even when deleting a missing target matchLock/active
  const blockB1 = maleDb.batch();
  blockB1.set(maleDb.collection("blocks").doc(`${MALE_UID}_${FEMALE_UID}`), {
    blockerUid: MALE_UID,
    blockedUid: FEMALE_UID,
    createdAt: serverTimestamp(),
  });
  blockB1.update(maleDb.collection("connections").doc(pid), {
    status: "BLOCKED",
    updatedAt: serverTimestamp(),
  });
  blockB1.update(maleDb.collection("conversations").doc(pid), {
    status: "BLOCKED",
    updatedAt: serverTimestamp(),
  });
  blockB1.delete(maleDb.collection("users").doc(MALE_UID).collection("matchLock").doc("active"));
  await assertSucceeds(blockB1.commit());

  // Single-doc delete of missing target matchLock also succeeds cleanly after connection is BLOCKED
  await assertSucceeds(
    maleDb.collection("users").doc(FEMALE_UID).collection("matchLock").doc("active").delete()
  );

  // 3. Re-blocking (idempotent .set -> update) succeeds cleanly
  await assertSucceeds(
    maleDb.collection("blocks").doc(`${MALE_UID}_${FEMALE_UID}`).set({
      blockerUid: MALE_UID,
      blockedUid: FEMALE_UID,
      createdAt: serverTimestamp(),
    })
  );

  // 4. Reverse block by Female (while Male's block already exists) succeeds on both blocks and conversations
  const reverseBlockB = femaleDb.batch();
  reverseBlockB.set(femaleDb.collection("blocks").doc(`${FEMALE_UID}_${MALE_UID}`), {
    blockerUid: FEMALE_UID,
    blockedUid: MALE_UID,
    createdAt: serverTimestamp(),
  });
  reverseBlockB.update(femaleDb.collection("conversations").doc(pid), {
    status: "BLOCKED",
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(reverseBlockB.commit());
});

test("Settings toggle: disabling fixedMatchEnabled unlocks sending new interests while keeping match", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");
  await seedUser(FEMALE_OTHER_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const pid = pairId(MALE_UID, FEMALE_UID);
  const members = sortedPair(MALE_UID, FEMALE_UID);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("connections").doc(pid).set({
      memberUids: members,
      sourceRequestId: "req_fixed_toggle",
      conversationId: pid,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await adminDb.collection("users").doc(MALE_UID).collection("matchLock").doc("active").set({
      partnerUid: FEMALE_UID,
      partnerName: "Srijana",
      conversationId: pid,
      connectionId: pid,
      sourceRequestId: "req_fixed_toggle",
      createdAt: serverTimestamp(),
    });
  });

  // Toggle Fixed Match OFF in Settings + delete own matchLock/active
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).update({
      fixedMatchEnabled: false,
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    maleDb.collection("users").doc(MALE_UID).collection("matchLock").doc("active").delete()
  );

  // Now Male can send an interest to FEMALE_OTHER_UID without unmatching FEMALE_UID!
  const unlockB = maleDb.batch();
  unlockB.set(maleDb.collection("interestRequests").doc("req_after_toggle_off"), {
    fromUid: MALE_UID,
    toUid: FEMALE_OTHER_UID,
    fromName: "Rohan",
    fromPhoto: "",
    fromLocation: "Kathmandu",
    toName: "Anita",
    toPhoto: "",
    toLocation: "Pokhara",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: futureTimestamp(7),
  });
  unlockB.set(maleDb.collection("users").doc(MALE_UID).collection("sentTargets").doc(FEMALE_OTHER_UID), {
    targetUid: FEMALE_OTHER_UID,
    requestId: "req_after_toggle_off",
    createdAt: serverTimestamp(),
  });
  unlockB.update(maleDb.collection("users").doc(MALE_UID), {
    activeOutgoingRequestId: "req_after_toggle_off",
    lastInterestSentAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(unlockB.commit());
});

test("v8.0 Mintice: uiStyle preference update, chunked video mediaChunks access control, and expired cleanup", async () => {
  await seedUser(MALE_UID, "Male");
  await seedUser(FEMALE_UID, "Female");
  await seedUser(FEMALE_OTHER_UID, "Female");

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const femaleDb = testEnv.authenticatedContext(FEMALE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(FEMALE_OTHER_UID).firestore();

  // 1. User can persist uiStyle in private /users/{uid}
  for (const style of ["neumorphism", "glassmorphism", "creamy_aesthetic"]) {
    await assertSucceeds(
      maleDb.collection("users").doc(MALE_UID).update({
        uiStyle: style,
        updatedAt: serverTimestamp(),
      })
    );
  }

  // Establish active conversation
  const pid = pairId(MALE_UID, FEMALE_UID);
  const members = sortedPair(MALE_UID, FEMALE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("connections").doc(pid).set({
      memberUids: members,
      sourceRequestId: "req_v8_video",
      conversationId: pid,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await db.collection("conversations").doc(pid).set({
      memberUids: members,
      userAId: members[0],
      userAName: "Female",
      userAPhoto: "",
      userBId: members[1],
      userBName: "Male",
      userBPhoto: "",
      connectionId: pid,
      status: "ACTIVE",
      lastMessageText: "",
      lastMessageAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  const path = require("node:path");
  const rutDir = path.dirname(require.resolve("@firebase/rules-unit-testing"));
  const fbCompat = require(require.resolve("firebase/compat/app", { paths: [rutDir] }));
  require(require.resolve("firebase/compat/firestore", { paths: [rutDir] }));
  const toBytes = (arr) => fbCompat.firestore.Blob.fromUint8Array(arr);

  // 2. Sender uploads fallback binary mediaChunks for a VIDEO message before saving parent message
  const msgId = "vid_chunked_1";
  const chunkRef = maleDb
    .collection("conversations").doc(pid)
    .collection("messages").doc(msgId)
    .collection("mediaChunks").doc("0");

  await assertSucceeds(
    chunkRef.set({
      index: 0,
      totalChunks: 1,
      senderUid: MALE_UID,
      memberUids: members,
      data: toBytes(new Uint8Array([0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70])),
      createdAt: serverTimestamp(),
    })
  );

  // Oversized chunk (> 700 KB) rejected
  await assertFails(
    maleDb
      .collection("conversations").doc(pid)
      .collection("messages").doc(msgId)
      .collection("mediaChunks").doc("1")
      .set({
        index: 1,
        totalChunks: 2,
        senderUid: MALE_UID,
        memberUids: members,
        data: toBytes(new Uint8Array(750 * 1024)),
        createdAt: serverTimestamp(),
      })
  );

  // 3. Sender saves VIDEO message pointing to firestore-chunks://
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc(msgId).set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "VIDEO",
      text: "",
      mediaData: "",
      mediaUrl: `firestore-chunks://${pid}/${msgId}`,
      mediaStoragePath: "",
      mediaChunkCount: 1,
      thumbnailData: "data:image/jpeg;base64,/9j/4AAQ",
      mediaWidth: 1080,
      mediaHeight: 1920,
      mediaDurationMs: 65000,
      mediaMimeType: "video/mp4",
      mediaSizeBytes: 8,
      mediaFileName: "video.mp4",
      audioDurationSec: 65,
      waveform: [],
      disappearingDurationSec: 0,
      expired: false,
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );

  // 4. Both participants can read/list chunks; outsider CANNOT read or write chunks
  await assertSucceeds(
    femaleDb.collection("conversations").doc(pid).collection("messages").doc(msgId).collection("mediaChunks").get()
  );
  await assertFails(
    outsiderDb.collection("conversations").doc(pid).collection("messages").doc(msgId).collection("mediaChunks").doc("0").get()
  );
  await assertFails(
    outsiderDb.collection("conversations").doc(pid).collection("messages").doc("forged").collection("mediaChunks").doc("0").set({
      index: 0,
      totalChunks: 1,
      senderUid: FEMALE_OTHER_UID,
      memberUids: members,
      data: toBytes(new Uint8Array([1, 2, 3])),
      createdAt: serverTimestamp(),
    })
  );

  // 5. Recipient cannot delete non-expired sender's video chunks, but sender can delete both chunk & message
  await assertFails(
    femaleDb.collection("conversations").doc(pid).collection("messages").doc(msgId).collection("mediaChunks").doc("0").delete()
  );
  await assertSucceeds(chunkRef.delete());
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc(msgId).delete()
  );

  // 6. Any-document (DOCUMENT) message sending allowed for participants, denied for outsiders, deletable by sender
  const docMsgId = "doc_msg_1";
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc(docMsgId).set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "DOCUMENT",
      text: "",
      mediaData: "",
      mediaUrl: `firestore-chunks://${pid}/${docMsgId}`,
      mediaStoragePath: "",
      mediaChunkCount: 2,
      mediaWidth: 0,
      mediaHeight: 0,
      mediaDurationMs: 0,
      mediaMimeType: "application/pdf",
      mediaSizeBytes: 850000,
      mediaFileName: "Itinerary.pdf",
      audioDurationSec: 0,
      waveform: [],
      disappearingDurationSec: 0,
      expired: false,
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    outsiderDb.collection("conversations").doc(pid).collection("messages").doc("doc_forged").set({
      senderUid: FEMALE_OTHER_UID,
      memberUids: members,
      type: "DOCUMENT",
      text: "",
      mediaData: "data:application/pdf;base64,JVBERi0xLjQ=",
      mediaUrl: "",
      mediaMimeType: "application/pdf",
      mediaSizeBytes: 12,
      mediaFileName: "Intruder.pdf",
      audioDurationSec: 0,
      waveform: [],
      disappearingDurationSec: 0,
      expired: false,
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    femaleDb.collection("conversations").doc(pid).collection("messages").doc(docMsgId).delete()
  );
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc(docMsgId).delete()
  );
});

test("SummerShot 9.1: STICKER chat messages & scheduled media messages pass rules safely", async () => {
  const members = sortedPair(FEMALE_UID, MALE_UID);
  const pid = pairId(FEMALE_UID, MALE_UID);
  await seedUser(FEMALE_UID, "Female");
  await seedUser(MALE_UID, "Male");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("connections").doc(pid).set({
      memberUids: members,
      userAId: members[0],
      userBId: members[1],
      sourceRequestId: "req1",
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await db.collection("conversations").doc(pid).set({
      memberUids: members,
      userAId: members[0],
      userAName: "Female",
      userAPhoto: "",
      userBId: members[1],
      userBName: "Male",
      userBPhoto: "",
      connectionId: pid,
      status: "ACTIVE",
      lastMessageText: "",
      lastMessageAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  const maleDb = testEnv.authenticatedContext(MALE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(FEMALE_OTHER_UID).firestore();

  // 1. STICKER message with PNG data URI succeeds for participant
  const stickerMsgId = "sticker_1";
  await assertSucceeds(
    maleDb.collection("conversations").doc(pid).collection("messages").doc(stickerMsgId).set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "STICKER",
      text: "",
      mediaData: "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=",
      mediaUrl: "",
      mediaStoragePath: "",
      mediaWidth: 512,
      mediaHeight: 512,
      mediaDurationMs: 0,
      mediaMimeType: "image/png",
      mediaSizeBytes: 95,
      mediaFileName: "heart_sticker.png",
      audioDurationSec: 0,
      waveform: [],
      disappearingDurationSec: 0,
      expired: false,
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );

  // STICKER without payload rejected
  await assertFails(
    maleDb.collection("conversations").doc(pid).collection("messages").doc("sticker_empty").set({
      senderUid: MALE_UID,
      memberUids: members,
      type: "STICKER",
      text: "",
      mediaData: "",
      mediaUrl: "",
      mediaMimeType: "image/png",
      audioDurationSec: 0,
      waveform: [],
      moderationStatus: "active",
      createdAt: serverTimestamp(),
    })
  );

  // 2. Scheduled media message (VIDEO with empty caption) allowed for owner
  const schedRef = maleDb.collection("users").doc(MALE_UID).collection("scheduledMessages").doc("sched_vid_1");
  await assertSucceeds(
    schedRef.set({
      conversationId: pid,
      partnerUid: FEMALE_UID,
      partnerName: "Srijana",
      type: "VIDEO",
      text: "",
      localMediaPath: "/data/user/0/com.aistudio.meromayalu/files/scheduled_media/sched_vid_1.mp4",
      mediaMimeType: "video/mp4",
      mediaFileName: "clip.mp4",
      mediaDurationMs: 12000,
      mediaSizeBytes: 2400000,
      mediaWidth: 1080,
      mediaHeight: 1920,
      thumbnailData: "data:image/jpeg;base64,/9j/4AAQ",
      audioDurationSec: 12,
      waveform: [],
      retryCount: 0,
      scheduledForMs: Date.now() + 60000,
      delayLabel: "In 1 min",
      status: "PENDING",
      errorMessage: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Scheduled media without localMediaPath rejected
  await assertFails(
    maleDb.collection("users").doc(MALE_UID).collection("scheduledMessages").doc("sched_vid_bad").set({
      conversationId: pid,
      partnerUid: FEMALE_UID,
      partnerName: "Srijana",
      type: "IMAGE",
      text: "",
      localMediaPath: "",
      scheduledForMs: Date.now() + 60000,
      delayLabel: "In 1 min",
      status: "PENDING",
      createdAt: serverTimestamp(),
    })
  );

  // Reschedule / edit caption -> transition to SENDING -> SENT succeeds
  await assertSucceeds(
    schedRef.update({
      text: "Updated sunset video",
      scheduledForMs: Date.now() + 120000,
      delayLabel: "In 2 min",
      status: "SENDING",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    schedRef.update({
      status: "SENT",
      sentAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Outsider cannot read/write another user's scheduled media
  await assertFails(outsiderDb.collection("users").doc(MALE_UID).collection("scheduledMessages").doc("sched_vid_1").get());
});



