# [FEAT-S16-002] Document Template Backend — Registry, Merge Context, Renderer & Operations API

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-S16-002 / Feature / Sprint 16 |
| Trạng thái | **Done (QA) — TR-S16-001 4.3 PASS (2026-12-06)** — `mvn package` PASS, 8/8 unit test PASS; live PostgreSQL/Redis/MinIO/Mailpit PASS; hardening Medium/Low tại `TASK-S16-008`/`TASK-S16-010` |
| Owner | Developer Agent (Backend Plugin) |
| Module | `plugins/document-template` (Quarkus Java 21) |
| Phụ thuộc | `plugin-sdk`, Core `V9.1.0__document_template_slot.sql`, Sprint 12 |
| AC liên quan | `AC-01` (Signed URL/HMAC), `AC-02`, `AC-03`, `AC-06`–`AC-17`, `AC-21`, `AC-22` |

## 1. Phạm vi đã giao

- `plugin.json` schema 2.0: 16 entity, 51 query descriptor, 13 permission, UI manifest screen + contribution `core.document.print-actions`; manifest validate PASS.
- Migration `V1.0.0` (16 bảng, index, CHECK, RLS 16 bảng, append-only trigger 5 bảng, SYSTEM seed guard) + `V1.0.1` (2 mẫu `HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`; data source bindings; tenant policy mặc định). Checksum khớp manifest.
- Core migration `V9.1.0__document_template_slot.sql`: slot `core.document.print-actions`, plugin catalog/version, 13 permission + role grants, allowed_plugins backfill.
- API `/api/v1/doctpl/**`: templates/versions/clone/archive, upload office, merge fields, data source catalog CRUD/validate/preview, preview PDF/HTML, output render/list/download/revoke/reprint, QR verify (authenticated + internal), email preview/send/resend/list, batch jobs, approvals, audit lineage, mail channels, SoD policy, brand assets, runtime param bindings.
- Merge Context: Unified namespaces `org/doc/custom/approval/params`; `PluginDataClient` calls only (no cross-REST); sample fallback + typed diagnostics; execution plan hash.
- In-house render: `PdfLayoutEngine` (PDFBox, Unicode TTF fallback, pagination, repeated table header, keep-together signature, watermark, page X/Y, QR/barcode ZXing), DOCX (POI), XLSX (POI), HTML; formatters `num2words_vi/en`, currency/date/bytes/VietQR/barcode.
- Paper security: atomic-ish print counter (first `ORIGINAL`, next `COPY #N`), SHA-256 snapshot, HMAC signed download (`dtv-signed-v1`) + tenant binding, QR `dtv1` token (40B payload + 16B HMAC), revocation, reprint override, append-only audit/ledger.
- Email outbox log + SMTP via Quarkus Mailer, resend, status `SENT/FAILED`; provider webhook contract documented but not executed in this environment.
- Batch merged PDF (duplex padding) + ZIP, sync ≤20, queued >20 processed on poll in tenant context.
- Public Core route `GET /api/v1/public/document-verify/{token}` resolves tenant from signed token and forwards to plugin internal route.

## 2. Bằng chứng

- `mvn -f plugins/pom.xml -pl document-template -am test` → 8 tests, 0 failures/errors, BUILD SUCCESS.
- `mvn -f plugins/pom.xml -pl document-template -am -DskipTests package` PASS.
- `mvn -f src/backend/pom.xml -DskipTests compile` PASS.
- `open-erp validate` → `plugin.json OK (entities=16, permissions=13, contributions=1)`.
- Unit tests cover Vietnamese/English number words, formatter, merge loops/sums, missing path.

## 3. Giới hạn đã biết / Follow-up

- `TASK-S16-008` (Open — Medium hardening): live PostgreSQL/Redis/MinIO/Mailpit và E2E plugin runtime install đã PASS; còn automated RestAssured, batch >20 async, provider webhook và PDF fixture benchmark.
- SMTP gửi thật phụ thuộc cấu hình `QUARKUS_MAILER_*`; provider webhook `BOUNCED/COMPLAINT` chưa có endpoint public Core.
- Batch async >20 hiện được xử lý lại trong tenant context khi poll danh sách (không có background thread do SDK request-scoped context).
- `live` Office delegation qua Core Proxy trả `503 DOCTPL_OFFICE_DELEGATION_UNAVAILABLE` và UI tự fallback upload trực tiếp.
