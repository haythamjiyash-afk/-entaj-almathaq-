package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Employee
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardSurface
import com.example.ui.theme.HomeCreamBg
import com.example.ui.theme.HomeCreamBody
import com.example.ui.theme.HomeDarkText
import com.example.ui.theme.HomeDivider
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldBorder
import com.example.ui.theme.HomeMaroon
import com.example.ui.theme.HomeMaroonDeep
import com.example.ui.theme.HomeMaroonSoft
import com.example.ui.theme.HomeMutedText
import com.example.ui.theme.HomeTopBarCream
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.DashboardData

@Composable
fun DashboardScreen(
    data: DashboardData,
    isBusy: Boolean,
    onSeedInitialData: () -> Unit,
    onOpenMenu: () -> Unit,
    onNavigateToEvaluate: (Employee?) -> Unit,
    onNavigateToAnalyticsReports: () -> Unit,
    onNavigateToEmployeeReports: () -> Unit,
    onNavigateToStaff: () -> Unit,
    onNavigateToIncentives: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    val user = data.currentUser
    val canEvaluate = user.roleEnum == UserRole.SUPERVISOR || user.roleEnum == UserRole.ADMIN
    val pendingUsersCount = data.users.count { it.accountStatus == "PENDING" }
    var showAccountDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeCreamBg),
    ) {
        // 1. CREAM TOP BAR: Right ("القائمة" maroon pill) | Center (Logo + Brand) | Left ("مرحباً بك" + Role pill)
        Surface(
            color = HomeTopBarCream,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Start (Right in RTL): Maroon pill button with menu icon and "القائمة"
                    Surface(
                        onClick = onOpenMenu,
                        shape = RoundedCornerShape(24.dp),
                        color = HomeMaroon,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_menu_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "القائمة",
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "القائمة",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                ),
                                color = PureWhite,
                                maxLines = 1,
                            )
                        }
                    }

                    // Center: Rounded square logo badge + bold dark title + maroon tagline
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, HomeCardBorder),
                            shadowElevation = 1.dp,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_logo),
                                contentDescription = "شعار مطاعم المذاق اليمني",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(
                            horizontalAlignment = Alignment.Start,
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Text(
                                text = "مطاعم المذاق اليمني",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = HomeDarkText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "طعم أصيل .. بجودة عالية",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                ),
                                color = HomeMaroon,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // End (Left in RTL): Properly padded maroon pill badge showing "مرحباً بك" + role
                    Surface(
                        onClick = { showAccountDialog = true },
                        shape = RoundedCornerShape(24.dp),
                        color = HomeMaroon,
                        border = BorderStroke(0.8.dp, HomeGoldBorder.copy(alpha = 0.55f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .widthIn(min = 74.dp)
                            .testTag("home_role_badge_button"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "مرحباً بك",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                ),
                                color = HomeGold,
                                maxLines = 1,
                            )
                            Text(
                                text = user.roleEnum.labelAr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                ),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                HorizontalDivider(color = HomeDivider, thickness = 1.dp)
            }
        }

        // Scrollable Body Content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 2. HERO BANNER CARD (24dp corners, deep maroon gradient #781220 -> #4A0912, thin gold border #C8A15A)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.3.dp, HomeGoldBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = HomeMaroonDeep.copy(alpha = 0.45f),
                            spotColor = HomeMaroonDeep.copy(alpha = 0.45f),
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(HomeMaroon, HomeMaroonDeep),
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Start (Right in RTL): Title, Gold Subheading, Cream Body Text
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "إنتاج المذاق",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 26.sp,
                                        lineHeight = 32.sp,
                                    ),
                                    color = PureWhite,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "بجودة إنتاج المذاق في مطاعم المذاق اليمني",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                    ),
                                    color = HomeGold,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "منصة متكاملة في شركة مطاعم المذاق اليمني لمتابعة جودة الأداء اليومي للموظفين، بالالتزام، النظافة، وسرعة الإنجاز.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                    ),
                                    color = HomeCreamBody,
                                )
                            }

                            Spacer(Modifier.width(14.dp))

                            // End (Left in RTL): Rounded square icon box with gold border and checkmark
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite.copy(alpha = 0.08f),
                                border = BorderStroke(1.5.dp, HomeGoldBorder),
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "جودة إنتاج المذاق",
                                        tint = PureWhite,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. TWO-COLUMN EMPLOYEE-FOCUSED ACTION GRID (ONLY 5 CARDS)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Row 1: Daily Employee Evaluation + Reports & Analytics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        EmployeeActionCard(
                            icon = Icons.Outlined.FactCheck,
                            title = "تقييم الموظفين اليومي",
                            subtitle = "الحضور والتقييم الأساسي",
                            onClick = {
                                if (canEvaluate) onNavigateToEvaluate(data.unevaluatedToday.firstOrNull())
                                else onNavigateToEmployeeReports()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_evaluate"),
                        )
                        EmployeeActionCard(
                            icon = Icons.Outlined.Analytics,
                            title = "التقارير والتحليلات",
                            subtitle = "أداء الموظفين والمنشأة",
                            onClick = onNavigateToAnalyticsReports,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_reports"),
                        )
                    }

                    // Row 2: Employee Reports + Incentives Nomination
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        EmployeeActionCard(
                            icon = Icons.Outlined.Description,
                            title = "تقارير الموظفين",
                            subtitle = "يومي وأسبوعي وشهري",
                            onClick = onNavigateToEmployeeReports,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_employee_reports"),
                        )
                        EmployeeActionCard(
                            icon = Icons.Outlined.EmojiEvents,
                            title = "ترشيح الحوافز",
                            subtitle = "كشف ومراجعات الحوافز",
                            onClick = onNavigateToIncentives,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_incentives"),
                        )
                    }

                    // Row 3: Employee Management (full-width balanced 5th card in same cream/gold/maroon style)
                    WideEmployeeActionCard(
                        icon = Icons.Outlined.Badge,
                        title = "إدارة الموظفين",
                        subtitle = "إضافة وتعديل ونقل وإيقاف",
                        onClick = {
                            if (user.roleEnum != UserRole.HR) onNavigateToStaff()
                            else onNavigateToEmployeeReports()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_manage_employees"),
                    )
                }
            }

            // Admin Initial Setup Banner (only if structure is empty; employee-focused wording)
            if (user.roleEnum == UserRole.ADMIN && (data.departments.isEmpty() || data.criteria.isEmpty())) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = GoldenAmberContainer),
                        border = BorderStroke(1.2.dp, GoldenAmber),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = GoldenAmberDark)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "تهيئة الهيكل الأولي لتطبيق إنتاج المذاق",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = HomeDarkText,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "اضغط لإنشاء معايير تقييم الموظفين العشرة والهيكل التشغيلي وسياسة الحوافز دفعة واحدة.",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                                color = HomeDarkText.copy(alpha = 0.85f),
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onSeedInitialData,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HomeMaroon),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("seed_initial_data_button"),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                                } else {
                                    Text(
                                        text = "تهيئة المعايير والهيكل الآن",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pending Account Approval Alert for Admin
            if (user.roleEnum == UserRole.ADMIN && pendingUsersCount > 0) {
                item {
                    Surface(
                        onClick = onNavigateToAdmin,
                        shape = RoundedCornerShape(16.dp),
                        color = HomeMaroonSoft,
                        border = BorderStroke(1.dp, HomeMaroon.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_users_alert_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.PendingActions, contentDescription = null, tint = HomeMaroon)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "يوجد ($pendingUsersCount) حساب جديد بانتظار التفعيل وتحديد الصلاحيات.",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                ),
                                color = HomeMaroon,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Below-the-fold Employee Completion Snapshot (strictly employee-focused)
            item {
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الموظفون غير المقيّمين اليوم",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = HomeDarkText,
                        )
                        Text(
                            text = "${data.unevaluatedToday.size} موظف متبقٍ من إجمالي ${data.activeEmployeesCount}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                            color = HomeMutedText,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HomeCardSurface,
                        border = BorderStroke(1.dp, HomeCardBorder),
                    ) {
                        Text(
                            text = "${data.todayCompletionPercent.toInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = HomeMaroon,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            if (data.activeEmployeesCount == 0) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Groups,
                        title = "لا يوجد موظفون مسجلون في نطاقك",
                        message = if (user.roleEnum == UserRole.ADMIN) {
                            "ابدأ بإضافة الموظفين من بطاقة (إدارة الموظفين) لتفعيل التقييم اليومي."
                        } else {
                            "تواصل مع مدير النظام لربط الموظفين بحسابك."
                        },
                    )
                }
            } else if (data.unevaluatedToday.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusPassBg),
                        border = BorderStroke(1.dp, StatusPass.copy(alpha = 0.25f)),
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
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = StatusPass,
                            )
                        }
                    }
                }
            } else {
                items(data.unevaluatedToday.take(5), key = { it.id }) { emp ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = HomeCardSurface,
                        border = BorderStroke(1.dp, HomeCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canEvaluate) {
                                onNavigateToEvaluate(emp)
                            },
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
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = StatusPending,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = emp.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = HomeDarkText,
                                )
                                Text(
                                    text = "المشرف: ${emp.supervisorName}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                                    color = HomeMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (canEvaluate) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = HomeMaroonSoft,
                                ) {
                                    Text(
                                        text = "قيّم الآن",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = HomeMaroon,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(6.dp)) }
        }
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            containerColor = HomeCardSurface,
            title = {
                Text(
                    text = "بيانات الحساب",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = HomeDarkText,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الاسم: ${user.displayName}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = CairoFontFamily), color = HomeDarkText)
                    Text("البريد: ${user.email}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily), color = HomeMutedText)
                    Text(
                        text = "الدور: ${user.roleEnum.labelAr}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold),
                        color = HomeMaroon,
                    )
                    Text(
                        text = "التاريخ: ${data.todayDate}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                        color = HomeMutedText,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAccountDialog = false; onSignOut() },
                    colors = ButtonDefaults.buttonColors(containerColor = HomeMaroon),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تسجيل الخروج", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("إغلاق", fontFamily = CairoFontFamily, color = HomeMutedText)
                }
            },
        )
    }
}

@Composable
private fun EmployeeActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = HomeCardSurface,
        border = BorderStroke(1.dp, HomeCardBorder),
        shadowElevation = 2.dp,
        modifier = modifier.height(156.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(HomeMaroonSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = HomeMaroon,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = HomeDarkText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                    ),
                    color = HomeMutedText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(HomeMaroon),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun WideEmployeeActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = HomeCardSurface,
        border = BorderStroke(1.dp, HomeCardBorder),
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HomeMaroonSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = HomeMaroon,
                        modifier = Modifier.size(25.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                        ),
                        color = HomeDarkText,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = TajawalFontFamily,
                            fontSize = 12.sp,
                        ),
                        color = HomeMutedText,
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(HomeMaroon),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
