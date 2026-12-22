# SOL-S14-001 — Giải Pháp Tổng Thể Module Quản Lý Khách Hàng & Nghiệp Vụ Khách Hàng (`crm` — Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S14-001 / Solution / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22) / `1.1` / `2026-12-22` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập) |
| Đầu vào | Owner decision A 2026-12-22; [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0; [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1; [RAW-S14-001](../01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) 1.1; [BENCH-S14-001](../03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md) 1.1; [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [AGENTS.md](../../../../AGENTS.md) |
| Đọc trước / đọc tiếp | Đọc trước: [00_READING_GUIDE.md](../00_READING_GUIDE.md) → 01 → 02 → 03 → [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md). Đọc tiếp: [ADR-S14-001](./02_ADR-S14-001_crm_module_11_modular_monolith.md) → [ADR-S14-002](./03_ADR-S14-002_crm_inprocess_integration_contracts.md) → [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) → `06_designs/` (ARCH/DB/API/UI) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Soạn giải pháp tổng thể module `crm` thứ 11 in-process theo Owner decision A 2026-12-22; đối chiếu code baseline `ModuleKey`/`ModuleRegistry`/`plugins/pom.xml`/`build-web-sme.mjs`/`V12.x`; ghi rõ phần Đã tồn tại trong code / Đề xuất / Chưa triển khai / Pending Gate DES |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Cập nhật theo `CONF-S14-001` 3.0 (Owner confirmation 2026-12-22): bổ sung Referral chỉ lưu người giới thiệu (§5.6, `AC-34`), cập nhật phạm vi 34 AC/32 US/24 BR/13 EC, rủi ro `R-10`/`R-11`, giai đoạn G0; PM Gate DES PASS có điều kiện (`REV-S14-002`), independent reviewer Pending; giữ 1.0 lịch sử. |

> **Quy ước trạng thái trong tài liệu:** **Đã tồn tại trong code** = đã kiểm chứng tại baseline nhánh `docs/sprint-14-crm-monolith-rework`; **Đề xuất** = thiết kế cần triển khai ở bước implementation; **Chưa triển khai** = chưa có code/tài liệu thực thi. **PM Gate DES đã PASS có điều kiện (`REV-S14-002`, 2026-12-22)** trên cơ sở `CONF-S14-001` 3.0 được Owner xác nhận; **independent design reviewer vẫn Pending**; tài liệu không tuyên bố `Approved` của reviewer độc lập. Đợt 2026-12-22 là **docs-only**, không sửa `src/`, `plugins/`, `ModuleKey`, `ModuleRegistry`, tests, migration hay rules.

---

## 1. Tóm Tắt Điều Hành

Sprint 14 xây dựng **module Quản Lý Khách Hàng & Nghiệp Vụ Với Khách Hàng (`crm`)** — **module nghiệp vụ thứ 11 in-process** trong Modular Monolith SME (Core + 11 module trong một backend Quarkus fast-jar duy nhất; legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`).

- **Vị trí:** đăng ký `ModuleKey.CRM`, `ModuleRegistry` (11 module), `@RegisterEntity(moduleKey="crm")`, persistence unit `pu-crm`, schema `public` + `tenant_id` + RLS fail-closed dưới role `openerp_app`; UI tĩnh `/modules/crm/main.js`, route `/apps/crm`; manifest tĩnh `GET /api/v1/modules/ui-manifest` lọc module `ACTIVE` + permission.
- **Tích hợp:** chỉ in-process — interface CDI `api/` (DTO record, cùng transaction JTA) hoặc outbox `ModuleEventPublisher` → `module_outbox_events` (idempotent `event_id`) → `ModuleEventHandler`. Không REST nội bộ, không RPC/broker nội bộ, không `/api/v1/internal/*`, không import `entity`/`repository`/`service`/`resource` nội bộ module khác.
- **Phạm vi nghiệp vụ:** 10 luồng của `ANL-S14-001` (Lead/Duplicate/Routing/Convert, Multi-Pipeline & Forecast, Price List/Quotation versioning, Sales Order/Credit Limit/Inventory reservation/Pre-order, Contract & AR Ledger/Aging, RMA khép kín, Ticket SLA/CSAT & Activities, DOA/SoD & 4-layer audit, Dynamic Form Builder qua module `form`, Document output/email qua module `document-template`), phủ `AC-01`–`AC-34`, `US-S14-01`–`US-S14-32`, `BR-C01`–`BR-C24`, `EC-01`–`EC-13`.
- **Đợt 2026-12-22:** chỉ tạo tài liệu 05–06. Không viết code `plugins/crm`, không sửa `ModuleKey`/`ModuleRegistry`/`plugins/pom.xml`/`angular.json`/`build-web-sme.mjs`/tests/migration/AGENTS/rules. Toàn bộ thay đổi implementation nằm trong `ADR-S14-001` và các task implementation sau Gate DES.

---

## 2. Mục Tiêu & Phạm Vi Sprint 14

### 2.1. Mục tiêu

| Mã | Mục tiêu | Đo lường / AC |
| :--- | :--- | :--- |
| `G-01` | Đưa `crm` thành module thứ 11 in-process, không tạo runtime/process/schema riêng, không phá 10 module hiện hữu | `AC-02`, `AC-24` |
| `G-02` | Cung cấp Customer 360, Lead→Convert, Pipeline/Kanban/Guardrails, Price List/Quotation versioning, Sales Order, Contract/AR/Aging, RMA, Ticket/SLA/CSAT, Activities/Tasks, Reports | `AC-03`–`AC-16` |
| `G-03` | Tích hợp in-process an toàn với `inventory`, `workflow`, `form`, `document-template`, `in-app-notification`, `employee`, `org-structure`, `catalog`, Core IAM | `AC-02`, `AC-07`, `AC-09`, `AC-14`, `AC-22`, `AC-23`, `AC-24` |
| `G-04` | Đảm bảo multi-tenant/RLS fail-closed, RBAC + Data Scope, SoD, 4-layer audit bất biến | `AC-01`, `AC-10`, `AC-21` |
| `G-05` | API 4 khuôn mẫu, `code` chuẩn hóa, DTO record, `ResponseKey`, JSON snake_case đồng bộ UI; test PostgreSQL + Redis thật | `AC-17`, `AC-20` |
| `G-06` | UI Data View chuẩn ERP: mặc định 100 hàng/trang, sticky header/footer, context menu, URL-driven state, shared components, i18n 100%, Zero-Emoji, stable ID, Context Continuity, static cache/served==local | `AC-18`, `AC-19`, `AC-29`–`AC-33` |

### 2.2. Trong phạm vi (In-Scope)

1. Nền tảng module #11: `ModuleKey.CRM`, `ModuleRegistry` 11 module, `plugin-crm` artifact `lib`, UI `/modules/crm/main.js`, route `/apps/crm`, migration Flyway additive sau `V12.13.0`, bật/tắt module theo tenant.
2. Toàn bộ 10 luồng nghiệp vụ `ANL-S14-001` §2 và 41 bảng `crm_*` tại `DES-DB-S14-001`.
3. Tích hợp in-process: 3 contract đề xuất cho `inventory` (`InventoryAvailabilityApi`, `InventoryReservationApi`, `InventoryVoucherApi` — `PROPOSED`), các contract hiện hữu của `workflow`/`form`/`employee`/`org-structure`/`catalog`, bổ sung contract `document-template` (`PROPOSED`) và consumer event `in-app-notification` (`PROPOSED`).
4. Bộ API `/api/v1/crm/**` theo `DES-API-S14-001`; UI Web + Mobile theo `DES-UI-S14-001`.
5. Delta đã được Owner xác nhận 2026-12-22: direct sales path (Q1), Pre-order/Backorder (Q5 A+B), RMA variants (`CREDIT_NOTE`/`REFUND`/`EXCHANGE`, `restocking_fee`), CSAT khi đóng Ticket, Tenant config (US-24) + 3 vai trò CFO/Kế toán trưởng/Quản lý Chi nhánh/Kiểm toán, Referral chỉ lưu người giới thiệu (`AC-34`), Customer 360 nested route / UI rules mới (`AC-25`–`AC-33`).

### 2.3. Ngoài phạm vi (Out-of-Scope)

- Kho hàng vật lý, giá vốn, sổ kho (thuộc `inventory`); kế toán GL/hóa đơn điện tử; Marketing Automation/Call Center VoIP; **tính/thu chi Referral Commission (công thức/phiếu/ledger hoa hồng)** — Out-of-Scope phase sau; Sprint 14 chỉ lưu thông tin người giới thiệu (`AC-34`).
- Viết code/migration/build/test thực tế trong đợt 2026-12-22; tạo `07_items/` hoặc `08_testing/`.
- Sửa contract dùng chung của 10 module hiện hữu ngoài phần bổ sung đã ghi rõ trong `ADR-S14-002` (các bổ sung đó phải qua implementation task và kiểm regression).

### 2.4. Điều kiện tiên quyết & phụ thuộc

| Mã | Điều kiện | Trạng thái | Ảnh hưởng nếu chưa có |
| :--- | :--- | :--- | :--- |
| `P-01` | Owner xác nhận delta AC/NFR tại `CONF-S14-001` 3.0 §5 (`AC-24`–`AC-34`, sửa `AC-01..23`, Q1/Q5/RMA/CSAT/US-24/vai trò, Referral partial scope) | **Đã đạt — Owner interactive 2026-12-22** (`CONF-S14-001` 3.0 APPROVED delta) | Không còn blocker delta; `07_items` đã mở sau Gate DES |
| `P-02` | PM/reviewer kiểm Gate DES cho bộ 05–06 | **PM Gate DES PASS có điều kiện — `REV-S14-002` (2026-12-22)**; independent reviewer **Pending** | Đủ điều kiện mở `07_items`/`08_testing`; code tiếp tục chờ điều kiện task/contract |
| `P-03` | `inventory` bổ sung 3 API in-process `PROPOSED` và mở rộng payload event `inventory.voucher.posted` (hiện chỉ có `tenant_id`/`warehouse_id`/`sku_id`) | **Chưa triển khai** | Không thể giữ hàng đồng bộ, không phân biệt `DELIVERY_OUT`/`RETURN_IN` |
| `P-04` | `document-template` bổ sung API CDI render/email `PROPOSED` và phát event `doctpl.email.sent` qua outbox (hiện event mới chỉ khai báo trong manifest, chưa thấy `ModuleEventPublisher.publish`) | **Chưa triển khai** | Không tự ghi Email vào Customer 360 Timeline |
| `P-05` | `workflow` có sẵn definition key cho CRM (chiết khấu, credit override, RMA, hợp đồng, đảo phiếu thu, merge, credit limit) | **Chưa triển khai** (cần seed/cấu hình) | Không mở được luồng duyệt, phải báo lỗi cấu hình rõ |
| `P-06` | `in-app-notification` bổ sung consumer event CRM `PROPOSED` | **Chưa triển khai** | Không tự sinh cảnh báo Lead/SLA/Công nợ/Hợp đồng |
| `P-07` | Shared components UI (`app-page-header`, `app-filter-toolbar`, `app-table`, `app-drawer`...) đã có; cần kiểm tra hỗ trợ `hostId`/`inputId`/`buttonId`/`panelId` | **Đã tồn tại trong code** (một phần), cần rà khi implementation | Nếu thiếu sẽ chặn UI AC-18/30/32 |

---

## 3. Kiến Trúc Tổng Thể Module `crm` (Module Thứ 11 In-Process)

### 3.1. Sơ đồ tổng thể

```mermaid
flowchart TB
    subgraph FE["Same-origin Web/Mobile"]
        HOST["@shared/module-host<br/>GET /api/v1/modules/ui-manifest"]
        CRMW["/modules/crm/main.js<br/>op-crm-app · route /apps/crm"]
        HOST --> CRMW
    end
    subgraph BE["Một backend Quarkus fast-jar"]
        F1["TenantGucFilter + ModuleAccessFilter<br/>tenant_modules ACTIVE / 403 MODULE_DISABLED_FOR_TENANT"]
        CRM["Module CRM (module #11)<br/>com.vn9melody.openerp.plugins.crm.*<br/>resource / service / repository / entity / api"]
        CORE["Core: ModuleRegistry · TenantModuleService<br/>EntityRegistryService · ModulePermissionSeeder · Audit"]
        EV["ModuleEventPublisher -> module_outbox_events<br/>ModuleEventDispatcher / RelayJob"]
        PU["pu-crm (schema public, GUC tenant, RLS FORCE)<br/>role openerp_app"]
        INTC["Cross-module CDI api/ + SDK ports<br/>inventory · workflow · form · doctpl<br/>employee · org-structure · catalog · notification"]
        F1 --> CRM
        CORE --> F1
        CRM --> PU
        CRM --> INTC
        CRM --> EV
        EV --> CRM
    end
    PG[("PostgreSQL 16 — schema public<br/>41 bảng crm_* + tenant_id + RLS")]
    RD[("Redis 7 — session/cache/lock")]
    CRMW -->|"/api/v1/crm/** + Bearer"| F1
    PU --> PG
    BE --> RD
```

### 3.2. Thành phần trong module `crm` (Đề xuất)

| Thành phần | Package / đường dẫn | Trách nhiệm | Trạng thái |
| :--- | :--- | :--- | :--- |
| REST resources | `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/resource/**` | `/api/v1/crm/**`, `@RequirePermission("crm:*")`, 4 khuôn mẫu response | Chưa triển khai |
| Application services | `...plugins.crm.service/**` | Domain rules, state machine, credit lock, RMA, SLA, SoD, audit 4 tầng | Chưa triển khai |
| Entities / repositories | `...plugins.crm.entity/**`, `...repository/**` | 41 entity `@RegisterEntity(moduleKey="crm")`, Panache repository, `@PersistenceUnit("pu-crm")` | Chưa triển khai |
| Published API (`api/`) | `...plugins.crm.api/**` | DTO record + interface CDI công bố nếu module khác cần (không lộ entity) | Chưa triển khai |
| Event handlers | `...plugins.crm.service/event/**` | `ModuleEventHandler` tiêu thụ `inventory.*`, `workflow.instance.completed`, `doctpl.email.sent` | Chưa triển khai |
| Outbox publisher facade | `...plugins.crm.service/CrmEventPublisher` | Gọi `ModuleEventPublisher` với `idempotencyKey` ổn định | Chưa triển khai |
| UI Web module | `plugins/crm/web/src/**` project `crm-plugin` | Custom element `op-crm-app`, build ra `/modules/crm/main.js` | Chưa triển khai |
| UI Mobile | tái sử dụng bundle `/modules/crm/main.js` trên Ionic host | Màn Mobile tối giản theo `ANL-S14-001` §6.10 | Chưa triển khai |
| Migration | `src/backend/src/main/resources/db/migration/V12.14.0__crm_module_schema.sql`, `V12.15.0__crm_module_seed.sql` | Bảng, RLS, grant, contract view (nếu có), backfill `tenant_modules` | Chưa triển khai |
| PU config | `src/backend/src/main/resources/application.properties` (`pu-crm`) | `datasource=<default>`, `multitenant=DATABASE`, `packages=...plugins.crm.entity`, `database.generation=none` | Chưa triển khai |

### 3.3. Ranh giới Core vs. module `crm` vs. module khác

| Vùng | Sở hữu | Không được làm |
| :--- | :--- | :--- |
| Core | Auth/session, tenant context, RBAC functional + Data Scope, `ModuleRegistry`, `tenant_modules`, `ModulePermissionSeeder`, `ModuleAccessFilter`, `module_outbox_events`, `sys_entity_registry`, audit Core, Entity Registry | Không chứa logic CRM (Lead, Quotation, AR, RMA, Ticket...) |
| `crm` | 41 bảng `crm_*`, toàn bộ nghiệp vụ khách hàng/đơn hàng/công nợ/trả hàng/ticket/CSAT/audit CRM | Không đọc/ghi bảng module khác; không import internal module khác; không quản lý tồn kho |
| `inventory` | SKU, tồn khả dụng, giữ/nhả hàng, phiếu xuất/nhập, event kho | Không chứa logic giá bán/hạn mức/khách hàng |
| `workflow` | Định nghĩa/quy trình duyệt, task, callback event | CRM không dựng cây duyệt ad-hoc |
| `form` | Định nghĩa form 3 tầng, response/file | CRM không dựng form engine riêng |
| `document-template` | Template, render PDF/DOCX/XLSX, watermark, QR Verify, Email | CRM không dựng PDF/DOCX/mail engine |
| `in-app-notification` | Lưu/đọc thông báo, preference | CRM không tự ghi bảng notification |
| `org-structure` / `employee` / `catalog` | Cơ cấu tổ chức, nhân sự, danh mục dùng chung | CRM không lưu bản sao làm nguồn sự thật |

### 3.4. Luồng dữ liệu nghiệp vụ chính (tóm tắt 10 luồng)

| Luồng (`ANL-S14-001` §2) | Đầu vào → Đầu ra | Module tương tác | Dữ liệu chính |
| :--- | :--- | :--- | :--- |
| Luồng 1 — Lead/Duplicate/Routing/Convert + Direct path | Lead → Account + Contact + Opportunity; hoặc direct path cho khách hiện hữu | `catalog`, `employee`, `org-structure`, `in-app-notification` | `crm_leads`, `crm_accounts`, `crm_contacts`, `crm_opportunities`, `crm_lineage_edges` |
| Luồng 2 — Opportunity Pipeline & Forecast | Stage move + guardrails + weighted forecast | `workflow` (khi cần duyệt), `catalog` | `crm_pipelines`, `crm_pipeline_stages`, `crm_opportunities` |
| Luồng 3 — Price List & Quotation versioning | Price list → Quotation v1..vN, Available Qty, discount approval | `inventory` (availability), `workflow` (discount) | `crm_price_lists`, `crm_price_list_items`, `crm_quotations`, `crm_quotation_versions`, `crm_quotation_lines` |
| Luồng 4 — Sales Order, Credit, Inventory, Pre-order | Confirm SO → lock credit → reserve stock (sync) → delivery progress via event | `inventory`, `workflow` (credit override), `crm` credit snapshot | `crm_sales_orders`, `crm_sales_order_lines`, `crm_credit_snapshots`, `crm_receivable_ledger` |
| Luồng 5 — Contract & AR | Contract + milestones + receipt + allocation + aging ledger | `in-app-notification`, `document-template` | `crm_contracts`, `crm_payment_milestones`, `crm_payment_receipts`, `crm_payment_allocations`, `crm_receivable_ledger` |
| Luồng 6 — RMA khép kín | RMA approve → RETURN_IN (inventory) → posted event → settlement | `workflow`, `inventory` | `crm_sales_returns`, `crm_sales_return_lines`, `crm_return_settlements` |
| Luồng 7 — Activities, Ticket SLA & CSAT | Activity/Task + Ticket SLA pause + CSAT | `in-app-notification`, `form` | `crm_activities`, `crm_tasks`, `crm_support_tickets`, `crm_ticket_sla_events`, `crm_csat_responses` |
| Luồng 8 — DOA/SoD & 4-layer audit | Approval history, field diff, lineage, append-only ledger | `workflow`, Core audit | `crm_approval_history`, `crm_field_diffs`, `crm_lineage_edges`, `crm_receivable_ledger` |
| Luồng 9 — Dynamic form | Form 3-tier → `custom_fields_data` + `form_version` | `form`, `workflow` (điều kiện) | `crm_form_snapshots`, cột `custom_fields_data`/`form_version` trên entity |
| Luồng 10 — Document output/email | Render/Watermark/QR/Email từ Drawer `?drawer=doc-output` | `document-template` | `crm_document_links`, `crm_email_logs`, `crm_activities` |

---

## 4. Tích Hợp Các Module Hiện Hữu (Hiện trạng vs. Đề xuất)

| Module | Hiện trạng đã kiểm chứng trong code | Contract CRM sử dụng | Trạng thái |
| :--- | :--- | :--- | :--- |
| `inventory` | Package `plugins/inventory/.../api` chỉ có enum/support/error code; `ReservationService` là service nội bộ; `InventoryOutboxPublisher` phát `inventory.reservation.created`, `inventory.reservation.released`, `inventory.voucher.posted`, `inventory.voucher.reversed`; payload hiện chỉ `tenant_id`/`warehouse_id`/`sku_id` | `InventoryAvailabilityApi`, `InventoryReservationApi`, `InventoryVoucherApi` (`PROPOSED`); nhận event `inventory.voucher.posted` (`DELIVERY_OUT`/`RETURN_IN`) | **Chưa triển khai** (cần bổ sung ở `inventory`) |
| `workflow` | SDK `WorkflowCommandPort` (`openInstance`, `progress`, `act`) đã tồn tại + `WorkflowEngineService` phát `workflow.instance.completed` | Dùng `WorkflowCommandPort` có sẵn; nhận `workflow.instance.completed`; SoD kiểm phía CRM | **Đã tồn tại trong code** (cần definition key CRM) |
| `form` | SDK `FormResponseQueryPort` đã tồn tại; form definition REST `/api/v1/form` hiện hữu | `FormResponseQueryPort`; đề xuất `FormDefinitionQueryApi` (`PROPOSED`) cho backend resolve 3 tầng | **Đã tồn tại một phần / Chưa triển khai phần definition** |
| `document-template` | REST `/api/v1/doctpl/outputs/render`, `/outputs`, `/emails/send`, `/emails`; `DocumentVerifyPort` đã có; event `doctpl.email.sent` có trong manifest lịch sử nhưng chưa thấy publish qua `ModuleEventPublisher` | `DocumentOutputApi`, `DocumentEmailApi` (`PROPOSED`); nhận event `doctpl.email.sent` (sau khi bổ sung publish) | **Chưa triển khai** |
| `employee` | SDK `EmployeeDirectoryPort` đã tồn tại | Tra cứu `employee_id`/owner/manager | **Đã tồn tại trong code** |
| `org-structure` | SDK `OrganizationDirectoryPort` đã tồn tại; legacy package `plugins/organization` | Chi nhánh/nhóm cho Data Scope và báo cáo | **Đã tồn tại trong code** |
| `catalog` | SDK `CatalogQueryPort` đã tồn tại (phân trang `PageResult`, không fix `size=100`) | Danh mục nguồn khách, ngành nghề, lý do thắng/thua/trả hàng, loại ticket | **Đã tồn tại trong code** |
| `in-app-notification` | Có `NotificationService` nội bộ; chưa có `ModuleEventHandler` cho event CRM | Đề xuất consumer event CRM (`PROPOSED`) | **Chưa triển khai** |
| Core IAM | `IamDirectoryPort`, `ModuleStatusPort`, `IamDirectoryPort`, `TenantContext`, `SecurityContextService` | Tenant context, permission, data scope, module status fail-closed | **Đã tồn tại trong code** |
| `attendance` / `office-webapp` | Module hiện hữu; không có contract CRM bắt buộc | Tùy chọn, không chặn luồng cốt lõi | **Tùy chọn** |

Chi tiết method/DTO/transaction/idempotency/error của toàn bộ contract nằm tại [ADR-S14-002](./03_ADR-S14-002_crm_inprocess_integration_contracts.md).

---

## 5. Phương Án Tổng Thể & Trade-Off

### 5.1. Tách module in-process thứ 11 vs. để ngoài monolith

| Tiêu chí | Phương án chọn: module #11 in-process | Phương án bị loại: tách runtime riêng |
| :--- | :--- | :--- |
| Tuân thủ kiến trúc | Đúng ADR-S22-001/002/003/004/005; 1 backend artifact, 1 schema `public`, 1 web dist | Trái ADR-S22-001, phải dựng process/protocol/schema riêng |
| Transaction | Confirm SO + credit + reserve có thể cùng JTA; rollback đồng bộ | Không rollback chung, phải bù trừ phức tạp |
| Vận hành SME | 4 container mặc định; không thêm broker/registry | Tăng tải vận hành, trái mục tiêu SME |
| Rủi ro chính | Ảnh hưởng test 10 module, entity count, manifest | Rủi ro tích hợp/vận hành cao hơn |
| Kết luận | **Chọn** (Owner decision A 2026-12-22) | Bị loại — trái ADR-S22-001 |

### 5.2. Đồng bộ CDI vs. outbox bất đồng bộ

| Nhu cầu | Cơ chế chọn | Lý do | Phương án bị loại |
| :--- | :--- | :--- | :--- |
| Kiểm tồn kho khi lập Báo giá | CDI đồng bộ `InventoryAvailabilityApi` | Cần số liệu ngay, không cache làm nguồn sự thật | Cache tồn trong CRM (sai lệch, trái BR-C05) |
| Giữ hàng khi Confirm SO | CDI đồng bộ `InventoryReservationApi` trong cùng JTA | Thiếu hàng phải rollback toàn bộ `Pending Exposure` (EC-03) | Outbox hai pha — không rollback được ngay |
| Cập nhật giao hàng | Outbox `inventory.voucher.posted` | Tiến trình kho bất đồng bộ, nhiều lần giao | Gọi polling/đọc bảng kho (cấm) |
| Nhắc SLA/công nợ/hợp đồng | Outbox event CRM → `in-app-notification` | Không chặn giao dịch chính | Ghi trực tiếp bảng notification (cấm) |
| Duyệt workflow | CDI mở instance + outbox callback `workflow.instance.completed` | Tách người duyệt khỏi giao dịch tạo; callback idempotent | Tự dựng bảng duyệt trong CRM |
| Gửi email/tài liệu | CDI render/email + outbox `doctpl.email.sent` | Tách engine tài liệu; timeline cập nhật sau | Nhúng mail engine/PDF riêng |

### 5.3. Snapshot đọc vs. gọi realtime cho báo cáo

- **Chọn:** báo cáo tổng hợp (Forecast, Phễu, AR Aging, CSAT) đọc từ dữ liệu module `crm` sở hữu; **không** gọi chéo realtime sang module khác cho mỗi dòng báo cáo. Cơ cấu `org-structure`/`employee` tra cứu qua port có cache Redis ngắn hạn (read-only, TTL ≤ 5 phút, key `crm:ref:{tenantId}:{type}:{id}`) hoặc batch lookup; không lưu bản sao làm nguồn sự thật.
- **Tồn kho khả dụng trên báo giá:** luôn gọi `InventoryAvailabilityApi` realtime (không lưu cache làm nguồn sự thật theo BR-C05); chỉ cache UI ngắn hạn trong bộ nhớ phiên, không lưu DB.
- **Lý do:** báo cáo không phụ thuộc uptime module khác; tránh N+1; vẫn tôn trọng RLS/Data Scope.

### 5.4. Pre-order / Backorder (Q5 — Owner-confirmed 2026-12-22: A mặc định + B tùy chọn tenant)

- **Mặc định A:** xác nhận SO gọi `InventoryReservationApi.reserve`; thiếu hàng trả `ERR_INSUFFICIENT_AVAILABLE_STOCK` (kèm tồn kho khác), transaction rollback, SO không chuyển `CONFIRMED`.
- **Tùy chọn B (tenant bật):** nếu thiếu hàng, SO chuyển `CONFIRMED_BACKORDER`; **không** gọi reserve, **không** cộng `Pending Exposure` cho phần chưa giữ, **không** tạo cam kết tồn kho ảo; khi hàng về phải gọi reserve thực tế rồi mới giao.
- **Trade-off:** B linh hoạt bán trước nhưng phải kiểm soát rủi ro; chọn cấu hình theo tenant, mặc định tắt B.

### 5.5. RMA settlement (Owner-confirmed 2026-12-22 — RMA variants)

- **Chọn:** RMA duyệt xong gửi `InventoryVoucherApi.createReturnIn` (tạo phiếu `RETURN_IN`); chỉ ghi `RETURN_CREDIT`/ hoàn tiền/đổi hàng sau event `inventory.voucher.posted` với `voucher_type = RETURN_IN`.
- **Lý do:** tránh giảm nợ trước khi thu hồi hàng (BR-C11, BR-C22); hỗ trợ `restocking_fee`/`accepted_return_amount`; `EXCHANGE` sinh SO giao bù liên kết.
- **Trade-off:** có độ trễ giữa duyệt RMA và giảm nợ; UI hiển thị trạng thái `APPROVED_WAIT_INVENTORY` rõ ràng.

### 5.6. Lưu Người Giới Thiệu — Referral (Owner-confirmed 2026-12-22: chỉ lưu thông tin)

- **Chọn:** Lead/Customer Account lưu `referrer_type` (`NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER`, mặc định `NONE`) và các trường `referrer_employee_id`, `referrer_account_id`, `referrer_name`, `referrer_phone`, `referrer_note`; validate theo loại (employee active/visible; customer cùng tenant/trong data scope, không tự giới thiệu; other bắt buộc tên), ghi Before/After Diff audit; hiển thị tên + mã trên UI.
- **Lý do:** đáp ứng nhu cầu theo dõi nguồn giới thiệu mà không mở rộng bài toán tài chính/hoa hồng; tách rõ khỏi phạm vi tính hoa hồng phase sau.
- **Không làm:** không bảng/endpoint/công thức/phiếu/ledger hoa hồng; không gửi PII người giới thiệu trong payload outbox; không tự động cập nhật lịch sử khi nhân viên/khách giới thiệu ngừng hoạt động (giữ snapshot + nhãn i18n "Không còn hiệu lực").

---

## 6. Rủi Ro & Giảm Thiểu

| Mã | Rủi ro | Mức | Giảm thiểu | Owner |
| :--- | :--- | :---: | :--- | :--- |
| `R-01` | Mở rộng 10 → 11 module phá test/lookup 10 module hoặc manifest | High | Cập nhật đầy đủ danh sách file ở `ADR-S14-001` §5; test 11 module/157 module permission/159 tổng permission/149 entity; regression 10 module | Dev + QA |
| `R-02` | `inventory` chưa có API công bố; reserve chạy transaction mới (`InventoryTx.requiringNew()`) gây không rollback chung | High | Triển khai `PROPOSED` APIs trong cùng JTA (`MANDATORY`) + test rollback EC-03; payload event mở rộng additive | Dev `inventory` + CRM |
| `R-03` | `doctpl.email.sent` chưa phát qua outbox | High | Bổ sung publish idempotent trong `document-template`; test consumer; nếu chưa có, timeline Email không cập nhật | Dev `document-template` |
| `R-04` | Sai lệch hạn mức công nợ khi xác nhận đồng thời | High | `SELECT FOR UPDATE` trên `crm_credit_snapshots` theo `customer_id`; test 5 request đồng thời PostgreSQL thật (AC-10) | Dev + QA |
| `R-05` | RLS/tenant bị bỏ sót ở bảng mới hoặc truy vấn báo cáo | High | V12.14 bật ENABLE/FORCE RLS + policy + grant cho toàn bộ 41 bảng; invariant check; test cross-tenant `openerp_app` | Dev + QA |
| `R-06` | Ghi nợ trước khi kho nhận hàng (RMA) hoặc hủy đơn khi đã giao | High | Chỉ settle sau `voucher.posted` `RETURN_IN`; chặn hủy khi `delivered_qty > 0`; test case | Dev + QA |
| `R-07` | Module `inventory`/`workflow`/`document-template` tắt | Medium | Fail-closed `403 MODULE_DISABLED_FOR_TENANT` qua `ModuleStatusPort`; thông báo cấu hình rõ | Dev |
| `R-08` | Outbox event lỗi/retry nhiều lần, payload chứa PII bị log | Medium | Không log payload; idempotency `event_id`/`idempotencyKey`; max attempts/backoff Core sẵn có; DLQ trạng thái `FAILED` + `last_error_code` | Dev |
| `R-09` | UI sinh mới vi phạm shared/stable ID/URL state/table | Medium | Tuân thủ `DES-UI-S14-001`; QA đo bounding box, ID, viewport matrix; regression shared | UI Dev + QA |
| `R-10` | Reviewer độc lập chưa review thiết kế; delta đã được Owner xác nhận nhưng còn điều kiện Gate (contracts `PROPOSED`, test/QA Not Run) | Medium | Ghi rõ PM Gate DES PASS có điều kiện tại `REV-S14-002`; independent reviewer Pending; theo dõi điều kiện trong item/QA/closure, không ghi đã review độc lập | PM |
| `R-11` | Referral lưu sai/ngoài data scope hoặc rò rỉ PII người giới thiệu qua outbox/log | Medium | Validate loại + quyền/data scope ở service, DB shape check, audit Before/After; snapshot tên; không đưa PII vào payload outbox; test PostgreSQL/Redis thật (`AC-34`) | Dev + QA |

---

## 7. Kế Hoạch Triển Khai Theo Giai Đoạn

| Giai đoạn | Nội dung | Đầu ra | Phụ thuộc |
| :--- | :--- | :--- | :--- |
| `G0` — Gate | Owner xác nhận delta AC/NFR 2026-12-22; PM kiểm Gate DES (`REV-S14-002` PASS có điều kiện); tạo `FEAT-88`, `TASK-804..813` + `TP-S14-001` | `CONF` 3.0; Gate DES PASS có điều kiện; item/TP đã mở | `P-01`, `P-02` |
| `G1` — DB & migration | `V12.14.0__crm_module_schema.sql` (41 bảng, RLS, grant, index, constraint), `V12.15.0__crm_module_seed.sql` (backfill `tenant_modules`), test RLS/schema | Migration + test DB | `G0` |
| `G2` — Module registry & build | `ModuleKey.CRM`, `ModuleRegistry` 11 module, `plugins/crm` artifact `lib`, `pu-crm`, tests 10→11, `module-key.ts`, `build-web-sme.mjs`, `angular.json` | Backend boot 11 module; test registry/boundary pass | `G1` |
| `G3` — Backend domain & API | Entity/Repository/Service/Resource `/api/v1/crm/**`; Customer 360, Lead, Pipeline, Price/Quotation, SO/Credit, Contract/AR, RMA, Ticket/SLA/CSAT, Reports, Settings, Audit | API 4 khuôn mẫu + test PostgreSQL/Redis thật | `G2` |
| `G4` — In-process contracts | Bổ sung 3 API `inventory` + event payload; `document-template` output/email + event; `workflow` definitions; `form` definition API; notification consumer | Contract impl + test tích hợp | `G3` (song song sau `G2`) |
| `G5` — UI Web/Mobile | Module `crm-plugin`, route `/apps/crm`, screens Customer 360 (nested), Kanban/Table, Drawers, shared components, i18n, stable ID, Context Continuity, static cache | Bundle `/modules/crm/main.js`; QA Dual-Mode | `G3`, `G4` |
| `G6` — Test & QA | Backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật (seeded/migrated); Dual-Mode Browser Testing; 1 `TR-S14-001` canonical; regression 10 module | Test report + evidence | `G5` |

---

## 8. Liên Kết AC/US/BR & Tài Liệu Liên Quan

- Truy vết đầy đủ 34 AC ↔ 32 US ↔ 24 BR ↔ 10 luồng ↔ 13 EC ↔ DES ↔ test dự kiến: [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md).
- Quyết định mở rộng 10 → 11 module và danh sách file implementation: [ADR-S14-001](./02_ADR-S14-001_crm_module_11_modular_monolith.md).
- Contract in-process chi tiết: [ADR-S14-002](./03_ADR-S14-002_crm_inprocess_integration_contracts.md).
- Thiết kế: [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) · [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) · [DES-UI-S14-001](../06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md).
- Bối cảnh review: [REV-S14-001](../09_review/01_REV-S14-001_sprint_14_analysis_design_review.md).
- Quy tắc: [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [agent_qa.md](../../../../.agents/rules/agent_qa.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md).
