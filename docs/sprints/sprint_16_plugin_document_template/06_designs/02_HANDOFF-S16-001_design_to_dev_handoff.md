# [HANDOFF-S16-001] Bàn Giao Gói Thiết Kế Kiến Trúc & Chi Tiết Sprint 16 (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S16-001 / Sprint 16 (`sprint_16_plugin_document_template`) / 0.2 |
| Trạng thái tài liệu | In Review (Self-reviewed — đã cập nhật theo OPENQ-S16-001 1.0) |
| Trạng thái handoff | Ready for Re-Review (chờ Chủ dự án duyệt Gate Design Ready & PM tách `07_items/`) |
| Cập nhật / người giao / người nhận | 2026-11-27 / Solution Architect / Chủ dự án (Gate Design Ready) & PM/Developer Agent |
| Item / input / đọc tiếp | Chưa tách Bước 07 (chờ Gate Design Ready) / [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (APPROVED), [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (APPROVED) / [00_READING_GUIDE.md](../00_READING_GUIDE.md) |
| Baseline | Git commit `2da6c6a5` + bộ tài liệu Sprint 16 (`v0.2`) trong `docs/sprints/sprint_16_plugin_document_template/` |

---

## 1. Mục tiêu và phạm vi

- Cập nhật toàn bộ gói Bước 05 (`SOL`, 4 `ADR`, `PLAN`) và Bước 06 (`DES-ARCH`, `DES-DB`, `DES-API`, `DES-UI`, `TRACE`, `HANDOFF`) lên phiên bản **`0.2`** đáp ứng 100% [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 và 14 quyết định tại [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0.
- **Write scope**: Chỉ cập nhật tài liệu trong `docs/sprints/sprint_16_plugin_document_template/`; không tạo `07_items/` hay mã nguồn khi chưa được Chủ dự án duyệt Gate Design Ready.
- **Thứ tự ưu tiên triển khai**: Triển khai Sprint 16 trước Sprint 13 (`inventory`), Sprint 14 (`crm`), Sprint 15 (`purchasing`).

---

## 2. Đầu ra thiết kế (`v0.2`) & Tác động tới Consumers

| Artifact / File | ID / Phiên bản | Nội dung chính (`0.2`) | Consumer / Người nhận |
| :--- | :--- | :--- | :--- |
| [01_SOL-S16-001_document_template_architecture.md](../05_solutions/01_SOL-S16-001_document_template_architecture.md) | `SOL-S16-001` / `0.2` | Kiến trúc 7 phân hệ, loại Gotenberg, dùng `InHousePdfLayoutEngine`, ủy thác S12, 2 seed, Mail Webhook, Tenant `SoD`, Core slot migration | Chủ dự án, PM, Dev |
| [02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) | `ADR-S16-001` / `0.2` | Viết lại hoàn toàn engine tự làm (`InHousePdfLayoutEngine` + `POI 5.5.1` + `PDFBox` + `ZXing`, 100% Apache-2.0), bảng license & Spike `M3.0` (3–5 ngày) trên 3 fixture thật | Backend Dev |
| [03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) | `ADR-S16-002` / `0.2` | Phân giải 3 tầng + Redis, `UnifiedMergeContext`, `GrpcPageThroughHelper`, `form_version`, giới hạn 2 seed tại S16 (S13–S15 tự đóng góp) | Backend Dev, S13/S14/S15 |
| [04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) | `ADR-S16-003` / `0.2` | `action_mode = PRINT` (`print_count`), Signed URL HMAC passthrough, QR token 40B+16B, 4 tầng Audit, chính sách `SoD` theo Tenant | Backend Dev, Security/QA |
| [05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) | `ADR-S16-004` / `0.2` | Mail-Merge Outbox + Email Provider Webhook (`DELIVERED/BOUNCED/COMPLAINT`), Batch `PDFBox` Duplex Padding (`Kafka` + DB `SKIP LOCKED`) | Backend Dev |
| [06_PLAN-S16-001_sprint_16_delivery_direction.md](../05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) | `PLAN-S16-001` / `0.2` | Lộ trình `M0`–`M6` (gồm cổng Spike `M3.0`), Core slot migration, 16 bảng, 2 seed, không Gotenberg | PM, Coordinator |
| [01_DES-ARCH-S16-001_components_and_flows.md](./arch/01_DES-ARCH-S16-001_components_and_flows.md) | `DES-ARCH-S16-001` / `0.2` | Cấu trúc module (`layout/`), `plugin.json` v2.0 (13 quyền, 16 entities), Core `V6.x` slot + `PublicDocumentMailWebhookResource`, Luồng 1 ủy thác S12 | Core Dev, Plugin Dev |
| [01_DES-DB-S16-001_document_template_schema.md](./db/01_DES-DB-S16-001_document_template_schema.md) | `DES-DB-S16-001` / `0.2` | ERD 16 bảng (`plg_doctpl_tenant_policies`, `linked_office_doc_id`, webhook/bounce columns), `V1.0.1` rút còn 2 seed (`employee`, `form`) | Backend DB Dev |
| [01_DES-API-S16-001_document_template_api.md](./api/01_DES-API-S16-001_document_template_api.md) | `DES-API-S16-001` / `0.2` | API `office-session`/`sync-from-office`, `document-mail-webhooks`, `settings/policy/sod` (`doctpl:sod:configure`), 16 Java/TS Enums | Backend & Frontend Dev |
| [01_DES-UI-S16-001_document_template_ui.md](./ui/01_DES-UI-S16-001_document_template_ui.md) | `DES-UI-S16-001` / `0.2` | Studio ủy thác S12 (`?docId=` + Copy/Paste + Sync), Settings Provider Webhook & `SoD` toggle, 4 Sticky Tables, `<op-doctpl-output-drawer>`, Mobile Ionic | Frontend Web & Mobile Dev |
| [01_TRACE-S16-001_requirements_traceability.md](./01_TRACE-S16-001_requirements_traceability.md) | `TRACE-S16-001` / `0.2` | Truy vết `22/22 AC`, `26/26 Q`, `18/18 BR`, `10/10 EC`, `26/26 US`, mọi kiểm thử giữ `Not Run` | PM, QA, Reviewer |

---

## 3. Kiểm tra tài liệu & Bước tiếp theo

| Lệnh / Bước kiểm tra | Kết quả thực tế | Ghi chú |
| :--- | :--- | :--- |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_16_plugin_document_template` | Xem phần kiểm chứng cuối phiên | Kiểm tra 100% local links, heading anchors, metadata IDs |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | Xem phần kiểm chứng cuối phiên | Kiểm tra toàn bộ entrypoints & reading guides |
| Review kỹ thuật độc lập & Gate Design Ready | Pending | Hiện `Self-reviewed` sau khi cập nhật theo `OPENQ-S16-001` 1.0 |
| Phân rã `07_items/` (`FEAT`/`TASK`) & Lập trình | Not Run (Locked) | Chỉ mở sau khi Chủ dự án duyệt Design Ready |

---

## 4. Đối soát hoàn tất 7 hạng mục từ `OPENQ-S16-001` Mục 6

| Hạng mục (`OPENQ-S16-001` Mục 6) | Tình trạng xử lý trong bản `0.2` | Tham chiếu xác minh |
| :--- | :--- | :--- |
| 1. `ADR-S16-001` viết lại theo engine tự làm, bỏ Gotenberg/OpenHTMLToPDF, bảng license Apache-2.0, Spike + 3 fixture + giới hạn sai lệch `AC-06` | **Hoàn tất** | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) §2–§4 |
| 2. `DES-ARCH` Luồng 1, `DES-UI` 4.1, `PLAN M5` đổi sang ủy thác lưu trữ S12 (`?docId=` + Copy/Paste + Sync), ghi rủi ro bug `Critical` của S12 | **Hoàn tất** | [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §3.1, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) §4.1 |
| 3. `DES-DB` `V1.0.1`, `PLAN M1`, `TRACE` AC-13 rút còn 2 seed (`employee`, `form`); S13–S15 tự đóng góp seed; thêm Core slot migration `V6.x` | **Hoàn tất** | [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §4, [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §1.2 |
| 4. `ADR-S16-004` + `DES-API` thêm Email Provider Webhook per tenant, xác thực chữ ký & timestamp, quy tắc SMTP không webhook | **Hoàn tất** | [ADR-S16-004](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) §2.1, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.5, §2.8 |
| 5. `ADR-S16-003` + `DES-DB` + `DES-API` + `DES-UI` bổ sung cấu hình `SoD` theo tenant (`doctpl:sod:configure`, `< 2` approvers, audit) & sửa `F-09` (token 40B+16B, 16 bảng, `print_count`) | **Hoàn tất** | [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) §2.2–§2.5, [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §2.3 |
| 6. Đồng bộ `CONF-S16-001` 1.1 (`AC-01`, `AC-04`, `AC-06`, `AC-09`, `AC-11`, `AC-13`, `AC-21`) và metadata `RAW`/`ANL`/`BENCH` (`F-10`) | **Hoàn tất** | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) §3, §5 |
| 7. `HANDOFF` & `TRACE` giữ `Not Run`, trình lại Chủ dự án duyệt Gate Design Ready trước khi mở `07_items/` | **Hoàn tất** | [TRACE-S16-001](./01_TRACE-S16-001_requirements_traceability.md), [00_READING_GUIDE.md](../00_READING_GUIDE.md) §4 |

---

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| Chủ dự án (Design Ready Gate) | — | Pending | Chờ phê duyệt gói thiết kế `0.2` sau đối soát `OPENQ-S16-001` 1.0 |
| PM / Coordinator & Developer | — | Pending | Nhận gói phân rã `07_items/` theo `PLAN-S16-001` `0.2` sau khi Gate được duyệt |
