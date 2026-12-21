# [DES-ARCH-S13-003] Kiến Trúc Tích Hợp Rework 5 — Điều Hướng/Home Theo Vai, Bản Đồ Kho, Lưới Vị Trí, Shared UI & Vòng Đời Phiên

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | DES-ARCH-S13-003 / Thiết kế kiến trúc (Bước 06) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19); module `inventory`, shared `@shared`, Core web shell/auth, backend auth/session, mobile, deployment |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** (`Self-reviewed`; chờ PM gate DES `TASK-774` phần 2; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-19 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-774](../../07_items/TASK-774_pm_gate_conf_des_rework5.md) 0.1 Pending; khách hàng/reviewer độc lập Pending |
| Đầu vào | [CONF-S13-005](../../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · [HANDOFF-S13-REWORK5-ARCH](../../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 · [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) 0.1 · [ADR-S13-009](../../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md) 0.1 · [ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) 0.1 · [DES-DB-S13-004](../db/04_DES-DB-S13-004_inventory_feedback_db.md) 0.1 · [DES-API-S13-004](../api/04_DES-API-S13-004_inventory_feedback_api.md) 0.1 · [DES-UI-S13-003](../ui/03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [DES-ARCH-S13-002](./02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 (nền Rework 4) · [ADR-S22-001](../../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [ANL-S13-007](../../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) 0.1 · [ANL-S13-008](../../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 · [ANL-S13-009](../../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 · code baseline `486e18f5` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md), [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md), [ADR-S13-009](../../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md), [ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md), [DES-ARCH-S13-002](./02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2. Đọc tiếp: [DES-DB-S13-004](../db/04_DES-DB-S13-004_inventory_feedback_db.md), [DES-API-S13-004](../api/04_DES-API-S13-004_inventory_feedback_api.md), [DES-UI-S13-003](../ui/03_DES-UI-S13-003_inventory_feedback_ui.md), [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md) 0.3 |

> Tài liệu này là **thiết kế**, không phải kết quả triển khai/kiểm chứng; mọi hành vi runtime/browser/DB/Redis đều `Chưa kiểm chứng` cho tới khi Dev/QA thực hiện sau PM gate DES `TASK-774` phần 2. Không sửa code/migration/rule/item/TR/reading guide.

---

## 1. Kiến trúc đích & bất biến

### 1.1. Sơ đồ thành phần (Modular Monolith SME, ADR-S22-001 1.0)

```
┌──────────────────────────── Web dist same-origin (1 artifact) ────────────────────────────┐
│  Core web Angular (src/frontend/web)                                                     │
│   ├─ settings-layout / platform-layout (+ off-canvas ?nav=1)                            │
│   ├─ core auth.interceptor / AuthService  ──► shared SessionRefreshService (single-flight)│
│   ├─ settings/module-admin, platform/*, sample-records, document-template (app-table/100) │
│   └─ module-host (/apps/:moduleKey) ─► /modules/inventory/main.js (plugin inventory web)  │
│         ├─ inventory-nav (2 tầng; mobile ?nav=1)  ├─ inventory-home (5 biến thể vai)     │
│         ├─ warehouse drawer + Leaflet map (config từ BE) + grid wizard/lưới              │
│         ├─ inventory-data-view (app-table footer slot, default 100, code_name, error)    │
│         └─ shared authHeaderInterceptor + ApiService ─► SessionRefreshService             │
│  Shared @shared: app-table, app-pagination, sharp-*, app-tab-strip(groups),              │
│    app-detail-list/item, entity-display util, focus-trap util, SessionRefreshService      │
└──────────────────────────────────────────────────────────────────────────────────────────┘
            │ HTTPS same-origin /api/v1/** (HttpClient; không REST nội bộ giữa module/Core)
┌───────────▼────────────────────────── Backend Quarkus (1 fast-jar) ───────────────────────┐
│ Core: AuthResource/AuthService/JwtTokenService/SessionManager (Redis), PermissionFilter    │
│  ├─ GET /api/v1/inventory/workspace/map-config (config map)                                │
│ Module inventory (in-process, package com.vn9melody.openerp.plugins.inventory):            │
│  ├─ InventoryMasterDataResource: warehouses(+location)/zones/racks/bins                   │
│  ├─ LocationGridService (bulk all-or-nothing + Redis idempotency)                          │
│  ├─ ReportService / InventoryDtoEnricher (tên batch, không N+1)                            │
│  └─ Entity Warehouse/WarehouseRack/WarehouseBin → PostgreSQL public + tenant_id + RLS      │
│ Flyway single source: db/migration/V12.13.0__inventory_feedback_columns.sql (mới)          │
│ Redis: session:<id>, user:<id>:sessions, inv:bulk-loc:<tenant>:<wh>:<key>                  │
└────────────────────────────────────────────────────────────────────────────────────────────┘
            │ optional outbound HTTP (browser only): OSM tiles / Nominatim (fallback offline)
┌───────────▼──────────── Mobile Ionic (src/frontend/mobile) ────────────────────────────────┐
│ auth.interceptor + auth.service(tokenSignal/sessionIdSignal) + paged list default 100      │
└────────────────────────────────────────────────────────────────────────────────────────────┘
```

### 1.2. Bất biến kiến trúc áp dụng

- **Một backend artifact / một web dist / một schema `public` + RLS fail-closed / một Redis / 4 container mặc định**; không thêm dịch vụ nặng (Kafka/MongoDB/MinIO/PgBouncer/Vault/ClamAV/registry); không plugin runtime/deployer/gRPC/Kafka data plane; giao tiếp liên module chỉ CDI `api/` hoặc outbox `module_outbox_events` (Rework 5 không phát sinh giao tiếp liên module mới).
- **Multi-tenant:** mọi thao tác inventory qua `InventoryTx.run(tenantId, ...)` + `InventoryPermissionGuard`; tenant lấy từ token/context đã xác thực, không tin tenant client; RLS `ENABLE+FORCE` policy `tenant_id = op_current_tenant()`; role `openerp_app` không owner/superuser/BYPASSRLS (giữ `V12.11.0`, không sửa).
- **Entity Registry:** mọi entity inventory tiếp tục `@RegisterEntity(moduleKey="inventory", table=..., fields=...)`; Migration `V12.13.0` chỉ thêm cột vào 3 entity sẵn có (`Warehouse`, `WarehouseRack`, `WarehouseBin`), cập nhật field list; không entity/bảng mới; `EntityRegistryService` upsert `sys_entity_registry` lúc startup.
- **API:** 4 khuôn mẫu [api_standards.md](../../../../../.agents/rules/api_standards.md); DTO record định kiểu; `@JsonProperty` snake_case từ `InventoryResponseKey.Json`; `code` `UPPER_SNAKE_CASE`; không `Map<String,Object>` payload trả về; không hardcode URL frontend; `@ConfigProperty` cho config map/auth TTL.
- **Auth/session:** Core sở hữu phát hành/refresh/thu hồi token; module/shared chỉ gọi endpoint `/api/v1/auth/refresh`; shared coordinator không chứa nghiệp vụ module; token không vào URL/log; retry 1 lần; không redirect loop.
- **Frontend:** Angular tách `.html`, không inline template; không `.spec.ts`; Leaflet là ngoại lệ thư viện thứ 3 duy nhất (ADR-S13-008) bundle same-origin; 100% i18n, Zero-Emoji, stable ID, route-driven state, anti-modal (drawer/stacked drawer), table sticky header/footer + context menu + filter/sort/cột.

---

## 2. Bản đồ ảnh hưởng theo lớp

| Lớp | Thành phần/file chính | Thay đổi Rework 5 | AC |
| :--- | :--- | :--- | :--- |
| DB/Flyway | `src/backend/src/main/resources/db/migration/V12.13.0__inventory_feedback_columns.sql` (mới); `src/backend/src/main/resources/application.properties` | Cột nullable warehouses/racks/bins + CHECK/index; config map + auth TTL | 03, 04, 10 |
| Backend inventory | `entity/Warehouse.java`, `WarehouseRack.java`, `WarehouseBin.java`; `dto/InventoryRequestDtos.java`, `InventoryResponseDtos.java`; `api/InventoryResponseKey.java`, `InventoryErrorCode.java`, `InventorySupport.java` (giữ default 20/MAX 200); `service/MasterDataService.java`, `LocationGridService.java` (mới), `InventoryDtoEnricher.java`, `ReportService.java`; `resource/InventoryMasterDataResource.java`, `InventoryWorkspaceResource.java`; `service/InventoryBulkIdempotency` (mới hoặc helper Redis) | Vị trí kho, map-config, bulk grid, tên DTO enrich batch | 03, 04, 07, 08 |
| Backend Core auth | `core/security/JwtTokenService.java`, `SessionManager.java`; `modules/iam/service/AuthService.java`, `resource/AuthResource.java`, `dto/response/RefreshTokenResponse.java` | TTL config, sliding/absolute, rotation/reuse, response additive | 10 |
| Shared UI | `src/frontend/shared/components/{table,pagination,sharp-input,sharp-select,sharp-textarea,tab-strip,drawer}/`; `components/detail-list/*` (mới); `services/session-refresh.service.ts` (mới), `auth-header.interceptor.ts`, `api.service.ts`; `utils/entity-display.ts` (mới), `utils/focus-trap.ts` (mới), `utils/path-list-state.ts`; `components/index.ts`, `services/index.ts`, `utils/index.ts`, `index.ts` | Footer bảng, default 100, error slot, tab groups, detail item, refresh coordinator, entity label | 01, 05, 06, 07, 08, 09, 10 |
| Core web | `features/settings/settings-layout.component.*`; `features/platform/platform-layout.component.*`, `platform-topbar/platform-topbar.component.*`; `core/interceptors/auth.interceptor.ts`; `core/services/auth.service.ts`; các màn dùng shared table/pagination (module-admin, platform-*, tenant-list, sample-record-list, document-template, organization...) | Off-canvas `?nav=1`, height chain, default 100/footer, refresh coordinator | 06, 07, 09, 10, 11 |
| Module inventory web | `components/inventory-nav.*`, `inventory-home-screen.*`, `inventory-warehouse-drawer.*`, `inventory-warehouse-map.*` (mới), `inventory-location-grid.*` (mới), `inventory-location-grid-wizard.*` (mới), `inventory-data-view.*`, `inventory-list-screen.*`, `inventory-audit-screen.*`, drawers/confirm/pickers, `core/inventory-screen-configs.ts`, `inventory-api.service.ts`, `inventory-error.mapper.ts`, `styles.css`, i18n, `plugin-main.ts`, `plugins/inventory/web/package.json`? (deps ở web root), `src/frontend/web/angular.json` project `inventory-plugin` | Nav 2 tầng, home 5 biến thể, map, lưới, footer/100/code_name/error/detail | 01–09 |
| Mobile | `src/frontend/mobile/src/app/core/interceptors/auth.interceptor.ts`, `core/auth.service.ts`, các màn dùng `app-pagination`/default size (`roles.page.ts`, `sample-records.page.ts`, `iam.service.ts`...), i18n mobile | Refresh cập nhật signal, default 100 | 07, 10 |
| Deployment/docs | `deployments/docker/web/nginx.conf` (không bật CSP; giữ no-cache main.js); `docs/07_deployment_guides/inventory_deployment_guide.md`; `docs/06_user_guides/sprint_13_inventory_user_guide.md`; `.agents/rules/ui_ux_standards.md` §7.1 (PM) | Hướng dẫn CSP/host tile, TTL/refresh, mặc định 100, Leaflet | 10, 12 |

Không đổi: `ModuleRegistry.java` manifest children (giữ 10 màn Core; 4 màn nội bộ home/lots/policy/audit vẫn plugin-owned — `Q-R5-02`), `V12.10.0`, `V12.11.0`, RLS policy/grants, `PermissionEnforcementFilter`, cấu trúc 15 permission hiệu lực/4 vai (không tạo role mới).

---

## 3. Luồng tích hợp chính

### 3.1. F1 — Điều hướng 2 tầng & tab nội màn (route-driven)

1. Người dùng mở `/apps/inventory/<screen>` (Core host phát route; shell inventory mirror vào router nội bộ; `screenFromUrl` map canonical 14 màn).
2. `InventoryNavComponent.groups()` lọc 5 nhóm theo permission; `activeScreen` xác định nhóm active → tầng 1 hiển thị 5 group button (`inventory-nav-group-btn-<group>`), tầng 2 hiển thị items nhóm active (`inventory-navbar-tab-<screen>`, `aria-current="page"`).
3. Bấm group → `navigate` tới màn đầu tiên được phép của nhóm; `onScreenChange` giữ `?warehouse=` với `KEEP_WAREHOUSE_SCREENS`; URL luôn là nguồn sự thật (F5/Back/Forward khôi phục; mobile panel mở bằng `?nav=1`).
4. Tab nội màn: `app-tab-strip` nhận `groups` hoặc `tabs`; consumer ghi param `?tab=`/`?report=`/`?auditTab=`; `InventoryListStateService` đọc/ghi query params; drawer tab đọc/ghi `?tab=`; không giữ trạng thái tab thuần signal.
5. Mobile `<768px`: panel off-canvas chỉ render khi `?nav=1`; chọn mục/Esc/backdrop → xóa `nav` (replaceUrl) + điều hướng; focus trap dùng shared util.

### 3.2. F2 — Home theo vai (không API mới)

1. `InventoryHomeScreenComponent` nạp `listWarehouses` (pageThrough hiện có; giữ vòng lặp không cố định size) + `getWorkspaceOverview(warehouseId)` theo `?warehouse=` (kiểm scope/forbidden như hiện tại).
2. `homeVariant()` tính theo permission (V4 → V3 → V2 → V1 → fallback `data-ops`) từ `InventoryPermissionService.has` (dựa token claim được Core cấp; backend vẫn là lớp chặn cuối).
3. Template render các khối theo thứ tự của variant (ma trận DES-UI §4), giữ nguyên ID canonical khối/thẻ/nút; V4 nút `size="lg"` primary + `min-h-12`; mọi biến thể dùng cùng nguồn `overview` (không bịa số).
4. Trạng thái: skeleton loading → content | empty (không có khối nào) | error + retry | forbidden warehouse + xóa ngữ cảnh; bấm thẻ/nút điều hướng `go(screen, query)` giữ `?warehouse=`; F5/Back/Forward giữ route/query.

### 3.3. F3 — Lưu vị trí kho trên bản đồ

```
User (V2, warehouse:manage) ──► Warehouse drawer (tab info, create/edit)
  1. Mở mục bản đồ → GET /api/v1/inventory/workspace/map-config (permission warehouse:read)
     → MapConfigDto {tile_url_template, tile_attribution, tile_attribution_url, max_zoom, geocoder_url, geocoder_enabled}
     (lỗi → banner i18n + ô nhập tay vẫn dùng; không hardcode URL)
  2. Khởi tạo Leaflet (bundle same-origin) trong khung map; L.tileLayer(config.tile_url_template, {maxZoom, attribution})
     - tileerror ≥ ngưỡng → trạng thái offline, dừng retry tự động, banner + nút retry thủ công
     - click bản đồ / kéo marker / nhập tay lat/lng / chọn kết quả Nominatim (nút Tìm, ≤1 req/s, timeout 8s)
       → đồng bộ ô lat/lng (6 chữ số), address (khi chọn kết quả/nhập tay), marker
  3. Lưu:
     - Create: POST /api/v1/inventory/warehouses  {..., latitude, longitude, address}
     - Edit:   PUT  /api/v1/inventory/warehouses/{id} {..., latitude, longitude, address, clear_location?}
       (1 request; backend tx.run tenant → validate → update → audit WAREHOUSE before/after → DTO)
  4. Backend trả WarehouseDto (có latitude/longitude/address) → UI cập nhật state/drawer; F5/GET đọc lại đúng
  5. Lỗi 400 field → inline tại field (slot cố định), focus field đầu, giữ dữ liệu; 403 → i18n không đổi dữ liệu
  6. Bản đồ offline/tile lỗi không chặn bước 3 (ô nhập tay hợp lệ vẫn lưu được)
```

- Audit `warehouseAuditMap` + after map thêm `latitude/longitude/address` (null khi clear) — dùng `InventoryAuditTrail` hiện có, không bảng mới.
- Tenant/RLS: `guard.requireWarehouse(tenantId, id)`; `tx.run(tenantId, ...)`; tenant ngoài phạm vi → 404/403 như hiện có; không nhận tenant client.
- Không có REST nội bộ nào cho map config; endpoint nằm trong module inventory resource hiện có.

### 3.4. F4 — Tạo lưới khu/kệ/ô (bulk)

```
UI wizard (stacked drawer, ?gridWizard=1)
  1. Nhập zone (chọn/tạo), racks (count/template), bins per rack (template), độ đệm
  2. Preview client: sinh mảng racks[]/bins[] (grid_row = hàng kệ; grid_col = cột ô) + đếm + cảnh báo trùng
     (so với racks/bins đã tải bằng pageThrough) + cảnh báo vượt limit (racks>100, bins>2000)
     - Nếu vượt limit/trùng → chặn Lưu; sửa input → preview lại (không gọi API khi chưa hợp lệ)
  3. Lưu: POST /api/v1/inventory/warehouses/{warehouseId}/locations/bulk
     { idempotency_key (UUID client/lần submit), zone_id | zone{...}, racks[...], bins[...] }
  4. Backend (LocationGridService, tx.run tenant, 1 transaction):
     a. Kiểm idempotency Redis key inv:bulk-loc:<tenant>:<wh>:<key>
        - tồn tại + hash trùng → trả response đã lưu (200)
        - tồn tại + hash khác → 409 INV_IDEMPOTENCY_CONFLICT
     b. Load warehouse + zone/racks hiện có (tenant + warehouse); validate toàn bộ:
        rỗng, limit, trim/length<=64, trùng mã trong request & DB, trùng vị trí lưới
        (tenant, zone, row, col, coalesce(level,0)), zone/rack thuộc warehouse, rack_code/rack_id,
        grid_row khớp rack.grid_row, grid_col/level >=1
     c. Có lỗi → ApiException 400/409 + errors[] (tối đa 50, field dạng racks[i].code/bins[j].grid_col)
        → rollback (không persist gì) → xóa/không lưu idempotency key
     d. Hợp lệ → persist zone (nếu tạo), racks, bins (UUID server); audit per entity;
        lưu response rút gọn vào Redis (best-effort); return 201 Single
        { zone, racks[], racks_created, bins_created }
  5. UI nhận 201 → đóng wizard, chọn zone vừa tạo, tải lại bins bằng pageThrough (page=0.., size=200)
     → dựng lưới grid_row×grid_col; toast thành công; F5/Back/Forward giữ ?tab=locations&view=grid&zone=
  6. Lỗi server (trùng/limit/validation) → map errors[] vào field wizard/preview (1 nơi, slot cố định)
     hoặc vùng global nếu không gắn field; giữ dữ liệu nhập; không tạo dở dang
```

- Thao tác ô lưới: click ô → chọn bin (`?gridBin=<binId>`), thanh hành động dùng `PATCH /bins/{id}/freeze` (mở `inventory-bin-freeze-drawer-panel` hiện có, bắt buộc lý do) và `PATCH /bins/{id}/default` (confirm hiện có); không thêm API xóa.
- Dữ liệu cũ `grid_* NULL`: không vào lưới; hiển thị danh sách phẳng riêng (fallback) và vẫn thao tác được qua API hiện có; tạo lưới mới không sửa/ghi đè bản ghi cũ (trùng mã → lỗi).

### 3.5. F5 — Chuỗi chiều cao bảng shared (footer cố định)

```
Layout root: h-dvh overflow-hidden flex flex-col
 └─ body: flex-1 flex min-h-0 (flex-col / lg:flex-row)
     ├─ aside (hidden lg:block khi mobile)  [settings/platform]
     └─ main: flex min-h-0 flex-1 flex-col overflow-hidden
         └─ Screen root:
             - màn bảng: flex min-h-0 flex-1 flex-col overflow-hidden
                 └─ app-table (flex min-h-0 flex-1 flex-col overflow-hidden)
                     ├─ header/toolbar/filter/tabs (shrink-0) [nếu nằm trong màn]
                     ├─ [scroll] min-h-0 flex-1 overflow-auto
                     │    └─ table > thead sticky top-0 + tbody (chỉ đây cuộn)
                     └─ [footer wrapper] shrink-0 [footerId]
                          └─ app-pagination (hiển thị tổng + size + prev/next, min-h-10)
             - màn không bảng: min-h-0 flex-1 overflow-y-auto (tự cuộn trong main)
```

- Inventory data-view hiện có header/filter/tabs + `inventory-table-scroll` + footer; đưa footer vào slot `[table-footer]` của `app-table` (`[footerId]="hostId() + '-footer'"`), giữ ID canonical; bỏ `min-height:30vh`, bỏ footer ngoài trùng ID.
- `app-pagination` default `size=100`, options `[20,50,100,200]`; UI gửi `size` tường minh tới API; backend default 20/MAX 200 giữ nguyên.

### 3.6. F6 — Validation một lỗi một nơi, không xô lệch

```
Người dùng submit drawer → client validate (field lỗi đầu tiên hoặc gửi server)
Server 400/409/422 envelope {code, params, errors:[{field, code, params}]}
  → InventoryErrorMapper.map(err) (i18n code/params; không message tiếng Việt)
  → applyError:
       fields.length > 0 ?
         YES: fieldErrors = {field: translated}; formError = ''; toast = không;
              focusFirstInventoryField(fieldOrder)
         NO : fieldErrors = {}; formError = translated err.code; toast = không (trong drawer)
  → Template:
       - field error: nằm trong slot cố định h-[18px] của app-sharp-* (không đổi chiều cao);
         aria-invalid="true", aria-describedby="<inputId>-error", errorId duy nhất
       - global error: nằm trong vùng cố định min-h-9 của drawer, đúng 1 lần; không lặp toast/inline
       - dữ liệu người dùng giữ nguyên; sửa field → xóa lỗi field tương ứng
```

- Thành công: toast success như hiện tại; lỗi ngoài form (tải danh sách, hành động không có vùng error) dùng toast/inline hiện có 1 nơi.
- Confirm summary: chỉ nhận global error (không lặp field/toast).

### 3.7. F7 — Refresh phiên, sliding & xoay vòng (shared → core/mobile → backend)

```
Request bất kỳ (core web / module UI / mobile) kèm Authorization Bearer access(15m)
  ├─ 200 → tiếp tục
  └─ 401 (không phải public/auth endpoint, chưa retry)
       → SessionRefreshService.refresh() [single-flight in-memory + navigator.locks]
           ├─ đọc openerp_refresh_token trong lock → POST /api/v1/auth/refresh (HttpBackend, không interceptor)
           │    Backend AuthService.refresh:
           │      parse JWT refresh (type, sub, session_id, jti) → Redis session active? absolute chưa hết?
           │      jti == current → rotate atomic (Lua/WATCH): new jti/refresh token, previous=old, rotatedAt=now,
           │          lastActiveAt=now, TTL = min(idle 8h, absoluteRemaining) → 200 {access, expires_in, refresh_token, refresh_expires_in, session_id}
           │      jti == previous && within grace 15s → replay current pair (200, không xoay thêm)
           │      khác/reuse → revokeSession + 401 AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED
           ├─ 200: lưu access + refresh_token mới + session_id; dispatch 'openerp:session-refresh'
           │       (AuthService core/mobile cập nhật tokenSignal/sessionIdSignal; permission service refresh)
           │       retry request gốc ĐÚNG 1 lần với token mới (HttpContextToken retried)
           │         └─ retry 200 → trả kết quả; retry 401/khác → không refresh lần 2
           └─ lỗi: xóa 4 key localStorage, dispatch 'openerp:session-expired',
                   redirect /login?expired=true&returnUrl=... MỘT lần (cờ redirecting + kiểm pathname)
                   ném lỗi 401 chuẩn
```

- Shared `ApiService.handleError` không còn clear/redirect 401; chỉ map lỗi.
- Core web `authInterceptor`: giữ nhánh impersonation; dùng coordinator; cập nhật signal qua sự kiện.
- Mobile `authInterceptor`: cùng luồng, lưu refresh token mới, gọi `auth.applyRefreshedSession(...)` cập nhật `tokenSignal`/`sessionIdSignal`; lỗi clear + về `/login?expired=true` một lần.
- Session cũ trong Redis (thiếu `currentRefreshJti`): chấp nhận refresh hợp lệ lần đầu để khởi tạo trạng thái rotation (không đá người dùng khi nâng cấp).
- TTL/absolute/grace đọc từ `openerp.auth.*` (`application.properties`/env); test dùng property ngắn, không hardcode.

### 3.8. F8 — Mobile settings/platform off-canvas

1. Mobile `<1024px` (`lg`): layout không render aside chiếm chỗ (`hidden lg:block`); `<main>` bắt đầu ngay dưới topbar.
2. Bấm `settings-mobile-nav-btn` / `platform-mobile-nav-btn` → `router.navigate([], {relativeTo, queryParams:{nav:'1'}, queryParamsHandling:'merge'})`; component theo dõi `ActivatedRoute.queryParamMap` → `navOpen = params.get('nav') === '1'`; mở `app-drawer side="start" panelId="settings-mobile-nav-panel"|"platform-mobile-nav-panel"` (focus trap/Esc/overlay sẵn).
3. Chọn mục trong `app-section-nav` → đóng drawer (xóa `nav` param, giữ các param khác) + routerLink điều hướng; F5 với `?nav=1` mở lại; Back/Forward khôi phục đúng.
4. Không đụng `mobile-nav-drawer` (topbar account/apps) — nút/nhãn/panel ID khác; desktop giữ nguyên rail/bar/drawer preference.

---

## 4. Ranh giới Core vs Plugin/Shared & Entity Registry

| Thành phần | Sở hữu | Ranh giới/ghi chú |
| :--- | :--- | :--- |
| Cột DB `warehouses/racks/bins` + logic vị trí/lưới | Module `inventory` | Không đưa vào Core; Core không đọc bảng inventory |
| `GET /workspace/map-config`, bulk grid, map/lưới UI | Module `inventory` | Endpoint dưới `/api/v1/inventory/**`; không tạo internal REST; config đọc `@ConfigProperty` |
| Entity `Warehouse`, `WarehouseRack`, `WarehouseBin` | Module `inventory` | Đăng ký `@RegisterEntity(moduleKey="inventory")`; field list cập nhật trong `V12.13.0`/startup registry |
| Auth/session/JWT/Redis session | Core (`core/security`, `modules/iam`) | Module không tự phát/verify refresh; chỉ gọi `/api/v1/auth/refresh`; `PermissionEnforcementFilter` là lớp chặn cuối |
| Shared refresh coordinator, `app-table`, `app-pagination`, `sharp-*`, `app-detail-list`, `entity-display`, `focus-trap`, `app-tab-strip` (groups) | `@shared` | Hạ tầng UI không nghiệp vụ; không phụ thuộc entity/DTO module; không thêm thư viện ngoài (trừ Leaflet trong module inventory) |
| Leaflet 1.9.x + CSS marker | Module `inventory` web (bundle) | Không đưa vào shared; ngoại lệ được duyệt ADR-S13-008; PM cập nhật rule |
| Settings/platform layout, module-admin/tenant/sample/document screens | Core web | Sửa layout/chuẩn shared, không thêm logic nghiệp vụ inventory; không đổi contract manifest Core |

---

## 5. Dữ liệu, RLS & Redis

- **PostgreSQL schema `public`:** chỉ thêm cột nullable (xem [DES-DB-S13-004](../db/04_DES-DB-S13-004_inventory_feedback_db.md)); không bảng mới; không đổi dữ liệu cũ; migration chạy bởi Flyway (`quarkus.flyway.migrate-at-start=true`, `schemas=public`); backup `npm run sme:backup` trước deploy; rollback app trước schema hoặc restore backup.
- **RLS:** bảng đã ENABLE+FORCE + policy `tenant_id = op_current_tenant()`; cột mới kế thừa policy/grant table-level; `openerp_app` không owner/BYPASSRLS (giữ invariant check `V12.11.0`); test 2 tenant chứng minh cô lập cả tọa độ/lưới/bulk.
- **Redis keys & TTL:**

| Key | Nội dung | TTL | Ghi chú |
| :--- | :--- | :--- | :--- |
| `session:<sessionId>` | JSON `SessionInfo` mở rộng (rotation/absolute/lastActive) | `min(idle 8h, absoluteRemaining)` | Cập nhật atomic khi rotate; xóa khi reuse/logout/absolute hết |
| `user:<userId>:sessions` | Set sessionId | ≥ absolute / cập nhật khi refresh/thu hồi | Dọn id hết hạn khi đọc |
| `inv:bulk-loc:<tenantId>:<warehouseId>:<idempotencyKey>` | JSON `{requestHash, response}` | 24h (cấu hình) | Chỉ lưu khi bulk thành công; không cache lỗi; mất key → unique DB chặn trùng |
| `inventory:...` policy/reservation/lock keys hiện có | Giữ nguyên | — | Không đổi |

- Không cache dữ liệu tenant ngoài tenant context; không ghi token/PII vào log; access log nginx chỉ `$uri` (giữ).

---

## 6. Hợp đồng API & lỗi (tóm tắt)

- Đúng 4 khuôn mẫu [api_standards.md](../../../../../.agents/rules/api_standards.md); chi tiết endpoint/DTO/enum/error/ResponseKey tại [DES-API-S13-004](../api/04_DES-API-S13-004_inventory_feedback_api.md).
- Endpoint mới/đổi chính:
  - `POST /warehouses` + `PUT /warehouses/{id}`: thêm `latitude/longitude/address/clear_location` additive; `WarehouseDto` thêm `latitude/longitude/address`.
  - `GET /api/v1/inventory/workspace/map-config`: Single `INV_MAP_CONFIG_SUCCESS`, `inventory:warehouse:read`.
  - `POST /api/v1/inventory/warehouses/{id}/locations/bulk`: Single 201 `INV_LOCATION_BULK_CREATED`, `inventory:warehouse:manage`; lỗi `errors[]` field item.
  - `POST /warehouses/{id}/zones`: JSON `CreateZoneRequest` ưu tiên, fallback query params.
  - `POST /api/v1/auth/refresh`: response additive `refresh_token`, `refresh_expires_in`, `session_id`; code/errors giữ nguyên.
  - List APIs hiện có: giữ default `size=20`/`MAX=200`; UI gửi `size` tường minh; DTO thêm tên additive.
- Mã lỗi mới: `INV_COORDINATES_PAIR_REQUIRED`, `INV_COORDINATES_OUT_OF_RANGE`, `INV_ADDRESS_TOO_LONG`, `INV_LOCATION_BULK_LIMIT_EXCEEDED`, `INV_LOCATION_GRID_POSITION_DUPLICATE`, `INV_IDEMPOTENCY_CONFLICT`, `INV_VALIDATION_MAX_LENGTH`; tất cả có key i18n `vi`/`en`, `message` tiếng Anh kỹ thuật, không hardcode tiếng Việt trong `errors`.
- Tenant/module: `MODULE_DISABLED_FOR_TENANT` 403 giữ nguyên từ Core/module guard; thiếu permission → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`/`INV_FORBIDDEN` như hiện hành.

---

## 7. Cấu hình, triển khai & giới hạn

### 7.1. Cấu hình mới (application.properties/env)

| Property | Env | Mặc định |
| :--- | :--- | :--- |
| `openerp.inventory.map.tile-url-template` | `INVENTORY_MAP_TILE_URL_TEMPLATE` | `https://tile.openstreetmap.org/{z}/{x}/{y}.png` |
| `openerp.inventory.map.tile-attribution` | `INVENTORY_MAP_TILE_ATTRIBUTION` | `© OpenStreetMap contributors` |
| `openerp.inventory.map.tile-attribution-url` | `INVENTORY_MAP_TILE_ATTRIBUTION_URL` | `https://www.openstreetmap.org/copyright` |
| `openerp.inventory.map.max-zoom` | `INVENTORY_MAP_MAX_ZOOM` | `19` |
| `openerp.inventory.map.geocoder-url` | `INVENTORY_MAP_GEOCODER_URL` | `https://nominatim.openstreetmap.org/search` |
| `openerp.inventory.map.geocoder-enabled` | `INVENTORY_MAP_GEOCODER_ENABLED` | `true` |
| `openerp.auth.access-token-ttl-seconds` | `AUTH_ACCESS_TOKEN_TTL_SECONDS` | `900` |
| `openerp.auth.refresh-idle-ttl-seconds` | `AUTH_REFRESH_IDLE_TTL_SECONDS` | `28800` |
| `openerp.auth.refresh-absolute-ttl-seconds` | `AUTH_REFRESH_ABSOLUTE_TTL_SECONDS` | `604800` |
| `openerp.auth.refresh-rotation-grace-seconds` | `AUTH_REFRESH_ROTATION_GRACE_SECONDS` | `15` |
| `inventory.bulk-location.idempotency-ttl-seconds` | `INVENTORY_BULK_LOCATION_IDEMPOTENCY_TTL_SECONDS` | `86400` |

### 7.2. Deploy/CSP/bundle

- nginx `deployments/docker/web/nginx.conf`: **không bật CSP** trong Rework 5; giữ `Cache-Control no-cache` cho `/modules/*/main.js` để module UI nhận interceptor shared mới; hướng dẫn CSP (host tile/geocoder, `style-src 'unsafe-inline'` cho Leaflet) vào deployment guide (PM `TASK-782`); không thêm service/container.
- `leaflet@^1.9.4` + `@types/leaflet` trong `src/frontend/web/package.json` (Dev cập nhật lockfile); CSS Leaflet global project `inventory-plugin`; asset `/modules/inventory/map-tile-offline.svg`; nâng budget `angular.json` (warning 1.4MB/error 2MB dự kiến, đo lại).
- **Không** lưu token/URL geocoder có token; OSM/Nominatim ngoài chịu chính sách công khai; fallback nhập tay đảm bảo nghiệp vụ không phụ thuộc mạng.

---

## 8. Phụ thuộc & thứ tự triển khai

1. Shared (`@shared`) trước: table/footer/pagination/100, sharp-* error slot, tab-strip groups, detail-list, entity-display, focus-trap, SessionRefreshService, authHeaderInterceptor/ApiService; export build.
2. Backend: migration `V12.13.0` → entity/registry → DTO/ResponseKey/ErrorCode → MasterData/Workspace/LocationGrid/Enricher/Report → auth session → test PG/Redis thật.
3. Plugin inventory web: API models, nav/home, map, lưới/wizard, data-view/footer/100/code_name/error/detail, i18n, Leaflet.
4. Core web + module khác + mobile: layouts/off-canvas/height chain, consumers shared table/pagination, core auth interceptor/AuthService, mobile interceptor/AuthService/default size.
5. QA (`TP/TR` canonical, ảnh E2E), PM rule/guides (`TASK-782`), `REV-S13-006`.

Ràng buộc: Dev không sửa contract dùng chung ngoài DES này; nếu phát hiện thiếu contract phải quay lại PM/Architect, không tự mở rộng scope.

---

## 9. Consumer/regression & kế hoạch kiểm chứng

| Hạng mục | Kiểm chứng backend (PG/Redis thật) | Kiểm chứng browser Dual-Mode (`1440×1000`, `390×844`) |
| :--- | :--- | :--- |
| Migration/Entity Registry/RLS | Flyway chạy trên PG thật; constraint/unique reject; 2 tenant cô lập; `sys_entity_registry` field list chứa field mới; 0 DDL runtime | — |
| Vị trí kho/map-config | POST/PUT/clear/validation/403/audit; env override map-config | Mở drawer kho tạo/sửa/xem; click/kéo/nhập tay/tìm thủ công/xóa/lưu/F5; chặn tile → fallback lưu được; 0 console.error |
| Bulk/lưới | Bulk thành công, trùng mã/vị trí, limit, empty, 403, tenant, idempotency replay/conflict, Redis mất key, audit, pageThrough bins | Wizard preview/trùng/limit/lưu/F5; lưới kệ×ô, chọn ô, khóa/mở/mặc định; fallback danh sách cũ; mobile cuộn khung `overflow=0`, touch >=40px |
| Shared table/footer/100 | Test API default 20 + explicit size=100 với >100 bản ghi (total_items/total_pages) | Inventory + module-admin + tenant-list + sample-record + document-template (và 1–2 module khác): footer hiện, chỉ tbody cuộn, default 100, options, URL/F5/Back, context menu/cột |
| Mã+tên | Enrich batch (số query không tăng theo dòng), fallback tên rỗng, tenant | Bảng/detail/home/picker không chỉ mã/UUID; tooltip; mobile không tràn |
| Lỗi/không shift | Contract errors[] giữ nguyên | Drawer warehouse/SKU/location (+ các drawer rà): lỗi field inline 1 nơi, global 1 nơi, đo chiều cao không đổi, không ID trùng, focus/aria |
| Detail spacing | — | 9 nhóm màn chi tiết Desktop/Mobile; không gap-0.5/label:; 0 tràn |
| Nav/tab/home vai | — | 5 nhóm 2 tầng, tab 2 tầng keyboard/URL; 4 vai layout khác nhau; fallback; mobile `?nav=1` |
| Session | `AuthSessionRotationTest` (TTL/sliding/absolute/rotation/grace/reuse/logout/tenant, session cũ) | Core web + module inventory: access hết hạn tự refresh 1 lần, nhiều request đồng thời 1 refresh, refresh lần 2 thành công, refresh lỗi → login 1 lần không loop; mobile tokenSignal; 0 console.error |
| Mobile layout | — | Settings/platform mobile ẩn menu, nút >=40px, `?nav=1` F5/Back/Forward, Esc/overlay/chọn mục, focus trap; desktop regression |
| Hồi quy chung | Không H2/mock; không REST/gRPC/Kafka nội bộ; 0 `.spec.ts` | 0 raw key/emoji, i18n 4 file parity, stable ID duy nhất, ảnh E2E trong 1 TR canonical |

---

## 10. Rủi ro còn lại & điểm mở

- Rủi ro chính đã ghi tại [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) §5; các điểm cần khách hàng xác nhận tại SOL §6 và ADR-S13-008/009/010 (TTL, mẫu mã/limit lưới, provider tile, CSP, localStorage, `reserveErrorSpace` mặc định, phạm vi QA “tất cả bảng”).
- Chưa kiểm chứng runtime: tất cả hành vi map/tile/network, migration trên DB thật, rotation/reuse Redis, layout mobile, hiệu năng 100 dòng/2000 bin — QA/Dev thực thi sau gate DES; không Pass khống.

### 10.1. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Kiến trúc tích hợp Rework 5: sơ đồ thành phần, bất biến, bản đồ ảnh hưởng, 8 luồng (nav/tab, home vai, map location, bulk grid, table height chain, error flow, session refresh/rotation, mobile off-canvas), ranh giới Core/plugin/shared, RLS/Redis/config, thứ tự triển khai & kiểm chứng | Draft — In Review (`Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |
