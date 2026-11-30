# BUG-253: Thư viện Kiểu (Styles gallery) — nhãn phụ màu `#d2d0ce` trên nền trắng (1.54:1) và cỡ 9px, không đọc được

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-253` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Typography — Ribbon Home) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/visual/ribbon/home-classic-1440.png`, `word-visual-qa-report.json` (`contrast-low`: `#d2d0ce on #ffffff`, 25 lần; `phases.inspect.styleCards`) |

## 1. Mô tả lỗi & Tác động

- 5 ô kiểu (Thường / Không giãn cách / Tiêu đề lớn / Phụ đề / Tiêu đề 1) đều có nhãn phụ dạng "Calibri, 11" — "Calibri, 28"…
- Nhãn phụ được set `color: #d2d0ce` (styles.css: `.op-rb-style-sub`) trên nền thẻ trắng → **tương phản 1.54:1**, gần như vô hình; cỡ chữ 9px.
- Người dùng không đọc được font/cỡ của từng kiểu → mất thông tin định dạng quan trọng nhất của gallery.

## 2. Các bước tái hiện

1. Mở tài liệu Word ở 1440×900, ribbon Cổ điển, tab Trang chủ.
2. Nhìn nhóm **Kiểu** (5 thẻ) — các dòng "Calibri, 11" mờ gần như không thấy.

## 3. Kết quả mong đợi

- Nhãn phụ tương phản ≥ 4.5:1 (ví dụ `#605e5c` = 5.9:1) và cỡ ≥ 11px.
- Tên kiểu + nhãn phụ không được vượt quá chiều cao thẻ 56 px.

## 4. Nguyên nhân gốc

`styles.css` đặt `.op-rb-style-sub { color: #6b6b6b; font-size: 9.5px }` nhưng rule ghi đè cho ribbon classic dùng `#d2d0ce` và `9px`, phù hợp bảng màu tối (Word dark) chứ không phù hợp nền trắng.

## 5. Hướng sửa đề xuất

Đổi sang token `--op-word-muted` (đã có biến thể sáng/tối) và `font-size: 11px`, giữ `text-overflow: ellipsis`.

## 6. Acceptance Criteria

- [ ] `contrast(#color, #ffffff) ≥ 4.5` cho `.op-rb-style-sub` ở theme sáng; ≥ 4.5 với nền tối ở theme tối.
- [ ] `font-size ≥ 11px`.
- [ ] Không vi phạm `contrast-low` / `font-size-off-scale` cho selector này.

## 7. Kiểm chứng

- Trước sửa: 25 vi phạm `contrast-low` với `#d2d0ce on #ffffff` trong `word-visual-qa-report.json`.
- Sau sửa: `--phase=ribbon` + `--phase=summary`, kỳ vọng 0 vi phạm cho `.op-rb-style-sub`.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
