# Phân Tích Yêu Cầu — Sprint 21: Plugin tự kết nối và xử lý trực tiếp với CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ANL-S21-001 / Phân tích yêu cầu / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | Draft — chưa được duyệt / 0.1 / 2026-12-08 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; `sdlc-pm` đối soát nguồn; người dùng duyệt scope/AC tại CONF |
| Đầu vào | [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) 0.2; [READ-S21-001](../00_READING_GUIDE.md) 0.1; [HANDOFF-S21-001](../01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md) 1.0; baseline `develop` commit `8281238e` + working tree Sprint 20 chưa commit |
| Đọc trước / đọc tiếp | [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) · [READ-S21-001](../00_READING_GUIDE.md) / [BENCH-S21-001](../03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) · [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) |

> [!IMPORTANT]
> Tài liệu này **phân tích yêu cầu**, không thiết kế kỹ thuật, không chốt phương án và không trả lời thay người dùng Q1–Q14. Mọi kết luận về mô hình DB, credential, migration hay protocol chỉ là **đề xuất để Architect và người dùng cân nhắc**. Không dùng tài liệu này để mở code.

## 1. Tóm tắt điều hành

1. Yêu cầu gốc là **đảo mô hình truy cập dữ liệu**: từ "plugin gửi query descriptor qua gRPC, Core kiểm soát và thực thi" sang "Core cấp connection info, plugin tự kết nối PostgreSQL và tự xử lý dữ liệu". Đây là thay đổi **ranh giới tin cậy**, không phải tối ưu hiệu năng đơn thuần.
2. Mô hình hiện hành có ba giới hạn thực: (a) plugin chỉ dùng được tập query descriptor khai báo trước; (b) mọi truy cập dữ liệu phụ thuộc Core/Gateway và tenant ledger; (c) plugin không sở hữu migration/schema. Đây là **đánh đổi có chủ đích** để bảo vệ cô lập tenant, không phải khiếm khuyết ngẫu nhiên.
3. Khi plugin tự kết nối, **tenant isolation không thể dựa vào code plugin**. Phải do PostgreSQL bảo đảm bằng role/schema/database/RLS và quyền tối thiểu; nếu chỉ dựa vào GUC do plugin tự set, plugin độc hại có thể đổi GUC sang tenant khác. Đây là rủi ro Critical lớn nhất của Sprint 21.
4. Ba quyết định không thể tách rời: **phạm vi dữ liệu** (Q1), **mô hình DB + mức cấp connection** (Q2/Q3), **quyền sở hữu migration/credential** (Q4/Q5). Chọn sai một mục sẽ kéo theo thiết kế schema, backup, vận hành và test matrix sai.
5. Yêu cầu **xung đột trực tiếp** với [AGENTS.md](../../../../AGENTS.md) điều cấm #24 và [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7. Nếu người dùng chọn tiếp tục, phải có ADR thay thế/sửa đổi rule và được duyệt rõ; BA/PM không tự sửa.
6. Phạm vi ảnh hưởng rộng: 9 plugin (`catalog`, `organization`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`), SDK, manifest, migration tooling, hai runtime `SAAS` container và `SINGLE_COMPANY` in-process.
7. Rủi ro lớn thứ hai là **credential leak và DDL phá hoại**: một plugin lỗi hoặc bị xâm nhập có thể đọc chéo, xóa bảng, hoặc làm cạn connection pool. Phải có quota, timeout, audit, backup và rollback trước khi cho phép bất kỳ plugin nào chạy trực tiếp.
8. Khuyến nghị quy trình: chốt Q1–Q5 trước (chặn CONF), sau đó Q6–Q8 (chặn DES), cuối cùng Q9–Q14 (chặn triển khai/nghiệm thu). Không mở design/code khi CONF còn Pending.

## 2. Problem statement: vấn đề thực và mong muốn kiến trúc

### 2.1. Vấn đề thực có bằng chứng trong repo

Các điểm dưới đây là **đọc source tại baseline**, không phải số đo production và không phải lời phàn nàn của người dùng:

| Mã | Vấn đề | Bằng chứng | Ảnh hưởng |
| :--- | :--- | :--- | :--- |
| P1 | Plugin bị giới hạn bởi query descriptor khai báo trước | `plugin.json` khai báo từng query với `select`, `filters`, `sort`, `page`; [PluginDataExecutor.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java) chỉ chạy query có trong manifest; row limit mặc định 1000, export 20000, timeout mặc định 3000 ms. | Báo cáo phức tạp, join tùy biến, batch lớn hoặc truy vấn mới phải sửa manifest và phát hành phiên bản plugin; không dùng được ORM/native SQL của plugin. |
| P2 | Mọi truy cập dữ liệu phụ thuộc Core/Gateway | [PluginDataClient.java](../../../../plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/PluginDataClient.java) gọi transport; [PluginDataGrpcService.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java) resolve identity, có thể proxy Gateway; [plugin_data.proto](../../../../src/plugin-gateway/src/main/proto/plugin_data.proto) là contract trung gian. | Thêm một hop mạng/ dịch vụ; Core là điểm nghẽn và điểm lỗi; plugin không tự chủ được transaction/pool. |
| P3 | Plugin không sở hữu schema/migration | [PluginMigrationExecutor.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java) chạy DDL từ manifest/bundle, ghi `plugin_schema_history`, kiểm checksum; comment source ghi rõ plugin container không chạy Flyway và không giữ quyền DDL. | Plugin developer không thể dùng Flyway/ORM migration quen thuộc; mọi thay đổi schema phải đi qua Core và có thể lệch với vòng đời plugin. |
| P4 | Plugin không có DB client/pool trong SDK | [plugins/sdk/pom.xml](../../../../plugins/sdk/pom.xml) không khai báo Agroal/JDBC/PostgreSQL driver; plugin không cấu hình datasource. | Muốn tự kết nối phải bổ sung dependency, config, pool, transaction, tenant context cho mọi plugin; không phải thay đổi nhỏ. |
| P5 | Đọc chéo plugin là luồng thật, không phải giả định | `PluginDataExecutor.resolve` cho phép query ID prefix plugin khác để READ từ schema đích; RAW ghi nhận ít nhất `attendance → employee`, `document-template → employee/form`, `form → catalog`. | Nếu bỏ gateway mà không có cơ chế thay thế, các luồng này gãy; nếu cho đọc chéo DB, phải mở quyền và làm rộng ranh giới module. |

### 2.2. Mong muốn kiến trúc (chưa phải vấn đề đã chứng minh)

Yêu cầu "plugin tự kết nối, không qua giao thức trung gian" thể hiện **mong muốn**:

- Plugin tự chủ dữ liệu, tự dùng SQL/ORM/migration quen thuộc.
- Giảm coupling vào Core/Gateway, giảm latency và điểm lỗi trung gian.
- Đơn giản hóa mô hình phát triển plugin (không phải học query descriptor).

Các mong muốn này **hợp lý về mặt kiến trúc**, nhưng chưa có bằng chứng định lượng trong repo về latency, throughput hay sự cố do gateway. BA không được tự tạo số liệu. Nếu cần biện minh bằng hiệu năng, Architect phải đo tại bước 05/06.

### 2.3. Điều không phải vấn đề

- Không phải bug bảo mật hiện tại: RLS/GUC, tenant ledger, cross-plugin WRITE deny và checksum migration đang hoạt động theo thiết kế.
- Không phải yêu cầu bỏ multi-tenant: RAW không nói vậy; A-S21-03 giả định SaaS vẫn là mục tiêu.
- Không phải yêu cầu bỏ Kafka: Kafka là kênh sự kiện bất đồng bộ, không phải kênh đọc dữ liệu; Q7 phải làm rõ.

### 2.4. Chi phí của thay đổi

| Nhóm chi phí | Nội dung |
| :--- | :--- |
| Bảo mật | Phải chứng minh cô lập tenant bằng DB, chống SQL injection/DDL phá hoại/credential leak; test cross-tenant trên PostgreSQL thật. |
| Kỹ thuật | SDK mới, manifest mới, connection routing theo tenant, pool/quota, transaction, error contract, audit. |
| Dữ liệu | Migration ownership/history/checksum, backup/restore, rollback, chuyển đổi dữ liệu hiện hữu. |
| Vận hành | Cấp/xoay/thu hồi credential, giám sát connection, health, read-replica, xử lý sự cố từng plugin. |
| Sản phẩm | 9 plugin phải chuyển đổi; hai runtime `SAAS`/`SINGLE_COMPANY`; rủi ro regression Sprint 19/20. |
| Quy trình | Sửa AGENTS.md #24 và `agent_architect.md` mục 2.7 qua ADR; cập nhật developer/deployment guides. |

## 3. Hiện trạng luồng dữ liệu

### 3.1. Sơ đồ hiện hành

```mermaid
flowchart LR
    UI["Plugin UI"] --> P["Plugin backend<br/>(không giữ DB credential)"]
    P -->|"PluginDataClient"| G["PluginDataServiceGrpc / Gateway"]
    G --> E["Core PluginDataExecutor"]
    E -->|"identity + tenant ledger + query descriptor"| Q["PostgreSQL<br/>schema tenant_&lt;id8&gt;_&lt;plugin&gt;"]
    P -->|"Transactional Outbox"| K["Kafka"]
    P -->|"ghi chéo có kiểm soát"| W["Core Internal Write Proxy"]
    C["Core migration"] -->|"manifest + checksum"| Q
```

### 3.2. Các bước hiện hành

| Bước | Thành phần | Hành vi | Bằng chứng |
| :--- | :--- | :--- | :--- |
| 1 | Plugin SDK | Gửi `queryId`, `requestId`, params, idempotency key qua `PluginDataClient`; không giữ datasource. | [PluginDataClient.java](../../../../plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/PluginDataClient.java) |
| 2 | gRPC/Gateway | Resolve `PluginServiceIdentity` từ metadata; nếu bật Gateway thì proxy, có fallback Core executor. | [PluginDataGrpcService.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java) |
| 3 | Core executor | Kiểm `tenant_plugins` `ACTIVE`, `storage_schema`, `installed_version`; lấy manifest/query; chặn WRITE chéo plugin; biên dịch SQL; set `search_path` + tenant GUC + `statement_timeout`; chạy; map row; idempotency; cache invalidation sau commit. | [PluginDataExecutor.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java) |
| 4 | Cross-plugin READ | Query ID có prefix plugin khác được resolve sang schema/manifest của plugin đích nếu ledger `ACTIVE`; chỉ READ. | `PluginDataExecutor.resolve`; RAW mục 6 |
| 5 | Cross-plugin WRITE | Bị chặn `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED`; ghi có kiểm soát đi qua Internal Write Proxy. | [InternalEntityWriteProxyResource.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/InternalEntityWriteProxyResource.java) |
| 6 | Sự kiện | Transactional Outbox + Kafka; plugin không đọc DB qua Kafka. | Sprint 19 FEAT-58/TASK-563…565; [TR-S19-001](../../sprint_19_platform_hardening/08_testing/02_TR-S19-001_platform_hardening_qa.md) 1.7 |
| 7 | Migration | Core đọc manifest/bundle, kiểm checksum, chạy SQL trong schema tenant, ghi `plugin_schema_history`; plugin không chạy Flyway. | [PluginMigrationExecutor.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java) |
| 8 | Provisioning | Tạo schema `tenant_<id8>_<plugin>`, role `<schema>_app`; container mode `LOGIN`, in-process `NOLOGIN`; revoke `public`; grant schema/table/sequence. | [TenantDatasourceService.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java) |
| 9 | Tenant context | `TenantGucFilter` set `app.current_tenant_id`; RLS fail-closed; Database-per-Tenant opt-in. | [TenantGucFilter.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/core/security/TenantGucFilter.java); [ADR-S19-001](../../sprint_19_platform_hardening/05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md); [ADR-S19-005](../../sprint_19_platform_hardening/05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md) |
| 10 | Runtime | `SAAS`: một container/plugin/version phục vụ nhiều tenant; `SINGLE_COMPANY`: nạp in-process, dùng `SET LOCAL ROLE` cho executor. | [ADR-S20-002](../../sprint_20_one_click_onpremise/05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) |

### 3.3. Điểm quan trọng rút ra từ hiện trạng

1. **Tenant ledger là trung tâm**: mọi quyết định schema/version/trạng thái plugin đều dựa trên `tenant_plugins`. Nếu plugin tự kết nối, ledger vẫn phải là nguồn xác thực để cấp connection, không được để plugin tự khai tenant.
2. **Role/schema đã có sẵn một phần**: `TenantDatasourceService` đã tạo role least-privilege theo `(tenant, plugin)`. Đây là điểm tái sử dụng tốt nhất, nhưng role hiện chưa gắn với một login secret bền vững; container mode tạo password mỗi lần deploy, in-process dùng `NOLOGIN`.
3. **GUC không đủ chống plugin độc hại**: `set_config('app.tenant_id', ...)` là hàm built-in mà bất kỳ role nào cũng gọi được với custom GUC. Nếu plugin có quyền chạy SQL tự do, nó có thể tự đổi GUC sang tenant khác. Vì vậy với plugin không hoàn toàn tin cậy, **RLS dựa trên GUC không phải ranh giới bảo mật duy nhất**; cần role/database/schema hoặc policy dựa trên `current_user`/bảng ánh xạ role.
4. **Đọc chéo plugin đang là luồng thật**: `attendance → employee`, `document-template → employee/form`, `form → catalog`. Bỏ gateway mà không có cơ chế thay thế sẽ gãy các luồng này.
5. **Hai runtime khác nhau**: `SAAS` container phục vụ nhiều tenant; `SINGLE_COMPANY` in-process dùng chung JVM. Cùng một contract cấp connection phải xử lý hai mô hình, hoặc phải có hai contract riêng có kiểm chứng.

## 4. Xung đột quy định và hệ quả pháp lý/quy trình

| Nguồn | Nội dung đang ràng buộc | Xung đột với yêu cầu | Cách xử lý bắt buộc |
| :--- | :--- | :--- | :--- |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #24 | "Frontend/Backend Plugin gọi thẳng REST API Plugin khác (phải qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy)". | Yêu cầu bỏ giao thức trung gian để plugin tự kết nối DB và/hoặc đọc chéo plugin đụng trực tiếp điều cấm này. | Người dùng phải duyệt thay đổi rule; Architect viết ADR thay thế/sửa đổi; PM cập nhật AGENTS.md sau khi có duyệt. Không tự sửa. |
| [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7 | Plugin "tuyệt đối không được truy cập trực tiếp bảng CSDL"; giao tiếp liên plugin chỉ qua 3 kênh chuẩn hóa. | Trái trực tiếp với yêu cầu "plugin tự kết nối và xử lý trực tiếp với DB". | ADR phải nêu rõ rule cũ, rule mới, phạm vi ngoại lệ, thời hạn chuyển đổi và điều kiện rollback. |
| [AGENTS.md](../../../../AGENTS.md) — Multi-tenant SaaS | Mọi query/mutation/cache/message phải có tenant context đã xác thực; không tin tenant ID client. | Nếu plugin tự kết nối, cô lập phải do DB bảo đảm; không được nới lỏng. | Thiết kế phải chứng minh fail-closed bằng test cross-tenant trên PostgreSQL thật; không chấp nhận "plugin tự giác". |
| [AGENTS.md](../../../../AGENTS.md) — Entity Registry | Entity plugin phải đăng ký registry. | Plugin tự sở hữu schema/table có thể bỏ qua registry hoặc đăng ký sai. | Phải xác định registry còn vai trò metadata/tham chiếu; test bắt buộc entity thiếu đăng ký. |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #3/#4 | Không truy vấn thiếu tenant; cài/nâng cấp/gỡ plugin phải qua migration/backup an toàn. | DDL tự do/không backup có thể phá dữ liệu tenant. | Migration phải có checksum/history/backup/rollback; DDL chỉ trong schema được cấp; không DDL platform/tenant khác. |

**Kết luận quy trình:** cho đến khi người dùng duyệt thay đổi rule tại `CONF-S21-001`, Sprint 21 chỉ được làm tài liệu. Không có ngoại lệ "làm thử rồi xin duyệt sau".

## 5. Persona và actor

| Persona | Bối cảnh | Điều họ cần | Tiêu chí thành công |
| :--- | :--- | :--- | :--- |
| Plugin developer | Phát triển plugin độc lập, quen ORM/Flyway/native SQL | Connection contract ổn định, local dev, quyền tối thiểu, lỗi rõ ràng, migration thuộc plugin | Dùng được ORM/SQL trong schema của mình; không phải sửa Core; test locally trên PostgreSQL thật |
| Tenant admin | Quản trị dữ liệu công ty | Dữ liệu plugin A không lộ sang plugin B/tenant khác; backup/restore; quyền truy cập rõ | Không thấy dữ liệu chéo; backup/restore có bằng chứng; audit đầy đủ |
| Platform ops/SRE | Vận hành SaaS và on-prem | Cấp/xoay/thu hồi credential; quota connection; health; log không lộ secret | Không có secret trong log; xoay/thu hồi một lệnh; một plugin lỗi không sập nền tảng |
| Security/compliance | Kiểm toán bảo mật | Least privilege, audit DDL/credential/cross-tenant, không BYPASSRLS, không public schema | Báo cáo audit có tenant/plugin/trace; test xâm nhập cross-tenant thất bại đúng cách |
| Core architect/developer | Giữ ranh giới nền tảng | Contract rõ, không phá RLS/registry/migration guard, tương thích 9 plugin | Design có threat model, rollback, test matrix; không có đường tắt |
| QA | Kiểm thử trên PostgreSQL/Redis thật | Kịch bản cross-tenant, credential leak, SQL injection, DDL, failure isolation | AC Pass/Fail có log/ảnh; không đánh Pass khi thiếu bằng chứng |
| Người dùng cuối | Nhân viên dùng plugin | Không thay đổi UX; dữ liệu đúng, nhanh, ổn định | Luồng nghiệp vụ end-to-end không hồi quy |

## 6. User stories

Tất cả US dưới đây là **đề xuất của BA**, chưa được duyệt:

| Mã | User story | Truy vết |
| :--- | :--- | :--- |
| US-S21-01 | Là plugin developer, tôi muốn nhận connection info hợp lệ cho schema của plugin mình để dùng ORM/SQL tự do trong phạm vi được cấp. | RAW mục 1; P1/P4; Q2/Q3/Q6 |
| US-S21-02 | Là tenant admin, tôi muốn plugin A không đọc/ghi được dữ liệu tenant B để dữ liệu công ty tôi được cô lập tuyệt đối. | RAW mục 1; AGENTS tenant isolation; Q1/Q2 |
| US-S21-03 | Là security officer, tôi muốn mọi truy cập DB của plugin bị giới hạn bởi role/schema/database và được audit để phát hiện lạm dụng. | P2; Q10/Q14 |
| US-S21-04 | Là platform ops, tôi muốn cấp, xoay và thu hồi credential khi bật/tắt/nâng cấp/gỡ plugin mà không phải sửa image. | P4; Q4/Q11 |
| US-S21-05 | Là plugin developer, tôi muốn đóng gói migration cùng phiên bản plugin và biết chính xác ai chạy migration, history/checksum ở đâu. | P3; Q5/Q6 |
| US-S21-06 | Là platform ops, tôi muốn backup/restore/rollback một plugin hoặc một tenant mà không mất dữ liệu. | P3; Q5/Q13 |
| US-S21-07 | Là plugin developer, tôi muốn đọc dữ liệu plugin khác qua cơ chế có kiểm soát (nếu được duyệt) thay vì gọi REST/gRPC chéo. | P5; Q1/Q7/Q8 |
| US-S21-08 | Là platform ops, tôi muốn giới hạn connection/timeout/row để một plugin lỗi không làm cạn pool hoặc treo Core. | P2; Q9/Q10 |
| US-S21-09 | Là architect, tôi muốn chuyển đổi từng plugin với chế độ dual-mode và rollback để không phá 9 plugin đang chạy. | P1–P5; Q7/Q11 |
| US-S21-10 | Là QA, tôi muốn bộ test cross-tenant/credential/SQL/DDL/failure isolation chạy trên PostgreSQL thật để chứng minh AC. | AGENTS kiểm thử; Q14 |

## 7. Business rules

Các BR dưới đây là **đề xuất**, phải được xác nhận tại CONF:

| Mã | Quy tắc | Nguồn |
| :--- | :--- | :--- |
| BR-S21-01 | Tenant context chỉ lấy từ token/phiên đã xác thực; không nhận `tenant_id` từ client, query param, header hay body. | AGENTS multi-tenant; Q3 |
| BR-S21-02 | Mọi truy vấn/mutation của plugin chỉ được tác động dữ liệu của đúng tenant; thiếu context phải fail-closed, không trả dữ liệu. | AGENTS #3; Q2 |
| BR-S21-03 | Plugin không được truy cập bảng Core/platform (users, tenants, plugin_catalog, audit, secret) nếu không có quyết định riêng. | Q1; A-S21-08 |
| BR-S21-04 | Đọc chéo plugin chỉ qua cơ chế được duyệt (view/allowlist/gateway); ghi chéo plugin vẫn qua Internal Write Proxy hoặc event, trừ khi Q8 quyết định khác. | Q1/Q8; P5 |
| BR-S21-05 | Role runtime của plugin phải là least privilege: `NOSUPERUSER`, `NOBYPASSRLS`, `NOCREATEDB`, `NOCREATEROLE`, không sở hữu bảng Core, không có quyền trên `public`. | Q4/Q10; PostgreSQL RLS |
| BR-S21-06 | Credential không được nằm trong manifest, image, log, docs, ảnh; chỉ tồn tại trong secret store/secret reference và bộ nhớ runtime. | A-S21-07; Q4 |
| BR-S21-07 | Credential chỉ cấp khi `(tenant, plugin)` ở trạng thái `ACTIVE`; thu hồi khi `DISABLED`/`UNINSTALLED`/tenant khóa. | Q4/Q11 |
| BR-S21-08 | Schema/migration có một writer duy nhất tại một thời điểm; history/checksum phải nhất quán; không chạy trùng migration. | P3; Q5 |
| BR-S21-09 | DDL chỉ được phép trong schema/plugin được cấp; cấm DDL trên `public`, schema Core, schema plugin khác, database khác. | AGENTS #4; Q5/Q6 |
| BR-S21-10 | Migration phá hoại (drop/alter mất dữ liệu) phải có backup trước, phê duyệt và rollback; không auto chạy ngoài cửa sổ. | AGENTS #4; Q5/Q11 |
| BR-S21-11 | Connection pool/quota/timeout phải có giới hạn theo plugin và tenant; một plugin không được chiếm toàn bộ pool. | P2; Q9/Q10 |
| BR-S21-12 | Audit bắt buộc cho: cấp/xoay/thu hồi credential, DDL, cross-plugin access, lỗi xác thực, thay đổi quyền. | Q10/Q14 |
| BR-S21-13 | Lỗi DB của một plugin không được làm sập Core hoặc plugin khác; health phải phản ánh trạng thái từng plugin. | P2; Q10/Q13 |
| BR-S21-14 | Read-replica chỉ dùng cho đọc; ghi đi primary; chính sách read-after-write phải được nêu rõ. | Q9 |
| BR-S21-15 | Entity Registry vẫn bắt buộc cho entity plugin; registry là metadata/tham chiếu, không phải lớp cách ly dữ liệu. | AGENTS Entity Registry; Q5 |
| BR-S21-16 | Test backend chạy trên PostgreSQL/Redis thật; cấm H2/in-memory cho luồng chính. | AGENTS kiểm thử |
| BR-S21-17 | Rollback phải giữ dữ liệu: không xóa schema/role/database cho đến khi backup và restore drill thành công. | AGENTS #4; Q13 |
| BR-S21-18 | Quyền API/permission của plugin không được bỏ qua chỉ vì plugin tự kết nối DB; permission vẫn kiểm ở tầng API. | AGENTS RBAC; Q10 |

## 8. Phân loại dữ liệu và quyền truy cập

| Loại dữ liệu | Ví dụ | Ai sở hữu | Quyền đề xuất khi plugin tự kết nối | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| Dữ liệu plugin sở hữu | `plg_attendance_*`, `plg_catalog_*` | Plugin, trong schema `(tenant, plugin)` | Plugin READ/WRITE trong schema của mình | Phạm vi mặc định, an toàn nhất |
| Dữ liệu liên plugin | `employee_refs`, `catalog_items` được plugin khác đọc | Plugin đích | READ-only qua view/allowlist hoặc gateway; WRITE qua proxy/event | Q1/Q8 quyết định |
| Dữ liệu Core tenant | users, roles, org-structure, branch | Core | Không truy cập trực tiếp mặc định; nếu cần, chỉ view read-only có kiểm soát | A-S21-08 |
| Dữ liệu platform/global | tenants, plugin_catalog, platform_audit | Platform | Không truy cập | Tuyệt đối |
| Metadata plugin | manifest, tenant_plugins, plugin_schema_history | Core | Plugin chỉ đọc phần được cấp hoặc không | Không cho sửa |
| Secret/credential | password, token, key | Core/secret manager | Không hiển thị cho plugin; chỉ nhận secret reference/connection info | BR-S21-06 |
| Outbox/event | plugin outbox, event payload | Plugin/Core event hub | Plugin ghi outbox của mình; không đọc outbox plugin khác | Kafka vẫn là kênh async |

## 9. Phương án mô hình CSDL và rủi ro tenant isolation

Đây là **phân tích lựa chọn**, không phải quyết định. Người dùng chọn tại Q2; Architect chốt tại ADR.

### 9.1. Bảng tổng hợp

| Mã | Mô hình | Cô lập tenant | Chi phí | Vận hành | Migration | Hiệu năng | Runtime đa tenant | Phù hợp nhất khi |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| A | Shared DB + RLS (một schema dùng chung, `tenant_id` mọi bảng) | Trung bình, phụ thuộc policy/role | Thấp nhất | Đơn giản nhất | Một bộ migration cho mọi tenant | Tốt, nhưng policy/index cần chuẩn | Dễ (một DB) | Tenant nhỏ, plugin tin cậy, ưu tiên chi phí |
| B | Schema-per-(Tenant, Plugin) như hiện tại | Cao ở mức schema/role | Trung bình | Trung bình (nhiều schema) | Migration theo schema, có history riêng | Tốt | Trung bình (chọn schema theo request) | Giữ tương thích hiện trạng, plugin bán tin cậy |
| C | Database-per-Tenant | Cao ở mức database | Cao | Phức tạp (nhiều DB) | Migration theo DB, backup/restore từng DB | Tốt, cô lập tài nguyên tốt hơn | Khó (nhiều credential) | Tenant lớn, yêu cầu cô lập vật lý |
| D | Database-per-(Tenant, Plugin) | Rất cao | Rất cao | Rất phức tạp | Nhiều DB nhất | Tốt, cô lập tối đa | Rất khó (9×N credential) | Yêu cầu pháp lý/cô lập cực cao, ít tenant |
| E | Hybrid/tiered (A/B mặc định + C/D cho tenant lớn) | Theo tier | Tối ưu theo tier | Phức tạp nhất về routing | Hai bộ quy trình | Tốt nếu routing đúng | Khó, cần registry | SaaS dài hạn, có tenant lớn và tenant nhỏ |

### 9.2. Phương án A — Shared DB + RLS

**Cách chạy:** một database, một schema dùng chung (hoặc schema `app`), mọi bảng có `tenant_id`; plugin nhận role login được grant trên bảng của plugin mình; RLS policy `tenant_id = public.op_current_tenant()` hoặc policy dựa trên `current_user`.

**Rủi ro tenant isolation:**

| Rủi ro | Mô tả | Mức | Kiểm soát bắt buộc |
| :--- | :--- | :--- | :--- |
| A-R1 | Bảng thiếu RLS hoặc policy permissive `USING (true)` | Critical | Test kiến trúc quét mọi bảng tenant-scoped; audit policy; không cho `PUBLIC` policy. |
| A-R2 | Role plugin là owner bảng hoặc có `BYPASSRLS`/superuser | Critical | Role không owner, `NOBYPASSRLS`; `FORCE RLS`; test `rolbypassrls=false`. |
| A-R3 | Plugin tự set GUC sang tenant khác | Critical | Không dựa duy nhất vào GUC; dùng role-per-tenant hoặc policy dựa trên `current_user`/bảng ánh xạ; thu hồi quyền gọi `set_config` không đủ vì built-in. |
| A-R4 | Plugin A đọc bảng plugin B trong cùng schema | High | Grant theo bảng; tách schema hoặc view; không grant `ALL TABLES` mặc định. |
| A-R5 | Unique/FK bypass RLS tạo covert channel | Medium | Unique/FK chứa `tenant_id`; hạn chế chi tiết lỗi. |
| A-R6 | Quên GUC trả 0 dòng, gây lỗi "rỗng oan" | Medium | Fail-closed nhưng phải có health/error rõ; test thiếu context. |
| A-R7 | SQL injection đọc toàn bộ bảng tenant | Critical | Role least privilege + RLS + parameterized query; nếu cho SQL tự do, injection là bề mặt lớn. |

**Kết luận A:** rẻ nhất nhưng **không an toàn cho plugin không tin cậy** nếu chỉ dựa vào GUC. Chỉ phù hợp nếu plugin là first-party, được review kỹ, và có thêm role-per-tenant hoặc database/schema isolation.

### 9.3. Phương án B — Schema-per-(Tenant, Plugin) như hiện tại

**Cách chạy:** giữ `tenant_<id8>_<plugin>` và role `<schema>_app`; cấp connection info để plugin login trực tiếp (hoặc dùng secret ngắn hạn); plugin chỉ có `USAGE`/DML trong schema của mình; `public` bị revoke.

**Rủi ro tenant isolation:**

| Rủi ro | Mô tả | Mức | Kiểm soát bắt buộc |
| :--- | :--- | :--- | :--- |
| B-R1 | Cấp nhầm credential của tenant/plugin khác | Critical | Credential gắn `(tenant, plugin)`; kiểm ledger trước khi cấp; test hai tenant cùng plugin. |
| B-R2 | Role có membership vào role khác hoặc `SET ROLE` leo thang | Critical | Không grant membership; `NOINHERIT` nếu cần; audit `pg_auth_members`; test `SET ROLE` thất bại. |
| B-R3 | Plugin dùng `search_path`/tên đầy đủ để đọc schema khác | High | Revoke `USAGE` trên schema khác; `public` revoke; test `permission denied`. |
| B-R4 | Role có `CREATE` trên schema và tạo object giả mạo | Medium | Chỉ grant `CREATE` nếu plugin sở hữu migration; kiểm tra `SECURITY DEFINER`/search_path. |
| B-R5 | Cùng database, plugin dùng `dblink`/FDW nếu extension được cấp | High | Không cấp extension/`postgres_fdw`/`dblink`; audit extension. |
| B-R6 | Backup/restore theo schema dễ sót hoặc lẫn tenant | High | Backup theo schema + verify; test restore một schema. |
| B-R7 | Credential container mode bị lộ qua env/image | Critical | Secret mount read-only; không đưa vào image/log; rotation. |

**Kết luận B:** **ít thay đổi nhất**, tận dụng role/schema hiện có, cô lập tốt hơn A nếu grant đúng. Vẫn là shared database nên rủi ro vận hành/backup/connection pool và rủi ro plugin dùng chung DB. Phù hợp nếu ưu tiên tương thích và giữ chi phí trung bình.

> Lưu ý hiện trạng: phần lớn migration plugin **không** bật `ENABLE ROW LEVEL SECURITY`; cô lập hiện dựa vào schema `tenant_<id8>_<plugin>` + quyền role + `search_path` + tenant predicate do Core sinh (xem [READ-S21-001](../00_READING_GUIDE.md) mục 3). Khi plugin tự viết SQL/ORM, Core không còn sinh tenant predicate, nên **role/schema phải trở thành ranh giới chính**, không được giả định RLS sẽ chặn.

### 9.4. Phương án C — Database-per-Tenant

**Cách chạy:** mỗi tenant một database; plugin của tenant dùng schema riêng trong DB đó; credential theo tenant (hoặc theo tenant+plugin nếu tách schema).

**Rủi ro tenant isolation:**

| Rủi ro | Mô tả | Mức | Kiểm soát bắt buộc |
| :--- | :--- | :--- | :--- |
| C-R1 | Runtime đa tenant giữ credential nhiều DB; plugin độc hại đọc cache và kết nối DB khác | Critical | Credential theo request, TTL ngắn, không cache toàn cục; hoặc tách process theo tenant; test cố gắng kết nối DB khác. |
| C-R2 | Plugin A trong cùng tenant DB đọc bảng plugin B | High | Vẫn cần schema/role per plugin trong DB; không grant `ALL` toàn DB. |
| C-R3 | Migration/backup/restore từng DB bị bỏ sót | High | Registry DB, health, backup tự động, test restore từng DB. |
| C-R4 | Connection pool bùng nổ theo số tenant | High | Pool per tenant có giới hạn, lazy open, đóng khi idle; quota toàn cục. |
| C-R5 | Tenant mới provisioning lỗi giữa chừng | High | Idempotent, trạng thái `PROVISIONING`, fail-closed, rollback. |
| C-R6 | Dữ liệu platform/global phải đồng bộ giữa các DB | Medium | Giữ platform DB riêng; không copy secret; FK cross-DB không có. |

**Kết luận C:** cô lập tenant mạnh, phù hợp tenant lớn/on-prem; chi phí vận hành và độ phức tạp cao. Cần tự động hóa provisioning/migration/backup trước khi chọn.

### 9.5. Phương án D — Database-per-(Tenant, Plugin)

**Cách chạy:** mỗi cặp `(tenant, plugin)` một database; plugin chỉ nhận credential của DB mình.

**Rủi ro tenant isolation:**

| Rủi ro | Mô tả | Mức | Kiểm soát bắt buộc |
| :--- | :--- | :--- | :--- |
| D-R1 | Số lượng DB bùng nổ (9 × N), vượt giới hạn vận hành | High | Chỉ dùng cho tenant lớn; tự động hóa; quota DB. |
| D-R2 | Cross-plugin read gãy hoàn toàn | High | Gateway/view/FDW có kiểm soát; hoặc chấp nhận bỏ tính năng; Q1/Q7. |
| D-R3 | Credential cache chứa nhiều DB; plugin độc hại lặp qua | Critical | Credential theo request/TTL; không cache; process-per-tenant nếu cần. |
| D-R4 | Migration/backup/restore nhiều DB nhất | High | Orchestrator, registry, health, test matrix lớn. |
| D-R5 | Orphan DB/role khi uninstall | High | Lifecycle xóa có backup + audit; không xóa ngay. |
| D-R6 | Chi phí hạ tầng cao | High | Tiering; chỉ tenant trả phí/có yêu cầu pháp lý. |

**Kết luận D:** cô lập mạnh nhất nhưng chi phí vận hành cao nhất; chỉ phù hợp số ít tenant hoặc yêu cầu pháp lý đặc biệt. Không phù hợp làm mặc định cho SaaS nhiều tenant nhỏ.

### 9.6. Phương án E — Hybrid/tiered

**Cách chạy:** mặc định A hoặc B cho tenant nhỏ; C hoặc D cho tenant lớn/theo hợp đồng; registry quyết định routing; fail-closed nếu không xác định.

**Rủi ro:** hai bộ code path, test matrix gấp đôi, rủi ro routing nhầm, migration giữa tier, chi phí vận hành cao. Kiểm soát: registry là nguồn duy nhất, fail-closed, test chuyển tier, rollback. Phù hợp dài hạn nhưng **không nên là bước đầu tiên** khi chưa có mô hình nền tảng ổn định.

### 9.7. Tiêu chí chọn (để người dùng quyết định)

| Ưu tiên | Mô hình nghiêng về |
| :--- | :--- |
| Giữ tương thích hiện trạng, ít rủi ro chuyển đổi | B |
| Chi phí thấp nhất, chấp nhận plugin first-party tin cậy | A |
| Cô lập vật lý theo tenant, tenant lớn/on-prem | C |
| Cô lập tối đa, ít tenant, yêu cầu pháp lý | D |
| SaaS dài hạn có nhiều loại tenant | E (sau khi có B/C ổn định) |

BA **không chọn thay**. Q2 phải được người dùng trả lời trước khi Architect thiết kế.

## 10. Tác động lên 9 plugin, manifest và migration

### 10.1. Danh sách plugin và đặc điểm dữ liệu

| Plugin | Dữ liệu chính | Đọc chéo đang biết | Tác động nếu tự kết nối |
| :--- | :--- | :--- | :--- |
| catalog | Catalog items/types, đơn vị, thuộc tính | Được `form` đọc | Cần connection + ORM/SQL; manifest query có thể giữ hoặc bỏ |
| organization | Org structure, branch, department | Được plugin khác tham chiếu | Cần schema/role; cross-plugin reference |
| employee | Employee, hợp đồng, chấm công liên quan | Được `attendance`, `document-template` đọc | Cần read-only view/gateway cho cross-plugin |
| form | Form definition/submission | Đọc `catalog` | Cần connection; cross-plugin read |
| workflow | Workflow definition/instance/task | Được `attendance` đọc | Cần connection; event Kafka |
| attendance | Chấm công, ca, timesheet, leave | Đọc `employee` | Cần connection; migration lớn; cross-plugin read |
| document-template | Template, render, file | Đọc `employee`/`form` | Cần connection; storage tách khỏi DB |
| in-app-notification | Notification, delivery | Không rõ | Cần connection; ít phức tạp |
| office-webapp | Office document/metadata | Không rõ | Cần connection; storage ngoài DB |

### 10.2. Manifest và query descriptor

| Hạng mục | Hiện trạng | Nếu plugin tự kết nối |
| :--- | :--- | :--- |
| `entities` | Khai báo table/field/storage_scope TENANT | Vẫn cần cho Entity Registry; có thể thêm schema/database/role |
| `queries` | Query descriptor cho Core executor | Có thể giữ cho cross-plugin/sensitive; hoặc bỏ dần cho query nội bộ |
| `migrations` | Version/file/checksum; Core chạy | Nếu plugin tự chạy, cần migration role/connection; history có thể chuyển sang plugin hoặc giữ Core |
| `distribution` | Image registry/repository/tag | Không đổi; nhưng credential/connection không được nhúng image |
| `datasource` | Không có | Cần contract mới hoặc không cần nếu Core cấp runtime connection info |

### 10.3. SDK và plugin runtime

- `plugin-sdk` phải bổ sung JDBC/Agroal/ORM client, config, pool, transaction, tenant context; hoặc cung cấp một lớp `PluginDbClient` mới.
- Runtime `SAAS` một container/version phục vụ nhiều tenant: cần chọn connection theo request; không được giữ một connection toàn cục cho tenant đầu tiên.
- Runtime `SINGLE_COMPANY` in-process: có thể dùng `SET LOCAL ROLE` như D-04 hiện tại; không được static cache connection/role.
- Health/readiness phải phản ánh DB connection của từng plugin; không làm Core DOWN khi một plugin lỗi.

## 11. Tác động lên giao thức hiện hữu

| Kênh | Vai trò hiện tại | Nếu plugin tự kết nối | Phương án cần quyết định | Rủi ro |
| :--- | :--- | :--- | :--- | :--- |
| `PluginDataServiceGrpc` | Đọc/ghi dữ liệu plugin qua descriptor | Có thể bỏ cho query nội bộ; vẫn cần cho cross-plugin read nếu Q1 cho phép | Bỏ hẳn / giữ cross-plugin read / giữ dual-mode chuyển đổi | Bỏ đột ngột làm gãy 9 plugin và cross-plugin |
| Gateway | Proxy gRPC, mTLS/service token | Nếu plugin kết nối DB trực tiếp, Gateway không còn là đường dữ liệu chính | Giữ cho cross-plugin/tenant lớn; hoặc retire sau chuyển đổi | Mất kiểm soát tập trung, khó audit |
| Kafka | Sự kiện bất đồng bộ, outbox | Không phải kênh đọc DB; có thể giữ | Giữ; Q7 xác nhận | Bỏ sẽ mất event-driven/reliability |
| Core Internal Write Proxy | Ghi chéo plugin có kiểm soát | Vẫn cần nếu Q8 cấm ghi trực tiếp | Giữ hoặc mở rộng | Ghi trực tiếp làm mất nhất quán giao dịch |
| Internal HTTP tenant bootstrap | Khởi tạo tenant plugin | Không đổi | Giữ | Không liên quan trực tiếp |

**Đề xuất của BA để Architect cân nhắc (không phải quyết định):** giữ Kafka; giữ Internal Write Proxy cho ghi chéo; giữ `PluginDataServiceGrpc` ở chế độ dual-mode cho cross-plugin read và plugin chưa chuyển đổi; chỉ retire sau khi tất cả plugin chuyển đổi và có test regression. Điều này giảm rủi ro big-bang nhưng kéo dài thời gian có hai mô hình.

## 12. Threat model sơ bộ

| Mã | Mối đe dọa | Tác nhân | Tác động | Kiểm soát đề xuất | Rủi ro còn lại |
| :--- | :--- | :--- | :--- | :--- | :--- |
| T-S21-01 | Đọc chéo tenant do thiếu tenant predicate/RLS/GUC | Plugin lỗi hoặc độc hại | Rò dữ liệu tenant khác | Role/schema/database isolation; RLS `FORCE`; test cross-tenant; không dựa vào GUC đơn thuần | Cấu hình sai grant/policy |
| T-S21-02 | Đọc chéo plugin trong cùng tenant | Plugin độc hại | Lộ dữ liệu module khác | Grant theo bảng; schema/role riêng; view allowlist; audit | View/allowlist cấu hình sai |
| T-S21-03 | SQL injection qua tham số/định danh | Người dùng hoặc plugin | Đọc/ghi/xóa dữ liệu | Parameterized query; allowlist identifier; role least privilege; test injection | SQL động trong plugin |
| T-S21-04 | Credential lộ trong log/env/image/docs | Developer/ops | Toàn bộ dữ liệu plugin/tenant | Secret manager/mount; log redaction; scan image; rotate; test grep | Log của thư viện bên thứ ba |
| T-S21-05 | Đánh cắp credential từ runtime | Kẻ tấn công có quyền process | Kết nối DB trực tiếp | TTL ngắn; revoke; network policy; không cache; audit | Process bị compromise |
| T-S21-06 | DDL phá hoại (DROP/ALTER) | Plugin lỗi/độc hại | Mất dữ liệu | DDL chỉ trong schema; migration role riêng; backup; approval; `REVOKE` quyền owner | Migration độc hại được duyệt |
| T-S21-07 | Migration giả mạo/checksum mismatch | Plugin hoặc supply chain | Schema sai, mất dữ liệu | Checksum SHA-256; history; ký bundle; fail-closed | Khóa ký bị lộ |
| T-S21-08 | Cạn connection pool/long query | Plugin lỗi | Core/tenant khác bị treo | Quota per plugin/tenant; statement timeout; circuit breaker; health | Tải tăng đột biến |
| T-S21-09 | Leo thang quyền qua `SET ROLE`/membership | Plugin độc hại | Đọc/ghi schema khác | Không grant membership; `NOINHERIT`; audit `pg_auth_members`; test | Cấu hình role sai |
| T-S21-10 | Backup/restore rò dữ liệu | Ops/plugin | Lộ dữ liệu tenant | Mã hóa backup; access control; test restore; audit | Backup copy ngoài kiểm soát |
| T-S21-11 | Thiếu audit | Plugin/ops | Không truy vết được sự cố | Audit DDL/credential/cross-tenant; trace_id; retention | Audit log bị sửa |
| T-S21-12 | Supply chain driver/thư viện | Plugin developer | RCE/leak | Dependency scan; version pin; review | Zero-day |

## 13. AC nháp (đề xuất, chưa duyệt)

Tất cả AC dưới đây là **đề xuất của BA** tại thời điểm phân tích; bản chốt nằm ở `CONF-S21-001`. Vì Sprint 21 chủ yếu là backend/hạ tầng, cột Desktop/Mobile ghi N/A kèm lý do; nếu phát sinh admin UI cấu hình connection, phải kiểm cả Desktop ≥1280px và Mobile 390x844.

| Mã | Tiêu chí đo được (đề xuất) | Truy vết | Desktop/Mobile |
| :--- | :--- | :--- | :--- |
| AC-S21-01 | Plugin nhận connection info/secret reference đúng `(tenant, plugin)`; không hardcode; secret không xuất hiện trong log/image/docs; contract có version và lỗi chuẩn hóa. | US-S21-01; BR-S21-06; Q3/Q4 | N/A (backend) |
| AC-S21-02 | Trên PostgreSQL thật, role của tenant A/plugin X không đọc, ghi, sửa, xóa được dữ liệu tenant B/plugin X; thiếu tenant context fail-closed; test cả connection reuse. | US-S21-02; BR-S21-01/02; Q2 | N/A |
| AC-S21-03 | Role plugin không sở hữu bảng, không `SUPERUSER`/`BYPASSRLS`/`CREATEDB`/`CREATEROLE`; không có quyền trên `public`, schema Core, schema plugin khác; truy cập trái phép trả `permission denied`. | US-S21-02/03; BR-S21-05/09; Q2/Q10 | N/A |
| AC-S21-04 | Nếu Q1 cho đọc chéo: chỉ qua view/allowlist/gateway, READ-only, có audit; nếu Q1 cấm: mọi truy cập chéo bị từ chối với mã lỗi xác định. | US-S21-07; BR-S21-04; Q1/Q8 | N/A |
| AC-S21-05 | Credential được cấp khi `ACTIVE`, xoay được, thu hồi khi `DISABLED`/`UNINSTALLED`; sau thu hồi kết nối mới thất bại; không còn secret trong file/log. | US-S21-04; BR-S21-06/07; Q4/Q11 | N/A |
| AC-S21-06 | Migration có một writer duy nhất; checksum/history nhất quán; chạy trùng hoặc checksum sai fail-closed; upgrade/rollback có backup. | US-S21-05/06; BR-S21-08/10; Q5 | N/A |
| AC-S21-07 | DDL chỉ trong schema được cấp; `DROP`/`ALTER` trên `public`/schema Core/schema plugin khác bị từ chối; destructive migration cần backup/approval. | US-S21-05; BR-S21-09/10; Q5/Q6 | N/A |
| AC-S21-08 | Nếu cho SQL/ORM tự do: mọi query dùng tham số hóa/allowlist; test injection không đọc/ghi được ngoài phạm vi; không có dynamic SQL nối chuỗi. | US-S21-01; BR-S21-05; Q6 | N/A |
| AC-S21-09 | Connection quota/timeout/row limit theo plugin/tenant; một plugin chạy query nặng hoặc mở nhiều connection không làm cạn pool của Core/plugin khác. | US-S21-08; BR-S21-11; Q9/Q10 | N/A |
| AC-S21-10 | Read-replica: đọc qua replica, ghi primary; chính sách read-after-write được nêu và test; replica lỗi không làm mất ghi. | US-S21-08; BR-S21-14; Q9 | N/A |
| AC-S21-11 | Một plugin mất DB/treo không làm Core hoặc plugin khác DOWN; health từng plugin phản ánh đúng; circuit breaker hoạt động. | US-S21-08; BR-S21-13; Q10/Q13 | N/A |
| AC-S21-12 | Audit ghi DDL, cấp/xoay/thu hồi credential, cross-plugin access, lỗi xác thực; có tenant/plugin/trace; không chứa secret/PII. | US-S21-03; BR-S21-12; Q10/Q14 | N/A |
| AC-S21-13 | 9 plugin chuyển đổi theo từng đợt; dual-mode gateway + direct; regression `SAAS` và `SINGLE_COMPANY` Pass; plugin chưa chuyển đổi vẫn chạy. | US-S21-09; Q7/Q11/Q12 | N/A trừ khi có UI admin |
| AC-S21-14 | Backup/restore/health theo mô hình DB được chọn; restore drill thành công; runbook có lệnh thật; rollback không mất dữ liệu. | US-S21-06; BR-S21-17; Q13 | N/A |
| AC-S21-15 | Tài liệu developer/deployment cập nhật; ADR sửa AGENTS #24 và `agent_architect.md` mục 2.7 được duyệt; `check-docs` Pass, không link gãy. | Q14; AGENTS #24 | N/A |
| AC-S21-16 | Nếu có UI cấu hình/health connection: Desktop ≥1280px và Mobile 390x844, 0 `console.error`, `#id` ổn định, i18n đầy đủ. | AGENTS UI; Q14 | Desktop và Mobile bắt buộc |

## 14. Rủi ro và biện pháp giảm thiểu

| Mã | Rủi ro | Mức đề xuất | Biện pháp | Owner |
| :--- | :--- | :--- | :--- | :--- |
| R-S21-01 | Rò dữ liệu chéo tenant qua plugin tự kết nối | Critical | Role/schema/database isolation; RLS `FORCE`; test cross-tenant; không dựa duy nhất vào GUC; audit | Architect + QA |
| R-S21-02 | Lộ credential trong log/image/env/docs | Critical | Secret manager/mount; redaction; scan; rotation; test grep | Architect + DevOps |
| R-S21-03 | DDL/DML phá hoại mất dữ liệu tenant | Critical | Migration role riêng; backup; approval; revoke owner; test rollback | Architect + ops |
| R-S21-04 | Hai bên cùng chạy migration gây lệch history | High | Single writer; checksum; lock; fail-closed; test double-run | Architect |
| R-S21-05 | 9 plugin hồi quy hoặc không chuyển đổi kịp | High | Dual-mode; rollout từng plugin; regression suite; feature flag | PM + Developer |
| R-S21-06 | `SAAS` và `SINGLE_COMPANY` lệch hành vi | High | Cùng contract; test cả hai runtime; không phá Sprint 20 | Architect + QA |
| R-S21-07 | Cạn connection pool/long query làm treo nền tảng | High | Quota; timeout; circuit breaker; health; test tải | Architect + ops |
| R-S21-08 | Xung đột rule #24/2.7 không được duyệt | High | CONF gate; ADR; người dùng quyết; không code trước | PM |
| R-S21-09 | Cross-plugin read gãy khi bỏ gateway | High | Giữ gateway/dual-mode; view allowlist; test các luồng đã biết | Architect |
| R-S21-10 | Backup/restore nhiều DB/schema phức tạp | High | Orchestrator; verify checksum; restore drill; runbook | ops |
| R-S21-11 | Audit thiếu hoặc chứa secret/PII | Medium | Audit schema; redaction; retention; test | Architect + QA |
| R-S21-12 | Scope trôi sang MongoDB/Redis/UI | Medium | CONF ghi rõ PostgreSQL-only; thay đổi phải xin duyệt | PM |

## 15. Câu hỏi mở Q1–Q14 (không tự trả lời)

| Mã | Câu hỏi | Chặn | Tài liệu cần trả lời |
| :--- | :--- | :--- | :--- |
| Q1 | Plugin chỉ truy cập dữ liệu của mình, hay đọc chéo plugin/Core? | CONF | CONF mục 5; ANL 8 |
| Q2 | Mô hình CSDL đích A/B/C/D/E? | CONF | CONF mục 5; ANL 9 |
| Q3 | Connection info cấp per plugin/tenant/(tenant, plugin)? Runtime đa tenant chọn thế nào? | CONF | CONF mục 5; ANL 3 |
| Q4 | Ai quản lý credential; rotation/TTL/thu hồi? | CONF | CONF mục 5 |
| Q5 | Ai sở hữu schema/migration; Entity Registry còn vai trò gì? | CONF | CONF mục 5 |
| Q6 | SQL/ORM tự do hay descriptor/allowlist; có DDL không? | DES | CONF mục 5; ANL 12 |
| Q7 | Bỏ/giữ gRPC, Kafka, Internal Write Proxy? | DES | CONF mục 5; ANL 11 |
| Q8 | Ghi chéo plugin trực tiếp hay qua proxy/event? | DES | CONF mục 5; ANL 11 |
| Q9 | Read-replica cấp thế nào; ghi primary; read-after-write? | Triển khai | CONF mục 5 |
| Q10 | Kiểm soát plugin độc hại/lỗi, quota, audit, leak? | Triển khai | CONF mục 5; ANL 12 |
| Q11 | Rollout từng plugin/big-bang; dual-mode/rollback? | Triển khai | CONF mục 5 |
| Q12 | `SINGLE_COMPANY` và `SAAS` dùng cùng cơ chế? | Triển khai | CONF mục 5 |
| Q13 | Ai sở hữu backup/restore/health? | Triển khai | CONF mục 5 |
| Q14 | Bằng chứng nghiệm thu bắt buộc? | Nghiệm thu | CONF mục 5; ANL 13 |

## 16. Truy vết và bước tiếp theo

| Nguồn RAW | ANL | US/BR | AC nháp | Câu hỏi |
| :--- | :--- | :--- | :--- | :--- |
| Mục 1 — connection info, tự kết nối, bỏ trung gian | 1, 2, 3 | US-S21-01/09; BR-S21-01/02 | AC-S21-01/02/13 | Q2/Q3/Q7 |
| Mục 1 — "giao tiếp giữa các plugin" | 2.2, 3.2, 10 | US-S21-07; BR-S21-04 | AC-S21-04 | Q1/Q8 |
| AGENTS #24 / architect 2.7 | 4 | BR-S21-04/09 | AC-S21-04/15 | Q1/Q7/Q8 |
| Tenant isolation | 3.3, 9, 12 | US-S21-02/03; BR-S21-01/02/05 | AC-S21-02/03 | Q2/Q3 |
| Credential | 9, 12 | US-S21-04; BR-S21-06/07 | AC-S21-05 | Q4 |
| Migration/Entity Registry | 3.2, 10 | US-S21-05/06; BR-S21-08/09/15 | AC-S21-06/07/14 | Q5/Q6 |
| 9 plugin/SDK | 10 | US-S21-09; BR-S21-15 | AC-S21-13 | Q7/Q11 |
| Vận hành/kiểm chứng | 11, 12, 13 | US-S21-08/10; BR-S21-11/12/13/14 | AC-S21-09/10/11/12/14 | Q9/Q10/Q13/Q14 |

1. Người dùng trả lời Q1–Q14 tại `CONF-S21-001`; BA cập nhật CONF và AC chốt.
2. PM kiểm gate CONF; chỉ sau đó mới giao Architect viết SOL/ADR/DES.
3. Architect phải trả lời threat model, mô hình DB, credential lifecycle, protocol disposition và rule amendment trước khi code.
4. QA lập test plan cross-tenant/security/E2E trên PostgreSQL/Redis thật; một TR canonical duy nhất.

## 17. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | BA phân tích yêu cầu: problem statement, hiện trạng, persona, US/BR, phân loại dữ liệu, 5 mô hình DB + rủi ro tenant isolation, tác động 9 plugin/protocol, threat model, AC nháp, risk, Q1–Q14 | `sdlc-ba` theo [HANDOFF-S21-001](../01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md) 1.0; dựa trên RAW 0.2 và source baseline `8281238e`; chưa review độc lập |
