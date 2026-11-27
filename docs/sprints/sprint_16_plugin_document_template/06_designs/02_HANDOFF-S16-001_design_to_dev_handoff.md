# [HANDOFF-S16-001] Bàn Giao Gói Thiết Kế Kiến Trúc & Chi Tiết Sprint 16 (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S16-001 / Sprint 16 (`sprint_16_plugin_document_template`) / 0.1 |
| Trạng thái tài liệu | In Review (Self-reviewed) |
| Trạng thái handoff | Ready (chờ Chủ dự án duyệt Design Ready & PM tách `07_items/`) |
| Cập nhật / người giao / người nhận | 2026-11-27 / Solution Architect / Chủ dự án (Gate Design Ready) & PM/Developer Agent |
| Item / input / đọc tiếp | Chưa tách Bước 07 (chờ Gate Design Ready) / [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.0 (APPROVED) / [00_READING_GUIDE.md](../00_READING_GUIDE.md) |
| Baseline | Git commit `2da6c6a5` + bộ tài liệu thiết kế mới trong `docs/sprints/sprint_16_plugin_document_template/` |

---

## 1. Mục tiêu và phạm vi

- Hoàn tất toàn bộ Bước 05 (`SOL`, 4 `ADR`, `PLAN`) và Bước 06 (`DES-ARCH`, `DES-DB`, `DES-API`, `DES-UI`, `TRACE`, `HANDOFF`) cho plugin **`document-template`** đáp ứng 100% `CONF-S16-001` (`Q1`–`Q12`, `AC-01`–`AC-22`).
- **Write scope của gói thiết kế**: Chỉ tạo mới/cập nhật tài liệu trong `docs/sprints/sprint_16_plugin_document_template/`; không sửa tài liệu Bước 01–04 đã phê duyệt; không tạo `07_items/` hay mã nguồn khi chưa có phê duyệt Design Ready.
- **Thứ tự ưu tiên triển khai**: Triển khai Sprint 16 trước Sprint 13 (`inventory`), Sprint 14 (`crm`), Sprint 15 (`purchasing`).

---

## 2. Đầu ra thiết kế & Tác động tới Consumers

| Artifact / File | ID / Phiên bản | Nội dung chính | Consumer / Người nhận |
| :--- | :--- | :--- | :--- |
| [01_SOL-S16-001_document_template_architecture.md](../05_solutions/01_SOL-S16-001_document_template_architecture.md) | `SOL-S16-001` / `0.1` | Kiến trúc tổng thể 7 phân hệ, ranh giới repo thực tế, bảng rủi ro & AC mapping | Chủ dự án, PM, Dev |
| [02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) | `ADR-S16-001` / `0.1` | Gotenberg (`doc-render` profile) + OpenHTMLToPDF fallback, POI Coalescer/RowShifter, `num2words_vi`, `VietQR`, ZXing, ImageResizer | Backend Dev |
| [03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) | `ADR-S16-002` / `0.1` | Phân giải 3 tầng + Redis, `UnifiedMergeContext`, `GrpcPageThroughHelper`, `form_version`, `MergeDataSourceDescriptor` | Backend Dev, S13/S14/S15 |
| [04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) | `ADR-S16-003` / `0.1` | Watermark Matrix, Atomic Print Counter, Reprint Override `SoD`, QR Verify HMAC, 4-Layer Immutable Audit, MinIO Signed URL | Backend Dev, Security/QA |
| [05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) | `ADR-S16-004` / `0.1` | Mail-Merge Outbox (AES-256-GCM SMTP, Auto Workflow, Resend), Batch Merged PDF (Duplex Padding) & Bulk ZIP (Kafka + DB fallback) | Backend Dev |
| [06_PLAN-S16-001_sprint_16_delivery_direction.md](../05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) | `PLAN-S16-001` / `0.1` | Lộ trình 7 mốc `M0`–`M6` làm khung phân rã `FEAT`/`TASK` tại Bước 07 | PM, Coordinator |
| [01_DES-ARCH-S16-001_components_and_flows.md](./arch/01_DES-ARCH-S16-001_components_and_flows.md) | `DES-ARCH-S16-001` / `0.1` | Cấu trúc module, `plugin.json` v2.0, 6 Sequence Diagrams, Consumer Contract cho S13/S14/S15 | Core Dev, Plugin Dev |
| [01_DES-DB-S16-001_document_template_schema.md](./db/01_DES-DB-S16-001_document_template_schema.md) | `DES-DB-S16-001` / `0.1` | ERD, 15 bảng, RLS, Trigger append-only, 14 System Seeded Templates (`V1.0.1`), Entity Registry | Backend DB Dev |
| [01_DES-API-S16-001_document_template_api.md](./api/01_DES-API-S16-001_document_template_api.md) | `DES-API-S16-001` / `0.1` | 9 nhóm endpoint theo 4 khuôn mẫu `api_standards.md`, 14 Java/TS Enums, `ResponseKey`, `ErrorCode` | Backend & Frontend Dev |
| [01_DES-UI-S16-001_document_template_ui.md](./ui/01_DES-UI-S16-001_document_template_ui.md) | `DES-UI-S16-001` / `0.1` | 4 Sticky Tables + Context Menu, Dual-Mode Split-View Studio + `office-webapp`, Reusable `<op-doctpl-output-drawer>`, Mobile Ionic (`390x844`) | Frontend Web & Mobile Dev |
| [01_TRACE-S16-001_requirements_traceability.md](./01_TRACE-S16-001_requirements_traceability.md) | `TRACE-S16-001` / `0.1` | Truy vết 22/22 AC, 12/12 Q, 18/18 BR, 10/10 EC, 26/26 US | PM, QA, Reviewer |

---

## 3. Kiểm tra tài liệu & Bước tiếp theo

| Lệnh / Bước kiểm tra | Kết quả thực tế | Ghi chú |
| :--- | :--- | :--- |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_16_plugin_document_template` | Xem phần kiểm chứng cuối phiên | Kiểm tra 100% local links, heading anchors, metadata IDs |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | Xem phần kiểm chứng cuối phiên | Kiểm tra toàn bộ entrypoints & reading guides |
| Review kỹ thuật độc lập & Gate Design Ready | Pending | Hiện mới `Self-reviewed` bởi Solution Architect |
| Phân rã `07_items/` (`FEAT`/`TASK`) & Lập trình | Not Run (Locked) | Chỉ mở sau khi Chủ dự án duyệt Design Ready |

---

## 4. Điểm lưu ý từ `OPENQ-S16-001` — Chủ dự án đã chốt (2026-11-27)

> [!IMPORTANT]
> [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) đã **APPROVED 1.0** ngày 2026-11-27. Các phương án dưới đây của gói thiết kế `0.1` **đã bị thay thế**; gói `05`–`06` phải được Architect cập nhật trước khi trình duyệt lại Gate Design Ready (danh sách việc tại OPENQ Mục 6).

| Chủ đề | Quyết định cuối cùng |
| :--- | :--- |
| Engine render | **Tự làm toàn bộ** layout `.docx/.xlsx → PDF`; `PDFBox` chỉ dùng ghi PDF và `ZXing` sinh mã vạch. Không dùng Gotenberg. Có spike kiểm chứng 3–5 ngày với file thật trước khi khóa `M3`. |
| Queue Batch > 20 | Hybrid: Kafka nếu có, fallback bảng job PostgreSQL + scheduler `FOR UPDATE SKIP LOCKED` (giữ nguyên thiết kế). |
| Signed URL | **HMAC passthrough + TTL** của Core (giữ nguyên thiết kế); không cần MinIO presign. |
| Đếm bản in | Server render `action_mode = PRINT` là 1 lần in; `copy_number = 0` = `ORIGINAL`, `>= 1` = `BẢN SAO LẦN N` (giữ nguyên). |
| Phụ thuộc `office-webapp` | **Ủy thác lưu trữ**: upload mẫu thành `OfficeDocument`, mở bằng `?docId=`, lấy bytes mới qua API S12; chèn tag bằng copy/paste (không có API con trỏ). Chấp nhận rủi ro bug `Critical` của S12. |
| Seed mẫu | Chỉ 2 mẫu đã có (`HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`); S13–S15 tự đóng góp seed. `AC-13` không QA mẫu S13–S15 trong S16. |
| Email bounce | **Bắt buộc provider webhook** theo tenant để có `BOUNCED`; tenant dùng SMTP không webhook chỉ cam kết tới `SENT/FAILED`. |
| `SoD` tenant 1 người | Cấu hình theo tenant: mặc định bật, tắt được khi < 2 người có quyền duyệt, có audit. |


---

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| Chủ dự án (Design Ready Gate) | — | Pending | Chờ phê duyệt bộ tài liệu Bước 05–06 |
| PM / Coordinator & Developer | — | Pending | Nhận gói phân rã `07_items/` theo `PLAN-S16-001` sau khi Gate được duyệt |
