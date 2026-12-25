const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-raistar-fb614874-c5cb-440b-9de1-b97af4a44b90";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

function pastTimestamp() {
  return new Date(Date.now() - 1000);
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: "127.0.0.1",
      port: 8085,
      rules: fs.readFileSync("firestore.rules", "utf8"),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function dbFor(uid) {
  const ctx = uid ? testEnv.authenticatedContext(uid) : testEnv.unauthenticatedContext();
  return ctx.firestore(DATABASE_ID);
}

test("unauthenticated users cannot read or write projects, ideas, brandKits, or sharedPresets", async () => {
  const unauth = dbFor(null);
  await assertFails(unauth.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/creatorIdeas`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/brandKits`).get());
  await assertFails(unauth.collection("sharedPresets").get());
});

test("owner can create, update, list, and delete creatorIdeas while other users are blocked", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const ref = aliceDb.doc(`users/${ALICE_UID}/creatorIdeas/idea_01`);
  const now = pastTimestamp();

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      title: "3 Hooks for Viral Reels",
      body: "Start with fast whip-pan zoom and Hinglish caption.",
      platform: "Reels",
      status: "Idea",
      accentColorHex: 0xff00e5ff,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ref.update({
      status: "Editing",
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/creatorIdeas`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/creatorIdeas/idea_01`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/creatorIdeas/idea_01`).delete());
  await assertSucceeds(ref.delete());
});

test("owner can create and update brandKits with validated cornerPosition and bounds", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const ref = aliceDb.doc(`users/${ALICE_UID}/brandKits/default`);
  const now = pastTimestamp();

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      brandName: "Sundar Studio",
      watermarkHandle: "@sundarrsharma",
      primaryColorHex: 0xff00e5ff,
      accentColorHex: 0xffa855f7,
      cornerPosition: "BOTTOM_RIGHT",
      opacity: 0.85,
      scale: 1.0,
      watermarkEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    ref.update({
      cornerPosition: "CENTER_INVALID",
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    ref.update({
      opacity: 0.7,
      watermarkEnabled: false,
      updatedAt: pastTimestamp(),
    })
  );
});

test("sharedPresets allows signed-in read and author-only write/delete", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const ref = aliceDb.doc("sharedPresets/qr_preset_1");
  const now = pastTimestamp();

  await assertSucceeds(
    ref.set({
      authorId: ALICE_UID,
      authorName: "Alice",
      title: "Teal Orange Cinema LUT",
      presetType: "COLOR_LUT",
      presetPayload: '{"exposure":0.1,"contrast":0.2}',
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.doc("sharedPresets/qr_preset_1").get());
  await assertSucceeds(bobDb.collection("sharedPresets").get());

  await assertFails(
    bobDb.doc("sharedPresets/qr_preset_1").update({
      title: "Hijacked",
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(bobDb.doc("sharedPresets/qr_preset_1").delete());

  await assertFails(
    aliceDb.doc("sharedPresets/qr_preset_future").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      title: "Future Preset",
      presetType: "VFX_PACK",
      presetPayload: "{}",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(ref.delete());
});

test("trendingTemplates allows signed-in read and enforces strict author schema validation", async () => {
  const unauth = dbFor(null);
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const ref = aliceDb.doc("trendingTemplates/auto_tpl_1");
  const now = pastTimestamp();

  await assertFails(unauth.collection("trendingTemplates").get());
  await assertFails(unauth.doc("trendingTemplates/auto_tpl_1").get());

  await assertSucceeds(
    ref.set({
      authorId: ALICE_UID,
      title: "IPL Phonk Velocity",
      category: "REELS",
      tagline: "Auto-synced 9:16 sports hype edit with 4D Time Echo.",
      aspectRatio: "RATIO_9_16",
      audioTrackId: "drift_phonk_808",
      lutPreset: "ANIME_VIBRANT",
      effectType: "TIME_ECHO_4D",
      transitionPreset: "GLITCH_CUT",
      popularityLabel: "Auto Viral",
      trendTopic: "Cricket IPL Highlights",
      headline1: "MATCH DAY",
      headline2: "UNSTOPPABLE",
      captionHook: "WAIT FOR IT",
      tags: ["cricket", "ipl", "live", "trending"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Another signed-in creator can read & list trending blueprints
  await assertSucceeds(bobDb.doc("trendingTemplates/auto_tpl_1").get());
  await assertSucceeds(bobDb.collection("trendingTemplates").get());

  // Other creator cannot modify or delete Alice's published trend blueprint
  await assertFails(
    bobDb.doc("trendingTemplates/auto_tpl_1").update({
      title: "Tampered",
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(bobDb.doc("trendingTemplates/auto_tpl_1").delete());

  // Shadow field or invalid category enum must fail
  await assertFails(
    aliceDb.doc("trendingTemplates/auto_tpl_invalid").set({
      id: "auto_tpl_invalid",
      authorId: ALICE_UID,
      title: "Bad Enum",
      category: "INVALID_CAT",
      tagline: "Test",
      aspectRatio: "RATIO_9_16",
      audioTrackId: "drift_phonk_808",
      lutPreset: "ANIME_VIBRANT",
      effectType: "TIME_ECHO_4D",
      transitionPreset: "GLITCH_CUT",
      popularityLabel: "Live",
      trendTopic: "Music",
      headline1: "ONE",
      headline2: "TWO",
      captionHook: "HOOK",
      tags: ["live"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(ref.delete());
});

