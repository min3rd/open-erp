# [TASK-775] Feature (mục 1) — Phân tầng, phân nhóm tab & điều hướng inventory

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-775 / Task Feature / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified** — QA `TR-S13-001` 8.1 §19 `R5-F01` 20/20 Pass (FIX1 `BUG-769` aria Verified — Done); PM gate `REV-S13-006` Owner-directed |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect`, `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 |
| depends_on / blocks / parent | `TASK-772`, `TASK-773`, `TASK-774` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mục tiêu (nguyên văn người dùng)

> “Tab hiển thị chưa hợp lý, cần phân tầng, phân nhóm rõ ràng”

Hiện trạng đã đọc sơ bộ: `inventory-nav.component.ts` đã có 5 nhóm tác vụ trên desktop nhưng hiển thị phẳng theo hàng nút; tab trong data-view dùng `app-tab-strip` một tầng; cần BA/Architect chốt cấu trúc phân tầng/nhóm (điều hướng chính + tab nội màn) trước khi code.

## 2. Phạm vi & kiểm chứng

Theo `CONF-S13-005` (AC-S13-005-01) và `DES-UI-S13-003`; giữ route-driven state, stable ID (không đổi ID canonical QA cũ), 100% i18n, Zero-Emoji, desktop + mobile 390×844, 0 overflow. QA kiểm trong `TASK-781` / `TR-S13-001` canonical.
