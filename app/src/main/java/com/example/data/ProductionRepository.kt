package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class ProductionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val _syncState = MutableStateFlow(SyncState.SYNCING)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val streamSyncStates = ConcurrentHashMap<String, SyncState>()

    private fun updateSyncFromSnapshot(streamKey: String, snap: QuerySnapshot) {
        val state = when {
            snap.metadata.hasPendingWrites() -> SyncState.SYNCING
            snap.metadata.isFromCache -> SyncState.OFFLINE_CACHE
            else -> SyncState.SYNCED
        }
        streamSyncStates[streamKey] = state
        recomputeSyncState()
    }

    private fun recomputeSyncState() {
        val values = streamSyncStates.values
        _syncState.value = when {
            values.any { it == SyncState.ERROR } -> SyncState.ERROR
            values.any { it == SyncState.SYNCING } -> SyncState.SYNCING
            values.any { it == SyncState.OFFLINE_CACHE } -> SyncState.OFFLINE_CACHE
            else -> SyncState.SYNCED
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول أولاً باستخدام حساب Google.")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        opType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            streamSyncStates[path] = SyncState.ERROR
            recomputeSyncState()
            handleFirestoreError(ex, opType, path)
        }
        throw error
    }

    // ---- USER PROFILE & BOOTSTRAP ----

    fun observeMyAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(
        uid: String,
        email: String,
        displayName: String,
        emailVerified: Boolean,
    ): Result<UserAccount> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (snap.exists()) {
            val existing = snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: error("تعذر قراءة بيانات الحساب.")
            Result.success(existing)
        } else {
            val isBootstrapAdmin = email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && emailVerified
            val cleanName = displayName.trim().ifBlank { email.substringBefore("@") }.take(120)
            val role = if (isBootstrapAdmin) UserRole.ADMIN.key else UserRole.SUPERVISOR.key
            val status = if (isBootstrapAdmin) AccountStatus.ACTIVE.key else AccountStatus.PENDING.key
            val payload = mapOf(
                "userId" to uid,
                "email" to email.trim().take(200),
                "displayName" to cleanName,
                "role" to role,
                "accountStatus" to status,
                "assignedDepartmentIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val created = UserAccount(
                id = uid,
                userId = uid,
                email = email,
                displayName = cleanName,
                role = role,
                accountStatus = status,
                assignedDepartmentIds = emptyList(),
            )
            val batch = db.batch()
            batch.set(docRef, payload)
            if (isBootstrapAdmin) {
                batch.addAuditLog(
                    actor = created,
                    actionType = "ADMIN_BOOTSTRAP",
                    targetCollection = "users",
                    targetId = uid,
                    summary = "تهيئة حساب مدير النظام الرئيسي: $cleanName",
                    reason = "تسجيل دخول موثّق بالبريد الإداري الرئيسي",
                )
            }
            batch.commit().await()
            Result.success(created)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$uid")
        Result.failure(e)
    }

    // ---- REAL-TIME SCOPED STREAMS ----

    fun observeUsers(uid: String): Flow<List<UserAccount>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { it.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeDepartments(uid: String, role: UserRole): Flow<List<Department>> = flow {
        val path = "departments"
        val query: Query = if (role == UserRole.SUPERVISOR) {
            db.collection(path).whereEqualTo("supervisorId", uid)
        } else {
            db.collection(path)
        }
        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updateSyncFromSnapshot(path, snap)
                    snap.toObjects(Department::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeEmployees(uid: String, role: UserRole): Flow<List<Employee>> = flow {
        val path = "employees"
        val query: Query = if (role == UserRole.SUPERVISOR) {
            db.collection(path).whereEqualTo("supervisorId", uid)
        } else {
            db.collection(path)
        }
        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updateSyncFromSnapshot(path, snap)
                    snap.toObjects(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ !it.active }, { it.employeeNumber }))
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCriteria(uid: String): Flow<List<EvaluationCriterion>> = flow {
        val path = "evaluationCriteria"
        emitAll(
            db.collection(path)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updateSyncFromSnapshot(path, snap)
                    snap.toObjects(EvaluationCriterion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeEvaluations(uid: String, role: UserRole): Flow<List<DailyEvaluation>> = flow {
        val path = "dailyEvaluations"
        val query: Query = if (role == UserRole.SUPERVISOR) {
            db.collection(path).whereEqualTo("supervisorId", uid)
        } else {
            db.collection(path)
        }
        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updateSyncFromSnapshot(path, snap)
                    snap.toObjects(DailyEvaluation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.evaluationDate }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeIncentives(uid: String, role: UserRole): Flow<List<IncentiveRecord>> = flow {
        val path = "incentives"
        val query: Query = if (role == UserRole.SUPERVISOR) {
            db.collection(path).whereEqualTo("supervisorId", uid)
        } else {
            db.collection(path)
        }
        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updateSyncFromSnapshot(path, snap)
                    snap.toObjects(IncentiveRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.monthKey }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSavedReports(uid: String): Flow<List<SavedReport>> = flow {
        val path = "savedReports"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updateSyncFromSnapshot(path, snap)
                    snap.toObjects(SavedReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> = flow {
        val path = "auditLogs"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(300)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updateSyncFromSnapshot(path, snap)
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePolicy(uid: String): Flow<AppPolicy> = flow {
        val path = "settings/$POLICY_DOC_ID"
        emitAll(
            db.collection("settings").document(POLICY_DOC_ID)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppPolicy::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppPolicy()
                    } else AppPolicy()
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    // ---- INITIALIZATION SEEDING (ADMIN ONLY: 16 REAL DEPARTMENTS + 10 CRITERIA + POLICY) ----

    suspend fun seedInitialStructure(actor: UserAccount): Result<Unit> = try {
        val uid = requireUserId()
        val batch = db.batch()

        INITIAL_DEPARTMENTS.forEach { d ->
            val ref = db.collection("departments").document(d.docId)
            batch.set(
                ref,
                mapOf(
                    "name" to d.name,
                    "supervisorId" to d.supervisorKey,
                    "supervisorName" to d.supervisorName,
                    "active" to true,
                    "sortOrder" to d.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }

        INITIAL_CRITERIA.forEach { c ->
            val ref = db.collection("evaluationCriteria").document(c.docId)
            batch.set(
                ref,
                mapOf(
                    "orderIndex" to c.orderIndex,
                    "title" to c.title,
                    "description" to c.description,
                    "weightPoints" to 10L,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }

        val policyRef = db.collection("settings").document(POLICY_DOC_ID)
        batch.set(
            policyRef,
            mapOf(
                "excellentMinPercent" to 90.0,
                "veryGoodMinPercent" to 80.0,
                "goodMinPercent" to 70.0,
                "needsImprovementBelow" to 60.0,
                "incentiveMinMonthlyAvg" to 85.0,
                "incentiveMinEvalDays" to 20L,
                "defaultRewardAmount" to 500.0,
                "allowSupervisorSameDayEdit" to true,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )

        batch.addAuditLog(
            actor = actor,
            actionType = "INITIAL_SEED",
            targetCollection = "settings",
            targetId = POLICY_DOC_ID,
            summary = "تهيئة 16 قسماً و10 معايير تقييم وسياسة الحوافز لمطاعم المذاق اليمني",
            reason = "إعداد أولي للنظام",
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "settings/$POLICY_DOC_ID")
        Result.failure(e)
    }

    // ---- AUDIT TRAIL (ATOMIC APPEND-ONLY IN WRITEBATCH) ----

    private fun WriteBatch.addAuditLog(
        actor: UserAccount,
        actionType: String,
        targetCollection: String,
        targetId: String,
        summary: String,
        reason: String,
    ) {
        val uid = auth.currentUser?.uid ?: return
        val logId = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "actorUid" to uid,
            "actorName" to actor.displayName.ifBlank { actor.email }.take(120),
            "actorRole" to actor.roleEnum.labelAr.take(40),
            "actionType" to actionType.take(60),
            "targetCollection" to targetCollection.take(60),
            "targetId" to targetId.take(128),
            "summary" to summary.take(500).ifBlank { actionType },
            "reason" to reason.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        set(db.collection("auditLogs").document(logId), payload)
    }

    // ---- DEPARTMENTS ----

    suspend fun saveDepartment(
        actor: UserAccount,
        existingId: String?,
        name: String,
        supervisorId: String,
        supervisorName: String,
        active: Boolean,
        sortOrder: Long,
        allEmployees: List<Employee>,
        previousActive: Boolean? = null,
    ): Result<Unit> = try {
        requireUserId()
        val cleanName = name.trim()
        require(cleanName.length >= 2) { "اسم القسم يجب أن يكون حرفين على الأقل." }
        val cleanSupName = supervisorName.trim().ifBlank { "غير محدد" }
        val docId = existingId?.takeIf { it.isNotBlank() }
            ?: "dept_${System.currentTimeMillis()}"
        val docRef = db.collection("departments").document(docId)

        val batch = db.batch()
        if (existingId.isNullOrBlank()) {
            batch.set(
                docRef,
                mapOf(
                    "name" to cleanName.take(120),
                    "supervisorId" to supervisorId.trim().take(128),
                    "supervisorName" to cleanSupName.take(120),
                    "active" to active,
                    "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.addAuditLog(actor, "DEPARTMENT_CREATE", "departments", docId, "إضافة قسم جديد: $cleanName ($cleanSupName)", "")
        } else {
            batch.update(
                docRef,
                mapOf(
                    "name" to cleanName.take(120),
                    "supervisorId" to supervisorId.trim().take(128),
                    "supervisorName" to cleanSupName.take(120),
                    "active" to active,
                    "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            // Keep denormalized supervisor & department name synced on employees in this department
            allEmployees.filter { it.departmentId == docId }.forEach { emp ->
                val empRef = db.collection("employees").document(emp.id)
                batch.update(
                    empRef,
                    mapOf(
                        "departmentName" to cleanName.take(120),
                        "supervisorId" to supervisorId.trim().take(128),
                        "supervisorName" to cleanSupName.take(120),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val deptAction = when {
                previousActive == true && !active -> "DEPARTMENT_ARCHIVE"
                previousActive == false && active -> "DEPARTMENT_RESTORE"
                else -> "DEPARTMENT_UPDATE"
            }
            val statusNote = if (active) "فعّال" else "مؤرشف/متوقف"
            val verb = when (deptAction) {
                "DEPARTMENT_ARCHIVE" -> "إيقاف وأرشفة القسم"
                "DEPARTMENT_RESTORE" -> "إعادة تفعيل القسم"
                else -> "تعديل القسم"
            }
            batch.addAuditLog(actor, deptAction, "departments", docId, "$verb: $cleanName ($statusNote) — المشرف: $cleanSupName", "")
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "departments/${existingId ?: "new"}")
        Result.failure(e)
    }

    // ---- EMPLOYEES ----

    suspend fun addEmployee(
        actor: UserAccount,
        employeeNumber: String,
        name: String,
        department: Department,
        hireDate: String,
    ): Result<Unit> = try {
        requireUserId()
        val num = employeeNumber.trim()
        val cleanName = name.trim()
        require(num.isNotBlank()) { "رقم الموظف مطلوب." }
        require(cleanName.length >= 2) { "اسم الموظف يجب أن يكون حرفين على الأقل." }
        val docId = DateUtils.buildSafeId("emp", "${num}_${System.currentTimeMillis() % 100000}")
        val payload = mapOf(
            "employeeNumber" to num.take(40),
            "name" to cleanName.take(120),
            "departmentId" to department.id,
            "departmentName" to department.name.take(120),
            "supervisorId" to department.supervisorId.take(128),
            "supervisorName" to department.supervisorName.take(120),
            "active" to true,
            "hireDate" to hireDate.trim().take(20),
            "transferHistory" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(db.collection("employees").document(docId), payload)
        batch.addAuditLog(actor, "EMPLOYEE_CREATE", "employees", docId, "إضافة موظف: $cleanName (#$num) في قسم ${department.name}", "")
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "employees")
        Result.failure(e)
    }

    suspend fun updateEmployee(
        actor: UserAccount,
        employee: Employee,
        newNumber: String,
        newName: String,
        newHireDate: String,
        newActive: Boolean,
        reason: String,
    ): Result<Unit> = try {
        requireUserId()
        require(employee.id.isNotBlank())
        val num = newNumber.trim()
        val cleanName = newName.trim()
        require(num.isNotBlank() && cleanName.length >= 2) { "يرجى إدخال رقم واسم موظف صحيحين." }
        val action = if (employee.active != newActive) {
            if (newActive) "EMPLOYEE_REACTIVATE" else "EMPLOYEE_SUSPEND"
        } else "EMPLOYEE_UPDATE"
        val batch = db.batch()
        batch.update(
            db.collection("employees").document(employee.id),
            mapOf(
                "employeeNumber" to num.take(40),
                "name" to cleanName.take(120),
                "hireDate" to newHireDate.trim().take(20),
                "active" to newActive,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.addAuditLog(
            actor,
            action,
            "employees",
            employee.id,
            "تعديل بيانات الموظف: $cleanName (#$num) — الحالة: ${if (newActive) "نشط" else "موقوف"}",
            reason,
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "employees/${employee.id}")
        Result.failure(e)
    }

    suspend fun transferEmployee(
        actor: UserAccount,
        employee: Employee,
        targetDept: Department,
        reason: String,
    ): Result<Unit> = try {
        requireUserId()
        require(employee.departmentId != targetDept.id) { "الموظف موجود بالفعل في هذا القسم." }
        val cleanReason = reason.trim().ifBlank { "نقل تشغيلي" }
        val entry = "${DateUtils.todayDateKey()} | من: ${employee.departmentName} ← إلى: ${targetDept.name} (${cleanReason})"
        val updatedHistory = (listOf(entry) + employee.transferHistory).take(50)
        val batch = db.batch()
        batch.update(
            db.collection("employees").document(employee.id),
            mapOf(
                "departmentId" to targetDept.id,
                "departmentName" to targetDept.name.take(120),
                "supervisorId" to targetDept.supervisorId.take(128),
                "supervisorName" to targetDept.supervisorName.take(120),
                "transferHistory" to updatedHistory,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.addAuditLog(
            actor,
            "EMPLOYEE_TRANSFER",
            "employees",
            employee.id,
            "نقل ${employee.name} من ${employee.departmentName} إلى ${targetDept.name}",
            cleanReason,
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "employees/${employee.id}")
        Result.failure(e)
    }

    // ---- DAILY EVALUATIONS ----

    suspend fun submitDailyEvaluation(
        actor: UserAccount,
        employee: Employee,
        evaluationDate: String,
        results: List<CriterionResult>,
        generalNotes: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(results.isNotEmpty()) { "لا توجد معايير تقييم محددة." }
        results.forEach { r ->
            if (r.statusEnum == CriterionStatus.FAIL && r.reason.trim().length < 3) {
                throw IllegalArgumentException("يجب كتابة سبب عند اختيار (خطأ) في معيار: ${r.criterionTitle}")
            }
            if (r.statusEnum == CriterionStatus.NA && r.reason.trim().length < 2) {
                throw IllegalArgumentException("يجب توضيح سبب (لا ينطبق) في معيار: ${r.criterionTitle}")
            }
        }
        val applicable = results.filter { it.statusEnum != CriterionStatus.NA }
        require(applicable.isNotEmpty()) { "يجب أن يكون هناك معيار واحد على الأقل قابل للتقييم (غير «لا ينطبق»)." }
        val totalPossible = applicable.size * 10L
        val totalEarned = applicable.sumOf { if (it.statusEnum == CriterionStatus.PASS) 10L else 0L }
        val percent = (totalEarned.toDouble() / totalPossible.toDouble()) * 100.0
        val outOfTen = percent / 10.0

        val evalId = "${employee.id}_${evaluationDate}"
        val actorDisplay = actor.displayName.ifBlank { actor.email }.take(120)
        val supervisorIdForDoc = if (actor.roleEnum == UserRole.SUPERVISOR) uid else employee.supervisorId.ifBlank { uid }
        val supervisorNameForDoc = if (actor.roleEnum == UserRole.SUPERVISOR) actorDisplay else employee.supervisorName.ifBlank { actorDisplay }

        val payload = mapOf(
            "employeeId" to employee.id,
            "employeeNumber" to employee.employeeNumber,
            "employeeName" to employee.name,
            "departmentId" to employee.departmentId,
            "departmentName" to employee.departmentName,
            "supervisorId" to supervisorIdForDoc,
            "supervisorName" to supervisorNameForDoc,
            "evaluationDate" to evaluationDate,
            "monthKey" to DateUtils.monthKeyOf(evaluationDate),
            "weekKey" to DateUtils.weekKeyOf(evaluationDate),
            "criterionResults" to results.map { it.toMap() },
            "totalPossiblePoints" to totalPossible,
            "totalEarnedPoints" to totalEarned,
            "percentageScore" to Math.round(percent * 10.0) / 10.0,
            "scoreOutOfTen" to Math.round(outOfTen * 10.0) / 10.0,
            "generalNotes" to generalNotes.trim().take(1000),
            "revisionCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(db.collection("dailyEvaluations").document(evalId), payload)
        batch.addAuditLog(
            actor,
            "EVALUATION_CREATE",
            "dailyEvaluations",
            evalId,
            "تقييم ${employee.name} ليوم $evaluationDate: ${DateUtils.formatScorePercent(percent)}",
            "",
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = if (e.message?.contains("PERMISSION_DENIED") == true) {
            IllegalStateException("لا يمكن تكرار تقييم الموظف في اليوم نفسه أو ليست لديك صلاحية لهذا القسم.")
        } else e
        handleFirestoreError(e, OperationType.CREATE, "dailyEvaluations/${employee.id}_$evaluationDate")
        Result.failure(msg)
    }

    suspend fun updateDailyEvaluation(
        actor: UserAccount,
        evaluation: DailyEvaluation,
        results: List<CriterionResult>,
        generalNotes: String,
        editReason: String,
    ): Result<Unit> = try {
        requireUserId()
        val cleanReason = editReason.trim()
        require(cleanReason.length >= 3) { "يجب كتابة سبب موثّق لتعديل التقييم (3 أحرف على الأقل)." }
        results.forEach { r ->
            if (r.statusEnum == CriterionStatus.FAIL && r.reason.trim().length < 3) {
                throw IllegalArgumentException("يجب كتابة سبب عند اختيار (خطأ) في معيار: ${r.criterionTitle}")
            }
            if (r.statusEnum == CriterionStatus.NA && r.reason.trim().length < 2) {
                throw IllegalArgumentException("يجب توضيح سبب (لا ينطبق) في معيار: ${r.criterionTitle}")
            }
        }
        val applicable = results.filter { it.statusEnum != CriterionStatus.NA }
        require(applicable.isNotEmpty()) { "يجب أن يكون هناك معيار واحد على الأقل قابل للتقييم (غير «لا ينطبق»)." }
        val totalPossible = applicable.size * 10L
        val totalEarned = applicable.sumOf { if (it.statusEnum == CriterionStatus.PASS) 10L else 0L }
        val percent = (totalEarned.toDouble() / totalPossible.toDouble()) * 100.0
        val outOfTen = percent / 10.0

        val batch = db.batch()
        batch.update(
            db.collection("dailyEvaluations").document(evaluation.id),
            mapOf(
                "criterionResults" to results.map { it.toMap() },
                "totalPossiblePoints" to totalPossible,
                "totalEarnedPoints" to totalEarned,
                "percentageScore" to Math.round(percent * 10.0) / 10.0,
                "scoreOutOfTen" to Math.round(outOfTen * 10.0) / 10.0,
                "generalNotes" to generalNotes.trim().take(1000),
                "revisionCount" to evaluation.revisionCount + 1L,
                "lastEditReason" to cleanReason.take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.addAuditLog(
            actor,
            "EVALUATION_EDIT",
            "dailyEvaluations",
            evaluation.id,
            "تعديل تقييم ${evaluation.employeeName} (${evaluation.evaluationDate}) إلى ${DateUtils.formatScorePercent(percent)}",
            cleanReason,
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "dailyEvaluations/${evaluation.id}")
        Result.failure(e)
    }

    // ---- INCENTIVES ----

    suspend fun nominateForIncentive(
        actor: UserAccount,
        report: EmployeeReport,
        monthKey: String,
        hrRecommendation: String,
        proposedAmount: Double,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val emp = report.employee
        val avgPct = report.monthlyAvgPercent ?: 0.0
        val incId = "${emp.id}_$monthKey"
        val payload = mapOf(
            "employeeId" to emp.id,
            "employeeNumber" to emp.employeeNumber,
            "employeeName" to emp.name,
            "departmentId" to emp.departmentId,
            "departmentName" to emp.departmentName,
            "supervisorId" to emp.supervisorId,
            "monthKey" to monthKey,
            "averagePercentage" to Math.round(avgPct * 10.0) / 10.0,
            "averageOutOfTen" to Math.round((avgPct / 10.0) * 10.0) / 10.0,
            "evaluatedDaysCount" to report.evaluatedDaysCount.toLong().coerceIn(0L, 31L),
            "status" to IncentiveStatus.NOMINATED.key,
            "hrRecommendation" to hrRecommendation.trim().take(1000),
            "managerNote" to "",
            "supervisorNote" to "",
            "decisionReason" to "",
            "nominatedByUid" to uid,
            "nominatedByName" to actor.displayName.ifBlank { actor.email }.take(120),
            "decidedByUid" to "",
            "decidedByName" to "",
            "proposedRewardAmount" to proposedAmount.coerceIn(0.0, 1000000.0),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(db.collection("incentives").document(incId), payload)
        batch.addAuditLog(
            actor,
            "INCENTIVE_NOMINATE",
            "incentives",
            incId,
            "ترشيح ${emp.name} لحافز شهر $monthKey (${DateUtils.formatScorePercent(avgPct)})",
            hrRecommendation,
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "incentives/${report.employee.id}_$monthKey")
        Result.failure(e)
    }

    suspend fun decideIncentive(
        actor: UserAccount,
        incentive: IncentiveRecord,
        newStatus: IncentiveStatus,
        reason: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanReason = reason.trim()
        require(cleanReason.length >= 2) { "يرجى إدخال مبرر قرار القبول أو الرفض." }
        val batch = db.batch()
        batch.update(
            db.collection("incentives").document(incentive.id),
            mapOf(
                "status" to newStatus.key,
                "decisionReason" to cleanReason.take(1000),
                "decidedByUid" to uid,
                "decidedByName" to actor.displayName.ifBlank { actor.email }.take(120),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.addAuditLog(
            actor,
            if (newStatus == IncentiveStatus.APPROVED) "INCENTIVE_APPROVE" else "INCENTIVE_REJECT",
            "incentives",
            incentive.id,
            "${newStatus.labelAr} حافز ${incentive.employeeName} (${incentive.monthKey})",
            cleanReason,
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "incentives/${incentive.id}")
        Result.failure(e)
    }

    suspend fun addIncentiveNote(
        actor: UserAccount,
        incentive: IncentiveRecord,
        note: String,
        moveToUnderReview: Boolean = false,
    ): Result<Unit> = try {
        requireUserId()
        val field = when (actor.roleEnum) {
            UserRole.SUPERVISOR -> "supervisorNote"
            UserRole.PRODUCTION_MANAGER, UserRole.ADMIN -> "managerNote"
            UserRole.HR -> "hrRecommendation"
        }
        val updates = mutableMapOf<String, Any>(
            field to note.trim().take(1000),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (moveToUnderReview && (actor.roleEnum == UserRole.HR || actor.roleEnum == UserRole.PRODUCTION_MANAGER || actor.roleEnum == UserRole.ADMIN)) {
            updates["status"] = IncentiveStatus.UNDER_REVIEW.key
        }
        val batch = db.batch()
        batch.update(db.collection("incentives").document(incentive.id), updates)
        batch.addAuditLog(
            actor,
            "INCENTIVE_NOTE",
            "incentives",
            incentive.id,
            "تحديث ملاحظة على حافز ${incentive.employeeName} (${incentive.monthKey})",
            note.trim().take(200),
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "incentives/${incentive.id}")
        Result.failure(e)
    }

    // ---- ADMIN: USERS, CRITERIA & POLICY ----

    suspend fun updateUserRoleAndStatus(
        actor: UserAccount,
        targetUser: UserAccount,
        newRole: UserRole,
        newStatus: AccountStatus,
        assignedDeptIds: List<String>,
        allDepartments: List<Department>,
        allEmployees: List<Employee>,
    ): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        val isActiveSupervisor = newRole == UserRole.SUPERVISOR && newStatus == AccountStatus.ACTIVE
        val effectiveDeptIds = if (isActiveSupervisor) assignedDeptIds.take(40) else emptyList()
        val effectiveDeptSet = effectiveDeptIds.toSet()

        val userRef = db.collection("users").document(targetUser.id)
        batch.update(
            userRef,
            mapOf(
                "role" to newRole.key,
                "accountStatus" to newStatus.key,
                "assignedDepartmentIds" to effectiveDeptIds,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )

        // Bind newly/currently assigned departments to this active supervisor's UID
        if (isActiveSupervisor) {
            val supDisplayName = targetUser.displayName.ifBlank { targetUser.email }.take(120)
            allDepartments.filter { it.id in effectiveDeptSet }.forEach { dept ->
                batch.update(
                    db.collection("departments").document(dept.id),
                    mapOf(
                        "supervisorId" to targetUser.userId,
                        "supervisorName" to supDisplayName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                allEmployees.filter { it.departmentId == dept.id }.forEach { emp ->
                    batch.update(
                        db.collection("employees").document(emp.id),
                        mapOf(
                            "supervisorId" to targetUser.userId,
                            "supervisorName" to supDisplayName,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
        }
        // Unbind departments previously owned by this user when removed, role changed, or suspended
        allDepartments.filter { it.supervisorId == targetUser.userId && it.id !in effectiveDeptSet }.forEach { dept ->
            batch.update(
                db.collection("departments").document(dept.id),
                mapOf(
                    "supervisorId" to "",
                    "supervisorName" to "غير محدد",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            allEmployees.filter { it.departmentId == dept.id }.forEach { emp ->
                batch.update(
                    db.collection("employees").document(emp.id),
                    mapOf(
                        "supervisorId" to "",
                        "supervisorName" to "غير محدد",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
        }
        val userAction = when {
            targetUser.statusEnum != AccountStatus.SUSPENDED && newStatus == AccountStatus.SUSPENDED -> "USER_SUSPEND"
            targetUser.statusEnum != AccountStatus.ACTIVE && newStatus == AccountStatus.ACTIVE -> "USER_ACTIVATE"
            else -> "USER_ROLE_UPDATE"
        }
        batch.addAuditLog(
            actor,
            userAction,
            "users",
            targetUser.id,
            "تحديث حساب ${targetUser.displayName}: ${newRole.labelAr} (${newStatus.labelAr})",
            "ربط ${effectiveDeptIds.size} قسم",
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.id}")
        Result.failure(e)
    }

    suspend fun saveCriterion(
        actor: UserAccount,
        existingId: String?,
        orderIndex: Long,
        title: String,
        description: String,
        active: Boolean,
        previousActive: Boolean? = null,
    ): Result<Unit> = try {
        requireUserId()
        val cleanTitle = title.trim()
        require(cleanTitle.length >= 2) { "عنوان المعيار مطلوب." }
        val docId = existingId?.takeIf { it.isNotBlank() } ?: "crit_${System.currentTimeMillis()}"
        val ref = db.collection("evaluationCriteria").document(docId)
        val batch = db.batch()
        val critAction: String
        val verb: String
        if (existingId.isNullOrBlank()) {
            batch.set(
                ref,
                mapOf(
                    "orderIndex" to orderIndex.coerceIn(1L, 50L),
                    "title" to cleanTitle.take(120),
                    "description" to description.trim().take(300),
                    "weightPoints" to 10L,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            critAction = "CRITERION_CREATE"
            verb = "إضافة معيار التقييم"
        } else {
            batch.update(
                ref,
                mapOf(
                    "orderIndex" to orderIndex.coerceIn(1L, 50L),
                    "title" to cleanTitle.take(120),
                    "description" to description.trim().take(300),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            critAction = when {
                previousActive == true && !active -> "CRITERION_ARCHIVE"
                previousActive == false && active -> "CRITERION_RESTORE"
                else -> "CRITERION_UPDATE"
            }
            verb = when (critAction) {
                "CRITERION_ARCHIVE" -> "تعطيل معيار التقييم"
                "CRITERION_RESTORE" -> "إعادة تفعيل معيار التقييم"
                else -> "تعديل معيار التقييم"
            }
        }
        val stateLabel = if (active) "فعّال" else "معطّل"
        batch.addAuditLog(actor, critAction, "evaluationCriteria", docId, "$verb: $cleanTitle ($stateLabel)", "")
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "evaluationCriteria/${existingId ?: "new"}")
        Result.failure(e)
    }

    suspend fun savePolicy(actor: UserAccount, policy: AppPolicy): Result<Unit> = try {
        val uid = requireUserId()
        val payload = mapOf(
            "excellentMinPercent" to policy.excellentMinPercent.coerceIn(0.0, 100.0),
            "veryGoodMinPercent" to policy.veryGoodMinPercent.coerceIn(0.0, 100.0),
            "goodMinPercent" to policy.goodMinPercent.coerceIn(0.0, 100.0),
            "needsImprovementBelow" to policy.needsImprovementBelow.coerceIn(0.0, 100.0),
            "incentiveMinMonthlyAvg" to policy.incentiveMinMonthlyAvg.coerceIn(0.0, 100.0),
            "incentiveMinEvalDays" to policy.incentiveMinEvalDays.coerceIn(1L, 31L),
            "defaultRewardAmount" to policy.defaultRewardAmount.coerceIn(0.0, 1000000.0),
            "allowSupervisorSameDayEdit" to policy.allowSupervisorSameDayEdit,
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(db.collection("settings").document(POLICY_DOC_ID), payload)
        batch.addAuditLog(actor, "POLICY_UPDATE", "settings", POLICY_DOC_ID, "تحديث سياسات التقدير والحوافز", "")
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "settings/$POLICY_DOC_ID")
        Result.failure(e)
    }

    // ---- CLOUD-SAVED MONTHLY REPORT SNAPSHOTS ----

    suspend fun saveMonthlyReport(
        actor: UserAccount,
        monthKey: String,
        title: String,
        scopeLabel: String,
        totalEmployees: Int,
        totalEvaluations: Int,
        averagePercent: Double,
        topDepartmentName: String,
        topEmployeeName: String,
        summaryText: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val reportId = "rep_${monthKey.replace("-", "")}_${System.currentTimeMillis() % 1000000}"
        val cleanTitle = title.trim().ifBlank { "تقرير أداء شهر $monthKey" }.take(160)
        val payload = mapOf(
            "monthKey" to monthKey,
            "title" to cleanTitle,
            "scopeLabel" to scopeLabel.trim().ifBlank { "كل الأقسام" }.take(80),
            "totalEmployees" to totalEmployees.toLong().coerceIn(0L, 10000L),
            "totalEvaluations" to totalEvaluations.toLong().coerceIn(0L, 100000L),
            "averagePercent" to (Math.round(averagePercent * 10.0) / 10.0).coerceIn(0.0, 100.0),
            "topDepartmentName" to topDepartmentName.trim().take(120),
            "topEmployeeName" to topEmployeeName.trim().take(120),
            "summaryText" to summaryText.trim().take(2000),
            "createdByUid" to uid,
            "createdByName" to actor.displayName.ifBlank { actor.email }.take(120),
            "createdByRole" to actor.roleEnum.labelAr.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(db.collection("savedReports").document(reportId), payload)
        batch.addAuditLog(
            actor,
            "REPORT_ARCHIVE",
            "savedReports",
            reportId,
            "حفظ تقرير سحابي: $cleanTitle (${DateUtils.formatScorePercent(averagePercent)})",
            "",
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "savedReports")
        Result.failure(e)
    }
}
