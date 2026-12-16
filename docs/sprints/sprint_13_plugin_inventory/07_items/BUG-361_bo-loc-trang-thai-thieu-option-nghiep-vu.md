# [BUG-361] Bộ lọc trạng thái thiếu option nghiệp vụ

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-361 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **Medium** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-18, AC-19 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-03/04/05/06, TR 3.0 DEF-RW-06.
- Hiện tượng: Select trạng thái chỉ có vài giá trị mẫu: receipts thiếu `READY_TO_RECEIVE`, issues/transfers thiếu `READY_TO_DISPATCH`, stocktakes thiếu `DRAFT`… QA không lọc được phiếu mới sinh.

## 2. Cách sửa đã triển khai

- `inventory-screen-configs.ts`: filter voucher/stocktake sinh option từ toàn bộ enum Java (`InventoryVoucherStatus`, `InventoryStocktakeStatus`) qua khóa i18n đã có; giữ `COMMON_ALL`.

## 3. Điều kiện Done

- Mọi trạng thái enum chọn được trong filter; FL-06 bước 02 lọc `DRAFT` Pass.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
