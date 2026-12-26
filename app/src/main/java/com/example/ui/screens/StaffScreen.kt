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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.Department
import com.example.data.Employee
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.YemeniCrimson
import com.example.ui.viewmodel.DashboardData

@Composable
fun StaffScreen(
    data: DashboardData,
    onAddEmployee: (String, String, Department, String) -> Unit,
    onUpdateEmployee: (Employee, String, String, String, Boolean, String) -> Unit,
    onTransferEmployee: (Employee, Department, String) -> Unit,
    onSaveDepartment: (String?, String, String, String, Boolean, Long) -> Unit,
) {
    val isAdmin = data.currentUser.roleEnum == UserRole.ADMIN
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var deptSearchQuery by remember { mutableStateOf("") }
    var empStatusFilter by remember { mutableIntStateOf(0) } // 0=all, 1=active, 2=inactive

    var showAddEmpDialog by remember { mutableStateOf(false) }
    var editingEmp by remember { mutableStateOf<Employee?>(null) }
    var transferringEmp by remember { mutableStateOf<Employee?>(null) }
    var historyEmp by remember { mutableStateOf<Employee?>(null) }
    var archiveEmpTarget by remember { mutableStateOf<Employee?>(null) }

    var showDeptDialog by remember { mutableStateOf(false) }
    var editingDept by remember { mutableStateOf<Department?>(null) }
    var archiveDeptTarget by remember { mutableStateOf<Department?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = YemeniCrimson,
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الموظفون (${data.employees.size})", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الأقسام والمشرفون (${data.departments.size})", maxLines = 1) })
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("بحث بالاسم أو الرقم أو القسم أو المشرف...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("staff_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = empStatusFilter == 0, onClick = { empStatusFilter = 0 }, label = { Text("الكل") })
                    FilterChip(selected = empStatusFilter == 1, onClick = { empStatusFilter = 1 }, label = { Text("نشط") })
                    FilterChip(selected = empStatusFilter == 2, onClick = { empStatusFilter = 2 }, label = { Text("موقوف") })
                }

                val filtered = data.employees.filter { emp ->
                    val statusOk = when (empStatusFilter) {
                        1 -> emp.active
                        2 -> !emp.active
                        else -> true
                    }
                    statusOk && (searchQuery.isBlank() ||
                        emp.name.contains(searchQuery, ignoreCase = true) ||
                        emp.employeeNumber.contains(searchQuery, ignoreCase = true) ||
                        emp.departmentName.contains(searchQuery, ignoreCase = true) ||
                        emp.supervisorName.contains(searchQuery, ignoreCase = true))
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Groups,
                            title = "لا يوجد موظفون مطابقون",
                            message = if (isAdmin) "اضغط على زر (إضافة موظف) لتسجيل موظفي الإنتاج." else "لا توجد سجلات موظفين في نطاقك.",
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.id }) { emp ->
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
                                            Text("${emp.name} (#${emp.employeeNumber})", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${emp.departmentName} • المشرف: ${emp.supervisorName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (emp.active) StatusPassBg else StatusFailBg,
                                        ) {
                                            Text(
                                                text = if (emp.active) "نشط" else "موقوف",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (emp.active) StatusPass else StatusFail,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { historyEmp = emp },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Default.History, contentDescription = "السجل", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("السجل", style = MaterialTheme.typography.labelMedium)
                                        }
                                        if (isAdmin) {
                                            OutlinedButton(
                                                onClick = { transferringEmp = emp },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Default.SwapHoriz, contentDescription = "نقل", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("نقل", style = MaterialTheme.typography.labelMedium)
                                            }
                                            IconButton(onClick = { editingEmp = emp }) {
                                                Icon(Icons.Default.Edit, contentDescription = "تعديل الموظف")
                                            }
                                            IconButton(onClick = { archiveEmpTarget = emp }) {
                                                Icon(
                                                    imageVector = if (emp.active) Icons.Default.Archive else Icons.Default.RestoreFromTrash,
                                                    contentDescription = if (emp.active) "إيقاف وأرشفة الموظف" else "إعادة تفعيل الموظف",
                                                    tint = if (emp.active) StatusFail else StatusPass,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Departments search + grouped by Supervisor
                OutlinedTextField(
                    value = deptSearchQuery,
                    onValueChange = { deptSearchQuery = it },
                    placeholder = { Text("بحث باسم القسم أو المشرف...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("departments_search_input"),
                )
                val filteredDepts = data.departments.filter { d ->
                    deptSearchQuery.isBlank() ||
                        d.name.contains(deptSearchQuery, ignoreCase = true) ||
                        d.supervisorName.contains(deptSearchQuery, ignoreCase = true)
                }
                val grouped = filteredDepts.groupBy { it.supervisorName }
                if (grouped.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Apartment,
                            title = "لا توجد أقسام مطابقة",
                            message = "يمكن لمدير النظام تهيئة الأقسام الـ 16 من الرئيسية أو إضافة قسم جديد من هنا.",
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        grouped.forEach { (supName, depts) ->
                            item(key = "sup_$supName") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GoldenAmberContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "المشرف: $supName",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GoldenAmberDark,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${depts.size} أقسام",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldenAmberDark,
                                        )
                                    }
                                }
                            }
                            items(depts, key = { it.id }) { dept ->
                                val empCount = data.employees.count { it.departmentId == dept.id && it.active }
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
                                            Text(dept.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "$empCount موظف نشط • ${if (dept.active) "فعّال" else "متوقف"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (isAdmin) {
                                            IconButton(onClick = { editingDept = dept; showDeptDialog = true }) {
                                                Icon(Icons.Default.Edit, contentDescription = "تعديل القسم")
                                            }
                                            IconButton(onClick = { archiveDeptTarget = dept }) {
                                                Icon(
                                                    imageVector = if (dept.active) Icons.Default.Archive else Icons.Default.RestoreFromTrash,
                                                    contentDescription = if (dept.active) "إيقاف وأرشفة القسم" else "إعادة تفعيل القسم",
                                                    tint = if (dept.active) StatusFail else StatusPass,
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
        }

        if (isAdmin) {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedTab == 0) showAddEmpDialog = true
                    else {
                        editingDept = null
                        showDeptDialog = true
                    }
                },
                containerColor = YemeniCrimson,
                contentColor = PureWhite,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (selectedTab == 0) "إضافة موظف" else "إضافة قسم", fontWeight = FontWeight.Bold) },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
                    .testTag("staff_add_fab"),
            )
        }
    }

    if (showAddEmpDialog) {
        AddEmployeeDialog(
            departments = data.departments.filter { it.active },
            onDismiss = { showAddEmpDialog = false },
            onSave = { num, name, dept, date ->
                onAddEmployee(num, name, dept, date)
                showAddEmpDialog = false
            },
        )
    }

    editingEmp?.let { emp ->
        EditEmployeeDialog(
            employee = emp,
            onDismiss = { editingEmp = null },
            onSave = { num, name, date, active, reason ->
                onUpdateEmployee(emp, num, name, date, active, reason)
                editingEmp = null
            },
        )
    }

    transferringEmp?.let { emp ->
        TransferEmployeeDialog(
            employee = emp,
            departments = data.departments.filter { it.active && it.id != emp.departmentId },
            onDismiss = { transferringEmp = null },
            onTransfer = { dept, reason ->
                onTransferEmployee(emp, dept, reason)
                transferringEmp = null
            },
        )
    }

    historyEmp?.let { emp ->
        val empEvals = data.evaluations.filter { it.employeeId == emp.id }.sortedByDescending { it.evaluationDate }
        AlertDialog(
            onDismissRequest = { historyEmp = null },
            title = { Text("السجل التاريخي: ${emp.name}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("القسم الحالي: ${emp.departmentName} • المشرف: ${emp.supervisorName}", style = MaterialTheme.typography.bodySmall)
                    Text("إجمالي التقييمات المحفوظة: ${empEvals.size}", style = MaterialTheme.typography.labelLarge)
                    if (emp.transferHistory.isNotEmpty()) {
                        Text("سجل التنقلات:", style = MaterialTheme.typography.titleSmall, color = YemeniCrimson)
                        emp.transferHistory.forEach { h ->
                            Text("• $h", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (empEvals.isNotEmpty()) {
                        Text("آخر التقييمات:", style = MaterialTheme.typography.titleSmall, color = StatusPass)
                        empEvals.take(10).forEach { ev ->
                            Text("• ${ev.evaluationDate} (${ev.departmentName}): ${DateUtils.formatScorePercent(ev.percentageScore)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyEmp = null }) { Text("إغلاق") }
            },
        )
    }

    if (showDeptDialog) {
        DepartmentDialog(
            existing = editingDept,
            users = data.users.filter { it.activeAccount },
            defaultSortOrder = (data.departments.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
            onDismiss = { showDeptDialog = false; editingDept = null },
            onSave = { name, supId, supName, active, order ->
                onSaveDepartment(editingDept?.id, name, supId, supName, active, order)
                showDeptDialog = false
                editingDept = null
            },
        )
    }

    archiveEmpTarget?.let { emp ->
        var reason by remember(emp.id) { mutableStateOf("") }
        val archiving = emp.active
        AlertDialog(
            onDismissRequest = { archiveEmpTarget = null },
            title = { Text(if (archiving) "إيقاف وأرشفة الموظف" else "إعادة تفعيل الموظف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (archiving) {
                            "سيتم إيقاف الموظف (${emp.name}) عن قوائم التقييم اليومية، مع الاحتفاظ الكامل بجميع تقييماته وسجله التاريخي سحابياً دون حذف نهائي."
                        } else {
                            "سيتم إعادة تفعيل الموظف (${emp.name}) ومزامنة حالته فوراً مع المشرف والإدارة."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("السبب (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateEmployee(emp, emp.employeeNumber, emp.name, emp.hireDate, !emp.active, reason.ifBlank { if (archiving) "إيقاف وأرشفة" else "إعادة تفعيل" })
                        archiveEmpTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (archiving) StatusFail else StatusPass),
                ) { Text(if (archiving) "تأكيد الإيقاف" else "تأكيد التفعيل") }
            },
            dismissButton = { TextButton(onClick = { archiveEmpTarget = null }) { Text("إلغاء") } },
        )
    }

    archiveDeptTarget?.let { dept ->
        val archiving = dept.active
        AlertDialog(
            onDismissRequest = { archiveDeptTarget = null },
            title = { Text(if (archiving) "إيقاف وأرشفة القسم" else "إعادة تفعيل القسم") },
            text = {
                Text(
                    if (archiving) {
                        "سيتم إخفاء قسم (${dept.name}) من الترتيب اليومي مع حفظ جميع تقييماته وموظفيه وسجل عملياته سحابياً."
                    } else {
                        "سيتم إعادة تفعيل قسم (${dept.name}) ومزامنته مع جميع الأجهزة."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveDepartment(dept.id, dept.name, dept.supervisorId, dept.supervisorName, !dept.active, dept.sortOrder)
                        archiveDeptTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (archiving) StatusFail else StatusPass),
                ) { Text(if (archiving) "تأكيد الإيقاف" else "تأكيد التفعيل") }
            },
            dismissButton = { TextButton(onClick = { archiveDeptTarget = null }) { Text("إلغاء") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEmployeeDialog(
    departments: List<Department>,
    onDismiss: () -> Unit,
    onSave: (String, String, Department, String) -> Unit,
) {
    var number by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var hireDate by remember { mutableStateOf(DateUtils.todayDateKey()) }
    var selectedDept by remember { mutableStateOf(departments.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة موظف جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("رقم الموظف *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الموظف الكامل *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedDept?.let { "${it.name} (${it.supervisorName})" } ?: "اختر القسم",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("القسم والمشرف المباشر *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        departments.forEach { d ->
                            DropdownMenuItem(
                                text = { Text("${d.name} (${d.supervisorName})") },
                                onClick = { selectedDept = d; expanded = false },
                            )
                        }
                    }
                }
                OutlinedTextField(value = hireDate, onValueChange = { hireDate = it }, label = { Text("تاريخ الالتحاق (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedDept?.let { onSave(number, name, it, hireDate) } },
                enabled = number.isNotBlank() && name.trim().length >= 2 && selectedDept != null,
                colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
            ) { Text("حفظ الموظف") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
private fun EditEmployeeDialog(
    employee: Employee,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean, String) -> Unit,
) {
    var number by remember { mutableStateOf(employee.employeeNumber) }
    var name by remember { mutableStateOf(employee.name) }
    var hireDate by remember { mutableStateOf(employee.hireDate) }
    var active by remember { mutableStateOf(employee.active) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل بيانات الموظف") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("رقم الموظف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hireDate, onValueChange = { hireDate = it }, label = { Text("تاريخ الالتحاق") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (active) "الحالة: نشط" else "الحالة: موقوف مؤقتاً")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("سبب التعديل أو الإيقاف (اختياري)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(number, name, hireDate, active, reason) },
                enabled = number.isNotBlank() && name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferEmployeeDialog(
    employee: Employee,
    departments: List<Department>,
    onDismiss: () -> Unit,
    onTransfer: (Department, String) -> Unit,
) {
    var targetDept by remember { mutableStateOf(departments.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نقل الموظف: ${employee.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("القسم الحالي: ${employee.departmentName}", style = MaterialTheme.typography.bodySmall)
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = targetDept?.let { "${it.name} (${it.supervisorName})" } ?: "لا توجد أقسام أخرى",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("القسم الجديد") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        departments.forEach { d ->
                            DropdownMenuItem(
                                text = { Text("${d.name} (${d.supervisorName})") },
                                onClick = { targetDept = d; expanded = false },
                            )
                        }
                    }
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("سبب النقل") }, modifier = Modifier.fillMaxWidth())
                Text("تُحفظ جميع تقييمات الموظف السابقة ولن تُفقد بعد النقل.", style = MaterialTheme.typography.labelSmall, color = StatusPass)
            }
        },
        confirmButton = {
            Button(
                onClick = { targetDept?.let { onTransfer(it, reason) } },
                enabled = targetDept != null,
                colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
            ) { Text("تأكيد النقل") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DepartmentDialog(
    existing: Department?,
    users: List<com.example.data.UserAccount>,
    defaultSortOrder: Long,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean, Long) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var supId by remember { mutableStateOf(existing?.supervisorId.orEmpty()) }
    var supName by remember { mutableStateOf(existing?.supervisorName.orEmpty()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة قسم جديد" else "تعديل القسم والمشرف") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم القسم *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (users.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = supName.ifBlank { "اختر مشرفاً مسجلاً" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("ربط بحساب مستخدم نشط (اختياري)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            users.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text("${u.displayName} (${u.roleEnum.labelAr})") },
                                    onClick = { supId = u.userId; supName = u.displayName; expanded = false },
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = supName,
                    onValueChange = { newText ->
                        supName = newText
                        if (users.none { it.userId == supId && it.displayName == newText.trim() }) {
                            supId = ""
                        }
                    },
                    label = { Text("اسم المشرف المباشر *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (active) "القسم نشط" else "القسم متوقف")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, supId.ifBlank { "sup_${System.currentTimeMillis() % 10000}" }, supName, active, existing?.sortOrder ?: defaultSortOrder) },
                enabled = name.trim().length >= 2 && supName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
