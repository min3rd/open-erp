# TASK-608 — Backup/restore/health contract + drill M-06/M-08/M-09

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-608 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — backup/restore/health contract + drill; AC-S21-07/11/14 Pass (Q13 E2E) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.8; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.8; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.8; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-597, TASK-598, TASK-605, TASK-606 / TASK-616, TASK-617, TASK-611 / FEAT-73 |
| Write scope / baseline | `src/backend/.../db/backup/**`, `.../db/restore/**`, `.../db/health/**`, migration `V11.0.3__plugin_db_backup_restore_health.sql`, resource, test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Bảng/functions backup/restore/health; API issue/complete/fail backup, restore/drill, health push/aggregate; restore drill pre-provisioned `--role=<schema>_owner --schema` không `--clean`; production drop/reprovision contract view + re-grant; owner/`DROP ROLE` cleanup.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-14 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Tạo service/resource theo DES-DB §3.8–3.12/§11; `openerp_verifier` least privilege. V11.0.0 đã có đủ bảng/function nên **không cần** V11.0.3/V11.0.4.
- [x] Restore service: preflight catalog DB/schema/owner/`pg_has_role SET`; drill/production `--role=<schema>_owner`; production `--clean --if-exists` + drop/reprovision `api_*_v` + re-grant ACL.
- [x] Test drill 4 row/owner/fingerprint; production có view 4 row/owner; `DROP ROLE prs_*` rc=0; fail-closed DB thiếu `3D000` → `_DRILL_UNAVAILABLE`.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI (UI N/A).
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** (exit 0) | 2026-12-08, JDK 21 |
| `mvn -f src/backend/pom.xml -Dtest=PluginDbRestorePgTest test` | **PASS** 3/3 | PostgreSQL 16.16 `s21_dev_g` + `s21g_drill_*`; log `logs/sprint21-dev/package-g-tests-2026-12-08.log` |
| Drill: `pg_restore --role=<owner> --no-owner --no-privileges --schema=<schema>` (không `--clean`) | **PASS** rc=0; 4 row; table/sequence owner `<schema>_owner`; fingerprint drill = backup; `DROP ROLE prs_*` rc=0; drill DB drop | `PluginDbRestorePgTest#drillRestoresAndCleansUp` |
| Production: Core drop `api_*_v` → `pg_restore --role=<owner> --schema --clean --if-exists` → re-grant ACL + reprovision view (owner `openerp_meta`, 4 row) | **PASS** rc=0; view owner `openerp_meta`; consumer view 4 row; producer app 4 row; audit `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION` | `PluginDbRestorePgTest#productionRestoreReprovisionsContractViewAndGrants` |
| DB drill thiếu | **PASS** `503 PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`, không mở restore run | `PluginDbRestorePgTest#missingDrillDatabaseFailsClosed` |

## 5. Bàn giao và lịch sử

**Files đổi (main):** `modules/plugin/db/backup/{PluginDbControlSupport,PluginDbBackupArtifactVerifier,FilesystemPluginDbBackupArtifactVerifier,PluginDbBackupService,PluginDbInternalAuth,PluginDbBackupResource}.java`; `modules/plugin/db/restore/{PluginDbRestoreService,PluginDbRestoreResource}.java`. Không sửa V11.0.0/1/2, `db/credential/**`, `db/dto/**`, `db/api/**`, SDK, design/review. Không tạo migration mới (bảng/function đã đủ trong V11.0.0).

**Files đổi (test):** `src/backend/src/test/java/.../plugin/db/restore/PluginDbRestorePgTest.java`; test harness dùng chung `.../plugin/db/proof/S21gTestDatabase.java` (chỉ test).

**Đã kiểm:** compile; 13 test Package G trên PostgreSQL 16.16 thật (`s21_dev_g`/`s21g_drill_*`), không dùng `openerp_dev`/`openerp_test`. Actual: drill 4 row/owner/fingerprint; production view 4 row/owner/reprovision/re-grant; `DROP ROLE` rc=0; DB thiếu fail-closed. Log: `logs/sprint21-dev/package-g-tests-2026-12-08.log`.

**Chưa kiểm / residual:**
- Chưa có adapter storage S3/MinIO và KMS: `upload_credential`/`public_key`/decryption key là một lần trong bộ nhớ, không lưu DB; S3/MinIO trả `_STORAGE_UNAVAILABLE` (FILESYSTEM là implementation thật duy nhất).
- Chưa set `tenant_plugins.status='RESTORING'` vì enum `TenantPluginStatus` hiện không có giá trị này (ngoài write scope); production restore chỉ revoke credential direct (khi bean credential sẵn) trước khi cấp `prs_*`.
- Production reissue credential phụ thuộc DBA settings gate; lần `complete` đầu có thể trả `422 PLUGIN_DB_RESTORE_VERIFY_FAILED` reason `CREDENTIAL_REISSUE`, retry sau khi gate `APPLIED` (service cho phép retry vì run FAILED).
- Evidence PG16.16: `pg_dump --exclude-table=api_*_v` **không** loại VIEW khỏi dump; test phải filter TOC (`pg_restore -L`) theo S-21. Plugin runtime/runbook phải làm bước filter TOC này.
- Proof residual artifact bị xóa trong TTL ≤300s sau HEAD (đã ghi trong DES; gate không gọi storage).
- Platform health/backup/restore list yêu cầu `tenant_id` tường minh (RLS app role); cross-tenant list chưa mở.
- Tenant `DEDICATED` (DB riêng)/read-replica chưa được route trong descriptor/restore preflight; hiện dùng endpoint chung `quarkus.datasource` (cần bổ sung khi DEDICATED vào phạm vi QA).

**Bước tiếp:** PM giao QA/reviewer độc lập; QA bước 08 chạy lại luồng end-to-end + đối chiếu TR-S21-001 canonical. Không tự chuyển Done.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Wave 3A: triển khai backup/restore service + resource; test PG16.16 thật; chuyển In Review | HANDOFF-S21-011 1.0; DES-DB/ARCH/API 0.8; ADR-002 0.8 |
