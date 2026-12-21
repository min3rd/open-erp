# [BUG-761] (Mục 5) Label và giá trị ở các màn xem chi tiết quá sát nhau

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-761 / Bug UI (trong scope đã duyệt) / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA `TR-S13-001` 8.0/8.1 `R5-F05` 24/24 Pass desktop+mobile (PM gate `REV-S13-006` Owner-directed) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `486e18f5` |
| depends_on / blocks / parent | `TASK-773`/`TASK-774` (chuẩn spacing shared) / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mô tả (nguyên văn người dùng)

> “Các màn xem thông tin chi tiết thì label và giá trị đang quá sát nhau”

Hiện trạng code đã đọc sơ bộ: nhiều drawer dùng `label: value` inline hoặc grid `gap-0.5`/`gap-1` (ví dụ `inventory-warehouse-drawer.component.html` `#inventory-warehouse-detail-info` `gap-0.5`; `inventory-period-drawer.component.html` `grid-cols-[9rem_1fr] gap-1`). Cần thống nhất spacing label/value dễ đọc (dùng token/utility hiện có, không phá density 12px) trên toàn bộ màn chi tiết/drawer shared lẫn plugin.

## 2. Kiểm chứng

Sửa theo `DES-UI-S13-003`; QA kiểm các drawer chi tiết (kho, SKU, kỳ, phiếu, vị trí...) desktop + mobile 390×844, 0 overflow, stable ID giữ nguyên. QA xác nhận trong `TASK-781` / `TR-S13-001` canonical.


## PM closure — 2026-12-19

- QA `TR-S13-001` 8.0/8.1 `R5-F05` 24/24 Pass desktop+mobile. PM gate `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending); không commit/push.
