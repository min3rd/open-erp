# TASK-613 — Developer guide plugin DB direct access

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-613 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — developer guide đồng bộ CONF 1.4 (Entity/Repository typed, gRPC/Kafka, primary/replica); check-docs 0; AC-S21-15 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A); [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.6 |
| depends_on / blocks / parent | TASK-599, TASK-600, TASK-611, TASK-625, TASK-627, TASK-629 / TASK-618 / FEAT-74 |
| Write scope / baseline | `docs/08_developer_guides/create_new_plugin_guide.md`, `plugin_db_direct_access_guide.md` (mới), `docs/08_developer_guides/00_READING_GUIDE.md` / `develop` `86198b68` + working tree Sprint 21 docs 0.8; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Cập nhật mô hình plugin từ zero-DB sang direct DB: descriptor/pool, SQL/ORM, cấm DDL, contract view, config/secret, dual-mode; không secret.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-15 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.8 / ADR-002 0.8 / DES-ARCH-API 0.8 | `check-docs` PASS (2026-12-08); QA/reviewer đọc guide: Not Run |

## 3. Các thao tác

- [x] Cập nhật `create_new_plugin_guide.md` sang dual-mode zero-DB/direct; viết mới `plugin_db_direct_access_guide.md`.
- [x] Ví dụ SDK/facade (`PluginDataAccess`, `PluginDbClient`, `PluginDbSession`), migration ownership, tenant context, contract view allowlist, config/secret.
- [x] Bổ sung `CONF 1.3`: `PluginSqlQuery.read/readPage/write/writeReturning` + `queryPage`/`queryMapsPage` (page + count cùng connection), normalization parity, cấm `SELECT *`/nối chuỗi/hardcode `size=100` (dùng `pageThrough`).
- [x] Bổ sung 10 contract view `api_*_v` (`TENANT_ONLY`/`TENANT_OR_SYSTEM`), PII allowlist A2 (`api_employee_profile_v`, `api_form_response_v`), `producerSchema(tenantId, producerPlugin)`, cấm bảng gốc.
- [x] Bổ sung plugin-side `PluginDbHealthReporter` (interval `openerp.plugin.db.health.report-interval-seconds`), `PluginDbBackupClient` (D-19 TOC filter, SHA-256, MinIO/S3/`FILESYSTEM`), `PluginDbRestoreClient` (`3D000`, DRILL không `--clean`, PRODUCTION `--clean --if-exists --single-transaction --exit-on-error`, `--role=<schema>_owner`, `DROP ROLE prs_*`).
- [x] Bổ sung bảng mã lỗi `PLUGIN_DATA_PROTOCOL_RETIRED`/`PLUGIN_DB_PERMISSION_DENIED`/`PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`PLUGIN_RUNTIME_PATH_FORBIDDEN`/`CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`/`ENTITY_WRITE_PROXY_RETIRED`; manifest schema 2.1.
- [x] `check-docs` PASS; không sửa Sprint 19/20; UI Sprint 21 ghi N/A có lý do.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Tài liệu backend mô tả test PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts` (doc-only).
- [x] Tenant isolation, 4 khuôn mẫu API (link DES-API), i18n/Zero-Emoji/stable ID nếu có UI; UI N/A có lý do.
- [ ] Reviewer/QA xác nhận nội dung; QA bước 08 đối chiếu runtime/API.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` (full default) | **PASS** — 51 markdown, 1.879 link, 664 item, 22 document ID, 0 error, exit 0 | Chạy 2026-12-14; log `08_testing/evidence/logs/S21-033_20_w5b_check_docs.log` |
| Tự kiểm emoji trong 5 file trong write scope | **PASS** — 0 emoji | Script Unicode scan 2026-12-14 |
| Tự kiểm secret thật trong 5 file | **PASS** — 0 dev secret/private key; chỉ placeholder `<from-run-descriptor>`, `<sha256-hex-64>`, biến môi trường | Grep 2026-12-14 |
| Runtime/API/DB/PgBouncer/Q14 | **Not Run** | QA bước 08 (`TR-S21-001`); item này doc-only, không chạy lệnh DB |
| UI/screenshot | **N/A** | Sprint 21 không có UI mới; không tạo ảnh giả |

## 5. Bàn giao và lịch sử

**Files đổi:**

- `docs/08_developer_guides/plugin_db_direct_access_guide.md` (mới, version 1.1)
- `docs/08_developer_guides/create_new_plugin_guide.md`
- `docs/08_developer_guides/00_READING_GUIDE.md` (version 1.3)

**Đã kiểm:** `check-docs` full **PASS** — 51 markdown, 1.879 link, 664 item, 22 document ID, 0 error, exit 0 (log `S21-033_20_w5b_check_docs.log`); rà link DES 0.12/API 1.4/ADR 0.9/1.2/REV 1.6; rà emoji = 0; không thấy secret thật (chỉ placeholder `<from-run-descriptor>`, `<sha256-hex-64>`, biến môi trường). Đối chiếu trực tiếp API/code thật: `PluginSqlQuery`, `PluginDataAccess`, `PluginDataClient`, `PluginDbClient.queryPage`, `PluginDbHealthReporter`, `PluginDbBackupClient`, `PluginDbRestoreClient`, `PluginDbErrorCode`, `plugins/*/plugin.json`.

**Chưa kiểm:** runtime/API/SDK/E2E chạy thật (QA bước 08); reviewer/QA đọc độc lập; test DB/PgBouncer/backup/restore; ảnh UI (N/A). Guide mô tả code working tree, không thay `TR-S21-001`.

**Rủi ro/blocker:** manifest 2.1 (`database`, `cross_plugin_reads`, migration rollback/checksum/destructive) thuộc `REFACTOR-8`/`REFACTOR-9` đang `In Review` — guide ghi rõ là thiết kế chưa QA, không phải contract phát hành. Nếu DES đổi, cập nhật guide trước QA. `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` phụ thuộc drill DB pre-provision; PgBouncer `session` + `auth_query` phải có evidence TR.

**Việc tiếp theo:** PM/reviewer đọc guide; QA bước 08 đối chiếu guide với runtime và ghi `TR-S21-001`; không chuyển Done trước xác nhận.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer cập nhật guide 0.8 sang In Review; thêm guide direct DB + check-docs PASS; ghi N/A UI | HANDOFF-S21-011 1.0; DES/ADR 0.8; REV 1.3 |
| 0.3 | 2026-12-12 | PM đồng bộ `CONF 1.3` (A2/A3) & `HANDOFF-S21-028`: cần bổ sung phần `PluginSqlQuery`/`queryPage`, PII allowlist `api_*_v`, và plugin-side backup/health client trong Chặng 07 trước khi QA đối soát | CONF-S21-001 1.3; HANDOFF-S21-028 |
| 0.4 | 2026-12-14 | Developer W5-B hoàn tất bổ sung `CONF 1.3`: guide 1.1 thêm `PluginSqlQuery`/`queryPage`/normalization/`pageThrough`, 10 contract view + PII A2 + `producerSchema`, plugin-side health/backup/restore client, bảng mã lỗi, manifest 2.1; cập nhật `create_new_plugin_guide`/`00_READING_GUIDE`; `check-docs` PASS (51 file/1.879 link/0 error); giữ `In Review`, không tuyên bố Done/QA Pass | HANDOFF-S21-033 (W5-B); CONF 1.3; DES 0.12/1.4; REV 1.6; log `S21-033_20_w5b_check_docs.log` |
