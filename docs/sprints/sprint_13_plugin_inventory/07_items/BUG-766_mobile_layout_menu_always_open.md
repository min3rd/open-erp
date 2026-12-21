# [BUG-766] (Mục 10) Mobile: menu của layout luôn mở, đẩy hết nội dung xuống dưới

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-766 / Bug responsive layout Core/shared (trong scope đã duyệt) / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **High** / **Verified — Done** — QA 8.1 `R5-F11` 14 Pass + 1 Blocked platform layout mobile; FIX1 `BUG-767/773/774/775` Verified — Done; settings mobile Pass (PM gate `REV-S13-006` Owner-directed) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `486e18f5` |
| depends_on / blocks / parent | `TASK-773`/`TASK-774` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mô tả (nguyên văn người dùng)

> “Ở mobile đang lỗi là menu của layout đang luôn mở, đẩy hết nội dung xuống dưới”

Hiện trạng đã đọc sơ bộ: `src/frontend/web/src/app/features/settings/settings-layout.component.html` luôn render `<aside>` rail (`@if (navRail())`) khi layout là rail (mặc định trái/phải) và chỉ đổi `lg:flex-row`; dưới breakpoint `lg` aside vẫn hiển thị đầy đủ theo `flex-col` phía trên `<main>`, đẩy nội dung xuống dưới (menu “luôn mở”). Ngoài ra `platform-layout.component.html` cũng render aside phía trên main trên mobile; cần kiểm cả inventory mobile nav (`?nav=1`) không bị kẹt. Hướng sửa: trên mobile menu phải ở dạng off-canvas/drawer mở bằng nút (như Topbar hamburger), đóng khi chọn mục/backdrop/Esc, không chiếm chỗ khi đóng; giữ route-driven state nếu áp dụng (`?nav=1`), desktop giữ nguyên hành vi.

## 2. Kiểm chứng

Theo `DES-UI-S13-003`; QA kiểm mobile 390×844 (và desktop 1440×1000 không hồi quy): mặc định menu đóng, nội dung bắt đầu sát topbar; mở/đóng menu bằng nút, chọn mục đóng menu và điều hướng đúng; F5/Back/Forward giữ trạng thái; `overflow=0`, touch `>=40px`; kiểm ở `/settings/apps/inventory/*` và các màn settings/platform. Xác nhận trong `TASK-781`.


## PM closure — 2026-12-19

- QA 8.1 `R5-F11` 14 Pass + 1 Blocked platform layout mobile; FIX1 `BUG-767/773/774/775` Verified — Done; settings mobile Pass. PM gate `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending); không commit/push.
