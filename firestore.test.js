const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_haytham";
const PM_UID = "pm_user";
const HR_UID = "hr_user";
const SUP1_UID = "sup_haytham_j";
const SUP2_UID = "sup_akram_g";
const PENDING_UID = "pending_new";
const SUSPENDED_UID = "suspended_user";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

async function seedUsersAndDepartments() {
  const ts = pastDate(20000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "haythamjiyash@gmail.com",
      displayName: "هيثم جياش",
      role: "admin",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(PM_UID).set({
      userId: PM_UID,
      email: "pm@mathaq.ye",
      displayName: "مدير الإنتاج",
      role: "production_manager",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(HR_UID).set({
      userId: HR_UID,
      email: "hr@mathaq.ye",
      displayName: "الموارد البشرية",
      role: "hr",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(SUP1_UID).set({
      userId: SUP1_UID,
      email: "sup1@mathaq.ye",
      displayName: "مشرف أول",
      role: "supervisor",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: ["dept_broasted"],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(SUP2_UID).set({
      userId: SUP2_UID,
      email: "sup2@mathaq.ye",
      displayName: "أكرم الجرادي",
      role: "supervisor",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: ["dept_takeaway"],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(SUSPENDED_UID).set({
      userId: SUSPENDED_UID,
      email: "suspended@mathaq.ye",
      displayName: "مشرف موقوف",
      role: "supervisor",
      accountStatus: "SUSPENDED",
      assignedDepartmentIds: ["dept_broasted"],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("departments").doc("dept_broasted").set({
      name: "البروستد والبيتزا",
      supervisorId: SUP1_UID,
      supervisorName: "مشرف أول",
      active: true,
      sortOrder: 1,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("departments").doc("dept_takeaway").set({
      name: "السفري",
      supervisorId: SUP2_UID,
      supervisorName: "أكرم الجرادي",
      active: true,
      sortOrder: 5,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("employees").doc("emp_101").set({
      employeeNumber: "101",
      name: "أحمد علي",
      departmentId: "dept_broasted",
      departmentName: "البروستد والبيتزا",
      supervisorId: SUP1_UID,
      supervisorName: "مشرف أول",
      active: true,
      hireDate: "2025-01-10",
      transferHistory: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("employees").doc("emp_102_inactive").set({
      employeeNumber: "102",
      name: "موظف موقوف",
      departmentId: "dept_broasted",
      departmentName: "البروستد والبيتزا",
      supervisorId: SUP1_UID,
      supervisorName: "مشرف أول",
      active: false,
      hireDate: "2025-01-15",
      transferHistory: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("employees").doc("emp_202").set({
      employeeNumber: "202",
      name: "سالم محمد",
      departmentId: "dept_takeaway",
      departmentName: "السفري",
      supervisorId: SUP2_UID,
      supervisorName: "أكرم الجرادي",
      active: true,
      hireDate: "2025-02-01",
      transferHistory: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("evaluationCriteria").doc("crit_01").set({
      orderIndex: 1,
      title: "الالتزام بالدوام والانضباط",
      description: "الحضور في الموعد المحدد",
      weightPoints: 10,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("settings").doc("app_policy").set({
      excellentMinPercent: 90,
      veryGoodMinPercent: 80,
      goodMinPercent: 70,
      needsImprovementBelow: 60,
      incentiveMinMonthlyAvg: 85,
      incentiveMinEvalDays: 20,
      defaultRewardAmount: 500,
      allowSupervisorSameDayEdit: true,
      updatedByUid: ADMIN_UID,
      updatedAt: ts,
    });
  });
}

function makeEvalPayload(overrides = {}) {
  const ts = pastDate(10000);
  return {
    employeeId: "emp_101",
    employeeNumber: "101",
    employeeName: "أحمد علي",
    departmentId: "dept_broasted",
    departmentName: "البروستد والبيتزا",
    supervisorId: SUP1_UID,
    supervisorName: "مشرف أول",
    evaluationDate: "2026-12-24",
    monthKey: "2026-12",
    weekKey: "2026-W52",
    criterionResults: [
      { criterionId: "crit_01", criterionTitle: "الالتزام بالدوام", status: "PASS", pointsEarned: 10, reason: "" },
    ],
    totalPossiblePoints: 10,
    totalEarnedPoints: 10,
    percentageScore: 100,
    scoreOutOfTen: 10,
    generalNotes: "أداء ممتاز",
    revisionCount: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeIncentivePayload(overrides = {}) {
  const ts = pastDate(10000);
  return {
    employeeId: "emp_101",
    employeeNumber: "101",
    employeeName: "أحمد علي",
    departmentId: "dept_broasted",
    departmentName: "البروستد والبيتزا",
    supervisorId: SUP1_UID,
    monthKey: "2026-12",
    averagePercentage: 92,
    averageOutOfTen: 9.2,
    evaluatedDaysCount: 22,
    status: "NOMINATED",
    hrRecommendation: "أداء متميز طوال الشهر",
    managerNote: "",
    supervisorNote: "",
    decisionReason: "",
    nominatedByUid: HR_UID,
    nominatedByName: "الموارد البشرية",
    decidedByUid: "",
    decidedByName: "",
    proposedRewardAmount: 500,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write any collection", async () => {
  await seedUsersAndDepartments();
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").get());
  await assertFails(db.collection("departments").get());
  await assertFails(db.collection("employees").get());
  await assertFails(db.collection("evaluationCriteria").get());
  await assertFails(db.collection("dailyEvaluations").get());
  await assertFails(db.collection("incentives").get());
  await assertFails(db.collection("auditLogs").get());
  await assertFails(db.collection("settings").get());
});

test("Bootstrapped admin self-creation requires verified email; spoofed unverified email rejected", async () => {
  const ts = pastDate();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "haythamjiyash@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      email: "haythamjiyash@gmail.com",
      displayName: "Spoof",
      role: "admin",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "haythamjiyash@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    realAdminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "haythamjiyash@gmail.com",
      displayName: "هيثم جياش",
      role: "admin",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Self-registered user requires verified email, starts PENDING with zero access, and cannot self-escalate", async () => {
  await seedUsersAndDepartments();
  const ts = pastDate();

  // Unverified email rejected even for PENDING request
  const unverifiedDb = testEnv.authenticatedContext(PENDING_UID, {
    email: "newuser@mathaq.ye",
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedDb.collection("users").doc(PENDING_UID).set({
      userId: PENDING_UID,
      email: "newuser@mathaq.ye",
      displayName: "غير موثّق",
      role: "supervisor",
      accountStatus: "PENDING",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const newDb = testEnv.authenticatedContext(PENDING_UID, {
    email: "newuser@mathaq.ye",
    email_verified: true,
  }).firestore();

  // Cannot self-assign ACTIVE, admin, hr, or departments
  await assertFails(
    newDb.collection("users").doc(PENDING_UID).set({
      userId: PENDING_UID,
      email: "newuser@mathaq.ye",
      displayName: "مستخدم جديد",
      role: "admin",
      accountStatus: "ACTIVE",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    newDb.collection("users").doc(PENDING_UID).set({
      userId: PENDING_UID,
      email: "newuser@mathaq.ye",
      displayName: "مستخدم جديد",
      role: "supervisor",
      accountStatus: "PENDING",
      assignedDepartmentIds: ["dept_broasted"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid PENDING request succeeds
  await assertSucceeds(
    newDb.collection("users").doc(PENDING_UID).set({
      userId: PENDING_UID,
      email: "newuser@mathaq.ye",
      displayName: "مستخدم جديد",
      role: "supervisor",
      accountStatus: "PENDING",
      assignedDepartmentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Zero access to operational data & policies & criteria
  await assertFails(newDb.collection("departments").where("supervisorId", "==", PENDING_UID).get());
  await assertFails(newDb.collection("employees").where("supervisorId", "==", PENDING_UID).get());
  await assertFails(newDb.collection("evaluationCriteria").get());
  await assertFails(newDb.collection("settings").get());
  await assertFails(newDb.collection("auditLogs").get());

  // Cannot self-activate or change role or assignedDepartmentIds
  await assertFails(newDb.collection("users").doc(PENDING_UID).update({ accountStatus: "ACTIVE", updatedAt: pastDate(500) }));
  await assertFails(newDb.collection("users").doc(PENDING_UID).update({ role: "admin", updatedAt: pastDate(500) }));
  await assertFails(newDb.collection("users").doc(PENDING_UID).update({ assignedDepartmentIds: ["dept_broasted"], updatedAt: pastDate(500) }));
});

test("SUSPENDED user is completely locked out from all reads and writes including own displayName", async () => {
  await seedUsersAndDepartments();
  const suspendedDb = testEnv.authenticatedContext(SUSPENDED_UID).firestore();

  // Can read own profile doc (so UI shows Suspended notice), cannot list users
  await assertSucceeds(suspendedDb.collection("users").doc(SUSPENDED_UID).get());
  await assertFails(suspendedDb.collection("users").get());

  // Cannot update even own displayName
  await assertFails(
    suspendedDb.collection("users").doc(SUSPENDED_UID).update({
      displayName: "محاولة تعديل",
      updatedAt: pastDate(500),
    })
  );

  // Zero operational reads or audit creation
  await assertFails(suspendedDb.collection("departments").where("supervisorId", "==", SUP1_UID).get());
  await assertFails(suspendedDb.collection("employees").where("supervisorId", "==", SUP1_UID).get());
  await assertFails(suspendedDb.collection("evaluationCriteria").get());
  await assertFails(suspendedDb.collection("settings").get());
  await assertFails(
    suspendedDb.collection("auditLogs").doc("log_sus").set({
      actorUid: SUSPENDED_UID,
      actorName: "موقوف",
      actorRole: "مشرف القسم",
      actionType: "FAKE",
      targetCollection: "users",
      targetId: SUSPENDED_UID,
      summary: "محاولة",
      reason: "",
      createdAt: pastDate(500),
    })
  );
});

test("Supervisor cannot escalate own permissions, read other users/depts/logs, or manage staff/settings", async () => {
  await seedUsersAndDepartments();
  const sup1Db = testEnv.authenticatedContext(SUP1_UID).firestore();

  // Scoped reads succeed
  await assertSucceeds(sup1Db.collection("departments").where("supervisorId", "==", SUP1_UID).get());
  await assertSucceeds(sup1Db.collection("employees").where("supervisorId", "==", SUP1_UID).get());
  await assertSucceeds(sup1Db.collection("evaluationCriteria").get());
  await assertSucceeds(sup1Db.collection("settings").doc("app_policy").get());

  // Own displayName update allowed; role/status/departments strictly forbidden
  await assertSucceeds(sup1Db.collection("users").doc(SUP1_UID).update({ displayName: "مشرف أول محدث", updatedAt: pastDate(500) }));
  await assertFails(sup1Db.collection("users").doc(SUP1_UID).update({ role: "admin", updatedAt: pastDate(400) }));
  await assertFails(sup1Db.collection("users").doc(SUP1_UID).update({ role: "production_manager", updatedAt: pastDate(400) }));
  await assertFails(sup1Db.collection("users").doc(SUP1_UID).update({ accountStatus: "SUSPENDED", updatedAt: pastDate(400) }));
  await assertFails(sup1Db.collection("users").doc(SUP1_UID).update({ assignedDepartmentIds: ["dept_broasted", "dept_takeaway"], updatedAt: pastDate(400) }));

  // Cross-user / unfiltered / audit / admin mutations all denied
  await assertFails(sup1Db.collection("users").get());
  await assertFails(sup1Db.collection("users").doc(ADMIN_UID).get());
  await assertFails(sup1Db.collection("employees").get());
  await assertFails(sup1Db.collection("employees").doc("emp_202").get());
  await assertFails(sup1Db.collection("departments").doc("dept_takeaway").get());
  await assertFails(sup1Db.collection("auditLogs").get());
  await assertFails(sup1Db.collection("employees").doc("emp_101").update({ name: "تغيير", updatedAt: pastDate(400) }));
  await assertFails(sup1Db.collection("departments").doc("dept_broasted").update({ name: "تغيير", updatedAt: pastDate(400) }));
  await assertFails(sup1Db.collection("evaluationCriteria").doc("crit_01").update({ active: false, updatedAt: pastDate(400) }));
  await assertFails(sup1Db.collection("settings").doc("app_policy").update({ defaultRewardAmount: 99999, updatedByUid: SUP1_UID, updatedAt: pastDate(400) }));
});

test("Daily evaluations block cross-dept spoofing, inactive staff, HR edits, reassigned supervisor, policy lock, and deletes", async () => {
  await seedUsersAndDepartments();
  const sup1Db = testEnv.authenticatedContext(SUP1_UID).firestore();
  const sup2Db = testEnv.authenticatedContext(SUP2_UID).firestore();
  const pmDb = testEnv.authenticatedContext(PM_UID).firestore();
  const hrDb = testEnv.authenticatedContext(HR_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // Wrong composite ID or mismatched monthKey rejected
  await assertFails(sup1Db.collection("dailyEvaluations").doc("random_id").set(makeEvalPayload()));
  await assertFails(sup1Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").set(makeEvalPayload({ monthKey: "2026-11" })));

  // Cross-supervisor forgery (passing own departmentId for another supervisor's employee) rejected!
  await assertFails(
    sup1Db.collection("dailyEvaluations").doc("emp_202_2026-12-24").set(
      makeEvalPayload({
        employeeId: "emp_202",
        employeeNumber: "202",
        employeeName: "سالم محمد",
        departmentId: "dept_broasted",
        supervisorId: SUP1_UID,
      })
    )
  );

  // Supervisor cannot evaluate inactive employee
  await assertFails(
    sup1Db.collection("dailyEvaluations").doc("emp_102_inactive_2026-12-24").set(
      makeEvalPayload({ employeeId: "emp_102_inactive", employeeNumber: "102", employeeName: "موظف موقوف" })
    )
  );

  // HR & PM cannot create daily evaluations
  await assertFails(hrDb.collection("dailyEvaluations").doc("emp_101_2026-12-24").set(makeEvalPayload()));
  await assertFails(pmDb.collection("dailyEvaluations").doc("emp_101_2026-12-24").set(makeEvalPayload()));

  // Valid supervisor create succeeds; duplicate fails
  await assertSucceeds(sup1Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").set(makeEvalPayload()));
  await assertFails(sup1Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").set(makeEvalPayload()));

  // HR and other supervisor cannot edit
  await assertFails(hrDb.collection("dailyEvaluations").doc("emp_101_2026-12-24").update({ generalNotes: "مرفوض", revisionCount: 1, lastEditReason: "اختبار", updatedAt: pastDate(1000) }));
  await assertFails(sup2Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").update({ generalNotes: "مرفوض", revisionCount: 1, lastEditReason: "اختبار", updatedAt: pastDate(1000) }));

  // Edit without reason rejected
  await assertFails(sup1Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").update({ generalNotes: "تحديث", revisionCount: 1, updatedAt: pastDate(1000) }));

  // Valid same-day supervisor edit succeeds
  await assertSucceeds(
    sup1Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").update({
      generalNotes: "تحديث موثق",
      revisionCount: 1,
      lastEditReason: "تصحيح ملاحظة بعد المراجعة",
      updatedAt: pastDate(1000),
    })
  );

  // Admin disables allowSupervisorSameDayEdit -> supervisor immediately blocked, PM still allowed with reason
  await assertSucceeds(
    adminDb.collection("settings").doc("app_policy").update({
      allowSupervisorSameDayEdit: false,
      updatedByUid: ADMIN_UID,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    sup1Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").update({
      generalNotes: "تعديل بعد الإغلاق",
      revisionCount: 2,
      lastEditReason: "اختبار السياسة",
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    pmDb.collection("dailyEvaluations").doc("emp_101_2026-12-24").update({
      generalNotes: "مراجعة مدير الإنتاج",
      revisionCount: 2,
      lastEditReason: "تعديل معتمد من مدير الإنتاج",
      updatedAt: pastDate(800),
    })
  );

  // Re-enable policy, then reassign department -> former supervisor immediately loses edit access!
  await assertSucceeds(adminDb.collection("settings").doc("app_policy").update({ allowSupervisorSameDayEdit: true, updatedByUid: ADMIN_UID, updatedAt: pastDate(700) }));
  await assertSucceeds(adminDb.collection("departments").doc("dept_broasted").update({ supervisorId: SUP2_UID, supervisorName: "أكرم الجرادي", updatedAt: pastDate(600) }));
  await assertFails(
    sup1Db.collection("dailyEvaluations").doc("emp_101_2026-12-24").update({
      generalNotes: "مشرف سابق",
      revisionCount: 3,
      lastEditReason: "محاولة بعد النقل",
      updatedAt: pastDate(500),
    })
  );

  // Delete strictly forbidden even for admin
  await assertFails(adminDb.collection("dailyEvaluations").doc("emp_101_2026-12-24").delete());
});

test("Incentive workflow enforces nomination purity, strict role transitions, PM attribution, and terminal lock", async () => {
  await seedUsersAndDepartments();
  const hrDb = testEnv.authenticatedContext(HR_UID).firestore();
  const pmDb = testEnv.authenticatedContext(PM_UID).firestore();
  const sup1Db = testEnv.authenticatedContext(SUP1_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // Supervisor & PM cannot nominate
  await assertFails(sup1Db.collection("incentives").doc("emp_101_2026-12").set(makeIncentivePayload({ nominatedByUid: SUP1_UID })));
  await assertFails(pmDb.collection("incentives").doc("emp_101_2026-12").set(makeIncentivePayload({ nominatedByUid: PM_UID })));

  // HR cannot pre-fill decision fields or mismatch dept/supervisor at creation
  await assertFails(hrDb.collection("incentives").doc("emp_101_2026-12").set(makeIncentivePayload({ decidedByUid: HR_UID, decisionReason: "تزوير" })));
  await assertFails(hrDb.collection("incentives").doc("emp_101_2026-12").set(makeIncentivePayload({ departmentId: "dept_takeaway" })));

  // Valid HR nomination succeeds
  await assertSucceeds(hrDb.collection("incentives").doc("emp_101_2026-12").set(makeIncentivePayload()));

  // Supervisor can add note only
  await assertSucceeds(sup1Db.collection("incentives").doc("emp_101_2026-12").update({ supervisorNote: "ملتزم جداً", updatedAt: pastDate(1000) }));
  await assertFails(sup1Db.collection("incentives").doc("emp_101_2026-12").update({ proposedRewardAmount: 5000, updatedAt: pastDate(1000) }));

  // HR cannot approve/reject or edit decision fields
  await assertFails(hrDb.collection("incentives").doc("emp_101_2026-12").update({ status: "APPROVED", decisionReason: "غير مصرح", updatedAt: pastDate(1000) }));
  await assertSucceeds(hrDb.collection("incentives").doc("emp_101_2026-12").update({ status: "UNDER_REVIEW", hrRecommendation: "مراجعة نهائية", updatedAt: pastDate(900) }));

  // PM cannot approve with forged decidedByUid or empty decisionReason
  await assertFails(pmDb.collection("incentives").doc("emp_101_2026-12").update({ status: "APPROVED", decidedByUid: ADMIN_UID, decidedByName: "مزور", decisionReason: "معتمد", updatedAt: pastDate(800) }));
  await assertFails(pmDb.collection("incentives").doc("emp_101_2026-12").update({ status: "APPROVED", decidedByUid: PM_UID, decidedByName: "مدير الإنتاج", decisionReason: "", updatedAt: pastDate(800) }));

  // PM cannot alter decisionReason without deciding
  await assertFails(pmDb.collection("incentives").doc("emp_101_2026-12").update({ status: "UNDER_REVIEW", decisionReason: "تغيير مبكر", updatedAt: pastDate(800) }));

  // PM approves validly
  await assertSucceeds(
    pmDb.collection("incentives").doc("emp_101_2026-12").update({
      status: "APPROVED",
      decisionReason: "معتمد بناءً على التقييم الشهري",
      decidedByUid: PM_UID,
      decidedByName: "مدير الإنتاج",
      updatedAt: pastDate(700),
    })
  );

  // Terminal state locked for PM, HR, and Supervisor; delete forbidden even for Admin
  await assertFails(pmDb.collection("incentives").doc("emp_101_2026-12").update({ status: "REJECTED", updatedAt: pastDate(500) }));
  await assertFails(hrDb.collection("incentives").doc("emp_101_2026-12").update({ hrRecommendation: "تعديل بعد الاعتماد", updatedAt: pastDate(500) }));
  await assertFails(sup1Db.collection("incentives").doc("emp_101_2026-12").update({ supervisorNote: "ملاحظة بعد الاعتماد", updatedAt: pastDate(500) }));
  await assertFails(adminDb.collection("incentives").doc("emp_101_2026-12").delete());
});

test("Admin cannot modify own role/status, spoof settings updatedByUid, or delete historical records", async () => {
  await seedUsersAndDepartments();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const pmDb = testEnv.authenticatedContext(PM_UID).firestore();
  const hrDb = testEnv.authenticatedContext(HR_UID).firestore();

  // Admin cannot demote or suspend self
  await assertFails(adminDb.collection("users").doc(ADMIN_UID).update({ role: "supervisor", updatedAt: pastDate(500) }));
  await assertFails(adminDb.collection("users").doc(ADMIN_UID).update({ accountStatus: "SUSPENDED", updatedAt: pastDate(500) }));

  // Admin CAN update another user's role/status/departments
  await assertSucceeds(
    adminDb.collection("users").doc(SUP2_UID).update({
      role: "supervisor",
      accountStatus: "SUSPENDED",
      updatedAt: pastDate(500),
    })
  );

  // Admin cannot spoof updatedByUid on settings
  await assertFails(
    adminDb.collection("settings").doc("app_policy").update({
      defaultRewardAmount: 750,
      updatedByUid: PM_UID,
      updatedAt: pastDate(500),
    })
  );

  // PM and HR cannot manage users, departments, employees, criteria, or settings
  await assertFails(pmDb.collection("users").doc(SUP1_UID).update({ role: "admin", updatedAt: pastDate(500) }));
  await assertFails(hrDb.collection("users").doc(SUP1_UID).update({ accountStatus: "SUSPENDED", updatedAt: pastDate(500) }));
  await assertFails(pmDb.collection("departments").doc("dept_broasted").update({ active: false, updatedAt: pastDate(500) }));
  await assertFails(hrDb.collection("employees").doc("emp_101").update({ active: false, updatedAt: pastDate(500) }));
  await assertFails(pmDb.collection("evaluationCriteria").doc("crit_01").update({ active: false, updatedAt: pastDate(500) }));
  await assertFails(hrDb.collection("settings").doc("app_policy").update({ defaultRewardAmount: 1000, updatedByUid: HR_UID, updatedAt: pastDate(500) }));

  // No deletes anywhere even for admin
  await assertFails(adminDb.collection("users").doc(SUP2_UID).delete());
  await assertFails(adminDb.collection("departments").doc("dept_broasted").delete());
  await assertFails(adminDb.collection("employees").doc("emp_101").delete());
  await assertFails(adminDb.collection("evaluationCriteria").doc("crit_01").delete());
  await assertFails(adminDb.collection("settings").doc("app_policy").delete());
});

test("Audit logs enforce matching actorUid & actorRole and stay append-only and immutable", async () => {
  await seedUsersAndDepartments();
  const sup1Db = testEnv.authenticatedContext(SUP1_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const pmDb = testEnv.authenticatedContext(PM_UID).firestore();
  const hrDb = testEnv.authenticatedContext(HR_UID).firestore();

  // Supervisor cannot spoof actorRole or actorUid
  await assertFails(
    sup1Db.collection("auditLogs").doc("log_spoof_role").set({
      actorUid: SUP1_UID,
      actorName: "مشرف أول",
      actorRole: "مدير النظام",
      actionType: "FAKE",
      targetCollection: "users",
      targetId: SUP1_UID,
      summary: "تزوير الدور",
      reason: "",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(
    sup1Db.collection("auditLogs").doc("log_spoof_uid").set({
      actorUid: ADMIN_UID,
      actorName: "هيثم جياش",
      actorRole: "مدير النظام",
      actionType: "FAKE",
      targetCollection: "users",
      targetId: SUP1_UID,
      summary: "تزوير المعرّف",
      reason: "",
      createdAt: pastDate(1000),
    })
  );

  // Valid log creation succeeds
  await assertSucceeds(
    sup1Db.collection("auditLogs").doc("log_1").set({
      actorUid: SUP1_UID,
      actorName: "مشرف أول",
      actorRole: "مشرف القسم",
      actionType: "EVALUATION_CREATE",
      targetCollection: "dailyEvaluations",
      targetId: "emp_101_2026-12-24",
      summary: "تسجيل تقييم يومي",
      reason: "",
      createdAt: pastDate(1000),
    })
  );

  // Admin, PM, HR can read auditLogs; Supervisor cannot
  await assertSucceeds(adminDb.collection("auditLogs").get());
  await assertSucceeds(pmDb.collection("auditLogs").get());
  await assertSucceeds(hrDb.collection("auditLogs").get());
  await assertFails(sup1Db.collection("auditLogs").get());

  // Strictly immutable even for admin
  await assertFails(adminDb.collection("auditLogs").doc("log_1").update({ summary: "تزوير" }));
  await assertFails(adminDb.collection("auditLogs").doc("log_1").delete());
});

test("Saved monthly reports enforce RBAC, creator attribution, and immutability", async () => {
  await seedUsersAndDepartments();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const pmDb = testEnv.authenticatedContext(PM_UID).firestore();
  const hrDb = testEnv.authenticatedContext(HR_UID).firestore();
  const sup1Db = testEnv.authenticatedContext(SUP1_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const reportPayload = {
    monthKey: "2026-12",
    title: "تقرير أداء فريق الإنتاج - 2026-12",
    scopeLabel: "كل الأقسام",
    totalEmployees: 12,
    totalEvaluations: 120,
    averagePercent: 89.5,
    topDepartmentName: "البروستد والبيتزا",
    topEmployeeName: "أحمد علي",
    summaryText: "تقرير رسمي مؤرشف سحابياً",
    createdByUid: HR_UID,
    createdByName: "الموارد البشرية",
    createdByRole: "الموارد البشرية",
    createdAt: pastDate(1000),
  };

  // Unauthenticated and supervisor strictly denied
  await assertFails(unauthDb.collection("savedReports").get());
  await assertFails(sup1Db.collection("savedReports").get());
  await assertFails(
    sup1Db.collection("savedReports").doc("rep_sup").set({
      ...reportPayload,
      createdByUid: SUP1_UID,
      createdByRole: "مشرف القسم",
    })
  );

  // Role spoofing denied even for HR
  await assertFails(
    hrDb.collection("savedReports").doc("rep_spoof").set({
      ...reportPayload,
      createdByRole: "مدير النظام",
    })
  );

  // HR creates valid immutable snapshot; Admin/PM/HR can read
  await assertSucceeds(hrDb.collection("savedReports").doc("rep_202612").set(reportPayload));
  await assertSucceeds(adminDb.collection("savedReports").get());
  await assertSucceeds(pmDb.collection("savedReports").get());
  await assertSucceeds(hrDb.collection("savedReports").get());

  // Update and delete strictly forbidden even for Admin
  await assertFails(adminDb.collection("savedReports").doc("rep_202612").update({ title: "تعديل مرفوض" }));
  await assertFails(adminDb.collection("savedReports").doc("rep_202612").delete());
});

test("Multi-account end-to-end persistence and activity log visibility across Admin, HR, PM, and Supervisors", async () => {
  await seedUsersAndDepartments();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "haythamjiyash@gmail.com",
    email_verified: true,
  }).firestore();
  const hrDb = testEnv.authenticatedContext(HR_UID).firestore();
  const pmDb = testEnv.authenticatedContext(PM_UID).firestore();
  const sup1Db = testEnv.authenticatedContext(SUP1_UID).firestore();
  const sup2Db = testEnv.authenticatedContext(SUP2_UID).firestore();
  const ts = pastDate(1000);

  // Account 1 (Admin) creates a new employee and records EMPLOYEE_CREATE in auditLogs
  await assertSucceeds(
    adminDb.collection("employees").doc("emp_303").set({
      employeeNumber: "303",
      name: "خالد حسن",
      departmentId: "dept_broasted",
      departmentName: "البروستد والبيتزا",
      supervisorId: SUP1_UID,
      supervisorName: "مشرف أول",
      active: true,
      hireDate: "2026-12-25",
      transferHistory: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("auditLogs").doc("log_emp_303_create").set({
      actorUid: ADMIN_UID,
      actorName: "هيثم جياش",
      actorRole: "مدير النظام",
      actionType: "EMPLOYEE_CREATE",
      targetCollection: "employees",
      targetId: "emp_303",
      summary: "إضافة موظف: خالد حسن (#303)",
      reason: "",
      createdAt: ts,
    })
  );

  // Account 2 (HR) & Account 3 (PM) immediately see persisted employee and activity log
  const hrEmpSnap = await assertSucceeds(hrDb.collection("employees").doc("emp_303").get());
  const pmLogSnap = await assertSucceeds(pmDb.collection("auditLogs").doc("log_emp_303_create").get());
  if (!hrEmpSnap.exists || hrEmpSnap.data().name !== "خالد حسن") {
    throw new Error("HR could not read Admin-created employee");
  }
  if (!pmLogSnap.exists || pmLogSnap.data().actionType !== "EMPLOYEE_CREATE") {
    throw new Error("PM could not read Admin-created activity log");
  }

  // Account 4 (Sup1) sees own-dept employee; Account 5 (Sup2) is strictly denied
  await assertSucceeds(sup1Db.collection("employees").doc("emp_303").get());
  await assertFails(sup2Db.collection("employees").doc("emp_303").get());

  // Account 1 (Admin) archives employee (safe soft-delete) and records EMPLOYEE_SUSPEND
  await assertSucceeds(
    adminDb.collection("employees").doc("emp_303").update({
      active: false,
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    adminDb.collection("auditLogs").doc("log_emp_303_archive").set({
      actorUid: ADMIN_UID,
      actorName: "هيثم جياش",
      actorRole: "مدير النظام",
      actionType: "EMPLOYEE_SUSPEND",
      targetCollection: "employees",
      targetId: "emp_303",
      summary: "إيقاف الموظف: خالد حسن (#303)",
      reason: "أرشفة تجريبية",
      createdAt: pastDate(200),
    })
  );

  // Account 2 (HR) reads archived status & suspend log; nobody can hard-delete or alter logs
  const hrEmpAfter = await assertSucceeds(hrDb.collection("employees").doc("emp_303").get());
  if (hrEmpAfter.data().active !== false) {
    throw new Error("HR did not see archived active=false state");
  }
  await assertFails(adminDb.collection("employees").doc("emp_303").delete());
  await assertFails(adminDb.collection("auditLogs").doc("log_emp_303_archive").delete());
  await assertFails(adminDb.collection("auditLogs").doc("log_emp_303_archive").update({ reason: "تلاعب" }));
});

