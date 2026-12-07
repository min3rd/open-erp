# TASK-554: `TenantBaseEntity` và audit/backfill `tenant_id` cho dữ liệu Core

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-554` |
| **Thuộc Feature** | [FEAT-54](./FEAT-54_tenant_isolation_rls.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Data model & migration |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; `TenantBaseEntity`/backfill; BUG-301 Resolved (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend) |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-54](./FEAT-54_tenant_isolation_rls.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) (dự kiến) |
| **Depends on** | `CONF-S19-001`; `DES-DB-S19-001`; `ADR-S19-001` |
| **Blocks** | `TASK-555`; mọi model tenant dùng base class mới |

## 1. Mục tiêu

Tạo `TenantBaseEntity` bắt buộc cho entity thuộc tenant, audit toàn bộ bảng dữ liệu Core để xác định bảng nào cần `tenant_id`, và backfill dữ liệu thiếu bằng migration có rollback.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/java/com/vn9melody/openerp/core/persistence/` | `TenantBaseEntity` (ID, `tenant_id`, audit fields dùng chung) |
| `src/backend/src/main/java/com/vn9melody/openerp/modules/**/model/` | Chuyển entity tenant sang base class; giữ entity platform riêng |
| `src/backend/src/main/resources/db/migration/` | Migration audit/backfill; version do Architect chốt |
| `docs/sprints/sprint_19_platform_hardening/07_items/` | Handoff inventory bảng tenant/platform |

Write scope chính xác sẽ được Architect chốt tại `DES-DB-S19-001`; Developer không tự mở rộng sang plugin schema.

## 3. Tiêu chí hoàn thành

- [ ] `TenantBaseEntity` có `tenant_id` bắt buộc, không cho null; entity platform không kế thừa nếu không thuộc tenant.
- [ ] Có inventory bảng: tenant, platform, bảng ngoại lệ có lý do và người duyệt.
- [ ] Migration backfill chạy trên dữ liệu hiện hữu; báo lỗi rõ nếu không suy ra được tenant.
- [ ] Có script/rollback và backup trước migration; không mất dữ liệu.
- [ ] Entity Registry/ERD cập nhật nếu có entity mới hoặc đổi ràng buộc.
- [ ] Build backend PASS; test mapping trên PostgreSQL thật.

## 4. Kiểm chứng

- Chạy migration trên PostgreSQL thật có dữ liệu seed; kiểm tra `information_schema.columns` cho `tenant_id NOT NULL`.
- Test repository đọc/ghi với tenant context; test entity platform không bị áp tenant.
- Ghi baseline, lệnh chạy, kết quả vào handoff; không dùng H2.

## 5. Ghi chú

- Không đổi API contract trong task này.
- Nếu phát hiện bảng không thể backfill, dừng và báo Architect/PM; không tự bịa tenant mặc định.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task từ FEAT-54, chưa có DES | PM |
