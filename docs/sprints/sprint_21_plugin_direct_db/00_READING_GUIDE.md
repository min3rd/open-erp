# Sprint 21 Reading Guide — Plugin truy cập CSDL trực tiếp thay giao thức trung gian

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | READ-S21-001 / Reading guide / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | **Scope Approved Q1–Q12; Architect đang xử lý 05–06; Q13–Q14 Pending** / 0.3 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` / Chưa review độc lập |
| Đầu vào | Yêu cầu trực tiếp của người dùng phiên chính ngày 2026-12-08 (nguyên văn tại [RAW-S21-001](./01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md)); baseline `develop` commit `8281238e`, working tree còn thay đổi Sprint 20 chưa commit |
| Đọc trước / đọc tiếp | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../.agents/rules/documentation_standards.md) / [RAW-S21-001](./01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) → [ANL-S21-001](./02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) → [CONF-S21-001](./04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) |

## 1. Mục tiêu Sprint 21

Người dùng yêu cầu **thay đổi cách plugin xử lý dữ liệu với CSDL**: thay vì plugin gọi qua giao thức trung gian (gRPC `PluginDataServiceGrpc`, Gateway, Kafka, Core Internal Proxy) hoặc giao tiếp với plugin khác để lấy dữ liệu, **plugin được cấp thông tin kết nối CSDL và tự kết nối, xử lý trực tiếp với CSDL**.

Đây là thay đổi **ranh giới kiến trúc nền tảng**, không phải sửa lỗi hay tính năng nghiệp vụ. Sprint 21 phải trả lời được, trước khi code:

1. Plugin được truy cập **dữ liệu nào** (chỉ dữ liệu do chính plugin sở hữu, hay cả bảng của plugin khác/bảng Core).
2. **Mô hình CSDL và đơn vị cô lập** (Shared DB + RLS, Schema-per-Tenant/Plugin, Database-per-Tenant, Database-per-Tenant-Plugin).
3. **Cách cấp connection info** cho plugin đang chạy đa tenant (một runtime/version phục vụ nhiều tenant) mà không phá cô lập `tenant_id`.
4. **Quyền sở hữu migration/schema** và vòng đời credential khi cài/bật/tắt/nâng cấp/gỡ plugin.
5. **Số phận của các kênh hiện hữu** (`PluginDataServiceGrpc`, Kafka, Core Internal Write Proxy) và đường tương thích cho 9 plugin đang chạy.
6. **Kiểm soát bảo mật**: plugin độc hại/lỗi không đọc chéo tenant, không rò credential, không phá dữ liệu; audit và giới hạn tài nguyên.

## 2. Phân loại và lý do mở Sprint 21

| Hạng mục | Kết luận |
| :--- | :--- |
| Loại yêu cầu | **Architecture refactor / ADR cấp nền tảng** + cập nhật rule, docs, SDK/plugin runtime; có thể phát sinh migration dữ liệu lớn. |
| Có phải bug? | Không. Hệ thống đang chạy đúng thiết kế hiện hành (plugin không giữ credential, Core sở hữu schema/migration). |
| Vì sao không dùng lại Sprint 19? | Sprint 19 đã close-out kỹ thuật, QA PASS 32/32 AC, chỉ còn nghiệm thu khách hàng; các quyết định RLS/GUC, datasource routing, gateway là **baseline hiện hành cần thay đổi**, không phải item mở. |
| Vì sao không dùng lại Sprint 20? | Sprint 20 đang **QA FAIL 1.0**, còn 2 Critical + 6 High mở, scope là gói on-premise một lệnh. Trộn thay đổi ranh giới dữ liệu vào Sprint 20 sẽ làm sai scope, không truy vết được AC và cản retest. |
| Sprint đích | **Sprint 21 — `sprint_21_plugin_direct_db`**, mở mới theo đúng 00–09. |
| Gate bắt buộc | `CONF` (scope/AC do người dùng quyết) → `DES` (DB/API/runtime/security) → mới được code. **Cấm nhảy cóc** theo AGENTS.md điều cấm #1. |

## 3. Hiện trạng kỹ thuật đã kiểm tra (baseline `8281238e` + working tree)

Các kết luận dưới đây là **đọc source/docs thật**, không suy diễn từ tên thư mục.

| Khu vực | Hiện trạng | Bằng chứng |
| :--- | :--- | :--- |
| Manifest dữ liệu plugin | `plugin.json` schema 2.0 khai báo `entities`, `queries` (READ/WRITE có descriptor), `migrations`, `relations`, `storage_scope: TENANT`; plugin không khai báo datasource. | [plugins/attendance/plugin.json](../../../plugins/attendance/plugin.json); [plugins/employee/plugin.json](../../../plugins/employee/plugin.json) |
| Cấp schema/role | Core tạo schema `tenant_<id8>_<plugin>` và role `<schema>_app` theo từng `(tenant, plugin)`; role bị `REVOKE ALL ON SCHEMA public`, cấp quyền trên schema riêng. | [TenantDatasourceService.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java) |
| Migration | Core chạy migration từ manifest/bundle, ghi `plugin_schema_history`, kiểm checksum; comment source ghi rõ "Plugin containers no longer run Flyway or hold database credentials". | [PluginMigrationExecutor.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java); [PluginSchemaBootstrap.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginSchemaBootstrap.java) |
| Truy cập dữ liệu | Plugin SDK gọi `PluginDataClient` → gRPC `PluginDataService`/Gateway → Core `PluginDataExecutor`; Core kiểm tra identity, tenant ledger, query descriptor, schema đích. | [plugin_data.proto](../../../src/plugin-gateway/src/main/proto/plugin_data.proto); [PluginDataGrpcService.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java); [PluginDataExecutor.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java) |
| Chặn ghi chéo plugin | `PluginDataExecutor` chặn `WRITE` khi `targetPlugin != identity.pluginKey()`; chỉ cho `READ` chéo plugin. | `PluginDataExecutor.execute`, nhánh `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED` |
| Ghi liên plugin có kiểm soát | Core Internal Write Proxy `/api/v1/internal/entity-write/...` trung chuyển quyền/tenant. | [InternalEntityWriteProxyResource.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/InternalEntityWriteProxyResource.java) |
| Phụ thuộc đọc chéo plugin | Có ít nhất 3 luồng đọc chéo đang dùng query ID prefix plugin khác: `attendance → employee.assignment.list`; `document-template → employee.get/assignment.list`, `form.file.get/response`; `form → catalog.items.by.type/types.by.code/types.visible`. Query ID prefix được `PluginDataExecutor.resolve` dùng để chọn schema plugin đích (chỉ READ). | `grep` trên `plugins/*/src/main/java`; [PluginDataExecutor.resolve](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java) |
| Sự kiện bất đồng bộ | Transactional Outbox + Kafka + cache invalidation; plugin không đọc DB trực tiếp qua Kafka. | Sprint 19 `FEAT-58`, `TASK-563…565`; [TR-S19-001 1.7](../sprint_19_platform_hardening/08_testing/02_TR-S19-001_platform_hardening_qa.md) |
| Cô lập tenant | RLS + `TenantBaseEntity` + session GUC `app.current_tenant_id`; filter fail-closed khi thiếu tenant; Database-per-Tenant opt-in `dedicated-jpa`. | [ADR-S19-001](../sprint_19_platform_hardening/05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md); [ADR-S19-005](../sprint_19_platform_hardening/05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md) |
| RLS trên schema plugin | Phần lớn migration plugin **không** bật `ENABLE ROW LEVEL SECURITY` (chỉ `document-template` có policy); cô lập hiện dựa vào schema `tenant_<id8>_<plugin>` + quyền role + `search_path` + tenant predicate do Core sinh. | `grep` trên `plugins/*/migrations`; [PluginDataExecutor.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java) |
| Runtime plugin | Một container/plugin/version phục vụ nhiều tenant; `SINGLE_COMPANY` (Sprint 20) nạp in-process cùng Core. | [ADR-S20-002](../sprint_20_one_click_onpremise/05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) |
| SDK/plugin chưa có DB client | `plugin-sdk` không khai báo Agroal/JDBC/PostgreSQL driver; plugin không có `quarkus.datasource.*`; toàn bộ dữ liệu đi qua `PluginDataClient` gRPC. Direct DB sẽ cần bổ sung dependency, pool, transaction, config cho SDK/plugin. | [plugins/sdk/pom.xml](../../../plugins/sdk/pom.xml); [plugins/attendance/src/main/resources/application.properties](../../../plugins/attendance/src/main/resources/application.properties) |
| Entity Registry | Entity plugin đăng ký qua manifest (`PluginEntityRegistrar`) + Jandex `@RegisterEntity`; registry dùng cho tham chiếu/metadata, không phải lớp cách ly dữ liệu. | [PluginEntityRegistrar.java](../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginEntityRegistrar.java); [EntityRegistryService.java](../../../src/backend/src/main/java/com/vn9melody/openerp/core/registry/EntityRegistryService.java) |

### 3.1. Luồng dữ liệu hiện hành (rút gọn)

```mermaid
flowchart LR
    UI["Plugin UI"] --> P["Plugin backend<br/>(không có DB credential)"]
    P -->|"PluginDataClient"| G["PluginDataServiceGrpc / Gateway"]
    G --> E["Core PluginDataExecutor"]
    E -->|"identity + tenant ledger + query descriptor"| Q["PostgreSQL<br/>schema tenant_&lt;id8&gt;_&lt;plugin&gt;"]
    P -->|"sự kiện"| K["Outbox → Kafka"]
    P -->|"ghi chéo có kiểm soát"| W["Core Internal Write Proxy"]
```

Yêu cầu mới sẽ thay đổi ít nhất mũi tên `P → G → E → Q` thành `P → Q` (plugin tự kết nối). Việc có bỏ hoàn toàn `G/K/W` hay chỉ bỏ cho dữ liệu đồng bộ là câu hỏi chưa chốt.

## 4. Xung đột với quy định hiện hành — phải xử lý bằng ADR, không tự sửa rule

| Nguồn | Nội dung đang ràng buộc | Ảnh hưởng bởi yêu cầu |
| :--- | :--- | :--- |
| [AGENTS.md](../../../AGENTS.md) điều cấm #24 | "Frontend/Backend Plugin gọi thẳng REST API Plugin khác (phải qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy)". | Yêu cầu bỏ giao thức trung gian để tự kết nối DB **đụng trực tiếp** điều cấm này. |
| [agent_architect.md](../../../.agents/rules/agent_architect.md) mục 2.7 | Plugin "tuyệt đối không được truy cập trực tiếp bảng CSDL" và chỉ được giao tiếp qua 3 kênh chuẩn hóa (gRPC READ, Internal Write Proxy, Kafka). | Trái trực tiếp; nếu được duyệt phải viết ADR thay thế/sửa đổi rule này. |
| [AGENTS.md](../../../AGENTS.md) — Multi-tenant SaaS | Mọi query/mutation/cache/message phải có tenant context đã xác thực; không tin tenant ID client gửi. | Nếu plugin tự kết nối, cô lập phải do DB (role/RLS/schema) bảo đảm; không được nới lỏng. |
| [AGENTS.md](../../../AGENTS.md) — Entity Registry & migration | Entity plugin phải đăng ký registry; cài/nâng cấp/gỡ plugin phải qua migration/backup an toàn. | Cần xác định ai sở hữu schema/migration sau khi plugin tự kết nối. |
| [AGENTS.md](../../../AGENTS.md) điều cấm #3 | Không truy vấn dữ liệu tenant thiếu `tenant_id` đã xác thực. | Thiết kế mới phải chứng minh fail-closed, kể cả khi plugin viết SQL/ORM tự do. |

**Quyết định của PM trong lượt này:** giữ nguyên AGENTS.md và rules cho đến khi có `CONF` + ADR được duyệt. Architect được giao **đề xuất ADR thay thế/sửa đổi**, PM không tự sửa rule và không tự ký duyệt.

## 5. Phạm vi dự kiến (BA chốt tại CONF, chưa được duyệt)

### 5.1. Trong phạm vi dự kiến

| Nhóm | Nội dung |
| :--- | :--- |
| G1. Mô hình kết nối | Plugin nhận connection info (host/port/database/schema/role/secret) và tự mở kết nối/pool tới PostgreSQL; xác định mức cấp (plugin, tenant, tenant+plugin). |
| G2. Cô lập & bảo mật | Role least-privilege, RLS/schema/database isolation, fail-closed khi thiếu tenant, chống đọc chéo tenant, quản lý/rotation credential, audit. |
| G3. Schema & migration | Ai tạo schema/role, ai chạy migration, checksum/history, backup/rollback, Entity Registry còn vai trò gì. |
| G4. Giao thức & tương thích | Quyết định bỏ/giữ `PluginDataServiceGrpc`, Kafka, Core Internal Proxy; đường chuyển đổi cho 9 plugin và dữ liệu hiện hữu. |
| G5. Vận hành & kiểm chứng | Pool size/timeout, read-replica, health, log không lộ credential, test cross-tenant, tài liệu developer/deployment, cập nhật rule. |

### 5.2. Ngoài phạm vi dự kiến

- Không thêm nghiệp vụ mới; không thay đổi scope Sprint 17/18/20.
- Không bỏ `tenant_id`/RLS để đổi lấy sự đơn giản; không dùng H2/mock DB.
- Không hardcode credential, không đưa secret thật vào docs/log/ảnh.
- Không hạ cấp bảo mật JWT/AES/TLS/audit.
- Chưa quyết định MongoDB/Redis; mặc định chỉ PostgreSQL cho đến khi người dùng nêu rõ.

## 6. Lộ trình đọc và bản đồ tài liệu

Khách hàng đọc 01–04 và 08–09. Developer đọc CONF, SOL/ADR, DES, item, QA/review.

| Thứ tự | ID | Link file | Nội dung | Owner | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 00 | READ-S21-001 | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Mục tiêu, hiện trạng, xung đột, gate, danh mục ID | PM | Draft 0.2 |
| 01.01 | RAW-S21-001 | [01_RAW-S21-001_plugin_direct_db_access_requirements.md](./01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) | Nguyên văn, diễn giải, ràng buộc, giả định A-S21-01…08, Q1–Q14 | PM ghi nhận; BA chuẩn hóa | Draft 0.2 |
| 01.02 | HANDOFF-S21-001 | [02_HANDOFF-S21-001_sdlc_ba_work_order.md](./01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md) | Work order bước 02–04 cho BA | PM | Used |
| 02.01 | ANL-S21-001 | [01_ANL-S21-001_plugin_direct_db_analysis.md](./02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) | Problem statement, luồng, US/BR, 5 phương án DB + rủi ro tenant, threat model, 16 AC nháp, risk | BA | Draft 0.1 |
| 03.01 | BENCH-S21-001 | [01_BENCH-S21-001_plugin_direct_db_benchmarks.md](./03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) | Đối chuẩn Odoo, Frappe/ERPNext, Tryton, PostgreSQL RLS/role, Azure multitenant, Vault; nguồn + ngày truy cập | BA | Draft 0.1 |
| 04.01 | CONF-S21-001 | [01_CONF-S21-001_sprint_21_scope_and_ac.md](./04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) | Scope/AC-S21-01…16, Q1–Q12 đã chốt, Q13–Q14 Pending | BA + người dùng | **Approved 1.0** (Q1–Q12) |
| 05.00 | HANDOFF-S21-002 | [00_HANDOFF-S21-002_sdlc_architect_work_order.md](./05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md) | Work order bước 05–06, 12 quyết định + 4 ràng buộc | PM | Assigned |
| 05.01 | SOL-S21-001 | `05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md` | Phương án, trade-off, threat model, roadmap chuyển đổi | Architect | **In Progress — assigned** |
| 05.02 | ADR-S21-001 | `05_solutions/02_ADR-S21-001_plugin_db_access_model.md` | Ranh giới Core/Plugin, Core-table access matrix, datasource/credential/runtime routing | Architect | **In Progress — assigned** |
| 05.03 | ADR-S21-002 | `05_solutions/03_ADR-S21-002_credential_migration_ownership.md` | Credential lifecycle + schema/migration ownership | Architect | **In Progress — assigned** |
| 05.04 | ADR-S21-003 | `05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md` | Bỏ gRPC/Proxy, giữ Kafka; sửa AGENTS #24/architect §2.7 | Architect | **In Progress — assigned** |
| 06.01 | DES-ARCH-S21-001 | `06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md` | Luồng runtime, pool/tenant context, dual-mode, failure isolation, rollback | Architect | **In Progress — assigned** |
| 06.02 | DES-DB-S21-001 | `06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md` | Role/schema, RLS, Core-table view/grant, migration, backup, credential | Architect | **In Progress — assigned** |
| 06.03 | DES-API-S21-001 | `06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md` | Contract cấp connection/secret, SDK config, lỗi chuẩn hóa | Architect | **In Progress — assigned** |
| 07 | FEAT/TASK/REFACTOR | `07_items/` | Item riêng theo dependency, sau `CONF` + `DES` | Developer | **Chưa tạo** |
| 08.01 | TP-S21-001 | `08_testing/` | Test plan cross-tenant/security/E2E | QA | Reserved |
| 08.02 | TR-S21-001 | `08_testing/` — một TR canonical duy nhất | Baseline, luồng, ảnh/log, Pass/Fail | QA | Reserved |
| 09.01 | REV-S21-001 | `09_review/` | DoD, backlog, closure | PM | Reserved |

## 7. Gate riêng biệt

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Approved Q1–Q12** | Người dùng | `AskUserQuestion` phiên chính Claude Code 2026-12-08; `CONF-S21-001` 1.0 |
| Design ready | **In Progress — Architect assigned** | PM sau đối soát Architect + reviewer kỹ thuật | `HANDOFF-S21-002` 1.2; SOL/ADR/DES chưa có |
| QA sign-off | **Pending** | QA | Chưa có item/code; Q14 Pending |
| PM đánh giá DoD | **Pending** | PM | Chưa có TR |
| Customer acceptance | **Pending** | Người dùng/khách hàng | Chưa có nghiệm thu |
| Closure | **Pending** | PM sau nghiệm thu | Chưa đóng |

**Q13–Q14 Pending:** backup/health ownership và bằng chứng nghiệm thu chưa được người dùng trả lời; đề xuất mặc định đã ghi trong CONF §4.3 nhưng không approved; chặn bước 07/08.

## 8. Confirmation Checklist

| Hạng mục | Mô tả kiểm tra | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| `RAW-S21-001` | Giữ nguyên văn yêu cầu, tách diễn giải/ràng buộc khỏi lời người dùng, nêu xung đột rule #24 | Completed — Draft 0.2 | BA chuẩn hóa, giữ nguyên mục 1; PM đối soát |
| `ANL-S21-001` | Problem statement, persona, luồng dữ liệu, scope, rule, AC nháp, risk, open questions | Completed — Draft 0.1 | 5 phương án DB, threat model, 16 AC nháp, R-S21-01…12 |
| `BENCH-S21-001` | Có nguồn thật cho mô hình plugin DB access; không bịa nguồn | Completed — Draft 0.1 | 6 nguồn/pattern, URL + ngày truy cập 2026-12-08; nguồn không dùng ghi rõ |
| `CONF-S21-001` | Scope/AC và Q1–Q14 được người dùng trả lời, có nguồn/ngày/phiên bản | **Approved 1.0 cho Q1–Q12; Q13–Q14 Pending** | 16 AC cập nhật theo quyết định; Q13–Q14 chặn bước 07/08 |
| `SOL/ADR` | Chốt mô hình DB, Core-table access, credential, migration, protocol disposition, rule amendment, threat model | **In Progress — assigned** | Architect nhận 12 quyết định + 4 ràng buộc |
| `DES` | Đủ contract DB/API/runtime để code; migration/rollback; tenant/security | **In Progress — assigned** | Chưa bàn giao; Design ready Pending |
| Item files | Mỗi FEAT/TASK/REFACTOR có file riêng, dependency, severity, write scope | Not created | Chỉ tạo sau `CONF` + `DES` |
| QA | Một TR canonical `TR-S21-001`, test cross-tenant/security/E2E, ảnh/log nhúng | Pending | Chưa có code |

## 9. Danh mục ID và reservation

### 9.1. Tài liệu Sprint 21

| ID | File/reservation | Owner | Tình trạng |
| :--- | :--- | :--- | :--- |
| READ-S21-001 | `00_READING_GUIDE.md` | PM | Used |
| RAW-S21-001 | `01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md` | PM ghi nhận, BA chuẩn hóa | Used 0.2 |
| HANDOFF-S21-001 | `01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md` | PM | Used |
| ANL-S21-001 | `02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md` | BA | Used 0.1 |
| BENCH-S21-001 | `03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md` | BA | Used 0.1 |
| CONF-S21-001 | `04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md` | BA + người dùng | Used 1.0 — Approved Q1–Q12; Q13–Q14 Pending |
| HANDOFF-S21-002 | `05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md` | PM | Used 1.2 — Assigned |
| SOL-S21-001 | `05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md` | Architect | In Progress |
| ADR-S21-001…003 | `05_solutions/02…04_ADR-S21-*` | Architect | In Progress |
| DES-ARCH/DB/API/UI-S21-001 | `06_designs/**` | Architect | In Progress |
| TP-S21-001 | `08_testing/` | QA | Reserved |
| TR-S21-001 | `08_testing/` — một TR canonical duy nhất | QA | Reserved |
| REV-S21-001 | `09_review/` | PM | Reserved |

### 9.2. Item toàn dự án — reservation

Mức cao nhất đã dùng trước Sprint 21: `FEAT-70`, `TASK-595`, `BUG-325`, `REFACTOR-6`. Sprint 21 reserve:

| Dải | Workstream dự kiến | Ghi chú |
| :--- | :--- | :--- |
| `FEAT-71`…`FEAT-74` | (1) Plugin DB access runtime/connection contract; (2) Tenant/credential/RLS isolation; (3) Schema/migration ownership; (4) Protocol retirement/compat + rule/docs | **Chưa tạo file**; chỉ tạo sau `CONF` + `DES` |
| `TASK-596`…`TASK-615` | Task con theo từng FEAT, SDK/plugin migration, security hardening, docs | Reserved |
| `REFACTOR-7`…`REFACTOR-9` | Refactor plugin data client/manifest/migration tooling | Reserved |
| `BUG-326`…`BUG-340` | Bug phát sinh trong Sprint 21 | Cấp tăng dần, không tái sử dụng |

Không tái sử dụng ID của Sprint 19/20. Không tạo TR thứ hai; `TR-S21-001` là canonical duy nhất.

## 10. Quyết định Q1–Q12 và câu hỏi còn mở

### 10.1. Quyết định đã chốt (nguồn: người dùng, AskUserQuestion, 2026-12-08)

| Mã | Quyết định | Ràng buộc cho Architect |
| :--- | :--- | :--- |
| Q1 | Đọc cả bảng Core | Chỉ trong tenant đã xác thực, read-only, qua role/view/RLS Core cấp; cấm tenant khác và bảng platform-admin; phải có ma trận bảng/cột/quyền. |
| Q2 | Schema-per-(Tenant, Plugin) | Giữ schema `tenant_<id8>_<plugin>` + role theo cặp. |
| Q3 | Per (tenant, plugin) | Credential riêng từng cặp; routing theo request đã xác thực; không cache toàn cục. |
| Q4 | Core + secret manager | Core cấp động + Vault/secret manager; TTL/rotation/thu hồi; cấm config tĩnh. |
| Q5 | Core sở hữu, plugin cung cấp | Core tạo/drop schema/role/history; plugin migration + checksum; Entity Registry bắt buộc. |
| Q6 | SQL/ORM tự do, cấm DDL | Runtime role không có DDL; DDL chỉ qua migration Core quản. |
| Q7 | Bỏ gRPC/Proxy, giữ Kafka | Direct DB cho dữ liệu plugin; Kafka cho event/outbox/đồng bộ; dual-mode có cờ khi chuyển đổi. |
| Q8 | Event/outbox qua Kafka | Không ghi chéo trực tiếp bảng plugin khác. |
| Q9 | Ghi primary, đọc replica có kiểm soát | Read-after-write đọc primary trong cửa sổ đồng bộ. |
| Q10 | Audit + quota + timeout đầy đủ | Audit DDL/truy vấn nhạy cảm, quota connection/time/row, phát hiện credential leak. |
| Q11 | Từng plugin, dual-mode có cờ | So sánh kết quả, rollback theo plugin. |
| Q12 | SAAS multi-tenant + in-process | Giữ kiến trúc hiện tại; routing credential theo tenant; không thêm hạ tầng per-tenant. |

### 10.2. Câu hỏi còn mở — chặn bước 07/08

| Mã | Câu hỏi | Đề xuất mặc định (chưa approved) | Mức chặn |
| :--- | :--- | :--- | :--- |
| Q13 | Ai sở hữu backup/restore/health của DB plugin? | Core sở hữu backup/restore/health cho mọi schema plugin; plugin cung cấp metadata/migration. | Bước 07/08 |
| Q14 | Bằng chứng nghiệm thu bắt buộc? | QA E2E + screenshot theo chuẩn hiện hành + cross-tenant/credential/SQL safety/failure isolation. | Bước 08 |

Không suy diễn câu trả lời Q13–Q14 từ im lặng; PM phải hỏi lại hoặc ghi quyết định mặc định có nguồn trước QA/DoD.

## 11. Phụ thuộc, ràng buộc và việc không làm

- Sprint 19 là nền tảng RLS/GUC, datasource routing, gateway, outbox/Kafka; Sprint 21 muốn thay đổi các quyết định này phải dẫn chứng và có ADR thay thế, không được làm suy yếu cô lập tenant.
- [create_new_plugin_guide.md](../../08_developer_guides/create_new_plugin_guide.md) hiện mô tả mô hình "zero-DB" (plugin dùng `PluginDataClient`, Core chạy migration trong schema tenant); phải cập nhật đồng bộ sau khi có DES/implementation, không sửa trước khi duyệt.
- Sprint 20 đang mở (QA FAIL); **không sửa file/item của Sprint 20** trong Sprint 21. Nếu Sprint 21 cần thay đổi `SINGLE_COMPANY`, phải ghi dependency và chờ S20 retest hoặc tách item riêng có xác nhận.
- Không code trước `CONF` + `DES`. Không tạo item file trước khi có thiết kế đủ contract.
- **Q13–Q14 Pending** (backup/health ownership, bằng chứng nghiệm thu): không chặn 05–06 nhưng chặn 07/08; đề xuất mặc định trong CONF §4.3 chưa phải quyết định.
- Không sửa AGENTS.md/rules trong lượt này; Architect đề xuất ADR, PM chỉ cập nhật rule sau khi người dùng duyệt.
- Không dùng H2/mock DB; backend test trên PostgreSQL/Redis thật.
- Không commit/push khi chưa có chỉ thị.

## 12. Việc tiếp theo

1. Người dùng đã chốt **Q1–Q12**; `CONF-S21-001` 1.0 **Scope Approved** cho phần này. Q13–Q14 còn Pending, chặn bước 07/08.
2. PM đã giao `sdlc-architect` theo [HANDOFF-S21-002](./05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md) 1.2 với 12 quyết định + 4 ràng buộc cứng.
3. Architect viết `SOL-S21-001` + `ADR-S21-001…003` + DES ARCH/DB/API/UI; `ADR-S21-003` phải có nội dung thay thế/sửa đổi AGENTS #24 và `agent_architect.md` mục 2.7, chưa tự áp dụng.
4. PM kiểm Design ready + reviewer kỹ thuật; sau đó cấp item `FEAT-71…`, giao Developer.
5. Trước bước 07/08, chốt Q13–Q14 hoặc ghi quyết định mặc định có nguồn; QA lập `TP-S21-001` và một `TR-S21-001` canonical.
6. Chỉ đóng Sprint khi 0 `Critical`/`High`, có TR/evidence đầy đủ và nghiệm thu khách hàng.

## 13. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Khởi tạo Sprint-Pack 21, reading guide, RAW, work order BA; phân loại architecture refactor; ghi xung đột rule #24; reserve ID | PM từ yêu cầu trực tiếp của người dùng phiên chính 2026-12-08; chưa review độc lập |
| 0.2 | 2026-12-08 | BA bàn giao RAW 0.2, ANL 0.1 (5 phương án DB, threat model, 16 AC nháp), BENCH 0.1 (6 nguồn), CONF 0.1 (Q1–Q14, gate Pending); PM đối soát, cập nhật link/trạng thái, giữ Scope approval Pending | `sdlc-ba` theo HANDOFF-S21-001; PM đối soát; `check-docs` exit 0; chưa có câu trả lời người dùng |
| 0.3 | 2026-12-08 | **Scope Approved Q1–Q12** (CONF 1.0): Q1 đọc Core read-only cùng tenant; Q2 schema-per-(tenant,plugin); Q3 per (tenant,plugin); Q4 Core + secret manager; Q5 Core sở hữu/plugin cung cấp; Q6 SQL/ORM tự do, cấm DDL; Q7 bỏ gRPC/Proxy, giữ Kafka; Q8 event/outbox; Q9 primary/replica; Q10 audit+quota+timeout; Q11 từng plugin/dual-mode; Q12 SaaS + in-process. PM giao Architect HANDOFF 1.2; Q13–Q14 Pending chặn bước 07/08 | Người dùng qua `AskUserQuestion` phiên chính 2026-12-08; PM ghi nhận; `check-docs` exit 0 |
