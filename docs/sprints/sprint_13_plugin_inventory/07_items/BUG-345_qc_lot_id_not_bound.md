# [BUG-345] Nhánh QC tạo Lot nhưng không gán `line.lot_id` → QC pass ghi nhầm balance NULL

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-345 / Sprint 13 / Sprint 13 (`feat/sprint-13-plugin-inventory`, HEAD `e1b88749`) |
| Severity / trạng thái | **Medium** / **Done** — QA retest Pass tại `TR-S13-001` 2.1; PM đối soát 2026-12-15 |
| Reporter / owner-agent | Gói `D-13-DEV-G2G8` (finding trong `g4_ac05ReceiptQcQuarantineThenPassAndBackorder`) / `sdlc-developer` (gói `D-13-DEV-FIX`) |
| AC / dependency | AC-05 (FEFO/FIFO), AC-04 / TASK-656 / DES-API §2.4/§5 (QC Pass `+base_qty`, `on_hand+`) |
| Môi trường | PostgreSQL thật `openerp_test_s13` + Redis thật; JDK 21, Maven 3.9.12, Windows 10 |

## 1. Hiện tượng và bằng chứng

`ReceiptService.receive()` nhánh `requireQc && LOT_EXPIRY` gọi `createLot(...)` nhưng bỏ giá trị trả về, `line.lotId` vẫn `NULL`. `ReceiptService.qc()` sau đó post với `line.lotId`, tức `lot_id=NULL`: tồn ở mức SKU tăng 80 nhưng balance của lot kiểm duyệt vẫn `Available=0` → sai FEFO/FIFO. Test gốc ghi rõfinding này và chỉ assert ở mức SKU (comment dòng 282–287).

## 2. Tái hiện

1. Tạo warehouse `require_qc=true`; tạo SKU `LOT_EXPIRY`.
2. `PURCHASE_IN` → `submit` → `receive` với `lot_no=QC-LOT, actual_qty=80` → voucher `IN_QC`.
3. `POST /receipts/{id}/qc` với `pass_qty=80`.
4. `GET /stock-balances/available?...&lot_id=<QC lot>` → `available_qty = 0` dù SKU đã tăng 80.

## 3. Expected / Actual

- **Expected:** QC pass ghi `lot_id=<QC lot>`; balance của lot `on_hand/available = 80`; SKU-level (không filter lot) cũng thấy 80.
- **Actual:** ledger/balance mang `lot_id=NULL`; lot vẫn 0.

## 4. Fix

- `ReceiptService.java` nhánh QC: `Lot lot = createLot(...); line.lotId = lot.id;` → `qc()` và `inspection.lotId` dùng đúng lot.
- `ReportService.java` `available()`: khi **không** có `lot_id`, tổng hợp tất cả balance của `(tenant, warehouse, sku)` thay vì chỉ đọc dòng `lot_id IS NULL` (DES-API §4.1 trả response ở mức SKU). Khi có `lot_id`, giữ nguyên truy vấn chính xác theo lot. Đây là thay đổi hỗ trợ bắt buộc: sau khi gán đúng lot, assertion "SKU level = 80" của `g4_ac05…` đã đỏ ở lần chạy trung gian dòng 291 (`expected 80, actual 0`) cho đến khi sửa endpoint. Báo PM vì nằm ngoài 4 bug ban đầu (đã ghi rõ trong bảng kiểm chứng).

## 5. Kiểm chứng

| Lần / thời gian (2026-12-15) / lệnh | Kết quả | Evidence |
| :--- | :--- | :--- |
| 18:10:43 — `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryG2G8AssertionsTest` (sau gán lot, trước sửa `available()`) | 10 tests, **1 Failure** `g4_ac05ReceiptQcQuarantineThenPassAndBackorder:291` — SKU-level vẫn 0 | `.tmp/s13-fix-g2g8-run1.log` |
| 18:12:07 — cùng lệnh (sau sửa `available()`) | 10 tests, 0 failures | `.tmp/s13-fix-g2g8-run2.log` |
| 18:16:04 — `mvn -f plugins/pom.xml -pl inventory test` | **21 tests, 0 failures, 0 errors, BUILD SUCCESS** | `.tmp/s13-fix-test.log` |

`g4_ac05ReceiptQcQuarantineThenPassAndBackorder`: Finding → xanh thật; phần backorder 100/80 → 20 vẫn đúng. `.tmp/**` không commit.

## 6. Rủi ro / cần PM

- `create()` vẫn gọi `adjustIncoming` với `lotId = NULL` (line chưa có lot lúc tạo voucher). Sau fix, `qc()` gọi `adjustIncoming(..., lot_id, -pass)` trên balance của lot (có thể bị clamp về 0), để lại `incoming_qty` trên dòng NULL. Không làm sai tồn/available nhưng có thể làm sai báo cáo `incoming_qty` theo lot — đề xuất PM mở item riêng, KHÔNG tự sửa trong gói này.
- Thay đổi `available()` (SKU-level aggregation) cần BA/Architect xác nhận ngữ nghĩa; đây là hệ quả trực tiếp của việc gán đúng `lot_id`. Không tự đánh Pass/Done.
