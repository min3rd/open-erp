# Hướng Dẫn Phát Triển: Plugin Inventory (Sprint 13)

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi | DEV-GUIDE-INV-001 / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Draft — **0.6** — 2026-12-21 (addendum follow-up 2 đợt 2 — `BUG-787` module host `#module-screen-host-mount` `overflow-auto` + sửa cuộn office-webapp/workflow/form; giữ lịch sử 0.5 — `settings-layout` rail `md` 768–1023px, footer viewport thấp, map provider Esri/Photon + bỏ link OSM, list query keys tránh reload thừa; 0.4 Rework 5) |
| Owner / reviewer | `sdlc-pm` / Self-reviewed, reviewer độc lập `Pending` |
| Đầu vào | `SOL-S13-001` 0.1 · `ADR-S13-001..003` 0.1 · `DES-ARCH/DB/API/UI-S13-001` 0.1 · `FEAT-75`, `TASK-652..661` · [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](../sprints/sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0 · [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API-S22-001](../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) 1.0 |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** `inventory` là module in-process trong backend duy nhất (`ModuleKey` = `inventory`), dùng schema thống nhất `public` + `tenant_id` + RLS fail-closed (V12.10.0 gộp 25 bảng inventory + trigger; V12.11.0 RLS/grant/view), PU `pu-inventory` trỏ `<default>` + GUC/role transaction-local, API trực tiếp `/api/v1/inventory/**` (bỏ `/api/v1/plugins/runtime/inventory/...`), giao tiếp liên module in-process qua package `api/`/outbox (`module_outbox_events`). `plugin.json`, `migrations/`, `deploy/Dockerfile`, `META-INF/resources` trong `plugins/inventory` là lịch sử Sprint 13 — không dùng runtime và không ghi đè (111 file working tree Sprint 13 giữ nguyên). Chi tiết kiến trúc đích: [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0, [create_new_module_guide.md](create_new_module_guide.md). Code chuyển đổi Sprint 22 đang triển khai — chưa QA Pass.

---

## 1. Cấu trúc module

| Đường dẫn | Vai trò |
| :--- | :--- |
| `plugins/inventory/pom.xml`, `plugin.json` | Module Maven lib in-process; `plugin.json` schema 2.2 là manifest **lịch sử** (không đọc runtime trong monolith) |
| `plugins/inventory/migrations/V1.0.0..V1.0.6*.sql` | Lịch sử DDL tenant schema; nguồn gộp sang `src/backend/src/main/resources/db/migration/V12.10.0__inventory_module_schema.sql` + RLS/trigger ở V12.11.0 |
| `plugins/inventory/src/main/java/.../entity` | 25 `@Entity` + `@RegisterEntity(moduleKey="inventory", schema="public")` |
| `plugins/inventory/src/main/java/.../repository` | 25 `PanacheRepositoryBase` gắn `@PersistenceUnit("pu-inventory")` |
| `plugins/inventory/src/main/java/.../service/InventoryPostingService` | Đường ghi duy nhất vào sổ cái; `FOR UPDATE`, 5 chỉ số, AVCO, lineage/outbox (`ModuleEventPublisher`/`module_outbox_events`) |
| `plugins/inventory/src/main/java/.../resource` | JAX-RS resource `/api/v1/inventory/**`, `@RequirePermission`, tenant từ `TenantContext` (đã xác thực; RLS fail-closed) |
| `plugins/inventory/src/main/java/.../api` | 13 enum domain, `InventoryErrorCode`, `InventoryResponseKey` (kèm `Json`) + interface/port công bố cho module khác nếu cần |
| `plugins/inventory/web/src/app` | Module Angular Web: shell, data-view sticky, screens, drawer, state service; build ra `dist/modules/inventory` (`scripts/build-web-sme.mjs`) |
| `plugins/inventory/src/main/resources/META-INF/resources` | Bundle UI + i18n lịch sử Sprint 13 — **không bị xóa/ghi đè**, backend không serve trong monolith |

Đăng ký module trong `plugins/pom.xml` + phụ thuộc `classifier=lib` ở `src/backend/pom.xml` + `ModuleRegistry` (Core), project Angular trong `src/frontend/web/angular.json` (output `dist/modules/inventory`), mapping build trong `scripts/build-web-sme.mjs`.

---

## 2. Chạy build và test

```bash
mvn -f plugins/pom.xml -pl inventory -am -DskipTests package
mvn -f plugins/pom.xml -pl inventory test
node scripts/link-plugin-node-modules.mjs
npm run inventory:ui:build
node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory
```

Môi trường test thật: PostgreSQL `localhost:5432/openerp_test_s13` (`openerp`/`openerp_dev_password`), Redis `localhost:6379` (`openerp_redis_password`). Tuyệt đối không dùng H2 hay repository giả cho luồng chính. Không viết `.spec.ts`.

---

## 3. Một request đi qua code thế nào

1. Request đi trực tiếp tới resource `/api/v1/inventory/...` (không qua PluginRuntimeGatewayResource — đã bỏ theo ADR-S22-001): `TenantGucFilter` mở JTA transaction + GUC/role, `ModuleAccessFilter` kiểm `tenant_modules.module_key='inventory'` ACTIVE (nếu tắt → `403 MODULE_DISABLED_FOR_TENANT`, params `module=inventory`) và nạp `TenantContext`, SDK `PermissionEnforcementFilter` kiểm `@RequirePermission`.
2. Resource kiểm tra `@RequirePermission`, lấy `tenantId` từ `TenantContext`; không đọc tenant từ tham số client.
3. `InventoryPermissionGuard` áp scope kho/chi nhánh; thiếu quyền trả `403 INV_WAREHOUSE_FORBIDDEN` hoặc `SOD_VIOLATION`.
4. Service biên dịch request DTO `record`, gọi `InventoryPostingService` nếu có biến động tồn.
5. `InventoryPostingService` khóa `FOR UPDATE` theo thứ tự cố định `(tenant, warehouse, sku, lot)`, cộng Redis lock/idempotency, ghi một dòng ledger append-only, cập nhật `stock_balances` trong cùng transaction (schema `public`, RLS fail-closed), phát outbox in-process (`ModuleEventPublisher`) và audit.
6. Resource bọc kết quả bằng `ApiResponse.success/successPaged/successList`; mọi key lấy từ `InventoryResponseKey`, mã lỗi từ `InventoryErrorCode`. Dữ liệu enrich từ org/catalog/employee/workflow/form lấy qua interface `api` in-process của module sản xuất (không REST/gRPC/Kafka nội bộ; module nguồn tắt → xử lý theo DES-API).

---

## 4. Quy ước bắt buộc

- Enum Java và TypeScript khớp 1-1 (13 enum, xem `DES-API-S13-001` §5). Enum domain hiện đặt tại `plugins/inventory/web/src/app/core/inventory.enum.ts`; nếu dùng lại trên Mobile phải chuyển lên `@shared/enums` (xem rủi ro §6).
- DTO là `record`, `@JsonProperty` dùng constant, cấm `Map<String,Object>` cho payload nghiệp vụ.
- Mọi response trả `code` `UPPER_SNAKE_CASE` theo 4 khuôn mẫu; message tiếng Anh kỹ thuật, tiếng Việt nằm ở i18n Frontend.
- Không gọi REST/gRPC/Kafka nội bộ giữa module/Core (đã bỏ theo ADR-S22-002); giao tiếp in-process qua interface `api/` của module sản xuất hoặc outbox `module_outbox_events`; đọc module khác qua API công bố (không import entity/repository/service nội bộ); phải `pageThrough`/phân trang chuẩn, cấm cố định `size=100`.
- Dữ liệu trong schema `public` + `tenant_id` + RLS fail-closed; PU `pu-inventory` chỉ chạy trong JTA transaction có GUC/role `openerp_app`; entity đăng ký `@RegisterEntity(moduleKey="inventory")`.
- UI: template `.html` riêng, `@shared/*`, stable ID `inventory-<screen>-<element>[-<key>]`, filter/sort/column/page đồng bộ URL, drawer thay Modal, touch `>= 40px`, Zero-Emoji, i18n `vi/en` đầy đủ.
- Không hardcode URL frontend trong backend; dùng `@ConfigProperty`.

---

## 5. Trạng thái triển khai và việc tiếp theo

| Phần | Trạng thái |
| :--- | :--- |
| Backend P0 (AC-01..15, AC-17 API, AC-20 backend, AC-21 SoD/audit) | Code xong; 11 test PASS trên PG/Redis thật |
| UI Web (10 route, data-view sticky, 7 màn hình, audit drawer) | Build PASS; một số thao tác vẫn To Do |
| Mobile Ionic `inventory-m-*` | To Do |
| AC-16, AC-17 workflow, AC-21 workflow/drawer, AC-22, AC-23 | P1 — chừa contract/hook, không code, không tính Done |
| Scheduler giải phóng giữ hàng quá hạn, Kafka drain outbox | Hook có sẵn, chưa wired |
| Scope `warehouse_ids` đầy đủ | `TenantContext` SDK mới có `branchIds()`; cần Core bổ sung projection |
| Dual-Mode browser | Blocked do Flyway checksum trên `openerp_dev`; xem `TR-S13-001` 1.1 §8 |

---

## 6. Rủi ro khi tiếp tục

1. UI build ghi đè `META-INF/resources/i18n`: kiểm tra parity 318/318 sau mỗi lần build.
2. `InventoryAuditTrail` từng thiếu import gây build fail (BUG-341 High, đã Resolved + retest Pass); giữ log trong TR.
3. Đồng bộ baseline: một edit sửa BUG-341 đi vào working tree ngoài handoff dev chính thức; PM đã đối chiếu và freeze tại ngưỡng cuối ngày 2026-12-15.
4. Contract path/field giữa UI và backend chưa được kiểm chứng trong host thật do browser Blocked; cần chạy Dual-Mode ngay sau khi sửa môi trường.

---

## 7. Cập nhật Rework 4 (2026-12-19 — QA `TR-S13-001` 7.0 Pass)

- **Phạm vi UI/UX Rework 4:** 4 vai nhân sự (V1 Quản trị hệ thống, V2 Quản trị kho, V3 Quản lý vận hành kho, V4 Nhân sự vận hành kho) + vai phủ định NEG; landing/task inbox theo permission (`InventoryPermissionService`, không hardcode role); màn mới `home`, `policy`, `audit`; 14 route canonical + alias; component mới trong `plugins/inventory/web/src/app/**`; i18n 6 file parity 996 key (`plugins/inventory/web/src/i18n/{vi,en}.json`, `src/main/resources/META-INF/resources/i18n/{vi,en}.json`, mirror `src/frontend/web/public/i18n-inventory/{vi,en}.json`; sync bằng `node scripts/sync-inventory-i18n.mjs`).
- **Quy ước code UI Rework 4:** component luôn tách `.html`; 0 inline template, 0 `.spec.ts`, 0 emoji, 0 raw key/UUID/ISO; stable ID theo `DES-UI-S13-002` §8 (`inventory-navbar-tab-<screenKey>`, `inventory-<idPrefix>-list-table`, `inventory-<domain>-drawer-panel`, `inventory-toast-*`); form dùng helper `focusFirstInventoryField`/`focusInventoryElement` (`app/core/inventory-confirm-escape.ts`) để focus trường lỗi đầu sau validate/API lỗi; `compositeRowKeys` (`inventory-data-view.component.ts`) bảo đảm row/cell/action `#id` duy nhất tuyệt đối kể cả khi nhiều dòng trùng nội dung (Aging nhiều kho cùng SKU/lô/bucket/số lượng), giữ canonical ID cho XNT/warehouse/stock/receipt; shell nghe `popstate` đồng bộ router trong scope plugin (không sửa Core/shared).
- **Backend Rework 4 (additive, không migration):** giữ `V12.12.0` (79 migration); bổ sung logic QC receipt chỉ `POSTED` khi hết dòng `PENDING` (dòng non-PENDING → `409 ERR_VOUCHER_INVALID_STATE` params `line_id`/`qc_status`), backorder cho cả nhánh QC, reversal theo ledger entry gốc cho phiếu xuất/nhập, chặn đảo âm `422 ERR_REVERSAL_WOULD_NEGATIVE`; 15 permission hiệu lực, `inventory:stock:write` legacy không enforce; không thêm REST/gRPC/Kafka nội bộ, không thêm bảng/cột.
- **Kiểm thử & bằng chứng:** `mvn -f plugins/pom.xml -pl inventory test` chạy trên PostgreSQL thật `openerp_test_s13_r4` + Redis thật index 1 (cấm H2/mock) → **39 tests / 0 fail / 0 error / 0 skip** (12 test class); `InventoryContractTest` 4/0; QA browser Dual-Mode Desktop `1440×1000` + Mobile `390×844` kiểm 29 flow/171 bước (170 Pass/1 Not Run), 20/20 AC P0 Pass, 0 Critical/High mở; ảnh/evidence `08_testing/evidence/rework4-2026-12-18/retest2/`; chi tiết `TR-S13-001` 7.0 §15 + [user guide 2.0](../06_user_guides/sprint_13_inventory_user_guide.md).
- **Tài liệu liên quan:** [DES-UI-S13-002](../sprints/sprint_13_plugin_inventory/06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 · [TRACE-S13-001](../sprints/sprint_13_plugin_inventory/06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 · [REV-S13-005](../sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0 · [README Sprint 13](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) §10.14. Ghi chú Plugins 0.3: phần giới hạn Sprint 13 ở các mục trên chỉ là lịch sử; trạng thái hiện hành theo TR 7.0. Reviewer độc lập/khách hàng **Pending**.

---

## 8. Cập nhật Rework 5 (2026-12-19 — 10 yêu cầu người dùng, `FEAT-86`, `AC-S13-005-01..12`)

> Thiết kế nguồn: [SOL-S13-003](../sprints/sprint_13_plugin_inventory/05_solutions/10_SOL-S13-003_inventory_feedback_solution.md), [ADR-S13-008](../sprints/sprint_13_plugin_inventory/05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md), [ADR-S13-009](../sprints/sprint_13_plugin_inventory/05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md), [ADR-S13-010](../sprints/sprint_13_plugin_inventory/05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md), `DES-ARCH/DB/API/S13-003/004`, [DES-UI-S13-003](../sprints/sprint_13_plugin_inventory/06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md), `TRACE-S13-001` 0.3. Bằng chứng QA: `TR-S13-001` bản 8.0 (§18).

### 8.1. Shared UI (`src/frontend/shared/**`) — chuẩn dùng chung toàn web

- **Table/footer cố định (`BUG-762`)**: `app-table` root `flex min-h-0 flex-1 flex-col overflow-hidden`; vùng cuộn trong `min-h-0 flex-1 overflow-auto app-table-scroll` (input `scrollId`, `scrollClass`); footer chiếu qua slot `[table-footer]` + input `footerId`; CSS dùng `has-[[table-footer]]:` để consumer cũ không có footer không đổi giao diện. Consumer bọc height chain root → main → table; `app-pagination` đặt **bên trong** `[table-footer]`, chỉ tbody cuộn.
- **Mặc định 100 bản ghi/trang (`REFACTOR-31`)**: `app-pagination` default `size=100`, `pageSizeOptions=[20,50,100,200]`; `PATH_LIST_DEFAULTS.pageSize=100`; route list mặc định size 100. UI gửi `size` tường minh; **backend giữ mặc định 20/`MAX_PAGE_SIZE=200`** (phân trang chuẩn, không fix cứng `size=100` trong service/pageThrough — điều 25 `AGENTS.md`).
- **Lỗi form một nơi, không xô lệch (`BUG-764`)**: `sharp-input`/`sharp-select`/`sharp-textarea`/`app-date-field`/`app-month-field` nhận `error`, `errorId`, `reserveErrorSpace=true` → slot lỗi cố định `h-[18px]`, `role=alert`, `aria-invalid`/`aria-describedby`; mỗi lỗi chỉ hiển thị 1 nơi (inline field hoặc global slot cố định), bỏ toast lỗi form trùng, focus trường lỗi đầu; không tạo ID lỗi trùng.
- **Khoảng cách chi tiết (`BUG-761`)**: `app-detail-list` (`listId`, `columns=1|2`, `<dl>` `gap-x-4 gap-y-1.5`) + `app-detail-item` (`labelKey`, `value`, `valueId`, `itemId`, `mono`, `valueTitle`, `emptyKey='COMMON_EMPTY_VALUE'`); label 11px muted, value 12px ink, gutter 12/16px, rỗng hiển thị `—`.
- **Nhãn mã + tên (`BUG-763`)**: `entityLabel(code?, name?)` trong `shared/utils/entity-display.ts` → `mã - tên` (fallback mã/tên, không lặp khi trùng); UI dùng các trường DTO additive `sku_name`, `warehouse_name`, `bin_name`, `zone_name`, `rack_name`, `lot_no`, `current_warehouse_name`… thay vì chỉ mã.
- **Tab 2 tầng (`TASK-775`)**: `app-tab-strip` hỗ trợ `groups` (`TabGroup`/`TabItem`): tầng 1 `hostId-groups`/`hostId-group-<id>`, tầng 2 `hostId-tabs`/`tabIdPrefix-tab-<id>`; group active suy từ `activeId`; Arrow/Home/End 2 tầng; giữ chế độ 1 tầng khi không truyền `groups`.
- **Phiên (`BUG-765`)**: `SessionRefreshService` (`shared/services/session-refresh.service.ts`) single-flight + `navigator.locks('openerp-session-refresh')`, gọi `POST {apiBase}/api/v1/auth/refresh` qua `HttpBackend` (không qua interceptor), lưu `access_token`/`refresh_token` (rotation)/`session_id`, phát `openerp:session-refresh`; lỗi → xóa 4 key + `openerp:session-expired` + redirect `/login?expired=true&returnUrl=...` đúng 1 lần. `authHeaderInterceptor` (shared) gắn Bearer/`X-Session-Id`, 401 non-public/auth → refresh rồi retry **đúng 1 lần** (`AUTH_RETRIED`); `ApiService` không còn tự clear session khi 401. Mobile có interceptor riêng cùng cơ chế (Web Locks + event + Router `expired=true`).
- **Mobile off-canvas (`BUG-766`, cập nhật `BUG-782`)**: `settings-layout` chuyển đồng bộ breakpoint rail/menu từ `lg` → `md` (≥768px hiện rail thu gọn/menu layout tổng; <768px off-canvas `?settingsNav=1`); `platform-layout`/`platform-topbar` vẫn dùng `lg` (chưa đổi vì `platform-topbar` ngoài write scope follow-up 2 — ghi nhận cho vòng sau); nút `settings-mobile-nav-btn`/`platform-mobile-nav-btn`, panel `settings-mobile-nav-panel`/`platform-mobile-nav-panel` (`zIndex=60`, `side=start`) điều khiển bằng query param `?nav=1` (URL-driven, F5/Back/Forward), focus trap/Esc/overlay.
- **`focus-trap.ts`** dùng chung cho drawer/nav mobile (`getFocusableElements`, `focusFirstElement`, `trapTabKey`); `sharp-button` bổ sung `ariaExpanded`/`ariaControls`/`ariaCurrent`.

### 8.2. Inventory web (`plugins/inventory/web/src/app/**`)

- **Điều hướng 2 tầng (`TASK-775`)**: `inventory-nav.component` 5 nhóm desktop (`inventory-nav-group-btn-<group>`, `inventory-navbar-items`, `aria-current`, ẩn nhóm rỗng) + mobile accordion trong panel `?nav=1` (`inventory-navbar-mobile-panel`, `inventory-navbar-mobile-group-toggle-<group>`/`-group-body-<group>`); tab nội màn 2 tầng: warehouse (`general:[info]`/`space:[locations]`), audit (`history:[timeline,approval]`/`detail:[diff,lineage]`), lots/reports; trạng thái URL `?tab`/`?auditTab`/`?report`.
- **Home theo vai (`TASK-776`)**: `inventory-home-screen.component` chọn biến thể theo ma trận permission, ưu tiên `action-first` (V4) → `data-ops` (V3) → `data-master` (V2) → `data-admin` (V1) → fallback `data-ops`, gắn `data-home-variant`; V4 đặt khối nút lớn highlight `inventory-home-v4-actions` (`min-h-12`/≥48px mobile, ≥56px desktop) + “Việc của tôi” lên đầu; V1 có `inventory-home-v1-health-title`; thứ tự khối theo `DES-UI-S13-003` §3.2.
- **Bản đồ kho (`TASK-777`, cập nhật `BUG-784`)**: `components/inventory-warehouse-map.component.{ts,html}` dùng Leaflet 1.9.4 bundle same-origin (không CDN; `allowedCommonJsDependencies:["leaflet"]`, CSS trong `angular.json`), config từ `InventoryApiService.getMapConfig()` → `GET /api/v1/inventory/workspace/map-config`; provider mặc định **Esri ArcGIS World Street Map** (`https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}`, attribution text Esri) + geocoder **Photon** (`https://photon.komoot.io/api/`), override qua `openerp.inventory.map.*`/`INVENTORY_MAP_*`; `runSearch()` không gửi `format=jsonv2` cho Photon, parse cả GeoJSON Photon (`features[].geometry.coordinates [lon,lat]`) lẫn mảng Nominatim cũ, cache kết quả theo query (50 entries), lọc `HttpEventType.Response` trước `timeout(8000)` khi gọi `HttpBackend` (không gửi Bearer), cooldown 1s, tối đa 5; chọn/kéo/nhập tay/chọn kết quả/xóa (`clear_location=true`); read-only chỉ marker + hint i18n `inventory.warehouse.map.read_only_hint` (V1), hint chọn trực tiếp `inventory-warehouse-map-pick-hint`; tile lỗi/offline → banner + retry + vẫn nhập tay/lưu; attribution chỉ text, **không còn link `<a target="_blank">` mở OpenStreetMap**; ID `inventory-warehouse-drawer-input-latitude/-longitude/-address`, `-btn-clear-location`, `-btn-search-location`, `-inventory-warehouse-map-pick-hint`, `-inventory-warehouse-map-readonly-hint`… (chi tiết DES-UI §4).
- **Lưới khu/kệ/ô (`TASK-778`)**: `inventory-location-grid.component` + `inventory-location-grid.util.ts` (lưới CSS kệ×ô, chọn ô, khóa/mở khóa qua drawer freeze hiện có, đặt mặc định, xem chi tiết); `inventory-location-grid-wizard.component` (stacked drawer, preview token `{zone}/{rack}/{index}/{index:N}`/alias, giới hạn 100 kệ/2.000 ô, kiểm trùng mã/vị trí, gọi bulk API, `idempotency_key` UUID client tái sử dụng khi retry cùng payload) ; trạng thái URL `?view=grid|list&zone=&gridBin=&gridWizard=1`; dữ liệu cũ `grid_* NULL` fallback list; `pageThrough` bins `size=200` tới `total_pages`, dừng + báo giới hạn nếu >10.000.
- **Hiển thị mã + tên (`BUG-763`)**: `InventoryApiService`/DTO additive nhận tên; `inventory-display.util.ts` (`codeNameLabel`, `formatCoordinate`, `validateLocationFields`, `validCoordinatePair`); cột `code_name` 2 dòng + tooltip; picker kho/SKU/lô/bin hiển thị mã + tên.
- **Chi tiết & lỗi form (`BUG-761`, `BUG-764`)**: các drawer/summary dùng `app-detail-list/item`; bỏ toast lỗi form; lỗi field → slot 18px + focus field đầu; lỗi không map field → global slot cố định (`min-h-9`); confirm-summary slot `min-h-5`; xóa ID trùng `inventory-sku-uom-base-error` (giữ ID control `inventory-sku-drawer-input-base-uom-code-error`).
- **i18n**: `plugins/inventory/web/src/i18n/{vi,en}.json` 1.099 key mỗi file; mirror `src/frontend/web/public/i18n-inventory/{vi,en}.json` 1.099 (đồng bộ bằng `node scripts/sync-inventory-i18n.mjs`); backend `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` 1.003 key (thêm 7 key lỗi mới). Không thêm key rỗng/trùng; Zero-Emoji.

### 8.3. Backend Rework 5 (`TASK-779`)

- **Migration & entity**: `V12.13.0__inventory_feedback_columns.sql` (xem deployment guide §8.1); `Warehouse` (+`latitude`, `longitude`, `address`), `WarehouseRack` (+`gridRow`), `WarehouseBin` (+`gridRow`, `gridCol`, `gridLevel`) đã cập nhật `@RegisterEntity.fields` (`module_key="inventory"`); vẫn schema `public` + `tenant_id` + RLS fail-closed, không thêm bảng.
- **API mới/additive**:
  - `GET /api/v1/inventory/workspace/map-config` (`inventory:warehouse:read`, 200 `INV_MAP_CONFIG_SUCCESS`, `data` = `tile_url_template`, `tile_attribution`, `tile_attribution_url`, `max_zoom`, `geocoder_enabled`, `geocoder_url` omit khi tắt) — đọc `@ConfigProperty` env ở bảng deployment guide §8.2.
  - `POST /api/v1/inventory/warehouses/{id}/zones` nhận JSON body (`code`,`name`,`sort_order`), fallback field query param cũ (tương thích client cũ).
  - `POST /api/v1/inventory/warehouses/{warehouseId}/locations/bulk` (`inventory:warehouse:manage`; 201 `INV_LOCATION_BULK_CREATED`; replay cùng `idempotency_key`+payload → 200 cùng response; key khác payload → 409 `INV_IDEMPOTENCY_CONFLICT`) — một transaction JTA all-or-nothing, tạo zone/racks/bins + audit per entity; giới hạn 100 kệ/2.000 ô (`INV_LOCATION_BULK_LIMIT_EXCEEDED` params `max_racks`/`max_bins`), gom tối đa 50 `errors[]` + `params.total_errors`; idempotency Redis key `inv:bulk-loc:<tenantId>:<warehouseId>:<key>` (TTL `inventory.bulk-location.idempotency-ttl-seconds`); DB unique chặn trùng khi Redis mất key.
  - `CreateWarehouseRequest`/`UpdateWarehouseRequest` thêm `latitude`, `longitude`, `address`, `clear_location`; `CreateRackRequest` thêm `grid_row`; `CreateBinRequest` thêm `grid_row`, `grid_col`, `grid_level`. Quy tắc: đủ cặp lat/lng mới lưu (thiếu cặp → 400 `INV_COORDINATES_PAIR_REQUIRED`; ngoài miền → `INV_COORDINATES_OUT_OF_RANGE`; address >512 → `INV_ADDRESS_TOO_LONG`); làm tròn 6 chữ số `HALF_UP`; `clear_location=true` xóa cả 3 field và không được gửi kèm tọa độ/address (`INV_VALIDATION_REQUIRED`); audit `WAREHOUSE` luôn có 3 key `latitude`,`longitude`,`address` (null khi trống); `RackDto` thêm `sort_order`,`grid_row`; `BinDto` thêm `zone_name`,`rack_name`,`is_active`,`grid_row`,`grid_col`,`grid_level`.
  - Mã lỗi mới trong `InventoryErrorCode`: `INV_MAP_CONFIG_SUCCESS`, `INV_LOCATION_BULK_CREATED`, `INV_COORDINATES_PAIR_REQUIRED`, `INV_COORDINATES_OUT_OF_RANGE`, `INV_ADDRESS_TOO_LONG`, `INV_VALIDATION_MAX_LENGTH`, `INV_LOCATION_BULK_LIMIT_EXCEEDED`, `INV_LOCATION_GRID_POSITION_DUPLICATE`, `INV_IDEMPOTENCY_CONFLICT`; key response mới trong `InventoryResponseKey` (kèm `Json` 1-1); `errors[]` không chứa tiếng Việt, UI dịch qua key `inventory.error.*`.
- **DTO enrichment tên (`BUG-763`)**: `InventoryDtoEnricher` gom ID-set theo loại (sku/kho/bin/lot) tránh N+1, fallback tên rỗng → code; field additive gồm `StockBalanceDto` (`warehouse_name`,`bin_name`), `StockCardEntryDto` (`sku_code`,`sku_name`,`warehouse_code`,`warehouse_name`,`bin_code`,`bin_name`,`lot_no`), `AgingRowDto.sku_name`, `PickingSuggestionDto.bin_name`, `VoucherDto.warehouse_name`, `VoucherLineDto.bin_name`, `StocktakeLineDto.bin_name`, `SerialDto.current_warehouse_name`, `ScanMatchDto.warehouse_name/bin_name`, `TransferDiscrepancyDto.sku_name`.
- **Phiên backend (`BUG-765`, `ADR-S13-009`)**: `JwtTokenService`/`SessionManager`/`AuthService`/`AuthResource`/`RefreshTokenResponse` + `application.properties` (`openerp.auth.*`). `POST /api/v1/auth/refresh` 200 `AUTH_TOKEN_REFRESH_SUCCESS` giữ `access_token`,`expires_in` và thêm `refresh_token`, `refresh_expires_in` (giây còn lại tới absolute), `session_id`; rotation `gen`+1, `previousRefreshJti` grace 15s replay, reuse ngoài grace xóa session + 401 `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED`; sliding cập nhật `lastActiveAt` nhưng giữ `absoluteExpiresAt`; legacy session chưa có `currentRefreshJti` được nhận một lần; `refresh_token` rỗng giữ 400 `VALIDATION_FAILED` (bean validation cũ); logout `AUTH_LOGOUT_SUCCESS` xóa session + blacklist access `jti`.
- **Phân trang**: `InventoryPageSizeContractTest` kiểm 105 bản ghi — API mặc định 20, `size=100` → 100 dòng/`total_pages=2`, `page=1` → 5 dòng, `size=500` clamp 200; không sửa default backend thành 100.

### 8.4. Consumer module khác (`TASK-783`)

- 6 module UI web (`attendance`, `catalog`, `document-template`, `form`, `organization`, `workflow`) đã nối `[table-footer]`/height chain/`scrollId` và mặc định `size=100`, options `[20,50,100,200]`; catalog/document-template đưa `app-pagination` vào `[table-footer]`/`footerId`; attendance bọc cặp bảng native + `app-pagination` trong `.op-table-frame` (footer ngoài vùng cuộn, giữ sticky thead); form/workflow/org/document-template studio là bảng tĩnh/API `ListData` không phân trang nên chỉ height chain, không có footer tổng. Không thêm i18n key; thay glyph cấm bằng `app-icon`/CSS.

### 8.5. Quy ước & kiểm thử Rework 5

- Không `.spec.ts`; không H2/in-memory mock DB; test backend chạy PostgreSQL + Redis thật (`openerp_test_s13_r4` + Redis DB1 cho module inventory; auth suite dùng DB test `openerp_test` với `OPENERP_DEPLOYMENT_MODE=SAAS` — không đụng DB `openerp`).
- Test mới: `InventoryWarehouseLocationTest` (3), `InventoryLocationBulkTest` (3), `InventoryDtoNameEnrichmentTest` (2), `InventoryPageSizeContractTest` (1), `InventoryMapConfigOverrideTest` (1); core `AuthSessionRotationTest` (8), `AuthSessionAbsoluteExpiryTest` (1). Kết quả dev: inventory 49/0/0/0; auth existing 27/0/0/0; session 9/0/0/0 (log `.tmp/s13-rework5-be-*.log`).
- Không thêm REST/gRPC/Kafka nội bộ; không `Map<String,Object>`; giữ 4 khuôn mẫu API; `ResponseKey`; không DDL runtime; không sửa migration cũ; không hardcode URL frontend; không commit/push khi chưa có chỉ thị.
- Lưu ý khi sửa tiếp: `angular.json` budget inventory-plugin warning 2MB/error 2.5MB (Leaflet trong main bundle — không lazy-load); geocoder qua `HttpBackend` để không gửi Bearer ra ngoài; wizard `gridWizard=1` không lưu form state vào URL (mở lại form mặc định khi F5 theo DES §5.2); `inventory-field-error.component` còn file nhưng không còn dùng trong plugin; mobile refresh là interceptor riêng (không dùng `SessionRefreshService` của shared web).

### 8.6. Follow-up 2 (2026-12-21 — `BUG-782/783/784/785`, Owner-directed)

- **`BUG-782` (layout menu 768–1023px):** `src/frontend/web/src/app/features/settings/settings-layout.component.{html,ts}` chuyển đồng bộ `lg:` → `md:` cho aside/navTop/navDrawer/mobile bar/wrapper/border và `railWidth()` (`md:w-12`/`md:w-64`); <768px giữ off-canvas `?settingsNav=1`, ID ổn định; `platform-layout` giữ `lg` (ghi nhận, cần sửa cả `platform-topbar` trong vòng sau).
- **`BUG-783` (footer viewport thấp):** `plugins/inventory/web/src/styles.css` thêm `overflow-x:hidden; overflow-y:auto` cho `app-inventory-data-view`, `min-height` cho `app-table` trong embed và `@media (max-height:640px)` compact toolbar/filter/stats/footer để footer luôn trọn vẹn trong `main`/viewport; không dùng selector `#id`; mobile giữ touch ≥40px/safe-area.
- **`BUG-784` (map provider/geocoder/link OSM):** default trong `InventoryWorkspaceService.java` + `plugins/inventory/src/main/resources/application.properties` + `src/backend/src/main/resources/application.properties` chuyển sang Esri ArcGIS World Street Map + Photon; `InventoryWarehouseLocationTest` cập nhật assertion; frontend bỏ `format=jsonv2` cho Photon, parse cả Photon GeoJSON lẫn mảng Nominatim cũ, sửa lỗi `firstValueFrom(HttpBackend.handle(...))` lấy event đầu bằng `filter(event => event.type === HttpEventType.Response)`; bỏ `<a target="_blank">` OSM, thêm 2 hint i18n; ma trận quyền giữ nguyên.
- **`BUG-785` (không reload list khi thao tác drawer/tab):** `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts` thay `LIST_QUERY_KEYS` phẳng bằng `LIST_PAGING_QUERY_KEYS` + `SCREEN_LIST_QUERY_KEYS` theo từng màn (`tab` chỉ list-affecting với `lots`, `report` với `reports`; loại `view`, `zone`, `gridBin`, `gridWizard` khỏi list key); `inventory-list-screen.component.html` bỏ 4 binding `(close)="refreshList()"` trên drawer kho/SKU, chỉ giữ `(saved)`/`(created)`; URL contract/deep link giữ nguyên. Audit toàn bộ drawer/màn list khác ghi tại [BUG-785](../sprints/sprint_13_plugin_inventory/07_items/BUG-785_drawer_tab_interactions_reload_list.md) §5.3.
- **Kiểm chứng:** inventory backend `mvn -f plugins/pom.xml -pl inventory test` 49/49 pass (PG/Redis thật); `npm run i18n:check` pass; `npm run inventory:ui:build` + `docker compose build backend web` + `up -d --no-deps backend web`; served `/modules/inventory/main.js` md5 khớp local dist; kết quả browser/evidence/TR canonical xem [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) bản 8.3.
- **`BUG-787` (scroll reachability toàn màn module, 2026-12-21):** `module-web-component-loader.component.html` đổi `#module-screen-host-mount` từ `overflow-hidden` → `overflow-auto` (giữ `flex min-h-0 min-w-0 flex-1 flex-col`; outer wrapper/loader host vẫn `overflow-hidden` để tránh double scrollbar) — áp dụng cho cả Shadow DOM (`employee`) và Light DOM; `plugins/office-webapp/web/src/styles.css` root `height:100%`/mobile `min-height:0`, titlebar `min-width:0` + co giãn để không tràn ngang/cắt "Thông tin"/"Sẵn sàng"; `workflow`/`form` thêm `@media (max-height:640px)` cho `main` cuộn dọc + bảng `min-height:16rem`, builder tabs cuộn được ở `840×700` (`op-wf-tab`/`op-form-tab`, grid 1 cột dưới `xl`). Không đổi backend/API/DB/migration, không thêm selector `#id` CSS. QA retest trên bundle cuối ghi tại TR canonical bản 8.5 (§24) + evidence `evidence/followup2-2026-12-21/f08-module-scroll/`; rule scroll reachability bổ sung `ui_ux_standards.md` §7.3 + checklist `agent_qa.md` §2.6.
