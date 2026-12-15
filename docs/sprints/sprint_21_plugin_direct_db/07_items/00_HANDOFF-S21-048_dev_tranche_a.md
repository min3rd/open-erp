# HANDOFF-S21-048 — Developer bàn giao TASK-634 (tranche A: catalog, organization, in-app-notification)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-048 / `TASK-634` 0.1 (High) |
| Trạng thái | **In Review / Testing** — code xong, build + test PASS trên PostgreSQL thật; chờ QA + PM gate. Không `Done`/`Fixed`/`Resolved`. |
| Ngày / owner | 2026-12-14 / `sdlc-developer` |
| Baseline | Branch `feat/sprint-21-plugin-direct-db` @ `931df4fd` + uncommitted docs/items reopen; working tree đọc trước khi sửa. Không `git commit`/`push`. |
| Input | `CONF-S21-001` 1.4 (AC-S21-08/19); `ADR-S21-004` 1.2 §3.1/§3.2-E3/X13; `DES-DB` 0.14 §17.1.1; `REFACTOR-10` (typed facade), `TASK-632` (pu-<plugin>), `TASK-631` (Kafka catalog fanout), AGENTS #24, `agent_developer.md` §35 |
| Write scope | Đúng scope item: `src/main/**`, `migrations/**`, `plugin.json`, tests của 3 plugin + xóa `SystemCatalogSyncResource` + inbox files. KHÔNG đụng sdk/backend/docs thiết kế/rules/tranche khác. |

## 1. Tóm tắt thay đổi

Chuyển 100% data access của 3 plugin sang **Entity + typed Repository** trên SDK facade REFACTOR-10 (`PluginDbClient`/`PluginDbSession`/`TypedQuery`/`PageResult`); bỏ hoàn toàn `PluginSqlQuery`, `queryPage(string)`, descriptor `queryId → SQL` của manifest, và khai báo bảng/cột bằng chuỗi từ input.

- **Entity Registry metadata**: 12 model class annotated `@PluginEntity(pluginKey, entityName, schemaPattern, allowedFields)` (5 catalog + 4 org + 3 notification) — compile-time field allowlist, schema pattern `^tenant_[0-9a-f]{8}_<plugin>$`.
- **Typed repositories** (mới): `NotificationRepository`, `OrganizationRepository`, `CatalogSyncInboxRepository`; catalog dùng `CatalogQuery`/`CatalogResult`/`CatalogBatchStatement` (plugin-owned typed statement) thông qua `CatalogGateway` → `PluginDbClient`. Mọi identifier bảng/cột là hằng compile-time; bind là positional parameter (không nối input).
- **Services/gateways** rewrite: `NotificationService`, `OrganizationService`, `CatalogGateway`, `CrossPluginEntityWriteService`, `CatalogSyncService`, `CatalogCloneService`, `SystemCatalogSyncService`, `CatalogAdminUnitSeeder`, `CatalogTenantSeeder` — không còn `PluginSqlQuery`/`PluginDataClient`/`PluginQueryResult`.
- **Manifest 2.2**: `schema_version` 2.1 → 2.2; bỏ `queries`, `table`, `columns`, `operation`; `cross_plugin_reads.columns` → `fields`; đồng bộ bản `src/main/resources/plugins/catalog/plugin.json`.
- **Schema resolver wiring** (6 bước TASK-632, phần plugin): thêm `quarkus.hibernate-orm."pu-<plugin>"...` + `plugin.schema.pattern` + `plugin.schema.resolver` vào `application.properties` của 3 plugin. Provider/connection do Core sở hữu — plugin không tự set `search_path`.
- **X13 catalog fanout**: xóa `SystemCatalogSyncResource` (3 path REST `/internal/system-catalog/**` + fanout token); thêm typed `CatalogSyncEventConsumer` (`CatalogSnapshot*/CatalogTenantSync*`, framework-agnostic), inbox `plg_catalog_catalog_sync_inbox` khóa `(event_id, tenant_id)` + idempotency `(tenant_id, snapshot_version)` qua migration `V1.2.0` (+ down), và test idempotency trên PG thật.

## 2. File đã sửa (40 files, working tree — không commit)

Xem `git status --short -- plugins/catalog plugins/organization plugins/in-app-notification`. Nhóm chính:
- Mới: `repository/` của 3 plugin (`CatalogQuery`, `CatalogResult`, `CatalogBatchStatement`, `CatalogSyncInboxRepository`, `NotificationRepository`, `OrganizationRepository`); `service/CatalogSyncEventConsumer.java`; 2 migration `V1.2.0__catalog_sync_inbox(.down).sql`.
- Xóa: `resource/SystemCatalogSyncResource.java`.
- Sửa: 12 model (`@PluginEntity`), 9 service/gateway, 3× `application.properties`, 3× `plugin.json` (+ resource copy), 5 test files.

## 3. Kiểm chứng (lệnh thật / kết quả thật)

Môi trường: `openerp-postgres-primary` + `openerp-redis` healthy; DB **mới, dedicated `openerp_test_s21ra`** (đã CREATE, KHÔNG dùng `openerp_test`/`openerp_dev`); Maven 3.9.12 / JDK 21.0.12.1. Không H2, không mock DB, không `.spec.ts`.

| # | Lệnh | Kết quả |
| :--- | :--- | :--- |
| 1 | `cd plugins && OPENERP_PG_ADMIN_DB=openerp_test_s21ra mvn -pl catalog,organization,in-app-notification clean verify` | **EXIT=0 (PASS)**. Surefire: catalog 31 test (4+3+3+3+18), organization 5 (1+2+2), notification 3 (1+2) — 39 test, 0 failures/0 errors. Log: `/tmp/task634_verify.log` |
| 2 | `grep -rnF 'PluginSqlQuery\|queryPage(\|"table"\|"columns"\|"operation"' <3 plugin>/src/main/java` | **0 / 0 / 0 / 0 / 0** cho cả 3 plugin (baseline: 73+26+12 `PluginSqlQuery`). |
| 3 | `grep -c '"table"\|"columns"\|"operation"\|"queries"' <3 plugin>/plugin.json` | **0** cho cả 3 manifest (schema_version=2.2). |
| 4 | `grep -rc '@PluginEntity' <3 plugin>/src/main/java` | **12 entity** mang metadata (schemaPattern/allowedFields) — entity registry metadata present. |
| 5 | Test catalog-sync inbox `CatalogDualModePostgresIntegrationTest.catalogSyncInboxIsIdempotentByEventAndSnapshotVersion` | **PASS** — record/replay no-op theo `(event_id,tenant_id)` + `(tenant_id,snapshot_version)`. |
| 6 | `test ! -f .../SystemCatalogSyncResource.java` | **YES** (đã xóa receiver REST). |

Ghi chú DES-DB exemption: grep ở mục 2 chỉ áp dụng cho mã data-access trong `src/main/java`; các từ `table`/`columns` trong comment Javadoc mô tả "cấm" và trong CLI/seed CSV không phải string declaration cho data access. Kiểm chứng ở mục 2 đã là 0 tuyệt đối.

## 4. Rủi ro / blocker chuyển tiếp (không tự nhận Pass)

1. **Kafka transport binding (High — ngoài write scope)**: `CatalogSyncEventConsumer` là service typed, framework-agnostic đã test idempotency trên PG thật. Tuy nhiên `pom.xml` (ngoài scope) không có `quarkus-messaging-kafka`/`smallrye-reactive-messaging-kafka`, nên chưa có adapter `@Incoming` trên `openerp.events`. Cần PM giao item pom+wiring riêng (cùng nhóm B1/B6 của TASK-631) để nối consumer vào topic. Không tuyên bố "đã consume Kafka end-to-end" khi chưa có binding.
2. **Pu JPA runtime (trung bình)**: config `pu-<plugin>` đã thêm nhưng plugin pom chưa có `quarkus-hibernate-orm-panache`; runtime hiện dùng SDK typed JDBC facade (`PluginDbClient`) — đúng cơ chế REFACTOR-10. Chuyển sang PanacheRepositoryBase cần Architect/PM duyệt pom + adapter Core. Không tự đổi contract.
3. **`@RegisterEntity` Core (ngoài scope)**: metadata đăng ký dùng `@PluginEntity` (SDK) vì `@RegisterEntity` nằm ở `src/backend/core/registry` (ngoài scope, plugin không depend backend). Cần owner TASK-632 xác nhận consumer registry đọc `@PluginEntity` metadata hay yêu cầu bước map sang `@RegisterEntity`.
4. **`api_*_v` contract views**: 3 plugin tranche A không có cross-plugin read call-site (catalog chỉ producer cho form); manifest giữ `cross_plugin_reads` dưới key `fields`. A2 đọc view bằng credential plugin là DB-level, không REST/gRPC — không có call-site mới trong tranche này.
5. **i18n/Stable ID/Zero-Emoji**: UI là bundle JS có sẵn (`main.js`), không sửa; grep `console.error`=6 chỉ ở asset vendor cũ (ngoài scope, KHÔNG phải luồng đã chạm). Không có `.spec.ts`.

## 5. Việc tiếp theo

- **QA**: trong **một** `TR-S21-001` canonical (tăng version, không tạo TR mới) ghi lại build/grep/39 test + ảnh luồng; đối chiếu X13 (`grep /internal/system-catalog/** = 0` toàn tree), idempotency catalog-sync, dual-mode rollback fail-closed, injection V-S21-88.
- **PM/Architect**: gate blocker 1 (pom+Kafka binding), 2 (Panache PU), 3 (`@RegisterEntity` map); KHÔNG mở DoD khi còn High/Blocked.
- Không commit/push; giữ diff working tree để review. Không tự đánh Done/Fixed/Resolved thay QA/PM.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Dev bàn giao TASK-634 tranche A: typed Entity/Repository 3 plugin, manifest 2.2, xóa REST catalog fanout + inbox Kafka, build/grep/test PASS trên `openerp_test_s21ra` | `sdlc-developer` theo work order TASK-634; baseline `931df4fd` |
