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
const ADMIN_UID = "admin_1";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).collection("saved_items").get());
  await assertFails(db.collection("feedback_reports").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_1").set({
      userId: ALICE_UID, itemType: "TREND", title: "Test", subtitle: "", source: "Google Trends",
      platform: "Google", country: "US", url: "https://trends.google.com", content: "",
      dataFreshness: "Live", verifiedSource: true, createdAt: now, updatedAt: now,
    })
  );
});

test("Owner can create, list, update, and delete saved items; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_1").set({
      userId: ALICE_UID, itemType: "TREND", title: "AI Update", subtitle: "Rising fast",
      source: "Google Trends", platform: "Web", country: "US", url: "https://trends.google.com",
      content: "Details", dataFreshness: "Live", verifiedSource: true, createdAt: created, updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_items").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_1").get());

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_1").update({
      title: "AI Update v2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_2").set({
      userId: ALICE_UID, itemType: "TREND", title: "Bad", subtitle: "", source: "Src",
      platform: "Web", country: "US", url: "", content: "", dataFreshness: "Live",
      verifiedSource: true, createdAt: created, updatedAt: created, ghostField: true,
    })
  );
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_3").set({
      userId: ALICE_UID, itemType: "TREND", title: "Future", subtitle: "", source: "Src",
      platform: "Web", country: "US", url: "", content: "", dataFreshness: "Live",
      verifiedSource: true, createdAt: new Date(Date.now() + 60000), updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").doc("item_1").delete());
});

test("Preferences read/write scoped to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const prefs = {
    userId: ALICE_UID, themeMode: "OLED_BLACK", selectedCountry: "US", compareCountry: "JP",
    notifyViral: true, notifyBreaking: true, notifyRegional: true, notifyPersonalities: false,
    notifySaved: true, notifyBriefing: true, briefingHour: 8, briefingMinute: 0,
    quietStartHour: 22, quietEndHour: 7, frequency: "DAILY", updatedAt: now,
  };
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set(prefs));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("other_doc").set(prefs));
});

test("Feedback reports enforce user ownership and role-based admin access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const nonAdminDb = testEnv.authenticatedContext("spoof_1", { email: "spoof@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
  });

  await assertSucceeds(
    aliceDb.collection("feedback_reports").doc("rep_1").set({
      userId: ALICE_UID, reportType: "FEEDBACK", subject: "Great app",
      message: "Love OLED black mode!", appVersion: "1.0", status: "OPEN",
      createdAt: now, updatedAt: now,
    })
  );

  // User cannot forge initial status
  await assertFails(
    aliceDb.collection("feedback_reports").doc("rep_2").set({
      userId: ALICE_UID, reportType: "BUG", subject: "Forged",
      message: "Test", appVersion: "1.0", status: "RESOLVED",
      createdAt: now, updatedAt: now,
    })
  );

  // Scoped query works; unfiltered list denied for normal users
  await assertSucceeds(aliceDb.collection("feedback_reports").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("feedback_reports").get());
  await assertFails(bobDb.collection("feedback_reports").doc("rep_1").get());

  // Non-admin user cannot list or update even with verified email
  await assertFails(nonAdminDb.collection("feedback_reports").get());
  await assertFails(nonAdminDb.collection("feedback_reports").doc("rep_1").update({ status: "REVIEWED", updatedAt: new Date(Date.now() - 500) }));

  // Role-based admin (/admins/{uid}) can list and update status
  await assertSucceeds(adminDb.collection("feedback_reports").get());
  await assertSucceeds(adminDb.collection("feedback_reports").doc("rep_1").update({ status: "REVIEWED", updatedAt: new Date(Date.now() - 500) }));
});

test("Custom APIs sync strictly per owner and reject insecure URLs or secret ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_apis").doc("api_abc123").set({
      userId: ALICE_UID, name: "TechCrunch", url: "https://techcrunch.com/feed/",
      format: "RSS", authHeaderName: "", authHeaderPrefix: "", requiresKey: false,
      enabled: true, createdAt: created, updatedAt: created,
    })
  );

  // Owner can list, customize, toggle, and delete
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("custom_apis").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_apis").doc("api_abc123").update({
      name: "TechCrunch News",
      enabled: false,
      requiresKey: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other users cannot read or modify
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_apis").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_apis").doc("api_abc123").delete());

  // Non-HTTPS URL rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_apis").doc("api_http").set({
      userId: ALICE_UID, name: "Insecure", url: "http://example.com/feed.xml",
      format: "RSS", authHeaderName: "", authHeaderPrefix: "", requiresKey: false,
      enabled: true, createdAt: created, updatedAt: created,
    })
  );

  // Raw secret key field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_apis").doc("api_secret").set({
      userId: ALICE_UID, name: "Bad", url: "https://example.com/api",
      format: "JSON", authHeaderName: "Authorization", authHeaderPrefix: "Bearer ", requiresKey: true,
      enabled: true, createdAt: created, updatedAt: created, apiKey: "secret123",
    })
  );

  // Owner can delete
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("custom_apis").doc("api_abc123").delete());
});
