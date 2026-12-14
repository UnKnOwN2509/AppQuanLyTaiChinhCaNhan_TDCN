package com.tdcn.luongngay.model

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class TransactionStatus {
    PERSONAL,
    PENDING_SPLIT,
    SETTLED_SPLIT
}

enum class BatteryLevel {
    SAFE,       // > 50%
    CAUTION,    // 20% - 50%
    OVER_LIMIT  // < 20% hoac am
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
    val timestampMillis: Long = System.currentTimeMillis(),
    val splitExpiresAtMillis: Long? = null
)

data class VerificationLogEntry(
    val id: String,
    val testCaseId: String,
    val requirementCode: String,
    val measuredValue: String,
    val specTarget: String,
    val passed: Boolean,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class MonthBudgetState(
    val monthlyAllowanceVnd: Long = 4_500_000L,
    val fixedRentVnd: Long = 1_500_000L,
    val fixedUtilitiesVnd: Long = 350_000L,
    val fixedOtherVnd: Long = 150_000L,
    val mealUnitPriceVnd: Long = 30_000L,
    val priorDaysPersonalSpentVnd: Long = 420_000L,
    val todayPersonalSpentVnd: Long = 0L,
    val currentDayOfMonth: Int = 8,
    val totalDaysInMonth: Int = 30,
    val lastRecalibrationDeltaVnd: Long = 0L,
    val lastRecalibrationPerDayVnd: Long = 0L,
    val needsAllowanceSetupPrompt: Boolean = false,
    val cooldownUntilMillis: Long = 0L,
    val nextExpenseIsSplitBill: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val monitorEnabled: Boolean = true
) {
    val totalFixedVnd: Long
        get() = fixedRentVnd + fixedUtilitiesVnd + fixedOtherVnd
}

data class BudgetSnapshot(
    val disposableMonthPoolVnd: Long,
    val remainingMonthPoolVnd: Long,
    val remainingDaysInMonth: Int,
    val standardDailyAllowanceVnd: Long,
    val todayDailyAllowanceVnd: Long,
    val todayRemainingVnd: Long,
    val batteryPercent: Int,
    val batteryLevel: BatteryLevel,
    val mealEquivalent: Double,
    val timeElapsedPercent: Int,
    val budgetSpentPercent: Int,
    val burnRateWarning: Boolean
)
