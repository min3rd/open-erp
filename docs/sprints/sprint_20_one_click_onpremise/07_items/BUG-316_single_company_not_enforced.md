# BUG-316 — `SINGLE_COMPANY` không được thực thi: không seed first-run, đăng ký tenant thứ hai vẫn 201, API setup/deployment context không tồn tại

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-316 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — chế độ single-company không chặn đăng ký công khai; first-run không tạo tenant/admin; AC-S20-04/05 không thể Pass / **In Review — enforcement/API Pass; auto-bootstrap path bị chặn bởi BUG-320 (retest TR-S20-001 1.1)** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.0) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 / Docker 29.6.2; image `openerp-backend-onprem:1.0.0` và bản diagnostic glibc; PostgreSQL 16.16 sạch |
| Input / dependency / write scope | `AC-S20-04`, `AC-S20-05`; `ADR-S20-001`; `DES-DB-S20-001` §3–4; `DES-API-S20-001` §3.1–3.4 / `TASK-588`, `TASK-589` / `src/backend/**` first-run/deployment mode, `src/frontend/web/**` |

## 1. Hiện tượng và hệ quả

Bundle production được start với `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` trên database sạch:

- Sau khi migrate, DB chỉ có tenant `system`; **không** có tenant `BUSINESS`/admin nào được seed.
- `POST /api/v1/auth/register/business` trả **201** và tạo tenant BUSINESS mới; gọi lần hai tạo tenant BUSINESS thứ hai (DB có `system`, `qa-s20-a`, `qa-s20-b`).
- `GET /api/v1/setup/status` trả **401** và `GET /api/v1/deployment/context` (với Bearer token hợp lệ) trả **404** — không có endpoint first-run/setup/context như DES-API-S20-001.
- Không có code đọc `openerp.deployment.mode`; `AuthService.registerBusiness` không có guard `SINGLE_COMPANY`.
- Không có UI first-run/single-company (FEAT-67/TASK-589 `Blocked — Not Implemented`), nên không có empty state/tenant switcher để kiểm.

Hệ quả: một khách on-prem có thể tạo nhiều công ty qua API công khai; first-run không tạo đúng 1 tenant `BUSINESS` + 1 `TENANT_ADMIN`; support mode/audit không có; AC-S20-04/05 không đạt. Đây là trạng thái đã được Developer ghi `Blocked — Not Implemented`, nhưng QA ghi nhận hành vi thực tế của artifact bàn giao để PM theo dõi gate.

## 2. Tái hiện

1. Tạo DB sạch `openerp_qa_s20c` trên PostgreSQL 16 thật; start backend bundle prod với `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, secret mount đúng; chờ `/q/health/ready` 200.
2. `GET /api/v1/setup/status` → 401; đăng nhập admin (nếu có) rồi `GET /api/v1/deployment/context` → 404.
3. `POST /api/v1/auth/register/business` body hợp lệ (admin email `qa.a@example.test`, tenant slug `qa-s20-a`) → 201.
4. `POST /api/v1/auth/register/business` lần hai (slug `qa-s20-b`) → 201.
5. `select slug,type,status from tenants;` → `system|SYSTEM|ACTIVE`, `qa-s20-a|BUSINESS|ACTIVE`, `qa-s20-b|BUSINESS|ACTIVE`.

## 3. Actual và expected

- **Actual:** không seed first-run; đăng ký công khai tạo tenant thứ hai; setup/context API thiếu; không có UI/support mode.
- **Expected:** first-run tạo đúng 1 tenant `BUSINESS` ACTIVE + 1 `TENANT_ADMIN`; đăng ký tenant thứ hai bị từ chối bằng mã nghiệp vụ + audit; `setup/status`/`first-run`/`deployment/context` hoạt động; UI ẩn tenant switcher/platform portal; support mode CLI TTL + audit.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA TR-S20-001 1.0 / `8281238e` + working tree / image diagnostic glibc + PostgreSQL sạch | Health 200; register business lần 1 = 201; lần 2 = 201; tenants = system + 2 BUSINESS; setup status 401; deployment context 404 | **Fail — Open** | `logs/sprint20-qa/reg-A.out`, `reg-B.out`, `setup-status.out`, `deploy-context.out`; QA 2026-12-08 |
| Lần 2 / QA `TR-S20-001` **1.1** / D2 rebuild / `qa2-postgres` sạch / image `openerp-backend-onprem:qa2` | `GET /setup/status` → 200 `SINGLE_COMPANY/NOT_INSTALLED`; `GET /deployment/context` → 200 `single_company=true, registration_enabled=false`; register business → 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`; personal → 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED`; `POST /setup/first-run` (bootstrap secret, mật khẩu đạt policy) → 200 tạo **1 BUSINESS + 1 TENANT_ADMIN**; rerun same → 200 `already_completed=true`; payload khác → 409 `SETUP_CONFLICT`; support enable 200 / second 409 / disable 200 + audit; sau first-run đăng ký thứ hai 403 **có** audit `DEPLOYMENT_REGISTRATION_BLOCKED\|DENIED`. **Tuy nhiên auto-bootstrap (mật khẩu installer sinh) FAIL → BUG-320**; audit denial trước first-run thiếu → BUG-323; UI browser Not Run | **Pass enforcement/API — In Review (auto-bootstrap blocked BUG-320)** | `logs/s20qa2/first-run.json`, `first-run-same.json`, `first-run-conflict.json`, `reg-business.json`, `reg-personal.json`, `support-*.json`, SQL `tenants`/`platform_audit_logs`; QA 2026-12-08 |

Yêu cầu sửa:
- Triển khai `DeploymentModeService`/`deployment_settings` + first-run transaction idempotent (1 tenant/1 admin) và guard đăng ký tenant thứ hai theo `DES-DB-S20-001`/`DES-API-S20-001`.
- Thêm API setup/context, UI single-company, support mode CLI + audit theo TASK-588/589.
- QA retest: DB sạch → first-run đúng 1/1; rerun idempotent; đăng ký lần hai 4xx + audit; UI Desktop/Mobile.

## 5. Bàn giao

Files: `src/backend/src/main/java/**` (deployment mode/first-run), migration mới, `src/frontend/web/**`, `src/frontend/shared/**`. Không commit; QA retest trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Migration | `V10.3.0 deployment_settings`, `V10.3.1 support_sessions`, `V10.3.2 backup/upgrade_runs`, `V10.3.3 grants`; seed SAAS chỉ first-run khi có tenant BUSINESS |
| First-run | startup tự seed trên DB sạch: `d2-company|BUSINESS` + `admin@d2.test`; `FIRST_RUN_COMPLETED_BY_BOOTSTRAP` |
| API | `GET /api/v1/setup/status` 200 `TENANT_READY`; `GET /api/v1/deployment/context` 200 `single_company=true`, `registration_enabled=false`; first-run idempotent 200 `already_completed=true`; payload khác 409 `SETUP_CONFLICT` |
| Registration guard | business 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`; personal 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED`; chỉ 1 BUSINESS trong DB |
| Audit | `DEPLOYMENT_FIRST_RUN_COMPLETED\|SUCCESS`, `DEPLOYMENT_REGISTRATION_BLOCKED\|DENIED` trong `platform_audit_logs` |
| Setup token (wizard) | `OPENERP_SETUP_TOKEN_FILE` được stage; DB `deployment_settings.setup_token_hash` armed; POST `/setup/first-run` chỉ với `setup_token` → 200, sau đó `TENANT_READY` |
| Support mode | enable 200, second enable 409 `SUPPORT_SESSION_ALREADY_ACTIVE`, disable 200; audit enabled/disabled |
| UI | `/setup` 3 bước, `/forbidden`, DeploymentService, ẩn tenant switcher; build web Pass; browser Desktop/Mobile **Not Run** |
| Còn lại | plugin default 4 pending do bootstrap in-process unreachable (không chặn AC first-run); QA xác nhận UI |

Evidence: `logs/sprint20-d2/setup-status.json`, `deployment-context.json`, `register-business.out`, `register-personal.out`, `first-run-same.json`, `first-run-conflict.json`, `support-*.json`.
