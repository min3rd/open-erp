# [BUG-737] Data-view: ẩn/đổi thứ tự cột ghi URL/localStorage nhưng bảng không lọc/không đổi cột (tableColumns bỏ qua hiddenColumns/columnOrder)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-737 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, `inventory-data-view.component.ts` `tableColumns`) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-17 · R4-F13 — Data-view/route/context menu (ADM-10 s2) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769`; đối chiếu `DES-UI-S13-002` §8/§10 · blocks: nghiệm thu P0 AC-17 (tùy chỉnh cột ẩn/hiện/đổi thứ tự cột có tác dụng thật) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Trên màn Kho (`/warehouses`), mở panel cột, tắt cột `allow_negative_stock` và đổi thứ tự cột thì URL có `hidden=…&order=…` (và state ghi localStorage) nhưng bảng **không ẩn cột** ngay lẫn sau F5 và **không đổi thứ tự header**. `tableColumns` không áp dụng `hiddenColumns`/`columnOrder`.

## 2. Kỳ vọng (Expected)

Toggle cột tùy chọn ẩn/hiện cột ngay trong bảng và giữ sau F5/URL `hidden=allow_negative_stock`; kéo/đổi thứ tự cột cập nhật header order đúng `order=…`; nút reset khôi phục thứ tự mặc định; trạng thái sống sau URL/F5/Back/Forward.

## 3. Thực tế (Actual)

ADM-10 s2 Fail: `sortUrl=…/warehouses?q=QA4-W&sort=code&direction=desc`; panel cột mở, `urlAfter=…&hidden=allow_negative_stock`, nhưng `hiddenImmediate=false`, `hiddenAfterF5=false`; `headerOrderBefore=["code","name","warehouse_type","bin_mode"]`, `orderUrl=…&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, `headerOrderAfter=["code","name","warehouse_type","bin_mode"]`; reset không đổi bảng.

## 4. Bước tái hiện

1. V2 mở `/settings/apps/inventory/warehouses?q=QA4-W` → sort header `code` (URL `sort=code&direction=desc`).
2. Mở panel tùy chỉnh cột → tắt cột tùy chọn `allow_negative_stock` → kiểm ngay và F5.
3. Đổi thứ tự cột `name` → kiểm URL `order=…` và thứ tự header; bấm reset cột.
4. Kỳ vọng cột bị ẩn/header đổi theo URL; thực tế bảng giữ nguyên 4 cột mặc định.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`admin/qa-admin-results.json`](../08_testing/evidence/rework4-2026-12-18/admin/qa-admin-results.json); (ADM-10 s2 fail) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`dataview-02-warehouses-sort.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/dataview-02-warehouses-sort.png) — ADM-10/desktop/1440×1000 — warehouses sort + panel cột
- [`dataview-03-warehouses-columns.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/dataview-03-warehouses-columns.png) — ADM-10/desktop/1440×1000 — URL `hidden=allow_negative_stock` nhưng bảng không ẩn cột (Fail s2)
- [`dataview-12-warehouses-columns-mobile.png`](../08_testing/evidence/rework4-2026-12-18/admin/mobile/dataview-12-warehouses-columns-mobile.png) — ADM-10/mobile/390×844 — panel cột trên mobile (bối cảnh)

![BUG-737 — ADM-10/desktop/1440×1000 — warehouses sort + panel cột](../08_testing/evidence/rework4-2026-12-18/admin/desktop/dataview-02-warehouses-sort.png)

Hình — ADM-10/desktop/1440×1000 — warehouses sort + panel cột.

![BUG-737 — ADM-10/desktop/1440×1000 — URL `hidden=allow_negative_stock` nhưng bảng không ẩn cột (Fail s2)](../08_testing/evidence/rework4-2026-12-18/admin/desktop/dataview-03-warehouses-columns.png)

Hình — ADM-10/desktop/1440×1000 — URL `hidden=allow_negative_stock` nhưng bảng không ẩn cột (Fail s2).

![BUG-737 — ADM-10/mobile/390×844 — panel cột trên mobile (bối cảnh)](../08_testing/evidence/rework4-2026-12-18/admin/mobile/dataview-12-warehouses-columns-mobile.png)

Hình — ADM-10/mobile/390×844 — panel cột trên mobile (bối cảnh).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, `inventory-data-view.component.ts` `tableColumns`); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Áp dụng `hiddenColumns`/`columnOrder` trong `tableColumns` (và row/cell renderer) theo URL state; đảm bảo toggle/reset/F5 cập nhật DOM thật, giữ ID cột ổn định.
- **Retest (QA, cùng TR canonical):** Chạy lại ADM-10 s2 desktop+mobile: `hiddenImmediate=true`, cột biến mất và giữ sau F5; `headerOrderAfter` khớp URL `order`; reset trả mặc định; 0 console.error; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** `inventory-data-view.tableColumns()` map `columns()` và bỏ qua `hiddenColumns`/`columnOrder`; template row loop cũng dùng `columns()` → ẩn/đổi thứ tự chỉ đổi URL/localStorage, bảng không đổi. Kiểm chứng bổ sung phát hiện browser Back/Forward không đồng bộ query vào plugin router: Core `ModuleScreenHostComponent` chỉ truyền `route` khi `initialRoute` signal đổi, nên popstate về URL trùng `initialRoute` (bỏ filter/columns) không phát lại; plugin giữ query cũ.
- **Cách sửa (tận gốc):** thêm computed `visibleColumns` áp `columnOrder` (bổ sung cột thiếu) rồi lọc `hiddenColumns`; `tableColumns()` map `visibleColumns` + luôn append `actions` cuối; row template loop `visibleColumns()`; giữ nguyên stable ID cột/cell (`<tableId>-col-*`, `<tableId>-cell-*`). Trong `inventory-plugin-shell.component.ts` (plugin-owned, không sửa Core/shared): tách `applyHostRoute`; thêm listener `window.popstate` → `syncFromBrowserLocation()` đọc pathname/query trình duyệt (marker `/apps/inventory`) và điều hướng memory router; cờ `browserSyncPending` bỏ echo `op:route-change` ngược host khi sync từ browser để tránh history entry thừa; dọn listener trong `ngOnDestroy`.
- **File sửa:** `plugins/inventory/web/src/app/components/inventory-data-view.component.ts` + `.html`, `app/inventory-plugin-shell.component.ts`.
- **Kiểm chứng thật:** Desktop + Mobile — **24/24 check PASS**: `/warehouses` ẩn `allow_negative_stock` ngay header+cells+URL; move `name` xuống sau `warehouse_type` đúng header+cells, `actions` vẫn cuối; F5 giữ; reset trả đủ cột/thứ tự mặc định + xóa URL; Back khôi phục `hidden`+`order` từ URL; Forward trả mặc định; stable ID giữ; overflow=0; 0 `console.error`. Bằng chứng: log/json + ảnh `BUG-737-*`.
- **Ghi chú kiến trúc:** không sửa `src/frontend/shared/**`/`src/frontend/web/**`; nên Architect/Core owner cân nhắc đồng bộ popstate tại `ModuleScreenHostComponent` ở vòng sau; fix plugin-side idempotent và không phá contract.
- **Giới hạn:** chưa QA retest; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-737` — **Pass** (2/2 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (High) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 warehouses q=QA4-W (desc) -> columns panel -> hide allow_negative_stock -> F5 -> move name down -> Back -> Forward -> reset columns | Toggle config applied: column hidden immediately + after F5, URL hidden=allow_negative_stock; name moved after warehouse_type in header+cells+URL order, actions last, stable IDs; Back restor… | sortUrl0=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc; toggle=true; urlHide=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock; hiddenImmediate=true hiddenCells=0; hiddenAfterF5=true; nameDown… | **Pass** |
| s2 | mobile/UI | V2 warehouses q=QA4-W (desc) -> columns panel -> hide allow_negative_stock -> F5 -> move name down -> Back -> Forward -> reset columns | Toggle config applied: column hidden immediately + after F5, URL hidden=allow_negative_stock; name moved after warehouse_type in header+cells+URL order, actions last, stable IDs; Back restor… | sortUrl0=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc; toggle=true; urlHide=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock; hiddenImmediate=true hiddenCells=0; hiddenAfterF5=true; nameDown… | **Pass** |

![BUG-737 — QA retest FIX1 Desktop 1440×1000 — bug-737-01-columns-hidden-immediate-desktop.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-737-01-columns-hidden-immediate-desktop.png)

Hình — BUG-737 QA retest FIX1: `retest1/desktop/bug-737-01-columns-hidden-immediate-desktop.png` (Desktop 1440×1000).

![BUG-737 — QA retest FIX1 Desktop 1440×1000 — bug-737-05-columns-reset-default-mobile.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-737-05-columns-reset-default-mobile.png)

Hình — BUG-737 QA retest FIX1: `retest1/mobile/bug-737-05-columns-reset-default-mobile.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 24/24 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-737` Pass (2/2 bước); High có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
