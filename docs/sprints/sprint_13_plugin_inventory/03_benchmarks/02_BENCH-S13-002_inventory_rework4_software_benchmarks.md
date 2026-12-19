# Đối Chuẩn Phần Mềm Quản Lý Kho / WMS / ERP Cho Rework 4 Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | BENCH-S13-002 / Benchmark đối chuẩn phần mềm (Bước 03) / Sprint 13 — `sprint_13_plugin_inventory` (Rework 4, 2026-12-18) |
| Trạng thái / phiên bản / cập nhật | Draft 0.1 — Ba nguồn, chờ PM gate / 2026-12-18 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (chờ gate); reviewer độc lập và khách hàng **Pending** |
| Người yêu cầu / nguồn | Chủ dự án trực tiếp 2026-12-18 (Owner-directed; nguyên văn tại [READ-S13-001 §10.1](../00_READING_GUIDE.md)); không phải chữ ký nghiệm thu khách hàng |
| Đầu vào | [HANDOFF-S13-REWORK4](../07_items/00_HANDOFF-S13-REWORK4.md) 0.1 · [READ-S13-001](../00_READING_GUIDE.md) 1.6 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · [RAW-S13-001](../01_raw_notes/01_RAW-S13-001_inventory_requirements.md) 0.6 · [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md) 0.6 · [BENCH-S13-001](./01_BENCH-S13-001_inventory_warehouse_benchmarks.md) 0.3 · [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 · [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2 · code `plugins/inventory/**` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: HANDOFF-S13-REWORK4, READ-S13-001 §10, RAW-S13-001, ANL-S13-001, BENCH-S13-001. Đọc tiếp (qua PM, không giao thẳng): `ANL-S13-002..006` và `CONF-S13-004` (dự kiến, xem §5.4) → PM gate `TASK-765` → Architect `TASK-766` |

> **Phân biệt nội dung:** **Đã kiểm chứng** = đọc trực tiếp trang chính thức bằng WebFetch ngày 2026-12-18, có URL ở §6. **Chưa kiểm chứng** = không có nguồn mở được trong phiên, hoặc ngoài phạm vi trang đã đọc. **Đề xuất/Đánh giá BA** = nhận định nghiệp vụ của BA, không phải dữ kiện của nhà cung cấp. Tài liệu này là đầu vào đối chuẩn, **không** chốt scope/AC, **không** thay thế `CONF-S13-004`, không tự ký duyệt.

---

## 1. Mục tiêu, phạm vi và phương pháp

### 1.1. Mục tiêu

Chủ dự án yêu cầu làm lại toàn bộ Sprint 13 theo nghiệp vụ thực tế và luồng làm việc của 4 nhóm vai nhân sự — Quản trị hệ thống (V1), Quản trị kho (V2), Quản lý vận hành kho (V3), Nhân sự vận hành kho (V4) — đồng thời nâng trải nghiệm giao diện hoàn thiện, thân thiện (định nghĩa nhóm vai tại [READ-S13-001 §10.2](../00_READING_GUIDE.md)).

Tài liệu đối chuẩn này nhằm:
1. Khảo sát cách các phần mềm quản lý kho/WMS/ERP khác tổ chức **vai và phân quyền, luồng nhập–xuất–chuyển–kiểm kê, báo cáo/cảnh báo và trải nghiệm UI/UX**, có nguồn thật.
2. Chọn/lọc **bài học `BL-R4-xx`** phù hợp với nghiệp vụ SME Việt Nam và **khả thi trong Modular Monolith SME** theo [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 (một backend Quarkus in-process, một web dist module `/modules/inventory/main.js`, một PostgreSQL schema `public` + RLS fail-closed, một Redis; không dịch vụ nặng).
3. Đối chiếu nhanh với hiện trạng Open-ERP để chỉ ra khoảng trống `GAP-R4-xx` ưu tiên, làm đầu vào cho `RAW-S13-002`, `ANL-S13-002..006`, `CONF-S13-004`.

**Ngoài phạm vi tài liệu:** thiết kế kỹ thuật DB/API/UI (thuộc Architect), cam kết scope/AC (thuộc `CONF-S13-004`), đánh giá giá/thị phần, thử nghiệm sản phẩm bên thứ ba, mở khóa `FEAT-76` hoặc item `Blocked`.

### 1.2. Phương pháp, ngày truy cập và mức độ kiểm chứng

- **Ngày truy cập toàn bộ nguồn: 2026-12-18.**
- **Kiểm chứng thực tế:** mọi dữ kiện "Đã kiểm chứng" đến từ **WebFetch trực tiếp URL chính thức** (33 trang mở thành công; bảng đầy đủ tại §6.1). Không dùng tóm tắt từ công cụ WebSearch: trong phiên, WebSearch trả về thông báo không có công cụ tìm kiếm trực tuyến; các nội dung đó **không** được dùng làm nguồn. Tìm kiếm phụ trợ (DuckDuckGo HTML) bị chặn xác minh người dùng.
- **Sản phẩm đối chuẩn:** 12 sản phẩm có trang chính thức mở được — 8 quốc tế (Odoo Inventory, ERPNext Stock, Zoho Inventory, InvenTree, Fishbowl, Cin7 Core, ShipHero, Extensiv) + 4 Việt Nam (MISA AMIS Kho, Sapo, 1Office, Haravan).
- **Không đối chuẩn được trong phiên** (không tính vào 12, không đưa nhận định sản phẩm): SAP, Oracle NetSuite, KiotViet, FAST Business — lý do và URL tại §6.2.
- **Giới hạn nguồn:** trang tài liệu chi tiết (docs) có độ sâu cao hơn trang giới thiệu (marketing). Với trang marketing, tiêu chí không được nêu được ghi **KTT** ("không thấy trên trang đã kiểm chứng") — **không** đồng nghĩa sản phẩm không có tính năng. Không suy diễn tính năng ngoài nội dung trang; không bịa số liệu, giá, hiệu năng hay trích dẫn.
- **Quy ước mã:** `BL-R4-xx` bài học; `GAP-R4-xx` khoảng trống hiện trạng; `V1–V4` nhóm vai; `KTT` không thấy trên trang đã kiểm chứng.

### 1.3. Tiêu chí phân tích thống nhất

1. Mô hình vai và phân quyền (admin hệ thống/admin kho/quản lý vận hành/nhân viên kho; phạm vi kho; phân tách nhiệm vụ — SoD).
2. Dashboard/landing và điều hướng theo vai; trải nghiệm UI/UX đáng học (task-first, wizard, quét mã, di động, phản hồi lỗi).
3. Nhập kho/đặt cất/QC/nhập thiếu (partial receipt, lot/serial, expiry/FEFO).
4. Xuất/lấy hàng/đóng gói/giao (pick list, FEFO/FIFO, scan, pack/ship).
5. Chuyển kho nội bộ (1 bước/2 bước, in-transit, lệch).
6. Kiểm kê (blind count, cycle count, duyệt chênh lệch).
7. Trả hàng/điều chỉnh/hủy sổ/khóa kỳ.
8. Báo cáo/KPI/cảnh báo/tồn thấp/cận hạn.
9. Phù hợp SME Việt Nam và khả thi trong monolith Open-ERP (đánh giá BA).

---

## 2. Bảng tổng quan theo tiêu chí (12 sản phẩm)

**Chú giải:** "Có" = trang đã kiểm chứng nêu rõ; "Một phần" = có nhắc nhưng chưa đủ quy trình; "KTT" = không thấy trên trang đã kiểm chứng; "—" = không thuộc phạm vi trang đã đọc. Đây là tổng hợp nội dung trang, không phải đánh giá thử nghiệm.

### 2.1. Bảng năng lực cốt lõi

| Sản phẩm | Vai/quyền công khai | Nhập/QC/backorder | Xuất/pick/pack/ship | Chuyển kho | Kiểm kê | Trả/điều chỉnh/hủy/kỳ | Báo cáo/cảnh báo | Scan/mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Odoo Inventory** | Một phần: access rights, groups, record rules | Một phần: putaway, receipt flows; QC/backorder KTT | Có: removal strategies, multi-step delivery, wave, packages | Có: inter-warehouse replenishment, transfers | Có: cycle counts, physical inventory, adjustments | Một phần: adjustments + reason, Moves History; reversal/khóa kỳ KTT | KTT | Có: barcode scanner, barcode adjust/receive/deliver |
| **ERPNext Stock** | Có: roles, role profiles, user permissions, module access | Có: partial receipt, over-receipt %, QC link, rejected warehouse, return | Có: Pick List → Delivery Note, partial, serial/batch, return | Có: Stock Entry Material Transfer | Có: Stock Reconciliation, Scan Mode, difference qty/amount | Có: purchase/sales return, stock reconciliation, immutable ledger/stock-closing rules; khóa kỳ UI KTT | Có: mục Reports and Analytics; dashboard KPI KTT | Một phần: Scan Mode barcode; app mobile KTT |
| **Zoho Inventory** | KTT | Một phần: purchase/inventory adjustments; QC/backorder KTT | Có: picklists, packaging/shipping, pick-pack-ship | Có: transfer orders | Một phần: inventory adjustments; cycle count KTT | Một phần: inventory adjustments; trả hàng KTT | Có: reports & analytics | Có: barcode generation/scanning |
| **InvenTree** | Có: roles kiểm soát truy cập, owner chỉ thông tin, effective owner | Một phần: stock item, supplier, nhận qua sự kiện; QC/backorder KTT | Một phần: shipping/returns events; pick/pack KTT | Một phần: location transfer events; in-transit KTT | Một phần: Last Stocktake, "Stock counted"; lịch cycle count KTT | Có: adjustments/split/merge/return events; đảo/hủy kỳ KTT | KTT (audit log) | Một phần: barcode actions; mobile KTT |
| **Fishbowl** | KTT | Một phần: receiving, lot/expiry; QC/backorder KTT | Có: pick, pack, ship | Một phần: multi-location; transfer KTT | Một phần: trang Cycle Counting; chi tiết KTT | KTT | Có: Reports, insights | Có: phone barcode, handheld scanner |
| **Cin7 Core** | KTT | Một phần: purchasing, batch/expiry; QC/backorder KTT | Một phần: order management; pick/pack/ship KTT | Một phần: multi-warehouse sync; transfer KTT | KTT | KTT | Có: 70+ báo cáo, AI demand forecasting, reorder points | Có: barcode scanning |
| **ShipHero** | Một phần: SSO/MFA, self-service portal; ma trận vai KTT | Có: receiving, light-directed receiving, mobile scan | Có: mobile pick/pack, smart batching, nhãn vận chuyển | KTT | Có: mobile cycle counts | KTT | Có: workforce/labor/picker-packer dashboards | Có: mobile barcode, audio alerts |
| **Extensiv** | KTT | Có: receiving | Có: picking/packing/shipping, labels | KTT | KTT | KTT | Có: Reporting & Analytics, Labor Analytics | Có: SmartScan handheld |
| **MISA AMIS Kho** | KTT (homepage chỉ nêu phân quyền chung) | Có: nhập kho; QC/backorder KTT | Một phần: xuất kho; pick/pack KTT | Có: điều chuyển | Có: kiểm kê | KTT | Có: báo cáo phân tích kho | Có: mã vạch/QR |
| **Sapo** | Một phần: homepage nêu phân quyền nhân viên chung; theo kho KTT | Có: nhập kho bằng máy quét, nhập nhanh | Có: phiếu xuất; pick/pack KTT | Có: chuyển kho giữa chi nhánh, xem trước biến động, trạng thái | Có: kiểm hàng bằng mã vạch, bảng đếm chung, điều chỉnh lệch | Một phần: điều chỉnh lệch; trả hàng KTT | Có: thẻ kho, báo cáo tùy chỉnh, cảnh báo ngưỡng, dự báo | Có: máy quét, camera điện thoại, app di động |
| **1Office** | Một phần: homepage nêu phân quyền đa tầng chung; theo kho KTT | Có: nhập kho | Có: xuất kho | Có: chuyển kho | Có: kiểm kê định kỳ | KTT | Có: báo cáo xuất–nhập–tồn | Có: barcode, di động |
| **Haravan** | KTT | Có: nhập hàng, trả hàng nhập, tính lại giá | Có: tự trừ tồn theo đơn; pick/pack KTT | Có: phiếu chuyển kho, trạng thái, cập nhật sau hoàn tất | Có: quét mã, nhập file kiểm kho, tự cân bằng lệch | Một phần: trả hàng nhập, điều chỉnh; đảo/hủy kỳ KTT | Có: tồn kho, điều chỉnh, nhập trả NCC, sắp hết hàng, XNT, điều chuyển | Có: app điện thoại quét mã vào phiếu kiểm kho |

### 2.2. Độ sâu nguồn và đánh giá phù hợp (đánh giá BA, chưa thử nghiệm)

| Sản phẩm | Loại nguồn đã kiểm chứng | Phù hợp SME Việt Nam | Khả thi trong monolith Open-ERP |
| :--- | :--- | :--- | :--- |
| Odoo Inventory | 7 trang tài liệu chuyên sâu | Trung bình–cao; khái niệm nhiều, cần cấu hình | Cao cho FEFO/FIFO, putaway, cycle count, barcode |
| ERPNext Stock | 9 trang tài liệu chuyên sâu | Cao; quy trình rõ, mã nguồn mở, cần Việt hóa | Cao: sổ cái bất biến, kiểm kê, QC, nhập thiếu; không cần kế toán vĩnh viễn |
| Zoho Inventory | Trang sản phẩm + trang chủ đề trợ giúp | Trung bình–cao (SME SaaS) | Cao: pick/pack/ship, transfer, bin, barcode; không cần tích hợp ngoài |
| InvenTree | 4 trang tài liệu chuyên sâu | Cao cho kho vật tư/linh kiện | Cao: cây vị trí, serial/batch, audit, tách owner khỏi quyền |
| Fishbowl | Trang sản phẩm | Trung bình (có 3PL) | Trung bình–cao cho nhập/pick/pack/ship, lot/expiry, scan |
| Cin7 Core | Trang sản phẩm | Trung bình–cao (bán lẻ/đa kênh) | Trung bình: batch/expiry, reorder; không cần BOM/AI/đa kênh |
| ShipHero | Trang sản phẩm WMS | Thấp–trung bình (3PL nặng) | Trung bình: mobile scan, cycle count, FEFO; không cần phần cứng/AI |
| Extensiv | Trang chủ | Thấp (3PL) | Thấp–trung bình: chỉ học receiving/packing/reporting/scan |
| MISA AMIS Kho | Trang sản phẩm | Cao (hệ sinh thái kế toán VN) | Cao: đa kho, lô/HSD, barcode, kiểm kê; không cần kế toán |
| Sapo | Trang sản phẩm + trang chủ | Cao (bán lẻ/đa kênh VN) | Cao: chuyển chi nhánh, kiểm hàng, cảnh báo, di động; không cần kênh ngoài |
| 1Office | Trang sản phẩm + trang chủ | Trung bình–cao | Cao: nhiều điểm chứa, lô/serial, kiểm kê định kỳ, XNT |
| Haravan | Trang sản phẩm + trang chủ | Cao (bán lẻ/TMĐT VN) | Cao: quét kiểm kho, gợi ý lô cận hạn, báo cáo sắp hết, trạng thái chuyển kho |

---

## 3. Phân tích từng sản phẩm

### 3.1. Odoo Inventory (quốc tế — tài liệu chuyên sâu)

- **Nguồn đã mở:** 7 trang Odoo 18.0 (xem §6.1, mục 1–7).
- **Vai và phân quyền:** quyền truy cập theo ứng dụng được gán ở cấp người dùng/nhóm; nhóm gom Menus, Views, Access Rights và Record Rules; Record Rules thêm điều kiện theo domain; Superuser bỏ qua quyền và cảnh báo rủi ro. Trang đã đọc không mô tả phạm vi theo kho hay SoD → **KTT**.
- **Nhập/đặt cất:** quy tắc Putaway theo sản phẩm, nhóm sản phẩm, loại kiện, loại lưu trữ, có thứ tự ưu tiên rõ; đích phải là vị trí con của vị trí kích hoạt; tùy chọn "Last Used" hoặc "Closest Location" theo loại lưu trữ; khi hàng về, Odoo tạo dịch chuyển từ vị trí nhận tới vị trí cất.
- **Xuất/lấy hàng:** Removal strategies gồm FIFO, LIFO, FEFO, Closest Location, Least Packages; đặt theo vị trí hoặc theo nhóm sản phẩm, giá trị nhóm sản phẩm ưu tiên hơn. FEFO chọn theo Removal Date (bằng Expiration Date trừ số ngày cấu hình trước); xác nhận báo giá sẽ giữ lô có ngày hết hạn sớm nhất trước. Hỗ trợ giao nhiều bước, wave, kiện và xử lý nhập/giao bằng mã vạch.
- **Chuyển kho:** tài liệu có inter-warehouse replenishment và điều chuyển bằng mã vạch; mô tả trạng thái in-transit 2 bước không nằm trong các trang đã đọc → **KTT**.
- **Kiểm kê:** cycle count theo khu vực lựa chọn, có "Inventory Frequency" và ngày kiểm kê kế tiếp; kiểm kê năm mặc định 31/12; giao diện Physical Inventory hiển thị On Hand, Counted, Difference; Apply kèm Inventory Reason tạo dòng stock move trong Moves History; có trợ giúp "Set to quantity on hand"/"Set to 0".
- **Trả/điều chỉnh/hủy/kỳ:** điều chỉnh có lý do; đảo chứng từ/khóa kỳ → **KTT** trên trang đã đọc. **Báo cáo/KPI:** **KTT**.
- **UX/mobile đáng học:** tài liệu nêu rõ phụ thuộc tính năng (ví dụ FEFO cần bật Lots & Serial + Expiration Dates), trạng thái chênh lệch có màu, quy tắc ưu tiên hiển thị tường minh, quét mã cho nhập/giao/kiểm. **Đánh giá BA:** phù hợp để học mô hình quy tắc và gợi ý; nên đơn giản hóa cho SME, tránh bắt người dùng hiểu "virtual location".

### 3.2. ERPNext Stock (quốc tế — tài liệu chuyên sâu)

- **Nguồn đã mở:** 9 trang (mục 8–16, §6.1).
- **Vai và phân quyền:** vai có tập quyền định trước, gom bằng Role Profiles; người dùng có Role khác nhóm khách/nhà cung cấp thành System User; giới hạn module theo vai; Set User Permissions giới hạn tài liệu được xem, xem lại bằng Permitted Documents For User; có giới hạn cửa sổ đăng nhập và IP. Phạm vi theo kho/SoD → **KTT**.
- **Nhập/đặt cất/QC/backorder:** Purchase Receipt ghi nhận hàng thực về; một đơn có thể nhận nhiều phiếu và giữ đơn mở cho phần còn lại; có tỷ lệ over-receipt có kiểm soát; "Close" cho phần không bao giờ nhận; nhập serial/batch chấp nhận và từ chối; Quality Inspection phải liên kết trước khi submit; hàng lỗi vào Rejected Warehouse; trả hàng mua; cảnh báo backdated chịu luật immutable-ledger và stock-closing.
- **Xuất/lấy hàng:** Delivery Note tạo từ Pick List, giao một phần qua nhiều phiếu, chọn serial/batch kèm số khả dụng, submit sinh Stock Ledger Entry, có Sales Return. Pick chiến lược theo lô: FIFO/LIFO/Expiry lọc theo kho, hạn dùng so với ngày posting và khả dụng; serial có trạng thái Active/Inactive/Delivered/Consumed/Expired, chỉ Active được xuất; hàng serial/batch không cho âm tồn theo cờ chung.
- **Chuyển kho:** Stock Entry loại Material Transfer (cùng Material Receipt/Issue/Manufacture/Repack); mô tả in-transit 2 bước → **KTT**.
- **Kiểm kê:** Stock Reconciliation cho kiểm kê định kỳ/cuối năm và định giá, tồn đầu kỳ, chênh lệch số lượng/giá trị, dùng Serial and Batch Bundle, có Scan Mode quét mã kiểm và tải file mẫu; hiển thị chênh lệch trước/sau.
- **Trả/điều chỉnh/hủy/kỳ:** trả mua/trả bán; Stock Reconciliation; luật immutable-ledger/stock-closing; UI đóng kỳ → **KTT**. **Báo cáo/KPI:** mục Reports and Analytics có tồn tại; dashboard chi tiết → **KTT**.
- **UX/mobile đáng học:** Scan Mode, tải mẫu, hiển thị số khả dụng khi chọn lô/serial, lựa chọn Close/Backorder rõ ràng, thông báo ràng buộc sổ cái. **Đánh giá BA:** gần nhất với lõi Open-ERP; nên chuyển thể bỏ phần kế toán vĩnh viễn nếu ngoài phạm vi.

### 3.3. Zoho Inventory (quốc tế — trang sản phẩm + trợ giúp)

- **Nguồn đã mở:** trang features và help (mục 17–18).
- **Vai/quyền:** không thấy chủ đề vai/phân quyền trên trang help và features → **KTT**.
- **Nhập/xuất/chuyển:** features nêu picklists, packaging and shipping, pick–pack–ship tập trung, transfer orders, bin locations; help có nhóm Inventory control, Inventory Adjustments, Serial and batch tracking, Barcode; QC/backorder → **KTT**.
- **Kiểm kê:** help có Inventory Adjustments; cycle count chi tiết → **KTT**.
- **Trả/điều chỉnh:** Inventory Adjustments (kèm nhóm hướng dẫn riêng); trả hàng → **KTT**.
- **Báo cáo:** reporting and analytics, inventory reports.
- **UI/UX đáng học:** nhóm chủ đề trợ giúp theo tác vụ (kho, đa kho, chuyển kho, picklist, bin, mã vạch, nhãn) giúp điều hướng dễ; có hướng dẫn dán nhãn kho và từ điển kho. **Đánh giá BA:** phù hợp SME dùng SaaS; monolith có thể học cách gom tác vụ và nhãn vị trí, không cần tích hợp kênh bán ngoài.

### 3.4. InvenTree (quốc tế — tài liệu chuyên sâu, mã nguồn mở)

- **Nguồn đã mở:** 4 trang (mục 19–22).
- **Vai/quyền:** tài liệu nêu rõ **Owner chỉ là thông tin, không phải kiểm soát truy cập**; vai (roles) mới quyết định quyền. Owner hiệu lực kế thừa từ cây vị trí; lưu bằng field `owner` (sửa được) và `effective_owner` (chỉ đọc); giao diện hiển thị owner hiệu lực bằng kiểu nhạt hơn kèm tooltip; API có filter `owner`/`owned_by_me`.
- **Nhập/xuất/chuyển:** Stock Item có Location, Quantity, Supplier, Status, Serial, Batch Code, Expiry Date, Packaging, Customer, Owner, Project, Delete on Deplete; lịch sử ghi sự kiện nhận, giao, trả, chuyển, tách/gộp, lắp ráp; quy trình pick/pack/ship, QC, backorder chi tiết → **KTT**.
- **Kiểm kê:** có trường Last Stocktake; sự kiện "Stock counted" được ghi audit; lịch cycle count/recount → **KTT**.
- **Trả/điều chỉnh:** nhiều loại điều chỉnh (tách, gộp, lắp, giao nhận, trả) đều vào audit log kèm người thực hiện, thời gian, chi tiết; có cấu hình giữ/ xóa log cũ; đảo/hủy kỳ → **KTT**.
- **Báo cáo:** audit log và trang availability được liên kết; báo cáo KPI → **KTT**.
- **UX/mobile đáng học:** tách bạch "người phụ trách" với quyền; tooltip giải thích owner kế thừa; audit chi tiết. **Đánh giá BA:** phù hợp kho vật tư; monolith học mô hình owner hiển thị + audit; không cần tính năng sản xuất.

### 3.5. Fishbowl (quốc tế — trang sản phẩm)

- **Nguồn đã mở:** `fishbowl.ai/features` (chuyển hướng 301 từ `fishbowlinventory.com/features`; mục 23).
- **Vai/quyền:** **KTT**. **Nhập/xuất:** receiving, pick, pack, ship, EDI, Order Fulfillment, Purchasing; theo dõi lot và hạn sử dụng; quét mã trên điện thoại và thiết bị cầm tay; nhiều địa điểm; trang có mục "Cycle Counting" nhưng không mô tả quy trình; Reports và phân tích insight. **KTT:** serial, QC/backorder, trả hàng, transfer, quy trình kiểm kê chi tiết.
- **UX/mobile đáng học:** gộp luồng nhận–lấy–đóng–giao và cho phép quét trên điện thoại/cầm tay. **Đánh giá BA:** học luồng fulfillment và lot/expiry; không đưa 3PL/EDI vào monolith Rework 4.

### 3.6. Cin7 Core (quốc tế — trang sản phẩm)

- **Nguồn đã mở:** `cin7.com/core/` (mục 24).
- **Năng lực nêu trên trang:** nhiều kho đồng bộ; hai mức Warehouse Management (Standard/Advanced); mua hàng/PO; kits & bundles, BOM, lắp ráp; batch & expiration tracking; barcode scanning; quản lý đơn đa kênh; hơn 70 báo cáo; AI demand forecasting; automated reorder points; custom workflows.
- **KTT:** serial, chuyển kho, pick/pack/ship, kiểm kê, vai/quyền.
- **UX đáng học:** phân tầng quản lý kho theo quy mô (Standard/Advanced) và bộ báo cáo/tái đặt hàng tự động. **Đánh giá BA:** học batch/expiry, reorder point và phân tầng tính năng; không đưa BOM/sản xuất, AI dự báo, đa kênh vào Rework 4.

### 3.7. ShipHero (quốc tế — trang sản phẩm WMS)

- **Nguồn đã mở:** `shiphero.com/warehouse-management-software/` (mục 25).
- **Năng lực nêu trên trang:** một dashboard cho nhiều khách 3PL, tự động hóa phí, cổng tự phục vụ; hơn 70 connector, EDI, API, webhook; mobile barcode picking/packing, AI-guided pick paths, smart batching, phần cứng light-directed; quét mặt hàng, cảnh báo âm thanh, tự tạo batch, đào tạo picker nhanh; SSO/MFA, SOC 2 Type II; tồn kho realtime theo item, lot và hạn dùng với FEFO; cycle count trên điện thoại; so sánh cước vận chuyển, in nhãn; dashboard năng suất picker/packer/labor; báo cáo và automation rules.
- **KTT:** mô tả chi tiết vai/quyền, putaway, chuyển kho, trả hàng.
- **UX/mobile đáng học:** cảnh báo âm thanh, chỉ dẫn lấy hàng, cycle count di động, dashboard năng suất; phù hợp V4 và V3. **Đánh giá BA:** chỉ chọn mobile scan, FEFO, cycle count, phản hồi tức thời; **không áp dụng** phần cứng ánh sáng, AI pick path, 3PL billing, SSO/SOC2, connector.

### 3.8. Extensiv (quốc tế — trang chủ)

- **Nguồn đã mở:** `extensiv.com` (mục 26).
- **Năng lực nêu trên trang:** 3PL Warehouse Manager, WMS cho 3PL, inventory management, receiving, packing, shipping, nhãn; SmartScan thiết bị cầm tay; Integration Manager (trước là CartRover); Reporting & Analytics, Labor Analytics.
- **KTT:** putaway, kiểm kê, lot/serial, vai/quyền, chuyển kho, trả hàng.
- **UX đáng học:** SmartScan và báo cáo lao động; **Đánh giá BA:** mức khả thi trực tiếp thấp do trọng tâm 3PL; chỉ dùng đối chiếu luồng nhận/đóng gói/báo cáo.

### 3.9. MISA AMIS Kho (Việt Nam — trang sản phẩm)

- **Nguồn đã mở:** `amis.misa.vn/amis-kho-hang/` và trang chủ MISA AMIS (mục 27).
- **Năng lực nêu trên trang:** quản lý đa kho trên một hệ thống; lưu trữ nhiều vị trí trong kho; quy trình nhập – xuất – điều chuyển – kiểm kê; số lô, hạn sử dụng; quản lý mã vạch/QR; báo cáo phân tích kho toàn diện. Trang chủ chỉ nhắc chung "phân quyền" trong FAQ.
- **KTT:** mô hình vai/SoD theo kho, QC/backorder, pick/pack, chi tiết cycle count, ngưỡng cảnh báo, di động, khóa kỳ.
- **Đánh giá BA:** mức phù hợp SME Việt Nam cao về mặt nghiệp vụ; monolith đáp ứng được các nhóm năng lực đã nêu; cần khảo sát tài liệu sâu hơn nếu muốn đối chiếu chi tiết.

### 3.10. Sapo (Việt Nam — trang sản phẩm + trang chủ)

- **Nguồn đã mở:** `sapo.vn/phan-mem-quan-ly-kho.html` và trang chủ (mục 28–29).
- **Năng lực nêu trên trang:** tồn kho theo chi nhánh; khu vực lưu trữ theo đặc tính (kích thước, dễ vỡ, hạn sử dụng); nhập kho bằng máy quét mã vạch, nhập nhanh; phiếu xuất; chuyển kho giữa chi nhánh có xem trước biến động tồn dự kiến, trạng thái và ngày chuyển/nhận, tự cập nhật; kiểm hàng bằng thiết bị quét mã, bảng đếm dùng chung, tổng đếm, điều chỉnh chênh lệch; báo cáo tồn kho/thẻ kho/tùy chỉnh, cảnh báo ngưỡng, dự báo nhu cầu; app di động xem tồn, nhập/chuyển, quét mã, đồng bộ chéo thiết bị; đồng bộ tồn đa kênh (cửa hàng, Facebook, sàn, website). Trang chủ nêu tồn kho thời gian thực, tránh hết hàng/tồn đọng, tự trừ kho theo đơn, cảnh báo sắp hết, và "phân quyền" nhân viên ở mức chung.
- **KTT:** vai/quyền theo kho cụ thể, QC/backorder, pick/pack/ship, khóa kỳ/đảo chứng từ.
- **UX đáng học:** xem trước biến động khi chuyển kho, bảng đếm chung, cảnh báo ngưỡng, tra cứu nhanh trên điện thoại. **Đánh giá BA:** gần nghiệp vụ SME bán lẻ VN; monolith nên học chuyển chi nhánh và kiểm hàng; không đưa kết nối sàn và dự báo vào Rework 4.

### 3.11. 1Office (Việt Nam — trang sản phẩm + trang chủ)

- **Nguồn đã mở:** `1office.vn/quan-ly-kho-hang` và trang chủ (mục 30–31).
- **Năng lực nêu trên trang:** cấu hình nhiều điểm chứa, xem tồn riêng theo từng điểm/chi nhánh; nhập, xuất, chuyển kho được lưu và cập nhật ngay; kiểm kê định kỳ; serial/lô hàng kèm kiểm soát hạn dùng và truy xuất nguồn gốc; barcode trong dữ liệu sản phẩm; tự tạo báo cáo xuất–nhập–tồn; thao tác trên di động. Trang chủ nêu "phân quyền và bảo mật đa tầng" đến trường dữ liệu/tác vụ/đối tượng/ứng dụng ở khối no-code, không riêng kho.
- **KTT:** vai kho, QC/backorder, pick/pack, cycle count chi tiết, ngưỡng cảnh báo, khóa kỳ.
- **Đánh giá BA:** phù hợp SME văn phòng/kho vật tư VN; monolith học nhiều điểm chứa, lô/serial có hạn dùng, kiểm kê định kỳ, XNT.

### 3.12. Haravan (Việt Nam — trang sản phẩm + trang chủ)

- **Nguồn đã mở:** `haravan.com/pages/phan-mem-quan-ly-kho` và trang chủ (mục 32–33).
- **Năng lực nêu trên trang:** nhập hàng cập nhật tồn và tính lại giá khi nhận NCC; trả hàng nhập; tự trừ tồn theo đơn theo thời gian thực; điều chuyển tồn kho với phiếu chuyển, theo dõi trạng thái, cập nhật tồn sau khi hoàn tất; kiểm kho bằng quét mã vạch, nhập file kiểm kho, tự động cân bằng kho khi chênh lệch; quản lý hàng theo lô và hạn sử dụng, tự đề xuất lô hạn gần nhất khi tạo vận đơn; app điện thoại quét mã thêm sản phẩm vào phiếu kiểm tồn; báo cáo tồn kho, điều chỉnh sản phẩm, nhập trả NCC, sắp hết hàng, bảng kê XNT, điều chuyển; đồng bộ tồn đa kênh và tồn theo chi nhánh (trang chủ).
- **KTT:** vai/quyền, QC/backorder, pick/pack/ship, khóa kỳ/đảo.
- **UX đáng học:** gợi ý lô cận hạn khi tạo đơn, quét kiểm kho trên điện thoại, bộ báo cáo "sắp hết hàng". Lưu ý: "tự cân bằng kho" nên chuyển thể thành đề xuất chênh lệch có duyệt thay vì tự ghi sổ. **Đánh giá BA:** phù hợp SME bán lẻ/TMĐT VN; monolith học các luồng trên, không đưa kết nối sàn vào Rework 4.

---

## 4. Bài học chọn/lọc cho Rework 4 (`BL-R4-01`..`BL-R4-20`)

**Quy ước quyết định:** **Áp dụng** = đưa vào nghiệp vụ/UX Rework 4; **Chuyển thể** = điều chỉnh cho SME/monolith/4 vai; **Không áp dụng** = loại khỏi Rework 4 kèm lý do. Mỗi bài học chỉ nêu định hướng nghiệp vụ/UX/API, **không** thiết kế kỹ thuật.

| Mã | Quan sát và nguồn | Quyết định và lý do | Vai | Hệ quả cho luồng/UX/API |
| :--- | :--- | :--- | :--- | :--- |
| **BL-R4-01** | InvenTree tách owner (thông tin) khỏi roles (kiểm soát truy cập); owner hiệu lực kế thừa cây vị trí. Odoo dùng groups + record rules; ERPNext dùng roles + user permissions. | **Chuyển thể.** RBAC của Open-ERP kiểm soát truy cập; "người phụ trách kho/ô" chỉ để hiển thị/điều phối, không cấp quyền. | V1, V2, V3, V4 | Phân quyền kiểm ở backend theo permission + phạm vi kho; UI không dùng nhãn "phụ trách" làm căn cứ mở khóa; audit ai làm gì. |
| **BL-R4-02** | Odoo record rules; ERPNext role profiles, module access, user permissions, Permitted Documents For User; InvenTree roles. | **Áp dụng.** Cần mô hình vai gắn quyền chức năng, phạm vi kho/chi nhánh và SoD rõ. | V1, V2, V3, V4 | Bộ vai V1–V4 ánh xạ permission; mọi đọc/ghi lọc phạm vi kho; duyệt kiểm kê/mở kỳ chặn tự duyệt (SoD); menu theo quyền; lỗi 403 nêu quyền cần có bằng i18n. |
| **BL-R4-03** | Điều hướng theo tác vụ: Odoo Inventory → Operations/Configuration; ERPNext Stock → Setup/Transactions/Reports; Zoho help gom nhóm kho/chuyển kho/picklist/bin/điều chỉnh. | **Chuyển thể.** 10 tab ngang hiện tại chưa phản ánh nhịp làm việc từng vai; gom theo nhóm tác vụ và có landing theo vai. | V1, V2, V3, V4 | Landing theo vai; nhóm menu Nhập/Xuất/Chuyển/Kiểm kê/Báo cáo/Cấu hình; deep-link và F5 giữ trạng thái; không thêm modal. |
| **BL-R4-04** | Odoo putaway rules theo sản phẩm/nhóm/kiện/loại lưu trữ, thứ tự ưu tiên rõ, tùy chọn Last Used/Closest Location. | **Chuyển thể.** Hữu ích cho V4 khi cất hàng; SME có thể dùng quy tắc đơn giản + ô mặc định. | V2 định nghĩa; V4 hưởng lợi | Gợi ý ô cất khi nhận hàng kèm lý do quy tắc; cho phép ghi đè có kiểm soát; không bắt buộc cấu hình phức tạp. |
| **BL-R4-05** | Odoo removal strategies theo vị trí/nhóm, nhóm ưu tiên; FEFO dùng Removal Date = hạn dùng trừ số ngày cấu hình; ERPNext chọn lô FIFO/LIFO/Expiry lọc khả dụng; Haravan gợi ý lô hạn gần nhất. | **Áp dụng cho FEFO/FIFO; Chuyển thể phần cấu hình.** Open-ERP đã có FEFO/FIFO; cần hiển thị tường minh vì sao gợi ý lô/ô. | V2 cấu hình; V3 giám sát; V4 thao tác | Màn/điều khiển chiến lược lưu trên URL; gợi ý lấy hàng kèm lô, hạn, ô, lý do; chặn lô quá hạn/cách ly khi xuất thường. |
| **BL-R4-06** | ERPNext nhập serial/batch chấp nhận và từ chối, serial có trạng thái, cấm âm tồn serial/batch; Odoo lot/serial/expiry + barcode; InvenTree batch/expiry và traceability; Haravan gợi ý lô cận hạn. | **Áp dụng.** Truy xuất lô/serial xuyên nhập – chuyển – trả là bắt buộc nghiệp vụ kho. | V2 chính sách; V4 nhập/quét; V3 xử lý ngoại lệ | Theo tracking mode, dòng nhập phải có lô/hạn hoặc serial; chuyển kho giữ lô/serial; trả hàng tham chiếu lô/serial gốc; UI dùng picker/ô quét, không nhập tay mã tự do. |
| **BL-R4-07** | ERPNext Purchase Receipt: nhận nhiều phiếu giữ đơn mở; over-receipt có kiểm soát; Close cho phần không nhận; serial nhận/từ chối; QC link; Rejected Warehouse. | **Áp dụng cho nhận một phần/backorder; Chuyển thể over-receipt.** SME thường giao thiếu/đợt sau. | V4 thực hiện; V3 duyệt ngoại lệ; V2 chính sách | Drawer nhập hiển thị dự kiến/thực nhận/còn lại; chọn đóng thiếu hoặc tạo phiếu chờ nhập bổ sung; trạng thái `PARTIAL_POSTED`; vượt dự kiến bị chặn hoặc cần quyền. |
| **BL-R4-08** | ERPNext yêu cầu Quality Inspection trước submit, có Rejected Warehouse; Open-ERP `ReceiptService` đã có cách ly QC và Pass/Fail. | **Áp dụng.** Hàng chờ QC không được xem là khả dụng. | V4 nhập/QC; V2 cấu hình `require_qc`; V3 xử lý hàng lỗi | Hàng vào khu cách ly; việc QC hiện thành tác vụ chờ; Pass mới tăng khả dụng; Fail giữ riêng và có luồng xử lý; UI nêu rõ trạng thái. |
| **BL-R4-09** | Odoo cycle count theo khu vực, tần suất, lịch kế tiếp; InvenTree "Stock counted"; ShipHero mobile cycle counts; Haravan/Sapo quét kiểm kho và bảng đếm chung; ERPNext Scan Mode. | **Áp dụng.** Kiểm kê cuốn chiếu theo khu vực phù hợp SME, không cần đóng băng toàn kho. | V2 lên lịch/phạm vi; V3 rà soát; V4 đếm | Tạo phiên theo kho/zone/bin; chế độ mù ẩn tồn hệ thống khi đếm; cộng dồn nhiều lần quét; bảng đếm dùng chung; tối ưu di động. |
| **BL-R4-10** | Odoo hiển thị Difference và Apply kèm lý do; ERPNext chênh lệch số lượng/giá trị; Sapo điều chỉnh lệch; Haravan tự cân bằng; Open-ERP `StocktakeService` có recount, threshold, phiếu thừa/thiếu. | **Áp dụng rà soát/đếm lại/ngưỡng duyệt; Chuyển thể "tự cân bằng".** Không tự ghi sổ khi chưa duyệt. | V4 đếm; V3 duyệt; V1/V2 SoD | Màn chênh lệch; đếm lại; ngưỡng duyệt; phiếu thừa/thiếu sinh sau duyệt; người tạo khác người duyệt; bắt buộc lý do. |
| **BL-R4-11** | Odoo Inventory Reason khi điều chỉnh; ERPNext Stock Reconciliation tách chênh lệch số lượng/giá trị; Zoho Inventory Adjustments. | **Áp dụng.** Điều chỉnh phải có lý do danh mục và tách khỏi quyền xem giá vốn. | V1, V2 cấu hình; V3 duyệt; V4 thấy lý do | Picker lý do (có "Khác"); quyền `inventory:cost:view` cho giá vốn; ghi before/after; báo cáo điều chỉnh. |
| **BL-R4-12** | ERPNext nêu rõ backdated stock entries chịu immutable-ledger và stock-closing rules; InvenTree audit log kèm người/thời gian; Odoo Moves History sau điều chỉnh. | **Áp dụng.** Sổ cái bất biến, đảo chứng từ thay vì xóa, chặn theo kỳ khóa. | V1 chính sách; V2 khóa/mở kỳ; V3 hậu kiểm; V4 biết cách sửa | Không sửa/xóa chứng từ đã ghi sổ; hành động "Đảo chứng từ" có lý do và tham chiếu gốc; kiểm kỳ khóa; thông báo lỗi tiếng Việt rõ, không lộ mã thô. |
| **BL-R4-13** | Sapo chuyển chi nhánh có xem trước biến động, trạng thái/ngày; Haravan phiếu chuyển có trạng thái, cập nhật sau hoàn tất; ERPNext Material Transfer; Zoho Transfer Orders; Odoo inter-warehouse; Open-ERP `TransferService` có dispatch/receive/discrepancy. | **Áp dụng.** Chuyển kho 2 bước có in-transit và xử lý lệch; cùng kho dùng 1 bước. | V4 xuất/nhận; V3 xử lý lệch; V2 chính sách | Hiển thị rõ kho đi/kho đến, số đang đi đường; nhận thiếu/hư hỏng tạo bản ghi lệch; V3 quyết định xử lý; đơn vị cùng kho cập nhật 1 bước. |
| **BL-R4-14** | MISA đa kho/nhiều vị trí; ERPNext Warehouse tree; 1Office nhiều điểm chứa; Sapo/Haravan tồn theo chi nhánh; Odoo locations; Zoho bin locations; InvenTree cây vị trí. | **Áp dụng.** Kho gắn chi nhánh, cây vị trí tùy chọn, có ô mặc định cho SME nhỏ. | V1 phạm vi tenant; V2 master; V3 đa kho; V4 chọn vị trí | Mọi màn dùng picker kho/SKU thay ô nhập tay; kho thuộc chi nhánh; bật/tắt zone/rack/bin; mặc định ẩn danh khi chưa dùng bin. |
| **BL-R4-15** | ShipHero mobile picking/packing, audio alerts, mobile cycle count; Haravan/Sapo quét trên điện thoại; Odoo barcode scanner; ERPNext Scan Mode; 1Office di động. | **Áp dụng scan và phản hồi tức thời; Không áp dụng phần cứng/AI dẫn đường.** | V4 chủ yếu; V3 theo dõi | Màn di động cho nhập, lấy, nhận chuyển, kiểm kê; ô quét mã; nút ≥40px; toast/inline báo thành công–lỗi; lưu tạm khi gián đoạn; không đưa quản trị phức tạp lên mobile. |
| **BL-R4-16** | Các trang nhà cung cấp có dashboard/báo cáo (ShipHero, Cin7, ERPNext reports); Sapo/Haravan có báo cáo sắp hết; không trang nào đã mở mô tả task inbox theo vai. | **Chuyển thể/Đề xuất.** Tạo landing theo vai và hàng đợi việc là điểm khác biệt thân thiện của Open-ERP. | V1–V4 | Mỗi vai có landing: V4 hàng đợi nhận/QC/xuất/nhận chuyển/kiểm kê; V3 hàng chờ duyệt/lệch; V2 cấu hình/tồn thấp; V1 chính sách/audit; thẻ KPI ngắn, không banner dài. |
| **BL-R4-17** | ERPNext Reports and Analytics; Zoho reporting; MISA báo cáo phân tích; Haravan báo cáo sắp hết/XNT; Cin7 70+ báo cáo, AI demand forecasting; ShipHero labor dashboard. | **Áp dụng báo cáo lõi; Không áp dụng AI dự báo/labor analytics.** | V1, V2, V3 | Giữ XNT, thẻ kho, tuổi tồn, tồn thấp, cận hạn; thêm thẻ KPI vận hành; ẩn cột giá vốn theo quyền; xuất XNT; cấu hình ngưỡng cảnh báo. |
| **BL-R4-18** | Odoo nhóm có Menus/Views/Access Rights/Record Rules và cảnh báo superuser; tài liệu nêu rõ điều kiện bật tính năng; ERPNext module access; 1Office phân quyền đa tầng chung. | **Áp dụng.** Quản trị hệ thống và quản trị kho cần thấy cấu hình, phụ thuộc và phạm vi quyền. | V1, V2 | Màn cấu hình chính sách kho (âm tồn, FEFO/FIFO, ngưỡng cảnh báo, khóa kỳ); bật/tắt module thuộc Core; tooltip giải thích điều kiện; vai thiếu quyền thấy thông báo rõ qua i18n. |
| **BL-R4-19** | InvenTree audit log ghi người/thời gian/chi tiết, có cấu hình lưu/xóa; ERPNext immutable ledger; Odoo Moves History. | **Áp dụng.** Truy vết là yêu cầu bắt buộc của 4 vai; V1 giám sát, V3 hậu kiểm. | V1, V2, V3 | Drawer lịch sử & truy vết có timeline, bộ lọc theo đối tượng/thời gian/người; hiển thị tên/mã thay UUID; ngày giờ dễ đọc; ID ổn định. |
| **BL-R4-20** | ShipHero 70+ connector/EDI/webhook, 3PL billing, phần cứng light-directed; Extensiv Integration Manager/3PL; Cin7 BOM/AI forecasting/đa kênh; Haravan/Sapo đồng bộ sàn. | **Không áp dụng.** Không phù hợp Modular Monolith SME (không Kafka/MinIO/registry/dịch vụ nặng) và ngoài trọng tâm 4 vai Rework 4. | Tất cả (giảm phức tạp) | Không thêm kết nối sàn, EDI, 3PL billing, phần cứng chuyên dụng, AI dự báo; dùng xuất Excel/CSV và API hiện có; tích hợp ngoài để sprint sau qua module API/outbox. |

**Các thực hành loại khỏi Rework 4 (tóm tắt):** AI demand forecasting, AI-guided pick paths, light-directed/audio hardware, 3PL client billing, EDI/70+ connectors, marketplace channel sync, labor analytics, SOC 2/SSO enterprise, perpetual accounting và BOM/manufacturing. Lý do chung: không có dịch vụ nặng, phạm vi monolith SME và 4 vai kho; mỗi mục cần quyết định scope riêng nếu muốn mở lại.

---

## 5. Đối chiếu nhanh với hiện trạng Open-ERP

### 5.1. Hiện trạng đã kiểm tra (chỉ đọc, ngày 2026-12-18)

| Hạng mục | Bằng chứng code/tài liệu | Nhận xét so với đối chuẩn |
| :--- | :--- | :--- |
| Kiến trúc | [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 | Modular Monolith SME; module `inventory` in-process, API `/api/v1/inventory/**`, schema `public` + RLS; đủ khả thi cho các bài học cốt lõi |
| Điều hướng UI | `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts:29-40,73-84` | 10 màn trong một thanh tab; chưa có landing/task inbox theo vai |
| Màn dữ liệu | `plugins/inventory/web/src/app/core/inventory-screen-configs.ts` | 10 màn data-view (kho, SKU, tồn, nhập, xuất, chuyển, kiểm kê, thẻ kho, báo cáo, khóa kỳ); thiếu màn cấu hình, reservation, dashboard |
| Bộ lọc | `inventory-screen-configs.ts:193,229,306,333,371` | Nhiều lọc `warehouse_id`/`sku_id`/`from`/`to` vẫn là ô nhập text; picker mới có trong drawer |
| Form/drawer | `screens/inventory-list-screen.component.html:258-264,279-301,343-354,420-434,514-515` | Đã có stepper, SKU picker, warehouse context, toast góc trên phải; chưa có luồng task-first/QC queue/scan |
| Quét mã | Tìm trong `plugins/inventory/web/src/app` không thấy component/ô quét barcode; `plugin.json` khai báo mobile features lịch sử | Chưa có luồng quét mã web/mobile trong module UI; mobile cần xác nhận lại |
| Backend nhập | `service/ReceiptService.java:44-46,221-255,363-366` | Có 4 nguồn nhập, QC cách ly, nhận một phần, backorder; khớp bài học ERPNext |
| Backend xuất | `service/IssueService.java:179-217,287-327` | Có gợi ý lấy hàng FEFO/FIFO/serial, pick, post; khớp bài học removal strategy |
| Backend chuyển | `service/TransferService.java:134-229` | Có dispatch, receive thiếu/hư, `TransferDiscrepancy`, resolve; UI chưa có hành động lệch riêng |
| Backend kiểm kê | `service/StocktakeService.java:110-160,171-271` | Có snapshot, blind count, recount, threshold, duyệt sinh phiếu thừa/thiếu; khớp bài học kiểm kê |
| Backend báo cáo | `service/ReportService.java:87-158,217-367,516-571` | Có tồn 5 chỉ số, belowMin/nearExpiry, thẻ kho, XNT + export, aging, audit, config; ngưỡng cận hạn đang 7 ngày cố định (`:143-144`); chưa có endpoint KPI/landing |
| Quyền | `plugins/inventory/plugin.json:79-96` (16 permission); [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) §2.1 (TENANT_ADMIN, INV_WAREHOUSE_STAFF, INV_CHECKER, INV_ACCOUNTANT) | Quyền chức năng đã có; chưa ánh xạ 4 vai V1–V4; thiếu màn cấu hình dùng `inventory:config:manage` |
| Mobile | [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md) 0.2 §5 ghi Mobile `inventory-m-*` To Do; `plugin.json` có `platforms.mobile.features`; TR 4.7 có kiểm mobile | Tài liệu lệch nhau; cần PM/Architect chốt hiện trạng mobile trong Rework 4, không tự kết luận |

> Lưu ý: baseline runtime (PostgreSQL/Redis/container/tenant `qa-s22-demo`) lấy theo HANDOFF-S13-REWORK4 0.1; TASK-762 không chạy lại runtime, không sửa code/DB.

### 5.2. Ma trận khoảng trống ưu tiên (`GAP-R4-xx`)

| Mã | Khoảng trống | Bằng chứng | Vai ảnh hưởng | Ưu tiên đề xuất | Bài học |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **GAP-R4-01** | Chưa có landing/điều hướng theo vai và hàng đợi tác vụ | `inventory-plugin-shell.component.ts:29-40,73-84`; không có route/task inbox | V1–V4 | P0 | BL-03, BL-16 |
| **GAP-R4-02** | Chưa ánh xạ 4 vai V1–V4 với permission, phạm vi kho và SoD | `plugin.json:79-96`; UG 1.2 §2.1; chưa có ma trận quyền theo vai Rework 4 | V1–V4 | P0 | BL-01, BL-02, BL-10 |
| **GAP-R4-03** | V1/V2 chưa có màn cấu hình chính sách kho trên UI | `InventoryGovernanceResource` có `/config` + `inventory:config:manage`; danh sách 10 màn không có cấu hình | V1, V2 | P0 | BL-18 |
| **GAP-R4-04** | Lọc kho/SKU còn ô nhập text thay picker | `inventory-screen-configs.ts:193,229,306,333,371` | V2, V3, V4 | P0 | BL-14 |
| **GAP-R4-05** | Chưa có luồng quét mã/barcode trong module UI; mobile chưa rõ | Tìm `web/src/app` không có scan/barcode; DEV-GUIDE §5 ghi mobile To Do | V4, V3 | P0 | BL-06, BL-09, BL-15 |
| **GAP-R4-06** | Chưa có luồng tác vụ nhập/QC/backorder dẫn dắt theo vai | `ReceiptService` có QC/backorder; UI chỉ drawer; không có hàng đợi QC | V4, V3, V2 | P0 | BL-07, BL-08 |
| **GAP-R4-07** | Xử lý lệch chuyển kho chưa lộ hành động rõ trên UI | `TransferService.java:224-229`; context menu chuyển kho chỉ Xem chi tiết/Lọc/Cột | V3, V4 | P0 | BL-13 |
| **GAP-R4-08** | Không có màn quản lý giữ hàng (reservation) dù backend có | `InventoryReservationResource`; `SCREEN_KEYS` không có reservation | V3, V2 | P1 | BL-16 |
| **GAP-R4-09** | Chưa có dashboard KPI/cảnh báo tập trung; ngưỡng cận hạn cố định 7 ngày | `ReportService.java:143-144`; tồn chỉ có toggle `below_min`/`near_expiry`; AC-16 notification ở Backlog theo READ §6 | V1–V4 | P1 | BL-16, BL-17 |
| **GAP-R4-10** | Trả hàng/điều chỉnh/đảo chứng từ chưa có luồng UI riêng | Enum có `RETURN_IN`, `DISPOSAL_OUT`, `REVERSAL`; `InventoryGovernanceResource` có `/vouchers/{id}/reverse`; config không có action đảo | V3, V4, V2 | P1 | BL-11, BL-12 |
| **GAP-R4-11** | Mở/khóa kỳ chưa có picker người duyệt/SoD rõ trên UI | `period-locks` chỉ có action close/unlock; yêu cầu picker nằm ở [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) AC-33/TASK-675 | V1, V3 | P1 | BL-12, BL-18 |
| **GAP-R4-12** | Audit đã có drawer nhưng thiếu lọc/truy cập theo vai và landing | `inventory-audit-drawer.component.ts`; không có màn audit cho V1 | V1, V3 | P1 | BL-19 |
| **GAP-R4-13** | Cấu hình cảnh báo/âm tồn/chính sách chưa có UI cho V2 | `/config` backend có; không có màn/mục cấu hình trong shell | V1, V2 | P1 | BL-18 |
| **GAP-R4-14** | Mobile chưa được xác nhận hoàn thiện; tài liệu mâu thuẫn | DEV-GUIDE 0.2 §5 "Mobile To Do"; `plugin.json` có mobile features; TR 4.7 có mobile | V4 | P0 | BL-15 |
| **GAP-R4-15** | Thuật ngữ vai hiện tại (INV_*) khác nhóm vai Rework 4 (V1–V4) | UG 1.2 §2.1; READ-S13-001 §10.2; chưa có thiết kế ánh xạ | V1–V4 | P0 | BL-02 |

### 5.3. Đề xuất ưu tiên cho các tài liệu kế tiếp (không chốt thay PM/khách hàng)

- **P0 (khả thi trong một đợt Rework 4, không dịch vụ nặng):** landing/task inbox theo vai; ánh xạ V1–V4 + phạm vi kho + SoD; picker kho/SKU thay text; quét mã và luồng di động cốt lõi; dẫn dắt nhập/QC/backorder; hành động xử lý lệch chuyển kho; thống nhất thuật ngữ vai và ma trận quyền.
- **P1:** dashboard KPI/cảnh báo tồn thấp–cận hạn; màn giữ hàng; màn/mục cấu hình chính sách & ngưỡng; mở kỳ có picker người duyệt/SoD; luồng trả/điều chỉnh/đảo; cải thiện audit theo vai.
- **P2/Đề xuất để sau:** quy tắc putaway tự động nâng cao, cấu hình số ngày cận hạn, xuất báo cáo mở rộng. **Loại khỏi Rework 4:** mục ở BL-R4-20; không mở `FEAT-76`/Blocked; không đổi kiến trúc monolith.
- Nguyên tắc xuyên suốt: giữ bất biến UI/UX (shared `@shared/*`, 100% i18n vi/en, Zero-Emoji, stable ID `inventory-<screen>-<element>[-<key>]`, route-driven state, drawer thay modal, bảng sticky có lọc/sắp xếp/tùy chỉnh cột/context menu); giữ 4 khuôn mẫu API, `ResponseKey`, DTO record, Entity Registry, RLS `tenant_id`; test PostgreSQL/Redis thật; không `.spec.ts`, không H2.

### 5.4. Liên kết đầu ra dự kiến (đường dẫn chưa tồn tại tại thời điểm viết)

- `RAW-S13-002`: `../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md` (TASK-761).
- `ANL-S13-002` (V1): `../02_analysis/02_ANL-S13-002_system_admin_workflows.md` — dùng BL-01, 02, 03, 11, 12, 18, 19 và GAP-01, 02, 03, 11, 13.
- `ANL-S13-003` (V2): `../02_analysis/03_ANL-S13-003_warehouse_admin_workflows.md` — dùng BL-02, 04, 05, 06, 07, 10, 11, 14, 18 và GAP-03, 04, 09, 13.
- `ANL-S13-004` (V3): `../02_analysis/04_ANL-S13-004_warehouse_operations_manager_workflows.md` — dùng BL-02, 03, 09, 10, 12, 13, 16, 17, 19 và GAP-01, 06, 07, 08, 09, 10, 11, 12.
- `ANL-S13-005` (V4): `../02_analysis/05_ANL-S13-005_warehouse_operations_staff_workflows.md` — dùng BL-03, 04, 05, 06, 07, 08, 09, 10, 13, 14, 15 và GAP-04, 05, 06, 07, 14.
- `ANL-S13-006`: `../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md` — dùng toàn bộ GAP, BL-03, 16, 17, 20 cho hành trình/UX/P0–P2.
- `CONF-S13-004`: `../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md` — chỉ chốt AC sau PM gate; không có trong TASK-762.

---

## 6. Nguồn và độ tin cậy

### 6.1. Nguồn đã mở thành công bằng WebFetch (ngày truy cập 2026-12-18)

| # | Sản phẩm | URL | Loại trang | Nội dung dùng |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Odoo | https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory.html | Tài liệu 18.0 | Danh mục chủ đề kho, vị trí, lô/serial, hạn dùng, putaway, removal, kiểm kê, luồng nhiều bước, kiện, mã vạch |
| 2 | Odoo | https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/shipping_receiving/removal_strategies.html | Tài liệu | 5 chiến lược xuất, cách đặt theo vị trí/nhóm, ưu tiên nhóm, điều kiện bật |
| 3 | Odoo | https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/shipping_receiving/removal_strategies/fefo.html | Tài liệu | FEFO theo Removal Date, liên hệ Expiration Date, cấu hình, ví dụ giữ lô |
| 4 | Odoo | https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/warehouses_storage/inventory_management/cycle_counts.html | Tài liệu | Kiểm kê theo khu vực, tần suất, ngày kế tiếp, nhóm theo vị trí/mã vạch |
| 5 | Odoo | https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/warehouses_storage/inventory_management/count_products.html | Tài liệu | Physical Inventory: On Hand, Counted, Difference, Apply, Reason, Moves History |
| 6 | Odoo | https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/shipping_receiving/daily_operations/putaway.html | Tài liệu | Quy tắc putaway, phạm vi, thứ tự ưu tiên, Last Used, Closest Location, tạo stock move |
| 7 | Odoo | https://www.odoo.com/documentation/18.0/applications/general/users/access_rights.html | Tài liệu | Access rights, groups, menus/views, record rules, superuser |
| 8 | ERPNext | https://docs.frappe.io/erpnext/stock | Tài liệu | Các nhóm Stock: Inventory Tracking, Item, Transactions, Reconciliation, Reports |
| 9 | ERPNext | https://docs.frappe.io/erpnext/stock/warehouse | Tài liệu | Cây Warehouse, Company, tài khoản kho |
| 10 | ERPNext | https://docs.frappe.io/erpnext/stock/stock-entry | Tài liệu | Material Receipt/Issue/Transfer/Manufacture/Repack |
| 11 | ERPNext | https://docs.frappe.io/erpnext/stock/purchase-receipt | Tài liệu | Nhận nhiều phiếu, over-receipt, serial/batch, Quality Inspection, Rejected Warehouse, trả hàng, immutable-ledger/stock-closing |
| 12 | ERPNext | https://docs.frappe.io/erpnext/stock/delivery-note | Tài liệu | Pick List, giao một phần, serial/batch, Stock Ledger Entry, sales return |
| 13 | ERPNext | https://docs.frappe.io/erpnext/stock/stock-reconciliation | Tài liệu | Kiểm kê định kỳ/cuối năm, định giá, chênh lệch, Scan Mode, tải mẫu |
| 14 | ERPNext | https://docs.frappe.io/erpnext/stock/batch | Tài liệu | Batch, expiry/shelf life, chọn FIFO/LIFO/Expiry, âm tồn batch |
| 15 | ERPNext | https://docs.frappe.io/erpnext/stock/serial-no | Tài liệu | Serial duy nhất, trạng thái, warranty, cấm âm tồn serial/batch |
| 16 | ERPNext | https://docs.frappe.io/erpnext/setting-up/users-and-permissions | Tài liệu | Roles, Role Profiles, module access, user permissions, giới hạn đăng nhập/IP |
| 17 | Zoho Inventory | https://www.zoho.com/inventory/features/ | Trang sản phẩm | Đa kho, bin, serial/batch, hạn dùng, picklist, pack/ship, transfer, barcode, báo cáo |
| 18 | Zoho Inventory | https://www.zoho.com/inventory/help/ | Trang trợ giúp | Nhóm chủ đề: inventory control, adjustments, serial/batch, barcode, warehouse, multi-warehouse, transfer, picklist, bin, labeling |
| 19 | InvenTree | https://docs.inventree.org/en/latest/ | Tài liệu | Lịch sử kho, stock item, vị trí, serialized, API |
| 20 | InvenTree | https://docs.inventree.org/en/latest/stock/ | Tài liệu | Trường Stock Item, cây vị trí, serial/batch/expiry, Last Stocktake, owner |
| 21 | InvenTree | https://docs.inventree.org/en/latest/stock/tracking/ | Tài liệu | Audit log người/thời gian/chi tiết, sự kiện, "Stock counted", điều chỉnh, lưu log |
| 22 | InvenTree | https://docs.inventree.org/en/latest/stock/owner/ | Tài liệu | Owner chỉ thông tin, roles kiểm soát truy cập, effective owner, API |
| 23 | Fishbowl | https://www.fishbowl.ai/features | Trang sản phẩm | Đa vị trí, lot/expiry, barcode, receiving/pick/pack/ship, cycle counting, reports |
| 24 | Cin7 Core | https://www.cin7.com/core/ | Trang sản phẩm | Đa kho, Standard/Advanced WMS, mua hàng, kits/BOM, batch/expiry, barcode, đơn, 70+ báo cáo, AI forecasting, reorder points |
| 25 | ShipHero | https://www.shiphero.com/warehouse-management-software/ | Trang sản phẩm | Mobile picking/packing, AI pick paths, light-directed, audio alerts, lot/expiry FEFO, mobile cycle counts, carrier labels, labor dashboards, SSO/MFA, connectors |
| 26 | Extensiv | https://www.extensiv.com/ | Trang chủ | 3PL WMS, inventory, receiving, packing, shipping, SmartScan, Integration Manager, reporting/labor analytics |
| 27 | MISA AMIS Kho | https://amis.misa.vn/amis-kho-hang/ | Trang sản phẩm | Đa kho, nhiều vị trí, nhập–xuất–điều chuyển–kiểm kê, lô/hạn dùng, mã vạch/QR, báo cáo |
| 28 | Sapo | https://www.sapo.vn/phan-mem-quan-ly-kho.html | Trang sản phẩm | Tồn theo chi nhánh, khu vực lưu trữ, nhập bằng quét mã, chuyển kho xem trước, kiểm hàng, báo cáo, cảnh báo, di động, đa kênh |
| 29 | Sapo | https://www.sapo.vn/ | Trang chủ | Tồn thời gian thực, tránh hết hàng/tồn đọng, cảnh báo sắp hết, phân quyền nhân viên mức chung |
| 30 | 1Office | https://1office.vn/quan-ly-kho-hang | Trang sản phẩm | Nhiều điểm chứa, tồn theo điểm/chi nhánh, nhập/xuất/chuyển, kiểm kê định kỳ, serial/lô hạn dùng, barcode, XNT, di động |
| 31 | 1Office | https://1office.vn/ | Trang chủ | Danh mục module, phân quyền đa tầng mức chung (no-code) |
| 32 | Haravan | https://www.haravan.com/pages/phan-mem-quan-ly-kho | Trang sản phẩm | Nhập hàng/trả hàng nhập, tự trừ tồn, điều chuyển có trạng thái, kiểm kho quét/nhập file/tự cân bằng, lô/HSD gợi ý, báo cáo, app quét |
| 33 | Haravan | https://www.haravan.com/ | Trang chủ | Đồng bộ tồn đa kênh (Shopee, Lazada, TikTok Shop, Tiki), tồn theo chi nhánh, nhập hàng/hoàn trả |

### 6.2. Nguồn không mở được / không sử dụng (không tính vào 12)

| Mục tiêu | URL | Kết quả | Xử lý |
| :--- | :--- | :--- | :--- |
| SAP EWM/SAP Business One | https://www.sap.com/products/erp/warehouse-management.html | HTTP 403 | Không đưa nhận định; ghi nhận chưa kiểm chứng |
| Oracle NetSuite Inventory/WMS | https://www.netsuite.com/portal/products/erp/inventory-management.shtml | HTTP 403 | Không đưa nhận định; ghi nhận chưa kiểm chứng |
| KiotViet | https://www.kiotviet.vn/; https://www.kiotviet.vn/phan-mem-quan-ly-kho/; https://help.kiotviet.vn/ | Trang chủ không nêu tính năng kho; đường dẫn tính năng 404; help center nhãn động | Không tính; cần khảo sát lại trong phiên khác |
| FAST Business | https://fastbusiness.vn/; https://fast.com.vn/ | Tên miền không phân giải; fast.com.vn là catalog kế toán/ERP chung, không thấy trang kho riêng | Không tính; chưa kiểm chứng |
| Tìm kiếm web | WebSearch trong phiên; DuckDuckGo HTML | WebSearch trả thông báo không có công cụ tìm kiếm trực tuyến; DuckDuckGo chặn xác minh | Không dùng tóm tắt WebSearch làm nguồn; mọi dữ kiện lấy từ WebFetch ở §6.1 |

Một số URL phỏng đoán khác trả 404 (ví dụ đường dẫn con của Odoo/Zoho) đã bị loại bỏ, không dùng làm nguồn.

### 6.3. Độ tin cậy và giới hạn

- **Đã kiểm chứng:** 33 trang chính thức ở §6.1, đọc ngày 2026-12-18; nội dung là tiếng Việt diễn giải lại, không sao chép nguyên văn.
- **Chưa kiểm chứng:** mức độ sâu quy trình của nhóm sản phẩm chỉ có trang marketing; giá bán, hiệu năng, chứng nhận bảo mật (ngoài câu chữ marketing của ShipHero), tính năng ẩn trong gói trả phí; sản phẩm SAP, NetSuite, KiotViet, FAST; trạng thái runtime Open-ERP trong phiên TASK-762.
- **Đánh giá của BA:** các nhận định phù hợp SME/khả thi monolith và thứ tự ưu tiên P0–P2 chỉ là đề xuất cho `ANL-S13-006`/`CONF-S13-004`; không phải cam kết hay chấp thuận.
- **Rủi ro nguồn:** trang web có thể thay đổi nội dung sau ngày truy cập; nếu dùng lại trong sprint sau cần mở lại và ghi ngày. Không có số liệu định lượng (thị phần, chi phí, thời gian triển khai) được đưa vào vì không kiểm chứng được.

---

## 7. Lịch sử phiên bản và bước tiếp

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-ba` | Khởi tạo `BENCH-S13-002`: mục tiêu/phương pháp; 12 sản phẩm (8 quốc tế + 4 Việt Nam) được kiểm chứng qua 33 URL bằng WebFetch; 20 bài học `BL-R4-01..20`; 15 khoảng trống `GAP-R4-01..15` và đề xuất ưu tiên cho `ANL-S13-002..006`/`CONF-S13-004` | Draft 0.1 — Ba nguồn, chờ PM gate; reviewer độc lập/khách hàng Pending |

- **Bước tiếp:** `sdlc-pm` gate `TASK-765`; sau khi đạt mới giao Architect `TASK-766`. Tài liệu này không chốt scope/AC và không tự chuyển `Approved`.
- **Trạng thái kiểm tra tài liệu:** `check-docs` chưa chạy được trong phiên TASK-762 do môi trường phiên không có công cụ shell; các link tương đối trong tài liệu đã được đối chiếu thủ công tới file hiện có. Các đường dẫn đầu ra dự kiến tại §5.4 ghi dạng mã, chưa tạo link để tránh link chết.
