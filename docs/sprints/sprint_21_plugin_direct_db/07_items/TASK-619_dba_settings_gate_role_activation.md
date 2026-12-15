# TASK-619 — DBA settings gate và role activation

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-619 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — DBA settings gate/role activation; AC-S21-03 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-597, TASK-601, TASK-620 / TASK-598 / FEAT-71 |
| Write scope / baseline | `src/backend/.../modules/plugin/db/settings/**`, job/scheduler config, test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Role generation chỉ LOGIN sau khi DBA settings APPLIED; deadline chưa APPLIED → drop role + audit; job interface idempotent, fail-closed.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-01, AC-S21-05 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] `PluginDbSettingsGate`: `applyPendingSettings(role)` chỉ áp `ALTER ROLE ... SET log_statement='all'`, `log_parameter_max_length=0`, `log_min_duration_statement=-1` rồi đánh binding `APPLIED` + `settings_applied_at/by`; role giữ `NOLOGIN` (không cấp LOGIN). `sweep()/runOnce()` xử lý pending: quá `created_at + openerp.plugin.db.settings.deadline-seconds` (default 900) → `ALTER ROLE ... VALID UNTIL 'now'`, terminate, `DROP ROLE`, binding `REVOKED`, audit `LOG_SETTINGS_PENDING`; idempotent.
- [x] Audit `LOG_SETTINGS_APPLIED`/`LOG_SETTINGS_PENDING` qua `openerp_migrator`; không log password/secret. `PluginDbSettingsJob` dùng Vert.x periodic, mặc định tắt (`openerp.plugin.db.settings.jobs-enabled=false`), chạy worker thread.
- [x] Test PENDING → APPLIED (role vẫn NOLOGIN, settings đúng, audit 1 lần), deadline → drop role + REVOKED + audit, invalid role name 400; credential activation do TASK-598 đảm nhiệm.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành (DES-DB 0.8 §5.1/§12/§14, M-02/S-26 không đổi); diff trong write scope Package D.
- [x] Backend test trên PostgreSQL 16.16 thật (`openerp-postgres-primary`, DB `openerp_test`), không H2/mock; frontend N/A nên không viết `.spec.ts`.
- [x] Không có UI; 4 khuôn mẫu API không áp dụng cho job. Audit append-only; không log secret.
- [ ] Reviewer/QA xác nhận (Developer không tự đánh Done/QA Pass).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | PASS (exit 0, 2026-12-08 20:22 +07) | Terminal/Sprint 21 dev |
| `mvn ... test -Dtest=PluginDbSecretStoreTest,PluginDbSettingsGateTest,PluginDbCredentialLifecycleTest -DfailIfNoTests=false -Dopenerp.plugin.db.backup.root=target/s21-backup -Dopenerp.plugin.db.restore.drill.database=openerp_test` | PASS: 15 tests, 0 failure/error/skip; settings PENDING/APPLIED/EXPIRED PASS | [surefire settings](../../../../logs/sprint21-dev/package-d-settings-surefire.txt), [isolated 15/15 log](../../../../logs/sprint21-dev/package-d-tests.log) |
| Hai config override thuộc package khác (`db/backup`) | Ghi nhận blocker môi trường, xem mục 5 | — |

## 5. Bàn giao và lịch sử

**File đã đổi (main):** `db/settings/PluginDbSettingsGate.java`, `db/settings/PluginDbSettingsJob.java`; `db/credential/PluginDbCredentialService.java` (activation sau APPLIED); `db/resource/PluginDbConnectionResource.java`.

**File test:** `db/settings/PluginDbSettingsGateTest.java`; `db/credential/PluginDbCredentialLifecycleTest.java`, `PluginDbTestFixture.java`; `db/secret/PluginDbSecretStoreTest.java`.

**Đã kiểm:** compile PASS; 15/15 test PASS trên PostgreSQL 16.16 thật. Role NOLOGIN sau APPLIED; settings đúng; deadline drop + audit; job idempotent. **Chưa kiểm:** scheduler chạy thật trong deployment (job mặc định tắt), DBA identity tách biệt (`openerp.plugin.db.settings.dba.username`), alert/metric.

**Rủi ro/blocker:**
- Job cần DBA identity có quyền SUSET; nếu dùng datasource `openerp_app` sẽ `42501` → fail-closed `PLUGIN_DB_PROVISIONER_NOT_READY`. Deployment phải cấu hình `openerp.plugin.db.settings.dba.username/password` hoặc chạy gate bằng DBA/superuser theo runbook.
- `DROP ROLE` chạy qua `SET LOCAL ROLE openerp_control`; nếu control thiếu admin option (role do DBA tạo ngoài control) thì drop fail → job ghi `failed`, cần ops xử lý.
- Deadline dùng `created_at + settings.deadline-seconds`; chưa có cột deadline riêng (không sửa migration V11 theo scope).
- Full-suite boot cần hai config override của package `db/backup` (ngoài scope).

**Bước tiếp:** PM giao QA kiểm job/deadline trên DB thật; reviewer xác nhận M-02 và design 0.8.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-12-08 | Developer triển khai settings gate/job; test PENDING/APPLIED/EXPIRED PASS; bàn giao `In Review` | HANDOFF-S21-008 1.0; DES-DB 0.8; evidence `logs/sprint21-dev/package-d-*` |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
