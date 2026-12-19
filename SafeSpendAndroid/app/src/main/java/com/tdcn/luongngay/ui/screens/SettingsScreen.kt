package com.tdcn.luongngay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import com.tdcn.luongngay.ui.theme.SoftAlertOrange
import com.tdcn.luongngay.ui.theme.SoftAlertOrangeBg
import com.tdcn.luongngay.ui.theme.TextDark
import com.tdcn.luongngay.ui.theme.TextMuted
import com.tdcn.luongngay.util.PermissionStatus

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    permissions: PermissionStatus,
    onToggleMonitor: (Boolean) -> Unit,
    onTogglePostTxNotif: (Boolean) -> Unit,
    onClearCooldown: () -> Unit,
    onRestartMonitorService: () -> Unit,
    onRequestNotificationListener: () -> Unit,
    onRequestUsageStats: () -> Unit,
    onRequestPostNotification: () -> Unit,
    onRequestFloatingNotifSettings: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onPreviewHeadsUp: () -> Pair<Long, Long>,
    onOpenPermissionsSetup: () -> Unit,
    onResetAllData: () -> Unit
) {
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var lastLatencyText by remember { mutableStateOf<String?>(null) }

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
        // Muc 1: Quyen he thong & Thong bao noi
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
                            color = TextDark,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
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
                                color = if (serviceRunning) SafeGreen else CautionAmber,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = "Để thẻ nhắc tự động hiện khi bạn mở app ngân hàng và báo số dư an toàn sau mỗi giao dịch, hãy bật đủ các quyền dưới đây:",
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
                            onClick = {
                                val (pauseMs, widgetMs) = onPreviewHeadsUp()
                                lastLatencyText = "Đo thực tế trên máy: Thẻ nhắc ${pauseMs} ms • Cập nhật Widget ${widgetMs} ms"
                            },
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

                    lastLatencyText?.let { latencySummary ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SafeGreenBg)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = latencySummary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SafeGreen
                            )
                        }
                    }
                }
            }
        }

        // Muc 2: Bat/tat Khoang dung nhan thuc & Thong bao sau giao dich
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                text = "Hiện thẻ nhắc pin ngày ở mép trên mà không che khung quét QR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.budgetState.monitorEnabled,
                            onCheckedChange = onToggleMonitor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Thông báo số dư an toàn sau giao dịch",
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                text = "Báo ngay số tiền vừa thu/chi và cảnh báo ngay nếu vượt quá 100% pin ngày.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.budgetState.postTransactionNotifEnabled,
                            onCheckedChange = onTogglePostTxNotif
                        )
                    }
                }
            }
        }

        if (inCooldown) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Chế độ [Chỉ xem số dư] đang bật: Tạm tắt nhắc thêm ${cooldownRemainingMin + 1} phút",
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                        OutlinedButton(onClick = onClearCooldown) {
                            Text("Bật nhắc lại ngay")
                        }
                    }
                }
            }
        }

        // Muc 3: Danh sach thong tin cac ngan hang / vi dien tu ho tro (Chi doc)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ngân hàng & Ví điện tử hỗ trợ (${uiState.bankApps.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }
                    Text(
                        text = "SafeSpend tự động nhận diện biến động số dư và tự chặn tuyệt đối tin nhắn OTP / quảng cáo từ các ứng dụng sau:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    uiState.bankApps.forEachIndexed { index, bank ->
                        if (index > 0) {
                            HorizontalDivider(color = Color(0xFFF1F5F9))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = bank.displayName, fontWeight = FontWeight.SemiBold, color = TextDark)
                                Text(text = bank.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SafeGreenBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Tự động",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SafeGreen,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Muc 4: Mo lai huong dan Onboarding & Nut Reset trang tu dau
        item {
            OutlinedButton(
                onClick = onOpenPermissionsSetup,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Mở lại hướng dẫn thiết lập ban đầu")
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftAlertOrangeBg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            tint = SoftAlertOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Đặt lại ứng dụng (Reset từ đầu)",
                            fontWeight = FontWeight.Bold,
                            color = SoftAlertOrange
                        )
                    }
                    Text(
                        text = "Xóa sạch lịch sử giao dịch, hũ tiết kiệm và quay lại màn hình thiết lập ban đầu như lúc vừa mới tải app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextDark
                    )
                    Button(
                        onClick = { showResetConfirmDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SoftAlertOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset lại từ đầu", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Xác nhận đặt lại SafeSpend?") },
            text = {
                Text(
                    "Toàn bộ lịch sử thu/chi, hũ tiết kiệm và cấu hình ngân sách sẽ bị xóa sạch để đưa ứng dụng về trạng thái mới cài đặt. Bạn chắc chắn muốn tiếp tục?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SoftAlertOrange)
                ) {
                    Text("Xóa sạch & Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Hủy")
                }
            }
        )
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
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Mở", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
            }
        } else {
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(buttonText, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
        }
    }
}
