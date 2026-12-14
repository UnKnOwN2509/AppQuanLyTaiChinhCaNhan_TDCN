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
    private var lastForegroundPackage: String? = null
    private var lastNotifiedPackage: String? = null
    private var lastNotifiedAtMillis: Long = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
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
                        val fgPkg = detectForegroundPackage(usageStats)
                        if (fgPkg != null && fgPkg != lastForegroundPackage) {
                            lastForegroundPackage = fgPkg
                            val bank = state.bankApps.firstOrNull {
                                it.packageName == fgPkg && it.enabled
                            }
                            val now = System.currentTimeMillis()
                            val outsideCooldown = now > state.budgetState.cooldownUntilMillis
                            val notRecentlyNotifiedSameApp =
                                fgPkg != lastNotifiedPackage || (now - lastNotifiedAtMillis) > 45_000L

                            if (bank != null && outsideCooldown && notRecentlyNotifiedSameApp) {
                                lastNotifiedPackage = fgPkg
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
    private fun detectForegroundPackage(usageStats: UsageStatsManager): String? {
        val now = System.currentTimeMillis()
        val events = usageStats.queryEvents(now - 5_000L, now)
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val POLL_INTERVAL_MS = 1_500L

        fun start(context: Context) {
            val intent = Intent(context, BankAppMonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BankAppMonitorService::class.java))
        }
    }
}
