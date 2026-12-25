package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "haythamjiyash@gmail.com"
const val POLICY_DOC_ID = "app_policy"

enum class UserRole(val key: String, val labelAr: String) {
    ADMIN("admin", "مدير النظام"),
    PRODUCTION_MANAGER("production_manager", "مدير الإنتاج"),
    SUPERVISOR("supervisor", "مشرف القسم"),
    HR("hr", "الموارد البشرية");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key == raw } ?: SUPERVISOR
    }
}

enum class AccountStatus(val key: String, val labelAr: String) {
    PENDING("PENDING", "بانتظار التفعيل"),
    ACTIVE("ACTIVE", "نشط"),
    SUSPENDED("SUSPENDED", "موقوف");

    companion object {
        fun fromKey(raw: String?): AccountStatus =
            entries.firstOrNull { it.key == raw } ?: PENDING
    }
}

enum class CriterionStatus(val key: String, val labelAr: String) {
    PASS("PASS", "صح"),
    FAIL("FAIL", "خطأ"),
    NA("NA", "لا ينطبق");

    companion object {
        fun fromKey(raw: String?): CriterionStatus =
            entries.firstOrNull { it.key == raw } ?: PASS
    }
}

enum class IncentiveStatus(val key: String, val labelAr: String) {
    NOMINATED("NOMINATED", "مرشح"),
    UNDER_REVIEW("UNDER_REVIEW", "قيد المراجعة"),
    APPROVED("APPROVED", "معتمد"),
    REJECTED("REJECTED", "مرفوض");

    companion object {
        fun fromKey(raw: String?): IncentiveStatus =
            entries.firstOrNull { it.key == raw } ?: NOMINATED
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.SUPERVISOR.key,
    val accountStatus: String = AccountStatus.PENDING.key,
    val assignedDepartmentIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: UserRole get() = UserRole.fromKey(role)
    val statusEnum: AccountStatus get() = AccountStatus.fromKey(accountStatus)
    val activeAccount: Boolean get() = statusEnum == AccountStatus.ACTIVE
}

@Keep
@IgnoreExtraProperties
data class Department(
    @DocumentId val id: String = "",
    val name: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val employeeNumber: String = "",
    val name: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val active: Boolean = true,
    val hireDate: String = "",
    val transferHistory: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EvaluationCriterion(
    @DocumentId val id: String = "",
    val orderIndex: Long = 1L,
    val title: String = "",
    val description: String = "",
    val weightPoints: Long = 10L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CriterionResult(
    val criterionId: String = "",
    val criterionTitle: String = "",
    val status: String = CriterionStatus.PASS.key,
    val pointsEarned: Long = 10L,
    val reason: String = "",
) {
    val statusEnum: CriterionStatus get() = CriterionStatus.fromKey(status)
    fun toMap(): Map<String, Any> = mapOf(
        "criterionId" to criterionId,
        "criterionTitle" to criterionTitle,
        "status" to status,
        "pointsEarned" to pointsEarned,
        "reason" to reason,
    )
}

@Keep
@IgnoreExtraProperties
data class DailyEvaluation(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val employeeNumber: String = "",
    val employeeName: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val evaluationDate: String = "",
    val monthKey: String = "",
    val weekKey: String = "",
    val criterionResults: List<CriterionResult> = emptyList(),
    val totalPossiblePoints: Long = 0L,
    val totalEarnedPoints: Long = 0L,
    val percentageScore: Double = 0.0,
    val scoreOutOfTen: Double = 0.0,
    val generalNotes: String = "",
    val revisionCount: Long = 0L,
    val lastEditReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class IncentiveRecord(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val employeeNumber: String = "",
    val employeeName: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val supervisorId: String = "",
    val monthKey: String = "",
    val averagePercentage: Double = 0.0,
    val averageOutOfTen: Double = 0.0,
    val evaluatedDaysCount: Long = 0L,
    val status: String = IncentiveStatus.NOMINATED.key,
    val hrRecommendation: String = "",
    val managerNote: String = "",
    val supervisorNote: String = "",
    val decisionReason: String = "",
    val nominatedByUid: String = "",
    val nominatedByName: String = "",
    val decidedByUid: String = "",
    val decidedByName: String = "",
    val proposedRewardAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: IncentiveStatus get() = IncentiveStatus.fromKey(status)
}

enum class ActivityCategory(val key: String, val labelAr: String) {
    ALL("ALL", "الكل"),
    CREATE("CREATE", "إضافة"),
    UPDATE("UPDATE", "تعديل"),
    DELETE_ARCHIVE("DELETE_ARCHIVE", "حذف / إيقاف"),
    RESTORE("RESTORE", "تفعيل"),
    EVALUATION("EVALUATION", "تقييم"),
    INCENTIVE("INCENTIVE", "حافز"),
    PERMISSIONS("PERMISSIONS", "صلاحيات"),
    REPORT("REPORT", "تقرير"),
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val actionType: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val category: ActivityCategory
        get() = when (actionType) {
            "EMPLOYEE_CREATE", "DEPARTMENT_CREATE", "CRITERION_CREATE", "INITIAL_SEED" -> ActivityCategory.CREATE
            "EMPLOYEE_UPDATE", "EMPLOYEE_TRANSFER", "DEPARTMENT_UPDATE", "CRITERION_UPDATE", "POLICY_UPDATE" -> ActivityCategory.UPDATE
            "EMPLOYEE_SUSPEND", "DEPARTMENT_ARCHIVE", "CRITERION_ARCHIVE", "USER_SUSPEND" -> ActivityCategory.DELETE_ARCHIVE
            "EMPLOYEE_REACTIVATE", "DEPARTMENT_RESTORE", "CRITERION_RESTORE", "USER_ACTIVATE" -> ActivityCategory.RESTORE
            "EVALUATION_CREATE", "EVALUATION_EDIT" -> ActivityCategory.EVALUATION
            "INCENTIVE_NOMINATE", "INCENTIVE_APPROVE", "INCENTIVE_REJECT", "INCENTIVE_NOTE" -> ActivityCategory.INCENTIVE
            "USER_ROLE_UPDATE", "ADMIN_BOOTSTRAP" -> ActivityCategory.PERMISSIONS
            "REPORT_ARCHIVE" -> ActivityCategory.REPORT
            else -> when {
                actionType.contains("CREATE", true) -> ActivityCategory.CREATE
                actionType.contains("DELETE", true) || actionType.contains("SUSPEND", true) || actionType.contains("ARCHIVE", true) -> ActivityCategory.DELETE_ARCHIVE
                actionType.contains("RESTORE", true) || actionType.contains("REACTIVATE", true) -> ActivityCategory.RESTORE
                actionType.contains("EVAL", true) -> ActivityCategory.EVALUATION
                actionType.contains("INCENTIVE", true) -> ActivityCategory.INCENTIVE
                actionType.contains("REPORT", true) -> ActivityCategory.REPORT
                actionType.contains("USER", true) || actionType.contains("ADMIN", true) -> ActivityCategory.PERMISSIONS
                else -> ActivityCategory.UPDATE
            }
        }

    val actionLabelAr: String
        get() = when (actionType) {
            "EMPLOYEE_CREATE" -> "إضافة موظف"
            "EMPLOYEE_UPDATE" -> "تعديل موظف"
            "EMPLOYEE_TRANSFER" -> "نقل موظف"
            "EMPLOYEE_SUSPEND" -> "إيقاف موظف"
            "EMPLOYEE_REACTIVATE" -> "إعادة تفعيل موظف"
            "DEPARTMENT_CREATE" -> "إضافة قسم"
            "DEPARTMENT_UPDATE" -> "تعديل قسم"
            "DEPARTMENT_ARCHIVE" -> "إيقاف / أرشفة قسم"
            "DEPARTMENT_RESTORE" -> "إعادة تفعيل قسم"
            "EVALUATION_CREATE" -> "إضافة تقييم يومي"
            "EVALUATION_EDIT" -> "تعديل تقييم يومي"
            "INCENTIVE_NOMINATE" -> "ترشيح لحافز"
            "INCENTIVE_APPROVE" -> "اعتماد حافز"
            "INCENTIVE_REJECT" -> "رفض حافز"
            "INCENTIVE_NOTE" -> "ملاحظة على حافز"
            "USER_ROLE_UPDATE" -> "تعديل صلاحيات حساب"
            "USER_SUSPEND" -> "إيقاف حساب مستخدم"
            "USER_ACTIVATE" -> "تفعيل حساب مستخدم"
            "ADMIN_BOOTSTRAP" -> "تهيئة مدير النظام"
            "CRITERION_CREATE" -> "إضافة معيار تقييم"
            "CRITERION_UPDATE" -> "تعديل معيار تقييم"
            "CRITERION_ARCHIVE" -> "تعطيل معيار تقييم"
            "CRITERION_RESTORE" -> "إعادة تفعيل معيار"
            "CRITERION_SAVE" -> "حفظ معيار تقييم"
            "POLICY_UPDATE" -> "تعديل السياسات"
            "INITIAL_SEED" -> "تهيئة البيانات الأساسية"
            "REPORT_ARCHIVE" -> "حفظ تقرير سحابي"
            else -> actionType.ifBlank { "عملية نظام" }
        }

    val targetLabelAr: String
        get() = when (targetCollection) {
            "employees" -> "الموظفون"
            "departments" -> "الأقسام"
            "dailyEvaluations" -> "التقييمات اليومية"
            "incentives" -> "الحوافز"
            "users" -> "المستخدمون"
            "evaluationCriteria" -> "معايير التقييم"
            "settings" -> "السياسات والإعدادات"
            "savedReports" -> "التقارير المحفوظة"
            else -> targetCollection.ifBlank { "النظام" }
        }
}

@Keep
@IgnoreExtraProperties
data class AppPolicy(
    @DocumentId val id: String = "",
    val excellentMinPercent: Double = 90.0,
    val veryGoodMinPercent: Double = 80.0,
    val goodMinPercent: Double = 70.0,
    val needsImprovementBelow: Double = 60.0,
    val incentiveMinMonthlyAvg: Double = 85.0,
    val incentiveMinEvalDays: Long = 20L,
    val defaultRewardAmount: Double = 500.0,
    val allowSupervisorSameDayEdit: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun gradeLabel(percent: Double): String = when {
        percent >= excellentMinPercent -> "ممتاز"
        percent >= veryGoodMinPercent -> "جيد جداً"
        percent >= goodMinPercent -> "جيد"
        percent >= needsImprovementBelow -> "مقبول"
        else -> "يحتاج تحسين"
    }
}

enum class SyncState(val labelAr: String) {
    SYNCING("جاري المزامنة"),
    SYNCED("متزامن سحابياً"),
    OFFLINE_CACHE("وضع محلي — بانتظار الاتصال"),
    ERROR("تعذرت المزامنة"),
}

@Keep
@IgnoreExtraProperties
data class SavedReport(
    @DocumentId val id: String = "",
    val monthKey: String = "",
    val title: String = "",
    val scopeLabel: String = "",
    val totalEmployees: Long = 0L,
    val totalEvaluations: Long = 0L,
    val averagePercent: Double = 0.0,
    val topDepartmentName: String = "",
    val topEmployeeName: String = "",
    val summaryText: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val createdByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// Initial real departments and evaluation criteria requested by Al-Mathaq Al-Yemeni
data class SeedDepartment(
    val docId: String,
    val name: String,
    val supervisorKey: String,
    val supervisorName: String,
    val sortOrder: Long,
)

val INITIAL_DEPARTMENTS = listOf(
    // هيثم جياش
    SeedDepartment("dept_broasted_pizza", "البروستد والبيتزا", "sup_haytham_jiyash", "هيثم جياش", 1),
    SeedDepartment("dept_rice_assembly", "تجميع الأرز", "sup_haytham_jiyash", "هيثم جياش", 2),
    SeedDepartment("dept_madghout_grill", "المضغوط والشواية", "sup_haytham_jiyash", "هيثم جياش", 3),
    SeedDepartment("dept_charcoal_madhbi", "الفحم والمضبي", "sup_haytham_jiyash", "هيثم جياش", 4),
    // أكرم الجرادي
    SeedDepartment("dept_takeaway", "السفري", "sup_akram_aljaradi", "أكرم الجرادي", 5),
    SeedDepartment("dept_juices", "العصائر", "sup_akram_aljaradi", "أكرم الجرادي", 6),
    SeedDepartment("dept_fuel_supplies", "المحروقات", "sup_akram_aljaradi", "أكرم الجرادي", 7),
    // هيثم عيسى
    SeedDepartment("dept_central_kitchen", "المطبخ المركزي", "sup_haytham_issa", "هيثم عيسى", 8),
    SeedDepartment("dept_bread_oven", "فرن الخبز", "sup_haytham_issa", "هيثم عيسى", 9),
    SeedDepartment("dept_staff_meals", "تغذية الموظفين", "sup_haytham_issa", "هيثم عيسى", 10),
    SeedDepartment("dept_butchery_meat", "اللحوم", "sup_haytham_issa", "هيثم عيسى", 11),
    SeedDepartment("dept_dishwashing", "مغسلة الصحون", "sup_haytham_issa", "هيثم عيسى", 12),
    // حسام المحيا
    SeedDepartment("dept_hot_local", "تجميع حار محلي", "sup_hussam_almahya", "حسام المحيا", 13),
    SeedDepartment("dept_cold_local", "تجميع بارد محلي", "sup_hussam_almahya", "حسام المحيا", 14),
    SeedDepartment("dept_family_assembly", "تجميع العوائل", "sup_hussam_almahya", "حسام المحيا", 15),
    SeedDepartment("dept_desserts", "الحلويات", "sup_hussam_almahya", "حسام المحيا", 16),
)

data class SeedCriterion(
    val docId: String,
    val orderIndex: Long,
    val title: String,
    val description: String,
)

val INITIAL_CRITERIA = listOf(
    SeedCriterion("crit_01", 1, "الالتزام بالدوام والانضباط", "الحضور في الموعد المحدد والالتزام بأنظمة العمل والزي الرسمي."),
    SeedCriterion("crit_02", 2, "جودة المنتج", "إخراج الأصناف بمستوى الجودة والطعم والشكل المعتمد في المذاق اليمني."),
    SeedCriterion("crit_03", 3, "الالتزام بالوصفة والمقادير", "تنفيذ خطوات التحضير والأوزان والمقادير المعتمدة بدقة."),
    SeedCriterion("crit_04", 4, "سرعة الإنجاز والالتزام بالوقت", "إنجاز الطلبات والمهام اليومية ضمن الزمن القياسي دون تأخير."),
    SeedCriterion("crit_05", 5, "النظافة والترتيب", "الحفاظ على نظافة موقع العمل والأدوات والالتزام باشتراطات السلامة الغذائية."),
    SeedCriterion("crit_06", 6, "المحافظة على المواد وتقليل الهدر", "ترشيد استخدام المواد الخام ومنع الفاقد والتالف أثناء الإنتاج."),
    SeedCriterion("crit_07", 7, "تنفيذ تعليمات المشرف", "الاستجابة السريعة والدقيقة لتوجيهات المشرف المباشر."),
    SeedCriterion("crit_08", 8, "تحمل المسؤولية", "الحرص على إتمام المهام بأمانة وجدية وتحمل مسؤولية النتائج."),
    SeedCriterion("crit_09", 9, "التعاون مع الزملاء", "العمل بروح الفريق ومساعدة الزملاء في أوقات الذروة."),
    SeedCriterion("crit_10", 10, "المبادرة والاهتمام بالعمل", "إظهار الاهتمام بالتفاصيل واقتراح التحسينات والمبادرة الإيجابية."),
)

// Analytics Derived Models
data class EmployeeReport(
    val employee: Employee,
    val todayScorePercent: Double?,
    val weeklyAvgPercent: Double?,
    val monthlyAvgPercent: Double?,
    val monthlyAvgOutOfTen: Double?,
    val evaluatedDaysCount: Int,
    val totalEvaluationsCount: Int,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val recentNotes: List<String>,
    val trendDelta: Double, // difference between latest and previous evaluation
    val evaluations: List<DailyEvaluation>,
)

data class DepartmentReport(
    val department: Department,
    val employeeCount: Int,
    val evaluatedTodayCount: Int,
    val completionPercent: Double,
    val averagePercent: Double,
    val needsImprovement: Boolean,
    val rank: Int = 0,
)

data class SupervisorReport(
    val supervisorId: String,
    val supervisorName: String,
    val departmentCount: Int,
    val employeeCount: Int,
    val evaluationsTodayCount: Int,
    val totalEvaluationsCount: Int,
    val compliancePercent: Double,
    val averageEmployeePercent: Double,
)
