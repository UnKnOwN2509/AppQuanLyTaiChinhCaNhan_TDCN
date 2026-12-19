# SafeSpend — Ứng dụng Hỗ trợ Quản lý Chi tiêu theo Ngày trên Android

> **Môn học:** Tư duy thiết kế & Thiết kế kỹ thuật (SEEE — Đại học Bách khoa Hà Nội, HK 26.1)  
> **Giảng viên hướng dẫn:** TS. Phùng T. Kiều Hà  
> **Phiên bản:** `2.3-TDCN` (`applicationId = com.tdcn.luongngay`, mở 100% tính năng miễn phí, giao diện 3 tab)  
> **Giai đoạn:** DESIGN — Quy trình thiết kế kỹ thuật (EDP Bước 1–7: *Determine needs → Test*)  
> **Bản cài đặt nhanh (Android 9.0+):** [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.20 MB`, đã tối ưu R8 & ký phát hành cài đặt trực tiếp)  
> **Prototype tương tác trên trình duyệt:** [`prototype-preview.html`](prototype-preview.html)

---

## 1. Mạch thiết kế xuyên suốt (DEFINE → DESIGN)

1. **Từ pha DEFINE (Báo cáo giữa kỳ):** Tân sinh viên sống tự lập nhận trợ cấp theo chu kỳ tháng thường gặp "ảo tưởng dư dả đầu kỳ", thao tác chuyển khoản / quét mã QR không gây cảm giác xót tiền và ngại ghi chép thủ công → dẫn đến hụt tiền sinh hoạt vào tuần cuối kỳ.
2. **Concept đã chọn:** Ứng dụng Android xử lý **100% cục bộ (Offline-first)**, **chi phí `0đ`**, gồm 4 khối chức năng liên hoàn: đọc thông báo biến động số dư (kèm lịch sử & ghi tay tiền mặt) → trực quan hóa "Pin tài chính" theo ngày & Burn-rate theo ngày nạp ngân sách → tạo khoảng dừng nhận thức trước khi chuyển khoản/quét QR + thông báo cập nhật sau giao dịch → tự động cân bằng lúc `00:00`, chuyển tiền dư / cảnh báo dư nợ sang kỳ mới.

---

## 2. Khảo sát giải pháp hiện có, Đặc tả yêu cầu & Bảng truy vết (Mục 3.1)

### 2.1 Khảo sát & So sánh các sản phẩm / giải pháp hiện có
| Giải pháp | Tính năng chính | Ưu điểm | Nhược điểm / Khoảng trống | Chi phí tham khảo |
| :--- | :--- | :--- | :--- | :--- |
| **App quản lý chi tiêu nhập tay** (vd: sổ thu chi di động phổ thông) | Ghi nhận khoản thu/chi thủ công, phân loại danh mục, xem biểu đồ tháng | Giao diện quen thuộc, linh hoạt danh mục | Phải tự nhập sau khi mua nên dễ bỏ dở; không can thiệp ngay trước khi quét QR; một số tính năng nâng cao thu phí hoặc có quảng cáo | Miễn phí cơ bản / trả phí theo tháng |
| **App ngân hàng / ví điện tử mặc định** | Lịch sử giao dịch và thống kê tổng thu–chi theo tháng | Dữ liệu chính xác tuyệt đối, có sẵn trên máy | Phân mảnh theo từng ứng dụng (không gom đa ngân hàng); chỉ thống kê *sau khi đã tiêu*, không chia hạn mức an toàn theo từng ngày | `0đ` (kèm sẵn) |
| **Sổ tay / Bảng tính (Excel, Google Sheets)** | Tự thiết lập công thức chia ngân sách theo ngày/tuần | Tùy biến hoàn toàn, không phụ thuộc quyền hệ thống | Tốn công nhập liệu cuối ngày, không có thông báo nhắc tức thời tại điểm chạm thanh toán QR | `0đ` |
| **SafeSpend (Đề tài nhóm)** | Tự lọc thông báo từ 6 ngân hàng/ví cục bộ, tính Pin ngày theo ngày nạp, nhắc trước khi mở App Bank, tự cân bằng `00:00` | Không cần nhập tay giao dịch QR, **100% cục bộ & miễn phí**, không che camera QR, không phán xét khi vượt mức | Phụ thuộc quyền hệ thống Android (cần cấp 5 quyền ban đầu) và chính sách tiết kiệm pin của từng hãng máy | `0đ` |

### 2.2 Yêu cầu chức năng (Functional Requirements — FR)
| Mã | Tên khối / Yêu cầu | Mô tả Đầu vào → Xử lý → Đầu ra |
| :--- | :--- | :--- |
| **FR1** | **Tự động nhận diện dòng tiền & Lịch sử giao dịch** (Khối 1) | Lọc thông báo từ 6 ngân hàng/ví phổ biến (loại bỏ OTP, quảng cáo, tin nhắn cá nhân, cắt đuôi `Số dư:`/`SD:`) bằng Regex hỗ trợ `VND`/`VNĐ`/`Đ` viết hoa, từ đệm và đuôi quảng cáo; tiền thu nhập trong kỳ tự cộng vào quỹ kỳ hiện tại (`cycleExtraIncomeVnd`); hỗ trợ tab **Lịch sử** + ghi tay giao dịch tiền mặt và xuất báo cáo CSV cục bộ. |
| **FR2** | **Trực quan hóa "Pin tài chính", Chu kỳ nạp, Tiết kiệm & Burn-rate** (Khối 2) | Tính `%` định mức ngày còn lại theo 3 ngưỡng màu (`> 50%` Xanh, `20–50%` Vàng, `< 20%` hoặc âm/dư nợ Cam/Đỏ dịu); hỗ trợ chọn ngày nạp ngân sách hằng tháng (`budgetRefillDay`, chu kỳ `31` ngày), nhập khoản đã chi trước đó khi bắt đầu giữa tháng, bật/tắt trích tiết kiệm `10%`, tạo **Hũ tiết kiệm mục tiêu** tự trừ vào quỹ khả dụng; hiển thị trực tiếp trên App và **Home Screen Widget** kèm thanh so sánh tốc độ chi tiêu (Burn-rate). |
| **FR3** | **Khoảng dừng nhận thức & Phản hồi sau giao dịch** (Khối 3) | Nhận diện thời điểm người dùng mở ứng dụng ngân hàng/ví; đẩy thông báo nổi ưu tiên cao (*Heads-up Notification* kênh `cognitive_pause_channel_v2` và `FloatingPauseBanner` ở mép trên khi có quyền Overlay — không che camera QR) hiển thị `%` pin & số tiền an toàn (hoặc cảnh báo vượt `100%` pin ngày / dư nợ tháng), kèm 2 nút: **`[Giữ lại tiền]`** và **`[Chỉ xem số dư (10p)]`** (Cooldown `10 phút`). Sau mỗi giao dịch gửi thông báo cập nhật số dư an toàn (`safespend_tx_update_v1`). |
| **FR4** | **Tự cân bằng lúc `00:00`, Chuyển kỳ & Chuỗi ngày an toàn** (Khối 4) | Khi chi vượt định mức ngày, không khóa ví hay trách móc; vào `00:05` ngày kế tiếp tự chia đều khoản vượt chi (`Delta`) cho các ngày còn lại, đảm bảo định mức ngày mới luôn `>= 10.000đ` khi quỹ còn dương (và về `0đ` an toàn nếu cạn quỹ); khi bước sang ngày nạp ngân sách mới tự động chuyển phần tiền dư (`carryOverVnd`) hoặc ghi nhận dư nợ chờ xử lý (`pendingDebtVnd`) kèm hộp xác nhận đầu kỳ và theo dõi chuỗi ngày chi tiêu an toàn (`safeStreakDays`). |

### 2.3 Yêu cầu phi chức năng (Non-Functional Requirements — NFR) & Bảng truy vết
| Nhu cầu người dùng (UN) | Yêu cầu (FR / NFR) | Chỉ tiêu đo lường trong Specification | Test Case kiểm chứng |
| :--- | :--- | :--- | :--- |
| **UN1:** Không muốn ghi chép tay & sợ lộ OTP/tin nhắn | **FR1**, **NFR1** (Độ chính xác lọc, tốc độ & bảo mật cục bộ) | Nhận diện `10/10` giao dịch hợp lệ, chặn `10/10` tin nhiễu (OTP/quảng cáo/chat), cắt đúng đuôi `Số dư:`/`SD:`, thời gian lọc 20 mẫu `< 500 ms`, `100%` dữ liệu lưu cục bộ | `TC-1`, `TC-2`, `TC-3`, `TC-13` |
| **UN2:** Biết ngay hôm nay còn tiêu được bao nhiêu, dùng được cả khi bắt đầu giữa tháng | **FR2**, **NFR3** (Hiển thị trực quan, dễ nhập liệu & tương thích) | Đúng 3 ngưỡng Pin (`>50%`, `20–50%`, `<20%`), tính đúng chu kỳ ngày nạp, khoản đã chi giữa tháng, trích `10%`/hũ mục tiêu, định dạng nhập tiền có dấu chấm (`VndMoneyField`), cập nhật Widget `< 2.000 ms`, tương thích Android 9.0+ (`minSdk = 28`) | `TC-4`, `TC-5`, `TC-6`, `TC-7`, `TC-14` |
| **UN3:** Được nhắc kịp thời lúc chuẩn bị chuyển khoản/quét QR và nhận phản hồi ngay sau khi giao dịch | **FR3**, **NFR2** (Độ trễ điểm chạm & không làm phiền) | Chu kỳ kiểm tra mở app `1.000 ms`, kích hoạt thẻ nhắc (`Heads-up` / `FloatingPauseBanner`) kèm 2 nút `[Giữ lại tiền]` & `[Chỉ xem số dư (10p)]`, gửi thông báo sau giao dịch thu/chi, cảnh báo đúng khi vượt `100%` pin ngày hoặc dư nợ tháng | `TC-8`, `TC-9`, `TC-15` |
| **UN4:** Không bị áp lực tâm lý khi lỡ tiêu lố, giữ thói quen xuyên suốt các chu kỳ | **FR4**, **NFR4** (Tiêu thụ tài nguyên nền nhẹ & ổn định chu kỳ) | Định mức ngày mới `>= 10.000đ` khi quỹ còn dương, an toàn khi cạn quỹ (`0đ`), chuyển dư / gắn cờ dư nợ đúng ngày nạp mới, đếm chuỗi ngày an toàn; quét `UsageStatsManager` chỉ chạy khi màn hình bật (`isInteractive`) | `TC-10`, `TC-11`, `TC-12`, `TC-15` |

---

## 3. Kiến trúc hệ thống — Sơ đồ khối, Tham số & Lưu đồ thuật toán (Mục 3.3)

### 3.1 Sơ đồ khối hệ thống (4 khối xử lý & Luồng tín hiệu)

```mermaid
flowchart LR
    A["Thông báo 6 App Bank/Ví<br/>(BankNotificationListenerService)"] --> B["Khối 1: Bộ lọc Regex & Xử lý dòng tiền<br/>(NotificationParser + BudgetCalculator)"]
    U["Khai báo Ngân sách, Chi cố định,<br/>Ngày nạp & Ghi tay Tiền mặt"] --> B
    B --> DB[("Kho dữ liệu cục bộ<br/>SharedPreferences JSON")]
    B -->|"Thông báo sau giao dịch<br/>(safespend_tx_update_v1)"| N["Phản hồi số dư an toàn<br/>(CognitivePauseNotifier)"]
    DB --> C["Khối 2: Pin Tài Chính, Burn-rate,<br/>Hũ mục tiêu & Lịch sử<br/>(HomeDashboard + History + AppWidget)"]
    F["Sự kiện mở App Ngân hàng<br/>(UsageStatsManager, 1000 ms)"] --> D["Khối 3: Khoảng dừng nhận thức<br/>(BankAppMonitorService + Heads-up/Overlay)"]
    DB --> D
    D -->|"Nút [Giữ lại tiền]"| DB
    D -->|"Nút [Chỉ xem số dư (10p)]"| F
    T["Lịch nền 00:05 hằng ngày<br/>(MidnightRecalibrationWorker)"] --> E["Khối 4: Tái cân bằng, Chuyển dư/Dư nợ & Streak<br/>(rolloverToNewDay)"]
    DB --> E
    E -->|"Cập nhật định mức mới & Tổng kết sáng"| C
```

### 3.2 Tham số kỹ thuật cốt lõi trong mã nguồn

| Tham số | Giá trị mặc định | Tệp định nghĩa | Ý nghĩa đối với thiết kế |
| :--- | :--- | :--- | :--- |
| Ngưỡng Pin **An toàn (Xanh)** | `> 50%` | `BudgetCalculator.kt` | Đánh dấu mức chi trong ngày còn dư dả (`BatteryLevel.SAFE`) |
| Ngưỡng Pin **Cẩn trọng (Vàng)** / **Vượt ngưỡng (Cam/Đỏ)** | `20% – 50%` / `< 20%` hoặc âm, dư nợ | `BudgetCalculator.kt` | Cảnh báo trực quan trên App, Widget và thẻ nhắc (`CAUTION` / `OVER_LIMIT`) |
| `MIN_SAFE_FLOOR_VND` | `10.000đ` | `BudgetCalculator.kt` | Sàn định mức ngày tối thiểu khi quỹ còn dương (tránh về `0đ` gây bỏ app) |
| `MAX_STREAK_GRACE_DAYS` | `2 ngày` | `BudgetCalculator.kt` | Số ngày tiêu vượt liên tiếp tối đa được phép giữ chuỗi trước khi đặt lại Streak về `0` |
| Ngưỡng cảnh báo **Burn-rate** | `budgetSpentPct > timeElapsedPct + 5%` | `BudgetCalculator.kt` | Phát hiện sớm tốc độ tiêu vượt quá tiến độ thời gian của chu kỳ |
| Ngày nạp ngân sách (`budgetRefillDay`) & chu kỳ | Ngày `1` (`1–31`), `cycleLengthDays = 31` | `BudgetModels.kt` / `BudgetCalculator.kt` | Tính chính xác ngày đã trôi qua, số ngày còn lại và thời điểm reset chu kỳ |
| Tỷ lệ gợi ý tiết kiệm | `10%` quỹ chu kỳ | `BudgetCalculator.kt` | Trích tự động `10%` từ tổng ngân sách chu kỳ khi người dùng bật công tắc |
| `POLL_INTERVAL_MS` & Debounce cùng app | `1.000 ms` / `12.000 ms` | `BankAppMonitorService.kt` | Chu kỳ kiểm tra mở app ngân hàng (chỉ chạy khi màn hình bật) và chống bắn trùng |
| Cooldown `[Chỉ xem số dư (10p)]` | `10 phút` | `PauseActionReceiver.kt` / `BudgetRepository.kt` | Tạm tắt thẻ nhắc khi sinh viên chỉ mở app ngân hàng kiểm tra số dư |

### 3.3 Lưu đồ thuật toán chính (có xử lý nhiễu & lỗi)

#### (a) Thuật toán lọc nhiễu & trích xuất giao dịch (`NotificationParser.parse`)
```mermaid
flowchart TD
    S["Nhận (packageName, title, body)"] --> P{"Thuộc 6 App ngân hàng/ví<br/>đang bật?"}
    P -- "Không" --> N1["Trả về FilteredNoise<br/>(ngoài danh sách)"]
    P -- "Có" --> H{"Chứa từ khóa bảo mật/hệ thống<br/>(OTP, SmartOTP, mật khẩu, bảo trì...)?"}
    H -- "Có" --> N2["Chặn tuyệt đối<br/>FilteredNoise"]
    H -- "Không" --> T["Cắt bỏ phần đuôi 'Số dư:' / 'SD:' / 'Balance:'<br/>(trailingBalanceRegex)"]
    T --> R{"Khớp số tiền +/- VND/VNĐ/đ/Đ<br/>(signedAmountRegex)?"}
    R -- "Có" --> V["Xác định số tiền & INCOME/EXPENSE"]
    R -- "Không" --> PR{"Chứa từ khóa khuyến mãi<br/>& không có dấu hiệu GD hoàn tất?"}
    PR -- "Có" --> N3["Loại tin quảng cáo<br/>FilteredNoise"]
    PR -- "Không" --> VB{"Khớp động từ giao dịch<br/>(verbAmountRegex)?"}
    VB -- "Không" --> N4["Không khớp định dạng<br/>FilteredNoise"]
    VB -- "Có" --> V2["Chuẩn hóa số tiền & suy luận INCOME/EXPENSE"]
    V --> CHK{"amountVnd > 0<br/>và type hợp lệ?"}
    V2 --> CHK
    CHK -- "Không" --> N4
    CHK -- "Có" --> OK["Trả về ValidTransaction<br/>→ Cộng/trừ cục bộ & Báo số dư"]
```

#### (b) Thuật toán cân bằng `00:00` & chuyển chu kỳ (`BudgetCalculator.rolloverToNewDay`)
```mermaid
flowchart TD
    A["Kích hoạt 00:05 hằng ngày<br/>(MidnightRecalibrationWorker)"] --> B["Tính beforeSnapshot &<br/>Delta = max(0, đã tiêu hôm nay − định mức hôm nay)"]
    B --> C{"Delta == 0?"}
    C -- "Có (An toàn)" --> C1["safeStreakDays += 1<br/>consecutiveOverspendDays = 0 (cứu chuỗi)"]
    C -- "Không (Vượt mức)" --> C2{"consecutiveOverspendDays + 1<br/><= 2 (MAX_STREAK_GRACE_DAYS)?"}
    C2 -- "Có (<= 2 ngày)" --> C3["Đóng băng safeStreakDays<br/>tăng consecutiveOverspendDays & nhắc cứu chuỗi"]
    C2 -- "Không (> 2 ngày)" --> C4["Đặt lại safeStreakDays = 0<br/>consecutiveOverspendDays = 0"]
    C1 --> D{"Ngày mới == budgetRefillDay?"}
    C3 --> D
    C4 --> D
    D -- "Có (Sang kỳ mới)" --> E["leftover = netSpendableRemainingVnd<br/>carryOverVnd = max(0, leftover)<br/>pendingDebtVnd = monthlyDebtVnd"]
    E --> F["Reset chi kỳ cũ về 0đ,<br/>bật needsRefillConfirmPrompt = true"]
    D -- "Không (Trong kỳ)" --> G["Cộng chi hôm nay vào priorDaysPersonalSpentVnd,<br/>reset todayPersonalSpentVnd = 0đ"]
    G --> H{"Delta > 0?"}
    H -- "Có" --> I["perDayAdjustment = max(1.000đ, Delta / ngày còn lại)<br/>(computeSnapshot luôn giữ sàn >= 10.000đ khi còn quỹ)"]
    H -- "Không" --> J["perDayAdjustment = 0đ<br/>Tổng kết an toàn sáng hôm sau"]
```

---

## 4. Lựa chọn phương án kỹ thuật cho từng khối (EDP Bước 5 — Mục 3.4)

| Khối | Phương án thay thế đã so sánh | Tiêu chí lựa chọn | Phương án chọn & Lý do |
| :--- | :--- | :--- | :--- |
| **Khối 1: Thu thập thu/chi** | PA1: `NotificationListenerService` cục bộ + ghi tay tiền mặt<br/>PA2: Đọc SMS biến động / Open Banking API | Hỗ trợ đa ngân hàng, chi phí `0đ`, bảo mật cục bộ | **Chọn PA1:** Nhiều ngân hàng cắt SMS với giao dịch nhỏ; Open Banking vướng pháp lý. PA1 bắt đủ 6 ngân hàng/ví phổ biến (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`), chặn OTP/tin rác cục bộ và bổ sung ghi tay cho chi tiền mặt. |
| **Khối 2: Lưu trữ & Trạng thái** | PA1: Lưu cục bộ trên thiết bị (`SharedPreferences` JSON)<br/>PA2: Đồng bộ Cloud Server | Quyền riêng tư tài chính, độ trễ thấp, hoạt động offline | **Chọn PA1:** Không cần tài khoản hay máy chủ ngoài, cập nhật ngay Home Widget và Lịch sử khi phát sinh giao dịch. |
| **Khối 3: Điểm chạm mở App Bank** | PA1: `UsageStatsManager` + Heads-up Notification / `FloatingPauseBanner`<br/>PA2: `AccessibilityService` + Popup toàn màn hình | Ít xâm lấn quyền riêng tư, không che khung quét mã QR | **Chọn PA1:** Giữ thông thoáng camera quét QR và cung cấp sẵn 2 nút ngữ cảnh `[Giữ lại tiền]`, `[Chỉ xem số dư (10p)]` ngay mép trên màn hình. |
| **Khối 4: Xử lý vượt định mức & Chuyển kỳ** | PA1: Chia đều `Delta` từ `00:00` hôm sau, chuyển dư / hỏi trừ dư nợ đầu kỳ mới<br/>PA2: Khóa giao dịch / cảnh báo đỏ gắt | Không gây phản kháng tâm lý, phản ánh đúng dòng tiền thực | **Chọn PA1:** Tôn trọng quyền tự chủ tài chính của sinh viên, tránh ảo giác "xóa sạch nợ" hoặc "mất tiền dư" khi bước sang kỳ mới. |

---

## 5. Kết quả kiểm thử Verification, Hạn chế & Vòng lặp `DO–CHECK–REVISE` (Mục 3.5)

### 5.1 Kết quả chạy Unit Test tự động (`BudgetAndParserTest.kt`)

Kết quả đo trực tiếp từ lệnh `.\gradlew.bat clean testDebugUnitTest assembleRelease --offline` (Gradle 9.6.0, JDK 21): **15/15 test case ĐẠT (0 lỗi, 0 bỏ qua, tổng thời gian chạy `0.168s`)**; build thành công bản cài đặt [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.309.416` bytes ≈ `2.20 MB`).

| Test Case | Mã yêu cầu | Hàm test & Nội dung kiểm chứng | Kết quả đo được | Đánh giá |
| :--- | :--- | :--- | :--- | :--- |
| `TC-1` | `FR1`, `NFR1` | `testTwentyNotificationSamples_100PercentAccuracy`: 20 mẫu (10 giao dịch thật 6 ngân hàng/ví + 10 tin OTP/quảng cáo/chat) | `10/10` giao dịch đúng, `10/10` chặn nhiễu (`0.097s`) | **ĐẠT** |
| `TC-2` | `FR1`, `NFR1` | `testVietnameseBankFormats_UppercaseVndAndFillerWordsAndTrailingPromo`: nhận `45.000Đ`, `-35.000 VNĐ` có từ đệm/quảng cáo đuôi và thu `120.000 VNĐ` | Đúng số tiền & loại `EXPENSE`/`INCOME` cả 3 mẫu (`0.002s`) | **ĐẠT** |
| `TC-3` | `FR1` | `testIncome_AutoAddsToCurrentCycleBudgetAndSavings`: cộng thu nhập `+1.000.000đ` vào ngân sách kỳ hiện tại | `cycleExtraIncomeVnd = 1.000.000đ`, `cycleBudget = 5.000.000đ`, gợi ý `10% = 500.000đ` (`0.001s`) | **ĐẠT** |
| `TC-4` | `FR2` | `testFinancialBatteryThresholds_SafeCautionOverLimit`: kiểm tra 3 ngưỡng Pin tại `0đ`, `55.000đ`, `80.000đ` trên định mức `90.000đ` | `SAFE` → `CAUTION` → `OVER_LIMIT` (`0.001s`) | **ĐẠT** |
| `TC-5` | `FR2` | `testMidMonthPriorSpent_DeductedForBurnRateAndDailyAllowance`: bắt đầu giữa tháng (ngày `16/31`) với khoản đã chi `1.500.000đ` | Quỹ còn `1.600.000đ`, định mức ngày `100.000đ`, `budgetSpentPercent = 48%` (`0.001s`) | **ĐẠT** |
| `TC-6` | `FR2` | `testTenPercentSavingsAndGoals_DeductedFromPoolAndBurnRate`: bật/tắt trích `10%` và cộng `SavingsGoal(400.000đ)` (mở sẵn 100% miễn phí), tính `savingsShortfallVnd` | Tính đúng quỹ `3.500.000 → 3.000.000 → 2.600.000đ` & thiếu hụt `200.000đ` (`0.001s`) | **ĐẠT** |
| `TC-7` | `FR2` | `testRefillDayCycle31Days_ElapsedRemainingAndRefillReset`: tính ngày đã qua / còn lại theo `budgetRefillDay` (cùng tháng, vắt sang tháng sau) và reset đúng ngày nạp | `13/19` ngày, `12/20` ngày, reset chi về `0đ` đúng ngày `5` (`0.001s`) | **ĐẠT** |
| `TC-8` | `FR3` | `testOver100PercentDailyBattery_ShowsSavingsWarningInPauseAndPostTx`: thông điệp Khoảng dừng & thông báo sau giao dịch khi vượt `100%` pin ngày và khi an toàn | Hiển thị đúng cảnh báo vượt `100%` & phản hồi `Đã trừ -50.000đ` / `Pin ngày còn` (`0.001s`) | **ĐẠT** |
| `TC-9` | `FR3` | `testMonthlyDebt_PercentAbove100AndDebtMessage`: chi vượt `100%` quỹ sau chi cố định (`125%`, dư nợ `500.000đ`) | `budgetSpentPercent = 125%`, `monthlyDebtVnd = 500.000đ`, thông điệp báo dư nợ (`0.007s`) | **ĐẠT** |
| `TC-10` | `FR4` | `testOverspend150Percent_RolloverKeepsNextDayPositive`: chi vượt `150%` (`135.000đ / 90.000đ`) và qua ngày `00:00` | `Delta = 45.000đ`, `perDayAdjustment > 0`, định mức ngày mới `>= 10.000đ` (`< 0.001s`) | **ĐẠT** |
| `TC-11` | `FR4` | `testRefill_CarriesLeftoverAndFlagsDebt`: chuyển chu kỳ mới mang tiền dư `900.000đ` (Case A) hoặc gắn cờ dư nợ `500.000đ` (Case B) và bật nhắc xác nhận đầu kỳ | Đúng `carryOverVnd = 900.000đ`, `pendingDebtVnd = 500.000đ`, `needsRefillConfirmPrompt = true` (`0.013s`) | **ĐẠT** |
| `TC-12` | `FR4` | `testSafeStreak_IncrementsOnSafeDayAndResetsOnOverspend`: đếm Streak an toàn, đóng băng 2 ngày vượt liên tiếp kèm `"Còn 2/1 ngày để cứu chuỗi"`, cứu chuỗi ở ngày 3 an toàn (`4 → 5`) và reset về `0` khi vượt quá 2 ngày | Đúng cả nhánh cứu chuỗi (`4 → 5`) và nhánh reset (`4 → 0`) (`0.006s`) | **ĐẠT** |
| `TC-13` | `NFR1` | `testTrailingBalanceStripped_AndTwentySamplesUnder500ms`: cắt đuôi `So du:`/`SD:` trên thông báo VCB & MB Bank và đo thời gian lọc toàn bộ 20 mẫu | Đúng `42.000đ` & `65.000đ`, tổng thời gian 20 mẫu `< 500 ms` (`0.011s`) | **ĐẠT** |
| `TC-14` | `NFR3` | `testFormatDigitsWithDots`: định dạng số tiền có dấu chấm phân cách nghìn khi nhập liệu (`VndMoneyField`) | `""`, `"0"`, `"500"`, `"1.500"`, `"1.500.000"`, `"100.000.000"` (`0.001s`) | **ĐẠT** |
| `TC-15` | `FR3`, `FR4` | `testPostIncomeNotification_AndDepletedPoolSafety`: thông báo sau giao dịch thu nhập `+500.000đ` và trạng thái an toàn khi chi cố định >= trợ cấp (cạn quỹ) | Hiện `Đã cộng +500.000đ` & `Pin ngày còn`; khi cạn quỹ trả `0đ`, `0%`, qua ngày không crash (`0.007s`) | **ĐẠT** |

> *Nguồn số liệu:* Trích nguyên văn từ báo cáo JUnit XML (`SafeSpendAndroid/app/build/test-results/testDebugUnitTest/TEST-com.tdcn.luongngay.BudgetAndParserTest.xml`).

### 5.2 Kế hoạch & Khung ghi nhận Kiểm thử thực địa trên điện thoại Android thật

> **Lưu ý:** Theo quy định liêm chính học thuật (Mục 5 yêu cầu đồ án), các ô kết quả đo thực tế trên điện thoại thật dưới đây **không được sinh tự động bằng AI** — nhóm tự cài [`releases/SafeSpend.apk`](releases/SafeSpend.apk), thực hiện thao tác và điền số đo/ảnh chụp thật trước khi nộp báo cáo.

| Hạng mục đo thực địa | Thiết bị & Quy trình thực hiện | Tiêu chí đạt (từ Spec) | Kết quả đo thực tế (Nhóm tự điền) |
| :--- | :--- | :--- | :--- |
| **Độ trễ hiện thẻ nhắc (`FR3`, `NFR2`)** | Cấp đủ 5 quyền → mở tab **Cài đặt** → bấm **`Thử hiện thẻ nhắc ngay`** (app tự đo bằng `System.nanoTime()` và in dòng `ms` ngay dưới nút) | Hiển thị rõ thẻ nhắc ở mép trên không che QR, độ trễ `< 1.500 ms` | `[Nhóm tự đo thực tế trên điện thoại và điền số liệu ms + ảnh chụp]` |
| **Độ trễ cập nhật Home Widget (`FR2`, `NFR3`)** | Ghim **Pin Tài Chính (SafeSpend)** ra màn hình chính → bấm **`Thử hiện thẻ nhắc ngay`** hoặc thêm giao dịch thủ công | Cập nhật đúng số tiền & màu Pin, độ trễ `< 2.000 ms` | `[Nhóm tự đo thực tế trên điện thoại và điền số liệu ms + ảnh chụp]` |
| **Tự kích hoạt khi mở App ngân hàng thật (`FR3`)** | Bật `Khoảng dừng nhận thức`, mở luân phiên MB Bank / VCB / MoMo / VietinBank iPay, thử nút `[Chỉ xem số dư (10p)]` | Hiện banner/heads-up đúng app, tạm im lặng 10 phút khi bấm Cooldown | `[Nhóm tự thử nghiệm thực tế và ghi nhận Đạt / Chưa đạt + dòng máy]` |
| **Tiêu thụ pin chạy nền 24h (`NFR4`)** | Để app chạy nền bình thường trong 24 giờ trên điện thoại thật, kiểm tra mục *Pin / Sử dụng pin theo ứng dụng* | Không gây tụt pin bất thường | `[Nhóm tự theo dõi 24h và điền % pin thực tế]` |

### 5.3 Vòng lặp `DO – CHECK – REVISE` thực tế khi phát triển

1. **Vòng lặp 1 (Khối 1 — Sửa lỗi Regex đơn vị `đ` tiếng Việt):**
   - **CHECK:** Khi chạy bộ kiểm thử 20 mẫu, mẫu MoMo `"Thanh toán thành công -45.000đ tại Highlands Coffee Bách Khoa."` bị loại nhầm vì `\b` sau `đ` không nhận ranh giới từ với ký tự Unicode tiếng Việt trong Java Regex mặc định.
   - **REVISE:** Thay `\b` bằng lookahead Unicode `(?![\p{L}\p{N}])` trong `NotificationParser.kt`, sau đó mở rộng nhận cả `VND`/`VNĐ`/`Đ` viết hoa, từ đệm và câu quảng cáo ở đuôi thông báo (`TC-1`, `TC-2` đều ĐẠT).
2. **Vòng lặp 2 (Khối 2 — Tương thích Widget trên Android 9–11):**
   - **CHECK:** Dự án đặt `minSdk = 28` (Android 9.0), nhưng `RemoteViews.setColorStateList(...)` trong `FinancialBatteryWidgetProvider.kt` chỉ có từ Android 12 (API 31), dễ gây lỗi `NoSuchMethodError` trên Android 9–11.
   - **REVISE:** Bọc lời gọi `setColorStateList` trong kiểm tra `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)` để Widget chạy ổn định trên toàn dải Android 9.0+.
3. **Vòng lặp 3 (Đóng gói — Tối ưu dung lượng APK bằng R8 & Giữ cấu trúc Enum JSON):**
   - **CHECK:** Bản APK debug ban đầu nặng `57.3 MB` (`57.347.421` bytes) và việc bật R8 minify có rủi ro làm rối tên `enum` khiến đọc `SharedPreferences` bị lỗi.
   - **REVISE:** Bật `isMinifyEnabled = true`, `isShrinkResources = true` trong `app/build.gradle.kts`, thêm rule `-keep` cho `com.tdcn.luongngay.model.**` trong `proguard-rules.pro` và hỗ trợ ký release keystore. Dung lượng APK được giảm hơn **96%** so với bản debug.
4. **Vòng lặp 4 (Thử nghiệm thực địa trên điện thoại Android/vivo — Icon, Luồng quyền & Khoảng dừng nhận thức ngoài app):**
   - **CHECK:** Khi cài trực tiếp lên điện thoại vivo: (1) icon cũ hình khiên có dấu `!` dễ bị hiểu nhầm cảnh báo bảo mật; (2) *Khoảng dừng nhận thức* không tự bật lại khi chuyển sang app ngân hàng thật; (3) luồng Onboarding để nhập ngân sách trước cấp quyền và danh sách ngân hàng chưa đúng 6 app phổ biến.
   - **REVISE:** Đổi sang Adaptive Icon ví + pin tài chính (`ic_launcher_foreground/background.xml`), sửa `BankAppMonitorService` reset `activeForegroundPackage` khi chuyển app với chu kỳ `1.000 ms`, nâng kênh `cognitive_pause_channel_v2` kèm `FloatingPauseBanner` (`SYSTEM_ALERT_WINDOW`), tách Onboarding **2 bước (Cấp 5 quyền → Thiết lập mức chi tiêu)**, chuyển tab **Cài đặt** sang ngoài cùng bên phải và chuẩn hóa 6 app (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`).
5. **Vòng lặp 5 (Cải tiến lõi phiên bản `2.3-TDCN` — Trải nghiệm nhập liệu, Chu kỳ thực tế & Phản hồi sau giao dịch):**
   - **CHECK:** Phiên bản cũ cố định chu kỳ từ ngày `1`, tách rườm rà 3 ô chi cố định, thiếu nơi xem lại giao dịch/ghi chi tiền mặt, chưa báo lại số dư sau khi nhận thông báo ngân hàng và chưa xử lý tiền dư/dư nợ khi sang kỳ mới.
   - **REVISE:** Bổ sung `VndMoneyField` tự thêm dấu chấm nghìn, gộp 1 ô chi phí cố định, cho phép chọn ngày nạp ngân sách (`budgetRefillDay`) & nhập số tiền đã chi khi bắt đầu giữa tháng, tự động cộng thu nhập vào quỹ kỳ hiện tại, thêm thông báo cập nhật sau giao dịch (`safespend_tx_update_v1`), thêm tab **Lịch sử** hỗ trợ ghi tay tiền mặt và tự động chuyển tiền dư / cảnh báo dư nợ sang chu kỳ mới.
6. **Vòng lặp 6 (Chuẩn hóa theo Rubric 4.2 — Gỡ bỏ khóa tính năng & bổ sung đo trễ thực tế):**
   - **CHECK:** Sau khi rà soát theo đặc tả môn học (`0đ`, không mô hình thu phí), phát hiện bản ported trước đó còn khóa các tính năng cốt lõi của **FR2** (Burn-rate, Home Widget, trích tiết kiệm `10%`, Hũ mục tiêu, Xuất CSV) sau 3 bậc khóa và còn 2 bài test kiểm tra phân quyền gói không gắn với yêu cầu `FR1–FR4`.
   - **REVISE:** Gỡ bỏ hoàn toàn tab khóa tính năng và cơ chế phân bậc trả phí trên cả ứng dụng Android lẫn `prototype-preview.html` (mở sẵn **100% tính năng miễn phí**, tinh gọn thanh điều hướng còn **3 tab: `Tổng quan` | `Lịch sử` | `Cài đặt`**); bổ sung bộ đếm `System.nanoTime()` in trực tiếp độ trễ `ms` (Thẻ nhắc & Widget) dưới nút **`Thử hiện thẻ nhắc ngay`** trong tab **Cài đặt**; thay 2 bài test ngoài đặc tả bằng `TC-13` (`NFR1` cắt `So du:`/`SD:` & `< 500 ms`) và `TC-15` (`FR3`/`FR4` thông báo sau thu nhập & cạn quỹ an toàn), giữ **15/15 test ĐẠT**.
7. **Vòng lặp 7 (Phản hồi kiểm thử `prototype-preview.html` — Cơ chế cứu chuỗi Streak 2 ngày & Hiện Streak trên Widget):**
   - **CHECK:** Khi thử chi vượt trong ngày trên `prototype-preview.html`, chuỗi Streak không đổi ngay mà cũng không có cảnh báo nguy cơ mất chuỗi; mặt khác quy tắc cũ reset thẳng về `0` sau 1 ngày vượt quá khắt khe khi sinh viên có việc gấp, và Widget màn hình chính chưa hiển thị Streak để tạo động lực chi tiêu an toàn.
   - **REVISE:** Thêm `consecutiveOverspendDays` và `MAX_STREAK_GRACE_DAYS = 2` đồng bộ 1:1 giữa Android và `prototype-preview.html`: cho phép đóng băng chuỗi tối đa **2 ngày vượt liên tiếp** (hiển thị hộp cảnh báo **`Còn 2 / 1 ngày để cứu chuỗi`** / **`Hạn chót hôm nay!`** trong app, cứu thành công nếu ngày 3 an toàn, đặt lại về `0` khi vượt quá 2 ngày); đồng thời thêm dòng **`🔥 Streak`** lên `widget_financial_battery.xml` & `FinancialBatteryWidgetProvider.kt` (cùng khung Widget trên prototype). Mở rộng `TC-12` kiểm chứng đủ 2 nhánh cứu chuỗi & reset, kết quả **15/15 test ĐẠT (`0.179s`)**, APK [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.309.416` bytes ≈ `2.20 MB`).

### 5.4 Hạn chế còn tồn tại & Hướng cải tiến tiếp theo
1. **Phụ thuộc chính sách nền của từng hãng Android:** Trên các dòng máy tùy biến sâu (vivo, Xiaomi, OPPO), nếu người dùng bỏ qua quyền *Không tối ưu hóa pin* hoặc *Cho phép cài đặt bị hạn chế* (Android 13–15), dịch vụ nền có thể bị tắt sau thời gian dài. *Hướng cải tiến:* bổ sung hướng dẫn minh họa theo từng hãng máy ngay trong tab **Cài đặt**.
2. **Định dạng thông báo ngân hàng có thể thay đổi:** Khi ngân hàng cập nhật mẫu câu thông báo mới, bộ Regex cục bộ cần được bổ sung mẫu tương ứng. *Hướng cải tiến:* mở rộng bộ mẫu kiểm thử định kỳ cho các biến thể thông báo mới.
3. **Chỉ hỗ trợ nền tảng Android & chưa đồng bộ đa thiết bị:** Dữ liệu lưu cục bộ bằng `SharedPreferences` JSON tối ưu cho quyền riêng tư nhưng chưa tự chuyển dữ liệu khi đổi sang điện thoại mới (mới hỗ trợ xuất CSV). *Hướng cải tiến:* bổ sung nhập/xuất tệp sao lưu JSON cục bộ có mã hóa.
4. **Giao dịch tiền mặt không tự động nhận diện:** Do tiền mặt không phát sinh thông báo hệ thống trên điện thoại như 6 app ngân hàng/ví, SafeSpend không thể tự bắt biến động tiền mặt; hiện hệ thống xử lý bổ sung qua nút **`+ Ghi thu / chi`** thủ công ở tab **Lịch sử** (vẫn tự động cộng/trừ vào Pin ngày & Burn-rate). *Hướng cải tiến:* bổ sung nhập nhanh bằng giọng nói hoặc phím tắt ngoài màn hình chính.

---

## 6. Cài đặt `SafeSpend.apk`, Cấu trúc Mã nguồn & Demo tại lớp (Mục 3.6)

### 6.1 Hướng dẫn cài đặt & Cấp 5 quyền trên điện thoại Android thật (Android 9.0+)

1. Tải file [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.20 MB`) về điện thoại Android, mở tệp và chọn **Cài đặt ứng dụng không xác định** (nếu máy hỏi xác nhận từ trình duyệt/Quản lý tệp).
2. Mở app **SafeSpend**: ở **Bước 1 của Onboarding**, cấp **5 quyền hệ thống** rồi chuyển sang **Bước 2** để nhập ngân sách, chi cố định, ngày nạp ngân sách & số tiền đã tiêu trước đó nếu bắt đầu giữa tháng (luôn có thể mở tab **Cài đặt** bên phải ngoài cùng để chỉnh lại):
   - **Quyền 1 — Thông báo nổi / Banner trên app khác (`SYSTEM_ALERT_WINDOW`):** Bật *Hiển thị trên các ứng dụng khác* để thẻ *Khoảng dừng nhận thức* nổi gọn ở mép trên khi mở app ngân hàng.
   - **Quyền 2 — Đọc thông báo (`NotificationListenerService`):** Chọn *SafeSpend - Đọc biến động số dư cục bộ* → Bật cho phép. (Trên Android 13–15, nếu nút bị mờ *Cài đặt bị hạn chế*, vào *Cài đặt → Ứng dụng → SafeSpend → dấu `⋮` góc trên phải → Cho phép cài đặt bị hạn chế*).
   - **Quyền 3 — Truy cập dữ liệu sử dụng (`UsageStatsManager`):** Chọn *SafeSpend* → Cho phép theo dõi khi người dùng mở ứng dụng ngân hàng/ví.
   - **Quyền 4 — Gửi thông báo & Heads-up (`POST_NOTIFICATIONS` + kênh `cognitive_pause_channel_v2`, `safespend_tx_update_v1`):** Bấm *Cho phép* và đảm bảo mức ưu tiên hiển thị nổi.
   - **Quyền 5 — Không tối ưu pin (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`):** Chọn *Cho phép* để dịch vụ nền không bị hãng máy tắt ngầm.
3. **Ghim Widget "Pin Tài Chính" ra màn hình chính:** Nhấn giữ khoảng trống trên màn hình chính Android → chọn **Widget (Tiện ích)** → tìm **Pin Tài Chính (SafeSpend)** và kéo ra màn hình chính.

### 6.2 Cấu trúc thư mục chính

- [`releases/SafeSpend.apk`](releases/SafeSpend.apk) — File cài đặt Android hoàn chỉnh (`2.20 MB`, ký release keystore, cài đặt trực tiếp trên Android 9.0+).
- `SafeSpendAndroid/` — Dự án Android gốc (**Kotlin + Jetpack Compose + Material 3**, `applicationId = com.tdcn.luongngay`, `versionName = 2.3-TDCN`, `minSdk = 28`, `targetSdk = 35`).
  - `domain/NotificationParser.kt` — Bộ lọc nhiễu & Regex trích xuất giao dịch cho 6 ngân hàng/ví (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`).
  - `domain/BudgetCalculator.kt` — Công thức định mức ngày theo ngày nạp ngân sách, trích `10%` & hũ mục tiêu, ngưỡng Pin tài chính, Burn-rate, tái cân bằng `00:00`, chuyển dư / dư nợ & thông điệp phản hồi.
  - `data/BudgetRepository.kt` — Lưu trữ cục bộ (`SharedPreferences` JSON `safespend_tdcn_prefs`), lịch sử giao dịch, Cooldown 10 phút & xuất báo cáo CSV.
  - `service/BankNotificationListenerService.kt` — Lắng nghe thông báo biến động số dư cục bộ và kích hoạt thông báo cập nhật sau giao dịch.
  - `service/BankAppMonitorService.kt`, `notification/CognitivePauseNotifier.kt`, `notification/FloatingPauseBanner.kt` & `receiver/PauseActionReceiver.kt` — Theo dõi mở app ngân hàng (`1.000 ms`) và đẩy Heads-up / banner nổi gọn ở mép trên kèm 2 nút `[Giữ lại tiền]`, `[Chỉ xem số dư (10p)]`.
  - `widget/FinancialBatteryWidgetProvider.kt` — Home Screen Widget Pin tài chính (luôn mở sẵn trực tiếp).
  - `worker/MidnightRecalibrationWorker.kt` — Tự động cân bằng lúc `00:05` hằng ngày.
  - `ui/components/VndMoneyField.kt` — Ô nhập số tiền tự động thêm dấu chấm phân cách nghìn.
  - `ui/screens/` — `OnboardingScreen.kt` (2 bước), `HomeDashboardScreen.kt` (tab `Tổng quan`: Pin ngày, Burn-rate, Hũ tiết kiệm mục tiêu), `HistoryScreen.kt` (tab `Lịch sử`: ghi tay tiền mặt, Xuất CSV), `SettingsScreen.kt` (tab `Cài đặt`: 5 quyền, trạng thái dịch vụ, nút test kèm đo độ trễ `ms`, reset).
  - `app/src/test/java/com/tdcn/luongngay/BudgetAndParserTest.kt` — Bộ 15 Unit Test tự động (`TC-1`..`TC-15`).
- [`prototype-preview.html`](prototype-preview.html) — Bản Prototype tương tác **3 tab** trên trình duyệt khớp với giao diện Android, tích hợp bảng điều khiển mô phỏng demo (`+ Nhận tiền`, `− Chi tiền`, `Mở app Bank (QR)`, `Chi vượt 150%`, `Qua ngày mới`, `Qua tháng mới`, `+30 ngày`, `Reset`).

### 6.3 Hướng dẫn Build `.APK` từ mã nguồn trên Android Studio

1. Mở **Android Studio** → **File → Open** → chọn thư mục `SafeSpendAndroid`.
2. Đợi Gradle Sync hoàn tất (dùng JDK 21 / Android SDK `compileSdk = 35`).
3. Nhấn **Run ▶** để cài lên thiết bị/Emulator Android 9.0+, hoặc chạy `.\gradlew.bat clean testDebugUnitTest assembleRelease` để kiểm thử và xuất bản R8 rút gọn.

### 6.4 Kịch bản Demo tại lớp (3–5 phút)

Kết hợp trình chiếu [`prototype-preview.html`](prototype-preview.html) (bảng mô phỏng bên phải) và điện thoại Android thật đã cài `SafeSpend.apk`:
1. **Bước 1 (`FR1` — Thiết lập & Dòng tiền tự động):** Trình bày Onboarding 2 bước trên app thật (cấp 5 quyền → nhập ngân sách có dấu chấm, chi cố định, ngày nạp ngân sách, bật trích `10%` tiết kiệm); trên `prototype-preview.html` bấm **`+ Nhận tiền`** để minh họa thu nhập tự cộng vào quỹ kỳ hiện tại và ghi vào tab **Lịch sử** (kèm nút ghi tay tiền mặt và xuất CSV).
2. **Bước 2 (`FR3` — Khoảng dừng nhận thức):** Mở app ngân hàng thật trên điện thoại (hoặc bấm **`Thử hiện thẻ nhắc ngay`** trong tab **Cài đặt** để xem ngay dòng đo `ms` thực tế / **`Mở app Bank (QR)`** trên prototype) → chỉ lên thanh **Heads-up Notification / Banner nổi** ở mép trên không che vùng QR cùng 2 nút `[Giữ lại tiền]` và `[Chỉ xem số dư (10p)]`.
3. **Bước 3 (`FR2` — Pin tài chính, Widget & Burn-rate):** Bấm **`− Chi tiền`** trên prototype (hoặc phát sinh giao dịch thật) → chỉ rõ thông báo cập nhật số dư sau giao dịch, Home Screen Widget cập nhật trực tiếp, thanh Pin chuyển màu Xanh → Vàng → Cam và biểu đồ Burn-rate.
4. **Bước 4 (`FR4` & `Verification`):** Bấm **`Chi vượt 150%`** → **`Qua ngày mới (00:00)`** → **`Qua tháng mới (Refill)`** để minh họa cơ chế san đều không phán xét (`>= 10.000đ/ngày`) và chuyển tiền dư / cảnh báo dư nợ sang chu kỳ mới; chốt bằng bảng kết quả **15/15 Unit Test ĐẠT (`0.168s`)**.

---

## 7. Phụ lục Khai báo sử dụng AI & Phần nhóm tự bổ sung (Mục 5)

### 7.1 Bảng khai báo sử dụng AI
| Công cụ AI | Pha / Bước EDP | Mục đích sử dụng | AI đã tạo gì & Nhóm đã sửa/bỏ gì | Cách nhóm kiểm chứng |
| :--- | :--- | :--- | :--- | :--- |
| Trợ lý lập trình AI (Antigravity / Gemini / Claude) | Thiết kế & Phát triển (`EDP Bước 4, 6`) | Sinh khung ứng dụng Android Kotlin + Jetpack Compose, đồng bộ các cải tiến lõi `2.3-TDCN`, gỡ bỏ cơ chế khóa tính năng ngoài đặc tả, bổ sung đo độ trễ `System.nanoTime()` và cấu hình Gradle R8. | AI tạo khung mã nguồn và thực hiện chỉnh sửa cục bộ theo các quyết định thiết kế của nhóm; nhóm trực tiếp duyệt bỏ toàn bộ tab/gói trả phí, chọn 6 ngân hàng phổ biến và kiểm thử thực tế trên thiết bị thật. | Chạy `.\gradlew.bat clean testDebugUnitTest assembleRelease --offline`: **15/15 test ĐẠT (`0.168s`)**, đóng gói `releases/SafeSpend.apk` (`2.309.416` bytes ≈ `2.20 MB`). |
| Trợ lý lập trình AI (Antigravity / Gemini / Claude) | Kiểm thử & Tài liệu hóa (`EDP Bước 7`) | Soạn khung `README.md` theo Rubric 4.2, sơ đồ khối & 2 lưu đồ Mermaid, cập nhật `prototype-preview.html` 3 tab và khung bảng kiểm thử thực địa. | AI soạn cấu trúc kỹ thuật, lưu đồ và để trống toàn bộ ô đo thực địa/bằng chứng người dùng thật; nhóm trực tiếp đối chiếu từng tham số trong mã nguồn và tự đo trên điện thoại thật. | Đối chiếu trực tiếp từng dòng code trong `BudgetCalculator.kt`, `NotificationParser.kt`, `BankAppMonitorService.kt` và báo cáo XML `TEST-com.tdcn.luongngay.BudgetAndParserTest.xml`. |

### 7.2 Bằng chứng người dùng thật & Kết quả kiểm thử thực địa (Nhóm tự bổ sung)

### 7.3 Bảng đóng góp thực tế của các thành viên (Nhóm tự bổ sung)
