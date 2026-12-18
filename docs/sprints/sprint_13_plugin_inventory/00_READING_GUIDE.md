# Sprint 13 Reading Guide — Plugin Quản Lý Kho, Xuất/Nhập Kho & Tồn Kho (`plugins/inventory`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | READ-S13-001 |
| Sprint | Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái | **PASS — READY FOR CUSTOMER ACCEPTANCE (2026-12-16)** — Sau 4 vòng lặp, `TR-S13-001` **4.4 Pass** (13 luồng, 198/198 bước, 0 Fail, 198 ảnh), `REV-S13-004` 1.0 **PASS cho P0** (đã đính chính NO-GO wf_5c6e898a-960); `BUG-365..376`/`REFACTOR-13`/`TASK-665` Verified/Done, `BUG-377` Medium Deferred (C1 có owner/đích). `REV-S13-001/002/003` và TR 4.0/4.1/4.2 Fail giữ nguyên lịch sử. `TASK-666` Blocked/environment **không tính gate P0**. Scope/AC `CONF-S13-001` 1.0 giữ nguyên; nghiệm thu Chủ dự án Pending (PM không tự ký). |
| Phiên bản | **1.5** (2026-12-16: mở scope delta theo yêu cầu trực tiếp người dùng — xem §9) |
| Điều phối / Cập nhật | AI BA & Coordinator Agent / PM cập nhật ID reservation §9 |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) |

---

## 1. Mục Tiêu Sprint 13

Xây dựng **Plugin Quản Lý Kho Hàng (`plugins/inventory`)** hoàn toàn độc lập, chuyên sâu về **Quản lý Kho, Xuất/Nhập Kho, Điều Chuyển, Kiểm Kê và Quản Trị Tồn Kho** trên nền tảng Open-ERP:
- Quản trị danh mục Kho / Vị trí lưu trữ (`Warehouse` -> `Zone` -> `Rack` -> `Bin/Location`), hàng hóa lưu kho (`Product/SKU`), Đa đơn vị tính (`Multi-UoM`), theo dõi Lô / Hạn sử dụng (`Lot/Batch` - `FEFO`) và số sê-ri (`Serial/IMEI`).
- Chuẩn hóa **Sổ cái Tồn kho Bất biến (`Stock Ledger Entry`)** kết hợp **Bảng tổng hợp Tồn kho tức thời (`Stock Balance`)** tách bạch 5 chỉ số (`On-Hand`, `Reserved`, `Available`, `In-Transit`, `Incoming`).
- Vận hành đầy đủ các luồng: **Nhập kho (`Inbound` + QC/Backorder)**, **Giữ hàng (`Stock Reservation` qua tham chiếu chứng từ tổng quát)** & **Xuất kho (`Outbound` FEFO/FIFO/Serial)**, **Chuyển kho nội bộ (`1-Step` & `2-Step In-Transit`)**, **Kiểm kê & Cân bằng kho (`Cycle Count / Stocktake`)**, **Điều chỉnh & Hủy sổ (`Immutable Reversal`)**, và **Thẻ kho / Báo cáo XNT / Cảnh báo định mức (`Min/Max/FEFO`)**.
- Cung cấp hợp đồng giao tiếp liên plugin chuẩn hóa (`PluginDataServiceGrpc` & Kafka Outbox Events) để các phân hệ nghiệp vụ bên ngoài tương lai (Mua hàng, Bán hàng, Nội bộ...) gọi giữ hàng và truy vấn tồn khả dụng mà không phụ thuộc chéo vào nội bộ `plugins/inventory`.
- Tận dụng trực tiếp **`plugins/document-template` (Sprint 16 — Ưu tiên làm trước Sprint 13)** cho toàn bộ **Thiết kế & Kết xuất biểu mẫu in Kho** (`Phiếu Nhập/Xuất/QC/Chuyển kho/Kiểm kê`, `Thẻ kho/XNT`), **In Tem nhãn mã vạch `Barcode/QR` khổ `mm`**, đóng dấu `Watermark`, mã `QR Verify` chống giả bản giấy trình ký, `Batch Print` gộp PDF và gửi Email `Phiếu Xuất trả NCC` qua Drawer `?drawer=doc-output` (không tự viết engine in/PDF nội bộ).
- Tuân thủ nghiêm ngặt ranh giới Core vs. Plugin, đăng ký Entity Registry, cô lập đa tenant (`tenant_id`), kiến trúc UI `@shared/*` (**Anti-Modal**, **Route-Driven State**, **Sticky Scroll Data View & Context Menu**, **Zero-Emoji**, **100% i18n**) và kiểm thử trên **PostgreSQL + Redis thật**.

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Bước | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `00` | `READ-S13-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, danh mục tệp, cổng xác nhận Sprint 13 | `1.3` | Active |
| `01` | `RAW-S13-001` | [01_RAW-S13-001_inventory_requirements.md](./01_raw_notes/01_RAW-S13-001_inventory_requirements.md) | Ghi chú yêu cầu gốc thuần Plugin Kho (`plugins/inventory`), phân vai, `DOA/SoD`, Lưu vết, Form Builder (`plugins/form`) & Kết xuất biểu mẫu/Tem nhãn (`plugins/document-template`) | `0.6` | Approved (Baseline) |
| `03` | `BENCH-S13-001` | [01_BENCH-S13-001_inventory_warehouse_benchmarks.md](./03_benchmarks/01_BENCH-S13-001_inventory_warehouse_benchmarks.md) | Đối sánh 10 hệ thống Quản lý Kho/ERP Quốc tế & Việt Nam (Odoo, ERPNext, SAP/NetSuite, Zoho, InvenTree, MISA, KiotViet, Sapo, 1Office, Haravan) + 12 bài học kiến trúc | `0.3` | Approved (Baseline) |
| `02` | `ANL-S13-001` | [01_ANL-S13-001_inventory_workflows.md](./02_analysis/01_ANL-S13-001_inventory_workflows.md) | Đặc tả chi tiết 9 luồng nghiệp vụ thuần Kho (`DOA/SoD`, Lưu vết 4 tầng, Form Builder & Kết xuất qua `document-template`), State Machine, `Stock Ledger` 5 chỉ số, `27 User Stories`, `BR-W01..W19`, 10 Edge Cases & chuẩn UI | `0.6` | Approved (Baseline) |
| `04` | `CONF-S13-001` | [01_CONF-S13-001_sprint_13_scope_and_ac.md](./04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) | Bộ 13 câu hỏi chốt nghiệp vụ Kho (`Q1`–`Q13`) & 23 Acceptance Criteria (`AC-01`..`AC-23`) | `1.0` | APPROVED 1.0 (2026-11-15) |
| `05` | `SOL-S13-001`, `ADR-S13-001..004` | [05_solutions/01_SOL-S13-001_inventory_solution.md](./05_solutions/01_SOL-S13-001_inventory_solution.md) + 4 ADR | Phương án, trade-off, 4 quyết định kiến trúc (tenant/plugin, ledger/concurrency, cross-plugin/printing, reservation release không ghi ledger 0-qty) | `0.1` | Design Ready — `Self-reviewed`, gate reviewer độc lập `Pending` (2026-12-15); `ADR-S13-004` bổ sung sau bug G5 |
| `06` | `DES-ARCH/DB/API/UI-S13-001`, `TRACE-S13-001` | [06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md](./06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md) · [db](./06_designs/db/01_DES-DB-S13-001_inventory_schema.md) · [api](./06_designs/api/01_DES-API-S13-001_inventory_api.md) · [ui](./06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) · [trace](./06_designs/01_TRACE-S13-001_ac_traceability.md) | Contract DB (DDL), API (endpoint/DTO/enum/error), UI (route/stable ID/i18n); **DES-UI 0.4** (lịch sử rework 1) + **DES-UI 0.5 (2026-12-16, rework 2)**: chuỗi flex/chiều cao host→data view→scroll→footer, sticky đo bằng cuộn thật, mobile 390×844 (tab/bảng/badge/safe-area), density 12px, route deep-link số nhiều, FEFO/FIFO `labelKey` + strategy URL, ngôn ngữ thị giác đối chứng S05/S07; **DES-API 0.4 giữ nguyên, không đổi contract** | UI `0.5`; API `0.4`; DB/ARCH/TRACE `0.1` | Design Ready — `Self-reviewed`, gate reviewer độc lập `Pending`; **0.5 là thiết kế mục tiêu, chưa code/chưa QA** (TR 3.1 bị ghi đè) |
| `07` | `FEAT-75`, `TASK-652..664`, `BUG-341..355`, `REFACTOR-12` (lịch sử) · **rework 2: BUG-365..372, REFACTOR-13, TASK-665/666** | [07_items/00_HANDOFF-S13-BE.md](./07_items/00_HANDOFF-S13-BE.md) · [00_HANDOFF-S13-REWORK2.md](./07_items/00_HANDOFF-S13-REWORK2.md) · item riêng từng cái | Code backend `plugins/inventory` (P0) + UI rework 1 + **rework 2: chuỗi flex/chiều cao, sticky, mobile, nowrap/badge, safe-area, FEFO/FIFO labelKey + strategy URL, route số nhiều, visual language §11.9** | `DES-UI` **0.5** (trước code) | **Rework 2 In Review**: Developer đã sửa/build (EXIT 0, i18n 338 key, static 0 lỗi), 9 item `BUG-365..372`/`REFACTOR-13` In Review chờ QA; `TASK-666` Blocked chờ xác nhận môi trường. TR 3.1/REV-S13-002 chỉ là lịch sử |
| `08` | `TP-S13-001`, **`TR-S13-001`** | [08_testing/01_TP-S13-001_inventory_test_plan.md](./08_testing/01_TP-S13-001_inventory_test_plan.md) **3.0** · [08_testing/01_TR-S13-001_inventory_acceptance.md](./08_testing/01_TR-S13-001_inventory_acceptance.md) | **Một TR canonical duy nhất**: 1.0/1.1/2.0/2.1/3.0/3.1 giữ lịch sử; rework 2 đang ghi **bản 4.0** — 12 luồng FL-01..12 + FL-13 đo thị giác, ảnh từng bước + ảnh đối chứng nhúng TR; backend 25/0/0, API 46 PASS/0 FAIL | `4.3` | **Pass — QA có kết quả 13 luồng/198 bước/0 Fail, 198 ảnh**; 4.0/4.1/4.2 Fail giữ lịch sử; backend 25/0/0, API 46/0 |
| `09` | `REV-S13-001` (lịch sử), `REV-S13-002` (rework 1, lịch sử), **`REV-S13-003` (rework 2)** | [09_review/01_REV-S13-001_inventory_closure.md](./09_review/01_REV-S13-001_inventory_closure.md) · [09_review/02_REV-S13-002_inventory_rework_gate.md](./09_review/02_REV-S13-002_inventory_rework_gate.md) · [09_review/03_REV-S13-003_inventory_rework2_gate.md](./09_review/03_REV-S13-003_inventory_rework2_gate.md) | `REV-S13-001`/`002` giữ nguyên lịch sử, không ghi đè; `REV-S13-003` đối soát TR **4.0 Fail** + DoD rework 2 | `1.0` / `1.0` / `0.1` / `1.0` | `REV-S13-003` NOT PASS giữ lịch sử; **`REV-S13-004` 1.0 PASS cho P0**. `TASK-666` Blocked/environment không tính gate P0; khách hàng Pending |

---

## 3. Liên Kết Phụ Thuộc Hệ Thống & Các Sprint Trước

| Hệ thống / Sprint | Vai trò đối với `plugins/inventory` | Ràng buộc tích hợp |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC chức năng + Data Scope theo Kho / Chi nhánh | Mọi truy vấn và mutation bắt buộc lọc `tenant_id` từ JWT context; đăng ký entity tại [Entity Registry](../../system/entity_registry/README.md) |
| **Plugin `organization`** | Cây Chi nhánh / Phòng ban (`branch_id`, `department_id`) | Kho trực thuộc Chi nhánh; hỗ trợ chuyển kho liên chi nhánh |
| **Plugin `catalog`** | Master Data dùng chung (Nhóm hàng, Đơn vị tính `UoM`, Lý do xuất/nhập) | Liên kết liên plugin qua `PluginDataServiceGrpc` hoặc sự kiện Kafka (cấm gọi REST trực tiếp từ plugin khác) |
| **Plugin `employee`** | Nhân sự Thủ kho, Người đề nghị xuất nội bộ, Thành viên Hội đồng kiểm kê | Mapping `employee_id` chuẩn hóa thay cho text tự do |
| **Plugin `form` (Sprint 08)** | Tùy biến biểu mẫu Kho (`Warehouse/Bin`, `SKU`, `Phiếu Nhập/QC`, `Xuất/Giữ hàng`, `Chuyển kho`, `Kiểm kê`) theo Tenant, Chi nhánh (`branch_id`) & Kho qua 32 loại trường + `GRID` công thức + `SIGNATURE` | Bảo vệ `System Locked Core Fields`; lưu `custom_fields_data` (`JSONB`) kèm `form_version` qua Entity Registry |
| **Plugin `workflow` (Sprint 08)** | Phê duyệt nhiều cấp cho Phiếu đề nghị nhập/xuất/chuyển/kiểm kê vượt ngưỡng | Tái sử dụng Workflow Engine thay vì tự viết luồng duyệt riêng |
| **Plugin `in-app-notification`** | Cảnh báo tồn kho dưới `Min`, hàng cận hạn `FEFO`, phiếu chờ xác nhận nhận hàng | Gửi notification bất đồng bộ qua Event Hub / Outbox |
| **Plugin `document-template` (Sprint 16 — Ưu tiên trước Sprint 13)** | Kết xuất & in Phiếu Nhập/Xuất/QC/Chuyển kho/Kiểm kê (`PDF/DOCX/XLSX`), **Tem mã vạch `Barcode/QR`** (`mm`), đóng dấu `Watermark` nháp/bản sao, `QR Verify` & Gửi Email trả NCC | Giao tiếp qua `PluginDataServiceGrpc` / Kafka & nhúng Drawer `Print & Email` — xem [Sprint 16 Reading Guide](../sprint_16_plugin_document_template/00_READING_GUIDE.md) |
| **Các Plugin Nghiệp vụ Tương lai** *(Mua hàng, Bán hàng, Nội bộ...)* | Tách biệt hoàn toàn khỏi Sprint 13; khi triển khai sẽ gọi vào `inventory` qua gRPC/Kafka thông qua tham chiếu tổng quát (`reference_type`, `reference_id`) | `plugins/inventory` đứng độc lập hoàn toàn |

---

## 4. Bảng Kiểm Tra Xác Nhận (Confirmation Gate Checklist)

> [!IMPORTANT]
> Theo quy trình SDLC 9 bước của Open-ERP, nghiêm cấm chuyển sang Bước 05 (`05_solutions/`) hoặc viết mã nguồn khi **Confirmation Checklist** dưới đây chưa được Khách hàng phê duyệt rõ ràng.

| Hạng mục | Mô tả kiểm tra | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| `RAW-S13-001` | Yêu cầu gốc thuần Plugin Kho (`plugins/inventory`) + `DOA/SoD`, Lưu vết 4 tầng, Form Builder & Document Template (S16) | Approved (1.0) | Đã chốt ngày 2026-11-15 |
| `BENCH-S13-001` | Phân tích 10 đối thủ WMS/IMS Quốc tế & VN + 12 bài học kiến trúc | Approved (1.0) | Đã chốt ngày 2026-11-15 |
| `ANL-S13-001` | Hoàn thiện 9 luồng nghiệp vụ thuần Kho (`DOA/SoD`, Lưu vết 4 tầng, Form Builder `plugins/form` & In/Email qua `plugins/document-template`) & `BR-W01..W19` | Approved (1.0) | Đã chốt ngày 2026-11-15 |
| `CONF-S13-001` | Khách hàng review và chốt `Q1`–`Q13` & ký duyệt `AC-01`..`AC-23` | APPROVED 1.0 | Đã ký chốt 13/13 câu hỏi bởi Chủ dự án (2026-11-15) — Mở Bước 05 (`SOL`) |

---

## 5. Danh Mục ID Đã Reserve (PM giữ quyền cấp)

> Reservation là cấp số toàn repo, **không reset theo sprint**, không tái sử dụng. Reservation không phải trạng thái item; trạng thái nằm tại file item riêng trong `07_items/`.

| Nhóm ID | Khoảng đã reserve cho Sprint 13 | Mục đích | Trạng thái |
| :--- | :--- | :--- | :--- |
| `FEAT-75` | 1 | Feature tổng `plugins/inventory` (FEAT dẫn link task con, không tự Done) | Reserved |
| `TASK-652` … `TASK-663` | 12 | Task triển khai backend/UI/item chi tiết Sprint 13 | Reserved |
| `BUG-341` … `BUG-347` | 7 | Bug đã xử lý trong Sprint 13; QA retest Pass tại `TR-S13-001` 2.1 (lịch sử, giữ nguyên) | Đã dùng |
| `BUG-348` | 1 | **Vi** i18n tiếng Việt mất dấu trong `plugins/inventory` (web + backend resource + UI); owner `sdlc-developer` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-349` | 1 | Giao diện inventory không đồng nhất với các sprint khác (control native, chrome trùng, CSS override, layout); owner `sdlc-developer` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-350` | 1 | `TR-S13-001` v2.1 thiếu ảnh từng bước cho mọi luồng; owner `sdlc-qa` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-351` | 1 | Raw i18n key/placeholder `{count}`/`{total}` và `inventory.section.title` ở footer/sidebar; owner `sdlc-developer` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-352` | 1 | Issue picking UI thiếu `line_id`/API `GET /issues/{id}/lines`; owner `sdlc-developer` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-353` | 1 | Nhiều endpoint phân trang trả `total_items=0`/`total_pages=0`; owner `sdlc-developer` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-354` | 1 | DTO API thiếu field UI hiển thị (cột trắng/audit rỗng/transfer/period/stock-card/XNT/bin); owner `sdlc-architect` + `sdlc-developer` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-355` | 1 | Unlock period UI không gửi `checker_user_id`; backend bỏ qua SoD khi null; owner `sdlc-architect` + `sdlc-developer` | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `BUG-356` … `BUG-364` | 9 | Defect QA phát hiện ở TR-S13-001 3.0, PM cấp ID sau retest 3.1 (drawer detail, post xuất kho, aging, view_card, q stock, filter status, console 400, audit PATCH, sku_code kiểm kê) | Đã dùng — Resolved/Done 2026-12-16 |
| `REFACTOR-11` | 1 | Refactor nhỏ nếu phát sinh trong phạm vi đã duyệt | Reserved |
| `REFACTOR-12` | 1 | Chuẩn hóa toàn bộ UI inventory theo `@shared`/pattern các sprint (rework) | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `TASK-664` | 1 | QA chạy lại toàn bộ luồng Dual-Mode với ảnh từng bước trên dữ liệu thật | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `REV-S13-002` | 1 | Review/gate DoD rework Sprint 13 (tách khỏi `REV-S13-001` lịch sử) | Đã dùng — Done/Resolved 2026-12-16 (TR-S13-001 3.1) |
| `TR-S13-001` | 1 | **Một TR canonical duy nhất** của Sprint 13, cập nhật version qua mỗi lần chạy (rework dùng lại cùng ID) | Đang dùng — v3.1 bị Chủ dự án bác bỏ; bản mới 4.0 đang thực hiện |
| `BUG-365` … `BUG-371` | 7 | Defect chẩn đoán được ở rework 2 (bố cục/mobile/badge/safe-area/i18n enum/route/touch) | Đã dùng — **In Review** (code xong, chờ QA) |
| `BUG-372` | 1 | Ngôn ngữ thị giác đối chứng (title/nav/tab/density/footer/badge/drawer) từ workflow kiểm chứng độc lập | Đã dùng — **In Review** |
| `BUG-373` … `BUG-376` | 4 | Defect High QA TR 4.0: mobile context menu, vùng cuộn 45→0, kiểm kê 20/36 dòng, drawer button bị chặn | Đã dùng — **Verified/Done** (TR 4.3) |
| `BUG-377` | 1 | Defect Medium touch/font (phần plugin đạt, font nút Core C1) | Đã dùng — **Deferred** (owner Core/shared, backlog C1) |
| `BUG-378` | 1 | Reservation còn lại (giữ nguyên, không dùng cho đợt này) | Reserved |
| `BUG-379` | 1 | Ngữ cảnh kho bị mất khi nhập/xuất/chuyển/kiểm kê — AC-24 | Đã dùng — **Verified/Done** (TR 4.5; §9.1) — dòng cũ ghi Open đã lỗi thời |
| `BUG-380` | 1 | UUID thô và ngày giờ ISO — AC-26(a)(b)(d) | Đã dùng — **Verified/Done** (TR 4.5) — dòng cũ ghi Open đã lỗi thời |
| `BUG-381` | 1 | Toast dưới chân bảng — AC-27 | Đã dùng — **Verified/Done** (TR 4.5; warning live Not Run) — dòng cũ ghi Open đã lỗi thời |
| `BUG-382` | 1 | Dòng nghiệp vụ nhập tay mã SKU — AC-28 | Đã dùng — **Verified/Done** (TR 4.5) — dòng cũ ghi Open đã lỗi thời |
| `TASK-667` | 1 | Stepper 1-2-3 + `?step=` — AC-26(c) | Đã dùng — **Verified/Done** (TR 4.5) — dòng cũ ghi Open đã lỗi thời |
| `TASK-668` | 1 | Nhiều vai nghiệp vụ thật — AC-25 | Đã dùng — **Done** (IAM 3 role, TR 4.6/4.7) — dòng cũ ghi Open đã lỗi thời |
| `TASK-669` | 1 | QA retest AC-24..AC-28 + TR canonical | Đã dùng — **Done** (TR 4.5→4.7) — dòng cũ ghi Open đã lỗi thời |
| `TASK-670` | 1 | Guide + TEMPLATE multi-role/UX | Đã dùng — **Done (Self-reviewed)** — guide **1.2**, TEMPLATE **1.2** |
| `BUG-383` | 1 | Báo cáo Aging trùng `#id` dòng — AC-18 | Đã dùng — **Verified/Done** (TR 4.7: 70/70 ID duy nhất) |
| `BUG-384` | 1 | Footer inventory lệch `app-pagination`, lặp tổng bản ghi — AC-29 | Đã dùng — **Open/Medium** (ý 1, 2026-12-16) |
| `BUG-385` | 1 | Nhất quán action row, aria-label, ẩn 3 mục disable — AC-32 | Đã dùng — **Open/Medium** (ý 4) |
| `TASK-671` | 1 | Shared pagination `totalId`/`showTotal` (owner Core/shared) — AC-29 | Đã dùng — **Open/Medium** |
| `TASK-672` | 1 | Inventory 10 screen thành submenu — AC-31 | Đã dùng — **Open/Medium** |
| `TASK-673` | 1 | Core settings menu children, bỏ dedupe plugin_key — AC-31 (owner Core) | Đã dùng — **Blocked** chờ owner Core |
| `TASK-674` | 1 | Ô lô/HSD/serial + min/max/safety_stock — AC-33 | Đã dùng — **Open/Medium** |
| `TASK-675` | 1 | Picker warehouse/SKU/user unlock + lý do; bỏ UUID random — AC-33 | Đã dùng — **Open/Medium** |
| `FEAT-76` | 1 | Kho lạnh/shelf-life/cảnh báo hết hạn — CONF-S13-003 | Đã dùng — **Blocked** chờ approval khách hàng; dẫn TASK-676/677/678 |
| `TASK-676` / `677` / `678` | 3 | DB/API additive · UI thuộc tính · quét định kỳ + notification/AC-16 | Đã dùng — **Blocked** theo FEAT-76 |
| `TASK-679` | 1 | QA retest AC-29..33 → TR 4.8 + guide 1.3 | Đã dùng — **Open/High** |
| `TASK-680` / `681` / `682` | 3 | Backlog: document-template footer · shared toast · fallback bàn phím | Đã dùng — **Backlog/Low** |
| `TASK-683` | 1 | Blocked contract catalog gRPC/read-view cho UoM/category/partner | Đã dùng — **Blocked** (Core/catalog) |
| `TASK-684` | 1 | SharpButton input ariaLabel forward tới nút native (owner Core/shared) — AC-32 | Đã dùng — **Open/Medium** |
| `TASK-685` | 1 | Blocked contract IAM user-directory cho user-picker mở kỳ — AC-33(d) | Đã dùng — **Blocked** (Core/IAM) |
| `TASK-686` | 1 | UI-manifest backend forward children/icon/itemId — AC-31 | Đã dùng — **Open/High** (block submenu) |
| `TASK-687` | 1 | Shared section-nav itemId + bind [attr.id] — AC-31 | Đã dùng — **Open/High** |
| `BUG-688` | 1 | Back/Forward URL bỏ drawer nhưng drawer vẫn mở — AC-19 | Đã dùng — **Open/Medium** (lỗi có sẵn) |
| `REFACTOR-13` | 1 | Chuẩn hóa data view/layout inventory theo pattern sprint đối chứng (rework 2) | Đã dùng — **In Review** |
| `TASK-665` | 1 | QA chạy lại toàn bộ luồng Dual-Mode có ảnh đối chứng sau rework 2 | Đã dùng — **Done** (TR 4.3) |
| `TASK-666` | 1 | Xác nhận môi trường Chủ dự án đang xem (inventory chỉ cài ở DB QA, vắng mặt trong `openerp_dev`) | Đã dùng — **Blocked**, chờ xác nhận |
| `REV-S13-003` | 1 | Gate DoD rework 2 (không ghi đè `REV-S13-002` lịch sử) | Reserved |

Các ID lịch sử (`FEAT-01`…`FEAT-74`, `TASK-01`…`TASK-651`, `BUG-001`…`BUG-340`, `REFACTOR-01`…`REFACTOR-10`) giữ nguyên, không đụng vào. Khi hủy reservation, ghi `Cancelled` tại bảng này, không cấp lại số cũ.

## 6. Quyết Định PM Về Mức Triển Khai (2026-12-15)

Theo [TRACE-S13-001 §2](./06_designs/01_TRACE-S13-001_ac_traceability.md), PM **xác nhận phân rã P0/P1/P2** dưới đây là sequencing triển khai nội bộ; **không đổi scope/AC** đã `APPROVED 1.0` của `CONF-S13-001`. Đây là quyết định PM, không phải xác nhận khách hàng cho thay đổi cam kết.

| Hạng mục | Đích backlog | Owner | Điều kiện nối lại | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| `AC-16` (notification end-to-end) | Sprint kế / backlog | PM + QA | Có fixture `in-app-notification` + kịch bản QA | Backlog |
| `AC-17` (workflow callback), `AC-21` (workflow DOA + Drawer 3 tab) | Sprint kế | PM | Workflow callback + slot drawer sẵn; PM xác nhận | Backlog |
| `AC-22` (dynamic form 3 tầng) | Sprint kế | PM | `api_form_response_v` ổn định | Backlog |
| `AC-23` (in/email qua document-template) | Sau S16 GA | PM | Slot `op-doctpl-output-drawer` GA + checklist S16 | Backlog |
| P2 (FIFO theo lô, mobile offline hardening, aging nâng cao) | Backlog | PM | PM mở sprint mới | Backlog |
| **C1** — Core host chrome: nút thu gọn `28x28`, link sidebar `32px`, user menu `26px` (`SectionNavComponent`) | Backlog Core/shared UI | Core/shared UI owner | Rule touch `>=40px` áp dụng cho host shell | Carry-over (ngoài `plugins/inventory`) |
| **C2** — raw key `inventory.section.title` tại `nav#settings-layout-nav-2` của Core | **Xử lý trong rework 2026-12-15** (BUG-351): chuyển `title_key` manifest sang `PLUGIN_INVENTORY_TITLE` + Core dictionary 13 locale web/mobile | `sdlc-developer` | QA xác nhận 0 raw key toàn document; manifest QA DB dùng key mới | QA retest Pass tại TR-S13-001 3.1 (`DES-UI` 0.2 §8.3) |
| **C3** — pagination placeholder `{count}`/`{total}` chưa interpolate | **Xử lý trong rework 2026-12-15** (BUG-351): plugin dictionary `COMMON_*` đồng bộ param Core + sửa binding footer | `sdlc-developer` | QA xác nhận footer/pagination hiển thị số thật | QA retest Pass tại TR-S13-001 3.1 (`DES-UI` 0.2 §8.2) |
| F5/Back/Forward, Context Menu bấm thật, warehouse-screen ID, scheduler expiry, Core projection `warehouse_ids`, Mobile Ionic `inventory-m-*`, XLSX/cột Giá vốn/bảng reservation/Dispatch-Receive UI | Sprint kế / backlog | PM (+ Core cho `warehouse_ids`) | QA script/kịch bản sẵn; PM mở sprint mới | Not Run / To Do |

Mọi AC P1/P2/C1–C3 ở danh sách trên **không** được đánh `Done` hay QA `Pass` trong Sprint 13; nếu phần nào được code để chừa hook thì item vẫn ghi rõ phạm vi đã làm và phần còn thiếu. C1 vẫn là trách nhiệm Core/shared (ngoài `plugins/inventory`); **C2/C3 được xử lý trong rework 2026-12-15** theo DES-UI 0.2 và chỉ chuyển Pass khi QA xác nhận trên runtime mới (xem `TR-S13-001` version mới, không ghi đè 2.1 lịch sử).

## 7. Yêu Cầu Làm Lại Sprint 13 (2026-12-15, nguồn: người dùng trong phiên chính)

Người dùng đánh giá Sprint 13 **chưa đạt** và yêu cầu làm lại kỹ: (a) giao diện plugin inventory chưa đồng nhất với các sprint khác (catalog/employee/attendance/workflow/office-webapp, shared `@shared/*`); (b) tiếng Việt đang không có dấu; (c) TR phải đủ **tất cả các luồng**, mỗi luồng đủ **ảnh từng bước test**. PM đã chẩn đoán lại baseline và ghi item riêng:

| Vấn đề chẩn đoán | Item | Mức | Hướng xử lý |
| :--- | :--- | :--- | :--- |
| `vi.json` web 316/320 giá trị ASCII không dấu; resource backend 316/321 ASCII; ảnh cũ xác nhận UI mất dấu | [BUG-348](./07_items/BUG-348_inventory_vi_i18n_missing_diacritics.md) | High | Viết lại toàn bộ tiếng Việt có dấu (web + backend resource đồng bộ), rebuild bundle |
| Control native thay vì `app-sharp-input/select/button/toggle`; chrome trùng `inventory-topbar`/`app-language-switcher` với Core; CSS override phình control; layout/mobile lệch chuẩn | [BUG-349](./07_items/BUG-349_inventory_ui_inconsistent_shared_components.md), [REFACTOR-12](./07_items/REFACTOR-12_inventory_ui_standardization_shared_sprints.md) | High | Cập nhật DES-UI 0.2; rework UI dùng shared components/layout nhất quán, responsive đúng |
| Footer/pagination hiển thị `{count}`/`{total}` thô; sidebar Core hiển thị raw key `inventory.section.title` | [BUG-351](./07_items/BUG-351_inventory_raw_pagination_and_title_key.md) | High | Align param Core `{total}`/`{total_pages}` + key title có trong Core dictionary/plugin manifest, xóa raw key |
| TR v2.1 chỉ có 2 ảnh rỗng dữ liệu, nhiều flow không có ảnh từng bước/browser thật | [BUG-350](./07_items/BUG-350_tr_s13_incomplete_flow_screenshots.md), [TASK-664](./07_items/TASK-664_inventory_full_flow_qa_per_step_evidence.md) | High | QA chạy lại toàn bộ luồng Dual-Mode trên dữ liệu thật, cập nhật duy nhất `TR-S13-001` version mới, nhúng toàn bộ ảnh từng bước |
| Luồng xuất kho từ UI không có `line_id`: `GET /issues/{id}` không trả lines, thiếu `GET /issues/{id}/lines` | [BUG-352](./07_items/BUG-352_inventory_issue_lines_pick_flow.md) | High | DES-API 0.3 bổ sung endpoint lines; Developer sửa backend + UI tải lines trước khi pick, test PG/Redis thật |
| Nhiều endpoint phân trang hardcode `total_items=0`, `total_pages=0` (receipts/issues/transfers/stocktakes/stock/reports/period/audit) | [BUG-353](./07_items/BUG-353_inventory_pagination_total_items_zero.md) | High | DES-API 0.3 yêu cầu count thật; Developer sửa toàn bộ list paged + test >1 trang; audit `pageThrough` đọc hết |
| DTO backend thiếu field UI đang hiển thị (mã/tên kho, SKU, tồn, chuyển kho, thẻ kho, XNT, kỳ, kiểm kê, audit) → cột trắng/audit rỗng | [BUG-354](./07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) | High | DES-API 0.3 bổ sung enrichment additive + audit contract; Developer sửa DTO/mapper/UI/service config/i18n; test PG/Redis thật |
| Unlock kỳ trên UI không gửi `checker_user_id`; `SodGuard` bỏ qua khi checker null → vi phạm SoD AC-21 | [BUG-355](./07_items/BUG-355_inventory_unlock_period_sod_checker.md) | High | DES-API 0.3 bắt buộc checker + SoD; DES-UI bổ sung input checker stable ID; Developer sửa backend/UI/test, QA kiểm cả trường hợp thiếu/trùng/hợp lệ |

> Không thay đổi `CONF-S13-001` 1.0 (`Q1`–`Q13`, `AC-01`–`AC-23`). Yêu cầu của Chủ dự án là tiêu chí nghiệm thu bổ sung cho AC-18/AC-19/AC-20 (đồng nhất UI, tiếng Việt có dấu, bằng chứng ảnh từng bước mọi luồng); PM không tự ký thay khách hàng. Gate 09 đã đóng lại 2026-12-16 theo `REV-S13-002` **PASS**: QA retest thật Pass trong phạm vi P0, 0 item Critical/High mở; phần P1/P2/To Do giữ `Not Run`/carry-over có owner.

## 8. Yêu Cầu Làm Lại Lần 2 (2026-12-16 — ghi đè PASS trước đó)

| Trường | Giá trị |
| :--- | :--- |
| Nguồn | Chủ dự án trong phiên chính 2026-12-16: "giao diện sprint 13 hoàn toàn chưa đạt. test và làm lại cho kỹ vào" — **ghi đè** đánh giá `TR-S13-001` 3.1 / `REV-S13-002` 1.0. |
| Tư thế PM | Không bảo vệ kết quả cũ, không nói "đã pass rồi". `TR-S13-001` 3.1, 196 ảnh và `REV-S13-002` 1.0 bị coi là **bằng chứng vô hiệu** về trải nghiệm thực tế; giữ nguyên trong lịch sử để đối chiếu, không ghi đè. |
| Phạm vi | Sửa lỗi/chuẩn hóa trong scope đã duyệt `CONF-S13-001` 1.0 (AC-18/19/20: giao diện, i18n, bằng chứng). **Không đổi scope/AC**; nếu phát hiện cần đổi cam kết, BA ghi rõ phần đổi và xin xác nhận riêng — PM không tự ký. |
| Quy trình | Chẩn đoán browser thật + đối chứng sprint chuẩn (Desktop `1440×1000`, Mobile `390×844`) → PM cấp item `BUG-365..372`/`REFACTOR-13`/`TASK-665` → Architect cập nhật `DES-UI` (và `DES-API` nếu cần) **trước khi code** → Developer sửa/build → QA chạy lại toàn bộ luồng, **một TR canonical** `TR-S13-001` version mới, ảnh từng bước + ảnh đối chứng nhúng TR → PM `REV-S13-003`. |
| Kiểm chứng bắt buộc | Mô tả bằng ngôn ngữ nhìn thấy được (bố cục/chiều cao/khoảng trắng/font/tiêu đề/nav/sidebar/toolbar/drawer/safe-area), không chỉ grep "0 native control"; 2 màn hình đối chứng cùng viewport; raw key/dấu tiếng Việt bằng mắt + DOM; ảnh TR cũ chụp sai route/vùng trống phải ghi rõ vô hiệu. |
| Git | Không commit/push khi chưa có chỉ thị riêng của Chủ dự án (lần này chưa yêu cầu). |

### 8.1. Item đã mở (PM cấp ID, chờ thiết kế trước code)

| ID | Vấn đề chẩn đoán được | Mức | Trạng thái | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| [BUG-365](./07_items/BUG-365_inventory_data_view_not_filling_viewport.md) | Desktop: bảng `1158×218` trong viewport `1000`, footer dừng ở `y=522`, ~478px trống; TR 3.1 vẫn đánh Pass vì assertion không đo bố cục | High | In Review | `evidence/diagnosis-2026-12-16/inventory-stock-desktop.png`; `.tmp/s13-ui-diagnosis-metrics.json` |
| [BUG-366](./07_items/BUG-366_inventory_mobile_header_scrolls_away_and_table_clipped.md) | Mobile: sidebar full-width `390×218`, tab `972/374` bị cắt, bảng `679px` vượt khung, header cuộn đi (`-206px`), safe-area `0px` | High | In Review | `evidence/diagnosis-2026-12-16/inventory-stock-mobile.png`; metrics |
| [BUG-367](./07_items/BUG-367_inventory_table_cells_wrap_badges_break_lines.md) | Ô/badge gập dòng: `<td>` thiếu `whitespace-nowrap` với width cố định; catalog đối chứng có | High | In Review | ảnh chẩn đoán mobile + `inventory-data-view.component.html:150` |
| [BUG-368](./07_items/BUG-368_inventory_missing_safe_area_and_drawer_density.md) | Thiếu `env(safe-area-inset-*)`/`viewport-fit=cover`; drawer thừa padding so với high-density | Medium | In Review | metrics `safeArea`; `styles.css:1-55` |
| [BUG-369](./07_items/BUG-369_inventory_raw_fefo_fifo_label_and_local_strategy_state.md) | Option FEFO/FIFO dùng `label` thô thay `labelKey`; strategy không vào URL; fallback ID `unknown-<index>` | Medium | In Review | `inventory-list-screen.component.ts:195-199,589-595` |
| [REFACTOR-13](./07_items/REFACTOR-13_inventory_data_view_height_and_layout_alignment.md) | Chuỗi chiều cao `host → data view` thiếu `flex-1 min-h-0`; blocks BUG-365/366/367 | High | In Review | `inventory-list-screen.component.html:5-35`; đối chứng catalog |
| [BUG-370](./07_items/BUG-370_inventory_singular_route_falls_back_to_stock.md) | Deep-link `/warehouse` âm thầm mở `Tồn kho`; script QA cũ assert URL bằng `includes()` lỏng | Medium | In Review | `route-warehouse-*.png`; `inventory-plugin-shell.component.ts` |
| [BUG-371](./07_items/BUG-371_inventory_mobile_untagged_small_touch_targets.md) | Mobile: nút thu gọn `28×28` và 2 nhãn filter `15px` không có `id` (phần Core là C1 carry-over) | Medium | In Review | metrics `under40Count=3` |
| [TASK-665](./07_items/TASK-665_inventory_rework2_full_flow_qa_comparison.md) | QA lại toàn bộ luồng Dual-Mode, ảnh từng bước + ảnh đối chứng trong **một TR canonical** bản mới | High | **Done** — TR 4.4 Pass 198/198 | — |
| [TASK-666](./07_items/TASK-666_xac_nhan_moi_truong_cai_inventory.md) | `inventory` chỉ ACTIVE trong `openerp_qa_s13`; **không có** trong `openerp_dev` — cần xác nhận môi trường Chủ dự án đang xem | High | **Blocked** (chờ xác nhận) | `tenant_plugins` query; `comparison-*-*.png` |
| [BUG-372](./07_items/BUG-372_inventory_visual_density_vs_accepted_sprints.md) | Lệch ngôn ngữ thị giác: title/nav, tab strip, row density, footer, badge, drawer so với S05/S07/S02 (workflow độc lập `wf_c205d2f7-330`) | High | In Review | ảnh TR cũ + đối chứng S05/S07; QA xác nhận lại |
| [BUG-373](./07_items/BUG-373_inventory_mobile_context_menu_unclickable.md) | Mobile: nút "Thao tác nhanh" (⋮) không mở menu / bị sticky thead chặn click | High | **Verified/Done** | TR 4.0 FL-01/02/08 mobile; Dev đã mitigate §11.10.1 |
| [BUG-374](./07_items/BUG-374_inventory_mobile_stock_scroll_region_collapses.md) | Mobile: vùng cuộn Tồn kho chỉ 45px, thu viewport 720px thì 0px | High | **Verified/Done** | FL-13 visual metrics; mobile min-height 30vh |
| [BUG-375](./07_items/BUG-375_inventory_stocktake_counts_only_first_page.md) | Kiểm kê mù chỉ tải 20/36 dòng; lưu đếm ghi 0 cho các dòng còn lại | High | **Verified/Done** | TR 4.0 FL-06; pageThrough mọi dòng |
| [BUG-376](./07_items/BUG-376_inventory_mobile_drawer_footer_button_blocked.md) | Mobile: nút footer drawer bị chặn không bấm được | High | **Verified/Done** | TR 4.0 mobile; overlay pointer-events |
| [BUG-377](./07_items/BUG-377_inventory_mobile_touch_labels_and_button_font.md) | Mobile: nhãn/touch target và font nút lệch chuẩn | Medium | **Deferred** (C1, owner/đích backlog) | TR 4.3: plugin-owned đạt, font 16px là nút Core |

> **Hiệu chỉnh quan trọng về ảnh TR cũ:** QA chẩn đoán xác nhận ảnh `FL-01-step-01-mo-danh-muc-kho-desktop.png` là **ảnh thật, đúng viewport `1440×1000`, đúng màn "Danh mục kho"** — KHÔNG giả tạo, KHÔNG chụp sai route. Điều vô hiệu là **cách QA cũ assert route** (script đi `/warehouse`, chỉ đúng màn sau khi bấm tab; assertion `includes()` khớp cả `/warehouses`) và việc TR vẫn đánh Pass dù ảnh đã thể hiện badge gập dòng + nửa dưới trống. Không được viết ngược lại trong TR mới.
>
> **Lưu ý về đối chứng:** catalog/employee/office-webapp hiện **không được cài trong tenant QA** (`evidence/diagnosis-2026-12-16/comparison-*-desktop.png` hiển thị "Plugin không khả dụng"); PM dùng thêm màn Core host live `/settings/roles`, `/settings/plugins` và ảnh lịch sử S05/S07/S12 có ghi chú rõ "không phải runtime hiện tại". Một số ảnh lịch sử không đúng tên kích thước (`desktop-catalog-1400px.png` thật `1309×848`, `excel-365-mobile.png` thật `780×1688` @2x) — QA phải ghi số đo thực tế.
>
> **Lưu ý về thuộc tính chung của host:** font `16/12/10px`, `border-radius=0`, nền `#f5f5f5` và khoảng trống dưới nội dung giống nhau giữa inventory và Core host (`comparison-core-roles-desktop.png` còn trống 722px). Đây KHÔNG phải lỗi riêng inventory. Lỗi riêng: badge gập dòng (7 ô desktop/28 ô mobile), tab cắt `972/374`, bảng `545px` trong khung `372px` mobile, header/footer cuộn đi `-206px`, route `/warehouse` nhầm màn, touch target thiếu id. i18n/emoji/console sạch — không phải lỗi i18n đại trà.

Cập nhật thiết kế (`DES-UI` bản mới) và trạng thái item sẽ được ghi tiếp sau khi Architect/QA trả kết quả; chưa có gate PASS mới.

---

## 9. Yêu cầu đổi scope/AC 2026-12-16 (PM mở — chưa đóng gate)

| Trường | Giá trị |
| :--- | :--- |
| Nguồn thay đổi | **Yêu cầu trực tiếp của người dùng trong phiên chính 2026-12-16** (5 vấn đề: mất ngữ cảnh kho; chỉ một vai admin; giao diện lộ UUID/ngày ISO/không stepper; thông báo ở cuối màn hình; không có picker danh mục hàng hóa). PM chuyển thành `AC-24`..`AC-28`, không giả lập phê duyệt khách hàng |
| Baseline | `CONF-S13-001` **1.0** (APPROVED 2026-11-15) giữ nguyên; HEAD `f5bbe582` + working tree rework 4; `TR-S13-001` 4.4 là verdict hiện hành trước đợt này |
| Người quyết định | Chủ dự án/người dùng trực tiếp 2026-12-16; PM ghi nhận và cấp ID. Reviewer độc lập **Pending**; KHÔNG tự ký approval/QA |
| Delta / thiết kế | `04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md` (bản 1.0) · `06_designs/ui/01_DES-UI-S13-001_inventory_ui.md` **0.6** — thiết kế phải xong trước khi code |
| Item | `BUG-379` (kho), `BUG-380` (UUID/ngày), `BUG-381` (toast), `BUG-382` (SKU picker), `TASK-667` (stepper), `TASK-668` (multi-role), `TASK-669` (QA retest/TR), `TASK-670` (guide/template) |
| Trình tự | BA → PM reserve ID/index → Architect (DES-UI 0.6) → Developer (code + build) → QA (**một TR canonical** bản mới, ảnh before/after) → PM guide v1.1 + TEMPLATE + DoD. Không nhảy cóc, không tạo TR thứ hai |
| Môi trường retest | Infra `openerp-postgres-primary`/`openerp-redis` đang chạy; backend `:8088`, web `:4200`, CDP `:9223`; DB `openerp_qa_s13`, tenant `42b58388-17a7-4258-8f57-e36d98477c09`. Không khởi động lại, không xóa/reset DB |
| Git | Không commit/push khi chưa có chỉ thị riêng của người dùng cho đợt này |

> **Quyết định PM 2026-12-16 về stable ID (một bộ canonical):** chọn bộ trong [`DES-UI-S13-001` 0.6 §14.7](./06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) — `inventory-<prefix>-warehouse-context`, `-warehouse-picker`, `-line-warehouse-<lineId>`, `-stepper`/`-step-<n>`, `inventory-toast-{success|error|warning}`, `-sku-picker-<lineId>`. Các biến thể tương đương trong `CONF-S13-002` 1.0 (`-header-warehouse`, `-row-warehouse-`, `-stepper-step-<n>`, `inventory-toast`, `-sku-option-<skuCode>`) được coi là **alias lịch sử**, không dùng trong code/script QA. Transfer dùng 2 band `-warehouse-context` riêng cho from/to. PM là một writer của quyết định này; BA/Architect/Developer/QA bám bộ canonical.

### 9.1. Kết quả đối soát scope delta (PM, 2026-12-16)

| Hạng mục | Kết quả thật | Ghi chú |
| :--- | :--- | :--- |
| CONF / DES | `CONF-S13-002` 1.0 (Owner-directed, KHÔNG approval khách hàng) · `DES-UI-S13-001` **0.6** §14 (Self-reviewed) | Baseline `CONF-S13-001` 1.0 giữ nguyên; DES-API 0.4 |
| Code | BUG-379/380/381/382 + TASK-667 đã triển khai, build EXIT 0, backend 27/0/0 (Dev) | HEAD thực tế `453e9017` (rework 4 đã commit) + working tree scope delta; artifact runtime được PM xác nhận giữ |
| QA | `TR-S13-001` **4.5** — AC-24 Pass · AC-25 **Blocked** · AC-26(a/b/c/d) Pass · AC-27 Pass · AC-28 Pass; 41/41 bước browser Pass; backend QA đếm **26/0/0**; 41 ảnh after + 12 ảnh before nhúng TR | Backend redeploy PID 13328 (infra không restart); `main.js` md5 `09fbaa1c…`, `styles.css` `f2cb46c5…` |
| Item | BUG-379/380/382, TASK-667 **Verified/Done**; BUG-381 **Verified/Done**; TASK-669 **Done**; TASK-670 **Done (Self-reviewed)** | TASK-668 (AC-25) **Blocked** — Core/IAM; TASK-666 **Blocked**/environment; BUG-377 Deferred/C1 |
| Guide / template | `UG-S13-INV-001` **1.2** (27 bước desktop + 4 mobile, ảnh UI mới từ TR 4.6/4.7, bốn vai có ảnh thật) · `TEMPLATE.md` **1.2** | Bản 1.0/1.1 giữ trong lịch sử guide; không còn ảnh baseline TR 4.4 trong §3 |
| Vai trò (A) | 3 role tenant qua IAM REST API: `INV_WAREHOUSE_STAFF` (9 perm), `INV_CHECKER` (7), `INV_ACCOUNTANT` (6); script `inventory-iam-roles-seed.mjs` 49 Pass/0 Fail | AC-25 Blocked → **Pass**; 4.7 bổ sung `warehouse:read` cho Checker/Accountant để hết 403 |
| Full-flow (B) | TR **4.6**: 54 bước (27+27) chạy lại 10 luồng theo vai thật; 2 bước Fail Aging → `BUG-383` High | TR **4.7**: BUG-383 Verified/Done, 20/20 + 70/70 ID duy nhất cả 2 mode, 0 console.error/overflow, 16 ảnh after nhúng TR |
| Gate | **Không đóng Sprint**: `TASK-666` High Blocked/environment, `BUG-377` Medium Deferred; reviewer độc lập/khách hàng Pending | PM không tự ký; AC-25 đã xong, không còn High do scope delta |

### 9.2. Yêu cầu thứ ba 2026-12-16 (footer/toast/submenu/action/nghiệp vụ/danh mục)

| Trường | Giá trị |
| :--- | :--- |
| Nguồn | Yêu cầu trực tiếp người dùng 2026-12-16 (6 ý) + brief khảo sát 5 agent doordinator gửi cùng ngày với path:line và quyết định chốt. PM không hỏi lại các điểm đã chốt |
| Baseline | TR-S13-001 **4.7**, guide **1.2**, TEMPLATE **1.2**, DES-UI **0.6**, CONF-S13-002 **1.0**; HEAD `453e9017` + working tree; web :4200/backend :8088/DB `openerp_qa_s13` |
| Version tiếp | `CONF-S13-002` → **2.0** (AC-29..33, UI/nhập liệu trong scope) · `CONF-S13-003` **1.0** (kho lạnh/shelf-life/cảnh báo; approval Pending) · `DES-UI` → **0.7** · `DES-DB/API-S13-002` **0.1** Draft/Proposed · TR → **4.8** · guide/TEMPLATE → **1.3** |
| Item | `BUG-384/385`, `TASK-671..675`, `FEAT-76` + `TASK-676..678`, `TASK-679`, backlog `TASK-680..682`, blocked `TASK-683` |
| Quyết định đã chốt | Footer dùng `app-pagination` + input `totalId/showTotal`; toast inventory plugin-owned giữ nguyên; submenu 10 screen + Core children (tab strip giữ deep-link); click record = chi tiết, tác vụ phụ context menu/3 chấm, 3 mục disable ẩn hẳn; mô hình nghiệp vụ mới mở CONF-S13-003 và **chưa được code** khi chưa duyệt; UoM/category/partner chờ gRPC/read-view, không REST |
| Gate | Thiết kế Draft/Proposed trước code; chỉ code các ý trong scope đã chốt. `FEAT-76` Blocked tới khi khách hàng duyệt. Không đóng Sprint khi còn High/Blocked; không sign-off thay QA/khách hàng; không commit/push |

> Đây là bổ sung cam kết mới, không phải đánh giá lại kết quả cũ. Mọi AC mới chỉ Pass khi có bằng chứng app thật trong TR canonical bản mới; item `High` chưa đóng thì không đóng Sprint.

