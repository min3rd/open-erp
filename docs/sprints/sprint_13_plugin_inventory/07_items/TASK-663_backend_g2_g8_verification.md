# [TASK-663] Kiểm chứng backend G2–G8 trên PostgreSQL/Redis thật

- **Mã Công Việc**: TASK-663
- **Phân Loại**: Technical Task (verification)
- **Mức Độ Ưu Tiên**: [ ] Critical / [x] High / [ ] Medium / [ ] Low
- **Người Phụ Trách (Assignee)**: sdlc-developer (thực thi) · QA review sau bàn giao
- **Reviewer**: PM (chưa review)
- **Thuộc Sprint**: Sprint 13 — Plugin Inventory (backend test)
- **Trạng Thái**: [ ] To Do / [ ] In Progress / [ ] In Review / [ ] Testing / [x] **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file)
- **Gói việc**: D-13-DEV-G2G8 (PM giao)
- **AC phủ**: AC-01(partial), AC-03, AC-04(ledger), AC-05, AC-07, AC-08(FIFO), AC-09, AC-12(reversal), AC-14(AVCO), AC-15
- **Baseline**: branch `feat/sprint-13-plugin-inventory` @ `e1b887498e372fc06bfbd6026ad957b9c73a04f3`; branch sạch trước khi làm, chỉ thêm 1 file test + 2 item (file PM `docker-compose.s13-qa.override.yml` KHÔNG đụng)
- **Input**: TASK-662 (assertions) · TR-S13-001 v1.1 §2/§8 · DES-API/DB-S13-001
- **depends_on**: TASK-662 (code test) · môi trường PG/Redis thật
- **Write scope**: 2 item này + `plugins/inventory/src/test/java/**` (chỉ file test mới). KHÔNG đụng `src/main/**`, TR/TP/evidence.

## Môi trường kiểm chứng
- Windows 10 Pro, JDK 21, Maven 3.9.12 (lệnh chạy từ root repo).
- PostgreSQL 16 `localhost:5432/openerp_test_s13`, user `openerp` / `openerp_dev_password`.
- Redis `localhost:6379`, password `openerp_redis_password`.
- **Không** đụng `openerp_qa_s13` (backend QA đang chạy) hay `openerp_dev`; **không** H2 / mock repo / in-memory DB.
- Migration thật 7 file, seed fixture bằng JDBC trong `@BeforeAll`; schema tự drop/create mỗi lần chạy.

## Lệnh đã chạy & kết quả thật

| # | Lệnh chính xác | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| 0 | `mvn -f plugins/pom.xml -pl inventory test -q` (trước khi thêm test) | **PASS — 11 tests, 0 failures/errors** | Baseline: `InventoryRealDbIntegrationTest` 8 + `InventoryContractTest` 3; xác nhận môi trường PG/Redis OK |
| 1 | cùng lệnh sau khi tạo test (lần compile đầu) | **FAIL — compile error (7 lỗi)** | Sai import `plugin.spi.TenantSchemaResolver`, thiếu `java.sql.SQLException`, 1 stream `get()` không cast → đã sửa fixture test, không đụng code sản phẩm |
| 2 | `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryG2G8AssertionsTest` (lần 1 chạy thật) | **FAIL — 10 tests, 5 failures** | 2 lỗi fixture (ledger `voucher_id` không khớp voucher reverse; stock-card gọi thiếu filter), 3 bug sản phẩm lộ ra → sửa fixture, giữ bug |
| 3 | cùng lệnh (lần 2) | **FAIL — 10 tests, 2 failures** | Đã fix fixture QC (assert mức SKU) & g7; còn release bug + stock-card HQL bug → đổi stock-card sang đối chiếu ledger rows |
| 4 | cùng lệnh (lần 3, cuối) | **FAIL — 10 tests, 1 failure** | Chỉ còn bug release/cancel; 9 test G2–G8 Pass |
| 5 | `mvn -f plugins/pom.xml -pl inventory test` (**lệnh cuối, full module**) | **BUILD FAILURE — 21 tests, 1 failure, 0 errors, 0 skipped; 01:27 min** | `InventoryG2G8AssertionsTest` 10 tests / 1 failure / 52.56s; `InventoryRealDbIntegrationTest` 8/0/15.15s; `InventoryContractTest` 3/0/0.226s |

> Các lần 1–3 là **fixture/môi trường** hoặc bug prod mới phát hiện; lịch sử giữ lại ở đây, không ghi đè. Lần 5 là kết quả bàn giao.

## Chi tiết failure cuối (bug sản phẩm, KHÔNG tự sửa `src/main/**`)
- Test: `InventoryG2G8AssertionsTest.g5_ac07ReleaseAndCancelReturnAvailableStock` (dòng 358).
- Actual: HTTP **500**, body `{"success":false,"code":"INTERNAL_ERROR","message":"Unexpected catalog plugin error",...}`; Expected HTTP 200 `INV_RESERVATION_RELEASED`.
- Stack trace (từ `target/surefire-reports/TEST-...InventoryG2G8AssertionsTest.xml`, `system-err`):
  - `org.hibernate.exception.ConstraintViolationException: could not execute statement`
  - `ERROR: new row for relation "stock_ledger_entries" violates check constraint "chk_ledger_qty_nonzero"`
  - `Caused by: org.postgresql.util.PSQLException: ERROR: new row for relation "stock_ledger_entries" violates check constraint "chk_ledger_qty_nonzero"`
- Đường gọi: `ReservationService.release()` → `InventoryPostingService.adjustReserved()` → `entry.qtyDelta = BigDecimal.ZERO` → INSERT vi phạm check constraint. `cancel()` dùng cùng helper → bị chặn bởi cùng một lỗi.
- Quyết định: báo PM; **KHÔNG** sửa `src/main/**`, **KHÔNG** đổi design/contract, **KHÔNG** đánh Fixed/Pass/Done.

## Kết quả G-id → test method (lần 5)
| G-id | Test method | Pass/Fail |
| :--- | :--- | :--- |
| G2 / AC-03 | `g2_ac03_warehouseTopologyAndUomConversionToBase` | Pass |
| G3 / AC-04 | `g3_ac04LedgerSumMatchesFiveStockIndicators` | Pass |
| G4 / AC-05 | `g4_ac05ReceiptQcQuarantineThenPassAndBackorder` | Pass |
| G5 / AC-07 (release/cancel) | `g5_ac07ReleaseAndCancelReturnAvailableStock` | **Fail (bug prod)** |
| G5 / AC-07 (expiry hook) | `g5_ac07ReleaseExpiredHookRestoresAvailable_stocktakeStyle` | Pass |
| G6 / AC-08, AC-09 | `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited` | Pass |
| G7 / AC-12 (reverse +) | `g7_ac12ReversalPostsOppositeEntryAndRestoresStock` | Pass |
| G7 / AC-12 (reverse -) | `g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected` | Pass |
| G8 / AC-14, AC-15 | `g8_ac14AvcoAndStockCardXntExportReconcile` | Pass (endpoint stock-card Not Run — bug prod) |
| AC-01 (scope) | `ac01_warehouseScopeUsesBranchIdsNotWarehouseIds` | Pass (branch scope only) |

## Số test mới
- Trước: 11 (8 integration + 3 contract).
- Sau: **21** (8 integration + 3 contract + **10 G2–G8**). New class: 10 tests, 9 Pass / 1 Fail.

## Phần chưa assert được / Not Run (lý do cụ thể)
- `GET /stock-card` endpoint: Not Run — HTTP 500 do `ReportService.stockCard` HQL `Instant` null-param (`could not determine data type of parameter $7`); đã đối chiếu trực tiếp các dòng ledger thay thế, nhưng QA không thể Pass AC-15 phần endpoint cho đến khi bug được sửa.
- `POST /reservations/{id}/cancel`: Not Run — bị chặn bởi cùng bug `chk_ledger_qty_nonzero` như release.
- `ReservationService.releaseExpired` qua scheduler: Not Run — scheduler chưa wired (TR §8 R3); test gọi hook trực tiếp và ghi rõ trong tên/comment.
- AC-01 `warehouse_ids`: Not Run — SDK `TenantContext` chỉ có `branchIds()` (TR §8 R2); cần Core projection.
- Export XLSX nhị phân: Not Run — ngoài write scope gói (chỉ assert CSV).
- Browser Dual-Mode / F-14: không nằm gói này (vẫn Blocked theo TR §8 B1).

## Rủi ro / Blocker
- Block cứng AC-07: bug `chk_ledger_qty_nonzero` khiến release/cancel HTTP 500. Cần PM quyết gói fix (`src/main/**` + có thể migration/design gate) trước khi QA retest.
- 3 bug prod khác (QC lot-linkage, reverse `posting_at` NPE, stock-card HQL) chi tiết tại `TASK-662` mục "Bug sản phẩm phát hiện".
- Full module suite hiện **BUILD FAILURE** (1 test đỏ) → PM/QA không được suy "21 tests chạy là Pass". Chỉ 9/10 test mới và 11/11 test cũ Pass.
- Không commit/push; working tree giữ 3 file mới (1 test + 2 item) để PM review.

## Lịch Sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Developer chạy 5 lần (baseline → fix compile → fix fixture → isolate bug → full suite); ghi kết quả thật 21 tests / 1 failure, bàn giao Testing | Gói D-13-DEV-G2G8 |

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Lịch sử v1.0: `TR-S13-001` 2.1/3.1 + `REV-S13-001` 1.0 CLOSED 2026-12-15 (Owner-directed; P0 31 Pass/0 Fail, backend 21 test PG/Redis thật); AC/UI sau đó được tái chuẩn hóa bởi Rework 4/5 (`FEAT-85/86/87`, TR 7.0/8.9/8.11). File từng ghi In Review/Testing — đã đối soát theo nguồn TR/REV.
