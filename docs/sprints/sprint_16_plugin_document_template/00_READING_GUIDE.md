# Sprint 16 Reading Guide — Plugin Thiết Kế & Kết Xuất Tài Liệu, Mẫu In, Trình Ký & Gửi Email (`plugins/document-template`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | READ-S16-001 |
| Sprint | Sprint 16 — `sprint_16_plugin_document_template` (**Ưu tiên triển khai trước Sprint 13, 14, 15**) |
| Trạng thái | **Pending Revision** — `OPENQ-S16-001` 1.0 đã chốt 14 quyết định; gói Bước 05–06 cần Architect cập nhật (Mục 6) rồi mới trình duyệt Gate Design Ready |
| Phiên bản | 1.2 |
| Điều phối / Cập nhật | Solution Architect & Coordinator Agent (2026-11-27) |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) |

---

## 1. Mục Tiêu & Vị Trí Chiến Lược (Ưu Tiên Trước Sprint 13, 14, 15)

Xây dựng **Plugin Thiết Kế & Kết Xuất Tài Liệu (`plugins/document-template`)** làm **hạ tầng nền tảng ngang (Horizontal Document Generation & Distribution Engine)** dùng chung cho toàn bộ hệ sinh thái Open-ERP.

> [!IMPORTANT]
> **Thứ tự ưu tiên triển khai**: **Sprint 16 (`plugins/document-template`) được ưu tiên thực hiện trước Sprint 13 (`plugins/inventory`), Sprint 14 (`plugins/crm`) và Sprint 15 (`plugins/purchasing`)** cùng với `plugins/form` & `plugins/workflow` (Sprint 08) và `plugins/office-webapp` (Sprint 12). Khi các phân hệ Kho, Khách hàng/Bán hàng và Mua hàng đi vào vận hành, toàn bộ phiếu nhập/xuất, báo giá, hợp đồng, đơn mua hàng và email gửi đối tác/khách hàng sẽ gọi thống nhất vào `plugins/document-template` mà không phải tự viết engine in ấn hay gửi file riêng lẻ.

Năng lực cốt lõi của `plugins/document-template`:
1. **Kết hợp Dữ liệu Đa nguồn**: Tự động đọc schema & cây biến trộn (`Merge Fields`) từ **Trường lõi (`Entity Registry`)**, **32 loại Trường động (`custom_fields_data` JSONB, bảng lặp `GRID`, ảnh `IMAGE_UPLOAD`, chữ ký `SIGNATURE`)** của `plugins/form`, và **Lịch sử / Chữ ký Duyệt** của `plugins/workflow`.
2. **Thiết kế Mẫu Đa Chế độ (`Dual-Mode Designer`)**: Upload/soạn trực tiếp file **`.docx` / `.xlsx` / `.html`** (liên kết `plugins/office-webapp`) kết hợp **Visual Print & Label Studio** (A4/A5, cuộn nhiệt `K80/K58`, Tem nhãn `Barcode 1D / QR`).
3. **Kế thừa 3 Tầng (`System Default -> Tenant Override -> Branch Override`)**: Mỗi Tenant và từng Chi nhánh (`branch_id` thuộc `org-structure`) tùy biến logo, thông tin pháp nhân, điều khoản, ngôn ngữ (`vi/en`) và phiên bản mẫu (`template_version`).
4. **Kết xuất File, In Ra Ký & Chống Giả Mạo**: Xuất `PDF`, `DOCX`, `XLSX`, `HTML`; nhúng khối chữ ký chuẩn VN, chữ ký ảnh/chữ ký duyệt, **Watermark trạng thái** (`BẢN NHÁP`, `CHỜ DUYỆT`, `ĐÃ HỦY`, `BẢN SAO LẦN N`) và **QR Code xác thực bản gốc** khi in ra ký giấy.
5. **Trộn & Gửi Email Cho Đối Tác / Khách Hàng (`Mail-Merge`) + In Hàng Loạt (`Batch Print`)**: Gửi email HTML kèm file đính kèm (thủ công hoặc tự động sau bước duyệt `workflow`), in gộp PDF nhiều chứng từ trong 1 lệnh hoặc nén `.zip` qua hàng đợi Kafka.
6. **Phê duyệt (`DOA / SoD`) & Lưu vết 4 Tầng (`SHA-256` & `Reprint Copy Log`) + UI chuẩn ERP**: `@shared/*` Sticky Scroll Table + Context Menu chuột phải, Anti-Modal, Route-Driven State, 100% i18n, Zero-Emoji.

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Thứ tự | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :---: | :--- |
| `00.01` | `READ-S16-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, mức ưu tiên trước S13–S15, phụ thuộc liên plugin, cổng gate & danh mục ID | `1.2` | Active |
| `01.01` | `RAW-S16-001` | [01_RAW-S16-001_document_template_requirements.md](./01_raw_notes/01_RAW-S16-001_document_template_requirements.md) | Yêu cầu gốc từ Khách hàng, 10 trụ cột thiết kế & kết xuất file, phân vai & ràng buộc | `0.1` | Approved (Baseline) |
| `03.01` | `BENCH-S16-001` | [01_BENCH-S16-001_document_template_benchmarks.md](./03_benchmarks/01_BENCH-S16-001_document_template_benchmarks.md) | Đối sánh 10 hệ thống thiết kế mẫu in/document generation + 12 bài học kiến trúc | `0.1` | Approved (Baseline) |
| `02.01` | `ANL-S16-001` | [01_ANL-S16-001_document_template_workflows.md](./02_analysis/01_ANL-S16-001_document_template_workflows.md) | Kiến trúc lõi, 9 luồng nghiệp vụ, `BR-D01..D18`, `10 Edge Cases`, `26 User Stories` & chuẩn UI | `0.1` | Approved (Baseline) |
| `04.01` | `CONF-S16-001` | [01_CONF-S16-001_sprint_16_scope_and_ac.md](./04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | Bộ 12 câu hỏi chốt (`Q1`–`Q12`), Scope In/Out & 22 Acceptance Criteria (`AC-01`..`AC-22`) | `1.0` | APPROVED 1.0 (2026-11-15) |
| `04.02` | `OPENQ-S16-001` | [02_OPENQ-S16-001_pre_solution_gap_analysis.md](./04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) | Đối chiếu gói 00–06 với 14 quyết định của Chủ dự án, phát hiện `F-01`..`F-10` và danh sách việc Architect/BA phải sửa trước Gate Design Ready | `1.0` | **APPROVED 1.0** (2026-11-27) |
| `05.01` | `SOL-S16-001` | [01_SOL-S16-001_document_template_architecture.md](./05_solutions/01_SOL-S16-001_document_template_architecture.md) | Giải pháp tổng thể 7 phân hệ, hiện trạng repo vs đề xuất, phân tích rủi ro & AC mapping | `0.1` | In Review (Self-reviewed) |
| `05.02` | `ADR-S16-001` | [02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md](./05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) | Dual Render Engine (Gotenberg + OpenHTMLToPDF fallback, POI RunCoalescer/RowShifter, `num2words_vi`, `VietQR`, ZXing) | `0.1` | In Review (Self-reviewed) |
| `05.03` | `ADR-S16-002` | [03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md](./05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) | Kế thừa 3 tầng + Redis, `UnifiedMergeContext` 5 lớp, `GrpcPageThroughHelper`, `form_version`, hợp đồng S13–S15 | `0.1` | In Review (Self-reviewed) |
| `05.04` | `ADR-S16-003` | [04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md](./05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) | Watermark Matrix, Atomic Print Counter, Reprint Override `SoD`, QR Verify HMAC, 4-Layer Audit, MinIO Signed URL | `0.1` | In Review (Self-reviewed) |
| `05.05` | `ADR-S16-004` | [05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md](./05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) | Mail-Merge Outbox (AES-256-GCM SMTP, Workflow Auto, Resend) & Batch PDF/ZIP (PDFBox Duplex Padding, Kafka + Fallback) | `0.1` | In Review (Self-reviewed) |
| `05.06` | `PLAN-S16-001` | [06_PLAN-S16-001_sprint_16_delivery_direction.md](./05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) | Lộ trình triển khai 7 mốc `M0`–`M6` làm cơ sở phân rã Bước 07 | `0.1` | In Review (Self-reviewed) |
| `06.01` | `DES-ARCH-S16-001` | [01_DES-ARCH-S16-001_components_and_flows.md](./06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) | Cấu trúc module repo, `plugin.json` v2.0, 6 Sequence Diagrams, Consumer Contract S13–S15 | `0.1` | In Review (Self-reviewed) |
| `06.02` | `DES-DB-S16-001` | [01_DES-DB-S16-001_document_template_schema.md](./06_designs/db/01_DES-DB-S16-001_document_template_schema.md) | ERD 15 bảng (`V1.0.0`), RLS, Trigger append-only, 14 System Seeded Templates (`V1.0.1`), Entity Registry | `0.1` | In Review (Self-reviewed) |
| `06.03` | `DES-API-S16-001` | [01_DES-API-S16-001_document_template_api.md](./06_designs/api/01_DES-API-S16-001_document_template_api.md) | 9 nhóm API theo 4 khuôn mẫu `api_standards.md`, 14 Java/TS Enums, `ResponseKey`, `ErrorCode` | `0.1` | In Review (Self-reviewed) |
| `06.04` | `DES-UI-S16-001` | [01_DES-UI-S16-001_document_template_ui.md](./06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) | Route-Driven UI, 4 Sticky Scroll Tables + Context Menu, Dual-Mode Studio + `office-webapp`, `<op-doctpl-output-drawer>`, Mobile Ionic | `0.1` | In Review (Self-reviewed) |
| `06.05` | `TRACE-S16-001` | [01_TRACE-S16-001_requirements_traceability.md](./06_designs/01_TRACE-S16-001_requirements_traceability.md) | Ma trận truy vết 22/22 AC, 12 Q, 18 BR, 10 EC, 26 US tới thiết kế & test dự kiến | `0.1` | In Review (Self-reviewed) |
| `06.06` | `HANDOFF-S16-001` | [02_HANDOFF-S16-001_design_to_dev_handoff.md](./06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) | Bàn giao gói thiết kế sang Gate Design Ready & Bước 07 | `0.1` | Pending Revision (đã ghi quyết định cuối tại Mục 4) |
| `07` | `FEAT/TASK-*` | Chưa tạo *(Mở sau Gate Design Ready)* | Phân rã item lập trình & mã nguồn `plugins/document-template/` | — | Locked (Pending Design Ready) |
| `08` | `QA-S16-*` | Chưa tạo | Dual-Mode Browser Testing (Desktop & Mobile) + Backend Integration Test | — | Locked |
| `09` | `REV-S16-*` | Chưa tạo | Nghiệm thu Sprint DoD Gate | — | Locked |

---

## 3. Liên Kết Phụ Thuộc Hệ Thống & Các Sprint Khác

| Hệ thống / Sprint | Vai trò đối với `plugins/document-template` | Ràng buộc tích hợp |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC 12 quyền `doctpl:*`, MinIO Object Storage / Local fallback, Entity Registry, `PublicDocumentVerifyResource` | Lọc nghiêm ngặt `tenant_id`; đăng ký entity tại [Entity Registry](../../system/entity_registry/README.md); đọc dữ liệu liên plugin qua `PluginDataServiceGrpc` (`pageThrough`) |
| **Plugin `org-structure`** | Chi nhánh (`branch_id` — `plg_organization_branches`), Logo/Con dấu/Thông tin pháp nhân làm ngữ cảnh trộn & phân giải mẫu 3 tầng | Liên kết qua `PluginDataServiceGrpc` (`pageThrough`) |
| **Plugin `catalog`** | Nhóm tài liệu, Tiền tệ, Đơn vị tính, Ngôn ngữ mẫu in | Liên kết qua `PluginDataServiceGrpc` (`pageThrough`) |
| **Plugin `employee`** | Chữ ký ảnh nhân sự, Họ tên/Chức vụ người lập & người phê duyệt (`plg_employee_profiles`) | Mapping `employee_id` chuẩn hóa |
| **Plugin `form` (Sprint 08)** | Nguồn Schema động (`32` loại trường, `GRID`, `IMAGE_UPLOAD`, `SIGNATURE`) & `answers` (`JSONB`) để tự động sinh Cây biến trộn + form tham số kết xuất — xem [Sprint 08 Reading Guide](../sprint_08_plugin_form_workflow/00_READING_GUIDE.md) | Đọc schema đúng `form_version` qua `PluginDataServiceGrpc` (`form.version.list`) |
| **Plugin `workflow` (Sprint 08)** | Cung cấp `Approval History` + người duyệt; duyệt Publish mẫu & Reprint Override (`SoD` via `InternalWorkflowProxyResource`); kích hoạt auto-render PDF & gửi Email sau `workflow.instance.completed` (`APPROVED`) | Giao tiếp qua `PluginDataServiceGrpc`, Core Workflow Proxy & Event Hub |
| **Plugin `office-webapp` (Sprint 12)** | Cho phép mở và chỉnh sửa trực tiếp file mẫu `.docx` / `.xlsx` ngay trên trình duyệt bằng `<op-office-webapp-app>` kèm DOM events chèn thẻ `{{field}}` — xem [Sprint 12 Reading Guide](../sprint_12_office_webapp/00_READING_GUIDE.md) | Mở bằng Nested Route / Split-View không cần tải về sửa thủ công |
| **Plugin `in-app-notification`** | Thông báo khi lệnh Xuất/In hàng loạt (`Batch ZIP/PDF`) hoàn tất hoặc Email gửi đối tác bị lỗi bounce | Event Hub bất đồng bộ (`doctpl.batch.completed`, `doctpl.email.failed`) |
| **Sprint 13, 14, 15 (`inventory`, `crm`, `purchasing`)** | Các plugin tiêu thụ trực tiếp (`Consumers`) sử dụng Bộ mẫu chuẩn, `MergeDataSourceDescriptor` & `<op-doctpl-output-drawer>` (`core.document.print-actions`) | [Sprint 13](../sprint_13_plugin_inventory/00_READING_GUIDE.md) · [Sprint 14](../sprint_14_plugin_crm/00_READING_GUIDE.md) · [Sprint 15](../sprint_15_plugin_purchasing/00_READING_GUIDE.md) |

---

## 4. Bảng Kiểm Tra Gate Sprint 16 (Gate Separation)

> [!IMPORTANT]
> Theo quy trình SDLC 9 bước, mỗi cổng Gate được ghi nhận độc lập: chỉ được tách `07_items/` và lập trình khi **Gate Design Ready (`SOL/ADR/DES`)** được Chủ dự án phê duyệt.

| Gate | Trạng thái | Người quyết định | Nguồn / Phiên bản / Ngày |
| :--- | :--- | :--- | :--- |
| `RAW-S16-001` / `BENCH-S16-001` / `ANL-S16-001` | Approved (Baseline) | BA & Chủ dự án | Bản `0.1` chốt ngày 2026-11-15 |
| Scope Approval (`CONF-S16-001`) | APPROVED 1.0 | Chủ dự án | [CONF-S16-001](./04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.0 (2026-11-15) |
| Design Ready (`SOL-S16-001`, `ADR-S16-001..004`, `DES-ARCH/DB/API/UI-S16-001`) | **Pending Revision** — chờ Architect cập nhật theo `OPENQ-S16-001` 1.0 | Chủ dự án | `05_solutions/` & `06_designs/` bản `0.1` (2026-11-27) lệch 4 quyết định + thiếu 1 quyết định; xem [OPENQ-S16-001](./04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) Mục 6 |
| Implementation (`07_items/` & code) | Locked (Pending Design Ready) | PM / Developer | Chưa tách item |
| QA Sign-off (`08_testing/`) | Locked | QA | Chưa có |
| PM DoD & Customer Acceptance (`09_review/`) | Locked | PM / Khách hàng | Chưa có |

---

## 5. Danh Mục ID & Reservation Sprint 16

| TYPE / ID | File / Trạng thái cấp số | Owner | Ghi chú |
| :--- | :--- | :--- | :--- |
| `READ-S16-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) — Used (`1.1`) | BA / Coordinator | Bản đồ đọc Sprint 16 |
| `RAW-S16-001` | [01_RAW-S16-001_document_template_requirements.md](./01_raw_notes/01_RAW-S16-001_document_template_requirements.md) — Used (`0.1`) | BA | Yêu cầu gốc |
| `ANL-S16-001` | [01_ANL-S16-001_document_template_workflows.md](./02_analysis/01_ANL-S16-001_document_template_workflows.md) — Used (`0.1`) | BA | Phân tích nghiệp vụ |
| `BENCH-S16-001` | [01_BENCH-S16-001_document_template_benchmarks.md](./03_benchmarks/01_BENCH-S16-001_document_template_benchmarks.md) — Used (`0.1`) | BA | Đối chuẩn 10 hệ thống |
| `CONF-S16-001` | [01_CONF-S16-001_sprint_16_scope_and_ac.md](./04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) — Used (`1.0`) | BA + Chủ dự án | Scope & 22 AC |
| `OPENQ-S16-001` | [02_OPENQ-S16-001_pre_solution_gap_analysis.md](./04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) — Used (`1.0`, APPROVED) | Coordinator / Architect | Phân tích gói 00–06 & biên bản chốt 14 quyết định |
| `SOL-S16-001` | [01_SOL-S16-001_document_template_architecture.md](./05_solutions/01_SOL-S16-001_document_template_architecture.md) — Used (`0.1`) | Architect | Giải pháp tổng thể |
| `ADR-S16-001` | [02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md](./05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) — Used (`0.1`) | Architect | Dual Render Engine & VN PDF |
| `ADR-S16-002` | [03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md](./05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) — Used (`0.1`) | Architect | 3-Tier & Unified Merge Context |
| `ADR-S16-003` | [04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md](./05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) — Used (`0.1`) | Architect | Paper Security, QR & 4-Layer Audit |
| `ADR-S16-004` | [05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md](./05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) — Used (`0.1`) | Architect | Mail-Merge Outbox & Batch PDF/ZIP |
| `PLAN-S16-001` | [06_PLAN-S16-001_sprint_16_delivery_direction.md](./05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) — Used (`0.1`) | Architect | Lộ trình 7 mốc `M0`–`M6` |
| `DES-ARCH-S16-001` | [01_DES-ARCH-S16-001_components_and_flows.md](./06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) — Used (`0.1`) | Architect | Kiến trúc module & Flows |
| `DES-DB-S16-001` | [01_DES-DB-S16-001_document_template_schema.md](./06_designs/db/01_DES-DB-S16-001_document_template_schema.md) — Used (`0.1`) | Architect | CSDL 15 bảng & 14 Seed Templates |
| `DES-API-S16-001` | [01_DES-API-S16-001_document_template_api.md](./06_designs/api/01_DES-API-S16-001_document_template_api.md) — Used (`0.1`) | Architect | API Contract & Enums |
| `DES-UI-S16-001` | [01_DES-UI-S16-001_document_template_ui.md](./06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) — Used (`0.1`) | Architect | UI/UX Web & Mobile Ionic |
| `TRACE-S16-001` | [01_TRACE-S16-001_requirements_traceability.md](./06_designs/01_TRACE-S16-001_requirements_traceability.md) — Used (`0.1`) | Architect | Truy vết AC/Q/BR/EC/US |
| `HANDOFF-S16-001` | [02_HANDOFF-S16-001_design_to_dev_handoff.md](./06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) — Used (`0.1`) | Architect | Bàn giao gói thiết kế |
