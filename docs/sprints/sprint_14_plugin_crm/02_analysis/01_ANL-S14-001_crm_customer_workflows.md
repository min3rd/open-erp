# Đặc Tả Luồng Xử Lý Nghiệp Vụ — Module Quản Lý & Nghiệp Vụ Khách Hàng (`crm`; legacy path `plugins/crm`) (Sprint 14)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | ANL-S14-001 |
| Loại / Sprint | ANL — Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / Phiên bản / Cập nhật | Owner-confirmed 1.1 — Owner confirmation delta 2026-12-22 / 1.1 / 2026-12-22 |
| Tác giả | AI Business Analyst (BA) |
| Owner / reviewer | BA Agent (self-reviewed nội dung rewrite) / Chủ dự án — Owner confirmation interactive 2026-12-22; independent reviewer Pending |
| Đầu vào | Owner decision A 2026-12-22; Owner interactive confirmation 2026-12-22; [RAW-S14-001](../01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) 1.1; [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0; ANL-S14-001 0.4 (2026-11-15); [AGENTS.md](../../../../AGENTS.md); [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.2–§13; [api_standards.md](../../../../.agents/rules/api_standards.md) §6; [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2.6 |
| Đọc trước / đọc tiếp | Đọc trước: [00_READING_GUIDE.md](../00_READING_GUIDE.md) → [RAW-S14-001](../01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md). Đọc tiếp: [BENCH-S14-001](../03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md) → [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) |

> **Phạm vi tài liệu:** Đặc tả nghiệp vụ cho **module thứ 11 in-process** theo Owner decision A 2026-12-22. Mọi giao tiếp với các module hiện hữu là **in-process** (interface CDI công bố trong package `api/` hoặc outbox `module_outbox_events`); **không** có REST nội bộ, không RPC/broker nội bộ, không import `entity`/`repository`/`service` nội bộ của module khác. Các thay đổi code tương ứng (ModuleKey, ModuleRegistry, migration, tests...) nằm ngoài đợt docs-only này và thuộc implementation bước sau.
>
> **Ký hiệu PROPOSED:** contract/interface ghi `PROPOSED` là đề xuất để Architect chốt ở bước 05–06, **chưa tồn tại trong code**. Tài liệu không giả định symbol nào đang tồn tại.

---

## 1. Kiến Trúc Nghiệp Vụ Lõi: Customer 360 & Sổ Công Nợ Phải Thu

### 1.1. Mô Hình Khách Hàng 360 (`Customer 360 Graph`)
Kế thừa chuẩn mực `Salesforce + HubSpot + MISA AMIS` (`L01`, `L02`, `L11`), toàn bộ dữ liệu xoay quanh thực thể trung tâm **`Customer Account`**:
- **`Lead` (Khách hàng tiềm năng)**: Dữ liệu đầu mối thô cần sàng lọc trước khi chuyển đổi thành `Customer Account` + `Contact` + `Opportunity` (hoặc bỏ qua bước Lead nếu tạo giao dịch thẳng cho khách hàng hiện hữu theo Q1).
- **`Customer Account` (Hồ sơ Khách hàng B2B / B2C)**: Đơn vị chịu trách nhiệm thương mại, chính sách giá (`Price Tier`) và **Hạn mức Công nợ (`Credit Limit`)**; hỗ trợ phân cấp Công ty mẹ - Chi nhánh con (`parent_account_id`) và nhiều địa chỉ giao hàng/hóa đơn.
- **`Contact` (Người liên hệ)**: Nhiều cá nhân gắn với 1 `Customer Account` (VD: Giám đốc ký hợp đồng, Kế toán đối soát công nợ, Người nhận hàng), gắn vai trò trên từng Cơ hội/Đơn hàng.
- **Nhánh Thương mại (`Commercial Stream`)**: `Opportunity` -> `Quotation` (Versioning) -> `Sales Order` -> `Contract` -> `Payment Schedule` -> `Sales Return (RMA)`.
- **Nhánh Tương tác & Hậu mãi (`Engagement & Service Stream`)**: `Activity Timeline` (Call, Meeting, Check-in, Email, Note, Task) + `Support Ticket (SLA)` + `CSAT`.

### 1.2. Sổ Công Nợ Phải Thu Bất Biến (`Customer Receivable Ledger`) & 4 Chỉ Số Hạn Mức
Để tránh sai lệch công nợ khi sửa đơn hay hủy thanh toán, mọi phát sinh tăng/giảm nợ được ghi append-only trên **`Customer Receivable Ledger`** kết hợp bảng tổng hợp tức thời **`Customer Credit Snapshot`**:

| Chỉ số Công nợ / Hạn mức | Công thức / Ý nghĩa nghiệp vụ | Ai / Khi nào kiểm tra |
| :--- | :--- | :--- |
| **1. Hạn mức tín dụng (`Credit Limit`)** | Giá trị dư nợ tối đa cho phép đối với `Customer Account` (thiết lập bởi Kế toán/Quản lý). | Sales tạo Đơn hàng, Kế toán kiểm soát rủi ro. |
| **2. Dư nợ chưa thu (`Open Receivable`)** | Tổng giá trị đã giao hàng/phát sinh công nợ trừ đi tổng tiền đã thu & giảm trừ trả hàng (`Sum Receivable Ledger`). | Kế toán đối chiếu công nợ, Báo cáo Tuổi nợ (`Aging`). |
| **3. Nợ treo chờ thực hiện (`Pending Exposure`)** | Tổng giá trị các `Sales Order` đã xác nhận (`CONFIRMED`) nhưng chưa tất toán/hủy (chống việc tạo cùng lúc nhiều đơn nhỏ lách hạn mức). | Hệ thống kiểm tra tự động trước khi xác nhận Đơn hàng mới. |
| **4. Hạn mức còn lại (`Remaining Credit`)** | `Credit Limit - (Open Receivable + Pending Exposure)`. Nếu giá trị đơn mới lớn hơn `Remaining Credit` -> Chặn hoặc chuyển duyệt `Credit Override`. | Kiểm tra đồng thời (`Lock`) tại bước `Confirm Sales Order`. |

### 1.3. Ranh Giới Tích Hợp Giữa Module `crm` & Hệ Sinh Thái Open-ERP (In-Process)

Nguyên tắc chung:
- Giao tiếp đồng bộ in-process qua **interface CDI công bố trong package `api/`** của module sản xuất: DTO `record` định kiểu, **không lộ `@Entity`**, cùng transaction JTA của request; module đích tắt -> fail-closed `403 MODULE_DISABLED_FOR_TENANT` (`params.module`).
- Sự kiện bất đồng bộ in-process qua **`ModuleEventPublisher`** -> bảng **`module_outbox_events`** (unique `(tenant_id, event_id)`) -> `ModuleEventDispatcher`/`ModuleEventRelayJob` gọi `ModuleEventHandler` CDI; xử lý **idempotent theo `event_id`**, có backoff/max attempts.
- Cấm REST nội bộ, cấm RPC/broker nội bộ, cấm `/api/v1/internal/*` mang dữ liệu nghiệp vụ, cấm import `entity`/`repository`/`service`/`resource` nội bộ của module khác (test kiến trúc Jandex `ModuleBoundaryArchitectureTest` bảo vệ).
- Dữ liệu module tự sở hữu trong schema `public` + `tenant_id` + RLS fail-closed dưới role runtime `openerp_app`; GUC tenant transaction-local; mọi entity đăng ký `@RegisterEntity(moduleKey="crm")`; không DDL runtime (migration chỉ qua Flyway `db/migration`).

| Thành phần | Sở hữu dữ liệu & Trách nhiệm | Hình thức giao tiếp |
| :--- | :--- | :--- |
| **Module `crm` (Sprint 14 — module thứ 11 in-process)** | Toàn bộ `Lead`, `Customer Account`, `Contact`, `Opportunity`, `Pipeline`, `Price List`, `Quotation`, `Sales Order`, `Contract`, `Payment Milestone`, `Receivable Ledger`, `Sales Return (RMA)`, `Ticket SLA`, `CSAT`, `Activities`. Legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`. | Module độc lập; đăng ký `ModuleRegistry` (`ModuleKey.CRM`) + `@RegisterEntity(moduleKey="crm")`; entity dưới schema `public` + RLS; UI `/modules/crm/main.js`, route `/apps/crm`. |
| **Module `inventory` (Sprint 13)** | Nguồn chân lý về `SKU` chi tiết & `Available Qty`; giữ hàng (`StockReservation`), xuất giao hàng (phiếu `DELIVERY_OUT`) và nhập trả hàng (phiếu `RETURN_IN`). | In-process: interface CDI trong `api/` (hiện **chưa có interface công bố** cho available/reserve/release — xem §1.4 contract `PROPOSED`) + event outbox thật `inventory.reservation.created`, `inventory.reservation.released`, `inventory.voucher.posted`, `inventory.voucher.reversed`, `inventory.transfer.in_transit`, `inventory.period.closed`, `inventory.low_stock`, `inventory.lot_near_expiry`, `inventory.transit_stale` (`InventoryOutboxPublisher.java:27-35`). CRM lắng nghe `inventory.voucher.posted` và phân biệt loại phiếu qua `inventory.voucher_type` (`DELIVERY_OUT` / `RETURN_IN`). |
| **Module `org-structure`** (legacy package `plugins/organization`) | Chi nhánh, Phòng ban/Nhóm kinh doanh (`branch_id`, `team_id`), cơ cấu tổ chức. | In-process API công bố của module `org-structure` hoặc Core `ScopeProjectionService`/`IamDirectoryApi` cho phạm vi chi nhánh; chưa có contract chi tiết, Architect chốt ở bước 06. |
| **Module `catalog`** | Nhóm khách hàng, Nguồn khách (`Lead Source`), Ngành nghề, Điều khoản thanh toán, Loại Ticket, Lý do Thắng/Thua/Trả hàng. | In-process API công bố của module `catalog` (DTO record); phân trang chuẩn/`pageThrough`, cấm fix `size = 100`. |
| **Module `employee`** | Nhân viên Kinh doanh (`Owner`), CSKH, Quản lý nhóm. | Core `IamDirectoryApi` / in-process API của module `employee` cho tham chiếu `employee_id`; không đọc bảng nội bộ. |
| **Module `workflow` (Sprint 08, module hiện hữu)** | Phê duyệt Báo giá vượt khung chiết khấu, Duyệt Đơn vượt Hạn mức công nợ (`Credit Override`), Duyệt Đổi/Trả hàng `RMA`, hợp đồng, đảo phiếu thu. | In-process API/outbox của module `workflow` (workflow trigger & callback event); kết quả ghi Approval History. |
| **Module `in-app-notification`** | Cảnh báo Lead mới / sắp quá hạn thu hồi, Hợp đồng sắp hết hạn, Công nợ quá hạn, Ticket sắp vi phạm `SLA`. | Event in-process qua `ModuleEventPublisher` + `module_outbox_events`; consumer idempotent theo `event_id`. |
| **Module `document-template` (Sprint 16, module hiện hữu)** | Thiết kế mẫu, kết xuất PDF/DOCX/XLSX (`Báo giá`, `Sales Order`, `Hợp đồng B2B`, `Công nợ VietQR`, `RMA`), đóng `Watermark`, `QR Verify` & gửi Email Khách hàng. | In-process API/outbox của module `document-template` + Drawer `?drawer=doc-output`; event email theo code hiện hành là `doctpl.email.sent` (thay thế event email cũ đã bãi bỏ); **cần xác nhận contract outbox với module khi triển khai**. |
| **Module `attendance` / `office-webapp`** | Chấm công/lịch làm việc và nghiệp vụ văn phòng nếu tenant bật; không bắt buộc tích hợp sâu. | Chỉ tham chiếu in-process API được công bố khi có nhu cầu; không đọc bảng nội bộ. |

### 1.4. Contract Đề Xuất Với Module `inventory` (`PROPOSED` — Chưa Tồn Tại Trong Code)

Hiện trạng code: package `api/` của module `inventory` chỉ có enum nghiệp vụ/support/error code/response key (ví dụ `InventoryVoucherType`, `InventoryReservationStatus`, `InventorySupport`, `InventoryResponseKey`, `InventoryErrorCode`), **chưa có interface công bố** cho truy vấn khả dụng, giữ hàng hay nhả hàng. `ReservationService` là service nội bộ, module `crm` **không được import chéo**.

Đề xuất contract mới trong `api/` của `inventory` để Architect chốt ở bước 05–06:

| Contract đề xuất (`PROPOSED`) | DTO record / Method đề xuất | Ràng buộc bắt buộc |
| :--- | :--- | :--- |
| `InventoryAvailabilityApi` | DTO `AvailabilityQuery` (`skuIds`, `warehouseId` tùy chọn, `uom`), `AvailabilityItem` (`skuId`, `warehouseId`, `availableQty`, `uom`); method `List<AvailabilityItem> checkAvailability(AvailabilityQuery)`. | Đọc in-process cùng tenant context; không cache làm nguồn sự thật; danh sách lớn dùng phân trang chuẩn/`pageThrough` (cấm fix `size = 100`); DTO record không lộ `@Entity`. |
| `InventoryReservationApi` | DTO `ReserveRequest` (`referenceType` ví dụ `SALES_ORDER`, `referenceId`, `referenceCode`, `idempotencyKey`, dòng `skuId`, `warehouseId`, `qty`, `uom`), `ReservationResult` (`reservationId`, `status`, dòng đã giữ), `ReleaseRequest` (`reservationId` hoặc `referenceId`, `idempotencyKey`); method `ReservationResult reserve(ReserveRequest)` và `void release(ReleaseRequest)`. | Cùng transaction JTA của request khi gọi đồng bộ; **idempotent theo `idempotencyKey`** (retry không giữ/nhả trùng); tenant GUC/RLS đặt transaction-local; thiếu khả dụng trả lỗi nghiệp vụ chuẩn (`ERR_INSUFFICIENT_AVAILABLE_STOCK` — mã lỗi đã có trong `InventoryErrorCode`); module `inventory` tắt -> fail-closed HTTP 403 `MODULE_DISABLED_FOR_TENANT` (`params.module`); module `crm` không ghi bảng `inventory`. |

> **Ghi chú kỹ thuật (không hiển thị UI):** Các tên interface/DTO trên chỉ là đề xuất; Architect có thể đổi tên để khớp chuẩn module `inventory` tại bước 05–06 nhưng phải giữ: DTO record định kiểu, idempotency, transaction boundary, tenant GUC/RLS, fail-closed khi module tắt, không lộ `@Entity`, không import service nội bộ. Event thật phải dùng đúng tên trong `InventoryOutboxPublisher.java:27-35`; CRM không được tự phát hay giả lập event của `inventory`.

---

## 2. Chi Tiết 10 Luồng Xử Lý Nghiệp Vụ Trọng Tâm

> Tài liệu này đặc tả **10 luồng** (`Luồng 1`–`Luồng 10`). Các tham chiếu tại reading guide/`CONF-S14-001` dùng cách đánh số 10 luồng này; không còn ký hiệu `9.3`.

---

### Luồng 1: Quản Lý Tiềm Năng (`Lead`), Chống Trùng, Phân Bổ, Chuyển Đổi 3-Trong-1 & Direct Sales Path (Q1)

#### Quy trình xử lý
1. **Tiếp nhận & Chuẩn hóa (`CAPTURE`)**:
   - Tạo `Lead` từ nhập tay, Import bảng tính, hoặc tiếp nhận công khai (landing page/biểu mẫu).
   - Chuẩn hóa tự động Số điện thoại (VD: `+84`/`0`), Email (lowercase), và Mã số thuế (`MST`).
   - **Direct sales path (Q1)**: khách hàng hiện hữu có thể được tạo thẳng `Opportunity` / `Quotation` / `Sales Order` không qua `Lead`; nhánh `Lead` vẫn tùy chọn theo cấu hình tenant. Direct path phải kiểm tra trùng/ngữ cảnh khách hàng (cùng `Customer Account`, không tạo trùng hồ sơ) và ghi audit (xem `BR-C20`).
   - **Lưu người giới thiệu (Referral — chỉ lưu thông tin, Owner-confirmed 2026-12-22)**: khi tạo/cập nhật `Lead` hoặc `Customer Account`, người dùng chọn `referrer_type` (`NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER`) và nhập thông tin tương ứng (`referrer_employee_id`/`referrer_account_id`/`referrer_name`/`referrer_phone`/`referrer_note`); validate theo loại, quyền và data scope, ghi Before/After Diff; không tính hoa hồng (xem `BR-C24`, `US-S14-32`, `EC-13`).
2. **Kiểm tra Trùng lặp (`DUPLICATE CHECK`)**:
   - Trước khi lưu, hệ thống quét trùng trên cả bảng `Lead` đang mở và `Customer Account` / `Contact` hiện hữu của Tenant theo `MST`, `SĐT`, `Email`.
   - Nếu phát hiện trùng: hiển thị Drawer cảnh báo cho người dùng chọn **Mở hồ sơ sẵn có**, **Gửi yêu cầu xin chia sẻ/chuyển quyền**, hoặc **Tạo mới (nếu cấu hình chỉ Cảnh báo thay vì Chặn cứng)**.
3. **Phân bổ Tự động & Thu hồi SLA (`ROUTING & RECLAIM`)**:
   - Nếu `Lead` chưa có người phụ trách (`unassigned`), hệ thống áp quy tắc: chia xoay vòng (`Round-Robin`) trong Nhóm kinh doanh phụ trách Khu vực/Nguồn tương ứng và bắn notification ngay cho Sales được gán.
   - Nếu quá thời gian SLA (VD: `4 giờ` hoặc `24 giờ` tùy cấu hình) mà Sales chưa có tương tác đầu tiên (`Call / Note / Status Change`): bắn cảnh báo nhắc nhở, và nếu cấu hình tự thu hồi -> trả Lead về `Lead Pool (Giỏ chung)` hoặc chia lại cho người tiếp theo.
4. **Sàng lọc & Chuyển đổi 3-trong-1 (`QUALIFY & CONVERT`)**:
   - Khi Lead đủ điều kiện (`QUALIFIED`), Sales bấm **Chuyển đổi (`Convert Lead`)** mở Drawer xác nhận:
     - Chọn **Tạo mới `Customer Account`** hoặc **Gộp vào `Customer Account` đã có** (tạo thêm `Contact` mới cho công ty đó).
     - Tùy chọn tạo kèm **1 `Opportunity` mới** gắn vào `Pipeline` khởi đầu.
     - Toàn bộ `Activity / Notes` trước đó của Lead tự động chuyển nối liền mạch vào dòng thời gian của Khách hàng & Cơ hội mới. Trạng thái Lead = `CONVERTED` (chỉ đọc).

```mermaid
flowchart TD
    In["Nhận Lead mới (Nhập tay / Import / Tiếp nhận công khai)"] --> Norm["Chuẩn hóa SĐT, Email, MST"]
    Norm --> Dup{"Trùng Lead hoặc Customer sẵn có?"}
    Dup -->|"Trùng"| MergeWarn["Cảnh báo / Chặn trùng: Xem hồ sơ có sẵn hoặc Xin gộp"]
    Dup -->|"Không trùng"| Assign["Phân bổ tự động (Round-Robin / Territory) + Bắn Notification"]
    Assign --> Engage{"Tương tác trong hạn SLA?"}
    Engage -->|"Quá hạn chưa chạm"| Reclaim["Cảnh báo Quản lý / Thu hồi về Giỏ chung (Lead Pool)"]
    Engage -->|"Đang chăm sóc"| Qual{"Đủ nhu cầu? (Qualified)"}
    Qual -->|"Không đạt"| Disqual["Đóng Lead (UNQUALIFIED + Lý do)"]
    Qual -->|"Đạt"| Convert["Chuyển đổi 3-trong-1: Account + Contact + Opportunity (Kế thừa Timeline)"]
    Direct["Khách hàng hiện hữu (Q1: Direct Sales Path)"] --> OppDirect["Tạo thẳng Opportunity / Quotation / Sales Order"]
    OppDirect --> Audit["Kiểm tra ngữ cảnh khách + ghi Audit"]
```

---

### Luồng 2: Quản Trị Cơ Hội Bán Hàng (`Opportunity Pipeline`) & Dự Báo Doanh Thu

- **Hỗ trợ Đa Quy trình (`Multi-Pipeline`)**: Mỗi Tenant định nghĩa 1 hoặc nhiều Pipeline (VD: *Bán lẻ B2C*, *Dự án B2B*, *Gia hạn hợp đồng*). Mỗi Stage gồm: Thứ tự, Tên giai đoạn, `Win Probability %` (VD: Tiếp nhận 10% -> Khảo sát 30% -> Gửi Báo giá 60% -> Thương lượng 80% -> Thắng 100% / Thua 0%), và trạng thái đóng (`OPEN`, `WON`, `LOST`).
- **`Stage Guardrails` (Điều kiện Bắt buộc khi Chuyển Bước)**:
  - Cấu hình quy tắc chuyển giai đoạn: muốn chuyển sang bước X bắt buộc điền các trường tương ứng (VD: chuyển sang `Gửi Báo giá` phải có giá trị kỳ vọng `expected_amount > 0` và tối thiểu 1 `Quotation`; chuyển sang `CLOSED_LOST` bắt buộc chọn `lost_reason` chuẩn hóa từ `catalog`). Nếu thiếu -> UI mở Drawer bổ sung nhanh ngay tại bước kéo Kanban hoặc cập nhật trong bảng.
- **Dự báo Doanh thu Trọng số (`Weighted Forecast`)**:
  - Tự động tính `weighted_amount = expected_amount * stage_probability / 100`, tổng hợp theo `Nhân viên`, `Nhóm/Chi nhánh` (cơ cấu từ `org-structure`, nhân sự từ `employee`), và `Tháng/Quý dự kiến chốt (expected_close_date)`.

---

### Luồng 3: Bảng Giá (`Price List`), Lập Báo Giá (`Quotation`), Kiểm Tra Tồn Khả Dụng & Direct Sales Path (Q1)

1. **Cơ chế Bảng giá (`Price Book / Price List`)**:
   - Một Tenant có Bảng giá chuẩn mặc định + nhiều Bảng giá ưu đãi theo **Nhóm Khách hàng / Hạng VIP**, **Chi nhánh**, hoặc **Chương trình khuyến mãi theo ngày hiệu lực (`valid_from`..`valid_to`)**.
   - Thứ tự ưu tiên lấy đơn giá: *Bảng giá riêng Khách hàng/Nhóm còn hiệu lực -> Bảng giá Chi nhánh -> Bảng giá chuẩn mặc định*.
   - **Direct sales path (Q1)**: với khách hàng hiện hữu, Sales được tạo `Quotation` trực tiếp gắn `Customer Account` hiện có mà không cần `Lead`; vẫn kiểm tra trùng/ngữ cảnh và ghi audit như Luồng 1.
2. **Kiểm Tra Tồn Khả Dụng Tức Thời Từ Kho (`inventory`, in-process)**:
   - Trên từng dòng hàng hóa của Báo giá, UI/Backend gọi interface in-process `InventoryAvailabilityApi` (PROPOSED — xem §1.4; chưa tồn tại trong code) của module `inventory` hiển thị ngay **`Available Qty`** theo từng kho (quy đổi đúng `UoM` đang chọn trên báo giá) để Sales tư vấn chính xác thời gian giao hàng, **chưa khóa giữ hàng ở bước Báo giá**. Không tự lưu cache tồn làm nguồn sự thật.
3. **Chiết khấu & Phê duyệt Vượt Ngưỡng (module `workflow`)**:
   - Hỗ trợ chiết khấu theo từng dòng (`%` hoặc số tiền) và chiết khấu tổng đơn + Thuế VAT (`0%`, `5%`, `8%`, `10%`).
   - Kiểm tra hạn mức chiết khấu theo vai trò (VD: Sales Rep được giảm tối đa `5%`; giảm `5%–15%` cần Trưởng nhóm duyệt; `> 15%` cần Giám đốc Kinh doanh/CFO duyệt theo ma trận DOA) thông qua **module `workflow`** (in-process API/outbox).
4. **Phiên bản Báo giá (`Versioning`)**:
   - Khi Báo giá ở trạng thái `SENT` hoặc `EXPIRED` mà khách yêu cầu thương lượng lại giá -> Bấm **Tạo phiên bản mới (`New Revision v2`)** giữ nguyên bản `v1` dạng chỉ đọc (`SUPERSEDED`) để tra cứu lại lịch sử đàm phán.
   - Khi khách đồng ý -> Bấm **Khách chấp nhận (`ACCEPTED`)** và chuyển sang tạo `Sales Order` chỉ bằng 1 click.

---

### Luồng 4: Đơn Đặt Hàng (`Sales Order`), Hạn Mức Công Nợ, Phối Hợp Kho (`inventory`) & Pre-order/Backorder (Q5)

Đây là điểm giao thoa nghiệp vụ tài chính + kho vận chặt chẽ nhất của module `crm`:

```mermaid
sequenceDiagram
    participant Sales as Sales Rep / Quản lý
    participant CRM as Module CRM (Credit + SO)
    participant WF as Module Workflow
    participant INV as Module Inventory (Kho)

    Sales->>CRM: 1. Chốt Đơn hàng (Confirm Sales Order)
    Note over CRM: Lock Credit Snapshot của Customer Account
    CRM->>CRM: 2. Kiểm tra Remaining Credit >= Giá trị Đơn mới
    alt Vượt Hạn Mức Công Nợ
        CRM->>WF: Kích hoạt luồng duyệt Credit Override (in-process)
        WF-->>CRM: Kết quả Duyệt ngoại lệ / Từ chối
    end
    CRM->>INV: 3. In-process Reserve (InventoryReservationApi PROPOSED, reference_type=SALES_ORDER, SO, items)
    alt Kho không đủ Available
        INV-->>CRM: ERR_INSUFFICIENT_AVAILABLE_STOCK (Kèm tồn kho các kho khác)
        CRM-->>Sales: Thông báo thiếu hàng (Cho phép đổi kho, đặt trước nếu tenant bật, hoặc giao sau)
    else Đủ hàng & Đã giữ
        INV-->>CRM: Reservation ACTIVE
        CRM-->>Sales: Đơn hàng chuyển CONFIRMED (Giữ hàng thành công)
        INV-->>CRM: 4. Outbox inventory.voucher.posted (voucher_type=DELIVERY_OUT) khi Thủ kho xuất giao
        CRM->>CRM: 5. Cập nhật Tiến độ Giao hàng + Ghi Sổ Công Nợ Phải Thu
    end
```

#### Quy tắc xử lý trạng thái Đơn hàng & Đồng bộ 2 chiều với Kho
- **Bước Xác nhận Đơn (`DRAFT / APPROVED -> CONFIRMED`)**:
  1. Nếu đơn vượt mức chiết khấu -> Phải qua duyệt chiết khấu trước (`APPROVED`) qua module `workflow`.
  2. Khóa kiểm tra **Hạn mức Công nợ (`Credit Limit`)**: Đảm bảo `Open Receivable + Pending Exposure + Order Total <= Credit Limit` (hoặc đã có `Credit Override Approved` từ Kế toán/CFO theo thẩm quyền).
  3. Gọi in-process tới module `inventory` yêu cầu **Giữ hàng (`StockReservation`)** qua `InventoryReservationApi` (PROPOSED — xem §1.4; hoặc contract chính thức được công bố ở bước 06) với `reference_type = SALES_ORDER`, `reference_code = order_no`, `reference_id = order_id`, `idempotencyKey` ổn định. Nếu Kho báo thiếu hàng -> Không chuyển `CONFIRMED` được, trừ khi tenant bật cấu hình Pre-order/Backorder (Q5).
- **Pre-order / Backorder (Q5 — chỉ khi tenant bật cấu hình)**:
  - Mặc định (A): chặn xác nhận khi thiếu khả dụng và hiển thị tồn các kho khác để điều phối.
  - Khi tenant bật tùy chọn (B): cho phép xác nhận đơn **không giữ hàng ngay**, lưu trạng thái chờ hàng (ví dụ `CONFIRMED_BACKORDER` / trạng thái chờ hàng tương đương chốt ở thiết kế), cảnh báo rủi ro thiếu hàng và **không** tạo cam kết tồn kho ảo; khi hàng về phải đi qua bước giữ hàng thực tế trước khi xuất giao.
  - Không đánh dấu đã giữ hàng cho đơn Pre-order/Backorder; không cộng nhầm `Pending Exposure`/reservation cho phần chưa giữ (chốt bất biến công nợ tại bước 06).
- **Theo dõi Giao hàng (`CONFIRMED -> PARTIAL_DELIVERED -> DELIVERED`)**:
  - Module `inventory` thực hiện soạn hàng và ghi sổ Phiếu Xuất (`DELIVERY_OUT`) -> phát event outbox `inventory.voucher.posted` với `inventory.voucher_type = DELIVERY_OUT` (đi qua `ModuleEventPublisher` -> `module_outbox_events`).
  - Module `crm` xử lý event idempotent theo `event_id`, tự động cộng dồn `delivered_qty` trên từng dòng `Sales Order`: giao đủ 100% -> `DELIVERED`, giao một phần -> `PARTIAL_DELIVERED`.
- **Hủy Đơn hàng (`CANCEL`)**:
  - Nếu Kho **chưa xuất giao (`delivered_qty == 0`)**: module `crm` gọi in-process `InventoryReservationApi.release` (PROPOSED) hoặc contract được công bố sang module `inventory` nhả ngay lượng hàng đang giữ (event outbox `inventory.reservation.released`), đồng thời giải phóng `Pending Exposure` công nợ.
  - Nếu Kho **đã xuất giao 1 phần hoặc toàn phần (`delivered_qty > 0`)**: **Cấm hủy ngang đơn**; phần đã giao bắt buộc xử lý qua Luồng **Đổi/Trả hàng (`RMA`)**, phần còn lại chưa giao được phép **Đóng phần dư (`Close Remaining`)** và nhả giữ hàng tương ứng.

---

### Luồng 5: Hợp Đồng (`Contract`), Đợt Thanh Toán & Quản Trị Công Nợ Phải Thu (`AR`)

1. **Quản lý Hợp đồng (`Contract`)**:
   - Gắn với 1 `Customer Account` và 1 hoặc nhiều `Sales Order`: Lưu Số hợp đồng, Ngày ký, Hiệu lực (`start_date`, `end_date`), Giá trị hợp đồng, Tệp đính kèm/bản scan, Trạng thái (`DRAFT`, `ACTIVE`, `EXPIRING_SOON`, `EXPIRED`, `TERMINATED`).
   - Tự động gửi cảnh báo qua `in-app-notification` (event in-process) trước ngày hết hạn hợp đồng `30 / 15 / 7 ngày` để Sales chăm sóc gia hạn (`Contract Renewal`).
2. **Đợt Thanh Toán (`Payment Milestones`) & Phiếu Thu (`Payment Receipt`)**:
   - Chia lịch thanh toán linh hoạt trên Hợp đồng/Đơn hàng: VD *Đợt 1: Tạm ứng 30% khi ký; Đợt 2: 50% khi giao hàng; Đợt 3: 20% sau 30 ngày nghiệm thu (`Net 30`)*.
   - Kế toán ghi nhận **Phiếu Thu / Thanh toán (`Payment Receipt`)** kèm chứng từ ngân hàng/tiền mặt và phân bổ vào 1 hoặc nhiều Đơn hàng/Đợt thanh toán.
   - Bút toán ghi nhận giảm `Open Receivable` vào **`Customer Receivable Ledger`** (append-only), tự động mở lại `Remaining Credit` cho khách hàng mua tiếp.
3. **Báo Cáo Tuổi Nợ (`AR Aging`) & Nhắc Nợ Chủ Động**:
   - Phân loại tự động dư nợ của từng Khách hàng vào 5 rổ tuổi nợ: **Trong hạn (`Current`)**, **Quá hạn `1–30 ngày`**, **`31–60 ngày`**, **`61–90 ngày`**, **`> 90 ngày`**.
   - Bắn cảnh báo nhắc Sales & Kế toán khi khoản thanh toán sắp tới hạn hoặc vừa chuyển sang quá hạn qua `in-app-notification`.

---

### Luồng 6: Nghiệp Vụ Đổi / Trả Hàng (`Sales Return / RMA`) Khép Kín Với Kho & Công Nợ

1. **Khởi tạo Phiếu Đổi/Trả (`DRAFT -> PENDING_APPROVAL`)**:
   - Tạo từ `Sales Order` ở trạng thái `PARTIAL_DELIVERED` hoặc `DELIVERED`.
   - Ràng buộc cứng: `Tổng SL yêu cầu trả cho từng dòng <= SL đã thực giao - SL đã trả các phiếu RMA trước đó` (chống trả khống vượt số đã mua).
   - Chọn Hình thức xử lý: **(a) Trả hàng giảm trừ Công nợ (`CREDIT_NOTE`)**, **(b) Trả hàng hoàn tiền mặt/CK (`REFUND`)**, hoặc **(c) Đổi sản phẩm khác (`EXCHANGE` — sinh 1 đơn giao bù mới)**.
   - **Giá trị chấp nhận trả**: hỗ trợ cấu hình `restocking_fee` (phí khấu trừ/tái nhập) và `accepted_return_amount` khi chốt duyệt; số lượng vật lý nhập lại kho có thể khác giá trị được cấn trừ.
   - Phê duyệt qua module `workflow` theo quy định công ty (kết quả `APPROVED` hoặc `REJECTED`).
2. **Liên thông Nhập Lại Kho (`APPROVED_WAIT_INVENTORY -> STOCK_RECEIVED`)**:
   - Sau khi RMA được duyệt, module `crm` gửi yêu cầu in-process sang module `inventory` tạo **Phiếu Nhập Trả Lại (loại phiếu `RETURN_IN`, `reference_type = SALES_RETURN`)** — giữ đúng `Serial/IMEI` hoặc `Lot` gốc đã giao nếu SKU quản lý theo Lô/Serial. Contract in-process (API/outbox) do Architect chốt với module `inventory` ở bước 06 (có thể mở rộng contract đề xuất `InventoryReservationApi` hoặc bổ sung API phiếu nhập — `PROPOSED`).
   - Khi Thủ kho kiểm đếm/QC thực tế (hàng nguyên vẹn vào kho chính hoặc hàng hỏng vào khu `QUARANTINE`) và ghi sổ phiếu `RETURN_IN`: module `inventory` phát event outbox **`inventory.voucher.posted`** với **`inventory.voucher_type = RETURN_IN`** (đi qua `ModuleEventPublisher` -> `module_outbox_events`); module `crm` chuyển trạng thái `STOCK_RECEIVED` khi nhận event hợp lệ, idempotent theo `event_id`.
3. **Tự Động Cấn Trừ Công Nợ / Hoàn Tiền / Đổi Hàng (`COMPLETED`)**:
   - Ngay khi Kho xác nhận đã nhận lại hàng, module `crm` ghi 1 dòng **`RETURN_CREDIT`** âm nợ vào `Customer Receivable Ledger` theo đúng số lượng & đơn giá được chấp nhận trả (sau `restocking_fee` nếu có), hoàn trả lại `Remaining Credit` cho Khách hàng; với `REFUND` ghi nhận đề nghị/phiếu hoàn tiền tương ứng; với `EXCHANGE` sinh đơn giao bù theo cấu hình.
   - Chỉ ghi giảm nợ/hoàn tiền **sau khi** kho xác nhận nhận hàng (`inventory.voucher.posted`/`RETURN_IN`); không giảm nợ trước khi thu hồi được hàng (xem `BR-C11`, `BR-C22`).

```mermaid
stateDiagram-v2
    [*] --> DRAFT: Lập Phiếu Trả hàng từ Đơn đã giao
    DRAFT --> PENDING_APPROVAL: Gửi duyệt (module workflow)
    PENDING_APPROVAL --> REJECTED: Từ chối
    PENDING_APPROVAL --> APPROVED_WAIT_INVENTORY: Đã duyệt - Gửi yêu cầu nhập trả RETURN_IN (in-process)
    APPROVED_WAIT_INVENTORY --> STOCK_RECEIVED: Kho xác nhận nhận hàng (inventory.voucher.posted, voucher_type=RETURN_IN)
    STOCK_RECEIVED --> COMPLETED: Cấn trừ Công nợ CREDIT_NOTE / Hoàn tiền REFUND / Sinh đơn giao bù EXCHANGE
    COMPLETED --> [*]
```

---

### Luồng 7: Lịch Sử Tương Tác (`Activities`), Chăm Sóc & Ticket Khiếu Nại / Bảo Hành (`SLA`), CSAT

1. **Dòng Thời Gian Tương Tác Thống Nhất (`Activity Timeline` & `Follow-up Tasks`)**:
   - Gắn thống nhất trên `Lead`, `Customer Account`, `Opportunity`, `Ticket`: Ghi log Cuộc gọi, Email, Ghi chú nội bộ (`@mention` đồng nghiệp), Lịch họp và **Check-in Gặp khách (lưu vị trí/ảnh/nội dung trên Mobile Ionic cho Sales thị trường)**.
   - Nhắc việc `Follow-up Task` quá hạn hiển thị nổi bật trên Dashboard cá nhân & `in-app-notification`.
2. **Quản Lý Ticket Hỗ Trợ / Khiếu Nại / Bảo Hành & `SLA`**:
   - Tiếp nhận Ticket gắn với `Customer Account`, tùy chọn gắn `Sales Order` hoặc `Serial/IMEI` sản phẩm lỗi.
   - Phân loại Mức độ ưu tiên (`LOW`, `MEDIUM`, `HIGH`, `URGENT`) để tự động gán **Chính sách SLA**:
     - `First Response SLA` (Thời gian phản hồi lần đầu, VD: `2 giờ` với `HIGH`).
     - `Resolution SLA` (Thời gian giải quyết dứt điểm, VD: `24 giờ` với `HIGH`).
   - **Cơ chế Tạm dừng đồng hồ SLA (`SLA Pause`)**: Khi chuyển trạng thái sang **`WAITING_CUSTOMER`** (chờ khách gửi thêm thông tin/hình ảnh), đồng hồ SLA tạm dừng và tự chạy tiếp khi khách phản hồi hoặc nhân viên mở lại trạng thái `IN_PROGRESS`.
   - Cảnh báo qua `in-app-notification` khi SLA đạt `75%` (Sắp vi phạm) và `100%` (Vi phạm SLA — leo thang lên Trưởng bộ phận CSKH/Quản lý Chi nhánh).
3. **Khảo Sát Mức Độ Hài Lòng (`CSAT`) Sau Khi Đóng Ticket**:
   - Sau khi Ticket chuyển sang trạng thái đóng (`CLOSED`), hệ thống gửi khảo sát CSAT (nội bộ hoặc công khai qua module `form` hiện hữu) đến người liên hệ/khách hàng; lưu **điểm số** và **nhận xét** gắn Ticket/Customer Account.
   - Báo cáo CSAT theo Nhân viên/Nhóm/Chi nhánh/Kỳ; không bắt buộc nếu tenant tắt cấu hình CSAT (xem `BR-C23`).

---

### Luồng 8: Ma Trận Phê Duyệt CRM (`DOA / SoD`) & Kiến Trúc Lưu Vết Kiểm Toán 4 Tầng (`Immutable Audit Trail & CRM Lineage`)

Mọi thao tác nhạy cảm về giá bán, chiết khấu, hạn mức tín dụng, hợp đồng, đổi trả `RMA`, gộp khách hàng và chuyển quyền sở hữu (`Reassign`) trong module `crm` đều đi qua **Ma trận Phê duyệt (module `workflow` — Sprint 08, in-process)** kết hợp kiểm soát **Bất kiêm nhiệm (`Segregation of Duties — SoD`)** và lưu vết **4 tầng bất biến**:

```mermaid
flowchart LR
    S["Sales Rep hoac CSKH (Maker)"] --> SOD["Kiem tra Bat kiem nhiem (SoD Guard)"]
    SOD -->|"Trung Maker = Approver"| STOP["Chan thao tac (403 SOD_VIOLATION)"]
    SOD -->|"Hop le (Khac nguoi)"| WF["Module workflow (DOA CRM, in-process)"]
    WF -->|"Approve / Reject / Delegate"| AUD["4-Layer Immutable CRM Audit"]
    S -->|"Sua Credit Limit / Owner / Merge"| BAF["Tang 2: Field Before/After Diff"]
    WF --> LOG1["Tang 1: Approval History Log"]
    WF --> LIN3["Tang 3: Lead-to-Order-to-RMA Lineage"]
    WF --> LED4["Tang 4: Append-Only AR Ledger"]
    LOG1 --> AUD
    BAF --> AUD
    LIN3 --> AUD
    LED4 --> AUD
```

1. **Ma Trận Phê Duyệt CRM (`DOA`) & Nguyên Tắc Bất Kiêm Nhiệm (`SoD`)**:

| Đối tượng / Thao tác nhạy cảm | Luồng duyệt `DOA` (module `workflow`) | Quy tắc Bất kiêm nhiệm (`SoD`) & Điều kiện bắt buộc |
| :--- | :--- | :--- |
| **Gộp trùng Khách hàng (`Customer Merge`) & Chuyển Quyền sở hữu (`Lead/Account Reassign` hàng loạt)** | Trưởng nhóm Kinh doanh / Quản lý Chi nhánh duyệt | `Sales Rep` không tự ý cướp/chuyển Khách hàng của đồng nghiệp hoặc tự gộp Account có phát sinh công nợ. |
| **Sửa Dữ liệu Tài chính Khách hàng Nhạy cảm** *(Hạn mức `Credit Limit`, MST, Điều khoản TT, Mở `Blacklist`, Chính sách giá riêng)* | **Maker -> Checker** (Kế toán Công nợ / CFO hoặc Kế toán trưởng duyệt 2 mắt) | Cấm `Sales Owner` tự nâng `Credit Limit` hoặc nới điều khoản nợ cho khách mình phụ trách (`Maker != Checker`). |
| **Báo giá / Đơn hàng Chiết khấu vượt khung (`Discount Override`)** | Duyệt theo bậc % chiết khấu (`Trưởng nhóm Kinh doanh / Quản lý Chi nhánh -> Giám đốc KD / CFO / Kế toán trưởng`) | `Discount Approver != Sales Owner` tạo Báo giá/Đơn hàng. |
| **Vượt Hạn mức Công nợ (`Credit Override`) & Hủy Đơn đã Giữ hàng** | Kế toán Công nợ -> CFO / Kế toán trưởng (nếu vượt trần `> %` quy định); Quản lý Chi nhánh duyệt ngoại lệ trong thẩm quyền chi nhánh | `Credit Approver != Sales Rep` lập Đơn hàng; bắt buộc ghi rõ lý do ngoại lệ & cam kết hạn thanh toán. |
| **Duyệt Hợp đồng, Đổi/Trả hàng (`RMA`), Hoàn tiền & Giảm trừ Công nợ** | Trưởng nhóm Kinh doanh/Quản lý Chi nhánh -> Kế toán trưởng / CFO / Trưởng CSKH | Người đề xuất `RMA` / Sales phụ trách (hoặc người tạo phiếu) không tự duyệt giảm trừ công nợ hay hoàn tiền. |
| **Đảo / Điều chỉnh Phiếu Thu (`Payment Receipt Reversal`)** | Kế toán trưởng duyệt | Cấm sửa/xóa Phiếu Thu đã ghi sổ; `Reversal Approver != Receipt Maker`. |
| **Tra cứu & Xuất bằng chứng kiểm toán (vai trò Kiểm toán)** | Không tham gia duyệt nghiệp vụ; chỉ đọc theo phân quyền audit | `Kiểm toán` không thể tạo/sửa/xóa giao dịch hoặc tự thay đổi cấu hình; mọi truy cập ghi audit log. |

2. **Kiến Trúc 4 Tầng Lưu Vết Kiểm Toán Bất Biến (`4-Layer Immutable Audit Trail`)**:
   - **Tầng 1 — Nhật ký Phê duyệt (`Approval History Log`)**: Ghi nhận trọn vẹn mọi quyết định `SUBMIT / APPROVE / REJECT / REQUEST_CHANGES / DELEGATE / ESCALATE` từ module `workflow` (`actor_id`, `role`, `step_no`, `decision`, `comment`, `timestamp`).
   - **Tầng 2 — Lưu vết Cấp trường Trước/Sau (`Field-Level Before/After Diff`)**: Lưu JSON snapshot Trước/Sau (`entity_type`, `entity_id`, `field_name`, `old_value`, `new_value`, `changed_by`, `changed_at`, `reason`) khi sửa `owner_id`, `credit_limit`, `payment_term`, `tax_code`, `discount_pct`, chuyển `Pipeline Stage + Lost Reason`, lịch sử **Customer Merge**, và các lần Tạm dừng/Tiếp tục đồng hồ `Ticket SLA`.
   - **Tầng 3 — Đồ thị Truy vết Chuỗi Khách hàng (`CRM Lineage Graph`)**: Kết nối bất biến chuỗi `Lead -> Customer Account -> Opportunity -> Quotation v1..vN -> Sales Order -> StockReservation / Delivery (tham chiếu module inventory in-process) -> Payment Receipt / AR Ledger -> RMA / Support Ticket`.
   - **Tầng 4 — Sổ Công nợ Phải thu Bất biến (`Append-Only AR Ledger`)**: `Customer Receivable Ledger` cấm `UPDATE/DELETE`; mọi sai sót bắt buộc ghi bút toán đảo hoặc điều chỉnh tham chiếu chứng từ gốc.

---

### Luồng 9: Tùy Biến Biểu Mẫu CRM Động Qua Module `form` Hiện Hữu Theo Tenant & Chi Nhánh (`branch_id`)

Mỗi Tenant (B2B Dự án, Bán buôn, Dịch vụ, Bán lẻ) và từng Chi nhánh kinh doanh (`branch_id` thuộc module `org-structure`, legacy package `plugins/organization`) có nhu cầu thu thập dữ liệu khách hàng, cơ hội và hậu mãi khác nhau. Toàn bộ form nhập liệu CRM kết xuất động qua **module `form` hiện hữu** (in-process API/UI; 32 loại trường qua 6 nhóm, `GRID` công thức RPN, `IMAGE_UPLOAD`, `SIGNATURE`, `Skip Logic`):

```mermaid
flowchart LR
    CTX["Mo Form CRM (tenant_id, branch_id, entity_type)"] --> RES["Phan giai 3 tang (module form in-process)"]
    RES -->|"Uu tien 1"| BR["Bieu mau Rieng Chi nhanh (Branch Override)"]
    RES -->|"Uu tien 2 (Fallback)"| TN["Bieu mau Chung Tenant (Tenant Override)"]
    RES -->|"Uu tien 3 (Mac dinh)"| SY["System Seeded Template"]
    BR & TN & SY --> HYB["Hybrid Schema Renderer (@shared sharp UI)"]
    HYB --> CORE["System Locked Core Fields (phone, email, mst, credit_limit, total)"]
    HYB --> DYN["Custom Fields + GRID + Signature -> JSONB + form_version"]
    DYN --> WF["Dung lam bien re nhanh tren module workflow"]
    DYN --> TBL["Hien thi / Loc cot dong tren @shared Sticky Table"]
    DYN --> AUD["Ghi Before/After Diff vao Audit Log Tang 2"]
```

| Nhóm Form CRM (`Entity Registry`) | Trường Lõi Hệ thống (`system_locked = true`) | Ví dụ Tùy biến Động theo Ngành / Chi nhánh (module `form`) |
| :--- | :--- | :--- |
| **`Lead Capture & Tiêu chí BANT`** | `lead_source`, `phone`, `email`, `tax_code`, `owner_id`, `branch_id` | Nhóm sản phẩm quan tâm (`MULTI_SELECT`), Ngân sách dự kiến (`CURRENCY`), Form khảo sát nhu cầu theo chiến dịch (`Skip Logic`). |
| **`Customer Account B2B/B2C & Contact`** | `customer_type`, `tax_code`, `credit_limit`, `payment_term_id`, `tier` | Hồ sơ ĐKKD (`FILE_UPLOAD`), Quy mô nhân sự/Dây chuyền (`DROPDOWN`), Thông số kỹ thuật đặc thù khách hàng (`GRID`). |
| **`Opportunity Stage Checklist`** | `pipeline_id`, `stage_id`, `expected_amount`, `probability`, `lost_reason` | Bảng chấm điểm cơ hội / Đối thủ cạnh tranh (`DROPDOWN`), Tài liệu khảo sát hiện trường (`IMAGE_UPLOAD`) bắt buộc trước khi qua bước Thương lượng. |
| **`Quotation, Sales Order & Contract`** | `customer_id`, `sku_id`, `qty`, `unit_price`, `discount`, `tax_rate`, `grand_total` | Bảng kê chi tiết hạng mục thi công/dịch vụ kèm theo (`GRID` RPN), Điều khoản bảo lãnh thực hiện (`FILE_UPLOAD`), Chữ ký xác nhận (`SIGNATURE`). |
| **`Sales Return (RMA) & Ticket SLA / CSAT`** | `order_id`, `serial_no`, `rma_reason`, `priority`, `sla_policy_id` | Ảnh/Video lỗi sản phẩm (`IMAGE_UPLOAD`), Phiếu khảo sát hài lòng `CSAT` công khai hoặc nội bộ qua module `form` sau khi đóng Ticket. |

---

### Luồng 10: Kết Xuất Báo Giá, Hợp Đồng B2B, Thông Báo Nợ `VietQR`, In Ký & Gửi Email Qua Module `document-template` Hiện Hữu

Module **`document-template` là module hiện hữu** (Sprint 16 pack đang Ready for Owner Acceptance), dùng như hạ tầng in/email của CRM qua in-process API/outbox & Drawer `?drawer=doc-output` (không xây PDF/DOCX/mail engine riêng trong `crm`):

```mermaid
flowchart LR
    ACT["Sales / Ke toan bam In / Xuat File / Gui Email tren CRM"] --> DRW["Mo Drawer ?drawer=doc-output"]
    DRW --> CTX["DocTemplate (in-process): Merge Core Fields + JSONB custom_fields_data + Milestone"]
    CTX -->|"Chua duyet Chiet khau / Credit"| WMK["Watermark: BAN NHAP / CHO DUYET (Cam xuat ban chinh thuc)"]
    CTX -->|"Da APPROVED"| QRV["Nhung QR Verify, Khung chu ky / SIGNATURE & Ma VietQR Cong no"]
    WMK & QRV --> EXP["Xuat PDF/DOCX/XLSX hoac Batch Print (Hop dong/Cong no)"]
    EXP --> MAIL["Gui Email Khách hàng + Event outbox doctpl.email.sent"]
    MAIL --> TL["Module CRM ghi log vao Customer 360 Activity Timeline (idempotent event_id)"]
```

| Chứng từ CRM | Định dạng & Năng lực module `document-template` | Ràng buộc Nghiệp vụ & Dữ liệu trộn (`Merge Fields`) |
| :--- | :--- | :--- |
| **`Báo giá (Quotation v1..vN)` & `Sales Order`** | Mẫu `A4` kế thừa 3 tầng theo Chi nhánh; xuất PDF/DOCX có bảng sản phẩm & `GRID` dự toán từ module `form`. | Báo giá/Đơn hàng đang chờ duyệt chiết khấu hoặc `Credit Override` bắt buộc đóng `Watermark = DRAFT / CHỜ DUYỆT`. |
| **`Hợp đồng Kinh tế B2B`** | Chỉnh sửa/xuất `.docx` hoặc PDF trình ký; hỗ trợ chèn ảnh chữ ký `SIGNATURE` & mã `QR Verify` đối chiếu bản gốc. | Khi in ra ký tươi, bất kỳ ai quét `QR Verify` đều xác thực được đúng số Hợp đồng, ngày hiệu lực, giá trị và hash `SHA-256`. |
| **`Đề nghị Thanh toán & Đối chiếu Công nợ (AR)`** | Tự động nhúng mã **`VietQR` động** đúng số tiền cần thu/đợt `Milestone` + nội dung chuyển khoản định danh; hỗ trợ `Batch Mail-Merge` nhắc nợ đầu tháng. | Lấy số dư thực tế từ `Customer Receivable Ledger` tránh phát thông báo nợ sai số liệu. |
| **`Biên bản Đổi / Trả hàng (RMA)`** | Kết xuất Biên bản thu hồi/bảo hành kèm ảnh lỗi `IMAGE_UPLOAD` từ module `form` & gửi Email xác nhận cho Khách hàng. | Mọi Email gửi từ `?drawer=doc-output` được module `crm` lắng nghe event outbox `doctpl.email.sent` (theo code hiện hành; cần xác nhận contract outbox với module `document-template` khi triển khai) để tự động ghi vào `Customer 360 Activity Timeline`. |

---

## 3. Bộ Quy Tắc Nghiệp Vụ (`BR-C01` – `BR-C24`)

| Mã BR | Quy tắc bắt buộc |
| :--- | :--- |
| `BR-C01` | **Cô lập Đa Tenant, RLS & Data Scope Kinh doanh**: Mọi thực thể bắt buộc lọc theo `tenant_id` từ phiên đã xác thực (GUC tenant transaction-local, schema `public` + RLS fail-closed dưới role `openerp_app`); Sales Rep mặc định chỉ thấy hồ sơ thuộc `Own / Shared`, Trưởng nhóm thấy theo `Team`, Quản lý Chi nhánh thấy theo `Branch` (`org-structure`; legacy package `plugins/organization`), Kế toán/CFO/Kiểm toán theo phân quyền `Tenant Scope`; cấm truy cập chéo ngoài phạm vi quyền hoặc đọc bảng platform-admin/toàn cục/tenant khác. |
| `BR-C02` | **Chuẩn hóa Chống Trùng Khách hàng (`Duplicate Guard`)**: Hệ thống chuẩn hóa SĐT, Email, MST và tự động kiểm tra trùng trên toàn bộ `Lead` đang mở & `Customer Account` trong Tenant trước khi tạo/chuyển đổi, bảo toàn lịch sử chủ sở hữu rõ ràng. |
| `BR-C03` | **Bảo toàn Dữ liệu khi Chuyển đổi Lead**: Thao tác `Convert Lead` phải chạy trong một transaction DB để đảm bảo `Account + Contact + Opportunity + Chuyển Activity Timeline` thành công trọn vẹn; Lead đã `CONVERTED` chuyển sang chế độ chỉ đọc. |
| `BR-C04` | **Bắt buộc Tuân thủ `Stage Guardrails`**: Mọi bước chuyển giai đoạn trên Pipeline (kể cả kéo thả Kanban) đều phải validate đủ các trường bắt buộc của giai đoạn đích và bắt buộc `lost_reason` khi đóng `CLOSED_LOST`. |
| `BR-C05` | **Kiểm tra Tồn Khả Dụng Thực Từ Module `inventory` (In-Process)**: Module `crm` tuyệt đối không tự lưu cache số tồn bán riêng làm nguồn sự thật và không đọc bảng `inventory`; mọi thao tác kiểm tra tồn trên Báo giá hoặc giữ hàng khi chốt Đơn hàng phải gọi interface in-process được công bố trong `api/` của module `inventory` (đề xuất `InventoryAvailabilityApi`/`InventoryReservationApi` — **PROPOSED**, chưa tồn tại trong code; `ReservationService` nội bộ không được import chéo). Package `api/` hiện tại của `inventory` chỉ có enum/support/error code, vì vậy Architect phải chốt contract in-process ở bước 06 trước khi Dev gọi; khi module `inventory` tắt phải fail-closed `403 MODULE_DISABLED_FOR_TENANT`. |
| `BR-C06` | **Bất biến Báo giá Đã Gửi & Versioning**: Báo giá đã chuyển trạng thái `SENT` hoặc `ACCEPTED` không được sửa đè làm mất nội dung gửi khách; thay đổi giá/số lượng bắt buộc tạo phiên bản mới (`Revision`). |
| `BR-C07` | **Kiểm soát Hạn Mức Công Nợ Có Khóa Đồng Thời (`Credit Concurrency`)**: Khi xác nhận `Sales Order`, phải khóa `Customer Credit Snapshot` (`SELECT FOR UPDATE` theo `customer_id`) để cộng kiểm tra `Open Receivable + Pending Exposure + Order Total <= Credit Limit`, chặn 2 đơn xác nhận song song cùng vượt hạn mức. |
| `BR-C08` | **Trình tự Hủy Đơn Gắn Kho An Toàn**: Chỉ được hủy trực tiếp `Sales Order` khi `delivered_qty == 0` (đồng thời gọi in-process nhả `StockReservation` sang module `inventory`, event `inventory.reservation.released`). Khi đã giao hàng >= 1 phần, cấm hủy ngang; phải xử lý trả hàng qua luồng `RMA` hoặc đóng phần dư chưa giao. |
| `BR-C09` | **Sổ Công Nợ Phải Thu Bất Biến (`AR Ledger`)**: Cấm sửa/xóa trực tiếp dòng đã ghi trên `Customer Receivable Ledger` hoặc `Payment Receipt` đã chốt; sai sót phải lập bút toán Điều chỉnh / Hủy tham chiếu. |
| `BR-C10` | **Khớp Toàn Vẹn Đổi/Trả Hàng (`RMA Cap`)**: Tổng số lượng hàng trả của tất cả phiếu RMA không bị từ chối trên cùng 1 `Sales Order` không bao giờ vượt quá tổng `delivered_qty` thực tế từ Kho. |
| `BR-C11` | **Giảm trừ Công nợ Trả hàng Chỉ Sinh Sau Khi Kho Nhận Hàng**: Việc ghi nhận giảm trừ nợ (`RETURN_CREDIT`) hoặc hoàn tiền chỉ kích hoạt sau khi nhận event outbox **`inventory.voucher.posted`** với **`inventory.voucher_type = RETURN_IN`** xác nhận hàng đã nhập lại kho từ module `inventory`, tránh giảm nợ trước khi thu hồi được hàng. |
| `BR-C12` | **Tính Toán SLA Chính Xác Theo Giờ Làm Việc & Trạng thái Chờ Khách**: Bộ đếm SLA Ticket tự động tạm dừng khi trạng thái là `WAITING_CUSTOMER` và chỉ cảnh báo/leo thang theo khung giờ làm việc cấu hình của Tenant (VD: T2–T6 08:00–17:30 hoặc 24/7). |
| `BR-C13` | **Kiểm soát Chiết khấu & Duyệt Ngoại lệ Qua Module `workflow`**: Cấm viết cây phê duyệt ad-hoc; mọi luồng duyệt chiết khấu vượt khung, duyệt vượt hạn mức công nợ (`Credit Override`) và duyệt `RMA`/hợp đồng/đảo phiếu thu đều gọi thống nhất qua module `workflow` (in-process API/outbox). |
| `BR-C14` | **Liên Thông Liên Module Chuẩn Hợp Đồng (In-Process)**: Mọi giao tiếp giữa `crm` và `inventory`, `org-structure`, `catalog`, `employee`, `workflow`, `in-app-notification`, `document-template` dùng interface CDI công bố trong package `api/` (DTO record định kiểu, không lộ `@Entity`, cùng transaction JTA) hoặc event in-process qua `ModuleEventPublisher` + `module_outbox_events` (idempotent `event_id`); cấm REST nội bộ, cấm RPC/broker nội bộ, cấm `/api/v1/internal/*`, cấm import `entity`/`repository`/`service`/`resource` nội bộ module khác, cấm fix cứng `size = 100` (phải phân trang chuẩn hoặc `pageThrough`). |
| `BR-C15` | **Bất Kiêm Nhiệm Phê Duyệt CRM (`Segregation of Duties — SoD`)**: Engine phê duyệt bắt buộc đối chiếu `actor_id`: *(a)* `Sales Rep` không tự duyệt `Discount Override`, `Credit Override`, `Customer Merge` hay tự `Reassign` khách hàng của người khác; *(b)* thay đổi `Credit Limit`, `Payment Term`, mở `Blacklist` và Đảo Phiếu Thu phải qua duyệt 2 mắt (`Maker-Checker` Kế toán/CFO/Kế toán trưởng); *(c)* Sales phụ trách/người tạo `RMA` không tự duyệt giảm trừ công nợ/hoàn tiền `RMA`; *(d)* Quản lý Chi nhánh chỉ duyệt trong phạm vi chi nhánh, Kiểm toán chỉ đọc không duyệt. |
| `BR-C16` | **Lưu Vết Kiểm Toán 4 Tầng Bất Biến (`Immutable Audit & Lineage`)**: Mọi thay đổi trường nhạy cảm (`owner_id`, `credit_limit`, `discount_pct`, `pipeline_stage`, `sla_pause`, `customer_merge`), mọi quyết định `workflow` và chuỗi liên kết `Lead -> Quote v1..vN -> SO -> StockReservation (in-process inventory) -> AR -> RMA` đều ghi bất biến và mở được trong Drawer `Audit & Lineage` (cấm `UPDATE/DELETE` bảng log & `AR Ledger`). |
| `BR-C17` | **Bảo Vệ Trường Lõi CRM & Đa Phiên Bản Form Builder (`Hybrid Form Schema`)**: Biểu mẫu `Lead/Customer/Opportunity/Quotation/Order/Contract/RMA/Ticket` kết xuất qua module `form` hiện hữu (in-process API/UI); các trường lõi (`tax_code`, `credit_limit`, `sku_id`, `qty`, `unit_price`, `discount`, `grand_total`) khóa `system_locked = true`; dữ liệu mở rộng lưu `custom_fields_data` (`JSONB`) gắn `(form_id, form_version)`. |
| `BR-C18` | **Kế Thừa Form 3 Tầng (`System -> Tenant -> Branch`) & Liên Thông Workflow/Table**: Phân giải form theo `branch_id` -> `tenant_id` -> `System Default`; trường động dùng được làm biến điều kiện rẽ nhánh trên module `workflow` (VD: điều kiện duyệt theo ngành/dự án đặc biệt), bật cột lọc trên `@shared/*` Sticky Table và ghi Before/After Diff vào Audit Log. |
| `BR-C19` | **Ủy Quyền Kết Xuất Báo Giá, Hợp Đồng, Công Nợ `VietQR` & Gửi Email Sang Module `document-template`**: Toàn bộ in/xuất `PDF/DOCX/XLSX` (`Quotation`, `Sales Order`, `Contract`, `AR Statement + VietQR`, `RMA`) và gửi Email Khách hàng bắt buộc thực hiện qua module `document-template` hiện hữu (in-process API/outbox) và Drawer `?drawer=doc-output`; chứng từ chưa duyệt chiết khấu/`Credit Override` chỉ cho phép xuất kèm `Watermark`; mọi lượt gửi Email thành công ghi vào `Customer 360 Activity Timeline` qua event outbox `doctpl.email.sent` (contract cần xác nhận với module khi triển khai). |
| `BR-C20` | **Direct Sales Path (Q1)**: Khách hàng hiện hữu được tạo thẳng `Opportunity` / `Quotation` / `Sales Order` không qua `Lead`; bắt buộc chọn đúng `Customer Account`/`Contact` hiện có, kiểm tra trùng và ngữ cảnh khách hàng, không tự tạo bản ghi khách trùng; mọi thao tác ghi audit (actor, thời điểm, khách hàng, chứng từ nguồn). Nhánh `Lead` vẫn tùy chọn theo cấu hình tenant. |
| `BR-C21` | **Pre-order / Backorder (Q5)**: Chỉ bật khi tenant cấu hình; khi thiếu khả dụng, mặc định chặn xác nhận đơn; nếu tenant bật Pre-order/Backorder thì cho xác nhận **không giữ hàng ngay**, lưu trạng thái chờ hàng, cảnh báo rủi ro thiếu hàng, không tạo cam kết tồn kho ảo và không đánh dấu đã giữ; khi hàng về phải qua bước giữ hàng thực tế trước khi xuất giao. |
| `BR-C22` | **RMA Settlement (Credit Note / Refund / Exchange & Restocking Fee)**: RMA hỗ trợ 3 hình thức `CREDIT_NOTE` (giảm trừ công nợ), `REFUND` (hoàn tiền), `EXCHANGE` (sinh đơn giao bù); hỗ trợ `restocking_fee`/`accepted_return_amount` theo duyệt; chỉ ghi giảm nợ/hoàn tiền sau khi kho xác nhận nhận hàng (`inventory.voucher.posted` với `RETURN_IN`); `EXCHANGE` sinh đơn giao bù liên kết RMA gốc và không tự động giảm nợ nếu không có phần giá trị được hoàn/giảm trừ. |
| `BR-C23` | **CSAT Sau Đóng Ticket**: Sau khi Ticket đóng, gửi khảo sát CSAT theo cấu hình tenant; lưu điểm số và nhận xét gắn Ticket/Customer Account; báo cáo CSAT theo nhân viên/nhóm/chi nhánh/kỳ; không bắt buộc nếu tenant tắt cấu hình CSAT; không sửa/xóa kết quả CSAT đã ghi (chỉ điều chỉnh có lịch sử/audit). |
| `BR-C24` | **Lưu Người Giới Thiệu — Referral (chỉ lưu thông tin, Owner-confirmed 2026-12-22)**: Lead/Customer Account lưu `referrer_type` (`NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER`, mặc định `NONE`) cùng `referrer_employee_id`, `referrer_account_id`, `referrer_name`, `referrer_phone`, `referrer_note`. `NONE` xóa tham chiếu; `EMPLOYEE` yêu cầu nhân viên tồn tại/đang hoạt động và thuộc phạm vi dữ liệu người dùng; `CUSTOMER` yêu cầu Customer Account cùng tenant, thuộc phạm vi dữ liệu và không tự giới thiệu chính mình; `OTHER` bắt buộc `referrer_name`. Mọi tạo/đổi ghi Before/After Diff vào audit; khi Convert Lead, `CREATE_ACCOUNT` sao chép thông tin người giới thiệu sang Account mới, `MERGE_ACCOUNT` giữ người giới thiệu hiện hữu của Account (chỉ điền khi Account chưa có và ghi audit); **không** tính hoa hồng, không tạo công thức/phiếu/ledger hoa hồng trong Sprint 14 (out-of-scope phase sau). |

---

## 4. Phân Tích 13 Tình Huống Biên Quan Trọng (`Edge Cases`: `EC-01` – `EC-13`)

| STT | Tình huống biên (Edge Case) | Cách xử lý chuẩn hóa |
| :--- | :--- | :--- |
| `EC-01` | **2 nhân viên kinh doanh cùng lúc bấm Xác nhận 2 Đơn hàng cho 1 Khách hàng sắp chạm trần Hạn mức Công nợ** | Nhờ khóa hàng `SELECT FOR UPDATE` trên `Customer Credit Snapshot` theo `customer_id`, Đơn A xác nhận thành công trước làm tăng `Pending Exposure`; Đơn B chạy ngay sau thấy `Remaining Credit` không đủ -> bị chặn hoặc chuyển sang luồng `Credit Override`. |
| `EC-02` | **Đơn hàng đã chốt (`CONFIRMED` & đã giữ hàng Kho) nhưng bị Khách hàng hủy gấp khi Kho đang đóng gói** | Nếu Kho chưa ghi sổ Phiếu Xuất: `crm` gọi in-process nhả giữ hàng (`InventoryReservationApi.release` PROPOSED), Kho hủy/dừng picking và nhận notification khẩn. Nếu Kho vừa ghi sổ trước đó vài giây: `crm` nhận event outbox `inventory.voucher.posted` (voucher type `DELIVERY_OUT`), khóa thao tác Hủy đơn và chuyển Sales sang tạo phiếu Thu hồi / Trả hàng `RMA`. |
| `EC-03` | **Đã chốt Đơn hàng CRM nhưng Kho giữ hàng thất bại giữa chừng do có giao dịch kho khác vừa lấy mất chiếc cuối** | Nếu bước giữ hàng in-process từ module `inventory` (contract `PROPOSED`/được công bố) trả `ERR_INSUFFICIENT_AVAILABLE_STOCK`, giao dịch `Confirm Sales Order` rollback hoàn toàn phần `Pending Exposure` công nợ (tránh treo nợ ảo) và hiển thị tồn kho của các chi nhánh khác cho Sales xử lý (hoặc dùng Q5 Pre-order/Backorder nếu tenant bật và hàng chờ được xác nhận theo cấu hình). |
| `EC-04` | **Chuyển đổi Lead từ một Khách hàng cũ quay lại mua tiếp (MST hoặc SĐT đã có sẵn trên `Customer Account`)** | Khi bấm `Convert Lead`, UI mặc định chọn chế độ **Gắn vào `Customer Account` hiện hữu** -> giữ nguyên công nợ & lịch sử cũ của công ty đó, chỉ thêm `Contact` mới (nếu khác người liên hệ) và tạo `Opportunity` mới; khách hàng hiện hữu cũng có thể dùng direct sales path Q1. |
| `EC-05` | **Một Đơn hàng giao làm 3 đợt (`Partial Delivery`) và Khách thanh toán rải rác không khớp từng đợt** | Hệ thống theo dõi `delivered_qty` theo tiến độ Kho ở cấp từng dòng Đơn hàng (từ event `inventory.voucher.posted`), tách độc lập với tiến độ `Payment Milestones` trên Hợp đồng/Đơn hàng; Kế toán phân bổ tiền thu từ `Payment Receipt` theo thứ tự FIFO đơn cũ nhất hoặc chỉ định đích danh từng đợt. |
| `EC-06` | **Khách hàng trả lại hàng nhiều lần trên cùng 1 Đơn hàng (Mua 10, lần 1 trả 2, lần 2 trả 3)** | Mỗi lần tạo RMA kiểm tra `Max Returnable = Delivered - Sum(Active/Completed RMA Qty)` trên từng line item; đảm bảo lần 2 tối đa chỉ trả được `10 - 2 = 8`, tổng trả không vượt quá số đã nhận. |
| `EC-07` | **Khách trả hàng bị hư hỏng bao bì nên chỉ đồng ý hoàn 80% giá trị (`Restocking Fee` / Khấu trừ)** | Cho phép cấu hình `accepted_return_amount` / `restocking_fee` trên Phiếu RMA khi chốt duyệt; Kho vẫn nhập lại đúng số lượng vật lý (có thể đưa vào khu QC), còn Sổ Công nợ ghi nhận đúng giá trị cấn trừ sau khấu trừ phí; với `REFUND` hoàn đúng số tiền sau phí, với `EXCHANGE` sinh đơn giao bù theo phần giá trị được chấp nhận. |
| `EC-08` | **Cần sửa hoặc thay thế Báo giá sau khi đã gửi cho Khách (`Revision Control`)** | Không sửa đè bản `v1`; tạo bản `v2` sao chép toàn bộ dòng sản phẩm -> `v1` chuyển thành `SUPERSEDED` (chỉ đọc). Khi `v2` được chuyển sang `Sales Order`, các phiên bản chưa chốt khác thuộc cùng Opportunity tự khóa không cho chốt trùng 2 đơn từ 1 cơ hội (trừ khi bật tùy chọn nhiều đơn/cơ hội). |
| `EC-09` | **Nhân viên kinh doanh nghỉ việc hoặc chuyển nhóm (module `employee` offboard)** | Không làm gãy dữ liệu lịch sử; Quản lý/Quản lý Chi nhánh chọn nhiều Lead/Customer/Opportunity trên Data Table -> Dùng **Context Menu chuột phải / Bulk Action -> Chuyển quyền phụ trách (`Reassign Owner`)** sang nhân viên mới trong 1 thao tác; mọi thay đổi ghi Before/After Diff + Approval History. |
| `EC-10` | **Khách hàng liên tục hỏi qua lại kéo dài trên Ticket khiến bộ đếm SLA sắp hết giờ** | Nhân viên CSKH chuyển Ticket sang trạng thái **`WAITING_CUSTOMER`** khi đã gửi câu hỏi phản hồi cho khách -> Đồng hồ SLA tự động tạm dừng (`Paused`) và lưu tổng thời gian tạm dừng để tính toán `Net SLA` công bằng cuối tháng. |
| `EC-11` | **Pre-order / Backorder thiếu hàng kéo dài (Q5)** | Đơn ở trạng thái chờ hàng không được đánh dấu đã giữ hàng và không tạo cam kết tồn kho ảo; hệ thống cảnh báo rủi ro cho Sales/Quản lý, theo dõi tuổi chờ hàng, nhắc khi hàng về để thực hiện giữ hàng thực tế; khách có thể hủy phần chưa giữ theo chính sách, không phát sinh công nợ `Pending Exposure` cho phần chưa có cam kết. |
| `EC-12` | **RMA có hoàn tiền/đổi hàng/khấu trừ phức tạp hoặc phát sinh khiếu nại CSAT sau đóng Ticket** | RMA ghi rõ hình thức `CREDIT_NOTE`/`REFUND`/`EXCHANGE` và `restocking_fee`/`accepted_return_amount`; chỉ ghi giảm nợ/hoàn tiền sau khi kho xác nhận nhận hàng (`inventory.voucher.posted`/`RETURN_IN`); `EXCHANGE` sinh đơn giao bù liên kết RMA gốc. Khiếu nại CSAT sau đóng Ticket được ghi nhận vào Ticket/CSAT report, không sửa trực tiếp điểm đã lưu mà điều chỉnh có lịch sử/audit và chuyển CSKH/Quản lý xử lý. |
| `EC-13` | **Người giới thiệu không hợp lệ/ngoài phạm vi hoặc bị ngừng hoạt động sau khi lưu (Referral)** | Khi chọn mới/đổi người giới thiệu, API validate theo loại và data scope; từ chối toàn bộ thao tác (không ghi một phần) với 400 `CRM_REFERRER_INVALID`, 403 `CRM_DATA_SCOPE_DENIED` hoặc 422 `CRM_REFERRER_SELF_REFERENCE`. Nếu nhân viên/khách được chọn sau đó ngừng hoạt động/bị lưu trữ, bản ghi giữ snapshot `referrer_name`/ID lịch sử, UI hiển thị tên snapshot kèm nhãn i18n "Không còn hiệu lực"; không tự xóa/cập nhật lại lịch sử và không phát sinh hoa hồng. |

---

## 5. Danh Sách 32 User Stories (`US-S14-01` – `US-S14-32`)

### Nhóm A: Lead, Khách Hàng 360 & Tương Tác (`Customer Management`)
- **`US-S14-01`** (*Telesales / Sales*): Tạo mới/Import `Lead`, nhận cảnh báo trùng lặp tức thì theo `MST / SĐT / Email` trước khi lưu trùng.
- **`US-S14-02`** (*Quản trị CRM*): Cấu hình quy tắc phân bổ `Lead` tự động (`Round-Robin` / Theo khu vực) và thời hạn thu hồi SLA nếu chưa tương tác.
- **`US-S14-03`** (*Sales Rep*): Chuyển đổi `Lead` (`Convert`) thành `Customer Account` (tạo mới hoặc gộp hồ sơ sẵn có) + `Contact` + `Opportunity` giữ nguyên lịch sử chăm sóc.
- **`US-S14-04`** (*Sales Rep / CSKH*): Xem toàn cảnh **Customer 360** (Nested Route `/apps/crm/customers/:id/overview` hoặc child route tương đương) gồm thông tin B2B/B2C, danh bạ `Contacts`, địa chỉ giao hàng, lịch sử tương tác, đơn hàng, công nợ và Ticket bảo hành tại 1 nơi.
- **`US-S14-05`** (*Sales Rep Mobile/Desktop*): Ghi nhận lịch sử Cuộc gọi, Ghi chú, Lịch hẹn và Check-in gặp khách trên Mobile Ionic; đặt Task nhắc việc follow-up.

### Nhóm B: Cơ Hội Pipeline, Bảng Giá & Báo Giá (`Sales Execution`)
- **`US-S14-06`** (*Quản trị CRM*): Thiết lập nhiều `Pipeline`, cấu hình % xác suất thắng theo từng bước và quy tắc bắt buộc trường thông tin (`Stage Guardrails`).
- **`US-S14-07`** (*Sales Rep*): Kéo/thả Cơ hội trên bảng **Kanban Pipeline** (đồng bộ URL) hoặc lọc trên Data Table; xem dự báo doanh số trọng số (`Weighted Forecast`).
- **`US-S14-08`** (*Quản lý Kinh doanh*): Thiết lập Bảng giá (`Price List`) theo nhóm/hạng khách hàng và khoảng thời gian khuyến mãi.
- **`US-S14-09`** (*Sales Rep*): Lập Báo giá (`Quotation`), tra cứu trực tiếp **Tồn khả dụng (`Available Qty`)** từng kho từ module `inventory` qua interface in-process được công bố/đề xuất, sinh nhiều phiên bản (`Revision`) khi đàm phán.
- **`US-S14-10`** (*Trưởng nhóm / Quản lý / CFO*): Nhận thông báo và phê duyệt Báo giá chiết khấu vượt ngưỡng thông qua module `workflow` (in-process API/outbox).

### Nhóm C: Đơn Hàng, Hạn Mức Công Nợ & Phối Hợp Kho (`Order & Credit Control`)
- **`US-S14-11`** (*Sales Rep*): Chuyển đổi Báo giá (hoặc tạo thẳng cho khách cũ theo Q1) thành **Đơn đặt hàng (`Sales Order`)** và xác nhận giữ hàng tự động sang module `inventory` (in-process).
- **`US-S14-12`** (*Kế toán Công nợ / CFO*): Thiết lập **Hạn mức Công nợ (`Credit Limit`)** cho từng khách hàng; hệ thống tự động chặn hoặc đẩy xin duyệt `Credit Override` khi đơn hàng vượt hạn mức khả dụng.
- **`US-S14-13`** (*Sales Rep / Điều phối*): Theo dõi trạng thái giao hàng thời gian thực (`Pending -> Partial Delivered -> Delivered`) đồng bộ từ event `inventory.voucher.posted` (`DELIVERY_OUT`) của module `inventory` ngay trên chi tiết Đơn hàng; hủy đơn nhả giữ hàng tự động khi kho chưa xuất (in-process).

### Nhóm D: Hợp Đồng, Thanh Toán & Đổi Trả (`Contracts, AR & RMA`)
- **`US-S14-14`** (*Sales Rep / Hành chính*): Tạo Hợp đồng gắn 1 hoặc nhiều Đơn hàng, thiết lập `Payment Milestones` và nhận cảnh báo gia hạn trước ngày hết hạn.
- **`US-S14-15`** (*Kế toán Công nợ*): Ghi nhận Phiếu Thu / Thanh toán từ khách hàng, phân bổ cấn trừ vào Đơn hàng/Đợt thanh toán và xem `Sổ Công Nợ Phải Thu`.
- **`US-S14-16`** (*Kế toán / Quản lý / CFO*): Theo dõi **Báo cáo Tuổi nợ (`AR Aging`: Trong hạn, 1-30, 31-60, 61-90, >90 ngày)** và nhận cảnh báo khoản nợ quá hạn.
- **`US-S14-17`** (*CSKH / Sales Rep*): Tạo Phiếu **Đổi / Trả hàng (`RMA`)** từ Đơn đã giao, trình duyệt module `workflow`, gửi yêu cầu nhập trả (`RETURN_IN`) sang module `inventory` in-process và ghi giảm trừ công nợ khi Kho xác nhận đã nhận lại hàng qua event `inventory.voucher.posted`.

### Nhóm E: Hỗ Trợ Ticket SLA, Báo Cáo & Chuẩn Data View (`Service & UX`)
- **`US-S14-18`** (*CSKH / Bảo hành*): Tiếp nhận và xử lý Ticket gắn Khách hàng / Đơn hàng / Serial sản phẩm theo mức ưu tiên và **Chính sách SLA** (hỗ trợ tạm dừng `WAITING_CUSTOMER`).
- **`US-S14-19`** (*Quản lý CSKH / Quản lý Chi nhánh*): Nhận cảnh báo leo thang qua `in-app-notification` khi Ticket sắp vi phạm SLA và theo dõi kết quả khảo sát `CSAT` (chi tiết tạo/gửi khảo sát tại `US-S14-31`).
- **`US-S14-20`** (*Quản lý Kinh doanh / Quản lý Chi nhánh / Kiểm toán*): Xem Dashboard & Báo cáo: Phễu chuyển đổi, Lý do thắng/thua, Doanh số theo Nhân viên/Chi nhánh (cơ cấu từ `org-structure`, nhân sự từ `employee`), Doanh số thực thu vs Công nợ phải thu, và CSAT.
- **`US-S14-21`** (*Tất cả người dùng Web Desktop*): Tùy chỉnh toàn diện mọi bảng dữ liệu (`Lead`, `Customer`, `Opportunity`, `Quotation`, `Sales Order`, `Contract`, `AR Ledger`, `Ticket`): lọc đa điều kiện, sắp xếp đa cột, ẩn/hiện cột, kéo/đổi thứ tự cột, chọn số hàng/trang (mặc định **100**, lựa chọn `20/50/100/200`, UI gửi `size` tường minh) đồng bộ URL Query Params; giữ Header/Footer cố định, chỉ cuộn content.
- **`US-S14-22`** (*Tất cả người dùng Web Desktop*): Thao tác nhanh qua **Context Menu chuột phải** trên từng dòng bảng (Mở Customer 360, Ghi chú/Cuộc gọi, Chuyển đổi Lead, Tạo Báo giá, Tạo Đơn hàng, Ghi nhận Thu tiền, Chuyển người phụ trách `Reassign`); có fallback Mobile `>= 40px`.
- **`US-S14-23`** (*Sales / CSKH Mobile Ionic*): Tra cứu nhanh Customer 360, Check-in gặp khách, Xem tồn kho/Tạo Báo giá nháp, Xem tiến độ Đơn hàng & Cập nhật Ticket ngay trên Mobile (`390x844`, `>= 40px` touch target, `overflow = 0`, safe-area).
- **`US-S14-24`** (*Quản trị Tenant / Quản lý Chi nhánh*): Cấu hình linh hoạt bộ thông số CRM theo tenant (bật/tắt tầng Lead, Chính sách Duplicate Warning/Block, Ngưỡng chiết khấu cần duyệt, Chính sách vượt Hạn mức công nợ, SLA Ticket, Ma trận `DOA/SoD`, bật/tắt Pre-order/Backorder, bật/tắt CSAT), kiểm quyền và ghi audit.
- **`US-S14-25`** (*Kiểm toán / Kế toán Công nợ / Quản lý Kinh doanh*): Mở Stacked Drawer **Lịch sử Duyệt & Lưu vết (`Audit & Lineage`)** trên Customer 360, Báo giá, Đơn hàng hoặc Hợp đồng để xem Timeline phê duyệt (module `workflow`), Diff Trước/Sau khi đổi `Credit Limit`, `Sales Owner`, chiết khấu hoặc gộp khách hàng và Đồ thị Chuỗi `Lead -> Quote v1..vN -> SO -> StockReservation (in-process inventory) -> AR -> RMA`.
- **`US-S14-26`** (*Quản trị Tenant / Quản lý Chi nhánh*): Dùng Form Studio của **module `form` hiện hữu** (in-process API/UI) để tùy biến trường/section, `Skip Logic`, bảng tính `GRID`, chữ ký `SIGNATURE` trên `Lead`, `Customer`, `Opportunity`, `Quotation`, `Sales Order`, `Contract`, `RMA/Ticket` theo từng Tenant hoặc từng Chi nhánh (`branch_id`).
- **`US-S14-27`** (*Sales Rep / Kế toán Công nợ / CSKH*): Kết xuất PDF/DOCX, đóng dấu bản nháp hoặc mã `QR Verify` in trình ký, và gửi Email trực tiếp (kèm mã **`VietQR` công nợ** hoặc file Báo giá/Hợp đồng B2B/Biên bản RMA) cho Khách hàng từ Stacked Drawer `?drawer=doc-output` của **module `document-template` hiện hữu** (in-process API/outbox), với nhật ký gửi tự động lưu vào `Customer 360` qua event `doctpl.email.sent`.

### Nhóm F: Quyết Định Gap Bổ Sung (Owner-confirmed 2026-12-22 tại `CONF-S14-001` 3.0)
- **`US-S14-28`** (*Sales Rep / Quản lý Kinh doanh*): Với khách hàng hiện hữu, tạo thẳng `Opportunity` / `Quotation` / `Sales Order` không qua `Lead` (Q1), kiểm tra đúng ngữ cảnh khách hàng, chống trùng và ghi audit.
- **`US-S14-29`** (*Sales Rep / Quản lý Kinh doanh / Điều phối Kho*): Khi đơn thiếu hàng khả dụng, mặc định bị chặn; nếu tenant bật Pre-order/Backorder (Q5), xác nhận đơn không giữ hàng ngay, theo dõi trạng thái chờ hàng, cảnh báo rủi ro và không tạo cam kết tồn kho ảo.
- **`US-S14-30`** (*CSKH / Kế toán Công nợ / Quản lý*): Xử lý RMA theo 3 hình thức `CREDIT_NOTE`, `REFUND`, `EXCHANGE`, cấu hình `restocking_fee` / `accepted_return_amount`; chỉ giảm nợ/hoàn tiền sau khi kho xác nhận nhận hàng và sinh đơn giao bù khi đổi hàng.
- **`US-S14-31`** (*CSKH / Quản lý CSKH / Quản lý Chi nhánh*): Gửi khảo sát CSAT sau khi đóng Ticket, lưu điểm/nhận xét, xem báo cáo CSAT theo nhân viên/nhóm/chi nhánh/kỳ; tenant có thể tắt cấu hình CSAT.
- **`US-S14-32`** (*Sales Rep / Quản trị Hệ thống CRM / Kiểm toán*): Lưu và cập nhật người giới thiệu trên Lead/Customer Account (nhân viên, khách hàng hoặc thông tin khác — `referrer_type` + tham chiếu/tên/SĐT/ghi chú), hệ thống validate theo loại và data scope, ghi audit Before/After; người có quyền xem thấy tên/mã người giới thiệu trên Lead/Customer 360; **không** tính hoa hồng/phiếu/ledger hoa hồng.

---

## 6. Yêu Cầu Giao Diện (UI/UX), Chuẩn Data View, Context Continuity & Ma Trận Desktop vs. Mobile

> **Lưu ý phân tầng:** Các tên component (`app-*`), route, key kỹ thuật, mã màu/metric trong mục này là **tiêu chí kỹ thuật và QA**, không phải copy hiển thị người dùng. Copy hiển thị thật chỉ dùng ngôn ngữ nghiệp vụ theo Mục 6.2 và `ui_ux_standards.md` Mục 10.

### 6.1. Screen Header (Quy Chuẩn Header Màn Hình)
- Mỗi màn hình cấp trang (mọi màn module `crm` + màn quản trị module nếu mở từ CRM) có **đúng 1 `<h1>` hiển thị**; màn không có shell cũng phải đủ 1 `<h1>`; drawer dùng `<h2>` của `app-drawer`, không tính là `<h1>`.
- Bắt buộc dùng shared `app-page-header` (tách `.html`/`.ts`, không inline template); inputs ổn định: `hostId`, `titleId` (bắt buộc, forward xuống `<h1>`), `titleKey`/`titleText`, `subtitleId`/`subtitleKey`/`subtitleText` (tùy chọn, tối đa 1), `infoTooltipId`/`infoTooltipKey` (tùy chọn, chỉ khi không có subtitle), slot `[page-header-actions]`; **cấm input tên `id`**, không sinh ID ngẫu nhiên.
- **Không lặp nội dung**: trong cùng màn đang hiển thị không có 2 thành phần trùng chuỗi (sau trim, không phân biệt hoa thường, bỏ dấu câu cuối) giữa `<h1>`, subtitle, workspace-label, breadcrumb, section-bar và nhãn tab đang active; bỏ section-bar/subtitle thứ hai; breadcrumb/workspace-label chỉ giữ nếu thêm ngữ cảnh thật khác tên nav/title/module nav.
- **Kích thước**: `h1` high-density `text-sm font-semibold uppercase tracking-wider leading-5`; subtitle `text-[11px] leading-4 text-muted truncate`; header không chứa banner/đoạn mô tả dài; nút trong `[page-header-actions]` dùng `app-sharp-button size="sm" shape="sharp"`, cùng chiều cao `h-8` desktop (32px) / vùng chạm `>= 40px` mobile.
- **Phân tầng điều hướng**: giữ module tabs/sub-tabs (`app-tab-strip`/`app-section-nav`) phân tầng, `role=tab`/`aria-selected`, `aria-current`, route-driven (URL/F5/Back/Forward); active rõ không chỉ bằng màu. Trên mobile, menu layout ẩn mặc định, mở dạng off-canvas/drawer bằng nút `>= 40px`, không đẩy nội dung xuống dưới.
- **Bảo toàn header actions**: không làm mất/ẩn nhầm nút trong `[page-header-actions]` khi bọc shared; wrapper giữ tĩnh (không `@if` làm mất projection), nút render theo quyền; khi drawer mở dùng `hideActions()` hoặc trạng thái tương đương để không trùng ID/hành động.
- **Tiêu chí QA đo được**: ở `1440×1000` và `390×844`, mỗi màn có số `<h1>` visible (không tính drawer overlay) = `1`, text không rỗng, `id` ổn định; `0` cặp text trùng; số subtitle + số info icon trong header `<= 1`; subtitle cao `<= lineHeight + 2px` và có `title` nếu bị truncate; `0` raw i18n key, `0` emoji, `0` `console.error`, `overflow = 0`.

### 6.2. Information Copy (Nội Dung Thông Tin Người Dùng)
- **Chỉ nội dung nghiệp vụ người dùng cuối**: label, placeholder, hint, tooltip, `title`, `aria-label`, `aria-describedby`, subtitle, thông báo lỗi/thành công/empty/confirm/toast, badge/trạng thái, nội dung icon info phải trả lời "người dùng cần biết gì để làm đúng việc này" (ý nghĩa trường/màn, điều kiện nghiệp vụ, hệ quả thao tác, bước tiếp theo); ngắn gọn 1 câu, khuyến nghị `<= 140` ký tự; không đoạn văn, không lặp label, không mô tả quy tắc giao diện (cuộn/header/footer/cột/nút).
- **Cấm tuyệt đối thuật ngữ kỹ thuật/kiến trúc/lập trình trong copy UI**: route (`/settings/...`, `/apps/crm/...`), permission key (`crm:*`, `core:*`), UUID/GUID/mã kỹ thuật, JSON/XML/OOXML, stack trace, raw enum (`CONFIRMED`, `SENT`...), tên bảng/cột, endpoint/REST/API, plugin/plugin key, `tenant_id`, RLS, Redis/PostgreSQL/backup/migration, component/state/scroll/DOM/CSS/viewport, "header/footer cố định", "chỉ cuộn phần dữ liệu", "kiểm thử/test/E2E/QA/seed". Lỗi map qua i18n theo `code`, không hiển thị mã lỗi kỹ thuật hay đường dẫn.
- **Dùng shared `app-info-tooltip`** cho giải thích nghiệp vụ ngắn; icon `info` chỉ mô tả quy tắc giao diện hoặc không còn nội dung nghiệp vụ thì **đề xuất xóa icon + key** (cả `vi`/`en` và dictionary build), không thay bằng tooltip vô nghĩa.
- **Ví dụ copy nghiệp vụ đạt**: tooltip hạn mức công nợ: "Số dư nợ tối đa khách hàng được phép sử dụng trước khi cần duyệt ngoại lệ."; tooltip Pre-order: "Đơn được xác nhận trước khi có hàng; chưa giữ tồn kho đến khi hàng về."; hint `restocking_fee`: "Khoản khấu trừ khi nhận lại hàng không nguyên vẹn." (Không đưa tên field/enum/route vào copy.)
- **i18n & parity**: 100% key qua `vi.json`/`en.json` (và locale đang phát hành); sửa/xóa/thêm key đồng bộ `vi` + `en`; `npm run i18n:check` (và `--strict` khi release) đạt 100% key parity; 0 raw key/giá trị rỗng; chuyển ngôn ngữ `vi` ↔ `en` đổi đúng tooltip/hint/subtitle/placeholder.
- **Tiêu chí QA đo được**: quét static toàn bộ JSON i18n đang phát hành theo regex từ cấm Mục 10.3 của `ui_ux_standards.md` → `0` kết quả (trừ allowlist dữ liệu cột platform admin nếu có trong DES-UI); browser mở mỗi màn chính + drawer/form ở `1440×1000` và `390×844`, thu thập `innerText` + `[title]` + `[aria-label]` + `[placeholder]` → `0` chuỗi vi phạm; `0` info icon chỉ mô tả rule giao diện; `0` placeholder rỗng/nghĩa lỗi.

### 6.3. Filter/Toolbar (Bộ Lọc & Thanh Công Cụ)
- **Component dùng chung bắt buộc**: `app-filter-toolbar` (root `hostId`, `ariaLabelKey`, lưới field responsive, slot `[filter-actions]`), `app-filter-field` (label row cố định, control slot, dòng thông điệp cố định 18px), `app-filter-strip` (chip lọc nhanh 1 dòng), control chuẩn `app-sharp-input`, `app-sharp-select`, `app-date-field`, `app-month-field`, `app-catalog-picker`, `app-sharp-toggle`; cấm `<input>`/`<select>` native hoặc label ngoài tự chế trong toolbar; trong `app-filter-field`, control truyền `[reserveErrorSpace]="false"` và không truyền `label`/`error` để tránh lặp.
- **Kích thước & căn chỉnh (đo được)**: desktop `>= 640px` control cao đúng `h-8` = 32px (±1px); label row `h-4` = 16px; khoảng cách label–control `gap-1` = 4px; dòng thông điệp `h-[18px]`; tổng field = 74px (±1px) khi không lỗi; mobile `< 640px` control/button/nút icon vùng chạm `>= 40×40px` (`h-10`/`min-h-10`), 1 cột gọn; gap field–field và field–actions `gap-1.5` = 6px ±1px cả 2 chiều; field `min-w-0`.
- **Thứ tự & căn hàng**: label row phía trên → control row → dòng thông điệp/lỗi; toggle/checkbox dùng `app-filter-field` với label row phía trên, control row `min-h-10 sm:h-8` cùng baseline/hàng, cấm toggle lửng lơ; nút hành động `app-sharp-button size="sm" shape="sharp"` trong `[filter-actions]`, cao `h-8` desktop / `>= 40px` mobile, căn theo control row (top nút = top control ±1px hoặc bottom nút = bottom control ±1px); không nút nào cao/thấp hơn control quá 1px.
- **Responsive grid**: mobile 1 cột; `sm` (≥640) 2 cột; `lg` (≥1024) 3 cột; `xl` (≥1280) 4 cột (hoặc số cột cố định theo input `columns`); field rộng (ô tìm kiếm) được `span 2` nếu ghi rõ; cấm field tràn cột.
- **Mobile filter gọn (không ép bảng)**: toolbar nhiều filter trên mobile mặc định thu gọn bằng toggle có ID ổn định + trạng thái URL (`?filters=1`) nếu cần; khi mở controls vẫn `>= 40px`/thẳng cột/overflow 0; khi gọn vùng bảng/dữ liệu còn tối thiểu 200px chiều cao.
- **Không tràn ngang & URL**: `document.documentElement.scrollWidth <= window.innerWidth` (`overflow = 0`); mọi phần tử toolbar có `right <= toolbar.right + 1px`; filter/search/sort đồng bộ URL (Mục 6.6); giữ stable ID (`crm-<screen>-filter-<key>`, `crm-<screen>-filters`); 100% i18n, focus ring rõ, `0 console.error`.
- **Tiêu chí QA đo được**: đo bounding box ở `1440×1000` & `840×700`: control cùng hàng `height` 32±1px, `top` ±1px, label `top` ±1px, nút actions 32±1px căn control ±1px, gap 6px ±1px; mobile `390×844`: mọi control/button/nút icon `rect.height >= 40` (nút icon `width >= 40`, `height >= 40`), không phần tử bị cắt (`rect.right <= viewportWidth`); filter state giữ F5/Back/Forward.

### 6.4. Form & Drawer (Bố Cục Form, Căn Chỉnh Trường & Drawer)

- **Lưu người giới thiệu (Referral — chỉ lưu thông tin)**: Form tạo/sửa `Lead` và `Customer Account` có trường chọn `referrer_type` (nhãn i18n, không raw enum) và vùng trường điều kiện theo loại: nhân viên (picker hiển thị tên + mã), khách hàng (picker hiển thị tên + mã), hoặc thông tin khác (`referrer_name` bắt buộc, `referrer_phone`, `referrer_note`); `NONE` ẩn/xóa tham chiếu; lỗi validation hiển thị một nơi dưới field, không xô lệch layout; mọi field có stable ID riêng; Customer 360/table hiển thị người giới thiệu dạng tên + mã, fallback nhãn "Không còn hiệu lực" nếu người giới thiệu ngừng hoạt động; không có khu vực tính hoa hồng.
- **Component dùng chung**: `app-form-grid` (cột 1/2/3 theo breakpoint `1`; `2` = `grid-cols-1 sm:grid-cols-2`; `3` = `grid-cols-1 sm:grid-cols-2 lg:grid-cols-3`, `gap-1.5` cả 2 chiều, `items-start`), `app-form-section` (tiêu đề `<h3>` high-density + info tooltip nghiệp vụ tùy chọn, không dùng `<h1>`), `app-form-field` (field phức hợp/tùy chỉnh: label row cố định + control slot + dòng lỗi/hint 18px; không bọc thêm quanh control đã tự render field), control chuẩn `app-sharp-input`, `app-sharp-select`, `app-sharp-textarea`, `app-date-field`, `app-month-field`, `app-sharp-toggle`, `app-catalog-picker`, `app-input-group`, `app-form-actions`, `app-drawer`, `app-tab-strip`, `app-info-tooltip`.
- **Giải phẫu field thống nhất**: (1) label row cố định `h-4` = 16px: `<label [for]="controlId">` `truncate text-[11px] font-medium leading-4`, dấu `*` màu danger ngay sau label, info tooltip sau label cùng hàng; hint ngắn tối đa 1 dòng `truncate max-w-[55%]` kèm `title`, hint dài chuyển info tooltip; (2) khoảng cách label–control `gap-1` = 4px; (3) control row `h-8` = 32px (±1px) desktop, mobile vùng chạm `>= 40px` (`h-10`/`min-h-10`); readonly không mở picker/sửa; (4) dòng lỗi/hint cố định `h-[18px]` (`leading-[18px] text-[11px] truncate`), luôn dự trữ khi `reserveErrorSpace=true`; lỗi có `role="alert"`, `aria-invalid="true"`, `aria-describedby` trỏ ID lỗi.
- **Validation một nơi & không xô lệch**: mỗi lỗi chỉ hiển thị **một nơi** (lỗi field → inline dưới field; lỗi chung → vùng lỗi form), không đồng thời inline + label + toast; khi lỗi xuất hiện/biến mất, `getBoundingClientRect()` của field và các field khác không đổi (±1px); focus trường lỗi đầu; dữ liệu nhập còn nguyên. Form động, stepper, dialog/public form áp dụng cùng giải phẫu.
- **Thứ tự label/control/button/toggle/input-group**: label row → control row → dòng lỗi; toggle chiếm một field chuẩn (label row + control row `min-h-10 sm:h-8` cùng baseline, vùng chạm `>= 40×40px` mobile); `app-input-group` control + nút hành động inline cùng hàng desktop (`sm:flex-nowrap`, top/bottom lệch `<= 1px`, nút cao = control ±1px, control `min-w-0 flex-1`, nút `shrink-0`), mobile control xếp dọc, nút full-width `>= 40px`, không rớt dòng/không bị cắt.
- **Footer & Drawer**: `app-form-actions` không nền/viền/padding (giữ `Drawer Footer Invariant`), thứ tự nút **phụ/Hủy/Đóng trước → chính/Lưu/Đồng ý cuối (bên phải)**, chỉ một nút primary; footer drawer dùng `[drawer-footer]` của `app-drawer`, không gán `bg-surface`/`bg-*`/`border-t`/`p-*` bên trong `[drawer-footer]`; vùng thân drawer/`overflow-y-auto` có padding-bottom `>= 24px + safe-area` hoặc `scroll-padding-bottom` để field/nút cuối luôn cuộn tới và không bị footer che (`bottom <= footer.top - 4px`); drawer mobile trọn viewport (`390×844`, không lệch mép, tôn trọng safe-area), kiểm cả viewport thấp `911×433`; stacked drawer nhận `idPrefix`/scope để ID duy nhất; mở/đóng bằng URL `?drawer=...` (Mục 6.6), `Esc` đóng, không lạm dụng modal.
- **Tiêu chí QA đo được**: tại `1440×1000`, `840×700`, `390×844`: field cùng hàng control `height` 32±1px desktop / `>= 40px` mobile, label row `top` ±1px, control `top` ±1px, gap 6px ±1px, không field lệch/tràn cột; toggle đủ label row + control row cùng `top`/`height` ±1px; input-group nút và control cùng `top`/`height` ±1px, không rớt dòng, không `bottom > scrollContainer.bottom`; bật/tắt lỗi field không làm đổi `rect` các field (±1px), lỗi 1 nơi, `aria-invalid`/`aria-describedby` đúng, focus field lỗi đầu; footer nút cùng height ±1px, thứ tự phụ→chính, cuộn hết danh sách field/nút cuối hiển thị đầy đủ phía trên footer (`bottom <= footer.top - 4px`); `overflow = 0`, `0 console.error`, stable `#id` đủ, F5/Back/Forward giữ `?drawer=`/`?tab=`/`?step=`.

### 6.5. Context Continuity & Minimal Actions (Liên Tục Ngữ Cảnh & Tối Giản Thao Tác)
- **Phạm vi lưu**: ngữ cảnh làm việc của module CRM (bộ lọc, sắp xếp, trang, kích thước trang, chế độ xem Kanban/Table, chi nhánh/pipeline/tab đang chọn, mặc định an toàn của form tạo mới) lưu cục bộ theo `tenant_id + user_id` hiệu lực của phiên đã xác thực; **không** nhận danh tính từ URL/body client; không dùng bộ nhớ làm nguồn phân quyền — server luôn là lớp chặn cuối.
- **Key & giới hạn**: key đúng khuôn mẫu **`openerp.ctx.v1.crm.<tenantId>.<userId>`**, envelope có version/schema rõ, whitelist trường và giới hạn kích thước **`<= 2048` byte UTF-8**; **cấm** lưu token/mật khẩu/session, PII (họ tên, email, điện thoại, địa chỉ), tên khách hàng, giá trị đơn/chiết khấu/hạn mức công nợ, số lượng, lý do, serial/lô, số tham chiếu, dòng chứng từ, nội dung tìm kiếm hoặc dữ liệu nghiệp vụ nhạy cảm; storage bị chặn/đầy/dữ liệu hỏng/sai version suy giảm im lặng, không chặn màn, `0 console.error`, không xóa dữ liệu khác của người dùng.
- **URL-first**: mọi tham số URL (deep link, query param, path segment) là nguồn cao nhất; chỉ áp bộ nhớ cho khóa URL không khai báo; khi bổ sung URL từ bộ nhớ dùng `replaceUrl`/history replace (không tạo history thừa, không nháy dữ liệu cũ); không gọi API dữ liệu nghiệp vụ trước khi xác thực/resolve xong ngữ cảnh; F5, Back/Forward, deep link giữ đúng trạng thái và không kẹt vòng redirect.
- **Xác thực trước khi áp & fallback**: chỉ áp ngữ cảnh nhớ khi người dùng còn quyền, ngữ cảnh còn tồn tại/khả dụng và thuộc phạm vi được phép; giá trị sai/không quyền bỏ qua im lặng và dùng URL/mặc định; nếu backend trả lỗi forbidden tương đương (ví dụ chi nhánh/kho ngoài phạm vi) do ngữ cảnh nhớ thì xóa ngữ cảnh nhớ, bỏ tham số URL, fallback mặc định/yêu cầu chọn, tự retry tối đa **1 lần** và **không** hiển thị lỗi forbidden do bộ nhớ; deep link URL không hợp lệ vẫn giữ thông báo forbidden + nút reset hiện có nhưng không tự chuyển sang ngữ cảnh nhớ; không nới quyền/RLS. Không lộ raw key/ID kỹ thuật của context ra UI.
- **Hiển thị rõ & xóa được**: mọi màn dùng ngữ cảnh hiển thị nhãn + giá trị thực (tên/mô tả kèm mã theo `ui_ux_standards.md` Mục 1; trạng thái "Tất cả" phân biệt rõ) và có hành động đổi + bỏ chọn (quên) ngữ cảnh (chip + clear); màn không có ngữ nghĩa lọc theo ngữ cảnh chỉ hiển thị chip + đổi + bỏ chọn, **không** âm thầm lọc dữ liệu; "Tất cả" là lựa chọn tường minh được ghi nhớ.
- **Form tạo mới prefill ngữ cảnh hợp lệ**: prefill lại các lựa chọn nghiệp vụ an toàn theo whitelist (chi nhánh, pipeline, bảng giá mặc định an toàn, loại chứng từ, chế độ xem) sau khi validate lại theo danh mục/quyền hiện tại; lưu sau khi tạo thành công; giá trị sai fallback mặc định im lặng; người dùng luôn đổi được; trường ngày chứng từ mặc định ngày hôm nay tươi, **không** lưu ngày trong bộ nhớ; không lưu số lượng/giá/lý do/serial/lô/reference/dòng SKU/PII.
- **Tối giản thao tác liên tiếp**: sau lưu/duyệt có hành động một chạm tạo mới cùng ngữ cảnh (form sạch, không mang dữ liệu cũ, chống double-submit, chỉ hiện khi có quyền); chi tiết thực thể có quick action theo quyền (ẩn hoàn toàn khi thiếu quyền, không nút chết); dòng dữ liệu mở màn liên quan giữ đúng tham chiếu (ví dụ khách hàng + chi nhánh + tab); đóng/lưu drawer hoặc tạo tiếp không làm mất filter/sort/page/cột của danh sách.
- **Không đổi contract & chất lượng**: giữ route canonical, URL contract, stable ID hiện có (ID mới theo Mục 6.7), 100% i18n `vi`/`en` parity, Zero-Emoji, copy nghiệp vụ (Mục 6.2), Desktop `>= 1280px` và Mobile `390×844` `overflow=0`, touch `>= 40px`, `0 console.error`.
- **Tiêu chí QA đo được**: chọn ngữ cảnh A một lần, đi qua tối thiểu 4 màn/nhóm màn CRM, rời module rồi quay lại, F5, Back/Forward, đăng nhập lại cùng tài khoản/tenant trên cùng trình duyệt: **0 lần chọn lại A**; nhãn ngữ cảnh + `Mã - Tên` hiển thị trên mọi màn có quyền; URL màn có lọc ngữ cảnh mang đúng tham số; hydrate không thêm history entry; deep link `?branch=B` khi bộ nhớ là A hiển thị/tải B ngay, không nháy A, không request dữ liệu với A, đúng 1 lần tải B; deep link không hợp lệ giữ thông báo forbidden + reset không tái áp A; chọn "Tất cả" được lưu tường minh; bỏ chọn (quên) xóa cả tham số URL và bộ nhớ; ngữ cảnh nhớ bị xóa/thu hồi quyền/ngoài phạm vi → 0 request dữ liệu nghiệp vụ với ngữ cảnh không hợp lệ, 0 thông báo forbidden do bộ nhớ, fallback sạch, retry tối đa 1 lần, 0 `console.error`; user khác/tenant khác cùng trình duyệt không thấy chip/URL/request mang ngữ cảnh người trước; rà localStorage sau thao tác: chỉ có key đúng scope `tenant_id + user_id`, đúng schema version, chỉ trường whitelist, `0` token/PII/số lượng/giá/lý do/serial/lô/reference/dòng SKU; dữ liệu hỏng/quota/storage bị chặn không crash, `0 console.error`.

### 6.6. URL-Driven State & Route Alias (Route-Driven State Invariant)
- **Mọi trạng thái điều hướng nằm trên URL**: tab nghiệp vụ (`?tab=`), tab con của Customer 360 (child route hoặc query), bộ lọc (`?status=&owner=&branch=&pipeline=&stage=&q=`), sắp xếp (`?sort=`), phân trang và kích thước trang (`?page=&size=`), drawer (`?drawer=` + ngữ cảnh `id`/`entity`), stepper (`?step=`), master-detail/split-view (`?selected_id=` hoặc child route), chế độ xem (`?view=kanban` hoặc `?view=table`), trạng thái thu gọn filter mobile (`?filters=1`). Cấm giữ trạng thái điều hướng thuần trong `signal()` cục bộ khi URL không đổi; cấm lưu tab/filter/pagination/drawer/stepper ngoài URL.
- **Đồng bộ hai chiều**: khi người dùng click tab/đổi filter/mở drawer dùng `router.navigate([], { queryParams: {...}, queryParamsHandling: 'merge' })` hoặc child route; khi F5/deep link/Back/Forward component đọc `ActivatedRoute` khôi phục chính xác 100% trạng thái giao diện; query-only edit/click không gây reload/remount ngoài ý muốn.
- **Route alias matrix**: các entry `/apps/crm`, `/apps/crm/`, `/apps/crm/home`, `/settings/apps/crm`, `/settings/apps/crm/` (có trailing slash) và route mặc định của module phải hydrate context bằng **replace** (không push), tối đa **1 request** overview/dữ liệu scoped, Back về trang trước đúng, F5/deep link giữ đúng trạng thái và không kẹt vòng redirect; route không nằm trong menu vẫn phải xử lý. URL/deep link luôn thắng bộ nhớ context.
- **Customer 360 route**: dùng `/apps/crm/customers/:id/overview` (hoặc child route tương đương chốt tại DES-UI bước 06), **không** dùng route cũ `/crm/...`; các tab còn lại (ví dụ `orders`, `debt`, `tickets`, `activities`) là child route hoặc query đồng bộ URL, không giữ state nội bộ.
- **Module host**: route `/apps/:moduleKey` với module `crm` -> `/apps/crm`; module tắt ẩn khỏi manifest/menu, route không gọi API nghiệp vụ và API trả HTTP 403 `MODULE_DISABLED_FOR_TENANT`; manifest lấy từ module active + permission.
- **Tiêu chí QA đo được**: ở mỗi alias, F5, Back/Forward, deep link: final URL đúng, history chỉ `replace` (0 push thừa), đúng 1 request overview/dữ liệu scoped, không nháy dữ liệu cũ; đổi filter/sort/page/tab/drawer/stepper cập nhật URL và khôi phục đúng sau F5/Back/Forward; chuyển `vi` ↔ `en` không làm mất state URL; `0 console.error`.

### 6.7. Stable Element ID (Định Danh Phần Tử Ổn Định)
- **Khuôn mẫu**: `kebab-case`, ASCII thường, không dấu tiếng Việt, không khoảng trắng, không emoji, bắt đầu bằng chữ cái; mọi màn/component CRM dùng `<crm>-<screen>-<element>[-<key>]` (ví dụ `crm-lead-list-table`, `crm-lead-list-row-<leadId>`, `crm-lead-list-btn-create`, `crm-lead-filter-status`, `crm-lead-drawer-save`, `crm-lead-context-menu-edit`, `crm-customer-detail-tab-overview`). Root mỗi màn/component dùng `crm-<screen>-root` hoặc `crm-<screen>-screen`.
- **Phạm vi bắt buộc**: 100% phần tử tương tác (button, input/select/textarea, checkbox/radio, tab, menu item, context menu item, phân trang, filter chip, icon-button, link điều hướng) và 100% phần tử dữ liệu/trạng thái cần assert (bảng, header cell từng cột, row, ô hành động, drawer, form, badge trạng thái, empty state, skeleton loading, error/toast). Phần tử trong drawer (kể cả stacked drawer), context menu, popover, dropdown phải có ID duy nhất tại cùng thời điểm trong DOM.
- **Ổn định & khóa nghiệp vụ**: ID không đổi giữa các lần render, reload, đổi ngôn ngữ/theme, đổi filter/sort/page; dùng khóa nghiệp vụ (`id`, `code`, UUID) thay vì thứ tự mảng hoặc nhãn hiển thị; cấm `Math.random()`/`uuid()` mỗi render/counter theo lần render; khóa nghiệp vụ chứa ký tự không an toàn chuẩn hóa slug ASCII hoặc UUID; không đưa text người dùng nhập/bản dịch vào ID. Giữ nguyên ID đã dùng trong script/TR trừ khi có migration ghi rõ.
- **Component dùng chung**: khai báo **đúng một input id chuyên biệt** và forward xuống đúng một phần tử native: form control dùng `inputId` (`app-sharp-input/select/textarea`), nút dùng `buttonId`, drawer/dialog dùng `panelId`, container root dùng `hostId`; **cấm khai báo input tên `id`**; consumer bind `[inputId]="'...'"`/`[buttonId]`, không truyền `id` tĩnh cho component có forward; thiếu `inputId` là lỗi dev (throw/console error), không âm thầm sinh ID; giữ đồng bộ `id` với `label[for]`, `aria-labelledby`, `aria-describedby`, `aria-controls`.
- **Màn quản trị module & module host**: màn quản trị module dùng prefix `module-admin-*` (`/settings/modules`), `platform-modules-*` (`/platform/modules`), `platform-tenant-modules-*` (tenant detail); module host dùng `module-screen-host`, `module-screen-loading`, `module-screen-empty`, `module-screen-forbidden`, `module-screen-disabled`, `module-screen-not-found`.
- **Ionic**: đặt `id` trên host light-DOM (`<ion-button id="...">`, `<ion-input id="...">`); với `ion-input/ion-textarea/ion-select/ion-searchbar/ion-toggle/ion-checkbox/ion-datetime`, không fill/type trực tiếp lên host, dùng selector xuyên shadow theo `#<host-id> input/textarea` hoặc `getInputElement()`/inner selector và ghi selector vào test script; có ít nhất một luồng form Ionic được script end-to-end.
- **Tiêu chí QA đo được**: script chọn phần tử bằng `#id`; mỗi luồng AC chính có bộ ID đủ thao tác end-to-end (mở màn → lọc/sắp xếp → mở drawer → nhập liệu → submit → xác nhận toast/row mới); `0` ID trùng trong DOM, `0` ID ngẫu nhiên/theo index; thiếu ID ở phần tử thuộc luồng AC là defect (High nếu chặn luồng chính, Medium/Low cho phần tử phụ).

### 6.8. Data View, Sticky Scroll Table & Context Menu (Chuẩn Bảng Dữ Liệu ERP)
Áp dụng cho mọi màn danh sách của module `crm`: **`Leads`, `Customers`, `Contacts`, `Opportunities (Table Mode)`, `Quotations`, `Sales Orders`, `Contracts`, `Receivables / AR Aging`, `Sales Returns (RMA)`, `Support Tickets`, `Activities`**; dùng Table component `@shared/*` tự xây dựng, **không cài thư viện ngoài**.
1. **Mặc định & phân trang**: mặc định **100 bản ghi/trang**; lựa chọn `20 / 50 / 100 / 200`; UI gửi `size` tường minh lên API (backend nhận `size` động, không fix cứng `size = 100` và không cắt im lặng); `page`/`size` đồng bộ URL.
2. **Cố định Header & Footer, chỉ cuộn Content bên trong**: khung bảng `flex-col`; `thead` cố định phía trên (`sticky top-0 z-10`); footer phân trang/tổng hợp (VD: *Tổng giá trị đơn*, *Tổng dư nợ còn lại*) là phần tử cố định cuối khung flex, luôn hiển thị đủ trên mọi màn kể cả mobile `390×844` và viewport thấp `911×433`; chỉ vùng `tbody`/container nội bộ cuộn dọc và cuộn ngang có kiểm soát; không để cuộn cả trang làm trôi mất Header/Footer; footer trọn vẹn trái–phải (kiểm `rect.left/right` trong viewport), không bị che/cắt/đẩy lệch mép bảng.
3. **Tùy biến cột & hàng**: bật/tắt ẩn-hiện cột, đổi thứ tự cột (kéo thả hoặc cấu hình cột + nút Khôi phục mặc định), đổi số hàng/trang; lưu bền vững cấu hình cột/mật độ theo màn hình/người dùng; mọi thay đổi đồng bộ URL hoặc lưu preference ngoài dữ liệu nhạy cảm.
4. **Bộ lọc & sắp xếp**: thanh/bộ lọc đa tiêu chí (tìm kiếm nhanh, trạng thái, owner, chi nhánh, khoảng ngày, pipeline/stage...) và sắp xếp `ASC`/`DESC` theo cột bằng click header (`NONE` → `ASC` → `DESC`); đồng bộ hai chiều URL; giữ filter/sort/page khi đóng/lưu drawer.
5. **Context Menu chuột phải đầy đủ**: bắt buộc hỗ trợ `contextmenu` cung cấp các chức năng khả dụng theo quyền, tối thiểu: Xem chi tiết/Mở Drawer, Sửa, Sao chép giá trị/mã, Thao tác nghiệp vụ (Duyệt/Từ chối/Chuyển trạng thái/Khóa/Mở khóa), Xóa/Lưu trữ (theo quyền), Lọc nhanh theo giá trị ô đang chọn, Sắp xếp, Cấu hình cột; đóng bằng `Esc` hoặc click ra ngoài, tự định vị không tràn mép viewport; 100% i18n, Zero-Emoji, icon SVG độc lập; trên Mobile `390×844` có nút hành động/menu chạm `>= 40px` thay thế chuột phải và không tràn ngang (`overflow = 0`).
6. **Ví dụ Context Menu theo thực thể**: *Leads*: Gọi/Ghi chú, Chuyển đổi Lead, Gán/Chuyển người phụ trách, Đánh dấu Không đạt; *Customers*: Mở Customer 360, Tạo Cơ hội mới, Tạo Báo giá nhanh, Tạo Đơn hàng, Ghi nhận Phiếu Thu, Mở Ticket mới; *Quotations / Sales Orders*: Xem chi tiết, Tạo Revision mới, Xác nhận Đơn/Kiểm tra giữ hàng, In PDF/Xuất DOCX/Gửi Email (`?drawer=doc-output`), Tạo Đổi trả RMA, Ghi nhận Thanh toán; *mọi bảng Khách hàng, Cơ hội, Báo giá, Đơn hàng, Hợp đồng*: Mở nhanh Stacked Drawer `Lịch sử Duyệt & Audit Log` (`?drawer=audit&entity=...&id=...`).
7. **Scroll Reachability**: mọi nội dung vượt chiều cao/chiều ngang phải tới được bằng cuộn (wheel/touch/scrollbar); cấm cắt nội dung bằng `overflow: hidden`/`clip` mà không có vùng cuộn thay thế ở bất kỳ ancestor nào (module host, root screen, wrapper grid/flex); vùng cuộn đủ lớn (không bị bóp còn vài px khi viewport thấp); không tạo double scrollbar vô ích; header/tab/footer cố định khi cần nhưng không chặn nội dung cuộn tới cuối.
8. **Fallback Mobile**: bảng dữ liệu trên Mobile Ionic hoặc chế độ responsive `390×844` vẫn cho phép lọc/sắp xếp/mở chi tiết; hành động thay thế context menu đạt `>= 40px`; mobile filter gọn (`?filters=1`) không ép bảng; drawer mobile trọn viewport; `overflow = 0`.
9. **Tiêu chí QA đo được**: kiểm viewport `1440×1000`, `1366×768`, `840×700`, `911×433`, `390×844`: Header/Footer luôn visible, chỉ `tbody` cuộn, cuộn tới dòng cuối được và footer không che dòng cuối; footer trọn trái–phải trong viewport; mặc định `size=100` gửi tường minh, đổi `20/50/100/200` gửi đúng `size` và phân trang đúng; ẩn/hiện/đổi thứ tự cột hoạt động và giữ sau reload; bộ lọc/sắp xếp/phân trang giữ F5/Back/Forward; context menu chuột phải đủ chức năng theo quyền, `Esc`/click ngoài đóng, không tràn viewport, mobile fallback `>= 40px`; `0` nội dung bị `overflow-hidden` cắt; `0 console.error`.

### 6.9. Anti-Modal, i18n, Zero-Emoji, Mobile Ionic, Viewport Matrix, Static Cache & QA Evidence
- **Anti-Modal**: thay modal tạo/sửa bằng **Nested Routes** (Customer 360 `/apps/crm/customers/:id/overview` + child route các tab), **Split-Screen** (danh sách bên trái + chi tiết tương tác bên phải) và **Stacked Drawers** (`?drawer=quotation&id=...&subDrawer=credit-check`; `?drawer=audit&auditTab=approval` hoặc `diff`/`lineage`; `?drawer=doc-output`), đóng bằng `Esc`; cấm lạm dụng modal popup che khuất màn hình.
- **High Density & Sharp, i18n, Zero-Emoji**: font `text-xs` (12px)/`text-sm` (13px); spacing `p-1`, `p-1.5`, `p-2`, `gap-1`, `space-y-1.5`; mặc định `rounded-none`/`rounded-sm`, viền `border-neutral-200 dark:border-neutral-800`, cấm bo tròn lớn (`rounded-xl`, `rounded-full`); 100% component Angular tách `.html` riêng (cấm inline template); 100% nhãn/placeholder/tooltip/`aria-label`/trạng thái enum/chuỗi nội suy qua `vi.json`/`en.json` (Zero-Raw-Display-Value); **0 emoji Unicode** trong nhãn/nút/tiêu đề/badge/template, icon là SVG/icon component độc lập; dùng `ColorVariant`/`SizeVariant`/`ShapeVariant` và shared `@shared/*` (cấm native `fetch()`, dùng `HttpClient`/`ApiService` của `@shared`).
- **Mobile Ionic 8**: viewport chuẩn `390×844`; menu layout ẩn mặc định/mở off-canvas không đẩy nội dung; nút/ô nhập/icon vùng chạm `>= 40px`; safe-area padding; `document.documentElement.scrollWidth <= window.innerWidth` (`overflow = 0`); `0 console.error`; không viết `.spec.ts`.
- **Viewport matrix bắt buộc**: Desktop `1440×1000`, `1366×768`; dải rail `840×700`; viewport thấp `911×433`; Mobile `390×844`; QA ghi kết quả từng viewport cho màn/luồng chính, ghi rõ `Not Run`/limitation có lý do nếu có.
- **Static cache, build-token & served == local**: `/index.html` + SPA fallback/deep link `Cache-Control: no-cache`; root asset có hash `public, max-age=31536000, immutable`; `/modules/**` + asset không hash (`i18n/`, `i18n-inventory/`, `favicon.ico`...) `no-cache`; `styles.css?v=<build-token>` khớp meta `openerp-build-token`; đúng 1 header `Cache-Control`; 404 module không SPA fallback; rebuild/redeploy đúng container; trước browser QA đối chiếu md5 `/index.html` served == local dist, token build == meta, md5 module `main.js` served == local; **sau triển khai CRM cần đủ 11/11 module `main.js`**; test cả fresh + warm/persistent context + old-cache (client đã cache `index.html`/`/modules/<key>/styles.css` cũ; ghi rõ hard-refresh 1 lần nếu có), không chỉ test fresh context.
- **QA/evidence/regression**: đúng **1 TR canonical** duy nhất trong `08_testing/` (giữ ID, tăng version, lịch sử đầy đủ); TR có mục **`## 0 Tài khoản test và dữ liệu test`** ngay sau metadata (môi trường/URL, tenant, bảng tài khoản email/username + nguồn credential + role + permission chính + xác nhận đăng nhập, fixture/dữ liệu test + cách seed lại, quy tắc không ghi JWT/token/hash/mật khẩu DB); test theo luồng nghiệp vụ end-to-end có actual/expected; ảnh nghiệm thu **mới 100%** mỗi build/lượt, cross-dir md5 overlap `0`, nhúng đủ ảnh vào TR canonical tại đúng flow (không ảnh chức năng rời rạc, không link ngoài); `0` Pass cho `Not Run`/`Blocked`; backend JUnit 5 + RestAssured chạy trên **PostgreSQL & Redis thật** dữ liệu seeded/migrated (cấm H2/in-memory mock DB); không viết `.spec.ts`; khi sửa shared/route/API/CSS/i18n/module host phải regression các bug đã `Verified` liên quan + matrix module/core settings (khi chạm shared) và ghi kết quả/evidence, hồi quy thì reopen bug cũ hoặc tạo BUG mới kèm evidence.

### 6.10. Ma Trận Phạm Vi Desktop Web vs. Mobile Ionic

| Nhóm chức năng | Web Desktop (`src/frontend/web`, `>= 1280px`) | Mobile Ionic (`src/frontend/mobile`, `390×844 px`) |
| :--- | :---: | :---: |
| Quản lý `Lead`, Lọc trùng, Import & Phân bổ | Đầy đủ | Xem Lead được giao, Gọi/Cập nhật trạng thái, Chuyển đổi nhanh |
| Customer 360 (`Account + Contacts + Timeline`) | Đầy đủ (Nested Tabs `/apps/crm/customers/:id/overview` + Sticky Tables) | Tra cứu 360 rút gọn, gọi nhanh SĐT, Check-in gặp khách |
| Cơ hội (`Kanban Pipeline + Data View`) | Đầy đủ (Kéo thả Kanban + Sticky Table, đồng bộ URL) | Danh sách Cơ hội + Cập nhật bước/Ghi chú nhanh |
| Báo giá & Đơn hàng + Kiểm tra tồn kho (`inventory` in-process) | Đầy đủ (Multi-line + Duyệt + Giữ hàng/Pre-order) | Xem trạng thái Đơn, Báo giá nhanh & Theo dõi tiến độ giao hàng |
| Hợp đồng, Thanh toán & Tuổi nợ `AR Aging` | Đầy đủ (Milestones + Sổ nợ + Export) | Xem cảnh báo Công nợ tới hạn để Sales nhắc khách |
| Đổi/Trả hàng (`RMA`) & Ticket `SLA` / `CSAT` | Đầy đủ (Cấu hình SLA + Duyệt RMA + Biến thể RMA + CSAT) | Tạo/Cập nhật Ticket khi đi thị trường, đính kèm ảnh, xem CSAT |
| Cấu hình Pipeline, Bảng giá, Hạn mức, Tenant config & Báo cáo | Đầy đủ (bao gồm Pre-order/Backorder, CSAT toggle, DOA/SoD) | Không hỗ trợ cấu hình hệ thống (chỉ KPI cá nhân) |
| Phê duyệt (`DOA/SoD`) & Drawer `Audit & Lineage` | Đầy đủ (Timeline + Diff Trước/Sau + Cây Lineage + Export Log) | Thực hiện Duyệt/Từ chối trên module `workflow` & Xem lịch sử duyệt gần nhất |
| Tùy biến Biểu mẫu CRM Động (module `form` hiện hữu, Tenant/Chi nhánh) | Thiết kế & Publish Form Studio (`System -> Tenant -> Branch`) + Nhập liệu | Điền Form động đã Publish khi nhập `Lead` / Check-in / `Ticket` (`>= 40px`) |
| Kết xuất Mẫu in, Hợp đồng `.docx`, `VietQR` & Email (module `document-template` hiện hữu) | Template Studio + Preview PDF/DOCX + Batch Đòi nợ + Email Timeline | Xem/Tải PDF Báo giá, Hợp đồng & Gửi nhanh qua Email/Chia sẻ (`>= 40px`) |
| Direct Sales Path (Q1) & Pre-order/Backorder (Q5) | Đầy đủ (chọn khách hiện hữu tạo nhanh; bật/giám sát đơn chờ hàng) | Tạo nhanh cho khách hiện hữu/Xem trạng thái chờ hàng theo quyền |

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Trạng thái | Nội dung / Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- | :--- |
| 0.4 | 2026-11-15 | Approved (Baseline) | Bản phân tích 9 luồng nghiệp vụ, 19 quy tắc `BR-C01..C19`, 10 edge cases `EC-01..EC-10`, 27 User Stories, chuẩn UI cũ theo kiến trúc plugin thời điểm trước Modular Monolith. | Lịch sử Sprint 14 (2026-11-15) |
| 1.0 | 2026-12-22 | Rewritten — Pending Owner review | Rewrite theo Modular Monolith SME: CRM là module thứ 11 in-process (legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`); §1.3 bảng ranh giới in-process + §1.4 contract đề xuất `PROPOSED` với `inventory` (chưa tồn tại trong code) + event thật `inventory.voucher.posted`/`doctpl.email.sent`; sửa bảng §1.2; đánh số 10 luồng (Luồng 1–10, bỏ 9.3); thêm Q1/Q5/RMA variants/CSAT vào các luồng; cập nhật Luồng 8 DOA/SoD với CFO/Kế toán trưởng/Quản lý Chi nhánh/Kiểm toán; Luồng 9/10 dùng module `form`/`document-template` hiện hữu in-process; `BR-C01..C23` (thêm C20–C23); `EC-01..EC-12` (thêm EC-11, EC-12); `US-S14-01..US-S14-31` (thêm US-28..31, cập nhật US-24..27); §6 UI/UX viết lại đầy đủ theo rule hiện hành (Screen Header, Info Copy, Filter/Toolbar, Form/Drawer, Context Continuity, URL-state/alias, Stable ID, Data View 100/trang, viewport matrix, static cache, QA evidence/regression, ma trận Desktop vs Mobile). | Owner decision A 2026-12-22; review Sprint 14 |
| 1.1 | 2026-12-22 | Owner-confirmed 1.1 — Owner confirmation delta 2026-12-22 | Ghi nhận Owner interactive confirmation 2026-12-22: Q1/Q5/RMA/CSAT/US-24 + vai trò/tenant config; bổ sung Referral chỉ lưu người giới thiệu (`BR-C24`, `US-S14-32`, `EC-13`, yêu cầu UI §6.4) kèm validate/data scope/audit, không tính hoa hồng; bỏ nhãn Pending Owner confirmation cho phần đã chốt; giữ lịch sử 0.4/1.0. | Chủ dự án interactive 2026-12-22; CONF-S14-001 3.0 |
