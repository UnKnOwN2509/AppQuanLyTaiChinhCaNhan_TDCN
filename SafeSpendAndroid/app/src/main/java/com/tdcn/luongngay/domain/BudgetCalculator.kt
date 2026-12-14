package com.tdcn.luongngay.domain

import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.BudgetSnapshot
import com.tdcn.luongngay.model.MonthBudgetState
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionStatus
import com.tdcn.luongngay.model.TransactionType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object BudgetCalculator {

    const val MIN_SAFE_FLOOR_VND = 10_000L
    const val LARGE_ALLOWANCE_THRESHOLD_VND = 1_000_000L
    const val SAFE_BATTERY_THRESHOLD_PCT = 50
    const val CAUTION_BATTERY_THRESHOLD_PCT = 20
    const val DEFAULT_MEAL_PRICE_VND = 30_000L

    fun computeSnapshot(state: MonthBudgetState): BudgetSnapshot {
        val totalDays = max(1, state.totalDaysInMonth)
        val currentDay = state.currentDayOfMonth.coerceIn(1, totalDays)
        val remainingDaysIncludingToday = max(1, totalDays - currentDay + 1)

        val disposableMonthPool = max(0L, state.monthlyAllowanceVnd - state.totalFixedVnd)
        val standardDaily = max(MIN_SAFE_FLOOR_VND, disposableMonthPool / totalDays)

        val remainingBeforeToday = max(0L, disposableMonthPool - state.priorDaysPersonalSpentVnd)
        val todayAllowance = max(MIN_SAFE_FLOOR_VND, remainingBeforeToday / remainingDaysIncludingToday)
        val todayRemaining = todayAllowance - state.todayPersonalSpentVnd

        val remainingMonthPool = max(0L, remainingBeforeToday - state.todayPersonalSpentVnd)

        val rawPercent = ((todayRemaining.toDouble() / max(1L, todayAllowance).toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val level = when {
            todayRemaining < 0 || rawPercent < CAUTION_BATTERY_THRESHOLD_PCT -> BatteryLevel.OVER_LIMIT
            rawPercent <= SAFE_BATTERY_THRESHOLD_PCT -> BatteryLevel.CAUTION
            else -> BatteryLevel.SAFE
        }

        val mealPrice = max(1_000L, state.mealUnitPriceVnd)
        val meals = max(0.0, todayRemaining.toDouble() / mealPrice.toDouble())

        val timeElapsedPct = ((currentDay.toDouble() / totalDays.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        val totalPersonalSpent = state.priorDaysPersonalSpentVnd + state.todayPersonalSpentVnd
        val budgetSpentPct = if (disposableMonthPool <= 0L) 100 else {
            ((totalPersonalSpent.toDouble() / disposableMonthPool.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        }

        return BudgetSnapshot(
            disposableMonthPoolVnd = disposableMonthPool,
            remainingMonthPoolVnd = remainingMonthPool,
            remainingDaysInMonth = remainingDaysIncludingToday,
            standardDailyAllowanceVnd = standardDaily,
            todayDailyAllowanceVnd = todayAllowance,
            todayRemainingVnd = todayRemaining,
            batteryPercent = rawPercent,
            batteryLevel = level,
            mealEquivalent = meals,
            timeElapsedPercent = timeElapsedPct,
            budgetSpentPercent = budgetSpentPct,
            burnRateWarning = budgetSpentPct > timeElapsedPct + 5
        )
    }

    fun applyTransaction(
        state: MonthBudgetState,
        record: TransactionRecord
    ): Pair<MonthBudgetState, TransactionRecord> {
        return when (record.type) {
            TransactionType.INCOME -> {
                val updated = state.copy(
                    monthlyAllowanceVnd = state.monthlyAllowanceVnd + record.amountVnd,
                    needsAllowanceSetupPrompt = state.needsAllowanceSetupPrompt ||
                        record.amountVnd >= LARGE_ALLOWANCE_THRESHOLD_VND
                )
                updated to record
            }

            TransactionType.EXPENSE -> {
                if (state.nextExpenseIsSplitBill) {
                    val splitRecord = record.copy(
                        status = TransactionStatus.PENDING_SPLIT,
                        splitExpiresAtMillis = record.timestampMillis + 24L * 60L * 60L * 1000L
                    )
                    val updated = state.copy(nextExpenseIsSplitBill = false)
                    updated to splitRecord
                } else {
                    val updated = state.copy(
                        todayPersonalSpentVnd = state.todayPersonalSpentVnd + record.amountVnd
                    )
                    updated to record
                }
            }
        }
    }

    /**
     * Khoi 4: Tu dong can bang ngan sach luc 00:00 ngay moi (Guilt-free Recalibration).
     * Neu hom qua chi vuot dinh muc (delta > 0), chia deu nhe phan vuot chi cho cac ngay con lai
     * va dam bao dinh muc ngay moi luon >= MIN_SAFE_FLOOR_VND (10.000d) de khong gay hoang loan tam ly.
     */
    fun rolloverToNewDay(
        state: MonthBudgetState,
        newDayOfMonth: Int = (state.currentDayOfMonth + 1).coerceAtMost(state.totalDaysInMonth)
    ): MonthBudgetState {
        val beforeSnapshot = computeSnapshot(state)
        val delta = max(0L, state.todayPersonalSpentVnd - beforeSnapshot.todayDailyAllowanceVnd)
        val remainingDaysFromTomorrow = max(1, state.totalDaysInMonth - newDayOfMonth + 1)
        val perDayAdjustment = if (delta > 0L) max(1_000L, delta / remainingDaysFromTomorrow) else 0L

        return state.copy(
            priorDaysPersonalSpentVnd = state.priorDaysPersonalSpentVnd + state.todayPersonalSpentVnd,
            todayPersonalSpentVnd = 0L,
            currentDayOfMonth = newDayOfMonth,
            lastRecalibrationDeltaVnd = delta,
            lastRecalibrationPerDayVnd = perDayAdjustment
        )
    }

    /**
     * Noi dung nhac nhe tai diem cham mo app ngan hang, luon tich cuc va khong phan xet.
     */
    fun buildCognitivePauseMessage(snapshot: BudgetSnapshot): String {
        return if (snapshot.todayRemainingVnd >= 0L) {
            "Hôm nay bạn còn ${formatVnd(snapshot.todayRemainingVnd)} an toàn (~ ${formatMeals(snapshot.mealEquivalent)} suất cơm cuối tháng)."
        } else {
            "Hôm nay bạn đã vượt ${formatVnd(-snapshot.todayRemainingVnd)} • Khoản chi thêm sẽ được san đều nhẹ sang các ngày còn lại, bạn cứ bình tĩnh cân nhắc nhé!"
        }
    }

    fun formatVnd(amount: Long): String {
        val formatter = NumberFormat.getInstance(Locale("vi", "VN"))
        return "${formatter.format(amount)}đ"
    }

    fun formatMeals(meals: Double): String {
        return String.format(Locale.US, "%.1f", meals)
    }
}
