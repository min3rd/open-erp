# TR-S20-001 — Báo cáo kiểm thử Sprint 20: One-click On-Premise (Single-Company Edition)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S20-001 / Test Report / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | **FAIL — QA sign-off withheld; 2 High mới (`BUG-320`, `BUG-321`) + `BUG-316` In Review; AC nền tảng VM/HTTPS/air-gap Blocked/Not Run** / **1.1** / 2026-12-08 |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` / Chưa review độc lập |
| Baseline | `develop` commit `8281238e5bdb049559d236278019f3ce7ca29fe2` + working tree Sprint 20 (D2 chưa commit; `git status` dirty; không commit/push trong phiên QA). Rebuild độc lập D2: Core lib + 9 plugin lib + `fast-jar` + image `openerp-backend-onprem:qa2` (base `eclipse-temurin:21-jre-jammy`, digest `sha256:af1b0093…`) |
| Môi trường | Windows 10 Pro 10.0.19045 (MINGW64), 8 CPU/15,1 GiB RAM; JDK Temurin 21.0.12.1, Maven 3.9.12, Node 24.15.0; Docker 29.6.2 + Compose v5.3.1. Dựng mới cho 1.1: PostgreSQL 16.16 `qa2-postgres`, Redis 7.2 `qa2-redis` (network `qa2-net`, credential do `install.mjs` sinh); image `openerp-web-onprem:1.0.0` |
| Tenant / tài khoản / role | DB sạch `openerp` trên `qa2-postgres`; tenant `qa2-company` (`de8c756a-…`), admin `admin@qa2.example` (`c6585098-…`, role `TENANT_ADMIN`, 96 permission); tenant system `00000000-…`; restore DB `openerp_restore_qa2`. Không dùng dữ liệu production. (1.0 dùng `qa-s20-a`/`qa-s20-b`, giữ lịch sử.) |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 20** |
| Test plan | [TP-S20-001](./01_TP-S20-001_sprint_20_test_plan.md) 1.1 |
| Đọc trước / đọc tiếp | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) 1.1; [ADR-S20-002](../05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) 1.1; [DES-ARCH-S20-001](../06_designs/architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) 1.1; [DES-ARCH-S20-002](../06_designs/architecture/02_DES-ARCH-S20-002_plugin_inprocess_runtime.md) 1.1; [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) 1.1; [DES-API-S20-001](../06_designs/api/01_DES-API-S20-001_first_run_health_diagnostics.md) 1.0; [DES-UI-S20-001](../06_designs/ui/01_DES-UI-S20-001_first_run_single_company.md) 1.0; `FEAT-65…70`, `TASK-584…595` / `REV-S20-001` (PM) |

> **Quy tắc bất biến:** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại/retest/sửa bug/bổ sung ảnh cập nhật **file này**, tăng version và giữ lịch sử; không tạo report thứ hai.

## 1. Tóm tắt và verdict

### 1.1. Retest D2 — TR 1.1 (2026-12-08)

QA retest độc lập D2 trên baseline thật **không dùng log của Developer**: rebuild Core lib + 9 plugin lib + distribution `fast-jar` + guard phân phối; dựng PostgreSQL 16 / Redis 7 mới (`qa2-net`) với credential do `install.mjs` sinh; build lại image backend `openerp-backend-onprem:qa2` (glibc); chạy prod với secret `*_FILE`, health, first-run, login Argon2, setup/context/support, gate Bearer/plugin-token, inventory, backup/restore, doctor, DB-ahead guard, offline bundle, compose config, check-docs, `web:build`.

**Kết quả: FAIL — sign-off withheld.** D2 đã sửa đúng 8/9 bug cũ (BUG-311/312/313/314/315/317/318/319 đều **Pass** độc lập). Nhưng retest phát hiện **2 lỗi High mới** chặn AC cốt lõi:

- **BUG-320 (High):** mật khẩu admin do installer sinh (`base64url`) có thể không có ký tự đặc biệt → `FirstRunBootstrap` fail `Password does not meet the policy`; cài một lệnh để lại DB chỉ có tenant `SYSTEM`, 0 user (flaky ~25%). Đây là lỗi thật đã quan sát, không phải suy đoán.
- **BUG-321 (High):** 4 plugin tùy chọn trong bundle (`attendance`, `document-template`, `in-app-notification`, `office-webapp`) ở `NOT_INSTALLED`; tenant admin install trả **500** do `PluginMigrationExecutor` lỗi `permission denied for schema tenant_<id>_<plugin>`; `setup/plugins/retry` không khắc phục.

`BUG-316` được xác nhận **enforcement/API Pass** (1 BUSINESS + 1 TENANT_ADMIN qua setup API, tenant thứ hai 403, personal 403, setup/context, support + audit, rerun idempotent/409) nhưng **giữ In Review** vì đường auto-bootstrap bị BUG-320 chặn và audit denial trước first-run thiếu (BUG-323). Thêm **BUG-322 (Medium)** preflight thiếu disk/port/clock/DNS.

Các AC phụ thuộc môi trường (VM Linux 8 vCPU/16 GiB, air-gap, HTTPS/domain, upgrade N-1→N, restore máy sạch, browser Desktop/Mobile, SaaS 9-plugin/2-tenant, 25 phiên) vẫn **Blocked/Not Run**, không Pass.

### 1.0 baseline (giữ lịch sử)

Lần chạy 1.0 (cùng baseline `8281238e` + working tree, trước D2) kết quả **FAIL**: 0 AC Pass; 2 Critical (`BUG-311`, `BUG-314`), 6 High (`BUG-312`, `BUG-313`, `BUG-315`, `BUG-316`, `BUG-318`, `BUG-319`), 1 Medium (`BUG-317`) mở. Toàn bộ actual/expected 1.0 được giữ ở mục 4 và lịch sử mục 10.

| Kết quả (1.1) | Giá trị |
| :--- | :--- |
| Tổng số flow | 10 |
| Pass / Fail / Blocked / Not Run (flow) | 3 / 4 / 3 / 0 (Pass: F-01/F-06/F-08; Fail: F-03/F-04/F-05/F-09; Blocked: F-02/F-07/F-10) |
| AC Pass / Fail / Blocked / Not Run | 0 / 4 / 6 / 2 (Fail: 01/04/06/12; Blocked: 02/05/07/08/09/11; Not Run: 03/10) |
| Critical mở | 0 (BUG-311/314 đã Done (QA)) |
| High mở | 3 (`BUG-320`, `BUG-321` mới; `BUG-316` In Review) |
| Medium mở | 1 (`BUG-322` mới) |
| Low mở | 1 (`BUG-323` mới) |
| Baseline/build đã kiểm | `8281238e` + working tree D2; rebuild Core + 9 plugin + `fast-jar`; guard OK; image `openerp-backend-onprem:qa2` (glibc) / `openerp-web-onprem:1.0.0`; `web:build` exit 0 |

## 2. Phạm vi và truy vết AC

| AC | Business flow | Kịch bản/TC | Kết quả 1.1 (retest D2) | Bằng chứng 1.1 |
| :--- | :--- | :--- | :--- | :--- |
| AC-S20-01 | F-05 Installer/compose/secret | TC-01 | **Fail** — preflight chỉ kiểm OS/arch/docker/compose/RAM/domain/email; thiếu disk/port/clock/DNS (BUG-322); installer vẫn chỉ render config, chưa có một lệnh start/health/first-run; VM Linux Not Run | `logs/s20qa2/installer-preflight.log`, `installer.out`, `compose-config.yml`; BUG-322 |
| AC-S20-02 | F-02 Runtime, F-03 first-run | TC-02/TC-03/TC-15 | **Blocked** — compose `config` đúng 4 service (backend/postgres/redis/web), 0 Kafka/Mongo/MinIO/PgBouncer/ClamAV/registry; backend `/q/health/ready` **200**, `Database connections read=<default>=UP`, Redis `PONG`; chưa chạy cả stack compose trên VM và chưa đo ổn định ≥10 phút theo cấu hình chuẩn | `logs/s20qa2/health-ready.json`, `compose-config.yml` |
| AC-S20-03 | F-10 Linux VM 8 vCPU/16 GiB | TC-04 | **Not Run** — host Windows 8 CPU/15,1 GiB; không chạy 25 phiên/đo RSS | — |
| AC-S20-04 | F-03 First-run + login + empty state | TC-05/TC-15 | **Fail** — setup API tạo đúng 1 BUSINESS + 1 TENANT_ADMIN, login Argon2 200, rerun idempotent/409 Pass; **nhưng auto-bootstrap từ mật khẩu installer FAIL (BUG-320)**, DB sạch để lại 1 SYSTEM/0 user; empty state UI Blocked (no browser) | `logs/s20qa2/first-run.json`, `login.json`, `first-run-same.json`, `first-run-conflict.json`, SQL; BUG-320 |
| AC-S20-05 | F-03 Single-company, F-04 RLS | TC-06/TC-14 | **Blocked** — register business 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`, personal 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED`; context `single_company=true`; support enable/409/disable + audit Pass; sau first-run denial có audit; **trước** first-run denial chưa audit (BUG-323); RLS bật 10 bảng/tenant_id giữ; cross-tenant A/B + UI switcher ẩn Not Run | `logs/s20qa2/reg-business.json`, `reg-personal.json`, `support-*.json`, `compose-config.yml`, SQL `pg_class`/`platform_audit_logs`; BUG-323 |
| AC-S20-06 | F-04 In-process plugin/gate | TC-07 | **Fail** — inventory 9 plugin in-process, asset `main.js` 796.599 byte, catalog types Bearer 200/no-token 401/plugin-token 200; **4/9 plugin tùy chọn `NOT_INSTALLED`, install trả 500 do migration permission (BUG-321)**; catalog CRUD/form/workflow E2E + UI plugin smoke Not Run | `logs/s20qa2/inventory.json`, `catalog-bearer.json`, `catalog-notoken.json`, `catalog-plugintoken.json`, `asset-main.js`, `att-install.json`; BUG-321 |
| AC-S20-07 | F-05 Secret/artifact | TC-08/TC-16 | **Blocked** — artifact sạch: 0 `*.pem`, 0 dev/default secret, guard positive/negative đúng; installer 14 secret (`plugin/master.key`, setup token, backup passphrase...), `.env` không chứa giá trị; `*_FILE` chạy, `docker inspect` 0 plaintext, JVM UID 10001. File mode 0600/owner root trên Linux + rotate rehearsal **Not Run** (Windows) | `logs/s20qa2/build-manifest.log`, `app-application.properties`, `installer/install-summary.json`, `.env`, `health-ready.json`, docker inspect/UID |
| AC-S20-08 | F-05 Proxy/TLS | TC-09 | **Blocked** — template proxy render (301/TLS/headers/block internal); không có VM/domain/browser để test HTTPS, cert chain, renew; Let's Encrypt chưa có job | `logs/s20qa2/installer/proxy/nginx.conf` |
| AC-S20-09 | F-07 Backup/restore | TC-10 | **Blocked** — backup `.enc` 854.160 byte, verify `files=2 app=1.0.0 flyway=10.3.3`; tamper exit 1; restore DB tách `openerp_restore_qa2` = 2 tenant/1 user/10.3.3; restore máy sạch ≤30 phút **Not Run** | `logs/s20qa2/backup.log`, `verify.log`, `verify-tamper.log`, `restore.log` |
| AC-S20-10 | F-07 Upgrade/rollback/guard | TC-11 | **Not Run** — DB-ahead guard Pass (DB `10.3.3` vs bundle `10.2.0` → exit 60); chưa có bundle N-1/N, chưa chạy upgrade/rollback/RTO | `logs/s20qa2/upgrade-dbahead.log` |
| AC-S20-11 | F-06 Offline bundle | TC-12 | **Blocked** — 5 image + manifest + SHA256SUMS, 383 MB < 8 GiB, verify OK, tamper/missing exit 20; cài air-gapped ≤20 phút Not Run | `logs/s20qa2/bundle-save.log`, `bundle-verify.log`, `bundle-tamper.log`, `bundle-missing.log` |
| AC-S20-12 | F-09 SaaS regression, F-04 RLS, docs/doctor | TC-13/TC-14 | **Fail** — doctor `flyway=10.3.3`, 1.139 byte, che secret; deployment guide + operator runbook + first-run user guide tồn tại; `check-docs` exit 0; không H2. **Nhưng** SaaS 9 plugin/2 tenant/UI E2E Not Run; user guide first-run **chưa có ảnh**; full backend suite Not Run | `logs/s20qa2/doctor.json`, `check-docs` output; `docs/07_deployment_guides/onpremise_deployment_guide.md`, `docs/06_user_guides/sprint_20_first_run_user_guide.md` |

Chỉ ghi Pass khi có baseline, actual/expected và log tương ứng. Not Run/Blocked không thay Pass.

## 3. Môi trường, baseline và dữ liệu

- **Baseline:** `develop` `8281238e5bdb049559d236278019f3ce7ca29fe2` (2026-12-07 14:57 +0700) + working tree Sprint 20 chưa commit; `git status` dirty; không commit/push trong phiên QA.
- **Hạ tầng thật:** PostgreSQL 16.16 container `openerp-onprem-postgres` (healthy, `5432/tcp`, network `openerp-onprem`); Redis 7.2 container `openerp-onprem-redis` (`PING` → `PONG`). Không dùng H2/in-memory (grep `pom.xml` = 0). Không bật Kafka/MongoDB/MinIO/read-replica/PgBouncer/ClamAV.
- **Dữ liệu:** DB sạch `openerp_qa_s20c` drop/create; Flyway 55 migration → `10.2.1`; tenant system seed; tenant A/B tạo qua `register/business`; type `QA_S20_PROBE_A` trong schema tenant A. DB `openerp_qa_s20d` cho crash test Alpine.
- **Công cụ/lệnh:** `mvn -f src/backend/pom.xml install -DskipTests`; `mvn -f plugins/pom.xml install -DskipTests`; `mvn -f deployments/onprem/backend-bundle/pom.xml clean package -DskipTests -Dquarkus.package.type=fast-jar`; `node scripts/onprem/check-plugin-jar.mjs`; `docker build`; `docker run`; `curl`; `docker exec … psql`; `node scripts/onprem/{install,bundle-images,backup,doctor}.mjs`; `mvn -f src/backend/pom.xml test -Dtest=AccountTenantIsolationApiTest`.
- **Giới hạn môi trường:** không có VM Linux sạch, air-gapped, domain/TLS, 25 phiên đồng thời, 9 plugin container SaaS, bundle N-1; không có browser automation. Vì vậy phần UI được ghi `Blocked`, không chụp ảnh giả.

### 3.1. Retest D2 — môi trường và lệnh (TR 1.1, 2026-12-08)

- **Baseline:** `8281238e` + working tree D2 (chưa commit). Rebuild độc lập, không dùng log Developer.
- **Hạ tầng mới:** `docker network create qa2-net`; `qa2-postgres` (PostgreSQL 16.16, DB `openerp`, user `openerp`, password = `secrets/db/password`); `qa2-redis` (Redis 7.2, `--requirepass` = `secrets/redis/password`); `qa2-backend` (`openerp-backend-onprem:qa2`, port host `18080→8080`, secrets mount `/deploy/secrets:ro`).
- **Secret:** `node scripts/onprem/install.mjs --skip-preflight --domain=erp.qa2.example --email=admin@qa2.example --company="QA2 Company" --out=logs/s20qa2/installer` → 14 secret khai báo (+6 TLS).
- **Lệnh chính:** build Core/9 plugin/`fast-jar` (mvn trực tiếp do `build-backend-bundle.mjs` dùng `spawnSync('mvn')` không tìm thấy `mvn.cmd` trên Windows; sau đó `node scripts/onprem/build-backend-bundle.mjs --skip-build` để sanitize + guard + manifest); `docker build`; `curl`; `docker exec psql`; `node scripts/onprem/{install,bundle-images,backup,doctor,upgrade}.mjs`; `npm run web:build`; `check-docs`.
- **Giới hạn vẫn còn:** không VM Linux, air-gap, domain/TLS, browser automation, bundle N-1, 25 phiên, SaaS 9-plugin/2-tenant. Các phần này `Blocked`/`Not Run`.

## 4. Kiểm thử theo luồng sử dụng (1.0 baseline — lịch sử)

> Actual/expected dưới đây là lần chạy 1.0 (trước D2). Kết quả retest D2 ở mục 4A; các kết quả 1.0 được giữ nguyên để đối chiếu.

### F-01 — Build và đóng gói artifact on-prem

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Developer/QA / tạo Core lib + 9 plugin lib + một distribution Quarkus + image backend/web |
| Tiền điều kiện | JDK 21, Maven 3.9.12, Docker 29.6.2; source baseline `8281238e` + working tree |
| AC liên quan | AC-S20-06, AC-S20-07, AC-S20-12 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml install -DskipTests` | BUILD SUCCESS, `openerp-backend-1.0.0-SNAPSHOT-lib.jar` | Exit 0; lib JAR có Jandex; log BUILD SUCCESS | Pass |
| 2 | `mvn -f plugins/pom.xml install -DskipTests` | 9 plugin + SDK lib JAR, exit 0 | Exit 0; 10 `*-lib.jar` (9 plugin + SDK) | Pass |
| 3 | `mvn -f deployments/onprem/backend-bundle/pom.xml clean package -DskipTests -Dquarkus.package.type=fast-jar` | Distribution `fast-jar`, Quarkus augmentation hoàn tất | Exit 0; `target/quarkus-app/`; warning split-package Core/SDK (đã biết) | Pass |
| 4 | `node scripts/onprem/check-plugin-jar.mjs plugins/*/target/*-lib.jar` | Guard OK 10 JAR | `check-plugin-jar: OK (10 JARs)` exit 0 | Pass |
| 5 | `node scripts/onprem/check-plugin-jar-negative.mjs` | Guard exit 1 và liệt kê vi phạm | Exit 1; 4 vi phạm `application.properties`, `quarkus.http.port`, `plugin.key`, `quarkus.rest.path` | Pass |
| 6 | `docker build -f deployments/onprem/backend-bundle/Dockerfile …` và web Dockerfile | Image backend/web build được | Exit 0; backend 556 MB digest `sha256:e1387033…`; web 80 MB digest `sha256:f8db8a38…` | Pass |

**Bằng chứng:** `logs/sprint20-qa/build-backend.log`, `build-plugins.log`, `build-bundle.log`, `guard.log`, `docker-build-backend.log`, `docker-build-web.log`; `logs/sprint20-onprem/onprem-bundle.json` (9 plugin, `jar_sha256`/`manifest_sha256`/`migrations_sha256`).

### F-02 — Runtime in-process trên PostgreSQL/Redis thật, health và restart

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA/Operator / backend bundle start, seed 9 plugin, health 200, inventory, restart idempotent |
| Tiền điều kiện | DB `openerp_qa_s20c` sạch; Redis thật; image `openerp-backend-onprem:1.0.0`; secrets mount; `QUARKUS_PROFILE=prod` |
| AC liên quan | AC-S20-02, AC-S20-06, AC-S20-12 |
| Kết quả | **Fail** — health mặc định 503 (BUG-315); image Alpine crash khi password hashing (BUG-314) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Start image prod với primary datasource + read datasource trỏ cùng PostgreSQL, Redis, JWT/AES secrets | App start, `/q/health/ready` 200 | Cold start 25,5 s + Flyway 55 migration; lần start có read DS 7,2 s; health 200 sau 8 s; gRPC/Redis/DB read+default UP | Pass |
| 2 | Start đúng compose mặc định (chỉ primary datasource) | Health 200 | Health **503**; check `Database connections` read DOWN `localhost:5432 refused`; `<default>` UP | **Fail** (BUG-315) |
| 3 | Kiểm seeder | `PLUGIN_CATALOG_SEED_OK plugins=9` | Log đúng `bundle=1.0.0 plugins=9 core=1.0.0` | Pass |
| 4 | `GET /api/v1/plugins/inprocess/inventory` với Bearer admin | 200, 9 item | 200; 9 item (catalog/employee/form/org-structure/workflow ACTIVE; 4 plugin còn lại NOT_INSTALLED) | Pass |
| 5 | Restart container, đếm `plugin_catalog`/`plugin_versions`/`tenants`/`tenant_plugins` | Số không đổi, health 200 | Trước 13/11/3/20; sau 13/11/3/20; health 200 sau 10 s | Pass |
| 6 | Start/register trên image Alpine production | Register/login không làm sập JVM | `POST /auth/register/business` → empty reply, exit 139, SIGSEGV JNA/Argon2 | **Fail** (BUG-314) |

**Bằng chứng:** `logs/sprint20-qa/health-ready-503.json`; `hs_err_pid1.log`; `inventory-A2.json`; log restart (đếm DB trước/sau 13/11/3/20); `logs/sprint20-onprem/backend*.log` (developer log, đối chiếu).

### F-03 — First-run single-company, đăng ký tenant và đăng nhập

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Chủ công ty / cài xong có đúng 1 tenant + 1 admin, đăng nhập, tenant thứ hai bị chặn |
| Tiền điều kiện | DB sạch `openerp_qa_s20c`; `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`; image diagnostic glibc để tách lỗi Alpine |
| AC liên quan | AC-S20-04, AC-S20-05, AC-S20-12 |
| Kết quả | **Fail** — không seed first-run; đăng ký thứ hai 201; setup API thiếu; Alpine crash |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Sau migrate DB sạch, đếm tenant/user | 1 tenant BUSINESS + 1 TENANT_ADMIN | Chỉ `system` / `SYSTEM` / `ACTIVE`; không có BUSINESS/admin | **Fail** |
| 2 | `GET /api/v1/setup/status` | 200 + state first-run | 401 `UNAUTHORIZED` (endpoint không có/auth filter chặn) | **Fail** |
| 3 | `GET /api/v1/deployment/context` với Bearer admin | 200 + mode `SINGLE_COMPANY` | 404 | **Fail** |
| 4 | `POST /api/v1/auth/register/business` tenant A | Nếu first-run đã seed: từ chối; nếu chưa seed: tạo đúng 1 | 201, tenant A `qa-s20-a`; DB có system + A | Fail |
| 5 | `POST /api/v1/auth/register/business` tenant B | Bị từ chối bằng mã nghiệp vụ + audit | 201, tenant B `qa-s20-b`; DB có system + A + B | **Fail** (BUG-316) |
| 6 | Login admin A trên image glibc | 200 + access token | 200 `AUTH_LOGIN_SUCCESS`; token có 96 permission gồm `catalog:item:read` | Pass (chỉ glibc) |
| 7 | Register trên image Alpine production | 201, container sống | Empty reply, exit 139, SIGSEGV Argon2/JNA | **Fail** (BUG-314) |
| 8 | Empty state/dashboard Desktop/Mobile | Empty state rõ, 0 console.error | Không có UI first-run/single-company (FEAT-67 Blocked) | Blocked |

**Bằng chứng:** `logs/sprint20-qa/reg-A.out`, `reg-B.out`, `login-A.out`, `login-B.out`, `setup-status.out`, `deploy-context.out`, `register-glibc.out`, `hs_err_pid1.log`; SQL `tenants`.

### F-04 — Plugin in-process, gate và cô lập tenant

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Tenant admin / dùng plugin in-process, asset, catalog, không thấy dữ liệu tenant khác |
| Tiền điều kiện | Tenant A/B; plugin session token; DB thật; type probe A |
| AC liên quan | AC-S20-05, AC-S20-06, AC-S20-12 |
| Kết quả | **Fail** — Bearer bị 403 (BUG-317); full CRUD/form/workflow Not Run; RLS probe Pass |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GET /api/v1/plugins/runtime/catalog/main.js` anonymous | 200 asset | 200, 796.599 byte; `Content-Type application/javascript` | Pass |
| 2 | `GET /api/v1/plugins/runtime/unknown/main.js` | 404 | 404 | Pass |
| 3 | `GET /api/v1/plugins/inprocess/inventory` no token | 401 | 401 `UNAUTHORIZED` | Pass |
| 4 | `POST /api/v1/plugins/session-token` body `{"plugin_key":"catalog"}` với Bearer A | 200 + plugin_token 96 permission | 200 `PLUGIN_RUNTIME_SESSION_ISSUED` | Pass |
| 5 | Catalog types với plugin_token A | 200 | 200 `CATALOG_TYPE_FETCH_SUCCESS` | Pass |
| 6 | Catalog types với Bearer A (cùng token có `catalog:item:read`) | 200 | **403** `IAM_PERMISSION_DENIED_FUNCTIONAL` | **Fail** (BUG-317) |
| 7 | Tạo type `QA_S20_PROBE_A` trong A | 201 | 201 `CATALOG_TYPE_CREATED_SUCCESS` | Pass |
| 8 | Query tenant A/B và role | A=1, B=0; `SET LOCAL ROLE` 1; `openerp_app` USAGE f | A=1; B=0; role query 1; USAGE `f` | Pass |
| 9 | Full catalog CRUD + form submit + workflow approve E2E (Desktop/Mobile) | Pass end-to-end | Chưa chạy đủ; form/workflow chưa test; UI plugin chưa mở | Not Run |

**Bằng chứng:** `logs/sprint20-qa/asset-catalog-main.js`, `inventory-A2.json`, `session-token-A.json`, `catalog-types-A.out`, `catalog-types-A2.out`, `catalog-types-A3.out`, `catalog-types-B.json`, `create-type-A.out`; SQL role/probe output.

### F-05 — Installer, compose, secret và cấu hình production

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Operator / một lệnh render cấu hình, secret đúng, compose start được |
| Tiền điều kiện | Windows Git Bash (preflight negative); secrets out dir; compose file |
| AC liên quan | AC-S20-01, AC-S20-07, AC-S20-08 |
| Kết quả | **Fail** — preflight/secret/render Pass; prod start với `*_FILE` fail; artifact còn secret dev; HTTPS runtime Blocked |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `node scripts/onprem/install.mjs` trên Windows, không domain | Exit 10, mã lỗi rõ | Exit 10; `UNSUPPORTED_OS`, `DOMAIN_REQUIRED`; không kiểm disk/port/clock/DNS/tool | Fail (thiếu kiểm) |
| 2 | `install.mjs --skip-preflight --domain=… --email=… --company=…` | Sinh secret, render `.env`/proxy, exit 0 | Exit 0; 11 secret files + mTLS CA/server/client; `.env` mode 0600 (Linux) / 644 trên Windows; proxy `server_name`, 301, block internal | Pass |
| 3 | Quét denylist trên output | Không có `openerp_dev_password`, `openerp_redis_password`, `changeit`, `dev-fanout-token`, `openerp-doctpl-dev-`, `openerp/openerp` | 0 occurrence | Pass |
| 4 | Rerun `--resume`, so SHA-256 secret | Không đổi secret/không trùng | `SECRETS_UNCHANGED=YES` | Pass |
| 5 | `docker compose --env-file … -f deployments/onprem/docker-compose.onprem.yml config` | Exit 0; 4 service; không dịch vụ nặng/plugin | Exit 0; backend/postgres/redis/web; không Kafka/Mongo/MinIO/PgBouncer/ClamAV/registry/plugin | Pass |
| 6 | Start backend prod với đúng biến compose `*_FILE` | Start, health 200 | Exit 1: `Failed to load config value ... openerp.security.aes-key`, `plugin.fanout-token` | **Fail** (BUG-313) |
| 7 | Kiểm artifact AC-S20-07 | Không private key/default secret | `privateKey.pem` (sha256 `4fbbc02d…`) và `publicKey.pem` trong app jar; 4 `openerp_dev_password`, 2 `openerp_redis_password`, AES/plugin-master/MinIO dev | **Fail** (BUG-311/312/318) |
| 8 | HTTPS/TLS/redirect/cert/renew trên browser | HTTPS mặc định, 301, TLS ≥1.2, X-Forwarded-* | Chưa chạy; template render Pass; Let's Encrypt chưa có job | Blocked |

**Bằng chứng:** `logs/sprint20-qa/installer-preflight.out`, `installer-render.out`, `installer-resume.out`, `secrets-before.txt`/`secrets-after.txt`, `compose-config.yml`, `openerp-qa-fileenv` log; SHA-256/`unzip -p` counts.

### F-06 — Bundle offline 5 image

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Operator / tạo bundle `docker save` + manifest + SHA-256, verify trước load |
| Tiền điều kiện | Image backend/web/proxy/postgres/redis có trong daemon |
| AC liên quan | AC-S20-11 |
| Kết quả | **Pass** (cơ chế bundle); AC-S20-11 **Blocked** vì cài air-gapped chưa chạy |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `node scripts/onprem/bundle-images.mjs --out=logs/sprint20-qa/bundle` | 5 image + manifest + SHA256SUMS + VERSION | Exit 0; 5/5; 361 MB (< 8 GiB); `image_count=5` | Pass |
| 2 | `--verify` | VERIFY_OK 5 image | Exit 0 `bundle: VERIFY_OK images=5` | Pass |
| 3 | Sửa 1 byte `image-redis.tar` rồi verify | Fail trước load, exit 20, đúng image | Exit 20 `CHECKSUM_MISMATCH image-redis.tar` | Pass |
| 4 | Ẩn `image-proxy.tar` rồi verify | Exit 20, báo thiếu image | Exit 20 `MISSING_FILE image-proxy.tar` | Pass |
| 5 | Cài trên máy không Internet ≤20 phút | Healthcheck Pass, không outbound | Không có VM air-gapped | Not Run |

**Bằng chứng:** `logs/sprint20-qa/bundle-save.log`, `bundle-tamper.out`, `bundle-missing.out`, `bundle/manifest.json`, `bundle/SHA256SUMS`.

### F-07 — Backup, restore guard, doctor và upgrade

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Operator / backup mã hóa có checksum, verify/tamper fail-closed, doctor chẩn đoán, upgrade có rollback |
| Tiền điều kiện | DB `openerp_qa_s20c`; volume `openerp-onprem-storage`; passphrase file; compose file |
| AC liên quan | AC-S20-09, AC-S20-10, AC-S20-12 |
| Kết quả | **Blocked** — backup/verify/tamper/doctor Pass; restore máy sạch và upgrade N-1→N Not Run |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `backup.mjs backup --out=… --passphrase-file=… --secrets-dir=…` | Archive `.enc`, exit 0 sau verify | Exit 0; archive 851.776 byte; sha256 `36e84f71…` | Pass |
| 2 | `backup.mjs verify` | OK, manifest files/app/flyway | `verify: OK files=3 app=1.0.0 flyway=10.2.1` | Pass |
| 3 | Sửa 1 byte archive rồi verify | Exit 1 trước ghi đè | Exit 1; `gzip invalid`, `tar` fail | Pass |
| 4 | `restore` không `--confirm` | Exit 1 `CONFIRMATION_REQUIRED` | Exit 1 | Pass |
| 5 | `restore` archive tamper `--confirm` | Exit 1, không partial overwrite | Exit 1; DB tenants vẫn 2 | Pass |
| 6 | Restore trên máy sạch ≤30 phút + health/data check | Pass | Không có VM sạch; chưa chạy | Not Run |
| 7 | `doctor.mjs --bundle=…` | Exit 0, ≤10 MB, che secret/PII, flyway đúng | Exit 0; 1.304 byte; không secret; `memory`/`flyway` lỗi môi trường Windows/DB mặc định; khi trỏ DB QA báo `flyway=9.1.0` thay vì `10.2.1` (BUG-319); chưa chứng minh lọc PII | Fail một phần |
| 8 | `upgrade.mjs` N-1→N + rollback + guard | Backup bắt buộc, health, rollback, DB-ahead reject | Skeleton; không có bundle N-1/N; chưa chạy; guard dùng max(version) chuỗi (BUG-319) | Not Run |

**Bằng chứng:** `logs/sprint20-qa/backup.log`, `verify-tamper.out`, `restore-noconfirm.out`, `restore-tamper.out`, `doctor.json`, `doctor-qa-db.json`, `migration-version-evidence.log`, `backup-passphrase.txt` (không chứa giá trị trong TR).

### F-08 — Web artifact tĩnh

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Operator / web shell serve SPA + proxy API |
| Tiền điều kiện | Image `openerp-web-onprem:1.0.0`; backend service alias `backend` |
| AC liên quan | AC-S20-02, AC-S20-12 |
| Kết quả | **Pass** (static/proxy smoke); UI Desktop/Mobile thuộc F-03/F-04/F-10, Not Run/Blocked |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GET /healthz` | 200 `ok` | 200 | Pass |
| 2 | `GET /` | 200 HTML shell | 200, 13.578 byte, `<title>Open-ERP</title>` | Pass |
| 3 | `GET /api/v1/plugins/runtime/catalog/main.js` qua web | 200 asset | 200 | Pass |

**Bằng chứng:** `logs/sprint20-qa/web-index.html`; web container log. UI Desktop/Mobile không thuộc flow tĩnh này; xem F-03/F-04/F-10 và mục 8.

### F-09 — SaaS regression 9 plugin và backend test

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA / xác nhận SAAS không hồi quy, 9 plugin container, 2 tenant RLS |
| Tiền điều kiện | Stack SaaS (Core, gateway, 9 plugin container, registry/certs), 2 tenant |
| AC liên quan | AC-S20-12 |
| Kết quả | **Not Run** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Kiểm 9 `plugins/*/deploy/Dockerfile` và image plugin | 9/9 có Dockerfile + image | 9/9 Dockerfile; 9 image plugin tồn tại | Pass (định nghĩa) |
| 2 | Chạy SaaS 9 plugin + 2 tenant + platform admin E2E | Pass | Stack SaaS không chạy trong phiên; container cũ exited | Not Run |
| 3 | SaaS plugin-container RLS/UI E2E | Pass | Không chạy | Not Run |
| 4 | Backend targeted tenant isolation trên `openerp_test`/Redis | 4/4 Pass, không H2 | `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` | Pass |
| 5 | Full backend suite | BUILD SUCCESS | Không chạy full suite trong phiên (ưu tiên on-prem runtime) | Not Run |
| 6 | H2 scan | 0 dependency/classpath | 0 `h2database`/`<artifactId>h2</artifactId>` trong pom | Pass |
| 7 | `check-docs` | Exit 0 | Exit 0, 0 error (51 file, 235 link, 615 item) | Pass |
| 8 | Deployment guide/operator runbook/user guide first-run | Có file + ảnh, link đúng | Không có file on-prem; user guide first-run không có | **Fail** |

**Bằng chứng:** `logs/sprint20-qa/backend-test-isolation.log`; surefire report `AccountTenantIsolationApiTest` 4/4; `check-docs` output; `ls docs/07_deployment_guides`/`docs/06_user_guides`.

### F-10 — VM Linux 8 vCPU/16 GiB, air-gap, HTTPS, upgrade, restore

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA/Khách / nghiệm thu đúng cấu hình Q1/Q5/Q6 |
| Tiền điều kiện | VM Linux sạch 8 vCPU/16 GiB/160 GB, Docker ≥24/Compose ≥2.20, domain/TLS, bundle N-1/N, máy air-gapped |
| AC liên quan | AC-S20-01, AC-S20-03, AC-S20-08, AC-S20-10, AC-S20-11 |
| Kết quả | **Blocked** — môi trường không có VM Linux/domain/air-gap/N-1 |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Cài một lệnh trên VM Linux sạch online ≤15 phút | Exit 0, in URL/email | Không có VM Linux; host Windows 10 | Not Run |
| 2 | Đo idle/peak RAM, container, disk, swap 25 phiên | Idle ≤4 GiB, peak ≤10 GiB, swap ≤1 GiB | Không có cấu hình chuẩn; chỉ quan sát backend ~648 MiB trên host (không dùng nghiệm thu) | Not Run |
| 3 | HTTPS/domain/redirect/cert/renew | HTTPS mặc định, 301, TLS ≥1.2 | Không có domain/VM/browser | Blocked |
| 4 | Air-gapped install ≤20 phút | Health Pass, không outbound | Không có máy air-gapped | Blocked |
| 5 | Upgrade N-1→N + rollback + restore máy sạch | Pass, RTO ≤30 phút | Không có bundle N-1/N/VM | Not Run |

**Bằng chứng:** không có; ghi rõ giới hạn môi trường. Không đánh Pass cho các AC này.

## 4A. Retest D2 (TR 1.1) — actual/expected theo flow

Bảng dưới tóm tắt lần chạy lại độc lập 1.1; actual/expected 1.0 giữ nguyên ở mục 4 (lịch sử).

| Flow | Bước chính 1.1 | Kỳ vọng | Thực tế 1.1 | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| F-01 Build/đóng gói | Core lib + 9 plugin lib + `fast-jar` + guard + image | Build sạch, guard positive OK/negative exit 1, image glibc | Core exit 0; plugins 10 lib; bundle exit 0; guard `OK`; negative exit 1 (PEM + `openerp_dev_password`); image `openerp-backend-onprem:qa2` 669 MB | **Pass** |
| F-02 Runtime/health | Start prod với `*_FILE`, DB/Redis thật; inventory; restart | Health 200, read UP, 9 plugin, restart không trùng | Health 200 (`read=<default>=UP`, Redis `PONG`, gRPC UP), 0 `localhost:5432`; inventory 9; quan sát 11 phút healthy; **chưa chạy cả stack compose trên VM/đo ≥10 phút theo AC** | **Blocked** |
| F-03 First-run/login | Installer auto-bootstrap; setup API; login; rerun; empty state | 1 BUSINESS + 1 TENANT_ADMIN; login; rerun idempotent/409; empty state | Auto-bootstrap **FAIL** `Password does not meet the policy` (BUG-320); setup API 200 tạo 1/1; login 200 (Argon2, 96 perm); rerun same 200/`already_completed`, khác 409; empty state UI Blocked | **Fail** |
| F-04 Plugin in-process/gate | Asset; inventory; catalog Bearer/no-token/plugin-token; install plugin tùy chọn; cross-tenant | 9 in-process, gate đúng, 9 ACTIVE, E2E | Asset 200 796.599 B; Bearer 200, no-token 401, plugin-token 200; **4/9 NOT_INSTALLED, install 500** (BUG-321); cross-tenant A/B Not Run | **Fail** |
| F-05 Installer/compose/secret | Preflight; 14 secret; `.env`; compose config; artifact scan; `docker inspect` | Preflight fail rõ; secret đủ; không default; 4 service; 0 plaintext | Preflight exit 10 (`UNSUPPORTED_OS`), thiếu disk/port/clock/DNS (BUG-322); 14 secret (+6 TLS), `.env` 0 giá trị; compose 4 service; artifact 0 PEM/0 default; inspect 0 plaintext; UID 10001; HTTPS Blocked | **Fail** (artifact/secret/compose Pass; preflight thiếu + HTTPS Blocked) |
| F-06 Offline bundle | Save 5 image; verify; tamper; missing | ≤8 GiB; fail-closed | 5 image 383 MB; verify OK; tamper exit 20 (`CHECKSUM_MISMATCH`); missing exit 20 (`MISSING_FILE`); air-gapped Not Run | **Pass (cơ chế)** |
| F-07 Backup/restore/doctor/upgrade | Backup; verify; tamper; restore DB tách; doctor; DB-ahead | Encrypted + verify; tamper fail; restore; doctor 10.3.3; exit 60 | Backup `.enc` 854.160 B; verify `files=2 app=1.0.0 flyway=10.3.3`; tamper exit 1; restore `openerp_restore_qa2` 2 tenant/1 user/10.3.3; doctor `flyway=10.3.3` 1.139 B che secret; DB-ahead exit 60; **restore máy sạch/upgrade N-1 Not Run** | **Blocked** |
| F-08 Web artifact | `web:build`; web shell/proxy (1.0) | Build exit 0; serve SPA | `web:build` exit 0, 58 JS chunk (warning budget 899 kB); web shell đã Pass 1.0 | **Pass (build)** |
| F-09 Docs/doctor/check-docs | deployment guide, runbook, user guide, check-docs | Đủ docs, check-docs Pass, doctor che secret | Deployment guide + runbook + first-run user guide tồn tại; check-docs exit 0 (52 file/249 link/615 item); doctor che secret; **user guide chưa có ảnh**; SaaS E2E Not Run | **Fail (docs ảnh/SaaS)** |
| F-10 VM Linux/air-gap/HTTPS/upgrade | Cài VM, đo RAM, HTTPS, air-gap, N-1 | Pass theo Q1/Q5 | Không có VM/domain/air-gap/bundle N-1; Not Run | **Blocked** |

## 5. Defect phát hiện

| ID | Severity | Mô tả | Kết quả retest 1.1 (actual) | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [BUG-311](../07_items/BUG-311_onprem_bundle_embeds_jwt_private_key.md) | **Critical** | Bundle nhúng JWT private key dev | Distribution/build sạch: 0 `*.pem`/entry PEM trong mọi JAR; guard OK, negative exit 1 | **Done (QA)** |
| [BUG-312](../07_items/BUG-312_onprem_bundle_default_db_redis_passwords.md) | **High** | Config bundle còn mật khẩu DB/Redis default | App jar: 0 `openerp_dev_password`/`openerp_redis_password`; `*_FILE` + health 200; inspect 0 plaintext | **Done (QA)** |
| [BUG-313](../07_items/BUG-313_onprem_compose_file_secrets_not_read.md) | **High** | Compose dùng `*_FILE` nhưng backend không đọc; prod fail-start | Entrypoint stage `*_FILE`; start prod + DB/Redis thật → health 200; thiếu AES → exit 78 | **Done (QA)** |
| [BUG-314](../07_items/BUG-314_onprem_alpine_argon2_jvm_crash.md) | **Critical** | Image Alpine SIGSEGV khi băm Argon2 | Base glibc; first-run + login Argon2 → 200; PID 1 UID 10001; không restart | **Done (QA)** |
| [BUG-315](../07_items/BUG-315_onprem_health_ready_read_datasource.md) | **High** | Health 503 do read datasource `localhost:5432` | Start primary-only → health 200, read UP, không `localhost:5432` | **Done (QA)** |
| [BUG-316](../07_items/BUG-316_single_company_not_enforced.md) | **High** | `SINGLE_COMPANY` không seed/không chặn tenant thứ hai | Setup API 1 BUSINESS + 1 TENANT_ADMIN; business/personal 403; setup/context 200; support + audit; rerun/409; **auto-bootstrap FAIL (BUG-320)**; audit denial trước first-run thiếu (BUG-323) | **In Review** |
| [BUG-317](../07_items/BUG-317_inprocess_gate_drops_bearer_permissions.md) | **Medium** | Gate bỏ permission Bearer → plugin 403 | Bearer → catalog types 200; no-token 401; plugin-token 200; low-priv 403 Not Run | **Done (QA)** |
| [BUG-318](../07_items/BUG-318_onprem_bundle_other_dev_secrets.md) | **High** | Bundle còn AES/plugin-master/MinIO dev; installer thiếu secret | 0 literal AES/plugin-master/MinIO; installer 14 secret; compose mount; rotate rehearsal Not Run | **Done (QA)** |
| [BUG-319](../07_items/BUG-319_migration_max_version_lexicographic.md) | **High** | `max(version)` lexicographic: doctor 9.1.0, guard bỏ sót DB-ahead | Doctor `flyway=10.3.3`; bundle `10.2.0` trên DB `10.3.3` → exit 60 | **Done (QA)** |
| [BUG-320](../07_items/BUG-320_onprem_installer_admin_password_policy.md) | **High** | Mật khẩu admin installer không đạt policy → auto first-run fail; DB chỉ SYSTEM/0 user | Password 43 ký tự không ký tự đặc biệt; log `Password does not meet the policy`; tenant=1 SYSTEM, users=0 | **Open (mới)** |
| [BUG-321](../07_items/BUG-321_onprem_optional_plugins_install_migration_permission.md) | **High** | 4 plugin tùy chọn không cài được; migration `permission denied for schema` | 4/9 `NOT_INSTALLED`; tenant install attendance → 500; log `PluginMigrationExecutor ... permission denied`; retry không đổi | **Open (mới)** |
| [BUG-322](../07_items/BUG-322_onprem_preflight_missing_checks.md) | **Medium** | Preflight thiếu disk/port/clock/DNS | `install.mjs preflight()` chỉ OS/arch/docker/compose/RAM/domain/email | **Open (mới)** |
| [BUG-323](../07_items/BUG-323_onprem_prefirstrun_denial_not_audited.md) | **Low** | Denial tenant thứ hai trước first-run không audit | Trước first-run 2 denial 403 → 0 audit; sau first-run có audit `DENIED` | **Open (mới)** |

Không đóng Sprint khi còn Critical/High. Giữ lịch sử Fail/Blocked cũ khi retest.

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh/cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Build Core | `mvn -f src/backend/pom.xml install -DskipTests` | Pass (exit 0) | Không thay browser QA |
| Build 9 plugin + SDK | `mvn -f plugins/pom.xml install -DskipTests` | Pass (exit 0, 10 lib JAR) | |
| Build bundle fast-jar | `mvn -f deployments/onprem/backend-bundle/pom.xml clean package -DskipTests -Dquarkus.package.type=fast-jar` | Pass (exit 0) | Split-package warning Core/SDK |
| Build image backend/web | `docker build -f …` | Pass (exit 0) | Digest backend `e1387033…`, web `f8db8a38…` |
| Guard plugin JAR | `check-plugin-jar.mjs` positive/negative | Pass 10/10; negative exit 1 | |
| Backend test PostgreSQL/Redis thật | `mvn -f src/backend/pom.xml test -Dtest=AccountTenantIsolationApiTest` | **4/4 Pass** (0 fail/error/skip) | `openerp_test` + Redis 7.2, không H2 |
| Full backend suite | `mvn test` | Not Run | Ưu tiên runtime on-prem; Sprint 19 từng 323/0/0/0 |
| H2 scan | `rg 'h2database|<artifactId>h2</artifactId>'` trên pom | 0 | Không H2 |
| `check-docs` | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_20_one_click_onpremise` | Pass (exit 0, 0 error) | 51 file, 235 link, 615 item |
| Stable ID coverage | Rà `#id` template/luồng AC | Blocked | Không có first-run/single-company UI; không có selector để kiểm |
| API smoke | health/asset/inventory/catalog/setup/context | Partial | Health 200 (có read DS) / 503 (mặc định); asset 200; inventory 401/200; catalog Bearer 403/plugin_token 200; setup 401; context 404 |
| Compose config | `docker compose --env-file … config` | Pass (exit 0) | 4 service; không dịch vụ nặng/plugin |
| Offline bundle | `bundle-images.mjs` save/verify/tamper/missing | Pass | 5 image, 361 MB; exit 20 khi tamper/missing |
| Backup | `backup.mjs backup/verify/tamper/restore guard` | Pass | Archive 851.776 byte; verify files=3; tamper exit 1 |
| Doctor | `doctor.mjs --bundle=…` | Fail một phần | 1.304 byte; không secret; PII chưa chứng minh; `flyway=9.1.0` sai (BUG-319); `free` lỗi môi trường Windows |
| Docs on-prem | `ls docs/07_deployment_guides`, `docs/06_user_guides` | **Fail** | Không có deployment guide/operator runbook/user guide first-run |

### 6.1. Retest D2 (TR 1.1) — kiểm chứng bổ trợ

| Hạng mục | Lệnh/cách chạy | Kết quả 1.1 | Ghi chú |
| :--- | :--- | :--- | :--- |
| Build Core | `mvn -f src/backend/pom.xml install -DskipTests` | Pass (exit 0, 1.588.242 B lib) | |
| Build 9 plugin + SDK | `mvn -f plugins/pom.xml install -DskipTests` | Pass (exit 0, 10 lib JAR) | |
| Build bundle fast-jar | `mvn -f deployments/onprem/backend-bundle/pom.xml clean package …` | Pass (exit 0) | |
| Guard phân phối | `check-distribution.mjs` positive/negative | Pass: `OK`; negative exit 1 (PEM + default) | |
| Build image backend | `docker build -f … -t openerp-backend-onprem:qa2 .` | Pass (exit 0, 669 MB, base jammy) | |
| Health/read DS | `GET /q/health/ready` | **200**; `read=<default>=UP`, Redis `PONG`, gRPC UP | BUG-315 Pass |
| Secret file | `*_FILE` + secret mount; `docker inspect` | Start OK; 0 plaintext; JVM UID 10001 | BUG-313/318 Pass |
| First-run | Installer auto-bootstrap vs setup API | Auto **FAIL** (BUG-320); setup API 200 tạo 1 BUSINESS + 1 TENANT_ADMIN | |
| Login Argon2 | `POST /auth/login` | 200 `AUTH_LOGIN_SUCCESS`, 96 permission | BUG-314 Pass |
| Gate matrix | inventory/Bearer/no-token/plugin-token | 200/200/401/200 | BUG-317 Pass |
| Plugin optionals | `POST /tenant/plugins/attendance/install` | **500**; log `permission denied for schema` | BUG-321 mới |
| Support mode | `POST/DELETE /internal/support/sessions` | enable 200, second 409, disable 200, no secret 401, audit có | Pass |
| Backup/restore | `backup.mjs backup/verify/restore` | backup 854.160 B; verify `flyway=10.3.3`; tamper exit 1; restore DB tách 2/1/10.3.3 | Pass |
| Doctor | `doctor.mjs --bundle=logs/s20qa2/bundle --db-container=qa2-postgres` | `bundle=1.0.0 images=5 flyway=10.3.3`; 1.139 B; che secret | BUG-319 Pass |
| DB-ahead guard | `upgrade.mjs` bundle `10.2.0` trên DB `10.3.3` | exit **60** `MIGRATION_GUARD_DB_AHEAD_OF_APP` | BUG-319 Pass |
| Offline bundle | `bundle-images.mjs --out/--verify` + tamper/missing | 5 image 383 MB; verify OK; tamper/missing exit 20 | Pass |
| Compose config | `docker compose --env-file … config` | exit 0; backend/postgres/redis/web; 0 dịch vụ nặng | Pass |
| Web build | `npm run web:build` | exit 0; 58 JS chunk; warning initial 899 kB | Pass (build) |
| `check-docs` | `check-docs.mjs docs/sprints/sprint_20_one_click_onpremise` | exit 0; 52 file/249 link/615 item | Pass |
| H2 scan | grep pom | 0 | Không H2 |
| Stable ID (source) | `grep 'id="' setup/forbidden` | `core-setup-*` 3 bước; `core-forbidden-*`; route `?step=` | Browser runtime Blocked |

## 7. Evidence index

**Không có ảnh nghiệm thu.** Lý do 1.0: Sprint 20 chưa có UI first-run/single-company. D2 (1.1) đã thêm `/setup` (3 bước, route `?step=`), `/forbidden`, guard `single-company`/`registration-enabled` với `#id` ổn định (`core-setup-*`, `core-forbidden-*`) và `web:build` Pass, **nhưng phiên QA không có browser automation/VM** để mở UI Desktop 1280px+ và Mobile 390×844 (F5/Back/Forward, 0 `console.error`, overflow 0). Vì vậy các flow UI vẫn ghi `Blocked`; QA không tạo hoặc nhúng ảnh giả. Khi có browser/VM, QA phải chụp full viewport Desktop/Mobile, nhúng vào đúng flow và tăng version.

| Hạng mục | File/log (cục bộ, gitignored) | Flow | Nội dung |
| :--- | :--- | :--- | :--- |
| 1 | `logs/sprint20-qa/build-backend.log` | F-01 | Build Core exit 0 |
| 2 | `logs/sprint20-qa/build-plugins.log` | F-01 | Build 9 plugin + SDK exit 0 |
| 3 | `logs/sprint20-qa/build-bundle.log` | F-01 | Bundle fast-jar exit 0 |
| 4 | `logs/sprint20-qa/guard.log` | F-01 | Guard positive 10 JAR; negative 4 vi phạm |
| 5 | `logs/sprint20-qa/docker-build-backend.log`, `docker-build-web.log` | F-01/F-08 | Image build exit 0 |
| 6 | `logs/sprint20-qa/inventory-A2.json` | F-02/F-04 | Inventory 9 item |
| 7 | `logs/sprint20-qa/hs_err_pid1.log` | F-03 | SIGSEGV Argon2/JNA trên Alpine |
| 8 | `logs/sprint20-qa/reg-A.out`, `reg-B.out`, `login-A.out`, `login-B.out` | F-03 | Đăng ký 2 tenant + login glibc |
| 9 | `logs/sprint20-qa/setup-status.out`, `deploy-context.out` | F-03 | Setup 401; deployment context 404 |
| 10 | `logs/sprint20-qa/asset-catalog-main.js` | F-04 | Asset 796.599 byte |
| 11 | `logs/sprint20-qa/session-token-A.json`, `catalog-types-A3.out` | F-04 | Plugin token 200; catalog types 200 |
| 12 | `logs/sprint20-qa/catalog-types-A2.out` | F-04 | Bearer 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` |
| 13 | `logs/sprint20-qa/create-type-A.out`, `catalog-types-B.json` | F-04 | Probe A tạo 201; B không thấy probe |
| 14 | `logs/sprint20-qa/installer-preflight.out`, `installer-render.out`, `installer-resume.out` | F-05 | Preflight 10; render 11 secret; resume unchanged |
| 15 | `logs/sprint20-qa/compose-config.yml` | F-05 | 4 service, không dịch vụ nặng |
| 16 | `logs/sprint20-qa/` container `openerp-qa-fileenv` log | F-05 | `*_FILE` → exit 1 thiếu AES/fanout |
| 17 | `logs/sprint20-qa/artifact-secret-scan.log` | F-05 | Key dev trong app jar; 4/2 default credential; AES/plugin-master/MinIO dev (không giá trị secret) |
| 18 | `logs/sprint20-qa/bundle-save.log`, `bundle-tamper.out`, `bundle-missing.out` | F-06 | 5 image 361 MB; tamper/missing exit 20 |
| 19 | `logs/sprint20-qa/backup.log`, `verify-tamper.out`, `restore-noconfirm.out`, `restore-tamper.out` | F-07 | Backup/verify; tamper/restore guard exit 1 |
| 20 | `logs/sprint20-qa/doctor.json` | F-07 | 1.304 byte; không secret |
| 21 | `logs/sprint20-qa/web-index.html` | F-08 | Web shell 13.578 byte |
| 22 | `logs/sprint20-qa/backend-test-isolation.log` + surefire `AccountTenantIsolationApiTest.txt` | F-09 | 4/4 Pass trên PostgreSQL/Redis thật |
| 23 | `check-docs` output | F-09 | Exit 0, 0 error |
| 24 | `logs/sprint20-qa/health-ready-503.json` | F-02/F-05 | Health 503, read datasource DOWN |
| 25 | `logs/sprint20-qa/doctor-qa-db.json` | F-07 | Doctor trên DB QA: `flyway=9.1.0` (sai, BUG-319) |
| 26 | `logs/sprint20-qa/migration-version-evidence.log` | F-07 | `max(version)=9.1.0`; latest `installed_rank=10.2.1` |

### 7.1. Evidence retest D2 (TR 1.1) — `logs/s20qa2/` (gitignored)

| # | File/log | Flow | Nội dung |
| :--- | :--- | :--- | :--- |
| 1 | `logs/s20qa2/build-backend.log`, `build-plugins.log`, `build-bundle.log`, `build-manifest.log` | F-01 | Core/9 plugin/`fast-jar` exit 0; guard `OK` |
| 2 | `logs/s20qa2/docker-build-backend.log` | F-01 | Image `openerp-backend-onprem:qa2` build exit 0 |
| 3 | `logs/s20qa2/health-ready.json` | F-02 | Health 200; read/default/Redis/gRPC UP |
| 4 | `logs/s20qa2/installer.out`, `installer/install-summary.json`, `installer/.env` | F-05 | 14 secret (+6 TLS); `.env` 0 giá trị |
| 5 | `logs/s20qa2/installer-preflight.log` | F-05 | Preflight exit 10; thiếu disk/port/clock/DNS |
| 6 | `logs/s20qa2/app-application.properties` | F-05 | 443 dòng; 0 dev/default; không literal assignment |
| 7 | `logs/s20qa2/compose-config.yml` | F-02/F-05 | 4 service; 0 dịch vụ nặng/plugin |
| 8 | `logs/s20qa2/first-run.json`, `first-run-same.json`, `first-run-conflict.json` | F-03 | Setup API 200 idempotent/409 |
| 9 | `logs/s20qa2/reg-business.json`, `reg-personal.json` | F-03/F-04 | 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`/`PERSONAL_TENANT_DISABLED` |
| 10 | `logs/s20qa2/login.json`, `token.txt` | F-03 | Login 200; 96 permission; Argon2 |
| 11 | `logs/s20qa2/inventory.json` | F-04 | 9 item, 5 ACTIVE + 4 NOT_INSTALLED |
| 12 | `logs/s20qa2/catalog-bearer.json`, `catalog-notoken.json`, `catalog-plugintoken.json`, `session-token.json` | F-04 | Gate 200/401/200 (BUG-317 Pass) |
| 13 | `logs/s20qa2/asset-main.js` | F-04 | Asset 796.599 byte |
| 14 | `logs/s20qa2/att-install.json` + `docker logs qa2-backend` | F-04 | Install 500; `permission denied for schema` (BUG-321) |
| 15 | `logs/s20qa2/support-enable.json`, `support-second.json`, `support-disable.json` | F-05 | Enable 200/409/disable 200 |
| 16 | `logs/s20qa2/backup.log`, `verify.log`, `verify-tamper.log`, `restore.log` | F-07 | Backup/verify/tamper/restore DB tách |
| 17 | `logs/s20qa2/doctor.json`, `upgrade-dbahead.log` | F-07 | Doctor `flyway=10.3.3`; DB-ahead exit 60 |
| 18 | `logs/s20qa2/bundle-save.log`, `bundle-verify.log`, `bundle-tamper.log`, `bundle-missing.log`, `bundle/manifest.json` | F-06 | 5 image 383 MB; tamper/missing exit 20 |
| 19 | `logs/s20qa2/web-build.log` | F-08 | `web:build` exit 0 |
| 20 | `check-docs` output | F-09 | exit 0, 0 error (52/249/615) |

Tất cả log trên là evidence cục bộ trong `logs/s20qa2/` (gitignored, không commit). Không có file ảnh nào trong `08_testing/evidence/`; không có ảnh được nhúng. 1.0 dùng `logs/sprint20-qa/` (mục trên).

## 8. Rủi ro tồn đọng và giới hạn

1. **High mở (1.1):** `BUG-320` (auto first-run fail do mật khẩu installer) và `BUG-321` (4 plugin tùy chọn install 500) là lỗi High mới; `BUG-316` In Review (auto-bootstrap bị BUG-320 chặn). `BUG-322` Medium, `BUG-323` Low. Không được sign-off/đóng Sprint khi còn High.
2. **Đã đóng (1.1):** `BUG-311`/`BUG-312`/`BUG-313`/`BUG-314`/`BUG-315`/`BUG-317`/`BUG-318`/`BUG-319` **Done (QA)** — đã Pass độc lập trên rebuild D2.
3. **Môi trường:** không có VM Linux 8 vCPU/16 GiB, air-gap, domain/TLS, 25 phiên, bundle N-1/N, browser automation; AC-S20-03/08/10 và các phần cài/air-gap/restore máy sạch phải retest trên VM sạch trước khi Pass. AC-S20-07 phần file mode 0600/owner Linux + rotate rehearsal cũng chưa chạy.
4. **UI:** `/setup`, `/forbidden`, guard và `#id` ổn định đã có trong source và `web:build` Pass, nhưng browser Desktop 1280px+/Mobile 390×844, F5/Back/Forward, 0 `console.error`, overflow 0 **chưa kiểm** — Blocked.
5. **SaaS:** 9 plugin container/2 tenant/RLS/UI E2E chưa chạy trong 1.1; không được coi là SaaS regression Pass. Cross-tenant RLS A/B trong SINGLE_COMPANY không tạo được (chặn tenant thứ hai) — Not Run.
6. **Secret:** TR/bug không ghi giá trị secret; chỉ ghi đường dẫn, SHA-256 và số lần xuất hiện. Khi retest không paste giá trị vào tài liệu/log commit.
7. **Flaky:** BUG-320 phụ thuộc byte ngẫu nhiên (~25%); cần test vòng lặp ≥20 lần để xác nhận sửa dứt điểm. BUG-321 cần test cài cả 4 plugin tùy chọn, không chỉ attendance.
8. **Không có ảnh:** xem mục 7; không tạo ảnh giả. Điều này giới hạn nghiệm thu UI cho tới khi có browser/VM.

## 9. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **Withheld — FAIL (1.1)** | `sdlc-qa` / 2026-12-08 | TR-S20-001 1.1; còn 2 High mới (`BUG-320`, `BUG-321`) + `BUG-316` In Review; AC VM/HTTPS/air-gap Blocked/Not Run |
| PM DoD | Pending | PM / — | `REV-S20-001`/`REV-S20-002` chưa tạo |
| Customer acceptance | Pending | Khách hàng / — | Chưa có |

QA **không sign-off** và **không tuyên bố Done** ở 1.1. D2 đã đóng 8/9 bug cũ (Critical/High) với bằng chứng độc lập; để đóng Sprint cần Developer sửa `BUG-320`, `BUG-321` (High), cân nhắc `BUG-322`/`BUG-323`, và hoàn tất retest trên VM Linux 8 vCPU/16 GiB (air-gap, HTTPS/domain, upgrade N-1→N/rollback, restore máy sạch, browser Desktop/Mobile) cùng ảnh nghiệm thu UI. Sau đó QA retest trong **cùng file này**, tăng version, giữ lịch sử Fail/BLOCKED hiện tại.

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | `sdlc-qa` | `8281238e` + working tree Sprint 20 | Lần chạy đầu: build/runtime/installer/bundle/backup/doctor/RLS; tạo `TP-S20-001`; xác nhận BUG-311/312; tạo BUG-313…319 | **FAIL** — 0 AC Pass; 2 Critical + 6 High + 1 Medium open; sign-off withheld |
| 1.1 | 2026-12-08 | `sdlc-qa` | `8281238e` + working tree D2; rebuild độc lập; image `openerp-backend-onprem:qa2` (glibc) | Retest D2 không dùng log Dev: build+guard, prod `*_FILE`, first-run/login, gate, backup/restore, doctor, DB-ahead, offline bundle, compose, `web:build`, check-docs. Đóng BUG-311/312/313/314/315/317/318/319; BUG-316 In Review; tạo BUG-320 (High), BUG-321 (High), BUG-322 (Medium), BUG-323 (Low) | **FAIL** — 2 High mới + 1 High In Review; AC VM/HTTPS/air-gap Blocked/Not Run; sign-off withheld |
