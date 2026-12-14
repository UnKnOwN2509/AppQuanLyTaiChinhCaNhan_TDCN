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
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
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
import com.tdcn.luongngay.ui.screens.HomeDashboardScreen
import com.tdcn.luongngay.ui.screens.OnboardingScreen
import com.tdcn.luongngay.ui.screens.ShieldMonitorScreen
import com.tdcn.luongngay.ui.screens.VerificationLabScreen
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

                // Cap nhat quyen khi nguoi dung quay lai tu Settings Android
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            permissions = PermissionHelper.checkAll(context)
                            if (permissions.usageStatsGranted && uiState.budgetState.monitorEnabled) {
                                runCatching { BankAppMonitorService.start(context) }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                if (!uiState.budgetState.onboardingCompleted || forceShowOnboarding) {
                    OnboardingScreen(
                        uiState = uiState,
                        permissions = permissions,
                        onQuickPresetAllowance = { allowance, fixed ->
                            repo.updateAllowanceSettings(
                                monthlyAllowance = allowance,
                                fixedRent = fixed,
                                fixedUtilities = 0L,
                                fixedOther = 0L,
                                mealPrice = uiState.budgetState.mealUnitPriceVnd
                            )
                        },
                        onRequestNotificationListener = { PermissionHelper.openNotificationListenerSettings(context) },
                        onRequestUsageStats = { PermissionHelper.openUsageAccessSettings(context) },
                        onRequestPostNotification = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestBatteryOptimization = { PermissionHelper.openBatteryOptimizationSettings(context) },
                        onContinueToApp = {
                            repo.completeOnboarding()
                            forceShowOnboarding = false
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
                                            0 -> "Lương Ngày • Pin Tài Chính"
                                            1 -> "Lá Chắn QR & Ngân Hàng"
                                            else -> "Kiểm Thử • EDP Verification"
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
                                    label = { Text("Pin ngày") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.Default.Shield, contentDescription = null) },
                                    label = { Text("Lá chắn QR") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.Default.Science, contentDescription = null) },
                                    label = { Text("Kiểm thử") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        val shareVerificationLogAction = {
                            val reportText = repo.buildVerificationLogReport()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Nhật ký kiểm thử (EDP Verification) - Lương Ngày")
                                putExtra(Intent.EXTRA_TEXT, reportText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Chia sẻ nhật ký kiểm thử"))
                        }

                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (selectedTab) {
                                0 -> HomeDashboardScreen(
                                    uiState = uiState,
                                    onUpdateAllowance = repo::updateAllowanceSettings,
                                    onDismissSetupPrompt = repo::dismissSetupPrompt,
                                    onSettlePendingSplit = repo::settlePendingSplit,
                                    onQuickDemoExpense = { amount, label ->
                                        repo.addQuickDemoExpense(amount, label)
                                    }
                                )

                                1 -> ShieldMonitorScreen(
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
                                    onToggleBankApp = repo::toggleBankApp,
                                    onClearCooldown = repo::clearCooldown,
                                    onOpenPermissionsSetup = { forceShowOnboarding = true },
                                    onPreviewHeadsUp = {
                                        CognitivePauseNotifier.showCognitivePause(
                                            context,
                                            "MB Bank",
                                            uiState.snapshot
                                        )
                                    }
                                )

                                else -> VerificationLabScreen(
                                    uiState = uiState,
                                    onSimulateNotification = repo::processIncomingNotification,
                                    onTriggerCognitivePause = { bankName ->
                                        CognitivePauseNotifier.showCognitivePause(
                                            context,
                                            bankName,
                                            uiState.snapshot
                                        )
                                    },
                                    onPauseSplitAction = { repo.markNextOrRecentAsSplitBill() },
                                    onPauseCheckOnlyAction = { repo.activateCooldown(10) },
                                    onSimulateOverspend = { pct -> repo.simulateOverspend(pct) },
                                    onSimulateMidnightRollover = {
                                        val msg = repo.simulateMidnightRollover()
                                        if (!msg.isNullOrBlank()) {
                                            CognitivePauseNotifier.showMorningSummary(context, msg)
                                        }
                                    },
                                    onRecordVerificationLog = repo::recordVerificationLog,
                                    onClearVerificationLogs = repo::clearVerificationLogs,
                                    onResetDemo = repo::resetDemoData,
                                    onShareVerificationReport = shareVerificationLogAction
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
