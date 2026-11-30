# BUG-256: Nút điều hướng nổi (32×32) đè lên thanh thước và nằm ngoài vùng trang

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-256` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Lớp phủ editor) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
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

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
