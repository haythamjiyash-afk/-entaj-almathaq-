package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.AppPolicy
import com.example.data.AuditLog
import com.example.data.CriterionResult
import com.example.data.CriterionStatus
import com.example.data.DailyEvaluation
import com.example.data.DateUtils
import com.example.data.Department
import com.example.data.DepartmentReport
import com.example.data.Employee
import com.example.data.EmployeeReport
import com.example.data.EvaluationCriterion
import com.example.data.IncentiveRecord
import com.example.data.IncentiveStatus
import com.example.data.ProductionRepository
import com.example.data.SavedReport
import com.example.data.SupervisorReport
import com.example.data.SyncState
import com.example.data.UserAccount
import com.example.data.UserRole
import com.example.data.friendlyArabicError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardData(
    val currentUser: UserAccount,
    val departments: List<Department>,
    val employees: List<Employee>,
    val criteria: List<EvaluationCriterion>,
    val evaluations: List<DailyEvaluation>,
    val incentives: List<IncentiveRecord>,
    val users: List<UserAccount>,
    val auditLogs: List<AuditLog>,
    val savedReports: List<SavedReport>,
    val policy: AppPolicy,
    val todayDate: String,
    val currentMonth: String,
    val employeeReports: List<EmployeeReport>,
    val departmentReports: List<DepartmentReport>,
    val supervisorReports: List<SupervisorReport>,
    val unevaluatedToday: List<Employee>,
    val syncState: SyncState = SyncState.SYNCED,
) {
    val activeEmployeesCount: Int get() = employees.count { it.active }
    val evaluatedTodayCount: Int get() = employees.count { emp ->
        emp.active && evaluations.any { it.employeeId == emp.id && it.evaluationDate == todayDate }
    }
    val todayCompletionPercent: Double get() =
        if (activeEmployeesCount == 0) 0.0 else (evaluatedTodayCount.toDouble() / activeEmployeesCount) * 100.0
    val monthlyAvgPercent: Double get() {
        val monthEvals = evaluations.filter { it.monthKey == currentMonth }
        return if (monthEvals.isEmpty()) 0.0 else monthEvals.map { it.percentageScore }.average()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductionViewModel(
    private val repository: ProductionRepository,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val currentUserDisplayName: String,
    private val currentUserEmailVerified: Boolean,
) : ViewModel() {

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val syncState: StateFlow<SyncState> = repository.syncState

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                uid = currentUserId,
                email = currentUserEmail,
                displayName = currentUserDisplayName,
                emailVerified = currentUserEmailVerified,
            ).onFailure { error ->
                _bootstrapError.value = friendlyArabicError(error)
            }
        }
    }

    private fun <T> Flow<T>.safeCatch(fallback: T, tag: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val err = firestoreError ?: error
        Log.w(TAG, "Stream warning [$tag]", err)
        _feedbackMessage.value = "تنبيه المزامنة ($tag): ${friendlyArabicError(err)}"
        emit(fallback)
    }

    val accountState: StateFlow<UiState<UserAccount?>> = repository.observeMyAccount(currentUserId)
        .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyArabicError(firestoreError ?: error)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val dashboardState: StateFlow<UiState<DashboardData>> = accountState
        .flatMapLatest { accUi ->
            when (accUi) {
                is UiState.Loading -> flowOf<UiState<DashboardData>>(UiState.Loading)
                is UiState.Error -> flowOf<UiState<DashboardData>>(UiState.Error(accUi.message))
                is UiState.Success -> {
                    val user = accUi.data
                    if (user == null) {
                        flowOf<UiState<DashboardData>>(UiState.Loading)
                    } else if (!user.activeAccount) {
                        flowOf<UiState<DashboardData>>(
                            UiState.Success(
                                buildDashboardData(
                                    user = user,
                                    departments = emptyList(),
                                    employees = emptyList(),
                                    criteria = emptyList(),
                                    evaluations = emptyList(),
                                    incentives = emptyList(),
                                    users = emptyList(),
                                    auditLogs = emptyList(),
                                    savedReports = emptyList(),
                                    policy = AppPolicy(),
                                    syncState = SyncState.SYNCED,
                                )
                            )
                        )
                    } else {
                        val role = user.roleEnum
                        val deptsFlow = repository.observeDepartments(currentUserId, role)
                            .safeCatch(emptyList(), "departments")
                        val empsFlow = repository.observeEmployees(currentUserId, role)
                            .safeCatch(emptyList(), "employees")
                        val criteriaFlow = repository.observeCriteria(currentUserId)
                            .safeCatch(emptyList(), "criteria")
                        val evalsFlow = repository.observeEvaluations(currentUserId, role)
                            .safeCatch(emptyList(), "evaluations")
                        val incentivesFlow = repository.observeIncentives(currentUserId, role)
                            .safeCatch(emptyList(), "incentives")
                        val policyFlow = repository.observePolicy(currentUserId)
                            .safeCatch(AppPolicy(), "policy")
                        val usersFlow = if (role == UserRole.SUPERVISOR) {
                            flowOf(listOf(user))
                        } else {
                            repository.observeUsers(currentUserId).safeCatch(emptyList(), "users")
                        }
                        val auditFlow = if (role == UserRole.SUPERVISOR) {
                            flowOf(emptyList())
                        } else {
                            repository.observeAuditLogs(currentUserId).safeCatch(emptyList(), "auditLogs")
                        }
                        val savedReportsFlow = if (role == UserRole.SUPERVISOR) {
                            flowOf(emptyList())
                        } else {
                            repository.observeSavedReports(currentUserId).safeCatch(emptyList(), "savedReports")
                        }

                        val coreFlow = combine(
                            deptsFlow,
                            empsFlow,
                            criteriaFlow,
                            evalsFlow,
                            incentivesFlow,
                        ) { depts, emps, crits, evals, incs ->
                            CoreStreams(depts, emps, crits, evals, incs)
                        }
                        val metaFlow = combine(
                            usersFlow,
                            auditFlow,
                            savedReportsFlow,
                            policyFlow,
                            syncState,
                        ) { users, audits, reports, policy, sync ->
                            MetaStreams(users, audits, reports, policy, sync)
                        }
                        combine(coreFlow, metaFlow) { core, meta ->
                            UiState.Success(
                                buildDashboardData(
                                    user = user,
                                    departments = core.departments,
                                    employees = core.employees,
                                    criteria = core.criteria,
                                    evaluations = core.evaluations,
                                    incentives = core.incentives,
                                    users = meta.users,
                                    auditLogs = meta.auditLogs,
                                    savedReports = meta.savedReports,
                                    policy = meta.policy,
                                    syncState = meta.syncState,
                                )
                            )
                        }
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private data class CoreStreams(
        val departments: List<Department>,
        val employees: List<Employee>,
        val criteria: List<EvaluationCriterion>,
        val evaluations: List<DailyEvaluation>,
        val incentives: List<IncentiveRecord>,
    )

    private data class MetaStreams(
        val users: List<UserAccount>,
        val auditLogs: List<AuditLog>,
        val savedReports: List<SavedReport>,
        val policy: AppPolicy,
        val syncState: SyncState,
    )

    private fun buildDashboardData(
        user: UserAccount,
        departments: List<Department>,
        employees: List<Employee>,
        criteria: List<EvaluationCriterion>,
        evaluations: List<DailyEvaluation>,
        incentives: List<IncentiveRecord>,
        users: List<UserAccount>,
        auditLogs: List<AuditLog>,
        savedReports: List<SavedReport>,
        policy: AppPolicy,
        syncState: SyncState,
    ): DashboardData {
        val today = DateUtils.todayDateKey()
        val month = DateUtils.currentMonthKey()
        val week = DateUtils.weekKeyOf(today)

        val empReports = employees.map { emp ->
            val empEvals = evaluations.filter { it.employeeId == emp.id }
                .sortedByDescending { it.evaluationDate }
            val todayEval = empEvals.firstOrNull { it.evaluationDate == today }
            val weekEvals = empEvals.filter { it.weekKey == week }
            val monthEvals = empEvals.filter { it.monthKey == month }

            val passCounts = mutableMapOf<String, Int>()
            val failCounts = mutableMapOf<String, Int>()
            empEvals.forEach { ev ->
                ev.criterionResults.forEach { cr ->
                    when (cr.statusEnum) {
                        CriterionStatus.PASS -> passCounts[cr.criterionTitle] = (passCounts[cr.criterionTitle] ?: 0) + 1
                        CriterionStatus.FAIL -> failCounts[cr.criterionTitle] = (failCounts[cr.criterionTitle] ?: 0) + 1
                        CriterionStatus.NA -> Unit
                    }
                }
            }
            val strengths = passCounts.entries.sortedByDescending { it.value }.take(3).map { it.key }
            val weaknesses = failCounts.entries.sortedByDescending { it.value }.take(3).map { it.key }
            val notes = empEvals.mapNotNull { ev ->
                ev.generalNotes.takeIf { it.isNotBlank() }?.let { "${ev.evaluationDate}: $it" }
            }.take(3)
            val delta = if (empEvals.size >= 2) {
                empEvals[0].percentageScore - empEvals[1].percentageScore
            } else 0.0

            val monthAvg = monthEvals.takeIf { it.isNotEmpty() }?.map { it.percentageScore }?.average()
            EmployeeReport(
                employee = emp,
                todayScorePercent = todayEval?.percentageScore,
                weeklyAvgPercent = weekEvals.takeIf { it.isNotEmpty() }?.map { it.percentageScore }?.average(),
                monthlyAvgPercent = monthAvg,
                monthlyAvgOutOfTen = monthAvg?.div(10.0),
                evaluatedDaysCount = monthEvals.map { it.evaluationDate }.distinct().size,
                totalEvaluationsCount = empEvals.size,
                strengths = strengths,
                weaknesses = weaknesses,
                recentNotes = notes,
                trendDelta = delta,
                evaluations = empEvals,
            )
        }.sortedByDescending { it.monthlyAvgPercent ?: -1.0 }

        val deptReportsRaw = departments.filter { it.active }.map { dept ->
            val deptEmps = employees.filter { it.departmentId == dept.id && it.active }
            val deptEmpIds = deptEmps.map { it.id }.toSet()
            val todayDone = evaluations.count { it.evaluationDate == today && it.employeeId in deptEmpIds }
            val monthEvals = evaluations.filter { it.monthKey == month && it.departmentId == dept.id }
            val avg = if (monthEvals.isEmpty()) 0.0 else monthEvals.map { it.percentageScore }.average()
            val comp = if (deptEmps.isEmpty()) 0.0 else (todayDone.toDouble() / deptEmps.size) * 100.0
            DepartmentReport(
                department = dept,
                employeeCount = deptEmps.size,
                evaluatedTodayCount = todayDone,
                completionPercent = comp,
                averagePercent = avg,
                needsImprovement = monthEvals.isNotEmpty() && avg < policy.goodMinPercent,
            )
        }.sortedByDescending { it.averagePercent }
            .mapIndexed { idx, r -> r.copy(rank = idx + 1) }

        val supGroups = departments.filter { it.active }.groupBy { it.supervisorId.ifBlank { it.supervisorName } }
        val supReports = supGroups.map { (supId, supDepts) ->
            val supName = supDepts.first().supervisorName
            val supDeptIds = supDepts.map { it.id }.toSet()
            val supEmps = employees.filter { it.active && it.departmentId in supDeptIds }
            val supEmpIds = supEmps.map { it.id }.toSet()
            val doneToday = evaluations.count { it.evaluationDate == today && it.employeeId in supEmpIds }
            val monthEvals = evaluations.filter { it.monthKey == month && it.departmentId in supDeptIds }
            val avg = if (monthEvals.isEmpty()) 0.0 else monthEvals.map { it.percentageScore }.average()
            val comp = if (supEmps.isEmpty()) 0.0 else (doneToday.toDouble() / supEmps.size) * 100.0
            SupervisorReport(
                supervisorId = supId,
                supervisorName = supName,
                departmentCount = supDepts.size,
                employeeCount = supEmps.size,
                evaluationsTodayCount = doneToday,
                totalEvaluationsCount = monthEvals.size,
                compliancePercent = comp,
                averageEmployeePercent = avg,
            )
        }.sortedByDescending { it.compliancePercent }

        val evaluatedIdsToday = evaluations.filter { it.evaluationDate == today }.map { it.employeeId }.toSet()
        val unevaluatedToday = employees.filter { it.active && it.id !in evaluatedIdsToday }

        return DashboardData(
            currentUser = user,
            departments = departments,
            employees = employees,
            criteria = criteria,
            evaluations = evaluations,
            incentives = incentives,
            users = users,
            auditLogs = auditLogs,
            savedReports = savedReports,
            policy = policy,
            todayDate = today,
            currentMonth = month,
            employeeReports = empReports,
            departmentReports = deptReportsRaw,
            supervisorReports = supReports,
            unevaluatedToday = unevaluatedToday,
            syncState = syncState,
        )
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun runMutation(
        successMessage: String,
        action: suspend () -> Result<Unit>,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            action()
                .onSuccess { _feedbackMessage.value = successMessage }
                .onFailure { _feedbackMessage.value = friendlyArabicError(it) }
            _isBusy.value = false
        }
    }

    fun seedInitialStructure(actor: UserAccount) =
        runMutation("تم تهيئة الأقسام الـ 16 ومعايير التقييم العشرة بنجاح.") {
            repository.seedInitialStructure(actor)
        }

    fun saveDepartment(
        actor: UserAccount,
        existingId: String?,
        name: String,
        supervisorId: String,
        supervisorName: String,
        active: Boolean,
        sortOrder: Long,
        allEmployees: List<Employee>,
        previousActive: Boolean? = null,
    ) = runMutation("تم حفظ بيانات القسم بنجاح.") {
        repository.saveDepartment(actor, existingId, name, supervisorId, supervisorName, active, sortOrder, allEmployees, previousActive)
    }

    fun addEmployee(
        actor: UserAccount,
        number: String,
        name: String,
        department: Department,
        hireDate: String,
    ) = runMutation("تم إضافة الموظف بنجاح.") {
        repository.addEmployee(actor, number, name, department, hireDate)
    }

    fun updateEmployee(
        actor: UserAccount,
        employee: Employee,
        number: String,
        name: String,
        hireDate: String,
        active: Boolean,
        reason: String,
    ) = runMutation("تم تحديث بيانات الموظف وحفظ السجل.") {
        repository.updateEmployee(actor, employee, number, name, hireDate, active, reason)
    }

    fun transferEmployee(
        actor: UserAccount,
        employee: Employee,
        targetDept: Department,
        reason: String,
    ) = runMutation("تم نقل الموظف بنجاح مع الحفاظ على جميع تقييماته السابقة.") {
        repository.transferEmployee(actor, employee, targetDept, reason)
    }

    fun submitEvaluation(
        actor: UserAccount,
        employee: Employee,
        date: String,
        results: List<CriterionResult>,
        generalNotes: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitDailyEvaluation(actor, employee, date, results, generalNotes)
                .onSuccess {
                    _feedbackMessage.value = "تم حفظ التقييم اليومي للموظف ${employee.name} بنجاح."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = friendlyArabicError(it) }
            _isBusy.value = false
        }
    }

    fun updateEvaluation(
        actor: UserAccount,
        evaluation: DailyEvaluation,
        results: List<CriterionResult>,
        generalNotes: String,
        editReason: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateDailyEvaluation(actor, evaluation, results, generalNotes, editReason)
                .onSuccess {
                    _feedbackMessage.value = "تم تعديل التقييم وتوثيق السبب في سجل العمليات."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = friendlyArabicError(it) }
            _isBusy.value = false
        }
    }

    fun nominateForIncentive(
        actor: UserAccount,
        report: EmployeeReport,
        monthKey: String,
        hrRecommendation: String,
        proposedAmount: Double,
    ) = runMutation("تم إرسال ترشيح الحافز للاعتماد الإداري.") {
        repository.nominateForIncentive(actor, report, monthKey, hrRecommendation, proposedAmount)
    }

    fun decideIncentive(
        actor: UserAccount,
        incentive: IncentiveRecord,
        status: IncentiveStatus,
        reason: String,
    ) = runMutation("تم تسجيل قرار الحافز بنجاح.") {
        repository.decideIncentive(actor, incentive, status, reason)
    }

    fun addIncentiveNote(
        actor: UserAccount,
        incentive: IncentiveRecord,
        note: String,
        moveToUnderReview: Boolean = false,
    ) = runMutation("تم حفظ الملاحظة ومزامنتها سحابياً بنجاح.") {
        repository.addIncentiveNote(actor, incentive, note, moveToUnderReview)
    }

    fun updateUserRoleAndStatus(
        actor: UserAccount,
        targetUser: UserAccount,
        newRole: UserRole,
        newStatus: AccountStatus,
        assignedDeptIds: List<String>,
        allDepartments: List<Department>,
        allEmployees: List<Employee>,
    ) = runMutation("تم تحديث صلاحيات المستخدم وربط أقسامه بنجاح.") {
        repository.updateUserRoleAndStatus(
            actor, targetUser, newRole, newStatus, assignedDeptIds, allDepartments, allEmployees
        )
    }

    fun saveCriterion(
        actor: UserAccount,
        existingId: String?,
        orderIndex: Long,
        title: String,
        description: String,
        active: Boolean,
        previousActive: Boolean? = null,
    ) = runMutation("تم حفظ معيار التقييم ومزامنته سحابياً.") {
        repository.saveCriterion(actor, existingId, orderIndex, title, description, active, previousActive)
    }

    fun savePolicy(actor: UserAccount, policy: AppPolicy) =
        runMutation("تم حفظ سياسات التقدير والحوافز سحابياً.") {
            repository.savePolicy(actor, policy)
        }

    fun saveMonthlyReport(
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
    ) = runMutation("تم حفظ نسخة التقرير سحابياً ومشاركتها مع المستخدمين المصرح لهم.") {
        repository.saveMonthlyReport(
            actor,
            monthKey,
            title,
            scopeLabel,
            totalEmployees,
            totalEvaluations,
            averagePercent,
            topDepartmentName,
            topEmployeeName,
            summaryText,
        )
    }

    companion object {
        private const val TAG = "ProductionVM"
    }
}
