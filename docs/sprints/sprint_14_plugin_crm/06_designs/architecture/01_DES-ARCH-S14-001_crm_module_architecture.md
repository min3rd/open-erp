# DES-ARCH-S14-001 — Kiến Trúc Module `crm` (Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S14-001 / Thiết kế kiến trúc / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22); đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2 (QA Pass) 2026-12-23; **bổ sung 1.3 (2026-12-28): ghi chú carry-over Sprint 15 — `BUG-815`/`TASK-824` bin-aware reservation (§11.5), `BUG-832`/`TASK-825` khóa idempotency aging (§11.8), `BUG-837`/`TASK-828` Tailwind content scope host==image (§4.2.1/§11.9), `BUG-836`/`TASK-827` wording (§11.10)** — không tạo approval mới / `1.3` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập). Bản 1.2 đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2; bản 1.3 bổ sung thiết kế carry-over Sprint 15 (`BUG-815`/`BUG-832`/`BUG-836`/`BUG-837`, `TASK-824..828`) — giữ nguyên Gate DES `REV-S14-002` 1.0, không tạo approval mới, không đổi Owner acceptance/QA verdict; chưa khẳng định code/QA carry-over đã chạy |
| Đầu vào | [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.0; [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) 1.0; [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4; [CONF-S14-001](../../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 (+ 3.1 AC-21); [ANL-S14-001](../../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1; [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.2 (+ 1.6 §1/§6.3/§8 cho `BUG-837`); [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) 1.3; [REV-S14-005](../../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0 §3.4; [BUG-815](../../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md); [BUG-832](../../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md); [BUG-836](../../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md); [BUG-837](../../07_items/BUG-837_host_dist_tailwind_deviation.md); [TASK-824](../../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md); [TASK-825](../../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md); [TASK-827](../../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md); [TASK-828](../../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md); source `core/module/*`, `core/event/*`, `core/tenancy/*`, `plugins/sdk/.../port/*`, `plugins/inventory/.../{api,service,entity}/*`, `plugins/document-template/.../api/*`, `plugins/form/.../api/FormDefinitionQueryApiImpl.java`, `plugins/crm/.../resource/CrmModuleGuardFilter.java`, `plugins/crm/.../bootstrap/CrmRolePermissionSeeder.java`, `plugins/crm/.../service/{CrmSlaService,CrmAccountService,CrmReceivableService,CrmAuditService}.java`, `src/frontend/web/src/styles.css`, `plugins/*/web/src/styles.css`, `scripts/build-web-sme.mjs`, `deployments/docker/Dockerfile.web`, `V12.0.0`, `V12.11.0`, `V12.14.0`, `V12.15.0`, `V12.15.1` (dự kiến) |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) → [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) → [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md). Đọc tiếp: [DES-DB-S14-001](../db/01_DES-DB-S14-001_crm_database_design.md) → [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) → [DES-UI-S14-001](../ui/01_DES-UI-S14-001_crm_ui_design.md) → [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Thiết kế kiến trúc module #11 in-process: thành phần, ranh giới, luồng, PU/RLS/outbox, toggle, bảo mật, hiệu năng, lỗi, UI bundle |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Bổ sung `CrmReferrerService` + Referral vào field/data scope/AC mapping; cập nhật role seeder và ma trận data scope 9 vai trò; PM Gate DES PASS có điều kiện (`REV-S14-002`), independent reviewer Pending; giữ 1.0 lịch sử. |
| 1.2 | 2026-12-23 | `sdlc-architect` | **Đồng bộ thiết kế với triển khai thực tế + `TR-S14-001` 1.2 (QA Pass)** — không tạo approval mới: thêm §11 trạng thái triển khai thực tế; B3 form `SYSTEM` tier = tenant-visible, chưa có global cross-tenant row (câu hỏi mở Owner/Architect, Pending); B5 RLS production seeder global role cần datasource owner/BYPASSRLS hoặc phương án migration/DBA (Pending Owner/Architect/vận hành; RLS fail-closed không đổi); B4 duplicate-rules additive (Pending Owner/Architect); `BUG-815` bin-aware reservation Open — Deferred (Medium; workaround `bin_mode=NONE`; owner `sdlc-developer`; Sprint 15 backlog + Architect; không chặn QA Pass); đóng Core `source_module` `doctpl.*` → `document-template` (`TASK-816`/`BUG-824`); cập nhật §1.4/§2.5 trạng thái đã triển khai; giữ 1.0/1.1 lịch sử |
| 1.3 | 2026-12-28 | `sdlc-architect` | **Bổ sung thiết kế carry-over Sprint 15 (`BUG-815`/`TASK-824`, `BUG-832`/`TASK-825`, `BUG-836`/`TASK-827`, `BUG-837`/`TASK-828`)** — không tạo approval mới, giữ Gate DES `REV-S14-002` 1.0: cập nhật §11.5 theo quyết định bin-aware reservation (`stock_reservations.bin_allocations JSONB`, migration `V12.15.1`, contract API không đổi, `bin_mode=NONE` giữ nguyên); thêm §4.2.1 + §11.9 chốt Tailwind content scope tường minh (`source(none)` + `@source` core/shared/module) để host dist == image/served; thêm §11.8 (khóa pessimistic `CrmAccount` theo thứ tự UUID cho `evaluateReceivables`), §11.10 (đồng bộ wording AC-21/DES-API/TRACE); giữ 1.0–1.2 lịch sử; chưa khẳng định code/QA carry-over đã chạy |

> **Trạng thái 1.2:** §1–§10 giữ **thiết kế nền** (bản 1.1, thời điểm docs-only, phân biệt Đã tồn tại/Đề xuất/Chưa triển khai); trạng thái **đã triển khai + kiểm chứng thực tế** theo `TR-S14-001` 1.2, các mục mở B3/B4/B5, `BUG-815` và ghi chú `TASK-816`/`BUG-824` được đồng bộ tại **§11**. Gate DES `REV-S14-002` 1.0 giữ nguyên; không tạo approval mới; Owner acceptance vẫn "Chưa nghiệm thu".

---

## 1. Tổng Quan Kiến Trúc

### 1.1. Thành phần

| Thành phần | Vai trò | Trạng thái |
| :--- | :--- | :--- |
| `ModuleKey.CRM` + `ModuleRegistry` | Key `"crm"`, descriptor version `1.0.0`, 63 permission, 8 dependency, order 165, screen `/apps/crm`, contribution `crm-my-tasks-item`, event subscriptions | Đề xuất (chưa có trong code) |
| `ModuleAccessFilter` + `TenantModuleService` | Chặn API CRM khi module tắt (`403 MODULE_DISABLED_FOR_TENANT`); populate `TenantContext` cho SDK permission filter | Đã tồn tại trong code (dùng lại; cần map package CRM) |
| `ModulePermissionSeeder` | Upsert 63 permission CRM + role defaults `TENANT_OWNER`/`TENANT_ADMIN`; seed idempotent 3 vai trò hệ thống mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping quyền mặc định 9 vai trò theo `DES-API` §1.5 | Đã tồn tại trong code (cần bổ sung role mapping khi triển khai) |
| CRM REST resources | `/api/v1/crm/**`, 4 khuôn mẫu response, `@RequirePermission("crm:*")` | Chưa triển khai |
| CRM service layer | Nghiệp vụ 10 luồng, credit lock, SLA, SoD, state machine, audit, `CrmReferrerService` (validate loại/data scope/audit Referral) | Chưa triển khai |
| CRM entities/repositories | 41 entity `crm_*` trên `pu-crm`, `@RegisterEntity(moduleKey="crm")` | Chưa triển khai |
| CRM in-process API (`api/`) | DTO record nếu module khác cần đọc (ví dụ `CrmCustomerRefApi` cho báo cáo nếu cần) | Chưa triển khai; phạm vi tối thiểu |
| Outbox publisher/handlers | `CrmEventPublisher` (dùng `ModuleEventPublisher`); `CrmInventoryEventHandler`, `CrmWorkflowEventHandler`, `CrmDoctplEmailEventHandler`, `CrmDoctplOutputEventHandler` | Chưa triển khai |
| Persistence unit `pu-crm` | `datasource=<default>`, `multitenant=DATABASE`, `packages=...plugins.crm.entity`, `database.generation=none`; resolver tenant/connection | Chưa triển khai |
| Flyway `V12.14.0`, `V12.15.0` | 41 bảng `crm_*` + RLS/grant/index; backfill `tenant_modules` | Chưa triển khai |
| Web module `crm-plugin` | Custom element `op-crm-app`; bundle `/modules/crm/main.js`, `/modules/crm/styles.css`, `/modules/crm/i18n/{vi,en}.json` | Chưa triển khai |
| `@shared/module-host` | Manifest từ `GET /api/v1/modules/ui-manifest`, mount `/modules/crm/main.js`, route `/apps/crm`, slot contribution | Đã tồn tại trong code (dùng lại; thêm `ModuleKey` CRM) |

> **Trạng thái triển khai thực tế (1.2):** các thành phần trên đã được triển khai trong Sprint 14 và kiểm chứng theo `TR-S14-001` 1.2 (QA Pass); bảng trạng thái đối chiếu tại **§11.1** (cột "Trạng thái" ở trên phản ánh thời điểm thiết kế 1.1).

### 1.2. Sơ đồ dependency module

```mermaid
flowchart LR
    CRM["crm (#11)"]
    CAT["catalog"]
    ORG["org-structure"]
    EMP["employee"]
    FRM["form"]
    WFL["workflow"]
    DOCT["document-template"]
    NOTI["in-app-notification"]
    INV["inventory"]
    CORE["Core IAM / ModuleRegistry / Event / Audit"]

    CRM --> CAT
    CRM --> ORG
    CRM --> EMP
    CRM --> FRM
    CRM --> WFL
    CRM --> DOCT
    CRM --> NOTI
    CRM --> INV
    EMP --> CAT
    EMP --> ORG
    EMP --> WFL
    FRM --> CAT
    WFL --> ORG
    DOCT --> ORG
    DOCT --> CAT
    DOCT --> FRM
    DOCT --> WFL
    CRM --> CORE
```

- Dependency khai báo trong `ModuleDescriptor` đúng 8 module; không có cycle; xem `ADR-S14-001` §3.2.
- Mũi tên thể hiện phụ thuộc khai báo (bật/tắt + manifest), không phải quyền import class — import bị cấm bởi test kiến trúc; gọi chỉ qua `api/`/SDK port/outbox.

### 1.3. Ranh giới package & quy tắc phụ thuộc

```
com.vn9melody.openerp.plugins.crm
├── api/          # DTO record + interface CDI công bố (nếu có module khác cần)
├── dto/          # Request/Response DTO record cho REST (/api/v1/crm)
├── entity/       # 41 @Entity + @RegisterEntity(moduleKey="crm")
├── repository/   # PanacheRepositoryBase, @PersistenceUnit("pu-crm")
├── service/      # Domain service, state machine, CrmDataScopeService, CrmSodGuard, CrmReferrerService, CrmEventPublisher
│   └── event/    # ModuleEventHandler implement (inventory/workflow/doctpl)
├── resource/     # JAX-RS @Path("/api/v1/crm/..."), @RequirePermission
├── tenancy/      # CrmPuSchemaTenantResolver, CrmPuSchemaConnectionResolver
└── enums/        # Enum domain Java đồng bộ 1-1 TS @shared/enums
```

| Quy tắc | Nội dung | Kiểm chứng |
| :--- | :--- | :--- |
| `R-B1` | Không import `com.vn9melody.openerp.plugins.<other>.{entity,repository,service,resource}`; chỉ SDK `plugin.sdk.*`, SPI `plugins.spi.*`, Core `core.*` | `ModuleBoundaryArchitectureTest` (Jandex + constant pool; `CROSS_MODULE_ALLOWLIST` rỗng) |
| `R-B2` | Không dùng `api_*_v` SQL view hoặc tên bảng module khác trong class module | `ModuleBoundaryArchitectureTest` pattern `API_VIEW_SQL` |
| `R-B3` | Không có chuỗi ký hiệu cũ (giao thức mạng/broker) trong class module | `FORBIDDEN_CLASS_TOKENS` hiện hữu |
| `R-B4` | REST resource package phải dưới `com.vn9melody.openerp.plugins.crm.` để `ModuleAccessFilter` map đúng | `ModuleBoundaryArchitectureTest` resource mapping |
| `R-B5` | Mọi `@RequirePermission` phải nằm trong `ModuleRegistry.allPermissions()` | `ModuleBoundaryArchitectureTest` permission check |
| `R-B6` | Mọi `@Entity` CRM có `@RegisterEntity(moduleKey="crm", schema="public", table="crm_*")` | Test kiến trúc + `EntityRegistryService` startup |

### 1.4. Cross-module contracts (Đề xuất / Hiện hữu)

| Contract | Nơi công bố | Dùng cho | Trạng thái |
| :--- | :--- | :--- | :--- |
| `InventoryAvailabilityApi` | `plugins/inventory/.../api` | Available Qty trên Báo giá/SO/pre-order | Đã triển khai + kiểm chứng (TR 1.2; `InventoryInProcessApiIntegrationTest` 5/5) |
| `InventoryReservationApi` | `plugins/inventory/.../api` | Reserve/release đồng bộ cùng JTA | Đã triển khai + kiểm chứng (TR 1.2); **1.3 (`BUG-815`/`TASK-824`):** thiết kế bin-aware reservation đã chốt tại §11.5 (contract API không đổi, migration `V12.15.1`, `bin_mode=NONE` giữ nguyên) — code/QA carry-over Sprint 15 chưa chạy |
| `InventoryVoucherApi` | `plugins/inventory/.../api` | Tạo phiếu `RETURN_IN` DRAFT cho RMA | Đã triển khai + kiểm chứng (TR 1.2) |
| `WorkflowCommandPort` | `plugins/sdk/.../port` | Mở/đọc/thao tác workflow | Đã tồn tại trong code; `WorkflowCrmContractsIntegrationTest` 8/8 |
| `FormResponseQueryPort` + `FormDefinitionQueryApi` | SDK / `plugins/form/.../api` | Response/file + resolve form 3 tầng | Đã triển khai + kiểm chứng (`FormDefinitionQueryContractsIntegrationTest` 5/5; B3 `SYSTEM` tier Pending Owner/Architect — §11.2) |
| `DocumentOutputApi` + `DocumentEmailApi` | `plugins/document-template/.../api` | Render/Watermark/QR/Email + `downloadUrl`/`SignedUrl` + `templateCode` additive | Đã triển khai + kiểm chứng (`DocumentTemplateContractsIntegrationTest` 9/9, `CrmDocumentApiIntegrationTest` 4/4; TR 1.2) |
| `EmployeeDirectoryPort` | SDK | Nhân viên/owner/manager | Đã tồn tại trong code |
| `OrganizationDirectoryPort` | SDK | Chi nhánh/phòng ban/nhóm | Đã tồn tại trong code |
| `CatalogQueryPort` | SDK | Danh mục dùng chung | Đã tồn tại trong code |
| `ModuleStatusPort` | SDK | Kiểm module đích active fail-closed | Đã tồn tại trong code |
| `IamDirectoryPort` | SDK | Kiểm tra nhân sự/ownership Core | Đã tồn tại trong code |
| Event in-process | `ModuleEventPublisher` / `ModuleEventHandler` | Outbox/inbox | Đã tồn tại trong code (Core + SDK) |

---

## 2. Luồng Tích Hợp Chính

### 2.1. Xác nhận Sales Order (đồng bộ credit + reserve, bất đồng bộ giao hàng)

```mermaid
sequenceDiagram
    participant U as Sales
    participant API as CRM Resource
    participant SVC as CRM OrderService
    participant WF as workflow (CDI)
    participant INV as inventory (CDI)
    participant DB as PostgreSQL (pu-crm)
    participant EV as module_outbox_events

    U->>API: POST /api/v1/crm/sales-orders/{id}/confirm
    API->>SVC: confirm(orderId, actor)
    SVC->>DB: SELECT credit snapshot FOR UPDATE (customer_id)
    SVC->>SVC: check Remaining Credit = limit - (open + pending)
    alt Vuot han muc
        SVC->>WF: openInstance(crm.credit_override, ...)
        SVC->>DB: SO -> PENDING_APPROVAL / workflow link
        SVC-->>U: 200 (cho duyet)
    else Du han muc
        SVC->>INV: reserve(ReserveRequest SALES_ORDER, idempotencyKey) [cung JTA]
        alt Thieu hang
            INV-->>SVC: ApiException 422 ERR_INSUFFICIENT_AVAILABLE_STOCK
            SVC->>DB: rollback
            SVC-->>U: 422 (kem alternatives)
        else Giu hang OK
            SVC->>DB: SO CONFIRMED, pending exposure, snapshot
            SVC->>EV: publish crm.sales_order.confirmed (same tx)
            SVC-->>U: 200 CONFIRMED
        end
    end
    Note over INV,EV: Khi kho xuat giao, inventory phat inventory.voucher.posted (DELIVERY_OUT)
    INV-->>SVC: event (dispatcher, transaction rieng)
    SVC->>DB: processed_events + delivered_qty + AR ledger + status
```

### 2.2. RMA khép kín

```mermaid
sequenceDiagram
    participant U as CSKH
    participant CRM as CRM RmaService
    participant WF as workflow
    participant INV as inventory
    participant EV as outbox
    U->>CRM: POST /api/v1/crm/returns/{id}/submit
    CRM->>WF: openInstance(crm.rma_approval)
    CRM-->>U: PENDING_APPROVAL
    WF-->>CRM: event workflow.instance.completed (APPROVED)
    CRM->>INV: createReturnIn(SALES_RETURN, rma_id) [DRAFT]
    CRM->>CRM: RMA -> APPROVED_WAIT_INVENTORY
    Note over INV: Thu kho QC + post phieu RETURN_IN
    INV-->>CRM: event inventory.voucher.posted (RETURN_IN)
    CRM->>CRM: RMA -> STOCK_RECEIVED -> settlement RETURN_CREDIT + COMPLETED
```

### 2.3. Convert Lead 3-trong-1 & Direct path

- Một transaction DB JTA: kiểm trùng → tạo/ gộp `crm_accounts` + `crm_contacts` + `crm_opportunities` → chuyển activity/lineage (`crm_activities`, `crm_lineage_edges`) → Lead `CONVERTED` (chỉ đọc) → ghi `crm_field_diffs`/audit nếu cần → phát `crm.lead.converted`.
- Direct path (Q1): tạo Opportunity/Quotation/SO trực tiếp gắn `account_id` hiện hữu; bắt buộc kiểm quyền/ngữ cảnh + audit (`crm_field_diffs`/`crm_activities` ghi loại `DIRECT_SALES`); không tạo Account trùng.

### 2.4. Workflow callback

- `CrmWorkflowEventHandler.supports` khớp `workflow.instance.completed`; tra `crm_workflow_links` theo `instance_id` (`business_key` dự phòng); áp dụng outcome; chèn `crm_processed_events` trong cùng transaction; lỗi ném ra để retry/backoff.

### 2.5. Document output & email timeline

- UI mở Drawer `?drawer=doc-output` → gọi CRM endpoint chuẩn bị `mergeData` từ DB CRM → gọi `DocumentOutputApi.render` / `DocumentEmailApi.send` (in-process) → lưu `crm_document_links`/`crm_email_logs` → event `doctpl.email.sent` từ doctpl → `CrmDoctplEmailEventHandler` ghi `crm_activities` (Email) vào Customer 360 Timeline.
- **Bổ sung 1.2 (đã triển khai + kiểm chứng, TR 1.2):** `DocumentOutputApi.downloadUrl(snapshotId, reason)` trả `SignedUrl(url, expiresAt, expiresInSeconds, sha256Hash)`; `CrmDocumentService.downloadUrl` trả `SignedUrlDto(url, expires_at)`; UI tải tệp bằng `HttpClient` blob + `Authorization` từ `SESSION_TOKEN_KEY` (không token trên URL/history); lỗi 401/403/404/410 (`DOCTPL_SIGNED_URL_EXPIRED`). `templateCode` additive trên `RenderRequest`/`SendEmailCommand` (constructor 10 tham số cũ giữ nguyên); CRM gửi `template_code` cho mã thật hoặc `template_code: null` + `template_id` khi UUID; mặc định `null` → 200. Outbox `doctpl.email.sent`/`doctpl.output.issued` có `source_module='document-template'` sau `TASK-816`/`BUG-824` (xem §11.6).

---

## 3. Persistence, Transaction & Tenant Isolation

| Khía cạnh | Thiết kế |
| :--- | :--- |
| Persistence unit | `pu-crm`: `quarkus.hibernate-orm."pu-crm".datasource=<default>`, `.multitenant=DATABASE`, `.packages=com.vn9melody.openerp.plugins.crm.entity`, `.database.generation=none`, `.dialect=org.hibernate.dialect.PostgreSQLDialect` |
| Resolver | `CrmPuSchemaTenantResolver` trả tenant hiện hành (fail-closed nếu null); `CrmPuSchemaConnectionResolver` áp `TenantGucSupport` (GUC `app.current_tenant_id`/`app.tenant_id`, `SET LOCAL ROLE openerp_app`) trong JTA transaction; yêu cầu transaction active, không autocommit |
| Schema | Tất cả bảng trong `public`, prefix `crm_`; không schema riêng; không DDL runtime |
| RLS | ENABLE + FORCE trên 41 bảng; policy `pol_crm_<table>_tenant` `FOR ALL USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant())`; grant `SELECT, INSERT, UPDATE, DELETE` cho `openerp_app` (trừ bảng append-only: chỉ `SELECT, INSERT` — xem `DES-DB-S14-001` §5) |
| Transaction | REST request qua `TenantGucFilter` + `@Transactional`; confirm SO khóa credit + reserve cùng transaction; callback outbox trong transaction dispatcher (tenant GUC); service nội bộ dùng `@Transactional(TxType.MANDATORY/REQUIRED)` theo luồng, không tự mở transaction mới khi đang trong transaction caller |
| Credit concurrency | `SELECT ... FOR UPDATE` trên `crm_credit_snapshots` theo `(tenant_id, customer_id)` (tạo row nếu chưa có bằng upsert an toàn); sau lock mới tính `Remaining Credit`; test 5 request đồng thời PostgreSQL thật (AC-10) |
| Idempotency | Outbox unique `(tenant_id, event_id)` Core; CRM consumer `crm_processed_events(tenant_id, event_id)` unique; nghiệp vụ SO/RMA/receipt dùng mã chứng từ unique + `idempotency_key` cột (nếu cần) + trạng thái chặn lặp |
| Append-only | `crm_receivable_ledger`, `crm_approval_history`, `crm_field_diffs`, `crm_lineage_edges` append-only ở tầng app (repo không có update/delete) + grant DB chỉ `SELECT, INSERT` cho `openerp_app` (nếu migration tách quyền theo bảng) hoặc trigger chặn UPDATE/DELETE (xem `DES-DB` §5); chỉ điều chỉnh bằng bút toán đảo/điều chỉnh |
| Outbox/Inbox | CRM phát event qua `CrmEventPublisher` → `ModuleEventPublisher` (Core `ModuleEventPublisherImpl`, insert `module_outbox_events` trong transaction); CRM nhận event qua `ModuleEventHandler` do `ModuleEventDispatcher` gọi; `crm_processed_events` là inbox idempotency |
| Cache | Redis chỉ dùng cache read-only tham chiếu (employee/org/catalog) TTL ngắn ≤ 300s, key `crm:ref:{tenantId}:{type}:{id}`/`crm:ref:{tenantId}:list:{type}:{page}:{size}`; không cache credit/ledger/tồn kho làm nguồn sự thật; không ghi dữ liệu nhạy cảm; invalidation/xóa theo tenant khi cần |
| Backup/rollback | Migration additive; backup trước deploy; tắt module giữ dữ liệu; không xóa bảng khi rollback app; restore backup nếu migration lỗi |

---

## 4. Module Toggle, Registry & UI Host

### 4.1. Đăng ký & manifest

- `ModuleRegistry` là nguồn duy nhất cho `GET /api/v1/modules/ui-manifest` (`Đã tồn tại trong code`; cần thêm descriptor CRM). Manifest trả `modules`, `screens`, `slots` lọc module `ACTIVE` + permission caller + platform.
- Screen `/apps/crm` entry `/modules/crm/main.js`; tag `op-crm-app`; children menu `/apps/crm/leads`…; contribution `crm-my-tasks-item` slot `core.layout.user-menu.items`.
- `ModuleAccessFilter` map package `com.vn9melody.openerp.plugins.crm.` → `ModuleKey.CRM`; request tới resource CRM khi `tenant_modules.status != 'ACTIVE'`/thiếu row → 403 `MODULE_DISABLED_FOR_TENANT` (`params.module="crm"`), không chạy service, không lộ dữ liệu.
- Web host `ModuleScreenHostComponent` hiển thị `module-screen-disabled`/`module-screen-forbidden`/`module-screen-not-found` khi phù hợp; menu ẩn module tắt; `refreshManifest(true)` sau toggle.

### 4.2. Build & asset tĩnh

- `scripts/build-web-sme.mjs` build 11 project và merge vào `dist/web/browser/modules/crm/{main.js,styles.css,i18n/{vi,en}.json}`; `validateOutput` phải đòi đủ 11 module; `computeModuleStylesToken` hash styles 11 module → meta `openerp-build-token`.
- Web container nginx: `/modules/**` `no-cache` cho `main.js`/`styles.css`/i18n (hoặc chunk có hash `immutable`), `/index.html` + SPA fallback `no-cache`; không có location/runtime gateway cũ; 404 module không SPA fallback.
- Không ghi asset vào `plugins/crm/src/main/resources/META-INF/resources`; artifact `lib` exclude `META-INF/resources/**` theo cấu hình `plugins-parent` hiện hữu.

#### 4.2.1. Tailwind content scope tường minh — host dist == image/served (1.3 — `BUG-837`/`TASK-828`)

> Nguồn: `REV-S14-005` 1.0 §3.4 `IR-06`; `TR-S14-001` 1.6 §1/§6.3/§8; `BUG-837`; `TASK-828`. Hiện trạng r6–r9: host token `87d8c2df8df42cf7` khác image/served `c7c511cb9cb9192e`; `hostOnlySelectors=80`, `imageOnlySelectors=0`, host `crm/styles.css` lớn hơn image; served==image 100% (production không lỗi). Nguyên nhân: Tailwind v4 auto content detection (`@import 'tailwindcss'`) quét theo base/cwd môi trường build — trên host thấy thêm `docs/`, `.tmp/`, `e2e/`, `tools/`, `src/backend`, `src/frontend/mobile`... vốn bị `.dockerignore` loại khỏi Docker build context — nên phát sinh 80 utility selector chỉ có ở host; token build (sha256 11 module styles) lệch theo.

| Hạng mục | Quyết định thiết kế |
| :--- | :--- |
| Core entry | `src/frontend/web/src/styles.css`: đổi `@import 'tailwindcss';` → **`@import 'tailwindcss' source(none);`** (tắt auto-detection hoàn toàn) và khai báo `@source` tường minh, đường dẫn tương đối theo file CSS: `@source './**/*.{html,ts}';` (web app `src/`) và `@source '../../shared/**/*.{html,ts}';` (giữ `@source '../../shared'` tương đương; thay bằng glob html/ts để không quét CSS/JSON/asset). Giữ `@custom-variant dark (...)` và toàn bộ token/custom CSS hiện hữu. |
| Module entries (11) | `plugins/<key>/web/src/styles.css`: giữ `@import '../../../../src/frontend/web/src/styles.css';` và thay `@source './';` bằng **`@source './**/*.{html,ts}';`** (chỉ quét template/TS của chính module `plugins/<key>/web/src`; không quét `node_modules`/`dist`/file ngoài module). Cả 11 module (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`, `crm`) áp dụng cùng khuôn; khi build mỗi module, tập nguồn là **core web src + shared + module đó**, xác định hoàn toàn từ thư mục nguồn được Dockerfile copy (`src/frontend/web`, `src/frontend/shared`, `plugins/`), không phụ thuộc `.dockerignore`/file ngoài. |
| Build script / Dockerfile / PostCSS | `src/frontend/web/.postcssrc.json` giữ `@tailwindcss/postcss` (không thêm config ngoài); `scripts/build-web-sme.mjs` giữ pipeline 11 module + `validateOutput` + `computeModuleStylesToken` (token = sha256 11 module styles) — không cần đổi logic; `deployments/docker/Dockerfile.web` đã `COPY` đủ `src/frontend/web`, `src/frontend/shared`, `plugins`, `packages` nên không cần thêm COPY; **không** thêm `docs/`/`.tmp` vào Docker context. Có thể bổ sung (khuyến nghị Dev) kiểm tra hậu build rằng mọi `styles.css` tồn tại và selector không rỗng như `validateOutput` hiện hữu; nếu thêm guard build-strict thì phải bảo đảm không cấm `@source`/`source(none)` hợp lệ. |
| Kỳ vọng & token | Sau fix, build host (`node scripts/build-web-sme.mjs`) và build image web từ cùng baseline phải cho `index.html` (meta `openerp-build-token`), root `styles-*.css`, `modules/<key>/main.js`, `modules/<key>/styles.css` (11/11), i18n **giống nhau theo md5**; token mới thay `c7c511cb9cb9192e` (do CSS đổi nội dung) và `sha256(11 module styles)` == meta == `styles.css?v=<token>`; `hostOnlySelectors=0`, `imageOnlySelectors=0`. Cần rebuild **cả** host dist (r9 đang stale) và web image; client cũ có thể cần hard-refresh 1 lần theo policy hiện hữu. |
| Rủi ro & giảm thiểu | Rủi ro thiếu utility do scope hẹp: chạy build đủ 11 module và rà selector diff; nếu `@source` trong file import core có base khác dự kiến, Developer kiểm chứng selector trước khi chốt và dùng đường dẫn tương đối theo từng CSS entry (tuyệt đối không quay lại auto-detection). QA phải regression browser Desktop + Mobile core + 11 module/core settings (rule chạm shared/CSS) với 0 `console.error`; nếu không đạt, ghi deviation văn bản có lý do + QA xác nhận, nhưng ưu tiên fix thật. |

- Chi tiết quy trình verify/QAm matrix: `DEP-CRM-001` 1.7 §5; test matrix: `DES-API-S14-001` 1.4 §7.5.

---

## 5. Bảo Mật

### 5.1. Xác thực & phân quyền

| Lớp | Cơ chế | Ghi chú |
| :--- | :--- | :--- |
| Authentication | Bearer token qua `TenantGucFilter` (`Đã tồn tại trong code`) | Tenant từ token; không tin client |
| Module gate | `ModuleAccessFilter` → `tenant_modules` ACTIVE | CRM tắt → 403 `MODULE_DISABLED_FOR_TENANT` |
| Functional RBAC | `@RequirePermission("crm:*")` + `PermissionEnforcementFilter` (SDK) | 63 permission CRM; module khác giữ permission riêng |
| Data Scope | `CrmDataScopeService` áp `OWN / TEAM / BRANCH / ALL` lên query/mutation/report theo ma trận 9 vai trò tại `DES-API` §1.5 | Nguồn: `SecurityContextService` (role, branchIds), `org-structure` (branch/department/team), `owner_employee_id`/`team_id` trên bản ghi; `ALL` cho Kế toán/CFO/Kiểm toán theo permission; Kiểm toán chỉ đọc; Quản lý Chi nhánh chỉ trong `BRANCH`; Sales/CSKH `OWN`/`TEAM`; referrer employee/account phải nằm trong phạm vi caller |
| Field-level | `credit_limit`, `payment_term`, `discount_pct`, `tax_code`, giá đặc biệt: sửa phải qua quyền + workflow/Maker-Checker; `referrer_*` validate loại/data scope, không tự giới thiệu, ghi diff | Diff ghi `crm_field_diffs`; Referral không có công thức/phiếu/ledger hoa hồng |
| Tenant isolation | GUC transaction-local + RLS fail-closed dưới `openerp_app` | Test cross-tenant 0 dòng; thiếu GUC fail-closed |
| SoD | `CrmSodGuard`: actor ≠ maker/owner; Maker-Checker cho Credit Limit/Payment Term/Blacklist/Reversal; RMA self-approval chặn; Branch Manager trong phạm vi branch; Auditor read-only | Vi phạm → 403 `SOD_VIOLATION`; ghi audit |
| Audit 4 tầng | (1) `crm_approval_history`, (2) `crm_field_diffs`, (3) `crm_lineage_edges`, (4) `crm_receivable_ledger` append-only | Drawer `?drawer=audit`; Kiểm toán/CFO đọc theo quyền `crm:audit:read` |
| Public surface | Không có endpoint public bắt buộc cho CRM ở Sprint 14 (CSAT có thể dùng form module public theo `AC-27`); nếu thêm, dùng `POST /api/v1/public/session/form` + `@PublicModuleEndpoint` | Không token trong URL/asset |
| Output permissions | `crm:document:output` + doctpl permission (`doctpl:output:export`/`doctpl:email:send`) | UI ẩn nút nếu thiếu một trong hai |
| Logging | Không log token/PII/payload | Chỉ code + id kỹ thuật |

### 5.2. Read-only & Audit

- Role Kiểm toán: chỉ permission `crm:*:read`/`crm:audit:read`/`crm:receivable:read`/`crm:report:read`; không có quyền ghi; mọi truy cập audit ghi Core audit log nếu có cơ chế.
- Sổ công nợ/approval/diff/lineage: không cung cấp API sửa/xóa; chỉ tạo bút toán điều chỉnh tham chiếu chứng từ gốc.

---

## 6. Hiệu Năng

| Vùng | Thiết kế | Kiểm chứng dự kiến |
| :--- | :--- | :--- |
| Danh sách (List API) | Phân trang chuẩn `page`/`size`; mặc định UI 100, lựa chọn `20/50/100/200`; `size` gửi tường minh; backend nhận giá trị hợp lệ, không fix `size=100`; sort/filter allowlist có index | RestAssured + EXPLAIN/index review; test 200/400 filter |
| Báo cáo (Forecast, Pipeline, Aging, CSAT) | Truy vấn tổng hợp trên bảng CRM + index `(tenant_id, ...)`; không gọi chéo module khác cho từng dòng; tra cứu tên nhân viên/chi nhánh batch/cache read-only TTL ngắn | Đo thời gian trên dữ liệu seeded; ghi baseline (AC-33 không đặt ngưỡng blocking nếu Owner chưa chốt) |
| Tồn kho khả dụng | Gọi in-process `InventoryAvailabilityApi` theo lô dòng báo giá; không cache DB; UI có thể debounce/giữ kết quả phiên | Test module tắt/thiếu hàng |
| Credit confirm | Khóa hàng đơn `crm_credit_snapshots` theo `customer_id`; transaction ngắn; tránh giữ lock khi gọi workflow | Test đồng thời 5 request (AC-10) |
| Outbox | Dispatcher batch 50 mặc định Core; CRM handler idempotent, xử lý theo batch dòng | Test retry/idempotency |
| Cache Redis | Chỉ reference cache read-only; key theo tenant; TTL ≤ 300s; không cache dữ liệu tài chính/tồn; invalidation khi đổi danh mục/branch | Kiểm tra key không chứa PII; xóa khi cần |
| UI | Sticky table chỉ cuộn `tbody`; lazy load module; build-token cache; không tải lại toàn trang khi query-only | QA viewport matrix |

---

## 7. Failure Modes

| Tình huống | Hành vi thiết kế | Mã lỗi / ghi chú |
| :--- | :--- | :--- |
| `crm` tắt | API CRM 403; UI ẩn menu/route; dữ liệu giữ nguyên | `MODULE_DISABLED_FOR_TENANT` (`module="crm"`) |
| `inventory` tắt hoặc API không khả dụng | Thao tác cần kho fail-closed; không tạo SO `CONFIRMED` giả; Pre-order (nếu bật) chỉ ghi chờ hàng không giữ vé | 403 `MODULE_DISABLED_FOR_TENANT` (`module="inventory"`) hoặc 503 mapping |
| Thiếu hàng khi reserve | Transaction confirm rollback; trả tồn kho khác; không tăng `Pending Exposure` | 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` + `alternatives` |
| `workflow` tắt/thiếu definition | Luồng cần duyệt trả lỗi rõ, không tạo trạng thái nửa vời; audit/deny | 403 `MODULE_DISABLED_FOR_TENANT` (`module="workflow"`) / 409 `CRM_WORKFLOW_DEFINITION_MISSING` |
| `document-template` tắt/lỗi render | Không tạo `crm_document_links` giả; trả lỗi chuẩn | 403/4xx/5xx mapping `DOCTPL_*` |
| `form` tắt | Thao tác cần form động fail-closed; không tự dựng form engine | 403 `MODULE_DISABLED_FOR_TENANT` (`module="form"`) |
| `in-app-notification` tắt | Event notification `SKIPPED`; nghiệp vụ chính không chặn | Dispatcher `TARGET_MODULE_DISABLED` |
| Outbox handler lỗi | Tăng `attempts`, backoff, quá `max-attempts` → `FAILED` + `last_error_code`; không log payload | `module_outbox_events` trạng thái |
| Event trùng | `crm_processed_events` unique bỏ qua; ledger unique chống cộng trùng | Idempotent test |
| Credit lock chờ lâu | Timeout transaction; trả lỗi chuẩn; không bỏ khóa an toàn | Test đồng thời |
| DB/RLS/GUC lỗi | Fail-closed (0 dòng hoặc lỗi), không fallback tenant khác | Test `openerp_app` |
| Module tắt giữa lúc mở UI | Host hiển thị `module-screen-disabled`; API 403 | QA toggle |

---

## 8. Observability & Health

- `/q/health/ready` kiểm PostgreSQL + Redis (`Đã tồn tại trong code`); thêm health check module CRM nếu cần (kiểm tra PU/DB truy vấn nhẹ) — đề xuất optional.
- Log: `tenant_id`, `module=crm`, `event_type`, `event_id`, `aggregate_id`, `error_code`; không log payload/PII/token.
- Metrics đề xuất (nếu chưa có): đếm event CRM phát/nhận, outbox PENDING/FAILED age, thời gian confirm SO, số RMA chờ kho. Ghi nhận ở TR baseline nếu triển khai.
- Audit Core: dùng `AuditRecorder` hiện hữu nếu có hành động cấu hình (settings/DOA/SLA) cần audit; audit nghiệp vụ CRM 4 tầng nằm bảng CRM.

---

## 9. Đã Tồn Tại Trong Code vs. Phải Triển Khai

| Hạng mục | Đã tồn tại trong code | Phải triển khai (Đề xuất) |
| :--- | :--- | :--- |
| Module key/registry | 10 module, 94+2 permission, manifest tĩnh | Thêm CRM (63 permission, descriptor, package map, screen) |
| Module gate & permission | `ModuleAccessFilter`, `PermissionEnforcementFilter`, `ModuleStatusPort` | Map package CRM; permission CRM; test |
| Event outbox | `ModuleEventPublisher`, `ModuleEventDispatcher`, `ModuleEventHandler`, `module_outbox_events` | `CrmEventPublisher`, 3–4 handler CRM; bổ sung publish ở doctpl/inventory |
| Persistence | 10 PU, resolver, schema `public`, RLS pattern V12.11 | `pu-crm`, resolver, 41 bảng + RLS/grant V12.14, backfill V12.15 |
| SDK ports | Employee/Organization/Catalog/FormResponse/Iam/ModuleStatus/Workflow | 3 API inventory, 2 API doctpl, 1 API form definition, consumer notification |
| UI host | `@shared/module-host`, manifest endpoint, nginx cache | Project `crm-plugin`, UI CRM, route `/apps/crm`, i18n, stable ID, Context Continuity |
| Tests | Module boundary/registry/foundation/RLS tests | Cập nhật 10→11, 149 entity, 151 bảng; test CRM PostgreSQL/Redis thật |

---

## 10. Mapping AC → Thiết Kế (Mức Nhóm; Chi Tiết Ở TRACE-S14-001)

| AC | Thiết kế liên quan |
| :--- | :--- |
| `AC-01` | §3 (tenant/RLS), §5.1 (Data Scope/RBAC), `DES-DB` §4–§5 |
| `AC-02` | §1.2–§1.4, `ADR-S14-001`, `ADR-S14-002` |
| `AC-03`–`AC-06` | `DES-API` nhóm Lead/Account/Opportunity, `DES-DB` bảng Lead/Account/Contact/Opportunity/Pipeline |
| `AC-07` | `ADR-S14-002` §2.1, `DES-API` Price/Quotation |
| `AC-08` | `ADR-S14-002` §4, `DES-API` Quotation approve, `DES-DB` workflow links/approval history |
| `AC-09`–`AC-11` | §2.1, §3 (credit lock), `ADR-S14-002` §2.2/§10, `DES-DB` credit snapshot/ledger |
| `AC-12`–`AC-13` | `DES-DB` contract/milestone/receipt/allocation/ledger, `DES-API` AR/Aging |
| `AC-14` | §2.2, `ADR-S14-002` §2.3/§10, `DES-DB` RMA/settlement |
| `AC-15`–`AC-16` | `DES-DB` ticket/SLA/CSAT, `DES-API` Reports, `DES-UI` Tickets/Reports |
| `AC-17` | `DES-API` §1–§4, §7 |
| `AC-18`–`AC-19` | `DES-UI` §3–§8, `@shared` table/drawer/routes |
| `AC-20` | §8, `DES-API` §9 test matrix, `TRACE` test plan |
| `AC-21` | §5.1 (SoD/4-layer audit), `DES-DB` audit tables |
| `AC-22` | `ADR-S14-002` §5, `DES-DB` form snapshots |
| `AC-23` | `ADR-S14-002` §3, `DES-UI` doc-output drawer |
| `AC-24` | `ADR-S14-001` toàn bộ; §4 module toggle/registry |
| `AC-25`–`AC-28` | `SOL` §5.4–§5.5, `DES-API` direct path/pre-order/RMA variants/CSAT/settings, `DES-DB` tương ứng |
| `AC-29`–`AC-33` | `DES-UI` §3–§9 (URL state, context, stable ID, static cache) |
| `AC-34` | §1.1 `CrmReferrerService`, §5.1 (field-level/data scope/audit); `DES-DB` §2.2/§3.2; `DES-API` §1.4/§1.5/§2/§3/§5.2–§5.3; `DES-UI` §4.4/§6 |

---

## 11. Đồng Bộ Triển Khai Thực Tế, Mục Mở & Câu Hỏi Cho Owner/Architect (1.2 — `TR-S14-001` 1.2 QA Pass)

> Nguồn: triển khai thực tế + `TR-S14-001` 1.2 (QA Pass, 34/34 AC, 143/143 backend test, 58/58 static, 83 ảnh mới) + `REV-S14-003` 1.3. Bản 1.2 chỉ **đồng bộ tài liệu thiết kế** với thực tế; không tạo approval mới, không thay đổi Gate DES `REV-S14-002` 1.0, không đổi trạng thái Owner acceptance/closure.

### 11.1. Trạng thái triển khai thực tế

| Thành phần | Trạng thái thực tế (`TR-S14-001` 1.2) |
| :--- | :--- |
| `ModuleKey.CRM` + `ModuleRegistry` | Đã triển khai: 11 module, descriptor `crm` 1.0.0, 63 permission, manifest `/apps/crm`; `ModuleRegistryTest` 6/6 |
| `ModuleAccessFilter` + `CrmModuleGuardFilter` | Đã triển khai: Core `ModuleAccessFilter` map package `plugins.crm.` → `ModuleKey.CRM`; thêm `CrmModuleGuardFilter` fail-closed cho harness module; toggle off → 403 `MODULE_DISABLED_FOR_TENANT`, manifest/menu ẩn, dữ liệu còn khi bật lại |
| `ModulePermissionSeeder` + `CrmRolePermissionSeeder` | Đã triển khai: 63 permission `crm:*`, 3 vai trò hệ thống mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 vai trò; `CrmRolePermissionIntegrationTest` 5/5; **B5** còn mục mở production seeder global role (§11.3) |
| REST resources + service layer | Đã triển khai `/api/v1/crm/**` (4 khuôn mẫu, `@RequirePermission`, data scope, SoD, 4-layer audit); `CrmApiContractIntegrationTest` 6/6; QA API 136/136 |
| Entities/repositories + `pu-crm` | Đã triển khai 41 entity `crm_*`, `@RegisterEntity(moduleKey="crm")`; 149 entity / 151 bảng RLS; `CrmRlsIntegrationTest` 6/6, `UnifiedSchemaRlsTest` 11/11 |
| Flyway `V12.14.0`/`V12.15.0` | Đã áp dụng: 41 bảng `crm_*`, backfill 11 module/tenant; `CrmAppendOnlyIntegrationTest` 3/3, `CrmMigrationBackfillIntegrationTest` 2/2 |
| Outbox publisher/handlers | Đã triển khai `CrmEventPublisher` + handlers inventory/workflow/doctpl; `CrmOutboxIdempotencyIntegrationTest` 4/4; Core `ModuleOutboxDispatcherTest` 3/3 |
| Web module `crm-plugin` + `@shared/module-host` | Đã build 11 module (`/modules/crm/main.js`, `styles.css`, i18n vi/en), route thực tế `/settings/apps/crm/*` + alias `/apps/crm/*` (`DEV-S14-ROUTE-01`, xem `DES-UI` §2.4); static 58/58, browser flows 84/84, viewport 169/169 |
| Cross-module APIs | Đã triển khai inventory 3 API, doctpl 2 API (`downloadUrl`/`templateCode`), form definition API, notification consumer; contract tests 5+9+5+8+5 Pass |

### 11.2. B3 — Form `SYSTEM` tier (Pending Owner/Architect)

- **Ngữ nghĩa thực tế:** `FormDefinitionQueryApiImpl` đọc các form `PUBLISHED` theo tenant; tầng `scope_level=SYSTEM` hiện là **form tenant-visible** (row theo tenant), **chưa có global cross-tenant row**. Thứ tự phân giải Branch → Tenant → System vẫn giữ; `system_locked_fields` gộp mặc định + field khóa của form + document.
- **AC-22 đã triển khai/kiểm thế nào:** `CrmFormIntegrationTest` 2/2, `FormDefinitionQueryContractsIntegrationTest` 5/5; schema TENANT/BRANCH + system locked fields + `crm_form_snapshots`; UI 7 drawer form động, schema `CRM_*` 200; QA API form 7/7 (short `LEAD` 400 `CRM_INVALID_ENUM`, `CRM_CSAT` 404 `CRM_FORM_NOT_FOUND`, TENANT/BRANCH tier + locked + fallback + snapshot).
- **Câu hỏi mở cho Owner/Architect:** có cần global cross-tenant row cho tầng `SYSTEM` (dùng chung toàn platform, seed bởi vận hành) hay giữ mô hình tenant-visible như hiện tại? **Giữ Pending — không tự quyết định thay Owner/Architect**; không thay đổi schema/migration trong Sprint 14.

### 11.3. B5 — RLS production seeder global role (Pending Owner/Architect/vận hành)

- **Hiện trạng:** `CrmRolePermissionSeeder` (startup, idempotent) upsert 3 vai trò hệ thống mới + 6 role nghiệp vụ vào `roles` với `tenant_id IS NULL` qua `AgroalDataSource`; bảng `roles` có FORCE RLS. Trên local/QA, datasource user là superuser nên seed chạy được.
- **Rủi ro production:** dưới FORCE RLS, seed row global `tenant_id IS NULL` cần datasource owner/BYPASSRLS hoặc phương án migration/DBA (chạy seed bằng owner/migration role, hoặc cấp quyền tối thiểu cho bước seed). **Pending Owner/Architect/vận hành** — cần chốt trước triển khai production.
- **Không thay đổi thiết kế RLS fail-closed:** runtime vẫn dùng `openerp_app` `NOSUPERUSER NOBYPASSRLS`, không sở hữu bảng; `V12.14.0` có invariant check `openerp_app` không superuser/bypass/owner; `UnifiedSchemaRlsTest` 11/11, `CrmRlsIntegrationTest` 6/6.

### 11.4. B4 — Endpoint additive `POST /api/v1/crm/settings/duplicate-rules` (Pending Owner/Architect)

- Đã triển khai additive ngoài `DES-API` §5.14 bản 1.1 (cùng `GET/PUT /settings/duplicate-rules[/{id}]`): `crm:settings:manage`, validate enum `field_code`/`mode`/`applies_to`, unique `(tenant_id, field_code, applies_to)` → 409 `CRM_DUPLICATE_RULE_EXISTS`, audit `crm_field_diffs`, auditor → 403 `SOD_VIOLATION`. Chi tiết contract tại `DES-API-S14-001` 1.2 §5.17.1 / `ADR-S14-002` 1.2 §13.3. **B4 Pending Owner/Architect** (chốt bổ sung chính thức hoặc giữ backlog).

### 11.5. `BUG-815` — bin-aware reservation (thiết kế chốt 1.3; carry-over `TASK-824`)

- **Lịch sử 1.2:** kho `bin_mode=SIMPLE`: `InventoryAvailabilityApi` cộng tồn theo bin nhưng `InventoryReservationApi`/`ReservationService.reserveInCurrentTransaction` chỉ khóa dòng `bin_id IS NULL` → CRM confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK`; `StockReservation` chưa có thông tin bin; PM decision 2026-12-23: **Open — Deferred** (Sprint 15 backlog + Architect), workaround `bin_mode=NONE`, owner `sdlc-developer`, không chặn QA Pass.
- **Thiết kế chốt 1.3 (2026-12-28 — `TASK-824`):** bin-aware reservation **không đổi contract `InventoryAvailabilityApi`/`InventoryReservationApi`** và không sửa code nghiệp vụ CRM: availability cấp kho cộng mọi bucket `stock_balances` (theo bin + `bin_id NULL` di sản); reservation phân bổ trên cùng tập bucket theo thứ tự **default bin → bin khác `code/id` → bucket `bin_id NULL`**, lưu `stock_reservations.bin_allocations JSONB` (migration additive `V12.15.1__inventory_reservation_bin_allocations.sql`, RLS/grant `stock_reservations` kế thừa từ `V12.11.0`, `StockReservation` thêm field `binAllocations` vào `@RegisterEntity`; không thêm entity/bảng, giữ 149 entity/151 bảng RLS), 1 reservation row + 1 `ReservedLine` mỗi request line, release/cancel/expire/consume trừ đúng bucket, `alternatives` bỏ lọc `bin_id IS NULL`; `bin_mode=NONE` giữ nguyên hành vi/DB/outbox. Chi tiết quyết định/invariants/test matrix: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4 §2.1/§2.2.1/§13.6; schema: `DES-DB-S14-001` 1.3 §10.5.
- **Trạng thái:** thiết kế sẵn sàng Developer; code/test/QA carry-over Sprint 15 chưa chạy/không ghi Pass ở bản 1.3; `BUG-815` giữ Medium, QA retest cùng `TR-S14-001` 1.11.

### 11.6. `TASK-816`/`BUG-824` — Core `source_module` đã đóng

- `ModuleEventPublisherImpl.sourceModule` map prefix legacy `doctpl.` → `ModuleKey.DOCUMENT_TEMPLATE.value()` = `document-template`, giữ fallback `core` cho event ngoài module; event thật `doctpl.email.sent`/`doctpl.output.issued` (tên trong code) nay ghi `source_module='document-template'`.
- `CrmDoctplEventHandler` (`supports` cho `document-template`) ghi `crm_email_logs` + `crm_activities` `EMAIL`/`EMAIL_SENT` idempotent qua `crm_processed_events`/`source_event_id`; replay không nhân đôi. Các dòng lịch sử trước fix vẫn `source_module='core'` (không backfill theo `TASK-816`).
- Kiểm chứng: QA `BUG-824` Verified (probe-824 15/15, email mới qua drawer → outbox `document-template` `DELIVERED`, processed event, email log, activity timeline); Core `ModuleOutboxDispatcherTest` 3/3, `ModuleEventFlowIntegrationTest` 2/2, `ModuleFoundationIntegrationTest` 4/4; CRM `CrmOutboxIdempotencyIntegrationTest` 4/4.

### 11.7. Ghi chú deviation & kiểm chứng chung

- **Export CSV-only:** deviation so với `DES-API` §5.13 (`XLSX/CSV` → chỉ CSV; `XLSX` → 400 `CRM_INVALID_ENUM`); `AC-16` đạt; backlog Architect/BA (chi tiết `DES-API` 1.2 §5.17.2).
- **Route `DEV-S14-ROUTE-01`:** Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; Settings `/settings/apps/crm/settings` + alias `/apps/crm/settings`; không sửa Core; owner Architect/Core guard (chi tiết `DES-UI` 1.2 §2.4).
- **QA/Gate:** `TR-S14-001` 1.2 Pass (34/34 AC, 0 Critical/High mở; 15/16 bug Verified; `BUG-815` Open-Deferred); `REV-S14-003` 1.3 PM Gate DoD PASS; **Owner acceptance vẫn "Chưa nghiệm thu"**, independent reviewer Pending; không tạo approval mới.

### 11.8. `BUG-832` — khóa tuần tự idempotency `evaluateReceivables` (1.3 — `TASK-825`)

- **Quyết định 1.3:** `CrmSlaService.evaluateReceivables` (được `aging/summary` và `aging/customers` gọi) khóa pessimistic dòng `CrmAccount` theo từng account trước khi check/ghi `crm_processed_events` + phát outbox `crm.receivable.overdue`; tập account quá hạn xử lý theo `accountId.toString()` tăng dần để tránh deadlock. Khóa dùng `em.find(CrmAccount.class, accountId, LockModeType.PESSIMISTIC_WRITE)` (pattern đã có ở `CrmCreditSupport.lockForAccount`), không dùng SQL string/advisory string; lock + processed event + outbox cùng transaction `tx.run` nên rollback không để lại dữ liệu/lock. Hai request song song đều 200, đúng 1 processed event + 1 outbox/account/event; gọi lại/reload không phát sinh thêm.
- **Không đổi:** API/DTO/response, event `crm.receivable.overdue`/payload/idempotencyKey, `uq_crm_processed_events`, trigger append-only, schema/migration, `CrmAuditService.recordProcessedEvent` contract. Các evaluator khác dùng chung `firstTime` ngoài phạm vi `BUG-832` (ghi nhận rủi ro tương tự cho backlog riêng).
- Chi tiết & test matrix: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4 §13.9; `DES-API-S14-001` 1.4 §5.9/§7.5.

### 11.9. `BUG-837` — Tailwind content scope host==image (1.3 — `TASK-828`)

- **Quyết định 1.3:** tắt auto-detection bằng `@import 'tailwindcss' source(none)` tại `src/frontend/web/src/styles.css` và khai báo `@source` tường minh cho core web src + `src/frontend/shared`; 11 module `plugins/<key>/web/src/styles.css` dùng `@source './**/*.{html,ts}'` (chi tiết §4.2.1). Mọi đường dẫn tương đối theo file CSS và nằm trong các thư mục Dockerfile copy, nên host build và image/served build có cùng tập nguồn, cùng selector, cùng build-token/md5; `hostOnlySelectors=0`, `imageOnlySelectors=0`.
- **Không đổi:** API/runtime contract, nginx cache policy, pipeline 11 module, `computeModuleStylesToken` (token sẽ thay đổi do CSS đổi nội dung). Cần rebuild cả host dist và web image; QA verification matrix tại `DEP-CRM-001` 1.7 §5; chỉ tiêu độ đo tại `DES-API-S14-001` 1.4 §7.5.

### 11.10. `BUG-836` — đồng bộ wording `AC-21`/merge (1.3 — `TASK-827`)

- Câu chữ thống nhất theo `CONF-S14-001` 3.1 `AC-21`: "`Customer Merge` vào SoD/workflow `crm.customer_merge` khi có công nợ mở và chưa có phê duyệt workflow (không tự gộp nếu có công nợ mở khi chưa duyệt)" — tương đương `sourceOpen.signum() > 0 && approvedLink == null` tại `CrmAccountService.java:703-727`; `DES-API-S14-001` 1.4 §5.3 và `TRACE-S14-001` 1.3 §7.5 đã đồng bộ; không đổi code/hành vi/scope/approval; `CONF-S14-001` do BA cập nhật song song bản 3.1.

---

## 12. Liên Kết

- [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) · [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) · [ADR-S14-003](../../05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md)
- [DES-DB-S14-001](../db/01_DES-DB-S14-001_crm_database_design.md) · [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) · [DES-UI-S14-001](../ui/01_DES-UI-S14-001_crm_ui_design.md) · [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md)
- [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) · [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) · [TASK-816](../../07_items/TASK-816_crm_qa_retest_defect_fixes_round2.md) · [BUG-815](../../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) · [BUG-832](../../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) · [BUG-836](../../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) · [BUG-837](../../07_items/BUG-837_host_dist_tailwind_deviation.md) · [BUG-824](../../07_items/BUG-824_crm_email_outbox_timeline_activity_missing.md)
- Carry-over Sprint 15: [TASK-824](../../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) · [TASK-825](../../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md) · [TASK-827](../../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md) · [TASK-828](../../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md)
- [DES-ARCH-S22-001](../../../sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB-S22-001](../../../sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md)
