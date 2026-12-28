# [ANL-S15-001] Phân Tích Nghiệp Vụ Chi Tiết Theo Từng Thao Tác — Mua Hàng & Cung Ứng (`purchasing`)

> **Điểm Review 1 của Chủ dự án / Khách hàng:** Tài liệu này được chuẩn hóa theo [BA_ANALYSIS_TEMPLATE.md](../../../system/templates/BA_ANALYSIS_TEMPLATE.md). Mọi luồng nghiệp vụ được phân rã tới từng bước thao tác cụ thể (`FL01-S01` ... `FL15-S04` — **71 bước**) kèm **Bộ Công thức nghiệp vụ (§1.5)** và **4 Phụ lục Gói Khởi tạo sẵn cho 1 doanh nghiệp nhỏ (Biểu mẫu mặc định, Danh mục mặc định, Quy trình SME mặc định & Dữ liệu mẫu test)** để SA ánh xạ **1-1** sang từng màn hình và từng nút bấm tại [DES-UI-S15-001](../06_designs/ui/01_DES-UI-S15-001_purchasing_ui_ux.md) (**Điểm Review 2**). Chủ dự án chỉ cần review 2 tài liệu này trước khi tách item lập trình.

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `ANL-S15-001` / Phân tích nghiệp vụ (BA — Điểm Review 1) / Sprint 15 (`sprint_15_plugin_purchasing`) |
| Trạng thái / phiên bản / cập nhật | In Review — Chờ Chủ dự án review Điểm 1 (Luồng thao tác chi tiết + Gói Khởi tạo SME); Self-reviewed / `1.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-ba` (PM thực hiện tuần tự theo vai trò) / Self-reviewed; Pending Owner Review |
| Đầu vào | [RAW-S15-001](../01_raw_notes/01_RAW-S15-001_purchasing_supply_requirements.md) (v0.5), [BENCH-S15-001](../03_benchmarks/01_BENCH-S15-001_purchasing_supply_benchmarks.md) (v0.1), [CONF-S15-001](../04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) (v1.0 APPROVED + Delta v1.1 Pending), [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) (v1.0) |
| Đọc trước / đọc tiếp | Đọc trước: [00_READING_GUIDE.md](../00_READING_GUIDE.md) → [CONF-S15-001](../04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) / Đọc tiếp: [DES-UI-S15-001](../06_designs/ui/01_DES-UI-S15-001_purchasing_ui_ux.md) (Điểm Review 2) |

---

## 1. Bối Cảnh, Phạm Vi, Vai Trò & Mô Hình Trạng Thái

### 1.1. Bối cảnh, Đa Hình Thái Doanh Nghiệp & Lưu Ý Chuyển Đổi Kiến Trúc
Sprint 15 xây dựng phân hệ **Mua Hàng & Cung Ứng (`purchasing`)** theo chu trình **Procure-to-Pay (`P2P`)** phục vụ đồng thời **3 nhóm hình thái doanh nghiệp**:
1. **Sản xuất (`Manufacturing`)**: mua nguyên vật liệu, bao bì, vật tư bảo trì (`MRO`), Danh mục Nhà cung cấp đạt chuẩn (`AVL`), Hợp đồng khung (`Blanket Order`), `MOQ` & `Lead-time`, kiểm định QC đầu vào và phân bổ `Landed Cost`.
2. **Thương mại & Phân phối (`Trading & Distribution`)**: bổ sung hàng dưới mức tồn tối thiểu (`Min`), mua thẳng theo đơn bán (`Back-to-Back`), bảng giá bậc số lượng (`Tiered Pricing`), trả hàng lỗi NCC (`Purchase Return`).
3. **Dịch vụ & Mua sắm nội bộ (`Services & Indirect Spend`)**: mua dịch vụ/thuê ngoài không qua kho vật lý, nghiệm thu theo tiến độ bằng **Biên bản Nghiệm thu Dịch vụ (`Service Entry Sheet — SES`)** và kiểm soát **Ngân sách phòng ban (`Budget Control`)**.

Để đáp ứng đồng thời cả 3 mô hình, mỗi dòng mua bắt buộc phân loại rõ **Loại mục mua (`Purchase Item Type`)**:
- **`STOCKABLE` (Hàng hóa / Vật tư qua kho)**: gắn mã hàng từ Kho, kiểm soát `MOQ / Lead-time / AVL`, đồng bộ số lượng chờ nhập (`Incoming`) và phiếu nhập kho (`PURCHASE_IN` + QC), hỗ trợ phân bổ `Landed Cost`.
- **`SERVICE_OR_EXPENSE` (Dịch vụ / Chi phí trực tiếp)**: không đi qua kho vật lý, gắn phòng ban / trung tâm chi phí / dự án, nghiệm thu bằng `SES` nhiều đợt và kiểm soát ngân sách.

**Trong phạm vi (`In-Scope` — khớp `CONF-S15-001` v1.0):**
- Hồ sơ `Supplier 360` (chống trùng MST, đa tài khoản ngân hàng, liên hệ, trạng thái vòng đời, `Maker-Checker` 2 mắt khi đổi STK/gỡ `Blacklist`), `AVL`, `Tiered Pricing`, `Supplier Scorecard` tự động.
- Ngân sách phòng ban (`Department Budget`: `Budget Limit`, `Committed Amount`, `Actual Spent`, `Remaining Budget`) và kiểm soát đồng thời.
- Đề nghị mua (`PR`) từ 3 nguồn (Phòng ban, Gợi ý dưới `Min` từ Kho, Đơn bán từ `CRM`), gộp `PR` (`Consolidation`).
- Yêu cầu báo giá (`RFQ`), gửi email mời thầu hàng loạt tách biệt từng NCC, nhập chào giá quy đổi `Base UoM`, Ma trận So sánh Báo giá (`Split-View`), chốt thầu trọn gói / tách dòng (`Split Award`) và giải trình ngoại lệ.
- Hợp đồng khung (`Blanket Order`) và Đơn gọi hàng (`Release PO`) khóa trần đồng thời; Đơn đặt hàng chuẩn (`Standard PO`), điều chỉnh (`PO Change Order` có lưu phiên bản & duyệt lại), đóng phần dư (`Close Short`).
- Đồng bộ nhận hàng/QC từ `inventory`, Nghiệm thu dịch vụ (`SES`), Phân bổ chi phí mua hàng (`Landed Cost`).
- Hóa đơn NCC (`Vendor Bill`, chống trùng `MST/Ký hiệu/Số HĐ`), Đối chiếu 3 chiều (`3-Way Matching` + ngưỡng sai số `Tolerance`), duyệt ngoại lệ (`Variance Override`).
- Thanh toán NCC (`Supplier Payment`, tạm ứng `Prepayment`), Sổ công nợ phải trả bất biến (`AP Ledger`), Báo cáo tuổi nợ 5 rổ (`AP Aging`), Báo cáo chi tiêu & biến động giá (`Spend Analytics`), Trả hàng NCC (`Purchase Return`) và Chứng từ giảm trừ công nợ (`Debit Note`).
- Ma trận phê duyệt `DOA/SoD` qua `workflow`, Lưu vết 4 tầng bất biến (`Audit & Lineage`), Biểu mẫu động 3 tầng qua `form`, Kết xuất/in trình ký/gửi email NCC qua `document-template`, Tác nghiệp Mobile Ionic tối giản.

**Ngoài phạm vi (`Out-of-Scope`):**
- Hoạch định MRP / phân rã định mức BOM sản xuất; Cổng đấu thầu cho NCC tự đăng nhập; Hạch toán sổ cái kế toán tài chính tổng hợp (`GL 152/156/331`) và kết nối ngân hàng chi tự động.

> **Lưu ý đồng bộ kiến trúc (không đổi phạm vi nghiệp vụ):** Tại thời điểm `CONF-S15-001` 1.0 (2026-11-15), hệ thống dùng mô hình plugin rời. Từ `2026-12-17` theo [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0, toàn dự án chuyển sang **Modular Monolith SME** — `purchasing` là **module thứ 12 in-process** (sau `crm` #11 của Sprint 14). Do đó mọi tích hợp trong tài liệu này dùng lời gọi nội bộ giữa các module và hàng đợi sự kiện nội bộ trong cùng hệ thống (thay thế cách gọi dịch vụ rời trước đây); không đổi nghiệp vụ hay 23 tiêu chí `AC-01..AC-23`. Delta kỹ thuật này được nêu rõ để Chủ dự án xác nhận cùng Điểm Review 1 & 2.

### 1.2. Ma Trận Vai Trò, Quyền Hạn & Phạm Vi Dữ Liệu (`Actors & Data Scope`)

| Vai trò (Actor) | Mã vai trò | Phạm vi dữ liệu | Thao tác chính được phép | Giới hạn / Bất kiêm nhiệm (`SoD`) |
| :--- | :--- | :--- | :--- | :--- |
| Nhân viên Đề nghị mua (`Requester`) | `PUR_REQUESTER` | `OWN` / `BRANCH` / Phòng ban | Tạo/sửa/gửi duyệt `PR`, xem tiến độ `PR` của mình/phòng ban, tạo `PR` nhanh trên Mobile | Không xem báo giá cạnh tranh `RFQ`, không lập `PO`, không tự duyệt `PR` của mình |
| Nhân viên Mua hàng (`Buyer`) | `PUR_BUYER` | `OWN` / `BRANCH` | Quản lý `Supplier`, `AVL`, bảng giá, gộp `PR`, phát hành `RFQ`, nhập báo giá, lập đề xuất chọn thầu, tạo `PO`/`Blanket`/`Release PO`/`Change Order`, lập đề nghị trả hàng | Không tự duyệt `PO`/`Change Order`/`Chọn thầu` của mình; **cấm kiêm nghiệm thu `SES` cho `PO` mình lập**; không tự duyệt đổi STK ngân hàng NCC |
| Trưởng bộ phận Mua hàng (`Purchasing Manager`) | `PUR_MANAGER` | `BRANCH` / `ALL` | Duyệt `PR`/`RFQ` chọn thầu/`PO` trong hạn mức, duyệt `PO Change Order`, đóng phần dư `PO`, quản lý `AVL`/Scorecard | Không tự duyệt chứng từ do chính mình tạo; vượt hạn mức chuyển CFO/Ban GĐ |
| Trưởng phòng ban yêu cầu (`Department Manager`) | `DEPT_MANAGER` | Phòng ban / `BRANCH` | Duyệt `PR` thuộc phòng ban/trung tâm chi phí, xem ngân sách phòng ban còn lại | Không duyệt `PR` do chính mình lập; không duyệt vượt trần ngân sách khi chưa có ngoại lệ Tài chính |
| Thủ kho (`Warehouse Staff`) | `WAREHOUSE_STAFF` | Kho / `BRANCH` | Xem `PO` chờ nhập, tạo `PR` từ gợi ý dưới mức `Min`, phối hợp lập `Purchase Return` từ lô lỗi QC | Ghi sổ nhập/xuất kho thực hiện ở phân hệ Kho; không sửa giá `PO` hoặc `AP` |
| Người nghiệm thu dịch vụ (`Service Acceptor`) | `SERVICE_ACCEPTOR` | Phòng ban / Dự án | Lập/xác nhận biên bản nghiệm thu dịch vụ `SES` (kèm bảng khối lượng, ảnh, chữ ký) trên Web & Mobile | Phải khác `Buyer` đã lập `PO` dịch vụ đó |
| Kế toán Phải trả (`AP Accountant`) | `AP_ACCOUNTANT` | `BRANCH` / `ALL` | Nhập `Vendor Bill`, chạy `3-Way Matching`, lập `Landed Cost`, lập phiếu chi/tạm ứng NCC, đối soát `AP Ledger`/`AP Aging`, đề xuất đổi STK NCC | Không tự duyệt đổi STK ngân hàng NCC, không tự duyệt `Variance Override` cho hóa đơn do mình nhập |
| Kế toán trưởng / CFO (`CFO`) | `CFO` | `ALL` | Thiết lập ngân sách phòng ban, duyệt ngoại lệ vượt ngân sách, duyệt `Maker-Checker` đổi STK NCC/gỡ `Blacklist`, duyệt `Variance Override`, duyệt `PO` hạn mức cao, duyệt `Debit Note` | Không tự duyệt giao dịch do chính mình khởi tạo (`Maker != Checker`) |
| Kiểm toán nội bộ (`Auditor`) | `AUDITOR` | `ALL` (chỉ đọc) | Xem toàn bộ chứng từ, sổ công nợ, sổ ngân sách, lịch sử duyệt, diff trước/sau, cây truy vết chuỗi chứng từ | Chỉ đọc; cấm tạo/sửa/xóa/duyệt mọi bản ghi |
| Quản trị doanh nghiệp (`Tenant Admin`) | `TENANT_ADMIN` | `ALL` | Cấu hình chính sách mua hàng, hạn mức `DOA`, ngưỡng sai số `Tolerance`, tùy biến biểu mẫu động & mẫu in | Không bỏ qua kiểm soát `SoD` khi cấu hình chế độ chặt |

### 1.3. Ranh Giới Tích Hợp Liên Module (`Modular Monolith SME — In-Process`)

| Module / Nền tảng | Dữ liệu / Trách nhiệm do module đó sở hữu | Chiều tích hợp với `purchasing` | Xử lý khi module đích đang tắt (`INACTIVE`) |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Tenant / Module Registry`) | Xác thực `tenant_id`, tài khoản, vai trò, phân quyền chức năng, bật/tắt module theo tenant | Cung cấp ngữ cảnh người dùng & kiểm quyền cho mọi thao tác | Nền tảng luôn bật |
| `org-structure` | Chi nhánh (`branch_id`), phòng ban (`department_id` làm trung tâm chi phí) | Đọc danh sách chi nhánh/phòng ban và phạm vi quản lý | Chặn lập `PR`/ngân sách mới thiếu đơn vị, hiện thông báo ngừng kích hoạt |
| `catalog` | Nhóm NCC, đơn vị tính (`UoM`), tiền tệ, thuế suất, điều khoản thanh toán, loại chi phí | Đọc danh mục chuẩn (phân trang trọn vẹn, không cắt cứng) | Cảnh báo không nạp được danh mục chuẩn, khóa lưu mới |
| `employee` | Hồ sơ nhân viên (`Requester`, `Buyer`, `Service Acceptor`, người duyệt) | Đọc tên + mã nhân viên và ánh xạ tài khoản người dùng | Cảnh báo và yêu cầu bật lại module nhân sự |
| `inventory` (Sprint 13) | Nguồn SKU, tồn khả dụng, cảnh báo dưới `Min`, giữ số lượng chờ nhập (`Incoming`), phiếu `PURCHASE_IN` (+ QC), `SUPPLIER_RETURN`, điều chỉnh giá vốn `Landed Cost` | Nhận sự kiện tồn dưới `Min` & kết quả nhập/xuất kho; gửi yêu cầu chờ nhập, xuất trả NCC và điều chỉnh giá vốn | Các thao tác dòng `SERVICE_OR_EXPENSE` vẫn chạy; dòng `STOCKABLE` báo không thể đồng bộ kho và tạm chặn xác nhận `PO`/trả hàng |
| `crm` (Sprint 14) | Đơn bán hàng thiếu tồn / đặt mua thẳng (`Back-to-Back`) | Đọc yêu cầu mua theo đơn bán (`reference_type = SALES_ORDER`) để tạo `PR` | Nút "Lấy từ đơn bán" bị khóa kèm thông báo nghiệp vụ rõ ràng |
| `form` (Sprint 08) | Biểu mẫu động 32 loại trường, bảng tính khối lượng (`GRID`), ảnh, chữ ký, kế thừa 3 tầng | Kết xuất biểu mẫu động và lưu phiên bản biểu mẫu cho từng chứng từ | Dùng khung trường lõi mặc định, hiển thị cảnh báo phần trường mở rộng tạm ngưng |
| `workflow` (Sprint 08) | Quy trình phê duyệt đa cấp theo hạn mức `DOA` | Gửi yêu cầu duyệt và nhận quyết định duyệt/từ chối/yêu cầu chỉnh sửa | Khóa nút gửi duyệt, hiển thị thông báo quy trình phê duyệt tạm ngưng |
| `document-template` (Sprint 16) | Mẫu in/xuất PDF/DOCX/XLSX, `Watermark`, mã xác thực QR, gửi email hàng loạt | Mở ngăn xem trước/in/xuất/gửi email tách biệt cho từng NCC | Nút in/gửi email qua mẫu bị khóa kèm thông báo nghiệp vụ rõ ràng |
| `in-app-notification` | Thông báo trong ứng dụng | Gửi nhắc chờ duyệt, `PO` trễ giao, hợp đồng khung sắp cạn/hết hạn, nợ NCC tới hạn | Không làm lỗi luồng chính; chỉ bỏ qua bước đẩy thông báo |

### 1.4. Mô Hình Trạng Thái Chứng Từ (`Entity State Machines`)

| Đối tượng | Danh sách trạng thái (Mã + Nhãn nghiệp vụ) | Chuyển trạng thái hợp lệ | Điều kiện & Ai thực hiện | Sửa / Xóa |
| :--- | :--- | :--- | :--- | :--- |
| Nhà cung cấp (`Supplier`) | `PROBATION` (Thử việc), `ACTIVE` (Đang giao dịch), `WATCH` (Cần theo dõi), `BLACKLISTED` (Tạm cấm giao dịch) | `PROBATION -> ACTIVE/WATCH/BLACKLISTED`; `ACTIVE <-> WATCH`; `ACTIVE/WATCH -> BLACKLISTED`; `BLACKLISTED -> WATCH/ACTIVE` | Tự động hạ `WATCH` khi điểm dưới ngưỡng; mở lại từ `BLACKLISTED` bắt buộc `Maker-Checker` (CFO duyệt) | Không xóa cứng khi đã có chứng từ; sửa STK/MST đi qua phiếu đề nghị đổi `Maker-Checker` |
| Đề nghị đổi thông tin nhạy cảm NCC (`Supplier Change Request`) | `PENDING_APPROVAL` (Chờ duyệt), `APPROVED` (Đã áp dụng), `REJECTED` (Từ chối) | `PENDING_APPROVAL -> APPROVED/REJECTED` | `Checker != Maker`; tạm khóa lập lệnh chi khi có yêu cầu đổi STK đang chờ duyệt | Chỉ đọc sau khi gửi |
| Đề nghị mua (`PR`) | `DRAFT` (Nháp), `PENDING_APPROVAL` (Chờ duyệt), `APPROVED` (Đã duyệt), `PARTIALLY_ORDERED` (Đã đặt một phần), `ORDERED` (Đã đặt đủ), `REJECTED` (Từ chối), `CANCELLED` (Đã hủy) | `DRAFT -> PENDING_APPROVAL/CANCELLED`; `PENDING_APPROVAL -> APPROVED/REJECTED`; `APPROVED -> PARTIALLY_ORDERED/ORDERED/CANCELLED`; `REJECTED -> DRAFT` | Kiểm tra ngân sách khi gửi duyệt; duyệt qua `workflow` (`SoD`) | Chỉ sửa ở `DRAFT`/`REJECTED`; cấm xóa bản đã duyệt |
| Yêu cầu báo giá (`RFQ`) | `DRAFT` (Nháp), `SENT` (Đã gửi NCC), `QUOTING` (Đang nhận báo giá), `EVALUATING` (Đang so sánh), `PENDING_AWARD_APPROVAL` (Chờ duyệt chọn thầu), `AWARDED` (Đã chốt thầu), `CANCELLED` (Đã hủy) | Tuần tự theo vòng đời; nhánh ngoại lệ giải trình đi qua `PENDING_AWARD_APPROVAL` | Cấm gửi NCC `BLACKLISTED`; không chọn giá thấp nhất bắt buộc giải trình & duyệt cấp trên | Không sửa danh sách hàng sau khi đã có báo giá NCC |
| Hợp đồng khung (`Blanket Order`) | `DRAFT` (Nháp), `PENDING_APPROVAL` (Chờ duyệt), `ACTIVE` (Đang hiệu lực), `EXHAUSTED` (Đã dùng hết trần), `EXPIRED` (Hết hạn), `CLOSED` (Đã đóng) | `DRAFT -> PENDING_APPROVAL -> ACTIVE -> EXHAUSTED/EXPIRED/CLOSED` | Khóa trần `max_qty/max_amount`; cảnh báo khi đạt `>= 85%` hoặc sắp hết hạn | Không xóa; sửa giá/trần cần duyệt lại |
| Đơn đặt hàng (`PO`) | `DRAFT` (Nháp), `PENDING_APPROVAL` (Chờ duyệt), `CONFIRMED` (Đã xác nhận), `PARTIALLY_RECEIVED` (Đã nhận một phần), `FULLY_RECEIVED` (Đã nhận đủ), `CLOSED_SHORT` (Đóng phần dư), `CANCELLED` (Đã hủy) | `DRAFT -> PENDING_APPROVAL -> CONFIRMED -> PARTIALLY_RECEIVED -> FULLY_RECEIVED`; `PARTIALLY_RECEIVED -> CLOSED_SHORT`; `CONFIRMED -> PENDING_APPROVAL` (khi Change Order vượt ngưỡng) | Cấm giảm số lượng dưới `max(received_qty, billed_qty)`; `CONFIRMED` cộng `Committed` ngân sách & đồng bộ kho nếu có dòng `STOCKABLE` | Sau `CONFIRMED` chỉ sửa qua `PO Change Order` có lưu phiên bản |
| Biên bản nghiệm thu dịch vụ (`SES`) | `DRAFT` (Nháp), `PENDING_APPROVAL` (Chờ duyệt), `APPROVED` (Đã nghiệm thu), `REJECTED` (Từ chối) | `DRAFT -> PENDING_APPROVAL -> APPROVED/REJECTED`; `REJECTED -> DRAFT` | Chỉ áp dụng cho dòng `SERVICE_OR_EXPENSE`; `SES Acceptor != Buyer` lập `PO` | Chỉ sửa ở `DRAFT`/`REJECTED` |
| Phiếu phân bổ chi phí (`Landed Cost`) | `DRAFT` (Nháp), `POSTED` (Đã phân bổ), `REVERSED` (Đã đảo) | `DRAFT -> POSTED -> REVERSED` | Tổng phân bổ bằng chính xác tổng chi phí đầu vào; đồng bộ điều chỉnh giá vốn kho | Không xóa bản `POSTED`; sai sót lập đảo |
| Hóa đơn NCC (`Vendor Bill`) | `DRAFT` (Nháp), `MATCHED` (Khớp 3 chiều), `BLOCKED_MISMATCH` (Bị khóa do lệch), `READY_FOR_PAYMENT` (Sẵn sàng chi), `PARTIALLY_PAID` (Chi một phần), `PAID` (Đã thanh toán), `CANCELLED` (Đã hủy) | `DRAFT -> MATCHED/BLOCKED_MISMATCH`; `BLOCKED_MISMATCH -> MATCHED` (sau `Debit Note` hoặc `Variance Override`); `MATCHED -> READY_FOR_PAYMENT -> PARTIALLY_PAID -> PAID` | Chống trùng `(NCC, ký hiệu, số hóa đơn)`; kiểm `3-Way Match` + sai số `Tolerance` | Cấm sửa dòng tài chính sau khi ghi sổ công nợ |
| Phiếu trả hàng NCC (`Purchase Return`) | `DRAFT` (Nháp), `PENDING_APPROVAL` (Chờ duyệt), `WAITING_WAREHOUSE` (Chờ kho xuất trả), `RETURNED` (Đã xuất trả), `REJECTED` (Từ chối), `CANCELLED` (Đã hủy) | `DRAFT -> PENDING_APPROVAL -> WAITING_WAREHOUSE -> RETURNED` | SL trả không vượt SL đã nhận chưa trả; chỉ sinh `Debit Note` khi trạng thái đạt `RETURNED` | Không sửa sau khi gửi kho xuất trả |
| Chứng từ giảm trừ công nợ (`Debit Note`) | `DRAFT` (Nháp), `POSTED` (Đã ghi sổ), `APPLIED` (Đã cấn trừ hết) | `DRAFT -> POSTED -> APPLIED` | Tự sinh từ `Purchase Return` đã `RETURNED` hoặc lập điều chỉnh sau đối chiếu lệch giá | Cấm sửa/xóa sau khi ghi sổ |

### 1.5. Bộ Công Thức Tính Toán, Ngưỡng SME & Quy Tắc Chuẩn Hóa Nghiệp Vụ

Để loại bỏ mọi mơ hồ khi lập trình và kiểm thử, các công thức dưới đây là chuẩn bắt buộc (dùng số thập phân chính xác `BigDecimal`, tiền làm tròn `0` chữ số với `VND` hoặc `2` chữ số với ngoại tệ `HALF_UP`, đơn giá `4` chữ số, số lượng `6` chữ số):

1. **Ngưỡng chọn kênh mua mặc định cho Doanh nghiệp nhỏ (`SME Procurement Tiers`):**
   - **Dưới `5.000.000 VND`** *(mua lặt vặt / khẩn cấp)*: cho phép lập thẳng `PO` (hoặc `PR -> PO` 1 bước), không bắt buộc `RFQ`, 1 cấp duyệt (`PUR_MANAGER` hoặc `DEPT_MANAGER`).
   - **Từ `5.000.000` đến `< 20.000.000 VND`**: bắt buộc lập `PR` kiểm ngân sách → 1 cấp duyệt → cho phép lấy giá từ `AVL` / Hợp đồng khung hoặc hỏi `>= 1` báo giá.
   - **Từ `20.000.000 VND` trở lên**: bắt buộc qua `RFQ` mời tối thiểu `2` NCC (`3` NCC với `>= 50.000.000 VND`), lập Ma trận So sánh Báo giá; nếu `< 2` báo giá (chỉ định thầu) hoặc không chọn giá thấp nhất phải nhập lý do giải trình và duyệt cấp `CFO`.
   - *(Doanh nghiệp lớn có thể sửa toàn bộ ngưỡng tại `FL12-S02`.)*

2. **Quy đổi `Multi-UoM` & Gợi ý đặt bù tồn kho (`MOQ / Pack Size`):**
   - `Base Qty = Qty × uom_factor` *(VD: `2 Thùng × 24 Lon/Thùng = 48 Lon`)*.
   - `Base Unit Price = Quoted Unit Price ÷ uom_factor`.
   - `Raw Reorder Need = max(0, Target Max Qty - (Available Qty + Incoming Qty))`.
   - `Suggested Reorder Qty = roundUpToPackSize(max(MOQ, Raw Reorder Need), pack_size)`. *(Nếu `Raw Reorder Need = 0` → không gợi ý mua thêm.)*

3. **Đơn giá hạ cánh ước tính khi so sánh báo giá (`Effective Landed Unit Price`):**
   - `Net Line Total (VND) = Base Qty × Base Unit Price × (1 - Discount% / 100) × exchange_rate`.
   - `Allocated Shipping = Shipping Fee (VND) × (Net Line Total ÷ Sum(Net Line Total của báo giá))`.
   - `Effective Landed Unit Price = (Net Line Total + Allocated Shipping) ÷ Base Qty`.
   - **Lưu ý thuế VAT:** so sánh giá mua giữa các NCC luôn so theo **giá trước VAT** (tách riêng dòng VAT vì hóa đơn khấu trừ VAT 8% vs 10% khác nhau; tổng thanh toán vẫn hiển thị cả `Trước VAT` và `Sau VAT`).

4. **Công thức `Supplier Scorecard` (0–100) & Phân hạng NCC (`A/B/C/D`):**
   - `OTD %` *(Giao đúng hạn)* = `Số đợt nhận (GR/SES) có actual_date <= expected_date + grace_days (mặc định 0) ÷ Tổng số đợt đã nhận × 100`.
   - `Quality %` *(Đạt chất lượng)* = `Sum(accepted_qty) ÷ Sum(received_qty) × 100` *(với `SES`: `100%` nếu duyệt lần đầu, trừ `10%` mỗi lần bị từ chối làm lại)*.
   - `Match Compliance %` *(Tuân thủ hóa đơn)* = `Số hóa đơn MATCHED ngay lần đầu ÷ Tổng số hóa đơn đã đối chiếu × 100`.
   - `Overall Score = OTD% × w_otd + Quality% × w_quality + Match% × w_match` *(trọng số mặc định SME: `40% / 40% / 20%`, tổng luôn = `100%`)*.
   - **Phân hạng tự động:**
     - **Hạng A (`>= 85`):** NCC ưu tiên (tô xanh, ưu tiên gợi ý khi lập `RFQ/PO`).
     - **Hạng B (`70 – 84.99`):** NCC đạt chuẩn (`ACTIVE`).
     - **Hạng C (`50 – 69.99`):** NCC cần theo dõi (tự chuyển `WATCH`, cảnh báo khi Buyer chọn vào `PO`).
     - **Hạng D (`< 50`, tối thiểu `>= 3` đơn hoàn tất):** Cảnh báo nghiêm trọng, đề xuất `BLACKLISTED` (cần Quản lý / CFO xác nhận).

5. **Vòng đời 4 chỉ số Ngân sách & Phân bổ tỷ trọng khi gộp nhiều `PR` (`BR-P22`):**
   - `Remaining Budget = Budget Limit - (Committed Amount + Actual Spent)`.
   - Khi `PO` chuyển `CONFIRMED`: `Committed += PO Line Total` *(cộng theo từng phòng ban nguồn nếu là `PO` gộp từ nhiều `PR` theo tỷ lệ `pr_line_allocations`)*.
   - Khi `Vendor Bill` ghi sổ `POSTED`: `Committed -= min(Committed của dòng PO, giá trị PO tương ứng với SL hóa đơn)` và `Actual Spent += Bill Net Amount`.
   - Khi `PO Close Short` hoặc hủy phần dư: `Committed -= Giá trị phần chưa nhận/chưa hóa đơn`.
   - Khi `Debit Note` ghi sổ giảm trừ chi phí đã `POSTED`: `Actual Spent -= Debit Note Net Amount`.

6. **Phân bổ `Landed Cost` & Làm tròn tuyệt đối (`BigDecimal`):**
   - `BY_VALUE`: `cost_i = Total Cost × (line_value_i ÷ Sum(line_value))`.
   - `BY_QUANTITY`: `cost_i = Total Cost × (base_qty_i ÷ Sum(base_qty))`.
   - `BY_WEIGHT_VOLUME`: `cost_i = Total Cost × (weight_i ÷ Sum(weight))` *(chặn nếu bất kỳ dòng nào thiếu trọng lượng)*.
   - **Dồn phần dư làm tròn:** `cost_last = Total Cost - Sum(cost_1 .. cost_{n-1})` để đảm bảo tổng phân bổ **khớp chính xác 100%**.
   - **Tách tồn kho vs giá vốn đã xuất (`EC-05`):** `stock_portion = cost_i × (qty_still_in_stock ÷ gr_qty)`, `cogs_portion = cost_i - stock_portion`.

7. **Ma trận 5 kết quả `3-Way Matching`:**

| Mã kết quả | Điều kiện số lượng (`base_qty`) | Điều kiện đơn giá (`base_unit_price`) | Trạng thái hóa đơn & Hành động |
| :--- | :--- | :--- | :--- |
| `MATCHED_EXACT` | `Billed <= Accepted` | `|Bill - PO| = 0` | `MATCHED` — mở nút Ghi sổ công nợ |
| `MATCHED_WITHIN_TOLERANCE` | `Billed <= Accepted × (1 + qty_tol%)` | `|Bill - PO| <= min_or_max(price_tol%, price_tol_amt)` *(mặc định `<= 2%` và `<= 500.000đ`)* | `MATCHED` — ghi rõ chênh lệch trong sai số cho phép |
| `BLOCKED_QTY_MISMATCH` | `Billed > Accepted + Tolerance` | Đạt | `BLOCKED_MISMATCH` — khóa chi, gợi ý chờ nhập bổ sung / trả hàng lỗi QC / `Debit Note` |
| `BLOCKED_PRICE_MISMATCH` | Đạt | Vượt `Price Tolerance` | `BLOCKED_MISMATCH` — khóa chi, gợi ý yêu cầu NCC xuất lại hoặc `Variance Override` |
| `BLOCKED_BOTH` | Vượt ngưỡng SL | Vượt ngưỡng giá | `BLOCKED_MISMATCH` — khóa chi, hiển thị chi tiết cả 2 loại lệch |

8. **3 kịch bản xử lý tài chính cho `Debit Note` & Chiết khấu thanh toán sớm:**
   - **(a) Hóa đơn chưa thanh toán (`READY_FOR_PAYMENT`):** cấn trừ thẳng làm giảm dư nợ hóa đơn đó.
   - **(b) Hóa đơn đã thanh toán 100% (`PAID`):** chuyển sang số dư phải thu lại / tạm ứng NCC (`Vendor Advance Balance`) để cấn trừ kỳ sau **hoặc** lập **Phiếu thu hoàn tiền từ NCC** (`FL11-S04`).
   - **(c) Chưa nhận hóa đơn cho lô đó:** treo `Debit Note` trạng thái `POSTED` chờ cấn trừ khi hóa đơn NCC về.
   - **Chiết khấu thanh toán sớm (`Early Payment Discount`, VD `2/10 Net 30`):** hiển thị nhắc hạn hưởng chiết khấu trên `AP Aging` và gợi ý số tiền chiết khấu nếu thanh toán trong 10 ngày đầu.

---

## 2. Danh Mục Luồng Nghiệp Vụ (`Business Flow Index`)

| Mã luồng | Tên luồng nghiệp vụ | Vai trò chính | Điều kiện kích hoạt / Bắt đầu | Kết quả sau luồng | Nền tảng | Liên kết `US / BR / AC` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01` | Quản trị Hồ sơ Nhà cung cấp 360 & `Maker-Checker` đổi thông tin nhạy cảm | Buyer, Kế toán AP, CFO | Thêm NCC mới hoặc cần sửa STK ngân hàng / gỡ `Blacklist` | Hồ sơ NCC hợp lệ không trùng MST; thay đổi nhạy cảm được duyệt 2 mắt và lưu vết trước/sau | Desktop | `US-S15-01`, `BR-P01`, `BR-P03`, `BR-P15`, `BR-P16`, `AC-03`, `AC-21` |
| `FL02` | Quản trị Danh mục NCC Đạt chuẩn (`AVL`), Bảng giá Bậc số lượng & `Scorecard` | Buyer, Quản lý mua hàng | Cần chuẩn hóa nguồn cung theo SKU sản xuất/thương mại hoặc đánh giá định kỳ NCC | Cặp `(SKU, NCC)` đạt chuẩn kèm `MOQ/Lead-time/Bậc giá`; điểm `Scorecard` cập nhật tự động | Desktop | `US-S15-02`, `US-S15-04`, `BR-P03`, `BR-P12`, `AC-03`, `AC-16` |
| `FL03` | Thiết lập & Giám sát Ngân sách Phòng ban (`Budget Control`) | Kế toán trưởng / CFO, Trưởng phòng | Đầu kỳ tài chính hoặc điều chỉnh hạn mức chi tiêu phòng ban | Hạn mức ngân sách có `Committed / Actual / Remaining` cập nhật tức thời theo giao dịch | Desktop | `US-S15-03`, `BR-P04`, `EC-01`, `AC-04` |
| `FL04` | Đề nghị Mua hàng (`PR`) từ 3 nguồn, Kiểm ngân sách đồng thời & Gộp `PR` | Nhân viên PB, Thủ kho, Buyer, Trưởng PB, CFO | Phát sinh nhu cầu phòng ban, cảnh báo tồn dưới `Min` hoặc đơn bán thiếu hàng | `PR` được duyệt đúng hạn mức; nhiều `PR` cùng SKU được gom vào `RFQ/PO` giữ truy vết gốc | Desktop & Mobile | `US-S15-05`, `US-S15-06`, `BR-P02`, `BR-P04`, `BR-P15`, `EC-01`, `EC-02`, `AC-04`, `AC-05` |
| `FL05` | Yêu cầu Báo giá (`RFQ`), Gửi mời thầu hàng loạt, Ma trận So sánh & Chốt thầu | Buyer, Quản lý mua hàng | Có `PR` đã duyệt cần hỏi giá cạnh tranh (`>= 2` NCC) | Email mời thầu gửi tách biệt từng NCC; chốt NCC trọn gói hoặc tách dòng (`Split Award`) có giải trình | Desktop | `US-S15-07`, `US-S15-08`, `US-S15-27`, `BR-P03`, `BR-P05`, `BR-P19`, `AC-06`, `AC-23` |
| `FL06` | Hợp đồng Khung (`Blanket Order`) & Tạo Đơn gọi hàng (`Release PO`) | Quản lý mua hàng, Buyer | Thỏa thuận khung định kỳ với NCC đã chốt giá và trần số lượng/ngân sách | `Blanket Order` hiệu lực; `Release PO` trừ trần an toàn dưới khóa đồng thời, cảnh báo `>= 85%` | Desktop | `US-S15-09`, `BR-P06`, `EC-09`, `AC-07`, `AC-16` |
| `FL07` | Đơn Đặt Hàng Chuẩn (`Standard PO`), `PO Change Order` & Đóng phần dư (`Close Short`) | Buyer, Quản lý mua hàng, CFO | Từ kết quả chọn thầu, `PR` trực tiếp hoặc cần sửa/đóng `PO` đã xác nhận | Dòng `STOCKABLE` đồng bộ `Incoming` sang Kho; dòng `SERVICE` mở `SES`; lịch sử phiên bản đầy đủ | Desktop | `US-S15-10`, `US-S15-11`, `BR-P02`, `BR-P07`, `BR-P08`, `EC-06`, `AC-08`, `AC-09` |
| `FL08` | Theo dõi Nhận hàng/QC từ Kho, Nghiệm thu Dịch vụ (`SES`) & Phân bổ `Landed Cost` | Buyer, Người nghiệm thu, Kế toán AP | Kho ghi sổ nhập/QC, dịch vụ hoàn tất theo đợt, hoặc có hóa đơn phí vận chuyển/hải quan | Cập nhật SL nhận/đạt/lỗi trên `PO`; `SES` duyệt bởi người khác Buyer; giá vốn lô hàng được phân bổ | Desktop & Mobile | `US-S15-12`, `US-S15-13`, `US-S15-14`, `BR-P08`, `BR-P15`, `EC-03`, `EC-04`, `EC-05`, `AC-10`, `AC-11`, `AC-12` |
| `FL09` | Hóa đơn NCC (`Vendor Bill`), Đối chiếu 3 Chiều (`3-Way Match`) & `Variance Override` | Kế toán AP, Kế toán trưởng / CFO | Nhận hóa đơn từ NCC cho hàng hóa hoặc dịch vụ đã nghiệm thu | Hóa đơn không trùng; đạt chuẩn ghi sổ `AP Ledger`; lệch ngưỡng khóa `BLOCKED_MISMATCH` chờ xử lý | Desktop | `US-S15-15`, `US-S15-16`, `BR-P09`, `BR-P10`, `BR-P13`, `BR-P15`, `EC-04`, `EC-07`, `EC-08`, `AC-13` |
| `FL10` | Thanh toán NCC (`Prepayment / Payment`), `AP Ledger`, `AP Aging` & Phân tích Chi tiêu | Kế toán AP, CFO, Quản lý mua hàng | Hóa đơn sẵn sàng chi, cần tạm ứng theo `PO`, hoặc rà soát tuổi nợ và chi tiêu | Bút toán thanh toán ghi sổ bất biến; báo cáo tuổi nợ 5 rổ & biến động giá mua chính xác | Desktop | `US-S15-17`, `US-S15-19`, `US-S15-20`, `BR-P13`, `AC-14`, `AC-16` |
| `FL11` | Trả lại Hàng mua (`Purchase Return`) & Giảm trừ Công nợ (`Debit Note`) | Buyer, Thủ kho, Kế toán AP, CFO | Hàng nhập không đạt QC hoặc phát hiện lỗi sau nhập | Kho xác nhận xuất trả xong mới sinh `Debit Note` trừ nợ hoặc ghi nhận khoản phải thu NCC | Desktop | `US-S15-18`, `BR-P11`, `BR-P13`, `EC-10`, `AC-15` |
| `FL12` | Lưu vết Kiểm toán 4 Tầng (`Audit & Lineage`) & Cấu hình Chính sách Mua hàng | Kiểm toán, CFO, Tenant Admin | Cần truy vết duyệt/thay đổi dữ liệu hoặc thiết lập chính sách doanh nghiệp | Xem trọn vẹn timeline duyệt, diff trước/sau, cây liên thông chứng từ; áp dụng chính sách mới | Desktop | `US-S15-24`, `US-S15-25`, `BR-P15`, `BR-P16`, `AC-21` |
| `FL13` | Tùy biến Biểu mẫu Động (`form`) & Kết xuất/In trình ký/Gửi Email (`document-template`) | Tenant Admin, Buyer, Người nghiệm thu, Kế toán | Cần thêm trường riêng theo chi nhánh hoặc in/xuất/gửi email chứng từ cho NCC | Biểu mẫu kế thừa 3 tầng bảo toàn `form_version`; tài liệu in/email có `Watermark`/`QR Verify`/hash | Desktop & Mobile | `US-S15-26`, `US-S15-27`, `BR-P17`, `BR-P18`, `BR-P19`, `AC-22`, `AC-23` |
| `FL14` | Tác nghiệp Tối giản trên Mobile Ionic (`390×844`) | Nhân viên PB, Quản lý, Người nghiệm thu | Thao tác nhanh khi di chuyển hoặc tại hiện trường | Tạo `PR` nhanh, duyệt `PR/PO/Chọn thầu`, nghiệm thu `SES` kèm ảnh/chữ ký, tra cứu NCC & PDF | Mobile | `US-S15-23`, `BR-P01`, `BR-P15`, `AC-18`, `AC-19`, `AC-20` |
| `FL15` | Khởi tạo nhanh DN nhỏ (`SME Starter Pack`): Biểu mẫu, Danh mục, Quy trình & Dữ liệu mẫu test | Quản trị DN, QA / Tư vấn triển khai | Bật module cho doanh nghiệp mới hoặc cần môi trường dùng thử/kiểm thử | Có sẵn 7 biểu mẫu `form`, 6 mẫu in `document-template`, 7 nhóm danh mục `catalog`, 9 quy trình duyệt `workflow` SME & bộ dữ liệu mẫu `DEMO` có thể nạp/xóa sạch an toàn | Desktop | `US-S15-28`..`US-S15-31`, `BR-P20`, `BR-P21`, `EC-14`, `AC-24`..`AC-27` |

---

## 3. Đặc Tả Chi Tiết Từng Luồng Theo Từng Thao Tác (`Step-by-Step Operational Flows`)

> Mọi bước đều có mã duy nhất `FLxx-Syy` để SA ánh xạ 1-1 sang màn hình (`SCR-S15-*`), nút bấm (`ACT-S15-*`) và định danh phần tử (`#purchasing-*`).

### 3.1. `FL01` — Quản Trị Hồ Sơ Nhà Cung Cấp 360 & `Maker-Checker` Đổi Thông Tin Nhạy Cảm

- **Mục tiêu:** Quản lý đầy đủ thông tin pháp nhân, liên hệ, tài khoản ngân hàng và trạng thái vòng đời nhà cung cấp; ngăn chặn gian lận đổi tài khoản thụ hưởng trước khi thanh toán.
- **Điều kiện tiên quyết:** Người dùng đã đăng nhập, module `purchasing` đang bật và có quyền tương ứng.
- **Kết quả sau luồng:** Hồ sơ NCC không trùng MST; thay đổi STK/MST/gỡ `Blacklist` chỉ có hiệu lực sau khi người kiểm tra độc lập phê duyệt.
- **Liên kết:** `US-S15-01`, `BR-P01`, `BR-P03`, `BR-P15`, `BR-P16`, `AC-03`, `AC-21`.

```mermaid
flowchart LR
    S01["FL01-S01: Mở danh sách NCC"] --> S02["FL01-S02: Tạo hồ sơ NCC mới"]
    S01 --> S03["FL01-S03: Mở hồ sơ 360"]
    S03 --> S04["FL01-S04: Đề xuất đổi STK / MST"]
    S04 --> S05["FL01-S05: CFO duyệt Maker-Checker"]
    S03 --> S06["FL01-S06: Đưa vào Blacklist / Đề nghị mở lại"]
```

**Bảng Thao Tác Chi Tiết (`FL01`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | Buyer / Quản lý · Desktop | Menu Mua hàng → mục Nhà cung cấp | Mở danh sách NCC, gõ từ khóa tìm kiếm (tên/mã/MST), chọn bộ lọc trạng thái hoặc nhóm NCC, sắp xếp cột và tùy chỉnh ẩn/hiện cột nếu cần | Quyền xem NCC; từ khóa tìm kiếm, trạng thái (`PROBATION/ACTIVE/WATCH/BLACKLISTED`), nhóm NCC, phân trang mặc định 100 dòng | Truy vấn theo `tenant_id` và phạm vi chi nhánh; đồng bộ bộ lọc, sắp xếp, trang lên URL; giữ lựa chọn ngữ cảnh an toàn theo `tenant + user` | Hiển thị bảng NCC cố định tiêu đề và chân bảng phân trang; hiển thị trạng thái rỗng kèm nút tạo nếu chưa có dữ liệu | Thiếu quyền -> trạng thái không có quyền; module tắt -> ngừng hiển thị dữ liệu và báo chưa kích hoạt |
| `FL01-S02` | Buyer · Desktop | Danh sách NCC → nút "Thêm nhà cung cấp" | Bấm "Thêm nhà cung cấp", nhập tên pháp nhân, mã số thuế, nhóm NCC, điều khoản thanh toán mặc định, tiền tệ, địa chỉ, người liên hệ chính, tài khoản ngân hàng đầu tiên và các trường mở rộng (nếu chi nhánh có cấu hình); bấm "Lưu nhà cung cấp" | Tên, MST, nhóm NCC, điều khoản thanh toán bắt buộc; kiểm tra MST duy nhất trong doanh nghiệp (`BR-P03`); trường động từ module `form` | Kiểm tra trùng MST chuẩn hóa bỏ khoảng trắng/gạch; lưu hồ sơ trạng thái ban đầu `PROBATION` (hoặc `ACTIVE` theo chính sách doanh nghiệp); ghi nhật ký tạo mới | Đóng ngăn nhập, làm mới bảng giữ nguyên bộ lọc/trang, hiển thị thông báo đã tạo thành công và dòng NCC mới | Trùng MST -> báo lỗi ngay tại trường MST (409); thiếu trường bắt buộc -> báo lỗi inline đúng 1 nơi dưới trường |
| `FL01-S03` | Buyer / Quản lý / Kiểm toán · Desktop | Dòng NCC trên bảng → bấm mã/tên hoặc menu chuột phải "Mở hồ sơ 360" | Chuyển sang trang chi tiết Nhà cung cấp 360 và chuyển lần lượt qua các thẻ: Tổng quan, Tài khoản ngân hàng, Liên hệ, Danh mục đạt chuẩn (`AVL`), Bảng giá, Điểm đánh giá, Đơn hàng, Công nợ | Mã NCC hợp lệ thuộc doanh nghiệp hiện tại | Tải thông tin NCC và dữ liệu từng thẻ theo đường dẫn con riêng (giữ lịch sử duyệt web Back/Forward); nạp đúng phiên bản biểu mẫu động lúc lưu | Hiển thị đầy đủ tiêu đề tên kèm mã NCC, huy hiệu trạng thái, cảnh báo nếu có đề nghị đổi STK đang chờ duyệt | NCC không tồn tại hoặc ngoài quyền -> hiển thị trạng thái không tìm thấy/không có quyền |
| `FL01-S04` | Buyer / Kế toán AP · Desktop | Hồ sơ 360 → thẻ Tài khoản ngân hàng → nút "Đề xuất đổi tài khoản" (hoặc "Đề xuất sửa MST") | Chọn tài khoản hiện tại hoặc thêm tài khoản mới, nhập số tài khoản, ngân hàng, chi nhánh, chủ tài khoản, lý do thay đổi và đính kèm giấy xác nhận của NCC; bấm "Gửi phê duyệt" | Bắt buộc nhập lý do và chứng từ đính kèm; tài khoản đang có hiệu lực không bị ghi đè ngay | Tạo phiếu đề nghị thay đổi trạng thái `PENDING_APPROVAL`; **tạm khóa tạo lệnh chi mới** cho NCC này; gửi yêu cầu duyệt `Maker-Checker` sang `workflow`; ghi diff trước/sau (`BR-P15`, `BR-P16`) | Hiển thị thẻ trạng thái "Đang chờ duyệt thay đổi tài khoản ngân hàng — tạm khóa thanh toán"; gửi thông báo tới Kế toán trưởng/CFO | Đang có phiếu đổi STK chờ duyệt -> chặn tạo chồng (409); thiếu lý do hoặc chứng từ -> báo lỗi inline |
| `FL01-S05` | CFO / Kế toán trưởng · Desktop | Hồ sơ 360 → thẻ Tài khoản ngân hàng hoặc Hộp thư duyệt → nút "Duyệt thay đổi" / "Từ chối" | Đối chiếu giá trị cũ và mới cạnh nhau, kiểm tra tệp xác nhận, nhập ghi chú duyệt hoặc lý do từ chối, bấm "Phê duyệt" hoặc "Từ chối" | Người duyệt bắt buộc khác người đề xuất (`Maker != Checker`); bắt buộc nhập lý do khi từ chối | Áp dụng STK/MST mới vào hồ sơ chính khi duyệt; mở khóa tạo lệnh chi; ghi lịch sử duyệt và snapshot trước/sau bất biến; thông báo lại cho người đề xuất | Huy hiệu "Đang chờ duyệt" biến mất, STK mới chuyển trạng thái hiệu lực; thẻ lịch sử kiểm toán cập nhật ngay | Người đề xuất tự bấm duyệt -> chặn `403` vi phạm bất kiêm nhiệm; phiếu đã được xử lý trước đó -> báo xung đột trạng thái |
| `FL01-S06` | Quản lý mua hàng / CFO · Desktop | Hồ sơ 360 hoặc menu chuột phải dòng NCC → "Đưa vào danh sách cấm" / "Đề nghị mở lại" | Chọn hành động chuyển trạng thái `BLACKLISTED` (nhập lý do bắt buộc) hoặc nếu đang `BLACKLISTED` thì bấm "Đề nghị mở lại" để gửi CFO duyệt 2 mắt | Bắt buộc lý do; chuyển từ `BLACKLISTED` sang `ACTIVE/WATCH` bắt buộc qua `Maker-Checker` | Cập nhật trạng thái NCC hoặc tạo phiếu chờ duyệt mở lại; ghi nhật ký kiểm toán cấp trường; từ thời điểm `BLACKLISTED`, mọi màn hình `RFQ/PO` chặn chọn NCC này | Huy hiệu trạng thái đổi sang `Tạm cấm giao dịch` (hoặc `Chờ duyệt mở lại`); hiển thị cảnh báo nếu còn `PO` đang mở | Người đề nghị tự mở lại -> chặn `403`; thiếu lý do -> báo lỗi inline |
| `FL01-S07` | Buyer · Desktop | Hồ sơ 360 → thẻ Liên hệ → nút "Thêm liên hệ" / "Đặt liên hệ chính" / "Ngừng sử dụng" | Nhập họ tên, chức vụ, email (dùng gửi mời thầu `RFQ`/đơn hàng `PO`), số điện thoại, đánh dấu liên hệ chính và bấm "Lưu liên hệ" | Họ tên, email đúng định dạng (nếu nhập); mỗi NCC có tối đa một liên hệ chính đang hoạt động | Lưu liên hệ, tự bỏ cờ chính của liên hệ cũ nếu chọn mới; ghi nhật ký cập nhật | Danh sách liên hệ cập nhật tức thì; email này tự động được điền sẵn khi gửi `RFQ` hoặc `PO` | Email sai định dạng -> báo lỗi inline |
| `FL01-S08` | Buyer / Quản lý · Desktop | Hồ sơ 360 → thẻ Hồ sơ pháp lý (`KYC`) → nút "Thêm giấy tờ pháp lý" | Chọn loại giấy tờ từ danh mục (GPKD, VSATTP, ISO, Hợp đồng khung...), nhập số giấy tờ, ngày cấp, ngày hết hạn, đính kèm bản quét; bấm "Lưu giấy tờ" | Loại giấy tờ, số, ngày hết hạn `>=` ngày cấp; tệp hợp lệ | Lưu hồ sơ KYC kèm nhắc hạn tự động trước `30` ngày qua `in-app-notification` (`BR-P23`); hiển thị huy hiệu `Còn hạn / Sắp hết hạn / Đã hết hạn` | Thẻ KYC cập nhật danh sách; cảnh báo rõ trên header NCC nếu giấy tờ bắt buộc đã hết hạn | Ngày hết hạn `<` ngày cấp -> báo lỗi inline; trùng số giấy tờ đang hiệu lực -> cảnh báo |

---

### 3.2. `FL02` — Quản Trị Danh Mục NCC Đạt Chuẩn (`AVL`), Bảng Giá Bậc Số Lượng & `Scorecard`

- **Mục tiêu:** Ràng buộc nguồn cung đạt chuẩn cho từng mã hàng, chuẩn hóa `MOQ`, `Lead-time`, bảng giá theo bậc số lượng và chấm điểm tin cậy NCC hoàn toàn tự động.
- **Điều kiện tiên quyết:** Đã có hồ sơ NCC (không `BLACKLISTED`) và dữ liệu mã hàng từ phân hệ Kho / đơn vị tính từ Danh mục.
- **Kết quả sau luồng:** Cặp `(SKU, NCC)` sẵn sàng gợi ý khi lập `PR/RFQ/PO`; điểm `Scorecard` phản ánh đúng dữ liệu giao hàng thực tế.
- **Liên kết:** `US-S15-02`, `US-S15-04`, `BR-P03`, `BR-P12`, `AC-03`, `AC-16`.

**Bảng Thao Tác Chi Tiết (`FL02`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL02-S01` | Buyer / Quản lý · Desktop | Menu Mua hàng → mục Nguồn cung đạt chuẩn (`AVL`) hoặc thẻ `AVL` trong Hồ sơ 360 | Bấm "Thêm mặt hàng đạt chuẩn", chọn mã hàng (SKU), chọn NCC, nhập mã hàng phía NCC, đơn vị mua hàng (`Purchase UoM`), `MOQ`, thời gian giao chuẩn (`Lead-time ngày`), đánh dấu ưu tiên/phê duyệt; bấm "Lưu" | Cặp `(SKU, NCC)` duy nhất đang hiệu lực; `MOQ > 0`; `Lead-time >= 0`; chặn NCC `BLACKLISTED` | Kiểm tra mã hàng tồn tại qua API nội bộ `inventory`; lưu tỷ lệ quy đổi về đơn vị gốc từ `catalog`; ghi nhật ký nếu thay đổi trạng thái phê duyệt `AVL` | Dòng mới xuất hiện trên bảng `AVL` kèm tên và mã hàng, tên và mã NCC; khi bật kiểm soát `AVL` chặt, chỉ các cặp đã duyệt mới đặt mua được | Trùng cặp `(SKU, NCC)` đang hiệu lực -> 409; NCC bị cấm -> 400; `MOQ <= 0` -> báo lỗi inline |
| `FL02-S02` | Buyer / Quản lý · Desktop | Mục Bảng giá NCC hoặc menu chuột phải dòng `AVL` → "Quản lý bảng giá" | Bấm "Thêm bảng giá" (hoặc sửa), chọn cặp NCC–SKU, tiền tệ, khoảng ngày hiệu lực, thêm nhiều bậc số lượng (ví dụ `1–99`, `100–499`, `>= 500`) kèm đơn giá bậc và thuế suất; bấm "Lưu bảng giá" | Các bậc số lượng không được chồng lấn hoặc đứt quãng; đơn giá `> 0`; ngày kết thúc `>=` ngày bắt đầu | Xác thực dải bậc số lượng và dùng số thập phân chính xác (`BigDecimal`); lưu lịch sử phiên bản bảng giá | Hệ thống tự gợi ý đúng đơn giá bậc khi tạo `PO` hoặc `Release PO` khớp số lượng và ngày hiệu lực | Chồng bậc số lượng hoặc ngày không hợp lệ -> báo lỗi ngay tại dòng bậc bị lỗi |
| `FL02-S03` | Hệ thống · Tự động | Sau khi nhận sự kiện nhập kho/QC từ `inventory`, duyệt `SES`, hoặc hoàn tất `3-Way Match` | Hệ thống tự động tổng hợp dữ liệu thực tế cho kỳ hiện tại (không cho người dùng sửa tay con số định lượng) | Trọng số `OTD %`, `Quality %`, `Match Compliance %` do Quản trị cấu hình (tổng = 100%) | Tính lại điểm tổng `0–100`; nếu tụt dưới ngưỡng cảnh báo -> tự chuyển NCC sang `WATCH` và gửi thông báo cho Quản lý mua hàng (`BR-P12`) | Thẻ `Scorecard` và cột điểm trên bảng NCC/Ma trận so sánh báo giá cập nhật ngay | Không có giao dịch trong kỳ -> hiển thị trạng thái "Chưa đủ dữ liệu đánh giá" thay vì 0 điểm |
| `FL02-S04` | Quản lý mua hàng / Kiểm toán · Desktop | Hồ sơ 360 → thẻ Điểm đánh giá hoặc màn Bảng xếp hạng NCC | Chọn kỳ đánh giá (Tháng / Quý / Năm), xem biểu đồ xu hướng 3 chỉ số (`Giao đúng hạn`, `Đạt chất lượng`, `Khớp hóa đơn`) và bấm "Xem chứng từ nguồn" để mở danh sách giao dịch tính điểm | Quyền xem đánh giá NCC | Truy vấn điểm theo kỳ và chi tiết từng `PO`/`GR`/`SES`/`Vendor Bill` cấu thành điểm | Hiển thị chi tiết minh bạch lý do tăng/giảm điểm; không hiển thị nút sửa tay điểm định lượng | Chọn khoảng thời gian không hợp lệ -> báo lỗi lọc |

---

### 3.3. `FL03` — Thiết Lập & Giám Sát Ngân Sách Phòng Ban (`Budget Control`)

- **Mục tiêu:** Cấp hạn mức chi tiêu theo phòng ban/trung tâm chi phí và theo dõi chặt `Đã cam kết (Committed)` vs `Thực chi (Actual)` vs `Còn lại (Remaining)`.
- **Điều kiện tiên quyết:** Đã có cơ cấu phòng ban từ `org-structure`.
- **Kết quả sau luồng:** Ngân sách phòng ban sẵn sàng khóa đồng thời khi duyệt `PR` và `PO`.
- **Liên kết:** `US-S15-03`, `BR-P04`, `EC-01`, `AC-04`.

**Bảng Thao Tác Chi Tiết (`FL03`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL03-S01` | CFO / Kế toán trưởng · Desktop | Menu Mua hàng → mục Ngân sách phòng ban | Lọc theo năm/kỳ/chi nhánh/phòng ban, bấm "Thiết lập ngân sách", chọn phòng ban (`cost center`), loại chi phí, kỳ (Tháng/Quý/Năm), hạn mức, chính sách vượt ngân sách (`Cảnh báo & xin duyệt ngoại lệ` hoặc `Chặn cứng`), bấm "Lưu" | Hạn mức `>= 0`; không trùng `(phòng ban, hạng mục, kỳ)`; quyền quản trị ngân sách | Kiểm tra phòng ban tồn tại qua API nội bộ `org-structure`; ghi bút toán khởi tạo vào sổ ngân sách bất biến và lưu vết audit | Dòng ngân sách hiển thị đủ 4 cột: Hạn mức, Đã cam kết, Thực chi, Còn lại kèm thanh tiến độ % sử dụng | Trùng kỳ ngân sách -> 409; hạ hạn mức thấp hơn tổng `Committed + Actual` -> 400 cảnh báo không hợp lệ |
| `FL03-S02` | CFO / Kế toán trưởng · Desktop | Bảng Ngân sách → menu chuột phải dòng → "Điều chỉnh hạn mức" | Nhập hạn mức mới (hoặc số tiền tăng/giảm), nhập lý do điều chỉnh bắt buộc, bấm "Xác nhận điều chỉnh" | Hạn mức mới `>= Committed + Actual`; lý do bắt buộc | Khóa dòng ngân sách (`SELECT FOR UPDATE`), ghi bút toán điều chỉnh vào sổ ngân sách bất biến + diff trước/sau (`BR-P16`) | Cột Hạn mức và Còn lại cập nhật ngay; cảnh báo vượt ngân sách cũ được tính lại | 2 người sửa cùng lúc -> khóa tuần tự, kiểm lại giá trị mới nhất; thiếu lý do -> báo lỗi inline |
| `FL03-S03` | Trưởng phòng / CFO / Kiểm toán · Desktop | Bảng Ngân sách → bấm dòng hoặc menu chuột phải → "Xem sổ biến động ngân sách" | Mở ngăn chi tiết biến động, lọc theo loại biến động (`Cấp mới`, `Điều chỉnh`, `Cam kết PO`, `Thực chi hóa đơn`, `Giải phóng`) và bấm vào mã chứng từ nguồn để mở truy vết | Quyền xem ngân sách đúng phạm vi phòng ban | Truy vấn sổ ngân sách bất biến (chỉ đọc) | Hiển thị rõ từng lần cộng/trừ gắn mã `PO`/`Bill`/`Debit Note`, không có nút sửa/xóa dòng sổ | Trưởng phòng xem phòng ban khác -> chặn `403` |

---

### 3.4. `FL04` — Đề Nghị Mua Hàng (`PR`) Từ 3 Nguồn, Kiểm Ngân Sách Đồng Thời & Gộp `PR`

- **Mục tiêu:** Gom nhu cầu mua hàng hóa và dịch vụ từ mọi nguồn về một đầu mối có kiểm soát ngân sách trước khi chi tiền.
- **Điều kiện tiên quyết:** Đã cấu hình phòng ban, nhân viên, biểu mẫu `PR` (`form`) và ngân sách (nếu doanh nghiệp bật).
- **Kết quả sau luồng:** `PR` được duyệt hợp lệ; các dòng `APPROVED` sẵn sàng gộp vào `RFQ` hoặc chuyển thành `PO`.
- **Liên kết:** `US-S15-05`, `US-S15-06`, `BR-P02`, `BR-P04`, `BR-P15`, `EC-01`, `EC-02`, `AC-04`, `AC-05`.

```mermaid
flowchart LR
    SrcA["FL04-S01: Tạo PR phòng ban"] --> Sub["FL04-S04: Gửi duyệt & Kiểm ngân sách"]
    SrcB["FL04-S02: Lấy từ cảnh báo dưới Min"] --> Sub
    SrcC["FL04-S03: Lấy từ đơn bán CRM"] --> Sub
    Sub --> App["FL04-S05: Trưởng PB / CFO duyệt"]
    App --> Cons["FL04-S06: Gộp nhiều PR sang RFQ / PO"]
```

**Bảng Thao Tác Chi Tiết (`FL04`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL04-S01` | Nhân viên PB / Buyer · Desktop | Menu Mua hàng → mục Đề nghị mua (`PR`) → nút "Tạo đề nghị mua" | Chọn chi nhánh, phòng ban chịu chi phí, ngày cần hàng, thêm từng dòng (loại `Hàng qua kho` hoặc `Dịch vụ / Chi phí`), chọn mã hàng/diễn giải, số lượng, đơn giá dự kiến, nhập các trường mở rộng động (bản vẽ, mức khẩn...), bấm "Lưu nháp" | Ít nhất 1 dòng; dòng `STOCKABLE` bắt buộc chọn SKU; dòng `SERVICE_OR_EXPENSE` bắt buộc chọn trung tâm chi phí; SL `> 0`; ngày cần hợp lệ | Phân giải biểu mẫu động 3 tầng (`Chi nhánh -> Doanh nghiệp -> Mặc định`) từ `form`; tính tổng dự toán; hiển thị ước tính ngân sách còn lại ngay trên màn | Lưu `PR` trạng thái `DRAFT`, sinh mã tự động, gắn `form_id`/`form_version`, hiển thị trên đầu danh sách | Thiếu trường bắt buộc -> lỗi inline; module `inventory` tắt khi chọn dòng `STOCKABLE` -> cảnh báo rõ |
| `FL04-S02` | Thủ kho / Buyer · Desktop | Danh sách `PR` → nút "Gợi ý bổ sung tồn kho" | Xem danh sách SKU dưới mức `Min` do `inventory` cung cấp, tích chọn các dòng cần đặt, chỉnh lại số lượng đề xuất (gợi ý sẵn `Reorder Qty` & NCC ưu tiên trong `AVL`), bấm "Tạo đề nghị mua từ danh sách chọn" | Phải chọn ít nhất 1 SKU; SL đặt bù `> 0`; lưu đúng tham chiếu nguồn `MIN_REPLENISHMENT` | Gọi API nội bộ `inventory` lấy danh sách thiếu tồn trọn vẹn (phân trang đầy đủ, không cắt cứng); gom thành 1 hoặc nhiều `PR` nháp theo kho/nhóm hàng | Mở chi tiết `PR` nháp mới tạo với dữ liệu dòng điền sẵn để người dùng kiểm tra và gửi duyệt | Không có SKU nào dưới `Min` -> trạng thái rỗng rõ ràng; module `inventory` tắt -> nút bị khóa kèm lý do |
| `FL04-S03` | Buyer · Desktop | Danh sách `PR` → nút "Tạo từ đơn bán thiếu hàng" | Chọn đơn bán từ `crm` cần mua thẳng (`Back-to-Back`), tích các dòng hàng thiếu, bấm "Tạo đề nghị mua theo đơn bán" | Liên kết `reference_type = SALES_ORDER` & mã đơn bán gốc; SL `> 0` | Gọi API nội bộ `crm` lấy nhu cầu mua thẳng; kiểm tra không tạo trùng dòng đã đặt trước đó | Tạo `PR` nháp gắn nhãn tham chiếu mã đơn bán kèm tên khách hàng | Module `crm` tắt -> nút bị khóa; đơn bán đã đủ đề nghị mua -> thông báo và không tạo trùng |
| `FL04-S04` | Nhân viên PB / Buyer · Desktop | Chi tiết `PR` (nháp) → nút "Gửi duyệt" | Rà soát bảng tổng hợp ngân sách (`Hạn mức`, `Còn lại`, `Giá trị đề nghị`, `Sau khi duyệt`), nhập ghi chú/giải trình nếu vượt ngân sách, bấm "Gửi duyệt" | Không được gửi khi chưa có dòng hàng; nếu vượt trần và doanh nghiệp cấu hình `Strict Block` thì không cho gửi | Khóa dòng ngân sách phòng ban (`SELECT FOR UPDATE`) kiểm tra `Remaining >= Total` (`BR-P04`, `EC-01`); nếu trong hạn mức -> gửi `workflow` duyệt cấp thường; nếu vượt + cho ngoại lệ -> đánh dấu `BUDGET_EXCEEDED` và chuyển nhánh CFO duyệt | Trạng thái `PR` đổi sang `PENDING_APPROVAL`, gửi thông báo tới người duyệt; khóa sửa nội dung | Vượt ngân sách (chế độ chặn cứng) -> 409 báo rõ số tiền vượt; 2 người gửi đồng thời -> chỉ đề xuất đủ ngân sách đi nhánh thường |
| `FL04-S05` | Trưởng PB / CFO · Desktop | Danh sách `PR` tab "Chờ tôi duyệt" hoặc chi tiết `PR` → nút "Phê duyệt" / "Từ chối" | Kiểm tra từng dòng, ngân sách còn lại, tệp đính kèm; bấm "Phê duyệt" hoặc "Từ chối" (nhập lý do bắt buộc nếu từ chối) | Quyền duyệt đúng cấp `DOA`; người duyệt phải khác người lập (`SoD`, `BR-P15`); bắt buộc lý do khi từ chối | Khóa kiểm tra lại ngân sách tại thời điểm duyệt; ghi nhận quyết định vào `workflow` và bảng nhật ký duyệt bất biến; gửi thông báo tới người tạo và bộ phận mua hàng | Trạng thái chuyển `APPROVED` (hoặc `REJECTED`); nút chuyển sang `RFQ`/`PO` được mở khóa cho Buyer | Tự duyệt `PR` do mình lập -> `403` vi phạm bất kiêm nhiệm; hết ngân sách do đơn khác duyệt trước -> báo `409` |
| `FL04-S06` | Buyer · Desktop | Danh sách `PR` (lọc `APPROVED`) → tích chọn nhiều dòng `PR` → thanh thao tác gộp "Gộp tạo RFQ" hoặc "Gộp tạo PO" | Tích chọn từ 2 `PR` trở lên (cùng loại mục mua), rà soát bảng tổng hợp gom theo mã hàng (hiển thị từng `PR` nguồn), bấm "Gộp tạo RFQ" hoặc "Gộp tạo PO" | Chỉ gộp `PR` ở trạng thái `APPROVED` chưa đặt hết; không trộn lẫn hàng cần `RFQ` với dịch vụ khác kho/loại khi chính sách cấm | Cộng dồn số lượng cùng SKU (quy đổi về `Base UoM` để đạt `MOQ` và giá sỉ), giữ bảng ánh xạ dòng `PR nguồn -> dòng RFQ/PO` để truy vết (`EC-02`) | Mở ngăn tạo `RFQ` hoặc `PO` với số lượng đã gộp sẵn và cột truy vết nguồn; cập nhật trạng thái `PR` sau khi lưu | Chọn `PR` chưa duyệt hoặc đã đặt đủ -> vô hiệu nút và thông báo lý do |
| `FL04-S07` | Nhân viên PB / Buyer · Desktop | Chi tiết `PR` hoặc menu chuột phải → "Hủy đề nghị mua" | Nhập lý do hủy bắt buộc, bấm "Xác nhận hủy" | Chỉ hủy được khi `PR` chưa chuyển sang `PO` đã xác nhận giao hàng; nếu đã gộp vào `PO` nháp thì gỡ phần phân bổ (`EC-02`) | Chuyển trạng thái `CANCELLED`, hoàn trả lượng chưa đặt, ghi lịch sử audit | Dòng `PR` chuyển huy hiệu `Đã hủy` | Đã có `PO` xác nhận và nhận hàng -> chặn hủy (`409`) |

---

### 3.5. `FL05` — Yêu Cầu Báo Giá (`RFQ`), Gửi Mời Thầu Hàng Loạt, Ma Trận So Sánh & Chốt Thầu

- **Mục tiêu:** Đảm bảo minh bạch cạnh tranh giá, chuẩn hóa đơn vị tính khi so sánh và kiểm soát chặt trường hợp không chọn giá thấp nhất.
- **Điều kiện tiên quyết:** Có `PR` đã duyệt (hoặc nhu cầu cần hỏi giá) và tối thiểu 1–2 NCC không bị `BLACKLISTED`.
- **Kết quả sau luồng:** Quyết định chọn thầu hợp lệ (trọn gói hoặc tách dòng), sinh tự động `PO` nháp hoặc `PO` trình duyệt.
- **Liên kết:** `US-S15-07`, `US-S15-08`, `US-S15-27`, `BR-P03`, `BR-P05`, `BR-P19`, `AC-06`, `AC-23`.

**Bảng Thao Tác Chi Tiết (`FL05`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL05-S01` | Buyer · Desktop | Menu Mua hàng → mục Yêu cầu báo giá (`RFQ`) → nút "Tạo RFQ" (hoặc từ gộp `PR`) | Chọn danh sách mặt hàng, nhập hạn chót nộp báo giá (`quote_deadline`), điều kiện giao hàng mong muốn, chọn `>= 2` NCC (theo ngưỡng chính sách đơn lớn); bấm "Lưu nháp" | Chặn chọn NCC `BLACKLISTED` (`BR-P03`); khi bật `strict_avl_required` chỉ hiện NCC đạt chuẩn `AVL`; hạn chót `>=` hôm nay | Lưu `RFQ` trạng thái `DRAFT`, liên kết các dòng `PR` nguồn | Mở màn chi tiết `RFQ` với danh sách NCC đã mời | Chọn NCC bị cấm hoặc dưới số NCC tối thiểu (không có giải trình chỉ định thầu) -> báo lỗi inline |
| `FL05-S02` | Buyer · Desktop | Chi tiết `RFQ` → nút "Phát hành & gửi email mời thầu" | Kiểm tra nội dung thư mời và file bảng kê đính kèm (PDF/XLSX) trong ngăn xuất tài liệu (`?drawer=doc-output`), bấm "Gửi email hàng loạt cho NCC" | Mỗi NCC phải có email hợp lệ; không dùng `BCC`/`CC` lộ danh sách đối thủ | Gọi `document-template` thực hiện **Bulk Mail-Merge tách riêng từng email** (`BR-P19`); lưu thời điểm gửi và mã đối chiếu tệp; chuyển `RFQ` sang `SENT` | Hiển thị tiến độ gửi từng NCC (`Đã gửi / Lỗi`) và trạng thái `RFQ = Đã gửi NCC` | NCC thiếu email -> cảnh báo rõ và bỏ qua dòng đó; module `document-template` tắt -> khóa gửi email, vẫn cho phép chuyển trạng thái phát hành thủ công |
| `FL05-S03` | Buyer · Desktop | Chi tiết `RFQ` → nút "Nhập báo giá NCC" (trên từng thẻ NCC) | Chọn NCC đã phản hồi, nhập số báo giá, ngày hiệu lực, thời gian giao (`Lead-time ngày`), điều khoản thanh toán, phí vận chuyển dự kiến; nhập từng dòng (đơn giá, `UoM` chào, chiết khấu, VAT); bấm "Lưu báo giá" | Đơn giá `>= 0`; tự động quy đổi `UoM` chào về `Base UoM` để so sánh công bằng (`EC-08`); chặn sửa nếu `RFQ` đã chốt thầu | Tính tổng tiền quy đổi & đơn giá hạ cánh ước tính bằng `BigDecimal`; chuyển `RFQ` sang `QUOTING` / `EVALUATING` | Thẻ NCC đổi nhãn "Đã nhận báo giá" kèm tổng tiền quy đổi | Chào giá hết hạn hoặc không có quy đổi `UoM` -> báo lỗi rõ tại dòng hàng |
| `FL05-S04` | Buyer / Quản lý · Desktop | Chi tiết `RFQ` hoặc menu chuột phải → nút "Mở ma trận so sánh báo giá" | Mở giao diện chia cột (`Split-View`): hàng là từng mặt hàng, cột là từng NCC; bật/tắt so sánh theo *Đơn giá quy đổi*, *Tổng sau thuế & phí*, *Giao nhanh nhất*, *Điểm Scorecard*; tích chọn NCC thắng cho toàn bộ (`Chọn trọn gói`) hoặc tích riêng từng ô (`Tách chọn từng dòng — Split Award`) | Phải có `>= 1` báo giá hợp lệ; nếu chọn NCC **không phải giá thấp nhất** hoặc `< 3` báo giá khi vượt ngưỡng -> **bắt buộc nhập lý do giải trình** (`BR-P05`) | Hệ thống tự tô nổi: Giá thấp nhất, Giao nhanh nhất, Điểm NCC cao nhất; kiểm tra quy tắc giải trình ngoại lệ | Hiển thị khung tóm tắt phương án chọn (tổng tiền từng NCC được chọn, chênh lệch so với giá thấp nhất) | Thiếu lý do giải trình khi chọn giá cao -> khóa nút gửi duyệt / chốt thầu và hiện lỗi inline |
| `FL05-S05` | Buyer · Desktop | Ma trận so sánh báo giá → nút "Trình duyệt chọn thầu" (hoặc "Chốt thầu & Tạo PO" nếu trong hạn mức) | Kiểm tra lại phân bổ từng NCC và lý do giải trình (nếu có), bấm "Trình duyệt chọn thầu" | Không tự duyệt phương án do mình đề xuất (`SoD`) | Nếu có giải trình ngoại lệ hoặc vượt hạn mức -> gửi `workflow` duyệt và chuyển `PENDING_AWARD_APPROVAL`; nếu đủ quyền & chọn giá thấp nhất -> chuyển `AWARDED` và sinh `PO` nháp cho từng NCC thắng | Thông báo thành công kèm liên kết tới từng `PO` nháp vừa sinh ra; giữ nguyên liên kết `PR -> RFQ -> PO` | Thiếu quyền hoặc chưa chọn đủ dòng -> cảnh báo cụ thể từng dòng thiếu |
| `FL05-S06` | Quản lý mua hàng / Ban GĐ · Desktop | Ma trận so sánh báo giá (trạng thái `PENDING_AWARD_APPROVAL`) → nút "Duyệt chọn thầu" / "Từ chối" | Xem rõ giá thấp nhất vs giá được chọn, lý do giải trình của Buyer và điểm `Scorecard`; bấm "Phê duyệt" hoặc "Từ chối" | Người duyệt khác người lập đề xuất (`SoD`); từ chối bắt buộc lý do | Khi duyệt -> chuyển `AWARDED`, sinh `PO` nháp cho từng NCC trúng thầu, ghi nhật ký duyệt bất biến và gửi thông báo | Nút mở từng `PO` mới hiển thị ngay trên màn hình | Tự duyệt -> `403` vi phạm bất kiêm nhiệm |
| `FL05-S07` | Buyer · Desktop | Ma trận so sánh báo giá (`EVALUATING`) → nút "Mời chào giá lại (`BAFO`)" | Khi báo giá vòng 1 vượt dự toán hoặc chênh lệch sát nhau: chọn 2–3 NCC lọt vòng 2, đặt hạn chót mới (`quote_deadline`), nhập ghi chú thương lượng (không lộ giá đối thủ), bấm "Phát hành vòng 2" | Phải chọn `>= 1` NCC đã báo giá vòng 1; hạn mới `>=` hôm nay; cấm gửi kèm giá của NCC khác | Tăng `quote_round` (`v1 -> v2`), giữ nguyên lịch sử chào giá vòng 1 để kiểm toán so sánh mức giảm đàm phán, gửi email mời `BAFO` tách biệt qua `document-template` | Hiển thị nhãn "Vòng 2 (`BAFO`)" trên ma trận; cho phép so sánh giá vòng 1 vs vòng 2 của từng NCC | Đã chốt thầu `AWARDED` -> ẩn nút; chọn NCC chưa nộp vòng 1 -> cảnh báo rõ |

---

### 3.6. `FL06` — Hợp Đồng Khung (`Blanket Order`) & Tạo Đơn Gọi Hàng (`Release PO`)

- **Mục tiêu:** Chốt giá và trần số lượng/ngân sách với NCC trong dài hạn, cho phép gọi hàng lặp lại nhanh chóng mà không vượt hạn mức hợp đồng.
- **Điều kiện tiên quyết:** NCC hợp lệ (không `BLACKLISTED`), mặt hàng/dịch vụ tồn tại.
- **Kết quả sau luồng:** Hợp đồng khung kiểm soát chặt tổng giá trị các `Release PO` dưới khóa đồng thời.
- **Liên kết:** `US-S15-09`, `BR-P06`, `EC-09`, `AC-07`, `AC-16`.

**Bảng Thao Tác Chi Tiết (`FL06`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL06-S01` | Buyer / Quản lý · Desktop | Menu Mua hàng → mục Hợp đồng khung → nút "Tạo hợp đồng khung" | Chọn NCC, hiệu lực `Từ ngày - Đến ngày`, loại trần (Theo giá trị tiền hoặc Theo số lượng từng dòng), nhập danh sách hàng/dịch vụ kèm đơn giá chốt và sản lượng/ngân sách trần; đính kèm phụ lục/biểu mẫu động; bấm "Lưu nháp" → "Gửi duyệt" | Ngày kết thúc `>` ngày bắt đầu; giá trị trần `> 0`; NCC không `BLACKLISTED` | Lưu hợp đồng khung, gửi `workflow` duyệt theo hạn mức tổng giá trị trần | Sau khi duyệt -> trạng thái `ACTIVE`, thanh tiến độ sử dụng `0%` | Thiếu dòng hoặc ngày sai -> báo lỗi inline; NCC bị cấm -> 400 |
| `FL06-S02` | Buyer · Desktop | Danh sách Hợp đồng khung → dòng `ACTIVE` → nút "Tạo đơn gọi hàng" (hoặc menu chuột phải) | Chọn từng dòng từ hợp đồng khung cần nhập đợt này (đơn giá tự khóa theo hợp đồng), nhập số lượng gọi hàng, kho nhận (nếu `STOCKABLE`) hoặc phòng ban (nếu `SERVICE`), ngày giao dự kiến; bấm "Xác nhận tạo đơn gọi hàng" | Hợp đồng phải còn `ACTIVE` và trong hạn hiệu lực; số lượng/giá trị không vượt phần trần còn lại (`BR-P06`) | Khóa dòng hợp đồng khung (`SELECT FOR UPDATE`, `EC-09`), kiểm tra `Đã dùng + Đơn này <= Trần`; cộng ngay phần giữ trần; tự phát cảnh báo `in-app-notification` khi đạt `>= 85%` | Sinh `Release PO` liên kết `blanket_order_id` (bỏ qua bước hỏi giá `RFQ`), thanh tiến độ hợp đồng cập nhật ngay | 2 Buyer tạo song song làm vượt trần -> đơn sau bị chặn `409` báo rõ phần trần còn lại |
| `FL06-S03` | Quản lý mua hàng · Desktop | Chi tiết Hợp đồng khung → nút "Đóng hợp đồng" (hoặc "Gia hạn / Điều chỉnh trần") | Nếu đóng sớm: nhập lý do và bấm "Xác nhận đóng"; nếu gia hạn: nhập ngày kết thúc mới/trần mới và gửi duyệt lại | Chỉ đóng khi không còn `Release PO` đang mở chờ nhận (hoặc cảnh báo rõ) | Đổi trạng thái `CLOSED` hoặc tạo luồng duyệt lại; ghi diff trước/sau | Trạng thái cập nhật, khóa nút tạo đơn gọi hàng mới khi `CLOSED`/`EXPIRED`/`EXHAUSTED` | Quá hạn tự động chuyển `EXPIRED` qua tác vụ nền |

---

### 3.7. `FL07` — Đơn Đặt Hàng Chuẩn (`Standard PO`), `PO Change Order` & Đóng Phần Dư (`Close Short`)

- **Mục tiêu:** Quản lý đầy đủ vòng đời đơn mua, tách sạch luồng hàng qua kho và dịch vụ, giữ nguyên lịch sử thay đổi khi sửa đơn đã gửi NCC.
- **Điều kiện tiên quyết:** Có dữ liệu NCC đạt chuẩn (nếu bật `strict_avl_required`), ngân sách phòng ban và module `inventory` (nếu có dòng `STOCKABLE`).
- **Kết quả sau luồng:** `PO` được xác nhận cộng `Committed` ngân sách và đồng bộ `Incoming` sang Kho (với dòng `STOCKABLE`).
- **Liên kết:** `US-S15-10`, `US-S15-11`, `BR-P02`, `BR-P07`, `BR-P08`, `EC-06`, `AC-08`, `AC-09`.

**Bảng Thao Tác Chi Tiết (`FL07`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL07-S01` | Buyer · Desktop | Menu Mua hàng → mục Đơn đặt hàng (`PO`) → nút "Tạo đơn mua" (hoặc từ `PR` / `RFQ`) | Chọn NCC, kho nhận mặc định (nếu có hàng qua kho), phòng ban/ngân sách, ngày giao dự kiến, điều khoản thanh toán; thêm từng dòng (`Hàng qua kho` hoặc `Dịch vụ`), hệ thống tự gợi ý giá từ bảng giá `AVL`/bậc số lượng; bấm "Lưu nháp" | Chặn NCC `BLACKLISTED`; kiểm tra `AVL` nếu bật `strict_avl_required`; kiểm tra `MOQ` (cảnh báo hoặc chặn theo cấu hình) | Tính thuế VAT, chiết khấu, tổng tiền bằng `BigDecimal`; lưu `PO` trạng thái `DRAFT`, ghi liên kết `PR/RFQ` nguồn nếu có | Mở chi tiết `PO` hiển thị rõ tách nhóm dòng `Hàng qua kho` vs `Dịch vụ` | Ngoài `AVL` khi bật kiểm soát chặt -> 400 báo rõ cặp hàng/NCC chưa duyệt |
| `FL07-S02` | Buyer / Quản lý · Desktop | Chi tiết `PO` (`DRAFT`) → nút "Gửi duyệt" / "Phê duyệt" | Rà soát ngân sách, thông tin giao hàng và giá trị đơn; bấm "Gửi duyệt" (người duyệt bấm "Phê duyệt" / "Từ chối") | `PO` vượt ngưỡng giá trị bắt buộc `RFQ` mà không từ `RFQ`/Hợp đồng khung -> yêu cầu giải trình hoặc chặn; `SoD`: người duyệt khác người lập `PO` và khác người tạo `PR` | Khi chuyển `CONFIRMED`: **(1)** Khóa ngân sách cộng `Committed Amount`; **(2)** Với dòng `STOCKABLE`: gọi API nội bộ `inventory` tạo lịch chờ nhập (`Incoming Qty`, `PURCHASE_IN`); **(3)** Với dòng `SERVICE`: mở trạng thái cho phép lập `SES` | Trạng thái `PO = Đã xác nhận`; hiển thị mã lịch chờ nhập Kho (nếu có hàng hóa) và nút xuất/gửi `PO` chính thức không watermark | Module `inventory` tắt khi đơn có dòng `STOCKABLE` -> chặn xác nhận (`403`) báo lý do rõ; vượt ngân sách -> 409/chuyển ngoại lệ CFO |
| `FL07-S03` | Buyer · Desktop | Chi tiết `PO` (`CONFIRMED` / `PARTIALLY_RECEIVED`) → nút "Điều chỉnh đơn hàng (`Change Order`)" | Nhập số lượng/đơn giá/ngày giao mới, nhập lý do thay đổi bắt buộc; bấm "Lưu phiên bản điều chỉnh" | Ràng buộc toàn vẹn: **số lượng mới `>= max(SL đã nhận, SL đã xuất hóa đơn)`** (`BR-P07`); bắt buộc lý do | Tăng số phiên bản (`Revision v2, v3...`), lưu diff trước/sau; nếu tổng tiền tăng vượt ngưỡng % cấu hình -> **bắt buộc gửi duyệt lại `workflow`**; sau khi áp dụng mới cập nhật chênh lệch `Committed` ngân sách và `Incoming Qty` sang `inventory` | Hiển thị huy hiệu `v2` kèm bảng so sánh cũ/mới; xuất tài liệu `PO Change Order` làm nổi bật phần thay đổi | Giảm SL dưới đã nhận/đã hóa đơn -> `400` chặn ngay và chỉ rõ con số tối thiểu |
| `FL07-S04` | Buyer / Quản lý · Desktop | Chi tiết `PO` (`PARTIALLY_RECEIVED`) → nút "Đóng phần dư (`Close Short`)" | Kiểm tra SL đã đặt vs SL đã nhận/nghiệm thu, nhập lý do ngừng giao phần còn lại, bấm "Xác nhận đóng phần dư" | Chỉ áp dụng cho `PO` đã nhận một phần và không còn nhu cầu giao tiếp (`EC-06`) | Đóng các dòng dư, **giải phóng ngay phần `Committed Amount` chưa sử dụng** trả lại ngân sách phòng ban; gửi lệnh hủy phần `Incoming Qty` còn chờ sang `inventory` | Trạng thái `PO = Đóng phần dư`; cột `Committed` giảm ngay | Đã nhận đủ 100% -> không hiển thị nút đóng phần dư |
| `FL07-S05` | Buyer / Quản lý · Desktop | Chi tiết `PO` → nút "In / Xuất / Gửi NCC" | Mở ngăn `?drawer=doc-output`, xem trước bản PDF/DOCX (`Watermark` nếu chưa duyệt, mã QR xác thực nếu đã duyệt), chọn gửi email trực tiếp tới liên hệ chính của NCC | Chỉ cho phép gửi bản chính thức không watermark khi `PO` đã `CONFIRMED` | Gọi `document-template` kết xuất và gửi email kèm lưu vết mã đối chiếu tệp (`BR-P19`) | Cập nhật thời điểm gửi `PO` lần gần nhất ngay trên header chi tiết đơn | Module `document-template` tắt -> thông báo tạm ngưng |
| `FL07-S06` | Buyer · Desktop | Chi tiết `PO` → thẻ Lịch giao & Tạm ứng → nút "Thiết lập lịch giao nhiều đợt" | Chia tổng số lượng từng dòng `PO` thành nhiều đợt giao (`Ngày dự kiến`, `Số lượng đợt`, `Ghi chú`), và cấu hình `% tạm ứng` (`0..100%`) kèm hạn tạm ứng nếu hợp đồng yêu cầu; bấm "Lưu lịch giao" | Tổng số lượng các đợt phải bằng đúng `ordered_qty` của dòng `PO`; `% tạm ứng` trong `[0..100]` | Lưu bảng `pur_po_delivery_schedules` làm căn cứ nhắc hàng sắp trễ từng đợt và cho phép Kế toán lập phiếu tạm ứng đúng số tiền thỏa thuận | Hiển thị thanh tiến độ nhận theo từng đợt (`Đợt 1: Xong`, `Đợt 2: Chờ giao`, `Đợt 3: Quá hạn`) | Tổng SL các đợt lệch `ordered_qty` -> báo lỗi inline ngay dưới tổng |

---

### 3.8. `FL08` — Theo Dõi Nhận Hàng/QC Từ Kho, Nghiệm Thu Dịch Vụ (`SES`) & Phân Bổ `Landed Cost`

- **Mục tiêu:** Cập nhật tiến độ giao hàng thực tế từ kho, nghiệm thu chuẩn xác dịch vụ không qua kho và phân bổ đủ chi phí phụ trợ vào giá vốn.
- **Điều kiện tiên quyết:** Có `PO` đã xác nhận (`STOCKABLE` cho nhận kho/`Landed Cost`, `SERVICE_OR_EXPENSE` cho `SES`).
- **Kết quả sau luồng:** Số lượng hợp lệ (`accepted_qty`) sẵn sàng làm căn cứ `3-Way Matching` ở `FL09`.
- **Liên kết:** `US-S15-12`, `US-S15-13`, `US-S15-14`, `BR-P08`, `BR-P15`, `EC-03`, `EC-04`, `EC-05`, `AC-10`, `AC-11`, `AC-12`.

**Bảng Thao Tác Chi Tiết (`FL08`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL08-S01` | Hệ thống · Tự động | Chi tiết `PO` → thẻ Tiến độ nhận hàng | Nhận sự kiện ghi sổ nhập kho và kết quả QC (`Pass`/`Fail`) do `inventory` phát qua hàng đợi nội bộ (idempotent theo `event_id`) | Mã `PO`, mã phiếu nhập `GR`, SL thực nhận, SL đạt QC, SL lỗi QC, ngày thực nhận | Cập nhật lũy kế `received_qty`, `accepted_qty`, `qc_failed_qty` trên từng dòng `PO`; chuyển trạng thái `PARTIALLY_RECEIVED` / `FULLY_RECEIVED`; cập nhật `Supplier Scorecard` (`FL02-S03`) | Thẻ Tiến độ nhận hàng hiển thị thanh % nhận đạt, danh sách từng đợt `GR` và cảnh báo lô lỗi QC nếu có | Sự kiện lặp -> bỏ qua an toàn theo `event_id`; sai lệch `PO` -> ghi log cảnh báo đối soát |
| `FL08-S02` | Người nghiệm thu (`Service Acceptor`) · Desktop | Menu Mua hàng → mục Nghiệm thu dịch vụ (`SES`) hoặc chi tiết `PO` dịch vụ → nút "Lập biên bản nghiệm thu" | Chọn `PO` dịch vụ nguồn, nhập ngày nghiệm thu, nhập khối lượng hoặc % hoàn thành đợt này cho từng dòng dịch vụ, điền bảng kê chi tiết (`GRID` tự tính), tải ảnh hiện trường (`IMAGE_UPLOAD`) và ký xác nhận điện tử (`SIGNATURE`); bấm "Lưu nháp" → "Gửi duyệt" | Khối lượng lũy kế không vượt SL đặt của dòng `PO`; **bắt buộc khác `Buyer` đã lập `PO`** (`SoD`, `BR-P15`) | Nạp biểu mẫu động `SES` từ `form` (gắn đúng `form_version`); tính tổng giá trị nghiệm thu đợt này | Lưu `SES` trạng thái `DRAFT` / `PENDING_APPROVAL`, gửi thông báo tới trưởng bộ phận duyệt | `Buyer` lập `PO` cố tình tạo/duyệt `SES` -> chặn `403` vi phạm bất kiêm nhiệm; vượt khối lượng đặt -> báo lỗi inline |
| `FL08-S03` | Trưởng bộ phận / Chủ nhiệm dự án · Desktop | Danh sách `SES` → mở chi tiết → nút "Duyệt nghiệm thu" / "Từ chối" | Kiểm tra bảng khối lượng, ảnh hiện trường, chữ ký; bấm "Phê duyệt" hoặc "Từ chối" (kèm lý do) | Người duyệt khác người tạo `SES` và khác `Buyer` lập `PO` (`SoD`) | Chuyển `SES` sang `APPROVED`, cộng `accepted_qty` trên `PO` dịch vụ tương ứng; cập nhật `OTD %` và `Quality %` vào `Scorecard` | Có thể mở ngay ngăn in biên bản `SES` chuẩn (kèm bảng `GRID`, ảnh, chữ ký) qua `document-template` | Vi phạm `SoD` -> `403`; từ chối thiếu lý do -> báo lỗi inline |
| `FL08-S04` | Kế toán AP / Buyer · Desktop | Menu Mua hàng → mục Phân bổ chi phí mua hàng (`Landed Cost`) → nút "Tạo phiếu phân bổ" | Chọn một hoặc nhiều phiếu nhập kho (`GR`) đích, thêm các khoản phí (Cước vận chuyển, Bảo hiểm, Hải quan, Bốc xếp) kèm số hóa đơn/NCC dịch vụ, chọn phương thức phân bổ (`Theo giá trị`, `Theo số lượng`, hoặc `Theo trọng lượng/thể tích`), bấm "Xem trước phân bổ" | Tổng số tiền phân bổ phải bằng chính xác 100% tổng chi phí đầu vào; `GR` phải thuộc dòng `STOCKABLE` đã ghi sổ | Tính tỷ trọng và số tiền phân bổ từng dòng (làm tròn phần dư vào dòng cuối để tổng khớp tuyệt đối bằng `BigDecimal`); hỗ trợ trường hợp hàng đã bán mất một phần (`EC-05`) | Hiển thị bảng xem trước rõ: *Giá vốn trước phân bổ*, *Phí phân bổ thêm*, *Giá vốn sau phân bổ* (tách phần còn tồn kho vs phần đã xuất nếu có) | `GR` không có khối lượng/trọng lượng khi chọn phân bổ theo trọng lượng -> chặn và hướng dẫn đổi phương thức |
| `FL08-S05` | Kế toán AP / CFO · Desktop | Phiếu phân bổ chi phí → nút "Xác nhận phân bổ" | Rà soát bảng xem trước lần cuối, bấm "Xác nhận phân bổ" | Quyền ghi sổ chi phí; trạng thái `DRAFT` | Gửi lệnh điều chỉnh giá vốn nội bộ sang `inventory` (cộng vào tồn kho còn lại / chênh lệch giá vốn hàng đã xuất theo `EC-05`); chuyển phiếu sang `POSTED`, ghi audit bất biến | Dòng phiếu hiển thị `Đã phân bổ` và không còn nút sửa; chỉ cho phép đảo phiếu nếu sai sót | Module `inventory` tắt -> chặn xác nhận (`403`) và giữ trạng thái `DRAFT` |

---

### 3.9. `FL09` — Hóa Đơn NCC (`Vendor Bill`), Đối Chiếu 3 Chiều (`3-Way Matching`) & `Variance Override`

- **Mục tiêu:** Ngăn thanh toán trùng hóa đơn và chặn chi tiền khi số lượng/đơn giá hóa đơn lệch vượt ngưỡng so với đơn đặt hàng và thực nhận.
- **Điều kiện tiên quyết:** Đã có `PO` xác nhận và phiếu nhận `GR` hoặc biên bản `SES` đã duyệt (trừ chi phí nhỏ cấu hình `2-Way Match`).
- **Kết quả sau luồng:** Hóa đơn khớp ghi sổ công nợ phải trả bất biến và chuyển ngân sách từ `Committed` sang `Actual Spent`.
- **Liên kết:** `US-S15-15`, `US-S15-16`, `BR-P09`, `BR-P10`, `BR-P13`, `BR-P15`, `EC-04`, `EC-07`, `EC-08`, `AC-13`.

```mermaid
flowchart LR
    B01["FL09-S01: Nhập Vendor Bill (Chống trùng)"] --> B02["FL09-S02: Chạy 3-Way Match 3 cột"]
    B02 -->|"Khớp / Trong sai số"| OK["FL09-S03: Ghi sổ AP & Actual Spent"]
    B02 -->|"Vượt sai số"| BLK["BLOCKED_MISMATCH (Khóa thanh toán)"]
    BLK --> OV["FL09-S04: Debit Note hoặc CFO Override"]
    OV --> OK
```

**Bảng Thao Tác Chi Tiết (`FL09`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL09-S01` | Kế toán AP · Desktop | Menu Mua hàng → mục Hóa đơn NCC → nút "Nhập hóa đơn NCC" | Chọn NCC, nhập ký hiệu hóa đơn, số hóa đơn, ngày hóa đơn, ngày đến hạn thanh toán, liên kết `PO` (hệ thống tự kéo các dòng đã nhận `GR`/đã nghiệm thu `SES` chưa xuất hóa đơn); chỉnh lại số lượng/đơn giá đúng như bản hóa đơn NCC gửi; bấm "Lưu & kiểm tra đối chiếu" | Chống trùng `(NCC, ký hiệu, số hóa đơn)` (`BR-P09`); số lượng `> 0`; tự động quy đổi `UoM` về `Base UoM` (`EC-08`) | Kiểm tra khóa trùng hóa đơn; tính thuế VAT và tổng tiền bằng `BigDecimal`; gọi động cơ `3-Way Matching` đối chiếu `PO <-> GR/SES <-> Vendor Bill` | Mở ngay giao diện đối chiếu 3 cột (`Split-View`) hiển thị từng dòng: cột `PO`, cột `GR/SES`, cột `Hóa đơn` và cột chênh lệch | Trùng số hóa đơn/ký hiệu của cùng NCC -> `409` chặn lưu và chỉ rõ hóa đơn cũ đã nhập |
| `FL09-S02` | Kế toán AP · Desktop | Màn Đối chiếu 3 chiều (`3-Column Split-View`) | Rà soát từng dòng được tô nổi màu cảnh báo (lệch SL vượt `Qty Tolerance` hoặc lệch đơn giá vượt `Price Tolerance`) và xem chi tiết phần trăm/số tiền chênh lệch | Ngưỡng sai số `Tolerance %` hoặc số tiền cố định đọc từ chính sách doanh nghiệp (`EC-07`) | Đánh giá từng dòng và toàn hóa đơn: nếu tất cả đạt -> `MATCHED`; nếu bất kỳ dòng nào vượt ngưỡng -> `BLOCKED_MISMATCH` | Hóa đơn `BLOCKED_MISMATCH` bị khóa nút lập phiếu chi; hiển thị rõ 2 hướng xử lý: "Yêu cầu giảm trừ / trả hàng" hoặc "Đề nghị duyệt ngoại lệ" | Hàng lỗi QC chưa loại trừ (`EC-04`) -> tô đỏ rõ đúng SL lỗi cần xử lý |
| `FL09-S03` | Kế toán AP · Desktop | Hóa đơn trạng thái `MATCHED` → nút "Ghi sổ công nợ" | Kiểm tra lại tài khoản công nợ, ngày đến hạn và tổng tiền; bấm "Ghi sổ công nợ" | Chỉ khả dụng khi `MATCHED` (không bị khóa lệch) | Ghi Có (+) vào **Sổ Công nợ Phải trả Bất biến (`AP Ledger`)** (`BR-P13`); giải phóng `Committed Amount` tương ứng sang `Actual Spent` trên ngân sách; cập nhật điểm `Match Compliance %` | Trạng thái chuyển `READY_FOR_PAYMENT`; mở nút "Lập phiếu chi" | Cố tình ghi sổ hóa đơn đang `BLOCKED_MISMATCH` -> chặn `409` |
| `FL09-S04` | Kế toán AP → CFO · Desktop | Hóa đơn `BLOCKED_MISMATCH` → nút "Đề nghị duyệt ngoại lệ (`Variance Override`)" → CFO bấm "Duyệt ngoại lệ" / "Từ chối" | Kế toán nhập lý do giải trình sai số + đính kèm xác nhận của NCC và bấm "Gửi duyệt ngoại lệ"; CFO kiểm tra chênh lệch, bấm "Phê duyệt ngoại lệ" hoặc "Từ chối" | Người duyệt ngoại lệ **khác người lập `PO` và khác Kế toán nhập hóa đơn** (`SoD`, `BR-P15`); bắt buộc lý do | Khi CFO duyệt -> ghi nhận chênh lệch vào tài khoản chênh lệch giá mua, chuyển hóa đơn sang `MATCHED` / `READY_FOR_PAYMENT`, ghi nhật ký duyệt và diff bất biến | Khóa thanh toán được mở; trên chi tiết hóa đơn lưu huy hiệu "Đã duyệt ngoại lệ" kèm người duyệt và lý do | Vi phạm `SoD` -> `403`; thiếu lý do -> báo lỗi inline |
| `FL09-S05` | Kế toán AP · Desktop | Màn Đối chiếu 3 chiều (`BLOCKED_MISMATCH`) → nút "Chạy đối chiếu lại" | Sau khi Kho nhập bổ sung phần thiếu, hoàn tất QC đạt, hoặc sau khi `Debit Note` giảm trừ đã được ghi sổ: bấm "Chạy đối chiếu lại" | Hóa đơn chưa ghi sổ `AP Ledger` và chưa hủy | Chạy lại động cơ `3-Way Matching` (cộng dồn `GR/SES` và trừ `Debit Note` mới nhất theo ma trận 5 kết quả §1.5); cập nhật `match_status` và lưu vết lần chạy | Nếu hết lệch -> tự chuyển `MATCHED` và mở khóa nút "Ghi sổ công nợ" (không cần xin `Variance Override`); nếu vẫn lệch -> chỉ rõ dòng còn lệch | Hóa đơn đã `POSTED` -> ẩn nút |

---

### 3.10. `FL10` — Thanh Toán NCC (`Payment / Prepayment`), `AP Ledger`, `AP Aging` & Phân Tích Chi Tiêu

- **Mục tiêu:** Quản lý đầy đủ tạm ứng trước theo `PO`, chi trả cấn trừ nhiều hóa đơn, đối soát sổ công nợ bất biến, kiểm soát tuổi nợ và phân tích biến động giá mua.
- **Điều kiện tiên quyết:** Có hóa đơn `READY_FOR_PAYMENT` hoặc `PO` được phép tạm ứng; NCC không đang có phiếu đổi STK chờ duyệt.
- **Kết quả sau luồng:** Công nợ phải trả giảm chính xác; báo cáo tuổi nợ 5 rổ và báo cáo chi tiêu chính xác theo dữ liệu thực tế.
- **Liên kết:** `US-S15-17`, `US-S15-19`, `US-S15-20`, `BR-P13`, `AC-14`, `AC-16`.

**Bảng Thao Tác Chi Tiết (`FL10`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL10-S01` | Kế toán AP · Desktop | Menu Mua hàng → mục Công nợ & Thanh toán → thẻ Thanh toán → nút "Lập phiếu chi / Tạm ứng" | Chọn NCC, chọn loại (`Thanh toán hóa đơn` hoặc `Tạm ứng theo PO`), chọn tài khoản ngân hàng thụ hưởng (lấy từ STK đã duyệt), nhập ngày chi, phương thức, số tiền và phân bổ số tiền vào 1 hoặc nhiều hóa đơn (hoặc chọn `PO` tạm ứng); bấm "Xác nhận ghi sổ chi" | Số tiền phân bổ `<=` dư nợ còn lại của từng hóa đơn; **chặn nếu NCC đang có yêu cầu đổi STK chờ duyệt** (`FL01-S04`) | Ghi Nợ (-) vào `AP Ledger` bất biến (`BR-P13`); cập nhật trạng thái hóa đơn (`PARTIALLY_PAID` / `PAID`); nếu là tạm ứng thì tăng `Vendor Advance Balance` | Số dư nợ của NCC giảm ngay; danh sách hóa đơn cập nhật còn nợ | NCC đang bị khóa chi do chờ duyệt đổi STK -> `409` thông báo rõ lý do; phân bổ vượt dư nợ -> `400` |
| `FL10-S02` | Kế toán AP / CFO · Desktop | Hóa đơn `READY_FOR_PAYMENT` hoặc phiếu chi mới → nút "Cấn trừ tạm ứng / Debit Note" | Chọn các khoản tạm ứng `Prepayment` hoặc `Debit Note` còn dư của cùng NCC để cấn trừ vào hóa đơn đích; bấm "Áp dụng cấn trừ" | Tổng cấn trừ `<= min(dư tạm ứng/debit note, dư nợ hóa đơn)` | Ghi bút toán cấn trừ bất biến liên kết 2 chiều chứng từ nguồn và hóa đơn | Dư nợ hóa đơn và số dư tạm ứng giảm chính xác cùng lúc | Khác NCC -> không hiển thị và chặn API `400` |
| `FL10-S03` | Kế toán AP / CFO / Kiểm toán · Desktop | Mục Công nợ & Thanh toán → thẻ Sổ công nợ (`AP Ledger`) & thẻ Tuổi nợ (`AP Aging`) | Chọn ngày chốt báo cáo (`asOf`), lọc theo NCC/nhóm NCC/chi nhánh; bấm xem từng rổ tuổi nợ (`Trong hạn`, `1–30`, `31–60`, `61–90`, `>90 ngày`) để mở danh sách hóa đơn chi tiết | Chỉ đọc; phân loại tuổi nợ tính theo `asOf - due_date` | Tổng hợp trực tiếp từ `AP Ledger` bất biến + số dư hóa đơn; hỗ trợ xuất tệp báo cáo | Bảng tuổi nợ hiển thị tổng từng rổ và tổng phải trả; dòng quá hạn nổi bật rõ | Chọn khoảng ngày sai -> báo lỗi lọc |
| `FL10-S04` | Quản lý mua hàng / CFO · Desktop | Menu Mua hàng → mục Báo cáo chi tiêu (`Spend Analytics`) & Đơn trễ giao (`PO Overdue`) | Chuyển thẻ `Chi tiêu theo phòng ban`, `Chi tiêu theo NCC`, `Chi tiêu theo nhóm hàng`, `Biến động giá mua`, `Đơn trễ giao`; lọc khoảng thời gian, chi nhánh, phòng ban; bấm vào dòng để xem chứng từ gốc | Dữ liệu thực từ `PO`, `Vendor Bill`, `GR/SES` | Tổng hợp theo bộ lọc URL; gửi cảnh báo `in-app-notification` chủ động khi có `PO` quá hạn giao hoặc nợ sắp đến hạn chi / sắp hết hạn chiết khấu thanh toán sớm | Hiển thị bảng phân tích cố định header/footer và biểu đồ xu hướng gọn gàng | Chưa có giao dịch kỳ chọn -> trạng thái rỗng rõ ràng |
| `FL10-S05` | Kế toán AP → CFO · Desktop | Thẻ Thanh toán → dòng phiếu chi `POSTED` → menu chuột phải "Đề nghị đảo phiếu chi" → CFO duyệt | Khi nhập nhầm số tiền/NCC hoặc ngân hàng hoàn trả giao dịch: nhập lý do đảo bắt buộc và bấm "Gửi duyệt đảo"; CFO kiểm tra và bấm "Duyệt đảo phiếu chi" | Chỉ áp dụng cho phiếu chi `POSTED` chưa từng đảo; người duyệt khác người lập phiếu chi (`SoD`, `BR-P24`) | Không xóa phiếu gốc: sinh bút toán đảo bất biến trên `AP Ledger` (+ Có trả lại công nợ), mở lại đúng phần dư nợ các hóa đơn đã cấn trừ trước đó (`EC-12`) | Phiếu gốc đổi nhãn `Đã đảo`, hiển thị liên kết tới bút toán đảo; tuổi nợ và số dư hóa đơn cập nhật ngay | Tự duyệt đảo -> `403`; đã đảo trước đó -> `409` |

---

### 3.11. `FL11` — Trả Lại Hàng Mua (`Purchase Return`) & Giảm Trừ Công Nợ (`Debit Note`)

- **Mục tiêu:** Bảo đảm chỉ giảm trừ công nợ NCC khi kho đã thực sự xuất trả hàng lỗi rời kho, xử lý sạch cả trường hợp đã thanh toán trước 100%.
- **Điều kiện tiên quyết:** Có `PO/GR` đã nhận hàng hóa `STOCKABLE` (đạt hoặc lỗi QC) còn số lượng chưa trả.
- **Kết quả sau luồng:** Kho xuất trả `SUPPLIER_RETURN` thành công; `Debit Note` tự sinh và cấn trừ công nợ hoặc ghi nhận khoản phải thu NCC.
- **Liên kết:** `US-S15-18`, `BR-P11`, `BR-P13`, `EC-10`, `AC-15`.

**Bảng Thao Tác Chi Tiết (`FL11`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL11-S01` | Buyer / Thủ kho · Desktop | Menu Mua hàng → mục Trả hàng NCC → nút "Tạo phiếu trả hàng" (hoặc từ chi tiết `PO`) | Chọn `PO` và phiếu nhập `GR` gốc, nhập số lượng trả từng dòng (gợi ý sẵn số lượng lỗi QC nếu có), chọn lý do trả, đính kèm biên bản/ảnh lỗi; bấm "Lưu nháp" → "Gửi duyệt / Gửi kho" | Số lượng trả `<=` SL đã nhận (đạt + lỗi QC) chưa từng trả trên `PO/GR` gốc (`BR-P11`) | Lưu phiếu trả trạng thái `DRAFT` / `PENDING_APPROVAL`; sau khi duyệt (nếu bật `workflow`) gửi lệnh xuất trả `SUPPLIER_RETURN` nội bộ sang `inventory` và chuyển `WAITING_WAREHOUSE` | Phiếu hiển thị trạng thái `Chờ kho xuất trả` kèm mã lệnh kho; **chưa tạo `Debit Note`** ở bước này | SL trả vượt số lượng còn được phép trả -> `400` báo rõ số tối đa; module `inventory` tắt -> chặn gửi kho (`403`) |
| `FL11-S02` | Hệ thống · Tự động | Sau khi Kho xác nhận xuất trả rời kho (`OUTBOUND_POSTED`) | Nhận sự kiện hoàn tất xuất trả từ `inventory` (idempotent theo `event_id`) | Mã `PURCHASE_RETURN`, số lượng thực xuất trả | Chuyển phiếu trả sang `RETURNED`; **tự động sinh chứng từ giảm trừ công nợ (`Debit Note`)** theo đơn giá của `PO/GR` gốc; ghi Nợ (-) vào `AP Ledger` (nếu hóa đơn đã thanh toán 100% -> ghi vào `Vendor Advance Balance` theo `EC-10`) | Trên phiếu trả hàng hiện liên kết mở `Debit Note` vừa sinh; số dư công nợ NCC tự cập nhật | Nếu chưa có hóa đơn nào ghi nợ cho đơn đó -> ghi giảm trừ chờ cấn trừ hóa đơn về sau |
| `FL11-S03` | Kế toán AP · Desktop | Mục Trả hàng NCC → thẻ Chứng từ giảm trừ (`Debit Note`) → nút "In / Gửi NCC" | Rà soát chứng từ `Debit Note`, bấm "In / Gửi NCC" để xuất PDF và gửi email cho NCC qua `?drawer=doc-output` | `Debit Note` ở trạng thái `POSTED` / `APPLIED` | Gọi `document-template` kết xuất PDF và lưu vết hash đối chiếu tệp gửi email (`BR-P19`) | Cập nhật nhật ký gửi email trên chi tiết `Debit Note` | Module `document-template` tắt -> thông báo tạm ngưng |
| `FL11-S04` | Kế toán AP · Desktop | Thẻ `Debit Note` (khoản phải thu do đã trả trước 100%) → nút "Ghi nhận NCC hoàn tiền" | Chọn nhánh hoàn tiền mặt/chuyển khoản từ NCC (thay vì cấn trừ hóa đơn sau), nhập ngày nhận tiền, số tiền hoàn, số chứng từ ngân hàng; bấm "Xác nhận hoàn tiền" | Số tiền hoàn `<=` số dư chưa cấn trừ của `Debit Note` (`EC-10`) | Giảm số dư phải thu NCC (`Vendor Advance Balance`), chuyển `Debit Note` sang `APPLIED` khi về 0, ghi bút toán bất biến trên `AP Ledger` | Thẻ công nợ NCC hiển thị đúng trạng thái đã thu hồi đủ tiền | Số tiền hoàn vượt số dư -> `400` báo lỗi inline |

---

### 3.12. `FL12` — Lưu Vết Kiểm Toán 4 Tầng (`Audit & Lineage`) & Cấu Hình Chính Sách Mua Hàng

- **Mục tiêu:** Đáp ứng kiểm toán nội bộ/tài chính với bằng chứng bất biến 4 tầng và cho phép doanh nghiệp tự điều chỉnh mức độ kiểm soát.
- **Điều kiện tiên quyết:** Người dùng có quyền xem kiểm toán (tầng Audit) hoặc `TENANT_ADMIN` (tầng Cấu hình).
- **Kết quả sau luồng:** Mọi thay đổi nhạy cảm và chuỗi liên kết chứng từ tra cứu được chỉ với 1 lần mở ngăn xếp chồng.
- **Liên kết:** `US-S15-24`, `US-S15-25`, `BR-P15`, `BR-P16`, `AC-21`.

**Bảng Thao Tác Chi Tiết (`FL12`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL12-S01` | Kiểm toán / CFO / Quản lý · Desktop | Bất kỳ màn hình NCC hoặc chứng từ nào → nút "Lịch sử & Kiểm toán" (hoặc menu chuột phải) | Mở ngăn xếp chồng (`?drawer=audit`), chuyển qua 4 thẻ: **(1)** Tiến trình phê duyệt, **(2)** Lịch sử sửa trường nhạy cảm (Trước/Sau), **(3)** Cây truy vết chuỗi chứng từ (`PR -> RFQ -> PO -> GR/SES -> Bill -> Payment / Return / Debit Note`), **(4)** Sổ cái liên quan | Quyền xem kiểm toán đúng phạm vi dữ liệu; chỉ đọc 100% | Truy vấn 4 bảng/sổ bất biến (không cho sửa/xóa); cho phép bấm trực tiếp vào bất kỳ nút nào trên cây chứng từ để mở xem chứng từ tương ứng | Đồng bộ thẻ đang xem lên URL (`&auditTab=approval\|diff\|lineage\|ledger`); hiển thị rõ người thao tác, thời gian, giá trị cũ/mới, lý do | Thiếu quyền xem chi tiết một chứng từ trong cây -> hiển thị mã tóm tắt bị khóa, không lộ dữ liệu ngoài quyền |
| `FL12-S02` | Quản trị doanh nghiệp (`TENANT_ADMIN`) · Desktop | Cài đặt → Mua hàng (`/settings/apps/purchasing`) → thẻ Chính sách chung | Bật/tắt: bắt buộc `AVL` chặt (`strict_avl_required`), ngưỡng giá trị bắt buộc `RFQ >= 2–3 NCC`, chính sách vượt ngân sách (`Cảnh báo & ngoại lệ` / `Chặn cứng`), ngưỡng sai số `3-Way Match` (% giá, số tiền giá, % số lượng), ngưỡng tăng giá trị `PO Change Order` cần duyệt lại, trọng số 3 chỉ số `Scorecard` (tổng = 100%), chế độ `SoD`; bấm "Lưu cấu hình" | Tổng trọng số `Scorecard` phải đúng `100%`; các tỷ lệ `%` trong `[0..100]` | Lưu cấu hình theo doanh nghiệp; ghi diff trước/sau vào tầng kiểm toán 2; áp dụng cho các giao dịch mới sau thời điểm lưu | Thông báo đã lưu cấu hình; các quy tắc hiệu lực ngay | Tổng trọng số `!= 100%` -> báo lỗi inline không cho lưu |

---

### 3.13. `FL13` — Tùy Biến Biểu Mẫu Động (`form`) & Kết Xuất/In Ký/Gửi Email (`document-template`)

- **Mục tiêu:** Cho phép từng doanh nghiệp và từng chi nhánh bổ sung trường dữ liệu đặc thù không cần sửa mã nguồn, đồng thời thống nhất toàn bộ đầu ra in ấn/email qua `document-template`.
- **Điều kiện tiên quyết:** Module `form` (Sprint 08) và `document-template` (Sprint 16) đang hoạt động.
- **Kết quả sau luồng:** Biểu mẫu áp dụng đúng kế thừa 3 tầng; chứng từ lịch sử mở lại đúng phiên bản biểu mẫu cũ; bản in/email đúng chuẩn trình ký.
- **Liên kết:** `US-S15-26`, `US-S15-27`, `BR-P17`, `BR-P18`, `BR-P19`, `AC-22`, `AC-23`.

**Bảng Thao Tác Chi Tiết (`FL13`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL13-S01` | Quản trị doanh nghiệp · Desktop | Cài đặt Mua hàng → thẻ Biểu mẫu động | Chọn loại chứng từ (`Supplier KYC`, `PR`, `RFQ`, `PO`, `SES`, `Vendor Bill`, `Purchase Return`), chọn phạm vi áp dụng (`Toàn doanh nghiệp` hoặc `Chi nhánh cụ thể`), bấm "Mở trình thiết kế biểu mẫu" để thêm trường/bảng tính `GRID`/ảnh/chữ ký/điều kiện ẩn-hiện, rồi xuất bản phiên bản mới | **Cấm xóa hoặc đổi kiểu các trường lõi hệ thống** (`system_locked = true`, `BR-P17`); hỗ trợ kế thừa 3 tầng (`BR-P18`) | Gọi giao diện quản trị `form` giữ nguyên phiên bản cũ cho chứng từ đã lưu; trường mới tự khả dụng làm điều kiện rẽ nhánh `workflow` và cột lọc trên bảng dữ liệu | Danh sách biểu mẫu hiển thị số phiên bản đang hiệu lực theo từng chi nhánh | Cố tình xóa trường lõi -> bị khóa kèm tooltip nghiệp vụ giải thích trường dùng cho tính toán/sổ cái |
| `FL13-S02` | Mọi người dùng · Desktop & Mobile | Mở lại bất kỳ chứng từ nào đã lưu | Xem hoặc in chứng từ lịch sử | Chứng từ đã có dữ liệu mở rộng | Hệ thống nạp chính xác cặp `(form_id, form_version)` lúc chứng từ được tạo (không bị lệch bởi phiên bản mới) | Toàn bộ trường mở rộng, bảng `GRID`, ảnh và chữ ký hiển thị đúng nguyên trạng | Trường cũ đã gỡ ở bản mới vẫn đọc đủ trên chứng từ lịch sử |
| `FL13-S03` | Buyer / Kế toán / Người nghiệm thu · Desktop | Màn hình `PR`, `RFQ`, `PO`, `Blanket`, `SES`, `Debit Note` → nút "In / Xuất / Gửi email" | Mở ngăn `?drawer=doc-output`, chọn mẫu in, định dạng (`PDF`, `DOCX`, `XLSX`), xem trước trực tiếp (bản nháp có `Watermark`, bản đã duyệt có mã QR xác thực), rồi bấm "Tải tệp", "In" hoặc "Gửi email" | Chặn xuất bản chính thức không watermark khi chứng từ chưa duyệt xong (`BR-P19`); gửi `RFQ` tách riêng từng NCC | Gọi API nội bộ `document-template`, lưu lịch sử xuất và mã đối chiếu tệp | Tải tệp hoặc thông báo đã gửi email thành công; lưu nhật ký gửi trên chứng từ | Module `document-template` tắt -> thông báo tạm ngưng rõ ràng |

---

### 3.14. `FL14` — Tác Nghiệp Tối Giản Trên Mobile Ionic (`390×844`)

- **Mục tiêu:** Giải quyết nhanh các tác vụ phát sinh ngoài hiện trường và phê duyệt tức thì cho Quản lý trên màn hình nhỏ (`>= 40×40px`, không tràn ngang).
- **Điều kiện tiên quyết:** Người dùng đăng nhập trên Mobile/viewport di động và có quyền tương ứng.
- **Kết quả sau luồng:** Thực hiện trọn vẹn 5 tác vụ tối giản mà không cần máy tính.
- **Liên kết:** `US-S15-23`, `BR-P01`, `BR-P15`, `AC-18`, `AC-19`, `AC-20`.

**Bảng Thao Tác Chi Tiết (`FL14`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL14-S01` | Nhân viên PB · Mobile | Thanh tab dưới → "Đề nghị mua" → nút "+" (`>= 40px`) | Chọn phòng ban, ngày cần hàng, thêm dòng nhu cầu nhanh (hàng hóa hoặc dịch vụ), điền trường bắt buộc biểu mẫu động, bấm "Gửi duyệt" (hoặc "Lưu nháp") | Như `FL04-S01`/`FL04-S04`; vùng chạm mọi control `>= 40px` | Kiểm ngân sách & gửi duyệt `workflow` | Chuyển về danh sách `PR`, hiện thông báo thành công | Lỗi validation hiển thị inline không xô lệch màn |
| `FL14-S02` | Trưởng PB / Quản lý / CFO · Mobile | Thanh tab dưới → "Chờ duyệt" | Chạm vào từng thẻ `PR`, `PO` hoặc `Chọn thầu` để xem tóm tắt ngân sách còn lại, điểm NCC và lý do giải trình (nếu có); chạm "Phê duyệt" hoặc "Từ chối" (nhập lý do) | Kiểm tra `SoD` giống hệt Desktop | Cập nhật quyết định duyệt trên `workflow`, lưu audit bất biến | Thẻ biến mất khỏi hàng chờ kèm thông báo thành công | Tự duyệt -> `403` báo rõ lý do nghiệp vụ |
| `FL14-S03` | Người nghiệm thu (`Service Acceptor`) · Mobile | Thanh tab dưới → "Nghiệm thu" | Chọn `PO` dịch vụ đang chờ, nhập % / khối lượng đợt này, chụp ảnh hiện trường trực tiếp từ camera, ký tay lên khung chữ ký, chạm "Gửi nghiệm thu" | Kiểm `SoD` (`Acceptor != Buyer`); ảnh hợp lệ | Tải ảnh và chữ ký, lưu `SES` kèm `form_version`, gửi duyệt | Hiển thị biên bản `SES` ở trạng thái `Chờ duyệt` | Không cấp quyền camera -> cho chọn ảnh từ thư viện; thiếu chữ ký -> lỗi inline |
| `FL14-S04` | Buyer / Quản lý · Mobile | Thanh tab dưới → "Nhà cung cấp" | Tìm kiếm nhanh tên/MST, xem thông tin liên hệ (chạm gọi/email nhanh) và điểm `Scorecard` | Chỉ đọc trên Mobile | Truy vấn NCC theo quyền | Hiển thị thẻ liên hệ gọn, không tràn ngang | Không tìm thấy -> trạng thái rỗng rõ ràng |
| `FL14-S05` | Quản lý / Buyer / Người nghiệm thu · Mobile | Chi tiết `PO` hoặc `SES` → nút "..." (Action Sheet `>= 40px`) → "Xem / Chia sẻ PDF" | Mở xem trước PDF, chạm "Tải về" hoặc "Chia sẻ" | Chức năng thay thế menu chuột phải trên di động | Lấy tệp PDF từ `document-template` (có watermark nếu chưa duyệt) | Mở trình xem PDF / hộp thoại chia sẻ của thiết bị | Không thực hiện `3-Way Match` hoặc thiết kế biểu mẫu trên Mobile (chỉ hiển thị thông báo dùng Web máy tính) |

### 3.15. `FL15` — Khởi Tạo Nhanh Doanh Nghiệp Nhỏ (`SME Starter Pack`: Biểu Mẫu, Danh Mục, Quy Trình & Dữ Liệu Mẫu Test)

- **Mục tiêu:** Giúp một doanh nghiệp nhỏ bật module `purchasing` lên là **chạy được ngay** (đủ biểu mẫu, mẫu in, danh mục, quy trình duyệt cơ bản) và cung cấp bộ dữ liệu mẫu test tách biệt để dùng thử/kiểm thử rồi xóa sạch an toàn.
- **Điều kiện tiên quyết:** Module `purchasing` (cùng `form`, `workflow`, `catalog`, `document-template`) đang `ACTIVE`.
- **Kết quả sau luồng:** Lớp A có mặt tự động (0 giao dịch giả); Lớp B nạp/xóa sạch idempotent chỉ tác động bản ghi `is_demo_data = true`.
- **Liên kết:** `US-S15-28`..`US-S15-31`, `BR-P20`, `BR-P21`, `EC-14`, `AC-24`..`AC-27`.

```mermaid
flowchart LR
    En["FL15-S01: Bật module -> Auto Seed Lớp A"] --> Chk["FL15-S02: Kiểm tra SME Readiness & Đồng bộ"]
    Chk --> Demo["FL15-S03: Nạp dữ liệu mẫu Lớp B (tùy chọn)"]
    Demo --> Use["Chạy thử toàn bộ chu trình P2P"]
    Use --> Reset["FL15-S04: Xóa sạch dữ liệu mẫu (giữ dữ liệu thật)"]
```

**Bảng Thao Tác Chi Tiết (`FL15`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL15-S01` | Hệ thống · Tự động | Khi bật module `purchasing` cho một doanh nghiệp mới | Không cần thao tác tay — hệ thống tự khởi chạy bộ khởi tạo mặc định **Lớp A (`Production Default Seed`)** | Idempotent; **tuyệt đối không tạo giao dịch giả** (`BR-P20`); không ghi đè mục doanh nghiệp đã tự sửa | Nạp lần lượt: **(1)** 7 nhóm danh mục `catalog` (Phụ lục B), **(2)** `pur_tenant_policies` mặc định SME, **(3)** 7 biểu mẫu `form` (Phụ lục A), **(4)** 6 mẫu in/email `document-template` (Phụ lục A), **(5)** 9 quy trình duyệt `workflow` SME (Phụ lục C) | Toàn bộ danh sách lựa chọn, biểu mẫu, mẫu in và quy trình duyệt sẵn sàng ngay lần mở đầu tiên | Một module phụ thuộc đang tắt -> bỏ qua phần đó, ghi trạng thái `Thiếu` tại bảng kiểm tra sẵn sàng (`FL15-S02`) |
| `FL15-S02` | Quản trị DN (`TENANT_ADMIN`) · Desktop | Cài đặt → Mua hàng (`/settings/apps/purchasing?section=starter`) | Xem bảng **Kiểm tra sẵn sàng cho DN nhỏ** (hiển thị số lượng đã có / tổng chuẩn của: 7 biểu mẫu, 6 mẫu in, 7 nhóm danh mục, 9 quy trình, chính sách SME), bấm **"Đồng bộ cấu hình mặc định còn thiếu"** | Quyền `purchasing:settings:manage`; chỉ bổ sung phần còn thiếu, cấm ghi đè cấu hình đã chỉnh sửa | Gọi lại bootstrap **Lớp A** idempotent theo từng thành phần còn thiếu; ghi nhật ký đồng bộ | Tất cả dòng trạng thái chuyển `Sẵn sàng` kèm số lượng đầy đủ | Thiếu quyền -> ẩn nút/403; module đích (`form`/`workflow`/`document-template`) tắt -> báo rõ cần bật lại |
| `FL15-S03` | Quản trị DN / QA · Desktop | Cài đặt Mua hàng → thẻ Khởi tạo DN nhỏ → khối Dữ liệu mẫu dùng thử → nút **"Nạp dữ liệu mẫu dùng thử"** | Đọc thông báo phạm vi (chỉ tạo dữ liệu minh họa **Công ty TNHH TM & SX Minh An** gắn nhãn `DEMO`), xác nhận trong ngăn trượt và bấm **"Bắt đầu nạp dữ liệu mẫu"** | Chỉ khả dụng cho `TENANT_ADMIN` / môi trường cho phép dùng thử; mọi bản ghi đều mang cờ **`is_demo_data = true`** và mã tiền tố `DEMO-` (`BR-P20`) | Gọi `PurchasingDemoDataSeeder` tạo idempotent trọn bộ dữ liệu tại **Phụ lục D** (5 NCC, 3 ngân sách, `AVL`, bảng giá, `PR`, `RFQ`, `Blanket`, `PO`, `GR/QC`, `SES`, `Landed Cost`, `Vendor Bill`, `Payment`, `Purchase Return`, `Debit Note`) | Hiện thanh huy hiệu nhỏ báo đang có dữ liệu mẫu dùng thử; mở các màn danh sách thấy ngay kịch bản đầy đủ để trải nghiệm/QA | Đã nạp trước đó -> không tạo bản trùng, trả thông báo "Dữ liệu mẫu đã sẵn sàng" |
| `FL15-S04` | Quản trị DN / QA · Desktop | Cài đặt Mua hàng → thẻ Khởi tạo DN nhỏ → nút **"Xóa sạch dữ liệu mẫu"** | Bấm "Xóa sạch dữ liệu mẫu", mở ngăn xác nhận hiển thị số lượng bản ghi `DEMO` sẽ xóa, nhập đúng chuỗi xác nhận `XOA DEMO`, bấm **"Xác nhận xóa dữ liệu mẫu"** | **Chỉ xóa bản ghi có `is_demo_data = true`**; cấm đụng tới bất kỳ bản ghi thật nào (`EC-14`) | Xóa theo đúng thứ tự phụ thuộc khóa ngoại chỉ trên phạm vi `is_demo_data = true` (kể cả dòng sổ mẫu, giữ nguyên cấu hình Lớp A và toàn bộ dữ liệu thật); ghi nhật ký kiểm toán hành động xóa | Số lượng bản ghi `DEMO` về `0`, dữ liệu thật còn nguyên vẹn 100%, hiển thị báo cáo tóm tắt số bản ghi đã dọn | Nhập sai mã xác nhận -> khóa nút xác nhận; thiếu quyền -> `403` |

---

## 4. Bộ Quy Tắc Nghiệp Vụ (`BR-P01` – `BR-P19`), Tình Huống Biên (`EC-01` – `EC-10`) & User Stories (`US-S15-01` – `US-S15-27`)

### 4.1. Bộ quy tắc nghiệp vụ (`BR-P01` – `BR-P19`)

| Mã BR | Quy tắc bắt buộc | Luồng `FLxx-Syy` áp dụng |
| :--- | :--- | :--- |
| `BR-P01` | Cô lập dữ liệu theo `tenant_id` đã xác thực; phạm vi xem/tạo theo chi nhánh/phòng ban. | `FL01`–`FL14` |
| `BR-P02` | Phân tách rạch ròi `STOCKABLE` (qua Kho `inventory`) vs `SERVICE_OR_EXPENSE` (nghiệm thu `SES`). | `FL04-S01`, `FL07-S01`, `FL07-S02`, `FL08-S02` |
| `BR-P03` | Chặn `RFQ/PO` cho NCC `BLACKLISTED`; chặn ngoài `AVL` khi bật `strict_avl_required`. | `FL01-S06`, `FL02-S01`, `FL05-S01`, `FL07-S01` |
| `BR-P04` | Kiểm tra ngân sách đồng thời bằng khóa dòng (`SELECT FOR UPDATE`) tại bước gửi/duyệt `PR` và `PO`. | `FL03-S02`, `FL04-S04`, `FL04-S05`, `FL07-S02` |
| `BR-P05` | Chọn NCC không phải giá thấp nhất trên `RFQ` bắt buộc nhập lý do giải trình và duyệt cấp trên. | `FL05-S04`, `FL05-S05`, `FL05-S06` |
| `BR-P06` | Tổng `Release PO` không vượt trần `max_amount/max_qty` của Hợp đồng khung dưới khóa đồng thời. | `FL06-S02` |
| `BR-P07` | `PO Change Order` không giảm SL dưới `max(received_qty, billed_qty)`; tăng vượt ngưỡng bắt buộc duyệt lại. | `FL07-S03` |
| `BR-P08` | `purchasing` không tự cộng/trừ tồn kho; mọi biến động kho đi qua hợp đồng nội bộ `inventory`. | `FL07-S02`, `FL08-S01`, `FL08-S05`, `FL11-S01` |
| `BR-P09` | Chặn tuyệt đối nhập 2 `Vendor Bill` trùng `(NCC, ký hiệu, số hóa đơn)` đang hiệu lực. | `FL09-S01` |
| `BR-P10` | Bắt buộc `3-Way Match` trước khi thanh toán; hóa đơn `BLOCKED_MISMATCH` khóa chi tới khi giải quyết. | `FL09-S02`, `FL09-S03`, `FL09-S04` |
| `BR-P11` | SL trả hàng không vượt SL đã nhận chưa trả; chỉ sinh `Debit Note` sau khi kho xác nhận xuất trả. | `FL11-S01`, `FL11-S02` |
| `BR-P12` | Điểm `Supplier Scorecard` tính tự động từ giao dịch thật; cấm chỉnh sửa tay điểm định lượng. | `FL02-S03`, `FL02-S04` |
| `BR-P13` | `AP Ledger` và `Budget Ledger` bất biến (chỉ thêm mới); sai sót xử lý bằng bút toán đảo/điều chỉnh. | `FL03-S03`, `FL09-S03`, `FL10-S01`, `FL11-S02` |
| `BR-P14` | Liên thông liên module theo chuẩn Modular Monolith (`ADR-S22-001`): chỉ gọi interface CDI công bố trong `api/` và sự kiện nội bộ `module_outbox_events` (phân trang trọn vẹn, cấm cắt cứng `size = 100`). | `FL02-S01`, `FL04-S02`, `FL04-S03`, `FL08-S01` |
| `BR-P15` | Bất kiêm nhiệm (`SoD`): cấm tự duyệt `PR/RFQ/PO/Change Order`; `Buyer != SES Acceptor`; `Maker-Checker` 2 mắt khi đổi STK NCC, gỡ `Blacklist`, duyệt `Variance Override`. | `FL01-S04`, `FL01-S05`, `FL04-S05`, `FL05-S06`, `FL07-S02`, `FL08-S02`, `FL09-S04`, `FL14-S02` |
| `BR-P16` | Lưu vết kiểm toán 4 tầng bất biến: lịch sử duyệt, diff trước/sau cấp trường nhạy cảm, cây truy vết chuỗi chứng từ, sổ cái chỉ thêm mới. | `FL01-S04`, `FL03-S02`, `FL12-S01`, `FL12-S02` |
| `BR-P17` | Mọi biểu mẫu dựng qua `form`; cấm xóa/đổi kiểu trường lõi hệ thống; lưu dữ liệu mở rộng kèm `form_version`. | `FL04-S01`, `FL08-S02`, `FL13-S01`, `FL13-S02` |
| `BR-P18` | Kế thừa biểu mẫu 3 tầng (`Chi nhánh -> Doanh nghiệp -> Mặc định`); trường động dùng được trong `workflow` và lọc bảng. | `FL04-S01`, `FL13-S01` |
| `BR-P19` | Kết xuất `PR/RFQ/PO/Blanket/SES/Debit Note` và gửi email hàng loạt qua `document-template`; bản nháp gắn `Watermark`, bản chính thức có mã QR; gửi `RFQ` tách biệt từng NCC. | `FL05-S02`, `FL07-S05`, `FL11-S03`, `FL13-S03`, `FL14-S05` |
| `BR-P20` | Tách biệt tuyệt đối Seed **Lớp A (`Production Default Seed`)** (tự động, idempotent, 0 giao dịch giả) và **Lớp B (`SME Demo/QA Test Dataset`)** (chỉ nạp khi Admin/QA kích hoạt, gắn cờ `is_demo_data = true` / tiền tố `DEMO-`, xóa sạch chỉ tác động bản ghi `DEMO`). | `FL15-S01`, `FL15-S02`, `FL15-S03`, `FL15-S04` |
| `BR-P21` | Chế độ `SoD` linh hoạt cho DN siêu nhỏ (`< 2` người duyệt): mặc định luôn bật `SoD` chặt; chỉ `TENANT_ADMIN`/`CFO` mới được bật `sod_relaxed_small_team` kèm lý do và ghi cảnh báo kiểm toán vào Tầng 2 (`Field Diff`). | `FL12-S02`, `FL15-S01` |
| `BR-P22` | Khi gộp nhiều `PR` của nhiều phòng ban vào 1 `PO`, giữ phân bổ tỷ trọng số lượng và ngân sách `Committed/Actual` theo đúng từng phòng ban nguồn (`pr_line_allocations`). | `FL04-S06`, `FL07-S02`, `FL09-S03` |
| `BR-P23` | Cảnh báo hết hạn giấy tờ pháp lý KYC của NCC trước `30` ngày qua `in-app-notification` và tự động phân hạng `Supplier Scorecard` (`A/B/C/D`). | `FL01-S08`, `FL02-S03` |
| `BR-P24` | Đảo phiếu chi (`Payment Reversal`) không xóa phiếu gốc: bắt buộc tạo bút toán đảo bất biến trên `AP Ledger`, mở lại dư nợ hóa đơn đã cấn trừ và được `CFO` (khác người lập) phê duyệt. | `FL10-S05` |

### 4.2. Tình huống biên (`EC-01` – `EC-10`)

| Mã EC | Tình huống biên | Kỳ vọng xử lý nghiệp vụ | Luồng liên quan |
| :--- | :--- | :--- | :--- |
| `EC-01` | 2 phòng ban gửi/duyệt `PR/PO` song song gây nguy cơ lố ngân sách | Khóa dòng ngân sách tuần tự; giao dịch đầu thành công, giao dịch sau thấy thiếu tiền và bị chặn/chuyển duyệt ngoại lệ | `FL04-S04`, `FL04-S05` |
| `EC-02` | Gộp 3 `PR` thành 1 `PO`, sau đó 1 phòng ban hủy nhu cầu | Chỉ cho hủy phần chưa xác nhận giao; giảm SL `PO`, trả ngân sách và giảm `Incoming` tại kho | `FL04-S06`, `FL04-S07` |
| `EC-03` | NCC giao 3 đợt và xuất 1 hóa đơn gộp hoặc 3 hóa đơn lẻ | `3-Way Match` luôn cộng dồn lũy kế `Accepted Qty` vs `Billed Qty` theo từng dòng `PO` | `FL08-S01`, `FL09-S01` |
| `EC-04` | Nhận 100 cái (95 đạt QC, 5 lỗi QC) nhưng hóa đơn tính cả 100 | Khóa `BLOCKED_MISMATCH` cho 5 cái lỗi; sau khi trả hàng/`Debit Note` 5 cái thì hóa đơn được thông qua | `FL08-S01`, `FL09-S02`, `FL11-S01` |
| `EC-05` | Hóa đơn phí vận chuyển (`Landed Cost`) về sau khi lô hàng đã bán 60% | 40% cộng vào giá trị tồn còn lại, 60% ghi nhận điều chỉnh giá vốn hàng đã xuất tại kho | `FL08-S04`, `FL08-S05` |
| `EC-06` | Chấm dứt sớm hợp đồng dịch vụ 12 tháng giữa chừng | Nghiệm thu `SES` cho phần đã làm, `Close Short` phần dư để giải phóng `Committed` ngân sách | `FL07-S04`, `FL08-S02` |
| `EC-07` | NCC tăng giá 1% do biến động chi phí | Nếu trong ngưỡng `Tolerance` thì thông qua và ghi chênh lệch giá mua; vượt ngưỡng thì khóa chờ duyệt ngoại lệ | `FL09-S02`, `FL09-S04` |
| `EC-08` | Đặt theo Thùng, kho đếm Lon, hóa đơn ghi Hộp | Tự động quy đổi tất cả về đơn vị gốc (`Base UoM`) trước khi so sánh báo giá và `3-Way Match` | `FL05-S03`, `FL09-S01` |
| `EC-09` | 2 Buyer tạo `Release PO` đồng thời làm vượt trần Hợp đồng khung | Khóa dòng Hợp đồng khung; đơn thứ 2 bị chặn chính xác khi phần trần còn lại không đủ | `FL06-S02` |
| `EC-10` | Trả hàng NCC cho đơn đã thanh toán trước 100% | `Debit Note` ghi nhận số dư tạm ứng/phải thu lại từ NCC để cấn trừ hóa đơn kỳ sau hoặc theo dõi phiếu thu hoàn tiền NCC (`FL11-S04`) | `FL11-S02`, `FL10-S02`, `FL11-S04` |
| `EC-11` | Gộp 2 `PR` của Phòng Sản xuất (60%) và Phòng Hành chính (40%) vào 1 `PO` | Cộng `Committed` và chuyển `Actual` ngân sách theo đúng tỷ lệ `60% / 40%` qua bảng phân bổ `pr_line_allocations` | `FL04-S06`, `FL07-S02` |
| `EC-12` | Đảo phiếu chi đã cấn trừ vào 2 hóa đơn cùng lúc | Bút toán đảo bất biến trên `AP Ledger`, đồng thời hoàn lại đúng số tiền dư nợ cho cả 2 hóa đơn đích | `FL10-S05` |
| `EC-13` | Hóa đơn bị `BLOCKED_QTY_MISMATCH` do lô QC cách ly, sau đó Kho duyệt `QC Pass` bổ sung | Kế toán bấm "Chạy đối chiếu lại" (`FL09-S05`) → tự chuyển `MATCHED` mà không cần xin `Variance Override` | `FL09-S05` |
| `EC-14` | Admin bấm "Xóa sạch dữ liệu mẫu" khi trên hệ thống đang có cả dữ liệu thật lẫn dữ liệu `DEMO` | Chỉ xóa đúng bản ghi `is_demo_data = true` (kể cả dòng sổ mẫu); giữ nguyên 100% dữ liệu thật và cấu hình Lớp A | `FL15-S04` |

### 4.3. Danh sách User Stories (`US-S15-01` – `US-S15-27`)

- **Nhóm A — NCC, `AVL` & Ngân sách:** `US-S15-01` (Hồ sơ Supplier 360 — `FL01`), `US-S15-02` (`AVL`, `MOQ`, `Lead-time`, bảng giá bậc — `FL02`), `US-S15-03` (Ngân sách phòng ban — `FL03`), `US-S15-04` (`Supplier Scorecard` tự động — `FL02`).
- **Nhóm B — `PR` & `RFQ`:** `US-S15-05` (Tạo & duyệt `PR` — `FL04`), `US-S15-06` (Tạo `PR` từ dưới `Min` / đơn bán — `FL04`), `US-S15-07` (Gộp `PR` & phát hành `RFQ` — `FL04`, `FL05`), `US-S15-08` (So sánh báo giá & tách chọn thầu — `FL05`).
- **Nhóm C — `PO` & Hợp đồng khung:** `US-S15-09` (`Blanket Order` & `Release PO` — `FL06`), `US-S15-10` (`Standard PO` tách luồng — `FL07`), `US-S15-11` (`PO Change Order` — `FL07`).
- **Nhóm D — Nhận hàng, `SES`, `Landed Cost` & `3-Way Match`:** `US-S15-12` (Đồng bộ `GR/QC` — `FL08`), `US-S15-13` (Nghiệm thu `SES` — `FL08`), `US-S15-14` (`Landed Cost` — `FL08`), `US-S15-15` (Hóa đơn & `3-Way Match` — `FL09`), `US-S15-16` (Xử lý `BLOCKED_MISMATCH` & `Override` — `FL09`).
- **Nhóm E — Thanh toán, Trả hàng, Báo cáo & Nền tảng:** `US-S15-17` (Thanh toán, `AP Ledger`, `AP Aging` — `FL10`), `US-S15-18` (Trả hàng & `Debit Note` — `FL11`), `US-S15-19` (`Spend Analytics` — `FL10`), `US-S15-20` (Thông báo chủ động — `FL06`, `FL10`), `US-S15-21` (Data View tùy chỉnh bảng — mọi danh sách), `US-S15-22` (Context Menu chuột phải — mọi danh sách), `US-S15-23` (Mobile Ionic — `FL14`), `US-S15-24` (Cấu hình chính sách — `FL12`), `US-S15-25` (Drawer `Audit & Lineage` 4 tầng — `FL12`), `US-S15-26` (Biểu mẫu động `form` — `FL13`), `US-S15-27` (In/xuất/gửi email `document-template` — `FL13`).
- **Nhóm F — Gói Khởi tạo sẵn cho Doanh nghiệp nhỏ (`SME Starter & Test Pack`):** `US-S15-28` (7 biểu mẫu nhập liệu mặc định & 6 mẫu in/email mặc định — `FL15-S01`, Phụ lục A), `US-S15-29` (7 nhóm danh mục mặc định & chính sách SME — `FL15-S01`, `FL15-S02`, Phụ lục B), `US-S15-30` (9 quy trình phê duyệt cơ bản mặc định cho DN nhỏ — `FL15-S01`, Phụ lục C), `US-S15-31` (Bộ dữ liệu mẫu test DN nhỏ Minh An & Reset sạch an toàn — `FL15-S03`, `FL15-S04`, Phụ lục D).

---

## 5. Yêu Cầu Giao Diện, Copy Nghiệp Vụ & Tiêu Chí Phi Chức Năng (`NFR Upfront`)

Tuân thủ [agent_ba.md](../../../../.agents/rules/agent_ba.md) §4–§5 và [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7–§13:
1. **Copy thuần nghiệp vụ:** 100% nhãn, placeholder, tooltip, lỗi, trạng thái rỗng/thành công dùng ngôn ngữ người dùng cuối (`vi`/`en` parity 100%, 0 emoji Unicode, 0 thuật ngữ kỹ thuật như route, mã quyền, UUID, CSDL/cache/SQL/API/XML/JSON/outbox/module key).
2. **Header, Alignment & Data View:** mỗi màn đúng 1 `<h1>`; không lặp tiêu đề/phụ đề/breadcrumb; control lọc & form desktop `32±1px`, mobile `>= 40px`; footer không che trường cuối; bảng dữ liệu cố định header/footer, mặc định `100` dòng/trang (`20/50/100/200`), ẩn/hiện & đổi thứ tự cột, menu chuột phải đầy đủ (fallback mobile `>= 40px`).
3. **Liên tục ngữ cảnh, URL & Static Cache:** nhớ ngữ cảnh an toàn theo `tenant + user` (URL-first, `replaceUrl`, 1 request scoped); đồng bộ mọi tab/filter/sort/page/drawer/stepper lên URL; định danh phần tử ổn định duy nhất; `index.html`/SPA fallback & `/modules/purchasing/**` `no-cache`, root asset hash `immutable`, kiểm chứng `served == local`.
4. **Ma trận thao tác Desktop Web vs. Mobile Ionic:**

| Nhóm luồng | Desktop (`1440×1000`, `1366×768`, `840×700`) | Mobile (`390×844`, low `911×433`) | Ghi chú phạm vi |
| :--- | :---: | :---: | :--- |
| `FL01` — `Supplier 360` | Đầy đủ (Nested Route + Maker-Checker) | Chỉ tra cứu liên hệ & điểm Scorecard (`FL14-S04`) | Không thao tác duyệt STK trên mobile |
| `FL02` — `AVL`, Bảng giá & `Scorecard` | Đầy đủ | Chỉ xem điểm `Scorecard` | Thiết lập bảng giá phức tạp dùng Desktop |
| `FL03` — Ngân sách phòng ban | Đầy đủ | Xem số dư còn lại khi duyệt `PR/PO` | Thiết lập/điều chỉnh ngân sách dùng Desktop |
| `FL04` — Đề nghị mua (`PR`) | Đầy đủ (3 nguồn + Gộp `PR`) | Tạo `PR` nhanh & Duyệt `PR` (`FL14-S01`, `FL14-S02`) | Gộp `PR` dùng Desktop |
| `FL05` — `RFQ` & Ma trận so sánh | Đầy đủ (Split-View + Bulk Mail) | Xem tóm tắt & Duyệt chọn thầu (`FL14-S02`) | Ma trận nhiều NCC cần màn rộng |
| `FL06` — `Blanket Order` & `Release PO` | Đầy đủ | Không (chỉ duyệt `Release PO` nếu phát sinh) | Nghiệp vụ hợp đồng dùng Desktop |
| `FL07` — `PO`, `Change Order`, `Close Short` | Đầy đủ | Duyệt `PO` & xem/chia sẻ PDF (`FL14-S02`, `FL14-S05`) | Soạn `PO` chi tiết dùng Desktop |
| `FL08` — `GR/QC`, `SES`, `Landed Cost` | Đầy đủ | Lập `SES` hiện trường kèm chụp ảnh & chữ ký (`FL14-S03`) | `Landed Cost` dùng Desktop |
| `FL09`–`FL11` — `3-Way Match`, `AP`, Trả hàng | Đầy đủ | Không thao tác kế toán trên mobile | Yêu cầu màn rộng đối chiếu 3 cột |
| `FL12`–`FL13` — Kiểm toán, Chính sách, Form, Mẫu in | Đầy đủ | Điền form động khi tạo `PR/SES` & xem/tải PDF | Thiết kế form/mẫu in dùng Desktop |

### Ghi chú kỹ thuật (không hiển thị UI)
- Module `purchasing` là module thứ 12 in-process (`com.vn9melody.openerp.plugins.purchasing.*`), chung schema `public` + RLS `tenant_id = public.op_current_tenant()` dưới role `openerp_app`.
- Giao tiếp liên module: đồng bộ qua interface CDI `api/`, bất đồng bộ qua `module_outbox_events` (idempotent `event_id`).
- Khóa đồng thời `SELECT FOR UPDATE` bắt buộc cho `pur_department_budgets` (`BR-P04`) và `pur_blanket_orders` (`BR-P06`).
- `PurSodGuard` bắt buộc chuẩn hóa so sánh `userId` (rút kinh nghiệm `BUG-821` của Sprint 14 tránh nhầm `userId` với `employeeId`).

---

## 6. Checklist Cổng Review Điểm 1 (BA Operational Flow Gate)

- [x] Đủ danh mục 15 luồng nghiệp vụ `FL01`–`FL15` (Phần 2) và bảng thao tác 8 cột chi tiết (**71 bước `FL01-S01`..`FL15-S04`**).
- [x] Đủ bộ công thức tính toán chuẩn hóa (§1.5): ngưỡng SME, `Multi-UoM/MOQ`, đơn giá hạ cánh, `Scorecard A/B/C/D`, vòng đời ngân sách, `Landed Cost`, ma trận 5 kết quả `3-Way Match`, `Debit Note` & chiết khấu thanh toán sớm.
- [x] Đủ **4 Phụ lục Gói Khởi tạo sẵn cho 1 DN nhỏ** (A: 7 biểu mẫu + 6 mẫu in; B: 7 nhóm danh mục + chính sách SME; C: 9 quy trình duyệt cơ bản; D: bộ dữ liệu mẫu test Công ty Minh An).
- [x] Đủ `BR-P01..P24`, `EC-01..EC-14`, `US-S15-01..31`, kiểm soát `DOA/SoD`, lưu vết 4 tầng và ma trận Desktop vs Mobile.
- [x] 0 emoji Unicode; 0 thuật ngữ kỹ thuật trong copy nghiệp vụ người dùng cuối; sẵn sàng bàn giao 1-1 cho SA (`DES-UI-S15-001`).

---

## Phụ Lục A — 7 Biểu Mẫu Mặc Định (`form`) & 6 Mẫu In/Email Mặc Định (`document-template`)

### A.1. Bảy biểu mẫu nhập liệu mặc định (Tự động khởi tạo Lớp A — Kế thừa `System -> Tenant -> Branch`)

| Mã biểu mẫu (`form_code`) | Tên hiển thị (`vi`) | Trường lõi bị khóa (`system_locked = true`) | Trường mở rộng SME mặc định (có thể tùy biến thêm/bớt) | Quy tắc hiển thị (`Skip Logic`) |
| :--- | :--- | :--- | :--- | :--- |
| `PUR_SUPPLIER_KYC` | Hồ sơ Nhà cung cấp & KYC | `name`, `tax_code`, `group_code`, `currency_code`, `payment_term_code`, `bank_account` | Ngành hàng chính (`MULTI_SELECT`), Quy mô NCC (`DROPDOWN`), Số GPKD & Ngày cấp (`TEXT/DATE`), Giấy phép VSATTP/ISO (`FILE_UPLOAD`), Bảng đánh giá năng lực ban đầu (`GRID`), Cam kết chất lượng (`SIGNATURE`) | Nếu `group_code` là nhóm thực phẩm/bao bì → hiện bắt buộc `VSATTP` |
| `PUR_PR_FORM` | Đề nghị mua hàng (`PR`) | `branch_id`, `department_id`, `required_date`, `lines[].item_type`, `lines[].qty`, `lines[].unit_price` | Mức độ khẩn (`NORMAL / URGENT / CRITICAL`), Lý do mua khẩn (`TEXTAREA`), Dự án / Mã công trình (`DROPDOWN`), Bản vẽ / Thông số kỹ thuật (`FILE_UPLOAD`), Ghi chú giao hàng (`TEXTAREA`) | Nếu `urgency = CRITICAL` → bắt buộc nhập `Lý do mua khẩn` |
| `PUR_RFQ_FORM` | Yêu cầu báo giá (`RFQ`) | `title`, `quote_deadline`, `lines[].qty`, `suppliers[]` | Điều kiện giao hàng `Incoterms` (`EXW/FOB/CIF/DDP`), Địa điểm giao (`TEXT`), Thời gian bảo hành tối thiểu (`NUMBER`), Yêu cầu chứng từ `C/O - C/Q` (`CHECKBOX`), Bảng yêu cầu kỹ thuật đính kèm (`FILE_UPLOAD`) | Nếu chọn `CIF/FOB` → hiện trường `Cảng / Điểm nhận` |
| `PUR_PO_FORM` | Đơn đặt hàng / Hợp đồng khung (`PO`) | `supplier_id`, `warehouse_id`, `department_id`, `expected_date`, `lines[].qty`, `lines[].unit_price`, `tax_rate` | Điều khoản phạt chậm giao `% / ngày` (`DECIMAL`), Checklist an toàn khi vào kho (`CHECKBOX`), Chi phí bốc xếp bao gồm chưa (`BOOLEAN`), Phụ lục thỏa thuận (`FILE_UPLOAD`), Người nhận hàng tại chỗ (`TEXT`) | Nếu `po_type = RELEASE` → ẩn sửa đơn giá hợp đồng |
| `PUR_SES_FORM` | Biên bản nghiệm thu dịch vụ (`SES`) | `po_id`, `acceptance_date`, `lines[].accepted_qty`, `acceptor_user_id` | Bảng kê khối lượng nghiệm thu chi tiết (`GRID` công thức `SL × Đơn giá`), Kết luận chất lượng (`Đạt / Đạt có điều kiện / Không đạt`), Ảnh hiện trường trước & sau (`IMAGE_UPLOAD`), Chữ ký đại diện NCC & Người nghiệm thu (`SIGNATURE`) | Nếu `Đạt có điều kiện` → bắt buộc nhập `Ghi chú khắc phục` |
| `PUR_VENDOR_BILL_FORM` | Hóa đơn nhà cung cấp | `supplier_id`, `invoice_series`, `invoice_number`, `invoice_date`, `due_date`, `subtotal`, `tax_total`, `grand_total` | Số tờ khai hải quan (`TEXT`), Số chứng nhận `C/O - C/Q` (`TEXT`), File PDF hóa đơn điện tử gốc (`FILE_UPLOAD`), Ghi chú đối chiếu (`TEXTAREA`) | Nếu tiền tệ khác `VND` → bắt buộc nhập `Tỷ giá` |
| `PUR_RETURN_FORM` | Phiếu trả hàng nhà cung cấp | `po_id`, `gr_voucher_id`, `return_source_type`, `lines[].return_qty`, `return_reason` | Mô tả lỗi chi tiết (`TEXTAREA`), Ảnh bằng chứng lỗi (`IMAGE_UPLOAD`), Biên bản xác nhận lỗi với tài xế/NCC (`FILE_UPLOAD`), Chữ ký bàn giao (`SIGNATURE`) | Nếu `return_source_type = QC_QUARANTINE` → tự đánh dấu `Nguồn lỗi kiểm định` |

### A.2. Sáu mẫu in / xuất tệp / email mặc định (`document-template`)

| Mã mẫu (`template_code`) | Tên mẫu hiển thị | Định dạng | Chế độ & Dữ liệu đặc thù (`Merge Fields`) | Quy tắc an ninh bản in |
| :--- | :--- | :--- | :--- | :--- |
| `PUR_TPL_PR` | Phiếu Đề nghị Mua hàng | `PDF` | Bảng dòng hàng + Hộp đối chiếu ngân sách (`Hạn mức / Đã cam kết / Còn lại`) + chữ ký duyệt | Chưa duyệt → `Watermark: CHỜ DUYỆT` |
| `PUR_TPL_RFQ` | Thư mời chào giá & Bảng kê `RFQ` | `PDF` / `XLSX` | **Bulk Mail-Merge tách riêng từng NCC** (NCC A không thấy danh sách NCC B/C) | Kèm hạn nộp báo giá & địa chỉ email phản hồi |
| `PUR_TPL_PO` | Đơn đặt hàng mua (`PO` / `Change Order`) | `PDF` | Thông tin pháp nhân, lịch giao nhiều đợt, `% tạm ứng`, điều khoản phạt; bản `Change Order` tô nổi thay đổi cũ/mới | Nháp → `Watermark: BẢN NHÁP`; `CONFIRMED` → gắn `QR Verify` |
| `PUR_TPL_BLANKET` | Hợp đồng nguyên tắc / Khung | `DOCX` / `PDF` | Thông tin 2 bên, bảng đơn giá chốt, tổng trần số lượng/giá trị, hiệu lực hợp đồng | `ACTIVE` → gắn `QR Verify` |
| `PUR_TPL_SES` | Biên bản Nghiệm thu Dịch vụ (`SES`) | `PDF` | Trộn tự động bảng tính khối lượng `GRID`, ảnh hiện trường `IMAGE_UPLOAD` và 2 chữ ký `SIGNATURE` từ đúng `form_version` | Gắn `QR Verify` sau khi duyệt `APPROVED` |
| `PUR_TPL_DEBIT_NOTE` | Thông báo / Biên bản Giảm trừ Công nợ | `PDF` | Tham chiếu `PO`, `GR`, phiếu trả hàng, bảng chênh lệch tiền & phương thức xử lý (`Cấn trừ / Hoàn tiền`) | Gửi email NCC kèm mã đối chiếu tệp (`SHA-256`) |

---

## Phụ Lục B — 7 Nhóm Danh Mục Mặc Định (`catalog`) & Chính Sách SME Mặc Định

### B.1. Bảy nhóm danh mục mặc định (Tự động khởi tạo Lớp A — đủ `vi` / `en`)

| Nhóm danh mục (`catalog_group`) | Các mục seed mặc định (`mã` — `Nhãn vi` / `Label en`) |
| :--- | :--- |
| **`PUR_SUPPLIER_GROUP`** *(Nhóm NCC)* | `RAW_MATERIAL` (Nguyên vật liệu / Raw Materials) · `TRADING_GOODS` (Hàng hóa thương mại / Trading Goods) · `PACKAGING` (Bao bì / Packaging) · `MRO_OFFICE` (Vật tư & Văn phòng phẩm / MRO & Office Supplies) · `SERVICE_VENDOR` (Dịch vụ thuê ngoài / Services) · `LOGISTICS` (Vận tải & Hải quan / Logistics) |
| **`PUR_EXPENSE_CATEGORY`** *(Hạng mục chi phí)* | `DIRECT_MATERIAL` (Nguyên vật liệu trực tiếp / Direct Material) · `MERCHANDISE` (Hàng hóa mua vào / Merchandise) · `MAINTENANCE` (Bảo trì sửa chữa / Maintenance) · `MARKETING` (Quảng cáo & Truyền thông / Marketing) · `IT_SOFTWARE` (Phần mềm & Hạ tầng CNTT / IT & Software) · `ADMIN_OFFICE` (Chi phí văn phòng / Office Admin) · `FREIGHT_IMPORT` (Cước vận chuyển & Nhập khẩu / Freight & Import) |
| **`PUR_PAYMENT_TERM`** *(Điều khoản thanh toán)* | `COD` (Thanh toán khi giao hàng / Cash on Delivery) · `PREPAY_30` (Tạm ứng 30%, 70% sau giao / 30% Advance) · `PREPAY_100` (Thanh toán trước 100% / 100% Prepayment) · `NET_15` (Công nợ 15 ngày / Net 15 Days) · `NET_30` (Công nợ 30 ngày / Net 30 Days) · `NET_45` (Công nợ 45 ngày / Net 45 Days) · `NET_60` (Công nợ 60 ngày / Net 60 Days) · `EARLY_2_10_NET_30` (Chiết khấu 2% nếu trả trong 10 ngày, hạn 30 ngày / 2/10 Net 30) |
| **`PUR_RETURN_REASON`** *(Lý do trả hàng NCC)* | `QC_FAIL` (Không đạt kiểm định chất lượng / QC Failed) · `DAMAGED_TRANSIT` (Hư hỏng vận chuyển / Damaged in Transit) · `WRONG_SPEC` (Sai quy cách / Wrong Specification) · `EXPIRED_NEAR` (Hết hạn / Cận hạn / Expired or Near Expiry) · `OVER_DELIVERED` (Giao dư so với đơn / Over Delivered) |
| **`PUR_AWARD_JUSTIFICATION`** *(Lý do chọn thầu ngoại lệ)* | `QUALITY_HIGHER` (Chất lượng ổn định hơn / Higher Quality) · `FASTER_LEAD_TIME` (Đáp ứng tiến độ gấp / Faster Lead Time) · `WARRANTY_TERM` (Bảo hành & hậu mãi tốt hơn / Better Warranty) · `SINGLE_SOURCE` (Nguồn cung độc quyền / Single Source) · `EXISTING_CONTRACT` (Theo thỏa thuận dài hạn / Existing Agreement) |
| **`PUR_KYC_DOC_TYPE`** *(Loại giấy tờ KYC NCC)* | `BUSINESS_LICENSE` (Giấy phép đăng ký kinh doanh / Business License) · `FOOD_SAFETY` (Giấy chứng nhận VSATTP / Food Safety Cert) · `ISO_CERT` (Chứng nhận ISO / ISO Certificate) · `TAX_CERT` (Giấy xác nhận mã số thuế / Tax Certificate) · `DISTRIBUTOR_AUTH` (Thư ủy quyền phân phối / Authorization Letter) · `MASTER_CONTRACT` (Hợp đồng nguyên tắc / Master Contract) |
| **`PUR_TAX_UOM_DEFAULTS`** *(Thuế suất & Đơn vị mua cơ bản VN)* | **Thuế GTGT:** `VAT_0` (0%) · `VAT_5` (5%) · `VAT_8` (8%) · `VAT_10` (10%) · `VAT_EXEMPT` (Không chịu thuế). **Đơn vị tính mẫu:** `PCS` (Cái), `BOX` (Hộp), `CARTON` (Thùng), `KG` (Kilogram), `LITER` (Lít), `SET` (Bộ), `HOUR` (Giờ), `DAY` (Ngày), `MONTH` (Tháng), `PACKAGE` (Gói dịch vụ). |

### B.2. Bộ chính sách mặc định cho 1 Doanh nghiệp nhỏ (`pur_tenant_policies`)

| Tham số | Giá trị mặc định SME | Lý do nghiệp vụ |
| :--- | :--- | :--- |
| `strict_avl_required` | `false` | Linh hoạt cho DN nhỏ mới vận hành (có thể bật chặt cho mảng sản xuất) |
| `rfq_required_threshold` | `20.000.000 VND` | Đơn nhỏ mua nhanh, đơn `>= 20tr` bắt buộc hỏi giá cạnh tranh |
| `min_rfq_suppliers` | `2` (`3` nếu `>= 50tr`) | Đủ cạnh tranh giá mà không quá nặng cho đội mua hàng nhỏ |
| `default_over_budget_policy` | `WARN_ESCALATE` | Cảnh báo và đẩy CFO duyệt ngoại lệ thay vì chặn cứng vận hành |
| `match_qty_tolerance_pct` | `0%` | Cấm thanh toán vượt số lượng thực nhận |
| `match_price_tolerance_pct` / `amt` | `2%` và `500.000 VND` | Cho phép sai số nhỏ do làm tròn/tỷ giá/phụ phí lẻ |
| `po_change_reapprove_pct` | `5%` | Chỉnh sửa nhỏ `< 5%` không gây ách tắc; `>= 5%` bắt buộc duyệt lại |
| `score_weight_otd / quality / match` | `40% / 40% / 20%` | Cân bằng tiến độ giao hàng và chất lượng |
| `sod_enforced` / `sod_relaxed_small_team` | `true` / `false` | Mặc định an toàn tối đa; DN siêu nhỏ `< 2` người duyệt tự bật kèm kiểm toán |

---

## Phụ Lục C — 9 Quy Trình Phê Duyệt Cơ Bản Mặc Định Cho 1 Doanh Nghiệp Nhỏ (`workflow`: `purchasing.*`)

> Toàn bộ 9 quy trình được seed tự động ở trạng thái `PUBLISHED` (`version = 1`) khi bật module `purchasing` (theo đúng pattern `WorkflowCrmDefinitionSeeder` của Sprint 14). Doanh nghiệp có thể chỉnh sửa lại trên trình thiết kế `workflow` bất cứ lúc nào.

| Mã quy trình (`definition_key`) | Nghiệp vụ áp dụng | Luồng duyệt mặc định cho DN nhỏ | SLA / Nhắc trước | Quy tắc `SoD` |
| :--- | :--- | :--- | :--- | :--- |
| `purchasing.pr_approval` | Duyệt Đề nghị mua (`PR`) | `< 5tr`: `DEPT_MANAGER` (tự chuyển nếu có `PUR_MANAGER`) · `>= 5tr`: `DEPT_MANAGER` → `PUR_MANAGER` | `24h` / nhắc `6h` | `Approver != Requester` |
| `purchasing.budget_override` | Duyệt ngoại lệ vượt ngân sách | `CFO` (1 cấp duyệt cuối, bắt buộc nhập ghi chú) | `24h` / nhắc `4h` | `Approver != Requester` |
| `purchasing.rfq_award` | Duyệt chọn thầu / giải trình không chọn giá thấp nhất | `PUR_MANAGER` (với `< 50tr` hoặc giá thấp nhất) · `CFO` (với `>= 50tr` hoặc giải trình ngoại lệ) | `48h` / nhắc `12h` | `Approver != Buyer` lập đề xuất |
| `purchasing.po_approval` | Duyệt Đơn đặt hàng / Hợp đồng khung (`PO` / `Blanket`) | `< 20tr`: `PUR_MANAGER` · `>= 20tr`: `PUR_MANAGER` → `CFO` | `24h` / nhắc `6h` | `Approver != PO Creator` & `!= PR Requester` |
| `purchasing.po_change_order` | Duyệt điều chỉnh `PO` tăng `>= 5%` | `PUR_MANAGER` (tăng `< 20tr`) · `CFO` (tăng `>= 20tr`) | `24h` / nhắc `6h` | `Approver != người sửa PO` |
| `purchasing.ses_approval` | Duyệt biên bản nghiệm thu dịch vụ (`SES`) | `DEPT_MANAGER` của phòng ban thụ hưởng | `24h` / nhắc `6h` | `Acceptor & Approver != PO Buyer` |
| `purchasing.vendor_bank_change` | Duyệt đổi STK ngân hàng / MST / gỡ `Blacklist` NCC | `CFO` (bắt buộc 2 mắt `Maker-Checker`) | `12h` / nhắc `3h` | `Checker != Maker` |
| `purchasing.variance_override` | Duyệt ngoại lệ lệch `3-Way Match` | `CFO` | `24h` / nhắc `6h` | `Approver != Bill Maker` & `!= PO Creator` |
| `purchasing.return_approval` | Duyệt trả hàng NCC & Đảo phiếu chi | Trả hàng `>= 5tr`: `PUR_MANAGER` · Đảo phiếu chi: `CFO` | `24h` / nhắc `6h` | `Approver != người lập` |

---

## Phụ Lục D — Bộ Dữ Liệu Mẫu Test Hoàn Chỉnh Cho 1 Doanh Nghiệp Nhỏ (`Lớp B — DEMO`)

> Doanh nghiệp minh họa: **Công ty TNHH Thương Mại & Sản Xuất Minh An** (45 nhân sự, 1 trụ sở + 1 kho chính, ngành phân phối & đóng gói hàng tiêu dùng). Mọi bản ghi sinh bởi Lớp B mang cờ **`is_demo_data = true`** và tiền tố mã **`DEMO-`** để QA/Admin dùng thử trọn vẹn chu trình và xóa sạch an toàn (`FL15-S04`). **Mật khẩu tài khoản test local được quản lý qua biến môi trường seed dev/QA — không ghi cứng mật khẩu thật vào tài liệu.**

### D.1. Tám tài khoản test phân vai (`SoD` đầy đủ)
| STT | Tài khoản mẫu | Vai trò | Mục đích test chính |
| :--- | :--- | :--- | :--- |
| 1 | `admin@minhan.demo` | `TENANT_ADMIN` | Cấu hình chính sách, Readiness Checklist, Nạp/Xóa dữ liệu mẫu |
| 2 | `requester@minhan.demo` | `PUR_REQUESTER` | Tạo `PR` phòng ban (Web & Mobile) |
| 3 | `deptmgr@minhan.demo` | `DEPT_MANAGER` | Duyệt `PR` phòng ban, nghiệm thu `SES` |
| 4 | `buyer@minhan.demo` | `PUR_BUYER` | Quản lý NCC, `AVL`, gộp `PR`, `RFQ`, `PO`, `Blanket`, trả hàng |
| 5 | `purmgr@minhan.demo` | `PUR_MANAGER` | Duyệt chọn thầu, duyệt `PO < 20tr`, `Change Order`, đóng phần dư |
| 6 | `warehouse@minhan.demo` | `WAREHOUSE_STAFF` | Tạo `PR` dưới `Min`, phối hợp trả hàng `QC Fail` |
| 7 | `ap@minhan.demo` | `AP_ACCOUNTANT` | Nhập `Vendor Bill`, `3-Way Match`, `Landed Cost`, phiếu chi/cấn trừ, đề xuất đổi STK |
| 8 | `cfo@minhan.demo` | `CFO` | Thiết lập ngân sách, duyệt `Maker-Checker` STK, duyệt vượt ngân sách, `Variance Override`, đảo phiếu chi |

### D.2. Năm Nhà cung cấp mẫu (phủ đủ 4 trạng thái + 1 chờ duyệt đổi STK + 1 KYC sắp hết hạn)
| Mã NCC | Tên công ty mẫu | Nhóm | Trạng thái | Điểm / Hạng | Kịch bản kiểm thử kèm theo |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `DEMO-NCC-01` | Công ty CP Bao Bì An Phát | `PACKAGING` | `ACTIVE` | `92` (Hạng A) | Có `AVL` + bảng giá 3 bậc (`1-99`, `100-499`, `>=500`), Hợp đồng khung đang dùng `87%` (test cảnh báo `>=85%`) |
| `DEMO-NCC-02` | Công ty TNHH Nguyên Liệu Nam Việt | `RAW_MATERIAL` | `ACTIVE` | `78` (Hạng B) | **Đang có 1 phiếu chờ duyệt đổi STK (`PENDING_APPROVAL`)** → test tạm khóa lập lệnh chi + `Maker-Checker` |
| `DEMO-NCC-03` | Công ty TNHH Dịch Vụ Vận Tải & Bảo Trì Hưng Thịnh | `SERVICE_VENDOR` | `ACTIVE` | `86` (Hạng A) | NCC dịch vụ cho `PO` dịch vụ & `SES` nhiều đợt + `Landed Cost` |
| `DEMO-NCC-04` | Công ty TNHH Thương Mại Sao Mai | `TRADING_GOODS` | `WATCH` | `61` (Hạng C) | **Có 1 giấy phép VSATTP sắp hết hạn trong 15 ngày** (`FL01-S08`) + lịch sử giao trễ / lỗi QC |
| `DEMO-NCC-05` | Cơ Sở In Ấn Hoàng Gia | `PACKAGING` | `BLACKLISTED` | `42` (Hạng D) | Test chặn tuyệt đối khi chọn vào `RFQ`/`PO` + test đề nghị mở lại 2 mắt |

### D.3. Ba Ngân sách phòng ban mẫu (Kỳ tháng hiện tại)
| Mã / Phòng ban | Hạn mức (`Budget Limit`) | Đã cam kết (`Committed`) | Thực chi (`Actual`) | Còn lại (`Remaining`) | Chính sách |
| :--- | ---: | ---: | ---: | ---: | :--- |
| `DEMO-BG-PROD` — Sản xuất | `150.000.000` | `80.000.000` | `35.000.000` | `35.000.000` | `WARN_ESCALATE` |
| `DEMO-BG-ADMIN` — Hành chính | `30.000.000` | `12.000.000` | `10.000.000` | `8.000.000` | `STRICT_BLOCK` (test chặn cứng vượt trần!) |
| `DEMO-BG-MKT` — Kinh doanh & MKT | `50.000.000` | `20.000.000` | `10.000.000` | `20.000.000` | `WARN_ESCALATE` |

### D.4. Chuỗi chứng từ mẫu test phủ trọn 100% luồng `FL01`–`FL14`
| Loại | Mã chứng từ mẫu | Trạng thái / Kịch bản nghiệp vụ để test ngay |
| :--- | :--- | :--- |
| `PR` | `DEMO-PR-001` | `APPROVED` (Sản xuất, NVL 100 thùng) — sẵn sàng gộp cùng `DEMO-PR-002` |
| `PR` | `DEMO-PR-002` | `APPROVED` (Hành chính, cùng mã bao bì — test gộp `PR` khác phòng ban `EC-11`) |
| `PR` | `DEMO-PR-003` | `PENDING_APPROVAL` (Mobile/Web — test `DEPT_MANAGER` duyệt & chặn `SoD` tự duyệt) |
| `RFQ` | `DEMO-RFQ-001` | `EVALUATING` có 3 báo giá (`DEMO-NCC-01/02/04`) với `UoM` khác nhau (`Thùng`/`Hộp`/`Lon`) — mở ngay Ma trận so sánh `Split Award` & test `BAFO` vòng 2 |
| `Blanket` | `DEMO-BPA-001` | `ACTIVE`, trần `100.000.000`, đã dùng `87.000.000` (`87%` — test cảnh báo & khóa trần `Release PO` đồng thời `EC-09`) |
| `PO` | `DEMO-PO-001` | `PARTIALLY_RECEIVED` (`STOCKABLE`, lịch giao 2 đợt: đợt 1 đã nhận 95 đạt + 5 lỗi QC, đợt 2 chờ giao — test `Close Short`, `Change Order`, `Purchase Return`) |
| `PO` | `DEMO-PO-002` | `CONFIRMED` (`SERVICE_OR_EXPENSE`, gói bảo trì 12 tháng `36.000.000` — test nghiệm thu `SES` đợt 2 & chặn `Buyer` tự nghiệm thu) |
| `SES` | `DEMO-SES-001` | `APPROVED` (Đợt 1 — 3 triệu/tháng, có sẵn `GRID`, ảnh & chữ ký mẫu để test in PDF `PUR_TPL_SES`) |
| `Landed Cost` | `DEMO-LCV-001` | `DRAFT` (Cước vận chuyển `4.500.000` gắn `GR` của `DEMO-PO-001` — test Preview & Post `BY_VALUE/BY_QUANTITY`) |
| `Vendor Bill` | `DEMO-BILL-001` | `MATCHED` → `READY_FOR_PAYMENT` (`22.000.000`, hạn `NET_30` — test lập phiếu chi & `AP Aging` trong hạn) |
| `Vendor Bill` | `DEMO-BILL-002` | `BLOCKED_MISMATCH` (Tính tiền 100 cái trong khi chỉ 95 đạt QC — test `Re-run Match`, `Debit Note`, `Variance Override`) |
| `Vendor Bill` | `DEMO-BILL-003` | `PARTIALLY_PAID` (Quá hạn `35` ngày — test rổ `AP Aging 31–60 ngày`) |
| `Payment` | `DEMO-PAY-001` | `POSTED` (`PREPAYMENT` tạm ứng `10.000.000` — test cấn trừ `FL10-S02` và đảo phiếu chi `FL10-S05`) |
| `Return` & `DN` | `DEMO-RET-001` / `DEMO-DN-001` | `WAITING_WAREHOUSE` (trả 5 cái lỗi QC `DEMO-PO-001`) + `POSTED` (`DEMO-DN-001` mẫu in & hoàn tiền/cấn trừ) |

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái review |
| :--- | :--- | :--- | :--- |
| 0.4 | 2026-11-15 | Bản baseline cũ: 9 luồng tóm tắt, `BR-P01..P19`, `27 US` | AI BA / Đã chốt baseline 2026-11-15 |
| 1.0 | 2026-12-28 | Nâng cấp theo `BA_ANALYSIS_TEMPLATE.md` (**Điểm Review 1**): 14 luồng `FL01`–`FL14`, 61 bước 8 cột, NFR upfront & đồng bộ Modular Monolith (`ADR-S22-001` 1.0) | `sdlc-ba` (PM tuần tự) / In Review (Self-reviewed) |
| 1.1 | 2026-12-28 | **Đào sâu nghiệp vụ & bổ sung Gói Khởi tạo DN nhỏ:** thêm §1.5 công thức tính toán (ngưỡng SME, `Multi-UoM/MOQ`, đơn giá hạ cánh, `Scorecard A/B/C/D`, phân bổ ngân sách, `Landed Cost`, ma trận 5 kết quả `3-Way Match`, `Debit Note`), 6 bước chuyên sâu (`FL01-S08`, `FL05-S07`, `FL07-S06`, `FL09-S05`, `FL10-S05`, `FL11-S04`), luồng `FL15` (4 bước `SME Starter Pack`), **4 Phụ lục A/B/C/D** (7 biểu mẫu, 6 mẫu in, 7 nhóm danh mục, 9 quy trình duyệt SME, bộ dữ liệu mẫu test Công ty Minh An), `BR-P20..P24`, `EC-11..14`, `US-S15-28..31` (tổng **71 bước `FLxx-Syy`**) | `sdlc-ba` (PM tuần tự) / In Review — Pending Owner Review (Self-reviewed) |
