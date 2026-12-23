# [BUG-813] Sidebar Core hiển thị raw key `CRM_SCREEN_TITLE`, `CRM_MENU_*` trên mọi màn CRM (thiếu key trong từ điển host `/i18n/*.json`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-813 / Bug i18n (raw key) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Medium** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện trên mọi ảnh chụp CRM; vi phạm 100% i18n / 0 raw key, không chặn thao tác nghiệp vụ) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-web` :8080 image rebuild), tenant `qa-s14-crm`, locale `vi` |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (100% i18n, Zero-Emoji), `DES-UI-S14-001` §6 (i18n), `TR-S14-001` 1.0 §UI/§Viewport; liên quan `TASK-811` (i18n merge) / `ModuleRegistry`; write scope gợi ý: `src/frontend/web/public/i18n/{vi,en}.json` hoặc bước merge i18n trong `scripts/build-web-sme.mjs` / `plugins/crm/web/src/i18n/*` |

## 1. Hiện tượng và hệ quả

Trên mọi màn CRM (1440×1000, 1366×768, 840×700, 840×560, 911×433, 390×844), sidebar "CÀI ĐẶT QUẢN TRỊ" hiển thị nhóm `CRM_SCREEN_TITLE` và các mục `CRM_MENU_LEADS`, `CRM_MENU_CUSTOMERS`, `CRM_MENU_OPPORTUNITIES`, `CRM_MENU_QUOTATIONS`, `CRM_MENU_ORDERS`, `CRM_MENU_CONTRACTS`, `CRM_MENU_RECEIVABLES`, `CRM_MENU_RETURNS`, `CRM_MENU_TICKETS`, `CRM_MENU_ACTIVITIES`, `CRM_MENU_REPORTS` dưới dạng raw key thay vì nhãn tiếng Việt/Anh.

Nguyên nhân: `ModuleRegistry` khai báo screen/menu của CRM bằng các key `CRM_SCREEN_TITLE`/`CRM_MENU_*` (`src/backend/.../core/module/ModuleRegistry.java:459-461`); các key này chỉ có trong `plugins/crm/web/src/i18n/{vi,en}.json` và được serve tại `/modules/crm/i18n/*.json`, **không có** trong từ điển host `/i18n/{vi,en}.json` (`src/frontend/web/public/i18n/*.json` — 0 lần xuất hiện) mà sidebar Core dùng để dịch.

## 2. Tái hiện

1. Đăng nhập admin (locale `vi`) trên `http://localhost:8080`.
2. Mở bất kỳ màn CRM nào (ví dụ `/settings/apps/crm/leads` hoặc `/settings/apps/crm/home`).
3. Quan sát sidebar trái: nhóm `CRM_SCREEN_TITLE`, các mục `CRM_MENU_LEADS`…`CRM_MENU_REPORTS` hiển thị nguyên key.
4. Đối chiếu `GET /i18n/vi.json` (không chứa các key trên) và `GET /modules/crm/i18n/vi.json` (có `"CRM_MENU_LEADS": "Tiềm năng"`, `"CRM_SCREEN_TITLE": "Quản lý khách hàng"`).

## 3. Actual và expected

- **Actual:** raw key hiển thị trên sidebar Core ở tất cả viewport (ảnh `f01-leads-list-admin.png`, `vp-911x433-leads.png`, `vp-390x844-home.png`).
- **Expected (100% i18n, 0 raw key):** sidebar hiển thị nhãn dịch (`Quản lý khách hàng`, `Tiềm năng`, `Khách hàng`, …) theo `vi`/`en`; không còn raw key ở bất kỳ màn nào.
- **Evidence:** ảnh `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-22/f01-leads-list-admin.png`, `vp-911x433-leads.png`, `vp-390x844-home.png`; `.tmp/qa-s14/results-browser-flows.json`, `.tmp/qa-s14/results-browser-viewports.json`; ghi chú quét text raw key (`.tmp/qa-s14/pwlib.mjs scanText`).

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / mở màn CRM ở 6 viewport | Raw key `CRM_SCREEN_TITLE`, `CRM_MENU_*` trên sidebar / nhãn dịch đầy đủ, 0 raw key | **Fail** | `f01-leads-list-admin.png`, `vp-911x433-leads.png` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / host dist `dist/web/browser/i18n/{vi,en}.json` + probe sidebar vi/en trên local dist | Thêm 15 key vào `src/frontend/web/public/i18n/vi.json` + `en.json` (`MODULE_CRM_NAME`, `MODULE_CRM_DESCRIPTION`, `CRM_SCREEN_TITLE`, 12 key `CRM_MENU_*`); `npm run i18n:check` EXIT 0 (web vi 100% missing=0; en reference 5028 key); host dist chứa đủ key; probe sidebar vi/en 0 raw key (`CRM_SCREEN_TITLE`/`CRM_MENU_*`) | **Fixed — chờ QA retest** (chỉ sửa `vi.json`/`en.json` theo write scope; 11 locale host khác vốn đã incomplete và không bị sửa) | `.tmp/dev-814/i18n-check.log`, `.tmp/dev-814/probe2.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `static-check-v2.mjs`; `scan-ids.mjs` (22 màn); `browser-flows.mjs` | Host `/i18n/{vi,en}.json` có `CRM_SCREEN_TITLE` + 12 `CRM_MENU_*` (vi/en parity, crm i18n parity); scan 22 màn `rawKeyScreens=[]`; sidebar vi/en 0 raw key; 0 emoji / kỳ vọng 0 raw key sidebar trên mọi màn | **Verified** | `static-check-results-v2.json` `i18n.host.*`/`crm-sidebar-keys`, `results-id-scan.json`, `results-browser-flows.json` `F10.last-screen.rawkeys` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` bổ sung các key menu CRM vào từ điển host (hoặc merge i18n module vào `/i18n/*.json` trong pipeline build, giữ parity `vi`/`en`); kiểm tra không hồi quy 10 module cũ.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** đã thêm `MODULE_CRM_NAME`, `MODULE_CRM_DESCRIPTION`, `CRM_SCREEN_TITLE`, `CRM_MENU_LEADS`, `CRM_MENU_CUSTOMERS`, `CRM_MENU_OPPORTUNITIES`, `CRM_MENU_QUOTATIONS`, `CRM_MENU_ORDERS`, `CRM_MENU_CONTRACTS`, `CRM_MENU_RECEIVABLES`, `CRM_MENU_RETURNS`, `CRM_MENU_TICKETS`, `CRM_MENU_ACTIVITIES`, `CRM_MENU_REPORTS`, `CRM_MENU_MY_TASKS` vào `src/frontend/web/public/i18n/vi.json` + `en.json` (giá trị khớp module CRM); `npm run i18n:check` EXIT 0, vi/en 100%; probe sidebar `vi`/`en` 0 raw key. Lưu ý: 11 locale host còn lại vốn đã incomplete (không nằm trong write scope, không sửa); do `en` reference tăng 15 key, số missing của các locale đó tăng 136→151 nhưng `i18n:check` vẫn exit 0 (non-strict). QA retest: chụp sidebar `vi`/`en`, quét 0 raw key, cập nhật cùng `TR-S14-001` + ảnh mới.
- QA re-test: chụp lại sidebar ở `vi`/`en`, quét 0 raw key; cập nhật cùng `TR-S14-001` + ảnh mới.
