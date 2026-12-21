# [TASK-776] Feature (mục 2) — Màn tổng quan bố cục theo vai (quản lý ưu tiên số liệu; vận hành ưu tiên nút lớn highlight)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-776 / Task Feature / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified** — QA `TR-S13-001` 8.1 §19 `R5-F02` 11/11 Pass (FIX1 `BUG-768` Verified — Done); PM gate `REV-S13-006` Owner-directed |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect`, `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 |
| depends_on / blocks / parent | `TASK-772`, `TASK-773`, `TASK-774` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mục tiêu (nguyên văn người dùng)

> “Màn tổng quan cần thay đổi layout bố cục các chức năng riêng cho từng role. Người quản lý thì ưu tiên số liệu còn các nhân viên vận hành phải ưu tiên các nút chức năng và nút chức năng phải to và highlight hơn để dễ sử dụng”

Hiện trạng đã đọc sơ bộ: `inventory-home-screen.component.*` có toolbar, warehouse picker và các khối tổng quan/KPI/quick actions; cần BA/Architect xác định ma trận vai (V1–V4) ↔ layout, thứ tự ưu tiên, touch target `>=40px`, màu highlight từ token `@shared/enums` (`ColorVariant`/`SizeVariant`/`ShapeVariant`), i18n 100%, stable ID.

## 2. Phạm vi & kiểm chứng

Theo `CONF-S13-005` (AC-S13-005-02) và `DES-UI-S13-003`; kiểm cả 4 vai + vai phủ định, desktop + mobile 390×844, F5/Back/Forward giữ trạng thái URL. QA kiểm trong `TASK-781`.
