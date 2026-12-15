# REFACTOR-9 — Migration tooling checksum/rollback

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REFACTOR-9 / Refactor / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **Medium** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — CLI checksum normalized/rollback 21/21 PASS + validate 9/9 plugin (W1-D); AC-S21-06 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-12 / [HANDOFF-S21-030](00_HANDOFF-S21-030_stage07_wave1.md) 1.0 (Gói W1-D); [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12 (§10.1–§10.4); [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [TASK-606](TASK-606_migration_checksum_rollback_lock.md) 0.2 |
| depends_on / blocks / parent | TASK-606 / TASK-618 / FEAT-73 |
| Write scope / baseline | `tools/open-erp-cli/**`, `docs/sprints/sprint_21_plugin_direct_db/07_items/REFACTOR-9_migration_tooling_checksum_rollback.md` (W1-D; không sửa `plugins/*/plugin.json` hay `src/backend/**`) / nhánh `feat/sprint-21-plugin-direct-db` + `REV-S21-001` 1.6 PASS |

## 1. Mục tiêu và scope

Chuẩn hóa công cụ CLI `tools/open-erp-cli` cho metadata migration Sprint 21 (`DES-DB-S21-001` 0.12 §10.1–§10.4 và parity 100% với `PluginMigrationExecutor.java` tại `TASK-606`):
- Hàm tính checksum normalized SHA-256 (UTF-8, bỏ BOM `\uFEFF`, chuẩn hóa `CRLF`/`CR` → `LF`, prefix `sha256:` + 64 hex thường).
- Validator manifest 2.1 fail-closed cho `version` duy nhất (SemVer), `checksum`, cặp `rollback_file`/`rollback_checksum`, `destructive`/`requires_backup`/`transactional`, chặn path traversal / absolute path, và kiểm tra file thật + checksum trên đĩa.
- Scaffold/template (`create`), generator (`generate entity/field/relation`), `upgrade`, `rollout`, lệnh helper `checksum`, `README.md` và bộ unit/CLI tests.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-06, AC-S21-07 | Normalized SHA-256 parity với `PluginMigrationExecutor.java`; fail-closed rollback file/checksum, duplicate version, path traversal, `destructive=true` thiếu `requires_backup=true`; scaffold template mới + `upgrade`/`rollout`/`checksum` | CONF 1.3; DES-DB 0.12 §10.1–§10.4; TASK-606 0.2 | `npm test` tại `tools/open-erp-cli`: **PASS 21/21** (0 fail); `open-erp validate --dir plugins/*`: **PASS 9/9** |

## 3. Các thao tác

- [x] Chuẩn hóa `normalizeMigrationText`, `normalizedMigrationChecksum`, `normalizedMigrationChecksumFile` tại `src/lib/checksum.js` và re-export tại `src/lib/manifest.js` (bỏ UTF-8 BOM `\uFEFF`, chuẩn hóa `\r\n` & `\r` → `\n`, prefix `sha256:`, khớp `PluginMigrationExecutor.checksum(byte[])`).
- [x] Bổ sung `validateMigrationFilePath` và `validateMigrations` trong `src/lib/manifest.js` (gọi từ `validateManifest`, `validate`, `inspect`, `rollout`):
  - Kiểm `version` SemVer không trùng lặp (`PLUGIN_DATA_MIGRATION_VERSION_DUPLICATE`).
  - Kiểm `checksum` đúng format `sha256:<64 hex>` và khớp file thật trên đĩa (`PLUGIN_MIGRATION_CHECKSUM_MISMATCH`).
  - Fail-closed cặp `rollback_file`/`rollback_checksum` (`PLUGIN_MIGRATION_ROLLBACK_MISSING`, `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`).
  - Kiểm `destructive`/`requires_backup`/`transactional` kiểu boolean; fail-closed `PLUGIN_DB_BACKUP_PROOF_REQUIRED` khi `destructive: true` hoặc `transactional: false` mà thiếu `requires_backup: true`.
  - Chặn path traversal (`..`), NUL byte, absolute path (`/`, `\`, `C:`) và đường dẫn con trong `file`/`rollback_file` (`PLUGIN_DATA_MIGRATION_FILE_INVALID`) + kiểm containment trong `migrations/`.
- [x] Cập nhật `src/lib/templates.js` và `src/commands/generate.js` sinh `migrations/V1.0.0__init.sql` + `migrations/V1.0.0__init.down.sql` (và cặp `.sql`/`.down.sql` cho `generate entity/field/relation`) kèm `checksum`, `rollback_file`, `rollback_checksum`, `destructive: false`, `requires_backup: false`.
- [x] Cập nhật `src/commands/upgrade.js` (kiểm/backfill normalized checksum, liên kết `.down.sql` cùng tên, bổ sung `destructive`/`requires_backup` với backup `.open-erp/upgrade-*`), `src/commands/rollout.js` (preflight `migration checksums & rollback` trên đĩa), thêm lệnh `src/commands/checksum.js` (`open-erp checksum <file>` & `--update`) và cập nhật `src/cli.js`, `README.md`.
- [x] Bổ sung bộ test mới trong `test/cli.test.mjs` cho normalized checksum parity (CRLF + UTF-8 BOM + CR), rollback fail-closed, path traversal, duplicate version, `destructive`/`transactional` thiếu `requires_backup`, scaffold template mới, `upgrade`, `rollout` và `checksum --update`.

## 4. Tiêu chí và kiểm chứng

- [x] Giữ backward-compatibility 100% các lệnh hiện hữu; 9/9 manifest plugin repo validate PASS với CLI mới.
- [x] Không sửa ngoài write scope (`plugins/*/plugin.json`, `src/backend/**`, `DES`/`CONF`/`READ`/`TR`). Không có `.spec.ts` frontend.
- [ ] Reviewer/QA xác nhận (không tự chuyển `Done`).

| Kiểm tra / môi trường | Lệnh thực thi | Kết quả |
| :--- | :--- | :--- |
| CLI & unit tests (`tools/open-erp-cli`, Windows PowerShell 5.1, Node.js) | `Push-Location tools\open-erp-cli; npm test; $rc = $LASTEXITCODE; Pop-Location; exit $rc` | **PASS 21/21** (`fail 0`, exit 0, ~10.5s) |
| Validate toàn bộ 9 plugin monorepo trên đĩa (UP + DOWN normalized checksums) | `node tools\open-erp-cli\bin\open-erp.js validate --dir plugins\<plugin>` (9 plugin) | **PASS 9/9** (exit 0 cho `catalog`, `organization`, `in-app-notification`, `employee`, `workflow`, `form`, `attendance`, `document-template`, `office-webapp`) |
| Backend Maven build/test (PostgreSQL/Redis thật) | **Not Run (ngoài write scope W1-D)** — `PluginMigrationExecutor.java` đã kiểm chứng PASS 16/16 tại `TASK-606` | N/A W1-D |

## 5. Bàn giao và lịch sử

### Files đã sửa / thêm (trong write scope W1-D)
- `tools/open-erp-cli/src/lib/checksum.js`
- `tools/open-erp-cli/src/lib/manifest.js`
- `tools/open-erp-cli/src/lib/templates.js`
- `tools/open-erp-cli/src/commands/validate.js`
- `tools/open-erp-cli/src/commands/misc.js`
- `tools/open-erp-cli/src/commands/generate.js`
- `tools/open-erp-cli/src/commands/upgrade.js`
- `tools/open-erp-cli/src/commands/rollout.js`
- `tools/open-erp-cli/src/commands/checksum.js` (mới)
- `tools/open-erp-cli/src/cli.js`
- `tools/open-erp-cli/README.md`
- `tools/open-erp-cli/test/cli.test.mjs`
- `docs/sprints/sprint_21_plugin_direct_db/07_items/REFACTOR-9_migration_tooling_checksum_rollback.md`

### Rủi ro / lưu ý cho Reviewer & QA
- `PluginMigrationExecutor.java` hiện chuẩn hóa `CRLF` (`\r\n`) → `LF` và bỏ UTF-8 BOM (`0xFEFF`), chưa chuyển lone `CR` (`\r`); CLI chuẩn hóa cả `CRLF` và `CR` → `LF` theo work order W1-D (tương thích 100% trên mọi file SQL LF/CRLF UTF-8 thực tế; nên tránh file chỉ có lone `\r` kiểu Classic Mac nếu không dùng CLI chuẩn hóa trước).
- Không sửa `plugins/*/plugin.json` trong gói này (thuộc write scope W1-B); cả 9 manifest hiện hữu đã kiểm chứng `validate` PASS 100% với CLI mới (migration legacy chưa khai báo `rollback_file`/`destructive`/`requires_backup` vẫn hợp lệ để giữ backward-compatibility, trong khi `upgrade --check/--apply` có thể backfill theo yêu cầu).
- Người nhận tiếp theo: `sdlc-pm` review & tổng hợp Wave 1 → `sdlc-qa` nghiệm thu tại `TASK-618` / `TR-S21-001`.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo REFACTOR sau Design ready | READ-S21-001 1.3; DES-DB 0.7 |
| 0.2 | 2026-12-12 | Developer hoàn tất W1-D (`tools/open-erp-cli` normalized checksum/rollback/destructive validator, scaffold `V1.0.0__init.sql` + `.down.sql`, `upgrade`/`rollout`/`checksum`, README, 21/21 tests PASS, 9/9 repo plugin validate PASS); chuyển **In Review** | HANDOFF-S21-030 1.0; DES-DB 0.12 §10.1–§10.4; TASK-606 0.2 |
