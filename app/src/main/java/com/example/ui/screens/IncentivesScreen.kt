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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.EmployeeReport
import com.example.data.IncentiveRecord
import com.example.data.IncentiveStatus
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncentiveStatusBadge
import com.example.ui.components.ScoreBadge
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusPass
import com.example.ui.theme.YemeniCrimson
import com.example.ui.viewmodel.DashboardData

@Composable
fun IncentivesScreen(
    data: DashboardData,
    onNominate: (EmployeeReport, String, Double) -> Unit,
    onDecide: (IncentiveRecord, IncentiveStatus, String) -> Unit,
    onAddNote: (IncentiveRecord, String, Boolean) -> Unit,
) {
    val role = data.currentUser.roleEnum
    val canNominate = role == UserRole.HR || role == UserRole.ADMIN
    val canDecide = role == UserRole.ADMIN || role == UserRole.PRODUCTION_MANAGER

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<IncentiveStatus?>(null) }
    var nominateTarget by remember { mutableStateOf<EmployeeReport?>(null) }
    var decideTarget by remember { mutableStateOf<Pair<IncentiveRecord, IncentiveStatus>?>(null) }
    var noteTarget by remember { mutableStateOf<IncentiveRecord?>(null) }

    val nominatedIds = data.incentives.filter { it.monthKey == data.currentMonth }.map { it.employeeId }.toSet()
    val candidates = data.employeeReports.filter {
        it.employee.active &&
            (it.monthlyAvgPercent ?: 0.0) >= data.policy.incentiveMinMonthlyAvg &&
            it.employee.id !in nominatedIds
    }.filter { r ->
        searchQuery.isBlank() ||
            r.employee.name.contains(searchQuery, ignoreCase = true) ||
            r.employee.departmentName.contains(searchQuery, ignoreCase = true)
    }
    val filteredIncentives = data.incentives.filter { inc ->
        (statusFilter == null || inc.statusEnum == statusFilter) &&
            (searchQuery.isBlank() ||
                inc.employeeName.contains(searchQuery, ignoreCase = true) ||
                inc.departmentName.contains(searchQuery, ignoreCase = true) ||
                inc.monthKey.contains(searchQuery, ignoreCase = true))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = YemeniCrimson,
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("المرشحون (${candidates.size})", maxLines = 1) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("السجل والقرارات (${filteredIncentives.size})", maxLines = 1) })
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("بحث باسم الموظف أو القسم أو الشهر...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("incentives_search_input"),
        )

        if (selectedTab == 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("الكل") })
                IncentiveStatus.entries.forEach { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.labelAr) })
                }
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = GoldenAmberContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "معيار الترشيح الحالي: متوسط شهري ${DateUtils.formatScorePercent(data.policy.incentiveMinMonthlyAvg)} فأعلى • المكافأة الافتراضية: ${data.policy.defaultRewardAmount.toInt()} • لا يُصرف أي حافز دون اعتماد إداري.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldenAmberDark,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                if (candidates.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.EmojiEvents,
                            title = "لا يوجد مرشحون جدد حالياً",
                            message = "يظهر هنا تلقائياً الموظفون الذين حققوا الحد الأدنى للمتوسط الشهري ولم يُرشّحوا بعد هذا الشهر.",
                        )
                    }
                } else {
                    items(candidates, key = { it.employee.id }) { report ->
                        val avg = report.monthlyAvgPercent ?: 0.0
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(report.employee.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${report.employee.departmentName} • ${report.evaluatedDaysCount} أيام تقييم",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                ScoreBadge(percent = avg)
                                if (canNominate) {
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { nominateTarget = report },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("ترشيح", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredIncentives.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.EmojiEvents,
                        title = "لا توجد سجلات مطابقة",
                        message = "ستظهر هنا جميع الترشيحات وحالات القبول أو الرفض مع أسبابها.",
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredIncentives, key = { it.id }) { inc ->
                        val isTerminal = inc.statusEnum == IncentiveStatus.APPROVED || inc.statusEnum == IncentiveStatus.REJECTED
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
                                        Text("${inc.employeeName} — ${inc.monthKey}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${inc.departmentName} • متوسط ${DateUtils.formatScorePercent(inc.averagePercentage)} • ${inc.evaluatedDaysCount} يوم",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IncentiveStatusBadge(status = inc.statusEnum)
                                }
                                Text("المكافأة المقترحة: ${inc.proposedRewardAmount.toInt()}", style = MaterialTheme.typography.labelLarge, color = GoldenAmberDark)
                                if (inc.hrRecommendation.isNotBlank()) {
                                    Text("توصية الموارد البشرية: ${inc.hrRecommendation}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (inc.supervisorNote.isNotBlank()) {
                                    Text("ملاحظة المشرف: ${inc.supervisorNote}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (inc.managerNote.isNotBlank()) {
                                    Text("ملاحظة مدير الإنتاج: ${inc.managerNote}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (inc.decisionReason.isNotBlank()) {
                                    Text(
                                        text = "قرار (${inc.decidedByName}): ${inc.decisionReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (inc.statusEnum == IncentiveStatus.APPROVED) StatusPass else StatusFail,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                                if (!isTerminal || role == UserRole.ADMIN) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { noteTarget = inc },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Default.NoteAdd, contentDescription = "ملاحظة")
                                            Spacer(Modifier.width(4.dp))
                                            Text("ملاحظة")
                                        }
                                        if (canDecide && (!isTerminal || role == UserRole.ADMIN)) {
                                            Button(
                                                onClick = { decideTarget = inc to IncentiveStatus.APPROVED },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = StatusPass),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "اعتماد")
                                                Spacer(Modifier.width(4.dp))
                                                Text("اعتماد")
                                            }
                                            OutlinedButton(
                                                onClick = { decideTarget = inc to IncentiveStatus.REJECTED },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "رفض", tint = StatusFail)
                                                Spacer(Modifier.width(4.dp))
                                                Text("رفض", color = StatusFail)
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
    }

    nominateTarget?.let { report ->
        var rec by remember { mutableStateOf("أداء متميز والتزام عالٍ خلال شهر ${data.currentMonth}") }
        var amount by remember { mutableStateOf(data.policy.defaultRewardAmount.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { nominateTarget = null },
            title = { Text("ترشيح للحافز: ${report.employee.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() } }, label = { Text("قيمة المكافأة المقترحة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rec, onValueChange = { rec = it }, label = { Text("توصية الموارد البشرية") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onNominate(report, rec, amount.toDoubleOrNull() ?: data.policy.defaultRewardAmount)
                        nominateTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                ) { Text("إرسال للاعتماد") }
            },
            dismissButton = { TextButton(onClick = { nominateTarget = null }) { Text("إلغاء") } },
        )
    }

    decideTarget?.let { (inc, newStatus) ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { decideTarget = null },
            title = { Text(if (newStatus == IncentiveStatus.APPROVED) "اعتماد الحافز" else "رفض الترشيح") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الموظف: ${inc.employeeName} (${inc.monthKey})")
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("مبرر القرار (إلزامي) *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onDecide(inc, newStatus, reason); decideTarget = null },
                    enabled = reason.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = if (newStatus == IncentiveStatus.APPROVED) StatusPass else StatusFail),
                ) { Text("تأكيد القرار") }
            },
            dismissButton = { TextButton(onClick = { decideTarget = null }) { Text("إلغاء") } },
        )
    }

    noteTarget?.let { inc ->
        val existingNote = when (role) {
            UserRole.SUPERVISOR -> inc.supervisorNote
            UserRole.PRODUCTION_MANAGER, UserRole.ADMIN -> inc.managerNote
            UserRole.HR -> inc.hrRecommendation
        }
        val canMoveReview = role != UserRole.SUPERVISOR && inc.statusEnum == IncentiveStatus.NOMINATED
        var note by remember(inc.id) { mutableStateOf(existingNote) }
        var moveReview by remember(inc.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text("تحديث ملاحظة / توصية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("نص الملاحظة") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    if (canMoveReview) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("تحويل الحالة إلى (قيد المراجعة)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = moveReview, onCheckedChange = { moveReview = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAddNote(inc, note, moveReview); noteTarget = null },
                    enabled = note.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                ) { Text("حفظ ومزامنة") }
            },
            dismissButton = { TextButton(onClick = { noteTarget = null }) { Text("إلغاء") } },
        )
    }
}
