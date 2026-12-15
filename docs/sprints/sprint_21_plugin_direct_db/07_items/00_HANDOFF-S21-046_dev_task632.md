# HANDOFF-S21-046 — TASK-632 Tenant/schema resolver + Entity Registry (Core)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-046 / Developer handoff / Sprint 21 (mở lại 2026-12-14) |
| Người giao / người nhận | `sdlc-developer` / `sdlc-pm` (QA review sau) |
| Ngày / phiên bản | 2026-12-14 / 1.0 |
| Baseline | Branch `feat/sprint-21-plugin-direct-db` @ `931df4fd` + uncommitted reopen docs; source đọc read-only trước khi sửa. Không `git commit`/`push`. |
| Item / AC | `TASK-632` 0.1 (High); AC-S21-19 (chứng minh cơ chế resolver, KHÔNG phải toàn bộ AC conversion 9 plugin) |
| depends_on / blocks | `REFACTOR-10`, Design ready PASS (`REV-S21-003` 1.2) / blocks `TASK-634…636`, QA AC-S21-19 |

## 1. Mục tiêu và phạm vi đã làm

Triển khai phần Core của cơ chế phân giải schema theo `(tenant, plugin)` (DES-DB 0.14 §17.1.1, DES-ARCH 0.15 §19.2, ADR-S21-004 1.2 §3.2-E1, ADR-S21-001 0.11 §2.1.1):

1. `TenantSchemaResolver` — nhận tenant từ request context đã xác thực (`TenantJpaContext.requireTenantId()`) + plugin key cố định theo persistence unit; tính `tenant_<id8>_<plugin>`, validate regex `^tenant_[0-9a-f]{8}_[a-z0-9-]+$`, rồi kiểm tra registry (installation ACTIVE + Entity Registry `schema_pattern` + schema tồn tại). Sai → fail-closed (`ApiException` / `TENANT_CONTEXT_INVALID`), không fallback sang tenant/public. Có `resolveComposite` cho phương án dự phòng B (`<tenant>|<plugin>`).
2. `TenantSchemaConnectionProvider` — Hibernate `ConnectionProvider` do Core sở hữu: yêu cầu JTA transaction active, lấy connection, thực thi `SET LOCAL search_path = "<schema>", pg_catalog` (quote **chỉ** schema identifier theo M-03), cross-check tenant với request context, đảo chiều `SET LOCAL search_path TO DEFAULT` trong `finally`. Không DDL, không SQL builder, không chuỗi bảng/cột từ request.
3. `TenantSchemaConnectionResolver` / `TenantSchemaTenantResolver` + `AbstractPuSchemaConnectionResolver` / `AbstractPuSchemaTenantResolver` — building blocks để plugin tranche gắn `@PersistenceUnitExtension("pu-<plugin>")` (phương án A khuyến nghị, plugin key nằm ở cấu hình PU, không ở payload).
4. Entity Registry mở rộng: `@RegisterEntity` thêm `schemaPattern`, `repositorySignature`, `fields`; `EntityRegistryService` lưu các metadata này vào `schema_definition` (giữ key `fields` cũ tương thích consumer); `TenantSchemaRegistryValidator` dùng `schema_pattern` để validate schema trước khi cấp connection.
5. `application.properties`: thêm `openerp.plugin.schema.registry-cache-seconds=5` và template 9 PU `pu-<plugin>` (datasource/multitenant/packages). Template **để comment có chủ đích** vì entity/repository/adapter thuộc tranche `TASK-634…636` (ngoài write scope); bật PU khi tranche đó thêm entity và adapter.

DDL vẫn Core-only qua migration; không thêm/chạy DDL runtime. Backup proof gate Q13 không bị nới.

## 2. File đã sửa (write scope)

| File | Thay đổi |
| :--- | :--- |
| `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/TenantSchemaResolver.java` | mới — resolve/validate `(tenant, plugin)`, composite fallback |
| `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/TenantSchemaConnectionProvider.java` | mới — `SET LOCAL search_path` trong JTA, fail-closed |
| `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/TenantSchemaConnectionResolver.java` | mới — provider factory theo plugin key |
| `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/TenantSchemaTenantResolver.java` | mới — tenant id từ request context |
| `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/AbstractPuSchemaConnectionResolver.java` | mới — CDI adapter base cho `pu-<plugin>` |
| `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/AbstractPuSchemaTenantResolver.java` | mới — CDI adapter base cho `pu-<plugin>` |
| `src/backend/src/main/java/com/vn9melody/openerp/core/registry/TenantSchemaRegistryValidator.java` | mới — validate installation/registry/schema bằng pool JDBC độc lập |
| `src/backend/src/main/java/com/vn9melody/openerp/core/registry/RegisterEntity.java` | sửa — thêm `schemaPattern`/`repositorySignature`/`fields` (default, không break 33 annotation cũ) |
| `src/backend/src/main/java/com/vn9melody/openerp/core/registry/EntityRegistryService.java` | sửa — lưu metadata mới + `validateSchemaPattern` |
| `src/backend/src/main/resources/application.properties` | sửa — registry cache + template 9 PU (comment) |
| `src/backend/src/test/java/com/vn9melody/openerp/core/tenancy/TenantSchemaResolverIsolationTest.java` | mới — PoC PostgreSQL thật, 2 tenant cùng plugin |
| `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-046_02_grep_string_based.log` | mới — bằng chứng grep |
| `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-046_01_poc_schema_isolation.log` | mới — log chạy test PoC (xem §4) |

Không đụng `modules/plugin|eventhub|iam`, `plugins/*`, `sdk`, rules, design docs, item khác, TR. Dòng `openerp.crossplugin.grpc-data-plane-enabled` trong `application.properties` là thay đổi đồng thời của `TASK-631`, tôi không sửa.

## 3. Sáu bước cấu hình cho 9 plugin (phương án A — `pu-<plugin>`)

Lặp lại cho `catalog`, `employee`, `form`, `org-structure`, `in-app-notification`, `workflow`, `attendance`, `document-template`, `office-webapp`; chủ sở hữu bước 1–2/5–6 là tranche `TASK-634…636` + PM, Core chỉ cung cấp bước 3–4:

1. Trong `plugins/<plugin>/src/main/java/.../<plugin>.entity` thêm `@Entity`/`PanacheEntityBase`; `.../<plugin>.repository` thêm `PanacheRepositoryBase<Entity, ID>` (field/column là annotation compile-time, không phải manifest string).
2. Plugin phụ thuộc vào artifact chứa `TenantSchemaConnectionProvider` (hiện đặt tại Core `core/tenancy`; nếu SDK đóng gói facade thì `REFACTOR-10` phải ủy quyền lại Core — **không** tự nhân bản provider trong plugin).
3. Bỏ comment 3 dòng `quarkus.hibernate-orm."pu-<plugin>".{datasource,multitenant,packages}` trong `application.properties`; thêm 2 adapter `@ApplicationScoped` + `@PersistenceUnitExtension("pu-<plugin>")` extends `AbstractPuSchema*Resolver` và `@PersistenceUnit("pu-<plugin>")` trên repository.
4. Khai báo `@RegisterEntity(pluginId="<plugin>", entityName=..., table=..., schemaPattern="^tenant_[0-9a-f]{8}_<plugin>$", repositorySignature="...", fields={...})` — Core registry verify trước khi cấp connection.
5. Migration `V11.0.5+` do Core quản tạo mapping/schema; kèm checksum + backup proof gate Q13; runtime role `<schema>_app` không DDL.
6. Sau PoC + build PASS, bật `plugin.data.mode=DIRECT` theo canary tenant; rollback về `GATEWAY` (gRPC) bằng `openerp.plugin.db.direct-enabled=false`, không dựng lại REST proxy.

## 4. Kiểm chứng

| Lệnh | Môi trường | Kết quả thật |
| :--- | :--- | :--- |
| `npm run infra` | Docker Desktop 29.6.2; container `openerp-postgres-primary` (PostgreSQL 16) + `openerp-redis`; DB `openerp_test` | **PASS** — `docker ps` healthy, `localhost:5432`/`6379` mở. Không H2, không mock DB. |
| `mvn -f <isolated-copy>/pom.xml -Dtest=TenantSchemaResolverIsolationTest test` | Bản copy cô lập của `src/backend` (xem lý do bên dưới), PostgreSQL 16 thật `openerp_test`, Redis thật | **PASS** — `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, 02:16 phút. Log: `08_testing/evidence/logs/S21-046_01_poc_schema_isolation.log`. |
| `grep -rniE "create table\|alter table\|\bcolumn\b\|\btable\b\|sqlquery\|querypage\|preparestatement" core/tenancy/TenantSchema*.java core/registry/TenantSchemaRegistryValidator.java` | Working tree `931df4fd` + diff item | **7 match** = 4 dòng Javadoc mô tả **cấm** chuỗi bảng/cột + 3 lời gọi `prepareStatement` trên hằng SQL metadata cố định (`tenant_plugins`, `sys_entity_registry`, `information_schema.schemata`). **0** identifier bảng/cột động, 0 `CREATE/ALTER TABLE`, 0 `PluginSqlQuery/queryPage` trong resolver. Log: `S21-046_02_grep_string_based.log`. |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs 07_items/00_HANDOFF-S21-046_dev_task632.md` | Node 24.15.0 | **PASS** — exit 0, `{"markdownFiles":1,"checkedLinks":0,"checkedItems":676,"checkedDocumentIds":1,"errors":[]}`. |

**Nội dung PoC đã chứng minh trên PostgreSQL thật** (log trên): (1) hai tenant cùng plugin `poc` resolve ra `tenant_a0000001_poc` và `tenant_b0000002_poc` (khác nhau, khớp regex); (2) provider đặt `SET LOCAL search_path` trong JTA và mỗi tenant đọc đúng marker của mình (`TENANT-A-ONLY` / `TENANT-B-ONLY`); (3) cross-tenant bị chặn ở resolver (pair chưa đăng ký, context tenant khác, không có JTA) **và** ở ranh giới role DB (role A bị `permission denied` khi đọc schema B); (4) regex/registry từ chối `public`, prefix sai, plugin key chứa `;`; (5) composite fallback resolve cùng schema. Fixtures và role được dọn sạch sau test (`pg_namespace`/`pg_roles` trống — đã kiểm tra).

**Chưa chạy / nhiễu môi trường:** full backend suite không chạy (có agent khác build đồng thời). `mvn -f src/backend/pom.xml -Dtest=... test` ban đầu lỗi jandex/`cannot find symbol` do 3 tiến trình Maven dùng chung `src/backend/target`; chạy trong bản copy cô lập thì PASS. `EntityRegistryServiceTest` trong lần chạy chung bị fail `expected 21 but was 46` vì agent tranche khác đang ghi registry rows của `attendance`/`employee`/... vào cùng DB `openerp_test` — **không** phải do diff của item này (số dòng registry không bị thay bởi upsert metadata). Frontend N/A (item backend-only); không có `.spec.ts`.

## 5. Trạng thái / rủi ro / việc tiếp theo

- Trạng thái item: `In Review` (không tự `Done`/`Fixed`/`Resolved`, không thay QA).
- PoC schema-resolution: **PASS trên PostgreSQL thật** (§4) — điều kiện cần của AC-S21-19 đã có bằng chứng.
- AC-S21-19: **vẫn Blocked** cho đến khi 9 tranche entity/repository chuyển đổi xong, build PASS và grep string-based = 0 toàn tree; PoC cơ chế không thay thế conversion của 9 plugin. Không tuyên bố "mọi query compile-time checked" (HQL động vẫn là chuỗi). Không tự đánh QA Pass.
- Rủi ro: PU template chưa kích hoạt do thiếu entity/adapter từ tranche; `TenantSchemaRegistryValidator` cache decision 5s (`invalidate()` sau registry change); id schema dùng 8 hex đầu UUID nên va chạm prefix là rủi ro thiết kế có sẵn (PoC dùng 2 prefix khác nhau).
- Blockers ngoài tầm: build backend bị nhiễu bởi tiến trình Maven đồng thời của tác vụ khác dùng chung `src/backend/target`; đã chạy kiểm chứng trong bản copy cô lập. Các file `core/datasource/ReplicaLag*`, `RoutingDecision`, `core/observability/*` là của tác vụ khác, không thuộc diff của item này.
- Việc tiếp theo cho QA (qua PM): chạy lại trong `TR-S21-001` canonical (không tạo TR mới), đối chiếu grep `@Path`/path-string AC-S21-18, fail-closed injection V-S21-88, và full build sau khi tranche 634…636 xong.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Handoff lần đầu sau implement Core resolver/provider + registry + PoC PostgreSQL thật | `sdlc-developer` theo work order `TASK-632` 0.1; baseline `931df4fd` |
