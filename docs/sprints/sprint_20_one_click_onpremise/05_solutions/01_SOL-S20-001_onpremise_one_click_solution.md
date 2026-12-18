# Giải Pháp Tổng Thể — Sprint 20: One-click On-Premise cho Công ty nhỏ (Single-Company Edition)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S20-001 / Solution / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft (Proposed) / 1.0 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập và PM đối soát: **Pending** |
| Đầu vào | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) 1.0 Approved; [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) 0.1; [BENCH-S20-001](../03_benchmarks/01_BENCH-S20-001_onpremise_one_click_benchmarks.md) 0.1; [READ-S20-001](../00_READING_GUIDE.md) 1.0; baseline `develop` commit `8281238e` |
| Đọc trước / đọc tiếp | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) · [AGENTS.md](../../../../AGENTS.md) / [ADR-S20-001](./02_ADR-S20-001_deployment_mode_single_company.md) · [ADR-S20-002](./03_ADR-S20-002_plugin_inprocess_vs_container.md) · [ADR-S20-003](./04_ADR-S20-003_backup_restore_upgrade_migration_guard.md) · [DES-ARCH-S20-001](../06_designs/architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) |

> [!IMPORTANT]
> **Chưa phải Design ready, chưa Approved.** Tài liệu này là **đề xuất kiến trúc** để PM/reviewer đối soát. `CONF-S20-001` 1.0 đã được duyệt scope ngày 2026-12-07, nhưng gate **Design ready vẫn Pending**. Không dùng tài liệu này để mở code trước khi PM chốt Design ready và tạo item `FEAT-65…FEAT-70`.
>
> Quy ước nhãn: **Quy định** = bất biến của dự án; **Đã triển khai** = có trong source baseline `8281238e`; **Đề xuất** = chưa có trong code, thuộc Sprint 20; **Chưa kiểm chứng** = phải spike/đo trước khi chốt. Blueprint mục tiêu không được đọc như hiện trạng.

## 1. Mục đích, phạm vi và giới hạn

Tài liệu trả lời bốn câu hỏi cho gói on-premise một công ty:

1. Gói chạy gồm những thành phần nào, tốn bao nhiêu tài nguyên, lưu dữ liệu ở đâu.
2. Làm sao cài bằng một lệnh, tạo đúng một công ty + một quản trị, và không phá mô hình multi-tenant SaaS.
3. Làm sao plugin chạy **in-process cùng Core** mà vẫn giữ ranh giới Core/Plugin, Entity Registry, cô lập tenant và đường `SAAS` plugin-container.
4. Làm sao backup/restore/upgrade/rollback/diagnostics đủ an toàn để bàn giao khách tự vận hành.

**Trong phạm vi:** G1 installer, G2 topology tối thiểu, G3 single-company, G4 plugin runtime in-process, G5 vận hành, G6 tài liệu/QA theo [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) mục 2.1.

**Ngoài phạm vi:** K8s production, nghiệp vụ mới, license/billing, multi-server HA, offsite backup, migration tenant SaaS sang on-prem, mobile trong bundle mặc định, Windows/macOS/Alpine host, rootless Docker (CONF mục 2.2).

**Giới hạn:** Mọi số liệu dưới đây là **đọc source baseline**, không phải số đo production. Chưa có VM sạch, chưa build thử image on-prem, chưa đo RAM/disk thật. Các mục ghi **Chưa kiểm chứng** phải được QA/spike xác nhận trước khi đánh giá AC.

## 2. Bối cảnh và hiện trạng đã kiểm chứng

### 2.1. Vấn đề tổng quát

Gói triển khai hiện tại được thiết kế cho SaaS/dev: nhiều profile compose, plugin là container riêng cần Docker socket + image builder + registry, bản `docker-compose.prod.yml` không tự đứng một mình, chưa có entrypoint cài đặt, chưa có first-run công ty, chưa có lệnh backup/restore/upgrade hợp nhất. Một công ty nhỏ vẫn phải đi qua mô hình nền tảng nhiều tenant và nhiều bước thủ công.

### 2.2. Bằng chứng tại baseline `8281238e`

| Mã | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| E1 | [docker-compose.yml](../../../../docker-compose.yml) có 19 service definition, 11 profile; `backend-dev` mount `/var/run/docker.sock`; `catalog-system-dev` là container plugin mặc định | Đã kiểm chứng |
| E2 | [docker-compose.prod.yml](../../../../deployments/docker/docker-compose.prod.yml) chỉ có `backend` + `web`; trỏ `postgres-primary`, `redis`, `kafka` nhưng không định nghĩa ba service này; không secret, không healthcheck, không volume, không proxy | Đã kiểm chứng |
| E3 | [Dockerfile.backend](../../../../deployments/docker/Dockerfile.backend) `COPY .mvn/`, `pom.xml`, `src/`; [Dockerfile.web](../../../../deployments/docker/Dockerfile.web) `COPY package*.json`, `npm ci`, `npm run build` tại root, copy `dist/openerp-web/browser`. Repo root **không có** `.mvn/`, `pom.xml`, `package-lock.json`, `dist/openerp-web`; backend thật nằm ở `src/backend` (có `pom.xml`, không có `mvnw`/`.mvn`), web thật ở `src/frontend/web` (có `package-lock.json`), shared ở `src/frontend/shared` (được `tsconfig` tham chiếu `../shared`) | Đã kiểm chứng |
| E4 | ProcessPluginRuntimeDeployer.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/deployer/ProcessPluginRuntimeDeployer.java`, đã xóa trong Sprint 22) chạy `docker run` mỗi `(plugin, version, scope)`, mặc định 512 MB/0.5 CPU; [application.properties](../../../../src/backend/src/main/resources/application.properties) đặt `openerp.plugin.image-builder=docker`, `builder.push=true`, `internal-registry=openerp-registry.local` | Đã kiểm chứng |
| E5 | Plugin backend là Quarkus app độc lập, có `@Path("/api/v1/<plugin>")`, `plugin.json`, migrations, `ui_manifest` entry `/plugins-runtime/<key>/main.js`; plugin **không giữ datasource** mà đọc/ghi qua `PluginDataClient` → gRPC Gateway ([CatalogGateway.java](../../../../plugins/catalog/src/main/java/com/vn9melody/openerp/plugins/catalog/gateway/CatalogGateway.java)) | Đã kiểm chứng |
| E6 | [AuthService.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/iam/service/AuthService.java) `registerBusiness` tạo tenant cho bất kỳ email mới; `registerPersonal`/`verifyEmail` tự tạo tenant `PERSONAL`; `resolveTenantAndIssueToken` tự tạo tenant cá nhân nếu user chưa có tenant | Đã kiểm chứng |
| E7 | [PlatformBootstrapService.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/platform/service/PlatformBootstrapService.java) chỉ tạo platform SUPER_ADMIN, không tạo tenant công ty; idempotent, secret-gated | Đã kiểm chứng |
| E8 | [LocalObjectStorage.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/core/storage/LocalObjectStorage.java) fallback `java.io.tmpdir` khi `openerp.storage.local.dir` không tuyệt đối; `@IfBuildProperty` chọn provider ở **build time** | Đã kiểm chứng |
| E9 | [EntityRegistryService.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/core/registry/EntityRegistryService.java) quét `@RegisterEntity` bằng Jandex lúc startup; plugin đăng ký qua `PluginEntityRegistrar` từ `plugin.json` | Đã kiểm chứng |
| E10 | [TenantGucFilter.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/core/security/TenantGucFilter.java) đặt `app.current_tenant_id`/`app.tenant_id` transaction-local và `SET LOCAL ROLE openerp_app`; [TenantGucSupport.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/core/security/TenantGucSupport.java) là helper chung | Đã kiểm chứng |
| E11 | 55 migration Core `V1.0.0`…`V10.2.1`; `quarkus.flyway.migrate-at-start=true`, `baseline-on-migrate=true`; chưa có migration guard so sánh app/DB | Đã kiểm chứng |
| E12 | `TASK-560` (Sprint 19) là backlog dashboard/staging restore; `scripts/ops/tenant-schema-backup.mjs` gắn tên container dev, chỉ backup schema tenant, không gồm object storage + secret + toàn bộ database | Đã kiểm chứng |

### 2.3. Điểm kế thừa, không xây lại

- Luồng tạo tenant + admin: `AuthService.registerBusiness` → tách thành `TenantOnboardingService` dùng chung cho first-run, không viết lại nghiệp vụ.
- Bootstrap idempotent, secret-gated: `PlatformBootstrapService` → giữ mẫu, mở rộng cho support mode/first-run.
- Trừu tượng deployer `docker`/`kubernetes`/`noop` → thêm chiến lược `inprocess`, không phá interface.
- `LocalObjectStorage`, `TenantFileStorage`, `OfficeBlobStore`, `doctpl.files.storage-dir` → dùng volume tuyệt đối, không cần MinIO.
- `PluginDataExecutor` + `PluginMigrationExecutor` + `EntityRegistryService` + `PluginProvisioningService` → giữ nguyên contract, thêm transport/filter in-process.
- `/q/health/ready`, `/q/health/live`, `PlatformHealthResource` → installer health-gate và doctor dựa trên các endpoint này.

## 3. Mục tiêu và nguyên tắc thiết kế

### 3.1. Mục tiêu

| Mã | Mục tiêu | Thước đo |
| :--- | :--- | :--- |
| O1 | Một lệnh cài trên VM sạch | AC-S20-01: online ≤ 15 phút, offline ≤ 20 phút; không sửa file tay |
| O2 | Topology tối thiểu | AC-S20-02: 4–5 container, không container plugin/Kafka/Mongo/MinIO/PgBouncer/ClamAV/Registry |
| O3 | Tài nguyên trong ngân sách | AC-S20-03: idle ≤ 4 GiB, peak ≤ 10 GiB, swap ≤ 1 GiB, bundle ≤ 8 GiB, sau cài ≤ 40 GiB, còn ≥ 100 GiB |
| O4 | Đúng một công ty + một admin | AC-S20-04, AC-S20-05: đếm tenant = 1, user = 1; chặn tenant thứ hai; route platform 403 |
| O5 | Plugin in-process giữ guardrail | AC-S20-06: Entity Registry, permission, UI manifest, migration tenant đầy đủ; `SAAS` container regression Pass |
| O6 | Secret sinh tự động, TLS rõ ràng | AC-S20-07, AC-S20-08: không default; HTTPS mặc định; HTTP chỉ opt-in |
| O7 | Backup/restore/upgrade an toàn | AC-S20-09, AC-S20-10: checksum, version guard, rollback, RTO ≤ 30 phút |
| O8 | Offline và chẩn đoán | AC-S20-11, AC-S20-12: bundle ≤ 8 GiB; doctor ≤ 10 MB, che secret/PII |

### 3.2. Nguyên tắc

| Mã | Nguyên tắc | Diễn giải |
| :--- | :--- | :--- |
| P1 | **Một mã nguồn, hai cách đóng gói** | `SINGLE_COMPANY` và `SAAS` dùng cùng schema/migration/business code; khác deployment mode, plugin runtime, topology và UI flags. Không fork schema. |
| P2 | **Tenant isolation fail-closed** | Mọi dữ liệu tenant vẫn có `tenant_id`/RLS/GUC; plugin in-process không được nhận datasource, không dùng static/global state; thiếu tenant context → 0 dòng/từ chối. |
| P3 | **Core không biết nghiệp vụ plugin** | Core source không compile-time phụ thuộc plugin; chỉ module đóng gói on-prem (distribution) được phép compose Core + plugin. |
| P4 | **Plugin vẫn là module độc lập** | `plugin.json`, version pin, permission, entity, migration, UI manifest, dependency graph giữ nguyên; in-process chỉ là cách chạy, không phải cách viết. |
| P5 | **Image dựng sẵn, không build tại khách** | Không `docker build`, `docker push`, image builder/registry trên máy khách; image pin digest; offline bundle `docker save` + SHA-256. |
| P6 | **Backup trước thay đổi** | Mọi upgrade/mode switch/restore ghi đè phải có backup thành công trước; archive hỏng/không khớp version fail trước khi ghi. |
| P7 | **Đo trước, chốt sau** | Ngưỡng RAM/disk/thời gian chỉ Pass khi có `docker stats`, cgroup `memory.peak`, `df`, log thật trên VM sạch. |
| P8 | **Không hạ cấp bảo mật** | JWT RSA, AES-256, TLS ≥ 1.2, secret 0600, mTLS material vẫn sinh; HTTP chỉ khi cờ `--allow-http`. |

## 4. Phương án tổng thể

### 4.1. Topology `SINGLE_COMPANY` — 4 container bắt buộc + 1 proxy tùy chọn

```mermaid
flowchart TB
    USER["Người dùng công ty<br/>Desktop / Mobile browser"] -->|"HTTPS 443"| PROXY["openerp-proxy<br/>Caddy 2.8<br/>(TLS, redirect, X-Forwarded)"]
    PROXY -->|"/api, /q"| BACKEND["openerp-backend<br/>Quarkus single-company<br/>Core + plugin in-process"]
    PROXY -->|"/"| WEB["openerp-web<br/>Nginx unprivileged<br/>Angular static"]
    BACKEND -->|"JDBC 5432"| PG[("openerp-postgres<br/>PostgreSQL 16")]
    BACKEND -->|"RESP 6379"| REDIS[("openerp-redis<br/>Redis 7.2")]
    BACKEND -->|"volume"| STORE["/var/lib/openerp<br/>object/office/doctpl/artifacts"]
```

| Thành phần | Image (pin digest) | Port nội bộ | Volume | Healthcheck | depends_on | Restart | User / network | Limit |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `openerp-proxy` | `caddy:2.8-alpine@sha256:<64-hex-digest>` | 80, 443 | `caddy_data`, `caddy_config` | `wget -qO- http://127.0.0.1:2019/config/` hoặc TCP 443 | `backend`, `web` healthy | `unless-stopped` | root bind 80/443, `cap_drop: ALL`, `cap_add: NET_BIND_SERVICE`, `no-new-privileges`, `read_only` + tmpfs | 128 MiB / 0.25 CPU |
| `openerp-web` | `openerp-web:<bundle>@sha256:<64-hex-digest>` | 8080 | không (read-only) | `wget -qO- http://127.0.0.1:8080/healthz` | `backend` healthy | `unless-stopped` | `nginx` unprivileged, `read_only`, `no-new-privileges` | 192 MiB / 0.25 CPU |
| `openerp-backend` | `openerp-backend-onprem:<bundle>@sha256:<64-hex-digest>` | 8080, 9090 (không publish) | `object_storage`, `office_storage`, `doctpl_storage`, `plugin_artifacts`, `plugin_snapshots`, `plugin_migrations` | `/q/health/ready` 200 trong 180 s | `postgres` healthy, `redis` healthy | `unless-stopped` | UID 10001 `openerp`, `read_only` + tmpfs `/tmp`, `no-new-privileges`, network `edge` + `data` | 5.5 GiB / 3.0 CPU |
| `openerp-postgres` | `postgres:16-alpine@sha256:<64-hex-digest>` | 5432 | `postgres_data` | `pg_isready -U openerp -d openerp` | — | `unless-stopped` | UID 999 `postgres`, network `data` (internal) | 2 GiB / 1.5 CPU |
| `openerp-redis` | `redis:7.2-alpine@sha256:<64-hex-digest>` | 6379 | `redis_data` | `redis-cli --no-auth-warning -a "$REDIS_PASSWORD" ping` = PONG | — | `unless-stopped` | UID 999 `redis`, network `data` (internal) | 384 MiB / 0.5 CPU |

**Quy định topology:**

- Đúng **4 container bắt buộc** (PostgreSQL, Redis, backend, web) + proxy là container thứ 5. Nếu TLS gộp vào web (không khuyến nghị vì web phải bind 443 và giữ cert), vẫn tính web là container thứ 4 và không có proxy; AC-S20-02 cho phép 4–5.
- Không container plugin, không `plugin-certs`, không `catalog-system`, không Kafka/MongoDB/read-replica/PgBouncer/MinIO/ClamAV/Mailpit/Registry.
- Tên container/service deterministic: `openerp-{proxy,web,backend,postgres,redis}`; không phụ thuộc thứ tự start.
- Network: `openerp-edge` (proxy, web, backend) và `openerp-data` (`internal: true`; backend, postgres, redis). PostgreSQL/Redis không publish host port; backend publish **chỉ loopback** `127.0.0.1:8080` cho installer/doctor, không publish 9090.
- Backend vẫn bật gRPC listener 9090 trong container nhưng **không publish** và **không dùng** ở `SINGLE_COMPANY`; mTLS material vẫn sinh để chuyển `SAAS` không phải cấp lại. Nếu Quarkus cho phép tắt hẳn, đặt `quarkus.grpc.server.port=0`/disabled trong profile on-prem; đây là **Chưa kiểm chứng** (xem mục 11).
- Proxy chặn `/api/v1/internal/*` từ Internet; chỉ backend/installer trong network được gọi.

### 4.2. Ngân sách tài nguyên trên 8 vCPU / 16 GiB / 160 GiB

| Hạng mục | Idle mục tiêu | Peak mục tiêu | Limit cấu hình | Cách đo |
| :--- | ---: | ---: | ---: | :--- |
| PostgreSQL | 350–600 MiB | 1.5 GiB | 2 GiB / 1.5 CPU | `docker stats --no-stream` ×10; `memory.peak` cgroup |
| Redis | 30–80 MiB | 300 MiB | 384 MiB / 0.5 CPU | như trên |
| Backend (Core + 6 plugin in-process) | 1.2–2.2 GiB | 5.5 GiB | 5.5 GiB / 3.0 CPU | như trên; `-XX:MaxRAMPercentage=70` |
| Web | 20–40 MiB | 120 MiB | 192 MiB / 0.25 CPU | như trên |
| Proxy | 15–30 MiB | 80 MiB | 128 MiB / 0.25 CPU | như trên |
| **Tổng container** | **≤ 4 GiB** | **≤ 10 GiB** | **~8.2 GiB limit** | tổng `docker stats` |
| Swap | 0 | ≤ 1 GiB | host swapfile 1 GiB, `vm.swappiness=10` | `swapon --show`, `free -m` |
| Bundle nén | — | ≤ 8 GiB | — | `du -sh bundle/`; `sha256sum` |
| Sau cài + seed | — | ≤ 40 GiB | — | `df -B1 /`; `du -sh /var/lib/docker /var/lib/openerp` |
| Còn trống | — | ≥ 100 GiB | preflight fail nếu < 40 GiB | `df -B1 /` |

**Quy định đo:**

- `docker stats --no-stream --format '{{.Name}}\t{{.MemUsage}}\t{{.CPUPerc}}'` lặp 10 lần, ghi min/max/median.
- cgroup v2: đọc `/sys/fs/cgroup/system.slice/docker-<id>.scope/memory.peak` (hoặc `/sys/fs/cgroup/docker/<id>/memory.peak`) sau kịch bản peak; ghi vào TR.
- Peak E2E 25 phiên trong 60 giây: đăng nhập, catalog CRUD, form submit, workflow approve, mở/xuất một tài liệu, backup. Không có 2xx/5xx bất thường; không OOM kill.
- Nếu vượt ngưỡng: ghi rõ, đề xuất giảm bộ plugin mặc định hoặc nâng Q1/Q10; **không bỏ qua**. Quyết định thuộc PM/khách hàng, Architect không tự hạ AC.

### 4.3. Storage local — không MinIO

| Nhu cầu | Property | Volume tuyệt đối | Backup |
| :--- | :--- | :--- | :--- |
| Artifact/plugin storage | `openerp.storage.local.dir` (build `local`) | `/var/lib/openerp/object-storage` | Có |
| Tệp Office | `office.document.storage-dir` (hoặc property hiện hành) | `/var/lib/openerp/office` | Có |
| Tệp document-template | `doctpl.files.storage-dir` | `/var/lib/openerp/document-template` | Có |
| Plugin migration files | `openerp.plugin.migrations.dir` | `/opt/openerp/plugin-migrations` (read-only) | Không (thuộc image/bundle) |
| Plugin snapshot | `openerp.plugin.snapshot.*` | `/var/lib/openerp/plugin-snapshots` | Có nếu bật; mặc định **tắt** trong `SINGLE_COMPANY` |
| Backup output | `OPENERP_BACKUP_DIR` | `/var/backups/openerp` (root 0700) | Không (là backup) |
| Secret | `OPENERP_SECRETS_DIR` | `/etc/openerp/secrets` (root 0700) | Có, mã hóa trong archive |

**Quy định:**

- Mọi đường dẫn **tuyệt đối**, không dùng `java.io.tmpdir`; `LocalObjectStorage` phải nhận path tuyệt đối; nếu không, startup fail `STORAGE_LOCAL_DIR_NOT_ABSOLUTE`.
- Image backend on-prem build với `openerp.storage.provider=local` (`@IfBuildProperty` là build-time); image SaaS giữ provider hiện hành. **Hai image variant**, cùng mã nguồn, khác build property.
- Kiểm tra không mất tệp: upload một tệp Office + một tệp document-template → `docker compose down` (không `-v`) → `up -d` → tải lại tệp; sau đó backup → restore máy sạch → tải lại. QA ghi checksum trước/sau.
- Plugin snapshot: `SINGLE_COMPANY` dùng backup toàn bộ thay snapshot từng plugin; nếu bật snapshot, phải có volume local và backup. Mặc định tắt để giảm dung lượng/phức tạp; ghi rõ trong operator runbook.

### 4.4. Deployment mode `SAAS` / `SINGLE_COMPANY`

- Cờ cấu hình: `openerp.deployment.mode=SAAS|SINGLE_COMPANY` (env `OPENERP_DEPLOYMENT_MODE`), **không phải thuộc tính tenant**, không đổi `TenantType`.
- Trạng thái được lưu singleton trong bảng `deployment_settings` (xem [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md)); config là ý định operator, DB là trạng thái enforce. Lệch config/DB → startup fail `DEPLOYMENT_MODE_CONFIG_MISMATCH` trừ lệnh `mode set` có kiểm soát.
- `SINGLE_COMPANY`: first-run tạo đúng 1 tenant `BUSINESS` + 1 `TENANT_ADMIN`; chặn `registerBusiness`/`registerPersonal`/`verifyEmail` tạo tenant; `resolveTenantAndIssueToken` không tự tạo tenant `PERSONAL`; tenant switcher/platform portal ẩn; support mode mặc định tắt, bật bằng CLI có TTL + audit.
- `SAAS`: giữ nguyên hành vi hiện tại; platform portal, đăng ký, tenant selection, plugin-container.
- Chuyển mode: `SAAS → SINGLE_COMPANY` chỉ khi đúng 1 tenant BUSINESS và 0 tenant PERSONAL; `SINGLE_COMPANY → SAAS` cần xác nhận rõ; cả hai bắt buộc backup + audit + restart. Chi tiết tại [ADR-S20-001](./02_ADR-S20-001_deployment_mode_single_company.md).

### 4.5. Plugin runtime: in-process cho `SINGLE_COMPANY`, container cho `SAAS`

**Quyết định tóm tắt:** `SINGLE_COMPANY` dùng **một Quarkus distribution app** `openerp-backend-onprem` chứa Core + các plugin module đã pin version, được Quarkus index và build **tại thời điểm phát hành bundle**. Không drop JAR/classload plugin lúc runtime; không container plugin; không image builder/registry trên máy khách. `SAAS` giữ nguyên plugin-container + gRPC Gateway + mTLS.

**Vì sao không dùng classloader động:** Quarkus augmentation chạy ở build time; JAX-RS resource, CDI bean, Panache entity của plugin phải được index khi build. Load JAR động vào Quarkus app đang chạy dễ sinh xung đột CDI, classloader leak và không đảm bảo resource được đăng ký. Vì vậy "in-process" được hiểu là **cùng JVM/classpath tại build**, không phải hot-load.

**Cách giữ ranh giới Core/Plugin:**

- Core (`src/backend`) **không** khai báo dependency Maven tới plugin nghiệp vụ. Chỉ module distribution `deployments/onprem/backend-bundle` (đề xuất) khai báo `openerp-backend` JAR + các `plugin-*` JAR + `plugin-sdk`.
- Plugin vẫn là module Maven riêng, có `plugin.json`, migrations, permission, entity, UI manifest; build SaaS container và build in-process dùng cùng artifact JAR.
- Core giao tiếp với plugin qua **HTTP contract nội bộ** (`/api/v1/<plugin>/**`, `/internal/tenant/bootstrap`) và **PluginDataClient/PluginDataExecutor**; không gọi class plugin trực tiếp.
- Plugin UI asset được đóng vào `META-INF/plugin-ui/<pluginKey>/` và phục vụ qua Core asset resource; UI manifest vẫn trỏ `/plugins-runtime/<key>/main.js`.
- Entity Registry, `tenant_plugins`, `plugin_catalog`, migration tenant vẫn do Core quản lý; plugin in-process không tự mở datasource.

Chi tiết đầy đủ, gồm SPI/filter/transport in-process, failure isolation, health/circuit breaker và chứng minh `SAAS` không bị ảnh hưởng: [ADR-S20-002](./03_ADR-S20-002_plugin_inprocess_vs_container.md) và [DES-ARCH-S20-002](../06_designs/architecture/02_DES-ARCH-S20-002_plugin_inprocess_runtime.md).

### 4.6. Installer và first-run

**Entrypoint:** `./openerp-onprem install` trong bundle (bash + Python3 cho JSON; không cần Node). Lệnh bắt buộc; wizard web 3 bước là tùy chọn theo Q11.

**State machine:**

`PREFLIGHT → PLAN → SECRETS → RENDER → IMAGES → START_DATA → START_APP → HEALTH → FIRST_RUN → FINALIZE`

- State file `/var/lib/openerp/install-state.json` (không chứa secret), `--resume` đọc state; chạy lại idempotent.
- Exit code: `0` success; `10` preflight; `11` OS/arch; `12` Docker/Compose; `13` resource/port; `20` bundle/image; `30` render; `40` start; `50` health; `60` first-run; `70` secret; `80` backup/restore/upgrade; `90` unexpected.
- Log `/var/log/openerp/install-<UTC>.log` 0600; redact secret.

**Preflight bắt buộc:** OS/arch (Ubuntu 22.04/24.04, Debian 12, x86_64); Docker ≥ 24, Compose ≥ 2.20; RAM khả dụng ≥ 8 GiB (warn < 16 GiB); disk trống ≥ 40 GiB (warn < 60 GiB); port 80/443/8080/5432/6379/9090; DNS/domain; clock skew ≤ 5 phút; SELinux/AppArmor; `openssl`, `python3`, `tar`, `gzip`, `sha256sum`; internet (online mode). Fail rõ mã + hướng dẫn; không tự kill process/cài Docker.

**Secret sinh tự động:** JWT RSA ≥ 2048, AES 32 byte, DB/Redis ≥ 32, bootstrap ≥ 32, plugin master key 32 byte, plugin mTLS CA/server/client, document-template HMAC/verify/secret, backup encryption key + MAC key, setup token một lần, mật khẩu admin first-run. File `/etc/openerp/secrets` 0700; từng file 0600, owner `openerp` (UID 10001) nếu backend cần đọc; `backup.key`/`initial_admin_password` root-only 0600; `.env` render 0600; không in secret; quét denylist `openerp_dev_password`, `openerp_redis_password`, `changeit`, `openerp-doctpl-dev-`, `dev-fanout-token`, `openerp/openerp`.

**First-run:** installer gọi `POST /api/v1/setup/first-run` qua loopback `127.0.0.1:8080` với `X-OPENERP-BOOTSTRAP-SECRET`; tạo đúng 1 tenant BUSINESS + 1 TENANT_ADMIN; set `first_run_completed_at`; trigger provision default plugin; poll `GET /api/v1/setup/status` đến khi plugin default ACTIVE hoặc timeout. Chạy lại không tạo trùng/không đổi mật khẩu. Chi tiết API tại [DES-API-S20-001](../06_designs/api/01_DES-API-S20-001_first_run_health_diagnostics.md).

**Offline bundle:** `openerp-onprem-bundle-<version>.tar.gz` chứa `images/*.tar` (backend, web, proxy, postgres, redis), `manifest.json`, `SHA256SUMS`, `bundle.json`, `compose/`, `installer/`, `plugins/migrations/`, `docs/`. Verify SHA-256 trước `docker load`; thiếu/sai image fail trước khi tạo container; `pull_policy: never`; không outbound; tổng ≤ 8 GiB nén; không chứa absolute path máy build.

### 4.7. Backup / restore / upgrade / rollback / diagnostics

| Năng lực | Lệnh | Nội dung | Ngưỡng |
| :--- | :--- | :--- | :--- |
| Backup | `openerp-onprem backup [--kind daily\|weekly\|manual] [--quiesce]` | 1 archive OpenSSL AES-256-CBC + HMAC-SHA256: `manifest.json`, `SHA256SUMS`, `postgres/openerp.dump`, `postgres/dedicated/*.dump`, `postgres/globals.sql`, `volumes/*.tar`, `secrets/secrets.tar.gz.enc`, `metadata.json` (app version, Flyway max, bundle digest), `config/redacted.env` | exit 0 chỉ sau verify; ghi `backup_runs` |
| Restore | `openerp-onprem restore <archive> [--allow-version-mismatch]` | Verify checksum/version **trước khi ghi**; restore secrets → roles → DBs → volumes → start → health → smoke (đếm tenant, login admin, plugin ledger, checksum tài liệu mẫu) | ≤ 30 phút với ≤ 5 GB; archive hỏng exit 81, version mismatch 82 |
| Upgrade | `openerp-onprem upgrade --bundle <path>` | Preflight disk ≥ 2× backup; backup bắt buộc; maintenance mode; load image; migration guard; Flyway; health; smoke; rollback image + backup + volume nếu lỗi | N-1 → N; RTO ≤ 30 phút; không auto-upgrade |
| Rollback | `openerp-onprem rollback --to <backup>` | Chỉ qua restore backup + image cũ; không down-migration | exit 0 sau health |
| Diagnostics | `openerp-onprem doctor [--bundle]` | Version, health, container, disk/RAM/swap, migration, plugin inventory, log lỗi, TLS expiry; che secret/PII; tar.gz ≤ 10 MB | exit 0 nếu không issue Critical |
| Mode | `openerp-onprem mode set SINGLE_COMPANY\|SAAS --confirm` | Điều kiện tenant; backup; audit; restart | từ chối nếu >1 BUSINESS/PERSONAL |
| Support | `openerp-onprem support enable --ttl 24h --reason "ticket-1234"` | Tạo `support_sessions`, audit; platform login chỉ khi active | mặc định tắt |
| Secret | `openerp-onprem secret rotate --name jwt` | Backup trước; rotate; restart; runbook | không tự sinh lại khi mất |

**Migration guard:** `GuardedFlywayMigrationStrategy` so `flyway_schema_history` max version với `openerp.core.version`/bundle version. DB > app → fail `MIGRATION_DB_AHEAD_OF_APP`; app > DB và `OPENERP_MIGRATION_ALLOWED=false` → fail `MIGRATION_REQUIRED`; chỉ migrate khi installer/upgrade bật cờ; `baseline-on-migrate=false` ở on-prem/prod; không auto-baseline. Chi tiết tại [ADR-S20-003](./04_ADR-S20-003_backup_restore_upgrade_migration_guard.md) và [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md).

**Phối hợp `TASK-560`:** `TASK-560` là backlog Sprint 19 (dashboard/staging restore), giữ nguyên ID/file; Sprint 20 không tái sử dụng ID, không sửa file Sprint 19. Nếu nhận carry-over, PM ghi quan hệ trong item gốc; `openerp-onprem` là công cụ mới, có thể tái dùng logic `tenant-schema-backup.mjs` nhưng không thay thế dashboard Sprint 19.

### 4.8. TLS, reverse proxy và cookie

- **Proxy:** Caddy 2.8. Có domain + port 80/443 → Let's Encrypt tự động, renewal; không có domain → `tls internal` self-signed, cảnh báo rõ; HTTP chỉ khi `--allow-http`, Caddy `auto_https off`, in cảnh báo; không fallback im lặng. HTTP → HTTPS 301.
- **Header:** Caddy tự gửi `X-Forwarded-For`, `X-Forwarded-Proto`, `X-Forwarded-Host`; backend `quarkus.http.proxy.proxy-address-forwarding=true`, `trusted-proxies` = CIDR Docker `openerp-edge`; không tin header từ client ngoài proxy.
- **Cookie:** `Secure`, `HttpOnly`, `SameSite=Lax` (login redirect), `Path=/`; session cookie TTL theo backend; không đặt `Domain` rộng.
- **CORS:** `OPENERP_CORS_ORIGINS` = `https://<domain>` (hoặc `http://<domain>` khi `--allow-http`); không dùng `*`.
- **TLS tối thiểu 1.2**; cipher suite mặc định Caddy; HSTS chỉ khi HTTPS ổn định (không bật ở self-signed/IP).
- **`doctor`:** kiểm tra expiry cert, chain, redirect, HSTS, cookie flags; cảnh báo trước 14 ngày.

## 5. So sánh phương án và trade-off

### 5.1. Plugin runtime

| Phương án | Mô tả | Ưu | Nhược | Kết luận |
| :--- | :--- | :--- | :--- | :--- |
| A. Prebuilt plugin containers | Mỗi plugin 1 container, image pin | Cô lập process; đúng hiện trạng | 6+ container; cần 5+ image; không đạt AC-02/Q3 | Không dùng cho `SINGLE_COMPANY` |
| B. Một plugin-host container | 1 container chạy nhiều plugin | Giảm container | Vẫn 6 container; process chung; lifecycle khó | Không đạt AC-02 |
| C. In-process build-time composition | Core + plugin trong 1 Quarkus app, build ở release | Đúng 4–5 container; không socket/registry; tận dụng PluginDataClient | Cần distribution module; plugin phải tương thích dependency; không hot-load | **Chọn** |
| D. Dynamic JAR classloader | Drop JAR vào Core lúc chạy | Có thể thêm plugin không rebuild | Quarkus build-time; classloader/CDI conflict; memory leak | Loại |
| E. Copy business code vào Core | Compile trực tiếp | Ít container | Phá ranh giới Core/Plugin; trái AGENTS.md | Loại |

### 5.2. Proxy/TLS

| Phương án | Ưu | Nhược | Kết luận |
| :--- | :--- | :--- | :--- |
| Caddy | Auto TLS/ACME, self-signed internal, config ngắn | Thêm image mới | **Chọn** |
| Nginx + certbot | Quen thuộc | Certbot sidecar/cron, thêm container/script | Không chọn |
| TLS gộp web | Ít container | Web phải root/443, cert mount, khó tách | Không chọn |

### 5.3. Storage

| Phương án | Ưu | Nhược | Kết luận |
| :--- | :--- | :--- | :--- |
| MinIO | S3 API, snapshot | +1 container, RAM, backup phức tạp | Ngoài gói |
| Local volume tuyệt đối | Ít container, backup tar | Không S3; phải quản volume | **Chọn** |
| `java.io.tmpdir` | Không cấu hình | Mất tệp khi recreate | Cấm |

### 5.4. Backup encryption

| Phương án | Ưu | Nhược | Kết luận |
| :--- | :--- | :--- | :--- |
| GPG symmetric AES-256 | Authenticated, có sẵn trên Ubuntu/Debian | Cần `gpg`; passphrase file | Phương án dự phòng |
| OpenSSL AES-256-CBC + HMAC-SHA256 | Không thêm dependency; key file 2 khóa | Phải tự đúng thứ tự encrypt-then-MAC | **Chọn chính** |
| Không mã hóa | Đơn giản | Trái Q13; lộ secret | Loại |

## 6. Quyết định và ADR

| ADR | Quyết định | Ảnh hưởng |
| :--- | :--- | :--- |
| [ADR-S20-001](./02_ADR-S20-001_deployment_mode_single_company.md) | `SAAS`/`SINGLE_COMPANY` là deployment config + singleton DB state; first-run, chặn đăng ký, ẩn UI, support mode CLI TTL + audit; không fork schema | `AuthService`, `TenantLifecycleJob`, platform login, UI bootstrap |
| [ADR-S20-002](./03_ADR-S20-002_plugin_inprocess_vs_container.md) | `SINGLE_COMPANY` build-time in-process composition; `SAAS` giữ container + gRPC + mTLS; SDK in-process transport/filter; distribution module là nơi duy nhất phụ thuộc plugin | Build pipeline, `plugin-sdk`, `PluginRuntimeGatewayResource`, plugin assets, health |
| [ADR-S20-003](./04_ADR-S20-003_backup_restore_upgrade_migration_guard.md) | Backup archive encrypted + manifest; restore/upgrade guard; migration fail-fast; rollback = backup + image cũ; không down-migration | `openerp-onprem`, `GuardedFlywayMigrationStrategy`, `backup_runs`/`upgrade_runs` |

## 7. Dependency và workstream

| Workstream | FEAT dự kiến | Phụ thuộc | Đầu ra |
| :--- | :--- | :--- | :--- |
| G1 Installer | FEAT-65 | CONF; DES-ARCH-001; DES-API-001 | `installer/openerp-onprem`, preflight/secret/render/first-run, offline bundle |
| G2 Topology | FEAT-66 | DES-ARCH-001; DES-DB-001 | `deployments/onprem/docker-compose.onprem.yml`, Caddyfile, resource limits, healthchecks |
| G3 Single-company | FEAT-67 | ADR-001; DES-DB-001; DES-API-001; DES-UI-001 | `DeploymentModeService`, first-run, registration guards, UI flags, support mode |
| G4 Plugin in-process | FEAT-68 | ADR-002; DES-ARCH-002; DES-DB-001 | Distribution build, SDK in-process transport/filter, plugin asset serving, health/circuit |
| G5 Ops | FEAT-69 | ADR-003; DES-DB-001; DES-ARCH-001 | `backup/restore/upgrade/rollback/doctor`, migration guard, backup schedule |
| G6 Docs/QA | FEAT-70 | DES; QA plan | Deployment guide, operator runbook, user guide, QA VM sạch |

**Thứ tự triển khai đề xuất:** G1/G2 (khung cài) → G3 (mode/first-run) → G4 (plugin in-process) → G5 (ops) → G6 (docs/QA). G4 có thể chạy song song G3 sau khi distribution build spike Pass.

**Dependency ngoài Sprint 20:**

- Sprint 19 RLS/GUC/gateway/outbox/DB-per-tenant: không được làm suy yếu.
- `TASK-560`: carry-over backlog, không tái sử dụng ID.
- Prebuilt image pipeline cho plugin SaaS (nếu AC-12 regression cần default set): hiện 3/9 plugin có `deploy/Dockerfile` (`catalog`, `document-template`, `in-app-notification`); 6 plugin còn lại chưa có. In-process không cần plugin image; SaaS regression có thể chỉ dùng 3 image hiện có hoặc bổ sung Dockerfile trong FEAT-68/70. Đây là **dependency mở**.

## 8. Rủi ro còn mở

| Mã | Rủi ro | Mức | Giảm thiểu | Owner |
| :--- | :--- | :--- | :--- | :--- |
| R-01 | Distribution build (Core JAR + plugin JAR + Quarkus index) không khả thi trong sprint | Cao | Spike S1 trước khi code; fallback sidecar process trong cùng container; nếu vẫn fail → blocker PM | Architect/Developer |
| R-02 | Plugin dependency xung đột (POI, Redis, Jackson) khi gộp classpath | Cao | Maven Enforcer dependency convergence; plugin shaded/relocated; build fail sớm | Developer |
| R-03 | 6 plugin in-process vượt 4 GiB idle/10 GiB peak | Trung bình | Đo thật; giảm default bundle; tăng Q1/Q10 nếu khách đồng ý; ghi rõ | Architect/QA |
| R-04 | In-process filter/transport không giữ đúng tenant/permission | Cao | Spike S2; test cross-tenant; so sánh envelope/permission với SaaS | Developer/QA |
| R-05 | Plugin UI asset/gateway path rewrite không hoạt động | Trung bình | Spike S3; fallback plugin asset resource + path rewrite; test browser | Developer/QA |
| R-06 | First-run tạo tenant/admin nhưng plugin provisioning fail | Trung bình | Idempotent; `setup/status` plugin pending; retry; không in success | Developer |
| R-07 | Backup volume không nhất quán khi đang ghi | Trung bình | `--quiesce` cho upgrade; daily `pg_dump` + tar atomic; ghi RPO | Architect/QA |
| R-08 | Migration guard chặn nhầm DB dev/staging | Trung bình | `%dev` giữ baseline; on-prem/prod strict; test N-1→N | Developer/QA |
| R-09 | TLS/ACME fail do DNS/port | Trung bình | Preflight DNS/port; self-signed có cảnh báo; HTTP opt-in; doctor | Architect |
| R-10 | Secret mất/hỏng | Cao | Backup secret mã hóa; không tự sinh lại; runbook restore; rotate có backup | Architect/QA |
| R-11 | `SINGLE_COMPANY` vẫn lộ platform route/API | Cao | Backend 403 theo mode/support; frontend guard; test deep link | Developer/QA |
| R-12 | SaaS regression bị ảnh hưởng bởi thay đổi SDK | Cao | Feature flag `inprocess`; build SaaS image riêng; regression suite | Developer/QA |
| R-13 | Không có VM sạch để QA | Trung bình | Chuẩn bị VM trước; nếu thiếu ghi Blocked, không Pass | PM/QA |

## 9. Truy vết AC → thiết kế → item dự kiến

| AC | Thiết kế chính | Item dự kiến | Cách QA kiểm |
| :--- | :--- | :--- | :--- |
| AC-S20-01 | DES-ARCH-001 §5 installer; DES-API-001 setup | FEAT-65 | VM sạch, một lệnh, đo thời gian, preflight fail, resume, exit code |
| AC-S20-02 | DES-ARCH-001 §4 topology; ADR-001/002 | FEAT-66, FEAT-68 | `docker ps`, không container cấm, health 10 phút, `/q/health/ready`, inventory |
| AC-S20-03 | DES-ARCH-001 §4.3 budget | FEAT-66 | `docker stats` ×10, `memory.peak`, `df`, `free`, 25 phiên |
| AC-S20-04 | DES-DB-001 §4 first-run; DES-API-001; DES-UI-001 | FEAT-67 | Đếm tenant/user = 1, login, empty state, rerun idempotent |
| AC-S20-05 | ADR-001; DES-API-001; DES-UI-001 | FEAT-67 | Desktop/Mobile ẩn switcher; deep link 403; RLS cross-tenant; support audit |
| AC-S20-06 | ADR-002; DES-ARCH-002; DES-DB-001 | FEAT-68 | Plugin end-to-end; Entity Registry; không container/build; SaaS regression |
| AC-S20-07 | DES-ARCH-001 §5.3 secret | FEAT-65 | Grep config/log/`docker inspect`; quyền 0600; rotate |
| AC-S20-08 | DES-ARCH-001 §4.8 TLS | FEAT-66 | Browser redirect/cert; HSTS; cookie; self-signed/HTTP flag |
| AC-S20-09 | ADR-003; DES-DB-001 §6 | FEAT-69 | Backup/restore máy sạch; sửa 1 byte fail; đếm tenant/login/checksum |
| AC-S20-10 | ADR-003; DES-ARCH-001 §7 | FEAT-69 | N-1→N; migration fail cố ý; rollback; RTO |
| AC-S20-11 | DES-ARCH-001 §6 offline | FEAT-65 | Máy không internet; thiếu image fail; checksum; thời gian |
| AC-S20-12 | ADR-002; DES-API-001 diagnostics; DES-ARCH-001 | FEAT-69, FEAT-70 | SaaS regression; PostgreSQL/Redis thật; doctor redaction; docs/check-docs |

**AC N/A UI:** AC-S20-01/02/03/07/09/10/11 là CLI/hạ tầng, ghi N/A có lý do. AC-S20-08 có kiểm tra browser redirect/cert (Desktop), Mobile N/A. AC-S20-04/05/12 có Desktop + Mobile 390×844. AC-S20-06 Desktop smoke plugin UI; Mobile N/A trừ khi Q4 bật.

## 10. Điều kiện Design ready và blocker

**Design ready vẫn Pending.** Để PM/reviewer chuyển Design ready, cần:

1. Review kỹ thuật ba ADR và bốn DES, đối soát AC-S20-01…12.
2. Chấp nhận danh sách plugin default bundle (FEAT-68) và ngân sách RAM; nếu vượt, quyết định giảm plugin hoặc tăng Q1/Q10.
3. Xác nhận hướng distribution build (Core JAR + plugin JAR) hoặc fallback sidecar; nếu không khả thi, PM mở blocker với khách hàng.
4. Xác nhận `openerp.deployment.mode` + bảng `deployment_settings` và API first-run/setup.
5. Xác nhận backup format/encryption, migration guard, rollback.
6. Xác nhận TLS mặc định Caddy + self-signed/HTTP opt-in.
7. QA plan `TP-S20-001` có VM sạch; nếu chưa, ghi rõ.

**Blocker tiềm năng cần PM/khách hàng quyết:**

- **B-01:** Nếu spike S1 (distribution build) fail và fallback sidecar cũng không đạt 4–5 container, cần khách hàng chấp nhận thay đổi AC-S20-02 (thêm container plugin-host) hoặc quay lại plugin-container (không đạt Q3). Architect không tự hạ guardrail.
- **B-02:** Nếu đo RAM vượt 10 GiB peak với default bundle, cần quyết định giảm plugin default hoặc nâng Q1/Q10; AC-S20-03 yêu cầu ghi rõ, không bỏ qua.
- **B-03:** Nếu khách hàng yêu cầu plugin ngoài bundle trên máy on-prem, cần quy trình phát hành bundle mới; không upload UI/build tại khách. Xác nhận với khách.
- **B-04:** Nếu SaaS regression cần đủ 5 plugin default dạng container, cần bổ sung `deploy/Dockerfile`/pipeline cho 6 plugin còn thiếu; đây là dependency ngoài G4 in-process, cần PM xếp lịch.

## 11. Đã kiểm chứng / Chưa kiểm chứng

### 11.1. Đã kiểm chứng (đọc source baseline `8281238e`)

- Compose hiện trạng, prod compose thiếu service, Dockerfile lệch context, plugin deployer Docker socket/image builder/registry, plugin backend dùng `PluginDataClient`, `AuthService` tạo tenant tự động, `PlatformBootstrapService` chỉ platform admin, `LocalObjectStorage` fallback tmpdir, Entity Registry Jandex, Tenant GUC/RLS, 55 migration, `TASK-560` backlog.
- `plugin-sdk` có `TenantContextFilter`/`PermissionEnforcementFilter`/`PluginDataClient`; plugin manifest có `migrations`, `ui_manifest`, `distribution`.
- Frontend có route `/platform/*`, `/select-tenant`, `/register/business`, tenant switcher trong topbar/user menu, platform guard.

### 11.2. Chưa kiểm chứng (phải spike/đo)

- Build `openerp-backend` thành JAR thư viện + distribution Quarkus app với plugin JAR; Quarkus index JAX-RS/CDI của plugin; không xung đột bean.
- In-process `TenantContextFilter`/`PluginDataClient` transport; permission/tenant context khớp SaaS.
- Plugin UI asset serving + path rewrite `/api/v1/plugins/runtime/<pluginKey>/api/v1/<pluginPath>` → `/api/v1/<pluginPath>`; asset `/main.js` phục vụ từ classpath.
- `PluginProvisioningService`/`PluginLifecycleService` chạy in-process (skip deploy container, vẫn migration/entity/permission).
- RAM/CPU/disk thật trên 8 vCPU/16 GiB/160 GiB; bundle ≤ 8 GiB; thời gian cài online/offline.
- Caddy auto TLS/self-signed trên VM sạch; cookie/redirect.
- Backup/restore/upgrade N-1→N; migration guard; rollback.
- `openerp.storage.provider=local` build image; `LocalObjectStorage` path tuyệt đối; volume không mất tệp.
- `quarkus.grpc.server` tắt/không dùng được trong `SINGLE_COMPANY` mà không ảnh hưởng Core.
- Postgres/Redis image digest cụ thể; `docker save`/`load` trên VM sạch.

## 12. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Khởi tạo SOL-S20-001 từ CONF-S20-001 1.0; chốt topology 4–5 container, ngân sách 8 vCPU/16 GiB/160 GiB, plugin in-process build-time, installer/first-run, backup/restore/upgrade, TLS Caddy; liên kết ADR/DES; ghi blocker và phần chưa kiểm chứng | `sdlc-architect`, Self-reviewed; reviewer kỹ thuật/PM Pending; chưa Approved |
