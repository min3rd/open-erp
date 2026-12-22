# Ghi Chú Yêu Cầu Thô (Raw Notes) — Sprint 14: Module Quản Lý & Nghiệp Vụ Với Khách Hàng (`crm`, legacy path `plugins/crm`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | RAW-S14-001 |
| Loại / Sprint | RAW — Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / Phiên bản / Cập nhật | Owner-confirmed 1.1 — Owner confirmation delta 2026-12-22 / 1.1 / 2026-12-22 |
| Tác giả | AI Business Analyst (BA) |
| Owner / reviewer | BA Agent (self-reviewed nội dung rewrite) / Chủ dự án — Owner confirmation interactive 2026-12-22; bản 1.0 Pending review đã được thay thế |
| Đầu vào | [Owner decision A 2026-12-22](#owner-decision); Owner interactive confirmation 2026-12-22 (4 lựa chọn, xem [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md)); RAW-S14-001 v0.4 (2026-11-15); [AGENTS.md](../../../../AGENTS.md); [core_sdlc.md](../../../../.agents/rules/core_sdlc.md); [agent_ba.md](../../../../.agents/rules/agent_ba.md); [documentation_standards.md](../../../../.agents/rules/documentation_standards.md); [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md); [api_standards.md](../../../../.agents/rules/api_standards.md) |
| Đọc trước / đọc tiếp | Đọc trước: [00_READING_GUIDE.md](../00_READING_GUIDE.md). Đọc tiếp: [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) → [BENCH-S14-001](../03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md) → [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) |

> **Bối cảnh quyết định (Owner decision A, 2026-12-22) <a id="owner-decision"></a>:** Ngày 2026-12-22, sau review Sprint 14 (5 file 00–04 lỗi thời, chưa có 05–06, CRM chưa phải module), Chủ dự án chọn **phương án A**: **CRM trở thành module thứ 11 in-process trong Modular Monolith**, tiếp tục Sprint 14. Sau đó cùng ngày, Chủ dự án trả lời interactive xác nhận **toàn bộ delta** tại `CONF-S14-001` 3.0: chọn TẤT CẢ gap Q1/Q5/RMA/CSAT, Referral Commission chỉ lưu người giới thiệu (không công thức/phiếu/ledger hoa hồng), thêm 3 vai trò CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán + Tenant config US-24. Đợt này **docs-only**: không sửa `ModuleKey`, `ModuleRegistry`, `plugins/pom.xml`, tests, AGENTS/rules, code; các thay đổi đó chỉ nằm trong thiết kế/ADR và implementation bước sau. Bản `APPROVED 1.0` ngày 2026-11-15 được giữ nguyên trong lịch sử; independent reviewer vẫn Pending, PM không tự ký thay reviewer/khách hàng.

> **Quy ước thuật ngữ:** Từ đây, "module `crm`" là tên nghiệp vụ hiện hành; đường dẫn `plugins/crm` và package `com.vn9melody.openerp.plugins.crm.*` là **legacy path/package** được giữ theo quy ước Sprint 22. Các module hiện hữu khác gọi tên hiện hành (`inventory`, `org-structure`, `catalog`, `employee`, `form`, `workflow`, `document-template`, `in-app-notification`, `attendance`, `office-webapp`); legacy path `plugins/<key>` và package `plugins.*` tương ứng không làm thay đổi ranh giới module.

---

## 1. Yêu Cầu Tổng Quan & Định Vị Module Quản Lý Khách Hàng (`crm`)

Khởi tạo **Module Quản Lý Khách Hàng & Các Nghiệp Vụ Với Khách Hàng (`crm`)** trong Open-ERP, tiếp nối ranh giới sạch với **module Quản lý Kho (`inventory` — Sprint 13)**:

- **Nguyên văn yêu cầu từ Khách hàng**:
  > "tiếp tục sprint 14 về plugin quản lý và các nghiệp vụ với khách hàng"

  Ghi chú: câu gốc dùng từ "plugin" theo cách gọi thời điểm 2026-11-15; định vị hiện hành theo Owner decision A 2026-12-22 là **module in-process thứ 11** trong Modular Monolith.

- **Kiến trúc nền tảng (Modular Monolith SME — Owner decision A 2026-12-22)**:
  - CRM là **module nghiệp vụ thứ 11 in-process** trong cùng backend Quarkus (Core + 11 module), **không** có plugin lifecycle/runtime riêng, không có tiến trình, container hay giao thức mạng riêng giữa module.
  - Legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`; đăng ký `ModuleKey.CRM` + `ModuleRegistry` (dependency, permission, platform Desktop/Mobile, screens/contributions tĩnh, default enabled) và `@RegisterEntity(moduleKey="crm")` cho mọi entity CSDL.
  - Một backend artifact fast-jar duy nhất; một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed dưới role runtime `openerp_app`; một Redis; migrations qua Flyway tập trung `db/migration` (không DDL runtime).
  - Một web dist same-origin; UI module build thành `/modules/crm/main.js`, route `/apps/crm`, manifest lọc module ACTIVE + permission; module tắt ẩn khỏi manifest/menu và API trả HTTP 403 `MODULE_DISABLED_FOR_TENANT` (không lộ dữ liệu, không chạy service).
  - Giao tiếp liên module **in-process** qua interface CDI công bố trong package `api/` của module sản xuất (DTO `record` định kiểu, không lộ `@Entity`, cùng transaction JTA) hoặc event in-process qua `ModuleEventPublisher` + bảng `module_outbox_events` (idempotent theo `event_id`). Cấm REST nội bộ, cấm giao thức RPC/broker nội bộ, cấm `/api/v1/internal/*`, cấm import `entity`/`repository`/`service`/`resource` nội bộ của module khác.

- **Định vị ranh giới nghiệp vụ**:
  - Module `crm` làm chủ toàn bộ vòng đời thương mại và quan hệ khách hàng từ lúc tiếp cận đầu mối (`Lead`), quản lý hồ sơ **Khách hàng 360** (`Account` B2B/B2C & `Contact`), theo dõi Cơ hội bán hàng (`Opportunity Pipeline`), lập Báo giá (`Quotation`), ký Đơn hàng / Hợp đồng (`Sales Order / Contract`), theo dõi Thanh toán & Công nợ phải thu (`AR Milestones & Aging`), xử lý Đổi/Trả hàng (`Sales Return RMA`), tới Chăm sóc sau bán / Khiếu nại & Bảo hành (`Support Ticket & SLA`, `CSAT`).
  - Khi cần kiểm tra hàng hóa còn hay hết, giữ hàng cho đơn đã chốt, xuất giao hàng hay nhập lại hàng trả, module `crm` gọi sang module `inventory` qua interface CDI in-process được công bố (hoặc contract đề xuất được chốt ở bước 06; xem `ANL-S14-001` §1.3–§1.4) và lắng nghe event outbox `inventory.voucher.posted` — **không** tự quản lý tồn kho hay sửa thẳng dữ liệu module `inventory`.

---

## 2. Phân Rã 8 Trụ Cột Nghiệp Vụ & 2 Nhóm Nền Tảng

### 2.1. Quản Lý Tiềm Năng (`Lead`), Chống Trùng & Phân Bổ (`Routing`)
- Thu thập Lead đa nguồn (nhập tay, import Excel, webform/tiếp nhận công khai, chiến dịch marketing).
- **Kiểm tra trùng lặp thông minh (`Duplicate Detection`)**: Cảnh báo hoặc chặn trùng dựa trên Số điện thoại chuẩn hóa, Email, hoặc Mã số thuế (`MST`) ngay tại lúc tạo/chuyển đổi.
- **Chấm điểm & Phân bổ Lead (`Lead Assignment Rules`)**: Chia đều xoay vòng (`Round-Robin`) theo Chi nhánh/Nhóm kinh doanh hoặc gán theo khu vực/nguồn; tự động thu hồi nếu Sales không tương tác sau thời gian SLA cấu hình.
- **Chuyển đổi Lead (`Lead Conversion`)**: Chuyển 1 thao tác thành bộ ba `Customer Account` (hoặc gộp vào Khách hàng sẵn có) + `Contact` + `Opportunity` mới mà giữ trọn lịch sử ghi chú/cuộc gọi trước đó.
- **Tùy chọn bỏ qua Lead (Q1)**: khách hàng hiện hữu được tạo thẳng `Opportunity` / `Quotation` / `Sales Order` không qua `Lead`; nhánh `Lead` vẫn tùy chọn theo cấu hình tenant.

### 2.2. Hồ Sơ Khách Hàng 360 (`Account` B2B / B2C & `Contact` Hierarchy)
- Phân biệt rõ **Khách hàng Doanh nghiệp (`B2B`)** (có MST, Địa chỉ xuất hóa đơn, nhiều Địa chỉ giao hàng, nhiều Người liên hệ `Contact` kèm vai trò ra quyết định/kế toán/nhận hàng) và **Khách hàng Cá nhân (`B2C`)**.
- **Phân cấp Khách hàng & Xếp hạng (`Tier / Segmentation`)**: Công ty mẹ - Chi nhánh con (`Parent-Child Account`), phân hạng VIP/Gold/Silver/Standard làm căn cứ áp Bảng giá và Hạn mức công nợ.
- **Màn hình Customer 360**: Tập trung tại 1 góc nhìn: Thông tin chung, Danh sách người liên hệ, Dòng thời gian tương tác (`Activity Timeline`), Cơ hội đang mở, Báo giá, Đơn hàng/Hợp đồng, Tình trạng Công nợ & Tỷ lệ quá hạn, Lịch sử Khiếu nại/Bảo hành; route con `/apps/crm/customers/:id/overview` (child route tương đương cho các tab còn lại).

### 2.3. Phễu Cơ Hội Bán Hàng (`Opportunity Pipeline & Forecast`)
- Hỗ trợ nhiều **Quy trình bán hàng (`Multiple Pipelines`)** (VD: Bán lẻ nhanh, Dự án B2B dài hạn, Gia hạn hợp đồng).
- Quản trị trực quan theo **Kanban Board (Kéo/thả đồng bộ URL)** và **Danh sách bảng dữ liệu (Data View Sticky Table)**: mỗi bước có **Tỷ lệ thắng mặc định (`Win Probability %`)**, giúp tính **Doanh thu dự báo có trọng số (`Weighted Forecast = Amount * Probability`)**.
- **Kiểm soát điều kiện chuyển bước (`Stage Guardrails`)**: Bắt buộc nhập đủ trường thông tin hoặc tài liệu (VD: có Báo giá đính kèm mới sang `Thương lượng`, bắt buộc chọn `Lý do thua — Lost Reason` khi đóng `Closed Lost`).

### 2.4. Bảng Giá, Chính Sách Chiết Khấu & Báo Giá (`Price Book & Quotation`)
- Hỗ trợ **Bảng giá linh hoạt (`Price Lists`)** theo Nhóm khách hàng, Chi nhánh, hoặc khoảng thời gian khuyến mãi; đồng bộ danh mục sản phẩm & Đơn vị tính (`UoM`) từ module `inventory` / `catalog` in-process.
- Lập **Báo giá (`Quotation`)** có kiểm tra **Tồn khả dụng (`Available Qty`)** tức thời từ module `inventory` (qua interface in-process được công bố/đề xuất) để Sales không báo giá sai khả năng giao hàng.
- Hỗ trợ **Quản lý phiên bản Báo giá (`v1, v2...`)**, hạn hiệu lực (`Valid Until`), tính thuế VAT theo dòng/đơn, chiết khấu dòng/tổng đơn, và kích hoạt duyệt qua module `workflow` nếu mức giảm giá vượt thẩm quyền của nhân viên kinh doanh.

### 2.5. Đơn Đặt Hàng (`Sales Order`), Hạn Mức Công Nợ & Phối Hợp Kho
- Chuyển đổi trực tiếp từ Cơ hội / Báo giá thành **Đơn đặt hàng (`Sales Order`)** không cần nhập lại dữ liệu; hỗ trợ tạo thẳng từ khách hàng hiện hữu (Q1).
- **Kiểm tra Hạn mức Công nợ (`Credit Limit Enforcement`)** trước khi xác nhận đơn: `Dư nợ hiện tại + Giá trị Đơn mới <= Hạn mức cho phép` (nếu vượt -> Chặn xác nhận hoặc đẩy sang luồng xin duyệt ngoại lệ `Credit Override` qua module `workflow`).
- **Tích hợp Giữ hàng & Giao hàng với module `inventory` (in-process)**: Khi Đơn hàng được xác nhận -> yêu cầu giữ hàng (`StockReservation`) sang module `inventory` qua interface in-process; theo dõi tiến độ Soạn hàng / Xuất giao (`Partial Delivery / Full Delivery`) qua event outbox `inventory.voucher.posted` (loại phiếu `DELIVERY_OUT`).
- **Q5 Pre-order / Backorder**: mặc định chặn xác nhận khi thiếu khả dụng; nếu tenant bật cấu hình Pre-order/Backorder, cho xác nhận không giữ hàng ngay, lưu trạng thái chờ hàng, cảnh báo rủi ro và **không** tạo cam kết tồn kho ảo.

### 2.6. Hợp Đồng, Lịch Thanh Toán & Quản Trị Công Nợ Phải Thu (`Contracts & AR`)
- Quản lý **Hợp đồng (`Contract`)** gắn với 1 hoặc nhiều Đơn hàng: ngày hiệu lực, ngày hết hạn, cảnh báo gia hạn tự động (`Renewal Alert`), tệp scan/bản ký số đính kèm.
- Chia **Đợt thanh toán (`Payment Milestones / Schedules`)**: đặt cọc, thanh toán theo nghiệm thu, giữ lại bảo hành, công nợ trả chậm `Net 15/30/60`.
- Ghi nhận **Phiếu Thu / Thanh toán từ Khách hàng (`Payment Receipt`)**, cấn trừ vào từng Đơn hàng/Đợt thanh toán; theo dõi **Sổ Công nợ Phải thu (`Receivable Ledger`, append-only)** và **Báo cáo Tuổi nợ (`Debt Aging: Trong hạn, Quá hạn 1-30, 31-60, 61-90, >90 ngày`)**.

### 2.7. Nghiệp Vụ Đổi / Trả Hàng (`Sales Return / RMA`) & Hậu Mãi (`Tickets & SLA`)
- **Đổi / Trả hàng (`RMA / Sales Return`)**: Tiếp nhận yêu cầu trả lại từ Đơn hàng đã giao -> duyệt lý do -> gửi yêu cầu nhập trả hàng (loại phiếu `RETURN_IN`) sang module `inventory` in-process (giữ đúng Serial/Lô gốc) -> chỉ sau khi module `inventory` xác nhận nhận hàng (event `inventory.voucher.posted` với `inventory.voucher_type = RETURN_IN`) mới ghi nhận **Giảm trừ công nợ / Hoàn tiền** tương ứng.
- **Ba hình thức RMA**: `CREDIT_NOTE` (giảm trừ công nợ), `REFUND` (hoàn tiền), `EXCHANGE` (đổi hàng — sinh đơn giao bù); hỗ trợ `restocking_fee` / `accepted_return_amount` khi chấp nhận giá trị trả thấp hơn giá bán.
- **Chăm sóc Khách hàng & Ticket Khiếu nại/Bảo hành**: Quản lý yêu cầu hỗ trợ gắn theo Khách hàng / Đơn hàng / Serial sản phẩm; áp dụng **SLA (`First Response Time` & `Resolution Time`)** có cảnh báo sắp trễ hạn qua `in-app-notification` và ghi nhận **khảo sát mức độ hài lòng (`CSAT`)** sau khi đóng Ticket (lưu điểm/nhận xét, báo cáo CSAT; tenant có thể tắt).

### 2.8. Nhật Ký Tương Tác (`Activities`), Hoa Hồng Tham Chiếu & Báo Cáo Kinh Doanh
- Ghi nhận lịch sử Cuộc gọi, Lịch hẹn, Email, Ghi chú, Nhiệm vụ nhắc việc (`Follow-up Tasks`) liên kết với Lịch làm việc.
- **Báo cáo & Phân tích**: Phễu chuyển đổi (`Lead -> Opp -> Won`), Tỷ lệ thắng/thua theo lý do, Doanh số theo Nhân viên/Nhóm/Chi nhánh (lấy cơ cấu từ `org-structure` và nhân sự từ `employee`), Công nợ phải thu theo tuổi nợ, Thời gian xử lý Ticket trung bình và **điểm CSAT**.
- **Người giới thiệu (Referral — chỉ lưu thông tin, Owner-confirmed 2026-12-22)**: Lead/Customer Account lưu trường người giới thiệu (`referrer_type` `NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER` cùng tham chiếu/tên/SĐT/ghi chú tuỳ loại), validate quyền/data scope và ghi audit Before/After; **không** có công thức/công cụ tính hoa hồng, phiếu hoa hồng hay ledger hoa hồng trong Sprint 14 — phần tính/thu chi hoa hồng vẫn **Out-of-Scope** (phase sau).

### 2.9. Phê Duyệt Đa Cấp (`DOA / SoD`), Lưu Vết 4 Tầng & Tùy Biến Biểu Mẫu CRM Qua Module `form` Hiện Hữu Theo Tenant / Chi Nhánh
- Áp dụng **Ma trận Phê duyệt (module `workflow`)** + **Bất kiêm nhiệm (`SoD`)** cho `Customer Merge`, `Reassign`, thay đổi `Credit Limit` / `Payment Term` (`Maker-Checker`), `Discount Override`, `Credit Override`, duyệt `Contract`, `RMA`/Hoàn tiền và Đảo Phiếu Thu.
- Lưu vết **4 tầng bất biến**: *(1) `Approval History Log`*, *(2) `Before/After Diff` sửa `owner_id/credit_limit/discount/stage/SLA`*, *(3) `CRM Lineage Graph` (`Lead -> Account -> Opp -> Quote -> SO -> AR -> RMA`)* và *(4) `Append-only AR Ledger`* kèm Drawer `Audit & Lineage`.
- Toàn bộ biểu mẫu CRM (`Lead Capture / BANT`, `Customer Account B2B/B2C & Contact`, `Opportunity Checklist`, `Quotation & Sales Order`, `Contract`, `RMA & Ticket Bảo hành / CSAT Survey`) dựng qua **module `form` hiện hữu** (legacy path `plugins/form`; 32 loại trường, `GRID` công thức RPN, `IMAGE_UPLOAD`, `SIGNATURE`) qua in-process API/UI của module `form`, cho phép từng **Tenant / Chi nhánh (`branch_id`)** tùy biến trường mở rộng trong `custom_fields_data` (`JSONB`) + `form_version`, giữ nguyên `System Locked Core Fields`.

### 2.10. Thiết Kế Mẫu, Kết Xuất Báo Giá / Đơn Hàng / Hợp Đồng B2B / Công Nợ VietQR & Gửi Email Qua Module `document-template` Hiện Hữu
- **`document-template` là module hiện hữu** (Sprint 16 pack đang Ready for Owner Acceptance; legacy path `plugins/document-template`), dùng như hạ tầng in/email của CRM qua in-process API/outbox của module (không tự viết engine PDF/DOCX/mail riêng trong `crm`):
  - **Báo giá (`Quotation`) & Đơn đặt hàng (`Sales Order`)**: Render `.pdf/.docx/.xlsx` theo mẫu riêng Tenant / Chi nhánh, hợp nhất cả `System Core Fields` lẫn bảng cấu thành dự toán `GRID` & trường động từ module `form`; bản chưa duyệt chiết khấu/hạn mức tự động chèn **`Watermark = BẢN NHÁP / CHỜ DUYỆT`**.
  - **Hợp đồng Kinh tế B2B (`.docx / .pdf`)**: Kết xuất Hợp đồng hoàn chỉnh kèm Phụ lục, điều khoản đặc thù, khung chữ ký & mã **`QR Verify`** kiểm tra tính xác thực khi hai bên in ra ký tươi.
  - **Thông báo Đề nghị Thanh toán & Biên bản Đối chiếu Công nợ (`AR Aging`)**: Tự động nhúng mã **`VietQR` động** đúng số tiền còn nợ / đợt `Milestone` và nội dung chuyển khoản định danh.
  - **Biên bản Đổi / Trả hàng (`RMA`) & Gửi Email Trực tiếp (`Mail-Merge`)**: Cho phép gửi Email đính kèm PDF/DOCX trực tiếp từ Drawer `?drawer=doc-output`, hỗ trợ `Batch Print` và ghi nhận tự động vào **`Customer 360 Activity Timeline`** khi nhận event outbox `doctpl.email.sent` từ module `document-template` (contract outbox cần xác nhận với module khi triển khai) kèm mã băm `SHA-256` kiểm toán.

### Ghi Chú Bổ Sung (Ngoài 8 Trụ Cột & 2 Nhóm Nền Tảng): Quyết Định Gap (Owner-confirmed 2026-12-22 tại `CONF-S14-001` 3.0)

| Mã gap | Quyết định chốt | Nguồn xác nhận |
| :--- | :--- | :--- |
| `Q1` | Khách hàng hiện hữu tạo thẳng `Opportunity` / `Quotation` / `Sales Order` không qua `Lead`; nhánh `Lead` vẫn tùy chọn theo tenant. | Owner interactive 2026-12-22 — chọn TẤT CẢ gap |
| `Q5` | Mặc định chặn xác nhận khi thiếu khả dụng; tenant có thể bật cấu hình Pre-order/Backorder: xác nhận không giữ hàng ngay, lưu trạng thái chờ hàng, cảnh báo rủi ro, không tạo cam kết tồn kho ảo. | Owner interactive 2026-12-22 — chọn TẤT CẢ gap (A mặc định + B tùy chọn tenant) |
| `CSAT` | Gửi khảo sát sau khi đóng Ticket, lưu điểm/nhận xét, báo cáo CSAT; không bắt buộc nếu tenant tắt. | Owner interactive 2026-12-22 — chọn TẤT CẢ gap |
| `RMA settlement` | Ba hình thức `CREDIT_NOTE`, `REFUND`, `EXCHANGE`; hỗ trợ `restocking_fee` / `accepted_return_amount`; chỉ ghi giảm nợ/hoàn tiền sau khi kho xác nhận nhận hàng. | Owner interactive 2026-12-22 — chọn TẤT CẢ gap |
| `Referral` | **Chỉ lưu người giới thiệu** trên Lead/Customer (`AC-34`, `BR-C24`, `US-S14-32`, `EC-13`) kèm validate/data scope/audit; **không** công thức/phiếu/ledger hoa hồng — tính/thu chi hoa hồng Out-of-Scope phase sau. | Owner interactive 2026-12-22 — lựa chọn "Chỉ lưu người giới thiệu" |
| `US-24 Tenant config` + vai trò | Cấu hình tenant linh hoạt: bật/tắt tầng Lead, chính sách trùng lặp, ngưỡng chiết khấu, chính sách vượt hạn mức, SLA Ticket, ma trận DOA/SoD, bật/tắt Pre-order/Backorder và CSAT; kiểm quyền + audit. Thêm 3 vai trò `CFO/Kế toán trưởng`, `Quản lý Chi nhánh`, `Kiểm toán` vào ma trận vai trò/quyền/data scope. | Owner interactive 2026-12-22 — chọn CẢ HAI (vai trò + Tenant config) |

---

## 3. Phân Vai Người Dùng & Liên Kết Hệ Sinh Thái

| Vai trò | Trách nhiệm chính | Phạm vi dữ liệu (`Data Scope`) |
| :--- | :--- | :--- |
| **Telesales / Marketing** | Nhập & lọc trùng `Lead`, gọi điện sàng lọc, chấm điểm, chuyển đổi thành Cơ hội. | Lead được gán / theo Chiến dịch |
| **Nhân viên Kinh doanh (`Sales Rep`)** | Quản lý Khách hàng phụ trách, chạy Pipeline Cơ hội, lập Báo giá, lên Đơn hàng, tạo nhanh cho khách hiện hữu (Q1), theo dõi giao hàng & nhắc nợ đến hạn. | `Own Records` (hoặc chia sẻ đồng phụ trách `Co-Owner`) |
| **Trưởng Nhóm / Quản Lý Kinh Doanh** | Phân bổ Lead, giám sát Pipeline & Forecast của Team, duyệt chiết khấu ngoài khung, xem báo cáo doanh số. | `Team / Branch Scope` (`org-structure`; legacy package `plugins/organization`) |
| **Quản lý Chi nhánh** | Điều hành kinh doanh & CSKH theo chi nhánh: duyệt ngoại lệ trong thẩm quyền chi nhánh, phân bổ/chuyển quyền liên nhóm, theo dõi doanh số/công nợ/SLA chi nhánh, cấu hình chi nhánh nếu được ủy quyền. | `Branch Scope` (`branch_id` thuộc chi nhánh; không xuyên chi nhánh) |
| **Kế toán Công Nợ (`AR Accountant`)** | Thiết lập Hạn mức công nợ, duyệt đơn vượt hạn mức trong thẩm quyền, ghi nhận Thanh toán, đối chiếu tuổi nợ & xử lý hoàn/giảm trừ trả hàng. | Toàn Chi nhánh / Toàn Tenant theo phân quyền |
| **CFO / Kế toán trưởng** | Duyệt cuối `Credit Override` vượt trần, chiết khấu ngoại lệ cao, hợp đồng/RMA/hoàn tiền/giảm trừ vượt ngưỡng; Maker-Checker khi đổi hạn mức/điều khoản nợ; duyệt đảo phiếu thu; xem báo cáo công nợ toàn tenant. | `Tenant Scope` (read/approve theo quyền; không sửa giao dịch ngoài luồng duyệt) |
| **Nhân viên CSKH / Bảo hành** | Tiếp nhận & xử lý Ticket theo SLA, lập yêu cầu Đổi/Trả hàng RMA, ghi nhận khảo sát CSAT. | Ticket / Khách hàng được phân công |
| **Kiểm toán** | Tra cứu (read-only) Approval History, Before/After Diff, CRM Lineage, Append-only AR Ledger, báo cáo và audit log; xuất bằng chứng kiểm toán; không tạo/sửa/xóa giao dịch hay duyệt nghiệp vụ. | `Tenant Scope` (read-only toàn tenant theo phân quyền audit) |
| **Quản trị Hệ thống CRM** | Cấu hình Pipeline & Stage Guardrails, Quy tắc trùng lặp, Quy tắc chia Lead, SLA Ticket, Bảng giá, Workflow duyệt, Pre-order/Backorder, CSAT và cấu hình tenant. | Toàn Tenant |

### 3.1. Liên Kết Các Module Hiện Hữu (In-Process)

| Module hiện hữu | Sở hữu / Vai trò | Hình thức tích hợp với module `crm` |
| :--- | :--- | :--- |
| `inventory` (Sprint 13) | Nguồn chân lý SKU, tồn khả dụng, giữ hàng (`StockReservation`), phiếu xuất giao (`DELIVERY_OUT`) và nhập trả (`RETURN_IN`), giá vốn/sổ kho. | Interface CDI in-process công bố trong `api/` (contract đề xuất `InventoryAvailabilityApi`, `InventoryReservationApi` — **PROPOSED**, chưa tồn tại trong code) + outbox `module_outbox_events` (`inventory.reservation.created`, `inventory.reservation.released`, `inventory.voucher.posted`, `inventory.voucher.reversed`...). Xem `ANL-S14-001` §1.3–§1.4. |
| `org-structure` (legacy package `plugins/organization`) | Chi nhánh, Phòng ban/Nhóm kinh doanh (`branch_id`, `team_id`), cơ cấu tổ chức. | In-process API của module hoặc Core `ScopeProjectionService`/`IamDirectoryApi` cho phạm vi chi nhánh; chốt contract ở bước 06. |
| `catalog` | Nhóm khách hàng, Nguồn khách (`Lead Source`), Ngành nghề, Điều khoản thanh toán, Loại Ticket, Lý do Thắng/Thua/Trả hàng. | In-process API của module `catalog` (DTO record); phân trang chuẩn, cấm fix `size = 100`. |
| `employee` | Nhân viên Kinh doanh (`Owner`), CSKH, Quản lý nhóm; dữ liệu nhân sự phục vụ báo cáo & phê duyệt. | Core `IamDirectoryApi` / in-process API của module `employee` cho tham chiếu `employee_id`. |
| `form` (Sprint 08, module hiện hữu) | Kết xuất & tùy biến biểu mẫu động CRM theo Tenant/Chi nhánh (`32` loại trường, `GRID`, `SIGNATURE`, `Skip Logic`). | In-process API/UI của module `form`; giữ `System Locked Core Fields`, `custom_fields_data` (`JSONB`) + `form_version`. |
| `workflow` (Sprint 08, module hiện hữu) | Phê duyệt Báo giá vượt khung chiết khấu, Duyệt Đơn vượt Hạn mức công nợ (`Credit Override`), Duyệt Đổi/Trả hàng `RMA`, hợp đồng, đảo phiếu thu. | In-process API/outbox của module `workflow`; callback/trạng thái duyệt ghi vào Approval History. |
| `in-app-notification` (module hiện hữu) | Cảnh báo Lead mới / sắp quá hạn thu hồi, Hợp đồng sắp hết hạn, Công nợ quá hạn, Ticket sắp vi phạm `SLA`. | Event in-process qua `ModuleEventPublisher` + `module_outbox_events`; consumer `in-app-notification` idempotent theo `event_id`. |
| `document-template` (Sprint 16, module hiện hữu) | Thiết kế mẫu, kết xuất PDF/DOCX/XLSX (`Báo giá`, `Sales Order`, `Hợp đồng B2B`, `Công nợ VietQR`, `RMA`), đóng `Watermark`, `QR Verify` & gửi Email Khách hàng. | In-process API/outbox của module `document-template` + Drawer `?drawer=doc-output`; event `doctpl.email.sent` (thay thế event cũ đã bãi bỏ) — cần xác nhận contract outbox với module khi triển khai. |
| `attendance` (module hiện hữu) | Chấm công/ca làm việc nếu tenant sử dụng; dữ liệu lịch làm việc phục vụ SLA/hoạt động thực địa khi cần đối chiếu. | Tham chiếu `employee_id`/lịch làm việc qua in-process API khi cần; không bắt buộc tích hợp sâu trong Sprint 14. |
| `office-webapp` (module hiện hữu) | Nghiệp vụ văn phòng/không gian làm việc nếu tenant bật; chỉ tham chiếu ID khi liên quan lịch hẹn/địa điểm. | Không bắt buộc tích hợp sâu trong Sprint 14; nếu dùng phải qua in-process API được công bố. |

---

## 4. Ràng Buộc Kỹ Thuật & UI/UX Kế Thừa Từ Bộ Quy Tắc Dự Án

| Nhóm ràng buộc | Yêu cầu bắt buộc từ `AGENTS.md` & bộ quy tắc hiện hành | Ảnh hưởng tới tài liệu Sprint 14 |
| :--- | :--- | :--- |
| **Kiến trúc Modular Monolith & Ranh giới module** | CRM là module thứ 11 in-process (legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`); giao tiếp liên module chỉ qua interface CDI `api/` hoặc outbox `module_outbox_events` idempotent `event_id`; cấm REST nội bộ, cấm RPC/broker nội bộ, cấm `/api/v1/internal/*`, cấm import `entity`/`repository`/`service`/`resource` nội bộ module khác. | Tách rạch ròi dữ liệu Khách hàng/Đơn hàng (`crm`) khỏi dữ liệu Tồn kho/Phiếu kho (`inventory`); contract in-process chốt ở bước 06. |
| **Multi-Tenant, RLS & Entity Registry** | Schema `public` + `tenant_id` + RLS fail-closed dưới role `openerp_app`; GUC tenant transaction-local; mọi entity đăng ký `@RegisterEntity(moduleKey="crm")` vào Entity Registry; migrations qua Flyway `db/migration` một nguồn, không DDL runtime; cấm đọc bảng platform-admin/toàn cục/tenant khác. | Mọi thực thể CRM và báo cáo tuân thủ RLS; `CONF-S14-001` AC-01/AC-02/AC-24. |
| **Module Registry & UI tĩnh same-origin** | `ModuleKey.CRM`, `ModuleRegistry` 11 module, permission seed, migration, UI build `/modules/crm/main.js`, route `/apps/crm`, manifest `GET /api/v1/modules/ui-manifest` lọc ACTIVE + permission; module tắt ẩn menu và API trả HTTP 403 `MODULE_DISABLED_FOR_TENANT`. | Đưa vào AC-24; đợt này docs-only nên thay đổi code nằm ở implementation bước sau. |
| **Dynamic Form Builder (module `form` hiện hữu)** | Toàn bộ form nhập liệu CRM kết xuất qua module `form` (in-process API/UI; `32` loại trường, `GRID`, `SIGNATURE`) theo kế thừa 3 tầng (`System -> Tenant -> Branch`) + `System Locked Core Fields` + `JSONB` kèm `form_version`. | Từng Tenant/Chi nhánh tùy biến trường bán hàng/chăm sóc khách mà không sửa code; hỗ trợ điều kiện rẽ nhánh `workflow` & cột lọc Sticky Table. |
| **Data View, Sticky Table & Context Menu** | Mọi danh sách CRM dùng Table `@shared/*`: mặc định **100 bản ghi/trang** (lựa chọn `20/50/100/200`, UI gửi `size` tường minh), cố định Header/Footer, chỉ cuộn Content, ẩn/hiện & đổi thứ tự cột, lọc/sắp xếp đồng bộ URL, footer luôn hiển thị đủ kể cả mobile, Scroll Reachability, và **Context Menu chuột phải** đầy đủ (fallback Mobile `>= 40px`). | Mô tả chi tiết trong `ANL-S14-001` §6 & tiêu chí `AC-18`/`AC-30` trong `CONF-S14-001`. |
| **Anti-Modal & Route-Driven State** | Tuyệt đối không lạm dụng modal popup tạo Lead/Báo giá/Đơn hàng/Ticket; dùng **Split-View**, **Kanban Board đồng bộ URL**, **Nested Route** cho Customer 360 và **Stacked Drawers** (`?drawer=...`). Mọi tab/filter/search/pagination/drawer/stepper/master-detail lên URL; route alias `/apps/crm`, `/apps/crm/`, `/apps/crm/home`, `/settings/apps/crm` (kèm trailing slash) hydrate bằng replace, 1 request, Back/Forward đúng; Customer 360 dùng `/apps/crm/customers/:id/overview` (hoặc child route tương đương). | Bảo toàn trạng thái khi F5 hoặc chia sẻ link cho đồng nghiệp/sếp duyệt; `AC-19`/`AC-31`. |
| **Screen Header & Information Copy** | Mỗi màn đúng **1 `<h1>`**; dùng shared `app-page-header`; không lặp title/subtitle/section-bar/breadcrumb/workspace-label; info/tooltip chỉ nội dung nghiệp vụ, cấm rule lập trình/route/permission key/UUID/XML/stack trace/raw enum; dùng `app-info-tooltip`; 100% i18n `vi`/`en` parity; Zero-Emoji. | `ANL-S14-001` §6; `AC-30`. |
| **Filter/Toolbar & Form/Drawer** | Dùng shared `app-filter-toolbar`, `app-filter-field`, `app-form-grid`, `app-form-field`, `app-form-section`, `app-input-group`, `app-form-actions`, `app-info-tooltip`, `app-table`, `app-drawer`, `app-tab-strip`, `app-sharp-*`; desktop control `32±1px`, mobile vùng chạm `>= 40px`; thứ tự label/control/button/toggle/input-group; footer phụ trước chính; footer không che field cuối; lỗi validation 1 nơi và không xô lệch layout. | `ANL-S14-001` §6; `AC-30`. |
| **Context Continuity & Minimal Actions** | Key `openerp.ctx.v1.crm.<tenantId>.<userId>` ≤ 2048 byte, whitelist filter/sort/page/view/context không nhạy cảm; URL-first; validate quyền/tồn tại; chip + clear; prefill form; continue-create/quick actions; giữ filter/sort/page; fallback đọc context retry 1 lần, không lộ raw key. | `ANL-S14-001` §6; `AC-29`. |
| **Stable Element ID** | Mọi màn hình/component và phần tử tương tác/dữ liệu có `id` ổn định, duy nhất, ASCII `kebab-case` theo `<crm>-<screen>-<element>[-<key>]`; component dùng chung nhận `inputId`/`buttonId`/`panelId`/`hostId` (cấm input tên `id`) và forward đúng 1 phần tử native; màn quản trị module dùng prefix `module-admin-*`/`platform-tenant-modules-*`, module host dùng `module-screen-*`; cấm ID ngẫu nhiên/trùng/text hiển thị/class làm selector. | `ANL-S14-001` §6; `AC-32`. |
| **Dual-Mode Desktop & Mobile Ionic** | Desktop (`>= 1280px`) tối ưu mật độ dữ liệu (`High Density & Sharp`); Mobile Ionic 8 (`390x844 px`) tối ưu cho Sales đi thị trường (Tra cứu Khách 360, Check-in ghi chú gặp khách, Xem tồn kho/Tạo Báo giá nhanh, Theo dõi Đơn & Nhắc việc, nút chạm `>= 40px`, safe-area padding); viewport matrix `1440×1000`, `1366×768`, `840×700`, `911×433`, `390×844`; `overflow = 0`, `0 console.error`. | Ma trận rõ ràng từng màn hình Desktop vs. Mobile tại `ANL-S14-001` §6 & `CONF-S14-001` §4. |
| **Zero-Emoji, 100% i18n & Test Thực Dụng** | Cấm emoji trên nhãn/badge/menu; 100% `vi.json`/`en.json`; Backend test JUnit 5 + RestAssured trên **PostgreSQL & Redis thật** dữ liệu seeded/migrated (cấm H2/in-memory mock DB); Frontend **0 file `.spec.ts`**, QA Dual-Mode Browser Testing + 1 TR canonical. | Kiểm thử cả kịch bản Credit Limit concurrency & đồng bộ in-process với `inventory`. |
| **Static cache & deploy web** | `/index.html` + SPA fallback/deep link `no-cache`; root asset có hash `public, max-age=31536000, immutable`; `/modules/**` + asset không hash `no-cache`; `styles.css?v=<build-token>`; verify header/md5/token served == local; sau triển khai CRM cần `11/11` module `main.js`. | `AC-33`; áp dụng khi triển khai web có module CRM. |
| **Tận dụng module `document-template` hiện hữu** | Toàn bộ xuất PDF/DOCX/XLSX, in trình ký (`QR Verify`, `Watermark`), nhúng `VietQR` công nợ & gửi Email (`Quotation`, `SO`, `Hợp đồng B2B`, `AR Statement`, `RMA`) gọi qua module `document-template` (in-process API/outbox) thay vì viết engine riêng; event `doctpl.email.sent` ghi vào Customer 360 Timeline. | Đưa vào `ANL-S14-001` (`Luồng 10`, `BR-C19`, `US-S14-27`) & `CONF-S14-001` (`Q13`, `AC-23`). |

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Trạng thái | Nội dung / Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- | :--- |
| 0.4 | 2026-11-15 | Approved (Baseline) | Ghi chú yêu cầu gốc 8 trụ cột nghiệp vụ CRM theo kiến trúc plugin thời điểm trước Modular Monolith; được Chủ dự án chấp thuận làm baseline cùng `CONF-S14-001` 1.0. | Lịch sử Sprint 14 (2026-11-15) |
| 1.0 | 2026-12-22 | Rewritten — Pending Owner review | Rewrite theo Modular Monolith SME: CRM là module thứ 11 in-process (legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`); đổi tiêu đề thành "8 Trụ Cột Nghiệp Vụ & 2 Nhóm Nền Tảng"; bỏ ngôn ngữ kiến trúc cũ/giao thức mạng nội bộ, dùng interface CDI `api/` + outbox `module_outbox_events`; cập nhật tham chiếu 10 module hiện hữu (`document-template` là module hiện hữu); bổ sung vai trò CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán; bổ sung quyết định gap Q1/Q5/CSAT/RMA/Referral Commission/US-24; cập nhật ràng buộc kỹ thuật/UI theo rule hiện hành. | Owner decision A 2026-12-22; review Sprint 14 |
| 1.1 | 2026-12-22 | Owner-confirmed 1.1 — Owner confirmation delta 2026-12-22 | Ghi nhận Owner interactive confirmation 2026-12-22 cho toàn bộ delta: Q1/Q5/RMA/CSAT/US-24 + 3 vai trò + Tenant config; Referral chỉ lưu người giới thiệu (validate/data scope/audit, không công thức/phiếu/ledger hoa hồng); bỏ nhãn Pending Owner confirmation cho các phần đã chốt; giữ lịch sử 0.4/1.0. | Chủ dự án interactive 2026-12-22; CONF-S14-001 3.0 |
