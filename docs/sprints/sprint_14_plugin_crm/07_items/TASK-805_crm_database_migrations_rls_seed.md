# [TASK-805] CRM database — Flyway V12.14.0/V12.15.0, 41 bảng + RLS/FORCE, grant, append-only, Referral columns, seed & backup/rollback verification (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-805` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **QA verified — `TR-S14-001` 1.2 Pass + retest 1.3–1.6; **Done — Sprint 14 Closed** (2026-12-28; `REV-S14-007` 1.0 PASS; PR #194 merged `57e8a46a`)** (PM reconciled 2026-12-28; Owner acceptance đã ghi nhận 2026-12-28 (phiên chính, "ok đóng được sprint 14 rồi"); independent reviewer `REV-S14-007` 1.0 PASS (2026-12-28, baseline `40da5cf1`; 0 Critical/High/Medium/Low mới; `IR-07`/`IR-08`/`IR-09` đã đóng); TR 1.6 + evidence r5 + guides sync đã commit/push; PR #192 đã merge tại `bf1133d2` (2026-12-28); PR #194 merged `57e8a46a` (2026-12-28)) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer `REV-S14-007` 1.0 PASS (2026-12-28) |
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

## 4A. Work Order Phase 1 — dispatched `sdlc-developer` (2026-12-22)

| Mục work order | Nội dung |
| :--- | :--- |
| 1. Mục tiêu / AC / phạm vi | Tạo migration additive `V12.14.0__crm_module_schema.sql` (đủ 41 bảng `crm_*` theo `DES-DB-S14-001` 1.1 §3, cột/constraint/index/FK, 6 cột Referral trên `crm_leads`/`crm_accounts` với check shape/self-ref/FK/index theo §2.2/§3.2/§3.4, thứ tự tạo `crm_accounts` trước `crm_leads` hoặc thêm FK bằng `ALTER TABLE`, 7 bảng append-only trigger chặn UPDATE/DELETE, RLS ENABLE+FORCE + policy `pol_<table>_tenant` cho 41 bảng, grant `openerp_app` — bảng thường SELECT/INSERT/UPDATE/DELETE, append-only chỉ SELECT/INSERT + REVOKE UPDATE/DELETE, invariant checks fail-fast) và `V12.15.0__crm_module_seed.sql` (backfill `tenant_modules` module `crm` `ACTIVE`/`source='DEFAULT'`/`enabled_at=now()` cho mọi tenant hiện hữu trừ system tenant `00000000-0000-0000-0000-000000000001`, `ON CONFLICT (tenant_id, module_key) DO NOTHING`, set GUC tenant-local theo từng tenant như `V12.12.0`, idempotent, không sửa `V12.12.0`/migration cũ). Không tạo bảng/công thức/phiếu/ledger hoa hồng — tổng 41 bảng; không sửa migration cũ; không DDL runtime. AC: `AC-01, AC-02, AC-24, AC-34`. Cập nhật `UnifiedSchemaRlsTest` (110 → 151 bảng gồm `tenant_modules`+`module_outbox_events`, 41 bảng CRM, backfill historical test 10 → 11 row/tenant, system tenant 0, không ghi đè CRM đã tắt) + 3 test mới `CrmRlsIntegrationTest`, `CrmAppendOnlyIntegrationTest`, `CrmMigrationBackfillIntegrationTest` trên PostgreSQL thật. Ghi chú backup/rollback (`pg_dump`/`sme:backup` trước migration, rollback app/tắt module giữ dữ liệu, không DROP bảng tự động) để chuyển TASK-812 cập nhật deployment guide. |
| 2. Input + version + baseline | `READ-S14-001` 2.2; `CONF-S14-001` 3.0; `ADR-S14-001` 1.1 (D-140-07/08/09/11); `ADR-S14-002` 1.1; `DES-ARCH-S14-001` 1.1 §3; `DES-DB-S14-001` 1.1 §1–§9; `DES-API-S14-001` 1.1 §1.4/§1.5 (Referral); `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (`C-01..C-06`); `TASK-805` 1.1; handoff `TASK-804` 1.2 (§4B). Baseline: nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb` + working tree chứa thay đổi TASK-804 (chưa commit) + fix `SchemaFoundationTest`; 4 container local healthy; Java 21, Maven 3.9.12. Lưu ý môi trường: `.env` local có mật khẩu DB/Redis khác default và `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` (Quarkus đọc `.env`); khi chạy backend test cần export `OPENERP_TEST_PG_USER`/`OPENERP_TEST_PG_PASSWORD` từ `.env` (không in/log) và override `OPENERP_DEPLOYMENT_MODE=SAAS` nếu test boot platform; không reset/xóa DB dùng chung `openerp`/`openerp_test`/volume/container. |
| 3. Owner / write scope / depends_on | Owner `sdlc-developer`; PM giám sát; QA kiểm sau handoff. Write scope: đúng §1 (`V12.14.0__crm_module_schema.sql` mới, `V12.15.0__crm_module_seed.sql` mới, `src/backend/src/test/java/com/vn9melody/openerp/db/UnifiedSchemaRlsTest.java`, `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmRlsIntegrationTest.java`, `CrmAppendOnlyIntegrationTest.java`, `CrmMigrationBackfillIntegrationTest.java`, chính file item này). Được phép bổ sung test support/harness trong `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/**` hoặc `support/**` và `plugins/crm/src/test/resources/**` nếu cần DB test riêng (ví dụ `openerp_test_s14_805`; không phá `CrmRolePermissionIntegrationTest`); không sửa production code khác, không sửa migration cũ, không sửa AGENTS/rules, không `.spec.ts`, không commit/push. `depends_on: TASK-804`; `blocks: TASK-808, TASK-809`. Chạy song song với `TASK-806`/`TASK-807` — không đụng file/DB của các task đó. |
| 4. Output bàn giao | 2 migration additive + test cập nhật/mới; 41 bảng `crm_*` + Referral 6 cột/constraint/index/FK; 7 append-only trigger/grant; RLS ENABLE/FORCE/policy + grant `openerp_app`; invariant checks; V12.15 backfill idempotent; bằng chứng Flyway trên PostgreSQL thật (history có V12.14.0/V12.15.0, chạy lại idempotent) + kết quả các test; ghi chú backup/rollback; cập nhật file item này (`In Review` + handoff: file đổi, lệnh đã chạy + kết quả thật, DB test riêng, giới hạn, việc chuyển TASK-812). |
| 5. Kiểm chứng / DoD | Chạy Flyway trên PostgreSQL thật từ DB đã migrated `V12.13.0`; xác nhận `flyway_schema_history` có V12.14.0/V12.15.0; chạy lại idempotent không đổi dữ liệu; `UnifiedSchemaRlsTest` pass 151 bảng RLS; `CrmRlsIntegrationTest`: 41 bảng ENABLE/FORCE/policy, thiếu GUC fail-closed 0 dòng/không ghi, tenant A không thấy/ghi tenant B dưới `openerp_app`, `openerp_app` không owner/superuser/bypass, Referral constraints (`NONE` clear, `EMPLOYEE`/`CUSTOMER`/`OTHER` shape, self-ref `crm_accounts.referrer_account_id <> id`, FK cross-tenant dưới RLS); `CrmAppendOnlyIntegrationTest`: UPDATE/DELETE 7 bảng append-only bị chặn bởi trigger + grant; `CrmMigrationBackfillIntegrationTest`: 11 module/tenant, không đổi 10 module cũ/system tenant, không ghi đè trạng thái CRM đã tắt, idempotent; không tạo/xóa bảng ngoài prefix `crm_`; không sửa migration cũ; không H2/mock DB. Ghi rõ lệnh đã/chưa chạy, môi trường, kết quả thực tế; không tuyên bố QA Done/Closed. Giữ điều kiện Gate DES `C-01..C-06`. |

## 4B. Handoff Dev — TASK-805 (2026-12-22, `sdlc-developer`)

> Trạng thái bàn giao: **In Review** — chưa Done/QA Pass/Closed. Không commit/push/PR; toàn bộ thay đổi giữ ở working tree. Independent reviewer **Pending**; QA/TR **Pending**. Điều kiện Gate DES `C-01..C-06` (`REV-S14-002`) giữ nguyên.

### 4B.1. Baseline & phạm vi đã thực hiện

- Baseline: nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb` + working tree hiện có thay đổi TASK-804/806/807 và docs PM (không revert/ghi đè file khác). Chỉ sửa trong write scope TASK-805; không sửa migration cũ `V12.0.0..V12.13.0` (`git diff --name-only -- src/backend/src/main/resources/db/migration/` rỗng); không sửa production Java, AGENTS/rules, `.spec.ts`; không H2/mock DB; không commit/push/PR.
- `V12.14.0__crm_module_schema.sql` (mới):
  - Đủ **41 bảng `crm_*`** theo bảng đánh số #1–#41 của `DES-DB-S14-001` 1.1 §3 (8 config #1–#8; nhóm customer/lead/cơ hội/đơn/công nợ/ticket #9–#33; 8 audit/integration #34–#41), PK `UUID DEFAULT gen_random_uuid()`, FK/unique/check/index, cột audit chuẩn, `custom_fields_data JSONB`/`form_version`, `archived_at` nơi thiết kế yêu cầu. **Không** tạo bảng/công thức/phiếu/ledger hoa hồng — invariant check xác nhận đúng 41 bảng `crm_*`.
  - **Referral 6 cột** (`referrer_type` default `NONE`, `referrer_employee_id`, `referrer_account_id`, `referrer_name`, `referrer_phone`, `referrer_note`) trên `crm_leads` và `crm_accounts`; check `referrer_type` + shape `NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER`; `crm_accounts` check `referrer_account_id <> id` khi `CUSTOMER`; `crm_accounts` được tạo trước `crm_leads` để FK `fk_crm_lead_referrer_account` hợp lệ ngay thứ tự (không cần `ALTER TABLE`); 3 index Referral/bảng (`idx_crm_<table>_referrer_type|referrer_employee_id|referrer_account_id`).
  - **7 bảng append-only** (`crm_receivable_ledger`, `crm_approval_history`, `crm_field_diffs`, `crm_lineage_edges`, `crm_form_snapshots`, `crm_ticket_sla_events`, `crm_processed_events`): function `public.crm_block_append_only_mutation()` + trigger `trg_<table>_append_only` `BEFORE UPDATE OR DELETE`.
  - **RLS** `ENABLE` + `FORCE` + policy `pol_<table>_tenant` (`USING/WITH CHECK tenant_id = public.op_current_tenant()`) trên cả 41 bảng; `tenant_id UUID NOT NULL` trên cả 41 bảng.
  - **Grant `openerp_app`**: 34 bảng thường SELECT/INSERT/UPDATE/DELETE; 7 bảng append-only chỉ SELECT/INSERT (`REVOKE ALL` rồi grant, `REVOKE UPDATE, DELETE`).
  - **Invariant checks fail-fast** cuối migration: đủ 41 bảng, đúng 41 bảng `crm_*` (không bảng hoa hồng/extra), `tenant_id` NOT NULL, ENABLE+FORCE RLS + policy `pol_<table>_tenant`, trigger append-only, `openerp_app` không superuser/bypass/owner, quyền SELECT/INSERT đủ 41 bảng, UPDATE/DELETE đúng 34 bảng thường, không UPDATE/DELETE trên 7 bảng append-only.
- `V12.15.0__crm_module_seed.sql` (mới): backfill `tenant_modules` module `crm` `status='ACTIVE'`, `source='DEFAULT'`, `enabled_at=now()`, `disabled_at=NULL` cho mọi tenant hiện hữu trừ system tenant `00000000-0000-0000-0000-000000000001`; set GUC tenant-local `app.current_tenant_id`/`app.tenant_id` theo từng tenant như `V12.12.0`; `ON CONFLICT (tenant_id, module_key) DO NOTHING` (không ghi đè CRM đã tắt/đã cấu hình); idempotent; không sửa `V12.12.0`/migration cũ.
- `UnifiedSchemaRlsTest` (cập nhật): 110 → **151** bảng (108 module cũ + 41 CRM + `tenant_modules` + `module_outbox_events`); 16 migration V12 (thêm `12.13.0`, `12.14.0`, `12.15.0`); kiểm đúng 41 bảng `crm_*` + policy `pol_<table>_tenant`; backfill historical test 10 → **11** row/tenant, system tenant 0, pre-existing CRM `INACTIVE/PLATFORM` không bị ghi đè; giữ assertion chính xác (không nới `>=`).
- Test mới trên PostgreSQL thật (DB riêng `openerp_test_s14_805_rls`, `openerp_test_s14_805_append`, `openerp_test_s14_805_backfill`; harness `CrmDbTestSupport` đọc credentials từ env/`.env`, không in/log):
  - `CrmRlsIntegrationTest` (6 test): 41 bảng ENABLE/FORCE/policy + `tenant_id NOT NULL` + không bảng hoa hồng; `openerp_app` không superuser/bypass/owner + grant/trigger đúng; thiếu GUC fail-closed 0 dòng/không ghi/UPDATE-DELETE 0 dòng; tenant A không thấy/ghi/sửa/xóa tenant B dưới `openerp_app`; Referral 6 cột/3 index/FK + shape `NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER` + self-reference bị chặn; referrer khác tenant không đọc được dưới RLS (join trả 0).
  - `CrmAppendOnlyIntegrationTest` (3 test): trigger BEFORE UPDATE OR DELETE gọi `crm_block_append_only_mutation`; UPDATE/DELETE bị trigger chặn kể cả owner và dữ liệu giữ nguyên; `openerp_app` chỉ SELECT/INSERT, UPDATE/DELETE bị `permission denied`.
  - `CrmMigrationBackfillIntegrationTest` (2 test): DB migrate `12.11.0` → tạo tenant → migrate `12.13.0` → pre-insert CRM `ACTIVE/TENANT_ADMIN` + `INACTIVE/PLATFORM` → migrate mới nhất; `flyway_schema_history` có `V12.14.0`/`V12.15.0` success, history cũ không đổi; delta bảng đúng 41 `crm_*` (không tạo/xóa bảng khác); 11 module/tenant, 10 module cũ byte-for-byte không đổi, system tenant 0, CRM đã tắt/đã bật không bị ghi đè; chạy lại `V12.15.0` (SQL file) và Flyway lần 2 idempotent không đổi dữ liệu/history.

### 4B.2. File đã sửa/tạo

- Tạo mới:
  - `src/backend/src/main/resources/db/migration/V12.14.0__crm_module_schema.sql`
  - `src/backend/src/main/resources/db/migration/V12.15.0__crm_module_seed.sql`
  - `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmRlsIntegrationTest.java`
  - `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmAppendOnlyIntegrationTest.java`
  - `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmMigrationBackfillIntegrationTest.java`
  - `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/support/CrmDbTestSupport.java` (test support/harness; không sửa `CrmTestEnv`)
- Sửa:
  - `src/backend/src/test/java/com/vn9melody/openerp/db/UnifiedSchemaRlsTest.java`
  - `docs/sprints/sprint_14_plugin_crm/07_items/TASK-805_crm_database_migrations_rls_seed.md` (item này)

### 4B.3. Lệnh kiểm chứng & kết quả thực tế (2026-12-22)

- Môi trường: local 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend`, `openerp-web`); Java 21.0.12.1, Maven 3.9.12; PostgreSQL 16 thật. Credentials đọc từ `.env` cục bộ (không in/log). Không reset/xóa DB chung `openerp`/`openerp_test`/`openerp_test_s14_804`, không đụng Redis/volume/container. Test mới dùng DB riêng `openerp_test_s14_805_rls`/`_append`/`_backfill` (tạo lại + drop sau mỗi class); `UnifiedSchemaRlsTest` dùng DB riêng sẵn có `openerp_test_s22_w1_rls`/`_backfill`. Test mới là JUnit JDBC/Flyway thuần (không boot Quarkus) nên không dùng Redis.
- Kết quả:
  1. `mvn -f plugins/pom.xml -pl crm -am test -Dtest=CrmRlsIntegrationTest,CrmAppendOnlyIntegrationTest,CrmMigrationBackfillIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false` → **BUILD SUCCESS** (exit 0, 06:52). Tổng **Tests run: 11, Failures: 0, Errors: 0, Skipped: 0**: `CrmRlsIntegrationTest` 6/6, `CrmAppendOnlyIntegrationTest` 3/3, `CrmMigrationBackfillIntegrationTest` 2/2.
  2. `set -a; . ./.env; set +a; export OPENERP_TEST_PG_USER="$OPENERP_DB_USER" OPENERP_TEST_PG_PASSWORD="$OPENERP_DB_PASSWORD"; mvn -f src/backend/pom.xml test -Dtest=UnifiedSchemaRlsTest -Dsurefire.failIfNoSpecifiedTests=false` → **BUILD SUCCESS** (exit 0, 03:07). **Tests run: 11, Failures: 0, Errors: 0, Skipped: 0**.
  3. `git diff --name-only -- src/backend/src/main/resources/db/migration/` → rỗng (không sửa migration cũ); `git status --short` xác nhận chỉ thêm 2 migration + 3 test CRM + 1 test support + sửa `UnifiedSchemaRlsTest` + item này (các thay đổi khác trong working tree thuộc TASK-804/806/807/PM).
  4. Bằng chứng Flyway (do test assert trên PostgreSQL thật): `CrmMigrationBackfillIntegrationTest` chạy Flyway từ DB đã migrated `V12.13.0` (đi qua `V12.11.0` → tạo tenant → `V12.13.0`), xác nhận `flyway_schema_history` có `V12.14.0`/`V12.15.0` success, các row history cũ không đổi, delta bảng đúng 41 `crm_*` không tạo/xóa bảng khác; chạy lại SQL `V12.15.0` 2 lần + Flyway lần 2 không đổi dữ liệu/history. `UnifiedSchemaRlsTest` xác nhận DB mới có đủ 16 migration V12 (`12.0.0..12.15.0`) và 151 bảng RLS.

### 4B.4. Backup / rollback (chuyển TASK-812 cập nhật deployment guide)

- Trước khi chạy migration trên môi trường thật: backup bằng `pg_dump` hoặc `npm run sme:backup` (ghi bằng chứng backup; test restore trên QA trước khi migrate production).
- Migration additive, chạy trong transaction Flyway PostgreSQL; nếu lỗi giữa chừng → rollback transaction, kiểm `flyway_schema_history`, khôi phục từ backup nếu cần.
- Rollback ứng dụng: deploy bản trước hoặc tắt module `crm` — dữ liệu 41 bảng `crm_*` được giữ nguyên, bật lại phục hồi; **không** chạy `DROP TABLE crm_*` tự động và không tạo rollback migration phá dữ liệu tenant.
- `TASK-812` bổ sung quy trình backup/rollback này vào deployment guide (kèm cảnh báo không DROP bảng, tắt module giữ dữ liệu).

### 4B.5. Phần chưa kiểm / giới hạn / rủi ro

- **FK Referral khác tenant dưới RLS:** PostgreSQL FK referential-integrity checks bypass RLS, nên DB FK chỉ bảo đảm `referrer_account_id` tồn tại; RLS ẩn account khác tenant (test xác nhận tenant A đọc/join ra 0 dòng). Theo `DES-DB` §2.2/`DES-API` §1.5, service TASK-808/809 **bắt buộc** validate referrer cùng tenant/data scope và chặn tự giới thiệu (422 `CRM_REFERRER_SELF_REFERENCE`) trước khi ghi; không có ràng buộc DB bổ sung ngoài thiết kế.
- **Không chạy lại `CrmRolePermissionIntegrationTest`** (Quarkus boot + Redis, `CrmTestEnv` recreate DB `openerp_test_s14_804`) để tránh reset DB có thể đang được task khác dùng; `CrmTestEnv` không bị sửa. Các migration mới đã được chứng minh trên Flyway DB riêng + `UnifiedSchemaRlsTest`; QA có thể chạy lại test này khi DB 804 rảnh.
- Test mới không boot Quarkus nên không kiểm Redis (không có thay đổi Redis); chưa chạy full suite backend/plugin; chưa rebuild/redeploy container; chưa chạy test HTTP/UI (thuộc TASK-808..813).
- Invariant checks fail-fast của `V12.14.0` được kiểm gián tiếp qua migrate thành công, chưa có test cố tình phá schema để chứng minh fail-fast (tránh DDL phá DB test).
- Quan sát tài liệu (không blocking): `DES-DB-S14-001` §3.2 tiêu đề ghi "13 bảng" nhưng bảng đánh số #9–#33 có 25 bảng; tổng bảng đánh số #1–#41 vẫn là 41 và đã triển khai đúng 41 bảng (không bảng hoa hồng). Đề nghị Architect chỉnh tiêu đề nếu cần.
- Independent reviewer **Pending**; QA/TR **Pending**; điều kiện Gate DES `C-01..C-06` giữ nguyên; không tuyên bố Done/QA Pass/Closed.

### 4B.6. Việc tiếp theo cho QA / các task sau

- `TASK-808`/`TASK-809`: tạo 41 entity `@RegisterEntity(moduleKey="crm", schema="public")` + repository `@PersistenceUnit("pu-crm")`; repository bảng append-only chỉ `persist`/`find`; validate Referral (cùng tenant + data scope + self-reference) và ghi `crm_field_diffs` khi đổi referrer.
- `TASK-812`: siết `ModuleBoundaryArchitectureTest` 149 entity/41 CRM; cập nhật deployment guide backup/rollback ở §4B.4; tài liệu 10→11 module; build 11 module.
- `TASK-813` (QA): chạy lại Flyway trên DB nâng cấp + DB mới, xác nhận `flyway_schema_history`, 151 bảng RLS, Referral/append-only/backfill; 1 TR canonical `TR-S14-001`.

## 4C. PM verification — Phase 1 (2026-12-22, `sdlc-pm`)

- **Phạm vi kiểm chứng:** đối chiếu file thay đổi so với write scope §4A/§4B, đọc migration `V12.14.0__crm_module_schema.sql`/`V12.15.0__crm_module_seed.sql`, chạy lại test trên PostgreSQL thật (DB riêng `openerp_test_s14_805_rls/_append/_backfill`, không reset DB dùng chung), kiểm surefire report + `BUILD SUCCESS`.
- **Kết quả thực tế (độc lập):** `plugins/crm` DB tests **11/11 PASS** — `CrmRlsIntegrationTest` 6/6, `CrmAppendOnlyIntegrationTest` 3/3, `CrmMigrationBackfillIntegrationTest` 2/2; `UnifiedSchemaRlsTest` **11/11 PASS** (151 bảng RLS, 16 migration V12, backfill 11 module/tenant, system tenant 0, giữ CRM đã tắt); **BUILD SUCCESS**; surefire report ngày 2026-12-22 ghi `Failures: 0, Errors: 0, Skipped: 0`.
- **Đúng scope:** chỉ thêm 2 migration mới (không sửa migration cũ), cập nhật `UnifiedSchemaRlsTest` + 3 test mới + support; không sửa CRM entity/nghiệp vụ, AGENTS/rules, `.spec.ts`.
- **Giới hạn/rủi ro chuyển tiếp (giữ nguyên trong handoff):** (1) FK PostgreSQL kiểm tra bypass RLS — service TASK-808/809 phải tự validate cùng tenant/data scope + self-reference Referral; (2) seed global role `tenant_id NULL` dưới FORCE RLS: local datasource user là superuser, production cần datasource user có quyền owner/BYPASSRLS hoặc phương án migration/DBA (chuyển TASK-812/Architect xem xét); (3) invariant checks chưa được test bằng cách cố tình phá schema; (4) tiêu đề `DES-DB` §3.2 ghi "13 bảng" trong khi #9–#33 là 25 bảng (tổng 41 đúng) — Architect có thể chỉnh heading; (5) chưa chạy lại `CrmRolePermissionIntegrationTest` (tránh reset DB 804) — QA chạy đủ trong `TASK-813`; (6) backup/rollback ghi chú chuyển `TASK-812` cập nhật deployment guide.
- **Trạng thái sau kiểm:** `In Review — Dev handoff + PM verified 2026-12-22`; QA/independent reviewer **Pending**; giữ điều kiện Gate DES `C-01..C-06`; không tuyên bố Done/Closed.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** |
| 1.1 | 2026-12-22 | `sdlc-pm` | Owner-directed "hoàn thành sprint 14 đi nhé"; Phase 1 sau TASK-804: soạn work order 5 mục §4A (migration V12.14/V12.15, 41 bảng + Referral + RLS/grant/append-only + backfill, test PostgreSQL thật, backup/rollback); baseline HEAD `9bf01cbb` + working tree TASK-804; giữ điều kiện `C-01..C-06`; **dispatch `sdlc-developer` 2026-12-22** | **In Progress — dispatched `sdlc-developer` 2026-12-22 (Phase 1)** |
| 1.2 | 2026-12-22 | `sdlc-developer` | Dev handoff Phase 1 TASK-805: `V12.14.0` 41 bảng `crm_*` + Referral 6 cột/constraint/index/FK + 7 append-only trigger + RLS ENABLE/FORCE/policy + grant `openerp_app` + invariant checks; `V12.15.0` backfill 11 module/tenant (trừ system tenant, giữ CRM đã tắt, idempotent); cập nhật `UnifiedSchemaRlsTest` 151 bảng/16 migration V12/backfill 11; test mới `CrmRlsIntegrationTest` 6/6, `CrmAppendOnlyIntegrationTest` 3/3, `CrmMigrationBackfillIntegrationTest` 2/2 trên PostgreSQL thật (DB riêng `openerp_test_s14_805_*`), `UnifiedSchemaRlsTest` 11/11; ghi chú backup/rollback chuyển TASK-812; ghi giới hạn FK cross-tenant dưới RLS (service validate TASK-808/809), không chạy lại `CrmRolePermissionIntegrationTest` để tránh reset DB 804; giữ `C-01..C-06`, independent reviewer/QA **Pending**; không commit/push | **In Review — Dev handoff 2026-12-22; QA/independent reviewer Pending** |
| 1.3 | 2026-12-22 | `sdlc-pm` | PM kiểm chứng độc lập TASK-805: đối chiếu scope, chạy lại DB tests trên PostgreSQL thật — `CrmRlsIntegrationTest` 6/6, `CrmAppendOnlyIntegrationTest` 3/3, `CrmMigrationBackfillIntegrationTest` 2/2 (tổng 11/11), `UnifiedSchemaRlsTest` 11/11, **BUILD SUCCESS**; ghi §4C (kết quả, giới hạn/rủi ro FK cross-tenant, RLS global role seed, invariant checks, heading DES-DB); giữ `C-01..C-06`; QA/independent reviewer Pending; không commit/push | **QA verified — `TR-S14-001` 1.2 Pass (PM Gate DoD PASS 2026-12-23; Owner acceptance/PR merge/independent reviewer Pending)** |
| 1.4 | 2026-12-23 | `sdlc-pm` | PM Gate DoD `REV-S14-003` PASS QA: `TR-S14-001` 1.2 Pass (34/34 AC, 0 Critical/High mở, 143/143 backend, 58/58 static, 83 ảnh mới unique/cross-dir overlap 0), 15 bug Verified + `BUG-815` Open-Deferred (Sprint 15 backlog + Architect), 3 bộ docs đồng bộ, `check-docs.mjs` 0 lỗi; **Sprint 14 chưa Closed** (Owner acceptance, PR merge, independent reviewer Pending) | **QA verified — `TR-S14-001` 1.2 Pass; PM Gate DoD PASS; closure Pending** |
| 1.5 | 2026-12-28 | `sdlc-pm` | Cập nhật closure: Owner acceptance đã ghi nhận 2026-12-28 (phiên chính, "ok đóng được sprint 14 rồi"); 3 bộ guides CRM đồng bộ TR 1.6; independent reviewer REV-S14-005 1.0 FAIL (1 High mới IR-07 — workflow task action tin actor_user_id client; 1 Medium mới IR-08 — inbox?scope=ALL); closure Pending — BLOCKED; chưa Done/Closed | **QA verified — closure Pending (BLOCKED bởi `IR-07`/`IR-08`)** |
| 1.6 | 2026-12-28 | `sdlc-pm` | **CLOSURE Sprint 14:** `REV-S14-007` 1.0 PASS (2026-12-28, baseline `40da5cf1`, 0 Critical/High/Medium/Low mới); PR #194 merged `57e8a46a` (`57e8a46a2f3cc556d9e9488e5cda4c599644eed0`, 2026-12-28T10:48:53Z, `min3rd`); `REV-S14-003` 3.0 **Closed**; `FEAT-88` **Done**; Sprint 14 **CLOSED**; QA sign-off `TR-S14-001` 1.10 (34/34 AC, 0 Critical/High mở); Owner acceptance ACCEPTED 2026-12-28; Medium/Low Deferred rollover Sprint 15 | **Done — Sprint 14 Closed** |
