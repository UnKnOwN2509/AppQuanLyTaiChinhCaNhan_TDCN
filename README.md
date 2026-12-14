# Lương Ngày (SafeSpend) — Ứng dụng Hỗ trợ Quản lý Chi tiêu theo Ngày trên Android

> **Học phần:** Tư duy thiết kế & Thiết kế kỹ thuật (SEEE — Đại học Bách khoa Hà Nội, HK 26.1)  
> **Giai đoạn:** DESIGN — Quy trình thiết kế kỹ thuật (EDP Bước 1–7: *Determine needs → Test*)  
> **Bản cài đặt nhanh (Android 9.0+):** [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.19 MB`, đã tối ưu R8 & ký chữ ký cài đặt trực tiếp)  
> **Hồ sơ bàn giao Kỹ thuật & Kiểm thử (Thành):** [`docs/THANH_DELIVERABLES.md`](docs/THANH_DELIVERABLES.md)

---

## 1. Mạch thiết kế xuyên suốt (DEFINE → DESIGN)

1. **Từ pha DEFINE (Báo cáo giữa kỳ):** Tân sinh viên năm nhất sống tự lập nhận trợ cấp 1 lần vào đầu tháng thường gặp "ảo tưởng dư dả đầu tháng", quét mã QR không gây cảm giác xót tiền, và ngại ghi chép thủ công → dẫn đến hụt tiền ăn vào tuần cuối tháng.
2. **Concept đã chọn:** Ứng dụng Android xử lý **100% cục bộ (Offline-first)** gồm 4 khối chức năng liên hoàn: đọc thông báo biến động số dư → trực quan hóa "Pin tài chính" theo ngày → tạo khoảng dừng nhận thức trước khi quét QR → tự động san đều khoản vượt chi lúc `00:00`.

---

## 2. Đặc tả yêu cầu & Bảng truy vết (`UN → FR/NFR → TC`)

### 2.1 Yêu cầu chức năng (Functional Requirements — FR)
| Mã | Tên khối / Yêu cầu | Mô tả Đầu vào → Xử lý → Đầu ra |
| :--- | :--- | :--- |
| **FR1** | **Tự động nhận diện dòng tiền & Tính định mức ngày** (Khối 1) | Lọc thông báo từ ngân hàng/ví (loại bỏ OTP, quảng cáo, tin nhắn cá nhân) bằng Regex; tách chi cố định (tiền trọ, điện, nước) và chia phần còn lại cho số ngày còn lại trong tháng để ra định mức ngày an toàn; tự bật nhắc tách chi cố định khi nhận khoản thu `>= 1.000.000đ`. |
| **FR2** | **Trực quan hóa "Pin tài chính" & Burn-rate** (Khối 2) | Tính `%` định mức ngày còn lại theo 3 ngưỡng màu (`> 50%` Xanh, `20–50%` Vàng, `< 20%` hoặc âm Cam/Đỏ dịu), quy đổi ra số `suất cơm cuối tháng` (`30.000đ/suất`), hiển thị trên App và Home Screen Widget kèm thanh so sánh tốc độ chi tiêu (Burn-rate). |
| **FR3** | **Khoảng dừng nhận thức trước khi quét QR** (Khối 3) | Nhận diện thời điểm người dùng mở ứng dụng ngân hàng/ví; đẩy thông báo nổi ưu tiên cao (*Heads-up Notification*) ở mép trên màn hình (không che camera QR) hiển thị số tiền an toàn + quy đổi suất cơm, kèm 2 nút: **`[Trả hộ / Chia tiền]`** (treo 24h) và **`[Chỉ xem số dư]`** (tắt nhắc 10 phút). |
| **FR4** | **Tự cân bằng không phán xét khi vượt định mức** (Khối 4) | Khi chi vượt định mức ngày, không khóa ví hay báo đỏ trách móc; vào `00:05` ngày kế tiếp tự chia đều khoản vượt chi (`Delta`) cho các ngày còn lại, đảm bảo định mức ngày mới luôn `>= 10.000đ` và gửi tổng kết nhẹ nhàng. |

### 2.2 Yêu cầu phi chức năng (Non-Functional Requirements — NFR) & Bảng truy vết
| Nhu cầu người dùng (UN) | Yêu cầu (FR / NFR) | Chỉ tiêu đo lường trong Specification | Test Case kiểm chứng |
| :--- | :--- | :--- | :--- |
| **UN1:** Không muốn ghi chép tay & sợ lộ OTP/tin nhắn | **FR1**, **NFR1** (Độ chính xác lọc & Bảo mật cục bộ) | Nhận diện `10/10` giao dịch `+/-` VND hợp lệ, chặn `10/10` tin nhiễu (OTP/quảng cáo/chat), `100%` dữ liệu lưu cục bộ trên máy | `TC-1`, `TC-6` |
| **UN2:** Biết ngay hôm nay còn tiêu được bao nhiêu trước khi mua | **FR2**, **NFR3** (Hiển thị trực quan & Tương thích) | Cập nhật đúng 3 ngưỡng Pin (`>50%`, `20–50%`, `<20%`), cập nhật Widget `< 2.000 ms`, tương thích Android 9.0+ (`minSdk = 28`) | `TC-2` |
| **UN3:** Được nhắc kịp thời lúc chuẩn bị quét QR, không làm phiền khi trả hộ hoặc xem số dư | **FR3**, **NFR2** (Thời gian phản hồi điểm chạm) | Thời gian kích hoạt thẻ nhắc (`Heads-up` / `FloatingPauseBanner`) `< 1.500 ms`; hỗ trợ treo khoản trả hộ 24h và Cooldown 10 phút | `TC-3`, `TC-4` |
| **UN4:** Không bị áp lực tâm lý hay từ bỏ app khi lỡ tiêu lố | **FR4**, **NFR4** (Tiêu thụ tài nguyên nền nhẹ) | Định mức ngày mới luôn `>= 10.000đ`; chu kỳ quét `UsageStatsManager` `1.000 ms` chỉ chạy khi màn hình bật (`isInteractive`) | `TC-5`, kiểm thử trên điện thoại thật |

---

## 3. Kiến trúc hệ thống — Sơ đồ khối & Tham số kỹ thuật

### 3.1 Sơ đồ khối hệ thống (4 khối xử lý & Luồng tín hiệu)

```mermaid
flowchart LR
    A["Thông báo Ngân hàng/Ví<br/>(NotificationListenerService)"] --> B["Khối 1: Bộ lọc Regex & Tính định mức<br/>(NotificationParser + BudgetCalculator)"]
    U["Khai báo chi cố định đầu tháng<br/>(Tiền trọ, điện, nước)"] --> B
    B --> DB[("Kho dữ liệu cục bộ<br/>SharedPreferences JSON")]
    DB --> C["Khối 2: Pin Tài Chính & Burn-rate<br/>(HomeDashboard + AppWidgetProvider)"]
    F["Sự kiện mở App Ngân hàng<br/>(UsageStatsManager, 1000 ms)"] --> D["Khối 3: Khoảng dừng nhận thức<br/>(BankAppMonitorService + Heads-up/Overlay)"]
    DB --> D
    D -->|"Nút [Trả hộ / Chia tiền]"| DB
    D -->|"Nút [Chỉ xem số dư] (Cooldown 10p)"| F
    T["Lịch nền 00:05 hằng ngày<br/>(MidnightRecalibrationWorker)"] --> E["Khối 4: Tái cân bằng vượt chi<br/>(rolloverToNewDay)"]
    DB --> E
    E -->|"Cập nhật định mức mới & Tổng kết sáng"| C
```

### 3.2 Tham số kỹ thuật cốt lõi trong mã nguồn

| Tham số | Giá trị mặc định | Tệp định nghĩa | Ý nghĩa đối với thiết kế |
| :--- | :--- | :--- | :--- |
| `SAFE_BATTERY_THRESHOLD_PCT` | `50%` | `BudgetCalculator.kt` | Trên `50%`: vùng **An toàn (Xanh)** |
| `CAUTION_BATTERY_THRESHOLD_PCT` | `20%` | `BudgetCalculator.kt` | `20% – 50%`: **Cẩn trọng (Vàng)**; `< 20%` hoặc âm: **Vượt ngưỡng (Cam/Đỏ dịu)** |
| `MIN_SAFE_FLOOR_VND` | `10.000đ` | `BudgetCalculator.kt` | Sàn định mức ngày tối thiểu sau tái cân bằng (tránh số 0/âm gây tâm lý bỏ app) |
| `DEFAULT_MEAL_PRICE_VND` | `30.000đ` | `BudgetCalculator.kt` | Đơn vị quy đổi số dư thành số `suất cơm cuối tháng` (tùy chỉnh được) |
| `LARGE_ALLOWANCE_THRESHOLD_VND` | `1.000.000đ` | `BudgetCalculator.kt` | Ngưỡng nhận diện tiền trợ cấp lớn để nhắc tách chi cố định đầu tháng |
| `POLL_INTERVAL_MS` | `1.000 ms` | `BankAppMonitorService.kt` | Chu kỳ kiểm tra app ngân hàng mở mới (chỉ chạy khi màn hình bật) |
| Cooldown `[Chỉ xem số dư]` | `10 phút` | `BudgetRepository.kt` | Chặn nhắc lại khi sinh viên chỉ vào app ngân hàng kiểm tra số dư |
| Thời hạn treo `[Trả hộ / Chia tiền]` | `24 giờ` | `BudgetRepository.kt` | Tạm chưa trừ vào định mức ngày để chờ bạn bè chuyển trả lại |

---

## 4. Lựa chọn phương án kỹ thuật cho từng khối (EDP Bước 5)

| Khối | Phương án thay thế đã so sánh | Tiêu chí lựa chọn | Phương án chọn & Lý do |
| :--- | :--- | :--- | :--- |
| **Khối 1: Thu thập thu/chi** | PA1: `NotificationListenerService` cục bộ<br/>PA2: Đọc SMS biến động / Open Banking API | Hỗ trợ đa ngân hàng, chi phí `0đ`, bảo mật cục bộ | **Chọn PA1:** Nhiều ngân hàng cắt SMS với giao dịch nhỏ; Open Banking vướng pháp lý. PA1 bắt đủ 6 ngân hàng/ví phổ biến (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`) và chặn OTP/tin rác cục bộ. |
| **Khối 2: Lưu trữ & Trạng thái** | PA1: Lưu cục bộ trên thiết bị (`SharedPreferences` JSON)<br/>PA2: Đồng bộ Cloud Server | Quyền riêng tư tài chính, độ trễ thấp, hoạt động offline | **Chọn PA1:** Không cần tài khoản hay máy chủ ngoài, cập nhật ngay Widget khi phát sinh giao dịch. |
| **Khối 3: Điểm chạm mở App Bank** | PA1: `UsageStatsManager` + Heads-up Notification / Banner nổi gọn nhẹ<br/>PA2: `AccessibilityService` + Popup toàn màn hình | Ít xâm lấn quyền riêng tư, không che khung quét mã QR | **Chọn PA1:** Giữ thông thoáng camera quét QR và cung cấp sẵn 2 nút ngữ cảnh sinh viên ngay trên thanh thông báo hoặc banner nổi góc trên. |
| **Khối 4: Xử lý vượt định mức** | PA1: Chia đều `Delta` từ `00:00` hôm sau<br/>PA2: Khóa giao dịch / cảnh báo đỏ gắt | Không gây phản kháng tâm lý, khả thi về mặt hệ điều hành | **Chọn PA1:** Tôn trọng quyền tự chủ tài chính của sinh viên, giữ được thói quen sử dụng dài hạn. |

---

## 5. Kết quả kiểm thử Verification & Vòng lặp `DO–CHECK–REVISE`

### 5.1 Kết quả chạy Unit Test tự động (`BudgetAndParserTest.kt`)

Kết quả đo trực tiếp từ lệnh `.\gradlew.bat testDebugUnitTest assembleRelease` (Gradle 9.6.0, JDK 21): **6/6 test case ĐẠT (0 lỗi, tổng thời gian chạy 0.092s)**; build thành công bản cài đặt [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.292.896` bytes ≈ `2.19 MB`).

| Test Case | Mã yêu cầu | Nội dung kiểm chứng | Kết quả đo được | Đánh giá |
| :--- | :--- | :--- | :--- | :--- |
| `TC-1` | `FR1`, `NFR1` | 20 mẫu thông báo (10 giao dịch thật VCB/VietinBank/BIDV/TCB/MB/MoMo + 10 tin OTP/quảng cáo/chat) | `10/10` giao dịch đúng, `10/10` chặn nhiễu (`0.04s`) | **ĐẠT** |
| `TC-2` | `FR2` | Kiểm tra ngưỡng Pin tài chính tại `0đ`, `55.000đ`, `80.000đ` trên định mức `90.000đ` | `SAFE` (100%) → `CAUTION` (39%) → `OVER_LIMIT` (11%) (`0.0s`) | **ĐẠT** |
| `TC-3` | `FR3` | Giao dịch `180.000đ` khi bật cờ `[Trả hộ / Chia tiền]` | Trạng thái `PENDING_SPLIT`, chi cá nhân hôm nay giữ `0đ` (`0.003s`) | **ĐẠT** |
| `TC-4` | `FR3` | Thông điệp Khoảng dừng nhận thức ở cả trạng thái an toàn và vượt ngưỡng | Hiển thị suất cơm khi còn dương & lời nhắc san đều nhẹ khi âm (`0.038s`) | **ĐẠT** |
| `TC-5` | `FR4` | Chi vượt `150%` (`135.000đ / 90.000đ`) và chuyển sang ngày mới `00:00` | `Delta = 45.000đ`, chia đều `> 0`, định mức ngày mới `>= 10.000đ` (`< 0.001s`) | **ĐẠT** |
| `TC-6` | `FR1` | Nhận thông báo cộng `+4.500.000đ` trợ cấp đầu tháng | Cộng đúng vào quỹ tháng & bật `needsAllowanceSetupPrompt = true` (`0.001s`) | **ĐẠT** |

> *Ghi chú trung thực số liệu:* Các thông số về độ trễ kích hoạt `UsageStatsManager` khi mở app ngân hàng thật, thời gian cập nhật Widget thực tế (`< 2.000 ms`) và mức tiêu thụ pin 24h được đo trực tiếp trên điện thoại Android thật thông qua nút `TC-1`..`TC-4` trong tab **Kiểm thử** của app (có sẵn nút **Xuất Nhật ký** để đính kèm vào Phụ lục báo cáo cuối kỳ).

### 5.2 Vòng lặp `DO – CHECK – REVISE` thực tế khi phát triển

1. **Vòng lặp 1 (Khối 1 — Sửa lỗi Regex đơn vị `đ` tiếng Việt):**
   - **CHECK:** Khi chạy bộ kiểm thử 20 mẫu, mẫu MoMo `"Thanh toán thành công -45.000đ tại Highlands Coffee Bách Khoa."` bị loại nhầm vì ký tự `\b` sau `đ` không nhận ranh giới từ với chữ Unicode tiếng Việt trong Java Regex mặc định.
   - **REVISE:** Thay `\b` ở cuối `signedAmountRegex` và `verbAmountRegex` trong `NotificationParser.kt` bằng lookahead Unicode `(?![\p{L}\p{N}])`. Kết quả chạy lại `TC-1` đạt `10/10` giao dịch và `10/10` chặn nhiễu.
2. **Vòng lặp 2 (Khối 2 — Tương thích Widget trên Android 9–11):**
   - **CHECK:** Dự án đặt `minSdk = 28` (Android 9.0), nhưng `RemoteViews.setColorStateList(...)` trong `FinancialBatteryWidgetProvider.kt` chỉ có từ Android 12 (API 31), có nguy cơ gây crash `NoSuchMethodError` trên máy Android 9–11.
   - **REVISE:** Bọc lời gọi `setColorStateList` trong kiểm tra `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)` để Widget chạy ổn định trên toàn dải Android 9.0+.
3. **Vòng lặp 3 (Đóng gói — Tối ưu dung lượng APK bằng R8 & Giữ cấu trúc Enum JSON):**
   - **CHECK:** Bản APK debug ban đầu có dung lượng `57.3 MB` (`57.347.421` bytes), nặng khi chia sẻ và cài thử nghiệm trên điện thoại sinh viên; đồng thời việc bật R8 minify có rủi ro làm rối tên `enum` (`TransactionType`, `TransactionStatus`) khiến `valueOf(...)` khi đọc `SharedPreferences` bị lỗi.
   - **REVISE:** Bật `isMinifyEnabled = true` và `isShrinkResources = true` trong `app/build.gradle.kts`, bổ sung rule giữ lớp/enum `com.tdcn.luongngay.model.**` trong `proguard-rules.pro`. Kết quả đóng gói [`releases/SafeSpend.apk`](releases/SafeSpend.apk) giảm xuống còn **`2.19 MB` (`2.292.896` bytes)**, nhỏ hơn **96%** so với bản debug.

4. **Vòng lặp 4 (Thử nghiệm thực địa trên điện thoại Android/vivo — Cải thiện Icon, Luồng quyền & Khoảng dừng nhận thức ngoài app):**
   - **CHECK:** Khi cài đặt trực tiếp lên điện thoại Android thật (vivo), phát sinh 4 vấn đề trải nghiệm: (1) biểu tượng cũ dùng hình chiếc khiên có dấu `!` khiến hệ điều hành/người dùng dễ hiểu nhầm là cảnh báo phần mềm độc hại; (2) tính năng *Khoảng dừng nhận thức* chạy được khi bấm nút kiểm thử trong app nhưng không tự bật thẻ nổi khi chuyển app/mở app ngân hàng thật; (3) luồng Onboarding đặt phần nhập ngân sách trước cấp quyền, màn hình **Pin ngày** còn vướng khối mô phỏng QR và tab **Lá chắn QR** ít hữu dụng; (4) danh sách ngân hàng còn thừa ACB/ZaloPay trong khi thiếu VietinBank iPay.
   - **REVISE:** Thay Adaptive Icon ví tiền kết hợp pin tài chính (`ic_launcher_foreground/background.xml`); sửa `BankAppMonitorService` reset `activeForegroundPackage` khi chuyển sang app khác, giảm `POLL_INTERVAL_MS` còn `1.000 ms`, nâng kênh lên `cognitive_pause_channel_v2` (`IMPORTANCE_HIGH`) kèm `FloatingPauseBanner` (`SYSTEM_ALERT_WINDOW`) gọn ở mép trên; tinh gọn Onboarding thành **2 bước (Cấp 5 quyền → Thiết lập mức chi tiêu)**; tối giản tab **Pin ngày** (bỏ mô phỏng QR), thay tab **Lá chắn QR** thành **Cài đặt** ở bên phải ngoài cùng gom đủ 5 quyền + trạng thái dịch vụ + nút test nổi, và lọc danh sách 6 app phổ biến (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`).

---

## 6. Cài đặt `SafeSpend.apk`, Cấu trúc Mã nguồn & Demo tại lớp

### 6.1 Hướng dẫn cài đặt & Cấp 5 quyền trên điện thoại Android thật (Android 9.0+)

1. Tải file [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.19 MB`) về điện thoại Android, mở tệp và chọn **Cài đặt ứng dụng không xác định** (nếu máy hỏi xác nhận từ trình duyệt/Quản lý tệp).
2. Mở app **Lương Ngày**: ở **Bước 1 của Onboarding**, cấp **5 quyền hệ thống** rồi chuyển sang **Bước 2** để chọn mức trợ cấp & ngày chu kỳ (luôn có thể mở tab **Cài đặt** bên phải ngoài cùng để bật bổ sung):
   - **Quyền 1 — Thông báo nổi / Banner trên app khác (`SYSTEM_ALERT_WINDOW`):** Bật *Hiển thị trên các ứng dụng khác* để thẻ *Khoảng dừng nhận thức* nổi ở mép trên khi mở app ngân hàng.
   - **Quyền 2 — Đọc thông báo (`NotificationListenerService`):** Chọn *Lương Ngày - Đọc biến động số dư cục bộ* → Bật cho phép. (Trên Android 13–15, nếu nút bị mờ *Cài đặt bị hạn chế*, vào *Cài đặt → Ứng dụng → Lương Ngày → dấu `⋮` góc trên phải → Cho phép cài đặt bị hạn chế*).
   - **Quyền 3 — Truy cập dữ liệu sử dụng (`UsageStatsManager`):** Chọn *Lương Ngày* → Cho phép theo dõi khi người dùng mở ứng dụng ngân hàng/ví.
   - **Quyền 4 — Gửi thông báo & Heads-up (`POST_NOTIFICATIONS` + kênh `cognitive_pause_channel_v2`):** Bấm *Cho phép* và đảm bảo mức ưu tiên *Khẩn cấp / Hiển thị nổi trên màn hình*.
   - **Quyền 5 — Không tối ưu pin (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`):** Chọn *Cho phép* để dịch vụ nền không bị hãng máy (vivo/Xiaomi/OPPO/Samsung) tắt ngầm.
3. **Ghim Widget "Pin Tài Chính" ra màn hình chính:** Nhấn giữ khoảng trống trên màn hình chính Android → chọn **Widget (Tiện ích)** → tìm **Pin Tài Chính (Lương Ngày)** và kéo ra màn hình chính.

### 6.2 Cấu trúc thư mục chính

- [`releases/SafeSpend.apk`](releases/SafeSpend.apk) — File cài đặt Android hoàn chỉnh (`2.19 MB`, ký sẵn để cài đặt trực tiếp).
- [`docs/THANH_DELIVERABLES.md`](docs/THANH_DELIVERABLES.md) — Bộ tài liệu bàn giao của Thành cho báo cáo & phụ lục cuối kỳ.
- `SafeSpendAndroid/` — Dự án Android gốc (**Kotlin + Jetpack Compose + Material 3**, `minSdk = 28`, `targetSdk = 35`).
  - `domain/NotificationParser.kt` — Bộ lọc nhiễu & Regex trích xuất giao dịch cho 6 ngân hàng/ví (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`).
  - `domain/BudgetCalculator.kt` — Công thức định mức ngày, quy đổi suất cơm, ngưỡng Pin tài chính, Burn-rate & tái cân bằng `00:00`.
  - `data/BudgetRepository.kt` — Lưu trữ cục bộ (`SharedPreferences` JSON), quản lý `PENDING_SPLIT` 24h, Cooldown 10 phút & xuất Nhật ký kiểm thử.
  - `service/BankNotificationListenerService.kt` — Lắng nghe thông báo biến động số dư cục bộ.
  - `service/BankAppMonitorService.kt`, `notification/CognitivePauseNotifier.kt` & `notification/FloatingPauseBanner.kt` — Theo dõi mở app ngân hàng và đẩy Heads-up / banner nổi gọn ở mép trên kèm 2 nút `[Trả hộ / Chia tiền]`, `[Chỉ xem số dư]`.
  - `widget/FinancialBatteryWidgetProvider.kt` — Home Screen Widget Pin tài chính.
  - `worker/MidnightRecalibrationWorker.kt` — Tự động cân bằng lúc `00:05` hằng ngày.
  - `ui/screens/` — `OnboardingScreen.kt` (2 bước), `HomeDashboardScreen.kt` (tab `Pin ngày` tối giản), `VerificationLabScreen.kt` (tab `Kiểm thử`), `SettingsScreen.kt` (tab `Cài đặt` & trạng thái 5 quyền).
  - `app/src/test/java/com/tdcn/luongngay/BudgetAndParserTest.kt` — Bộ Unit Test theo từng mã yêu cầu `FR1–FR4`, `NFR1`.
- `prototype-preview.html` — Bản mô phỏng tương tác 3 tab (`Pin ngày` | `Kiểm thử` | `Cài đặt`) trên trình duyệt khớp với giao diện Android.

### 6.3 Hướng dẫn Build `.APK` từ mã nguồn trên Android Studio

1. Mở **Android Studio** → **File → Open** → chọn thư mục `SafeSpendAndroid`.
2. Đợi Gradle Sync hoàn tất (dùng JDK 21 / Android SDK `compileSdk = 35`).
3. Nhấn **Run ▶** để cài lên thiết bị/Emulator Android 9.0+, hoặc chọn **Build → Build Bundle(s) / APK(s) → Build APK(s)** (hoặc chạy `.\gradlew.bat assembleRelease` để xuất bản R8 rút gọn).

### 6.4 Kịch bản Demo tại lớp (3–5 phút)

Mở tab **Kiểm thử** trong ứng dụng (hoặc mở app ngân hàng thật / bấm **Thử hiện thẻ nhắc ngay** trong tab **Cài đặt**):
1. **Bước 1 (`FR1`):** Chạy nhận trợ cấp `+4,5tr` đầu tháng → chuyển qua tab **Pin ngày** xem thẻ tách tiền trọ/điện nước & định mức an toàn/ngày.
2. **Bước 2 (`FR3`):** Chạy mô phỏng mở **MB Bank** (hoặc mở app ngân hàng thật) → xem thông báo nổi Heads-up / banner gọn ở mép trên (không che khung QR) kèm 2 nút `[Trả hộ / Chia tiền]` và `[Chỉ xem số dư]`.
3. **Bước 3 (`FR2`):** Mô phỏng quét QR `-35k`, `-45k` → quan sát Pin tài chính đổi màu Xanh → Vàng → Cam và cập nhật số suất cơm cuối tháng.
4. **Bước 4 (`FR4` & `Verification`):** Mô phỏng chi vượt `150%` và chuyển qua `00:00` hôm sau để chứng minh cơ chế san đều nhẹ nhàng (`>= 10.000đ/ngày`), sau đó bấm `TC-1`..`TC-4` để xem **Nhật ký kiểm thử** đối chiếu với Specification.
