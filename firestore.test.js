const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_winter_1";
const BOB_UID = "bob_winter_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPage(ts) {
  return {
    title: "Итоги года",
    subtitle: "Мои главные победы и тепло",
    body: "Этот год подарил много светлых моментов.",
    theme: "emerald_gold",
    kind: "notes",
    orderIndex: 0,
    items: ["1|Выучить новое дело", "0|Поехать в зимний лес"],
    photoFiles: ["photo_001.jpg"],
    photoCaptions: ["Вечер у ёлки"],
    dateLabel: "25 дек 2026",
    favorite: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCover(ts) {
  return {
    notebookTitle: "Зимний блокнот",
    notebookSubtitle: "Волшебные планы и воспоминания",
    yearLabel: "2027",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write pages or cover", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pages").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pages").doc("page_1").set(validPage(ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meta").doc("cover").set(validCover(ts)));
});

test("Owner can list, create, partially update, and delete notebook pages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const pagesCol = aliceDb.collection("users").doc(ALICE_UID).collection("pages");

  // Empty list query matches repository observePages()
  await assertSucceeds(pagesCol.orderBy("orderIndex", "asc").get());

  // Create matching Kotlin payload (no id field)
  await assertSucceeds(pagesCol.doc("page_1").set(validPage(ts)));

  // Partial update preserving createdAt
  await assertSucceeds(
    pagesCol.doc("page_1").update({
      title: "Итоги волшебного года",
      favorite: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    pagesCol.doc("page_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra ghost field (id or isAdmin)
  await assertFails(
    pagesCol.doc("page_2").set({
      ...validPage(ts),
      id: "page_2",
    })
  );

  // Reject invalid theme
  await assertFails(
    pagesCol.doc("page_3").set({
      ...validPage(ts),
      theme: "neon_pink",
    })
  );

  // Reject future timestamp
  await assertFails(
    pagesCol.doc("page_4").set(validPage(new Date(Date.now() + 60000)))
  );

  // Delete succeeds
  await assertSucceeds(pagesCol.doc("page_1").delete());
});

test("Owner can create and update cover metadata", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const coverRef = aliceDb.collection("users").doc(ALICE_UID).collection("meta").doc("cover");

  await assertSucceeds(coverRef.set(validCover(ts)));
  await assertSucceeds(
    coverRef.update({
      notebookTitle: "Наш Новый год",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    coverRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's notebook", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("pages").doc("page_1").set(validPage(ts));
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("meta").doc("cover").set(validCover(ts));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pages").doc("page_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pages").doc("page_1").update({
    title: "Hacked",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pages").doc("page_1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meta").doc("cover").get());
});

test("Bounded arrays and string length limits are enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const pagesCol = aliceDb.collection("users").doc(ALICE_UID).collection("pages");

  await assertFails(
    pagesCol.doc("too_many_photos").set({
      ...validPage(ts),
      photoFiles: ["1", "2", "3", "4", "5", "6", "7", "8", "9"],
    })
  );

  await assertFails(
    pagesCol.doc("empty_title").set({
      ...validPage(ts),
      title: "",
    })
  );

  await assertFails(
    pagesCol.doc("bad id with spaces").set(validPage(ts))
  );
});
