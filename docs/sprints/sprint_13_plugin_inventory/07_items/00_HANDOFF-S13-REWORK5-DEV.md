# [HANDOFF-S13-REWORK5-DEV] Work order PM → `sdlc-developer`: triển khai Rework 5 (gói 1 backend `TASK-779`, gói 2 web/shared/core/mobile `TASK-780`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK5-DEV / Sprint 13 — Rework 5 (2026-12-19) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer`** (gói 1 trước, gói 2 sau); người nhận Accepted/Returned Pending |
| Ngày giao / người giao / người nhận | 2026-12-19 / `sdlc-pm` / `sdlc-developer` (`TASK-779` gói 1 backend; `TASK-780` gói 2 web/shared/core/mobile); báo PM (`TASK-774`) |
| Item liên quan | [TASK-779](./TASK-779_dev_backend_rework5.md) · [TASK-780](./TASK-780_dev_web_shared_rework5.md) · [TASK-775](./TASK-775_inventory_tabs_navigation_grouping.md) · [TASK-776](./TASK-776_inventory_role_based_home_layout.md) · [TASK-777](./TASK-777_inventory_warehouse_map_location.md) · [TASK-778](./TASK-778_inventory_location_grid_config.md) · [BUG-761](./BUG-761_detail_label_value_spacing.md)..[BUG-766](./BUG-766_mobile_layout_menu_always_open.md) · [REFACTOR-31](./REFACTOR-31_default_page_size_100_and_rule_sync.md) · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |
| Nguồn quyết định | Người dùng 2026-12-19 (**Owner-directed**) + PM gate `TASK-774` phần 1 (CONF-S13-005 Accepted — Owner-directed) + phần 2 (DES Accepted — Owner-directed); khách hàng/reviewer độc lập **Pending** |
| Đầu vào (thiết kế đã chấp nhận) | [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 (`AC-S13-005-01..12`) · [SOL-S13-003](../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [ADR-S13-008](../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) 0.1 · [ADR-S13-009](../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md) 0.1 · [ADR-S13-010](../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) 0.1 · [DES-ARCH-S13-003](../06_designs/architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md) 0.1 · [DES-DB-S13-004](../06_designs/db/04_DES-DB-S13-004_inventory_feedback_db.md) 0.1 · [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) 0.1 · [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) **0.3** |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree docs PM/BA/Architect Rework 5 **chưa commit**; 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379); Flyway hiện `V12.12.0`; `check-docs` 0 lỗi (204 files); rule `ui_ux_standards.md`/`AGENTS.md` đã PM cập nhật mặc định 100/footer/lỗi/form/detail/nav. |

## 1. Mục tiêu, AC & thứ tự gói

Triển khai trọn bộ 10 yêu cầu (12 AC) theo thiết kế 0.1 đã được PM chấp nhận (Owner-directed). **Không** tự mở rộng/đổi contract; nếu phát hiện thiếu/sai thiết kế → ghi blocker trong handoff, không tự bịa.

- **Gói 1 — `TASK-779` Backend (làm trước, bàn giao `00_HANDOFF-S13-REWORK5-BE.md`):**
  - Migration mới `src/backend/src/main/resources/db/migration/V12.13.0__inventory_feedback_columns.sql` theo `DES-DB-S13-004` (nullable additive; không sửa migration cũ; không reset DB).
  - Entities `Warehouse/WarehouseRack/WarehouseBin` (+ `@RegisterEntity.fields`), DTO/Request/Response, `InventoryResponseKey`, `InventoryErrorCode` theo `DES-API-S13-004` §2–§5, §7.
  - `Warehouse` location (`latitude/longitude/address`, `clear_location`) trên POST/PUT; `GET /workspace/map-config`; bulk `POST /warehouses/{id}/locations/bulk` (all-or-nothing, limits 100 kệ/2000 ô, idempotency Redis); `createZone` body/query; rack/bin grid fields; DTO enrichment tên batch không N+1 (`StockCardEntryDto`, `AgingRowDto`, `BinDto`, `RackDto`, `StockBalanceDto`, `SerialDto`, `TransferDiscrepancyDto`, `PickingSuggestionDto`, `ScanMatchDto`, `VoucherDto`, `VoucherLineDto`, `StocktakeLineDto`...).
  - Session backend theo `ADR-S13-009`: `JwtTokenService`, `SessionManager`, `AuthService`, `AuthResource`, `RefreshTokenResponse`, `application.properties` (`openerp.auth.*`, `openerp.inventory.map.*`, idempotency TTL); sliding idle 8h/absolute 7d/rotation+grace 15s/reuse detection; response additive `refresh_token`/`refresh_expires_in`/`session_id`; giữ access 15m; không đổi path `/api/v1/auth/refresh`; logout revoke.
  - i18n backend `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` parity key mới.
  - Test JUnit 5 + RestAssured trên **PostgreSQL + Redis thật** (không H2/in-memory mock DB) theo `DES-API-S13-004` §10 + `ADR-S13-009` §5.1; không phá test hiện có.
  - Build/verify thật: `mvn -f plugins/pom.xml -pl inventory test` + `mvn -f src/backend/pom.xml -DskipTests package` (và test auth liên quan nếu tách module); cập nhật container **chỉ** `openerp-backend` (`docker compose build backend && docker compose up -d backend`), kiểm healthy + Flyway `V12.13.0`; không đụng postgres/redis volume, không reset DB; ghi log `.tmp/s13-rework5-be-*.log`.
- **Gói 2 — `TASK-780` Web/Shared/Core/Mobile (sau khi gói 1 bàn giao, bàn giao `00_HANDOFF-S13-REWORK5-WEB.md`):**
  - Shared (`src/frontend/shared/**`): `app-table` footer cố định/flex height chain/`[table-footer]`/`footerId`/`scrollClass` (BUG-762); `app-pagination` default **100**, options `[20,50,100,200]` (REFACTOR-31); `sharp-input/select/textarea` error slot 1 nơi + `reserveErrorSpace`/`errorId`/`aria-invalid`/`aria-describedby` (BUG-764); `app-detail-list`/`app-detail-item` spacing chuẩn (BUG-761); `app-tab-strip` `groups` 2 tầng (TASK-775); `SessionRefreshService` single-flight + sửa `authHeaderInterceptor`/shared `ApiService` không xóa session khi 401 mà refresh/retry 1 lần (BUG-765); i18n shared.
  - Core web (`src/frontend/web/src/**`): `settings-layout`/`platform-layout` mobile off-canvas `?nav=1` (BUG-766); `auth.interceptor`/`auth.service` dùng `SessionRefreshService`, cập nhật tokenSignal/sessionIdSignal; các màn dùng shared table/pagination/path-list-state (`module-admin`, `tenant-list`, `sample-record-list`, `document-template`, ...) áp dụng footer + default 100 + rule; redirect 1 lần `/login?expired=true&returnUrl=`.
  - Mobile (`src/frontend/mobile/src/**`): `auth.interceptor`/`auth.service` refresh + cập nhật `tokenSignal`/`sessionIdSignal`; default 100 cho màn dùng shared pagination (nếu có).
  - Inventory plugin (`plugins/inventory/web/src/**` + `public/i18n-inventory` mirror): nav 2 tầng 5 nhóm + tab nội màn 2 tầng; home 4 biến thể V1–V4 (`data-home-variant`, V4 nút lớn highlight `min-h-12`, `overflow=0`, touch `>=40px`); bản đồ Leaflet 1.9.x bundle same-origin + OSM tile + Nominatim config từ `GET /workspace/map-config`, pick/drag/nhập tay/tìm/xóa/attribution/fallback offline (không `console.error` app); lưới khu/kệ/ô `view=grid|list` + wizard `?gridWizard=1` + bulk API + fallback legacy; spacing detail; `code_name`/`entityLabel` mã+tên; lỗi 1 nơi không shift layout; default 100 + footer; session refresh interceptor qua shared; giữ stable ID canonical, thêm ID mới theo `DES-UI-S13-003`.
  - Dependency `leaflet` (được duyệt ADR-S13-008): cài trong `src/frontend/web/package.json`/lock (hoặc cách bundle same-origin theo DES), CSS/marker asset nằm trong bundle `/modules/inventory/main.js`; không CDN; lazy-load/hạn chế phình bundle.
  - i18n 100% vi/en parity (core + module + public mirror), Zero-Emoji, không inline template, không `.spec.ts`, không thư viện UI ngoài shared (ngoại lệ Leaflet theo ADR).
  - Build/verify thật: `npm run inventory:ui:build` + `npm run web:build` (EXIT 0, log `.tmp/s13-rework5-web-*.log`); cập nhật container **chỉ** `openerp-web` (`docker compose build web && docker compose up -d web`), kiểm healthy + md5 served==local; backend container giữ từ gói 1; static check (không `.spec.ts`, inline template, emoji, `size=100` cứng trong service, selector `#id` CSS mới); không commit/push.

## 2. Ràng buộc bất biến (mọi gói)

- Modular Monolith SME ADR-S22-001 1.0: không REST/gRPC/Kafka nội bộ, không plugin runtime; `tenant_id` + RLS fail-closed; Entity Registry `module_key="inventory"`; migration Flyway một nguồn, không sửa migration cũ, không DDL runtime; 4 khuôn mẫu API, DTO record/class định kiểu, `ResponseKey`, không `Map<String,Object>`; không hardcode tiếng Việt trong `errors`; không hardcode URL frontend.
- Không `.spec.ts`; không H2/in-memory mock DB cho luồng chính; test backend chạy PostgreSQL + Redis thật hiện có (không reset/xóa DB/Redis/volume; dùng tenant/test fixture an toàn; không in/copy password/token vào docs/log/evidence).
- UI: 100% i18n vi/en, Zero-Emoji, stable ID (`<module>-<screen>-<element>[-<key>]`, giữ ID canonical cũ), route-driven state (F5/Back/Forward), anti-modal, drawer stacked, mobile `390×844` `overflow=0`, touch `>=40px`, desktop `1440×1000`; 0 `console.error` do app.
- Không sửa ngoài write scope (docs Sprint/TR/TP/guides/rules/reading guide/BA/Architect docs/item khác/migration cũ); không commit/push; không tạo test report; không tự tuyên bố QA Pass/Done. Không đóng bug; ghi `Fixed — chờ QA retest`.

## 3. Cách kiểm chứng & điều kiện hoàn thành

- Ghi lệnh/exit code/output tóm tắt thật vào handoff + item (`TASK-779`/`TASK-780`) + log `.tmp/`; nêu rõ phần chưa chạy/bị chặn.
- `check-docs.mjs` không do Dev chạy sửa docs; PM/QA xử lý. Dev không sửa docs ngoài item/handoff của mình.
- Kết quả mong đợi gói 1: backend tests pass trên PG/Redis thật (số test thực tế), backend build OK, container `openerp-backend` healthy, Flyway `V12.13.0` applied, không ảnh hưởng dữ liệu cũ; handoff `00_HANDOFF-S13-REWORK5-BE.md` 0.1.
- Kết quả mong đợi gói 2: `inventory:ui:build` + `web:build` EXIT 0, i18n parity, `openerp-web` healthy + served md5 khớp, static sạch; handoff `00_HANDOFF-S13-REWORK5-WEB.md` 0.1.

## 4. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-developer` | — | Pending | — |
