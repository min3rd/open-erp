# Hướng Dẫn Người Dùng — Lần Đầu Sử Dụng Bản On-Premise

| Trường | Giá trị |
| :--- | :--- |
| Phạm vi | Sprint 20 / FEAT-67, FEAT-70 |
| Đối tượng | Chủ công ty và quản trị viên lần đầu đăng nhập |
| Trạng thái | D2 — hướng dẫn theo UI first-run/single-company mới; ảnh nghiệm thu chưa có |
| Liên quan | [Deployment guide](../07_deployment_guides/onpremise_deployment_guide.md) |

> Đây là bản on-premise **một công ty**. Không có đăng ký công khai, không có chuyển công ty, không có cổng nền tảng cho người dùng thường.

## 1. Sau khi cài đặt

Quản trị viên hệ thống chạy installer và bàn giao:

- Địa chỉ truy cập, ví dụ `https://erp.example.com`.
- Email quản trị và mật khẩu ban đầu do installer sinh (lưu trong file an toàn; không gửi qua chat/email không mã hóa).
- Tên công ty đã khai báo khi cài.

Lần đầu mở trang, hệ thống có thể đã tự tạo công ty và quản trị viên. Nếu chưa, quản trị viên hệ thống chạy first-run qua dòng lệnh hoặc mở `/setup` để hoàn tất 3 bước.

## 2. Trang đăng nhập

1. Mở địa chỉ hệ thống.
2. Nhập email quản trị.
3. Nhập mật khẩu.
4. Chọn **Đăng nhập**.

Ghi chú:

- Trang đăng nhập hiển thị tên công ty.
- Không có liên kết đăng ký công khai.
- Nếu mật khẩu sai, hệ thống báo lỗi chung, không tiết lộ email có tồn tại hay không.
- Nếu phiên hỗ trợ của nhà cung cấp hết hạn, cổng nền tảng không mở; người dùng công ty không bị ảnh hưởng.
- Quên mật khẩu: dùng liên kết **Quên mật khẩu** nếu SMTP đã được cấu hình; nếu chưa, liên hệ quản trị viên hệ thống.

## 3. Thiết lập lần đầu qua web (tùy chọn)

Installer có thể hoàn tất first-run tự động. Khi được bật wizard, mở `/setup`:

### Bước 1 — Công ty

- Nhập tên công ty (2–200 ký tự).
- Mã công ty tự sinh từ tên; chỉ chữ thường, số, dấu gạch ngang; có thể sửa.
- Chọn **Tiếp**.

### Bước 2 — Quản trị viên

- Nhập họ tên, email, mật khẩu và xác nhận mật khẩu.
- Mật khẩu tối thiểu 12 ký tự, có chữ hoa, chữ thường, số và ký tự đặc biệt.
- Chỉ báo mức độ mạnh/yếu; không gửi mật khẩu lên URL.
- Chọn **Tiếp**.

### Bước 3 — Xác nhận

- Kiểm tra lại công ty và quản trị viên.
- Nhập mã thiết lập một lần nếu installer cấp (có hiệu lực 60 phút, dùng một lần).
- Chọn **Hoàn tất thiết lập**.
- Nếu plugin mặc định còn đang cài, màn hình hiển thị trạng thái và nút **Thử lại plugin**.
- Sau khi xong, chọn **Đến đăng nhập**.

Lưu ý: tải lại trang ở bước 2/3 có thể đưa về bước 1 (không lưu mật khẩu). Đây là hành vi có chủ đích.

## 4. Màn hình sau đăng nhập

- Thanh trên hiển thị tên công ty; không có danh sách chuyển công ty.
- Menu người dùng có tài khoản, giao diện, ngôn ngữ, đăng xuất.
- Dashboard hiển thị các phân hệ được cấp; dữ liệu nghiệp vụ bắt đầu trống (không seed dữ liệu demo).
- Mở phân hệ đầu tiên từ dashboard hoặc menu để bắt đầu nhập liệu.

## 5. Phân quyền và hỗ trợ

- Quản trị viên công ty quản lý người dùng, vai trò, phân quyền trong phần cài đặt.
- Nhà cung cấp chỉ truy cập cổng nền tảng trong **phiên hỗ trợ có thời hạn** do quản trị viên hệ thống mở bằng dòng lệnh; mọi thao tác được ghi audit.
- Người dùng công ty không thấy và không gọi được API nền tảng.

## 6. Trạng thái kiểm chứng UI

| Hạng mục | Trạng thái | Ghi chú |
| :--- | :--- | :--- |
| Build web (setup, login, forbidden) | Đã build thành công | `npm run web:build` |
| Wizard `/setup?step=1..3` Desktop/Mobile | **Not Run** | Chưa có browser automation trong phiên D2 |
| Ẩn đăng ký/công ty thứ hai trên UI | Đã triển khai code + guard | Cần QA xác nhận trực quan |
| Dashboard empty state | Một phần | Key i18n đã có; dashboard hiện có widget demo cũ |
| Ảnh nghiệm thu | **Không có** | Không tạo ảnh giả; QA chụp khi chạy browser |

## 7. Câu hỏi thường gặp

**Tôi có thể tạo công ty thứ hai không?**
Không. Bản on-premise chỉ có một công ty. Đăng ký công khai trả 403.

**Tôi có thể chuyển sang công ty khác không?**
Không. Nút chuyển công ty không hiển thị và API từ chối.

**Tôi quên mật khẩu quản trị thì sao?**
Liên hệ quản trị viên hệ thống. Nếu còn quyền truy cập máy chủ, dùng quy trình first-run/rotate của nhà cung cấp; không tự sửa database.

**Mất file backup passphrase thì sao?**
Archive không thể giải mã. Luôn lưu passphrase ngoài máy chủ và tách khỏi bản backup.
