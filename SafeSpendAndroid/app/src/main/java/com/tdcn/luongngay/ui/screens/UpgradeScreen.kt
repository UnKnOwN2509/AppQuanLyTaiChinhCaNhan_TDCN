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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tdcn.luongngay.data.AppUiState
import com.tdcn.luongngay.model.SubscriptionTier
import com.tdcn.luongngay.ui.theme.CautionAmber
import com.tdcn.luongngay.ui.theme.CautionAmberBg
import com.tdcn.luongngay.ui.theme.PrimaryBlue
import com.tdcn.luongngay.ui.theme.SafeGreen
import com.tdcn.luongngay.ui.theme.SafeGreenBg
import com.tdcn.luongngay.ui.theme.TextDark

@Composable
fun UpgradeScreen(
    uiState: AppUiState,
    onSelectTier: (SubscriptionTier) -> Unit
) {
    val budget = uiState.budgetState
    val currentTier = budget.subscriptionTier
    val effectiveTier = budget.effectiveTier
    var pendingUpgradeTier by remember { mutableStateOf<SubscriptionTier?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner goi hien tai
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                budget.isPlusTrialActive -> "Đang dùng thử Plus miễn phí (còn ${budget.plusTrialDaysRemaining} ngày)"
                                currentTier == SubscriptionTier.PRO -> "Gói hiện tại: SafeSpend Pro (Đã bao gồm Plus)"
                                else -> "Gói hiện tại: ${currentTier.displayName}"
                            },
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "Không quảng cáo • 100% xử lý cục bộ trên điện thoại của bạn, không gửi dữ liệu lên máy chủ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }

        if (budget.isPlusTrialActive) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SafeGreenBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Đang dùng thử SafeSpend Plus miễn phí — còn ${budget.plusTrialDaysRemaining} ngày",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF14532D),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Toàn bộ tính năng SafeSpend Plus đang mở khóa (Burn-rate, trích 10% tiết kiệm, Widget). Hết 7 ngày, app tự động trở về Free và đếm lại Streak từ 0.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF166534)
                        )
                    }
                }
            }
        }

        // Goi 1: Free 0d
        item {
            TierCard(
                title = "SafeSpend Free",
                price = "0đ / trọn đời",
                badge = if (currentTier == SubscriptionTier.FREE && !budget.isPlusTrialActive) "Đang sử dụng" else null,
                badgeColor = SafeGreen,
                badgeBg = SafeGreenBg,
                accentColor = SafeGreen,
                features = listOf(
                    "Pin tài chính theo ngày & chọn ngày nạp ngân sách (Refill)" to true,
                    "Giữ Streak an toàn 30 ngày → mở Plus miễn phí 7 ngày" to true,
                    "Nhập số tiền đã chi trước đó giữa tháng tự động trừ quỹ" to true,
                    "Tự đọc thông báo 6 ngân hàng/ví phổ biến (chặn OTP)" to true,
                    "Khoảng dừng nhận thức & cảnh báo vượt pin / dư nợ tháng" to true,
                    "Tự động trích 10% tiết kiệm, Burn-rate & Widget" to false,
                    "Hũ mục tiêu trừ Burn-rate cảnh báo & Xuất CSV" to false
                ),
                buttonText = if (currentTier == SubscriptionTier.FREE) "Đang dùng gói Free" else "Chuyển về gói Free",
                buttonEnabled = currentTier != SubscriptionTier.FREE,
                onButtonClick = { onSelectTier(SubscriptionTier.FREE) }
            )
        }

        // Goi 2: Plus 15k / thang (Tu dong mo khoa neu effectiveTier la PRO)
        item {
            val plusIncludedInPro = effectiveTier == SubscriptionTier.PRO
            TierCard(
                title = "SafeSpend Plus",
                price = "15.000đ / tháng",
                badge = when {
                    currentTier == SubscriptionTier.PLUS -> "Đang sử dụng"
                    budget.isPlusTrialActive -> "Đang dùng thử (${budget.plusTrialDaysRemaining} ngày)"
                    plusIncludedInPro -> "Đã bao gồm trong Pro"
                    else -> "Linh hoạt"
                },
                badgeColor = if (plusIncludedInPro || budget.isPlusTrialActive) SafeGreen else PrimaryBlue,
                badgeBg = if (plusIncludedInPro || budget.isPlusTrialActive) SafeGreenBg else Color(0xFFDBEAFE),
                accentColor = PrimaryBlue,
                features = listOf(
                    "Toàn bộ tính năng gói SafeSpend Free" to true,
                    "Thống kê tốc độ chi tiêu tháng (Burn-rate) theo ngày Refill" to true,
                    "Tự động trích 10% tiết kiệm khỏi ngân sách chi tiêu" to true,
                    "Widget Pin Tài Chính ngoài màn hình chính" to true,
                    "Hũ mục tiêu trừ Burn-rate cảnh báo & Xuất báo cáo CSV" to false
                ),
                buttonText = when {
                    currentTier == SubscriptionTier.PLUS -> "Đang trải nghiệm Plus"
                    plusIncludedInPro -> "Đã mở khóa cùng gói Pro"
                    else -> "Nâng cấp Plus (15k/tháng)"
                },
                buttonEnabled = currentTier == SubscriptionTier.FREE && !plusIncludedInPro,
                onButtonClick = { pendingUpgradeTier = SubscriptionTier.PLUS }
            )
        }

        // Goi 3: Pro 99k tron doi
        item {
            TierCard(
                title = "SafeSpend Pro",
                price = "99.000đ / trọn đời",
                badge = if (currentTier == SubscriptionTier.PRO) "Đang sử dụng" else "Mua 1 lần • Đầy đủ nhất",
                badgeColor = CautionAmber,
                badgeBg = CautionAmberBg,
                accentColor = CautionAmber,
                features = listOf(
                    "Mở khóa toàn bộ tính năng SafeSpend Plus vĩnh viễn" to true,
                    "Hũ tiết kiệm mục tiêu (trừ vào Burn-rate & cảnh báo thiếu hụt)" to true,
                    "Xuất báo cáo chi tiêu cá nhân dạng CSV / Text cục bộ" to true,
                    "Ưu tiên mở khóa mọi tính năng mới trong tương lai" to true
                ),
                buttonText = if (currentTier == SubscriptionTier.PRO) "Đang trải nghiệm Pro trọn đời" else "Mở khóa Pro trọn đời (99k)",
                buttonEnabled = currentTier != SubscriptionTier.PRO,
                onButtonClick = { pendingUpgradeTier = SubscriptionTier.PRO }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (pendingUpgradeTier != null) {
        val target = pendingUpgradeTier!!
        val extraNote = if (target == SubscriptionTier.PRO) {
            "\n\nGói Pro sẽ tự động mở khóa cả toàn bộ quyền lợi của SafeSpend Plus."
        } else {
            ""
        }
        AlertDialog(
            onDismissRequest = { pendingUpgradeTier = null },
            title = { Text("Trải nghiệm ${target.displayName}") },
            text = {
                Text(
                    text = "Giá dự kiến: ${target.priceLabel}.$extraNote\n\n" +
                        "Đây là phiên bản thử nghiệm — hệ thống hoàn toàn KHÔNG thu tiền thật. Bạn có muốn kích hoạt chế độ dùng thử để kiểm tra ngay các tính năng mở khóa của gói ${target.displayName} không?",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextDark
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectTier(target)
                        pendingUpgradeTier = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeGreen)
                ) {
                    Text("Kích hoạt dùng thử")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUpgradeTier = null }) {
                    Text("Đóng")
                }
            }
        )
    }
}

@Composable
private fun TierCard(
    title: String,
    price: String,
    badge: String?,
    badgeColor: Color,
    badgeBg: Color,
    accentColor: Color,
    features: List<Pair<String, Boolean>>,
    buttonText: String,
    buttonEnabled: Boolean,
    onButtonClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = title, fontWeight = FontWeight.Bold, color = TextDark, style = MaterialTheme.typography.titleMedium)
                }
                if (!badge.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Text(text = price, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = accentColor)

            features.forEach { (label, included) ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = if (included) Icons.Default.CheckCircle else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (included) SafeGreen else Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (included) TextDark else Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            if (buttonEnabled) {
                Button(
                    onClick = onButtonClick,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(buttonText, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(buttonText)
                }
            }
        }
    }
}
