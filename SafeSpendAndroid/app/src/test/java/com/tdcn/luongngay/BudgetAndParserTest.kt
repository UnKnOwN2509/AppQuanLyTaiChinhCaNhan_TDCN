package com.tdcn.luongngay

import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.domain.NotificationParser
import com.tdcn.luongngay.domain.ParseResult
import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.MonthBudgetState
import com.tdcn.luongngay.model.SavingsGoal
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals(0, afterSafeDay.consecutiveOverspendDays)
        assertFalse(BudgetCalculator.computeSnapshot(afterSafeDay).streakAtRisk)

        // Day 1 overspend in-day: warning "Còn 2 ngày để cứu chuỗi"
        val day1Overspend = afterSafeDay.copy(todayPersonalSpentVnd = 200_000L)
        val day1Snap = BudgetCalculator.computeSnapshot(day1Overspend)
        assertTrue(day1Snap.streakAtRisk)
        assertEquals(2, day1Snap.streakRescueDaysRemaining)
        assertTrue(day1Snap.streakRescueMessage!!.contains("Còn 2 ngày để cứu chuỗi"))

        // After Day 1 rollover: streak frozen at 4, consecutiveOverspend = 1
        val afterOverspend1 = BudgetCalculator.rolloverToNewDay(day1Overspend, newDayOfMonth = 3)
        assertEquals(4, afterOverspend1.safeStreakDays)
        assertEquals(1, afterOverspend1.consecutiveOverspendDays)
        val afterOverspend1Snap = BudgetCalculator.computeSnapshot(afterOverspend1)
        assertTrue(afterOverspend1Snap.streakAtRisk)
        assertEquals(1, afterOverspend1Snap.streakRescueDaysRemaining)
        assertTrue(afterOverspend1Snap.streakRescueMessage!!.contains("Còn 1 ngày để cứu chuỗi"))

        // After Day 2 overspend rollover: streak still frozen at 4, consecutiveOverspend = 2 (final rescue day)
        val afterOverspend2 = BudgetCalculator.rolloverToNewDay(
            afterOverspend1.copy(todayPersonalSpentVnd = 200_000L),
            newDayOfMonth = 4
        )
        assertEquals(4, afterOverspend2.safeStreakDays)
        assertEquals(2, afterOverspend2.consecutiveOverspendDays)
        val afterOverspend2Snap = BudgetCalculator.computeSnapshot(afterOverspend2)
        assertTrue(afterOverspend2Snap.streakAtRisk)
        assertEquals(0, afterOverspend2Snap.streakRescueDaysRemaining)

        // Rescue path: safe spend on Day 3 restores counter and increments streak to 5
        val rescued = BudgetCalculator.rolloverToNewDay(
            afterOverspend2.copy(todayPersonalSpentVnd = 20_000L),
            newDayOfMonth = 5
        )
        assertEquals(5, rescued.safeStreakDays)
        assertEquals(0, rescued.consecutiveOverspendDays)

        // Reset path: overspending on Day 3 (>2 consecutive days) shows -1 warning and resets streak to 0
        val day3Overspend = afterOverspend2.copy(todayPersonalSpentVnd = 200_000L)
        val day3Snap = BudgetCalculator.computeSnapshot(day3Overspend)
        assertEquals(-1, day3Snap.streakRescueDaysRemaining)
        val resetAfter3 = BudgetCalculator.rolloverToNewDay(day3Overspend, newDayOfMonth = 5)
        assertEquals(0, resetAfter3.safeStreakDays)
        assertEquals(0, resetAfter3.consecutiveOverspendDays)
    }

    @Test
    fun testTrailingBalanceStripped_AndTwentySamplesUnder500ms() {
        val vcbRes = NotificationParser.parse(
            "com.VCB",
            "Vietcombank",
            "GD: -42.000 VND tai Circle K. So du: 12.500.000 VND"
        )
        assertTrue(vcbRes is ParseResult.ValidTransaction)
        assertEquals(42_000L, (vcbRes as ParseResult.ValidTransaction).record.amountVnd)
        assertEquals(TransactionType.EXPENSE, vcbRes.record.type)

        val mbRes = NotificationParser.parse(
            "com.mbmobile",
            "MB Bank",
            "Thanh toan -65.000đ. SD: 8.900.000đ"
        )
        assertTrue(mbRes is ParseResult.ValidTransaction)
        assertEquals(65_000L, (mbRes as ParseResult.ValidTransaction).record.amountVnd)
        assertEquals(TransactionType.EXPENSE, mbRes.record.type)

        val samples = NotificationParser.buildTwentyTestNotifications()
        val startNs = System.nanoTime()
        for (sample in samples) {
            NotificationParser.parse(sample.packageName, sample.title, sample.text)
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        assertTrue("Expected parsing 20 samples under 500ms, got ${elapsedMs}ms", elapsedMs < 500L)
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
        val disabledState = MonthBudgetState(
            monthlyAllowanceVnd = 5_000_000L,
            fixedCostsVnd = 1_500_000L,
            enableTenPercentSavings = false
        )
        val disabledSnap = BudgetCalculator.computeSnapshot(disabledState, emptyList())
        assertEquals(500_000L, disabledSnap.suggestedTenPercentVnd)
        assertEquals(0L, disabledSnap.appliedTenPercentSavingsVnd)
        assertEquals(0L, disabledSnap.savingsGoalsTotalVnd)
        assertEquals(3_500_000L, disabledSnap.disposableMonthPoolVnd)

        val tenPctOnlySnap = BudgetCalculator.computeSnapshot(
            disabledState.copy(enableTenPercentSavings = true),
            emptyList()
        )
        assertEquals(500_000L, tenPctOnlySnap.appliedTenPercentSavingsVnd)
        assertEquals(0L, tenPctOnlySnap.savingsGoalsTotalVnd)
        assertEquals(3_000_000L, tenPctOnlySnap.disposableMonthPoolVnd)

        val withGoalsSnap = BudgetCalculator.computeSnapshot(
            disabledState.copy(enableTenPercentSavings = true),
            goals
        )
        assertEquals(500_000L, withGoalsSnap.appliedTenPercentSavingsVnd)
        assertEquals(400_000L, withGoalsSnap.savingsGoalsTotalVnd)
        assertEquals(900_000L, withGoalsSnap.totalSavingsReservedVnd)
        assertEquals(2_600_000L, withGoalsSnap.disposableMonthPoolVnd)

        // Spend 2.800.000 -> leaves 700.000 after fixed, short of 900.000 reserved by 200.000
        val overspentSnap = BudgetCalculator.computeSnapshot(
            disabledState.copy(
                enableTenPercentSavings = true,
                priorDaysPersonalSpentVnd = 2_800_000L
            ),
            goals
        )
        assertEquals(200_000L, overspentSnap.savingsShortfallVnd)
        assertTrue(overspentSnap.savingsAtRisk)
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
    fun testPostIncomeNotification_AndDepletedPoolSafety() {
        val safeState = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedCostsVnd = 1_800_000L,
            todayPersonalSpentVnd = 20_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 1,
            cycleLengthDays = 30
        )
        val safeSnap = BudgetCalculator.computeSnapshot(safeState)
        val incomeRecord = TransactionRecord(
            id = "inc-post-1",
            bankName = "Vietcombank",
            packageName = "com.VCB",
            type = TransactionType.INCOME,
            amountVnd = 500_000L,
            note = "Luong lam them"
        )
        val postIncomeMsg = BudgetCalculator.buildPostTransactionMessage(incomeRecord, safeSnap)
        assertTrue(postIncomeMsg.contains("Đã cộng +500.000đ"))
        assertTrue(postIncomeMsg.contains("Pin ngày còn"))

        val depletedState = MonthBudgetState(
            monthlyAllowanceVnd = 2_000_000L,
            fixedCostsVnd = 2_500_000L,
            budgetRefillDay = 1,
            currentDayOfMonth = 5,
            cycleLengthDays = 30
        )
        val depletedSnap = BudgetCalculator.computeSnapshot(depletedState)
        assertEquals(0L, depletedSnap.disposableMonthPoolVnd)
        assertEquals(0L, depletedSnap.todayDailyAllowanceVnd)
        assertEquals(0, depletedSnap.batteryPercent)

        val rolled = BudgetCalculator.rolloverToNewDay(depletedState, newDayOfMonth = 6)
        val nextSnap = BudgetCalculator.computeSnapshot(rolled)
        assertTrue(nextSnap.todayDailyAllowanceVnd >= 0L)
    }
}
