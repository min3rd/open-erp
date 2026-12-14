# Work Order Chặng 07 — Wave 4 (Tranche T3 9/9 Plugin Finish & Plugin Backup/Restore/Health Client + E2E 3-Container Harness)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-033 / Handoff (Work Order) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **In Progress — Đã giao 2 gói song song `W4-A` và `W4-B`** / 1.0 / 2026-12-12 |
| Người giao / người nhận | `sdlc-pm` / `sdlc-developer` (2 gói song song không trùng write scope / không tranh chấp `target/` / không tranh chấp `.m2`: `W4-A`, `W4-B`) |
| Baseline | Nhánh `feat/sprint-21-plugin-direct-db` + Wave 1 (`HANDOFF-S21-030` 1.1: 4/4 PASS) + Wave 2 (`HANDOFF-S21-031` 1.1: Core 128/128, T1 36/36) + Wave 3 (`HANDOFF-S21-032` 1.1: `W3-A` Infra 91/91 trên 6 container thật, `W3-B` T2 81/81 + `employee` S-30 PASS — 6/9 plugin DIRECT); Docker đang chạy: `openerp-postgres-primary` (`5432`), `openerp-postgres-replica` (`5433`), `openerp-pgbouncer` (`6432`), `openerp-minio` (`9000`/`9001`), `openerp-vault` (`8200`), `openerp-redis` (`6379`), `openerp-kafka` (`9092`) |
| Input chuẩn | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (A1/A2/A3); [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) **1.0**; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12** (§6.4, §11.2, §15 `V-ARCH-35`, §16.9 `T21-11`/`T21-08`, §17); [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12** (§7.4/§7.7, §11 + D-19 TOC filter); [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4** (§9–§11); [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) **1.6** |

## 1. Gói W4-A — Migrate Tranche T3 Finish (`attendance`, `document-template`, `office-webapp` — 9/9 Plugin DIRECT)

### 1.1. Mục tiêu & AC
Hoàn tất 3 plugin cuối cùng trong 9 plugin (`TASK-625` & `TASK-626`) theo đúng pattern đã kiểm chứng thành công ở Wave 2 (`W2-B`) và Wave 3 (`W3-B`):

1. **Migrate 100% Read + Write call-sites của 3 plugin Tranche T3 (`DES-ARCH` 0.12 §17):**
   - `attendance` (`plugins/attendance/src/main/java/**`)
   - `document-template` (`plugins/document-template/src/main/java/**`)
   - `office-webapp` (`plugins/office-webapp/src/main/java/**`)
   - Toàn bộ call-sites chuyển sang dual-mode facade overload `PluginDataClient.query(queryId, PluginSqlQuery, gatewayParams[, primary])` và `PluginDataClient.write(queryId, PluginSqlQuery, gatewayParams)` (`PluginSqlQuery.readPage` kèm `countSql` chuẩn cho mọi `LIST`; `PluginSqlQuery.writeReturning` khi đọc `first()`/`rows()`; `PluginSqlQuery.write` khi chỉ đọc `affectedRows()`).
2. **Cross-plugin read qua contract views `api_*_v` (`CONF 1.3` A2 + `DES-DB` 0.12 §7.4):**
   - Tái sử dụng pattern `producerSchema(tenantId, producerPlugin)` (chú ý quy tắc tên schema: `org-structure` → `tenant_<id8>_org_structure`, `employee` → `tenant_<id8>_employee`, `form` → `tenant_<id8>_form`, `workflow` → `tenant_<id8>_workflow`) đã kiểm chứng ở `FormSqlBuilder` (W3-B).
   - **`attendance` cross-plugin reads** (đối chiếu `plugins/attendance/plugin.json` `cross_plugin_reads`):
     - `employee`: `api_employee_identity_v` (8 cột), `api_employee_assignment_v` (11 cột)
     - `org-structure`: `api_org_branch_v` (9 cột), `api_org_department_v` (9 cột)
   - **`document-template` cross-plugin reads** (đối chiếu `plugins/document-template/plugin.json` `cross_plugin_reads`):
     - `employee`: `api_employee_profile_v` (32 cột PII allowlist A2), `api_employee_assignment_v` (11 cột)
     - `form`: `api_form_response_v` (11 cột PII allowlist A2), `api_form_file_v` (9 cột)
     - `workflow`: `api_workflow_instance_v` (10 cột)
     - `org-structure`: `api_org_branch_v` (9 cột)
   - **Cấm** `SELECT *`, **cấm** đọc bảng gốc plugin khác, **cấm** nối chuỗi input vào SQL, **cấm** hardcode `size = 100` khi đọc liên plugin (phải dùng `pageThrough`), giữ nguyên `plugin.json` `queries` cho rollback `GATEWAY` đến P4.
3. **Kiểm chứng 0 legacy named-query call-sites trên toàn bộ 9/9 plugin:**
   - Grep xác nhận `LEGACY_NAMED_QUERY_CALL_SITES=0` không chỉ trên T3 (`attendance`, `document-template`, `office-webapp`) mà trên **toàn bộ 9/9 plugin** (`catalog`, `organization`, `in-app-notification`, `employee`, `workflow`, `form`, `attendance`, `document-template`, `office-webapp`).

### 1.2. Write Scope & Dependency `W4-A`
- **Write scope được phép:**
  - `plugins/attendance/src/**` *(CHỈ Java backend — KHÔNG sửa `web/**`!)*
  - `plugins/document-template/src/**` *(CHỈ Java backend — KHÔNG sửa `web/**`!)*
  - `plugins/office-webapp/src/**` *(CHỈ Java backend — KHÔNG sửa `web/**`!)*
  - Items: cập nhật hoàn tất 9/9 plugin vào `TASK-625_direct_read_named_query_gap.md` (chuyển sang **`In Review`**) và `TASK-626_direct_write_call_site_migration.md` (chuyển sang **`In Review`**).
- **CẤM sửa:** `plugins/sdk/**`, `plugins/{catalog,organization,in-app-notification,employee,workflow,form}/**`, `plugins/*/web/**`, `src/backend/**`, `scripts/**`, `docker-compose.yml`, `CONF`/`DES`/`TR`/`READ`/`HANDOFF`.
- **CẤM:** `git commit`/`git push`; CẤM H2/mock DB.

### 1.3. Kiểm chứng bắt buộc `W4-A`
- Viết/bổ sung JUnit integration tests trên PostgreSQL 16 thật (`openerp-postgres-primary`, disposable DB/schema + roles + migrations thật + contract views thật cho `attendance`, `document-template`, `office-webapp`) chứng minh:
  - `SHADOW_READ`: `fallback=0`, `mismatch=0`.
  - `DIRECT`: read + `queryPage` `totalRows` + write `RETURNING` + cross-plugin contract views (`attendance -> employee/org-structure`, `document-template -> employee/form/workflow/org-structure`, từ chối bảng gốc 403 `PLUGIN_DB_PERMISSION_DENIED`) + Tenant A/B isolation + rollback `GATEWAY`.
- Chạy và đạt **100% PASS** cho cả 2 lệnh:
  1. `mvn -f plugins/pom.xml -B -ntp -pl attendance,document-template,office-webapp test`
  2. `mvn -f plugins/pom.xml -B -ntp -pl attendance,document-template,office-webapp -DskipTests package`
- Grep chứng minh `LEGACY_NAMED_QUERY_CALL_SITES=0` trên toàn bộ 9/9 plugin.

---

## 2. Gói W4-B — Plugin-side Backup/Restore/Health Client & E2E 3-Container Harness (`TASK-629`)

### 2.1. Mục tiêu & AC
Triển khai đầy đủ `TASK-629` theo `CONF-S21-001` 1.3 (A3), `DES-ARCH` 0.12 (§6.4, §11.2, §15 `V-ARCH-35`, §16.9 `T21-11`/`T21-08`), `DES-DB` 0.12 (§11 + D-19 TOC filter) và `DES-API` 1.4 (§9–§11):

1. **Plugin-side Health Push Client (`PluginDbHealthReporter`, `AC-S21-11`):**
   - Triển khai trong `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`:
     - Tự kiểm tra sức khỏe DB của chính plugin (`SELECT 1`, latency ms, pool active/idle/max, trạng thái schema/connection) và gửi `POST /api/v1/internal/plugin-db/health-report` (hoặc đúng endpoint Core tại `PluginDbHealthResource`) kèm `PLUGIN_SERVICE` JWT, non-blocking/timeout rõ ràng, không bao giờ lộ credential/secret ra log/payload.
     - Hỗ trợ cấu hình chu kỳ `openerp.plugin.db.health.report-interval-seconds` (mặc định `60`) và bật/tắt an toàn trong test.
2. **Plugin-side Backup Client (`PluginDbBackupClient`, `AC-S21-06`/`14` + D-19):**
   - Triển khai trong `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`:
     - Gọi Core nhận `pbk_*` backup credential ngắn hạn (hoặc dùng credential descriptor từ Core `PluginDbBackupResource`).
     - Chạy `pg_dump --format=custom --schema=<tenant_schema> --no-owner --no-privileges` (hỗ trợ cả `pg_dump` local hoặc runner configurable như `docker exec` trong dev/CI Windows) + **D-19 TOC filter** (`pg_restore --list` lọc bỏ mọi entry `VIEW`/`MATERIALIZED VIEW` khớp `api_*_v`, lưu `toc.filtered.list` và ghi metadata rõ ràng).
     - Tính SHA-256 thực tế của artifact dump, tạo `manifest.json` chuẩn, upload lên **MinIO/S3** (AWS SigV4 path-style hỗ trợ `minio://` & `s3://`, khớp `S3BackupArtifactStorage` của `W3-A`) hoặc **`FILESYSTEM`** fallback.
     - Gọi Core hoàn tất đăng ký backup artifact (`complete`) và kích hoạt verify proof (`VERIFIED` + attestation token).
     - Không bao giờ in `PGPASSWORD`/secret vào command log hay exception.
3. **Plugin-side Restore Client (`PluginDbRestoreClient`, `AC-S21-06`/`14` + M-06/M-08/M-09/S-24):**
   - Triển khai trong `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`:
     - Nhận `prs_*` restore credential ngắn hạn từ Core.
     - Preflight fail-closed: kiểm tra DB đích tồn tại (SQLSTATE `3D000` → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`), schema & `<schema>_owner` đã pre-provisioned, tải artifact từ MinIO/S3 hoặc `FILESYSTEM` và kiểm đối chiếu SHA-256 trước khi restore.
     - Lọc TOC (`pg_restore --list` loại bỏ `api_*_v` tạo `-L toc.filtered.list`, D-19) và chạy:
       - **DRILL:** `pg_restore --no-owner --no-privileges --role=<schema>_owner --schema=<schema> -L <filtered_toc> -j 1` (KHÔNG `--clean`).
       - **PRODUCTION:** sau khi Core drop contract views `api_*_v`, chạy `pg_restore --no-owner --no-privileges --role=<schema>_owner --schema=<schema> --clean --if-exists --single-transaction --exit-on-error -L <filtered_toc> -j 1`, báo kết quả về Core để Core reprovision contract views & re-grant ACL + `DROP ROLE prs_*`.
4. **E2E Harness thật trên Docker containers (`scripts/qa/s21/**` — `T21-11`, `T21-08`, Q13 Backup/Restore/Health):**
   - Viết & chạy thực tế bộ script kiểm chứng E2E trong `scripts/qa/s21/**` (PowerShell hoặc Bash chạy được trực tiếp trên Windows hiện hành):
     - **Harness 1 (Q13 Plugin Backup → MinIO → Verify Proof → Restore Drill & Production Restore với contract view + Health Push):** chạy end-to-end thật trên `openerp-postgres-primary` + `openerp-minio` (cổng `9000`) + Core API thật (chứng minh `api_*_v` không làm gãy restore, object owner `<schema>_owner`, `DROP ROLE prs_*` exit 0, health push cập nhật Core `UP`/stale `UNKNOWN`).
     - **Harness 2 (E2E 3-Service/Container thật `T21-11` & `T21-08`):** dựng và chạy thật 3 tiến trình/container riêng biệt giao tiếp qua HTTP thật (**không mock `PluginRuntimeGatewayService`**) gồm **Core backend** + **`form` plugin** + **`employee` (và/hoặc `catalog`) plugin** nối chung `openerp-postgres-primary`, `openerp-redis`, `openerp-kafka`, cấp thật `PLUGIN_DISPATCH_PUBLIC_KEY_LOCATION`:
       - Chứng minh `T21-11`: `form` (`FORM_ENTITY_WRITE_MODE=OUTBOX`) submit → Core outbox/Kafka → dispatch token `aud=plugin-dispatch` → `employee`/`catalog` ghi thật vào DB target + settlement `APPLIED` + idempotent replay (0 ghi trùng) + M-10 (gọi public/gateway path `internal-entity-write` trả `403 PLUGIN_RUNTIME_PATH_FORBIDDEN`) + M-11 (field ngoài allowlist trả `403`).
       - Chứng minh `T21-08`: chuyển mode sang `PROXY` với `entity-write-proxy-retired=false` → gọi legacy `POST /api/v1/internal/entity-write` ghi thật + idempotent 2 chiều `PROXY <-> OUTBOX` qua inbox; bật `entity-write-proxy-retired=true` → trả `410 ENTITY_WRITE_PROXY_RETIRED`.
     - Dọn sạch các container/process tạm sau khi chạy xong (giữ nguyên 7 infra containers nền).

### 2.2. Write Scope & Dependency `W4-B`
- **Write scope được phép:**
  - `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`
  - `plugins/sdk/src/test/java/com/vn9melody/openerp/plugin/sdk/data/**`
  - `scripts/qa/s21/**`
  - `docker-compose.yml` *(chỉ nếu cần thêm service trong profile `["e2e", "test"]` có `resources.limits.memory`; TUYỆT ĐỐI KHÔNG restart/recreate `openerp-postgres-primary` hoặc `openerp-redis`!)*
  - Item: `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-629_plugin_backup_health_client_and_container_e2e.md` (chuyển sang **`In Review`** khi 100% PASS).
- **LƯU Ý TRÁNH RACE `.m2`:** Trong lúc chạy song song với `W4-A`, `W4-B` chỉ chạy `mvn -f plugins/sdk/pom.xml -B -ntp test` (**KHÔNG** chạy `mvn install` vì `W4-A` đang đọc `plugin-sdk` từ local `.m2`!). PM sẽ chạy `mvn -f plugins/pom.xml -B -ntp -pl sdk -DskipTests install` sau khi cả `W4-A` và `W4-B` bàn giao xong.
- **LƯU Ý PORT `9001`:** `openerp-minio` Console đang chiếm port `9001` (trùng mặc định `quarkus.grpc.server.test-port=9001`). Mọi tiến trình Quarkus backend / `@QuarkusTest` chạy cạnh MinIO cần truyền `-Dquarkus.grpc.server.port=19090` (hoặc `-Dquarkus.grpc.server.test-port=0`) để tránh xung đột port!
- **CẤM sửa:** `plugins/{attendance,document-template,office-webapp,catalog,organization,in-app-notification,employee,workflow,form}/**`, `src/backend/**`, `CONF`/`DES`/`TR`/`READ`/`HANDOFF`.
- **CẤM:** `git commit`/`git push`; CẤM H2/mock DB.

### 2.3. Kiểm chứng bắt buộc `W4-B`
1. `mvn -f plugins/sdk/pom.xml -B -ntp test` → **100% PASS** trên PostgreSQL 16 + MinIO thật (`PluginDbHealthReporter`, `PluginDbBackupClient` D-19 TOC filter + MinIO upload/checksum, `PluginDbRestoreClient` preflight/drill/production restore + contract view + existing 46 SDK tests không regression).
2. Chạy thật E2E harness trong `scripts/qa/s21/**` chứng minh **100% PASS** cho Q13 (backup/MinIO/verify/restore/health) và **T21-11** + **T21-08** + **M-10/M-11** qua HTTP thật giữa Core + `form` + `employee`/`catalog` (lưu log tóm tắt kiểm chứng hoặc báo cáo rõ stdout/exit code/counts, 0 secret leak).

---

## 3. Ràng buộc chung Wave 4
- Môi trường shell: **Windows PowerShell 5.1** (không dùng `&&`/`||`, dùng `;` và kiểm `$LASTEXITCODE`).
- Hai gói `W4-A` và `W4-B` chạy song song, tuyệt đối tuân thủ write scope; `W4-B` không chạy `mvn install` trong lúc song song.
- Không đưa secret/token/PII thật vào code, log, hoặc tài liệu.
- Không tuyên bố `Done`/`QA Pass`; không `git commit`/`git push`.

## 4. Kết quả bàn giao thực tế Wave 4

| Gói | Items | Trạng thái item | Kiểm chứng thực tế | Ghi chú / chuyển tiếp Wave 5 |
| :--- | :--- | :--- | :--- | :--- |
| **W4-A** | `TASK-625` (0.7), `TASK-626` (0.5) — T3 finish 9/9 plugin | **In Review** | `mvn -f plugins/pom.xml -pl attendance,document-template,office-webapp test` **159/159 PASS** (0 fail/error/skip) trên PostgreSQL 16 + Redis thật (attendance 120, office 29, document-template 10; 6 integration dual-mode PASS); package **3/3 BUILD SUCCESS**; `LEGACY_NAMED_QUERY_CALL_SITES=0` trên 9/9 plugin (102 dual-mode call-site; 5 `CatalogGateway.write` là wrapper nội bộ). Log `S21-033_00/01/02`. | 9/9 plugin read+write đã migrate; sẵn sàng `W5-A` rollout 9/9. |
| **W4-B** | `TASK-629` (0.2) — Plugin Backup/Restore/Health Client + E2E | **Blocked** | `mvn -f plugins/sdk/pom.xml test` **58/58 PASS** (BUILD SUCCESS 6m04s; backup/restore MinIO 2/2, health 5/5, dual-mode 8/8, direct 16/16, token selector 5/5 mới); Q13 harness **PASS exit 0** (health UP→stale UNKNOWN; `pbk_*` two-phase; D-19 TOC 0 `api_*_v`; MinIO SHA-256; M-07 VERIFIED; DRILL/PRODUCTION owner `<schema>_owner`, `DROP ROLE prs_*` remaining 0, view reprovision/ACL); T21 3-container **FAIL** — M-10/M-11 Pass, form OUTBOX→Kafka Pass, `T21-11` dừng ở `employee.cross_plugin_inbox.get`: `column t.id does not exist` (Core manifest inject `id`/`created_at`, bảng inbox không có). Secret scan 0 leak. Log `S21-033_10..13`. | Blocker ngoài scope SDK: cần migration inbox `id`/`created_at` (TASK-623) và Core legacy proxy bypass; PM mở hotfix. |
