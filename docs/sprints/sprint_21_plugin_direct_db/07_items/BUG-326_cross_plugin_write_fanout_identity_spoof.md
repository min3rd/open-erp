# BUG-326 — Cross-plugin write tin fanout token + header tự khai, cho phép giả tenant/plugin nguồn

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-326 / Bug / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Resolved (QA retest PASS 2026-12-09; giữ 0 Critical/High qua TR-S21-001 3.0 + REV-S21-002 5.0 CLOSED 2026-12-15)** — phương án 1 đã triển khai và được QA kiểm chứng độc lập trên PostgreSQL/Redis/Kafka thật; OBS-05/06 theo dõi riêng có owner |
| Owner / phát hiện | `sdlc-developer` (TASK-610) + `sdlc-architect` (mô hình auth) / `sdlc-qa`; PM điều phối hotfix |
| Môi trường / baseline | `develop` `86198b68` + working tree Sprint 21; PostgreSQL 16.16, Redis 7.2, Kafka 7.6.0; backend test profile `openerp_test` |
| Liên quan | TASK-610, AC-S21-02, AC-S21-03, AC-S21-12, Q8/Q10; `TR-S21-001` 1.3 TC-S21-13/TC-S21-14; HANDOFF-S21-015 1.0; HANDOFF-S21-017 1.0 (alignment — chưa thấy trong working tree, OBS-05); HANDOFF-S21-018 1.0 |
| Write scope | Chỉ file bug này; QA không sửa code/design/confirmation/rules |

## 1. Tóm tắt

Endpoint mới `POST /api/v1/internal/cross-plugin-writes` (TASK-610) chấp nhận **shared fanout token** và lấy `tenant_id` từ header `X-Tenant-Id`, `plugin_key` nguồn từ header `X-Plugin-Key`. Token này được inject vào **mọi plugin container** (`PLUGIN_FANOUT_TOKEN`). Vì vậy bất kỳ plugin container nào (kể cả plugin bị compromise/độc hại theo threat model Q10) đều có thể:

1. Tự khai tenant bất kỳ (`X-Tenant-Id`) và plugin nguồn bất kỳ (`X-Plugin-Key`).
2. Enqueue một cross-plugin write event vào outbox của tenant bị giả mạo.
3. Consumer xử lý event theo tenant đó và ghi vào schema plugin đích.

Kết quả: phá cô lập tenant ở đường ghi liên plugin, audit ghi sai nguồn, và thay thế Internal Write Proxy bằng một đường có cùng mô hình tin cậy header.

## 2. Bước tái hiện (thiết kế/runtime, không cần quyền superuser)

1. Lấy `PLUGIN_FANOUT_TOKEN` từ environment của một plugin container; bằng chứng: `PluginLifecycleService.runtimeEnv` đặt `env.put("PLUGIN_FANOUT_TOKEN", value)` cho mọi container (`src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginLifecycleService.java`, nhánh `runtimeEnv`). Token này còn xuất hiện trên header `X-Plugin-Fanout-Token` trong request Core → plugin (`PluginFanoutService.request`), nên plugin có thể đọc từ inbound request thay vì env.
2. Gọi endpoint nội bộ:

```http
POST /api/v1/internal/cross-plugin-writes
X-Plugin-Fanout-Token: <PLUGIN_FANOUT_TOKEN>
X-Tenant-Id: <tenant-bị-giả>
X-Plugin-Key: <plugin-nguồn-giả>
Content-Type: application/json

{
  "target_plugin": "employee",
  "target_entity": "<entity đã đăng ký>",
  "record": { "...": "..." },
  "idempotency_key": "<uuid>"
}
```

3. `InternalCrossPluginWriteResource.authenticate` (`src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/InternalCrossPluginWriteResource.java`) đi nhánh fanout token, **không** kiểm tra token gắn với `tenant_id`/`plugin_key`, rồi trả `Caller(parseUuid(tenantHeader), pluginKey)`.
4. `CrossPluginWriteService.request` enqueue outbox theo `caller.tenantId()`; consumer áp dụng event cho tenant bị giả.

## 3. Kỳ vọng / thực tế

| Hạng mục | Kỳ vọng | Thực tế |
| :--- | :--- | :--- |
| Danh tính nguồn | Tenant/plugin nguồn lấy từ identity đã xác thực (service JWT/mTLS), không từ header | Lấy từ `X-Tenant-Id`/`X-Plugin-Key` khi có fanout token |
| Phạm vi fanout token | Chỉ Core → plugin (một chiều), hoặc token per-plugin | Shared token trong mọi plugin container; dùng được cho plugin → Core |
| Cô lập tenant | Plugin không thể tạo ghi chéo tenant | Có thể enqueue cho tenant tùy ý nếu biết tenant ID |
| Audit | `tenant/plugin/trace` đúng nguồn | Ghi theo tenant/plugin giả mạo |

Bằng chứng test hiện hành: `CrossPluginWriteInternalResourceTest` (27/27 test eventhub PASS trong `TR-S21-001`) có ca "fanout caller enqueues once; tenant comes from the header, not the body" — tức hành vi header-driven đã được test như hành vi mong đợi, không có ca từ chối header giả.

## 4. Ảnh hưởng

- **Tính toàn vẹn dữ liệu tenant**: ghi chéo tenant qua outbox, phụ thuộc target handler/entity registry.
- **Audit/forensics**: event và `plugin_operation_logs` mang tenant/plugin giả, che dấu nguồn thật.
- **Ranh giới thay thế Internal Write Proxy**: Q7/Q8 yêu cầu bỏ Proxy và chỉ ghi chéo qua Kafka/outbox có kiểm soát; đường mới chưa đáp ứng kiểm soát danh tính.
- Không cần superuser/DB role; chỉ cần quyền đọc env của plugin container (mặc định có).

## 5. Đề xuất xử lý (chuyển PM/Architect quyết định)

1. Bắt buộc plugin → Core dùng `PLUGIN_SERVICE` JWT (hoặc mTLS client identity) cho `/cross-plugin-writes`; bỏ nhánh fanout token cho chiều plugin → Core.
2. Nếu phải giữ fanout token: phát token per-plugin gắn `plugin_key`/tenant hoặc ký request; thêm kiểm tra ledger `(tenant, plugin)` ACTIVE trước enqueue.
3. Thêm test âm: fanout token + `X-Tenant-Id` khác tenant của token/ledger → 403; `X-Plugin-Key` giả → 403; audit `DENY`.
4. Nếu PM chấp nhận residual, phải ghi quyết định/nguồn vào CONF/ADR và residual risk; QA không tự đóng High.

## 6. Triển khai hotfix (phương án 1, HANDOFF-S21-015)

**Trạng thái:** `Resolved — QA retest PASS 2026-12-09` (giữ lịch sử `Fixed — In Review` và evidence Developer bên dưới).

### 6.1 Hành vi sau sửa

| Tình huống | Kết quả |
| :--- | :--- |
| `X-Plugin-Service-Token` là `PLUGIN_SERVICE` JWT hợp lệ, không header lệch | `200`, tenant/plugin lấy từ claim JWT; body `tenant_id` bị bỏ qua |
| Thiếu/sai service JWT | `401` envelope chuẩn, không enqueue |
| Request có `X-Plugin-Fanout-Token` khác rỗng | `403 CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`, không enqueue/settle |
| `X-Tenant-Id` có mặt và khác claim `tenant_id` | `403 CROSS_PLUGIN_WRITE_TENANT_MISMATCH`, audit DENY, không enqueue |
| `X-Plugin-Key` có mặt và khác claim `plugin_key` | `403 CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`, audit DENY, không enqueue |
| `applied`/`failed` không có service JWT hoặc có fanout token | `401`/`403` tương ứng, không ghi acknowledgement |
| Header khớp claim JWT | Vẫn `200`; header chỉ để đối chiếu, không làm identity |

### 6.2 Audit DENY

- Bảng `plugin_operation_logs`, `operation = CROSS_PLUGIN_WRITE`, `step = REQUEST_DENIED`, `result = FAILED` (CHECK constraint chỉ cho STARTED/OK/FAILED/COMPENSATED).
- `detail` JSON: `decision=DENY`, `reason` (`FANOUT_TOKEN_FORBIDDEN`/`TENANT_HEADER_MISMATCH`/`SOURCE_HEADER_MISMATCH`), `code`, `trace` (chuỗi rỗng khi không có span hợp lệ).
- Ghi trong transaction riêng `@Transactional(Transactional.TxType.REQUIRES_NEW)` (`CrossPluginWriteService.auditRequestDenied`) để không bị rollback khi endpoint throw 403.
- Identity audit: JWT hợp lệ → tenant/plugin thật từ claim; fanout-only không có identity → `tenant_id = null`, `plugin_key = unauthenticated`; không dùng header giả.

### 6.3 File đã sửa (main)

- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/InternalCrossPluginWriteResource.java` — bỏ nhánh fanout/header identity, chỉ parse service JWT; thêm kiểm tra mismatch header → 403 + audit DENY; `applied`/`failed` dùng chung `authenticate`.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/CrossPluginWriteCode.java` — thêm `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`, `CROSS_PLUGIN_WRITE_SOURCE_MISMATCH` (dùng lại `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`).
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/CrossPluginWriteService.java` — thêm `STEP_REQUEST_DENIED`, hằng audit, `auditRequestDenied()` REQUIRES_NEW; `currentTraceId()` chỉ nhận span hợp lệ.

### 6.4 File đã sửa (test)

- `src/backend/src/test/java/com/vn9melody/openerp/modules/eventhub/crossplugin/CrossPluginWriteInternalResourceTest.java` — chuyển toàn bộ ca cũ sang service JWT; thêm ca âm tenant/source spoof, fanout token (không JWT và có JWT), fanout trên `applied`/`failed`; assert audit DENY và không có outbox event cho tenant giả. Giữ ca idempotent, settlement applied/failed, non-target 403, cross-tenant 404.

### 6.5 Kiểm chứng (PostgreSQL/Redis/Kafka thật, log thật)

Môi trường: Windows 10, JDK 21.0.12.1 (Temurin), Maven 3.9.12; PostgreSQL 16.16 `openerp_test` (`localhost:5432`), Redis 7.2 (`localhost:6379`), Kafka 7.6.0 (`localhost:9092`). Không H2/mock DB.

| Lệnh | Kết quả | Log |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS**, exit 0 | — |
| `mvn -f src/backend/pom.xml -DskipTests -q test-compile` | **PASS**, exit 0 | — |
| `mvn -f pom.xml -Dtest='CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest' test` (bản copy cách ly của `src/backend`, cùng source/config) | **PASS 30/30**, 0 failure/error, exit 0 (`InternalResource` 14, `Outbox` 7, `Consumer` 9) | `logs/sprint21-dev/bug326-tests-2026-12-09.log` |
| `mvn -f pom.xml -Dtest='CrossPluginWriteKafkaTest,CrossPluginWriteOutboxDisabledTest' test` (cùng bản copy cách ly) | **PASS 2/2**, 0 failure/error, exit 0 (Kafka thật 1/1, OutboxDisabled 1/1) | `logs/sprint21-dev/bug326-kafka-test-2026-12-09.log` |

**Ghi chú môi trường:** working tree chính bị session khác build song song vào `src/backend/target` (lỗi classloader `PathTreeClassPathElement ... expected to provide ... but failed`, `NoClassDefFoundError`, gRPC port 9001 bị giữ bởi JVM cũ), nên evidence cuối chạy trên bản copy cách ly `src/backend` (cùng source/config, cùng PostgreSQL/Redis/Kafka thật) — cùng cách xử lý đã ghi ở TASK-610 0.2. Trước đó, bản 30/30 trên working tree chính cũng đã PASS ngày 2026-12-08 (`logs/sprint21-dev/bug326-tests-2026-12-08.log`, cùng main code, trước khi thêm một assertion envelope `params` vào test); không có thay đổi main code nào sau lần PASS đó.

Ca âm bắt buộc đã có trong log PASS:

- JWT tenant A/plugin `form` + `X-Tenant-Id` tenant B → 403 `_TENANT_MISMATCH`, audit `REQUEST_DENIED` dùng tenant A/plugin form, không outbox row (tổng 0 và tenant B 0).
- JWT plugin `form` + `X-Plugin-Key` plugin khác (`employee`) → 403 `_SOURCE_MISMATCH`, audit dùng identity JWT, không outbox row.
- Fanout token không JWT → 403 `_FANOUT_FORBIDDEN`, audit `tenant_id = null`/`plugin_key = unauthenticated`, không outbox row.
- Fanout token kèm JWT hợp lệ → 403 `_FANOUT_FORBIDDEN`, audit dùng tenant/plugin thật từ JWT.
- `applied`/`failed` với fanout token → 403, không acknowledgement.
- Giữ nguyên: idempotent enqueue/duplicate, settlement applied/failed, non-target 403 `_NOT_TARGET`, cross-tenant/unknown 404 `_EVENT_NOT_FOUND`.

### 6.6 Residual / rủi ro / blocker

- **Lệch thứ tự 401/403 giữa work order và ADR/DES (OBS-06, không chặn Resolved):** HANDOFF-S21-015 1.0 và work order yêu cầu "request có `X-Plugin-Fanout-Token` → 403"; ADR-S21-003 1.0 §2.2.4 và DES-API-S21-001 1.0 §3.1 ghi "fanout token **không kèm JWT hợp lệ** → 401, **kèm JWT hợp lệ** → 403". Code hiện thực hiện đúng work order (mọi request có fanout token khác rỗng → 403) và test âm khẳng định 403; QA retest xác nhận 403. Đề nghị PM/Architect chốt một thứ tự và cập nhật đồng bộ ADR/DES hoặc work order.
- DES-API 1.0 đề xuất thêm các mã 401 `CROSS_PLUGIN_WRITE_SERVICE_TOKEN_REQUIRED`/`_INVALID`/`_TENANT_REQUIRED`; hotfix này giữ mã 401 hiện hữu (`UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`_SOURCE_REQUIRED`) vì work order chỉ yêu cầu thêm mã 403. QA retest xác nhận thực tế đúng như vậy. **HANDOFF-S21-017 (contract alignment) chưa thấy trong working tree** — OBS-05; DES đang Draft/NOT READY, cần work order bổ sung nếu PM muốn đổi mã 401.
- Các internal endpoint khác (`InternalEntityWriteProxyResource`, `InternalWorkflowProxyResource`, `InternalPluginEventResource`, `InternalTenantAdminsResource`) vẫn nhận fanout token — debt bảo mật đã biết, ngoài scope BUG-326.
- **QA retest đã chạy ngày 2026-12-09** — 30/30 core + 2/2 Kafka/OutboxDisabled PASS (sau khi làm sạch topic); không còn blocker QA cho BUG-326. Lần chạy Kafka đầu fail do backlog topic cũ (OBS-07), không phải lỗi sản phẩm.
- Không commit/push.

### 6.7 QA retest độc lập (2026-12-09, `HANDOFF-S21-018`)

| Hạng mục | Kết quả | Evidence |
| :--- | :--- | :--- |
| Core: `CrossPluginWriteInternalResourceTest` (14), `CrossPluginWriteOutboxTest` (7), `CrossPluginWriteConsumerTest` (9) | **30/30 PASS**, 0 failure/error/skip, exit 0; PostgreSQL 16.16 + Redis 7.2 thật, không H2/mock; QA chạy trên working tree chính (Developer chạy bản copy cách ly — cả hai PASS) | `08_testing/evidence/logs/19-bug326-retest.log` |
| Kafka thật + OutboxDisabled | Lần đầu **1/2 fail** do backlog topic `openerp.events` (OBS-07); sau khi xóa/tạo lại topic: **2/2 PASS**, exit 0 | `20-bug326-kafka-retest.log` (fail), `21-bug326-kafka-retest-clean.log` (PASS) |
| JWT tenant A/plugin form + `X-Tenant-Id` tenant B | 403 `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`; audit `REQUEST_DENIED`/`FAILED`/`decision=DENY` dùng tenant A/plugin form; không outbox tổng và tenant B | `tenantHeaderSpoofRejected` PASS |
| JWT plugin form + `X-Plugin-Key` plugin khác | 403 `CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`; audit identity JWT; không outbox | `sourceHeaderSpoofRejected` PASS |
| Fanout token không JWT | 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`; audit `tenant_id=null`/`plugin_key=unauthenticated`; không outbox | `fanoutTokenRejected` PASS |
| Fanout token kèm JWT hợp lệ | 403 `_FANOUT_FORBIDDEN`; audit tenant A/plugin form; không outbox | `fanoutTokenRejectedWithServiceJwt` PASS |
| `applied`/`failed` + fanout token | 403, không acknowledgement | `settlementRejectsFanoutToken` PASS |
| Thiếu token / token sai / thiếu claim | 401 envelope chuẩn | `missingTokenRejected` 401 `UNAUTHORIZED` PASS; token sai và thiếu claim tenant/plugin **Not Run runtime** — code review thấy `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`_SOURCE_REQUIRED` (OBS-05) |
| Success response/idempotent/body tenant | 200 `CROSS_PLUGIN_WRITE_ACCEPTED`; body `tenant_id` bị bỏ qua; duplicate `created=false`; không đổi 4 khuôn mẫu | `serviceTokenEnqueuesOnce` PASS |

**Kết luận QA:** lỗ hổng BUG-326 đã đóng; **Resolved** ngày 2026-12-09. QA **không sign-off Sprint 21** vì còn 7 AC Blocked và TASK-611/621 runtime; OBS-05/06 cần PM/Architect đối soát.

## 7. Trạng thái QA

- Bug **Resolved**, severity **High** (lịch sử); QA retest PASS ngày 2026-12-09 (30/30 core + 2/2 Kafka/OutboxDisabled; `TR-S21-001` 1.3). Không còn bug Critical/High mở.
- QA vẫn **không sign-off Sprint 21**: AC-S21-04/06/09/11/12/13/14 Blocked và TASK-611/621 runtime chưa đủ (TASK-609/612 In Review nhưng runtime Blocked); OBS-05/06/07 theo dõi.
- Liên kết: `docs/sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md` 1.3.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | QA tạo bug High từ kiểm chứng TASK-610/AC-S21-02/12; mô tả đường fanout token + header spoof, đề xuất service JWT/per-plugin token | `TR-S21-001` 1.2; source `InternalCrossPluginWriteResource`/`InternalCallAuthService`/`PluginLifecycleService`; test `CrossPluginWriteInternalResourceTest` |
| 0.2 | 2026-12-08 | PM chốt **phương án 1** (service JWT/mTLS cho plugin → Core; bỏ fanout/header identity; 403 + audit DENY); chuyển **Fix In Progress**, giao Architect/Developer HANDOFF-S21-015; TASK-621 mở sau auth | Quyết định điều phối viên 2026-12-08; HANDOFF-S21-015 1.0; TR-S21-001 1.2 |
| 0.3 | 2026-12-09 | Developer triển khai phương án 1: endpoint chỉ nhận `PLUGIN_SERVICE` JWT; fanout token → 403 `_FANOUT_FORBIDDEN`; header lệch claim → 403 `_TENANT_MISMATCH`/`_SOURCE_MISMATCH` + audit DENY REQUIRES_NEW (`REQUEST_DENIED`/`FAILED`, `decision=DENY`, không dùng header làm identity); test âm + regression **32/32 PASS** trên PostgreSQL/Redis/Kafka thật (30/30 bắt buộc + 2/2 Kafka/disabled), exit 0; chuyển **Fixed — In Review (chờ QA retest)**, không Resolved | HANDOFF-S21-015 1.0; ADR-S21-003 1.0 §2.2.4; DES-API 1.0 §3.1; log `logs/sprint21-dev/bug326-tests-2026-12-09.log`, `logs/sprint21-dev/bug326-kafka-test-2026-12-09.log` |
| 0.4 | 2026-12-09 | **QA retest độc lập PASS — Resolved:** 30/30 core + 2/2 Kafka/OutboxDisabled (sau khi làm sạch topic) trên PostgreSQL/Redis/Kafka thật; xác nhận 403 + audit DENY + không outbox cho tenant/source/fanout spoof; 401 thực tế `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`_SOURCE_REQUIRED` (OBS-05), thứ tự fanout lệch ADR/DES (OBS-06), Kafka first-run do backlog topic (OBS-07); không sign-off Sprint vì AC Blocked | `HANDOFF-S21-018` 1.0; `TR-S21-001` 1.3; logs `08_testing/evidence/logs/19-bug326-retest.log`, `21-bug326-kafka-retest-clean.log` |
