# Hướng Dẫn Triển Khai Plugin Manager (Sprint 03)

> Phạm vi: hạ tầng và cấu hình cần thiết để vận hành Plugin Manager ở Local, Docker và Kubernetes.
> Liên quan: [DES-03-DB](../sprints/sprint_03_plugin_manager/06_designs/database/PLUGIN_MANAGER_DATABASE_SCHEMA.md), [DES-03-API](../sprints/sprint_03_plugin_manager/06_designs/api/PLUGIN_MANAGER_API_SPEC.md).
>
> **Sprint 21 (In Review):** plugin direct DB dùng hạ tầng/role/runbook riêng. Guide này giữ mô hình zero-DB/Gateway cho Sprint 03–20 và dual-mode; khi triển khai direct DB, đọc [plugin_db_direct_access_deployment_guide.md](plugin_db_direct_access_deployment_guide.md) trước. UI Sprint 21 là N/A có lý do (không có màn hình connection/backup/restore).

> **Sprint 06:** plugin UI dùng Web Component/Module Federation, không còn iframe. Entry `/plugins-runtime/<key>/main.js` được proxy qua `/api/v1/plugins/runtime/<key>/...`; Core mount custom element theo `ui_manifest.screens/contributions`. Khi nâng version catalog phải build image mới (dev: `open-erp/catalog:1.0.9`) và cập nhật `plugin_versions.distribution.image_ref` trước khi upgrade tenant.

## 1. Cấu Hình Backend (`application.properties`)

```properties
# Deployer runtime: docker (local) | kubernetes (staging/prod) | noop (test)
openerp.plugin.deployer.runtime=docker
openerp.plugin.deployer.binary=docker
openerp.plugin.deployer.kubectl-binary=kubectl
openerp.plugin.deployer.namespace=openerp-plugins
openerp.plugin.deployer.timeout-seconds=90
openerp.plugin.runtime-network=openerp-net
openerp.plugin.resources.default-memory-mb=512
openerp.plugin.resources.default-cpus=0.5

# Runtime gateway (proxy tenant → container)
openerp.plugin.gateway.timeout-seconds=30
openerp.plugin.gateway.session-token-minutes=5

# Image builder: docker | kaniko | noop
openerp.plugin.image-builder=docker
openerp.plugin.internal-registry=${DOCKER_REGISTRY:openerp-registry.local}
openerp.plugin.builder.push=true
openerp.plugin.builder.timeout-seconds=600
openerp.plugin.builder.namespace=openerp-plugins
openerp.plugin.builder.base-image=eclipse-temurin:21-jre
openerp.plugin.builder.kaniko-context-dir=/workspace/plugin-contexts
openerp.plugin.max-artifact-size-mb=512

# Credentials registry (AES-GCM) — BẮT BUỘC override ở staging/production
openerp.plugin.credentials.master-key=${OPENERP_PLUGIN_MASTER_KEY}

# Lưu trữ artifact: local | minio
openerp.storage.provider=minio
openerp.storage.minio.endpoint=${MINIO_ENDPOINT:http://minio:9000}
openerp.storage.minio.access-key=${MINIO_ACCESS_KEY}
openerp.storage.minio.secret-key=${MINIO_SECRET_KEY}
openerp.storage.minio.bucket=plugin-artifacts
openerp.storage.minio.region=us-east-1

# Snapshot an toàn dữ liệu
openerp.plugin.snapshot.pg-dump-binary=pg_dump
openerp.plugin.snapshot.psql-binary=psql
openerp.plugin.snapshot.timeout-seconds=300
```

**Bắt buộc**:
- `openerp.plugin.credentials.master-key`: khóa AES-256 (Base64, 32 byte). Sinh bằng `openssl rand -base64 32`; lưu trong Secret của K8s/Vault; **không commit**.
- `openerp.core.version`: phiên bản Core dùng để kiểm tra `core_version_compatibility` khi cài plugin.

## 2. MinIO (Lưu Trữ Chính)

1. Khởi chạy profile storage ở local: `make infra-storage` (docker compose profile `storage`).
2. Tạo bucket `plugin-artifacts` (bắt buộc) và khuyến nghị bật **versioning** + **SSE-S3**.
3. Cấp credential riêng cho backend (chỉ `s3:GetObject/PutObject/ListBucket` trên bucket này).
4. Kiểm tra: `mc admin info local` hoặc `curl -s http://minio:9000/minio/health/live`.

Bucket khác (khung): `plugin-snapshots` (snapshot DB), `tenant-files` (dùng chung sau này).

## 3. Deployer Docker (Local)

- Plugin chạy **một container cho mỗi (plugin, version, scope)** — nhiều tenant cùng version dùng chung container, cùng network `openerp-net` với backend; system scope có hậu tố `-system`. Tên `openerp-plugin-<key>-<version>` (dấu chấm trong version đổi thành `-`, ví dụ `1-0-0`).
- Yêu cầu: Docker daemon sẵn sàng; user chạy backend có quyền `docker run/rm/inspect`.
- Kiểm tra nhanh: `docker ps --filter label=app=open-erp-plugin`.
- Deploy idempotent: container đang chạy → tái sử dụng. **Disable tenant không dừng container**. Uninstall/upgrade chỉ `docker rm -f` khi không còn tenant **cùng scope** dùng version (ref-count); system và tenant tách container.
- Sau khi container healthy, core gọi `POST /internal/tenant/bootstrap` với `X-Tenant-Id` + service token ngắn hạn để seed dữ liệu tenant (types/grants/admin units). Lỗi bootstrap được log, không làm fail thao tác đã commit.

## 4. Deployer Kubernetes (Staging/Production)

- Backend gọi `kubectl apply/delete/get` (không dùng SDK) → cần ServiceAccount gắn với backend:
  - `create/delete/get/list` trên `deployments`, `services`, `jobs` trong namespace plugin (ví dụ `openerp-plugins`).
  - Khuyến nghị thêm NetworkPolicy: plugin chỉ egress tới PostgreSQL/Redis nội bộ, cấm Internet.
- Manifest được sinh tự động: Deployment + Service theo `(plugin, version, scope)` (labels `plugin_key`, `plugin_version`, `plugin_scope`), probes `/q/health/ready` + `/q/health/live`, resource limits. `kubectl apply` idempotent; system scope dùng tên `-system`.
- Kaniko (build image từ bundle): Job dùng `--context=tar:///workspace/contexts/<key>-<version>.tar.gz`; thư mục `openerp.plugin.builder.kaniko-context-dir` phải là volume chia sẻ giữa backend và cluster (hostPath/PVC). Với môi trường nhiều node, dùng PVC RWX.
- Readiness: `readyReplicas >= 1`; fail → saga trả `PLUGIN_SERVICE_UNHEALTHY` và bù trừ.

## 5. Registry Allowlist & Credentials

- Allowlist host registry qua cấu hình `openerp.plugin.registry-allowed-hosts` (CSV, rỗng = cho phép host công khai phổ biến); host ngoài allowlist → `PLUGIN_REGISTRY_NOT_ALLOWED`.
- Local dev với registry nội bộ: compose đặt `OPENERP_PLUGIN_REGISTRY_ALLOWED_HOSTS=openerp-registry.local` và `OPENERP_PLUGIN_OCI_RESOLVE_DIGEST=false` (bỏ kiểm tra reachability/digest của registry local). Không dùng hai giá trị này cho staging/production.
- Credential (Docker Hub/Registry riêng) quản lý tại `/platform/plugin-credentials` (platform) hoặc `/settings/plugin-credentials` (tenant). Secret mã hóa AES-GCM, không bao giờ trả về API.
- Đổi `master-key` sẽ làm credential cũ không giải mã được → phải nhập lại.

## 6. Snapshot & Retention

- Upgrade `migration_policy=BREAKING` **bắt buộc** snapshot (`PLUGIN_SNAPSHOT_REQUIRED`); rollback cần preflight 4 điều kiện (tồn tại, digest, hạn, restoreable).
- Snapshot lưu MinIO `plugin-snapshots/{tenant}/{plugin}/{operation_id}/{version}/{timestamp}.dump`.
- Retention mặc định 30 ngày (`openerp.plugin.snapshot-retention-days`); dọn định kỳ bằng cron job ngoài backend.

## 7. Kiểm Tra Sau Triển Khai

```bash
# 1. Schema plugin đã migrate
docker exec -i openerp-postgres-primary psql -U openerp -d openerp_dev -c "\dt plugin_*"

# 2. API catalog (SUPER_ADMIN)
curl -H "Authorization: Bearer $TOKEN" "https://openerp.9ms.io.vn/api/v1/platform/plugins?page=0&size=5"

# 3. UI manifest của tenant
curl -H "Authorization: Bearer $TENANT_TOKEN" "https://openerp.9ms.io.vn/api/v1/plugins/ui-manifest"

# 4. Container plugin đang chạy
docker ps --filter label=app=open-erp-plugin
```

## 8. Xử Lý Sự Cố Thường Gặp

| Triệu chứng | Nguyên nhân thường gặp | Cách xử lý |
| :--- | :--- | :--- |
| `PLUGIN_DEPLOY_FAILED` | Docker/kubectl không có trong PATH, hết tài nguyên | Kiểm tra binary, quota CPU/RAM, log deployer |
| `PLUGIN_SERVICE_UNHEALTHY` | Container không lên, thiếu env gateway/mTLS | `docker logs <name>` / `kubectl logs`; kiểm tra token, cert và URL gateway |
| `PLUGIN_RUNTIME_UNAVAILABLE` (gateway) | Ledger không ACTIVE hoặc runtime `noop` | Kiểm tra trạng thái cài trong `/settings/plugins` |
| `PLUGIN_ARTIFACT_NOT_OWNED` | Artifact thuộc tenant khác | Upload lại bundle ở tenant hiện tại |
| `PLUGIN_REGISTRY_AUTH_FAILED` | Credential sai/hết hạn | Cập nhật credential và bấm "Kiểm tra kết nối" |

## 9. Plugin Data Gateway: Zero-DB & mTLS (legacy/dual-mode)

Plugin zero-DB không có datasource/Flyway/EntityManager. Core sở hữu schema và thực thi mọi truy vấn qua gRPC `:9090`. Sprint 21 chuyển dần plugin sang direct DB; Gateway/gRPC/Proxy được giữ trong giai đoạn dual-mode và sẽ retire theo ADR-S21-003 khi không còn consumer. Với tenant/plugin bật `DIRECT`, data plane đi thẳng tới PostgreSQL theo [plugin_db_direct_access_deployment_guide.md](plugin_db_direct_access_deployment_guide.md), không qua gateway.

**Core (backend)**

```properties
quarkus.grpc.server.ssl.certificate=/deploy/certs/server.crt
quarkus.grpc.server.ssl.key=/deploy/certs/server.key
quarkus.grpc.server.ssl.trust-store=/deploy/certs/truststore.jks
quarkus.grpc.server.ssl.trust-store-password=${PLUGIN_GATEWAY_TRUSTSTORE_PASSWORD}
quarkus.grpc.server.ssl.client-auth=REQUIRED
openerp.plugin.migrations.dir=/deploy/plugin-migrations
```

- Dev: `docker compose --profile dev up plugin-certs` sinh CA/server/client cert vào `docker/certs` (gitignored) bằng `docker/certs/generate.sh`; backend + catalog mount thư mục này.
- Prod: tạo Secret `plugin-gateway-tls` (server.crt/server.key/truststore.jks/truststore-password) cho backend và Secret `plugin-gateway-client` (ca.crt, tenant-client.*, system-client.*) cho plugin deployment; deployer tự mount secret này vào `/deploy/certs`.
- Chứng chỉ client có CN `tenant` hoặc `system`; core đối chiếu CN với scope trong service token (`PLUGIN_DATA_MTLS_IDENTITY_MISMATCH` nếu lệch) nên system và tenant dùng chung server nhưng tách identity.

**Plugin**

- Env do core inject: `PLUGIN_DATA_GATEWAY_URL=https://...`, `PLUGIN_DATA_TLS_CA/CERT/KEY`, `PLUGIN_SCOPE`; **không** inject `TENANT_ID`/`PLUGIN_SERVICE_TOKEN` cố định. Service token được gateway mint theo từng request và gửi qua header `X-Plugin-Service-Token`; system scope dùng token `SYSTEM` + cert `system-client`.
- Schema do core tạo + migrate lúc khởi động/install từ `plugins/catalog/migrations` hoặc artifact bundle; plugin chỉ khai báo `migrations` (file + SHA-256) trong `plugin.json`.

## 10. Sprint 21 — Plugin DB Direct Access (In Review)

Tóm tắt hạ tầng cần bổ sung khi bật direct DB; chi tiết lệnh/kiểm chứng nằm trong [plugin_db_direct_access_deployment_guide.md](plugin_db_direct_access_deployment_guide.md).

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Thứ tự bootstrap | PostgreSQL 16 → role nền → PgBouncer → MinIO → Vault → replica/DEDICATED → Prometheus/alert; chi tiết tại [deployment guide mục 1.1](plugin_db_direct_access_deployment_guide.md) |
| Role bootstrap | DBA chạy `docker/postgres/init/04-create-plugin-db-roles.sql` (hoặc nội dung tương đương) trước migration Core: `openerp_meta`, `openerp_migrator`, `openerp_control`, `openerp_provisioner` (login duy nhất), `openerp_verifier`; membership PG16 `INHERIT FALSE, SET TRUE` |
| GUC SUSET | DBA/superuser set `log_statement='all'` (pdb/pbk/prs), `log_parameter_max_length=0`, `log_min_duration_statement=-1`; `openerp_provisioner` dùng `log_statement='ddl'`, `search_path=pg_catalog`. Core/`openerp_control` không set SUSET |
| Database ACL | `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC`; grant `CONNECT` tường minh cho mọi login role cần DB (`openerp_app`, job, platform, provisioner, `pdb_*`/`pbk_*`/`prs_*`) |
| PgBouncer | `pool_mode=session` + `auth_query` (`op_pgbouncer_lookup`) cổng **6432**; `docker/pgbouncer/pgbouncer.ini` + `06-pgbouncer-auth.sql`; Core `openerp.plugin.db.pgbouncer.enabled/host/port`. Transaction pooling **không hỗ trợ** |
| Direct endpoint | Descriptor trỏ PostgreSQL trực tiếp (hoặc PgBouncer session); TLS production `verify-full` nếu có CA |
| Replica/DEDICATED | `postgres-replica` cổng **5433**; Core `openerp.plugin.db.replica.port/sslmode/connect-timeout-ms`; `CONTROLLED` routing + read-after-write; DEDICATED dùng DB/replica riêng, không dùng replica shared |
| Secret store | `openerp.plugin.db.secret.provider=VAULT` (KV v2, cổng **8200**, mount `secret`) hoặc `ENCRYPTED_DATABASE`; thiếu cấu hình/token → fail-closed |
| Backup storage | MinIO/S3 bucket **`openerp-plugin-backups`** (versioning/immutable) hoặc `FILESYSTEM`; credential create-only scoped prefix |
| Core config | `openerp.plugin.db.direct-enabled` (kill switch), `control-url`, credential TTL/rotation/grace, pool/timeout, backup/health/proof keys tại [DES-ARCH-S21-001 mục 13.3](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) |
| SDK config | `plugin.data.mode`, `plugin.data.direct-enabled`, `plugin.db.control-url`; không username/password/token tĩnh |
| Mig/outbox | `openerp.cross-plugin-write.ack-timeout-seconds=1800` (M-12 B) > retry/DLQ; startup fail-closed |
| Backup/restore | Plugin chạy `pg_dump`/`pg_restore` bằng `pbk_*`/`prs_*`; D-19 TOC filter `api_*_v`; drill không `--clean`; production `--clean --if-exists --single-transaction --exit-on-error --role=<schema>_owner --schema`; Core cấp storage/key/proof, verify HEAD/checksum/key, drop/reprovision contract view |
| Proof gate | `op_assert_backup_proof` trước `DROP/ALTER SCHEMA`, uninstall, destructive migration; attestation nội bộ TTL 300 giây; không endpoint cho plugin |
| Health | Plugin push `PUT /api/v1/internal/plugin-db/{pluginKey}/health`; Core aggregate/staleness/alert; Core readiness độc lập plugin DB |
| Metric/alert | Micrometer Prometheus `/q/metrics`; alert DBA job/backup/health/proof/restore/auth |
| S-30 legacy | Endpoint target `POST /api/v1/internal/entity-write` chỉ cho drill rollback `PROXY` tới P4; `openerp.plugin.data.entity-write-proxy-retired=true` → `410 ENTITY_WRITE_PROXY_RETIRED` |
| UI | **N/A** — Sprint 21 không tạo màn hình; thao tác qua API/CLI, không có ảnh nghiệm thu UI |

Kiểm tra tối thiểu trước khi coi hạ tầng sẵn sàng: bootstrap idempotent; `pg_roles`/`pg_auth_members` đúng; `REVOKE PUBLIC` + `CONNECT` tường minh; DBA settings job `APPLIED`; backup `VERIFIED`; restore drill pre-provisioned exit 0; proof gate chặn thiếu token; rotate/revoke hoạt động. Chưa có TR-S21-001 thì không tuyên bố QA Pass.
