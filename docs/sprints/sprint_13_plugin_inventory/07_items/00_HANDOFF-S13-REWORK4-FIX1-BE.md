# [HANDOFF-S13-REWORK4-FIX1-BE] Developer — Gói 1 backend fix round 1 Rework 4 Sprint 13 (`TASK-768`: `BUG-733`, `BUG-734` phần backend, `BUG-736`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | `HANDOFF-S13-REWORK4-FIX1-BE` / Sprint 13 — Rework 4 fix round 1 (2026-12-18) — gói 1 backend `TASK-768` / **0.1** |
| Trạng thái tài liệu / handoff | Draft (Developer lập) / **In Review — bàn giao PM + chờ gói 2 web `TASK-769` + QA retest `TASK-770`** — KHÔNG phải QA Pass/Done/Verified/Approved |
| Người giao / nhận | `sdlc-developer` (`TASK-768`) / `sdlc-pm` (gate, điều phối) + `sdlc-developer` (`TASK-769`, gói 2 web bám contract §3) + `sdlc-qa` (`TASK-770` retest sau khi đủ hai handoff BE/WEB) |
| Input đã đọc (bản hiện hành) | [00_HANDOFF-S13-REWORK4-FIX1.md](./00_HANDOFF-S13-REWORK4-FIX1.md) 0.1 **Issued** · [READ-S13-001](../00_READING_GUIDE.md) **2.0 §10.10** · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **5.0 §12** (nhất là §12.1–§12.3, §12.5–§12.7) · [BUG-733](./BUG-733_receipt_backorder_missing_for_qc_lot_line.md) · [BUG-734](./BUG-734_qc_confirm_extra_non_qc_line_409.md) · [BUG-736](./BUG-736_reversal_issue_negative_sign.md) · [TASK-768](./TASK-768_dev_backend_rework4.md) 0.5 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 · [ADR-S13-005](../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · `AGENTS.md` + `.agents/rules/{core_sdlc,agent_developer,agent_collaboration,documentation_standards,api_standards,ui_ux_standards}.md` |
| Baseline trước thi công | Branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 **chưa commit**; 4 container healthy lúc nhận (PM đã `docker start` sau khi Exited): `openerp-postgres-primary` id `32cec72a0ad17d1371b0d4dbda0c73f55aead487745a599c3aa3dc00fd983019`, `openerp-redis` id `16dfcf31d94a75c94ce659eaad815bdb59d62c642e444d2bfe4140a87a91996f`, `openerp-web` id `ef5c6fb68463990d4e73e55f2db9356e644d4c5db6c1a5f86719073ac60facc0`, `openerp-backend` id `ebf26258c3c0dcdff0a2b0cf7bf074b7d645c34f26801de59be7b362db184938`, image `sha256:56e2b8030caed9ac031fba9197d02352a8b0b1a88bf208dad714f0c58b2fea48`; `/q/health/ready` 200, overview không token 401, web `/` 200; tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (79 migration) |
| Write scope đã dùng | `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/**` (chỉ sửa 3 service), `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/**` (chỉ sửa 2 test class); cập nhật `TASK-768`, `BUG-733`, `BUG-734`, `BUG-736`, tạo `00_HANDOFF-S13-REWORK4-FIX1-BE.md` |
| Xác nhận bất biến | Không `git commit`/`git push`; không sửa `src/backend/**`, `src/frontend/shared/**`, module khác, `.agents/**`, BA/CONF/design/guide/reading guide/`TR`/`TP`/`docs/project_management/**`, `plugins/inventory/web/**`, `plugin.json`, `plugins/inventory/pom.xml`, i18n, entity/migration/DDL; **không reset/xoá/restart** `openerp-postgres-primary`, `openerp-redis`, `openerp-web`, DB `openerp`, volume; chỉ rebuild/restart app container `openerp-backend` |

## 1. Tóm tắt kết quả gói 1 backend

- Sửa **tận gốc 3 bug backend** theo `HANDOFF-S13-REWORK4-FIX1` 0.1 §2.1: `BUG-733` (partial BACKORDER dòng lô cần QC), `BUG-734` phần backend (state machine `IN_QC` nhiều dòng/mixed + từ chối dòng non-QC có kiểm soát), `BUG-736` (đảo phiếu xuất dấu dương + đảo đúng ledger entry + check `ERR_REVERSAL_WOULD_NEGATIVE` đúng nghĩa).
- Bổ sung **4 test backend** (2 ở `InventoryReceiptRework4Test`, 2 ở `InventoryReversalPeriodRework4Test`) phủ đúng 3 bug + regression phiếu nhập/non-QC/đơn dòng; chạy thật trên PostgreSQL `openerp_test_s13_r4` + Redis thật: **39 tests / 0 failures / 0 errors / 0 skipped, EXIT 0**.
- Build plugin + backend EXIT 0; rebuild/restart **chỉ** `openerp-backend` (image/container mới), health ready 200, overview không token 401; `openerp-postgres-primary`/`openerp-redis`/`openerp-web` giữ nguyên container id không chạm.
- Không migration/DDL mới (`V12.12.0`, 79 file), không đổi route/DTO/`ResponseKey`/quyền (`@RequirePermission` giữ nguyên, 0 `inventory:stock:write`), không đổi i18n (4 file plugin + mirror public vẫn 996 key parity), không `.spec.ts`.
- Trạng thái bug: `BUG-733`, `BUG-734`, `BUG-736` → **`Fixed — chờ QA retest`** (không Done/Verified); `BUG-734` ghi rõ phần backend Fixed, phần web còn chờ `TASK-769`.

## 2. File đã sửa / tạo (gói này so với baseline working tree Rework 4)

| Loại | Đường dẫn (repo-relative) | Thay đổi |
| :--- | :--- | :--- |
| Main sửa | `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/ReceiptService.java` | `receive()` nhánh `lotQc` tạo backorder + helper `createBackorderIfPartial(...)` dùng chung; `qc()` guard `PENDING` + chỉ chuyển `POSTED` khi `lines.count(qcStatus=PENDING)==0` + audit POST đúng 1 lần |
| Main sửa | `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/ReversalService.java` | `OUTBOUND_VOUCHER_TYPES`; `reverse()` đảo theo ledger entry gốc của từng dòng (`-entry.qtyDelta`, đúng warehouse/bin/sku/lot/unit_cost), dòng phiếu đảo dương cho phiếu xuất/âm cho phiếu nhập, check âm lịch sử trước khi persist |
| Main sửa | `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryPostingService.java` | Thêm `ledgerForVoucherLine(...)` và `checkReversalWouldNotNegative(...)` + helper `reversalWouldNegative(...)` |
| Test sửa | `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryReceiptRework4Test.java` | Thêm `partialBackorderOnQcLotLineCreatesChildAndBooksIncoming`, `multiLineQcStateMachineRejectsNonQcLineAndPostsEachLineOnce`, helper `sumField`; giữ nguyên 4 test cũ |
| Test sửa | `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryReversalPeriodRework4Test.java` | Thêm `reverseOutboundIssuePostsPositiveEntryAndRestoresStock`, `reverseInboundReceiptNegatesLedgerAndBlocksNegativeHistory`; giữ nguyên 2 test cũ |
| Docs | `docs/sprints/sprint_13_plugin_inventory/07_items/TASK-768_dev_backend_rework4.md`, `BUG-733_receipt_backorder_missing_for_qc_lot_line.md`, `BUG-734_qc_confirm_extra_non_qc_line_409.md`, `BUG-736_reversal_issue_negative_sign.md`, `00_HANDOFF-S13-REWORK4-FIX1-BE.md` (file này) | Cập nhật trạng thái/version (TASK-768 0.6; bug 0.2), mục Triển khai Developer, handoff |

Không tạo file mới nào trong `plugins/inventory/src/**`; không sửa `pom.xml`, i18n, entity, migration, `plugin.json`, web/Core/shared.

## 3. Bản sửa tận gốc & **contract QC cuối cùng** (cho `TASK-769` web bám theo)

### 3.1. `BUG-733` — partial BACKORDER dòng lô cần QC (`ReceiptService.receive()`)

- **Nguyên nhân gốc:** `boolean lotQc = wh.requireQc && sku.trackingMode == LOT_EXPIRY` → nhánh tạo lot `PENDING`, set `line.qcStatus = "PENDING"`, `v.status = IN_QC`, rồi **`continue;`** trước block `adjustIncomingBooked` + `createBackorder` → dòng LOT cần QC nhận thiếu + `partial_action=BACKORDER` không sinh phiếu con `-BO`, `parent_voucher_id`/`backorder_voucher_id` null, incoming sai.
- **Sửa:** tách `createBackorderIfPartial(tenantId, actorId, v, line, actual, partialAction, wh)` (điều kiện `expectedQty != null && actual < expectedQty && "BACKORDER"`) và gọi ở **cả nhánh QC và nhánh không QC**. Nhánh QC gắn `line.lotId = lot.id` trước rồi `createBackorderIfPartial(...)` rồi `continue;` → **giữ nguyên luồng QC** (`IN_QC` → `POST /qc` → `POSTED`, chưa post tồn/không trừ incoming tại receive). `createBackorder` giữ nguyên: 1 phiếu con `PURCHASE_IN` DRAFT `voucher_no=<parent>-BO`, `parent_voucher_id=<parent>`, dòng con `qty/base_qty/expected_qty=missing`, `source.backorderVoucherId=back.id`, `adjustIncoming(+missing)`; đếm-block 1 phiếu bù/phiếu gốc giữ như hiện hành.
- **Cân đối incoming (test xác nhận):** phiếu nhập LOT expected 10 tạo incoming +10; receive actual 8 + BACKORDER tạo phiếu bù +2 → incoming 12 trước QC; QC pass 8 trừ incoming theo expected 10 → incoming 2, on-hand 8. Dòng non-QC NONE expected 5 actual 5 → on-hand 5, incoming 0.

### 3.2. `BUG-734` (phần backend) — state machine `IN_QC` nhiều dòng/mixed

- **Nguyên nhân gốc:** `ReceiptService.qc()` (a) không kiểm `line.qcStatus` → dòng không QC (`qc_status=null`) hoặc dòng đã QC vẫn được xử lý; (b) set `v.status = POSTED` ngay lần QC đầu → dòng `PENDING` kế tiếp/phiếu hỗn hợp nhận `409 ERR_VOUCHER_INVALID_STATE`.
- **Sửa:** guard `line.qcStatus == "PENDING"` trước mọi validation/post; sau khi cập nhật `line.qcStatus = inspection.result` → `lines.flush()` + `lines.count("tenantId=?1 and voucherId=?2 and qcStatus=?3", ..., "PENDING")`; chỉ khi `remainingPending == 0` mới chuyển `v.status = POSTED`, set `postedAt`/`postedBy = actorId` và ghi audit `VOUCHER/POST` (đúng 1 event POST/phiếu). Mỗi dòng `PENDING` post qty/incoming/serials đúng 1 lần; lặp lại bị chặn bởi guard `PENDING` (+ idempotency `qc-pass:<lineId>`).

**CONTRACT CUỐI CÙNG cho web (`TASK-769`) — `POST /api/v1/inventory/receipts/{id}/qc` (`inventory:voucher:post`):**

| Tình huống | HTTP / `code` | `params` / hành vi |
| :--- | :--- | :--- |
| Phiếu không phải `IN_QC` (kể cả đã `POSTED`) | `409 ERR_VOUCHER_INVALID_STATE` | `voucher_id`, `current_status`; không đổi dữ liệu |
| Thiếu `line_id` | `400 INV_VALIDATION_REQUIRED` field `line_id` | giữ nguyên |
| `line_id` không thuộc phiếu/không tồn tại tenant | `404 INV_VOUCHER_LINE_NOT_FOUND` | `line_id`; giữ nguyên |
| **Mới:** dòng không phải `PENDING` — dòng không QC (`qc_status=null`/vắng key) hoặc đã có kết quả (`PASS`/`PARTIAL`/`FAIL`) | **`409 ERR_VOUCHER_INVALID_STATE`** | `voucher_id`, `current_status` (trạng thái phiếu, thường `IN_QC`), `line_id`, `qc_status` (`""` nếu null); **không** ghi `QcInspection`, không post, không đổi phiếu/dòng; phiếu giữ nguyên |
| Dòng `PENDING` hợp lệ, còn dòng `PENDING` khác | `200 INV_QC_RECORDED` | `data.status = "IN_QC"`; dòng vừa QC có `qc_status` = `PASS`/`PARTIAL`/`FAIL`; lot `PASS`/`FAIL`; tồn/incoming/serial của dòng post đúng 1 lần; **chưa** audit `POST`, chưa set `postedAt`/`postedBy` |
| Dòng `PENDING` cuối cùng | `200 INV_QC_RECORDED` | `data.status = "POSTED"`; set `postedAt`/`postedBy = actorId`; audit `VOUCHER/POST` đúng 1 lần cho phiếu |
| Gọi lại `/qc` trên dòng đã QC (phiếu còn `IN_QC`) | `409 ERR_VOUCHER_INVALID_STATE` | `line_id`, `qc_status` = kết quả cũ; không double-post |
| `pass_qty + fail_qty != line.actualQty` | `422 INV_QC_SUM_MISMATCH` | `pass_qty`, `fail_qty`, `inspected_qty` (giữ nguyên) |
| Serial fail>0 / pass âm / fail âm | `400 INV_VALIDATION_REQUIRED` field `pass_qty`/`fail_qty` (giữ nguyên) | |

**Yêu cầu web `TASK-769`:** `qcPendingLines()` **chỉ** lọc `qc_status === "PENDING"` (không coi `null`/`""` là pending); confirm loop chỉ gửi `/qc` cho dòng `PENDING` còn lại; sau mỗi response đọc `data.status` và dừng khi `POSTED` (hoặc reload detail/lines); nếu gặp `409 ERR_VOUCHER_INVALID_STATE` có `params.line_id`/`params.qc_status` thì coi dòng không còn chờ QC → reload, không retry, không toast lỗi/`console.error`; với phiếu hỗn hợp (LOT `PENDING` + NONE `qc_status=null`) không bao giờ gửi `/qc` cho dòng NONE.

### 3.3. `BUG-736` — đảo phiếu xuất dấu âm + check âm lịch sử (`ReversalService.reverse()`)

- **Nguyên nhân gốc:** luôn `l.baseQty = source.baseQty.negate()` rồi post `l.baseQty`; phiếu xuất có bút toán gốc `-qty` (`IssueService.post`) nên đảo post `-qty` lần nữa (tồn 4 → 0, ledger `REVERSAL -4`). Đoạn check âm lịch sử chỉ đọc ledger cùng `voucherId` sau `original.postingAt` nên không bao giờ phát hiện.
- **Sửa:**
  1. Phân loại chiều bằng `OUTBOUND_VOUCHER_TYPES = {DELIVERY_OUT, INTERNAL_ISSUE, SUPPLIER_RETURN, DISPOSAL_OUT, OTHER_OUT, STOCKTAKE_LOSS, TRANSFER_OUT}`; còn lại (phiếu nhập/`STOCKTAKE_GAIN`) giữ chiều âm.
  2. Đọc `posting.ledgerForVoucherLine(tenant, original.id, line.id)` và đảo **đúng từng entry**: delta đảo `-entry.qtyDelta` (phiếu xuất → `+qty`; phiếu nhập → `-qty`), post vào đúng `warehouse_id/bin_id/sku_id/lot_id/serial_id` của entry, `unit_cost = entry.unitCost` (fallback `source.unitCost`), `movement_type=REVERSAL`, `voucher_type=REVERSAL`, `reference_type="REVERSAL"`, `reference_code=original.voucherNo`, `reference_id=original.id`, `reversal_of_id=source.id`; idempotency `reversal:<lineId>` cho 1 entry, `reversal:<lineId>:<n>` khi dòng có nhiều entry (transfer 2 chân). Cách này đảo đúng phiếu nhập một phần/QC (chỉ đảo phần thực đã post) và transfer.
  3. Dòng phiếu đảo: phiếu xuất → `qty`/`base_qty` **dương** (`+4`), phiếu nhập → **âm** (`-5`).
  4. `InventoryPostingService.checkReversalWouldNotNegative(...)`: với delta đảo âm, dựng lại running balance theo thời gian cho đúng khóa `(warehouse, bin, sku, lot)` từ toàn bộ ledger (sort `posting_at, id`), chèn delta đảo tại `postingAt` rồi kiểm mọi điểm từ `postingAt` trở đi; âm → `422 ERR_REVERSAL_WOULD_NEGATIVE` params `voucher_id`, `posting_at`, `first_negative_at`, ném **trước** khi tạo phiếu đảo/persist. Delta dương (đảo phiếu xuất) bỏ qua check.

## 4. Test mới & phạm vi phủ

| Bug | Test | Kịch bản chính / assert |
| :--- | :--- | :--- |
| BUG-733 | `InventoryReceiptRework4Test.partialBackorderOnQcLotLineCreatesChildAndBooksIncoming` | Kho `require_qc=true`; phiếu LOT expected 10 + NONE 5; receive 8/5 + `BACKORDER` → `IN_QC`; phiếu con `-BO` DRAFT `voucher_no=<parent>-BO`, `parent_voucher_id`, line LOT `backorder_voucher_id`, dòng con expected 2, `GET /receipts?parent=true&status=DRAFT` đúng phiếu con; trước QC LOT on-hand 0/incoming 12; QC pass 8 → `POSTED`, on-hand 8/incoming 2, phiếu con còn DRAFT/link; **regression non-QC** NONE expected 10 actual 6 BACKORDER tại cùng kho → `POSTED`, phiếu con DRAFT, on-hand 6/incoming 4 |
| BUG-734 | `InventoryReceiptRework4Test.multiLineQcStateMachineRejectsNonQcLineAndPostsEachLineOnce` | Phiếu 3 dòng: A LOT `PENDING`, NONE `qc_status=null`, B LOT `PENDING` (B có serial seed `RETURNED`); `/qc` dòng NONE khi `IN_QC` → `409 ERR_VOUCHER_INVALID_STATE` params `voucher_id`,`current_status=IN_QC`,`line_id`,`qc_status=""`, phiếu/tồn không đổi; QC A → 200 `IN_QC`, A `PASS`, stock-card A 1 entry +5, on-hand 5/incoming 0; lặp QC A → 409 params `qc_status=PASS`, không double-post; QC B → 200 `POSTED`, B `PASS`, serial `IN_STOCK` 1 lần, stock-card B 1 entry +4, on-hand 4/incoming 0, audit `VOUCHER` đúng 1 action `POST`; `/qc` sau `POSTED` → 409 `current_status=POSTED`, phiếu giữ `POSTED`; regression test 1 dòng cũ vẫn Pass |
| BUG-736 | `InventoryReversalPeriodRework4Test.reverseOutboundIssuePostsPositiveEntryAndRestoresStock` | Nhập 8 (LOT) → xuất 4 `DELIVERY_OUT` → tồn 4 → V3 (≠ creator) đảo phiếu xuất: 200 `INV_VOUCHER_REVERSED`, gốc `REVERSED`+`reversal_voucher_id`, đảo `REVERSAL/POSTED/reversal_of_id`, tồn 8/8, stock-card `[RECEIPT +8, ISSUE -4, REVERSAL +4]`, reversal entry `on_hand_qty=8`, dòng phiếu đảo `qty=4`/`base_qty=4` dương, `lot_id` giữ |
| BUG-736 | `InventoryReversalPeriodRework4Test.reverseInboundReceiptNegatesLedgerAndBlocksNegativeHistory` | Regression phiếu nhập: nhập 5 → đảo → tồn 0, ledger `REVERSAL -5`, dòng đảo `base_qty=-5`; chặn âm: nhập 5 → xuất 3 (tồn 2) → đảo phiếu nhập → `422 ERR_REVERSAL_WOULD_NEGATIVE` params `voucher_id`,`posting_at`,`first_negative_at`; phiếu nhập giữ `POSTED`, tồn giữ 2, stock-card vẫn 2 entry (không có entry đảo) |

## 5. Kiểm chứng bắt buộc — kết quả thật (2026-12-18)

| # | Lệnh / bước (môi trường) | Kết quả thật | Log |
| :---: | :--- | :--- | :--- |
| 1 | `mvn -f plugins/pom.xml -pl inventory test` (PostgreSQL thật `openerp_test_s13_r4` recreate+migrate từ 79 migration hiện có + Redis thật `localhost:6379/1`, chạy từ repo root, `.env` local; **không H2/mock**, không chạm DB `openerp`) | **EXIT 0 — BUILD SUCCESS: 39 tests, 0 failures, 0 errors, 0 skipped** (ConfigExportAudit 4; HarnessSmoke 1; Issue 3; MasterData 3; Permission 4; **Receipt 6**; **Reversal 4**; ScanAndBranches 3; Stocktake 3; Transfer 2; WorkspaceOverview 2; Contract 4), 2m37s | `.tmp/s13-rework4-fix1-be-test.log` |
| 2 | `mvn -f plugins/pom.xml -pl inventory -am -DskipTests package` | **EXIT 0 — BUILD SUCCESS** (reactor 35.7s) | `.tmp/s13-rework4-fix1-be-plugin-build.log` |
| 3 | `mvn -f src/backend/pom.xml -DskipTests package` | **EXIT 0 — BUILD SUCCESS** (1m21s) | `.tmp/s13-rework4-fix1-be-backend-build.log` |
| 4a | `docker compose build backend` (chỉ build image `openerp/openerp-backend:sme-local`; log trong container xác nhận `mvn -f plugins/pom.xml -DskipTests install` BUILD SUCCESS + backend package BUILD SUCCESS; không chạm container khác) | **EXIT 0**; image mới `sha256:d62020a7583c1f51b10cf6a38dd1716fb61a38c42901118c008ddd0207e1e047` (`d62020a7583c`, created `2026-12-18T15:03:40Z`) | `.tmp/s13-rework4-fix1-be-docker-build.log` |
| 4b | `docker compose up -d backend` | **EXIT 0** — `openerp-redis`/`openerp-postgres-primary` **Running** (không recreate); chỉ `openerp-backend` Recreate/Started; `openerp-web` không chạm | `.tmp/s13-rework4-fix1-be-docker-up.log` |
| 4c | Smoke HTTP sau rebuild (không in token) | `GET http://localhost:8088/q/health/ready` = **200** (`status: UP`, Database `<default>`/read UP, Redis `PONG`); `GET /q/health` = **200**; `GET /api/v1/inventory/workspace/overview` không token = **401**; `GET http://localhost:8080/` = **200** | `.tmp/s13-rework4-fix1-be-smoke-http.log` |
| 4d | Trạng thái container sau rebuild (2026-12-18T15:04:26Z) | `openerp-backend` id `3a6a2a92cbe328f4dd881c348012bfe8696205b060333e6a7816ff3aea412b69`, image `sha256:d62020a7…1e047`, **healthy** (started `2026-12-18T15:04:08Z`); `openerp-postgres-primary` id `32cec72a…` healthy (không đổi); `openerp-redis` id `16dfcf31…` healthy (không đổi); `openerp-web` id `ef5c6fb6…` healthy (không đổi) | `docker inspect` 2026-12-18 |
| 5 | Static self-check | 79 migration, cuối `V12.12.0` (0 file mới/đổi, `git status` migration rỗng); 0 `.spec.ts`; 0 `@RequirePermission("inventory:stock:write")` trong main (chỉ test contract/permission khẳng định không dùng); i18n 4 file plugin + mirror public: **996 key/file parity 6/6** (không đổi key nào); không sửa ngoài write scope (`git status` cho `src/backend`, migration, `plugin.json`, `.agents`: rỗng); **chưa commit/push** (HEAD vẫn `4b4bdda6`, branch `develop`) | `.tmp/s13-rework4-fix1-be-static.log` |
| 6 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` (sau cập nhật docs trong scope) | **EXIT 0 — 0 lỗi:** `{"markdownFiles":161,"checkedLinks":2014,"checkedItems":842,"checkedDocumentIds":137,"errors":[]}` | `.tmp/s13-rework4-fix1-be-check-docs.log` |

**MD5 artifact build local (2026-12-18):** `plugins/inventory/target/plugin-inventory-1.0.0-lib.jar` = `0d4b8e7e4e8698af1c971314e5508065`; `src/backend/target/quarkus-app/quarkus-run.jar` = `519c50fd7d6db624f10aa2a4ab64f4e5`; `ReceiptService.java` = `929ea937030a38fc3d69cf4a7cdde79b`; `ReversalService.java` = `12159181618134387852512e5ee74d3d`; `InventoryPostingService.java` = `4b34b98e7bf575d2267f08ecc5dcec8e`; `InventoryReceiptRework4Test.java` = `1521b1a6aefe626da43ebe721b2baae4`; `InventoryReversalPeriodRework4Test.java` = `6947805f7f4570e4f0f744bbb8ed05f6`. **Image Docker** = `sha256:d62020a7583c1f51b10cf6a38dd1716fb61a38c42901118c008ddd0207e1e047` (trên).

## 6. Giới hạn, chưa kiểm chứng, quyết định local & rủi ro

1. **Chưa retest browser/UI:** không chạy Playwright/QA full-flow, không chụp ảnh TR; không sửa `plugins/inventory/web/**` (thuộc `TASK-769`, chặng 2). `BUG-734` chỉ chuyển `Fixed` hoàn toàn sau khi web (`qcPendingLines()`/confirm loop) bàn giao + QA retest `TASK-770`.
2. **Không sửa tài liệu design/BA/CONF:** hai điểm contract được làm rõ trong gói này cần Architect/PM cân nhắc cập nhật `DES-API-S13-003` bản kế tiếp (không chặn code):
   - §5.1 endpoint `POST /receipts/{id}/qc` hiện ghi `v.status=POSTED` cho mọi lần QC; contract cuối là **chỉ `POSTED` khi hết dòng `PENDING`**, và dòng không `PENDING` bị `409 ERR_VOUCHER_INVALID_STATE` có params `line_id`/`qc_status` (như §3.2).
   - §5.5 ghi "dòng âm, post" cho phiếu đảo; theo chiều voucher, phiếu xuất đảo ghi **dòng/bút toán dương**, phiếu nhập ghi âm; delta đảo theo đúng từng ledger entry gốc (§3.3).
3. **Edge không test riêng:** đảo phiếu transfer (logic ledger-based hỗ trợ 2 chân nhưng chưa có test chuyên biệt); dòng gốc không có ledger entry (ví dụ QC pass 0/fail toàn bộ) khi đảo sẽ không post bù (không tạo bút toán 0) nhưng vẫn mirror dòng phiếu; chưa test nhánh warehouse `allow_negative_stock=true` với negative-history check.
4. **Docker build lâu (~5 phút trong container) do layer maven bị invalidate bởi source thay đổi;** `openerp-backend` cũ đã stop/recreate bởi compose; `openerp-postgres-primary`/`openerp-redis`/`openerp-web` giữ nguyên id, không restart/reset, không xoá volume/DB. `openerp_test_s13_r4` được harness test recreate (DB test riêng, ngoài `openerp`).
5. **Không đổi `plugins/inventory/pom.xml`** trong gói này (dep test Flyway đã có từ Rework 4); không thêm thư viện/dependency.
6. **Secret hygiene:** không ghi password/token/JWT/hash/secret vào docs/log/handoff; log chỉ chứa lệnh/kết quả build/test/HTTP code; script/log mới đặt `.tmp/s13-rework4-fix1-*` (không commit); không in/copy credential fixture.

## 7. Việc tiếp theo

1. **PM:** đối soát handoff này + diff 5 file source/test + log `.tmp/s13-rework4-fix1-be-*.log`; nếu chấp nhận → chuyển **gói 2 web `TASK-769`** (11 bug web, bám contract QC §3.2 + `BUG-734` web `qcPendingLines`), rồi QA `TASK-770` retest toàn bộ 13 bug + regression AC trong cùng `TR-S13-001` 6.0. Nếu Architect muốn đồng bộ `DES-API-S13-003` theo §6.2 thì cập nhật trước khi QA (không chặn web).
2. **Web `TASK-769`:** làm theo `HANDOFF-S13-REWORK4-FIX1` §2.2 + contract §3.2 của file này; không dựa vào việc backend nhận dòng non-QC (backend sẽ trả 409 có kiểm soát); giữ parity i18n 4 file + mirror public; không sửa backend.
3. **QA `TASK-770`:** sau khi có đủ `00_HANDOFF-S13-REWORK4-FIX1-BE.md` + `-WEB.md`; `openerp-backend` đã chạy image `sha256:d62020a7…` healthy; cần kiểm lại `BUG-733` (OPS-1 partial BACKORDER dòng LOT tại `QA4-W1`), `BUG-734` (multi-line/mixed QC, 0 409 cuối, 0 console.error), `BUG-736` (OPS-5 đảo phiếu xuất tồn khôi phục/ledger `+4`), regression đảo phiếu nhập + `ERR_REVERSAL_WOULD_NEGATIVE`; chạy lại backend test (kỳ vọng 39/0/0/0) + static + `check-docs`; cập nhật cùng `TR-S13-001` 6.0 (giữ lịch sử 1.0–5.0).
4. **Không tự ký:** `sdlc-developer` không đánh Done/Verified/Closed; khách hàng/reviewer độc lập **Pending**; giữ working tree cho PM review, **không commit/push** cho tới khi có chỉ thị rõ ràng.

## 8. Lịch sử phiên bản

| Phiên bản | Ngày | Người lập | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-developer` | Lập handoff gói 1 backend FIX1 `TASK-768`: sửa tận gốc `BUG-733`, `BUG-734` phần backend, `BUG-736`; contract QC cuối cùng cho web; +4 test mới, 39/0/0/0 trên PG `openerp_test_s13_r4` + Redis thật; build plugin/backend EXIT 0; rebuild/restart chỉ `openerp-backend` (image `sha256:d62020a7…`, healthy, ready 200, overview 401); file đổi, giới hạn, việc tiếp theo; **không commit/push** | Draft — In Review (chờ PM gate + `TASK-769` web + QA `TASK-770` retest; không phải QA Pass/Done) |
