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

enum class SubscriptionTier(val displayName: String, val priceLabel: String) {
    FREE("SafeSpend Free", "0đ trọn đời"),
    PLUS("SafeSpend Plus", "15.000đ / tháng"),
    PRO("SafeSpend Pro", "99.000đ trọn đời");

    val hasPlusFeatures: Boolean
        get() = this == PLUS || this == PRO

    val hasProFeatures: Boolean
        get() = this == PRO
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
    val plusTrialDaysRemaining: Int = 0,
    val lastRewardMessage: String? = null,
    val lastRecalibrationDeltaVnd: Long = 0L,
    val lastRecalibrationPerDayVnd: Long = 0L,
    val needsAllowanceSetupPrompt: Boolean = false,
    val needsRefillConfirmPrompt: Boolean = false,
    val cooldownUntilMillis: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val monitorEnabled: Boolean = true,
    val postTransactionNotifEnabled: Boolean = true,
    val subscriptionTier: SubscriptionTier = SubscriptionTier.FREE
) {
    val totalFixedVnd: Long
        get() = fixedCostsVnd

    val isPlusTrialActive: Boolean
        get() = subscriptionTier == SubscriptionTier.FREE && plusTrialDaysRemaining > 0

    val effectiveTier: SubscriptionTier
        get() = if (isPlusTrialActive) SubscriptionTier.PLUS else subscriptionTier

    companion object {
        const val STREAK_REWARD_DAYS = 30
        const val PLUS_TRIAL_DAYS = 7
    }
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
    val savingsAtRisk: Boolean
)
