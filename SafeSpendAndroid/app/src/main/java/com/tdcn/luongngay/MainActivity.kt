package com.tdcn.luongngay

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.tdcn.luongngay.data.BudgetRepository
import com.tdcn.luongngay.notification.CognitivePauseNotifier
import com.tdcn.luongngay.service.BankAppMonitorService
import com.tdcn.luongngay.ui.screens.HistoryScreen
import com.tdcn.luongngay.ui.screens.HomeDashboardScreen
import com.tdcn.luongngay.ui.screens.OnboardingScreen
import com.tdcn.luongngay.ui.screens.SettingsScreen
import com.tdcn.luongngay.ui.screens.UpgradeScreen
import com.tdcn.luongngay.ui.theme.LuongNgayTheme
import com.tdcn.luongngay.ui.theme.TextDark
import com.tdcn.luongngay.util.PermissionHelper

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = BudgetRepository.getInstance(applicationContext)

        setContent {
            LuongNgayTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val uiState by repo.uiState.collectAsState()

                var permissions by remember { mutableStateOf(PermissionHelper.checkAll(context)) }
                var forceShowOnboarding by remember { mutableStateOf(false) }
                var selectedTab by remember { mutableIntStateOf(0) }

                val postNotifLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    permissions = PermissionHelper.checkAll(context)
                }

                // Cap nhat quyen va tu dong khoi dong dich vu theo doi khi quay lai app
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            permissions = PermissionHelper.checkAll(context)
                            if (uiState.budgetState.onboardingCompleted &&
                                permissions.usageStatsGranted &&
                                uiState.budgetState.monitorEnabled
                            ) {
                                runCatching { BankAppMonitorService.start(context) }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val requestPostNotif = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionHelper.openFloatingNotificationSettings(context)
                    }
                }

                if (!uiState.budgetState.onboardingCompleted || forceShowOnboarding) {
                    OnboardingScreen(
                        uiState = uiState,
                        permissions = permissions,
                        onRequestNotificationListener = { PermissionHelper.openNotificationListenerSettings(context) },
                        onRequestUsageStats = { PermissionHelper.openUsageAccessSettings(context) },
                        onRequestPostNotification = requestPostNotif,
                        onRequestFloatingNotifSettings = { PermissionHelper.openFloatingNotificationSettings(context) },
                        onRequestOverlayPermission = { PermissionHelper.openOverlayPermissionSettings(context) },
                        onRequestBatteryOptimization = { PermissionHelper.openBatteryOptimizationSettings(context) },
                        onCompleteWithAllowance = { allowance, fixedCosts, refillDay, enableTenPct, priorSpent ->
                            repo.updateAllowanceSettings(
                                monthlyAllowance = allowance,
                                fixedCosts = fixedCosts,
                                budgetRefillDay = refillDay,
                                enableTenPercentSavings = enableTenPct,
                                priorDaysSpent = priorSpent
                            )
                            repo.completeOnboarding()
                            forceShowOnboarding = false
                            selectedTab = 0
                            if (permissions.usageStatsGranted && uiState.budgetState.monitorEnabled) {
                                runCatching { BankAppMonitorService.start(context) }
                            }
                        }
                    )
                } else {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (selectedTab) {
                                            0 -> "SafeSpend • Pin Tài Chính"
                                            1 -> "Lịch Sử Thu Chi"
                                            2 -> "SafeSpend Plus & Pro"
                                            else -> "Cài Đặt"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                            )
                        },
                        bottomBar = {
                            NavigationBar(containerColor = Color.White) {
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = { Icon(Icons.Default.BatteryChargingFull, contentDescription = null) },
                                    label = { Text("Tổng quan") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                                    label = { Text("Lịch sử") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.Default.WorkspacePremium, contentDescription = null) },
                                    label = { Text("Nâng cấp") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 3,
                                    onClick = { selectedTab = 3 },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    label = { Text("Cài đặt") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (selectedTab) {
                                0 -> HomeDashboardScreen(
                                    uiState = uiState,
                                    onUpdateAllowance = repo::updateAllowanceSettings,
                                    onUpdatePriorSpent = repo::updatePriorDaysSpent,
                                    onResolvePendingDebt = repo::resolvePendingDebt,
                                    onDismissRefillPrompt = repo::dismissRefillConfirmPrompt,
                                    onAddSavingsGoal = repo::addSavingsGoal,
                                    onDeleteSavingsGoal = repo::deleteSavingsGoal,
                                    onNavigateToUpgrade = { selectedTab = 2 }
                                )

                                1 -> HistoryScreen(
                                    uiState = uiState,
                                    onAddManualTransaction = { type, amount, note ->
                                        val record = repo.addManualTransaction(type, amount, note)
                                        val latest = repo.uiState.value
                                        if (latest.budgetState.postTransactionNotifEnabled) {
                                            CognitivePauseNotifier.showTransactionUpdatedNotification(
                                                context,
                                                record,
                                                latest.snapshot
                                            )
                                        }
                                    },
                                    onExportCsv = {
                                        val csvText = repo.buildCsvExportReport()
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_SUBJECT, "Báo cáo chi tiêu SafeSpend")
                                            putExtra(Intent.EXTRA_TEXT, csvText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Xuất báo cáo SafeSpend"))
                                    },
                                    onNavigateToUpgrade = { selectedTab = 2 }
                                )

                                2 -> UpgradeScreen(
                                    uiState = uiState,
                                    onSelectTier = repo::setSubscriptionTier
                                )

                                else -> SettingsScreen(
                                    uiState = uiState,
                                    permissions = permissions,
                                    onToggleMonitor = { enabled ->
                                        repo.setMonitorEnabled(enabled)
                                        if (enabled && permissions.usageStatsGranted) {
                                            runCatching { BankAppMonitorService.start(context) }
                                        } else if (!enabled) {
                                            BankAppMonitorService.stop(context)
                                        }
                                    },
                                    onTogglePostTxNotif = repo::setPostTransactionNotifEnabled,
                                    onClearCooldown = repo::clearCooldown,
                                    onRestartMonitorService = {
                                        if (permissions.usageStatsGranted) {
                                            runCatching { BankAppMonitorService.start(context) }
                                        } else {
                                            PermissionHelper.openUsageAccessSettings(context)
                                        }
                                    },
                                    onRequestNotificationListener = { PermissionHelper.openNotificationListenerSettings(context) },
                                    onRequestUsageStats = { PermissionHelper.openUsageAccessSettings(context) },
                                    onRequestPostNotification = requestPostNotif,
                                    onRequestFloatingNotifSettings = { PermissionHelper.openFloatingNotificationSettings(context) },
                                    onRequestOverlayPermission = { PermissionHelper.openOverlayPermissionSettings(context) },
                                    onRequestBatteryOptimization = { PermissionHelper.openBatteryOptimizationSettings(context) },
                                    onPreviewHeadsUp = {
                                        CognitivePauseNotifier.showCognitivePause(
                                            context,
                                            "MB Bank",
                                            uiState.snapshot
                                        )
                                    },
                                    onOpenPermissionsSetup = { forceShowOnboarding = true },
                                    onResetAllData = {
                                        repo.resetAllDataToFreshInstall(context)
                                        selectedTab = 0
                                        forceShowOnboarding = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
