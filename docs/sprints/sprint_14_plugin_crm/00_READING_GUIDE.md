# Sprint 14 Reading Guide — Module CRM (Module thứ 11 in-process, `plugins/crm` legacy path)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `READ-S14-001` |
| Sprint | Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái | **REWORKED 2.0** — Owner Decision A (2026-12-22); Phân tích 00–04 đã viết lại; Thiết kế 05–06 đã soạn **Draft / Pending Gate DES**; **Delta AC/NFR Pending Owner confirmation**; `07_items`/`08_testing`/`09_review` thực thi vẫn khóa |
| Phiên bản | `2.0` |
| Ngày cập nhật | `2026-12-22` |
| Owner / reviewer | `sdlc-pm` (điều phối, tổng hợp) / Owner Decision A ghi nhận 2026-12-22; independent design reviewer **Pending**; PM không tự ký thay Owner/khách hàng |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) · [agent_qa.md](../../../.agents/rules/agent_qa.md) · [documentation_standards.md](../../../.agents/rules/documentation_standards.md) |
| Quyết định nguồn | Review phân tích/thiết kế Sprint 14 (2026-12-22) → Chủ dự án chọn **phương án A**: **CRM là module thứ 11 in-process trong Modular Monolith**; tiếp tục Sprint 14 theo hướng docs-only trước khi code |

---

## 1. Mục Tiêu & Phạm Vi Sprint 14 (sau Quyết định A)

Xây dựng **Module Quản Lý Khách Hàng & Nghiệp Vụ Với Khách Hàng (`crm`)** trong mô hình **Modular Monolith SME**:

- **Vị trí kiến trúc:** module thứ **11** in-process trong một backend Quarkus fast-jar duy nhất, cùng Core + 10 module hiện hữu (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`). Thư mục `plugins/crm` và package `com.vn9melody.openerp.plugins.crm.*` là **legacy path** theo quy ước hiện hành; **không** dựng runtime/container riêng hay manifest runtime cho module.
- **Dữ liệu:** sở hữu schema thống nhất `public` dưới `tenant_id` + RLS fail-closed, Entity Registry `@RegisterEntity(moduleKey="crm")`, persistence unit `pu-crm`, Flyway migration tập trung; **không** schema `tenant_<id8>_crm`, không DDL runtime.
- **Tích hợp:** chỉ qua interface CDI công bố trong package `api/` của module sản xuất (DTO record) hoặc event in-process qua `ModuleEventPublisher` + `module_outbox_events` (idempotent `event_id`); **không** gọi REST nội bộ hoặc giao thức/hàng đợi liên module (theo AGENTS.md điều cấm #24: chỉ CDI `api/` hoặc outbox in-process), không `/api/v1/internal/*`, không import internal `entity/repository/service` của module khác. Inventory hiện **chưa có** interface công bố cho available/reserve/release; contract đề xuất được ghi rõ trong `ADR-S14-002` / `ANL-S14-001` là phần thiết kế cần bổ sung ở inventory khi triển khai.
- **UI:** một web dist same-origin, bundle `/modules/crm/main.js`, route `/apps/crm`; route-driven state, anti-modal, shared components `@shared/*`, 100% i18n, Zero-Emoji, stable element ID, Context Continuity, static cache build-token và kiểm chứng served==local.
- **Phạm vi nghiệp vụ:** Customer 360, Lead/Duplicate/Routing/Conversion, Multi-Pipeline & Forecast, Price List/Quotation versioning, Sales Order/Credit Limit/Inventory reservation, Contract & AR Ledger/Aging, RMA/RMA settlement, Ticket/SLA/CSAT, Activities/Tasks, DOA/SoD & 4-layer immutable audit, Dynamic Form Builder, document-template output/email.
- **Đợt 2026-12-22 là docs-only:** cập nhật 00–04, tạo 05–06, ghi nhận quyết định/AC delta; **không** viết code `plugins/crm`, **không** sửa `ModuleKey`/`ModuleRegistry`/tests/AGENTS/rules/code hiện hành. Việc mở rộng 10 → 11 module chỉ được thực hiện ở bước implementation sau khi Owner chốt delta AC/NFR và Gate DES đạt.

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Bước | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `00` | `READ-S14-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, bản đồ tài liệu, quyết định Owner A, gate checklist, ID reservation/backlog | `2.0` | Active |
| `01` | `RAW-S14-001` | [01_RAW-S14-001_crm_customer_requirements.md](./01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) | Yêu cầu gốc CRM: 8 trụ cột + 2 nhóm nền tảng, vai trò, ràng buộc module #11 in-process; giữ lịch sử 0.4 | `1.0` | Rewritten — Pending Owner review |
| `02` | `ANL-S14-001` | [01_ANL-S14-001_crm_customer_workflows.md](./02_analysis/01_ANL-S14-001_crm_customer_workflows.md) | Customer 360, sổ công nợ, 10 luồng, BR-C01..C23, 12 EC, 31 US, UI/UX & ma trận Desktop/Mobile; giữ lịch sử 0.4 | `1.0` | Rewritten — Pending Owner review |
| `03` | `BENCH-S14-001` | [01_BENCH-S14-001_crm_customer_benchmarks.md](./03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md) | Đối sánh 10 hệ thống CRM/ERP quốc tế & Việt Nam, nguồn/ngày truy cập, 12 bài học in-process; giữ lịch sử 0.1 | `1.0` | Updated — Pending review |
| `04` | `CONF-S14-001` | [01_CONF-S14-001_sprint_14_scope_and_ac.md](./04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) | Q1–Q13 chốt cụ thể, scope in/out, 33 AC (`AC-01..AC-33`), ma trận Dual-Mode, phụ lục trace sơ bộ; lưu lịch sử `1.0 APPROVED 2026-11-15` | `2.0` | Reworked — **Pending Owner confirmation for delta AC/NFR** |
| `05` | `SOL-S14-001` | [01_SOL-S14-001_crm_module_solution.md](./05_solutions/01_SOL-S14-001_crm_module_solution.md) | Giải pháp tổng thể module CRM in-process, phạm vi/không phạm vi, trade-off, tích hợp các module hiện hữu | `1.0` | Design Draft — Pending Gate DES |
| `05` | `ADR-S14-001` | [02_ADR-S14-001_crm_module_11_modular_monolith.md](./05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) | ADR mở rộng 10 → 11 module in-process; Owner decision A 2026-12-22; danh sách thay đổi đăng ký module/test/migration ở bước implementation | `1.0` | Design Draft — Pending Gate DES |
| `05` | `ADR-S14-002` | [03_ADR-S14-002_crm_inprocess_integration_contracts.md](./05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) | ADR contract tích hợp in-process với `inventory`, `workflow`, `form`, `document-template`, `in-app-notification`, `employee`/`org-structure`/`catalog`; đề xuất API còn thiếu và event outbox | `1.0` | Design Draft — Pending Gate DES |
| `06` | `TRACE-S14-001` | [01_TRACE-S14-001_crm_traceability.md](./06_designs/01_TRACE-S14-001_crm_traceability.md) | Ma trận AC ↔ US ↔ BR ↔ luồng ↔ EC ↔ DES ↔ test dự kiến; NFR/Not Run/limitation dự kiến | `1.0` | Draft — Pending Gate DES |
| `06` | `DES-ARCH-S14-001` | [01_DES-ARCH-S14-001_crm_module_architecture.md](./06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) | Kiến trúc module, dependency graph, ports/outbox, transaction/tenant GUC/RLS, module toggle/off, UI bundle `/modules/crm/main.js` + route `/apps/crm`, bảo mật/hiệu năng | `1.0` | Design Draft — Pending Gate DES |
| `06` | `DES-DB-S14-001` | [01_DES-DB-S14-001_crm_database_design.md](./06_designs/db/01_DES-DB-S14-001_crm_database_design.md) | Schema `public`, Flyway additive, `tenant_id NOT NULL` + RLS ENABLE/FORCE + grant `openerp_app`, `pu-crm`, Entity Registry, unique/idempotency/audit/outbox/inbox, backup/rollback | `1.0` | Design Draft — Pending Gate DES |
| `06` | `DES-API-S14-001` | [01_DES-API-S14-001_crm_api_design.md](./06_designs/api/01_DES-API-S14-001_crm_api_design.md) | 4 khuôn mẫu response, `code` UPPER_SNAKE_CASE, DTO record, `ResponseKey`, `@JsonProperty` snake_case + mapping FE, endpoint list/detail/subresource, enum filter 200/400, permission/data scope, module disabled 403, `@ConfigProperty`, contract in-process, test matrix PostgreSQL/Redis thật | `1.0` | Design Draft — Pending Gate DES |
| `06` | `DES-UI-S14-001` | [01_DES-UI-S14-001_crm_ui_design.md](./06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) | Route/alias map, URL state, Customer 360 nested, shared component, header/copy/alignment, table mặc định 100/context menu/scroll, mobile filter/drawer, stable ID, Context Continuity, static cache, viewport matrix | `1.0` | Design Draft — Pending Gate DES |
| `07` | `FEAT/TASK-*` | `07_items/` *(Chưa tạo)* | Chỉ tách item sau khi Owner xác nhận delta AC/NFR + Gate DES đạt + PM cấp ID cụ thể (`FEAT-88`, `TASK-804..813` đang reserved) | — | Locked (Pending Owner + DES) |
| `08` | `TP/TR-S14-001` | `08_testing/` *(Chưa tạo)* | QA plan + **một TR canonical duy nhất** `TR-S14-001`; Dual-Mode + evidence theo rule hiện hành | — | Locked |
| `09` | `REV-S14-001` | [01_REV-S14-001_sprint_14_analysis_design_review.md](./09_review/01_REV-S14-001_sprint_14_analysis_design_review.md) | Biên bản review phân tích/thiết kế 2026-12-22, ghi nhận Owner decision A và trạng thái remediation; chưa phải Gate DES/DoD closure | `1.0` | Completed review record — remediation in progress |

> **Thứ tự đọc chuẩn:** `00 → 01 → 02 → 03 → 04 → 05 (SOL → ADR-S14-001 → ADR-S14-002) → 06 (TRACE → DES-ARCH → DES-DB → DES-API → DES-UI) → 09/REV-S14-001 (bối cảnh review)`; `07/08/09 closure` chỉ mở sau gate.

---

## 3. Liên Kết Phụ Thuộc Module Hiện Hữu & Ràng Buộc Tích Hợp

| Module / nền tảng | Vai trò với module `crm` | Ràng buộc tích hợp in-process |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC chức năng + Data Scope (`Own / Team / Branch / All`), Audit log, Entity Registry, Module Registry & bật/tắt module theo tenant | Mọi query/mutation/cache/message dùng tenant context đã xác thực; RLS fail-closed dưới `openerp_app`; module tắt trả `403 MODULE_DISABLED_FOR_TENANT`; đăng ký `ModuleKey.CRM` + `ModuleRegistry` + `@RegisterEntity(moduleKey="crm")` khi triển khai |
| **`org-structure`** | Cây Chi nhánh / Phòng ban / Nhóm Kinh doanh (`branch_id`, `team_id`) phục vụ báo cáo & phân quyền dữ liệu | Interface CDI công bố trong `api/` hoặc Core scope projection đã có; package legacy `plugins/organization` giữ nguyên, tên module hiện hành là `org-structure` |
| **`catalog`** | Master Data dùng chung (nhóm khách hàng, nguồn khách, ngành nghề, tiền tệ, điều khoản thanh toán, lý do thắng/thua/trả hàng, loại Ticket) | Interface CDI `api/` hoặc projection; cấm hardcode danh mục tĩnh hoặc fix `size = 100`; phân trang chuẩn/`pageThrough` |
| **`employee`** | Nhân viên kinh doanh (`Sales Owner`), quản lý duyệt, CSKH/kỹ thuật | Mapping `employee_id` chuẩn hóa; đọc qua interface `api/` công bố/port; không import internal repository |
| **`form`** | Dynamic Form Builder cho Lead/Customer/Opportunity/Quotation/SO/Contract/RMA/Ticket/CSAT; 32 loại trường, `GRID`, `SIGNATURE`; kế thừa 3 tầng `System → Tenant → Branch` | Dùng module `form` hiện hữu trong monolith qua CDI/API hoặc snapshot đọc; giữ `System Locked Core Fields`, `custom_fields_data` JSONB + `form_version`; không tự dựng form engine riêng |
| **`workflow`** | Duyệt chiết khấu vượt ngưỡng, `Credit Override`, RMA/hoàn tiền, thay đổi hạn mức/điều khoản, đảo phiếu thu; trả kết quả callback | Dùng `workflow` hiện hữu qua in-process API/event; kiểm tra SoD (`actor_id`), 4-layer audit; không viết cây duyệt ad-hoc |
| **`document-template`** | Module hiện hữu cung cấp thiết kế/kết xuất Quotation, Sales Order, Contract B2B, AR statement + VietQR, RMA; Watermark/QR Verify/Email; event email hiện hành `doctpl.email.sent` | Gọi contract in-process đã công bố của `document-template` hoặc bổ sung contract sau khi xác nhận; không dựng engine PDF/DOCX/mail riêng; tuyệt đối không dùng tên event email cũ đã bãi bỏ |
| **`in-app-notification`** | Nhắc follow-up, cảnh báo Lead quá hạn, Báo giá sắp hết hạn, công nợ quá hạn, SLA Ticket, leo thang | Gửi event/interface in-process (`ModuleEventPublisher` hoặc API công bố); idempotent; không dùng hàng đợi ngoài |
| **`inventory`** | Nguồn chân lý SKU, tồn khả dụng (`Available Qty`), giữ/nhả hàng (`stock_reservations`), phiếu xuất/nhập trả (`DELIVERY_OUT`, `RETURN_IN`), event outbox thật | Hiện **chưa có interface CDI công bố** cho available/reserve/release trong `api/`; `ADR-S14-002` đề xuất contract mới (`PROPOSED`, cần bổ sung ở inventory khi triển khai). Event hiện hành: `inventory.reservation.created`, `inventory.reservation.released`, `inventory.voucher.posted`, `inventory.voucher.reversed`, ...; CRM nghe `inventory.voucher.posted` phân biệt voucher type. Không gọi REST nội bộ, không đọc/ghi bảng kho trực tiếp |
| **`attendance`** | Liên kết tuỳ chọn cho Check-in gặp khách/ghi nhận lịch làm việc (nếu bật) | Chỉ dùng interface `api/` công bố khi triển khai; không chặn luồng CRM cốt lõi |
| **`office-webapp`** | Liên kết tuỳ chọn mở/tệp đính kèm văn phòng (nếu dùng) | Dùng contract in-process công bố của `office-webapp`; không import internal |

---

## 4. Quyết Định Chủ Dự Án & Bảng Kiểm Tra Xác Nhận (Confirmation Gate Checklist)

> [!IMPORTANT]
> **Owner Decision A — 2026-12-22:** sau review phát hiện bộ 00–04 lỗi thời (kiến trúc cũ, chưa có 05–06, CRM chưa phải module), Chủ dự án chọn **phương án A — CRM là module thứ 11 in-process**, tiếp tục Sprint 14. Quyết định này là nguồn cho việc rewrite phân tích/thiết kế theo Modular Monolith. **Chưa được coi là phê duyệt** cho các AC/NFR/scope bổ sung tại `CONF-S14-001` 2.0 hoặc phê duyệt thiết kế (`Gate DES`).

| Hạng mục | Mô tả kiểm tra | Trạng thái | Nguồn / ghi chú |
| :--- | :--- | :--- | :--- |
| `OWNER-S14-A` | Chọn kiến trúc CRM = module thứ 11 in-process, tiếp tục Sprint 14 | **Recorded — Owner decision A 2026-12-22** | Chủ dự án phiên chính 2026-12-22 (điều phối viên chuyển tiếp) sau báo cáo review Sprint 14 |
| `RAW-S14-001` | Yêu cầu gốc CRM viết lại theo module #11 in-process; 8 trụ cột + 2 nhóm nền tảng; vai trò đủ | `1.0` Rewritten — Pending Owner review | Lịch sử `0.4`/`2026-11-15` giữ trong phụ lục lịch sử |
| `BENCH-S14-001` | 10 đối thủ, nguồn/ngày truy cập, 12 bài học in-process | `1.0` Updated — Pending review | Lịch sử `0.1` giữ trong phụ lục lịch sử |
| `ANL-S14-001` | 10 luồng, 23 BR, 12 EC, 31 US, UI/UX mới, contract in-process | `1.0` Rewritten — Pending Owner review | Lịch sử `0.4` giữ trong phụ lục lịch sử |
| `CONF-S14-001` (lịch sử) | Bản `1.0 APPROVED 2026-11-15` đã chốt Q1–Q13 & AC-01..AC-23 theo baseline cũ | **Lịch sử — Superseded bởi 2.0** | Không dùng làm bằng chứng phê duyệt cho kiến trúc module #11 hoặc AC/NFR mới |
| `CONF-S14-001` (hiện hành) | Q1–Q13 chốt cụ thể; 33 AC; scope in/out; delta AC/NFR | `2.0` Reworked — **Pending Owner confirmation for delta AC/NFR** | Owner cần xác nhận danh sách delta ghi trong CONF 2.0 §5 trước khi mở 07/Dev |
| `SOL-S14-001` / `ADR-S14-001` / `ADR-S14-002` | Giải pháp tổng thể, ADR 10 → 11 module, ADR hợp đồng tích hợp in-process | `1.0` Design Draft — Pending Gate DES | Architect soạn; cần PM + reviewer kiểm gate DES; **chưa Approved** |
| `DES-ARCH/DB/API/UI-S14-001` & `TRACE-S14-001` | Thiết kế kiến trúc, DB/RLS, API, UI, truy vết | `1.0` Design Draft — Pending Gate DES | Chưa kiểm xong gate DES; chưa tạo `07_items`/`08_testing` |
| `Gate DES` | Đủ thiết kế để code; không còn blocker Critical/High; AC delta được Owner chốt | **Pending** | PM sẽ kiểm gate sau khi Owner xác nhận delta AC/NFR |
| `07_items` / `08_testing` / `09_review` (thực thi) | Tách item, QA plan/TR canonical, DoD review | **Locked** | Chỉ mở sau Gate DES; `09_review/01_REV-S14-001` hiện chỉ là biên bản review phân tích/thiết kế |

---

## 5. Danh Mục ID, Reservation & Backlog/Kế Hoạch

> Reservation là cấp số toàn repo, không reset theo sprint, không tái sử dụng; reservation chưa dùng giữ trạng thái `Reserved`. Trạng thái công việc thực tế nằm tại item riêng trong `07_items/` (chưa tạo cho Sprint 14).

### 5.1. ID đã dùng trong đợt Rework/Design 2026-12-22

| Nhóm ID | ID | Mục đích | Trạng thái |
| :--- | :--- | :--- | :--- |
| Reading guide | `READ-S14-001` | Index Sprint 14 | `2.0` Active |
| Yêu cầu / phân tích / benchmark | `RAW-S14-001`, `ANL-S14-001`, `BENCH-S14-001` | Rewrite 00–04 theo Owner A + rule mới | `1.0` Rewritten/Updated — Pending review |
| Confirmation | `CONF-S14-001` | Scope & AC; lịch sử 1.0 (2026-11-15) + bản 2.0 delta | `2.0` Pending Owner confirmation |
| Solution / ADR | `SOL-S14-001`, `ADR-S14-001`, `ADR-S14-002` | Solution + ADR module #11 + ADR contract in-process | `1.0` Design Draft — Pending Gate DES |
| Design | `DES-ARCH-S14-001`, `DES-DB-S14-001`, `DES-API-S14-001`, `DES-UI-S14-001` | Thiết kế kiến trúc/DB/API/UI | `1.0` Design Draft — Pending Gate DES |
| Traceability | `TRACE-S14-001` | Ma trận AC ↔ US ↔ BR ↔ luồng ↔ EC ↔ DES ↔ test | `1.0` Draft |
| Review record | `REV-S14-001` | Biên bản review phân tích/thiết kế & ghi nhận Owner decision A | `1.0` Completed (review record; không phải Gate DES/DoD closure) |
| Global process task | `TASK-802` | PM: Rework phân tích 00–04 + tạo thiết kế 05–06 Sprint 14 (docs-only) | **In Review** — [TASK-802](../../project_management/07_items/TASK-802_sprint_14_crm_rework_analysis_design.md) |

### 5.2. Reservation cho bước implementation / QA / closure (chưa tạo item)

| Nhóm ID | Dải / số lượng | Mục đích dự kiến | Trạng thái |
| :--- | :--- | :--- | :--- |
| `FEAT-88` | 1 | Feature tổng module CRM #11 in-process (chỉ dẫn link task con, không tự Done) | Reserved — chưa tạo file |
| `TASK-804` … `TASK-813` | 10 | Task triển khai DB/module registry, backend domain/API, tích hợp in-process, UI Web/Mobile, build/QA/docs, gate | Reserved — cấp cụ thể khi mở `07_items` (`TASK-803` dành cho F-19 `.claude/agents` ở nhánh/PR riêng) |
| `BUG-810` … `BUG-820` | 11 | Defect QA trong Sprint 14 (nếu phát sinh) | Reserved |
| `REFACTOR-32` … `REFACTOR-34` | 3 | Refactor trong phạm vi CRM nếu được duyệt | Reserved |
| `TR-S14-001` | 1 (canonical) | **Một TR canonical duy nhất** của Sprint 14; cập nhật tại chỗ theo version | Reserved |
| `REV-S14-002` | 1 | Gate DES/DoD review về sau (không ghi đè `REV-S14-001` review record) | Reserved |

### 5.3. Backlog / Kế hoạch kế tiếp

1. **Owner xác nhận delta AC/NFR** tại `CONF-S14-001` 2.0 §5 (gồm Q5 A+B, AC-24..AC-33, các mục Out-of-Scope bổ sung) — hiện `Pending Owner confirmation`; PM chưa tự ký.
2. **PM/Architect kiểm Gate DES** cho `SOL/ADR/DES/TRACE`; nếu cần reviewer độc lập, PM giao người review; ghi rõ kết luận/nguồn.
3. **Mở `07_items/`**: tạo `FEAT-88`, cấp `TASK-804..` theo thiết kế; cập nhật reservation/backlog tại đây trước khi giao Dev.
4. **Code & QA**: triển khai module #11 theo ADR-S14-001/002 (bao gồm cập nhật ModuleKey/ModuleRegistry/tests/migration/build web khi được duyệt), sau đó mở `08_testing/` với một `TR-S14-001` canonical, evidence/regression theo `agent_qa.md` §2.6.
5. **DoD/closure**: `REV-S14-002` (hoặc biên bản closure) chỉ sau QA + Owner acceptance + PR merge; giữ `REV-S14-001` là review record lịch sử.

---

## 6. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Nguồn / Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| `1.0` | `2026-11-15` | AI BA & Coordinator; Chủ dự án phê duyệt baseline cũ | Bộ 00–04 baseline: kiến trúc plugin cũ, RAW 0.4, ANL 0.4, BENCH 0.1, CONF 1.0 (23 AC), tuyên bố mở bước 05 | **Lịch sử — đã thay thế** bởi Rework 2.0; không còn là baseline kiến trúc/AC hiện hành |
| `2.0` | `2026-12-22` | Owner decision A 2026-12-22; PM tổng hợp theo review 2026-12-22 | Rewrite 00–04 theo Modular Monolith module #11 in-process + rule follow-up 4/5/PR #177 đã merge; tạo 05–06 (SOL/ADR/DES/TRACE); ghi nhận delta AC/NFR Pending Owner; thêm review record `REV-S14-001`; giữ lịch sử 1.0 trong từng tài liệu | **REWORKED — Analysis Pending Owner review; Design Draft Pending Gate DES; delta AC/NFR Pending Owner confirmation** |
