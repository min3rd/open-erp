# Phân Tích Đối Thủ & Benchmark Nghiệp Vụ — Module Quản Lý & Nghiệp Vụ Khách Hàng (`crm`; legacy path `plugins/crm`) (Sprint 14)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | BENCH-S14-001 |
| Loại / Sprint | BENCH — Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / Phiên bản / Cập nhật | Owner-confirmed 1.1 — Updated; Owner confirmation delta 2026-12-22 / 1.1 / 2026-12-22 |
| Tác giả | AI Business Analyst (BA) |
| Owner / reviewer | BA Agent (self-reviewed nội dung cập nhật) / Chủ dự án — Owner confirmation interactive 2026-12-22; bản 1.0 Pending review đã được thay thế |
| Đầu vào | Owner decision A 2026-12-22; Owner interactive confirmation 2026-12-22; BENCH-S14-001 0.1 (2026-11-15); [RAW-S14-001](../01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) 1.1; [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1; [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 |
| Đọc trước / đọc tiếp | Đọc trước: [RAW-S14-001](../01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) → [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md). Đọc tiếp: [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) |

> **Ghi chú nguồn:** Mỗi đối thủ dưới đây có nguồn trang sản phẩm/tài liệu công khai của nhà cung cấp; **ngày truy cập: 2026-12-22**. Nội dung chỉ là tóm tắt/đối chiếu của BA, **không trích dẫn nội dung bản quyền dài**; tên sản phẩm/thương hiệu thuộc chủ sở hữu tương ứng.
>
> **Cập nhật kiến trúc 2026-12-22 (Owner decision A):** CRM là **module thứ 11 in-process** trong Modular Monolith (legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`); tích hợp liên module qua interface CDI `api/` hoặc outbox `module_outbox_events`, không REST/RPC/broker nội bộ. Các bài học `L07`/`L10` được diễn giải lại theo in-process.
>
> **Xác nhận Owner 2026-12-22 (interactive):** toàn bộ delta `CONF-S14-001` 2.0 đã được chốt; Referral Commission chỉ lưu người giới thiệu (validate/data scope/audit), không công thức/phiếu/ledger hoa hồng; giữ 3 vai trò CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán + Tenant config US-24.

---

## 1. Mục Tiêu Đối Sánh (Benchmarking Scope)

Tài liệu đối sánh **10 nền tảng CRM & Quản trị Nghiệp vụ Khách hàng hàng đầu** (5 nền tảng Quốc tế + 5 nền tảng phổ biến tại Việt Nam) trên toàn bộ chuỗi giá trị với khách hàng:
1. Vòng đời **Lead -> Customer Account -> Contact -> Opportunity** & chống trùng lặp.
2. Quản lý **Pipeline trực quan, Stage Guardrails (Blueprint) & Dự báo Doanh thu**.
3. Nghiệp vụ **Báo giá (`Quotation`) -> Đơn đặt hàng (`Sales Order`) -> Hợp đồng (`Contract`)**.
4. Liên thông **Kiểm tra Tồn kho & Giữ hàng** từ module Kho (`inventory`) in-process.
5. Kiểm soát **Hạn mức Công nợ (`Credit Limit`), Lịch thanh toán & Tuổi nợ (`AR Aging`)**.
6. Nghiệp vụ **Đổi/Trả hàng (`RMA`)** & **Chăm sóc/Ticket kèm `SLA`/CSAT**.
7. Trải nghiệm **Customer 360, Bảng dữ liệu mật độ cao & Mobile Sales thực địa**.

---

## 2. Hồ Sơ Chi Tiết 10 Đối Thủ

### A. Nhóm Hệ Thống Quốc Tế (Enterprise & Modern ERP CRM)

#### 2.1. Salesforce Sales Cloud & Service Cloud
- **Mô hình Lead -> Account / Contact / Opportunity chuẩn mực toàn cầu**: `Lead` là bản ghi thô chưa định danh rõ. Khi *Convert Lead*, hệ thống tự động rẽ 3 thực thể: `Account` (Tổ chức/Khách hàng chính), `Contact` (Người liên hệ cụ thể, hỗ trợ quan hệ N-N hoặc nhiều vai trò trong 1 thương vụ *Contact Roles*), và `Opportunity` (Thương vụ gắn doanh số).
- **Duplicate Rules & Matching Rules**: So khớp mờ (Fuzzy Match) trên tên công ty, SĐT, Email, Website trước khi cho phép lưu hoặc gợi ý nút gộp bản ghi (*Merge Duplicates*).
- **Approval Processes & Quote Line Versioning**: Quản lý nhiều phiên bản Báo giá trong cùng 1 Opportunity nhưng chỉ đánh dấu 1 bản *Synced Quote*; tích hợp quy trình phê duyệt chiết khấu nhiều tầng.
- **Bài học cho Open-ERP**: Mô hình tách `Account` (Khách hàng pháp nhân/cá nhân để hạch toán công nợ) khỏi `Contact` (người giao dịch thực tế) và `Duplicate Detection` trước khi lưu là xương sống không thể thiếu cho B2B lẫn B2C.
- **Nguồn tham chiếu:** [Salesforce Sales Cloud](https://www.salesforce.com/sales/cloud/), [Salesforce Service Cloud](https://www.salesforce.com/service/cloud/), [Salesforce Help](https://help.salesforce.com/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.2. HubSpot CRM
- **Lifecycle Stages & Deal Pipelines**: Phân tách rõ **Vòng đời quan hệ** (*Lead -> MQL -> SQL -> Opportunity -> Customer -> Evangelist*) khỏi **Tiến trình chốt từng thương vụ** (*Deal Pipeline* — 1 Customer có thể đồng thời có nhiều Deal ở các giai đoạn khác nhau như Mua mới, Gia hạn, Up-sell).
- **Customer 360 Timeline**: Giao diện chia 3 cột kinh điển — Cột trái: Thông tin thuộc tính cốt lõi; Cột giữa: Dòng thời gian hợp nhất mọi email/cuộc gọi/ghi chú/cuộc họp/thay đổi đơn; Cột phải: Các đối tượng liên quan (Deals, Quotes, Tickets, Payments).
- **Task Queues & Sequences**: Giúp nhân viên kinh doanh xử lý liên hoàn chuỗi cuộc gọi/nhắc việc theo hàng đợi mà không quên follow-up khách hàng.
- **Nguồn tham chiếu:** [HubSpot CRM](https://www.hubspot.com/products/crm), [HubSpot Knowledge Base](https://knowledge.hubspot.com/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.3. Zoho CRM (Blueprint & CommandCenter)
- **Zoho CRM Blueprint (Stage Guardrails)**: Cơ chế *Guardrail* bắt buộc người dùng thực hiện đủ điều kiện (*Before/During/After* của mỗi lần chuyển trạng thái). Ví dụ: không thể kéo Deal từ `Thương lượng` sang `Chốt thắng` nếu chưa đính kèm Hợp đồng hoặc chưa điền số tiền chốt; không thể sang `Thua` nếu thiếu `Lost Reason`.
- **Liên thông Zoho Inventory / Books**: Tách riêng ứng dụng nhưng kết nối đồng bộ sản phẩm, tồn kho khả dụng, đơn hàng và hóa đơn/công nợ thông qua ID tham chiếu chung.
- **SLA & Escalation Rules**: Tự động leo thang cảnh báo lên Trưởng nhóm nếu Ticket hoặc Lead nóng không được phản hồi đúng khung thời gian cam kết.
- **Nguồn tham chiếu:** [Zoho CRM](https://www.zoho.com/crm/), [Zoho CRM Help](https://help.zoho.com/portal/en/kb/crm) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.4. Odoo CRM & Sales
- **Chế độ bật/tắt tầng Lead**: Cho phép doanh nghiệp B2B thuần (bán lại cho khách quen) tạo thẳng `Opportunity` mà không bắt qua `Lead`; doanh nghiệp chạy quảng cáo nhiều thì bật tầng `Lead` để Telesales lọc thô trước.
- **Quotation Template & Electronic Sign/Confirm**: Báo giá đi kèm điều khoản chuẩn, hạn hiệu lực (`Expiration Date`), tự động tính quy đổi `UoM` và sinh `Sales Order` -> kích hoạt lệnh giữ/giao hàng sang phân hệ Kho (`Inventory`) khi bấm `Confirm`.
- **Khóa/Chặn theo Công nợ (`Credit Limit Warning`)**: Cảnh báo ngay trên đầu màn hình Báo giá/Đơn hàng tổng công nợ hiện tại của khách hàng so với hạn mức được cấp.
- **Nguồn tham chiếu:** [Odoo CRM](https://www.odoo.com/app/crm), [Odoo Documentation](https://www.odoo.com/documentation/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.5. ERPNext CRM & Selling
- **Chuỗi chứng từ khép kín & Kiểm soát `Credit Limit`**: `Lead -> Opportunity -> Quotation -> Sales Order -> Delivery Note (Kho) -> Sales Invoice (Công nợ)`.
- **Customer Credit Limit & Payment Terms Template**: Thiết lập hạn mức công nợ cấp Customer hoặc Customer Group; khi `Submit Sales Order`, hệ thống cộng tổng `(Dư nợ chưa thu + Giá trị đơn đã đặt chưa xuất hóa đơn + Đơn mới)` — nếu vượt hạn mức thì **chặn hoặc yêu cầu vai trò có quyền `Credit Controller` mở khóa ngoại lệ**.
- **Định nghĩa `Territory` & `Sales Partner`**: Phân vùng thị trường và theo dõi hoa hồng người giới thiệu/nhân viên phụ trách theo tỷ lệ chia sẻ trên từng đơn (`Sales Team Split`).
- **Nguồn tham chiếu:** [ERPNext](https://erpnext.com/), [ERPNext Documentation](https://docs.erpnext.com/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

---

### B. Nhóm Hệ Thống Phổ Biến Tại Việt Nam

#### 2.6. MISA AMIS CRM
- **Sát thực tế doanh nghiệp Việt (`MST + Công nợ + Hóa đơn`)**: Khi nhập **Mã số thuế (`MST`)**, hỗ trợ tự tra cứu/gợi ý thông tin doanh nghiệp, kiểm tra trùng MST toàn công ty để tránh 2 nhân viên kinh doanh cùng tranh 1 khách B2B.
- **Chuỗi `Tiềm năng -> Cơ hội -> Báo giá -> Đơn hàng -> Đề nghị xuất hóa đơn / Theo dõi Công nợ`**: Hỗ trợ thiết lập **Quy tắc phân bổ nguồn Lead** (Chia đều tự động hoặc Thu hồi Lead sau X ngày không chăm sóc), phân quyền chặt dữ liệu *Cá nhân / Nhóm / Chi nhánh*, và đồng bộ tình trạng thu tiền - công nợ từ bộ phận Kế toán về để Sales chủ động nhắc khách hàng trước khi lên đơn tiếp.
- **Nguồn tham chiếu:** [MISA AMIS CRM](https://amis.misa.vn/crm/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.7. 1Office CRM
- **Liên thông Workflow Phê duyệt Nội bộ + Hợp đồng**: Điểm mạnh nổi bật tại VN là tích hợp chặt giữa **Báo giá / Hợp đồng / Phụ lục / Đề nghị giảm giá** với hệ thống duyệt nhiều cấp và **Quản lý Công việc (`Work`)**.
- **Quản lý Hợp đồng & Tiến độ Thanh toán (`Contract Milestones`)**: Chia rõ từng đợt nghiệm thu, đợt thu tiền trên hợp đồng (tạm ứng 30%, giao hàng 50%, nghiệm thu/bảo hành 20%) kèm cảnh báo tự động khi sắp tới hạn thu tiền hoặc hạn gia hạn hợp đồng.
- **Nguồn tham chiếu:** [1Office](https://1office.vn/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.8. Getfly CRM
- **Tối ưu Telesales, Chăm sóc khách hàng & Đo lường KPI Sales**: Tích hợp chặt tổng đài Call/SMS/Email, tự động ghi log lịch sử chăm sóc vào hồ sơ khách hàng, thiết lập **Kịch bản chăm sóc tự động (`Marketing/Sales Automation`)** (nhắc lịch sinh nhật, tự nhắc Sales khi khách 30 ngày chưa có tương tác mới).
- **Quản lý Đơn bán & Trả hàng đơn giản**: Theo dõi doanh thu thực thu vs doanh số ghi nhận trên từng nhân viên để tính thưởng/chỉ tiêu minh bạch.
- **Nguồn tham chiếu:** [Getfly CRM](https://getfly.vn/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.9. SlimCRM
- **Triết lý Tinh gọn cho SME (Gộp chuẩn B2B + Thu chi nhẹ)**: Thiết kế rất gọn luồng `Cơ hội (Kanban) -> Báo giá PDF/Link -> Hợp đồng -> Hóa đơn/Đề nghị thanh toán`, gắn biểu đồ dòng tiền dự kiến và cảnh báo quá hạn thu tiền ngay trên thẻ khách hàng, tránh nhồi nhét hàng trăm trường dữ liệu gây ngán cho nhân viên sales.
- **Nguồn tham chiếu:** [SlimCRM](https://slimcrm.vn/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

#### 2.10. Haravan / KiotViet (Phân hệ Khách hàng, Đơn đặt hàng & Đổi trả)
- **Tốc độ xử lý Đơn hàng & Đổi trả (`Order & Return Flow`)**: Xử lý cực tốt bài toán **Đặt trước / Giao nhiều lần / Đổi trả hàng (`RMA`)** — tính toán chính xác tiền hoàn hoặc cấn trừ sang đơn mới, phân biệt `Khách lẻ (B2C)` và `Khách sỉ (Wholesale)` có **Nhóm khách gắn Bảng giá riêng**.
- **Tích điểm / Phân hạng Thành viên (`Loyalty Tier`)**: Tự động nâng hạng khách hàng dựa trên tổng chi tiêu tích lũy trong kỳ để hưởng chiết khấu tự động.
- **Nguồn tham chiếu:** [Haravan](https://www.haravan.com/), [KiotViet](https://www.kiotviet.vn/) — trang sản phẩm/tài liệu công khai; truy cập 2026-12-22.

---

## 3. Ma Trận So Sánh 8 Khía Cạnh Nghiệp Vụ Khách Hàng

| Khía cạnh | Salesforce | HubSpot | Zoho CRM | Odoo | ERPNext | MISA AMIS | 1Office | Getfly | SlimCRM | KiotViet/Haravan |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |

| **1. Lead + Chống trùng + Routing** | Rất cao (Fuzzy Match) | Cao | Cao | Tùy chọn | Tốt | Rất sát VN (MST) | Tốt | Cao (Telesales) | Cơ bản | Không có Lead |
| **2. Customer 360 (B2B/B2C + Contacts)** | Chuẩn mực (`Account/Contact`) | Rất trực quan (Timeline) | Tốt | Tốt | Tốt | Rất tốt (B2B/B2C) | Tốt | Khá | Gọn | Chỉ B2C/Khách sỉ |
| **3. Opportunity Pipeline & Guardrails** | Cao | Rất trực quan | Rất chặt (`Blueprint`) | Tốt | Cơ bản | Tốt | Khá | Tốt | Tốt | Không có |
| **4. Báo giá (Versioning + Giá/Chiết khấu)** | Rất cao | Khá | Tốt | Rất tốt | Tốt | Tốt | Tốt | Cơ bản | Khá | Cơ bản |
| **5. Đơn hàng + Kiểm soát Hạn mức Công nợ** | Cần Add-on | Yếu (Cần app) | Cần Zoho Books | Có cảnh báo | Rất chặt (`Credit Limit`) | Tốt (qua Kế toán) | Tốt (Hợp đồng) | Cơ bản | Khá | Cơ bản |
| **6. Hợp đồng & Lịch thanh toán / Tuổi nợ** | CPQ/Billing | Yếu | Qua Zoho Books | Qua Accounting | Rất chuẩn (`AR Aging`) | Mạnh (Hóa đơn/Nợ) | Rất mạnh (Đợt TT) | Cơ bản | Tốt | Có ghi nợ |
| **7. Đổi / Trả hàng (`RMA`) & Bảo hành/Ticket SLA** | Service Cloud mạnh | Service Hub tốt | Zoho Desk SLA | Helpdesk + RMA | Issue + Sales Return | Phối hợp Kho/CSKH | Ticket nội bộ | CSKH/Ticket | Hạn chế | Trả hàng rất nhanh |
| **8. Liên kết Lỏng Kho (`Inventory` Độc lập)** | API/AppExchange | Integration | App rời | Module nội bộ | Module nội bộ | Sync Kho/Kế toán | Sync Kho nội bộ | Tồn kho sơ khai | Không có Kho sâu | Gộp chặt POS/Kho |

---

## 4. 12 Bài Học Kiến Trúc & Nghiệp Vụ Áp Dụng Cho Module CRM (`L01`–`L12`)

Bối cảnh áp dụng: **module thứ 11 in-process** trong Modular Monolith (legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`); tích hợp liên module qua interface CDI `api/` hoặc outbox `module_outbox_events`; không REST/RPC/broker nội bộ.

| Mã | Bài học rút ra từ đối thủ | Định hướng áp dụng vào module `crm` (Sprint 14) |
| :--- | :--- | :--- |
| `L01` | **Tách `Customer Account` khỏi `Contact` (Salesforce / ERPNext)** | Một `Customer Account` (tổ chức B2B hoặc cá nhân B2C) có thể sở hữu nhiều `Contact` (Giám đốc, Kế toán, Thủ kho nhận hàng), nhiều địa chỉ giao hàng/xuất hóa đơn, nhưng **Công nợ & Doanh số luôn quy tụ về `Customer Account`**. |
| `L02` | **Lọc trùng đa tiêu chí + MST Việt Nam (Salesforce / MISA AMIS)** | Bắt buộc kiểm tra trùng `MST`, `Số điện thoại` (chuẩn hóa E.164/0xxx), và `Email` trước khi tạo `Lead` hoặc `Customer`; hiển thị Drawer cảnh báo trùng kèm thao tác chọn **Gộp / Mở hồ sơ có sẵn** tránh tranh chấp khách giữa các Sales. |
| `L03` | **Phân bổ Lead thông minh & Thu hồi SLA (`Lead Routing & Reclaim`) (MISA / Getfly)** | Hỗ trợ phân bổ tự động (`Round-Robin` theo nhóm/chi nhánh) kèm cấu hình thời gian *Chạm lần đầu*: quá X giờ Sales chưa tương tác -> cảnh báo qua `in-app-notification` hoặc tự động thu hồi về giỏ chung cho người khác nhận. |
| `L04` | **Mở khóa Pipeline với `Stage Guardrails` (Zoho Blueprint / HubSpot)** | Hỗ trợ nhiều Pipeline với các bước tùy biến, mỗi bước gắn tỷ lệ thắng (%) để tính `Weighted Forecast` và quy tắc **Bắt buộc trường thông tin** (VD: sang `Báo giá` phải gắn Quote, sang `Thua` bắt buộc có `Lost Reason`) nhằm chống Sales kéo bừa trạng thái. |
| `L05` | **Chế độ Linh hoạt: Bỏ qua Lead cho Khách quen (Odoo CRM)** | Cho phép Sales tạo thẳng `Opportunity / Quotation / Sales Order` đối với Khách hàng hiện hữu (`Existing Customer`) thay vì bắt buộc tạo lại `Lead` (Q1 direct sales path, kiểm tra ngữ cảnh/trùng + audit). |
| `L06` | **Báo giá Đóng phiên bản (`Quotation Revisions`) + Duyệt chiết khấu (module `workflow`)** | Khi sửa Báo giá đã gửi khách, sinh phiên bản mới (`v2`, `v3`) giữ nguyên lịch sử đàm phán trước đó; nếu tổng % chiết khấu hoặc biên lợi nhuận thấp hơn ngưỡng của Sales Rep -> kích hoạt phê duyệt qua module `workflow` (in-process API/outbox). |
| `L07` | **Kiểm tra Tồn khả dụng & Giữ hàng Lỏng với module `inventory` (Odoo / Zoho)** | Module `crm` (module #11 in-process) đọc `Available Qty` theo kho qua interface CDI đề xuất trong `api/` của module `inventory` (`InventoryAvailabilityApi` — PROPOSED, chưa tồn tại trong code; package `api/` hiện chỉ có enum/support/error code) để Sales biết chính xác có đủ hàng giao không; khi Đơn hàng được xác nhận -> gọi in-process `InventoryReservationApi` (PROPOSED) với `reference_type = SALES_ORDER` để khóa hàng, tuyệt đối không bán trùng; tiến độ xuất giao nhận qua event outbox `inventory.voucher.posted` (voucher type `DELIVERY_OUT`). |
| `L08` | **Kiểm soát Hạn mức Công nợ (`Credit Limit Enforcement`) (ERPNext / MISA)** | Trước khi xác nhận `Sales Order`, tính `Tổng công nợ chưa thanh toán + Giá trị đơn chờ xuất + Đơn hiện tại`: nếu vượt `credit_limit` của Khách hàng -> Chặn xác nhận hoặc đẩy sang bước **Duyệt ngoại lệ công nợ (`Credit Override`)** cho Quản lý / Kế toán/CFO. |
| `L09` | **Hợp đồng + Đợt thanh toán (`Contract Milestones`) & Tuổi nợ (1Office / ERPNext)** | Tách rõ `Sales Order` (lệnh giao hàng/dịch vụ) với `Contract` (khung pháp lý nhiều đợt giao/nghiệm thu) và `Payment Milestone` (lịch thu tiền từng đợt), đồng thời duy trì Sổ Công nợ phải thu (`Receivable Ledger` append-only) & Báo cáo Tuổi nợ (`AR Aging`). |
| `L10` | **Quy trình Đổi/Trả hàng (`Sales Return RMA`) khép kín với Kho & Công nợ (KiotViet / ERPNext)** | Cho phép tạo Phiếu yêu cầu Trả hàng gắn với Đơn hàng đã giao -> sau khi duyệt, gửi yêu cầu in-process tạo phiếu nhập trả `RETURN_IN` sang module `inventory` (module #11 in-process) -> khi nhận event outbox `inventory.voucher.posted` với `inventory.voucher_type = RETURN_IN` xác nhận Kho đã nhận lại hàng, tự động phát sinh bút toán **Giảm trừ Công nợ / Đề nghị hoàn tiền** (hỗ trợ `CREDIT_NOTE`/`REFUND`/`EXCHANGE` và `restocking_fee`). |
| `L11` | **Customer 360 & Ticket Hậu mãi kèm `SLA` / CSAT (HubSpot / Zoho / Service Cloud)** | Hợp nhất toàn bộ Lịch sử tương tác (`Activity Timeline`), Đơn hàng, Công nợ và Ticket Khiếu nại/Bảo hành vào giao diện **Nested Route Customer 360** (`/apps/crm/customers/:id/overview`), đo thời gian phản hồi & xử lý Ticket theo `SLA Policy` cảnh báo qua `in-app-notification`, ghi nhận CSAT sau khi đóng Ticket. |
| `L12` | **Data View Mật độ cao, Context Menu & Mobile Check-in Sales (`ui_ux_standards.md` Mục 7)** | Trên Web Desktop, chuyển đổi mượt giữa **Kanban Pipeline** và **Data View Sticky Table** (mặc định `100` bản ghi/trang, lựa chọn `20/50/100/200`, gửi `size` tường minh; cố định Header/Footer, chỉ cuộn Content; ẩn/hiện & đổi thứ tự cột; lọc/sắp xếp đồng bộ URL Query Params; **Context Menu chuột phải**: Gọi/Ghi chú, Tạo Báo giá, Chuyển giai đoạn, Chốt đơn, Mở Customer 360). Trên Mobile Ionic tối ưu tra cứu nhanh & Check-in gặp khách (`>= 40px`, `overflow = 0`). |
| `L13` | **Người giới thiệu gọn trên Lead/Customer — chỉ lưu thông tin (Thực hành CRM phổ biến, Owner-confirmed 2026-12-22)** | Lưu nguồn người giới thiệu (nhân viên/khách hàng/khác) trên hồ sơ để tham khảo và chăm sóc; kiểm soát quyền/data scope, audit thay đổi; **không** dựng công thức/phiếu/ledger hoa hồng khi chưa cần — tách phase sau nếu phát sinh nghiệp vụ tính hoa hồng. |

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Trạng thái | Nội dung / Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-15 | Approved (Baseline) | Đối sánh 10 đối thủ + 12 bài học kiến trúc theo kiến trúc plugin thời điểm trước Modular Monolith; được chấp thuận làm baseline cùng `CONF-S14-001` 1.0. | Lịch sử Sprint 14 (2026-11-15) |
| 1.0 | 2026-12-22 | Updated — Pending review | Bổ sung nguồn/URL/ngày truy cập 2026-12-22 cho từng đối thủ (không trích nội dung bản quyền dài); đổi tiêu đề sang module CRM (legacy path `plugins/crm`); cập nhật `L07`/`L10` theo in-process (interface CDI `api/` đề xuất + outbox; event `inventory.voucher.posted`/voucher type `RETURN_IN`; module #11 in-process); cập nhật `L06`/`L11`/`L12` theo module `workflow`/nested route/data view mới; bỏ thuật ngữ kiến trúc cũ. | Owner decision A 2026-12-22; review Sprint 14 |
| 1.1 | 2026-12-22 | Owner-confirmed 1.1 — Owner confirmation delta 2026-12-22 | Ghi nhận Owner interactive confirmation 2026-12-22 chốt toàn bộ delta và Referral chỉ lưu người giới thiệu; bổ sung bài học `L13`; cập nhật nguồn RAW/ANL 1.1 + CONF 3.0; giữ lịch sử 0.1/1.0. | Chủ dự án interactive 2026-12-22; CONF-S14-001 3.0 |
