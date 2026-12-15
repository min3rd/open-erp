# TASK-598 — Credential lifecycle issue/rotate/revoke

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-598 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — vòng đời credential issue/rotate/revoke; regression AC-S21-05 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-596, TASK-597, TASK-601, TASK-620 / TASK-599, TASK-608, TASK-619 / FEAT-71 |
| Write scope / baseline | `src/backend/.../modules/plugin/db/credential/**`, `.../db/resource/PluginDbConnectionResource.java`, test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Cấp/rotate/revoke credential theo (tenant, plugin); role generation `pdb_*`, binding `PENDING_DBA`; chỉ ACTIVE khi DBA settings APPLIED; TTL/rotation/revocation/audit.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-01, AC-S21-05, AC-S21-09 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] `PluginDbCredentialService` issue/rotate/revoke/expire/list/status dùng control role (`SET LOCAL ROLE openerp_control`) trong transaction ngắn; generation `pdb_<tenant8>_<pluginhash8>_g%08d`, binding `PENDING/PENDING_DBA`, credential chỉ `ACTIVE` sau khi DBA settings `APPLIED`; `VALID UNTIL`, `CONNECTION LIMIT`, `search_path`, timeout/application_name theo policy.
- [x] Preflight `openerp_provisioner`/`openerp_migrator`/`openerp_control`, membership `SET TRUE`, SUSET settings, schema/owner/app/reader role và admin membership; mọi thiếu hụt fail-closed `PLUGIN_DB_PROVISIONER_NOT_READY` + audit `PROVISIONER_NOT_READY`.
- [x] Resource `PluginDbConnectionResource` trả descriptor + password một lần, `Cache-Control: no-store`; internal endpoint xác thực service token (plugin_key/tenant từ token), platform list/rotate/revoke và tenant status; audit `ISSUE/ROTATE/REVOKE/EXPIRE/CONTROL_ROLE_USED/DENY`.
- [x] Test issue→gate→activate, rotate generation mới, revoke xóa secret + chặn kết nối mới, TTL expiry, cross-tenant 404/0 row, secret không có trong DB plaintext/list response.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành (DES-DB 0.8 §3.1/§3.3/§5.3/§12, DES-API 0.8 §4–§7/§9); diff trong write scope Package D.
- [x] Backend test trên PostgreSQL 16.16 thật (`openerp-postgres-primary`, DB `openerp_test`), không H2/mock; frontend N/A nên không viết `.spec.ts`.
- [x] Tenant isolation: mọi query `(tenant_id, plugin_key)` + GUC; 4 khuôn mẫu API; UI N/A (không áp dụng i18n/stable ID).
- [ ] Reviewer/QA xác nhận (Developer không tự đánh Done/QA Pass).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | PASS (exit 0, 2026-12-08 20:22 +07) | Terminal/Sprint 21 dev |
| `mvn ... test -Dtest=PluginDbSecretStoreTest,PluginDbSettingsGateTest,PluginDbCredentialLifecycleTest -DfailIfNoTests=false -Dopenerp.plugin.db.backup.root=target/s21-backup -Dopenerp.plugin.db.restore.drill.database=openerp_test` | PASS: 15 tests, 0 failure/error/skip, BUILD SUCCESS; issue/rotate/revoke/expiry/cross-tenant | [surefire credential](../../../../logs/sprint21-dev/package-d-credential-surefire.txt), [isolated 15/15 log](../../../../logs/sprint21-dev/package-d-tests.log) |
| Route probe (không token) sau khi tách class root | internal 401 `PLUGIN_DB_SERVICE_TOKEN_REQUIRED`; platform 401; tenant 401 — route đăng ký đúng | [package-d-route-probe.log](../../../../logs/sprint21-dev/package-d-route-probe.log) |
| Hai config override thuộc package khác (`db/backup`) | Ghi nhận blocker môi trường, xem mục 5 | — |

## 5. Bàn giao và lịch sử

**File đã đổi (main):** `db/credential/PluginDbCredentialService.java`; `db/resource/PluginDbConnectionResource.java` (gồm internal/platform/tenant resource roots trong cùng file theo write scope); `db/settings/PluginDbSettingsGate.java`, `PluginDbSettingsJob.java`; `db/secret/SecretStore*.java`.

**File test:** `db/credential/PluginDbCredentialLifecycleTest.java`, `db/credential/PluginDbTestFixture.java`; `db/settings/PluginDbSettingsGateTest.java`; `db/secret/PluginDbSecretStoreTest.java`.

**Đã kiểm:** compile PASS; 15/15 test PASS trên PostgreSQL 16.16 thật. **Chưa kiểm:** platform JWT flow end-to-end (cần platform session/Redis), mTLS HTTP, PgBouncer/session-pooling, multi-instance quota.

**Rủi ro/blocker:**
- Full-suite boot cần hai config override của package `db/backup` (ngoài scope); nếu không, Quarkus fail startup trước khi test chạy.
- API internal dùng service token; audience chấp nhận `plugin-db` (mới) và `plugin-data` (token helper hiện hành) để tương thích. Cần QA xác nhận token issuance thực tế.
- `GRANT CONNECT ON DATABASE` cho `pdb_*` không thực hiện bởi service (cần quyền DB owner); deployment phải giữ PUBLIC CONNECT hoặc grant tường minh. Test grant thủ công.
- `openerp_control` cần admin membership trên `<schema>_app`/reader; preflight fail-closed nếu thiếu. `TenantDatasourceService` hiện chưa tạo admin membership này — cần runbook/provisioning bổ sung.
- Repeated issue trả lại descriptor của credential ACTIVE (đọc secret từ store) để plugin reconnect; secret vẫn không xuất hiện ở list/status/log. QA cần chốt semantics "một lần" theo idempotency.

**Bước tiếp:** PM giao QA kiểm API no-store/leak/revoke; reviewer đối soát class-root split (do collision routing với `/api/v1/internal`) và design 0.8.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-12-08 | Developer triển khai credential lifecycle + resource; test 15/15 PASS; bàn giao `In Review` | HANDOFF-S21-008 1.0; DES-DB/API 0.8; evidence `logs/sprint21-dev/package-d-*` |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
