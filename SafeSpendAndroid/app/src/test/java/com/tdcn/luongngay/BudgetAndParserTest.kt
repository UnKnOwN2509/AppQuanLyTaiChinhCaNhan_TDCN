package com.tdcn.luongngay

import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.domain.NotificationParser
import com.tdcn.luongngay.domain.ParseResult
import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.MonthBudgetState
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionStatus
import com.tdcn.luongngay.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetAndParserTest {

    @Test
    fun tc1_fr1_nfr1_twentyNotificationSamples_100PercentAccuracy() {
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
    fun tc2_fr2_financialBatteryThresholds_SafeCautionOverLimit() {
        val base = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedRentVnd = 1_500_000L,
            fixedUtilitiesVnd = 300_000L,
            fixedOtherVnd = 0L,
            priorDaysPersonalSpentVnd = 0L,
            todayPersonalSpentVnd = 0L,
            currentDayOfMonth = 1,
            totalDaysInMonth = 30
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
    fun tc3_fr3_splitBill_DoesNotReduceTodayPersonalAllowance() {
        val state = MonthBudgetState(nextExpenseIsSplitBill = true)
        val expense = TransactionRecord(
            id = "tx-1",
            bankName = "MoMo",
            packageName = "com.mservice.momotransfer",
            type = TransactionType.EXPENSE,
            amountVnd = 180_000L,
            note = "Thanh toan lau nhom"
        )
        val (nextState, finalTx) = BudgetCalculator.applyTransaction(state, expense)
        assertEquals(TransactionStatus.PENDING_SPLIT, finalTx.status)
        assertEquals(0L, nextState.todayPersonalSpentVnd)
    }

    @Test
    fun tc4_fr3_cognitivePauseMessage_GuiltFreeWhenSafeAndOverspent() {
        val overspentState = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedRentVnd = 1_500_000L,
            fixedUtilitiesVnd = 300_000L,
            fixedOtherVnd = 0L,
            priorDaysPersonalSpentVnd = 0L,
            todayPersonalSpentVnd = 120_000L,
            currentDayOfMonth = 1,
            totalDaysInMonth = 30
        )
        val snap = BudgetCalculator.computeSnapshot(overspentState)
        val msg = BudgetCalculator.buildCognitivePauseMessage(snap)
        assertTrue(msg.contains("đã vượt"))
        assertTrue(msg.contains("san đều nhẹ"))

        val safeSnap = BudgetCalculator.computeSnapshot(overspentState.copy(todayPersonalSpentVnd = 20_000L))
        val safeMsg = BudgetCalculator.buildCognitivePauseMessage(safeSnap)
        assertTrue(safeMsg.contains("suất cơm cuối tháng"))
    }

    @Test
    fun tc5_fr4_overspend150Percent_RolloverKeepsNextDayPositiveAboveFloor() {
        val state = MonthBudgetState(
            monthlyAllowanceVnd = 4_500_000L,
            fixedRentVnd = 1_500_000L,
            fixedUtilitiesVnd = 300_000L,
            fixedOtherVnd = 0L,
            priorDaysPersonalSpentVnd = 0L,
            todayPersonalSpentVnd = 135_000L, // 150% cua 90k
            currentDayOfMonth = 1,
            totalDaysInMonth = 30
        )

        val rolled = BudgetCalculator.rolloverToNewDay(state, newDayOfMonth = 2)
        val nextSnap = BudgetCalculator.computeSnapshot(rolled)

        assertEquals(45_000L, rolled.lastRecalibrationDeltaVnd)
        assertTrue(rolled.lastRecalibrationPerDayVnd > 0L)
        assertTrue(nextSnap.todayDailyAllowanceVnd >= BudgetCalculator.MIN_SAFE_FLOOR_VND)
    }

    @Test
    fun tc6_fr1_largeIncomeNotification_TriggersAllowanceSetupPrompt() {
        val initial = MonthBudgetState(needsAllowanceSetupPrompt = false)
        val parsed = NotificationParser.parse(
            "com.mbmobile",
            "MB Bank",
            "TK 0987****12 GD: +4.500.000 VND Bo me chuyen tro cap thang moi."
        )
        assertTrue(parsed is ParseResult.ValidTransaction)
        val tx = (parsed as ParseResult.ValidTransaction).record
        val (updated, _) = BudgetCalculator.applyTransaction(initial, tx)
        assertTrue(updated.needsAllowanceSetupPrompt)
        assertEquals(initial.monthlyAllowanceVnd + 4_500_000L, updated.monthlyAllowanceVnd)
    }
}
