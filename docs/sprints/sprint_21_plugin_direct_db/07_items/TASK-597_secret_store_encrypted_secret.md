# TASK-597 — SecretStore và secret mã hóa một lần

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-597 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — secret store mã hoá; regression AC-S21-01/05/12 Pass, secret scan 0 |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-596 / TASK-598, TASK-608, TASK-619 / FEAT-71 |
| Write scope / baseline | `src/backend/.../modules/plugin/db/secret/**`, config secret manager, test `.../db/secret/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

SPI `SecretStore` + implementation encrypted DB/Vault-ready; secret chỉ trả một lần, không log/không plaintext DB; xóa/rotate theo TTL.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-01, AC-S21-05, AC-S21-12 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Tạo SPI `SecretStore` (`put/get/rotate/delete`, overload nhận `Connection` để ghi secret cùng transaction credential); `EncryptedDatabaseSecretStore` AES-256-GCM lưu `ciphertext`/`nonce`/`key_version` trong `core_meta.plugin_db_secret`; key lấy từ `openerp.plugin.db.secret.encryption-key` (fallback `openerp.security.aes-key`), thiếu/sai key fail-closed `PLUGIN_DB_SECRET_UNAVAILABLE`; `VaultSecretStore` KV v2 chọn qua `openerp.plugin.db.secret.provider=VAULT`, thiếu address/token fail-closed.
- [x] `SecretString` redacted `toString`; descriptor issue đặt `Cache-Control: no-store`, `Pragma: no-cache`, `X-Content-Type-Options: nosniff`; platform list/status không trả secret/ciphertext/`secret_ref`.
- [x] Test round-trip/rotate/delete, ciphertext không chứa plaintext, cross-tenant trả rỗng, fingerprint HMAC một chiều, thiếu key/Vault chưa cấu hình fail-closed.
- [x] Không có secret thật trong code/docs/log; test dùng secret sinh ngẫu nhiên.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành (DES-DB 0.8 §3.2, DES-API 0.8 §4.2/§14.2); diff trong write scope Package D.
- [x] Backend test trên PostgreSQL 16.16 thật (`openerp-postgres-primary`, DB `openerp_test`), không H2/mock; frontend N/A nên không viết `.spec.ts`.
- [x] Tenant isolation: mọi câu lệnh secret có `tenant_id` + GUC `app.current_tenant_id`; 4 khuôn mẫu API dùng `PluginDbApiTemplates`/`ApiResponse`; UI N/A.
- [ ] Reviewer/QA xác nhận (Developer không tự đánh Done/QA Pass).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | PASS (exit 0, 2026-12-08 20:22 +07) | Terminal/Sprint 21 dev |
| `mvn -f src/backend/pom.xml test -Dtest=PluginDbSecretStoreTest,PluginDbSettingsGateTest,PluginDbCredentialLifecycleTest -DfailIfNoTests=false -Dopenerp.plugin.db.backup.root=target/s21-backup -Dopenerp.plugin.db.restore.drill.database=openerp_test` | PASS: 15 tests, 0 failure/error/skip, BUILD SUCCESS (1m22s); PostgreSQL 16.16 | [surefire secret](../../../../logs/sprint21-dev/package-d-secret-surefire.txt), [isolated 15/15 log](../../../../logs/sprint21-dev/package-d-tests.log) |
| Chạy isolated JUnit (cùng classes, DB thật) khi shared build bị agent khác ghi đè `target/` | PASS 15/15; route probe internal/platform/tenant đăng ký đúng | [package-d-tests.log](../../../../logs/sprint21-dev/package-d-tests.log), [route probe](../../../../logs/sprint21-dev/package-d-route-probe.log) |
| Hai config override ở trên là của package khác (`db/backup` khai báo property không default); không sửa ngoài scope | Ghi nhận blocker môi trường, xem mục 5 | — |

## 5. Bàn giao và lịch sử

**File đã đổi (main):** `db/secret/SecretStore.java`, `SecretStoreException.java`, `SecretCipher.java`, `SecretFingerprint.java`, `EncryptedDatabaseSecretStore.java`, `VaultSecretStore.java`, `SecretStoreRouter.java`; `db/credential/PluginDbCredentialService.java`; `db/settings/PluginDbSettingsGate.java`, `PluginDbSettingsJob.java`; `db/resource/PluginDbConnectionResource.java`.

**File test:** `db/secret/PluginDbSecretStoreTest.java`; `db/credential/PluginDbTestFixture.java`, `db/credential/PluginDbCredentialLifecycleTest.java`; `db/settings/PluginDbSettingsGateTest.java`.

**Đã kiểm:** compile PASS; test 15/15 PASS trên PostgreSQL 16.16 thật (issue/rotate/revoke, ciphertext không plaintext, cross-tenant, rotate/delete, thiếu key fail-closed). **Chưa kiểm:** Vault server thật (chưa có instance; chỉ test fail-closed khi thiếu config), QA browser/API độc lập, full-suite (đang bị package khác).

**Rủi ro/blocker:**
- Full-suite/shared test boot cần override `openerp.plugin.db.backup.root` và `openerp.plugin.db.restore.drill.database` do package khác (`db/backup`) khai báo `@ConfigProperty` không default; ngoài write scope Package D.
- Handoff 1.0 ghi DES-DB 0.7/DES-API 0.6 nhưng tài liệu hiện hành 0.8 tự ghi "Design ready NOT READY"; PM work order xác nhận READY — cần PM/Architect chốt version cuối trong gate.
- `ALTER ROLE ... PASSWORD '<literal>'` là giới hạn DDL PostgreSQL; service không log SQL/password nhưng server log của session app có thể chứa literal nếu `log_statement=all` — residual cần ops/log-redaction.
- GUC/RLS: secret store và credential table dùng `app.current_tenant_id`; connection mở bằng datasource identity (prod phải là `openerp_app`). Nếu deployment dùng identity khác, preflight/RLS fail-closed.

**Bước tiếp:** PM chuyển QA kiểm API issue/rotate/revoke/no-store, leak scan log/DB; reviewer độc lập xác nhận design 0.8.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-12-08 | Developer triển khai SPI encrypted/Vault-ready, test secret và bàn giao `In Review`; ghi actual/blocker | HANDOFF-S21-008 1.0; DES-DB/API 0.8; evidence `logs/sprint21-dev/package-d-*` |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
