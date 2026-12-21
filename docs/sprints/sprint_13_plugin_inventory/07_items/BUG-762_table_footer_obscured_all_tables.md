# [BUG-762] (Mục 6a) Footer tất cả các bảng bị che/không hợp lý

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-762 / Bug UI shared/layout (trong scope đã duyệt) / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **High** / **Verified — Done** — QA 8.1 `R5-F06` 23 Pass + 1 Blocked platform screens; residual `BUG-771` Verified — Done, consumer 6 module Pass (PM gate `REV-S13-006` Owner-directed) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `486e18f5` |
| depends_on / blocks / parent | `TASK-773`/`TASK-774` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mô tả (nguyên văn người dùng)

> “Tất cả các bảng đang để footer không hợp lý, tất cả đều đang bị che.”

Hiện trạng code đã đọc sơ bộ: shared `app-table` (`src/frontend/shared/components/table/table.component.html`) render `<table>` chỉ có `thead`/`tbody`, không có `tfoot`; footer thật là `app-pagination` đặt ngoài vùng cuộn ở data-view. Có dấu hiệu layout chiều cao chuỗi flex (host → screen → data-view → scroll → footer) và/hoặc `main`/`h-screen` overflow làm footer bị che, đặc biệt mobile 390×844 và các màn dùng shared table khác ngoài inventory. Phải sửa theo rule `ui_ux_standards.md` §7.2: cố định Header & Footer, chỉ scroll content; áp dụng cho **tất cả bảng** (shared + layout), không chỉ riêng màn inventory.

## 2. Kiểm chứng

Theo `DES-UI-S13-003`; QA kiểm tối thiểu: inventory data-view, bảng shared ở các màn settings/platform, desktop 1440×1000 + mobile 390×844: footer luôn hiển thị đủ, không bị thanh khác che, `overflow` trang = 0, F5/Back/Forward giữ trang/kích thước trang. QA xác nhận trong `TASK-781`.


## PM closure — 2026-12-19

- QA 8.1 `R5-F06` 23 Pass + 1 Blocked platform screens; residual `BUG-771` Verified — Done, consumer 6 module Pass. PM gate `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending); không commit/push.
