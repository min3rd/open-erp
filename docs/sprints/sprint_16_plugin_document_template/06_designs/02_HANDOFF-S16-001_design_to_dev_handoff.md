# [HANDOFF-S16-001] Bàn Giao Gói Thiết Kế Kiến Trúc & Chi Tiết Sprint 16 (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S16-001 / Sprint 16 (`sprint_16_plugin_document_template`) / 1.0 |
| Trạng thái tài liệu | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-01..09` đã đóng ở mức tài liệu, chờ review độc lập và quyết định Gate Design Ready) |
| Trạng thái handoff | Ready for Owner Approval (chưa mở `07_items/`; Developer chỉ nhận gói sau khi Gate được duyệt) |
| Cập nhật / người giao / người nhận | 2026-12-05 / Solution Architect / Chủ dự án (Gate Design Ready) & PM/Developer Agent |
| Item / input / đọc tiếp | Chưa tách Bước 07 (chờ Gate Design Ready) / [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (APPROVED), [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.1 (APPROVED 1.0 + Addendum) / [00_READING_GUIDE.md](../00_READING_GUIDE.md) |
| Baseline | Bộ tài liệu Sprint 16 `v0.2`; các artifact thiết kế cập nhật `v0.3`–`v0.4` và handoff này `1.0`; S12 baseline `office-webapp 1.0.0` tại `REV-S12-001` (2026-12-04) |

---

## 1. Mục tiêu và phạm vi

- Cập nhật toàn bộ gói Bước 05 (`SOL`, 4 `ADR`, `PLAN`) và Bước 06 (`DES-ARCH`, `DES-DB`, `DES-API`, `DES-UI`, `TRACE`, `HANDOFF`) lên phiên bản hiện hành (`0.3`/`0.4` tùy artifact), đáp ứng 100% [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1, 14 quyết định tại [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 + Addendum 1.1 và đóng `DR-S16-01..09` bằng contract/evidence liên kết.
- **Write scope**: Chỉ cập nhật tài liệu trong `docs/sprints/sprint_16_plugin_document_template/`; không tạo `07_items/` hay mã nguồn khi chưa được Chủ dự án duyệt Gate Design Ready.
- **Thứ tự ưu tiên triển khai**: Triển khai Sprint 16 trước Sprint 13 (`inventory`), Sprint 14 (`crm`), Sprint 15 (`purchasing`).

---

## 2. Đầu ra thiết kế (`v0.3`–`v0.4`) & Tác động tới Consumers

| Artifact / File | ID / Phiên bản | Nội dung chính (`v0.3`–`v0.4`) | Consumer / Người nhận |
| :--- | :--- | :--- | :--- |
| [01_SOL-S16-001_document_template_architecture.md](../05_solutions/01_SOL-S16-001_document_template_architecture.md) | `SOL-S16-001` / `0.3` | Kiến trúc 7 phân hệ, quyết định nền tảng, Data Source Designer, ủy thác S12 qua Core Proxy | Chủ dự án, PM, Dev |
| [02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) | `ADR-S16-001` / `0.3` | InHousePdfLayoutEngine, POI/PDFBox/ZXing, cổng spike `M3.0` với fixture/checksum/owner | Backend Dev |
| [03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) | `ADR-S16-002` / `0.4` | Kế thừa 3 tầng, field registry/merge semantics/diagnostics/provenance và snapshot consistency | Backend Dev, S13/S14/S15 |
| [04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) | `ADR-S16-003` / `0.3` | Print security, Signed URL canonical HMAC, QR Verify, Audit và SoD | Backend Dev, Security/QA |
| [05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) | `ADR-S16-004` / `0.3` | Mail-Merge, webhook per provider, replay/dedup/rotation và Batch | Backend Dev |
| [06_PLAN-S16-001_sprint_16_delivery_direction.md](../05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) | `PLAN-S16-001` / `0.3` | Lộ trình M0–M6, runbook migration, Source Compiler M2 và cổng Spike M3.0 | PM, Coordinator |
| [01_DES-ARCH-S16-001_components_and_flows.md](./arch/01_DES-ARCH-S16-001_components_and_flows.md) | `DES-ARCH-S16-001` / `0.4` | Kiến trúc module, 16 entity/query names, execution contract đa nguồn, adapter S12 | Core Dev, Plugin Dev |
| [01_DES-DB-S16-001_document_template_schema.md](./db/01_DES-DB-S16-001_document_template_schema.md) | `DES-DB-S16-001` / `0.4` | Topology/migration/rollback, DDL đa nguồn, provenance, dedup webhook, registry 16 entity | Backend DB Dev |
| [01_DES-API-S16-001_document_template_api.md](./api/01_DES-API-S16-001_document_template_api.md) | `DES-API-S16-001` / `0.4` | Signed URL, adapter S12, DTO/status/idempotency toàn bộ, webhook per provider, execution plan | Backend & Frontend Dev |
| [01_DES-UI-S16-001_document_template_ui.md](./ui/01_DES-UI-S16-001_document_template_ui.md) | `DES-UI-S16-001` / `0.4` | Data Source Designer 3 vùng/5 bước, diagnostics, route state, Sticky Tables, Drawer, Mobile | Frontend Web & Mobile Dev |
| [01_TRACE-S16-001_requirements_traceability.md](./01_TRACE-S16-001_requirements_traceability.md) | `TRACE-S16-001` / `0.4` | Truy vết AC, fixture/evidence catalog, đối chiếu đóng blocker; mọi kiểm thử `Not Run` | PM, QA, Reviewer |

---

## 3. Kiểm tra tài liệu & Bước tiếp theo

| Lệnh / Bước kiểm tra | Kết quả thực tế | Ghi chú |
| :--- | :--- | :--- |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_16_plugin_document_template` | PASS — 18 files, 303 links, 522 items, 18 document IDs, `errors: []` | Kiểm tra 100% local links, heading anchors, metadata IDs (2026-12-05) |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | PASS — 47 files, 1.627 links, 522 items, 19 document IDs, `errors: []` | Kiểm tra toàn bộ entrypoints & reading guides (2026-12-05) |
| Review kỹ thuật độc lập & Gate Design Ready | Pending | Gói `v0.4` `Self-reviewed`, `DR-S16-01..09` đã Closed ở mức tài liệu; chờ reviewer độc lập và Chủ dự án quyết định |
| Phân rã `07_items/` (`FEAT`/`TASK`) & Lập trình | Not Run (Locked) | Chỉ mở sau khi Chủ dự án duyệt Design Ready |

---

## 4. Đối soát 7 hạng mục từ `OPENQ-S16-001` Mục 6 và bổ sung contract đa nguồn

| Hạng mục (`OPENQ-S16-001` Mục 6) | Tình trạng xử lý trong bản `0.4` | Tham chiếu xác minh |
| :--- | :--- | :--- |
| 1. `ADR-S16-001` viết lại theo engine tự làm, bỏ Gotenberg/OpenHTMLToPDF, bảng license Apache-2.0, Spike + 3 fixture + giới hạn sai lệch `AC-06` | **Hoàn tất** | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) §2–§4 |
| 2. `DES-ARCH` Luồng 1, `DES-UI` 4.1, `PLAN M5` đổi sang ủy thác lưu trữ S12 (`?docId=` + Copy/Paste + Sync), ghi rủi ro bug `Critical` của S12 *(yêu cầu lịch sử 2026-11-27; S12 nay đạt PM DoD PASS, 0 bug `Critical/High/Medium`)* | **Hoàn tất** | [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §3.1, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) §4.1 |
| 3. `DES-DB` `V1.0.1`, `PLAN M1`, `TRACE` AC-13 rút còn 2 seed (`employee`, `form`); S13–S15 tự đóng góp seed; thêm Core slot migration `V9.1.0` | **Hoàn tất** | [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §4, [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §1.2 |
| 4. `ADR-S16-004` + `DES-API` thêm Email Provider Webhook per tenant, xác thực chữ ký & timestamp, quy tắc SMTP không webhook | **Hoàn tất** | [ADR-S16-004](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) §2.1, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.5, §2.8 |
| 5. `ADR-S16-003` + `DES-DB` + `DES-API` + `DES-UI` bổ sung cấu hình `SoD` theo tenant (`doctpl:sod:configure`, `< 2` approvers, audit) & sửa `F-09` (token 40B+16B, 16 bảng, `print_count`) | **Hoàn tất** | [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) §2.2–§2.5, [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §2.3 |
| 6. Đồng bộ `CONF-S16-001` 1.1 (`AC-01`, `AC-04`, `AC-06`, `AC-09`, `AC-11`, `AC-13`, `AC-21`) và metadata `RAW`/`ANL`/`BENCH` (`F-10`) | **Hoàn tất** | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) §3, §5 |
| 7. `HANDOFF` & `TRACE` giữ `Not Run`, trình lại Chủ dự án duyệt Gate Design Ready trước khi mở `07_items/` | **Hoàn tất ở mức tài liệu, chưa phải approval** | [TRACE-S16-001](./01_TRACE-S16-001_requirements_traceability.md), [00_READING_GUIDE.md](../00_READING_GUIDE.md) §4 |
| 8. Binding nhiều nguồn, limits, join, RLS và execution plan | **Hoàn tất — `DR-S16-08 Closed`** | [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §2.1a, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.8a/§2.10, [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §3.7 |
| 9. Field registry, merge semantics, provenance và UI acceptance | **Hoàn tất — `DR-S16-09 Closed`** | [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) §2.2a, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) §4.1a, [TRACE-S16-001](./01_TRACE-S16-001_requirements_traceability.md) §1b |

Đối soát này là kiểm tra tài liệu, không phải approval và không mở Bước 07. Gói `v0.4` đã bổ sung contract/evidence cho toàn bộ `DR-S16-01..09`; review độc lập và quyết định Gate vẫn thuộc Chủ dự án. Developer không được suy đoán contract ngoài tài liệu; mọi thay đổi phát sinh phải cập nhật `DES`/`TRACE` trước khi code.

| Mã | Blocker (điều kiện đóng) | Evidence đã bổ sung | Trạng thái |
| :--- | :--- | :--- | :--- |
| `DR-S16-01` | Chốt topology lưu trữ, migration theo tenant, SYSTEM seed và rollback/backup. | [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §1.1 (schema-per-tenant-plugin, Core provisioning), §5.1 (thứ tự migration 6 bước), §5.2 (lệnh backup/restore/purge), §5.3 (16 entity); [PLAN-S16-001](../05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) M1; [SOL-S16-001](../05_solutions/01_SOL-S16-001_document_template_architecture.md) §2.2 | **Closed (document)** |
| `DR-S16-02` | Chốt contract Core Signed URL, nguồn tenant, canonical HMAC, TTL, lỗi, route ownership. | [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §1.1 (canonical `dtv-signed-v1`, TTL 300s/86400s, 401/410/404/403, audit); [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) §2.4 | **Closed (document)** |
| `DR-S16-03` | DTO/schema + HTTP status + idempotency cho mọi endpoint, gồm binary/webhook. | [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.10.1 (bảng trạng thái), §2.10.2 (DTO bắt buộc/tùy chọn toàn bộ nhóm), §2.10.3 (ví dụ 201/202/409) | **Closed (document)** |
| `DR-S16-04` | Hợp đồng S12 thật cho `office-session`/`sync-from-office`, adapter/proxy và fallback. | [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.1a (baseline `office-webapp 1.0.0`, path/auth/limit/error, Core Internal Proxy, idempotency/version conflict/fallback); [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §1.2/§3.1; [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) §4.1; S12 [REV-S12-001](../../sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md) | **Closed (document)** |
| `DR-S16-05` | Webhook theo provider, replay/idempotency, mapping, dedup, rotation, retry, audit. | [ADR-S16-004](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) §2.1a; [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.5a (4 provider, canonical input, skew, dedup key); [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §2.2 ledger unique + §2.3 secret rotation | **Closed (document)** |
| `DR-S16-06` | Cổng spike `M3.0`: artifact, fixture IDs/checksum, owner quyết định, xử lý FAIL. | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) §4.1 (fixture IDs, report, `GO` / `GO_WITH_LIMITS` / `NO_GO`, owner, FAIL không mở code); [PLAN-S16-001](../05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) M3.0; [TRACE-S16-001](./01_TRACE-S16-001_requirements_traceability.md) §1b | **Closed (document)** |
| `DR-S16-07` | 16 entity/table ↔ manifest ↔ migration ↔ registry key; query names. | [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §5.3 (bảng 16 dòng, registry key, public fields, 8 query READ); [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §2 (manifest entity/migration/query); correction: đăng ký qua `PluginEntityRegistrar` từ `plugin.json.entities[]`, không annotation container | **Closed (document)** |
| `DR-S16-08` | Binding đa nguồn theo `template_version_id/source_key`: DDL/index/RLS, alias/join/limit/timeout, execution plan, negative tests. | [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) §2.1a (DDL/check/index/RLS + plan JSON); [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.8a/§2.10 (typed DTO, 10 error codes); [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) §3.7 (compile 6 pha, cache/circuit-breaker); scenario negative trong [TRACE-S16-001](./01_TRACE-S16-001_requirements_traceability.md) §1a | **Closed (document)** |
| `DR-S16-09` | Field registry, merge semantics, provenance, precedence, snapshot consistency, UI acceptance. | [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) §2.2a (descriptor/namespace/type/sensitivity/precedence/diagnostics/provenance); [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) §2.8a; [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) §4.1a (`UI-DS-01..06`); [TRACE-S16-001](./01_TRACE-S16-001_requirements_traceability.md) §1b | **Closed (document)** |

> [!IMPORTANT]
> “Closed (document)” nghĩa là **thiết kế đã có contract/evidence để review**, không phải approval của Chủ dự án và không phải kết quả kiểm thử. `07_items/`, code và QA vẫn **Locked** cho đến khi Gate Design Ready được chủ dự án phê duyệt; mọi kiểm thử giữ `Not Run`.

Sau Gate, Developer nhận thêm JSON schema/fixtures, named-query manifest của consumer, execution-plan/provenance examples, migration/index/RLS checklist, backend integration scenarios và browser UX scenarios. Consumer S13/S14/S15 chỉ đóng góp contract/seed của mình; không bị kéo vào scope Sprint 16. Không blocker nào là thay đổi phạm vi đã được `CONF-S16-001` 1.1 và `OPENQ-S16-001` 1.0 phê duyệt.

## 6. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| Chủ dự án (Design Ready Gate) | — | Pending | Gói `v0.4` đã đóng `DR-S16-01..09` ở mức tài liệu; chờ review độc lập và quyết định Gate. Bản tự review không thay thế approval. |
| PM / Coordinator & Developer | — | Pending | Chưa nhận gói phân rã `07_items/`; chỉ nhận sau Gate Design Ready được phê duyệt; Spike `M3.0` là task đầu tiên của luồng render. |

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-11-27 | Bàn giao gói `0.2` sau `OPENQ-S16-001` 1.0 | Solution Architect |
| 0.3 | 2026-12-05 | Bổ sung contract đa nguồn; ghi 9 blocker `DR-S16-01..09` | Solution Architect |
| 0.4 | 2026-12-05 | Handoff trung gian, blocker còn Open | Solution Architect |
| 1.0 | 2026-12-05 | Đóng 9 blocker bằng evidence liên kết; cập nhật baseline S12 `REV-S12-001`; chuyển `Ready for Owner Approval` | Solution Architect |
