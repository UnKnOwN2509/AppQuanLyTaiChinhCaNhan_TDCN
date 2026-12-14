package com.tdcn.luongngay.data

import android.content.Context
import android.content.SharedPreferences
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.domain.NotificationParser
import com.tdcn.luongngay.domain.ParseResult
import com.tdcn.luongngay.model.BankAppConfig
import com.tdcn.luongngay.model.BudgetSnapshot
import com.tdcn.luongngay.model.MonthBudgetState
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionStatus
import com.tdcn.luongngay.model.TransactionType
import com.tdcn.luongngay.model.VerificationLogEntry
import com.tdcn.luongngay.widget.FinancialBatteryWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AppUiState(
    val budgetState: MonthBudgetState = MonthBudgetState(),
    val snapshot: BudgetSnapshot = BudgetCalculator.computeSnapshot(MonthBudgetState()),
    val transactions: List<TransactionRecord> = emptyList(),
    val bankApps: List<BankAppConfig> = NotificationParser.defaultBankApps,
    val lastMorningMessage: String? = null,
    val verificationLogs: List<VerificationLogEntry> = emptyList()
)

class BudgetRepository private constructor(private val appContext: Context) {

    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    @Synchronized
    fun updateState(transform: (AppUiState) -> AppUiState) {
        val next = transform(_uiState.value)
        val recomputed = next.copy(
            snapshot = BudgetCalculator.computeSnapshot(next.budgetState)
        )
        _uiState.value = recomputed
        persistState(recomputed)
        FinancialBatteryWidgetProvider.refreshAll(appContext)
    }

    fun completeOnboarding() {
        updateState { current ->
            current.copy(budgetState = current.budgetState.copy(onboardingCompleted = true))
        }
    }

    fun updateAllowanceSettings(
        monthlyAllowance: Long,
        fixedRent: Long,
        fixedUtilities: Long,
        fixedOther: Long,
        mealPrice: Long
    ) {
        updateState { current ->
            current.copy(
                budgetState = current.budgetState.copy(
                    monthlyAllowanceVnd = monthlyAllowance.coerceAtLeast(0L),
                    fixedRentVnd = fixedRent.coerceAtLeast(0L),
                    fixedUtilitiesVnd = fixedUtilities.coerceAtLeast(0L),
                    fixedOtherVnd = fixedOther.coerceAtLeast(0L),
                    mealUnitPriceVnd = mealPrice.coerceAtLeast(5_000L),
                    needsAllowanceSetupPrompt = false
                )
            )
        }
    }

    fun dismissSetupPrompt() {
        updateState { current ->
            current.copy(budgetState = current.budgetState.copy(needsAllowanceSetupPrompt = false))
        }
    }

    fun setMonitorEnabled(enabled: Boolean) {
        updateState { current ->
            current.copy(budgetState = current.budgetState.copy(monitorEnabled = enabled))
        }
    }

    fun toggleBankApp(packageName: String) {
        updateState { current ->
            val updatedBanks = current.bankApps.map {
                if (it.packageName == packageName) it.copy(enabled = !it.enabled) else it
            }
            current.copy(bankApps = updatedBanks)
        }
    }

    fun activateCooldown(minutes: Int = 10) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        updateState { current ->
            current.copy(budgetState = current.budgetState.copy(cooldownUntilMillis = until))
        }
    }

    fun clearCooldown() {
        updateState { current ->
            current.copy(budgetState = current.budgetState.copy(cooldownUntilMillis = 0L))
        }
    }

    fun addQuickDemoExpense(amountVnd: Long, label: String): ParseResult {
        val formatted = BudgetCalculator.formatVnd(amountVnd).replace("đ", " VND")
        return processIncomingNotification(
            packageName = "com.mbmobile",
            title = "MB Bank",
            body = "TK 0987****12 GD: -$formatted $label"
        )
    }

    /**
     * Khi nguoi dung bam [Tra ho / Chia tien] tren thong bao noi luc mo app ngan hang:
     * - Neu vua co giao dich chi trong 2 phut gan day: chuyen ngay giao dich do sang Cho hoan tien 24h.
     * - Dong thoi bat co cho giao dich sap toi (neu chua quet QR xong) de tam treo 24h.
     */
    fun markNextOrRecentAsSplitBill(): Boolean {
        val now = System.currentTimeMillis()
        var convertedExisting = false
        updateState { current ->
            val recentIdx = current.transactions.indexOfFirst {
                it.type == TransactionType.EXPENSE &&
                    it.status == TransactionStatus.PERSONAL &&
                    (now - it.timestampMillis) <= 120_000L
            }
            if (recentIdx >= 0) {
                convertedExisting = true
                val target = current.transactions[recentIdx]
                val updatedList = current.transactions.toMutableList().apply {
                    this[recentIdx] = target.copy(
                        status = TransactionStatus.PENDING_SPLIT,
                        splitExpiresAtMillis = now + 24L * 60L * 60L * 1000L
                    )
                }
                current.copy(
                    budgetState = current.budgetState.copy(
                        todayPersonalSpentVnd = (current.budgetState.todayPersonalSpentVnd - target.amountVnd)
                            .coerceAtLeast(0L),
                        nextExpenseIsSplitBill = false
                    ),
                    transactions = updatedList
                )
            } else {
                current.copy(
                    budgetState = current.budgetState.copy(nextExpenseIsSplitBill = true)
                )
            }
        }
        return convertedExisting
    }

    fun settlePendingSplit(transactionId: String, reimbursed: Boolean) {
        updateState { current ->
            val target = current.transactions.firstOrNull { it.id == transactionId } ?: return@updateState current
            if (target.status != TransactionStatus.PENDING_SPLIT) return@updateState current

            val newStatus = if (reimbursed) TransactionStatus.SETTLED_SPLIT else TransactionStatus.PERSONAL
            val updatedList = current.transactions.map {
                if (it.id == transactionId) it.copy(status = newStatus) else it
            }
            val addedSpent = if (reimbursed) 0L else target.amountVnd
            current.copy(
                budgetState = current.budgetState.copy(
                    todayPersonalSpentVnd = current.budgetState.todayPersonalSpentVnd + addedSpent
                ),
                transactions = updatedList
            )
        }
    }

    fun processIncomingNotification(packageName: String, title: String, body: String): ParseResult {
        val result = NotificationParser.parse(packageName, title, body, _uiState.value.bankApps)
        if (result is ParseResult.ValidTransaction) {
            updateState { current ->
                val (newBudgetState, finalRecord) =
                    BudgetCalculator.applyTransaction(current.budgetState, result.record)
                current.copy(
                    budgetState = newBudgetState,
                    transactions = listOf(finalRecord) + current.transactions
                )
            }
        }
        return result
    }

    fun simulateOverspend(percentOfDailyAllowance: Int = 150) {
        val snap = _uiState.value.snapshot
        val amount = (snap.todayDailyAllowanceVnd * percentOfDailyAllowance / 100L)
            .coerceAtLeast(50_000L)
        processIncomingNotification(
            packageName = "com.mbmobile",
            title = "MB Bank",
            body = "TK 0987****12 GD: -${BudgetCalculator.formatVnd(amount).replace("đ", " VND")} Chi tiêu nhóm cuối tuần"
        )
    }

    fun simulateMidnightRollover(): String? {
        var morningMsg: String? = null
        updateState { current ->
            val nextDay = if (current.budgetState.currentDayOfMonth < current.budgetState.totalDaysInMonth) {
                current.budgetState.currentDayOfMonth + 1
            } else {
                1
            }
            val rolled = BudgetCalculator.rolloverToNewDay(current.budgetState, nextDay)
            morningMsg = if (rolled.lastRecalibrationDeltaVnd > 0L) {
                "Hôm qua bạn đã tiêu vượt ${BudgetCalculator.formatVnd(rolled.lastRecalibrationDeltaVnd)}, " +
                    "hệ thống đã tự động chia đều mức điều chỉnh nhẹ ${BudgetCalculator.formatVnd(rolled.lastRecalibrationPerDayVnd)}/ngày " +
                    "cho các ngày còn lại để bạn vẫn đủ chi tiêu cuối tháng."
            } else {
                "Chúc mừng! Hôm qua bạn giữ chi tiêu trong ngưỡng an toàn. Pin tài chính hôm nay đã được nạp đầy!"
            }
            current.copy(
                budgetState = rolled,
                lastMorningMessage = morningMsg
            )
        }
        return morningMsg
    }

    fun resetDemoData() {
        val fresh = MonthBudgetState(onboardingCompleted = true)
        updateState {
            AppUiState(
                budgetState = fresh,
                snapshot = BudgetCalculator.computeSnapshot(fresh),
                transactions = defaultDemoTransactions(),
                bankApps = NotificationParser.defaultBankApps,
                lastMorningMessage = null,
                verificationLogs = it.verificationLogs
            )
        }
    }

    fun recordVerificationLog(
        testCaseId: String,
        requirementCode: String,
        measuredValue: String,
        specTarget: String,
        passed: Boolean
    ) {
        val entry = VerificationLogEntry(
            id = UUID.randomUUID().toString(),
            testCaseId = testCaseId,
            requirementCode = requirementCode,
            measuredValue = measuredValue,
            specTarget = specTarget,
            passed = passed
        )
        updateState { current ->
            current.copy(verificationLogs = (listOf(entry) + current.verificationLogs).take(30))
        }
    }

    fun clearVerificationLogs() {
        updateState { current ->
            current.copy(verificationLogs = emptyList())
        }
    }

    fun buildVerificationLogReport(): String {
        val state = _uiState.value
        val snap = state.snapshot
        val logs = state.verificationLogs
        val timeFormatter = SimpleDateFormat("HH:mm:ss dd/MM/yyyy", Locale.getDefault())

        return buildString {
            appendLine("=== NHẬT KÝ KIỂM THỬ (EDP VERIFICATION LOG) • LƯƠNG NGÀY ===")
            appendLine("1. Tham số đặc tả & Trạng thái hệ thống hiện tại:")
            appendLine("- Trợ cấp tháng: ${BudgetCalculator.formatVnd(state.budgetState.monthlyAllowanceVnd)} | Chi cố định: ${BudgetCalculator.formatVnd(state.budgetState.totalFixedVnd)}")
            appendLine("- Định mức an toàn hôm nay: ${BudgetCalculator.formatVnd(snap.todayRemainingVnd)} / ${BudgetCalculator.formatVnd(snap.todayDailyAllowanceVnd)} (${snap.batteryPercent}%)")
            appendLine("- Ngưỡng Pin tài chính: Xanh > ${BudgetCalculator.SAFE_BATTERY_THRESHOLD_PCT}% | Vàng ${BudgetCalculator.CAUTION_BATTERY_THRESHOLD_PCT}–${BudgetCalculator.SAFE_BATTERY_THRESHOLD_PCT}% | Cam/Đỏ < ${BudgetCalculator.CAUTION_BATTERY_THRESHOLD_PCT}%")
            appendLine("- Sàn định mức an toàn tối thiểu: ${BudgetCalculator.formatVnd(BudgetCalculator.MIN_SAFE_FLOOR_VND)}/ngày | Đơn vị suất cơm: ${BudgetCalculator.formatVnd(state.budgetState.mealUnitPriceVnd)}")
            appendLine()
            appendLine("2. Kết quả kiểm thử theo đặc tả (Verification):")
            if (logs.isEmpty()) {
                appendLine("- Chưa có bài kiểm thử nào được chạy trong phiên này. Vui lòng chạy TC-1 đến TC-4 trong tab Kiểm thử.")
            } else {
                val passedCount = logs.count { it.passed }
                appendLine("- Tổng số lượt đo đã ghi nhận: ${logs.size} (Đạt: $passedCount/${logs.size})")
                logs.forEach { log ->
                    val statusText = if (log.passed) "ĐẠT" else "CHƯA ĐẠT"
                    appendLine("  • [${log.testCaseId} | ${log.requirementCode}] $statusText — Đo được: ${log.measuredValue} (Mục tiêu: ${log.specTarget}) lúc ${timeFormatter.format(Date(log.timestampMillis))}")
                }
            }
        }
    }

    private fun loadInitialState(): AppUiState {
        val raw = prefs.getString(KEY_STATE_JSON, null)
        if (raw.isNullOrBlank()) {
            val initialBudget = MonthBudgetState()
            return AppUiState(
                budgetState = initialBudget,
                snapshot = BudgetCalculator.computeSnapshot(initialBudget),
                transactions = defaultDemoTransactions(),
                bankApps = NotificationParser.defaultBankApps
            )
        }
        return try {
            val root = JSONObject(raw)
            val b = root.getJSONObject("budget")
            val budget = MonthBudgetState(
                monthlyAllowanceVnd = b.optLong("monthlyAllowanceVnd", 4_500_000L),
                fixedRentVnd = b.optLong("fixedRentVnd", 1_500_000L),
                fixedUtilitiesVnd = b.optLong("fixedUtilitiesVnd", 350_000L),
                fixedOtherVnd = b.optLong("fixedOtherVnd", 150_000L),
                mealUnitPriceVnd = b.optLong("mealUnitPriceVnd", 30_000L),
                priorDaysPersonalSpentVnd = b.optLong("priorDaysPersonalSpentVnd", 420_000L),
                todayPersonalSpentVnd = b.optLong("todayPersonalSpentVnd", 0L),
                currentDayOfMonth = b.optInt("currentDayOfMonth", 8),
                totalDaysInMonth = b.optInt("totalDaysInMonth", 30),
                lastRecalibrationDeltaVnd = b.optLong("lastRecalibrationDeltaVnd", 0L),
                lastRecalibrationPerDayVnd = b.optLong("lastRecalibrationPerDayVnd", 0L),
                needsAllowanceSetupPrompt = b.optBoolean("needsAllowanceSetupPrompt", false),
                cooldownUntilMillis = b.optLong("cooldownUntilMillis", 0L),
                nextExpenseIsSplitBill = b.optBoolean("nextExpenseIsSplitBill", false),
                onboardingCompleted = b.optBoolean("onboardingCompleted", false),
                monitorEnabled = b.optBoolean("monitorEnabled", true)
            )
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            val txs = (0 until txArr.length()).map { i ->
                val o = txArr.getJSONObject(i)
                TransactionRecord(
                    id = o.getString("id"),
                    bankName = o.getString("bankName"),
                    packageName = o.getString("packageName"),
                    type = TransactionType.valueOf(o.getString("type")),
                    amountVnd = o.getLong("amountVnd"),
                    note = o.getString("note"),
                    status = TransactionStatus.valueOf(o.getString("status")),
                    timestampMillis = o.getLong("timestampMillis"),
                    splitExpiresAtMillis = if (o.has("splitExpiresAtMillis") && !o.isNull("splitExpiresAtMillis")) {
                        o.getLong("splitExpiresAtMillis")
                    } else null
                )
            }
            val banksArr = root.optJSONArray("bankApps")
            val savedEnabledMap = if (banksArr != null && banksArr.length() > 0) {
                (0 until banksArr.length()).associate { i ->
                    val o = banksArr.getJSONObject(i)
                    o.getString("packageName") to o.getBoolean("enabled")
                }
            } else {
                emptyMap()
            }
            val banks = NotificationParser.defaultBankApps.map { defaultBank ->
                defaultBank.copy(enabled = savedEnabledMap[defaultBank.packageName] ?: defaultBank.enabled)
            }
            val logsArr = root.optJSONArray("verificationLogs") ?: JSONArray()
            val logs = (0 until logsArr.length()).map { i ->
                val o = logsArr.getJSONObject(i)
                VerificationLogEntry(
                    id = o.getString("id"),
                    testCaseId = o.getString("testCaseId"),
                    requirementCode = o.getString("requirementCode"),
                    measuredValue = o.getString("measuredValue"),
                    specTarget = o.getString("specTarget"),
                    passed = o.getBoolean("passed"),
                    timestampMillis = o.getLong("timestampMillis")
                )
            }
            AppUiState(
                budgetState = budget,
                snapshot = BudgetCalculator.computeSnapshot(budget),
                transactions = txs,
                bankApps = banks,
                lastMorningMessage = root.optString("lastMorningMessage", "").ifBlank { null },
                verificationLogs = logs
            )
        } catch (_: Exception) {
            AppUiState()
        }
    }

    private fun persistState(state: AppUiState) {
        val root = JSONObject()
        val b = state.budgetState
        root.put("budget", JSONObject().apply {
            put("monthlyAllowanceVnd", b.monthlyAllowanceVnd)
            put("fixedRentVnd", b.fixedRentVnd)
            put("fixedUtilitiesVnd", b.fixedUtilitiesVnd)
            put("fixedOtherVnd", b.fixedOtherVnd)
            put("mealUnitPriceVnd", b.mealUnitPriceVnd)
            put("priorDaysPersonalSpentVnd", b.priorDaysPersonalSpentVnd)
            put("todayPersonalSpentVnd", b.todayPersonalSpentVnd)
            put("currentDayOfMonth", b.currentDayOfMonth)
            put("totalDaysInMonth", b.totalDaysInMonth)
            put("lastRecalibrationDeltaVnd", b.lastRecalibrationDeltaVnd)
            put("lastRecalibrationPerDayVnd", b.lastRecalibrationPerDayVnd)
            put("needsAllowanceSetupPrompt", b.needsAllowanceSetupPrompt)
            put("cooldownUntilMillis", b.cooldownUntilMillis)
            put("nextExpenseIsSplitBill", b.nextExpenseIsSplitBill)
            put("onboardingCompleted", b.onboardingCompleted)
            put("monitorEnabled", b.monitorEnabled)
        })
        root.put("transactions", JSONArray().apply {
            state.transactions.take(50).forEach { tx ->
                put(JSONObject().apply {
                    put("id", tx.id)
                    put("bankName", tx.bankName)
                    put("packageName", tx.packageName)
                    put("type", tx.type.name)
                    put("amountVnd", tx.amountVnd)
                    put("note", tx.note)
                    put("status", tx.status.name)
                    put("timestampMillis", tx.timestampMillis)
                    if (tx.splitExpiresAtMillis != null) {
                        put("splitExpiresAtMillis", tx.splitExpiresAtMillis)
                    }
                })
            }
        })
        root.put("bankApps", JSONArray().apply {
            state.bankApps.forEach { bank ->
                put(JSONObject().apply {
                    put("packageName", bank.packageName)
                    put("displayName", bank.displayName)
                    put("enabled", bank.enabled)
                })
            }
        })
        root.put("verificationLogs", JSONArray().apply {
            state.verificationLogs.take(30).forEach { log ->
                put(JSONObject().apply {
                    put("id", log.id)
                    put("testCaseId", log.testCaseId)
                    put("requirementCode", log.requirementCode)
                    put("measuredValue", log.measuredValue)
                    put("specTarget", log.specTarget)
                    put("passed", log.passed)
                    put("timestampMillis", log.timestampMillis)
                })
            }
        })
        if (state.lastMorningMessage != null) {
            root.put("lastMorningMessage", state.lastMorningMessage)
        }
        prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply()
    }

    private fun defaultDemoTransactions(): List<TransactionRecord> {
        val now = System.currentTimeMillis()
        return listOf(
            TransactionRecord(
                id = "seed-1",
                bankName = "MB Bank",
                packageName = "com.mbmobile",
                type = TransactionType.INCOME,
                amountVnd = 4_500_000L,
                note = "Trợ cấp gia đình đầu tháng",
                timestampMillis = now - 7L * 86_400_000L
            ),
            TransactionRecord(
                id = "seed-2",
                bankName = "MoMo",
                packageName = "com.mservice.momotransfer",
                type = TransactionType.EXPENSE,
                amountVnd = 90_000L,
                note = "Trả hộ tiền cơm nhóm 3 bạn (chờ hoàn)",
                status = TransactionStatus.PENDING_SPLIT,
                timestampMillis = now - 3_600_000L,
                splitExpiresAtMillis = now + 23L * 3_600_000L
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "luong_ngay_tdcn_prefs"
        private const val KEY_STATE_JSON = "app_ui_state_tdcn_v1"

        @Volatile
        private var instance: BudgetRepository? = null

        fun getInstance(context: Context): BudgetRepository {
            return instance ?: synchronized(this) {
                instance ?: BudgetRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
