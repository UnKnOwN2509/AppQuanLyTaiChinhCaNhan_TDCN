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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tdcn.luongngay.data.AppUiState
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.ui.theme.PrimaryBlue
import com.tdcn.luongngay.ui.theme.SafeGreen
import com.tdcn.luongngay.ui.theme.SafeGreenBg
import com.tdcn.luongngay.ui.theme.TextDark
import com.tdcn.luongngay.ui.theme.TextMuted
import com.tdcn.luongngay.util.PermissionStatus

@Composable
fun ShieldMonitorScreen(
    uiState: AppUiState,
    permissions: PermissionStatus,
    onToggleMonitor: (Boolean) -> Unit,
    onToggleBankApp: (String) -> Unit,
    onClearCooldown: () -> Unit,
    onOpenPermissionsSetup: () -> Unit,
    onPreviewHeadsUp: () -> Unit
) {
    val now = System.currentTimeMillis()
    val cooldownRemainingMin = ((uiState.budgetState.cooldownUntilMillis - now) / 60_000L).coerceAtLeast(0L)
    val inCooldown = uiState.budgetState.cooldownUntilMillis > now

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
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Khoảng dừng nhận thức khi mở App Bank",
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "Tự động hiện thẻ nhắc nhẹ ở mép trên khi bạn mở app ngân hàng chuẩn bị quét mã QR (không che camera/QR).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Switch(
                        checked = uiState.budgetState.monitorEnabled,
                        onCheckedChange = onToggleMonitor
                    )
                }
            }
        }

        if (inCooldown || uiState.budgetState.nextExpenseIsSplitBill) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (inCooldown) {
                            Text(
                                text = "Chế độ [Chỉ xem số dư] đang bật: Tạm tắt nhắc thêm ${cooldownRemainingMin + 1} phút",
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryBlue
                            )
                            OutlinedButton(onClick = onClearCooldown) {
                                Text("Bật nhắc lại ngay")
                            }
                        }
                        if (uiState.budgetState.nextExpenseIsSplitBill) {
                            Text(
                                text = "Chế độ [Trả hộ / Chia tiền] đang chờ: Giao dịch chi tiếp theo sẽ tự động treo 24h.",
                                fontWeight = FontWeight.SemiBold,
                                color = SafeGreen
                            )
                        }
                    }
                }
            }
        }

        // Xem truoc the Heads-up Notification (Phac thao 4)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SafeGreenBg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Xem trước Thông báo nổi (Heads-up)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14532D)
                    )
                    Text(
                        text = BudgetCalculator.buildCognitivePauseMessage(uiState.snapshot),
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark
                    )
                    Text(
                        text = "2 nút 1 chạm trên thông báo: [Trả hộ / Chia tiền] • [Chỉ xem số dư]",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF166534)
                    )
                    Button(
                        onClick = onPreviewHeadsUp,
                        colors = ButtonDefaults.buttonColors(containerColor = SafeGreen)
                    ) {
                        Text("Thử bật thông báo nổi ngay", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ứng dụng Ngân hàng & Ví đang bảo vệ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Button(
                    onClick = onOpenPermissionsSetup,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text(
                        text = if (permissions.notificationListenerGranted && permissions.usageStatsGranted) {
                            "Quyền đã sẵn sàng"
                        } else {
                            "Kiểm tra quyền"
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        items(uiState.bankApps, key = { it.packageName }) { bank ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = bank.displayName, fontWeight = FontWeight.SemiBold, color = TextDark)
                        Text(text = bank.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Switch(
                        checked = bank.enabled,
                        onCheckedChange = { onToggleBankApp(bank.packageName) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
