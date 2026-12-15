# HANDOFF-S21-047 — Developer bàn giao TASK-633

| Trường | Giá trị |
| :--- | :--- |
| Item / trạng thái | TASK-633 / **In Review – Testing** (không Done/Fixed thay QA) |
| Ngày / owner | 2026-12-14 / `sdlc-developer` |
| Baseline | `931df4fd` + uncommitted docs/items của PM/Architect; không commit/push |
| Đầu vào | TASK-633 0.1; `ADR-S21-004` 1.2 §7.1/§7.1.1; `ADR-S21-002` 1.0 §2.8.1; `DES-DB` 0.14 §17.2; `DES-API` 1.7 §20.4; `CONF-S21-001` 1.4 (AC-S21-10); `REV-S21-003` 1.2 §6 (F-04/F-05 Fixed) |
| Write scope | Chỉ `core/datasource/**`, `core/enums/PluginDbReadFailureCode.java`, `core/observability/DbReadRouteDecisionAuditor.java`, `application.properties` (phần read/replica), test tương ứng |

## 1. Tóm tắt thay đổi

- **Ghi luôn primary.** `ReadQueryExecutor` chỉ mở connection replica sau khi `ReadWriteRoutingService.routeDecision()` trả `REPLICA_OK`. Mọi nhánh khác trả primary hoặc ném lỗi; không có đường âm thầm đọc stale.
- **Điều kiện đọc replica** (tất cả phải đúng): `read.enabled` + L1 `WriteTracker` chưa ghi + L2 không có marker Redis `ryw:<tenant>:<user>` + không có header `strong` + sample lag tươi (`<= ngưỡng` đề xuất 5s) + replica healthy. Thiếu điều kiện → `PRIMARY_FALLBACK` (audit + metric), **không** phải lỗi.
- **Fail-closed:** sample thiếu/stale/`LagState.UNKNOWN`/`lagMs = null` → `PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN`; replica unhealthy → `PLUGIN_DB_READ_REPLICA_UNAVAILABLE`; lag vượt ngưỡng → `PLUGIN_DB_READ_REPLICA_LAG`. Tất cả ném `ApiException(503, code canonical, params)` **trước khi query** → envelope lỗi chuẩn archetype 4 (`code` UPPER_SNAKE, `message` tiếng Anh, `params` kỹ thuật, không PII). Primary lỗi → `PLUGIN_DB_ROUTE_FAILED`; replica lỗi → `_REPLICA_UNAVAILABLE` (không retry sang primary âm thầm). Write path không đụng replica → lỗi replica không mất ghi.
- **Probe lag:** `ReplicaLagProbe` chạy mỗi 1000 ms (đề xuất) trên thread daemon riêng (`@Observes StartupEvent`, không cần thêm dependency `quarkus-scheduler`), đọc `pg_stat_replication.replay_lag`/`write_lag` theo `application_name` + đối chiếu `pg_wal_lsn_diff(pg_current_wal_lsn(), replay_lsn)`, `SELECT 1` trên replica để health; ghi `ReplicaLagSample` vào Redis `db:replica-lag:<dbKey>` TTL 2s (đề xuất). `unknown` → fail-closed, không coi là lag=0. Probe mặc định **tắt**: bật `read.enabled` mà không có sample tươi → mọi read fail closed.
- **Catalog canonical** `PluginDbReadFailureCode` (Java `@JsonValue`, 6 mã theo ADR §7.1.1) gồm 5 mã `PLUGIN_DB_READ_*` + `PLUGIN_DB_ROUTE_FAILED`, kèm `i18nKey()` và ánh xạ alias lịch sử (`PLUGIN_DB_READ_UNAVAILABLE`, `PLUGIN_DB_REPLICA_UNAVAILABLE`, `PLUGIN_READ_REPLICA_UNAVAILABLE`, `PLUGIN_READ_REPLICA_LAG_FORBIDDEN`). Không phát ra tên cũ.
- **Audit/metric:** `DbReadRouteDecisionAuditor` ghi `action=DB_READ_ROUTE_DECISION` (INFO, grep được) với `tenant/plugin/trace/query/decision/code/route/lag_ms/lag_state/lag_source/reason`, tăng counter `openerp.plugin_db.read_route_decision_total{decision,code,route}`; chỉ field không-PII.
- `hasWrittenInCurrentRequest()` giờ fail-closed sang primary khi `WriteTracker` không đọc được trạng thái.

## 2. File đã sửa (đường dẫn tuyệt đối)

Mới:
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\enums\PluginDbReadFailureCode.java`
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\datasource\ReplicaLagSample.java`
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\datasource\ReplicaLagSampleStore.java`
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\datasource\ReplicaLagProbe.java`
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\datasource\RoutingDecision.java`
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\observability\DbReadRouteDecisionAuditor.java`
- `D:\Projects\open-erp\src\backend\src\test\java\com\vn9melody\openerp\core\readwrite\ReplicaFailClosedRoutingTest.java`
- `D:\Projects\open-erp\src\backend\src\test\java\com\vn9melody\openerp\core\readwrite\ReplicaLagProbeIntegrationTest.java`

Sửa:
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\datasource\ReadWriteRoutingService.java`
- `D:\Projects\open-erp\src\backend\src\main\java\com\vn9melody\openerp\core\datasource\ReadQueryExecutor.java`
- `D:\Projects\open-erp\src\backend\src\main\resources\application.properties` (12 dòng cuối mục 16; các dòng TASK-631/632 trong cùng file là của agent khác, tôi không đụng)
- `D:\Projects\open-erp\src\backend\src\test\java\com\vn9melody\openerp\core\readwrite\ReadWriteRoutingTest.java` (seed sample tươi để test routing cũ chạy được + assert decision code)

Không đụng: `core/tenancy`, `modules/plugin|eventhub|iam`, `plugins/*`, `sdk`, docs/rules, item khác, frontend.

## 3. Kiểm chứng (lệnh thật, kết quả thật)

Môi trường: `docker ps -a` → `openerp-postgres-primary` Up (healthy), `openerp-redis` Up (healthy), `openerp-postgres-replica` **Created (không chạy)**, port 5433 đóng. Do agent khác build đồng thời vào `src/backend/target` gây corrupt class, tôi chạy trong bản copy isolate `/tmp/task633-build` (chỉ `pom.xml` + `src`), cùng PostgreSQL primary `openerp_test`/`openerp_read` và Redis thật; **không H2, không mock DB**.

- `mvn -q -DskipTests test-compile` (tại repo) → **PASS** (compile main + test).
- `mvn -q test -Dtest=ReadWriteRoutingTest,ReplicaFailClosedRoutingTest -DfailIfNoTests=false -Dquarkus.http.test-port=0 -Dquarkus.grpc.server.test-port=0` (isolate, random ports để tránh agent khác chiếm 8081/9001) → **PASS**: `ReadWriteRoutingTest` 2/2, `ReplicaFailClosedRoutingTest` 9/9; 0 failure, 0 error. Lần chạy trước đó (không override port) bị lỗi boot `Port(s) already bound: 8081/9001` do QuarkusTest của agent khác chạy đồng thời — đã chạy lại với random port và đạt PASS.
- Log audit thực tế quan sát được: `decision=REPLICA_OK ... route=READ`, `PRIMARY_FALLBACK ... reason=write_in_current_request|ryw_marker_present|strong_consistency_requested`, `HARD_ERROR code=PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN|REPLICA_UNAVAILABLE|REPLICA_LAG ... route=WRITE`. Ví dụ: `lag_ms=10000 ... reason=lag_exceeds_threshold`; `lag_state=missing ... reason=lag_sample_missing`.
- `mvn -q test -Dtest=ReplicaLagProbeIntegrationTest -DfailIfNoTests=false` (isolate) → exit 0, **4 tests SKIPPED** do `OPENERP_TEST_REPLICA_JDBC_URL` không tồn tại; đây là **Not Run**, không phải PASS.
- Chưa chạy: full backend suite (agent khác đang build chung `target`), injection trên replica thật V-S21-88(a)–(d), i18n frontend (không phải write scope).

## 4. Rủi ro / blocker / cần quyết định

1. **Replica container không chạy** (`Created`, 5433 đóng) → phần probe/injection trên replica thật (WAL pause, stop replica, LSN diff) **Not Run**. Cần PM/ops bật profile `replica` rồi QA chạy `ReplicaLagProbeIntegrationTest` với `OPENERP_TEST_REPLICA_JDBC_URL`.
2. **Ngưỡng đề xuất, chưa duyệt:** TTL 2s / lag 5s / probe 1s và chế độ `PRIMARY_FALLBACK` vs `HARD_ERROR` vẫn gắn O-R21-05. Code dùng cấu hình, không trình bày là số đã đo/đã duyệt. Không tự nâng thành tiêu chí Pass.
3. **Enum↔TS/i18n:** phía Java đã chốt 6 mã + `i18nKey()` đúng `plugin.db.read.failure.<code>` / `plugin.db.read.decision.<code>`. TypeScript enum `PluginDbReadFailureCode` và các key `vi.json`/`en.json` nằm ngoài write scope của tôi (`src/frontend/**`, SDK) nên **không được sửa**; cần owner TASK-638/SDK thêm đúng 6 giá trị + 6 key (liệt kê trong enum) rồi QA mới check parity. Không tuyên bố đã sync frontend.
4. **Wording item vs design:** item ghi "6 `PLUGIN_DB_READ_*` + `PLUGIN_DB_ROUTE_FAILED`" (7), nhưng catalog ADR/DES/REV liệt kê **6 mã tổng** (5 `PLUGIN_DB_READ_*` + `PLUGIN_DB_ROUTE_FAILED`). Tôi triển khai theo design (6 mã). Cần PM/Architect xác nhận nếu ý định là 7.
5. Không có `console.error` (backend); không thêm module test frontend.

## 5. Việc tiếp theo cho QA (qua PM)

- Bật replica thật, chạy `ReplicaLagProbeIntegrationTest` (V-S21-88 a/b/c/d) trong **một** `TR-S21-001` canonical, nhúng log `DB_READ_ROUTE_DECISION` + metric; xác nhận 0 stale read, write vẫn OK.
- Kiểm write→primary, read→replica, read-after-write L1/L2 trong cửa sổ TTL, và `PLUGIN_DB_ROUTE_FAILED` khi primary ngắt.
- Đối soát enum Java↔TS + i18n `plugin.db.read.*` sau khi owner frontend/SDK thêm; xác nhận O-R21-05 trước khi dùng ngưỡng làm tiêu chí Pass.
