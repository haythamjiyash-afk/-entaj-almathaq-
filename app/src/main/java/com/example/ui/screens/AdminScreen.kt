package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.AppPolicy
import com.example.data.DateUtils
import com.example.data.EvaluationCriterion
import com.example.data.UserAccount
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.YemeniCrimson
import com.example.ui.viewmodel.DashboardData

@Composable
fun AdminScreen(
    data: DashboardData,
    onUpdateUser: (UserAccount, UserRole, AccountStatus, List<String>) -> Unit,
    onSaveCriterion: (String?, Long, String, String, Boolean) -> Unit,
    onSavePolicy: (AppPolicy) -> Unit,
) {
    val isAdmin = data.currentUser.roleEnum == UserRole.ADMIN
    var selectedTab by remember { mutableIntStateOf(if (isAdmin) 0 else 2) }
    var userSearch by remember { mutableStateOf("") }
    var criterionSearch by remember { mutableStateOf("") }
    var editingUser by remember { mutableStateOf<UserAccount?>(null) }
    var editingCriterion by remember { mutableStateOf<EvaluationCriterion?>(null) }
    var showAddCriterion by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = YemeniCrimson,
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("المستخدمون", maxLines = 1) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("المعايير والسياسة", maxLines = 1) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("سجل النشاط", maxLines = 1) })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        RbacMatrixCard()
                    }
                    item {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            placeholder = { Text("بحث بالاسم أو البريد أو الدور...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val filteredUsers = data.users.filter { u ->
                        userSearch.isBlank() ||
                            u.displayName.contains(userSearch, ignoreCase = true) ||
                            u.email.contains(userSearch, ignoreCase = true) ||
                            u.roleEnum.labelAr.contains(userSearch, ignoreCase = true)
                    }
                    if (filteredUsers.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Default.ManageAccounts, "لا توجد حسابات مطابقة", "ستظهر هنا الحسابات المسجلة وطلبات التفعيل.")
                        }
                    } else {
                        items(filteredUsers, key = { it.id }) { u ->
                            val isSelf = u.userId == data.currentUser.userId
                            val (statusBg, statusFg) = when (u.statusEnum) {
                                AccountStatus.ACTIVE -> StatusPassBg to StatusPass
                                AccountStatus.PENDING -> GoldenAmberContainer to GoldenAmberDark
                                AccountStatus.SUSPENDED -> StatusFailBg to StatusFail
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                            if (isSelf) {
                                                Surface(shape = RoundedCornerShape(6.dp), color = GoldenAmberContainer) {
                                                    Text(
                                                        "حسابك",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = GoldenAmberDark,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            RoleBadge(role = u.roleEnum)
                                            Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                                                Text(
                                                    u.statusEnum.labelAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = statusFg,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                        if (u.assignedDepartmentIds.isNotEmpty()) {
                                            Text("الأقسام المرتبطة: ${u.assignedDepartmentIds.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (isAdmin) {
                                        IconButton(onClick = { editingUser = u }) {
                                            Icon(Icons.Default.Edit, contentDescription = "إدارة صلاحيات الحساب")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        PolicyEditorCard(
                            policy = data.policy,
                            isAdmin = isAdmin,
                            onSave = onSavePolicy,
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("معايير التقييم (${data.criteria.size})", style = MaterialTheme.typography.titleLarge)
                            if (isAdmin) {
                                TextButton(onClick = { editingCriterion = null; showAddCriterion = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Text("إضافة معيار")
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = criterionSearch,
                            onValueChange = { criterionSearch = it },
                            placeholder = { Text("بحث في معايير التقييم...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val filteredCriteria = data.criteria.filter { c ->
                        criterionSearch.isBlank() ||
                            c.title.contains(criterionSearch, ignoreCase = true) ||
                            c.description.contains(criterionSearch, ignoreCase = true)
                    }
                    items(filteredCriteria, key = { it.id }) { crit ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${crit.orderIndex}. ${crit.title}", style = MaterialTheme.typography.titleSmall)
                                    if (crit.description.isNotBlank()) {
                                        Text(crit.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${crit.weightPoints} درجات • ${if (crit.active) "فعّال" else "معطّل"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (crit.active) StatusPass else StatusFail,
                                    )
                                }
                                if (isAdmin) {
                                    IconButton(onClick = { editingCriterion = crit; showAddCriterion = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "تعديل المعيار")
                                    }
                                    IconButton(onClick = {
                                        onSaveCriterion(crit.id, crit.orderIndex, crit.title, crit.description, !crit.active)
                                    }) {
                                        Icon(
                                            imageVector = if (crit.active) Icons.Default.Archive else Icons.Default.RestoreFromTrash,
                                            contentDescription = if (crit.active) "تعطيل المعيار" else "إعادة تفعيل المعيار",
                                            tint = if (crit.active) StatusFail else StatusPass,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                ActivityLogSection(
                    logs = data.auditLogs,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    editingUser?.let { target ->
        EditUserDialog(
            user = target,
            isSelf = target.userId == data.currentUser.userId,
            departments = data.departments,
            onDismiss = { editingUser = null },
            onSave = { role, status, deptIds ->
                onUpdateUser(target, role, status, deptIds)
                editingUser = null
            },
        )
    }

    if (showAddCriterion) {
        CriterionDialog(
            existing = editingCriterion,
            defaultOrder = (data.criteria.maxOfOrNull { it.orderIndex } ?: 0L) + 1L,
            onDismiss = { showAddCriterion = false; editingCriterion = null },
            onSave = { order, title, desc, active ->
                onSaveCriterion(editingCriterion?.id, order, title, desc, active)
                showAddCriterion = false
                editingCriterion = null
            },
        )
    }
}

@Composable
private fun RbacMatrixCard() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = YemeniCrimson)
                Spacer(Modifier.width(8.dp))
                Text("الصلاحيات المطبّقة عبر قواعد الحماية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text("• مدير النظام: إدارة الحسابات والأقسام والموظفين والمعايير والسياسة (دون تغيير صلاحيات حسابه أو حذف السجلات).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("• مدير الإنتاج: الاطلاع الشامل، مراجعة وتعديل التقييمات بسبب موثّق، اعتماد أو رفض الحوافز.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("• مشرف القسم: عرض وتقييم موظفي أقسامه فقط وإضافة ملاحظاته على ترشيحات الحوافز.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("• الموارد البشرية: الاطلاع على التقارير وسجل العمليات وترشيح الحوافز دون تعديل التقييمات أو الاعتماد النهائي.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PolicyEditorCard(
    policy: AppPolicy,
    isAdmin: Boolean,
    onSave: (AppPolicy) -> Unit,
) {
    var excellent by remember(policy) { mutableStateOf(policy.excellentMinPercent.toInt().toString()) }
    var veryGood by remember(policy) { mutableStateOf(policy.veryGoodMinPercent.toInt().toString()) }
    var good by remember(policy) { mutableStateOf(policy.goodMinPercent.toInt().toString()) }
    var minIncentive by remember(policy) { mutableStateOf(policy.incentiveMinMonthlyAvg.toInt().toString()) }
    var defaultReward by remember(policy) { mutableStateOf(policy.defaultRewardAmount.toInt().toString()) }
    var allowSameDayEdit by remember(policy) { mutableStateOf(policy.allowSupervisorSameDayEdit) }
    var policyError by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = YemeniCrimson)
                Spacer(Modifier.width(8.dp))
                Text("مستويات التقدير وسياسة الحوافز", style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = excellent, onValueChange = { excellent = it.filter { c -> c.isDigit() }; policyError = null }, enabled = isAdmin, label = { Text("ممتاز %") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = veryGood, onValueChange = { veryGood = it.filter { c -> c.isDigit() }; policyError = null }, enabled = isAdmin, label = { Text("جيد جداً %") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = good, onValueChange = { good = it.filter { c -> c.isDigit() }; policyError = null }, enabled = isAdmin, label = { Text("جيد %") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = minIncentive, onValueChange = { minIncentive = it.filter { c -> c.isDigit() }; policyError = null }, enabled = isAdmin, label = { Text("حد ترشيح الحافز %") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = defaultReward, onValueChange = { defaultReward = it.filter { c -> c.isDigit() }; policyError = null }, enabled = isAdmin, label = { Text("قيمة المكافأة") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "السماح للمشرف بتعديل التقييم الحديث (خلال 36 ساعة)",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = allowSameDayEdit,
                    onCheckedChange = { if (isAdmin) allowSameDayEdit = it },
                    enabled = isAdmin,
                )
            }
            policyError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = StatusFail)
            }
            if (isAdmin) {
                Button(
                    onClick = {
                        val exc = excellent.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 90.0
                        val vg = veryGood.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 80.0
                        val gd = good.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 70.0
                        val inc = minIncentive.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 85.0
                        val rew = defaultReward.toDoubleOrNull()?.coerceIn(0.0, 1000000.0) ?: 500.0
                        if (exc <= vg || vg <= gd) {
                            policyError = "يجب أن تكون النسب مرتّبة تنازلياً: ممتاز > جيد جداً > جيد."
                        } else {
                            policyError = null
                            onSave(
                                policy.copy(
                                    excellentMinPercent = exc,
                                    veryGoodMinPercent = vg,
                                    goodMinPercent = gd,
                                    needsImprovementBelow = minOf(policy.needsImprovementBelow, (gd - 1.0).coerceAtLeast(0.0)),
                                    incentiveMinMonthlyAvg = inc,
                                    defaultRewardAmount = rew,
                                    allowSupervisorSameDayEdit = allowSameDayEdit,
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ السياسة")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditUserDialog(
    user: UserAccount,
    isSelf: Boolean,
    departments: List<com.example.data.Department>,
    onDismiss: () -> Unit,
    onSave: (UserRole, AccountStatus, List<String>) -> Unit,
) {
    var role by remember { mutableStateOf(user.roleEnum) }
    var status by remember { mutableStateOf(user.statusEnum) }
    var roleExpanded by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }
    val selectedDepts = remember { mutableStateListOf(*user.assignedDepartmentIds.toTypedArray()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدارة حساب: ${user.displayName}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isSelf) {
                    Surface(shape = RoundedCornerShape(8.dp), color = GoldenAmberContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "حماية الصلاحيات: لا يمكن لأي مستخدم تعديل دوره أو حالة حسابه بنفسه.",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldenAmberDark,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = roleExpanded && !isSelf,
                    onExpandedChange = { if (!isSelf) roleExpanded = it },
                ) {
                    OutlinedTextField(
                        value = role.labelAr,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !isSelf,
                        label = { Text("الدور الوظيفي (4 أدوار فقط)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roleExpanded && !isSelf) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = roleExpanded && !isSelf, onDismissRequest = { roleExpanded = false }) {
                        UserRole.entries.forEach { r ->
                            DropdownMenuItem(text = { Text(r.labelAr) }, onClick = { role = r; roleExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = statusExpanded && !isSelf,
                    onExpandedChange = { if (!isSelf) statusExpanded = it },
                ) {
                    OutlinedTextField(
                        value = status.labelAr,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !isSelf,
                        label = { Text("حالة الحساب") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(statusExpanded && !isSelf) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = statusExpanded && !isSelf, onDismissRequest = { statusExpanded = false }) {
                        AccountStatus.entries.forEach { s ->
                            DropdownMenuItem(text = { Text(s.labelAr) }, onClick = { status = s; statusExpanded = false })
                        }
                    }
                }
                if (role == UserRole.SUPERVISOR) {
                    Text("ربط الأقسام بالمشرف:", style = MaterialTheme.typography.titleSmall)
                    departments.forEach { d ->
                        val checked = d.id in selectedDepts
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (d.id !in selectedDepts) selectedDepts.add(d.id)
                                    } else {
                                        selectedDepts.remove(d.id)
                                    }
                                },
                            )
                            Text("${d.name} (${d.supervisorName})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(role, status, selectedDepts.toList()) },
                enabled = !isSelf,
                colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("حفظ التحديث")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
private fun CriterionDialog(
    existing: EvaluationCriterion?,
    defaultOrder: Long,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var orderText by remember { mutableStateOf((existing?.orderIndex ?: defaultOrder).toString()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة معيار تقييم" else "تعديل المعيار") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = orderText, onValueChange = { orderText = it.filter { c -> c.isDigit() } }, label = { Text("الترتيب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المعيار *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("وصف إرشادي") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (active) "المعيار مفعّل" else "المعيار معطّل")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(orderText.toLongOrNull() ?: defaultOrder, title, description, active) },
                enabled = title.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
