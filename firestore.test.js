const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "siddharth15raj@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

async function seedUser(uid, email, approvalStatus = "approved", role = "student") {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(uid).set({
      userId: uid,
      email,
      displayName: uid,
      role,
      approvalStatus,
      targetYear: 2027,
      dailyGoalMinutes: 360,
      createdAt: past,
      updatedAt: past,
    });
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("syllabusMeta").doc("version").get());
  await assertFails(unauthDb.collection("syllabusCatalog").doc("physics").get());
  await assertFails(unauthDb.collection("appConfig").doc("settings").get());
  await assertFails(unauthDb.collection("adminLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").doc("t1").set({
      title: "Read Electrostatics",
      subject: "Physics",
      dateKey: "2026-12-18",
      durationMinutes: 60,
      priority: "High",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Pending, rejected, and suspended students are blocked from protected data until approved", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 2000);

  // Valid student registration (pending)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Aspirant",
      role: "student",
      approvalStatus: "pending",
      targetYear: 2027,
      dailyGoalMinutes: 360,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Pending student cannot self-approve, read syllabus, or write subcollections
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      approvalStatus: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("syllabusMeta").doc("version").get());
  await assertFails(aliceDb.collection("appConfig").doc("settings").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").doc("t_pending").set({
      title: "Pending write",
      subject: "Biology",
      dateKey: "2026-12-18",
      durationMinutes: 30,
      priority: "Low",
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Suspended student is also blocked
  await seedUser(BOB_UID, "bob@example.com", "suspended");
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(bobDb.collection("syllabusMeta").doc("version").get());
  await assertFails(bobDb.collection("curatedTests").where("published", "==", true).get());
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("studyLogs").doc("2026-12-18").set({
      dateKey: "2026-12-18",
      minutesStudied: 30,
      physicsMinutes: 0,
      chemistryMinutes: 0,
      biologyMinutes: 30,
      topicsCompletedCount: 1,
      questionsSolvedCount: 5,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Single-admin enforcement: non-admin cannot claim admin role or write /admins, /appConfig, or /adminLogs", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      displayName: "Bob",
      role: "admin",
      approvalStatus: "approved",
      targetYear: 2027,
      dailyGoalMinutes: 300,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    bobDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      createdAt: past,
    })
  );
  await assertFails(
    bobDb.collection("appConfig").doc("settings").set({
      maxDailyAiDoubts: 99,
      maxDailyAiTests: 20,
      announcementBanner: "Hacked",
      maintenanceMode: false,
      updatedByUid: BOB_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    bobDb.collection("adminLogs").doc("log_1").set({
      action: "APPROVE",
      targetId: ALICE_UID,
      summary: "Fake log",
      actorUid: BOB_UID,
      createdAt: past,
    })
  );
});

test("Verified admin can approve/suspend, publish incremental syllabus, manage appConfig, and write immutable adminLogs", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    spoofDb.collection("syllabusMeta").doc("version").set({
      version: 1,
      syllabusNotes: "Spoofed",
      updatedByUid: "spoof_uid",
      createdAt: past,
      updatedAt: past,
    })
  );

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await seedUser(ALICE_UID, "alice@example.com", "pending");

  // Admin lists users, approves Alice, then suspends and re-approves Alice
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      approvalStatus: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      approvalStatus: "suspended",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      approvalStatus: "approved",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Admin publishes syllabus version with per-subject versions
  await assertSucceeds(
    adminDb.collection("syllabusMeta").doc("version").set({
      version: 2,
      physicsVersion: 2,
      chemistryVersion: 1,
      biologyVersion: 1,
      syllabusNotes: "NTA NEET UG 2026-27",
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("syllabusCatalog").doc("physics").set({
      subjectName: "Physics",
      version: 2,
      chapters: [
        {
          id: "phy_c1",
          name: "Units and Measurements",
          unit: "Mechanics",
          orderIndex: 1,
          topics: [{ id: "phy_t1", title: "Dimensional Analysis", weightage: "High" }],
        },
      ],
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin updates appConfig
  await assertSucceeds(
    adminDb.collection("appConfig").doc("settings").set({
      maxDailyAiDoubts: 30,
      maxDailyAiTests: 10,
      announcementBanner: "Mock Test 3 is live!",
      maintenanceMode: false,
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin creates immutable audit log; update and delete fail even for admin
  await assertSucceeds(
    adminDb.collection("adminLogs").doc("log_1").set({
      action: "USER_STATUS_APPROVED",
      targetId: ALICE_UID,
      summary: "Approved student alice_uid_1",
      actorUid: ADMIN_UID,
      createdAt: past,
    })
  );
  await assertSucceeds(adminDb.collection("adminLogs").get());
  await assertFails(
    adminDb.collection("adminLogs").doc("log_1").update({
      summary: "Tampered",
    })
  );
  await assertFails(adminDb.collection("adminLogs").doc("log_1").delete());

  // Approved student can read syllabus & appConfig, cannot overwrite them or read adminLogs
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("syllabusMeta").doc("version").get());
  await assertSucceeds(aliceDb.collection("syllabusCatalog").doc("physics").get());
  await assertSucceeds(aliceDb.collection("appConfig").doc("settings").get());
  await assertFails(aliceDb.collection("adminLogs").get());
  await assertFails(
    aliceDb.collection("syllabusCatalog").doc("physics").update({
      version: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Approved student subcollections enforce owner isolation, assignedByAdmin integrity, and immutable attempts", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "approved");
  await seedUser(BOB_UID, "bob@example.com", "approved");

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);

  // Approved student can update allowed profile preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 420,
      targetYear: 2028,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Subject progress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjectProgress").doc("biology").set({
      completedTopicIds: ["bio_t1", "bio_t2"],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Schedule task: student cannot spoof assignedByAdmin: true
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").doc("spoof_task").set({
      title: "Fake Admin Task",
      subject: "Biology",
      dateKey: "2026-12-18",
      durationMinutes: 60,
      priority: "High",
      completed: false,
      assignedByAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Normal student schedule task succeeds and partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").doc("task_1").set({
      title: "Revise Organic Mechanisms",
      subject: "Chemistry",
      chapterName: "Hydrocarbons",
      dateKey: "2026-12-18",
      timeSlot: "06:00 PM",
      durationMinutes: 60,
      priority: "High",
      completed: false,
      assignedByAdmin: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").doc("task_1").update({
      assignedByAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Daily study log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").doc("2026-12-18").set({
      dateKey: "2026-12-18",
      minutesStudied: 120,
      physicsMinutes: 45,
      chemistryMinutes: 30,
      biologyMinutes: 45,
      topicsCompletedCount: 2,
      questionsSolvedCount: 40,
      notes: "Good focus on NCERT diagrams",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Test attempt with source tagging (immutable once created)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testAttempts").doc("att_1").set({
      subject: "Biology",
      topicFocus: "Cell Cycle",
      difficulty: "Medium",
      totalQuestions: 5,
      correctCount: 4,
      wrongCount: 1,
      score: 15,
      maxScore: 20,
      weakTopics: ["Meiosis I Prophase"],
      durationSeconds: 210,
      source: "AI_GENERATED",
      createdAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("testAttempts").doc("att_1").update({
      score: 20,
    })
  );

  // Bob cannot read Alice's subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("studyLogs").doc("2026-12-18").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("subjectProgress").doc("biology").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("testAttempts").get());

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").doc("2026-12-19").set({
      dateKey: "2026-12-19",
      minutesStudied: 60,
      physicsMinutes: 60,
      chemistryMinutes: 0,
      biologyMinutes: 0,
      topicsCompletedCount: 1,
      questionsSolvedCount: 10,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Admin can assign student schedule tasks and publish/unpublish curatedTests", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "approved");
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("scheduleTasks").doc("assigned_1").set({
      title: "Admin Assigned: Human Physiology Mock",
      subject: "Biology",
      chapterName: "Human Physiology",
      dateKey: "2026-12-18",
      timeSlot: "05:00 PM",
      durationMinutes: 45,
      priority: "High",
      completed: false,
      assignedByAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    adminDb.collection("curatedTests").doc("curated_1").set({
      title: "NEET Biology Sprint 1",
      subject: "Biology",
      topicFocus: "Cell Cycle",
      difficulty: "Medium",
      published: true,
      questions: [
        {
          questionNumber: 1,
          questionText: "In which phase does crossing over occur?",
          options: ["Leptotene", "Zygotene", "Pachytene", "Diplotene"],
          correctOptionIndex: 2,
          explanation: "Crossing over occurs during pachytene of prophase I.",
          topicTag: "Meiosis I"
        }
      ],
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("curatedTests").doc("curated_draft").set({
      title: "Draft Test",
      subject: "Physics",
      topicFocus: "Optics",
      difficulty: "Easy",
      published: false,
      questions: [
        {
          questionNumber: 1,
          questionText: "Sample",
          options: ["A", "B", "C", "D"],
          correctOptionIndex: 0,
          explanation: "Exp",
          topicTag: "Optics"
        }
      ],
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("curatedTests").where("published", "==", true).get());
  await assertFails(aliceDb.collection("curatedTests").get());
  await assertFails(aliceDb.collection("curatedTests").doc("curated_draft").get());
  await assertFails(
    aliceDb.collection("curatedTests").doc("curated_1").update({
      title: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Pre-submission answer keys are locked until student submits testSubmissions, and TestAttempt invariants are enforced", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "approved");
  await seedUser(BOB_UID, "bob@example.com", "pending");

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Pending user may update only lastLoginAt + updatedAt (cannot alter role or approvalStatus)
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      lastLoginAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin writes curated test and isolated protected answer key
  await assertSucceeds(
    adminDb.collection("curatedTests").doc("curated_locked").set({
      title: "Protected Bio Sprint",
      subject: "Biology",
      topicFocus: "Genetics",
      difficulty: "Medium",
      published: true,
      answerKeyProtected: true,
      questions: [
        {
          questionNumber: 1,
          questionText: "Basic unit of heredity is?",
          options: ["Gene", "Ribosome", "Lipid", "Starch"],
          topicTag: "Genetics"
        }
      ],
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("curatedTests").doc("curated_locked").collection("meta").doc("answerKey").set({
      answers: [
        {
          questionNumber: 1,
          correctOptionIndex: 0,
          explanation: "A gene is the functional unit of heredity."
        }
      ],
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Before submission, Alice CANNOT read or list answerKey
  await assertFails(
    aliceDb.collection("curatedTests").doc("curated_locked").collection("meta").doc("answerKey").get()
  );
  await assertFails(
    aliceDb.collection("curatedTests").doc("curated_locked").collection("meta").get()
  );

  // Alice commits her locked answer sheet
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testSubmissions").doc("curated_locked").set({
      testId: "curated_locked",
      selectedAnswers: { "0": 0 },
      submittedAt: new Date(Date.now() - 400),
    })
  );

  // After submission, Alice CAN get the answerKey doc (still cannot list or write)
  await assertSucceeds(
    aliceDb.collection("curatedTests").doc("curated_locked").collection("meta").doc("answerKey").get()
  );
  await assertFails(
    aliceDb.collection("curatedTests").doc("curated_locked").collection("meta").doc("answerKey").update({
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Invalid TestAttempt arithmetic (correct + wrong > totalQuestions) is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("testAttempts").doc("att_bad").set({
      subject: "Biology",
      topicFocus: "Genetics",
      difficulty: "Medium",
      totalQuestions: 5,
      attemptedCount: 5,
      correctCount: 4,
      wrongCount: 3,
      unansweredCount: 0,
      score: 13,
      maxScore: 20,
      percentage: 80,
      weakTopics: [],
      durationSeconds: 120,
      source: "CURATED_OFFICIAL",
      createdAt: past,
    })
  );

  // Valid finalized TestAttempt with percentage and affectedRecordType audit log succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testAttempts").doc("att_good").set({
      subject: "Biology",
      topicFocus: "Genetics",
      difficulty: "Medium",
      totalQuestions: 1,
      attemptedCount: 1,
      correctCount: 1,
      wrongCount: 0,
      unansweredCount: 0,
      score: 4,
      maxScore: 4,
      percentage: 100,
      weakTopics: [],
      durationSeconds: 25,
      source: "CURATED_OFFICIAL",
      createdAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("adminLogs").doc("log_typed").set({
      action: "CURATED_TEST_PUBLISH",
      affectedRecordType: "curatedTests",
      targetId: "curated_locked",
      summary: "Published protected test",
      actorUid: ADMIN_UID,
      createdAt: past,
    })
  );
});

test("Registration rejects spoofed email and suspended/rejected accounts cannot update lastLoginAt", async () => {
  const past = new Date(Date.now() - 2000);
  const spooferDb = testEnv.authenticatedContext("spoofer_uid", {
    email: "real@example.com",
    email_verified: true,
  }).firestore();

  // Mismatched email on signup is rejected
  await assertFails(
    spooferDb.collection("users").doc("spoofer_uid").set({
      userId: "spoofer_uid",
      email: "victim@example.com",
      displayName: "Spoofer",
      role: "student",
      approvalStatus: "pending",
      targetYear: 2027,
      dailyGoalMinutes: 300,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Suspended and rejected users cannot even update lastLoginAt
  await seedUser(ALICE_UID, "alice@example.com", "suspended");
  await seedUser(BOB_UID, "bob@example.com", "rejected");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastLoginAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      lastLoginAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Notifications enforce admin-only writes, immutability, and target-scoped student reads", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "approved");
  await seedUser(BOB_UID, "bob@example.com", "approved");
  const pendingUid = "pending_uid_3";
  await seedUser(pendingUid, "pending@example.com", "pending");

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const pendingDb = testEnv.authenticatedContext(pendingUid).firestore();
  const past = new Date(Date.now() - 2000);

  // Admin creates broadcast and targeted notifications
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_all").set({
      title: "NEET Grand Mock Live",
      message: "Attempt the full syllabus mock test this Sunday.",
      category: "test",
      targetScope: "all",
      targetUids: [],
      dedupeKey: "mock_sunday_1",
      createdByUid: ADMIN_UID,
      createdAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_alice").set({
      title: "Account Approved",
      message: "Welcome to NeetPulse! Your access is now active.",
      category: "account",
      targetScope: "selected",
      targetUids: [ALICE_UID],
      dedupeKey: `status_${ALICE_UID}_approved`,
      createdByUid: ADMIN_UID,
      createdAt: past,
    })
  );

  // Notifications are immutable even for admin
  await assertFails(
    adminDb.collection("notifications").doc("notif_all").update({
      title: "Edited title",
    })
  );

  // Students cannot create or delete notifications
  await assertFails(
    aliceDb.collection("notifications").doc("notif_spoof").set({
      title: "Spoof",
      message: "Fake announcement",
      category: "announcement",
      targetScope: "all",
      targetUids: [],
      createdByUid: ALICE_UID,
      createdAt: past,
    })
  );
  await assertFails(aliceDb.collection("notifications").doc("notif_all").delete());

  // Approved student reads broadcast and own targeted notification
  await assertSucceeds(aliceDb.collection("notifications").doc("notif_all").get());
  await assertSucceeds(aliceDb.collection("notifications").doc("notif_alice").get());
  await assertSucceeds(aliceDb.collection("notifications").where("targetScope", "==", "all").get());
  await assertSucceeds(aliceDb.collection("notifications").where("targetUids", "array-contains", ALICE_UID).get());

  // Another student cannot read Alice's targeted notification
  await assertFails(bobDb.collection("notifications").doc("notif_alice").get());
  await assertFails(bobDb.collection("notifications").get());

  // Pending student cannot read broadcast or targeted notifications
  await assertFails(pendingDb.collection("notifications").doc("notif_all").get());
  await assertFails(pendingDb.collection("notifications").where("targetScope", "==", "all").get());

  // Admin can delete notification
  await assertSucceeds(adminDb.collection("notifications").doc("notif_alice").delete());
});

test("CuratedTests validate durationMinutes, negativeMarking, and assignedStudentUids", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 2000);
  const sampleQuestion = [
    {
      questionNumber: 1,
      questionText: "Unit of capacitance is?",
      options: ["Farad", "Henry", "Ohm", "Tesla"],
      correctOptionIndex: 0,
      explanation: "SI unit of capacitance is Farad.",
      topicTag: "Electrostatics",
    },
  ];

  // Valid extended curated test
  await assertSucceeds(
    adminDb.collection("curatedTests").doc("curated_ext_ok").set({
      title: "Physics Timed Drill",
      subject: "Physics",
      topicFocus: "Electrostatics",
      difficulty: "NEET Hard",
      published: true,
      durationMinutes: 45,
      negativeMarking: true,
      assignedStudentUids: [ALICE_UID, BOB_UID],
      questions: sampleQuestion,
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    adminDb.collection("curatedTests").doc("curated_ext_ok").update({
      durationMinutes: 60,
      negativeMarking: false,
      assignedStudentUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid durationMinutes (< 5) is rejected
  await assertFails(
    adminDb.collection("curatedTests").doc("curated_ext_bad").set({
      title: "Too Short Drill",
      subject: "Physics",
      topicFocus: "Electrostatics",
      difficulty: "Easy",
      published: false,
      durationMinutes: 2,
      negativeMarking: true,
      assignedStudentUids: [],
      questions: sampleQuestion,
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Forged /admins/{studentUid} doc or spoofed role never grants Admin access", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "approved", "admin");
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    // Even if a rogue doc were manually placed inside /admins/{studentUid}
    await ctx.firestore().collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      createdAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Every Admin operation MUST still fail
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("admins").get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("adminLogs").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("settings").set({
      maxDailyAiDoubts: 99,
      maxDailyAiTests: 50,
      maintenanceMode: false,
      updatedByUid: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      createdAt: past,
    })
  );

  // Real single admin with verified email cannot create a second admin UID either
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    adminDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      email: ADMIN_EMAIL,
      createdAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: ADMIN_EMAIL,
      createdAt: past,
    })
  );
});


