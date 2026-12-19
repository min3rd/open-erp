# [BUG-739] Báo cáo XNT: cột số liệu không sort được (click header không đổi aria-sort/URL; thiếu cờ sortable)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-739 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, `inventory-screen-configs.ts` SCREEN_CONFIGS reports columns) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-17 · R4-F13 — Data-view/reports (ADM-10 s7) · **Medium** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: điều kiện con AC-17 (sort trên bảng báo cáo) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Trên `/reports?report=xnt…`, click header cột `closing_qty` (và các cột số liệu khác) không kích hoạt sort: không cập nhật `aria-sort`, không đổi URL `sort=…&direction=…`. Chỉ có 1 header sortable trong bảng; cột `closing_qty` có `cursorPointer=false`.

## 2. Kỳ vọng (Expected)

Header cột báo cáo XNT sortable theo thiết kế §4.10: click cập nhật `aria-sort`, URL carries `sort=closing_qty&direction=…`, F5 giữ sort; giữ ID ổn định.

## 3. Thực tế (Actual)

ADM-10 s7 Fail: `sortableBefore={"closingId":"inventory-report-list-table-col-closing_qty","ariaSortBefore":null,"cursorPointer":false,"sortableHeaders":1}`; `ariaSortAfter=null`; `sortUrl=…/reports?report=xnt&from=2026-12-01&to=2026-12-18` (không có sort); F5 URL giữ nguyên không sort.

## 4. Bước tái hiện

1. V2 mở `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`.
2. Click header cột `closing_qty` (và thử cột số liệu khác) → quan sát aria-sort/URL.
3. Bấm F5 → sort không được giữ vì không hề ghi URL.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`admin/qa-admin-results.json`](../08_testing/evidence/rework4-2026-12-18/admin/qa-admin-results.json); (ADM-10 s7 fail; bugCandidates BUG-CAND-ADM10-REPORTS-SORT) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`dataview-10-reports-sort.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/dataview-10-reports-sort.png) — ADM-10/desktop/1440×1000 — click header `closing_qty` không sort (Fail s7)

![BUG-739 — ADM-10/desktop/1440×1000 — click header `closing_qty` không sort (Fail s7)](../08_testing/evidence/rework4-2026-12-18/admin/desktop/dataview-10-reports-sort.png)

Hình — ADM-10/desktop/1440×1000 — click header `closing_qty` không sort (Fail s7).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, `inventory-screen-configs.ts` SCREEN_CONFIGS reports columns); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Đánh dấu `sortable` cho cột số liệu XNT (và map attr sortable đúng trong data-view), nối sự kiện header sort → URL state + F5/Back/Forward; giữ ID/aria-sort.
- **Retest (QA, cùng TR canonical):** Chạy lại ADM-10 s7: `ariaSortAfter` đổi, URL có `sort=closing_qty&direction=…`, F5 giữ sort, bảng đổi thứ tự dòng; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** config báo cáo XNT thiếu `sortable: true` trên `sku_name`, `opening_qty`, `received_qty`, `issued_qty`, `closing_qty` → shared `app-table` không cho click/aria-sort dù `inventory-list-screen` đã có `sortRows` numeric + URL `sort`/`direction`.
- **Cách sửa (tận gốc):** đánh dấu `sortable: true` cho `sku_name` + 4 cột số XNT (và `lot_no`/`on_hand_qty`/`bucket` của aging); dùng `sortRows` hiện có (numeric cho `cellType: 'number'`), `onSortChange` cập nhật URL `sort`/`direction` (reset page), `app-table` cập nhật `aria-sort` + icon; F5/deep-link phục hồi; stable ID header/cell giữ nguyên.
- **File sửa:** `plugins/inventory/web/src/app/core/inventory-screen-configs.ts`.
- **Kiểm chứng thật:** Desktop + Mobile — **20/20 check PASS**: `/reports?report=xnt&from=2026-12-01&to=2026-12-18`; cả 5 header (`sku_name`, `opening_qty`, `received_qty`, `issued_qty`, `closing_qty`) có `cursor-pointer`; click `closing_qty` → URL `sort=closing_qty&direction=asc`, `aria-sort="ascending"`, dòng sort không giảm; F5 giữ sort + thứ tự; click lần 2 → `direction=desc` + `aria-sort="descending"` + thứ tự không tăng; `received_qty` sortable; overflow=0; 0 `console.error`. Bằng chứng: log/json + ảnh `BUG-739-*`.
- **Giới hạn:** chưa QA retest; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-739` — **Pass** (2/2 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (Medium) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /reports?report=xnt -> inspect sortable headers -> click closing_qty (asc) -> F5 -> click closing_qty (desc) -> click received_qty | 5 numeric+name headers sortable (cursor-pointer); click closing_qty -> URL sort=closing_qty&direction=asc, aria-sort=ascending, rows non-decreasing; F5 keeps sort+order+aria; second click ->… | before={"closingId":"inventory-report-list-table-col-closing_qty","ariaSort":null,"cursorPointer":true,"sortableHeaders":["sku_code","sku_name","opening_qty","received_qty","issued_qty","closing_qty"]}; asc: url=/settings/apps/inventory/reports?report=xnt&from… | **Pass** |
| s2 | mobile/UI | V2 /reports?report=xnt -> inspect sortable headers -> click closing_qty (asc) -> F5 -> click closing_qty (desc) -> click received_qty | 5 numeric+name headers sortable (cursor-pointer); click closing_qty -> URL sort=closing_qty&direction=asc, aria-sort=ascending, rows non-decreasing; F5 keeps sort+order+aria; second click ->… | before={"closingId":"inventory-report-list-table-col-closing_qty","ariaSort":null,"cursorPointer":true,"sortableHeaders":["sku_code","sku_name","opening_qty","received_qty","issued_qty","closing_qty"]}; asc: url=/settings/apps/inventory/reports?report=xnt&from… | **Pass** |

![BUG-739 — QA retest FIX1 Desktop 1440×1000 — bug-739-01-xnt-sort-initial-desktop.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-739-01-xnt-sort-initial-desktop.png)

Hình — BUG-739 QA retest FIX1: `retest1/desktop/bug-739-01-xnt-sort-initial-desktop.png` (Desktop 1440×1000).

![BUG-739 — QA retest FIX1 Desktop 1440×1000 — bug-739-03-xnt-sort-closing-desc-mobile.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-739-03-xnt-sort-closing-desc-mobile.png)

Hình — BUG-739 QA retest FIX1: `retest1/mobile/bug-739-03-xnt-sort-closing-desc-mobile.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 20/20 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-739` Pass (2/2 bước); Medium có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
