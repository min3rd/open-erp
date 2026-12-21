# [BUG-774] Mobile settings drawer trùng ID với sidebar desktop ẩn và thiếu stable ID (12/24 mục, summary nhóm không id)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-774 / Bug UI/stable-ID (Core settings layout + shared section-nav) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **High** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F11`) / đề xuất `sdlc-developer` (`settings-layout.component.html` — render `<app-section-nav>` 2 lần trong DOM; `settings-layout.component.ts` `menuTree`/`moduleMenuScreens` thiếu `itemId`; shared `section-nav.component.html` summary không id) |
| AC / flow / mức | AC-S13-005-11(e) + Stable Element ID Invariant (AGENTS.md mục 35 / ui_ux_standards Mục 8), AC-S13-005-12(b) · flow `R5-F11` (s3, s6, s7) · **High** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080; tenant `qa-s22-demo`; user admin; mobile emulation `390×844`. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-11(e) + AC-S13-005-12(b) + điều kiện 0 High mở · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [BUG-766](./BUG-766_mobile_layout_menu_always_open.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Rework 5 thêm off-canvas mobile `#settings-mobile-nav-panel` chứa `<app-section-nav hostId="settings-layout-nav-mobile">` nhưng desktop sidebar `<aside>` (ẩn bằng `hidden lg:block`, vẫn nằm trong DOM) cũng render `<app-section-nav>` với cùng `menuItems()` và cùng `itemId`. Khi mở panel mobile, DOM có 2 phần tử cùng `id` cho mọi mục có `itemId`; ngoài ra phần lớn mục menu (core + module manifest) không có `itemId` nên không có `id`, summary nhóm cũng không có `id`. Điều này vi phạm Stable Element ID Invariant (id duy nhất, ASCII kebab-case, không trùng) và khiến script QA chọn `#module-admin-menu-item` / `#inventory-menu-*` trúng phần tử desktop đang ẩn thay vì mục trong panel mobile.

## 2. Kỳ vọng (Expected)

- Trong DOM khi mobile panel mở: không có bất kỳ `id` trùng; mọi link/nút/summary điều hướng hiển thị trong panel có `id` ổn định duy nhất theo khuôn mẫu `<module>-<screen>-<element>[-<key>]` (ví dụ `settings-nav-mobile-item-roles`, `settings-nav-mobile-group-inventory`…).
- Desktop sidebar có ID riêng (hoặc panel mobile dùng prefix/id khác nhau); script chọn bằng `#id` trực tiếp điều hướng đúng trên mobile.

## 3. Thực tế (Actual)

`R5-F11` s3 (mobile mở panel settings, user admin):
- `dupIds=["module-admin-menu-item","module-admin-menu-item-label","inventory-menu-warehouses","inventory-menu-warehouses-label","inventory-menu-skus","inventory-menu-skus-label","inventory-menu-stock","inventory-menu-stock-label","inventory-menu-receipts","inventory-menu-receipts-label", …]` (probe cắt 10 nhóm đầu; còn `inventory-menu-issues/transfers/stocktakes/stock-card/reports/period-locks` và label tương ứng). Kiểm DOM xác nhận mỗi id có 2 phần tử: 1 trong `aside.hidden.lg:block` (ẩn, `rect 0×0`), 1 trong `#settings-mobile-nav-panel` (hiện, `351×40`).
- `noIdItems=12/24` phần tử tương tác hiển thị trong panel không có `id`: nút collapse `(no-id)` "Thu gọn menu" (xem BUG-775); link "Quản Lý Vai Trò & Phân Quyền" (`/settings/roles`); 3 summary nhóm `DỮ LIỆU`/`HỆ THỐNG`/`QUẢN LÝ KHO`; các link module `attendance/catalog/document-template/employee/in-app-notification/office-webapp/org-structure/workflow` (chỉ `module-admin-menu-item` và các `inventory-menu-*` có `itemId`).
- Hệ quả đo được: `R5-F11` s6/s7 phải chọn summary theo text và link theo `a[href="/settings/apps/catalog"]` vì không có stable ID; `locator('#module-admin-menu-item')` resolve phần tử desktop ẩn (`element is not visible`).

## 4. Bước tái hiện

1. Đăng nhập admin trên mobile `390×844`, mở `/settings/roles`, bấm `#settings-mobile-nav-btn`.
2. Đếm các `[id]` trùng trong DOM → thấy các cặp `module-admin-menu-item`, `inventory-menu-*` và `-label` trùng giữa sidebar desktop ẩn và panel mobile.
3. Liệt kê `a,button` hiển thị trong `#settings-mobile-nav-panel` → 12/24 không có `id` (gồm link đầu tiên, 3 group summary, nhiều link module).
4. Thử chọn mục bằng `#inventory-menu-*`/`#module-admin-menu-item` → trúng bản desktop ẩn hoặc cần scope `#settings-mobile-nav-panel #...`.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F11` s3 (`noIdItems=12/24`, `dupIds`, `invariantIssues=dupIds=...`), probe `mobile:roles-panel-open`.
- [`02-settings-mobile-panel-open-nonexpanded.png`](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/02-settings-mobile-panel-open-nonexpanded.png) — R5-F11/mobile/390×844 — panel mới render trùng bộ menu với sidebar desktop vẫn nằm trong DOM.

![BUG-774 — R5-F11/mobile/390×844 — panel mobile render trùng ID với sidebar desktop ẩn](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/02-settings-mobile-panel-open-nonexpanded.png)

Hình — BUG-774 — R5-F11/mobile/390×844 — panel mobile chứa cùng `itemId` với sidebar desktop (BOM trùng ID trong DOM).

## 6. Đề xuất xử lý & tiêu chí retest

- Render desktop sidebar và mobile panel loại trừ nhau (`@if` theo breakpoint/state thay vì CSS `hidden`) hoặc dùng prefix id khác nhau cho 2 bên; bổ sung `itemId` cho mọi node `menuTree`, module manifest children/title và `summary` nhóm trong `section-nav` (truyền `hostId` prefix).
- Retest mobile: khi panel mở, 0 `id` trùng trong toàn trang; 100% `a/button/summary` tương tác trong panel có `id` ổn định duy nhất; chọn mục trực tiếp bằng `#id` (không cần scope) điều hướng đúng; desktop regression không đổi ID chuẩn cũ.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** desktop sidebar `<aside hidden lg:block>` vẫn nằm trong DOM và mobile panel render cùng `app-section-nav` với cùng `itemId`; nhiều node `menuTree`/module manifest/summary không có `itemId` nên thiếu `id`; summary chưa bind `id`.
- **Sửa:** `section-nav.component.{ts,html}` thêm input `idPrefix` + helper `itemDomId`/`labelDomId` (đổi `-nav-` → `-nav-mobile-`, hoặc prepend prefix) và bind `id` cho mọi `summary`/`button` group toggle/leaf link/child link + label; `settings-layout.component.ts` bổ sung `itemId` cho toàn bộ `menuTree` (`settings-nav-item-roles`, `settings-nav-group-data`, `settings-nav-item-sample-records`, `settings-nav-group-system`, `settings-nav-item-system`), giữ `module-admin-menu-item`, module group `settings-nav-group-<moduleKey>`, child manifest giữ `inventory-menu-*` (fallback `settings-nav-item-<moduleKey>-<segment>`), leaf `settings-nav-item-<moduleKey>`; mobile panel truyền `idPrefix="settings-nav-mobile-"` → `settings-nav-mobile-item-roles`, `settings-nav-mobile-group-inventory`, `settings-nav-mobile-inventory-menu-warehouses`, `settings-nav-mobile-module-admin-menu-item`…; `platform-layout.component.ts` thêm `platform-nav-item-*` + mobile `platform-nav-mobile-*`; desktop giữ canonical cũ.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** admin mobile `/settings/roles` mở panel settings: 26 phần tử `a,button,summary` hiển thị trong `#settings-mobile-nav-panel` **100% có `id`** (`noId=[]`), mọi ID trong toàn trang **không trùng** (`dup=[]`), gồm summary `#settings-nav-mobile-group-inventory` và link catalog `#settings-nav-mobile-item-catalog`; chọn trực tiếp bằng `#id` điều hướng đúng.
- **Chưa chạy trong smoke:** kiểm desktop `#module-admin-menu-item`/`#inventory-menu-*>`, platform mobile (Blocked credential platform); QA retest F11 s3 + desktop regression (AC-11(e), AC-12(b)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-774); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 prefix `settings-nav-mobile-*`/`hideHeader` — 0 ID trùng, 26/26 phần tử panel có ID ổn định; `R5-F11` s3, s6, s7 (mobile 390×844), `R5-F11` s14 (desktop regression) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F11` s3, s6, s7 (mobile 390×844), `R5-F11` s14 (desktop regression).
- **Kết quả đo (actual):** F11 s3: 26 phần tử `a,button,summary` hiển thị trong `#settings-mobile-nav-panel`: `smallItems=[]`, `noIdItems=0/26`, `dupIds=[]` (0 nhóm trùng), `hasCollapseBtn=false`, `invariantIssues=none`; ID mobile đúng prefix `settings-nav-mobile-*` (ví dụ `settings-nav-mobile-group-inventory`, `settings-nav-mobile-inventory-menu-warehouses`, `settings-nav-mobile-item-catalog`); chọn trực tiếp bằng `#id` không cần scope điều hướng đúng (s6/s7); desktop sidebar canonical giữ nguyên (s14).
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-774 — R5-F11/mobile/390×844 — panel mở: 0 ID trùng, đủ ID ổn định](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/mobile/02-settings-mobile-panel-open-nonexpanded.png)

Hình 774.1 — BUG-774 — R5-F11/mobile/390×844 — panel mở: 0 ID trùng, đủ ID ổn định.

![BUG-774 — R5-F11/mobile/390×844 — ID prefix mobile hoạt động](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/mobile/03-settings-panel-after-group-click.png)

Hình 774.2 — BUG-774 — R5-F11/mobile/390×844 — ID prefix mobile hoạt động.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
