# BUG-323 — Đăng ký tenant thứ hai bị từ chối trước first-run không ghi audit

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-323 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **Low** — audit `DEPLOYMENT_REGISTRATION_BLOCKED\|DENIED` chỉ được ghi khi đã có tenant admin; trước first-run bị bỏ qua (`DEPLOYMENT_AUDIT_SKIPPED`), trái phần "có audit" của AC-S20-05 trong cửa sổ cài đặt / **Done (QA) — retest D3 Pass** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.1) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 (D2) / PostgreSQL 16.16 `qa2-postgres`; image `openerp-backend-onprem:qa2` |
| Input / dependency / write scope | `AC-S20-05`; `DeploymentStateService.audit/auditDenied/firstTenantAdmin`, `AuthService.registerBusiness` |

## 1. Hiện tượng và hệ quả

`AuthService.registerBusiness` gọi `deploymentStateService.auditDenied(DEPLOYMENT_REGISTRATION_BLOCKED, ...)` trước khi ném 403. Nhưng `DeploymentStateService.audit` chọn actor qua `firstTenantAdmin()`; trên DB sạch chưa first-run, `user_tenants` rỗng nên actor `null` → log `DEPLOYMENT_AUDIT_SKIPPED` và **không** ghi audit.

Trong retest, hai request đăng ký business/personal bị 403 trước first-run không tạo dòng audit nào. Sau first-run, một request đăng ký thứ hai bị 403 **có** ghi `DEPLOYMENT_REGISTRATION_BLOCKED|DENIED`. Như vậy chỉ thiếu audit trong cửa sổ trước khi có tenant admin — đúng lúc kẻ tấn công có thể thử đăng ký.

## 2. Tái hiện

1. DB sạch, backend start, first-run chưa hoàn tất (`tenants` chỉ có `SYSTEM`).
2. `POST /api/v1/auth/register/business` (body hợp lệ) → 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`.
3. `POST /api/v1/auth/register/personal` → 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED`.
4. `select action,result from platform_audit_logs where action like 'DEPLOYMENT_REGISTRATION%'` → 0 dòng; log có `DEPLOYMENT_AUDIT_SKIPPED`.
5. Hoàn tất first-run rồi lặp lại đăng ký → 403 và có 1 dòng `DEPLOYMENT_REGISTRATION_BLOCKED|DENIED`.

## 3. Actual và expected

- **Actual:** denial trước first-run không có audit.
- **Expected:** mọi denial đăng ký tenant thứ hai đều được audit, kể cả trước first-run (actor có thể là `SYSTEM`/`platform` hoặc ghi audit không actor).

## 4. Retest / evidence

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA `TR-S20-001` 1.1 / D2 / `qa2-postgres` | Trước first-run: 2 denial 403, 0 audit, log `DEPLOYMENT_AUDIT_SKIPPED`; sau first-run: 1 denial 403 có audit `DENIED` | **Open — Confirmed** | `logs/s20qa2/reg-business.json`, `reg-personal.json`, SQL `platform_audit_logs`; QA 2026-12-08 |

## 5. Yêu cầu sửa

- Cho `DeploymentStateService.audit` ghi audit với actor hệ thống khi chưa có tenant admin (thay vì skip), hoặc ghi audit trực tiếp với `tenant_id = NULL`/actor `SYSTEM`.
- QA retest: DB sạch, denial trước first-run phải có dòng audit.

## 6. Bàn giao

Files: `src/backend/src/main/java/com/vn9melody/openerp/modules/deployment/service/DeploymentStateService.java` (+ audit recorder nếu cần). Không commit; QA retest trước Done.

## 7. D3 fix — 2026-12-08

| Hạng mục | Kết quả |
| :--- | :--- |
| Nguyên nhân gốc | `DeploymentStateService.audit` lấy actor từ `firstTenantAdmin()`; trước first-run `user_tenants` rỗng → `DEPLOYMENT_AUDIT_SKIPPED`, không ghi audit. `platform_audit_logs.actor_user_id` là `NOT NULL REFERENCES users(id)` nên không thể ghi actor rỗng. |
| Seed actor hệ thống | Migration mới `V10.3.4__system_audit_actor.sql` seed user cố định `00000000-0000-0000-0000-0000000000a1` (`system@openerp.local`, ACTIVE, không credential/tenant membership → không đăng nhập được, không xuất hiện trong danh sách tenant). Hằng số `AuditRecorder.SYSTEM_ACTOR_ID`. |
| Audit fallback | `DeploymentStateService.audit` dùng tenant admin nếu có, ngược lại dùng `SYSTEM_ACTOR_ID`; `AuditLogService.resolveFallbackActor` trả system actor khi tồn tại; entry được ghi `actor_type=SYSTEM`. |
| Personal denial | Bổ sung `auditDenied(... flow=PERSONAL)` trong `AuthService.registerPersonal` (trước đây chỉ business được audit). |
| Test DB sạch trước first-run | DB `openerp_prefirst_d3`, backend không có input bootstrap → `GET /setup/status` 200 `NOT_INSTALLED`; `POST register/business` 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`; `POST register/personal` 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED`; SQL có **2** dòng `DEPLOYMENT_REGISTRATION_BLOCKED|DENIED`, `actor_type=SYSTEM`, `actor_email=system@openerp.local`, details `flow=BUSINESS|PERSONAL`. |
| Sau first-run | 2 denial tương ứng được audit với actor `admin@example.com`; 0 tenant BUSINESS thứ hai, 0 user `pre*`. |
| Evidence | `logs/s20d3/prefirst-setup-status.json`, `prefirst-register-*.json`, `prefirst-audit.txt`, `sql-evidence.txt` (gitignored). |
| Trạng thái | Giữ **Open** cho QA retest; Developer không đánh Done. |

## 8. QA retest D3 — 2026-12-08 (TR-S20-001 1.2)

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Retest độc lập D3 / DB sạch `openerp_prefirst_qa3` trên `openerp-onprem-postgres` / backend one-off `qa3-prefirst-backend` cùng image, không input bootstrap company/admin (`FIRST_RUN_DEFERRED`) / `GET /setup/status` `NOT_INSTALLED` | `POST /auth/register/business` → **403** `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`; `POST /auth/register/personal` → **403** `DEPLOYMENT_PERSONAL_TENANT_DISABLED`; SQL `platform_audit_logs` có **2** dòng `DEPLOYMENT_REGISTRATION_BLOCKED\|DENIED`, `actor_type=SYSTEM`, `actor_email=system@openerp.local`, details `flow=BUSINESS\|PERSONAL` / mọi denial trước first-run đều được audit | **Pass — Done (QA)** | `logs/s20qa3/prefirst-setup-status.json`, `prefirst-register-business.json`, `prefirst-register-personal.json`, `prefirst-audit.txt`, `prefirst-tenants.txt`; QA 2026-12-08 |
| Sau first-run (đối chứng) | 2 denial tương ứng được audit với actor `admin@example.com`; không tạo tenant BUSINESS thứ hai / audit tiếp tục đúng | **Pass** | `logs/s20qa3/sql-audit-after-firstrun.txt`, `sql-counts-after-firstrun.txt`; QA 2026-12-08 |

**Kết luận QA:** kiểm chứng đúng cửa sổ trước first-run (DB chỉ có tenant SYSTEM) và sau first-run; actor SYSTEM tồn tại, không đăng nhập được, không xuất hiện trong danh sách tenant. Trạng thái **Done (QA)**.
