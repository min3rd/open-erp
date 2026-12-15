# [BUG-344] `GET /stock-card` 500 — HQL so sánh `postingAt` với tham số `Instant` nullable

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-344 / Sprint 13 / Sprint 13 (`feat/sprint-13-plugin-inventory`, HEAD `e1b88749`) |
| Severity / trạng thái | **Medium** / **Done** — QA retest Pass tại `TR-S13-001` 2.1 (`/stock-card` 200 cả 2 chế độ); PM đối soát 2026-12-15 |
| Reporter / owner-agent | Gói `D-13-DEV-G2G8` (finding trong `g8_ac14AvcoAndStockCardXntExportReconcile`) / `sdlc-developer` (gói `D-13-DEV-FIX`) |
| AC / dependency | AC-15 / TASK-658 / DES-API §2.2 (`GET /stock-card`, filter `from?`, `to?`) |
| Môi trường | PostgreSQL thật `openerp_test_s13` + Redis thật; JDK 21, Maven 3.9.12, Windows 10 |

## 1. Hiện tượng và bằng chứng

`ReportService.stockCard()` dùng HQL:

```
... and (?5 is null or postingAt >= ?5) and (?6 is null or postingAt <= ?6)
```

với `Instant from/to`. Khi `from`/`to` là `null`, PostgreSQL không suy luận được kiểu tham số (`could not determine data type of parameter $7`) → `GET /api/v1/inventory/stock-card` trả **HTTP 500** cả khi có lẫn khi không có filter ngày. Test G8 vì thế chỉ đối chiếu trực tiếp các dòng ledger qua JDBC và ghi chú endpoint "NOT Run" — đây là finding, không phải ca xanh của endpoint.

## 2. Tái hiện

1. Seed ledger cho 1 SKU trong schema tenant.
2. `GET /api/v1/inventory/stock-card?sku_id=…&warehouse_id=…` → 500.
3. Thêm `&from=<instant>&to=<instant>` → vẫn 500.

## 3. Expected / Actual

- **Expected:** 200 `INV_STOCK_CARD_SUCCESS`, `data.items` chứa các dòng nhập/xuất theo thứ tự `posting_at, id`; chạy được cả khi có/không `from`/`to`.
- **Actual:** HTTP 500 do type-inference của placeholder `Instant` null.
- Test evidence: `g8_ac14AvcoAndStockCardXntExportReconcile` (comment BLOCKER dòng 643–647 của test gốc).

## 4. Fix

`plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/ReportService.java` — `stockCard()`: bỏ mẫu `(?n is null or …)`; dựng predicate theo tham số **có giá trị** và bind named param qua `ledger.find(hql, Map<String,Object>)`: `warehouseId`, `lotId`, `fromAt`, `toAt` chỉ được thêm/bind khi không null; `order by postingAt, id` để phân trang ổn định. Kiểu `Instant` được Hibernate xác định từ entity field, không còn placeholder null vô kiểu. Không đổi API contract hay DTO.

## 5. Kiểm chứng

| Lần / thời gian (2026-12-15) / lệnh | Kết quả | Evidence |
| :--- | :--- | :--- |
| 18:14:06 — smoke test tạm `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryStockCardSmokeCheck` (2 ca: không from/to, có from/to) | **1 test, 0 failures — cả 2 GET 200 `INV_STOCK_CARD_SUCCESS`** | `.tmp/s13-fix-stockcard-smoke.log` |
| 18:16:04 — `mvn -f plugins/pom.xml -pl inventory test` | **21 tests, 0 failures, 0 errors, BUILD SUCCESS** | `.tmp/s13-fix-test.log` |

File smoke test tạm (`InventoryStockCardSmokeCheck.java`) đã **xoá khỏi working tree** sau khi chạy để giữ đúng write scope; bộ suite vẫn 21 test. `.tmp/**` không commit.

## 6. Rủi ro / cần PM

- QA nên bổ sung ca `GET /stock-card` có/không `from`/`to` vào luồng end-to-end của TR-S13-001 (không tạo TR thứ hai) để ca này được đánh dấu Run thay vì finding.
- SA/PM xác nhận việc thêm `order by postingAt, id` là ổn định contract (không đổi shape response). Không tự ý đóng item.
