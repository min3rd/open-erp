# [BUG-738] Tạo SKU trùng mã: chỉ hiện toast "Mã SKU đã tồn tại", không có lỗi inline tại trường `sku_code`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-738 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, map lỗi `INV_SKU_CODE_EXISTS` vào field `sku_code`) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-06, AC-S13-004-18 · R4-F04 — SKU/UoM (ADM-5 s5) · **Medium** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: điều kiện con AC-06 ("lỗi `INV_SKU_CODE_EXISTS` hiển thị tại trường") + AC-18 (lỗi theo trường) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Khi tạo SKU với mã đã tồn tại (`QA4-SKU-W4B`), form chỉ hiện toast `"Mã SKU đã tồn tại"`; không có text lỗi inline cạnh ô `sku_code` (`inline=""`). Drawer vẫn mở và giữ dữ liệu (đạt), nhưng thiếu lỗi trường theo yêu cầu.

## 2. Kỳ vọng (Expected)

Lỗi 409 `INV_SKU_CODE_EXISTS` hiển thị inline tại trường `sku_code` (ví dụ `#inventory-sku-input-sku_code-error` / `#inventory-sku-drawer-toast-error` inline) kèm focus trường lỗi đầu, giữ dữ liệu đã nhập; có thể kèm toast tổng.

## 3. Thực tế (Actual)

ADM-5 s5: `drawerOpen=true`; `inline=""`; `toastError="Mã SKU đã tồn tại"`; không có lỗi field trong drawer. (Bước script ghi Pass do chỉ assert drawer mở + toast; QA ghi nhận defect phụ.)

## 4. Bước tái hiện

1. V2 mở `/settings/apps/inventory/skus?drawer=create` → nhập SKU trùng mã `QA4-SKU-W4B` + base UoM hợp lệ → Save.
2. Quan sát lỗi: chỉ có toast `"Mã SKU đã tồn tại"`; ô `sku_code` không có text lỗi inline/focus lỗi.
3. Xác nhận drawer mở và dữ liệu giữ nguyên.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`admin/qa-admin-results.json`](../08_testing/evidence/rework4-2026-12-18/admin/qa-admin-results.json); (ADM-5 s5; bugCandidates BUG-CAND-ADM5-SKU-DUP-NO-INLINE) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`master-sku-06-duplicate-code-error.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/master-sku-06-duplicate-code-error.png) — ADM-5/desktop/1440×1000 — trùng mã SKU chỉ toast, không lỗi inline tại trường (s5)
- [`master-sku-04-created-detail.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/master-sku-04-created-detail.png) — ADM-5/desktop/1440×1000 — SKU `QA4-SKU-W4B` đã tồn tại (bối cảnh)

![BUG-738 — ADM-5/desktop/1440×1000 — trùng mã SKU chỉ toast, không lỗi inline tại trường (s5)](../08_testing/evidence/rework4-2026-12-18/admin/desktop/master-sku-06-duplicate-code-error.png)

Hình — ADM-5/desktop/1440×1000 — trùng mã SKU chỉ toast, không lỗi inline tại trường (s5).

![BUG-738 — ADM-5/desktop/1440×1000 — SKU `QA4-SKU-W4B` đã tồn tại (bối cảnh)](../08_testing/evidence/rework4-2026-12-18/admin/desktop/master-sku-04-created-detail.png)

Hình — ADM-5/desktop/1440×1000 — SKU `QA4-SKU-W4B` đã tồn tại (bối cảnh).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, map lỗi `INV_SKU_CODE_EXISTS` vào field `sku_code`); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Map `errors[].field=sku_code`/code `INV_SKU_CODE_EXISTS` vào field error inline của drawer SKU (dùng component field-error chung), focus trường lỗi đầu; giữ dữ liệu.
- **Retest (QA, cùng TR canonical):** Chạy lại ADM-5 s5 desktop+mobile: lỗi inline xuất hiện tại `sku_code`, giữ dữ liệu, có thể kèm toast; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** 409 `INV_SKU_CODE_EXISTS` trả top-level code (không có `errors[].field`) nên `applyError()` chỉ set `errorText`/toast, không set `fieldErrors['sku_code']`; input `sku_code` không xóa lỗi khi sửa; không focus trường lỗi đầu.
- **Cách sửa (tận gốc):** map cả `errors[].field=sku_code` qua vòng lặp fields và fallback `err.code === 'INV_SKU_CODE_EXISTS' && !fields['sku_code']` → `fields['sku_code'] = mapped.message`; hiển thị bằng `app-inventory-field-error` sẵn có (`id="inventory-sku-drawer-input-code-error"`, `data-field="sku_code"`); `setSkuCode()` clear lỗi `sku_code`; `focusFirstFieldError(fields)` focus input lỗi đầu (code/name/base uom/min/max/safety); giữ dữ liệu/drawer mở, vẫn toast; giữ validation client.
- **File sửa:** `plugins/inventory/web/src/app/components/inventory-sku-drawer.component.ts` + `.html`.
- **Kiểm chứng thật:** Desktop + Mobile — **16/16 check PASS**: V2 tạo SKU mã trùng `QA4-SKU-NONE` → HTTP 409; inline `#inventory-sku-drawer-input-code-error` message `Mã SKU đã tồn tại`, `data-field=sku_code`; drawer mở, code/name/base UoM giữ nguyên; focus `#inventory-sku-drawer-input-code`; sửa code lỗi inline mất ngay; 0 app `console.error` (browser network 409 đơn lẻ được phân loại là negative probe). Bằng chứng: log/json + ảnh `BUG-738-*`.
- **Giới hạn:** chưa QA retest; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-738` — **Pass** (2/2 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (Medium) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 opens SKU create drawer -> duplicate code QA4-SKU-NONE + valid base UoM -> Save -> observe; edit code | 409 INV_SKU_CODE_EXISTS shows inline error at #inventory-sku-drawer-input-code-error (data-field=sku_code, i18n "Mã SKU đã tồn tại"); drawer open, code/name kept; focus on #inventory-sku-dra… | drawerOpen=true; inlineError="Mã SKU đã tồn tại"; dataField=sku_code; toastError="Mã SKU đã tồn tại"; codeKept="QA4-SKU-NONE"; nameKept="Trùng mã SKU RT1"; focus="inventory-sku-drawer-input-code"; inlineAfterEdit=false; appConsoleErrors=0; browserNetworkLogs=1… | **Pass** |
| s2 | mobile/UI | V2 opens SKU create drawer -> duplicate code QA4-SKU-NONE + valid base UoM -> Save -> observe; edit code | 409 INV_SKU_CODE_EXISTS shows inline error at #inventory-sku-drawer-input-code-error (data-field=sku_code, i18n "Mã SKU đã tồn tại"); drawer open, code/name kept; focus on #inventory-sku-dra… | drawerOpen=true; inlineError="Mã SKU đã tồn tại"; dataField=sku_code; toastError="Mã SKU đã tồn tại"; codeKept="QA4-SKU-NONE"; nameKept="Trùng mã SKU RT1"; focus="inventory-sku-drawer-input-code"; inlineAfterEdit=false; appConsoleErrors=0; browserNetworkLogs=1… | **Pass** |

![BUG-738 — QA retest FIX1 Desktop 1440×1000 — bug-738-01-sku-dup-filled-desktop.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-738-01-sku-dup-filled-desktop.png)

Hình — BUG-738 QA retest FIX1: `retest1/desktop/bug-738-01-sku-dup-filled-desktop.png` (Desktop 1440×1000).

![BUG-738 — QA retest FIX1 Desktop 1440×1000 — bug-738-03-sku-dup-cleared-after-edit-mobile.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-738-03-sku-dup-cleared-after-edit-mobile.png)

Hình — BUG-738 QA retest FIX1: `retest1/mobile/bug-738-03-sku-dup-cleared-after-edit-mobile.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 16/16 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-738` Pass (2/2 bước); Medium có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
