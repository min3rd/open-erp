# HANDOFF-S21-069 — Developer: TASK-643 nền tảng plugin-persistence-spi

| Trường | Giá trị |
| :--- | :--- |
| ID / item / sprint | HANDOFF-S21-069 / `TASK-643` 0.1 (High) / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản | **In Review 1.0 / 2026-12-14** — KHÔNG `Done`/`Fixed`/`Resolved`, không thay QA |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` + `sdlc-qa` + `sdlc-pm` |
| Baseline | Branch `feat/sprint-21-plugin-direct-db` @ `931df4fd` + reopen docs/changes chưa commit. Đọc `git status` trước; không ghi đè ngoài write scope. **Không commit/push.** |
| Nguồn | Work order TASK-643; ADR-S21-004 1.3 §14.1.3/§14.1.4; REV-S21-003 1.3 PASS; DES-DB 0.15 §17.1.2; DES-ARCH 0.16 §19.2.1; HANDOFF-S21-046 (TASK-632); agent_developer.md §35; RAW-S21-002 §1 |

## 1. Đã làm

1. **Artifact mới** `com.vn9melody.openerp.plugins:plugin-persistence-spi:1.0.0` tại `plugins/persistence-spi/` (module đăng ký trong `plugins/pom.xml`). Chứa resolver/provider contract (package `com.vn9melody.openerp.plugins.spi`) và `@RegisterEntity`; version do `quarkus-bom` 3.15.1 quản, **không hardcode** version/URL/secret.
2. **9 POM plugin** (`attendance,catalog,document-template,employee,form,in-app-notification,office-webapp,organization,workflow`) thêm `plugin-persistence-spi` + `quarkus-hibernate-orm-panache`, `quarkus-hibernate-orm`, `quarkus-agroal`, `quarkus-jdbc-postgresql`, CDI api (provided).
3. **9 `application.properties`** thêm PU `pu-<plugin-key>` (`datasource=${PLUGIN_PERSISTENCE_DATASOURCE:<key>-ds}`, `multitenant=DATABASE`, `packages=...entity`, schema pattern, resolver) — datasource do Core cấp, không secret tĩnh.
4. **Backend consume artifact:** `src/backend/pom.xml` depend SPI; xoá bản copy `@RegisterEntity` local và thay 6 lớp `core/tenancy/{TenantSchema*,AbstractPuSchema*}` bằng **adapter mỏng**delegate sang artifact. Lý do không xoá trắng: Quarkus/CDI discovery loại bỏ class trùng FQCN nằm trong jar dependency, làm mất bean `TenantSchemaRegistryValidator` của Core; adapter giữ nguyên exception (`ApiException`) và tenant context request-scoped của Core, còn **toàn bộ logic resolve/`SET LOCAL search_path` chỉ có một nguồn trong artifact** (chống drift R-S21-28).
5. **PoC catalog:** `@Entity` thật `@Table(name="catalog_spi_probe")` + `@RegisterEntity(schemaPattern="^tenant_[0-9a-f]{8}_catalog$", fields=...)` + `PanacheRepositoryBase<CatalogSpiProbeEntity,UUID>` + adapter `@PersistenceUnitExtension("pu-catalog")`. Không đụng mã nghiệp vụ tranche (`@PluginEntity` ở model/service vẫn còn — đúng kỳ vọng, thuộc TASK-634/635/636 re-issue).

## 2. File đã đổi (write scope)

- Mới: `plugins/persistence-spi/**` (pom + 11 Java main + 1 test).
- Sửa: `plugins/pom.xml`; 9 `plugins/<plugin>/pom.xml`; 9 `plugins/<plugin>/src/main/resources/application.properties`; `src/backend/pom.xml`.
- Backend: `core/registry/RegisterEntity.java` (xoá), `core/tenancy/{TenantSchemaResolver,TenantSchemaConnectionResolver,TenantSchemaConnectionProvider,TenantSchemaTenantResolver,AbstractPuSchemaConnectionResolver,AbstractPuSchemaTenantResolver}.java` (đổi thành adapter).
- PoC catalog: `entity/CatalogSpiProbeEntity.java`, `repository/CatalogSpiProbeRepository.java`, `tenancy/CatalogPuSchema{Connection,Tenant}Resolver.java`.
- Evidence: `08_testing/evidence/logs/S21-054_01…06_*.log`.
- Handoff: file này.

## 3. Kiểm chứng (lệnh thật, kết quả thật)

| Lệnh | Môi trường | Kết quả |
| :--- | :--- | :--- |
| `mvn -f plugins/pom.xml -pl persistence-spi -am clean install` | JDK 21.0.12, Maven 3.9.12 | **PASS** — artifact cài vào `~/.m2/.../plugin-persistence-spi/1.0.0`; test `3/3` (`S21-054_02`) |
| `mvn -f plugins/pom.xml -pl catalog -am -DskipTests clean compile` | như trên | **PASS** — `@Entity`+`PanacheRepositoryBase`+`@RegisterEntity` compile (`S21-054_05`) |
| `mvn -f src/backend/pom.xml -DskipTests clean compile` + `test-compile` | như trên | **PASS** — backend consume artifact (`S21-054_06`) |
| `mvn -f src/backend/pom.xml -Dtest=TenantSchemaResolverIsolationTest test` | PostgreSQL 16 thật `openerp_test` + Redis | **PASS** — `Tests run: 5, Failures: 0, Errors: 0` (`S21-054_04`) |
| PoC interleave `PluginSchemaInterleavePostgresTest` (trong lệnh install) | PostgreSQL 16 thật, DB **mới** `openerp_test_s21spi` (tạo/xoá bởi test, **KHÔNG H2**) | **PASS** — `Tests run: 3, Failures: 0, Errors: 0`; 2 plugin × 2 tenant xen kẽ 8 bước, mỗi lần `SET LOCAL search_path` đúng schema (`S21-054_01/02`) |
| `mvn -f plugins/pom.xml -pl <9 plugin> -am -DskipTests clean compile` | như trên | **FAIL EXIT=1, 200 lỗi `cannot find symbol`** (`S21-054_03`) — đúng VF-S21-05 (`PluginSqlQuery`/`PluginDataClient`/`PluginQueryResult` đã bị REFACTOR-10 xoá trong code tranche); **ngoài write scope TASK-643** |
| `grep -c '@PluginEntity' plugins/catalog/src/main/java` | working tree | 6 (vẫn hiện diện trong tranche — expected) |

**Chưa chạy:** full backend suite và full `quarkus:build` 9 plugin (bị chặn bởi 200 lỗi tranche ở trên + scope); frontend N/A (backend-only), không `.spec.ts`, không H2.

## 4. PoC evidence

`08_testing/evidence/logs/S21-054_01_spi_poc_interleave.log`, `S21-054_02_spi_install.log`, `S21-054_04_backend_resolver_regression.log`, `S21-054_05_catalog_poc_compile.log`, `S21-054_06_backend_consume_compile.log`. PoC dùng đúng SQL `TenantSchemaConnectionProvider.searchPathStatement` và `TenantSchemaResolver.schemaFor`; kiểm thêm rollback không rò rỉ `search_path` và fail-closed (tenant null / plugin key chuyên ký tự / sentinel `__shared__`).

## 5. Trạng thái / rủi ro / blocker

- **AC-S21-19: vẫn Blocked.** PoC cơ chế + compile 1 plugin PASS là điều kiện cần, không thay thế việc convert 9 tranche. Không tuyên bố D-01 "đã khả thi" toàn scope.
- **Blocker cho re-issue TASK-634/635/636:** 200 lỗi compile VF-S21-05 vẫn còn trong code tranche; chỉ sửa được khi PM re-issue đúng write scope (không phải TASK-643).
- Java↔TypeScript enum / i18n / UI: không đụng (item backend-only). `@RegisterEntity` giữ nguyên FQCN để 33 annotation backend không sửa; `table` là metadata cố định khớp `@Table`, không phải chuỗi truy cập dữ liệu.
- Rủi ro đã xử lý: shim class trùng FQCN trong jar làm Quarkus bỏ bean Core → đã chuyển SPI sang package riêng + adapter mỏng; regression test 5/5 PASS chứng minh.
- Không commit/push; giữ mọi thay đổi ở working tree để review.

## 6. Việc tiếp theo (qua PM)

1. Architect review adapter pattern (backend giữ type name, logic ở artifact) trước khi re-issue tranche.
2. PM re-issue TASK-634/635/636 với write scope gồm POM/PU/entity/repository + bảng ánh xạ 200 lỗi; sau đó `mvn -pl <9> clean compile` phải PASS và grep string-based data access = 0.
3. QA cập nhật **một** `TR-S21-001` canonical (tăng version), đối chiếu V-S21-94…97, không tạo TR mới; AC-S21-19 chỉ đóng sau khi tranche xong + PoC 2×2 PASS trong TR.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Handoff lần đầu sau implement nền tảng SPI artifact, 9 POM/PU, PoC catalog + interleave trên PostgreSQL thật | `sdlc-developer` theo work order TASK-643 0.1; baseline `931df4fd` |
