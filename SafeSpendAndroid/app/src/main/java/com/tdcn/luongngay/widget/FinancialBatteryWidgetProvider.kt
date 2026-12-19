package com.tdcn.luongngay.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import com.tdcn.luongngay.MainActivity
import com.tdcn.luongngay.R
import com.tdcn.luongngay.data.BudgetRepository
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.model.BatteryLevel

class FinancialBatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FinancialBatteryWidgetProvider::class.java))
            onUpdate(context, manager, ids)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.tdcn.luongngay.ACTION_REFRESH_WIDGET"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FinancialBatteryWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateSingleWidget(context, manager, id)
                }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val uiState = BudgetRepository.getInstance(context).uiState.value
            val budget = uiState.budgetState
            val snapshot = uiState.snapshot
            val views = RemoteViews(context.packageName, R.layout.widget_financial_battery)

            val (statusLabel, accentColor) = when {
                snapshot.isInMonthlyDebt -> "DƯ NỢ" to Color.parseColor("#EA580C")
                snapshot.batteryLevel == BatteryLevel.SAFE -> "AN TOÀN (${snapshot.batteryPercent}%)" to Color.parseColor("#16A34A")
                snapshot.batteryLevel == BatteryLevel.CAUTION -> "CẨN TRỌNG (${snapshot.batteryPercent}%)" to Color.parseColor("#D97706")
                else -> "VƯỢT MỨC (${snapshot.batteryPercent}%)" to Color.parseColor("#EA580C")
            }

            views.setTextViewText(R.id.widget_status_badge, statusLabel)
            views.setTextColor(R.id.widget_status_badge, accentColor)

            val amountText = when {
                snapshot.isInMonthlyDebt -> "Dư nợ ${BudgetCalculator.formatVnd(snapshot.monthlyDebtVnd)}"
                snapshot.todayRemainingVnd >= 0L -> BudgetCalculator.formatVnd(snapshot.todayRemainingVnd)
                else -> "Vượt ${BudgetCalculator.formatVnd(-snapshot.todayRemainingVnd)}"
            }
            views.setTextViewText(R.id.widget_amount, amountText)
            val subtitle = when {
                snapshot.isInMonthlyDebt ->
                    "Đang dư nợ ${BudgetCalculator.formatVnd(snapshot.monthlyDebtVnd)} so với ngân sách tháng"
                snapshot.isOverDailyLimit ->
                    "Tiêu nhanh hơn dự kiến • Vượt 100% pin ngày"
                else ->
                    "Pin ngày: ${snapshot.batteryPercent}%"
            }
            views.setTextViewText(R.id.widget_meals, subtitle)
            views.setProgressBar(R.id.widget_battery_bar, 100, snapshot.batteryPercent, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_battery_bar,
                    "setProgressTintList",
                    ColorStateList.valueOf(accentColor)
                )
            }

            val (streakText, streakColor) = if (snapshot.streakAtRisk) {
                when {
                    snapshot.streakRescueDaysRemaining == 2 ->
                        "🔥 Streak ${budget.safeStreakDays} ngày • Còn 2 ngày cứu chuỗi" to Color.parseColor("#D97706")
                    snapshot.streakRescueDaysRemaining == 1 ->
                        "🔥 Streak ${budget.safeStreakDays} ngày • Còn 1 ngày cứu chuỗi" to Color.parseColor("#EA580C")
                    snapshot.streakRescueDaysRemaining == 0 ->
                        "🔥 Streak ${budget.safeStreakDays} ngày • Hạn chót cứu chuỗi!" to Color.parseColor("#EA580C")
                    else ->
                        "⚠️ Vượt >2 ngày • Chuỗi sẽ về 0 lúc 00:00" to Color.parseColor("#EA580C")
                }
            } else {
                val safeColor = if (budget.safeStreakDays > 0) "#16A34A" else "#1D4ED8"
                "🔥 Streak an toàn: ${budget.safeStreakDays} ngày" to Color.parseColor(safeColor)
            }
            views.setTextViewText(R.id.widget_streak, streakText)
            views.setTextColor(R.id.widget_streak, streakColor)

            val launchIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
