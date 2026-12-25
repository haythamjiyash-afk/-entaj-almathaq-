package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountStatus
import com.example.data.ActivityCategory
import com.example.data.AppPolicy
import com.example.data.AuditLog
import com.example.data.CriterionStatus
import com.example.data.DateUtils
import com.example.data.INITIAL_CRITERIA
import com.example.data.INITIAL_DEPARTMENTS
import com.example.data.IncentiveStatus
import com.example.data.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionLogicTest {

    @Test
    fun `app metadata and firestore database id are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue("app_name should not be blank", appName.isNotBlank())
        assertTrue("firestore_database_id should not be blank", dbId.isNotBlank())
        assertFalse("Must use named Firestore database ID", dbId == "(default)")
    }

    @Test
    fun `strict four role taxonomy parses accurately`() {
        assertEquals(4, UserRole.entries.size)
        assertEquals(UserRole.ADMIN, UserRole.fromKey("admin"))
        assertEquals(UserRole.PRODUCTION_MANAGER, UserRole.fromKey("production_manager"))
        assertEquals(UserRole.SUPERVISOR, UserRole.fromKey("supervisor"))
        assertEquals(UserRole.HR, UserRole.fromKey("hr"))
        assertEquals(UserRole.SUPERVISOR, UserRole.fromKey("unknown_role"))
    }

    @Test
    fun `account, criterion, and incentive statuses parse safely`() {
        assertEquals(AccountStatus.PENDING, AccountStatus.fromKey("PENDING"))
        assertEquals(AccountStatus.ACTIVE, AccountStatus.fromKey("ACTIVE"))
        assertEquals(AccountStatus.SUSPENDED, AccountStatus.fromKey("SUSPENDED"))
        assertEquals(AccountStatus.PENDING, AccountStatus.fromKey("INVALID"))

        assertEquals(CriterionStatus.PASS, CriterionStatus.fromKey("PASS"))
        assertEquals(CriterionStatus.FAIL, CriterionStatus.fromKey("FAIL"))
        assertEquals(CriterionStatus.NA, CriterionStatus.fromKey("NA"))

        assertEquals(IncentiveStatus.NOMINATED, IncentiveStatus.fromKey("NOMINATED"))
        assertEquals(IncentiveStatus.UNDER_REVIEW, IncentiveStatus.fromKey("UNDER_REVIEW"))
        assertEquals(IncentiveStatus.APPROVED, IncentiveStatus.fromKey("APPROVED"))
        assertEquals(IncentiveStatus.REJECTED, IncentiveStatus.fromKey("REJECTED"))
    }

    @Test
    fun `activity log maps all action types to Arabic labels and categories`() {
        val cases = listOf(
            Triple("EMPLOYEE_CREATE", ActivityCategory.CREATE, "إضافة موظف"),
            Triple("EMPLOYEE_UPDATE", ActivityCategory.UPDATE, "تعديل موظف"),
            Triple("EMPLOYEE_SUSPEND", ActivityCategory.DELETE_ARCHIVE, "إيقاف موظف"),
            Triple("EMPLOYEE_REACTIVATE", ActivityCategory.RESTORE, "إعادة تفعيل موظف"),
            Triple("DEPARTMENT_CREATE", ActivityCategory.CREATE, "إضافة قسم"),
            Triple("DEPARTMENT_ARCHIVE", ActivityCategory.DELETE_ARCHIVE, "إيقاف / أرشفة قسم"),
            Triple("DEPARTMENT_RESTORE", ActivityCategory.RESTORE, "إعادة تفعيل قسم"),
            Triple("CRITERION_CREATE", ActivityCategory.CREATE, "إضافة معيار تقييم"),
            Triple("CRITERION_ARCHIVE", ActivityCategory.DELETE_ARCHIVE, "تعطيل معيار تقييم"),
            Triple("EVALUATION_CREATE", ActivityCategory.EVALUATION, "إضافة تقييم يومي"),
            Triple("EVALUATION_EDIT", ActivityCategory.EVALUATION, "تعديل تقييم يومي"),
            Triple("INCENTIVE_NOMINATE", ActivityCategory.INCENTIVE, "ترشيح لحافز"),
            Triple("INCENTIVE_APPROVE", ActivityCategory.INCENTIVE, "اعتماد حافز"),
            Triple("USER_SUSPEND", ActivityCategory.DELETE_ARCHIVE, "إيقاف حساب مستخدم"),
            Triple("USER_ACTIVATE", ActivityCategory.RESTORE, "تفعيل حساب مستخدم"),
            Triple("USER_ROLE_UPDATE", ActivityCategory.PERMISSIONS, "تعديل صلاحيات حساب"),
            Triple("REPORT_ARCHIVE", ActivityCategory.REPORT, "حفظ تقرير سحابي"),
        )
        cases.forEach { (action, expectedCategory, expectedLabel) ->
            val log = AuditLog(
                actorUid = "uid_test",
                actorName = "مستخدم",
                actorRole = "مدير النظام",
                actionType = action,
                targetCollection = "employees",
                targetId = "emp_1",
                summary = "عملية اختبار",
            )
            assertEquals("Category mismatch for $action", expectedCategory, log.category)
            assertEquals("Label mismatch for $action", expectedLabel, log.actionLabelAr)
            assertEquals("الموظفون", log.targetLabelAr)
        }
    }

    @Test
    fun `policy grade labels evaluate thresholds correctly`() {
        val policy = AppPolicy()
        assertEquals("ممتاز", policy.gradeLabel(95.0))
        assertEquals("ممتاز", policy.gradeLabel(90.0))
        assertEquals("جيد جداً", policy.gradeLabel(85.0))
        assertEquals("جيد", policy.gradeLabel(75.0))
        assertEquals("مقبول", policy.gradeLabel(62.0))
        assertEquals("يحتاج تحسين", policy.gradeLabel(59.9))
    }

    @Test
    fun `date and id helpers produce valid normalized values`() {
        assertEquals("2026-12", DateUtils.monthKeyOf("2026-12-25"))
        assertTrue(DateUtils.weekKeyOf("2026-12-25").startsWith("2026-W"))
        assertEquals("88%", DateUtils.formatScorePercent(88.4))
        assertEquals("8.5 / 10", DateUtils.formatScoreOutOfTen(8.5))
        assertEquals("emp_101abc", DateUtils.buildSafeId("emp", "101/a b@c"))
        assertEquals("الآن", DateUtils.formatTimestamp(null))
    }

    @Test
    fun `initial structure has 16 unique departments across 4 supervisors and 10 criteria`() {
        assertEquals(16, INITIAL_DEPARTMENTS.size)
        assertEquals(16, INITIAL_DEPARTMENTS.map { it.docId }.distinct().size)
        assertEquals(4, INITIAL_DEPARTMENTS.map { it.supervisorKey }.distinct().size)
        assertEquals(10, INITIAL_CRITERIA.size)
        assertEquals(10, INITIAL_CRITERIA.map { it.docId }.distinct().size)
    }
}
