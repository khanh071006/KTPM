# Thiết kế CSDL – khoản thu, thu phí, đóng góp, nhân khẩu

> Issue #2 · Người viết: Phương (Backend chính) · Phiên bản: v1.0 – 09/12/2026 · Trạng thái: **đã chốt (09/12)** – xem mục 6
>
> Dùng cho: code Sprint 1–2 (#7, #8, #9, #10, #12, #15, #17, #13, #14) và báo cáo bài 7.4.
> Tên bảng / cột / lớp dưới đây **giống hệt trong code** – ai vẽ UML, viết báo cáo, test thì dùng đúng tên này.

## 1. Ý tưởng chính

Template cũ coi mỗi hóa đơn (`bills`) là một bản ghi rời và tự tạo phí dịch vụ / phí quản lý **một lần** khi căn hộ có cư dân đầu tiên (phí quản lý gán cứng `7000L`). Đề bài cần:

1. **Khoản thu là một đối tượng riêng** (`fees`): "Phí dịch vụ", "Phí quản lý", "Quỹ vì người nghèo 2026"… Mỗi khoản thu có loại *bắt buộc / tự nguyện*, cách tính, đơn giá, kỳ thu, hạn nộp.
2. **Hóa đơn sinh hàng loạt từ khoản thu theo kỳ** (`bills` thêm `fee_id`, `billing_period`): 1 khoản thu × 1 kỳ × 1 căn hộ = đúng 1 hóa đơn (khóa UNIQUE chặn tạo trùng).
3. **Mỗi lần nộp tiền là một bản ghi** (`payments` – "Khoản tiền nộp"): lưu người nộp, ngày nộp, số tiền, người thu. Khoản bắt buộc thì gắn với đúng 1 hóa đơn (UNIQUE `bill_id` ⇒ không nộp 2 lần). Đóng góp tự nguyện thì **không có hóa đơn** (`bill_id = NULL`) ⇒ hộ không góp không bị tính là nợ.
4. **Đơn giá phí dịch vụ / phí quản lý** lấy từ chính 2 khoản thu hệ thống (`fees.system_fee = SERVICE / MANAGEMENT`), sửa qua màn hình cấu hình, có kiểm tra khoảng giá. Bỏ hoàn toàn số `7000L` trong code.

"Hộ" trong phần mềm = **căn hộ** (`apartments`, khóa tự nhiên `apartment_number`, ví dụ `A0001`).

## 2. Sơ đồ ER (mức khái niệm + logic)

```mermaid
erDiagram
    APARTMENTS ||--o{ BILLS : "có"
    APARTMENTS ||--o{ PAYMENTS : "nộp"
    APARTMENTS ||--o{ RESIDENT_CHANGES : "ghi nhận"
    FEES ||--o{ BILLS : "sinh ra"
    FEES ||--o{ PAYMENTS : "được nộp cho"
    BILLS ||--o| PAYMENTS : "thanh toán bởi"
    RESIDENTS ||--o{ RESIDENT_CHANGES : "có"
    RESIDENTS }o--o{ APARTMENTS : "ở tại (apartment_residents)"

    FEES {
        bigint id PK
        varchar name UK
        varchar fee_type "MANDATORY | VOLUNTARY"
        varchar calculation_method "PER_M2 | FIXED | FREE_AMOUNT"
        bigint unit_price "null khi FREE_AMOUNT"
        varchar cycle "MONTHLY | ONE_TIME"
        int due_day_of_month "1..28, khi MONTHLY"
        date start_date
        date end_date "hạn nộp khi ONE_TIME"
        varchar system_fee UK "SERVICE | MANAGEMENT | null"
        varchar description
        boolean active
        datetime created_at
        datetime updated_at
    }
    BILLS {
        bigint id PK
        varchar apartment_number FK
        bigint fee_id FK "mới"
        varchar billing_period "mới: 2026-12 hoặc ONCE"
        varchar bill_type
        double amount
        date due_date
        varchar description
        varchar status "UNPAID | PAID"
        datetime created_at
    }
    PAYMENTS {
        bigint id PK
        bigint fee_id FK
        bigint bill_id FK,UK "null với đóng góp"
        varchar apartment_number FK
        varchar payer_name
        double amount
        date paid_date
        varchar collected_by
        varchar note
        datetime created_at
    }
    APARTMENTS {
        bigint id PK
        varchar apartment_number UK
        int floor
        double area
        varchar status "OCCUPIED | RENT | VACANT"
        varchar type "KIOT | STANDARD | PENHOUSE"
    }
    RESIDENTS {
        bigint id PK
        varchar full_name
        varchar email UK
        date date_of_birth "mới"
        varchar citizen_id UK "mới - CCCD"
        boolean household_head "mới"
        varchar relationship_to_head "mới"
        varchar status "THUONGTRU | TAMTRU | TAMVANG"
    }
    RESIDENT_CHANGES {
        bigint id PK
        bigint resident_id FK
        varchar apartment_number FK
        varchar change_type
        date start_date
        date end_date
        varchar reason
        varchar created_by
        datetime created_at
    }
```

Bội số quan hệ (ghi lên ERD/biểu đồ lớp trong báo cáo):

| Quan hệ                          | Bội số   | Giải thích                                                                                                 |
| -------------------------------- | -------- | ---------------------------------------------------------------------------------------------------------- |
| `fees` – `bills`                 | 1 – 0..* | Một khoản thu bắt buộc sinh nhiều hóa đơn (mỗi căn hộ × mỗi kỳ). Khoản tự nguyện không sinh hóa đơn.       |
| `apartments` – `bills`           | 1 – 0..* |                                                                                                            |
| `bills` – `payments`             | 1 – 0..1 | Một hóa đơn được thanh toán tối đa 1 lần (UNIQUE `bill_id`).                                               |
| `fees` – `payments`              | 1 – 0..* | Mọi khoản nộp (kể cả đóng góp) đều biết thuộc khoản thu nào ⇒ thống kê theo quỹ chỉ cần `GROUP BY fee_id`. |
| `apartments` – `payments`        | 1 – 0..* |                                                                                                            |
| `residents` – `resident_changes` | 1 – 0..* | Lịch sử biến đổi nhân khẩu.                                                                                |

## 3. Mức vật lý – mô tả từng bảng

### 3.1 `fees` – Khoản thu (MỚI) · lớp `Fee`

| Cột                         | Kiểu          | Ràng buộc               | Mô tả                                                                                                                            |
| --------------------------- | ------------- | ----------------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| `id`                        | BIGINT        | PK, AUTO_INCREMENT      |                                                                                                                                  |
| `name`                      | VARCHAR(255)  | NOT NULL, UNIQUE        | Tên khoản thu, VD "Phí dịch vụ", "Quỹ vì người nghèo 2026"                                                                       |
| `fee_type`                  | VARCHAR(20)   | NOT NULL                | `MANDATORY` (bắt buộc) / `VOLUNTARY` (tự nguyện)                                                                                 |
| `calculation_method`        | VARCHAR(20)   | NOT NULL                | `PER_M2` (đơn giá × diện tích) / `FIXED` (cố định mỗi hộ) / `FREE_AMOUNT` (hộ tự nhập – chỉ cho tự nguyện)                       |
| `unit_price`                | BIGINT        | NULL                    | Đơn giá (đ/m²/kỳ hoặc đ/hộ/kỳ). Bắt buộc > 0 khi `PER_M2`/`FIXED`; NULL khi `FREE_AMOUNT`                                        |
| `cycle`                     | VARCHAR(20)   | NOT NULL                | `MONTHLY` (thu hằng tháng) / `ONE_TIME` (thu một đợt)                                                                            |
| `due_day_of_month`          | INT           | NULL                    | Hạn nộp = ngày này của tháng thuộc kỳ (1–28). Bắt buộc khi khoản bắt buộc + `MONTHLY`                                            |
| `start_date`                | DATE          | NULL                    | Ngày bắt đầu thu / bắt đầu đợt đóng góp                                                                                          |
| `end_date`                  | DATE          | NULL                    | Hạn nộp (khoản bắt buộc `ONE_TIME`) hoặc ngày kết thúc đợt đóng góp. Phải ≥ `start_date`                                         |
| `system_fee`                | VARCHAR(20)   | NULL, UNIQUE            | `SERVICE` = Phí dịch vụ, `MANAGEMENT` = Phí quản lý (2 khoản hệ thống tạo sẵn, không xóa được); NULL với khoản do người dùng tạo |
| `description`               | VARCHAR(1000) | NULL                    | Mô tả                                                                                                                            |
| `active`                    | BOOLEAN       | NOT NULL, mặc định TRUE | FALSE = ngừng áp dụng (thay cho xóa khi đã có hóa đơn)                                                                           |
| `created_at` / `updated_at` | DATETIME      | NOT NULL                |                                                                                                                                  |

Quy tắc nghiệp vụ (kiểm tra ở `FeeService`, báo lỗi tiếng Việt):

- Bắt buộc: `name`, `fee_type`, `calculation_method`, `cycle`; tên không trùng.
- Khoản **bắt buộc** không được dùng `FREE_AMOUNT`; phải có `unit_price > 0`; có hạn nộp (`due_day_of_month` nếu `MONTHLY`, `end_date` nếu `ONE_TIME`).
- **Phí dịch vụ** (`system_fee = SERVICE`): `unit_price` trong **[2.500 ; 16.500]** đ/m²/tháng.
- **Phí quản lý** (`system_fee = MANAGEMENT`): `unit_price` **≥ 7.000** đ/m²/tháng.
- Không xóa khoản thu hệ thống; không xóa khoản thu đã có hóa đơn hoặc khoản nộp (chuyển `active = false`).

### 3.2 `bills` – Hóa đơn (CÓ SẴN, thêm 2 cột) · lớp `Bill`

Giữ nguyên các cột cũ của template (`apartment_number`, `bill_type`, `amount`, `due_date`, `description`, `status`, `created_at`, `qr_code_url`, …) để không vỡ các màn hình đang có. Thêm:

| Cột              | Kiểu        | Ràng buộc                                                  | Mô tả                                                                                        |
| ---------------- | ----------- | ---------------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| `fee_id`         | BIGINT      | NULL, FK → `fees.id`                                       | Khoản thu sinh ra hóa đơn. NULL với hóa đơn tạo tay kiểu cũ                                  |
| `billing_period` | VARCHAR(10) | NULL                                                       | Kỳ thu: `yyyy-MM` (VD `2026-12`) với khoản hằng tháng, `ONCE` với khoản một đợt              |
| —                | —           | **UNIQUE(`fee_id`, `billing_period`, `apartment_number`)** | Chặn tạo trùng hóa đơn cùng khoản thu, cùng kỳ, cùng căn hộ (kể cả khi 2 người bấm cùng lúc) |

Khi sinh hàng loạt: `amount = unit_price × area` (PER_M2) hoặc `unit_price` (FIXED), làm tròn đến đồng; chỉ sinh cho căn hộ có người ở (`status` ≠ `VACANT`).

Giá trị `bill_type` của hóa đơn sinh từ khoản thu (giữ nguyên enum `BillType` cũ, khoản thu cụ thể xác định qua `fee_id`):

| Khoản thu                              | `bill_type`    |
| -------------------------------------- | -------------- |
| Phí dịch vụ (`system_fee = SERVICE`)    | `SERVICE_COST` |
| Phí quản lý (`system_fee = MANAGEMENT`) | `FIXED_COST`   |
| Các khoản bắt buộc khác                | `OTHER`        |

Hạn nộp (`due_date`): ngày `due_day_of_month` của tháng thuộc kỳ (khoản hằng tháng) hoặc `end_date` (khoản một đợt). Nếu ngày đó đã qua lúc tạo hóa đơn (tạo muộn trong tháng hoặc tạo bù kỳ trước) thì hạn nộp là **hôm nay + 10 ngày**, để hóa đơn không bị quá hạn ngay khi vừa tạo. Hóa đơn phí dịch vụ / phí quản lý tạo khi căn hộ có cư dân đầu tiên cũng gắn `fee_id` + kỳ tháng hiện tại, nên lần sinh hàng loạt cùng kỳ sẽ bỏ qua căn hộ đó.

Kỳ thu khi sinh hàng loạt (khoản hằng tháng): không gửi `period` thì lấy tháng hiện tại; kỳ phải nằm trong khoảng **3 tháng trước đến 1 tháng sau** tháng hiện tại (tạo bù / tạo trước) và trong `start_date` – `end_date` của khoản thu. Khoản một đợt luôn dùng kỳ `ONCE`.

### 3.3 `payments` – Khoản tiền nộp (MỚI) · lớp `Payment`

| Cột                | Kiểu         | Ràng buộc                                    | Mô tả                                                                   |
| ------------------ | ------------ | -------------------------------------------- | ----------------------------------------------------------------------- |
| `id`               | BIGINT       | PK, AUTO_INCREMENT                           |                                                                         |
| `fee_id`           | BIGINT       | NOT NULL, FK → `fees.id`                     | Nộp cho khoản thu nào                                                   |
| `bill_id`          | BIGINT       | NULL, **UNIQUE**, FK → `bills.id`            | Hóa đơn được thanh toán (khoản bắt buộc). NULL với đóng góp tự nguyện   |
| `apartment_number` | VARCHAR(255) | NOT NULL, FK → `apartments.apartment_number` | Hộ nộp                                                                  |
| `payer_name`       | VARCHAR(255) | NOT NULL                                     | Người nộp                                                               |
| `amount`           | DOUBLE       | NOT NULL, > 0                                | Số tiền nộp. Khoản bắt buộc: phải bằng số tiền hóa đơn (nộp đủ một lần) |
| `paid_date`        | DATE         | NOT NULL                                     | Ngày nộp, không được sau hôm nay                                        |
| `collected_by`     | VARCHAR(100) | NOT NULL                                     | Tài khoản Ban quản trị ghi nhận (lấy từ JWT)                            |
| `note`             | VARCHAR(500) | NULL                                         | Ghi chú                                                                 |
| `created_at`       | DATETIME     | NOT NULL                                     |                                                                         |

Ghi nhận nộp khoản bắt buộc = 1 giao dịch: tạo `payments` + đổi `bills.status` sang `PAID`. Hủy phiếu thu (nhập nhầm) = xóa `payments` + trả hóa đơn về `UNPAID`.

Ngày nộp của khoản bắt buộc: không sau hôm nay và không trước ngày sớm hơn trong hai ngày *đầu kỳ thu* và *ngày lập hóa đơn*. Hóa đơn tạo trước cho kỳ sau thì nộp được từ ngày lập, hóa đơn tạo bù kỳ trước thì nộp được từ đầu kỳ. Số tiền nộp và tiền góp phải là số nguyên (đồng).

Đóng góp tự nguyện (#15): đợt đóng góp là một `fees` có `fee_type = VOLUNTARY`, bắt buộc có `start_date` và `end_date`. Mỗi lần hộ góp là một dòng `payments` với `bill_id = NULL`, một hộ góp nhiều lần thì có nhiều dòng. Ngày góp phải nằm trong thời gian của đợt và không sau hôm nay. Chỉ ghi nhận cho căn hộ đang có người ở, và đợt phải còn áp dụng. Tổng theo quỹ = `SUM(amount) GROUP BY fee_id` trên các dòng `bill_id IS NULL`.

### 3.4 `residents` – Nhân khẩu (CÓ SẴN, đề xuất thêm cột) · lớp `Resident` · **Tùng code (#12)**

| Cột mới                | Kiểu        | Ràng buộc                | Mô tả                                                 |
| ---------------------- | ----------- | ------------------------ | ----------------------------------------------------- |
| `date_of_birth`        | DATE        | NULL                     | Ngày sinh (thay dần cột `age`)                        |
| `citizen_id`           | VARCHAR(12) | NULL, UNIQUE             | Số CCCD (12 chữ số)                                   |
| `household_head`       | BOOLEAN     | NOT NULL, mặc định FALSE | Là chủ hộ của căn hộ                                  |
| `relationship_to_head` | VARCHAR(50) | NULL                     | Quan hệ với chủ hộ: "Chủ hộ", "Vợ", "Chồng", "Con", … |

### 3.5 `resident_changes` – Biến đổi nhân khẩu (MỚI, đề xuất) · lớp `ResidentChange` · **Tùng code (#17)**

| Cột                | Kiểu         | Ràng buộc                                    | Mô tả                                                                                                           |
| ------------------ | ------------ | -------------------------------------------- | --------------------------------------------------------------------------------------------------------------- |
| `id`               | BIGINT       | PK                                           |                                                                                                                 |
| `resident_id`      | BIGINT       | NOT NULL, FK → `residents.id`                |                                                                                                                 |
| `apartment_number` | VARCHAR(255) | NOT NULL, FK → `apartments.apartment_number` |                                                                                                                 |
| `change_type`      | VARCHAR(30)  | NOT NULL                                     | `MOVE_IN` (chuyển đến), `MOVE_OUT` (chuyển đi), `TEMPORARY_RESIDENCE` (tạm trú), `TEMPORARY_ABSENCE` (tạm vắng) |
| `start_date`       | DATE         | NOT NULL                                     |                                                                                                                 |
| `end_date`         | DATE         | NULL                                         | Bắt buộc với tạm trú / tạm vắng, ≥ `start_date`                                                                 |
| `reason`           | VARCHAR(500) | NULL                                         |                                                                                                                 |
| `created_by`       | VARCHAR(100) | NOT NULL                                     |                                                                                                                 |
| `created_at`       | DATETIME     | NOT NULL                                     |                                                                                                                 |

### 3.6 Bảng có sẵn, giữ nguyên

`users`, `apartments`, `apartment_residents`, `apartment_bills`, `resident_apartment_numbers`, `notifications`, `manualNotifications`, `manualNotification_residents`, `apartment_fee_units`.

`apartment_fee_units.service_fee_per_m2` **không còn dùng** cho phí dịch vụ (đơn giá chuyển sang `fees`), chỉ còn các cột gửi xe / điện / nước cho v2.0.

## 4. Gợi ý truy vấn thống kê (cho #13, #14 – Tùng)

```sql
-- Đã thu theo khoản thu (gồm cả đóng góp tự nguyện = tổng theo quỹ)
SELECT f.name, SUM(p.amount) AS da_thu
FROM payments p JOIN fees f ON f.id = p.fee_id
GROUP BY f.id, f.name;

-- Còn nợ theo khoản thu và kỳ (chỉ khoản bắt buộc mới có hóa đơn)
SELECT f.name, b.billing_period, COUNT(*) AS so_ho_chua_nop, SUM(b.amount) AS con_no
FROM bills b JOIN fees f ON f.id = b.fee_id
WHERE b.status = 'UNPAID'
GROUP BY f.id, f.name, b.billing_period;

-- Hộ chưa nộp một khoản thu trong một kỳ
SELECT b.apartment_number, b.amount, b.due_date
FROM bills b
WHERE b.fee_id = :feeId AND b.billing_period = :period AND b.status = 'UNPAID';
```

## 5. Ánh xạ sang code (để vẽ biểu đồ lớp 7.5 / 8.1)

| Bảng               | Entity           | Repository                 | Service                 | Controller (REST)                               |
| ------------------ | ---------------- | -------------------------- | ----------------------- | ----------------------------------------------- |
| `fees`             | `Fee`            | `FeeRepository`            | `FeeService`            | `FeeController` – `/api/admin/fees`             |
| (cấu hình đơn giá) | —                | —                          | `FeeService`            | `FeeConfigController` – `/api/admin/fee-config` |
| `bills`            | `Bill`           | `BillRepository`           | `BillGenerationService` | `FeeController` – `/api/admin/fees/{id}/bills`  |
| `payments`         | `Payment`        | `PaymentRepository`        | `PaymentService`        | `PaymentController` – `/api/admin/payments`     |
| `residents`        | `Resident`       | `ResidentRepository`       | `ResidentService`       | (Tùng)                                          |
| `resident_changes` | `ResidentChange` | `ResidentChangeRepository` | `ResidentChangeService` | (Tùng)                                          |

Enum: `FeeType`, `CalculationMethod`, `FeeCycle`, `SystemFee` (gói `com.example.demo.enums`).

## 6. Quyết định của nhóm (họp 09/12/2026)

| #   | Vấn đề                   | Quyết định                                                                                                                        |
| --- | ------------------------ | --------------------------------------------------------------------------------------------------------------------------------- |
| 1   | "Hộ" là gì?              | **Hộ = căn hộ** (`apartments`). Không tạo bảng hộ khẩu riêng.                                                                     |
| 2   | Nộp khoản bắt buộc       | **Nộp đủ một lần**: số tiền nộp phải bằng số tiền hóa đơn, mỗi hóa đơn chỉ có 1 khoản nộp. Chưa hỗ trợ nộp thiếu / nộp nhiều lần. |
| 3   | Cột nhân khẩu (3.4, 3.5) | **Giữ nguyên như đề xuất**, Tùng code theo thiết kế này (#12, #17).                                                               |
| 4   | `bill_type` của hóa đơn sinh hàng loạt | **Giữ nguyên enum**: phí dịch vụ → `SERVICE_COST`, phí quản lý → `FIXED_COST`, khoản khác → `OTHER` (xem 3.2). Frontend không phải sửa. |

Hướng mở rộng (sau khi hệ thống chạy ổn định): cho phép nộp nhiều lần cho một hóa đơn – bỏ UNIQUE ở `payments.bill_id`, hóa đơn chỉ chuyển `PAID` khi tổng `payments.amount` ≥ `bills.amount`. Thiết kế hiện tại đổi sang được mà không phải sửa các bảng khác.
