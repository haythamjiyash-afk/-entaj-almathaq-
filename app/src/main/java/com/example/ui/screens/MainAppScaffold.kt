package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.dp
import com.example.data.Employee
import com.example.data.SyncState
import com.example.data.UserRole
import com.example.ui.components.OfficialLogoImage
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.YemeniCrimson
import com.example.ui.theme.YemeniCrimsonContainer
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.ProductionViewModel

enum class AppDest(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    DASHBOARD("dashboard", "الرئيسية", Icons.Default.Dashboard),
    EVALUATIONS("evaluations", "التقييم", Icons.Default.CheckCircle),
    STAFF("staff", "الفريق", Icons.Default.Groups),
    REPORTS("reports", "التقارير", Icons.AutoMirrored.Filled.Assignment),
    INCENTIVES("incentives", "الحوافز", Icons.Default.EmojiEvents),
    ADMIN("admin", "الإدارة", Icons.Default.AdminPanelSettings),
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
    val snackbarHostState = remember { SnackbarHostState() }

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (currentDest != AppDest.DASHBOARD) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PureWhite,
                            titleContentColor = YemeniCrimson,
                            actionIconContentColor = YemeniCrimson,
                            navigationIconContentColor = YemeniCrimson,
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
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = currentDest.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        destinations.forEach { dest ->
                            NavigationBarItem(
                                selected = currentDest == dest,
                                onClick = { currentDest = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = YemeniCrimson,
                                    selectedTextColor = YemeniCrimson,
                                    indicatorColor = YemeniCrimsonContainer,
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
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
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        destinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDest == dest,
                                onClick = { currentDest = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDest) {
                        AppDest.DASHBOARD -> DashboardScreen(
                            data = data,
                            isBusy = isBusy,
                            onSeedInitialData = { viewModel.seedInitialStructure(data.currentUser) },
                            onNavigateToEvaluate = { emp ->
                                evaluateTarget = emp
                                if (AppDest.EVALUATIONS in destinations) currentDest = AppDest.EVALUATIONS
                            },
                            onNavigateToReports = { currentDest = AppDest.REPORTS },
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
        modifier = Modifier.padding(end = 4.dp).testTag("cloud_sync_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = syncState.labelAr,
                tint = fg,
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = when (syncState) {
                    SyncState.SYNCED -> "سحابي"
                    SyncState.SYNCING -> "مزامنة"
                    SyncState.OFFLINE_CACHE -> "محلي"
                    SyncState.ERROR -> "خطأ"
                },
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
