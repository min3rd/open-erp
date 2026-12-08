# TASK-590 — Production backend bundle 9 plugin + web bundle on-prem

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-590 / Task / Sprint 20 |
| Severity / trạng thái | Critical / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `ADR-S20-002` 1.0/1.1 §2.12; `DES-ARCH-S20-002` 1.0/1.1 §2–5; `TASK-576` 0.2 |
| depends_on / blocks / parent | `ADR-S20-002` 1.1, `DES-ARCH-S20-002` 1.1 / `TASK-591`, `TASK-592`, `TASK-585` / [FEAT-68](./FEAT-68_inprocess_plugin_runtime_onprem.md) |
| Write scope / baseline | `deployments/onprem/**`, `plugins/*/pom.xml` (library/classifier), `src/backend/pom.xml`, `src/frontend/web/**` build config; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Biến spike thành artifact production: `deployments/onprem/backend-bundle/pom.xml` + Dockerfile đóng gói Core library JAR + toàn bộ plugin cần dùng + Quarkus index; web bundle on-prem chứa UI 9 plugin; `onprem-bundle.json` pin key/version/checksum. Không container/plugin, không image builder/registry. `SAAS` giữ packaging hiện tại.

## 2. Các thao tác

- [ ] Core library JAR + plugin library JAR (classifier `lib`) + `quarkus.index-dependency`; không lặp bean/index.
- [ ] Profile bundle phủ 9 plugin: catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp.
- [ ] UI asset vào `META-INF/plugin-ui/<key>/`; shell load đúng key; không fallback `main.js` không scope.
- [ ] Web build on-prem (một dist/shell + asset plugin); Dockerfile non-root, healthcheck.
- [ ] `onprem-bundle.json` + checksum; build reproducible trong reactor/publish, không cài tay Maven local.

## 3. Tiêu chí và kiểm chứng

- [ ] App start từ artifact production; `/q/health/ready` 200; 9 plugin discover/inventory.
- [ ] Không duplicate endpoint/bean; không còn xung đột `application.properties`/bootstrap.
- [ ] `mvn package` + `docker build` Pass; kích thước ghi lại.
- [ ] Reviewer xác nhận; `SAAS` build không hồi quy.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Core lib JAR + 9 plugin lib JAR | **PASS**: `mvn -f src/backend/pom.xml install -DskipTests`; `mvn -f plugins/pom.xml install -DskipTests`; Jandex Core 621 classes; 9 `*-lib.jar` | `logs/sprint20-onprem/bundle-build.log` (lệnh thực thi), `src/backend/target/openerp-backend-1.0.0-SNAPSHOT-lib.jar`, `plugins/*/target/*-lib.jar` |
| Distribution build 9 plugin | **PASS**: `mvn -f deployments/onprem/backend-bundle/pom.xml clean package -DskipTests -Dquarkus.package.type=fast-jar`; Quarkus augmentation completed; split-package warning Core/SDK còn lại | `deployments/onprem/backend-bundle/target/quarkus-app/` |
| Production Dockerfile backend + web | **PASS**: `docker build -f deployments/onprem/backend-bundle/Dockerfile -t openerp-backend-onprem:1.0.0 .`; `docker build -f deployments/onprem/web-bundle/Dockerfile -t openerp-web-onprem:1.0.0 .` | `docker images openerp-backend-onprem:1.0.0`, `openerp-web-onprem:1.0.0` |
| Start với PostgreSQL/Redis thật; `/q/health/ready` | **PASS**: app start 10.3s; ready HTTP 200; 9 plugin seed OK | `logs/sprint20-onprem/backend.log`, `logs/sprint20-onprem/backend-restart.log` |
| 9 plugin discover/inventory; Entity Registry | **PASS (một phần)**: `PLUGIN_CATALOG_SEED_OK plugins=9`; 11 ledger ACTIVE; Entity Registry log Core + plugin descriptor load 77 query catalog | `logs/sprint20-onprem/backend.log` |
| UI asset 9 plugin dưới `META-INF/plugin-ui/<key>/` | **PASS (catalog)**: `GET /api/v1/plugins/runtime/catalog/main.js` HTTP 200, 796.599 byte; AntRun copy 9 thư mục plugin-ui | `logs/sprint20-onprem/gate-evidence.txt` |
| `onprem-bundle.json` + sha256 pins | **PASS**: 9 plugin, `manifest_sha256`/`migrations_sha256`/`jar_sha256` | `logs/sprint20-onprem/onprem-bundle.json` |
| Không còn cấu hình toàn cục trong JAR plugin | **PASS**: guard 9 JAR exit 0; negative exit 1 | `scripts/onprem/check-plugin-jar.mjs`, `logs/sprint20-onprem/guard-evidence.txt` |
| Full browser E2E 9 plugin + SaaS regression | **Not Run** | Cần QA browser/VM; chưa có |

**Ghi chú triển khai (2026-12-07):**
- File chính: `deployments/onprem/backend-bundle/pom.xml`, `.../src/main/resources/application.properties`, `.../Dockerfile`, `deployments/onprem/web-bundle/Dockerfile`, `deployments/onprem/web-bundle/nginx.conf`, `scripts/onprem/build-backend-bundle.mjs`.
- Core `src/backend/pom.xml` xuất bản `lib` classifier; `plugins/pom.xml` xuất bản `lib` classifier (loại `application.properties`, `META-INF/microprofile-config.properties`, `META-INF/resources/**`).
- UI/migrations/manifests được AntRun copy vào `target/classes` lúc build; không cần thao tác tay như spike.
- Hạn chế: vẫn còn warning split-package `com.vn9melody.openerp.plugin.data.v1` giữa Core lib và SDK (kế thừa từ spike, chưa xử lý trong task này). Không dùng `runtime=noop` trong luồng production.
- Các lệnh evidence nằm trong `logs/sprint20-onprem/` (không commit).

## 4. Bàn giao và lịch sử

POM/Dockerfile, bundle manifest, log build/start. Không commit; không tái sử dụng thao tác tay của spike.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-68/G4 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. BUG-321. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
