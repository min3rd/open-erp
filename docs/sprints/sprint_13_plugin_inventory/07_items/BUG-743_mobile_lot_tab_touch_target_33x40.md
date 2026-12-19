# [BUG-743] Mobile: tab lô `#inventory-lot-tab-lots` chỉ 33×40px (< 40px chiều rộng) — touch target plugin-owned dưới ngưỡng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-743 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **Low** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, tab strip lô trên mobile) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-20 (mobile touch plugin-owned ≥ 40px) · R4-F04 — SKU/lô mobile (ADM-5 s11) · **Low** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: điều kiện con AC-20 (touch target plugin-owned ≥ 40px trên mobile) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Trên Mobile `390×844`, màn `/lots` có nút tab `#inventory-lot-tab-lots` kích thước 33×40px (chiều rộng < 40px). Các control plugin-owned khác trong các luồng mobile đo được đều ≥ 40px; đây là 1 ngoại lệ (metrics admin mobile touchUnder40=1).

## 2. Kỳ vọng (Expected)

Mọi touch target plugin-owned trên mobile (kể cả tab trong `app-tab-strip` của plugin) đạt tối thiểu 40×40px; không tràn ngang, ID giữ nguyên.

## 3. Thực tế (Actual)

ADM-5 s11 mobile: `touchUnder40=1` → `{"id":"inventory-lot-tab-lots","tag":"button","type":"button","w":33,"h":40}`; metrics admin mobile `touchUnder40` có đúng 1 phần tử này; các màn mobile khác 0.

## 4. Bước tái hiện

1. V2 đăng nhập mobile emulation `390×844` (isMobile+hasTouch) → mở `/settings/apps/inventory/lots`.
2. Đo bounding box các touch target plugin-owned → tab `#inventory-lot-tab-lots` = 33×40px.
3. Đối chiếu tiêu chí mobile plugin-owned ≥40px → không đạt chiều rộng.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`admin/qa-admin-results.json`](../08_testing/evidence/rework4-2026-12-18/admin/qa-admin-results.json); (ADM-5 s11; metricsSummary.mobile.touchUnder40; bugCandidates BUG-CAND-ADM-MOBILE-TOUCH40-SMALL) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`master-lot-07-list-mobile.png`](../08_testing/evidence/rework4-2026-12-18/admin/mobile/master-lot-07-list-mobile.png) — ADM-5/mobile/390×844 — màn danh sách lô, tab `inventory-lot-tab-lots` đo 33×40px (s11)
- [`master-lot-08-mobile-row-menu.png`](../08_testing/evidence/rework4-2026-12-18/admin/mobile/master-lot-08-mobile-row-menu.png) — ADM-5/mobile/390×844 — row menu lô (bối cảnh touch 40×40 đạt)

![BUG-743 — ADM-5/mobile/390×844 — màn danh sách lô, tab `inventory-lot-tab-lots` đo 33×40px (s11)](../08_testing/evidence/rework4-2026-12-18/admin/mobile/master-lot-07-list-mobile.png)

Hình — ADM-5/mobile/390×844 — màn danh sách lô, tab `inventory-lot-tab-lots` đo 33×40px (s11).

![BUG-743 — ADM-5/mobile/390×844 — row menu lô (bối cảnh touch 40×40 đạt)](../08_testing/evidence/rework4-2026-12-18/admin/mobile/master-lot-08-mobile-row-menu.png)

Hình — ADM-5/mobile/390×844 — row menu lô (bối cảnh touch 40×40 đạt).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, tab strip lô trên mobile); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Tăng padding/min-width của tab lô trên mobile để hitbox ≥ 40×40px (không đổi font/nhãn, giữ ID); kiểm tab strip không tràn.
- **Retest (QA, cùng TR canonical):** Chạy lại ADM-5 s11 mobile (và quét touch toàn mobile các màn plugin): `touchUnder40=0`; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** nút tab lô `#inventory-lot-tab-lots` chỉ `33×40px` trên mobile do padding ngang nhỏ, dưới ngưỡng touch target `>=40×40` của plugin-owned mobile controls.
- **Cách sửa (tận gốc):** thêm rule CSS class-based trong `plugins/inventory/web/src/styles.css` (`@media (max-width: 639px)`): `.inventory-embed .inventory-tab-strip button { min-width: 2.5rem; min-height: 2.5rem; padding-left: .75rem; padding-right: .75rem; }` (không dùng selector `#id`); gắn class `inventory-tab-strip` cho các `app-tab-strip` của data-view, audit drawer, warehouse drawer; không đổi nhãn/ID.
- **File sửa:** `plugins/inventory/web/src/styles.css`, `app/components/inventory-data-view.component.html`, `inventory-audit-drawer.component.html`, `inventory-warehouse-drawer.component.html`.
- **Kiểm chứng thật:** Desktop + Mobile — **16/16 check PASS**: Mobile `390×844` `#inventory-lot-tab-lots` = `40×40`, `#inventory-lot-tab-serials` = `53.9×40`, nhãn `Lô` giữ nguyên, ID giữ nguyên; chuyển tab `serials`/`lots` route-driven bình thường; overflow=0; desktop overflow=0; 0 `console.error`. Bằng chứng: log/json + ảnh `BUG-743-*`.
- **Giới hạn:** chưa QA retest; quét touch các màn mobile plugin-owned khác thuộc QA retest; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-743` — **Pass** (2/2 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (Low) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | V2 mobile 390x844 /lots: measure #inventory-lot-tab-lots & serials; switch tabs; scan home/receipts/stock/warehouses/reports touch + overflow | Lot tab >= 40x40 (and serials tab); labels/IDs kept; URL tab=serials/lots route-driven; 0 overflow all screens; plugin-owned touch <40 = 0; 0 app console.error/pageError | lotTabRect={"x":8,"y":459,"w":40,"h":40,"vw":390,"vh":844}; serialsTabRect={"x":50,"y":459,"w":54,"h":40,"vw":390,"vh":844}; urlLots=/settings/apps/inventory/lots; urlSerials=/settings/apps/inventory/lots?tab=serials; urlBack=/settings/apps/inventory/lots; pag… | **Pass** |
| s2 | desktop/UI | V2 desktop /lots regression: tabs present, 0 overflow, 0 console.error | Tab IDs present; overflow 0; 0 app console.error | tabLots=true; overflowMax=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-743 — QA retest FIX1 Desktop 1440×1000 — bug-743-01-lots-mobile-tab-touch-targets.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-743-01-lots-mobile-tab-touch-targets.png)

Hình — BUG-743 QA retest FIX1: `retest1/mobile/bug-743-01-lots-mobile-tab-touch-targets.png` (Desktop 1440×1000).

![BUG-743 — QA retest FIX1 Desktop 1440×1000 — bug-743-01-lots-desktop-regression.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-743-01-lots-desktop-regression.png)

Hình — BUG-743 QA retest FIX1: `retest1/desktop/bug-743-01-lots-desktop-regression.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 16/16 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-743` Pass (2/2 bước); Low có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
