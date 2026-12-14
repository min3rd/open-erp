# HANDOFF-S21-039 — Fix BUG-329 migration immutability + upgrade path (W9)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-039 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Người giao / người nhận | `sdlc-pm` / `sdlc-developer` |
| Ngày / phiên bản | 2026-12-14 / 1.0 |
| Baseline | Branch `feat/sprint-21-plugin-direct-db` + working tree 2026-12-14; QA `TR-S21-001` 1.5 (FAIL/Blocked); BUG-329 0.1 |
| Item / AC | BUG-329 (High), BUG-328, AC-S21-06, AC-S21-13 |
| depends_on / blocks | W8 BUG-328 / QA retest `TR-S21-001` (HANDOFF-S21-035) |

## 1. Mục tiêu

Khôi phục tính bất biến migration của `document-template` và mở lại đường upgrade:
1. `V1.0.1__system_seeded_templates.sql` phải **byte-identical** với HEAD `bd8b9f4b`, checksum `sha256:28ef372dac8d552306a71c6cd39440d01e1499f2571d83f178987eb49de1dbda`; `plugin.json` trả checksum V1.0.1 về đúng giá trị này.
2. Giữ `V1.0.2` (BUG-328) là migration mới, áp được trên tenant đã cài bản cũ.
3. Fresh install của `document-template` qua đúng chuỗi role thật (`openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner`) vẫn PASS dù V1.0.1 đã revert (V1.0.1 cần `SELECT id FROM public.tenants`; hiện owner/migrator không có quyền này — đây là lý do bản sửa V1.0.1 tồn tại, phải giải bằng quyền tối thiểu thay vì sửa migration đã phát hành).
4. Upgrade tenant cũ (history `1.0.1 | 28ef…`) phải áp `V1.0.2`, policy 16 bảng chuyển sang `public.op_plugin_tenant()`, DIRECT read parity đúng row tenant.

## 2. Phạm vi / write scope

- `plugins/document-template/migrations/V1.0.1__system_seeded_templates.sql` (revert về HEAD, không sửa nội dung khác)
- `plugins/document-template/plugin.json` (chỉ checksum V1.0.1; giữ entry V1.0.2 + checksum hiện tại)
- `src/backend/src/main/resources/db/migration/V11.0.5__plugin_migrator_tenant_lookup.sql` (mới; tên/version có thể đổi nếu trùng, phải là migration Core mới)
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java` (chỉ grant tối thiểu cho owner khi ensure ownership)
- `src/backend/src/test/java/**` (test upgrade + fresh install thật trên PostgreSQL)
- `docs/sprints/sprint_21_plugin_direct_db/07_items/BUG-329_document_template_v101_checksum_upgrade_block.md`, `BUG-328_...md` (cập nhật kết quả/version)
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-039_00_w9_upgrade_immutability.log` (mới)
- CẤM: sửa `V1.0.0`, `V1.0.2`; sửa Core API/contract; nới quyền quá mức; sửa CONF/DES/TR; `git commit`/`push`.

## 3. Yêu cầu kỹ thuật

1. **Revert:** `git show HEAD:plugins/document-template/migrations/V1.0.1__system_seeded_templates.sql` ghi đè file; xác nhận `sha256sum` = `28ef…`; `plugin.json` checksum V1.0.1 = `sha256:28ef…`. Không đổi `V1.0.2` entry.
2. **Quyền tối thiểu:** thêm Core migration mới (ví dụ `V11.0.5__plugin_migrator_tenant_lookup.sql`) cấp **column-level** `SELECT (id) ON public.tenants` cho role thực thi migration (owner) và/hoặc provisioner theo cách tối thiểu, idempotent, có rollback/comment; không cấp `SELECT *`, không cấp bảng khác, không BYPASSRLS, không đổi RLS. Nếu cần cấp cho owner tương lai, sửa `TenantDatasourceService.ensureSchemaOwnership` để grant idempotent khi tạo/repair owner; grant phải chạy được dưới role provisioner (cấp `WITH GRANT OPTION` chỉ cho cột `id` nếu cần).
3. **Fresh install:** test true executor chain trên PostgreSQL thật: tạo tenant/schema mới, chạy V1.0.0 → V1.0.1 (bản revert) → V1.0.2 dưới `SET LOCAL ROLE <schema>_owner` không set GUC tenant; phải PASS, 16 policy `op_plugin_tenant()`.
4. **Upgrade:** fixture schema có history `1.0.0`, `1.0.1 = 28ef…` (như tenant cũ); chạy `PluginMigrationExecutor`/bootstrap với manifest hiện hành; phải áp V1.0.2 không mismatch, policy đổi, DIRECT role bound đọc đúng row (dùng `op_plugin_tenant()`), role không binding 0 row.
5. **Manifest:** xác nhận seeder/bundle refresh manifest cùng version để V1.0.2 được nhận (code `OnpremPluginCatalogSeeder.seed` đã refresh; test nếu cần). Không bump version plugin nếu không cần.
6. Chạy `mvn -f plugins/pom.xml -B -ntp -pl document-template test`, Core targeted migration/upgrade tests, và `mvn -f src/backend/pom.xml -B -ntp -DskipTests install` nếu Core migration đổi; ghi log.

## 4. Bàn giao

- File thay đổi như §2; log `S21-039_00...` có checksum, kết quả fresh install/upgrade, số test PASS.
- BUG-329 → `Fixed — In Review`; BUG-328 giữ `Fixed — In Review` (chỉ QA Resolved sau upgrade proof). Không tự QA Pass.
- Trả về: lệnh + exit, checksum, test PASS, file, residual.

## 5. Kiểm chứng

- `sha256sum` V1.0.1 = `28ef…`; `git diff` file = rỗng.
- Grant chỉ trên cột `id`; `information_schema.role_column_grants` chứng minh không có quyền bảng/khác.
- Upgrade + fresh install PASS trên PostgreSQL 16 thật; không H2/mock.
- Không chạy `git commit`/`push`; không sửa ngoài write scope.
