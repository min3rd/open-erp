# HANDOFF-S21-050 — TASK-636 tranche C: BLOCKED ( prerequisites ngoài write scope )

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-050 / Developer handoff / Sprint 21 (mở lại 2026-12-14) |
| Người giao / người nhận | `sdlc-developer` / `sdlc-pm` (+ Architect để gỡ blocker) |
| Ngày / phiên bản | 2026-12-14 / 1.0 |
| Item | TASK-636 0.1 (High) — **không chuyển In Review/Test; giữ Blocked, KHÔNG Done/Fixed/Resolved** |
| Baseline | nhánh `feat/sprint-21-plugin-direct-db`, working tree uncommitted (`931df4fd` + reopen docs). Đọc `git status` trước; không ghi đè file ngoài scope; **không commit/push**. |

> [!IMPORTANT]
> Không có code conversion nào được viết (không fabrication). Lý do: điều kiện tiên quyết của thiết kế nằm **ngoài write scope** được cấp (`plugins/{attendance,document-template,office-webapp}/src/main/**`, migrations, `plugin.json`, tests). Tiếp tục "code mò" sẽ tạo ra conversion không đúng thiết kế hoặc vi phạm AGENTS.md #24/#35.

## 1. Kết luận

TASK-636 **BLOCKED**. Không thể triển khai trung thực `@Entity` + typed Repository theo `ADR-S21-004` 1.2 §3 / `DES-DB-S21-001` 0.14 §17.1.1 / 6 bước `HANDOFF-S21-046` §3 trong write scope đã giao, vì các thành phần bắt buộc (bước 2–4, 5–6 của 6 bước) chỉ tồn tại trong `src/backend` và **không được phát hành dưới dạng artifact cho plugin**, đồng thời plugin không có dependency Hibernate/Panache.

## 2. Bằng chứng (lệnh thật / kết quả thật)

| # | Lệnh | Kết quả |
| :--- | :--- | :--- |
| 1 | `mvn -pl sdk -am -B -ntp -DskipTests install` (từ `plugins/`) | **PASS** — SDK facade REFACTOR-10 (`PluginEntity`/`PluginRepository`/`PluginRepositoryRegistry`/`TypedQuery`) được cài vào m2. |
| 2 | `mvn -pl attendance,document-template,office-webapp -B -ntp -DskipTests clean compile` | **FAIL (EXIT=1)** — **200 lỗi `cannot find symbol`**, 3 lớp bị xóa bởi REFACTOR-10 vẫn được import: `PluginDataClient` (26), `PluginQueryResult` (24), `PluginSqlQuery` (4); cộng `PluginDataAccessRouter/Mode`, `PluginDbClient`. Log: `/tmp/s21rc_compile_baseline.log`. |
| 3 | `find . -name 'AbstractPuSchema*.java' -o -name 'RegisterEntity.java' -o -name 'TenantSchemaConnectionProvider.java' -o -name 'TenantRequestContext.java'` | Tất cả nằm ở `src/backend/src/main/java/com/vn9melody/openerp/core/**` — **ngoài write scope**, không có artifact plugin nào phụ thuộc (`grep` pom: không có `openerp-core`). |
| 4 | `grep -rlE 'jakarta.persistence|PanacheRepositoryBase|@PersistenceUnit' plugins/sdk/src plugins/{3}/src` | **0 file** — không có JPA/Panache trên classpath plugin; POM 3 plugin chỉ có `plugin-sdk`, `quarkus-rest-jackson`, `quarkus-smallrye-health` (xem `plugins/office-webapp/pom.xml`). `pom.xml` cũng **không nằm trong write scope**. |
| 5 | `grep -rn 'search_path' plugins/sdk/.../PluginDbConnectionManager.java` | SDK tự đặt `search_path = descriptor.schema()` (`tenant_<id8>_<plugin>`) từ credential descriptor — **không dùng** `pu-<plugin>` / `TenantSchemaConnectionProvider`. Facade REFACTOR-10 là typed-JDBC, registry plugin-local, **không phải** Entity Registry lõi và không đáp ứng bước 3–4 của 6 bước. |
| 6 | `PGPASSWORD=... docker exec ... psql ... CREATE DATABASE openerp_test_s21rc` | **PASS** — DB chuyên biệt `openerp_test_s21rc` đã tạo (đúng yêu cầu cô lập test). Chưa chạy test vì code không compile. |

## 3. Blocker cụ thể (đối chiếu 6 bước TASK-632 §3)

- **Bước 1** (`@Entity`/`PanacheEntityBase` + `PanacheRepositoryBase`): thiếu dependency Hibernate/Panache; `pom.xml` ngoài scope; `jakarta.persistence` vắng mặt.
- **Bước 2** (phụ thuộc artifact chứa `TenantSchemaConnectionProvider`): lớp chỉ ở `src/backend/core/tenancy`, không có artifact publish cho plugin → plugin **không thể import**.
- **Bước 3** (`@PersistenceUnitExtension("pu-<plugin>")` extends `AbstractPuSchema*Resolver`): lớp base chỉ ở `src/backend`; PU config vô nghĩa khi thiếu bước 1–2.
- **Bước 4** (`@RegisterEntity(..., schemaPattern, ...)` từ Core registry): annotation chỉ ở `src/backend/core/registry`; SDK chỉ có `@PluginEntity` (registry plugin-local, **không phải** Entity Registry lõi).
- **Bước 5** (migration `V11.0.5+` do Core quản + backup proof): nằm `src/backend`, ngoài scope; plugin migration hiện có (`V1.0.0/1.0.1/1.0.2`) phải giữ nguyên checksum V1.0.1 `28ef…` (BUG-329) — không đụng.
- **Bước 6** (`plugin.data.mode=DIRECT` + kill switch `openerp.plugin.db.direct-enabled=false`): config nằm `src/backend/application.properties`, ngoài scope.

Ngoài ra còn **mismatch thiết kế ↔ hiện trạng**: `REFACTOR-10` đã giao facade typed-JDBC (không phải Panache), schema lấy từ credential descriptor. Cần PM/Architect chốt: (a) mở rộng scope + publish artifact Core cho plugin + thêm dependency Panache, **hoặc** (b) sửa thiết kế/ADR để chấp nhận facade typed-JDBC của SDK là hiện thực hợp lệ và định nghĩa lại "Entity Registry" = `PluginRepositoryRegistry`.

## 4. Đã giữ / không đụng

- Không sửa `src/backend`, `sdk`, tranche khác, docs/rules, item khác (ngoài file handoff này theo yêu cầu work order).
- Không đụng migration `document-template` (V1.0.1 checksum `28ef…` bất biến theo BUG-329; V1.0.2 RLS `op_plugin_tenant()` theo BUG-328 phải tiếp tục đúng).
- Không viết `.spec.ts`, không H2. DB test `openerp_test_s21rc` đã tạo sẵn; test env vars `OPENERP_PG_ADMIN_DB` / `OFFICE_IT_DB_URL` sẵn sàng trỏ vào DB này khi code compile được.

## 5. Việc tiếp theo (qua PM)

1. PM/Architect gỡ 6 blocker §3 (quyết định (a) hoặc (b)) và/hoặc mở rộng write scope cho TASK-636 (bao gồm `pom.xml` và artifact Core cần thiết).
2. Sau khi có nguồn, re-issue TASK-636 với write scope khớp thiết kế; developer sẽ convert 3 plugin, grep string-based = 0, chạy `mvn -pl ... clean verify` trên `openerp_test_s21rc`, kiểm tra document-template DIRECT 6 row/3 ACTIVE + RLS parity và checksum V1.0.1 unchanged.
3. QA: giữ nguyên một `TR-S21-001` canonical; không đánh Done/Fixed/Resolved thay QA.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Handoff blocked: evidence compile FAIL 200 lỗi, hạ tầng Panache/Core-resolver/Entity-Registry nằm ngoài write scope, mismatch SDK facade vs thiết kế; DB test chuyên biệt đã tạo | `sdlc-developer` theo work order TASK-636; baseline working tree uncommitted |
