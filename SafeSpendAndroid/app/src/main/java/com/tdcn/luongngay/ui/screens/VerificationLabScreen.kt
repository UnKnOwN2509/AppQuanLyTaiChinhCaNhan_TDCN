package com.tdcn.luongngay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tdcn.luongngay.data.AppUiState
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.domain.NotificationParser
import com.tdcn.luongngay.domain.ParseResult
import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.MonthBudgetState
import com.tdcn.luongngay.ui.theme.CautionAmber
import com.tdcn.luongngay.ui.theme.PrimaryBlue
import com.tdcn.luongngay.ui.theme.SafeGreen
import com.tdcn.luongngay.ui.theme.SafeGreenBg
import com.tdcn.luongngay.ui.theme.SoftAlertOrange
import com.tdcn.luongngay.ui.theme.SoftAlertOrangeBg
import com.tdcn.luongngay.ui.theme.TextDark
import com.tdcn.luongngay.ui.theme.TextMuted
import com.tdcn.luongngay.widget.FinancialBatteryWidgetProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VerificationLabScreen(
    uiState: AppUiState,
    onSimulateNotification: (String, String, String) -> ParseResult,
    onTriggerCognitivePause: (String) -> Unit,
    onPauseSplitAction: () -> Unit,
    onPauseCheckOnlyAction: () -> Unit,
    onSimulateOverspend: (Int) -> Unit,
    onSimulateMidnightRollover: () -> Unit,
    onRecordVerificationLog: (String, String, String, String, Boolean) -> Unit,
    onClearVerificationLogs: () -> Unit,
    onResetDemo: () -> Unit,
    onShareVerificationReport: () -> Unit
) {
    val context = LocalContext.current
    var tc1Summary by remember { mutableStateOf<String?>(null) }
    var tc1Details by remember { mutableStateOf<List<String>>(emptyList()) }
    var inAppHeadsUpBank by remember { mutableStateOf<String?>(null) }
    var demoStatusNote by remember { mutableStateOf<String?>(null) }

    fun executeTc1RegexAndNoiseFilter() {
        val samples = NotificationParser.buildTwentyTestNotifications()
        var validMatched = 0
        var noiseBlocked = 0
        val logs = mutableListOf<String>()
        val startNs = System.nanoTime()

        samples.forEach { sample ->
            val res = onSimulateNotification(sample.packageName, sample.title, sample.text)
            val line = when (res) {
                is ParseResult.ValidTransaction -> {
                    if (sample.expectedValid) validMatched++
                    "[NHẬN] ${res.record.bankName}: ${BudgetCalculator.formatVnd(res.record.amountVnd)}"
                }
                is ParseResult.FilteredNoise -> {
                    if (!sample.expectedValid) noiseBlocked++
                    "[CHẶN] ${sample.title}: ${res.reason}"
                }
            }
            logs.add(line)
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0)
        val elapsedStr = String.format(Locale.US, "%.1f ms", elapsedMs)
        val passed = validMatched == 10 && noiseBlocked == 10
        val measured = "$validMatched/10 giao dịch, $noiseBlocked/10 chặn nhiễu ($elapsedStr)"

        tc1Summary = "TC-1: $measured"
        tc1Details = logs
        onRecordVerificationLog(
            "TC-1",
            "FR1 / NFR1",
            measured,
            "10/10 GD & 10/10 chặn nhiễu (< 500 ms)",
            passed
        )
    }

    fun executeTc2BatteryThresholds() {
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
        val safeSnap = BudgetCalculator.computeSnapshot(base)
        val cautionSnap = BudgetCalculator.computeSnapshot(base.copy(todayPersonalSpentVnd = 55_000L))
        val overSnap = BudgetCalculator.computeSnapshot(base.copy(todayPersonalSpentVnd = 80_000L))

        val widgetStartNs = System.nanoTime()
        FinancialBatteryWidgetProvider.refreshAll(context)
        val widgetMs = (System.nanoTime() - widgetStartNs) / 1_000_000.0

        val passed = safeSnap.batteryLevel == BatteryLevel.SAFE &&
            cautionSnap.batteryLevel == BatteryLevel.CAUTION &&
            overSnap.batteryLevel == BatteryLevel.OVER_LIMIT &&
            safeSnap.todayDailyAllowanceVnd == 90_000L &&
            widgetMs < 2_000.0

        val measured = "${safeSnap.batteryPercent}% -> ${cautionSnap.batteryPercent}% -> ${overSnap.batteryPercent}% | Widget: ${String.format(Locale.US, "%.1f ms", widgetMs)}"
        demoStatusNote = "TC-2 (FR2): Đã kiểm tra 3 ngưỡng Pin & cập nhật Widget (${String.format(Locale.US, "%.1f ms", widgetMs)})."
        onRecordVerificationLog(
            "TC-2",
            "FR2",
            measured,
            "3 ngưỡng Pin & cập nhật Widget < 2.000 ms",
            passed
        )
    }

    fun executeTc3CognitivePause(bankName: String) {
        val startNs = System.nanoTime()
        onTriggerCognitivePause(bankName)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        inAppHeadsUpBank = bankName

        val measured = String.format(Locale.US, "Độ trễ kích hoạt %.1f ms (%s)", elapsedMs, bankName)
        val passed = elapsedMs < 1_500.0
        demoStatusNote = "TC-3 (FR3 / NFR2): $measured — đã mở Heads-up ở mép trên."
        onRecordVerificationLog(
            "TC-3",
            "FR3 / NFR2",
            measured,
            "Hiển thị Heads-up < 1.500 ms kèm 2 nút",
            passed
        )
    }

    fun executeTc4OverspendRecalibration() {
        onSimulateOverspend(150)
        onSimulateMidnightRollover()
        val snap = uiState.snapshot
        val passed = snap.todayDailyAllowanceVnd >= BudgetCalculator.MIN_SAFE_FLOOR_VND
        val measured = "Định mức hôm sau còn ${BudgetCalculator.formatVnd(snap.todayDailyAllowanceVnd)} (> 0đ)"
        demoStatusNote = "TC-4 (FR4): Đã giả lập vượt 150% và cân bằng lại lúc 00:00."
        onRecordVerificationLog(
            "TC-4",
            "FR4",
            measured,
            "Chia đều phần vượt chi & giữ sàn >= 10.000đ",
            passed
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kiểm thử & Xác minh (EDP Bước 7 — Verification)",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Thực thi Test Case gắn với từng yêu cầu đặc tả (FR1–FR4, NFR1–NFR2), ghi nhận giá trị đo thực tế và trình diễn kịch bản bối cảnh sử dụng tại lớp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onResetDemo()
                                tc1Summary = null
                                tc1Details = emptyList()
                                inAppHeadsUpBank = null
                                demoStatusNote = "Đã khôi phục dữ liệu mẫu đầu tháng."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Khôi phục mẫu", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = onShareVerificationReport,
                            colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Xuất Nhật ký", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Xem truoc Heads-up Notification ngay trong app (2 nut dung dac ta FR3)
        if (inAppHeadsUpBank != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SafeGreenBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Khoảng dừng nhận thức • $inAppHeadsUpBank",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF14532D)
                        )
                        Text(
                            text = BudgetCalculator.buildCognitivePauseMessage(uiState.snapshot),
                            color = TextDark,
                            fontWeight = FontWeight.Medium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onPauseSplitAction()
                                    inAppHeadsUpBank = null
                                    demoStatusNote = "Đã chọn [Trả hộ / Chia tiền]: tạm treo 24h để không trừ nhầm định mức ngày."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Trả hộ / Chia tiền", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    onPauseCheckOnlyAction()
                                    inAppHeadsUpBank = null
                                    demoStatusNote = "Đã chọn [Chỉ xem số dư]: bật Cooldown 10 phút tránh làm phiền."
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Chỉ xem số dư", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Muc 1: Kich ban Demo 4 buoc tai lop (Muc 3.6 Rubric)
        item {
            SectionCard(
                title = "1. Kịch bản Demo 4 bước tại lớp (Mục 3.6)",
                description = "Trình diễn mạch xuyên suốt từ lúc nhận trợ cấp đầu tháng đến khi mở app ngân hàng quét QR và tự cân bằng lúc 00:00:"
            ) {
                DemoStepRow(
                    step = 1,
                    title = "Bước 1 (FR1): Nhận trợ cấp đầu tháng +4,5tr",
                    detail = "Kích hoạt thẻ tách tiền trọ/điện nước để tính định mức ngày.",
                    buttonText = "Chạy B1"
                ) {
                    onResetDemo()
                    onSimulateNotification(
                        "com.mbmobile",
                        "MB Bank",
                        "TK 0987****12 GD: +4.500.000 VND Bo me chuyen tro cap dau thang"
                    )
                    demoStatusNote = "Bước 1: Đã nhận +4,5tr — chuyển sang tab 'Pin ngày' để xem thẻ tách chi cố định."
                }
                DemoStepRow(
                    step = 2,
                    title = "Bước 2 (FR3): Mở MB Bank chuẩn bị quét QR",
                    detail = "Đẩy Heads-up ở mép trên màn hình kèm quy đổi suất cơm & 2 nút nhanh.",
                    buttonText = "Chạy B2"
                ) {
                    executeTc3CognitivePause("MB Bank")
                }
                DemoStepRow(
                    step = 3,
                    title = "Bước 3 (FR2): Thanh toán QR -35k / -45k",
                    detail = "Cập nhật số dư an toàn, đổi màu Pin (Xanh -> Vàng -> Cam).",
                    buttonText = "Chạy B3"
                ) {
                    onSimulateNotification("com.VCB", "Vietcombank", "SD TK 1029**** -35.000 VND Com trua")
                    onSimulateNotification("com.mservice.momotransfer", "MoMo", "Thanh toán -45.000đ Tra sua")
                    demoStatusNote = "Bước 3: Đã trừ -35k và -45k, Pin tài chính & Widget đã cập nhật màu."
                }
                DemoStepRow(
                    step = 4,
                    title = "Bước 4 (FR4): Chi vượt 150% -> Qua 00:00",
                    detail = "Chia đều khoản vượt chi (Delta) nhẹ sang các ngày còn lại.",
                    buttonText = "Chạy B4"
                ) {
                    executeTc4OverspendRecalibration()
                }
                if (!demoStatusNote.isNullOrBlank()) {
                    Text(
                        text = demoStatusNote!!,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryBlue
                    )
                }
            }
        }

        // Muc 2: Bo Test Case Verification gan ma Dac ta (Muc 3.5 Rubric)
        item {
            SectionCard(
                title = "2. Bộ Test Case Verification theo đặc tả (Mục 3.5)",
                description = "Chạy kiểm thử từng khối chức năng, đo giá trị thực tế và ghi trực tiếp vào Nhật ký kiểm thử:"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { executeTc1RegexAndNoiseFilter() },
                        colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("TC-1: Lọc 20 mẫu (FR1)", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = { executeTc2BatteryThresholds() },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("TC-2: Ngưỡng Pin (FR2)", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { executeTc3CognitivePause("MoMo") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("TC-3: Mở MoMo (FR3)", color = CautionAmber, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { executeTc4OverspendRecalibration() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("TC-4: Vượt 150% (FR4)", color = SoftAlertOrange, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (tc1Summary != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tc1Summary!!,
                        fontWeight = FontWeight.Bold,
                        color = SafeGreen,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (tc1Details.isNotEmpty()) {
            items(tc1Details.take(6)) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (line.startsWith("[NHẬN]")) SafeGreen else TextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }

        // Muc 3: Nhat ky kiem thu Verification Log
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3. Nhật ký kiểm thử (${uiState.verificationLogs.size} lượt đo)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                if (uiState.verificationLogs.isNotEmpty()) {
                    TextButton(onClick = onClearVerificationLogs) {
                        Text("Xóa nhật ký")
                    }
                }
            }
        }

        if (uiState.verificationLogs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Text(
                        text = "Chưa có lượt đo nào. Hãy bấm các nút TC-1 đến TC-4 phía trên để hệ thống đo và lưu kết quả đối chiếu với Specification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(uiState.verificationLogs, key = { it.id }) { log ->
                val timeText = remember(log.timestampMillis) {
                    SimpleDateFormat("HH:mm:ss dd/MM", Locale.getDefault()).format(Date(log.timestampMillis))
                }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (log.passed) Color.White else SoftAlertOrangeBg
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${log.testCaseId} • ${log.requirementCode}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextDark
                            )
                            Text(
                                text = if (log.passed) "ĐẠT" else "CHƯA ĐẠT",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (log.passed) SafeGreen else SoftAlertOrange
                            )
                        }
                        Text(
                            text = "Đo được: ${log.measuredValue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextDark
                        )
                        Text(
                            text = "Mục tiêu: ${log.specTarget} • $timeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DemoStepRow(
    step: Int,
    title: String,
    detail: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "$step. $title",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            OutlinedButton(onClick = onClick, shape = RoundedCornerShape(10.dp)) {
                Text(buttonText, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = title, fontWeight = FontWeight.Bold, color = TextDark)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            Spacer(modifier = Modifier.height(4.dp))
            content()
        }
    }
}
