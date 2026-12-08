# TP-S20-001 — Kế hoạch kiểm thử Sprint 20: One-click On-Premise (Single-Company Edition)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S20-001 / Test Plan / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Active / **1.3** / 2026-12-08 |
| Owner / reviewer | `sdlc-qa` / PM (chưa review) |
| Đầu vào | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) 1.2 §4/§4.3 AC-S20-01…12 + LAS-01…08; [ADR-S20-002](../05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) 1.1; [DES-ARCH-S20-001](../06_designs/architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) 1.1; [DES-ARCH-S20-002](../06_designs/architecture/02_DES-ARCH-S20-002_plugin_inprocess_runtime.md) 1.1; [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) 1.1; [DES-API-S20-001](../06_designs/api/01_DES-API-S20-001_first_run_health_diagnostics.md) 1.0; [DES-UI-S20-001](../06_designs/ui/01_DES-UI-S20-001_first_run_single_company.md) 1.0; `FEAT-65…70`, `TASK-584…595`, `BUG-311`…`BUG-324` |
| Đọc trước / đọc tiếp | [TR-S20-001](./02_TR-S20-001_sprint_20_qa.md) (kết quả canonical) / `REV-S20-001` (PM) |

> **Bất biến:** Sprint 20 chỉ có một TR canonical là [TR-S20-001](./02_TR-S20-001_sprint_20_qa.md). Mọi lần chạy lại/retest cập nhật cùng file, tăng version, giữ lịch sử. TP này chỉ là kế hoạch; kết quả thực tế nằm trong TR.

## 1. Mục tiêu và phạm vi

Mục tiêu: kiểm chứng độc lập artifact Sprint 20 trên baseline thật, ưu tiên phần chạy được trong môi trường hiện có: build bundle 9 plugin, runtime in-process trên PostgreSQL/Redis thật, installer/compose, bundle offline, backup/tamper, doctor, tenant isolation và các guard bảo mật AC-S20-07.

**Bổ sung 1.2 (D3):** theo chỉ thị người dùng 2026-12-08 và `CONF-S20-001` 1.2 §4.3, phạm vi nghiệm thu bắt buộc là **một lệnh cài chạy trên Windows 10 + Docker Desktop**, mở `http://localhost:8080`, first-run 1 BUSINESS + 1 TENANT_ADMIN, login admin, chặn tenant thứ hai 403 + audit (kể cả trước first-run), 9/9 plugin ACTIVE, preflight local, backup/restore/doctor/compose smoke và docs reverse proxy/TLS. Các phần VM Linux, HTTPS thật, air-gap, upgrade/rollback, SaaS 2-tenant/9-plugin container và browser Mobile/Desktop không bắt buộc trong D3, phải ghi `Not Run`/`Blocked` có lý do.

**Bổ sung 1.3 (D4 — BUG-324):** sau nghiệm thu local D3, người dùng báo mọi màn hình plugin hiển thị `PLUGIN_HOST_UNAVAILABLE`; PM/QA xác nhận asset runtime trả **414** vì `plugin_token` JWT 4.303–4.323 ký tự làm URI 4.374–4.409 vượt `max-initial-line-length` 4.096 của Vert.x. D4 sửa cấu hình Core + bundle + nginx (buffer 16 KiB, log `$uri`, bỏ Referer) và rebuild backend/web image. Phạm vi retest 1.3 bắt buộc: cài sạch lại stack on-prem, health/first-run/login/9 plugin, **browser thật/headless mở đủ 9/9 plugin qua `/apps/<pluginKey>`** (asset 200, không 414, màn hình render, 0 `console.error`, ảnh nghiệm thu nhúng TR), mobile 390×844 (overflow 0, 0 console.error), log web/backend không còn `plugin_token=`/`eyJ`, và test backend mục tiêu trên PostgreSQL/Redis thật. Các mục VM/HTTPS/air-gap/upgrade/SaaS/full suite vẫn ngoài phạm vi local, ghi `Not Run`.

Phạm vi:

1. Build Core + 9 plugin `lib` JAR, distribution `fast-jar`, image backend/web.
2. Runtime in-process: health, seeder 9 plugin, role/schema, gate 401/403, asset, inventory, catalog API, RLS cross-tenant, restart idempotence.
3. Installer: preflight negative, sinh secret, render `.env`/proxy, resume idempotent, `docker compose config`.
4. Offline bundle: `docker save` 5 image, `manifest.json` + `SHA256SUMS`, verify/tamper/missing.
5. Backup/verify/tamper/restore guard; doctor diagnostics.
6. SaaS regression/9-plugin container và UI Desktop/Mobile: chỉ chạy phần khả thi; phần không có môi trường ghi rõ `Not Run`/`Blocked`.

Ngoài phạm vi: sửa code/design/confirmation; ký thay khách hàng; tạo report thứ hai.

## 2. Baseline và môi trường

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline | `develop` commit `8281238e5bdb049559d236278019f3ce7ca29fe2` (2026-12-07 14:57 +0700) + working tree Sprint 20 chưa commit; không có commit mới |
| Host | Windows 10 Pro 10.0.19045, MINGW64; 8 CPU; 15,1 GiB RAM; D: 932 GB (785 GB trống) — **không phải VM Linux 8 vCPU/16 GiB** |
| Toolchain | Temurin JDK 21.0.12.1, Maven 3.9.12, Node 24.15.0/npm 11.12.1, Docker 29.6.2, Docker Compose v5.3.1 |
| Hạ tầng thật | PostgreSQL 16.16 (`postgres:16-alpine`, container `openerp-onprem-postgres`, healthy), Redis 7.2 (`redis:7.2-alpine`, `PING` → `PONG`) |
| Database test | 1.0: DB sạch `openerp_qa_s20c` (Flyway 55 → `10.2.1`), crash-test `openerp_qa_s20d`. 1.1: DB sạch `openerp` trên `qa2-postgres` (Flyway 59 → `10.3.3`), restore `openerp_restore_qa2`; không dùng H2/in-memory |
| Image | 1.0: `openerp-backend-onprem:1.0.0` (Alpine). 1.1 (D2): `openerp-backend-onprem:qa2` base `eclipse-temurin:21-jre-jammy` (glibc, digest `sha256:af1b0093…`), `openerp-web-onprem:1.0.0`. 1.2 (D3): `openerp-backend-onprem:1.0.0` build lại từ working tree D3 (image id `sha256:06bab3b6…`, glibc jammy); `openerp-web-onprem:1.0.0` dùng lại vì frontend không đổi, image chứa `core-setup-*`/`core-forbidden-*` |
| Stack on-prem D3 | 4 container `openerp-onprem-{postgres,redis,backend,web}` healthy; project `openerp-onprem`; web `http://localhost:8080`; DB `openerp` sạch; runtime `deployments/onprem/runtime` do installer sinh; không đụng dev infra `openerp-postgres-primary`/`openerp-redis` |
| Test backend D3 | PostgreSQL 16.16 + Redis 7.2 container tạm riêng `qa3-test-postgres` (55432) / `qa3-test-redis` (56379) để tránh tiến trình Maven khác đang dùng `openerp_test`; không H2/in-memory |
| Tài khoản/tenant test | Tenant A `qa-s20-a` (`4bfe7f02-…`), tenant B `qa-s20-b` (`32ee23a1-…`), admin A `qa.a@example.test`, admin B `qa.b@example.test`; tenant system `00000000-…`; không dùng dữ liệu production |
| UI/browser | Không có first-run/single-company UI (FEAT-67/70 `Blocked — Not Implemented`); không có công cụ browser automation trong phiên. Không chụp ảnh giả. |
| Giới hạn | Không có VM Linux sạch, air-gapped, domain/TLS thật, 25 phiên đồng thời, 9 plugin container SaaS, N-1 bundle |

### 2.1. Bổ sung D4 (TP 1.3)

| Hạng mục | Giá trị |
| :--- | :--- |
| Baseline | `feature/sprint-20-one-click-onprem` commit `558ac9f1` + working tree D4 chưa commit (4 file cấu hình backend/web/proxy); không sửa source nghiệp vụ |
| Image | `openerp-backend-onprem:1.0.0` (id `sha256:0f90a2ac…`, base jammy), `openerp-web-onprem:1.0.0` (id `sha256:e6a21274…`); backend JAR chứa `quarkus.http.limits.max-initial-line-length=16384`; web nginx có `large_client_header_buffers 4 16k` + `log_format openerp_main` |
| Stack | `openerp-onprem-{postgres,redis,backend,web}` 4/4 healthy, web `http://localhost:8080`; project `openerp-onprem`; DB `openerp` mới; dev infra `openerp-postgres-primary`/`openerp-redis`/`openerp-kafka` giữ nguyên |
| Browser | Python Playwright 1.62 + Chromium 151 headless (browser thật, không chỉ API); Desktop `1280×800`, Mobile `390×844`; selector ổn định `#auth-login-email`/`#auth-login-password`/`#auth-login-submit`, route `/apps/<pluginKey>` |
| Dữ liệu | Sau cài sạch: 1 BUSINESS `open-erp` + 1 TENANT_ADMIN `admin@example.com`; 9/9 plugin ACTIVE; để loại trừ 404 thiết kế `EMPLOYEE_PROFILE_NOT_FOUND`, QA tạo 1 hồ sơ employee `EMP-QA-D4` liên kết admin trước lần chạy browser chính thức (ghi rõ trong TR; lần chạy clean-install trước đó vẫn được giữ làm evidence) |
| Test backend | PostgreSQL 16.16 + Redis 7.2 thật: DB sạch `openerp_qa_s20_d4` + read DB `openerp_qa_s20_d4_read`, Redis DB index 2; test port 18081/19001; không H2 |
| Giới hạn | Không test VM Linux/HTTPS thật/air-gap/upgrade/SaaS container/full suite trong D4; các mục này giữ `Not Run` |

## 3. Chiến lược và mức kiểm thử

- **Build/repro:** build lại từ source, không tin artifact cũ; đối chiếu SHA-256 file nhúng với key dev.
- **Runtime thật:** chạy image production với `QUARKUS_PROFILE=prod`, secret mount, PostgreSQL/Redis thật, DB sạch; ghi actual/expected từng bước.
- **Security:** grep artifact/config/log theo denylist AC-S20-07; không in giá trị secret vào TR/bug.
- **Negative-first:** preflight sai, checksum sai, thiếu image, restore thiếu `--confirm`, tenant thứ hai, Bearer thiếu quyền.
- **UI:** chỉ test nếu có màn hình thật và công cụ browser; thiếu code/môi trường → `Blocked`/`Not Run`, không Pass.

## 4. Test case và truy vết AC

| TC | AC | Flow | Tiền điều kiện / thao tác chính | Kỳ vọng | Ghi nhận tại |
| :--- | :--- | :--- | :--- | :--- | :--- |
| TC-01 | AC-S20-01, AC-S20-07 | F-05 | `install.mjs` preflight trên host không hỗ trợ; render `--skip-preflight`; resume; `docker compose config` | Preflight fail rõ; secret sinh đủ; `.env` không default; resume không đổi secret; compose 4 service | TR F-05 |
| TC-02 | AC-S20-02, AC-S20-06 | F-02 | Build bundle; start prod trên DB sạch; `/q/health/ready`; inventory; restart | Health 200; seeder 9; inventory 9; restart không trùng | TR F-02 |
| TC-03 | AC-S20-02, AC-S20-12 | F-02 | `docker compose config`; đếm service; kiểm Kafka/Mongo/MinIO/PgBouncer/ClamAV/registry/plugin container | 4 service mặc định + proxy profile; không dịch vụ nặng/plugin container | TR F-02 |
| TC-04 | AC-S20-03 | F-10 | Đo `docker stats`/`free`/`df` trên 8 vCPU/16 GiB, idle 10 phút, 25 phiên | Idle ≤ 4 GiB, peak ≤ 10 GiB, swap ≤ 1 GiB, disk ngưỡng | TR F-10 (môi trường) |
| TC-05 | AC-S20-04 | F-03 | First-run trên DB sạch; đăng nhập admin; rerun; empty state Desktop/Mobile | Đúng 1 tenant BUSINESS + 1 TENANT_ADMIN; login; rerun idempotent; empty state | TR F-03 |
| TC-06 | AC-S20-05 | F-03 | `SINGLE_COMPANY`: đăng ký tenant thứ hai; setup/context API; ẩn switcher; support mode | Từ chối + audit; 403 platform; API/UI đúng; support CLI TTL/audit | TR F-03 |
| TC-07 | AC-S20-06 | F-04 | 9 plugin build/index; asset; inventory; catalog types CRUD; form/workflow; Bearer/plugin_token | Plugin in-process; Entity Registry; catalog/org/employee/form/workflow E2E; không builder/registry | TR F-04 |
| TC-08 | AC-S20-07 | F-05 | SHA-256 key dev; grep artifact/config; `docker inspect`; file mode; rotate/runbook | Không private key/default secret trong artifact; secret 0600; có rotate/runbook | TR F-05 |
| TC-09 | AC-S20-08 | F-05 | Render proxy; `docker compose --profile tls config`; HTTPS/redirect/cert/header; Let's Encrypt | HTTPS mặc định; redirect 301; TLS ≥1.2; X-Forwarded-*; HTTP chỉ khi cờ | TR F-05 (Blocked runtime) |
| TC-10 | AC-S20-09 | F-07 | `backup.mjs backup/verify`; tamper 1 byte; restore thiếu confirm; restore máy sạch | Archive mã hóa + manifest; verify OK; tamper fail trước ghi đè; restore ≤30 phút | TR F-07 |
| TC-11 | AC-S20-10 | F-07 | `upgrade.mjs` N-1→N; migration guard DB ahead/app ahead; rollback | Backup bắt buộc; health/smoke; fail rollback; guard từ chối; RTO | TR F-07 (Not Run) |
| TC-12 | AC-S20-11 | F-06 | `bundle-images.mjs` save/verify/tamper/missing; kích thước; cài air-gapped | 5 image + manifest + SHA256SUMS; ≤8 GiB; fail trước load; cài ≤20 phút offline | TR F-06 |
| TC-13 | AC-S20-12 | F-02/F-04/F-09 | 9 plugin container SaaS; RLS cross-tenant; backend test PG/Redis; H2 scan; doctor; docs/check-docs | Regression 9 plugin; RLS Pass; không H2; doctor che secret/PII; docs đủ; check-docs Pass | TR F-09 |
| TC-14 | AC-S20-12 | F-04 | Cross-tenant probe: tạo type A, query B; role `SET LOCAL ROLE`; `openerp_app` USAGE | A=1, B=0; role query 1; `openerp_app` không USAGE | TR F-04 |
| TC-15 | AC-S20-04, AC-S20-12 | F-03 | Đăng ký/login trên image production Alpine; đối chứng glibc | Register 201/login 200, không crash | TR F-03 |
| TC-16 | AC-S20-07, AC-S20-12 | F-05 | Start prod với compose-style `*_FILE`; health; đọc config | Start được, health 200, secret file read-only | TR F-05 |
| TC-17 | AC-S20-04, AC-S20-05 | F-03 | (1.1) Installer auto-bootstrap trên DB sạch: start backend với `OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE` do installer sinh; đếm tenant/user | Tự tạo 1 BUSINESS + 1 TENANT_ADMIN, không phụ thuộc mật khẩu ngẫu nhiên | TR F-03; BUG-320 |
| TC-18 | AC-S20-06 | F-04 | (1.1) Cài 4 plugin tùy chọn (`attendance`, `document-template`, `in-app-notification`, `office-webapp`) qua `POST /tenant/plugins/{key}/install` | 200 → `ACTIVE`, schema có bảng | TR F-04; BUG-321 |
| TC-19 | AC-S20-10 | F-07 | (1.1) `upgrade.mjs` với bundle target `flyway_max_version < DB` | Exit 60 `MIGRATION_GUARD_DB_AHEAD_OF_APP`; doctor báo đúng version | TR F-07; BUG-319 |
| TC-20 | AC-S20-09 | F-07 | (1.1) `backup.mjs restore --target-db=<db tách> --confirm` | Restore DB tách, counts tenant/user/flyway khớp, không ghi đè live | TR F-07 |
| TC-21 | AC-S20-01 | F-05 | (1.1) Preflight thiếu disk/port/clock/DNS | Fail rõ từng mã lỗi trước khi cài | TR F-05; BUG-322 |
| TC-22 | AC-S20-05 | F-03 | (1.1) Denial đăng ký tenant thứ hai trước first-run | Có audit `DEPLOYMENT_REGISTRATION_BLOCKED\|DENIED` | TR F-03; BUG-323 |
| TC-23 | LAS-01, LAS-02 | F-11 | (1.2) Từ sạch (không container/volume/runtime on-prem), chạy đúng một lệnh `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"`; đếm container, web, health | Exit 0; 4 container healthy; web 200; backend health 200 | TR LAS-01/02 |
| TC-24 | LAS-03 | F-11 | (1.2) SQL đếm tenant/user; login admin; rerun installer không `--fresh`; so SHA-256 secret | 1 BUSINESS + 1 TENANT_ADMIN; login 200; rerun idempotent; secret không đổi | TR LAS-03; BUG-316/320 |
| TC-25 | LAS-04 | F-11 | (1.2) Register business/personal sau first-run; context; audit; DB sạch + backend defer trước first-run rồi register | 403 đúng mã; audit actor admin; trước first-run audit actor SYSTEM | TR LAS-04; BUG-316/323 |
| TC-26 | LAS-05 | F-11 | (1.2) Inventory 9 plugin; SQL ledger/schema; cài ad-hoc 1 plugin qua API; test `OnpremOptionalPluginInstallTest` | 9/9 ACTIVE, schema có bảng, ad-hoc 200/ACTIVE, test Pass | TR LAS-05; BUG-321 |
| TC-27 | LAS-06 | F-11 | (1.2) Preflight: local dương; thiếu email; port bận; Windows strict + domain không phân giải; clock; code disk/clock | Fail đúng mã; local không chặn nhầm; audit trước first-run có | TR LAS-06; BUG-322/323 |
| TC-28 | LAS-07 | F-11 | (1.2) Backup `.enc`; verify; tamper; restore DB tách; doctor; compose config mặc định/TLS | Backup/verify OK; tamper exit 1 trước ghi đè; restore đúng counts; doctor exit 0 che secret; 4/5 service | TR LAS-07 |
| TC-29 | LAS-08 | F-11 | (1.2) Docs deployment/runbook/user guide; `check-docs`; i18n/error-code | Có nginx/TLS/domain/Let's Encrypt/self-signed/X-Forwarded/cookie; check-docs exit 0 | TR LAS-08 |
| TC-30 | AC-S20-07, AC-S20-12 | F-11 | (1.2) Quét secret trong `docker inspect`/`.env`/install log/doctor; PEM/default trong image; mode file; UID 1 | 0 leak, 0 PEM, 0 default; PID 1 UID 10001; mode Windows ghi nhận | TR LAS-01/02/07 và mục bảo mật |
| TC-31 | AC-S20-02, AC-S20-06 / LAS-01/02/03/05 | F-13 | (1.3, D4) Dọn riêng stack/volume/runtime onprem, chạy đúng `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"` trên image D4 | Exit 0; 4/4 healthy; web/backend 200; first-run 1 BUSINESS + 1 TENANT_ADMIN; login 200; inventory/ledger 9/9 ACTIVE | TR 1.3 F-13, LAS-01/02/03/05 |
| TC-32 | AC-S20-06 / LAS-05 | F-13 | (1.3, D4) Browser Chromium headless 1280×800: login qua `#auth-login-*`, mở lần lượt 9 plugin qua `/apps/<pluginKey>`; bắt response `**/api/v1/plugins/runtime/**/main.js*` + `styles.css`, console error, pageerror; chụp ảnh full viewport | 9/9 asset 200 (không 414), content-type JS/CSS đúng; 9/9 plugin host render, không `PLUGIN_HOST_UNAVAILABLE`; 0 console.error/pageerror; 9 ảnh nhúng TR | TR 1.3 F-13, §7.3; BUG-324 |
| TC-33 | AC-S20-06 / LAS-05 | F-13 | (1.3, D4) Mobile 390×844: login + mở plugin, đo `scrollWidth`/`innerWidth`, console error; chụp 1 ảnh | Overflow 0; 0 console.error; plugin render; ảnh nhúng TR | TR 1.3 F-13, §7.3 |
| TC-34 | AC-S20-07, AC-S20-12 | F-13 | (1.3, D4) `docker logs` web/backend sau browse; `nginx -T`; `docker inspect`; `.env`/install log; `check-distribution`; image scan PEM/default | 0 `plugin_token=`/`eyJ`; access log chỉ path; nginx có buffer 16k + `log_format openerp_main`; 0 secret leak/PEM/default | TR 1.3 F-13, §6.3; BUG-324 |
| TC-35 | AC-S20-12 | F-13 | (1.3, D4) `mvn test -Dtest=OnpremOptionalPluginInstallTest,PluginMigrationExecutorTest,AccountTenantIsolationApiTest` trên PostgreSQL/Redis thật (DB sạch, không H2) | Test Pass, 0 fail/error/skip; ghi riêng nếu chạy thêm `PluginLifecycleApiTest` | TR 1.3 §6.3 |

## 5. Dữ liệu và tài khoản

| Dữ liệu | Mục đích | Ghi chú |
| :--- | :--- | :--- |
| DB `openerp_qa_s20c` | Runtime sạch, RLS, backup | Drop/create; Flyway 55 migration; system tenant seed |
| DB `openerp_qa_s20d` | Crash test image Alpine | Drop/create trước POST register |
| Tenant A/B | Cross-tenant probe, login, plugin token | Tạo qua `register/business` (đây cũng là bằng chứng guard single-company không chạy) |
| Type `QA_S20_PROBE_A` | RLS probe | Tạo trong schema tenant A; kiểm B=0 |
| `logs/sprint20-qa/installer-dryrun/secrets` | Secret mount test | Sinh bởi installer; không chép giá trị vào TR |

## 6. Điều kiện vào/ra

- **Vào:** build thành công; DB/Redis thật sẵn sàng; image build được; có ít nhất một luồng end-to-end chạy được.
- **Ra:** mỗi AC có kết quả Pass/Fail/Blocked/Not Run + bằng chứng; mỗi flow có actual/expected; defect có file riêng; TR canonical cập nhật version; `check-docs` exit 0.
- **Không Pass** nếu thiếu bằng chứng, môi trường không đúng cấu hình AC, hoặc còn Critical/High mở.

## 7. Rủi ro và giới hạn

1. Không có VM Linux 8 vCPU/16 GiB → AC-S20-03, AC-S20-08, AC-S20-10, AC-S20-11 phần cài thật không thể Pass; ghi `Not Run`/`Blocked`.
2. Không có first-run/single-company UI → AC-S20-04/05/12 phần UI `Blocked`, không chụp ảnh giả.
3. Không có SaaS 9 plugin container/2 tenant RLS E2E → AC-S20-12 phần SaaS `Not Run`.
4. Image production Alpine crash Argon2 (BUG-314) làm đăng ký/login không chạy; phần runtime còn lại được đối chứng trên image glibc để tách nguyên nhân, không thay nghiệm thu sản phẩm.
5. Host Windows/Docker Desktop có thể khác Linux về JNA/native; kết luận crash Alpine dựa trên `hs_err` + đối chứng glibc, cần retest trên Linux VM.
6. `logs/sprint20-qa/` là evidence cục bộ (gitignored), không phải artifact commit; TR ghi đường dẫn để PM đối soát.
7. **D3 — nguồn nhiễu:** trong phiên retest có tiến trình Maven khác từ working copy `D:/Projects/open-erp` dùng chung PostgreSQL/Redis dev và port test 8081/9001. Lần chạy test đầu bị `Port(s) already bound`; QA dựng PostgreSQL/Redis tạm riêng (`qa3-test-*`) và rerun với port 18081/19001 để có kết quả độc lập. Lần fail do môi trường được giữ trong log, không tính là lỗi sản phẩm.
8. **D3 — web build:** `node_modules` frontend không có sẵn; `npm ci` treo >15 phút không tiến triển nên QA dừng và dùng lại image web D3 đã có (frontend không đổi, image chứa `core-setup-*`/`core-forbidden-*`). Đây là giới hạn build lại web, không phải lỗi chức năng.
9. **D3 — ca âm chưa mô phỏng:** `DISK_LOW` (không tạo được ổ <10 GiB) và `CLOCK_SKEW` (không đổi clock host) chỉ kiểm bằng code inspection + clock thật +0.894 s; ghi `Not Run` cho ca âm, không đánh Pass giả.
10. **D4 — console noise employee:** trên tenant sạch, admin chưa liên kết hồ sơ nhân viên sẽ nhận `404 EMPLOYEE_PROFILE_NOT_FOUND` khi plugin employee gọi `/me`; đây là hành vi thiết kế Sprint 07 và plugin xử lý empty state, nhưng Chromium ghi 1 `console.error` network. QA tách lần chạy clean-install (ghi nhận) và lần chạy chính thức sau khi liên kết hồ sơ `EMP-QA-D4` (0 console.error); không coi là lỗi của BUG-324 nhưng ghi risk/observation cho PM.
11. **D4 — token vẫn trong URL:** fix không đổi kiến trúc token runtime (JWT ~4,3 KB trong query string); biên 16 KiB ≈ 3,7 lần URI 4,4 KB. Access log đã redact, nhưng nginx vẫn có thể in request line kèm query ở mức `[error]` khi upstream lỗi; backlog token ngắn/opaque giữ nguyên.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | Lập TP cho 12 AC, 16 TC, 10 flow; baseline `8281238e` + working tree; ghi rõ giới hạn VM/browser/SaaS | `sdlc-qa` |
| 1.1 | 2026-12-08 | Thêm TC-17…TC-22 (auto first-run mật khẩu installer, cài 4 plugin tùy chọn, DB-ahead guard, restore DB tách, preflight đầy đủ, audit denial trước first-run) theo retest D2 | `sdlc-qa` |
| 1.2 | 2026-12-08 | Thêm phạm vi nghiệm thu local D3 (CONF 1.2 §4.3) và TC-23…TC-30 cho LAS-01…LAS-08; baseline image/stack/test D3; ghi rõ Not Run VM/HTTPS/air-gap/upgrade/SaaS/browser | `sdlc-qa` |
| 1.3 | 2026-12-08 | Thêm phạm vi retest D4/BUG-324 và TC-31…TC-35: cài sạch lại, browser 9/9 plugin (asset 200/không 414/0 console.error/ảnh), mobile 390×844, log redaction, test backend PG/Redis thật; baseline image D4 + Playwright Chromium; ghi observation `EMPLOYEE_PROFILE_NOT_FOUND` by design | `sdlc-qa` |
