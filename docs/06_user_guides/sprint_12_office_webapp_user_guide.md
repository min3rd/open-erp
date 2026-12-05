# Sprint 12 — Office WebApp: Xem & Sửa tệp Office, Trình xem PDF trên trình duyệt

| Trường | Giá trị |
| :--- | :--- |
| Mã tài liệu | UG-S12-001 |
| Sprint | 12 — Plugin `office-webapp` |
| Đối tượng | Người dùng nghiệp vụ, Tenant Admin |
| Phiên bản / ngày | 1.0 / 2026-12-03 |
| Phạm vi | Word (`.docx/.doc/.rtf/.odt/.xml`), Excel (`.xlsx/.csv/.xls`), **PDF**, Mobile Ionic read-only |
| Ngoài phạm vi | PowerPoint tạm dừng theo yêu cầu chủ dự án ngày 2026-12-03 |

> Ảnh minh họa trong tài liệu được chụp từ build Sprint 12 trên Chromium/Edge, không dùng ảnh của Microsoft.

---

## 1. Mở Office WebApp

1. Đăng nhập ERP bằng tài khoản tenant có quyền dùng plugin `office-webapp`.
2. Mở **Plugin Office** từ app launcher hoặc vào đường dẫn `/office` của Web.
3. Màn hình bắt đầu hiển thị 4 nhóm: Word, Excel, PowerPoint (tạm dừng), PDF.
4. Chọn **Mở tệp từ máy** và chọn tệp, hoặc kéo-thả tệp vào màn hình.

Tệp được xử lý **hoàn toàn trên trình duyệt**. Nội dung tệp không được tải lên máy chủ khi bạn chỉ mở và xem cục bộ.

---

## 2. Trình xem PDF

### 2.1. Mở và điều hướng

1. Chọn thẻ **PDF** ở màn hình bắt đầu, hoặc mở tệp `.pdf` trực tiếp.
2. Thanh công cụ PDF hiển thị: số trang, Trang trước/Sau, Thu phóng, **Vừa chiều rộng**, **Xoay**, **Tìm kiếm**, **Toàn màn hình**, **In**.
3. Nhập số trang vào ô trang để nhảy nhanh; nút trước/sau chuyển từng trang.
4. Ảnh thu nhỏ bên trái cho phép bấm để nhảy trang; thanh cuộn thumbnail tải dần theo nhu cầu.

![Trình xem PDF desktop](assets/sprint_12/pdf-desktop-1440.png)

### 2.2. Thu phóng, vừa chiều rộng, xoay và toàn màn hình

- Nút `−` / `+` đổi mức thu phóng 50–200%. Canvas được vẽ lại ở độ phân giải thiết bị nên không bị mờ.
- **Vừa chiều rộng** tự chọn mức thu phóng để toàn bộ bề rộng trang nằm trong vùng đọc.
- **Xoay** xoay trang 90° mỗi lần; vùng đọc và lớp văn bản xoay theo, vẫn giữ đúng trang hiện tại.
- **Toàn màn hình** mở chế độ đọc toàn màn hình; nhấn `Esc` để thoát.
- **In** in đúng trang đang xem; thanh công cụ, thumbnail và annotation được ẩn khi in.

![Xoay trang PDF](assets/sprint_12/pdf-rotate-1440.png)

### 2.3. Chọn và sao chép văn bản

Lớp văn bản trong suốt phủ đúng vị trí từng dòng. Bạn có thể:
- Bôi đen văn bản trên trang và `Ctrl+C` để sao chép.
- Giữ nguyên dấu tiếng Việt (`ă â ê ô ơ ư đ`, dấu thanh) khi dán sang ứng dụng khác.
- PDF dạng ảnh scan không có lớp văn bản vẫn hiển thị bình thường; khi tìm kiếm, ứng dụng báo **“Tài liệu không có lớp văn bản”**.

### 2.4. Tìm kiếm trong PDF

1. Bấm **Tìm kiếm** hoặc `Ctrl+F`.
2. Nhập từ khóa; ứng dụng liệt kê kết quả kèm số trang và ngữ cảnh, đồng thời tô sáng các đoạn khớp trên trang.
3. Dùng nút kết quả trước/sau hoặc `Enter` / `Shift+Enter` để di chuyển giữa các kết quả.
4. Không có kết quả: hiển thị **“0 kết quả”**.

![Tìm kiếm trong PDF](assets/sprint_12/pdf-search-1440.png)

### 2.5. Chú thích PDF

Thanh công cụ chú thích gồm:
- **Highlight**: kéo chuột trên vùng cần đánh dấu.
- **Bút**: vẽ nét tự do.
- **Ghi chú**: bấm vị trí, nhập nội dung và chọn **Thêm ghi chú**.
- **Tẩy**: bấm vào chú thích để xóa.
- **Màu**: chọn màu cho highlight/bút/ghi chú.
- **Xóa trang**: xóa toàn bộ chú thích của trang hiện tại.
- **Xuất kèm chú thích**: tải một bản PDF mới có nhúng dữ liệu chú thích `%OPENERP-ANNOTATIONS`.

Chú thích được lưu cục bộ theo tên tệp và kích thước, tự khôi phục khi mở lại tệp.

![Chú thích PDF](assets/sprint_12/pdf-annotation-1440.png)

### 2.6. Tải xuống và lưu trữ ERP

- **Xuất** / **Tải về bản sao** trả đúng bytes gốc của tệp PDF, không re-encode.
- **Lưu vào ERP** tạo phiên bản mới trong kho tài liệu của tenant; cần quyền ghi trên tài liệu.
- Tệp PDF có mật khẩu/mã hóa bị từ chối với mã `OFFICE_ENCRYPTED_FILE_UNSUPPORTED` và nút chọn tệp khác.

### 2.7. PDF có hình ảnh

Trình xem hỗ trợ ảnh JPEG (DCTDecode) và ảnh nén Flate (RGB/Gray/Indexed), kể cả ảnh mặt nạ (`ImageMask`) và kênh alpha (`SMask`).

![PDF có hình ảnh](assets/sprint_12/pdf-image-1440.png)

### 2.8. Mở tệp trong hệ thống bằng tab mới

Khi plugin Office được tenant kích hoạt:

1. Tại màn hình bắt đầu, chọn **Tất cả tệp trong hệ thống** (hoặc mở `/settings/apps/office-webapp?drawer=erp`).
2. File Hub liệt kê toàn bộ tài liệu Office của tenant với tìm kiếm, lọc loại tệp, sắp xếp, ẩn/hiện/thứ tự cột và phân trang; trạng thái được giữ trên URL.
3. **Nhấn một dòng** hoặc nút mở: tệp nạp vào **editor hiện tại** và File Hub tự đóng; bản nháp chưa lưu vẫn được hỏi trước khi thay tài liệu.
4. Menu chuột phải có **Mở** (tại tab hiện tại) và **Mở trong tab mới** – chỉ “Mở trong tab mới” mới tạo tab trình duyệt mới.
5. Tài liệu trong plugin Nhân sự (Hồ sơ nhân viên → Tài liệu) dùng component tệp dùng chung: nút mở Office và tải xuống **chỉ hiển thị icon**, rê chuột để xem tooltip; nút mở Office chỉ hiện khi plugin Office đã kích hoạt và tệp là Word/Excel/PDF.
6. Mọi liên kết tệp Office cùng origin trong hệ thống (Word/Excel/PDF/CSV) cũng được mở bằng Office trong tab mới thay vì tải xuống; liên kết bên trong plugin đã có hành vi riêng được giữ nguyên.

![File Hub toàn hệ thống](assets/sprint_12/office-file-hub-1440.png)

![Tệp mở trong tab mới](assets/sprint_12/office-new-tab-1440.png)

> Tab mới dùng deep-link `?docId=&version=`; không gọi API của plugin khác. Tệp từ plugin nguồn dùng `?fileUrl=&fileName=` cùng origin (signed URL), giới hạn 25 MB.

---

## 3. Office trên Mobile (Ionic, chỉ xem)

1. Mở ứng dụng Mobile → **Office Viewer** (`/office/viewer`).
2. Chọn tệp từ máy hoặc mở từ ERP bằng `?docId=&version=`.
3. Với PDF:
   - Nút `−` / `+` thu phóng; nội dung cuộn trong khung, không làm tràn ngang màn hình.
   - Nút trước/sau chuyển trang; vuốt ngang trên trang để chuyển trang.
   - Nút **Tìm** mở ô tìm kiếm; kết quả tô sáng và nhảy đúng trang.
   - Nút **Hình thu nhỏ** mở danh sách thumbnail để nhảy trang.
   - Nút tải xuống lưu tệp về thiết bị (fallback anchor trên iOS Safari).
4. Mọi nút có vùng chạm ≥ 40×40 px; xoay ngang thiết bị vẫn không tràn ngang.

![PDF trên Mobile 390×844](assets/sprint_12/pdf-mobile-390x844.png)

![Thumbnail PDF trên Mobile](assets/sprint_12/pdf-mobile-thumbs-390x844.png)

---

## 4. Giới hạn & mã lỗi thường gặp

| Tình huống | Mã / thông báo | Cách xử lý |
| :--- | :--- | :--- |
| PDF mã hóa / đặt mật khẩu | `OFFICE_ENCRYPTED_FILE_UNSUPPORTED` | Mở khóa bằng ứng dụng PDF khác rồi thử lại |
| Tệp quá lớn | `OFFICE_FILE_TOO_LARGE` | Giảm dung lượng dưới giới hạn 25 MB |
| Sai định dạng so với phần mở rộng | `OFFICE_INVALID_MAGIC_BYTES` | Kiểm tra lại tệp |
| PDF scan không có văn bản | “Tài liệu không có lớp văn bản” | Dùng OCR bên ngoài nếu cần tìm kiếm |
| Tải file bị chặn trên iOS | Fallback tải/chia sẻ | Dùng Safari hoặc chia sẻ qua ứng dụng Files |

---

## 5. Phím tắt hữu ích

| Phím | Tác dụng |
| :--- | :--- |
| `Ctrl+F` | Mở tìm kiếm PDF |
| `Enter` / `Shift+Enter` | Kết quả tìm kiếm tiếp theo / trước |
| `Esc` | Đóng tìm kiếm hoặc thoát toàn màn hình |
| `Ctrl+S` | Lưu tài liệu đang mở |
| `Ctrl+P` | In tài liệu |
| `Ctrl+Space` / `Shift+Space` (Excel) | Chọn toàn bộ cột / hàng hiện tại |
| `Ctrl+Shift+L` (Excel) | Bật/tắt lọc AutoFilter |
| `Ctrl+1` (Excel) | Mở panel Định dạng ô |
| `Ctrl+Shift+%` / `$` / `#` / `!` / `^` (Excel) | Định dạng nhanh % / tiền tệ / ngày / số 2 lẻ / khoa học |
| `Ctrl+B` / `I` / `U` | Đậm / nghiêng / gạch chân |
| `Ctrl+Alt+1` / `2` / `3` (Word) | Áp Heading 1 / 2 / 3 |
| `Ctrl+Shift+8` (Word) | Hiện/ẩn dấu định dạng |

---

## 6. Tài liệu liên quan

- [Deployment Guide — Office WebApp](../07_deployment_guides/office_webapp_deployment_guide.md)
- [Developer Guide — PDF Canvas Renderer](../08_developer_guides/office_webapp_developer_guide.md)
- [TR-S12-017 — QA tổng hợp toàn Sprint 12 (gồm PDF)](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)
