# TASK-555: RLS policies, role ứng dụng và `SET LOCAL` tenant GUC

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-555` |
| **Thuộc Feature** | [FEAT-54](./FEAT-54_tenant_isolation_rls.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Security & database |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; RLS policies + session GUC; `V10.2.0`/`V10.2.1` (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend) |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-54](./FEAT-54_tenant_isolation_rls.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) (dự kiến) |
| **Depends on** | `TASK-554`; `DES-DB-S19-001`; `ADR-S19-001` |
| **Blocks** | `TASK-556`; bật RLS cho Core |

## 1. Mục tiêu

Bật PostgreSQL RLS cho các bảng tenant, dùng role ứng dụng không phải owner, set `app.tenant_id` bằng `SET LOCAL` trong transaction và fail closed khi thiếu context.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/resources/db/migration/` | `ENABLE/FORCE ROW LEVEL SECURITY`, `CREATE POLICY`, grant role |
| `src/backend/src/main/java/com/vn9melody/openerp/core/security/` | Interceptor/filter set GUC theo transaction |
| `src/backend/src/main/resources/application*.properties` | Cấu hình role/pool; không hardcode secret |
| `deployments/` + `docker-compose.yml` | Role/init script nếu cần |

## 3. Tiêu chí hoàn thành

- [ ] Bảng tenant có `ENABLE ROW LEVEL SECURITY`; bảng cần thiết có `FORCE ROW LEVEL SECURITY`.
- [ ] Policy `USING`/`WITH CHECK` dựa trên `current_setting('app.tenant_id', true)::uuid`; không dùng tenant ID từ client.
- [ ] Role ứng dụng không có `BYPASSRLS`; role owner/migration tách biệt.
- [ ] Mọi transaction nghiệp vụ set GUC bằng `SET LOCAL`; thiếu tenant context thì từ chối truy vấn.
- [ ] Platform/auth có đường scope riêng được thiết kế và audit; không mở bypass chung.
- [ ] PgBouncer transaction pooling không rò GUC giữa request (phối hợp `TASK-558`).
- [ ] Index `tenant_id` cho bảng lớn; có đo hiệu năng trước/sau.

## 4. Kiểm chứng

- Kiểm tra `pg_policies`, `pg_class.relrowsecurity`, `pg_roles.rolbypassrls` trên PostgreSQL thật.
- Test request tenant A/B luân phiên qua cùng pool; GUC không tồn tại ngoài transaction.
- Test fail-closed khi không có tenant context.
- Ghi baseline/lệnh/kết quả vào handoff.

## 5. Ghi chú

- Không dùng `SET` session-level; chỉ `SET LOCAL` trong transaction.
- Không đưa mật khẩu role vào repo/docs.
- Nếu RLS làm hỏng luồng auth/onboarding, báo Architect để thiết kế scope riêng, không tắt RLS toàn cục.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task từ FEAT-54, chưa có DES | PM |
