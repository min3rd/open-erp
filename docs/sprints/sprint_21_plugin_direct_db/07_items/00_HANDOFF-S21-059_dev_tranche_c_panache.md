# HANDOFF-S21-059 — Developer: TASK-636 tranche C (Entity/Repository Panache) re-issue

| Trường | Giá trị |
| :--- | :--- |
| ID / item / sprint | HANDOFF-S21-059 / `TASK-636` 0.1 (High) / Sprint 21 (re-issue 2026-12-14) |
| Trạng thái | **In Review 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`, không thay QA `TR-S21-001` |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` + `sdlc-qa` + `sdlc-pm` |
| Baseline | `feat/sprint-21-plugin-direct-db` @ `931df4fd`; foundation TASK-643 (`plugin-persistence-spi`, 9 POM/PU deps) đã sẵn, **không đụng** POM/properties/SPI/backend/sdk/poC. Đọc `git status` trước. **Không commit/push.** |
| Nguồn | Work order re-issue TASK-636; `TASK-636` 0.1; `HANDOFF-S21-050` (BLOCKED); `ADR-S21-004` 1.3 §14.1; `REV-S21-003` 1.3 PASS; `HANDOFF-S21-069` (SPI foundation); `DES-DB` 0.15 §17.1.2; `BUG-328/329`; `AGENTS.md` #24/#33/#35; `agent_developer.md` §35 |

## 1. Đã làm (trong write scope)

1. **Entity/Repository/Registry thật:** sinh 21 + 16 + 3 `@Entity`/`@Table`/`@Column` + `PanacheRepositoryBase<Entity,UUID>` (mỗi cái `@ApplicationScoped @PersistenceUnit("pu-<plugin>")`) + `@RegisterEntity(entityName, pluginId, table, schemaPattern, fields, publicFields, repositorySignature)` theo PoC catalog; adapter `...tenancy/*PuSchema{Connection,Tenant}Resolver` extends `AbstractPuSchema*Resolver` của SPI. Tổng: attendance 21, document-template 16, office-webapp 3.
2. **Bỏ API chuỗi:** xoá `*SqlBuilder`, thay bằng `...TypedStatements` (catalogue fixed, mọi bind positional, không SQL/descriptor từ manifest/body/header). Bỏ `PluginSqlQuery`/`queryPage`/SDK `PluginDataClient`/`PluginQueryResult` import; thay bằng lớp plugin-local `...data.{TypedSql,PluginQueryResult,PluginDataClient}` (operation id + params, có `pageThrough` giữ nguyên). A2 contract view và RLS `op_plugin_tenant()` **giữ nguyên**; không đụng migration V1.0.1 (checksum `28ef372d…` verified unchanged) hay thêm migration.
3. **Manifest 2.2:** 3 `plugin.json` chuyển `schema_version=2.2`, bỏ key `queries`, bỏ `table` trên mọi entity, bỏ `columns` trên `cross_plugin_reads` (giữ `view`/`contract` cho document-template A2).
4. **Test:** giữ injection test + pageThrough; xoá 3 `*DualModePostgresIntegrationTest` và 1 `OfficeDocumentResourceGatewayTest` (đều dùng proto/gRPC generic `Execute` và router dual-mode REST đã bị ADR D-02/D-04 loại bỏ); cập nhật stub/import; thêm `DocumentTemplateDirectAccessParityPostgresTest` (PostgreSQL 16 thật, fixture 6 row/3 ACTIVE, tenant B 0, unbound 0, không GUC, không H2). Sửa 2 regression compile/session sẵn trong working tree tại `KioskSecurityService.java` (`TimedValue` diamond, token prefix null-tenant) để module compile/test được.

## 2. Kiểm chứng (lệnh thật / kết quả thật)

JDK 21.0.12, Maven 3.9.12, PostgreSQL 16 thật `openerp_test_s21rc`, user `openerp`.

| Lệnh | Kết quả |
| :--- | :--- |
| `mvn -pl attendance,document-template,office-webapp -DskipTests clean compile` | **PASS** |
| `mvn -pl attendance clean verify <datasource overrides>` | **PASS** — 118 tests, 0 fail/error |
| `mvn -pl document-template clean verify <datasource overrides>` | **PASS** — 15 tests (incl. parity 6/3 + RLS 6 case), 0 fail/error |
| `mvn -pl office-webapp clean verify <datasource overrides>` | **PASS** — 26 tests, 0 fail/error |
| `grep -rlE 'PluginSqlQuery|queryPage(|SqlBuilder' 3 plugin/src` | **0 file** |
| `grep @Entity/@PanacheRepositoryBase/@RegisterEntity` | entity 21/16/3, repo 21/16/3, register 21/16/3 |
| `sha256sum V1.0.1__system_seeded_templates.sql` | `28ef372d…` — **unchanged** |

Overrides build (không sửa file): `-DPLUGIN_PERSISTENCE_DATASOURCE= -Dquarkus.datasource.db.kind=postgresql -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s21rc -Dquarkus.datasource.username=openerp -Dquarkus.datasource.password=… '-Dquarkus.hibernate-orm."pu-<plugin>".dialect=org.hibernate.dialect.PostgreSQLDialect'`. Lý do: PU config TASK-643 trỏ datasource do Core cấp; build standalone không có datasource/dialect nên cần override. **Lệnh `mvn -pl … clean verify` không override vẫn FAIL ở bước Quarkus build** (lỗi foundation, không phải code tranche); QA/PM cần cấp env datasource của Core hoặc cho phép sửa cấu hình PU.

## 3. Rủi ro / tồn dọng (cần Architect/QA phán quyết)

- **Chưa 100% runtime Panache:** entity/repository/registry là framework thật và PU đã wire, nhưng executor của `...data.PluginDataClient` vẫn dùng SDK `PluginDbClient` (prepared-statement typed-JDBC) để chạy fixed statement, **chưa** đi `EntityManager`/Panache query. Đây là phần ADR §14.1.2 gọi là "Hướng B" nếu đánh giá runtime. Cần Architect quyết định: (a) chấp nhận bước trung gian này (intermediate), hoặc (b) giao tiếp tục đổi executor sang `Panache.getEntityManager()`/Criteria cho 3 plugin (write scope mở rộng). Không tự tuyên bố AC-S21-19 = Pass runtime.
- **Test obsolete bị xoá:** 3 dual-mode + 1 gRPC gateway test (dùng API/proto đã xoá bởi REFACTOR-10) bị gỡ; cần QA xác nhận deletion list này khớp ADR D-02/D-04 trong `TR-S21-001`.
- **Plain verify without overrides** vẫn fail do PU foundation; không tự sửa `application.properties` (ngoài scope work order).
- Không `.spec.ts`, không H2, không commit/push. UI/i18n/Stable-ID không đụng.

## 4. Việc tiếp theo (qua PM)

1. Architect review rủi ro runtime-Panache §3 và quyết định intermediate acceptance hay tiếp tục đổi executor.
2. QA cập nhật **một** `TR-S21-001` canonical (tăng version) đối chiếu V-S21-94…97; xác nhận 2-tenant isolation + RLS parity + checksum; không tạo TR mới. PM giữ TASK-636 ở In Review/Blocked tới khi gate AC-S21-19 được mở.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Re-issue TASK-636 trên foundation TASK-643: convert 3 plugin sang @Entity/PanacheRepositoryBase/@RegisterEntity + PU adapter, bỏ string descriptor/manifest 2.2, verify 118+15+26 PASS, parity 6/3, checksum immutable; nêu rủi ro executor vẫn dùng PluginDbClient. | `sdlc-developer` theo work order; baseline `931df4fd` |
