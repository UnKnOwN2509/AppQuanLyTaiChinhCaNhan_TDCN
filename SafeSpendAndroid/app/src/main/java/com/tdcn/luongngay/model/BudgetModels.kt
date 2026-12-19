package com.tdcn.luongngay.model

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class TransactionStatus {
    PERSONAL
}

enum class BatteryLevel {
    SAFE,       // > 50%
    CAUTION,    // 20% - 50%
    OVER_LIMIT  // < 20% hoac vuot muc / du no
}

data class BankAppConfig(
    val packageName: String,
    val displayName: String,
    val enabled: Boolean = true
)

data class TransactionRecord(
    val id: String,
    val bankName: String,
    val packageName: String,
    val type: TransactionType,
    val amountVnd: Long,
    val note: String,
    val status: TransactionStatus = TransactionStatus.PERSONAL,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class SavingsGoal(
    val id: String,
    val name: String,
    val targetVnd: Long
)

data class MonthBudgetState(
    val monthlyAllowanceVnd: Long = 4_500_000L,
    val fixedCostsVnd: Long = 2_000_000L,
    val budgetRefillDay: Int = 1,
    val cycleLengthDays: Int = 31,
    val enableTenPercentSavings: Boolean = false,
    val cycleExtraIncomeVnd: Long = 0L,
    val carryOverVnd: Long = 0L,
    val pendingDebtVnd: Long = 0L,
    val priorDaysPersonalSpentVnd: Long = 0L,
    val todayPersonalSpentVnd: Long = 0L,
    val currentDayOfMonth: Int = 1,
    val totalDaysInMonth: Int = 31,
    val safeStreakDays: Int = 0,
    val consecutiveOverspendDays: Int = 0,
    val lastRecalibrationDeltaVnd: Long = 0L,
    val lastRecalibrationPerDayVnd: Long = 0L,
    val needsAllowanceSetupPrompt: Boolean = false,
    val needsRefillConfirmPrompt: Boolean = false,
    val cooldownUntilMillis: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val monitorEnabled: Boolean = true,
    val postTransactionNotifEnabled: Boolean = true
) {
    val totalFixedVnd: Long
        get() = fixedCostsVnd
}

data class BudgetSnapshot(
    val cycleBudgetVnd: Long,
    val budgetAfterFixedVnd: Long,
    val disposableMonthPoolVnd: Long,
    val remainingMonthPoolVnd: Long,
    val netSpendableRemainingVnd: Long,
    val monthlyDebtVnd: Long,
    val isInMonthlyDebt: Boolean,
    val carryOverVnd: Long,
    val extraIncomeVnd: Long,
    val remainingDaysInMonth: Int,
    val cycleDayElapsed: Int,
    val cycleLengthDays: Int,
    val standardDailyAllowanceVnd: Long,
    val todayDailyAllowanceVnd: Long,
    val todayRemainingVnd: Long,
    val batteryPercent: Int,
    val batteryLevel: BatteryLevel,
    val timeElapsedPercent: Int,
    val budgetSpentPercent: Int,
    val burnRateWarning: Boolean,
    val suggestedTenPercentVnd: Long,
    val appliedTenPercentSavingsVnd: Long,
    val savingsGoalsTotalVnd: Long,
    val totalSavingsReservedVnd: Long,
    val savingsShortfallVnd: Long,
    val isOverDailyLimit: Boolean,
    val savingsAtRisk: Boolean,
    val streakAtRisk: Boolean,
    val streakRescueDaysRemaining: Int,
    val streakRescueMessage: String?
)
