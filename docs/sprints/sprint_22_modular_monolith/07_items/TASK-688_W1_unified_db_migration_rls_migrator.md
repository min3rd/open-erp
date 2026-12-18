# TASK-688 — W1 — DB thống nhất: V12 migration, RLS fail-closed, tenant_modules/outbox/view, LegacySchemaMigrator

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-688 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-03, AC-S22-04, AC-S22-06 |
| depends_on / blocks | Không (đầu tiên) / TASK-689, TASK-691, TASK-692 |
| Write scope | `src/backend/src/main/resources/db/migration/V12*.sql`, `src/backend/src/main/java/com/vn9melody/openerp/tools/legacy/**`, test `src/backend/src/test/java/com/vn9melody/openerp/db/**` + fixture `src/backend/src/test/resources/legacy-migration/**` |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W1 — DB thống nhất: V12 migration, RLS fail-closed, tenant_modules/outbox/view, LegacySchemaMigrator

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |

## 3. Bàn giao Developer (W1) — 2026-12-17

> Trạng thái do Developer tự cập nhật: **In Review / Testing** (chưa QA Done). Không commit/push. Không sửa file ngoài write scope; không chạm 111 file working tree Sprint 13, V1–V11, pom, `application.properties`, code plugin hay docs khác ngoài file item này.

### 3.1. File đã tạo (đều là file mới, trong write scope)

| Nhóm | File |
| :--- | :--- |
| V12 foundation + RLS/backfill | `src/backend/src/main/resources/db/migration/V12.0.0__unified_schema_foundation.sql`, `V12.11.0__module_rls_and_grants.sql`, `V12.12.0__tenant_modules_backfill.sql` |
| V12 schema 10 module (chép từ `plugins/<module>/migrations/*.sql`, bỏ `CREATE SCHEMA`, dùng `public`) | `V12.1.0__catalog_module_schema.sql`, `V12.2.0__organization_module_schema.sql`, `V12.3.0__employee_module_schema.sql`, `V12.4.0__form_module_schema.sql`, `V12.5.0__workflow_module_schema.sql`, `V12.6.0__attendance_module_schema.sql`, `V12.7.0__document_template_module_schema.sql`, `V12.8.0__in_app_notification_module_schema.sql`, `V12.9.0__office_webapp_module_schema.sql`, `V12.10.0__inventory_module_schema.sql` |
| Legacy migrator | `src/backend/src/main/java/com/vn9melody/openerp/tools/legacy/LegacySchemaMigrator.java`, `LegacySchemaMigrationReport.java`, `LegacySchemaMigrationException.java` |
| Test PostgreSQL thật | `src/backend/src/test/java/com/vn9melody/openerp/db/PostgresTestSupport.java` (helper), `UnifiedSchemaRlsTest.java` (11 test), `LegacySchemaMigratorTest.java` (19 test) |

Không tạo fixture file trong `src/backend/src/test/resources/legacy-migration/`: test tự tạo schema legacy + `tenant_plugins`/`legacy_migration_runs` tổng hợp trong DB PostgreSQL thật và dọn ở `@BeforeEach`.

### 3.2. Bằng chứng kiểm chứng (lệnh đã chạy + kết quả thật)

| # | Lệnh | Môi trường | Kết quả thật | Thời điểm |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `mvn -o -f src/backend/pom.xml -DskipTests compile` | JDK 21.0.12.1, Maven offline | **PASS** — `BUILD SUCCESS` (13.4 s) | 2026-12-17 |
| 2 | `mvn -o -f src/backend/pom.xml test -Dtest=UnifiedSchemaRlsTest,LegacySchemaMigratorTest` | PostgreSQL thật container `openerp-postgres-primary` (16.16), Redis `openerp-redis` healthy; DB test riêng tạo/drop thật, không H2/mock | **PASS** — `Tests run: 30, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` (4:06 min): `LegacySchemaMigratorTest` 19/19 PASS (82.3 s), `UnifiedSchemaRlsTest` 11/11 PASS (149.9 s) | 2026-12-17 15:07 |
| 3 | Flyway thật từ DB rỗng bằng classpath fast-jar: `java -cp "<target/classes>;<target/quarkus-app/lib/main/*>" FlywayCheck jdbc:postgresql://localhost:5432/openerp_test_s22_w1_flyway_check openerp ...` (DB tạo mới rồi drop sau khi kiểm) | PostgreSQL thật `openerp-postgres-primary`; dùng `target/classes` chứa 13 file V12 đã biên dịch | **PASS** — `flyway_migrations_executed=79 target_schema_version=12.12.0 success=true`; `flyway_schema_history` có 13/13 dòng V12 `success=true` và đủ checksum; 12 view `api_*_v` hiện diện; đã drop DB check | 2026-12-17 |
| 4 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith/07_items/TASK-688_W1_unified_db_migration_rls_migrator.md` | Node (docs checker) | **PASS** — `errors: []` (checked sau cập nhật item) | 2026-12-17 |

**Phạm vi test đã chạy (chi tiết):**

- `UnifiedSchemaRlsTest` (11 test, kết nối `openerp_app` trực tiếp không phải owner, `NOSUPERUSER NOBYPASSRLS`):
  - `flywayMigratesFromEmptyDatabase`: đủ 13 V12, 110 bảng module (108 + `tenant_modules` + `module_outbox_events`) tồn tại trong `public`, 0 bảng thiếu ENABLE/FORCE RLS hoặc policy; 5 bảng catalog nullable + 3 bảng document-template có >= 2 policy; 12 view `api_*_v` có `security_barrier`/`security_invoker` + grant SELECT; `legacy_migration_runs` không RLS và `openerp_app` không có quyền; `openerp_app` không owner/superuser/bypassrls; `sys_entity_registry.module_key` NOT NULL.
  - `helperFunctionsFailClosed`: `op_current_tenant()`/`op_is_system_tenant()` fail-closed khi thiếu/sai GUC, nhận đúng system tenant UUID.
  - `withoutGucEveryModuleTableIsFailClosed`: không GUC → SELECT mọi bảng module + 12 view = 0 row, INSERT bị từ chối.
  - `tenantIsolationReadsAndWrites`: tenant A chỉ thấy dữ liệu A; ghi chéo tenant B bị từ chối; update/delete chéo bị chặn.
  - `catalogNullableSystemRowsRules`: tenant thường đọc được system row `tenant_id NULL`, không insert/update/delete được dòng NULL; system tenant GUC ghi được dòng NULL.
  - `documentTemplateSystemRowsAreReadOnlyForTenants`: 2 system template seed đọc được từ tenant thường nhưng ghi bị chặn; system tenant GUC ghi được.
  - `tenantModulesAndOutboxIsolation`: cô lập `tenant_modules` và `module_outbox_events` theo tenant.
  - `inventoryTriggersAreActive`: trigger immutability/negative-stock inventory + trigger document-template được tạo lại (>= 15 trigger).
  - `legacyMigrationRunsOwnerOnly`: `openerp_app` SELECT/INSERT/UPDATE/DELETE đều bị từ chối; owner truy cập được.
  - `contractViewsRespectTenantScopeAndFailClosed`: 12 view lọc tenant/system đúng và fail-closed khi không GUC.
  - `tenantModulesBackfillFromLegacyLedger`: migrate tới 12.11 rồi lên 12.12: tenant thường nhận 10 dòng, system tenant bị loại, legacy ACTIVE→ACTIVE, khác ACTIVE→INACTIVE, không legacy→ACTIVE `source='DEFAULT'`; `tenant_plugins` không đổi.
- `LegacySchemaMigratorTest` (19 test, DB thật; mỗi test dùng schema legacy + ledger tự dựng): dry-run không ghi target; apply copy đủ row giữ UUID/timestamp/tenant_id, copy dòng catalog `tenant_id NULL` `ON CONFLICT DO NOTHING`, verify PASS, apply lần 2 `inserted=0`/`skipped=source_rows`; identity sequence cập nhật; 2 tenant cùng `id8` khác `storage_schema` không trộn; trùng schema → `SCHEMA_CONFLICT`; lệch hậu tố schema/plugin_key → `SCHEMA_CONFLICT`; schema mồ côi → `ORPHAN_SCHEMA`; bảng lạ → `UNKNOWN_TABLE`; cột lệch 2 chiều → `COLUMN_MISMATCH`; `tenant_id` sai → `TENANT_MISMATCH`; NULL tenant bảng thường → `NULL_TENANT`; conflict nội dung → `CONFLICT_DIFF` không ghi đè; apply thiếu `--backup-confirmed` → `BACKUP_REQUIRED`; role `openerp_app` → `FORBIDDEN_ROLE`; schema thiếu → warning `SKIPPED_MISSING_SCHEMA`; ledger row schema ngoài managed (vd `public`) → warning `SKIPPED_NON_MANAGED_SCHEMA`; verify phát hiện lệch; rollback chỉ xóa dòng run đã insert, giữ dòng pre-existing, rollback lần 2 idempotent; rollback thiếu/sai run id bị từ chối.

### 3.3. Sai lệch / quyết định cần Architect hoặc BA xác nhận

1. **5 bảng catalog nullable (DES-DB §3.2 và DELIVERY W1 ghi 4):** nguồn `plugins/catalog/migrations` thực tế có 5 bảng cho phép `tenant_id NULL`: `catalog_types`, `catalog_items`, `catalog_item_edges`, `catalog_audit`, `catalog_type_relations`. V12.11 tạo cặp policy SELECT/write cho cả 5; test phủ cả 5. Đề nghị Architect cập nhật DES-DB §3.2/§5.
2. **Chặn đọc system row khi chưa xác thực tenant (hardening so với ví dụ SQL DES-DB §3.2):** policy SELECT catalog và document-template thêm điều kiện `public.op_current_tenant() IS NOT NULL AND (...)` (DES ví dụ `tenant_id = op_current_tenant() OR tenant_id IS NULL` sẽ khiến phiên không GUC đọc được dòng system do `tenant_id IS NULL` là TRUE). V12.11 + test đảm bảo không GUC = 0 row đúng yêu cầu fail-closed.
3. **Document-template SYSTEM seed lưu dưới system tenant UUID** (`00000000-0000-0000-0000-000000000001`) do `plg_doctpl_*` có `tenant_id NOT NULL` (DES-DB §3.2 có nêu phương án này). V12.7 chuyển seed V1.0.1 sang system tenant; policy SELECT cho tenant thường đọc thêm dòng system (`scope_level='SYSTEM'` cho templates/versions, `is_system_readonly` cho `data_sources`), ghi dòng SYSTEM chỉ khi GUC system tenant.
4. **View `api_*_v` (12):** `api_catalog_type_v`, `api_catalog_item_v`, `api_employee_identity_v`, `api_employee_assignment_v`, `api_employee_profile_v`, `api_form_response_v`, `api_form_file_v`, `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`, `api_inventory_balance_v`, `api_inventory_stock_v` — cột lấy theo cột migration thực tế + allowlist `PluginDbContractCatalog` (Sprint 21), có `security_barrier=true, security_invoker=true`, lọc tenant + guard non-null GUC; catalog view lọc `tenant_id IS NULL OR tenant_id = op_current_tenant()`.
5. **Ledger row không theo mẫu `tenant_<id8>_<plugin>`:** ví dụ dòng `storage_schema='public'` có sẵn trong baseline system-tenant ledger; migrator bỏ qua kèm warning `SKIPPED_NON_MANAGED_SCHEMA` thay vì fail `SCHEMA_CONFLICT` để không chặn migrate. Plugin lạ nhưng có schema managed vẫn fail `LEGACY_MIGRATION_UNKNOWN_PLUGIN`; lệch module giữa `plugin_key` và hậu tố schema vẫn fail `SCHEMA_CONFLICT`.
6. **Rollback dùng best-effort `SET LOCAL session_replication_role = replica`:** chỉ trong mode rollback (migration role superuser) để DELETE dòng đã copy qua các bảng có trigger immutability của inventory/document-template; nếu không đủ quyền thì fallback trigger bình thường. Mode apply **không** tắt trigger; trigger chặn dữ liệu → `LEGACY_MIGRATION_TRIGGER_REJECTED` đúng DES-DB §9.2 bước 6.
7. **`legacy_migration_runs.details` lưu PK các dòng đã insert + checksum** (bảng owner-only) để rollback theo DES-DB §9.2 bước 9; báo cáo JSON (`LegacySchemaMigrationReport`) chỉ có metadata/count/checksum/table/status/error code, không có giá trị dòng/PII.
8. **Test dùng DB riêng tạo mới mỗi class** (`openerp_test_s22_w1_rls`, `openerp_test_s22_w1_migrator`, `openerp_test_s22_w1_backfill`, tự drop sau khi chạy) thay vì DB dùng chung `openerp_test`, vì volume `openerp_test` hiện có bảng cũ từ sprint trước không RLS (vd `plg_attendance_*`, `s21_cross_plugin_write_target`) sẽ làm invariant V12.11 fail. Không dùng H2/mock DB; Redis không tham gia luồng DB/migration của W1 nên test W1 không mở kết nối Redis. Role `openerp_app` trong image dev không có password nên helper test đặt password test-only (`ALTER ROLE ... PASSWORD` bằng superuser) để mở kết nối TCP trực tiếp non-superuser (không ghi vào code sản phẩm).
9. **`flyway-database-postgresql` không có trong test classpath Maven** (pom ngoài write scope W1; Quarkus chỉ cung cấp plugin lúc augmentation/fast-jar). `PostgresTestSupport` nạp jar plugin 10.17.3 khớp `flyway-core` từ `~/.m2` qua TCCL để chạy Flyway thật; nếu máy không có jar, helper chạy tuần tự chính các file SQL `classpath:db/migration` (transaction từng file) và ghi `flyway_schema_history`. Bằng chứng Flyway thật từ DB rỗng đã chạy riêng ở mục 3.2 #3. Đề nghị W2/pom bổ sung `flyway-database-postgresql` test dependency nếu muốn test chạy Flyway trực tiếp không cần fallback.

### 3.4. Chưa kiểm / giới hạn / rủi ro

- **Chưa chạy:** full `mvn test` toàn backend (ngoài phạm vi W1, nhiều test cũ sẽ bị W3/W10 thay đổi); test E2E/PU resolution (`pu-*`) và `TenantGucTransaction` thuộc W2; test Redis/W3–W10; test trên DB `openerp_test` cũ (không dùng do dữ liệu bảng cũ không RLS như mục 3.3 #8).
- **Rủi ro R-S22-01/R-S22-07/R-S22-08:** role migration cần đủ quyền (superuser hoặc `BYPASSRLS` + owner) để migrate/backfill; nếu V12 chạy bằng role không phải owner/superuser sẽ fail ở invariant/backfill — cần khớp deployment guide (W9) và cấu hình runtime (W2 dùng `openerp_app` không owner).
- **Xung đột seed catalog khi legacy có system row trùng `(tenant_id, code)`:** V12.1 seed sẵn system catalog types; nếu dữ liệu legacy có dòng `tenant_id NULL` trùng `code` với seed, apply dùng `ON CONFLICT DO NOTHING` nên dòng legacy trùng sẽ bị bỏ qua (`skipped_existing`), không lỗi; verify checksum trên tập id nguồn sẽ không pass nếu id legacy khác id seed — QA cần fixture thực tế để xác nhận (ngoài phạm vi test W1).
- **Flyway checksum của V12:** V12 là file mới, chưa phát hành trước Sprint 22; nếu sửa nội dung sau khi đã áp lên DB thì Flyway sẽ báo checksum mismatch — cần chốt nội dung V12 trước khi QA/deploy.

### 3.5. Việc tiếp theo cho QA / Reviewer

- QA kiểm chứng lại theo DELIVERY-S22-001 §4 W1 trên DB PostgreSQL mới tạo (khuyến nghị DB riêng hoặc recreate DB trống trước khi chạy Flyway) và xác nhận `openerp_app` không đọc/ghi được `legacy_migration_runs`, cross-tenant bị chặn, backfill `tenant_modules` đúng.
- Architect xác nhận các sai lệch mục 3.3 (đặc biệt #1, #2, #6) và cập nhật DES-DB nếu đồng ý; W2/pom xem xét bổ sung test dependency Flyway PostgreSQL (#9).
- PM / W10 lưu ý: `openerp_test` hiện tại có bảng cũ không RLS, cần chiến lược DB sạch cho test Sprint 22; không dùng lại DB `openerp_test` cũ cho flyway V12.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | Developer bàn giao W1: tạo 13 migration V12, `LegacySchemaMigrator` + report/exception, test PostgreSQL thật (`UnifiedSchemaRlsTest` 11 + `LegacySchemaMigratorTest` 19 PASS), bằng chứng lệnh và sai lệch cần xác nhận; chuyển **In Review / Testing** (chưa commit/push, chưa QA Done) | TASK-688; DES-DB-S22-001 §5–§9; kết quả chạy test 2026-12-17 |

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
