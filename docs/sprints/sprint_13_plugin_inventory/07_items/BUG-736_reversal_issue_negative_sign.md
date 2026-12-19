# [BUG-736] Đảo chứng từ xuất kho POSTED áp dụng delta âm lần nữa (tồn 4 → 0 thay vì 8); dòng phiếu đảo có qty/baseQty âm

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-736 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (backend `TASK-768`, `ReversalService.reverse()` cho voucher outbound) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-13, AC-S13-004-04 · R4-F09 — Đảo chứng từ + SoD (OPS-5 s2) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-768` · blocks: nghiệm thu P0 AC-13 (đảo phiếu khôi phục tồn/ledger cho phiếu xuất) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

V3 (có `voucher:approve`, ≠ creator V4) đảo phiếu xuất `PX-9AF4FCBB` (issue I1 DELIVERY_OUT LOT 4, tồn trước 8→4). Sau khi đảo, phiếu I1 thành `REVERSED`, phiếu `REV-E…` POSTED, nhưng tồn kho LOT tại W1 lại giảm tiếp 4 → 0 (kỳ vọng 8) và stock-card ghi `ISSUE -4` rồi `REVERSAL -4` thay vì `REVERSAL +4`.

## 2. Kỳ vọng (Expected)

Đảo phiếu xuất ghi bút toán ngược dấu (+4), khôi phục tồn LOT 4 → 8; ledger có `ISSUE -4` rồi `REVERSAL +4`; phiếu gốc `REVERSED`, phiếu đảo `POSTED` liên kết hai chiều; nếu tồn còn lại nhỏ hơn qty thì chặn/không âm lịch sử (`ERR_REVERSAL_WOULD_NEGATIVE`).

## 3. Thực tế (Actual)

OPS-5 s2: `result=REVERSED`, `i1Status=REVERSED`, `balanceBefore=4`, `balanceAfter=0` (expected 8), `stockCard=[{"t":"RECEIPT","d":8,"b":8},{"t":"ISSUE","d":-4,"b":4},{"t":"REVERSAL","d":-4,"b":0}]`. Trong `ReversalService.reverse()`: `l.baseQty = source.baseQty.negate()` rồi post `l.baseQty`; với issue, `source.baseQty` là +qty còn posting gốc dùng `actualQty.negate()`, nên đảo bị âm lần nữa. Đảo phiếu nhập R2 (`REV-E1A2A3E7`) lại đúng (W2 NONE 7→3, LOT 2→0) — lỗi riêng chiều xuất.

## 4. Bước tái hiện

1. V4 tạo + post phiếu xuất `DELIVERY_OUT` từ W1 cho `QA4-SKU-LOT` qty 4 → tồn W1 LOT 8 → 4. Ghi nhận `PX-9AF4FCBB`.
2. V3 (khác creator, có `voucher:approve`) mở phiếu POSTED → nút Đảo chứng từ (`#inventory-issue-action-reverse`) → nhập lý do → confirm → submit.
3. Quan sát trạng thái và tồn: I1 `REVERSED`, phiếu đảo POSTED, nhưng tồn W1 LOT = 0 thay vì 8; stock-card hiển thị `REVERSAL -4`.
4. So sánh đảo phiếu nhập R2 (đúng) để khoanh vùng lỗi chiều phiếu xuất.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`ops/qa-ops-results.json`](../08_testing/evidence/rework4-2026-12-18/ops/qa-ops-results.json); (OPS-5 s2 fail; s3 receipt reversal pass) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`ops-5-issue-reverse-desktop-drawer-opened.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-drawer-opened.png) — OPS-5/desktop/1440×1000 — mở drawer đảo phiếu xuất I1
- [`ops-5-issue-reverse-desktop-missing-reason-error.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-missing-reason-error.png) — OPS-5/desktop/1440×1000 — validation thiếu lý do inline (đúng)
- [`ops-5-issue-reverse-desktop-confirm-block.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-confirm-block.png) — OPS-5/desktop/1440×1000 — khối xác nhận đảo phiếu xuất
- [`ops-5-issue-reverse-desktop-after-submit.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-after-submit.png) — OPS-5/desktop/1440×1000 — sau submit: tồn LOT 4→0 (sai); stock-card ISSUE -4 + REVERSAL -4 (Fail s2)

![BUG-736 — OPS-5/desktop/1440×1000 — mở drawer đảo phiếu xuất I1](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-drawer-opened.png)

Hình — OPS-5/desktop/1440×1000 — mở drawer đảo phiếu xuất I1.

![BUG-736 — OPS-5/desktop/1440×1000 — validation thiếu lý do inline (đúng)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-missing-reason-error.png)

Hình — OPS-5/desktop/1440×1000 — validation thiếu lý do inline (đúng).

![BUG-736 — OPS-5/desktop/1440×1000 — khối xác nhận đảo phiếu xuất](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-confirm-block.png)

Hình — OPS-5/desktop/1440×1000 — khối xác nhận đảo phiếu xuất.

![BUG-736 — OPS-5/desktop/1440×1000 — sau submit: tồn LOT 4→0 (sai); stock-card ISSUE -4 + REVERSAL -4 (Fail s2)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-after-submit.png)

Hình — OPS-5/desktop/1440×1000 — sau submit: tồn LOT 4→0 (sai); stock-card ISSUE -4 + REVERSAL -4 (Fail s2).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (backend `TASK-768`, `ReversalService.reverse()` cho voucher outbound); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Sửa dấu cho chiều outbound trong `ReversalService.reverse()`: dòng đảo của issue phải post `+qty` (đối xứng với `actualQty.negate()` khi xuất) và giữ kiểm tra `ERR_REVERSAL_WOULD_NEGATIVE`/lịch sử âm; bổ sung test backend cho reversal issue.
- **Retest (QA, cùng TR canonical):** Chạy lại OPS-5 s2 (đảo phiếu xuất) + regression đảo phiếu nhập: tồn LOT khôi phục 8, stock-card `REVERSAL +4`, trạng thái liên kết đúng; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-768` backend, chờ QA retest)

- **Nguyên nhân gốc:** `ReversalService.reverse()` luôn đảo dấu từ `line.baseQty` (luôn dương) bằng `l.baseQty = source.baseQty.negate()` rồi post `l.baseQty`; với phiếu xuất, bút toán gốc là `-qty` (`IssueService.post` dùng `actualQty.negate()`), nên đảo lại post `-qty` lần nữa → tồn 4 → 0 thay vì 8, ledger `REVERSAL -4`. Ngoài ra đoạn kiểm âm lịch sử chỉ đọc ledger của chính phiếu gốc sau `original.postingAt` nên thực tế không bao giờ chặn (`ERR_REVERSAL_WOULD_NEGATIVE` không phát sinh).
- **Cách sửa (tận gốc):**
  1. Xác định chiều phiếu gốc bằng tập loại xuất `OUTBOUND_VOUCHER_TYPES = {DELIVERY_OUT, INTERNAL_ISSUE, SUPPLIER_RETURN, DISPOSAL_OUT, OTHER_OUT, STOCKTAKE_LOSS, TRANSFER_OUT}`; phiếu nhập/`STOCKTAKE_GAIN` giữ chiều âm.
  2. Với mỗi dòng gốc, đọc đúng các `stock_ledger_entries` do dòng đó tạo (`ledgerForVoucherLine(tenant, voucherId, lineId)`) và đảo **chính xác** từng entry: delta đảo = `-entry.qtyDelta` (phiếu xuất → `+qty`, phiếu nhập → `-qty`), post vào đúng `warehouse_id/bin_id/sku_id/lot_id/serial_id` của entry, `unit_cost = entry.unitCost` (fallback `source.unitCost`), `movement_type=REVERSAL`, `voucher_type=REVERSAL`, `reference_type=REVERSAL`, `reference_code=original.voucherNo`, `reference_id=original.id`, `reversal_of_id=source.id`; idempotency giữ `reversal:<lineId>` cho 1 entry/dòng, thêm hậu tố `:<n>` khi dòng có nhiều entry (transfer 2 chân). Cách này cũng đảo đúng phiếu nhập một phần/QC (chỉ đảo phần thực đã post) và transfer.
  3. Dòng phiếu đảo phản ánh chiều: phiếu xuất → `qty`/`base_qty` dương (`+4`), phiếu nhập → âm (`-5`).
  4. **Check `ERR_REVERSAL_WOULD_NEGATIVE` đúng nghĩa:** `InventoryPostingService.checkReversalWouldNotNegative(...)` dựng lại running balance theo thời gian cho đúng khóa `(warehouse, bin, sku, lot)` từ toàn bộ ledger (sắp `posting_at, id`), chèn delta đảo tại `postingAt` rồi kiểm mọi thời điểm từ `postingAt` trở đi; nếu âm → `422 ERR_REVERSAL_WOULD_NEGATIVE` params `voucher_id`, `posting_at`, `first_negative_at`, ném trước khi tạo phiếu đảo/persist bất kỳ thứ gì. Delta dương (đảo phiếu xuất) không thể gây âm nên bỏ qua kiểm.
- **File sửa:** `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/ReversalService.java`, `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryPostingService.java` (thêm `ledgerForVoucherLine`, `checkReversalWouldNotNegative`); test `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryReversalPeriodRework4Test.java` (thêm `reverseOutboundIssuePostsPositiveEntryAndRestoresStock`, `reverseInboundReceiptNegatesLedgerAndBlocksNegativeHistory`).
- **Test phủ:** phiếu nhập 8 tại kho thường (LOT) → xuất 4 `DELIVERY_OUT` → tồn 4 → V3 khác creator đảo phiếu xuất: 200 `INV_VOUCHER_REVERSED`, phiếu gốc `REVERSED` + `reversal_voucher_id`, phiếu đảo `REVERSAL/POSTED/reversal_of_id`, tồn khôi phục **8/8**, stock-card `[RECEIPT +8, ISSUE -4, REVERSAL +4]` với `on_hand_qty=8`, dòng phiếu đảo `qty=4`, `base_qty=4` (dương). **Regression đảo phiếu nhập:** nhập 5 → đảo → tồn 0, ledger `REVERSAL -5`, dòng đảo `base_qty=-5`. **Check chặn âm lịch sử:** nhập 5 → xuất 3 (tồn 2) → đảo phiếu nhập → **422 `ERR_REVERSAL_WOULD_NEGATIVE`** params `voucher_id`, `posting_at`, `first_negative_at`; phiếu nhập giữ `POSTED`, tồn giữ 2, stock-card không thêm entry đảo.
- **Lệnh/bằng chứng thật (2026-12-18, PostgreSQL `openerp_test_s13_r4` + Redis thật):** `mvn -f plugins/pom.xml -pl inventory test` → **EXIT 0, 39 tests, 0 failures, 0 errors, 0 skipped** (`.tmp/s13-rework4-fix1-be-test.log`; 2 test đảo cũ vẫn Pass); build plugin/backend EXIT 0 (`.tmp/s13-rework4-fix1-be-plugin-build.log`, `.tmp/s13-rework4-fix1-be-backend-build.log`); container/health tại [00_HANDOFF-S13-REWORK4-FIX1-BE.md](./00_HANDOFF-S13-REWORK4-FIX1-BE.md) 0.1.
- **Giới hạn/chưa kiểm chứng:** chưa retest UI/browser (QA `TASK-770`); không có test riêng cho đảo phiếu transfer (logic ledger-based hỗ trợ 2 chân nhưng chưa có test chuyên biệt); không migration/DDL (`V12.12.0`), không đổi API/DTO, không chạm `openerp`/postgres/redis/volume, không commit/push.
- **Owner backend:** `sdlc-developer`; **trạng thái:** `Fixed — chờ QA retest` (không tự Done/Verified).


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-736` — **Pass** (6/6 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (High) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates DELIVERY_OUT at W2 (QA4-SKU-LOT x4) via UI -> pick 4 -> post; creator V4 cannot reverse (no voucher:approve) | DRAFT -> READY_TO_DISPATCH -> POSTED; lot RT1-B736-LOT on_hand 6 -> 2; no reverse button for V4 | issue=PX-6ECBB0FA id=6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4; picked=READY_TO_DISPATCH; posted=POSTED; lotOnHand 6 -> 2; v4ReverseBtn=false | **Pass** |
| s2 | desktop/UI+API | V3 (≠creator V4) opens POSTED issue I -> #inventory-issue-action-reverse -> missing reason (inline) -> reason -> confirm -> submit | Missing reason inline + no POST; confirm shows dd/MM/yyyy (BUG-742) and no raw ISO; payload posting_at is ISO instant; issue REVERSED; reversal voucher POSTED REVERSAL reversal_of_id=I; lot … | revBtn=true; reasonError="Thông tin bắt buộc chưa đủ"; confirmDDMM=true confirmRawISO=false; payloadPostingAt="2026-12-18T23:59:59.999Z"; issueStatus=REVERSED; reversal={id:12c53392-ca9d-4f54-8f12-650fa0fa1793,no:REV-12C53392,type:REVERSAL,status:POSTED,revers… | **Pass** |
| s3 | desktop/UI+API | Regression: V3 reverses POSTED receipt B at W2 (LOT 5) via UI | Confirm dd/MM/yyyy; receipt REVERSED; reversal POSTED REVERSAL; on_hand 5 -> 0; stock-card REVERSAL -5; reversal line base_qty negative | reverseBtn=true; confirmDDMM=true confirmRawISO=false; status=REVERSED; reversal={no:REV-C06CD8E9,type:REVERSAL,status:POSTED,reversalOf:16dd9ce3-0092-4873-9afa-934b9e658b0c}; revLine=[{"qty":-5,"base":-5}]; onHand 5->0; revEntries=[{"t":"REVERSAL","d":-5,"aft… | **Pass** |
| s4 | desktop/API | History-negative guard: receipt C 5 -> issue 3 (POSTED, lot balance 2) -> V3 POST /vouchers/{receiptC}/reverse | 422 ERR_REVERSAL_WOULD_NEGATIVE with params voucher_id, posting_at, first_negative_at; receipt stays POSTED; lot balance stays 2; no reversal entry stock-card | pick=200 post=200; lotOnHandAfterIssue=2; reverseStatus=422; code=ERR_REVERSAL_WOULD_NEGATIVE; params={"voucher_id":"438dfa7e-bf2e-4418-8c98-3561ace44855","posting_at":"2026-12-18T16:51:35.866Z","first_negative_at":"2026-12-18T16:51:35.866Z"}; receiptStatusAft… | **Pass** |
| s5 | desktop/UI | Runtime metrics BUG-736 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID; ISO dates only in confirm? none in visible text | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[] | **Pass** |
| s6 | mobile/UI | V3 mobile opens reversed issue detail (open-reversal link) and reverse drawer layout (no submit) | Reversed issue detail renders with open-reversal link; reverse drawer layout renders reason input; 0 overflow; touch plugin-owned >=40; 0 app console.error | openReversalLink=true; reasonInput=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-736 — QA retest FIX1 Desktop 1440×1000 — bug-736-01-issue-create-delivery-out-w2-lot-4.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-736-01-issue-create-delivery-out-w2-lot-4.png)

Hình — BUG-736 QA retest FIX1: `retest1/desktop/bug-736-01-issue-create-delivery-out-w2-lot-4.png` (Desktop 1440×1000).

![BUG-736 — QA retest FIX1 Desktop 1440×1000 — bug-736-02-reverse-mobile-reverse-drawer-layout.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-736-02-reverse-mobile-reverse-drawer-layout.png)

Hình — BUG-736 QA retest FIX1: `retest1/mobile/bug-736-02-reverse-mobile-reverse-drawer-layout.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-768` sửa `ReversalService.reverse()` theo chiều voucher + đảo đúng ledger entry; `InventoryPostingService.checkReversalWouldNotNegative`; test `reverseOutboundIssuePostsPositiveEntryAndRestoresStock` + `reverseInboundReceiptNegatesLedgerAndBlocksNegativeHistory`; 39/0/0/0 trên PG/Redis thật; chờ QA `TASK-770` retest (`TR-S13-001` 6.0) |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-736` Pass (6/6 bước); High có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
