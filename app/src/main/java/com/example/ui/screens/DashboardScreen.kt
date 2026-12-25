package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfficialLogoImage
import com.example.ui.components.ScoreBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.YemeniCrimson
import com.example.ui.theme.YemeniCrimsonBright
import com.example.ui.theme.YemeniCrimsonContainer
import com.example.ui.theme.YemeniCrimsonDeep
import com.example.ui.viewmodel.DashboardData

@Composable
fun DashboardScreen(
    data: DashboardData,
    isBusy: Boolean,
    onSeedInitialData: () -> Unit,
    onNavigateToEvaluate: (Employee?) -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToStaff: () -> Unit,
    onNavigateToIncentives: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    val user = data.currentUser
    val canEvaluate = user.roleEnum == UserRole.SUPERVISOR || user.roleEnum == UserRole.ADMIN
    val canOpenAdmin = user.roleEnum != UserRole.SUPERVISOR
    val pendingUsersCount = data.users.count { it.accountStatus == "PENDING" }
    var showAccountDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. REFERENCE TOP HEADER BAR: Settings pill (Right) | Logo + Brand Name (Center) | Role Greeting pill (Left)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Start (Right in RTL): Settings pill button
                Surface(
                    onClick = {
                        if (canOpenAdmin) onNavigateToAdmin() else showAccountDialog = true
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = YemeniCrimson,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("home_settings_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "الإعدادات",
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "الإعدادات",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                // Center: Official Logo + Restaurant Name + Tagline
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "مطاعم المذاق اليمني",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(6.dp))
                        OfficialLogoImage(
                            size = 38.dp,
                            cornerRadius = 8.dp,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                    Text(
                        text = "طعم أصيل .. بجودة عالية",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                // End (Left in RTL): Role Greeting Pill
                Surface(
                    onClick = { showAccountDialog = true },
                    shape = RoundedCornerShape(22.dp),
                    color = YemeniCrimsonDeep,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("home_role_badge_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "مرحباً بك",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.82f),
                            maxLines = 1,
                        )
                        Text(
                            text = user.roleEnum.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 2. LARGE CRIMSON GRADIENT HERO CARD (EXACT REFERENCE)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(YemeniCrimsonBright, YemeniCrimson, YemeniCrimsonDeep)
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "فريق الإنتاج",
                            style = MaterialTheme.typography.displaySmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "بجودة فريق الإنتاج في مطاعم المذاق اليمني",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite.copy(alpha = 0.96f),
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "منصة متكاملة لفريق الإنتاج في شركة مطاعم المذاق اليمني لمتابعة جودة الأداء اليومي، بالالتزام، النظافة، وسرعة الإنجاز.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.9f),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.6f)),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "جودة معتمدة",
                                tint = PureWhite,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. THREE SIDE-BY-SIDE ACTION CARDS ROW (EXACT REFERENCE)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReferenceActionCard(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = "التقارير والتحليلات",
                    subtitle = "تقارير شاملة ورسوم بيانية",
                    onClick = onNavigateToReports,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_reports"),
                )
                ReferenceActionCard(
                    icon = Icons.Default.CheckCircle,
                    title = "تقييم الأقسام",
                    subtitle = if (canEvaluate) "أدخل التقييم الآن" else "متابعة التقييمات",
                    onClick = {
                        if (canEvaluate) onNavigateToEvaluate(data.unevaluatedToday.firstOrNull())
                        else onNavigateToReports()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_evaluate"),
                )
                ReferenceActionCard(
                    icon = Icons.Default.Dashboard,
                    title = "لوحة التحكم",
                    subtitle = "نظرة شاملة على الأداء",
                    onClick = {
                        if (user.roleEnum != UserRole.HR) onNavigateToStaff()
                        else onNavigateToReports()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_dashboard"),
                )
            }
        }

        // 4. UNIFIED 3-COLUMN METRICS STRIP CARD (EXACT REFERENCE)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StripMetricItem(
                        value = data.departments.count { it.active }.toString(),
                        label = "قسماً تشغيلياً",
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(
                        modifier = Modifier.height(40.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    StripMetricItem(
                        value = data.evaluations.size.toString(),
                        label = "مجموع التقييمات",
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(
                        modifier = Modifier.height(40.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    StripMetricItem(
                        value = DateUtils.formatScorePercent(data.todayCompletionPercent),
                        label = "مستوى الالتزام",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Admin One-Tap Setup Banner (only if structure is empty)
        if (user.roleEnum == UserRole.ADMIN && (data.departments.isEmpty() || data.criteria.isEmpty())) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldenAmberContainer),
                    border = BorderStroke(1.5.dp, GoldenAmber),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = GoldenAmberDark)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "تهيئة الهيكل الأولي لمطاعم المذاق اليمني",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalInk,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "اضغط لإنشاء الأقسام الـ 16 الموزعة على المشرفين الأربعة ومعايير التقييم العشرة وسياسة الحوافز دفعة واحدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalInk.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onSeedInitialData,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("seed_initial_data_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                            } else {
                                Text("تهيئة 16 قسماً و10 معايير الآن", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Pending Account Approval Alert for Admin
        if (user.roleEnum == UserRole.ADMIN && pendingUsersCount > 0) {
            item {
                Card(
                    onClick = onNavigateToAdmin,
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = YemeniCrimsonContainer),
                    border = BorderStroke(1.dp, YemeniCrimson.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_users_alert_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.PendingActions, contentDescription = null, tint = YemeniCrimson)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "يوجد ($pendingUsersCount) حساب جديد بانتظار التفعيل وتحديد الصلاحيات.",
                            style = MaterialTheme.typography.titleSmall,
                            color = YemeniCrimson,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 5. MOTIVATIONAL BANNER CARD (EXACT REFERENCE)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "معاً .. نحو التميز والجودة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "لأن جودة العمل سر نجاحنا",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 6. FULL-WIDTH CRIMSON PILL CTA BUTTON (EXACT REFERENCE)
        item {
            Surface(
                onClick = {
                    if (canEvaluate) onNavigateToEvaluate(data.unevaluatedToday.firstOrNull())
                    else onNavigateToReports()
                },
                shape = RoundedCornerShape(32.dp),
                color = Color.Transparent,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(YemeniCrimsonBright, YemeniCrimson, YemeniCrimsonDeep)
                        )
                    )
                    .testTag("hero_evaluate_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (canEvaluate) "ابدأ التقييم الآن" else "استعراض التقارير اليومية",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "بخطوات بسيطة وسريعة",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.85f),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Surface(
                        shape = CircleShape,
                        color = PureWhite,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = YemeniCrimson,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }

        // 7. BOTTOM SECONDARY PILL ACTION (EXACT REFERENCE STYLE - REAL WORKING INCENTIVES LINK)
        item {
            Surface(
                onClick = onNavigateToIncentives,
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("home_incentives_pill"),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = GoldenAmberDark,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "الحوافز والمكافآت المتميزة",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Live Operational Overview Below the Fold
        item {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            SectionHeader(
                title = "الموظفون غير المقيّمين اليوم",
                subtitle = "${data.unevaluatedToday.size} موظف متبقٍ من إجمالي ${data.activeEmployeesCount}",
            )
        }

        if (data.activeEmployeesCount == 0) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = "لا يوجد موظفون مسجلون في نطاقك",
                    message = if (user.roleEnum == UserRole.ADMIN) {
                        "ابدأ بإضافة الموظفين من صفحة (الفريق) لتفعيل التقييم اليومي."
                    } else {
                        "تواصل مع مدير النظام لربط أقسامك وموظفيك بحسابك."
                    },
                )
            }
        } else if (data.unevaluatedToday.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusPassBg),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusPass)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "ممتاز! اكتمل تقييم جميع الموظفين النشطين اليوم.",
                            style = MaterialTheme.typography.titleSmall,
                            color = StatusPass,
                        )
                    }
                }
            }
        } else {
            items(data.unevaluatedToday.take(5), key = { it.id }) { emp ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (canEvaluate) onNavigateToEvaluate(emp)
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(StatusPendingBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emp.employeeNumber.take(4),
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusPending,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(emp.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${emp.departmentName} • ${emp.supervisorName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (canEvaluate) {
                            Surface(shape = RoundedCornerShape(10.dp), color = YemeniCrimsonContainer) {
                                Text(
                                    text = "قيّم الآن",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = YemeniCrimson,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (data.departmentReports.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(title = "أداء الأقسام هذا الشهر", subtitle = "مرتبة حسب المتوسط الشهري")
            }
            items(data.departmentReports.take(6), key = { it.department.id }) { report ->
                Card(
                    shape = RoundedCornerShape(14.dp),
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
                                Text(
                                    text = "${report.rank}. ${report.department.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "المشرف: ${report.department.supervisorName} • ${report.evaluatedTodayCount}/${report.employeeCount} مقيّم اليوم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ScoreBadge(percent = report.averagePercent)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (report.averagePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = if (report.averagePercent >= 80.0) StatusPass else if (report.averagePercent >= 60.0) GoldenAmber else YemeniCrimson,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("بيانات الحساب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الاسم: ${user.displayName}", style = MaterialTheme.typography.titleSmall)
                    Text("البريد: ${user.email}", style = MaterialTheme.typography.bodySmall)
                    Text("الدور: ${user.roleEnum.labelAr}", style = MaterialTheme.typography.bodyMedium, color = YemeniCrimson, fontWeight = FontWeight.Bold)
                    Text("التاريخ: ${data.todayDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (user.roleEnum == UserRole.SUPERVISOR) {
                        Text("الأقسام المسندة: ${data.departments.size}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAccountDialog = false; onSignOut() },
                    colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تسجيل الخروج")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) { Text("إغلاق") }
            },
        )
    }
}

@Composable
private fun ReferenceActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier.height(148.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = CharcoalInk,
                modifier = Modifier.size(28.dp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(YemeniCrimson),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun StripMetricItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
