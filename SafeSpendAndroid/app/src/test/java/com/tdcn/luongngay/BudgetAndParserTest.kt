package com.tdcn.luongngay

import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.domain.NotificationParser
import com.tdcn.luongngay.domain.ParseResult
import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.MonthBudgetState
import com.tdcn.luongngay.model.SavingsGoal
import com.tdcn.luongngay.model.SubscriptionTier
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetAndParserTest {

    @Test
    fun testTwentyNotificationSamples_100PercentAccuracy() {
        val samples = NotificationParser.buildTwentyTestNotifications()
        assertEquals(20, samples.size)

        var validCount = 0
        var noiseBlockedCount = 0

        for (sample in samples) {
            val result = NotificationParser.parse(sample.packageName, sample.title, sample.text)
            if (sample.expectedValid) {
                assertTrue("Expected valid for: ${sample.text}", result is ParseResult.ValidTransaction)
                validCount++
            } else {
                assertTrue("Expected blocked noise for: ${sample.text}", result is ParseResult.FilteredNoise)
                noiseBlockedCount++
            }
        }

        assertEquals(10, validCount)
        assertEquals(10, noiseBlockedCount)
    }

    @Test
    fun testVietnameseBankFormats_UppercaseVndAndFillerWordsAndTrailingPromo() {
        val uppercaseRes = NotificationParser.parse(
            "com.mservice.momotransfer",
            "MoMo",
            "Thanh toán thành công 45.000Đ tại Căng tin Bách Khoa."
        )
        assertTrue(uppercaseRes is ParseResult.ValidTransaction)
        assertEquals(45_000L, (uppercaseRes as ParseResult.ValidTransaction).record.amountVnd)
        assertEquals(TransactionType.EXPENSE, uppercaseRes.record.type)

        val fillerRes = NotificationParser.parse(
            "com.VCB",
            "Vietcombank",
            "Số tiền giao dịch: -35.000 VNĐ lúc 12:00. Ưu đãi hoàn tiền khi mở thẻ mới."
        )
        assertTrue(fillerRes is ParseResult.ValidTransaction)
        assertEquals(35_000L, (fillerRes as ParseResult.ValidTransaction).record.amountVnd)
        assertEquals(TransactionType.EXPENSE, fillerRes.record.type)

        val transferInRes = NotificationParser.parse(
            "com.mbmobile",
            "MB Bank",
            "Nhận được 120.000 VNĐ từ Nguyen Van A."
        )
        assertTrue(transferInRes is ParseResult.ValidTransaction)
        assertEquals(120_000L, (transferInRes as ParseResult.ValidTransaction).record.amountVnd)
        assertEquals(TransactionType.INCOME, transferInRes.record.type)
    }

    @Test
    fun testFinancialBatteryThresholds_SafeCautionOverLimit() {
        val base = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedCostsVnd = 1_800_000L,
            priorDaysPersonalSpentVnd = 0L,
            todayPersonalSpentVnd = 0L,
            budgetRefillDay = 1,
            currentDayOfMonth = 1,
            cycleLengthDays = 30
        )
        // Pool = 2.700.000 -> daily = 90.000
        val safeSnap = BudgetCalculator.computeSnapshot(base)
        assertEquals(90_000L, safeSnap.todayDailyAllowanceVnd)
        assertEquals(BatteryLevel.SAFE, safeSnap.batteryLevel)

        // Spend 55k -> remaining 35k (39% -> CAUTION)
        val cautionSnap = BudgetCalculator.computeSnapshot(base.copy(todayPersonalSpentVnd = 55_000L))
        assertEquals(BatteryLevel.CAUTION, cautionSnap.batteryLevel)

        // Spend 80k -> remaining 10k (11% -> OVER_LIMIT)
        val overSnap = BudgetCalculator.computeSnapshot(base.copy(todayPersonalSpentVnd = 80_000L))
        assertEquals(BatteryLevel.OVER_LIMIT, overSnap.batteryLevel)
    }

    @Test
    fun testOverspend150Percent_RolloverKeepsNextDayPositive() {
        val state = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedCostsVnd = 1_800_000L,
            priorDaysPersonalSpentVnd = 0L,
            todayPersonalSpentVnd = 135_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 1,
            cycleLengthDays = 30
        )

        val rolled = BudgetCalculator.rolloverToNewDay(state, newDayOfMonth = 2)
        val nextSnap = BudgetCalculator.computeSnapshot(rolled)

        assertEquals(45_000L, rolled.lastRecalibrationDeltaVnd)
        assertTrue(rolled.lastRecalibrationPerDayVnd > 0L)
        assertTrue(nextSnap.todayDailyAllowanceVnd >= 10_000L)
    }

    @Test
    fun testIncome_AutoAddsToCurrentCycleBudgetAndSavings() {
        val initial = MonthBudgetState(
            monthlyAllowanceVnd = 4_000_000L,
            fixedCostsVnd = 1_500_000L,
            needsAllowanceSetupPrompt = false
        )
        val income = TransactionRecord(
            id = "inc-1",
            bankName = "MB Bank",
            packageName = "com.mbmobile",
            type = TransactionType.INCOME,
            amountVnd = 1_000_000L,
            note = "Thu nhap them trong thang"
        )
        val (updated, _) = BudgetCalculator.applyTransaction(initial, income)
        assertEquals(1_000_000L, updated.cycleExtraIncomeVnd)
        assertEquals(4_000_000L, updated.monthlyAllowanceVnd)
        assertFalse(updated.needsAllowanceSetupPrompt)

        val snap = BudgetCalculator.computeSnapshot(updated)
        assertEquals(5_000_000L, snap.cycleBudgetVnd)
        assertEquals(500_000L, snap.suggestedTenPercentVnd)
    }

    @Test
    fun testSafeStreak_IncrementsOnSafeDayAndResetsOnOverspend() {
        val base = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedCostsVnd = 1_800_000L,
            safeStreakDays = 3,
            todayPersonalSpentVnd = 40_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 1,
            cycleLengthDays = 30
        )
        val afterSafeDay = BudgetCalculator.rolloverToNewDay(base, newDayOfMonth = 2)
        assertEquals(4, afterSafeDay.safeStreakDays)

        val afterOverspendDay = BudgetCalculator.rolloverToNewDay(
            afterSafeDay.copy(todayPersonalSpentVnd = 200_000L),
            newDayOfMonth = 3
        )
        assertEquals(0, afterOverspendDay.safeStreakDays)
    }

    @Test
    fun testSubscriptionTierPermissions_FreePlusPro() {
        assertFalse(SubscriptionTier.FREE.hasPlusFeatures)
        assertFalse(SubscriptionTier.FREE.hasProFeatures)

        assertTrue(SubscriptionTier.PLUS.hasPlusFeatures)
        assertFalse(SubscriptionTier.PLUS.hasProFeatures)

        assertTrue(SubscriptionTier.PRO.hasPlusFeatures)
        assertTrue(SubscriptionTier.PRO.hasProFeatures)
    }

    @Test
    fun testRefillDayCycle31Days_ElapsedRemainingAndRefillReset() {
        val midSameMonth = MonthBudgetState(
            budgetRefillDay = 5,
            currentDayOfMonth = 17,
            cycleLengthDays = 31
        )
        val snap1 = BudgetCalculator.computeSnapshot(midSameMonth)
        assertEquals(13, snap1.cycleDayElapsed)
        assertEquals(19, snap1.remainingDaysInMonth)

        val wrapMonth = MonthBudgetState(
            budgetRefillDay = 25,
            currentDayOfMonth = 5,
            cycleLengthDays = 31
        )
        val snap2 = BudgetCalculator.computeSnapshot(wrapMonth)
        assertEquals(12, snap2.cycleDayElapsed)
        assertEquals(20, snap2.remainingDaysInMonth)

        val beforeRefill = MonthBudgetState(
            budgetRefillDay = 5,
            currentDayOfMonth = 4,
            cycleLengthDays = 31,
            priorDaysPersonalSpentVnd = 1_200_000L,
            todayPersonalSpentVnd = 80_000L
        )
        val refilled = BudgetCalculator.rolloverToNewDay(beforeRefill, newDayOfMonth = 5)
        assertEquals(0L, refilled.priorDaysPersonalSpentVnd)
        assertEquals(0L, refilled.todayPersonalSpentVnd)
        assertEquals(5, refilled.currentDayOfMonth)
    }

    @Test
    fun testTenPercentSavingsAndGoals_DeductedFromPoolAndBurnRate() {
        val goals = listOf(SavingsGoal(id = "g1", name = "Ve xe ve que", targetVnd = 400_000L))
        val freeState = MonthBudgetState(
            monthlyAllowanceVnd = 5_000_000L,
            fixedCostsVnd = 1_500_000L,
            enableTenPercentSavings = true,
            subscriptionTier = SubscriptionTier.FREE
        )
        val freeSnap = BudgetCalculator.computeSnapshot(freeState, goals)
        assertEquals(500_000L, freeSnap.suggestedTenPercentVnd)
        assertEquals(0L, freeSnap.appliedTenPercentSavingsVnd)
        assertEquals(0L, freeSnap.savingsGoalsTotalVnd)
        assertEquals(3_500_000L, freeSnap.disposableMonthPoolVnd)

        val plusSnap = BudgetCalculator.computeSnapshot(
            freeState.copy(subscriptionTier = SubscriptionTier.PLUS),
            goals
        )
        assertEquals(500_000L, plusSnap.appliedTenPercentSavingsVnd)
        assertEquals(0L, plusSnap.savingsGoalsTotalVnd)
        assertEquals(3_000_000L, plusSnap.disposableMonthPoolVnd)

        val proSnap = BudgetCalculator.computeSnapshot(
            freeState.copy(subscriptionTier = SubscriptionTier.PRO),
            goals
        )
        assertEquals(500_000L, proSnap.appliedTenPercentSavingsVnd)
        assertEquals(400_000L, proSnap.savingsGoalsTotalVnd)
        assertEquals(900_000L, proSnap.totalSavingsReservedVnd)
        assertEquals(2_600_000L, proSnap.disposableMonthPoolVnd)

        // Spend 2.800.000 -> leaves 700.000 after fixed, short of 900.000 reserved by 200.000
        val overspentProSnap = BudgetCalculator.computeSnapshot(
            freeState.copy(
                subscriptionTier = SubscriptionTier.PRO,
                priorDaysPersonalSpentVnd = 2_800_000L
            ),
            goals
        )
        assertEquals(200_000L, overspentProSnap.savingsShortfallVnd)
        assertTrue(overspentProSnap.savingsAtRisk)
    }

    @Test
    fun testMidMonthPriorSpent_DeductedForBurnRateAndDailyAllowance() {
        val state = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedCostsVnd = 1_400_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 16,
            cycleLengthDays = 31,
            priorDaysPersonalSpentVnd = 1_500_000L
        )
        val snap = BudgetCalculator.computeSnapshot(state)
        assertEquals(3_100_000L, snap.disposableMonthPoolVnd)
        assertEquals(1_600_000L, snap.remainingMonthPoolVnd)
        assertEquals(16, snap.remainingDaysInMonth)
        assertEquals(100_000L, snap.todayDailyAllowanceVnd)
        assertEquals(48, snap.budgetSpentPercent)
    }

    @Test
    fun testOver100PercentDailyBattery_ShowsSavingsWarningInPauseAndPostTx() {
        val overspentState = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedCostsVnd = 1_800_000L,
            priorDaysPersonalSpentVnd = 0L,
            todayPersonalSpentVnd = 120_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 1,
            cycleLengthDays = 31
        )
        val overSnap = BudgetCalculator.computeSnapshot(overspentState)
        assertTrue(overSnap.isOverDailyLimit)
        assertTrue(overSnap.savingsAtRisk)

        val pauseMsg = BudgetCalculator.buildCognitivePauseMessage(overSnap)
        assertTrue(pauseMsg.contains("100%"))
        assertTrue(pauseMsg.contains("có thể không đủ cho mục tiêu tiết kiệm"))

        val tx = TransactionRecord(
            id = "tx-over",
            bankName = "MB Bank",
            packageName = "com.mbmobile",
            type = TransactionType.EXPENSE,
            amountVnd = 50_000L,
            note = "Mua do"
        )
        val postMsg = BudgetCalculator.buildPostTransactionMessage(tx, overSnap)
        assertTrue(postMsg.contains("Đã trừ -50.000đ"))
        assertTrue(postMsg.contains("có thể không đủ cho mục tiêu tiết kiệm"))

        val safeSnap = BudgetCalculator.computeSnapshot(overspentState.copy(todayPersonalSpentVnd = 20_000L))
        assertFalse(safeSnap.isOverDailyLimit)
        val safePost = BudgetCalculator.buildPostTransactionMessage(tx.copy(amountVnd = 20_000L), safeSnap)
        assertTrue(safePost.contains("Pin ngày còn"))
    }

    @Test
    fun testFormatDigitsWithDots() {
        assertEquals("", BudgetCalculator.formatDigitsWithDots(""))
        assertEquals("0", BudgetCalculator.formatDigitsWithDots("0"))
        assertEquals("500", BudgetCalculator.formatDigitsWithDots("500"))
        assertEquals("1.500", BudgetCalculator.formatDigitsWithDots("1500"))
        assertEquals("1.500.000", BudgetCalculator.formatDigitsWithDots("1500000"))
        assertEquals("100.000.000", BudgetCalculator.formatDigitsWithDots("100000000"))
    }

    @Test
    fun testRefill_CarriesLeftoverAndFlagsDebt() {
        // Case A: leftover positive -> carried over to next cycle, extraIncome reset to 0
        val withLeftover = MonthBudgetState(
            monthlyAllowanceVnd = 4_000_000L,
            fixedCostsVnd = 2_000_000L,
            cycleExtraIncomeVnd = 500_000L,
            priorDaysPersonalSpentVnd = 1_500_000L,
            todayPersonalSpentVnd = 100_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 31,
            cycleLengthDays = 31
        )
        // budgetAfterFixed = 2.500.000, spent = 1.600.000 -> leftover = 900.000
        val nextWithCarry = BudgetCalculator.rolloverToNewDay(withLeftover, newDayOfMonth = 1)
        assertEquals(900_000L, nextWithCarry.carryOverVnd)
        assertEquals(0L, nextWithCarry.pendingDebtVnd)
        assertTrue(nextWithCarry.needsRefillConfirmPrompt)
        assertEquals(0L, nextWithCarry.cycleExtraIncomeVnd)
        assertEquals(0L, nextWithCarry.priorDaysPersonalSpentVnd)

        // Verify 10% suggestion includes carry-over
        val nextSnap = BudgetCalculator.computeSnapshot(nextWithCarry)
        assertEquals(4_900_000L, nextSnap.cycleBudgetVnd)
        assertEquals(490_000L, nextSnap.suggestedTenPercentVnd)

        // Case B: overspent beyond budgetAfterFixed -> pendingDebt flagged, carryOver = 0
        val withDebt = MonthBudgetState(
            monthlyAllowanceVnd = 3_000_000L,
            fixedCostsVnd = 1_000_000L,
            priorDaysPersonalSpentVnd = 2_300_000L,
            todayPersonalSpentVnd = 200_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 31,
            cycleLengthDays = 31
        )
        // budgetAfterFixed = 2.000.000, totalSpent = 2.500.000 -> debt = 500.000
        val nextWithDebt = BudgetCalculator.rolloverToNewDay(withDebt, newDayOfMonth = 1)
        assertEquals(0L, nextWithDebt.carryOverVnd)
        assertEquals(500_000L, nextWithDebt.pendingDebtVnd)
        assertTrue(nextWithDebt.needsRefillConfirmPrompt)
    }

    @Test
    fun testMonthlyDebt_PercentAbove100AndDebtMessage() {
        val state = MonthBudgetState(
            monthlyAllowanceVnd = 3_000_000L,
            fixedCostsVnd = 1_000_000L,
            priorDaysPersonalSpentVnd = 2_500_000L,
            todayPersonalSpentVnd = 0L,
            budgetRefillDay = 1,
            currentDayOfMonth = 20,
            cycleLengthDays = 31
        )
        val snap = BudgetCalculator.computeSnapshot(state)
        assertEquals(125, snap.budgetSpentPercent)
        assertEquals(500_000L, snap.monthlyDebtVnd)
        assertTrue(snap.isInMonthlyDebt)

        val pauseMsg = BudgetCalculator.buildCognitivePauseMessage(snap)
        assertTrue(pauseMsg.contains("dư nợ"))
        assertTrue(pauseMsg.contains("500.000đ"))
    }

    @Test
    fun testStreak30_AutoActivatesPlusTrial7DaysThenResets() {
        val freeDay29 = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedCostsVnd = 2_000_000L,
            safeStreakDays = 29,
            todayPersonalSpentVnd = 10_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 2,
            cycleLengthDays = 31,
            subscriptionTier = SubscriptionTier.FREE
        )
        val triggered = BudgetCalculator.rolloverToNewDay(freeDay29, newDayOfMonth = 3)
        assertEquals(30, triggered.safeStreakDays)
        assertEquals(7, triggered.plusTrialDaysRemaining)
        assertTrue(triggered.isPlusTrialActive)
        assertEquals(SubscriptionTier.PLUS, triggered.effectiveTier)
        assertTrue(triggered.effectiveTier.hasPlusFeatures)
        assertFalse(triggered.effectiveTier.hasProFeatures)
        assertEquals(SubscriptionTier.FREE, triggered.subscriptionTier)
        assertNotNull(triggered.lastRewardMessage)

        var current = triggered
        for (i in 1..7) {
            current = BudgetCalculator.rolloverToNewDay(
                current.copy(todayPersonalSpentVnd = 10_000L),
                newDayOfMonth = 3 + i
            )
        }
        assertEquals(0, current.plusTrialDaysRemaining)
        assertFalse(current.isPlusTrialActive)
        assertEquals(0, current.safeStreakDays)
        assertEquals(SubscriptionTier.FREE, current.effectiveTier)
        assertNotNull(current.lastRewardMessage)

        // PLUS user reaching streak 30 should NOT trigger free trial
        val plusDay29 = freeDay29.copy(subscriptionTier = SubscriptionTier.PLUS)
        val plusRolled = BudgetCalculator.rolloverToNewDay(plusDay29, newDayOfMonth = 3)
        assertEquals(0, plusRolled.plusTrialDaysRemaining)
        assertFalse(plusRolled.isPlusTrialActive)
        assertEquals(SubscriptionTier.PLUS, plusRolled.effectiveTier)
    }
}
