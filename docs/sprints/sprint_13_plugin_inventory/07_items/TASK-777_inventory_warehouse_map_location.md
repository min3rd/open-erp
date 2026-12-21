# [TASK-777] Feature (mục 3) — Vị trí kho trên bản đồ (Leaflet/OSM), tìm kiếm/pick tọa độ, lưu DB

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-777 / Task Feature / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified** — QA `TR-S13-001` 8.1 §19 `R5-F03` 15/15 Pass + 14 API checks (giới hạn OSM online Not Run do DNS môi trường, offline fallback Pass); PM gate `REV-S13-006` Owner-directed |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect`, `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 |
| depends_on / blocks / parent | `TASK-772`, `TASK-773`, `TASK-774`, `TASK-779` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mục tiêu (nguyên văn người dùng)

> “Thông tin kho thêm option vị trí trên bản đồ, dùng leaflet, arcgis, open street map để hiển thị và pick vị trí hoặc tìm vị trí”

Hiện trạng đã đọc sơ bộ: `warehouses` (`Warehouse.java`, migration `V12.10.0__inventory_module_schema.sql`) chưa có trường tọa độ/địa chỉ; `inventory-warehouse-drawer.component.*` chưa có mục bản đồ. Hướng sơ bộ cần Architect chốt: thêm cột nullable tọa độ (lat/lng) + địa chỉ (nếu cần) qua migration Flyway mới trong `src/backend/src/main/resources/db/migration/` (không sửa migration cũ, giữ Entity Registry `module_key=inventory`, tenant/RLS); API cập nhật/đọc trường mới additive đúng 4 khuôn mẫu; UI dùng Leaflet + tile OpenStreetMap (cân nhắc “hạn chế tối đa thư viện thứ 3”, bundle same-origin `/modules/inventory/main.js`, fallback khi offline/không có mạng, không phá bundle/lazy load); tìm kiếm địa chỉ (Nominatim/OSM hoặc nhập tọa độ) với cấu hình URL config-driven; pick bằng click/kéo marker; ghi chú CSP/network trong deployment guide; 100% i18n, Zero-Emoji, stable ID.

## 2. Phạm vi & kiểm chứng

Theo `CONF-S13-005` (AC-S13-005-03) và `DES-DB-S13-004`/`DES-API-S13-004`/`DES-UI-S13-003`; backend test PostgreSQL+Redis thật; browser desktop + mobile 390×844; kiểm lưu/đọc lại tọa độ, tenant isolation, kho không có tọa độ hiển thị trạng thái rỗng hợp lý. QA kiểm trong `TASK-781`.
