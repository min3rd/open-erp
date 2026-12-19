# [BUG-732] QC drawer: lỗi tổng kiểm định cũ vẫn hiển thị sau khi sửa pass_qty đúng; nút Next bị khóa đến khi F5

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-732 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, `inventory-receipt-drawer.component.ts` `qcError()`/`setRecord()`/`onStepChange()`) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-09, AC-S13-004-18 · R4-F05 — Nhập kho/QC (OPS-1 s7–s8) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: nghiệm thu P0 AC-09 (QC confirm) + AC-18 (phản hồi form sống) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Trong drawer QC bước 1, nhập `pass_qty=5` (actual 8) → hiện lỗi `INV_QC_SUM_MISMATCH` inline và Next bị chặn (đúng). Sửa `pass_qty=8` cho `pass+fail == actual` nhưng lỗi cũ vẫn hiện `"Tổng số lượng kiểm định không khớp"` và Next vẫn bị chặn; chỉ F5 mới xóa lỗi và mở được bước 2 xác nhận.

## 2. Kỳ vọng (Expected)

Lỗi tổng QC được tính live từ giá trị hiện tại: khi `pass_qty + fail_qty == actual_qty` thì lỗi inline biến mất ngay; Next mở bước 2 xác nhận (`#inventory-receipt-confirm-qc`); ghi QC được không cần reload.

## 3. Thực tế (Actual)

OPS-1 s7: `pass=5` → `liveError="Tổng số lượng kiểm định không khớp"`, `firstNextBlocked=true`; nhập `pass=8` → `input=8` nhưng `errorStillShown=true`, `secondNextBlocked=true` → bước Fail. Nguyên nhân theo điều tra script: `qcError()` trả `qcLineError()[lineId]` trước khi tính live; `setRecord()` không xóa cache `qcLineError`; `onStepChange()` đọc lại `qcError()` nên bị khóa đến khi F5. OPS-1 s8 sau F5 mới qua được bước 1 (QC POSTED) — nhưng gặp BUG-734.

## 4. Bước tái hiện

1. V4 mở `/settings/apps/inventory/receipts` → mở phiếu IN_QC có dòng LOT `actual=8` → drawer step 1 (QC form).
2. Nhập `pass_qty=5`, `fail_qty=0` → thấy lỗi inline tổng không khớp; bấm stepper Next (bị chặn, đúng).
3. Sửa `pass_qty=8` = actual → quan sát lỗi inline và bấm Next lần nữa.
4. Kỳ vọng lỗi mất và mở bước 2 confirm; thực tế lỗi còn, Next vẫn chặn tới khi F5.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`ops/qa-ops-results.json`](../08_testing/evidence/rework4-2026-12-18/ops/qa-ops-results.json); (OPS-1 s7 fail, s8 sau F5) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`ops-1-qc-desktop-in-qc-form.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-in-qc-form.png) — OPS-1/desktop/1440×1000 — QC form step 1 của phiếu IN_QC
- [`ops-1-qc-desktop-sum-mismatch-error.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-sum-mismatch-error.png) — OPS-1/desktop/1440×1000 — pass=5/actual 8 hiện lỗi tổng không khớp
- [`ops-1-qc-desktop-stale-error-after-correcting-pass8.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-stale-error-after-correcting-pass8.png) — OPS-1/desktop/1440×1000 — đã sửa pass=8 nhưng lỗi cũ vẫn hiện, Next vẫn chặn (Fail s7)

![BUG-732 — OPS-1/desktop/1440×1000 — QC form step 1 của phiếu IN_QC](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-in-qc-form.png)

Hình — OPS-1/desktop/1440×1000 — QC form step 1 của phiếu IN_QC.

![BUG-732 — OPS-1/desktop/1440×1000 — pass=5/actual 8 hiện lỗi tổng không khớp](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-sum-mismatch-error.png)

Hình — OPS-1/desktop/1440×1000 — pass=5/actual 8 hiện lỗi tổng không khớp.

![BUG-732 — OPS-1/desktop/1440×1000 — đã sửa pass=8 nhưng lỗi cũ vẫn hiện, Next vẫn chặn (Fail s7)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-stale-error-after-correcting-pass8.png)

Hình — OPS-1/desktop/1440×1000 — đã sửa pass=8 nhưng lỗi cũ vẫn hiện, Next vẫn chặn (Fail s7).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, `inventory-receipt-drawer.component.ts` `qcError()`/`setRecord()`/`onStepChange()`); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Tính `qcError()` live từ record hiện tại (không ưu tiên cache `qcLineError`); xóa entry `qcLineError` khi record thay đổi; đảm bảo `onStepChange()` dùng cùng hàm live.
- **Retest (QA, cùng TR canonical):** Chạy lại OPS-1 s7 desktop (+ mobile nếu bổ sung): sau khi sửa pass=8, lỗi inline mất ngay và Next mở step 2 confirm không cần F5; 0 console.error; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** `qcError()` ưu tiên cache `qcLineError` cũ trước khi tính live; `setRecord()` không xóa cache; `onStepChange()` đọc `qcError()` nên lỗi tổng QC cũ dính lại và khóa Next tới khi F5.
- **Cách sửa (tận gốc):** thêm `liveQcError(lineId)` tính trực tiếp từ `line.actual_qty` + `qcPass`/`qcFail` + serial rule; `qcError()` trả live trước, fallback cache; `setRecord('pass'|'fail')` xóa cache dòng + `errorText`; `loadLines()` reset `qcLineError`; `onStepChange()` kiểm live, focus input lỗi đầu tiên; sửa `pass=8` thì lỗi inline mất ngay và Next mở step 2 confirm không cần F5.
- **File sửa:** `plugins/inventory/web/src/app/components/inventory-receipt-drawer.component.ts`.
- **Kiểm chứng thật:** Desktop + Mobile — **10/10 check PASS**: phiếu hỗn hợp tại `QA4-W1` (`require_qc=true`), pass=5 hiện inline error + Next bị chặn + focus `#inventory-receipt-qc-input-pass-<lineId>`; sửa pass=8 lỗi inline mất ngay (không F5); Next mở `#inventory-receipt-confirm-qc` (`step=2`); 0 `console.error`/pageerror. Bằng chứng: `.tmp/s13-rework4-fix1-web-verify.log`/`.json`, ảnh `BUG-732-*`.
- **Giới hạn:** chưa QA retest; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-732` — **Pass** (2/2 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (High) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens IN_QC receipt A (LOT actual 8 + NONE actual 2) -> QC pass=5 -> Next blocked -> pass=8 -> observe error + Next (no F5) | pass=5 shows inline INV_QC_SUM_MISMATCH and blocks Next; correcting pass=8 clears inline error immediately and Next opens step 2 confirm (#inventory-receipt-confirm-qc) without F5; 0 app con… | qcForm=true; pass5 errorShown=true text="Tổng số lượng kiểm định không khớp"; firstNextBlocked=true; pass8 errorStillShown=false text=""; nextOpenedStep2Confirm=true; appConsoleErrors=0; pageErrors=0; overflow=0 | **Pass** |
| s2 | mobile/UI | V4 opens IN_QC receipt B (LOT actual 8 + NONE actual 2) -> QC pass=5 -> Next blocked -> pass=8 -> observe error + Next (no F5) | pass=5 shows inline INV_QC_SUM_MISMATCH and blocks Next; correcting pass=8 clears inline error immediately and Next opens step 2 confirm (#inventory-receipt-confirm-qc) without F5; 0 app con… | qcForm=true; pass5 errorShown=true text="Tổng số lượng kiểm định không khớp"; firstNextBlocked=true; pass8 errorStillShown=false text=""; nextOpenedStep2Confirm=true; appConsoleErrors=0; pageErrors=0; overflow=0 | **Pass** |

![BUG-732 — QA retest FIX1 Desktop 1440×1000 — bug-732-01-qc-sum-error-desktop.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-732-01-qc-sum-error-desktop.png)

Hình — BUG-732 QA retest FIX1: `retest1/desktop/bug-732-01-qc-sum-error-desktop.png` (Desktop 1440×1000).

![BUG-732 — QA retest FIX1 Desktop 1440×1000 — bug-732-02-qc-cleared-next-opens-mobile.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-732-02-qc-cleared-next-opens-mobile.png)

Hình — BUG-732 QA retest FIX1: `retest1/mobile/bug-732-02-qc-cleared-next-opens-mobile.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 10/10 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-732` Pass (2/2 bước); High có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
