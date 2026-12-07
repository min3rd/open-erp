# FEAT-54: Cô lập dữ liệu Core đa lớp bằng PostgreSQL RLS và tenant GUC

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-54` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Tenant isolation |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; BUG-301 Resolved; full suite 316/0/0/1 (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend) |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G1; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **AC liên quan** | `AC-S19-01`, `AC-S19-02`, `AC-S19-03`, `AC-S19-04` |
| **Depends on** | `CONF-S19-001` owner sign-off; `SOL-S19-001`; `ADR-S19-001`; `DES-DB-S19-001` |
| **Blocks** | `TASK-554`, `TASK-555`, `TASK-556`; các thiết kế plugin dùng tenant isolation mới |

## 1. Mục tiêu

Bảo vệ dữ liệu tenant tại tầng CSDL, không chỉ dựa vào code repository: mọi bảng thuộc tenant có `tenant_id` bắt buộc, bật Row Level Security, gắn tenant GUC theo transaction bằng `SET LOCAL`, và có test chứng minh truy vấn chéo tenant thất bại.

## 2. Phạm vi

- Phân loại bảng toàn cục (auth/platform) và bảng tenant; không áp RLS mù quáng cho bảng platform.
- `TenantBaseEntity` cho model JPA tenant; backfill/audit dữ liệu thiếu `tenant_id`.
- Policy RLS, role ứng dụng không phải owner, `FORCE ROW LEVEL SECURITY` cho bảng cần thiết.
- Interceptor/transaction boundary set `app.tenant_id` bằng `SET LOCAL`; không tin tenant ID từ client.
- Test PostgreSQL thật: positive, negative cross-tenant, platform-scope có kiểm soát.

## 3. Không thuộc phạm vi

- Database-per-Tenant (thuộc `FEAT-56`).
- Data Gateway tách riêng (thuộc `FEAT-57`).
- Thay đổi nghiệp vụ/AC của Sprint 17/18.

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-554](./TASK-554_tenant_base_entity_and_backfill.md) | `TenantBaseEntity`, audit/backfill `tenant_id`, migration | Blocked |
| [TASK-555](./TASK-555_rls_policies_and_session_guc.md) | RLS policies, role model, `SET LOCAL` tenant GUC | Blocked |
| [TASK-556](./TASK-556_rls_postgresql_cross_tenant_tests.md) | Test cross-tenant trên PostgreSQL thật | Blocked |

## 5. Tiêu chí hoàn thành

- [ ] 100% bảng dữ liệu tenant có `tenant_id NOT NULL` và policy RLS tương ứng; danh sách bảng toàn cục có lý do.
- [ ] Role ứng dụng không bypass RLS; `FORCE ROW LEVEL SECURITY` cho bảng có owner trùng role ứng dụng.
- [ ] Mọi request tenant set GUC trong transaction; thiếu tenant context thì fail closed.
- [ ] Test âm tính chứng minh tenant A không đọc/ghi được dữ liệu tenant B qua SQL trực tiếp.
- [ ] Migration có backup/rollback, chạy được trên dữ liệu hiện hữu; không mất dữ liệu.
- [ ] Không còn truy vấn Core nào bỏ `tenant_id` đã xác thực.

## 6. Rủi ro và phụ thuộc

- RLS có thể làm chậm truy vấn nếu thiếu index `tenant_id`; cần đo trước/sau.
- PgBouncer transaction pooling ảnh hưởng cách set GUC; phối hợp `FEAT-55`.
- Auth/onboarding/platform có scope riêng; cần thiết kế đường bypass có audit, không mở lối cho dữ liệu tenant.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT từ goal Chủ dự án, chưa có thiết kế | PM |
