# [BUG-771] Footer bảng bị cắt/không cuộn được — hồi quy chuỗi chiều cao layout (settings main overflow-hidden, module-screen-host, sample-record-list)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-771 / Bug UI/layout shared + Core settings (inventory list/audit, core sample-records) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **High** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F06`) / đề xuất `sdlc-developer` (`settings-layout.component.html` `<main>`, `module-screen-host.component.*`, `sample-record-list.component.*`, `inventory-list-screen.component.*`) |
| AC / flow / mức | AC-S13-005-06(a)(b), AC-S13-005-06(c) · flow `R5-F06` (s1, s4, s5, s7, s20, s21, s22) · **High** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080 (inventory md5 `a12284b5039699c5fe4dea0bd17ecb3f`); tenant `qa-s22-demo`; dữ liệu inventory stock 51 dòng, audit 599+ dòng (100/trang), core sample-records 128 dòng (seed QA5, xem evidence `seed-qa5-*.json`); Desktop `1440×1000` + Mobile `390×844`. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-06(a)(b)(c) + điều kiện 0 High mở · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [BUG-762](./BUG-762_table_footer_obscured_all_tables.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Rework 5 sửa BUG-762 bằng cách đổi `settings-layout` `<main>` sang `flex min-h-0 flex-1 flex-col overflow-hidden` và `module-screen-host`/consumer root sang `flex min-h-0 flex-1 flex-col overflow-hidden` để footer cố định. Tuy nhiên chuỗi height bị đứt: host `app-module-screen-host` là phần tử block (không `display:flex`, `flex: 0 1 auto`, `min-height:auto`), `sample-record-list` host cũng không flex; bảng `app-table` giãn theo toàn bộ dữ liệu (scroll container `scrollHeight == clientHeight`, không có ancestor scroller), còn `<main>` `overflow-hidden` cắt toàn bộ phần dưới. Hậu quả: footer phân trang và các dòng sau ~16 dòng đầu nằm ngoài viewport, người dùng không thể cuộn tới (chuột/PageDown không dịch chuyển).

## 2. Kỳ vọng (Expected)

- Desktop 1440×1000 và Mobile 390×844, dữ liệu >1 trang (inventory stock 51 dòng, inventory audit 100 dòng/trang, core sample-records 128 dòng): chỉ vùng dữ liệu cuộn bên trong (`scrollable=true`, `scrollTop` thay đổi), header sticky, footer phân trang + tổng số luôn hiển thị trong viewport ở mọi vị trí cuộn; đổi trang/cỡ trang vẫn thấy footer; `overflow=0`; 0 `console.error` do app.
- Các màn ít dòng (module-admin 10 dòng, doctpl/attendance/catalog ≤1 dòng) không hồi quy; context menu/ẩn cột/đổi thứ tự cột vẫn hoạt động.

## 3. Thực tế (Actual)

- **Inventory stock (desktop)** — R5-F06 s1: `scrollable=false; scrolledBy=0; headerSticky=true; footerFixed=true; footerVisibleBefore=false; footerVisibleAfter=false; footer={"top":2270,"bottom":2328,...}; rows=51/51; winYBefore=0 after=0` — footer nằm ngoài viewport 1000px, cuộn trang/khay không có tác dụng.
- **Inventory audit (desktop)** — s4/s5: `scrollable=false; scrollableHeight=3229/3229; footerVisibleBefore/After=false; rows=100`; chuyển trang 2 (query `?page=1`) OK nhưng `footerVisible=false`.
- **Core `/settings/sample-records` (desktop)** — s7: 128 bản ghi seed, `rows=0/100` (đo rows theo `tr[id]` nhưng bảng render đủ 100 dòng trong `tbody`), `scrollable=false; footer={"top":3492,"bottom":3554,...}; footerVisibleBefore/After=false`.
- **Mobile 390×844** — s20 stock: `footer top=2744; scrollable=false; footerVisibleBefore/After=false; overflowPx=0`; s21 audit: `footer top=4864; scrollable=false; footerVisible=false`; s22 sample-records: `rows=0` (đo theo `tr[id]`, thực tế có dòng), `footer top=7928; scrollable=false; footerVisible=false; overflowPx=0`.
- Các màn ít dòng Pass (module-admin 10 dòng, doctpl templates/outputs/emails/batch-jobs, attendance, catalog, form/workflow/org), chứng tỏ lỗi xảy ra khi nội dung bảng vượt chiều cao viewport và bị ancestor `overflow-hidden` cắt.

## 4. Bước tái hiện

1. Đăng nhập V2 desktop `1440×1000`, mở `/settings/apps/inventory/stock` (51 dòng) — quan sát footer phân trang không thấy; cuộn chuột/PageDown xuống cuối: `window.scrollY=0`, không có scroller nào cuộn (`#inventory-stock-scroll` scrollHeight = clientHeight).
2. Mở `/settings/apps/inventory/audit` (100 dòng/trang) — tương tự; bấm trang 2 → dữ liệu đổi nhưng footer vẫn ngoài viewport (`top ≈ 3229+`).
3. Mở `/settings/sample-records` (128 dòng seed) — footer top ≈ 3492 (desktop), không cuộn tới được.
4. Lặp lại trên mobile emulation `390×844`: `/settings/apps/inventory/stock`, `/settings/apps/inventory/audit`, `/settings/sample-records` — footer top lần lượt 2744/4864/7928, `scrollable=false`.
5. Đối chiếu DOM/CSS: `<main class="flex min-h-0 flex-1 flex-col overflow-hidden p-2 sm:p-3">`; `app-module-screen-host` không có `display:flex/flex:1/min-height:0`; root module-screen-host `flex min-h-0 flex-1 flex-col overflow-hidden`; root sample-record-list `flex min-h-0 flex-1 flex-col gap-2 overflow-hidden`; bảng `app-table` không có chiều cao giới hạn nên giãn hết dòng.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F06` s1/s4/s5/s7/s20/s21/s22 (số đo scroll/footer/viewport).
- Evidence ảnh trước–sau cuộn (đều full viewport):
  - Desktop stock: [`01-stock-before-scroll.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/01-stock-before-scroll.png) · [`02-stock-after-scroll-footer-visible.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/02-stock-after-scroll-footer-visible.png)
  - Desktop audit: [`05-audit-before-scroll.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/05-audit-before-scroll.png) · [`06-audit-after-scroll-footer-visible.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/06-audit-after-scroll-footer-visible.png) · [`07-audit-page2-footer-visible.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/07-audit-page2-footer-visible.png)
  - Desktop core sample-records: [`09-core-sample-records-before-scroll.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/09-core-sample-records-before-scroll.png) · [`10-core-sample-records-after-scroll-footer-visible.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/10-core-sample-records-after-scroll-footer-visible.png)
  - Mobile: [`16-mobile-stock-footer.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/mobile/16-mobile-stock-footer.png) · [`17-mobile-audit-footer.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/mobile/17-mobile-audit-footer.png) · [`18-mobile-sample-records-footer.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png)

![BUG-771 — R5-F06/desktop/1440×1000 — stock sau khi cuộn, footer vẫn ngoài viewport](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/02-stock-after-scroll-footer-visible.png)

Hình — BUG-771 — R5-F06/desktop/1440×1000 — sau khi cuộn xuống cuối, footer phân trang stock vẫn không xuất hiện trong viewport.

![BUG-771 — R5-F06/mobile/390×844 — sample-records footer ngoài viewport](../08_testing/evidence/rework5-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png)

Hình — BUG-771 — R5-F06/mobile/390×844 — footer sample-records ở ngoài viewport, không cuộn tới được.

## 6. Đề xuất xử lý & tiêu chí retest

- Khôi phục chuỗi chiều cao: `<main>` cho phép cuộn dọc (`overflow-y-auto`) hoặc `app-module-screen-host`/host consumer phải `display:flex; flex-direction:column; flex:1 1 0; min-height:0` (dùng `:host` hoặc class host), root bảng `min-h-0 flex-1` và `app-table` scroll container `min-h-0 flex-1 overflow:auto`; đảm bảo `[table-footer]` sticky/fixed trong khung bảng.
- Retest Desktop + Mobile: inventory stock/audit + core sample-records có `scrollable=true`, cuộn được, footer visible trước/sau cuộn, đổi trang/cỡ trang thấy footer, `overflow=0`; các màn ítdòng/module khác không hồi quy; context menu/ẩn cột/đổi thứ tự cột vẫn Pass.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** đứt chuỗi height: route host `<app-module-screen-host>`/`<app-sample-record-list>` là flex item block với `min-height:auto` nên giãn theo content; host `<app-inventory-data-view>`/`<app-inventory-plugin-shell>`/`<app-table>`/`app-module-web-component-loader` không `display:flex; flex:1 1 0; min-height:0`; `<main overflow-hidden>` cắt footer ngoài viewport.
- **Sửa:** `src/frontend/web/src/styles.css` thêm `main > router-outlet + * { display:flex; flex-direction:column; flex:1 1 0%; min-height:0; min-width:0; overflow:hidden }` (áp cho mọi màn route trong settings/platform, giữ wrapper cuộn riêng của màn không bảng); `table.component.ts` host `flex min-h-0 min-w-0 flex-1 flex-col`; `module-screen-host.component.html` bọc host loader `flex min-h-0 flex-1 flex-col`; `module-web-component-loader.component.{ts,html}` host/container flex + mounted element `flex:1 1 0%; minHeight:0`; `plugins/inventory/web/src/styles.css` `app-inventory-data-view` flex column fill, `app-inventory-plugin-shell` fill, `.inventory-router-container > router-outlet + *` fill; `inventory-plugin-shell.component.html` thêm class `inventory-router-container` + root `flex-1`. Không thêm selector `#id` trong CSS, không đổi ID/table logic.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** desktop 1440×1000 + mobile 390×844: core `/settings/sample-records` (100 dòng/trang), inventory `/settings/apps/inventory/stock` (51 dòng), `/settings/apps/inventory/audit` (100 dòng/trang) đều `scrollable=true` (scrollHeight > clientHeight: 3358/822 desktop và 7725/539 mobile sample-records; 1890/548 & 3229/627 desktop stock/audit; 2323/308 & 4528/393 mobile stock/audit), cuộn `scrollTop` được, `footerVisibleBefore=true` và `footerVisibleAfter=true` trong viewport, pagination hiện diện, `overflowPx=0`.
- **Smoke consumer khác (`s13-fix1-web-consumer-smoke.log`):** `/settings/modules` và `/settings/apps/document-template/templates` desktop: table hiển thị, footer visible trong viewport, `overflowPx=0`, `dupIds=[]` (không hồi quy màn ít dòng/consumer shared `app-table`).
- **Chưa chạy trong smoke:** đổi trang/cỡ trang thực tế sau khi cuộn, sticky header khi cuộn, context menu/ẩn cột/đổi thứ tự cột, catalog/attendance/form/workflow/organization; chờ QA retest Dual-Mode (AC-06(a)(b)(c)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-771); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 khôi phục chuỗi height flex — chỉ tbody cuộn, header sticky, footer cố định trong viewport; `R5-F06` s1, s4, s5, s6, s7, s9–s12, s14–s18, s20–s24; `R5-F12` (hồi quy) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F06` s1, s4, s5, s6, s7, s9–s12, s14–s18, s20–s24; `R5-F12` (hồi quy).
- **Kết quả đo (actual):** Desktop 1440×1000: stock `scrollable=true`, `scrolledBy=1342`, `headerSticky=true`, `footerFixed=true`, `footerVisibleBefore/After=true` (footer 929–987 trong vh 1000), `rows=51/51`, `winY=0`; audit `scrollable=true` (3229/627), footer visible, `rows=100`, `Trang 1/7`, chuyển trang 2 + F5 giữ trang 2; sample-records `scrollable=true` (`scrolledBy=2536`), footer 917–979, `rows=100`, `Trang 1/2`; consumer module-admin/doctpl templates/outputs/emails/batch-jobs/attendance/catalog/form/workflow/org-structure đều footer visible/Pass; 0 app console.error. Mobile 390×844: stock footer 729–835, audit footer 729–835, sample-records footer 717–827 (vh 844), `overflowPx=0`, touch>=40, doctpl/catalog mobile Pass. Platform screens (F06 s19) **Blocked** do không có credential platform admin (không Pass khống).
- **Kiểm chứng mở rộng trong đợt:** Consumer shared module-admin, doctpl (4 bảng), attendance, catalog, form/workflow/org-structure đều Pass; platform screens Blocked (không credential platform admin).
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-771 — R5-F06/desktop/1440×1000 — stock sau cuộn, footer 929–987 hiển thị](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/02-stock-after-scroll-footer-visible.png)

Hình 771.1 — BUG-771 — R5-F06/desktop/1440×1000 — stock sau cuộn, footer 929–987 hiển thị.

![BUG-771 — R5-F06/desktop/1440×1000 — audit sau cuộn, footer hiển thị](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/06-audit-after-scroll-footer-visible.png)

Hình 771.2 — BUG-771 — R5-F06/desktop/1440×1000 — audit sau cuộn, footer hiển thị.

![BUG-771 — R5-F06/desktop/1440×1000 — core sample-records sau cuộn, footer hiển thị](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/10-core-sample-records-after-scroll-footer-visible.png)

Hình 771.3 — BUG-771 — R5-F06/desktop/1440×1000 — core sample-records sau cuộn, footer hiển thị.

![BUG-771 — R5-F06/mobile/390×844 — stock footer cố định trong viewport](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/mobile/16-mobile-stock-footer.png)

Hình 771.4 — BUG-771 — R5-F06/mobile/390×844 — stock footer cố định trong viewport.

![BUG-771 — R5-F06/mobile/390×844 — audit footer cố định trong viewport](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/mobile/17-mobile-audit-footer.png)

Hình 771.5 — BUG-771 — R5-F06/mobile/390×844 — audit footer cố định trong viewport.

![BUG-771 — R5-F06/mobile/390×844 — sample-records footer cố định, overflow=0](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png)

Hình 771.6 — BUG-771 — R5-F06/mobile/390×844 — sample-records footer cố định, overflow=0.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
