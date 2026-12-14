# BUG-329 — document-template V1.0.1 checksum drift chặn upgrade, V1.0.2 (BUG-328) không được áp dụng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-329 / Bug / Sprint 21 (`sprint_21_plugin_direct_db`) — **ID do QA đề xuất, PM cấp/chốt** (tiếp theo sau BUG-328) |
| Severity / trạng thái | **High** / **Resolved (QA TR-S21-001 1.6 PASS 2026-12-14)** — W9 (HANDOFF-S21-039) 2026-12-14: V1.0.1 revert đúng checksum `28ef…`, Core V11.0.5 grant cột `id`, test PostgreSQL thật fresh install + upgrade PASS; chờ QA retest `TR-S21-001` |
| Owner / phát hiện | `sdlc-developer` (W8 document-template migration) + PM / `sdlc-qa` retest HANDOFF-S21-035 |
| Môi trường / baseline | Nhánh `feat/sprint-21-plugin-direct-db`, commit `bd8b9f4b` + working tree chưa commit; PostgreSQL 16.16 thật (`openerp-postgres-primary`); Core build `src/backend/target/quarkus-app`; DB clone disposable `openerp_qa_s21_15_upgrade` (clone từ `openerp_s21v11r2`, kế thừa `tenant_815326cf_document_template.plugin_schema_history`) |
| Liên quan | BUG-328, AC-S21-06, AC-S21-13, TASK-611/625; `plugins/document-template/migrations/V1.0.1__system_seeded_templates.sql`; `plugins/document-template/plugin.json`; `PluginMigrationExecutor`/`PluginSchemaBootstrap` |

## 1. Tóm tắt

Nhánh Sprint 21 sửa **nội dung migration đã phát hành** `document-template/migrations/V1.0.1__system_seeded_templates.sql` (thêm nhánh `app.current_tenant_id`) nhưng **không tăng version migration**. Checksum file đổi từ `sha256:28ef372d…` (HEAD `bd8b9f4b`) sang `sha256:a704417b…` (working tree + `plugin.json`). Trên tenant đã cài bản cũ (history lưu `28ef…`), `PluginMigrationExecutor` fail-closed `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`; `PluginSchemaBootstrap` **bỏ qua toàn bộ schema bootstrap** của document-template, vì vậy migration `V1.0.2` (fix BUG-328 RLS `op_plugin_tenant()`) **không được áp dụng**. Policy vẫn là legacy `app.tenant_id`; DIRECT read tiếp tục trả 0 row — đúng lỗi BUG-328 nhưng ở đường upgrade.

## 2. Tái hiện (đã chạy lại độc lập 2026-12-14)

1. Clone DB đã cài tenant cũ: `CREATE DATABASE openerp_qa_s21_15_upgrade TEMPLATE openerp_s21v11r2` (0 connection).
2. Xác nhận history: `select version,checksum from tenant_815326cf_document_template.plugin_schema_history` → `1.0.1 | sha256:28ef372d…` (đúng HEAD `bd8b9f4b`), `V1.0.2` chưa có.
3. Chạy Core build hiện hành trên clone: `QUARKUS_PROFILE=dev QUARKUS_FLYWAY_OUT_OF_ORDER=true QUARKUS_DATASOURCE_JDBC_URL=…/openerp_qa_s21_15_upgrade java -jar src/backend/target/quarkus-app/quarkus-run.jar`.
4. Log startup (trích `S21-035_07_upgrade_checksum.log`):
   ```text
   ERROR [PluginMigrationExecutor] Plugin migration failed plugin=document-template version=1.0.0
     schema=tenant_815326cf_document_template
     code=PLUGIN_MIGRATION_CHECKSUM_MISMATCH: Migration was already applied with another checksum: 1.0.1
   WARN [PluginSchemaBootstrap] Plugin schema bootstrap skipped
     document-template/815326cf-1a59-4c18-bb70-605399d6c6d8:
     Migration was already applied with another checksum: 1.0.1
   ```
5. Kiểm DB sau boot: history vẫn chỉ `1.0.0/1.0.1`, `V1.0.2` không có; `pg_policies` cho `plg_doctpl_templates` vẫn
   `(tenant_id = (NULLIF(current_setting('app.tenant_id', true), '')::text))::uuid`.
6. Đối chứng chiều đúng: trên clone `openerp_qa_s21_15_v11b` đã áp `V1.0.2` thủ công, cùng role binding ACTIVE không set GUC đọc được **6 row (3 ACTIVE)**, GUC spoof vẫn 6 row, role không binding 0 row (`S21-035_05_bug328_direct_parity.log`). Nghĩa là code/policy V1.0.2 đúng; lỗi nằm ở đường upgrade không áp được V1.0.2.

## 3. Nguyên nhân

- `git diff` working tree so với HEAD cho `V1.0.1__system_seeded_templates.sql`: thêm block đọc `current_setting('app.current_tenant_id')` và fallback `public.tenants/tenant_plugins` (17 dòng thay đổi) **trong cùng version 1.0.1**.
- `plugin.json` cập nhật `migrations[1.0.1].checksum` sang `sha256:a704417b…` nhưng `plugin_schema_history` của tenant đã cài vẫn giữ `sha256:28ef372d…`.
- `PluginMigrationExecutor` kiểm checksum của migration đã áp và fail-closed; `PluginSchemaBootstrap` skip toàn bộ plugin đó, nên `V1.0.2` không chạy.
- Ghi chú liên quan: `OnpremPluginCatalogSeeder` không refresh manifest cùng version (đã ghi trong `S21-034_06_w5a_summary.log`), nên ngay cả khi bỏ qua checksum, V1.0.2 vẫn có nguy cơ không được phát hiện trên image upgrade nếu plugin version không đổi.

## 4. Ảnh hưởng

- **AC-S21-06 (upgrade/rollback + backup):** đường upgrade tenant cũ bị chặn; migration additive mới không áp dụng.
- **AC-S21-13 / BUG-328:** fix DIRECT RLS parity không đến được tenant đã cài; DIRECT document-template vẫn 0 row sau upgrade.
- Không mất dữ liệu (fail-closed, không DDL), nhưng tính năng Sprint 21 không hoạt động trên bản nâng cấp; fresh install không lỗi nên test W8 16/16 không phát hiện.

## 5. Kỳ vọng / Thực tế

| Mục | Kỳ vọng | Thực tế |
| :--- | :--- | :--- |
| Upgrade tenant cũ | `V1.0.2` được áp; policy 16 bảng dùng `public.op_plugin_tenant()`; DIRECT read = 6 row (3 ACTIVE) | `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`; schema bootstrap skipped; policy legacy GUC; DIRECT read 0 row |
| Tính bất biến migration | Migration đã phát hành không bị sửa nội dung; thay đổi mới dùng version mới | V1.0.1 bị sửa trong working tree, checksum đổi, không bump version |
| Fresh install | PASS (đã có `S21-038` 16/16, `S21-035_05` DB parity) | PASS — lỗi chỉ ở upgrade |

## 6. Đề xuất xử lý (PM/Developer quyết định)

1. Revert `V1.0.1__system_seeded_templates.sql` về đúng nội dung HEAD/checksum `28ef…`; chuyển logic `app.current_tenant_id` sang migration mới (ví dụ `V1.0.3`, additive/idempotent) và bump `plugin.json` version + checksum/rollback.
2. Hoặc nếu chấp nhận checksum mới, phải có cơ chế repair history có kiểm soát (không khuyến nghị) và vẫn phải đảm bảo `V1.0.2` chạy trên tenant cũ.
3. Bổ sung test upgrade từ fixture checksum cũ (`28ef…`) → chạy `V1.0.2` → assert policy `op_plugin_tenant()` + DIRECT read parity; bổ sung test refresh manifest khi plugin version không đổi.
4. QA retest lại TR-S21-001 (cùng file) sau fix; không tuyên bố BUG-328 Resolved trên đường upgrade cho đến khi PASS.

## 6a. Kết quả xử lý (HANDOFF-S21-039, W9)

Đã triển khai trong working tree (chưa commit):

- **Migration bất biến:** `plugins/document-template/migrations/V1.0.1__system_seeded_templates.sql` khôi phục byte-identical với HEAD `bd8b9f4b`; `sha256` = `28ef372dac8d552306a71c6cd39440d01e1499f2571d83f178987eb49de1dbda`; `git diff HEAD` rỗng. Bỏ nhánh `app.current_tenant_id` khỏi V1.0.1. `plugin.json` trả `migrations[1.0.1].checksum` về `sha256:28ef…`, giữ nguyên entry/checksum V1.0.2.
- **Quyền tối thiểu:** Core migration mới `V11.0.5__plugin_migrator_tenant_lookup.sql` cấp **column-level** `SELECT (id) ON public.tenants` cho `openerp_migrator`, mọi role `tenant_<id8>_<plugin>_owner` hiện hữu, và `openerp_provisioner` **kèm `WITH GRANT OPTION` chỉ cho cột `id`** để provisioner cấp được cho owner mới. Không cấp `SELECT *`, không đụng bảng/cột khác, không đổi RLS, không `BYPASSRLS`. `TenantDatasourceService.provisionSchema` gọi `grantTenantLookup(owner)` (idempotent) trước khi `SET LOCAL ROLE <schema>_owner`, nên cả tạo mới và `ensureSchemaOwnership` repair đều có quyền.
- **Fresh install:** test mới `DocumentTemplateUpgradeImmutableMigrationPgTest` tạo tenant/schema thật, chạy V1.0.0 → V1.0.1 (bản revert) → V1.0.2 dưới `SET LOCAL ROLE openerp_migrator → <schema>_owner`, **không set GUC tenant** (`current_user` là owner, `rolsuper=false`): PASS, 2 template seed + 2 version, 16 policy dùng `public.op_plugin_tenant()`.
- **Upgrade:** legacy manifest (1.0.0 + 1.0.1) chạy qua `PluginMigrationExecutor` ghi history `1.0.1 = 28ef…`; sau đó manifest hiện hành chỉ áp thêm **1 migration (V1.0.2)**, không còn `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`; 16 policy chuyển sang `op_plugin_tenant()`; role binding `ACTIVE` không GUC đọc 2 row (1 tenant_id), role không binding đọc 0 row.
- **Chứng minh quyền:** `information_schema.role_column_grants` cho `public.tenants` chỉ có `id | SELECT` (`openerp_provisioner` grantable `YES`, owner `NO`); `role_table_grants` 0 row cho các role trên.
- **Kiểm chứng:** `mvn -f src/backend/pom.xml -B -ntp -Dtest=DocumentTemplateUpgradeImmutableMigrationPgTest test` — exit 0, 5/5 PASS; targeted `PluginMigrationLifecycleTest,PluginProvisionerChainPgTest` — 6/6 PASS; `mvn -f plugins/pom.xml -B -ntp -pl document-template test` — exit 0, 16/16 PASS; `mvn -f src/backend/pom.xml -B -ntp -DskipTests install` — BUILD SUCCESS.
- **Manifest refresh:** xác nhận `OnpremPluginCatalogSeeder.seed()` gọi `applyManifest(existing, …)` cho row `(catalog, plugin version)` đã tồn tại, nên bundle cập nhật `migrations[]` (gồm 1.0.2) trên image upgrade mà **không cần bump version plugin**. Không bump version.
- **Log:** `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-039_00_w9_upgrade_immutability.log`.
- **Giới hạn:** chưa chạy lại runtime DIRECT HTTP `GET /api/v1/doctpl/templates` trên cụm 9 plugin; QA retest `TR-S21-001` xác nhận end-to-end. DB clone `openerp_qa_s21_15_upgrade` không còn trên host; kịch bản upgrade được tái lập trên schema disposable trong `openerp_test` với đúng history `28ef…` và đúng executor.

## 7. Bằng chứng

- `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-035_07_upgrade_checksum.log` — log Core boot trên clone upgrade, checksum mismatch + bootstrap skipped + policy legacy.
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-035_05_bug328_direct_parity.log` — đối chứng V1.0.2 áp thủ công: 16/16 policy `op_plugin_tenant`, 6 row/3 ACTIVE, unbound 0 row.
- `S21-034_05_w5a_retirement_switch.log` — cùng mismatch đã xuất hiện trong W5-A (trước khi QA chốt).
- `S21-038_00_w8_document_template_rls.log` — fresh-install 16/16 PASS (không phủ upgrade).
- `S21-039_00_w9_upgrade_immutability.log` — checksum V1.0.1 `28ef…`, V11.0.5 chỉ grant cột `id`, fresh install dưới owner role không GUC, upgrade history `28ef…` → V1.0.2 qua executor, DIRECT parity 2/0 row, 5/5 + 6/6 + 16/16 test PASS.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | QA retest 1.5 phát hiện: V1.0.1 sửa nội dung không bump version → `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`, schema bootstrap skip, V1.0.2/BUG-328 không áp dụng trên tenant cũ; severity High; owner Developer/PM | `S21-035_07_upgrade_checksum.log`; `S21-035_05_bug328_direct_parity.log`; HANDOFF-S21-035 |
| 0.2 | 2026-12-14 | W9 (HANDOFF-S21-039) revert V1.0.1 byte-identical `28ef…` + `plugin.json` checksum; Core V11.0.5 grant column-level `SELECT (id)` trên `public.tenants` (kèm grant option chỉ cho cột `id` của provisioner); `TenantDatasourceService` grant idempotent khi provision/repair owner; test thật PostgreSQL 16 chứng minh fresh install không GUC + upgrade history `28ef…` áp V1.0.2, 16 policy `op_plugin_tenant()`, DIRECT bound 2 row/unbound 0; 5/5 + 6/6 + 16/16 PASS; trạng thái `Fixed — In Review`, chờ QA retest `TR-S21-001` | `S21-039_00_w9_upgrade_immutability.log`; HANDOFF-S21-039 |
