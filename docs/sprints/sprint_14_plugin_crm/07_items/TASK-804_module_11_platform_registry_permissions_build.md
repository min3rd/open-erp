# [TASK-804] Module #11 platform — ModuleKey/ModuleRegistry, 63 permission, role seed, POM/build config & baseline tests (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-804` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **To Do — Ready (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `FEAT-88` · blocks: `TASK-805`, `TASK-806`, `TASK-807`, `TASK-808`, `TASK-810` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Đưa `crm` thành module thứ 11 in-process đúng `ADR-S14-001` 1.1: `ModuleKey.CRM("crm", "com.vn9melody.openerp.plugins.crm.")`, descriptor 63 permission/8 dependency/screen `/apps/crm`+11 child/contribution/eventSubscriptions, package map, `plugin-crm` artifact `lib`, backend dependency, `pu-crm` (5 property) + resolver scaffold, `module-key.ts`, `build-web-sme.mjs`/`angular.json` project `crm-plugin` + tối thiểu shell để build 11 module pass; seed idempotent 3 role hệ thống mới `CFO`, `BRANCH_MANAGER`, `AUDITOR` + mapping 9 vai trò theo `DES-API` §1.5; cập nhật test registry/permission/module lifecycle trên PostgreSQL/Redis thật. Chưa viết nghiệp vụ CRM (thuộc TASK-808/809).

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-02, AC-17, AC-24; hỗ trợ AC-01/21/34`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleKey.java`
- `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleRegistry.java`
- `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModulePermissionSeeder.java (hoặc seeder CRM được gọi sau permission seed)`
- `plugins/pom.xml`
- `src/backend/pom.xml`
- `src/backend/src/main/resources/application.properties (thêm `pu-crm`; không đổi 10 PU cũ)`
- `plugins/crm/pom.xml`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/** (chỉ skeleton platform: package root, tenancy `CrmPuSchemaTenantResolver`/`CrmPuSchemaConnectionResolver`; không viết nghiệp vụ)`
- `src/frontend/shared/module-host/module-key.ts`
- `scripts/build-web-sme.mjs`
- `src/frontend/web/angular.json (project `crm-plugin`)`
- `plugins/crm/web/src/main.ts + tối thiểu bootstrap shell cho build 11 module (TASK-810 thay bằng app thật)`
- `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleRegistryTest.java`
- `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleFoundationIntegrationTest.java`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/platform/PlatformTenantModuleApiTest.java`
- `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmRolePermissionIntegrationTest.java (mới)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-804_module_11_platform_registry_permissions_build.md`

## 2. Deliverables / Output cần bàn giao

- Code thay đổi đúng write scope; 11 module/157 module permission/159 tổng permission; `ModuleKey.CRM` đồng bộ Java↔TS; manifest `/apps/crm`; toggle off/on fail-closed 403 `MODULE_DISABLED_FOR_TENANT`.
- Role seed idempotent 3 vai trò mới + mapping 9 vai trò theo `DES-API` §1.5 (không nới quyền role khác ngoài mapping; `TENANT_OWNER`/`TENANT_ADMIN` all 63); test role/permission/data scope trên PostgreSQL/Redis thật.
- Test registry/foundation/platform + role permission pass; evidence log/lệnh vào handoff Dev (hoặc ghi trong item) — không commit `.tmp`/artifact.
- Cập nhật item file này + ghi rõ phần còn phụ thuộc TASK-805/808/812 (entity count 149, RLS 151, architecture counts).

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- `mvn -f plugins/pom.xml -pl crm -am test` (hoặc lệnh Maven tương ứng) + test backend module/permission/role trên PostgreSQL & Redis thật (không H2/mock DB); ghi DB test riêng.
- `mvn -f src/backend/pom.xml test` cho `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`, `PlatformTenantModuleApiTest` và các test bị ảnh hưởng; không nới assertion thành `>=`.
- Kiểm `ModuleAccessFilter` package map `com.vn9melody.openerp.plugins.crm.resource` → CRM; module 10 cũ giữ nguyên key/permission/route.
- Kiểm build web tối thiểu 11 module hoặc ghi rõ blocker nếu chờ TASK-810; `i18n:check` không lỗi do module key.
- Boundary Jandex: không import internal module khác, không token cấm; cập nhật kỳ vọng entity/resource đầy đủ ở TASK-812 sau khi có entity/resource.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Không sửa `docs/sprints/sprint_14_plugin_crm/**` ngoài cập nhật item này (PM sở hữu reading guide/index); không sửa AGENTS/rules; không đổi 10 module hiện hữu.
- Build web 11/11 thật chỉ được chốt sau TASK-810/811; TASK-804 chỉ đảm bảo cấu hình project/shell không làm vỡ build.
- TASK-806/807 có thể chạy song song sau TASK-804; TASK-805 chạy sau TASK-804; TASK-808 chờ 804+805+806+807.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **To Do — Ready (PM chưa dispatch Dev)** |
