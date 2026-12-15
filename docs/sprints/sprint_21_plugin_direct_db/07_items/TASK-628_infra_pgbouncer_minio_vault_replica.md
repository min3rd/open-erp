# TASK-628 — Hạ tầng & Adapter 100%: PgBouncer, MinIO, Vault, Read-Replica

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-628 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — hạ tầng PgBouncer session/auth_query, MinIO, Vault, replica 5433/DEDICATED; AC-S21-09/11 Pass (W3-A 91/91) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + `sdlc-qa` |
| Cập nhật / input version | 2026-12-12 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (A3); [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [TASK-597](TASK-597_secret_store_encrypted_secret.md); [TASK-599](TASK-599_sdk_direct_pool_quota_replica.md); [TASK-608](TASK-608_backup_restore_health_contract_drill.md); [TASK-616](TASK-616_backup_proof_gate_verifier_job.md) |
| depends_on / blocks / parent | TASK-597, TASK-599, TASK-608, TASK-616 / TASK-629, TASK-618, AC-S21-02/05/10/14 / FEAT-71 |
| Write scope | `docker-compose.yml`, `docker/pgbouncer/**`, `docker/postgres/init/**` (`S-39`: `pgbouncer_auth` / `op_pgbouncer_lookup`), `src/backend/.../modules/plugin/db/backup/**` (MinIO/S3 adapter; `S-36` giữ enum `PluginDbStorageProvider.FILESYSTEM` trong code), `src/backend/.../modules/plugin/db/secret/**` (Vault config/test), `src/backend/.../modules/plugin/db/credential/**` & `restore/**` (PgBouncer/DEDICATED/replica routing; `S-36` giữ property `openerp.plugin.db.restore.drill.database`), `plugins/sdk/src/main/java/.../data/**` (nếu cần TLS/replica), test PostgreSQL/PgBouncer/MinIO/Vault/Replica thật; không sửa TR/CONF/design |

## 1. Mục tiêu

Hoàn thiện 100% profile hạ tầng & adapter lưu trữ/bảo mật theo quyết định A3 (`CONF-S21-001` 1.3):
1. **PgBouncer (`AC-S21-02`):** cấu hình `docker/pgbouncer/pgbouncer.ini` chuyển mode phục vụ plugin direct DB sang `pool_mode = session` + `auth_query` (hỗ trợ `pdb_*` động, không dùng `userlist.txt` tĩnh chỉ có `openerp`), kiểm chứng `session_user`, `op_plugin_tenant()`, `CONNECTION LIMIT` qua port `6432`.
2. **MinIO / S3 Backup Storage (`AC-S21-14`):** triển khai S3/MinIO adapter cho `PluginDbBackupArtifactVerifier` (thay nhánh `_STORAGE_UNAVAILABLE`), verify thật checksum/size/manifest trên `openerp-minio` (`localhost:9000`).
3. **Vault Secret Store (`AC-S21-01`/`05`):** bổ sung service/profile `vault` dev vào `docker-compose.yml` (hoặc script/config chuẩn), chạy test E2E `VaultSecretStore` (`openerp.plugin.db.secret.provider=VAULT`) issue/rotate/revoke thật (cùng fail-closed khi down/thiếu token).
4. **PostgreSQL Read-Replica & DEDICATED (`AC-S21-10`):** bật `openerp-postgres-replica` (port `5433`), kiểm chứng routing primary write / replica read / read-after-write / replica fallback / strict-replica và descriptor `DEDICATED` DB.

## 2. Điều kiện hoàn thành

- Mọi test chạy trên container thật (`postgres-primary`, `postgres-replica`, `pgbouncer`, `minio`, `vault`, `redis`), không H2/mock.
- QA chạy và ghi vào `TR-S21-001` canonical; không tự đánh Done từ build PASS.

## 3. Triển khai thực tế & Bằng chứng kiểm chứng (`W3-A`, 2026-12-12)

### 3.1. Tóm tắt thay đổi theo 4 trụ cột
1. **PgBouncer `session` pooling + `auth_query` (cổng `6432`, `AC-S21-02`, `S-11`, `S-39`):**
   - Cập nhật `docker/pgbouncer/pgbouncer.ini`: `pool_mode = session`, `server_reset_query = DISCARD ALL`, `min_pool_size = 0`, `auth_type = scram-sha-256`, `auth_user = pgbouncer_auth`, `auth_query = SELECT usename, passwd FROM pg_catalog.op_pgbouncer_lookup($1)`, bỏ `application_name` khỏi `ignore_startup_parameters` (chỉ giữ `extra_float_digits`).
   - Cập nhật `docker/pgbouncer/userlist.txt`: chỉ giữ entry cho `pgbouncer_auth` (không có role tĩnh `pdb_*`).
   - Tạo `docker/postgres/init/06-pgbouncer-auth.sql` + `docker/postgres/init/07-pgbouncer-auth-all-dbs.sh` và cập nhật `docker/postgres/init/04-create-plugin-db-roles.sql` (`S-39`): tạo role least-privilege `pgbouncer_auth` (`LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`), hàm `SECURITY DEFINER` `pg_catalog.op_pgbouncer_lookup(text)` chỉ trả `(usename, passwd)` cho role active/chưa hết hạn thuộc allowlist (`pdb_<hex8>_<hex8>_g<digits8>`, `pbk_*`/`prs_*`, `openerp*`), `REVOKE ALL` từ `PUBLIC`, chỉ `GRANT EXECUTE` cho `pgbouncer_auth`. Đã áp idempotent trực tiếp lên `openerp-postgres-primary` (`openerp_dev`, `openerp_test`, `openerp_read`, `openerp_tenant_dedicated`, `s21_dev_g`, `template1`) **không restart/recreate** `openerp-postgres-primary`.
   - Bổ sung routing cấu hình `openerp.plugin.db.pgbouncer.{enabled,host,port}` trong `PluginDbCredentialService` và `application.properties`.
2. **MinIO / S3 Backup Artifact Storage Adapter (`AC-S21-14`, `S-36`):**
   - Tạo `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/backup/S3BackupArtifactStorage.java`: dùng JDK `HttpClient` + AWS SigV4 thuần (không thêm dependency Maven), hỗ trợ `s3://` và `minio://`, path-style cho MinIO `http://localhost:9000`, HEAD + streaming tính lại SHA-256 thực tế, kiểm `size_bytes`, `ETag`/`version_id`, kiểm `manifest.json`, fail-closed `_PROOF_CHECKSUM_MISMATCH` (422) khi sai checksum, `_VERIFY_FAILED` (`ARTIFACT_MISSING`, 422) khi thiếu object, `_STORAGE_UNAVAILABLE` (503) khi MinIO down/chưa cấu hình.
   - Tích hợp `S3BackupArtifactStorage` vào `FilesystemPluginDbBackupArtifactVerifier` và cập nhật `PluginDbControlSupport.backupLocation(...)` cho `MINIO`/`S3`.
   - Tuân thủ `S-36`: giữ nguyên enum `PluginDbStorageProvider.FILESYSTEM` và property `openerp.plugin.db.restore.drill.database` (+ `.cleanup-after-complete`). Bổ sung `openerp.plugin.db.backup.s3.*` vào `application.properties` (production fail-closed khi chưa cấu hình; `%dev` mặc định trỏ MinIO local).
3. **Vault Secret Store KV v2 (`AC-S21-01`/`05`):**
   - Bổ sung service `vault` (`hashicorp/vault:1.17`, `-dev`, `profiles: ["vault", "full"]`, `deploy.resources.limits.memory: 256M`, port `8200`, healthcheck `vault status`) vào `docker-compose.yml` đúng rule Local Dev tối giản.
   - Siết chặt `VaultSecretStore.java`: validate `secretRef` chống path traversal, defense-in-depth `tenant_id` check khi đọc, thêm `currentVersion(secretRef)` kiểm version KV v2 tăng khi rotate, fail-closed `503 PLUGIN_DB_SECRET_UNAVAILABLE` không lộ token/secret ra exception/log.
4. **PostgreSQL Read-Replica (`5433`) & `DEDICATED` DB Routing (`AC-S21-10`):**
   - Khởi động `openerp-postgres-replica` (`--profile replica`, cổng `5433`, không recreate `postgres-primary`) và xác nhận streaming replication thật (`primary_in_recovery=false`, `replica_in_recovery=true`). Bổ sung `start_period: 120s` cho healthcheck `postgres-replica` trong `docker-compose.yml`.
   - Hoàn thiện `PluginDbCredentialService`: đọc `public.tenant_database_registry` định tuyến `DEDICATED`/`ACTIVE` sang DB riêng (không gán shared replica; `PROVISIONING`/`DISABLED`/lỗi fail-closed `503`), kiểm preflight schema trên DB riêng; với `SHARED` + `read_replica_enabled=true`, cấp `replica` `5433` hoặc fail-closed `503 PLUGIN_DB_REPLICA_UNAVAILABLE` khi `strict_replica=true` và replica không khả dụng, hoặc fallback primary khi `strict_replica=false`.
   - Bổ sung `PluginDbReadWriteRouter` hỗ trợ read/write split, cửa sổ read-after-write đi primary, đọc ngoài cửa sổ đi replica (`5433`), `strict_replica=true` trả `503 PLUGIN_DB_REPLICA_UNAVAILABLE`, `strict_replica=false` fallback primary.

### 3.2. Danh sách file đã tạo/sửa
- Tạo mới:
  - `docker/postgres/init/06-pgbouncer-auth.sql`
  - `docker/postgres/init/07-pgbouncer-auth-all-dbs.sh`
  - `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/backup/S3BackupArtifactStorage.java`
  - `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/credential/PluginDbReadWriteRouter.java`
  - `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/credential/PluginDbPgBouncerIntegrationTest.java`
  - `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/backup/PluginDbMinioBackupIntegrationTest.java`
  - `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/secret/PluginDbVaultSecretStoreIntegrationTest.java`
  - `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/credential/PluginDbReplicaAndDedicatedRoutingIntegrationTest.java`
- Chỉnh sửa:
  - `docker-compose.yml`
  - `docker/pgbouncer/pgbouncer.ini`
  - `docker/pgbouncer/userlist.txt`
  - `docker/postgres/init/04-create-plugin-db-roles.sql`
  - `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/backup/FilesystemPluginDbBackupArtifactVerifier.java`
  - `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/backup/PluginDbControlSupport.java`
  - `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/secret/VaultSecretStore.java`
  - `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/credential/PluginDbCredentialService.java`
  - `src/backend/src/main/resources/application.properties`

### 3.3. Kiểm chứng thực tế (Container thật, không H2/mock)
- **Containers đang chạy:** `openerp-postgres-primary` (`5432`, healthy, không restart), `openerp-postgres-replica` (`5433`, healthy, `pg_is_in_recovery()=true`), `openerp-pgbouncer` (`6432`, healthy), `openerp-minio` (`9000`/`9001`, up), `openerp-vault` (`8200`, healthy), `openerp-redis` (`6379`, healthy, không restart), `openerp-kafka` (`9092`, up).
- **Lệnh kiểm chứng:**
  ```powershell
  mvn -f src/backend/pom.xml -B -ntp "-Dquarkus.http.test-port=18093" "-Dquarkus.grpc.server.test-port=0" "-Dtest=com.vn9melody.openerp.modules.plugin.db.**.*Test" test
  ```
- **Kết quả:** **91/91 PASS, 0 Failures, 0 Errors, 0 Skipped** (20 test classes, gồm 4 bộ integration tests mới: `PluginDbPgBouncerIntegrationTest` 4/4, `PluginDbMinioBackupIntegrationTest` 3/3, `PluginDbVaultSecretStoreIntegrationTest` 3/3, `PluginDbReplicaAndDedicatedRoutingIntegrationTest` 3/3 + 78 regression tests `plugin/db/**`).
- **Secret leak scan:** `SECRET_LEAK_MATCHES=0` trên toàn bộ log chạy test.
- **Lưu ý cho Wave 4 / QA:**
  1. MinIO Console chiếm cổng `9001` (trùng mặc định gRPC test port của Quarkus); khi chạy `@QuarkusTest` song song với MinIO cần truyền `"-Dquarkus.grpc.server.test-port=0"`.
  2. `PluginDbPgBouncerIntegrationTest`, `PluginDbMinioBackupIntegrationTest`, `PluginDbVaultSecretStoreIntegrationTest`, `PluginDbReplicaAndDedicatedRoutingIntegrationTest` kiểm chứng trên container thật (`Assumptions` nếu container tắt); QA cần bật đủ profile `--profile pgbouncer --profile storage --profile vault --profile replica` trước khi chạy nghiệm thu `TR-S21-001`.
  3. Chưa đánh `Done`/`QA Pass`; chờ QA thực thi kiểm chứng độc lập và ghi vào `TR-S21-001`.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-12 | PM tạo item cho phạm vi A3 100% (`PgBouncer`, `MinIO`, `Vault`, `Read-Replica`/`DEDICATED`) | CONF-S21-001 1.3; HANDOFF-S21-028; TR-S21-001 1.4 §8 |
| 0.2 | 2026-12-12 | `REV-S21-001` 1.6 **PASS**; Design ready **READY**; PM bổ sung `S-39` (`docker/postgres/init/**` vào write scope) và lưu ý `S-36` giữ nguyên `PluginDbStorageProvider.FILESYSTEM` + `openerp.plugin.db.restore.drill.database` theo codebase | REV-S21-001 1.6 |
| 0.3 | 2026-12-12 | Developer hoàn tất triển khai `W3-A` (4/4 trụ cột PgBouncer `6432` + `S-39`, MinIO/S3 + `S-36`, Vault KV v2 `8200`, Read-Replica `5433` + `DEDICATED`), chạy `91/91 PASS` trên container thật, chuyển trạng thái `In Review` | HANDOFF-S21-032 1.0 §1 |
