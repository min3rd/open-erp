# HANDOFF-S21-081 — Developer bàn giao TASK-634 re-issue 2 (tranche A, runtime typed)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-081 / `TASK-634` (re-issue 2: catalog, organization, in-app-notification) |
| Trạng thái | **In Review / Testing** — code + build + test trên PostgreSQL 16 thật; không `Done`/`Fixed`/`Resolved`, không thay QA/PM. |
| Ngày / owner | 2026-12-14 / `sdlc-developer` |
| Baseline | Branch `feat/sprint-21-plugin-direct-db`; đọc `git status` trước sửa; **không commit/push**. Các file POM/docs/rules đã modified từ trước không thuộc re-issue này. |
| Nguồn | `HANDOFF-S21-081` (PM work order W2A); `TASK-634` 0.1; `HANDOFF-S21-057` §4 risk 1; ADR-S21-004 §14.1.7 (đang bị đảo sang option (b) theo chỉ thị người dùng); `CONF-S21-001` AC-S21-08/19; `AGENTS.md` #24; `agent_developer.md` §35 |

## 1. Tóm tắt thay đổi

Thực hiện option (b): **mọi truy cập dữ liệu nghiệp vụ đi qua `@Entity` + EntityManager/Panache, không SQL text, không tên bảng/cột dạng chuỗi**.

- **Catalog**: xóa `CatalogSqlBuilder` và `createNativeQuery`. Thay bằng `CatalogTypedQueries` (77 query id) phát `CatalogQuery` định kiểu: HQL/JPQL chỉ dùng tên `@Entity` + đường dẫn field và **named bound parameter** cho mọi giá trị; write dùng `entityClass` + map tên field (Panache `persist` / `EntityManager.find` + `flush` / JPQL bulk DML). `CatalogPanacheExecutor` thực thi `SELECT`/`COUNT`, insert/update-by-id (kiểm scope tenant), bulk DML, và 3 đường đặc biệt (descendants BFS, merged DISTINCT ON bằng dedupe tenant-ưu tiên, parents-with-children) bằng JPQL. Giữ `pageThrough` (size do caller, không fix 100), idempotency X13 và `X-Plugin-Fanout` như baseline. Thêm entity `CrossPluginInbox` (`@RegisterEntity`) cho bảng inbox đã có migration.
- **Organization / in-app-notification**: rà soát xác nhận 0 `createNativeQuery`/SQL builder; data access đã là `PanacheRepositoryBase.find/count/update` trên entity field (`tenantId`, `recipientId`,...). Không đổi code nghiệp vụ; chỉ bổ sung PoC test.
- **Live PU PoC (V-S21-98/99)** cho cả 3 plugin: `TenantContextBridge.withTenant` trong JTA, xen kẽ 2 tenant, interleave 2 tenant × 2 plugin key (`catalog`, `org-structure`) qua đúng ConnectionProvider của PU, kiểm tra `SET LOCAL search_path` trong transaction và `DEFAULT` sau commit, từ chối cross-tenant, từ chối DDL bằng credential hạn chế, và `tenant_context_after_finally=null`. Ghi evidence log `S21-070_*`.

## 2. File đã sửa

- Mới: `plugins/catalog/src/main/java/.../gateway/CatalogTypedQueries.java`, `.../entity/CrossPluginInbox.java`, `plugins/catalog/src/test/java/.../gateway/S21_070LivePuPoCTest.java`, `plugins/organization/src/test/java/.../service/S21_070OrganizationLivePuPoCTest.java`, `plugins/in-app-notification/src/test/java/.../service/S21_070NotificationLivePuPoCTest.java`.
- Sửa: `plugins/catalog/src/main/java/.../repository/CatalogQuery.java`, `.../repository/CatalogPanacheExecutor.java`, `.../gateway/CatalogGateway.java`, `.../service/CrossPluginEntityWriteService.java`.
- Xóa: `plugins/catalog/src/main/java/.../gateway/CatalogSqlBuilder.java`.
- Test profile của 3 plugin `*PanachePostgresTest`: đổi DB sang `openerp_test_s21pa`.
- Evidence: `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-070_*`.
- **Không đụng**: POM, SPI, sdk, backend, proto, plugin tranche khác, docs thiết kế/rules, TR, index/ID PM, `.spec.ts`, UI.

## 3. Kiểm chứng (lệnh thật / kết quả thật)

JDK 21.0.12.1, Maven 3.9.12, PostgreSQL 16 (`openerp_test_s21pa`, extensions `btree_gist` + `pg_trgm`), Redis + Kafka chạy; `-Dquarkus.http.test-port=0`; **không `-am`, không H2, không `.spec.ts`**.

| # | Lệnh | Kết quả |
| :--- | :--- | :--- |
| 1 | `mvn -pl catalog,organization,in-app-notification clean verify -B -ntp -DPLUGIN_PERSISTENCE_DATASOURCE='<default>' -Dquarkus.datasource.db-kind=postgresql -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s21pa -Dquarkus.datasource.username=openerp -Dquarkus.datasource.password=openerp_dev_password -Dquarkus.http.test-port=0` | **EXIT=0 / BUILD SUCCESS**, 15:56 min. Catalog 7 test, notification 7 test, organization 6 test — **20/20 PASS**, 0 FAIL/ERROR. Log `/tmp/s21pa_full_verify2.log`. |
| 2 | `grep -RInE 'CatalogSqlBuilder\|createNativeQuery\|EXEMPT_FIXED_BOUND_CATALOG\|"table"\|"columns"' plugins/{catalog,organization,in-app-notification}/src/main` | **0**. |
| 3 | Typed query evidence: `createQuery(`, `PanacheRepositoryBase`, `.persist(`, `find("tenantId...")` trong 3 plugin main | **61 dòng** (JPQL/Panache, không SQL text). |
| 4 | Live PU PoC catalog | **PASS**: 2 tenant A/B + 2 plugin key (`catalog`, `org-structure`) interleave 8 lần; `SET_LOCAL ... tenant_a5000005_catalog` / `tenant_b6000006_catalog`; cross-tenant denial = `Plugin schema tenant does not match...`; DDL denial = `permission denied for schema tenant_a5000005_catalog`; `search_path_after_commit="$user", public`; context=null. Evidence: `S21-070_20261214T163352Z_catalog_live_pu_poc.log`. |
| 5 | Live PU PoC organization | **PASS**: `pu-org-structure`, 2 tenant interleave, `SET_LOCAL` đúng schema, entity rows=1 mỗi tenant, cross-tenant/DDL denial, context=null. Evidence: `S21-070_20261214T164429Z_organization_live_pu_poc.log`. |
| 6 | Live PU PoC in-app-notification | **PASS**: `pu-in-app-notification`, 2 tenant interleave, `SET_LOCAL` đúng schema, entity rows=1 mỗi tenant, cross-tenant/DDL denial, context=null. Evidence: `S21-070_20261214T163856Z_in-app-notification_live_pu_poc.log`. |

## 4. Rủi ro / blocker chuyển tiếp (không tự nhận Pass)

1. ADR-S21-004 1.4 vẫn ghi option (a) ACCEPT INTERMEDIATE; code đã theo option (b). Cần Architect hoàn tất đảo ADR 1.5 (W1) và reviewer re-check trước khi QA chốt AC-S21-19. Không tự sửa docs thiết kế.
2. `CatalogPanacheExecutor.merged` dùng JPQL select-all + dedupe Java để mô phỏng `DISTINCT ON`; đúng ngữ nghĩa tenant-ưu tiên nhưng không phải SQL duy nhất — cần QA đối chiếu nếu có fixture đặc biệt.
3. Coverage gap từ HANDOFF-S21-057 §4.2 (dispatch/token validation của `CrossPluginEntityWriteService` đã bị xóa ở re-issue trước) vẫn chưa được dựng lại — đề nghị PM giao item riêng nếu QA yêu cầu.
4. AC-S21-08/19 vẫn do QA chốt trong **một** `TR-S21-001` canonical (tăng version, không tạo TR mới); developer không đánh Pass/Done.

## 5. Việc tiếp theo

- QA: chạy lại `TR-S21-001`, đối chiếu reactor verify + grep mục 3 + 3 evidence log PoC; KHÔNG tạo TR mới.
- PM/Architect: gate rủi ro 1–3; không mở DoD khi còn High/Blocked.
- Không commit/push; giữ diff working tree để review.

## 6. Kết quả reactor cuối

```
Open-ERP Catalog Plugin ........... SUCCESS [05:32 min]   (7 test)
Open-ERP In-app Notification ...... SUCCESS [05:38 min]   (7 test)
Open-ERP Organization Plugin ...... SUCCESS [04:39 min]   (6 test)
BUILD SUCCESS — Total time: 15:56 min — 2026-12-14T23:45:20+07:00
```
Không có test nào bị skip/fail/error. Lần chạy đầu bị lỗi CDI do PoC test inject repo thiếu qualifier `@PersistenceUnit`; đã sửa và chạy lại từ đầu, kết quả như trên. Không commit/push.
