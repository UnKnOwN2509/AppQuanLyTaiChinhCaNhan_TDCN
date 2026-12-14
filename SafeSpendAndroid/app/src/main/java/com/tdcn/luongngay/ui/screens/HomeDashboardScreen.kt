package com.tdcn.luongngay.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tdcn.luongngay.data.AppUiState
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionStatus
import com.tdcn.luongngay.model.TransactionType
import com.tdcn.luongngay.ui.theme.CautionAmber
import com.tdcn.luongngay.ui.theme.CautionAmberBg
import com.tdcn.luongngay.ui.theme.PrimaryBlue
import com.tdcn.luongngay.ui.theme.SafeGreen
import com.tdcn.luongngay.ui.theme.SafeGreenBg
import com.tdcn.luongngay.ui.theme.SoftAlertOrange
import com.tdcn.luongngay.ui.theme.SoftAlertOrangeBg
import com.tdcn.luongngay.ui.theme.TextDark
import com.tdcn.luongngay.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    uiState: AppUiState,
    onUpdateAllowance: (Long, Long, Long, Long, Long) -> Unit,
    onDismissSetupPrompt: () -> Unit,
    onSettlePendingSplit: (String, Boolean) -> Unit,
    onQuickDemoExpense: (Long, String) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val snapshot = uiState.snapshot
    val budget = uiState.budgetState
    val pendingSplits = uiState.transactions.filter { it.status == TransactionStatus.PENDING_SPLIT }

    val (accentColor, bgColor, statusText, batteryIcon) = when (snapshot.batteryLevel) {
        BatteryLevel.SAFE -> Quad(SafeGreen, SafeGreenBg, "AN TOÀN • CHI TIÊU THOẢI MÁI", Icons.Default.BatteryChargingFull)
        BatteryLevel.CAUTION -> Quad(CautionAmber, CautionAmberBg, "CẨN TRỌNG • CÂN NHẮC TRƯỚC KHI QUÉT QR", Icons.Default.BatteryStd)
        BatteryLevel.OVER_LIMIT -> Quad(SoftAlertOrange, SoftAlertOrangeBg, "VƯỢT NGƯỠNG • HỆ THỐNG ĐÃ SAN SẺ NHẸ", Icons.Default.BatteryAlert)
    }
    val animatedAccent by animateColorAsState(targetValue = accentColor, label = "batteryAccent")
    val animatedBg by animateColorAsState(targetValue = bgColor, label = "batteryBg")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }

        // Khoi 1: The thiet lap nhanh dau thang khi phat hien nhan tro cap moi
        if (budget.needsAllowanceSetupPrompt) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFDBEAFE))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Phát hiện tiền trợ cấp đầu tháng mới!",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E3A8A)
                        )
                        Text(
                            text = "Tách ngay tiền trọ, điện nước, mạng để biết chính xác định mức ăn tiêu an toàn mỗi ngày.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1E40AF)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showEditDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                            ) {
                                Text("Tách chi cố định ngay")
                            }
                            TextButton(onClick = onDismissSetupPrompt) {
                                Text("Để sau")
                            }
                        }
                    }
                }
            }
        }

        // Khoi 4: Thong bao can bang nhe nhang tu sang hom sau
        if (!uiState.lastMorningMessage.isNullOrBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CautionAmberBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Tổng kết sáng nay (Tự cân bằng)",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.lastMorningMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }
        }

        // Khoi 2: Pin Tai Chinh (Zero-click Visual Hero Card)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(animatedBg)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = batteryIcon,
                                    contentDescription = null,
                                    tint = animatedAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = animatedAccent
                                )
                            }
                        }
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Chỉnh quỹ tháng", tint = TextMuted)
                        }
                    }

                    Text(
                        text = "Hôm nay bạn có thể tiêu an toàn:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    val displayAmount = if (snapshot.todayRemainingVnd >= 0L) {
                        BudgetCalculator.formatVnd(snapshot.todayRemainingVnd)
                    } else {
                        "Vượt ${BudgetCalculator.formatVnd(-snapshot.todayRemainingVnd)}"
                    }
                    Text(
                        text = displayAmount,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (snapshot.todayRemainingVnd >= 0L) TextDark else animatedAccent
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = animatedAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "~ ${BudgetCalculator.formatMeals(snapshot.mealEquivalent)} suất cơm cuối tháng (${BudgetCalculator.formatVnd(budget.mealUnitPriceVnd)}/suất)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    LinearProgressIndicator(
                        progress = { snapshot.batteryPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = animatedAccent,
                        trackColor = Color(0xFFE2E8F0)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pin ngày: ${snapshot.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = "Định mức hôm nay: ${BudgetCalculator.formatVnd(snapshot.todayDailyAllowanceVnd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // Thanh so sanh kep: Thoi gian da troi qua vs Ngan sach da tieu
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tốc độ chi tiêu tháng (Burn-rate)",
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "Ngày ${budget.currentDayOfMonth}/${budget.totalDaysInMonth}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    ComparisonBar(
                        label = "Thời gian đã trôi qua",
                        percent = snapshot.timeElapsedPercent,
                        barColor = PrimaryBlue
                    )
                    ComparisonBar(
                        label = "Ngân sách khả dụng đã tiêu",
                        percent = snapshot.budgetSpentPercent,
                        barColor = if (snapshot.burnRateWarning) SoftAlertOrange else SafeGreen
                    )

                    val burnAdvice = if (snapshot.burnRateWarning) {
                        "Bạn đang tiêu nhanh hơn tiến độ tháng (${snapshot.budgetSpentPercent}% vs ${snapshot.timeElapsedPercent}%). Hãy giữ nhịp chậm lại vài ngày nhé!"
                    } else {
                        "Nhịp chi tiêu rất ổn! Quỹ khả dụng còn lại: ${BudgetCalculator.formatVnd(snapshot.remainingMonthPoolVnd)} cho ${snapshot.remainingDaysInMonth} ngày tới."
                    }
                    Text(
                        text = burnAdvice,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (snapshot.burnRateWarning) SoftAlertOrange else TextMuted
                    )
                }
            }
        }

        // Mo phong quet QR nhanh de demo truc tiep ngay tren man hinh chinh
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mô phỏng quét QR nhanh",
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onQuickDemoExpense(25_000L, "Ăn sáng bánh mì & trà đá") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-25k Ăn sáng", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onQuickDemoExpense(35_000L, "Cơm trưa Bách Khoa") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-35k Cơm trưa", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onQuickDemoExpense(55_000L, "Trà sữa cùng bạn") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-55k Trà sữa", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        text = "Trên máy thật, app tự đọc thông báo ngân hàng • Dùng nhanh nút trên khi demo trên máy ảo.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        // Khoan cho hoan tien (Tra ho / Chia tien nhom 24h)
        if (pendingSplits.isNotEmpty()) {
            item {
                Text(
                    text = "Đang tạm treo (Trả hộ / Chia tiền 24h)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
            items(pendingSplits, key = { "split_${it.id}" }) { splitTx ->
                val isExpired = splitTx.splitExpiresAtMillis != null &&
                    splitTx.splitExpiresAtMillis <= System.currentTimeMillis()
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEEF2FF))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${splitTx.bankName} • ${BudgetCalculator.formatVnd(splitTx.amountVnd)}",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E3A8A)
                            )
                            Text(
                                text = if (isExpired) "Quá 24h • Xác nhận ngay" else "Chưa trừ định mức",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isExpired) FontWeight.Bold else FontWeight.Normal,
                                color = if (isExpired) SoftAlertOrange else PrimaryBlue
                            )
                        }
                        Text(
                            text = splitTx.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF3730A3)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSettlePendingSplit(splitTx.id, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Bạn đã trả lại", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onSettlePendingSplit(splitTx.id, false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Tính chi cá nhân", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Tom tat quy co dinh & Lich su giao dich tu dong
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lịch sử thu/chi tự động",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Savings, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cố định: ${BudgetCalculator.formatVnd(budget.totalFixedVnd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        items(uiState.transactions, key = { it.id }) { tx ->
            TransactionRow(tx)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showEditDialog) {
        AllowanceSettingsDialog(
            uiState = uiState,
            onDismiss = { showEditDialog = false },
            onSave = { allowance, rent, util, other, meal ->
                onUpdateAllowance(allowance, rent, util, other, meal)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun ComparisonBar(label: String, percent: Int, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            Text(text = "$percent%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = barColor)
        }
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = barColor,
            trackColor = Color(0xFFE2E8F0)
        )
    }
}

@Composable
private fun TransactionRow(tx: TransactionRecord) {
    val timeText = remember(tx.timestampMillis) {
        SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(Date(tx.timestampMillis))
    }
    val amountPrefix = if (tx.type == TransactionType.INCOME) "+" else "-"
    val amountColor = when {
        tx.type == TransactionType.INCOME -> SafeGreen
        tx.status == TransactionStatus.PENDING_SPLIT -> PrimaryBlue
        tx.status == TransactionStatus.SETTLED_SPLIT -> TextMuted
        else -> TextDark
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.bankName + when (tx.status) {
                        TransactionStatus.PENDING_SPLIT -> " • Chờ hoàn 24h"
                        TransactionStatus.SETTLED_SPLIT -> " • Đã hoàn tiền"
                        TransactionStatus.PERSONAL -> ""
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = tx.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2
                )
                Text(text = timeText, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$amountPrefix${BudgetCalculator.formatVnd(tx.amountVnd)}",
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun AllowanceSettingsDialog(
    uiState: AppUiState,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long, Long, Long) -> Unit
) {
    val b = uiState.budgetState
    var allowance by remember { mutableStateOf(b.monthlyAllowanceVnd.toString()) }
    var rent by remember { mutableStateOf(b.fixedRentVnd.toString()) }
    var utilities by remember { mutableStateOf(b.fixedUtilitiesVnd.toString()) }
    var other by remember { mutableStateOf(b.fixedOtherVnd.toString()) }
    var meal by remember { mutableStateOf(b.mealUnitPriceVnd.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thiết lập quỹ đầu tháng") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericField("Tổng trợ cấp & thu nhập tháng (đ)", allowance) { allowance = it }
                NumericField("Tiền phòng trọ cố định (đ)", rent) { rent = it }
                NumericField("Tiền điện, nước, mạng (đ)", utilities) { utilities = it }
                NumericField("Chi cố định khác (đ)", other) { other = it }
                NumericField("Đơn vị quy đổi 1 suất cơm (đ)", meal) { meal = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    allowance.toLongOrNull() ?: b.monthlyAllowanceVnd,
                    rent.toLongOrNull() ?: b.fixedRentVnd,
                    utilities.toLongOrNull() ?: b.fixedUtilitiesVnd,
                    other.toLongOrNull() ?: b.fixedOtherVnd,
                    meal.toLongOrNull() ?: b.mealUnitPriceVnd
                )
            }) {
                Text("Lưu & Tính định mức")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@Composable
private fun NumericField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
