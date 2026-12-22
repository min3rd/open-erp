# [TASK-805] CRM database — Flyway V12.14.0/V12.15.0, 41 bảng + RLS/FORCE, grant, append-only, Referral columns, seed & backup/rollback verification (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-805` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-804` · blocks: `TASK-808`, `TASK-809` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Tạo migration additive `V12.14.0__crm_module_schema.sql` (41 bảng `crm_*`, đủ cột/constraint/index, gồm 6 cột Referral trên `crm_leads`/`crm_accounts`, FK referrer_account_id theo thứ tự an toàn, RLS ENABLE/FORCE + policy tenant, grant `openerp_app`, 7 bảng append-only + trigger, invariant checks) và `V12.15.0__crm_module_seed.sql` (backfill `tenant_modules` cho CRM, mọi tenant trừ system tenant, idempotent). Không tạo bảng/công thức/phiếu/ledger hoa hồng — tổng 41 bảng; không sửa migration cũ; test trên PostgreSQL thật đã migrated; xác nhận backup/rollback.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-01, AC-02, AC-24, AC-34`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `src/backend/src/main/resources/db/migration/V12.14.0__crm_module_schema.sql (mới)`
- `src/backend/src/main/resources/db/migration/V12.15.0__crm_module_seed.sql (mới)`
- `src/backend/src/test/java/com/vn9melody/openerp/db/UnifiedSchemaRlsTest.java (cập nhật 110 → 151 bảng, 41 bảng CRM, backfill)`
- `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmRlsIntegrationTest.java (mới)`
- `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmAppendOnlyIntegrationTest.java (mới)`
- `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmMigrationBackfillIntegrationTest.java (mới)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-805_crm_database_migrations_rls_seed.md`

## 2. Deliverables / Output cần bàn giao

- V12.14.0 đủ 41 bảng theo `DES-DB` 1.1 §3 (8 config, 13 customer/order/AR, 8 audit/integration...) + Referral 6 cột/constraint/index + FK; 7 bảng append-only trigger; RLS ENABLE/FORCE/policy + grant; invariant checks fail-fast nếu thiếu bảng/RLS/quyền.
- V12.15.0 backfill `tenant_modules` CRM `ACTIVE`/`DEFAULT` cho tenant hiện hữu, `ON CONFLICT DO NOTHING`, không ghi đè trạng thái tenant đã tắt; idempotent; không sửa V12.12.0.
- Bằng chứng test PostgreSQL thật (và Redis khi boot app/test) cho schema/RLS/append-only/migration/backfill; ghi rõ DB test riêng, không reset DB/volume dùng chung.
- Ghi chú backup/rollback: backup `pg_dump`/`sme:backup` trước migration, rollback ứng dụng/tắt module giữ dữ liệu, không DROP bảng tự động; chuyển nội dung cho TASK-812 cập nhật deployment guide.
- Cập nhật item file + ghi rõ commands/kết quả/limitations.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- Chạy Flyway trên PostgreSQL thật từ DB đã migrated `V12.13.0`; xác nhận `flyway_schema_history` có V12.14.0/V12.15.0; chạy lại idempotent không đổi dữ liệu.
- `UnifiedSchemaRlsTest` pass với 151 bảng RLS; `CrmRlsIntegrationTest`: thiếu GUC fail-closed 0 dòng/không ghi; tenant A không thấy/ghi tenant B dưới `openerp_app`; `openerp_app` không owner/superuser/bypass.
- `CrmAppendOnlyIntegrationTest`: UPDATE/DELETE trên 7 bảng append-only bị chặn bởi trigger + grant; `CrmMigrationBackfillIntegrationTest`: 11 module/tenant, không đổi 10 module cũ/system tenant.
- Kiểm constraint Referral: `NONE` clear, `EMPLOYEE`/`CUSTOMER`/`OTHER` shape, self-reference `crm_accounts.referrer_account_id <> id`, FK không cho account khác tenant (dưới RLS).
- Kiểm không có bảng nào ngoài prefix `crm_` bị tạo/xóa; không sửa migration cũ; không H2.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Thứ tự tạo bảng/FK Referral phải theo `DES-DB` §2.2: tạo `crm_accounts` trước `crm_leads` hoặc thêm FK bằng `ALTER TABLE` sau khi tạo đủ bảng; không để migration fail giữa chừng.
- Không thêm bảng hoa hồng/công thức/ledger hoa hồng; không thêm role seeding vào migration (role seed ở TASK-804).
- Không sửa DB/volume/container dùng chung; backup/restore phải ghi bằng chứng; không commit `.tmp`.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** |
