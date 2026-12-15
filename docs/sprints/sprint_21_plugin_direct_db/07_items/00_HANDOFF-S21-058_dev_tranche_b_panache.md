# HANDOFF-S21-058 — Developer: TASK-635 re-issue tranche B (nền tảng Panache)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-058 / `TASK-635` 0.1 (High) — **re-issue lần 2** trên nền tảng đúng |
| Người giao / ngày | `sdlc-developer` / 2026-12-14 |
| Trạng thái | **In Review 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`, không QA sign-off |
| Baseline | Branch `feat/sprint-21-plugin-direct-db` @ `931df4fd` + cây reopen chưa commit; đọc `git status` trước; **không commit/push** |
| Nguồn | Work order re-issue; `ADR-S21-004` **1.3** §14.1 (Hướng A — Option A, loại facade typed-JDBC); `REV-S21-003` **1.3 PASS**; `HANDOFF-S21-069`/`TASK-643` (SPI artifact + 9 POM/PU + PoC catalog); `DES-DB 0.15` §17.1.2; PoC `CatalogSpiProbe*`; AGENTS #24; `agent_developer.md` §35 |
| Write scope | Chỉ `plugins/{employee,workflow,form}/src/{main,test}/**`; không đụng POM, `application.properties`, SPI module, backend, SDK, PoC, plugin khác, docs/rules/item/TR |

## 1. Đã triển khai (đúng nền tảng Hướng A)

1. **27 entity thật của framework** (employee 17, workflow 6, form 4): thay `@PluginEntity` bằng `@Entity` + `@Table(name="plg_...")` + `@Column(name=...)` cố định + `@Id`, đăng ký `@RegisterEntity(entityName, pluginId, table, schemaPattern="^tenant_[0-9a-f]{8}_<plugin>$", repositorySignature, fields, publicFields)` từ artifact `plugin-persistence-spi`. Trường `fields` đánh dấu `@Transient` để Hibernate không map nhầm. Không tên bảng/cột nào lấy từ manifest/input.
2. **3 repository Panache**: `<Plugin>Repository` = `@ApplicationScoped @Default @PersistenceUnit("pu-<plugin>") implements PanacheRepositoryBase<Entity, UUID>`; giữ nguyên API hướng nghiệp vụ (`query`/`queryPrimary`/`write`/`writeAtomic`) và `pageThrough`; thực thi qua `EntityManager.createNativeQuery(..., Tuple.class)` với **bound parameters** (mọi predicate động là tham số, không nối input). `TypedStatement` → `BoundStatement` (SQL compile-time cố định + count statement); không `PluginDbClient`/`PluginDbSession`/`TypedQuery`/`PageResult`/`PluginEntity` còn lại trong main code.
3. **PU wiring per PoC**: mỗi plugin thêm 2 adapter `tenancy/<Plugin>PuSchema{Connection,Tenant}Resolver` (`@PersistenceUnitExtension("pu-<plugin>")`, `super("<plugin>")` hoặc extends `AbstractPuSchemaTenantResolver`) + 1 bridge `@Produces AgroalDataSource` (SPI adapter inject qualifier `@Default` trong khi datasource plugin là `@DataSource("<plugin>-ds")`).
4. **Test rewrite**: 3 `*TypedRepositoryPostgresTest` bỏ SDK facade, dùng subclass ghi đè execution seam bằng JDBC bound-parameter trên connection có `search_path` do `TenantSchemaResolver.schemaFor(tenant, plugin)` tính; giữ pageThrough, cross-tenant denial, và test idempotency/replay của form. Kiểm thêm reflection: `@Entity`/`@Table`/`@Column`/`@RegisterEntity`/`PanacheRepositoryBase`.
5. **Giữ nguyên công việc đúng của lần đầu**: manifest 2.2 (0 descriptor), xoá 7 resource REST + `EntityWriteProxyClient`/`FormEntityWriteClient`, form dùng `CrossPluginCommandService` gRPC, Kafka event consumer, A1 M-12 B/idempotency (không tự `FAILED -> OK`), A2 contract view, 0 REST data call-site, i18n `onboarding.invite.*`.

## 2. File đã đổi (trong write scope)

- Mới: `27 entity` trong `plugins/{employee,workflow,form}/src/main/java/.../entity/`; `3 repository` + `BoundStatement` (đổi tên từ `TypedStatement`) trong `.../repository/`; `9 adapter/bridge` trong `.../tenancy/`; `src/main/resources/META-INF/microprofile-config.properties` (3 plugin).
- Sửa: 3 `*TypedRepositoryPostgresTest` + `src/test/resources/application.properties` (3 plugin); xoá 3 `TestPersistenceBeans` test-scope sau khi chuyển bridge sang main.
- Không sửa: POM, `application.properties`, SPI module, backend, SDK, PoC catalog, plugin khác, docs/rules/item/TR khác.

## 3. Kiểm chứng (lệnh thật / kết quả thật)

| # | Lệnh | Môi trường | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | `cd plugins && OPENERP_PG_ADMIN_DB=openerp_test_s21rb OPENERP_PG_USER=openerp OPENERP_PG_PASSWORD=openerp_dev_password mvn -B -ntp -pl employee,workflow,form clean verify` | PostgreSQL 16 + Redis + Kafka thật; JDK 21.0.12 / Maven 3.9.12; DB riêng `openerp_test_s21rb`, mỗi test tạo/xoá DB dùng một lần, apply migration thật | **BUILD SUCCESS, EXIT=0** — Surefire: employee 23, form 18, workflow 9 = **50 tests, 0 failure, 0 error**; `quarkus:build` 3/3 PASS. Log `/tmp/s21rb_verify6.log`. Không H2, không `.spec.ts`. |
| 1b | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_21_plugin_direct_db/07_items/00_HANDOFF-S21-058_dev_tranche_b_panache.md` | working tree | **exit 0**, `checkedItems: 679, errors: []` |
| 2 | grep `@PluginEntity` trong `src/main` 3 plugin | working tree | **0 / 0 / 0** |
| 3 | grep `@Entity` / `@RegisterEntity` / `PanacheRepositoryBase` | working tree | **17/17/1**, **6/6/1**, **4/4/1** |
| 4 | grep `plugin.sdk.data` trong `src/main` | working tree | **0 / 0 / 0** |
| 5 | grep `TypedStatement` (toàn 3 plugin) | working tree | **0** |
| 6 | grep `PluginSqlQuery\|SqlBuilder\|query_id\|queryPage(` trong `src/main` | working tree | **0** |
| 7 | grep manifest `plugin.json`: `"queries"/"table"/"columns"/"operation"/query_id` | working tree | **0 / 0 / 0** |
| 8 | grep REST data resource/call-site (trừ A7 bootstrap control-plane `FormInternalResource /tenant/bootstrap`) | working tree | **0 data path** |

> Lệnh verify chạy thật 2026-12-14 với DB `openerp_test_s21rb` (tạo riêng, không dùng `openerp_test`/`openerp_dev`); mọi test dùng migration thật, dọn DB/role sau mỗi lần. Không có H2, không unit test frontend. Chưa chạy: Kafka sống (ngoài scope pom/module), load/scale test (thuộc QA/TR), PoC EM qua PU với tenant context sống (xem rủi ro #3).

## 4. Rủi ro / blocker chuyển tiếp (không tự sửa ngoài scope)

1. **`microprofile-config.properties` mới trong `src/main/resources`**: work order cấm sửa `application.properties` (tôi không sửa); nhưng `quarkus:build` cần datasource tên `employee-ds`/`workflow-ds`/`form-ds` mà TASK-643 chỉ khai báo tên PU, không khai báo datasource. Tôi thêm file config **mới**, env-driven (`PLUGIN_PERSISTENCE_DB_KIND/JDBC_URL/DB_USER/DB_PASSWORD`, không secret cứng) để build local PASS; production Core override bằng env. **Cần PM/Architect đối soát** xem đây có nằm đúng write scope/thiết kế hay nên giao item config riêng.
2. **`@Default` trên repository**: service inject repository không qualifier; `@PersistenceUnit` vẫn giữ để Panache bind PU. Cần QA xác nhận không làm mất PU routing.
3. **Đường thi production chưa chạy EM thật**: test dùng JDBC seam (cùng contract operation/statement) trên PG thật; path `EntityManager` production chỉ kiểm compile + CDI augmentation (`quarkus:build` PASS). Cần QA/PM quyết định có chạy PoC EM qua PU với tenant context sống (`TenantContextBridge.withTenant`) trong TR canonical hay không.
4. **Tenant context runtime**: SPI `TenantContextBridge` cần plugin entrypoint bind authenticated tenant; việc bind đó thuộc Core/runtime wiring, ngoài scope tranche (giữ rủi ro từ TASK-643). Không tự khẳng định AC-S21-19 Pass runtime.
5. **A1 ack-timeout/IDL/DLQ, Kafka live**: giữ ngữ nghĩa từ lần đầu; test tranche kiểm chứng idempotency/replay trên PG thật, chưa chạy Kafka sống (pom/module Kafka thuộc Core, ngoài scope).
6. Không `git commit`/`push`; không đánh `Done`/`Fixed`/`Resolved`; không giao trực tiếp cho QA.

## 5. Việc tiếp theo

- PM: đối soát rủi ro #1 (file config mới) và #3 (phạm vi kiểm chứng EM production); cập nhật `TASK-635` theo nguồn thật; giữ nhịp DoD. Nếu #1 bị từ chối, giao item config datasource riêng cho Core rồi re-verify.
- QA: cập nhật **một** `TR-S21-001` canonical (tăng version, không tạo TR mới) với grep toàn tree, build log, PoC `@Entity`/`@RegisterEntity`, fail-closed/injection, pageThrough, idempotency/replay, 2-tenant isolation; đối chiếu V-S21-94…97. AC-S21-19 chỉ đóng sau khi PoC EM/tenant context sống có evidence.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Re-issue TASK-635 tranche B trên nền tảng Hướng A: 27 `@Entity`/`@RegisterEntity`, 3 `PanacheRepositoryBase` + PU adapters, xoá `@PluginEntity`/`TypedStatement`/SDK data facade, test PG thật (pageThrough/idempotency/2-tenant), giữ zero-REST/gRPC/Kafka | `sdlc-developer` theo work order re-issue; baseline `931df4fd` + working tree; Self-reviewed |
