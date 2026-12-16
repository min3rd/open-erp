# [BUG-353] Nhiều endpoint phân trang trả `total_items=0` / `total_pages=0` dù có dữ liệu

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-353 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **High** (sai dữ liệu footer/pagination, audit `pageThrough` không đọc hết; phá vỡ AC-18/AC-19/AC-20) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` (rà soát code resource + handoff developer) / `sdlc-developer` |
| AC / dependency | AC-18, AC-19, AC-20, AC-21 / DES-API-S13-001 0.3, TASK-664 |
| Môi trường | Working tree rework 2026-12-15; `resource/InventoryReceiptResource.java`, `InventoryIssueResource.java`, `InventoryTransferResource.java`, `InventoryStocktakeResource.java`, `InventoryStockResource.java`, `InventoryGovernanceResource.java`, `InventoryMasterDataResource.java` và các service list tương ứng |

## 1. Hiện tượng và bằng chứng

- Nhiều resource gọi `ApiResponse.successPaged(..., page, size, 0)` với `total_items` **hardcode `0`** và `total_pages` suy ra `0`, dù service trả danh sách trang hiện tại.
- Đã thấy tối thiểu: receipts (`InventoryReceiptResource` list), issues, transfers, stocktakes (list + lines), stock balances/card/reports, period-locks, audit, bins/lots/serials ở `InventoryMasterDataResource`; riêng warehouses/SKUs đã dùng `countWarehouses`/`countSkus` thật. Hệ quả: footer `Tổng: 0 bản ghi`, `Trang 1/0`, không thể sang trang tiếp; audit drawer dùng `total_pages` để `pageThrough` nên dừng ở trang đầu.
- Rà soát chéo: developer report xác nhận. Lưu ý thêm: `GET /stock-balances` đã gọi `countBalances(tenantId, warehouseId, skuId, lotId)` nhưng bỏ qua các filter `view`, `below_min`, `near_expiry` đang áp dụng cho items → total_items có thể lệch khi dùng filter; cần count cùng điều kiện.

## 2. Expected / Actual

- **Expected:** Mọi endpoint phân trang trả `data.total_items` = tổng số bản ghi sau lọc tenant/filter (không phụ thuộc trang hiện tại), `total_pages = ceil(total_items / size)` (hoặc 0 khi size<=0 theo SDK), `page`/`size` đúng request; có test thật PostgreSQL/Redis cho ít nhất receipts/issues/transfers/stocktakes/stock/audit/stock-card/XNT/period locks.
- **Actual:** Phần lớn endpoint trả `total_items=0`, `total_pages=0`; UI hiển thị sai và không phân trang được.

## 3. Phạm vi sửa (write scope)

- `sdlc-architect`: làm rõ contract phân trang trong DES-API 0.3 (bắt buộc count thật, không hardcode 0).
- `sdlc-developer`: sửa tất cả resource/service có list paged để truyền tổng số đúng (dùng Panache `count(...)` cùng filter/tenant hoặc trả DTO `PagedResult` nội bộ); giữ 4 khuôn mẫu API; test PG/Redis thật; rebuild bundle.
- Không đổi DB schema/migration, không đổi scope/AC.

## 4. Điều kiện Done

- Không còn literal `0` làm `totalItems` trong call `successPaged` của plugin inventory (grep chứng minh).
- Test backend thật Pass có assert `total_items`/`total_pages` với >1 trang hoặc count chính xác; QA xác nhận footer/pagination hiển thị số thật trong TR mới.
