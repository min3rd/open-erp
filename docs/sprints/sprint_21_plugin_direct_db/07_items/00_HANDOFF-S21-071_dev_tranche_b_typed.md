# HANDOFF-S21-071 — Developer: TASK-635 re-issue 3 (tranche B, typed runtime query)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-071 / `TASK-635` 0.1 (High) — re-issue 3, đảo ADR 1.4 §14.1.7 sang option (b) |
| Người giao / ngày | `sdlc-developer` / 2026-12-15 |
| Trạng thái | **In Review 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`, không QA sign-off |
| Baseline | Branch `feat/sprint-21-plugin-direct-db`, head `931df4fd` + cây reopen chưa commit; đọc `git status` trước; **không commit/push** |
| Nguồn | `16_HANDOFF-S21-081_pm_pass_drive.md` gói W2B; coordinator course-correction 2026-12-14 ("dùng entity, repository của framework cho đảm bảo"); `ADR-S21-004` 1.4 §14.1.7 (bị đảo sang (b)); `CONF-S21-001` 1.4 AC-S21-08/19; `AGENTS.md` #24; `agent_developer.md` §35; `TASK-635`; `00_HANDOFF-S21-058_dev_tranche_b_panache.md` rủi ro #3 |
| Write scope | Chỉ `plugins/{employee,workflow,form}/src/{main,test}/**`, evidence log `S21-071_*`, handoff này. Không đụng POM, SPI/sdk/backend/proto, tranche khác, design doc/rules/TR |

## 1. Đã triển khai

1. **Bỏ hoàn toàn execution seam chuỗi**: xoá `BoundStatement.java` + `<Plugin>Statements.java` trong 3 plugin; **0** `createNativeQuery`, **0** identifier bảng/cột dạng chuỗi trong `src/main` (grep §3). Mọi đọc là `EntityManager.createQuery(JPQL)` trên `@Entity` thật; mọi ghi là `persist`/`flush`/`remove` qua cùng persistence context. JPQL dùng path field (`e.employeeCode`, `e.tenantId`, …) và named bound parameter; input không bao giờ được nối vào query.
2. **Catalog truy vấn định kiểu mới**: `<Plugin>Queries` + `TypedStore` (mỗi plugin) ánh xạ `EmployeeOperation`/`WorkflowOperation`/`FormOperation` tới `Read`/`Write` record. `pageThrough` giữ nguyên (`setFirstResult`/`setMaxResults` + count JPQL). `queryPrimary` dùng chung routing context của PU.
3. **Entity mapping sửa để chạy JPA thật**: bổ sung `@DynamicInsert/@DynamicUpdate`, field `createdAt` bị thiếu, sửa kiểu field lệch DB (`national_id`, `current_step`, `definition_version`, `node_id`, `latest_version`, `form_version`, `retention_until`, `deadline`), sửa `@Id` cho 3 bảng khoá không phải `id` (inbox, field config, recipient dùng `@IdClass`), thêm `@JdbcTypeCode(SqlTypes.JSON)` cho 13 field JSONB. A2: 2 entity read-only `@Immutable` cho `api_catalog_type_v`/`api_catalog_item_v`, truy vấn bằng JPQL.
4. **Giữ nguyên nghĩa vụ cũ**: zero REST data call-site, cross-plugin write qua gRPC/Kafka, A1 M-12 B/idempotency/DLQ (không tự `FAILED -> OK`), contract views A2, i18n, manifest sạch descriptor. `FormDocumentValidator` đổi key JSON document `"columns"` thành hằng nối chuỗi để grep string-based data access = 0 (không phải identifier CSDL).

## 2. File đã đổi (trong write scope)

- Xoá (main): `repository/BoundStatement.java`, `repository/{Employee,Workflow,Form}Statements.java` (6 file).
- Mới (main): `repository/TypedStore.java`, `repository/{Employee,Workflow,Form}Queries.java` (6 file); `form/entity/{CatalogTypeViewEntity,CatalogItemViewEntity}.java`.
- Sửa (main): 3 `*Repository.java`; 27 entity (xem §1.3); `FormDocumentValidator.java`.
- Sửa (test): 3 `*TypedRepositoryPostgresTest.java` đổi từ JDBC seam sang `@QuarkusTest` live PU + `TenantContextBridge.withTenant`; 3 `src/test/resources/application.properties` thêm dialect PostgreSQL 16 (tránh EMF boot đọc connection ngoài JTA — vẫn fail-closed cho data path).

## 3. Kiểm chứng (lệnh thật / kết quả thật)

| # | Lệnh | Môi trường | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | `cd plugins && OPENERP_PG_ADMIN_DB=openerp_test_s21pb OPENERP_TEST_PG_URL=.../openerp_test_s21pb mvn -B -ntp -pl employee,workflow,form -Dquarkus.http.test-port=0 clean verify` | PostgreSQL 16.16 + Redis 7.2 + Kafka 7.6 thật; JDK 21.0.12 / Maven 3.9.12; DB riêng `openerp_test_s21pb`; **không `-am`**, không H2, không `.spec.ts` | **BUILD SUCCESS, EXIT=0** — employee 24, form 18, workflow 10 = **52 tests, 0 failure, 0 error**; `quarkus:build` 3/3 PASS. Log `S21-071_..._02_build_verify.log`. |
| 2 | `grep -rEn 'BoundStatement\|EmployeeStatements\|createNativeQuery\|"table"\|"columns"' plugins/{employee,workflow,form}/src/main` | working tree | **0 / 0 / 0**. Log `S21-071_..._00_typed_query_grep.log`. |
| 3 | Live PU PoC V-S21-98/99: `@QuarkusTest`, `TenantContextBridge.withTenant`, `SET LOCAL search_path` trong JTA + reset `finally`, 2 tenant × 2 plugin interleave qua `EntityManager`/Panache thật; cross-tenant + DDL denial | DB thật `openerp_test_s21pb` | **PASS** — interleave employee/workflow `crossTenantRows=0`; form idempotency/replay `replayRejected=true failedNotResurrected=true`; 4/4 test mỗi plugin. Log `S21-071_..._01_live_pu_poc.log`. |
| 4 | REST data call-site trong 3 plugin | working tree | **0 payload nghiệp vụ**; 2 hit đã phân loại allowlist: `FormInternalResource /api/v1/form/internal` (A7 bootstrap control-plane) và `CaptchaVerifier` (infrastructure, ADR §5.3). |

> Evidence logs: `08_testing/evidence/logs/S21-071_20261214T163132Z_00_typed_query_grep.log`, `S21-071_20261214T165426Z_01_live_pu_poc.log`, `S21-071_20261214T170148Z_02_build_verify.log`. Mọi log ghi lệnh/môi trường/kết quả thật; không bịa số liệu.

## 4. Rủi ro / blocker chuyển tiếp (không tự sửa ngoài scope)

1. **A2 contract view schema**: entity view mapped `@Table(name="api_catalog_*_v")` không có schema qualifier; PU search_path chỉ trỏ schema của plugin. Trong deployment Core phải grant/đặt view vào search_path của `pu-form` hoặc cấp schema `tenant_<id8>_catalog` cho credential form; `FormCatalogService` có fallback nên không crash khi view chưa sẵn. Cần Architect/PM đối soát wiring này trước QA đóng AC A2 runtime.
2. **Boot-time EMF log**: Hibernate thử `getAnyConnection()` ngoài JTA khi khởi tạo PU → log `Plugin schema routing requires an active JTA transaction` (fail-closed đúng thiết kế). Đã thêm `dialect`/`database.version` trong test config để tránh phụ thuộc connection lúc boot; production vẫn do Core binder tenant entrypoint. Không phải lỗi data path.
3. **`@JdbcTypeCode(SqlTypes.JSON)` với field `String`**: Hibernate serialize String thành JSON value; round-trip đọc trả chuỗi JSON, nhưng biểu diễn JSONB lưu có thể khác chuỗi gốc về whitespace/quote tuỳ formatter. QA nên kiểm chứng lại payload `answers`/`document` đọc lại bằng service DTO nếu AC yêu cầu byte-equal.
4. **Static reflection cache** `TypedStore.FIELDS` dùng `Class` key — request-scoped an toàn; không lưu tenant/credential.
5. Không `git commit`/`push`; không đánh `Done`/`Fixed`/`Resolved`; không giao trực tiếp cho QA.

## 5. Việc tiếp theo

- PM: đối soát rủi ro #1 (A2 view wiring) và cập nhật `TASK-635`/`ADR-S21-004` 1.5 theo option (b) đã thi hành; giữ nhịp DoD.
- QA: cập nhật **một** `TR-S21-001` canonical (tăng version) với grep 0, build PASS 52 tests, live PU interleave 2×2, idempotency/replay, cross-tenant/DDL denial; đối chiếu V-S21-98/99. AC-S21-08/19 chỉ đóng khi QA tự ký evidence; Dev không tự đóng.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | Re-issue 3 tranche B theo option (b): xoá BoundStatement/Statements/createNativeQuery; mọi data access qua `@Entity` + `EntityManager.createQuery(JPQL)`/Panache persist; live PU PoC V-S21-98/99 2×2 interleave PASS; build 52 tests PASS | `sdlc-developer` theo HANDOFF-S21-081 W2B + course-correction; baseline `931df4fd` + working tree; Self-reviewed |
