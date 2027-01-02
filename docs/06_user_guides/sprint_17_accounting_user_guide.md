# Hướng Dẫn Sử Dụng — Phân Hệ Thu Chi & Kế Toán (`accounting`, Sprint 17)

## 1. Truy cập phân hệ & Hệ sinh thái 11 module liên kết
Đăng nhập hệ thống Open-ERP và mở **Cài đặt quản trị → Thu chi & Kế toán** (`/settings/apps/accounting/home`). Thanh điều hướng gồm 5 nhóm chức năng: **Ngân quỹ**, **Công nợ**, **Sổ cái & Thuế**, **BCTC & IPO**, và **Thiết lập**.

Ngay tại màn **Tổng quan**, hệ thống hiển thị:
- **5 KPI thanh khoản** theo thời gian thực.
- **5 lối tắt Báo cáo Office WebApp** mở trực tiếp bảng tính CSV (Cân đối phát sinh, Kết quả kinh doanh, Tuổi nợ AR/AP, Bảng kê GTGT, Hồ sơ BCTC).
- **11 thẻ module liên kết trực tiếp** (`office-webapp`, `document-template`, `workflow`, `form`, `crm`, `purchasing`, `inventory`, `employee`, `org-structure`, `catalog`, `in-app-notification`).

![Tổng quan Tài chính, Báo cáo Office & 11 Module Liên kết](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_home_links.png)

## 2. Khởi tạo nhanh & Dữ liệu mẫu (`Công ty Minh An`)
Vào **Thiết lập → Cài đặt** (`/settings/apps/accounting/settings`):
- Chọn chế độ kế toán: **Sổ quỹ đơn giản** (`CASHBOOK_ONLY`), **Chuẩn DN nhỏ (TT133)** (`VAS_TT133`), hoặc **Chuẩn DN lớn (TT200)** (`VAS_TT200`). *(Nâng cấp 1 chiều từ Sổ quỹ lên TT133/TT200; không cho hạ cấp.)*
- Bật **Công ty đại chúng / niêm yết** để hiện các nghiệp vụ Vốn cổ phần/IPO, Bên liên quan (`RPT`), CBTT `TT96`, Hợp nhất `TT202` và `IFRS`.
- Nhấn **Đồng bộ mặc định** để tự động khởi tạo **Lớp A**: cây tài khoản lõi, **18 quy tắc định khoản**, **8 biểu mẫu động**, **10 mẫu in `ACC_TPL_*`**, và **10 quy trình duyệt `accounting.*`**.
- Nhấn **Nạp dữ liệu mẫu** để dùng thử dữ liệu **Công ty Minh An** (bao gồm hộp thư outbox liên module và bút toán GL cân bằng); khi xóa mẫu chỉ cần nhập đúng `XOA DEMO` (giữ nguyên 100% dữ liệu thật).

![Cài đặt & Gói khởi tạo SME](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r1/13_settings_policy_vi_1440x1000.png)

## 3. Nghiệp vụ cốt lõi & Xem trực tiếp trên Office WebApp
### 3.1. Đề nghị Thu/Chi liên kết CRM/Purchasing/Org & Sổ quỹ 2 bước
1. Tại **Đề nghị Thu/Chi**, nhấn **Tạo đề nghị** để mở drawer đầy đủ: **chọn đối tác từ CRM/Purchasing** (`EntityPicker`), chọn **Chi nhánh / Phòng ban** (`org-structure`), nhập nhiều dòng khoản mục, đính kèm schema **biểu mẫu động** (`form`) và gửi duyệt thẳng sang **quy trình phê duyệt** (`workflow`).
2. Sau khi duyệt, chuyển sang **Sổ quỹ & Phiếu Thu/Chi** (`/settings/apps/accounting/cashbook`): bước **Duyệt** chỉ cộng vào **Cam kết chi**; **Tồn quỹ thực tế** chỉ biến động khi Thủ quỹ chọn **Xác nhận thực chi**.
3. Nhấn chuột phải vào dòng chứng từ (hoặc nút thao tác trên Mobile) để mở **Context Menu**: **Lịch sử kiểm toán**, **In / Xem trên Office / Gửi email**, **Duyệt** / **Xác nhận thực chi**.

![Drawer Đề nghị Thu Chi liên kết CRM/Purchasing & Org](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_req_picker_drawer.png)

### 3.2. Xem trực tiếp chứng từ PDF/DOCX/XLSX & bảng tính CSV bằng Office WebApp
- Trong drawer **Kết xuất chứng từ**, chọn định dạng **PDF**, **DOCX** hoặc **XLSX** rồi nhấn **Kết xuất**.
- Nhấn **Mở trong Office WebApp** để xem trực tiếp chứng từ ngay trong ứng dụng (`/settings/apps/office-webapp?fileUrl=...`) — không phải tải về máy mới đọc được; chứng từ sạch không dính watermark `"NONE"`, định dạng số tiền `12,500,000 VND`.
- Nhấn **Tải xuống** để tải tệp đã xác thực (token JWT) và xem lại toàn bộ **Lịch sử kết xuất** theo từng snapshot.
- Các báo cáo **Trial Balance, P&L, Tuổi nợ AR/AP, Bảng kê GTGT, Hồ sơ BCTC** đều có nút **Mở bằng Office** mở trực tiếp trên lưới bảng tính **Univer Excel** trong Office WebApp.

![Drawer Kết xuất chứng từ với nút Mở Office WebApp & Lịch sử](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_doc_drawer_office.png)

![Xem trực tiếp chứng từ PDF DEMO-PC-001.pdf trong Office WebApp](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_office_preview_pdf.png)

![Xem trực tiếp bảng cân đối phát sinh CSV trên lưới Excel Office WebApp](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_office_preview_csv.png)

### 3.3. Đối soát Ngân hàng Split-View, Công nợ AR/AP & Hộp thư Outbox
- **Đối soát sao kê ngân hàng**: giao diện **Split-View** song song sao kê ngân hàng và sổ quỹ/chứng từ để khớp nhanh, nhập CSV chống trùng `tx_hash`, chạy đánh giá lại chênh lệch tỷ giá FX.
- **Công nợ phải thu / phải trả**: nút **Đồng bộ nguồn** kéo hóa đơn/đơn bán từ **CRM** và **Purchasing**, theo dõi tuổi nợ, gạch nợ và bù trừ 2 chiều (`AR-AP Offset`).
- **Ma trận định khoản & Hộp thư Outbox**: theo dõi các sự kiện hạch toán tự động từ `inventory`, `crm`, `purchasing` và trạng thái xử lý (`PROCESSED` / `FAILED`).

![Đối soát ngân hàng Split-View](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_bank_recon_split.png)

![Ma trận định khoản & Hộp thư Outbox liên module](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_posting_inbox.png)

### 3.4. Đóng sổ 8 bước & Hồ sơ BCTC (`B01/B02/B03/B09` & `AJE`)
- Tại **Đóng sổ & Khóa kỳ**, kiểm tra **checklist 8 bước tương tác** trước khi kết chuyển `911 -> 421`. Kỳ `HARD_LOCKED` bắt buộc yêu cầu & duyệt 4 mắt để mở khóa.
- Tại **Hồ sơ BCTC**, mở drawer chi tiết 6 tab để chỉnh sửa thuyết minh `B09`, lập bút toán kiểm toán `AJE/RJE`, phát hành 3 cấp và mở báo cáo trên **Office WebApp**.

![Checklist đóng sổ 8 bước](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_closing_8step.png)

![Chi tiết Hồ sơ BCTC với thuyết minh B09, AJE và nút Office](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_fs_detail_b09.png)

### 3.5. Đa ngôn ngữ (13 ngôn ngữ bản ngữ, RTL) & Mobile `390×844`
Hệ thống hỗ trợ đầy đủ **13 ngôn ngữ bản ngữ** (bao gồm tiếng Ả Rập **RTL**), **`348` keys**, Zero-Emoji và giao diện **Mobile `390×844`** không tràn ngang.

![Tổng quan Mobile 390x844](../sprints/sprint_17_plugin_accounting/08_testing/evidence/qa-2027-01-02-r2/s17_v2_mobile_home.png)
