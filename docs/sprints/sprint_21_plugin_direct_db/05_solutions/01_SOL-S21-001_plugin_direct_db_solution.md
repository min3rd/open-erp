# Giải Pháp Tổng Thể — Sprint 21: Plugin Tự Kết Nối CSDL Trực Tiếp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S21-001 / Solution / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed, Pending PM đối soát + reviewer độc lập re-check; KHÔNG Design ready, KHÔNG Approved** — 1.3 gỡ gap Entity/Repository: chọn Hướng A (publish artifact SPI + Panache/`@RegisterEntity`, 6 bước activation) để tránh gap TASK-636; không đổi scope/AC; 1.2 sửa 8 finding `REV-S21-003` (3 High); 1.1 reopen theo chỉ thị 2026-12-14; 1.0 giữ lịch sử / 1.3 / 2026-12-14 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; reviewer kỹ thuật độc lập **Pending re-check `REV-S21-003` 1.1**; Design ready **Pending** |
| Đầu vào | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3 (Approved Q1–Q14 + A1 M-12 Phương án B + A2 TASK-627 PII allowlist + A3 100% phạm vi Sprint 21); [HANDOFF-S21-028](./09_HANDOFF-S21-028_architect_100pct_design.md) 1.0; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.5; [TR-S21-001](../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) 1.4; [HANDOFF-S21-027](./08_HANDOFF-S21-027_architect_task625_direct_query_decision.md) 1.0; [TASK-625](../07_items/TASK-625_direct_read_named_query_gap.md) 0.1; [TASK-627](../07_items/TASK-627_cross_plugin_contract_view_pii_gap.md); [ADR-S21-001](./02_ADR-S21-001_plugin_db_access_model.md) 0.9 (bản trước reopen, giữ lịch sử); [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) 0.8 (trước reopen); [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2 (trước reopen); [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12 (trước reopen); [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12 (trước reopen); [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4 (trước reopen); [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) 0.2; [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) 0.1; [BENCH-S21-001](../03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) 0.1 |
| Đọc trước / đọc tiếp | [READ-S21-001](../00_READING_GUIDE.md) · [HANDOFF-S21-002](./00_HANDOFF-S21-002_sdlc_architect_work_order.md) / [ADR-S21-001](./02_ADR-S21-001_plugin_db_access_model.md) · [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) · [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md) · [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) |

> [!IMPORTANT]
> **Đây là đề xuất kiến trúc, chưa phải quyết định đã duyệt.** Q1–Q14 đã được người dùng chốt tại `CONF-S21-001` 1.1. Q13 chốt **plugin tự lo backup/restore/health; Core cấp hạ tầng + giữ backup proof gate/audit**, residual risk đã được chấp nhận. Q14 chốt **E2E + chứng minh bảo mật runtime + một `TR-S21-001` canonical**, là chuẩn bước 08, chưa phải bằng chứng hiện tại. Bản **0.6** đồng bộ **M-06** theo evidence runtime reviewer `evidence_rev_1_2`: `pg_restore` drill/production dùng `--role=<schema>_owner` (giữ `--no-owner --no-privileges --schema`); production drop/reprovision `api_*_v` + re-grant ACL sau restore; preflight DB/schema/owner/membership/object/PUBLIC; `DROP ROLE prs_*` rc=0. **M-07** giữ 0.5 (không thiết kế lại). Bản **0.8** đóng **S-26**: 3 action contract view là first-class trong CHECK/enum, `action varchar(64)`, migration idempotent; `detail.error_code` chỉ mã lỗi gốc; đồng thời sửa **S-25** refs. Đồng bộ với [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) 0.8, [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.8, [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8, [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8, [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; **không đổi baseline kỹ thuật 0.4** (mô hình direct DB/Q1–Q14 giữ nguyên). Các ADR giữ **Proposed**; Architect không tự sửa `AGENTS.md`/rules, không tuyên bố Design ready, không tạo item, không viết code.
>
> **Bản 0.9 (2026-12-09, TASK-625):** chốt hướng **B** cho DIRECT read — migrate read call-site 9 plugin sang SQL/ORM qua **facade dual-mode (`queryId`+SQL)** + `PluginDbClient`/`PluginDbSession`; **không** implement `PluginQueryRegistry` cho production DIRECT. Thêm §8.4: inventory 164 read + 12 cross read + 169 write (static, chưa phải runtime proof), so sánh A/B, phạm vi read-first 3 tranche, contract `totalRows`/`RETURNING`, normalization parity, tenant/pool, rollback `GATEWAY`, test T625-01…07 và residual SDK facade/cross-plugin contract view/write/bulk/pagination. Không hạ AC-S21-13; ở 0.9 M-12 còn là blocker riêng chờ quyết định (đã chốt Phương án B tại CONF 1.3 ở bản 1.0).
>
> **Bản 1.0 (2026-12-12, HANDOFF-S21-028 & CONF-S21-001 1.3):** hoàn thiện thiết kế 100% phạm vi Sprint 21 sau khi người dùng duyệt `CONF-S21-001` 1.3:
> 1. **A1 (`M-12` Phương án B):** chốt `ack-timeout` 1800s > retry/DLQ budget ~1055s, không tự chuyển `FAILED -> OK`, không thêm `LATE_APPLIED`, xử lý ngoại lệ qua **ops replay có kiểm soát** (check inbox/idempotent, `CROSS_PLUGIN_WRITE` audit + alert) với narrow accepted residual.
> 2. **A2 (`TASK-627` Contract Views & PII allowlists):** chốt đầy đủ 10 contract views cho `catalog -> form` (`TENANT_OR_SYSTEM`), `org-structure -> attendance/document-template`, `workflow -> document-template`, `employee -> attendance/document-template` (canonical `api_employee_profile_v` 32 cột PII allowlist thay draft `api_employee_document_v`), `form -> document-template` (`api_form_response_v` 11 cột PII allowlist + `api_form_file_v`), kèm chiến lược `DROP VIEW + CREATE VIEW` khi mở rộng cột.
> 3. **A3 (100% phạm vi Sprint 21 & REV 1.5 / TR 1.4):** đóng `S-33` (dispatch TTL max 60s), `S-35` (gate denylist trước asset + chặn `aud=plugin-dispatch` ngoài dispatch path), `S-30` (legacy `POST /api/v1/internal/entity-write` trên plugin đích chỉ phục vụ `T21-08` `PROXY` rollback trước retire `410`), `OBS-05/06` (`CrossPluginWritePayloadKey` thêm `DECISION`/`REASON`/`CODE`/`TRACE`), đồng bộ `DES-API` §8/§9/§12 (`PLUGIN_NOT_FOUND`, `SUPER_ADMIN`, `PluginDbHealthSummary`, 3 platform list success codes), và thiết kế chi tiết 100% hạ tầng/runtime: PgBouncer `session` + `auth_query` cổng 6432, MinIO/S3 (`openerp-minio`) artifact verifier + client, `VaultSecretStore` KV v2 (`openerp.plugin.db.secret.provider=VAULT`), `postgres-replica` (5433) + `DEDICATED`, Prometheus metrics/alerts, plugin health/backup/restore clients, `PLATFORM_ACCESS` + Core-read log sink và E2E 3 container `T21-11`. Đồng bộ với `ADR-S21-001` 0.9, `ADR-S21-003` 1.2, `DES-ARCH-S21-001` 0.12, `DES-DB-S21-001` 0.12, `DES-API-S21-001` 1.4. Architect không tự ký `Design ready READY` trước `REV-S21-001` 1.6.
>
> **Bản 1.1 (2026-12-14, reopen amendment theo chỉ thị người dùng):** đảo ngược **Q6** (SQL/ORM tự do → Entity/Repository Panache/JPA type-safe, zero khai báo bảng/cột bằng chuỗi) và **Q7** (bỏ gRPC/Proxy giữ Kafka → cross-plugin data chỉ gRPC/Kafka, ZERO REST, map 24 call-site). Quyết định trung tâm tại [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0. Giữ nguyên Q1–Q5/Q8–Q14/A1/A2/phần còn A3, tenant isolation, RLS, backup proof gate, 4 khuôn mẫu API, `ResponseKey`, i18n/Stable ID/Zero-Emoji, pageThrough. Phần S-30 của A3 bị supersede; rollback chuyển sang gRPC gateway mode + feature flag. Primary ghi/replica đọc có read-after-write + fail-closed; ngưỡng scale-out là đề xuất chờ xác nhận. **Scope mới chưa được xác nhận lại; Design ready/QA/DoD vẫn Pending.** Xem mục 15 và [11_DELIVERY-S21-004](./11_DELIVERY-S21-004_architect_rework.md).
>
> **Bất biến không đổi:** mọi truy cập dữ liệu tenant chỉ trong tenant đã xác thực; không tin `tenant_id` client gửi; không đọc bảng platform-admin/toàn cục/tenant khác; backend test trên PostgreSQL/Redis thật, không H2/in-memory; không vi phạm AGENTS.md điều cấm #4 (không DROP/ALTER/gỡ plugin làm mất dữ liệu tenant khi chưa có migration/backup hợp lệ).

## 1. Tóm tắt điều hành

1. Yêu cầu Sprint 21 đảo mô hình truy cập dữ liệu plugin: từ `PluginDataClient → PluginDataServiceGrpc/Gateway → Core PluginDataExecutor` sang **plugin tự mở kết nối PostgreSQL, tự chạy SQL/ORM trong schema `tenant_<id8>_<plugin>` của mình**. Đây là thay đổi **ranh giới tin cậy**, không phải tối ưu hiệu năng.
2. Phương án được đề xuất là **C — plugin tự kết nối dữ liệu của chính mình + đọc Core qua view read-only do Core quản + đọc chéo plugin qua view hợp đồng read-only có allowlist**. Phương án này đáp ứng đồng thời Q1 (đọc bảng Core), Q2 (schema-per-tenant-plugin), Q3 (credential theo cặp), Q6 (SQL/ORM tự do, cấm DDL), Q7/Q8 (bỏ gRPC/Proxy, giữ Kafka), Q11 (dual-mode), Q12 (SaaS + in-process) và Q13 (plugin tự backup/restore/health, Core giữ backup proof gate).
3. Cô lập tenant **không dựa vào GUC do plugin tự set** và **không giả định RLS có sẵn trên bảng plugin**. Ranh giới chính là **schema + role + grant**; Core-table read dùng **view do Core sở hữu, lọc theo ánh xạ `session_user` → tenant**, không đọc GUC. Đây là điểm khác biệt cốt lõi so với mô hình hiện hành.
4. Credential là **role đăng nhập ngắn hạn theo từng `(tenant, plugin)`**, do Core cấp động qua secret manager/Vault hoặc kho mã hóa; TTL/rotation/thu hồi; không cấu hình tĩnh, không log, không nhúng manifest/image. Một runtime plugin/version phục vụ nhiều tenant chọn credential theo request đã xác thực và **không cache toàn cục**.
5. Lộ trình chuyển đổi **từng plugin**, có cờ `GATEWAY` / `DIRECT` / `SHADOW_READ`, canary theo tenant, so sánh kết quả đọc, rollback bằng cờ (dữ liệu giữ nguyên trong cùng schema). 9 plugin được xếp thứ tự theo dependency và rủi ro tại Mục 8.
6. Q13/Q14 đã chốt tại CONF 1.1: backup/restore/health do plugin thực thi, Core giữ **backup proof gate fail-closed** trước DROP/ALTER schema hoặc gỡ plugin; Q14 là chuẩn nghiệm thu bước 08. Điểm còn chặn: **reviewer kỹ thuật độc lập** và **Sprint 20 đang QA FAIL** (không sửa file Sprint 20; mọi thay đổi in-process phải giữ hành vi cũ khi cờ tắt).

## 2. Bối cảnh và vấn đề

### 2.1. Hiện trạng có bằng chứng trong repo

| Thành phần | Hiện trạng | Bằng chứng |
| :--- | :--- | :--- |
| Manifest plugin | `plugin.json` schema 2.0 khai báo `entities`, `queries`, `migrations`, `ui_manifest`, `distribution`; **không có datasource/credential**. | [plugins/attendance/plugin.json](../../../../plugins/attendance/plugin.json) |
| Cấp schema/role | Core tạo schema `tenant_<id8>_<plugin>` và role `<schema>_app`; role bị `REVOKE ALL ON SCHEMA public`; container mode `LOGIN`, in-process `NOLOGIN`. | TenantDatasourceService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`, đã xóa trong Sprint 22) |
| Migration | Core chạy migration từ manifest/bundle, kiểm checksum SHA-256, ghi `plugin_schema_history`; plugin container không chạy Flyway, không giữ quyền DDL. | PluginMigrationExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, đã xóa trong Sprint 22) |
| Truy cập dữ liệu | Plugin SDK gọi `PluginDataClient` → gRPC `PluginDataService`/Gateway → Core `PluginDataExecutor`; Core kiểm identity, tenant ledger, query descriptor, schema đích, set `search_path`/GUC/timeout. | PluginDataGrpcService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java`, đã xóa trong Sprint 22); PluginDataExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java`, đã xóa trong Sprint 22); `PluginDataClient.java` (đã xóa bởi REFACTOR-10; thay bởi facade typed/`PluginRepositoryRegistry` — §15.7) |
| Chặn ghi chéo | `PluginDataExecutor` chặn `WRITE` khi `targetPlugin != identity.pluginKey()`. | `PluginDataExecutor.execute`, nhánh `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED` |
| Ghi chéo có kiểm soát | Core Internal Write Proxy `/api/v1/internal/entity-write/{pluginId}`; form dùng `EntityWriteProxyClient`. | `InternalEntityWriteProxyResource.java`; `EntityWriteProxyClient.java` (cả hai đã xóa/supersede bởi zero-REST gRPC/Kafka — §15.1/§15.7) |
| Đọc chéo plugin | `attendance → employee.assignment.list`; `document-template → employee.get/assignment.list`, `form.response.get/form.file.get`; `form → catalog.types.visible/types.by.code/items.by.type`. | `grep` trên `plugins/*/src/main/java`; PluginDataExecutor.resolve (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java`, đã xóa trong Sprint 22) |
| RLS trên schema plugin | Phần lớn migration plugin không bật `ENABLE ROW LEVEL SECURITY`; chỉ `document-template` có policy. Cô lập hiện dựa vào schema + role + `search_path` + tenant predicate do Core sinh. | READ-S21-001 mục 3; `grep` trên `plugins/*/migrations` |
| Runtime | Một container/plugin/version phục vụ nhiều tenant (`SAAS`); `SINGLE_COMPANY` nạp in-process cùng Core. | [ADR-S20-002](../../sprint_20_one_click_onpremise/05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) |
| SDK | `plugin-sdk` không khai báo Agroal/JDBC/PostgreSQL driver; plugin không có `quarkus.datasource.*`. | [plugins/sdk/pom.xml](../../../../plugins/sdk/pom.xml); `plugins/attendance/src/main/resources/application.properties` |

### 2.2. Vấn đề thực

1. **Giới hạn descriptor**: mọi truy vấn phải khai báo trước trong `plugin.json`; báo cáo phức tạp, join tùy biến, batch lớn hoặc truy vấn mới phải sửa manifest và phát hành phiên bản plugin.
2. **Phụ thuộc Core/Gateway**: thêm một hop mạng/dịch vụ; Core là điểm nghẽn và điểm lỗi; plugin không tự chủ transaction/pool.
3. **Không sở hữu migration**: plugin không dùng được Flyway/ORM migration quen thuộc; mọi thay đổi schema đi qua Core.
4. **Đọc chéo là luồng thật**: nếu bỏ gateway mà không có cơ chế thay thế, ít nhất 3 nhóm luồng gãy.
5. **Rủi ro lớn nhất**: khi plugin có SQL tự do, **GUC `app.current_tenant_id` do plugin tự set không còn là ranh giới bảo mật**; nếu Core-table view/policy dựa vào GUC, plugin độc hại có thể đổi GUC sang tenant khác. Thiết kế phải dùng **ánh xạ role đăng nhập → tenant** và **view do Core sở hữu**, không dựa vào GUC.

### 2.3. Điều không phải vấn đề

- Không phải bug bảo mật hiện tại: RLS/GUC, tenant ledger, cross-plugin WRITE deny, checksum migration đang hoạt động theo thiết kế Sprint 19.
- Không phải yêu cầu bỏ multi-tenant/SaaS; Q12 giữ nguyên.
- Không phải yêu cầu bỏ Kafka; Q7/Q8 giữ Kafka cho event/outbox.
- Không có số đo hiệu năng trong repo; mọi ngưỡng latency/throughput phải đo tại QA, không dùng số liệu suy diễn.

## 3. Mục tiêu, phạm vi và ràng buộc

### 3.1. Mục tiêu

| Mã | Mục tiêu | Truy vết |
| :--- | :--- | :--- |
| G-S21-01 | Plugin tự mở kết nối PostgreSQL, tự chạy SQL/ORM trong schema của mình. | Q1–Q3, Q6, Q12; AC-S21-01/08 |
| G-S21-02 | Cô lập tenant do DB bảo đảm, fail-closed, có test cross-tenant thật. | Q1/Q2/Q10; AC-S21-02/03/04 |
| G-S21-03 | Core sở hữu schema/role/migration history; plugin cung cấp migration + checksum. | Q5/Q6; AC-S21-06/07 |
| G-S21-04 | Bỏ gRPC data gateway/Internal Write Proxy; giữ Kafka cho event/outbox. | Q7/Q8; AC-S21-13 |
| G-S21-05 | Chuyển đổi từng plugin, dual-mode, rollback, không phá SaaS/in-process. | Q11/Q12; AC-S21-13 |
| G-S21-06 | Audit, quota, timeout, credential lifecycle, phát hiện leak. | Q4/Q9/Q10; AC-S21-05/09/10/12 |
| G-S21-07 | Plugin tự backup/restore/health schema của mình bằng role được cấp; Core giữ backup proof gate fail-closed + audit metadata, không sở hữu nội dung backup. | Q13; AC-S21-14/11 |
| G-S21-08 | Bằng chứng nghiệm thu Q14: E2E PostgreSQL/Redis thật, chứng minh cô lập chéo tenant/plugin, DDL denial, không leak credential, một `TR-S21-001` canonical. | Q14; AC-S21-17 |

### 3.2. Phạm vi

- **Trong phạm vi**: PostgreSQL; control plane cấp credential/connection; role/schema/grant/view; migration ownership; SDK DB client; dual-mode; audit/quota/health; tài liệu developer/deployment; đề xuất sửa rule.
- **Ngoài phạm vi**: MongoDB/Redis trực tiếp; nghiệp vụ mới; thay đổi scope Sprint 17/18/20; thay đổi UI nghiệp vụ; bỏ `tenant_id`/RLS; H2/in-memory; per-tenant runtime mới.

### 3.3. Ràng buộc cứng

1. "Đọc cả bảng Core" chỉ trong tenant đã xác thực, read-only, qua role/view/RLS Core cấp; cấm tenant khác/platform-admin; có ma trận và test fail-closed.
2. ADR riêng cho ranh giới Core/Plugin + ma trận quyền truy cập bảng Core; Q1+Q7+Q11 là thay đổi lớn nhất.
3. ADR bắt buộc sửa/thay thế `AGENTS.md` điều cấm #24 và `agent_architect.md` mục 2.7; PM giữ nguyên rule; Architect chỉ soạn nội dung, người dùng duyệt sau.
4. Q13–Q14 đã chốt tại CONF 1.1: thiết kế phải có contract backup/restore/health, backup proof gate fail-closed, audit/alert/residual risk và verification matrix Q14; không thay thế reviewer độc lập, không tuyên bố QA Pass.
5. Q13 không được nới AGENTS.md điều cấm #4: mọi DROP/ALTER schema hoặc gỡ plugin phải có backup proof hợp lệ (tenant scope, checksum, thời điểm, schema fingerprint) hoặc bị chặn.

## 4. Phương án so sánh và quyết định đề xuất

### 4.1. Các phương án

| Mã | Phương án | Cô lập tenant | Cross-plugin/Core | Vận hành | Đáp ứng Q1–Q12 | Kết luận |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| A | Giữ gateway, chỉ tối ưu descriptor/pool | Cao (Core kiểm soát) | Qua gRPC/Proxy | Thấp, ít thay đổi | Không đáp ứng yêu cầu "plugin tự kết nối" | Loại |
| B | Plugin tự kết nối **chỉ dữ liệu của mình**; Core/plugin khác vẫn qua gateway | Cao | Qua gateway | Trung bình | Không đáp ứng Q1/Q7 (bỏ gRPC, đọc Core) | Loại |
| **C** | **Plugin tự kết nối dữ liệu của mình + Core-read view + cross-plugin contract view read-only + backup/health do plugin, Core proof gate** | **Cao (role/schema/view)** | **View do Core quản, allowlist** | **Trung bình–cao** | **Đáp ứng Q1–Q14** | **Chọn** |
| D | Database-per-(tenant, plugin), runtime per tenant | Rất cao | Khó, chi phí cao | Rất cao | Trái Q2/Q12 (không thêm hạ tầng per-tenant) | Loại |
| E | Hybrid/tiered dài hạn | Theo tier | Theo tier | Cao | Chưa cần; Q2/Q12 chọn B | Để sau |

### 4.2. Lý do chọn C

1. **Đáp ứng đúng câu trả lời Q1**: plugin được đọc bảng Core trong cùng tenant, read-only, qua view/role do Core cấp; không đọc tenant khác/platform-admin.
2. **Giữ Q2**: schema `tenant_<id8>_<plugin>` và role theo cặp; không chuyển DB-per-tenant.
3. **Giải quyết Q7/Q8**: bỏ gRPC data gateway/Internal Write Proxy; cross-plugin read thay bằng view hợp đồng read-only; cross-plugin write thay bằng Kafka/outbox.
4. **Giải quyết rủi ro GUC**: Core-table view lọc theo `session_user` → tenant, không theo GUC; plugin không thể spoof bằng `set_config`.
5. **Rollback rẻ**: direct/gateway dùng **cùng schema và cùng bảng**; rollback chỉ đổi cờ, không migrate dữ liệu.
6. **Tận dụng hạ tầng hiện có**: `TenantDatasourceService`, `PluginMigrationExecutor`, `tenant_plugins`, `tenant_database_registry`, outbox/Kafka; không thêm dịch vụ per-tenant.

### 4.3. Điểm không chọn D/E

- D tạo 9×N database/credential, vượt Q12 "không thêm hạ tầng per-tenant" và làm migration/backup/health phức tạp gấp nhiều lần.
- E chỉ phù hợp sau khi C ổn định và có registry routing; không phải bước đầu.
- Tuy nhiên, tenant `DEDICATED` đã opt-in tại [ADR-S19-005](../../sprint_19_platform_hardening/05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md) vẫn được **định tuyến** tới database riêng hiện có; đây là hỗ trợ tương thích, không phải mở rộng mô hình.

## 5. Kiến trúc mục tiêu

### 5.1. Sơ đồ tổng thể

```mermaid
flowchart LR
    UI["Plugin UI / Core UI"] --> GW["Core runtime gateway<br/>(HTTP request routing)"]
    GW --> P["Plugin runtime<br/>(SAAS container hoặc in-process)"]
    P -->|"1. xin credential (control plane)"| C["Core Plugin DB Control Plane<br/>credential + policy + secret store"]
    C -->|"2. secret ngắn hạn"| SM["Vault / Encrypted Secret Store"]
    C -->|"3. ghi audit"| A["core_meta.plugin_db_audit"]
    P -->|"4. JDBC trực tiếp"| DB["PostgreSQL<br/>schema tenant_id8_plugin"]
    P -->|"5. read-only Core views"| CR["core_read.*<br/>(Core sở hữu)"]
    P -->|"6. read-only contract views"| CP["schema plugin đích<br/>api_*_v"]
    P -->|"7. event/outbox"| K["Kafka openerp.events"]
    DB --> CR
    DB --> CP
```

### 5.2. Ranh giới tin cậy

| Vùng | Ai tin ai | Cơ chế |
| :--- | :--- | :--- |
| Core control plane | Core tin secret manager; không tin plugin gửi tenant | Tenant lấy từ token/filter đã xác thực; plugin key đối chiếu token; ledger `ACTIVE`. |
| Plugin runtime | Core tin plugin ở mức "semi-trusted"; plugin có SQL tự do trong schema của mình | Role login ngắn hạn theo `(tenant, plugin)`; không DDL; không quyền schema khác. |
| Core-table read | Core không tin plugin | View do Core sở hữu; lọc theo `session_user` → tenant; grant chỉ trên view. |
| Cross-plugin read | Core không tin plugin | Contract view do Core sở hữu; grant theo consumer cụ thể; không grant bảng gốc. |
| Cross-plugin write | Core không cho phép | Chỉ Kafka/outbox; không direct write. |

### 5.3. Quyết định chính

| Mã | Quyết định | ADR/DES |
| :--- | :--- | :--- |
| D-01 | Plugin sở hữu dữ liệu của mình trong schema `tenant_<id8>_<plugin>`; role/schema là ranh giới chính. | ADR-S21-001, DES-DB-S21-001 |
| D-02 | Core-table read chỉ qua `core_read.*` view read-only; lọc theo `session_user` → tenant; cấm bảng gốc/platform-admin. | ADR-S21-001, DES-DB-S21-001 |
| D-03 | Cross-plugin read chỉ qua contract view read-only, khai báo `cross_plugin_reads`, grant theo consumer; cross-plugin write qua Kafka. | ADR-S21-001/003, DES-DB-S21-001 |
| D-04 | Credential là login role ngắn hạn theo `(tenant, plugin)`, cấp động, TTL/rotation/revocation; không cache toàn cục. | ADR-S21-002, DES-API-S21-001 |
| D-05 | Core sở hữu schema/role/migration history; plugin cung cấp migration + checksum; runtime không DDL. | ADR-S21-002/003, DES-DB-S21-001 |
| D-06 | Bỏ `PluginDataServiceGrpc` + Internal Write Proxy; giữ Kafka; dual-mode `GATEWAY`/`DIRECT`/`SHADOW_READ`. | ADR-S21-003, DES-ARCH-S21-001 |
| D-07 | Giữ SaaS multi-tenant + `SINGLE_COMPANY` in-process; không thêm runtime per-tenant. | ADR-S21-002, DES-ARCH-S21-001 |
| D-08 | Plugin tự backup/restore/health schema/DB của mình bằng role được cấp (không superuser); Core cấp storage/key/restore role tạm, giữ **backup proof gate** (attestation/token do verifier HEAD/checksum/key) và audit metadata, không sở hữu nội dung backup. Restore/drill chỉ trên DB/schema **pre-provisioned**, `pg_restore --role=<schema>_owner --schema`; drill không `--clean`, production `--clean` kèm `--schema`; production drop/reprovision `api_*_v` + post-restore grant; `prs_*` không tạo DB/schema; audit contract view dùng action first-class `RESTORE_CONTRACT_VIEW_*` (M-06/M-07/S-26). | ADR-S21-002 0.8, ADR-S21-003 0.8, DES-DB-S21-001 0.8, DES-API-S21-001 0.8, DES-ARCH-S21-001 0.8 |
| D-09 | Nghiệm thu Q14 bằng E2E PostgreSQL/Redis thật + script cô lập chéo tenant/plugin + DDL denial + credential leak scan; một `TR-S21-001` canonical có ảnh. | SOL mục 12, DES-ARCH/DES-DB/DES-API |
| D-10 | Connection migration/provisioning dùng login role riêng `openerp_provisioner` (member `openerp_migrator` `INHERIT FALSE, SET TRUE`); `openerp_migrator`/`openerp_control`/`openerp_meta` giữ `NOLOGIN`. GUC SUSET (`log_statement`/`log_parameter_max_length`/`log_min_duration_statement`) do DBA/superuser set; control-plane chỉ set GUC user-settable. Role động tạo `NOLOGIN`, chỉ `LOGIN` sau `settings_status=APPLIED` (fail-closed). | ADR-S21-002 mục 2.1/2.10, ADR-S21-003 mục 2.1.2, DES-DB mục 5/12, DES-ARCH mục 5.2 |

## 6. Threat model

| Mã | Mối đe dọa | Tác nhân | Tác động | Kiểm soát | Rủi ro còn lại |
| :--- | :--- | :--- | :--- | :--- | :--- |
| T-S21-01 | Đọc chéo tenant do GUC spoof, credential misroute, grant sai | Plugin lỗi/độc hại | Rò dữ liệu tenant khác | Role login theo cặp; view lọc `session_user`; không grant bảng gốc; test cross-tenant; audit. | Credential bị đánh cắp; cấu hình grant sai. |
| T-S21-02 | Đọc/ghi chéo plugin | Plugin độc hại | Lộ dữ liệu module khác; sai dữ liệu | Contract view read-only; allowlist manifest; không grant bảng gốc; cấm ghi chéo; Kafka cho write. | View hợp đồng cấu hình sai; plugin đích tiêu thụ event sai. |
| T-S21-03 | Lộ credential trong log/image/env/API | Developer/ops | Toàn bộ dữ liệu plugin/tenant | Secret manager; TTL ngắn; redaction; `Cache-Control: no-store`; scan log; rotate/revoke. | Process compromise/heap dump; log thư viện bên thứ ba. |
| T-S21-04 | DDL phá hoại/migration giả mạo | Plugin lỗi/độc hại/supply chain | Mất dữ liệu | Runtime không DDL; Core chạy migration; checksum; advisory lock; backup/approval; audit. | Migration độc hại được duyệt; backup chưa kiểm chứng. |
| T-S21-05 | SQL injection/dynamic identifier | Input người dùng/plugin | Đọc/ghi/xóa ngoài phạm vi | Parameterized query; allowlist identifier; role least privilege; test injection. | Lỗi code plugin; native SQL động. |
| T-S21-06 | Cạn connection/long query/lock | Plugin lỗi | Core/tenant khác treo | `CONNECTION LIMIT`; pool per tenant; timeout; circuit breaker; monitor `pg_stat_activity`. | Plugin tự `SET` timeout; tải tăng đột biến. |
| T-S21-07 | Supply chain driver/bundle/image | Plugin developer | RCE/leak | Pin dependency; checksum/signature; image digest; review. | Zero-day. |
| T-S21-08 | Đọc bảng platform-admin/toàn cục | Plugin độc hại | Lộ dữ liệu platform | Không grant; deny list; test; audit. | Lỗi migration/grant của Core. |
| T-S21-09 | Audit bị sửa/xóa | Plugin/ops | Không truy vết | Audit append-only; log shipping; retention; quyền ghi audit chỉ Core. | DBA có quyền cao. |
| T-S21-10 | Backup/restore rò dữ liệu | Ops/plugin | Lộ dữ liệu tenant | Mã hóa client-side trước upload; storage scoped theo tenant/plugin; restore drill DB riêng, hủy sau drill; audit; không copy sang dev. | Key/storage misconfig; bản backup ngoài retention. |
| T-S21-11 | Protocol retirement làm gãy consumer | Developer/PM | Hồi quy chức năng | Dual-mode; shadow read; canary; regression 9 plugin; rollback cờ. | Consumer chưa được liệt kê. |
| T-S21-12 | Lẫn tenant context in-process/static cache | Plugin lỗi | Rò dữ liệu | Request-scoped context; không static; cache prefix tenant; test 2 tenant. | Plugin tự giữ static state. |
| T-S21-13 | Plugin backup sai/thiếu/corrupt nhưng vẫn qua proof gate | Plugin lỗi/độc hại | Mất dữ liệu tenant khi DROP/ALTER/gỡ plugin | Schema fingerprint + table count + checksum + restore drill + audit; gate fail-closed; runbook/alert. | Checksum chỉ chứng minh byte integrity, không chứng minh đủ nghĩa dữ liệu; residual đã được CONF 1.1 chấp nhận. |
| T-S21-14 | Lạm dụng restore role tạm để DDL ngoài schema | Plugin độc hại/compromise | Sửa/xóa schema khác | Restore role chỉ member `<schema>_owner` của đúng schema; `CONNECTION LIMIT 1`, TTL ngắn, chỉ cấp khi `RESTORING`, terminate/drop sau run, audit. | Cửa sổ restore bị compromise; residual. |
| T-S21-15 | Plugin báo health giả hoặc health report cũ | Plugin lỗi/độc hại | Core đánh giá sai trạng thái | Core aggregate theo `reported_at` + staleness; không coi UP nếu thiếu report mới; alert; audit. | Core không tự query dữ liệu plugin để xác minh; residual. |

**Đánh giá mức độ:** T-S21-01, T-S21-03, T-S21-04, T-S21-13 là **Critical**; T-S21-02, T-S21-06, T-S21-08, T-S21-11, T-S21-14 là **High**. Đây là đánh giá định tính, không phải kết quả đo.

## 7. Quyết định về mô hình dữ liệu

### 7.1. Giữ schema-per-(tenant, plugin)

- Schema: `tenant_<id8>_<plugin>` (ví dụ `tenant_11111111_attendance`).
- Role ổn định: `<schema>_app` — `NOLOGIN` (in-process/khuyến nghị; container legacy có thể `LOGIN` để giữ hành vi Sprint 20), giữ grant DML; dùng cho legacy gateway/in-process `SET LOCAL ROLE`.
- Role đăng nhập ngắn hạn: `pdb_<tenant8>_<pluginhash8>_<generation8>` — `LOGIN`, `VALID UNTIL`, `CONNECTION LIMIT`, là member của `<schema>_app`; dùng cho direct DB.
- Role đọc Core: `tenant_<id8>_reader` — `NOLOGIN`, chỉ `SELECT` trên `core_read.*`; mọi role direct của tenant là member.
- Role quản trị view/function: `openerp_meta` — `NOLOGIN NOBYPASSRLS`, sở hữu `core_meta`, `core_read`, contract view; đọc bảng Core qua grant cột tối thiểu, và policy `USING (true)` có tên **nếu bảng đã bật RLS**; không login.
- Role control-plane: `openerp_control` — `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE`, được `pg_signal_backend`; chỉ Core dùng qua `SET LOCAL ROLE` có audit để tạo/alter/drop role và terminate backend.
- Role migration: `openerp_migrator` — `NOLOGIN`; member `<schema>_owner` (`SET TRUE, INHERIT FALSE`), chỉ Core dùng; không runtime; không `CREATEROLE`. Role `<schema>_owner` sở hữu schema/bảng (Q13 additive).
- Role login provisioning: `openerp_provisioner` — `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, `CONNECTION LIMIT` nhỏ, member `openerp_migrator` (`SET TRUE, INHERIT FALSE`); connection chỉ backend/migration job; audit `MIGRATION_ROLE_USED`; **M-05**.
- GUC SUSET (`log_statement`, `log_parameter_max_length`, `log_min_duration_statement`) do DBA/superuser set (bootstrap + DBA settings job); `openerp_control` chỉ set `search_path`/timeout/`application_name` và membership — **M-02**.

### 7.2. Không dựa vào RLS/GUC cho plugin

- Bảng plugin: cô lập bằng schema + role + grant; **không giả định RLS**; RLS hiện có (document-template) giữ nguyên, không thay thế.
- Bảng Core: RLS hiện hành giữ cho Core runtime; plugin **không đọc bảng gốc**, chỉ đọc view `core_read.*` do Core sở hữu.
- View Core lọc theo `public.op_plugin_tenant()`; hàm này ánh xạ `session_user` (role đăng nhập) → tenant trong `core_meta.plugin_db_role_binding`; không đọc GUC.
- Nếu mapping thiếu/revoked/hết hạn → hàm trả `NULL` → view trả 0 dòng: fail-closed.

### 7.3. Core-table access matrix (tóm tắt)

Chi tiết đầy đủ tại [ADR-S21-001](./02_ADR-S21-001_plugin_db_access_model.md) mục 3 và [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) mục 6.

| Bảng Core | View | Cột | Role nhận | Điều kiện tenant | Audit |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `core_user_scope` | `core_read.user_scope_v` | `user_id`, `primary_branch_id`, `primary_department_id`, `member_branch_ids`, `managed_branch_ids`, `department_ids`, `version`, `updated_at` | `tenant_<id8>_reader` | `tenant_id = op_plugin_tenant()` | `log_statement=all` + audit credential |
| `core_user_manager_edge` | `core_read.user_manager_edge_v` | `manager_user_id`, `subordinate_user_id`, `source`, `updated_at` | `tenant_<id8>_reader` | `tenant_id = op_plugin_tenant()` | như trên |
| `core_department_closure` | `core_read.department_closure_v` | `ancestor_id`, `descendant_id`, `depth` | `tenant_<id8>_reader` | `tenant_id = op_plugin_tenant()` | như trên |

**Cấm tuyệt đối:** `tenants`, `users`, `user_tenants`, `user_credentials`, `user_two_factor`, `user_profiles`, `password_reset_tokens`, `platform_super_admins`, `platform_impersonation_logs`, `platform_audit_logs`, `permissions`, `roles`, `role_permissions`, `user_roles`, `role_data_policies`, `plugin_catalog`, `plugin_versions`, `plugin_ui_slots`, `plugin_credentials`, `plugin_operation_logs`, `tenant_plugins`, `tenant_database_registry`, `event_outbox`, `flyway_schema_history`, `sys_entity_registry`, `plugin_events`, `plugin_event_deliveries`, `plugin_public_sessions`, `core_meta.*`. Danh sách lý do tại ADR-S21-001 mục 3.4.

### 7.4. Cross-plugin read (10 contract view đã chốt `CONF-S21-001` 1.3 — `TASK-627`)

Chi tiết cột allowlist, cột loại trừ, filter SQL, manifest và kịch bản `DROP VIEW + CREATE VIEW` xem tại [ADR-S21-001](./02_ADR-S21-001_plugin_db_access_model.md) §2.6.2 và [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) §7.4 / §7.7.

| Consumer | Producer | Contract view | Phân loại & phạm vi | Điều kiện |
| :--- | :--- | :--- | :--- | :--- |
| `attendance` | `employee` | `api_employee_identity_v`, `api_employee_assignment_v` | `INTERNAL` (8 cột identity; 11 cột assignment) | Manifest `cross_plugin_reads`; grant cho role ổn định `tenant_<id8>_attendance_app`; read-only; không PII. |
| `document-template` | `employee` | `api_employee_profile_v`, `api_employee_assignment_v` | `PII` allowlist A2 (`api_employee_profile_v` 32 cột chuẩn, thay thế draft `api_employee_document_v`; loại trừ `tenant_id`, `photo_url`, `notes`, `scope_sync_status`, `archived_at`, `version`, và bảng `contracts`/`documents`/`consents`/`privacy_requests`); `api_employee_assignment_v` (`INTERNAL`, 11 cột) | Grant cho role ổn định `tenant_<id8>_document_template_app`; `security_barrier=true`; audit `log_statement='all'` + PII log scan; không grant bảng gốc. |
| `document-template` | `form` | `api_form_response_v`, `api_form_file_v` | `PII` allowlist A2 (`api_form_response_v` 11 cột gồm `responder_email`, `answers`, `entity_write_*`; loại trừ `tenant_id`, `ip_hash`, `idempotency_key`, `workflow_instance_id`); `api_form_file_v` (`INTERNAL/PII`, 9 cột gồm `response_id`, `created_at`) | Grant cho role ổn định `tenant_<id8>_document_template_app`; audit; `security_barrier=true`. |
| `form` | `catalog` | `api_catalog_type_v`, `api_catalog_item_v` | `INTERNAL`, chế độ `TENANT_OR_SYSTEM` (`WHERE tenant_id IS NULL OR tenant_id = public.op_plugin_tenant()`): 18 cột type, 18 cột item (loại trừ `created_by`, `updated_by`) | Grant cho role ổn định `tenant_<id8>_form_app`; read-only; hỗ trợ system rows `tenant_id IS NULL`. |
| `attendance`, `document-template` | `org-structure` | `api_org_branch_v` | `INTERNAL`, 9 cột (`id`, `code`, `name`, `phone`, `address`, `is_default`, `status`, `created_at`, `updated_at`) | Grant cho `tenant_<id8>_attendance_app` và `tenant_<id8>_document_template_app`; producer schema `tenant_<id8>_org_structure`. |
| `attendance` | `org-structure` | `api_org_department_v` | `INTERNAL`, 9 cột (`id`, `branch_id`, `parent_id`, `code`, `name`, `manager_user_id`, `status`, `created_at`, `updated_at`) | Grant cho `tenant_<id8>_attendance_app`; read-only. |
| `document-template` | `workflow` | `api_workflow_instance_v` | `INTERNAL`, 10 cột (`id`, `definition_id`, `definition_version`, `status`, `outcome`, `trigger_type`, `source_ref`, `initiated_by`, `created_at`, `completed_at`; loại trừ `context`, `idempotency_key`) | Grant cho `tenant_<id8>_document_template_app`; read-only. |

**Không mặc định grant**: contract phải được khai báo trong manifest của cả producer/consumer và được Core duyệt; nếu thiếu view/version → install/upgrade fail `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`. Khi mở rộng/đổi cột view đã tồn tại phải chạy `DROP VIEW IF EXISTS ...; CREATE VIEW ... WITH (security_barrier = true)` trong transaction provisioning/upgrade. Ghi chéo: chỉ Kafka/outbox (trừ legacy `POST /api/v1/internal/entity-write` tạm thời trên plugin đích chỉ để chạy rollback `PROXY` cho `T21-08` trước P4 theo ADR-S21-003 1.2).

## 8. Lộ trình chuyển đổi 9 plugin

### 8.1. Thứ tự và phạm vi

| Thứ tự | Plugin | Đặc điểm dữ liệu | Cross-plugin liên quan | Rủi ro | Lý do thứ tự |
| ---: | :--- | :--- | :--- | :--- | :--- |
| 1 | catalog | Catalog type/item; ít tenant state | Producer cho form | Thấp | Pilot đọc/ghi đơn giản, nhiều query descriptor. |
| 2 | org-structure | Org structure, branch, department | Không đọc chéo | Thấp | Master data nền, ít phụ thuộc. |
| 3 | in-app-notification | Notification/delivery | Không đọc chéo | Thấp | Ít bảng, không cross-plugin. |
| 4 | employee | Hồ sơ, hợp đồng, assignment | Producer cho attendance/document-template | Trung bình | Cần contract view ổn định trước consumer. |
| 5 | workflow | Definition/instance/task | Event auto entity update | Trung bình | Event contract phải ổn định trước attendance/form. |
| 6 | form | Definition/response/file | Đọc catalog; ghi chéo qua Proxy | Trung bình | Thay Proxy bằng event; contract catalog. |
| 7 | attendance | Chấm công, ca, timesheet, leave | Đọc employee | Cao | Nhiều bảng/query, mobile/kiosk, cross-plugin. |
| 8 | document-template | Template/render/file | Đọc employee/form | Cao | Nhiều contract view, file storage, PII. |
| 9 | office-webapp | Office document/metadata | Không rõ; storage ngoài DB | Trung bình–cao | Cuối cùng, ít phụ thuộc nghiệp vụ. |

### 8.2. Pha chuyển đổi cho mỗi plugin

| Pha | Hoạt động | Điều kiện vào | Rollback |
| :--- | :--- | :--- | :--- |
| P0 | Inventory query/bảng/cross-plugin; đối chiếu manifest; test baseline | Plugin đang `ACTIVE`; có DB test | Không đổi |
| P1 | Tích hợp SDK direct sau cờ, chưa bật production; test local PostgreSQL | P0 xong; DES/API ổn định | Tắt cờ |
| P2 | `SHADOW_READ` trên tenant test: chạy direct + gateway, so sánh row hash/count | P1 pass; gateway còn | Về `GATEWAY` |
| P3 | `DIRECT` canary 1 tenant; monitor lỗi/latency/audit | P2 mismatch dưới ngưỡng; cross-tenant pass | Về `GATEWAY` |
| P4 | `DIRECT` toàn bộ tenant của plugin; tắt gateway path cho plugin | P3 ổn định; QA pass | Về `GATEWAY` |
| P5 | Xóa code/manifest query descriptor không dùng; cập nhật docs | Tất cả plugin P4; không còn consumer gateway | Giữ tag/backup |

**Go/no-go:** cross-tenant 0 rò; credential leak 0; DDL runtime bị từ chối; shadow mismatch dưới ngưỡng do QA chốt; **backup proof gate chặn đúng khi thiếu/stale/mismatch; restore drill thành công; health aggregate phản ánh đúng trạng thái stale/UP/DOWN**; không có Critical/High mới; rollback drill pass. Không đặt ngưỡng số khi chưa đo; QA ghi ngưỡng thực tế trong `TP-S21-001`.

### 8.3. Dual-mode và rollback

- Cột `tenant_plugins.data_access_mode`: `GATEWAY` (mặc định), `DIRECT`, `SHADOW_READ`; global kill switch `openerp.plugin.db.direct-enabled=false` buộc `GATEWAY`.
- `SHADOW_READ` chỉ cho đọc; write luôn direct khi đã canary. Không dual-write (tránh side effect).
- Rollback: đặt `GATEWAY`, đóng pool direct, thu hồi credential; dữ liệu vẫn trong cùng schema; không migrate ngược.
- Nếu direct write gây sai dữ liệu: restore từ backup `VERIFIED` theo Q13; chặn plugin ở `last_error_code`; nếu không có backup hợp lệ → fail-closed, không drop/alter schema.

### 8.4. Quyết định DIRECT read cho TASK-625 (2026-12-09)

#### 8.4.1. Vấn đề và evidence hiện hành

Local V11 drill (HANDOFF-S21-021, `S21-021_07_shadow_runtime.log`) chứng minh mode API 8/9 plugin chuyển được `GATEWAY → SHADOW_READ → DIRECT → GATEWAY`, nhưng **DIRECT read thật 0/9**: `DirectPluginDataAccess` chỉ dịch named query khi có `PluginQueryRegistry`; repo không có implementation. Shadow read của `employee.list` và `catalog.types.visible` đã fallback gateway với `PLUGIN_DATA_PROTOCOL_RETIRED`. TASK-625 0.1 đang mở High; đây là blocker runtime của TASK-611/AC-S21-13, không phải lỗi của rollout mode API.

Static inventory ngày 2026-12-09 (parse `plugin.json` + grep literal call-site trong `plugins/*/src/main/java`; **chưa phải bằng chứng runtime**):

| Plugin | Read ID dùng | Write ID dùng | Cross-plugin read ID | Manifest read/write | Ghi chú |
| :--- | ---: | ---: | ---: | ---: | :--- |
| catalog | 42 | 35 | 0 | 46/35 | Producer catalog; form đọc chéo 3 query |
| organization | 10 | 11 | 0 | 12/11 | Producer org; attendance/document-template đọc chéo |
| in-app-notification | 3 | 7 | 0 | 3/7 | Ít bảng |
| employee | 29 | 35 | 0 | 30/35 | Producer employee; attendance/document-template đọc chéo |
| workflow | 11 | 8 | 0 | 13/11 | Producer workflow; document-template đọc chéo |
| form | 8 | 7 | 3 | 9/7 | Cross read catalog |
| attendance | 33 | 33 | 3 | 35/35 | Cross read employee + organization |
| document-template | 23 | 27 | 6 | 24/27 | Cross read employee/form/workflow/organization |
| office-webapp | 5 | 6 | 0 | 5/6 | Ít phụ thuộc |
| **Tổng** | **164** | **169** | **12** | **177/174** | 345/351 ID có call-site literal; inventory có thể chưa phủ ID sinh động |

Số liệu dùng để lập kế hoạch và kiểm đếm, không dùng để tuyên bố plugin đã DIRECT. Trước khi code, Developer phải lập inventory runtime theo endpoint thực tế (P0) và đối chiếu lại.

#### 8.4.2. So sánh hai hướng

| Tiêu chí | A — implement `PluginQueryRegistry` + direct named query | B — migrate call-site sang SQL/ORM qua `PluginDbClient`/`PluginDbSession` |
| :--- | :--- | :--- |
| Contract response | Giữ tên `queryId` và `PluginQueryResult`, nhưng SPI hiện tại chỉ có `sql`/`parameterOrder`/`write`; **không** có count SQL và không giữ row `RETURNING`. `DirectPluginDataAccess.write` trả `rows = []`, `totalRows = 0`; nhiều call-site dùng `first()` sau write và `totalRows()` để phân trang. Muốn giữ contract phải mở rộng SPI + sửa SDK. | Mỗi call-site chọn đúng API: read dùng `query`/`queryPage`; write có `RETURNING` dùng `queryMapsPrimary`/`session.queryMaps`; list dùng count thật. Contract được bảo vệ tường minh, có test từng query. |
| Tenant isolation/GUC | Compiler của Core sinh predicate `current_setting('app.tenant_id')::uuid`; direct pool hiện **không** set GUC này. Dùng lại compiler phải set GUC (dựa vào GUC, trái hướng DES-ARCH §6.1/§7) hoặc sửa compiler để bind tenant — thay đổi shared code. | SQL tường minh, bind `tenant_id` từ `TenantContext` hoặc dựa schema-per-tenant; không phụ thuộc GUC; cross-plugin chỉ qua contract view lọc `op_plugin_tenant()`. |
| Manifest/runtime dependency | `plugin.json` chỉ publish trong Core DB, **không đóng gói trong jar plugin**; SDK không có `PluginManifest`/`PluginQueryCompiler`. Dùng descriptor ở direct runtime phải bundle manifest + move/port compiler (~840 dòng, phụ thuộc protobuf `Value`) thành module dùng chung hoặc duplicate — một contract mới cần review bảo mật. | Không cần manifest/compiler ở runtime; SQL là code plugin, review theo từng call-site; descriptor vẫn chỉ phục vụ `GATEWAY`. |
| Cross-plugin read | Registry chỉ compile được query của chính plugin; không thể đọc bảng producer khác. 12 cross read vẫn phải chuyển sang contract view. | Cùng giải pháp: SQL trên `tenant_<id8>_<producer>.api_*_v` với grant ổn định; không grant bảng gốc. |
| Pool/quota | Dùng `PluginDbClient`; không đổi pool. | Dùng `PluginDbClient` làm engine direct; không đổi pool. |
| Dual-mode/rollback | Facade `PluginDataAccess` giữ nguyên named-query; registry dịch trong DIRECT; rollback `GATEWAY` không cần sửa call-site. | Call-site **không được gọi thẳng `PluginDbClient`** nếu plugin còn hỗ trợ `GATEWAY`/`SHADOW_READ`; phải gọi facade dual-mode (`queryId` cho gateway + SQL cho direct). Nếu gọi thẳng, mode GATEWAY/SHADOW và rollback bị vô hiệu. Cần bổ sung API SDK. |
| Migration/rollback | Không migration DB; nhưng thêm registry/compiler/codegen và giữ descriptor trong direct path; rollback `GATEWAY`. | Không migration DB; code-only; rollback `GATEWAY` nhờ facade dual-mode; giữ gateway/descriptor đến P4. |
| Công sức/rủi ro | Registry definition phải tái hiện semantics descriptor: optional filter, search, sort động, `IN` động, `TREE`/`MERGED_LIST`, tenant scope. Static `sql` + `parameterOrder` không đủ cho `IN` động; hand-write dễ lệch, codegen phải move/port Core compiler + manifest bundling + SDK count/returning. Rủi ro drift compiler, kéo dài descriptor/P4. | 164 read + 12 cross read trong TASK-625; 169 write ở item sau; cộng API facade dual-mode. Mỗi call-site chỉ viết SQL cho tham số thực dùng, xử lý `IN` động bằng helper parameterized; nhiều điểm sửa nhưng độc lập, dễ test/rollback theo plugin; đúng ADR-S21-003/Q6. |
| Test direct-vs-gateway | Có thể đạt parity nếu generated từ cùng compiler, nhưng vẫn phải xử lý count/returning/normalization. | Shadow fallback=0/mismatch=0 cho từng read ID; test riêng count, kiểu dữ liệu, pagination, tenant A/B. |

#### 8.4.3. Quyết định

**Chọn B — migrate read call-site sang SQL/ORM qua `PluginDbClient`/`PluginDbSession`; không implement `PluginQueryRegistry` cho production DIRECT.**

Lý do:

1. **Đúng quyết định Q6/ADR-S21-003:** direct dùng SQL/ORM; query descriptor chỉ giữ cho legacy `GATEWAY` và có thể bỏ sau P4. Registry là SPI tùy chọn chuyển tiếp, không phải kiến trúc đích.
2. **Không che giấu contract gap:** SPI hiện tại không giữ `totalRows` và row `RETURNING`; `DirectPluginDataAccess.write` làm mất kết quả insert/update. Chọn B buộc xử lý đúng các contract này thay vì mở rộng một SPI deprecated.
3. **Registry không thay thế được compiler cho query phức tạp:** descriptor hỗ trợ optional filter, search, sort động, `IN` động, `TREE`/`MERGED_LIST`; registry static SQL phải viết lại toàn bộ semantics hoặc sinh từ Core compiler — tức quay lại shared compiler. B viết SQL theo call-site thực dùng nên đơn giản và kiểm chứng được hơn.
4. **Không tạo shared compiler mới:** `PluginQueryCompiler`/`PluginManifest` nằm trong Core, phụ thuộc protobuf; move/port sang SDK là thay đổi contract dùng chung, cần ADR/review riêng và làm tăng rủi ro drift giữa gateway/direct.
5. **Cross-plugin read không giải quyết được bằng registry nội bộ:** schema isolation chỉ cho phép contract view; 12 cross read vẫn phải viết SQL trên view. A không làm giảm phần việc này.
6. **Rollback vẫn giữ được nếu dùng facade dual-mode:** B yêu cầu bổ sung API SDK nhận cặp `queryId` (cho gateway) + SQL (cho direct), không cho call-site gọi thẳng `PluginDbClient` khi plugin còn `GATEWAY`/`SHADOW_READ`. Khi đó rollback `GATEWAY` không cần sửa call-site. A cũng giữ được rollback nhưng phải nuôi registry/compiler.
7. **Phạm vi rõ:** B không đổi DB, không đổi mode API; từng plugin/từng read query có thể test và rollback độc lập. Nếu PM không duyệt API facade dual-mode, B chỉ được dùng cho code permanently direct và **không** đáp ứng AC-S21-13; khi đó dừng, không tự hạ AC.

Không chọn A trong Sprint 21. Nếu sau này cần giảm công sức migrate hàng loạt, phải có ADR riêng cho shared query compiler và được người dùng/PM duyệt; không dùng quyết định này làm tiền lệ.

#### 8.4.4. Phạm vi TASK-625

1. **TASK-625 chỉ migrate READ call-site** của 9 plugin; **không** migrate write call-site trong task này. Read call-site dùng **facade dual-mode** (`queryId` + SQL) để `GATEWAY`/`SHADOW_READ` vẫn chạy gateway và `DIRECT` chạy `PluginDbClient`; không gọi thẳng `PluginDbClient` trong code còn rollback. Write vẫn là named query và sẽ fail-closed 410 khi mode `DIRECT`; vì vậy `DIRECT` chỉ dùng cho drill read-only, **không** bật production cho đến khi có item migrate write.
2. Thứ tự plugin theo §8.1 (catalog → org-structure → in-app-notification → employee → workflow → form → attendance → document-template → office-webapp). Đề nghị PM chia 3 tranche để review/QA:
   - **T1:** catalog, organization, in-app-notification; chuẩn bị contract view catalog/organization cho T2/T3 (chưa có cross read consumer trong tranche này).
   - **T2:** employee, workflow, form; kèm form → catalog cross read sau khi contract view catalog được duyệt.
   - **T3:** attendance, document-template, office-webapp; kèm attendance → employee/organization và document-template → employee/form/workflow/organization cross read sau khi contract view được duyệt.
3. Mỗi plugin chỉ được coi là "read-migrated" khi **tất cả read call-site trong inventory P0 của plugin** được chuyển sang facade dual-mode (SQL direct chạy qua `PluginDbClient`/`PluginDbSession`) và shadow fallback=0/mismatch=0 cho đúng tập query đó. Query chưa migrate phải được liệt kê residual; không được trả kết quả giả hoặc fallback im lặng.
4. **Cross-plugin read là dependency, không phải grant mặc định:** 12 query ID phải đọc qua contract view. Nếu view/columns chưa được duyệt (DES-DB §7.7), phần read path tương ứng ghi `Blocked`, không Pass; không grant bảng gốc và không đọc schema producer trực tiếp.
5. **Full DIRECT production gate** (ngoài TASK-625) yêu cầu thêm: migrate 169 write call-site (item riêng), contract view cross-plugin đầy đủ, bulk/export row limit, và QA E2E. Không tuyên bố AC-S21-13 đóng từ TASK-625.

#### 8.4.5. Contract response và thay đổi SDK

1. **Facade dual-mode (bắt buộc):** bổ sung API SDK để call-site khai báo **cặp** `queryId` (descriptor cho gateway) + SQL direct. Ví dụ đề xuất:
   ```java
   record PluginSqlQuery(String sql, String countSql, List<Object> args,
                         List<Object> countArgs, boolean write, boolean returnsRows) {}

   // PluginDataAccess / PluginDataClient
   PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams, boolean primary);
   PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams);
   ```
   - `GATEWAY`: chỉ gọi gateway bằng `queryId` + `gatewayParams`; SQL/args bị bỏ qua.
   - `SHADOW_READ`: gọi gateway + direct SQL; trả gateway; so sánh hash/count và metric fallback/mismatch.
   - `DIRECT`: chỉ chạy direct SQL qua `PluginDbClient`/`PluginDbSession` với `args`/`countArgs`.
   - Call-site tự build SQL/args theo tham số thực dùng, nên hỗ trợ `IN` động/optional filter/search/sort mà không cần compiler. Cross-plugin SQL dùng schema name build từ tenant id + producer key đã validate.
   - Call-site **không** gọi thẳng `PluginDbClient` nếu plugin còn `GATEWAY`/`SHADOW_READ`; nếu gọi thẳng, rollback/config mode bị vô hiệu và vi phạm AC-S21-13.
   - Descriptor `queryId` vẫn phải tồn tại trong manifest cho đến P4; đây là lý do TASK-625 không xóa `queries`.
   - Hiện thực: `GatewayPluginDataAccess` bỏ qua SQL và gọi gateway theo `queryId`; `DirectPluginDataAccess` chạy SQL qua `PluginDbClient`; `ShadowPluginDataAccess` chạy cả hai và trả gateway; `PluginDataClient` thêm overload delegate. Các method named-query cũ của `DirectPluginDataAccess` vẫn trả 410.
2. **`PluginQueryResult`:** `rows` là page hiện tại; `totalRows` là tổng bản ghi cho LIST; `affectedRows` cho WRITE. Direct read/list phải trả `totalRows` thật bằng count SQL trên **cùng connection** với page (không dùng `rows.size()` thay total). Bổ sung:
   - `PluginDbClient.queryPage(String sql, String countSql, List<Object> args, List<Object> countArgs, RowMapper<T> mapper, boolean primary)` trả `PageResult<T>(rows, totalRows)`, đọc page + count trên một connection (primary nếu trong read-after-write window hoặc `primary=true`).
   - `PluginDbSession` có `queryPage(String sql, String countSql, List<Object> args, List<Object> countArgs, RowMapper<T> mapper)` tương đương cho transaction.
3. **Write có `RETURNING`:** gateway descriptor mặc định `RETURNING` primary key, nên direct SQL của write phải có `RETURNING` tương ứng và dùng `queryMapsPrimary`/`session.queryMaps` để giữ row; **không** dùng `update()` rồi trả `rows=[]`. Không đổi `DirectPluginDataAccess` named-query trong TASK-625; named query vẫn 410.
4. **Normalization parity:** `PluginDbClient.readRow` phải chuẩn hóa giống `PluginDataExecutor.plain(Object)`: `Timestamp`/`OffsetDateTime`/`LocalDateTime` → ISO string, `LocalDate` → ISO string, `Time`/`OffsetTime` → string, `byte[]` → Base64, `Array` → `List<String>`, `PGobject` → value. Thiếu parity thì shadow hash sẽ mismatch dù dữ liệu đúng.
5. **Pagination:** giữ đúng semantics hiện hành của gateway (`page` 0-based, `page * size`). Không tự "sửa" call-site dùng page 1-based trong TASK-625 vì sẽ đổi kết quả người dùng; ghi residual và test parity.
6. **Parameterized/identifier:** mọi value bind qua `PreparedStatement`; identifier cố định trong code; cấm nối chuỗi từ input. Cross-plugin dùng schema name build từ tenant id + producer key đã validate, không lấy từ request.
7. **Row limit:** `maxRows` theo policy; query bulk/export phải `pageThrough` hoặc phân trang, không hardcode `size = 100`, không chỉ đọc trang 1.

#### 8.4.6. Tenant isolation và pool

- Tenant chỉ từ `TenantContext`/in-process context đã xác thực; không nhận `tenant_id` từ body/query/param nghiệp vụ.
- Pool giữ nguyên per `(tenant, plugin)`; không mở datasource mới, không dùng pool Core. `PluginDbClient` đã chọn pool theo tenant; SQL read/write không được vượt `maxRows`/timeout policy.
- Bảng plugin có cột `tenant_id`: predicate `tenant_id = ?` bind từ context là defense-in-depth (schema-per-tenant vẫn là ranh giới chính). Cross-plugin chỉ đọc contract view, view lọc `op_plugin_tenant()`; `TENANT_OR_SYSTEM` phải giữ cả row hệ thống (`tenant_id IS NULL`) nếu query gốc trả chúng.
- Không dựa vào GUC `app.tenant_id`/`app.current_tenant_id` cho direct read; test tenant A/B, thiếu mapping 0 row, không đọc schema tenant khác.

#### 8.4.7. Rollout, rollback và migration

| Hạng mục | Quyết định |
| :--- | :--- |
| DB migration | Không có migration bảng/cột/index/role/RLS cho TASK-625; contract view (nếu bổ sung) do provisioning Core quản theo DES-DB §7. |
| Code | Read call-site dùng facade dual-mode (`queryId` + SQL); direct engine là `PluginDbClient`/`PluginDbSession`; `DirectPluginDataAccess` giữ fail-closed 410; `PluginQueryRegistry` không có implementation production. |
| Rollback | Đặt `GATEWAY` (hoặc `plugin.data.direct-enabled=false`); giữ `PluginDataClient`/gateway/descriptor đến P4; dữ liệu không đổi; không cần migrate ngược. |
| DIRECT drill | Chỉ read-only; set `DIRECT`, gọi endpoint read đã migrate, rollback `GATEWAY`. Không gọi write trong DIRECT khi write chưa migrate. |
| Production DIRECT | Chỉ sau khi read + write call-site của plugin đã migrate, contract view cross-plugin đầy đủ, QA pass; PM cấp item write và gate. |

#### 8.4.8. Kiểm chứng, evidence và residual

**Kiểm chứng tối thiểu cho mỗi plugin/tranche (PostgreSQL thật, không H2/mock):**

| Mã | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| T625-01 | Shadow read toàn bộ read ID đã migrate | Direct branch chạy; `fallback=0`, `mismatch=0`; gateway result vẫn trả cho người dùng. |
| T625-02 | Direct read drill read-only | Set `DIRECT`, gọi endpoint read; response đúng contract (`rows`, `totalRows`, kiểu dữ liệu); rollback `GATEWAY` 200. |
| T625-03 | Tenant A/B | Role/pool A không đọc dữ liệu B; thiếu mapping 0 row; cross-plugin view chỉ trả tenant hiện tại. |
| T625-04 | Contract parity | Count `totalRows` khớp gateway; tên cột/kiểu dữ liệu khớp; pagination `page/size` khớp; không mất row `RETURNING` ở write (khi item write chạy). |
| T625-05 | Cross-plugin denial/allow | Không grant bảng gốc; contract view thiếu/khác version fail-closed; query cross-plugin chưa có view ghi `Blocked`, không Pass. |
| T625-06 | Rollback | `GATEWAY`/kill switch trả lại hành vi cũ; không lỗi dữ liệu; audit mode giữ nguyên. |
| T625-07 | Facade dual-mode routing | `GATEWAY` chỉ gọi gateway (SQL không chạy); `SHADOW_READ` gọi cả hai, trả gateway; `DIRECT` chỉ direct SQL; rollback không cần sửa call-site. |

Evidence phải ghi `query_id`, tenant, plugin, `fallback`, `mismatch`, thời điểm, môi trường PostgreSQL/Redis thật; nhúng vào **một** `TR-S21-001` canonical. Không dùng log build/package thay runtime.

**Residual/blocker phải báo PM:**

1. **Write call-site 169 ID chưa migrate:** DIRECT production sẽ 410 ở write; cần item riêng và test `RETURNING`/idempotency.
2. **SDK facade dual-mode chưa có trong write scope TASK-625:** TASK-625 hiện chỉ cho phép SDK `DirectPluginDataAccess`/`PluginQueryRegistry`; facade `queryId`+SQL trên `PluginDataAccess`/`PluginDataClient` cần PM cấp/expand item SDK trước khi Developer sửa call-site. Nếu không, B không giữ được rollback và phải dừng.
3. **Cross-plugin contract view (`TASK-627` — đã chốt `CONF-S21-001` 1.3 A2):** allowlist cột cho 10 contract views (`TENANT_OR_SYSTEM` của `catalog`, `org-structure`, `workflow`, `api_employee_profile_v`, `api_form_response_v`, `api_form_file_v`, `api_employee_assignment_v`) đã được người dùng duyệt và đặc tả đầy đủ tại `ADR-S21-001` 0.9 & `DES-DB-S21-001` 0.12; Developer cần cập nhật `PluginDbContractCatalog`, `PluginDbContractViewService` (`DROP VIEW + CREATE VIEW`), manifest `plugin.json` liên quan và test parity (không còn `Blocked`).
4. **Bulk/export:** direct row limit/`pageThrough` phải được test; không hardcode size.
5. **Pagination semantics:** call-site page 0-based/1-based không đồng nhất; giữ nguyên hành vi gateway trong TASK-625, ghi residual.
6. **Test doubles:** plugin test hiện mock `PluginDataClient`; migrate sang facade/`PluginDbClient` cần PostgreSQL thật hoặc test slice phù hợp, không H2/mock DB cho luồng chính.
7. **M-12 (`CONF-S21-001` 1.3 A1 — Phương án B đã chốt):** giữ `ack-timeout` 1800s > retry/DLQ budget (~1055s), không auto `FAILED -> OK`, không `LATE_APPLIED`; xử lý ngoại lệ cực hiếm bằng **ops replay có kiểm soát** (kiểm tra inbox/idempotent, audit `CROSS_PLUGIN_WRITE`, alert) và ghi narrow accepted residual (`R-S21-19`). Chi tiết tại `DES-ARCH-S21-001` 0.12 §16.11 và `ADR-S21-003` 1.2 §2.2.3.

## 9. Kiểm soát bảo mật và vận hành

### 9.1. Credential lifecycle

| Giai đoạn | Hành vi | Điều kiện |
| :--- | :--- | :--- |
| Cấp | Core tạo login role generation mới, grant vào `<schema>_app` + `tenant_<id8>_reader`, sinh secret, lưu secret store, trả descriptor một lần. | `tenant_plugins.status=ACTIVE`; policy/quota pass; token hợp lệ. |
| Sử dụng | Plugin mở pool per tenant; TTL ngắn; không log; `application_name` có tenant/plugin. | Descriptor còn hạn; `session_user` khớp role. |
| Rotation | Core tạo generation mới trước hết hạn; generation cũ `VALID UNTIL` + grace; sau grace `pg_terminate_backend` + drop role. | Job rotation; audit. |
| Thu hồi | Disable/uninstall/tenant lock: mapping `REVOKED`, role `VALID UNTIL now`, terminate backend, xóa secret, audit. | Sự kiện lifecycle. |
| Hết hạn | Descriptor hết hạn; plugin xin lại; credential cũ bị từ chối. | TTL. |

### 9.2. Quota và timeout

- `ALTER ROLE <role> CONNECTION LIMIT <n>` theo `(tenant, plugin)`; pool max per tenant; global policy `plugin_db_connection_policy`.
- Role default: `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout`, `temp_file_limit`, `work_mem`; plugin có thể `SET` lại, nên đây là **best-effort**, không phải ranh giới bảo mật cứng.
- Monitor `pg_stat_activity`; Core job terminate query/connection vượt ngưỡng; circuit breaker ở SDK/plugin.
- Row limit: SDK `max_rows` + review; DB không ép được row count cho SQL tự do; ghi rõ residual risk.

### 9.3. Audit và phát hiện leak

- `log_statement='all'` (giá trị hợp lệ; **M-01**), `log_parameter_max_length=0`, `log_min_duration_statement=-1` cho `pdb_*`/`pbk_*`/`prs_*`; `log_statement='ddl'` cho `openerp_provisioner`; DBA/superuser set (SUSET) qua bootstrap + DBA settings job; `openerp_control` **không** set SUSET (**M-02**). `log_line_prefix` có `%a` (application_name). pgaudit tùy chọn `read,write,ddl,role`.
- Core audit `core_meta.plugin_db_audit` cho issue/rotate/revoke/deny/expire/leak/control/migration/meta/log-settings; DDL/migration trong `core_meta.plugin_migration_run` + `plugin_schema_history`; grant sequence audit bắt buộc (**M-04**).
- Không log secret; DTO secret có `toString` redacted; response `Cache-Control: no-store`; test grep log/image/docs. Log literal/PII residual: parameterized SQL, che log sink, retention, QA scan (S-07).
- `PluginDbCredentialLeakJob` quét log sink theo mẫu `password=`, `:password@`, secret fingerprint; phát hiện thì revoke + alert + audit `CREDENTIAL_LEAK_DETECTED`. Chi tiết DES-DB/DES-ARCH.

### 9.4. Read replica (Q9)

- Ghi primary; đọc replica nếu policy bật và descriptor có replica.
- Sau write, SDK đặt `primaryUntil = now + read_after_write_window_ms` cho `(tenant, plugin)`; trong cửa sổ đọc primary.
- Replica lỗi: fallback primary cho đọc (metric), không ảnh hưởng ghi; nếu policy `strict_replica` thì trả lỗi đọc có mã, ghi vẫn primary.
- Không đặt ngưỡng lag khi chưa đo; QA đo và ghi trong TR.

### 9.5. Backup/restore/health (Q13) — tóm tắt

Chi tiết tại [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) mục 2.11, [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) mục 3.8–3.10/11/13 và [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) mục 10–12.

| Hạng mục | Quyết định Q13 |
| :--- | :--- |
| Owner nghiệp vụ | Plugin chịu trách nhiệm backup/restore/health schema/DB của mình; runbook + restore drill + xác minh dữ liệu thuộc plugin. |
| Hạ tầng Core | Core cấp storage (`S3/MinIO` qua `openerp-minio` profile `storage`/`full` hoặc `FILE`), upload credential scoped create-only, encryption key/public key, `VaultSecretStore` (`openerp.plugin.db.secret.provider=VAULT` KV v2) hoặc `ENCRYPTED_DATABASE`, PgBouncer (`pool_mode=session` + `auth_query` cổng `6432`), `postgres-replica` (cổng `5433`), control plane backup/restore run, restore role tạm, audit (`PLATFORM_ACCESS`, Core-read log sink), Prometheus metrics/alerts, health aggregate. |
| Nội dung backup | Core **không** lưu dump trong DB; chỉ lưu metadata (`core_meta.plugin_db_backup`): tenant/plugin/schema, location URI, checksum, size, format, encryption/key id, schema fingerprint, taken_at, retention_until, status, verification method. Verifier có thể đọc transient để tính lại checksum rồi bỏ, không sở hữu bản sao. |
| Định dạng/mã hóa | `pg_dump --format=custom --schema=<schema> --no-owner --no-privileges` (kèm TOC/exclude filter loại `api_*_v` ở plugin client), nén zstd; mã hóa client-side `AGE_X25519` hoặc `AES_256_GCM` trước upload `backup.dump` + `manifest.json`; private key trong Core secret store/KMS. |
| Vị trí/retention | Prefix Core cấp theo `(tenant, plugin, backup_id)`; mặc định retention 30 ngày (min 7, max 365); immutable trong retention; chỉ Core retention job xóa sau hạn, có audit. |
| Role | Backup: role `NOLOGIN` `<schema>_backup` chỉ `USAGE` schema + `SELECT` bảng/sequence; login `pbk_*` TTL ngắn. Restore: login `prs_*` member `<schema>_owner` đúng schema, `CONNECTION LIMIT 1`, TTL ngắn, chỉ cấp khi `RESTORING`; không superuser/`BYPASSRLS`/`CREATEDB`/`CREATEROLE`. Proof: `openerp_verifier` `NOLOGIN`, chỉ verifier service dùng qua `SET LOCAL ROLE`; HEAD/checksum/key trước khi phát attestation (M-07). |
| Restore | Chỉ từ backup `VERIFIED`; production restore in-place dưới `RESTORING` + chặn writer; drill restore vào database drill riêng **pre-provisioned** (DBA/ops hoặc Core owner có `CREATEDB`), schema rỗng, `prs_*` chỉ DDL trong schema target, `pg_restore --role=<schema>_owner --schema` (drill không `--clean`; production `--clean` kèm `--schema`), production drop/reprovision `api_*_v` + **re-grant ACL** sau restore, hủy drill DB sau run; sau restore chạy schema verifier/Entity Registry, reissue credential (M-06). |
| Backup proof gate | Trước `DROP`/`ALTER SCHEMA`, gỡ plugin có drop/alter schema, hoặc migration `destructive=true`/`requires_backup=true`: bắt buộc proof `VERIFIED`, đúng tenant/plugin/schema, `taken_at` trong `proof_max_age_hours` (mặc định 24), `retention_until` còn hiệu lực, `schema_fingerprint` khớp hiện tại, **và attestation/token hợp lệ do `openerp_verifier` phát sau khi HEAD artifact/manifest, đối chiếu size/checksum và `key_id` ACTIVE** (một lần, TTL mặc định 300s, đúng scope/operation). Thiếu/bất kỳ điều kiện fail → `PLUGIN_DB_BACKUP_PROOF_*`/`_TOKEN_*`, fail-closed, audit `BACKUP_PROOF_DENIED`/`BACKUP_PROOF_TOKEN_REJECTED`; metadata giả không qua gate (M-07). |
| Health | Plugin tự health-check DB/pool/migration/backup/restore drill và push `PUT /api/v1/internal/plugin-db/{pluginKey}/health`; Core aggregate theo `reported_at`/staleness, không tự query dữ liệu plugin, không để plugin DB down làm Core readiness DOWN. |
| Residual risk | Plugin backup sai/corrupt vẫn có thể mất dữ liệu tenant (checksum chỉ chứng minh byte integrity); đã được CONF 1.1 chấp nhận. Biện pháp: audit bắt buộc, schema fingerprint/table count, restore drill định kỳ, cảnh báo backup stale/failed, trách nhiệm hỗ trợ plugin team/Core ops/tenant support ghi trong runbook. |

## 10. Truy vết câu hỏi và AC

### 10.1. Q1–Q14

| Mã | Quyết định | Cách đáp ứng | Trạng thái |
| :--- | :--- | :--- | :--- |
| Q1 | Đọc bảng Core | `core_read.*` view, role `tenant_<id8>_reader`, lọc `session_user`; ma trận ADR-S21-001; cấm platform-admin. | Proposed |
| Q2 | Schema-per-(tenant, plugin) | Giữ schema `tenant_<id8>_<plugin>`; role theo cặp; không DB-per-tenant mới. | Proposed |
| Q3 | Credential per cặp | Login role ngắn hạn theo `(tenant, plugin)`; chọn theo request; không cache toàn cục. | Proposed |
| Q4 | Core + secret manager | `SecretStore` SPI (Vault/encrypted DB); TTL/rotation/revoke; cấm config tĩnh. | Proposed |
| Q5 | Core sở hữu, plugin cung cấp | Core tạo/drop schema/role/history; plugin migration + checksum; Entity Registry bắt buộc. | Proposed |
| Q6 | SQL/ORM tự do, cấm DDL | Runtime role không `CREATE`/owner; migration Core quản. | Proposed |
| Q7 | Bỏ gRPC/Proxy, giữ Kafka | Data plane direct; control plane giữ endpoint nội bộ; Kafka giữ. | Proposed |
| Q8 | Event/outbox | Cross-plugin write qua Kafka; không ghi chéo. | Proposed |
| Q9 | Primary/replica | Descriptor primary + replica; read-after-write window. | Proposed |
| Q10 | Audit/quota/timeout | Audit + role limits + monitor + leak scan. | Proposed |
| Q11 | Từng plugin/dual-mode | `data_access_mode`; shadow read; rollback cờ. | Proposed |
| Q12 | SaaS + in-process | Cùng contract; in-process dùng CDI port; không thêm runtime per-tenant. | Proposed |
| Q13 | Backup/restore/health ownership | Plugin tự backup/restore/health; Core cấp hạ tầng + backup proof gate/audit metadata, không sở hữu nội dung; role được cấp, không superuser; residual risk đã chấp nhận. ADR-S21-002 mục 2.11; DES-DB mục 3.8–3.10/11/13; DES-API mục 10–12. | Decided (CONF 1.1) |
| Q14 | Bằng chứng nghiệm thu | E2E PostgreSQL/Redis thật + script cross-tenant/plugin + DDL denial + credential leak scan + một `TR-S21-001` canonical có ảnh. SOL mục 12; DES-ARCH/DES-DB/DES-API verification. | Decided (CONF 1.1); áp dụng bước 08 |

### 10.2. AC-S21-01 đến AC-S21-17

| AC | Thiết kế đáp ứng | Item dự kiến (PM cấp) | QA kiểm |
| :--- | :--- | :--- | :--- |
| AC-S21-01 | DES-API-S21-001 mục 4; ADR-S21-002 mục 2–4 | FEAT-71/TASK-596, 598 | Gọi issue endpoint; secret không log; contract/timeout. |
| AC-S21-02 | ADR-S21-001 mục 2.4/6; DES-DB mục 5/13 | FEAT-72/TASK-601, 603 | 2 tenant, role A không đọc B; thiếu mapping 0 dòng; PgBouncer. |
| AC-S21-03 | ADR-S21-001 mục 2.2; DES-DB mục 5 | FEAT-72/TASK-601 | `rolsuper/rolbypassrls/rolcreatedb/rolcreaterole=false`; không owner; `permission denied`. |
| AC-S21-04 | ADR-S21-001 0.9 mục 2.4/2.6.2/2.7; DES-DB 0.12 mục 6/7 | FEAT-72/TASK-602, 603, 627 | Core view chỉ tenant; 10 cross-plugin contract view (`TENANT_OR_SYSTEM` + A2 PII allowlists); cấm platform-admin; audit. |
| AC-S21-05 | ADR-S21-002 mục 2.6; DES-API mục 5/7 | FEAT-71/TASK-598 | Cấp khi ACTIVE; rotate; revoke; kết nối mới fail. |
| AC-S21-06 | ADR-S21-003 mục 2.1/2.1.1/2.1.2; DES-DB mục 10/11 | FEAT-73/TASK-605, 606, 608 | Core tạo/drop; checksum; double-run fail; destructive gate gọi `op_assert_backup_proof(..., token)`; restore drill; provisioning identity `openerp_provisioner` (M-05/M-06/M-07). |
| AC-S21-07 | ADR-S21-003 mục 2.1/2.1.1/2.2; DES-DB mục 5/9/11 | FEAT-73/TASK-605, 616 | Runtime `CREATE/ALTER/DROP` bị từ chối; destructive/schema DDL thiếu backup proof bị chặn; `search_path` đúng (M-03). |
| AC-S21-08 | DES-ARCH mục 6/12; DES-DB mục 5 | FEAT-71/TASK-599 | Parameterized; injection test; không nối chuỗi. |
| AC-S21-09 | ADR-S21-002 mục 2.7; DES-DB 0.12 mục 9; DES-ARCH 0.12 mục 6.1/11 | FEAT-71/TASK-599 | Quota/timeout/connection limit; PgBouncer `session` + `auth_query`; Prometheus metrics & alerts; plugin nặng không cạn Core. |
| AC-S21-10 | ADR-S21-002 mục 2.8; DES-ARCH mục 8 | FEAT-71/TASK-599 | Ghi primary; đọc replica; read-after-write; replica fail. |
| AC-S21-11 | DES-ARCH mục 9; DES-API mục 12 | FEAT-71/TASK-599, 617 | Plugin DB down không làm Core down; plugin tự health report; Core aggregate/staleness; circuit. |
| AC-S21-12 | ADR-S21-001 mục 2.8; ADR-S21-002 mục 2.10; DES-DB mục 5.5/14 | FEAT-72/TASK-604 | Audit DDL/credential/Core-read/cross-plugin; `log_statement` hợp lệ + DBA SUSET; grant sequence audit (M-01/M-02/M-04); không secret/PII. |
| AC-S21-13 | ADR-S21-003 1.2 mục 2.2/2.3; SOL mục 8 | FEAT-74/TASK-609 đến TASK-612, 621, 625 | 9 plugin từng bước; dual-mode; S-30 target legacy rollback `PROXY` trong `T21-08`; M-12 Phương án B; SaaS/in-process + 3-container E2E `T21-11`. |
| AC-S21-14 | ADR-S21-002 mục 2.11; ADR-S21-003 1.2 mục 2.1.1/2.1.2; DES-DB 0.12 mục 3.8–3.12/4.4–4.5/5.6/11/13; DES-API 1.4 mục 10–12; DES-ARCH 0.12 mục 3.1/3.2/6.4 | FEAT-73/TASK-608, 616, 617 | Backup proof metadata; MinIO/S3 & FILE verifier HEAD/checksum/key + attestation/token; plugin `PluginDbBackupClient`/`PluginDbRestoreClient`/`PluginDbHealthReporter`; `pg_restore --role=<schema>_owner --schema`; production drop/reprovision `api_*_v` + post-restore grant; health aggregate; audit/alert/residual risk; matrix Q13-01…16 + M06-01…07 + M07-01…10. |
| AC-S21-15 | ADR-S21-003 mục 2.4; docs | FEAT-74/TASK-613, 614 | Tài liệu dev/deploy; ADR rule được duyệt; check-docs. |
| AC-S21-16 | [DES-UI-S21-001](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) | N/A nếu không UI | Nếu có UI: Desktop/Mobile, 0 console.error, #id, i18n. |
| AC-S21-17 | SOL mục 12.1; DES-ARCH mục 15; DES-DB mục 13; DES-API mục 18 | FEAT-74/TASK-603, 604, 609–612, 618 | E2E PostgreSQL/Redis thật; cross-tenant/plugin; DDL denial; credential leak 0; M-01…M-05 + Q13-01…16 evidence; một `TR-S21-001` canonical có ảnh. |

## 11. Rủi ro, blocker và câu hỏi mở

| Mã | Nội dung | Mức | Xử lý | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| R-S21-01 | Plugin backup sai/corrupt vẫn có thể mất dữ liệu tenant dù proof gate pass | Critical | Residual đã được CONF 1.1 chấp nhận; schema fingerprint/table count, restore drill định kỳ, audit/alert, trách nhiệm hỗ trợ rõ; không tuyên bố loại bỏ hoàn toàn. | Accepted residual |
| R-S21-02 | Restore role tạm bị lạm dụng trong cửa sổ restore | High | Chỉ member `<schema>_owner` đúng schema; `CONNECTION LIMIT 1`, TTL ngắn, chỉ cấp khi `RESTORING`, terminate/drop, audit; không superuser/bypassrls. | Mitigated residual |
| R-S21-03 | Sprint 20 đang QA FAIL; in-process chưa ổn định | High | Không sửa file S20; giữ hành vi cũ khi cờ tắt; dependency ghi rõ. | Open |
| R-S21-04 | `log_statement='all'` ghi cả SQL text/literal, có thể lộ PII/secret nếu plugin nối chuỗi; log volume lớn | Medium | Bắt buộc parameterized SQL/allowlist identifier; `log_parameter_max_length=0` chỉ bảo vệ bind param; QA kiểm log không secret/PII; che log sink, retention/rotation (S-07). | Accepted residual |
| R-S21-05 | Plugin tự `SET` timeout/row limit | Medium | Chấp nhận residual; container limit + monitor + terminate; ghi rõ. | Accepted residual |
| R-S21-06 | ORM/Hibernate per tenant phức tạp | Medium | Sprint 21 ưu tiên JDBC; ORM qua `DataSource` per tenant; item riêng nếu cần. | Open |
| R-S21-07 | 9 plugin chuyển đổi kéo dài | High | Từng plugin, canary, feature flag; PM theo dõi. | Open |
| R-S21-08 | Rule #24/2.7 và bản sửa đổi 1.2 | High | `ADR-S21-003` 0.9 đã chốt #24/§2.7, 1.0–1.1 bổ sung auth; bản 1.2 cập nhật S-30, M-12 Phương án B và `OBS-05/06` theo CONF 1.3 chờ REV 1.6. | Pending review |
| R-S21-09 | Contract view producer/consumer lệch version | Medium | Manifest version + install check + fail-closed. | Open |
| R-S21-10 | Credential theft/process compromise | High | TTL/revoke/network policy; residual. | Accepted residual |
| R-S21-11 | Backup key mất/hỏng → không restore được | High | Key version/escrow, rotate có kế hoạch, restore drill; audit; residual. | Accepted residual |
| R-S21-12 | Storage backup không immutable/bị plugin xóa sớm | High | Upload credential create-only, WORM/versioning, lifecycle Core quản; audit; test. | Mitigated residual |
| R-S21-13 | Health report giả/không mới → Core aggregate sai | Medium | Staleness threshold, alert, audit; Core không tự query dữ liệu plugin; residual. | Accepted residual |
| R-S21-14 | DBA settings job dừng/không chạy → role động không `LOGIN`, provisioning/rotation fail-closed | High | Alert, deadline, drop role; runbook DBA; test V-S21-50; không fallback set SUSET bằng control-plane. | Open |
| R-S21-15 | `openerp_provisioner` credential bị lộ → kẻ tấn công có DDL qua `SET ROLE` migrator/owner | High | Credential secret store, network loopback/backend, `CONNECTION LIMIT` nhỏ, rotate, audit `MIGRATION_ROLE_USED`; residual. | Accepted residual |
| R-S21-16 | PgBouncer transaction pooling làm mất `session_user`/role GUC/quota | High | Thiết kế đã chốt `pool_mode=session` + `auth_query` trên cổng `6432` (`DES-ARCH` §6.1, `DES-DB` §5.3); bắt buộc test isolation cross-tenant & `op_plugin_tenant()` trong `TP/TR` bước 08 trước khi chuyển sang `session` production. | Mitigated in design / Pending QA |
| R-S21-17 | Drill DB/schema/owner chưa pre-provision hoặc production schema còn object owner legacy → restore/drill fail-closed | High | Preflight DB/schema/owner/CONNECT; `prs_*` không tạo DB/schema; backfill `<schema>_owner`; lỗi `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`; DBA/ops runbook (M-06). | Accepted residual |
| R-S21-18 | Artifact backup bị xóa sau verifier HEAD nhưng trong TTL token (≤300s) → gate không phát hiện tức thời | High | Token TTL ngắn, storage immutable/versioning, delete chỉ Core retention, audit/alert; verifier kiểm lại khi phát token mới; ghi residual TR (M-07). | Accepted residual |
| R-S21-19 | Event cross-plugin write có thể đến `FAILED`/`ACK_TIMEOUT` rồi mới xử lý bù khi ack > 1800s dù budget retry/DLQ chỉ ~1055s (`M-12` Phương án B) | Medium | `ack-timeout` >= 1800s > retry/DLQ ~1055s; không tự chuyển `FAILED -> OK` hay thêm `LATE_APPLIED`; ops replay có kiểm soát đối chiếu `plg_<plugin>_cross_plugin_inbox` chống ghi trùng, ghi audit + phát alert. Đã được `CONF-S21-001` 1.3 (A1) chấp nhận làm narrow accepted residual. | Accepted residual |

## 12. Kế hoạch kiểm chứng

- **Bắt buộc PostgreSQL/Redis thật**, không H2/in-memory; test role thật, không chạy bằng superuser.
- Test matrix tối thiểu (Q14 — áp dụng bước 08):
  1. Cross-tenant A/B: role A không đọc/ghi schema B, Core view B, contract view B.
  2. GUC spoof: `SET app.current_tenant_id = B` rồi đọc `core_read.*` vẫn chỉ A.
  3. `SET ROLE`/`SET SESSION AUTHORIZATION` leo thang thất bại.
  4. Runtime DDL (`CREATE/ALTER/DROP`) bị `permission denied`; DDL từ role plugin bị từ chối.
  5. Credential revoke/expire: kết nối mới fail; backend cũ bị terminate; không leak credential trong log/response.
  6. SQL injection/identifier: không đọc/ghi ngoài phạm vi.
  7. Read replica: ghi primary; read-after-write; replica fail.
  8. Failure isolation: plugin DB down không làm Core down; plugin health report/Core aggregate/circuit.
  9. Audit: có tenant/plugin/trace; không secret/PII.
  10. Dual-mode: gateway/direct/shadow; rollback cờ; 9 plugin regression.
  11. Q13 backup proof: thiếu/stale/mismatch/checksum sai/token thiếu-hết hạn-đã dùng-sai scope → gate chặn; verifier HEAD/checksum/key phát attestation; metadata giả không qua; proof hợp lệ → cho phép; audit.
  12. Q13 restore: drill vào database drill **pre-provisioned**, schema rỗng, `pg_restore --role=<schema>_owner --schema` không `--clean`; production `--clean` kèm `--schema` không drop schema; `prs_*` không tạo DB/schema; production drop/reprovision `api_*_v` + post-restore grant; object owner `<schema>_owner`; dữ liệu tenant còn nguyên.
  13. Q13 health: report tươi → aggregate đúng; stale → `UNKNOWN/DEGRADED`; tenant A không ghi đè tenant B.
  14. **M-01/M-02:** `SHOW log_statement` chỉ giá trị hợp lệ; `openerp_control` set SUSET → `permission denied`; DBA job áp settings; role `PENDING` không login được; quá deadline fail-closed.
  15. **M-03:** role default `search_path` resolve 2 schema; unqualified `SELECT/INSERT` thành công cho `pdb_*`/`pbk_*`/`prs_*`; không `public`.
  16. **M-04:** `INSERT` audit `RETURNING id` thành công bằng `openerp_app`/`openerp_migrator`; `UPDATE/DELETE` denied.
  17. **M-05:** `openerp_migrator` login fail; `openerp_provisioner` login + `SET LOCAL ROLE` migrator/owner chạy migration; thiếu role/settings fail-closed.
  18. **S-02/S-03/S-05/S-06/S-09/S-10:** ghi rõ residual `USAGE public`/`TEMP`; PgBouncer gate; audit control/meta role; cross-database CONNECT; platform access.
  19. **M-06:** drill DB/schema/owner pre-provisioned; `prs_*` không `CREATE DATABASE`/`CREATE SCHEMA`; drill `pg_restore --role=<schema>_owner --schema` (không `--clean`) exit 0, 4 row, object owner `<schema>_owner`; production `--role --schema --clean --if-exists` không drop schema, có dependent `api_*_v` drop/reprovision + post-restore grant; production fingerprint before=after; drill DB drop; `DROP ROLE prs_*` rc=0.
  20. **M-07:** fake checksum/key/location + row `VERIFIED` giả → verifier HEAD/key fail, không token; gate `_TOKEN_REQUIRED`; token expired/reused/wrong scope → `_TOKEN_EXPIRED`/`_TOKEN_CONSUMED`/`_TOKEN_MISMATCH`; metadata đổi sau token → `_CHECKSUM_MISMATCH`; key revoke → `_UNVERIFIABLE`.
- QA lập `TP-S21-001` và **một** `TR-S21-001` canonical; ảnh/log nghiệm thu nhúng trong TR, không tách ảnh, không tạo TR thứ hai. Q14 là chuẩn bước 08; danh sách trên là thiết kế kiểm chứng, chưa phải bằng chứng hiện tại.

### 12.1. Verification/acceptance matrix Q14

#### 12.1.1. Nhóm M-01…M-05 và S-01…S-10 (remediation 0.4, giữ nguyên ở 0.6)

| ID | Kịch bản | Điều kiện PASS | AC/truy vết |
| :--- | :--- | :--- | :--- |
| M01-01 | `SHOW log_statement` trên `pdb_*`/`pbk_*`/`prs_*`/`openerp_provisioner` | `all`/`all`/`all`/`ddl`; không có `ddl,mod`; pgaudit (nếu có) `read,write,ddl,role` | AC-S21-10/12 |
| M02-01 | `SET LOCAL ROLE openerp_control; ALTER ROLE ... SET log_statement` | `permission denied to set parameter`; control set `search_path`/timeout thành công | AC-S21-03/12 |
| M02-02 | Role động tạo `NOLOGIN` + `PENDING_DBA` (binding cho `pdb_*`; run row cho `pbk_*`/`prs_*`); login trước DBA settings | Login fail; trạng thái chưa `APPLIED`; không cấp secret/descriptor | AC-S21-01/12 |
| M02-03 | DBA settings job áp `APPLIED`; quá deadline | Control `LOGIN` + cấp descriptor; quá deadline → drop role, `PLUGIN_DB_LOG_SETTINGS_PENDING`, audit | AC-S21-01/12 |
| M03-01 | Role default `search_path` + unqualified SQL | `current_schemas(true)` gồm `<schema>`; `SELECT/INSERT` unqualified thành công; `public` không có | AC-S21-08 |
| M03-02 | `pbk_*`/`prs_*` search_path | Như trên; `pg_dump`/`pg_restore` không lỗi `relation does not exist` | AC-S21-14 |
| M04-01 | Audit insert + append-only | `INSERT ... RETURNING id` thành công bằng `openerp_app`/`openerp_migrator`; `UPDATE/DELETE` denied | AC-S21-12 |
| M05-01 | Provisioning identity | `openerp_migrator` NOLOGIN; `openerp_provisioner` login; chuỗi `SET LOCAL ROLE` chạy migration; audit `MIGRATION_ROLE_USED` | AC-S21-06/14 |
| M05-02 | Thiếu/sai provisioner/settings | `PLUGIN_DB_PROVISIONER_NOT_READY`; không DDL; audit | AC-S21-06 |
| S-01 | Preflight contract view sau bootstrap | Preflight chỉ verify; thiếu grant nguồn → fail-closed, **không** tự grant; grant consumer + verify sau | AC-S21-04 |
| S-02 | `USAGE public`/`TEMP` residual | Persistent DDL denied; TEMP/`USAGE public` được ghi nhận residual trong TR; AC hiểu là không quyền public persistent | AC-S21-03/07 |
| S-03 | PgBouncer | Direct endpoint mặc định; nếu dùng: `pool_mode=session` + `auth_query`; test `session_user`/GUC/`CONNECTION LIMIT`; chưa test = Blocked, không PASS | AC-S21-02 |
| S-05 | Control role use | Mọi lần `SET LOCAL ROLE openerp_control` có audit `CONTROL_ROLE_USED` + alert; plugin không `SET ROLE`; review membership | AC-S21-03/12 |
| S-06 | Migrator→meta membership | Audit `META_ROLE_USED`; revoke sau provisioning hoặc residual + alert; không login | AC-S21-04/12 |
| S-07 | Log PII/secret | Grep log/image/docs 0 secret; literal/PII residual ghi trong TR; retention/redaction | AC-S21-12/17 |
| S-09 | Cross-database (DEDICATED) | Tenant A không CONNECT/đọc DB tenant B; revoke CONNECT database không cần | AC-S21-02 |
| S-10 | Platform policy `USING(true)` | Chỉ platform role; audit/metric truy cập; không cấp tenant runtime | AC-S21-03/04/12 |

#### 12.1.2. Nhóm Q13/Q14 — backup/restore/health/proof gate/role

| ID | Kịch bản | Điều kiện PASS | AC/truy vết |
| :--- | :--- | :--- | :--- |
| Q13-01 | Backup run bằng `pbk_*` (member `<schema>_backup`) | `pg_dump` thành công; artifact + manifest; checksum; status `VERIFIED`; audit | AC-S21-14 |
| Q13-02 | `pbk_*` least privilege | Chỉ SELECT/`pg_dump`; DML/DDL denied; TTL hết không login; role drop sau run | AC-S21-14 |
| Q13-03 | `prs_*` least privilege/scope | Chỉ DDL schema target; schema khác denied; không `SET ROLE` migrator/control/reader; `CONNECTION LIMIT 1`; role drop | AC-S21-14 |
| Q13-04 | `<schema>_owner` ownership | Owner đúng schema/bảng/sequence/function; `NOLOGIN`; chỉ migrator/prs membership; schema khác denied | AC-S21-05/06/14 |
| Q13-05 | Proof gate thiếu backup | `PLUGIN_DB_BACKUP_PROOF_REQUIRED`; DDL/schema drop không chạy; audit `BACKUP_PROOF_DENIED` | AC-S21-06/07/14 |
| Q13-06 | Proof stale (`taken_at` > max age) | `PLUGIN_DB_BACKUP_PROOF_STALE`; không DDL; audit | AC-S21-14 |
| Q13-07 | Proof fingerprint mismatch | `PLUGIN_DB_BACKUP_PROOF_MISMATCH`; không DDL; audit | AC-S21-14 |
| Q13-08 | Checksum/key/artifact unverifiable | `PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH`/`_UNVERIFIABLE`; không DDL | AC-S21-14 |
| Q13-09 | Retention expired | `PLUGIN_DB_BACKUP_PROOF_EXPIRED`; không DDL | AC-S21-14 |
| Q13-10 | Proof hợp lệ | DDL được phép; audit `BACKUP_PROOF_CHECK`; `plugin_schema_history` đúng | AC-S21-06/14 |
| Q13-11 | Restore drill | Drill DB riêng; production fingerprint không đổi; drill DB drop; `restore_test_status=PASS`; audit | AC-S21-14/17 |
| Q13-12 | Production restore fail | Plugin `RESTORING`/`DEGRADED`; không `ACTIVE`; backup giữ; Core UP | AC-S21-11/14 |
| Q13-13 | Health aggregate | Report tươi → `UP`; stale/thiếu → `UNKNOWN`/`DEGRADED`; alert | AC-S21-11/14 |
| Q13-14 | Health tenant spoof | Tenant A không ghi đè tenant B; 403/không upsert | AC-S21-02/11/14 |
| Q13-15 | Restore source invalid/expired | `PLUGIN_DB_RESTORE_SOURCE_INVALID`/`_EXPIRED`; không cấp role/key | AC-S21-14 |
| Q13-16 | Audit metadata backup/restore/health | Có tenant/plugin/backup/run/trace; không dump/secret/PII; append-only | AC-S21-12/14 |

#### 12.1.3. Nhóm cross-tenant/runtime Q14

| AC | Test/evidence | Điều kiện PASS |
| :--- | :--- | :--- |
| AC-S21-02/03 | Script cross-tenant/cross-plugin + `pg_roles`/`has_schema_privilege` trên PostgreSQL thật | 0 rò; `permission denied` đúng; role `f,f,f,f` |
| AC-S21-05/12 | Revoke/rotate + log/response grep | Kết nối mới fail; 0 secret pattern |
| AC-S21-07/14 | Script DDL denial + backup proof gate + restore drill | DDL runtime denied; gate fail-closed; drill success |
| AC-S21-11/17 | E2E plugin down/health stale + Core readiness | Core UP; aggregate đúng; một TR canonical |
| AC-S21-17 | Luồng E2E đầy đủ + ảnh nhúng trong `TR-S21-001` | PASS/FAIL + evidence trong TR |

#### 12.1.4. Nhóm M-06/M-07 và S-11…S-22 (remediation 0.6)

Chi tiết test đầy đủ tại [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) §13/§13.1 (M06-01…07, M07-01…10) và [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) §6 (V-S21-61…73).

| Mã | Disposition 0.6 | Điểm kiểm |
| :--- | :--- | :--- |
| M-06 | **Fixed trong thiết kế + kiểm chứng runtime PG16.16** — DB/schema **pre-provisioned**, `pg_restore --role=<schema>_owner`, drill không `--clean`, production `--clean` kèm `--schema`, drop/reprovision `api_*_v` + post-restore grant, `prs_*` không tạo DB/schema, `DROP ROLE prs_*` rc=0; QA E2E **Pending** bước 08. | DES-DB §5.6/§11.3/§13.1; ADR-002 §2.11.2; ADR-003 §2.1/2.1.1; DES-ARCH §6.4/§13.1; DES-API §11.1; V-S21-61/62/71…73, V-ARCH-29/30/36/37, V-API-29/31/32, M06-01…07; evidence `06_designs/db/evidence_0_6/`. |
| M-07 | **Fixed trong thiết kế** — `openerp_verifier` HEAD artifact/manifest/size/checksum/key rồi phát attestation token 256-bit (one-time, TTL 300s, scope/operation); gate 5 tham số bắt token; metadata giả không qua; QA runtime **Pending** bước 08. | DES-DB §3.11/3.12/4.4/4.5/11.4/§13.1; ADR-002 §2.1/2.10/2.11.3/§6; ADR-003 §2.1/2.1.1; DES-ARCH §3.1/6.4/12; DES-API §10.6; V-S21-39/41/63…65, V-ARCH-19/31…33, V-API-25/30, M07-01…10. |
| S-11 PgBouncer | **Accepted gate / Blocked runtime** — direct endpoint mặc định; nếu dùng PgBouncer phải session pooling + `auth_query`; chưa test = Blocked, không PASS. | DES-DB §5.3; ADR-002 §2.5; DES-ARCH §6.1; V-ARCH-35. |
| S-12 API runtime | **Deferred bước 08** — contract static; QA test issue/revoke/rotate/no-store/error envelope. | DES-API §18 V-API-01…28; DES-DB §13.1 S-12. |
| S-13 `VALID UNTIL`/trust | **Fixed thiết kế + deployment gate** — production bắt buộc scram/mTLS; revoke/expire phải terminate + drop role. | ADR-002 §2.1.1/2.6; DES-DB §5.6/§12; DES-ARCH config `require-mtls`. |
| S-14 DEDICATED/replica/Kafka/9-plugin/in-process | **Deferred bước 08 (Not Run)** — không suy diễn PASS; đưa vào TP/TR. | DES-ARCH §15 V-ARCH-35; DES-DB §13.1 S-14. |
| S-15 provisioner `search_path` | **Fixed** — `ALTER ROLE openerp_provisioner SET search_path = pg_catalog`; test `SHOW search_path`. | DES-DB §5.1/§13; V-S21-66; V-ARCH-34. |
| S-16 version/index drift | **Fixed trong 05/06** — tất cả SOL/ADR/DES 0.6 có history entry; **PM còn cập nhật** reading guide/handoff/index (ngoài write scope Architect). | DES-DB preamble §17; mục lịch sử các file; báo cáo bàn giao PM. |
| S-17 audit placement | **Fixed** — `MIGRATION_ROLE_USED`/`META_ROLE_USED`/`VERIFIER_ROLE_USED` ghi transaction riêng bằng migrator/app/verifier, không ghi khi đang owner. | DES-DB §7.6/§14; ADR-002 §2.10; ADR-003 §2.1.2; V-S21-67. |
| S-18 retention CHECK | **Fixed** — Core enforce `retention_until >= taken_at + retention_days`; DB CHECK `retention_until > taken_at` là backstop; test cả hai. | DES-DB §3.8/§13.1 S-18; ADR-002 V-S21-68. |
| S-19 log PII/pgaudit | **Accepted residual** — parameterized SQL, che/retention log, QA scan TR; pgaudit optional `read,write,ddl,role`. | ADR-002 §2.10; DES-DB §14; S-19. |
| S-20 platform audit | **Fixed thiết kế** — policy tên, audit `PLATFORM_ACCESS` + metric; không platform trên attestation/key/secret; API runtime **Not Run**. | DES-DB §8/§13.1 S-20; ADR-002 §2.10. |
| S-21 pg_dump tool/pattern | **Fixed contract** — tool 16.x, `pg_restore --list` không `api_*_v`; QA xác nhận trong TR. | ADR-002 §2.11.2; DES-DB §11.1/§13.1 S-21. |
| S-22 dev credential lịch sử | **Accepted residual / docs action** — đánh dấu historical, không dùng; PM/owner rotate/redact body 1.0 trong thay đổi docs riêng. | ADR-002 §2.10; DES-DB §11.6; REV-S21-001 1.0 body. |

#### 12.1.5. Nhóm hoàn thiện 100% thiết kế (`1.0` — `HANDOFF-S21-028` / `REV 1.5` / `TR 1.4`)

| Mã | Disposition 1.0 | Điểm kiểm |
| :--- | :--- | :--- |
| `M-12` (`CONF 1.3` A1) | **Approved design — Phương án B** — `ack-timeout` 1800s > retry/DLQ budget ~1055s; không auto `FAILED -> OK`, không `LATE_APPLIED`; ops replay có kiểm soát qua inbox/idempotency + audit + alert; narrow residual `R-S21-19`. | `ADR-003` 1.2 §2.2.3; `DES-ARCH` 0.12 §16.11 (`V-ARCH-45`); `DES-DB` 0.12 §10.6; `DES-API` 1.4 §3.1 (`V-API-41`). |
| `TASK-627` (`CONF 1.3` A2) | **Approved design** — 10 contract view đầy đủ (kể cả `TENANT_OR_SYSTEM` catalog, org-structure, workflow và 2 PII allowlists `api_employee_profile_v` 32 cột & `api_form_response_v` 11 cột); bỏ draft `api_employee_document_v`; migration `DROP VIEW + CREATE VIEW`. | `SOL` 1.0 §7.4; `ADR-001` 0.9 §2.6.2; `DES-DB` 0.12 §7.4/§7.7 (`V-DB-627-01..06`). |
| `S-30` (`CONF 1.3` A3) | **Closed in design** — Target plugin (`employee`, `catalog`) giữ legacy `POST /api/v1/internal/entity-write` chỉ khi `entity-write-proxy-retired=false` để `T21-08` rollback `PROXY` pass (idempotent qua inbox + M-11); retire `410` sau P4. | `ADR-003` 1.2 §2.2.1; `DES-ARCH` 0.12 §16.7/§16.9/§16.10 (`V-ARCH-42`); `DES-DB` 0.12 §10.7; `DES-API` 1.4 §3.3 (`V-API-43`). |
| `S-33` & `S-35` | **Closed in design** — `dispatch-token-ttl-seconds` chốt `min 30 / max 60` + fail-closed startup; gate chạy `isForbidden()` trước nhánh `asset=true` và chặn `aud=plugin-dispatch` ngoài dispatch path. | `DES-ARCH` 0.12 §13.3/§16.4.1 (`V-ARCH-43`); `DES-API` 1.4 §3.3 (`V-API-39`). |
| `M-14` / `D-11` / `D-12` / `OBS-05/06` | **Closed in design** — Đồng bộ guard `SUPER_ADMIN`/`SUPPORT_ENGINEER`, `404 PLUGIN_NOT_FOUND`, audit `MODE_CHANGE`, JSON `PluginDbHealthSummary`, 3 platform list success codes; chốt `CrossPluginWritePayloadKey` thêm `DECISION`/`REASON`/`CODE`/`TRACE`. | `ADR-003` 1.2 §2.2.4; `DES-API` 1.4 §3.1/§8/§9/§12/§16 (`V-API-44`). |
| `Infra 100%` (`S-34` / `AC-09/10/11/12/14/17`) | **Closed in design** — PgBouncer `session` + `auth_query` (6432); MinIO/S3 verifier + client; `VaultSecretStore` KV v2 (`openerp.plugin.db.secret.provider=VAULT`); `postgres-replica` (5433) + `DEDICATED`; Prometheus metrics/alerts; plugin clients (backup TOC filter, restore, health push); `PLATFORM_ACCESS` + log sink; E2E 3 container `T21-11`. | `DES-ARCH` 0.12 §3.1/§3.2/§4.3/§6.1/§6.4/§8/§11/§13.3/§16.9 (`V-ARCH-35`); `DES-DB` 0.12 §5.3/§8/§11/§13.1. |

## 13. Item dự kiến (PM cấp sau Design ready)

> Architect không tạo file item. Dưới đây là đề xuất để PM cấp ID trong dải đã reserve tại READ-S21-001 mục 9.2. TASK-616…620 nằm ngoài dải `TASK-596…615`; **PM phải mở rộng reservation** trước khi cấp, hoặc gộp vào TASK-608/603/604/598 nếu giữ nguyên dải.

| FEAT | Nội dung | Task con đề xuất |
| :--- | :--- | :--- |
| FEAT-71 | Plugin DB runtime/control plane + SDK | TASK-596 contract/DTO; 597 secret store; 598 credential lifecycle; 599 SDK pool/quota/replica; 600 dual-mode facade; **TASK-619** DBA settings gate (`settings_status`, job interface, fail-closed) (đề nghị PM mở rộng reservation) |
| FEAT-72 | Tenant/credential/RLS isolation + Core-read/cross-plugin | TASK-601 role/schema/grant; 602 core_read/contract views; 603 fail-closed tests; 604 audit/leak; **TASK-620** `openerp_provisioner` bootstrap + audit sequence grant (M-04/M-05) |
| FEAT-73 | Schema/migration ownership + Entity Registry + backup proof gate | TASK-605 DDL revocation/migration executor; 606 advisory lock/checksum/rollback; 607 entity/schema verification; 608 backup/restore/health contract + drill; **TASK-616** backup proof gate/verification job (đề nghị PM mở rộng reservation); **TASK-617** health report/aggregate API |
| FEAT-74 | Protocol retirement/rollout/docs/evidence | TASK-609 remove gRPC/Proxy; 610 Kafka form write event; 611 9-plugin rollout; 612 SaaS/in-process regression; 613 developer guide; 614 deployment guide; 615 rule amendment apply (sau duyệt); **TASK-618** Q14 E2E/security evidence + `TR-S21-001` (QA thực thi) |
| REFACTOR-7 | SDK `PluginDataClient` → `PluginDataAccess`/`PluginDbClient` | — |
| REFACTOR-8 | Manifest schema 2.1 `database`/`cross_plugin_reads` | — |
| REFACTOR-9 | Migration tooling checksum/rollback | — |

**TASK-625 & TASK-627 (1.0):** phạm vi write/SDK facade dual-mode và 10 cross-plugin contract views + PII allowlists đã được chốt tại `CONF-S21-001` 1.3; các hạng mục triển khai phần mềm còn thiếu (`PgBouncer`, `MinIO/S3`, `Vault`, `Prometheus`, plugin-side health/backup clients, target legacy `T21-08` rollback, `CrossPluginWritePayloadKey`, `TASK-627` views/manifests) được đặc tả đủ để PM mở item/task triển khai và QA thực thi. Architect không tạo item.

## 14. Việc tiếp theo

1. Reviewer kỹ thuật độc lập kiểm tra bộ tài liệu `1.0`/`0.9`/`1.2`/`0.12`/`0.12`/`1.4` trong `REV-S21-001` 1.6 theo `HANDOFF-S21-028`. Architect không tự ký `Design ready READY`.
2. Sau `REV-S21-001` 1.6 PASS, PM xét `Design ready` và cập nhật reading guide/handoff/items cho toàn bộ phạm vi còn lại (hạ tầng MinIO/PgBouncer/Vault/Replica/Prometheus, plugin clients, `TASK-627` views/manifests, `CrossPluginWritePayloadKey`, S-30 rollback tạm thời, E2E 3 container `T21-11`).
3. QA lập/cập nhật `TP-S21-001` và chạy **một** `TR-S21-001` canonical theo Q14 (bao gồm PgBouncer 6432, MinIO, Vault, Replica 5433, `T21-08`, `T21-11` 3 container, `T21-13`, `T21-15`, `V-DB-627-*`, `V-ARCH-45`); PM đánh giá DoD gate (0 Critical/High).

## 15. Reopen amendment 2026-12-14 — rework phạm vi và kiến trúc (bản 1.1)

### 15.1. Rework scope (không hạ AC cũ)

| Trục | 1.0 (cũ, đã bị đảo) | 1.1 (reopen) | Nguồn |
| :--- | :--- | :--- | :--- |
| Lớp dữ liệu | SQL/ORM tự do, descriptor `queries`, `PluginSqlQuery`/SQL builder | Entity + Repository Panache/JPA định kiểu, zero khai báo bảng/cột bằng chuỗi; entity đăng ký Entity Registry | D3; AC-S21-08/19 |
| Cross-plugin data | Bỏ gRPC/Proxy, giữ Kafka | Chỉ gRPC typed hoặc Kafka/outbox; ZERO REST; 24 call-site map + xóa | D1; AC-S21-13/18 |
| Rollback | REST proxy S-30 `/api/v1/internal/entity-write` | Xóa S-30; gRPC gateway mode + feature flag; viết lại `T21-08` | O-R21-02 |
| Đọc Core/cross-plugin | View hợp đồng DB | Giữ là **DB-level read contract** qua credential plugin; không REST, không gRPC | O-R21-01; A2 |
| Primary/replica | Ghi primary/đọc replica, read-after-write | Thêm fail-closed khi lag/lỗi/không đo được; không trả dữ liệu cũ; ngưỡng đề xuất chờ xác nhận | D4; AC-S21-10 |
| Scale-out | Chưa có AC chứng minh | Trả lời CÓ/KHÔNG ở mức thiết kế + evidence phép thử tải 1→N; stateless, pool per `(tenant, plugin)`, Kafka partition >= consumer | D2; AC-S21-20 |

### 15.2. Trade-off chính

- **Đổi lấy an toàn kiểu và khả năng refactor:** bỏ tự do SQL của Q6 cũ, chấp nhận chi phí convert 351 descriptor/87 factory/20 file main; đổi lại compiler kiểm entity/field/chữ ký repository, giảm injection/leak (xương sống vẫn là schema/role/RLS + injection test cũ, không hạ).
- **Đổi kênh liên plugin:** bỏ hoàn toàn REST data (đơn giản audit, hết kênh data không kiểm soát), nhưng phải xây proto typed mới, giữ dual-mode gRPC để so sánh trong lúc chuyển; rủi ro tái phạm "descriptor chuỗi" nếu dùng lại `Execute(query_id)` làm data plane → cấm.
- **Fail-closed replica:** ưu tiên đúng dữ liệu hơn availability của read path; fallback primary có audit/alert (không trả stale), chi phí là tải primary tăng khi lag; ngưỡng chờ xác nhận O-R21-05.
- **Không đổi nền tảng:** direct DB vẫn giữ (Q1–Q5), backup proof gate Q13, E2E một TR canonical Q14, 4 response patterns + `ResponseKey`, i18n/Stable ID/Zero-Emoji/pageThrough.

### 15.3. Threat model bổ sung

| Mã | Mối đe dọa | Kiểm soát | AC |
| :--- | :--- | :--- | :--- |
| T-R21-01 | REST data call-site sót lại (gồm S-30 + 12 resource F-01) tạo kênh không audit | grep 24 + 12 call-site = 0 (resource lẫn path) + endpoint deletion list | 18 |
| T-R21-02 | String-based data access tồn tại dù đã convert entity/repository | build compile-time + grep string-based = 0 | 19 |
| T-R21-03 | Replica trả dữ liệu cũ/lỗi nhưng service vẫn trả kết quả | fail-closed + audit route decision + alert | 10 |
| T-R21-04 | Tenant context/credential lưu static → scale out nhầm tenant | request-scoped proof + pool per `(tenant, plugin)` + interleave test | 20 |
| T-R21-05 | Kafka rebalance gây trùng/mất event khi thêm consumer | partition >= consumer + idempotency inbox + lag bound (A1 giữ nguyên) | 13/20 |

### 15.4. Migration/rollback/dual-mode story

1. Chuyển từng plugin (catalog → org-structure → in-app-notification → employee → workflow → form → attendance → document-template → office-webapp); mỗi tranche: entity/repository + gRPC/Kafka + shadow-read so sánh, rồi bật `DIRECT`.
2. Rollback: đặt `data_access_mode=GATEWAY` hoặc kill switch `openerp.plugin.db.direct-enabled=false`; gRPC gateway mode đọc/ghi qua hợp đồng typed; revoke credential direct; **không migrate dữ liệu ngược, không dựng lại REST proxy**.
3. Schema/DDL migration vẫn do Core quản + backup proof gate (Q13); backup/restore/health do plugin; không chạy migration khi chưa có bằng chứng backup hợp lệ.
4. Chi tiết contract: [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) mục 3–9; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.13; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.13; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.5.

### 15.5. Kế hoạch kiểm chứng/kết luận

Verification `V-S21-77…93` tại [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) mục 11; một `TR-S21-001` canonical duy nhất tăng version (không tạo TR mới). Architect bàn giao [11_DELIVERY-S21-004](./11_DELIVERY-S21-004_architect_rework.md); PM đối soát + giao reviewer độc lập; **Design ready Pending** cho đến khi có nguồn review/xác nhận lại scope.

### 15.6. Remediation `REV-S21-003` (bản 1.2)

Bản 1.2 không đổi rework scope/trade-off/threat/migration/verification ở mục 15.1–15.5; chỉ đưa vào thiết kế các bổ sung đã chốt ở [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.1: (F-01) mở rộng zero-REST từ 24 sang toàn source tree (mục 4.2.1, +12 resource) để `grep REST data = 0` khả thi; (F-02) một proto canonical `cross_plugin_v1.proto` trong `plugin-sdk`; (F-03) cơ chế `TenantSchemaResolver` theo `(tenant, plugin)` — D-01 chỉ khả thi sau PoC, AC-S21-19 Blocked tới đó; (F-04/F-05) catalog `code` fail-closed canonical + probe lag; (F-06) A5 enumerate route/payload; (F-07) refactor 6 registry/cache + owner; (F-08) nhãn input bản trước reopen. **Không AC nào bị hạ, không scope mới, không tuyên bố Design ready.**

### 15.7. Entity feasibility resolution (bản 1.3 — gap TASK-636)

Bản 1.3 không đổi rework scope/trade-off/threat/migration/verification ở mục 15.1–15.5; chỉ bổ sung quyết định khả thi để PM re-issue tranche (tóm tắt, chi tiết tại [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.3 §14.1**, [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.15 §17.1.2**, [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.16 §19.2.1**):

| Gap (PM verify read-only) | Quyết định Hướng A | Bằng chứng/kiểm chứng |
| :--- | :--- | :--- |
| 9 plugin POM thiếu `quarkus-hibernate-orm-panache`/datasource; `@Entity` = 0 | Thêm dependency Panache + JDBC + `pu-<plugin>` cho 9 plugin trong DESIGN (POM mẫu) | VF-S21-01/04; V-S21-94 |
| Resolver/`@RegisterEntity` chỉ ở `src/backend`, không phải artifact | Publish `plugin-persistence-spi`; backend + plugin cùng consume | VF-S21-02; V-S21-94 |
| REFACTOR-10 facade typed-JDBC (`set_config('search_path')`) | **Không** chấp nhận là "repository của framework": đối chiếu nguyên văn *"dùng entity, repository của framework cho đảm bảo"* ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1) → `@Entity`/`PanacheRepositoryBase`; Hướng B bị loại, không hạ AC-S21-08/19 | VF-S21-03; V-S21-96 |
| Compile FAIL 200 lỗi (API cũ bị xóa, không có API thay thế được dạy) | Bảng ánh xạ API cũ→mới theo từng plugin trong item re-issue; compile PASS trước khi bật `DIRECT` | VF-S21-05; V-S21-95 |
| Entity Registry chưa định nghĩa sau amendment | `@RegisterEntity` do Core verify (không phải `PluginRepositoryRegistry` plugin-local); fail-closed | V-S21-96/97 |

**Không** đổi scope/AC, **không** cần xác nhận người dùng mới cho amendment này (giữ đúng chỉ thị), nhưng gate scope bị đảo vẫn Pending; cần reviewer re-check kỹ thuật bổ sung (`REV-S21-003` 1.2 PASS là design-level trước amendment). Chưa tuyên bố implementable khi chưa PoC compile/schema resolve PASS; TASK-636 giữ **Blocked** tới khi PM mở rộng write scope và re-issue.

## 16. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Đề xuất phương án C; kiến trúc mục tiêu; threat model; Core-table matrix tóm tắt; roadmap 9 plugin; dual-mode; truy vết Q1–Q14/AC; Q13–Q14 Pending | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Approved/Design ready |
| 0.2 | 2026-12-08 | Revision sau PM review 0.1: bỏ `BYPASSRLS` khỏi `openerp_meta`/`openerp_platform`; thêm `openerp_control` (CREATEROLE + pg_signal_backend); grant contract view cho role ổn định `<schema>_app`; ghi residual log literal; cập nhật risk R-S21-04 | PM review READ-S21-001 §10.3 R-S21-D01…D05, D07; Self-reviewed; chưa Design ready |
| 0.3 | 2026-12-08 | Bổ sung Q13/Q14 theo CONF 1.1: mục tiêu G-S21-07/08; quyết định D-08/D-09; threat T-S21-13…15; mục 9.5 backup/restore/health + proof gate; Q13/Q14 chuyển Decided; AC-S21-14/17 trace; verification matrix Q14; residual risk R-S21-01/02/11…13; item dự kiến TASK-616…618 | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: D-10 provisioning identity + DBA SUSET bootstrap; role `openerp_provisioner`; audit `log_statement='all'`/`ddl`; M-01…M-05 test matrix; S-01…S-10 coverage; Q13-01…16 backup/restore/health/proof role matrix; AC-S21-06/07/12/14/17 trace; risk R-S21-14…16; item TASK-619/620 | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | **Consistency pass REV-S21-001 1.1; không đổi baseline kỹ thuật 0.4.** Đồng bộ tham chiếu **M-06** (restore/drill DB/schema pre-provisioned, `pg_restore --schema`, drill không `--clean`, production `--clean` kèm `--schema`, `prs_*` không tạo DB/schema) và **M-07** (verifier `openerp_verifier` HEAD artifact/manifest/checksum/key + attestation/token one-time TTL/scope; metadata giả không qua gate) với ADR-002 0.5, ADR-003 0.5, DES-DB 0.5, DES-ARCH 0.5, DES-API 0.5; bổ sung D-08/§9.5/AC-S21-06/14, test 11–12 + 19–20, §12.1.4 disposition M-06/M-07/S-11…S-22, risk R-S21-17/18; cập nhật input REV 1.1/HANDOFF 1.8/baseline `86198b68` | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **M-06 remediation theo evidence runtime `evidence_rev_1_2`:** §9.5/§10.2/§12.1 cập nhật `pg_restore --role=<schema>_owner`, drill no `--clean`, production `--clean` + drop/reprovision `api_*_v` + post-restore grant, preflight owner/membership/PUBLIC, `DROP ROLE prs_*` rc=0; §12.1.4 disposition 0.6 + evidence `06_designs/db/evidence_0_6/`. M-07 giữ 0.5, không thiết kế lại. Không đổi câu trả lời Q1–Q14. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; Self-reviewed; **chưa Design ready/Approved** |
| 0.8 | 2026-12-08 | **S-26 closure (Medium) + S-25 refs:** 3 action contract view là first-class trong CHECK/enum, `action varchar(64)` + migration idempotent; `detail.error_code` chỉ mã lỗi gốc, không thay `action`; D-08/§14 đồng bộ. S-25: refs ADR-002/ADR-003/DES-DB/DES-API/DES-ARCH 0.8, REV 1.3, HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. Actual PG16.16 `06_designs/db/evidence_0_8/01_s26_audit_action.log`. Không đổi Q1–Q14; M-06/M-07 giữ 0.6. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; REV `05_audit_action_gap_output.log`; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.9 | 2026-12-09 | **TASK-625 decision (HANDOFF-S21-027):** chọn hướng **B** — migrate read call-site 9 plugin sang SQL/ORM qua `PluginDbClient`/`PluginDbSession`; không implement `PluginQueryRegistry` production. Thêm §8.4: evidence V11, inventory 164 read + 12 cross read + 169 write, so sánh A/B (contract `totalRows`/`RETURNING`, GUC/manifest/compiler, cross-plugin view, pool, rollback, effort), phạm vi read-first 3 tranche, **facade dual-mode `queryId`+SQL** (không gọi thẳng `PluginDbClient` khi còn GATEWAY/SHADOW), SDK `queryPage`/normalization parity, tenant/pool, rollout/rollback, test T625-01…07, residual write/contract view/bulk/pagination. Không hạ AC-S21-13; M-12 vẫn blocker riêng; không tuyên bố Design ready/QA. | HANDOFF-S21-027 1.0; TASK-625 0.1; `S21-021_07_shadow_runtime.log`; code SDK `DirectPluginDataAccess`/`PluginDbClient`/`PluginDbSession`, `PluginQueryDefinition`, `PluginDataExecutor.plain`; manifest 9 plugin; Self-reviewed; **chưa Design ready/Approved** |
| 1.0 | 2026-12-12 | **Hoàn thiện 100% thiết kế Sprint 21 (`HANDOFF-S21-028` & `CONF-S21-001` 1.3):** chốt `M-12` Phương án B (A1, narrow residual `R-S21-19`); chốt 10 cross-plugin contract view + 2 PII allowlists (`A2`, `TASK-627`, canonical `api_employee_profile_v` 32 cột & `api_form_response_v` 11 cột, bỏ `api_employee_document_v`); chốt 100% phạm vi hạ tầng/runtime (`A3`): `S-30` legacy target rollback, `S-33` TTL max 60s, `S-35` gate ordering + dispatch aud guard, `OBS-05/06`, `DES-API` §8/§9/§12 sync, PgBouncer `session`+`auth_query` (6432), MinIO/S3, `VaultSecretStore` (`openerp.plugin.db.secret.provider=VAULT`), `postgres-replica` (5433) + `DEDICATED`, Prometheus metrics/alerts, plugin health/backup/restore clients, `PLATFORM_ACCESS` + Core-read log sink, E2E 3 container `T21-11`. Chờ `REV-S21-001` 1.6 và PM xét Design ready. | `CONF-S21-001` 1.3; `HANDOFF-S21-028` 1.0; `REV-S21-001` 1.5; `TR-S21-001` 1.4; `ADR-S21-001` 0.9; `ADR-S21-003` 1.2; `DES-ARCH-S21-001` 0.12; `DES-DB-S21-001` 0.12; `DES-API-S21-001` 1.4; Self-reviewed (`Ready for Independent Review`) |
| 1.1 | 2026-12-14 | **Reopen amendment theo chỉ thị người dùng:** đảo Q6 → Entity/Repository type-safe; đảo Q7 → cross-plugin chỉ gRPC/Kafka, ZERO REST (24 call-site); supersede phần S-30; rollback gRPC flag; primary/replica + fail-closed; scale-out có/không + evidence. Thêm mục 15 (rework scope, trade-off, threat T-R21-01…05, migration/rollback, verification); giữ 1.0 và mọi AC/bất biến không bị đảo. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; Self-reviewed; **Draft/Proposed, Pending PM + reviewer, chưa Approved/Design ready** |
| 1.2 | 2026-12-14 | **Sửa 8 finding `REV-S21-003`:** thêm mục 15.6 tóm tắt bổ sung F-01…F-08 (đều nằm tại ADR-S21-004 1.1 / DES-ARCH 0.14 / DES-DB 0.14 / DES-API 1.6); gắn nhãn "bản trước reopen" cho input (F-08); cập nhật trạng thái chờ re-check. Không đổi scope/AC/verification. | `REV-S21-003` 1.0; [HANDOFF-S21-042](./12_HANDOFF-S21-042_architect_review_remediation.md) 1.0; [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.1; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check** |
| 1.3 | 2026-12-14 | **Entity feasibility resolution (Hướng A, không đổi scope/AC):** thêm mục 15.7 bảng gap→quyết định (POM/Panache, artifact SPI, facade typed-JDBC loại, compile FAIL, Entity Registry `@RegisterEntity`) + verification V-S21-94…97; trỏ ADR 1.3 §14.1 / DES-DB 0.15 / DES-ARCH 0.16. Không đổi scope/AC/verification cũ, không code/item/rules, không tự duyệt. | [HANDOFF-S21-054](./14_HANDOFF-S21-054_architect_entity_feasibility.md) 1.0; [HANDOFF-S21-050](../07_items/00_HANDOFF-S21-050_dev_tranche_c.md) 1.0; [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.3; PM verify read-only; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check kỹ thuật bổ sung** |
