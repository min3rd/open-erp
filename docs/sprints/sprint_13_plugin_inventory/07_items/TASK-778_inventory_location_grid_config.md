# [TASK-778] Feature (mục 4) — Lưới cấu hình khu/ô/kệ kho (Zone/Rack/Bin grid)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-778 / Task Feature / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified** — QA `TR-S13-001` 8.1 §19 `R5-F04` 21/21 Pass + bulk API (FIX1 `BUG-770` Verified — Done); PM gate `REV-S13-006` Owner-directed |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect`, `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 |
| depends_on / blocks / parent | `TASK-772`, `TASK-773`, `TASK-774`, `TASK-779` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mục tiêu (nguyên văn người dùng)

> “Thêm ô grid để cầu hình khu/ô/kệ cho kho cho tường mình”

Hiện trạng đã đọc sơ bộ: đã có 3 tầng `warehouse_zones` (`WarehouseZone`), `warehouse_racks` (`WarehouseRack`), `warehouse_bins` (`WarehouseBin`) với API tạo lẻ zone/rack/bin (`InventoryMasterDataResource` + `MasterDataService`), tab “Vị trí” của drawer kho liệt kê dạng danh sách phẳng. Cần Architect chốt thiết kế lưới cấu hình trực quan (ví dụ lưới khu × kệ × ô/tầng, tạo hàng loạt theo mẫu mã `A-01-01`...), cơ chế lưu (dùng API hiện có hay bổ sung API bulk an toàn/idempotent, validate trùng mã, giới hạn kích thước, audit), đồng bộ URL state, stable ID, i18n, Zero-Emoji, mobile.

## 2. Phạm vi & kiểm chứng

Theo `CONF-S13-005` (AC-S13-005-04) và `DES-DB/API/UI-S13-003/004`; giữ tenant/RLS, không phá dữ liệu cũ, không DDL runtime; backend test PostgreSQL+Redis thật; browser desktop + mobile 390×844. QA kiểm trong `TASK-781`.
