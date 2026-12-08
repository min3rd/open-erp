# BUG-323 — Đăng ký tenant thứ hai bị từ chối trước first-run không ghi audit

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-323 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **Low** — audit `DEPLOYMENT_REGISTRATION_BLOCKED\|DENIED` chỉ được ghi khi đã có tenant admin; trước first-run bị bỏ qua (`DEPLOYMENT_AUDIT_SKIPPED`), trái phần "có audit" của AC-S20-05 trong cửa sổ cài đặt / **Open** |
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
