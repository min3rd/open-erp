# Sprint 16 Reading Guide — Plugin Thiết Kế & Kết Xuất Tài Liệu, Mẫu In, Trình Ký & Gửi Email (`plugins/document-template`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | READ-S16-001 |
| Sprint | Sprint 16 — `sprint_16_plugin_document_template` (**Ưu tiên triển khai trước Sprint 13, 14, 15**) |
| Trạng thái | **UI REMEDIATION COMPLETE — READY FOR OWNER ACCEPTANCE (2026-12-06)** — QA sign-off `TR-S16-001` **4.3 PASS**, 0 `Critical`/`High`/`Medium`/`Low` mở trong phạm vi; PM DoD `REV-S16-001` **2.0 PASS**; Sprint 16 chưa đóng, chờ Chủ dự án nghiệm thu |
| Phiên bản | 3.0 |
| Điều phối / Cập nhật | PM Coordinator (2026-12-06, đóng UI readability & density remediation) |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) |

---

## 1. Mục Tiêu & Vị Trí Chiến Lược (Ưu Tiên Trước Sprint 13, 14, 15)

Xây dựng **Plugin Thiết Kế & Kết Xuất Tài Liệu (`plugins/document-template`)** làm **hạ tầng nền tảng ngang (Horizontal Document Generation & Distribution Engine)** dùng chung cho toàn bộ hệ sinh thái Open-ERP.

> [!IMPORTANT]
> **Thứ tự ưu tiên triển khai**: **Sprint 16 (`plugins/document-template`) được ưu tiên thực hiện trước Sprint 13 (`plugins/inventory`), Sprint 14 (`plugins/crm`) và Sprint 15 (`plugins/purchasing`)** cùng với `plugins/form` & `plugins/workflow` (Sprint 08) và `plugins/office-webapp` (Sprint 12). Khi các phân hệ Kho, Khách hàng/Bán hàng và Mua hàng đi vào vận hành, toàn bộ phiếu nhập/xuất, báo giá, hợp đồng, đơn mua hàng và email gửi đối tác/khách hàng sẽ gọi thống nhất vào `plugins/document-template` mà không phải tự viết engine in ấn hay gửi file riêng lẻ.

Năng lực cốt lõi của `plugins/document-template` (sau biên bản chốt `OPENQ-S16-001` 1.0):
1. **Kết hợp Dữ liệu Đa nguồn**: Tự động đọc schema & cây biến trộn (`Merge Fields`) từ **Trường lõi (`Entity Registry`)**, **32 loại Trường động (`custom_fields_data` JSONB, bảng lặp `GRID`, ảnh `IMAGE_UPLOAD`, chữ ký `SIGNATURE`)** của `plugins/form`, và **Lịch sử / Chữ ký Duyệt** của `plugins/workflow`.
2. **Thiết kế Mẫu Đa Chế độ & Đa nguồn (`Dual-Mode + Data Source Designer`)**: **Data Source Designer** trong Studio cho phép thêm/sửa nhiều nguồn `ONE|MANY` (ENTITY/FORM/WORKFLOW/PARAM), ánh xạ field/alias, join/sort/limit/timeout, preview & diagnostics theo source; kết hợp Upload/tải file **`.docx` / `.xlsx`** (hoặc sửa online qua **ủy thác lưu trữ `plugins/office-webapp`** qua Core Proxy + copy/paste thẻ) và **Visual Print & Label Studio** (A4/A5, cuộn nhiệt `K80/K58`, Tem nhãn `Barcode 1D / QR`).
3. **Kế thừa 3 Tầng (`System Default -> Tenant Override -> Branch Override`)**: Mỗi Tenant và từng Chi nhánh (`branch_id` thuộc `org-structure`) tùy biến logo, thông tin pháp nhân, điều khoản, ngôn ngữ (`vi/en`) và phiên bản mẫu (`template_version`). Sprint 16 seed sẵn **2 mẫu cho plugin đã có** (`employee`, `form`); Sprint 13–15 tự đóng góp seed của mình.
4. **In-House Layout Engine & Bảo Mật Bản Giấy**: Xuất `PDF` (bằng **In-House `PdfLayoutEngine`** tự xây trên nền `Apache POI 5.5.1` + `Apache PDFBox` + `ZXing`, không dùng Gotenberg), `DOCX`, `XLSX`, `HTML`; nhúng khối chữ ký chuẩn VN, **Watermark trạng thái**, **đếm bản in server (`action_mode = PRINT`, `copy_number` 0-based)**, và **QR Verify** (`dtv1` 40B+16B HMAC).
5. **Trộn & Gửi Email (SMTP + Provider Webhook `BOUNCED`) + Batch Hybrid (`Kafka` / DB `SKIP LOCKED`)**: Gửi email thủ công hoặc tự động sau bước duyệt `workflow`, hỗ trợ `DELIVERED/BOUNCED/COMPLAINT` qua Provider Webhook theo tenant; in gộp PDF (`Duplex Padding`) hoặc nén `.zip`.
6. **Phê duyệt `SoD` cấu hình theo Tenant & Lưu vết 4 Tầng + UI chuẩn ERP**: `@shared/*` Sticky Scroll Table + Context Menu chuột phải, Anti-Modal, Route-Driven State, 100% i18n, Zero-Emoji.

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Thứ tự | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :---: | :--- |
| `00.01` | `READ-S16-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, mức ưu tiên trước S13–S15, phụ thuộc liên plugin, cổng gate & danh mục ID | `3.0` | Active |
| `01.01` | `RAW-S16-001` | [01_RAW-S16-001_document_template_requirements.md](./01_raw_notes/01_RAW-S16-001_document_template_requirements.md) | Yêu cầu gốc từ Khách hàng, 10 trụ cột thiết kế & kết xuất file, phân vai & ràng buộc | `0.1` | Approved (Baseline) |
| `03.01` | `BENCH-S16-001` | [01_BENCH-S16-001_document_template_benchmarks.md](./03_benchmarks/01_BENCH-S16-001_document_template_benchmarks.md) | Đối sánh 10 hệ thống thiết kế mẫu in/document generation + 12 bài học kiến trúc | `0.1` | Approved (Baseline) |
| `02.01` | `ANL-S16-001` | [01_ANL-S16-001_document_template_workflows.md](./02_analysis/01_ANL-S16-001_document_template_workflows.md) | Kiến trúc lõi, 9 luồng nghiệp vụ, `BR-D01..D18`, `10 Edge Cases`, `26 User Stories` & chuẩn UI | `0.1` | Approved (Baseline) |
| `04.01` | `CONF-S16-001` | [01_CONF-S16-001_sprint_16_scope_and_ac.md](./04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | Bộ 12 câu hỏi chốt (`Q1`–`Q12`), Scope In/Out & `AC-01`..`AC-22` (làm rõ wording `AC-01/04/06/09/11/13/21`) | `1.1` | **APPROVED 1.1** (2026-11-27) |
| `04.02` | `OPENQ-S16-001` | [02_OPENQ-S16-001_pre_solution_gap_analysis.md](./04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) | Đối chiếu gói 00–06 & biên bản chốt 14 quyết định (`Q-S16-13`..`Q-S16-26`), phát hiện `F-01`..`F-10`; phụ lục 1.1 cập nhật S12 đạt PM DoD PASS (SẴN SÀNG ĐÓNG) | `1.1` | **APPROVED 1.0** + Addendum 1.1 (2026-12-05) |
| `05.01` | `SOL-S16-001` | [01_SOL-S16-001_document_template_architecture.md](./05_solutions/01_SOL-S16-001_document_template_architecture.md) | Giải pháp tổng thể 7 phân hệ, quyết định nền tảng, Data Source Designer, ủy thác S12 qua Core Proxy | `0.3` | Design Ready — Pending Owner Approval |
| `05.02` | `ADR-S16-001` | [02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md](./05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) | In-House `PdfLayoutEngine` + `POI 5.5.1` + `PDFBox` + `ZXing`; cổng `M3.0` với fixture/checksum/report/owner & xử lý FAIL | `0.3` | Design Ready — Pending Owner Approval |
| `05.03` | `ADR-S16-002` | [03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md](./05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) | Kế thừa 3 tầng, field registry/namespace/type/sensitivity, diagnostics, provenance manifest & snapshot consistency | `0.4` | Design Ready — Pending Owner Approval |
| `05.04` | `ADR-S16-003` | [04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md](./05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) | Print security, Signed URL canonical HMAC + nguồn tenant, QR 40B+16B, Tenant `SoD` & 4-Layer Audit | `0.3` | Design Ready — Pending Owner Approval |
| `05.05` | `ADR-S16-004` | [05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md](./05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) | Mail-Merge Outbox + webhook per provider (verify/dedup/rotation/mapping) & Hybrid Batch `PDFBox` | `0.3` | Design Ready — Pending Owner Approval |
| `05.06` | `PLAN-S16-001` | [06_PLAN-S16-001_sprint_16_delivery_direction.md](./05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) | Lộ trình `M0`–`M6`, runbook migration, Source Compiler `M2`, cổng Spike `M3.0`, Data Source Designer `M5` | `0.3` | Design Ready — Pending Owner Approval |
| `06.01` | `DES-ARCH-S16-001` | [01_DES-ARCH-S16-001_components_and_flows.md](./06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) | Module, manifest 16 entity/query names, Core Internal Proxy, 6 Sequence Diagrams, execution contract đa nguồn 6 pha | `0.4` | Design Ready — Pending Owner Approval |
| `06.02` | `DES-DB-S16-001` | [01_DES-DB-S16-001_document_template_schema.md](./06_designs/db/01_DES-DB-S16-001_document_template_schema.md) | Topology schema-per-tenant, migration/rollback runbook, 16 bảng, DDL đa nguồn, provenance, webhook dedup, registry 16 entity | `0.4` | Design Ready — Pending Owner Approval |
| `06.03` | `DES-API-S16-001` | [01_DES-API-S16-001_document_template_api.md](./06_designs/api/01_DES-API-S16-001_document_template_api.md) | Signed URL, adapter S12 thật, DTO/status/idempotency toàn bộ, webhook per provider, Data Source Registry/Execution Plan, 23 Enums | `0.4` | Design Ready — Pending Owner Approval |
| `06.04` | `DES-UI-S16-001` | [01_DES-UI-S16-001_document_template_ui.md](./06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) | Readable Content Invariant R1–R10, Density & Tooltip, Stable ID, route-state 7 bảng, ma trận screen/ID, key i18n mới, QA R-01..R-09 | `0.5` | Design Ready — đã áp dụng và QA xác nhận 4.3 |
| `06.05` | `TRACE-S16-001` | [01_TRACE-S16-001_requirements_traceability.md](./06_designs/01_TRACE-S16-001_requirements_traceability.md) | Truy vết 22/22 AC; Addendum 1d QA live, 1e UI remediation, 1f kết quả đóng remediation (`AC-18/19/20`) | `1.1` | **Trace đầy đủ — remediation closed** |
| `06.06` | `HANDOFF-S16-001` | [02_HANDOFF-S16-001_design_to_dev_handoff.md](./06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) | Bàn giao gói thiết kế `0.3`–`0.4`; 9 blocker `DR-S16-01..09` đã Closed bằng evidence; chưa mở triển khai | `1.0` | **Ready for Owner Approval** |
| `07` | `FEAT/TASK-*` | [07_items/](./07_items/) | 2 FEAT + TASK; mã nguồn `plugins/document-template/`; `TASK-551` + `BUG-292`…`BUG-300` đã `Done (QA)`; hardening `TASK-S16-008`, `TASK-S16-010`, follow-up `TASK-552/553` | `1.0` | **Delivered — 0 defect trong phạm vi** |
| `08` | `TR-S16-001` | [01_TR-S16-001_sprint_16_qa.md](./08_testing/01_TR-S16-001_sprint_16_qa.md) | QA canonical 5 vòng, 6 flow end-to-end, 99 ảnh nhúng (29 ảnh `-v43`), ma trận 22 AC; **PASS**, 0 Critical/High/Medium/Low mở | `4.3` | **PASS (QA sign-off)** |
| `09` | `REV-S16-001` | [01_REV-S16-001_sprint_16_dod_review.md](./09_review/01_REV-S16-001_sprint_16_dod_review.md) | PM DoD PASS sau TR 4.3; 0 Critical/High/Medium/Low mở; sẵn sàng Chủ dự án nghiệm thu | `2.0` | **Ready for Owner Acceptance** |

---

## 3. Liên Kết Phụ Thuộc Hệ Thống & Các Sprint Khác

| Hệ thống / Sprint | Vai trò đối với `plugins/document-template` | Ràng buộc tích hợp |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC 13 quyền `doctpl:*`, MinIO Object Storage / Local fallback, Signed passthrough `/signed-documents/`, Entity Registry, `PublicDocumentVerifyResource`, `PublicDocumentMailWebhookResource`, migration slot `V9.1.0` (`core.document.print-actions`) | Lọc nghiêm ngặt `tenant_id`; đăng ký 16 entity tại [Entity Registry](../../system/entity_registry/README.md); đọc dữ liệu liên plugin qua `PluginDataServiceGrpc` (`pageThrough`) |
| **Plugin `org-structure`** | Chi nhánh (`branch_id` — `plg_organization_branches`), Logo/Con dấu/Thông tin pháp nhân làm ngữ cảnh trộn & phân giải mẫu 3 tầng | Liên kết qua `PluginDataServiceGrpc` (`pageThrough`) |
| **Plugin `catalog`** | Nhóm tài liệu, Tiền tệ, Đơn vị tính, Ngôn ngữ mẫu in | Liên kết qua `PluginDataServiceGrpc` (`pageThrough`) |
| **Plugin `employee`** | Chữ ký ảnh nhân sự, Họ tên/Chức vụ (`plg_employee_profiles`); có sẵn seed `HR_LABOR_CONTRACT` | Mapping `employee_id` chuẩn hóa |
| **Plugin `form` (Sprint 08)** | Nguồn Schema động (`32` loại trường, `GRID`, `IMAGE_UPLOAD`, `SIGNATURE`) & `answers` (`JSONB`) + form tham số kết xuất; có sẵn seed `FORM_DYNAMIC_REQUEST` — [Sprint 08 Reading Guide](../sprint_08_plugin_form_workflow/00_READING_GUIDE.md) | Đọc schema đúng `form_version` qua `PluginDataServiceGrpc` (`form.version.list`) |
| **Plugin `workflow` (Sprint 08)** | Cung cấp `Approval History` + người duyệt; duyệt Publish mẫu & Reprint Override (`SoD` via `InternalWorkflowProxyResource`); kích hoạt auto-render PDF & gửi Email sau `workflow.instance.completed` (`APPROVED`) | Giao tiếp qua `PluginDataServiceGrpc`, Core Workflow Proxy & Event Hub |
| **Plugin `office-webapp` (Sprint 12)** | Phụ thuộc mềm: ủy thác lưu trữ `.docx`/`.xlsx` qua API thật S12 `1.0.0` (`/api/v1/office/documents`) **thông qua Core `InternalOfficeDelegationProxyResource`**, kèm copy/paste thẻ `{{field}}` — [Sprint 12 Reading Guide](../sprint_12_office_webapp/00_READING_GUIDE.md), [REV-S12-001](../sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md) | **S12 đạt PM DoD PASS (SẴN SÀNG ĐÓNG) 2026-12-04: 0 bug `Critical/High/Medium` mở**. S16 không gọi REST chéo, không cam kết tag insertion/nhúng editor; nhánh Upload/Download trực tiếp và fallback `DIRECT_UPLOAD_ONLY` luôn chạy độc lập |
| **Plugin `in-app-notification`** | Thông báo khi `Batch ZIP/PDF` hoàn tất hoặc Email gửi đối tác bị `FAILED`/`BOUNCED`/`COMPLAINT` | Event Hub bất đồng bộ |
| **Sprint 13, 14, 15 (`inventory`, `crm`, `purchasing`)** | Các plugin tiêu thụ tương lai (`Consumers`) tự đóng góp seed & đăng ký `MergeDataSourceDescriptor`, gắn `<op-doctpl-output-drawer>` (`core.document.print-actions`) | [Sprint 13](../sprint_13_plugin_inventory/00_READING_GUIDE.md) · [Sprint 14](../sprint_14_plugin_crm/00_READING_GUIDE.md) · [Sprint 15](../sprint_15_plugin_purchasing/00_READING_GUIDE.md) |

---

## 4. Bảng Kiểm Tra Gate Sprint 16 (Gate Separation)

> [!IMPORTANT]
> Theo quy trình SDLC 9 bước, mỗi cổng Gate được ghi nhận độc lập: chỉ được tách `07_items/` và lập trình khi **Gate Design Ready (`SOL/ADR/DES` v0.4)** được Chủ dự án phê duyệt.

| Gate | Trạng thái | Người quyết định | Nguồn / Phiên bản / Ngày |
| :--- | :--- | :--- | :--- |
| `RAW-S16-001` / `BENCH-S16-001` / `ANL-S16-001` | Approved (Baseline) | BA & Chủ dự án | Bản `0.1` chốt ngày 2026-11-15 |
| Scope Approval (`CONF-S16-001`) | **APPROVED 1.1** | Chủ dự án | [CONF-S16-001](./04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.0 (2026-11-15) & 1.1 (2026-11-27 theo `OPENQ-S16-001` 1.0) |
| Gap & Decision Log (`OPENQ-S16-001`) | **APPROVED 1.0 + Addendum 1.1** | Chủ dự án | [OPENQ-S16-001](./04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (2026-11-27 — 14/14 câu chốt) & Addendum 1.1 (2026-12-05 — S12/DR closure, không đổi quyết định) |
| Design Ready (`SOL-S16-001`, `ADR-S16-001..004`, `DES-ARCH/DB/API/UI-S16-001`, `TRACE`, `HANDOFF`) | **APPROVED by Owner request 2026-12-05** — baseline `v0.4`; **UI refinement `DES-UI` 0.5** bổ sung theo yêu cầu Owner 2026-12-06 (không đổi AC/API/DB) | Chủ dự án | Yêu cầu triển khai 2026-12-05; [DES-UI 0.5](./06_designs/ui/01_DES-UI-S16-001_document_template_ui.md); [HANDOFF-S16-001](./06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) |
| Implementation (`07_items/` & code) | **Delivered 2026-12-06** | PM / Developer | [07_items/](./07_items/); plugin ACTIVE trên Docker; hardening ngoài phạm vi tại `TASK-S16-008`/`TASK-S16-010` |
| QA Sign-off (`08_testing/`) | **PASS 4.3** — 0 Critical/High/Medium/Low mở; 5 vòng retest trên cùng TR canonical | QA | [TR-S16-001 4.3](./08_testing/01_TR-S16-001_sprint_16_qa.md) |
| UI Remediation (`07_items/`) | **Done (QA)** — `TASK-551` + `BUG-292`…`BUG-300`; hợp nhất `TASK-S16-011`/`BUG-289/290/291` | Architect → Developer → QA | Yêu cầu Chủ dự án 2026-12-06; kết quả TR 4.3 |
| PM DoD & Customer Acceptance (`09_review/`) | **PM DoD PASS 2.0 — Customer Acceptance Pending**; Sprint 16 chưa đóng | PM / Chủ dự án | [REV-S16-001 2.0](./09_review/01_REV-S16-001_sprint_16_dod_review.md) |

---

## 5. Danh Mục ID & Reservation Sprint 16

| TYPE / ID | File / Trạng thái cấp số | Owner | Ghi chú |
| :--- | :--- | :--- | :--- |
| `READ-S16-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) — Used (`1.9`) | BA / Coordinator | Bản đồ đọc Sprint 16 |
| `RAW-S16-001` | [01_RAW-S16-001_document_template_requirements.md](./01_raw_notes/01_RAW-S16-001_document_template_requirements.md) — Used (`0.1`) | BA | Yêu cầu gốc (Baseline) |
| `ANL-S16-001` | [01_ANL-S16-001_document_template_workflows.md](./02_analysis/01_ANL-S16-001_document_template_workflows.md) — Used (`0.1`) | BA | Phân tích nghiệp vụ (Baseline) |
| `BENCH-S16-001` | [01_BENCH-S16-001_document_template_benchmarks.md](./03_benchmarks/01_BENCH-S16-001_document_template_benchmarks.md) — Used (`0.1`) | BA | Đối chuẩn 10 hệ thống (Baseline) |
| `CONF-S16-001` | [01_CONF-S16-001_sprint_16_scope_and_ac.md](./04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) — Used (`1.1`) | BA + Chủ dự án | Scope & 22 AC |
| `OPENQ-S16-001` | [02_OPENQ-S16-001_pre_solution_gap_analysis.md](./04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) — Used (`1.1`, Addendum) | Coordinator / Architect | Đối chiếu gói 00–06, 14 quyết định & cập nhật S12 |
| `SOL-S16-001` | [01_SOL-S16-001_document_template_architecture.md](./05_solutions/01_SOL-S16-001_document_template_architecture.md) — Used (`0.3`) | Architect | Giải pháp tổng thể & quyết định nền tảng |
| `ADR-S16-001` | [02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md](./05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) — Used (`0.3`) | Architect | In-House `PdfLayoutEngine` + cổng Spike `M3.0` |
| `ADR-S16-002` | [03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md](./05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) — Used (`0.4`) | Architect | 3-Tier, field registry, merge semantics, provenance |
| `ADR-S16-003` | [04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md](./05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) — Used (`0.3`) | Architect | Paper Security, Signed URL, `SoD` & 4-Layer Audit |
| `ADR-S16-004` | [05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md](./05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) — Used (`0.3`) | Architect | Mail-Merge webhook per provider & Hybrid Batch |
| `PLAN-S16-001` | [06_PLAN-S16-001_sprint_16_delivery_direction.md](./05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) — Used (`0.3`) | Architect | Lộ trình `M0`–`M6`, migration runbook & Spike `M3.0` |
| `DES-ARCH-S16-001` | [01_DES-ARCH-S16-001_components_and_flows.md](./06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) — Used (`0.4`) | Architect | Kiến trúc module, entity registry, Flows & adapter S12 |
| `DES-DB-S16-001` | [01_DES-DB-S16-001_document_template_schema.md](./06_designs/db/01_DES-DB-S16-001_document_template_schema.md) — Used (`0.4`) | Architect | Topology, 16 bảng, DDL đa nguồn & rollback |
| `DES-API-S16-001` | [01_DES-API-S16-001_document_template_api.md](./06_designs/api/01_DES-API-S16-001_document_template_api.md) — Used (`0.4`) | Architect | API Contract, DTO/status, webhook & 23 Enums |
| `DES-UI-S16-001` | [01_DES-UI-S16-001_document_template_ui.md](./06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) — Used (`0.5`) | Architect | Data Source Designer, Studio, Mobile Ionic + readable-content invariant |
| `TRACE-S16-001` | [01_TRACE-S16-001_requirements_traceability.md](./06_designs/01_TRACE-S16-001_requirements_traceability.md) — Used (`1.1`) | Architect | Truy vết AC + Addendum 1d/1e/1f |
| `HANDOFF-S16-001` | [02_HANDOFF-S16-001_design_to_dev_handoff.md](./06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) — Used (`1.0`) | Architect | Bàn giao gói thiết kế `0.3`–`0.4` — Ready for Owner Approval |
| `FEAT-S16-001/002` | [07_items/](./07_items/) — Done | Developer | Studio + Backend Engine |
| `TASK-S16-001..008` | [07_items/](./07_items/) — 7 Done, 1 Open (Medium) | Developer | TASK-S16-008 hardening sau live QA |
| `TASK-S16-010` | [11_TASK-S16-010_image_autoresize_pdf_optimization.md](./07_items/11_TASK-S16-010_image_autoresize_pdf_optimization.md) — Backlog (`1.0`) | Developer | Image auto-resize & PDF lớn (Low) |
| `TASK-S16-011` | [17_TASK-S16-011_operations_route_state_and_mobile_targets.md](./07_items/17_TASK-S16-011_operations_route_state_and_mobile_targets.md) — Merged into `TASK-551` (`0.2`) | Developer | Route-state outputs/emails/batch + URL/touch target (không chạy trùng) |
| `TASK-551` | [TASK-551_ui_readability_density_and_interaction_remediation.md](./07_items/TASK-551_ui_readability_density_and_interaction_remediation.md) — **Done (QA)** (`1.0`, High) | Developer | UI đọc hiểu, giảm label/subtitle, icon+tooltip, stable ID, table/URL; hợp nhất `TASK-S16-011`/`BUG-289/290/291`; TR 4.3 |
| `BUG-292` | [BUG-292_raw_i18n_keys_and_identifiers_exposed.md](./07_items/BUG-292_raw_i18n_keys_and_identifiers_exposed.md) — **Done (QA)** (`0.x`, High) | Developer | Khóa i18n thô, enum thô, UUID thô, `en.json` sai ngôn ngữ, text hardcode |
| `BUG-293`…`BUG-296` | [07_items/](./07_items/) — **Done (QA)** | Developer | UUID audit/batch, ID dấu chấm, cỡ trang, `sourceKey`; đóng tại TR 4.1 |
| `BUG-297` | [BUG-297_mobile_touch_targets_below_40.md](./07_items/BUG-297_mobile_touch_targets_below_40.md) — **Done (QA)** (Medium) | Developer | Touch target mobile; 7 checkbox + control vượt 40×40, đóng tại TR 4.3 |
| `BUG-298`…`BUG-300` | [07_items/](./07_items/) — **Done (QA)** (Medium/Low) | Developer | Cột "CHỨNG TỪ", tooltip Job ID, tooltip UUID/enum thô; đóng tại TR 4.2 |
| `TASK-552` | [TASK-552_shared_ui_stable_id_migration.md](./07_items/TASK-552_shared_ui_stable_id_migration.md) — Backlog (`0.1`, Medium) | Developer | Follow-up migrate `inputId`/`buttonId`/`panelId` toàn bộ shared UI/consumer; ngoài Sprint 16 |
| `TASK-553` | [TASK-553_server_side_search_outputs_emails_batch.md](./07_items/TASK-553_server_side_search_outputs_emails_batch.md) — Backlog (`0.1`, Medium) | Architect / Developer | Server-side `q` cho Outputs/Emails/Batch; hiện UI lọc client-side trang hiện tại |
| `BUG-287` | [12_BUG-287_revocation_list_and_download_block.md](./07_items/12_BUG-287_revocation_list_and_download_block.md) — Resolved (`0.1`) | Developer | Revocation list + bản đã thu hồi vẫn tải được (High) |
| `BUG-288` | [13_BUG-288_plugin_storage_dir_not_writable.md](./07_items/13_BUG-288_plugin_storage_dir_not_writable.md) — Resolved (`0.1`) | Developer | Container mới không ghi được blob (High) |
| `BUG-289` | [14_BUG-289_operations_route_state_not_synced.md](./07_items/14_BUG-289_operations_route_state_not_synced.md) — **Done (QA)** | Developer | Route-state màn hình vận hành (Medium) |
| `BUG-290` | [15_BUG-290_duplicate_plugin_route_prefix.md](./07_items/15_BUG-290_duplicate_plugin_route_prefix.md) — **Done (QA)** | Developer | URL lặp tiền tố plugin (Low) |
| `BUG-291` | [16_BUG-291_mobile_refresh_touch_target.md](./07_items/16_BUG-291_mobile_refresh_touch_target.md) — **Done (QA)** | Developer | Touch target Mobile (Low) |
| `TR-S16-001` | [08_testing/01_TR-S16-001_sprint_16_qa.md](./08_testing/01_TR-S16-001_sprint_16_qa.md) — Used (`4.3`) | QA | Báo cáo canonical duy nhất; 5 vòng retest, PASS, 0 Critical/High/Medium/Low mở |
| `REV-S16-001` | [09_review/01_REV-S16-001_sprint_16_dod_review.md](./09_review/01_REV-S16-001_sprint_16_dod_review.md) — Used (`2.0`) | PM | PM DoD PASS; Ready for Owner Acceptance; Sprint 16 chưa đóng |
