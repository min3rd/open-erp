# [BUG-342] Reservation release/cancel ghi dòng ledger `qty_delta = 0` → HTTP 500

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-342 / Sprint 13 / Sprint 13 (`feat/sprint-13-plugin-inventory`, HEAD `e1b88749`) |
| Severity / trạng thái | **High** / **Done** — QA retest Pass tại `TR-S13-001` 2.1 (21 test, BUG-342 Fail→Pass); PM đối soát 2026-12-15 |
| Reporter / owner-agent | Gói `D-13-DEV-G2G8` (test `InventoryG2G8AssertionsTest`) / `sdlc-developer` (gói `D-13-DEV-FIX`) |
| AC / dependency | AC-07, AC-04, AC-12, AC-16, AC-21 / TASK-655, TASK-654 / ADR-S13-004 (Draft, In Review), ADR-S13-002 D2.1 |
| Môi trường | PostgreSQL thật `openerp_test_s13` + Redis thật; JDK 21.0.12.1, Maven 3.9.12, Windows 10. Không H2/mock repo |

## 1. Hiện tượng và bằng chứng

`POST /api/v1/inventory/reservations/{id}/release` trả **HTTP 500** (`INTERNAL_ERROR`). Log thật:

```
ERROR: new row for relation "stock_ledger_entries" violates check constraint "chk_ledger_qty_nonzero"
Detail: Failing row contains (... 0.000000, 10.000000, ..., RESERVATION_RELEASE, OTHER_OUT, ... reservation-release:...).
```

Nguyên nhân: `ReservationService.release()`/`cancel()` gọi `InventoryPostingService.adjustReserved()`, phương thức này persist một `StockLedgerEntry` với `qtyDelta = BigDecimal.ZERO`. Migration `V1.0.1__inventory_ledger_balance.sql` định nghĩa `CONSTRAINT chk_ledger_qty_nonzero CHECK (qty_delta <> 0)`; transaction bị rollback toàn bộ. `cancel()` dùng chung helper nên bị cùng lỗi.

## 2. Tái hiện

1. Seed SKU `NONE`, balance `on_hand=10, reserved=0`; tạo reservation `qty=4` → reserved=4, available=6.
2. `POST /reservations/{id}/release` với `{"qty":2,"reason":"partial release"}` → 500 (thay vì 200).
3. `POST /reservations/{id}/cancel` → bị chặn tương tự.

## 3. Expected / Actual

- **Expected:** release 200 `INV_RESERVATION_RELEASED`, `reserved=2`, `available=8`; cancel 200 `INV_RESERVATION_CANCELLED`, `reserved=0`, `available=10`; không có dòng ledger 0-qty.
- **Actual:** HTTP 500, `qty_delta=0` vi phạm CHECK, rollback.
- Test evidence: `g5_ac07ReleaseAndCancelReturnAvailableStock` (dòng assert status 200) — **Fail → Pass**.

## 4. Fix và hệ quả thiết kế

- `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryPostingService.java`: bỏ hoàn toàn nhánh persist ledger trong `adjustReserved()`; giữ nguyên khóa `SELECT … FOR UPDATE`, cập nhật `reserved_qty`/`available_qty` (`on_hand` không đổi), ghi 1 dòng audit `entity_type=RESERVATION`, `action=RELEASE` (`InventoryAuditEvent.RELEASE`) với before/after `reserved_qty`/`available_qty` + `idempotency_key`. Outbox `inventory.reservation.released` do `ReservationService` phát vẫn giữ khóa idempotency.
- Không ALTER/DROP constraint, không migration, không đổi schema hay contract enum (`InventoryMovementType.RESERVATION_RELEASE` vẫn tồn tại nhưng không được persist).
- ADR-S13-004 (xuất hiện trong lúc thực hiện, `Draft — In Review`) xác nhận D4.1 "không ghi ledger" nhưng **D4.2 quy định KHÔNG tạo `inventory_lineage` cho release thuần**. Implementation ban đầu ghi lineage đã được chỉnh lại để khớp ADR; báo PM để đối chiếu (xem §6).

## 5. Kiểm chứng

| Lần / thời gian (2026-12-15) / lệnh | Kết quả | Evidence |
| :--- | :--- | :--- |
| Baseline 18:06:20 — `mvn -f plugins/pom.xml -pl inventory test` | 21 tests, **1 Failure** (`g5_ac07ReleaseAndCancelReturnAvailableStock`) | `.tmp/s13-fix-baseline.log` |
| 18:12:07 — `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryG2G8AssertionsTest` | 10 tests, 0 failures | `.tmp/s13-fix-g2g8-run2.log` |
| 18:16:04 — `mvn -f plugins/pom.xml -pl inventory test` | **21 tests, 0 failures, 0 errors, BUILD SUCCESS** | `.tmp/s13-fix-test.log` |

`.tmp/**` không commit. Trạng thái `In Review` — QA xác nhận lại theo TR-S13-001 (không tạo TR thứ hai).

## 6. Rủi ro / cần PM

- ADR-S13-004 đang `Draft — In Review`; nếu architect thay đổi D4.2 hoặc PM chọn phương án ghi ledger khác, phải cập nhật code trước khi QA đóng item.
- ADR §4.2 yêu cầu audit before/after chứa thêm `qty_released` và `status`; hiện audit do tầng posting ghi nên chỉ có `reserved_qty`/`available_qty`/`delta`/`idempotency_key`. Cần PM quyết định có chuyển việc ghi audit sang `ReservationService` (nơi có trạng thái reservation) hay không — KHÔNG tự mở rộng scope.
- Rủi ro đã khai báo từ TR §8 giữ nguyên: scheduler expiry chưa wired (hook `releaseExpired` gọi trực tiếp trong test), `warehouse_ids` chưa có projection Core, export binary XLSX ngoài scope.
