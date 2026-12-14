# TASK-609 — Bỏ gRPC/Internal Write Proxy

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-609 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** (W5-A runtime 2026-12-14: retirement switch **PASS** — proxy `410 ENTITY_WRITE_PROXY_RETIRED`, gRPC `PLUGIN_DATA_PROTOCOL_RETIRED`, rollback `false` phục hồi; mode API 9/9 + DIRECT read 9/9 pool thật; **chưa xóa code** vì form vẫn giữ `PROXY` rollback và còn T21-11/T21-08/T21-15) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A); [HANDOFF-S21-012](00_HANDOFF-S21-012_developer_rollout_protocol.md) 1.0 Package R3; [HANDOFF-S21-016](00_HANDOFF-S21-016_task611_mode_rollout.md) 1.2; [HANDOFF-S21-028](../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0 |
| depends_on / blocks / parent | TASK-599, TASK-600, TASK-611, TASK-621, TASK-623, TASK-625, TASK-626, TASK-627 / TASK-612, TASK-618 / FEAT-74 |
| Write scope / baseline | `PluginDataGrpcService.java`, `InternalEntityWriteProxyResource.java`, `.../plugin/gateway/**` (retirement helper), `application.properties`, test `.../plugin/data/**`, `.../eventhub/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.8; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Sau khi 9 plugin DIRECT ổn định, bỏ route gRPC/Proxy hoặc feature flag tắt mặc định; giữ Kafka cho event/outbox; cập nhật consumer.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-13 | Inventory consumer gRPC/Proxy; retirement gate an toàn (mặc định tắt, rollback được); DIRECT nhận `PLUGIN_DATA_PROTOCOL_RETIRED`/410 `ENTITY_WRITE_PROXY_RETIRED`; Kafka/outbox giữ; runtime 9 plugin | CONF 1.3; ADR-003 1.2 / DES-ARCH 0.12 / DES-API 1.4 | Inventory + gate PASS; W5-A runtime **retirement switch PASS** (410 + gRPC retired + rollback); mode 9/9 + DIRECT 9/9 pool thật; code/route vẫn giữ để rollback; T21-11/T21-08/T21-15 chưa đóng — **AC chưa đóng hoàn toàn** |

## 3. Các thao tác

- [x] Inventory consumer gRPC/Proxy: 9 plugin dùng SDK `PluginDataClient` → `PluginDataAccessRouter` → `GatewayPluginDataAccess` → `PluginDataGatewayTransport` (gRPC); Core `PluginDataGatewayClient` là proxy tương thích tới gateway độc lập; form `EntityWriteProxyClient` (gọi từ `FormResponseService.submit`) là consumer còn lại của Internal Write Proxy. Không có consumer gRPC/Proxy nào khác trong backend/plugin source.
- [x] Retirement gate: thêm `openerp.plugin.data.protocol-retired` và `openerp.plugin.data.entity-write-proxy-retired` (mặc định false); gRPC trả `PLUGIN_DATA_PROTOCOL_RETIRED` (trailer `x-error-code`, `FAILED_PRECONDITION`); Proxy trả HTTP 410 `ENTITY_WRITE_PROXY_RETIRED` đúng khuôn mẫu lỗi 4 thành phần. Khi `openerp.plugin.db.direct-enabled=true`, plugin có `tenant_plugins.data_access_mode=DIRECT` bị chặn trên cả 2 route; khi kill switch false, legacy route vẫn dùng được để rollback khẩn cấp.
- [ ] Form chuyển write mapping sang Kafka `form.entity.write.requested` và target consumer: **Blocked ngoài write scope R3** — form plugin vẫn gọi `EntityWriteProxyClient`; R2 mới có consumer/outbox backend.
- [ ] Xóa code gRPC/Proxy/SDK cũ sau P4: **Blocked** — chưa có evidence runtime 9 plugin DIRECT/shadow; giữ code + gateway để rollback.
- [ ] Regression 9 plugin runtime + event/outbox: compile/package và test backend đã chạy; runtime 9 plugin **Blocked — environment prerequisite** (control plane/credential/runtime chưa sẵn sàng; mode API đã có từ HANDOFF-S21-016).
- [x] Mode API `POST .../data-access-mode` đã triển khai và test PASS (5/5, gồm DIRECT bật retirement và rollback GATEWAY mở lại legacy); retirement gate không cần sửa thêm vì đọc `tenant_plugins.data_access_mode` hiện hành.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts` (Sprint 21 UI N/A).
- [x] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI (không có UI mới).
- [ ] Reviewer/QA xác nhận; runtime 9 plugin chưa chạy.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** (exit 0) | Chạy trên working tree thật 2026-12-08 23:16, PostgreSQL/Redis local; 803 class trong `target/classes` |
| `mvn -f src/backend/pom.xml -DskipTests test-compile` | **PASS** (exit 0) | Clean compile 2026-12-08 22:38–22:41 |
| `mvn -f .tmp-r3/backend/pom.xml -Dtest=PluginDataProtocolRetirementTest,PluginDataProtocolRetiredSwitchTest,OnpremInProcessRegressionTest,PluginDataGatewayTest test` | **PASS** 27 test, 0 fail (18 gateway + 3 global switch + 3 DIRECT + 3 in-process) | Bản copy source y hệt working tree (do agent khác build đồng thời trên `src/backend/target`); PG16.16 thật, không H2/mock |
| `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** (exit 0, 9/9 plugin `target/quarkus-app`; jar cập nhật 22:59–23:08) | Phiên 2026-12-08 23:08, cùng working tree R1/R2/R3 |
| Runtime `DIRECT`/`SHADOW_READ` 9 plugin với control plane | **Blocked** | Chưa có credential/binding `APPLIED`, chưa có endpoint `data-access-mode`, backend on-prem DB chưa chạy V11; không tuyên bố PASS |

## 5. Bàn giao và lịch sử

**Files đã sửa (R3):**
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/gateway/PluginDataProtocolRetirement.java` (mới): quyết định retirement dùng chung; đọc `tenant_plugins.data_access_mode`; fail-open khi ledger lỗi, fail-closed khi cờ toàn cục bật.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java`: resolve identity trước gateway, chặn `PLUGIN_DATA_PROTOCOL_RETIRED` cho `execute`/`executeBatch`.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/InternalEntityWriteProxyResource.java`: giữ tenant/plugin từ token, trả 410 `ENTITY_WRITE_PROXY_RETIRED`.
- `src/backend/src/main/resources/application.properties`: thêm 3 cờ `protocol-retired=false`, `entity-write-proxy-retired=false`, `direct-enabled=${OPENERP_PLUGIN_DB_DIRECT_ENABLED:false}`.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginDataProtocolRetirementTest.java` (mới): DIRECT bị chặn; GATEWAY không bị chặn nhầm.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginDataProtocolRetiredSwitchTest.java` (mới): cờ toàn cục chặn gRPC execute/batch và Proxy 410.

**Tiêu chí bật cờ (không được bật sớm):**
1. Đủ 9 plugin DIRECT/SHADOW_READ có evidence QA theo SOL §8, không Critical/High.
2. Form đã ghi mapping qua Kafka/outbox (`form.entity.write.requested` → target consumer) và không còn gọi `EntityWriteProxyClient`.
3. Backup proof/restore drill + DBA settings `APPLIED` cho role direct đã pass; credential direct cấp/thu hồi được.
4. Chỉ bật `protocol-retired=true`/`entity-write-proxy-retired=true` sau khi `openerp.plugin.db.direct-enabled=true` và plugin DIRECT đã canary; chạy ở staging trước, rollback bằng cách đặt false (code/gateway vẫn giữ).

**Rủi ro/blocker:**
1. **Runtime 9 plugin Blocked — environment prerequisite:** mode API đã có (HANDOFF-S21-016; 5/5 test PASS) nhưng môi trường chạy on-prem backend/DB V10.3.4 không có V11 control plane (endpoint mode HTTP 404), dev DB V11.0.2 không có backend phục vụ và 0 binding/credential `ACTIVE`/`APPLIED`; không thể chứng minh V-S21-30/31 end-to-end. QA không dùng kết quả unit/targeted thay cho runtime. Evidence: `08_testing/evidence/logs/S21-016_rollout_env_prereq.log`.
2. **Form consumer chưa chuyển Kafka:** `FormResponseService` vẫn gọi `EntityWriteProxyClient`; nếu bật proxy retirement sẽ làm hỏng form mapping. Cần PM mở follow-up/Architect chốt việc chuyển form producer (ngoài R3 write scope).
3. **Code chưa xóa:** cố ý giữ gRPC/Proxy/SDK để rollback; chỉ xóa sau P4 + QA.
4. **Mã lỗi cục bộ:** `PLUGIN_DATA_PROTOCOL_RETIRED`/`ENTITY_WRITE_PROXY_RETIRED` đang là hằng trong helper (không sửa `PluginErrorCode` ngoài write scope); đề xuất PM/Architect hợp nhất vào `PluginErrorCode` khi mở scope.
5. **Chi phí lookup:** mỗi call legacy khi `direct-enabled=true` đọc `tenant_plugins` một lần; có thể cache ngắn nếu QA đo latency cao.

**Bước tiếp cho QA:** khi control plane sẵn sàng, chạy V-S21-30/31 với `direct-enabled=true` + plugin DIRECT; xác nhận trailer/410 và audit; sau đó mới xét bật cờ toàn cục. Không đánh Done/QA Pass tại item này.

## 5.1 W5-A runtime verification — retirement switch (2026-12-14)

| Kiểm tra / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Core `openerp.plugin.data.entity-write-proxy-retired=true` → `POST /api/v1/internal/entity-write/employee` | **410 `ENTITY_WRITE_PROXY_RETIRED`** đúng khuôn mẫu lỗi 4 thành phần (`success=false`, `errors=[]`, `timestamp`) | `08_testing/evidence/logs/S21-034_05_w5a_retirement_switch.log` |
| Core `openerp.plugin.data.protocol-retired=true` → gRPC gateway call từ employee GATEWAY | **`FAILED_PRECONDITION` `PLUGIN_DATA_PROTOCOL_RETIRED`**; HTTP 500 cùng mã | `S21-034_05_w5a_retirement_switch.log` (`PluginDataGrpcService`, `PluginDataGatewayTransport`) |
| Rollback `entity-write-proxy-retired=false` | Route proxy hoạt động lại: **400 `ENTITY_TARGET_NOT_TENANT_SCOPED`** (không còn 410) | `S21-034_05_w5a_retirement_switch.log` |
| Rollback `protocol-retired=false` | Employee GATEWAY read **200 `EMPLOYEE_LIST_SUCCESS`** | `S21-034_05_w5a_retirement_switch.log` |
| Mặc định production | Giữ `false`; không bật trong cấu hình | `src/backend/src/main/resources/application.properties` |
| Runtime | Core isolated `openerp_s21v11r2`, HTTP 18188, gRPC 19190; không restart infra nền; không commit | `S21-034_01b_core_boot.log`, `S21-034_05_w5a_retirement_switch.log` |

Không tuyên bố xóa code/route: code + gateway vẫn giữ để rollback; form producer vẫn có nhánh `PROXY` (TASK-621) và W4-B `T21-11` còn fail.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer R3: inventory consumer; retirement gate mặc định tắt + DIRECT bị chặn; targeted test PASS; form migration/runtime 9 plugin Blocked; chuyển In Review | HANDOFF-S21-012 1.0; ADR-003 0.9; DES 0.8 |
| 0.3 | 2026-12-09 | Developer R4 (HANDOFF-S21-016): mode API + audit `MODE_CHANGE` đã có; test mode 5/5 PASS xác nhận DIRECT bật retirement và rollback GATEWAY mở lại legacy; không sửa retirement code; runtime 9 plugin vẫn **Blocked — environment prerequisite**; form consumer vẫn chưa chuyển Kafka | HANDOFF-S21-016 1.2; ADR-003 1.1; DES-API 1.2 §8 |
| 0.4 | 2026-12-09 | PM cập nhật local V11 drill (HANDOFF-S21-021): 8/9 plugin đủ GATEWAY→SHADOW_READ→DIRECT→GATEWAY + rollback; catalog 404 BUG-327; DIRECT read 9 plugin fallback `PLUGIN_DATA_PROTOCOL_RETIRED` do TASK-625; form vẫn dùng `EntityWriteProxyClient`, chưa chuyển Kafka — giữ In Review/Blocked | HANDOFF-S21-021; `S21-021_06/07`; BUG-327; TASK-625 |
| 0.5 | 2026-12-14 | Developer W5-A (HANDOFF-S21-034): runtime retirement switch PASS — proxy `410 ENTITY_WRITE_PROXY_RETIRED`, gRPC `PLUGIN_DATA_PROTOCOL_RETIRED`, rollback `false` phục hồi (proxy 400, gateway 200); mode API 9/9 + DIRECT read 9/9 pool thật; giữ code/route để rollback, form vẫn có `PROXY`; giữ **In Review**, không Done/QA Pass | HANDOFF-S21-034 1.0; `S21-034_05_w5a_retirement_switch.log`; `S21-034_02`, `S21-034_03` |
