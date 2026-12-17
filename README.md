# SafeSpend — Ứng dụng Hỗ trợ Quản lý Chi tiêu theo Ngày trên Android

> **Môn học:** Tư duy thiết kế & Thiết kế kỹ thuật (SEEE — Đại học Bách khoa Hà Nội, HK 26.1)  
> **Phiên bản:** `2.3-TDCN` (`applicationId = com.tdcn.luongngay`, kế thừa & chuẩn hóa từ nguyên mẫu *Lương Ngày*)  
> **Giai đoạn:** DESIGN — Quy trình thiết kế kỹ thuật (EDP Bước 1–7: *Determine needs → Test*)  
> **Bản cài đặt nhanh (Android 9.0+):** [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.23 MB`, đã tối ưu R8 & ký chữ ký phát hành cài đặt trực tiếp)  
> **Hồ sơ bàn giao Kỹ thuật & Kiểm thử (Thành):** [`docs/THANH_DELIVERABLES.md`](docs/THANH_DELIVERABLES.md)

---

## 1. Mạch thiết kế xuyên suốt (DEFINE → DESIGN)

1. **Từ pha DEFINE (Báo cáo giữa kỳ):** Tân sinh viên sống tự lập nhận trợ cấp theo chu kỳ tháng thường gặp "ảo tưởng dư dả đầu kỳ", thao tác chuyển khoản / quét mã QR không gây cảm giác xót tiền và ngại ghi chép thủ công → dẫn đến hụt tiền sinh hoạt vào tuần cuối kỳ.
2. **Concept đã chọn:** Ứng dụng Android xử lý **100% cục bộ (Offline-first)** gồm 4 khối chức năng liên hoàn: đọc thông báo biến động số dư (kèm lịch sử & ghi tay tiền mặt) → trực quan hóa "Pin tài chính" theo ngày & Burn-rate theo ngày nạp ngân sách → tạo khoảng dừng nhận thức trước khi chuyển khoản/quét QR + thông báo cập nhật sau giao dịch → tự động cân bằng lúc `00:00`, chuyển tiền dư / cảnh báo dư nợ sang kỳ mới.

---

## 2. Đặc tả yêu cầu & Bảng truy vết (`UN → FR/NFR → TC`)

### 2.1 Yêu cầu chức năng (Functional Requirements — FR)
| Mã | Tên khối / Yêu cầu | Mô tả Đầu vào → Xử lý → Đầu ra |
| :--- | :--- | :--- |
| **FR1** | **Tự động nhận diện dòng tiền & Lịch sử giao dịch** (Khối 1) | Lọc thông báo từ 6 ngân hàng/ví phổ biến (loại bỏ OTP, quảng cáo, tin nhắn cá nhân) bằng Regex hỗ trợ `VND`/`VNĐ`/`Đ` viết hoa, từ đệm và đuôi quảng cáo; tiền thu nhập trong kỳ tự cộng vào quỹ kỳ hiện tại (`cycleExtraIncomeVnd`); hỗ trợ tab **Lịch sử** + ghi tay giao dịch tiền mặt và tách 1 khoản chi phí cố định đầu kỳ. |
| **FR2** | **Trực quan hóa "Pin tài chính", Chu kỳ nạp & Burn-rate** (Khối 2) | Tính `%` định mức ngày còn lại theo 3 ngưỡng màu (`> 50%` Xanh, `20–50%` Vàng, `< 20%` hoặc âm/dư nợ Cam/Đỏ dịu); hỗ trợ chọn ngày nạp ngân sách hằng tháng (`budgetRefillDay`, chu kỳ `31` ngày), nhập khoản đã chi trước đó khi bắt đầu giữa tháng, trích tiết kiệm `10%`/mục tiêu, hiển thị trên App và Home Screen Widget kèm thanh so sánh tốc độ chi tiêu (Burn-rate). |
| **FR3** | **Khoảng dừng nhận thức & Phản hồi sau giao dịch** (Khối 3) | Nhận diện thời điểm người dùng mở ứng dụng ngân hàng/ví; đẩy thông báo nổi ưu tiên cao (*Heads-up Notification* kênh `cognitive_pause_channel_v2` và `FloatingPauseBanner` ở mép trên khi có quyền Overlay — không che camera QR) hiển thị `%` pin & số tiền an toàn (hoặc cảnh báo vượt `100%` pin ngày / dư nợ tháng), kèm 2 nút: **`[Giữ lại tiền]`** và **`[Chỉ xem số dư (10p)]`** (Cooldown `10 phút`). Sau mỗi giao dịch gửi thông báo cập nhật số dư an toàn (`safespend_tx_update_v1`). |
| **FR4** | **Tự cân bằng lúc `00:00`, Chuyển kỳ & Chuỗi ngày an toàn** (Khối 4) | Khi chi vượt định mức ngày, không khóa ví hay trách móc; vào `00:05` ngày kế tiếp tự chia đều khoản vượt chi (`Delta`) cho các ngày còn lại, đảm bảo định mức ngày mới luôn `>= 10.000đ` khi quỹ còn dương; khi bước sang ngày nạp ngân sách mới tự động chuyển phần tiền dư (`carryOverVnd`) hoặc ghi nhận dư nợ chờ xử lý (`pendingDebtVnd`) kèm hộp xác nhận đầu kỳ và theo dõi chuỗi ngày an toàn (`safeStreakDays`). |

### 2.2 Yêu cầu phi chức năng (Non-Functional Requirements — NFR) & Bảng truy vết
| Nhu cầu người dùng (UN) | Yêu cầu (FR / NFR) | Chỉ tiêu đo lường trong Specification | Test Case kiểm chứng |
| :--- | :--- | :--- | :--- |
| **UN1:** Không muốn ghi chép tay & sợ lộ OTP/tin nhắn | **FR1**, **NFR1** (Độ chính xác lọc & Bảo mật cục bộ) | Nhận diện `10/10` giao dịch hợp lệ, chặn `10/10` tin nhiễu (OTP/quảng cáo/chat), xử lý biến thể `VND`/`Đ`/từ đệm, `100%` dữ liệu lưu cục bộ | `TC-1`, `TC-2`, `TC-3` |
| **UN2:** Biết ngay hôm nay còn tiêu được bao nhiêu, dùng được cả khi bắt đầu giữa tháng | **FR2**, **NFR3** (Hiển thị trực quan, dễ nhập liệu & tương thích) | Đúng 3 ngưỡng Pin (`>50%`, `20–50%`, `<20%`), tính đúng chu kỳ ngày nạp, khoản đã chi giữa tháng, định dạng nhập tiền có dấu chấm (`VndMoneyField`), tương thích Android 9.0+ (`minSdk = 28`) | `TC-4`, `TC-5`, `TC-6`, `TC-7`, `TC-14` |
| **UN3:** Được nhắc kịp thời lúc chuẩn bị chuyển khoản/quét QR và nhận phản hồi ngay sau khi giao dịch | **FR3**, **NFR2** (Độ trễ điểm chạm & không làm phiền) | Chu kỳ kiểm tra mở app `1.000 ms`, hiện thẻ nhắc (`Heads-up` / `FloatingPauseBanner`) kèm 2 nút `[Giữ lại tiền]` & `[Chỉ xem số dư (10p)]`, gửi thông báo sau giao dịch, cảnh báo đúng khi vượt `100%` pin ngày hoặc dư nợ tháng | `TC-8`, `TC-9` |
| **UN4:** Không bị áp lực tâm lý khi lỡ tiêu lố, giữ thói quen xuyên suốt các chu kỳ | **FR4**, **NFR4** (Tiêu thụ tài nguyên nền nhẹ & ổn định chu kỳ) | Định mức ngày mới `>= 10.000đ`, chuyển dư / gắn cờ dư nợ đúng ngày nạp mới, đếm chuỗi ngày an toàn; quét `UsageStatsManager` chỉ chạy khi màn hình bật (`isInteractive`) | `TC-10`, `TC-11`, `TC-12`, `TC-13`, `TC-15` |

---

## 3. Kiến trúc hệ thống — Sơ đồ khối & Tham số kỹ thuật

### 3.1 Sơ đồ khối hệ thống (4 khối xử lý & Luồng tín hiệu)

```mermaid
flowchart LR
    A["Thông báo 6 App Bank/Ví<br/>(BankNotificationListenerService)"] --> B["Khối 1: Bộ lọc Regex & Xử lý dòng tiền<br/>(NotificationParser + BudgetCalculator)"]
    U["Khai báo Ngân sách, Chi cố định,<br/>Ngày nạp & Ghi tay Tiền mặt"] --> B
    B --> DB[("Kho dữ liệu cục bộ<br/>SharedPreferences JSON")]
    B -->|"Thông báo sau giao dịch<br/>(safespend_tx_update_v1)"| N["Phản hồi số dư an toàn<br/>(CognitivePauseNotifier)"]
    DB --> C["Khối 2: Pin Tài Chính, Burn-rate & Lịch sử<br/>(HomeDashboard + History + AppWidget)"]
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
| Ngưỡng cảnh báo **Burn-rate** | `budgetSpentPct > timeElapsedPct + 5%` | `BudgetCalculator.kt` | Phát hiện sớm tốc độ tiêu vượt quá tiến độ thời gian của chu kỳ |
| Ngày nạp ngân sách (`budgetRefillDay`) & chu kỳ | Ngày `1` (`1–31`), `cycleLengthDays = 31` | `BudgetModels.kt` / `BudgetCalculator.kt` | Tính chính xác ngày đã trôi qua, số ngày còn lại và thời điểm reset chu kỳ |
| Tỷ lệ gợi ý tiết kiệm | `10%` quỹ chu kỳ | `BudgetCalculator.kt` | Gợi ý trích tự động `10%` từ tổng ngân sách chu kỳ (gồm trợ cấp + thu thêm + tiền dư) |
| `POLL_INTERVAL_MS` & Debounce cùng app | `1.000 ms` / `12.000 ms` | `BankAppMonitorService.kt` | Chu kỳ kiểm tra mở app ngân hàng (chỉ chạy khi màn hình bật) và chống bắn trùng |
| Cooldown `[Chỉ xem số dư (10p)]` | `10 phút` | `PauseActionReceiver.kt` / `BudgetRepository.kt` | Tạm tắt thẻ nhắc khi sinh viên chỉ mở app ngân hàng kiểm tra số dư |

---

## 4. Lựa chọn phương án kỹ thuật cho từng khối (EDP Bước 5)

| Khối | Phương án thay thế đã so sánh | Tiêu chí lựa chọn | Phương án chọn & Lý do |
| :--- | :--- | :--- | :--- |
| **Khối 1: Thu thập thu/chi** | PA1: `NotificationListenerService` cục bộ + ghi tay tiền mặt<br/>PA2: Đọc SMS biến động / Open Banking API | Hỗ trợ đa ngân hàng, chi phí `0đ`, bảo mật cục bộ | **Chọn PA1:** Nhiều ngân hàng cắt SMS với giao dịch nhỏ; Open Banking vướng pháp lý. PA1 bắt đủ 6 ngân hàng/ví phổ biến (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`), chặn OTP/tin rác cục bộ và bổ sung ghi tay cho chi tiền mặt. |
| **Khối 2: Lưu trữ & Trạng thái** | PA1: Lưu cục bộ trên thiết bị (`SharedPreferences` JSON)<br/>PA2: Đồng bộ Cloud Server | Quyền riêng tư tài chính, độ trễ thấp, hoạt động offline | **Chọn PA1:** Không cần tài khoản hay máy chủ ngoài, cập nhật ngay Home Widget và Lịch sử khi phát sinh giao dịch. |
| **Khối 3: Điểm chạm mở App Bank** | PA1: `UsageStatsManager` + Heads-up Notification / `FloatingPauseBanner`<br/>PA2: `AccessibilityService` + Popup toàn màn hình | Ít xâm lấn quyền riêng tư, không che khung quét mã QR | **Chọn PA1:** Giữ thông thoáng camera quét QR và cung cấp sẵn 2 nút ngữ cảnh `[Giữ lại tiền]`, `[Chỉ xem số dư (10p)]` ngay mép trên màn hình. |
| **Khối 4: Xử lý vượt định mức & Chuyển kỳ** | PA1: Chia đều `Delta` từ `00:00` hôm sau, chuyển dư / hỏi trừ dư nợ đầu kỳ mới<br/>PA2: Khóa giao dịch / cảnh báo đỏ gắt | Không gây phản kháng tâm lý, phản ánh đúng dòng tiền thực | **Chọn PA1:** Tôn trọng quyền tự chủ tài chính của sinh viên, tránh ảo giác "xóa sạch nợ" hoặc "mất tiền dư" khi bước sang kỳ mới. |

---

## 5. Kết quả kiểm thử Verification & Vòng lặp `DO–CHECK–REVISE`

### 5.1 Kết quả chạy Unit Test tự động (`BudgetAndParserTest.kt`)

Kết quả đo trực tiếp từ lệnh `.\gradlew.bat clean testDebugUnitTest assembleRelease --offline` (Gradle 9.6.0, JDK 21): **15/15 test case ĐẠT (0 lỗi, 0 bỏ qua, tổng thời gian chạy `0.17s`)**; build thành công bản cài đặt [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.342.052` bytes ≈ `2.23 MB`).

| Test Case | Mã yêu cầu | Hàm test & Nội dung kiểm chứng | Kết quả đo được | Đánh giá |
| :--- | :--- | :--- | :--- | :--- |
| `TC-1` | `FR1`, `NFR1` | `testTwentyNotificationSamples_100PercentAccuracy`: 20 mẫu (10 giao dịch thật 6 ngân hàng/ví + 10 tin OTP/quảng cáo/chat) | `10/10` giao dịch đúng, `10/10` chặn nhiễu (`0.098s`) | **ĐẠT** |
| `TC-2` | `FR1`, `NFR1` | `testVietnameseBankFormats_UppercaseVndAndFillerWordsAndTrailingPromo`: nhận `45.000Đ`, `-35.000 VNĐ` có từ đệm/quảng cáo đuôi và thu `120.000 VNĐ` | Đúng số tiền & loại `EXPENSE`/`INCOME` cả 3 mẫu (`0.002s`) | **ĐẠT** |
| `TC-3` | `FR1` | `testIncome_AutoAddsToCurrentCycleBudgetAndSavings`: cộng thu nhập `+1.000.000đ` vào ngân sách kỳ hiện tại | `cycleExtraIncomeVnd = 1.000.000đ`, `cycleBudget = 5.000.000đ`, gợi ý `10% = 500.000đ` (`0.004s`) | **ĐẠT** |
| `TC-4` | `FR2` | `testFinancialBatteryThresholds_SafeCautionOverLimit`: kiểm tra 3 ngưỡng Pin tại `0đ`, `55.000đ`, `80.000đ` trên định mức `90.000đ` | `SAFE` → `CAUTION` → `OVER_LIMIT` (`0.001s`) | **ĐẠT** |
| `TC-5` | `FR2` | `testMidMonthPriorSpent_DeductedForBurnRateAndDailyAllowance`: bắt đầu giữa tháng (ngày `16/31`) với khoản đã chi `1.500.000đ` | Quỹ còn `1.600.000đ`, định mức ngày `100.000đ`, `budgetSpentPercent = 48%` (`< 0.001s`) | **ĐẠT** |
| `TC-6` | `FR2` | `testTenPercentSavingsAndGoals_DeductedFromPoolAndBurnRate`: khấu trừ tiết kiệm `10%` và mục tiêu vào quỹ khả dụng, tính `savingsShortfallVnd` | Tính đúng quỹ khả dụng ở từng cấu hình & thiếu hụt `200.000đ` (`0.001s`) | **ĐẠT** |
| `TC-7` | `FR2` | `testRefillDayCycle31Days_ElapsedRemainingAndRefillReset`: tính ngày đã qua / còn lại theo `budgetRefillDay` (cùng tháng, vắt sang tháng sau) và reset đúng ngày nạp | `13/19` ngày, `12/20` ngày, reset chi về `0đ` đúng ngày `5` (`< 0.001s`) | **ĐẠT** |
| `TC-8` | `FR3` | `testOver100PercentDailyBattery_ShowsSavingsWarningInPauseAndPostTx`: thông điệp Khoảng dừng & thông báo sau giao dịch khi vượt `100%` pin ngày và khi an toàn | Hiển thị đúng cảnh báo vượt `100%` & phản hồi `Đã trừ -50.000đ` / `Pin ngày còn` (`0.01s`) | **ĐẠT** |
| `TC-9` | `FR3` | `testMonthlyDebt_PercentAbove100AndDebtMessage`: chi vượt `100%` quỹ sau chi cố định (`125%`, dư nợ `500.000đ`) | `budgetSpentPercent = 125%`, `monthlyDebtVnd = 500.000đ`, thông điệp báo dư nợ (`0.008s`) | **ĐẠT** |
| `TC-10` | `FR4` | `testOverspend150Percent_RolloverKeepsNextDayPositive`: chi vượt `150%` (`135.000đ / 90.000đ`) và qua ngày `00:00` | `Delta = 45.000đ`, `perDayAdjustment > 0`, định mức ngày mới `>= 10.000đ` (`< 0.001s`) | **ĐẠT** |
| `TC-11` | `FR4` | `testRefill_CarriesLeftoverAndFlagsDebt`: chuyển chu kỳ mới mang tiền dư `900.000đ` (Case A) hoặc gắn cờ dư nợ `500.000đ` (Case B) và bật nhắc xác nhận đầu kỳ | Đúng `carryOverVnd = 900.000đ`, `pendingDebtVnd = 500.000đ`, `needsRefillConfirmPrompt = true` (`0.023s`) | **ĐẠT** |
| `TC-12` | `FR4` | `testSafeStreak_IncrementsOnSafeDayAndResetsOnOverspend`: đếm chuỗi ngày chi tiêu an toàn tăng khi an toàn và về `0` khi vượt mức | Streak `3 → 4 → 0` (`< 0.001s`) | **ĐẠT** |
| `TC-13` | `FR4` | `testStreak30_AutoActivatesPlusTrial7DaysThenResets`: kiểm tra trạng thái mở tính năng tạm `7` ngày khi đạt chuỗi `30` ngày và tự đặt lại sau `7` ngày | Đạt `30` ngày → kích hoạt `7` ngày → về `0` sau 7 lần qua ngày (`0.001s`) | **ĐẠT** |
| `TC-14` | `NFR3` | `testFormatDigitsWithDots`: định dạng số tiền có dấu chấm phân cách nghìn khi người dùng nhập liệu (`VndMoneyField`) | `""`, `"0"`, `"500"`, `"1.500"`, `"1.500.000"`, `"100.000.000"` (`0.001s`) | **ĐẠT** |
| `TC-15` | `NFR` | `testSubscriptionTierPermissions_FreePlusPro`: kiểm tra cờ phân quyền tính năng trong cấu trúc `SubscriptionTier` | Khớp đúng các cờ `hasPlusFeatures` / `hasProFeatures` (`0.001s`) | **ĐẠT** |

> *Ghi chú trung thực số liệu:* Toàn bộ 15 kết quả trong bảng trên được trích nguyên văn từ báo cáo JUnit XML (`SafeSpendAndroid/app/build/test-results/testDebugUnitTest/TEST-com.tdcn.luongngay.BudgetAndParserTest.xml`). Độ trễ kích hoạt ngoài app và mức tiêu thụ pin 24h cần đo trực tiếp trên điện thoại Android thật sau khi cài `releases/SafeSpend.apk`.

### 5.2 Vòng lặp `DO – CHECK – REVISE` thực tế khi phát triển

1. **Vòng lặp 1 (Khối 1 — Sửa lỗi Regex đơn vị `đ` tiếng Việt):**
   - **CHECK:** Khi chạy bộ kiểm thử 20 mẫu, mẫu MoMo `"Thanh toán thành công -45.000đ tại Highlands Coffee Bách Khoa."` bị loại nhầm vì `\b` sau `đ` không nhận ranh giới từ với ký tự Unicode tiếng Việt trong Java Regex mặc định.
   - **REVISE:** Thay `\b` bằng lookahead Unicode `(?![\p{L}\p{N}])` trong `NotificationParser.kt`, sau đó mở rộng nhận cả `VND`/`VNĐ`/`Đ` viết hoa, từ đệm và câu quảng cáo ở đuôi thông báo (`TC-1`, `TC-2` đều ĐẠT).
2. **Vòng lặp 2 (Khối 2 — Tương thích Widget trên Android 9–11):**
   - **CHECK:** Dự án đặt `minSdk = 28` (Android 9.0), nhưng `RemoteViews.setColorStateList(...)` trong `FinancialBatteryWidgetProvider.kt` chỉ có từ Android 12 (API 31), dễ gây lỗi `NoSuchMethodError` trên Android 9–11.
   - **REVISE:** Bọc lời gọi `setColorStateList` trong kiểm tra `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)` để Widget chạy ổn định trên toàn dải Android 9.0+.
3. **Vòng lặp 3 (Đóng gói — Tối ưu dung lượng APK bằng R8 & Giữ cấu trúc Enum JSON):**
   - **CHECK:** Bản APK debug ban đầu nặng `57.3 MB` (`57.347.421` bytes) và việc bật R8 minify có rủi ro làm rối tên `enum` khiến đọc `SharedPreferences` bị lỗi.
   - **REVISE:** Bật `isMinifyEnabled = true`, `isShrinkResources = true` trong `app/build.gradle.kts`, thêm rule `-keep` cho `com.tdcn.luongngay.model.**` trong `proguard-rules.pro` và hỗ trợ ký release keystore. Dung lượng [`releases/SafeSpend.apk`](releases/SafeSpend.apk) đạt **`2.23 MB` (`2.342.052` bytes)**, nhỏ hơn **96%** so với bản debug.
4. **Vòng lặp 4 (Thử nghiệm thực địa trên điện thoại Android/vivo — Icon, Luồng quyền & Khoảng dừng nhận thức ngoài app):**
   - **CHECK:** Khi cài trực tiếp lên điện thoại vivo: (1) icon cũ hình khiên có dấu `!` dễ bị hiểu nhầm cảnh báo bảo mật; (2) *Khoảng dừng nhận thức* không tự bật lại khi chuyển sang app ngân hàng thật; (3) luồng Onboarding để nhập ngân sách trước cấp quyền và danh sách ngân hàng chưa đúng 6 app phổ biến.
   - **REVISE:** Đổi sang Adaptive Icon ví + pin tài chính (`ic_launcher_foreground/background.xml`), sửa `BankAppMonitorService` reset `activeForegroundPackage` khi chuyển app với chu kỳ `1.000 ms`, nâng kênh `cognitive_pause_channel_v2` kèm `FloatingPauseBanner` (`SYSTEM_ALERT_WINDOW`), tách Onboarding **2 bước (Cấp 5 quyền → Thiết lập mức chi tiêu)**, chuyển tab **Cài đặt** sang ngoài cùng bên phải và chuẩn hóa 6 app (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`).
5. **Vòng lặp 5 (Cải tiến lõi phiên bản `2.3-TDCN` — Trải nghiệm nhập liệu, Chu kỳ thực tế & Phản hồi sau giao dịch):**
   - **CHECK:** Phiên bản cũ cố định chu kỳ từ ngày `1`, tách rườm rà 3 ô chi cố định, thiếu nơi xem lại giao dịch/ghi chi tiền mặt, chưa báo lại số dư sau khi nhận thông báo ngân hàng và chưa xử lý tiền dư/dư nợ khi sang kỳ mới.
   - **REVISE:** Bổ sung `VndMoneyField` tự thêm dấu chấm nghìn, gộp 1 ô chi phí cố định, cho phép chọn ngày nạp ngân sách (`budgetRefillDay`) & nhập số tiền đã chi khi bắt đầu giữa tháng, tự động cộng thu nhập vào quỹ kỳ hiện tại, thêm thông báo cập nhật sau giao dịch (`safespend_tx_update_v1`), thêm tab **Lịch sử** hỗ trợ ghi tay tiền mặt và tự động chuyển tiền dư / cảnh báo dư nợ sang chu kỳ mới; mở rộng bộ Unit Test từ 6 lên **15/15 test case ĐẠT**.

---

## 6. Cài đặt `SafeSpend.apk`, Cấu trúc Mã nguồn & Demo tại lớp

### 6.1 Hướng dẫn cài đặt & Cấp 5 quyền trên điện thoại Android thật (Android 9.0+)

1. Tải file [`releases/SafeSpend.apk`](releases/SafeSpend.apk) (`2.23 MB`) về điện thoại Android, mở tệp và chọn **Cài đặt ứng dụng không xác định** (nếu máy hỏi xác nhận từ trình duyệt/Quản lý tệp).
2. Mở app **SafeSpend**: ở **Bước 1 của Onboarding**, cấp **5 quyền hệ thống** rồi chuyển sang **Bước 2** để nhập ngân sách, chi cố định, ngày nạp ngân sách & số tiền đã tiêu trước đó nếu bắt đầu giữa tháng (luôn có thể mở tab **Cài đặt** bên phải ngoài cùng để chỉnh lại):
   - **Quyền 1 — Thông báo nổi / Banner trên app khác (`SYSTEM_ALERT_WINDOW`):** Bật *Hiển thị trên các ứng dụng khác* để thẻ *Khoảng dừng nhận thức* nổi gọn ở mép trên khi mở app ngân hàng.
   - **Quyền 2 — Đọc thông báo (`NotificationListenerService`):** Chọn *SafeSpend - Đọc biến động số dư cục bộ* → Bật cho phép. (Trên Android 13–15, nếu nút bị mờ *Cài đặt bị hạn chế*, vào *Cài đặt → Ứng dụng → SafeSpend → dấu `⋮` góc trên phải → Cho phép cài đặt bị hạn chế*).
   - **Quyền 3 — Truy cập dữ liệu sử dụng (`UsageStatsManager`):** Chọn *SafeSpend* → Cho phép theo dõi khi người dùng mở ứng dụng ngân hàng/ví.
   - **Quyền 4 — Gửi thông báo & Heads-up (`POST_NOTIFICATIONS` + kênh `cognitive_pause_channel_v2`, `safespend_tx_update_v1`):** Bấm *Cho phép* và đảm bảo mức ưu tiên hiển thị nổi.
   - **Quyền 5 — Không tối ưu pin (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`):** Chọn *Cho phép* để dịch vụ nền không bị hãng máy (vivo/Xiaomi/OPPO/Samsung) tắt ngầm.
3. **Ghim Widget "Pin Tài Chính" ra màn hình chính:** Nhấn giữ khoảng trống trên màn hình chính Android → chọn **Widget (Tiện ích)** → tìm **Pin Tài Chính (SafeSpend)** và kéo ra màn hình chính.

### 6.2 Cấu trúc thư mục chính

- [`releases/SafeSpend.apk`](releases/SafeSpend.apk) — File cài đặt Android hoàn chỉnh (`2.23 MB`, ký release keystore, cài đặt trực tiếp trên Android 9.0+).
- [`docs/THANH_DELIVERABLES.md`](docs/THANH_DELIVERABLES.md) — Bộ tài liệu bàn giao kỹ thuật & kiểm thử của Thành cho báo cáo & phụ lục cuối kỳ.
- `SafeSpendAndroid/` — Dự án Android gốc (**Kotlin + Jetpack Compose + Material 3**, `applicationId = com.tdcn.luongngay`, `versionName = 2.3-TDCN`, `minSdk = 28`, `targetSdk = 35`).
  - `domain/NotificationParser.kt` — Bộ lọc nhiễu & Regex trích xuất giao dịch cho 6 ngân hàng/ví (`Vietcombank`, `VietinBank iPay`, `BIDV`, `Techcombank`, `MB Bank`, `MoMo`).
  - `domain/BudgetCalculator.kt` — Công thức định mức ngày theo ngày nạp ngân sách, ngưỡng Pin tài chính, Burn-rate, tái cân bằng `00:00`, chuyển dư / dư nợ & thông điệp phản hồi.
  - `data/BudgetRepository.kt` — Lưu trữ cục bộ (`SharedPreferences` JSON `safespend_tdcn_prefs`), lịch sử giao dịch, Cooldown 10 phút & xuất báo cáo CSV.
  - `service/BankNotificationListenerService.kt` — Lắng nghe thông báo biến động số dư cục bộ và kích hoạt thông báo cập nhật sau giao dịch.
  - `service/BankAppMonitorService.kt`, `notification/CognitivePauseNotifier.kt`, `notification/FloatingPauseBanner.kt` & `receiver/PauseActionReceiver.kt` — Theo dõi mở app ngân hàng (`1.000 ms`) và đẩy Heads-up / banner nổi gọn ở mép trên kèm 2 nút `[Giữ lại tiền]`, `[Chỉ xem số dư (10p)]`.
  - `widget/FinancialBatteryWidgetProvider.kt` — Home Screen Widget Pin tài chính.
  - `worker/MidnightRecalibrationWorker.kt` — Tự động cân bằng lúc `00:05` hằng ngày.
  - `ui/components/VndMoneyField.kt` — Ô nhập số tiền tự động thêm dấu chấm phân cách nghìn.
  - `ui/screens/` — `OnboardingScreen.kt` (2 bước), `HomeDashboardScreen.kt` (tab `Tổng quan` / Pin ngày & Burn-rate), `HistoryScreen.kt` (tab `Lịch sử` & ghi tay tiền mặt), `UpgradeScreen.kt` (tab `Nâng cấp` — tab kế thừa từ bản phát triển song song, ngoài phạm vi đặc tả TDCN), `SettingsScreen.kt` (tab `Cài đặt` & trạng thái 5 quyền, nút thử thẻ nhắc, reset).
  - `app/src/test/java/com/tdcn/luongngay/BudgetAndParserTest.kt` — Bộ 15 Unit Test tự động (`TC-1`..`TC-15`).
- [`prototype-preview.html`](prototype-preview.html) — Bản Prototype tương tác trên trình duyệt khớp với giao diện Android, tích hợp bảng điều khiển mô phỏng demo (`+ Nhận tiền`, `− Chi tiền`, `Mở app Bank (QR)`, `Chi vượt 150%`, `Qua ngày mới`, `Qua tháng mới`, `+30 ngày`, `Reset`).

### 6.3 Hướng dẫn Build `.APK` từ mã nguồn trên Android Studio

1. Mở **Android Studio** → **File → Open** → chọn thư mục `SafeSpendAndroid`.
2. Đợi Gradle Sync hoàn tất (dùng JDK 21 / Android SDK `compileSdk = 35`).
3. Nhấn **Run ▶** để cài lên thiết bị/Emulator Android 9.0+, hoặc chạy `.\gradlew.bat testDebugUnitTest assembleRelease` để kiểm thử và xuất bản R8 rút gọn.

### 6.4 Kịch bản Demo tại lớp (3–5 phút)

Kết hợp trình chiếu [`prototype-preview.html`](prototype-preview.html) (bảng mô phỏng bên phải) và điện thoại Android thật đã cài `SafeSpend.apk`:
1. **Bước 1 (`FR1` — Thiết lập & Dòng tiền tự động):** Trình bày màn hình Onboarding 2 bước trên app thật (cấp 5 quyền → nhập ngân sách có dấu chấm, chi cố định, ngày nạp ngân sách); trên `prototype-preview.html` bấm **`+ Nhận tiền`** để minh họa thu nhập tự cộng vào quỹ kỳ hiện tại và ghi vào tab **Lịch sử** (kèm nút ghi tay tiền mặt).
2. **Bước 2 (`FR3` — Khoảng dừng nhận thức):** Mở app ngân hàng thật trên điện thoại (hoặc bấm **Thử hiện thẻ nhắc ngay** trong tab **Cài đặt** / **`Mở app Bank (QR)`** trên prototype) → chỉ lên thanh **Heads-up Notification / Banner nổi** ở mép trên không che vùng QR cùng 2 nút `[Giữ lại tiền]` và `[Chỉ xem số dư (10p)]`.
3. **Bước 3 (`FR2` — Pin tài chính & Phản hồi sau giao dịch):** Bấm **`− Chi tiền`** trên prototype (hoặc phát sinh giao dịch thật) → chỉ rõ thông báo cập nhật số dư sau giao dịch, thanh Pin chuyển màu Xanh → Vàng → Cam và biểu đồ Burn-rate so sánh tiến độ tiêu với tiến độ ngày.
4. **Bước 4 (`FR4` & `Verification`):** Bấm **`Chi vượt 150%`** → **`Qua ngày mới (00:00)`** → **`Qua tháng mới (Refill)`** để minh họa cơ chế san đều không phán xét (`>= 10.000đ/ngày`) và chuyển tiền dư / cảnh báo dư nợ sang chu kỳ mới; chốt bằng bảng kết quả **15/15 Unit Test ĐẠT (`0.17s`)**.
