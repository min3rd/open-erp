# ADR-S21-003 — Migration Ownership, Protocol Disposition, Dual-Mode và Sửa Rule

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S21-003 / Architecture Decision Record / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Lịch sử Accepted/Approved 0.9–1.1 giữ nguyên; 1.2 Proposed; 1.3 Draft/Proposed — §2.2 (Protocol disposition) và §2.4 (rule amendment) bị SUPERSEDED bởi [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0 theo chỉ thị người dùng 2026-12-14; §2.1 migration/backup + §2.3 dual-mode nền tảng vẫn có hiệu lực** — Pending PM đối soát + reviewer độc lập, KHÔNG Design ready/Approved cho phần 1.3 / 1.3 / 2026-12-14 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; rule #24/§2.7 & auth 1.0–1.1 đã Accepted/Approved; phần 1.2 **Pending re-check (`REV-S21-001` 1.6)**; docs QA `check-docs` |
| Đầu vào | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3 (Q5/Q6/Q7/Q8/Q11/Q13/Q14 + A1 M-12 Phương án B + A3 100% phạm vi); [HANDOFF-S21-028](./09_HANDOFF-S21-028_architect_100pct_design.md) 1.0; [SOL-S21-001](./01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](./02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) 0.8; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.5; [TR-S21-001](../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) 1.4; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [BUG-326](../07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md) 0.3; `AGENTS.md` #24; `agent_architect.md` §2.7 |
| Đọc trước / đọc tiếp | [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) / [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) · [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) · [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) |

> [!IMPORTANT]
> **ADR đã Accepted/Approved ngày 2026-12-08.** Người dùng duyệt nội dung sửa rule tại mục 2.4.2 (`AGENTS.md` điều cấm #24) và 2.4.3 (`agent_architect.md` §2.7) trong phiên làm việc chính, PM ghi nhận và đã cập nhật đúng nguyên văn. Q13/Q14 đã chốt tại CONF 1.1: migration/rollback/destructive gate tuân theo **backup proof gate** của Q13; Q14 là chuẩn nghiệm thu bước 08. Rollback rule theo mục 2.4.3 nếu mô hình direct thất bại.
>
> **Bản 1.0 (2026-12-08):** bổ sung mục 2.2.4 — plugin → Core tại `/api/v1/internal/cross-plugin-writes` chỉ dùng `PLUGIN_SERVICE` JWT (mTLS khi có hạ tầng); bỏ nhánh fanout token và header identity; mismatch 403 + audit DENY. Quyết định do người dùng/điều phối viên chốt (phương án 1) sau `BUG-326`; mọi phương án khác phải có ADR/CONF và người dùng duyệt, không chấp nhận residual risk ngầm.
>
> **Bản 1.1 (2026-12-09):** đồng bộ §2.2.4 với code/test hotfix BUG-326 — request có `X-Plugin-Fanout-Token` khác rỗng → 403 **bất kể JWT**, không fallback header; 401 chỉ khi không có fanout header và thiếu/sai service JWT, dùng mã hiện hữu `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` (bỏ đề xuất mã 401 mới chưa triển khai); audit DENY dùng wire key `decision`/`reason`/`code`/`trace`. Không đổi quyết định auth 1.0.
>
> **Bản 1.2 (2026-12-12, HANDOFF-S21-028 & CONF-S21-001 1.3):** hoàn thiện 100% phạm vi: (1) **S-30 (§2.2.1):** plugin đích (`employee`, `catalog`) cài đặt endpoint legacy `POST /api/v1/internal/entity-write` chỉ hoạt động khi `openerp.plugin.data.entity-write-proxy-retired=false` để chạy rollback `FORM_ENTITY_WRITE_MODE=PROXY` (`T21-08`), trả `410 ENTITY_WRITE_PROXY_RETIRED` và xóa sau P4; (2) **M-12 Phương án B (§2.2.3):** chốt `ack-timeout` 1800s > retry/DLQ budget ~1055s, không auto `FAILED -> OK`, không `LATE_APPLIED`, xử lý ngoại lệ qua ops replay có kiểm soát + narrow residual; (3) **OBS-05/06 (§2.2.4):** khóa thứ tự kiểm fanout-trước-JWT và mã 401 hiện hữu làm canonical, chốt bắt buộc bổ sung `DECISION`/`REASON`/`CODE`/`TRACE` (wire `trace`) vào `CrossPluginWritePayloadKey` (bỏ ghi chú follow-up chưa chốt). Phần 1.2 chờ `REV-S21-001` 1.6 xác nhận.

> **Bản 1.3 (2026-12-14, reopen amendment — đọc trước §2.2/§2.4):** chỉ thị người dùng ngày 2026-12-14 ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4) **đảo ngược Q6/Q7**. Hệ quả:
>
> - **§2.2 Protocol disposition bị SUPERSEDED** bởi [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0 mục 4–6: cross-plugin data không còn "bỏ gRPC/Proxy giữ Kafka" mà là **chỉ gRPC/Kafka, ZERO REST**; S-30 (`POST /api/v1/internal/entity-write`) bị xóa, rollback dùng gRPC gateway mode + feature flag. **Không xóa nội dung cũ** — §2.2 giữ làm lịch sử/quyết định đã từng được duyệt; không được dùng làm cơ sở triển khai mới.
> - **§2.4 (đề xuất sửa `AGENTS.md` #24 và `agent_architect.md` §2.7) bị SUPERSEDED** bởi nội dung thay thế tại [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) mục 9. Rule hiện hành (đã áp 2026-12-08) **giữ nguyên** cho đến khi người dùng xác nhận lại scope mới và PM áp text mới; architect không tự sửa rule.
> - **§2.1 Migration ownership, destructive gate/backup proof (Q13), §2.3 dual-mode nền tảng (Q11) và §2.2.3 residual A1 (M-12 Phương án B, Kafka/outbox) vẫn có hiệu lực**, trừ phần S-30 nêu trên. Không hạ AC-S21-06/07/14/17.
> - Mọi tham chiếu "bỏ gRPC" trong ADR này phải đọc là "bỏ REST data plane", theo nguồn 2026-12-14. Phần 1.3 chưa được review độc lập; không tuyên bố Approved cho nội dung superseding.

## 1. Bối cảnh

### 1.1. Quy định hiện hành đang chặn mô hình mới

| Nguồn | Nội dung hiện hành | Xung đột |
| :--- | :--- | :--- |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #24 | "Frontend/Backend Plugin gọi thẳng REST API Plugin khác (phải qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy)." | Q7 bỏ `PluginDataServiceGrpc`/Internal Write Proxy; plugin tự kết nối DB; Q1 cho đọc bảng Core. |
| [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7 | "Các Plugin độc lập tuyệt đối không được truy cập trực tiếp bảng CSDL hoặc gọi chéo REST API client-side lẫn server-side của nhau." Giao tiếp liên plugin chỉ qua 3 kênh: gRPC Data Service, Core Internal Write Proxy, Kafka. | Trái trực tiếp Q1/Q6/Q7. |
| [AGENTS.md](../../../../AGENTS.md) — Multi-tenant | Mọi query/mutation/cache/message phải có tenant context đã xác thực; không tin tenant ID client. | Không đổi; thiết kế phải chứng minh fail-closed. |
| [AGENTS.md](../../../../AGENTS.md) — Entity Registry | Entity plugin phải đăng ký registry. | Không đổi; Q5 giữ bắt buộc. |

### 1.2. Hiện trạng migration/protocol

| Hạng mục | Hiện trạng | Bằng chứng |
| :--- | :--- | :--- |
| Migration | Core đọc manifest/bundle, kiểm checksum SHA-256, chạy SQL, ghi `plugin_schema_history` trong schema tenant; plugin container không chạy Flyway, không giữ DDL. | PluginMigrationExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, đã xóa trong Sprint 22) |
| Role schema | `TenantDatasourceService` grant `USAGE, CREATE` và `ALL PRIVILEGES` cho `<schema>_app`; runtime có thể DDL nếu role dùng trực tiếp. | TenantDatasourceService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`, đã xóa trong Sprint 22) |
| gRPC data | `PluginDataGrpcService` nhận `queryId` + params; Gateway/Core executor thực thi descriptor. | PluginDataGrpcService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java`, đã xóa trong Sprint 22) |
| Internal Write Proxy | `/api/v1/internal/entity-write/{pluginId}`; form dùng `EntityWriteProxyClient` để ghi entity plugin khác. | `InternalEntityWriteProxyResource.java`; `EntityWriteProxyClient.java` — **đã xóa trong scope mở lại 2026-12-14 (TASK-631)**, chỉ còn là lịch sử bị supersede |
| Kafka | Transactional outbox + `openerp.events`; workflow `auto_entity_update` đã publish event. | OutboxPublisher.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/outbox/OutboxPublisher.java`, đã xóa trong Sprint 22); [WorkflowEngineService.java](../../../../plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/service/WorkflowEngineService.java) |
| Dual-mode | Chưa có cờ dữ liệu theo plugin/tenant; `tenant_plugins` chỉ có trạng thái lifecycle. | [V3.0.0](../../../../src/backend/src/main/resources/db/migration/V3.0.0__plugin_manager_schema.sql) |

## 2. Quyết định

### 2.1. Migration ownership (Q5/Q6)

| Hạng mục | Quyết định |
| :--- | :--- |
| Schema | Core tạo/drop `tenant_<id8>_<plugin>`; plugin không `CREATE SCHEMA`. |
| Role | Core tạo/drop `<schema>_app`, `pdb_*`, `tenant_<id8>_reader`; grant/revoke **qua role control-plane `openerp_control`** (`SET LOCAL ROLE` trong transaction audit); `openerp_app` không có `CREATEROLE`. |
| Migration history | Core sở hữu `plugin_schema_history` (trong schema plugin) + `core_meta.plugin_migration_run` (audit xuyên tenant). |
| Migration file | Plugin đóng gói trong manifest/bundle: `version`, `file`, `checksum` SHA-256, `rollback_file`, `rollback_checksum`, `destructive`, `requires_backup`, `transactional`. |
| Migration execution | Chỉ Core chạy bằng connection `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner`; **một writer**; advisory lock theo schema + `tenant_plugins.status=UPGRADING`. `openerp_migrator` vẫn `NOLOGIN` (M-05). Audit `MIGRATION_ROLE_USED` ghi **ngoài** transaction DDL bằng `openerp_migrator`/`openerp_app`, không bằng owner (S-17; DES-DB §7.6). |
| DDL runtime | **Cấm**; runtime role không `CREATE` trên schema/database/`public`; không owner bảng/sequence. |
| Entity Registry | Bắt buộc; manifest là nguồn entity; `PluginEntityRegistrar` + `PluginSchemaVerifier` kiểm trước `ACTIVE`. |
| Backup/rollback | Destructive migration/bất kỳ `DROP/ALTER SCHEMA` cần proof token + attestation do Core verifier phát sau HEAD/checksum/key (M-07), backup `VERIFIED`; plugin tự backup bằng role được cấp; thiếu/sai → fail-closed. Restore drill dùng DB/schema pre-provisioned, `pg_restore --role=<schema>_owner --schema` (M-06); production drop/reprovision contract view + re-grant ACL sau restore. |
| Uninstall | Mặc định giữ schema/dữ liệu (hành vi hiện hành); drop/alter schema chỉ sau backup proof + duyệt + audit. Uninstall chỉ đánh dấu `UNINSTALLED` không cần gate. |
| Restore sau migration fail | Restore từ backup `VERIFIED` của plugin; nếu không có, plugin ở `ROLLBACK_FAILED`/`FAILED`, không activate; không drop schema để "dọn". |

**Tách quyền DDL (D02):** migration schema/bảng do `openerp_migrator` + `SET LOCAL ROLE <schema>_owner` chạy; quản lý role (`CREATE ROLE`/`ALTER ROLE`/`DROP ROLE`, `pg_terminate_backend`) do `openerp_control` — `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE`, member `pg_signal_backend`, chỉ dùng qua `SET LOCAL ROLE` trong transaction ngắn có audit. `openerp_app` và role plugin **không** có `CREATEROLE`/`BYPASSRLS`/owner. Contract view grant cho role ổn định `<consumer_schema>_app`, không grant theo generation (chi tiết ADR-S21-002 0.8). Audit drop/reprovision contract view dùng action first-class `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` (`action varchar(64)`, S-26).

**Quy tắc checksum/lock:**

1. Chuẩn hóa CRLF → LF trước SHA-256 (giữ hành vi hiện hành).
2. Cùng version + cùng checksum → skip; cùng version + khác checksum → fail `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`.
3. Chạy lại migration đã apply → fail `PLUGIN_MIGRATION_ALREADY_APPLIED` (không silent).
4. Advisory lock `pg_advisory_xact_lock(hashtext('plugin_migration:' || schema))`; timeout → fail `PLUGIN_MIGRATION_LOCK_TIMEOUT`.
5. Migration lỗi giữa chừng: transaction rollback nếu `transactional=true`; nếu không, đánh dấu `FAILED`, chặn activation, yêu cầu restore backup.
6. Rollback file chạy theo thứ tự ngược; ghi `plugin_schema_history` trạng thái `ROLLED_BACK` (append-only, không xóa lịch sử).

#### 2.1.1. Destructive gate theo Q13

| Hạng mục | Quyết định |
| :--- | :--- |
| Phân loại | Migration `destructive=true`/`requires_backup=true` (DROP TABLE/COLUMN, ALTER TYPE thu hẹp, rewrite dữ liệu); mọi `DROP SCHEMA`/`ALTER SCHEMA`; gỡ plugin có drop/alter schema. Additive `ADD COLUMN`/`CREATE INDEX` không thuộc nhóm phá hủy, vẫn audit nhưng không cần proof. |
| Điểm kiểm | `PluginMigrationExecutor` lấy proof token từ `PluginDbBackupProofService` rồi gọi `core_meta.op_assert_backup_proof(tenant, plugin, schema, operation, token)` **trước** DDL trong cùng transaction; `PluginLifecycleService`/platform uninstall gọi trước khi drop/alter schema. |
| Proof bắt buộc | Backup `VERIFIED` (hoặc `RESTORED` còn retention), đúng tenant/plugin/schema; verifier HEAD artifact/checksum/key + attestation token hợp lệ (chưa consume/hết hạn/đúng scope/operation); `taken_at` trong `proof_max_age_hours` (mặc định 24); `retention_until` > now + restore window; `schema_fingerprint` khớp hiện tại. |
| Fail-closed | Thiếu/sai → `PLUGIN_DB_BACKUP_PROOF_REQUIRED`/`_TOKEN_REQUIRED`/`_TOKEN_CONSUMED`/`_TOKEN_EXPIRED`/`_TOKEN_MISMATCH`/`_STALE`/`_MISMATCH`/`_CHECKSUM_MISMATCH`/`_UNVERIFIABLE`/`_EXPIRED`; không chạy DDL, không drop schema, không đổi `plugin_schema_history`; audit `BACKUP_PROOF_DENIED`/`BACKUP_PROOF_TOKEN_REJECTED`. |
| Không override | Sprint 21 không có endpoint/CLI bypass gate; mọi thay đổi phải có backup mới hợp lệ hoặc dừng thao tác. |
| Restore sau fail | Chỉ restore từ backup `VERIFIED`; restore role `prs_*` tạm theo Q13, member `<schema>_owner` `SET TRUE, INHERIT FALSE`; DB/schema target **pre-provisioned**, `pg_restore --role=<schema>_owner --schema` (M-06); production drop `api_*_v` trước restore + reprovision/re-grant sau; nếu restore fail, giữ plugin `ROLLBACK_FAILED`/`DEGRADED`, không drop schema, escalate theo runbook. |
| Audit | `BACKUP_PROOF_ATTESTED`/`BACKUP_PROOF_CHECK`/`BACKUP_PROOF_DENIED`/`BACKUP_PROOF_TOKEN_REJECTED`, `VERIFIER_ROLE_USED`, `MIGRATION_*`, `RESTORE_*`, `BACKUP_*`; tenant/plugin/schema/backup_id/actor/trace; không dump/secret/token. |

**Quan hệ với AGENTS.md #4:** gate này là cơ chế thực thi bất biến "không DROP/ALTER/gỡ plugin làm mất dữ liệu tenant khi chưa qua migration/backup". Q13 **không** thay đổi điều cấm #4; nó chỉ chuyển trách nhiệm thực thi backup sang plugin và thêm bằng chứng bắt buộc.

#### 2.1.2. Connection identity và DBA/SUSET bootstrap (M-02/M-05)

| Hạng mục | Quyết định |
| :--- | :--- |
| Connection identity | `openerp_provisioner` — `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, `CONNECTION LIMIT` nhỏ, member `openerp_migrator` `INHERIT FALSE, SET TRUE`; chỉ backend/migration job, loopback/network policy, credential secret store, `search_path=pg_catalog` (S-15), audit `MIGRATION_ROLE_USED`. `openerp_migrator`/`openerp_control`/`openerp_meta`/`openerp_verifier` giữ `NOLOGIN`. |
| Chuỗi SET ROLE | `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner` (DDL schema) hoặc → `SET LOCAL ROLE openerp_meta` (contract view). Sau `RESET ROLE` phải set lại chuỗi; không dựa trạng thái role cũ. |
| GUC SUSET | DBA/superuser set `log_statement`, `log_parameter_max_length`, `log_min_duration_statement` (và `temp_file_limit` nếu dùng) cho role ổn định và qua DBA settings job cho role động (`pdb_*`/`pbk_*`/`prs_*`). `openerp_control` chỉ set GUC user-settable (`search_path`, `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout`, `application_name`) + membership/role attributes. |
| Fail-closed | Role động tạo `NOLOGIN` + binding `PENDING`; chỉ `LOGIN`/cấp secret sau `settings_status=APPLIED`; quá deadline → drop role, `PLUGIN_DB_LOG_SETTINGS_PENDING`, audit. Thiếu/sai `openerp_provisioner` → `PLUGIN_DB_PROVISIONER_NOT_READY`, không migration/DDL. |
| Audit | `CONTROL_ROLE_USED`, `MIGRATION_ROLE_USED`, `META_ROLE_USED`, `VERIFIER_ROLE_USED`, `LOG_SETTINGS_APPLIED`/`PENDING`, `PROVISIONER_NOT_READY`; tenant/plugin/actor/trace; không secret. **S-17:** `MIGRATION_ROLE_USED` ghi bằng `openerp_migrator`/`openerp_app` transaction riêng trước/sau `SET LOCAL ROLE <schema>_owner`; không ghi khi đang owner (DES-DB §7.6). |
| Không chọn | `GRANT SET ON PARAMETER log_statement TO openerp_control` (PG15+) — làm control-plane có thể tắt audit; giữ cấu hình audit ngoài control plane. |

### 2.2. Protocol disposition (Q7/Q8)

#### 2.2.1. Bỏ khỏi data plane

| Thành phần | Hành vi sau Sprint 21 | Thời điểm |
| :--- | :--- | :--- |
| `PluginDataServiceGrpc` | Không còn là đường dữ liệu; plugin `DIRECT` gọi endpoint này nhận `PLUGIN_DATA_PROTOCOL_RETIRED`; sau rollout xóa service/proto. | Sau P4 toàn bộ 9 plugin |
| `PluginDataGatewayClient` | Không dùng cho direct; giữ tạm cho `GATEWAY`/`SHADOW_READ`. | Xóa sau P4 |
| `InternalEntityWriteProxyResource` | Giữ tạm trong giai đoạn chuyển đổi P1–P3 khi `openerp.plugin.data.entity-write-proxy-retired=false`: `POST /api/v1/internal/entity-write/{pluginId}` forward tới plugin đích `POST /api/v1/internal/entity-write` (body `{ entity_name, record, idempotency_key }`); plugin đích (`employee`, `catalog`) **phải** implement handler legacy này (tái sử dụng `plg_<plugin>_cross_plugin_inbox` + validate M-11) để drill rollback `FORM_ENTITY_WRITE_MODE=PROXY` (`T21-08`) chạy thông suốt. Khi `entity-write-proxy-retired=true` (mặc định P4), cả proxy và handler trả `410 ENTITY_WRITE_PROXY_RETIRED`; đường public/in-process gate luôn chặn `/internal/entity-write` (`403 PLUGIN_RUNTIME_PATH_FORBIDDEN`). | Xóa hoàn toàn sau khi form P4 + consumer target P4 |
| `PluginDataClient` (SDK) | Deprecated; thay bằng `PluginDataAccess`/`PluginDbClient`; xóa sau P4. | Sau P4 |
| Query descriptor `queries` | Giữ cho legacy `GATEWAY`; direct dùng SQL/ORM; có thể bỏ dần khỏi manifest 2.1. | Sau P4 |

#### 2.2.2. Giữ lại có kiểm soát (control plane, không phải data plane)

| Thành phần | Vai trò | Lý do giữ |
| :--- | :--- | :--- |
| `PluginRuntimeGatewayService` | Route HTTP request từ UI tới plugin container/in-process; mang tenant/user/permission đã xác thực | Không phải đọc dữ liệu; cần cho UI/plugin runtime. |
| `PluginTenantBootstrapService` | Bootstrap tenant/plugin | Command nội bộ, không đọc dữ liệu nghiệp vụ. |
| Workflow internal HTTP (`/api/v1/internal/workflow/**`) | Tạo/act task workflow | Command orchestration; không đọc dữ liệu plugin khác. |
| Credential issuance endpoint | Cấp descriptor DB | Control plane mới; không phải data gateway. |
| Kafka/outbox | Event/async | Q8 giữ. |
| Entity Registry API | Metadata | Core quản lý. |

**Nguyên tắc phân biệt:** nếu mục đích là **lấy/ghi dữ liệu nghiệp vụ** → direct DB (own schema), Core-read view, contract view hoặc Kafka. Nếu mục đích là **lệnh điều phối/tiến trình** → internal HTTP control plane được giữ, nhưng phải xác thực service token/tenant và không trả dữ liệu nghiệp vụ thay cho DB.

#### 2.2.3. Cross-plugin write qua Kafka

- Không ghi trực tiếp bảng plugin khác.
- Form mapping (`target_plugin`, `target_entity`, `target_field`) chuyển thành event:
  - Event `form.entity.write.requested` với `event_id`, `tenant_id`, `producer=form`, `target_plugin`, `target_entity`, `record`, `idempotency_key`, `trace_id`.
  - Target plugin consume, validate target entity thuộc plugin mình, ghi trong schema của mình, phát `form.entity.write.applied` hoặc `form.entity.write.failed`.
  - Form cập nhật `entity_write_status` = `PENDING`/`OK`/`FAILED` (giữ đúng 4 trạng thái tổng thể `PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND` tại API settlement; **không** thêm `LATE_APPLIED`); timeout job đánh `FAILED` (`ACK_TIMEOUT`) nếu quá ngưỡng `ack-timeout` không có ack.
  - **Chốt `M-12` Phương án B (`CONF-S21-001` 1.3 A1):** `openerp.cross-plugin-write.ack-timeout-seconds` (mặc định **1800s**) phải luôn **lớn hơn** tổng budget retry + chuyển DLQ (~1055s, giữ sai số an toàn >= 700s). **Cấm** tự động chuyển ngược `FAILED -> OK` khi ack đến muộn sau timeout. Nếu xảy ra ngoại lệ ack vượt 1800s trong thời gian timeout/cách ly Kafka, xử lý bằng **ops replay có kiểm soát**: đối chiếu `plg_<plugin>_cross_plugin_inbox` theo `event_id`/`idempotency_key` để không ghi trùng, thực thi applier idempotent nếu chưa ghi, ghi audit `CROSS_PLUGIN_WRITE` (ops-replay + actor + trace) và phát alert bất thường. Chấp nhận narrow residual risk (`SOL-S21-001` `R-S21-19`). Chi tiết tại `DES-ARCH-S21-001` 0.12 §16.11.
- Workflow `workflow.auto_entity_update` giữ event; target plugin consumer chịu trách nhiệm ghi; không dùng Proxy.
- Outbox: plugin ghi outbox trong schema của mình trong cùng transaction; relay Core/Kafka đảm bảo at-least-once; consumer idempotent theo `event_id`/`idempotency_key`.
- DLQ `openerp.events.dlq`; replay tooling; audit.

#### 2.2.4. Internal command-plane auth (BUG-326)

**Phạm vi:** `POST /api/v1/internal/cross-plugin-writes`, `POST /api/v1/internal/cross-plugin-writes/{eventId}/applied`, `POST /api/v1/internal/cross-plugin-writes/{eventId}/failed` — chiều plugin → Core. Đây là command plane enqueue/settlement qua outbox, không phải data plane và không gọi REST plugin đích.

**Quyết định (phương án 1, người dùng/điều phối viên chốt 2026-12-08):**

| Hạng mục | Quyết định |
| :--- | :--- |
| Identity duy nhất | `X-Plugin-Service-Token` chứa JWT `type=PLUGIN_SERVICE` với claim `tenant_id`, `plugin_key`; tenant/plugin nguồn lấy từ JWT, không từ body/header. Token hiện hành còn phát hành `scope` và `aud=plugin-data` nhưng hotfix chỉ enforce `type` + hai claim identity, chưa enforce `scope`/`aud` (hardening sau, không đổi quyết định). Khi có hạ tầng mTLS, client identity từ client cert là identity bổ sung/bắt buộc theo deployment; Sprint 21 chưa có hạ tầng này nên service JWT là bắt buộc. |
| Fanout token | **Bỏ nhánh fanout cho chiều plugin → Core tại endpoint này.** Request có `X-Plugin-Fanout-Token` khác rỗng → **luôn `403 CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`**, bất kể có/không có service JWT hợp lệ; không enqueue/settle, không fallback sang header identity. Fanout token chỉ còn là header Core → plugin một chiều (`PluginFanoutService`, `PLUGIN_FANOUT_TOKEN` trong container) hoặc per-plugin binding nếu có ADR/thiết kế bổ sung được duyệt. |
| `X-Tenant-Id`/`X-Plugin-Key` | Optional, chỉ để phát hiện spoof. Có mặt và khác claim JWT → `403 CROSS_PLUGIN_WRITE_TENANT_MISMATCH`/`CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`. Không dùng header làm identity và không fallback sang header khi JWT thiếu claim. |
| Thiếu/sai token | Chỉ xét khi **không** có fanout header: thiếu/sai/hết hạn/sai `type` JWT → 401 `UNAUTHORIZED`; JWT thiếu `tenant_id` → 401 `TENANT_CONTEXT_REQUIRED`; claim `tenant_id` không phải UUID → 401 `UNAUTHORIZED`; JWT thiếu `plugin_key` → 401 `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`; không enqueue. Hotfix **không thêm mã 401 mới**; các mã `CROSS_PLUGIN_WRITE_SERVICE_TOKEN_REQUIRED`/`_INVALID`/`_TENANT_REQUIRED` từng đề xuất ở DES-API 1.0 không được triển khai và đã bị thay bằng mã hiện hữu. |
| Thứ tự kiểm | (1) **fanout header** — có `X-Plugin-Fanout-Token` khác rỗng → 403 ngay, không cần/không xét JWT; (2) service JWT thiếu/sai → 401 `UNAUTHORIZED`; (3) thiếu claim `tenant_id` → 401 `TENANT_CONTEXT_REQUIRED`; claim `tenant_id` không phải UUID → 401 `UNAUTHORIZED`; (4) thiếu claim `plugin_key` → 401 `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`; (5) mismatch `X-Tenant-Id`/`X-Plugin-Key` với claim → 403; (6) validate body/registry/idempotency hiện hành. Lỗi auth không tạo outbox row và không settlement. |
| Audit DENY | `plugin_operation_logs`: `operation=CROSS_PLUGIN_WRITE`, `step=REQUEST_DENIED`, `result=FAILED`, `detail` dùng wire key `decision` (`DENY`), `reason`, `code`, `trace` (chuỗi rỗng khi không có span hợp lệ). `reason` hiện hành: `FANOUT_TOKEN_FORBIDDEN`, `TENANT_HEADER_MISMATCH`, `SOURCE_HEADER_MISMATCH`; `code` là mã 403 tương ứng. Ghi transaction `REQUIRES_NEW` để không bị rollback khi trả 403. Tenant/plugin lấy từ JWT khi JWT hợp lệ; không có JWT hợp lệ (thiếu/sai) dùng `tenant_id=null`, `plugin_key='unauthenticated'` — **không** ghi tenant/plugin giả từ header. Hotfix chỉ ghi audit DENY cho 403 fanout/header mismatch; 401 (thiếu/sai JWT, thiếu claim) không ghi audit row. Không ghi token/record/secret. **Chốt `OBS-05/06` (`HANDOFF-S21-028`):** `CrossPluginWritePayloadKey` **bắt buộc** bổ sung `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` (tách biệt với envelope `TRACE_ID("trace_id")`) để `CrossPluginWriteService` bỏ hoàn toàn string literal; thứ tự kiểm fanout-trước-JWT và bộ mã 401 hiện hữu là contract chính thức. |
| Settlement | `applied`/`failed` cũng chỉ nhận service JWT; `plugin_key` từ JWT phải bằng `request.targetPlugin()`, tenant JWT phải bằng tenant của event; lệch → 403 `CROSS_PLUGIN_WRITE_NOT_TARGET` hoặc 404 `CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND` theo contract hiện hành. |
| Không residual ngầm | Mọi phương án khác (giữ fanout token, tin header, token per-plugin không ledger, tắt kiểm tra) phải có ADR/CONF mới và người dùng duyệt; không được triển khai như “tạm thời” hoặc residual risk không ghi nguồn. |

**Phương án đã cân nhắc:**

| Phương án | Kết luận |
| :--- | :--- |
| A. `PLUGIN_SERVICE` JWT (+mTLS khi có hạ tầng) | **Chọn** — identity do Core cấp, gắn tenant/plugin, không phải inject shared secret vào mọi plugin container. |
| B. Fanout token per-plugin gắn tenant/plugin + kiểm ledger `ACTIVE` | Không chọn trong hotfix; cần ADR/thiết kế riêng về phát hành, rotation, ledger và revocation. |
| C. Giữ shared fanout token + header tự khai | Loại — chính là lỗ hổng BUG-326; phá cô lập tenant và audit sai nguồn. |
| D. Tắt endpoint chờ mTLS | Loại — chặn nghiệp vụ form/TASK-621; service JWT đã đủ fail-closed và có thể nâng cấp mTLS sau. |

**Ranh giới hiện hành:** quyết định này áp dụng bắt buộc cho `/cross-plugin-writes`. Các internal endpoint khác còn nhận fanout token (`InternalWorkflowProxyResource`, `InternalEntityWriteProxyResource`, `InternalPluginEventResource`, `InternalTenantAdminsResource`) là debt bảo mật đã biết, phải xử lý bằng item riêng; không được dùng làm tiền lệ cho endpoint mới và không mở rộng hotfix BUG-326. Việc `PLUGIN_FANOUT_TOKEN` vẫn được inject vào mọi plugin container (`PluginLifecycleService.runtimeEnv`) **không** bị thay đổi bởi hotfix này; chỉ endpoint cross-plugin-writes từ chối token đó, nên các endpoint còn lại vẫn là bề mặt tấn công cần xử lý.

**Kiểm chứng bắt buộc:** xem `V-S21-65`; test âm phải chứng minh không có outbox row/settlement cho tenant/plugin giả và audit DENY tồn tại sau rollback.

### 2.3. Dual-mode rollout (Q11)

| Thành phần | Thiết kế |
| :--- | :--- |
| Cột trạng thái | `tenant_plugins.data_access_mode VARCHAR(16) NOT NULL DEFAULT 'GATEWAY'`; check `GATEWAY|DIRECT|SHADOW_READ`. |
| Global kill switch | `openerp.plugin.db.direct-enabled=false` buộc `GATEWAY` toàn hệ thống. |
| Chọn theo request | Core gateway/in-process context gửi `data_access_mode` cho plugin; SDK chọn `GatewayPluginDataAccess`/`DirectPluginDataAccess`. |
| `SHADOW_READ` | Chỉ đọc: chạy direct + gateway, so sánh row hash/count; không dual-write; mismatch log + metric; không trả direct result đến khi QA chốt. |
| Canary | `DIRECT` theo tenant; monitor lỗi/latency/audit; rollback `GATEWAY`. |
| Thứ tự | catalog → org-structure → in-app-notification → employee → workflow → form → attendance → document-template → office-webapp (SOL mục 8). |
| Điều kiện chuyển | Cross-tenant pass; credential leak 0; DDL runtime bị từ chối; shadow mismatch dưới ngưỡng QA; **backup proof gate + restore drill pass**; **DBA settings `APPLIED` cho role direct và log audit đúng**; không Critical/High mới. |
| Rollback | `GATEWAY`; đóng pool direct; revoke credential; dữ liệu giữ nguyên; không migrate ngược. |
| Audit | Mọi đổi mode ghi `core_meta.plugin_db_audit`/`plugin_operation_logs`; actor/trace. |

**API đổi mode (đề xuất):** `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode`; body `{ "mode": "DIRECT" }`; permission `core:plugin:manage`; preflight kiểm plugin hỗ trợ direct, contract view đủ, credential cấp được; lỗi chuẩn 4 khuôn mẫu. Chi tiết DES-API-S21-001.

### 2.4. Đề xuất sửa `AGENTS.md` điều cấm #24

#### 2.4.1. Nội dung cũ (đã thay thế, giữ lịch sử)

> "24. Frontend/Backend Plugin gọi thẳng REST API Plugin khác (phải qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy)."

#### 2.4.2. Nội dung thay thế đề xuất

> **24.** Frontend/Backend Plugin gọi thẳng REST API của Plugin khác để lấy/ghi dữ liệu, hoặc truy cập bảng CSDL ngoài phạm vi được cấp. Plugin chỉ được:
> (a) đọc/ghi dữ liệu của chính mình trong schema `tenant_<id8>_<plugin>` bằng credential ngắn hạn do Core cấp;
> (b) đọc read-only qua view hợp đồng do Core quản cho bảng Core/cross-plugin đã đăng ký và được duyệt;
> (c) giao tiếp bất đồng bộ qua Kafka/outbox.
> Cấm ghi chéo bảng plugin khác, cấm đọc bảng platform-admin/toàn cục/tenant khác, cấm `PluginDataServiceGrpc` và Core Internal Write Proxy sau khi Sprint 21 hoàn tất.

**Lý do:**

- Giữ nguyên tinh thần "không gọi chéo REST để lấy dữ liệu" và "không đọc dữ liệu ngoài phạm vi".
- Thay 3 kênh cũ bằng mô hình direct DB + view hợp đồng + Kafka, đúng Q1/Q6/Q7/Q8.
- Nêu rõ ngoại lệ duy nhất (own schema, Core-read view, contract view, Kafka) và điều cấm platform-admin.

#### 2.4.3. Đề xuất sửa `agent_architect.md` mục 2.7

**Nội dung cũ (đã thay thế, giữ lịch sử):**

> "Các Plugin độc lập tuyệt đối không được truy cập trực tiếp bảng CSDL hoặc gọi chéo REST API client-side lẫn server-side của nhau."
> "Giao tiếp liên Plugin (Cross-Plugin) chỉ được phép diễn ra ở tầng Backend thông qua 3 kênh chuẩn hóa: gRPC Data Service, Core Internal Write Proxy, Message Broker."

**Nội dung thay thế đề xuất cho mục 2.7:**

> **7. Ràng Buộc Ranh Giới & Truy Cập Dữ Liệu Liên Plugin:**
> - Plugin chỉ truy cập dữ liệu qua schema `tenant_<id8>_<plugin>` của chính mình, bằng credential ngắn hạn do Core cấp; role runtime không DDL, không owner, không `SUPERUSER`/`BYPASSRLS`.
> - Đọc bảng Core chỉ qua view read-only `core_read.*` do Core quản, theo ma trận đã duyệt tại ADR-S21-001; cấm bảng platform-admin/toàn cục/tenant khác.
> - Đọc chéo plugin chỉ qua view hợp đồng read-only do Core quản, khai báo `cross_plugin_reads` và được duyệt; không mặc định grant bảng plugin khác.
> - Ghi chéo plugin chỉ qua Kafka/outbox; cấm ghi trực tiếp bảng plugin khác, cấm `PluginDataServiceGrpc`/Core Internal Write Proxy sau retirement.
> - Frontend Plugin chỉ giao tiếp Backend của chính Plugin; mọi truy cập dữ liệu phải có tenant context đã xác thực, fail-closed, audit.
> - Kiểm soát giao thức/credential/migration theo ADR-S21-001/002/003; ngoại lệ chỉ có hiệu lực sau khi người dùng duyệt và PM cập nhật rule.

**Phạm vi ngoại lệ:**

- Chỉ PostgreSQL; MongoDB/Redis ngoài phạm vi Sprint 21.
- Chỉ dữ liệu trong tenant đã xác thực; platform-admin/global vẫn cấm.
- Chỉ role/schema/view/Kafka như trên; không mở đường REST data cross-plugin.

**Điều kiện hiệu lực:**

1. Người dùng duyệt nội dung ADR-S21-003 (Q1–Q14 đã chốt tại CONF 1.1; rule amendment cần duyệt riêng).
2. PM cập nhật `AGENTS.md` #24 và `agent_architect.md` §2.7 đúng text được duyệt.
3. Reviewer kỹ thuật xác nhận; QA kiểm docs.
4. ADR chuyển `Accepted`/`Approved` có nguồn/ngày; trước đó giữ `Proposed`.

**Rollback rule:**

- Nếu mô hình direct thất bại: khôi phục text rule cũ, đặt `openerp.plugin.db.direct-enabled=false`, revoke credential direct, plugin về `GATEWAY`; dữ liệu giữ nguyên.
- Nếu người dùng không duyệt rule mới: ADR-S21-003 `Superseded`/`Rejected`; Q1/Q7 không triển khai; Sprint 21 dừng ở tài liệu.

#### 2.4.4. Hiệu lực và nguồn duyệt (2026-12-08)

- **Người quyết định:** người dùng dự án, phiên làm việc chính Claude Code, ngày 2026-12-08; PM ghi nhận và thực thi.
- **Nội dung duyệt:** nguyên văn mục 2.4.2 cho `AGENTS.md` điều cấm #24 và mục 2.4.3 cho `agent_architect.md` §2.7.
- **Đã cập nhật:** `AGENTS.md` #24 và `.agents/rules/agent_architect.md` §2.7 đúng text; không thêm/bớt nghĩa.
- **Hiệu lực:** từ 2026-12-08; ADR chuyển `Accepted/Approved`; các tài liệu/agent phải tuân theo rule mới.

### 2.5. Manifest schema 2.1 (đề xuất)

| Khối | Trường | Mục đích |
| :--- | :--- | :--- |
| `database` | `access` (`DIRECT`/`GATEWAY`), `schema` (`TENANT_PLUGIN`), `runtime_role` (`TENANT_PLUGIN`), `contract_version`, `statement_timeout_ms`, `max_pool_size`, `max_rows`, `read_replica` (`CONTROLLED`/`DISABLED`) | Khai báo nhu cầu direct; Core kiểm/ghi đè theo policy. |
| `cross_plugin_reads` | `producer`, `contract`, `columns`, `purpose`, `data_classification` | Allowlist contract; Core tạo/grant view. |
| `migrations[]` | thêm `rollback_file`, `rollback_checksum`, `destructive`, `requires_backup`, `transactional` | Migration/rollback an toàn. |
| `entities[].fields[]` | thêm `data_classification` (`PUBLIC`/`INTERNAL`/`PII`/`SENSITIVE`) | Sinh contract view/allowlist; audit. |
| `queries` | Giữ cho legacy; đánh dấu deprecated khi direct | Không dùng cho direct. |

**Tương thích:** Core đọc schema 2.0 và 2.1; plugin 2.0 chạy `GATEWAY`; plugin 2.1 có thể `DIRECT` sau khi duyệt. Manifest 2.1 không được chứa secret/credential.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Kết luận |
| :--- | :--- | :--- |
| A. Giữ 3 kênh cũ, chỉ thêm direct own | Ít thay đổi rule | Loại: không đáp ứng Q1/Q7; cross-plugin vẫn gateway. |
| B. Bỏ gRPC/Proxy big-bang | Nhanh | Loại: rủi ro 9 plugin; không rollback. |
| C. Bỏ dần + dual-mode + contract view + Kafka (chọn) | Từng plugin, cờ, rollback | **Chọn** |
| D. Cho plugin tự chạy migration | Plugin tự chủ | Loại: trái Q5/Q6; khó checksum/rollback. |
| E. Giữ Internal Write Proxy cho ghi chéo | Ít thay đổi | Loại: trái Q7/Q8; proxy là data plane. |
| F. Bỏ Kafka, dùng direct write/event bus khác | Đơn giản | Loại: mất event/outbox; trái Q8. |

## 4. Hệ quả

### 4.1. Tích cực

- Migration ownership rõ; một writer; checksum/rollback; runtime không DDL.
- Bỏ data plane trung gian; giảm hop; plugin tự chủ transaction/pool.
- Cross-plugin write qua Kafka bền vững, có DLQ/replay.
- Dual-mode giảm rủi ro chuyển đổi 9 plugin.
- Rule mới phản ánh đúng mô hình, có điều kiện/rollback.

### 4.2. Tiêu cực

- Phải sửa code/proto/proxy/SDK; nhiều item.
- Form/workflow phải chuyển write sang event; cần consumer/idempotency/timeout.
- Dual-mode có hai code path; test matrix lớn.
- Rule amendment cần người dùng duyệt; nếu không, mô hình không có hiệu lực.
- Migration rollback phức tạp; backup proof gate thêm bước bắt buộc, có thể chặn DDL khi storage/backup lỗi (fail-closed có chủ đích).
- Plugin chịu trách nhiệm backup đúng nghĩa; Core chỉ verify metadata/checksum/fingerprint; residual risk đã được CONF 1.1 chấp nhận.
- Plugin phải được cấp `PLUGIN_SERVICE` JWT ngắn hạn; request còn gửi fanout token bị 403 (fail-closed), cần phối hợp phát hành token trước khi rollout.
- mTLS plugin → Core chưa có trong Sprint 21; service JWT là bắt buộc tạm thời, cần hạ tầng/ADR khi nâng cấp.
- Các internal endpoint khác còn nhận fanout token là debt bảo mật đã biết; cần item riêng, không mở rộng hotfix BUG-326.

### 4.3. Trung tính

- Không đổi schema dữ liệu plugin.
- Không đổi UI nghiệp vụ.
- Kafka/outbox hiện có được tái sử dụng.

## 5. Kiểm chứng

| Mã | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| V-S21-25 | Runtime role `CREATE TABLE`/`ALTER`/`DROP` | `permission denied` |
| V-S21-26 | Migration checksum sai/chạy trùng | Fail mã xác định; không apply |
| V-S21-27 | Hai writer đồng thời | Advisory lock; một writer; timeout fail |
| V-S21-28 | Destructive migration/schema DDL thiếu backup proof/token | Bị chặn `PLUGIN_DB_BACKUP_PROOF_REQUIRED`/`_TOKEN_REQUIRED`; không chạy; audit |
| V-S21-28b | Backup proof stale/mismatch/checksum/key/token sai | Bị chặn `_STALE`/`_MISMATCH`/`_CHECKSUM_MISMATCH`/`_UNVERIFIABLE`/`_TOKEN_*`; không DDL |
| V-S21-28c | Backup proof hợp lệ (M-07) | Verifier HEAD/checksum/key → attestation; gate pass; audit `BACKUP_PROOF_ATTESTED`/`BACKUP_PROOF_CHECK`; schema history đúng |
| V-S21-29 | Entity manifest thiếu registry/table | Activation fail |
| V-S21-30 | Plugin `DIRECT` gọi gRPC data | `PLUGIN_DATA_PROTOCOL_RETIRED` |
| V-S21-31 | Plugin `DIRECT` gọi Internal Write Proxy | `ENTITY_WRITE_PROXY_RETIRED` |
| V-S21-32 | Form submit mapping | Event `form.entity.write.requested`; target ghi; status `OK`/`FAILED` |
| V-S21-33 | Kafka redelivery | Consumer idempotent; không ghi trùng |
| V-S21-34 | Dual-mode `SHADOW_READ` | So sánh kết quả; mismatch log; không dual-write |
| V-S21-35 | Rollback `GATEWAY` | Plugin chạy lại gateway; dữ liệu nguyên |
| V-S21-36 | Rule docs | `AGENTS.md`/rules chỉ đổi sau duyệt; `check-docs` pass |
| V-S21-58 | Provisioning identity (M-05) | `psql -U openerp_migrator` fail `NOLOGIN`; `openerp_provisioner` login được; chuỗi `SET LOCAL ROLE openerp_migrator` → `<schema>_owner` chạy DDL; audit `MIGRATION_ROLE_USED`; thiếu role/settings → `PLUGIN_DB_PROVISIONER_NOT_READY`. |
| V-S21-59 | DBA settings gate (M-02) | Role `PENDING` không login; `openerp_control` set SUSET → `permission denied`; DBA job `APPLIED` → control `LOGIN` + cấp secret; quá deadline fail-closed. |
| V-S21-60 | Log value hợp lệ (M-01) | `SHOW log_statement` = `all`/`ddl` theo role; không `ddl,mod`; audit DDL từ provisioner và DML/SELECT từ pdb. |
| V-S21-61 | M-06 restore/drill | DB/schema pre-provisioned; `prs_*` không tạo DB/schema; `pg_restore --role=<schema>_owner --schema` (drill không `--clean`); production `--schema --clean --if-exists` không drop schema; object owner `<schema>_owner`; contract view drop/reprovision + post-restore grant; fingerprint verified; drill DB drop; `DROP ROLE prs_*` rc=0. |
| V-S21-62 | M-07 proof token/attestation | Fake checksum/key/location → verifier fail, không token; token expired/reused/wrong scope → chặn; valid artifact → pass; metadata đổi sau token → `_CHECKSUM_MISMATCH`; key revoke → `_UNVERIFIABLE`. |
| V-S21-63 | S-15/S-17 | Provisioner `search_path=pg_catalog`; audit `MIGRATION_ROLE_USED` ghi ngoài transaction DDL bằng migrator/app; DDL fail vẫn có audit. |
| V-S21-64 | S-18/S-19/S-20/S-21 | Retention enforce app+DB; log grep/retention; platform `PLATFORM_ACCESS`; tool 16.x + TOC không `api_*_v`. |
| V-S21-65 | Cross-plugin write auth (BUG-326, `OBS-05/06`) | Token thiếu/sai **và không có fanout header** → 401 `UNAUTHORIZED`; JWT thiếu `tenant_id` → 401 `TENANT_CONTEXT_REQUIRED`; thiếu `plugin_key` → 401 `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`; fanout token khác rỗng → 403 `_FANOUT_FORBIDDEN` **bất kể có/không có JWT**; JWT tenant A/plugin form + `X-Tenant-Id` tenant B → 403 `_TENANT_MISMATCH`; JWT plugin form + `X-Plugin-Key` plugin khác → 403 `_SOURCE_MISMATCH`; không outbox row/settlement cho tenant giả; audit `REQUEST_DENIED`/`FAILED` dùng `CrossPluginWritePayloadKey` (`DECISION`/`REASON`/`CODE`/`TRACE`, không string literal); JWT hợp lệ không header → 200, outbox tenant đúng; response lỗi đúng khuôn mẫu 4, không tiếng Việt. |
| V-S21-66 | `M-12` Phương án B (`CONF 1.3` A1) | Startup/config kiểm `ack-timeout-seconds` >= 1800s > tổng retry/DLQ (~1055s); ack sau `ACK_TIMEOUT` không tự đổi `FAILED -> OK`; ops replay kiểm `plg_<plugin>_cross_plugin_inbox` không ghi trùng, ghi audit + alert. |
| V-S21-67 | `S-30` Legacy proxy rollback (`T21-08`) | Khi `entity-write-proxy-retired=false` và `FORM_ENTITY_WRITE_MODE=PROXY`: `InternalEntityWriteProxyResource` gọi `POST /api/v1/internal/entity-write` trên `employee`/`catalog` ghi thành công qua inbox idempotent + validate M-11; bật `retired=true` → trả `410 ENTITY_WRITE_PROXY_RETIRED`. |

## 6. Rollout và rollback

| Bước | Hành động | Rollback |
| :--- | :--- | :--- |
| 1 | Thêm cột `data_access_mode`; API đổi mode; audit | Drop cột/API; về mặc định |
| 2 | Thêm backup/restore/health control plane + verifier attestation + proof gate; drill DB pre-provisioned; backfill `<schema>_owner` | Tắt gate/control plane; giữ schema/role; không ảnh hưởng gateway |
| 3 | Form chuyển write sang event; target consumer | Giữ Proxy tạm; tắt event |
| 4 | Từng plugin P1–P4 (kèm backup proof/restore drill) | Về `GATEWAY` từng plugin |
| 5 | Xóa gRPC/Proxy/SDK cũ | Khôi phục tag/backup; rule cũ |
| 6 | Cập nhật rule sau duyệt | Khôi phục text cũ; ADR Superseded |

**Hotfix BUG-326 (auth, 1.0/1.1):** không đổi schema/DB. Code resource + test âm đã triển khai; 32/32 test PASS (30/30 bắt buộc + 2/2 Kafka/disabled) trên PostgreSQL/Redis/Kafka thật; QA retest Pending. Rollback = redeploy bản trước, không cần migration. Trong thời gian chuyển, plugin còn gửi fanout token nhận 403 và phải được cấp service JWT; **không** bật lại nhánh fanout để “tương thích tạm”. Audit DENY và test âm phải giữ nguyên khi rollback code.

## 7. Câu hỏi mở

1. Có giữ `queries` trong manifest 2.1 cho cross-plugin legacy không? Đề xuất giữ đến P4, sau đó bỏ.
2. Có giữ Internal Write Proxy cho plugin chưa chuyển đổi không? Có, đến khi form + target P4; sau đó xóa.
3. Rule amendment có cần reviewer pháp lý/security riêng không? PM xác nhận.
4. Backup proof max age/retention/drill interval/proof token TTL cuối cùng do PM/QA chốt trong `TP-S21-001`; ADR chỉ đặt mặc định đề xuất (token 300s, min 60/max 900).
5. Có cần gate cho `ALTER TABLE` additive không? Đề xuất không; chỉ schema-level DROP/ALTER và migration destructive/requires_backup. Nếu PM muốn chặt hơn, mở AC riêng.
6. **M-06 chốt:** drill DB/schema do DBA/ops/Core owner pre-provision; `prs_*` không tạo DB/schema; thiếu → fail-closed.
7. **mTLS plugin → Core:** hạ tầng mTLS chưa có trong Sprint 21; khi triển khai phải có ADR/thiết kế xác định CA, client cert rotation và việc thay thế/bổ sung service JWT. Trước đó service JWT là bắt buộc.
8. **Fanout token cho internal endpoint khác:** `InternalWorkflowProxyResource`, `InternalEntityWriteProxyResource`, `InternalPluginEventResource`, `InternalTenantAdminsResource` còn nhận fanout token; PM cần cấp item riêng để chuyển sang service JWT/mTLS. Không mở rộng hotfix BUG-326.
9. **Audience/scope service JWT:** token hiện phát hành với `aud=plugin-data` và `scope=TENANT` dùng chung; hotfix chỉ enforce `type=PLUGIN_SERVICE` + claim `tenant_id`/`plugin_key`, chưa enforce `aud`/`scope`. Có nên tách audience/scope riêng cho cross-plugin write không? Đề xuất để hardening sau.
10. **`CrossPluginWritePayloadKey` (đã chốt ở 1.2 / `OBS-05/06`):** `CrossPluginWritePayloadKey` bắt buộc bổ sung `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` để `CrossPluginWriteService` loại bỏ toàn bộ string literal (chi tiết `DES-API-S21-001` 1.4 §3.1).
11. **`S-30` & `M-12` (đã chốt ở 1.2 / `CONF 1.3`):** legacy `POST /api/v1/internal/entity-write` trên `employee`/`catalog` chỉ phục vụ drill `T21-08` `PROXY` trước retire P4; `M-12` chốt Phương án B (không tự `FAILED -> OK`, ops replay có kiểm soát).

## 8. Tham chiếu

- [AGENTS.md](../../../../AGENTS.md) — điều cấm #24, Multi-tenant, Entity Registry.
- [agent_architect.md](../../../../.agents/rules/agent_architect.md) — mục 2.7.
- [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) Q5/Q6/Q7/Q8/Q11/Q13/Q14; AC-S21-06/07/14/17.
- [BUG-326](../07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md) 0.3; [HANDOFF-S21-015](../07_items/00_HANDOFF-S21-015_bug326_auth_hardening.md) 1.0; `TR-S21-001` 1.2 TC-S21-13/TC-S21-14.
- `InternalCrossPluginWriteResource.java` (**đã xóa 2026-12-14, TASK-631**); InternalCallAuthService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/service/InternalCallAuthService.java`, đã xóa trong Sprint 22); CrossPluginWriteService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/CrossPluginWriteService.java`, đã xóa trong Sprint 22); CrossPluginWriteCode.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/CrossPluginWriteCode.java`, đã xóa trong Sprint 22); CrossPluginWritePayloadKey.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/CrossPluginWritePayloadKey.java`, đã xóa trong Sprint 22); `CrossPluginWriteInternalResourceTest.java` (**đã xóa 2026-12-14**).
- PluginMigrationExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, đã xóa trong Sprint 22).
- PluginDataGrpcService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java`, đã xóa trong Sprint 22).
- `InternalEntityWriteProxyResource.java` (**đã xóa trong scope mở lại 2026-12-14, TASK-631**).
- OutboxPublisher.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/outbox/OutboxPublisher.java`, đã xóa trong Sprint 22).
- [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md).
- [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md).

## 9. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Đề xuất migration ownership, bỏ gRPC/Proxy, Kafka event, dual-mode, text sửa AGENTS #24 và agent_architect §2.7; chưa áp dụng | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Approved/Design ready |
| 0.2 | 2026-12-08 | PM review D02/D04: bổ sung tách quyền DDL role qua `openerp_control`; contract grant cho role ổn định; cập nhật tham chiếu ADR-002 0.2 | PM review tại READ-S21-001 0.4 §10.3 (R-S21-D02/D04); Self-reviewed |
| 0.3 | 2026-12-08 | Q13/Q14 theo CONF 1.1: thêm mục 2.1.1 destructive gate/backup proof fail-closed; cập nhật backup/rollback/uninstall/restore; điều kiện P4 có backup proof/restore drill; V-S21-28/28b/28c; rollout backup step; giữ nguyên đề xuất sửa rule #24/§2.7 (chưa áp dụng) | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: mục 2.1.2 connection identity `openerp_provisioner` + DBA/SUSET bootstrap (M-02/M-05); sửa migration execution; điều kiện chuyển mode có DBA settings; V-S21-58…60; giữ nguyên đề xuất sửa rule #24/§2.7 | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | Remediation REV-S21-001 1.1: destructive gate dùng proof token/attestation (M-07), restore pre-provisioned/`--schema` (M-06); S-15 provisioner `search_path`; S-17 audit ngoài transaction DDL; V-S21-28/28b/28c cập nhật + V-S21-61…64; giữ nguyên đề xuất sửa rule #24/§2.7 | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **M-06 consistency theo evidence runtime `evidence_rev_1_2`:** migration/restore dùng `pg_restore --role=<schema>_owner`; production drop/reprovision `api_*_v` + re-grant ACL sau restore; `prs_*` membership `SET TRUE, INHERIT FALSE`; V-S21-61 cập nhật. M-07 giữ 0.5, không thiết kế lại. Đề xuất sửa rule #24/§2.7 giữ nguyên, chưa áp dụng. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; Self-reviewed; **chưa Design ready/Approved** |
| 0.8 | 2026-12-08 | **S-26 + S-25 đồng bộ; đề xuất sửa rule #24/§2.7 giữ nguyên, chưa áp dụng.** S-26: audit drop/reprovision contract view dùng action first-class `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` (`action varchar(64)`), `detail.error_code` chỉ mã lỗi gốc; tham chiếu ADR-002 0.8. S-25: sửa refs ADR-001 0.8, ADR-002 0.8, SOL 0.8, REV 1.3, HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. Actual PG16.16 `06_designs/db/evidence_0_8/01_s26_audit_action.log`. M-06/M-07 giữ 0.6. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.9 | 2026-12-08 | **Accepted/Approved:** người dùng duyệt nguyên văn rule #24/§2.7 trong phiên chính 2026-12-08; PM cập nhật `AGENTS.md` #24 và `.agents/rules/agent_architect.md` §2.7; thêm §2.4.4 nguồn duyệt/hiệu lực; nội dung kỹ thuật 0.8 giữ nguyên. | Người dùng duyệt qua PM 2026-12-08; PM cập nhật; `check-docs` |
| 1.0 | 2026-12-08 | **Auth amendment theo BUG-326 (phương án 1):** thêm §2.2.4 Internal command-plane auth — `/api/v1/internal/cross-plugin-writes` chỉ nhận `PLUGIN_SERVICE` JWT/mTLS; tenant/plugin từ JWT, không từ header; bỏ nhánh fanout cho plugin → Core; `X-Plugin-Fanout-Token` hiện diện → 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`; `X-Tenant-Id`/`X-Plugin-Key` lệch JWT → 403 `_TENANT_MISMATCH`/`_SOURCE_MISMATCH` + audit DENY (`REQUEST_DENIED`/`FAILED`, `decision=DENY`, `REQUIRES_NEW`); thêm phương án cân nhắc, V-S21-65, hotfix rollout note, câu hỏi mở M-08/fanout debt/audience. Nội dung kỹ thuật 0.9 giữ nguyên. | Người dùng/điều phối viên chốt 2026-12-08 (qua PM); HANDOFF-S21-015 1.0; BUG-326 0.2; `TR-S21-001` 1.2; `sdlc-architect`; Self-reviewed; chưa QA |
| 1.1 | 2026-12-09 | **Alignment sau code review (không đổi quyết định auth):** §2.2.4 sửa thứ tự fanout — có `X-Plugin-Fanout-Token` khác rỗng → 403 bất kể JWT; 401 chỉ khi không có fanout header và thiếu/sai service JWT, dùng mã hiện hữu `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` (bỏ mã 401 mới chưa triển khai); ghi rõ scope/aud chưa enforce; audit DENY wire key `decision`/`reason`/`code`/`trace`, chỉ 403 mới audit, follow-up `CrossPluginWritePayloadKey`; V-S21-65 cập nhật theo code/test 32/32 PASS; status Accepted/Approved giữ nguyên. | Code/test BUG-326 0.3 (`InternalCrossPluginWriteResource`, `CrossPluginWriteService`, `CrossPluginWriteInternalResourceTest`); HANDOFF-S21-015 1.0; nguồn quyết định 2026-12-08/09; `sdlc-architect`; Self-reviewed; QA retest Pending |
| 1.2 | 2026-12-12 | **Hoàn thiện 100% thiết kế (`HANDOFF-S21-028` & `CONF-S21-001` 1.3):** `S-30` (§2.2.1): target plugin `employee`/`catalog` implement legacy `POST /api/v1/internal/entity-write` chỉ khi `entity-write-proxy-retired=false` cho `T21-08` rollback `PROXY` trước retire `410`; `M-12` Phương án B (§2.2.3): `ack-timeout` 1800s > retry/DLQ ~1055s, ops replay kiểm inbox + audit + alert; `OBS-05/06` (§2.2.4): chốt `CrossPluginWritePayloadKey` (`DECISION`/`REASON`/`CODE`/`TRACE`), khóa thứ tự fanout-trước-JWT & mã 401; thêm `V-S21-66/67`. Giữ nguyên rule #24/§2.7 đã Accepted/Approved; phần 1.2 chờ `REV-S21-001` 1.6. | `CONF-S21-001` 1.3 (A1, A3); `HANDOFF-S21-028` 1.0; `REV-S21-001` 1.5; `TR-S21-001` 1.4 (`OBS-05/06`); `DES-ARCH` 0.12; `DES-API` 1.4; Self-reviewed (`Ready for Independent Review`) |
| 1.3 | 2026-12-14 | **Reopen amendment — supersede có nguồn, không xóa lịch sử:** thêm header note đánh dấu §2.2 (Protocol disposition: bỏ gRPC/Proxy giữ Kafka, S-30) và §2.4 (text sửa rule #24/§2.7) bị thay bởi [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; cross-plugin data chỉ gRPC/Kafka ZERO REST, rollback gRPC flag. Giữ nguyên §2.1 migration/destructive gate/backup proof (Q13), §2.3 dual-mode nền tảng, §2.2.3 A1 M-12 Phương án B; rule hiện hành chưa đổi. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending** |
