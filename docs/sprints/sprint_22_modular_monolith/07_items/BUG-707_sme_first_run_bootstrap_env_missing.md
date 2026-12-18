# [BUG-707] Cụm SME 1 lệnh thiếu cấu hình onboarding: không set `OPENERP_DEPLOYMENT_MODE`/`OPENERP_BOOTSTRAP_SECRET`, `%prod.openerp.frontend.url` bỏ qua `OPENERP_FRONTEND_URL`, healthcheck `start_period` ngắn

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-707 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest TR-S22-001 1.2, 2026-12-18) trong phạm vi 4 hạng mục fix BUG-707** — env/onboarding/frontend URL/healthcheck đã kiểm chứng thật; **caveat:** E2E `npm run sme:up` 4/4 healthy vẫn **Fail** do bug mới [BUG-708](BUG-708_sme_web_image_build_fails_shared_angular_resolution.md)/[BUG-709](BUG-709_sme_fresh_db_missing_plugin_control_roles.md)/[BUG-710](BUG-710_compose_backend_read_datasource_readiness_down.md), AC-S22-07 Fail |
| Reporter / owner đề xuất | `sdlc-pm` (rà soát cấu hình trước khi chạy SME stack) / `sdlc-developer` — `docker-compose.yml`, `scripts/sme/up.mjs`, `src/backend/src/main/resources/application.properties` |
| AC / dependency | AC-S22-07 (hạ tầng SME 1 lệnh, first-run/onboarding); AC-S22-01; [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [DES-ARCH-S22-001](../06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) §6–§7; [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) 1.1 (AC-07 Blocked) |
| Component / write scope đề xuất | `docker-compose.yml` (backend env/healthcheck), `scripts/sme/up.mjs` (sinh `.env`/hướng dẫn onboarding), `src/backend/src/main/resources/application.properties` (`%prod.openerp.frontend.url`), bug file này; PM cập nhật docs sau |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2 (uncommitted; không commit/push) |

## 1. Hiện tượng và bằng chứng (rà soát mã cấu hình trước khi chạy `sme:up`)

1. **Thiếu deployment mode + bootstrap secret trong compose SME**: `docker-compose.yml` service `backend` truyền `QUARKUS_PROFILE=prod`, DB/Redis/AES/JWT/storage/mail nhưng **không** truyền `OPENERP_DEPLOYMENT_MODE` và `OPENERP_BOOTSTRAP_SECRET`. Hệ quả theo code:
   - `DeploymentStateService` mặc định `openerp.deployment.mode` = `SAAS` (`defaultValue = "SAAS"`); `FirstRunService.firstRun` từ chối `403 SETUP_MODE_NOT_SINGLE_COMPANY` nếu không phải `SINGLE_COMPANY` → first-run qua API/UI không chạy được trên cụm SME mặc định.
   - `SetupResource`/`FirstRunService.validateBootstrapSecret` đọc `Optional<String> openerp.bootstrap.secret`; nếu rỗng thì mọi first-run trả `401 SETUP_BOOTSTRAP_SECRET_INVALID` (kể cả khi đã đặt `SINGLE_COMPANY`).
   - `scripts/sme/up.mjs` `ensureEnvFile()` chỉ sinh `OPENERP_DB_*`, `OPENERP_REDIS_PASSWORD`, `OPENERP_SECURITY_AES_KEY`, `OPENERP_HTTP_PORT`, `OPENERP_BACKEND_PORT`, `OPENERP_FRONTEND_URL`, `OPENERP_CORS_ORIGINS`, `OPENERP_MAIL_MOCK` — không sinh bootstrap secret và không hướng dẫn người dùng hoàn tất first-run.
2. **`%prod.openerp.frontend.url` hardcode**: `application.properties` dòng `%prod.openerp.frontend.url=https://openerp.9ms.io.vn` không tham chiếu `OPENERP_FRONTEND_URL`, trong khi compose truyền `OPENERP_FRONTEND_URL=http://localhost:8080`. Trên cụm SME local, link công khai/email dùng `openerp.frontend.url` sẽ trỏ ra domain production thay vì URL cấu hình (vi phạm nguyên tắc config-driven URL).
3. **Healthcheck `start_period` ngắn**: `docker-compose.yml` backend healthcheck `start_period: 60s`, `retries: 12`; boot smoke thật trên host đã 72–92 giây cho lần đầu (79 migration + 10 PU), trong container có thể lâu hơn → container có thể bị đánh dấu `unhealthy` trước khi kịp ready trong lần `sme:up` đầu tiên.
4. Chưa chạy thực tế `npm run sme:up` tại thời điểm ghi bug (môi trường cũ còn container `openerp-postgres-primary`/`openerp-redis` của compose cũ; Main Session đã cho phép dừng/tạo lại container và giữ volume cũ). QA sẽ xác nhận sau khi fix.

## 2. Expected / Actual

- **Expected:** `npm run sme:up` trên môi trường sạch dựng 4 container healthy, web phục vụ `/` + `/modules/<key>/main.js` + proxy `/api/`, và người dùng có thể hoàn tất onboarding SME (SINGLE_COMPANY first-run) bằng `OPENERP_BOOTSTRAP_SECRET` được sinh tự động trong `.env` (không in ra log); `OPENERP_FRONTEND_URL` được tôn trọng ở profile `prod`; healthcheck đủ thời gian cho lần boot đầu.
- **Actual:** thiếu cấu hình → first-run trả 403/401 trên cụm SME mặc định; `%prod.openerp.frontend.url` bỏ qua env; healthcheck có thể unhealthy sớm.

## 3. Hướng xử lý đề xuất

- `docker-compose.yml` backend environment: thêm `OPENERP_DEPLOYMENT_MODE: ${OPENERP_DEPLOYMENT_MODE:-SINGLE_COMPANY}` và `OPENERP_BOOTSTRAP_SECRET: ${OPENERP_BOOTSTRAP_SECRET:-}` (giá trị lấy từ `.env` do `up.mjs` sinh, không hardcode); nới healthcheck `start_period: 120s`, `retries: 18` (hoặc phù hợp thực tế boot).
- `scripts/sme/up.mjs`: thêm `OPENERP_BOOTSTRAP_SECRET` (random) và `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` vào defaults của `.env`; in hướng dẫn ngắn: mở web → setup first-run, nhập bootstrap secret đọc từ `.env` (không in giá trị secret); cập nhật help/next steps.
- `application.properties`: `%prod.openerp.frontend.url=${OPENERP_FRONTEND_URL:https://openerp.9ms.io.vn}` (và kiểm tra `%staging` tương tự nếu cần).
- Cập nhật test/verify: `docker compose config` đủ env; rebuild backend artifact; QA chạy thật `npm run sme:up` + first-run để xác nhận.

## 5. Fix

> Trạng thái fix: **Resolved** — Developer đã sửa, build lại backend artifact và kiểm chứng tĩnh/compose config; chờ QA chạy `npm run sme:up` thật để xác nhận Verified/Done tại TR-S22-001. Bug chưa được đánh Verified/Closed.

### 5.1 Nguyên nhân gốc

- `docker-compose.yml` service `backend` không truyền `OPENERP_DEPLOYMENT_MODE` và `OPENERP_BOOTSTRAP_SECRET`: `DeploymentStateService` mặc định `SAAS` → `FirstRunService.firstRun` trả `403 SETUP_MODE_NOT_SINGLE_COMPANY`; khi đã đặt `SINGLE_COMPANY` nhưng thiếu secret thì `FirstRunService.validateBootstrapSecret`/`SetupResource` trả `401 SETUP_BOOTSTRAP_SECRET_INVALID`.
- `scripts/sme/up.mjs` `ensureEnvFile()` không sinh hai biến trên và "Next steps" không hướng dẫn first-run.
- `src/backend/src/main/resources/application.properties` hardcode `%prod.openerp.frontend.url=https://openerp.9ms.io.vn` (và `%staging`) nên bỏ qua `OPENERP_FRONTEND_URL` do compose truyền vào.
- Healthcheck backend `start_period: 60s`/`retries: 12` ngắn hơn thời gian boot lần đầu trên host (72–92 giây cho 79 migration + 10 persistence unit), có thể bị đánh dấu `unhealthy` sớm trong container.
- `deployments/docker/docker-compose.prod.yml` là file override chỉ pin image backend/web cho môi trường prod và được chạy cùng `docker-compose.yml`; nó kế thừa nguyên `environment` và `healthcheck` từ compose base nên không cần khai báo lặp (đã kiểm chứng bằng `docker compose -f docker-compose.yml -f deployments/docker/docker-compose.prod.yml config`).

### 5.2 File đã sửa

- `docker-compose.yml`
- `scripts/sme/up.mjs`
- `src/backend/src/main/resources/application.properties`
- `docs/sprints/sprint_22_modular_monolith/07_items/BUG-707_sme_first_run_bootstrap_env_missing.md`

### 5.3 Thay đổi đã thực hiện

- `docker-compose.yml` backend `environment`: thêm `OPENERP_DEPLOYMENT_MODE: ${OPENERP_DEPLOYMENT_MODE:-SINGLE_COMPANY}` và `OPENERP_BOOTSTRAP_SECRET: ${OPENERP_BOOTSTRAP_SECRET:-}` (lấy từ `.env` do `up.mjs` sinh, không hardcode giá trị thật; vẫn override được qua `.env`/env).
- `docker-compose.yml` backend `healthcheck`: nới `start_period: 120s`, `retries: 18` (có comment giải thích lần boot đầu chạy V1..V12 + warm 10 PU); healthcheck 3 service còn lại giữ nguyên.
- `scripts/sme/up.mjs`:
  - `ensureEnvFile()` bổ sung defaults `OPENERP_DEPLOYMENT_MODE` (`process.env.OPENERP_DEPLOYMENT_MODE` nếu có, mặc định `SINGLE_COMPANY`) và `OPENERP_BOOTSTRAP_SECRET` (`randomBytes(24).toString('hex')`, 48 ký tự hex). Chỉ append key còn thiếu vào `.env` hiện có, giữ nguyên giá trị cũ (idempotent); không ghi giá trị secret ra log.
  - Cập nhật help và "Next steps": mở `http://localhost:<port>/setup` (root `/` redirect login có link setup) để hoàn tất first-run; nhắc bootstrap secret nằm ở `OPENERP_BOOTSTRAP_SECRET` trong `.env` (không in giá trị) và `npm run sme:down` dừng nhưng giữ volume.
- `src/backend/src/main/resources/application.properties`: `%prod.openerp.frontend.url=${OPENERP_FRONTEND_URL:https://openerp.9ms.io.vn}`; `%staging.openerp.frontend.url=${OPENERP_FRONTEND_URL:https://staging.openerp.9ms.io.vn}` (giữ default cũ khi không set env).
- Không khai báo thêm property bootstrap/mode trong `application.properties`: Quarkus/SmallRye map env `OPENERP_BOOTSTRAP_SECRET` → `openerp.bootstrap.secret`, `OPENERP_DEPLOYMENT_MODE` → `openerp.deployment.mode` (đối chiếu `SetupResource`/`FirstRunService`/`DeploymentStateService` đều dùng `@ConfigProperty` các key này).
- Rà `%prod.*` khác: JWT key paths, AES key, CORS origins đã dùng env; còn `mp.jwt.verify.issuer`/`smallrye.jwt.new-token.issuer` hardcode domain và `quarkus.mailer.from` có default domain (có `QUARKUS_MAILER_FROM` để override). Các mục này không chặn trực tiếp first-run SME nên không sửa trong BUG-707 (tránh đổi contract JWT/email ngoài phạm vi); ghi nhận cho rà soát cấu hình sau.
- Lưu ý hành vi UI/API hiện có (không đổi code): trang `/setup` dùng trường "Setup token" để trống vẫn hoàn tất được khi backend đã cấu hình `OPENERP_BOOTSTRAP_SECRET`, vì `SetupResource.resolveBootstrapSecret(null)` fallback về secret cấu hình phía server; gọi API trực tiếp gửi header `X-OPENERP-BOOTSTRAP-SECRET` với giá trị trong `.env`.

### 5.4 Kiểm chứng

- `docker compose config -q` → exit `0` (không có `.env` local; tạo dummy env tạm trên dòng lệnh, không ghi vào file).
- `OPENERP_BOOTSTRAP_SECRET=dummy docker compose config | grep -A2 -E "OPENERP_BOOTSTRAP_SECRET|OPENERP_DEPLOYMENT_MODE|start_period|retries"` → backend có `OPENERP_BOOTSTRAP_SECRET: dummy` (giá trị dummy chỉ truyền qua env shell), `OPENERP_DEPLOYMENT_MODE: SINGLE_COMPANY`, healthcheck backend `retries: 18`, `start_period: 2m0s`; healthcheck postgres/redis/web giữ nguyên (`10s/12`, `5s/12`, `15s/12`).
- `OPENERP_BOOTSTRAP_SECRET=dummy docker compose -f docker-compose.yml -f deployments/docker/docker-compose.prod.yml config | grep -E "OPENERP_BOOTSTRAP_SECRET|OPENERP_DEPLOYMENT_MODE|openerp-backend" -A2` → override prod kế thừa đủ 2 env trên từ base (exit `0`).
- `node --check scripts/sme/up.mjs` → exit `0`; `node --check scripts/sme/lib/common.mjs` → exit `0`; `node scripts/sme/up.mjs --help` → exit `0`, help hiển thị thông tin `.env` tự sinh gồm `OPENERP_BOOTSTRAP_SECRET` và `OPENERP_DEPLOYMENT_MODE`.
- `mvn -o -f src/backend/pom.xml -DskipTests package` → `BUILD SUCCESS`, exit `0` (48.9s); kiểm tra `src/backend/target/classes/application.properties` và `quarkus-app/app/openerp-backend-1.0.0-SNAPSHOT.jar` đều chứa `%prod.openerp.frontend.url=${OPENERP_FRONTEND_URL:https://openerp.9ms.io.vn}`.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` → `errors: []`, exit `0` (60 markdown files, 867 links, 811 items).
- Chưa chạy: `npm run sme:up` thật (container cũ đang chạy; QA sẽ chạy sau), chưa sinh `.env` local, chưa test first-run runtime/Docker image build mới — để QA xác nhận ở bước 08.

### 5.5 Ghi chú bàn giao — QA cần kiểm khi chạy `sme:up`

- Dừng/tạo lại stack theo chỉ thị PM (giữ volume cũ nếu cần) rồi chạy `npm run sme:up`:
  - `.env` sinh mới hoặc append key còn thiếu có `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` và `OPENERP_BOOTSTRAP_SECRET=<48 hex>`; chạy lại `sme:up` lần 2 giữ nguyên giá trị cũ (idempotent); output/log không in secret.
  - Container `openerp-backend` nhận đủ 2 env (kiểm qua `docker inspect`/compose config, không dán giá trị secret vào TR/evidence).
  - `npm run sme:up` đạt 4 container healthy, exit `0` trong timeout mặc định 300s; backend không bị `unhealthy` sớm trong lần boot đầu (start_period 120s, retries 18).
  - First-run API `POST /api/v1/setup/first-run` với header `X-OPENERP-BOOTSTRAP-SECRET` lấy từ `.env` trả `200` (không còn `403 SETUP_MODE_NOT_SINGLE_COMPANY`/`401 SETUP_BOOTSTRAP_SECRET_INVALID`); UI `/setup` hoàn tất wizard → `/api/v1/setup/status` đạt `READY`; xác nhận secret sai vẫn bị `401` (nếu test qua header).
  - `OPENERP_FRONTEND_URL` có hiệu lực ở profile `prod`: với `OPENERP_FRONTEND_URL=http://localhost:8080` từ compose, các URL công khai/email dùng `openerp.frontend.url` trỏ về URL local; nếu không set env vẫn default `https://openerp.9ms.io.vn`.
- Không sửa `V12*.sql`, không đổi API contract; nếu QA phát hiện thêm thiếu cấu hình onboarding, mở bug mới theo chỉ thị PM.

## 6. QA retest TR-S22-001 1.2 (2026-12-18) — Pass phạm vi fix BUG-707 / Verified/Done có caveat

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix vòng 2 (uncommitted); chạy thật `npm run sme:up` từ môi trường sạch (sinh `.env` + JWT key, build image), backend container từ image `openerp/openerp-backend:sme-local` + PostgreSQL 16 `openerp-postgres-primary` DB `openerp` mới + Redis `openerp-redis`; web dist fix vòng 2 phục vụ qua QA nginx tạm `http://localhost:8080` (QA harness do `sme:up` bị chặn bởi bug mới bên dưới); backend `:8088`; Playwright Chromium Desktop `1440×1000` + Mobile `390×844`. Chi tiết TR-S22-001 1.2 §12.

- **`.env` sinh tự động (Pass):** `npm run sme:up` sinh `.env` với 12 key bắt buộc, gồm `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_BOOTSTRAP_SECRET` dạng **48 ký tự hex** (giá trị không in ra log/evidence), `OPENERP_FRONTEND_URL=http://localhost:8080`, `OPENERP_DB_NAME=openerp`, `OPENERP_DB_USER=openerp`, `OPENERP_HTTP_PORT=8080`, `OPENERP_BACKEND_PORT=8088`, `OPENERP_CORS_ORIGINS=http://localhost:8080`, `OPENERP_MAIL_MOCK=true`; kiểm tra `A1-1…A1-4` Pass (`qa-s22-retest2-setup-onboarding.log`). Không kiểm tra lại tính idempotent khi chạy `sme:up` lần 2 (lần 1 fail tại build web — BUG-708).
- **Env compose backend (Pass, sanitized):** container backend dựng từ `docker-compose.yml` nhận `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_FRONTEND_URL=http://localhost:8080`, `OPENERP_BOOTSTRAP_SECRET` có độ dài 48 (không ghi giá trị), `QUARKUS_PROFILE=prod`; healthcheck cấu hình `start_period: 2m0s`, `retries: 18` (log `qa-s22-retest2-compose-backend-readiness-fail.log` phần env/healthcheck config).
- **First-run / onboarding thật (Pass, `scripts/qa/s22-retest2-setup-onboarding.mjs`: 16 Pass / 0 Fail / 0 Info):**
  - Trước first-run: `GET /api/v1/setup/status` (qua web proxy) → 200 `SETUP_STATUS_SUCCESS`, `state: NOT_INSTALLED`, `mode: SINGLE_COMPANY`; `/setup` render Desktop + Mobile (stable ID `#core-setup-*`, i18n, overflow=0, 0 app console.error) — ảnh `retest2-first-run-setup-desktop.png`, `retest2-first-run-setup-mobile.png`.
  - Negative: `POST /api/v1/setup/first-run` với header `X-OPENERP-BOOTSTRAP-SECRET` sai → **401** `SETUP_BOOTSTRAP_SECRET_INVALID` (`success:false`).
  - Positive: `POST /api/v1/setup/first-run` qua web proxy với header `X-OPENERP-BOOTSTRAP-SECRET` lấy từ `.env` (chỉ đọc trong shell, không ghi vào evidence) + company `QA S22 Demo`/slug `qa-s22-demo`/admin `qa-admin@example.com` → **200** `SETUP_FIRST_RUN_SUCCESS`, `state: TENANT_READY`, `tenant_slug: qa-s22-demo`; status sau đó `READY`, `first_run_completed: true`, `plugins: total 10 / active 10 / pending 0 / failed 0`; login API 200 `AUTH_LOGIN_SUCCESS` role `TENANT_ADMIN`; `/api/v1/modules` và `/api/v1/tenant/modules` 10 ACTIVE.
  - UI: `/login` Desktop + Mobile → đăng nhập → `/dashboard` hiển thị tenant QA S22 Demo, topbar, 0 app console.error/0 pageerror/0 plugin runtime request, mobile overflow=0, hamburger `#core-topbar-mobile-menu-btn` — ảnh `retest2-onboarding-login-desktop.png`, `retest2-onboarding-login-mobile.png`, `retest2-onboarding-dashboard-desktop.png`, `retest2-onboarding-dashboard-mobile.png` (evidence `08_testing/evidence/s22-qa-2026-12-18/`).
- **`OPENERP_FRONTEND_URL` có hiệu lực ở profile `prod` (Pass):** `B707-1` — tạo onboarding invite qua API chính thức, link trả về có prefix `http://localhost:8080/apps/employee/onboarding?token=<redacted>` (không còn domain production `openerp.9ms.io.vn`) — log `qa-s22-retest2-api.log`.
- **Healthcheck không unhealthy sớm (Pass trong điều kiện QA harness):** cold boot container backend từ image SME trên DB mới (đã có role control-plane qua workaround BUG-709 + override read datasource của QA harness) với healthcheck mô phỏng compose (`start_period 120s`, `retries 18`, interval 10s): trạng thái `starting` từ `t=0…65s`, **`healthy` tại `t=69s`** (trong start_period 120s, không bị unhealthy sớm); Flyway 79 migration 50.039s, app started 66.795s — log `qa-s22-retest2-coldboot-measure.log`.
- **Kết luận phạm vi BUG-707:** cả 4 hạng mục fix của BUG-707 (sinh bootstrap/deployment env trong `.env` + compose, first-run 401/200 + onboarding READY, `OPENERP_FRONTEND_URL` hiệu lực, healthcheck `start_period 120s` không unhealthy sớm) đều Pass → **Verified/Done trong phạm vi BUG-707** (QA chuyển trạng thái; PM quyết định đóng item).
- **Caveat bắt buộc (không báo Pass `sme:up`):** chạy thật `npm run sme:up` trên môi trường sạch **vẫn FAIL**: exit 1 tại build web image ([BUG-708](BUG-708_sme_web_image_build_fails_shared_angular_resolution.md), High); sau workaround build backend, first boot DB sạch fail Flyway V11.0.0 thiếu role ([BUG-709](BUG-709_sme_fresh_db_missing_plugin_control_roles.md), High); sau workaround role, backend compose readiness 503 DOWN vì read datasource ([BUG-710](BUG-710_compose_backend_read_datasource_readiness_down.md), High). Vì vậy **AC-S22-07 vẫn Fail** và cần retest 1.3 sau khi các bug mới được sửa; first-run ở trên chạy trên QA harness hợp lệ về mặt code/env/sản phẩm nhưng không thay thế nghiệm thu `sme:up` end-to-end.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM tạo bug từ rà soát cấu hình trước vòng QA AC-S22-07; giao Developer fix | Rà soát `docker-compose.yml`/`up.mjs`/`application.properties`/`FirstRunService`; chỉ thị tiếp tục fix vòng 2 |
| 0.2 | 2026-12-18 | Developer fix theo work order PM: thêm env deployment mode/bootstrap secret + nới healthcheck backend, sinh 2 biến trong `.env` và hướng dẫn first-run ở `up.mjs`, `%prod`/`%staging.openerp.frontend.url` dùng `OPENERP_FRONTEND_URL`, rebuild artifact; chuyển trạng thái **Resolved** (chờ QA `sme:up` thật xác nhận Verified/Done) | Developer fix — xem mục 5 |
| 0.3 | 2026-12-18 | QA retest TR-S22-001 1.2: xác nhận 4 hạng mục fix BUG-707 (`.env` 48-hex secret + SINGLE_COMPANY + frontend URL, compose env, first-run sai secret 401/đúng secret 200 + status READY 10/10, onboarding login Desktop+Mobile, `OPENERP_FRONTEND_URL` hiệu lực qua onboarding link, healthcheck 120s + cold boot healthy 69s không unhealthy sớm) → chuyển **Verified/Done trong phạm vi BUG-707**; ghi rõ E2E `npm run sme:up` vẫn Fail do bug mới BUG-708/709/710, AC-S22-07 Fail, chưa đóng acceptance | QA retest 2026-12-18; TR-S22-001 1.2 §12; evidence `../08_testing/evidence/s22-qa-2026-12-18/` |
