# [BUG-358] Báo cáo Aging cột trống do key DTO khác XNT

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-358 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **Medium** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-15, AC-18, AC-19 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-09 bước 03 (desktop+mobile), TR 3.0 DEF-RW-03.
- Hiện tượng: `report=aging` trả `sku_id/lot_id/on_hand_qty/bucket` nhưng UI dùng cột XNT (`sku_code/opening_qty/...`) nên toàn bộ ô trắng; option aging gắn nhãn "Lô".

## 2. Cách sửa đã triển khai

- `inventory-screen-configs.ts` thêm `alternateColumns.aging` + i18n nhãn `inventory.report.aging.bucket`, `enum.inventory.aging_bucket.*`; backend `AgingRowDto` bổ sung `sku_code`/`lot_no` (enrichment theo tenant) để bảng có mã đọc được.

## 3. Điều kiện Done

- 6 dòng aging hiển thị đủ mã SKU/lô/số lượng/nhóm hạn dùng, không ô trắng, không raw key.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
