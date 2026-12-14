package com.tdcn.luongngay.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tdcn.luongngay.data.AppUiState
import com.tdcn.luongngay.service.BankAppMonitorService
import com.tdcn.luongngay.ui.theme.CautionAmber
import com.tdcn.luongngay.ui.theme.CautionAmberBg
import com.tdcn.luongngay.ui.theme.PrimaryBlue
import com.tdcn.luongngay.ui.theme.SafeGreen
import com.tdcn.luongngay.ui.theme.SafeGreenBg
import com.tdcn.luongngay.ui.theme.TextDark
import com.tdcn.luongngay.ui.theme.TextMuted
import com.tdcn.luongngay.util.PermissionStatus

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    permissions: PermissionStatus,
    onToggleMonitor: (Boolean) -> Unit,
    onToggleBankApp: (String) -> Unit,
    onClearCooldown: () -> Unit,
    onRestartMonitorService: () -> Unit,
    onRequestNotificationListener: () -> Unit,
    onRequestUsageStats: () -> Unit,
    onRequestPostNotification: () -> Unit,
    onRequestFloatingNotifSettings: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onPreviewHeadsUp: () -> Unit,
    onOpenPermissionsSetup: () -> Unit
) {
    val now = System.currentTimeMillis()
    val cooldownRemainingMin = ((uiState.budgetState.cooldownUntilMillis - now) / 60_000L).coerceAtLeast(0L)
    val inCooldown = uiState.budgetState.cooldownUntilMillis > now
    val serviceRunning = BankAppMonitorService.isRunning

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Muc 1: Tat ca quyen can bat (dac biet la Thong bao noi & The noi mep tren)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quyền hệ thống & Thông báo nổi",
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (serviceRunning) SafeGreenBg else CautionAmberBg)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (serviceRunning) "Đang chạy nền" else "Chưa chạy",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (serviceRunning) SafeGreen else CautionAmber
                            )
                        }
                    }

                    Text(
                        text = "Để thẻ nhắc tự động hiện khi bạn mở app ngân hàng quét QR, hãy bật đủ các quyền dưới đây (đặc biệt là mục Thông báo nổi & Thẻ nổi mép trên):",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    SettingsPermissionRow(
                        icon = Icons.Default.NotificationsNone,
                        title = "1. Thông báo nổi (Heads-up / Banner)",
                        subtitle = if (permissions.postNotificationGranted) {
                            "Nhớ bật kiểu 'Thông báo nổi / Biểu ngữ' trong cài đặt kênh"
                        } else {
                            "Chưa cấp quyền gửi thông báo"
                        },
                        granted = permissions.postNotificationGranted && permissions.pauseChannelHighImportance,
                        buttonText = if (permissions.postNotificationGranted) "Cài đặt nổi" else "Cho phép",
                        onClick = {
                            if (!permissions.postNotificationGranted) {
                                onRequestPostNotification()
                            } else {
                                onRequestFloatingNotifSettings()
                            }
                        }
                    )

                    SettingsPermissionRow(
                        icon = Icons.Default.Layers,
                        title = "2. Thẻ nổi mép trên (Hiển thị trên app khác)",
                        subtitle = "Hiển thị thẻ nhắc gọn ở mép trên khi mở MB, VCB, VietinBank, MoMo",
                        granted = permissions.overlayGranted,
                        buttonText = if (permissions.overlayGranted) "Đã bật" else "Bật ngay",
                        onClick = onRequestOverlayPermission
                    )

                    SettingsPermissionRow(
                        icon = Icons.Default.NotificationsActive,
                        title = "3. Đọc thông báo biến động số dư",
                        subtitle = "Tự động trích xuất +/- tiền cục bộ trên máy",
                        granted = permissions.notificationListenerGranted,
                        buttonText = if (permissions.notificationListenerGranted) "Đã bật" else "Bật ngay",
                        onClick = onRequestNotificationListener
                    )

                    SettingsPermissionRow(
                        icon = Icons.Default.Visibility,
                        title = "4. Truy cập dữ liệu sử dụng",
                        subtitle = "Phát hiện thời điểm mở ứng dụng ngân hàng/ví",
                        granted = permissions.usageStatsGranted,
                        buttonText = if (permissions.usageStatsGranted) "Đã bật" else "Bật ngay",
                        onClick = onRequestUsageStats
                    )

                    SettingsPermissionRow(
                        icon = Icons.Default.BatteryChargingFull,
                        title = "5. Không tối ưu hóa pin",
                        subtitle = "Tránh hệ điều hành tắt dịch vụ chạy nền",
                        granted = permissions.batteryOptimizationIgnored,
                        buttonText = if (permissions.batteryOptimizationIgnored) "Đã bật" else "Bật ngay",
                        onClick = onRequestBatteryOptimization
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPreviewHeadsUp,
                            colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Thử hiện thẻ nhắc ngay", style = MaterialTheme.typography.labelSmall)
                        }
                        if (!serviceRunning) {
                            OutlinedButton(
                                onClick = onRestartMonitorService,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Khởi động dịch vụ", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Muc 2: Bat/tat Khoang dung nhan thuc & Cooldown
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                            text = "Hiện thẻ nhắc định mức an toàn ở mép trên mà không che khung quét QR.",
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

        // Muc 3: Danh sach 6 ngan hang / vi ho tro
        item {
            Text(
                text = "Ngân hàng & Ví điện tử được hỗ trợ (${uiState.bankApps.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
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

        // Muc 4: Mo lai man hinh Onboarding 2 buoc
        item {
            OutlinedButton(
                onClick = onOpenPermissionsSetup,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Mở lại hướng dẫn thiết lập ban đầu")
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FAFC))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) SafeGreen else PrimaryBlue,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = TextDark)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Đã bật",
                    tint = SafeGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                OutlinedButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Mở", style = MaterialTheme.typography.labelSmall)
                }
            }
        } else {
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(buttonText, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
