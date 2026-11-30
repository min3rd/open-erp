# BUG-256: Nút điều hướng nổi (32×32) đè lên thanh thước và nằm ngoài vùng trang

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-256` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Lớp phủ editor) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Open` (ghi nhận, chưa sửa) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/visual/ribbon/home-classic-1440.png` (góc trái dưới ribbon), `word-visual-qa-report.json` → `phases.inspect.leftEdge` |

## 1. Mô tả lỗi & Tác động

- `button.op-nav-float-btn` nằm ở **(14, 203)** kích thước **32×32**, trong khi `.op-word-ruler-bar` chiếm **y 191..209** → nút nổi **che mất đầu trái của thước** (vùng mốc 0 và nút loại tab).
- Nút nằm ngoài mép trang (page bắt đầu x = 312) nên trông như một điều khiển "lạc" giữa vùng canvas trống; ở ảnh mobile nó cũng đè lên vùng thước.
- Người dùng dễ bấm nhầm khi muốn kéo mốc lề trên thước.

## 2. Các bước tái hiện

1. 1440×900, mở tài liệu, bật thước.
2. Quan sát góc trái phía trên trang: nút nổi (icon bảng/điều hướng) chồng lên thanh thước.

## 3. Kết quả mong đợi

- Nút điều hướng nằm trong rail trái hoặc thanh công cụ riêng, **không phủ lên thước/trang**.
- Nếu buộc phải nổi, phải có `z-index` dưới thước hoặc đặt ngoài vùng `canvas-col` (ví dụ y ≥ 215).

## 4. Nguyên nhân gốc

`.op-nav-float-btn { position: absolute; top: …; left: 14px }` đặt theo editor, không tính tới chiều cao thanh thước (18 px) hiện nằm cùng mốc `y = 191`.

## 5. Hướng sửa đề xuất

Đặt `top` theo `rulerBottom + 8px` khi thước bật, hoặc chuyển nút vào `.op-titlebar`/rail trái.

## 6. Acceptance Criteria

- [ ] `rect(.op-nav-float-btn)` ∩ `rect(.op-word-ruler-bar)` = ∅ ở 1440/1280/1024/390.
- [ ] Nút vẫn mở/đóng nav pane bằng chuột và chạm.

## 7. Kiểm chứng

- Trước sửa: `phases.inspect.leftEdge` chứa `BUTTON.op-nav-float-btn at 14,203 32x32` cùng `.op-word-ruler-bar at 0,191 1440x18`.
- Sau sửa: chạy `--phase=inspect`, kỳ vọng không còn giao nhau.
