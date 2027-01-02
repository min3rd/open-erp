# Hướng Dẫn Sử Dụng — Phân Hệ Thu Chi & Kế Toán (`accounting`, Sprint 17)

## 1. Truy cập phân hệ
Đăng nhập hệ thống Open-ERP và mở **Cài đặt quản trị → Thu chi & Kế toán** (hoặc truy cập trực tiếp `/settings/apps/accounting/home`). Thanh điều hướng gồm 5 nhóm chức năng: **Ngân quỹ**, **Công nợ**, **Sổ cái & Thuế**, **BCTC & IPO**, và **Thiết lập**.

![Tổng quan Tài chính Desktop VI](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/01_home_vi_1440x1000.png)

## 2. Khởi tạo nhanh & Dữ liệu mẫu (`Công ty Minh An`)
Vào **Thiết lập → Cài đặt** (`/settings/apps/accounting/settings`):
- Chọn chế độ kế toán: **Sổ quỹ đơn giản** (`CASHBOOK_ONLY`), **Chuẩn DN nhỏ (TT133)** (`VAS_TT133`), hoặc **Chuẩn DN lớn (TT200)** (`VAS_TT200`). *(Nâng cấp 1 chiều từ Sổ quỹ lên TT133/TT200; không cho hạ cấp.)*
- Bật **Công ty đại chúng / niêm yết** để hiện các nghiệp vụ Vốn cổ phần/IPO, Bên liên quan (`RPT`), CBTT `TT96`, Hợp nhất `TT202` và `IFRS`.
- Nhấn **Đồng bộ mặc định** để nạp gói khởi tạo Lớp A (cây TK lõi, 18 quy tắc định khoản, 8 biểu mẫu, 10 quy trình).
- Nhấn **Nạp dữ liệu mẫu** để dùng thử dữ liệu **Công ty Minh An**; khi muốn xóa sạch chỉ cần nhấn **Xóa dữ liệu mẫu** và nhập đúng `XOA DEMO` (dữ liệu nghiệp vụ thật được giữ nguyên 100%).

![Cài đặt & Gói khởi tạo SME](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/13_settings_policy_vi_1440x1000.png)

## 3. Nghiệp vụ cốt lõi theo luồng
### 3.1. Đề nghị Thu/Chi & Sổ quỹ 2 bước
1. Tại **Đề nghị Thu/Chi**, nhấn **Tạo đề nghị** để mở drawer nhập liệu (hỗ trợ kiểm tra hạn mức và Nghị quyết HĐQT cho bên liên quan).
2. Sau khi duyệt, chuyển sang **Sổ quỹ & Phiếu Thu/Chi** (`/settings/apps/accounting/cashbook`): bước **Duyệt** chỉ cộng vào **Cam kết chi** (`Committed Outflow`); **Tồn quỹ thực tế** (`Physical Balance`) chỉ biến động khi Thủ quỹ chọn **Xác nhận thực chi**.
3. Nhấn chuột phải vào từng dòng (hoặc nút thao tác trên Mobile) để mở **Context Menu**: **Lịch sử kiểm toán**, **In / Gửi email**, **Duyệt** / **Xác nhận thực chi**.

![Đề nghị Thu Chi](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/04_requests_vi_1440x1000.png)

![Drawer tạo Đề nghị](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/17_drawer_request_create_1440x1000.png)

![Context Menu Sổ quỹ](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/19_cashbook_context_menu_1440x1000.png)

### 3.2. Đối soát Ngân hàng, Công nợ AR/AP & Thuế GTGT
- **Đối soát sao kê ngân hàng**: import CSV/Excel chống trùng bằng hash giao dịch và khớp nhanh chứng từ.
- **Công nợ phải thu / phải trả**: theo dõi tuổi nợ, gạch nợ nhiều hóa đơn và bù trừ 2 chiều (`AR-AP Offset`).
- **Sổ thuế GTGT**: ghi nhận hóa đơn đầu vào/đầu ra chống trùng `(MST + Ký hiệu + Số HĐ)` và chạy khấu trừ cuối kỳ.

### 3.3. Đóng sổ 8 bước & Hồ sơ BCTC (`B01/B02/B03/B09` & `AJE`)
- Tại **Đóng sổ & Khóa kỳ**, kiểm tra 8 điều kiện bắt buộc trước khi kết chuyển `911 -> 421`. Kỳ đã `HARD_LOCKED` không thể mở khóa trực tiếp (bắt buộc yêu cầu & duyệt 4 mắt).
- Tại **Hồ sơ BCTC**, xem trọn bộ `B01`, `B02`, `B03` (trực tiếp & gián tiếp), `B09` thuyết minh, và bút toán kiểm toán `AJE/RJE`.

![Hồ sơ BCTC](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/12_fs_dossiers_vi_1440x1000.png)

### 3.4. Đa ngôn ngữ (13 ngôn ngữ, hỗ trợ RTL) & Mobile
Hệ thống hỗ trợ đầy đủ **13 ngôn ngữ bản ngữ** (bao gồm tiếng Ả Rập **RTL**) và giao diện **Mobile `390×844`** với nút **Danh mục** 40px, bảng cuộn ngang không tràn trang.

![Tổng quan tiếng Ả Rập RTL](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/23_home_ar_rtl_1440x1000.png)

![Tổng quan Mobile 390x844](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/24_mobile_home_390x844.png)
