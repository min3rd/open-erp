# BUG-260: Màn hình bắt đầu — vùng trống lớn, subtitle dài liệt kê 11 phần mở rộng, status bar chỉ còn "Thu phóng 100%"

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-260` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Bố cục màn hình bắt đầu) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | `TASK-536` (thay chuỗi dài bằng icon + tooltip) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/visual/states/start-screen-1440.png`, `.../mobile/start-screen-390.png` |

## 1. Mô tả lỗi & Tác động

Ở 1440×900 màn hình bắt đầu chỉ chiếm **~340 / 900 px** chiều cao; phần còn lại là nền trơn → bố cục mất cân bằng, cảm giác "trang chưa làm xong".

Ba chi tiết gây nhiễu:
1. Subtitle thẻ đầu: *"Mở hoặc kéo-thả tệp .docx, .doc, .dotx, .rtf, .odt, .xml, .xlsx, .csv, .pptx, .pdf"* — chuỗi dài liệt kê phần mở rộng, vi phạm quy chuẩn §6 (dùng icon + tooltip thay subtitle dài).
2. Status bar dưới cùng chỉ hiển thị **"Thu phóng 100%"** khi chưa có tài liệu → thông tin vô nghĩa (không có gì để thu phóng).
3. Header màn hình bắt đầu không có logo/nhận diện như shell Word (titlebar có logo "W"), tạo hai phong cách chrome khác nhau giữa start và editor.

## 2. Các bước tái hiện

1. Mở app ở trạng thái chưa có tài liệu (1440×900).
2. Quan sát bố cục + status bar.

## 3. Kết quả mong đợi

- Nội dung start screen dùng hết chiều cao hợp lý (danh sách gần đây, mẫu tài liệu) hoặc căn giữa theo khối.
- Không subtitle dài; thông tin định dạng nằm trong tooltip của nút "Mở tệp từ máy".
- Ẩn status bar zoom khi `doc() == null`.

## 4. Nguyên nhân gốc

`.op-start` không có chiều cao tối thiểu/không có khối "gần đây"; status bar render vô điều kiện; subtitle lấy trực tiếp từ danh sách MIME.

## 5. Hướng sửa đề xuất

- Thêm khối "Gần đây" (dùng `openerp.office.recent.v1` đã có) để lấp khoảng trống.
- Chuyển danh sách phần mở rộng vào tooltip; ẩn zoom khi chưa có tài liệu.

## 6. Acceptance Criteria

- [ ] Không còn subtitle dài trên thẻ mở tệp; tooltip chứa danh sách định dạng (đã i18n).
- [ ] Status bar không hiển thị zoom khi `doc() == null`.
- [ ] Khoảng trống dưới nội dung < 40% chiều cao viewport ở 1440×900.

## 7. Kiểm chứng

- Trước sửa: `states/start-screen-1440.png`.
- Sau sửa: chạy `--phase=states` và so ảnh.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
