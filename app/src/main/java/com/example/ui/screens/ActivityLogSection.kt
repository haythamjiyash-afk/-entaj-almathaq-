package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityCategory
import com.example.data.AuditLog
import com.example.data.DateUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusNa
import com.example.ui.theme.StatusNaBg
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.YemeniCrimson
import com.example.ui.theme.YemeniCrimsonContainer
import java.util.concurrent.TimeUnit

private enum class ActivityDateFilter(val labelAr: String) {
    ALL("كل الأوقات"),
    TODAY("اليوم"),
    WEEK("آخر 7 أيام"),
    MONTH("هذا الشهر"),
}

private data class CategoryVisual(
    val icon: ImageVector,
    val fg: Color,
    val bg: Color,
)

private fun categoryVisual(category: ActivityCategory): CategoryVisual = when (category) {
    ActivityCategory.CREATE -> CategoryVisual(Icons.Default.AddCircle, StatusPass, StatusPassBg)
    ActivityCategory.UPDATE -> CategoryVisual(Icons.Default.Edit, StatusInfo, StatusInfoBg)
    ActivityCategory.DELETE_ARCHIVE -> CategoryVisual(Icons.Default.Archive, StatusFail, StatusFailBg)
    ActivityCategory.RESTORE -> CategoryVisual(Icons.Default.RestoreFromTrash, StatusPass, StatusPassBg)
    ActivityCategory.EVALUATION -> CategoryVisual(Icons.Default.FactCheck, YemeniCrimson, YemeniCrimsonContainer)
    ActivityCategory.INCENTIVE -> CategoryVisual(Icons.Default.EmojiEvents, GoldenAmberDark, GoldenAmberContainer)
    ActivityCategory.PERMISSIONS -> CategoryVisual(Icons.Default.AdminPanelSettings, YemeniCrimson, YemeniCrimsonContainer)
    ActivityCategory.REPORT -> CategoryVisual(Icons.Default.Description, StatusInfo, StatusInfoBg)
    ActivityCategory.ALL -> CategoryVisual(Icons.Default.HistoryEdu, StatusNa, StatusNaBg)
}

@Composable
fun ActivityLogSection(
    logs: List<AuditLog>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ActivityCategory.ALL) }
    var selectedDateFilter by remember { mutableStateOf(ActivityDateFilter.ALL) }
    var selectedLog by remember { mutableStateOf<AuditLog?>(null) }

    val stats = remember(logs) {
        val creates = logs.count { it.category == ActivityCategory.CREATE }
        val updates = logs.count { it.category == ActivityCategory.UPDATE }
        val deletes = logs.count { it.category == ActivityCategory.DELETE_ARCHIVE }
        Triple(creates, updates, deletes)
    }

    val filteredLogs = remember(logs, searchQuery, selectedCategory, selectedDateFilter) {
        val nowMs = System.currentTimeMillis()
        val todayKey = DateUtils.todayDateKey()
        val monthKey = DateUtils.currentMonthKey()
        val weekCutoffMs = nowMs - TimeUnit.DAYS.toMillis(7)

        logs.filter { log ->
            val catMatch = selectedCategory == ActivityCategory.ALL || log.category == selectedCategory
            val dateMatch = when (selectedDateFilter) {
                ActivityDateFilter.ALL -> true
                ActivityDateFilter.TODAY -> {
                    val ts = log.createdAt?.toDate() ?: return@filter true
                    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(ts) == todayKey
                }
                ActivityDateFilter.WEEK -> {
                    val ms = log.createdAt?.toDate()?.time ?: nowMs
                    ms >= weekCutoffMs
                }
                ActivityDateFilter.MONTH -> {
                    val ts = log.createdAt?.toDate() ?: return@filter true
                    java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(ts) == monthKey
                }
            }
            val q = searchQuery.trim()
            val queryMatch = q.isBlank() ||
                log.actorName.contains(q, ignoreCase = true) ||
                log.actorUid.contains(q, ignoreCase = true) ||
                log.actorRole.contains(q, ignoreCase = true) ||
                log.actionLabelAr.contains(q, ignoreCase = true) ||
                log.actionType.contains(q, ignoreCase = true) ||
                log.targetLabelAr.contains(q, ignoreCase = true) ||
                log.targetId.contains(q, ignoreCase = true) ||
                log.summary.contains(q, ignoreCase = true) ||
                log.reason.contains(q, ignoreCase = true)

            catMatch && dateMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Security / immutability header banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = YemeniCrimsonContainer,
                border = BorderStroke(1.dp, YemeniCrimson.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = YemeniCrimson.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = YemeniCrimson,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سجل النشاط الموثّق (غير قابل للحذف)",
                            style = MaterialTheme.typography.titleSmall,
                            color = YemeniCrimson,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "يُسجِّل كل عملية إضافة أو تعديل أو إيقاف تلقائياً باسم المستخدم ومعرفه وتاريخ العملية ونوعها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActivityStatCard(
                    label = "الإجمالي",
                    count = logs.size,
                    accent = YemeniCrimson,
                    bg = YemeniCrimsonContainer,
                    modifier = Modifier.weight(1f),
                )
                ActivityStatCard(
                    label = "إضافة",
                    count = stats.first,
                    accent = StatusPass,
                    bg = StatusPassBg,
                    modifier = Modifier.weight(1f),
                )
                ActivityStatCard(
                    label = "تعديل",
                    count = stats.second,
                    accent = StatusInfo,
                    bg = StatusInfoBg,
                    modifier = Modifier.weight(1f),
                )
                ActivityStatCard(
                    label = "إيقاف/حذف",
                    count = stats.third,
                    accent = StatusFail,
                    bg = StatusFailBg,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Search & CSV Export Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("بحث بالاسم أو المعرّف (UID) أو نوع العملية...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_log_search_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "النتائج المعروضة: ${filteredLogs.size} من ${logs.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { exportActivityLogsCsv(context, filteredLogs) },
                        enabled = filteredLogs.isNotEmpty(),
                        modifier = Modifier.testTag("export_activity_log_button"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تصدير CSV")
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActivityCategory.entries.forEach { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = { Text(category.labelAr, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = YemeniCrimsonContainer,
                            selectedLabelColor = YemeniCrimson,
                        ),
                        modifier = Modifier.testTag("activity_filter_${category.key.lowercase()}"),
                    )
                }
            }
        }

        // Date Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActivityDateFilter.entries.forEach { filter ->
                    val selected = selectedDateFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedDateFilter = filter },
                        leadingIcon = {
                            Icon(
                                Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(filter.labelAr, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldenAmberContainer,
                            selectedLabelColor = GoldenAmberDark,
                            selectedLeadingIconColor = GoldenAmberDark,
                        ),
                        modifier = Modifier.testTag("activity_date_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        // Log List or Empty State
        if (filteredLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.HistoryEdu,
                    title = "لا توجد عمليات مطابقة",
                    message = "جرّب تغيير التصنيف أو البحث، وستظهر كل عملية مهمة هنا مع اسم المستخدم ومعرفه وتاريخها ونوعها.",
                )
            }
        } else {
            items(filteredLogs, key = { it.id }) { log ->
                ActivityLogCard(
                    log = log,
                    onClick = { selectedLog = log },
                )
            }
        }
    }

    selectedLog?.let { log ->
        ActivityLogDetailDialog(
            log = log,
            onDismiss = { selectedLog = null },
            onCopy = { label, value ->
                copyToClipboard(context, label, value)
            },
        )
    }
}

@Composable
private fun ActivityStatCard(
    label: String,
    count: Int,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.2f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActivityLogCard(
    log: AuditLog,
    onClick: () -> Unit,
) {
    val visual = categoryVisual(log.category)
    val shortUid = if (log.actorUid.length > 14) {
        "${log.actorUid.take(8)}…${log.actorUid.takeLast(4)}"
    } else {
        log.actorUid.ifBlank { "غير متوفر" }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("activity_log_item_${log.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top Row: Type badge + Timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = visual.bg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = log.actionLabelAr,
                            tint = visual.fg,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = log.actionLabelAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = visual.fg,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = DateUtils.formatTimestamp(log.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Operation Summary
            Text(
                text = log.summary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )

            // Actor Name + Role + User ID
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "${log.actorName.ifBlank { "مستخدم غير معروف" }} (${log.actorRole})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = StatusNaBg,
                ) {
                    Text(
                        text = "ID: $shortUid",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = StatusNa,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                    )
                }
            }

            // Target & Optional Reason
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "القسم/السجل: ${log.targetLabelAr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "التفاصيل ‹",
                    style = MaterialTheme.typography.labelSmall,
                    color = YemeniCrimson,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (log.reason.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldenAmberContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "السبب: ${log.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldenAmberDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityLogDetailDialog(
    log: AuditLog,
    onDismiss: () -> Unit,
    onCopy: (label: String, value: String) -> Unit,
) {
    val visual = categoryVisual(log.category)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(visual.icon, contentDescription = null, tint = visual.fg)
                Text("تفاصيل العملية", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailRow(label = "نوع العملية", value = "${log.actionLabelAr} (${log.actionType})")
                DetailRow(label = "التصنيف", value = log.category.labelAr)
                DetailRow(label = "تاريخ ووقت العملية", value = DateUtils.formatTimestamp(log.createdAt))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailRow(label = "اسم المستخدم", value = log.actorName.ifBlank { "غير متوفر" })
                DetailRow(label = "الدور الوظيفي", value = log.actorRole.ifBlank { "غير محدد" })
                CopyableDetailRow(
                    label = "معرّف المستخدم (UID)",
                    value = log.actorUid.ifBlank { "غير متوفر" },
                    onCopy = { onCopy("معرّف المستخدم", log.actorUid) },
                    testTag = "copy_actor_uid_button",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailRow(label = "السجل المتأثر", value = log.targetLabelAr)
                CopyableDetailRow(
                    label = "معرّف السجل",
                    value = log.targetId.ifBlank { "غير متوفر" },
                    onCopy = { onCopy("معرّف السجل", log.targetId) },
                    testTag = "copy_target_id_button",
                )
                DetailRow(label = "الوصف الكامل", value = log.summary)
                if (log.reason.isNotBlank()) {
                    DetailRow(label = "السبب المسجّل", value = log.reason)
                }
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StatusPassBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = StatusPass, modifier = Modifier.size(16.dp))
                        Text(
                            text = "سجل موثّق سحابياً في Firestore ولا يمكن تعديله أو حذفه.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPass,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CopyableDetailRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        IconButton(
            onClick = onCopy,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "نسخ $label",
                tint = YemeniCrimson,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    if (value.isBlank()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "تم نسخ $label", Toast.LENGTH_SHORT).show()
}

private fun exportActivityLogsCsv(context: Context, logs: List<AuditLog>) {
    fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""
    val sb = StringBuilder()
    sb.appendLine("التاريخ والوقت,نوع العملية,الرمز التقني,التصنيف,اسم المستخدم,معرف المستخدم (UID),الدور,الجهة المتأثرة,معرف السجل,الوصف,السبب")
    logs.forEach { log ->
        sb.appendLine(
            listOf(
                DateUtils.formatTimestamp(log.createdAt),
                log.actionLabelAr,
                log.actionType,
                log.category.labelAr,
                log.actorName,
                log.actorUid,
                log.actorRole,
                log.targetLabelAr,
                log.targetId,
                log.summary,
                log.reason,
            ).joinToString(",") { esc(it) }
        )
    }
    DateUtils.shareCsvReport(context, "سجل نشاط فريق الإنتاج - مطاعم المذاق اليمني", sb.toString())
}
