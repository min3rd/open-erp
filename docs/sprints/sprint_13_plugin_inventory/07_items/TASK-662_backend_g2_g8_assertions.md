# [TASK-662] Backend bổ sung assert thực thi G2–G8 (TR-S13-001 v1.1)

- **Mã Công Việc**: TASK-662
- **Phân Loại**: Technical Task
- **Mức Độ Ưu Tiên**: [ ] Critical / [x] High / [ ] Medium / [ ] Low
- **Người Phụ Trách (Assignee)**: sdlc-developer
- **Reviewer**: PM (chưa review) · QA kiểm chứng sau bàn giao
- **Thuộc Sprint**: Sprint 13 — Plugin Inventory (backend test)
- **Trạng Thái**: [ ] To Do / [ ] In Progress / [ ] In Review / [ ] Testing / [x] **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file)
- **Gói việc**: D-13-DEV-G2G8 (PM giao)
- **AC phủ**: AC-01(partial), AC-03, AC-04(ledger), AC-05, AC-07, AC-08(FIFO), AC-09, AC-12(reversal), AC-14(AVCO), AC-15
- **Baseline**: branch `feat/sprint-13-plugin-inventory` @ `e1b887498e372fc06bfbd6026ad957b9c73a04f3` (working tree sạch ngoài file PM `docker-compose.s13-qa.override.yml`)
- **Input**: TR-S13-001 v1.1 §2/§8 (G2–G8, R2) · DES-API-S13-001 §2.4/§5/§6 · DES-DB-S13-001 §3/§8 · `InventoryRealDbIntegrationTest` · `InventoryContractTest`
- **depends_on**: TASK-652…658 (đã bàn giao); blocks TASK-663 (verification) & QA retest TR-S13-001
- **Write scope**: `plugins/inventory/src/test/java/**`, `src/test/resources/application.properties`, chính 2 item này. KHÔNG đụng `src/main/**`, migration, TR/TP/evidence, 05/06 design.

## Đã Làm
Tạo mới `InventoryG2G8AssertionsTest` — **10 test JUnit 5 + RestAssured** chạy trên PostgreSQL `openerp_test_s13` + Redis thật, tự provision schema từ 7 migration và seed fixture bằng JDBC (không H2/mock repo). Mỗi test seed SKU/warehouse/balance riêng (UUID riêng) nên không phụ thuộc thứ tự chạy; class tự drop/create schema để không thừa kế state (period lock, tồn) từ `InventoryRealDbIntegrationTest`.

| G-id / tiêu chí | Test method | Kết quả |
| :--- | :--- | :--- |
| G2 / AC-03 | `g2_ac03_warehouseTopologyAndUomConversionToBase` | Pass |
| G3 / AC-04 (ledger) | `g3_ac04LedgerSumMatchesFiveStockIndicators` | Pass |
| G4 / AC-05 | `g4_ac05ReceiptQcQuarantineThenPassAndBackorder` | Pass |
| G5 / AC-07 (release/cancel) | `g5_ac07ReleaseAndCancelReturnAvailableStock` | **Fail — bug sản phẩm** |
| G5 / AC-07 (quá hạn) | `g5_ac07ReleaseExpiredHookRestoresAvailable_stocktakeStyle` | Pass (gọi trực tiếp hook; scheduler chưa wired) |
| G6 / AC-08 (FIFO) + AC-09 | `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited` | Pass |
| G7 / AC-12 (reverse dương) | `g7_ac12ReversalPostsOppositeEntryAndRestoresStock` | Pass |
| G7 / AC-12 (reverse âm lịch sử) | `g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected` | Pass |
| G8 / AC-14 + AC-15 | `g8_ac14AvcoAndStockCardXntExportReconcile` | Pass (phần stock-card endpoint **Not Run**, xem rủi ro) |
| AC-01 (scope) | `ac01_warehouseScopeUsesBranchIdsNotWarehouseIds` | Pass (chỉ branch scope) |

Chi tiết assert:
- **G2**: POST `/warehouses` → `/zones` → `/racks` → `/bins`, POST `/skus` với 2 cấp UoM (`1 Thùng = 24 Cái`); GET `/skus/{id}/uoms` trả 2 bản ghi; tạo receipt 1 Thùng rồi assert `base_qty = 24.000000` bằng `BigDecimal.compareTo`.
- **G3**: seed 3 ledger `+10/+8/+6 = 24` rồi assert `SUM(qty_delta)=24 = on_hand`, `available = on_hand - reserved`, `in_transit=incoming=0` qua `GET /stock-balances/available`.
- **G4**: `PURCHASE_IN → submit → receive(80/100) → QC`; assert `IN_QC`, Available=0 trước QC, tăng 80 sau QC; riêng receipt thường `partial_action=BACKORDER` sinh phiếu `-BO` với `expected_qty=20`.
- **G5**: reservation 4 → release 2 → cancel; assert `reserved/available` sau mỗi bước. Hook `releaseExpired(TENANT_A)` gọi trực tiếp (comment trong test nêu rõ scheduler chưa wired theo TR §8 R3).
- **G6**: FIFO sort theo balance UUID (proxy first-in) → lô cũ nhất đứng đầu; gọi trực tiếp `InventoryPostingService.post` trong `InventoryTx` để assert `ERR_NEGATIVE_STOCK_BLOCKED` (STRICT_BLOCK) và warehouse `allow_negative_stock=true` cho phép `on_hand=-5` + dòng ledger audit `qty_delta=-10`.
- **G7**: reverse voucher POSTED → voucher `REVERSAL`, dòng `base_qty=-10`, `on_hand` về 0, voucher gốc `REVERSED`; seed voucher + 2 ledger `+10/-20 cùng voucher_id` để assert `ERR_REVERSAL_WOULD_NEGATIVE`.
- **G8**: AVCO `(10*10+10*20)/20=15`, `stock_value=300`, sau xuất 5 → `on_hand=15`, AVCO vẫn 15, `stock_value=225`; đối chiếu dòng thẻ kho trước→biến động→sau; XNT `10+10-5=15`; CSV export đúng filter (`10.000000,10.000000,5.000000,15.000000`) và loại trừ SKU khác.
- **AC-01**: tạo kho có `branch_id`, assert `X-User-Branch-Ids` khớp → 200, khác → 403 `INV_WAREHOUSE_FORBIDDEN`; comment nêu rõ SDK `TenantContext` chỉ có `branchIds()`, không có `warehouse_ids` (R2).

## File Đã Đổi / Tạo
- Tạo mới: `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryG2G8AssertionsTest.java`
- Không đổi: `src/main/**`, `plugin.json`, migration, `src/test/resources/application.properties`, TR/TP/evidence, 05/06 design.

## Bug sản phẩm phát hiện (KHÔNG tự sửa `src/main/**`, báo PM quyết)
1. **AC-07 release/cancel — High**: `ReservationService.release()`/`cancel()` gọi `InventoryPostingService.adjustReserved()` persist dòng ledger `qty_delta=0` → vi phạm `chk_ledger_qty_nonzero` (migration V1.0.1) → HTTP 500 `INTERNAL_ERROR`. Stack trace: `ConstraintViolationException: new row for relation "stock_ledger_entries" violates check constraint "chk_ledger_qty_nonzero"` (xem `TASK-663` §Kiểm chứng). Test `g5_ac07ReleaseAndCancelReturnAvailableStock` đỏ để làm bằng chứng. Đề xuất PM giao Architect/Dev xử lý (ghi ledger movement với `qty_delta<>0` hoặc bỏ dòng ledger cho reservation-only adjustment) — **đổi contract/DB phải qua design gate**.
2. **AC-05 QC — Medium**: `ReceiptService.receive()` nhánh QC tạo lot nhưng **không gán `line.lotId`**; `ReceiptService.qc()` vì thế post vào balance `lot_id=NULL`. Tồn SKU tăng đúng nhưng lot QC vẫn Available=0 → FEFO/FIFO không thấy hàng. Test assert ở mức SKU (đúng contract DES-API §5 `on_hand+`) và ghi chú finding; **không** suy Pass phần lot-linkage.
3. **AC-12 reverse — High**: `ReceiptService.receive()` không set `inventory_vouchers.posting_at`; `ReversalService.reverse()` gọi `e.postingAt.isAfter(original.postingAt)` với `original.postingAt=null` → NPE → HTTP 500. Fixture test tự set `posting_at = posted_at` để exercise logic reverse; bug vẫn báo PM.
4. **AC-15 stock-card — Medium**: `ReportService.stockCard()` HQL `(?5 is null or postingAt >= ?5)` với tham số `Instant` → PostgreSQL `could not determine data type of parameter $7` → `GET /stock-card` HTTP 500 (đã thử cả có/không `from/to`). Phần đối chiếu thẻ kho chuyển sang đọc trực tiếp đúng các dòng ledger mà endpoint phải project; endpoint tự thân **Not Run**.

## Kiểm Chứng (lệnh / môi trường / kết quả thật)
Xem `TASK-663_backend_g2_g8_verification.md` — nơi ghi lệnh, số test, failures, thời gian và stack trace đầy đủ.

## Rủi Ro / Phần Chưa Làm (trung thực, KHÔNG đánh Done/Pass)
- 1 test đỏ do bug sản phẩm (xem mục trên); KHÔNG tự sửa `src/main/**`, KHÔNG đánh Pass/Done/Fixed.
- `GET /stock-card` endpoint Not Run (bug #4); export XLSX nhị phân không nằm scope gói việc (chỉ CSV).
- `ReservationService.cancel()` bị chặn bởi cùng bug #1 nên không có assert endpoint riêng (ghi `Not Run — blocked by same defect`).
- Scheduler auto-release reservation chưa wired (TR §8 R3) — test gọi hook trực tiếp, không chứng minh scheduler.
- AC-01 scope kho đúng nghĩa `warehouse_ids` chưa phủ: SDK `TenantContext` chỉ có `branchIds()` (R2); cần Core bổ sung projection.
- Không commit/push; giữ thay đổi ở working tree để PM review.

## Lịch Sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Developer tạo 10 test bổ sung G2–G8, bàn giao In Review; phát hiện 4 bug sản phẩm, không tự sửa main | Gói D-13-DEV-G2G8 |

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Lịch sử v1.0: `TR-S13-001` 2.1/3.1 + `REV-S13-001` 1.0 CLOSED 2026-12-15 (Owner-directed; P0 31 Pass/0 Fail, backend 21 test PG/Redis thật); AC/UI sau đó được tái chuẩn hóa bởi Rework 4/5 (`FEAT-85/86/87`, TR 7.0/8.9/8.11). File từng ghi In Review/Testing — đã đối soát theo nguồn TR/REV.
