# [BUG-710] Backend compose không bao giờ healthy: `/q/health/ready` 503 DOWN do datasource `read` mặc định trỏ `localhost:5432/openerp_dev` (compose thiếu `QUARKUS_DATASOURCE_READ_*`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-710 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done** — QA retest TR-S22-001 1.3 (2026-12-18): container compose thật (không override env) `/q/health/ready` 200 UP với `<default>` UP, `read` UP, Redis UP; backend healthy |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.2, Phase A chạy thật compose backend) / `sdlc-developer` — `docker-compose.yml` (backend env) + `src/backend/src/main/resources/application.properties` (`quarkus.datasource.read.*`) |
| AC / dependency | AC-S22-07 (4 container healthy, healthcheck `/q/health/ready` 200), AC-S22-01 (backend artifact chạy được); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) 1.2 §12; [BUG-707](BUG-707_sme_first_run_bootstrap_env_missing.md) |
| Component / write scope đề xuất | `docker-compose.yml` service `backend` (biến `QUARKUS_DATASOURCE_READ_*`/cấu hình read datasource) hoặc `application.properties` (`%prod` read datasource alias primary/disable read khi không dùng replica); QA chỉ đọc, không sửa code/config |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10 Pro, Docker Desktop; stack compose SME gồm `openerp-postgres-primary` (DB `openerp` đã migrate đủ 79 nhờ workaround BUG-709), `openerp-redis`, container `openerp-backend` dựng từ `docker-compose.yml` + `.env` do `up.mjs` sinh; healthcheck compose `curl -fsS http://127.0.0.1:8080/q/health/ready` |

## 1. Hiện tượng và bằng chứng

Sau khi vượt BUG-708 (build riêng backend) và BUG-709 (tạo 5 role control-plane thủ công cho QA harness), khởi động stack compose mặc định (postgres-primary + redis + backend) và chờ app khởi động:

1. Container `openerp-backend` báo `Up 21 seconds (health: starting)`; backend log ghi app khởi động xong trong `8.898s` trên DB đã migrate, nhưng healthcheck liên tục DOWN.
2. `GET http://localhost:8088/q/health/ready` trả **HTTP 503**:
   - `status: DOWN`;
   - `Database connections health check` `DOWN` với data: `read: Unable to execute the validation check for DataSource 'read': Connection to localhost:5432 refused. Check that the hostname and port are correct and that the postmaster is accepting TCP/IP connections.`; `"<default>": "UP"`;
   - `Redis connection health check` `UP` (`PONG`).
3. Log backend lặp `SRHCK01001: Reporting health down status ...` và `WARN [io.agr.pool] Datasource 'read': Connection to localhost:5432 refused`.
4. Môi trường container (sanitized, không giá trị secret): `QUARKUS_PROFILE=prod`, `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres-primary:5432/openerp`, **`QUARKUS_DATASOURCE_READ_JDBC_URL=<unset>`**; compose chỉ truyền bộ biến primary `QUARKUS_DATASOURCE_JDBC_URL/USERNAME/PASSWORD`.
5. Đối chứng nguyên nhân: `application.properties` khai báo `quarkus.datasource.read.jdbc.url=${QUARKUS_DATASOURCE_READ_JDBC_URL:jdbc:postgresql://localhost:5432/openerp_dev}` (cùng default read user/password dev); trong container không có Postgres ở `localhost:5432` nên health check read luôn fail → readiness luôn DOWN/503 dù DB primary UP. Khi QA harness đặt override `QUARKUS_DATASOURCE_READ_JDBC_URL` trỏ `postgres-primary:5432/openerp` (cùng read credentials), `/q/health/ready` trả 200 UP và backend healthy; trạng thái này được dùng cho các retest nghiệp vụ tại TR 1.2 §12 (khai báo rõ là QA harness, không phải compose mặc định).
6. Hệ quả trực tiếp: healthcheck compose (retries 18, start_period 120s) sẽ đánh dấu `openerp-backend` unhealthy sau timeout; `npm run sme:up` không thể đạt 4/4 healthy (NFR-S22-03/06/07). `sme:status`/`sme:doctor` sau đó trả `all 4 services healthy: no`, doctor FAIL 4/13 do thiếu container compose.

Bằng chứng: [qa-s22-retest2-compose-backend-readiness-fail.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-compose-backend-readiness-fail.log) (output compose ps, JSON `/q/health/ready` 503 kèm lỗi read datasource, env sanitized, log backend, healthcheck config) · [qa-s22-retest2-sme-status-doctor.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-sme-status-doctor.log) (`sme:status`/`sme:doctor` trên topology QA harness) · [qa-s22-retest2-coldboot-measure.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-coldboot-measure.log) (cold boot có override read datasource → healthy 69s).

## 2. Các bước tái hiện

1. Chuẩn bị DB compose đã migrate xong (hoặc sau khi fix BUG-709) và `.env` do `npm run sme:up` sinh; khởi động lại `backend` bằng `docker compose up -d backend` (hoặc `npm run sme:up` sau khi BUG-708/709 được fix).
2. Chờ app start (log `openerp-backend ... started in ~9s` trên DB đã migrate) rồi gọi `curl -i http://localhost:8088/q/health/ready`.
3. Quan sát HTTP 503, `Database connections health check` DOWN với `DataSource 'read': Connection to localhost:5432 refused`, `<default>` UP, Redis UP.
4. Kiểm tra env container: `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres-primary:5432/openerp`, `QUARKUS_DATASOURCE_READ_JDBC_URL` không được set.
5. Chờ quá healthcheck (`start_period 120s` + `retries 18 × interval 10s`) → container bị đánh dấu unhealthy; `sme:status` báo không đủ 4 healthy.

## 3. Expected / Actual

- **Expected:** `docker-compose.yml` chạy stack SME mặc định (không read-replica) với backend `/q/health/ready` trả 200 UP (DB primary + Redis); healthcheck container healthy; 4/4 service healthy. Nếu read datasource không dùng trong SME, nó phải fallback về primary hoặc bị tắt khỏi health check thay vì trỏ `localhost:5432/openerp_dev`.
- **Actual:** `/q/health/ready` luôn 503 DOWN do datasource `read` trỏ `localhost:5432/openerp_dev`; backend không bao giờ healthy trong compose mặc định; chỉ hết khi QA can thiệp env `QUARKUS_DATASOURCE_READ_*`.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** chặn AC-S22-07 (4 container healthy, healthcheck `/q/health/ready` 200), NFR-S22-06; `npm run sme:up` sẽ timeout/fail dù build và migration đã sửa; người dùng SME không thể first-run/đăng nhập theo hướng dẫn. Lỗi độc lập với BUG-707 (BUG-707 chỉ set primary/env onboarding/healthcheck timing/frontend URL) và BUG-709 (roles).
- **Đề xuất:** với topology SME 1 Postgres (không read replica), cấu hình read datasource dùng chung primary: truyền trong `docker-compose.yml` `QUARKUS_DATASOURCE_READ_JDBC_URL=${QUARKUS_DATASOURCE_JDBC_URL}` (hoặc `jdbc:postgresql://postgres-primary:5432/openerp`), `QUARKUS_DATASOURCE_READ_USERNAME`/`PASSWORD` tương ứng; hoặc trong `application.properties` cho default `quarkus.datasource.read.jdbc.url` fallback về `${QUARKUS_DATASOURCE_JDBC_URL:...}` và tắt health check read khi không cấu hình (`quarkus.datasource.read.health-exclude=true` nếu phù hợp) — chọn giải pháp giữ nguyên khả năng cấu hình read-replica qua env cho scale-out sau này. Kiểm chứng `docker compose up -d` → `/q/health/ready` 200 UP với `read` + `<default>` + Redis UP; `sme:status`/`sme:doctor` 4/4 healthy.
- **QA/PM gate:** QA không sửa compose/config; chuyển PM giao `sdlc-developer`; retest 1.3 chạy lại `npm run sme:up` sạch (cùng BUG-708/709/711/713) và `sme:doctor` trước khi xem xét AC-S22-07.

## 5. Fix vòng 3 (2026-12-18)

> Trạng thái fix: **Resolved** — Developer đã sửa và kiểm chứng thật trên backend container mới với PostgreSQL 16 + Redis thật; chờ QA retest TR-S22-001 1.3 xác nhận Verified/Done. Bug chưa được đánh Verified/Closed.

- **Nguyên nhân gốc:** `application.properties` khai báo `quarkus.datasource.read.jdbc.url=${QUARKUS_DATASOURCE_READ_JDBC_URL:jdbc:postgresql://localhost:5432/openerp_dev}` (và username/password dev). Compose SME chỉ truyền `QUARKUS_DATASOURCE_JDBC_URL/USERNAME/PASSWORD` của primary, không có read replica → trong container read datasource trỏ `localhost:5432/openerp_dev` → health check `read` DOWN → `/q/health/ready` 503.
- **File sửa:** `src/backend/src/main/resources/application.properties` — read datasource fallback về primary đã cấu hình (hỗ trợ lồng placeholder):
  - `quarkus.datasource.read.jdbc.url=${QUARKUS_DATASOURCE_READ_JDBC_URL:${QUARKUS_DATASOURCE_JDBC_URL:jdbc:postgresql://localhost:5432/openerp_dev}}`
  - `quarkus.datasource.read.username=${QUARKUS_DATASOURCE_READ_USERNAME:${QUARKUS_DATASOURCE_USERNAME:openerp}}`
  - `quarkus.datasource.read.password=${QUARKUS_DATASOURCE_READ_PASSWORD:${QUARKUS_DATASOURCE_PASSWORD:openerp_dev_password}}`
  - `docker-compose.yml`: cập nhật comment nêu rõ topology SME 1 Postgres dùng fallback primary; scale-out đặt `QUARKUS_DATASOURCE_READ_JDBC_URL/_USERNAME/_PASSWORD` qua extra compose/K8s env. Không đổi `openerp.datasource.read.enabled` (mặc định `false`), không đổi test profile/read-replica routing; khả năng override replica qua env giữ nguyên.
- **Kiểm chứng thật:**
  - Build lại backend image từ source (exit 0), chạy container với env tương đương compose (chỉ có `QUARKUS_DATASOURCE_JDBC_URL/USERNAME/PASSWORD` trỏ Postgres nội bộ, **không set** `QUARKUS_DATASOURCE_READ_*`) trên PostgreSQL 16 sạch + Redis thật: `GET /q/health/ready` → **HTTP 200**, `status: "UP"`, checks gồm `Redis connection health check: UP` (`default: PONG`) và `Database connections health check: UP` với `read: "UP"`, `<default>: "UP"` (JSON lưu `.tmp/s22-fix3/health-ready.json`); container đạt **healthy** (`docker inspect` → `healthy`). Log: `.tmp/s22-fix3/evidence-container-check.log`.
  - Regression backend tests trên DB sạch `openerp_test_s22_fix3` (PostgreSQL 16 + Redis thật, không H2/mock): `java -Dtest=PlatformTenantModuleApiTest,PlatformTenantApiTest,PlatformAuthApiTest,ModuleFoundationIntegrationTest,ModuleBoundaryArchitectureTest test` → `Tests run: 25, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS (log `.tmp/s22-fix3/mvn-test-regression.log`).
- **Chưa chạy / giới hạn:** Chưa chạy full backend test suite / các test read-replica (`ReadReplicaTestProfile`, `ReplicaLagProbeIntegrationTest`) trong vòng 3 và chưa chạy full `npm run sme:up` (QA retest 1.3 sẽ xác nhận 4/4 healthy). Cấu hình `application.properties` nested placeholder đã được chứng minh qua boot container thật.

## 6. QA retest TR-S22-001 1.3 (2026-12-18) — Pass / Verified/Done

**Baseline retest:** container `openerp-backend` chạy từ `docker-compose.yml` (image `openerp/openerp-backend:sme-local`) trên volume Postgres mới, không truyền bất kỳ biến `QUARKUS_DATASOURCE_READ_*` nào; log sanitized tại `../08_testing/evidence/s22-qa-2026-12-18-r3/`.

- **Env container (sanitized, `docker inspect`):** chỉ có `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres-primary:5432/openerp`, `QUARKUS_DATASOURCE_USERNAME`, `QUARKUS_DATASOURCE_PASSWORD`, `QUARKUS_REDIS_HOSTS`; **không có** `QUARKUS_DATASOURCE_READ_JDBC_URL/_USERNAME/_PASSWORD` → đúng cấu hình SME 1 Postgres, fallback trong `application.properties` hoạt động.
- **Readiness:** `GET http://localhost:8088/q/health/ready` → **HTTP 200**, `status: "UP"`; `Redis connection health check: UP` (`default: "PONG"`); `Database connections health check: UP` với `read: "UP"` và `"<default>": "UP"`. Kiểm tra lại sau warm restart (`docker compose restart backend`) vẫn 200 UP.
- **Log backend:** `grep` log first boot container `openerp-backend` cho `localhost:5432/openerp_dev`, `DataSource 'read'`, `Reporting health down` → **0** kết quả; container `healthy` (không unhealthy sớm trong boot đầu).
- **Sme doctor/status:** `sme:status` → `all 4 services healthy: yes`; `sme:doctor` → PASS 13/13 (gồm `backend.ready — status=UP checks=2`).
- **Kết luận:** fallback read datasource về primary qua biến `QUARKUS_DATASOURCE_*` hoạt động trên compose mặc định — **Verified/Done** (QA chuyển trạng thái; PM quyết định đóng item). Khả năng override read replica qua env vẫn giữ nguyên theo thiết kế (không chạy lại test read-replica trong vòng này).
- **Bằng chứng:** [qa-r3-health-ready.json](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-health-ready.json) · [qa-r3-health-inspect.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-health-inspect.log) · [qa-r3-backend-first-boot.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-backend-first-boot.log) · [qa-r3-fresh-db-and-containers.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-fresh-db-and-containers.log) · [qa-r3-warm-restart.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-warm-restart.log) · [qa-r3-first-status-doctor.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-first-status-doctor.log).

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | QA tạo bug từ Phase A retest TR-S22-001 1.2: backend compose `/q/health/ready` 503 DOWN do read datasource mặc định `localhost:5432/openerp_dev`; trạng thái Open, severity High | QA retest 2026-12-18; evidence `../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-compose-backend-readiness-fail.log` |
| 0.2 | 2026-12-18 | Developer fix vòng 3: fallback read datasource về primary qua biến `QUARKUS_DATASOURCE_*` trong `application.properties`; container backend thật `/q/health/ready` 200 UP (`read` + `<default>` + Redis UP), container healthy, 25 test regression PASS trên DB sạch; chuyển trạng thái **Resolved** (chờ QA retest 1.3) | Developer fix vòng 3 — xem mục 5; log `.tmp/s22-fix3/health-ready.json`, `.tmp/s22-fix3/evidence-container-check.log`, `.tmp/s22-fix3/mvn-test-regression.log` |
| 0.3 | 2026-12-18 | QA retest TR-S22-001 1.3 trên container compose thật (env inspect không có `QUARKUS_DATASOURCE_READ_*`): `/q/health/ready` 200 UP (`read` UP, `<default>` UP, Redis PONG); log 0 lỗi read/localhost:5432/openerp_dev; healthy cold + warm restart; `sme:doctor` 13/13 → chuyển trạng thái **Verified/Done** | QA retest 2026-12-18; TR-S22-001 1.3 §13; evidence `../08_testing/evidence/s22-qa-2026-12-18-r3/` |
