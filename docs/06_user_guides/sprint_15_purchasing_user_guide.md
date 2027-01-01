# Hướng Dẫn Sử Dụng — Module Mua Hàng & Cung Ứng (`purchasing`, Sprint 15)

Tài liệu hướng dẫn người dùng cuối vận hành đầy đủ chu trình **Mua hàng đến Thanh toán (`P2P`)** trên giao diện Web Desktop và Mobile với **13 ngôn ngữ** (`vi`, `en`, `zh-CN`, `ja`, `ko`, `es`, `fr`, `de`, `pt-BR`, `ru`, `ar` RTL, `th`, `id`).

## 1. Bắt đầu nhanh cho doanh nghiệp nhỏ (`SME Starter Pack`)
1. Mở menu **Mua hàng & Cung ứng** → mục **Thiết lập**.
2. Kiểm tra bảng **Gói khởi tạo sẵn cho DN nhỏ** (7 biểu mẫu mặc định, 6 mẫu in & email mặc định, 9 quy trình duyệt mặc định).
3. Nhấn **Đồng bộ cấu hình mặc định** nếu thiếu mục nào (chỉ bổ sung phần thiếu, không ghi đè bản đã sửa).
4. Nếu muốn trải nghiệm nhanh với dữ liệu mẫu (*Công ty TNHH TM & SX Minh An*): nhấn **Nạp dữ liệu mẫu dùng thử**. Khi muốn xóa sạch dữ liệu thử nghiệm (giữ nguyên 100% dữ liệu thật), nhập **`XOA DEMO`** và nhấn **Xóa sạch dữ liệu mẫu**.
5. Trong mục **Chính sách mua hàng & đối chiếu**, điều chỉnh ngưỡng hỏi giá bắt buộc, sai số giá (`%` / `VND`) và bật/tắt chế độ duyệt linh hoạt cho nhóm nhỏ.

## 2. Quy trình nghiệp vụ chính
- **Tổng quan Mua hàng**: theo dõi nhanh số đề nghị chờ duyệt, đơn hàng quá hạn giao, hóa đơn bị khóa do lệch 3 chiều, hợp đồng sắp hết hạn, số NCC đang hoạt động, yêu cầu đổi STK chờ duyệt và tổng nợ phải trả.
- **Nhà cung cấp (Supplier 360)**: tạo mới (tự kiểm tra trùng MST), xem hồ sơ 360, gửi đề xuất đổi tài khoản ngân hàng (**tự động tạm khóa thanh toán cho đến khi người duyệt độc lập phê duyệt**), đưa vào danh sách cấm hoặc xem lịch sử kiểm toán 4 tầng.
- **Nguồn cung đạt chuẩn (`AVL`) & Bảng giá**: quản lý cặp (Mã hàng, NCC), `MOQ`, thời gian giao hàng chuẩn và bảng giá theo bậc số lượng.
- **Ngân sách phòng ban**: tạo mới/điều chỉnh ngân sách, theo dõi Hạn mức, Đã cam kết, Thực chi, Còn lại và Tỷ lệ sử dụng theo từng kỳ. Hệ thống khóa dòng dữ liệu để chống vượt ngân sách khi nhiều đề nghị duyệt cùng lúc.
- **Đề nghị mua (`PR`) & Hỏi giá (`RFQ`)**: lập đề nghị mua, gửi duyệt, phê duyệt (kiểm soát không tự duyệt), gộp đề nghị sang `RFQ`/`PO`, tạo RFQ, nhập báo giá, `BAFO` vòng 2 và mở bảng so sánh báo giá.
- **Hợp đồng khung & Đơn đặt hàng (`PO`)**: tạo/gọi hàng/đóng hợp đồng khung, tạo đơn mua chuẩn, gửi duyệt/phê duyệt và xem lịch sử điều chỉnh/kiểm toán.
- **Nghiệm thu dịch vụ (`SES`) & Chi phí mua hàng**: tạo & phê duyệt nghiệm thu dịch vụ theo đợt (bắt buộc khác người mua hàng; tích hợp vùng **chụp/tải ảnh & ký tay xác nhận**), tạo/xem trước/ghi sổ phân bổ chi phí mua hàng (`Landed Cost`).
- **Hóa đơn NCC & Đối chiếu 3 chiều**: tạo hóa đơn (chống trùng ký hiệu/số hóa đơn cùng NCC), hệ thống tự động đối chiếu **Đơn hàng ↔ Thực nhận/Nghiệm thu ↔ Hóa đơn** theo ngưỡng sai số. Hóa đơn khớp (hoặc vượt ngưỡng có phê duyệt) mới mở nút **Ghi sổ công nợ**.
- **Công nợ phải trả & Tuổi nợ**: lập/đảo phiếu chi, xem sổ công nợ bất biến và báo cáo tuổi nợ 5 rổ (*Trong hạn, 1–30, 31–60, 61–90, Trên 90 ngày*).
- **Trả hàng NCC & Chứng từ giảm trừ**: tạo/gửi phiếu trả hàng (kèm vùng **chụp ảnh & ký tay**), sau khi kho xác nhận đã xuất trả mới sinh chứng từ giảm trừ công nợ (`Debit Note`) và ghi nhận hoàn tiền.
- **In & Gửi tài liệu qua Email**: mở menu ngữ cảnh (`⋮` / chuột phải) trên dòng chứng từ → chọn **In & Gửi tài liệu**, chọn mẫu in, định dạng (`PDF`/`DOCX`/`XLSX`), ngôn ngữ tài liệu (đủ 13 ngôn ngữ, mặc định theo ngôn ngữ giao diện hiện hành), xuất xem trước/tải xuống hoặc nhập email người nhận để gửi.

> **Lưu ý độ sâu (`M-01`):** Khung chụp ảnh/chữ ký nghiệm thu và trường biểu mẫu động tùy chỉnh đã sẵn sàng trên giao diện (tự reset sạch khi mở drawer mới); việc lưu trữ file ảnh/chữ ký và `custom_fields_data` xuống object-storage/DB sẽ hoàn thiện trong backlog tiếp theo (`TR-S15-001` §6).

## 3. Ảnh nghiệm thu thực tế R3 (Desktop, Đa ngôn ngữ & Mobile)

Xem đầy đủ kết quả và toàn bộ 15 ảnh chụp R3 tại [`TR-S15-001` v2.0](../sprints/sprint_15_plugin_purchasing/08_testing/01_TR-S15-001_purchasing_acceptance.md).

- **Tổng quan Mua hàng (`1440×1000`, VI):**
  ![Tổng quan Mua hàng VI](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/01_home_vi_1440x1000.png)
- **Thiết lập & Chính sách (`1440×1000`, VI):**
  ![Thiết lập chính sách](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/03_settings_policy_1440x1000.png)
- **Drawer Tạo Nhà cung cấp (`1440×1000`, VI):**
  ![Drawer tạo NCC](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/04_drawer_supplier_create_1440x1000.png)
- **Drawer Nghiệm thu Dịch vụ SES + Ảnh/Chữ ký (`1440×1000`, VI):**
  ![Drawer SES Proof Capture](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/06_drawer_ses_proof_1440x1000.png)
- **Drawer In & Gửi Tài liệu qua Email (`1440×1000`, VI — 13 ngôn ngữ):**
  ![Drawer In & Gửi tài liệu](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/08_drawer_doc_output_1440x1000.png)
- **Đa ngôn ngữ bản ngữ — Nhật (`JA`), Trung (`ZH-CN`) & Ả Rập (`AR` RTL):**
  ![Tổng quan JA](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/10_home_ja_1440x1000.png)
  ![Tổng quan ZH-CN](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/11_home_zh_1440x1000.png)
  ![Tổng quan AR RTL](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/12_home_ar_rtl_1440x1000.png)
- **Giao diện Mobile (`390×844`, VI):**
  ![Mobile SES Proof Capture](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/13_mobile_ses_proof_390x844.png)
  ![Mobile Tổng quan](../sprints/sprint_15_plugin_purchasing/08_testing/evidence/qa-2027-01-01-r3/14_mobile_home_390x844.png)
