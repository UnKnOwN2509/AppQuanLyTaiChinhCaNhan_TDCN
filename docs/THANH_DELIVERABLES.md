# Hồ sơ Bàn giao Công việc Kỹ thuật & Kiểm thử — Thành

> **Vai trò:** Trưởng nhóm Kỹ thuật & Kiểm thử (Đồ án *SafeSpend* — Tư duy thiết kế & Thiết kế kỹ thuật, Kỳ 26.1)  
> **Phiên bản bàn giao:** `2.3-TDCN` (`applicationId = com.tdcn.luongngay`)  
> **Repo GitHub chuẩn hóa:** https://github.com/UnKnOwN2509/AppQuanLyTaiChinhCaNhan_TDCN

---

## 1. Danh mục sản phẩm đã hoàn thành (Deliverables)

| Hạng mục bàn giao | Vị trí trong Repo | Mô tả & Trạng thái |
| :--- | :--- | :--- |
| **File cài đặt `SafeSpend.apk`** | [`releases/SafeSpend.apk`](../releases/SafeSpend.apk) | Bản build release đã tối ưu R8 + ký release keystore cài đặt trực tiếp (`2.342.052` bytes ≈ `2.23 MB`, tương thích Android 9.0+, cài song song độc lập nhờ `com.tdcn.luongngay`). |
| **Mã nguồn Android & 15 Unit Test** | `SafeSpendAndroid/` | Hoàn thiện 4 khối xử lý, 4 màn hình Jetpack Compose chính (`OnboardingScreen`, `HomeDashboardScreen`, `HistoryScreen`, `SettingsScreen`) cùng `UpgradeScreen` (tab kế thừa từ bản phát triển song song, ngoài phạm vi đặc tả TDCN), `VndMoneyField.kt`, `FloatingPauseBanner.kt` và bộ `BudgetAndParserTest.kt` (`15` test case). |
| **Prototype tương tác trên trình duyệt** | [`prototype-preview.html`](../prototype-preview.html) | Giao diện mô phỏng 4 tab kèm bảng điều khiển demo đầy đủ (`+ Nhận tiền`, `− Chi tiền`, `Mở app Bank (QR)`, `Chi vượt 150%`, `Qua ngày mới`, `Qua tháng mới`, `+30 ngày`, `Reset`) phục vụ trình chiếu tại lớp. |
| **`README.md` chuẩn Rubric** | [`README.md`](../README.md) | Sơ đồ khối Mermaid, Bảng truy vết `UN → FR/NFR → TC`, Bảng tham số, Bảng so sánh PA1/PA2, Kết quả 15 Unit Test thật, 5 vòng lặp `DO–CHECK–REVISE`, Hướng dẫn cài APK & cấp 5 quyền. |

---

## 2. Số liệu kiểm thử thực tế (Dùng cho Mục 3.5 & Phụ lục Báo cáo Cuối kỳ)

### 2.1 Kết quả đo từ Unit Test (`BudgetAndParserTest.kt` — đã chạy & xác minh)
Chạy bằng lệnh `.\gradlew.bat clean testDebugUnitTest assembleRelease --offline` (Gradle 9.6.0, JDK 21): **15/15 test case ĐẠT (0 lỗi, 0 bỏ qua, tổng thời gian `0.17s`)**.

| Mã Test | Yêu cầu | Cách đo / Đầu vào | Giá trị đo được thực tế | Tiêu chí đạt | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `TC-1` | `FR1`, `NFR1` | Đưa 20 thông báo mẫu (10 giao dịch thật 6 ngân hàng/ví + 10 tin OTP/quảng cáo/chat) qua `NotificationParser.parse` | `10/10` giao dịch đúng, `10/10` chặn nhiễu (`0.098s`) | `10/10` đúng & `10/10` chặn nhiễu | **ĐẠT** |
| `TC-2` | `FR1`, `NFR1` | Parse biến thể `45.000Đ`, `-35.000 VNĐ` kèm từ đệm/quảng cáo đuôi và thu `120.000 VNĐ` | Đúng số tiền & loại `EXPENSE`/`INCOME` cả 3 mẫu (`0.002s`) | Bắt chuẩn định dạng ngân hàng Việt Nam | **ĐẠT** |
| `TC-3` | `FR1` | Gọi `applyTransaction` với khoản thu `+1.000.000đ` trong kỳ | `cycleExtraIncomeVnd = 1.000.000đ`, `cycleBudget = 5.000.000đ`, gợi ý `10% = 500.000đ` (`0.004s`) | Tự cộng thu nhập vào quỹ chu kỳ | **ĐẠT** |
| `TC-4` | `FR2` | Kiểm tra `computeSnapshot` tại mức chi `0đ`, `55.000đ`, `80.000đ` trên định mức `90.000đ` | `SAFE` → `CAUTION` → `OVER_LIMIT` (`0.001s`) | Đúng 3 ngưỡng `>50%`, `20–50%`, `<20%` | **ĐẠT** |
| `TC-5` | `FR2` | Bắt đầu giữa tháng (ngày `16/31`) với `priorDaysPersonalSpentVnd = 1.500.000đ` | Quỹ còn `1.600.000đ`, định mức ngày `100.000đ`, `budgetSpentPercent = 48%` (`< 0.001s`) | Phản ánh đúng phần đã tiêu trước đó | **ĐẠT** |
| `TC-6` | `FR2` | Bật trích `10%` & mục tiêu `400.000đ` trên quỹ `5.000.000đ` (chi cố định `1.500.000đ`) | Tính đúng quỹ khả dụng từng cấu hình & phát hiện thiếu hụt `200.000đ` (`0.001s`) | Khấu trừ đúng vào Burn-rate & cảnh báo hụt quỹ | **ĐẠT** |
| `TC-7` | `FR2` | Kiểm tra `budgetRefillDay = 5` & `25` trên chu kỳ `31` ngày, reset chi khi sang ngày nạp | `13/19` ngày, `12/20` ngày, chi về `0đ` đúng ngày `5` (`< 0.001s`) | Tính đúng chu kỳ bất kể ngày nạp | **ĐẠT** |
| `TC-8` | `FR3` | Kiểm tra `buildCognitivePauseMessage` & `buildPostTransactionMessage` khi vượt `100%` pin ngày và khi an toàn | Có cảnh báo vượt `100%`, thông báo `Đã trừ -50.000đ` và `Pin ngày còn` (`0.01s`) | Cảnh báo rõ ràng & phản hồi ngay sau giao dịch | **ĐẠT** |
| `TC-9` | `FR3` | Chi `2.500.000đ` trên quỹ sau chi cố định `2.000.000đ` | `budgetSpentPercent = 125%`, `monthlyDebtVnd = 500.000đ`, thông điệp báo dư nợ (`0.008s`) | Không khóa trần `100%`, hiển thị đúng số dư nợ | **ĐẠT** |
| `TC-10` | `FR4` | Giả lập chi vượt `150%` (`135.000đ / 90.000đ`) và gọi `rolloverToNewDay` sang ngày 2 | `Delta = 45.000đ`, `perDayAdjustment > 0`, định mức ngày 2 `>= 10.000đ` (`< 0.001s`) | Định mức ngày mới luôn `>= 10.000đ` | **ĐẠT** |
| `TC-11` | `FR4` | Qua ngày nạp mới khi còn dư `900.000đ` (Case A) và khi vượt quỹ `500.000đ` (Case B) | `carryOverVnd = 900.000đ` / `pendingDebtVnd = 500.000đ`, bật `needsRefillConfirmPrompt = true` (`0.023s`) | Chuyển dư hoặc ghi nhận dư nợ chính xác | **ĐẠT** |
| `TC-12` | `FR4` | Qua ngày an toàn (`40.000đ`) rồi qua ngày vượt mức (`200.000đ`) | `safeStreakDays`: `3 → 4 → 0` (`< 0.001s`) | Theo dõi chuỗi ngày an toàn chính xác | **ĐẠT** |
| `TC-13` | `FR4` | Đạt chuỗi `30` ngày an toàn rồi chạy `7` ngày tiếp theo | Kích hoạt tạm `7` ngày rồi tự đặt lại về `0` sau hết hạn (`0.001s`) | Đúng chu kỳ thưởng và tự reset | **ĐẠT** |
| `TC-14` | `NFR3` | Gọi `BudgetCalculator.formatDigitsWithDots` với 6 chuỗi số từ rỗng tới `100000000` | Trả đúng `""`, `"0"`, `"500"`, `"1.500"`, `"1.500.000"`, `"100.000.000"` (`0.001s`) | Hiển thị rõ ràng khi nhập số tiền lớn | **ĐẠT** |
| `TC-15` | `NFR` | Kiểm tra cờ `hasPlusFeatures` / `hasProFeatures` trên 3 trạng thái `SubscriptionTier` | Đúng bảng phân quyền tính năng (`0.001s`) | Đảm bảo không lỗi logic phân quyền nội bộ | **ĐẠT** |

### 2.2 Checklist 2 phút lấy ảnh & số đo thực địa trên điện thoại Android thật (Thành thực hiện trước khi nộp PDF)
1. Cài [`releases/SafeSpend.apk`](../releases/SafeSpend.apk) lên điện thoại Android 9+ → hoàn tất Onboarding 2 bước (cấp đủ 5 quyền theo mục 6.1 của [`README.md`](../README.md) → nhập ngân sách & ngày nạp).
2. Ghim **Widget Pin Tài Chính** ra màn hình chính và chụp 4 ảnh thật để giao cho **TV3 / TV4**:
   - Ảnh 1: Màn hình chính **Tổng quan** (Pin tài chính + Burn-rate).
   - Ảnh 2: **Widget Pin Tài Chính** đang chạy trên Home Screen điện thoại.
   - Ảnh 3: Mở **MB Bank / MoMo** (hoặc bấm **Thử hiện thẻ nhắc ngay** trong tab **Cài đặt**) → thanh **Heads-up Notification / Banner nổi** hiện ở mép trên (không che khung QR).
   - Ảnh 4: Tab **Lịch sử** sau khi nhận thông báo biến động số dư hoặc ghi tay 1 giao dịch tiền mặt, kèm thông báo cập nhật số dư sau giao dịch.

---

## 3. Năm vòng lặp `DO – CHECK – REVISE` (Chép thẳng vào Mục 3.5 Báo cáo)

1. **Vòng lặp 1 — Sửa lỗi Regex không nhận đơn vị `đ` tiếng Việt (`NotificationParser.kt`):**
   - **DO:** Viết biểu thức chính quy ban đầu dùng ranh giới từ `\b` sau nhóm đơn vị `(?:đ|d|vnđ|vnd)\b`.
   - **CHECK:** Chạy `BudgetAndParserTest`, mẫu thông báo thật của MoMo `"Thanh toán thành công -45.000đ tại Highlands Coffee Bách Khoa."` bị loại nhầm vì ký tự `đ` (Unicode) không thuộc `\w` trong Java Regex mặc định.
   - **REVISE:** Thay `\b` bằng lookahead Unicode `(?![\p{L}\p{N}])` và mở rộng nhận `VND`/`VNĐ`/`Đ` viết hoa, từ đệm, đuôi quảng cáo. Chạy lại `TC-1` & `TC-2` đều ĐẠT.
2. **Vòng lặp 2 — Khắc phục lỗi tương thích Widget trên Android 9–11 (`FinancialBatteryWidgetProvider.kt`):**
   - **DO:** Đổi màu thanh tiến trình Widget trực tiếp qua `RemoteViews.setColorStateList(...)`.
   - **CHECK:** Rà soát `minSdk = 28` (Android 9.0) cho thấy `setColorStateList` trên `RemoteViews` mới có từ API 31 (Android 12), có nguy cơ gây `NoSuchMethodError` trên máy Android 9–11.
   - **REVISE:** Bọc lời gọi trong kiểm tra `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)` để giữ ổn định trên toàn dải Android 9.0+.
3. **Vòng lặp 3 — Tối ưu dung lượng APK từ `57.3 MB` xuống `2.23 MB` (`build.gradle.kts` & `proguard-rules.pro`):**
   - **DO:** Đóng gói thử bản APK debug mặc định để chia sẻ cho nhóm.
   - **CHECK:** File APK debug nặng tới `57.347.421` bytes (`57.3 MB`), nặng khi cài thử nghiệm; đồng thời bật R8 minify mà không giữ tên `enum` sẽ gây lỗi đọc JSON từ `SharedPreferences`.
   - **REVISE:** Bật `isMinifyEnabled = true`, `isShrinkResources = true` ở build `release`, giữ rule `-keep` cho `com.tdcn.luongngay.model.**` trong `proguard-rules.pro` và ký bằng release keystore. Dung lượng `SafeSpend.apk` đạt `2.342.052` bytes (`2.23 MB`), nhẹ hơn **96%**.
4. **Vòng lặp 4 — Sửa lỗi thực địa trên máy vivo & Tinh gọn luồng quyền (Adaptive Icon, `BankAppMonitorService`, Onboarding 2 bước, tab `Cài đặt`):**
   - **DO:** Cài đặt và thử nghiệm thực tế `SafeSpend.apk` trên điện thoại Android (vivo), kiểm tra luồng mở app ngân hàng và thao tác onboarding.
   - **CHECK:** Phát hiện 4 điểm nghẽn: (1) launcher icon cũ hình khiên có dấu `!` dễ gây hiểu nhầm cảnh báo bảo mật; (2) `BankAppMonitorService` không kích hoạt lại *Khoảng dừng nhận thức* ngoài app khi chuyển ngân hàng; (3) Onboarding đặt nhập ngân sách trước cấp quyền; (4) cần chuẩn hóa đúng 6 ngân hàng/ví phổ biến (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`).
   - **REVISE:** Thay Adaptive Icon ví + pin tài chính (`ic_launcher_foreground/background.xml`); cập nhật `BankAppMonitorService` reset trạng thái foreground khi chuyển app với chu kỳ `1.000 ms`, thêm kênh `cognitive_pause_channel_v2` và `FloatingPauseBanner` (`SYSTEM_ALERT_WINDOW`); tách Onboarding 2 bước (**Cấp 5 quyền → Thiết lập mức chi tiêu**); đặt tab **Cài đặt** ngoài cùng bên phải gom trọn 5 quyền, trạng thái dịch vụ và nút test thẻ nhắc.
5. **Vòng lặp 5 — Nâng cấp lõi phiên bản `2.3-TDCN` (Nhập tiền dấu chấm, Chu kỳ nạp ngân sách, Chuyển dư/Dư nợ, Thông báo sau giao dịch & Lịch sử tiền mặt):**
   - **DO:** Đối chiếu phản hồi sử dụng thực tế giữa các chu kỳ chi tiêu (sinh viên nhận trợ cấp lệch ngày mùng 1, chi tiền mặt song song QR, cần biết số dư ngay sau khi chuyển khoản).
   - **CHECK:** Bản cũ cố định ngày đầu kỳ là ngày `1`, thiếu nơi xem lịch sử & nhập chi tiền mặt, chưa có thông báo đóng vòng phản hồi sau giao dịch và chưa xử lý tiền dư hoặc dư nợ khi sang chu kỳ mới.
   - **REVISE:** Tích hợp `VndMoneyField` tự thêm dấu chấm nghìn, gộp 1 ô chi cố định, hỗ trợ chọn `budgetRefillDay` + nhập khoản đã chi giữa tháng, tự cộng thu nhập vào quỹ kỳ hiện tại, bổ sung kênh thông báo sau giao dịch (`safespend_tx_update_v1`), thêm tab **Lịch sử** ghi tay tiền mặt và tự chuyển `carryOverVnd` / gắn cờ `pendingDebtVnd` đầu kỳ mới; mở rộng bộ Unit Test lên **15/15 test case ĐẠT**.

---

## 4. Sổ tay giải thích luồng code & Kịch bản Demo 3 phút (Chuẩn bị vấn đáp)

### 4.1 Giải thích nhanh 4 khối khi giảng viên hỏi bất kỳ thành viên nào
- **Khối 1 (`BankNotificationListenerService` + `NotificationParser` + `HistoryScreen`):** Android gửi sự kiện thông báo vào `onNotificationPosted` -> kiểm tra đúng package của 6 app ngân hàng/ví -> lọc bỏ nếu chứa từ khóa `otp`, `smartotp`, `khuyến mãi`, `voucher`... -> cắt bỏ phần `số dư:` ở đuôi để không bắt nhầm số dư thành số tiền chi -> dùng Regex tách `+/-` và số tiền VND (hỗ trợ `VND`/`VNĐ`/`Đ`, từ đệm, quảng cáo đuôi) -> tự cộng thu nhập hoặc trừ chi tiêu và lưu cục bộ trên máy; chi tiền mặt ghi tay trực tiếp tại tab **Lịch sử**.
- **Khối 2 (`BudgetCalculator` + `FinancialBatteryWidgetProvider` + `VndMoneyField`):** Tính `Quỹ chu kỳ = Trợ cấp tháng + Thu thêm + Tiền dư kỳ trước`, trừ chi cố định (và phần tiết kiệm nếu bật) -> chia cho số ngày còn lại theo `budgetRefillDay` để ra `Định mức hôm nay` -> tính `%` pin ngày (`>50%` Xanh, `20–50%` Vàng, `<20%` hoặc âm/dư nợ Cam/Đỏ dịu) + thanh Burn-rate (không khóa trần `100%` để hiện rõ dư nợ) -> cập nhật Home Screen Widget.
- **Khối 3 (`BankAppMonitorService` + `CognitivePauseNotifier` + `FloatingPauseBanner` + `PauseActionReceiver`):** Luồng nền đọc `UsageStatsManager.queryEvents` mỗi `1.000 ms` (chỉ chạy khi màn hình bật, reset trạng thái khi rời app ngân hàng, debounce `12s`) -> phát hiện mở 1 trong 6 app ngân hàng/ví -> nếu ngoài Cooldown `10 phút`, đẩy Heads-up Notification (`cognitive_pause_channel_v2`) hoặc `FloatingPauseBanner` ở mép trên kèm 2 nút: `[Giữ lại tiền]` và `[Chỉ xem số dư (10p)]`. Sau mỗi giao dịch mới đẩy thông báo cập nhật số dư an toàn (`safespend_tx_update_v1`).
- **Khối 4 (`MidnightRecalibrationWorker` + `rolloverToNewDay`):** Hằng ngày lúc `00:05` sáng, WorkManager chạy `rolloverToNewDay`: cộng chi hôm qua vào `priorDaysPersonalSpentVnd`, cập nhật chuỗi ngày an toàn (`safeStreakDays`), nếu vượt định mức (`Delta > 0`) thì chia đều nhẹ cho các ngày còn lại nhưng giữ sàn `MIN_SAFE_FLOOR_VND = 10.000đ` khi quỹ còn dương; nếu trùng ngày `budgetRefillDay` thì chuyển `carryOverVnd` hoặc gắn cờ `pendingDebtVnd` và bật nhắc xác nhận đầu kỳ mới.

### 4.2 Kịch bản Demo 3 phút tại lớp
- **0:00 – 0:40:** Mở màn hình Onboarding giới thiệu cơ chế **Offline-first 100%**, **Bước 1: Cấp 5 quyền hệ thống** rồi **Bước 2: Thiết lập ngân sách (ô nhập dấu chấm `VndMoneyField`), chi cố định, ngày nạp ngân sách** → vào màn hình **Tổng quan**.
- **0:40 – 1:30:** Mở app ngân hàng thật trên máy (hoặc bấm **Thử hiện thẻ nhắc ngay** trong tab **Cài đặt** / **`Mở app Bank (QR)`** trên [`prototype-preview.html`](../prototype-preview.html)) → chỉ lên thanh **Heads-up Notification / Banner nổi** ở mép trên không che vùng QR, giải thích 2 nút `[Giữ lại tiền]` và `[Chỉ xem số dư (10p)]`.
- **1:30 – 2:20:** Trên bảng mô phỏng của [`prototype-preview.html`](../prototype-preview.html) bấm **`+ Nhận tiền`** và **`− Chi tiền`** (hoặc ghi tay 1 giao dịch trong tab **Lịch sử**) → chỉ rõ thông báo cập nhật số dư sau giao dịch, thanh Pin đổi màu Xanh → Vàng → Cam và Burn-rate cập nhật tức thì.
- **2:20 – 3:00:** Bấm **`Chi vượt 150%`** → **`Qua ngày mới (00:00)`** → **`Qua tháng mới (Refill)`** để chứng minh cơ chế san đều nhẹ nhàng (`>= 10.000đ/ngày`) và chuyển tiền dư / cảnh báo dư nợ; đối chiếu bảng **15/15 Unit Test ĐẠT (`0.17s`)**.

---

## 5. Bảng khai báo sử dụng AI (Cho Phụ lục Báo cáo Cuối kỳ — Mục 5)

| Công cụ AI | Pha / Bước EDP | Mục đích sử dụng | AI tạo gì & Nhóm sửa/bỏ gì | Cách kiểm chứng |
| :--- | :--- | :--- | :--- | :--- |
| Trợ lý lập trình AI (Antigravity / Claude / Gemini) | Thiết kế & Phát triển (`EDP Bước 4, 6`) | Khung ứng dụng Android Kotlin + Jetpack Compose, đồng bộ các cải tiến lõi phiên bản `2.3-TDCN` (Regex nâng cao, `VndMoneyField`, chu kỳ nạp ngân sách, chuyển dư/dư nợ, thông báo sau giao dịch, tab `Lịch sử`), Adaptive Icon, `FloatingPauseBanner` và cấu hình Gradle R8. | AI hỗ trợ sinh khung mã nguồn và chuyển đổi định danh sang `com.tdcn.luongngay` (`2.3-TDCN`), gỡ bỏ toàn bộ nhãn ngoài phạm vi môn; Thành rà soát kiến trúc, kiểm thử thực tế trên điện thoại vivo và quyết định danh mục tính năng đồng bộ. | Chạy `.\gradlew.bat clean testDebugUnitTest assembleRelease --offline`: **15/15 test ĐẠT trong `0.17s`**, đóng gói thành công `releases/SafeSpend.apk` (`2.23 MB`). |
| Trợ lý lập trình AI (Antigravity / Claude / Gemini) | Kiểm thử & Tài liệu hóa (`EDP Bước 7`) | Cập nhật `README.md` theo Rubric mục 3.1–3.7, sơ đồ khối Mermaid, `prototype-preview.html` và hồ sơ bàn giao kỹ thuật. | AI chuẩn hóa bảng truy vết `TC-1`..`TC-15`, sơ đồ khối và bảng demo tương tác, loại bỏ hoàn toàn nội dung ngoài đặc tả TDCN; Thành đối chiếu trực tiếp từng tham số (`50%`, `20%`, `10.000đ`, `1.000 ms`, `10 phút`, `+5%` Burn-rate) với mã nguồn Kotlin và tự kiểm thử trên thiết bị thật. | Đối chiếu trực tiếp từng dòng code trong `BudgetCalculator.kt`, `NotificationParser.kt`, `BankAppMonitorService.kt` và báo cáo XML `TEST-com.tdcn.luongngay.BudgetAndParserTest.xml`. |
