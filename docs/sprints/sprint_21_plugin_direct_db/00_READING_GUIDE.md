# Sprint 21 Reading Guide — Plugin truy cập CSDL trực tiếp thay giao thức trung gian

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | READ-S21-001 / Reading guide / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | **CLOSED — Sprint 21 (scope mở lại) đóng kỹ thuật + nghiệm thu người dùng ghi nhận 2026-12-15**: QA `TR-S21-001` **3.0 PASS sign-off** (19 AC Pass/0 Fail/0 Blocked/1 N-A; 0 Critical/High); PM DoD `REV-S21-002` **5.0 CLOSED**. Nguồn đóng: yêu cầu trực tiếp của người dùng phiên chính 2026-12-15 ("đóng sprint 21 đi nhé", chuyển tiếp qua điều phối); PM ghi nhận, không tự ký thay khách hàng. Baseline HEAD `20dbe9d6`; 68 item file đối soát Done/Resolved/Deferred, 0 High mở; option (b) 9/9 plugin typed query (`createNativeQuery`=0, grep 0/0/0/0/0), live PU PoC V-S21-98/100, 241 test PASS; B1–B6 đóng; ADR-S21-004 1.6. Câu trả lời "auto scale nổi không?" = **KHÔNG, chưa chứng minh được trên host đơn 8-vCPU** (4 vòng đo thật + blocker/owner; AC-S21-20 đạt ở mức trả lời kèm evidence, KHÔNG phải đã scale). Không commit/push/PR; PR #171 giữ nguyên / 1.28 / 2026-12-15 |
| Trạng thái trước khi mở lại (lịch sử) | DONE/CLOSED (technical) — QA `TR-S21-001` 1.6 PASS sign-off; PM DoD `REV-S21-002` 2.0 PASS; 16 AC Pass/0 Fail/0 Blocked/1 N/A; BUG-326/327/328/329 Resolved; 0 Critical/High; 9/9 plugin DIRECT runtime, T21 3-container PASS, Q13 PASS, browser 0 console.error; 57 test retest + 427 test 1.5 PASS; residual OBS-01…09/D-16. **Các verdict này không còn đại diện cho scope mới.** |
| Owner / reviewer | `sdlc-pm` / Chưa review độc lập |
| Đầu vào | Yêu cầu trực tiếp của người dùng phiên chính ngày 2026-12-08 (nguyên văn tại [RAW-S21-001](./01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md)); baseline `develop` commit `8281238e`, working tree còn thay đổi Sprint 20 chưa commit |
| Đọc trước / đọc tiếp | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../.agents/rules/documentation_standards.md) / [RAW-S21-001](./01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) → [ANL-S21-001](./02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) → [CONF-S21-001](./04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) |

## 0. Mở lại Sprint 21 theo chỉ thị người dùng 2026-12-14 (REWORK)

> [!IMPORTANT]
> **Người dùng phiên chính hủy hướng Sprint 22 và ra chỉ thị MỚI (nguyên văn 2026-12-14):** "sprint 21 chưa đạt. 1 các plugin gọi data của nhau qua grpc hoặc message broker, xóa hoàn toàn qua rest đi, auto scale nổi không? 2 plugin có quyền trực tiếp vào db rồi bỏ cái kiểu phải khai báo table, field của table bằng string đi, dùng entity, repository của framework cho đảm bảo, hỗ trợ cả trường hợp master (read-write) - slave (read-only) cho database để còn hỗ trợ scale lớn nữa. sửa lại hoàn toàn sprint 21 đi"
>
> **Phạm vi mở lại:** sửa **toàn bộ** Sprint 21 ngay trong pack hiện hành (docs, ADR/DES, item, code, test, QA, DoD). **KHÔNG tạo Sprint 22.** Các verdict cũ (`CONF 1.3`, `TR 1.6 PASS`, `REV 2.0 PASS`, closure 1.24) bị **supersede bởi scope mới**, giữ lại chỉ làm lịch sử; không tái dùng làm bằng chứng đạt scope mới.

| # | Yêu cầu mới (đã giải mã, giữ ý người dùng) | Đảo ngược quyết định cũ | Artifact phải cập nhật |
| :--- | :--- | :--- | :--- |
| 1 | Cross-plugin data **chỉ** qua **gRPC hoặc message broker (Kafka)**; **xóa hoàn toàn REST** (Core internal proxy `/api/v1/internal/entity-write`, plugin-scoped `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes`, mọi REST client plugin→plugin). Phải trả lời **"auto scale nổi không?"** có/không kèm bằng chứng (stateless, tenant context không lưu in-memory, pool per (tenant,plugin), Kafka consumer group scale-out, load/scale test). | **Đảo Q7** (cũ: "bỏ gRPC/Proxy, giữ Kafka") → giờ **gRPC + Kafka là data plane, REST data = 0**; đảo phần rule #24/§2.7 đã duyệt 2026-12-08 (cấm gRPC sau P4). | `CONF` 1.4 (từ 1.3), `ADR-S21-004` mới (supersede ADR-003 phần protocol/rule), `SOL/DES-ARCH/DES-API`, item mới, code, `TR-S21-001` (tăng version), `REV-S21-002` |
| 2 | Bỏ **hoàn toàn khai báo tên bảng/tên cột bằng chuỗi** (SQL builder, `PluginSqlQuery`, query descriptor, `queryPage` string, `ResponseKey` map cho data access) → dùng **Entity + Repository của framework** (Quarkus Hibernate ORM/Panache hoặc JPA), type-safe compile-time. Hỗ trợ **primary (read-write)/replica (read-only)**: ghi→primary, đọc→replica có kiểm soát read-after-write, **fail-closed** khi replica lag/lỗi; multi-tenant động theo schema `tenant_<id8>_<plugin>` + credential đã cấp. | **Đảo Q6** (cũ: "SQL/ORM tự do trong schema mình") → giờ **Entity/Repository type-safe, cấm string table/column cho data access**; giữ `Q9` primary/replica nhưng nâng thành bắt buộc có bằng chứng. | `CONF` 1.4, `ADR-S21-004`, `SOL/DES-DB/DES-ARCH/DES-API`, item mới, code, `TR-S21-001`, `REV-S21-002` |

**Gate nguyên tắc (không nhảy cóc):** `CONF 1.4` (nguồn = chỉ thị người dùng 2026-12-14, phần đổi được ghi rõ) → `ADR/DES` mới có DB/API contract đủ code → item file riêng (ID mới `TASK-631+`, `REFACTOR-10+`, `BUG-330+`) → code → **một** `TR-S21-001` canonical (tăng version, giữ lịch sử) → DoD. Không hạ AC cũ đã duyệt; nếu đổi AC phải ghi nguồn quyết định của người dùng. Không commit/push/PR/merge/tag/release trong lượt này.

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

## 3. Hiện trạng kỹ thuật đã kiểm tra (baseline `8281238e` + working tree; reviewer dùng `86198b68`)

> **Baseline:** tài liệu Sprint 21 mở tại `8281238e` + working tree Sprint 20 chưa commit; sau khi Sprint 20 được commit `86198b68`, cây làm việc tương đương. Reviewer độc lập `REV-S21-001` dùng `86198b68` để kiểm runtime. Khi đối chiếu, ưu tiên commit hiện hành `86198b68` và ghi rõ nếu có khác biệt.

Các kết luận dưới đây là **đọc source/docs thật**, không suy diễn từ tên thư mục.

| Khu vực | Hiện trạng | Bằng chứng |
| :--- | :--- | :--- |
| Manifest dữ liệu plugin | `plugin.json` schema 2.0 khai báo `entities`, `queries` (READ/WRITE có descriptor), `migrations`, `relations`, `storage_scope: TENANT`; plugin không khai báo datasource. | [plugins/attendance/plugin.json](../../../plugins/attendance/plugin.json); [plugins/employee/plugin.json](../../../plugins/employee/plugin.json) |
| Cấp schema/role | Core tạo schema `tenant_<id8>_<plugin>` và role `<schema>_app` theo từng `(tenant, plugin)`; role bị `REVOKE ALL ON SCHEMA public`, cấp quyền trên schema riêng. | TenantDatasourceService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`, đã xóa trong Sprint 22) |
| Migration | Core chạy migration từ manifest/bundle, ghi `plugin_schema_history`, kiểm checksum; comment source ghi rõ "Plugin containers no longer run Flyway or hold database credentials". | PluginMigrationExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, đã xóa trong Sprint 22); PluginSchemaBootstrap.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginSchemaBootstrap.java`, đã xóa trong Sprint 22) |
| Truy cập dữ liệu | Plugin SDK gọi `PluginDataClient` → gRPC `PluginDataService`/Gateway → Core `PluginDataExecutor`; Core kiểm tra identity, tenant ledger, query descriptor, schema đích. | `plugin_data.proto` (**đã xóa trong scope mở lại, TASK-640** — chỉ còn `cross_plugin_v1.proto`); `PluginDataGrpcService.java`; `PluginDataExecutor.java` — giữ làm lịch sử baseline trước rework |
| Chặn ghi chéo plugin | `PluginDataExecutor` chặn `WRITE` khi `targetPlugin != identity.pluginKey()`; chỉ cho `READ` chéo plugin. | `PluginDataExecutor.execute`, nhánh `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED` |
| Ghi liên plugin có kiểm soát | Core Internal Write Proxy `/api/v1/internal/entity-write/...` trung chuyển quyền/tenant. | `InternalEntityWriteProxyResource.java` — **đã xóa trong scope mở lại 2026-12-14** (TASK-631), chỉ còn vào lịch sử |
| Phụ thuộc đọc chéo plugin | Có ít nhất 3 luồng đọc chéo đang dùng query ID prefix plugin khác: `attendance → employee.assignment.list`; `document-template → employee.get/assignment.list`, `form.file.get/response`; `form → catalog.items.by.type/types.by.code/types.visible`. Query ID prefix được `PluginDataExecutor.resolve` dùng để chọn schema plugin đích (chỉ READ). | `grep` trên `plugins/*/src/main/java`; PluginDataExecutor.resolve (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java`, đã xóa trong Sprint 22) |
| Sự kiện bất đồng bộ | Transactional Outbox + Kafka + cache invalidation; plugin không đọc DB trực tiếp qua Kafka. | Sprint 19 `FEAT-58`, `TASK-563…565`; [TR-S19-001 1.7](../sprint_19_platform_hardening/08_testing/02_TR-S19-001_platform_hardening_qa.md) |
| Cô lập tenant | RLS + `TenantBaseEntity` + session GUC `app.current_tenant_id`; filter fail-closed khi thiếu tenant; Database-per-Tenant opt-in `dedicated-jpa`. | [ADR-S19-001](../sprint_19_platform_hardening/05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md); [ADR-S19-005](../sprint_19_platform_hardening/05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md) |
| RLS trên schema plugin | Phần lớn migration plugin **không** bật `ENABLE ROW LEVEL SECURITY` (chỉ `document-template` có policy); cô lập hiện dựa vào schema `tenant_<id8>_<plugin>` + quyền role + `search_path` + tenant predicate do Core sinh. | `grep` trên `plugins/*/migrations`; PluginDataExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java`, đã xóa trong Sprint 22) |
| Runtime plugin | Một container/plugin/version phục vụ nhiều tenant; `SINGLE_COMPANY` (Sprint 20) nạp in-process cùng Core. | [ADR-S20-002](../sprint_20_one_click_onpremise/05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) |
| SDK/plugin chưa có DB client | `plugin-sdk` không khai báo Agroal/JDBC/PostgreSQL driver; plugin không có `quarkus.datasource.*`; toàn bộ dữ liệu đi qua `PluginDataClient` gRPC. Direct DB sẽ cần bổ sung dependency, pool, transaction, config cho SDK/plugin. | [plugins/sdk/pom.xml](../../../plugins/sdk/pom.xml); [plugins/attendance/src/main/resources/application.properties](../../../plugins/attendance/src/main/resources/application.properties) |
| Entity Registry | Entity plugin đăng ký qua manifest (`PluginEntityRegistrar`) + Jandex `@RegisterEntity`; registry dùng cho tham chiếu/metadata, không phải lớp cách ly dữ liệu. | PluginEntityRegistrar.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginEntityRegistrar.java`, đã xóa trong Sprint 22); [EntityRegistryService.java](../../../src/backend/src/main/java/com/vn9melody/openerp/core/registry/EntityRegistryService.java) |

> **Lưu ý (mở lại 2026-12-14):** bảng "Hiện trạng" dưới đây mô tả baseline **trước** rework. Một số file link có thể đã bị xóa trong scope mới (vd `InternalEntityWriteProxyResource.java` bị TASK-631 xóa); các link đó được giữ dạng text có ghi chú, không được hiểu là artifact hiện hành.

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

**Artifact scope mở lại 2026-12-14 (đọc trước; các dòng bên dưới là scope cũ 1.3, giữ làm lịch sử):**

| Thứ tự | ID | Link file | Nội dung | Owner | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 01.03 | RAW-S21-002 | [03_RAW-S21-002_reopen_directive_2026_12_14.md](./01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) | Nguyên văn chỉ thị 2026-12-14 + decode D1–D5 | PM ghi nhận; BA chuẩn hóa | 0.1 |
| 02.02 | ANL-S21-002 | [02_ANL-S21-002_reopen_scope_analysis.md](./02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) | Changed scope C1–C5, AC impact, US/BR mới, threat delta, scale-out acceptance | BA | 0.1 |
| 03.02 | BENCH-S21-002 | [02_BENCH-S21-002_entity_repository_scale_benchmarks.md](./03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md) | Desk research Entity/Repository, multi-tenancy, primary/replica, Kafka scale | BA | 0.1 |
| 04.01 | CONF-S21-001 | [01_CONF-S21-001_sprint_21_scope_and_ac.md](./04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) | **1.4** — đảo Q6/Q7, AC-S21-08/10/13 viết lại, AC-S21-18/19/20 mới | BA + người dùng | **Reopened 1.4** — nguồn = chỉ thị 2026-12-14 |
| 05.09 | HANDOFF-S21-041 | [10_HANDOFF-S21-041_architect_rework.md](./05_solutions/10_HANDOFF-S21-041_architect_rework.md) | Work order Architect mở lại | PM | Dispatched 1.0 |
| 05.10 | ADR-S21-004 | [10_ADR-S21-004_rework_entity_repository_and_protocol.md](./05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) | ADR trung tâm: supersede ADR-003 §2.2/§2.4, 24+12 REST→gRPC/Kafka, proto canonical, Entity/Repository + schema resolver, primary/replica, scale, text rule mới; 1.5 đảo option (a)→(b), 1.6 contract restoration + B4 token-only | Architect | **1.6** — Draft/Proposed (Self-reviewed); design-level đã qua REV-S21-003 1.5 PASS |
| 05.11 | DELIVERY-S21-004 | [11_DELIVERY-S21-004_architect_rework.md](./05_solutions/11_DELIVERY-S21-004_architect_rework.md) | Delivery note Architect | Architect | 1.6 |
| 06.01 | DES-ARCH-S21-001 | [01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md](./06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) | **0.17** — gRPC/Kafka data plane, stateless, scale-out, typed query (b) | Architect | Proposed 0.17 |
| 06.02 | DES-DB-S21-001 | [01_DES-DB-S21-001_plugin_connection_schema_rls.md](./06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) | **0.16** — Entity/Repository, primary/replica fail-closed | Architect | Proposed 0.16 |
| 06.03 | DES-API-S21-001 | [01_DES-API-S21-001_plugin_connection_contract.md](./06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) | **1.8** — gRPC proto, xóa REST endpoints, allowlist control, 4 field verify restored + token metadata | Architect | Proposed 1.8 |
| 06.04 | DES-UI-S21-001 | [01_DES-UI-S21-001_plugin_db_admin_ui.md](./06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) | **0.9.1** — N/A có lý do (không UI Sprint 21) | Architect | 0.9.1 |
| 07.00 | RESERVATION-S21-reopen | [00_RESERVATION-S21-reopen-ids.md](./07_items/00_RESERVATION-S21-reopen-ids.md) | Dải ID mới `TASK-631+`/`REFACTOR-10+`/`BUG-330+`; 0.2 cập nhật trạng thái đóng Sprint + 6 file bổ sung | PM | Active 0.2 — 22 item file mới (REFACTOR-10, TASK-631…651), tất cả Done |
| 07.A | REFACTOR-10 / TASK-631…651 | `07_items/REFACTOR-10_*.md`, `TASK-631…651_*.md` | Item mở lại: SDK/proto, Core REST→gRPC/Kafka, schema resolver, primary/replica, 3 tranche entity typed, scale-out/blocker/guides/grep | Developer | **Done** theo TR 3.0 + REV-S21-002 5.0; `TASK-642/647/648/649/650/651` file tạo bổ sung khi đối soát closure (nguồn reservation + handoff/TR) |
| 08.01 | TP-S21-001 | [01_TP-S21-001_plugin_direct_db_qa_plan.md](./08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md) | **1.1** — 17 TC mới AC-S21-18/19/20 | QA | Used 1.1 |
| 08.02 | TR-S21-001 | [02_TR-S21-001_plugin_direct_db_qa.md](./08_testing/02_TR-S21-001_plugin_direct_db_qa.md) — **một TR canonical duy nhất** | **3.0** — QA sign-off PASS, 19 AC Pass/0 Fail/0 Blocked/1 N-A, 0 Critical/High; REST=0/string=0; AC-20 KHÔNG (answer-requirement) | QA | **PASS 3.0** |
| 09.02 | REV-S21-002 | [02_REV-S21-002_pm_dod_gate.md](./09_review/02_REV-S21-002_pm_dod_gate.md) | **5.0** — PM DoD scope mở lại PASS + nghiệm thu người dùng ghi nhận; **Sprint 21 CLOSED 2026-12-15** | PM | **CLOSED 5.0** |
| 09.06 | EVID-REOPEN-001 | [00_code_inventory_2026_12_14.md](./09_review/evidence_reopen/00_code_inventory_2026_12_14.md) | Inventory baseline (24 REST, 87 SQL factory, 0 plugin entity, chưa load test) | PM / Explore | Recorded 0.1 |
| 09.07 | REV-S21-003 | [05_REV-S21-003_independent_design_recheck.md](./09_review/05_REV-S21-003_independent_design_recheck.md) | Reviewer độc lập — 1.0 FAIL → 1.1 FAIL → 1.2 PASS → 1.3 PASS → 1.4 PASS → **1.5 PASS (option b full typed query, 0 finding; AC-S21-19 chờ live PU PoC tại thời điểm review)** | Reviewer `sdlc-qa` | **PASS 1.5 — Design ready cuối** |
| 05.14 | HANDOFF-S21-054 | [14_HANDOFF-S21-054_architect_entity_feasibility.md](./05_solutions/14_HANDOFF-S21-054_architect_entity_feasibility.md) | Architect giải quyết gap Entity/Repository tranche C BLOCKED | PM → Architect | Dispatched 1.0 |
| 05.13 | HANDOFF-S21-043 | [13_HANDOFF-S21-043_architect_f01_narrow.md](./05_solutions/13_HANDOFF-S21-043_architect_f01_narrow.md) | Work order Architect sửa hẹp F-01 (REST data còn sót) | PM | Dispatched 1.0 |
| 05.12 | HANDOFF-S21-042 | [12_HANDOFF-S21-042_architect_review_remediation.md](./05_solutions/12_HANDOFF-S21-042_architect_review_remediation.md) | Work order Architect sửa 8 findings REV 1.0 | PM | Dispatched 1.0 |

| Thứ tự | ID | Link file | Nội dung | Owner | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 00 | READ-S21-001 | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Mục tiêu, hiện trạng, xung đột, gate, danh mục ID, PM review | PM | Living 0.9 |
| 01.01 | RAW-S21-001 | [01_RAW-S21-001_plugin_direct_db_access_requirements.md](./01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) | Nguyên văn, diễn giải, ràng buộc, giả định A-S21-01…08, Q1–Q14 | PM ghi nhận; BA chuẩn hóa | Draft 0.2 |
| 01.02 | HANDOFF-S21-001 | [02_HANDOFF-S21-001_sdlc_ba_work_order.md](./01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md) | Work order bước 02–04 cho BA | PM | Used |
| 02.01 | ANL-S21-001 | [01_ANL-S21-001_plugin_direct_db_analysis.md](./02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) | Problem statement, luồng, US/BR, 5 phương án DB + rủi ro tenant, threat model, 16 AC nháp, risk | BA | Draft 0.1 |
| 03.01 | BENCH-S21-001 | [01_BENCH-S21-001_plugin_direct_db_benchmarks.md](./03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) | Đối chuẩn Odoo, Frappe/ERPNext, Tryton, PostgreSQL RLS/role, Azure multitenant, Vault; nguồn + ngày truy cập | BA | Draft 0.1 |
| 04.01 | CONF-S21-001 | [01_CONF-S21-001_sprint_21_scope_and_ac.md](./04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) | Scope/AC-S21-01…17, Q1–Q14 + A1–A3 (2026-12-12); M-12 Phương án B + TASK-627 PII allowlist + S-30/100% infra | BA + người dùng | **Approved 1.3** (Q1–Q14 + A1–A3) |
| 05.00 | HANDOFF-S21-002 | [00_HANDOFF-S21-002_sdlc_architect_work_order.md](./05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md) | Work order bước 05–06, Q1–Q14 + remediation M-01…M-07 | PM | **Used 1.9 — Architect 0.5 delivered; reviewer re-check requested** |
| 05.05 | HANDOFF-S21-004 | [05_HANDOFF-S21-004_architect_0_6_remediation.md](./05_solutions/05_HANDOFF-S21-004_architect_0_6_remediation.md) | Work order Architect 0.6 sửa M-08/M-09 production restore/owner/contract view + S-23/S-24 | PM | **1.2 — 0.6 delivered M-08/M-09 + S-24; S-23 chuyển 005** |
| 05.06 | HANDOFF-S21-005 | [06_HANDOFF-S21-005_architect_0_7_s23_s24.md](./05_solutions/06_HANDOFF-S21-005_architect_0_7_s23_s24.md) | Work order hẹp Architect 0.7 đóng S-23, xác nhận S-24 | PM | **1.0 — Architect 0.7 delivered; re-check 0.6+0.7 PASS** |
| 05.07 | HANDOFF-S21-009 | [07_HANDOFF-S21-009_architect_0_8_s25_s26.md](./05_solutions/07_HANDOFF-S21-009_architect_0_8_s25_s26.md) | Work order Architect 0.8 đóng S-26 Medium/S-25 Low | PM | **1.0 — delivered; S-26/S-25 closed** |
| 05.01 | SOL-S21-001 | [01_SOL-S21-001_plugin_direct_db_solution.md](./05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) | Phương án, trade-off, threat model, roadmap chuyển đổi | Architect | **Proposed (Self-reviewed) 1.0 — 100% phạm vi: A1 M-12 B, A2 TASK-627 10 views/PII, A3 S-30/33/35/OBS + infra; chờ REV 1.6** |
| 05.02 | ADR-S21-001 | [02_ADR-S21-001_plugin_db_access_model.md](./05_solutions/02_ADR-S21-001_plugin_db_access_model.md) | Ranh giới Core/Plugin, Core-table access matrix, datasource/credential/runtime routing | Architect | **Proposed (Self-reviewed) 0.9 — 10 contract views & PII allowlists `TASK-627` (`CONF 1.3` A2); chờ REV 1.6** |
| 05.03 | ADR-S21-002 | [03_ADR-S21-002_credential_migration_ownership.md](./05_solutions/03_ADR-S21-002_credential_migration_ownership.md) | Credential lifecycle + schema/migration ownership + Q13 backup | Architect | **Proposed (Self-reviewed) 0.8 — S-26/S-25 + S-23/S-24 + M-06/M-08/M-09** |
| 05.04 | ADR-S21-003 | [04_ADR-S21-003_protocol_disposition_rule_amendment.md](./05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) | Bỏ gRPC/Proxy, giữ Kafka; sửa AGENTS #24/architect §2.7; Q13 gate | Architect | **Accepted/Approved (0.9–1.1) · 1.2 Proposed — M-12 B, S-30 target legacy, OBS-05/06 (`CrossPluginWritePayloadKey`); phần 1.2 chờ REV 1.6** |
| 05.05 | HANDOFF-S21-027 | [08_HANDOFF-S21-027_architect_task625_direct_query_decision.md](./05_solutions/08_HANDOFF-S21-027_architect_task625_direct_query_decision.md) | Quyết định hướng DIRECT named-query cho TASK-625 | PM | **1.0 — Delivered: hướng B SQL/ORM facade dual-mode; DES-ARCH 0.11/SOL 0.9/DES-DB 0.11; TASK-626/627 mở** |
| 05.08 | HANDOFF-S21-028 | [09_HANDOFF-S21-028_architect_100pct_design.md](./05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) | Work order thiết kế 100% phạm vi Sprint 21 (A1/A2/A3 + S-33/35/30 + OBS-05/06) | PM | **1.0 — Delivered: SOL 1.0, ADR-001 0.9, ADR-003 1.2, DES-ARCH 0.12, DES-DB 0.12, DES-API 1.4 (`check-docs` 0 errors)** |
| 06.01 | DES-ARCH-S21-001 | [01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md](./06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) | Luồng runtime, pool/tenant context, dual-mode, failure isolation, rollback, health Q13 | Architect | **Proposed 0.12 — 100% phạm vi: M-12 B, S-30/33/35, PgBouncer/MinIO/Vault/Replica/Prometheus/plugin client/3-container E2E; chờ REV 1.6** |
| 06.02 | DES-DB-S21-001 | [01_DES-DB-S21-001_plugin_connection_schema_rls.md](./06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) | Role/schema, RLS, Core-table view/grant, migration, backup, credential | Architect | **Proposed 0.12 — 10 contract views + PII allowlists `TASK-627`, `DROP VIEW + CREATE VIEW`, PgBouncer `session`+`auth_query`, MinIO/S3, M-12 B, S-30; chờ REV 1.6** |
| 06.03 | DES-API-S21-001 | [01_DES-API-S21-001_plugin_connection_contract.md](./06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) | Contract cấp connection/secret, SDK config, lỗi chuẩn hóa, backup/health API | Architect | **Proposed 1.4 — M-12 B, OBS-05/06 (`CrossPluginWritePayloadKey`), S-30/33/35, §2/§8/§9/§12/§16 sync; chờ REV 1.6** |
| 06.04 | DES-UI-S21-001 | [01_DES-UI-S21-001_plugin_db_admin_ui.md](./06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) | Không có UI trong Sprint 21; ghi N/A có lý do | Architect | **Draft (Proposed) 0.8 — N/A; refs sync** |
| 07 | FEAT/TASK/REFACTOR/BUG | `07_items/` | Item riêng theo dependency, sau `CONF` + `DES` | Developer | **45 item — FEAT-71…74, TASK-596…630, REFACTOR-7…9, BUG-326/327/328/329 Resolved; High-scope Done theo QA TR 1.6; residual OBS-01…09/D-16 backlog Sprint 22** |
| 07.01 | HANDOFF-S21-007 | [00_HANDOFF-S21-007_developer_wave1.md](./07_items/00_HANDOFF-S21-007_developer_wave1.md) | Work order Wave 1: DB control plane 601/620, contract/DTO 596, migration 605–607 | PM | **Ready 1.0 — đang chạy** |
| 07.02 | HANDOFF-S21-008 | [00_HANDOFF-S21-008_developer_wave2.md](./07_items/00_HANDOFF-S21-008_developer_wave2.md) | Work order Wave 2: credential/settings 597/598/619, views/security 602–604, SDK 599/600/REFACTOR-7 | PM | **1.0 — E/F delivered; D in progress** |
| 07.03 | HANDOFF-S21-010 | [00_HANDOFF-S21-010_dev_s26_alignment.md](./07_items/00_HANDOFF-S21-010_dev_s26_alignment.md) | Work order S-26 code alignment (V11.0.0/enum) | PM | **1.0 — delivered PASS** |
| 07.04 | HANDOFF-S21-011 | [00_HANDOFF-S21-011_developer_wave3a_backup_docs.md](./07_items/00_HANDOFF-S21-011_developer_wave3a_backup_docs.md) | Work order Wave 3A: backup/proof/health 608/616/617; guides 613/614 | PM | **1.0 — delivered In Review; G 13/13** |
| 07.05 | HANDOFF-S21-012 | [00_HANDOFF-S21-012_developer_rollout_protocol.md](./07_items/00_HANDOFF-S21-012_developer_rollout_protocol.md) | Work order rollout/protocol retirement 609–612 (R1 manifest/9 plugin, R2 Kafka, R3 remove gRPC/regression) | PM | **1.0 — R1/R2/R3 In Review; 609/612 PASS targeted 57 test; runtime 9 plugin Blocked** |
| 07.06 | HANDOFF-S21-014 | [00_HANDOFF-S21-014_dev_manifest21_validation.md](./07_items/00_HANDOFF-S21-014_dev_manifest21_validation.md) | Follow-up validation manifest 2.1 install/upgrade | PM | **1.0 — delivered PASS** |
| 07.07 | HANDOFF-S21-015 | [00_HANDOFF-S21-015_bug326_auth_hardening.md](./07_items/00_HANDOFF-S21-015_bug326_auth_hardening.md) | Hotfix BUG-326: service JWT/mTLS cho plugin → Core; bỏ fanout/header identity; test âm + audit DENY | PM | **1.0 — Delivered; BUG-326 Resolved sau QA retest 2026-12-09** |
| 07.08 | HANDOFF-S21-016 | [00_HANDOFF-S21-016_task611_mode_rollout.md](./07_items/00_HANDOFF-S21-016_task611_mode_rollout.md) | TASK-611 mode API + rollout evidence; ghi điều kiện môi trường, không hạ AC | PM | **1.1 — Delivered/In Review: mode API 5/5 + regression 29/29 PASS; runtime 9 plugin Blocked — environment prerequisite** |
| 07.09 | HANDOFF-S21-017 | [00_HANDOFF-S21-017_bug326_contract_alignment.md](./07_items/00_HANDOFF-S21-017_bug326_contract_alignment.md) | Follow-up payload key enum sau alignment 401 | PM | **1.1 — Partly superseded; chỉ còn enum follow-up, không chặn QA** |
| 07.10 | HANDOFF-S21-018 | [00_HANDOFF-S21-018_qa_bug326_retest.md](./08_testing/00_HANDOFF-S21-018_qa_bug326_retest.md) | QA retest BUG-326, cập nhật TR canonical 1.3 | PM | **1.0 — Delivered; 32/32 PASS, BUG-326 Resolved** |
| 07.11 | HANDOFF-S21-019 | [00_HANDOFF-S21-019_architect_task621_form_outbox_design.md](./07_items/00_HANDOFF-S21-019_architect_task621_form_outbox_design.md) | Thiết kế TASK-621 form outbox producer + target consumer | PM | **1.1 — Delivered: Core command plane DES-ARCH 0.9; residual atomicity đã được người dùng duyệt qua phiên chính 2026-12-09 (CONF 1.2)** |
| 07.12 | HANDOFF-S21-020 | [00_HANDOFF-S21-020_task621_622_623_implementation.md](./07_items/00_HANDOFF-S21-020_task621_622_623_implementation.md) | Triển khai TASK-622/621/623: Core companion, form producer, target applier | PM | **1.0 — In Progress** |
| 07.13 | HANDOFF-S21-021 | [00_HANDOFF-S21-021_local_v11_runtime_rollout.md](./07_items/00_HANDOFF-S21-021_local_v11_runtime_rollout.md) | Dựng local V11 từ source + rollout 9 plugin | PM | **1.0 — In Progress** |
| 07.14 | HANDOFF-S21-023 | [00_HANDOFF-S21-023_architect_rev14_remediation.md](./07_items/00_HANDOFF-S21-023_architect_rev14_remediation.md) | Remediation REV-S21-001 1.4: M-10/M-11/M-12 High, M-13/M-14 Medium, S-27…S-32 | PM | **1.0 — Delivered: DES-ARCH 0.10/DES-DB 0.10/DES-API 1.3; M-12 chờ người dùng chọn A/B/C; Design ready NOT READY** |
| 07.15 | HANDOFF-S21-026 | [00_HANDOFF-S21-026_cross_plugin_security_and_route_remediation.md](./07_items/00_HANDOFF-S21-026_cross_plugin_security_and_route_remediation.md) | Dispatch-only/token, producer/field allowlist, duplicate, BUG-327 catalog route, E2E T21-13/14 | PM | **1.0 — Delivered: core 81/81, employee 39/39, catalog 18/18, package PASS; BUG-327 Fixed-In Review; QA retest in progress** |
| 07.16 | HANDOFF-S21-030 | [00_HANDOFF-S21-030_stage07_wave1.md](./07_items/00_HANDOFF-S21-030_stage07_wave1.md) | Kế hoạch Wave 1–5 Chặng 07 & Work Order Wave 1 (`W1-A` SDK 625, `W1-B` 627, `W1-C` 624, `W1-D` REFACTOR-9) | PM | **1.1 — Delivered 4/4: SDK 46/46 + install, 627 36/36, 624 UI build PASS, REFACTOR-9 21/21** |
| 07.17 | HANDOFF-S21-031 | [00_HANDOFF-S21-031_stage07_wave2.md](./07_items/00_HANDOFF-S21-031_stage07_wave2.md) | Work Order Wave 2 (`W2-A` Core `622`+`630`+W1-B follow-up; `W2-B` T1 `catalog`/`organization`/`in-app-notification` + `catalog` S-30) | PM | **1.1 — Delivered 2/2: W2-A 128/128 PASS; W2-B 36/36 + 3/3 package PASS, 0 legacy call-site** |
| 07.18 | HANDOFF-S21-032 | [00_HANDOFF-S21-032_stage07_wave3.md](./07_items/00_HANDOFF-S21-032_stage07_wave3.md) | Work Order Wave 3 (`W3-A` Infra 100% `TASK-628` PgBouncer+`S-39`/MinIO+`S-36`/Vault/Replica+`DEDICATED`; `W3-B` T2 `employee`/`workflow`/`form` + `employee` S-30 finish `TASK-623`) | PM | **1.1 — Delivered 2/2: W3-A 91/91 PASS trên 6 container thật; W3-B 81/81 + 3/3 package PASS, 0 legacy call-site (6/9 plugin DIRECT)** |
| 07.19 | HANDOFF-S21-033 | [00_HANDOFF-S21-033_stage07_wave4.md](./07_items/00_HANDOFF-S21-033_stage07_wave4.md) | Work Order Wave 4 (`W4-A` T3 `attendance`/`document-template`/`office-webapp` finish 9/9; `W4-B` plugin-side backup/restore/health client + E2E 3-container `TASK-629`) | PM | **1.1 — Delivered 2/2: W4-A 159/159 PASS + package 3/3, legacy 0; W4-B SDK/harness theo báo cáo developer** |
| 07.20 | HANDOFF-S21-034 | [00_HANDOFF-S21-034_stage07_wave5.md](./07_items/00_HANDOFF-S21-034_stage07_wave5.md) | Work Order Wave 5 (`W5-A` local V11 9/9 rollout + regression + retirement; `W5-B` developer/deployment guide sync) | PM | **1.1 — Delivered 2/2: W5-A mode 9/9 + DIRECT runtime 9/9 pool + regression 65/65 + retirement switch; W5-B guides In Review (`check-docs` 0 error)** |
| 07.21 | HANDOFF-S21-038 | [00_HANDOFF-S21-038_bug328_document_template_direct_rls.md](./07_items/00_HANDOFF-S21-038_bug328_document_template_direct_rls.md) | Work Order W8: fix `BUG-328` document-template DIRECT RLS parity (migration `V1.0.2` + manifest + test PostgreSQL thật) | PM | **1.0 — giao `sdlc-developer`; Fixed — In Review chờ QA** |
| 07.22 | HANDOFF-S21-039 | [00_HANDOFF-S21-039_bug329_migration_immutability_upgrade.md](./07_items/00_HANDOFF-S21-039_bug329_migration_immutability_upgrade.md) | Work Order W9: fix `BUG-329` — revert V1.0.1, quyền tối thiểu tenant lookup, test fresh install + upgrade, mở lại V1.0.2 | PM | **1.0 — Delivered: V1.0.1 checksum `28ef…`, `V11.0.5` grant `SELECT(id)`, upgrade/fresh PASS, document-template 16/16; Fixed — In Review** |
| 08.00 | HANDOFF-S21-013 | [00_HANDOFF-S21-013_sdlc_qa.md](./08_testing/00_HANDOFF-S21-013_sdlc_qa.md) | Work order QA bước 08; một TR canonical, ảnh nhúng | PM | **Delivered — QA đã chạy xong TR 1.0; FAIL/Blocked** |
| 08.01 | TP-S21-001 | [01_TP-S21-001_plugin_direct_db_qa_plan.md](./08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md) | Test plan cross-tenant/security/E2E | QA | **Used 1.0 — 7 flow/23 TC** |
| 08.02 | TR-S21-001 | [02_TR-S21-001_plugin_direct_db_qa.md](./08_testing/02_TR-S21-001_plugin_direct_db_qa.md) — một TR canonical duy nhất | Baseline, luồng, ảnh/log, Pass/Fail | QA | **Used 1.6 — PASS sign-off; 16 AC Pass/0 Fail/0 Blocked/1 N/A; 57 test retest + 427 test 1.5 PASS + T21/Q13 PASS; BUG-326/327/328/329 Resolved; browser 11 ảnh 0 console.error** |
| 08.03 | HANDOFF-S21-022 | [00_HANDOFF-S21-022_qa_retest_design_recheck.md](./08_testing/00_HANDOFF-S21-022_qa_retest_design_recheck.md) | QA retest TASK-621/622/623 + design re-check | PM | **1.3 — Delivered: TR 1.4 FAIL/Blocked, 161 lượt PASS, BUG-327 Resolved; QA không sign-off** |
| 08.04 | HANDOFF-S21-035 | [00_HANDOFF-S21-035_qa_retest_1_5.md](./08_testing/00_HANDOFF-S21-035_qa_retest_1_5.md) | QA retest `TR-S21-001` 1.5: 17 AC, T21-01…15, 9/9 DIRECT, Dual-Mode Browser, log/secret scan | PM | **1.1 — Delivered: TR 1.5 FAIL/Blocked (14 Pass/1 Fail AC-S21-06/1 Blocked AC-S21-13/1 N/A; 427 test PASS; BUG-329)** |
| 08.05 | HANDOFF-S21-040 | [00_HANDOFF-S21-040_qa_retest_1_6.md](./08_testing/00_HANDOFF-S21-040_qa_retest_1_6.md) | QA retest `TR-S21-001` 1.6 sau W9: upgrade BUG-329, DIRECT parity BUG-328, fresh install, T21, secret scan | PM | **1.0 — Delivered: TR 1.6 PASS sign-off; BUG-328/329 Resolved** |
| 09.00 | HANDOFF-S21-003 | [00_HANDOFF-S21-003_independent_reviewer_0_5.md](./09_review/00_HANDOFF-S21-003_independent_reviewer_0_5.md) | Work order reviewer độc lập re-check 0.5 | PM | **1.0 — completed; REV 1.2 FAIL** |
| 09.01 | REV-S21-001 | [01_REV-S21-001_independent_design_review.md](./09_review/01_REV-S21-001_independent_design_review.md) | Independent design/runtime review PASS/FAIL + evidence | Reviewer `sdlc-qa` | **Used 1.6 — PASS thiết kế 100% (0 Critical/High/Medium; 4 Low `S-36`..`S-39` đưa vào `TASK-627`/`TASK-628`)** |
| 09.02 | HANDOFF-S21-006 | [01_HANDOFF-S21-006_independent_reviewer_0_6_0_7.md](./09_review/01_HANDOFF-S21-006_independent_reviewer_0_6_0_7.md) | Work order reviewer re-check 0.6+0.7, cập nhật REV 1.3 | PM | **Completed 1.0 — REV 1.3 PASS** |
| 09.03 | REV-S21-002 | [02_REV-S21-002_pm_dod_gate.md](./09_review/02_REV-S21-002_pm_dod_gate.md) | PM DoD, backlog, closure | PM | **Used 2.0 — PASS; Sprint 21 DONE/CLOSED (technical) 2026-12-14; 0 Critical/High; residual OBS-01…09/D-16 backlog** |
| 09.04 | HANDOFF-S21-025 | [03_HANDOFF-S21-025_reviewer_des_0_10.md](./09_review/03_HANDOFF-S21-025_reviewer_des_0_10.md) | Reviewer re-check DES-ARCH 0.10/DES-DB 0.10/DES-API 1.3 | PM | **1.0 — Delivered: REV 1.5 FAIL; M-12 pending user; M-14 TASK refs; S-33…S-35** |
| 09.05 | HANDOFF-S21-029 | [04_HANDOFF-S21-029_reviewer_design_recheck.md](./09_review/04_HANDOFF-S21-029_reviewer_design_recheck.md) | Reviewer re-check thiết kế 100% (REV-S21-001 1.6) | PM | **1.0 — Delivered (`REV-S21-001` 1.6 PASS)** |

## 7. Gate riêng biệt (cập nhật mở lại 2026-12-14)

> Các verdict dưới đây theo **scope mới** (chỉ thị 2026-12-14). Verdict PASS/READY của scope cũ (`CONF 1.3`, `REV-S21-001 1.6`, `TR 1.6`, `REV-S21-002 2.0`) chỉ là lịch sử, xem §13 bản 1.24.

| Gate | Trạng thái (scope mở lại — hiện hành) | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval (phần đảo ngược) | **Nguồn quyết định = chỉ thị trực tiếp của người dùng 2026-12-14** (đã ghi trong `CONF-S21-001` 1.4 / `RAW-S21-002`) + yêu cầu đóng Sprint 2026-12-15; Q6/Q7 + rule amendment + S-30 bị supersede; Q1–Q5/Q8–Q14/A1/A2/phần còn A3 giữ nguyên. **Không tự ký thay khách hàng**; `CONF 1.4` giữ trạng thái ghi nguồn (không tự chuyển Approved). | Người dùng (chỉ thị 2026-12-14; yêu cầu đóng 2026-12-15) | Chỉ thị 2026-12-14; yêu cầu người dùng 2026-12-15 "đóng sprint 21 đi nhé"; `CONF-S21-001` 1.4; `RAW-S21-002` |
| Design ready | **READY** — `REV-S21-003` **1.5 PASS** (option (b) full typed query; 0 Critical/High/Medium review finding; 1.0/1.1 FAIL, 1.2–1.5 PASS giữ lịch sử). `ADR-S21-004` **1.6** (đảo option a→b, 11 exemption→0, contract restoration, B4 token-only). Rule #24/§2.7/§35 áp verbatim có nguồn/ngày/baseline. | PM sau reviewer độc lập `sdlc-qa` | `REV-S21-003` 1.5 PASS; `ADR-S21-004` 1.6; `CONF-S21-001` 1.4 |
| QA sign-off | **PASS — sign-off** (`TR-S21-001` **3.0**): 19 AC Pass / 0 Fail / 0 Blocked / 1 N-A; 0 Critical/High; B1–B6 đóng; AC-S21-20 = KHÔNG kèm evidence+blocker/owner (đạt answer-requirement) | QA | `TR-S21-001` 3.0; `HANDOFF-S21-080`; logs `S21-080_*` |
| PM DoD | **PASS + CLOSED 2026-12-15** (`REV-S21-002` **5.0**); 68 item file đối soát Done/Resolved/Deferred, 0 High mở; 6 file TASK-642/647-651 tạo bổ sung từ reservation + handoff/TR | PM | `REV-S21-002` 5.0; `TR-S21-001` 3.0; work_log 2026-12-15 |
| Câu trả lời "auto scale nổi không?" | **KHÔNG, chưa chứng minh được** — 4 vòng đo thật N=1→2→4: 36.99/28.48/20.10 rps (error 14–21% do `lag_sample_missing` fail-closed), 0 leak/0 REST, Kafka 120/120 id 0 dup; read-routing thật `replica_ok_route_read=152`; blocker+owner: SRE tách host, Architect giữ fail-closed, PM/khách hàng chốt O-R21-05. AC-S21-20 đạt ở mức trả lời kèm evidence, **KHÔNG phải đã scale** | PM/QA | `TASK-642/648/650/651`; `TR-S21-001` 3.0 AC-S21-20; `ADR-S21-004` §8 |
| Customer acceptance | **Approved/ghi nhận cho đóng Sprint — nguồn yêu cầu người dùng 2026-12-15** ("đóng sprint 21 đi nhé", chuyển tiếp qua điều phối); PM ghi nhận, không tự ký thay | Người dùng/khách hàng | Yêu cầu người dùng phiên chính 2026-12-15; `REV-S21-002` 5.0 §8.1 |
| Closure | **CLOSED 2026-12-15** — technical DoD + nghiệm thu người dùng ghi nhận; baseline `20dbe9d6`; giới hạn đã nêu: scale chưa chứng minh (KHÔNG), B4 token-only không mTLS, O-R21-05/residual có owner | PM | `REV-S21-002` 5.0; `TR-S21-001` 3.0; work_log 2026-12-15 |

> Lịch sử verdict: scope cũ `CONF 1.3`, `TR 1.6 PASS`, `REV 2.0 PASS`, closure 1.24 và scope mở lại `TR 2.1 FAIL/Blocked`, `REV 3.0 NOT PASS` được giữ trong lịch sử version (§13) và các file gốc; không dùng thay verdict hiện hành.

**Q13–Q14 đã chốt:** Q13 plugin tự backup/restore/health, Core giữ backup proof gate/audit, residual risk đã được chấp nhận; Q14 E2E + chứng minh bảo mật runtime + một TR canonical. Xem CONF 1.1 §4.5–§4.6; Q14 là chuẩn bước 08, chưa phải bằng chứng hiện tại.

## 8. Confirmation Checklist

> **Cập nhật mở lại 2026-12-14 / đóng Sprint 2026-12-15:** bảng dưới là checklist hiện hành của scope mở lại theo `CONF-S21-001` 1.4. Trạng thái scope cũ 1.3 (44 item, `CONF 1.3`, `TR 1.4 FAIL/Blocked`) được giữ làm lịch sử tại §13 và các file artifact gốc.

| Hạng mục | Mô tả kiểm tra | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| `RAW-S21-002` / `ANL-S21-002` / `BENCH-S21-002` | Chỉ thị người dùng 2026-12-14 (đảo Q6/Q7) được ghi nguyên văn, phân tích C1–C5/AC impact/threat delta/scale acceptance, desk benchmark | **Completed** | Nguyên văn + decode D1–D5; không thay đổi ý người dùng |
| `CONF-S21-001` 1.4 | Scope/AC phần đảo ngược có nguồn người dùng; AC-S21-08/10/13 viết lại, AC-S21-18/19/20 mới; không hạ AC cũ | **Nguồn = chỉ thị người dùng 2026-12-14**; yêu cầu đóng Sprint 2026-12-15 ghi nhận tại `REV-S21-002` 5.0 §8 | `CONF` không tự chuyển Approved; PM không ký thay khách hàng |
| `ADR-S21-004` 1.6 / `REV-S21-003` 1.5 | Chốt Entity/Repository typed (option b), zero-REST gRPC/Kafka, primary/replica fail-closed, scale-out; reviewer độc lập PASS | **PASS design-level — 0 Critical/High/Medium finding** (1.0/1.1 FAIL giữ lịch sử) | `ADR-S21-004` 1.6 (Draft/Proposed); `REV-S21-003` 1.5 PASS; rule #24/§2.7/§35 áp có nguồn/ngày/baseline |
| `DES` | Đủ contract DB/API/runtime/UI để code | **DES-ARCH 0.17 / DES-DB 0.16 / DES-API 1.8 / DES-UI 0.9.1** | DES-UI N/A có lý do; B3 restoration + B4 token metadata ghi trong ADR 1.6/DES-API 1.8 |
| Item files | Mỗi FEAT/TASK/REFACTOR/BUG có file riêng, dependency, severity, trạng thái hiện hành | **Completed — 68 file** (4 FEAT, 56 TASK `596…651`, 4 REFACTOR `7…10`, 4 BUG `326…329` Resolved); 0 Critical/High mở; `TASK-624` Low Deferred (owner/backlog Sprint 22) | 6 file `TASK-642/647/648/649/650/651` tạo bổ sung khi đối soát closure từ reservation + handoff/TR; không đổi ID lịch sử |
| `TP-S21-001` / `TR-S21-001` | Test plan + **một** TR canonical, test theo luồng, ảnh/log nhúng | **TR-S21-001 3.0 PASS — QA sign-off** (19 AC Pass / 0 Fail / 0 Blocked / 1 N-A AC-S21-16); 0 Critical/High | `HANDOFF-S21-080`; evidence `S21-080_*`; 24 ảnh lịch sử 1.5/1.6 nhúng trong TR; reopen backend-only không UI mới |
| Guides 3 bộ | User guide (kèm ảnh nếu UI), deployment guide, developer guide đồng bộ + rule | **User guide N/A có lý do** (DES-UI 0.9.1, không UI mới); deployment guide/runbook + developer guide + `create_new_plugin_guide` đồng bộ scope mở lại; `check-docs` 0 error | `TASK-613/614/638`; guide `sprint_21_plugin_db_direct_access_user_guide.md` ghi lý do N/A; 24 ảnh lịch sử trong TR |
| `REV-S21-002` | PM DoD + closure + nghiệm thu khách hàng tách riêng | **CLOSED 5.0 — 2026-12-15**; nghiệm thu người dùng ghi nhận từ yêu cầu đóng Sprint; giới hạn scale/mTLS/O-R21-05 nêu rõ | `REV-S21-002` 5.0; `TR-S21-001` 3.0; work_log 2026-12-15 |

## 9. Danh mục ID và reservation

### 9.1. Tài liệu Sprint 21

| ID | File/reservation | Owner | Tình trạng |
| :--- | :--- | :--- | :--- |
| READ-S21-001 | `00_READING_GUIDE.md` | PM | Used |
| RAW-S21-001 | `01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md` | PM ghi nhận, BA chuẩn hóa | Used 0.2 |
| HANDOFF-S21-001 | `01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md` | PM | Used |
| ANL-S21-001 | `02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md` | BA | Used 0.1 |
| BENCH-S21-001 | `03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md` | BA | Used 0.1 |
| CONF-S21-001 | `04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md` | BA + người dùng | Used **1.4** — Reopened theo chỉ thị người dùng 2026-12-14 (đảo Q6/Q7; Q1–Q5/Q8–Q14/A1/A2/phần còn A3 giữ nguyên); không tự ký Approved |
| RAW-S21-002 / ANL-S21-002 / BENCH-S21-002 | `01_raw_notes/03_…`, `02_analysis/02_…`, `03_benchmarks/02_…` | PM/BA | Used 0.1 — nguồn và phân tích scope mở lại |
| ADR-S21-004 | `05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md` | Architect | Used **1.6** — Draft/Proposed; design-level qua `REV-S21-003` 1.5 PASS |
| REV-S21-003 | `09_review/05_REV-S21-003_independent_design_recheck.md` | Reviewer `sdlc-qa` | Used **1.5** — PASS re-check option (b) full typed query (0 finding) |
| HANDOFF-S21-002 | `05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md` | PM | Used 1.9 — Architect 0.6 delivered; S-23→005 |
| HANDOFF-S21-003 | `09_review/00_HANDOFF-S21-003_independent_reviewer_0_5.md` | PM | Used 1.0 — completed; REV 1.2 FAIL |
| HANDOFF-S21-004 | `05_solutions/05_HANDOFF-S21-004_architect_0_6_remediation.md` | PM | Used 1.2 — 0.6 delivered M-08/M-09 + S-24 |
| HANDOFF-S21-005 | `05_solutions/06_HANDOFF-S21-005_architect_0_7_s23_s24.md` | PM | Used 1.0 — Architect 0.7 delivered S-23/S-24 |
| HANDOFF-S21-006 | `09_review/01_HANDOFF-S21-006_independent_reviewer_0_6_0_7.md` | PM | Used 1.0 — completed; REV 1.3 PASS |
| HANDOFF-S21-009 | `05_solutions/07_HANDOFF-S21-009_architect_0_8_s25_s26.md` | PM | Used 1.0 — Architect 0.8 đang chạy S-26/S-25 |
| SOL-S21-001 | `05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md` | Architect | Used **1.0** — Design ready (`REV 1.6` PASS); A1 M-12 B, A2 TASK-627, A3 100% + infra |
| ADR-S21-001…003 | `05_solutions/02…04_ADR-S21-*` | Architect | Used ADR-001 **0.9** / ADR-002 **0.8** / ADR-003 **1.2** — Design ready (`REV 1.6` PASS) |
| DES-ARCH/DB/API/UI-S21-001 | `06_designs/**` | Architect | Used DES-ARCH **0.17** / DES-DB **0.16** / DES-API **1.8** / DES-UI **0.9.1** — Design ready READY (reviewer `REV-S21-003` 1.5 PASS) |
| TP-S21-001 | [01_TP-S21-001_plugin_direct_db_qa_plan.md](./08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md) | QA | Used **1.1** — 17 TC mới AC-S21-18/19/20 |
| TR-S21-001 | [02_TR-S21-001_plugin_direct_db_qa.md](./08_testing/02_TR-S21-001_plugin_direct_db_qa.md) | QA | Used **3.0** — PASS sign-off; canonical duy nhất; 19 AC Pass / 0 Fail / 1 N/A |
| HANDOFF-S21-080 | [00_HANDOFF-S21-080_qa_signoff.md](./08_testing/00_HANDOFF-S21-080_qa_signoff.md) | QA → PM | Used 1.0 — output chốt TR 3.0 |
| REV-S21-001 | [01_REV-S21-001_independent_design_review.md](./09_review/01_REV-S21-001_independent_design_review.md) | Reviewer `sdlc-qa` | Used **1.6** — PASS thiết kế scope cũ (lịch sử; scope mở lại dùng `REV-S21-003` 1.5) |
| REV-S21-002 | [02_REV-S21-002_pm_dod_gate.md](./09_review/02_REV-S21-002_pm_dod_gate.md) | PM | Used **5.0** — **CLOSED** 2026-12-15; PM DoD PASS + nghiệm thu người dùng ghi nhận; 0 Critical/High |
| HANDOFF-S21-023 | `07_items/00_HANDOFF-S21-023_architect_rev14_remediation.md` | PM | Used 1.0 — delivered DES 0.10/0.10/1.3 |
| HANDOFF-S21-025 | `09_review/03_HANDOFF-S21-025_reviewer_des_0_10.md` | PM | Used 1.0 — delivered REV 1.5 FAIL |
| HANDOFF-S21-026 | `07_items/00_HANDOFF-S21-026_cross_plugin_security_and_route_remediation.md` | PM | Used 1.0 — In Progress (M-10/M-11/M-13/S-33…S-35 + BUG-327) |
| HANDOFF-S21-027 | `05_solutions/08_HANDOFF-S21-027_architect_task625_direct_query_decision.md` | PM | Used 1.0 — Delivered (TASK-625 direction B) |
| HANDOFF-S21-028 | `05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md` | PM | Used 1.0 — Delivered (`SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES 0.12/0.12/1.4`) |
| HANDOFF-S21-029 | `09_review/04_HANDOFF-S21-029_reviewer_design_recheck.md` | PM | Used 1.0 — Delivered (`REV-S21-001` 1.6 **PASS**) |
| HANDOFF-S21-030 | `07_items/00_HANDOFF-S21-030_stage07_wave1.md` | PM | Used 1.1 — Delivered Wave 1 4/4 (`TASK-625` SDK, `TASK-627`, `TASK-624`, `REFACTOR-9`) |
| HANDOFF-S21-031 | `07_items/00_HANDOFF-S21-031_stage07_wave2.md` | PM | Used 1.1 — Delivered Wave 2 2/2 (`TASK-622` finish, `TASK-630`, T1 `625`/`626`, `catalog` S-30) |
| HANDOFF-S21-032 | `07_items/00_HANDOFF-S21-032_stage07_wave3.md` | PM | Used 1.1 — Delivered Wave 3 2/2 (`TASK-628` Infra 100%, T2 `625`/`626`, `TASK-623` `employee` S-30 finish) |
| HANDOFF-S21-033 | `07_items/00_HANDOFF-S21-033_stage07_wave4.md` | PM | Used 1.1 — Wave 4 2/2 (`W4-A` T3 finish 159/159 → 9/9 DIRECT; `W4-B` SDK client + E2E harness `TASK-629`) |
| HANDOFF-S21-034 | `07_items/00_HANDOFF-S21-034_stage07_wave5.md` | PM | Used 1.0 — Wave 5 (`W5-A` rollout 9/9/regression/retirement; `W5-B` guides `TASK-613/614`) |
| HANDOFF-S21-035 | `08_testing/00_HANDOFF-S21-035_qa_retest_1_5.md` | PM | Used 1.0 — QA retest `TR-S21-001` 1.5 |

### 9.2. Item toàn dự án — reservation

Mức cao nhất đã dùng trước Sprint 21: `FEAT-70`, `TASK-595`, `BUG-325`, `REFACTOR-6`. Sprint 21 reserve:

| Dải | Workstream dự kiến | Ghi chú |
| :--- | :--- | :--- |
| `FEAT-71`…`FEAT-74` | (1) Plugin DB access runtime/connection contract; (2) Tenant/credential/RLS isolation; (3) Schema/migration ownership; (4) Protocol retirement/compat + rule/docs | **Created 4 file** — 2026-12-08 |
| `TASK-596`…`TASK-630` | Task con theo từng FEAT, SDK/plugin migration, security hardening, Q13 proof gate/health, Q14 evidence, docs, DBA settings/provisioner bootstrap, form outbox/target consumer follow-up, DIRECT read/write/contract view PII migration, và hạ tầng/runtime 100% (`PgBouncer`/`MinIO`/`Vault`/`Replica`, plugin backup/health client & 3-container E2E, Prometheus/`PLATFORM_ACCESS`/schedulers) | **Created 35 file** — 2026-12-08/09/12 (mở rộng 628–630 cho phạm vi A3 100%) |
| `REFACTOR-7`…`REFACTOR-9` | Refactor plugin data client/manifest/migration tooling | **Created 3 file** — 2026-12-08 |
| `BUG-326`…`BUG-329` | Bug Sprint 21 | **Created 4 file** — BUG-326/327/328/329 đều **Resolved** (QA TR 1.6/3.0); 0 Critical/High mở |
| `BUG-326`…`BUG-340` | Bug phát sinh trong Sprint 21 | **BUG-326 Resolved** (High, QA retest 32/32 PASS 2026-12-09); **BUG-327 Resolved** (High, QA retest 1.4 PASS); cấp tăng dần, không tái sử dụng |

### 9.3. Reservation mở lại 2026-12-14 (scope mới — chỉ thị người dùng)

> **Dùng ID mới, không tái dùng ID cũ của scope 1.3.** Mức cao nhất thực tế đã kiểm chứng trong repo: `TASK-630`, `REFACTOR-9`, `BUG-329`. PM reserve:

| Dải | Mục đích (scope mở lại) | Trạng thái |
| :--- | :--- | :--- |
| `TASK-631`…`TASK-651` | Xóa REST cross-plugin + thay bằng gRPC/Kafka; chuyển data access sang Entity/Repository; primary/replica routing + read-after-write; scale-out proof; docs/guides; blocker Medium; scale rounds 2–4 | **21 file Created + Done** (TR-S21-001 3.0 / REV-S21-002 5.0); 6 file `TASK-642/647/648/649/650/651` tạo bổ sung khi đối soát closure từ reservation + handoff/TR (ghi rõ trong file + reservation 0.2) |
| `REFACTOR-10` | Refactor SDK data facade (bỏ `PluginSqlQuery`/string descriptor → typed repository), proto canonical | **Created + Done** (TR 3.0 / REV 5.0) |
| `BUG-330`… | Bug phát sinh khi mở lại (nếu có) | Reserved 2026-12-14 — **không phát sinh bug mới** (TR 3.0: 0 Critical/High; BUG-326…329 Resolved) |
| `ADR-S21-004` | ADR mới supersede ADR-003 phần protocol/rule + đảo Q6/Q7; entity/repository & primary/replica | **Created 1.6** — Draft/Proposed; design-level `REV-S21-003` 1.5 PASS |

Không tái sử dụng ID của Sprint 19/20 hoặc của scope cũ đã supersede. Không tạo TR thứ hai; `TR-S21-001` là canonical duy nhất (tăng version khi retest).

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

### 10.2. Quyết định Q13–Q14 (đã chốt 2026-12-08)

| Mã | Quyết định | Ràng buộc cho Architect/Reviewer |
| :--- | :--- | :--- |
| Q13 | **Plugin tự lo backup/restore/health** schema/DB của mình; Core chỉ cấp hạ tầng. | Core **backup proof gate** trước DROP/ALTER schema/gỡ plugin (tenant scope, checksum, thời điểm; thiếu → fail-closed); Core audit metadata, không sở hữu nội dung backup; plugin dùng role/schema được cấp, **không superuser**; residual risk + cảnh báo/trách nhiệm hỗ trợ. |
| Q14 | **E2E + chứng minh bảo mật runtime**; QA trên PostgreSQL/Redis thật + script cross-tenant/plugin, DDL denial, không leak credential; một `TR-S21-001` canonical có ảnh. | Bổ sung AC-S21-17/verification matrix; Q14 là chuẩn bước 08, chưa phải bằng chứng hiện tại. |

Không suy diễn thêm ngoài quyết định; thay đổi scope/AC phải có xác nhận mới. Q13 residual risk đã được chấp nhận, không được dùng residual risk để bỏ proof gate.

### 10.3. PM đối soát Architect 0.1 (2026-12-08)

Architect đã bàn giao đủ `SOL-S21-001`, `ADR-S21-001…003`, `DES-ARCH/DB/API/UI-S21-001` ở trạng thái **Draft/Proposed 0.1**, tự ghi `Self-reviewed`, chưa `Approved`/`Design ready`. PM đối soát tài liệu và baseline code; **Design ready chưa đạt** vì còn các mục Must-fix sau:

| Mã | Mức | Vấn đề | Bằng chứng | Yêu cầu trước Design ready |
| :--- | :--- | :--- | :--- | :--- |
| R-S21-D01 | **Must-fix** | `openerp_platform` được thiết kế `BYPASSRLS`, trái baseline Sprint 19 đang chạy `NOBYPASSRLS`. | DES-DB §5.1/§8; [03-create-runtime-roles.sql](../../../docker/postgres/init/03-create-runtime-roles.sql); IMP-S19-001 C9. | Giữ `NOBYPASSRLS`; platform đọc/ghi qua policy tên hoặc GUC tenant tường minh + audit; không mở bypass trần. |
| R-S21-D02 | **Must-fix** | Không có role nào có `CREATEROLE`/`pg_signal_backend` để `CREATE/ALTER/DROP ROLE` và terminate backend như DES-DB §5.3/§12 yêu cầu; `openerp_app` và `openerp_migrator` đều `NOCREATEROLE`. | DES-DB §5.1/§5.3/§12; V10.0.0; docker init. | Định nghĩa role control-plane riêng (NOLOGIN, `CREATEROLE`, `pg_signal_backend`, chỉ dùng qua datasource/SET LOCAL ROLE có audit), hoặc Vault dynamic role; không cấp `CREATEROLE` cho `openerp_app`. |
| R-S21-D03 | **Must-fix** | Contract view trong schema producer do `openerp_meta` sở hữu nhưng DES-DB mới ghi quy tắc §7.1 dòng 586, **chưa có SQL grant cụ thể** `USAGE`/`CREATE` schema producer và `SELECT` bảng nguồn cho `openerp_meta`; `CREATE VIEW`/`ALTER VIEW OWNER` sẽ fail. | DES-DB §7.1–§7.2; ADR-001 §2.6. | Bổ sung SQL provisioning tối thiểu (tạo view bằng owner/migrator hoặc `CREATE` tạm rồi revoke), grant cột nguồn, preflight fail-closed. |
| R-S21-D04 | **Must-fix** | Grant contract view đang trỏ role login `pdb_<...>_<gen8>`; sau rotation 15 phút generation mới mất grant, cross-plugin read gãy. | DES-DB §7.2–§7.3; ADR-002 §2.6. | Grant cho role ổn định của consumer (`<schema>_app` hoặc role contract reader), không grant trực tiếp role generation; test rotation + cross-plugin. |

**Should-fix (không chặn Design ready nhưng phải chốt trước code):**

| Mã | Mức | Vấn đề | Yêu cầu |
| :--- | :--- | :--- | :--- |
| R-S21-D05 | Medium | `openerp_meta BYPASSRLS` không cần cho 3 bảng Core scope (chưa RLS) và bảng plugin (chưa RLS), trái tinh thần "không BYPASSRLS". | Giữ `NOLOGIN`, bỏ `BYPASSRLS`; nếu giữ phải là ngoại lệ có tên, người dùng duyệt, audit + risk score. |
| R-S21-D06 | Medium | `purpose=READ_ONLY` vẫn nhận role DML; plugin độc hại vẫn ghi được. | API 0.1 đã ghi rõ đây là gợi ý SDK, **không phải ranh giới bảo mật**; PM chấp nhận điều kiện này, không dùng `READ_ONLY` làm kiểm soát. Đóng sau khi Developer không dựa vào purpose để chặn ghi. |
| R-S21-D07 | Medium | `log_statement='all'` + SQL tự do có thể ghi literal/PII vào log; `log_parameter_max_length=0` chỉ bảo vệ bind param. | Ghi residual risk, yêu cầu parameterized SQL, redaction/retention; QA kiểm log không có secret/PII. |
| R-S21-D08 | Low | Unique index policy global dùng cột `plugin_key` nullable, không chặn nhiều default toàn cục. | Dùng partial unique index `WHERE tenant_id IS NULL AND plugin_key IS NULL` hoặc cột khóa hằng; test. |

Các mục trên là **PM review**, không phải QA sign-off; Architect phải cập nhật tài liệu (không sửa `AGENTS.md`/rules) và PM đối soát lại trước khi chuyển Design ready.

### 10.4. PM đối soát Architect 0.2 (2026-12-08)

Architect đã cập nhật toàn bộ `SOL/ADR/DES` lên **0.2** và xử lý đủ 8 mục PM nêu tại §10.3:

| Mã | Nội dung 0.1 | Cách xử lý 0.2 | PM xác nhận |
| :--- | :--- | :--- | :--- |
| R-S21-D01 | `openerp_platform BYPASSRLS` trái baseline | `openerp_platform` → `NOBYPASSRLS`; policy tên cho đúng bảng; remediation `ALTER ROLE ... NOBYPASSRLS`; `openerp_meta` cũng bỏ `BYPASSRLS`. | **Resolved** — DES-DB §5.1/§8; đúng baseline Sprint 19. |
| R-S21-D02 | Thiếu role `CREATEROLE`/`pg_signal_backend` | Thêm `openerp_control` (`NOLOGIN`, `CREATEROLE`, `pg_signal_backend`); `openerp_app` là member `INHERIT FALSE, SET TRUE`; dùng `SET LOCAL ROLE` trong transaction ngắn + audit; DBA/bootstrap tạo role; fail-closed nếu thiếu. | **Resolved** — DES-DB §5.1/§5.3; residual `openerp_app` membership được ghi nhận, cần giới hạn network/credential + audit alert. |
| R-S21-D03 | Thiếu SQL grant owner contract view | Thêm §7.5: preflight fail-closed, `USAGE`/`CREATE` tạm + `SELECT` cột nguồn (gồm `tenant_id`) cho `openerp_meta`, tạo view bằng owner, revoke `CREATE`, grant consumer, audit; xử lý `DROP/CREATE` khi đổi cột. | **Resolved** — DES-DB §7.5; đủ SQL để Developer triển khai. |
| R-S21-D04 | Grant contract view theo generation `pdb_*` | Chuyển toàn bộ grant sang role ổn định `<consumer_schema>_app`; generation chỉ nhận membership; test rotation 3 generation + revoke contract. | **Resolved** — DES-DB §7.1–§7.5; không còn grant trực tiếp generation. |
| R-S21-D05 | `openerp_meta BYPASSRLS` không cần | Bỏ `BYPASSRLS`; policy chỉ tạo nếu bảng đã bật RLS; nếu chưa RLS chỉ grant cột. | **Resolved**. |
| R-S21-D06 | `READ_ONLY` không được DB enforce | API ghi rõ là gợi ý SDK, không phải ranh giới bảo mật; role vẫn DML. | **Resolved (accepted condition)** — Developer không dùng `purpose` để chặn ghi. |
| R-S21-D07 | Log literal/PII | 0.4 dùng `log_statement='all'` cho role direct (giá trị hợp lệ), `log_parameter_max_length=0`, `log_min_duration_statement=-1`; GUC SUSET do DBA set; ghi residual literal/PII + che/retention log. | **Resolved (accepted residual)** — DES-DB §14; QA phải quét log trong `TR-S21-001`. |
| R-S21-D08 | Unique policy global nullable | 3 partial unique index: `(NULL,NULL)`, `(NULL,plugin)`, tenant default; test. | **Resolved** — DES-DB §3.4. |

**Kết luận PM 0.2:** 0 Must-fix mở; 0 Should-fix mở (D06 accepted condition). Tài liệu đủ để chuyển **reviewer kỹ thuật độc lập**. **Design ready vẫn Pending** vì chưa có reviewer độc lập và Architect chưa cập nhật Q13/Q14 (0.3); PM không tự tuyên bố Design ready/Approved.

**Điều kiện kèm theo (không chặn review):** baseline `docker-compose`/on-prem dùng **PostgreSQL 16**, đáp ứng `INHERIT FALSE, SET TRUE`/`pg_auth_members.set_option`; deployment cũ hơn phải nâng cấp. DBA/bootstrap phải tạo `openerp_control` và cấp `pg_signal_backend`/admin option; `openerp_app` membership `openerp_control` là residual risk cần audit alert; PgBouncer transaction pooling không dùng được với `session_user` (phải direct endpoint hoặc session pooling).

### 10.5. Reviewer độc lập `REV-S21-001` 1.0 — FAIL (2026-12-08)

Reviewer chạy baseline 0.2 trên PostgreSQL 16.16 thật (database disposable `s21_review_db`), đọc 0.3 khi xuất hiện giữa review. Kết quả: **FAIL**, Design ready chưa đạt. Các nhóm **PASS**: provisioning contract view §7.5 (preflight fail-closed, view owner, revoke CREATE, grant consumer ổn định, audit row); role attributes `NOBYPASSRLS`; `openerp_control` tạo generation/terminate backend; cô lập tenant/plugin + GUC spoof; DDL denial; rotation grant ổn định. Các nhóm **Blocked/Not Run**: PgBouncer, API runtime, Q13/Q14 0.3, DEDICATED DB/replica/Kafka.

**5 Must-fix (High):**

| Mã | Vấn đề | Bằng chứng | Yêu cầu Architect 0.4 |
| :--- | :--- | :--- | :--- |
| M-01 | `log_statement='ddl,mod'` không hợp lệ (chỉ nhận `none|ddl|mod|all`). | `evidence/02c_dba_log_settings_output.log` | Đổi giá trị hợp lệ; nếu cần DDL+mod dùng `pgaudit`/`all` + redaction/retention; sửa DES-DB §5.3/§14 + ADR-002 §2.10. |
| M-02 | `openerp_control` `NOSUPERUSER` không set được các GUC SUSET (`log_statement`, `log_parameter_max_length`, `log_min_duration_statement`). | `evidence/02_create_pdb_g1_output.log`; `pg_settings` | Tách bước DBA/superuser set SUSET khỏi control-plane; chỉ control các tham số user-settable; ghi rõ runbook/fail-closed. |
| M-03 | `ALTER ROLE ... SET search_path = 'schema, pg_catalog'` biến cả chuỗi thành một schema name; unqualified SQL lỗi. | `evidence/18_search_path_defect.log`; `08_search_path_fix_output.log` | Bỏ quote bao quanh danh sách; test unqualified SELECT/INSERT; áp dụng cho `pdb_*`, `pbk_*`, `prs_*`. |
| M-04 | Thiếu grant sequence cho `core_meta.plugin_db_audit` (`bigserial`); audit insert fail. | `evidence/15_app_rls_and_audit_output.log`; `16_...` | Bổ sung `GRANT USAGE, SELECT ON SEQUENCE` cho `openerp_app`/`openerp_migrator`; test append-only. |
| M-05 | `openerp_migrator` là `NOLOGIN` nhưng §7.5 yêu cầu “connection `openerp_migrator`”; không có login identity cho provisioning/migration. | `evidence/21_role_attributes.log` | Định nghĩa login provisioning riêng (member `openerp_migrator` `SET TRUE`, audit) hoặc ghi rõ DBA/superuser chạy; bỏ câu “connection `openerp_migrator`” nếu giữ NOLOGIN. |

**Should-fix:** S-01 preflight/bootstrap ordering; S-02 `USAGE public`/`TEMP` residual; S-03 PgBouncer Blocked; S-04 Q13/Q14 0.3 chưa review; S-05 `openerp_app`→`openerp_control` residual; S-06 `openerp_migrator`→`openerp_meta`; S-07 log PII; S-08 Q13 role backup/restore chưa test; S-09 DEDICATED DB; S-10 platform policy.

**Kết luận PM:** `REV-S21-001` **FAIL 1.0**, không công nhận Design ready. Q13/Q14 0.3 mới có tài liệu, **chưa được reviewer test**. PM giao Architect 0.4 sửa M-01…M-05 + review Q13/Q14/S-01…S-03/S-08, sau đó reviewer re-check; chỉ PASS mới Design ready.

### 10.6. Architect 0.4 đã bàn giao — reviewer re-check đang chạy (2026-12-08)

Architect đã cập nhật **SOL/ADR-001…003/DES-ARCH/DB/API/UI 0.4** (Self-reviewed, Draft/Proposed; UI N/A). PM đối soát sơ bộ xác nhận các điểm chính:

| Mã | Trạng thái PM sơ bộ | Vị trí 0.4 |
| :--- | :--- | :--- |
| M-01 | Đã bỏ `'ddl,mod'`; dùng `all` cho `pdb_*`/`pbk_*`/`prs_*`, `ddl` cho `openerp_provisioner`; pgaudit dùng `read,write,ddl,role` | ADR-002 §2.10; DES-DB §5.3/§14; DES-ARCH §5.2 |
| M-02 | DBA/superuser bootstrap + DBA settings job; control chỉ set GUC user-settable; role `PENDING`/`NOLOGIN` → `APPLIED` → `LOGIN`, quá deadline fail-closed | DES-DB §5.1/§5.3/§5.6/§12; DES-ARCH §5.2; ADR-002 §2.10 |
| M-03 | Bỏ quote cả danh sách `search_path`; test unqualified SELECT/INSERT cho `pdb_*`/`pbk_*`/`prs_*` | DES-DB §5.3/§5.6/§13; ADR-002 §2.5 |
| M-04 | `GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq`; audit append-only | DES-DB §5.5/§13; ADR-002 V-S21-52 |
| M-05 | Login role `openerp_provisioner` (member `openerp_migrator` `INHERIT FALSE, SET TRUE`); `openerp_migrator`/`openerp_control`/`openerp_meta` vẫn `NOLOGIN`; preflight fail-closed | DES-DB §5.1/§7.5/§9.3/§12; ADR-002 §2.1/§2.9; ADR-003 §2.1 |
| Q13/Q14 | Backup/restore/health + proof gate/role `pbk_*`/`prs_*`/`<schema>_owner`; matrix Q13-01…16; Q14 vẫn là bước 08 | DES-DB §11/§13.1; SOL §12.1.1–12.1.3; ADR-002 §2.11 |

**PM chưa tuyên bố Design ready.** Reviewer độc lập đang re-check 0.4 trên PostgreSQL thật, gồm M-01…M-05, Q13/Q14, PgBouncer/API limitations; nếu PASS và PM kiểm gate mới chuyển Design ready. Các Should-fix còn mở theo reviewer 1.0 (S-01…S-10) phải được xác nhận đóng hoặc accepted residual trong báo cáo re-review.

### 10.7. Reviewer `REV-S21-001` 1.1 — FAIL (M-06/M-07), 2026-12-08

Reviewer độc lập đã re-check 0.4 trên PostgreSQL 16.16 thật (`s21_review_r2`, role `s21r2_*`; không dùng `openerp_dev`). Kết quả:

- **M-01…M-05: Fixed** có evidence runtime: `log_statement` hợp lệ; control chỉ set GUC user-settable; `search_path` unquoted; grant sequence audit; `openerp_provisioner` login + chain migration; `openerp_migrator`/`openerp_control`/`openerp_meta` vẫn `NOLOGIN`.
- **Q13 proof gate cơ bản:** PASS cho thiếu/stale/mismatch/unverifiable/expired/sai tenant/schema; `pbk_*` `pg_dump` SELECT-only, `prs_*` least privilege, health RLS/spoof, audit metadata/không content, isolation/rotation PASS.
- **M-06 High:** lệnh `pg_restore --clean --if-exists ...` trong DES-DB §11.3 fail `permission denied for database` khi `prs_*` tạo lại schema; workaround pre-create schema + `--schema=...` (không `--clean`) chạy được 4 row, production fingerprint không đổi. Phải sửa DES-DB/ADR-002/runbook và test lại.
- **M-07 High:** `op_assert_backup_proof` chỉ kiểm format metadata; row giả `status=VERIFIED`, checksum 64 hex, `verified_at`/`verification_method` nhưng artifact/key/location không tồn tại vẫn được gate trả `backup_id` và cho phép `DROP SCHEMA`. Phải xác minh artifact/checksum/key tại gate hoặc cấp contract/residual rõ ràng; thêm test âm.
- **Should-fix:** S-11 PgBouncer Blocked; S-12 API runtime Not Run; S-13 `VALID UNTIL` chỉ chặn scram, local trust bypass; S-14 DEDICATED/replica/Kafka/9-plugin Not Run; S-15 provisioner `search_path` còn public; S-16 version/index drift; S-17 audit migration phải ghi bằng migrator/app; S-18 retention CHECK; S-19 log PII; S-20 platform audit; S-21 pg_dump tool/version; S-22 dev credential baseline trong body 1.0 lịch sử.
- **Q14:** chưa có TR/E2E/ảnh; không phải bằng chứng hiện tại.
- **Kết luận:** `REV-S21-001` **FAIL 1.1**; Design ready **NOT READY**. PM giao Architect **0.5** sửa M-06/M-07 + rà S-11…S-22; reviewer re-check; chỉ PASS + PM gate mới cấp item/code.

### 10.8. Architect 0.5 đã bàn giao — reviewer độc lập re-check 0.5 (2026-12-08)

Architect đã bàn giao **SOL/ADR-001/ADR-002/ADR-003/DES-ARCH/DES-DB/DES-API/DES-UI 0.5** (DES-UI 0.5 N/A), tự ghi `Self-reviewed`. PM đối soát sơ bộ:

| Mã | Trạng thái PM sơ bộ | Vị trí 0.5 |
| :--- | :--- | :--- |
| M-06 | **Đã sửa thiết kế** — drill/production chỉ trên DB/schema pre-provisioned; `prs_*` không tạo DB/schema; drill `pg_restore --schema` không `--clean`; production `--clean --if-exists` kèm `--schema`; preflight owner/CONNECT fail-closed. | DES-DB §5.6/§11.3/§13; ADR-002 §2.11.2; ADR-003 §2.1; DES-ARCH §6.4; DES-API §11; test M06-01…05 |
| M-07 | **Đã sửa thiết kế** — `openerp_verifier` HEAD artifact/manifest/size/checksum/key; attestation token 256-bit one-time TTL 60–900s đúng scope/operation; gate 5 tham số bắt token; metadata giả không qua; test metadata mutation/key revoke. | DES-DB §3.11–3.12/§4.4–4.5/§11.4; ADR-002 §2.11.3; DES-API §10; test M07-01…10 |
| S-11…S-22 | **Có disposition** — fixed/accepted residual/Blocked/Not Run; PgBouncer/API/DEDICATED/replica/Kafka/9-plugin/in-process vẫn `Blocked`/`Not Run`, không PASS. | SOL §12.1.4; DES-DB §13.1; ADR-002 §6; DES-ARCH §15 |

**PM chưa tuyên bố Design ready.** Reviewer độc lập `sdlc-qa` đang re-check 0.5 trên PostgreSQL 16.16 thật theo [HANDOFF-S21-003](./09_review/00_HANDOFF-S21-003_independent_reviewer_0_5.md); chỉ khi reviewer **PASS** và PM kiểm gate mới chuyển Design ready, cấp item `FEAT-71…74`/`TASK-596…620`/`REFACTOR-7…9` và giao Developer. Trước đó **không code/item**.

### 10.9. Reviewer `REV-S21-001` 1.2 — FAIL (M-08/M-09), Architect 0.6 (2026-12-08)

Reviewer độc lập hoàn tất `REV-S21-001` 1.2 trên PostgreSQL 16.16 thật (`s21_review_r3`, role `s21r3_*`; evidence `09_review/evidence_rev_1_2/`). **Verdict FAIL trên 0.5**; không phải QA sign-off/Design ready.

| Hạng mục | Kết quả thực tế | Đánh giá |
| :--- | :--- | :--- |
| M-06 drill pre-provisioned `pg_restore --schema` no `--clean` | exit 0; 4 row; fingerprint production unchanged; `prs_*` không `CREATE DATABASE`/`SCHEMA`; preflight fail-closed | **PASS phần drill/M-06** |
| **M-08** production restore có contract view `api_*_v` phụ thuộc | exit 1 `cannot drop table ... depend on it` + `already exists`; bảng cũ không thay; **5 row** (1 stale + 4) dù command fail | **FAIL High** |
| **M-09** object owner sau restore + cleanup `DROP ROLE prs_*` | object thuộc `prs_*`; `DROP ROLE` rc 1 kể cả sau `REVOKE ALL ON DATABASE` | **FAIL High** |
| **S-23** verifier `INSERT` audit | thiếu `USAGE` sequence `plugin_db_audit_id_seq`; `VERIFIER_ROLE_USED` fail | **Should-fix** |
| **S-24** preflight DB thiếu | `has_database_privilege` raise `ERROR: database ... does not exist` (SQLSTATE `3D000`), không trả `f`; caller phải catch/map `_DRILL_UNAVAILABLE` | **Should-fix** |
| M-07 proof gate | fake metadata/checksum/key/location bị chặn; token required/expired/consumed/mismatch; mutation/key revoke/fingerprint/stale/retention đúng | **Fixed** (harness lỗi `docker exec -i` đã sửa, không phải lỗi thiết kế) |
| Regression 72/72 | role/NOBYPASSRLS, provisioner chain, contract view, cross-tenant/plugin, GUC spoof, DDL denial, rotation/revoke, audit | **PASS** (trừ S-23) |
| PgBouncer/API runtime/Q14 | PgBouncer Blocked; API/v11 code chưa có nên Not Run; Q14 chưa có TR | **Blocked/Not Run** |

**Nguyên nhân M-08/M-09:** `pg_restore --no-owner` thiếu `--role=<schema>_owner` tạo object thuộc `prs_*`; contract view `api_*_v` phụ thuộc bảng bị `--exclude-table` khỏi dump nhưng không được Core drop/reprovision trước restore; `--clean` fail giữa chừng và ghi thêm row.

**Hành động PM:** giữ **Design ready NOT READY**; mở rộng [HANDOFF-S21-004](./05_solutions/05_HANDOFF-S21-004_architect_0_6_remediation.md) **1.1** cho Architect **0.6**: `--role=<schema>_owner` (drill + production), `--single-transaction`/`--exit-on-error` nếu phù hợp, preflight owner/`CREATE`/`CONNECT` + SQLSTATE `3D000`, drop/reprovision contract view + re-grant ACL, **S-23** sequence grant verifier, **S-24** mapping lỗi; test lại PostgreSQL 16.16 có contract view/owner/drop role. Sau 0.6 phải có reviewer re-check 0.6 (REV 1.3) PASS + PM gate mới cấp item/code.

### 10.10. PM Design ready gate — READY (2026-12-08)

`REV-S21-001` **1.3 PASS** trên baseline 0.6+0.7, PostgreSQL 16.16 thật: **0 Critical/High mở**; M-08 production restore có contract view exit 0/4 row/schema OID unchanged/view reprovision/re-grant; M-09 object owner `<schema>_owner` + `DROP ROLE prs_*` rc=0; S-23 verifier sequence+policy `INSERT ... RETURNING id` rc=0; S-24 catalog-first/`3D000` → `_DRILL_UNAVAILABLE`; M-06/M-07 không tái phát; regression 72/72; `check-docs` exit 0. Should-fix **S-25 Low** và **S-26 Medium** đã được Architect **0.8** đóng: 3 action `RESTORE_CONTRACT_VIEW_*` first-class trong CHECK/enum, `action varchar(64)`, migration idempotent, test PG16.16 `06_designs/db/evidence_0_8/`; Developer phải cập nhật V11.0.0/enum theo 0.8.

**Quyết định PM:** **Design ready READY** — đủ điều kiện cấp item và giao Developer/QA. Nguồn: REV 1.3; HANDOFF-S21-004 1.2; HANDOFF-S21-005 1.0; HANDOFF-S21-006 1.0; DES-DB 0.7; DES-ARCH/API 0.6; ADR-002 0.7; CONF 1.1. Đã tạo **32 item**: `FEAT-71…74`, `TASK-596…620`, `REFACTOR-7…9`. Không tuyên bố QA Pass/DoD/Closure; Q14/TR vẫn bước 08.

### 10.11. PM decisions — implementation deviations (2026-12-08)

| Mã | Nội dung | Quyết định PM | Owner/backlog |
| :--- | :--- | :--- | :--- |
| D-11 | Dev B dùng `health` object `PluginDbHealthSummary` thay vì scalar `"UP"` trong ví dụ DES-API §9 | **Accept** — Q13 yêu cầu health aggregate; object đúng ngữ nghĩa; Architect sync DES-API ở bump kế tiếp | Architect; docs |
| D-12 | Dev B thêm 3 success code `PLUGIN_DB_HEALTH_LIST_SUCCESS`/`_BACKUP_LIST_SUCCESS`/`_RESTORE_RUN_LIST_SUCCESS` cho platform list | **Accept additive** — không đổi 4 khuôn mẫu; Architect bổ sung DES-API/i18n khi bump | Architect; docs |
| D-13 | Dev A giữ toàn bộ bảng backup/restore/health/key/attestation trong `V11.0.0` thay vì tách `V11.0.3` | **Accept** — một migration control plane idempotent; Package G dùng bảng hiện có, không tạo lại; ghi rõ trong TASK-608 | Developer; TASK-608 |
| D-14 | Dev A dùng unique index `(tenant_id)` cho default policy thay vì `((1))` | **Accept** — đúng multi-tenant; DES-DB comment đã ghi | Developer; TASK-601 |
| D-15 | `TenantPluginStatus` chưa có `RESTORING` | **Accept tạm** — lifecycle dùng trạng thái hiện có + `DEGRADED`/audit; nếu cần thêm enum phải migration + item riêng | Developer; TASK-608 |
| D-16 | SDK chọn mode theo config `plugin.data.mode` + kill switch, chưa theo `TenantContext.dataAccessMode` per request | **Accept cho Sprint 21** — config tĩnh/tenant rollout đủ AC-S21-13; per-request mode là enhancement, backlog sau QA | Developer; REFACTOR-7/TASK-611 |
| D-17 | Manifest chưa có `cross_plugin_reads`/`contract_views`; allowlist contract hiện code-owned | **Accept tạm** — REFACTOR-8/backlog; QA kiểm allowlist code + contract view; manifest 2.1 trước khi mở rộng | Developer; REFACTOR-8 |
| D-18 | S-26 TS enum chưa có (frontend 0 consumer; DES-UI N/A) | **Accept N/A** — Sprint 21 không có UI/frontend consumer; nếu phát sinh UI phải thêm enum trước | PM/Architect; backlog |
| D-19 | `pg_dump --exclude-table='api_*_v'` không loại VIEW khỏi TOC trên PG16.16 (TASK-608) | **Fixed runbook** — deployment guide bổ sung bước `pg_restore --list` + lọc TOC + `-L toc.filtered.list`; QA phải kiểm TOC không có view trước restore | Developer/QA; TASK-614/618 |

Các deviation này không đổi scope/AC/Q1–Q14; QA phải kiểm trong TR canonical.

### 10.12. TASK-615 — Rule amendment #24/§2.7 đã được duyệt và áp dụng (2026-12-08)

- **Nguồn duyệt:** người dùng dự án duyệt nguyên văn mục 2.4.2 (`AGENTS.md` #24) và 2.4.3 (`agent_architect.md` §2.7) của `ADR-S21-003`, phiên làm việc chính ngày 2026-12-08; PM ghi nhận và thực thi.
- **Đã cập nhật:** `AGENTS.md` điều cấm #24; `.agents/rules/agent_architect.md` §2.7 — đúng nguyên văn, không thêm/bớt nghĩa.
- **ADR:** `ADR-S21-003` **0.9 Accepted/Approved**, §2.4.4 nguồn duyệt/hiệu lực; rollback rule giữ nguyên.
- **Item:** `TASK-615` **Done**; `check-docs` exit 0.
- **Bổ sung 1.0:** ADR-S21-003 1.0 §2.2.4 + DES-API 1.0 §3.1 chốt service JWT/mTLS cho `/cross-plugin-writes`, bỏ fanout/header identity; hotfix BUG-326 đang được triển khai/QA retest.
- **PM DoD:** ghi TASK-615 vào biên bản với nguồn/baseline/người quyết định; không thay QA/khách hàng.

### 10.13. QA `TR-S21-001` 1.2 và PM DoD `REV-S21-002` 1.1 — NOT PASS (2026-12-08)

- **QA verdict:** **FAIL — Blocked**, không sign-off. 227 lượt test PASS (202 unique: 154 lần đầu + 57 R3 + 16 migration lifecycle), 3 bộ SQL assertion PASS, 7 flow (5 Pass/2 Blocked), browser desktop 1440×900 + mobile 390×844 0 page error; **9 AC Pass / 7 AC Blocked / 1 N/A** (AC-S21-16 N/A theo DES-UI).
- **Bug High:** [BUG-326](./07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md) — `/api/v1/internal/cross-plugin-writes` tin shared fanout token + `X-Tenant-Id`/`X-Plugin-Key`, cho phép plugin container giả tenant/plugin nguồn; chưa fix.
- **AC Blocked:** AC-S21-04 (3 luồng contract view thực tế), AC-S21-06 (upgrade/rollback + backup plugin E2E), AC-S21-09/12 (metric/alert, Core-read log sink/PLATFORM_ACCESS), AC-S21-11/14 (plugin-side health/backup runtime), AC-S21-13 (9 plugin DIRECT/shadow + bỏ gRPC/Proxy).
- **Item High-scope còn Blocked:** TASK-611 (runtime 9 plugin), TASK-609/612 phần runtime; TASK-621 mới tạo cho form outbox producer/target consumer.
- **PM DoD:** [REV-S21-002](./09_review/02_REV-S21-002_pm_dod_gate.md) 1.1 **NOT PASS**; Sprint 21 **chưa đóng**, không commit/push, không thay QA/khách hàng.
- **Thứ tự xử lý:** BUG-326 auth cross-plugin write → TASK-621 form outbox/target consumer → TASK-611/609/612 runtime control plane/9 plugin → QA retest cùng `TR-S21-001` tăng version → PM chạy lại DoD.

### 10.14. Chốt Design Ready = READY (100% Phạm Vi Sprint 21, 2026-12-12)

- **Nguồn quyết định người dùng (`CONF-S21-001` 1.3, `AskUserQuestion` 2026-12-12):**
  - **A1 (`M-12` Phương án B):** `ack-timeout` `1800s` > retry/DLQ `~1055s` + startup fail-closed check; giữ 4 trạng thái status (không `LATE_APPLIED`, không tự `FAILED -> OK`); xử lý ngoại lệ qua ops replay kiểm tra inbox + audit + alert, chấp nhận narrow residual `R-S21-19`.
  - **A2 (`TASK-627` PII Contract Views):** mở 10 contract views `api_*_v` (gồm `api_employee_profile_v` 32 cột allowlist & `api_form_response_v` 11 cột gồm `responder_email`, `api_catalog_type_v`/`api_catalog_item_v` `TENANT_OR_SYSTEM`, `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`, `api_form_file_v`) với `DROP VIEW + CREATE VIEW`, `security_barrier=true`, `op_plugin_tenant()` và grant cho `<consumer_schema>_app`.
  - **A3 (100% phạm vi Sprint 21):** bao gồm target legacy `POST /api/v1/internal/entity-write` (`S-30` cho `T21-08` `PROXY` rollback trước retire `410`) và đầy đủ hạ tầng/runtime (`PgBouncer` `session` + `auth_query` cổng `6432`, `MinIO` S3 adapter, `VaultSecretStore` KV v2, `postgres-replica` `5433` + `DEDICATED`, `Prometheus` metrics/alerts, plugin health/backup/restore client, `PLATFORM_ACCESS` audit & log sink, E2E 3 container `T21-11`).
- **Tài liệu thiết kế đã hoàn thiện & đối soát:** `SOL-S21-001` **1.0**, `ADR-S21-001` **0.9**, `ADR-S21-003` **1.2**, `DES-ARCH-S21-001` **0.12**, `DES-DB-S21-001` **0.12**, `DES-API-S21-001` **1.4** (đóng `M-12 B`, `TASK-625` hướng B, `TASK-627`, `M-14`, `S-30`, `S-33` TTL max 60s, `S-34`, `S-35` gate `isForbidden` trước `asset=true` + chặn `aud=plugin-dispatch`, `OBS-05/06` `CrossPluginWritePayloadKey`).
- **Reviewer độc lập (`REV-S21-001` 1.6):** **PASS** ở mức thiết kế (**0 Critical**, **0 High**, **0 Medium**, **4 Low** `S-36`..`S-39`). PM đã đưa `S-36`/`S-39` vào `TASK-628` (`FILESYSTEM`, `openerp.plugin.db.restore.drill.database`, `docker/postgres/init/**`) và `S-37`/`S-38` vào `TASK-627` (`op_plugin_tenant() IS NOT NULL` cho `TENANT_OR_SYSTEM`, underscore `CONTRACT_PATTERN` trong `plugin.json`).
- **Quyết định PM Gate:** chốt **Design ready = READY** cho gói **44 item** (`FEAT-71…74`, `TASK-596…630`, `REFACTOR-7…9`, `BUG-326/327 Resolved`), mở Chặng 07–08 triển khai & QA retest trên `TR-S21-001` canonical.

### 10.15. PM decision D-20 — Legacy S-30 endpoint phải plugin-scoped (2026-12-14)

`W5-A` build on-prem in-process bundle FAIL `POST /api/v1/internal/entity-write is declared by` cả `EmployeeLegacyEntityWriteResource` và `CatalogLegacyEntityWriteResource`. Container-per-plugin không lộ vì mỗi plugin một JVM; SINGLE_COMPANY in-process nạp cả 9 plugin vào một JVM nên Quarkus từ chối endpoint trùng. Đây là blocker `AC-S21-13`/`TASK-612`/`TASK-623`.

**Quyết định PM D-20 (trong phạm vi S-30 đã duyệt):**

| Hạng mục | Quyết định |
| :--- | :--- |
| Endpoint target legacy | `POST /api/v1/{pluginKey}/internal/entity-write` cho `employee`/`catalog` (plugin-scoped, không trùng template) |
| Core proxy | `POST /api/v1/internal/entity-write/{pluginId}` giữ nguyên (public API), forward nội bộ tới `/api/v1/{pluginId}/internal/entity-write` |
| Gate M-10 | Chặn từ ngoài cả `/api/v1/internal/entity-write` và pattern `/api/v1/*/internal/entity-write` (`403 PLUGIN_RUNTIME_PATH_FORBIDDEN`); chỉ Core dispatch được gọi |
| Không đổi | 410 `ENTITY_WRITE_PROXY_RETIRED`, idempotency inbox, service token, M-11, AC/S-30 |
| Hệ quả docs/test | Cập nhật deployment runbook §13.2, developer guide, harness T21 bước retired direct; test Core proxy/gate/plugin |

Owner: `sdlc-developer`; item `TASK-623`; log `S21-036_00_legacy_path_fix.log`. Không thay QA/DoD.

### 10.16. PM decision D-21 — Inbox manifest system columns + Core legacy dispatch (2026-12-14)

`W4-B` T21 3-container FAIL `column t.id does not exist` khi employee đọc `employee.cross_plugin_inbox.get`: bảng inbox tạo ở `V1.2.1` không có cột hệ thống `id`/`created_at` mà `PluginManifest` chèn vào mọi entity và `PluginQueryCompiler` dùng `ORDER BY` khóa chính. Đồng thời D-20 khiến Core proxy gọi `forward()` (public gate) nên bị `PLUGIN_RUNTIME_PATH_FORBIDDEN`.

**Quyết định PM D-21 (trong phạm vi S-30/TASK-623 đã duyệt):**

| Hạng mục | Quyết định |
| :--- | :--- |
| Inbox schema | Migration additive `V1.2.2` (employee) / `V1.1.2` (catalog): thêm `id uuid NOT NULL DEFAULT gen_random_uuid()`, `created_at timestamptz NOT NULL DEFAULT now()`, unique index; down migration an toàn; manifest checksum normalized |
| Core legacy dispatch | `PluginRuntimeGatewayService.forwardLegacyEntityWrite` dựng trực tiếp `baseUrl + /api/v1/{pluginId}/internal/entity-write`, token `plugin-data` 5 phút, không user header, **không** đi qua public path gate |
| Gate M-10 | Giữ chặn `internal-entity-write` và cặp `internal`/`entity-write` ở mọi depth; chỉ Core dispatch được gọi |
| Idempotency | Không đổi khóa/settlement; T21-11/T21-08(a/b/c) PASS trên 3 container thật |
| Hệ quả docs/test | `TASK-623` 1.1 history; Core test `PluginRuntimeGatewayLegacyEntityWriteTest` 3/3; harness T21 PASS |

Owner: `sdlc-developer`; item `TASK-623`; logs `S21-037_00/01/02`. Không thay QA/DoD.

### 10.17. BUG-328 — document-template DIRECT RLS parity (2026-12-14)

`W5-A` DIRECT runtime: `document-template` trả 0 row dù schema có 6 row (3 ACTIVE) vì 16 policy RLS của `V1.0.0` lọc bằng GUC `app.tenant_id`, trong khi direct session không set GUC (DES-ARCH §17.6). PM mở **BUG-328** severity **High**, owner `sdlc-developer`, fix bằng migration `V1.0.2` chuyển policy sang `public.op_plugin_tenant()`; QA retest trong `TR-S21-001`. Không hạ AC-S21-13.

## 11. Phụ thuộc, ràng buộc và việc không làm

- Sprint 19 là nền tảng RLS/GUC, datasource routing, gateway, outbox/Kafka; Sprint 21 muốn thay đổi các quyết định này phải dẫn chứng và có ADR thay thế, không được làm suy yếu cô lập tenant.
- [create_new_plugin_guide.md](../../08_developer_guides/create_new_plugin_guide.md) hiện mô tả mô hình "zero-DB" (plugin dùng `PluginDataClient`, Core chạy migration trong schema tenant); phải cập nhật đồng bộ sau khi có DES/implementation, không sửa trước khi duyệt.
- Sprint 20 đang mở (QA FAIL); **không sửa file/item của Sprint 20** trong Sprint 21. Nếu Sprint 21 cần thay đổi `SINGLE_COMPANY`, phải ghi dependency và chờ S20 retest hoặc tách item riêng có xác nhận.
- Không code trước `CONF` + `DES`. Không tạo item file trước khi có thiết kế đủ contract.
- **Q13–Q14 đã chốt:** Q13 plugin tự backup/restore/health + Core backup proof gate/audit + residual risk accepted; Q14 E2E/security runtime/một TR canonical. M-06 drill/M-07 Fixed; M-08/M-09/S-23/S-24 đang sửa trong Architect 0.6; chưa phải bằng chứng QA.
- **Architect 0.5 đã bàn giao:** SOL/ADR/DES 0.5 sửa **M-06** (restore drill pre-provisioned/`--schema`) và **M-07** (verifier attestation/token), rà S-11…S-22. **Không code/item trước khi reviewer re-check 0.6 PASS + PM gate Design ready.**
- **Reviewer 1.2 FAIL:** M-08 production restore có contract view + M-09 object owner/`DROP ROLE`; S-23 verifier sequence grant; S-24 preflight DB `3D000`. PM giao Architect 0.6 (`--role=<schema>_owner`, drop/reprovision view, owner preflight, S-23/S-24); chưa có re-check 0.6; không code/item.
- Không sửa AGENTS.md/rules trong lượt này; Architect đề xuất ADR, PM chỉ cập nhật rule sau khi người dùng duyệt.
- **Điều kiện triển khai 0.2:** baseline PostgreSQL 16 (đã đáp ứng trong `docker-compose.yml`/on-prem); DBA/bootstrap phải tạo `openerp_control` và cấp `pg_signal_backend`/admin option trước khi direct mode; `openerp_app` membership `openerp_control` là residual risk phải audit alert; PgBouncer transaction pooling không dùng được với `session_user` (direct endpoint hoặc session pooling).
- Không dùng H2/mock DB; backend test trên PostgreSQL/Redis thật.
- Không commit/push khi chưa có chỉ thị.

## 12. Việc tiếp theo

**Sprint 21 đã CLOSED ngày 2026-12-15** (QA `TR-S21-001` 3.0 PASS sign-off; PM `REV-S21-002` 5.0; nghiệm thu người dùng ghi nhận từ yêu cầu "đóng sprint 21 đi nhé"). Không còn việc mở trong scope Sprint 21.

| Hạng mục | Trạng thái / owner / đích |
| :--- | :--- |
| Câu trả lời "auto scale nổi không?" | **KHÔNG** trên host đơn 8-vCPU; blocker+owner: SRE tách host/JVM/client/replica, Architect giữ fail-closed lag, PM/khách hàng chốt ngưỡng O-R21-05; theo dõi ở backlog hạ tầng |
| B4 gRPC transport | Service-token `x-service-token` fail-closed 2 chiều trên plaintext; **KHÔNG mTLS** — backlog hạ tầng owner PM/SRE; production phải set 3 env cùng secret |
| Residual vận hành/ghi nhận | OBS-01…OBS-13/D-16 trong `TR-S21-001` 3.0 §6.2/§8.0b; owner Developer/Frontend/Architect/SRE; đích backlog Sprint 22 |
| `TASK-624` (Low) | Deferred — model/UI PENDING đã build PASS nhưng chưa Dual-Mode Browser QA (Sprint 21 không UI, AC-S21-16 N/A); owner `sdlc-developer`/Frontend; đích backlog Sprint 22 |
| Lịch sử/ID | Giữ nguyên toàn bộ ID/filename/tên lịch sử; không tạo TR thứ hai; `TR-S21-001` vẫn là canonical duy nhất |

## 13. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Khởi tạo Sprint-Pack 21, reading guide, RAW, work order BA; phân loại architecture refactor; ghi xung đột rule #24; reserve ID | PM từ yêu cầu trực tiếp của người dùng phiên chính 2026-12-08; chưa review độc lập |
| 0.2 | 2026-12-08 | BA bàn giao RAW 0.2, ANL 0.1 (5 phương án DB, threat model, 16 AC nháp), BENCH 0.1 (6 nguồn), CONF 0.1 (Q1–Q14, gate Pending); PM đối soát, cập nhật link/trạng thái, giữ Scope approval Pending | `sdlc-ba` theo HANDOFF-S21-001; PM đối soát; `check-docs` exit 0; chưa có câu trả lời người dùng |
| 0.3 | 2026-12-08 | **Scope Approved Q1–Q12** (CONF 1.0): Q1 đọc Core read-only cùng tenant; Q2 schema-per-(tenant,plugin); Q3 per (tenant,plugin); Q4 Core + secret manager; Q5 Core sở hữu/plugin cung cấp; Q6 SQL/ORM tự do, cấm DDL; Q7 bỏ gRPC/Proxy, giữ Kafka; Q8 event/outbox; Q9 primary/replica; Q10 audit+quota+timeout; Q11 từng plugin/dual-mode; Q12 SaaS + in-process. PM giao Architect HANDOFF 1.2; Q13–Q14 Pending chặn bước 07/08 | Người dùng qua `AskUserQuestion` phiên chính 2026-12-08; PM ghi nhận; `check-docs` exit 0 |
| 0.4 | 2026-12-08 | Architect bàn giao **SOL/ADR/DES 0.1 Draft/Proposed**; PM đối soát ghi **4 Must-fix + 4 Should-fix** tại §10.3; **Design ready NOT READY**; cập nhật link/trạng thái, giữ Scope Approved Q1–Q12, Q13–Q14 Pending; không tạo item/code | `sdlc-architect` theo HANDOFF-S21-002 1.2; PM đối soát; chưa có reviewer kỹ thuật độc lập; `check-docs` exit 0 |
| 0.5 | 2026-12-08 | Architect cập nhật **SOL/ADR/DES 0.2**; PM đối soát lại **ĐẠT 0 Must-fix/0 Should-fix mở** (§10.4): D01 platform/meta `NOBYPASSRLS`, D02 `openerp_control`, D03 SQL provisioning contract view, D04 grant role ổn định, D05–D08 xử lý; **Design ready Pending reviewer độc lập + Q13/Q14**; không tạo item/code | `sdlc-architect` 0.2; PM đối soát; `check-docs` exit 0 |
| 0.6 | 2026-12-08 | **CONF 1.1 Approved Q1–Q14**: Q13 plugin tự backup/restore/health + Core backup proof gate/audit + residual risk accepted; Q14 E2E + security runtime + một TR canonical; cập nhật AC-S21-17, gate/checklist/§10.2; HANDOFF 1.5 yêu cầu Architect 0.3; reviewer độc lập đang giao; Design ready Pending | Người dùng qua `AskUserQuestion` 2026-12-08; điều phối viên relay; PM ghi nhận; `check-docs` exit 0 |
| 0.7 | 2026-12-08 | Reviewer `REV-S21-001` 1.0 **FAIL**: 5 Must-fix M-01…M-05 (log_statement invalid, control SUSET, search_path quote, audit sequence, provisioning login identity); PgBouncer/API/Q13-Q14 Not reviewed; Architect 0.3 Q13/Q14 đã có tài liệu; PM giao Architect 0.4 remediation + re-review; **Design ready NOT READY**; cập nhật §10.5, gate/checklist/index; không tạo item/code | Reviewer `sdlc-qa` độc lập; PM đối soát; `check-docs` exit 0 |
| 0.8 | 2026-12-08 | Architect bàn giao **SOL/ADR/DES 0.4** (M-01…M-05 + Q13/Q14/S-01…S-10); PM đối soát sơ bộ tại §10.6, cập nhật bảng tài liệu/version; reviewer độc lập đang re-check 0.4; **Design ready NOT READY**, chưa có PASS; không tạo item/code | Architect `sdlc-architect`; PM đối soát; `check-docs` exit 0 (51 file/1825 link/0 lỗi) |
| 0.9 | 2026-12-08 | Reviewer `REV-S21-001` 1.1 **FAIL**: M-01…M-05 Fixed; **M-06** restore drill command fail + **M-07** proof gate không xác minh artifact/checksum/key; S-11…S-22; PgBouncer Blocked/API/Q14 Not Run; PM giao Architect 0.5; **Design ready NOT READY**; cập nhật handoff 1.8/index; không item/code | Reviewer độc lập; PM đối soát; `check-docs` exit 0 |
| 1.0 | 2026-12-08 | Architect bàn giao **SOL/ADR/DES 0.5** (M-06 restore drill pre-provisioned/`--schema`, M-07 verifier attestation/token + gate 5 tham số, rà S-11…S-22); PM đối soát sơ bộ tại §10.8, cập nhật HANDOFF 1.9 và [HANDOFF-S21-003](./09_review/00_HANDOFF-S21-003_independent_reviewer_0_5.md); giao reviewer độc lập re-check 0.5; **Design ready NOT READY**, chưa item/code | Architect `sdlc-architect`; PM đối soát; `check-docs` exit 0 (51 file/1825 link/0 lỗi) |
| 1.1 | 2026-12-08 | Reviewer 1.2 evidence M-06 production restore **FAIL**: drill/production object owner `prs_*`, `--clean` fail khi có contract view; PM giao Architect **0.6** theo [HANDOFF-S21-004](./05_solutions/05_HANDOFF-S21-004_architect_0_6_remediation.md) (`--role=<schema>_owner`, preflight owner, drop/reprovision contract view); **Design ready NOT READY**; không item/code | Reviewer độc lập evidence `09_review/evidence_rev_1_2/`; PM đối soát; `check-docs` exit 0 |
| 1.2 | 2026-12-08 | `REV-S21-001` 1.2 chốt **FAIL** trên 0.5: M-06 drill/M-07 **Fixed**; **M-08/M-09 High** (production restore có contract view, object owner `prs_*`/DROP ROLE) + **S-23/S-24**; PM mở rộng HANDOFF-S21-004 **1.1** cho Architect 0.6 đóng cả 4 mục; **Design ready NOT READY**, chưa item/code | Reviewer `sdlc-qa` REV 1.2; PM đối soát; `check-docs` |
| 1.3 | 2026-12-08 | Architect **0.6** bàn giao M-08/M-09 + S-24 (restore `--role`, contract view drop/reprovision, re-grant ACL, owner preflight, DROP ROLE rc=0; evidence PG16.16); **0.7** đóng S-23 (verifier sequence + audit RLS policy) và xác nhận S-24; PM lập `HANDOFF-S21-006` giao reviewer re-check 0.6+0.7 (REV 1.3); **Design ready NOT READY** | Architect `sdlc-architect`; evidence `06_designs/db/evidence_0_6|0_7/`; PM đối soát; `check-docs` |
| 1.4 | 2026-12-08 | `REV-S21-001` **1.3 PASS** (0 Critical/High; M-08/M-09/S-23/S-24 closed; regression 72/72; S-25 Low); PM chốt **Design ready READY** tại §10.10; tạo **32 item** `FEAT-71…74`/`TASK-596…620`/`REFACTOR-7…9`; giao Developer/QA bước 07–08; **chưa QA Pass/DoD/Closure** | Reviewer 1.3; PM gate; item generator; `check-docs` |
| 1.5 | 2026-12-08 | Architect **0.8** đóng **S-26** (3 action `RESTORE_CONTRACT_VIEW_*` first-class, `varchar(64)`, migration idempotent; evidence PG16.16) + **S-25** refs; PM cập nhật version/index; Developer Wave 1 (601/620, 596, 605–607) đang chạy; **Design ready READY**, chưa QA Pass/DoD | Architect 0.8; `evidence_0_8/`; REV 1.3; PM đối soát; `check-docs` |
| 1.6 | 2026-12-08 | Wave 1 A/B bàn giao (DB control plane+provisioner; DTO/error code 82 mã/38 action; test 18/18); PM chấp nhận deviation D-11…D-15 tại §10.11; mở Wave 2 D/E/F + work order S-26 code alignment; tiếp tục chờ Package C | Dev handoff; PM decisions; `check-docs` |
| 1.7 | 2026-12-08 | Wave 1 C (605–607, 16/16), S-26 (varchar64+3 action), Wave 2 D (597/598/619, 15/15), E (602–604 PASS), F (SDK 35/35 + 9 plugin package PASS), Wave 3 H (613/614 docs) bàn giao In Review; G (608/616/617) đang chạy; PM chấp nhận D-16…D-18; chưa QA/TR/DoD | Dev handoff; logs `logs/sprint21-dev/`; `check-docs` |
| 1.8 | 2026-12-08 | Tổng hợp cuối lượt: Design ready READY + 32 item; Wave 1/2 và H bàn giao In Review; G backup/proof/health đang triển khai dở; TASK-609–612 (rollout/bỏ gRPC/Kafka), 615 (rule chờ duyệt), 618 (QA/TR) chưa Done; **PM DoD NOT PASS do High open, chưa TR canonical**; không commit | PM tổng hợp; dev handoff/log; `check-docs` |
| 1.9 | 2026-12-08 | Package G bàn giao **In Review**: 608/616/617 backup/restore/drill/proof/health test PG16.16 **13/13 PASS**, backend package PASS; phát hiện `pg_dump --exclude-table` không loại view → PM sửa runbook TOC filter (D-19); còn 609–612/615/618; **DoD NOT PASS** | Dev G handoff; log `package-g-tests-2026-12-08.log`; PM runbook fix; `check-docs` |
| 1.10 | 2026-12-08 | **TASK-615 Done:** người dùng duyệt rule #24/§2.7 2026-12-08; PM cập nhật `AGENTS.md`/`agent_architect.md` đúng nguyên văn; ADR-S21-003 **0.9 Accepted/Approved**, §2.4.4 nguồn duyệt; Rollout R1 In Review (611/REFACTOR-8), R2 đang chạy; còn 609/612/618; DoD chưa chạy lại | Người dùng duyệt qua PM; ADR 0.9; `check-docs` |
| 1.11 | 2026-12-08 | **QA/DoD cuối lượt:** TR-S21-001 1.0 **FAIL/Blocked** (154 test PASS; 9 AC Pass/7 Blocked/1 N/A; BUG-326 High); R3 609/612 In Review 57 test; TASK-621 mới tạo (form outbox/target consumer); REV-S21-002 **NOT PASS**, Sprint chưa đóng; không commit | TP/TR; BUG-326; TASK-609/610/611/612/618/621; `REV-S21-002`; `check-docs` |
| 1.12 | 2026-12-08 | QA cập nhật **TR 1.2** (227 lượt test PASS/202 unique; migration lifecycle 16/16); PM re-check **REV-S21-002 1.1 NOT PASS** (BUG-326 High; 7 AC Blocked; TASK-611/621 + runtime 609/612 Blocked); Sprint chưa đóng | TR-S21-001 1.2; REV-S21-002 1.1; BUG-326 0.1 |
| 1.13 | 2026-12-09 | BUG-326 hotfix service JWT + audit DENY; ADR-S21-003 **1.1 Accepted**, DES-ARCH **0.9**/DES-DB **0.9**/DES-API **1.2 Draft/NOT READY**; QA **TR-S21-001 1.3** retest 32/32 PASS → **BUG-326 Resolved, 0 Critical/High bug**, 259 lượt test, 9 AC Pass/7 Blocked/1 N/A; TASK-611 mode API **5/5 + regression 29/29** (runtime Blocked — env); TASK-621 Core command plane design + residual atomicity cần người dùng quyết định; PM tách **TASK-622/623/624**; PM **REV-S21-002 1.2 NOT PASS** do High-scope/runtime + 7 AC Blocked | TR-S21-001 1.3; BUG-326 0.4; ADR 1.1; DES-ARCH 0.9; DES-DB 0.9; DES-API 1.2; REV-S21-002 1.2; HANDOFF-S21-016/018/019; TASK-622/623/624 |
| 1.14 | 2026-12-09 | Chốt trạng thái cuối vòng: 37 item; TASK-609/612 0.3; TASK-611 0.4 (5/5 + 29/29; runtime Blocked env); TASK-621 0.3 Core command plane + **residual atomicity đã duyệt qua phiên chính 2026-12-09 (CONF 1.2)**; TASK-622/623/624 0.1 In Progress; PM DoD **REV-S21-002 1.3 NOT PASS**; `check-docs` 51 file/1868 link/656 item/0 error | TASK-609/611/612; TASK-621/622/623/624; REV-S21-002 1.3; `check-docs` |
| 1.15 | 2026-12-09 | Reviewer **REV-S21-001 1.4 FAIL**: M-10 target applier exposure, M-11 producer/field authorization, M-12 late-success High (residual **mới**, chưa được duyệt), M-13/M-14 Medium, S-27…S-32; **Design ready NOT READY**; PM mở **HANDOFF-S21-023** giao Architect remediation; TASK-622/621/623 và local V11 vẫn In Progress; DoD 1.4 vẫn NOT PASS | REV-S21-001 1.4; HANDOFF-S21-023; CONF 1.2; REV-S21-002 1.4; `check-docs` |
| 1.16 | 2026-12-09 | Architect HANDOFF-S21-023 delivered **DES-ARCH 0.10/DES-DB 0.10/DES-API 1.3** (M-10 dispatch-only, M-11 allowlist, M-13/M-14, S-27…S-32); reviewer re-check HANDOFF-S21-025 → **REV 1.5 FAIL** (M-12 High pending user, M-14 TASK, S-33…S-35); Design ready NOT READY | DES 0.10/0.10/1.3; HANDOFF-S21-023/025; REV 1.5 |
| 1.17 | 2026-12-09 | Local V11 drill: DB 11.0.4, 9/9 credential/binding APPLIED, mode API **8/9 + rollback**; **BUG-327 High catalog route**, **TASK-625 High DIRECT named-query**; TASK-622 **52/52+2/2 Kafka**, TASK-621 **23/23**, TASK-623 **29/29+9/9**, package PASS, In Review; 39 item; HANDOFF-S21-026/027 mở; DoD 1.5 NOT PASS | HANDOFF-S21-021/026/027; S21-021/622/27–30; REV 1.5; BUG-327; TASK-625 |
| 1.18 | 2026-12-09 | HANDOFF-S21-026 delivered: core **81/81**, employee **39/39**, catalog **18/18**, package PASS; BUG-327 **Resolved**; TASK-622/623/611 In Review. HANDOFF-S21-027 chốt hướng B SQL/ORM, DES-ARCH 0.11/DES-DB 0.11/SOL 0.9, mở TASK-626/627. QA **TR 1.4**: 161 lượt retest PASS, 9 AC Pass/7 Blocked/1 N/A, FAIL/Blocked, không sign-off. 41 item; DoD **1.6 NOT PASS** | HANDOFF-S21-026/027; S21-026_*; QA logs 31–38; TR 1.4; REV 1.5; SOL 0.9; DES 0.11/0.11/1.3 |
| 1.19 | 2026-12-12 | **CONF 1.3** chốt A1 (`M-12` B), A2 (`TASK-627` PII `api_*_v`), A3 (100% + `S-30` & infra). Architect (`HANDOFF-S21-028`) hoàn thiện `SOL 1.0`/`ADR-001 0.9`/`ADR-003 1.2`/`DES 0.12/0.12/1.4`. Reviewer độc lập (`HANDOFF-S21-029`) → **`REV-S21-001` 1.6 PASS** (0 Critical/High/Medium; 4 Low `S-36`..`S-39` khóa vào `TASK-627/628`). PM chốt **Design ready = READY**; mở rộng **44 item** (`TASK-621..630`, `TASK-624` active To Do) cho Chặng 07 | Người dùng `AskUserQuestion` 2026-12-12; `CONF 1.3`; `SOL 1.0`; `DES 0.12/0.12/1.4`; `REV 1.6` PASS; `check-docs` exit 0 |
| 1.20 | 2026-12-12 | **Stage 07 Wave 1 (`HANDOFF-S21-030`) hoàn tất 4/4 gói song song:** `W1-A` (`TASK-625` Part 1 SDK Facade Dual-Mode, `PluginSqlQuery`/`queryPage`/normalization parity, **46/46 PASS** trên PG16 + `mvn install` PASS); `W1-B` (`TASK-627` 10 contract views + PII allowlists + `S-37`/`S-38`, **36/36 PASS** trên PG16/Redis); `W1-C` (`TASK-624` Form UI `PENDING` + 13 locale i18n + Stable IDs, `form:ui:build` + `audit-shared-ids` PASS); `W1-D` (`REFACTOR-9` CLI normalized checksum/rollback, **21/21 PASS** + validate 9/9 plugin PASS). Sẵn sàng mở Wave 2 | `HANDOFF-S21-030` 1.1; `TASK-624/625/627`, `REFACTOR-9`; `check-docs` exit 0 |
| 1.21 | 2026-12-12 | **Stage 07 Wave 2 (`HANDOFF-S21-031`) hoàn tất 2/2 gói song song:** `W2-A` (`TASK-622` finish `M-12 B`/ops replay/`S-33`/`OBS-05`/`OBS-07` + `TASK-630` Prometheus/7 alert rules/`PLATFORM_ACCESS` audit/Core-read log sink/`OBS-01`/`OBS-02` + 2 follow-up W1-B, **128/128 PASS** across 27 classes trên PG16+Redis+Kafka thật); `W2-B` (Tranche T1 `catalog`/`organization`/`in-app-notification` 59R/53W + `catalog` S-30 legacy `/api/v1/internal/entity-write`, **36/36 PASS** trên PG16 thật + **3/3 package PASS**, `LEGACY_NAMED_QUERY_CALL_SITES=0`). Sẵn sàng mở Wave 3 | `HANDOFF-S21-031` 1.1; `TASK-622/623/625/626/630`; `check-docs` exit 0 |
| 1.22 | 2026-12-12 | **Stage 07 Wave 3 (`HANDOFF-S21-032`) hoàn tất 2/2 gói song song:** `W3-A` (`TASK-628` Hạ tầng 100%: PgBouncer `session`+`auth_query` `6432`+`S-39`, MinIO S3 adapter+`S-36`, Vault KV v2 `8200`, `postgres-replica` `5433`+`DEDICATED` routing, **91/91 PASS** trên 20 lớp với 6 container Docker thật, `SECRET_LEAK_MATCHES=0`); `W3-B` (Tranche T2 `employee` 29R/33W + `workflow` 13R/11W + `form` 9R/7W+3 cross-plugin contract view reads + `employee` S-30 finish `TASK-623`, **81/81 PASS** trên PG16 thật + **3/3 package PASS**, `LEGACY_NAMED_QUERY_CALL_SITES=0`, nâng lên 6/9 plugin DIRECT). Sẵn sàng mở Wave 4 | `HANDOFF-S21-032` 1.1; `TASK-628/623/625/626`; `check-docs` exit 0 |
| 1.23 | 2026-12-14 | **Wave 4–5 + hotfix:** `W4-A` 159/159 PASS; `W4-B` SDK 58/58 + Q13 PASS nhưng T21-11 FAIL; `W5-A` mode 9/9 (36/36) + DIRECT runtime 9/9 pool + regression 65/65 + retirement switch, phát hiện bundle trùng route (D-20) và document-template RLS 0 row (BUG-328); `W5-B` guides In Review; **D-20** plugin-scoped legacy path + bundle BUILD SUCCESS (`S21-036`); **D-21** inbox system columns + Core `forwardLegacyEntityWrite`, plugin 76/76 + Core targeted 15/15 + **T21 3-container PASS** (`S21-037`); **BUG-328** migration `V1.0.2` + test 16/16 (`S21-038`); QA retest **TR-S21-001 1.5 FAIL/Blocked**: 14 AC Pass/1 Fail (AC-S21-06)/1 Blocked (AC-S21-13)/1 N/A, 427 test PASS, Q13+T21 PASS, browser 11 ảnh 0 console.error — **BUG-329 High** (V1.0.1 checksum drift chặn upgrade); PM mở HANDOFF-S21-039 (W9) revert V1.0.1 + quyền tối thiểu + test upgrade/fresh; chưa đóng Sprint | `TR-S21-001` 1.5; `BUG-329`/`BUG-328`; `HANDOFF-S21-033/034/035/038/039`; `S21-034/036/037/038`; `check-docs` 0 error |
| 1.24 | 2026-12-14 | **QA TR-S21-001 1.6 PASS sign-off; PM DoD REV-S21-002 2.0 PASS — Sprint 21 DONE/CLOSED (technical):** W9 fix BUG-329 (V1.0.1 `28ef…`, Core `V11.0.5` grant `SELECT(id)`, upgrade/fresh PASS); QA retest 16 AC Pass/0 Fail/0 Blocked/1 N/A, 57 test + 427 test 1.5 + T21/Q13 PASS, browser 11 ảnh 0 console.error, BUG-328/329 Resolved; 0 Critical/High; residual OBS-01…09/D-16 backlog Sprint 22; commit/push/PR theo chỉ thị người dùng | `TR-S21-001` 1.6; `REV-S21-002` 2.0; `BUG-328/329`; `S21-039_00`, `S21-040_*`; `check-docs` 0 error |
| 1.25 | 2026-12-14 | **REOPEN FULL REWORK theo chỉ thị mới của người dùng (hủy Sprint 22):** đảo Q6 (Entity/Repository, bỏ string table/column) & Q7 (cross-plugin data gRPC/Kafka, xóa hết REST), supersede rule #24/§2.7, yêu cầu bằng chứng auto-scale. Thêm §0; reserve `TASK-631+`/`REFACTOR-10+`/`BUG-330+`/`ADR-S21-004`; gate cũ chỉ giữ làm lịch sử. Không commit/push/PR | Chỉ thị trực tiếp người dùng phiên chính 2026-12-14 (nguyên văn tại §0); PM ghi nhận, không tự ký thay khách hàng |
| 1.26 | 2026-12-15 | **QA `TR-S21-001` 3.0 PASS sign-off** (19 AC Pass/0 Fail/0 Blocked/1 N/A; AC-S21-19 PASS typed 9/9 + live PU PoC; AC-S21-20 KHÔNG-answer; 0 Critical/High); `ADR-S21-004` 1.6; `REV-S21-003` 1.5 PASS; cập nhật bảng artifact scope mở lại, `TR` 3.0, `TP` 1.1 | `TR-S21-001` 3.0; `HANDOFF-S21-080`; `REV-S21-003` 1.5; evidence `S21-080_*` |
| 1.27 | 2026-12-15 | **PM DoD `REV-S21-002` 4.0 PASS (technical)** — `DONE/CLOSED (technical)`, 0 Critical/High, B1–B6 đóng, REST=0/string=0; cập nhật §7/§8 gate scope mở lại; khách hàng nghiệm thu Pending | `REV-S21-002` 4.0; `TR-S21-001` 3.0; work_log 2026-12-15 |
| 1.28 | 2026-12-15 | **FINAL CLOSURE — Sprint 21 CLOSED 2026-12-15**: ghi nhận nghiệm thu người dùng từ yêu cầu trực tiếp phiên chính 2026-12-15 ("đóng sprint 21 đi nhé"); `REV-S21-002` 5.0; đối soát 68 item file (Done/Resolved/Deferred, 0 High mở; 6 file TASK-642/647/648/649/650/651 tạo bổ sung từ reservation + handoff/TR); cập nhật §7/§8/§9/§12, task board, work log, changelog, docs README, Developer Reading Guide; `check-docs` 0 error; không commit/push/PR/tag/release | Yêu cầu người dùng 2026-12-15; `TR-S21-001` 3.0; `REV-S21-002` 5.0; `check-docs` |
