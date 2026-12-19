| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi / template | UG-S13-INV-001 / Sprint 13 — Rework 4 (`sprint_13_plugin_inventory`) / theo [TEMPLATE](TEMPLATE.md) 1.3 |
| Trạng thái / phiên bản / cập nhật | Draft — đối soát `TR-S13-001` **7.0** (QA Pass); gate Owner-directed; reviewer/khách hàng độc lập **Pending** / **2.0** / 2026-12-19 |
| Lịch sử | 1.0 (57 ảnh TR 4.4, role cũ) → 1.1 (11 ảnh TR 4.5) → 1.2 (ảnh UI mới TR 4.7, 3 role tenant cũ) → **2.0** (viết lại theo Rework 4: 4 vai nhân sự V1–V4 + vai phủ định, luồng `AC-S13-004`, ảnh `TR-S13-001` 7.0 / `retest2/`, giữ ảnh bản cũ tại `assets/sprint_13_inventory/v2/`). Bản cũ không xóa, ghi tại đây |
| Owner / reviewer | `sdlc-pm` / **Self-reviewed** (không giả lập review độc lập, không ký thay khách hàng) |
| Đầu vào | [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) **7.0 §15** (QA Pass, 243 PNG mới `retest2/`) · [CONF-S13-004](../sprints/sprint_13_plugin_inventory/04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 (20 AC P0 + 4 AC P1) · [ANL-S13-002..006](../sprints/sprint_13_plugin_inventory/02_analysis/) 0.1 · [DES-UI-S13-002](../sprints/sprint_13_plugin_inventory/06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 · [TRACE-S13-001](../sprints/sprint_13_plugin_inventory/06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 · [REV-S13-005](../sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0 |
| Đọc trước / đọc tiếp | [TEMPLATE.md](TEMPLATE.md) 1.3 · [Sprint 13 reading guide](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) §10 · [Developer guide](../08_developer_guides/inventory_developer_guide.md) · [Deployment guide](../07_deployment_guides/inventory_deployment_guide.md) |

# Hướng dẫn sử dụng Phân hệ Quản lý Kho (`inventory`) — Sprint 13 Rework 4

Hướng dẫn đi theo **công việc thực tế của 4 vai nhân sự** (Quản trị hệ thống, Quản trị kho, Quản lý vận hành kho, Nhân sự vận hành kho) cùng vai phủ định để kiểm chứng phân quyền. Mỗi luồng chạy end-to-end trên giao diện mới của Rework 4, ảnh thật từ `TR-S13-001` bản **7.0** (`retest2/`), có khung đỏ đúng vùng thao tác; ảnh trong guide được copy và chú thích đỏ tại `assets/sprint_13_inventory/r4/`, bản gốc trong evidence không đổi.

## 1. Thông tin cơ bản

| Trường | Giá trị |
| :--- | :--- |
| Phiên bản | Guide **2.0** / 2026-12-19; đối soát `TR-S13-001` **7.0** (QA verdict Pass; PM gate `REV-S13-005` Owner-directed; khách hàng/reviewer độc lập Pending) |
| Đối tượng / vai trò | **V1 Quản trị hệ thống**, **V2 Quản trị kho**, **V3 Quản lý vận hành kho**, **V4 Nhân sự vận hành kho**; vai phủ định **NEG** (chỉ có permission legacy `inventory:stock:write`, không hiệu lực) — chi tiết [§2.1](#21-vai-người-thực-hiện-và-phạm-vi-quyền) |
| Prerequisite | Module `inventory` đang ACTIVE cho tenant; tài khoản có permission theo vai; route `/settings/apps/inventory/<màn>` (ví dụ `/home`, `/warehouses`, `/skus`, `/stock`, `/reports`) |
| Tenant / CSDL | Ảnh chụp từ tenant QA `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) trên PostgreSQL thật + Redis thật; không H2/mock. Đơn vị dùng thực tế thay tenant/kho/dữ liệu của mình |
| Tài khoản mẫu | V1 `qa4-v1@example.com` (`QA4_V1_SYSADMIN`), V2 `qa4-v2@example.com` (`QA4_V2_WAREHOUSE_ADMIN`), V3 `qa4-v3@example.com` (`QA4_V3_OPS_MANAGER`), V4 `qa4-v4@example.com` (`QA4_V4_OPS_STAFF`), NEG `qa4-neg@example.com` (`QA4_NEG_STOCK_WRITE`). **Không ghi mật khẩu/token** |
| Nền tảng | Desktop `1440×1000` (`>= 1280px`) là luồng chính; Mobile emulation `390×844` tại [§4](#4-hướng-dẫn-dual-mode-mobile-390844) |
| Nguồn ảnh | Một TR canonical `TR-S13-001` 7.0, evidence `08_testing/evidence/rework4-2026-12-18/retest2/` (243 PNG); guide dùng 81 ảnh đã copy + khung đỏ tại `assets/sprint_13_inventory/r4/` |

## 2. Danh sách luồng nghiệp vụ

| STT | Luồng nghiệp vụ | Vai thực hiện | Bằng chứng TR 7.0 | Mục |
| :-- | :--- | :--- | :--- | :--- |
| 1 | Bật/tắt module theo tenant và kiểm tra phạm vi quyền | V1 Quản trị hệ thống | AC-03, AC-02 Pass | [3.1](#31-luồng-1--bậttắt-module-theo-tenant-và-kiểm-tra-phạm-vi-quyền) |
| 2 | Bảng điều phối việc cần làm, quét nhanh và chặn vai phủ định | V1 Quản trị hệ thống | AC-01, AC-02, AC-17 Pass | [3.2](#32-luồng-2--bảng-điều-phối-việc-cần-làm-quét-nhanh-và-chặn-vai-phủ-định) |
| 3 | Tạo kho, vị trí lưu trữ, đóng băng bin và kiểm lỗi inline | V2 Quản trị kho | AC-05, AC-18 Pass | [3.3](#33-luồng-3--tạo-kho-vị-trí-lưu-trữ-đóng-băng-bin-và-kiểm-lỗi-inline) |
| 4 | Tạo SKU, lô/hạn dùng và giữ lô không cho xuất | V2 Quản trị kho | AC-06 Pass | [3.4](#34-luồng-4--tạo-sku-lôhạn-dùng-và-giữ-lô-không-cho-xuất) |
| 5 | Cấu hình chính sách kho, khóa/mở kỳ và báo cáo XNT/Aging | V2 Quản trị kho | AC-14, AC-16, AC-19, AC-20 Pass | [3.5](#35-luồng-5--cấu-hình-chính-sách-kho-khóamở-kỳ-và-báo-cáo-xntaging) |
| 6 | Điều chuyển kho hai bước và xử lý chênh lệch | V3 Quản lý vận hành kho | AC-11 Pass | [3.6](#36-luồng-6--điều-chuyển-kho-hai-bước-và-xử-lý-chênh-lệch) |
| 7 | Kiểm kê mù và duyệt theo SoD | V3 Quản lý vận hành kho | AC-12 Pass | [3.7](#37-luồng-7--kiểm-kê-mù-và-duyệt-theo-sod) |
| 8 | Tạo phiếu xuất FEFO/FIFO, ghi sổ và đảo chứng từ | V4 Nhân sự vận hành kho | AC-10 Pass | [3.8](#38-luồng-8--tạo-phiếu-xuất-fefofifo-ghi-sổ-và-đảo-chứng-từ) |
| 9 | Nhập kho một phần, QC nhiều dòng, backorder và lỗi inline | V4 Nhân sự vận hành kho | AC-08, AC-18 Pass | [3.9](#39-luồng-9--nhập-kho-một-phần-qc-nhiều-dòng-backorder-và-lỗi-inline) |
| 10 | Tra cứu tồn, lọc/sort/F5, context menu, toast và tiếng Anh | V4 Nhân sự vận hành kho | AC-04, AC-17, AC-18, AC-19 Pass | [3.10](#310-luồng-10--tra-cứu-tồn-lọcsortf5-context-menu-toast-và-tiếng-anh) |

## 2.1. Vai người thực hiện và phạm vi quyền

Bốn vai và vai phủ định được tạo bằng IAM REST API và fixture user QA (không SQL nghiêng quyền, không wildcard), theo ma trận 15 permission hiệu lực tại [CONF-S13-004](../sprints/sprint_13_plugin_inventory/04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4; `inventory:stock:write` là legacy không hiệu lực.

| Vai / user QA | Phạm vi `inventory:*` (tóm tắt) | Bằng chứng chính | SoD / phủ định đã kiểm |
| :--- | :--- | :--- | :--- |
| V1 Quản trị hệ thống — `qa4-v1@example.com` | 7 permission inventory + 6 core: quản trị module, vai trò, chính sách, audit, xem kho | Ảnh luồng 1–2 | Bật/tắt module có hiệu lực ngay với V2/V4; truy cập trang quản trị theo quyền |
| V2 Quản trị kho — `qa4-v2@example.com` | 10 permission: quản trị kho/vị trí/SKU/lô, chính sách, khóa kỳ, chứng từ, báo cáo | Ảnh luồng 3–5 | Tạo/sửa danh mục, chính sách; không duyệt phiếu ngoài quyền |
| V3 Quản lý vận hành kho — `qa4-v3@example.com` | 11 permission: chuyển kho, kiểm kê, duyệt/ghi sổ, xử lý chênh lệch, báo cáo | Ảnh luồng 6–7 | Duyệt/ghi sổ theo SoD; ra soát chênh lệch; không tự duyệt việc do chính mình tạo |
| V4 Nhân sự vận hành kho — `qa4-v4@example.com` | 8 permission: xem kho/SKU/lô/tồn, nhặt hàng, nhập kho, đếm kiểm kê, không quản trị danh mục/khóa kỳ | Ảnh luồng 8–10, ảnh mobile | Không thấy nút tạo ngoài quyền; không thấy nút duyệt; chỉ thấy tab được phép |
| NEG — `qa4-neg@example.com` | 1 permission legacy `inventory:stock:write` (không hiệu lực) | Ảnh luồng 2 bước 6 | Vào ứng dụng bị chặn `403`; API từ chối |

## 3. Chi tiết từng luồng (Desktop 1440×1000, UI Rework 4)

### 3.1. Luồng 1 — Bật/tắt module theo tenant và kiểm tra phạm vi quyền
- **Vai người thực hiện:** V1 Quản trị hệ thống — quyền quản trị module/vai trò.
- **Mục đích:** Bật/tắt `inventory` cho tenant; khi tắt thì web ẩn module, khi bật lại thì người dùng vào được ngay.
- **Điều kiện trước:** Tenant có 10 module ACTIVE (trong đó có `inventory`); đăng nhập V1.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-03 (6 bước Pass), AC-02.

1. **Mở danh sách module của tenant tại trang quản trị module.**
   ![V1 luồng 1 bước 1 — danh sách module trước khi tắt](assets/sprint_13_inventory/r4/annot-v1-fl01-step01-danh-sach-module-truoc-khi-tat-desktop.png)
   *Kết quả:* danh sách module hiện trạng thái, `inventory` đang ACTIVE. Khung đỏ khoanh vùng danh sách module.
2. **Bấm tắt `inventory` và xác nhận trong drawer xác nhận.**
   ![V1 luồng 1 bước 2 — xác nhận tắt module](assets/sprint_13_inventory/r4/annot-v1-fl01-step02-xac-nhan-tat-module-desktop.png)
   *Kết quả:* drawer xác nhận nêu rõ hệ quả, nút xác nhận thực hiện tắt; dữ liệu tenant được giữ lại.
3. **Kiểm tra danh sách module sau khi tắt.**
   ![V1 luồng 1 bước 3 — module đã tắt](assets/sprint_13_inventory/r4/annot-v1-fl01-step03-module-da-tat-desktop.png)
   *Kết quả:* `inventory` chuyển INACTIVE; các module khác không đổi.
4. **Đăng nhập V2 mở web để xác nhận module bị ẩn khi tắt.**
   ![V1 luồng 1 bước 4 — web ẩn module khi tắt](assets/sprint_13_inventory/r4/annot-v1-fl01-step04-web-an-khi-module-tat-desktop.png)
   *Kết quả:* menu/route `inventory` không còn khả dụng; API trả `403 MODULE_DISABLED_FOR_TENANT`.
5. **Bật lại `inventory` và xem danh sách sau khi bật.**
   ![V1 luồng 1 bước 5 — module bật lại](assets/sprint_13_inventory/r4/annot-v1-fl01-step05-module-bat-lai-desktop.png)
   *Kết quả:* `inventory` ACTIVE trở lại, người dùng vào được bình thường; dữ liệu cũ vẫn còn.
6. **Đăng nhập V2 mở danh sách phiếu nhập để kiểm tra thao tác bị ẩn theo quyền.**
   ![V1 luồng 1 bước 6 — phân quyền V2 ẩn thao tác](assets/sprint_13_inventory/r4/annot-v1-fl01-step06-phan-quyen-v2-an-thao-tac-desktop.png)
   *Kết quả:* V2 chỉ thấy nút được phép, nút quản trị danh mục/duyệt phiếu không xuất hiện; URL/route giữ trạng thái. ID: `#inventory-navbar-tab-receipts`, `#inventory-receipt-list-table`.

### 3.2. Luồng 2 — Bảng điều phối việc cần làm, quét nhanh và chặn vai phủ định
- **Vai người thực hiện:** V1 Quản trị hệ thống (bước 1–2), V3 (bước 3), V4 (bước 4–5), NEG (bước 6).
- **Mục đích:** Mỗi vai vào thẳng việc cần làm, quét nhanh mã SKU/lô/vị trí; vai không có quyền bị chặn rõ ràng.
- **Điều kiện trước:** Có dữ liệu phiếu/kiểm kê theo vai; đăng nhập lần lượt từng tài khoản.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-01, AC-02, AC-17.

1. **Đăng nhập V1 mở bảng điều phối việc cần làm.**
   ![V1 luồng 2 bước 1 — bảng điều phối V1](assets/sprint_13_inventory/r4/annot-v1-fl02-step01-bang-dieu-phoi-v1-desktop.png)
   *Kết quả:* thẻ việc cần xử lý hiện theo quyền V1; ngày cập nhật `dd/MM/yyyy HH:mm`, không UUID thô. ID: `#inventory-home`, `#inventory-home-section-task`.
2. **Nhập mã vào ô quét nhanh để tìm SKU/lô/vị trí.**
   ![V1 luồng 2 bước 2 — quét nhanh V1](assets/sprint_13_inventory/r4/annot-v1-fl02-step02-quet-nhanh-v1-desktop.png)
   *Kết quả:* hệ thống điều hướng tới kết quả khớp; lỗi/không khớp có thông báo rõ. ID: `#inventory-home-quick-scan`.
3. **Đăng nhập V3 mở bảng điều phối để xem việc chờ duyệt/chênh lệch.**
   ![V1 luồng 2 bước 3 — bảng điều phối V3](assets/sprint_13_inventory/r4/annot-v1-fl02-step03-bang-dieu-phoi-v3-desktop.png)
   *Kết quả:* V3 thấy thẻ việc chờ duyệt/chênh lệch đúng quyền; không có thẻ quản trị danh mục. ID: `#inventory-home-section-transfers`.
4. **Đăng nhập V4 mở bảng điều phối việc vận hành.**
   ![V1 luồng 2 bước 4 — bảng điều phối V4](assets/sprint_13_inventory/r4/annot-v1-fl02-step04-bang-dieu-phoi-v4-desktop.png)
   *Kết quả:* V4 thấy việc nhập/xuất/kiểm kê được phép; thao tác nhanh hiện theo quyền. ID: `#inventory-home-section-quick`.
5. **Kiểm tra V4 không thấy nút tạo danh mục/khóa kỳ ngoài quyền.**
   ![V1 luồng 2 bước 5 — V4 ẩn nút tạo ngoài quyền](assets/sprint_13_inventory/r4/annot-v1-fl02-step05-v4-an-nut-tao-desktop.png)
   *Kết quả:* nút tạo bị ẩn, chỉ còn hành động V4 được phép; không lỗi console. ID: `#inventory-navbar-tab-receipts`.
6. **Đăng nhập vai phủ định NEG mở ứng dụng.**
   ![V1 luồng 2 bước 6 — vai phủ định bị chặn](assets/sprint_13_inventory/r4/annot-v1-fl02-step06-vai-phu-dinh-bi-chan-desktop.png)
   *Kết quả:* màn hình báo không có quyền truy cập; API từ chối bằng mã chuẩn; permission legacy `inventory:stock:write` không mở được chức năng.

### 3.3. Luồng 3 — Tạo kho, vị trí lưu trữ, đóng băng bin và kiểm lỗi inline
- **Vai người thực hiện:** V2 Quản trị kho — quyền quản trị kho/vị trí/bin.
- **Mục đích:** Tạo kho, thêm Zone/Rack/Bin, đóng băng bin; form kiểm lỗi inline và chuyển focus về trường lỗi đầu.
- **Điều kiện trước:** Có chi nhánh; đăng nhập V2.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.4/§15.10, flow AC-05, AC-18, BUG-745.

1. **Mở drawer tạo kho và bấm Lưu khi để trống để xem kiểm lỗi.**
   ![V2 luồng 3 bước 1 — tạo kho thiếu trường](assets/sprint_13_inventory/r4/annot-v2-fl03-step01-tao-kho-thieu-truong-desktop.png)
   *Kết quả:* lỗi inline đỏ tại các trường bắt buộc; không gửi request; dữ liệu không bị mất. ID: `#inventory-warehouse-drawer-panel`.
2. **Quan sát focus tự động về trường lỗi đầu tiên (Mã kho).**
   ![V2 luồng 3 bước 2 — focus trường lỗi đầu](assets/sprint_13_inventory/r4/annot-v2-fl03-step02-focus-truong-loi-dau-desktop.png)
   *Kết quả:* con trỏ nằm đúng ô `Mã kho`, lỗi inline hiện dưới trường. ID: `#inventory-warehouse-drawer-input-code`.
3. **Nhập Mã kho nhưng thiếu Tên rồi bấm Lưu lần nữa.**
   ![V2 luồng 3 bước 3 — focus trường Tên khi thiếu](assets/sprint_13_inventory/r4/annot-v2-fl03-step03-focus-ten-khi-thieu-name-desktop.png)
   *Kết quả:* focus chuyển về ô `Tên`, giữ nguyên Mã kho, không gửi request. ID: `#inventory-warehouse-drawer-input-name`.
4. **Điền đầy đủ thông tin kho và lưu.**
   ![V2 luồng 3 bước 4 — điền form tạo kho](assets/sprint_13_inventory/r4/annot-v2-fl03-step04-dien-form-tao-kho-desktop.png)
   *Kết quả:* kho được tạo, drawer chi tiết mở đúng kho mới. ID: `#inventory-warehouse-drawer-save`.
5. **Kiểm tra kho mới chưa có ô kệ và cảnh báo quản trị.**
   ![V2 luồng 3 bước 5 — kho mới chưa có ô](assets/sprint_13_inventory/r4/annot-v2-fl03-step05-kho-moi-chua-co-o-desktop.png)
   *Kết quả:* cảnh báo kho chưa có bin hiện rõ; bảng giữ header/footer cố định, chỉ cuộn vùng dữ liệu. ID: `#inventory-warehouse-bins-warning`.
6. **Thêm Zone, Rack, Bin cho kho mới.**
   ![V2 luồng 3 bước 6 — tạo Zone/Rack/Bin](assets/sprint_13_inventory/r4/annot-v2-fl03-step06-tao-zone-rack-bin-desktop.png)
   *Kết quả:* cây vị trí hiện đủ Zone/Rack/Bin; mã trùng báo lỗi inline. ID: `#inventory-warehouse-btn-add-zone`, `#inventory-bin-list-table`.
7. **Đóng băng một bin kèm lý do.**
   ![V2 luồng 3 bước 7 — đóng băng bin](assets/sprint_13_inventory/r4/annot-v2-fl03-step07-dong-bang-bin-desktop.png)
   *Kết quả:* bin chuyển trạng thái đóng băng, có lý do và người thực hiện. ID: `#inventory-bin-freeze-input-reason`, `#inventory-warehouse-chip-frozen-bins`.

### 3.4. Luồng 4 — Tạo SKU, lô/hạn dùng và giữ lô không cho xuất
- **Vai người thực hiện:** V2 Quản trị kho — quyền quản trị SKU/lô.
- **Mục đích:** Tạo SKU kèm UoM và cấu hình tồn; tìm lô, giữ lô để chặn xuất.
- **Điều kiện trước:** Đã có danh mục; đăng nhập V2.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-06.

1. **Mở drawer tạo SKU và bấm Lưu khi để trống.**
   ![V2 luồng 4 bước 1 — tạo SKU thiếu trường](assets/sprint_13_inventory/r4/annot-v2-fl04-step01-tao-sku-thieu-truong-desktop.png)
   *Kết quả:* lỗi inline tại trường bắt buộc; focus vào trường lỗi đầu; 0 request. ID: `#inventory-sku-drawer-panel`.
2. **Điền mã, tên, UoM, tồn min/max và lưu.**
   ![V2 luồng 4 bước 2 — điền form SKU + UoM](assets/sprint_13_inventory/r4/annot-v2-fl04-step02-dien-form-sku-va-uom-desktop.png)
   *Kết quả:* bảng UoM quy đổi hợp lệ, nút lưu hoạt động. ID: `#inventory-sku-drawer-input-code`, `#inventory-sku-drawer-save`.
3. **Kiểm tra SKU vừa tạo trong chi tiết.**
   ![V2 luồng 4 bước 3 — SKU đã tạo](assets/sprint_13_inventory/r4/annot-v2-fl04-step03-sku-da-tao-desktop.png)
   *Kết quả:* SKU hiện trong danh sách và drawer chi tiết, tồn min/max đúng. ID: `#inventory-sku-list-table`.
4. **Mở tab Lô & Serial, tìm lô theo mã.**
   ![V2 luồng 4 bước 4 — tìm lô theo mã](assets/sprint_13_inventory/r4/annot-v2-fl04-step04-tim-lo-theo-ma-desktop.png)
   *Kết quả:* bảng lô lọc đúng theo từ khóa; hạn dùng hiển thị `dd/MM/yyyy`. ID: `#inventory-navbar-tab-lots`.
5. **Mở context menu chuột phải trên dòng lô và chọn Giữ lô.**
   ![V2 luồng 4 bước 5 — menu giữ lô](assets/sprint_13_inventory/r4/annot-v2-fl04-step05-menu-giu-lo-desktop.png)
   *Kết quả:* menu ngữ cảnh đầy đủ (bàn phím/chuột phải), mở drawer nhập lý do giữ. ID: `#inventory-lot-btn-hold`.
6. **Nhập lý do giữ lô và kiểm tra lô bị chặn xuất.**
   ![V2 luồng 4 bước 6 — lô đã giữ bị chặn](assets/sprint_13_inventory/r4/annot-v2-fl04-step06-lo-da-giu-khong-xuat-duoc-desktop.png)
   *Kết quả:* lô hiện trạng thái đang giữ; khi tạo phiếu xuất lô này không được gợi ý. ID: `#inventory-lot-hold-input-reason`, `#inventory-lot-hold-btn-submit`.

### 3.5. Luồng 5 — Cấu hình chính sách kho, khóa/mở kỳ và báo cáo XNT/Aging
- **Vai người thực hiện:** V2 Quản trị kho (bước 1–4), V3/V1 được quyền (bước 5–6), báo cáo xem theo quyền (bước 7–9).
- **Mục đích:** Đổi chính sách kho theo tenant/kho, khóa kỳ kế toán, mở kỳ khi cần; xem XNT/Aging và xuất CSV.
- **Điều kiện trước:** Có dữ liệu nhập/xuất; đăng nhập đúng vai.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.3/§15.10, flow AC-14, AC-16, AC-19, AC-20, BUG-744.

1. **Mở màn Chính sách kho để xem giá trị hiện tại.**
   ![V2 luồng 5 bước 1 — chính sách kho hiện tại](assets/sprint_13_inventory/r4/annot-v2-fl05-step01-chinh-sach-kho-hien-tai-desktop.png)
   *Kết quả:* các giá trị costing method, near expiry, stale transit, require QC hiện rõ. ID: `#inventory-policy-screen`.
2. **Nhập giá trị khoảng hạn dùng không hợp lệ để kiểm lỗi.**
   ![V2 luồng 5 bước 2 — chính sách giá trị sai](assets/sprint_13_inventory/r4/annot-v2-fl05-step02-chinh-sach-gia-tri-sai-desktop.png)
   *Kết quả:* lỗi inline tại trường sai, focus đúng trường, 0 request. ID: `#inventory-policy-input-near-expiry-days`.
3. **Nhập giá trị hợp lệ và xác nhận lưu chính sách.**
   ![V2 luồng 5 bước 3 — xác nhận lưu chính sách](assets/sprint_13_inventory/r4/annot-v2-fl05-step03-xac-nhan-luu-chinh-sach-desktop.png)
   *Kết quả:* hộp xác nhận inline/CTA (không Modal); Esc hủy an toàn. ID: `#inventory-policy-btn-save`.
4. **Tải lại trang để kiểm tra chính sách đã lưu.**
   ![V2 luồng 5 bước 4 — chính sách đã lưu](assets/sprint_13_inventory/r4/annot-v2-fl05-step04-chinh-sach-da-luu-desktop.png)
   *Kết quả:* chính sách giữ giá trị mới sau reload; audit ghi nhận thay đổi. ID: `#inventory-policy-form`.
5. **Mở Khóa kỳ, tạo kỳ tháng mới.**
   ![V2 luồng 5 bước 5 — kỳ khóa đã tạo](assets/sprint_13_inventory/r4/annot-v2-fl05-step05-ky-khoa-da-tao-desktop.png)
   *Kết quả:* kỳ mới ở trạng thái ACTIVE, ngày giờ `dd/MM/yyyy HH:mm`. ID: `#inventory-period-input-month`.
6. **Mở khóa kỳ bằng người khác người tạo (Checker/V3) kèm lý do.**
   ![V2 luồng 5 bước 6 — xác nhận mở khóa kỳ](assets/sprint_13_inventory/r4/annot-v2-fl05-step06-xac-nhan-mo-khoa-ky-desktop.png)
   *Kết quả:* drawer xác nhận mở khóa, bắt buộc lý do; kỳ chuyển UNLOCKED. ID: `#inventory-period-input-unlock-reason`, `#inventory-period-btn-submit-unlock`.
7. **Mở báo cáo Xuất nhập tồn và đối chiếu công thức Đầu kỳ + Nhập − Xuất = Cuối kỳ.**
   ![V2 luồng 5 bước 7 — báo cáo XNT](assets/sprint_13_inventory/r4/annot-v2-fl05-step07-bao-cao-xnt-desktop.png)
   *Kết quả:* số liệu khớp API; cột giá vốn hiện theo quyền. ID: `#inventory-report-list-table`.
8. **Chuyển sang báo cáo Aging, lọc bucket NO_EXPIRY và kiểm tra ID dòng.**
   ![V2 luồng 5 bước 8 — Aging lọc bucket, ID duy nhất](assets/sprint_13_inventory/r4/annot-v2-fl05-step08-aging-loc-bucket-id-duy-nhat-desktop.png)
   *Kết quả:* mọi dòng/cell/menu có `#id` duy nhất (kể cả các dòng trùng nội dung chỉ khác kho); sort/F5/context menu hoạt động đúng. ID: `#inventory-report-filter-report`.
9. **Xuất CSV báo cáo XNT theo bộ lọc đang chọn.**
   ![V2 luồng 5 bước 9 — xuất CSV XNT](assets/sprint_13_inventory/r4/annot-v2-fl05-step09-xuat-csv-xnt-desktop.png)
   *Kết quả:* file CSV tải về đúng bộ lọc; lỗi khoảng ngày hiển thị inline + API 400. ID: `#inventory-report-export-error`.

### 3.6. Luồng 6 — Điều chuyển kho hai bước và xử lý chênh lệch
- **Vai người thực hiện:** V3 Quản lý vận hành kho (và V4 được phép nhặt/nhận theo quyền).
- **Mục đích:** Tạo phiếu chuyển TWO_STEP, xuất chuyển, nhận hàng ở kho đích; xử lý chênh lệch có lý do.
- **Điều kiện trước:** Có tồn ở kho nguồn; hai kho khác nhau; đăng nhập V3.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-11.

1. **Mở drawer tạo phiếu chuyển kho, chọn kho đi/kho đến và dòng hàng.**
   ![V3 luồng 6 bước 1 — tạo phiếu chuyển kho](assets/sprint_13_inventory/r4/annot-v3-fl06-step01-tao-phieu-chuyen-kho-desktop.png)
   *Kết quả:* stepper 1-2-3 hiện rõ; kho đi/đến hiện mã - tên. ID: `#inventory-transfer-drawer-warehouse-from`, `#inventory-transfer-drawer-warehouse-to`.
2. **Bấm Xuất chuyển tại bước 1 để xác nhận xuất khỏi kho nguồn.**
   ![V3 luồng 6 bước 2 — xuất chuyển bước 1](assets/sprint_13_inventory/r4/annot-v3-fl06-step02-xuat-chuyen-buoc-1-desktop.png)
   *Kết quả:* tồn chuyển sang Đang đi đường; phiếu ở trạng thái IN_TRANSIT. ID: `#inventory-transfer-btn-dispatch`.
3. **Nhận hàng tại kho đích ở bước 2.**
   ![V3 luồng 6 bước 3 — nhận hàng kho đích](assets/sprint_13_inventory/r4/annot-v3-fl06-step03-nhan-hang-kho-dich-desktop.png)
   *Kết quả:* form nhận hiện số gửi/số nhận; nhập số thực nhận và lý do nếu lệch. ID: `#inventory-transfer-btn-receive`.
4. **Mở bảng chênh lệch để xem các dòng lệch cần xử lý.**
   ![V3 luồng 6 bước 4 — bảng chênh lệch V3](assets/sprint_13_inventory/r4/annot-v3-fl06-step04-bang-chenh-lech-v3-desktop.png)
   *Kết quả:* bảng chênh lệch lọc theo kho/trạng thái; giữ header/footer cố định. ID: `#inventory-transfer-discrepancy-table`.
5. **Mở drawer xử lý chênh lệch, chọn phương án và nhập lý do.**
   ![V3 luồng 6 bước 5 — drawer xử lý chênh lệch](assets/sprint_13_inventory/r4/annot-v3-fl06-step05-drawer-xu-ly-chenh-lech-desktop.png)
   *Kết quả:* drawer có phương án xử lý và trường lý do; nút xác nhận chỉ mở khi hợp lệ. ID: `#inventory-transfer-resolve-drawer-panel`.
6. **Bấm xác nhận khi chưa nhập lý do để kiểm lỗi inline.**
   ![V3 luồng 6 bước 6 — xử lý thiếu lý do báo lỗi](assets/sprint_13_inventory/r4/annot-v3-fl06-step06-xu-ly-khong-ly-do-loi-desktop.png)
   *Kết quả:* lỗi inline tại trường lý do, focus về trường, 0 request. ID: `#inventory-transfer-resolve-input-reason`.
7. **Nhập lý do hợp lệ và xác nhận; phiếu chuyển sang đã ghi sổ.**
   ![V3 luồng 6 bước 7 — đã xử lý chênh lệch](assets/sprint_13_inventory/r4/annot-v3-fl06-step07-da-xu-ly-xong-desktop.png)
   *Kết quả:* phiếu POSTED, tồn kho đích/nguồn cân đối; audit ghi nhận đủ. ID: `#inventory-transfer-resolve-btn-confirm`, `#inventory-toast-success`.

### 3.7. Luồng 7 — Kiểm kê mù và duyệt theo SoD
- **Vai người thực hiện:** V3 Quản lý vận hành kho tạo/ra soát/duyệt; V4 đếm (bước đếm dùng chung luồng nghiệp vụ).
- **Mục đích:** Tạo phiên kiểm kê mù, nhập số đếm, ra soát chênh lệch và duyệt/ghi sổ có kiểm soát ngưỡng.
- **Điều kiện trước:** Kho có hàng; người duyệt khác người đếm/người tạo (SoD); đăng nhập V3.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.9 (flow BUG-741), AC-12.

1. **Mở drawer tạo phiên kiểm kê mù (FULL) cho kho.**
   ![V3 luồng 7 bước 1 — tạo phiên kiểm kê mù](assets/sprint_13_inventory/r4/annot-v3-fl07-step01-tao-phien-kiem-ke-mu-desktop.png)
   *Kết quả:* form chọn kho/scope/blind; nhãn scope hiển thị tiếng Việt (`Toàn kho`). ID: `#inventory-create-toggle-blind`, `#inventory-create-select-scope`.
2. **Bắt đầu phiên để chuyển sang trạng thái đang đếm mù.**
   ![V3 luồng 7 bước 2 — phiên đang đếm mù](assets/sprint_13_inventory/r4/annot-v3-fl07-step02-phien-dang-dem-mu-desktop.png)
   *Kết quả:* phiên COUNTING; số hệ thống bị ẩn với người đếm (blind). ID: `#inventory-stocktake-btn-start`.
3. **Nhập số đếm từng dòng và bấm lưu số đếm.**
   ![V3 luồng 7 bước 3 — lưu số đếm](assets/sprint_13_inventory/r4/annot-v3-fl07-step03-luu-so-dem-desktop.png)
   *Kết quả:* các dòng đã đếm được tô rõ; lỗi inline nếu số âm/không hợp lệ. ID: `#inventory-stocktake-btn-save-count`.
4. **Trình duyệt để chuyển phiên sang chờ duyệt.**
   ![V3 luồng 7 bước 4 — phiên chờ duyệt](assets/sprint_13_inventory/r4/annot-v3-fl07-step04-phien-cho-duyet-desktop.png)
   *Kết quả:* phiên REVIEWING, hiện bảng chênh lệch số đếm vs hệ thống. ID: `#inventory-stocktake-btn-review`.
5. **V3 ra soát chênh lệch và ngưỡng duyệt.**
   ![V3 luồng 7 bước 5 — V3 ra soát chênh lệch](assets/sprint_13_inventory/r4/annot-v3-fl07-step05-v3-ra-soat-chenh-lech-desktop.png)
   *Kết quả:* bảng chênh lệch và bước xác nhận hiện đủ; SoD ngăn tự duyệt sai vai. ID: `#inventory-stocktake-review-table`.
6. **Bấm duyệt khi vượt ngưỡng để kiểm thông báo chặn.**
   ![V3 luồng 7 bước 6 — duyệt vượt ngưỡng bị chặn](assets/sprint_13_inventory/r4/annot-v3-fl07-step06-duyet-vuot-nguong-bi-chan-desktop.png)
   *Kết quả:* yêu cầu bật xác nhận ngưỡng/người duyệt phù hợp; thông báo lỗi inline rõ ràng, 0 request khi chưa đủ điều kiện. ID: `#inventory-stocktake-toggle-threshold-check`.
7. **Xác nhận duyệt hợp lệ; phiên POSTED và sinh chứng từ điều chỉnh.**
   ![V3 luồng 7 bước 7 — phiên đã ghi sổ](assets/sprint_13_inventory/r4/annot-v3-fl07-step07-phien-da-ghi-so-desktop.png)
   *Kết quả:* phiên POSTED, danh sách chứng từ điều chỉnh hiện đầy đủ; tồn kho cập nhật. ID: `#inventory-stocktake-btn-approve`, `#inventory-stocktake-vouchers-list`.

### 3.8. Luồng 8 — Tạo phiếu xuất FEFO/FIFO, ghi sổ và đảo chứng từ
- **Vai người thực hiện:** V4 Nhân sự vận hành kho — quyền tạo/nhặt/ghi sổ phiếu xuất.
- **Mục đích:** Tạo phiếu xuất, chọn chiến lược FEFO/FIFO, nhặt hàng, ghi sổ và đảo chứng từ khi cần (tồn phục hồi đúng).
- **Điều kiện trước:** Có tồn khả dụng ở kho; lô không bị giữ; đăng nhập V4.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.9/§15.10, flow AC-10, BUG-736.

1. **Mở drawer tạo phiếu xuất, chọn kho ngữ cảnh và dòng SKU.**
   ![V4 luồng 8 bước 1 — tạo phiếu xuất](assets/sprint_13_inventory/r4/annot-v4-fl08-step01-tao-phieu-xuat-desktop.png)
   *Kết quả:* stepper 1-2-3, kho hiện mã - tên; SKU chọn từ picker danh mục. ID: `#inventory-issue-drawer-panel`.
2. **Chọn chiến lược FEFO và xem gợi ý nhặt theo lô.**
   ![V4 luồng 8 bước 2 — gợi ý FEFO](assets/sprint_13_inventory/r4/annot-v4-fl08-step02-goi-y-fefo-desktop.png)
   *Kết quả:* gợi ý lô/hạn dùng theo FEFO, không chọn lô đang giữ. ID: `#inventory-issue-suggestions`.
3. **Nhập số lượng nhặt và xác nhận nhặt hàng.**
   ![V4 luồng 8 bước 3 — xác nhận nhặt hàng](assets/sprint_13_inventory/r4/annot-v4-fl08-step03-xac-nhan-nhat-hang-desktop.png)
   *Kết quả:* số nhặt được kiểm soát không vượt tồn khả dụng; lỗi inline khi thiếu. ID: `#inventory-issue-btn-pick`.
4. **Bấm ghi sổ phiếu xuất.**
   ![V4 luồng 8 bước 4 — phiếu xuất đã ghi sổ](assets/sprint_13_inventory/r4/annot-v4-fl08-step04-phieu-xuat-da-ghi-so-desktop.png)
   *Kết quả:* phiếu POSTED, tồn kho giảm đúng; toast góc trên phải. ID: `#inventory-issue-btn-post`, `#inventory-toast-success`.
5. **Mở drawer đảo chứng từ phiếu xuất, chọn thời điểm và nhập lý do.**
   ![V4 luồng 8 bước 5 — xác nhận đảo chứng từ](assets/sprint_13_inventory/r4/annot-v4-fl08-step05-xac-nhan-dao-chung-tu-desktop.png)
   *Kết quả:* ngày giờ hiển thị `dd/MM/yyyy HH:mm` (không ISO thô); lý do bắt buộc và focus đúng trường lỗi. ID: `#inventory-reverse-input-reason`, `#inventory-reverse-btn-confirm`.
6. **Kiểm tra tồn kho sau khi đảo phiếu xuất.**
   ![V4 luồng 8 bước 6 — tồn kho phục hồi sau đảo](assets/sprint_13_inventory/r4/annot-v4-fl08-step06-ton-kho-phuc-hoi-sau-dao-desktop.png)
   *Kết quả:* tồn kho và sổ cái khôi phục đúng số trước khi xuất; phiếu gốc vẫn giữ liên kết. ID: `#inventory-issue-detail-form`.

### 3.9. Luồng 9 — Nhập kho một phần, QC nhiều dòng, backorder và lỗi inline
- **Vai người thực hiện:** V4 Nhân sự vận hành kho — quyền nhận hàng/QC.
- **Mục đích:** Nhận một phần, tạo backorder, xử lý QC từng dòng và chỉ POSTED khi hết dòng chờ QC.
- **Điều kiện trước:** Có phiếu nhập DRAFT/READY; kho có chính sách require QC nếu kiểm QC; đăng nhập V4.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.9, flow BUG-733, BUG-734, BUG-735, BUG-732.

1. **Tạo phiếu nhập 2 dòng tại kho có kiểm QC.**
   ![V4 luồng 9 bước 1 — tạo phiếu nhập 2 dòng](assets/sprint_13_inventory/r4/annot-v4-fl09-step01-tao-phieu-nhap-2-dong-desktop.png)
   *Kết quả:* phiếu nhập mở ở bước nhận; 2 dòng hàng hiện từ picker. ID: `#inventory-create-drawer-panel`, `#inventory-create-btn-add-line`.
2. **Nhập thực nhận 8/10 cho dòng lô và xem trạng thái từng dòng.**
   ![V4 luồng 9 bước 2 — nhận một phần 8 trên 10](assets/sprint_13_inventory/r4/annot-v4-fl09-step02-nhan-mot-phan-8-tren-10-desktop.png)
   *Kết quả:* chênh lệch hiển thị inline; hệ thống gợi ý tạo phiếu nhập bù. ID: `#inventory-receipt-btn-receive`.
3. **Chọn tạo phiếu nhập bù (backorder) trong xác nhận.**
   ![V4 luồng 9 bước 3 — chọn tạo phiếu nhập bù](assets/sprint_13_inventory/r4/annot-v4-fl09-step03-chon-tao-phieu-nhap-bu-desktop.png)
   *Kết quả:* backorder được tạo nối vào phiếu gốc; xử lý được cả dòng có QC. ID: `#inventory-receipt-btn-backorder`.
4. **Mở hàng chờ QC và chỉ thấy các dòng đang PENDING.**
   ![V4 luồng 9 bước 4 — hàng chờ kiểm chất](assets/sprint_13_inventory/r4/annot-v4-fl09-step04-hang-cho-kiem-chat-desktop.png)
   *Kết quả:* form QC chỉ liệt kê dòng chờ; dòng đã QC không lặp lại. ID: `#inventory-receipt-qc-form`.
5. **Nhập kết quả QC (đạt/không đạt, lý do) và bấm xác nhận.**
   ![V4 luồng 9 bước 5 — xác nhận kết quả QC](assets/sprint_13_inventory/r4/annot-v4-fl09-step05-xac-nhan-ket-qua-qc-desktop.png)
   *Kết quả:* kết quả QC ghi nhận cho từng dòng; tổng lỗi QC không còn tồn đọng; nút Next mở khi hợp lệ. ID: `#inventory-receipt-btn-confirm-qc`.
6. **Kiểm tra phiếu đã POSTED khi tất cả dòng xử lý xong.**
   ![V4 luồng 9 bước 6 — phiếu nhập posted](assets/sprint_13_inventory/r4/annot-v4-fl09-step06-phieu-nhap-posted-desktop.png)
   *Kết quả:* phiếu POSTED đúng lúc; không lỗi 409 thừa; mã trạng thái chuẩn `IN_QC`/`POSTED`. ID: `#inventory-receipt-detail-form`.
7. **Ở phiếu nháp nhận hàng, bấm Next khi chưa nhập dữ liệu để kiểm lỗi.**
   ![V4 luồng 9 bước 7 — nhận hàng thiếu dữ liệu](assets/sprint_13_inventory/r4/annot-v4-fl09-step07-nhan-hang-thieu-du-lieu-desktop.png)
   *Kết quả:* lỗi validation hiển thị tại từng trường; focus trường lỗi đầu; 0 request. ID: `#inventory-receipt-confirm-receive`.
8. **Quan sát lỗi inline giữ dữ liệu đã nhập khi chuyển bước.**
   ![V4 luồng 9 bước 8 — lỗi inline giữ dữ liệu](assets/sprint_13_inventory/r4/annot-v4-fl09-step08-loi-inline-giu-du-lieu-desktop.png)
   *Kết quả:* dữ liệu đã nhập không mất, tổng hợp lỗi rõ ràng, không chặn sai; Esc đóng confirm an toàn. ID: `#inventory-receipt-confirm-error`.

### 3.10. Luồng 10 — Tra cứu tồn, lọc/sort/F5, context menu, toast và tiếng Anh
- **Vai người thực hiện:** V4 Nhân sự vận hành kho (có quyền xem tồn; kế toán/V3 xem theo quyền).
- **Mục đích:** Tra cứu tồn/bảng dữ liệu nhanh, giữ trạng thái lọc/sort trên URL, thao tác ngữ cảnh, đọc thông báo và chuyển ngôn ngữ Anh.
- **Điều kiện trước:** Có dữ liệu tồn/kho/phiếu; đăng nhập V4.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.3/§15.10, flow AC-04, AC-17, AC-18, AC-19, AC-20.

1. **Mở bảng tồn kho để xem tồn thực tế/đang giữ/khả dụng.**
   ![V4 luồng 10 bước 1 — bảng tồn kho](assets/sprint_13_inventory/r4/annot-v4-fl10-step01-bang-ton-kho-desktop.png)
   *Kết quả:* dữ liệu tồn hiện đúng kho ngữ cảnh; cột số/ngày đúng định dạng; header/footer cố định. ID: `#inventory-stock-list-table`.
2. **Lọc theo từ khóa rồi nhấn F5.**
   ![V4 luồng 10 bước 2 — lọc F5 giữ trạng thái](assets/sprint_13_inventory/r4/annot-v4-fl10-step02-loc-f5-giu-trang-thai-desktop.png)
   *Kết quả:* bộ lọc/trang thái nằm trên URL, giữ nguyên sau F5/Back/Forward. ID: `#inventory-stock-filter-sku`.
3. **Mở context menu chuột phải trên dòng dữ liệu để thao tác.**
   ![V4 luồng 10 bước 3 — context menu chuột phải](assets/sprint_13_inventory/r4/annot-v4-fl10-step03-context-menu-chuot-phai-desktop.png)
   *Kết quả:* menu ngữ cảnh đủ hành động, i18n, không emoji; fallback nút 3 chấm trên mobile. ID: `#inventory-stock-row-menu-<rowKey>`.
4. **Mở drawer chi tiết dòng và nhấn F5 để kiểm tra khôi phục trạng thái.**
   ![V4 luồng 10 bước 4 — drawer chi tiết F5](assets/sprint_13_inventory/r4/annot-v4-fl10-step04-drawer-chi-tiet-f5-desktop.png)
   *Kết quả:* drawer mở đúng bản ghi qua URL, giữ sau reload; không dùng Modal. ID: `#inventory-stock-drawer-panel`.
5. **Thực hiện thao tác thành công để xem toast góc trên phải.**
   ![V4 luồng 10 bước 5 — toast góc trên phải](assets/sprint_13_inventory/r4/annot-v4-fl10-step05-toast-goc-tren-phai-desktop.png)
   *Kết quả:* toast thành công ở góc trên phải, tự ẩn, không đè footer bảng. ID: `#inventory-toast-success`.
6. **Mở form có kiểm lỗi để quan sát lỗi inline + focus giữ dữ liệu.**
   ![V4 luồng 10 bước 6 — lỗi inline giữ dữ liệu và focus](assets/sprint_13_inventory/r4/annot-v4-fl10-step06-loi-inline-giu-du-lieu-va-focus-desktop.png)
   *Kết quả:* lỗi ngay cạnh trường, focus trường lỗi đầu, dữ liệu giữ nguyên; 0 console.error. ID: `#inventory-warehouse-drawer-input-code`.
7. **Chuyển ngôn ngữ sang tiếng Anh để kiểm tra i18n hai chiều.**
   ![V4 luồng 10 bước 7 — giao diện tiếng Anh](assets/sprint_13_inventory/r4/annot-v4-fl10-step07-giao-dien-tieng-anh-desktop.png)
   *Kết quả:* nhãn/cột/nút chuyển tiếng Anh đầy đủ, 0 raw key; quay lại tiếng Việt vẫn giữ trạng thái. ID: `#inventory-navbar-tab-skus`.
8. **Mở báo cáo XNT với khoảng ngày sai để xem thông báo lỗi.**
   ![V4 luồng 10 bước 8 — báo cáo khoảng ngày sai](assets/sprint_13_inventory/r4/annot-v4-fl10-step08-bao-cao-khoang-ngay-sai-desktop.png)
   *Kết quả:* lỗi inline + API 400 `INV_DATE_RANGE_INVALID`, không hiển thị dữ liệu sai. ID: `#inventory-report-filter-from-error`.

## 4. Hướng dẫn Dual-Mode (Mobile 390×844)

Ảnh mobile thật từ `retest2/mobile/` (Playwright device emulation `390×844`), mỗi ảnh là một màn/thao tác trong luồng tương ứng; không có ảnh chức năng rời rạc.

1. **V1 mở bảng điều phối việc cần làm trên mobile.**
   ![Mobile — V1 task inbox](assets/sprint_13_inventory/r4/annot-mob-01-v1-task-inbox-mobile.png)
   *Kết quả:* thẻ việc hiện một cột, không tràn ngang, `overflow=0`, vùng bấm >=40px. ID: `#inventory-home`.
2. **V2 mở bảng điều phối trên mobile.**
   ![Mobile — V2 task inbox](assets/sprint_13_inventory/r4/annot-mob-02-v2-task-inbox-mobile.png)
   *Kết quả:* thao tác nhanh theo quyền V2 hiện đủ, không cắt chữ. ID: `#inventory-home-section-quick`.
3. **V4 dùng thao tác nhanh Nhập kho từ bảng điều phối.**
   ![Mobile — thao tác nhanh](assets/sprint_13_inventory/r4/annot-mob-03-thao-tac-nhanh-mobile.png)
   *Kết quả:* drawer tạo phiếu mở toàn màn trên mobile, nút đóng >=40px. ID: `#inventory-create-drawer-panel`.
4. **Mở menu điều hướng trên mobile và chọn màn cần làm.**
   ![Mobile — menu điều hướng](assets/sprint_13_inventory/r4/annot-mob-04-menu-dieu-huong-mobile.png)
   *Kết quả:* menu cuộn tới cuối không cắt chữ; tab được phép theo quyền; đóng menu giữ route. ID: `#inventory-navbar-btn-mobile-menu`.
5. **V2 mở drawer tạo kho toàn màn và kiểm lỗi focus.**
   ![Mobile — drawer tạo kho](assets/sprint_13_inventory/r4/annot-mob-05-drawer-tao-kho-toan-man-mobile.png)
   *Kết quả:* panel toàn màn `390×844`, focus đúng trường lỗi đầu, nút đóng >=40px, 0 overflow. ID: `#inventory-warehouse-drawer-input-code`.
6. **Mở báo cáo Aging trên mobile.**
   ![Mobile — báo cáo Aging](assets/sprint_13_inventory/r4/annot-mob-06-bao-cao-aging-mobile.png)
   *Kết quả:* bảng cuộn ngang trong khung, mọi dòng có ID duy nhất, header/footer cố định. ID: `#inventory-report-list-table`.
7. **Mở phiên kiểm kê đếm mù trên mobile.**
   ![Mobile — kiểm kê đếm mù](assets/sprint_13_inventory/r4/annot-mob-07-kiem-ke-dem-mu-mobile.png)
   *Kết quả:* form đếm gọn, input >=40px, lưu số đếm hoạt động. ID: `#inventory-stocktake-count-form`.
8. **Mở luồng nhặt hàng xuất kho bước 1 trên mobile.**
   ![Mobile — xuất kho nhặt hàng](assets/sprint_13_inventory/r4/annot-mob-08-xuat-kho-nhat-hang-mobile.png)
   *Kết quả:* stepper và dòng gợi ý đọc được, nút thao tác >=40px. ID: `#inventory-issue-stepper`.
9. **Kiểm lỗi nhập hàng trống trên mobile.**
   ![Mobile — lỗi inline nhập hàng](assets/sprint_13_inventory/r4/annot-mob-09-loi-inline-mobile.png)
   *Kết quả:* lỗi inline hiện cạnh trường, dữ liệu giữ, 0 request, 0 overflow. ID: `#inventory-receipt-confirm-error`.
10. **Cuộn ngang bảng SKU trên mobile.**
    ![Mobile — bảng SKU cuộn ngang](assets/sprint_13_inventory/r4/annot-mob-10-bang-cuon-ngang-mobile.png)
    *Kết quả:* bảng cuộn ngang trong khung, header/footer cố định, touch target >=40px. ID: `#inventory-sku-list-table`.
11. **Xem toast thành công ở đầu màn mobile.**
    ![Mobile — toast đầu màn](assets/sprint_13_inventory/r4/annot-mob-11-toast-dau-man-mobile.png)
    *Kết quả:* toast top, tự ẩn, không che nút thao tác chính; 0 console.error. ID: `#inventory-toast-success`.

## 4A. Đối chiếu v1.2 → v2.0 (không dùng làm luồng hướng dẫn)

| Thay đổi Rework 4 | Ảnh bản cũ (v1.2, giữ tham chiếu) | Ảnh bản mới (v2.0) |
| :--- | :--- | :--- |
| Từ 3 role cũ sang 4 vai nhân sự + vai phủ định, bảng điều phối theo quyền | [Ảnh v1.2 — danh mục kho](assets/sprint_13_inventory/v2/annot-FL-01-AC-03-s01-mo-danh-muc-kho-admin-desktop-1440x1000-20261216T115209.png) | [Ảnh v2.0 — kho & vị trí](assets/sprint_13_inventory/r4/annot-v2-fl03-step05-kho-moi-chua-co-o-desktop.png) |
| Form kiểm lỗi inline + focus trường lỗi đầu | [Ảnh v1.2 — danh mục SKU](assets/sprint_13_inventory/v2/annot-FL-01-AC-03-s04-danh-muc-sku-admin-desktop-1440x1000-20261216T115215.png) | [Ảnh v2.0 — focus lỗi đầu](assets/sprint_13_inventory/r4/annot-v2-fl03-step02-focus-truong-loi-dau-desktop.png) |
| Aging nhiều kho cùng SKU/lô/bucket: ID duy nhất | [Ảnh v1.2 — Aging](assets/sprint_13_inventory/v2/annot-FL-09-AC-18-aging-size200-desktop-1440x1000-20261216T122938.png) | [Ảnh v2.0 — Aging lọc bucket](assets/sprint_13_inventory/r4/annot-v2-fl05-step08-aging-loc-bucket-id-duy-nhat-desktop.png) |
| Mobile drawer toàn màn + touch target >=40px | [Ảnh v1.2 — mobile kiểm kê](assets/sprint_13_inventory/v2/annot-FL-06-AC-11-s01-danh-sach-kiem-ke-staff-mobile-390x844-20261216T115317.png) | [Ảnh v2.0 — drawer kho mobile](assets/sprint_13_inventory/r4/annot-mob-05-drawer-tao-kho-toan-man-mobile.png) |

Bản cũ (ảnh minh họa UI trước Rework 4) nằm tại `assets/sprint_13_inventory/v2/`; không xóa, không dùng làm hướng dẫn thao tác.

## 5. Giới hạn hiện tại

| Hạng mục | Trạng thái | Ghi chú / đích |
| :--- | :--- | :--- |
| AC P1 `AC-S13-004-15, 21, 22, 23` (reservation UI, notification/KPI, workflow mở rộng, data quality/XLSX/camera/Ionic/offline) | **Not Run khung** | Theo `CONF-S13-004` §4.3; không tính Pass P0 |
| 413 `INV_EXPORT_TOO_LARGE` qua UI | Not Run dạng bước | Backend test thật assert 413 trên PostgreSQL/Redis; QA không seed 20.000 dòng |
| Aging API thiếu `warehouse_id`/`warehouse_code` | Giới hạn đã biết | Các dòng trùng nội dung hoàn toàn phân biệt bằng hậu tố xác định (`-2`, `-3`…) trên trang; đề xuất Architect bổ sung trường kho vòng sau |
| Kỳ `period_month` hiển thị `YYYY-MM-01`; thiếu `unlock_approver_name` | Giới hạn UX/P1 | Fallback không hiện UUID thô; dependency P1/TASK-685 |
| Nút `Xuất CSV` vẫn bật khi khoảng ngày sai | Ghi chú UX | Đã có lỗi inline + API 400 `INV_DATE_RANGE_INVALID`; cải thiện disable nút vòng sau |
| Mobile là emulation web `390×844` trong module shell | Phạm vi kiểm thử | Không phải bản Ionic native riêng; bảng rộng cuộn ngang trong khung |
| `TASK-666` (môi trường Chủ dự án), `BUG-377` (font nút Core 16px), `TASK-685`/`TASK-683` (Core/catalog/IAM) | Ngoài scope Rework 4 | Giữ trạng thái lịch sử; owner Core/shared |
| Reviewer độc lập / nghiệm thu khách hàng | **Pending** | PM không tự ký; guide Self-reviewed; gate `REV-S13-005` Owner-directed |

## 6. Tra cứu ID phần tử

ID lấy từ source `plugins/inventory/web/src/app/` (không bịa): shell `#inventory-shell`; nav tab `#inventory-navbar-tab-<screenKey>` (ví dụ `warehouses`, `skus`, `lots`, `receipts`, `issues`, `transfers`, `stocktakes`, `reports`, `stock-card`, `period-locks`, `policy`, `audit`); mobile menu `#inventory-navbar-btn-mobile-menu`; bảng `<module>-<prefix>-list-table` (`#inventory-warehouse-list-table`, `#inventory-sku-list-table`, `#inventory-stock-list-table`, `#inventory-report-list-table`, `#inventory-audit-list-table`); form/drawer `<module>-<domain>-drawer-panel` (ví dụ `#inventory-warehouse-drawer-panel`, `#inventory-sku-drawer-panel`, `#inventory-issue-drawer-panel`, `#inventory-receipt-drawer-panel`, `#inventory-transfer-drawer-panel`, `#inventory-stocktake-drawer-panel`, `#inventory-period-drawer-panel`); nút `#inventory-<domain>-btn-<action>`; toast `#inventory-toast-{success|error|warning}`; home `#inventory-home` cùng `#inventory-home-section-*`/`#inventory-home-quick-*`. Màn quản trị module dùng prefix `platform-modules-*`/`platform-tenant-modules-*`. Chuẩn đặt tên tại [UI/UX Mục 8](../../.agents/rules/ui_ux_standards.md).

## 7. Checklist tự kiểm tra

| # | Tiêu chí | Đạt | Chưa |
| :-- | :--- | :---: | :---: |
| 1 | Mỗi luồng có tên nghiệp vụ, vai người thực hiện, mục đích, điều kiện trước | [x] | [ ] |
| 2 | Mỗi bước có đúng một câu mô tả (động từ + đối tượng + nơi thao tác) | [x] | [ ] |
| 3 | Mỗi bước có ảnh màn hình thật, không bước chỉ có chữ | [x] | [ ] |
| 4 | Ảnh có khung đỏ đậm đúng vùng thao tác (81 ảnh `r4/`), không frame trống | [x] | [ ] |
| 5 | Ảnh đủ phân giải, caption ghi luồng/bước/mode | [x] | [ ] |
| 6 | Ảnh là luồng end-to-end từ `TR-S13-001` 7.0 (`retest2/`), không chức năng rời rạc | [x] | [ ] |
| 7 | Nhãn khớp i18n vi/en, không raw key, không emoji | [x] | [ ] |
| 8 | Có mục Dual-Mode desktop/mobile (11 ảnh mobile thật) | [x] | [ ] |
| 9 | ID phần tử ghi đúng source (`#id` ổn định), không bịa | [x] | [ ] |
| 10 | Không wall-of-text, không lặp TR, có mục giới hạn/Not Run | [x] | [ ] |
| 11 | Link ảnh tồn tại; `check-docs.mjs` 0 lỗi | [x] | [ ] |
| 12 | Mỗi luồng có vai người thực hiện; có ảnh thật cho cả 4 vai V1–V4 + NEG, không một admin chung cho mọi luồng | [x] | [ ] |
| 13 | Luồng nhập/xuất/chuyển/kiểm kê thấy mã - tên kho (không UUID), đúng nguồn/đích | [x] | [ ] |
| 14 | 0 UUID thô trong văn bản/ảnh; ngày giờ `dd/MM/yyyy HH:mm` (ghi chú `period_month` date-only tại §5) | [x] | [ ] |
| 15 | Có stepper đánh số, bước hiện tại rõ, đồng bộ URL khi có | [x] | [ ] |
| 16 | Thông báo không nằm dưới chân bảng/không chắn footer; có phân loại + tự ẩn | [x] | [ ] |
| 17 | Chọn hàng qua picker danh mục, không nhập tay mã tự do | [x] | [ ] |
| 18 | Có ảnh before/after cùng viewport cho cải tiến giao diện (§4A) | [x] | [ ] |
| 19 | Đối soát `TR-S13-001` 7.0: 20/20 AC P0 Pass, 0 Critical/High mở; P1 Not Run khung ghi rõ | [x] | [ ] |
| 20 | Gate Owner-directed ghi nguồn; khách hàng/reviewer độc lập Pending; không tự ký thay | [x] | [ ] |
