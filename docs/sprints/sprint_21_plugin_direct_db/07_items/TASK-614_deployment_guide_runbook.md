# TASK-614 — Deployment guide/runbook plugin DB

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-614 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **In Review — đã bổ sung `CONF 1.3` (`M-12` Phương án B ops replay runbook, `PgBouncer` session + `auth_query` 6432, `MinIO` bucket, `Vault` KV v2 8200, replica 5433/DEDICATED, `Prometheus`, `S-30`); runbook 1.1** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập; DBA/ops xác nhận trước production |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A); [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.6 |
| depends_on / blocks / parent | TASK-601, TASK-608, TASK-616, TASK-620, TASK-628, TASK-629, TASK-630 / TASK-618 / FEAT-74 |
| Write scope / baseline | `docs/07_deployment_guides/plugin_db_direct_access_deployment_guide.md` (mới), `plugin_manager_infrastructure_guide.md` / `develop` `86198b68` + working tree Sprint 21 docs 0.8; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Hướng dẫn DBA/bootstrap role, settings SUSET, direct endpoint/PgBouncer session, backup/restore drill pre-provisioned, proof token, rotation/revoke, troubleshooting; không secret.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-14, AC-S21-15 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.8 / ADR-002 0.8 / DES-ARCH-API 0.8 | `check-docs` PASS (2026-12-08); QA/DBA đọc runbook: Not Run |

## 3. Các thao tác

- [x] Viết runbook lệnh thật `pg_dump`/`pg_restore --role=<schema>_owner --schema`, drill pre-provisioned, drop/reprovision contract view, cleanup.
- [x] Bootstrap `openerp_control`/`openerp_provisioner`/`openerp_verifier`; membership/SUSET; `REVOKE CREATE/CONNECT PUBLIC`; DBA settings job; direct endpoint.
- [x] Bổ sung thứ tự bootstrap `PostgreSQL 16 → roles → PgBouncer session+auth_query 6432 → MinIO bucket openerp-plugin-backups → Vault KV v2 8200 → replica 5433/DEDICATED → Prometheus/alert`.
- [x] PgBouncer `pool_mode=session` + `op_pgbouncer_lookup` (không transaction pooling), MinIO/S3 + `FILESYSTEM`, Vault KV v2, `openerp.plugin.db.replica.*`, `/q/metrics`.
- [x] Bổ sung runbook issue credential + mode rollout từng plugin `GATEWAY → SHADOW_READ → DIRECT → GATEWAY`, fail-closed, audit `MODE_CHANGE`.
- [x] Bổ sung M-12 Phương án B ops replay (`ack-timeout 1800s` > retry/DLQ, startup fail-closed, inbox check + audit + alert, residual `R-S21-19`) và S-30 legacy rollback (`410 ENTITY_WRITE_PROXY_RETIRED`).
- [x] Production restore dùng `--clean --if-exists --single-transaction --exit-on-error --role=<schema>_owner --schema`; D-19 TOC filter; `DROP ROLE prs_*` đúng thứ tự.
- [x] Proof token/attestation, rotation/revoke, troubleshooting, residual risk; check-docs PASS; UI N/A có lý do.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Runbook dùng PostgreSQL 16.x thật, không H2/mock; frontend không viết `.spec.ts` (doc-only).
- [x] Tenant isolation, 4 khuôn mẫu API (link DES-API), i18n/Zero-Emoji/stable ID nếu có UI; UI N/A có lý do.
- [ ] Reviewer/QA/DBA xác nhận runbook; QA bước 08 chạy lệnh thật và ghi `TR-S21-001`.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` (full default) | **PASS** — 51 markdown, 1.879 link, 664 item, 22 document ID, 0 error, exit 0 | Chạy 2026-12-14; log `08_testing/evidence/logs/S21-033_20_w5b_check_docs.log` |
| Tự kiểm emoji/secret trong 5 file trong write scope | **PASS** — 0 emoji; 0 dev secret/private key (chỉ placeholder/biến môi trường) | Script Unicode + grep 2026-12-14 |
| Chạy `pg_dump`/`pg_restore`/bootstrap thật trên môi trường QA | **Not Run** | QA bước 08; runbook đối chiếu code `PluginDbPgToolRunner`/`PluginDbRestoreClient`, không phải kết quả QA |
| PgBouncer session, API runtime, Q14 E2E | **Not Run** | QA bước 08; transaction pooling không hỗ trợ |
| UI/screenshot | **N/A** | Sprint 21 không có UI; không tạo ảnh giả |

## 5. Bàn giao và lịch sử

**Files đổi:**

- `docs/07_deployment_guides/plugin_db_direct_access_deployment_guide.md` (mới, version 1.1)
- `docs/07_deployment_guides/plugin_manager_infrastructure_guide.md`

**Đã kiểm:** `check-docs` full **PASS** — 51 markdown, 1.879 link, 664 item, 22 document ID, 0 error, exit 0 (log `S21-033_20_w5b_check_docs.log`); rà link DES-DB 0.12/DES-ARCH 0.12/DES-API 1.4/ADR 0.9/1.2/REV 1.6; rà emoji = 0; không có secret thật (chỉ placeholder và biến môi trường). Đối chiếu code thật: `docker-compose.yml`, `docker/pgbouncer/pgbouncer.ini`, `docker/postgres/init/04-create-plugin-db-roles.sql`/`06-pgbouncer-auth.sql`, `PluginDbPgToolRunner`, `PluginDbRestoreClient`, `application.properties` Sprint 21 (`pgbouncer`, `replica`, `secret.vault`, `backup.s3`, `q/metrics`).

**Chưa kiểm:** chạy thật bootstrap/`pg_dump`/`pg_restore`/proof gate/rotation trên môi trường QA; DBA duyệt production; PgBouncer session + `auth_query`; ảnh UI (N/A). Runbook không thay `TR-S21-001`; evidence trích từ DES/REV là actual của thiết kế/reviewer, không phải của item này.

**Rủi ro/blocker:** production restore phụ thuộc Core drop/reprovision `api_*_v` + re-grant ACL; thiếu bước này sẽ fail hoặc mất quyền; drill DB/schema phải pre-provision (DBA/ops), nếu không `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`; PgBouncer transaction pooling không hỗ trợ; A1/M-12 residual hẹp; S-30 legacy phải retire sau P4; proof gate/attestation runtime chưa QA.

**Việc tiếp theo:** PM/reviewer và DBA đọc runbook; QA bước 08 chạy bootstrap/backup/restore drill/proof/rotation/mode rollout trên PostgreSQL 16.x thật, ghi `TR-S21-001`; không chuyển Done trước xác nhận.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer viết runbook deployment direct DB + cập nhật infrastructure guide; check-docs PASS; ghi N/A UI | HANDOFF-S21-011 1.0; DES/ADR 0.8; REV 1.3 |
| 0.3 | 2026-12-12 | PM đồng bộ `CONF 1.3` (A1/A3) & `HANDOFF-S21-028`: cần bổ sung runbook `M-12` Phương án B ops replay, `PgBouncer` session + `auth_query`, `MinIO`, `Vault`, `Prometheus`, network policy dispatch-only | CONF-S21-001 1.3; HANDOFF-S21-028 |
| 0.4 | 2026-12-14 | Developer W5-B hoàn tất bổ sung `CONF 1.3`: runbook 1.1 thêm thứ tự bootstrap 7 bước, PgBouncer session+auth_query 6432, MinIO bucket `openerp-plugin-backups`, Vault KV v2 8200, replica 5433/DEDICATED, Prometheus `/q/metrics`, mode rollout + audit `MODE_CHANGE`, M-12 ops replay, S-30 rollback, production restore `--single-transaction --exit-on-error`; cập nhật infrastructure guide; `check-docs` PASS (51 file/1.879 link/0 error); giữ `In Review`, không tuyên bố Done/QA Pass | HANDOFF-S21-033 (W5-B); CONF 1.3; DES 0.12/1.4; REV 1.6; log `S21-033_20_w5b_check_docs.log` |
