package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CriterionStatus
import com.example.data.DateUtils
import com.example.data.DepartmentReport
import com.example.data.EmployeeReport
import com.example.data.SupervisorReport
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScoreBadge
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusPass
import com.example.ui.theme.YemeniCrimson
import com.example.ui.viewmodel.DashboardData
import java.util.Locale

@Composable
fun ReportsScreen(
    data: DashboardData,
    initialTab: Int? = null,
    onConsumeInitialTab: () -> Unit = {},
    onSaveReport: (
        monthKey: String,
        title: String,
        scopeLabel: String,
        totalEmployees: Int,
        totalEvaluations: Int,
        averagePercent: Double,
        topDepartmentName: String,
        topEmployeeName: String,
        summaryText: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val canArchiveReports = data.currentUser.roleEnum != UserRole.SUPERVISOR
    var selectedTab by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(initialTab, canArchiveReports) {
        if (initialTab != null) {
            selectedTab = if (initialTab == 3 && !canArchiveReports) 0 else initialTab.coerceIn(0, 3)
            onConsumeInitialTab()
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var showArchiveDialog by remember { mutableStateOf(false) }

    val availableMonths = remember(data.evaluations, data.currentMonth) {
        (data.evaluations.map { it.monthKey } + data.currentMonth)
            .filter { it.isNotBlank() }
            .distinct()
            .sortedDescending()
    }
    var selectedMonth by remember(data.currentMonth) { mutableStateOf(data.currentMonth) }

    val monthEvaluations = remember(data.evaluations, selectedMonth) {
        data.evaluations.filter { it.monthKey == selectedMonth }
    }

    val employeeReports = remember(data.employees, data.evaluations, selectedMonth, data.todayDate) {
        val today = data.todayDate
        val week = DateUtils.weekKeyOf(today)
        data.employees.map { emp ->
            val empEvals = data.evaluations.filter { it.employeeId == emp.id }.sortedByDescending { it.evaluationDate }
            val monthEvals = empEvals.filter { it.monthKey == selectedMonth }
            val todayEval = empEvals.firstOrNull { it.evaluationDate == today }
            val weekEvals = empEvals.filter { it.weekKey == week }

            val passCounts = mutableMapOf<String, Int>()
            val failCounts = mutableMapOf<String, Int>()
            monthEvals.forEach { ev ->
                ev.criterionResults.forEach { cr ->
                    when (cr.statusEnum) {
                        CriterionStatus.PASS -> passCounts[cr.criterionTitle] = (passCounts[cr.criterionTitle] ?: 0) + 1
                        CriterionStatus.FAIL -> failCounts[cr.criterionTitle] = (failCounts[cr.criterionTitle] ?: 0) + 1
                        CriterionStatus.NA -> Unit
                    }
                }
            }
            val monthAvg = monthEvals.takeIf { it.isNotEmpty() }?.map { it.percentageScore }?.average()
            val delta = if (monthEvals.size >= 2) monthEvals[0].percentageScore - monthEvals[1].percentageScore else 0.0
            EmployeeReport(
                employee = emp,
                todayScorePercent = todayEval?.percentageScore,
                weeklyAvgPercent = weekEvals.takeIf { it.isNotEmpty() }?.map { it.percentageScore }?.average(),
                monthlyAvgPercent = monthAvg,
                monthlyAvgOutOfTen = monthAvg?.div(10.0),
                evaluatedDaysCount = monthEvals.map { it.evaluationDate }.distinct().size,
                totalEvaluationsCount = monthEvals.size,
                strengths = passCounts.entries.sortedByDescending { it.value }.take(3).map { it.key },
                weaknesses = failCounts.entries.sortedByDescending { it.value }.take(3).map { it.key },
                recentNotes = monthEvals.mapNotNull { ev -> ev.generalNotes.takeIf { it.isNotBlank() }?.let { "${ev.evaluationDate}: $it" } }.take(3),
                trendDelta = delta,
                evaluations = monthEvals,
            )
        }.sortedByDescending { it.monthlyAvgPercent ?: -1.0 }
    }

    val departmentReports = remember(data.departments, data.employees, monthEvaluations, data.todayDate, data.policy) {
        data.departments.filter { it.active }.map { dept ->
            val deptEmps = data.employees.filter { it.departmentId == dept.id && it.active }
            val deptEmpIds = deptEmps.map { it.id }.toSet()
            val todayDone = monthEvaluations.count { it.evaluationDate == data.todayDate && it.employeeId in deptEmpIds }
            val dEvals = monthEvaluations.filter { it.departmentId == dept.id }
            val avg = if (dEvals.isEmpty()) 0.0 else dEvals.map { it.percentageScore }.average()
            val comp = if (deptEmps.isEmpty()) 0.0 else (todayDone.toDouble() / deptEmps.size) * 100.0
            DepartmentReport(
                department = dept,
                employeeCount = deptEmps.size,
                evaluatedTodayCount = todayDone,
                completionPercent = comp,
                averagePercent = avg,
                needsImprovement = dEvals.isNotEmpty() && avg < data.policy.goodMinPercent,
            )
        }.sortedByDescending { it.averagePercent }.mapIndexed { idx, r -> r.copy(rank = idx + 1) }
    }

    val supervisorReports = remember(data.departments, data.employees, monthEvaluations, data.todayDate) {
        data.departments.filter { it.active }.groupBy { it.supervisorId.ifBlank { it.supervisorName } }.map { (supId, supDepts) ->
            val supDeptIds = supDepts.map { it.id }.toSet()
            val supEmps = data.employees.filter { it.active && it.departmentId in supDeptIds }
            val supEmpIds = supEmps.map { it.id }.toSet()
            val doneToday = monthEvaluations.count { it.evaluationDate == data.todayDate && it.employeeId in supEmpIds }
            val sEvals = monthEvaluations.filter { it.departmentId in supDeptIds }
            val avg = if (sEvals.isEmpty()) 0.0 else sEvals.map { it.percentageScore }.average()
            val comp = if (supEmps.isEmpty()) 0.0 else (doneToday.toDouble() / supEmps.size) * 100.0
            SupervisorReport(
                supervisorId = supId,
                supervisorName = supDepts.first().supervisorName,
                departmentCount = supDepts.size,
                employeeCount = supEmps.size,
                evaluationsTodayCount = doneToday,
                totalEvaluationsCount = sEvals.size,
                compliancePercent = comp,
                averageEmployeePercent = avg,
            )
        }.sortedByDescending { it.compliancePercent }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = YemeniCrimson,
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الموظفون", maxLines = 1) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الأقسام", maxLines = 1) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("المشرفون", maxLines = 1) })
            if (canArchiveReports) {
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("المحفوظة (${data.savedReports.size})", maxLines = 1) })
            }
        }

        if (selectedTab != 3) {
            // Month filter strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                availableMonths.forEach { m ->
                    FilterChip(
                        selected = selectedMonth == m,
                        onClick = { selectedMonth = m },
                        label = { Text(m, maxLines = 1) },
                    )
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("بحث في التقارير بالاسم أو القسم أو المشرف...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("reports_search_input"),
            )

            // Export + Cloud Archive Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canArchiveReports) {
                    Button(
                        onClick = { showArchiveDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("archive_report_button"),
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ سحابياً", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("الرقم,الاسم,القسم,المشرف,اليومي%,الأسبوعي%,الشهري%,أيام التقييم,التقدير")
                            employeeReports.forEach { r ->
                                val monthAvg = r.monthlyAvgPercent ?: 0.0
                                appendLine(
                                    "${r.employee.employeeNumber},${r.employee.name},${r.employee.departmentName},${r.employee.supervisorName}," +
                                        "${r.todayScorePercent?.let { String.format(Locale.US, "%.1f", it) } ?: "-"}," +
                                        "${r.weeklyAvgPercent?.let { String.format(Locale.US, "%.1f", it) } ?: "-"}," +
                                        "${String.format(Locale.US, "%.1f", monthAvg)}," +
                                        "${r.evaluatedDaysCount},${data.policy.gradeLabel(monthAvg)}"
                                )
                            }
                        }
                        DateUtils.shareCsvReport(context, "تقرير إنتاج المذاق - $selectedMonth", csv)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_report_button"),
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة وتصدير التقرير", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير CSV", maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> {
                val filtered = employeeReports.filter { r ->
                    searchQuery.isBlank() ||
                        r.employee.name.contains(searchQuery, ignoreCase = true) ||
                        r.employee.employeeNumber.contains(searchQuery, ignoreCase = true) ||
                        r.employee.departmentName.contains(searchQuery, ignoreCase = true) ||
                        r.employee.supervisorName.contains(searchQuery, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(Icons.Default.Groups, "لا توجد بيانات مطابقة", "أضف موظفين وأنجز تقييماتهم لشهر $selectedMonth أو عدّل عبارة البحث.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.employee.id }) { report ->
                            val monthAvg = report.monthlyAvgPercent ?: 0.0
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(report.employee.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                "#${report.employee.employeeNumber} • ${report.employee.departmentName} • ${report.employee.supervisorName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        ScoreBadge(percent = monthAvg)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        MetricMiniPill("اليومي", report.todayScorePercent?.let { DateUtils.formatScorePercent(it) } ?: "-", Modifier.weight(1f))
                                        MetricMiniPill("الأسبوعي", report.weeklyAvgPercent?.let { DateUtils.formatScorePercent(it) } ?: "-", Modifier.weight(1f))
                                        MetricMiniPill("أيام التقييم", "${report.evaluatedDaysCount}", Modifier.weight(1f))
                                        MetricMiniPill("التقدير", if (report.monthlyAvgPercent != null) data.policy.gradeLabel(monthAvg) else "-", Modifier.weight(1f))
                                    }
                                    if (report.trendDelta != 0.0) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (report.trendDelta > 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                                contentDescription = null,
                                                tint = if (report.trendDelta > 0) StatusPass else StatusFail,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (report.trendDelta > 0) "تحسّن الأداء بمقدار +${String.format(Locale.US, "%.0f%%", report.trendDelta)}"
                                                else "تراجع الأداء بمقدار ${String.format(Locale.US, "%.0f%%", report.trendDelta)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (report.trendDelta > 0) StatusPass else StatusFail,
                                            )
                                        }
                                    }
                                    if (report.strengths.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "نقاط القوة: ${report.strengths.joinToString(" • ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusPass,
                                        )
                                    }
                                    if (report.weaknesses.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "نقاط تحتاج تطوير: ${report.weaknesses.joinToString(" • ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusFail,
                                        )
                                    }
                                    if (report.recentNotes.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "آخر ملاحظة: ${report.recentNotes.first()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                val filtered = departmentReports.filter { r ->
                    searchQuery.isBlank() ||
                        r.department.name.contains(searchQuery, ignoreCase = true) ||
                        r.department.supervisorName.contains(searchQuery, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(Icons.Default.Apartment, "لا توجد أقسام مطابقة", "عدّل البحث أو هيّئ الأقسام من لوحة التحكم.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.department.id }) { report ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (report.needsImprovement) StatusFail.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("#${report.rank}  ${report.department.name}", style = MaterialTheme.typography.titleMedium)
                                            Text("المشرف: ${report.department.supervisorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        ScoreBadge(percent = report.averagePercent)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MetricMiniPill("الموظفون", "${report.employeeCount}", Modifier.weight(1f))
                                        MetricMiniPill("مقيّم اليوم", "${report.evaluatedTodayCount}", Modifier.weight(1f))
                                        MetricMiniPill("الاكتمال", DateUtils.formatScorePercent(report.completionPercent), Modifier.weight(1f))
                                    }
                                    if (report.needsImprovement) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(shape = RoundedCornerShape(8.dp), color = StatusFailBg) {
                                            Text(
                                                "يحتاج هذا القسم إلى خطة تحسين ومتابعة إضافية",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusFail,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { (report.averagePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                        color = if (report.needsImprovement) StatusFail else if (report.averagePercent >= 80) StatusPass else GoldenAmber,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val filtered = supervisorReports.filter { s ->
                    searchQuery.isBlank() || s.supervisorName.contains(searchQuery, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(Icons.Default.SupervisorAccount, "لا توجد بيانات مشرفين مطابقة", "سيتم تجميع أداء المشرفين تلقائياً من أقسامهم.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.supervisorId }) { sup ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sup.supervisorName, style = MaterialTheme.typography.titleMedium)
                                            Text("${sup.departmentCount} أقسام • ${sup.employeeCount} موظف", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        ScoreBadge(percent = sup.compliancePercent)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MetricMiniPill("إنجاز اليوم", "${sup.evaluationsTodayCount}/${sup.employeeCount}", Modifier.weight(1f))
                                        MetricMiniPill("تقييمات الشهر", "${sup.totalEvaluationsCount}", Modifier.weight(1f))
                                        MetricMiniPill("متوسط فريقه", DateUtils.formatScorePercent(sup.averageEmployeePercent), Modifier.weight(1f))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text("نسبة الالتزام بالتقييم اليومي:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (sup.compliancePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                        color = if (sup.compliancePercent >= 80) StatusPass else GoldenAmber,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (data.savedReports.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.HistoryEdu,
                            title = "لا توجد تقارير محفوظة سحابياً",
                            message = "اضغط على (حفظ سحابياً) من تبويبات التقارير لأرشفة نسخة معتمدة ومشاركتها عبر جميع الأجهزة.",
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(data.savedReports, key = { it.id }) { saved ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(saved.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${saved.monthKey} • ${saved.scopeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        ScoreBadge(percent = saved.averagePercent)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MetricMiniPill("الموظفون", "${saved.totalEmployees}", Modifier.weight(1f))
                                        MetricMiniPill("التقييمات", "${saved.totalEvaluations}", Modifier.weight(1f))
                                    }
                                    if (saved.topDepartmentName.isNotBlank()) {
                                        Text("أفضل قسم: ${saved.topDepartmentName}", style = MaterialTheme.typography.labelSmall, color = StatusPass)
                                    }
                                    if (saved.topEmployeeName.isNotBlank()) {
                                        Text("الموظف المتميز: ${saved.topEmployeeName}", style = MaterialTheme.typography.labelSmall, color = StatusPass)
                                    }
                                    if (saved.summaryText.isNotBlank()) {
                                        Text(saved.summaryText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "أُرشف بواسطة: ${saved.createdByName} (${saved.createdByRole}) • ${DateUtils.formatTimestamp(saved.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showArchiveDialog) {
        val avg = if (monthEvaluations.isEmpty()) 0.0 else monthEvaluations.map { it.percentageScore }.average()
        val topDept = departmentReports.firstOrNull()?.department?.name.orEmpty()
        val topEmp = employeeReports.firstOrNull { it.monthlyAvgPercent != null }?.employee?.name.orEmpty()
        var title by remember { mutableStateOf("تقرير أداء إنتاج المذاق - $selectedMonth") }
        var notes by remember { mutableStateOf("نسخة سحابية رسمية تشمل ${data.employees.size} موظفاً و${monthEvaluations.size} تقييماً لشهر $selectedMonth.") }
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("حفظ نسخة التقرير سحابياً") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "ستُحفظ هذه اللقطة في قاعدة البيانات السحابية كأرشيف رسمي غير قابل للتعديل أو الحذف ويظهر فورياً لجميع المستخدمين المصرح لهم.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان التقرير") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملخص التقرير") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveReport(
                            selectedMonth,
                            title,
                            "كل الأقسام",
                            data.employees.size,
                            monthEvaluations.size,
                            avg,
                            topDept,
                            topEmp,
                            notes,
                        )
                        showArchiveDialog = false
                        selectedTab = 3
                    },
                    enabled = title.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                ) { Text("حفظ ومزامنة") }
            },
            dismissButton = { TextButton(onClick = { showArchiveDialog = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun MetricMiniPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
