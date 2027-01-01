# Hướng Dẫn Sử Dụng — Module Mua Hàng & Cung Ứng (`purchasing`, Sprint 15)

Tài liệu hướng dẫn người dùng cuối vận hành đầy đủ chu trình **Mua hàng đến Thanh toán (`P2P`)** trên giao diện Web Desktop và Mobile.

## 1. Bắt đầu nhanh cho doanh nghiệp nhỏ (`SME Starter Pack`)
1. Mở menu **Mua hàng & Cung ứng** → mục **Thiết lập**.
2. Kiểm tra bảng **Gói khởi tạo sẵn cho DN nhỏ** (7 biểu mẫu mặc định, 6 mẫu in & email mặc định, 9 quy trình duyệt mặc định).
3. Nhấn **Đồng bộ cấu hình mặc định** nếu thiếu mục nào (chỉ bổ sung phần thiếu, không ghi đè bản đã sửa).
4. Nếu muốn trải nghiệm nhanh với dữ liệu mẫu (*Công ty TNHH TM & SX Minh An*): nhấn **Nạp dữ liệu mẫu dùng thử**. Khi muốn xóa sạch dữ liệu thử nghiệm (giữ nguyên 100% dữ liệu thật), nhập **`XOA DEMO`** và nhấn **Xóa sạch dữ liệu mẫu**.

## 2. Quy trình nghiệp vụ chính
- **Tổng quan Mua hàng**: theo dõi nhanh số đề nghị chờ duyệt, đơn hàng quá hạn giao, hóa đơn bị khóa do lệch 3 chiều, hợp đồng sắp hết hạn, số NCC đang hoạt động, yêu cầu đổi STK chờ duyệt và tổng nợ phải trả.
- **Nhà cung cấp (Supplier 360)**: tạo mới (tự kiểm tra trùng MST), xem hồ sơ 360, gửi đề xuất đổi tài khoản ngân hàng (**tự động tạm khóa thanh toán cho đến khi người duyệt độc lập phê duyệt**), đưa vào danh sách cấm hoặc xem lịch sử kiểm toán 4 tầng.
- **Nguồn cung đạt chuẩn (`AVL`) & Bảng giá**: quản lý cặp (Mã hàng, NCC), `MOQ`, thời gian giao hàng chuẩn và bảng giá theo bậc số lượng.
- **Ngân sách phòng ban**: theo dõi Hạn mức, Đã cam kết, Thực chi, Còn lại và Tỷ lệ sử dụng theo từng kỳ. Hệ thống khóa dòng dữ liệu để chống vượt ngân sách khi nhiều đề nghị duyệt cùng lúc.
- **Đề nghị mua (`PR`) & Hỏi giá (`RFQ`)**: lập đề nghị mua, gửi duyệt, phê duyệt (kiểm soát không tự duyệt), gộp đề nghị sang `RFQ`/`PO`, gửi mời thầu và mở bảng so sánh báo giá.
- **Hợp đồng khung & Đơn đặt hàng (`PO`)**: theo dõi hạn mức trần hợp đồng khung, tạo đơn gọi hàng, đơn mua chuẩn, gửi duyệt/phê duyệt và xem lịch sử điều chỉnh/kiểm toán.
- **Nghiệm thu dịch vụ (`SES`) & Chi phí mua hàng**: nghiệm thu dịch vụ theo đợt (bắt buộc khác người mua hàng), phân bổ chi phí mua hàng (`Landed Cost`) theo giá trị/số lượng/trọng lượng.
- **Hóa đơn NCC & Đối chiếu 3 chiều**: nhập hóa đơn (chống trùng ký hiệu/số hóa đơn cùng NCC), hệ thống tự động đối chiếu **Đơn hàng ↔ Thực nhận/Nghiệm thu ↔ Hóa đơn** theo ngưỡng sai số. Hóa đơn khớp mới mở nút **Ghi sổ công nợ**.
- **Công nợ phải trả & Tuổi nợ**: theo dõi phiếu chi, sổ công nợ bất biến và báo cáo tuổi nợ 5 rổ (*Trong hạn, 1–30, 31–60, 61–90, Trên 90 ngày*).
- **Trả hàng NCC & Chứng từ giảm trừ**: tạo phiếu trả hàng, gửi kho xuất trả; chỉ sau khi kho xác nhận đã xuất trả mới sinh chứng từ giảm trừ công nợ (`Debit Note`).

## 3. Ảnh nghiệm thu thực tế (Dual-Mode Desktop & Mobile)

Xem đầy đủ kết quả và toàn bộ 13 ảnh chụp tại [`TR-S15-001`](../sprints/sprint_15_plugin_purchasing/08_testing/01_TR-S15-001_purchasing_acceptance.md).

- **Tổng quan Mua hàng (`1440×1000`, VI):**
  ![Tổng quan Mua hàng](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r2/01_home_1440x1000.png)
- **Nhà cung cấp & bảng dữ liệu chuẩn (`1440×1000`, VI):**
  ![Nhà cung cấp](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r2/02_suppliers_1440x1000.png)
- **Hóa đơn NCC & Đối chiếu 3 chiều (`1440×1000`, VI):**
  ![Hóa đơn NCC](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r2/05_bills_1440x1000.png)
- **Thiết lập & Gói khởi tạo DN nhỏ (`1440×1000`, VI):**
  ![Thiết lập SME Starter Pack](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r2/06_settings_starter_1440x1000.png)
- **Giao diện Mobile & Off-canvas Menu (`390×844`, VI):**
  ![Mobile Tổng quan](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r2/10_mobile_home_390x844.png)
  ![Mobile Nav Drawer](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r2/12_mobile_nav_drawer_390x844.png)
