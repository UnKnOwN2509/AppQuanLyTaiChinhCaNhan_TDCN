# Hồ sơ Bàn giao Công việc Kỹ thuật & Kiểm thử — Thành

> **Vai trò:** Trưởng nhóm Kỹ thuật & Kiểm thử (Đồ án *Lương Ngày / SafeSpend* — Tư duy thiết kế & Thiết kế kỹ thuật, Kỳ 26.1)  
> **Repo GitHub chuẩn hóa:** https://github.com/UnKnOwN2509/AppQuanLyTaiChinhCaNhan_TDCN

---

## 1. Danh mục sản phẩm đã hoàn thành (Deliverables)

| Hạng mục bàn giao | Vị trí trong Repo | Mô tả & Trạng thái |
| :--- | :--- | :--- |
| **File cài đặt `SafeSpend.apk`** | [`releases/SafeSpend.apk`](../releases/SafeSpend.apk) | Bản build release đã tối ưu R8 + ký sẵn chữ ký cài đặt trực tiếp (`2.292.896` bytes ≈ `2.19 MB`, tương thích Android 9.0+). |
| **Mã nguồn Android & Unit Test** | `SafeSpendAndroid/` | Hoàn thiện 4 khối xử lý, 4 màn hình Jetpack Compose (`Onboarding`, `HomeDashboard`, `VerificationLab`, `Settings`) + `FloatingPauseBanner.kt` + `BudgetAndParserTest.kt`. |
| **`README.md` chuẩn Rubric** | [`README.md`](../README.md) | Sơ đồ khối Mermaid, Bảng truy vết `UN → FR/NFR → TC`, Bảng tham số, Bảng so sánh PA1/PA2, Kết quả test thật, Hướng dẫn cài APK & cấp 5 quyền. |
| **Đo kiểm trên điện thoại thật** | Tab **Kiểm thử** trong app | Chức năng `TC-1`..`TC-4` trong `VerificationLabScreen.kt` đã sẵn sàng nút **Xuất Nhật ký**; **lưu ý:** do máy ảo API 37 trên máy tính bị quá thời gian khởi động offline, Thành chỉ cần cài `SafeSpend.apk` lên điện thoại Android thật để bấm chạy 4 nút và chụp 3–4 ảnh màn hình thật (tuyệt đối không bịa ảnh hoặc số đo). |

---

## 2. Số liệu kiểm thử thực tế (Dùng cho Mục 3.5 & Phụ lục Báo cáo Cuối kỳ)

### 2.1 Kết quả đo từ Unit Test (`BudgetAndParserTest.kt` — đã chạy & xác minh)
Chạy bằng lệnh `.\gradlew.bat testDebugUnitTest assembleRelease` (Gradle 9.6.0, JDK 21): **6/6 test case ĐẠT (0 lỗi, 0 bỏ qua, tổng thời gian `0.092s`)**.

| Mã Test | Yêu cầu | Cách đo / Đầu vào | Giá trị đo được thực tế | Tiêu chí đạt | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `TC-1` | `FR1`, `NFR1` | Đưa 20 thông báo mẫu (10 giao dịch thật 6 ngân hàng/ví + 10 tin OTP/quảng cáo/Messenger/Gmail) qua `NotificationParser.parse` | `10/10` giao dịch đúng, `10/10` chặn nhiễu (`0.04s`) | `10/10` đúng & `10/10` chặn nhiễu (`< 500 ms`) | **ĐẠT** |
| `TC-2` | `FR2` | Kiểm tra hàm `BudgetCalculator.computeSnapshot` tại mức chi `0đ`, `55.000đ`, `80.000đ` trên định mức `90.000đ` | `SAFE` (100%) → `CAUTION` (39%) → `OVER_LIMIT` (11%) (`0.0s`) | Đúng 3 ngưỡng `>50%`, `20–50%`, `<20%` | **ĐẠT** |
| `TC-3` | `FR3` | Gọi `BudgetCalculator.applyTransaction` với `180.000đ` khi cờ `nextExpenseIsSplitBill = true` | Trạng thái `PENDING_SPLIT`, `todayPersonalSpentVnd = 0đ` (`0.003s`) | Không trừ nhầm vào định mức cá nhân ngày | **ĐẠT** |
| `TC-4` | `FR3` | Kiểm tra `buildCognitivePauseMessage` khi còn dư (`20.000đ` đã tiêu) và khi vượt ngưỡng (`120.000đ` đã tiêu) | Hiển thị quy đổi suất cơm khi dương; nhắc "san đều nhẹ" khi âm (`0.038s`) | Không trách móc, giữ tâm lý tích cực | **ĐẠT** |
| `TC-5` | `FR4` | Giả lập chi vượt `150%` (`135.000đ / 90.000đ`) và gọi `rolloverToNewDay` sang ngày 2 | `Delta = 45.000đ`, `perDayAdjustment > 0`, định mức ngày 2 `>= 10.000đ` (`< 0.001s`) | Định mức ngày mới luôn `>= 10.000đ` | **ĐẠT** |
| `TC-6` | `FR1` | Parse thông báo cộng `+4.500.000 VND` và gọi `applyTransaction` | Cộng đúng `4.500.000đ` vào quỹ tháng & bật `needsAllowanceSetupPrompt = true` (`0.001s`) | Tự phát hiện trợ cấp lớn `>= 1.000.000đ` | **ĐẠT** |

### 2.2 Checklist 2 phút lấy ảnh & số đo thực địa trên điện thoại Android thật (Thành thực hiện trước khi nộp PDF)
1. Cài [`releases/SafeSpend.apk`](../releases/SafeSpend.apk) lên điện thoại Android 9+ → cấp đủ 5 quyền theo mục 6.1 của [`README.md`](../README.md).
2. Ghim **Widget Pin Tài Chính** ra màn hình chính và chụp 4 ảnh thật để giao cho **TV3 / TV4**:
   - Ảnh 1: Màn hình chính app **Pin Tài Chính** + thanh Burn-rate.
   - Ảnh 2: **Widget Pin Tài Chính** đang chạy trên Home Screen điện thoại.
   - Ảnh 3: Mở **MB Bank / MoMo** → thanh **Heads-up Notification** hiện ở mép trên (không che khung QR).
   - Ảnh 4: Tab **Kiểm thử** sau khi bấm `TC-1`..`TC-4` (lấy số `ms` đo độ trễ Heads-up `< 1.5s` và độ trễ cập nhật Widget `< 2s` thật trên máy), rồi bấm **Xuất Nhật ký** để dán nguyên văn vào Phụ lục cuối kỳ.

---

## 3. Ba vòng lặp `DO – CHECK – REVISE` (Chép thẳng vào Mục 3.5 Báo cáo)

1. **Vòng lặp 1 — Sửa lỗi Regex không nhận đơn vị `đ` tiếng Việt (`NotificationParser.kt`):**
   - **DO:** Viết biểu thức chính quy ban đầu dùng ranh giới từ `\b` sau nhóm đơn vị `(?:đ|d|vnđ|vnd)\b`.
   - **CHECK:** Chạy `BudgetAndParserTest`, test `TC-1` báo **CHƯA ĐẠT** với mẫu thông báo thật của MoMo `"Thanh toán thành công -45.000đ tại Highlands Coffee Bách Khoa."` vì ký tự `đ` (Unicode) không thuộc tập `\w` trong Java Regex mặc định, nên giữa `đ` và khoảng trắng không tồn tại `\b`.
   - **REVISE:** Thay `\b` bằng lookahead Unicode `(?![\p{L}\p{N}])`. Chạy lại `TC-1` đạt `10/10` giao dịch và `10/10` chặn nhiễu.
2. **Vòng lặp 2 — Khắc phục lỗi tương thích Widget trên Android 9–11 (`FinancialBatteryWidgetProvider.kt`):**
   - **DO:** Đổi màu thanh tiến trình Widget trực tiếp qua `RemoteViews.setColorStateList(...)`.
   - **CHECK:** Rà soát API level của dự án (`minSdk = 28` / Android 9.0) cho thấy hàm `setColorStateList` trên `RemoteViews` mới được Android hỗ trợ từ API 31 (Android 12), sẽ gây lỗi `NoSuchMethodError` nếu chạy trên điện thoại Android 9–11.
   - **REVISE:** Bổ sung điều kiện kiểm tra `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)` trước khi gọi `setColorStateList`, giữ thanh tiến trình mặc định an toàn cho Android 9–11.
3. **Vòng lặp 3 — Tối ưu dung lượng APK từ `57.3 MB` xuống `2.19 MB` (`build.gradle.kts` & `proguard-rules.pro`):**
   - **DO:** Đóng gói thử bản APK debug mặc định để chuẩn bị chia sẻ cho nhóm.
   - **CHECK:** File APK debug nặng tới `57.347.421` bytes (`57.3 MB`), quá cồng kềnh khi tải từ GitHub/cài máy sinh viên; đồng thời nếu chỉ bật R8 rút gọn mà không giữ tên `enum` sẽ gây lỗi giải mã JSON khi app khởi động lại.
   - **REVISE:** Bật `isMinifyEnabled = true`, `isShrinkResources = true` ở build `release`, giữ nguyên luật `-keep` cho `com.tdcn.luongngay.model.**` trong `proguard-rules.pro` và ký bằng debug keystore. Dung lượng `SafeSpend.apk` giảm xuống còn `2.292.896` bytes (`2.19 MB`), nhẹ hơn **96%**.
4. **Vòng lặp 4 — Sửa lỗi thực địa trên máy vivo & Tinh gọn UI/UX (Adaptive Icon, `BankAppMonitorService`, Onboarding 2 bước, tab `Cài đặt`):**
   - **DO:** Cài đặt và thử nghiệm thực tế `SafeSpend.apk` trên điện thoại Android (vivo), kiểm tra luồng mở app ngân hàng và thao tác onboarding.
   - **CHECK:** Phát hiện 4 điểm nghẽn thực tế: (1) launcher icon cũ dùng hình khiên có dấu `!` dễ gây hiểu nhầm cảnh báo bảo mật; (2) `BankAppMonitorService` không kích hoạt lại *Khoảng dừng nhận thức* ngoài app khi chuyển đổi ngân hàng/chậm nhận sự kiện, đồng thời người dùng cần cơ chế banner nổi rõ hơn trên các ROM Android; (3) màn hình Onboarding để phần chọn ngân sách trước cấp quyền, màn **Pin ngày** còn nút mô phỏng thừa và tab **Lá chắn QR** ít giá trị thao tác; (4) cần gom đủ 6 ngân hàng/ví phổ biến (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`) và bỏ `ACB`, `ZaloPay`.
   - **REVISE:** Thay Adaptive Icon ví + pin tài chính (`ic_launcher_foreground/background.xml`); cập nhật `BankAppMonitorService` reset trạng thái app foreground khi thoát sang app khác với chu kỳ `1.000 ms`, thêm kênh `cognitive_pause_channel_v2` và `FloatingPauseBanner` (`SYSTEM_ALERT_WINDOW`); tách Onboarding 2 bước (**Cấp 5 quyền → Thiết lập mức chi tiêu**); tối giản tab **Pin ngày**; đổi tab phải ngoài cùng thành **Cài đặt** gom trọn 5 quyền, trạng thái dịch vụ và nút test thẻ nhắc.

---

## 4. Sổ tay giải thích luồng code & Kịch bản Demo 3 phút (Chuẩn bị vấn đáp)

### 4.1 Giải thích nhanh 4 khối khi giảng viên hỏi bất kỳ thành viên nào
- **Khối 1 (`BankNotificationListenerService` + `NotificationParser`):** Android gửi sự kiện thông báo vào `onNotificationPosted` -> kiểm tra đúng package của 7 app ngân hàng/ví -> lọc bỏ nếu chứa từ khóa `otp`, `smartotp`, `khuyến mãi`, `voucher`... -> cắt bỏ phần `số dư:` ở đuôi để không bắt nhầm số dư thành số tiền chi -> dùng Regex tách `+/-` và số tiền VND -> lưu cục bộ trên máy.
- **Khối 2 (`BudgetCalculator` + `FinancialBatteryWidgetProvider`):** Tính `Quỹ khả dụng = Trợ cấp tháng - Chi cố định (trọ, điện, nước)` -> chia cho số ngày còn lại để ra `Định mức hôm nay` -> tính `%` pin ngày (`>50%` Xanh, `20–50%` Vàng, `<20%` Cam/Đỏ dịu) + quy đổi `suất cơm 30k` -> gọi `AppWidgetManager` cập nhật Widget màn hình chính.
- **Khối 3 (`BankAppMonitorService` + `CognitivePauseNotifier` + `FloatingPauseBanner` + `PauseActionReceiver`):** Luồng nền đọc `UsageStatsManager.queryEvents` mỗi `1.000 ms` (chỉ chạy khi màn hình bật, reset trạng thái khi rời app ngân hàng) -> phát hiện người dùng vừa mở 1 trong 6 app ngân hàng/ví phổ biến -> nếu không trong thời gian Cooldown `10 phút`, đẩy Heads-up Notification (`cognitive_pause_channel_v2`) hoặc banner nổi gọn nhẹ ở mép trên (`FloatingPauseBanner` khi có quyền Overlay) kèm 2 nút: `[Trả hộ / Chia tiền]` (gắn trạng thái `PENDING_SPLIT` 24h) và `[Chỉ xem số dư]` (kích hoạt Cooldown `10 phút`).
- **Khối 4 (`MidnightRecalibrationWorker` + `rolloverToNewDay`):** Hằng ngày lúc `00:05` sáng, WorkManager chạy `rolloverToNewDay`: cộng chi tiêu hôm qua vào `priorDaysPersonalSpentVnd`, nếu vượt định mức (`Delta > 0`) thì chia đều nhẹ cho các ngày còn lại nhưng luôn giữ sàn `MIN_SAFE_FLOOR_VND = 10.000đ` để tránh số 0 gây tâm lý bỏ app.

### 4.2 Kịch bản Demo 3 phút tại lớp
- **0:00 – 0:40:** Mở màn hình Onboarding giới thiệu cơ chế **Offline-first 100%**, **Bước 1: Cấp 5 quyền hệ thống** rồi **Bước 2: Chọn mức trợ cấp `4,5 triệu`** → vào màn hình chính **Pin ngày** tối giản.
- **0:40 – 1:30:** Mở app ngân hàng thật (hoặc sang tab **Cài đặt** / **Kiểm thử** bấm **Thử hiện thẻ nhắc ngay** hay **Bước 2**) → chỉ lên thanh **Heads-up Notification / Banner nổi** ở mép trên màn hình cho giảng viên thấy **không che vùng quét mã QR**, giải thích 2 nút `[Trả hộ / Chia tiền]` và `[Chỉ xem số dư]`.
- **1:30 – 2:20:** Sang tab **Kiểm thử**, bấm **Bước 1 (`+4,5tr`)** và **Bước 3 (`-35k`, `-45k`)** rồi quay lại **Pin ngày** → chỉ rõ thanh Pin đổi màu Xanh → Vàng → Cam và số `suất cơm cuối tháng` giảm tương ứng.
- **2:20 – 3:00:** Bấm **Bước 4 (`Vượt 150% -> Qua 00:00`)** cho thấy thông báo tổng kết sáng hôm sau tự chia đều nhẹ, rồi bấm `TC-1` (20 mẫu lọc nhiễu) và mở **Nhật ký kiểm thử** đối chiếu từng yêu cầu `FR1–FR4`.

---

## 5. Bảng khai báo sử dụng AI (Cho Phụ lục Báo cáo Cuối kỳ — Mục 5)

| Công cụ AI | Pha / Bước EDP | Mục đích sử dụng | AI tạo gì & Nhóm sửa/bỏ gì | Cách kiểm chứng |
| :--- | :--- | :--- | :--- | :--- |
| Trợ lý lập trình AI (Antigravity / Gemini) | Thiết kế & Phát triển (`EDP Bước 4, 6`) | Khung ứng dụng Android Kotlin + Jetpack Compose, cấu trúc 4 khối xử lý, biểu thức Regex, Adaptive Icon, `FloatingPauseBanner` và script Gradle đóng gói APK. | AI sinh bộ khung mã nguồn Kotlin ban đầu và các màn hình Compose; Thành rà soát loại bỏ toàn bộ màn hình/chỉ số không thuộc đặc tả môn TDCN, kiểm thử thực tế trên điện thoại vivo rồi chỉ đạo chỉnh sửa Icon, luồng Onboarding 2 bước, danh sách 6 ngân hàng, tab `Cài đặt` và sửa lỗi *Khoảng dừng nhận thức* ngoài app. | Chạy bộ `BudgetAndParserTest.kt` (`6/6` test ĐẠT trong `0.092s`) và đóng gói thành công `releases/SafeSpend.apk` (`2.19 MB`). |
| Trợ lý lập trình AI (Antigravity / Gemini) | Kiểm thử & Tài liệu hóa (`EDP Bước 7`) | Soạn khung `README.md` theo Rubric mục 3.1–3.7, sơ đồ khối Mermaid và checklist bàn giao kỹ thuật. | AI chuẩn hóa bảng truy vết, Mermaid và văn phong; Thành trực tiếp đối chiếu từng tham số (`50%`, `20%`, `30.000đ`, `10.000đ`, `1.000 ms`, `10 phút`) với mã nguồn Kotlin và tự chạy kiểm thử thực tế trên thiết bị Android. | Đối chiếu trực tiếp từng dòng code trong `BudgetCalculator.kt`, `NotificationParser.kt` và kết quả file XML của Gradle JUnit. |
