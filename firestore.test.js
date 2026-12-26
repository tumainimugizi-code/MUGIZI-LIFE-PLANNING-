const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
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

test("Unauthenticated users cannot read or write private life records", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE}/goals`).get());
  await assertFails(db.collection(`users/${ALICE}/transactions`).get());
  await assertFails(
    db.doc(`users/${ALICE}/tasks/t1`).set({
      userId: ALICE,
      title: "Sneak task",
      priority: "HIGH",
      dayOfWeek: 1,
      scheduledDate: "2026-12-26",
      scheduledTime: "09:00",
      recurrence: "NONE",
      category: "PERSONAL",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Test goal full lifecycle: create, read back, list, update, enforce rules, and delete", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);
  const goalRef = db.doc(`users/${ALICE}/goals/test_goal_1`);

  await assertSucceeds(
    goalRef.set({
      userId: ALICE,
      title: "Test Goal: Save emergency fund",
      category: "FINANCE",
      targetDate: "2027-06-30",
      progressPercent: 40,
      notes: "Monthly plan",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Read back single document and verify all fields persisted accurately
  const createdSnap = await assertSucceeds(goalRef.get());
  assert.equal(createdSnap.exists, true);
  assert.equal(createdSnap.data().userId, ALICE);
  assert.equal(createdSnap.data().title, "Test Goal: Save emergency fund");
  assert.equal(createdSnap.data().category, "FINANCE");
  assert.equal(createdSnap.data().progressPercent, 40);
  assert.equal(createdSnap.data().completed, false);

  // List collection and verify test goal appears
  const listSnap = await assertSucceeds(db.collection(`users/${ALICE}/goals`).get());
  assert.equal(listSnap.size, 1);
  assert.equal(listSnap.docs[0].id, "test_goal_1");

  // Valid completion transition (100% + completed=true)
  await assertSucceeds(
    goalRef.update({
      progressPercent: 100,
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const updatedSnap = await assertSucceeds(goalRef.get());
  assert.equal(updatedSnap.data().progressPercent, 100);
  assert.equal(updatedSnap.data().completed, true);

  // Reject inconsistent state: completed=true with progressPercent=50
  await assertFails(
    goalRef.update({
      progressPercent: 50,
      completed: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp
  await assertFails(
    db.doc(`users/${ALICE}/goals/g2`).set({
      userId: ALICE,
      title: "Future timestamp attack",
      category: "PERSONAL",
      targetDate: "2027-01-01",
      progressPercent: 0,
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject @DocumentId "id" ghost field
  await assertFails(
    db.doc(`users/${ALICE}/goals/g3`).set({
      id: "g3",
      userId: ALICE,
      title: "Ghost ID",
      category: "PERSONAL",
      targetDate: "2027-01-01",
      progressPercent: 0,
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Delete and confirm gone
  await assertSucceeds(goalRef.delete());
  const deletedSnap = await assertSucceeds(goalRef.get());
  assert.equal(deletedSnap.exists, false);
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's private data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 5000);
    await ctx.firestore().doc(`users/${ALICE}/transactions/tx1`).set({
      userId: ALICE,
      type: "INCOME",
      category: "Business",
      title: "Book sales",
      amountTsh: 250000,
      date: "2026-12-26",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertFails(bobDb.doc(`users/${ALICE}/transactions/tx1`).get());
  await assertFails(bobDb.collection(`users/${ALICE}/transactions`).get());
  await assertFails(bobDb.doc(`users/${ALICE}/transactions/tx1`).update({ amountTsh: 1, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.doc(`users/${ALICE}/transactions/tx1`).delete());
});

test("Owner can CRUD profile, tasks (strict time regex), reminders, finance, health, business, projects, and AI messages", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);

  // 1. User Profile
  const profileRef = db.doc(`users/${ALICE}`);
  await assertSucceeds(
    profileRef.set({
      userId: ALICE,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "sw",
      themeMode: "system",
      soundEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(profileRef.update({ preferredLanguage: "en", updatedAt: new Date(Date.now() - 500) }));
  const profileSnap = await assertSucceeds(profileRef.get());
  assert.equal(profileSnap.data().preferredLanguage, "en");

  // 2. Tasks (valid HH:mm succeeds; invalid 25:00 rejected)
  const taskRef = db.doc(`users/${ALICE}/tasks/t1`);
  await assertSucceeds(
    taskRef.set({
      userId: ALICE,
      title: "Plan week",
      priority: "HIGH",
      dayOfWeek: 1,
      scheduledDate: "2026-12-26",
      scheduledTime: "09:00",
      recurrence: "WEEKLY",
      category: "PERSONAL",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    db.doc(`users/${ALICE}/tasks/t_bad_time`).set({
      userId: ALICE,
      title: "Invalid time",
      priority: "LOW",
      dayOfWeek: 1,
      scheduledDate: "2026-12-26",
      scheduledTime: "25:00",
      recurrence: "NONE",
      category: "PERSONAL",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(taskRef.update({ completed: true, updatedAt: new Date(Date.now() - 500) }));
  assert.equal((await assertSucceeds(taskRef.get())).data().completed, true);
  await assertSucceeds(taskRef.delete());

  // 3. Reminders
  const remRef = db.doc(`users/${ALICE}/reminders/rem1`);
  await assertSucceeds(
    remRef.set({
      userId: ALICE,
      title: "Morning water",
      message: "Drink 2 glasses",
      scheduledDate: "2026-12-27",
      hour: 7,
      minute: 30,
      repeatInterval: "DAILY",
      soundEnabled: true,
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(remRef.update({ enabled: false, updatedAt: new Date(Date.now() - 500) }));
  assert.equal((await assertSucceeds(remRef.get())).data().enabled, false);
  await assertSucceeds(remRef.delete());

  // 4. Transactions & Budgets
  const txRef = db.doc(`users/${ALICE}/transactions/tx1`);
  await assertSucceeds(
    txRef.set({
      userId: ALICE,
      type: "INCOME",
      category: "Salary",
      title: "Monthly pay",
      amountTsh: 500000,
      date: "2026-12-26",
      notes: "Bank transfer",
      createdAt: now,
      updatedAt: now,
    })
  );
  assert.equal((await assertSucceeds(txRef.get())).data().amountTsh, 500000);
  await assertSucceeds(txRef.delete());

  const budgetRef = db.doc(`users/${ALICE}/budgets/b1`);
  await assertSucceeds(
    budgetRef.set({
      userId: ALICE,
      category: "Food",
      monthlyLimitTsh: 200000,
      createdAt: now,
      updatedAt: now,
    })
  );
  assert.equal((await assertSucceeds(budgetRef.get())).data().monthlyLimitTsh, 200000);
  await assertSucceeds(budgetRef.delete());

  // 5. Health Logs
  const healthRef = db.doc(`users/${ALICE}/health_logs/2026-12-26`);
  await assertSucceeds(
    healthRef.set({
      userId: ALICE,
      date: "2026-12-26",
      waterGlasses: 4,
      sleepHours: 7.5,
      exerciseMinutes: 30,
      mealsCount: 2,
      mood: "GOOD",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(healthRef.update({ waterGlasses: 6, updatedAt: new Date(Date.now() - 500) }));
  assert.equal((await assertSucceeds(healthRef.get())).data().waterGlasses, 6);
  await assertSucceeds(healthRef.delete());

  // 6. Business Entries
  const bizRef = db.doc(`users/${ALICE}/business_entries/biz1`);
  await assertSucceeds(
    bizRef.set({
      userId: ALICE,
      itemName: "Math Workbook",
      entryType: "SALE",
      quantity: 5,
      amountTsh: 75000,
      customerOrNote: "School order",
      date: "2026-12-26",
      createdAt: now,
      updatedAt: now,
    })
  );
  assert.equal((await assertSucceeds(bizRef.get())).data().amountTsh, 75000);
  await assertSucceeds(bizRef.delete());

  // 7. Projects
  const projRef = db.doc(`users/${ALICE}/projects/proj1`);
  await assertSucceeds(
    projRef.set({
      userId: ALICE,
      name: "House Construction",
      projectType: "CONSTRUCTION",
      location: "Dar es Salaam",
      budgetTsh: 40000000,
      spentTsh: 5000000,
      progressPercent: 15,
      nextMilestone: "Foundation slab",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(projRef.update({ progressPercent: 25, updatedAt: new Date(Date.now() - 500) }));
  assert.equal((await assertSucceeds(projRef.get())).data().progressPercent, 25);
  await assertSucceeds(projRef.delete());

  // 8. AI Messages (immutable once saved)
  const aiRef = db.doc(`users/${ALICE}/ai_messages/m1`);
  await assertSucceeds(
    aiRef.set({
      userId: ALICE,
      fromUser: true,
      text: "Analyze my unfinished tasks",
      createdAt: now,
      updatedAt: now,
    })
  );
  assert.equal((await assertSucceeds(aiRef.get())).data().text, "Analyze my unfinished tasks");
  await assertFails(
    aiRef.update({
      text: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aiRef.delete());
});

test("Family workspace supports atomic batch creation (existsAfter/getAfter) and member query isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  // Matches Kotlin FirestoreLifeRepository.createFamilyGroup() atomic WriteBatch
  const batch = aliceDb.batch();
  batch.set(aliceDb.doc("families/fam1"), {
    ownerId: ALICE,
    name: "Familia Yetu",
    inviteCode: "LIFE2027",
    memberUids: [ALICE],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.doc(`families/fam1/members/${ALICE}`), {
    memberUid: ALICE,
    ownerId: ALICE,
    displayName: "Alice",
    role: "OWNER",
    memberUids: [ALICE],
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  const famSnap = await assertSucceeds(aliceDb.doc("families/fam1").get());
  assert.equal(famSnap.exists, true);
  assert.equal(famSnap.data().name, "Familia Yetu");

  const memberSnap = await assertSucceeds(aliceDb.doc(`families/fam1/members/${ALICE}`).get());
  assert.equal(memberSnap.exists, true);
  assert.equal(memberSnap.data().role, "OWNER");

  // Unfiltered family list fails
  await assertFails(bobDb.collection("families").get());
  // Bob cannot read Alice's family before joining
  await assertFails(bobDb.doc("families/fam1").get());
  // Alice can query her families with array-contains
  const querySnap = await assertSucceeds(
    aliceDb.collection("families").where("memberUids", "array-contains", ALICE).get()
  );
  assert.equal(querySnap.size, 1);
});
