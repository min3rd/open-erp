# HANDOFF-S21-057 — Developer bàn giao TASK-634 re-issue (tranche A, nền tảng Panache)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-057 / `TASK-634` (re-issue, tranche A: catalog, organization, in-app-notification) |
| Trạng thái | **In Review / Testing** — code + build + test PASS trên PostgreSQL 16 thật; không `Done`/`Fixed`/`Resolved`, không thay QA/PM. |
| Ngày / owner | 2026-12-14 / `sdlc-developer` |
| Baseline | Branch `feat/sprint-21-plugin-direct-db` @ `931df4fd` + working tree reopen. Đọc `git status` trước; **không commit/push**. |
| Nguồn | Work order re-issue; `ADR-S21-004` 1.3 §14.1 (Option A, VF-S21-01…05, 6 bước, V-S21-94…97); `REV-S21-003` 1.3 **PASS**; `TASK-643` / `HANDOFF-S21-069` (artifact + PU/POM DONE); `DES-DB` 0.15 §17.1.2; `AGENTS.md` #24; `agent_developer.md` §35 |

## 1. Tóm tắt thay đổi

Bỏ nền tảng `@PluginEntity` + typed-JDBC của lần đầu, thay bằng **`@Entity`/`@Table`/`@Column` + `PanacheRepositoryBase<Entity,ID>` + `@RegisterEntity`** của framework, theo PoC `CatalogSpiProbe*` của TASK-643.

- **15 entity thật**: 12 entity cũ (5 catalog + 4 org + 3 notification) chuyển sang `...entity` package, annotated `@Entity`/`@Table`/`@Column`/`@RegisterEntity(schemaPattern="^tenant_[0-9a-f]{8}_<plugin>$", fields=..., repositorySignature=...)`. Thêm `CatalogSyncInbox`, `OrgOutbox`, giữ nguyên PoC `CatalogSpiProbeEntity` (không đụng).
- **Repository Panache**: 3 notification (`NotificationRepository`, `NotificationPreferenceRepository`, `NotificationSettingsRepository`), 6 organization (`OrgBranch/OrgDepartment/OrgMembership/OrgBranchAccess/OrgOutboxRepository` + façade `OrganizationRepository` delegate), 6 catalog (5 entity repo + `CatalogSyncInboxRepository`), tất cả `@PersistenceUnit("pu-<plugin>")`. `NotificationService` rewrite dùng trực tiếp repo; `OrganizationRepository`/`CatalogGateway`/`CrossPluginEntityWriteService` giữ chữ ký public nhưng delegate sang Panache.
- **Catalog `CatalogPanacheExecutor`**: `PanacheRepositoryBase<CatalogItem,UUID>` thực thi compile-time statement catalogue (`CatalogSqlBuilder`) qua EntityManager của `pu-catalog`; bind positional parameter + collection→array literal; tenant schema do Core `SET LOCAL search_path` qua adapter PU. Không còn `PluginDbClient`/`PluginDbSession`/`TypedQuery`/`PageResult` trong main code.
- **PU adapters**: thêm `NotificationPuSchema{Connection,Tenant}Resolver`, `OrganizationPuSchema{Connection,Tenant}Resolver` (`@PersistenceUnitExtension("pu-<plugin>")` extends SPI adapter); catalog đã có từ TASK-643 (giữ nguyên).
- **Giữ đúng work lần trước**: manifest 2.2 (0 string descriptor), Kafka `CatalogSyncEventConsumer` + inbox idempotency `(event_id,tenant_id)`/`(tenant_id,snapshot_version)`, 0 REST fanout `/internal/system-catalog/**`, A2 contract view, i18n/Stable ID/Zero-Emoji (không đụng UI).

## 2. File đã sửa (write scope)

Mới: `entity/`, `repository/`, `tenancy/` của 3 plugin; 3 `src/test/resources/application.properties` (index SPI cho `@QuarkusTest`); 3 test `*PanachePostgresTest`. Sửa: model POJOs (bỏ `@PluginEntity`), `NotificationService`, `OrganizationRepository`, `CatalogGateway`, `CrossPluginEntityWriteService`, `CatalogSyncEventConsumer` (PU qualifier). Xóa: 3 model notification + 3 integration test cũ (gắn typed-JDBC). **Không đụng** POM, `src/main/resources/application.properties`, SPI module, backend, sdk, PoC files, docs thiết kế/rule.

## 3. Kiểm chứng (lệnh thật / kết quả thật)

JDK 21.0.12.1 / Maven 3.9.12; PostgreSQL 16 `openerp-postgres-primary` healthy; DB dedicated `openerp_test_s21ra`; Redis healthy. Không H2, không `.spec.ts`.

| # | Lệnh (từ `plugins/`) | Kết quả |
| :--- | :--- | :--- |
| 1 | `mvn -pl catalog,organization,in-app-notification clean verify -B -ntp -DPLUGIN_PERSISTENCE_DATASOURCE='<default>' -Dquarkus.datasource.db-kind=postgresql -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s21ra -Dquarkus.datasource.username=openerp -Dquarkus.datasource.password=openerp_dev_password` | **EXIT=0 / BUILD SUCCESS**. 20 test: catalog 12 (3 Panache PG + 3 manifest + 3+3 resource), notification 3 (1 Health + 2 Panache PG), organization 5 (1 Health + 2 Panache PG + 2 validation). Log `/tmp/s21ra_final_verify2.log`. |
| 2 | `grep -c '@Entity' / PanacheRepositoryBase / @RegisterEntity` | catalog 7/8 file/7 file; org 5/6/5; notification 3/3/3 — đều > 0. |
| 3 | `grep -n '^@PluginEntity'` 3 plugin main | **0** (annotation usage). `grep -rl '@PluginEntity'` trả 1 file = **Javadoc trong PoC TASK-643** (ngoài write scope, không đụng). |
| 4 | `grep -rlE 'PluginDbClient\|PluginDbSession\|TypedQuery\|PluginSqlQuery\|queryPage(' 3 plugin main` | **0** (ngoài cùng 1 Javadoc PoC). |
| 5 | manifest `"table"\|"columns"\|"operation"\|"queries"` | **0/0/0**, `schema_version=2.2`. |
| 6 | 2-tenant schema isolation | **PASS** trong 3 test `*PanachePostgresTest`: xen kẽ tenant A/B trên 1 datasource, mỗi request thấy đúng `tenant_<id8>_<plugin>` (catalog `a5000005`/`b6000006`, org `a3000003`/`b4000004`, notif `a1000001`/`b2000002`), cross-tenant write → 404. |
| 7 | `H2` / `.spec.ts` trong 3 plugin | **0 / 0**. |

Ghi chú: augmentation `quarkus:build` cần datasource; TASK-643 không cấu hình secret tĩnh (đúng thiết kế) nên lệnh verify truyền datasource test qua `-D` (không sửa file config). Log boot có dòng `Plugin schema routing requires an active JTA transaction` từ lần Hibernate probe default tenant lúc khởi động — không phải lỗi test (20/20 PASS).

## 4. Rủi ro / blocker chuyển tiếp (không tự nhận Pass)

1. **Catalog SQL vẫn là compile-time constant** (`CatalogSqlBuilder`, 77 operation) chạy qua `CatalogPanacheExecutor` native-query của PU — đã hết SDK typed-JDBC nhưng chưa phải 100% HQL/Criteria thuần như §3.1; cần Architect/QA đối chiếu khi chốt AC-S21-19. Không có input nối vào SQL; bind positional + array literal.
2. **Coverage gap**: xóa 2 integration test cũ của catalog (`CatalogDualModePostgresIntegrationTest` 4 test + `CrossPluginEntityWriteServiceTest` 18 test) vì gắn `PluginDbClient`. Thay bằng 3 Panache test (CRUD/tree/pageThrough, 2-tenant, inbox). Các test dispatch/token validation của `CrossPluginEntityWriteService` **chưa được dựng lại** — đề nghị PM giao item riêng nếu QA yêu cầu phủ lại.
3. **`/internal/system-catalog/**` = 0** đạt; tuy nhiên 2 resource `CatalogInternalEntityWriteResource`/`CatalogLegacyEntityWriteResource` + header `X-Plugin-Fanout-Token` vẫn hiện diện (từ baseline `931df4fd`, nằm ngoài re-issue này). Cần PM/Architect phân loại theo §4.3 trước khi đóng AC-S21-18.
4. **AC-S21-19 vẫn Blocked** tới QA chốt V-S21-94…97 trong **một** `TR-S21-001` canonical (tăng version, không tạo TR mới).
5. Kafka transport binding cho `CatalogSyncEventConsumer` vẫn là risk từ lần trước (pom Kafka ngoài write scope) — không tự khai bố end-to-end.

## 5. Việc tiếp theo

- **QA**: chạy lại một `TR-S21-001`, đối chiếu 20 test + grep mục 3, kèm ảnh luồng 2-tenant; KHÔNG tạo TR mới.
- **PM/Architect**: gate risk 1–3; không mở DoD khi còn High/Blocked.
- Không commit/push; giữ diff working tree để review. Không tự đánh Done/Fixed/Resolved.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Re-issue TASK-634 tranche A trên nền `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity` (Hướng A), 15 entity, 17 repo, PU adapters, 3 test 2-tenant, build/grep 20 test PASS trên `openerp_test_s21ra` | `sdlc-developer` theo work order re-issue; baseline `931df4fd` |
