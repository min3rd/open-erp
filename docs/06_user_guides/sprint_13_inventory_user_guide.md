| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi / template | UG-S13-INV-001 / Sprint 13 (`sprint_13_plugin_inventory`) / theo [TEMPLATE](TEMPLATE.md) 1.2 |
| Trạng thái / phiên bản / cập nhật | Draft — đối soát TR **4.7**; reviewer độc lập **Pending** / **1.2** / 2026-12-16 |
| Lịch sử | 1.0 (57 ảnh TR 4.4, UI cũ) → 1.1 (thêm 11 ảnh cải tiến TR 4.5, ma trận vai chỉ là chữ) → **1.2** (thay toàn bộ ảnh §3 bằng ảnh chụp lại trên UI mới, có bằng chứng ba vai thật). Bản cũ không xóa, ghi tại đây |
| Owner / reviewer | `sdlc-pm` / **Self-reviewed** (không giả lập review độc lập, không ký thay khách hàng) |
| Đầu vào | [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) **4.7** (§10 scope delta, §11 full-flow, §11.9 Aging fix) · [CONF-S13-002](../sprints/sprint_13_plugin_inventory/04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 1.0 · [DES-UI-S13-001](../sprints/sprint_13_plugin_inventory/06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.6 §14 |
| Đọc trước / đọc tiếp | [TEMPLATE.md](TEMPLATE.md) · [Sprint 13 reading guide](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) §9/§9.1 |

# Hướng dẫn sử dụng Plugin Quản lý Kho (`plugins/inventory`) — Sprint 13

Hướng dẫn gồm 10 luồng nghiệp vụ chạy lại **toàn bộ trên UI đã sửa** (ngữ cảnh kho, stepper, toast góc trên, SKU picker), với ảnh thật có khung đỏ đúng vùng thao tác. Mỗi luồng ghi rõ **vai người thực hiện** và ảnh chụp bằng user có quyền thật của vai đó (topbar hiển thị role/email). Không dùng ảnh UI cũ làm hướng dẫn; ảnh before chỉ dùng để đối chiếu tại mục 4A.

## 1. Thông tin cơ bản

| Trường | Giá trị |
| :--- | :--- |
| Phiên bản | Guide 1.2 / 2026-12-16; verdict sản phẩm lấy từ TR 4.7 (QA xác nhận, PM/khách hàng chưa ký) |
| Đối tượng / vai trò | Quản trị kho (`TENANT_ADMIN`), Thủ kho (`INV_WAREHOUSE_STAFF`), Checker (`INV_CHECKER`), Kế toán (`INV_ACCOUNTANT`) — chi tiết [§2.1](#21-vai-người-thực-hiện-bằng-chứng-thật) |
| Prerequisite | Đăng nhập tenant có plugin `inventory` ACTIVE; route `/settings/apps/inventory/apps/inventory/<màn>`; permission `inventory:*` đúng vai |
| Tenant / CSDL | Ảnh lấy từ tenant QA `42b58388-17a7-4258-8f57-e36d98477c09`, PostgreSQL thật `openerp_qa_s13`, Redis thật; không H2/mock. Dùng thực tế thay tenant/domain của đơn vị bạn |
| Tài khoản mẫu | `qa-s13-inventory@example.com` (Quản trị kho), `qa-s13-warehouse@example.com` (Thủ kho), `qa-s13-checker-role@example.com` (Checker), `qa-s13-accountant@example.com` (Kế toán). **Không** ghi mật khẩu/token |
| Nền tảng | Desktop `1440×1000` (`>= 1280px`) là luồng chính; Mobile emulation `390×844` ở mục 4 |
| Nguồn ảnh | Một TR canonical: `08_testing/evidence/full-flow-ui-v2-2026-12-16/` (54 ảnh after) + `aging-fix-2026-12-16/` (16 ảnh sau sửa lỗi ID) + `scope-delta-2026-12-16/` (đối chiếu before/after). Guide copy bản có chú thích đỏ vào `assets/sprint_13_inventory/v2/`; bản gốc không đổi |

## 2. Danh sách luồng nghiệp vụ

| STT | Luồng nghiệp vụ | Vai thực hiện | Bằng chứng TR 4.7 | Mục |
| :-- | :--- | :--- | :--- | :--- |
| 1 | Tạo kho và hàng hóa lưu kho | Quản trị kho | AC-03/18/19 Pass | [3.1](#31-luồng-1--tạo-kho-và-hàng-hóa-lưu-kho) |
| 2 | Theo dõi tồn kho năm chỉ số | Thủ kho | AC-04/18 Pass | [3.2](#32-luồng-2--theo-dõi-tồn-kho-năm-chỉ-số) |
| 3 | Nhập kho thực nhận một phần | Thủ kho | AC-05/24/26 Pass | [3.3](#33-luồng-3--nhập-kho-thực-nhận-một-phần) |
| 4 | Xuất kho FEFO/FIFO và ghi sổ | Thủ kho | AC-08 Pass | [3.4](#34-luồng-4--xuất-kho-fefofifo-và-ghi-sổ) |
| 5 | Chuyển kho hai bước | Thủ kho | AC-10/24 Pass | [3.5](#35-luồng-5--chuyển-kho-hai-bước) |
| 6 | Kiểm kê mù: Thủ kho đếm, Checker duyệt | Thủ kho + Checker (SoD) | AC-11/21/25 Pass | [3.6](#36-luồng-6--kiểm-kê-mù-thủ-kho-đếm-checker-duyệt) |
| 7 | Khóa kỳ: Quản trị kho tạo, Checker mở | Quản trị kho + Checker | AC-13/21 Pass | [3.7](#37-luồng-7--khóa-kỳ-quản-trị-kho-tạo-checker-mở) |
| 8 | Tra cứu thẻ kho | Kế toán | AC-15 Pass | [3.8](#38-tra-cứu-thẻ-kho) |
| 9 | Báo cáo XNT/Aging, 70 dòng 70 ID | Kế toán | AC-14/15/18 Pass (sau BUG-383) | [3.9](#39-báo-cáo-xntaging-70-dòng-70-id) |
| 10 | Lịch sử duyệt và truy vết | Kế toán | AC-21 Pass | [3.10](#310-lịch-sử-duyệt-và-truy-vết) |

## 2.1. Vai người thực hiện (bằng chứng thật)

Ba role tenant-scoped được tạo qua IAM REST API có tài liệu (`POST /iam/roles`, `PUT /roles/{id}/permissions`, `POST /roles/{id}/users`) và fixture user QA; **không** SQL nghiêng quyền, không wildcard, không JWT giả (script `scripts/qa/inventory-iam-roles-seed.mjs`, 49 Pass/0 Fail).

| Vai / user QA | Permission `inventory:*` | Bằng chứng | SoD được kiểm chứng |
| :--- | :--- | :--- | :--- |
| Quản trị kho — `qa-s13-inventory@example.com` | `TENANT_ADMIN` (đầy đủ) | Ảnh luồng 1, 7 (tạo kỳ) | — |
| Thủ kho — `qa-s13-warehouse@example.com` | 9: warehouse:read, sku:read, stock:read/write, voucher:read/manage/post, stocktake:manage, reservation:manage | Ảnh luồng 2–6; topbar `INV_WAREHOUSE_STAFF` | Tạo phiếu 201; approve/mở kỳ **403** |
| Checker — `qa-s13-checker-role@example.com` | 7: warehouse:read, voucher:read/approve, stocktake:manage, period:manage, audit:read, stock:read | Ảnh luồng 6 (duyệt), 7 (mở kỳ); topbar `INV_CHECKER` | Tạo phiếu **403**; duyệt phiên do người khác tạo 200 |
| Kế toán — `qa-s13-accountant@example.com` | 6: warehouse:read, stock:read, voucher:read, cost:view, audit:read, period:manage | Ảnh luồng 8–10; topbar `INV_ACCOUNTANT` | Tạo phiếu **403**; thấy `unit_cost`, Thủ kho không thấy |

AC-25 đã chuyển **Blocked (4.5) → Pass (4.6/4.7)**. Không ảnh nào chụp bằng admin để giả vai khác.

## 3. Chi tiết từng luồng (UI mới, Desktop 1440×1000)

### 3.1. Luồng 1 — Tạo kho và hàng hóa lưu kho
Vai: Quản trị kho. Điều kiện: có quyền `warehouse:manage`/`sku:manage`.

1. **Mở Danh mục kho từ thanh tab của plugin.**
   ![Luồng 1 bước 1 — mở Danh mục kho](assets/sprint_13_inventory/v2/annot-FL-01-AC-03-s01-mo-danh-muc-kho-admin-desktop-1440x1000-20261216T115209.png)
   *Kết quả:* bảng kho hiện dữ liệu, badge tiếng Việt có dấu. ID: `#inventory-navbar-tab-warehouses`.
2. **Lọc, sắp xếp và tùy biến cột trên bảng kho.**
   ![Luồng 1 bước 2 — lọc/sort/cột](assets/sprint_13_inventory/v2/annot-FL-01-AC-18-s02-loc-sort-columns-admin-desktop-1440x1000-20261216T115210.png)
   *Kết quả:* filter/sort/ẩn-hiện cột đồng bộ URL. ID: `#inventory-warehouse-columns-btn`.
3. **Mở drawer chi tiết kho và giữ trạng thái sau F5.**
   ![Luồng 1 bước 3 — drawer chi tiết + F5](assets/sprint_13_inventory/v2/annot-FL-01-AC-19-s03-drawer-chi-tiet-f5-admin-desktop-1440x1000-20261216T115213.png)
   *Kết quả:* drawer khôi phục đúng sau reload, không dùng Modal. ID: `#inventory-warehouse-detail-form`.
4. **Mở Hàng hóa lưu kho để tra cứu SKU.**
   ![Luồng 1 bước 4 — danh mục SKU](assets/sprint_13_inventory/v2/annot-FL-01-AC-03-s04-danh-muc-sku-admin-desktop-1440x1000-20261216T115215.png)
   *Kết quả:* bảng SKU hiện mã/tên, UoM, chế độ truy xuất đã dịch. ID: `#inventory-navbar-tab-skus`.

### 3.2. Luồng 2 — Theo dõi tồn kho năm chỉ số
Vai: Thủ kho. Điều kiện: có receipt POSTED.

5. **Mở Tồn kho và đối chiếu năm thẻ chỉ số.**
   ![Luồng 2 bước 1 — tồn năm chỉ số](assets/sprint_13_inventory/v2/annot-FL-02-AC-04-s01-bang-ton-5-chi-so-staff-desktop-1440x1000-20261216T115225.png)
   *Kết quả:* Tồn thực tế/Đang giữ/Khả dụng/Đang đi đường/Chờ về có số thật; ngày `dd/MM/yyyy HH:mm`. ID: `#inventory-stock-stats`.
6. **Đổi tab/lọc tồn theo mã SKU.**
   ![Luồng 2 bước 2 — tab và lọc q](assets/sprint_13_inventory/v2/annot-FL-02-AC-18-s02-tab-loc-q-staff-desktop-1440x1000-20261216T115226.png)
   *Kết quả:* URL giữ tab/filter, F5/Back không mất. ID: `#inventory-stock-filter-q`.

### 3.3. Luồng 3 — Nhập kho thực nhận một phần
Vai: Thủ kho. Điều kiện: phiếu ở trạng thái sẵn sàng nhận.

7. **Mở Phiếu nhập kho với thanh ngữ cảnh kho.**
   ![Luồng 3 bước 1 — danh sách phiếu nhập](assets/sprint_13_inventory/v2/annot-FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-desktop-1440x1000-20261216T115232.png)
   *Kết quả:* kho hiện `mã - tên`, dòng bảng thuộc đúng kho; topbar `INV_WAREHOUSE_STAFF`. ID: `#inventory-receipt-warehouse-context`.
8. **Mở drawer phiếu nhập để xem dòng hàng và stepper 1-2-3.**
   ![Luồng 3 bước 2 — drawer nhập + stepper](assets/sprint_13_inventory/v2/annot-FL-03-AC-26-s02-mo-drawer-nhap-staff-desktop-1440x1000-20261216T115233.png)
   *Kết quả:* header có số phiếu + tên kho, không UUID; SKU chọn từ danh mục. ID: `#inventory-receipt-stepper`.
9. **Ghi nhận số thực nhận và bấm Lưu.**
   ![Luồng 3 bước 3 — ghi nhận thực nhận](assets/sprint_13_inventory/v2/annot-FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-desktop-1440x1000-20261216T115236.png)
   *Kết quả:* toast "Lưu thành công" ở góc trên phải, phiếu cập nhật trạng thái. ID: `#inventory-receipt-btn-receive`, `#inventory-toast-success`.

### 3.4. Luồng 4 — Xuất kho FEFO/FIFO và ghi sổ
Vai: Thủ kho. Điều kiện: có tồn khả dụng.

10. **Mở Phiếu xuất kho từ thanh tab.**
    ![Luồng 4 bước 1 — danh sách phiếu xuất](assets/sprint_13_inventory/v2/annot-FL-04-AC-08-s01-danh-sach-phieu-xuat-staff-desktop-1440x1000-20261216T115243.png)
    *Kết quả:* bảng phiếu xuất theo kho ngữ cảnh. ID: `#inventory-navbar-tab-issues`.
11. **Mở drawer phiếu xuất và chọn chiến lược FEFO/FIFO.**
    ![Luồng 4 bước 2 — drawer xuất + chiến lược](assets/sprint_13_inventory/v2/annot-FL-04-AC-08-s02-mo-drawer-xuat-staff-desktop-1440x1000-20261216T115244.png)
    *Kết quả:* nhãn chiến lược tiếng Việt, `?strategy=` giữ sau F5. ID: `#inventory-issue-filter-strategy`.
12. **Nhặt hàng và ghi sổ phiếu xuất.**
    ![Luồng 4 bước 3 — pick hàng](assets/sprint_13_inventory/v2/annot-FL-04-AC-08-s03-pick-hang-staff-desktop-1440x1000-20261216T115248.png)
    *Kết quả:* `actual_qty` được điền, tồn kho giảm đúng số xuất. ID: `#inventory-issue-btn-pick`.

### 3.5. Luồng 5 — Chuyển kho hai bước
Vai: Thủ kho. Điều kiện: phiếu chuyển TWO_STEP.

13. **Mở Chuyển kho, xác nhận kho đi/kho đến khác nhau.**
    ![Luồng 5 bước 1 — danh sách chuyển kho](assets/sprint_13_inventory/v2/annot-FL-05-AC-24-s01-danh-sach-chuyen-kho-staff-desktop-1440x1000-20261216T115256.png)
    *Kết quả:* band from/to là `mã - tên kho` riêng biệt. ID: `#inventory-transfer-warehouse-context-to`.
14. **Mở drawer chuyển kho và bấm Xuất chuyển.**
    ![Luồng 5 bước 2 — drawer chuyển kho](assets/sprint_13_inventory/v2/annot-FL-05-AC-10-s02-mo-drawer-chuyen-staff-desktop-1440x1000-20261216T115257.png)
    *Kết quả:* hai nút Xuất chuyển/Nhận hàng nằm đúng bước trên stepper. ID: `#inventory-transfer-btn-dispatch`.
15. **Nhận hàng tại kho đích.**
    ![Luồng 5 bước 3 — dispatch/receive](assets/sprint_13_inventory/v2/annot-FL-05-AC-10-s03-dispatch-staff-desktop-1440x1000-20261216T115300.png)
    *Kết quả:* toast góc trên phải, phiếu "Đã ghi sổ", `In-Transit` về 0. ID: `#inventory-transfer-btn-receive`, `#inventory-toast-success`.

### 3.6. Luồng 6 — Kiểm kê mù: Thủ kho đếm, Checker duyệt
Vai: Thủ kho đếm; **Checker duyệt** (khác người tạo).

16. **Thủ kho mở danh sách Kiểm kê.**
    ![Luồng 6 bước 1 — danh sách kiểm kê](assets/sprint_13_inventory/v2/annot-FL-06-AC-11-s01-danh-sach-kiem-ke-staff-desktop-1440x1000-20261216T115309.png)
    *Kết quả:* trạng thái phiên và cột đếm mù rõ ràng. ID: `#inventory-navbar-tab-stocktakes`.
17. **Thủ kho rà soát số đếm trước khi trình duyệt.**
    ![Luồng 6 bước 2 — rà soát phiên](assets/sprint_13_inventory/v2/annot-FL-06-AC-11-s02-review-kiem-ke-staff-desktop-1440x1000-20261216T115310.png)
    *Kết quả:* các ô `SL đếm được` có giá trị, số hệ thống vẫn ẩn khi blind. ID: `#inventory-stocktake-btn-review`.
18. **Checker đăng nhập riêng và duyệt phiên do người khác tạo.**
    ![Luồng 6 bước 3 — Checker duyệt (SoD)](assets/sprint_13_inventory/v2/annot-FL-06-AC-21-s03-approve-checker-checker-desktop-1440x1000-20261216T115315.png)
    *Kết quả:* topbar `INV_CHECKER`; duyệt 200, tự duyệt bị 403 `SOD_VIOLATION`. ID: `#inventory-stocktake-btn-approve`.

### 3.7. Luồng 7 — Khóa kỳ: Quản trị kho tạo, Checker mở
Vai: Quản trị kho tạo kỳ; Checker mở kỳ.

19. **Quản trị kho mở danh sách Khóa kỳ kho.**
    ![Luồng 7 bước 1 — danh sách kỳ](assets/sprint_13_inventory/v2/annot-FL-07-AC-13-s01-danh-sach-ky-admin-desktop-1440x1000-20261216T115326.png)
    *Kết quả:* kỳ có badge trạng thái và ngày `dd/MM/yyyy HH:mm`. ID: `#inventory-navbar-tab-period-locks`.
20. **Checker mở kỳ do người khác tạo.**
    ![Luồng 7 bước 2 — Checker mở kỳ](assets/sprint_13_inventory/v2/annot-FL-07-AC-21-s02-unlock-checker-checker-desktop-1440x1000-20261216T115331.png)
    *Kết quả:* topbar `INV_CHECKER`, toast góc trên phải, kỳ chuyển "Đã mở khóa". ID: `#inventory-period-btn-unlock`.

### 3.8. Tra cứu thẻ kho
Vai: Kế toán.

21. **Kế toán mở Xem thẻ kho.**
    ![Luồng 8 bước 1 — thẻ kho](assets/sprint_13_inventory/v2/annot-FL-08-AC-15-s01-the-kho-accountant-desktop-1440x1000-20261216T115341.png)
    *Kết quả:* topbar `INV_ACCOUNTANT`; dòng biến động có số trước/sau. ID: `#inventory-navbar-tab-stock-card`.
22. **Lọc thẻ kho theo khoảng thời gian.**
    ![Luồng 8 bước 2 — lọc thẻ kho](assets/sprint_13_inventory/v2/annot-FL-08-AC-15-s02-loc-the-kho-accountant-desktop-1440x1000-20261216T115341.png)
    *Kết quả:* bảng chỉ còn dòng trong khoảng; lọc/sort giữ trên URL. ID: `#inventory-stock-card-filter-from`.

### 3.9. Báo cáo XNT/Aging, 70 dòng 70 ID
Vai: Kế toán (có `inventory:cost:view`).

23. **Mở Báo cáo xuất nhập tồn.**
    ![Luồng 9 bước 1 — báo cáo XNT](assets/sprint_13_inventory/v2/annot-FL-09-AC-14-s01-bao-cao-xnt-accountant-desktop-1440x1000-20261216T115347.png)
    *Kết quả:* Đầu kỳ + Nhập − Xuất = Cuối kỳ, cột giá vốn hiển thị đúng quyền. ID: `#inventory-navbar-tab-reports`.
24. **Đổi báo cáo sang Aging.**
    ![Luồng 9 bước 2 — đổi Aging](assets/sprint_13_inventory/v2/annot-FL-09-AC-15-s02-doi-report-aging-accountant-desktop-1440x1000-20261216T115349.png)
    *Kết quả:* bảng chuyển cột Lô/Nhóm hạn dùng. ID: `#inventory-report-filter-report`.
25. **Kiểm tra 70 dòng Aging có 70 `#id` riêng (sau BUG-383).**
    ![Luồng 9 bước 3 — Aging 70 dòng/70 ID](assets/sprint_13_inventory/v2/annot-FL-09-AC-18-aging-size200-desktop-1440x1000-20261216T122938.png)
    *Kết quả:* `uniqueRowIds = rowCount = 70`, 0 ID trùng; khóa `<sku>-<lot>-<bucket>`. ID: `#inventory-report-list-table`.

### 3.10. Lịch sử duyệt và truy vết
Vai: Kế toán (có `inventory:audit:read`).

26. **Mở drawer Lịch sử & truy vết, tab Lịch sử duyệt.**
    ![Luồng 10 bước 1 — lịch sử duyệt](assets/sprint_13_inventory/v2/annot-FL-10-AC-21-s01-mo-audit-accountant-desktop-1440x1000-20261216T115357.png)
    *Kết quả:* timeline có tên actor (không UUID) và ngày `dd/MM/yyyy HH:mm`. ID: `#inventory-audit-drawer-panel`.
27. **Chuyển sang tab Chuỗi truy vết.**
    ![Luồng 10 bước 2 — chuỗi truy vết](assets/sprint_13_inventory/v2/annot-FL-10-AC-21-s02-tab-lineage-accountant-desktop-1440x1000-20261216T115358.png)
    *Kết quả:* chuỗi VOUCHER → LEDGER hiển thị đầy đủ. ID: `#inventory-audit-tab-lineage`.

## 4. Hướng dẫn Dual-Mode (Mobile 390×844)

Các ảnh dưới chụp end-to-end trên UI mới, user thật tương ứng; topbar/role hiển thị để đối chiếu. Desktop dùng ảnh mục 3.

1. **Quản trị kho mở Danh mục kho trên mobile.**
   ![Mobile — mở kho (Quản trị kho)](assets/sprint_13_inventory/v2/annot-FL-01-AC-03-s01-mo-danh-muc-kho-admin-mobile-390x844-20261216T115217.png)
   *Kết quả:* tab vu tới cuối, badge một dòng, `overflow=0`, hitbox >=40px. ID: `#inventory-navbar-tab-warehouses`.
2. **Thủ kho mở Phiếu nhập, đọc ngữ cảnh kho.**
   ![Mobile — phiếu nhập (Thủ kho)](assets/sprint_13_inventory/v2/annot-FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-mobile-390x844-20261216T115238.png)
   *Kết quả:* topbar `INV_WAREHOUSE_STAFF`, thanh kho hiện `mã - tên`. ID: `#inventory-receipt-warehouse-context`.
3. **Thủ kho mở danh sách Kiểm kê trên mobile.**
   ![Mobile — kiểm kê (Thủ kho)](assets/sprint_13_inventory/v2/annot-FL-06-AC-11-s01-danh-sach-kiem-ke-staff-mobile-390x844-20261216T115317.png)
   *Kết quả:* vùng cuộn bảng có nghĩa, row-menu bấm được. ID: `#inventory-navbar-tab-stocktakes`.
4. **Kế toán mở Lịch sử & truy vết trên mobile.**
   ![Mobile — audit (Kế toán)](assets/sprint_13_inventory/v2/annot-FL-10-AC-21-s01-mo-audit-accountant-mobile-390x844-20261216T115402.png)
   *Kết quả:* drawer timeline đọc được, nút đóng >=40px, không emoji. ID: `#inventory-audit-drawer-panel`.

## 4A. Đối chiếu trước / sau (không dùng làm luồng hướng dẫn)

| Cải tiến | Trước (UI cũ, TR 4.4) | Sau (UI mới, TR 4.5/4.7) |
| :--- | :--- | :--- |
| Ngữ cảnh kho | UUID/không có tên kho | [Ảnh sau — thanh kho](assets/sprint_13_inventory/delta/annot-AC-24-AC24-s02-moi-dong-thuoc-kho-desktop-1440x1000-20261216T110432.png) |
| Stepper | Nút dồn một cụm | [Ảnh sau — stepper 1-2-3](assets/sprint_13_inventory/delta/annot-AC-26c-AC26-s03-stepper-url-f5-desktop-1440x1000-20261216T110506.png) |
| Toast | Dưới chân bảng | [Ảnh sau — góc trên phải](assets/sprint_13_inventory/delta/annot-AC-27-AC27-s01-toast-goc-tren-phai-desktop-1440x1000-20261216T110522.png) |
| SKU picker | Nhập tay mã | [Ảnh sau — autocomplete](assets/sprint_13_inventory/delta/annot-AC-28-AC28-s01-goi-y-theo-ma-ten-desktop-1440x1000-20261216T110545.png) |
| Aging ID | 70 dòng/4 ID | [Ảnh trong mục 3.9 bước 25](assets/sprint_13_inventory/v2/annot-FL-09-AC-18-aging-size200-desktop-1440x1000-20261216T122938.png) |

Ảnh before/after đầy đủ nằm trong TR 4.5/4.7; không ảnh chức năng rời rạc.

## 5. Giới hạn hiện tại

| Hạng mục | Trạng thái | Ghi chú / đích |
| :--- | :--- | :--- |
| `TASK-666` xác nhận môi trường Chủ dự án | **Blocked/High** | Inventory chỉ ACTIVE ở DB QA; PM/người dùng xác nhận. Chưa đóng Sprint |
| `BUG-377` font nút Core "Thu gọn menu" 16px | Medium Deferred | Phần plugin-owned đạt; owner Core/shared C1 |
| Grouping dữ liệu theo `view=by-lot/by-serial`, export file nhị phân UI, cột Giá vốn UI cấu hình, reservation UI | Not Run / To Do | Backlog PM/QA |
| AC-16 notification, AC-17 workflow callback, AC-22 form động, AC-23 in/email | P1 — Not Run | Chờ plugin phối hợp |
| Reviewer độc lập / nghiệm thu khách hàng | **Pending** | PM không tự ký; guide Self-reviewed |

Không có AC-24..28 hay BUG-383 nào được trình bày như chưa làm; mọi Pass/Verified lấy từ TR 4.7.

## 6. Tra cứu ID phần tử

ID lấy từ `plugins/inventory/web/src/app/` (không bịa): root `#inventory-root`; tab `#inventory-navbar-tab-<screen>`; màn `#inventory-<prefix>-list-table` với prefix `warehouse|sku|stock|receipt|issue|transfer|stocktake|stock-card|report|period`; lọc `#inventory-<prefix>-filter-<key>`; stepper `#inventory-<prefix>-stepper`/`-step-<n>`; ngữ cảnh kho `#inventory-<prefix>-warehouse-context` / `-warehouse-picker`; SKU picker `#inventory-<prefix>-sku-picker-<lineId>`; toast `#inventory-toast-{success|error|warning}`; audit `#inventory-audit-drawer-panel`. Chuẩn đặt tên tại [UI/UX Mục 8](../../.agents/rules/ui_ux_standards.md).

## 7. Checklist tự kiểm tra

| # | Tiêu chí | Đạt | Chưa |
| :-- | :--- | :---: | :---: |
| 1 | 10 luồng, 27 bước desktop + 4 bước mobile, mỗi bước một câu + ảnh thật | [x] | [ ] |
| 2 | Ảnh §3 là UI mới (ngữ cảnh kho, stepper, toast góc trên, SKU picker) — không còn ảnh baseline TR 4.4 | [x] | [ ] |
| 3 | Ảnh có khung đỏ đúng vùng, không UUID thô, ngày `dd/MM/yyyy HH:mm`, 0 emoji/raw key | [x] | [ ] |
| 4 | Mỗi luồng có "vai người thực hiện"; có ảnh thật cho cả bốn vai (topbar role/user thật) | [x] | [ ] |
| 5 | SoD có bằng chứng: Checker duyệt/mở kỳ, Thủ kho tạo, Kế toán chỉ đọc/cột giá vốn | [x] | [ ] |
| 6 | Aging 70 dòng/70 ID (BUG-383 Verified/Done, TR 4.7) | [x] | [ ] |
| 7 | Dual-mode 1440×1000 + 390×844, 0 console.error/overflow (TR 4.7) | [x] | [ ] |
| 8 | Chạy `check-docs.mjs` 0 lỗi; không sửa TR/evidence/code; không commit/push | [x] | [ ] |
| 9 | Gate độc lập/khách hàng vẫn Pending; `TASK-666` High mở → chưa đóng Sprint | [x] | [ ] |
