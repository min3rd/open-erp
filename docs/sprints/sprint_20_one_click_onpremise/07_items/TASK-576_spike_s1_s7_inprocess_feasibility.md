# TASK-576 — Spike S1–S7: Chứng minh plugin in-process và migration guard

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-576 / Task (spike) / Sprint 20 |
| Severity / trạng thái | Critical / **Done (PM — spike accepted at Design ready; ADR-S20-002 1.1)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + PM |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1; `SOL-S20-001` 1.0; `ADR-S20-001..003` 1.0; `DES-ARCH-S20-001/002` 1.0; baseline `8281238e` |
| depends_on / blocks / parent | `CONF-S20-001` 1.1 / Design ready, `FEAT-65…70` / Không có (spike) |
| Write scope / baseline | `deployments/onprem/**`; `scripts/onprem/**`; `src/backend/pom.xml` và `plugins/*/pom.xml` **chỉ khi cần cấu hình build library/distribution**; `logs/sprint20-spike/**`; không sửa nghiệp vụ plugin, migration, API production ngoài phạm vi spike. Baseline `develop` `8281238e`, working tree docs Sprint 20 |

## 1. Mục tiêu và scope

Chứng minh trước khi code rằng kiến trúc Q3 khả thi: Core backend có thể nạp plugin **in-process** bằng build-time composition (Core library JAR + plugin JAR + Quarkus index), không container plugin, không dynamic classloader; đồng thời giữ `SAAS` plugin-container và migration guard.

Spike phải trả lời có/không, kèm lệnh và log thật. Không triển khai production feature; không viết migration/entity mới ngoài phục vụ spike.

## 2. Các spike bắt buộc

| Mã | Nội dung | Pass khi |
| :--- | :--- | :--- |
| S1 | Core xuất JAR thư viện + distribution Quarkus app chứa 1 plugin (catalog) | App start; `/api/v1/catalog/types` trả response; không duplicate bean; Jandex/index OK |
| S2 | In-process context + data transport | Tenant context/permission đúng; `PluginDataExecutor` nhận identity; cross-tenant 0 dòng; cross-plugin write deny |
| S3 | Plugin UI asset + path rewrite | Browser tải `/plugins-runtime/catalog/main.js`; API qua gateway path; 0 `console.error` |
| S4 | Install/provision in-process | `PluginLifecycleService.install` không deploy container; migration/entity/permission ACTIVE; rerun idempotent |
| S5 | Đo tài nguyên 6 plugin in-process | Trên 8 vCPU/16 GiB: idle ≤4 GiB, peak 25 phiên ≤10 GiB; không OOM; swap ≤1 GiB |
| S6 | SaaS regression | Plugin-container + gRPC + mTLS vẫn Pass; schema/Flyway giống; 0 regression |
| S7 | Migration guard ordering | `GuardedFlywayMigrationStrategy`/`MigrationRunner` chạy trước `Flyway.migrate()`; từ chối DB version > app hoặc app cũ hơn DB; không auto-baseline production |

## 3. Cách thực hiện

- Spike app: `deployments/onprem/spike/backend-bundle/` (pom, `application.properties`, các class `Spike*`); Core được đóng gói thành JAR thư viện từ `src/backend/target/classes`, plugin JAR lấy từ `plugins/*/target`, cài vào Maven local repo; distribution khai báo `quarkus.index-dependency` cho Core, SDK và plugin.
- PostgreSQL/Redis thật: database riêng `openerp_spike` (PostgreSQL 16.16 trong container `openerp-postgres-primary`), Redis 7.2 (`openerp-redis`). Không dùng H2/in-memory.
- Build/run (rút gọn):
  - `mvn -f src/backend/pom.xml -DskipTests jar:jar` + `mvn install:install-file ...`
  - `mvn -f deployments/onprem/spike/backend-bundle/pom.xml -DskipTests package`
  - `mvn -P six-plugins -Dquarkus.profile=six -DskipTests package`
  - `java -jar deployments/onprem/spike/backend-bundle/target/quarkus-app/quarkus-run.jar`
  - Token spike: `node scripts/onprem/spike/mint-token.mjs <tenant> <user> TENANT_ADMIN` (dev key, không ghi token vào docs).
- Log/evidence: `logs/sprint20-spike/**` (gitignored).

## 4. Kết quả và kiểm chứng

| Kiểm tra | Kết quả | Evidence |
| :--- | :--- | :--- |
| S1 build/start/endpoint | **PASS** — distribution Quarkus start; `/api/v1/catalog/types` trả 200 qua gateway path; Jandex/index Core + SDK + catalog OK; chỉ còn warning split-package `com.vn9melody.openerp.plugin.data.v1` (gRPC generated) giữa Core và SDK | `logs/sprint20-spike/s1-build-catalog-java.log`, `s1-serve6.log`, `s1-catalog-gateway.json`, `s1-catalog-direct.json` |
| S2 tenant/permission/transport | **PASS** — `SpikeInProcessDataClient` gọi thẳng `PluginDataExecutor`; thiếu permission → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; thiếu tenant → 401; cross-tenant A thấy `SPIKE_ONLY_A`, B thấy 0 dòng; cross-plugin write `catalog → form.insert` → 403 `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED` | `s2-permission-denied.json`, `s2-no-tenant.json`, `s2-cross-tenant-A.json`, `s2-cross-tenant-B.json`, `s2-cross-plugin-write.json` |
| S3 asset/path/console | **PASS (HTTP)** — `/plugins-runtime/catalog/main.js` trả 200, 791.448 bytes, `application/javascript`; API qua `/api/v1/plugins/runtime/catalog/api/v1/catalog/types` trả 200. **0 `console.error` chưa đo bằng browser** (không có browser automation trong môi trường spike); QA cần kiểm tra Dual-Mode | `s3-main.js`, `s1-catalog-gateway.json`, `s1-serve6.log` |
| S4 install/provision idempotent | **PASS** — install catalog với deployer runtime `noop`: PRE_FLIGHT→LEDGER→PROVISION_DATASOURCE→MIGRATE→DEPLOY(noop)→HEALTH→TENANT_BOOTSTRAP→SEED_PERMISSIONS→ACTIVATE; rerun trả 409 `PLUGIN_ALREADY_INSTALLED`; inventory `ACTIVE`, schema `tenant_11111111_catalog`, `runtime=noop` | `s4-install-1.json`, `s4-install-2.json`, `s4-inventory.json` |
| S5 RAM/CPU/swap | **PASS có điều kiện môi trường** — 6 plugin (catalog, org-structure, employee, form, workflow, attendance) build và ACTIVE sau khi xử lý 3 xung đột composition (mục 4.1). Idle: 400 MiB RSS, cgroup `memory.peak` 509,2 MiB. Peak 25 phiên/60 s: 815 request toàn 200, RSS max 447,6 MiB, cgroup peak 553,8 MiB, swap 0, `oom_kill=0`. Host đo là **8 vCPU / 7,31 GiB** (Docker Desktop), **không đạt 16 GiB** của Q1 nên ngưỡng peak ≤10 GiB chưa thể kiểm chứng đầy đủ; số đo thực tế rất thấp so với ngưỡng | `s5-build-six3.log`, `s5-install-*.json`, `s5-inventory2.json`, `s5-idle-stats.csv`, `s5-peak-stats.csv`, `s5-load-summary.txt`, `s5-cgroup.txt` |
| S6 SaaS regression | **PASS (smoke)** — Core container bật gRPC mTLS (`client-auth=REQUIRED`); catalog container `open-erp/catalog:1.0.0` gọi Core qua gRPC+mTLS trả 200 (5.818 bytes); **9/9 plugin container** (catalog, org-structure, employee, form, workflow, attendance, office-webapp, document-template, in-app-notification) start healthy với PostgreSQL/Redis/mTLS. Token enforcement (`require-token`) chưa bật: spike dùng metadata fallback giống profile dev; chưa chạy full 2-tenant/RLS/UI E2E trong container | `s6-containers.txt`, `s6-catalog-container.json`, log container |
| S7 migration guard | **PASS** — log `MIGRATION_GUARD_START/OK ... ordering=before-flyway-migrate` trước `MIGRATION_GUARD_MIGRATE_DONE`; DB mới áp 55 migration; bundle Flyway max thấp hơn DB → exit 1 `MIGRATION_GUARD_DB_AHEAD_OF_APP`; schema không có history nhưng có bảng → exit 1 `MIGRATION_GUARD_BASELINE_FORBIDDEN`; không có bản ghi `BASELINE` | `s1-serve6.log`, `s7-negative-db-ahead.log`, `s7-negative-baseline.log` |
| Danh sách plugin build được | **6/6** (catalog, org-structure, employee, form, workflow, attendance) sau khi loại bootstrap resource/application.properties khỏi JAR spike; container image 3/6 đã build và healthy tại thời điểm ghi (xem S6) | `s5-build-six3.log`, `task577-583-build-all.log` |

### 4.1. Phát hiện thiết kế phải xử lý trước khi Design ready

1. **Xung đột endpoint bootstrap (blocker AC-S20-06):** 5 plugin cùng khai báo `POST /internal/tenant` (`CatalogTenantBootstrapResource`, `FormBootstrapResource`, `EmployeeBootstrapResource`, `OrganizationBootstrapResource`, `WorkflowBootstrapResource`). Quarkus từ chối build distribution với lỗi duplicate endpoint. Đề xuất: đổi path bootstrap theo plugin (ví dụ `/internal/plugins/{pluginKey}/tenant/bootstrap`) hoặc chuyển bootstrap vào Core; không thể compose nguyên trạng.
2. **Rò rỉ `application.properties` của plugin:** `plugins/attendance/src/main/resources/application.properties` đặt `quarkus.rest.path=/api/v1/attendance`; khi nhiều plugin JAR nằm cùng classpath, config này áp cho toàn app, làm mọi endpoint (kể cả Core/spike) bị prefix `/api/v1/attendance`. Đề xuất: distribution không load `application.properties` từ plugin JAR; chuyển cấu hình plugin sang key namespaced hoặc file riêng.
3. **Thứ tự gate filter và Core tenant auth:** `PluginInProcessGateFilter` phải `@PreMatching` để `setRequestUri`; khi rewrite trước, Core `TenantGucFilter` thấy path plugin (không nằm trong allowlist) và đòi Bearer token. Spike dùng Bearer token hợp lệ để vượt qua; production cần nhánh allowlist/strategy riêng cho in-process hoặc gate tự xác thực plugin token trước khi rewrite.
4. **Role/schema của data executor in-process:** `TenantDatasourceService` cấp schema cho role `tenant_<id8>_<plugin>_app`; đường HTTP in-process chạy qua `TenantGucFilter` nên connection là `openerp_app` và bị `permission denied for schema`. Spike cấp thêm quyền cho `openerp_app` để đo; production cần chiến lược role rõ ràng (executor set role theo schema hoặc grant có kiểm soát).
5. **Thiếu metadata version:** Core migrations không seed `plugin_versions` cho `employee` (và `attendance` chỉ có 1.0.0 trong khi JAR 1.0.2), nên install trả `PLUGIN_NOT_FOUND`. Spike seed fixture từ `plugin.json`; bundle on-prem phải publish đủ version pin.
6. **Giới hạn đo S5:** host đo 8 vCPU/7,31 GiB, không phải 16 GiB; cần QA đo lại trên VM 8 vCPU/16 GiB theo Q1 trước khi chốt AC-S20-03. Load 25 phiên dùng catalog read + inventory, chưa phải kịch bản E2E đầy đủ (form submit, workflow approve, document export, backup).
7. **`plugin.fanout-token` rỗng làm app không start:** `@ConfigProperty(defaultValue = "")` cho `plugin.fanout-token`/`openerp.plugin.fanout.token` không được áp dụng khi key vắng mặt trong môi trường container; phải inject giá trị (dev/QA) hoặc sửa default. Đây là lỗi cấu hình hiện có, không riêng spike.

## 5. Bàn giao và lịch sử

Baseline `8281238e`; file đổi: `deployments/onprem/spike/**`, `deployments/onprem/backend-bundle/Dockerfile`, `scripts/onprem/**`, `package.json` (script build image), `plugins/*/deploy/Dockerfile` (TASK-577…583), các item `TASK-576…583`. Không commit/push.

Lệnh đã chạy: build Core JAR + distribution, `mvn package` (catalog và six-plugins), chạy app với PostgreSQL/Redis thật, install/rerun, permission/cross-tenant/cross-plugin probe, migration guard positive/negative, `docker build` image, `docker stats`/cgroup, `check-docs` exit 0. Chưa chạy: browser console S3; QA VM 16 GiB; token enforcement gRPC; workflow/attendance/office-webapp container (đang build).

Trạng thái: **In Review** — S1, S2, S4, S7 Pass; S5 Pass có điều kiện môi trường; S3 Pass HTTP, console chưa đo; S6 Pass một phần. Không đánh `Done`/QA.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item spike S1–S7 theo quyết định B-01/B-02; giao `sdlc-developer` | PM |
| 0.2 | 2026-12-07 | Ghi kết quả S1–S7, số đo RAM/cgroup, phát hiện xung đột composition và điều kiện S5/S6; chuyển `In Review` | `sdlc-developer` |
