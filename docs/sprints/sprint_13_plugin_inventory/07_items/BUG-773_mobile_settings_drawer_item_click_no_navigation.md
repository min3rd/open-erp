# [BUG-773] Mobile settings drawer: bấm mục/nhóm nào cũng chỉ đóng panel, không điều hướng và không mở nhóm

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-773 / Bug UI mobile (Core settings layout + shared `app-section-nav`) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **High** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F11`) / đề xuất `sdlc-developer` (`src/frontend/web/src/app/features/settings/settings-layout.component.html` — wrapper `<div (click)="closeMobileNav()">`) |
| AC / flow / mức | AC-S13-005-11(b) · flow `R5-F11` (s6, s7) · **High** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080 (core web bundle); tenant `qa-s22-demo`; user admin; mobile emulation `390×844`. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-11(b) + điều kiện 0 High mở · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [BUG-766](./BUG-766_mobile_layout_menu_always_open.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

AC-S13-005-11(b) yêu cầu bấm nút menu mở off-canvas drawer đúng menu section; **chọn mục** thì đóng panel và điều hướng đúng; đóng bằng Esc/overlay; focus trap; URL `?nav=1` F5/Back/Forward. Trong `settings-layout.component.html`, mobile panel bọc `<app-section-nav>` trong `<div (click)="closeMobileNav()">`; mọi click bên trong panel (link, summary nhóm) đều bubble lên div này và gọi `router.navigate([], { queryParams: { nav: null }, queryParamsHandling: 'merge', replaceUrl: true })` (relativeTo route hiện tại). Router navigation này chạy sau/cạnh routerLink của mục được chọn nên thắng và hủy điều hướng đích; click summary nhóm cũng đóng panel thay vì toggle `<details>`.

## 2. Kỳ vọng (Expected)

- Mở panel settings mobile 390×844, bấm tiêu đề nhóm "QUẢN LÝ KHO" (`summary`): nhóm mở rộng, hiện các mục con (ví dụ `#inventory-menu-warehouses`), **panel vẫn mở**, URL giữ `?nav=1`.
- Bấm một mục menu hiển thị (ví dụ "Danh mục" → `/settings/apps/catalog`): điều hướng sang màn đích, panel đóng, URL không còn `?nav=1`.
- Esc/overlay đóng panel; focus trap giữ trong panel; F5 giữ mở `?nav=1`, Back đóng, Forward mở lại.

## 3. Thực tế (Actual)

- `R5-F11` s6 (mobile, `/settings/roles`): mở panel, bấm summary nhóm "QUẢN LÝ KHO" → `summaryClicked=true; after={"url":"/settings/roles/all/-/100/1/-/list","panelOpen":false,"invLinkVisible":false}` — panel đóng ngay, nhóm không mở, không thấy mục con.
- `R5-F11` s7: mở lại panel, bấm mục "Danh mục" (`a[href="/settings/apps/catalog"]` trong panel) → `itemClicked=true; beforeUrl=http://localhost:8080/settings/roles/all/-/100/1/-/list; after={"url":"/settings/roles/all/-/100/1/-/list","panelOpen":false}` — panel đóng nhưng URL vẫn màn cũ, **không điều hướng**.
- Đã kiểm thêm thủ công (probe): mục có id `#inventory-menu-warehouses` cũng dừng ở URL cũ khi click; mục cấp 1 khác (catalog) cùng hành vi.

## 4. Bước tái hiện

1. Đăng nhập admin trên mobile emulation `390×844`, mở `/settings/roles` (canonical `/settings/roles/all/-/100/1/-/list`).
2. Bấm `#settings-mobile-nav-btn` → panel `#settings-mobile-nav-panel` mở, URL `?nav=1`.
3. Bấm summary nhóm "QUẢN LÝ KHO" → panel đóng, URL mất `?nav=1`, route không đổi, nhóm không mở.
4. Mở lại panel, bấm mục "Danh mục" → panel đóng, URL vẫn `/settings/roles/all/-/100/1/-/list` (không tới `/settings/apps/catalog`).

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F11` s6/s7 (`after.panelOpen=false`, `after.url` không đổi).
- [`02-settings-mobile-panel-open-nonexpanded.png`](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/02-settings-mobile-panel-open-nonexpanded.png) — R5-F11/mobile/390×844 — panel mở, các nhóm đang thu gọn, mục cấp 1 hiển thị.
- [`03-settings-panel-after-group-click.png`](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/03-settings-panel-after-group-click.png) — R5-F11/mobile/390×844 — sau khi bấm summary nhóm: panel đóng, vẫn ở màn roles.
- [`04-settings-panel-after-item-click.png`](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/04-settings-panel-after-item-click.png) — R5-F11/mobile/390×844 — sau khi bấm mục Danh mục: panel đóng, URL vẫn roles.

![BUG-773 — R5-F11/mobile/390×844 — sau khi bấm mục Danh mục, panel đóng nhưng không điều hướng](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/04-settings-panel-after-item-click.png)

Hình — BUG-773 — R5-F11/mobile/390×844 — panel đóng khi bấm mục nhưng vẫn ở `/settings/roles/all/-/100/1/-/list`, không tới `/settings/apps/catalog`.

## 6. Đề xuất xử lý & tiêu chí retest

- Bỏ wrapper `(click)="closeMobileNav()"` bao toàn bộ nav; đóng panel sau khi điều hướng thành công (theo dõi `NavigationEnd`/router event hoặc `(click)` chỉ trên link và không gọi `replaceUrl` cùng lúc với routerLink), không đóng khi bấm summary nhóm; giữ `queryParamsHandling` phù hợp để không mất query khác.
- Retest mobile 390×844: s6 summary mở nhóm + panel mở + `?nav=1`; s7 chọn mục điều hướng đúng + panel đóng + hết `nav=1`; Esc/overlay/F5/Back/Forward vẫn Pass (s4, s5, s8); kiểm thêm chọn mục trong nhóm sau khi mở (ví dụ `inventory-menu-warehouses`) và route inventory.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** `settings-layout.component.html` bọc `<app-section-nav>` mobile trong `<div (click)="closeMobileNav()">` → click summary/link bubble gọi `router.navigate([], {queryParams:{nav:null}, replaceUrl:true})` cắt navigation routerLink và đóng panel khi bấm summary.
- **Sửa:** bỏ wrapper click bao nav ở `settings-layout.component.html` (cả drawer desktop) và `platform-layout.component.html`; panel mobile đóng theo URL khi routerLink điều hướng (query `?nav=1`/`?settingsNav=1` bị routerLink loại bỏ), bấm summary chỉ toggle `<details>` không điều hướng; drawer desktop đóng qua listener `NavigationEnd` trong `settings-layout.component.ts`; giữ Esc/overlay/focus trap/URL state.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** admin mobile `/settings/roles`: mở panel (`?nav=1`), bấm summary `#settings-nav-mobile-group-inventory` → nhóm mở, link `#settings-nav-mobile-inventory-menu-warehouses` hiển thị, **panel vẫn mở**, URL giữ `?nav=1`; bấm link catalog (`#settings-nav-mobile-item-catalog`, href `/settings/apps/catalog`) → điều hướng `/settings/apps/catalog/all/-/100/1/-/list`, panel đóng, URL không còn query; F5 `/settings/roles?nav=1` vẫn mở panel.
- **Chưa chạy trong smoke:** Esc/overlay/Back/Forward/focus trap (không đổi cấu trúc, đã Pass trước đó); chọn mục trong nhóm inventory trên route inventory; QA retest F11 s4–s8 (AC-11(b)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-773); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 bỏ wrapper click — summary mở nhóm giữ panel, chọn mục điều hướng đúng rồi đóng panel; `R5-F11` s6–s8 (mobile 390×844), `R5-F11` s5 (desktop backdrop) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F11` s6–s8 (mobile 390×844), `R5-F11` s5 (desktop backdrop).
- **Kết quả đo (actual):** F11 s6: bấm `#settings-nav-mobile-group-inventory` → `panelOpen=true`, URL giữ `…?nav=1`, `#settings-nav-mobile-inventory-menu-warehouses` hiển thị; F11 s7: bấm `#settings-nav-mobile-item-catalog` → điều hướng `/settings/apps/catalog/all/-/100/1/-/list`, `panelOpen=false`, URL sạch; F11 s8: F5 giữ panel `?nav=1`, Back đóng, Forward mở lại; s5: overlay/backdrop desktop đóng panel + xóa `?nav=1`; s14 desktop sidebar không đổi.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-773 — R5-F11/mobile/390×844 — mở nhóm QUẢN LÝ KHO, panel vẫn mở, ?nav=1](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/mobile/03-settings-panel-after-group-click.png)

Hình 773.1 — BUG-773 — R5-F11/mobile/390×844 — mở nhóm QUẢN LÝ KHO, panel vẫn mở, ?nav=1.

![BUG-773 — R5-F11/mobile/390×844 — chọn Danh mục điều hướng đúng, panel đóng](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/mobile/04-settings-panel-after-item-click.png)

Hình 773.2 — BUG-773 — R5-F11/mobile/390×844 — chọn Danh mục điều hướng đúng, panel đóng.

![BUG-773 — R5-F11/desktop/1440×1000 — backdrop đóng panel settings](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/desktop/02b-desktop-settings-panel-backdrop-open.png)

Hình 773.3 — BUG-773 — R5-F11/desktop/1440×1000 — backdrop đóng panel settings.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
