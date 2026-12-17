package com.tdcn.luongngay.domain

import com.tdcn.luongngay.model.BankAppConfig
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionType
import java.util.UUID

sealed class ParseResult {
    data class ValidTransaction(val record: TransactionRecord) : ParseResult()
    data class FilteredNoise(val reason: String, val rawText: String) : ParseResult()
}

data class SimulatedNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val expectedValid: Boolean
)

object NotificationParser {

    val defaultBankApps: List<BankAppConfig> = listOf(
        BankAppConfig("com.VCB", "Vietcombank", true),
        BankAppConfig("com.vietinbank.ipay", "VietinBank iPay", true),
        BankAppConfig("com.vnpay.bidv", "BIDV SmartBanking", true),
        BankAppConfig("vn.com.techcombank.bb.app", "Techcombank", true),
        BankAppConfig("com.mbmobile", "MB Bank", true),
        BankAppConfig("com.mservice.momotransfer", "MoMo", true)
    )

    // Tu khoa bao mat / he thong: chan tuyet doi trong moi truong hop
    private val hardNoiseKeywords = listOf(
        "otp", "mã xác thực", "ma xac thuc", "smartotp", "mật khẩu", "mat khau",
        "cài đặt ngay", "nhắc hẹn", "bảo trì", "bao tri", "đăng nhập", "dang nhap"
    )

    // Tu khoa quang cao: chi chan khi KHONG co cau truc giao dich hoan tat thuc te
    private val promoNoiseKeywords = listOf(
        "khuyến mãi", "khuyen mai", "ưu đãi", "uu dai", "voucher", "giảm giá",
        "giam gia", "quảng cáo", "quang cao", "flash sale", "trúng thưởng",
        "trung thuong", "hoàn xu", "tặng bạn", "tang ban", "mời bạn bè"
    )

    private val completedTransactionMarkers = listOf(
        "giao dịch", "giao dich", "gd:", "biến động số dư", "bien dong so du",
        "thanh toán thành công", "thanh toan thanh cong",
        "chuyển khoản thành công", "chuyen khoan thanh cong",
        "nhận tiền", "nhan tien", "nhận được", "nhan duoc"
    )

    // Uu tien bat chuoi co dau +/- ro rang kem so tien VND/VNĐ/đ/Đ
    private val signedAmountRegex = Regex(
        """([+-])\s*(\d{1,3}(?:[.,]\d{3})+|\d{4,})\s*(?:đ|Đ|d|D|vnđ|VNĐ|vnd|VND)(?![\p{L}\p{N}])""",
        RegexOption.IGNORE_CASE
    )

    // Hoac cum tu thanh toan / nhan tien / so tien kem so tien (ho tro tu dem nhu "thanh cong")
    private val verbAmountRegex = Regex(
        """(?:số tiền(?:\s+giao dịch)?|so tien(?:\s+giao dich)?|thanh toán(?:\s+thành công)?|thanh toan(?:\s+thanh cong)?|chuyển khoản(?:\s+thành công)?|chuyen khoan(?:\s+thanh cong)?|bị trừ|bi tru|trừ|tru|chi|chuyển|chuyen|nhận(?:\s+được|\s+tiền)?|nhan(?:\s+duoc|\s+tien)?|cộng|cong|giao dịch|gd)[:\s]+([+-]?\s*(?:\d{1,3}(?:[.,]\d{3})+|\d{4,}))\s*(?:đ|Đ|d|D|vnđ|VNĐ|vnd|VND)(?![\p{L}\p{N}])""",
        RegexOption.IGNORE_CASE
    )

    private val incomeHints = listOf(
        "+", "nhận", "nhan tien", "nhan duoc", "cộng", "cong tien", "tiền về", "tien ve", "trợ cấp", "hoàn tiền"
    )

    private val expenseHints = listOf(
        "-", "thanh toán", "thanh toan", "trừ", "tru tien", "chuyển", "chuyen khoan", "mua", "quét qr"
    )

    // Loai bo phan so du phia sau de tranh bat nham so du thanh so tien giao dich
    private val trailingBalanceRegex = Regex(
        """(?<!biến động\s)(?<!bien dong\s)\b(?:số dư|so du|sd|balance)\s*(?:hiện tại|khả dụng|cuối)?\s*[:=].*""",
        RegexOption.IGNORE_CASE
    )

    fun parse(
        packageName: String,
        title: String,
        body: String,
        enabledBanks: List<BankAppConfig> = defaultBankApps
    ): ParseResult {
        val bank = enabledBanks.firstOrNull { it.packageName == packageName && it.enabled }
            ?: return ParseResult.FilteredNoise("Gói ứng dụng không nằm trong danh sách ngân hàng/ví", "$title: $body")

        val combined = "$title $body".trim()
        val lower = combined.lowercase()

        val matchedHardNoise = hardNoiseKeywords.firstOrNull { lower.contains(it) }
        if (matchedHardNoise != null) {
            return ParseResult.FilteredNoise("Chứa từ khóa bảo mật/hệ thống ($matchedHardNoise)", combined)
        }

        val beforeBalance = trailingBalanceRegex.replace(combined, "").trim().ifBlank { combined }
        val signedMatch = signedAmountRegex.find(beforeBalance)
        val hasCompletedMarker = completedTransactionMarkers.any { lower.contains(it) }

        val matchedPromoNoise = promoNoiseKeywords.firstOrNull { lower.contains(it) }
        if (matchedPromoNoise != null && signedMatch == null && !hasCompletedMarker) {
            return ParseResult.FilteredNoise("Chứa từ khóa khuyến mãi ($matchedPromoNoise)", combined)
        }

        val amountVnd: Long?
        val type: TransactionType?

        if (signedMatch != null) {
            val sign = signedMatch.groupValues[1]
            amountVnd = normalizeAmount(signedMatch.groupValues[2])
            type = if (sign == "+") TransactionType.INCOME else TransactionType.EXPENSE
        } else {
            val verbMatch = verbAmountRegex.find(beforeBalance)
            if (verbMatch != null) {
                val rawAmount = verbMatch.groupValues[1].trim()
                amountVnd = normalizeAmount(rawAmount)
                type = when {
                    rawAmount.startsWith("-") -> TransactionType.EXPENSE
                    rawAmount.startsWith("+") -> TransactionType.INCOME
                    else -> inferType(beforeBalance.lowercase())
                }
            } else {
                amountVnd = null
                type = null
            }
        }

        if (amountVnd == null || amountVnd <= 0L || type == null) {
            return ParseResult.FilteredNoise("Không khớp định dạng giao dịch (+/- tiền VND)", combined)
        }

        val sanitizedNote = sanitizePreview(beforeBalance)
        return ParseResult.ValidTransaction(
            TransactionRecord(
                id = UUID.randomUUID().toString(),
                bankName = bank.displayName,
                packageName = packageName,
                type = type,
                amountVnd = amountVnd,
                note = sanitizedNote
            )
        )
    }

    private fun normalizeAmount(rawDigits: String): Long? {
        val clean = rawDigits
            .replace("+", "")
            .replace("-", "")
            .replace(".", "")
            .replace(",", "")
            .replace(" ", "")
        return clean.toLongOrNull()
    }

    private fun inferType(lowerText: String): TransactionType? {
        val isIncome = incomeHints.any { lowerText.contains(it) }
        val isExpense = expenseHints.any { lowerText.contains(it) }
        return when {
            isIncome && !isExpense -> TransactionType.INCOME
            isExpense -> TransactionType.EXPENSE
            else -> null
        }
    }

    private fun sanitizePreview(text: String): String {
        return text.replace(Regex("""\b\d{9,16}\b"""), "****")
            .take(90)
            .trim()
    }

    /**
     * 20 mau thong bao gia lap kiem thu bo loc giao dich & chan nhieu:
     * - 10 giao dich +/- tien that tu Vietcombank, VietinBank iPay, BIDV, Techcombank, MB Bank, MoMo
     * - 10 tin nhieu (OTP, khuyen mai, quang cao, tin nhan ca nhan)
     */
    fun buildTwentyTestNotifications(): List<SimulatedNotification> = listOf(
        // 10 giao dich that
        SimulatedNotification("com.mbmobile", "MB Bank", "TK 0987****12 GD: -35.000 VND luc 12:15. Com rang BKA. So du: 2.410.000 VND", true),
        SimulatedNotification("com.VCB", "Vietcombank", "SD TK 1029****88 -25.000 VND luc 08:10 Tra da & banh mi. SD: 1.850.000 VND", true),
        SimulatedNotification("com.mservice.momotransfer", "MoMo", "Thanh toán thành công -45.000đ tại Highlands Coffee Bách Khoa.", true),
        SimulatedNotification("com.vnpay.bidv", "BIDV", "TK 2151****09 GD: -18.000 VND gui xe & in tai lieu. So du: 920.000 VND", true),
        SimulatedNotification("vn.com.techcombank.bb.app", "Techcombank", "Biến động số dư: -60.000 VND. Thanh toán QR Bun Dau Mam Tom.", true),
        SimulatedNotification("com.vietinbank.ipay", "VietinBank iPay", "TK 1088****22 -22.000 VND Mua do dung hoc tap. So du: 1.120.000 VND", true),
        SimulatedNotification("com.mbmobile", "MB Bank", "TK 0987****12 GD: +4.500.000 VND Bo me chuyen tro cap thang moi.", true),
        SimulatedNotification("com.mservice.momotransfer", "MoMo", "Nhận tiền: +50.000đ từ Minh Anh (trả tiền trà sữa hôm qua).", true),
        SimulatedNotification("com.VCB", "Vietcombank", "SD TK 1029****88 -30.000 VND Thanh toan QR Quan Com Binh Dan.", true),
        SimulatedNotification("com.vietinbank.ipay", "VietinBank iPay", "Giao dịch -15.000đ thanh toán vé xe buýt tháng.", true),

        // 10 tin nhieu can loai bo 100%
        SimulatedNotification("com.mbmobile", "MB Bank", "Mã OTP xác thực giao dịch của Quý khách là 482910. Không chia sẻ cho ai.", false),
        SimulatedNotification("com.mservice.momotransfer", "MoMo", "Ưu đãi HOT! Nhận voucher giảm giá 50.000đ khi đặt đồ ăn trưa nay!", false),
        SimulatedNotification("com.VCB", "Vietcombank", "SmartOTP: Mật khẩu dùng một lần cho giao dịch chuyển khoản: 991204.", false),
        SimulatedNotification("vn.com.techcombank.bb.app", "Techcombank", "Khuyến mãi hoàn xu tới 200.000đ khi mở thẻ tín dụng sinh viên.", false),
        SimulatedNotification("com.vnpay.bidv", "BIDV", "Thông báo bảo trì hệ thống từ 01:00 đến 02:00 sáng Chủ nhật.", false),
        SimulatedNotification("com.facebook.orca", "Messenger", "Bạn cùng phòng: Tối nay ăn lẩu 150.000đ nhé, nhớ mang ví!", false),
        SimulatedNotification("com.shopee.vn", "Shopee", "Flash Sale 12.12! Săn deal 1.000đ chỉ trong khung giờ vàng!", false),
        SimulatedNotification("com.vietinbank.ipay", "VietinBank iPay", "Cảnh báo đăng nhập trên thiết bị mới lúc 21:05.", false),
        SimulatedNotification("com.mservice.momotransfer", "MoMo", "Mời bạn bè dùng MoMo để nhận quà tặng bạn lên đến 500.000đ!", false),
        SimulatedNotification("com.google.android.gm", "Gmail", "Hóa đơn tiền điện ký túc xá tháng này là 180.000đ.", false)
    )
}
