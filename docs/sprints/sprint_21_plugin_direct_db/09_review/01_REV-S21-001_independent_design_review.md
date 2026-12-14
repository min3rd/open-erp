# Đánh Giá Kỹ Thuật Độc Lập — Sprint 21: Plugin Tự Kết Nối CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S21-001 / Independent design review / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Re-check thiết kế 100% (`CONF 1.3` / `SOL 1.0` / `ADR-001 0.9` / `ADR-003 1.2` / `DES-ARCH 0.12` / `DES-DB 0.12` / `DES-API 1.4` theo `HANDOFF-S21-029`): PASS ở mức thiết kế (0 Critical/High mở)** — đóng M-12 Phương án B, TASK-625 (B), TASK-627 (10 contract views + PII allowlists), M-14, S-30, S-33, S-34, S-35, OBS-05/06 và phạm vi hạ tầng 100% (`TASK-628/629/630`); còn 04 Should-fix Low (`S-36`..`S-39`); không thay QA sign-off (`TR-S21-001`) hay PM DoD/Closure. Lịch sử 1.0–1.5 giữ nguyên tại §0/§0.8–0.11 / 1.6 / 2026-12-12 |
| Reviewer | Reviewer kỹ thuật độc lập (không phải Architect, PM, QA sign-off hay khách hàng) |
| Baseline | **1.6:** `feat/sprint-21-plugin-direct-db` `bd8b9f4b6989b26ebf32659e6e67138d3133d8bd` + working tree; `CONF-S21-001` **1.3**; `SOL-S21-001` **1.0**; `ADR-S21-001` **0.9**; `ADR-S21-003` **1.2**; `DES-ARCH` **0.12**; `DES-DB` **0.12**; `DES-API` **1.4**; `HANDOFF-S21-029` **1.0**; `TASK-621`..`TASK-630`; review tĩnh + đối chiếu source/migration/docker read-only; không chạy Maven/DB/Kafka; hash tại [`evidence_rev_1_6/00_baseline_versions.log`](evidence_rev_1_6/00_baseline_versions.log). Baseline 1.0–1.5 giữ nguyên tại §0.1/§0.8.1/§0.9.1/§0.10.1/§0.11.1 |
| Tài liệu đọc | Lịch sử 1.0–1.5 giữ nguyên tại [`evidence_rev_1_3/00_baseline_versions.log`](evidence_rev_1_3/00_baseline_versions.log) và [`evidence_rev_1_5/00_baseline_versions.log`](evidence_rev_1_5/00_baseline_versions.log). **1.6:** `CONF-S21-001` 1.3; `SOL-S21-001` 1.0; `ADR-S21-001` 0.9; `ADR-S21-003` 1.2; `DES-ARCH` 0.12; `DES-DB` 0.12; `DES-API` 1.4; `HANDOFF-S21-029` 1.0; `TASK-621`..`TASK-630`; đối chiếu read-only source (`CrossPluginWritePayloadKey`, `PluginInProcessGateFilter`, `PluginInternalCommandPaths`, `JwtTokenService`, `PluginDataAccess`/`PluginDataClient`/`PluginDbClient`, `PluginManifest`/`PluginDescriptorRegistry`, `VaultSecretStore`/`SecretStoreRouter`, `PluginDbHealthSummary`/`PluginDbConnectionStatus`, `PluginDbDataAccessModeService`, `PluginDbContractCatalog`/`PluginDbContractViewService`, `PluginDbStorageProvider`/`PluginDbControlSupport`, `docker-compose.yml`, `docker/pgbouncer/pgbouncer.ini`, `docker/postgres/init/04-create-plugin-db-roles.sql`, `plugins/*/plugin.json` & migrations); hash tại [`evidence_rev_1_6/00_baseline_versions.log`](evidence_rev_1_6/00_baseline_versions.log) |
| Phạm vi | Re-check độc lập bản **1.6** theo `HANDOFF-S21-029`: M-12 Phương án B (`CONF 1.3` A1), TASK-625 (hướng B SQL/ORM facade dual-mode), TASK-627 (10 contract views + PII allowlists `CONF 1.3` A2), đóng M-14/S-30/S-33/S-34/S-35/OBS-05/06, mở rộng hạ tầng 100% (`TASK-628/629/630`), đối chiếu read-only codebase và schema migration thật |
| Ngoài phạm vi | QA sign-off (`TR-S21-001`); PM Design ready/Approval/DoD/Closure; sửa code/design/item/CONF/rules; chạy Maven/PostgreSQL/Redis/Kafka/MinIO/Vault/PgBouncer runtime mới; commit/push |
| Kết luận ngắn | **PASS trên phạm vi re-check thiết kế 100% (1.6 — 0 Critical/High mở):** M-12 Phương án B, TASK-625 (hướng B + SDK facade), TASK-627 (10 contract views + 2 PII allowlists khớp schema migration thật), M-14, S-30, S-33 (max 60s), S-34, S-35, OBS-05/06 (`CrossPluginWritePayloadKey` + §8/§9/§12 sync) và hạ tầng 100% (`TASK-628/629/630`) đạt ở mức thiết kế. Còn 04 Should-fix Low (`S-36`..`S-39`) không chặn Design ready. Lịch sử FAIL 1.0/1.1/1.2/1.4/1.5 và PASS 1.3 giữ nguyên — xem §0.12 |

> [!IMPORTANT]
> Báo cáo này là **đánh giá độc lập**, không thay QA sign-off (`TR-S21-001`), không thay PM tuyên bố Design ready/Approved/Closed. Kết quả **PASS 1.6** có nghĩa **0 Critical và 0 High** còn mở trên phạm vi thiết kế 100% Sprint 21 (`HANDOFF-S21-029`); mọi kết quả **FAIL 1.0/1.1/1.2/1.4/1.5** và **PASS 1.3** được giữ nguyên trong lịch sử và không bị xóa/ghi đè; xem §0.12.

## 0. Re-review 0.4 — version 1.1 (2026-12-08)

> **Kết luận: FAIL.** M-01…M-05 của REV 1.0 đã **Fixed** có bằng chứng runtime trên PostgreSQL 16.16 thật. Tuy nhiên Q13 còn **02 Must-fix mới**: M-06 (lệnh restore drill trong thiết kế fail với role `prs_*`/schema pre-provisioned) và M-07 (proof gate không xác minh checksum/artifact/key, metadata giả vẫn qua gate). Vì vậy chưa đủ điều kiện để PM xét Design ready. Báo cáo này không phải QA sign-off; Q14 vẫn là chuẩn bước 08 và chưa có TR.

### 0.1. Input, baseline và version drift

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline repo | `develop` `86198b68da7e709cc3ff4e999d365e0403bba03c` + working tree Sprint 21 chưa commit; không sửa `src/**`, `plugins/**`, `05_solutions/**`, `06_designs/**`, `AGENTS.md`, `.agents/rules/**` |
| PostgreSQL | `openerp-postgres-primary`, `postgres:16-alpine`, PostgreSQL **16.16** |
| Database/role | Database disposable `s21_review_r2`; role prefix `s21r2_*`; tenant A/B riêng; không sửa/xóa `openerp_dev` hay dữ liệu Sprint 20 |
| Tài liệu đọc | READ-S21-001 0.7→0.8; CONF-S21-001 1.1; HANDOFF-S21-002 1.6→1.7; SOL/ADR-001…003/DES-ARCH/DB/API/UI 0.4; REV-S21-001 1.0 |
| Drift | READ tăng 0.7→0.8 (PM cập nhật trạng thái/index); HANDOFF tăng 1.6→1.7 (PM ghi nhận Architect 0.4 đã bàn giao); DES-DB đổi SHA-256 giữa review nhưng vẫn 0.4 và không có history entry. Đã đọc lại các mục proof gate/restore command hiện hành; **không PASS dựa trên hash đã đổi**, và verdict FAIL không phụ thuộc drift này. Chi tiết: [`evidence_rev_1_1/00_baseline_versions.log`](evidence_rev_1_1/00_baseline_versions.log). |
| Ghi chú index | READ 0.8 còn dòng bảng ghi HANDOFF 1.6/DES 0.3 trong khi header và file thực tế đã 1.7/0.4; PM cần làm sạch index (Should-fix S-16). |

### 0.2. Đóng M-01…M-05

| Mã | Kết quả | Bằng chứng và ghi chú |
| :--- | :--- | :--- |
| **M-01** `log_statement='ddl,mod'` invalid | **Fixed** | `ALTER ROLE ... SET log_statement='ddl,mod'` trả `ERROR: invalid value ... Available values: none, ddl, mod, all.`; role config `pdb_*`/`pbk_*`/`prs_*` = `all`, `openerp_provisioner` = `ddl`; docs 0.4 chỉ còn câu cấm/history, không còn SQL chạy giá trị sai. [`02_m01_log_statement_output.log`](evidence_rev_1_1/02_m01_log_statement_output.log) |
| **M-02** control không set SUSET | **Fixed** | `SET LOCAL ROLE s21r2_control` set `search_path`/`statement_timeout`/`lock_timeout`/`application_name` thành công; set `log_statement`/`log_parameter_max_length`/`log_min_duration_statement` đều `permission denied`; `has_parameter_privilege(...,'SET')=false`; DBA/superuser set SUSET thành công. [`03_m02_control_guc_output.log`](evidence_rev_1_1/03_m02_control_guc_output.log) |
| **M-03** quoted `search_path` | **Fixed** | `pdb_*`/`pbk_*`/`prs_*` có `search_path = <schema>, pg_catalog`; `current_schemas(true)` gồm schema + `pg_catalog`, không `public`; unqualified `SELECT/INSERT` chạy; dạng quoted tái hiện `current_schemas(true)={pg_catalog}` và `relation ... does not exist`. [`04_m03_search_path_output.log`](evidence_rev_1_1/04_m03_search_path_output.log) |
| **M-04** thiếu sequence audit | **Fixed** | `GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq`; `INSERT ... RETURNING id` thành công bằng `s21r2_app` và `s21r2_migrator`; `UPDATE/DELETE` bị `permission denied`; append-only giữ nguyên. [`05_m04_audit_sequence_output.log`](evidence_rev_1_1/05_m04_audit_sequence_output.log) |
| **M-05** provisioning login identity | **Fixed** | `s21r2_migrator`/`s21r2_meta`/`s21r2_control` login fail `NOLOGIN`; `s21r2_provisioner` login được, membership `openerp_migrator` `INHERIT FALSE, SET TRUE`; chain `provisioner → migrator → <schema>_owner` chạy DDL; preflight thiếu membership/settings trả `PLUGIN_DB_PROVISIONER_NOT_READY`, không DDL; audit `MIGRATION_ROLE_USED`. [`06_m05_provisioner_output.log`](evidence_rev_1_1/06_m05_provisioner_output.log) |

**Ghi chú M-05:** lần đầu reviewer thử ghi audit `MIGRATION_ROLE_USED` khi đang `SET LOCAL ROLE <schema>_owner` và bị `permission denied for schema core_meta`; transaction rollback. Đã làm lại đúng: audit ghi bằng role `openerp_migrator` (hoặc `openerp_app`) trước/sau chain, DDL commit riêng. Thiết kế nên ghi rõ điểm ghi audit này (Should-fix S-17).

### 0.3. Q13/Q14 — kiểm chứng runtime và giới hạn

| Nhóm | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| `op_schema_fingerprint` | PASS: fingerprint đổi khi thêm cột; không đổi khi thêm/bớt bảng `plugin_schema_history`; plugin role không có EXECUTE | [`07_q13_proof_gate_output.log`](evidence_rev_1_1/07_q13_proof_gate_output.log) |
| Proof gate fail-closed | PASS cho thiếu backup (`REQUIRED`), stale, fingerprint mismatch, unverifiable, retention expired, `taken_at` tương lai, sai tenant/schema, policy `backup_proof_max_age_hours` override; denial audit `BACKUP_PROOF_DENIED` ghi transaction riêng; gate chặn thật `ALTER SCHEMA`/`UNINSTALL`/`DROP SCHEMA` khi thiếu proof | [`07_q13_proof_gate_output.log`](evidence_rev_1_1/07_q13_proof_gate_output.log) |
| **Proof gate artifact/checksum** | **FAIL — M-07**: backup row giả có `artifact_sha256` 64 hex, `verified_at`, `verification_method`, `key_id` không tồn tại và `location_uri` không tồn tại vẫn được gate trả `backup_id` và cho phép `DROP SCHEMA`; `_CHECKSUM_MISMATCH` không đạt được từ function hiện tại | [`07_q13_proof_gate_output.log`](evidence_rev_1_1/07_q13_proof_gate_output.log) Q13-12/Q13-20 |
| `pbk_*` backup role | PASS: `pg_dump --format=custom --schema=... --exclude-table='api_*_v'` chạy (artifact 2.773 bytes ngoài DB); chỉ SELECT, DML/DDL denied; `VALID UNTIL` quá khứ fail qua scram; local socket `trust` bỏ qua expiry (giới hạn môi trường, production phải scram/mTLS) | [`08_q13_backup_restore_output.log`](evidence_rev_1_1/08_q13_backup_restore_output.log) |
| `prs_*` restore role | PASS least privilege: `CONNECTION LIMIT 1`, chỉ DDL schema target, schema khác denied, không `SET ROLE openerp_migrator` | [`08_q13_backup_restore_output.log`](evidence_rev_1_1/08_q13_backup_restore_output.log) |
| **Restore drill command** | **FAIL — M-06**: lệnh `pg_restore --clean --if-exists ...` trong DES-DB §11.3 fail `permission denied for database` khi prs tạo lại schema; workaround pre-create schema + `--schema=...` (không `--clean`) chạy được 4 row, production fingerprint không đổi, drill DB drop | [`08_q13_backup_restore_output.log`](evidence_rev_1_1/08_q13_backup_restore_output.log) Q13-22/Q13-25/Q13-27 |
| Health/aggregate | PASS DB-level: tenant A/B hai row độc lập; spoof tenant B dưới GUC A bị RLS violation; report stale aggregate `UNKNOWN`; Core service/API Not Run | [`09_q13_health_metadata_output.log`](evidence_rev_1_1/09_q13_health_metadata_output.log) |
| Audit/metadata/no content | PASS: audit backup/restore/health/proof có tenant/plugin/detail; `plugin_db_backup` không có cột dump/content; artifact nằm ngoài DB; plugin role không ghi được bảng metadata | [`09_q13_health_metadata_output.log`](evidence_rev_1_1/09_q13_health_metadata_output.log) |
| Cô lập tenant/plugin + GUC spoof + DDL denial | PASS: pdb A chỉ thấy A; spoof GUC không đổi; base Core/producer/tenant khác/plugin khác denied; DDL persistent denied; TEMP còn residual S-02; contract view lọc tenant, không lộ row B | [`10_isolation_rotation_output.log`](evidence_rev_1_1/10_isolation_rotation_output.log) |
| Rotation/revoke | PASS: generation 2 nhận contract grant ổn định không grant lại; revoke contract mất quyền cả 2 generation; revoke binding/credential gen 1 → `op_plugin_tenant()` NULL, core_read 0; gen 2 vẫn hoạt động; login scram mới fail | [`10_isolation_rotation_output.log`](evidence_rev_1_1/10_isolation_rotation_output.log) |
| PgBouncer | **Blocked / Not tested**: container có nhưng config `pool_mode=transaction`, `auth_file` chỉ có user `openerp`; `pdb_*` qua PgBouncer `SASL authentication failed`; direct PostgreSQL endpoint PASS. Không tuyên bố PASS cho PgBouncer | [`11_pgbouncer_status_output.log`](evidence_rev_1_1/11_pgbouncer_status_output.log) |
| API runtime | **Not Run**: không có `PluginDbConnectionService`/`PluginDbCredential`/`op_assert_backup_proof`/plugin-db code hay migration `V11*` trong working tree; chỉ review static contract (4 khuôn mẫu, `Cache-Control: no-store`, mã `PLUGIN_DB_LOG_SETTINGS_PENDING`/`PLUGIN_DB_PROVISIONER_NOT_READY`/`PLUGIN_DB_BACKUP_PROOF_*`) | [`12_api_runtime_scan_output.log`](evidence_rev_1_1/12_api_runtime_scan_output.log) |
| Q14 | **Not Run/Not evidence**: chưa có `TR-S21-001`, chưa có E2E/ảnh; Q14 là chuẩn bước 08, báo cáo này không thay QA | — |
| Khác | DEDICATED DB, read replica, Kafka/outbox, 9-plugin dual-mode, `SINGLE_COMPANY` in-process, encryption/upload backup, Core verifier job, health API: **Not Run** trong phạm vi re-review thiết kế/runtime proof | — |

### 0.4. Must-fix mới

#### M-06 — Lệnh restore drill trong DES-DB fail với role `prs_*`/schema pre-provisioned

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.4 §5.6/§11.3; ADR-S21-002 §2.11.2; runbook AC-S21-14 |
| Tác động | Restore drill/AC-S21-14 không thể chạy đúng như tài liệu; nếu Developer copy lệnh sẽ fail khi role `prs_*` chỉ là member `<schema>_owner` của schema target, không có `CREATE` trên database drill |

Lệnh theo thiết kế (rút gọn) và kết quả thật:

```text
pg_restore -U s21r2_prs_a_emp_r1 -d s21_review_r2_drill \
  --no-owner --no-privileges --clean --if-exists -j 1 /tmp/s21r2_employee.dump
ERROR: permission denied for database s21_review_r2_drill
Command was: CREATE SCHEMA tenant_a1a1a1a_employee;
...
pg_restore: warning: errors ignored on restore: 4
exit=1
```

Nguyên nhân: dump custom có TOC entry `SCHEMA`; `--clean --if-exists` drop rồi tạo lại schema, cần `CREATE` trên database. Điều này trái câu “không drop schema” trong DES-DB §11.3 và trái least privilege của `prs_*`.

Workaround đã kiểm chứng (nhưng chưa nằm trong thiết kế): pre-create schema owner đúng, rồi chạy `pg_restore --no-owner --no-privileges --schema=tenant_a1a1a1a_employee -j 1` **không** `--clean`; kết quả exit 0, 4 row trong drill DB, production fingerprint không đổi, drill DB drop. Cần sửa DES-DB/ADR-002/runbook và test lại; không chỉ ghi chú trong QA.

#### M-07 — Proof gate không xác minh checksum/artifact/key; metadata giả vẫn qua gate

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.4 §4.4 `op_assert_backup_proof`; §11.4; ADR-S21-002 §2.11.3 |
| Tác động | Một row `plugin_db_backup` status `VERIFIED` với `artifact_sha256` 64 hex, `verified_at`, `verification_method` nhưng checksum không được tính lại, `key_id` không tồn tại và `location_uri` không tồn tại vẫn được gate trả `backup_id` và cho phép `DROP SCHEMA`. Điều này không đáp ứng điều kiện 4/6 mà chính DES-DB §11.4 đặt ra; `PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH` không thể xảy ra từ function hiện tại |

Bằng chứng:

```text
-- row giả: artifact_sha256 = repeat('f',64), verified_at=now(), method=CHECKSUM_RECOMPUTE,
-- key_id='missing-key-does-not-exist', location_uri='s3://does-not-exist/...'
SELECT core_meta.op_assert_backup_proof(tenant_A,'attendance_checksum_fake',
       'tenant_a1a1a1a_attendance','DROP_SCHEMA');
-- Kết quả: trả backup_id b1000000-...-000000000007 (không raise)
```

Plugin role không ghi được `plugin_db_backup` (đã test), nên kịch bản cần Core/ops metadata bị sửa hoặc artifact bị xóa sau verify; dù vậy đây là lỗi fail-closed của gate, không phải residual “checksum chỉ chứng minh byte integrity” đã được CONF 1.1 chấp nhận. Cần: gate xác minh artifact tồn tại/checksum/key tại thời điểm DDL (qua verifier/storage hoặc bảng trạng thái artifact do verifier cập nhật có TTL), hoặc thay đổi contract và xin chấp nhận residual rõ ràng; thêm test âm.

### 0.5. Should-fix

| Mã | Nội dung | Yêu cầu |
| :--- | :--- | :--- |
| S-11 | PgBouncer `pdb_*` Blocked; config transaction pooling + auth_file chỉ `openerp` | Direct endpoint là mặc định; nếu dùng PgBouncer phải session pooling + `auth_query`, test `session_user`/GUC/`CONNECTION LIMIT` trong TP/TR; không PASS khống |
| S-12 | API runtime Not Run; chưa có code/migration | Giữ contract static; QA bước 08 phải test issue/revoke/rotate/no-store/error envelope |
| S-13 | `VALID UNTIL` không chặn local socket `trust`; chỉ chặn scram | Deployment guide bắt buộc scram/mTLS; TTL/drop role vẫn phải có `pg_terminate_backend`/drop; test network auth |
| S-14 | DEDICATED DB, replica, Kafka, 9-plugin dual-mode, in-process chưa chạy | Đưa vào TP/TR-S21-001; không suy diễn PASS từ shared DB |
| S-15 | `openerp_provisioner` default `search_path` còn `"$user", public` | Đặt `search_path` tối thiểu (`pg_catalog`) hoặc ghi rõ; không dùng public |
| S-16 | Version/index drift: READ 0.8, HANDOFF 1.7, DES-DB hash đổi giữa review; READ còn dòng HANDOFF 1.6/DES 0.3 | PM cập nhật index/version/history; reviewer không PASS dựa trên bản đã đổi |
| S-17 | Audit `MIGRATION_ROLE_USED` phải ghi bằng `openerp_migrator`/`openerp_app`, không phải `<schema>_owner` | Ghi rõ điểm ghi audit trước/sau `SET LOCAL ROLE` chain; thêm test |
| S-18 | `plugin_db_backup.retention_until` không có CHECK `>= taken_at + retention_days` | Application/Core phải enforce; test retention |
| S-19 | `pgaudit` optional/không có trong môi trường; log literal/PII residual | QA scan log/TR; retention/redaction; ghi residual |
| S-20 | Platform `USING(true)` audit mới ở application layer; API Not Run | Test/metric `PLATFORM_ACCESS`; không cấp platform cho tenant runtime |
| S-21 | `pg_dump --exclude-table='api_*_v'` đã chạy trong test, nhưng pattern/version tooling cần QA xác nhận | Test với view TOC thật; ghi tool version |
| S-22 | Body 1.0 lịch sử còn chuỗi mật khẩu dev baseline trong ví dụ `PGPASSWORD` (dev credential có sẵn trong repo, không phải secret production) | Không sửa lịch sử 1.0 trong lần review này; PM/owner nên redact/rotate dev credential trong một thay đổi docs riêng, giữ history; QA scan lại |

### 0.6. Verdict, residual và việc tiếp theo

- **Verdict: FAIL.** M-01…M-05 đóng; M-06/M-07 mới là Must-fix High. Design ready **chưa đạt**; PM không nên cấp item/code Sprint 21.
- **Q13:** fail-closed phần thiếu/stale/mismatch/expired/wrong tenant/schema **đạt**; nhưng proof gate chưa xác minh artifact/key/checksum và restore drill command chưa đúng. Residual Q13 đã CONF chấp nhận (plugin backup sai nghĩa) **không** bao gồm hai lỗi này.
- **Q14:** chưa có bằng chứng E2E/TR canonical; PgBouncer Blocked, API runtime Not Run, DEDICATED/replica/Kafka/9 plugin Not Run. Không đánh Pass.
- **Việc tiếp theo:** Architect sửa M-06/M-07 + rà S-11…S-22, cập nhật DES-DB/ADR-002/runbook và test; reviewer re-check; PM chỉ xét Design ready sau khi 0 Must-fix và có evidence. Báo cáo này **không thay QA sign-off/PM Design ready/Approval/Closure**.
- **check-docs:** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` exit 0 (51 markdown, 1825 link, 619 item, 22 document ID, 0 lỗi) sau khi ghi báo cáo; log tại [`evidence_rev_1_1/16_check_docs_output.log`](evidence_rev_1_1/16_check_docs_output.log).

#### Evidence index (mới, 1.1)

| File | Nội dung |
| :--- | :--- |
| [`00_baseline_versions.log`](evidence_rev_1_1/00_baseline_versions.log) | Baseline commit/PG, hash/mtime/version từng tài liệu, drift READ/HANDOFF/DES-DB |
| [`01_setup.sql`](evidence_rev_1_1/01_setup.sql), [`01_setup_output.log`](evidence_rev_1_1/01_setup_output.log) | Setup database disposable, role `s21r2_*`, core_meta/core_read, plugin schema, Q13 data |
| [`02_m01_log_statement_output.log`](evidence_rev_1_1/02_m01_log_statement_output.log) | M-01 invalid value, role settings, PENDING/APPLIED gate, docs grep |
| [`03_m02_control_guc_output.log`](evidence_rev_1_1/03_m02_control_guc_output.log) | M-02 user-settable vs SUSET, no parameter grant, DBA set |
| [`04_m03_search_path_output.log`](evidence_rev_1_1/04_m03_search_path_output.log) | M-03 search_path/current_schemas, unqualified SQL, quoted contrast |
| [`05_m04_audit_sequence_output.log`](evidence_rev_1_1/05_m04_audit_sequence_output.log) | M-04 sequence grant, audit insert app/migrator, append-only |
| [`06_m05_provisioner_output.log`](evidence_rev_1_1/06_m05_provisioner_output.log) | M-05 NOLOGIN/login/membership, DDL chain, fail-closed, audit |
| [`07_q13_proof_gate_output.log`](evidence_rev_1_1/07_q13_proof_gate_output.log) | Fingerprint, proof gate fail-closed, fake checksum/key (M-07), ALTER/UNINSTALL block |
| [`08_q13_backup_restore_output.log`](evidence_rev_1_1/08_q13_backup_restore_output.log) | pbk pg_dump/TTL, prs drill, documented command fail (M-06) + workaround, fingerprint |
| [`09_q13_health_metadata_output.log`](evidence_rev_1_1/09_q13_health_metadata_output.log) | Health A/B/stale/spoof, audit metadata, no dump content |
| [`10_isolation_rotation_output.log`](evidence_rev_1_1/10_isolation_rotation_output.log) | Cross-tenant/plugin, GUC spoof, DDL denial, rotation/revoke |
| [`11_pgbouncer_status_output.log`](evidence_rev_1_1/11_pgbouncer_status_output.log) | PgBouncer Blocked; direct endpoint PASS; config reason |
| [`12_api_runtime_scan_output.log`](evidence_rev_1_1/12_api_runtime_scan_output.log) | No Sprint 21 code/migration; static API contract review; Not Run |
| [`12_roles_isolation_summary_output.log`](evidence_rev_1_1/12_roles_isolation_summary_output.log) | Role attributes/memberships, control boundary, platform, terminate |
| [`13_version_drift_check.log`](evidence_rev_1_1/13_version_drift_check.log) | Hash/version re-check cuối review |
| [`14_docs_secret_scan.log`](evidence_rev_1_1/14_docs_secret_scan.log) | Secret scan docs/evidence/log; ghi chú dev credential baseline |
| [`15_cleanup_output.log`](evidence_rev_1_1/15_cleanup_output.log) | Drop probe/backup/restore role sau run; PgBouncer stop; dev DB untouched |
| [`16_check_docs_output.log`](evidence_rev_1_1/16_check_docs_output.log) | check-docs exit 0 sau cập nhật 1.1 |

### 0.7. Về body 1.0 bên dưới

Các mục `## 1` đến `## 11` dưới đây là **bản 1.0**, giữ nguyên nội dung/lịch sử để truy vết; baseline của bản 1.0 là thiết kế 0.2/0.3 và database `s21_review_db`. Kết luận 1.0 (FAIL, M-01…M-05) vẫn đúng tại thời điểm đó; bản 1.1 không xóa/ghi đè các kết quả Fail cũ.

Metadata 1.0 lịch sử (để đối chiếu, không thay thế body): trạng thái **FAIL 1.0**; reviewer độc lập; baseline `develop` `86198b68` + working tree, PostgreSQL 16.16, Redis 7.2, database `s21_review_db`; tài liệu đọc READ 0.6, CONF 1.1, SOL/ADR/DES 0.2 (0.3 xuất hiện giữa review); phạm vi baseline 0.2 (provisioning/role/isolation/DDL/PgBouncer/AC trace); ngoài phạm vi Q13/Q14 0.3, API/UI runtime, QA sign-off/DoD; kết luận ngắn: cô lập tenant/plugin đạt nhưng 5 Must-fix M-01…M-05 chặn Design ready.

## 0.8. Re-review 0.5 — version 1.2 (2026-12-08)

> **Kết luận: FAIL.** M-06 đã sửa đúng phần **pre-provision drill DB/schema/owner**, `prs_*` không `CREATE DATABASE`/`CREATE SCHEMA`, drill `pg_restore --schema` không `--clean`, preflight fail-closed và production `--schema --clean --if-exists` không drop schema. **M-07 Fixed** đầy đủ trên runtime (fake metadata không phát attestation; token required/expired/consumed/mismatch; metadata mutation → `_CHECKSUM_MISMATCH`; key revoke → `_UNVERIFIABLE`; fingerprint → `_MISMATCH`; valid token → DDL pass). Tuy nhiên **M-06 production restore còn 02 lỗi High mới**:
>
> - **M-08** — khi schema có contract view `api_*_v` phụ thuộc bảng (view bị loại khỏi dump), `pg_restore --schema --clean --if-exists` **exit 1**, không thay bảng, và **ghi thêm 4 row** vào bảng cũ (1 stale + 4 = 5 row) dù báo lỗi.
> - **M-09** — `pg_restore --no-owner` chạy bằng `prs_*` tạo object thuộc `prs_*`, không thuộc `<schema>_owner`; `DROP ROLE prs_*` **fail**, trái thiết kế cleanup.
>
> Thêm **S-23** (verifier có `INSERT` audit nhưng thiếu `USAGE` sequence nên `VERIFIER_ROLE_USED` fail) và **S-24** (preflight `has_database_privilege` trên DB thiếu **raise ERROR**, không trả `f` như doc). Vì còn Must-fix High, **Design ready chưa đạt**; báo cáo này không thay QA sign-off/PM gate. **0.6 remediation (HANDOFF-S21-004) không được review/verify trong báo cáo này.**

### 0.8.1. Baseline, môi trường và version drift

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline repo | `develop` `86198b68da7e709cc3ff4e999d365e0403bba03c` + working tree Sprint 21 chưa commit; không sửa `src/**`, `plugins/**`, `05_solutions/**`, `06_designs/**`, `AGENTS.md`, `.agents/rules/**` |
| PostgreSQL / Redis | `openerp-postgres-primary` PostgreSQL **16.16** (`pg_dump`/`pg_restore` 16.16); Redis 7.2.17 (không dùng cho test DB) |
| Database/role | Disposable `s21_review_r3`; drill DB `s21r3_drill`; production test DB `s21r3_prod`; role prefix `s21r3_*`; tenant A/B riêng; không dùng/ghi `openerp_dev`/`openerp_test` |
| Tài liệu test | SOL/ADR-001…003/DES-ARCH/DB/API/UI **0.5**; CONF 1.1; HANDOFF-S21-002 1.9; HANDOFF-S21-003 1.0; REV 1.1 body retained |
| Hash 0.5 | SHA-256 từng tài liệu tại [`00_baseline_versions.log`](evidence_rev_1_2/00_baseline_versions.log); SOL `4e5c028a…`, ADR-001 `52b30772…`, ADR-002 `79f3f706…`, ADR-003 `f7976c25…`, DES-ARCH `65ad7b4f…`, DES-DB `be292570…`, DES-API `6d97725c…`, DES-UI `5d901712…` |
| Drift trong review | **READ-S21-001 1.0 → 1.1** (header/index cập nhật trạng thái, không đổi thiết kế); **HANDOFF-S21-004 1.0** xuất hiện giữa review (PM giao Architect 0.6 từ evidence M-06); **0.6 remediation cuốn chiếu** trên ADR-002/ADR-003/DES-ARCH/DES-DB/DES-API/SOL (và có thể tiếp tục) cùng `06_designs/db/evidence_0_6/` xuất hiện **sau** khi runtime test 0.5 hoàn tất — **0.6 không được review/verify**. Version/hash cuối từng file ghi tại [`09_evidence_hashes.log`](evidence_rev_1_2/09_evidence_hashes.log); mọi bản 0.6 nằm ngoài verdict 1.2. |
| Nguyên tắc | Verdict dưới đây gắn với **0.5**; không PASS dựa trên bản 0.6 mới. PM không được coi 0.6 là đã kiểm cho tới khi có re-check riêng. |

### 0.8.2. M-06 — kết quả runtime

| Test | Kỳ vọng | Actual | Kết quả |
| :--- | :--- | :--- | :--- |
| Pre-provision drill DB/schema/owner | Drill DB owner không phải `prs_*`; schema owner `<schema>_owner`; `prs_*` không `CREATE` database | Drill DB owner `s21r3_drill_owner`; schema owner `s21r3_a_emp_owner`; `has_database_privilege(prs, drill,'CREATE')=f` | **PASS** |
| `prs_*` không `CREATE DATABASE`/`CREATE SCHEMA` | `permission denied` | `CREATE SCHEMA` → `permission denied for database`; `CREATE DATABASE` → `permission denied to create database` | **PASS** |
| Drill command 0.5 (`--schema`, không `--clean`) | exit 0; 4 row; production fingerprint before=after; drill DB drop | exit 0; `drill_rows=4`; fingerprint `1aea0300…` before=after; drill DB dropped | **PASS** |
| Production `--schema --clean --if-exists` **không có view phụ thuộc** | exit 0; schema không drop; 4 row; fingerprint khớp | exit 0; schema OID `154248` before=after; 4 row; fingerprint khớp | **PASS** |
| Production cùng command **có contract view `api_*_v` phụ thuộc** (view bị `--exclude-table` khỏi dump) | exit 0; thay dữ liệu cũ; 4 row; view reprovision sau | exit 1: `cannot drop table ... because other objects depend on it` (view), `relation ... already exists`; bảng cũ không thay; **5 row** (1 stale + 4) | **FAIL — M-08** |
| Object owner sau restore + cleanup `DROP ROLE prs_*` | Object thuộc `<schema>_owner`; `DROP ROLE` thành công sau run | Bảng restore thuộc `s21r3_prs_a_emp_r1`; `DROP ROLE` rc 1 (DB privileges); sau `REVOKE ALL ON DATABASE` vẫn rc 1 (owned objects) | **FAIL — M-09** |
| Preflight thiếu DB/schema/CONNECT/owner | Fail-closed, map `_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED` | DB thiếu → **`ERROR: database ... does not exist`** (không trả `f`); schema thiếu → 0 row; không CONNECT → `FATAL permission denied`; owner sai → `permission denied for schema` | **Fail-closed; doc/test S-24** |
| Cấm `--clean` thiếu `--schema` | Không chạy production; nếu chạy tay phải lỗi rõ | Tái hiện: exit 1, `permission denied for database` + 4 warning; **schema bị drop** (count 0) | **PASS (prohibition đúng)** |
| Backup tool/TOC | `pg_dump`/`pg_restore` 16.16; TOC không `api_*_v` | 16.16; `pg_restore --list` không có `api_*_v` | **PASS** |

### 0.8.3. M-07 — kết quả runtime

| Test | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Row `VERIFIED` giả + checksum 64 hex + `key_id`/`location_uri` không tồn tại | Verifier fail `artifact_missing`; **0 attestation**; gate `_TOKEN_REQUIRED`; DDL bị chặn | pass |
| Verifier checksum sai (`deadbeef`) / key không tồn tại | Fail `checksum_mismatch` / `key_not_found`; không phát token | pass |
| Gate thiếu token; token valid → DDL pass; token tái dùng | `_TOKEN_REQUIRED`; valid token + `DROP SCHEMA` commit exit 0, schema drop, token consumed; gọi lại `_TOKEN_CONSUMED` | pass |
| Token expired / sai tenant / sai plugin / sai schema / sai operation | `_TOKEN_EXPIRED`; 4 trường hợp `_TOKEN_MISMATCH` | pass |
| Metadata backup đổi sau token: checksum / size / location / key | Cả 4 → `_CHECKSUM_MISMATCH` | pass |
| Key revoke sau token | `_UNVERIFIABLE` | pass |
| Schema fingerprint đổi sau token | `_MISMATCH`; fingerprint phục hồi đúng sau revert | pass |
| Backup stale / retention hết hạn | Verifier/issue function fail `_STALE` / `_EXPIRED`; không phát token | pass |
| Plugin role đọc/ghi attestation/key/gate | `permission denied for schema core_meta` (4 lệnh) | pass |
| Audit `BACKUP_PROOF_ATTESTED` / denial; append-only | Attested rows được ghi; denial audit ghi transaction riêng; app UPDATE/DELETE audit denied | pass |
| Residual artifact bị xóa sau HEAD trong TTL | Gate vẫn pass (đúng residual M07-09 ≤300s đã ghi trong DES-DB §11.6); verifier lần sau fail | **Accepted residual** |

**Ghi chú harness M-07:** lần chạy đầu trả `_TOKEN_REQUIRED` ở một số gate call là do script reviewer thiếu `docker exec -i` khi truyền heredoc (attestation không được insert), **không phải lỗi thiết kế**. Sau khi sửa harness, toàn bộ ma trận M-07 đạt. **M-07 không còn Must-fix; Architect 0.6 không cần thiết kế lại M-07.**

### 0.8.4. S-11…S-22 — disposition 0.5

| Mã | Disposition | Bằng chứng/ghi chú |
| :--- | :--- | :--- |
| S-11 PgBouncer | **Accepted gate / Blocked runtime** | Không có container PgBouncer trong môi trường; direct endpoint là mặc định; không tuyên bố PASS |
| S-12 API runtime | **Not Run** | `git grep` không có `PluginDbConnectionService`/`PluginDbCredential`/migration `V11*`/`plugin_db` trong `src`/`plugins`; chỉ contract static |
| S-13 `VALID UNTIL`/trust | **Fixed thiết kế + deployment gate** | Docs bắt buộc scram/mTLS; runtime network auth **Not Run** (test dùng local socket trust) |
| S-14 DEDICATED/replica/Kafka/9-plugin/in-process | **Not Run** | Không suy diễn PASS |
| S-15 provisioner `search_path` | **Fixed — verified** | `SHOW search_path` = `pg_catalog`; không `public`/`"$user"` |
| S-16 version/hash drift | **Fixed trong 05/06; drift PM ghi nhận** | Tất cả 05/06 có history 0.5; READ 1.0→1.1, HANDOFF-004 và 0.6 xuất hiện sau runtime test; `check-docs` exit 0 |
| S-17 audit placement | **Fixed thiết kế; partial runtime** | App/migrator audit insert + append-only đạt; verifier audit trực tiếp fail sequence → **S-23** |
| S-18 retention | **Fixed thiết kế/DB backstop** | DB CHECK `retention_until > taken_at`; proof retention hết hạn → `_EXPIRED`; application enforcement chưa có code — Not Run |
| S-19 log PII/pgaudit | **Accepted residual** | Docs ghi residual literal/PII; QA scan log/TR bước 08; không tuyên bố “không PII” |
| S-20 platform audit | **Fixed thiết kế; API Not Run** | Platform NOBYPASSRLS; đọc policy qua named policy; không đọc secret/key/attestation; `PLATFORM_ACCESS` runtime chưa test |
| S-21 pg_dump tool/pattern | **Fixed — verified** | Tool 16.16; TOC không `api_*_v` |
| S-22 docs secret | **Accepted residual** | 0.5 không có secret thật; body 1.0 lịch sử còn dev credential, PM/owner rotate/redact riêng |

### 0.8.5. Must-fix mới (High)

#### M-08 — Production restore fail và ghi dữ liệu dở khi schema có contract view phụ thuộc

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.5 §11.1 (`--exclude-table='api_*_v'`), §11.3 bước 3/5 (production restore + reprovision sau), §13.1 M06-03; ADR-002 0.5 §2.11.2; DES-API 0.5 §11; runbook AC-S21-14 |
| Actual | Với contract view `tenant_..._employee.api_employee_identity_v` (owner `openerp_meta`, phụ thuộc bảng, bị loại khỏi dump), `pg_restore -U prs_* --no-owner --no-privileges --schema=... --clean --if-exists -j 1` **exit 1**: `DROP TABLE` bị chặn bởi dependency view; `CREATE TABLE` `already exists`; bảng cũ không được thay; **5 row** (1 stale + 4 restore) dù command báo lỗi; schema OID không đổi. |
| Expected | Production restore exit 0; dữ liệu cũ được thay; 4 row; contract view được drop/reprovision đúng thứ tự; không mutate dữ liệu khi command fail. |
| Yêu cầu sửa | (a) Core drop/reprovision contract view `api_*_v` (hoặc dùng thứ tự restore tương đương đã test) **trước/sau** restore; (b) cân nhắc `--single-transaction`/`--exit-on-error` để tránh ghi dở khi fail; (c) thêm test M06-03 với view phụ thuộc thật. |
| Evidence | [`02_m06_restore_drill_output.log`](evidence_rev_1_2/02_m06_restore_drill_output.log) mục 8 (`prod_restore_with_dependent_view_rc=1`, `prod_rows_after=5`) |

#### M-09 — Object sau restore thuộc `prs_*`, `DROP ROLE` fail

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.5 §5.6 (lệnh `--no-owner`), §11.3 bước 3 ("object do `<schema>_owner` sở hữu"), §12 cleanup `DROP ROLE`; ADR-002 0.5 §2.11.2 |
| Actual | `pg_restore --no-owner` chạy bằng `prs_*` tạo bảng restore thuộc `s21r3_prs_a_emp_r1` (cả drill và production). `DROP ROLE s21r3_prs_a_emp_r1` rc 1: trước hết do `privileges for database`; sau `REVOKE ALL ON DATABASE` vẫn rc 1 do role sở hữu object. Thiết kế yêu cầu object thuộc `<schema>_owner` và drop role sau run. |
| Expected | Object sau restore thuộc `<schema>_owner`; `DROP ROLE prs_*` thành công sau run (drill + production); không để lại login role sở hữu object. |
| Yêu cầu sửa | Dùng `pg_restore --role=<schema>_owner` (hoặc `SET ROLE` tương đương) cho drill/production; nếu không, `REASSIGN OWNED BY prs_* TO <schema>_owner` trước `DROP ROLE`; revoke DB privileges + terminate backend; thêm test owner/drop role. |
| Evidence | [`02_m06_restore_drill_output.log`](evidence_rev_1_2/02_m06_restore_drill_output.log) mục 5 (`object owner ... = s21r3_prs_a_emp_r1`) và mục 9 (`drop_prs_after_production_restore_rc=1`, `drop_prs_after_revoke_db_privs_rc=1`) |

### 0.8.6. Should-fix mới

| Mã | Nội dung | Yêu cầu |
| :--- | :--- | :--- |
| S-23 | Verifier `INSERT` audit nhưng **thiếu `USAGE` sequence** `core_meta.plugin_db_audit_id_seq`; `VERIFIER_ROLE_USED` trực tiếp fail `permission denied for sequence`. Trái §5.1/§5.5/§14 và S-17 (verifier ghi audit). | Grant `USAGE, SELECT` sequence cho `openerp_verifier` hoặc ghi `VERIFIER_ROLE_USED` bằng app/security-definer function; test lại. |
| S-24 | Preflight `SELECT has_database_privilege('prs_*','<missing_db>','CREATE')` **raise `ERROR: database ... does not exist`**, không trả `f` như comment DES-DB §5.6; caller phải catch SQLSTATE `3D000` và map `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`. | Sửa test/doc preflight; thêm negative test DB thiếu. |

### 0.8.7. Regression nhóm đã PASS ở 1.1

| Nhóm | Kết quả |
| :--- | :--- |
| Role `NOBYPASSRLS`, non-superuser, không `CREATEDB`; chỉ `openerp_control` có `CREATEROLE`; meta/migrator/control/verifier `NOLOGIN`; provisioner/app/platform `LOGIN` | **PASS** (A01–A17) |
| `openerp_control`/`openerp_provisioner`/`openerp_migrator`/`openerp_verifier` attributes, membership `INHERIT FALSE/SET TRUE`, provisioner `search_path=pg_catalog` | **PASS** (A07–A17) |
| Provisioning chain provisioner→migrator→owner DDL; owner đúng; audit `MIGRATION_ROLE_USED`; rogue không SET ROLE | **PASS** (B01–B04) |
| Contract view owner `openerp_meta`; grant/revoke/re-grant ổn định qua 2 generation; GUC spoof; cross-tenant/plugin | **PASS** (C01–C14) |
| Cross-tenant/plugin, Core-read, GUC spoof, DDL denial persistent | **PASS** (D01–D09, E01–E04) |
| Rotation/revoke binding+credential gen1; gen2 không ảnh hưởng; contract vẫn hoạt động; audit revoke | **PASS** (F01–F09) |
| Audit sequence `RETURNING id`, append-only; app/verifier boundary; platform không đọc secret/key/attestation | **PASS** (G01–G08, H01–H06) |
| **Tổng** | **72 PASS / 0 FAIL**; G09 ghi nhận lỗi thiết kế S-23 (verifier sequence) |

### 0.8.8. Verdict, check-docs và việc tiếp theo

- **Verdict: FAIL** trên baseline 0.5. M-06 pre-provision/drill/preflight và M-07 **đạt**; **M-08/M-09 High** còn mở; S-23/S-24 should-fix. **Không** tuyên bố Design ready/Approved/Closed/QA Pass.
- **0.6 remediation:** sau khi runtime test 0.5 hoàn tất, Architect bắt đầu 0.6 cuốn chiếu (ADR-002/003, DES-ARCH/DES-DB/DES-API/SOL, `evidence_0_6/`) theo HANDOFF-S21-004 để sửa `--role=<schema>_owner`, contract view, owner preflight. **0.6 chưa được review/verify**; PM cần work order re-check 0.6 riêng. Verdict FAIL 1.2 **không** phủ nhận 0.6 đang sửa đúng hướng.
- **M-07:** Fixed, không cần Architect 0.6 thiết kế lại; chỉ cần giữ consistency nếu 0.6 đổi chữ ký/token hash.
- **check-docs:** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` **exit 0** trước cập nhật 1.2 (51 markdown, 1833 link, 619 item, 22 document ID, 0 lỗi) — [`06_check_docs_pre_update.log`](evidence_rev_1_2/06_check_docs_pre_update.log); chạy lại sau cập nhật 1.2 ghi tại [`07_check_docs_final.log`](evidence_rev_1_2/07_check_docs_final.log).
- **Việc PM cần làm:** giữ Design ready NOT READY; hoàn tất Architect 0.6 theo HANDOFF-S21-004 (M-08/M-09 + S-23/S-24 + S-11…S-22 đã disposition); giao reviewer re-check 0.6 có evidence runtime với contract view/owner/`--role`; sau PASS mới xét Design ready/cấp item. Báo cáo này **không thay QA sign-off/PM gate**.

### 0.8.9. Evidence index (mới, 1.2)

| File | Nội dung |
| :--- | :--- |
| [`00_baseline_versions.log`](evidence_rev_1_2/00_baseline_versions.log) | Baseline commit/PG/Redis, hash/version tài liệu 0.5 đầu review |
| [`01_setup.sql`](evidence_rev_1_2/01_setup.sql), [`01_setup_output.log`](evidence_rev_1_2/01_setup_output.log) | Concretization DES-DB 0.5: database `s21_review_r3`, role `s21r3_*`, core_meta/core_read, bảng M-07, function gate/issue, plugin schema/data |
| [`02_m06_restore_drill.sh`](evidence_rev_1_2/02_m06_restore_drill.sh), [`02_m06_restore_drill_output.log`](evidence_rev_1_2/02_m06_restore_drill_output.log) | M-06: pre-provision, prs least privilege, drill exit 0/4 row/fingerprint/drop, production no-view PASS, view FAIL (M-08), owner/drop role FAIL (M-09), old command reproduce, preflight |
| [`03_m07_proof_gate.sh`](evidence_rev_1_2/03_m07_proof_gate.sh), [`03_m07_proof_gate_output.log`](evidence_rev_1_2/03_m07_proof_gate_output.log) | M-07: verifier HEAD/checksum/key, fake row, token lifecycle, metadata mutation, key revoke, fingerprint, plugin denial, audit |
| [`04_regression.sh`](evidence_rev_1_2/04_regression.sh), [`04_regression_output.log`](evidence_rev_1_2/04_regression_output.log) | Regression 72/72: role/NOBYPASSRLS, provisioner, contract view, cross-tenant/plugin, GUC spoof, DDL denial, rotation/revoke, audit; G09 S-23 |
| [`05_dispositions_versions_scan.log`](evidence_rev_1_2/05_dispositions_versions_scan.log) | Version/header/history 0.5, S-11…S-22 dispositions, pointer/drift, pg_restore scan, secret scan |
| [`05b_source_forbidden_scan.log`](evidence_rev_1_2/05b_source_forbidden_scan.log) | `git grep` không có code Sprint 21/migration; 0 forbidden executable `pg_restore --clean` thiếu `--schema`; không có PgBouncer container |
| [`06_check_docs_pre_update.log`](evidence_rev_1_2/06_check_docs_pre_update.log), [`07_check_docs_final.log`](evidence_rev_1_2/07_check_docs_final.log) | `check-docs` trước/sau cập nhật 1.2 |
| [`08_cleanup_output.log`](evidence_rev_1_2/08_cleanup_output.log) | Drop drill/prod/review DB, role `s21r3_*`, artifact tạm; `openerp_dev`/`openerp_test` không dùng |
| [`09_evidence_hashes.log`](evidence_rev_1_2/09_evidence_hashes.log) | SHA-256 evidence + version/hash docs cuối review, ghi nhận 0.6 drift |

### 0.8.10. Về body 1.0/1.1 bên dưới

Các mục `## 1` đến `## 11` dưới đây là **bản 1.0**, giữ nguyên nội dung/lịch sử; mục `## 0` (0–0.7) là bản **1.1**. Bản 1.2 **không xóa/ghi đè** các kết quả Fail cũ. Mục **0.9** là bản **1.3** trên baseline 0.6+0.7/database `s21_review_r4`; bản 1.3 cũng giữ nguyên 1.0/1.1/1.2 và không xóa/ghi đè kết quả cũ. Baseline 1.0 là thiết kế 0.2/0.3/database `s21_review_db`; baseline 1.1 là 0.4/database `s21_review_r2`; baseline 1.2 là **0.5**/database `s21_review_r3`.

## 0.9. Re-check 0.6+0.7 — version 1.3 (2026-12-08)

> **Kết luận: PASS trên phạm vi re-check.** **0 Critical/High mở.** **M-08/M-09 closed** bằng evidence runtime trên PostgreSQL 16.16 thật; **S-23/S-24 closed**; **M-06/M-07 không tái phát**; regression tối thiểu **72/72 PASS**; `check-docs` exit 0. Còn **S-25 Low** (stale input-version references), **S-26 Medium** (audit action `RESTORE_CONTRACT_VIEW_*` chưa có trong CHECK/Java enum, `_REPROVISION_SKIPPED` 41 ký tự vượt `varchar(40)`) và các phần **Blocked/Not Run** kế thừa: PgBouncer, API runtime, Q14 E2E/TR (bước 08), DEDICATED/replica/Kafka/9-plugin. Báo cáo này **không** tuyên bố Design ready/Approved/Closed/QA Pass.

### 0.9.1. Baseline, môi trường và version/hash

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline repo | `develop` `86198b68da7e709cc3ff4e999d365e0403bba03c` + working tree Sprint 21 0.6/0.7 chưa commit; không sửa `src/**`, `plugins/**`, `05_solutions/**`, `06_designs/**`, `AGENTS.md`, `.agents/rules/**` |
| PostgreSQL / Redis | `openerp-postgres-primary` PostgreSQL **16.16**; `pg_dump`/`pg_restore` 16.16; Redis 7.2.17 (không dùng cho test DB) |
| Database/role | Disposable `s21_review_r4`; drill/prod/prodneg/noclean DB `s21r4_src`/`s21r4_drill`/`s21r4_prod`/`s21r4_prodneg`/`s21r4_noclean`; role prefix `s21r4_*`; audit DB `s21r4_audit`; không dùng/ghi `openerp_dev`/`openerp_test` |
| Tài liệu test | SOL 0.6; ADR-001 0.6; ADR-002 0.7; ADR-003 0.6; DES-ARCH 0.6; DES-DB 0.7; DES-API 0.6; DES-UI 0.6 (N/A); HANDOFF-S21-004 1.2; HANDOFF-S21-005 1.0; HANDOFF-S21-006 1.0; CONF-S21-001 1.1 |
| Version/hash | SOL `677fe95a…`, ADR-001 `80869b75…`, ADR-002 `5daad123…`, ADR-003 `38113624…`, DES-ARCH `f0cf290f…`, DES-DB `5de3f6bd…`, DES-API `baf96c60…`, DES-UI `7d46ebcc…` (đầy đủ tại [`00_baseline_versions.log`](evidence_rev_1_3/00_baseline_versions.log)); history 0.6/0.7 có tại từng file |
| Nguyên tắc | Không PASS dựa trên evidence Architect; mọi kết quả dưới đây từ script/harness reviewer trong `evidence_rev_1_3/`, chạy lại trên DB/role mới |

### 0.9.2. M-08 — production restore có contract view (closed)

| Test | Kỳ vọng | Actual | Kết quả |
| :--- | :--- | :--- | :--- |
| Dump artifact | TOC không có `api_*_v`; role `pbk_*` SELECT-only | `dump_rc=0`; SHA-256 `ce690075…`; `toc_api_view_count=0`; TOC có SCHEMA/TABLE/SEQUENCE/INDEX | **PASS** |
| Negative không drop view | `--clean` fail do dependency; không thay dữ liệu | exit 1 `cannot drop table ... because other objects depend on it`; `relation ... already exists`; `prodneg_rows_after_fail=5` | **PASS** (đúng hành vi phải tránh) |
| Drop view + production restore | `--role=<owner> --schema --clean --if-exists` exit 0; schema OID không đổi; 4 row | exit 0; schema OID `162532` before=after; `prod_rows_after=4` | **PASS** |
| Object owner sau restore | Bảng/sequence/index thuộc `<schema>_owner` | `prod_objects_not_owner=0`; `S/i/r = s21r4_a_emp_owner` | **PASS** |
| Fingerprint production | before=after | `f8ce051c…` before=after; bằng fingerprint source | **PASS** |
| Contract view reprovision | Owner `openerp_meta`; `security_barrier=true`; view trả 4 row | owner `s21r4_meta`; `{security_barrier=true}`; `meta_view_rows=4`; `app_view_rows=4` | **PASS** |
| Post-restore re-grant ACL | `openerp_meta` SELECT nguồn; `<schema>_app` DML/sequence; consumer SELECT | `post_restore_regrant_rc=0`; `contract_view_reprovision_rc=0`; `app_table_rows=4`; `app_can_select/insert/update/delete=t` | **PASS** |
| Fail-closed nếu thiếu regrant | Không `VERIFIED`; map `_VERIFY_FAILED` | Trước regrant: `meta_select_before_regrant=f`, `app_select_before_regrant=f`, query meta rc=1 → `post_restore_verify_without_regrant=FAIL_PLUGIN_DB_RESTORE_VERIFY_FAILED` | **PASS** |
| Evidence | — | [`01_m06_m09_restore_owner_output.log`](evidence_rev_1_3/01_m06_m09_restore_owner_output.log) §4/§10 | — |

### 0.9.3. M-09 — owner/cleanup (closed)

| Test | Kỳ vọng | Actual | Kết quả |
| :--- | :--- | :--- | :--- |
| Drill restore owner | Object thuộc `<schema>_owner` | `drill_restore_rc=0`; `drill_rows=4`; `drill_objects_not_owner=0`; `drill_schema_owner=s21r4_a_emp_owner` | **PASS** |
| Production restore owner | Object thuộc `<schema>_owner` | `prod_objects_not_owner=0` (bảng/sequence/index) | **PASS** |
| Cleanup `prs_*` | `REVOKE ALL ON DATABASE` + `DROP ROLE` rc=0 | `drop_prs_after_run_rc=0`; `prs_role_exists_after_drop=0`; drill DB drop 0 | **PASS** |
| Negative thiếu `--role` | Object thuộc `prs_*`; `DROP ROLE` fail | `old_no_role_restore_rc=0`; `old_no_role_table_owner=s21r4_prs_old`; `old_no_role_drop_prs_rc=1` (`privileges for database` + owned objects) | **PASS** (tái hiện đúng lỗi cũ) |
| Cleanup sau drill DB drop | Negative role drop được sau khi DB drill bị hủy | `drop_prs_old_after_drill_db_drop_rc=0` | **PASS** |
| Evidence | — | [`01_m06_m09_restore_owner_output.log`](evidence_rev_1_3/01_m06_m09_restore_owner_output.log) §5–§7/§11 | — |

### 0.9.4. S-23 — verifier audit sequence/RLS (closed)

| Test | Kỳ vọng | Actual | Kết quả |
| :--- | :--- | :--- | :--- |
| Baseline 0.6 (không sequence/policy) | Verifier `INSERT` fail | `baseline_verifier_seq=f`; `baseline_verifier_policy_count=0` | **PASS** (tái hiện) |
| Thiếu sequence | `permission denied for sequence` | `S23_BEFORE_GRANT_RC=3`; `permission denied for sequence plugin_db_audit_id_seq` | **PASS** (tái hiện) |
| Có sequence, thiếu policy | RLS violation | `S23_NO_POLICY_RC=3`; `new row violates row-level security policy for table "plugin_db_audit"` | **PASS** (tái hiện) |
| Đủ sequence + policy | `INSERT ... RETURNING id` rc=0; action `VERIFIER_ROLE_USED` | `S23_AFTER_GRANT_RC=0`; id `2`; `verifier_row_action=VERIFIER_ROLE_USED` | **PASS** |
| `UPDATE/DELETE` denied; `SELECT` allowed | rc=3 / rc=0 | `S23_UPDATE_RC=3`; `S23_DELETE_RC=3`; `S23_SELECT_RC=0` | **PASS** |
| App/migrator không ảnh hưởng | Insert rc=0 | `S23_APP_INSERT_RC=0`; `S23_MIGRATOR_INSERT_RC=0` | **PASS** |
| Post-state grant | Sequence `USAGE,SELECT`; table `INSERT` true, `UPDATE/DELETE` false | `verifier_seq=true,true`; `verifier_table=true,false,false`; `audit_rows=3`; actions `VERIFIER_ROLE_USED,ISSUE,MIGRATION_ROLE_USED` | **PASS** |
| Evidence | — | [`02_s23_s24_runtime_output.log`](evidence_rev_1_3/02_s23_s24_runtime_output.log) §02–§08 | — |

### 0.9.5. S-24 — preflight DB thiếu (closed)

| Test | Kỳ vọng | Actual | Kết quả |
| :--- | :--- | :--- | :--- |
| Catalog trước `has_database_privilege` | DB thiếu → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`; không cấp role/key | `s24_missing_db_catalog=0`; `S24_CATALOG_FIRST=0 -> PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` | **PASS** |
| Gọi `has_database_privilege` trên DB thiếu | SQLSTATE `3D000`, không trả `f` | `S24_MISSING_DB_SQLSTATE=3D000`; `database "s21r4_missing_db" does not exist` | **PASS** |
| DB tồn tại | `prs` không `CREATE` database | `s24_existing_db_catalog=1`; `s24_prs_has_create=f`; role `NOLOGIN` | **PASS** |
| Evidence | — | [`02_s23_s24_runtime_output.log`](evidence_rev_1_3/02_s23_s24_runtime_output.log) §09 | — |

### 0.9.6. M-06/M-07 regression (không tái phát)

| Nhóm | Kết quả actual | Kết quả |
| :--- | :--- | :--- |
| M-06 drill pre-provisioned, `--schema` không `--clean` | `drill_restore_rc=0`; 4 row; object owner `<schema>_owner`; source fingerprint before=after; drill DB drop | **PASS** |
| M-06 `prs_*` least privilege | `has_database_privilege(CREATE)=f`; `CREATE SCHEMA`/`CREATE DATABASE` rc khác 0; membership `SET TRUE, INHERIT FALSE`; no CONNECT login fail | **PASS** |
| M-07 fake metadata/checksum/key/location | Fake row → verifier `artifact_missing`/`checksum_mismatch`/`key_not_found`; không phát attestation; gate `_TOKEN_REQUIRED`; DDL blocked | **PASS** |
| M-07 token lifecycle | Valid → gate pass/DDL commit; reuse `_TOKEN_CONSUMED`; expired `_TOKEN_EXPIRED`; wrong tenant/plugin/schema/operation `_TOKEN_MISMATCH` | **PASS** |
| M-07 metadata mutation/key revoke/fingerprint | checksum/size/location/key mutation → `_CHECKSUM_MISMATCH`; key revoke → `_UNVERIFIABLE`; fingerprint → `_MISMATCH` | **PASS** |
| M-07 stale/retention/residual | Stale → verifier fail `_STALE`; retention → `_EXPIRED`; artifact xóa trong TTL → gate vẫn pass (residual ≤300s đã accepted) | **PASS** |
| M-07 plugin boundary/audit | Plugin role 4 lệnh `permission denied`; attested 10 rows; denial audit 2 rows; app UPDATE/DELETE audit denied | **PASS** |
| Evidence | — | [`03_m07_regression_output.log`](evidence_rev_1_3/03_m07_regression_output.log) §0–§11 | — |

### 0.9.7. Regression tối thiểu

| Nhóm | Kết quả |
| :--- | :--- |
| Role `NOBYPASSRLS`/non-superuser/`CREATEDB`; control `CREATEROLE`; meta/migrator/control/verifier `NOLOGIN`; provisioner/app/platform `LOGIN`; membership `INHERIT FALSE, SET TRUE`; provisioner `search_path=pg_catalog` | **PASS** (A01–A17) |
| Provisioning chain provisioner→migrator→owner DDL; audit `MIGRATION_ROLE_USED`; rogue không `SET ROLE` | **PASS** (B01–B04) |
| Contract view owner `openerp_meta`; grant/revoke/re-grant ổn định qua 2 generation; GUC spoof; cross-tenant/plugin | **PASS** (C01–C14) |
| Cross-tenant/plugin, Core-read, GUC spoof, DDL denial persistent | **PASS** (D01–D09, E01–E04) |
| Rotation/revoke binding+credential gen1; gen2 không ảnh hưởng; contract vẫn hoạt động; audit revoke | **PASS** (F01–F09) |
| Audit sequence `RETURNING id`, append-only; app/verifier boundary; platform không đọc secret/key/attestation | **PASS** (G01–G08, H01–H06) |
| **Tổng** | **72 PASS / 0 FAIL**; G09 tái hiện baseline thiếu sequence của S-23 — S-23 đã đóng riêng tại [`02_s23_s24_runtime_output.log`](evidence_rev_1_3/02_s23_s24_runtime_output.log) |
| Evidence | [`04_regression_output.log`](evidence_rev_1_3/04_regression_output.log); harness 1.2 được dịch prefix `s21r3_`→`s21r4_` và chạy lại trên DB mới; setup vẫn là concretization DES-DB 0.5 vì 0.6/0.7 không đổi role/grant matrix ngoài S-23 (đã test riêng) và M-07 không thiết kế lại. Nhãn `A01 all s21r3 roles` trong log giữ chuỗi từ harness gốc; query thực tế dùng `s21r4_*` |

### 0.9.8. Version/hash/consistency và should-fix

- **Version/history:** SOL/ADR-003/DES-ARCH/DES-API/DES-UI **0.6**, ADR-001 **0.6**, ADR-002/DES-DB **0.7**; history 0.6/0.7 đầy đủ; không còn câu 0.5 mâu thuẫn M-08/M-09/S-23/S-24 trong SOL/ADR/DES (các lệnh `pg_restore` hiện hành đều có `--role` + `--schema`; `--clean` chỉ đi kèm `--schema`; S-24 catalog-first/`3D000`; verifier sequence/policy đã ghi).
- **check-docs:** exit 0, 51 markdown, 22 document ID, 0 lỗi; pre-update 1835 link/619 item ([`06_check_docs_pre_update.log`](evidence_rev_1_3/06_check_docs_pre_update.log)), final 1837 link/651 item ([`08_check_docs_final.log`](evidence_rev_1_3/08_check_docs_final.log)).
- **S-25 (Low, Should-fix mới):** một số header 0.6/0.7 còn tham chiếu version cũ — `HANDOFF-S21-004` ghi 1.0 trong khi thực tế 1.2; `ADR-S21-001` ghi 0.5 trong DES-ARCH/ADR-003 (thực tế 0.6); `ADR-S21-002`/DES-DB ghi 0.6 trong DES-ARCH/DES-API (thực tế 0.7); REV 1.1 trong SOL/ADR-001/ADR-003/DES-ARCH/DES-API/DES-UI (thực tế 1.2); `HANDOFF-S21-002` 1.9 (work order lịch sử của PM) còn ví dụ lệnh M-06 cũ thiếu `--role`. Nội dung thiết kế 0.6/0.7 không bị ảnh hưởng và không mở lại M-08/M-09/S-23/S-24; PM/Architect đồng bộ ở lần bump kế tiếp. Không phải Must-fix.
- **S-26 (Medium, Should-fix mới — phát hiện khi đối chiếu M-08/audit):** DES-DB 0.7 §5.6/§11.3 và ADR-002 0.7 §2.11.2 yêu cầu audit `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED`, nhưng:
  - `core_meta.plugin_db_audit.action` CHECK list (§3.5) **không** có 3 giá trị này → `INSERT` fail `violates check constraint plugin_db_audit_action_check`.
  - `action varchar(40)` không chứa được `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` (41 ký tự) → `value too long for type character varying(40)`.
  - `PluginDbCredentialAction` enum tại DES-API 0.6 **không** có 3 giá trị này (grep count 0).
  Actual PG16.16 tại [`05_audit_action_gap_output.log`](evidence_rev_1_3/05_audit_action_gap_output.log): cả 3 insert rc=3. Nếu các tên này chỉ là `detail.error_code` chứ không phải `action`, tài liệu phải ghi rõ quy ước đó; hiện văn bản đặt cạnh audit action và không có quy ước detail. Đây là lỗi consistency của phần audit M-08, không phải lỗi data path đã test; có workaround (bổ sung enum + nới cột hoặc map sang action hiện có), nên xếp **Medium**, không mở lại M-08/M-09 runtime. Architect cần sửa ở bump kế tiếp trước khi Developer code audit path.
- **S-11…S-24:** giữ disposition đã ghi tại 1.2; S-22 dev credential trong body 1.0 vẫn là historical/không dùng; evidence 1.3 không chứa secret thật.

### 0.9.9. Verdict, residual và việc tiếp theo

- **Verdict re-check: PASS** trên baseline 0.6+0.7 — **0 Critical/High mở**. M-08/M-09 **closed**; S-23/S-24 **closed**; M-06/M-07 **không tái phát**; regression **72/72**; `check-docs` **exit 0**. S-25 Low và S-26 Medium không chặn PASS theo điều kiện 0 Critical/High, nhưng **S-26 phải được Architect sửa trước khi Developer triển khai audit path M-08** (thêm action vào CHECK/Java enum, nới `varchar` hoặc map action hiện có).
- **Blocked/Not Run (không tính PASS):** PgBouncer (không test; direct endpoint mặc định), API runtime (chưa có code), Q14 E2E/TR canonical (bước 08, ngoài review), DEDICATED DB/read replica/Kafka-outbox/9-plugin/in-process, network auth `scram`/mTLS (test local socket `trust`), encryption/storage verifier runtime (M-07 giả lập storage bằng filesystem). UI Sprint 21 **N/A**.
- **Residual đã accepted:** artifact bị xóa sau HEAD trong TTL ≤300s (M-07); log literal/PII do `log_statement='all'` (S-19); plugin backup sai nghĩa dù checksum pass (CONF 1.1); superuser/DB admin ngoài mô hình đe dọa.
- **Việc PM cần làm:** cập nhật index/reading guide REV 1.3 (không sửa verdict lịch sử); quyết định Design ready theo gate PM (báo cáo này **không** thay gate); giao Architect sửa S-26 Medium ở bump kế tiếp (audit action M-08) và S-25 Low (header refs); đưa Q14/API/PgBouncer/DEDICATED vào `TP-S21-001`/`TR-S21-001` bước 08. Chưa cấp item/code chỉ vì re-check này.
- **Không tuyên bố:** Design ready, Approved, Closed, QA Pass.

### 0.9.10. Evidence index (mới, 1.3)

| File | Nội dung |
| :--- | :--- |
| [`00_baseline_versions.log`](evidence_rev_1_3/00_baseline_versions.log) | Baseline commit/PG/Redis, version + SHA-256 tài liệu, history 0.6/0.7 |
| [`01_m06_m09_restore_owner.sh`](evidence_rev_1_3/01_m06_m09_restore_owner.sh), [`01_m06_m09_restore_owner_output.log`](evidence_rev_1_3/01_m06_m09_restore_owner_output.log) | M-08/M-09: dump/TOC, pre-provision, drill, production negative/positive, OID, owner, view reprovision, re-grant, fail-closed, `DROP ROLE` rc=0 |
| [`02_s23_s24_runtime.sh`](evidence_rev_1_3/02_s23_s24_runtime.sh), [`02_s23_s24_runtime_output.log`](evidence_rev_1_3/02_s23_s24_runtime_output.log) | S-23 verifier sequence/policy, `INSERT ... RETURNING id`, UPDATE/DELETE denied, app/migrator; S-24 catalog-first/`3D000` |
| [`03_run_m07_regression.sh`](evidence_rev_1_3/03_run_m07_regression.sh), [`03_m07_regression_output.log`](evidence_rev_1_3/03_m07_regression_output.log) | M-07 proof gate: fake metadata/checksum/key/location, token lifecycle, mutation, key revoke, fingerprint, stale/retention, audit |
| [`04_run_regression.sh`](evidence_rev_1_3/04_run_regression.sh), [`04_regression_output.log`](evidence_rev_1_3/04_regression_output.log) | Regression 72/72: role, provisioner, contract view, cross-tenant/plugin, GUC spoof, DDL denial, rotation/revoke, audit |
| [`05_cleanup.log`](evidence_rev_1_3/05_cleanup.log) | Drop DB/role disposable; `openerp_dev`/`openerp_test` không dùng |
| [`05_audit_action_gap.sh`](evidence_rev_1_3/05_audit_action_gap.sh), [`05_audit_action_gap_output.log`](evidence_rev_1_3/05_audit_action_gap_output.log) | S-26: DDL DES-DB 0.7 từ chối 3 action `RESTORE_CONTRACT_VIEW_*`; `_SKIPPED` 41 ký tự vượt `varchar(40)`; DES-API enum 0 match |
| [`06_check_docs_pre_update.log`](evidence_rev_1_3/06_check_docs_pre_update.log), [`08_check_docs_final.log`](evidence_rev_1_3/08_check_docs_final.log) | `check-docs` trước/sau cập nhật 1.3 |
| [`07_consistency_scan.log`](evidence_rev_1_3/07_consistency_scan.log) | Scan command restore/S-23/S-24/secret, stale input refs (S-25) |
| [`09_evidence_hashes.log`](evidence_rev_1_3/09_evidence_hashes.log) | SHA-256 evidence + REV 1.3 cuối review |

## 0.10. Re-check 0.9 — TASK-621/622/623 — version 1.4 (2026-12-09)

> **Kết luận: FAIL — Design ready chưa đạt trên phạm vi re-check này.** Thiết kế **Core command plane** của DES-ARCH 0.9 §16 là hướng khả thi, không mâu thuẫn Q7/Q8, và đã bao phủ phần lớn DB/API/runtime/idempotency/retry/DLQ/timeout/tenant isolation/rollback. Tuy nhiên còn **03 Must-fix High** chặn Design ready: **M-10** endpoint target applier có thể bị gọi qua runtime gateway công khai/in-process gate (trái câu “chỉ Core gọi”), **M-11** thiếu kiểm soát producer/field authorization nên mọi plugin ACTIVE có thể ghi entity `TENANT` của plugin khác, và **M-12** late-success sau ack-timeout để lại target data nhưng form `FAILED` vĩnh viễn, chưa có reconcile và chưa được residual CONF 1.2 duyệt. Thêm **M-13** (mâu thuẫn 200 `_DUPLICATE` vs 409 `_ALREADY_SETTLED`) và **M-14** (DES-ARCH/TASK-622 còn ghi residual atomicity “chưa được duyệt” trong khi CONF 1.2 đã duyệt). Có **S-27…S-32** should-fix về migration numbering, retry config, status mapping, rollback E2E, checkpoint và PII at-rest. Báo cáo này **không** thay QA sign-off, không thay PM Design ready/Approval/Closure, và không chạy retest code.

### 0.10.1. Baseline, phạm vi và phương pháp

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline repo | `develop` `86198b68da7e709cc3ff4e999d365e0403bba03c` + working tree Sprint 21; Developer đang triển khai TASK-621/622/623; `V11.0.4__cross_plugin_write_settlement.sql` chưa có trong cây nguồn tại thời điểm review; không sửa `src/**`, `plugins/**`, `05_solutions/**`, `06_designs/**`, `04_confirmation/**`, `08_testing/**`, `AGENTS.md`, `.agents/rules/**` |
| Tài liệu đọc | DES-ARCH-S21-001 0.9 §16 (đặc biệt §16.4, §16.10); DES-DB-S21-001 0.9 §10.5–§10.7; DES-API-S21-001 1.2 §3.1–§3.4, §13–§16; CONF-S21-001 1.2 (residual AC-S21-13 đã duyệt); ADR-S21-003 1.1; TASK-621 0.3; TASK-622 0.1; TASK-623 0.1; HANDOFF-S21-020 1.0; HANDOFF-S21-022 1.0; [api_standards.md](../../../../.agents/rules/api_standards.md); `AGENTS.md` #24 và tenant isolation |
| Phạm vi | Re-check thiết kế: đủ DB/API/runtime/idempotency/retry/DLQ/timeout/tenant isolation/rollback để Developer code; đối chiếu 4 khuôn mẫu API, tenant isolation, residual CONF 1.2 và AC-S21-13 |
| Ngoài phạm vi | Retest code/Maven, chạy PostgreSQL/Redis/Kafka, QA verdict/TR canonical, PM Design ready/Approval/Closure, sửa DES/CONF/ADR/TASK/code, commit/push |
| Phương pháp | Đọc chéo tài liệu; đối chiếu read-only với source/migration baseline đang có trong working tree để phát hiện contract không implementable hoặc mâu thuẫn; **không có evidence runtime mới** trong addendum này |

### 0.10.2. Đánh giá theo miền

| Miền | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| DB | **Đạt hướng, cần S-27** | `event_outbox` hiện có `aggregate_id varchar(120)`, `idempotency_key` unique, status `PENDING/PUBLISHED/DLQ`; §10.6 unique partial index settlement và §10.7 target inbox là đủ để code. Vướng numbering migration V11.0.3/V11.0.4 (S-27) và chưa có migration trong cây nguồn (Not Run). |
| API | **Đạt 4 khuôn mẫu, còn M-13** | Status API dùng khuôn mẫu 3 `data.items[]`; enqueue/target dùng khuôn mẫu 1; lỗi dùng khuôn mẫu 4; không thấy `content`/`records`/mảng trần. Nhưng duplicate settlement đang mâu thuẫn 200 `_DUPLICATE` (DES-API §3.1 + code hiện hành) với 409 `_ALREADY_SETTLED` (DES-ARCH §16.5/DES-DB §10.6). |
| Runtime/dispatch | **Đạt hướng, còn M-10/M-11** | Core command plane, in-process handler và SaaS target endpoint `POST /api/v1/{targetPlugin}/internal-entity-write` được mô tả đủ; `PluginRuntimeGatewayService.forward` hiện có mint `X-Plugin-Service-Token`. Nhưng endpoint target có thể bị public gateway/in-process gate gọi tới (M-10) và thiếu kiểm soát producer/field (M-11). |
| Idempotency/retry/DLQ/timeout | **Đạt phần lớn, còn M-12/S-28/S-29/S-31** | Có key `form:<response_id>`, consumer checkpoint, target inbox, retry/DLQ, ack-timeout và settlement unique. Late-success sau timeout chưa có reconcile/không nằm trong residual đã duyệt (M-12); thiếu giá trị retry/backoff trong config (S-28); mapping status request→API và thứ tự DLQ/timeout chưa chốt (S-29); nghĩa “claim checkpoint” chưa rõ (S-31). |
| Tenant isolation | **Đạt thiết kế, cần QA runtime** | Tenant/plugin lấy từ service JWT; GUC tenant trước query; target inbox lọc `tenant_id`; timeout job dùng platform context + relay role rồi mở tenant transaction; không thấy thiết kế cho phép lộ chéo tenant. QA bước 08 vẫn phải chạy A/B thật; M-10/M-11 là lỗi cross-plugin authorization, không phải tenant leak. |
| Rollback | **Đủ code path, còn S-30** | Cờ `form.entity-write.mode=PROXY`, `entity-write-proxy-retired=false`, không xóa outbox/retry; mode `OUTBOX` không gọi proxy. Nhưng chưa có target plugin implement endpoint legacy `/api/v1/internal/entity-write`, nên rollback E2E không thể chứng minh (S-30). |

### 0.10.3. Must-fix

#### M-10 — Target applier endpoint có thể bị gọi qua runtime gateway/in-process gate

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-ARCH 0.9 §16.4/§16.10; DES-API 1.2 §3.3; TASK-623; baseline `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/resource/PluginRuntimeGatewayResource.java` (path `/api/v1/plugins/runtime/{pluginKey}/{path:.*}`), `PluginRuntimeGatewayService.java` (mint `X-Plugin-Service-Token`), `PluginInProcessGateFilter.java` (mint service token và rewrite internal path) |
| Tác động | Thiết kế nói endpoint target “không public, chỉ Core gọi”, nhưng người dùng tenant có quyền plugin runtime có thể gọi `/api/v1/plugins/runtime/{targetPlugin}/internal-entity-write` (SaaS) hoặc path in-process tương đương; gateway tự mint `PLUGIN_SERVICE` token cho target. Nếu target applier chỉ kiểm `type=PLUGIN_SERVICE` + `plugin_key`, request do user khởi phát sẽ được chấp nhận như command Core, phá fail-closed của command plane và có thể ghi dữ liệu target ngoài luồng form. |
| Yêu cầu sửa | (a) Chặn path `internal-entity-write` (hoặc toàn bộ internal command path) khỏi runtime gateway công khai và in-process gate, hoặc chỉ cho qua khi có marker/identity Core-dispatch riêng; (b) target applier require identity Core-dispatch (ví dụ user context rỗng + service token/claim riêng, không chỉ `type`); (c) deployment guide ghi network policy chỉ Core → target endpoint; (d) thêm test âm: user token/gateway path không tạo được write, service token Core hợp lệ mới pass. PM cần mở write scope cho file gateway/gate nếu ngoài TASK-622/623. |
| Kiểm chứng dự kiến | T21-13 (mới) negative exposure; T21-11 SaaS applier; QA security scan; không tuyên bố Pass nếu chỉ test in-process trực tiếp. |

#### M-11 — Thiếu producer/field authorization cho cross-plugin write

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-ARCH 0.9 §16.3–§16.4; DES-API 1.2 §3.1/§3.3; TASK-621/TASK-623; baseline `CrossPluginWriteService.request` (chỉ kiểm target entity đăng ký `TENANT`, không kiểm producer mapping), target applier rule 2 (chỉ kiểm entity thuộc plugin, record không rỗng) |
| Tác động | Bất kỳ plugin ACTIVE nào có service JWT đều có thể enqueue write tới bất kỳ entity `TENANT` đã đăng ký của plugin khác trong cùng tenant; target applier không kiểm producer có được phép ghi entity đó, cũng không bắt buộc validate danh sách field của `record`. Đây là leo thang quyền cross-plugin/ghi dữ liệu ngoài mapping, trái tinh thần least privilege và audit cross-plugin của AC-S21-12, dù không lộ tenant khác. |
| Yêu cầu sửa | Chốt cơ chế authorization: Core validate producer → `target_plugin`/`target_entity`/field allowlist (manifest/registry/config) trước enqueue; target applier re-validate `producer` và từng field `record` theo Entity Registry/query allowlist trước khi ghi; trả mã 403 phù hợp, audit DENY, không tạo event/settlement; bổ sung test âm (producer lạ, field ngoài mapping, target entity không thuộc plugin). Cập nhật DES-API/DES-ARCH/TASK-621/623 và (nếu cần) manifest schema. |
| Kiểm chứng dự kiến | T21-14 (mới) producer/field authorization; T21-07 tenant A/B; QA security evidence trong TR. |

#### M-12 — Late success sau ack-timeout để lại target data nhưng form giữ `FAILED`

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-ARCH 0.9 §16.4/§16.5/§16.10 mục 8; TASK-621/TASK-622; T21-04/T21-06. Liên quan trực tiếp residual AC-S21-13 đã duyệt tại CONF 1.2 |
| Tác động | Timeout job có thể settle `failed` `CROSS_PLUGIN_WRITE_ACK_TIMEOUT` trước khi target applier chậm/retry ghi thành công. Settlement unique chặn `applied` đến sau; form giữ `FAILED` trong khi dữ liệu target đã tồn tại. Người dùng có thể submit lại và tạo bản ghi thứ hai; read-repair không chuyển `FAILED → OK` theo §16.3. Residual này **không** nằm trong residual `response-first + enqueue idempotent + status/read-repair` đã duyệt; CONF 1.2 yêu cầu nếu không read-repair được thì vẫn Fail. |
| Yêu cầu sửa | Chốt một trong hai: (a) reconcile/replay có kiểm soát cho late success (correlation request event id/inbox aggregate id, chuyển trạng thái có audit, chống duplicate), hoặc (b) ngăn late success bằng cửa sổ settlement/timeout chỉ sau khi target hết retry và DLQ, kèm test. Nếu vẫn giữ mismatch, phải xin residual mới từ người dùng/PM và ghi rõ trong CONF; không tự coi là đã duyệt. |
| Kiểm chứng dự kiến | T21-04/T21-06 mở rộng: target apply sau timeout; đảm bảo một settlement, form/target nhất quán hoặc reconcile có audit; ghi residual nếu chấp nhận. |

#### M-13 — Duplicate settlement mâu thuẫn 200 `CROSS_PLUGIN_WRITE_DUPLICATE` và 409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`

| Trường | Nội dung |
| :--- | :--- |
| Mức | **Medium (Must-fix)** |
| Vị trí | DES-ARCH 0.9 §16.5; DES-DB 0.9 §10.6; DES-API 1.2 §3.1 (bảng success 200 `CROSS_PLUGIN_WRITE_DUPLICATE`) và §16; baseline `InternalCrossPluginWriteResource` trả 200 `_DUPLICATE`; `CrossPluginWriteCode` hiện không có `_ALREADY_SETTLED` |
| Tác động | Cùng một hành vi settlement thứ hai đang có hai contract: 200 duplicate idempotent (API/code hiện hành) và 409 `_ALREADY_SETTLED` (DES-ARCH/DES-DB). Developer TASK-622/QA T21-02 không thể biết mã/HTTP chuẩn; unique index có thể biến race thành 500 nếu không thống nhất cách map. |
| Yêu cầu sửa | Chọn một semantics và cập nhật đồng bộ DES-ARCH §16.5, DES-DB §10.6, DES-API §3.1/§16: duplicate idempotent → 200 `CROSS_PLUGIN_WRITE_DUPLICATE`; 409 `_ALREADY_SETTLED` chỉ dùng cho xung đột khác loại/khác request nếu thực sự cần. Ghi rõ xử lý unique violation race; thêm test duplicate applied/failed. |
| Kiểm chứng dự kiến | T21-02/T21-04 settlement duplicate; assert HTTP/code/không ghi thêm row. |

#### M-14 — Design/TASK còn ghi residual atomicity “chưa được duyệt” trái CONF 1.2

| Trường | Nội dung |
| :--- | :--- |
| Mức | **Medium (Must-fix)** |
| Vị trí | DES-ARCH 0.9 §16.10 mục 1, §17 Q8; TASK-621 §5 mục 1; TASK-622 §3; header/input DES-ARCH/DES-DB/DES-API còn `CONF-S21-001 1.1` |
| Tác động | CONF-S21-001 1.2 ngày 2026-12-09 đã duyệt residual `response-first + enqueue idempotent + status/read-repair`; TASK-621 0.3 và HANDOFF-S21-020 1.0 cũng ghi đã duyệt. Nhưng DES-ARCH 0.9 còn nói “đề xuất PM xin quyết định”, TASK-622 còn “chưa được duyệt”, TASK-621 §5 còn “PM xin quyết định”. Mâu thuẫn này làm Developer/QA không rõ gate và có thể coi TASK-621/622 Blocked sai. |
| Yêu cầu sửa | Cập nhật DES-ARCH §16.10/§17, TASK-621 §5, TASK-622 §3 ghi rõ residual đã duyệt tại CONF 1.2 (nguồn/ngày), giữ điều kiện QA “không read-repair được vẫn Fail”; đồng bộ version input CONF 1.1 → 1.2 ở header DES-ARCH/DES-DB/DES-API. Không đổi nội dung kỹ thuật. |
| Kiểm chứng dự kiến | Docs review/`check-docs`; không còn câu “chưa được duyệt” trong DES/TASK liên quan. |

### 0.10.4. Should-fix

| Mã | Mức | Nội dung | Yêu cầu |
| :--- | :--- | :--- | :--- |
| S-27 | Medium | **Migration numbering:** DES-DB §10.3 liệt kê `V11.0.3__plugin_db_backup_restore_health.sql`, `V11.0.4__plugin_schema_owner_backfill.sql`; cây nguồn hiện có `V11.0.3__event_consumer_retry.sql`; TASK-622/HANDOFF-S21-020 lại dùng `V11.0.4__cross_plugin_write_settlement.sql`. | Chốt bảng số migration V11.0.x thực tế sau Sprint 20; cập nhật DES-DB §10.3/§10.6, TASK-622 và deployment order để Flyway không trùng version. |
| S-28 | Medium | **Retry/backoff config:** DES-ARCH §14 có dispatch timeout 10s, ack timeout 300s, status 200/168h nhưng thiếu `max-attempts`, base/max backoff, lease, batch cho cross-plugin consumer (code hiện có default 8/5s/300s/60s/50). | Bổ sung giá trị vào bảng config §14, đưa vào `TP-S21-001`/TR để QA test DLQ/timeout có ngưỡng xác định. |
| S-29 | Medium | **Status mapping:** §16.5/§16.6 chưa chốt mapping request `PENDING/PUBLISHED/DLQ` không có settlement → API `PENDING`/`FAILED`; mã nào thắng khi DLQ và timeout cùng lúc (`OUTBOX_DLQ` vs `ACK_TIMEOUT`); status API query request row theo key + settlement row theo `aggregate_id` chưa được mô tả. | Viết bảng mapping/query xác định cho status API; đưa T21-06/T21-10/T21-12 vào QA. |
| S-30 | Medium | **Rollback E2E:** DES-ARCH §16.10 mục 10 ghi chưa target plugin nào implement endpoint legacy `/api/v1/internal/entity-write`; T21-08 chỉ có thể chứng minh form gọi proxy/không outbox, không chứng minh target ghi. | PM/Architect quyết định mở item target legacy hoặc chấp nhận rollback = tắt mapping có kiểm soát; QA ghi `Blocked` cho phần target write, không Pass. |
| S-31 | Low | **Checkpoint semantics:** §16.4 dùng từ “claim checkpoint” nhưng `event_consumer_checkpoint` không có lease/status; nếu hiểu là ghi checkpoint trước khi target apply, retry có thể no-op và mất event. | Ghi rõ checkpoint chỉ ghi sau khi target apply + settlement thành công (như code hiện hành), hoặc thêm trạng thái claim/lease riêng; test Kafka redelivery. |
| S-32 | Low | **PII at-rest:** `record` (có thể PII) nằm trong `event_outbox`/`event_consumer_retry.payload`; thiết kế chỉ cấm log/audit, chưa nêu retention/encryption/role read. | Ghi residual/kiểm soát: role read tối thiểu, retention purge, không log; QA scan log/DB metadata trong TR. |

### 0.10.5. Đối chiếu 4 khuôn mẫu API, tenant isolation, residual và AC-S21-13

| Hạng mục | Kết quả đối chiếu |
| :--- | :--- |
| 4 khuôn mẫu API | **Không thấy vi phạm cấu trúc:** status API là khuôn mẫu 3 (`data.items[]`), enqueue/target là khuôn mẫu 1, lỗi là khuôn mẫu 4; không dùng `content`/`records`/mảng trần. Còn M-13 về mã duplicate, không phải cấu trúc khuôn mẫu. |
| Tenant isolation | **Đạt thiết kế:** tenant/plugin từ JWT; GUC tenant trước query; outbox RLS; timeout job dùng relay role có kiểm soát rồi tenant transaction; target inbox `tenant_id`; không thấy đường đọc chéo tenant. M-10/M-11 là cross-plugin authorization, cần test security riêng. |
| Residual CONF 1.2 | **Có mâu thuẫn tài liệu (M-14):** residual `response-first + enqueue idempotent + status/read-repair` đã được duyệt; DES-ARCH/TASK-622 còn ghi chưa duyệt. M-12 (late success) là residual mới **chưa** được duyệt, không được gộp vào residual cũ. |
| AC-S21-13 | **Chưa thể coi là đủ để QA Pass:** producer/consumer/idempotency/retry/DLQ/timeout có thiết kế; nhưng M-10/M-11 chặn security, M-12 chặn tính nhất quán trạng thái, M-13 chặn contract duplicate, M-14 chặn gate. Giữ AC-S21-13 **In Progress/Not Run**, không tuyên bố atomic. |

### 0.10.6. Verdict và việc tiếp theo

- **Verdict: FAIL — Design ready chưa đạt trên phạm vi re-check TASK-621/622/623.** Kiến trúc Core command plane, envelope và target contract là hướng đúng; không cần đổi Q7/Q8 hay chuyển sang form-owned outbox ngay. Nhưng **03 Must-fix High** (M-10, M-11, M-12) và **02 Must-fix Medium** (M-13, M-14) phải đóng trước khi PM xét Design ready.
- **Việc PM cần làm:** (1) giao Architect cập nhật DES-ARCH/DES-DB/DES-API/TASK-621/622/623 theo M-13/M-14 + S-27…S-32; (2) giao Architect/Developer bổ sung thiết kế M-10/M-11 (có thể cần mở write scope cho gateway/gate Core và target plugin) và quyết định M-12 với người dùng nếu vẫn giữ late-success; (3) reviewer re-check sau khi sửa; (4) QA chỉ lập/chạy TP/TR T21-01…14 trên PostgreSQL/Redis/Kafka thật sau khi Design ready; ghi rõ residual và Blocked.
- **Không tuyên bố:** Design ready, Approved, Closed, QA Pass. Không dùng addendum này thay QA sign-off/PM gate.
- **Bằng chứng/phạm vi:** review tĩnh trên tài liệu + source baseline read-only; **không chạy Maven, không chạy retest code/DB/Kafka**, không có evidence runtime mới. Các file source chỉ dùng để kiểm tra tính khả thi/contract, không phải kết luận QA cho code đang triển khai.

## 0.11. Re-check 0.10 — DES-ARCH 0.10 / DES-DB 0.10 / DES-API 1.3 — version 1.5 (2026-12-09)

> **Kết luận: FAIL — Design ready chưa đạt.** Re-check độc lập xác nhận **M-10, M-11, M-13, S-27, S-28, S-29, S-31, S-32** đã được xử lý đầy đủ ở mức thiết kế; **M-14 đã đóng phần DES** nhưng còn lệch ở TASK-621/TASK-622 (ngoài write scope Architect, PM phải sửa); **S-30** mới là đề xuất cần PM chốt; **M-12 vẫn là Must-fix High mở, Pending user decision** — chưa có nguồn duyệt mới trong CONF 1.2, reviewer không tự chấp nhận. Vì M-12 chưa đóng, **Design ready chưa đạt**; báo cáo này không thay QA sign-off, PM Design ready/Approval/Closure và không tuyên bố AC-S21-13 đóng.

### 0.11.1. Baseline, phạm vi và phương pháp

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline repo | `develop` `86198b68da7e709cc3ff4e999d365e0403bba03c` + working tree Sprint 21; không sửa `src/**`, `plugins/**`, `05_solutions/**`, `06_designs/**`, `04_confirmation/**`, `07_items/**`, `08_testing/**`, `AGENTS.md`, `.agents/rules/**` |
| Tài liệu đọc | DES-ARCH-S21-001 **0.10**; DES-DB-S21-001 **0.10**; DES-API-S21-001 **1.3**; CONF-S21-001 **1.2**; HANDOFF-S21-023 **1.0**; REV-S21-001 **1.4**; TASK-621/622/623 hiện hành; `api_standards.md`; source read-only |
| Version/hash | DES-ARCH `af84dd7f…` (SHA-256 `af84dd7fdb42…a16dc`); DES-DB `5e20c8d5…`; DES-API `0f21721a…`; CONF `119b23fb…`; SHA-256 đầy đủ tại [`00_baseline_versions.log`](evidence_rev_1_5/00_baseline_versions.log) |
| Phạm vi | M-10 dispatch-only/target exposure; M-11 producer/field authorization; M-12 late-success; M-13 duplicate settlement; M-14 residual CONF 1.2; S-27…S-32; đối chiếu 3 tài liệu với nhau và source hiện hành read-only |
| Ngoài phạm vi | Chạy Maven/PostgreSQL/Redis/Kafka; retest code; QA verdict/TR canonical; PM Design ready/Approval/Closure; sửa design/code/item/CONF; PgBouncer/DEDICATED/9-plugin runtime |
| Phương pháp | Đọc tĩnh DES-ARCH 0.10 §13.3/§16, DES-DB 0.10 §10.3/§10.5–10.8, DES-API 1.3 §3.1–3.4/§16/§18; grep chéo mã lỗi, migration, residual; đọc source working tree để xác nhận khả thi (không kết luận runtime). Không có evidence runtime mới trong addendum này |

### 0.11.2. Kết quả từng mục

| Mã | Kết quả | Bằng chứng và đánh giá |
| :--- | :--- | :--- |
| **M-10** | **Đóng ở mức thiết kế** | DES-ARCH §16.4.1 chốt path `internal-entity-write` là dispatch-only: helper `PluginInternalCommandPaths.isDispatchOnly` chuẩn hóa path (strip leading/query, percent-decode, từ chối `..`/double-slash), chặn segment `internal-entity-write` (gồm `api/v1/{plugin}/internal-entity-write`, legacy `/api/v1/internal/entity-write`) **trước auth/forward/rewrite**, trả 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`, không mint token/không ghi target/outbox; chỉ `CrossPluginWriteTargetDispatcher` gọi `forwardInternalCommand`, không nhận identity caller, mint dispatch token `type=PLUGIN_SERVICE`, `sub=core:cross-plugin-dispatcher`, `aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, `tenant_id`, `plugin_key=<target>`, `event_id`, `jti`, `exp ≤60s`; target verify chữ ký JWKS/public key Core, đủ claim, user context rỗng; in-process chỉ handler bean do consumer gọi; network policy Core→target; test âm T21-13/V-ARCH-43/V-API-39 gồm user Bearer, runtime token, service token thường `aud=plugin-data`, direct call thiếu token, sai tenant/target/aud/scope/event/exp, token hợp lệ 200 một lần. **Ghi chú:** source working tree chưa có `generatePluginDispatchToken`/`forwardInternalCommand`/`PluginInternalCommandPaths`; `JwtTokenService` chỉ phát `aud=plugin-data`; target `PluginServiceToken` hiện chưa verify signature/aud/scope — là implementation/QA T21-13, không phải lỗi thiết kế. **S-33 Low:** config `dispatch-token-ttl-seconds` ghi max 120 trong khi DES-ARCH/DES-API yêu cầu ≤60s; cần đồng bộ. **S-35 Low:** gate cần chạy denylist trước nhánh asset public và nên từ chối token `aud=plugin-dispatch` ngoài path dispatch (hoặc mọi endpoint nội bộ verify aud); bổ sung vào T21-13 |
| **M-11** | **Đóng ở mức thiết kế** | DES-ARCH §16.4.2 chốt manifest target `plugin.json` block tùy chọn `cross_plugin_writes[]` (`producer`, `entity`, `fields[]`, `version=1.0`, `purpose`), không có block → deny mặc định; `fields` là subset field public, không `*`/`tenant_id`; Core `CrossPluginWriteAuthorizationService.authorize(producer,targetPlugin,targetEntity,record)` chặn trước enqueue → 403 `_PRODUCER_FORBIDDEN`/`_FIELD_FORBIDDEN`, không outbox/settlement, audit DENY chỉ tên field; target re-validate lần hai, field lạ/`tenant_id` → 403 `_TARGET_PRODUCER_FORBIDDEN`/`_TARGET_FIELD_FORBIDDEN`, rollback toàn bộ, **không silent-skip**; build test so khớp manifest; test âm T21-14/V-ARCH-44/V-API-40 gồm producer lạ, field ngoài allowlist, entity sai plugin/không `TENANT`, không inbox/nghiệp vụ. **Ghi chú:** `PluginManifest`/`PluginDescriptorRegistry` hiện chỉ parse `cross_plugin_reads`; `cross_plugin_writes` là block mới cần model/parse/validate + test; TASK-622 write scope **không** liệt kê 2 file Core manifest, TASK-623 chỉ ghi "manifest/allowlist liên quan" — PM cần mở rộng scope/item trước khi code (**S-34 Medium**). Manifest employee/catalog chưa có block (đúng điều kiện rollout: publish trước khi bật form `OUTBOX`; nếu chưa có, deny mặc định) |
| **M-12** | **Mở — Pending user decision; không đóng** | DES-ARCH §16.11 ghi rõ residual **mới chưa được CONF 1.2 duyệt**, liệt kê A (reconcile + `LATE_APPLIED`, phải đổi index/status/enum + audit), B (timeout chỉ terminal sau retry/DLQ + residual hẹp + ops replay), C (không làm, M-12 vẫn High); Architect đề xuất A/B, không tự duyệt; status API giữ 4 trạng thái hiện hành, không thêm `LATE_APPLIED`/`late`; T21-15/V-ARCH-45/V-API-41 ghi Blocked/Not Run. **Đánh giá độc lập:** A khả thi nhưng chưa đủ thiết kế migration/index/enum/API và cần người dùng duyệt; B khả thi nhưng vẫn để lệch hẹp "target có data, form FAILED" và cần người dùng chấp nhận residual + owner replay; C không khuyến nghị vì giữ High mở. Reviewer **không chọn thay người dùng**; không có nguồn duyệt mới trong CONF 1.2. **Design ready vẫn bị chặn bởi M-12** |
| **M-13** | **Đóng** | Ba tài liệu thống nhất: DES-ARCH §16.5, DES-DB §10.6, DES-API §3.1/§16 đều ghi settlement thứ hai **cùng loại** → 200 `CROSS_PLUGIN_WRITE_DUPLICATE`, `created=false`, không ghi thêm, audit `SETTLE_DUPLICATE`; **khác loại** → 409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`, không đổi trạng thái, audit conflict; unique race `23505` trên `uq_event_outbox_cross_plugin_settlement` phải reload settlement rồi map same/different type, không 500; test V-ARCH-46/V-DB-621-04/V-API-38. Không còn chỗ nào ghi 409 cho cùng loại hoặc 200 cho khác loại |
| **M-14** | **Đóng phần DES; còn mở phần TASK (PM action)** | DES-ARCH §16.10 mục 1 và §17 Q8 đã ghi residual `response-first + enqueue idempotent + status/read-repair` **đã được người dùng duyệt 2026-12-09 tại CONF 1.2**, giữ điều kiện QA "không read-repair được vẫn Fail", tách M-12; header/input DES-ARCH/DES-DB/DES-API đã dùng CONF 1.2. Nhưng **TASK-621 §5 (Bàn giao và lịch sử)** vẫn ghi "residual phải người dùng quyết định"/"PM xin quyết định" (mâu thuẫn với trạng thái/history 0.3 của chính item) và **TASK-622 §3** vẫn ghi "cần người dùng quyết định...; chưa được duyệt". Architect bị giới hạn write scope không gồm `07_items/**`; **PM phải sửa TASK-621/622** và cập nhật refs DES 0.10/DES-API 1.3/DES-DB 0.10 trước khi Developer/QA dùng item làm gate |
| **S-27** | **Đóng** | DES-DB §10.3 chốt `V11.0.0` control plane (gộp backup/restore/health/attestation), `V11.0.1` data access mode, `V11.0.2` core-read contract views, `V11.0.3` event consumer retry, `V11.0.4` settlement; không còn `V11.0.3__plugin_db_backup_restore_health.sql`/`V11.0.4__plugin_schema_owner_backfill.sql`; backfill owner là provisioning động; `V11.0.5+` để trống. Source working tree có đúng 5 file `V11.0.0…V11.0.4` (V11.0.0 có `plugin_db_backup/restore_run/health/key/attestation`, `action varchar(64)`; V11.0.4 có `uq_event_outbox_cross_plugin_settlement`); TASK-622 dùng đúng V11.0.4. Chưa apply/test runtime (Not Run) |
| **S-28** | **Đóng** | DES-ARCH §13.3 bổ sung `max-attempts=8`, `base-backoff-seconds=5` (×2), `max-backoff-seconds=300`, `retry-lease-seconds=60`, `retry-batch-size=50`, `retry-interval-seconds=10`, `ack-timeout-seconds=1800`, `ack-timeout-interval/batch`; công thức ngân sách retry 8×10s + 915s + 60s ≈ 1055s < 1800s; kiểm tra fail-closed lúc khởi động nếu `ack-timeout` < ngân sách; QA dùng đúng giá trị cho T21-04/T21-06. Giá trị khớp default code hiện hành (8/5s/300s/60s/50) |
| **S-29** | **Đóng** | DES-ARCH §16.6 và DES-API §3.2 có bảng mapping xác định request `PENDING`/`PUBLISHED` → `PENDING`, request `DLQ` không settlement → `FAILED` `_OUTBOX_DLQ`, settlement thắng request row, DLQ thắng `ACK_TIMEOUT`, timeout job settle `_OUTBOX_DLQ` cho request DLQ; query request theo `tenant_id`+`idempotency_key`+event type, settlement theo `tenant_id`+`aggregate_id=request.id::text`, dùng unique index request (`uq_event_outbox_idempotency`) và unique partial index settlement, không full scan; test V-API-42/T21-10 |
| **S-30** | **Đề xuất đã ghi; chờ PM chốt** | DES-ARCH §16.10 mục 10 và §16.7 mục 6 chốt rollback Sprint 21 = tắt mapping/form `OUTBOX` có kiểm soát, giữ response; **không** tuyên bố rollback E2E target write vì chưa target nào implement endpoint legacy `/api/v1/internal/entity-write`; QA T21-08 ghi `Blocked` cho phần target write; nếu cần rollback E2E, PM mở item target legacy. Đây là quyết định PM/owner, reviewer không tự chốt thay |
| **S-31** | **Đóng** | DES-ARCH §16.4 (transaction/checkpoint) ghi checkpoint chỉ ghi **sau khi target apply + settlement thành công**, "claim" là lease `event_consumer_retry.next_attempt_at` (FOR UPDATE SKIP LOCKED), không phải checkpoint; checkpoint trước apply bị cấm vì redelivery no-op/mất event; không giữ transaction Core qua network I/O; test Kafka redelivery trong T21-02 |
| **S-32** | **Đóng ở mức thiết kế** | DES-DB §10.8 bổ sung kiểm soát PII at-rest: `record` chỉ field allowlist, không answers/token; `openerp_app` đọc/ghi row tenant qua RLS, `openerp_outbox_relay` NOLOGIN chỉ job Core, plugin role không grant trên `event_outbox`/`event_consumer_retry`; retention/purge ≥168h, inbox ≥ outbox+30 ngày; yêu cầu TDE/disk encryption hoặc ghi residual + owner DBA/platform trong TR; không log/audit payload; QA T21-09 scan log/metadata/role/retention. Residual encryption (nếu môi trường thiếu) phải ghi cụ thể, không Pass khống |

### 0.11.3. Phát hiện mới (should-fix, không thay đổi kết luận M-10/M-11)

| Mã | Mức | Nội dung | Yêu cầu |
| :--- | :--- | :--- | :--- |
| S-33 | Low | **Dispatch token TTL drift:** DES-ARCH §16.4.1 và DES-API §3.3 yêu cầu `exp ≤60s`, nhưng DES-ARCH §13.3 cấu hình `openerp.cross-plugin-write.dispatch-token-ttl-seconds` cho phép `min 30/max 120`. | Đồng bộ max = 60 (hoặc sửa điều kiện thiết kế kèm lý do); thêm assert cấu hình ≤60 khi bật dispatch; QA T21-13 kiểm token quá 60s bị từ chối nếu cấu hình sai |
| S-34 | Medium | **Manifest `cross_plugin_writes` chưa có owner rõ trong item/scope:** DES-ARCH §16.4.2 yêu cầu Core load allowlist qua `PluginDescriptorRegistry` theo `tenant_plugins.installed_version`, nhưng `PluginManifest`/`PluginDescriptorRegistry` hiện chỉ có `cross_plugin_reads`; TASK-622 write scope không liệt kê 2 file này, TASK-623 chỉ ghi "manifest/allowlist liên quan". | PM mở rộng TASK-622 (hoặc item riêng) cho `PluginManifest`/`PluginDescriptorRegistry` parse/validate `cross_plugin_writes` + test build khớp `plugin.json`; nếu không, Developer chỉ làm target-side và M-11 Core check không được triển khai |
| S-35 | Low | **In-process gate defense-in-depth:** helper dispatch-only phải chạy trước nhánh asset public (`asset=true` hiện rewrite trước auth) và gate nên từ chối token `aud=plugin-dispatch` ngoài path dispatch (hoặc mọi endpoint nội bộ verify `aud`/`dispatch_scope`), tránh dispatch token bị dùng lại cho internal path khác. | Ghi rõ thứ tự check trong §16.4.1; thêm case T21-13: token dispatch gửi tới internal path khác/asset traversal bị 403/401, không rewrite |

### 0.11.4. Verdict, Design ready và việc tiếp theo

- **Verdict: FAIL — Design ready chưa đạt.** Re-check xác nhận **M-10/M-11/M-13/S-27/S-28/S-29/S-31/S-32 đạt ở mức thiết kế**, **M-14 đóng phần DES**; nhưng **M-12 vẫn là Must-fix High mở, Pending user decision** và **M-14 còn phần TASK-621/TASK-622 lệch CONF 1.2**. Vì vậy chưa đủ điều kiện PM xét Design ready; báo cáo này không thay QA sign-off/PM gate.
- **Design ready:** **chưa đạt**. Không tuyên bố Approved/Closed/QA Pass/DoD.
- **Residual/Blocked:** M-12 (A/B/C chưa có quyết định người dùng; T21-15 Blocked); M-14 TASK text (PM sửa); S-30 rollback E2E target legacy (PM chốt/mở item; QA T21-08 Blocked); S-33/S-34/S-35 should-fix; runtime M-10/M-11/T21-13/T21-14 chưa chạy; Q14/TR bước 08.
- **Việc PM cần làm:** (1) xin quyết định người dùng cho M-12 và ghi nguồn/ngày vào CONF; (2) sửa TASK-621 §5/TASK-622 §3 (và refs DES 0.10/DES-API 1.3/DES-DB 0.10) theo M-14; (3) mở rộng scope TASK-622/623 cho manifest `cross_plugin_writes` (S-34); (4) giao Architect đồng bộ TTL max 60 (S-33) và bổ sung test gate dispatch-aud/asset (S-35); (5) reviewer re-check sau khi sửa; (6) chỉ sau Design ready mới để QA chạy T21-13/T21-14 trên PostgreSQL/Redis/Kafka thật; T21-15 giữ Blocked đến quyết định M-12.
- **Không tuyên bố:** Design ready, Approved, Closed, QA sign-off, DoD. Addendum này chỉ là đánh giá độc lập thiết kế, không phải bằng chứng runtime hay phê duyệt thay người dùng/PM.

### 0.11.5. Evidence index (mới, 1.5)

| File | Nội dung |
| :--- | :--- |
| [`00_baseline_versions.log`](evidence_rev_1_5/00_baseline_versions.log) | Commit/branch, version + SHA-256 DES-ARCH 0.10/DES-DB 0.10/DES-API 1.3/CONF 1.2, danh sách migration V11.0.x, scan source `generatePluginDispatchToken`/`forwardInternalCommand`/`PluginInternalCommandPaths` (không có), claim token hiện hành, `PluginManifest` chỉ `cross_plugin_reads` |
| [`01_design_consistency_scan.log`](evidence_rev_1_5/01_design_consistency_scan.log) | Grep chéo M-13 (`_DUPLICATE`/`_ALREADY_SETTLED`/23505), M-14 (`chưa được duyệt` trong TASK-621/622), M-12 A/B/C, S-27 migration, S-28 config, TTL drift S-33, S-29/S-31/S-32, write scope TASK-622 |
| [`02_check_docs_pre_update.log`](evidence_rev_1_5/02_check_docs_pre_update.log), [`03_check_docs_final.log`](evidence_rev_1_5/03_check_docs_final.log) | `check-docs` trước/sau cập nhật 1.5 |

## 0.12. Re-check thiết kế 100% — CONF 1.3 / DES 0.12 / DES-API 1.4 — version 1.6 (2026-12-12)

> **Kết luận: PASS trên phạm vi re-check thiết kế 100% (`HANDOFF-S21-029`). 0 Critical và 0 High còn mở.** Toàn bộ các finding mở từ bản 1.5 (**M-12**, **M-14**, **S-30**, **S-33**, **S-34**, **S-35**, **OBS-05/06**), thiết kế **TASK-625** (hướng B SQL/ORM facade dual-mode), **TASK-627** (10 contract views cho 12 cross-plugin read IDs + 2 PII allowlists đã đối chiếu trực tiếp với schema migration thật của các plugin) và phạm vi hạ tầng 100% (**TASK-628/629/630**) đều đã đồng bộ và nhất quán giữa `CONF-S21-001` 1.3, `SOL-S21-001` 1.0, `ADR-S21-001` 0.9, `ADR-S21-003` 1.2, `DES-ARCH-S21-001` 0.12, `DES-DB-S21-001` 0.12, `DES-API-S21-001` 1.4 và `TASK-621`..`TASK-630`. Phát hiện **04 Should-fix Low (`S-36`..`S-39`)** về căn khớp tên enum/config/regex/write scope phụ trợ khi Developer triển khai, không chặn Design ready. Báo cáo này **không** thay QA sign-off bước 08 (`TR-S21-001`), **không** thay PM Design ready/DoD/Closure, và **không** phải bằng chứng runtime cho các item `To Do` (`TASK-625`..`TASK-630`).

### 0.12.1. Baseline, phạm vi và phương pháp

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline repo | `feat/sprint-21-plugin-direct-db` `bd8b9f4b6989b26ebf32659e6e67138d3133d8bd` + working tree Sprint 21; không sửa `src/**`, `plugins/**`, `04_confirmation/**`, `05_solutions/**`, `06_designs/**`, `07_items/**`, `08_testing/**`, `AGENTS.md`, `.agents/rules/**`; không commit/push |
| Tài liệu đọc | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (2026-12-12); [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) **1.0**; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12**; [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12**; [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4**; [HANDOFF-S21-029](04_HANDOFF-S21-029_reviewer_design_recheck.md) **1.0**; [TASK-621](../07_items/TASK-621_form_plugin_outbox_producer_target_consumer.md)..[TASK-630](../07_items/TASK-630_observability_prometheus_platform_audit_schedulers.md) |
| Version/hash | Ghi nhận đầy đủ tại [`evidence_rev_1_6/00_baseline_versions.log`](evidence_rev_1_6/00_baseline_versions.log): `CONF 1.3` (`ecae5e0f…`), `SOL 1.0` (`a8be5911…`), `ADR-001 0.9` (`408148fa…`), `ADR-003 1.2` (`2f4b8888…`), `DES-ARCH 0.12` (`1f4fe306…`), `DES-DB 0.12` (`9d056170…`), `DES-API 1.4` (`e89ceb30…`), `HANDOFF-029 1.0` (`c1c70dbf…`) |
| Đối chiếu source read-only | `CrossPluginWritePayloadKey`, `CrossPluginWriteService`, `CrossPluginWriteConsumerService`, `CrossPluginWriteTargetDispatcher`, `InternalEntityWriteProxyResource`, `PluginInProcessGateFilter`, `PluginInternalCommandPaths`, `JwtTokenService`, `PluginRuntimeGatewayService`, `PluginDataProtocolRetirement`, `PluginDataAccess`/`PluginDataClient`/`PluginDbClient`, `PluginDataExecutor`, `PluginManifest`/`PluginDescriptorRegistry`, `VaultSecretStore`/`SecretStoreRouter`, `PluginDbHealthSummary`/`PluginDbConnectionStatus`, `PluginDbDataAccessModeService`, `PluginDbContractCatalog`/`PluginDbContractViewService`, `PluginDbStorageProvider`/`PluginDbControlSupport`, `PluginDbBackupArtifactVerifier`, `PluginDbSettingsJob`, `PluginDbCredentialAction`, migrations `V11.0.0…V11.0.4`, `docker-compose.yml`, `docker/pgbouncer/pgbouncer.ini`, `docker/postgres/init/04-create-plugin-db-roles.sql`, `plugins/*/plugin.json` & migrations SQL của `employee`, `form`, `catalog`, `organization`, `workflow` — log tại [`evidence_rev_1_6/01_codebase_and_schema_parity_scan.log`](evidence_rev_1_6/01_codebase_and_schema_parity_scan.log) |
| Ngoài phạm vi | Chạy Maven/JUnit/PostgreSQL/Redis/Kafka/MinIO/Vault/PgBouncer runtime mới; QA bước 08 (`TR-S21-001`); PM DoD/Design ready/Closure |

### 0.12.2. Đánh giá từng mục theo `HANDOFF-S21-029`

| Mục kiểm | Kết quả | Bằng chứng đối chiếu tài liệu & codebase |
| :--- | :--- | :--- |
| **1. M-12 Phương án B (`CONF 1.3` A1)** | **Đóng ở mức thiết kế (0 Critical/High)** | `CONF-S21-001` 1.3 ghi nguồn quyết định hợp lệ (`AskUserQuestion` phiên chính 2026-12-12, điều phối viên chuyển tiếp cho PM/BA, không tự ký thay). Thiết kế nhất quán giữa `SOL 1.0` (`R-S21-19`, §8.4.8 #7), `ADR-003 1.2` (§2.2.3, `V-S21-66`), `DES-ARCH 0.12` (§13.3, §16.11, `V-ARCH-45`, `T21-15`), `DES-DB 0.12` (§10.6 giữ nguyên `uq_event_outbox_cross_plugin_settlement`, không migration `late_applied`), `DES-API 1.4` (§3.1, §17, `V-API-41`, §19 #16), `TASK-621` 0.7 và `TASK-622` 0.7: `ack-timeout-seconds=1800` > ngân sách retry/DLQ (`~1055s`, margin `>= 700s`, đã đối chiếu khớp hàm `backoff()` trong `CrossPluginWriteConsumerService.java` với `max-attempts=8`, `base=5s`, `max=300s`, `lease=60s`); bắt buộc startup check fail-closed; **cấm** thêm `LATE_APPLIED` và **cấm** tự động `FAILED -> OK`; ack muộn nhận `409 _ALREADY_SETTLED`; quy trình ops replay 3 bước kiểm `plg_<target>_cross_plugin_inbox` (`event_id`/`(tenant_id, idempotency_key)`) chống ghi trùng, audit `CROSS_PLUGIN_WRITE` + alert `CrossPluginWriteAckTimeout`. Ghi chú triển khai: `CrossPluginWriteAckTimeoutService.java` hiện còn default `300s` và chưa có startup check — nằm đúng trong phạm vi `TASK-622` 0.7. |
| **2. TASK-625 (hướng B SQL/ORM facade dual-mode)** | **Đóng ở mức thiết kế (0 Critical/High)** | `SOL 1.0` §8.4, `DES-ARCH 0.12` §17 và `TASK-625` 0.3 thống nhất hướng B: migrate `164 read + 12 cross read` sang SQL/ORM qua facade dual-mode (`PluginSqlQuery`, `PluginDataAccess`/`PluginDataClient` overload, `GatewayPluginDataAccess`/`DirectPluginDataAccess`/`ShadowPluginDataAccess`, `PluginDbClient.queryPage` + `PluginDbSession` tương đương); giữ nguyên `DirectPluginDataAccess` fail-closed 410 cho named query và không tạo `PluginQueryRegistry` production. `TASK-625` 0.3 đã được PM duyệt write scope SDK (`plugins/sdk/.../data/**`) + read call-sites; tách 169 write ID sang `TASK-626` và contract views sang `TASK-627`. Đối chiếu codebase: `PluginDataAccess.java`/`PluginDataClient.java` chưa có overload `PluginSqlQuery` và `PluginDbClient.java` chưa có `queryPage` (đúng `TASK-625` `To Do`); đặc biệt `PluginDbClient.readRow`/`normalize` hiện trả `Instant`/`LocalDate`/`LocalTime`/`List<Object>` thay vì ISO string/`List<String>` như `PluginDataExecutor.plain` — `DES-ARCH` §17.5 #4 đã bắt chính xác yêu cầu normalization parity này. Tenant isolation không dựa GUC; bulk/export bắt buộc `pageThrough`, không hardcode `size = 100`; rollback `GATEWAY` giữ nguyên; test `T625-01..07`/`V-ARCH-47..53` đầy đủ. |
| **3. TASK-627 (10 contract views & PII allowlists — `CONF 1.3` A2)** | **Đóng ở mức thiết kế (0 Critical/High)** | `ADR-S21-001` 0.9 §2.6.2 và `DES-DB` 0.12 §7.4/§7.7 định nghĩa đầy đủ 10 contract views đáp ứng toàn bộ 12 cross-plugin read IDs (`form -> catalog` 3, `attendance -> employee/org-structure` 3, `document-template -> employee/form/workflow/org-structure` 6) + `api_employee_identity_v`. Đã đối chiếu **100% tên bảng & tên cột** với migration SQL thật của 5 plugin (`plugins/employee/migrations/V1.0.0`+`V1.0.1`, `plugins/form/migrations/V1.0.0`+`V1.1.0`, `plugins/catalog/migrations/V1.0.0`+`V1.1.0`, `plugins/organization/migrations/V1.0.0`, `plugins/workflow/migrations/V1.0.0`): (a) `api_employee_profile_v` đúng 32 cột allowlist từ `plg_employee_profiles` (thay draft `api_employee_document_v`), loại trừ `tenant_id`, `photo_url`, `notes`, `scope_sync_status`, `archived_at`, `version` và bảng `contracts`/`documents`/`consents`/`privacy_requests`; (b) `api_form_response_v` đúng 11 cột từ `plg_form_responses` gồm `responder_email`, `answers`, `entity_write_*`, loại trừ `tenant_id`, `ip_hash`, `idempotency_key`, `workflow_instance_id`; (c) `api_form_file_v` 9 cột; `api_employee_identity_v` 8 cột; `api_employee_assignment_v` 11 cột; `api_catalog_type_v` 18 cột (`TENANT_OR_SYSTEM` trên `catalog_types`); `api_catalog_item_v` 18 cột (`TENANT_OR_SYSTEM` trên `catalog_items`, loại trừ `created_by`/`updated_by`); `api_org_branch_v` 9 cột trên `tenant_<id8>_org_structure.plg_organization_branches` (khớp `"id": "org-structure"` trong `plugins/organization/plugin.json`); `api_org_department_v` 9 cột; `api_workflow_instance_v` 10 cột trên `plg_workflow_instances` (loại trừ `context`/`idempotency_key`). Tất cả view sở hữu bởi `openerp_meta` (`security_barrier=true`), lọc `op_plugin_tenant()` theo `session_user`, không `SELECT *`, không bảng gốc/platform; quy tắc `DROP VIEW IF EXISTS ...; CREATE VIEW ...` tránh lỗi `42P16` đã khớp sẵn logic `PluginDbContractViewService.java` L314–318; test `V-DB-627-01..06` đầy đủ; `TASK-627` 0.2 bao phủ đúng write scope (`PluginDbContractCatalog`, `PluginDbContractViewService`, 7 file `plugin.json`). Ghi nhận 2 điểm Low phụ trợ (`S-37`, `S-38`). |
| **4. M-14** | **Đóng** | `TASK-621` 0.7 và `TASK-622` 0.7 đã xóa hoàn toàn câu “chưa được duyệt” cho residual atomicity `CONF 1.2`; đồng bộ `CONF 1.3`, `DES-ARCH 0.12`, `DES-DB 0.12`, `DES-API 1.4`; lịch sử các version cũ được giữ nguyên có ghi nhãn. |
| **5. S-30 (`CONF 1.3` A3)** | **Đóng ở mức thiết kế** | `CONF 1.3` A3, `ADR-003 1.2` §2.2.1 (`V-S21-67`), `DES-ARCH 0.12` §16.7/§16.9/§16.10 (`V-ARCH-42`, `T21-08`), `DES-DB 0.12` §10.7, `DES-API 1.4` §3.3 (`V-API-43`) và `TASK-623` 0.7 thống nhất: target (`employee`, `catalog`) implement handler legacy `POST /api/v1/internal/entity-write` chỉ hoạt động khi `openerp.plugin.data.entity-write-proxy-retired=false` (khớp `PluginDataProtocolRetirement.java`), tái sử dụng `plg_<plugin>_cross_plugin_inbox` `(tenant_id, idempotency_key)` + M-11 validator để idempotent qua lại `PROXY <-> OUTBOX`, trả `410 ENTITY_WRITE_PROXY_RETIRED` sau P4 và luôn bị public/in-process gate chặn `403`. |
| **6. S-33 (dispatch TTL max 60s)** | **Đóng ở mức thiết kế** | `DES-ARCH 0.12` §13.3/§16.4.1 (`V-ARCH-43`) và `DES-API 1.4` §3.3 (`V-API-39`) đã chốt `openerp.cross-plugin-write.dispatch-token-ttl-seconds` `min 30 / max 60` + fail-closed lúc khởi động/mint, khớp `JwtTokenService.DISPATCH_TOKEN_MAX_TTL_SECONDS = 60L`. `PluginRuntimeGatewayService.java` hiện mới clamp cảnh báo về 60s khi cấu hình > 60 — nằm trong write scope `TASK-622` 0.7 (`JwtTokenService.java` / cấu hình startup check) để thắt fail-closed hoàn toàn. |
| **7. S-34 (manifest `cross_plugin_writes` & `cross_plugin_reads`)** | **Đóng** | `TASK-622` 0.7 mở rộng write scope cho `PluginManifest.java` & `PluginDescriptorRegistry.java` (đối chiếu source thấy `CrossPluginWrite` parser/validator đã có trong `PluginManifest.java` L418–491); `TASK-627` 0.2 bao phủ `PluginDbContractCatalog.java`, `PluginDbContractViewService.java` và `plugins/{form,attendance,document-template,catalog,organization,workflow,employee}/plugin.json`. |
| **8. S-35 (`PluginInProcessGateFilter` ordering & `aud=plugin-dispatch`)** | **Đóng** | `DES-ARCH 0.12` §16.4.1 (`V-ARCH-43`) và `DES-API 1.4` §3.3 (`V-API-39`) chốt thứ tự chạy `PluginInternalCommandPaths.isForbidden()` trước nhánh `asset=true` và chặn JWT có `aud=plugin-dispatch`/`dispatch_scope` ở `fromServiceToken()`. Đối chiếu trực tiếp `PluginInProcessGateFilter.java` xác nhận L105 `isForbidden` đã đứng trước L111 `boolean asset = ...`, và L208–212 đã từ chối `AUD_PLUGIN_DISPATCH`/`dispatch_scope`; cấu hình `TASK-622` 0.7 giữ invariant này. |
| **9. OBS-05/06 & `D-11`/`D-12` Code Sync** | **Đóng ở mức thiết kế** | `ADR-003 1.2` §2.2.4 (`V-S21-65`) và `DES-API 1.4` §3.1/§14 (`V-API-34`) khóa thứ tự fanout-trước-JWT và bộ mã 401 (`UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`), chốt bắt buộc bổ sung `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` vào `CrossPluginWritePayloadKey.java` (đối chiếu source thấy hiện còn `AUDIT_*` string literals trong `CrossPluginWriteService.java` L54–58, và đã giao `TASK-630` 0.1 thực hiện). Đồng thời `DES-API 1.4` §2/§8/§9/§12/§16 (`V-API-44`) đã đồng bộ hoàn toàn với `PluginDbConnectionResource`, `PluginDbHealthResource`, `PluginDbBackupResource`, `PluginDbRestoreResource`, `PluginDbDataAccessModeService`, `PluginDbConnectionStatus` và `PluginDbHealthSummary` trong codebase thật. |
| **10. Hạ tầng 100% (`TASK-628/629/630` — `CONF 1.3` A3)** | **Đóng ở mức thiết kế (0 Critical/High)** | Đầy đủ đặc tả và mapping sang item: (a) **PgBouncer (`TASK-628`):** `DES-ARCH` §6.1 #8 & §13.3, `DES-DB` §5.3 & §13.1 `S-11` (`pool_mode=session`, `auth_user=pgbouncer_auth`, `auth_query=SELECT usename, passwd FROM pg_catalog.op_pgbouncer_lookup($1)`, `DISCARD ALL`, bỏ `userlist.txt` tĩnh, test A/B cổng `6432`; đối chiếu `docker/pgbouncer/pgbouncer.ini` hiện còn `transaction` + `userlist.txt` và `ignore_startup_parameters` chứa `application_name` — đúng mục tiêu `TASK-628`, kèm ghi chú `S-39`); (b) **MinIO/S3 (`TASK-628`):** `DES-ARCH` §3.1/§13.3 & `DES-DB` §11.1 (`openerp-minio` port 9000 profile `storage`/`full`, streaming SHA-256/`ETag`/`version_id`, cấm trả `VERIFIED` chỉ từ metadata; đối chiếu `FilesystemPluginDbBackupArtifactVerifier.java` hiện từ chối `s3://`/`minio://` bằng `_STORAGE_UNAVAILABLE`, đúng phạm vi `TASK-628`, kèm ghi chú `S-36`); (c) **Vault (`TASK-628`):** `DES-ARCH` §3.1/§13.3 khớp 100% `VaultSecretStore.java` & `SecretStoreRouter.java` (`openerp.plugin.db.secret.provider=VAULT`, KV v2 `/v1/{mount}/{data|metadata}/{path}`, fail-closed khi thiếu config/down); (d) **`postgres-replica` & `DEDICATED` (`TASK-628`):** `DES-ARCH` §4.3/§8/§13.3 (`5433` khớp `docker-compose.yml`, `strict_replica=true` → `503 PLUGIN_DB_REPLICA_UNAVAILABLE`); (e) **Prometheus & Alerts (`TASK-630`):** `DES-ARCH` §11.1 (metrics `plugin_db_*`, `openerp.cross_plugin_write.*`, `form_entity_write_*` + 7 alert rules); (f) **Plugin clients (`TASK-629`):** `PluginDbHealthReporter` (60s push), `PluginDbBackupClient` (TOC filter `api_*_v`), `PluginDbRestoreClient` (`--role=<schema>_owner --schema`); (g) **`PLATFORM_ACCESS` & log sink (`TASK-630`):** `DES-ARCH` §11.2 & `DES-DB` §8/§14 (`PluginDbCredentialAction.PLATFORM_ACCESS` đã có trong enum + `V11.0.2` CHECK); (h) **E2E 3 container `T21-11` (`TASK-629`):** `DES-ARCH` §15 `V-ARCH-35` & §16.9 `T21-11`. |

### 0.12.3. Should-fix mới (mức Low, không chặn Design ready)

| Mã | Mức | Nội dung | Khuyến nghị xử lý |
| :--- | :--- | :--- | :--- |
| S-36 | Low | **Config literal drift trong `DES-ARCH` 0.12 §13.3:** (1) `openerp.plugin.db.backup.provider` ghi giá trị mặc định `FILE` (`FILE \| MINIO \| S3`), trong khi Java enum thật `PluginDbStorageProvider` (và `DES-DB` §11.1) là `FILESYSTEM`, `MINIO`, `S3` (`PluginDbControlSupport.java` dùng `FILESYSTEM`); (2) §13.3 ghi `openerp.plugin.db.restore.drill-database-url`, trong khi `PluginDbControlSupport.java` L109 dùng `openerp.plugin.db.restore.drill.database` + `.cleanup-after-complete`. | Khi Developer triển khai `TASK-628`, dùng đúng enum `FILESYSTEM` và property `openerp.plugin.db.restore.drill.database` hiện hữu; Architect/PM đồng bộ text §13.3 ở lần chỉnh tài liệu kế tiếp (không chặn code). |
| S-37 | Low | **Fail-closed khi `op_plugin_tenant()` là `NULL` trên `TENANT_OR_SYSTEM`:** `DES-DB` 0.12 §7.3/§7.7 viết `WHERE t.tenant_id IS NULL OR t.tenant_id = public.op_plugin_tenant()`. Nếu binding bị thu hồi (`op_plugin_tenant()` = `NULL`), dữ liệu tenant khác không lộ nhưng các system row (`tenant_id IS NULL`) vẫn thỏa `t.tenant_id IS NULL` (nếu connection chưa bị terminate). | Trong `TASK-627` (`PluginDbContractViewService`), với view `TENANT_OR_SYSTEM` nên sinh điều kiện `WHERE public.op_plugin_tenant() IS NOT NULL AND (s.tenant_id IS NULL OR s.tenant_id = public.op_plugin_tenant())` để đảm bảo rogue/revoked role luôn nhận 0 dòng đúng `V-S21-06`. |
| S-38 | Low | **`PluginManifest.CONTRACT_PATTERN` vs tên contract có dấu chấm:** `PluginManifest.java` L64 kiểm `contract` theo regex `^[a-z][a-z0-9_]{1,119}$` (chỉ dấu gạch dưới, ví dụ `employee_identity`), trong khi `PluginDbContractCatalog` và `DES-DB` §7.4 ghi tên contract có dấu chấm (`organization.branch`, `workflow.instance`, `employee.profile`), còn `PluginDbDataAccessModeService` đối chiếu bằng `view_name` (`api_*_v`). | Developer khi cập nhật `plugins/*/plugin.json` ở `TASK-627` dùng dạng gạch dưới (`organization_branch`, `organization_department`, `workflow_instance`, `employee_profile`) cho khớp `CONTRACT_PATTERN` (hoặc đồng bộ mapper contract name). |
| S-39 | Low | **Write scope `TASK-628` cho `pgbouncer_auth` / `op_pgbouncer_lookup`:** `DES-DB` 0.12 §5.3 yêu cầu role `pgbouncer_auth` + hàm `pg_catalog.op_pgbouncer_lookup($1)` để thay `userlist.txt` tĩnh, nhưng `TASK-628` 0.1 mới liệt kê `docker-compose.yml` và `docker/pgbouncer/**`, chưa liệt kê `docker/postgres/init/**` (hiện chứa `04-create-plugin-db-roles.sql`) hoặc script DBA/migration tương ứng. | PM bổ sung `docker/postgres/init/**` (và runbook DBA nếu áp lên DB có sẵn) vào write scope `TASK-628` trước khi Developer triển khai PgBouncer `auth_query`. |

### 0.12.4. Verdict, gate và việc tiếp theo

- **Verdict re-check thiết kế 100% (1.6): PASS — 0 Critical và 0 High còn mở.** Bộ tài liệu thiết kế Sprint 21 (`CONF 1.3`, `SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES-ARCH 0.12`, `DES-DB 0.12`, `DES-API 1.4`, `TASK-621`..`TASK-630`) đã đầy đủ, nhất quán và khả thi với codebase/migration hiện hành ở mức thiết kế.
- **Phạm vi và giới hạn (không hiểu nhầm):**
  - Đây là **PASS đánh giá thiết kế độc lập**, đủ điều kiện kỹ thuật để PM xem xét gate `Design ready`.
  - **Không** phải QA sign-off bước 08 (`TR-S21-001`), **không** phải PM DoD/Closure, và **không** chứng minh runtime cho các phần chưa triển khai (`TASK-624`..`TASK-630`, `S-30` legacy target, `M-12` Phương án B, `S-33` startup check, `OBS-05` `CrossPluginWritePayloadKey`, `PgBouncer`, `MinIO`, `Vault`, `postgres-replica`, `Prometheus`, E2E 3 container `T21-11`).
- **Việc tiếp theo cho PM / Developer / QA:**
  1. PM cập nhật `READ-S21-001` và quyết định gate `Design ready` theo thẩm quyền PM (kèm bổ sung `S-39` vào write scope `TASK-628` và lưu ý `S-36`..`S-38` cho Developer).
  2. Developer triển khai tuần tự/song song `TASK-622` (phần còn lại `M-12 B` + `S-33`), `TASK-623` (`S-30`), `TASK-624`, `TASK-625`, `TASK-626`, `TASK-627`, `TASK-628`, `TASK-629`, `TASK-630` trên môi trường thật.
  3. QA thực thi toàn bộ kiểm chứng runtime trên PostgreSQL 16/Redis/Kafka/PgBouncer/MinIO/Vault/Replica/3-container thật và cập nhật kết quả/ảnh nghiệm thu vào **một** `TR-S21-001` canonical.

### 0.12.5. Evidence index (mới, 1.6)

| File | Nội dung |
| :--- | :--- |
| [`00_baseline_versions.log`](evidence_rev_1_6/00_baseline_versions.log) | Branch/commit `bd8b9f4b`, version + SHA-256 `CONF 1.3`, `SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES-ARCH 0.12`, `DES-DB 0.12`, `DES-API 1.4`, `HANDOFF-S21-029 1.0`, `TASK-620`..`TASK-630` |
| [`01_codebase_and_schema_parity_scan.log`](evidence_rev_1_6/01_codebase_and_schema_parity_scan.log) | Đối chiếu read-only `CrossPluginWritePayloadKey`, `PluginInProcessGateFilter`, `JwtTokenService`, `PluginRuntimeGatewayService`, `VaultSecretStore`/`SecretStoreRouter`, `PluginDbStorageProvider`/`PluginDbControlSupport`, `PluginManifest`, `PluginDataAccess`/`PluginDbClient`, `docker-compose.yml`, `docker/pgbouncer/pgbouncer.ini` |
| [`02_check_docs_final.log`](evidence_rev_1_6/02_check_docs_final.log) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` exit 0 sau khi ghi `REV-S21-001` 1.6 |

## 1. Mục tiêu và phương pháp

1. Kiểm chứng độc lập các tuyên bố kỹ thuật của `SOL-S21-001`, `ADR-S21-001…003`, `DES-ARCH/DB/API/UI-S21-001` baseline **0.2** trên PostgreSQL 16 thật, không H2/mock.
2. Chạy đúng các contract quan trọng: provisioning contract view theo DES-DB §7.5, `NOBYPASSRLS`, `openerp_control`, `SET LOCAL ROLE`, RLS/`session_user`, cross-tenant/plugin, DDL denial, revoke/rotation.
3. Không sửa `src/**`, `plugins/**`, `05_solutions/**`, `06_designs/**`, `AGENTS.md`, `.agents/rules/**`; không commit/push.
4. Chỉ ghi hai nhóm artifact: báo cáo này và SQL/log nhỏ trong `09_review/evidence/`. Test dùng database `s21_review_db` và role prefix `s21r_*`/tenant test riêng; không xóa/ghi đè dữ liệu `openerp_dev`.

### 1.1. Cảnh báo version drift

- Khi bắt đầu review, SOL/ADR-001/002/003, DES-DB, DES-ARCH đang ở **0.2**; DES-API/UI ở **0.2**. Toàn bộ test runtime trong báo cáo này được thiết kế và chạy theo **SQL của 0.2**.
- Trong lúc review, Architect ghi **0.3** cho SOL, ADR-S21-001/002/003, DES-DB, DES-ARCH (và sau đó DES-API) để bổ sung Q13/Q14 theo CONF 1.1. DES-UI vẫn 0.2 N/A.
- Báo cáo ghi version thực tế đã đọc: 0.2 cho phần runtime/kỹ thuật; 0.3 chỉ được **spot-check** để xác nhận các lỗi SQL dưới đây còn tồn tại, **không** phải review đầy đủ Q13/Q14.
- Vì vậy, mọi kết luận PASS/FAIL dưới đây gắn với baseline 0.2; Q13/Q14 của 0.3 là **Not reviewed** trong báo cáo này.

## 2. Baseline, môi trường và phạm vi dữ liệu test

### 2.1. Baseline mã nguồn

| Hạng mục | Giá trị |
| :--- | :--- |
| Commit | `86198b68da7e709cc3ff4e999d365e0403bba03c` (`develop`) |
| Working tree | Sprint 21 docs đang `M`/`??`; SOL/ADR/DES là untracked/modified; chưa có item/code Sprint 21 |
| Implementation | `grep` `PluginDbConnectionService\|plugin-db\|PluginDbCredential\|openerp_meta\|openerp_control` trong `src`/`plugins` không có match (`evidence/28_source_implementation_scan.log`); API runtime Not Run |
| PostgreSQL | `openerp-postgres-primary`, image `postgres:16-alpine`, `PostgreSQL 16.16` |
| Redis | `openerp-redis`, `redis:7.2-alpine` (đang chạy; không dùng cho test DB) |
| Database test | `s21_review_db` (disposable), owner `openerp` |
| Dữ liệu dev | Không sửa/xóa `openerp_dev`; test role dùng prefix `s21r_*` và tenant `a1a1a1a1…`/`b2b2b2b2…` |

### 2.2. Version tài liệu thực tế

| Tài liệu | Version lúc đọc đầu | Version trên đĩa lúc kết thúc review | Ghi chú |
| :--- | :--- | :--- | :--- |
| READ-S21-001 | 0.6 | 0.6 | Scope Approved Q1–Q14; Q13 residual accepted |
| CONF-S21-001 | 1.1 | 1.1 | AC-S21-01…17; Q13/Q14 đã chốt |
| SOL-S21-001 | 0.2 | 0.3 | 0.3 bổ sung Q13/Q14 |
| ADR-S21-001 | 0.2 | 0.3 | 0.3 revalidated Q13/Q14 |
| ADR-S21-002 | 0.2 | 0.3 | 0.3 bổ sung backup/restore/health |
| ADR-S21-003 | 0.2 | 0.3 | 0.3 bổ sung Q13/Q14 |
| DES-ARCH-S21-001 | 0.2 | 0.3 | 0.3 bổ sung Q13/Q14 |
| DES-DB-S21-001 | 0.2 | 0.3 | 0.3 bổ sung `<schema>_owner`, `pbk_*`, `prs_*`, proof gate |
| DES-API-S21-001 | 0.2 | 0.3 | 0.3 xuất hiện cuối review; API runtime chưa có code |
| DES-UI-S21-001 | 0.2 (N/A) | 0.2 (N/A) | Không có UI Sprint 21 |

### 2.3. Ánh xạ role test sang thiết kế

Thiết kế dùng các role `openerp_meta`, `openerp_migrator`, `openerp_control`, `openerp_app`, `openerp_platform`. Các role này chưa tồn tại trong cluster dev; để không thay đổi role dev, review tạo role disposable tương đương thuộc tính:

| Role thiết kế | Role test | Thuộc tính test |
| :--- | :--- | :--- |
| `openerp_meta` | `s21r_meta` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` |
| `openerp_migrator` | `s21r_migrator` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` |
| `openerp_control` | `s21r_control` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE`, member `pg_signal_backend` |
| `openerp_app` | `s21r_app` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, member `s21r_control` `INHERIT FALSE, SET TRUE` |
| `openerp_platform` | `s21r_platform` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` |
| `tenant_<id8>_reader` | `tenant_a1a1a1a_reader`, `tenant_b2b2b2b_reader` | `NOLOGIN`, chỉ `USAGE core_read` + `SELECT` 3 view + EXECUTE function |
| `<schema>_app` | `tenant_a1a1a1a_employee_app`, `tenant_a1a1a1a_attendance_app`, `tenant_b2b2b2b_employee_app`, `tenant_b2b2b2b_attendance_app` | `NOLOGIN`, USAGE schema, DML bảng |
| `pdb_<tenant8>_<pluginhash8>_<gen8>` | `pdb_a1a1a1a_e1e2e3e4_g00000001`, `pdb_a1a1a1a_a1a1a1a_g00000001`, `pdb_b2b2b2b_e1e2e3e4_g00000001`, `pdb_a1a1a1a_a1a1a1a_g00000002` | `LOGIN`, `CONNECTION LIMIT 5`, `VALID UNTIL 2030`, member app + reader |
| Role không mapping | `s21r_rogue` | `LOGIN`, member `tenant_a1a1a1a_reader`, không có row binding |

Tenant test: A = `a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1`; B = `b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2`. Plugin test: `employee` (producer), `attendance` (consumer).

## 3. Kết quả kiểm chứng tổng hợp

| # | Nhóm kiểm chứng | Kết quả | Bằng chứng chính |
| ---: | :--- | :--- | :--- |
| 1 | Provisioning contract view theo DES-DB §7.5 | **PASS (có điều kiện S-01)** | Preflight fail-closed; view owner `s21r_meta`; `CREATE` bị revoke; grant consumer ổn định; audit row `ACTIVE` |
| 2 | `NOBYPASSRLS`/role attributes | **PASS** | `rolsuper=rolbypassrls=rolcreatedb=rolcreaterole=false` cho meta/pdb/platform; control `CREATEROLE`; app không `CREATEROLE` |
| 3 | `SET LOCAL ROLE openerp_control` + `CREATEROLE` + `pg_signal_backend` + `RESET ROLE` | **PASS** | Tạo generation 2 trong transaction; terminate backend thật; control không inherit DML; `RESET ROLE` trước commit |
| 4 | SQL provisioning role direct (search_path/log GUC) | **FAIL** | `log_statement='ddl,mod'` invalid; control không set được SUSET; quoted `search_path` thành một schema name |
| 5 | Cô lập tenant/plugin + GUC spoof + missing mapping | **PASS** | A chỉ thấy A; B chỉ thấy B; GUC sang tenant khác không đổi; rogue `NULL`/0 row; revoked/expired 0 row; contract lọc row B sai |
| 6 | DDL denial + quyền ngoài phạm vi | **PASS (residual TEMP/public USAGE)** | `CREATE/ALTER/DROP/TRUNCATE` bị từ chối; không `CREATEROLE`/`CREATEDB`; không đọc schema/plugin/tenant khác |
| 7 | Credential leak (static + log) | **PASS static; API runtime Not Run** | Không có secret thật trong docs; log PostgreSQL không có password; API `no-store` mới là thiết kế, chưa có code |
| 8 | PgBouncer | **Blocked / Not tested** | Container không chạy; config `pool_mode=transaction`, `auth_file` chỉ có user `openerp`; không thể test `pdb_*` |
| 9 | Truy vết AC/tài liệu chéo | **FAIL (Partial)** | AC-17 chỉ có ở 0.3; Q13/Q14 0.3 chưa review; M-05 `openerp_migrator` NOLOGIN nhưng §7.5 yêu cầu connection |

## 4. Must-fix

### M-01 — `log_statement='ddl,mod'` là giá trị không hợp lệ

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.2 §5.3 (khối `ALTER ROLE pdb_* SET log_statement`), §14; ADR-S21-002 §2.10; DES-DB 0.3 §5.3 vẫn còn |
| Tác động | Role provisioning transaction fail; nếu Developer sửa thành `all` sẽ tăng log literal/PII; không thể triển khai đúng runbook |

Lệnh thực tế:

```sql
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_statement = 'ddl,mod';
```

Kết quả:

```text
ERROR:  invalid value for parameter "log_statement": "ddl,mod"
HINT:  Available values: none, ddl, mod, all.
```

`log_statement` chỉ nhận **một** trong `none|ddl|mod|all`; không nhận danh sách `ddl,mod`. Cần:
- Chọn `ddl` hoặc `mod` hoặc `all` theo phân loại dữ liệu; nếu cần cả DDL và DML, dùng `all` + `pgaudit`/redaction/retention đã ghi residual, hoặc `pgaudit.log='ddl,mod'` (khác tham số).
- Sửa §5.3, §14, ADR-002 §2.10 và test lại `SHOW log_statement` trên pdb role.

### M-02 — `openerp_control` không thể set các GUC log (SUSET)

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.2 §5.3 (transaction `PluginDbRoleControlService`); DES-ARCH §3.1; DES-DB 0.3 §5.3 vẫn còn |
| Tác động | Role provisioning fail dù đã sửa M-01; `openerp_control` là `NOSUPERUSER` theo đúng thiết kế nên không thể set `log_statement`, `log_parameter_max_length`, `log_min_duration_statement` |

Lệnh thực tế (sau `SET LOCAL ROLE s21r_control`):

```sql
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_statement = 'ddl';
```

Kết quả:

```text
ERROR:  permission denied to set parameter "log_statement"
```

Kiểm tra `pg_settings`:

```text
log_min_duration_statement|superuser
log_parameter_max_length|superuser
log_statement|superuser
statement_timeout|user
```

Cần tách provisioning: `openerp_control` chỉ tạo/alter/drop role, grant membership, set `search_path`/`statement_timeout`/`lock_timeout`/`idle_in_transaction_session_timeout` (user-settable); các tham số SUSET do **DBA/superuser bootstrap** set trước/sau, hoặc dùng `ALTER SYSTEM`/`pgaudit`/cấu hình instance có audit. Ghi rõ ai chạy, khi nào, fail-closed nếu thiếu. Nếu không, Developer không thể triển khai đúng sequence trong §5.3.

### M-03 — `search_path` đặt bằng chuỗi quoted trở thành một schema name

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.2 §5.3 (`SET search_path = 'tenant_<id8>_<plugin>, pg_catalog'`), §12; DES-DB 0.3 §5.3/§5.6 vẫn còn |
| Tác động | Plugin dùng SQL/ORM không qualify schema sẽ lỗi `relation does not exist`; `SHOW search_path` không đúng invariant §13; backup/restore role `prs_*` cũng bị |

Reproduce trên role probe:

```sql
ALTER ROLE s21r_sp_quoted SET search_path = 'tenant_a1a1a1a_employee, pg_catalog';
```

Kết quả khi login:

```text
show search_path              -> "tenant_a1a1a1a_employee, pg_catalog"
select current_schemas(true)  -> {pg_catalog}
select count(*) from plg_employee_profiles
ERROR:  relation "plg_employee_profiles" does not exist
```

Dạng đúng (đã kiểm):

```sql
ALTER ROLE s21r_sp_quoted SET search_path = tenant_a1a1a1a_employee, pg_catalog;
-- show search_path -> tenant_a1a1a1a_employee, pg_catalog
-- current_schemas(true) -> {tenant_a1a1a1a_employee,pg_catalog}
-- select count(*) from plg_employee_profiles -> 3
```

Cần sửa SQL role default (bỏ quote bao quanh cả danh sách, hoặc dùng `SET search_path TO "schema", pg_catalog` trong session), cập nhật cả role `pdb_*` và `prs_*`, và test unqualified SQL/ORM. Descriptor `session.search_path` trong DES-ARCH §6.1 dùng dạng đúng nhưng không bù được role default sai nếu SDK không set.

### M-04 — Thiếu grant sequence cho `core_meta.plugin_db_audit`

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.2 §5.5; DES-DB 0.3 §5.5 vẫn thiếu; `plugin_db_audit.id bigserial` tại §3.5 |
| Tác động | `openerp_app` (và 0.3 `openerp_migrator`) có `INSERT` bảng nhưng không có `USAGE` sequence; mọi audit insert thất bại, AC-S21-12 không đạt |

Lệnh thực tế:

```sql
-- GRANT SELECT, INSERT ON core_meta.plugin_db_audit TO openerp_app; (theo DES-DB)
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor)
VALUES ('a1a1a1a1-…','attendance','ISSUE','s21r_app');
```

Kết quả:

```text
ERROR:  permission denied for sequence plugin_db_audit_id_seq
```

Sau khi bổ sung:

```sql
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq TO openerp_app;
```

Kết quả: `INSERT 0 1`; row audit đọc được. Cần bổ sung grant sequence tương ứng vào §5.5 cho `openerp_app` và `openerp_migrator` (0.3), hoặc đổi `id bigserial` sang `identity`/UUID có grant phù hợp; test audit write và append-only.

### M-05 — `openerp_migrator` là `NOLOGIN` nhưng §7.5 yêu cầu “connection `openerp_migrator`”

| Trường | Nội dung |
| :--- | :--- |
| Mức | **High (Must-fix)** |
| Vị trí | DES-DB 0.2 §5.1 (NOLOGIN), §7.5 (“Chạy bằng connection `openerp_migrator`”), §9.3; DES-DB 0.3 §5.1/§7.5 vẫn còn; ADR-002 §2.9 |
| Tác động | Không có login role/đường kết nối hợp lệ để chạy migration/provisioning đúng như tài liệu; `openerp_app` không được grant membership `openerp_migrator`, cấp membership này sẽ cho app DDL |

Bằng chứng:

```text
$ psql -U s21r_migrator -d s21_review_db
FATAL: role "s21r_migrator" is not permitted to log in
```

(`s21r_migrator` là role test tương đương `openerp_migrator`; xem bảng ánh xạ mục 2.3.) Trong test, chỉ chạy được provisioning bằng `SET SESSION AUTHORIZATION s21r_migrator` từ superuser, không phải connection thật. Cần chọn một trong hai:
1. Định nghĩa login role provisioning riêng (`openerp_provisioner` hoặc tương đương) `LOGIN`, member `openerp_migrator` với `INHERIT FALSE, SET TRUE`, giới hạn network/credential/audit; hoặc
2. Ghi rõ provisioning/migration do DBA/superuser chạy và cập nhật §7.5/§12, bỏ câu “connection `openerp_migrator`”; nếu giữ `openerp_migrator` NOLOGIN thì phải có login khác `SET ROLE` với audit.

### 4.1. Điều kiện để chuyển các mục trên thành PASS

- M-01/M-02: SQL provisioning role direct chạy được end-to-end trên PostgreSQL 16 bằng role thật, không superuser cho control; log parameter hợp lệ; có bước DBA/SUSET riêng được ghi rõ.
- M-03: role default `search_path` resolve đúng hai schema; unqualified `SELECT/INSERT` trong schema plugin chạy được; không chứa `public`.
- M-04: audit insert của `openerp_app` (và `openerp_migrator` nếu 0.3) thành công; append-only giữ nguyên; sequence grant nằm trong §5.5.
- M-05: có login/connection identity rõ ràng cho provisioning/migration; test từ connection đó (không phải superuser `SET SESSION AUTHORIZATION`), có audit.

## 5. Should-fix

| Mã | Mức | Nội dung | Yêu cầu |
| :--- | :--- | :--- | :--- |
| S-01 | Medium | Preflight §7.5 kiểm `USAGE` schema + `SELECT` cột nguồn trước khi bước 1 grant chính các quyền đó; tenant/plugin mới chưa có grant sẽ fail preflight dù transaction có thể grant. | Tách bootstrap grant (DBA/TenantDatasourceService) khỏi preflight, hoặc preflight chỉ kiểm consumer role/membership rồi grant + verify sau; ghi rõ thứ tự. |
| S-02 | Medium | pdb role vẫn có `USAGE` trên `public` (từ PUBLIC) và `TEMP` trên database; AC-S21-03/07 nói “không quyền public/không DDL” nhưng test chỉ chặn `CREATE`/bảng. | Quyết định chấp nhận `USAGE` public/TEMP (không phải table access) hay revoke; ghi rõ trong AC/TR; nếu cấm temp table phải revoke `TEMP` có kiểm soát. |
| S-03 | High | PgBouncer không chạy; config hiện tại `pool_mode=transaction`, `auth_file` chỉ có `openerp`; không thể xác nhận `session_user`/`CONNECTION LIMIT` cho `pdb_*`. | Deployment guide phải dùng direct endpoint hoặc `pool_mode=session` + `auth_query`; thêm test PgBouncer vào QA/TP; không tuyên bố PASS khi chưa test. |
| S-04 | Medium | Q13/Q14 0.3 xuất hiện giữa review; báo cáo này không review backup/restore/health/proof gate; AC-S21-14/17 chưa có bằng chứng; SOL 0.2 chỉ trace AC-01…16. | Reviewer/PM review riêng 0.3 Q13/Q14; QA lập TP/TR map AC-S21-14/17; không dùng báo cáo này thay QA. |
| S-05 | Medium | `openerp_app` là member `openerp_control` `SET TRUE`; SQL injection/compromise app có thể tạo role/terminate backend; residual đã ghi nhưng chưa có audit alert/cơ chế phát hiện. | Thêm audit `PLUGIN_DB_CONTROL_ROLE_USED`, alert, network/credential hạn chế; test injection/least privilege. |
| S-06 | Medium | `openerp_migrator` membership `openerp_meta` `SET TRUE` cho phép owner core_meta (gồm đọc secret ciphertext/metadata, sửa view) trong thời gian provisioning; design chỉ khuyến nghị revoke sau provisioning. | Revoke ngay sau provisioning hoặc tách role provisioning hẹp; audit mọi lần `SET ROLE`; ghi residual nếu giữ. |
| S-07 | Low | `log_statement='all'`/literal SQL có residual PII dù `log_parameter_max_length=0`; design 0.2 đã ghi D07 nhưng chưa có test/retention cụ thể. | QA kiểm log không secret/PII; cấu hình retention/redaction; ưu tiên `ddl`/`mod` + pgaudit. |
| S-08 | Low | 0.3 thêm `<schema>_owner`, `pbk_*`, `prs_*`, proof gate, `plugin_db_backup/restore_run/health`; chưa được runtime test trong báo cáo này. | Đưa vào review 0.3/QA: restore role chỉ schema target, không member migrator/control/reader, TTL/terminate, proof fail-closed. |
| S-09 | Low | DEDICATED DB: role `pdb_*` là cluster-wide; database CONNECT có thể còn grant PUBLIC; chưa test cross-database. | Deployment runbook revoke CONNECT cho database không cần thiết; test tenant A không kết nối/đọc DB tenant B. |
| S-10 | Low | Platform policy `USING (true)` trên credential/binding/audit là quyết định có chủ đích nhưng bề mặt lớn; chưa có audit truy cập platform. | Thêm audit/metric truy cập platform; không cấp platform cho tenant runtime. |

## 6. Kiểm chứng chi tiết đã chạy

### 6.0. Lệnh thực thi (mẫu)

Tất cả script SQL nằm trong `09_review/evidence/`; chạy trực tiếp trên container PostgreSQL thật:

```bash
# Tạo database disposable
docker exec -e PGPASSWORD=openerp_dev_password openerp-postgres-primary \
  psql -U openerp -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE s21_review_db OWNER openerp;"

# Setup role/schema/bảng/RLS/core_read view
docker exec -i -e PGPASSWORD=openerp_dev_password openerp-postgres-primary \
  psql -U openerp -d s21_review_db -v ON_ERROR_STOP=1 < evidence/01_setup.sql

# Đăng nhập thật bằng pdb role (session_user = pdb, local socket trust)
docker exec -e PGPASSWORD=openerp_dev_password openerp-postgres-primary \
  psql -U pdb_a1a1a1a_e1e2e3e4_g00000001 -d s21_review_db -Atc "select session_user, public.op_plugin_tenant();"

# Provisioning contract view (role migrator, transaction + advisory lock)
docker exec -i -e PGPASSWORD=openerp_dev_password openerp-postgres-primary \
  psql -U openerp -d s21_review_db -v ON_ERROR_STOP=1 < evidence/05_provision_contract_view.sql
```

`CREATE ROLE`/`GRANT`/`ALTER ROLE` dùng `SET LOCAL ROLE` hoặc `SET SESSION AUTHORIZATION` như ghi trong từng script; không chạy test chính bằng superuser cho role runtime.

### 6.1. Provisioning contract view (§7.5)

**Kịch bản:** tenant A, producer `employee`, consumer `attendance`, role ổn định `tenant_a1a1a1a_attendance_app`.

| Bước | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Preflight thiếu consumer role | Fail-closed `PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: consumer role missing` | `evidence/03_preflight_output.log` |
| Preflight thiếu cột nguồn | Fail-closed `PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: source column grant missing` | `evidence/04_preflight_output.log` |
| Provisioning đầy đủ | PASS: view tạo bởi `s21r_meta`; `CREATE` bị revoke; grant consumer; audit `ACTIVE` | `evidence/05_provision_contract_view_output.log` |
| Kiểm object | view `api_employee_identity_v` owner `s21r_meta`; consumer SELECT `t`; pdb SELECT view `t`; pdb SELECT bảng gốc `f`; meta CREATE `f`, USAGE `t` | `evidence/05_provision_contract_view_output.log` |
| Audit row | tenant A, attendance, employee, contract `employee.identity` 1.0, status `ACTIVE`, granted_by `s21r_migrator` | `evidence/05_provision_contract_view_output.log` |

**Kết luận nhóm:** PASS về mặt runtime, với S-01 (preflight/bootstrap ordering) phải làm rõ.

### 6.2. Role attributes, `NOBYPASSRLS`, control role

| Kiểm chứng | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| `s21r_meta`, `s21r_migrator`, pdb, platform | `rolsuper=f`, `rolbypassrls=f`, `rolcreatedb=f`, `rolcreaterole=f` | `evidence/21_role_attributes.log` |
| `s21r_control` | `CREATEROLE=t`, `NOLOGIN`, member `pg_signal_backend` | `evidence/21_role_attributes.log` |
| `s21r_app` | `CREATEROLE=f`, member `s21r_control` `INHERIT FALSE, SET TRUE` | `evidence/21_role_attributes.log` |
| NOLOGIN | meta/control/migrator login bị `FATAL: role ... is not permitted to log in` | `evidence/21_role_attributes.log` |
| `SET LOCAL ROLE control` trong transaction | Tạo role generation 2, grant app/reader, `RESET ROLE`, commit thành công | `evidence/12_control_tests_output.log` |
| Control không inherit DML | `SET ROLE control; SELECT` schema attendance → `permission denied` | `evidence/12_control_tests_output.log` |
| Control không `SET ROLE` stable | `SET ROLE tenant_a1a1a1a_attendance_app` → `permission denied` | `evidence/12_control_tests_output.log` |
| `openerp_app` không `SET ROLE` meta/plugin | `SET ROLE s21r_meta`/`tenant_a1a1a1a_employee_app` → `permission denied` | `evidence/12_control_tests_output.log` |
| `pg_signal_backend` | `control_can_signal=t`, `pg_terminate_backend=t`; backend pdb bị terminate thật | `evidence/14_terminate_output.log`; `evidence/13_sleep_session.log` |
| Baseline Sprint 19 | `openerp_app/platform/job` đều `NOBYPASSRLS`; 3 bảng Core `relrowsecurity/relforcerowsecurity=t` | `evidence/22_baseline_roles.log` |

**Kết luận nhóm:** PASS. Xung đột `openerp_platform BYPASSRLS` của 0.1 đã hết; baseline Sprint 19 giữ `NOBYPASSRLS`.

### 6.3. Cô lập tenant/plugin, GUC spoof, fail-closed

| Kịch bản | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| pdb A `session_user`/`current_user` | đúng pdb A; `op_plugin_tenant()` = tenant A | `evidence/06_pdb_positive_output.log` |
| `core_read.user_scope_v` A | 2 row (A), 0 row B | `evidence/06_pdb_positive_output.log` |
| GUC spoof A → tenant B | vẫn 2 row A; 0 row B | `evidence/06_pdb_positive_output.log` |
| pdb B | 1 row B; 0 row A; GUC spoof A không đổi | `evidence/10_pdb_b_output.log` |
| pdb A đọc bảng gốc Core | `permission denied for table core_user_scope` | `evidence/09_pdb_denials_output.log` |
| pdb A đọc `core_meta` | `permission denied for schema core_meta` | `evidence/09_pdb_denials_output.log` |
| pdb A đọc tenant B | `permission denied for schema tenant_b2b2b2b_employee` | `evidence/09_pdb_denials_output.log` |
| pdb A đọc plugin khác cùng tenant | `permission denied for schema tenant_a1a1a1a_attendance` | `evidence/09_pdb_denials_output.log` |
| pdb A `SET ROLE` tenant B / control | `permission denied to set role ...` | `evidence/09_pdb_denials_output.log` |
| pdb A `SET SESSION AUTHORIZATION` | `permission denied to set session authorization` | `evidence/09_pdb_denials_output.log` |
| Rogue role không binding | `op_plugin_tenant() IS NULL`; `core_read` 0 row | `evidence/11_rogue_output.log` |
| Revoke binding | `op_plugin_tenant() IS NULL`; core_read 0; contract 0 | `evidence/27_binding_revoke_expire.log` |
| Expire `valid_until` | như trên; restore ACTIVE đọc lại bình thường | `evidence/27_binding_revoke_expire.log` |
| Contract view lọc tenant | attendance A đọc 2 row; row B sai trong schema A = 0; bảng gốc bị deny | `evidence/07_pdb_attendance_contract_output.log` |
| RLS core_meta A/B/không tenant | A 3 binding; B 1; không tenant 0 | `evidence/15_app_rls_and_audit_output.log` |
| Credential RLS | insert A OK; insert B dưới GUC A bị RLS violation | `evidence/15_app_rls_and_audit_output.log` |

**Kết luận nhóm:** PASS. `session_user` mapping không bị GUC spoof; fail-closed khi thiếu/revoke/expired mapping.

### 6.4. DDL denial và quyền ngoài phạm vi

| Kịch bản | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| `CREATE TABLE` trong schema plugin | `permission denied for schema` | `evidence/09_pdb_denials_output.log` |
| `ALTER TABLE`/`DROP TABLE` | `must be owner of table` | `evidence/09_pdb_denials_output.log` |
| `TRUNCATE` | `permission denied for table` | `evidence/09_pdb_denials_output.log` |
| `CREATE ROLE` từ pdb | `permission denied to create role` | `evidence/09_pdb_denials_output.log` |
| `CREATE SCHEMA` từ pdb | `permission denied for database` | `evidence/09_pdb_denials_output.log` |
| DML tenant/plugin khác | `permission denied for schema` | `evidence/09_pdb_denials_output.log` |
| `CREATE TEMP TABLE` | **được phép** (TEMP mặc định cho PUBLIC) | `evidence/09_pdb_denials_output.log` |
| `has_schema_privilege(public,'USAGE')` | `t`; `CREATE` `f`; `TEMP` `t` | `evidence/19_residual_privileges.log` |

**Kết luận nhóm:** PASS cho DDL persistent/role; residual `TEMP` và `USAGE public` ghi tại S-02.

### 6.5. Rotation, contract revoke, audit

| Kịch bản | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Generation 2 do control tạo | PASS | `evidence/12_control_tests_output.log` |
| Gen 2 đọc contract ngay, không grant lại | 2 row | `evidence/20_rotation_contract.log` |
| Revoke contract khỏi `tenant_a1a1a1a_attendance_app` | gen 1 và gen 2 đều `permission denied` | `evidence/20_rotation_contract.log` |
| Restore contract | gen 1/gen 2 đọc 2 row | `evidence/20_rotation_contract.log` |
| Audit insert | **FAIL** do thiếu sequence; sau grant sequence PASS | `evidence/15_app_rls_and_audit_output.log`; `evidence/16_audit_after_sequence_grant_output.log` |
| Audit append-only | UPDATE/DELETE bị `permission denied` | `evidence/15_app_rls_and_audit_output.log` |
| Policy unique index | 4 trường hợp duplicate đều fail đúng index | `evidence/17_policy_unique_output.log` |

### 6.6. Credential leak và PgBouncer

| Kiểm chứng | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Scan docs Sprint 21 tìm password/secret/private key/URL credential | Không có secret thật; chỉ placeholder `<secret>`/`secret_ref` | `evidence/24_doc_and_pgbouncer_scan.log` |
| Scan log PostgreSQL | Không có `password=`, `:password@`, `BEGIN PRIVATE KEY` | `evidence/23_pgbouncer_and_logs.log` |
| API `Cache-Control: no-store` | Design có; chưa có code để test runtime | `evidence/24_doc_and_pgbouncer_scan.log` |
| PgBouncer | **Blocked/Not tested**: container không chạy; profile on-demand; `pool_mode=transaction`; `auth_file` chỉ user `openerp` | `evidence/23_pgbouncer_and_logs.log`; `evidence/24_doc_and_pgbouncer_scan.log` |

## 7. Truy vết AC-S21-01…17 (mức review này)

| AC | Nội dung | Trạng thái review | Ghi chú |
| :--- | :--- | :--- | :--- |
| AC-S21-01 | Connection info đúng cặp, secret không log | **Not Run** (API chưa có code) | Design DES-API 0.2/0.3 có contract/no-store; static docs không secret |
| AC-S21-02 | Cross-tenant A/B, fail-closed, PgBouncer | **PASS (shared DB)** / PgBouncer Blocked | A không đọc/ghi B; GUC spoof vô hiệu; rogue 0 row |
| AC-S21-03 | Role least privilege, không public/Core/plugin khác | **PASS (có S-02)** | `NOBYPASSRLS`, không owner, DDL denied; còn `USAGE public`/TEMP |
| AC-S21-04 | Core-table read trong tenant, read-only, cấm platform | **PASS (3 bảng matrix)** | 3 view; base table denied; tenant filter; platform table denied |
| AC-S21-05 | Credential cấp/rotate/revoke | **Partial** | Role generation/rotation/revoke binding đã test; API chưa có code |
| AC-S21-06 | Core sở hữu schema/migration; checksum/restore | **Not Run** | Chỉ DDL ownership/denial; migration executor chưa code |
| AC-S21-07 | Runtime không DDL | **PASS (persistent DDL)** | CREATE/ALTER/DROP/TRUNCATE denied; TEMP residual S-02 |
| AC-S21-08 | SQL/ORM parameterized/injection | **Not Run** | Chưa có SDK/plugin code |
| AC-S21-09 | Quota/timeout/row limit | **Partial** | Role `CONNECTION LIMIT=5`, statement_timeout=3s; chưa load test |
| AC-S21-10 | Primary/replica/read-after-write | **Not Run** | Chưa có replica/API code |
| AC-S21-11 | Failure isolation/health | **Not Run** | Chưa có code |
| AC-S21-12 | Audit DDL/credential/Core-read/cross-plugin | **FAIL (M-04)** | Sequence audit thiếu; append-only/RLS đúng sau grant sequence |
| AC-S21-13 | 9 plugin/dual-mode/Kafka | **Not Run** | Chưa có code; design ADR-003 |
| AC-S21-14 | Q13 backup/restore/health/proof gate | **Not reviewed** (0.3) | 0.2 pending; 0.3 mới có; không PASS |
| AC-S21-15 | Docs/rule amendment | **Partial** | ADR-003 Proposed; rule chưa sửa; docs chưa duyệt |
| AC-S21-16 | UI Desktop/Mobile nếu có | **N/A** | DES-UI N/A; không có UI |
| AC-S21-17 | Q14 E2E/security runtime/TR canonical | **Not Run** | QA bước 08; báo cáo này không thay TR |

## 8. Rủi ro, giới hạn và blocker môi trường

1. **PgBouncer Blocked:** không chạy; config hiện tại transaction pooling + static userlist chỉ `openerp`; không thể xác nhận direct/session pooling cho `pdb_*`. Không tuyên bố PASS.
2. **API runtime Not Run:** chưa có code/item Sprint 21; không test được cấp/rotate/revoke descriptor, `Cache-Control: no-store`, log response, error envelope.
3. **Q13/Q14 0.3 Not reviewed:** backup/restore/health/proof gate, `<schema>_owner`, `pbk_*`/`prs_*`, schema fingerprint chưa được test; không tính PASS.
4. **Chỉ shared DB:** chưa test DEDICATED DB, read replica, Redis, Kafka/outbox, 9 plugin.
5. **Hiệu năng:** không đo latency/pool/log volume; không có ngưỡng.
6. **Residual đã biết:** credential theft/process compromise; `openerp_app`→`openerp_control`; log literal/PII; `openerp_migrator`→`openerp_meta`; platform `USING(true)`; TEMP/public USAGE.
7. **Test role prefix:** kết quả gắn với role `s21r_*` tương đương thuộc tính; role `openerp_meta`/`control`/`migrator` thật chưa tồn tại trong dev, DBA runbook phải tạo theo D02.

## 9. Kết luận reviewer độc lập

- **Mô hình cô lập tenant/plugin của 0.2 đạt:** `session_user` mapping + schema/role/grant + `core_read` view + contract view chứng minh fail-closed; GUC spoof không có tác dụng; DDL runtime bị chặn; rotation grant ổn định.
- **Thiết kế chưa đủ điều kiện Design ready:** 5 Must-fix M-01…M-05 nằm trong SQL provisioning/audit/connection identity; nếu Developer code theo 0.2, role provisioning và audit insert sẽ fail, plugin unqualified SQL sẽ lỗi.
- **Q13/Q14:** tại baseline 0.2 là Pending; 0.3 xuất hiện giữa review nhưng **không được review/test** trong báo cáo này. Không coi Q13/Q14 là PASS; AC-S21-14/17 chưa có bằng chứng.
- **Không tuyên bố Approved/Closed/Design ready/QA Pass.** PM quyết định gate sau khi Architect sửa và reviewer/QA kiểm lại.

### 9.1. Việc PM cần làm tiếp

1. Giao Architect sửa M-01…M-05 trong DES-DB/SOL/ADR (0.2/0.3), kèm SQL test cập nhật; bump version và ghi history.
2. Yêu cầu DBA runbook: tạo `openerp_meta`/`openerp_migrator`/`openerp_control` đúng prerequisite D02; set các GUC SUSET bằng superuser/DBA; định nghĩa connection identity cho migration/provisioning.
3. Review riêng 0.3 cho Q13/Q14 backup/restore/health/proof gate và `<schema>_owner`/`pbk_*`/`prs_*`; không dùng báo cáo này thay review 0.3.
4. Đưa PgBouncer direct/session pooling + `session_user`/`CONNECTION LIMIT` vào TP/TR-S21-001; nếu chưa test, ghi Blocked/Should-fix, không Pass.
5. Chỉ sau khi Must-fix đóng, reviewer xác nhận lại và PM kiểm gate mới tuyên bố Design ready; sau đó cấp item FEAT/TASK/REFACTOR và QA bước 08.

## 10. Evidence index

| File | Nội dung |
| :--- | :--- |
| `evidence/01_setup.sql`, `evidence/01_setup_output.log` | Tạo database/role/schema/bảng test, RLS, core_read view, plugin schema |
| `evidence/02_create_pdb_g1.sql`, `evidence/02_create_pdb_g1_output.log` | Lần đầu tạo pdb role bằng control; lỗi SUSET `log_statement` (M-02) |
| `evidence/02b_create_pdb_g1_without_suset.sql`, `evidence/02b_create_pdb_g1_output.log` | Tạo pdb role bằng control với GUC user-settable |
| `evidence/02c_dba_log_settings.sql`, `evidence/02c_dba_log_settings_output.log` | Chứng minh `log_statement='ddl,mod'` invalid (M-01) |
| `evidence/02d_dba_log_settings_valid.sql`, `evidence/02d_dba_log_settings_output.log` | DBA set log value hợp lệ để tiếp tục test |
| `evidence/03_preflight_missing_consumer.sql`, `evidence/03_preflight_output.log` | Preflight fail-closed thiếu consumer role |
| `evidence/04_preflight_missing_column.sql`, `evidence/04_preflight_output.log` | Preflight fail-closed thiếu cột nguồn |
| `evidence/05_provision_contract_view.sql`, `evidence/05_provision_contract_view_output.log` | Provisioning contract view đầy đủ + audit |
| `evidence/06_pdb_positive.sql`, `evidence/06_pdb_positive_output.log` | pdb A dương tính, GUC spoof, DML own schema |
| `evidence/07_pdb_attendance_contract.sql`, `evidence/07_pdb_attendance_contract_output.log` | Consumer contract view, lọc tenant, không bảng gốc |
| `evidence/08_search_path_fix_output.log` | Sửa search_path và unqualified SQL |
| `evidence/09_pdb_denials.sql`, `evidence/09_pdb_denials_output.log` | Cross-tenant/plugin/DDL/role escalation denial |
| `evidence/10_pdb_b_and_rogue.sql`, `evidence/10_pdb_b_output.log`, `evidence/11_rogue_output.log` | Tenant B, rogue mapping NULL/0 |
| `evidence/12_control_tests.sql`, `evidence/12_control_tests_output.log` | Control boundary, tạo generation 2 |
| `evidence/13_sleep_session.log`, `evidence/14_terminate_output.log` | `pg_signal_backend` terminate thật |
| `evidence/15_app_rls_and_audit.sql`, `evidence/15_app_rls_and_audit_output.log` | RLS core_meta, audit sequence failure (M-04) |
| `evidence/16_audit_after_sequence_grant_output.log` | Audit insert PASS sau grant sequence |
| `evidence/17_policy_unique_output.log` | 4 partial unique index policy |
| `evidence/18_search_path_defect.log` | Reproduce quoted search_path (M-03) |
| `evidence/19_residual_privileges.log` | public USAGE/CREATE, TEMP residual |
| `evidence/20_rotation_contract.log` | Rotation 2 generation + revoke contract |
| `evidence/21_role_attributes.log` | Role attributes/membership/NOLOGIN/signal inheritance |
| `evidence/22_baseline_roles.log` | Baseline Sprint 19 `NOBYPASSRLS`, RLS Core |
| `evidence/23_pgbouncer_and_logs.log` | PgBouncer not running, log secret scan |
| `evidence/24_doc_and_pgbouncer_scan.log` | Docs secret scan, PgBouncer config |
| `evidence/25_versions_baseline.log` | Commit/working tree/version drift |
| `evidence/26_cleanup_probes.log` | Dọn probe role tạm |
| `evidence/27_binding_revoke_expire.log` | Revoke/expired binding fail-closed, restore |
| `evidence/28_source_implementation_scan.log` | Xác nhận chưa có code Sprint 21; API runtime Not Run |

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | Review độc lập baseline 0.2 trên PostgreSQL 16.16; PASS provisioning/isolation/role/DDL; FAIL do M-01…M-05; PgBouncer/API Blocked; Q13/Q14 0.3 Not reviewed | Reviewer kỹ thuật độc lập theo work order PM; bằng chứng trong `09_review/evidence/` |
| 1.1 | 2026-12-08 | Re-review 0.4 trên PostgreSQL 16.16 (database `s21_review_r2`): M-01…M-05 **Fixed**; Q13 proof gate/role/health/audit/pg_dump/restore drill được kiểm; phát hiện **M-06** (restore command fail) và **M-07** (proof gate không xác minh artifact/checksum/key); **FAIL**; PgBouncer Blocked, API runtime Not Run, Q14 chưa có TR; version drift READ 0.8/HANDOFF 1.7/DES-DB hash đổi giữa review | Reviewer kỹ thuật độc lập; bằng chứng mới trong `09_review/evidence_rev_1_1/`; không thay QA sign-off/PM Design ready |
| 1.2 | 2026-12-08 | Re-review 0.5 trên PostgreSQL 16.16 (database `s21_review_r3`, role `s21r3_*`, drill `s21r3_drill`, production test `s21r3_prod`): M-06 pre-provision/drill/`--schema`/preflight **PASS**; **M-07 Fixed** (verifier HEAD/checksum/key, fake row không token, token required/expired/consumed/mismatch, metadata mutation → `_CHECKSUM_MISMATCH`, key revoke → `_UNVERIFIABLE`, fingerprint → `_MISMATCH`, valid token → DDL pass); phát hiện **M-08** production restore fail + ghi dở khi có contract view và **M-09** object owner `prs_*`/`DROP ROLE` fail; S-23 verifier thiếu sequence, S-24 preflight DB thiếu; regression 72/72; **FAIL**; drift READ 1.0→1.1, HANDOFF-004 và 0.6 xuất hiện sau runtime test — 0.6 **không** được verify | Reviewer kỹ thuật độc lập; evidence `09_review/evidence_rev_1_2/`; không thay QA sign-off/PM Design ready/0.6 gate |
| 1.3 | 2026-12-08 | Re-check 0.6+0.7 trên PostgreSQL 16.16 (database `s21_review_r4`, role/DB prefix `s21r4_*`, audit DB `s21r4_audit`): **M-08 closed** (drop view → restore `--role --schema --clean` exit 0, schema OID `162532` unchanged, 4 row, object owner `<schema>_owner`, view reprovision owner `openerp_meta` 4 row, re-grant ACL, thiếu regrant → `_VERIFY_FAILED`); **M-09 closed** (owner đúng, `REVOKE ALL ON DATABASE`+`DROP ROLE` rc=0, negative thiếu `--role` owner `prs_*`/drop rc=1); **S-23 closed** (sequence+policy → verifier `INSERT ... RETURNING id` rc=0, thiếu sequence/policy fail, UPDATE/DELETE denied, app/migrator rc=0); **S-24 closed** (catalog-first, SQLSTATE `3D000` → `_DRILL_UNAVAILABLE`); M-06 drill/M-07 proof gate không tái phát; regression 72/72; **PASS** trên phạm vi re-check, 0 Critical/High; S-25 Low stale input refs; **S-26 Medium** audit action `RESTORE_CONTRACT_VIEW_*` thiếu CHECK/enum + `_SKIPPED` 41 ký tự; không Approved/Closed/Design ready/QA Pass | Reviewer kỹ thuật độc lập theo HANDOFF-S21-006 1.0; evidence `09_review/evidence_rev_1_3/`; không thay PM gate/QA bước 08 |
| 1.4 | 2026-12-09 | **Re-check thiết kế 0.9 TASK-621/622/623 (DES-ARCH 0.9 §16, DES-DB 0.9 §10.5–10.7, DES-API 1.2 §3.2–3.4, CONF 1.2, ADR-003 1.1):** **FAIL — Design ready chưa đạt**; 03 **Must-fix High**: M-10 target applier endpoint có thể bị gọi qua runtime gateway/in-process gate, M-11 thiếu producer/field authorization, M-12 late-success sau ack-timeout không reconcile/không thuộc residual đã duyệt; 02 Must-fix Medium: M-13 mâu thuẫn 200 `_DUPLICATE` vs 409 `_ALREADY_SETTLED`, M-14 DES-ARCH/TASK-622 còn ghi residual atomicity “chưa được duyệt” trái CONF 1.2; Should-fix S-27 migration numbering, S-28 retry/backoff config, S-29 status mapping, S-30 rollback E2E target legacy, S-31 checkpoint semantics, S-32 PII at-rest. Đã đối chiếu 4 khuôn mẫu API (không vi phạm cấu trúc) và tenant isolation (đạt thiết kế, QA runtime sau). Không chạy Maven/retest code; không thay QA sign-off/PM Design ready/Approval/Closure/commit | Reviewer kỹ thuật độc lập theo HANDOFF-S21-022 1.0; đọc đối chiếu DES/CONF/TASK/ADR + source baseline read-only; không có evidence runtime mới |
| 1.5 | 2026-12-09 | **Re-check 0.10 remediation (DES-ARCH 0.10 / DES-DB 0.10 / DES-API 1.3 theo HANDOFF-S21-023):** M-10 đóng ở mức thiết kế (dispatch-only path tại gateway/in-process gate trước auth/forward/rewrite, dispatch token `aud=plugin-dispatch`/`dispatch_scope`/tenant/target/event/TTL, target verify JWKS/claim/user rỗng, network policy, T21-13); M-11 đóng (manifest `cross_plugin_writes` producer/entity/field, deny mặc định, Core chặn trước enqueue + target re-validate, không silent-skip, audit DENY, T21-14); M-13 đóng (cùng loại 200 `_DUPLICATE`, khác loại 409 `_ALREADY_SETTLED`, race 23505 map, thống nhất 3 doc); M-14 đóng phần DES, còn TASK-621 §5/TASK-622 §3 lệch CONF 1.2 (PM sửa); S-27/S-28/S-29/S-31/S-32 đóng; S-30 chờ PM chốt; **M-12 vẫn High mở, Pending user decision** (A/B/C chưa được duyệt, không tự chấp nhận); phát hiện S-33 TTL config max 120 vs ≤60, S-34 manifest `cross_plugin_writes` chưa có owner/scope trong TASK-622, S-35 gate asset/dispatch-aud defense-in-depth. **FAIL — Design ready chưa đạt**; không QA sign-off/Approved/Closed/DoD | HANDOFF-S21-023 1.0; REV-S21-001 1.4; DES-ARCH 0.10/DES-DB 0.10/DES-API 1.3; CONF 1.2; source read-only; evidence `09_review/evidence_rev_1_5/` |
| 1.6 | 2026-12-12 | **Re-check thiết kế 100% (`CONF 1.3`, `SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES-ARCH 0.12`, `DES-DB 0.12`, `DES-API 1.4`, `TASK-621..630` theo `HANDOFF-S21-029`):** **PASS — 0 Critical và 0 High còn mở ở mức thiết kế**; đóng **M-12 Phương án B** (`ack-timeout` 1800s > ~1055s, startup check, ops replay kiểm inbox + audit + alert, narrow residual `R-S21-19`), **TASK-625** (hướng B SQL/ORM facade dual-mode, SDK contract + normalization parity), **TASK-627** (10 contract views cho 12 cross-plugin read IDs, `TENANT_OR_SYSTEM`, `api_employee_profile_v` 32 cột & `api_form_response_v` 11 cột PII allowlists khớp schema migration thật, `DROP VIEW + CREATE VIEW`), **M-14**, **S-30**, **S-33** (TTL max 60s), **S-34**, **S-35** (`isForbidden` trước `asset=true` + chặn `aud=plugin-dispatch`), **OBS-05/06** (`CrossPluginWritePayloadKey` + §8/§9/§12 sync) và phạm vi hạ tầng 100% (**TASK-628/629/630**: PgBouncer `session` + `auth_query`, MinIO S3 adapter, `VaultSecretStore`, `postgres-replica` + `DEDICATED`, Prometheus metrics/alerts, plugin health/backup/restore clients, `PLATFORM_ACCESS` & log sink, E2E 3 container `T21-11`). Ghi nhận 04 Should-fix Low (`S-36`..`S-39`) không chặn Design ready. Không chạy Maven/DB/runtime mới; không thay QA sign-off (`TR-S21-001`) hay PM DoD/Closure | `HANDOFF-S21-029` 1.0; `CONF-S21-001` 1.3; `SOL` 1.0; `ADR-001` 0.9; `ADR-003` 1.2; `DES-ARCH` 0.12; `DES-DB` 0.12; `DES-API` 1.4; `TASK-621..630`; source/migration/docker read-only; evidence `09_review/evidence_rev_1_6/` |
