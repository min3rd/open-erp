# HANDOFF-S21-072 — Developer: TASK-636 tranche C typed runtime conversion (option (b))

| Trường | Giá trị |
| :--- | :--- |
| ID / item / sprint | HANDOFF-S21-072 / `TASK-636` re-issue 2 (High) / Sprint 21 |
| Trạng thái | **In Review 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`, không thay `TR-S21-001` |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` + `sdlc-qa` + `sdlc-pm` |
| Baseline | `feat/sprint-21-plugin-direct-db` @ `931df4fd`; đọc `git status` trước; **không commit/push** |
| Nguồn | `16_HANDOFF-S21-070_pm_pass_drive.md` W2C; course-correction đảo ADR 1.4 (a)→(b); `TASK-636`; `00_HANDOFF-S21-059`; `CONF-S21-001` 1.4 A2; `AGENTS.md` #24/#35; `agent_developer.md` §35 |

## 1. Đã làm (trong write scope)

1. **Runtime typed query (option (b)):** thay SDK `PluginDbClient` + `*TypedStatements` raw-SQL bằng bộ ba `data/TypedStatement.java` (descriptor JPQL: entity name + field path + named bound param; INSERT/UPDATE_BY_ID/UPSERT gán field lên managed entity), `data/TypedQueryExecutor.java` (`@PersistenceUnit EntityManager.createQuery`, `persist/find/flush`, `TenantContextBridge.withTenant` + `@Transactional` JTA), và `service/*TypedQueries.java` (catalogue compile-time, 0 table/column/SQL string). `PluginDataClient` thành facade operation-id. Áp dụng cho cả 3 plugin; 77/60/11 operation được chuyển. Xoá `TypedSql.java` và `*TypedStatements.java`.
2. **A2 contract view:** giữ nguyên qua plugin credential bằng `Kind.VIEW_READ` (SDK typed JDBC, fixed statement) — KHÔNG đổi contract, KHÔNG dùng PU entity cho view Producer. RLS `op_plugin_tenant()` (BUG-328) và V1.0.1 checksum `28ef372d…` (BUG-329) **không đổi**, không thêm migration.
3. **pageThrough/i18n/Stable ID:** không đụng; service/resource giữ API operation-id.
4. **Live PU PoC:** thêm `LivePuInterleavePostgresTest` cho 3 plugin — 2 tenant × pu interleave qua EntityManager/Panache thật, cross-tenant=0, DDL denied, `withTenant` restore finally.
5. **Cấu hình test** (chỉ `src/test/resources`): datasource mặc định trỏ PostgreSQL 16 `openerp_test_s21pc`, `schema-management=none`, `PLUGIN_PERSISTENCE_DATASOURCE=<default>`.

## 2. Kiểm chứng (lệnh thật / kết quả thật)

| Lệnh (từ `plugins/`, JDK 21.0.12, Maven 3.9.12, PG16 `openerp_test_s21pc`, Redis 6379) | Kết quả |
| :--- | :--- |
| `mvn -pl attendance,document-template,office-webapp clean verify` (**không -am**) | **BUILD SUCCESS** — attendance 123, office 27, doctpl 19 tests; 0 fail/error |
| grep `createNativeQuery\|SqlBuilder\|"table"\|"operation"` trong 3 plugin `src/main` | **0/0/0/0** |
| grep `"columns"` | attendance 11, doctpl 8 — **toàn JSON/DTO key & @Column/@RegisterEntity field name, không phải SQL identifier** (xem phân loại trong `_01_grep_string_based.log`) |
| grep file `*SqlBuilder*`/`*TypedStatements*`/`TypedSql.java` | **0** |
| `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity` | 21/21/21, 16/16/16, 3/3/3 |
| `sha256sum V1.0.1__system_seeded_templates.sql` | `28ef372d…` — **unchanged**, không migration mới |
| `LivePuInterleavePostgresTest` (3 plugin) | **PASS 3/3** — 2 tenant × pu interleave, cross-tenant=0, DDL denied, withTenant restore finally |
| `DocumentTemplateDirectAccessParityPostgresTest` | **PASS** — 6 rows / 3 ACTIVE, tenant-B=0, unbound=0, no GUC |

Evidence: `08_testing/evidence/logs/S21-072_20261214T163027Z_00_baseline.log`, `_01_grep_string_based.log`, `_02_typed_query_evidence.log`, `_03_build_and_poc.log`, `_04_checksum_rls.log`.

## 3. Rủi ro / tồn dọng

- **Không tự đánh AC-S21-19 Pass:** V-S21-98/99 chỉ được QA ghi trong **một** `TR-S21-001` canonical (tăng version); dev evidence là đầu vào, không thay QA gate.
- **A2 contract view** vẫn dùng SDK typed-JDBC có fixed statement (ngoại lệ được duyệt CONF 1.4 A2), không đi qua PU entity — đã ghi rõ trong code/evidence.
- **Config datasource trong `src/main/resources/application.properties`** là placeholder build-time (env `PLUGIN_DB_*`); production do Core inject credential thật — cần Architect/PM xác nhận đây không đổi contract.
- Do brevity, một số field entity JSONB được thêm `@JdbcTypeCode(SqlTypes.JSON)` để Hibernate bind đúng kiểu; không đổi DB/migration.
- Không `.spec.ts`, không H2, không commit/push. Không đụng UI/i18n/Stable ID/POM/proto/backend/sdk/tranche khác/design/rules/TR.

## 4. Việc tiếp theo (qua PM)

- Architect re-check ADR 1.5 option (b) implementation; QA đối chiếu V-S21-98/99 trong **một** TR canonical; PM mới xét gate AC-S21-19. Không tự Pass/Done.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Convert tranche C sang typed EntityManager/JPQL (option (b)), xoá raw-SQL catalog, giữ A2/RLS/checksum, thêm live PU PoC. | Work order W2C; baseline `931df4fd` |
