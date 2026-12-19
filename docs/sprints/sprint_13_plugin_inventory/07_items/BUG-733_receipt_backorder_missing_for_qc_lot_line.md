# [BUG-733] Nhận một phần BACKORDER với dòng lô cần QC không sinh phiếu bù `-BO` DRAFT (nhánh `lotQc` bỏ qua `createBackorder`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-733 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (backend `TASK-768`, `ReceiptService.receive()` nhánh `lotQc`/BACKORDER) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-08, AC-S13-004-07 · R4-F05 — Nhập kho/QC/backorder (OPS-1) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-768`; cần chốt contract với web (`TASK-769`) về link phiếu bù · blocks: nghiệm thu P0 AC-08 (backorder `-BO` DRAFT + liên kết + tồn incoming) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Phiếu nhập PURCHASE_IN tại kho `QA4-W1` (`require_qc=true`) gồm dòng `QA4-SKU-LOT` expected 10 và dòng `QA4-SKU-NONE` expected 5. Nhận một phần 8/10 cho dòng LOT, 5/5 cho dòng NONE, chọn BACKORDER → phiếu sang `IN_QC` rồi sau QC `POSTED`, nhưng **không có phiếu bù** `<voucher_no>-BO` DRAFT; danh sách `?parent=true` trả 0; overview `receipts.backorder_draft=0`; bước 3 không có nút `#inventory-receipt-btn-open-backorder`; line không có `backorder_voucher_id`.

## 2. Kỳ vọng (Expected)

Theo AC-S13-004-08 / DES-API §5.1: `actual_qty < expected_qty` + `partial_action=BACKORDER` sinh phiếu con `PURCHASE_IN` DRAFT `voucher_no=<parent>-BO`, `parent_voucher_id=<parent>`, line `backorder_voucher_id` được set; phần thiếu điều chỉnh `incoming_qty`; phiếu bù hiện ở danh sách DRAFT/backorder và link mở được từ bước 3.

## 3. Thực tế (Actual)

OPS-1 s8: step 3 summary không có `#inventory-receipt-btn-open-backorder`; OPS-1 s9 cross-check API: `backorder={id:undefined,no:undefined,type:undefined,status:undefined,parent:undefined}`; `GET /api/v1/inventory/receipts?status=DRAFT&parent=true` total 0; receipt R1 `PN-882DCAC0` POSTED dòng LOT 8/10. Nhánh `lotQc` set `line.qcStatus=PENDING` và `continue` trước block BACKORDER → chỉ tạo backorder ở đường không QC.

## 4. Bước tái hiện

1. V4 mở `/receipts` → tạo PURCHASE_IN tại `QA4-W1` (`require_qc=true`): dòng 1 `QA4-SKU-LOT` expected 10, dòng 2 `QA4-SKU-NONE` expected 5 → submit `READY_TO_RECEIVE`.
2. Mở nhận hàng: LOT `actual_qty=8` (lot `QA4-LOT-01`), NONE `actual_qty=5`; Next → step 2 xác nhận chọn BACKORDER (`#inventory-receipt-btn-backorder`).
3. Phiếu sang `IN_QC`; sau khi QC pass 8/0 phiếu `POSTED`.
4. Kiểm bước 3: không có nút mở phiếu bù; gọi API `receipts?status=DRAFT&parent=true` → 0 items; kiểm `backorder_voucher_id` trên line → thiếu.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`ops/qa-ops-results.json`](../08_testing/evidence/rework4-2026-12-18/ops/qa-ops-results.json); (OPS-1 s8, s9 fail) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`ops-1-receive-desktop-form-partial-lot.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-receive-desktop-form-partial-lot.png) — OPS-1/desktop/1440×1000 — form nhận một phần dòng LOT 8/10
- [`ops-1-confirm-desktop-partial-backorder-choice.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-confirm-desktop-partial-backorder-choice.png) — OPS-1/desktop/1440×1000 — bước xác nhận chọn BACKORDER
- [`ops-1-posted-desktop-step3-posted-backorder-link.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-step3-posted-backorder-link.png) — OPS-1/desktop/1440×1000 — bước 3 POSTED không có link phiếu bù `-BO` (Fail)
- [`ops-1-posted-desktop-api-crosscheck-state.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-api-crosscheck-state.png) — OPS-1/desktop/1440×1000 — cross-check API: backorder rỗng, tồn LOT 8/NONE 5

![BUG-733 — OPS-1/desktop/1440×1000 — form nhận một phần dòng LOT 8/10](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-receive-desktop-form-partial-lot.png)

Hình — OPS-1/desktop/1440×1000 — form nhận một phần dòng LOT 8/10.

![BUG-733 — OPS-1/desktop/1440×1000 — bước xác nhận chọn BACKORDER](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-confirm-desktop-partial-backorder-choice.png)

Hình — OPS-1/desktop/1440×1000 — bước xác nhận chọn BACKORDER.

![BUG-733 — OPS-1/desktop/1440×1000 — bước 3 POSTED không có link phiếu bù `-BO` (Fail)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-step3-posted-backorder-link.png)

Hình — OPS-1/desktop/1440×1000 — bước 3 POSTED không có link phiếu bù `-BO` (Fail).

![BUG-733 — OPS-1/desktop/1440×1000 — cross-check API: backorder rỗng, tồn LOT 8/NONE 5](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-api-crosscheck-state.png)

Hình — OPS-1/desktop/1440×1000 — cross-check API: backorder rỗng, tồn LOT 8/NONE 5.

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (backend `TASK-768`, `ReceiptService.receive()` nhánh `lotQc`/BACKORDER); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Trong `ReceiptService.receive()`: không `continue` bỏ qua block tạo backorder ở nhánh QC; tạo phiếu con `-BO` DRAFT và set `backorder_voucher_id`/điều chỉnh incoming cho cả dòng QC-required; đảm bảo link trả về DTO/step 3.
- **Retest (QA, cùng TR canonical):** Chạy lại OPS-1 (receipt 2 dòng tại W1 require_qc=true, partial BACKORDER): thấy `PN-…-BO` DRAFT `parent_voucher_id`, `backorder_voucher_id` trên line, landing/overview `backorder_draft=1`, tồn incoming đúng; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-768` backend, chờ QA retest)

- **Nguyên nhân gốc:** trong `ReceiptService.receive()`, nhánh `lotQc = wh.requireQc && sku.trackingMode == LOT_EXPIRY` tạo lot `PENDING`, set `line.qcStatus = PENDING`, `v.status = IN_QC` rồi `continue;` — bỏ qua toàn bộ block sau (post + `adjustIncomingBooked` + `createBackorder`). Vì vậy dòng LOT cần QC nhận thiếu + `partial_action=BACKORDER` không sinh phiếu con `-BO`.
- **Cách sửa (tận gốc):** tách điều kiện tạo backorder thành helper `createBackorderIfPartial(...)` dùng chung cho cả nhánh QC và nhánh không QC; nhánh `lotQc` gọi helper sau khi gắn `line.lotId` và vẫn `continue` để giữ nguyên luồng QC (`IN_QC` → `POST /qc` → `POSTED`, chưa post tồn/không trừ incoming tại receive). `createBackorder` giữ nguyên: phiếu con `PURCHASE_IN` DRAFT `voucher_no=<parent>-BO`, `parent_voucher_id=<parent>`, dòng con `qty/base_qty/expected_qty = phần thiếu`, `source.backorderVoucherId = back.id`, `adjustIncoming(+missing)`. Khi QC pass `expectedQty` trừ đúng phần incoming đã đặt ở create nên incoming cuối = phần thiếu của phiếu bù (ví dụ expected 10, actual 8 → trước QC incoming 12, sau QC pass 8 → incoming 2, on-hand 8). Chỉ 1 phiếu bù/phiếu gốc theo đếm hiện có.
- **File sửa:** `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/ReceiptService.java` (`receive()` + helper `createBackorderIfPartial`); test `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryReceiptRework4Test.java` (thêm `partialBackorderOnQcLotLineCreatesChildAndBooksIncoming`).
- **Test phủ:** kho `require_qc=true`; phiếu 2 dòng LOT expected 10 + NONE expected 5; receive LOT 8 + NONE 5 + `BACKORDER` → `IN_QC`; phiếu con `-BO` DRAFT `parent_voucher_id` set, `voucher_no=<parent>-BO`, line LOT `backorder_voucher_id` set (line NONE null), dòng con `REC-QC-BO-LOT` expected 2; `GET /receipts?parent=true&status=DRAFT` trả đúng phiếu con; trước QC tồn LOT on-hand 0/incoming 12; QC pass 8 → `POSTED`, on-hand 8/incoming 2; phiếu con vẫn DRAFT + link giữ; **regression dòng non-QC** (SKU NONE tại cùng kho `require_qc=true`, expected 10 actual 6 `BACKORDER`) → `POSTED`, vẫn sinh phiếu con `-BO` DRAFT, on-hand 6/incoming 4.
- **Lệnh/bằng chứng thật (2026-12-18, PostgreSQL `openerp_test_s13_r4` + Redis thật):** `mvn -f plugins/pom.xml -pl inventory test` → **EXIT 0, 39 tests, 0 failures, 0 errors, 0 skipped** (`.tmp/s13-rework4-fix1-be-test.log`); `mvn -f plugins/pom.xml -pl inventory -am -DskipTests package` EXIT 0 (`.tmp/s13-rework4-fix1-be-plugin-build.log`); `mvn -f src/backend/pom.xml -DskipTests package` EXIT 0 (`.tmp/s13-rework4-fix1-be-backend-build.log`); rebuild/restart chỉ `openerp-backend` + health/HTTP smoke ghi tại [00_HANDOFF-S13-REWORK4-FIX1-BE.md](./00_HANDOFF-S13-REWORK4-FIX1-BE.md) 0.1.
- **Giới hạn/chưa kiểm chứng:** chưa retest UI/browser (thuộc QA `TASK-770`) và chưa sửa phía web (thuộc `TASK-769`, không sửa trong gói BE). Không migration/DDL (`V12.12.0` giữ nguyên), không đổi API/DTO/`ResponseKey`, không thêm quyền, không chạm `openerp`/postgres/redis/volume, không commit/push.
- **Owner backend:** `sdlc-developer`; **trạng thái:** `Fixed — chờ QA retest` (không tự Done/Verified).


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-733` — **Pass** (6/6 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (High) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates PURCHASE_IN at QA4-W1 (require_qc=true): QA4-SKU-LOT x10 + QA4-SKU-NONE x5 -> save & submit | Drawer opens READY_TO_RECEIVE with 2 line rows; voucher_type PURCHASE_IN | id=9ff39939-f31d-4c6d-9be8-d67f57647a7d; voucher_no=PN-9FF39939; status=READY_TO_RECEIVE; type=PURCHASE_IN; lineRows=2; lotLine=59ed4c8f-5550-473e-893c-31bd32c8120c noneLine=3273b751-d678-4962-be7c-c10bc09c5135 | **Pass** |
| s2 | desktop/UI+API | Receive LOT actual 8/10 (lot RT1-B733-LOT expiry 30/06/2027) + NONE 5/5 -> Next -> #inventory-receipt-btn-backorder | Step 2 missing line + BACKORDER choice; receive -> IN_QC; child PURCHASE_IN DRAFT voucher_no <parent>-BO with parent_voucher_id, line LOT backorder_voucher_id set (NONE null), child qty=2; i… | statusAfterReceive=IN_QC; missing=["inventory-receipt-missing-line-59ed4c8f-5550-473e-893c-31bd32c8120c :: QA4-SKU-LOT Hàng QA4 theo lô/HSD: Số lượng dự kiến 10 / Thực nhận 8"]; backorder={id:fcb320c4-d616-4e49-bd5d-aca5779148fe,no:PN-9FF39939-BO,type:PURCHASE… | **Pass** |
| s3 | desktop/UI+API | QC pass=8 -> confirm -> POSTED; check step 3 backorder link + open child; incoming/on-hand API | QC POST /qc 200; voucher POSTED (LOT line PASS); on-hand LOT=8, incoming LOT=2; #inventory-receipt-btn-open-backorder present and opens child -BO DRAFT drawer | qcPosts=1; status=POSTED; lotOnHand=8; lotIncoming=2; backorderBtn=true; childOpened=true url=/settings/apps/inventory/receipts?drawer=receipt&id=fcb320c4-d616-4e49-bd5d-aca5779148fe&step=1 | **Pass** |
| s4 | desktop/UI | Runtime metrics BUG-733 desktop | 0 app console.error; 0 overflow; 0 dup ids; 0 raw key/UUID/ISO | appConsoleErrors=0; pageErrors=0; overflowMax=0; dupIds=[]; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s5 | mobile/UI | V4 mobile opens POSTED receipt step 3; open -BO child link | Backorder link present, opens child drawer; 0 overflow; touch plugin-owned >=40; 0 app console.error | backorderBtn=true; childOpened=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s6 | desktop/API | Regression non-QC line at W1 (require_qc=true): NONE expected 4 actual 3 BACKORDER via API | Voucher POSTED directly; child PURCHASE_IN DRAFT -BO with parent; NONE on_hand +3; incoming +1 for child | receiveStatus=200; voucherStatus=POSTED; backorder={id:d1f53357-76f3-48dd-82fd-aa7b3f43aa7f,no:PN-34890D48-BO,status:DRAFT,parent:34890d48-2e18-4e58-85ed-9156a606a595}; noneOnHand 47->50 | **Pass** |

![BUG-733 — QA retest FIX1 Desktop 1440×1000 — bug-733-01-create-filled-2-lines-w1.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-733-01-create-filled-2-lines-w1.png)

Hình — BUG-733 QA retest FIX1: `retest1/desktop/bug-733-01-create-filled-2-lines-w1.png` (Desktop 1440×1000).

![BUG-733 — QA retest FIX1 Desktop 1440×1000 — bug-733-01-posted-mobile-step3-backorder-link.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-733-01-posted-mobile-step3-backorder-link.png)

Hình — BUG-733 QA retest FIX1: `retest1/mobile/bug-733-01-posted-mobile-step3-backorder-link.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-768` backend sửa `ReceiptService.receive()` nhánh `lotQc` + helper `createBackorderIfPartial`; test mới `partialBackorderOnQcLotLineCreatesChildAndBooksIncoming`; `mvn -f plugins/pom.xml -pl inventory test` 39/0/0/0 trên `openerp_test_s13_r4` + Redis thật; chờ `TASK-769` web + `TASK-770` QA retest (`TR-S13-001` 6.0) |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-733` Pass (6/6 bước); High có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
