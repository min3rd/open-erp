# TASK-643 — Foundation: plugin-persistence-spi artifact + 9 POM Panache/PU config

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-643 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — artifact plugin-persistence-spi + 9 POM Panache/PU config + PoC compile; HANDOFF-S21-069; AC-S21-19 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` + `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `ADR-S21-004` **1.3** §14.1.3/§14.1.4 (`plugin-persistence-spi`, POM deps, 6 bước), `REV-S21-003` 1.3 PASS, `DES-DB` 0.15 §17.1.2, `DES-ARCH` 0.16 §19.2.1, `TASK-632` handoff (resolver classes), `HANDOFF-S21-069` |
| depends_on / blocks | `TASK-632` (resolver), Design ready 1.3 / blocks re-issue `TASK-634/635/636` |

## Mục tiêu / AC
Tạo nền tảng để 9 plugin dùng **`@Entity` + `PanacheRepositoryBase` của framework** (đúng chỉ thị "dùng entity, repository của framework", KHÔNG phải SDK typed-JDBC `@PluginEntity`):
1. Module artifact mới `com.vn9melody.openerp.plugins:plugin-persistence-spi` chứa `TenantSchemaResolver`, `TenantSchemaConnectionResolver`, `AbstractPuSchemaConnectionResolver`, `AbstractPuSchemaTenantResolver`, `TenantSchemaConnectionProvider`, `@RegisterEntity` (trích từ `src/backend/.../core/tenancy` + `core/registry`). Backend bỏ copy local, **cùng consume artifact** với 9 plugin (tránh drift R-S21-28).
2. Thêm dependency `quarkus-hibernate-orm-panache`, `quarkus-hibernate-orm`, `quarkus-agroal`, `quarkus-jdbc-postgresql`, CDI (provided) vào **9 POM plugin**, version do `quarkus-bom` 3.15.1 quản (không hardcode).
3. Cấu hình persistence unit `pu-<plugin>` cho 9 plugin trong `application.properties` mỗi plugin; `@PersistenceUnitExtension("pu-<plugin>")` extends `AbstractPuSchemaConnectionResolver`.
4. PoC compile: 1 plugin có `@Entity` + `PanacheRepositoryBase` + `@RegisterEntity` build PASS; 2 plugin × 2 tenant interleave đúng schema. Trước PoC, AC-S21-19 giữ **Blocked**.

## Write scope (chỉ)
`plugins/persistence-spi/**` (module mới + pom), `plugins/pom.xml`, `plugins/{attendance,catalog,document-template,employee,form,in-app-notification,office-webapp,organization,workflow}/pom.xml`, `src/backend/pom.xml` + `src/backend/src/main/java/.../core/tenancy/**` (bỏ copy local, import artifact), `src/backend/src/main/java/.../core/registry/RegisterEntity.java`, `application.properties` 9 plugin. KHÔNG sửa code nghiệp vụ plugin (thuộc tranche re-issue), docs thiết kế, rules, other items.

## Output
Artifact `plugin-persistence-spi` publish vào m2/local repo; 9 POM có dependency; PU config; PoC compile log; backend consume artifact; check-docs 0 error (nếu đụng docs).

## Kiểm chứng
`mvn install` module SPI PASS; `mvn -pl <1 plugin> clean compile` có `@Entity`/`PanacheRepositoryBase` PASS; backend compile với artifact (không copy local); grep`@RegisterEntity` consume chung; PoC interleave 2×2 log dưới `08_testing/evidence/logs/S21-054_*`; cấm H2, cấm `.spec.ts`; NO commit/push.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item foundation sau ADR 1.3 Option A + reviewer 1.3 PASS | Chỉ thị 2026-12-14; ADR-S21-004 1.3; REV-S21-003 1.3 |
