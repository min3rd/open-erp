# BUG-320 — Mật khẩu admin do installer sinh không đạt policy first-run; auto first-run thất bại, cài một lệnh không có tenant/admin

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-320 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — on-premise cài một lệnh có thể kết thúc với chỉ tenant `SYSTEM`, 0 user, `first_run_completed_at = NULL`; không đăng nhập được, phải chạy setup API/wizard thủ công / **Done (QA) — retest D3 Pass** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.1) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 (D2) / Windows 10, Docker 29.6.2; PostgreSQL 16.16 sạch `qa2-postgres`; Redis 7.2; image `openerp-backend-onprem:qa2` (base `eclipse-temurin:21-jre-jammy`) |
| Input / dependency / write scope | `AC-S20-04`, `AC-S20-05`; `scripts/onprem/install.mjs`, `src/backend/.../deployment/service/FirstRunService.java`, `FirstRunBootstrap.java` |

## 1. Hiện tượng và hệ quả

`install.mjs` sinh `secrets/bootstrap/admin-password` bằng `ensureSecret('bootstrap/admin-password', 32, 'base64url')`. Chuỗi base64url chỉ chứa `A-Za-z0-9-_`; ký tự không phải chữ/số duy nhất là `-` và `_`. Với 32 byte (~43 ký tự), xác suất **không** có `-`/`_` là `(62/64)^43 ≈ 25%`.

`FirstRunService.validatePassword` yêu cầu tối thiểu 12 ký tự, có hoa/thường/số **và** ký tự đặc biệt `[^A-Za-z0-9]`. Khi secret sinh ra không có `-`/`_`, auto first-run qua `FirstRunBootstrap` ném `ApiException: Password does not meet the policy`, chỉ log `FIRST_RUN_BOOTSTRAP_FAILED`, và không tạo tenant `BUSINESS`/admin. Cài một lệnh vì vậy **flaky ~25%**: cùng bundle, DB sạch, nhưng kết quả phụ thuộc byte ngẫu nhiên.

## 2. Tái hiện

1. Tạo DB sạch, chạy installer: `node scripts/onprem/install.mjs --skip-preflight --domain=erp.qa2.example --email=admin@qa2.example --company="QA2 Company" --out=logs/s20qa2/installer`.
2. Start backend đúng compose-parity với `OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE=/deploy/secrets/bootstrap/admin-password`, `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `/q/health/ready` 200.
3. Quan sát log startup: `FIRST_RUN_BOOTSTRAP_FAILED; the setup API remains available: ... Password does not meet the policy`.
4. Kiểm tra DB: `select count(*) from tenants where type='BUSINESS'` = 0; `users` = 0; `deployment_settings.first_run_completed_at = NULL`.
5. Kiểm tra secret: độ dài 43, lower/upper/digit = yes, special = no.

## 3. Actual và expected

- **Actual:** auto first-run thất bại; DB chỉ còn tenant `SYSTEM`; không có admin; người dùng một lệnh không đăng nhập được.
- **Expected:** installer sinh admin password luôn đạt policy first-run (sinh chuỗi bảo đảm có đủ 4 nhóm ký tự, hoặc áp cùng policy khi sinh), auto first-run tạo đúng 1 `BUSINESS` + 1 `TENANT_ADMIN` ổn định 100%.

## 4. Retest / evidence

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA `TR-S20-001` 1.1 / `8281238e` + working tree D2 / `qa2-postgres` sạch / image `openerp-backend-onprem:qa2` | Admin password 43 ký tự, không có ký tự đặc biệt; startup log `FIRST_RUN_BOOTSTRAP_FAILED ... Password does not meet the policy`; DB `tenants=1` (SYSTEM), `users=0`, `first_run_completed_at=NULL` / phải tạo 1 BUSINESS + 1 TENANT_ADMIN | **Open — Confirmed (Fail)** | `logs/s20qa2/installer.out`, `logs/s20qa2/health-ready.json`, `docker logs qa2-backend`, SQL `tenants`/`users`/`deployment_settings`; QA 2026-12-08 |

Bằng chứng đối chứng: gọi trực tiếp `POST /api/v1/setup/first-run` với mật khẩu đạt policy (`12+`, hoa/thường/số/đặc biệt) trả 200 `SETUP_FIRST_RUN_SUCCESS` và tạo đúng 1 BUSINESS + 1 TENANT_ADMIN (`logs/s20qa2/first-run.json`) — xác nhận lỗi nằm ở secret sinh tự động, không phải logic first-run.

## 5. Yêu cầu sửa

- Sinh admin password bảo đảm đạt policy (ví dụ chọn ngẫu nhiên có ít nhất 1 hoa, 1 thường, 1 số, 1 ký tự đặc biệt; hoặc dùng bộ ký tự an toàn và kiểm tra bằng cùng regex của `FirstRunService`).
- Thêm bước tự kiểm policy ngay trong installer/`FirstRunBootstrap`; nếu không đạt thì fail rõ (exit code riêng) thay vì âm thầm defer.
- Cân nhắc cho `FirstRunBootstrap` đọc secret đã được kiểm, hoặc tự nâng mật khẩu installer thành policy-compliant.
- QA retest: chạy installer ≥ 20 lần liên tiếp trên DB sạch (hoặc unit test vòng lặp) xác nhận 100% auto first-run tạo 1 BUSINESS + 1 TENANT_ADMIN.

## 6. Bàn giao

Files: `scripts/onprem/install.mjs`, `src/backend/src/main/java/com/vn9melody/openerp/modules/deployment/service/FirstRunBootstrap.java` (kiểm policy trước khi gọi), `FirstRunService.java` (nếu cần). Không commit; QA retest trước Done.

## 7. D3 fix — 2026-12-08

| Hạng mục | Kết quả |
| :--- | :--- |
| Nguyên nhân gốc | `ensureSecret('bootstrap/admin-password', 32, 'base64url')` sinh 43 ký tự từ `[A-Za-z0-9_-]`; xác suất không có `-`/`_` (không có ký tự đặc biệt) ≈ 25%, nên auto first-run fail policy không xác định. |
| Sinh mật khẩu | Thêm `scripts/onprem/lib/admin-password.mjs`: sinh 24 ký tự bằng `crypto.randomInt`, bảo đảm đủ hoa/thường/số/đặc biệt, bộ ký tự an toàn shell/URL (`!@#%*-_=+?`), Fisher-Yates crypto, tự validate sau khi sinh. |
| Validate trước khi dùng | `install.mjs` kiểm file admin-password hiện có bằng cùng policy; không đạt → log `ADMIN_PASSWORD_POLICY_INVALID` (exit `15`) kèm hướng dẫn xoá/rotate có chủ đích, **không** tự đổi mật khẩu đang dùng. |
| Bootstrap | `FirstRunService.isPasswordPolicyCompliant` là nguồn policy dùng chung; `FirstRunBootstrap` kiểm trước khi gọi first-run và log mã rõ `FIRST_RUN_BOOTSTRAP_PASSWORD_POLICY_INVALID`; lỗi khác log kèm `code=`. Rerun không đổi mật khẩu admin đã tồn tại. |
| Test vòng lặp | `node scripts/onprem/selftest-admin-password.mjs 200` → `OK iterations=200`; test cũng chứng minh chuỗi base64url không có ký tự đặc biệt bị từ chối. |
| E2E | `--fresh` trên Windows 10 + Docker Desktop: exit 0, `GET /setup/status` `TENANT_READY/READY`, login admin 200, đúng 1 BUSINESS + 1 TENANT_ADMIN; rerun exit 0, login vẫn 200, SHA-256 toàn bộ secret không đổi (`SECRETS_UNCHANGED=YES`). |
| Evidence | `logs/s20d3/install-local.log`, `install-rerun.log`, `login.json`, `secrets-before.txt`/`secrets-after.txt`, `sql-evidence.txt` (gitignored). |
| Trạng thái | Giữ **Open** cho QA retest; Developer không đánh Done. |

## 8. QA retest D3 — 2026-12-08 (TR-S20-001 1.2)

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Retest độc lập D3 / `8281238e` + working tree D3 / Windows 10 + Docker 29.6.2 + Compose 5.3.1 / image `openerp-backend-onprem:1.0.0` build lại từ `jar_sha256` mới / DB sạch `openerp` trên `openerp-onprem-postgres` | `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"` exit **0** sau 454 s; backend log `FIRST_RUN_COMPLETED_BY_BOOTSTRAP`; SQL 1 `BUSINESS` ACTIVE + 1 `TENANT_ADMIN` `admin@example.com`; login 200 `AUTH_LOGIN_SUCCESS` / auto first-run 100% không phụ thuộc ký tự đặc biệt | **Pass — Done (QA)** | `logs/s20qa3/install-local.log`, `login.json`, `sql-tenants.txt`, `sql-users.txt`, `sql-settings.txt`; QA 2026-12-08 |
| Sinh mật khẩu lặp / `selftest-admin-password.mjs` | 200 lần và 2000 lần đều `OK`; chuỗi base64url không có ký tự đặc biệt bị từ chối / 100% đạt policy | **Pass** | `logs/s20qa3/selftest-admin-password.log`; QA 2026-12-08 |
| Rerun installer không `--fresh` | Exit 0 sau 16 s; `SECRETS_UNCHANGED=YES`; login vẫn 200; 1 BUSINESS/1 TENANT_ADMIN, không tạo trùng, mật khẩu admin không đổi / idempotent | **Pass** | `logs/s20qa3/install-rerun.log`, `secrets-before.txt`, `secrets-after.txt`, `login-rerun.json`, `sql-counts-after-rerun.txt`; QA 2026-12-08 |

**Kết luận QA:** lỗi High đã được sửa và kiểm chứng end-to-end trên một lệnh cài local; không còn hành vi flaky theo byte ngẫu nhiên. Trạng thái **Done (QA)**.
