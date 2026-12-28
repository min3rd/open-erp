# Hướng Dẫn Phát Triển — Module CRM (`plugins/crm`, Module #11 In-Process) — Sprint 14

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phạm vi | `DEV-CRM-001` / Sprint 14 — `sprint_14_plugin_crm` (module #11 in-process, legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`) |
| Trạng thái / phiên bản / cập nhật | **Final (QA Pass phạm vi Sprint 14)** — **1.3** / 2026-12-28 — đồng bộ `TR-S14-001` **1.6** (QA sign-off PASS phạm vi Sprint 14 ngày 2026-12-28: 0 Critical/High mở, AC 34/34 Pass, `BUG-830` Medium + `BUG-831` Low Verified, `BUG-815` + `BUG-832` Medium Open-Deferred; đã gồm fix `TASK-814`..`TASK-819`, 37 ảnh r5 mới); Owner acceptance đã ghi nhận từ Chủ dự án ngày 2026-12-28 ("ok đóng được sprint 14 rồi"); closure **BLOCKED**: independent reviewer `REV-S14-005` 1.0 FAIL (2026-12-28) — 1 High mới `IR-07` + 1 Medium mới `IR-08`; PM Gate DoD `REV-S14-003` 1.8 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG; PR #192 đã merge tại `bf1133d2` (2026-12-28); follow-up PR #194 open chưa merge — **không tự ghi Sprint Closed** |
| Owner / reviewer | `sdlc-developer` (1.0) / `sdlc-qa` (QA `TASK-813`, TR 1.2–1.6) / `sdlc-pm` (Gate DoD); independent reviewer REV-S14-005 **FAIL** (2026-12-28: IR-07 High/IR-08 Medium chặn closure) |
| Đầu vào | [CONF-S14-001 3.0](../sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [SOL-S14-001](../sprints/sprint_14_plugin_crm/05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1 · [ADR-S14-001](../sprints/sprint_14_plugin_crm/05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) 1.1 · [ADR-S14-002](../sprints/sprint_14_plugin_crm/05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.2 · [DES-ARCH](../sprints/sprint_14_plugin_crm/06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) 1.2 · [DES-DB](../sprints/sprint_14_plugin_crm/06_designs/db/01_DES-DB-S14-001_crm_database_design.md) 1.2 · [DES-API](../sprints/sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md) 1.2 · [DES-UI](../sprints/sprint_14_plugin_crm/06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) 1.2 · [TRACE-S14-001](../sprints/sprint_14_plugin_crm/06_designs/01_TRACE-S14-001_crm_traceability.md) 1.2 · [TP-S14-001](../sprints/sprint_14_plugin_crm/08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.1 · [TR-S14-001 canonical](../sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.6** · [TASK-812](../sprints/sprint_14_plugin_crm/07_items/TASK-812_crm_build_docs_i18n_handoff.md) · [BUG-830](../sprints/sprint_14_plugin_crm/07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) · [BUG-831](../sprints/sprint_14_plugin_crm/07_items/BUG-831_topbar_role_badge_raw_code.md) · [BUG-832](../sprints/sprint_14_plugin_crm/07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](00_READING_GUIDE.md) → [create_new_module_guide.md](create_new_module_guide.md) → [Reading Guide Sprint 14](../sprints/sprint_14_plugin_crm/00_READING_GUIDE.md) → [User Guide CRM](../06_user_guides/sprint_14_crm_user_guide.md) → [Deployment Guide CRM](../07_deployment_guides/crm_deployment_guide.md) |

> **Trạng thái triển khai:** Sprint 14 đã triển khai Phase 1 (`TASK-804..807`), Phase 2A (`TASK-808`, `TASK-810`), Phase 2B (`TASK-809`, `TASK-811`), Phase 2C (`TASK-812`) và các vòng QA (`TASK-813`): `TR-S14-001` 1.0 → 1.1 Fail → 1.2 Pass (34/34 AC, 143/143 backend, 58/58 static, 83 ảnh r2) → 1.3 Fail → 1.4/1.5 CONDITIONAL → **1.6 QA sign-off PASS phạm vi Sprint 14 (2026-12-28)** (0 Critical/High mở, AC 34/34, API r5 123/123, static 67/67, browser 117/117, cache 5/5, 37 ảnh r5) + các đợt fix `TASK-814` (`BUG-810`, `BUG-811..814`, `BUG-816..820`), `TASK-815` (`BUG-821` High — SoD user-id/employee-id), `TASK-816` (`BUG-822..825` — `BUG-823` High mobile footer; `BUG-824` Core `source_module` `doctpl.*`; `BUG-825` UUID template), `TASK-817` (`BUG-826` High audit data scope; `BUG-827` Medium workflow role users), `TASK-818` (`BUG-827`/`BUG-828` High Finding A/`BUG-829` Medium Finding B), `TASK-819` (`BUG-830` Medium workflow inbox permission gating; `BUG-831` Low role badge i18n; PR #190 `origin/develop` `71fb4c78`, local `82a09249`). `BUG-815` (Medium) + `BUG-832` (Medium, PM decision 2026-12-28) `Open — Deferred` (Sprint 15 backlog + Architect, owner `sdlc-developer`). `TR-S14-001` 1.6 ghi nhận mọi kết quả QA; **Owner acceptance đã ghi nhận từ Chủ dự án ngày 2026-12-28 ("ok đóng được sprint 14 rồi")**; closure **BLOCKED**: independent reviewer `REV-S14-005` 1.0 FAIL (2026-12-28) — 1 High mới `IR-07` + 1 Medium mới `IR-08`; PM Gate DoD `REV-S14-003` 1.8 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG; PR #192 đã merge tại `bf1133d2` (2026-12-28); follow-up PR #194 open chưa merge — **không tự ghi Sprint Closed**; independent reviewer `REV-S14-005` 1.0 **FAIL** (2026-12-28: `IR-07` High/`IR-08` Medium) — closure BLOCKED; không commit/push. Giữ điều kiện Gate DES `REV-S14-002` `C-01..C-06`.

---

## 1. Vị trí kiến trúc & bản đồ mã nguồn

CRM là **module thứ 11 in-process** trong Modular Monolith SME (ADR-S22-001 + ADR-S14-001 1.1): cùng một backend Quarkus fast-jar, một web dist same-origin, một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed, một Redis. Không có container/plugin runtime/gRPC/Kafka nội bộ/`/api/v1/internal/*`.

```
plugins/crm/
├── pom.xml                     # plugin-crm (classifier lib), pu-crm, deps compile: plugin-inventory, plugin-form,
│                               # plugin-document-template; plugin-workflow chỉ test-scope
├── src/main/java/com/vn9melody/openerp/plugins/crm/
│   ├── api/                    # CrmErrorCode, CrmResponseKey (Json), CrmSupport
│   ├── bootstrap/              # CrmRolePermissionMatrix + CrmRolePermissionSeeder (idempotent)
│   ├── dto/                    # DTO record @JsonProperty snake_case (CrmCommonDtos, CrmLeadDtos, CrmDocumentDtos, ...)
│   ├── entity/                 # 41 @Entity + @RegisterEntity(moduleKey="crm", schema="public")
│   ├── enums/                  # 47 enum domain Java (đồng bộ 1-1 TS @shared/enums/crm.enum.ts)
│   ├── repository/             # 41 PanacheRepositoryBase @PersistenceUnit("pu-crm")
│   ├── resource/               # 17 JAX-RS resource /api/v1/crm/** + @RequirePermission + CrmModuleGuardFilter
│   ├── service/                # nghiệp vụ A–P, outbox handlers, CrmTx, CrmDataScopeService
│   └── tenancy/                # CrmPuSchemaConnectionResolver / TenantResolver (pu-crm, GUC + openerp_app)
├── src/main/resources/application.properties   # chỉ dùng cho module standalone test; lib jar loại trừ file này
├── src/test/java/.../crm/      # 19 class @QuarkusTest API integration (17 + CrmOwnDataScopeIntegrationTest, CrmSodGuardIntegrationTest) + CrmFlowTestBase + support/CrmTestEnv(809)
│   └── db/                     # 3 class TASK-805: Rls / AppendOnly / MigrationBackfill (PostgreSQL thật)
└── web/                        # Angular standalone module UI: shell, screens, drawers, core, i18n/{vi,en}.json
    └── src/plugin-main.ts      # entry build → src/frontend/web/dist/modules/crm/main.js
```

Tích hợp nền tảng:

| Thành phần | Vai trò với `crm` |
| :--- | :--- |
| `ModuleKey.CRM` / `ModuleRegistry` | Module #11, 63 permission `crm:*`, 8 dependency (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `document-template`, `in-app-notification`, `inventory`), screen `/apps/crm` + 11 child, contribution `crm-my-tasks-item`, 7 event subscription; tổng 157 module permission / 159 permission |
| Flyway `V12.14.0__crm_module_schema.sql` + `V12.15.0__crm_module_seed.sql` | Additive: 41 bảng `crm_*`, Referral 6 cột/constraint/FK/index, 7 bảng append-only (trigger `crm_block_append_only_mutation`), RLS ENABLE+FORCE + policy `pol_<table>_tenant`, grant `openerp_app`, invariant checks; backfill `tenant_modules` 11 module/tenant (trừ system tenant, giữ CRM đã tắt, idempotent) |
| `pu-crm` | Persistence unit mới trong `src/backend/src/main/resources/application.properties`, packages `...crm.entity`, multitenant `DATABASE`, resolver đặt GUC `app.current_tenant_id`/`app.tenant_id` + `SET LOCAL ROLE openerp_app` |
| `CrmModuleGuardFilter` | 403 `MODULE_DISABLED_FOR_TENANT` (`params.module=crm`) khi tenant tắt module; fail-closed trước service |
| `@RegisterEntity(moduleKey="crm")` | 41 entity đăng ký Entity Registry (tổng 149 module entity: 108 cũ + 41 CRM) |
| UI static | `/modules/crm/main.js` + `/modules/crm/styles.css` + `/modules/crm/i18n/{vi,en}.json`; manifest `GET /api/v1/modules/ui-manifest` lọc ACTIVE + permission |

---

## 2. Contract in-process & ranh giới module

### 2.1. Interface `api/` được CRM tiêu thụ (chỉ class công bố)

| Module sản xuất | API công bố | Dùng trong CRM | Ghi chú |
| :--- | :--- | :--- | :--- |
| `inventory` | `plugins.inventory.api.InventoryAvailabilityApi` | `CrmInventorySupport`, `CrmPriceListService` | Tra tồn khả dụng; batch ≤100 SKU, `size` 20/50/100/200, `pageThrough`; `skuName` additive (TASK-809) |
| `inventory` | `plugins.inventory.api.InventoryReservationApi` | `CrmSalesOrderService` | `reserve`/`release` cùng JTA (`MANDATORY`), thiếu hàng rollback 422 `CRM_ORDER_INSUFFICIENT_STOCK` |
| `inventory` | `plugins.inventory.api.InventoryVoucherApi` | `CrmRmaService` | `createReturnIn` tạo DRAFT `RETURN_IN` trong transaction duyệt RMA; chỉ settle sau event `inventory.voucher.posted` |
| `form` | `plugins.form.api.FormDefinitionQueryApi` | `CrmFormSupport` | Phân giải form 3 tầng Branch → Tenant → System, giữ `systemLockedFields`, `formVersion` |
| `document-template` | `plugins.doctpl.api.DocumentOutputApi` | `CrmDocumentService` | `render(RenderRequest)` (có additive `templateCode`), `downloadUrl(snapshotId, reason)` → `SignedUrl` (C-04 đóng TASK-812) |
| `document-template` | `plugins.doctpl.api.DocumentEmailApi` | `CrmDocumentService` | `send(SendEmailCommand)` (có additive `templateCode`), kế thừa 10-arg constructor cũ |
| `workflow` | SDK `plugin.sdk.port.WorkflowCommandPort` | `CrmWorkflowSupport` | 8 definition key `crm.*`; KHÔNG import `plugins.workflow.*`; `plugin-workflow` chỉ test-scope trong POM CRM |

`ModuleBoundaryArchitectureTest` (backend) kiểm bytecode thật và **allowlist theo reference cụ thể**: CRM chỉ được tham chiếu đúng 6 class API trên (kể nested `$...`); mọi reference tới `plugins.inventory.service`, `plugins.doctpl.entity`, `plugins.form.service`… **FAIL test**. Không có REST/gRPC/Kafka nội bộ.

### 2.2. Outbox in-process (`ModuleEventPublisher` + `module_outbox_events`)

- **CRM phát:** `crm.sales_order.confirmed`, `crm.sales_order.credit_override_requested`, `crm.sales_order.cancelled`, `crm.sales_order.closed_remaining`, `crm.sales_order.delivery_reversed`, `crm.quotation.converted`, `crm.quotation.approved`, `crm.contract.activated`, `crm.contract.terminated`, `crm.contract.renewal_due`, `crm.payment.recorded`, `crm.payment.reversed`, `crm.receivable.overdue`, `crm.rma.approved`, `crm.rma.stock_received`, `crm.rma.settled`, `crm.rma.settlement_reversed`, `crm.ticket.created`, `crm.ticket.closed`, `crm.ticket.sla_warning`, `crm.ticket.sla_breached`, `crm.lead.sla_warning`, `crm.lead.sla_breached`, `crm.csat.requested`, `crm.csat.responded` (payload không PII).
- **CRM tiêu thụ (idempotent `crm_processed_events (tenant_id, event_id)`):** `inventory.voucher.posted` (`DELIVERY_OUT`/`RETURN_IN`), `inventory.voucher.reversed`, `workflow.instance.completed` (8 loại callback), `doctpl.output.issued`, `doctpl.email.sent`.
- Notification: `in-app-notification` consume 7 event CRM (`crm.lead.sla_warning/breached`, `crm.contract.renewal_due`, `crm.receivable.overdue`, `crm.ticket.sla_warning/breached`, `crm.csat.requested`) qua `CrmNotificationEventHandler`.

### 2.3. API `/api/v1/crm` — chuẩn bắt buộc

- Đúng 4 khuôn mẫu `ApiResponse` (`success` / `successPaged` / `successList` / `ApiException`), `code` `UPPER_SNAKE_CASE` (`CrmErrorCode`), `ResponseKey`/`CrmResponseKey.Json`, DTO `record` + `@JsonProperty` snake_case, `BigDecimal` cho tiền/chiết khấu/số lượng; không `Map<String,Object>` cho response nghiệp vụ.
- List: `page` 0-based, `size` ∈ `{20,50,100,200}` mặc định 100 (sai → 400 `CRM_INVALID_PAGE_SIZE`), sort allowlist (sai → 400 `CRM_UNSUPPORTED_SORT`), enum sai → 400 `CRM_INVALID_ENUM`, date range sai → 400 `CRM_DATE_RANGE_INVALID`; 404/409/422 chuẩn hóa, không 500.
- Tenant lấy từ `TenantContext` đã xác thực; RLS fail-closed dưới `openerp_app`; `CrmTx.run(tenantId)` mở JTA + GUC. Không tin `tenant_id` client gửi.
- Nhóm endpoint: A Workspace/Overview/Context, B Lead/Referral/Convert, C Account/Customer 360, D Contact/Address, E Opportunity/Pipeline, F Price List, G Quotation, H Sales Order/Credit, I Contract/AR/Aging/Receipt, J RMA, K Ticket/SLA/CSAT, L Activity/Task, M Report/Export, N Settings US-24, O Audit/Lineage/Form, P Document/Email.
- Export chỉ `CSV` (DES-API §5.13 ghi `XLSX/CSV` → deviation/backlog Architect/BA post-S14; `XLSX` trả 400 `CRM_INVALID_ENUM`); file xuất lưu Redis `crm:report:export:<tenantId>:<token>` TTL 900s.
- Document/Email: `POST /documents/{id}/download-url` trả `SignedUrlDto(url, expires_at)` gọi in-process `DocumentOutputApi.downloadUrl` (signed URL HMAC/TTL + ledger `DOWNLOAD`); module `document-template` tắt → 403 `MODULE_DISABLED_FOR_TENANT`; snapshot thiếu/ngoài scope/cross-tenant → 404 `CRM_DOCUMENT_NOT_FOUND`.
- `POST /documents/render` và `/documents/email` nhận `template_code` additive: `DocumentOutputApiImpl.render` truyền vào `RenderDocumentRequest.templateCode`; `DocumentEmailApiImpl.send` resolve `registry.resolve(entityType, templateCode, null, language)` khi không có `snapshotId`/`templateId`.

---

## 3. Phân quyền, vai trò & data scope

- 63 permission `crm:*` (`CrmRolePermissionMatrix.PERMISSIONS`); `TENANT_OWNER`/`TENANT_ADMIN` nhận đủ 63; 3 system role mới `CFO`, `BRANCH_MANAGER`, `AUDITOR` + mapping 6 role nghiệp vụ `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `AR_ACCOUNTANT`, `CS_STAFF`, `CRM_ADMIN` (seeder idempotent `CrmRolePermissionSeeder`).
- Data scope (`CrmDataScopeService`): `OWN` (Telesales/Sales Rep/CS Staff), `TEAM` (Sales Manager), `BRANCH` (Branch Manager/AR Accountant mặc định), `ALL` (CFO/Auditor/CRM Admin; AR Accountant khi không bị giới hạn branch). Scope tự suy từ role + `org-structure` + `owner_employee_id`/`branch_id`/`team_id`, không lấy từ query.
- SoD: actor ≠ maker/owner/requester cho duyệt chiết khấu, `Credit Override`, hợp đồng, RMA, hoàn tiền (`payment_reversal`), gộp khách, đổi hạn mức, reassign; `AUDITOR` chỉ đọc/export (`sod.requireNotAuditor`).
- Referral (`AC-34`, `Q14`): chỉ lưu `referrer_type` (`NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER`) + tham chiếu/tên/SĐT/ghi chú trên Lead/Account, validate data scope/self-reference 422 `CRM_REFERRER_INVALID`, audit Before/After, `referrer_display` tên+mã fallback snapshot; **không** công thức/phiếu/ledger hoa hồng.
- Workflow approval role holder: sau `TASK-818`, 5 vai trò nghiệp vụ (`SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CRM_ADMIN`) + `TENANT_OWNER`/`TENANT_ADMIN` có `workflow:task:action` để nhận/duyệt/từ chối task; 4 role `TELESALES`/`SALES_REP`/`CS_STAFF`/`AUDITOR` không có. `TASK-819` gate UI `/apps/workflow` theo permission — **không** cấp thêm `workflow:definition:manage`/`workflow:instance:read` cho role nghiệp vụ.

---

## 4. Giao diện Web & Mobile (`plugins/crm/web`)

- Shell `op-crm-app` (`plugins/crm/web/src/app/crm-plugin-shell.component.ts`) + `plugin-main.ts`; route canonical `/apps/crm/{home,leads,customers,opportunities,quotations,price-lists,orders,contracts,receivables,returns,tickets,activities,reports}`; Customer 360 nested `/apps/crm/customers/:id/{overview,orders,debt,tickets,contacts,activities}`; Settings `/settings/apps/crm/settings` (alias `/apps/crm/settings`).
- **Deviation `DEV-S14-ROUTE-01`** (PM decision 2026-12-22): Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; root `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` hydrate `/home` bằng `replaceUrl`; Settings tại `/settings/apps/crm/settings` + alias `/apps/crm/settings`. Không sửa Core; owner Architect/Core guard (backlog). QA dùng route đã ghi.
- Bắt buộc: template `.html` riêng (0 inline), 100% i18n `vi`/`en` (1617 key/locale), Zero-Emoji, `@shared/*` components, table default 100/`20-50-100-200`/sticky header-footer/context menu/cột ẩn-hiện-đổi thứ tự, URL-driven state + Context Continuity (`openerp.ctx.v1.crm.<tenantId>.<userId>`), 1 `<h1>`/màn, stable ID `<crm>-<screen>-<element>[-<key>]` (`crm-lead-list-root`, `crm-lead-drawer-panel`, `crm-doc-output-drawer-btn-download`, …).
- DocOutput drawer (`crm-doc-output-drawer.component.{ts,html}`) tải chứng từ qua `CrmApiService.downloadSignedDocument(url)` (`HttpClient` blob + `Authorization: Bearer` lấy từ `SESSION_TOKEN_KEY`, vì `auth-header.interceptor` coi `/api/v1/doctpl/signed-documents/` là public path) rồi `downloadCrmBlob`; lỗi 401/403/404/410 map i18n chuẩn; token/URL ký không đưa vào history/storage/log.
- **Sửa r5 (`TASK-819` — `origin/develop` `71fb4c78` / PR #190, `BUG-830` Medium + `BUG-831` Low Verified):** (1) `plugins/workflow/web/src/app/workflow-screen.component.{ts,html}` gate API theo permission: `inbox`/act ← `workflow:task:action`; `flows`/`builder`/directory lookups ← `workflow:definition:manage` (lookup gate tiếp `core:user:read`/`core:role:read`/`form:definition:manage`); `runs`/`reports`/`progress` ← `workflow:instance:read`; role holder chỉ gọi `GET /api/v1/workflow/tasks/inbox?scope=MINE` (+ `POST /api/v1/workflow/tasks/{id}/actions` khi duyệt/từ chối), 0 request admin-only, 0 HTTP 403/console.error/banner, chỉ tab `inbox`; admin giữ đủ 5 tab + flows/builder/runs/reports; không đổi `CrmRolePermissionMatrix`/`CrmRolePermissionSeeder`. (2) `RoleLabelPipe` (`src/frontend/shared/i18n/role-label.pipe.ts`) dịch key `ROLE_<CODE>` qua `I18nService.hasTranslation()`, fallback humanize không raw `UPPER_SNAKE`; `TopbarComponent` + `MobileNavDrawerComponent` dùng pipe với stable ID `core-topbar-role-badge`/`core-mobile-nav-role-badge`; 17 key `ROLE_*` vi/en trong `src/frontend/web/public/i18n/{vi,en}.json` và `src/frontend/mobile/public/i18n/{vi,en}.json`.
- Mobile Ionic host: viewport `390×844`, `overflow=0`, touch ≥40px, safe-area, menu off-canvas, filter collapse `?filters=1`, drawer trọn viewport; Settings desktop-only (mobile replace `/apps/crm/home`).

---

## 5. Build, test & môi trường thật

### 5.1. Lệnh build

```bash
# Plugin libs (11 module in-process, classifier lib) + fast-jar backend
mvn -f plugins/pom.xml -DskipTests install
mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar

# Web 11 module bundle (crm-plugin + build-web-sme)
npm --prefix src/frontend/web exec -- ng build crm-plugin
node scripts/build-web-sme.mjs
npm run i18n:check
npm run audit:shared-ids
```

Fast-jar evidence: `src/backend/target/quarkus-app/lib/main/` chứa `com.vn9melody.openerp.plugins.plugin-crm-1.0.0-lib.jar` (41 entity + 17 JAX-RS `@Path` resource, thêm `CrmModuleGuardFilter` trong cùng package), `...plugin-document-template-1.0.0-lib.jar` (chứa `DocumentOutputApi`/`DocumentEmailApi`), `...plugin-inventory-1.0.0-lib.jar`, `...plugin-form-1.0.0-lib.jar`, `...plugin-persistence-spi-1.0.0.jar`, `...plugin-sdk-1.0.0.jar`; `plugin-workflow` là dependency lib riêng của backend (CRM chỉ test-scope). 3 compile dependency `plugin-inventory`/`plugin-form`/`plugin-document-template` của `plugins/crm/pom.xml` dùng `<classifier>lib</classifier>` để fast-jar không chứa trùng default jar (không leak `application.properties`/`META-INF/resources` legacy).

### 5.2. Test backend trên PostgreSQL 16 + Redis 7 thật (cấm H2/mock DB)

Mọi test dùng PostgreSQL 16 + Redis 7 thật qua Docker (`openerp-postgres-primary`, `openerp-redis`), credentials đọc từ env/`.env` — **không in log**. Không reset DB/Redis/container dùng chung. DB test riêng cho từng nhóm:

| Nhóm test | DB / Redis | Lệnh |
| :--- | :--- | :--- |
| Boundary + Registry (plain JUnit) | Không DB | `mvn -f src/backend/pom.xml test -Dtest=ModuleBoundaryArchitectureTest,ModuleRegistryTest -DfailIfNoTests=false` |
| Foundation backend | DB riêng `openerp_test_s14_812_be`, Redis `/11` (override `-Dquarkus.datasource.jdbc.url`, `-Dquarkus.datasource.username`, `-Dquarkus.datasource.password`, `OPENERP_TEST_REDIS_HOSTS`) | `mvn -f src/backend/pom.xml test -Dtest=ModuleFoundationIntegrationTest -DfailIfNoTests=false ...` |
| CRM API integration (**21 class** `@QuarkusTest` trong package `crm` + 3 class `db/*` = **24 class / 89 test** — QA `TR-S14-001` 1.6/r4; lịch sử r2 **22 class / 78 test**) | `openerp_test_s14_qa5_crm` + Redis `/9` (r4; r2 dùng `openerp_test_s14_809`; recreate + Flyway mỗi class, `restrictToAnnotatedClass=true`); `db/*` dùng `-Dcrm.db.append=... -Dcrm.db.backfill=... -Dcrm.db.rls=...` (r4 QA: `openerp_test_s14_qa5_append/_backfill/_rls`; mặc định giữ `openerp_test_s14_805_*`). Lưu ý: chạy kèm `-Duser.timezone=UTC` để tránh flake ngày local-timezone của `CrmAuditApiIntegrationTest`; Redis 7 chỉ có DB index 0–15; r5 không chạy lại suite vì backend Java/image `552c856d2e11` không đổi (diff `a275a6cd..71fb4c78` chỉ frontend/docs/i18n) | Chạy sau `mvn -f plugins/pom.xml -DskipTests install`: `mvn -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa5_crm -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_qa5_append -Dcrm.db.backfill=openerp_test_s14_qa5_backfill -Dcrm.db.rls=openerp_test_s14_qa5_rls test` |
| CRM DB riêng lẻ (`db/*` TASK-805, plain JUnit) | `-Dcrm.db.append=openerp_test_s14_812_append`, `-Dcrm.db.backfill=openerp_test_s14_812_backfill`, `-Dcrm.db.rls=openerp_test_s14_812_rls` (mặc định giữ `openerp_test_s14_805_*`) | `mvn -f plugins/pom.xml -pl crm -Dtest='CrmAppendOnlyIntegrationTest,CrmMigrationBackfillIntegrationTest,CrmRlsIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false test -Dcrm.db.append=openerp_test_s14_812_append -Dcrm.db.backfill=openerp_test_s14_812_backfill -Dcrm.db.rls=openerp_test_s14_812_rls` |
| Inventory in-process API | `-Dinv.test.db=openerp_test_s14_812_inv -Dinv.test.redis.index=10` (mặc định giữ `openerp_test_s13_r4` + `/1`) | `mvn -f plugins/pom.xml -pl inventory -Dtest=InventoryInProcessApiIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test -Dinv.test.db=openerp_test_s14_812_inv -Dinv.test.redis.index=10` |
| Document-template contracts | `openerp_test_s14_807_doctpl` (recreate theo `DoctplTestEnv`, Flyway ≤ V12.13.0) | `mvn -f plugins/pom.xml -pl document-template -Dtest=DocumentTemplateContractsIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test` |
| Unified schema RLS | DB riêng của test `openerp_test_s22_w1_rls` / `_backfill` (set `OPENERP_TEST_PG_USER`/`OPENERP_TEST_PG_PASSWORD` từ `.env` — không in log) | `mvn -f src/backend/pom.xml test -Dtest=UnifiedSchemaRlsTest -DfailIfNoTests=false` |

**Không chạy** full `src/backend` suite trên `openerp_test` dùng chung; **không đụng** `openerp_test_s13_r4`, `openerp_test_s14_805_*`, `openerp_test_s14_804`, `openerp_test_s14_808` (harness đã tách `restrictToAnnotatedClass=true` từ TASK-809). Không viết `.spec.ts`.

### 5.3. Test đã bổ sung ở Phase 2C

- `DocumentTemplateContractsIntegrationTest`: `downloadUrl` 200 (URL `/api/v1/doctpl/signed-documents/` + expiry + sha256 + ledger `DOWNLOAD`), snapshot lạ 404 `DOCTPL_SNAPSHOT_NOT_FOUND`, module tắt 403; render/email chỉ gửi `templateCode` resolve đúng template; constructor 10 tham số cũ vẫn dùng được.
- `CrmDocumentApiIntegrationTest`: `download-url` 200 (`url` + `expires_at`), 404 id lạ, 403 module `document-template` tắt, 404 cross-tenant/ngoài scope; render/email chỉ gửi `template_code` → 200 dùng đúng template.
- **Fix vòng 1 (`TASK-814`, `TASK-815`):** `CrmOwnDataScopeIntegrationTest` 2/2 (data scope `OWN` so khớp employee id qua `findEmployeeByUserId`, `BUG-810`); `CrmSodGuardIntegrationTest` 5/5 (`CrmSodGuard` so khớp actor user id → employee id cho owner/createdBy/other employee, `BUG-821`); `CrmTestEnv809` nhận `-Dcrm.test.db` / `-Dcrm.test.redis.index` để tách DB/Redis riêng.
- **Fix vòng 2 (`TASK-816`):** `CrmOutboxIdempotencyIntegrationTest` 4/4 (`supports()`/`handle()` event `doctpl.email.sent`/`doctpl.output.issued` idempotent, `BUG-824`); `CrmDocumentApiIntegrationTest` 4/4 (mặc định không mẫu → 200; `template_id` UUID → 200; link UUID cũ không tự chọn, `BUG-825`); Core `ModuleOutboxDispatcherTest` 3/3 (`ModuleEventPublisherImpl.sourceModule`: `doctpl.*` → `document-template`, `BUG-824`) + `ModuleFoundationIntegrationTest` 4/4.
- **Fix vòng 3–4 (`TASK-817`/`TASK-818`):** `CrmQaRetestRound3IntegrationTest` 6/6 (DOA role holder, `approval_task_id` snake_case — `BUG-828`/`BUG-829`); `CrmWorkflowRoleUsersIntegrationTest` 3/3 (`listUsersByRole` theo role thật — `BUG-827`); `CrmAuditApiIntegrationTest` 5/5 (audit data scope — `BUG-826`); `CrmRolePermissionIntegrationTest` 5/5; QA r4 CRM suite **89/89** Pass (24 class, `openerp_test_s14_qa5_crm` + Redis `/9`, `-Duser.timezone=UTC`).
- **Fix vòng 4 (`TASK-819`, `BUG-830`/`BUG-831`):** không đổi backend/permission/seeder; sửa `plugins/workflow/web` permission gating + `RoleLabelPipe`/TopBar/mobile nav/i18n 17 key `ROLE_*`; QA r5 `browser-r5` 117/117 (`R7.*` workflow inbox role holder, `R8.role.*`, mobile nav role badge), `static-check-r5` 67/67, `i18n:check` exit 0 (web `en` 5045 key, mobile `en` 3800 key, `vi` 100% missing 0), `audit:shared-ids` PASS.

---

## 6. Giới hạn, deviation & việc còn lại

- **Route deviation `DEV-S14-ROUTE-01`** (mục 4) — owner Architect/Core guard; không sửa Core trong TASK-812. QA đã kiểm AC-31: 4 root/alias hydrate `replace`, `overview=1`, push=0, không loop; `/apps/crm/settings` → `/settings/apps/crm/settings` replace=1.
- **Export CSV-only** — đáp ứng `AC-16`; DES-API §5.13 ghi `XLSX/CSV` → deviation/backlog Architect/BA; QA test CSV Pass, XLSX `Not Run/Deviation`.
- **PDF tiếng Việt (`B-809-4`)** — default font path sửa về `/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf` trong `plugins/document-template/src/main/resources/application.properties`, `PdfLayoutEngine`, và `src/backend/src/main/resources/application.properties` (config runtime của fast-jar; lib jar loại trừ `application.properties`); giữ env override `DOCTPL_PDF_FONT_PATH`. Host Windows test env không có font → không assert glyph tiếng Việt; **QA `TASK-813` đã kiểm trên backend container rebuild (TR 1.2/r4; TR 1.6 r5 backend không đổi image `552c856d2e11`): PDF 4 loại glyph dấu 11/11, DejaVuSans Type0; signed URL 200/401/403/404/410 expired Pass**.
- **B3/B4/B5 Pending Owner/Architect:** (B3) form `SYSTEM` tier chưa có global cross-tenant row; (B4) `POST /api/v1/crm/settings/duplicate-rules` additive ngoài DES-API §5.14; (B5) Core `ModuleAccessFilter`/`tenant_modules` thật + RLS seeder global role (production cần owner/BYPASSRLS hoặc phương án migration/DBA). **Đã đóng:** Core `source_module` `doctpl.*` → `document-template` (sửa `TASK-816`, `BUG-824` Verified) — outbox `doctpl.email.sent`/`doctpl.output.issued` ghi đúng `source_module='document-template'`, timeline CRM ghi email tự động.
- **`BUG-815` (Medium) Open — Deferred:** kho `bin_mode=SIMPLE` không trừ bin khi reserve; workaround `bin_mode=NONE`; owner `sdlc-developer`, đích Sprint 15 backlog + Architect; không chặn QA Pass.
- **`BUG-830` (Medium) + `BUG-831` (Low) Verified r5:** [`BUG-830`](../sprints/sprint_14_plugin_crm/07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) — workflow inbox role holder chỉ gọi `GET /api/v1/workflow/tasks/inbox?scope=MINE` (+ `POST .../actions`), 0 request admin-only/403/console.error/banner, chỉ tab `inbox`; admin giữ đủ 5 tab; không nới quyền `workflow:definition:manage`/`workflow:instance:read`. [`BUG-831`](../sprints/sprint_14_plugin_crm/07_items/BUG-831_topbar_role_badge_raw_code.md) — `RoleLabelPipe` + 17 key `ROLE_*` vi/en cho TopBar desktop (`#core-topbar-role-badge`) + mobile nav (`#core-mobile-nav-role-badge`), 5 role `_` chuyển ngôn ngữ cập nhật ngay. Bằng chứng `TR-S14-001` 1.6 §4.17 + [evidence r5](../sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r5/) (`r5-01`–`r5-24`).
- **`BUG-832` (Medium) Open — Deferred theo PM decision 2026-12-28:** [`BUG-832`](../sprints/sprint_14_plugin_crm/07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) — race `CrmSlaService.evaluateReceivables` ghi trùng `crm_processed_events` (`uq_crm_processed_events`) khi UI gọi song song `aging/summary` + `aging/customers` lần đầu có khoản quá hạn → `aging/customers` HTTP 500 + 1 `console.error`; workaround reload (200); không mất dữ liệu/rò rỉ; owner `sdlc-developer`, đích Sprint 15 backlog + Architect (thiết kế idempotency `ON CONFLICT DO NOTHING`/khóa theo tenant/event + test đồng thời PostgreSQL/Redis thật); không chặn QA Pass/closure theo DoD; backend image `552c856d2e11` không đổi.
- **Contract notes:** `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `note` chỉ có ở submit/accept/convert quotation (không có cột DB); `UpdateLeadRequest` không đổi `status` (chuyển trạng thái qua `/assign`/`/convert`/`/disqualify`); bundle CRM còn warning budget `900 kB` (error `1.5 MB` đạt); QA AC-32 còn quan sát snake_case cột/UUID cell (ghi nhận, không chặn Pass).
- **Đã kiểm bởi QA (`TR-S14-001` 1.6 — QA sign-off 2026-12-28):** r5 trên baseline `origin/develop` `71fb4c78` (local `82a09249`), web image `a11a8a7c188c`, backend `552c856d2e11`, token `c7c511cb9cb9192e`: 34/34 AC Pass, 0 Critical/High mở, 3 flow R-07…R-09 Pass, API 123/123 (PostgreSQL/Redis thật), static 67/67, browser 117/117, cache 5/5, 0 `console.error` trên luồng đã kiểm, 37 ảnh r5 mới (37/37 md5 duy nhất, cross-dir overlap 0, nhúng đủ TR 1.6 §4.17); backend suite không chạy lại (Java/image không đổi; lịch sử r4 89/89). **Lịch sử 1.2/r2:** Dual-Mode browser thật Desktop `1440×1000`/`1366×768` + compact `840×700`/`840×560`/`911×433` + Mobile `390×844` (6 viewport 169/169, 0 `console.error`, overflow 0, touch ≥40), served==local 11/11 module md5/header/build-token `c7c511cb9cb9192e`, PDF tiếng Việt container rebuild, E2E event inventory/workflow qua Core dispatcher, regression shared/route, 143/143 backend, 58/58 static, 83 ảnh r2 unique/cross-dir overlap 0; lịch sử kiểm thử: 1.0 Fail → 1.1 Fail → 1.2 Pass → 1.3 Fail → 1.4 CONDITIONAL → 1.5 CONDITIONAL → 1.6 PASS. **Not Run:** XLSX export, DOCX/HTML & VietQR visual, deep browser regression 10 module cũ, cross-tenant UI browser, real Ionic device, real SMTP (mail mock).
- **Trạng thái:** `TASK-804..819` **QA verified/QA Pass** (theo `TR-S14-001` 1.6); `TASK-813` **QA sign-off Pass phạm vi Sprint 14 (2026-12-28)**; `BUG-810..831` Verified (trừ `BUG-815` Medium Open-Deferred); `BUG-832` Medium Open-Deferred (PM decision 2026-12-28); `FEAT-88` **QA sign-off Pass; chưa Done** — **Owner acceptance đã ghi nhận từ Chủ dự án ngày 2026-12-28 ("ok đóng được sprint 14 rồi")**; closure **BLOCKED**: independent reviewer `REV-S14-005` 1.0 FAIL (2026-12-28) — 1 High mới `IR-07` + 1 Medium mới `IR-08` (PM Gate DoD `REV-S14-003` 1.8 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG; PR #192 đã merge tại `bf1133d2` (2026-12-28); follow-up PR #194 open chưa merge) — guide **không tự ghi Sprint Closed**; giữ `C-01..C-06`; PM không ký thay Owner/reviewer.

---

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-developer` | Khung developer guide Dev handoff (`TASK-812`): kiến trúc, contract, phân quyền, UI, build/test |
| 1.1 | 2026-12-23 | `sdlc-pm` / `sdlc-qa` | Đồng bộ `TR-S14-001` 1.2 (QA Retest vòng 2 Pass): test counts 143 backend, fix `TASK-814..816`, timezone note |
| 1.2 | 2026-12-23 | `sdlc-developer` | Sửa `IR-03` cùng `REV-S14-004`: tên event `doctpl.output.issued`; bump version |
| 1.3 | 2026-12-28 | `sdlc-developer` | Đồng bộ `TR-S14-001` 1.6 (QA sign-off phạm vi Sprint 14, 2026-12-28), `TP-S14-001` 1.1, `ADR-S14-002`/`DES-*`/`TRACE` 1.2, baseline `71fb4c78`/image `a11a8a7c188c`/`552c856d2e11`/token `c7c511cb9cb9192e`, evidence r5 37 ảnh, `BUG-830`/`BUG-831` Verified + `BUG-832` Open-Deferred (`TASK-817`..`819`); Owner acceptance ghi nhận 2026-12-28; closure **BLOCKED** do `REV-S14-005` 1.0 FAIL (2026-12-28: `IR-07` High/`IR-08` Medium) — PM Gate DoD `REV-S14-003` 1.8 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG (không ghi Sprint Closed) |
