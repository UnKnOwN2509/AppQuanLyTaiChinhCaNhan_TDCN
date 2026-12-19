package com.tdcn.luongngay.domain

import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.BudgetSnapshot
import com.tdcn.luongngay.model.MonthBudgetState
import com.tdcn.luongngay.model.SavingsGoal
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object BudgetCalculator {

    private const val MIN_SAFE_FLOOR_VND = 10_000L
    const val MAX_STREAK_GRACE_DAYS = 2

    fun computeSnapshot(
        state: MonthBudgetState,
        savingsGoals: List<SavingsGoal> = emptyList()
    ): BudgetSnapshot {
        val cycleLength = max(1, state.cycleLengthDays)
        val refillDay = state.budgetRefillDay.coerceIn(1, cycleLength)
        val currentDay = state.currentDayOfMonth.coerceIn(1, cycleLength)

        val cycleDayElapsed = if (currentDay >= refillDay) {
            (currentDay - refillDay + 1).coerceIn(1, cycleLength)
        } else {
            (cycleLength - refillDay + currentDay + 1).coerceIn(1, cycleLength)
        }
        val remainingDaysIncludingToday = max(1, cycleLength - cycleDayElapsed + 1)

        val cycleBudget = state.monthlyAllowanceVnd + state.cycleExtraIncomeVnd + state.carryOverVnd
        val budgetAfterFixed = max(0L, cycleBudget - state.fixedCostsVnd)
        val suggestedTenPercent = (max(0L, cycleBudget) * 10L) / 100L

        val appliedTenPercent = if (state.enableTenPercentSavings) {
            suggestedTenPercent
        } else {
            0L
        }
        val goalsReserve = savingsGoals.sumOf { it.targetVnd.coerceAtLeast(0L) }
        val totalSavingsReserved = appliedTenPercent + goalsReserve

        val disposableMonthPool = max(0L, budgetAfterFixed - totalSavingsReserved)
        val standardDaily = if (disposableMonthPool <= 0L) {
            0L
        } else {
            max(MIN_SAFE_FLOOR_VND, disposableMonthPool / cycleLength)
        }

        val remainingBeforeToday = max(0L, disposableMonthPool - state.priorDaysPersonalSpentVnd)
        val todayAllowance = if (remainingBeforeToday <= 0L) {
            0L
        } else {
            max(MIN_SAFE_FLOOR_VND, remainingBeforeToday / remainingDaysIncludingToday)
        }
        val todayRemaining = todayAllowance - state.todayPersonalSpentVnd

        val totalPersonalSpent = state.priorDaysPersonalSpentVnd + state.todayPersonalSpentVnd
        val netSpendableRemaining = disposableMonthPool - totalPersonalSpent
        val remainingMonthPool = max(0L, netSpendableRemaining)

        // Kiem tra ngan sach sau chi co dinh con lai co du cho tong muc tieu tiet kiem khong
        val remainingAfterFixedBeforeSavings = max(0L, budgetAfterFixed - totalPersonalSpent)
        val savingsShortfall = max(0L, totalSavingsReserved - remainingAfterFixedBeforeSavings)

        // Du no thang: chi vuot qua 100% ngan sach sau chi co dinh (da an het ca phan tiet kiem)
        val monthlyDebt = max(0L, totalPersonalSpent - budgetAfterFixed)
        val isInMonthlyDebt = monthlyDebt > 0L

        val rawPercent = if (todayAllowance <= 0L) {
            0
        } else {
            ((todayRemaining.toDouble() / todayAllowance.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        }

        val isOverDailyLimit = todayRemaining < 0L
        val level = when {
            isInMonthlyDebt || isOverDailyLimit || rawPercent < 20 -> BatteryLevel.OVER_LIMIT
            rawPercent <= 50 -> BatteryLevel.CAUTION
            else -> BatteryLevel.SAFE
        }

        val timeElapsedPct = ((cycleDayElapsed.toDouble() / cycleLength.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        // Ty le da tieu so voi ngan sach sau chi co dinh (khong gioi han tran 100%)
        val budgetSpentPct = if (budgetAfterFixed <= 0L) {
            if (totalPersonalSpent > 0L) 100 else 0
        } else {
            max(0, ((totalPersonalSpent.toDouble() / budgetAfterFixed.toDouble()) * 100.0).roundToInt())
        }

        val burnRateWarning = budgetSpentPct > timeElapsedPct + 5 ||
            netSpendableRemaining < 0L ||
            isInMonthlyDebt
        val savingsAtRisk = isOverDailyLimit ||
            savingsShortfall > 0L ||
            isInMonthlyDebt ||
            (totalSavingsReserved > 0L && burnRateWarning)

        val overspendCount = state.consecutiveOverspendDays.coerceAtLeast(0)
        val streakAtRisk = state.safeStreakDays > 0 && (overspendCount > 0 || isOverDailyLimit)
        val (streakRescueDaysRemaining, streakRescueMessage) = if (!streakAtRisk) {
            (if (state.safeStreakDays > 0) MAX_STREAK_GRACE_DAYS else 0) to null
        } else {
            when {
                overspendCount == 0 && isOverDailyLimit ->
                    2 to "Còn 2 ngày để cứu chuỗi ${state.safeStreakDays} ngày (giữ an toàn lại trước ngày vượt thứ 3)"
                overspendCount == 1 && !isOverDailyLimit ->
                    1 to "Còn 1 ngày để cứu chuỗi ${state.safeStreakDays} ngày — giữ an toàn hôm nay để bảo toàn chuỗi!"
                overspendCount == 1 && isOverDailyLimit ->
                    1 to "Còn 1 ngày để cứu chuỗi ${state.safeStreakDays} ngày (ngày mai là hạn chót!)"
                overspendCount >= 2 && !isOverDailyLimit ->
                    0 to "Hạn chót hôm nay! Giữ chi tiêu an toàn để cứu chuỗi ${state.safeStreakDays} ngày"
                else ->
                    -1 to "Đã vượt quá 2 ngày liên tiếp — chuỗi ${state.safeStreakDays} ngày sẽ đặt lại về 0 lúc 00:00!"
            }
        }

        return BudgetSnapshot(
            cycleBudgetVnd = cycleBudget,
            budgetAfterFixedVnd = budgetAfterFixed,
            disposableMonthPoolVnd = disposableMonthPool,
            remainingMonthPoolVnd = remainingMonthPool,
            netSpendableRemainingVnd = netSpendableRemaining,
            monthlyDebtVnd = monthlyDebt,
            isInMonthlyDebt = isInMonthlyDebt,
            carryOverVnd = state.carryOverVnd,
            extraIncomeVnd = state.cycleExtraIncomeVnd,
            remainingDaysInMonth = remainingDaysIncludingToday,
            cycleDayElapsed = cycleDayElapsed,
            cycleLengthDays = cycleLength,
            standardDailyAllowanceVnd = standardDaily,
            todayDailyAllowanceVnd = todayAllowance,
            todayRemainingVnd = todayRemaining,
            batteryPercent = rawPercent,
            batteryLevel = level,
            timeElapsedPercent = timeElapsedPct,
            budgetSpentPercent = budgetSpentPct,
            burnRateWarning = burnRateWarning,
            suggestedTenPercentVnd = suggestedTenPercent,
            appliedTenPercentSavingsVnd = appliedTenPercent,
            savingsGoalsTotalVnd = goalsReserve,
            totalSavingsReservedVnd = totalSavingsReserved,
            savingsShortfallVnd = savingsShortfall,
            isOverDailyLimit = isOverDailyLimit,
            savingsAtRisk = savingsAtRisk,
            streakAtRisk = streakAtRisk,
            streakRescueDaysRemaining = streakRescueDaysRemaining,
            streakRescueMessage = streakRescueMessage
        )
    }

    fun applyTransaction(
        state: MonthBudgetState,
        record: TransactionRecord
    ): Pair<MonthBudgetState, TransactionRecord> {
        return when (record.type) {
            TransactionType.INCOME -> {
                val updated = state.copy(
                    cycleExtraIncomeVnd = state.cycleExtraIncomeVnd + record.amountVnd
                )
                updated to record
            }

            TransactionType.EXPENSE -> {
                val updated = state.copy(
                    todayPersonalSpentVnd = state.todayPersonalSpentVnd + record.amountVnd
                )
                updated to record
            }
        }
    }

    /**
     * Tu dong can bang ngan sach luc 00:00 ngay moi va cap nhat chuoi ngay an toan (Streak).
     * Khi cham ngay Refill: cong tien du sang thang sau (carryOverVnd), neu dang no thi luu pendingDebtVnd de hoi nguoi dung.
     */
    fun rolloverToNewDay(
        state: MonthBudgetState,
        newDayOfMonth: Int = if (state.currentDayOfMonth >= state.cycleLengthDays) 1 else state.currentDayOfMonth + 1,
        savingsGoals: List<SavingsGoal> = emptyList()
    ): MonthBudgetState {
        val cycleLength = max(1, state.cycleLengthDays)
        val normalizedNewDay = newDayOfMonth.coerceIn(1, cycleLength)
        val refillDay = state.budgetRefillDay.coerceIn(1, cycleLength)

        val beforeSnapshot = computeSnapshot(state, savingsGoals)
        val delta = max(0L, state.todayPersonalSpentVnd - beforeSnapshot.todayDailyAllowanceVnd)
        val (newStreak, newConsecutiveOverspend) = if (delta == 0L) {
            (state.safeStreakDays + 1) to 0
        } else if (state.safeStreakDays <= 0) {
            0 to 0
        } else {
            val nextOverspend = state.consecutiveOverspendDays.coerceAtLeast(0) + 1
            if (nextOverspend <= MAX_STREAK_GRACE_DAYS) {
                state.safeStreakDays to nextOverspend
            } else {
                0 to 0
            }
        }

        if (normalizedNewDay == refillDay) {
            val leftover = beforeSnapshot.netSpendableRemainingVnd
            val carry = if (leftover > 0L) leftover else 0L
            val debt = beforeSnapshot.monthlyDebtVnd
            return state.copy(
                priorDaysPersonalSpentVnd = 0L,
                todayPersonalSpentVnd = 0L,
                cycleExtraIncomeVnd = 0L,
                carryOverVnd = carry,
                pendingDebtVnd = debt,
                currentDayOfMonth = normalizedNewDay,
                safeStreakDays = newStreak,
                consecutiveOverspendDays = newConsecutiveOverspend,
                lastRecalibrationDeltaVnd = 0L,
                lastRecalibrationPerDayVnd = 0L,
                needsRefillConfirmPrompt = true
            )
        }

        val elapsedNew = if (normalizedNewDay >= refillDay) {
            (normalizedNewDay - refillDay + 1).coerceIn(1, cycleLength)
        } else {
            (cycleLength - refillDay + normalizedNewDay + 1).coerceIn(1, cycleLength)
        }
        val remainingDaysFromTomorrow = max(1, cycleLength - elapsedNew + 1)
        val perDayAdjustment = if (delta > 0L) max(1_000L, delta / remainingDaysFromTomorrow) else 0L

        return state.copy(
            priorDaysPersonalSpentVnd = state.priorDaysPersonalSpentVnd + state.todayPersonalSpentVnd,
            todayPersonalSpentVnd = 0L,
            currentDayOfMonth = normalizedNewDay,
            safeStreakDays = newStreak,
            consecutiveOverspendDays = newConsecutiveOverspend,
            lastRecalibrationDeltaVnd = delta,
            lastRecalibrationPerDayVnd = perDayAdjustment
        )
    }

    fun buildCognitivePauseMessage(snapshot: BudgetSnapshot): String {
        return when {
            snapshot.isInMonthlyDebt ->
                "Bạn đã tiêu quá 100% ngân sách tháng — bạn đang dư nợ ${formatVnd(snapshot.monthlyDebtVnd)}!"
            snapshot.isOverDailyLimit ->
                "Bạn đã tiêu quá 100% pin ngày (vượt ${formatVnd(-snapshot.todayRemainingVnd)}) — đang tiêu nhanh hơn dự kiến, có thể không đủ cho mục tiêu tiết kiệm!"
            else ->
                "Pin ngày còn ${snapshot.batteryPercent}% (${formatVnd(snapshot.todayRemainingVnd)} an toàn hôm nay). Cân nhắc trước khi chuyển khoản nhé!"
        }
    }

    fun buildPostTransactionMessage(record: TransactionRecord, snapshot: BudgetSnapshot): String {
        val actionLabel = if (record.type == TransactionType.INCOME) {
            "Đã cộng +${formatVnd(record.amountVnd)} vào ngân sách tháng này"
        } else {
            "Đã trừ -${formatVnd(record.amountVnd)}"
        }
        val balanceText = when {
            snapshot.isInMonthlyDebt ->
                "Bạn đã tiêu quá 100% ngân sách tháng — bạn đang dư nợ ${formatVnd(snapshot.monthlyDebtVnd)}!"
            snapshot.isOverDailyLimit ->
                "Bạn đã tiêu quá 100% pin ngày (vượt ${formatVnd(-snapshot.todayRemainingVnd)}) — đang tiêu nhanh hơn dự kiến, có thể không đủ cho mục tiêu tiết kiệm!"
            else ->
                "Pin ngày còn ${snapshot.batteryPercent}% (${formatVnd(snapshot.todayRemainingVnd)} an toàn hôm nay)."
        }
        return "$actionLabel • $balanceText"
    }

    fun formatDigitsWithDots(rawDigits: String): String {
        val digits = rawDigits.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        val sb = StringBuilder()
        var groupCount = 0
        for (i in digits.length - 1 downTo 0) {
            sb.append(digits[i])
            groupCount++
            if (groupCount == 3 && i > 0) {
                sb.append('.')
                groupCount = 0
            }
        }
        return sb.reverse().toString()
    }

    fun formatVnd(amount: Long): String {
        val formatter = NumberFormat.getInstance(Locale("vi", "VN"))
        return "${formatter.format(amount)}đ"
    }
}
