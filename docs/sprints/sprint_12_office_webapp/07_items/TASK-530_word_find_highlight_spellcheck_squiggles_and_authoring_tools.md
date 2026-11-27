# TASK-530: Hoàn thiện Tìm & Thay thế, Gạch chân Chính tả trên trang, Đầu/Chân trang, Chú thích, Công thức & Immersive Reader

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-530` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task (Authoring Tools & Review Experience) |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mục tiêu

Hoàn thiện các công cụ biên tập & rà soát nâng cao của Word Web vốn mới dừng ở mức panel cơ bản hoặc thiếu phần hiển thị trực quan trực tiếp trên trang tài liệu.

## 2. Phạm vi chi tiết

| Tính năng | Hiện trạng | Mục tiêu hoàn thiện |
| :--- | :--- | :--- |
| Tìm kiếm & Thay thế (`word-find.ts`, `office-webapp.component.ts:9051`) | Tô nền cả `<p>`, nhảy bỏ qua mọi kết quả trong bảng, tự `trim()` từ khóa | Tô highlight đúng **chuỗi con khớp** (và nổi bật kết quả hiện hành), tìm & cuộn tới đúng **ô bảng** (`[data-cell-block]`), mở rộng tìm vào Header/Footer, Footnote/Endnote, TextBox, Nested Table; hỗ trợ tìm khoảng trắng kép |
| Kiểm tra chính tả & ngữ pháp (`word-spell.ts`) | Không có gạch sóng đỏ/xanh trên trang, không gợi ý trong menu chuột phải, bỏ qua toàn bộ bảng | Vẽ gạch chân gợn sóng đỏ/xanh trực tiếp tại từ sai trên trang (CSS/SVG text-decoration), tích hợp danh sách từ gợi ý sửa nhanh ở top Context Menu chuột phải, quét cả ô bảng/đầu-chân trang/chú thích và mở rộng từ điển/quy tắc tiếng Việt & tiếng Anh |
| Đầu trang & Chân trang (`word-section.ts`, `office-webapp.component.ts:5084`) | Chỉ sửa được 1 dòng text thuần (tước `\n`, bỏ ảnh/bảng/căn 3 vùng) | Hỗ trợ nhiều đoạn văn bản định dạng (Đậm/Nghiêng/Căn Trái-Giữa-Phải), 3 vùng Tab chuẩn Header/Footer và giữ ảnh/bảng có sẵn trong XML |
| Chú thích cuối trang / văn bản (`word-notes.ts`) | Chỉ xem và xóa, không sửa nội dung sau khi chèn | Cho phép click sửa nội dung Footnote/Endnote trực tiếp trong vùng cuối trang hoặc trong panel và lưu đồng bộ vào `footnotes.xml`/`endnotes.xml` |
| Công thức (`word-equation.ts`, `office-webapp.component.ts:6727`) | 5 mẫu form cứng, công thức mới chèn hiện text thô `a/b`, ẩn nếu đoạn đã có công thức XML | Bổ sung bộ nhập ký hiệu/mẫu toán học trực quan (LaTeX/OMML phổ biến), render công thức mới chèn ngay dạng MathML chuẩn, sửa lại `equationsFor` để không che khuất công thức mới và hỗ trợ chỉnh sửa công thức sẵn có |
| `Immersive Reader` | Chỉ là CSS phóng chữ 18px (`styles.css:1198`) | Thêm thanh công cụ Immersive Reader chuyên biệt: chỉnh Cỡ chữ, Giãn khoảng cách văn bản, Đổi Phông chữ, Chủ đề màu nền (Trắng/Sepia/Tối), Line Focus (1/3/5 dòng) và Đọc văn bản (`SpeechSynthesis` client-side, tắt an toàn nếu trình duyệt không hỗ trợ) |

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: Tìm chữ trong ô bảng cuộn tới đúng ô và tô sáng chính xác cụm từ khớp (không tô cả đoạn); nút Prev/Next di chuyển lần lượt qua từng match.
- **AC-2**: Chuột phải lên từ sai chính tả hiện gợi ý sửa 1-click; gõ sửa trong bảng được quét chính tả.
- **AC-3**: Sửa văn bản chú thích Footnote/Endnote và Header nhiều dòng có in đậm lưu thành công qua `saveDocx` -> `parseDocx`.
- **AC-4**: Công thức mới chèn hiển thị ngay bằng MathML cả trên đoạn trống lẫn đoạn đã có công thức khác; `Immersive Reader` có thanh tùy chỉnh hoạt động độc lập, không lỗi console.


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Hoàn thiện tìm & tô sáng cụm từ khớp trong bảng kèm điều hướng Prev/Next; chuột phải/popover gợi ý chính tả & quét cả bảng; lưu ghi chú Footnote/Endnote & Header nhiều dòng đậm qua `saveDocx -> parseDocx`; cập nhật phương trình MathML trong đoạn trống/có sẵn & Immersive Reader hoạt động độc lập.
- **Kiểm chứng**: Smoke `TASK-530 double-space find, table spell fix, MathML equation update, rich HF & editable note persist` PASS (**568/568**); `qa-word-web-365-parity.mjs` (`findReplaceCheck`) & `qa-word-authoring-e2e.mjs` exit `0`, `0` lỗi console. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
