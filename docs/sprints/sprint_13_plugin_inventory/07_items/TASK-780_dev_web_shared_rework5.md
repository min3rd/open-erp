# [TASK-780] Developer (Web/Shared/Core/Mobile) — Triển khai đợt bổ sung 2026-12-19 (Rework 5)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-780 / Task Dev Frontend / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified** — QA `TR-S13-001` 8.1 §19 Pass (12/12 AC-S13-005, FIX1 Gói A 12 bug Verified — Done, `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`); PM gate `REV-S13-006` Owner-directed |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm`, `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 · [HANDOFF-S13-REWORK5-DEV](./00_HANDOFF-S13-REWORK5-DEV.md) 0.1 · [HANDOFF-S13-REWORK5-BE](./00_HANDOFF-S13-REWORK5-BE.md) 0.1 §5 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) · [ADR-S13-008/009/010](../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) · [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) · [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) · [HANDOFF-S13-REWORK5-WEB](./00_HANDOFF-S13-REWORK5-WEB.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1-WEB](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1 |
| depends_on / blocks / parent | `TASK-773`, `TASK-774`, `TASK-779` / `TASK-781` / `FEAT-86` |
| Baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; không commit/push, không reset/xóa DB/Redis/volume, không chạm backend/postgres/redis; chỉ rebuild/restart `openerp-web`. |

## 1. Phạm vi đã triển khai (chốt theo DES)

- `plugins/inventory/web/src/**`: mục 1 phân nhóm tab/điều hướng 2 tầng (desktop + mobile accordion); mục 2 home 4 biến thể theo vai (`data-home-variant`, V4 nút lớn, V1 health/admin, recent audit entity i18n); mục 3 bản đồ Leaflet/OSM config-driven + geocoder thủ công + fallback offline/readonly; mục 4 lưới khu/kệ/ô CSS grid + view/zone/gridBin/gridWizard URL + wizard bulk (preview token, limit 100/2000, idempotency UUID); mục 5 spacing detail (`app-detail-list`/`app-detail-item`); mục 6 table footer/height chain/default 100; mục 7 code+tên (`code_name`, picker, detail); mục 8 lỗi validation 1 nơi (slot 18px cố định, global slot min-h-9, confirm summary min-h-5, bỏ toast trùng); mục 9 session refresh web + mobile; tab 2 tầng warehouse/audit/lot/reports; mobile off-canvas settings/platform (`?nav=1`).
- `src/frontend/shared/**`: `app-table` footer slot `footerId` + `scrollClass`/`scrollId` (backward compatible); `app-pagination` default `size=100`, options `[20,50,100,200]`; `sharp-input`/`sharp-select`/`sharp-textarea`/`date-field`/`month-field` error slot cố định 18px + aria; `app-detail-list`/`app-detail-item` mới; `app-tab-strip` 2 tầng `groups` (backward compatible); `SessionRefreshService` single-flight + Web Locks + rotation + retry 1 lần + redirect 1 lần; `entityLabel` + `focus-trap`; `auth-header.interceptor` retry 1 lần; `ApiService` không tự clear/redirect 401.
- `src/frontend/web/src/**` (Core): `settings-layout`/`platform-layout`/`platform-topbar` mobile off-canvas (BUG-766); auth/session (BUG-765); các màn dùng `app-table` (module-admin, platform-module-admin, tenant-list, module-switch-list, platform-user-list, audit-log-list, platform-admin-list, sample-record-list) đưa pagination vào `[table-footer]` + height chain + default 100; routes redirect size 20→100; non-table screens có wrapper cuộn riêng; i18n core vi/en 5011 key.
- `src/frontend/mobile/src/**`: session refresh interceptor (BUG-765) + login `expired=true`; default 100 cho roles/sample-records/iam service.
- i18n 100% vi/en parity (plugin web 1099 key, mirror `public/i18n-inventory` 1099 key, backend resource 1003 key có sẵn từ gói 1); Zero-Emoji; stable ID; không `.spec.ts`; không native `fetch()`; Leaflet bundle same-origin (ADR-S13-008), không CDN.
- Handoff chi tiết: [00_HANDOFF-S13-REWORK5-WEB.md](./00_HANDOFF-S13-REWORK5-WEB.md) 0.1.

## 2. Cách xử lý theo item liên quan (ghi chú bàn giao; không sửa item khác)

- `TASK-775` (UI): nav 2 tầng desktop (`inventory-navbar-groups`, `inventory-nav-group-btn-<group>`, `inventory-navbar-items`, `aria-current`), mobile accordion IDs + focus trap/Esc/backdrop/?nav=1; tab 2 tầng warehouse/audit/lot/reports trong `app-tab-strip` `groups`.
- `TASK-776` (UI): `inventory-home-screen` 4 biến thể V1–V4 + fallback, `data-home-variant`, thứ tự khối DES §3.2, V4 `inventory-home-v4-actions`/nút lớn, V1 `inventory-home-v1-health-title`, recent audit entity/actor i18n.
- `TASK-777` (UI): `inventory-warehouse-map.component.{ts,html}`, `getMapConfig()`, chọn/kéo/nhập tay/geocoder/clear, readonly, map-config/tile error/offline fallback; warehouse drawer create/edit/detail; DTO `WarehouseDto` lat/lng/address.
- `TASK-778` (UI): `inventory-location-grid.component.{ts,html}`, `inventory-location-grid-wizard.component.{ts,html}`, `bulkCreateLocations()`, pageThrough bins size 200 ≤10.000, legacy list, grid actions nối freeze/default/detail hiện có.
- `BUG-761` (spacing): shared `app-detail-list`/`app-detail-item`; áp vào warehouse, sku, audit screen + audit-json, transfer, stocktake, period, lot, list stock/card detail; confirm summary spacing D4.
- `BUG-762` (table footer): shared `app-table` root flex + vùng cuộn trong + `[table-footer]` `footerId`; áp inventory data-view/audit + core screens trong scope + module-screen-host; CSS bỏ rule chết, safe-area bằng class `.inventory-data-view-footer`.
- `BUG-763` (code+tên): `entityLabel`/`code_name` cho bảng stock/serials/receipts/issues/transfers/stock-card/aging/reports; picker lot/bin/warehouse + detail drawers hiển thị mã - tên; DTO BE mới được dùng.
- `BUG-764` (lỗi 1 nơi): error slot 18px cố định + `aria-invalid`/`aria-describedby`; global slot `min-h-9`; confirm summary `min-h-5`; bỏ toast lỗi form; xóa ID lỗi trùng `inventory-sku-uom-base-error` (giữ ID control); picker có error/errorId.
- `BUG-765` (FE/mobile refresh): shared `SessionRefreshService` + core web interceptor/AuthService + shared `auth-header.interceptor` + mobile interceptor/AuthService/login `expired=true`; rotation refresh/session; retry 1 lần; redirect 1 lần; mobile build PASS.
- `BUG-766` (mobile layout menu): settings/platform layout off-canvas `?nav=1`, nút `settings-mobile-nav-btn`/`platform-mobile-nav-btn`, drawer `settings-mobile-nav-panel`/`platform-mobile-nav-panel`, `aria-expanded`/`aria-controls`, sidebar `hidden lg:block`, root `h-dvh`.
- `REFACTOR-31` (shared/UI): shared `app-pagination` default 100 + options `[20,50,100,200]`, `PATH_LIST_DEFAULTS.pageSize=100`, inventory/core web/mobile consumers trong scope default 100, URL bỏ `size=100`; ghi chú các plugin web khác ngoài write scope chưa chuyển (handoff §4).

## 3. Kiểm chứng

- **PASS** `node scripts/sync-inventory-i18n.mjs` (EXIT 0); `npm run inventory:ui:build` EXIT 0 — `main.js` 1.166.225 bytes, md5 `a12284b5039699c5fe4dea0bd17ecb3f`; `npm run web:build` EXIT 0 (752.0s, 10 module bundles, dist 51MB); `npm run mobile:build` EXIT 0; `npm run i18n:check` EXIT 0 (vi 100%; locale khác INCOMPLETE có sẵn); parity inventory vi/en 1099/1099 plugin + mirror, 1003/1003 backend resource; 686 key literal dùng trong plugin đều có; static check 0 `.spec.ts`/inline template/emoji/`console.error` mới/`fetch()` mới/`#id` CSS mới.
- **PASS** Docker chỉ `web`: `docker compose build web` + `up -d web` EXIT 0; `openerp-web` healthy; HTTP `/` 200, `/modules/inventory/main.js` 200, `/i18n-inventory/{vi,en}.json` 200; md5 served == `a12284b5039699c5fe4dea0bd17ecb3f`; backend/postgres/redis vẫn healthy, không chạm.
- **Chưa chạy (QA `TASK-781`):** browser E2E Dual-Mode, screenshot nghiệm thu, offline tile/geocoder thật, hết hạn token thật trên trình duyệt; không tuyên bố QA Pass/Done.
- Log thật: `.tmp/s13-rework5-web-inventory-build.log`, `.tmp/s13-rework5-web-build.log`, `.tmp/s13-rework5-web-mobile-build.log`, `.tmp/s13-rework5-web-i18n-check.log`, `.tmp/s13-rework5-web-i18n-inventory-parity.log`, `.tmp/s13-rework5-web-i18n-keys-used.log`, `.tmp/s13-rework5-web-static-check.log`, `.tmp/s13-rework5-web-docker-*.log`.

## 4. Rủi ro / việc tiếp theo

- Các plugin web khác ngoài write scope (`document-template`, `attendance`, `catalog`, `form`, `workflow`, `organization`) chưa chuyển footer slot/default 100/tab groups (shared tương thích ngược); cần task follow-up nếu muốn đủ AC toàn hệ thống.
- Leaflet nằm trong main bundle inventory (raw 1.75MB) — đã nâng budget riêng inventory-plugin (warning 2MB/error 2.5MB) + `allowedCommonJsDependencies: ["leaflet"]`; tối ưu lazy-load là task sau nếu cần.
- Geocoder cần mạng ngoài; read-only map chưa có tọa độ vẫn gọi `map-config` (không render canvas/tile); wizard không lưu form state URL (theo DES §5.2).
- Chuyển PM/QA: cập nhật trạng thái **In Review**, giao `TASK-781` kiểm chứng; không đóng `Done`/`Pass` thay QA.

## 5. Kiểm chứng (đề bài ban đầu)

Ghi lệnh build thật + kết quả; không tuyên bố QA Pass. (Đã ghi chi tiết tại §3 và `00_HANDOFF-S13-REWORK5-WEB.md` 0.1.)

## 6. FIX1 Rework 5 (2026-12-19) — `Fixed — chờ QA retest` (Gói A)

- Theo work order [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) 0.1 Gói A và QA `TR-S13-001` 8.0 §18: đã sửa **12 bug** `BUG-767..777, BUG-779` (5 High: 767/771/772/773/774; 7 Medium: 768/769/770/775/776/777/779) — chi tiết nguyên nhân/bản sửa/kiểm chứng từng bug tại §7 bug file + [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1.
- Phạm vi source FIX1: shared (`session-refresh.service.ts`, `sharp-button`, `section-nav`, `table.component.ts`, `module-web-component-loader`), web Core (`settings-layout`, `platform-layout`, `styles.css`, `module-screen-host`, `organization.service.ts`, `sample-record-list`), mobile (`auth.interceptor.ts`, `organization.service.ts`), inventory web (`inventory-nav`, `inventory-location-grid.component.ts`, `inventory-plugin-shell.component.html`, `styles.css`). Không thêm i18n key/`.spec.ts`/inline template/fetch/emoji/selector `#id`.
- Kiểm chứng thật (log `.tmp/s13-rework5-fix1-web-*.log`): `npm run inventory:ui:build` EXIT 0 (73.697s, inventory main md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` EXIT 0 (323.2s, 10 module bundles); `npm run mobile:build` EXIT 0 (54.914s); `npm run i18n:check` EXIT 0; parity inventory 1099/1099, core 5011/5011, mobile 3782/3782; static 0 vi phạm (0 spec/inline/fetch/emoji/console.error/#id selector/stale `/api/v1/organization`); chỉ rebuild/restart `openerp-web` healthy (id `8955b42a908d…`), backend/postgres/redis giữ nguyên, HTTP `/` + 7 module `main.js` 200 md5 served==local; developer smoke 19/19 PASS + consumer smoke `/settings/modules`/`document-template/templates` PASS; `check-docs.mjs` EXIT 0 (0 lỗi).
- Trạng thái: `In Review — FIX1 chờ QA retest`; **không** Done/Verified/Closed/QA Pass; không commit/push. QA retest `TR-S13-001` 8.1 (gồm các phần chưa smoke: mobile Ionic runtime, platform mobile Blocked, các tương tác export/context menu/full flow, consumer shared khác) theo §5 handoff WEB.
