# Hướng Dẫn Sử Dụng: Plugin Quản Lý Kho (`plugins/inventory`) — Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi | DEV-GUIDE-INV-USER / Sprint 13 (`sprint_13_plugin_inventory`) |
| Trạng thái / phiên bản / cập nhật | Ban hành kèm nghiệm thu Dual-Mode (`TR-S13-001` 2.1) / 0.2 / 2026-12-15 |
| Owner / reviewer | `sdlc-pm` / Reviewer độc lập `Pending` |
| Đầu vào | `CONF-S13-001` 1.0 (APPROVED) · `DES-UI-S13-001` 0.1 · `TR-S13-001` 1.1 (Partial) |
| Nền tảng | Web Desktop (`>= 1280px`) là luồng chính; Mobile Ionic đang là hạng mục To Do (xem §5) |
| Đối tượng | Quản trị kho, Thủ kho, Kế toán kho (có `INVENTORY_VIEW_COST`) |

---

## 1. Tổng quan

Plugin Quản lý Kho cho phép thiết lập kho/vị trí lưu trữ, hàng hóa và dữ liệu tồn kho theo năm chỉ số, rồi vận hành các luồng nhập kho, giữ hàng, xuất kho, chuyển kho, kiểm kê, đảo chứng từ và khóa kỳ. Mọi thao tác ghi sổ đều tạo một dòng bất biến trong Sổ cái Tồn kho; giao diện bảng dữ liệu dùng chung của nền tảng với bộ lọc, sắp xếp, tùy biến cột và Context Menu chuột phải.

1. Đăng nhập theo tenant, mở `/apps/inventory`.
2. Cấu hình Kho, cây `Zone -> Rack -> Bin` và SKU/đơn vị tính.
3. Theo dõi tồn tại màn hình Tồn kho và thực hiện nghiệp vụ phát sinh.
4. Mở chi tiết chứng từ quaDrawer (`?drawer=...`), không qua popup Modal.

---

## 2. Thao tác theo luồng nghiệp vụ

### 2.1. Tạo Kho và cây vị trí

- Vào `/apps/inventory/warehouses`, bấm nút tạo kho, nhập mã kho, chọn loại `PHYSICAL` hoặc `QUARANTINE`, gắn chi nhánh.
- Bật/tắt chế độ Bin theo từng kho. Khi bật, cây `Zone -> Rack -> Bin` hiển thị tại `inventory-warehouse-tree-panel`; Bin có thể khóa tạm bằng nút đóng băng.
- Mọi thao tác bị giới hạn trong phạm vi kho/chi nhánh được cấp cho người dùng; cố tình truyền `tenantId` từ client không làm thay đổi phạm vi dữ liệu.

### 2.2. SKU, đơn vị tính và chính sách truy xuất

- Vào `/apps/inventory/skus`, tạo SKU với đơn vị tính gốc và tối thiểu một đơn vị quy đổi (ví dụ `1 Thùng = 24 Cái`). Sổ cái luôn ghi theo đơn vị gốc.
- Chọn chế độ truy xuất: `NONE` (số lượng), `LOT_EXPIRY` (lô + hạn sử dụng, gợi ý FEFO), `SERIAL` (số sê-ri từng chiếc). Chế độ không đổi được khi SKU còn tồn.

### 2.3. Xem tồn kho năm chỉ số

- Vào `/apps/inventory/stock`; bảng cố định Header/Footer, chỉ phần dữ liệu cuộn, với các cột `On-Hand`, `Reserved`, `Available`, `In-Transit`, `Incoming`.
- Bộ lọc, sắp xếp, ẩn/hiện cột, đổi thứ tự cột, số hàng/trang được lưu trên URL: F5 hoặc Back/Forward giữ nguyên trạng thái.
- Chuột phải vào dòng để mở Context Menu: xem thẻ kho, tạo phiếu xuất, khóa lô, in tem nhãn. Trên thiết bị cảm ứng dùng Action Sheet với nút `>= 40px`.
- Người dùng không có quyền `INVENTORY_VIEW_COST` không thấy cột Giá vốn/Thành tiền.

### 2.4. Nhập kho, QC và nhập thiếu

- Vào `/apps/inventory/receipts`, lập phiếu nhập theo nguồn: mua hàng, trả lại, đầu kỳ, khác.
- Khi kho bật yêu cầu QC, hàng nhập nằm khu cách ly: tồn vật lý tăng nhưng `Available = 0` cho tới khi ghi nhận kết quả QC `Pass`.
- Nếu số thực nhận thiếu so với số kỳ vọng, ghi nhận số thực và tạo phiếu nhập bù (`Backorder`) cho phần còn lại.

### 2.5. Giữ hàng và xuất kho

- Giữ hàng tạo một lệnh giữ có tham chiếu chứng từ nguồn; số lượng khả dụng giảm tương ứng. Hủy/giảm lệnh giữ trả lại số lượng khả dụng.
- Xuất kho theo chiến lược `FEFO` (lô cận hạn nhất còn hạn), `FIFO` hoặc đích danh Serial. Lô hết hạn/bị khóa và Serial đang ở kho khác bị từ chối.
- Mặc định chặn xuất âm tồn; nếu quản trị kho bật cho phép xuất âm có kiểm soát, mỗi trường hợp phải có người duyệt khác người tạo.

### 2.6. Chuyển kho, kiểm kê, đảo phiếu và khóa kỳ

- Chuyển cùng kho (`Bin-to-Bin`) cập nhật tức thì. Chuyển khác kho đi qua trạng thái `In-Transit`: bước một giảm tồn kho gửi và tăng tồn đang đi đường bên nhận; bước hai nhận đủ hoặc ghi nhận chênh lệch để đưa `In-Transit` về 0.
- Kiểm kê chụp số tồn hệ thống tại thời điểm bắt đầu. Khi bật `Blind Count`, màn hình đếm không hiển thị số hệ thống và chênh lệch; sau khi duyệt, hệ thống tự tạo phiếu thừa/thiếu để cân bằng.
- Chứng từ đã ghi sổ không sửa/xóa được; muốn hủy phải lập chứng từ đảo ngược dấu. Sau khi đóng kỳ đến ngày `T`, mọi ghi sổ hoặc đảo phiếu có ngày `<= T` bị từ chối.

### 2.7. Thẻ kho, báo cáo XNT và truy vết

- Thẻ kho liệt kê từng dòng: tồn trước, biến động, tồn sau. Báo cáo Xuất - Nhập - Tồn tuân công thức `Đầu kỳ + Nhập - Xuất = Cuối kỳ`.
- Drawer `Audit & Lineage` (`?drawer=audit&auditTab=approval|diff|lineage`) hiển thị lịch sử duyệt, thay đổi trước/sau của chính sách kho và chuỗi truy vết của sổ cái.

---

## 3. Cách mở chi tiết (Route-Driven State)

Tất cả tab, bộ lọc, phân trang và drawer đều nằm trên URL. Ví dụ:

- `/apps/inventory/stock?warehouseId=<id>&view=by-lot&sort=availableQty,asc&drawer=stock-card&skuId=<id>`
- `/apps/inventory/stocktakes?stocktakeId=<id>&blind=true&tab=lines`
- `/apps/inventory/receipts?status=POSTED&drawer=receipt&id=<id>`

Không dùng popup Modal để lập hoặc sửa chứng từ; dùng Split-View hoặc drawer xếp chồng.

---

## 4. Ảnh nghiệm thu Dual-Mode

> Blocker môi trường ban đầu (`FlywayValidateException` trên CSDL dùng chung `openerp_dev`) đã được xử lý bằng CSDL QA riêng `openerp_qa_s13` và runtime in-process có plugin inventory. Ảnh nghiệm thu hiện hành lấy từ **một TR canonical duy nhất `TR-S13-001`** (bản hiện hành trong `08_testing/`), chụp bằng Playwright trên backend/API thật, không mock. Các ảnh `acceptance-*-inventory.png` cũ (có raw key `{count}`/`inventory.section.title`) chỉ còn là lịch sử, không dùng làm hướng dẫn.

![Nghiệm thu Desktop — Tồn kho](../sprints/sprint_13_plugin_inventory/08_testing/evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-desktop.png)

*Hình 1: Desktop `1440x1000` — breadcrumb "Quản lý kho", tiêu đề/subtitle, 5 thẻ chỉ số Tồn kho, bảng vùng cuộn riêng với Header dính, footer dính đáy, badge một dòng, nhãn tiếng Việt có dấu.*

![Nghiệm thu Mobile — Danh mục kho](../sprints/sprint_13_plugin_inventory/08_testing/evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-mobile.png)

*Hình 2: emulation Mobile `390x844` — danh mục kho có tab vu tới cuối, action có nhãn, badge một dòng, `overflow=0`, điều khiển plugin-owned hitbox `>= 40px`.*

Bằng chứng blocker lịch sử vẫn giữ trong `08_testing/evidence/env-blocker-*.png`; ảnh chẩn đoán/đối chứng trong `08_testing/evidence/diagnosis-2026-12-16/` và `rework2-2026-12-16/`. Giới hạn carry-over (Core host chrome C1, P1) xem mục 5 và `09_review/03_REV-S13-003_inventory_rework2_gate.md`.

---

## 5. Giới hạn hiện tại

| Hạng mục | Trạng thái | Ghi chú |
| :--- | :--- | :--- |
| Mobile Ionic (`inventory-m-*`) | To Do | Chưa có luồng quét mã/đếm mù trên thiết bị |
| `AC-16` thông báo tồn thấp/cận hạn/quá hạn chuyển kho | P1 — Not Run | Inventory mới phát sự kiện outbox |
| `AC-17` duyệt phiếu qua `plugins/workflow` | P1 — Not Run | Chờ callback workflow |
| `AC-22` biểu mẫu động `plugins/form` | P1 — Not Run | Chờ contract read-view ổn định |
| `AC-23` in phiếu/tem qua `plugins/document-template` | P1 — Not Run | Chờ slot drawer của Sprint 16 |
| Export CSV/XLSX, cột Giá vốn, bảng reservation riêng, Dispatch/Receive chuyển kho trên UI | To Do | Xem `TASK-660`, `TASK-661` |

---

## 6. Xử lý sự cố

| Triệu chứng | Nguyên nhân | Cách xử lý |
| :--- | :--- | :--- |
| `ERR_INSUFFICIENT_AVAILABLE_STOCK` | Tồn khả dụng không đủ hoặc đang bị lệnh giữ khác chiếm | Giảm số lượng, hủy lệnh giữ liên quan hoặc nhập thêm hàng |
| `ERR_PERIOD_CLOSED` | Ngày ghi sổ nằm trong kỳ đã khóa | Chọn ngày thuộc kỳ đang mở; mở lại kỳ cần người duyệt khác |
| `SOD_VIOLATION` | Người tạo tự duyệt chứng từ nhạy cảm | Nhờ người khác có quyền duyệt thực hiện |
| `ERR_NEGATIVE_STOCK_BLOCKED` | Kho đang chặn xuất âm | Nhập thêm hàng hoặc xin bật cấu hình xuất âm có kiểm soát qua quy trình Maker-Checker |
| Trang không load sau F5 | Sai route/query param | Dùng lại liên kết đầy đủ query params từ thanh địa chỉ |
