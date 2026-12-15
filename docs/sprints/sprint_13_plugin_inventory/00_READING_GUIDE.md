# Sprint 13 Reading Guide — Plugin Quản Lý Kho, Xuất/Nhập Kho & Tồn Kho (`plugins/inventory`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | READ-S13-001 |
| Sprint | Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái | **CLOSED 2026-12-15** — Scope `Q1`–`Q13` & `23 AC` đã chốt; bước 05–09 hoàn tất; `REV-S13-001` 1.0 CLOSED (carry-over có owner tại §6) |
| Phiên bản | 1.1 |
| Điều phối / Cập nhật | AI BA & Coordinator Agent |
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
| `00` | `READ-S13-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, danh mục tệp, cổng xác nhận Sprint 13 | `1.0` | Active |
| `01` | `RAW-S13-001` | [01_RAW-S13-001_inventory_requirements.md](./01_raw_notes/01_RAW-S13-001_inventory_requirements.md) | Ghi chú yêu cầu gốc thuần Plugin Kho (`plugins/inventory`), phân vai, `DOA/SoD`, Lưu vết, Form Builder (`plugins/form`) & Kết xuất biểu mẫu/Tem nhãn (`plugins/document-template`) | `0.6` | Approved (Baseline) |
| `03` | `BENCH-S13-001` | [01_BENCH-S13-001_inventory_warehouse_benchmarks.md](./03_benchmarks/01_BENCH-S13-001_inventory_warehouse_benchmarks.md) | Đối sánh 10 hệ thống Quản lý Kho/ERP Quốc tế & Việt Nam (Odoo, ERPNext, SAP/NetSuite, Zoho, InvenTree, MISA, KiotViet, Sapo, 1Office, Haravan) + 12 bài học kiến trúc | `0.3` | Approved (Baseline) |
| `02` | `ANL-S13-001` | [01_ANL-S13-001_inventory_workflows.md](./02_analysis/01_ANL-S13-001_inventory_workflows.md) | Đặc tả chi tiết 9 luồng nghiệp vụ thuần Kho (`DOA/SoD`, Lưu vết 4 tầng, Form Builder & Kết xuất qua `document-template`), State Machine, `Stock Ledger` 5 chỉ số, `27 User Stories`, `BR-W01..W19`, 10 Edge Cases & chuẩn UI | `0.6` | Approved (Baseline) |
| `04` | `CONF-S13-001` | [01_CONF-S13-001_sprint_13_scope_and_ac.md](./04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) | Bộ 13 câu hỏi chốt nghiệp vụ Kho (`Q1`–`Q13`) & 23 Acceptance Criteria (`AC-01`..`AC-23`) | `1.0` | APPROVED 1.0 (2026-11-15) |
| `05` | `SOL-S13-001`, `ADR-S13-001..004` | [05_solutions/01_SOL-S13-001_inventory_solution.md](./05_solutions/01_SOL-S13-001_inventory_solution.md) + 4 ADR | Phương án, trade-off, 4 quyết định kiến trúc (tenant/plugin, ledger/concurrency, cross-plugin/printing, reservation release không ghi ledger 0-qty) | `0.1` | Design Ready — `Self-reviewed`, gate reviewer độc lập `Pending` (2026-12-15); `ADR-S13-004` bổ sung sau bug G5 |
| `06` | `DES-ARCH/DB/API/UI-S13-001`, `TRACE-S13-001` | [06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md](./06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md) · [db](./06_designs/db/01_DES-DB-S13-001_inventory_schema.md) · [api](./06_designs/api/01_DES-API-S13-001_inventory_api.md) · [ui](./06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) · [trace](./06_designs/01_TRACE-S13-001_ac_traceability.md) | Contract DB (DDL), API (endpoint/DTO/enum/error), UI (route/stable ID/i18n), ma trận 23 AC → P0/P1/P2 | `0.1` | Design Ready — `Self-reviewed`, gate reviewer độc lập `Pending` (2026-12-15) |
| `07` | `FEAT-75`, `TASK-652..661`, `BUG-341` | [07_items/00_HANDOFF-S13-BE.md](./07_items/00_HANDOFF-S13-BE.md) · item riêng từng cái | Code backend `plugins/inventory` (P0) + UI `plugins/inventory/web` (partial) | — | In Review / Testing — 11 test backend PASS; UI build PASS; không item nào Done (2026-12-15) |
| `08` | `TP-S13-001`, **`TR-S13-001`** | [08_testing/01_TP-S13-001_inventory_test_plan.md](./08_testing/01_TP-S13-001_inventory_test_plan.md) · [08_testing/01_TR-S13-001_inventory_acceptance.md](./08_testing/01_TR-S13-001_inventory_acceptance.md) | **Một TR canonical duy nhất**: 21 test PASS trên PG/Redis thật; Dual-Mode Desktop/Mobile Pass với ảnh nhúng; carry-over C1–C3/P1 có owner | `2.1` | Ready for Closure — 44 dòng AC: Pass 31 / Fail 0 / Not Run 13 / Blocked 0 (2026-12-15) |
| `09` | `REV-S13-001` | [09_review/01_REV-S13-001_inventory_closure.md](./09_review/01_REV-S13-001_inventory_closure.md) | DoD gate PM; 0 Critical/High mở; QA verdict + nghiệm thu từ chỉ thị Chủ dự án | `1.0` | **CLOSED 2026-12-15** — carry-over có owner/đích tại §3 & reading guide §6 |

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
| `BUG-341` … `BUG-347` | 7 | Bug đã xử lý trong Sprint 13; QA retest Pass tại `TR-S13-001` 2.1, PM đối soát Done 2026-12-15 | Đã dùng |
| `REFACTOR-11` | 1 | Refactor nhỏ nếu phát sinh trong phạm vi đã duyệt | Reserved |
| `TR-S13-001` | 1 | **Một TR canonical duy nhất** của Sprint 13, cập nhật version qua mỗi lần chạy | Reserved |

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
| **C2** — raw key `inventory.section.title` tại `nav#settings-layout-nav-2` của Core | Backlog Core/shared UI | Core/shared UI owner | Core dictionary nạp `title_key` từ manifest plugin | Carry-over (ngoài `plugins/inventory`) |
| **C3** — pagination placeholder `{count}`/`{total}` chưa interpolate | Backlog Core/shared i18n | Core/shared i18n owner | `@shared/components/pagination` truyền `total`/`total_pages` đúng key | Carry-over (component lõi dùng chung) |
| F5/Back/Forward, Context Menu bấm thật, warehouse-screen ID, scheduler expiry, Core projection `warehouse_ids`, Mobile Ionic `inventory-m-*`, XLSX/cột Giá vốn/bảng reservation/Dispatch-Receive UI | Sprint kế / backlog | PM (+ Core cho `warehouse_ids`) | QA script/kịch bản sẵn; PM mở sprint mới | Not Run / To Do |

Mọi AC P1/P2/C1–C3 ở danh sách trên **không** được đánh `Done` hay QA `Pass` trong Sprint 13; nếu phần nào được code để chừa hook thì item vẫn ghi rõ phạm vi đã làm và phần còn thiếu. C1–C3 là trách nhiệm Core/shared, không phải AC Fail của `plugins/inventory` (xem `TR-S13-001` 2.1 §phân loại ownership).
