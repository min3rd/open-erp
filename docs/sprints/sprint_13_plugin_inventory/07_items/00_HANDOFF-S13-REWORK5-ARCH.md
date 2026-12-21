# [HANDOFF-S13-REWORK5-ARCH] Work order PM → `sdlc-architect`: thiết kế SOL/ADR/DES-S13-003 cho 10 yêu cầu 2026-12-19

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK5-ARCH / Sprint 13 — Rework 5 (2026-12-19) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-architect`**; người nhận Accepted/Returned Pending |
| Ngày giao / người giao / người nhận | 2026-12-19 / `sdlc-pm` / `sdlc-architect` (`TASK-773`); kết quả báo PM (`TASK-774`) |
| Item liên quan | [TASK-773](./TASK-773_architect_rework5_design.md) · [TASK-774](./TASK-774_pm_gate_conf_des_rework5.md) · [TASK-775](./TASK-775_inventory_tabs_navigation_grouping.md) · [TASK-776](./TASK-776_inventory_role_based_home_layout.md) · [TASK-777](./TASK-777_inventory_warehouse_map_location.md) · [TASK-778](./TASK-778_inventory_location_grid_config.md) · [BUG-761](./BUG-761_detail_label_value_spacing.md) · [BUG-762](./BUG-762_table_footer_obscured_all_tables.md) · [REFACTOR-31](./REFACTOR-31_default_page_size_100_and_rule_sync.md) · [BUG-763](./BUG-763_codes_only_display_missing_names.md) · [BUG-764](./BUG-764_duplicate_validation_error_layout_shift.md) · [BUG-765](./BUG-765_session_expires_15_minutes.md) · [BUG-766](./BUG-766_mobile_layout_menu_always_open.md) · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |
| Nguồn quyết định | Yêu cầu trực tiếp người dùng 2026-12-19 (**Owner-directed**) + PM gate CONF-S13-005 (`TASK-774` phần 1, Accepted — Owner-directed; khách hàng/reviewer độc lập Pending) |
| Đầu vào (đã kiểm bởi PM) | [READ-S13-001](../00_READING_GUIDE.md) 2.6/2.7 §5.2, §11 · [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) 0.1 · [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 · [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 (**Accepted — Owner-directed, PM gate 2026-12-19**; customer pending) · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree docs PM/BA Rework 5 (chưa commit); 4 container healthy; `check-docs` 0 lỗi (195 files) |

## 1. Mục tiêu & phạm vi

Thiết kế đầy đủ trước code cho 10 yêu cầu (AC-S13-005-01..12) theo kiến trúc **Modular Monolith SME** (ADR-S22-001 1.0): một backend Quarkus, một web dist same-origin `/modules/inventory/main.js`, schema `public` + `tenant_id` + RLS fail-closed, Redis, Entity Registry `module_key=inventory`, 4 khuôn mẫu API, DTO định kiểu, `ResponseKey`, 100% i18n, Zero-Emoji, stable ID, không `.spec.ts`, không H2/in-memory mock DB, không REST/gRPC/Kafka nội bộ.

## 2. Quyết định PM cho các câu hỏi mở CONF-S13-005 §4/§6 (ghi tại §8 CONF)

| Mã | Quyết định PM (Owner-directed 2026-12-19; khách hàng/reviewer độc lập Pending) |
| :--- | :--- |
| `Q-R5-01/02` | Giữ 5 nhóm inventory + cấp 2 + tab nội màn 2 tầng trong phạm vi plugin/shared UI; **không** mở rộng contract manifest Core mới (`TASK-686/687` giữ nguyên). |
| `Q-R5-03/04` | Dùng permission 4 vai tại `CONF-S13-004` §1.4; ưu tiên phân loại V4 (operator-like: `voucher:post` + `stocktake:manage`, không `voucher:approve`) → quản lý (V3/V1/V2 theo permission) → fallback; V1/V2/V3 cùng khung data-first khác thứ tự khối; V4 nút hành động lớn highlight trước. |
| `Q-R5-05/06/07` | Duyệt **Leaflet 1.9.x** bundle same-origin (không CDN) + **OSM tile** mặc định + tìm kiếm **Nominatim** thủ công (không autocomplete, ≤1 req/s, attribution) + nhập tay tọa độ; URL tile/geocoder **cấu hình được**; lưu `latitude`/`longitude` nullable (+ `address` nullable nếu chọn); **bắt buộc fallback khi tile lỗi/không có mạng** (không chặn nhập/lưu tọa độ). Bằng chứng PM: `tile.openstreetmap.org` không resolve được từ shell hiện tại (`curl` exit 6) → QA phải kiểm cả fallback offline; CSP/network ghi deployment guide (hiện nginx chưa đặt CSP). Ngoại lệ thư viện thứ 3 được duyệt vì người dùng yêu cầu trực tiếp — ghi ADR + cập nhật rule. |
| `Q-R5-08/09/10` | Dùng đúng `warehouse_zones`/`warehouse_racks`/`warehouse_bins`; cột lưới nullable additive (vd `grid_row`, `grid_col`, `grid_level` — Architect chốt tên) qua migration Flyway mới; API bulk idempotent có validate toàn bộ/giới hạn rõ/lỗi từng phần (hoặc phương án an toàn tương đương) giữ tương thích API lẻ; bản ghi cũ `NULL` fallback danh sách phẳng; không xóa cứng bin có tồn. |
| `Q-R5-11` | Chuẩn spacing label–giá trị dùng chung (shared detail layout/utility), giữ density 12px, không tràn mobile; Architect chốt class/px. |
| `Q-R5-12/13` | UI mặc định `size=100`, options `[20,50,100,200]`, gửi `size=100` tường minh; áp dụng mọi consumer `@shared` table/pagination/path-list-state (core web + module UI + shared mobile nếu có); backend giữ default 20/`MAX_PAGE_SIZE=200`, **không** fix cứng size=100 trong service (`AGENTS.md` điều 25); PM cập nhật `ui_ux_standards.md` §7.1 + AGENTS.md (ghi rõ 2 khái niệm). Phạm vi “tất cả bảng”: inventory + settings/module-admin + platform/tenants + sample-records + các màn dùng shared table/pagination. |
| `Q-R5-14` | Gộp `mã` + `tên` cùng ô/cột (mã chính, tên dòng phụ hoặc `mã - tên` có tooltip), fallback mã khi tên rỗng; mở rộng DTO additive khi thiếu tên; không UUID thô. |
| `Q-R5-15` | **Policy phiên mặc định (Owner-directed; khách hàng có thể chỉnh sau):** access token 15 phút; refresh token + Redis session **sliding idle 8 giờ**, absolute tối đa **7 ngày**; xoay vòng refresh token + reuse detection (response refresh additive trả refresh token mới); shared single-flight refresh interceptor cho core web, **module UI/shared (`authHeaderInterceptor`, shared `ApiService`)**, mobile; retry 1 lần; 401 khi refresh thất bại mới xóa phiên/redirect 1 lần; logout thu hồi; TTL cấu hình qua `application.properties`/env. Nguyên nhân gốc đã xác nhận: `src/frontend/shared/services/auth-header.interceptor.ts` và `src/frontend/shared/services/api.service.ts` xóa session ngay khi 401, không refresh (module UI dùng shared) — bổ sung test backend PG/Redis thật. |
| `Q-R5-16` | Menu mobile: `settings-layout` + `platform-layout` ẩn menu mặc định dưới `lg`, mở off-canvas drawer bằng nút `>=40px`, route-driven (`?nav=1` hoặc tương đương có bằng chứng F5/Back/Forward), đóng khi chọn/Esc/overlay, focus trap; desktop giữ nguyên; không xung đột `mobile-nav-drawer`/topbar/inventory nav. |

## 3. Đầu ra bắt buộc & write scope Architect

Chỉ ghi trong `docs/sprints/sprint_13_plugin_inventory/`:
- `05_solutions/10_SOL-S13-003_inventory_feedback_solution.md` (SOL-S13-003 0.1) — phương án tổng, trade-off, dependency.
- `05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md`, `12_ADR-S13-009_session_refresh_sliding_rotation.md`, `13_ADR-S13-010_shared_ui_table_error_detail_page_size.md` (ADR-S13-008..010 0.1; có thể gộp/đổi tên miễn giữ ID).
- `06_designs/architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md` 0.1
- `06_designs/db/04_DES-DB-S13-004_inventory_feedback_db.md` 0.1 — migration mới **V12.13.0__...** (tên file phải chốt; nằm trong `src/backend/src/main/resources/db/migration/`, additive nullable, CHECK, index, RLS/role, Entity Registry field list, rollback/backup note; không sửa migration cũ `V12.10.0`).
- `06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md` 0.1 — warehouse location fields/endpoint, bulk location API (nếu chọn), DTO lookup bổ sung tên, refresh token rotation additive (nếu cần), đúng 4 khuôn mẫu, `ResponseKey`, error codes, permission, audit, tenant/RLS.
- `06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md` 0.1 — nav/tab phân tầng, home theo vai (ma trận V1–V4), bản đồ Leaflet/OSM + fallback/CSP/config, lưới khu/kệ/ô, spacing detail, footer bảng + default 100, hiển thị mã+tên, lỗi 1 nơi không shift, mobile off-canvas; stable ID mới (`inventory-*`), i18n keys (vi/en), 100% i18n/Zero-Emoji, route-driven, desktop `1440×1000` + mobile `390×844`, touch `>=40px`, `overflow=0`.
- Cập nhật `06_designs/01_TRACE-S13-001_ac_traceability.md` → **0.3** (giữ lịch sử, thêm §11 truy vết `AC-S13-005-01..12` → DES → item → test/evidence; ghi rõ phần Not Run/Chưa kiểm chứng).
- Cập nhật chính `TASK-773` (trạng thái In Review + bàn giao) và tạo handoff `00_HANDOFF-S13-REWORK5-ARCH-OUT.md`? (PM không bắt buộc; ghi bàn giao trong `TASK-773`).
- **Không** sửa code, migration, `.agents/rules/**`, `00_READING_GUIDE.md`, BA docs, item khác, TR/TP/guides; không commit/push; không chạy thay đổi DB/container.

## 4. Kiểm chứng & điều kiện hoàn thành

- Mọi AC-S13-005-01..12 truy vết được AC → DES (DB/API/UI) → item → cách QA kiểm; nêu rõ file/dòng code hiện trạng cho nguyên nhân bug (đặc biệt phiên: shared interceptor/ApiService; mobile menu: settings-layout/platform-layout; footer bảng; lỗi trùng SKU/stocktake/issue drawer).
- Nêu rõ dependency/consumer bị ảnh hưởng (shared `@shared` components, core web/mobile, các module dùng shared table/pagination) và thứ tự triển khai (shared trước plugin/web/mobile).
- Không còn blocker kỹ thuật trước code; phần cần khách hàng xác nhận (TTL cụ thể, mẫu mã lưới, provider bản đồ khác) ghi rõ mặc định Owner-directed + cách cấu hình.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → 0 lỗi; ghi kết quả thật.

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-architect` | — | Pending | — |
