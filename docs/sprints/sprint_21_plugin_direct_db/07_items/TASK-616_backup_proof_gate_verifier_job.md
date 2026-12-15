# TASK-616 — Backup proof gate/verifier job M-07

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-616 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — backup proof gate verifier job; AC-S21-07/14 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.8; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.8; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.8; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-608 / TASK-611, TASK-618 / FEAT-73 |
| Write scope / baseline | `src/backend/.../db/proof/**`, migration `V11.0.4__plugin_db_backup_proof.sql`, verifier job, test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Verifier HEAD artifact/checksum/key/size/location; cấp attestation token one-time TTL/scope; gate `op_assert_backup_proof` bắt token; fake metadata/mutation/key revoke/fingerprint fail-closed; audit.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-14 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Tạo verifier/gate trên bảng/function attestation/gate có sẵn trong V11.0.0 theo DES-DB §3.11–3.12/§4.4–4.5/§11.4; **không cần** V11.0.4.
- [x] Verifier job kiểm artifact thật/checksum/size/key registry rồi phát token one-time TTL/scope; gate `op_assert_backup_proof` consume token.
- [x] Test fake checksum/row, metadata mutation, expired/reused/wrong scope, key revoke, fingerprint, stale, retention.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI (UI N/A).
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** (exit 0) | 2026-12-08 |
| `PluginDbBackupProofPgTest` | **PASS** 7/7, PostgreSQL 16.16 `s21_dev_g` | Log `logs/sprint21-dev/package-g-tests-2026-12-08.log` |
| Fake artifact/checksum → không `VERIFIED`, không attestation; gate `_TOKEN_REQUIRED` | **PASS** | `PluginDbBackupProofPgTest#fakeChecksumFailsClosed` |
| Token one-time (`_TOKEN_CONSUMED`), sai operation (`_TOKEN_MISMATCH`), hết hạn (`_TOKEN_EXPIRED`) | **PASS** | `#tokenOneTimeAndScoped`, `#expiredTokenRejected` |
| Metadata mutation (`_CHECKSUM_MISMATCH`), key revoke (`_UNVERIFIABLE`) | **PASS** | `#metadataMutationAndKeyRevoke` |
| Fingerprint đổi (`_MISMATCH`), stale (`_STALE`), retention (`_EXPIRED`) | **PASS** | `#fingerprintMismatch`, `#staleAndExpiredRetention` |
| Audit `BACKUP_PROOF_ATTESTED`/`CHECK`/`DENIED`/`TOKEN_REJECTED`/`VERIFIER_ROLE_USED` | **PASS** | Cùng test matrix |

## 5. Bàn giao và lịch sử

**Files đổi (main):** `modules/plugin/db/proof/{PluginDbBackupProofService,PluginDbBackupProofGate}.java`; dùng chung `db/backup/PluginDbBackupArtifactVerifier` + `FilesystemPluginDbBackupArtifactVerifier`. Không sửa `db/api/**`, `db/dto/**`, V11.0.0/1/2, design/review.

**Files đổi (test):** `src/backend/src/test/java/.../plugin/db/proof/PluginDbBackupProofPgTest.java`, test harness `S21gTestDatabase.java`.

**Đã kiểm:** verifier HEAD/checksum/size/key thật trên filesystem; token 256-bit hash-only, TTL 300s, consume trong gate; fail-closed matrix đầy đủ. Actual log: `logs/sprint21-dev/package-g-tests-2026-12-08.log`.

**Chưa kiểm / residual:**
- Artifact storage adapter mới có FILESYSTEM; S3/MinIO chưa có client nên fail `_STORAGE_UNAVAILABLE` (không hạ chuẩn sang verify metadata).
- Gate consume token trước DDL qua hook `PluginMigrationExecutor.BackupProofGate` (interface không truyền token); nếu DDL fail sau gate, token đã consume và cần verifier phát token mới. Thiết kế cho phép phương án transaction riêng + re-issue.
- Residual artifact bị xóa trong TTL ≤300s sau HEAD; storage immutable/retention/alert là trách nhiệm ops.
- `public_key` descriptor hiện là `kms_ref` (chưa có KMS adapter trả public key thật).

**Bước tiếp:** PM giao QA/reviewer độc lập; QA bước 08 chạy M07-01..10 trong TR-S21-001. Không tự chuyển Done.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Wave 3A: verifier/gate + proof matrix PG16.16; chuyển In Review | HANDOFF-S21-011 1.0; DES-DB/ARCH/API 0.8; ADR-002 0.8 |
