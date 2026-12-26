package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Employee
import com.example.data.SyncState
import com.example.data.UserRole
import com.example.ui.components.OfficialLogoImage
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardSurface
import com.example.ui.theme.HomeCreamBg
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
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.ProductionViewModel

enum class AppDest(val route: String, val label: String) {
    DASHBOARD("dashboard", "الرئيسية"),
    EVALUATIONS("evaluations", "تقييم الموظفين اليومي"),
    STAFF("staff", "إدارة الموظفين"),
    REPORTS("reports", "التقارير والتحليلات"),
    INCENTIVES("incentives", "ترشيح الحوافز"),
    ADMIN("admin", "الإدارة والصلاحيات"),
}

private enum class BottomNavTab {
    HOME,
    NOTIFICATIONS,
    PAST_REPORTS,
    MORE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    data: DashboardData,
    viewModel: ProductionViewModel,
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onSignOut: () -> Unit,
) {
    val role = data.currentUser.roleEnum
    val destinations = remember(role) {
        when (role) {
            UserRole.ADMIN -> listOf(AppDest.DASHBOARD, AppDest.EVALUATIONS, AppDest.STAFF, AppDest.REPORTS, AppDest.INCENTIVES, AppDest.ADMIN)
            UserRole.PRODUCTION_MANAGER -> listOf(AppDest.DASHBOARD, AppDest.STAFF, AppDest.REPORTS, AppDest.INCENTIVES, AppDest.ADMIN)
            UserRole.HR -> listOf(AppDest.DASHBOARD, AppDest.REPORTS, AppDest.INCENTIVES, AppDest.ADMIN)
            UserRole.SUPERVISOR -> listOf(AppDest.DASHBOARD, AppDest.EVALUATIONS, AppDest.STAFF, AppDest.REPORTS, AppDest.INCENTIVES)
        }
    }

    var currentDest by remember { mutableStateOf(AppDest.DASHBOARD) }
    var evaluateTarget by remember { mutableStateOf<Employee?>(null) }
    var reportsInitialTab by remember { mutableStateOf<Int?>(null) }
    var viewingPastReports by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val pendingUsersCount = remember(data.users, role) {
        if (role == UserRole.ADMIN) data.users.count { it.accountStatus == "PENDING" } else 0
    }
    val pendingIncentivesCount = remember(data.incentives) {
        data.incentives.count { it.status == "NOMINATED" || it.status == "UNDER_REVIEW" }
    }
    val notificationCount = data.unevaluatedToday.size + pendingUsersCount + pendingIncentivesCount

    val activeBottomTab = when {
        showNotificationsSheet -> BottomNavTab.NOTIFICATIONS
        showMenuSheet -> BottomNavTab.MORE
        currentDest == AppDest.REPORTS && viewingPastReports -> BottomNavTab.PAST_REPORTS
        currentDest == AppDest.DASHBOARD -> BottomNavTab.HOME
        else -> BottomNavTab.MORE
    }

    // Return to Dashboard on system Back from secondary tabs
    BackHandler(enabled = currentDest != AppDest.DASHBOARD) {
        currentDest = AppDest.DASHBOARD
    }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onClearFeedback()
        }
    }

    LaunchedEffect(destinations) {
        if (currentDest !in destinations) currentDest = AppDest.DASHBOARD
    }

    val openPastReports: () -> Unit = {
        showMenuSheet = false
        showNotificationsSheet = false
        viewingPastReports = true
        reportsInitialTab = if (role != UserRole.SUPERVISOR) 3 else 0
        currentDest = AppDest.REPORTS
    }

    val openReportsTab0: () -> Unit = {
        showMenuSheet = false
        showNotificationsSheet = false
        viewingPastReports = false
        reportsInitialTab = 0
        currentDest = AppDest.REPORTS
    }

    val onBottomTabClick: (BottomNavTab) -> Unit = { tab ->
        when (tab) {
            BottomNavTab.HOME -> {
                showMenuSheet = false
                showNotificationsSheet = false
                currentDest = AppDest.DASHBOARD
            }
            BottomNavTab.NOTIFICATIONS -> {
                showMenuSheet = false
                showNotificationsSheet = true
            }
            BottomNavTab.PAST_REPORTS -> openPastReports()
            BottomNavTab.MORE -> {
                showNotificationsSheet = false
                showMenuSheet = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = HomeCreamBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (currentDest != AppDest.DASHBOARD) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = HomeTopBarCream,
                            titleContentColor = HomeDarkText,
                            actionIconContentColor = HomeMaroon,
                            navigationIconContentColor = HomeMaroon,
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { currentDest = AppDest.DASHBOARD },
                                modifier = Modifier.testTag("top_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة للرئيسية")
                            }
                        },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OfficialLogoImage(
                                    size = 34.dp,
                                    cornerRadius = 8.dp,
                                    borderColor = HomeCardBorder,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = currentDest.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp,
                                            lineHeight = 19.sp,
                                        ),
                                        color = HomeDarkText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "إنتاج المذاق • ${role.labelAr}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 10.5.sp,
                                        ),
                                        color = HomeMaroon,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        actions = {
                            SyncStatusPill(syncState = data.syncState)
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "تسجيل الخروج")
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    MaroonBottomBar(
                        activeTab = activeBottomTab,
                        notificationCount = notificationCount,
                        onSelectTab = onBottomTabClick,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (currentDest == AppDest.DASHBOARD) Modifier.statusBarsPadding() else Modifier),
            ) {
                if (useRail) {
                    MaroonNavRail(
                        activeTab = activeBottomTab,
                        notificationCount = notificationCount,
                        onSelectTab = onBottomTabClick,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    when (currentDest) {
                        AppDest.DASHBOARD -> DashboardScreen(
                            data = data,
                            isBusy = isBusy,
                            onSeedInitialData = { viewModel.seedInitialStructure(data.currentUser) },
                            onOpenMenu = { showMenuSheet = true },
                            onNavigateToEvaluate = { emp ->
                                evaluateTarget = emp
                                if (AppDest.EVALUATIONS in destinations) currentDest = AppDest.EVALUATIONS
                            },
                            onNavigateToAnalyticsReports = openReportsTab0,
                            onNavigateToEmployeeReports = openReportsTab0,
                            onNavigateToStaff = {
                                if (AppDest.STAFF in destinations) currentDest = AppDest.STAFF
                            },
                            onNavigateToIncentives = { currentDest = AppDest.INCENTIVES },
                            onNavigateToAdmin = {
                                if (AppDest.ADMIN in destinations) currentDest = AppDest.ADMIN
                            },
                            onSignOut = onSignOut,
                        )

                        AppDest.EVALUATIONS -> EvaluationsScreen(
                            data = data,
                            isBusy = isBusy,
                            initialEmployee = evaluateTarget,
                            onConsumeInitialEmployee = { evaluateTarget = null },
                            onSubmitEvaluation = { emp, date, results, notes, ok ->
                                viewModel.submitEvaluation(data.currentUser, emp, date, results, notes, ok)
                            },
                            onUpdateEvaluation = { eval, results, notes, reason, ok ->
                                viewModel.updateEvaluation(data.currentUser, eval, results, notes, reason, ok)
                            },
                        )

                        AppDest.STAFF -> StaffScreen(
                            data = data,
                            onAddEmployee = { num, name, dept, date ->
                                viewModel.addEmployee(data.currentUser, num, name, dept, date)
                            },
                            onUpdateEmployee = { emp, num, name, date, active, reason ->
                                viewModel.updateEmployee(data.currentUser, emp, num, name, date, active, reason)
                            },
                            onTransferEmployee = { emp, dept, reason ->
                                viewModel.transferEmployee(data.currentUser, emp, dept, reason)
                            },
                            onSaveDepartment = { id, name, supId, supName, active, order ->
                                val prevActive = id?.let { targetId -> data.departments.firstOrNull { it.id == targetId }?.active }
                                viewModel.saveDepartment(data.currentUser, id, name, supId, supName, active, order, data.employees, prevActive)
                            },
                        )

                        AppDest.REPORTS -> ReportsScreen(
                            data = data,
                            initialTab = reportsInitialTab,
                            onConsumeInitialTab = { reportsInitialTab = null },
                            onSaveReport = { monthKey, title, scopeLabel, totalEmps, totalEvals, avgPct, topDept, topEmp, summary ->
                                viewModel.saveMonthlyReport(
                                    data.currentUser,
                                    monthKey,
                                    title,
                                    scopeLabel,
                                    totalEmps,
                                    totalEvals,
                                    avgPct,
                                    topDept,
                                    topEmp,
                                    summary,
                                )
                            },
                        )

                        AppDest.INCENTIVES -> IncentivesScreen(
                            data = data,
                            onNominate = { report, rec, amount ->
                                viewModel.nominateForIncentive(data.currentUser, report, data.currentMonth, rec, amount)
                            },
                            onDecide = { inc, status, reason ->
                                viewModel.decideIncentive(data.currentUser, inc, status, reason)
                            },
                            onAddNote = { inc, note, moveToReview ->
                                viewModel.addIncentiveNote(data.currentUser, inc, note, moveToReview)
                            },
                        )

                        AppDest.ADMIN -> AdminScreen(
                            data = data,
                            onUpdateUser = { target, r, s, deptIds ->
                                viewModel.updateUserRoleAndStatus(data.currentUser, target, r, s, deptIds, data.departments, data.employees)
                            },
                            onSaveCriterion = { id, order, title, desc, active ->
                                val prevActive = id?.let { targetId -> data.criteria.firstOrNull { it.id == targetId }?.active }
                                viewModel.saveCriterion(data.currentUser, id, order, title, desc, active, prevActive)
                            },
                            onSavePolicy = { policy ->
                                viewModel.savePolicy(data.currentUser, policy)
                            },
                        )
                    }
                }
            }
        }
    }

    // "القائمة" / "المزيد" Sheet: full role-aware navigation + sync status + sign out
    if (showMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HomeCardSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "القائمة الرئيسية",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = HomeDarkText,
                        )
                        Text(
                            text = "${data.currentUser.displayName} • ${role.labelAr}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                            color = HomeMutedText,
                        )
                    }
                    SyncStatusPill(syncState = data.syncState)
                }

                HorizontalDivider(color = HomeDivider)

                if (AppDest.EVALUATIONS in destinations) {
                    MenuSheetRow(
                        icon = Icons.Outlined.FactCheck,
                        title = "تقييم الموظفين اليومي",
                        subtitle = "إدخال أو مراجعة تقييم اليوم",
                        onClick = { showMenuSheet = false; currentDest = AppDest.EVALUATIONS },
                    )
                }
                MenuSheetRow(
                    icon = Icons.Outlined.Analytics,
                    title = "التقارير والتحليلات",
                    subtitle = "أداء الموظفين والمنشأة",
                    onClick = openReportsTab0,
                )
                MenuSheetRow(
                    icon = Icons.Outlined.History,
                    title = "تقارير سابقة",
                    subtitle = if (role != UserRole.SUPERVISOR) "الأرشيف الشهري (${data.savedReports.size})" else "مراجعة الأشهر السابقة",
                    onClick = openPastReports,
                )
                MenuSheetRow(
                    icon = Icons.Outlined.EmojiEvents,
                    title = "ترشيح الحوافز",
                    subtitle = "كشف ومراجعات الحوافز",
                    onClick = { showMenuSheet = false; currentDest = AppDest.INCENTIVES },
                )
                if (AppDest.STAFF in destinations) {
                    MenuSheetRow(
                        icon = Icons.Outlined.Badge,
                        title = "إدارة الموظفين",
                        subtitle = "إضافة وتعديل ونقل وإيقاف",
                        onClick = { showMenuSheet = false; currentDest = AppDest.STAFF },
                    )
                }
                if (AppDest.ADMIN in destinations) {
                    MenuSheetRow(
                        icon = Icons.Default.AdminPanelSettings,
                        title = "الإدارة والصلاحيات",
                        subtitle = "المستخدمون والمعايير والسياسات وسجل النشاط",
                        onClick = { showMenuSheet = false; currentDest = AppDest.ADMIN },
                    )
                }

                HorizontalDivider(color = HomeDivider)

                Surface(
                    onClick = { showMenuSheet = false; onSignOut() },
                    shape = RoundedCornerShape(14.dp),
                    color = StatusFailBg,
                    border = BorderStroke(1.dp, StatusFail.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("menu_sign_out_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StatusFail, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تسجيل الخروج",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = StatusFail,
                        )
                    }
                }
            }
        }
    }

    // "الإشعارات" Sheet: Live operational alerts derived from real Firestore streams
    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HomeCardSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "الإشعارات والتنبيهات",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = HomeDarkText,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HomeMaroonSoft,
                    ) {
                        Text(
                            text = "$notificationCount تنبيه",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = HomeMaroon,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                HorizontalDivider(color = HomeDivider)

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (pendingUsersCount > 0) {
                        item {
                            NotificationItemCard(
                                icon = Icons.Default.PendingActions,
                                tint = HomeMaroon,
                                bg = HomeMaroonSoft,
                                title = "طلبات تفعيل حسابات جديدة",
                                message = "يوجد ($pendingUsersCount) حساب بانتظار اعتماد الدور والصلاحيات.",
                                onClick = {
                                    showNotificationsSheet = false
                                    if (AppDest.ADMIN in destinations) currentDest = AppDest.ADMIN
                                },
                            )
                        }
                    }

                    if (data.unevaluatedToday.isNotEmpty()) {
                        item {
                            NotificationItemCard(
                                icon = Icons.Outlined.FactCheck,
                                tint = StatusPending,
                                bg = StatusPendingBg,
                                title = "موظفون غير مقيّمين اليوم",
                                message = "متبقٍ (${data.unevaluatedToday.size}) موظف من إجمالي ${data.activeEmployeesCount} موظف نشط.",
                                onClick = {
                                    showNotificationsSheet = false
                                    if (AppDest.EVALUATIONS in destinations) {
                                        evaluateTarget = data.unevaluatedToday.firstOrNull()
                                        currentDest = AppDest.EVALUATIONS
                                    } else {
                                        openReportsTab0()
                                    }
                                },
                            )
                        }
                    }

                    if (pendingIncentivesCount > 0) {
                        item {
                            NotificationItemCard(
                                icon = Icons.Outlined.EmojiEvents,
                                tint = GoldenAmberDark,
                                bg = GoldenAmberContainer,
                                title = "ترشيحات حوافز قيد المراجعة",
                                message = "يوجد ($pendingIncentivesCount) ترشيح حافز ينتظر المتابعة أو القرار.",
                                onClick = {
                                    showNotificationsSheet = false
                                    currentDest = AppDest.INCENTIVES
                                },
                            )
                        }
                    }

                    if (data.auditLogs.isNotEmpty()) {
                        items(data.auditLogs.take(4), key = { it.id }) { log ->
                            NotificationItemCard(
                                icon = Icons.Outlined.Notifications,
                                tint = HomeMutedText,
                                bg = HomeCreamBg,
                                title = log.actorName.ifBlank { log.actorRole },
                                message = log.summary,
                                onClick = {
                                    showNotificationsSheet = false
                                    if (AppDest.ADMIN in destinations) currentDest = AppDest.ADMIN
                                },
                            )
                        }
                    }

                    if (notificationCount == 0 && data.auditLogs.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد تنبيهات جديدة حالياً. جميع المهام محدثة.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = TajawalFontFamily),
                                color = HomeMutedText,
                                modifier = Modifier.padding(vertical = 18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MaroonBottomBar(
    activeTab: BottomNavTab,
    notificationCount: Int,
    onSelectTab: (BottomNavTab) -> Unit,
) {
    Surface(
        color = HomeMaroon,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = HomeGoldBorder.copy(alpha = 0.45f), thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MaroonBottomBarItem(
                    label = "الرئيسية",
                    icon = if (activeTab == BottomNavTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                    selected = activeTab == BottomNavTab.HOME,
                    badgeCount = 0,
                    onClick = { onSelectTab(BottomNavTab.HOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_dashboard"),
                )
                MaroonBottomBarItem(
                    label = "الإشعارات",
                    icon = if (activeTab == BottomNavTab.NOTIFICATIONS) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                    selected = activeTab == BottomNavTab.NOTIFICATIONS,
                    badgeCount = notificationCount,
                    onClick = { onSelectTab(BottomNavTab.NOTIFICATIONS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_notifications"),
                )
                MaroonBottomBarItem(
                    label = "تقارير سابقة",
                    icon = Icons.Outlined.History,
                    selected = activeTab == BottomNavTab.PAST_REPORTS,
                    badgeCount = 0,
                    onClick = { onSelectTab(BottomNavTab.PAST_REPORTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_past_reports"),
                )
                MaroonBottomBarItem(
                    label = "المزيد",
                    icon = Icons.Default.Menu,
                    selected = activeTab == BottomNavTab.MORE,
                    badgeCount = 0,
                    onClick = { onSelectTab(BottomNavTab.MORE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_more"),
                )
            }
        }
    }
}

@Composable
private fun MaroonBottomBarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) HomeGold else PureWhite.copy(alpha = 0.88f)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(23.dp),
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(HomeGold),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                        ),
                        color = HomeMaroonDeep,
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = CairoFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 30.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) HomeGold else Color.Transparent),
        )
    }
}

@Composable
private fun MaroonNavRail(
    activeTab: BottomNavTab,
    notificationCount: Int,
    onSelectTab: (BottomNavTab) -> Unit,
) {
    NavigationRail(
        containerColor = HomeMaroon,
        modifier = Modifier.fillMaxHeight(),
    ) {
        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = HomeGold,
            selectedTextColor = HomeGold,
            unselectedIconColor = PureWhite.copy(alpha = 0.85f),
            unselectedTextColor = PureWhite.copy(alpha = 0.85f),
            indicatorColor = HomeMaroonDeep,
        )
        NavigationRailItem(
            selected = activeTab == BottomNavTab.HOME,
            onClick = { onSelectTab(BottomNavTab.HOME) },
            icon = { Icon(if (activeTab == BottomNavTab.HOME) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "الرئيسية") },
            label = { Text("الرئيسية", fontFamily = CairoFontFamily, maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("rail_dashboard"),
        )
        NavigationRailItem(
            selected = activeTab == BottomNavTab.NOTIFICATIONS,
            onClick = { onSelectTab(BottomNavTab.NOTIFICATIONS) },
            icon = { Icon(if (activeTab == BottomNavTab.NOTIFICATIONS) Icons.Filled.Notifications else Icons.Outlined.Notifications, contentDescription = "الإشعارات") },
            label = { Text(if (notificationCount > 0) "الإشعارات ($notificationCount)" else "الإشعارات", fontFamily = CairoFontFamily, maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("rail_notifications"),
        )
        NavigationRailItem(
            selected = activeTab == BottomNavTab.PAST_REPORTS,
            onClick = { onSelectTab(BottomNavTab.PAST_REPORTS) },
            icon = { Icon(Icons.Outlined.History, contentDescription = "تقارير سابقة") },
            label = { Text("تقارير سابقة", fontFamily = CairoFontFamily, maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("rail_past_reports"),
        )
        NavigationRailItem(
            selected = activeTab == BottomNavTab.MORE,
            onClick = { onSelectTab(BottomNavTab.MORE) },
            icon = { Icon(Icons.Default.Menu, contentDescription = "المزيد") },
            label = { Text("المزيد", fontFamily = CairoFontFamily, maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("rail_more"),
        )
    }
}

@Composable
private fun MenuSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HomeCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HomeMaroonSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = HomeMaroon, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = HomeDarkText,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                    color = HomeMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = HomeMaroon)
        }
    }
}

@Composable
private fun NotificationItemCard(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    message: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HomeCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = HomeDarkText,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                    color = HomeMutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = HomeMutedText)
        }
    }
}

@Composable
private fun SyncStatusPill(syncState: SyncState) {
    val (bg, fg, icon) = when (syncState) {
        SyncState.SYNCED -> Triple(StatusPassBg, StatusPass, Icons.Default.CloudDone)
        SyncState.SYNCING -> Triple(GoldenAmberContainer, GoldenAmberDark, Icons.Default.CloudSync)
        SyncState.OFFLINE_CACHE -> Triple(GoldenAmberContainer, GoldenAmberDark, Icons.Default.CloudOff)
        SyncState.ERROR -> Triple(StatusFailBg, StatusFail, Icons.Default.CloudOff)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier
            .padding(end = 4.dp)
            .testTag("cloud_sync_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = syncState.labelAr,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = when (syncState) {
                    SyncState.SYNCED -> "سحابي"
                    SyncState.SYNCING -> "مزامنة"
                    SyncState.OFFLINE_CACHE -> "محلي"
                    SyncState.ERROR -> "خطأ"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairoFontFamily),
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
