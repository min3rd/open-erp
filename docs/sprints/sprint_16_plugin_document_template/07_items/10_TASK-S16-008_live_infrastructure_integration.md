# [TASK-S16-008] Live infrastructure integration & E2E plugin runtime

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-S16-008 / Task / Sprint 16 |
| Trạng thái | **Open — Medium hardening** (live QA trên Docker đã PASS 2026-12-06; chỉ còn các mục nâng cao bên dưới) |
| Thuộc | FEAT-S16-002 |
| Output | Live integration PostgreSQL + Redis + MinIO + Mailpit, cài plugin runtime, E2E upload/render/QR/email (đã chạy); automated RestAssured + batch 21+ + provider webhook (còn mở) |

## Kết quả live 2026-12-06
1. **PASS** — Docker PostgreSQL 16.16, Redis, MinIO, Mailpit; plugin cài `ACTIVE` trong schema `tenant_815326cf_document_template`.
2. **PASS** — migration V1.0.0/V1.0.1, 16 bảng, RLS, 2 seed SYSTEM; 28 output PDF/DOCX/XLSX/HTML, 6 email `SENT`, 8 batch, QR public `VALID`.
3. **PASS** — Browser E2E core shell: registry/drawer, Studio, upload Office, preview tiếng Việt; 0 `console.error`, overflow 0 tại 1440×1000 và 390×844.
4. **PARTIAL** — JUnit 8/8 unit PASS; chưa có bộ RestAssured integration tự động trên PostgreSQL/Redis thật cho toàn bộ API.
5. **OPEN (Medium/Low)** — batch >20 async, provider webhook `DELIVERED/BOUNCED/COMPLAINT`, Office delegation proxy, PDF fixture fidelity, IMAGE auto-resize.

## Phạm vi hardening còn lại
1. Bổ sung RestAssured integration test chạy trên PostgreSQL + Redis thật (không H2) cho CRUD/resolve/data source/render/QR/email.
2. Kiểm thử batch 21+ qua Kafka hoặc DB `SKIP LOCKED` và provider webhook email có chữ ký.
3. Đo fidelity PDF fixture và bổ sung auto-resize ảnh lớn; đối chiếu lại ảnh QA khi thay đổi.
