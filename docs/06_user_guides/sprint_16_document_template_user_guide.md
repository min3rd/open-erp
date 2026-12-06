# Hướng dẫn sử dụng — Document Template Studio (Sprint 16)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phiên bản | UG-S16-001 / 1.2 |
| Ngày | 2026-12-06 |
| Đối tượng | Quản trị viên doanh nghiệp, nhân sự thiết kế mẫu in, kế toán/thủ kho in chứng từ |
| Đường dẫn | Menu Cài đặt → Ứng dụng → **Thiết kế & Kết xuất Tài liệu** (`/settings/apps/document-template`) |

---

## 1. Tổng quan

Plugin dùng thanh điều hướng ngang cố định và gồm 5 khu vực:

| Tab | Chức năng |
| :--- | :--- |
| **Kho mẫu** | Danh sách mẫu theo phân hệ/phạm vi; tạo, nhân bản, mở Studio, trình duyệt, duyệt, lưu trữ, kiểm toán |
| **Lịch sử xuất** | Bản phát hành PDF/DOCX/XLSX/HTML, SHA-256, tải xuống, thu hồi |
| **Email** | Nhật ký gửi đối tác/khách hàng, xem nội dung, gửi lại |
| **Hàng loạt** | Gộp PDF / nén ZIP nhiều chứng từ, tải kết quả |
| **Cài đặt** | Kênh email, chính sách SoD, thương hiệu (logo/con dấu), form tham số |

![Kho mẫu Desktop](../../sprints/sprint_16_plugin_document_template/08_testing/evidence/flow-01-template-registry.png)

*Hình 1 — Kho mẫu: tìm kiếm/lọc, nút **Thiết kế** trên từng dòng và bảng cố định Header/Footer. Bấm vào dòng để mở drawer chi tiết; bấm **Cột hiển thị** để ẩn/hiện và đổi thứ tự cột.*

---

## 2. Tạo mẫu mới

1. Mở tab **Kho mẫu** → bấm **Mẫu mới**.
2. Điền nhóm **Mẫu**: **Mã mẫu** (chữ hoa, số, `_`), **Tên mẫu**, **Phân hệ**, **Loại chứng từ**.
3. Chọn **Chế độ thiết kế**:
   - `VISUAL_PRINT` — thiết kế trực tiếp trên khổ giấy.
   - `OFFICE_FILE` — tải lên `.docx`/`.xlsx` và có thể sửa online qua Office WebApp khi hạ tầng sẵn sàng.
   - `VISUAL_LABEL` — tem nhãn kích thước mm.
4. Chọn **Khổ giấy**, **Phạm vi** (`TENANT` hoặc `BRANCH`), **Ngôn ngữ** → **Lưu**.
5. Hệ thống mở Studio với phiên bản `v1 DRAFT`.

---

## 3. Studio thiết kế

![Studio Desktop](../../sprints/sprint_16_plugin_document_template/08_testing/evidence/flow-03-studio-design.png)

*Hình 2 — Studio 3 vùng: panel trái **Thành phần/Lớp** hoặc **Nguồn dữ liệu**, canvas ở giữa, panel phải **Xem trước PDF/Thuộc tính**. Thanh trên cùng giữ phiên bản và các thao tác Lưu nháp, Kiểm tra, Trình duyệt.*

### 3.1. Kéo-thả hoặc nhấn để thêm phần tử

- Panel trái → tab **Thành phần** gồm: **Văn bản**, **Trường dữ liệu**, **Bảng lặp dòng**, **Hình ảnh**, **Chữ ký**, **Mã vạch/QR**, **Đường kẻ**, **Ngắt trang**.
- Kéo một mục vào vùng **BODY** của trang, hoặc **nhấn vào mục** để thêm nhanh vào cuối trang.
- Kéo phần tử trên canvas để di chuyển; kéo tay nắm góc dưới-phải để đổi kích thước.
- Danh sách **Lớp** bên dưới hiển thị phần tử theo Đầu trang / Thân trang / Chân trang; nhấn một dòng để chọn phần tử.
- Chọn phần tử → panel phải tự chuyển sang tab **Thuộc tính** để chỉnh X/Y, rộng/cao, cỡ chữ, căn lề, nội dung/biến, in đậm, lặp tiêu đề bảng.

### 3.2. Chèn biến trộn

1. Ở panel trái → tab **Nguồn dữ liệu**, chọn nguồn (ví dụ `employee`).
2. Bấm vào tên trường để **sao chép** thẻ, ví dụ `{{employee.full_name}}`.
3. Dán vào nội dung văn bản hoặc ô **Biến trộn** của phần tử.
4. Nguồn `MANY` có nút **sao chép khối lặp**:
   `{{#each employee_assignments}}...{{this.job_title}}...{{/each}}`.

### 3.3. Thêm nguồn dữ liệu (Data Source Designer)

1. Mở tab **Nguồn dữ liệu** của Studio → bấm **+ Thêm nguồn**, hoặc bấm **Quản lý** ở panel trái → drawer 5 bước.
2. **Chọn nguồn**: Nhân viên, Quá trình công tác, Chi nhánh, Phản hồi biểu mẫu, Tệp đính kèm, Lịch sử duyệt, Tham số in, Trường tính toán.
3. **Định danh**: đặt `source_key` (snake_case), chọn `ONE`/`MANY`.
4. **Ánh xạ trường**: đặt alias hiển thị, chọn formatter (`formatCurrency`, `formatDate`, `num2words_vi`, `VietQR`...).
5. **Liên kết & giới hạn**: `INNER/LEFT`, khoá nguồn/đích, số dòng tối đa, timeout, nguồn bắt buộc, xử lý thiếu dữ liệu.
6. **Kiểm tra**: xem diagnostics và 20 dòng dữ liệu mẫu → **Lưu**. Dùng **Tiếp tục** ở chân drawer để sang bước kế tiếp; chọn nguồn ở bước 1 không tự nhảy bước.

![Data Source Designer](../../sprints/sprint_16_plugin_document_template/08_testing/evidence/flow-05-source-designer-step1.png)

*Hình 3 — Data Source Designer: chọn nguồn từ catalog thật, badge ONE/MANY và trạng thái khả dụng.*

> Nguồn `WORKFLOW` chỉ khả dụng khi named-query được allowlist trong manifest plugin nguồn; nếu chưa, UI hiển thị **Chưa khả dụng**.

### 3.4. Xem trước & lưu

- Panel phải → tab **Xem trước PDF** cập nhật ngay khi bạn sửa layout.
- Nhập **ID chứng từ mẫu** (UUID) để xem dữ liệu thật; để trống dùng dữ liệu mẫu.
- Đổi zoom `40/50/60/75/100/125/150%`; mặc định 40% để thấy toàn trang trong panel. Bấm **PDF** để tải bản xem trước.
- Bấm **Lưu nháp** thường xuyên; nhãn **Có thay đổi chưa lưu** xuất hiện cạnh tên mẫu. Phiên bản `PUBLISHED` không sửa trực tiếp; bấm **Phiên bản mới**.
- Tab, nguồn đang chọn, bước drawer, zoom và ID chứng từ đều nằm trên URL; F5 hoặc Back/Forward giữ nguyên trạng thái.
- **Kiểm tra** chạy validator biến + nguồn dữ liệu; **Trình duyệt** gửi duyệt phát hành.

### 3.5. Ẩn/hiện panel, tối ưu diện tích

- Góc phải hàng tab Studio có 3 nút: **ẩn/hiện panel trái**, **ẩn/hiện panel phải**, **chế độ tập trung**.
- Ẩn panel trái để canvas rộng hơn; ẩn panel phải khi chỉ cần thiết kế, không cần xem trước/thuộc tính.
- **Chế độ tập trung** ẩn cả hai panel và tự tăng zoom canvas lên 75%; thoát chế độ này trả lại zoom trước đó.
- Khi một panel bị ẩn, một dải mỏng ở mép màn hình vẫn hiển thị để mở lại; trạng thái panel nằm trên URL (`left=0`, `right=0`) nên F5/Back/Forward giữ nguyên.
- Có thể đổi tab **Thành phần/Nguồn dữ liệu** ở panel trái và **Xem trước PDF/Thuộc tính** ở panel phải mà không mất trạng thái ẩn/hiện.

---

## 4. Phát hành & phê duyệt

- Người thiết kế bấm **Trình duyệt** → phiên bản chuyển `PENDING_APPROVAL`.
- Người duyệt có quyền `doctpl:template:approve` mở Context Menu → **Duyệt phát hành**.
- Mặc định `SoD ENFORCED`: người tạo không được tự duyệt. Nếu tenant chỉ có 1 người duyệt, quản trị có thể bật `RELAXED_SINGLE_APPROVER` tại **Cài đặt → Chính sách SoD** kèm lý do (lưu audit).

---

## 5. In / Xuất / Gửi email

Từ màn hình chứng từ có gắn slot `core.document.print-actions`:

1. Bấm **In / Xuất tài liệu**.
2. Chọn mẫu, định dạng `PDF/DOCX/XLSX`, xem trước.
3. Bấm **Tải xuống** hoặc chuyển tab **Gửi email**, nhập người nhận/nội dung và gửi.

Bản in lần đầu là `ORIGINAL`; lần in lại là `COPY #N`. Chứng từ nháp/chờ duyệt có watermark tương ứng trên PDF.

---

## 6. Xác thực QR bản giấy

- Mỗi PDF có thể gắn mã QR `dtv1...`.
- Mở `/document-template/verify/:token` hoặc tab xác thực, dán mã để đối chiếu.
- Kết quả: **Hợp lệ** (xanh), **Đã bị sửa đổi/Nguồn đã hủy** (đỏ), **Đã thu hồi/Mã không hợp lệ** (xám/vàng).

---

## 7. Mobile

- Mobile chỉ đọc danh sách mẫu, nguồn dữ liệu và preview; không mở canvas thiết kế.
- Bảng cuộn trong vùng nội dung, cột có thể ẩn/hiện; chạm dòng để mở **Action Sheet** thay chuột phải.
- Xác thực QR và gửi email nhanh hỗ trợ touch target `>= 40px`.

---

## 8. Câu hỏi thường gặp

| Tình huống | Cách xử lý |
| :--- | :--- |
| Nút **Lưu nháp** báo phiên bản immutable | Mẫu đã phát hành; bấm **Phiên bản mới** rồi sửa |
| Không thấy mẫu ở màn hình chứng từ | Kiểm tra mẫu đã `PUBLISHED`, đúng `entity_type`, đúng chi nhánh/ngôn ngữ |
| Nguồn dữ liệu báo `STALE`/`SCHEMA_MISMATCH` | Mở Data Source Designer → **Kiểm tra tất cả** để pin lại schema |
| Email chỉ tới `SENT/FAILED`, không có `BOUNCED` | Cần cấu hình Provider Webhook (SendGrid/SES/Mailgun/Postmark) thay SMTP thường |
| Ảnh/logo không hiện trong PDF | Kiểm tra `logo_url` là data URL hoặc URL ảnh công khai; cấu hình brand asset |
| PDF tiếng Việt lỗi font | Cấu hình `DOCTPL_PDF_FONT_PATH` trỏ tới TTF Unicode (Noto/DejaVu/Arial) |
MD
echo user guide written