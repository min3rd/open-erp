# [BUG-775] Mobile settings drawer hiển thị nút "Thu gọn menu" 28×28px không id, bấm không có tác dụng (toggleCollapse không được bind)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-775 / Bug UI mobile/touch target (Core settings layout + shared `section-nav`) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F11`) / đề xuất `sdlc-developer` (`settings-layout.component.html` panel mobile không truyền `collapsible=false/onCollapse`; `section-nav.component.html` header collapse button `min-h-7 min-w-7` không id) |
| AC / flow / mức | AC-S13-005-11(b)(e) (touch `>=40px`, stable ID) · flow `R5-F11` (s3) · **Medium** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080; tenant `qa-s22-demo`; user admin; mobile emulation `390×844`. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-11(b)(e) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [BUG-766](./BUG-766_mobile_layout_menu_always_open.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Panel off-canvas mobile `/settings` dùng `<app-section-nav hostId="settings-layout-nav-mobile" [items]="menuItems()" />` (variant mặc định `rail`). Template `section-nav.component.html` luôn render header gồm nút collapse `min-h-7 min-w-7` (28×28px) kèm `(click)="toggleCollapse.emit()"`. Trong panel mobile không có handler `(toggleCollapse)` nào được bind, không truyền `titleKey`; nút này vẫn hiển thị ở đầu panel, có `title="Thu gọn menu"` nhưng bấm không làm gì (và ở mobile cũng không có chế độ icon rail). Đồng thời nút chỉ 28×28px (<40px), không có `id` — vi phạm AC-11(b) touch `>=40px` và AC-11(e) stable ID.

## 2. Kỳ vọng (Expected)

- Mọi control hiển thị trong mobile panel settings có vùng chạm `>=40px` và `id` ổn định; không có control chết/không tác dụng.
- Hoặc ẩn nút "Thu gọn menu" trong off-canvas mobile (không hỗ trợ icon rail trong drawer), hoặc nếu giữ thì phải bind hoạt động (thu gọn/mở rộng thật) với id ổn định và kích thước `>=40px`.

## 3. Thực tế (Actual)

`R5-F11` s3 (mobile 390×844 mở panel settings, user admin):
- `smallItems=[{"id":"(no-id)","tag":"button","text":"","title":"Thu gọn menu","h":28,"w":28}]` — nút duy nhất trong panel có chiều cao <40px.
- DOM: `<button type="button" class="ms-auto inline-flex min-h-7 min-w-7 ..." title="Thu gọn menu" aria-label="Thu gọn menu">` (không `id`); nằm trong header của `app-section-nav` ngay dưới tiêu đề panel "MENU THIẾT LẬP", không có handler trong `settings-layout.component.html` cho `toggleCollapse` ở panel mobile.
- Ngoài ra 12/24 phần tử không có `id` gồm nút này (xem BUG-774).

## 4. Bước tái hiện

1. Đăng nhập admin mobile emulation `390×844`, mở `/settings/roles`, bấm `#settings-mobile-nav-btn`.
2. Quan sát đầu panel: có icon `«` (28×28px, title "Thu gọn menu") nằm ngay dưới header panel.
3. Đo bounding box các `a,button` hiển thị trong panel → nút này 28×28px (<40px).
4. Bấm nút → không có thay đổi trạng thái panel/menu (toggleCollapse không được xử lý).

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F11` s3 (`smallItems`, `noIdItems`).
- [`02-settings-mobile-panel-open-nonexpanded.png`](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/02-settings-mobile-panel-open-nonexpanded.png) — R5-F11/mobile/390×844 — nút `«` 28×28 ở góc trên panel (dưới tiêu đề MENU THIẾT LẬP).

![BUG-775 — R5-F11/mobile/390×844 — nút Thu gọn menu 28×28px không id, không hoạt động trong panel mobile](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/02-settings-mobile-panel-open-nonexpanded.png)

Hình — BUG-775 — R5-F11/mobile/390×844 — nút "Thu gọn menu" 28×28px xuất hiện trong mobile drawer, không bind handler nên bấm vô tác dụng.

## 6. Đề xuất xử lý & tiêu chí retest

- Thêm input cho `section-nav` để ẩn header/collapse (hoặc truyền `titleKey=""` + flag `hideHeader`) trong mobile panel; nếu giữ nút thì bind `toggleCollapse` vào state phù hợp, đặt id ổn định (ví dụ `settings-mobile-nav-collapse`) và `min-h-10 min-w-10`.
- Retest mobile: panel settings không còn control <40px (`smallItems=[]`), không còn nút chết, mọi control có id; giải ngân xung đột/điều hướng theo BUG-773/774/767.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** `app-section-nav` luôn render header + nút collapse `min-h-7 min-w-7` (28×28, không id, không bind handler ở panel mobile).
- **Sửa:** `section-nav.component.ts` thêm input `hideHeader`; template chỉ render header/collapse khi `!hideHeader()`; `settings-layout.component.html` (và `platform-layout.component.html`) truyền `[hideHeader]="true"` cho mobile off-canvas; nút collapse desktop giữ lại, thêm `id` ổn định `hostId + '-collapse-btn'` và `min-h-10 min-w-10` trên mobile / `lg:min-h-7 lg:min-w-7` desktop; summary/link mobile có `min-h-10` (>=40px).
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** panel mobile settings không còn header/collapse; `small=[]` (mọi a/button/summary hiển thị cao >=40px), `noId=[]`, `dup=[]`; panel vẫn có `#settings-layout-nav-mobile`.
- **Chưa chạy trong smoke:** desktop collapse toggle vẫn hoạt động (bind `toggleCollapse` giữ nguyên); QA retest mobile + desktop regression (AC-11(b)(e)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-775); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 `hideHeader` + touch `min-h-10` — không còn nút collapse 28px chết trong mobile drawer; `R5-F11` s2, s3 (mobile 390×844), `R5-F11` s14 (desktop) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F11` s2, s3 (mobile 390×844), `R5-F11` s14 (desktop).
- **Kết quả đo (actual):** F11 s3: `smallItems=[]` (0 control <40px), `hasCollapseBtn=false` (nút collapse không render trong panel mobile nhờ `[hideHeader]="true"`), mọi control hiển thị có ID; F11 s2: 26 items panel đều cao 40px (close 40×40, link/summary 40); desktop sidebar vẫn hiển thị bình thường (s14).
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-775 — R5-F11/mobile/390×844 — panel không còn header/collapse 28px](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/mobile/02-settings-mobile-panel-open-nonexpanded.png)

Hình 775.1 — BUG-775 — R5-F11/mobile/390×844 — panel không còn header/collapse 28px.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
