# [BUG-343] Chứng từ nhận hàng thiếu `posting_at` → reverse NPE (HTTP 500)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-343 / Sprint 13 / Sprint 13 (`feat/sprint-13-plugin-inventory`, HEAD `e1b88749`) |
| Severity / trạng thái | **High** / **Done** — QA retest Pass tại `TR-S13-001` 2.1; PM đối soát 2026-12-15 |
| Reporter / owner-agent | Gói `D-13-DEV-G2G8` (finding trong `InventoryG2G8AssertionsTest`) / `sdlc-developer` (gói `D-13-DEV-FIX`) |
| AC / dependency | AC-12, AC-13 / TASK-654, TASK-655 / DES-DB §2.4 (`posting_at <= closed_until` bị chặn), DES-API §2.4 |
| Môi trường | PostgreSQL thật `openerp_test_s13` + Redis thật; JDK 21, Maven 3.9.12, Windows 10 |

## 1. Hiện tượng và bằng chứng

`ReceiptService.receive()`/`qc()` chuyển voucher sang `POSTED` và gán `posted_at` nhưng **không gán `posting_at`**. `ReversalService.reverse()` lọc lịch sử bằng `e.postingAt.isAfter(original.postingAt)` → NPE khi `original.postingAt == null`, trả HTTP 500 cho mọi phép đảo chứng từ vừa nhận hàng.

Test `g7_ac12ReversalPostsOppositeEntryAndRestoresStock` trước đây chỉ xanh nhờ fixture tự sửa CSDL:

```sql
UPDATE inventory_vouchers SET posting_at = posted_at WHERE id = '<voucherId>'
```

Comment trong test ghi rõ đây là finding, không phải ca xanh thật của sản phẩm.

## 2. Tái hiện

1. Tạo `PURCHASE_IN` → `submit` → `receive` (không patch CSDL).
2. `POST /api/v1/inventory/vouchers/{id}/reverse` với maker/checker khác nhau → 500 thay vì 200.

## 3. Expected / Actual

- **Expected:** voucher `POSTED` mang `posting_at`; reverse 200 `INV_VOUCHER_REVERSED`, ghi dòng đảo, restore `on_hand=0`; period lock vẫn chặn `posting_at <= closed_until`.
- **Actual:** `posting_at = NULL`, reverse NPE 500.
- Test evidence: `g7_ac12ReversalPostsOppositeEntryAndRestoresStock` — **xanh nhờ fixture → xanh không fixture** (không có chuyển Fail→Pass vì fixture che lỗi; đã ghi đúng thực tế).

## 4. Fix

- `ReceiptService.java`:
  - `receive()` gán `v.postingAt` ngay khi post từng dòng ledger (dùng chung `Instant` với `PostInput.postingAt`), và đảm bảo có giá trị khi chuyển `POSTED`; nhánh QC (IN_QC) chỉ gán ở `qc()`.
  - `qc()` gán `v.postingAt` trước khi post pass, dùng cùng `Instant` cho ledger.
- `ReversalService.java`: `originalPostingAt = original.postingAt != null ? … : original.postedAt != null ? … : Instant.MIN`; filter lịch sử null-safe (`e.postingAt != null && e.postingAt.isAfter(originalPostingAt)`). `posting.checkPeriod(tenantId, postingAt)` giữ nguyên — `posting_at <= closed_until` vẫn bị chặn. Không đổi API contract.
- Test `InventoryG2G8AssertionsTest.java`: **chỉ** bỏ khối fixture `UPDATE inventory_vouchers SET posting_at = posted_at …` thay bằng comment ghi nhận fix; không sửa assert, không thêm test.

## 5. Kiểm chứng

| Lần / thời gian (2026-12-15) / lệnh | Kết quả | Evidence |
| :--- | :--- | :--- |
| 18:10:43 — `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryG2G8AssertionsTest` (sau fix, đã bỏ fixture) | 10 tests, 1 Failure (`g4_ac05…` do BUG-345 làm lộ thêm lỗi available(); `g7` đã xanh không fixture) | `.tmp/s13-fix-g2g8-run1.log` |
| 18:12:07 — cùng lệnh | 10 tests, 0 failures | `.tmp/s13-fix-g2g8-run2.log` |
| 18:16:04 — `mvn -f plugins/pom.xml -pl inventory test` | **21 tests, 0 failures, 0 errors, BUILD SUCCESS** | `.tmp/s13-fix-test.log` |

`g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected` vẫn 422 `ERR_REVERSAL_WOULD_NEGATIVE` → period/history check không bị nới. `.tmp/**` không commit.

## 6. Rủi ro / cần PM

- Voucher legacy có cả `posting_at` và `posted_at` NULL sẽ dùng `Instant.MIN`: mọi dòng ledger của voucher đều được tính vào kiểm tra lịch sử (hướng conservative, có thể từ chối đảo một số chứng từ cũ). Cần BA/Architect xác nhận nếu có dữ liệu legacy kiểu này.
- Các service khác (`TransferService`) vẫn chỉ set `posted_at`; không nằm trong 4 bug được giao — báo PM để mở item riêng nếu muốn nhất quán.
