# HANDOFF-S21-011 — Developer Wave 3A (backup/restore/health/proof + guides)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-011 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Wave 3A sau Wave 2 E/F** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.8 + Wave 1/2 code; PostgreSQL 16.16 thật, Redis 7.2 |
| Input | [DES-DB 0.8](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md), [DES-ARCH 0.8](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md), [DES-API 0.8](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md), [ADR-002 0.8](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md), [REV-S21-001 1.3](../09_review/01_REV-S21-001_independent_design_review.md) PASS, HANDOFF-S21-007/008/010, evidence 0.6/0.7/0.8 |
| Lưu ý | Bảng backup/restore/health/key/attestation **đã có trong V11.0.0** (Package A) — không tạo lại; chỉ bổ sung cột/function/index còn thiếu bằng migration idempotent. S-26 đã sửa `action varchar(64)` + 3 action. |

## Package G — Backup/restore/health/proof (TASK-608, TASK-616, TASK-617)

- **Write scope:** `src/backend/src/main/java/.../modules/plugin/db/backup/**`, `.../db/restore/**`, `.../db/health/**`, `.../db/proof/**`, resource tương ứng; migration `V11.0.3__plugin_db_backup_restore_health.sql`/`V11.0.4__plugin_db_backup_proof.sql` **chỉ nếu cần** (idempotent); test `.../db/backup/**`, `.../db/restore/**`, `.../db/proof/**`; cập nhật `TASK-608/616/617_*.md`.
- **Không ghi:** V11.0.0/1/2 (Package A/E), `db/credential/**`, `db/dto/**`/`db/api/**`, SDK, design/review; không commit.
- **Output:** service/API backup issue/complete/fail, restore/drill, health push/aggregate; verifier HEAD/checksum/key + attestation token one-time TTL/scope; gate `op_assert_backup_proof` bắt token; audit `RESTORE_CONTRACT_VIEW_*` (3 action S-26), `BACKUP_PROOF_*`; restore drill pre-provisioned `--role=<schema>_owner --schema` không `--clean`; production drop/reprovision `api_*_v` + re-grant ACL; owner/`DROP ROLE prs_*` rc=0; DB thiếu `3D000` → `_DRILL_UNAVAILABLE`; health stale/circuit.
- **Kiểm chứng:** PostgreSQL 16.16 thật (`s21_dev_g`/`s21g_*`): drill 4 row/owner/fingerprint; production có contract view 4 row/owner/reprovision/re-grant; drop role rc=0; proof fake metadata/checksum/key/location/token/mutation/key revoke/fingerprint/stale/retention; health stale/tenant spoof; log actual.

## Package H — Developer/deployment guides (TASK-613, TASK-614)

- **Write scope:** `docs/08_developer_guides/create_new_plugin_guide.md`, `docs/08_developer_guides/plugin_db_direct_access_guide.md` (mới), `docs/07_deployment_guides/plugin_db_direct_access_deployment_guide.md` (mới), `docs/07_deployment_guides/plugin_manager_infrastructure_guide.md`, `docs/08_developer_guides/00_READING_GUIDE.md`; cập nhật `TASK-613/614_*.md`.
- **Không ghi:** design/review/confirmation/rules, code.
- **Output:** mô hình direct DB (descriptor/pool/SQL/ORM, cấm DDL, contract view, config/secret, dual-mode); runbook DBA bootstrap role `openerp_control/provisioner/verifier`, SUSET, direct endpoint/PgBouncer session, `pg_dump/pg_restore --role`, drill pre-provisioned, proof token, rotation/revoke, troubleshooting; không secret; UI N/A có lý do.
- **Kiểm chứng:** `check-docs` exit 0; link tới DES/ADR/REV; không sửa Sprint 19/20.

## Bàn giao chung

- Cập nhật task file `In Progress` → `In Review`; ghi file đổi/lệnh/actual/blocker; không tự `Done`.
- Trả PM: task ID, file đổi, build/test, actual, Blocked/Not Run, rủi ro. Không tuyên bố Sprint Done/QA Pass/DoD.
- Nếu phụ thuộc DTO/credential chưa sẵn, code theo contract và ghi Blocked runtime; không sửa package khác.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo Wave 3A (G backup/restore/health/proof 608/616/617; H guides 613/614) | READ 1.6; REV 1.3; DES 0.8 |
