package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CriterionResult
import com.example.data.CriterionStatus
import com.example.data.DailyEvaluation
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScoreBadge
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusNa
import com.example.ui.theme.StatusNaBg
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.YemeniCrimson
import com.example.ui.viewmodel.DashboardData

@Composable
fun EvaluationsScreen(
    data: DashboardData,
    isBusy: Boolean,
    initialEmployee: Employee?,
    onConsumeInitialEmployee: () -> Unit,
    onSubmitEvaluation: (Employee, String, List<CriterionResult>, String, () -> Unit) -> Unit,
    onUpdateEvaluation: (DailyEvaluation, List<CriterionResult>, String, String, () -> Unit) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMonthFilter by remember { mutableStateOf<String?>(null) }
    var activeEmployee by remember { mutableStateOf<Employee?>(null) }
    var editingEvaluation by remember { mutableStateOf<DailyEvaluation?>(null) }

    val evalMonths = remember(data.evaluations, data.currentMonth) {
        (data.evaluations.map { it.monthKey } + data.currentMonth).filter { it.isNotBlank() }.distinct().sortedDescending()
    }

    LaunchedEffect(initialEmployee) {
        if (initialEmployee != null) {
            val existingToday = data.evaluations.firstOrNull {
                it.employeeId == initialEmployee.id && it.evaluationDate == data.todayDate
            }
            if (existingToday == null) {
                activeEmployee = initialEmployee
                editingEvaluation = null
            } else {
                editingEvaluation = existingToday
                activeEmployee = initialEmployee
            }
            onConsumeInitialEmployee()
        }
    }

    val canCreateEval = data.currentUser.roleEnum == UserRole.SUPERVISOR || data.currentUser.roleEnum == UserRole.ADMIN
    val canEditEval = data.currentUser.roleEnum == UserRole.ADMIN ||
        data.currentUser.roleEnum == UserRole.PRODUCTION_MANAGER ||
        (data.currentUser.roleEnum == UserRole.SUPERVISOR && data.policy.allowSupervisorSameDayEdit)

    if (activeEmployee != null || editingEvaluation != null) {
        DailyEvaluationForm(
            data = data,
            employee = activeEmployee,
            existingEvaluation = editingEvaluation,
            isBusy = isBusy,
            canEdit = canEditEval,
            onBack = {
                activeEmployee = null
                editingEvaluation = null
            },
            onSaveNew = { emp, results, notes ->
                onSubmitEvaluation(emp, data.todayDate, results, notes) {
                    activeEmployee = null
                    editingEvaluation = null
                }
            },
            onSaveEdit = { eval, results, notes, reason ->
                onUpdateEvaluation(eval, results, notes, reason) {
                    activeEmployee = null
                    editingEvaluation = null
                }
            },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = YemeniCrimson,
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("تقييم اليوم (${data.todayDate})", maxLines = 1) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("السجل (${data.evaluations.size})", maxLines = 1) },
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("بحث باسم الموظف أو الرقم أو القسم أو التاريخ...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("evaluations_search_input"),
        )

        if (selectedTab == 0) {
            val activeEmps = data.employees.filter { it.active }.filter { emp ->
                searchQuery.isBlank() ||
                    emp.name.contains(searchQuery, ignoreCase = true) ||
                    emp.employeeNumber.contains(searchQuery, ignoreCase = true) ||
                    emp.departmentName.contains(searchQuery, ignoreCase = true)
            }
            if (activeEmps.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = "لا يوجد موظفون مطابقون",
                        message = "عدّل عبارة البحث أو تواصل مع مدير النظام لإضافة الموظفين.",
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(activeEmps, key = { it.id }) { emp ->
                        val todayEval = data.evaluations.firstOrNull {
                            it.employeeId == emp.id && it.evaluationDate == data.todayDate
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (todayEval != null) StatusPassBg else GoldenAmberContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (todayEval != null) Icons.Default.CheckCircle else Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = if (todayEval != null) StatusPass else GoldenAmberDark,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(emp.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "#${emp.employeeNumber} • ${emp.departmentName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (todayEval != null) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        ScoreBadge(percent = todayEval.percentageScore)
                                        if (canEditEval) {
                                            Spacer(Modifier.height(4.dp))
                                            Surface(
                                                onClick = {
                                                    activeEmployee = emp
                                                    editingEvaluation = todayEval
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                            ) {
                                                Text(
                                                    text = "مراجعة/تعديل",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                } else if (canCreateEval) {
                                    Button(
                                        onClick = {
                                            activeEmployee = emp
                                            editingEvaluation = null
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                                        modifier = Modifier.height(48.dp).testTag("eval_employee_${emp.id}"),
                                    ) {
                                        Text("تقييم", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatusNaBg,
                                    ) {
                                        Text(
                                            text = "لم يُقيّم",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusNa,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Historical Evaluations Log with month filter & search
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = selectedMonthFilter == null, onClick = { selectedMonthFilter = null }, label = { Text("كل الشهور") })
                evalMonths.forEach { m ->
                    FilterChip(selected = selectedMonthFilter == m, onClick = { selectedMonthFilter = m }, label = { Text(m) })
                }
            }
            val filteredEvals = data.evaluations.filter { ev ->
                (selectedMonthFilter == null || ev.monthKey == selectedMonthFilter) &&
                    (searchQuery.isBlank() ||
                        ev.employeeName.contains(searchQuery, ignoreCase = true) ||
                        ev.employeeNumber.contains(searchQuery, ignoreCase = true) ||
                        ev.departmentName.contains(searchQuery, ignoreCase = true) ||
                        ev.evaluationDate.contains(searchQuery, ignoreCase = true))
            }
            if (filteredEvals.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.History,
                        title = "لا توجد تقييمات مطابقة",
                        message = "ستظهر هنا جميع التقييمات اليومية المحفوظة سحابياً مرتبة من الأحدث للأقدم.",
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredEvals, key = { it.id }) { ev ->
                        Card(
                            onClick = {
                                activeEmployee = data.employees.firstOrNull { it.id == ev.employeeId }
                                editingEvaluation = ev
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.employeeName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "${ev.evaluationDate} • ${ev.departmentName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "المشرف: ${ev.supervisorName}" + if (ev.revisionCount > 0) " • معدّل (${ev.revisionCount})" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    ScoreBadge(percent = ev.percentageScore)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = DateUtils.formatScoreOutOfTen(ev.scoreOutOfTen),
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
}

@Composable
private fun DailyEvaluationForm(
    data: DashboardData,
    employee: Employee?,
    existingEvaluation: DailyEvaluation?,
    isBusy: Boolean,
    canEdit: Boolean,
    onBack: () -> Unit,
    onSaveNew: (Employee, List<CriterionResult>, String) -> Unit,
    onSaveEdit: (DailyEvaluation, List<CriterionResult>, String, String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val isEditMode = existingEvaluation != null
    val activeCriteria = remember(data.criteria) {
        data.criteria.filter { it.active }.sortedBy { it.orderIndex }
    }

    val statuses = remember(existingEvaluation?.id, activeCriteria) {
        mutableStateMapOf<String, CriterionStatus>().apply {
            if (existingEvaluation != null) {
                existingEvaluation.criterionResults.forEach { put(it.criterionId, it.statusEnum) }
            } else {
                activeCriteria.forEach { put(it.id, CriterionStatus.PASS) }
            }
        }
    }
    val reasons = remember(existingEvaluation?.id, activeCriteria) {
        mutableStateMapOf<String, String>().apply {
            if (existingEvaluation != null) {
                existingEvaluation.criterionResults.forEach { put(it.criterionId, it.reason) }
            } else {
                activeCriteria.forEach { put(it.id, "") }
            }
        }
    }
    var generalNotes by remember(existingEvaluation?.id) {
        mutableStateOf(existingEvaluation?.generalNotes.orEmpty())
    }
    var editReason by remember(existingEvaluation?.id) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val displayItems = remember(existingEvaluation, activeCriteria) {
        if (existingEvaluation != null) {
            existingEvaluation.criterionResults.map { it.criterionId to it.criterionTitle }
        } else {
            activeCriteria.map { it.id to it.title }
        }
    }

    val applicableCount = displayItems.count { (id, _) -> (statuses[id] ?: CriterionStatus.PASS) != CriterionStatus.NA }
    val earnedPoints = displayItems.sumOf { (id, _) ->
        when (statuses[id] ?: CriterionStatus.PASS) {
            CriterionStatus.PASS -> 10
            else -> 0
        }
    }
    val possiblePoints = applicableCount * 10
    val livePercent = if (possiblePoints > 0) (earnedPoints.toDouble() / possiblePoints) * 100.0 else 0.0
    val liveOutOfTen = livePercent / 10.0

    val empName = existingEvaluation?.employeeName ?: employee?.name.orEmpty()
    val deptName = existingEvaluation?.departmentName ?: employee?.departmentName.orEmpty()
    val evalDate = existingEvaluation?.evaluationDate ?: data.todayDate

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar with Live Score
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("eval_form_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditMode) "مراجعة تقييم: $empName" else "تقييم: $empName",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$deptName • $evalDate",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ScoreBadge(percent = livePercent)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "الدرجة: $earnedPoints / $possiblePoints",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${DateUtils.formatScoreOutOfTen(liveOutOfTen)} • ${data.policy.gradeLabel(livePercent)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = YemeniCrimson,
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (livePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = when {
                        livePercent >= 85 -> StatusPass
                        livePercent >= 65 -> GoldenAmber
                        else -> StatusFail
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
            }
        }

        if (displayItems.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.CheckCircle,
                    title = "لا توجد معايير تقييم مهيأة",
                    message = "اطلب من مدير النظام تهيئة المعايير العشرة من لوحة التحكم.",
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(displayItems.withIndex().toList(), key = { it.value.first }) { (idx, pair) ->
                val (critId, critTitle) = pair
                val currentStatus = statuses[critId] ?: CriterionStatus.PASS
                val currentReason = reasons[critId].orEmpty()
                val critDesc = activeCriteria.firstOrNull { it.id == critId }?.description.orEmpty()

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (currentStatus == CriterionStatus.FAIL) 1.5.dp else 1.dp,
                        color = when (currentStatus) {
                            CriterionStatus.FAIL -> StatusFail.copy(alpha = 0.6f)
                            CriterionStatus.NA -> StatusNa.copy(alpha = 0.4f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "${idx + 1}. $critTitle",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (critDesc.isNotBlank()) {
                            Text(
                                text = critDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CriterionToggleChip(
                                label = "صح (10)",
                                icon = Icons.Default.Check,
                                selected = currentStatus == CriterionStatus.PASS,
                                activeColor = StatusPass,
                                activeBg = StatusPassBg,
                                enabled = !isEditMode || canEdit,
                                onClick = {
                                    statuses[critId] = CriterionStatus.PASS
                                    validationError = null
                                },
                                modifier = Modifier.weight(1f),
                            )
                            CriterionToggleChip(
                                label = "خطأ (0)",
                                icon = Icons.Default.Close,
                                selected = currentStatus == CriterionStatus.FAIL,
                                activeColor = StatusFail,
                                activeBg = StatusFailBg,
                                enabled = !isEditMode || canEdit,
                                onClick = {
                                    statuses[critId] = CriterionStatus.FAIL
                                    validationError = null
                                },
                                modifier = Modifier.weight(1f),
                            )
                            CriterionToggleChip(
                                label = "لا ينطبق",
                                icon = Icons.Default.Block,
                                selected = currentStatus == CriterionStatus.NA,
                                activeColor = StatusNa,
                                activeBg = StatusNaBg,
                                enabled = !isEditMode || canEdit,
                                onClick = {
                                    statuses[critId] = CriterionStatus.NA
                                    validationError = null
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (currentStatus == CriterionStatus.FAIL || currentStatus == CriterionStatus.NA) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = currentReason,
                                onValueChange = {
                                    reasons[critId] = it
                                    validationError = null
                                },
                                enabled = !isEditMode || canEdit,
                                label = {
                                    Text(
                                        if (currentStatus == CriterionStatus.FAIL) "سبب اختيار خطأ (إلزامي) *"
                                        else "سبب الاستبعاد / لا ينطبق (إلزامي) *"
                                    )
                                },
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = generalNotes,
                    onValueChange = { generalNotes = it },
                    enabled = !isEditMode || canEdit,
                    label = { Text("ملاحظات المشرف العامة (اختياري)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (isEditMode && canEdit) {
                item {
                    OutlinedTextField(
                        value = editReason,
                        onValueChange = {
                            editReason = it
                            validationError = null
                        },
                        label = { Text("سبب تعديل التقييم السابق (إلزامي وموثّق في السجل) *") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (!validationError.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusFailBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusFail,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            if (!isEditMode || canEdit) {
                item {
                    Button(
                        onClick = {
                            val builtResults = displayItems.map { (id, title) ->
                                val st = statuses[id] ?: CriterionStatus.PASS
                                CriterionResult(
                                    criterionId = id,
                                    criterionTitle = title,
                                    status = st.key,
                                    pointsEarned = if (st == CriterionStatus.PASS) 10L else 0L,
                                    reason = reasons[id].orEmpty().trim(),
                                )
                            }
                            val missingFail = builtResults.firstOrNull {
                                it.statusEnum == CriterionStatus.FAIL && it.reason.length < 3
                            }
                            val missingNa = builtResults.firstOrNull {
                                it.statusEnum == CriterionStatus.NA && it.reason.length < 2
                            }
                            when {
                                builtResults.none { it.statusEnum != CriterionStatus.NA } ->
                                    validationError = "يجب أن يكون هناك معيار واحد على الأقل قابل للتقييم (غير «لا ينطبق»)."
                                missingFail != null -> validationError = "يرجى كتابة سبب اختيار (خطأ) لمعيار: ${missingFail.criterionTitle}"
                                missingNa != null -> validationError = "يرجى توضيح سبب (لا ينطبق) لمعيار: ${missingNa.criterionTitle}"
                                isEditMode && editReason.trim().length < 3 -> validationError = "يرجى كتابة سبب موثّق لتعديل التقييم (3 أحرف على الأقل)."
                                isEditMode && existingEvaluation != null -> onSaveEdit(existingEvaluation, builtResults, generalNotes, editReason)
                                employee != null -> onSaveNew(employee, builtResults, generalNotes)
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("submit_evaluation_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEditMode) "حفظ التعديل وتوثيق السبب" else "حفظ وإرسال التقييم اليومي",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CriterionToggleChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    activeBg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeBg,
            selectedLabelColor = activeColor,
            selectedLeadingIconColor = activeColor,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            selectedBorderColor = activeColor,
            selectedBorderWidth = 1.5.dp,
        ),
        modifier = modifier.height(48.dp),
    )
}
