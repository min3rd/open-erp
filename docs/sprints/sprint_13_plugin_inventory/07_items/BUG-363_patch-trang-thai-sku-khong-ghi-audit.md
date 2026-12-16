# [BUG-363] PATCH trạng thái SKU không ghi audit

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-363 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **High** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-21 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-12 API check, TR 3.0 DEF-RW-08.
- Hiện tượng: `PATCH /skus/{id}/status` đổi `is_active` nhưng `inventory_audit_logs` không tăng (delta=0); chỉ PUT SKU ghi audit → không chứng minh AC-21 cho thay đổi chính sách.

## 2. Cách sửa đã triển khai

- `MasterDataService.setSkuStatus` gọi `InventoryAuditTrail.record(..., STATUS_CHANGE, before, after, reason)` trong cùng transaction tenant; api-check đổi assertion `deltaPatch >= 2`.

## 3. Điều kiện Done

- PATCH INACTIVE→ACTIVE tạo 2 audit row; audit drawer/timeline hiển thị trạng thái + before/after.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
