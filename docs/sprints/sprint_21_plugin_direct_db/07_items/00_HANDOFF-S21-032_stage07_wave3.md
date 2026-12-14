# Work Order Chặng 07 — Wave 3 (Hạ tầng 100% & Tranche T2 Plugin Migration + `TASK-623` Finish)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-032 / Handoff (Work Order) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — Wave 3 hoàn tất 2/2 gói (`W3-A`: 91/91 PASS trên 6 container thật; `W3-B`: 81/81 PASS + 3/3 package PASS, `LEGACY_NAMED_QUERY_CALL_SITES=0`)** / 1.1 / 2026-12-12 |
| Người giao / người nhận | `sdlc-pm` / `sdlc-developer` (2 gói song song không trùng write scope / không tranh chấp `target/`: `W3-A`, `W3-B`) |
| Baseline | Nhánh `feat/sprint-21-plugin-direct-db` + Wave 1 (`HANDOFF-S21-030` 1.1: 4/4 PASS) + Wave 2 (`HANDOFF-S21-031` 1.1: `W2-A` Core 128/128 PASS, `W2-B` T1 `catalog`/`organization`/`in-app-notification` 36/36 + 3/3 package PASS); Docker đang chạy: `openerp-postgres-primary` (`5432`, healthy), `openerp-redis` (`6379`, healthy), `openerp-kafka` (`9092`, up) |
| Input chuẩn | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (A1/A2/A3); [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) **1.0**; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12** (§3.1, §4.3, §6.1, §8, §13.3, §16.7/§16.9/§16.10, §17); [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12** (§5.3, §7.4/§7.7, §10.7, §11.1, §13.1 `S-11`); [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4** (§3.3, §8, §14); [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) **1.6** (`S-36`, `S-39`) |

## 1. Gói W3-A — Hạ tầng & Adapter 100% (`TASK-628`)

### 1.1. Mục tiêu & AC
Hoàn thiện 100% hạ tầng và adapter lưu trữ/bảo mật theo quyết định A3 (`CONF-S21-001` 1.3), `DES-ARCH` 0.12, `DES-DB` 0.12 và 2 mục Low `S-36`/`S-39` từ `REV-S21-001` 1.6:

1. **PgBouncer `session` pooling + `auth_query` (cổng `6432`, `AC-S21-02` + `S-39`):**
   - Cập nhật `docker/pgbouncer/pgbouncer.ini`: chuyển `pool_mode = session`, `server_reset_query = DISCARD ALL`, bật `auth_user = pgbouncer_auth`, `auth_query = SELECT usename, passwd FROM pg_catalog.op_pgbouncer_lookup($1)`, rà soát `ignore_startup_parameters` (không nuốt `application_name` nếu cần audit; chỉ giữ tham số hợp lệ), không dựa `userlist.txt` tĩnh cho role `pdb_*` động (chỉ giữ entry auth cần thiết cho `pgbouncer_auth` hoặc `openerp` nếu PgBouncer cần).
   - **`S-39` (`docker/postgres/init/**`):** bổ sung SQL bootstrap idempotent (tạo role `pgbouncer_auth` least-privilege `LOGIN`, hàm `SECURITY DEFINER` `pg_catalog.op_pgbouncer_lookup(p_user text)` chỉ trả `usename, passwd` từ `pg_authid` cho role hợp lệ `pdb_*`/`pbk_*`/`prs_*`/`openerp*` và chỉ `GRANT EXECUTE` cho `pgbouncer_auth`, `REVOKE ALL` từ `PUBLIC`) vào `docker/postgres/init/**`, **và** áp idempotent lên `openerp-postgres-primary` đang chạy bằng `docker exec` (**TUYỆT ĐỐI KHÔNG restart/recreate `openerp-postgres-primary`** vì `W3-B` đang chạy song song trên DB đó!).
   - Khởi động container `openerp-pgbouncer` (`--profile pgbouncer`, không recreate `postgres-primary`) và chứng minh bằng JUnit integration test thật qua cổng `6432`:
     - Role động `pdb_*` login thật qua PgBouncer cổng `6432` (không cần nằm trong `userlist.txt`).
     - `session_user` / `current_user` / `public.op_plugin_tenant()` trả đúng tenant A vs B; GUC spoof vô hiệu; `CONNECTION LIMIT` hoạt động đúng; sau khi revoke/expire role thì kết nối mới qua `6432` bị từ chối fail-closed.
2. **MinIO / S3 Backup Artifact Storage Adapter (`AC-S21-14` + `S-36`):**
   - Triển khai `S3BackupArtifactStorage` / S3-MinIO adapter trong `src/backend/.../modules/plugin/db/backup/**` (dùng AWS SigV4 HTTP client chuẩn hoặc SDK S3 gọn nhẹ, hỗ trợ `s3://bucket/key` và `minio://bucket/key`, path-style cho MinIO `http://localhost:9000`) tích hợp vào `PluginDbBackupArtifactVerifier` / `PluginDbBackupService` thay cho nhánh trả `_STORAGE_UNAVAILABLE`.
   - Hỗ trợ streaming tính lại SHA-256 thực tế từ object tải về từ MinIO, kiểm kích thước (`size_bytes`), kiểm `ETag`/`version_id` nếu có, fail-closed rõ mã lỗi khi thiếu object (`_UNVERIFIABLE` / `artifact_missing`), sai checksum (`_CHECKSUM_MISMATCH`), hoặc endpoint không sẵn sàng (`_STORAGE_UNAVAILABLE`) — **cấm** trả `VERIFIED` chỉ từ metadata DB.
   - **`S-36`:** giữ nguyên enum `PluginDbStorageProvider.FILESYSTEM` (`FILESYSTEM` fallback mặc định) và property `openerp.plugin.db.restore.drill.database` (cùng `.cleanup-after-complete`) khớp codebase hiện hành; bổ sung config `openerp.plugin.db.backup.s3.*` (endpoint, region, bucket, access-key, secret-key, path-style) với default dev an toàn trong `application.properties`.
   - Khởi động `openerp-minio` (`--profile storage`, cổng `9000`), chạy JUnit integration test thật upload object thật lên MinIO → verify thành công (checksum/size khớp) → tamper object/checksum sai → fail-closed `_CHECKSUM_MISMATCH` → xóa object → fail-closed không cấp attestation token, cùng test `FILESYSTEM` fallback không vỡ.
3. **Vault Secret Store KV v2 (`AC-S21-01`/`05`):**
   - Bổ sung service `vault` (image `hashicorp/vault:1.17` hoặc bản ổn định tương đương, mode `-dev`, profile `["vault", "full"]`, cổng `8200`, `deploy.resources.limits.memory: 256M`, healthcheck rõ ràng) vào `docker-compose.yml` đúng rule **Local Dev tối giản** (không chạy mặc định khi `docker compose up`, chỉ bật qua profile).
   - Kiểm tra & hoàn thiện `VaultSecretStore` / `SecretStoreRouter` (`openerp.plugin.db.secret.provider=VAULT`, KV v2 `/v1/{mount}/data/{path}` & `/v1/{mount}/metadata/{path}`, hỗ trợ fail-closed khi thiếu token/addr hoặc Vault down).
   - Khởi động `openerp-vault` (`--profile vault`), chạy JUnit integration test thật trên container Vault thật chứng minh: store secret → read secret → rotate (version mới) → revoke/delete (metadata/destroy) → đọc lại fail-closed; và khi Vault unreachable/sai token → fail-closed, không lộ secret ra log/exception.
4. **PostgreSQL Read-Replica (`5433`) & `DEDICATED` DB Routing (`AC-S21-10`):**
   - Khởi động `openerp-postgres-replica` (`--profile replica`, cổng `5433`, không recreate `postgres-primary`) và xác nhận streaming replication thật (`SELECT pg_is_in_recovery()` = `true` trên `5433`, `false` trên `5432`). Nếu `replica-entrypoint.sh` hoặc role replication trong `docker/postgres/init/**` cần chỉnh sửa để replication hoạt động trơn tru, cập nhật và áp không làm gián đoạn `postgres-primary`.
   - Kiểm tra & hoàn thiện logic cấp descriptor / routing trong `src/backend/.../modules/plugin/db/credential/**` (cấp đủ `primary` `5432`, `replica` `5433`, `strict_replica`, và chế độ `DEDICATED` DB cho tenant dùng DB riêng biệt theo `tenant_datasources` / `PluginDbConnectionService`).
   - Chạy JUnit integration test thật chứng minh:
     - Ghi qua primary (`5432`) → đọc được trên replica (`5433`) sau đồng bộ;
     - Read-after-write window đi về primary (`5432`, `pg_is_in_recovery() = false`);
     - Replica read đi qua `5433` (`pg_is_in_recovery() = true`);
     - `strict_replica=true` khi replica không khả dụng trả `503 PLUGIN_DB_REPLICA_UNAVAILABLE` (fail-closed), còn `strict_replica=false` fallback primary đúng thiết kế;
     - `DEDICATED` DB isolation: cấp descriptor cho tenant `DEDICATED` trỏ đúng DB riêng (tạo disposable DB trên PG16 thật), role chỉ truy cập được schema/DB riêng, không truy cập được DB/schema tenant khác.

### 1.2. Write Scope & Dependency `W3-A`
- **Write scope được phép:**
  - `docker-compose.yml`
  - `docker/pgbouncer/**`
  - `docker/postgres/init/**` và `docker/postgres/replica-entrypoint.sh` (nếu cần)
  - `src/backend/pom.xml` (chỉ nếu cần thêm dependency — ưu tiên giữ gọn nhẹ, có thể dùng JDK `HttpClient` + AWS SigV4 thuần để tránh phình dependency)
  - `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/{backup,secret,credential,restore}/**`
  - `src/backend/src/main/resources/application.properties`
  - `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/**`
  - Item: `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-628_infra_pgbouncer_minio_vault_replica.md` (chuyển sang `In Review` khi 100% PASS)
- **CẤM sửa:** `plugins/**` (tránh xung đột với `W3-B`), `src/backend/.../modules/eventhub/**`, `src/backend/.../modules/plugin/db/view/**`, `CONF`/`DES`/`TR`/`READ`/`HANDOFF`.
- **CẤM:** restart/recreate `openerp-postgres-primary` hoặc `openerp-redis` trong lúc `W3-B` chạy song song; CẤM `git commit`/`git push`; CẤM H2/mock DB.
- **Test port:** dùng **`-Dquarkus.http.test-port=18093`** khi chạy Maven test ở `src/backend`.

### 1.3. Kiểm chứng bắt buộc `W3-A`
- Chạy `mvn -f src/backend/pom.xml -Dquarkus.http.test-port=18093 -Dtest=... test` phủ toàn bộ 4 trụ cột trên Docker containers thật (`postgres-primary`, `postgres-replica`, `pgbouncer`, `minio`, `vault`, `redis`) + regression các test liên quan `plugin/db/{backup,secret,credential,restore}/**` → **100% PASS**.
- Ghi rõ danh sách container đang chạy, lệnh đã chạy, số test PASS/FAIL, và bằng chứng không lộ secret vào log/code.

---

## 2. Gói W3-B — Migrate Tranche T2 Read + Write (`employee`, `workflow`, `form`) + `TASK-623` Finish (`employee` S-30)

### 2.1. Mục tiêu & AC
Áp dụng đúng pattern đã kiểm chứng thành công ở Wave 2 (`W2-B`: `catalog`, `organization`, `in-app-notification`) để hoàn thành Tranche T2 (`TASK-625`/`TASK-626`) và đóng phần triển khai `TASK-623`:

1. **Migrate 100% Read + Write call-sites của 3 plugin Tranche T2 (`DES-ARCH` 0.12 §17 + `TASK-625`/`TASK-626`):**
   - `employee`: migrate 100% read + write call-sites trong `plugins/employee/src/main/java/**` sang dual-mode facade overload `PluginDataClient.query(queryId, PluginSqlQuery, gatewayParams[, primary])` / `PluginDataClient.write(queryId, PluginSqlQuery, gatewayParams)`.
   - `workflow`: migrate 100% read + write call-sites trong `plugins/workflow/src/main/java/**` sang dual-mode facade overload tương tự.
   - `form`: migrate 100% read + write call-sites trong `plugins/form/src/main/java/**` (gồm cả cross-plugin read tới `catalog` qua contract view `api_catalog_type_v` / `api_catalog_item_v` từ `TASK-627` đã hoàn thành ở Wave 1!).
   - **Quy tắc bắt buộc (như Wave 2 `W2-B`):**
     - Mọi `LIST`/`MERGED_LIST` dùng `PluginSqlQuery.readPage(sql, countSql, args, countArgs)` với `countSql` đồng nhất predicate/tenant để `totalRows` khớp 100% gateway.
     - Mọi `INSERT`/`UPDATE`/`DELETE` đọc `first()`/`rows()` dùng `PluginSqlQuery.writeReturning(...)` với `RETURNING *` (hoặc đúng danh sách cột descriptor); chỉ đọc `affectedRows()` dùng `PluginSqlQuery.write(...)`.
     - **Cross-plugin read trên `form` → `catalog`:** ở chế độ `DIRECT`/`SHADOW_READ`, đọc qua contract view `tenant_<id8>_catalog.api_catalog_type_v` / `api_catalog_item_v` (resolve schema producer đúng quy ước `tenant_<id8>_<plugin>` từ `TenantContext.tenantId()`, chỉ `SELECT` cột allowlist, tôn trọng `TENANT_OR_SYSTEM` `tenant_id IS NULL OR tenant_id = ?` đã có trong view, **cấm** đọc bảng gốc `catalog_types`/`catalog_items`). Tham khảo `PluginDbContractCatalog` / `DES-DB` 0.12 §7.4 nếu cần kiểm tên view & cột chính xác.
     - **Cấm** gọi thẳng `PluginDbClient` bỏ qua facade (trừ atomic multi-statement batch transaction như `CrossPluginEntityWriteService` khi `DIRECT`, vẫn giữ `executeBatch` cho `GATEWAY`/`SHADOW_READ`).
     - **Cấm** nối chuỗi input người dùng vào SQL (100% bind `?` qua `PluginSqlQuery`, identifier cố định/allowlist, `tenant_id` từ `TenantContext`, không dựa GUC `app.tenant_id`).
     - **Cấm** hardcode `size = 100` khi duyệt dữ liệu liên plugin (dùng `pageThrough` nếu cần duyệt hết).
     - Giữ nguyên `queries` trong `plugin.json` để rollback `GATEWAY` đến P4 (không sửa `plugin.json` trừ khi thật sự bắt buộc — ưu tiên không sửa `plugin.json`).
2. **Hoàn tất `S-30` Legacy Endpoint cho `employee` (`TASK-623` finish / `CONF 1.3` A3 / `DES-API` 1.4 §3.3):**
   - Tham khảo trực tiếp triển khai đã PASS của `catalog` ở Wave 2 (`CatalogLegacyEntityWriteResource.java`, `CrossPluginEntityWriteService.applyLegacyProxy`, `PluginServiceToken.verifyServiceToken` / `requireLegacyProxy` trong `plugins/catalog/src/**`).
   - Triển khai `EmployeeLegacyEntityWriteResource` (`POST /api/v1/internal/entity-write`) trong `plugins/employee/src/**`:
     - Bật/tắt qua `openerp.plugin.data.entity-write-proxy-retired` (mặc định `false` trong `plugins/employee/src/main/resources/application.properties`; khi `true` trả HTTP `410 ENTITY_WRITE_PROXY_RETIRED` đúng khuôn mẫu lỗi 4 thành phần).
     - Xác thực chặt: chặn `X-Plugin-Fanout-Token` (403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`), chặn user context `Authorization`/`X-User-Id` (403 `CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN`), verify RS256 `PLUGIN_SERVICE` JWT bằng public key Core (`aud=plugin-data` hoặc `plugin-dispatch`, đối chiếu `tenant_id`/`plugin_key`).
     - Áp dụng cùng M-11 `CROSS_PLUGIN_WRITE_ALLOWLIST` (chặn producer lạ, field lạ, `tenant_id` với 403, không silent-skip).
     - Tái sử dụng `plg_employee_cross_plugin_inbox` `(tenant_id, idempotency_key)` để idempotent 2 chiều `PROXY <-> OUTBOX` (cho `T21-08`), và hỗ trợ `DIRECT` atomic transaction inbox + employee qua `PluginDbClient.transaction` (rollback cả 2 khi unique/validation/FK lỗi, giữ `executeBatch` khi `GATEWAY`/`SHADOW_READ`).
3. **Kiểm tra 0 legacy named-query call-sites:**
   - Grep xác nhận **0 legacy `PluginDataClient.query(queryId, params)` / `write(queryId, params)` call-sites** trong `plugins/{employee,workflow,form}/src/main/java/**` (ngoại trừ chỗ test chủ đích kiểm `410`).

### 2.2. Write Scope & Dependency `W3-B`
- **Write scope được phép:**
  - `plugins/employee/src/**`
  - `plugins/workflow/src/**`
  - `plugins/form/src/**` *(CHỈ Java backend — **CẤM sửa `plugins/form/web/**`**!)*
  - Cập nhật tiến độ T2 vào `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-625_direct_read_named_query_gap.md` (giữ `In Progress` vì còn T3 ở Wave 4), `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-626_direct_write_call_site_migration.md` (giữ `In Progress` vì còn T3 ở Wave 4), và cập nhật hoàn tất `employee` S-30 vào `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-623_target_plugin_entity_write_applier.md` (giữ `In Review`, chuyển sang sẵn sàng E2E `T21-11` ở `TASK-629` + QA).
- **CẤM sửa:** `plugins/form/web/**`, `plugins/sdk/**`, `plugins/catalog/**`, `plugins/organization/**`, `plugins/in-app-notification/**`, `src/backend/**`, `docker/**`, `docker-compose.yml`, `CONF`/`DES`/`TR`/`READ`/`HANDOFF`.
- **CẤM:** `git commit`/`git push`; CẤM H2/mock DB cho integration tests.

### 2.3. Kiểm chứng bắt buộc `W3-B`
- Viết/bổ sung JUnit integration tests trên PostgreSQL 16 thật (`openerp-postgres-primary`, disposable schema/DB riêng cho mỗi plugin áp migration thật, không H2/mock) chứng minh cho cả 3 plugin `employee`, `workflow`, `form`:
  - `SHADOW_READ`: `fallback=0`, `mismatch=0`.
  - `DIRECT`: read + `queryPage` (`totalRows` khớp gateway) + write `RETURNING` + cross-plugin read qua contract view (`form -> catalog`) + tenant A/B isolation + rollback `GATEWAY`.
  - `employee` S-30: `entity-write-proxy-retired=false` ghi thành công + idempotent 2 chiều `PROXY <-> OUTBOX` qua `plg_employee_cross_plugin_inbox` + `DIRECT` atomic rollback; `entity-write-proxy-retired=true` trả `410 ENTITY_WRITE_PROXY_RETIRED`; fanout/user context/M-11 field ngoài allowlist/sai chữ ký đều 401/403.
- Chạy 2 lệnh sau và phải **100% PASS**:
  1. `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form test`
  2. `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form -DskipTests package`
- Grep chứng minh `LEGACY_NAMED_QUERY_CALL_SITES=0` trên `plugins/{employee,workflow,form}/src/main/java/**`.

---

## 3. Ràng buộc chung Wave 3
- Môi trường shell: **Windows PowerShell 5.1** (không dùng `&&`/`||`, dùng `;` và kiểm `$LASTEXITCODE`).
- Hai gói `W3-A` và `W3-B` chạy song song, tuyệt đối tuân thủ write scope để không đè file và không tranh chấp `target/`.
- Không đưa secret/token/PII thật vào code, log, hoặc tài liệu.
- Không tuyên bố `Done`/`QA Pass`; không `git commit`/`git push`.

## 4. Kết quả bàn giao thực tế Wave 3 (2026-12-12)

| Gói | Items | Trạng thái item | Kiểm chứng thực tế | Ghi chú / chuyển tiếp Wave 4 |
| :--- | :--- | :--- | :--- | :--- |
| **W3-A** | `TASK-628` (Hạ tầng & Adapter 100%: PgBouncer `session`+`auth_query`+`S-39`, MinIO S3+`S-36`, Vault KV v2, `postgres-replica` `5433`+`DEDICATED`) | `TASK-628` `In Review` (v0.3) | `mvn -f src/backend/pom.xml -B -ntp -Dquarkus.http.test-port=18093 -Dquarkus.grpc.server.test-port=0 -Dtest=com.vn9melody.openerp.modules.plugin.db.**.*Test test`: **91/91 PASS** (20 lớp: PgBouncer 4/4, MinIO 3/3, Vault 3/3, Replica+DEDICATED 3/3, regression 78/78) trên 6 container Docker thật (`postgres-primary`, `postgres-replica`, `pgbouncer`, `minio`, `vault`, `redis`); `SECRET_LEAK_MATCHES=0` | `postgres-primary`/`redis` không bị restart; **lưu ý Wave 4/QA:** MinIO Console dùng cổng `9001` trùng mặc định `quarkus.grpc.server.test-port`, khi chạy `@QuarkusTest` cùng MinIO cần truyền `-Dquarkus.grpc.server.test-port=0` |
| **W3-B** | `TASK-625`/`626` (Tranche T2: `employee`, `workflow`, `form`), `TASK-623` (`employee` S-30 finish) | `TASK-625` `In Progress` (v0.6); `TASK-626` `In Progress` (v0.4); `TASK-623` `In Review` (v0.9) | `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form test`: **81/81 PASS** trên PG16 thật (`employee` 48/48, `form` 25/25, `workflow` 8/8); `package`: **3/3 PASS**; `LEGACY_NAMED_QUERY_CALL_SITES=0` | 6/9 plugin đã migrate (T1+T2); `employee`+`catalog` S-30 hoàn tất 100% (chỉ còn E2E 3-container `T21-11` ở `TASK-629` & QA); pattern cross-plugin contract view (`form -> catalog`) sẵn sàng tái sử dụng cho T3 Wave 4 |
