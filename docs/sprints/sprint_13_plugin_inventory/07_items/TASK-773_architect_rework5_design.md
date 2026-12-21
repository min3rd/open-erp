# [TASK-773] Architect — Thiết kế SOL/ADR/DES-S13-003 cho 10 yêu cầu 2026-12-19

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-773 / Task Architect / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified (PM gate DES `TASK-774` phần 2, Accepted — Owner-directed 2026-12-19; khách hàng/reviewer độc lập Pending)** |
| Owner/agent / reviewer | `sdlc-architect` / `sdlc-pm` (gate `TASK-774`) |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 (Accepted — Owner-directed) · [HANDOFF-S13-REWORK5-ARCH](./00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 (Issued) |
| depends_on / blocks / parent | `TASK-772` / `TASK-774`, `TASK-779`, `TASK-780` / `FEAT-86` |

## 1. Mục tiêu & write scope

Thiết kế đầy đủ trước code cho mục 1–10: `05_solutions/10_SOL-S13-003_*`, `ADR-S13-008..010` (map/grid/migration; session lifecycle; shared UI standards), `06_designs/architecture/03_DES-ARCH-S13-003_*`, `db/04_DES-DB-S13-004_*`, `api/04_DES-API-S13-004_*`, `ui/03_DES-UI-S13-003_*`, cập nhật `06_designs/01_TRACE-S13-001_ac_traceability.md` (0.3) và chính file này. Không sửa code, rule, item khác.

## 2. Điều kiện hoàn thành

Đủ contract DB (migration Flyway mới, nullable, không phá dữ liệu, Entity Registry/RLS), API (4 khuôn mẫu, DTO định kiểu, `ResponseKey`), UI (route-driven, stable ID, 100% i18n, Zero-Emoji, desktop + mobile 390×844, fallback bản đồ offline/CSP), quyết định phiên đăng nhập (không đăng xuất sau 15 phút; refresh/sliding), chuẩn shared table footer/page-size 100/validation/detail spacing/code+tên; truy vết đủ AC-S13-005-xx; không còn blocker trước code. Ghi rõ giới hạn/kiểm chứng.

## 3. Bàn giao cho PM (0.1 — 2026-12-19, `Self-reviewed`, không tự duyệt)

### 3.1. File đã tạo/cập nhật

| File | Phiên bản | Nội dung chính |
| :--- | :---: | :--- |
| [SOL-S13-003](../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) | 0.1 | Phương án tổng 10 yêu cầu → `AC-S13-005-01..12`, nhóm giải pháp A–E, 14 trade-off, dependency/consumer, thứ tự shared→backend→plugin→core/mobile→QA/docs, rủi ro, điểm cần khách hàng xác nhận |
| [ADR-S13-008](../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) | 0.1 | Leaflet 1.9.x same-origin (ngoại lệ thư viện thứ 3), OSM tile + Nominatim thủ công, config runtime, fallback offline, CSP/deployment; schema lưới zone/rack/bin, cột nullable additive, migration `V12.13.0`, Entity Registry, RLS, bulk API |
| [ADR-S13-009](../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md) | 0.1 | Access 15m; sliding idle 8h; absolute 7d; rotation + grace 15s + reuse detection; Redis `lastActiveAt`/TTL; `RefreshTokenResponse` additive; shared refresh coordinator single-flight cho shared/core/mobile; test PG/Redis thật; giới hạn `localStorage` |
| [ADR-S13-010](../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) | 0.1 | Shared footer bảng cố định (BUG-762), UI default 100 + backend default 20/không fix cứng (REFACTOR-31), lỗi 1 nơi không shift (BUG-764), spacing detail (BUG-761), mã+tên (BUG-763), nav/tab (TASK-775), home theo vai (TASK-776), mobile off-canvas (BUG-766), consumer bị ảnh hưởng |
| [DES-ARCH-S13-003](../06_designs/architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md) | 0.1 | Kiến trúc/luồng F1–F8, ranh giới Core/Plugin/Shared, impact map, RLS/Redis key, API summary, config properties, deploy/CSP, thứ tự rollout, ma trận kiểm chứng |
| [DES-DB-S13-004](../06_designs/db/04_DES-DB-S13-004_inventory_feedback_db.md) | 0.1 | DDL chi tiết `V12.13.0__inventory_feedback_columns.sql` (`warehouses.latitude/longitude/address`, `warehouse_racks.grid_row`, `warehouse_bins.grid_row/grid_col/grid_level`, CHECK, partial unique, index), Entity Registry, RLS/tenant, migration/rollback/backup, ghi rõ mục không cần cột mới, test plan DB |
| [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) | 0.1 | Contract warehouse location (mở rộng POST/PUT + `clear_location`), `GET /workspace/map-config`, bulk location API (all-or-nothing, limit 100/2000, idempotency Redis), DTO enrichment tên, `POST /auth/refresh` additive, error codes/`ResponseKey`, permission/audit, file backend cần sửa, test plan |
| [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) | 0.1 | Nav/tab 2 tầng, home V1–V4, bản đồ trong drawer kho (pick/drag/nhập tay/tìm/xóa/offline/attribution), lưới khu/kệ/ô + wizard preview/bulk, spacing detail, footer bảng/default 100, mã+tên, lỗi 1 nơi không shift, mobile off-canvas settings/platform, stable ID mới/giữ canonical, i18n vi/en, file UI sửa (shared/plugin/core web/mobile), kịch bản QA Dual-Mode |
| [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) | **0.3** | Additive §11 truy vết `AC-S13-005-01..12` → SOL/ADR/DES → route/ID/API/DB/permission → QA/evidence → item/nguồn BA; giữ §1–§10 lịch sử; `Not Run — thiết kế 0.3`, `Evidence Chưa có` |
| File này (`TASK-773`) | 1.0 | Cập nhật trạng thái `In Review` + bàn giao (chỉ item của Architect trong write scope) |

### 3.2. Tóm tắt quyết định thiết kế chính

- **DB/migration:** duy nhất 1 migration mới `V12.13.0__inventory_feedback_columns.sql` (nullable additive, không sửa dữ liệu cũ, không DDL runtime): `warehouses.latitude NUMERIC(9,6)`, `longitude NUMERIC(9,6)`, `address VARCHAR(512)`; `warehouse_racks.grid_row INT`; `warehouse_bins.grid_row/grid_col/grid_level INT` + CHECK miền/cặp + partial unique `uq_rack_grid_row`, `uq_bin_grid_slot` + index `idx_bin_grid_zone`; Entity Registry `module_key="inventory"` cập nhật field; RLS/tenant/grants kế thừa hiện có.
- **Map:** Leaflet 1.9.x bundle same-origin (không CDN, không offline tile cache), OSM tile + Nominatim gọi thủ công 1 req/s không autocomplete; cấu hình runtime qua `GET /api/v1/inventory/workspace/map-config` (env `openerp.inventory.map.*`); fallback offline vẫn nhập/lưu tọa độ tay; CSP chưa bật trong R5, ghi hướng dẫn deployment.
- **API:** không thêm endpoint `/warehouses/{id}/location` riêng — mở rộng additive `POST/PUT /warehouses` (`latitude`,`longitude`,`address`,`clear_location`); bulk `POST /warehouses/{id}/locations/bulk` transaction all-or-nothing, giới hạn 100 kệ/2000 ô, `idempotency_key` Redis; DTO enrichment tên batch không N+1; `POST /api/v1/auth/refresh` additive `refresh_token`/`refresh_expires_in`/`session_id`; backend default `size=20` giữ nguyên, UI gửi `size=100` tường minh; `ResponseKey` mới + error codes i18n.
- **UI:** nav desktop 2 tầng (5 nhóm + mục theo nhóm active), tab nội màn 2 tầng qua shared `app-tab-strip` `groups`, mobile `?nav=1`; home 4 biến thể theo permission V4 `action-first` → V3 `data-ops` → V2 `data-master` → V1 `data-admin` → fallback, V4 nút lớn `min-h-12` trên cùng; lưới kệ×ô `?view=grid|list` + wizard stacked `?gridWizard=1` + fallback legacy; shared `app-detail-list`/`app-detail-item`, `app-table` `[table-footer]` + `footerId` + height chain, `sharp-*` slot lỗi cố định 18px/`reserveErrorSpace`, `app-pagination` default 100 `[20,50,100,200]`; mobile off-canvas settings/platform `?nav=1`; mã+tên `code_name`/`entityLabel`; stable ID prefix `inventory-*` giữ canonical.
- **Session:** access 15m, sliding idle 8h, absolute 7d, rotation + grace 15s + reuse detection; Redis `lastActiveAt`/TTL; shared refresh coordinator single-flight, retry request gốc 1 lần, redirect `/login?expired=true&returnUrl=` 1 lần, không loop; mobile cập nhật tokenSignal.

### 3.3. Kiểm chứng & giới hạn

- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory`: kết quả thật `{"markdownFiles":204,"checkedLinks":3520,"checkedItems":863,"checkedDocumentIds":173,"errors":[]}` — **PASS, 0 lỗi** (chi tiết §3.5).
- **Chưa kiểm chứng runtime:** không chạy build/test/DB/Redis/browser/network tile trong bước Architect; toàn bộ hành vi là thiết kế (`Not Run — thiết kế 0.3`, `Evidence Chưa có`), QA/Dev kiểm chứng sau gate DES.
- **Không sửa ngoài write scope:** không chạm `src/**`, migration cũ, rule, reading guide, BA/CONF, item khác, TR/evidence; không commit/push.

### 3.4. Điểm PM cần quyết tại gate DES `TASK-774` phần 2

1. Chấp nhận ngoại lệ thư viện thứ 3 `leaflet` 1.9.x same-origin + OSM tile/Nominatim công khai + cấu hình runtime (các điểm `OPEN-R5-xx` tại SOL §6); CSP chưa bật trong R5 (ghi deployment guide).
2. Chốt policy phiên (access 15m / sliding 8h / absolute 7d / grace 15s) và xác nhận khách hàng (`Q-R5-15`).
3. Chốt mẫu mã kệ/ô mặc định, limit bulk 100 kệ/2000 ô, `reserveErrorSpace=true`, phạm vi QA “tất cả bảng” (consumer list trong ADR-010/DES-UI §11), giới hạn 10.000 ô khi tải lưới.
4. Xác nhận việc giữ backend default `size=20` (không sửa service) + UI default 100 và cập nhật rule `ui_ux_standards.md` ở `TASK-782`.
5. Xác nhận `CONF-S13-005` 0.1 là Owner-directed (khách hàng/reviewer độc lập còn Pending) và không tự ghi `DES Approved`; giao `TASK-779`/`TASK-780` chỉ sau khi gate DES đạt.

### 3.5. Kết quả kiểm chứng tài liệu (chạy thật)

- Lệnh: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory`
- Kết quả thật (2026-12-19): `{"markdownFiles":204,"checkedLinks":3520,"checkedItems":863,"checkedDocumentIds":173,"errors":[]}` — **PASS, 0 lỗi** (sau khi sửa đường dẫn tương đối trong `06_designs/{api,architecture,db}`).
- `git status --short`: chỉ có tài liệu trong `docs/sprints/sprint_13_plugin_inventory/` thuộc write scope (và thay đổi có sẵn từ BA/PM trước lượt này); 0 file `src/**`, migration, config, rule, reading guide, item khác, TR/evidence; không commit/push.

## 4. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Hoàn tất bộ `SOL-S13-003`/`ADR-S13-008..010`/`DES-ARCH-DB-API-UI-S13-003/004` 0.1, `TRACE-S13-001` 0.3; cập nhật bàn giao; `check-docs.mjs` PASS 0 lỗi | In Review (`Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |

## 4. PM gate DES `TASK-774` phần 2 — 2026-12-19

- **Accepted — Owner-directed**: `SOL-S13-003`, `ADR-S13-008..010`, `DES-ARCH/DB/API/UI-S13-003/004`, `TRACE-S13-001` 0.3 đủ điều kiện **Design Ready for Dev**; `check-docs` 0 lỗi (204 files, PM tự chạy).
- Quyết định PM tại [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §9 và [HANDOFF-S13-REWORK5-DEV](./00_HANDOFF-S13-REWORK5-DEV.md); không phải QA Pass/Done runtime; khách hàng/reviewer độc lập Pending.
