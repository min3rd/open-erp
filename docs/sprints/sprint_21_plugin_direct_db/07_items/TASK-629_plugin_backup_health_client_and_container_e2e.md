# TASK-629 — Plugin Backup/Restore/Health Client & E2E 3-Container (T21-11/08/AC-11/14/06)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-629 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; T21-11/T21-08 PASS; PM DoD REV-S21-002 2.0)** — SDK `58/58` PASS, Q13 PASS; T21-11/T21-08 blocked bởi lỗi ngoài write scope (`employee` inbox schema vs Core manifest system columns) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + `sdlc-qa` |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (A3); PM **D-21**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [TASK-608](TASK-608_backup_restore_health_contract_drill.md); [TASK-617](TASK-617_health_report_aggregate_api.md); [TASK-621](TASK-621_form_plugin_outbox_producer_target_consumer.md); [TASK-623](TASK-623_target_plugin_entity_write_applier.md) |
| depends_on / blocks / parent | TASK-608, TASK-616, TASK-617, TASK-622, TASK-623, TASK-628 / TASK-611, TASK-618, AC-S21-06/11/13/14 / FEAT-73 |
| Write scope | `plugins/sdk/src/main/java/.../data/**` (plugin-side backup/restore/health client & scheduler), `plugins/*/src/main/java/**` (hook/config health & backup), `docker-compose.yml` / `scripts/qa/s21/**` (E2E 3 container Core + `form` + `employee`/`catalog`), test; không sửa TR/CONF/design |

## 1. Mục tiêu

Hoàn thiện runtime phía plugin và E2E container thật theo A3 (`CONF-S21-001` 1.3):
1. **Plugin-side Health Push Client (`AC-S21-11`):** SDK/plugin tự chạy health-check schema/DB của mình theo chu kỳ `openerp.plugin.db.health.report-interval-seconds` (60s) và đẩy `PluginDbHealthSummary` lên Core; kiểm chứng Core aggregate `UP`/`UNKNOWN` khi plugin DB down hoặc stale.
2. **Plugin-side Backup/Restore Client (`AC-S21-06`/`14`):** SDK/plugin runtime client chạy `pg_dump --format=custom` + lọc TOC loại `api_*_v` (D-19) + đóng gói `manifest.json` + upload lên MinIO (`TASK-628`) + báo `complete`/verify + kiểm chứng restore/upgrade/rollback qua `PluginMigrationExecutor` + backup proof gate.
3. **E2E 3-Container thật (`T21-11`, `T21-08`, `T21-13/14`):** Dựng và chạy luồng thật qua HTTP giữa container Core + container `form` + container `employee`/`catalog` (với `PLUGIN_DISPATCH_PUBLIC_KEY_LOCATION` thật, dispatch token `aud=plugin-dispatch`, `FORM_ENTITY_WRITE_MODE=OUTBOX` và kiểm chứng `PROXY` rollback tới S-30 endpoint `T21-08` trước khi bật `entity-write-proxy-retired=true`).

## 2. Điều kiện hoàn thành

- Không dùng mock `PluginRuntimeGatewayService` cho `T21-11`; chạy HTTP container thật qua PostgreSQL/Redis/Kafka/MinIO thật.
- QA xác nhận trong `TR-S21-001` canonical.

## 3. Kiểm chứng W4-B (2026-12-14)

### 3.1. SDK plugin-side clients — PASS

- Lệnh: `mvn -f plugins/sdk/pom.xml -B -ntp test`
- Kết quả: **58/58 PASS**, `BUILD SUCCESS` (6m04s), PostgreSQL 16 + MinIO thật.
  - `PluginDbBackupRestoreMinioIntegrationTest` 2/2 (D-19 TOC filter, MinIO SHA-256, drill/production restore).
  - `PluginDbHealthReporterIntegrationTest` 5/5.
  - `PluginDualModePostgresIntegrationTest` 8/8; `PluginDbDirectIntegrationTest` 16/16; các test cũ không regression.
  - `PluginDataTokenSelectorTest` 5/5 (mới): SDK không tái dùng dispatch token (`aud=plugin-dispatch`) làm data-plane token.
- Log: `../08_testing/evidence/logs/S21-033_10_w4b_sdk_tests.log`

### 3.2. Q13 Backup/Restore/Health E2E — PASS

- Lệnh: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/qa/s21/run_q13_backup_restore_health_e2e.ps1`
- Exit code: `0` — `Q13_E2E_RESULT=PASS`; container/DB/MinIO tạm đã dọn sạch.
- Mốc chính: health `UP` → stale `UNKNOWN`; backup `pbk_*` two-phase (503 DBA gate → 200), D-19 TOC 0 `api_*_v`, MinIO upload + SHA-256, M-07 `VERIFIED`; DRILL `--role=<schema>_owner` không `--clean`, owner `<schema>_owner`, `DROP ROLE prs_*` remaining 0; PRODUCTION drop/reprovision `api_employee_identity_v`, owner `openerp_meta`, consumer SELECT `t`, data rollback 2 rows/0 corrupted, `DROP ROLE prs_*` remaining 0.
- Log: `../08_testing/evidence/logs/S21-033_11_w4b_q13_backup_restore_health.log`

### 3.3. T21 3-container E2E — BLOCKED (không đánh PASS)

- Lệnh: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/qa/s21/run_t21_3container_e2e.ps1`
- Exit code: `1`. Đã PASS: `M-10` 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`, `M-11` 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`, form create/publish/submit OUTBOX, outbox → Kafka.
- `T21-11`: dispatch token `aud=plugin-dispatch` được employee verify và đi tới target applier; dừng tại data-plane query `employee.cross_plugin_inbox.get`:
  `ERROR: column t.id does not exist` → Core `PLUGIN_DATA_EXECUTION_FAILED` → retry `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE` (attempts 4); form giữ `entity_write_status=PENDING`.
- `T21-08` và các bước sau không chạy được vì harness dừng tại `T21-11`.
- Log: `../08_testing/evidence/logs/S21-033_12_w4b_t21_3container_e2e.log` (kèm block `[DIAG]` / `[DIAG-CORE]` / `[DIAG-EMP]`).

**Root cause (ngoài write scope W4-B):**
1. `src/backend/.../plugin/data/PluginManifest.java` (`parse`) luôn thêm system columns `id`, `created_at` cho mọi entity.
2. `plugins/employee/migrations/V1.2.1__employee_cross_plugin_write_inbox.sql` tạo `plg_employee_cross_plugin_inbox` chỉ có `event_id`, `tenant_id`, `idempotency_key`, `target_entity`, `aggregate_id`, `applied_at` — không có `id`/`created_at`.
3. `PluginQueryCompiler.primaryKey(entity)` thấy `id` bị inject nên sinh `ORDER BY t.id` cho query inbox → fail.

**Hướng sửa cần owner ngoài W4-B (PM điều phối):** thêm `id`/`created_at` vào migration inbox (owner `TASK-623`/employee) **hoặc** chỉ inject system columns khi entity/bảng thực sự có (owner Core manifest), **hoặc** tách entity/query inbox khỏi system-column path. Không được vá bằng harness (sẽ che giấu lỗi thật).

#### 3.3.1. D-21 remediation — T21 3-container E2E PASS (2026-12-14)

> Chỉ bổ sung kết quả theo work order D-21; không đổi trạng thái item (vẫn **Blocked (W4-B)**) và không thay QA verdict.

- Fix: employee `V1.2.2__employee_inbox_system_columns.sql` / catalog `V1.1.2__catalog_inbox_system_columns.sql` thêm `id`/`created_at` + unique index cho inbox; Core `PluginRuntimeGatewayService.forwardLegacyEntityWrite` dispatch nội bộ tới `/api/v1/{pluginId}/internal/entity-write` (không đi qua public path gate).
- Lệnh: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/qa/s21/run_t21_3container_e2e.ps1`
- Exit code `0`; in `T21_3CONTAINER_E2E_RESULT=PASS`; cleanup `T21_3CONTAINER_CLEANUP_DONE (RESULT=PASS)`.
- `T21-11`: OUTBOX submit → Core outbox → Kafka → dispatch token `aud=plugin-dispatch` → employee `/api/v1/employee/internal-entity-write` → inbox + profile → settlement `applied` → read-repair `entity_write_status=OK`. DB proof `employee_rows=1`, `inbox_rows=1`, `applied_settlement_events=1`; replay vẫn 1 row (0 duplicate).
- `T21-08(a)`: Core PROXY → `200 ENTITY_WRITE_PROXY_SUCCESS`, ghi thật `EMP-T21-08`.
- `T21-08(b1/b2)`: replay PROXY↔OUTBOX idempotent qua shared inbox (mỗi key 1 row).
- `T21-08(c1/c2)`: `entity-write-proxy-retired=true` → Core và employee đều trả `410 ENTITY_WRITE_PROXY_RETIRED`.
- `M-10`/`M-11` vẫn PASS: 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` / 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`.
- Log: `../08_testing/evidence/logs/S21-037_00_w7_t21.log`; build/targeted tests `S21-037_01_w7_tests.log`; secret scan `S21-037_02_w7_secret_scan.log`.

### 3.4. Thay đổi W4-B và secret scan

- SDK data: `PluginDataTokenSelector` (mới), `PluginDataGatewayTransport`, `HttpPluginDbCredentialProvider` — không dùng dispatch token cho data plane, fallback `PLUGIN_SERVICE_TOKEN` (`plugin.data.service-token`).
- Harness `scripts/qa/s21/**`: tăng thời gian chờ container (bind mount Windows chậm), seed `sys_entity_registry.plugin_id='employee'`, bổ sung `OPENERP_PLUGIN_DB_RESTORE_DRILL_DATABASE` cho Core T21, mint `PLUGIN_SERVICE_TOKEN` cho employee, timeout HTTP 60s, block chẩn đoán T21-11.
- Secret/PII scan: **0 leak**; 2 broad-pattern hit là tên test class `PluginDataTokenSelectorTest`, không phải credential. Log: `../08_testing/evidence/logs/S21-033_13_w4b_secret_scan.log`.
- Không `git commit`/`git push`; không `mvn install` cho `plugins/sdk` (chỉ `package` reactor để rebuild employee).

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-12 | PM tạo item cho phạm vi A3 100% (plugin-side backup/restore/health client + E2E 3-container thật + AC-S21-06 upgrade/backup) | CONF-S21-001 1.3; HANDOFF-S21-028; TR-S21-001 1.4 §8 |
| 0.2 | 2026-12-14 | W4-B: SDK 58/58 PASS, Q13 PASS; T21-11/T21-08 **Blocked** do `employee.cross_plugin_inbox` thiếu `id`/`created_at` trong khi Core manifest inject system columns; đã lưu 4 log evidence, secret scan 0 | HANDOFF-S21-033 §2 W4-B; DES-ARCH 0.12 §16.4/§16.9; DES-API 1.4 §9–§12; DES-DB 0.12 D-19 |
| 0.3 | 2026-12-14 | D-21: bổ sung kết quả T21-11/T21-08 vào §3.3.1 — **T21 3-container E2E=PASS** (T21-11 OK, T21-08(a/b/c) PASS, M-10/M-11 PASS) sau khi fix inbox `id`/`created_at` (V1.2.2/V1.1.2) + Core `forwardLegacyEntityWrite`; không đổi trạng thái Blocked, không QA Pass | PM D-21; logs `S21-037_00_w7_t21.log`, `S21-037_01_w7_tests.log`, `S21-037_02_w7_secret_scan.log` |
