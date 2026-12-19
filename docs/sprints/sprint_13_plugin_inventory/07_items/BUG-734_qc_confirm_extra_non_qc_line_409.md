# [BUG-734] QC confirm gửi thêm `POST /receipts/{id}/qc` cho dòng không có QC (qc_status null) sau khi phiếu đã POSTED → 409, console.error và toast lỗi

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-734 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (backend `TASK-768` QC state machine + web `TASK-769` `qcPendingLines`; cần PM/Architect chốt contract) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-09, AC-S13-004-18, AC-S13-004-20 · R4-F05 — Nhập kho/QC (OPS-1) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-768` + `TASK-769`; contract ruling PM/Architect về việc POSTED sau từng QC hay sau tất cả dòng · blocks: nghiệm thu P0 AC-09 (QC) + AC-18 (0 console.error/toast lỗi sau thành công) + AC-20 · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Phiếu nhập hỗn hợp tại W1 (`require_qc=true`) có dòng LOT `qc_status=PENDING` và dòng NONE được ghi sổ trực tiếp khi receive (`qc_status=null`). QC form lọc `qc_status === "PENDING" || qc_status === ""` nên hiển thị cả dòng NONE; vòng lặp confirm gửi `POST /qc` cho dòng LOT (200, backend set phiếu `POSTED`) rồi gửi tiếp `POST /qc` cho dòng NONE → **409 `ERR_VOUCHER_INVALID_STATE`**, toast lỗi và `console.error` sau khi QC thành công.

## 2. Kỳ vọng (Expected)

QC form chỉ liệt kê dòng thực sự chờ QC (`qc_status=PENDING`); mỗi lần confirm chỉ gửi POST /qc cho dòng hợp lệ; tất cả trả 200; phiếu POSTED sau khi mọi dòng chờ QC xử lý xong; 0 `console.error`, 0 toast lỗi sau QC thành công.

## 3. Thực tế (Actual)

OPS-1: `badResponses=["409 /api/v1/inventory/receipts/882dcac0-624f-4ceb-b6e9-7175c965084f/qc"]`; `consoleErrors` có `Failed to load resource: … 409 (Conflict)` tại URL `/api/v1/inventory/receipts/882dcac0-…/qc`; toast lỗi sau QC. Root cause: web `qcPendingLines()` coi `qc_status null/""` là pending (dòng NONE đã post ở receive); backend `ReceiptService.qc()` set `v.status=POSTED` ngay lần QC đầu nên bất kỳ dòng pending thứ hai (receipt hỗn hợp hoặc >1 dòng LOT) đều nhận 409. OPS-1 s13 Fail (console.error=1).

## 4. Bước tái hiện

1. V4 tạo/nhận phiếu PURCHASE_IN tại `QA4-W1` (`require_qc=true`): dòng LOT expected 10 + dòng NONE expected 5; nhận một phần BACKORDER → phiếu `IN_QC` (line LOT `qc_status=PENDING`, line NONE `qc_status=null`).
2. Mở drawer QC step 1 → thấy cả 2 dòng trong danh sách chờ QC (dòng NONE bị tính nhầm).
3. Bấm confirm QC (`#inventory-receipt-btn-confirm-qc`): POST QC cho line 1 = 200 (voucher POSTED), rồi POST QC cho line 2 = 409 `ERR_VOUCHER_INVALID_STATE`.
4. Quan sát Chrome console `Failed to load resource … 409 (Conflict)` + toast lỗi dù QC đã ghi thành công.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`ops/qa-ops-results.json`](../08_testing/evidence/rework4-2026-12-18/ops/qa-ops-results.json); (OPS-1 s8/s13 fail; consoleErrors=1) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`ops-1-qc-desktop-in-qc-form.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-in-qc-form.png) — OPS-1/desktop/1440×1000 — QC form liệt kê cả dòng NONE (qc_status null)
- [`ops-1-qc-desktop-confirm-step2.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-confirm-step2.png) — OPS-1/desktop/1440×1000 — bước confirm QC
- [`ops-1-posted-desktop-step3-posted-backorder-link.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-step3-posted-backorder-link.png) — OPS-1/desktop/1440×1000 — sau QC phiếu POSTED nhưng có toast lỗi/console.error (409)

![BUG-734 — OPS-1/desktop/1440×1000 — QC form liệt kê cả dòng NONE (qc_status null)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-in-qc-form.png)

Hình — OPS-1/desktop/1440×1000 — QC form liệt kê cả dòng NONE (qc_status null).

![BUG-734 — OPS-1/desktop/1440×1000 — bước confirm QC](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-confirm-step2.png)

Hình — OPS-1/desktop/1440×1000 — bước confirm QC.

![BUG-734 — OPS-1/desktop/1440×1000 — sau QC phiếu POSTED nhưng có toast lỗi/console.error (409)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-step3-posted-backorder-link.png)

Hình — OPS-1/desktop/1440×1000 — sau QC phiếu POSTED nhưng có toast lỗi/console.error (409).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (backend `TASK-768` QC state machine + web `TASK-769` `qcPendingLines`; cần PM/Architect chốt contract); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Web: `qcPendingLines()` chỉ lọc `qc_status === "PENDING"` (không coi null/"" là pending). Backend/contract: chốt rõ state machine (POSTED sau tất cả QC hay từng dòng) và trả 4xx có kiểm soát; đảm bảo loop confirm chỉ gọi dòng pending thật.
- **Retest (QA, cùng TR canonical):** Chạy lại OPS-1 (và ca receipt >1 dòng LOT/QC) trên desktop+mobile: mọi POST /qc trả 200, phiếu POSTED đúng, 0 toast lỗi/0 console.error ngoài negative probes; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer — phần backend (2026-12-18 — `TASK-768`, chờ web `TASK-769` + QA retest)

- **Nguyên nhân gốc (backend):** `ReceiptService.qc()` (1) không kiểm `line.qcStatus` nên dòng không QC (`qc_status=null`) hoặc dòng đã QC vẫn được xử lý; (2) set `v.status = POSTED` ngay ở lần QC đầu tiên → phiếu >1 dòng `PENDING` hoặc phiếu hỗn hợp (LOT `PENDING` + NONE `qc_status=null`) bị `409 ERR_VOUCHER_INVALID_STATE` ở lần `/qc` kế tiếp dù dòng trước đã thành công.
- **Cách sửa (tận gốc — state machine `IN_QC`):**
  1. `POST /receipts/{id}/qc` chỉ nhận khi phiếu `IN_QC` (khác → 409 `ERR_VOUCHER_INVALID_STATE`, params `voucher_id`, `current_status` — giữ nguyên).
  2. **Mới:** dòng phải có `line.qcStatus == "PENDING"`; dòng không QC (`qc_status=null`/vắng key) hoặc đã có kết quả (`PASS`/`PARTIAL`/`FAIL`) bị từ chối có kiểm soát bằng **409 `ERR_VOUCHER_INVALID_STATE`** params `voucher_id`, `current_status` (trạng thái phiếu, thường `IN_QC`), `line_id`, `qc_status` (`""` nếu null); không ghi `QcInspection`, không post, không đổi trạng thái phiếu/dòng.
  3. Mỗi dòng `PENDING` được QC đúng 1 lần: kiểm tổng `pass_qty + fail_qty == line.actualQty` (422 `INV_QC_SUM_MISMATCH`), lưu `QcInspection`, cập nhật lot `PASS/FAIL`, post phần pass + trừ incoming booked + áp serial (idempotency `qc-pass:<lineId>`), rồi cập nhật `line.qcStatus = result` (`PASS`/`PARTIAL`/`FAIL`). Gọi lại `/qc` trên dòng đã xử lý trả 409 ở bước (2), không double-post.
  4. **Mới:** sau khi cập nhật dòng, đếm các dòng còn `qc_status = PENDING` của phiếu. Chỉ khi **không còn dòng `PENDING`** mới set `v.status = POSTED`, `postedAt`, `postedBy = actorId` và ghi audit `VOUCHER/POST` (đúng 1 event POST/phiếu). Còn dòng `PENDING` → phiếu giữ `IN_QC`, response vẫn `200 INV_QC_RECORDED` với `data.status = "IN_QC"`.
  5. Dòng không QC (`qc_status null`) vẫn được post trực tiếp trong `receive` như cũ; không bị đưa vào danh sách QC.
- **Contract cuối cho web (`TASK-769`):** response 200 `INV_QC_RECORDED` + `data.status` = `IN_QC` (còn dòng chờ) hoặc `POSTED` (vừa xử lý dòng `PENDING` cuối cùng). Web phải lọc `qc_status === "PENDING"` (không coi `null`/`""` là pending); chỉ gửi `/qc` cho dòng `PENDING` còn lại; sau mỗi response đọc `data.status` và dừng khi `POSTED`; nếu nhận 409 `ERR_VOUCHER_INVALID_STATE` với `params.line_id`/`params.qc_status` thì coi là dòng không còn chờ QC (reload), không gửi lại. Chi tiết đầy đủ tại [00_HANDOFF-S13-REWORK4-FIX1-BE.md](./00_HANDOFF-S13-REWORK4-FIX1-BE.md) 0.1 §3.
- **File sửa:** `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/ReceiptService.java` (`qc()`), test `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryReceiptRework4Test.java` (thêm `multiLineQcStateMachineRejectsNonQcLineAndPostsEachLineOnce`; giữ test 1 dòng cũ `qcFlowForLotExpiryWarehouse`).
- **Test phủ:** phiếu 3 dòng (A LOT `PENDING`, NONE `qc_status=null`, B LOT `PENDING`); gọi `/qc` trên dòng NONE khi phiếu `IN_QC` → 409 `ERR_VOUCHER_INVALID_STATE` params `voucher_id`, `current_status=IN_QC`, `line_id`, `qc_status=""`, phiếu vẫn `IN_QC`, tồn A chưa đổi; QC A → 200 `data.status=IN_QC`, A `PASS`, phiếu chưa `POSTED`, stock-card A đúng 1 entry +5, on-hand 5/incoming 0; gọi lại `/qc` A → 409 params `line_id`/`qc_status=PASS`, stock-card/on-hand không đổi; QC B (có serial seed `RETURNED`) → 200 `data.status=POSTED`, B `PASS`, serial `IN_STOCK` đúng 1 lần, stock-card B 1 entry +4, on-hand 4/incoming 0, audit `VOUCHER` có đúng 1 action `POST`; gọi `/qc` dòng NONE sau `POSTED` → 409 `params.current_status=POSTED`, phiếu còn `POSTED`. **Regression:** test 1 dòng `qcFlowForLotExpiryWarehouse` vẫn Pass (Pass 3/Fail 2 → `POSTED`, line `PARTIAL`, lot `FAIL`, lần 2 → 409).
- **Lệnh/bằng chứng thật (2026-12-18, PostgreSQL `openerp_test_s13_r4` + Redis thật):** `mvn -f plugins/pom.xml -pl inventory test` → **EXIT 0, 39 tests, 0 failures, 0 errors, 0 skipped** (`.tmp/s13-rework4-fix1-be-test.log`); build plugin/backend EXIT 0 (`.tmp/s13-rework4-fix1-be-plugin-build.log`, `.tmp/s13-rework4-fix1-be-backend-build.log`); container/health tại handoff 0.1.
- **Giới hạn/chưa kiểm chứng:** **phần web** (`qcPendingLines()`/confirm loop, `TASK-769`) chưa sửa ở gói BE này — bug chỉ chuyển `Fixed` hoàn toàn sau khi cả BE + Web bàn giao và QA retest; chưa retest browser (QA `TASK-770`). Không migration/DDL, không đổi route/DTO/`ResponseKey`/quyền, không chạm DB app/Redis/volume, không commit/push.
- **Owner:** backend `sdlc-developer` (`TASK-768`) + web `sdlc-developer` (`TASK-769`); **trạng thái header:** `Fixed — chờ QA retest` (phần BE Fixed, chờ web + QA retest; không tự Done/Verified).

### 7.1. Phần web (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc (web):** `qcPendingLines()` coi `qc_status` `null`/`''` là pending nên form/confirm hiển thị và gửi `POST /receipts/{id}/qc` cho dòng NONE (không QC) sau khi dòng LOT đã làm phiếu `POSTED` → 409 `ERR_VOUCHER_INVALID_STATE`, toast lỗi và `console.error`.
- **Cách sửa (web — bám contract backend §3.2 của `HANDOFF-S13-REWORK4-FIX1-BE` 0.1):**
  1. `qcPendingLines()` chỉ lọc `String(line.qc_status ?? '').toUpperCase() === 'PENDING'` (không coi `null`/`''` là pending) → form QC/confirm chỉ còn dòng chờ QC thật.
  2. Confirm loop chỉ đưa các dòng `PENDING` vào queue; sau mỗi response đọc `res.data.status` và dừng khi `POSTED`; không gửi `/qc` cho dòng NONE/không pending.
  3. `isStaleQcLineError(err)`: nhận `409 ERR_VOUCHER_INVALID_STATE` có `params.line_id`/`params.qc_status` → coi dòng không còn chờ QC: clear cache/`errorText`, `reload()`, không retry, không toast lỗi; nhánh lỗi khác vẫn map field + toast + reload.
  4. Precheck `submitQc()` dùng live validation (không cache cũ); `loadLines()` reset `qcLineError`; giữ step 2/3, F5, stable ID.
- **File sửa (web):** `plugins/inventory/web/src/app/components/inventory-receipt-drawer.component.ts`.
- **Kiểm chứng thật (Desktop + Mobile):** **31/31 check PASS** —
  - Phiếu hỗn hợp `QA4-W1`: LOT `PENDING` + NONE `qc_status=null`; QC queue chỉ có 1 dòng LOT (không render input NONE); confirm gửi đúng 1 `POST /qc` (line LOT, `pass_qty=8`, `fail_qty=0`) → `200`, phiếu `POSTED`, LOT `PASS`, NONE `null`; 0 409, 0 toast lỗi, 0 `console.error`.
  - Probe âm tính 2 dòng LOT (desktop): QC out-of-band dòng 1 (200, phiếu còn `IN_QC`); UI confirm gửi đúng 1 request dòng 1 → nhận 409 `ERR_VOUCHER_INVALID_STATE` có `line_id`/`qc_status` → reload im lặng (query confirm còn, không `confirmError`, không toast lỗi, không retry, request count vẫn 1, phiếu `IN_QC`); bấm confirm lại chỉ gửi dòng 2 còn `PENDING` → `200`, phiếu `POSTED`, cả 2 dòng `PASS`; app `console.error=0`; chỉ browser network log 409 đơn lẻ của probe âm tính (phân loại expected).
  - Bằng chứng: `.tmp/s13-rework4-fix1-web-verify.log`/`.json`, ảnh `BUG-734-*`; fixture 2-LOT/phiếu hỗn hợp ghi trong handoff FIX1 WEB §5.
- **Giới hạn:** chưa QA retest; không sửa backend trong gói web (phần BE giữ lịch sử 0.2); không tự Done/Verified/Approved.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-734` — **Pass** (7/7 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (High) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens mixed IN_QC receipt A (LOT PENDING + NONE qc_status=null) -> QC queue -> pass=8 -> Next -> confirm QC | QC queue only LOT PENDING line (no input for NONE); confirm sends exactly 1 POST /qc -> 200; voucher POSTED; 0 error toast; 0 app console.error (no 409) | qcInputs=["inventory-receipt-qc-input-pass-9bb4d609-d3db-4a4f-ad70-c5c109d6377f"]; noneInputPresent=false; qcPosts=1 ["/api/v1/inventory/receipts/24f13664-52a9-4eaf-a1ba-f09cb5c57427/qc"]; postedStatus=POSTED; errorToast=false ""; appConsoleErrors=0; badRespon… | **Pass** |
| s2 | desktop/API | Verify receipt A lines after QC | LOT line qc_status=PASS; NONE line qc_status null; both actual_qty preserved (8 / 2) | LOT={actual:8,qc:PASS}; NONE={actual:2,qc:undefined} | **Pass** |
| s3 | mobile/UI | V4 mobile opens mixed IN_QC receipt B -> QC queue -> pass=8 -> Next -> confirm QC | Only LOT pending line in queue; exactly 1 POST /qc -> 200; POSTED; 0 error toast; 0 app console.error; overflow 0; touch >=40 | qcInputs=["inventory-receipt-qc-input-pass-b56b90b5-16de-4b87-9fae-59d5ee6e65a5"]; noneInputPresent=false; qcPosts=1; postedStatus=POSTED; errorToast=false; appConsoleErrors=0; overflowMax=0; touchUnder40=0 | **Pass** |
| s4 | desktop/API | POST /receipts/83e908a0-9020-4c8d-aeda-044f3007006c/qc on non-QC NONE line while voucher IN_QC (PN-83E908A0) | 409 ERR_VOUCHER_INVALID_STATE with params voucher_id, current_status=IN_QC, line_id, qc_status (empty for null); no QcInspection/post, voucher stays IN_QC, balances unchanged | status=409; code=ERR_VOUCHER_INVALID_STATE; params={"voucher_id":"83e908a0-9020-4c8d-aeda-044f3007006c","current_status":"IN_QC","line_id":"373c50c5-f960-4bf4-b393-c8b1d3300e37","qc_status":""}; voucherStatus=IN_QC; lotOnHandBefore=102 after=102 | **Pass** |
| s5 | desktop/UI | V4 opens multi-line IN_QC receipt (LOT A 3, NONE 1, LOT B 4) -> fill pass 3 & 4 -> Next -> confirm QC | QC queue shows exactly 2 LOT pending lines; confirm sends 2 POST /qc (one per pending line), each 200; voucher stays IN_QC after line 1 and becomes POSTED after last line; 0 error toast; 0 a… | qcInputs=["inventory-receipt-qc-input-pass-03019429-1ca1-44ae-85b0-912028ef2533","inventory-receipt-qc-input-pass-0937263e-66c7-4eb4-9436-8e3301b84b62"]; qcPosts=2 ["/api/v1/inventory/receipts/83e908a0-9020-4c8d-aeda-044f3007006c/qc","/api/v1/inventory/receipt… | **Pass** |
| s6 | desktop/UI | Stale 409 probe: UI loaded 2 pending LOT lines; out-of-band API QC line1 -> confirm in UI | OOB QC line1 -> 200 and voucher IN_QC; UI sends exactly 1 POST /qc (line1) -> 409 ERR_VOUCHER_INVALID_STATE with line_id/qc_status -> silent reload, no retry, no error toast, 0 app console.e… | oobStatus=200; afterOobVoucher=IN_QC; staleQcReqs=1; qcBadResponses=["409 /api/v1/inventory/receipts/8e45a89f-6b8c-4647-90ab-7012b5c30ddd/qc"]; voucherAfterStale=IN_QC; errorToast=false; appConsoleErrors=0; browserNetworkLogs=1 | **Pass** |
| s7 | desktop/UI | Reload drawer after stale 409: QC only remaining PENDING line2 -> confirm | Only line2 input pending; 1 POST /qc -> 200; voucher POSTED | pendingInputs=["inventory-receipt-qc-input-pass-b140221f-db99-480b-b7ff-bbefcc03fc47"]; qcPosts=1; postedStatus=POSTED | **Pass** |

![BUG-734 — QA retest FIX1 Desktop 1440×1000 — bug-734-01-mixed-qc-queue-only-pending.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-734-01-mixed-qc-queue-only-pending.png)

Hình — BUG-734 QA retest FIX1: `retest1/desktop/bug-734-01-mixed-qc-queue-only-pending.png` (Desktop 1440×1000).

![BUG-734 — QA retest FIX1 Desktop 1440×1000 — bug-734-08-stale-409-remaining-line-posted.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-734-08-stale-409-remaining-line-posted.png)

Hình — BUG-734 QA retest FIX1: `retest1/desktop/bug-734-08-stale-409-remaining-line-posted.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** (BE Fixed, chờ web) | `TASK-768` sửa `ReceiptService.qc()` state machine `IN_QC` (chỉ `POSTED` khi hết dòng `PENDING`, guard dòng `PENDING`, từ chối dòng non-QC 409 có kiểm soát); chốt contract cho web; test `multiLineQcStateMachineRejectsNonQcLineAndPostsEachLineOnce`; 39/0/0/0; phần web chờ `TASK-769`, QA retest `TASK-770` |
| 0.3 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** (đủ BE + Web) | `TASK-769` fix round 1 phần web `BUG-734`: `qcPendingLines()` chỉ `PENDING`, confirm loop theo `data.status`/dừng khi `POSTED`, xử lý 409 stale im lặng (reload, không retry/toast), probe mixed + 2-LOT stale 409 pass desktop+mobile; 0 app `console.error`; chờ QA `TASK-770` retest |
| 0.4 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-734` Pass (7/7 bước); High có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
