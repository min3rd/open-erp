# Hướng Dẫn Triển Khai: Plugin Quản Lý Kho (`plugins/inventory`) — Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi | DEPLOY-INV-001 / Sprint 13 (cập nhật monolith Sprint 22 — 2026-12-17) |
| Trạng thái / phiên bản / cập nhật | Final (monolith) — QA TR-S22-001 1.3 PASS; PM REV-S22-001 1.1 PASS / **0.9** / 2026-12-22 (addendum follow-up 5 — `FEAT-87` Context Continuity: **không migration/DB schema mới**; backend catalog rebuild cho `BUG-806` (`relation_type` enum, test PG/Redis thật); web bundle rebuild/redeploy (store localStorage phía trình duyệt, không cấu hình server mới); giữ lịch sử 0.8 follow-up 4 — shared UI + doctpl snake_case + employee documents; 0.7 follow-up 3 static cache; 0.6 follow-up 2; 0.5 Rework 5 — migration `V12.13.0`, phiên trượt/rotation, mặc định 100) |
| Owner / reviewer | `sdlc-pm` / Reviewer độc lập `Pending` |
| Đầu vào | `DES-DB-S13-001` 0.1 (7 migration) · `DES-ARCH-S13-001` 0.1 · `TR-S13-001` 1.1 (browser Blocked) · [ADR-S22-001…005](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) 1.0 |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** `inventory` là module in-process `ModuleKey=inventory`, dữ liệu 25 bảng trong schema thống nhất `public` + `tenant_id` + RLS fail-closed (V12.10.0 + V12.11.0; giữ trigger bất biến/guard negative stock), PU `pu-inventory` trỏ `<default>` + GUC/role transaction-local, API trực tiếp `/api/v1/inventory/**`, UI thuộc một web dist tại `/modules/inventory/main.js`, bật/tắt theo tenant qua `tenant_modules`. Không còn schema `tenant_<8hex>_inventory`, Plugin Manager/Runtime Gateway, `plugin.json` runtime, `META-INF/resources` được serve hay `POST /api/v1/setup/plugins/retry`; dữ liệu legacy chuyển bằng `npm run sme:migrate-legacy` (dry-run/apply/verify/rollback; backup bắt buộc; không drop schema cũ trong Sprint 22). Triển khai nền: [local_setup_guide.md](local_setup_guide.md) (`npm run sme:up`/`make up`, `sme:backup`/`sme:restore`/`sme:doctor`) + [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0. Code chuyển đổi Sprint 22 đã QA Pass/kiểm chứng thật tại `TR-S22-001` 1.3 (PM DoD `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint; nghiệm thu người dùng Pending).

---

## 1. Yêu cầu trước khi triển khai (cập nhật monolith)

- PostgreSQL 16 — một schema `public` + `tenant_id` + RLS fail-closed (role runtime `openerp_app` không owner/superuser/BYPASSRLS); không còn schema `tenant_<8 hex>_inventory` runtime. Dữ liệu legacy (nếu có) migrate bằng `npm run sme:migrate-legacy` (dry-run → apply/verify; backup bắt buộc; không drop schema cũ trong Sprint 22).
- Redis làm cache/khóa phân tán: `redis://:openerp_redis_password@localhost:6379` (dev), không lưu credential trong source; dùng session/cache/lock/pub-sub, không cần Kafka.
- Core IAM/RBAC/Entity Registry/ModuleRegistry sẵn sàng; module `inventory` in-process (`@RegisterEntity(moduleKey="inventory", schema="public")`), `tenant_modules` có row `inventory` cho tenant, route UI `/apps/inventory` (+ `/apps/inventory/m` mobile) do `ModuleRegistry` + manifest `/api/v1/modules/ui-manifest` cung cấp.
- Dự phòng: `npm run sme:backup` trước migration/nâng cấp; rollback ưu tiên restore backup + deploy artifact trước; chiến lược `SNAPSHOT_RESTORE`/`LegacySchemaMigrator --mode rollback`.**Không** bật plugin/container riêng hay `/api/v1/plugins/runtime/inventory`.

---

## 2. Build

```bash
# Từ thư mục gốc repo
mvn -f plugins/pom.xml -pl inventory -am -DskipTests package
node scripts/link-plugin-node-modules.mjs
npm run inventory:ui:build
```

Kết quả PM kiểm chứng ngày 2026-12-15: `BUILD SUCCESS` (pom SDK + persistence-spi + inventory). Bundle Angular ghi vào `plugins/inventory/src/main/resources/META-INF/resources`.

> Lưu ý đóng gói: bản Angular và backend cùng ghi `META-INF/resources/i18n/`. Sau khi build UI, phải đảm bảo dictionary có cả khóa UI lẫn khóa backend. Baseline hiện hành đã được PM hợp nhất thành `318/318` khóa cho cả `vi.json` và `en.json`; nếu build lại UI, phải kiểm tra lại parity trước khi đóng gói.

---

## 3. Migration

Thứ tự trong `plugins/inventory/migrations/`: `V1.0.0` … `V1.0.6`, mỗi file có bản `.down.sql` tương ứng, checksum khai báo trong `plugins/inventory/plugin.json`.

1. Dừng ghi mới vào kho của tenant cần nâng cấp.
2. `pg_dump` schema tenant đó.
3. Chạy migration theo thứ tự bằng cơ chế Flyway của nền tảng, dưới vai trò có quyền tạo schema/RLS.
4. Kiểm tra sau migration:
   - Mọi bảng có cột `tenant_id` và policy RLS bật, `FORCE ROW LEVEL SECURITY` theo thiết kế.
   - 25 entity có bản ghi trong `sys_entity_registry` với `plugin_id = 'inventory'`.
   - Trigger chặn `UPDATE/DELETE` trên `stock_ledger_entries` đã tồn tại.
   - Đối chiếu `SUM(qty_delta)` sổ cái với 5 chỉ số trong `stock_balances`.
5. Đăng ký/kích hoạt plugin qua Plugin Manager; mount route `/apps/inventory` (desktop) và các route `/m/*` (mobile khi sẵn sàng).

Migration không được xóa dữ liệu tenant; mọi thay đổi cấu trúc phải có bản `down` và đã sao lưu.

---

## 4a. Môi trường QA riêng & runtime monolith (Sprint 22)

> **Superseded theo ADR-S22-001/ADR-S22-002 (2026-12-17):** inventory là module in-process trong backend monolith duy nhất; không còn `build-inprocess-backend.mjs`/plugin registration. Chạy như sau:

```bash
# 1. Hạ tầng tối giản (PostgreSQL + Redis) — hoặc dùng 4 container đầy đủ: npm run sme:up
npm run infra
# 2. Build module lib + backend một artifact + web dist (hoặc dùng Dockerfile/root: docker compose build backend web)
mvn -o -f plugins/pom.xml install -DskipTests
mvn -o -f src/backend/pom.xml -DskipTests package
npm run web:build
# 3. Backend từ artifact (DB sạch; cấu hình env theo docs/07_deployment_guides/local_setup_guide.md)
java -jar src/backend/target/quarkus-app/quarkus-run.jar
# 4. Web dist serve cùng origin, proxy /api -> backend (xem deployments/docker/web/nginx.conf)
```

CSDL/local QA dùng DB riêng (`openerp_qa_*`) khi cần, không ghi đè `openerp_dev`. Mọi credential phải inject qua biến môi trường/secret manager khi deploy thật.

## 4. Kiểm tra sau triển khai

```bash
# Test tích hợp trên PostgreSQL + Redis thật (không H2, không mock repo)
mvn -f plugins/pom.xml -pl inventory test
```

Kết quả đã kiểm chứng: 11 tests, 0 failures/errors, dùng DB `openerp_test_s13` và Redis thật. Tránh chạy `-am test` khi MinIO chưa bật: SDK có test `PluginDbBackupRestoreMinioIntegrationTest` sẽ fail do `Backup storage provider is unavailable` (lỗi ngoài phạm vi plugin inventory).

Kiểm tra runtime (monolith): backend `/q/health/ready`, route `/apps/inventory` sau khi đăng nhập có `#inventory-root`, và API trực tiếp `/api/v1/inventory/stock-balances` trả đúng khuôn mẫu `{success, code, message, params, data}` (không còn `/api/v1/plugins/runtime/inventory/...`). Tắt module `inventory` qua `/settings/modules`/API `/api/v1/tenant/modules/inventory` → API inventory trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module=inventory`), dữ liệu giữ nguyên khi bật lại.

---

## 5. Sự cố đã biết và xử lý

| Sự cố | Nguyên nhân | Xử lý |
| :--- | :--- | :--- |
| `openerp-backend-dev` exit 1, `FlywayValidateException` | CSDL dùng chung `openerp_dev` có checksum migration 9.1.0 lệch và 10.x/11.x "applied but not resolved locally" | Dùng CSDL QA riêng hoặc sửa lịch sử Flyway theo runbook của nền tảng; **không** xóa bảng migration để ép chạy |
| Web lên `:4200` nhưng `/apps/inventory` redirect `/login`, API 502 | Backend không chạy nên plugin runtime không phục vụ bundle và API | Khắc phục lỗi backend trước, sau đó kiểm tra lại mount plugin |
| i18n rơi về raw key | File `META-INF/resources/i18n/*.json` bị build ghi đè mất khóa | Khôi phục dictionary hợp nhất (UI + backend), kiểm tra parity |
| Reservation quá hạn chưa tự nhả | Scheduler single-leader chưa wired (hook `releaseExpired` có sẵn) | Chạy tác vụ nền theo thiết kế sprint kế hoặc gọi hook theo lịch trình đã duyệt |

---

## 6. Rollback

- Dừng plugin tại Plugin Manager, giữ nguyên dữ liệu.
- Khôi phục snapshotPG của từng schema tenant từ bản `pg_dump` trước migration.
- Chạy các file `.down.sql` theo thứ tự ngược nếu phải tháo migration mà không dùng snapshot.
- Sau rollback, đối chiếu lại sổ cái và tồn kho; không bỏ qua bước này.

---

## 7. Cập nhật Rework 4 (2026-12-19 — QA `TR-S13-001` 7.0 Pass)

- **Hạ tầng không đổi:** vẫn 4 container mặc định SME (`postgres-primary`, `redis`, `backend`, `web`); **không migration mới** — Flyway giữ `V12.12.0` (79 migration); `inventory` là module in-process `ModuleKey=inventory`, schema `public` + `tenant_id` + RLS fail-closed, role runtime `openerp_app`; không cần Kafka/MongoDB/MinIO/Vault/registry/ClamAV.
- **UI Rework 4:** build lại web bằng `npm run inventory:ui:build` + `npm run web:build` (hoặc pipeline `scripts/build-web-sme.mjs`) để cập nhật `/modules/inventory/main.js`; kiểm tra md5 serve == dist; i18n 6 file parity 996 key (chạy `node scripts/sync-inventory-i18n.mjs` nếu sửa bản gốc web); route `/apps/inventory` / `/settings/apps/inventory/{home,warehouses,skus,stock,receipts,issues,transfers,stocktakes,stock-card,reports,period-locks,policy,audit,lots}`; module phải ACTIVE cho tenant (`tenant_modules`), khi tắt module web ẩn và API trả `403 MODULE_DISABLED_FOR_TENANT` (dữ liệu giữ nguyên khi bật lại).
- **Cấu hình chính sách kho Rework 4:** lưu trên Redis (không nằm trong `pg_dump`); `npm run sme:backup` chỉ backup DB — cần lưu/khôi phục Redis hoặc ghi lại chính sách mặc định khi khôi phục sang môi trường khác (rủi ro đã ghi nhận, không chặn triển khai SME).
- **Quyền & seed:** 15 permission hiệu lực (`inventory:warehouse:manage`, `sku:manage`, `stock:read`, `stocktake:manage`, `voucher:read`, `voucher:manage`, `voucher:post`, `voucher:approve`, `period:manage`, `reservation:manage`, `config:manage`, `audit:read`, `cost:view`, `export:run`, …); `inventory:stock:write` là legacy không hiệu lực; vai V1–V4 + NEG được QA tạo qua IAM REST (không SQL nghiêng quyền); production cấp quyền theo ma trận `CONF-S13-004` §1.4.
- **Kiểm chứng triển khai:** backend build/package và web build lại; container healthy; `/q/health/ready` 200; `/` 200; `/modules/inventory/main.js` + `/i18n-inventory/{vi,en}.json` 200; backend test 39/0/0/0 trên PostgreSQL/Redis thật; QA full-flow Dual-Mode `TR-S13-001` 7.0 (20/20 AC P0 Pass, 0 Critical/High mở); chi tiết [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) §15, [user guide 2.0](../06_user_guides/sprint_13_inventory_user_guide.md), [REV-S13-005](../sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0 (Owner-directed; khách hàng/reviewer độc lập Pending).
- **Ghi chú vận hành:** các mục 1–6 phía trên giữ lịch sử Sprint 22/monolith; thay thế thuật ngữ plugin/container riêng bằng module in-process; không dùng migration `.down.sql` của plugin cũ — rollback theo backup + Flyway chuẩn; P1 Rework 4 (reservation UI, notification, workflow mở rộng, XLSX/camera/Ionic/offline) `Not Run` khung theo `CONF-S13-004` §4.3.

---

## 8. Cập nhật Rework 5 (2026-12-19 — migration `V12.13.0`, bản đồ OSM/Leaflet, lưới vị trí, phiên trượt/rotation, mặc định 100)

> Nguồn thiết kế: `ADR-S13-008` (bản đồ/lưới/migration), `ADR-S13-009` (phiên), `ADR-S13-010` (shared UI), `DES-DB-S13-004`, `DES-API-S13-004`, `DES-UI-S13-003`; bằng chứng QA tại [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) bản 8.0 (§18 Rework 5).

### 8.1. Hạ tầng & migration

- **Không thêm container/dịch vụ:** vẫn 4 container SME (`postgres-primary`, `redis`, `backend`, `web`); không Kafka/MongoDB/MinIO/Vault/registry/ClamAV.
- **Flyway additive `V12.13.0`** (`src/backend/src/main/resources/db/migration/V12.13.0__inventory_feedback_columns.sql`, rank 80 sau `12.12.0` rank 79):
  - `warehouses`: thêm cột nullable `latitude NUMERIC(9,6)`, `longitude NUMERIC(9,6)`, `address VARCHAR(512)` (check miền tọa độ/cặp tọa độ/độ dài địa chỉ).
  - `warehouse_racks`: thêm `grid_row INT` nullable + unique index từng phần `uq_rack_grid_row (tenant_id, zone_id, grid_row) WHERE grid_row IS NOT NULL`.
  - `warehouse_bins`: thêm `grid_row`, `grid_col`, `grid_level INT` nullable + check ≥1 + unique từng phần `uq_bin_grid_slot` + `idx_bin_grid_zone`.
  - Idempotent (`IF NOT EXISTS`/DO block), không sửa migration cũ, không drop/đổi tên cột/bảng, không reset dữ liệu; dữ liệu cũ có `grid_* NULL` vẫn đọc/hiển thị bình thường (fallback danh sách legacy). Backup trước nâng cấp theo khuyến nghị chung (`npm run sme:backup`).
- Kiểm tra sau nâng cấp: Flyway `12.13.0` success; `GET /q/health/ready` 200; 4 container healthy; số dòng `warehouses`/`warehouse_racks`/`warehouse_bins` giữ nguyên so với trước migration; cột/index mới hiện diện.
- Rollback: `V12.13.0` chỉ thêm cột/index nullable nên có thể giữ dữ liệu khi quay lui artifact cũ (cột thừa bị bỏ qua); ưu tiên khôi phục backup + Flyway chuẩn; không xóa bảng `flyway_schema_history`.

### 8.2. Cấu hình mới (biến môi trường → property)

| Biến môi trường | Property | Mặc định | Ý nghĩa |
| :--- | :--- | :--- | :--- |
| `INVENTORY_MAP_TILE_URL_TEMPLATE` | `openerp.inventory.map.tile-url-template` | `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}` | URL tile bản đồ mặc định — Esri ArcGIS World Street Map (có `{z}/{y}/{x}`; override được sang provider/self-host khác) |
| `INVENTORY_MAP_TILE_ATTRIBUTION` | `openerp.inventory.map.tile-attribution` | `Tiles © Esri — Esri, HERE, Garmin, USGS, Intermap, INCREMENT P, NRCan, Esri Japan, METI, Esri China (Hong Kong), Esri Korea, Esri (Thailand), NGCC, OpenStreetMap contributors, and the GIS User Community` | Chuỗi attribution hiển thị dạng text trên bản đồ; UI không tạo link mở trang ngoài |
| `INVENTORY_MAP_TILE_ATTRIBUTION_URL` | `openerp.inventory.map.tile-attribution-url` | `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer` | URL nguồn attribution (metadata cấu hình; UI không mở link ngoài) |
| `INVENTORY_MAP_MAX_ZOOM` | `openerp.inventory.map.max-zoom` | `19` | Zoom tối đa |
| `INVENTORY_MAP_GEOCODER_URL` | `openerp.inventory.map.geocoder-url` | `https://photon.komoot.io/api/` | Endpoint tìm địa chỉ thủ công — Photon GeoJSON (không autocomplete; UI vẫn parse được mảng Nominatim cũ nếu operator override) |
| `INVENTORY_MAP_GEOCODER_ENABLED` | `openerp.inventory.map.geocoder-enabled` | `true` | Bật/tắt nút tìm vị trí theo địa chỉ |
| `INVENTORY_BULK_LOCATION_IDEMPOTENCY_TTL_SECONDS` | `inventory.bulk-location.idempotency-ttl-seconds` | `86400` | TTL Redis khóa idempotency bulk tạo khu/kệ/ô |
| `AUTH_ACCESS_TOKEN_TTL_SECONDS` | `openerp.auth.access-token-ttl-seconds` | `900` | Hạn access token (15 phút; không đổi hành vi cũ) |
| `AUTH_REFRESH_IDLE_TTL_SECONDS` | `openerp.auth.refresh-idle-ttl-seconds` | `28800` | Thời gian idle trượt tối đa của phiên (8 giờ, gia hạn khi có refresh) |
| `AUTH_REFRESH_ABSOLUTE_TTL_SECONDS` | `openerp.auth.refresh-absolute-ttl-seconds` | `604800` | Thời gian sống tuyệt đối tối đa của phiên (7 ngày, không gia hạn) |
| `AUTH_REFRESH_ROTATION_GRACE_SECONDS` | `openerp.auth.refresh-rotation-grace-seconds` | `15` | Cửa sổ chấp nhận replay refresh token cũ ngay sau khi xoay vòng |

- Client gọi `GET /api/v1/inventory/workspace/map-config` (quyền `inventory:warehouse:read`) để nhận cấu hình tile/geocoder; backend không trả API key (Esri/Photon công khai). Provider mặc định sau follow-up 2 (2026-12-21, `BUG-784`): tile **Esri ArcGIS World Street Map** + geocoder **Photon** (`https://photon.komoot.io/api/`) vì host OSM/Nominatim cũ không truy cập được trong môi trường QA; cả hai đều override được qua các biến `INVENTORY_MAP_*` ở bảng trên. Geocoder gọi trực tiếp từ trình duyệt bằng `HttpBackend` (không gửi Bearer/tenant ra dịch vụ ngoài), timeout 8s, cooldown 1s, tối đa 5 kết quả, không lưu lịch sử tìm kiếm; frontend parse cả Photon GeoJSON (`features[].geometry.coordinates [lon,lat]`) lẫn mảng Nominatim cũ để tương thích khi override. UI Leaflet cho chọn trực tiếp trên bản đồ (click/kéo marker) kèm hint read-only cho vai chỉ có `warehouse:read`; attribution chỉ hiển thị text, **không còn link `<a target="_blank">` mở OpenStreetMap**.
- **Mạng ra ngoài (mặc định Esri/Photon):** trình duyệt người dùng cần truy cập `server.arcgisonline.com` (ảnh tile) và `photon.komoot.io` (chỉ khi người dùng bấm tìm địa chỉ). Đây là dịch vụ công khai không SLA; khi triển khai production nên cấu hình provider có SLA hoặc self-host qua `INVENTORY_MAP_TILE_URL_TEMPLATE`/`INVENTORY_MAP_GEOCODER_URL` + attribution tương ứng. Nếu bị chặn mạng: bản đồ hiển thị banner offline/retry, người dùng vẫn nhập tay `latitude`/`longitude`/`address` và lưu bình thường.
- **CSP (khi bật ở reverse proxy):** baseline nginx hiện chưa bật CSP (ghi nhận rủi ro R5). Nếu bật, thêm `img-src 'self' data: https://server.arcgisonline.com` và `connect-src 'self' https://photon.komoot.io` (hoặc host tile/geocoder đã cấu hình qua `INVENTORY_MAP_*`) ngoài các nguồn same-origin hiện có; Leaflet 1.9.4 + CSS được bundle same-origin trong `/modules/inventory/main.js` (không CDN), kích thước raw ~1,17 MB (budget riêng inventory-plugin đã nâng warning 2 MB/error 2,5 MB trong `angular.json`).

### 8.3. Phiên đăng nhập (Redis)

- Access token vẫn 15 phút (`expires_in=900` cấu hình). Refresh token mới: phiên có `lastActiveAt` (trượt, idle 8h), `absoluteExpiresAt` (7 ngày tuyệt đối), `currentRefreshJti`, `previousRefreshJti`, `rotatedAt`, `generation`; TTL Redis = `min(idle còn lại, thời gian còn lại tới absolute)`. Mỗi lần refresh xoay vòng refresh token; token cũ trong grace 15s trả lại cặp token hiện hành (không xoay thêm); token cũ ngoài grace bị coi là reuse → xóa phiên + 401. Logout xóa phiên + blacklist access `jti`.
- API `/api/v1/auth/refresh` additive: trả thêm `refresh_token`, `refresh_expires_in`, `session_id` (giữ `access_token`, `expires_in`); frontend shared `SessionRefreshService` single-flight + Web Locks lưu token mới, retry request 401 đúng 1 lần; refresh thất bại → xóa storage + chuyển `/login?expired=true` một lần.
- **Vận hành Redis:** trạng thái rotation/sliding nằm trong Redis; nếu Redis bị xóa/flush, người dùng phải đăng nhập lại (refresh trả 401) — dự kiến trước khi bảo trì Redis. Không nới TTL access token 15m; muốn giảm tần suất thoát phiên điều chỉnh 3 biến `AUTH_REFRESH_*` theo chính sách bảo mật (khuyến nghị giữ mặc định 8h/7d/15s).

### 8.4. Kiểm chứng triển khai Rework 5

```bash
# Build backend (module lib + artifact) và web/mobile/inventory UI
mvn -f plugins/pom.xml -DskipTests install
mvn -f src/backend/pom.xml -DskipTests package
npm run inventory:ui:build
npm run web:build
npm run mobile:build
# Chỉ recreate dịch vụ cần thiết khi dùng docker compose (không reset volume)
docker compose build backend web
docker compose up -d backend web
# Kiểm tra
curl -fsS http://localhost:8088/q/health/ready
curl -sS -o /dev/null -w '%{http_code}\n' http://localhost:8080/modules/inventory/main.js
# DB: Flyway 12.13.0 success; cột/index mới; map-config yêu cầu token (401 nếu không token)
```

- UI mặc định **100 bản ghi/trang** (options `[20,50,100,200]`, đồng bộ URL; backend API vẫn mặc định 20/MAX 200 — không cấu hình lại backend theo 100). Rule chuẩn tại `.agents/rules/ui_ux_standards.md` và `AGENTS.md` (Data View & Sticky Scroll Table).
- Ảnh hưởng dung lượng: bundle inventory tăng do Leaflet (raw ~1,17 MB; `main.js` md5 QA đối chiếu serve==local); các module khác không tăng budget.
- Kiểm chứng thực tế Rework 5 (migration, build, test backend PG/Redis thật, QA Dual-Mode Desktop 1440×1000 + Mobile 390×844): xem [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) bản 8.0, [01_HANDOFF-S13-REWORK5-BE/DEV](../sprints/sprint_13_plugin_inventory/07_items/) và [REV-S13-006](../sprints/sprint_13_plugin_inventory/09_review/06_REV-S13-006_inventory_rework5_gate.md) 1.0 (Owner-directed; khách hàng/reviewer độc lập Pending).

---

## 9. Cập nhật follow-up 3 (2026-12-21 — static caching & cache-bust module styles, `BUG-789`)

- **Bối cảnh:** sau follow-up 2, browser đã test trước đó vẫn thấy lỗi cũ dù server đã build mới vì `index.html`/deep link không có `Cache-Control` (heuristic cache) và `/modules/<key>/styles.css` (URL không hash) bị `Cache-Control: public, max-age=31536000, immutable`; loader nạp URL cố định nên CSS mới không bao giờ được fetch lại.
- **Chính sách cache trên web container (`deployments/docker/web/nginx.conf`, đồng bộ `deployments/k8s/smoke/images/nginx.conf`):**
  | URL | `Cache-Control` | Ghi chú |
  | :--- | :--- | :--- |
  | `/`, `/index.html`, mọi deep link SPA (`/settings/...`, `/apps/...`, `/login`) | `no-cache` | Browser revalidate qua ETag/Last-Modified mỗi lần tải; luôn nhận `index.html` mới sau deploy |
  | Root asset có hash (`main-*.js`, `styles-*.css`, `chunk-*.js`, `polyfills/runtime/vendor/scripts-*.js|css`) | `public, max-age=31536000, immutable` | Tên đổi theo build; an toàn cache 1 năm |
  | Toàn bộ `/modules/**` (`main.js`, `styles.css` không hash, i18n JSON, chunk, ảnh…) | `no-cache` | `^~ /modules/` để regex root không đè; giữ `try_files $uri =404`; **không** immutable cho URL không hash |
  | Root static không hash (`i18n/`, `i18n-inventory/`, `word-calibration/`, `favicon.ico`) | `no-cache` | Revalidate mỗi lần |
  | `/healthz` | (không header) | Giữ nguyên; `/api/` proxy theo backend (`no-store`/`no-transform`) |
- **Cache-bust URL styles:** `scripts/build-web-sme.mjs` tính token SHA-256 16 hex từ nội dung 10 `modules/<key>/styles.css` và inject `<meta name="openerp-build-token" content="...">` vào `index.html`; `@shared/module-host` `versionModuleAssetUrl()` thêm `?v=<token>` cho styles ở module loader + public form/kiosk SPA; `main.js` giữ URL ổn định (`/modules/<key>/main.js`) với `no-cache`; token đổi khi CSS module đổi.
- **Lưu ý cho client đã cache bản cũ:** client đã cache `index.html` cũ (không `no-cache`) hoặc đã cache `immutable` `/modules/<key>/styles.css` trước đợt này cần **hard-refresh 1 lần (Ctrl+Shift+R / Empty Cache and Hard Reload hoặc cửa sổ ẩn danh)** để nhận `index.html` + URL styles mới; sau đó index tự revalidate và styles versioned tự cập nhật ở các deploy tiếp theo. QA 8.6 đo bằng persistent context + old-cache simulation (xem TR 8.6 §25.5–§25.6).
- **Kiểm chứng nhanh sau deploy:**
  ```bash
  for u in / /index.html /settings/apps/inventory/warehouses; do echo "== $u"; curl -sSI "http://localhost:8080$u" | grep -iE 'HTTP/|cache-control'; done
  curl -sSI http://localhost:8080/modules/inventory/styles.css | grep -i cache-control
  curl -sSI http://localhost:8080/modules/inventory/styles.css | grep -i cache-control
  curl -s http://localhost:8080/index.html | grep -o '<meta name="openerp-build-token"[^>]*>'
  ```
  Kỳ vọng: SPA `no-cache`; root hashed `public, max-age=31536000, immutable`; `/modules/inventory/styles.css` (và `?v=<token>`) `no-cache`; token meta khớp recompute từ 10 `styles.css` served; **served md5 == local dist** cho root JS/CSS + 10 module `main.js`; 4 container healthy; không reset DB/Redis/volume; backend không đổi.
- **Cấu hình khác:** `deployments/docker/web/nginx-tls.conf` proxy giữ nguyên header từ web; `deployments/k8s/base/ingress.yaml` không có annotation override cache; `deployments/k8s/smoke/images/nginx.conf` đồng bộ policy (smoke không có `/healthz` — khác biệt có sẵn). `PublicFormPageResource.java` (backend bootstrap HTML trực tiếp, ngoài scope đợt này) vẫn hardcode `/modules/form/styles.css` không query — với `/modules/**` nay `no-cache`, client mới revalidate; client cũ cần hard-refresh 1 lần; ghi nhận OBS-9 theo dõi vòng sau.
- **Tham chiếu:** [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) **8.6 §25** · [REV-S13-009](../sprints/sprint_13_plugin_inventory/09_review/09_REV-S13-009_static_cache_gate.md) (khi ban hành) · [BUG-789](../sprints/sprint_13_plugin_inventory/07_items/BUG-789_static_cache_stale_index_and_immutable_module_styles.md).

---

## 10. Cập nhật follow-up 4 (2026-12-21 — shared UI toàn màn/toàn form, doctpl snake_case, employee documents; `BUG-783/790..798/800..802`)

- **Phạm vi triển khai:** không thêm migration mới; không đổi schema/tenant/RLS/API route. Thay đổi cần rebuild **cả backend lẫn web** (do backend có sửa contract serialization + entity mapping):
  - Backend: `DocumentTemplateDtos.java` dùng `@JsonNaming(SnakeCaseStrategy)` cho 60/60 record → API doctpl trả snake_case; `EmployeeDocumentEntity.java` map thêm cột `created_at` (cột đã tồn tại từ migration `V12.3.0`, không cần Flyway mới). Đã có test `S13Followup4cIntegrationTest` (2/2) trên PostgreSQL + Redis thật; plugin document-template/employee tests BUILD SUCCESS.
  - Web: shared `app-page-header`, `app-info-tooltip`, `app-filter-toolbar/filter-field`, `app-form-grid/field/section/input-group/actions`; sửa desktop 32px/mobile ≥40px; inventory header actions wrapper + mobile filter collapse `?filters=1`; form-builder toggle field; doctpl registry/studio/source-editor; employee drawer tab IDs.
- **Lệnh rebuild/redeploy (giữ nguyên DB/Redis/volume, không `down -v`):**
  ```bash
  docker compose build backend && docker compose up -d --no-deps backend
  docker compose build web && docker compose up -d --no-deps web
  docker ps --format '{{.Names}} {{.Status}}'
  curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/healthz
  curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8088/q/health/ready
  ```
- **Kiểm chứng sau deploy (bundle 4E/QA 8.9):**
  - 4 container healthy; `/healthz` 200; backend ready 200; served `/index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`, token `eb0ffb0ef2dfea89`; 10/10 module `main.js` served==local (form cuối `c298523c5394aded2594461ae96c7013`); cache policy follow-up 3 giữ nguyên (`no-cache` index/modules/i18n/versioned styles; root hash `immutable`).
  - API: `GET /api/v1/doctpl/templates` 200 snake_case; `GET /api/v1/doctpl/templates/<id>/versions/<versionId>/data-sources` 200 (không `versions//...` 405); `GET /api/v1/employee/employees/<id>/documents` 200 (không 500).
  - UI: 1 `<h1>`/màn; filter/form desktop 32±1px/mobile ≥40px; mobile inventory filter thu gọn mặc định (`inventory-<screen>-filters-toggle` / `?filters=1`); header actions inventory hiện theo quyền; 0 console.error/404 ngoài baseline `employee /me` 404.
- **Lưu ý vận hành:** client đã cache bản cũ vẫn cần hard-refresh 1 lần như follow-up 3; platform `/platform/*`, kiosk runtime, một số drawer phụ Not Run trong QA (thiếu credential/device token) — không coi là Pass; `BUG-799` (Employee/Workflow/Form search + Org/Workflow/Form tab URL state) và `BUG-788` là Medium backlog; OBS-9 (`PublicFormPageResource` hardcode `/modules/form/styles.css`) vẫn theo dõi.
- **Tham chiếu:** [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) **8.9 §27–§28** · [REV-S13-010](../sprints/sprint_13_plugin_inventory/09_review/10_REV-S13-010_followup4_ui_standardization_gate.md) 1.0 · [Developer guide §8.8](../08_developer_guides/inventory_developer_guide.md) · [User guide §3C](../06_user_guides/sprint_13_inventory_user_guide.md#3c-follow-up-4--giao-diện-chuẩn-hóa-toàn-màn--toàn-form-2026-12-21-tr-s13-001-89).

## 11. Cập nhật follow-up 5 (2026-12-21/22 — Context Continuity `FEAT-87`, `BUG-803..809`; `REV-S13-011`)

- **Phạm vi cập nhật:** `FEAT-87` Context Continuity & Minimal Actions — nhớ kho đang thao tác theo tenant+user phía trình duyệt (localStorage key `openerp.ctx.v1.<scope>.<tenantId>.<userId>`, envelope ≤2048 byte, whitelist, không dữ liệu nhạy cảm), URL-first, smart defaults, "Tạo phiếu mới cùng kho", quick action, home/scan; P1-A attendance/catalog/document-template/employee; P1-B `/settings/modules`, `/settings/sample-records`, báo cáo XNT `from`/`to`. **Không có migration/Flyway/DB schema/API contract/permission/RLS mới**; cấu hình nginx/cache/build token giữ nguyên follow-up 3.
- **Thay đổi backend (duy nhất):** `BUG-806` — `CatalogItemService.page` + `CatalogImportExportService.export` parse `relation_type` sang enum `CatalogRelationType`; giá trị sai trả 400 đúng 4 khuôn mẫu; test mới `CatalogRelationFilterIntegrationTest` chạy PostgreSQL + Redis thật (`mvn -f plugins/pom.xml -pl catalog test` → 4/0/0/0, DB test `openerp_test_s13_5b_catalog`, Redis DB 1; không H2/mock).
- **Rebuild/redeploy đã chạy (giữ DB/Redis/volume):**
  ```bash
  npm run inventory:ui:build
  npm run web:build            # 10/10 module bundle, EXIT 0
  npm run i18n:check           # EXIT 0
  mvn -f plugins/pom.xml -pl catalog test   # PG/Redis thật 4/0/0/0 (trước khi build backend)
  docker compose build backend web
  docker compose up -d --no-deps backend
  docker compose up -d --no-deps web
  ```
- **Bundle served cuối (QA TR 8.11 §30, 2026-12-22):** 4 container healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`); `/healthz` 200; backend ready 200; served `/index.html` md5 `653fefec6870a22d12389fa82987ec85`, token `eb0ffb0ef2dfea89` (module CSS hash không đổi — không phải cache cũ; module main thay đổi bên dưới); 10/10 module `main.js` served==local — catalog `a98c19ea3a5451b2a19b956fe0a2ff3c`, attendance `5c4b015912e5ca21e1a233bc643b2792`, inventory `a24c7320d87bd2f2389b4a4dc727f75f`; cache BUG-789 intact (`/index.html` `no-cache`, root `styles-7HG2JV2N.css` `public, max-age=31536000, immutable`, `/modules/*/main.js` + `styles.css` `no-cache`).
- **Kiểm chứng sau deploy:**
  - API catalog: `GET /api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY|CLASSIFICATION|ALLOCATION|CUSTOM` → 200 đúng envelope; giá trị ngoài enum → 400 `VALIDATION_FAILED`; không còn 500.
  - Inventory: `/apps/inventory` (bare/trailing slash) → `/settings/apps/inventory/home?warehouse=<A>` (hoặc không param khi ALL/trống), replace 0 push, 1 request overview, Back về trang trước; chọn A một lần → 14 màn/F5/đóng-mở trình duyệt/logout-login UI vẫn A; deep link `?warehouse=B` thắng bộ nhớ; "Tất cả kho"/quên ngữ cảnh xóa đúng; localStorage ≤2048/whitelist/không token/PII; branch-limited forbidden fallback về ALL, 0 request cấm sau retry.
  - P1-A/P1-B: attendance root hydrate tab nhớ bằng replace, kiosk không memory; catalog default/`all` hydrate URL replace; employee tab/status/type; modules/sample-records/XNT `from`/`to`.
  - QA: `TR-S13-001` 8.10 Fail (6 bug `BUG-803..808`) → **8.11 Pass phạm vi follow-up 5B** — 6/6 bug Verified — Done, `AC-S13-006-01..08` 8/8 Pass, regression 25/25, mobile 13/13, backend catalog 4/4; evidence 8.10 `followup5-2026-12-21/` (50 PNG + 14 dữ liệu) + 8.11 `followup5b-2026-12-21/` (65 PNG + 24 dữ liệu), cross-dir md5 0.
- **Lưu ý vận hành/giới hạn:** client đã cache bản cũ vẫn cần hard-refresh 1 lần như follow-up 3; **`BUG-809` Medium backlog** — vào trực tiếp root `/settings/apps/inventory` (hoặc có `/`) khi có bộ nhớ kho vẫn áp đúng kho/URL nhưng history replace+push (+2), 2 request overview, Back kẹt home; workaround `/apps/inventory` hoặc `/settings/apps/inventory/home` (owner `sdlc-developer`, đích follow-up 6/backlog); Not Run: real cross-tenant T2, `Q-F87-04`, attendance `mpy/mpm`, catalog `system`, P2 organization/form/workflow URL state/notification/office-webapp/legacy keys/recent/presets/Ionic native/server preference, platform `/platform/*`, kiosk runtime; `BUG-788`/`BUG-799` Medium backlog giữ nguyên; OBS-9 vẫn theo dõi. Không cần backup/migrate lại vì không có migration mới; vẫn khuyến nghị `npm run sme:backup` trước mọi lần deploy theo quy trình.
- **Tham chiếu:** [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) **8.10 §29 + 8.11 §30** · [REV-S13-011](../sprints/sprint_13_plugin_inventory/09_review/11_REV-S13-011_followup5_context_continuity_gate.md) 1.0 · [Developer guide §8.9](../08_developer_guides/inventory_developer_guide.md) · [User guide §3D](../06_user_guides/sprint_13_inventory_user_guide.md#3d-follow-up-5--context-continuity--minimal-actions-2026-12-22-tr-s13-001-811) · [HANDOFF-S13-FOLLOWUP5B-DEV](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-FOLLOWUP5B-DEV.md) 0.2.
