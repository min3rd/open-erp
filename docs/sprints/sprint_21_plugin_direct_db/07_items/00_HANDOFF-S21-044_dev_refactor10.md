# HANDOFF-S21-044 — Developer handoff REFACTOR-10 (SDK typed facade + canonical proto)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-044 / Developer handoff / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / cập nhật | **In Review — 1.0 / 2026-12-14** (chưa QA sign-off, chưa PM DoD, chưa xác nhận khách hàng) |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Item | [REFACTOR-10](./REFACTOR-10_sdk_typed_data_facade_and_proto.md) 0.1 (To Do) |
| Đầu vào | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 AC-S21-08/13/18/19; [ADR-S21-004](../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.2 §3.1/§3.2-E2/§4.4; [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.7 §20.1; [REV-S21-003](../09_review/05_REV-S21-003_independent_design_recheck.md) 1.2 (Design ready PASS); AGENTS #24; `agent_developer.md` #35 |
| Đọc trước / đọc tiếp | Item REFACTOR-10 + E2 của ADR-004 → handoff này → PM đối soát blocker (TASK-631/632/634-636) → QA cập nhật `TR-S21-001` |

> [!IMPORTANT]
> Đây là bàn giao code, **không** phải QA product sign-off hay PM DoD. Mọi gate QA/TR, PoC schema-resolution (AC-S21-19), O-R21-05 và xác nhận lại scope bị đảo vẫn **Pending/Not Run**. Không có `git commit`/`push`; thay đổi nằm ở working tree.

## 1. Baseline & môi trường

- Baseline: working tree tại commit `931df4fd` + bộ docs reopen chưa commit (CONF 1.4 / SOL / ADR / DES / `REV-S21-003` 1.2). Đọc `git status` trước khi sửa; không ghi đè file ngoài write scope.
- Write scope tuân thủ: chỉ `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`, `plugins/sdk/src/main/proto/**`, `plugins/sdk/pom.xml` (giữ nguyên — plugin `protobuf-maven-plugin` đã có sẵn), `plugins/sdk/src/test/**`, cộng file handoff này theo yêu cầu work order.
- Hạ tầng test thật: `openerp-postgres-primary` (localhost:5432, `openerp_dev`, user `openerp`), `openerp-redis` (localhost:6379), `openerp-minio` (localhost:9000) — dùng `docker start`, không H2/mock DB, không `.spec.ts`.
- Maven `3.9.12`, JDK `21.0.12.1`. Lệnh build dùng `-pl sdk -am` chạy từ `D:\Projects\open-erp\plugins` (root repo không khai báo module `plugins/sdk` trong reactor nên `mvn -pl plugins/sdk` từ root báo “Could not find the selected project in the reactor”).

## 2. Đã triển khai

### 2.1. Proto canonical (một file)

- Thêm `plugins/sdk/src/main/proto/cross_plugin_v1.proto` — `package openerp.crossplugin.v1`, `java_package = com.vn9melody.openerp.plugin.sdk.crossplugin.v1`, `java_multiple_files = true`. Nội dung field-level theo đúng DES-API §20.1: **12 service** (11 service dữ liệu + `PluginHealthService.Ping`), **20 rpc**, 48 message, 3 enum (`WriteStatus`, `TaskActionKind`, `NotifyLevel`), 1 oneof (`EventDeliveryEnvelope.payload`, 3 nhánh). Không có `Execute(query_id)`, `ExecuteBatch`, field `query_id`/`sql`/`table`/`column`/`descriptor`.
- Xóa `plugins/sdk/src/main/proto/plugin_data.proto` (3 rpc `Ping`/`Execute`/`ExecuteBatch`, `query_id` + `map<string, Value>`), xóa luôn `PluginDataGatewayTransport` — client gRPC dùng stub `PluginDataService.Execute` của proto cũ.
- Metadata `tenant_id`/`plugin_key`/`trace_id`/`idempotency_key` **không** nằm trong message; ghi rõ trong header proto là lấy từ mTLS/service token đã xác thực (`PluginMtlsInterceptor`/`PluginServiceIdentityResolver`). Phía SDK local DB, tenant lấy từ `TenantContext` request-scoped (do filter xác thực populate), không nhận từ tham số gọi.

### 2.2. Facade typed Entity/Repository (thay string-based)

- Thêm: `PluginEntity` (annotation đăng ký Entity Registry: `pluginKey`, `entityName`, `schemaPattern`, `allowedFields`), `PluginRepository<E,ID>` (DAO typed: `findById`/`findAll`/`findPage`/`save`/`deleteById`/`count`), `PluginRepositoryRegistry` (registry khóa `(pluginKey, entityName)`, resolve theo `Class<E>` có type-check, fail-closed nếu thiếu tenant hoặc chưa đăng ký), `TypedQuery<E>` (hợp đồng phân trang typed; SDK giữ cơ chế page/count/row-limit/routing, plugin cung cấp bind field qua session).
- `PluginDbClient`/`PluginDbSession`: thay `queryPage(String sql, String countSql, …)`/`queryMapsPage(…)` bằng `findPage(TypedQuery<T>, primary)`/`findPage(TypedQuery<T>)`; `executePage` giờ nhận `TypedQuery<T>`. `PageResult<T>` giữ nguyên record, cập nhật Javadoc.
- `PluginDbErrorCode`: thêm `PLUGIN_ENTITY_TYPE_MISMATCH`, `PLUGIN_DATA_ACCESS_STRING_FORBIDDEN` theo catalog DES-API §20.4.
- Xóa khỏi SDK main: `PluginSqlQuery`, `PluginQueryDefinition`, `PluginQueryRegistry`, `PluginQueryResult`, `PluginDataBatchStatement`, `PluginDataAccess`, `DirectPluginDataAccess`, `GatewayPluginDataAccess`, `ShadowPluginDataAccess`, `PluginDataAccessRouter`, `PluginDataClient`, `PluginDataGatewayTransport` (12 file).

### 2.3. Danh mục API cũ → mới

| Cũ (SDK) | Mới | Ghi chú |
| :--- | :--- | :--- |
| `PluginSqlQuery.read/readPage/write/writeReturning` | `TypedQuery<E>` + `PluginRepository<E,ID>.findPage` | Không còn SQL/arg-string trong SDK |
| `PluginDataAccess.query(queryId, Map)` / `write(queryId, Map)` | `PluginRepositoryRegistry.repository(Class<E>)` | Tenant từ `TenantContext`, không từ params |
| `PluginDataClient.executeBatch(List<BatchStatement>)` | outbox/gRPC `CrossPluginCommandService.Enqueue` (DES-API §20.1) | Batch descriptor bị bỏ |
| `queryPage(sql, countSql, args, countArgs, mapper)` | `PluginDbClient.findPage(TypedQuery<T>, primary)` | SDK chỉ giữ page/count mechanics |
| `plugin_data.proto` (`Execute`, `ExecuteBatch`) | `cross_plugin_v1.proto` (typed use-case rpc) | Một artifact `plugin-sdk` |
| `query_id` / `ResponseKey`-map data access | Entity Registry + `@PluginEntity` + repository typed | `ResponseKey` vẫn dùng cho payload key API |

## 3. Kiểm chứng (lệnh thật / kết quả thật)

| # | Lệnh | Môi trường | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | `cd D:/Projects/open-erp/plugins && mvn -pl sdk -am clean verify -q > /tmp/sdk_refactor10_verify.log 2>&1; echo "EXIT=$?"` | PG primary + Redis + MinIO đang chạy; Maven 3.9.12 / JDK 21.0.12.1; 2026-12-14 | **EXIT=0** (PASS). Tổng hợp surefire: `TOTAL tests=53 failures=0 errors=0 skipped=0`; 11 lớp test, trong đó 4 integration chạy PostgreSQL thật (`PluginDbDirectIntegrationTest` 16, `PluginDbBackupRestoreMinioIntegrationTest` 2, `PluginDbHealthReporterIntegrationTest` 5, `PluginDbTypedFacadePostgresIntegrationTest` 4). Log capture: `/tmp/sdk_refactor10_verify.log` |
| 2 | `grep -rnE 'PluginSqlQuery\|queryPage\(\|query_id' plugins/sdk/src/main/java plugins/sdk/src/main/proto 2>/dev/null \| wc -l` | working tree sau sửa | **0** (baseline trước sửa: 43 `PluginSqlQuery` + 4 `queryPage(` + 4 `query_id` = 51) |
| 3 | `grep -c '^service ' plugins/sdk/src/main/proto/cross_plugin_v1.proto` + `grep -o 'rpc ' … \| wc -l` + `find …/grpc-java -name '*Grpc.java' \| wc -l` | working tree + `target/generated-sources` sau `clean verify` | **12 service, 20 rpc**, protoc sinh **12** `*ServiceGrpc.java` và **100** file Java protobuf; 48 message/3 enum/1 oneof (kiểm bằng `CrossPluginProtoContractTest`) |
| 4 | `find plugins/sdk/src/main/proto -name plugin_data.proto \| wc -l` | working tree | **0** (chỉ còn `cross_plugin_v1.proto`) |
| 5 | `grep -cE 'Execute\|ExecuteBatch' plugins/sdk/src/main/proto/cross_plugin_v1.proto` | working tree | **0** (exit grep 1 = không khớp) |

> [!NOTE]
> Baseline `mvn -pl sdk -am clean verify` trước khi sửa chạy **58 test / 0 fail** sau khi `docker start openerp-postgres-primary openerp-redis openerp-minio` (58 = 53 hiện tại + 18 test facade cũ bị xóa − 13 test typed mới). Hai lần chạy đầu tiên gặp lỗi hạ tầng (MinIO chưa chạy, rồi identity-check flaky do state còn tồn), không phải lỗi code; đã chạy lại từ `clean` và PASS ổn định. Không dùng H2, không viết `.spec.ts`.

Test mới:
- `CrossPluginProtoContractTest` (4 case, không DB): descriptor kiểm 12 service/20 rpc, enums/oneof, không field descriptor-string.
- `PluginRepositoryRegistryTest` (5 case): resolve typed, fail-closed thiếu tenant/chưa đăng ký, duplicate key, entity thiếu metadata.
- `PluginDbTypedFacadePostgresIntegrationTest` (4 case, PostgreSQL 16 thật): `findPage` page+count cùng connection, row-limit, route replica ngoài read-after-write, `session.findPage`.

## 4. Blocker / rủi ro chuyển tiếp

1. **2 proto trùng ngoài write scope** (AGENTS #24 / DES-API §20.1): `src/backend/src/main/proto/plugin_data.proto` và `src/plugin-gateway/src/main/proto/plugin_data.proto` vẫn còn `Execute(query_id)`/`ExecuteBatch`. Không thuộc write scope của REFACTOR-10 → cần PM giao đúng item (TASK-631) để xóa và chuyển consumer sang artifact `plugin-sdk`.
2. **9 plugin chưa migrate** (TASK-634/635/636): grep main cho thấy **13 file** plugin dùng `PluginSqlQuery`, **47 file** dùng `PluginDataClient`; các plugin này sẽ **không compile** cho tới khi tranche migration chạy. Đây là hệ quả tất yếu của E2, không phải lỗi SDK. PM cần xếp TASK-634…636 ngay sau item này, không đóng Sprint khi còn High tồn đọng.
3. **Số service discrepancy**: work order/item ghi “11 service”, nhưng DESIGN `DES-API-S21-001` 1.7 §20.1 định nghĩa **12 service** (11 service dữ liệu + `PluginHealthService.Ping`). Tôi triển khai **toàn bộ 12 theo thiết kế đã duyệt**, không bỏ service nào. Cần PM/Architect xác nhận cách đếm (11 data + 1 health) để tránh QA hiểu nhầm khi đối chiếu.
4. **PoC schema-resolution (F-03 / AC-S21-19) vẫn Blocked**: facade typed mới cung cấp contract và registry, nhưng cơ chế `TenantSchemaResolver` theo `(tenant, plugin)` thuộc TASK-632 (ngoài scope). Không tuyên bố “mọi truy cập đã chạy entity/repository trên schema đúng” khi PoC chưa chạy.
5. **Không sửa `pom.xml`**: `protobuf-maven-plugin` 0.6.1 + `protoc 3.25.5` + `protoc-gen-grpc-java 1.65.1` đã có sẵn và sinh stub đúng; giữ nguyên để tránh đổi contract build.
6. Redis đang chạy nhưng SDK test scope không có assert Redis riêng (cache test là in-memory); chỉ PostgreSQL/MinIO được dùng trực tiếp bởi test SDK. Không có `.spec.ts` nào được tạo.

## 5. Việc tiếp theo

- PM: đối soát 4 blocker (1/2/3/4), giao TASK-631 (xóa 2 proto), TASK-632 (schema resolver) và TASK-634…636 (migrate 9 plugin) theo dependency; item REFACTOR-10 đã tự chuyển `In Review 0.2` bởi developer, PM giữ nhịp DoD.
- QA: chạy lại full-reactor build sau khi tranche migration xong; cập nhật **một** `TR-S21-001` canonical (tăng version) với grep toàn tree + build/PoC/retest; không tạo TR mới.
- Không ai tự đánh `Done`/`Fixed`/`Resolved` thay QA/PM; không commit/push khi chưa có chỉ thị.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Bàn giao lần đầu: proto canonical 12 service, facade typed, xóa string facade trong SDK, kiểm chứng build/grep/stub; ghi blocker proto ngoài scope + 9 plugin + discrepancy đếm service | `sdlc-developer` theo work order PM; baseline `931df4fd` + docs reopen; Self-reviewed |
