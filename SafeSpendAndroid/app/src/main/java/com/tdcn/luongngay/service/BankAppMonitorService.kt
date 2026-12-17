package com.tdcn.luongngay.service

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import com.tdcn.luongngay.data.BudgetRepository
import com.tdcn.luongngay.notification.CognitivePauseNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BankAppMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var activeForegroundPackage: String? = null
    private var lastQueryMillis: Long = System.currentTimeMillis() - 3_000L
    private var lastNotifiedPackage: String? = null
    private var lastNotifiedAtMillis: Long = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isRunning = true
        startForeground(
            CognitivePauseNotifier.NOTIF_ID_SERVICE,
            CognitivePauseNotifier.buildMonitorServiceNotification(this)
        )
        startPollingLoop()
        return START_STICKY
    }

    private fun startPollingLoop() {
        if (monitorJob?.isActive == true) return
        val usageStats = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val repo = BudgetRepository.getInstance(applicationContext)

        monitorJob = scope.launch {
            while (isActive) {
                if (powerManager.isInteractive) {
                    val state = repo.uiState.value
                    if (state.budgetState.monitorEnabled) {
                        val newlyOpenedPkg = pollNewlyOpenedPackage(usageStats)
                        if (newlyOpenedPkg != null) {
                            val bank = state.bankApps.firstOrNull {
                                it.packageName == newlyOpenedPkg && it.enabled
                            }
                            val now = System.currentTimeMillis()
                            val outsideCooldown = now > state.budgetState.cooldownUntilMillis
                            val notRecentlyNotifiedSameApp =
                                newlyOpenedPkg != lastNotifiedPackage || (now - lastNotifiedAtMillis) > 12_000L

                            if (bank != null && outsideCooldown && notRecentlyNotifiedSameApp) {
                                lastNotifiedPackage = newlyOpenedPkg
                                lastNotifiedAtMillis = now
                                CognitivePauseNotifier.showCognitivePause(
                                    applicationContext,
                                    bank.displayName,
                                    state.snapshot
                                )
                            }
                        }
                    }
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun pollNewlyOpenedPackage(usageStats: UsageStatsManager): String? {
        val now = System.currentTimeMillis()
        val windowStart = maxOf(lastQueryMillis - 500L, now - 10_000L)
        val events = usageStats.queryEvents(windowStart, now)
        lastQueryMillis = now

        val event = UsageEvents.Event()
        var newlyOpenedBankCandidate: String? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    if (pkg != activeForegroundPackage) {
                        activeForegroundPackage = pkg
                        newlyOpenedBankCandidate = pkg
                    }
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    // Chi reset neu quay ve launcher/he thong ma khong bi de boi ACTIVITY_RESUMED moi
                    if (pkg == activeForegroundPackage && newlyOpenedBankCandidate == null) {
                        activeForegroundPackage = null
                    }
                }
            }
        }
        return newlyOpenedBankCandidate
    }

    override fun onDestroy() {
        isRunning = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val POLL_INTERVAL_MS = 1_000L

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, BankAppMonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            isRunning = false
            context.stopService(Intent(context, BankAppMonitorService::class.java))
        }
    }
}
