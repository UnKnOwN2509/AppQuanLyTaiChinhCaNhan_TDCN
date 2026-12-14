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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
fun OnboardingScreen(
    uiState: AppUiState,
    permissions: PermissionStatus,
    onQuickPresetAllowance: (Long, Long) -> Unit,
    onRequestNotificationListener: () -> Unit,
    onRequestUsageStats: () -> Unit,
    onRequestPostNotification: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onContinueToApp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = SafeGreen,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Lương Ngày • SafeSpend",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "Trợ lý chi tiêu theo ngày cho tân sinh viên",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        }

        // Phac thao 1: Trust-first Privacy Shield
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SafeGreenBg)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cam kết bảo mật 100% cục bộ (Offline-First)",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14532D)
                )
                Text(
                    text = "• Chỉ trích xuất giao dịch (+/- tiền) từ app ngân hàng/ví.\n" +
                        "• Tự động chặn tuyệt đối mã OTP, mật khẩu, tin nhắn riêng tư và quảng cáo.\n" +
                        "• Không đăng nhập tài khoản ngân hàng, không gửi dữ liệu lên máy chủ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF166534)
                )
            }
        }

        // Thiet lap nhanh muc tro cap dau thang (Khoi 1)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Xem nhanh Lương ngày của bạn",
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "Chọn mức trợ cấp hàng tháng (tạm trừ 2tr tiền trọ, điện, nước) để xem định mức an toàn mỗi ngày:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val presets = listOf(
                        3_500_000L to "3,5 triệu",
                        4_500_000L to "4,5 triệu",
                        5_500_000L to "5,5 triệu"
                    )
                    presets.forEach { (amount, label) ->
                        val selected = uiState.budgetState.monthlyAllowanceVnd == amount
                        if (selected) {
                            Button(
                                onClick = { onQuickPresetAllowance(amount, 2_000_000L) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onQuickPresetAllowance(amount, 2_000_000L) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Text(
                    text = "Định mức gợi ý: ~${BudgetCalculator.formatVnd(uiState.snapshot.todayDailyAllowanceVnd)}/ngày (~${BudgetCalculator.formatMeals(uiState.snapshot.mealEquivalent)} suất cơm)",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodySmall,
                    color = SafeGreen
                )
            }
        }

        Text(
            text = "Cấp quyền để tự động hóa hoàn toàn (Zero-friction)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextDark
        )

        PermissionCard(
            icon = Icons.Default.NotificationsActive,
            title = "1. Đọc thông báo biến động số dư",
            description = "Tự động cập nhật thu/chi từ MB, VCB, BIDV, MoMo mà không cần ghi chép tay.",
            granted = permissions.notificationListenerGranted,
            onGrantClick = onRequestNotificationListener
        )

        PermissionCard(
            icon = Icons.Default.Visibility,
            title = "2. Nhận diện mở app ngân hàng",
            description = "Tạo 'khoảng dừng nhận thức' quy đổi suất cơm ngay trước khi bạn quét mã QR.",
            granted = permissions.usageStatsGranted,
            onGrantClick = onRequestUsageStats
        )

        PermissionCard(
            icon = Icons.Default.BatteryChargingFull,
            title = "3. Hiển thị thông báo nổi & Giữ chạy nền",
            description = "Đẩy thẻ nhắc nhẹ ở mép trên màn hình và giúp Widget Pin tài chính luôn cập nhật.",
            granted = permissions.postNotificationGranted && permissions.batteryOptimizationIgnored,
            onGrantClick = {
                if (!permissions.postNotificationGranted) {
                    onRequestPostNotification()
                } else {
                    onRequestBatteryOptimization()
                }
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onContinueToApp,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SafeGreen)
        ) {
            Text(
                text = "Bắt đầu sử dụng",
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Gợi ý kiểm thử: Vào tab 'Kiểm thử' để chạy bộ Test Case theo đặc tả FR1–FR4 mà không cần chờ giao dịch ngân hàng thật.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onGrantClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) SafeGreen else PrimaryBlue,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.SemiBold, color = TextDark)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (granted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Đã cấp",
                    tint = SafeGreen
                )
            } else {
                OutlinedButton(
                    onClick = onGrantClick,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cấp quyền")
                }
            }
        }
    }
}
