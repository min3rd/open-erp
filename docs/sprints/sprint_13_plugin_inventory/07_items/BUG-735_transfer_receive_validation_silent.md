# [BUG-735] Form nhận chuyển kho: validation chặn Next nhưng không hiển thị lỗi inline cho received_qty/damaged_qty/reason_code

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-735 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, `inventory-transfer-drawer.component.html/.ts`) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-11, AC-S13-004-18, AC-S13-004-20 · R4-F07 — Chuyển kho & lệch (OPS-3 s2, OPS-3b) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: nghiệm thu P0 AC-11 (lỗi field giữ dữ liệu) + AC-18 (feedback lỗi form) + AC-20 · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Trên drawer nhận chuyển kho IN_TRANSIT (mobile/desktop), bấm Next khi `received_qty` rỗng hoặc khi `received_qty < dispatched` mà thiếu `reason_code` đều bị chặn (`blocked=true`) nhưng **không có lỗi inline nào** hiển thị. `validateReceiveLines()` ghi lỗi vào khóa `:received_qty`/`:damaged_qty`/`:reason_code` trong khi template chỉ render `:general`.

## 2. Kỳ vọng (Expected)

Khi Next bị chặn, hiển thị lỗi inline tại đúng dòng/trường (ví dụ `#inventory-transfer-receive-error-<lineId>` hoặc field error) nêu rõ trường bắt buộc/thiếu lý do; focus trường lỗi đầu; giữ dữ liệu đã nhập.

## 3. Thực tế (Actual)

OPS-3 s2 (mobile): `receivedPrefill=""`, `emptyErrors=[]`, `blocked=true`, sau đó nhận 0/1 → `RECEIVED_WITH_DISCREPANCY`, discrepancy OPEN gap 1 (nghiệp vụ đi tiếp được). OPS-3b s1 (mobile): T3 W1→W2 NONE×2; `emptyNext: blocked=true, visibleErrors=[]`; `missingReasonNext: blocked=true, visibleErrors=[]` → bước Fail. Root cause: `validateReceiveLines()` dùng key `lineErrors[lineId:received_qty]`, `[lineId:damaged_qty]`, `[lineId:reason_code]` nhưng template chỉ gọi `lineError(line.id)` = `lineErrors[lineId:general]`.

## 4. Bước tái hiện

1. V4 mở `/transfers?drawer=transfer&id=<IN_TRANSIT>&step=1` (ví dụ T1 hoặc T3 W1→W2 `QA4-SKU-NONE`×2).
2. Để trống `received_qty`, bấm stepper Next → bị chặn nhưng không thấy lỗi nào.
3. Nhập `received_qty=1` (< dispatched 2), để trống `reason_code`, bấm Next → tiếp tục bị chặn, vẫn không có lỗi hiển thị.
4. Chỉ khi nhập đủ received + lý do hợp lệ thì Next mới mở bước 2 xác nhận.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`ops/qa-ops-results.json`](../08_testing/evidence/rework4-2026-12-18/ops/qa-ops-results.json); (OPS-3 s2, OPS-3b s1 fail) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`ops-3-receive-mobile-form-mobile-empty.png`](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-form-mobile-empty.png) — OPS-3/mobile/390×844 — form nhận T1 với received trống
- [`ops-3-receive-mobile-empty-input-validation.png`](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-empty-input-validation.png) — OPS-3/mobile/390×844 — Next bị chặn, không có lỗi inline (Fail)
- [`ops-3b-validation-mobile-empty-next-no-visible-error.png`](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3b-validation-mobile-empty-next-no-visible-error.png) — OPS-3b/mobile/390×844 — T3: empty Next blocked, `visibleErrors=[]` (Fail)
- [`ops-3b-validation-mobile-missing-reason-no-visible-error.png`](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3b-validation-mobile-missing-reason-no-visible-error.png) — OPS-3b/mobile/390×844 — thiếu lý do: blocked, không lỗi hiển thị (Fail)

![BUG-735 — OPS-3/mobile/390×844 — form nhận T1 với received trống](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-form-mobile-empty.png)

Hình — OPS-3/mobile/390×844 — form nhận T1 với received trống.

![BUG-735 — OPS-3/mobile/390×844 — Next bị chặn, không có lỗi inline (Fail)](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-empty-input-validation.png)

Hình — OPS-3/mobile/390×844 — Next bị chặn, không có lỗi inline (Fail).

![BUG-735 — OPS-3b/mobile/390×844 — T3: empty Next blocked, `visibleErrors=[]` (Fail)](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3b-validation-mobile-empty-next-no-visible-error.png)

Hình — OPS-3b/mobile/390×844 — T3: empty Next blocked, `visibleErrors=[]` (Fail).

![BUG-735 — OPS-3b/mobile/390×844 — thiếu lý do: blocked, không lỗi hiển thị (Fail)](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-3b-validation-mobile-missing-reason-no-visible-error.png)

Hình — OPS-3b/mobile/390×844 — thiếu lý do: blocked, không lỗi hiển thị (Fail).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, `inventory-transfer-drawer.component.html/.ts`); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Template render đủ lỗi theo trường (`received_qty`, `damaged_qty`, `reason_code`) cạnh input dòng, hoặc đổi key validation về `:general` + thông điệp i18n tương ứng; giữ hành vi chặn Next và focus lỗi đầu.
- **Retest (QA, cùng TR canonical):** Chạy lại OPS-3 s2 + OPS-3b desktop/mobile: empty Next hiện lỗi inline bắt buộc; thiếu lý do hiện `INV_DISCREPANCY_REASON_REQUIRED` i18n; dữ liệu giữ nguyên; 0 console.error; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** `validateReceiveLines()` ghi key `${lineId}:received_qty`/`:damaged_qty`/`:reason_code` nhưng template chỉ render `lineError(line.id)` general → Next chặn im lặng, người dùng không thấy lỗi.
- **Cách sửa (tận gốc):** thêm `lineErrorSummary(lineId)` + render `app-inventory-field-error` đúng từng trường (received/damaged/reason/bin) cùng dòng tổng `#inventory-transfer-receive-error-<lineId>` (role=alert) giữ selector cũ; `clearLineErrors(lineId)` khi người dùng sửa; `focusFirstError(errors)` focus input lỗi đầu tiên (received → damaged → reason → lot/serial → bin); rule rỗng → `inventory.field.required`, âm/không số → `inventory.field.non_negative`, received+damaged > dispatched → `inventory.transfer.receive.error_sum`, received < dispatched thiếu lý do → `inventory.error.INV_DISCREPANCY_REASON_REQUIRED`; dữ liệu nhập giữ nguyên; dispatch cũng focus lỗi đầu.
- **File sửa:** `plugins/inventory/web/src/app/components/inventory-transfer-drawer.component.ts` + `.html`.
- **Kiểm chứng thật:** Desktop + Mobile — **24/24 check PASS**: transfer `QA4-W1 → QA4-W2` `IN_TRANSIT`; Next rỗng hiện lỗi inline tại received + dòng tổng, chặn Next, focus ô received; nhập received=0 thiếu lý do hiện lỗi tại reason + dòng tổng, focus ô reason, giữ `received="0"`/`damaged="0"`; sửa hợp lệ mở confirm không F5; desktop nhận POSTED; overflow=0; 0 `console.error`. Bằng chứng: log/json + ảnh `BUG-735-*`.
- **Giới hạn:** chưa QA retest; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-735` — **Pass** (4/4 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (High) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens IN_TRANSIT transfer receive form (desktop) -> Next empty -> observe inline errors/focus -> received=0, reason blank -> Next | Empty Next blocked WITH visible inline required error at received field + line summary #inventory-transfer-receive-error-<lineId>, focus received; received=0 without reason blocked WITH visi… | receivedPrefill=""; empty: blocked=true, errors=[{"id":"inventory-transfer-receive-input-received-7afe1d0a-8d6f-4864-8d6a-8fc8ca70399c-error","text":"Trường bắt buộc"},{"id":"inventory-transfer-receive-error-7afe1d0a-8d6f-4864-8d6a-8fc8ca70399c","text":"Trường… | **Pass** |
| s2 | desktop/UI | Fill received=1 (<2) + reason RT1-THIEU-1 -> Next -> confirm -> receive (discrepancy) | Confirm opens without reload; receive -> RECEIVED_WITH_DISCREPANCY + discrepancy OPEN gap 1; 0 console.error | status=RECEIVED_WITH_DISCREPANCY; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |
| s3 | mobile/UI | V4 opens IN_TRANSIT transfer receive form (desktop) -> Next empty -> observe inline errors/focus -> received=0, reason blank -> Next | Empty Next blocked WITH visible inline required error at received field + line summary #inventory-transfer-receive-error-<lineId>, focus received; received=0 without reason blocked WITH visi… | receivedPrefill=""; empty: blocked=true, errors=[{"id":"inventory-transfer-receive-input-received-524aca57-a8e7-439f-99a2-45857bcb19e7-error","text":"Trường bắt buộc"},{"id":"inventory-transfer-receive-error-524aca57-a8e7-439f-99a2-45857bcb19e7","text":"Trường… | **Pass** |
| s4 | mobile/UI | Fill received=2 (full) + Next -> confirm -> receive (POSTED) | Confirm opens; receive full -> POSTED, in_transit 0; 0 app console.error; overflow 0; touch >=40 | status=POSTED; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-735 — QA retest FIX1 Desktop 1440×1000 — bug-735-01-validation-empty-form-desktop.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-735-01-validation-empty-form-desktop.png)

Hình — BUG-735 QA retest FIX1: `retest1/desktop/bug-735-01-validation-empty-form-desktop.png` (Desktop 1440×1000).

![BUG-735 — QA retest FIX1 Desktop 1440×1000 — bug-735-05-receive-after-mobile.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-735-05-receive-after-mobile.png)

Hình — BUG-735 QA retest FIX1: `retest1/mobile/bug-735-05-receive-after-mobile.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 24/24 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-735` Pass (4/4 bước); High có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
