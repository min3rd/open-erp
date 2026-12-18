# Developer Guide — Build Bundle On-Premise

> **SUPERSEDED (2026-12-17) — Lịch sử, không còn hiệu lực cho phát triển mới.** Theo [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 + chỉ thị người dùng 2026-12-17, hạ tầng SME dùng **một backend artifact duy nhất** (`src/backend` fast-jar chứa Core + 10 module in-process), **một web dist** (`scripts/build-web-sme.mjs`), 4 container mặc định (`npm run sme:up`/`make up`) và `deployments/docker/Dockerfile.backend` + `Dockerfile.web` (context repo root); không còn `deployments/onprem/backend-bundle`, `web-bundle`, `scripts/onprem/*`, `plugin.json`/`*-lib.jar` riêng hay plugin migration runtime. Xem [create_new_module_guide.md](create_new_module_guide.md), [local_setup_guide.md](../07_deployment_guides/local_setup_guide.md), [onpremise_deployment_guide.md](../07_deployment_guides/onpremise_deployment_guide.md), [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md). Nội dung dưới đây giữ nguyên làm lịch sử Sprint 20. **Lưu ý bảo mật/distribution guard** (không mang `*.pem`, literal secret dev, base glibc cho Argon2) vẫn nên tham khảo khi viết Dockerfile mới.

| Trường | Giá trị |
| :--- | :--- |
| Phạm vi | Sprint 20 / TASK-590, TASK-591, TASK-592, TASK-595 |
| Đối tượng | Developer backend/plugin, build engineer |
| Trạng thái | D3 — build trên Windows dùng `cmd.exe` cho `mvn`/`npm`; Flyway max `10.3.4`; test BUG-321 |

## 1. Thành phần

- `src/backend`: Core Quarkus (`com.vn9melody.openerp`), publish `openerp-backend-1.0.0-SNAPSHOT-lib.jar`.
- `plugins/*`: 9 plugin JAR (`*-lib.jar`) + `plugin.json`, migration và `META-INF/resources/main.js`.
- `deployments/onprem/backend-bundle`: Quarkus fast-jar gộp Core + plugin, manifest `onprem-bundle.json`.
- `deployments/onprem/web-bundle`: Angular build tĩnh + nginx proxy.
- `scripts/onprem`: build, guard, installer, bundle offline, backup, upgrade, doctor.

## 2. Build một lần

```bash
node scripts/onprem/build-backend-bundle.mjs --out=logs/sprint20-onprem
```

Windows: script tự gọi `mvn`/`npm` qua `cmd.exe /d /s /c` (không thể `spawn` trực tiếp file `.cmd`). Không cần mở Git Bash đặc biệt; PowerShell/cmd đều chạy được miễn `mvn`, `node`, `docker` có trên `PATH`.

Script thực hiện:

1. `mvn -f src/backend/pom.xml install -DskipTests`
2. `mvn -f plugins/pom.xml install -DskipTests`
3. `node scripts/onprem/check-plugin-jar.mjs plugins/*/target/*-lib.jar` (guard nội dung plugin JAR)
4. `mvn -f deployments/onprem/backend-bundle/pom.xml clean package -DskipTests -Dquarkus.package.type=fast-jar`
5. **Sanitize**: xóa entry `privateKey.pem`/`publicKey.pem` khỏi mọi JAR trong `quarkus-app/lib` (Core lib vẫn giữ khóa dev cho `%dev`/`%test`).
6. **Distribution guard**: `node scripts/onprem/check-distribution.mjs deployments/onprem/backend-bundle/target/quarkus-app`
7. Ghi `onprem-bundle.json` (SHA-256 plugin JAR/manifest/migration/UI) vào `target/` cho Dockerfile. `flyway_max_version` hiện là `10.3.4` (khớp migration mới nhất).

Nếu bước 5/6 báo lỗi, build fail. Không được bỏ qua guard.

## 3. Distribution guard

`scripts/onprem/check-distribution.mjs` đọc cả file thường và entry trong JAR/ZIP, fail khi:

- Có file/entry `*.pem`, `*.key`, hoặc PEM private/public key block.
- Có literal `openerp_dev_password`, `openerp_redis_password`, `changeit`, `dev-fanout-token`, `openerp/openerp`, `openerp_minio_secret`.
- `application.properties` gán literal (không phải `${...}`) cho datasource password, AES key, plugin master key, MinIO key, dedicated DB credential hoặc Redis URL có mật khẩu.

Chạy độc lập:

```bash
node scripts/onprem/check-distribution.mjs deployments/onprem/backend-bundle/target/quarkus-app
```

Negative test thủ công: tạo thư mục tạm chứa `privateKey.pem` hoặc `application.properties` với `openerp_dev_password`; guard phải exit 1.

## 4. Image backend

```bash
docker build -f deployments/onprem/backend-bundle/Dockerfile -t openerp-backend-onprem:1.0.0 .
```

- Base `eclipse-temurin:21-jre-jammy` (glibc) — bắt buộc cho Argon2/JNA; Alpine từng SIGSEGV (BUG-314).
- Entrypoint `docker-entrypoint.sh` đọc `*_FILE`, stage JWT/bootstrap/admin-password sang `/run/openerp`, export biến giá trị, fail-closed nếu thiếu secret bắt buộc ở `prod`, rồi `setpriv` hạ quyền xuống UID 10001 trước khi chạy Java (BUG-313).
- Healthcheck dùng `curl /q/health/ready`.

## 5. Image web và bundle offline

```bash
docker build -f deployments/onprem/web-bundle/Dockerfile -t openerp-web-onprem:1.0.0 .
node scripts/onprem/bundle-images.mjs --out=dist/onprem-bundle
node scripts/onprem/bundle-images.mjs --verify=dist/onprem-bundle
```

## 6. Cấu hình runtime bundle

`deployments/onprem/backend-bundle/src/main/resources/application.properties` là nguồn cấu hình duy nhất của bundle:

- Không chứa secret; mọi credential dùng `${ENV:}` (fail-closed).
- `openerp.deployment.mode=${OPENERP_DEPLOYMENT_MODE:SINGLE_COMPANY}`.
- Read datasource mặc định trỏ service `postgres` (BUG-315).
- `%prod.smallrye.jwt.sign.key.location`/`mp.jwt.verify.publickey.location` trỏ `/deploy/secrets/jwt/`.
- `openerp.bootstrap.*` nhận company/admin/password file/secret từ compose.

## 7. Kiểm thử tối thiểu trước bàn giao

```bash
mvn -f src/backend/pom.xml test -Dtest=AccountTenantIsolationApiTest
mvn -f src/backend/pom.xml test -Dtest=OnpremOptionalPluginInstallTest,PluginMigrationExecutorTest
node scripts/onprem/selftest-admin-password.mjs 200
node scripts/onprem/check-plugin-jar.mjs plugins/*/target/*-lib.jar
node scripts/onprem/check-distribution.mjs
node scripts/onprem/bundle-images.mjs --verify=dist/onprem-bundle
npm run web:build
npm run i18n:check:strict
npm run error-code:check
node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_20_one_click_onpremise
```

- `OnpremOptionalPluginInstallTest` chạy PostgreSQL/Redis thật: dựng tenant, cài 5 plugin mặc định rồi cài cả 4 plugin tùy chọn trong transaction có `SET LOCAL ROLE openerp_app` (mô phỏng request filter) và kiểm schema có bảng. Test stage migration files vào `src/backend/target/test-migrations/<pluginKey>` vì executor đọc layout `<dir>/<pluginKey>` như image on-prem.
- Không dùng H2/in-memory cho luồng chính. Frontend không viết `.spec.ts`.

## 8. Pitfall đã gặp

| Pitfall | Cách tránh |
| :--- | :--- |
| Core lib mang khóa dev vào distribution | Sanitize JAR sau Quarkus build; guard chặn nếu còn |
| Alpine + Argon2 SIGSEGV | Dùng base glibc, không đổi về alpine |
| `max(version)` Flyway sai thứ tự | Dùng `order by installed_rank desc limit 1` |
| Read datasource `localhost` gây health 503 | Trỏ service `postgres` hoặc tắt read routing |
| Compose truyền `*_FILE` nhưng Quarkus không đọc | Entrypoint export biến giá trị trước Java |
| `DB/Redis` mật khẩu nằm trong `.env` | Chỉ truyền `*_FILE`; `.env` chứa đường dẫn |
| Windows `spawnSync('mvn')`/`npm` trả `ENOENT` | Gọi qua `cmd.exe` (đã xử lý trong `build-backend-bundle.mjs`/`install.mjs`) |
| Plugin tùy chọn install 500 `permission denied for schema` | Migration phải chạy trên connection owner (`PluginMigrationExecutor`), không dùng connection request đang `SET LOCAL ROLE openerp_app` |
| Admin password installer không đủ ký tự đặc biệt | Dùng `scripts/onprem/lib/admin-password.mjs` (sinh đủ 4 nhóm) và validate trước khi ghi |
