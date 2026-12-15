# Thiết Kế Kiến Trúc — Runtime Plugin, Pool, Tenant Context và Dual-Mode

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S21-001 / Design (Architecture) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed, Pending PM đối soát + reviewer độc lập re-check; KHÔNG Design ready, KHÔNG Approved** — **0.17 thêm §19.2.2 runtime query path (b)**: data access qua repo typed `@Entity` (JPQL/Criteria/Panache), cấm `createNativeQuery`/SQL-string bảng-cột; live PU PoC V-S21-99 (`pu-<plugin>` + `TenantContextBridge.withTenant` + `SET LOCAL search_path` JTA/restore `finally` + 2×2 interleave); luồng E2E/probe/rollback/load giữ nguyên; 0.16 wiring artifact SPI (Hướng A); 0.15 F-01 X13→Kafka; 0.14 map REST/schema/probe/cache; 0.13 reopen; 0.12 giữ lịch sử / **0.17** / 2026-12-14 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; reviewer kỹ thuật độc lập **Pending re-check `REV-S21-003` 1.2** (1.0/1.1 FAIL giữ lịch sử; F-02…F-08 Fixed); Design ready **Pending** |
| Đầu vào | [SOL-S21-001](../../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-DB-S21-001](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API-S21-001](../api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [HANDOFF-S21-028](../../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0; [REV-S21-001](../../09_review/01_REV-S21-001_independent_design_review.md) 1.5; [TR-S21-001](../../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) 1.4; [HANDOFF-S21-027](../../05_solutions/08_HANDOFF-S21-027_architect_task625_direct_query_decision.md) 1.0; [TASK-625](../../07_items/TASK-625_direct_read_named_query_gap.md) 0.1; [TASK-627](../../07_items/TASK-627_cross_plugin_contract_view_pii_gap.md); [TASK-621](../../07_items/TASK-621_form_plugin_outbox_producer_target_consumer.md) 0.3; [TASK-622](../../07_items/TASK-622_core_cross_plugin_write_companion.md) 0.2; [TASK-623](../../07_items/TASK-623_target_plugin_entity_write_applier.md) 0.2; evidence [S21-021_07_shadow_runtime.log](../../08_testing/evidence/logs/S21-021_07_shadow_runtime.log) |
| Đọc trước / đọc tiếp | [ADR-S21-002](../../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) / [DES-DB-S21-001](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) · [DES-API-S21-001](../api/01_DES-API-S21-001_plugin_connection_contract.md) · [DES-UI-S21-001](../ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) |

> [!IMPORTANT]
> **Draft (Proposed), chưa phải Design ready.** Q13/Q14 đã chốt tại CONF 1.1 (CONF 1.2 bổ sung residual atomicity TASK-621 ngày 2026-12-09): plugin tự backup/restore/health, Core aggregate/control plane + backup proof gate; Q14 là chuẩn bước 08, chưa phải bằng chứng hiện tại. Bản 0.6 sửa **M-06** theo evidence runtime `evidence_rev_1_2`: restore/drill dùng `--role=<schema>_owner`; production drop/reprovision contract view + re-grant ACL sau `--no-privileges`; preflight owner/membership/PUBLIC. M-07 giữ 0.5 (attestation/token do verifier HEAD/checksum/key), không thiết kế lại. Bản 0.8 đóng **S-26**: audit `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` dùng action first-class (`varchar(64)`), không map sang action khác; `detail.error_code` chỉ là mã lỗi gốc. Các tên class/config/API dưới đây là **đề xuất thiết kế**; Developer chỉ code sau khi PM chốt Design ready và cấp item. Không dùng tài liệu để tuyên bố QA Pass.
>
> **Bản 0.9 (2026-12-09, TASK-621):** bổ sung §16 chốt **Core command plane** cho form mapping (không chọn form-owned outbox), target applier in-process/HTTP, status API cho producer, idempotency/retry/DLQ/timeout và feature flag rollback. Không đổi Q1–Q14, không đổi runtime direct/backup/restore. **Strict atomicity giữa form response và Core outbox không đạt trong Sprint 21**; residual `response-first + enqueue idempotent + status/read-repair` **đã được người dùng duyệt ngày 2026-12-09 tại CONF-S21-001 1.2** — xem §16.10 mục 1.
>
> **Bản 0.10 (2026-12-09, remediation REV-S21-001 1.4 theo HANDOFF-S21-023):** **M-10** chốt path `internal-entity-write` là dispatch-only (gateway công khai và in-process gate từ chối), Core mint dispatch token `aud=plugin-dispatch`/`dispatch_scope=CROSS_PLUGIN_WRITE`/tenant/target, target bắt buộc validate; **M-11** chốt allowlist producer→target/entity/field khai báo trong manifest target `cross_plugin_writes`, Core chặn trước enqueue và target re-validate; **M-13** thống nhất duplicate settlement cùng loại → 200 `_DUPLICATE`, khác loại → 409 `_ALREADY_SETTLED`; **M-14** đồng bộ residual atomicity đã duyệt, không gộp M-12; **S-27…S-32** chốt migration numbering, retry/backoff config, status mapping, rollback E2E, checkpoint semantics, PII at-rest. **M-12 late-success vẫn là blocker mới chưa được duyệt** — §16.11 ghi rõ cần người dùng quyết định, Architect không tự duyệt và không tuyên bố AC-S21-13 đóng.
>
> **Bản 0.11 (2026-12-09, TASK-625 theo HANDOFF-S21-027):** thêm §17 chốt **hướng B** cho DIRECT read — migrate read call-site sang SQL/ORM qua **facade dual-mode (`queryId`+SQL)** + `PluginDbClient`/`PluginDbSession`; **không** implement `PluginQueryRegistry` production. §17 ghi inventory 164 read + 12 cross read + 169 write (static), tranche T1–T3, bổ sung `queryPage`, normalization parity với `PluginDataExecutor.plain`, `queryMapsPrimary` cho `RETURNING` (item write sau), tenant/pool/row limit, contract view dependency (§7.7 DES-DB), rollback `GATEWAY`, V-ARCH-47…53, residual. Không đổi M-10…M-14/§16; không hạ AC-S21-13.
>
> **Bản 0.12 (2026-12-12, HANDOFF-S21-028 & CONF-S21-001 1.3):** hoàn thiện thiết kế 100% phạm vi Sprint 21: (1) **M-12 Phương án B (§16.11):** chốt `ack-timeout` 1800s > retry/DLQ ~1055s, không auto `FAILED -> OK`, không `LATE_APPLIED`, ops replay kiểm `plg_<plugin>_cross_plugin_inbox` + audit + alert, narrow residual `R-S21-19`; (2) **S-33 (§13.3):** chốt `dispatch-token-ttl-seconds` `min 30 / max 60` + fail-closed startup; (3) **S-35 (§16.4.1):** khóa thứ tự `PluginInProcessGateFilter` chạy `PluginInternalCommandPaths.isForbidden()` trước nhánh `asset=true`, và từ chối JWT mang `aud=plugin-dispatch`/`dispatch_scope` trên mọi path khác; (4) **S-30 (§16.7/§16.9/§16.10):** target plugin `employee`/`catalog` cài endpoint legacy `POST /api/v1/internal/entity-write` chỉ khi `entity-write-proxy-retired=false` để chạy rollback `T21-08` trước P4; (5) **Hạ tầng/runtime 100%:** PgBouncer `session` + `auth_query` (cổng `6432`), MinIO/S3 (`openerp-minio`) artifact verifier + client, `VaultSecretStore` KV v2 (`openerp.plugin.db.secret.provider=VAULT`), `postgres-replica` (`5433`) + `DEDICATED`, Prometheus metrics/alert rules (`AC-S21-09`), plugin `PluginDbBackupClient` (TOC filter `api_*_v`) / `PluginDbRestoreClient` / `PluginDbHealthReporter` scheduler, `PLATFORM_ACCESS` + Core-read log sink và 3-container E2E `T21-11`. Đồng bộ `SOL` 1.0, `ADR-001` 0.9, `ADR-003` 1.2, `DES-DB` 0.12, `DES-API` 1.4. Chờ `REV-S21-001` 1.6 xác nhận.

> **Bản 0.13 (2026-12-14, reopen amendment):** phầnRuntime/data plane ở 0.12 mô tả Q6/Q7 cũ (SQL/string + bỏ gRPC giữ Kafka) **không còn đại diện cho scope mới**. Quyết định trung tâm tại [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; design cập nhật tại mục 19. Các mục 5–18 giữ làm nền tảng hạ tầng/backup/A1, đọc lại với ánh xạ: mọi "REST proxy/internal entity-write" bị thay bằng gRPC/Kafka; mọi "SQL/string facade" bị thay bằng Entity/Repository. **Chưa có phép thử tải/scale; không tuyên bố auto scale đã chứng minh.** Không code trước design re-approval.

## 1. Mục đích và phạm vi

Tài liệu chốt luồng runtime cho plugin tự kết nối PostgreSQL:

1. Control plane cấp credential/connection descriptor.
2. Data plane plugin mở pool, chạy SQL/ORM trong schema của mình.
3. Tenant context propagation cho `SAAS` container và `SINGLE_COMPANY` in-process.
4. Read/write split, read-after-write.
5. Failure isolation, health, circuit breaker.
6. Dual-mode `GATEWAY`/`DIRECT`/`SHADOW_READ`, rollback.
7. Observability/audit.

Ngoài phạm vi: schema DDL chi tiết (DES-DB), API payload chi tiết (DES-API), UI (DES-UI N/A), migration tooling chi tiết (ADR-003 + DES-DB).

## 2. Giả định và ràng buộc

| Mã | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| A-S21-01 | PostgreSQL là CSDL duy nhất trong Sprint 21; MongoDB/Redis ngoài phạm vi. | Confirmed tại CONF |
| A-S21-02 | Một runtime/plugin/version phục vụ nhiều tenant; không tạo runtime per tenant. | Q12 Confirmed |
| A-S21-03 | Credential per `(tenant, plugin)`; không dùng chung role. | Q3 Confirmed |
| A-S21-04 | Q13: plugin tự backup/restore/health; Core cấp hạ tầng + backup proof gate/audit; role được cấp, không superuser. | Confirmed CONF 1.1; input hiện hành CONF 1.2 |
| A-S21-05 | Q14: QA E2E PostgreSQL/Redis thật + cross-tenant/plugin + DDL denial + credential leak + một `TR-S21-001` canonical. | Confirmed CONF 1.1; input hiện hành CONF 1.2; bước 08 |
| A-S21-06 | Sprint 20 QA FAIL; hành vi in-process cũ giữ nguyên khi cờ direct tắt. | Dependency |

## 3. Kiến trúc thành phần

```mermaid
flowchart TB
    subgraph CORE["Core (backend)"]
        GW["PluginRuntimeGatewayService<br/>HTTP request routing"]
        CTL["PluginDbConnectionService<br/>issue/rotate/revoke"]
        CTLROLE["openerp_control<br/>role DDL via SET LOCAL ROLE"]
        POL["PluginDbPolicyService<br/>quota/policy"]
        SEC["SecretStore SPI<br/>Vault / Encrypted DB"]
        AUD["PluginDbAuditService"]
        ROT["PluginDbCredentialRotationJob"]
        HEALTH["PluginDbHealthService<br/>aggregate/staleness/alert"]
        BACKUP["PluginDbBackupControlService<br/>runs/proof/verify/retention"]
        RESTORE["PluginDbRestoreService<br/>role/key/drill"]
        VIEW["Core-read / contract view provisioning"]
    end
    subgraph PLUGIN["Plugin runtime (SAAS container hoặc in-process)"]
        CTX["TenantContext<br/>(request-scoped)"]
        ACCESS["PluginDataAccess facade"]
        DIRECT["DirectPluginDataAccess"]
        GATEWAY["GatewayPluginDataAccess"]
        POOL["PluginDbConnectionManager<br/>pool per tenant"]
        DB["PluginDbClient<br/>SQL/ORM"]
        CB["Circuit breaker / health"]
        BKP["PluginDbBackupClient<br/>pg_dump/encrypt/upload/proof"]
        RST["PluginDbRestoreClient<br/>pg_restore/verify"]
        HREP["PluginDbHealthReporter<br/>push/staleness"]
    end
    subgraph PG["PostgreSQL"]
        OWN["schema tenant_id8_plugin"]
        COREREAD["core_read.* view"]
        CONTRACT["api_*_v contract view"]
        CTRL["core_meta.* control"]
    end
    UI["UI"] --> GW --> CTX
    CTX --> ACCESS
    ACCESS --> DIRECT
    ACCESS --> GATEWAY
    DIRECT --> POOL --> DB
    DB --> OWN
    DB --> COREREAD
    DB --> CONTRACT
    DIRECT -->|"issue credential"| CTL
    CTL --> CTLROLE
    CTL --> POL
    CTL --> SEC
    CTL --> AUD
    ROT --> CTL
    CTL --> CTRL
    HEALTH --> CTRL
    BACKUP --> CTRL
    RESTORE --> CTRL
    VIEW --> COREREAD
    VIEW --> CONTRACT
    BKP -->|"backup run/proof"| BACKUP
    RST -->|"restore run/status"| RESTORE
    HREP -->|"health report"| HEALTH
```

### 3.1. Thành phần Core (đề xuất)

| Thành phần | Trách nhiệm | Interface |
| :--- | :--- | :--- |
| `PluginDbConnectionService` | Xác thực plugin identity; kiểm ledger/policy; cấp/rotate/revoke descriptor | REST internal + CDI port in-process |
| `PluginDbRoleControlService` | Thực thi `CREATE/ALTER/DROP ROLE` và `pg_terminate_backend` qua `SET LOCAL ROLE openerp_control` trong transaction ngắn; tạo role động `NOLOGIN` + binding `PENDING`; chỉ set GUC **user-settable** (`search_path`, timeout, `application_name`); audit `CONTROL_ROLE_USED`; `RESET ROLE` trước commit; **không** set SUSET (M-02) | CDI nội bộ, không expose |
| `PluginDbDbaSettingsJob` (DBA/ops-owned) | Chạy ngoài Core app bằng credential superuser; poll role `PENDING`, áp `log_statement`/`log_parameter_max_length`/`log_min_duration_statement` theo allowlist role name; set `settings_status='APPLIED'` + audit `LOG_SETTINGS_APPLIED`; dừng → fail-closed | Script/job vận hành, không expose API |
| `PluginDbProvisioner` | Connection identity `openerp_provisioner` cho migration/provisioning; `SET LOCAL ROLE openerp_migrator` → `<schema>_owner`/`openerp_meta`; audit `MIGRATION_ROLE_USED`/`META_ROLE_USED`; preflight `PLUGIN_DB_PROVISIONER_NOT_READY` (M-05) | JDBC nội bộ, không expose |
| `PluginDbPolicyService` | Đọc policy/quota; giới hạn pool/timeout/row/replica | CDI |
| `SecretStore` / `SecretStoreRouter` | SPI `put/get/delete/rotate` định tuyến qua `openerp.plugin.db.secret.provider` (`VAULT` hoặc `ENCRYPTED_DATABASE`, mặc định `ENCRYPTED_DATABASE`). `VaultSecretStore` gọi Vault HTTP KV v2 `/v1/{mount}/data/{path}` & `/metadata/{path}` (ánh xạ `secretRef.replace(':', '/')`), fail-closed `503 PLUGIN_DB_SECRET_UNAVAILABLE` khi Vault down/thiếu token | SPI `put/get/delete/rotate` |
| `PluginDbCredentialRotationJob` | Quét credential sắp hết hạn; tạo generation; dọn role cũ | Scheduled job |
| `PluginDbCredentialRevocationService` | Thu hồi khi disable/uninstall/leak | CDI/event |
| `PluginDbAuditService` | Ghi audit không secret | CDI |
| `PluginDbHealthService` | Nhận report, aggregate/staleness/alert; không tự query dữ liệu plugin; health control plane | REST + CDI |
| `PluginDbBackupControlService` | Mở/đóng backup run, cấp storage/key/fingerprint/deadline, verify proof, retention lifecycle | REST internal + CDI |
| `PluginDbRestoreService` | Kiểm backup nguồn, chặn writer, cấp restore role/key, drill DB, verify/reissue | REST internal + CDI |
| `PluginDbBackupVerificationJob` / `PluginDbBackupArtifactVerifier` | HEAD artifact/manifest tại prefix `<tenant_id>/<plugin_key>/<backup_id>/` (`backup.dump` + `manifest.json`) qua `FILE` hoặc `S3/MinIO` (`openerp-minio` profile `storage`/`full`, HTTP S3 SDK + `ETag`/`version_id` + streaming SHA-256/`STORAGE_DIGEST`, fail-closed nếu chỉ đọc metadata hoặc cấu hình thiếu), kiểm `key_id` `ACTIVE`, scope/fingerprint/retention; set `VERIFIED`/`FAILED` + `storage_etag`/`checked_at` | Scheduled job + SPI `PluginDbBackupArtifactVerifier` |
| `PluginDbBackupProofService` (M-07) | Sinh token 256-bit, kiểm lại backup/storage/key/fingerprint, gọi `op_issue_backup_proof_attestation` qua `SET LOCAL ROLE openerp_verifier`; trả token nội bộ (không REST/không log); audit `BACKUP_PROOF_ATTESTED`/`VERIFIER_ROLE_USED` | CDI nội bộ; không expose plugin |
| `PluginDbCoreReadViewService` | Tạo/verify `core_read` view và grant | Migration/provisioning |
| `PluginDbContractViewService` | Tạo/verify contract view theo manifest | Migration/provisioning |
| `CrossPluginWriteService` / `CrossPluginWriteConsumerService` | Enqueue/settle `form.entity.write.*` trong `event_outbox`; dispatch target in-process hoặc HTTP; retry/DLQ; audit (TASK-610/621) | REST internal + CDI + scheduled job |
| `CrossPluginWriteStatusResource` (đề xuất) | Trả trạng thái settlement theo `idempotency_key` cho producer; tenant/plugin từ service JWT | REST internal |
| `CrossPluginWriteAckTimeoutJob` (đề xuất) | Quét request chưa settlement quá TTL, ghi failed settlement + audit/DLQ (TASK-621) | Scheduled job |

### 3.2. Thành phần SDK/plugin (đề xuất)

| Thành phần | Trách nhiệm |
| :--- | :--- |
| `PluginDataAccess` | Facade chọn `GATEWAY`/`DIRECT`/`SHADOW_READ` theo context. |
| `GatewayPluginDataAccess` | Bọc `PluginDataClient` cũ (legacy). |
| `DirectPluginDataAccess` | Gọi `PluginDbClient` trực tiếp. |
| `PluginDbConnectionManager` | Pool per `(tenant, plugin, credential)`; issue/reissue; evict. |
| `PluginDbDataSourceFactory` | Tạo `AgroalDataSource`/JDBC pool với descriptor. |
| `PluginDbClient` | API query/update/transaction; parameterized; row limit; read/write routing. |
| `PluginDbSession` | Connection + transaction + settings; validate `session_user`/tenant. |
| `PluginDbHealth` | Health/circuit state per tenant/plugin. |
| `PluginDbHealthReporter` | `@Scheduled` job trong plugin runtime push `PUT /api/v1/internal/plugin-db/{pluginKey}/health` định kỳ (`health.report-interval-seconds=60`) và ngay khi circuit state/migration/backup/restore đổi; dùng `PLUGIN_SERVICE` JWT + `ApplicationName` | Scheduler + REST client |
| `PluginDbBackupClient` | Chạy `pg_dump --format=custom --schema=<schema> --no-owner --no-privileges` (kèm `--exclude-table='api_*_v'` / TOC filter loại contract view) bằng `pbk_*`, mã hóa client-side `AGE_X25519`/`AES_256_GCM`, tính SHA-256, upload `backup.dump` + `manifest.json` qua storage adapter (`FILE` hoặc `S3/MinIO` presigned/scoped credential), báo `POST /backup-runs/{id}/complete` | Backup job / internal trigger |
| `PluginDbRestoreClient` | Nhận `prs_*`/decryption key từ `POST /restore-runs`, tải + verify SHA-256 + decrypt artifact, chạy `pg_restore --role=<schema>_owner --schema` (DRILL không `--clean`; RESTORE `--clean --if-exists`), kiểm tra schema fingerprint/row count, báo `POST /restore-runs/{id}/complete` | Restore job / internal trigger |
| `CrossPluginWriteCommandClient` (đề xuất) | Gọi command plane `POST /internal/cross-plugin-writes` và `POST /internal/cross-plugin-writes/status` bằng `TenantContext.serviceToken()`; timeout/idempotency; không dùng fanout token hay token tĩnh. |
| `CrossPluginWriteTargetApplier` (đề xuất, target plugin) | Nhận dispatch từ Core (in-process SPI hoặc HTTP `/internal-entity-write`), validate entity thuộc plugin, dedupe theo `event_id`, ghi schema của mình trong một transaction. |
| `TenantContext` | Tenant/user/permission/mode từ request đã xác thực; request-scoped, không static. |

## 4. Runtime mode

### 4.1. `SAAS` container

- Một container/plugin/version phục vụ nhiều tenant.
- Core gateway forward request kèm `X-Tenant-Id`, `X-User-Id`, permission, `X-Plugin-Data-Mode`, service token.
- Plugin SDK đọc `TenantContext`; `PluginDbConnectionManager` chọn pool theo tenant.
- Nếu chưa có pool/credential: gọi Core internal endpoint qua `openerp.plugin.db.control-url`, dùng service token ngắn hạn.
- Plugin mở JDBC trực tiếp tới PostgreSQL; không qua Core data gateway.

### 4.2. `SINGLE_COMPANY` in-process

- Plugin nằm cùng JVM với Core; `InProcessRequestContext` cung cấp tenant/user/permission/mode.
- `PluginDbConnectionService` gọi qua CDI port, không HTTP; cùng logic xác thực/ledger/policy.
- Plugin vẫn mở pool JDBC riêng; không dùng `EntityManager`/datasource Core.
- Khi cờ direct tắt: giữ nguyên `PluginDataClient` in-process + `SET LOCAL ROLE <schema>_app` như Sprint 20 D-04; không thay đổi hành vi/test.
- Khi cờ direct bật: dùng login role `pdb_*`; `<schema>_app` vẫn `NOLOGIN` cho legacy.

### 4.3. Tenant `DEDICATED` (DB riêng)

- `PluginDbConnectionService` đọc `tenant_database_registry`; nếu `DEDICATED`/`ACTIVE`, descriptor trỏ `host`/`port`/`database` của DB riêng (kèm `replica` riêng nếu `replica_host`/`replica_port` đã đăng ký và `policy.read_replica_enabled=true`, nếu không có replica riêng thì `descriptor.replica = null`, mọi read đi primary DB riêng).
- Role/mapping/view tạo trong DB riêng thông qua `openerp_provisioner` kết nối tới DB riêng; schema `tenant_<id8>_<plugin>` giữ nguyên.
- Không cross-DB join; contract view/Core-read view phải tồn tại trong DB riêng (hoặc đồng bộ qua replication có audit).
- Registry lỗi/`PROVISIONING`/`DISABLED` → fail-closed (`PLUGIN_DB_DEDICATED_UNAVAILABLE`); không fallback sang shared DB.

## 5. Luồng cấp credential

```mermaid
sequenceDiagram
    participant R as Request (UI)
    participant G as Core gateway
    participant P as Plugin runtime
    participant C as PluginDbConnectionService
    participant S as SecretStore
    participant D as PostgreSQL
    R->>G: HTTP request + tenant token
    G->>P: forward request + tenant context + mode
    P->>P: TenantContext request-scoped
    P->>C: issue(identity, tenant, plugin, purpose)
    C->>C: verify token type/aud/plugin_key/tenant
    C->>C: check tenant_plugins ACTIVE + policy/quota
    C->>D: SET LOCAL ROLE openerp_control; CREATE ROLE generation NOLOGIN; GRANT memberships; VALID UNTIL; user-settable GUC; binding PENDING; RESET ROLE
    C->>C: chờ settings_status=APPLIED (DBA job set SUSET)
    C->>D: ALTER ROLE generation LOGIN (chỉ sau APPLIED)
    C->>S: store secret
    C-->>P: descriptor (no-store)
    P->>D: open pool; validate session_user/op_plugin_tenant
    P->>D: execute SQL/ORM
    P-->>R: response
```

### 5.1. Điều kiện cấp

1. Token/service identity hợp lệ; `plugin_key` khớp path/body; `tenant_id` từ token.
2. `tenant_plugins(tenant, plugin).status = ACTIVE`; version khớp manifest.
3. Policy/quota cho phép; không vượt `CONNECTION LIMIT`.
4. DB endpoint resolve được (shared/dedicated); secret store sẵn sàng.
5. **M-02:** role generation mới chỉ được `LOGIN`/cấp secret khi `plugin_db_role_binding.settings_status='APPLIED'` (DBA đã áp GUC SUSET); nếu `PENDING_DBA` → `PLUGIN_DB_LOG_SETTINGS_PENDING`, không descriptor; quá `settings_deadline` → drop role + audit.
6. Nếu đã có credential `ACTIVE` còn hạn, có thể trả lại descriptor hiện hành (không tạo generation mới) để tránh role rác; nếu sắp hết hạn, rotate.

### 5.2. DBA/SUSET bootstrap và fail-closed (M-02/M-05)

| Hạng mục | Thiết kế |
| :--- | :--- |
| Ai set GUC SUSET | DBA/superuser: bootstrap cho `openerp_provisioner` và DBA settings job cho `pdb_*` (binding `settings_status`) / `pbk_*`/`prs_*` (`role_settings_status` trên backup/restore run). Core app/`openerp_control` **không** set. |
| Thứ tự | Control tạo role `NOLOGIN` + trạng thái `PENDING_DBA` (binding cho `pdb_*`; run row cho `pbk_*`/`prs_*`) → DBA job áp `ALTER ROLE ... SET log_statement='all'`/`log_parameter_max_length=0`/`log_min_duration_statement=-1` → `APPLIED` → control `ALTER ROLE ... LOGIN` + secret + binding/credential `ACTIVE` (hoặc run `RUNNING`) → descriptor. |
| Deadline | `settings_deadline` (đề xuất 120s); quá hạn → drop role, audit `LOG_SETTINGS_PENDING`, lỗi `PLUGIN_DB_LOG_SETTINGS_PENDING`; không trả descriptor. |
| Provisioning identity | Connection `openerp_provisioner` (member `openerp_migrator` `INHERIT FALSE, SET TRUE`); `openerp_migrator`/`openerp_control`/`openerp_meta` giữ `NOLOGIN`. Thiếu/sai → `PLUGIN_DB_PROVISIONER_NOT_READY`; không migration/DDL. |
| Không chọn | `GRANT SET ON PARAMETER log_statement TO openerp_control` — control-plane có thể tắt audit; giữ cấu hình audit ngoài control plane. |

### 5.3. Điều kiện từ chối

| Điều kiện | Mã lỗi | HTTP |
| :--- | :--- | :--- |
| Token sai/thiếu | `PLUGIN_DB_SERVICE_TOKEN_INVALID` | 401 |
| Plugin key lệch | `PLUGIN_DB_PLUGIN_KEY_MISMATCH` | 403 |
| Ledger không ACTIVE | `PLUGIN_DB_PLUGIN_NOT_ACTIVE` | 403 |
| Quota vượt | `PLUGIN_DB_QUOTA_EXCEEDED` | 429 |
| Secret store lỗi | `PLUGIN_DB_SECRET_UNAVAILABLE` | 503 |
| DB không kết nối | `PLUGIN_DB_CONNECTION_UNAVAILABLE` | 503 |
| DBA settings chưa áp | `PLUGIN_DB_LOG_SETTINGS_PENDING` | 503 |
| Provisioner thiếu/sai | `PLUGIN_DB_PROVISIONER_NOT_READY` | 503 |
| Contract version lệch | `PLUGIN_DB_CONTRACT_UNSUPPORTED` | 400 |

## 6. Luồng data plane

### 6.1. Mở pool

1. `PluginDbConnectionManager` nhận `TenantContext`; nếu mode `GATEWAY` → dùng `GatewayPluginDataAccess`, không mở pool.
2. Nếu `DIRECT`/`SHADOW_READ`: lấy descriptor từ cache nội bộ (key tenant/plugin/credential); nếu thiếu/hết hạn → issue.
3. `PluginDbDataSourceFactory` tạo `AgroalDataSource`:
   - JDBC URL từ `primary`/`replica`; TLS theo `sslmode`.
   - Username/password từ descriptor.
   - `maxSize = limits.max_pool_size`; `minSize=0`; `idleTimeout`; `maxLifetime` < TTL.
   - `applicationName` theo descriptor.
4. Chỉ mở pool khi `plugin_db_role_binding.status='ACTIVE'` và `settings_status='APPLIED'`; nếu `PENDING` → `PLUGIN_DB_LOG_SETTINGS_PENDING`, không kết nối (fail-closed).
5. Mở connection; chạy validation:
   ```sql
   SELECT current_user, session_user, public.op_plugin_tenant()
   ```
   Kỳ vọng `current_user = session_user = role`, `op_plugin_tenant() = tenant_id`; nếu lệch → đóng pool, lỗi `PLUGIN_DB_IDENTITY_MISMATCH`.
6. Set session (GUC user-settable; role default đã đúng từ `ALTER ROLE`):
   ```sql
   SET search_path = <schema>, pg_catalog;
   SET statement_timeout = <ms>;
   SET lock_timeout = <ms>;
   SET idle_in_transaction_session_timeout = <ms>;
   ```
7. Không set `app.current_tenant_id` cho direct path; không dựa GUC. Không set `log_statement`/`log_parameter_max_length`/`log_min_duration_statement` (SUSET; DBA set) — M-01/M-02.
8. **PgBouncer (S-03 / S-11 — chốt cấu hình 100%):** mặc định trỏ PostgreSQL trực tiếp (`5432` primary, `5433` replica). Khi bật kết nối qua PgBouncer (`6432`, `docker/pgbouncer/pgbouncer.ini`), **bắt buộc** dùng `pool_mode = session` kết hợp `auth_type = scram-sha-256`, `auth_user = pgbouncer_auth`, `auth_query = SELECT usename, passwd FROM pg_catalog.op_pgbouncer_lookup($1)` (hàm `SECURITY DEFINER` trong schema riêng chỉ `EXECUTE` cho `pgbouncer_auth`, **cấm** expose cho role plugin/app và bỏ `userlist.txt` tĩnh). `session` pooling bảo toàn `session_user = pdb_*`, `public.op_plugin_tenant()`, role default GUCs (`search_path`, timeouts, `log_statement`) và `CONNECTION LIMIT`. Bắt buộc kiểm tra T21 cross-tenant reuse qua cổng `6432` trong `TR-S21-001`.

### 6.2. Query/write

- `PluginDbClient.query(sql, params, rowMapper)`:
  - Chỉ parameterized; identifier qua allowlist; không nối chuỗi.
  - `setMaxRows(limits.max_rows + 1)`; vượt → `PLUGIN_DB_ROW_LIMIT_EXCEEDED`.
  - Read routing: primary nếu `primary_until` còn hiệu lực; ngược lại replica nếu có.
- `PluginDbClient.update/insert/delete`:
  - Luôn primary; transaction do plugin quản hoặc `PluginDbClient.transaction`.
  - Sau commit: set `primary_until = now + read_after_write_window_ms` cho tenant/plugin.
- Transaction:
  - `PluginDbSession.transaction(work)` mở transaction trên một connection; commit/rollback; trả connection về pool.
  - Không giữ transaction qua request nếu không cần; timeout.
- ORM:
  - Plugin có thể dùng `PluginDbDataSourceProvider.currentTenantDataSource()` để cấu hình Hibernate/ORM per tenant; SDK không ép ORM.
  - Hibernate multitenancy (nếu dùng) phải resolve tenant từ `TenantContext`, không từ GUC; `TenantConnectionResolver` trả datasource per tenant.
  - Không dùng `EntityManager` Core; không join transaction Core.

### 6.3. Đóng/evict

- Hết hạn credential → đóng pool, xóa descriptor cache.
- Rotation → tạo pool mới; pool cũ đóng sau grace.
- Revoke → đóng ngay; connection đang chạy bị `pg_terminate_backend` từ Core.
- Tenant disable → đóng pool; không giữ connection.

### 6.4. Backup/restore flow (Q13)

```mermaid
sequenceDiagram
    participant P as Plugin runtime
    participant C as Core backup/restore control
    participant S as Storage
    participant D as PostgreSQL
    P->>C: POST backup-runs
    C->>D: compute schema_fingerprint (op_schema_fingerprint)
    C-->>P: backup_id, location, key_id/public key, deadline, retention
    P->>D: pg_dump as pbk_* (SELECT-only)
    P->>S: upload encrypted artifact + manifest
    P->>C: POST backup-runs/{id}/complete (checksum/size/taken_at)
    C->>S: HEAD artifact/manifest; size; checksum/digest; key ACTIVE; scope/retention
    C-->>P: VERIFIED / FAILED
    Note over C: M-07: trước DROP/ALTER, PluginDbBackupProofService kiểm lại storage/key/fingerprint
    C->>D: SET LOCAL ROLE openerp_verifier; op_issue_backup_proof_attestation(token_hash, TTL)
    C-->>C: proof token (bộ nhớ, không log)
    C->>D: op_assert_backup_proof(..., token) trong transaction DDL; consume token
    P->>C: POST restore-runs (backup_id, mode=RESTORE|DRILL)
    C->>D: M-06 preflight DB/schema/owner/SET membership/object owner/PUBLIC revoke; reject writers; revoke/terminate direct credential
    C-->>P: prs_* descriptor + decryption key + location + deadline
    P->>S: download encrypted artifact; verify checksum; decrypt
    C->>D: RESTORE only: SET ROLE openerp_meta; DROP VIEW api_*_v (owner Core)
    P->>D: pg_restore --role=<schema>_owner --schema=... (DRILL: no --clean; RESTORE: --clean --if-exists)
    P->>C: POST restore-runs/{id}/complete (status/fingerprint)
    C->>D: post-restore re-grant ACL; reprovision api_*_v + grant; PluginSchemaVerifier/Entity Registry; reissue credential
    C-->>P: VERIFIED / RESTORE_FAILED
```

- Backup/restore là **data plane của plugin** nhưng đi qua control plane Core để cấp storage/key/role/proof; plugin không tự ghi metadata.
- Core không chạy `pg_dump`/`pg_restore` thay plugin trong Q13; `PluginSnapshotService` cũ (Core credential) chỉ còn legacy/upgrade nội bộ, không dùng cho proof gate.
- Plugin runtime phải có `pg_dump`/`pg_restore`/encrypt binary đúng major PostgreSQL 16.x; ghi tool version; thiếu/lệch version → fail-closed, không fallback Core credential (S-21).
- Backup loại `api_*_v` (contract view owner `openerp_meta`); sau restore Core reprovision contract view/grant để tránh plugin DDL trên object của Core.
- **M-06:** drill DB/schema/owner pre-provisioned (DBA/ops/Core owner); schema drill rỗng; `prs_*` chỉ DDL trong schema target, không tạo DB/schema; `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC`. Drill `pg_restore --role=<schema>_owner --schema` không `--clean`; production `--role=<schema>_owner --schema --clean --if-exists` (không drop schema; object owner `<schema>_owner`). Thiếu target/membership `SET`/owner → fail-closed, không cấp role/key.
- **M-06 contract view:** production restore yêu cầu Core drop `api_*_v` trước `--clean` (nếu không `cannot drop table ... because other objects depend on it`); sau restore owner schema cấp tạm `CREATE` cho `openerp_meta`, reprovision view `security_barrier=true`, thu hồi `CREATE`, grant consumer; audit.
- **M-06 post-restore grant:** `--no-privileges` bỏ ACL; Core re-grant `openerp_meta` source SELECT, `<schema>_app` DML/sequence, consumer contract SELECT; verify bằng role thật trước `VERIFIED`; thiếu → `RESTORE_FAILED`/`DEGRADED`.
- **M-07:** proof gate yêu cầu attestation/token ngắn hạn (mặc định 300s, một lần) do verifier HEAD/checksum/key; metadata backup đơn thuần/metadata giả không qua gate.
- Restore production chặn writer; drill dùng database riêng/pre-provisioned, không ảnh hưởng production; production fingerprint before=after.
- Lỗi backup/restore **không** làm Core hoặc plugin khác down; plugin ở `DEGRADED`/`RESTORING`.

## 7. Tenant context propagation

| Runtime | Nguồn tenant | Không được dùng |
| :--- | :--- | :--- |
| `SAAS` container | Core gateway header `X-Tenant-Id` từ token đã xác thực; service token; `X-Plugin-Data-Mode` | Body/query/header client tự gửi; không tin `X-Tenant-Id` nếu không có token. |
| `SINGLE_COMPANY` in-process | `InProcessRequestContext` từ Core filter | Header client; static; `TenantContext` toàn cục. |
| Background job | `TenantJpaContext.withTenant`/job context; plugin job phải có tenant rõ | Không chạy job không tenant cho dữ liệu tenant. |
| Admin/platform | Platform context riêng; không dùng cho plugin tenant | Không dùng platform token cho plugin data. |

**Quy tắc:**

- `TenantContext` request-scoped; không static/global.
- Mọi cache/pool key có `tenant_id` + `plugin_key`.
- Không lưu credential trong static map; `PluginDbConnectionManager` là bean application-scoped nhưng map key đầy đủ và có eviction.
- In-process: không để plugin đọc `TenantContext` của request khác; request-scoped injection.

## 8. Read/write split và read-after-write

| Tình huống | Hành vi |
| :--- | :--- |
| Write | Luôn primary. |
| Read sau write trong cửa sổ | Primary; `primary_until = now + read_after_write_window_ms`. |
| Read ngoài cửa sổ, replica có | Replica; nếu replica lỗi → fallback primary (metric). |
| Replica lỗi, policy `strict_replica` | Trả `PLUGIN_DB_REPLICA_UNAVAILABLE`; không âm thầm đọc primary. |
| Replica lag | Đo/metric; không đặt ngưỡng khi chưa đo; QA ghi TR. |
| Dedicated DB | Replica riêng nếu có; descriptor trỏ đúng DB. |

- Descriptor `replica` nullable; khi `policy.read_replica_enabled=true` và `openerp.plugin.db.replica.host` (cổng mặc định `5433` trỏ `postgres-replica` trong `docker-compose.yml` profile `replica`/`full`) được cấu hình, Core trả `descriptor.replica`; nếu không cấu hình, mọi read đi primary (`5432`).
- `primary_until` lưu trong `PluginDbConnectionManager` theo `(tenant, plugin)`; không toàn cục.
- Write failure không làm mất ghi; read replica failure không ảnh hưởng write. Khi replica down và `strict_replica=false` → fallback primary và tăng `plugin_db_replica_fallback_total`; khi `strict_replica=true` → trả `503 PLUGIN_DB_REPLICA_UNAVAILABLE` (fail-closed, không âm thầm đọc primary).

## 9. Failure isolation, health, circuit breaker

| Tình huống | Hành vi | Core |
| :--- | :--- | :--- |
| Plugin DB down | Plugin endpoint trả 503 `PLUGIN_DB_UNAVAILABLE`; health DOWN; circuit open | Core UP; gateway trả 503 cho plugin; `tenant_plugins.last_error_code` |
| Plugin query treo | `statement_timeout`/`lock_timeout`; circuit; Core terminate nếu vượt | Core UP |
| Plugin pool cạn | `CONNECTION LIMIT`/pool max; request chờ/timeout; metric | Plugin khác/Core không ảnh hưởng |
| Replica down | Fallback primary hoặc lỗi đọc; write primary | Core UP |
| Secret store down | Issue 503; plugin dùng credential còn hạn nếu có; hết hạn thì lỗi | Core control health DOWN; plugin health DEGRADED |
| DBA settings job down | Role động `PENDING`/`NOLOGIN`; rotate/issue fail-closed `PLUGIN_DB_LOG_SETTINGS_PENDING`; alert | Core UP; credential cũ còn hạn dùng tiếp; hết hạn plugin lỗi có kiểm soát |
| Dedicated DB down | Plugin tenant đó lỗi; tenant khác không ảnh hưởng | Core UP |
| Plugin crash | Circuit open; health DOWN; restart theo runtime | Core UP |

- Circuit breaker per `(tenant, plugin)`: ngưỡng lỗi liên tiếp, open duration, half-open; cấu hình.
- Bulkhead: pool per tenant; connection limit; không dùng pool Core.
- Không block event loop Core; plugin dùng worker/blocking.

### 9.1. Health do plugin tự chạy, Core aggregate (Q13)

| Hạng mục | Plugin | Core |
| :--- | :--- | :--- |
| Nguồn health | Tự kiểm DB reachable/pool/query/migration/checksum/schema fingerprint/backup age/restore drill; `/q/health` + push report. | Không tự query dữ liệu plugin; nhận report qua `PUT /api/v1/internal/plugin-db/{pluginKey}/health`. |
| Lưu trữ | Không cần DB health riêng; circuit state nội bộ. | `core_meta.plugin_db_health` upsert theo `(tenant, plugin)`; `reported_at`/`stale_after`. |
| Aggregate | — | `PluginDbHealthService`: report tươi → status; stale/thiếu → `UNKNOWN`/`DEGRADED`; alert; platform/tenant API. |
| Readiness | Plugin DB down → plugin health DOWN. | Core readiness không phụ thuộc plugin DB; `/q/health/plugin-db-control` chỉ control plane (secret store/DB control). |
| Backup/restore | Báo `last_backup_status`/age, `last_restore_drill_at/status`. | Alert backup stale/failed, drill overdue/failed; gate dùng proof riêng, không dùng health report. |
| Chống spoof tenant | Report phải có token tenant/plugin đã xác thực; tenant A không ghi tenant B. | Upsert theo tenant từ token; audit `HEALTH_REPORT`; không tin body tenant. |

- `stale_after` mặc định `reported_at + 180s` (3 chu kỳ 60s); cấu hình `openerp.plugin.db.health.report-interval-seconds`/`stale-multiplier`.
- Core **không** coi plugin UP nếu chưa có report mới; health report cũ không được "giữ UP".
- Health report không chứa secret/PII; `last_error_code` là mã chuẩn hóa.

### 9.2. Backup/restore failure isolation

| Tình huống | Plugin | Core/tenant khác |
| :--- | :--- | :--- |
| Backup fail/timeout | Backup `FAILED`; plugin `DEGRADED` (nếu policy yêu cầu); retry theo runbook; không ảnh hưởng runtime đọc/ghi. | Core audit/alert; gate chặn DDL phá hủy; tenant khác không ảnh hưởng. |
| Storage/key unavailable | Backup không mở/không upload; plugin báo lỗi; không treo runtime. | Core control health DEGRADED; alert; gate fail-closed. |
| Restore fail giữa chừng | Plugin `RESTORING`/`DEGRADED`; không activate; schema có thể partial; giữ backup nguồn; retry/restore lại theo runbook. | Core UP; tenant khác không ảnh hưởng; credential direct vẫn revoked cho đến khi verify. |
| Restore drill fail | `restore_test_status=FAIL`; plugin vẫn có thể `ACTIVE` nếu production proof/backup OK? **Không** cho production direct mới nếu drill fail theo go/no-go; alert. | Core ghi nhận; PM/QA quyết định; không tự động drop/alter. |
| Restore role hết hạn | Không thể DDL; run fail; Core drop role; audit. | Không ảnh hưởng tenant khác. |
| Proof gate denial | DDL/schema drop bị chặn; plugin giữ nguyên; runbook yêu cầu backup mới. | Core audit; không bypass; PM/ops xử lý. |
| Proof token thiếu/hết hạn/đã dùng/sai scope | DDL bị chặn `_TOKEN_*`; yêu cầu token mới từ verifier. | Core audit `BACKUP_PROOF_TOKEN_REJECTED`; alert. |
| Drill DB/schema/owner chưa pre-provision; membership `SET`/object owner sai | Restore run fail-closed; plugin giữ `RESTORING`/`DEGRADED`; không cấp `prs_*`/key. | Core audit/alert; DBA/ops pre-provision; không ảnh hưởng tenant khác. |
| Production restore gặp dependent `api_*_v`/thiếu post-restore grant | Core drop view trước; restore fail → `RESTORE_FAILED`/`DEGRADED`, **không** reprovision view trên schema partial (consumer fail-closed); re-grant/reprovision fail → không `ACTIVE`; backup giữ. | Core audit/alert; runbook; không ảnh hưởng tenant khác. |
| Artifact xóa trong TTL sau HEAD (M-07 residual) | Gate không phát hiện tức thời (≤300s); verifier lần sau fail; storage immutable/delete-deny. | Core audit/alert; residual ghi TR; plugin không có quyền delete. |

- Backup/restore chạy trong worker/process riêng, không giữ transaction runtime; không block request path.
- Pool/runtime vẫn hoạt động trong lúc backup (trừ production restore chủ động chặn writer).
- Core không giữ connection/transaction của plugin trong lúc backup/restore.

### 9.3. Rollout/rollback liên quan Q13

| Bước | Hành động | Rollback |
| :--- | :--- | :--- |
| 1 | Bật control plane backup/restore/health + storage/key/drill DB; chưa gate | Tắt control plane; không ảnh hưởng direct/gateway |
| 2 | Plugin chạy backup proof + restore drill trên tenant test | Xóa backup/run test; giữ schema |
| 3 | Bật gate cho destructive migration/schema DDL | Tắt gate chỉ khi có quyết định mới; không bypass |
| 4 | Bật health report/aggregate + alert | Tắt report; Core trả `UNKNOWN`, không giả UP |
| 5 | Mở rộng 9 plugin | Về `GATEWAY` từng plugin; backup/health giữ nguyên |

- Global kill switch `openerp.plugin.db.direct-enabled=false` không tắt gate; DDL phá hủy vẫn cần proof.
- Rollback direct không xóa backup/proof; retention/audit giữ.
- Nếu storage/key lỗi, không hạ chuẩn sang backup không mã hóa/không proof; fail-closed.

## 10. Dual-mode và so sánh kết quả

```mermaid
stateDiagram-v2
    [*] --> GATEWAY
    GATEWAY --> SHADOW_READ: bật thử đọc
    SHADOW_READ --> DIRECT: mismatch đạt ngưỡng
    DIRECT --> GATEWAY: rollback
    SHADOW_READ --> GATEWAY: rollback
```

| Mode | Read | Write | So sánh | Dùng khi |
| :--- | :--- | :--- | :--- | :--- |
| `GATEWAY` | `PluginDataClient` | `PluginDataClient` | Không | Mặc định/rollback |
| `SHADOW_READ` | Direct + gateway; trả gateway | Gateway | Row hash/count; mismatch log/metric | Kiểm chứng đọc trước khi direct |
| `DIRECT` | Direct | Direct | Không | Đã canary/QA pass |

- `SHADOW_READ` **không** dual-write; chỉ đọc.
- So sánh: chuẩn hóa thứ tự cột/row, hash JSON, count; bỏ qua cột volatile nếu có; log `query_id`, tenant, plugin, trace, mismatch count.
- Không trả direct result cho đến khi QA chốt; tránh ảnh hưởng người dùng.
- `DIRECT` write chỉ bật sau khi canary read + write test trên tenant test; **backup proof + restore drill pass** theo Q13; gate kiểm trước destructive migration/schema DDL.
- `PluginDataAccess` chọn mode từ `TenantContext.dataAccessMode`; nếu thiếu → `GATEWAY` fail-safe.
- Đổi mode qua platform API; audit; preflight.

## 11. Observability và audit

### 11.1. Metrics (Micrometer/Prometheus)

| Metric | Nhãn | Mục đích |
| :--- | :--- | :--- |
| `plugin_db_connection_issue_total` | `plugin`, `status` | Cấp credential thành công/lỗi |
| `plugin_db_connection_issue_duration_seconds` | `plugin` | Độ trễ control plane |
| `plugin_db_pool_active` | `tenant`, `plugin` | Connection đang dùng |
| `plugin_db_pool_wait_seconds` | `tenant`, `plugin` | Chờ pool |
| `plugin_db_query_duration_seconds` | `tenant`, `plugin`, `operation` | Hiệu năng |
| `plugin_db_auth_failures_total` | `plugin`, `code` | Sai credential |
| `plugin_db_credential_rotations_total` | `plugin` | Rotation |
| `plugin_db_credential_revocations_total` | `plugin`, `reason` | Thu hồi |
| `plugin_db_core_read_total` | `view`, `plugin` | Đọc bảng Core |
| `plugin_db_contract_read_total` | `contract`, `consumer`, `producer` | Đọc chéo |
| `plugin_db_replica_fallback_total` | `plugin` | Replica lỗi |
| `plugin_db_circuit_state` | `tenant`, `plugin` | Circuit |
| `plugin_db_backup_runs_total` | `plugin`, `status` | Backup run/verify |
| `plugin_db_backup_age_hours` | `tenant`, `plugin` | Backup freshness |
| `plugin_db_backup_proof_denied_total` | `plugin`, `code` | Gate denial |
| `plugin_db_backup_proof_attested_total` | `plugin`, `operation` | Verifier phát attestation (M-07) |
| `plugin_db_backup_proof_token_rejected_total` | `plugin`, `code` | Token thiếu/hết hạn/đã dùng/sai scope |
| `plugin_db_restore_drill_total` | `plugin`, `status` | Drill pre-provision/restore (M-06) |
| `plugin_db_restore_runs_total` | `plugin`, `mode`, `status` | Restore/drill |
| `plugin_db_restore_duration_seconds` | `plugin`, `mode` | Restore performance |
| `plugin_db_health_reports_total` | `plugin`, `status` | Health report |
| `plugin_db_health_stale_total` | `plugin` | Staleness alert |
| `plugin_db_platform_access_total` | `endpoint`, `action` | Đếm truy cập platform endpoint (`PLATFORM_ACCESS`, AC-S21-12) |
| `plugin_db_backup_verify_total` | `provider`, `status` | Đếm lượt verify artifact backup (`FILE`/`MINIO`, AC-S21-14) |
| `openerp.cross_plugin_write.requested` | `producer`, `target_plugin`, `status` | Enqueue accepted/duplicate/denied (TASK-610) |
| `openerp.cross_plugin_write.settled` | `target_plugin`, `status` | Settlement applied/failed (TASK-610) |
| `openerp.cross_plugin_write.dispatch` | `target_plugin`, `mode`, `status` | Dispatch in-process/HTTP success/failure (TASK-621) |
| `openerp.cross_plugin_write.dispatch_duration_seconds` | `target_plugin`, `mode` | Độ trễ applier (TASK-621) |
| `openerp.cross_plugin_write.status_refresh` | `producer`, `status` | Lượt đọc status của producer (TASK-621) |
| `openerp.cross_plugin_write.ack_timeout` | `target_plugin` | Request quá TTL không settlement (TASK-621) |
| `form_entity_write_enqueue_total` | `mode`, `status` | Form gọi command plane thành công/lỗi (plugin) |
| `form_entity_write_pending` | — | Số response `PENDING` khi refresh (plugin) |

**Prometheus Alert Rules (AC-S21-09 / AC-S21-11 / AC-S21-14):**

| Alert rule | Biểu thức / điều kiện | Mức |
| :--- | :--- | :--- |
| `PluginDbPoolNearExhaustion` | `plugin_db_pool_active / max_per_tenant >= 0.85` trong 2m hoặc `plugin_db_pool_wait_seconds_p95 > 0.5` | Warning |
| `PluginDbAuthFailureSpike` | `increase(plugin_db_auth_failures_total[5m]) > 5` | Critical |
| `PluginDbHealthStale` | `increase(plugin_db_health_stale_total[5m]) > 0` | Warning |
| `PluginDbBackupProofStale` | `plugin_db_backup_age_hours > proof_max_age_hours` (24h) | High |
| `PluginDbBackupProofDenied` | `increase(plugin_db_backup_proof_denied_total[5m]) > 0` | High |
| `PluginDbCredentialLeakDetected` | Audit `CREDENTIAL_LEAK_DETECTED` > 0 (log sink match) | Critical |
| `CrossPluginWriteAckTimeout` | `increase(openerp_cross_plugin_write_ack_timeout_total[5m]) > 0` | High |

### 11.2. Logs/traces

- Log có `tenant_id`, `plugin_key`, `credential_id`, `generation`, `trace_id`; **không** password/SQL bind values.
- OpenTelemetry DB span: `db.system=postgresql`, `db.namespace=<schema>`, `db.operation`, `tenant_id`, `plugin_key`; không gắn params.
- `application_name` = `openerp:<tenant8>:<plugin>:<trace_id>`; PostgreSQL log dùng `%a`.
- Audit `core_meta.plugin_db_audit` cho control plane; `core_meta.plugin_migration_run` cho migration. **S-26:** drop/reprovision contract view ghi action first-class `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` (`action varchar(64)` theo DES-DB §3.5); `detail.error_code` chỉ là mã lỗi gốc khi skip/fail, không thay `action`.
- **`PLATFORM_ACCESS` & Core-read log sink (AC-S21-12):** mọi platform GET/POST endpoint (`credentials`, `db-health`, `db-backups`, `db-restore-runs`, `rotate`, `revoke`, `mode`) bắt buộc gọi `PluginDbAuditService` ghi `action=PLATFORM_ACCESS` (hoặc `MODE_CHANGE`) kèm `actor_id`, `role`, `tenant_id`, `plugin_key`, `trace_id` và tăng metric `plugin_db_platform_access_total`. PostgreSQL audit Core-read (`core_read.*` và contract view PII) ghi qua `log_statement='all'`, `log_parameter_max_length=0`, `log_line_prefix='%m [%p] %u@%d %a '` ra sink log tập trung (stdout/file/shipper); QA xác minh trong `TR-S21-001` dòng log PostgreSQL có `application_name` chứa `tenant8:plugin:trace_id` và 0 giá trị bind PII/secret.
- Không log stacktrace chứa secret; error mapper redacted.

### 11.3. Leak detection

- `CredentialLeakGuard`: DTO secret `toString` redacted; response `Cache-Control: no-store`; test grep log/image/docs.
- `PluginDbCredentialLeakJob`: quét log sink theo mẫu `password=`, `:password@`, fingerprint; phát hiện → revoke + alert + audit.
- Không đưa secret vào metric/trace/error.

## 12. Bất biến bảo mật

1. Tenant chỉ từ token/filter đã xác thực; không từ body/query/header client.
2. Mọi truy vấn plugin chỉ trong schema của mình; Core-read/contract view read-only; không bảng gốc.
3. Credential per `(tenant, plugin)`; không cache toàn cục; không dùng chung role.
4. Runtime plugin không DDL; không owner; không `SUPERUSER`/`BYPASSRLS`/`CREATEDB`/`CREATEROLE`.
5. `openerp_app` không có `CREATEROLE`; chỉ `PluginDbRoleControlService` dùng `SET LOCAL ROLE openerp_control` trong transaction ngắn có audit; plugin không `SET ROLE` được. `openerp_control` chỉ set GUC user-settable; GUC SUSET do DBA/superuser (M-02).
6. Contract view grant cho role ổn định `<consumer_schema>_app`, không grant theo generation; rotation không đổi quyền contract.
7. Role động tạo `NOLOGIN` + `PENDING`; chỉ `LOGIN` sau `settings_status='APPLIED'`; quá deadline fail-closed. Connection migration/provisioning chỉ từ `openerp_provisioner`; `openerp_migrator`/`openerp_control`/`openerp_meta` `NOLOGIN` (M-05).
8. Không ghi chéo bảng plugin khác; chỉ Kafka/outbox.
9. Không đọc platform-admin/toàn cục/tenant khác.
10. Không log secret; không cấu hình tĩnh credential.
11. Fail-closed khi thiếu tenant/mapping/credential/view.
12. Mọi thay đổi mode/credential/migration/backup/restore/health có audit.
13. Không dùng H2/in-memory cho test chính.
14. Q13: plugin tự backup/restore/health; Core không sở hữu nội dung backup; mọi `DROP/ALTER SCHEMA`/destructive migration/gỡ plugin có drop/alter phải qua `op_assert_backup_proof` **với proof token/attestation hợp lệ** do verifier HEAD/checksum/key phát (M-07); thiếu/sai → fail-closed, không override.
15. Backup/restore dùng role được cấp (`pbk_*`/`prs_*`), không superuser; `prs_*` chỉ DDL trong schema target **pre-provisioned**, không tạo DB/schema, TTL ngắn; credential direct bị revoke khi `RESTORING` (M-06).
16. Health do plugin báo; Core aggregate/staleness; không coi UP nếu thiếu report mới; plugin down không làm Core readiness DOWN.

## 13. Interface/port đề xuất

### 13.1. Core

```java
public interface PluginDbConnectionPort {
    PluginDbConnectionDescriptor issue(PluginServiceIdentity identity,
                                       PluginDbConnectionPurpose purpose,
                                       String contractVersion);
    void revoke(PluginServiceIdentity identity, UUID credentialId, String reason);
    PluginDbConnectionStatus status(UUID tenantId, String pluginKey);
}
```

- REST adapter: `POST /api/v1/internal/plugin-db/{pluginKey}/connections`; `DELETE /api/v1/internal/plugin-db/{pluginKey}/connections/{credentialId}`.
- In-process adapter: CDI bean gọi trực tiếp `PluginDbConnectionService`, identity từ `InProcessRequestContext`.
- Không dùng port này để đọc dữ liệu nghiệp vụ.

```java
public interface PluginDbRestorePort {
    RestorePreflight preflight(RestoreTarget target);            // DB/schema/owner/SET/object/PUBLIC revoke
    void dropContractViews(RestoreTarget target);                // owner openerp_meta; audit
    void repairAfterRestore(RestoreTarget target);               // re-grant ACL; reprovision api_*_v + grant
}
```

- `preflight` fail-closed: DB catalog tồn tại trước `has_database_privilege`; trả `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`/`_ROLE_UNAVAILABLE`; không cấp `prs_*`/key.
- `dropContractViews` chỉ production; chạy qua chain `openerp_provisioner → openerp_migrator → openerp_meta`; không drop ngoài transaction/không drop dữ liệu tenant.
- `repairAfterRestore` bắt buộc trước `VERIFIED`: `--no-privileges` bỏ ACL; re-grant `openerp_meta` source SELECT, `<schema>_app` DML/sequence, consumer contract SELECT; reprovision `api_*_v` owner `openerp_meta`; verify `has_table_privilege` + `SELECT count(*)`; fail → `_VERIFY_FAILED`/`DEGRADED`.

### 13.2. SDK

```java
public interface PluginDbClient {
    <T> List<T> query(String sql, RowMapper<T> mapper, Object... params);
    <T> PageResult<T> queryPage(String sql, String countSql, List<Object> args,
                                List<Object> countArgs, RowMapper<T> mapper, boolean primary);
    int update(String sql, Object... params);
    <T> T transaction(Function<PluginDbSession, T> work);
    PluginDbSession session();

    record PageResult<T>(List<T> rows, long totalRows) {}
}
```

- `query` mặc định read routing; `queryPage` đọc page + count trên cùng connection (bổ sung 0.11 §17.5); `update` primary.
- `PluginDataAccess` bổ sung overload `query(queryId, PluginSqlQuery, gatewayParams, primary)`/`write(queryId, PluginSqlQuery, gatewayParams)` cho facade dual-mode; `GatewayPluginDataAccess` bỏ qua SQL, `DirectPluginDataAccess` chạy SQL, `ShadowPluginDataAccess` chạy cả hai (xem §17.5).
- `session()` cho ORM/native; caller đóng.
- Không expose `DataSource` toàn cục; `PluginDbDataSourceProvider` theo tenant.

### 13.3. Config đề xuất

| Key | Mặc định | Ghi chú |
| :--- | :--- | :--- |
| `openerp.plugin.db.direct-enabled` | `false` | Global kill switch. |
| `openerp.plugin.db.control-url` | `${openerp.plugin.runtime.core-internal-url}` | Endpoint Core control plane. |
| `openerp.plugin.db.require-mtls` | `true` | SaaS; on-prem loopback có thể tắt có kiểm soát. |
| `openerp.plugin.db.credential.ttl-seconds` | `900` | TTL. |
| `openerp.plugin.db.credential.rotation-lead-seconds` | `180` | Rotation trước hạn. |
| `openerp.plugin.db.credential.grace-seconds` | `300` | Grace role cũ. |
| `openerp.plugin.db.dba-settings.deadline-seconds` | `120` | Quá hạn role `PENDING` → drop, fail-closed (M-02). |
| `openerp.plugin.db.provisioner.role` | `openerp_provisioner` | Connection identity migration/provisioning (M-05); fail-closed nếu thiếu. |
| `openerp.plugin.db.pool.max-per-tenant` | `5` | Pool. |
| `openerp.plugin.db.pool.idle-timeout-seconds` | `60` | Idle. |
| `openerp.plugin.db.pool.max-lifetime-seconds` | `600` | < TTL. |
| `openerp.plugin.db.statement-timeout-ms` | `3000` | Query. |
| `openerp.plugin.db.lock-timeout-ms` | `2000` | Lock. |
| `openerp.plugin.db.idle-in-transaction-timeout-ms` | `10000` | Idle transaction. |
| `openerp.plugin.db.read-after-write-window-ms` | `2000` | Read-after-write. |
| `openerp.plugin.db.secret.provider` | `ENCRYPTED_DATABASE` | Enum `SecretProvider`: `ENCRYPTED_DATABASE` \| `VAULT` (đúng tên property code `SecretStoreRouter`). |
| `openerp.plugin.db.secret.vault.address` | none | URL Vault server (bắt buộc khi `provider=VAULT`, ví dụ `http://vault:8200`; thiếu → fail-closed `PLUGIN_DB_SECRET_UNAVAILABLE`). |
| `openerp.plugin.db.secret.vault.token` | none | Token KV v2 Vault qua env/secret mount; không commit repo. |
| `openerp.plugin.db.secret.vault.mount` | `secret` | Mount KV v2 (`/v1/{mount}/data/{path}`). |
| `openerp.plugin.db.secret.vault.namespace` | none | Vault Enterprise namespace header `X-Vault-Namespace` (tùy chọn). |
| `openerp.plugin.db.secret.vault.timeout-ms` | `2000` | Timeout HTTP client KV v2. |
| `openerp.secret.master-key` | none | Từ env/KMS; dùng cho `ENCRYPTED_DATABASE` (AES-256-GCM); không trong repo. |
| `openerp.plugin.db.replica.host` | none | Host `postgres-replica` (mặc định `postgres-replica` khi bật profile `replica`/`full`). |
| `openerp.plugin.db.replica.port` | `5433` | Cổng replica theo `docker-compose.yml` (`5433:5432`). |
| `openerp.plugin.db.replica.database` | `openerp` | Database replica. |
| `openerp.plugin.db.replica.sslmode` | `prefer` | `require`/`verify-full` trên production. |
| `openerp.plugin.db.pgbouncer.enabled` | `false` | Bật cổng `6432` chỉ khi `pool_mode=session` + `auth_query` đã kiểm chứng. |
| `openerp.plugin.db.backup.enabled` | `true` | Bật control plane backup. |
| `openerp.plugin.db.backup.provider` | `FILE` | `FILE` \| `MINIO` \| `S3`. |
| `openerp.plugin.db.backup.root` | none | Root/prefix Core cấp (`<tenant_id>/<plugin_key>/<backup_id>/`); không trong schema. |
| `openerp.plugin.db.backup.s3.endpoint` | `http://minio:9000` | Endpoint `openerp-minio` (profile `storage`/`full`) hoặc S3 compatible. |
| `openerp.plugin.db.backup.s3.bucket` | `openerp-plugin-backups` | Bucket lưu `backup.dump` + `manifest.json`; lifecycle/WORM Core quản. |
| `openerp.plugin.db.backup.s3.region` | `us-east-1` | Region ký AWS SigV4. |
| `openerp.plugin.db.backup.s3.access-key` / `.secret-key` | none | Credential từ env/KMS; plugin chỉ nhận upload token/presigned URL create-only; Core verifier giữ read/HEAD. |
| `openerp.plugin.db.backup.retention-days` | `30` | Min 7/max 365; policy override. |
| `openerp.plugin.db.backup.proof-max-age-hours` | `24` | Gate freshness. |
| `openerp.plugin.db.backup.restore-window-days` | `7` | Retention safety. |
| `openerp.plugin.db.backup.proof-token-ttl-seconds` | `300` | M-07 attestation TTL (min 60/max 900). |
| `openerp.plugin.db.backup.drill-interval-days` | `90` | Restore drill. |
| `openerp.plugin.db.backup.deadline-minutes` | `60` | Backup/restore run deadline. |
| `openerp.plugin.db.backup.key-id` | none | Key version tham chiếu; private key trong SecretStore/KMS. |
| `openerp.plugin.db.health.report-interval-seconds` | `60` | Plugin push. |
| `openerp.plugin.db.health.stale-multiplier` | `3` | `stale_after = interval * multiplier`. |
| `openerp.plugin.db.restore.drill-database-url` | none | Drill DB **pre-provisioned**; thiếu/owner sai → drill fail-closed/alert (M-06). |
| `openerp.plugin.db.restore.require-preprovisioned-schema` | `true` | Không cho `prs_*` tạo DB/schema; preflight owner/connect. |
| `openerp.cross-plugin-write.enabled` | `true` | Command plane enqueue/settlement; tắt → 503, form rollback `PROXY`. |
| `openerp.cross-plugin-write.kafka-consumer.enabled` | `false` (code) / `true` (deployment có Kafka) | Bắt buộc `true` khi dùng cross-plugin write; consumer là dispatcher + ack audit. |
| `openerp.cross-plugin-write.target-dispatch-timeout-seconds` | `10` | Timeout gọi target applier HTTP; 5xx/timeout → retry. |
| `openerp.cross-plugin-write.dispatch-token-ttl-seconds` | `30` (max `60`) | **S-33:** TTL dispatch token Core mint cho target applier (`min 30 / max 60`); khớp bất biến `exp <= 60s` tại §16.4.1 & `DES-API` §3.3. Cấu hình `< 30` hoặc `> 60` phải bị fail-closed lúc khởi động/mint. |
| `openerp.cross-plugin-write.max-attempts` | `8` | Số lần dispatch tối đa trước DLQ (S-28). |
| `openerp.cross-plugin-write.base-backoff-seconds` | `5` | Backoff khởi điểm; lũy thừa ×2 (S-28). |
| `openerp.cross-plugin-write.max-backoff-seconds` | `300` | Trần backoff mỗi lần retry (S-28). |
| `openerp.cross-plugin-write.retry-lease-seconds` | `60` | Lease `next_attempt_at` khi claim retry; không phải checkpoint (S-28/S-31). |
| `openerp.cross-plugin-write.retry-batch-size` | `50` | Batch claim `event_consumer_retry` (S-28). |
| `openerp.cross-plugin-write.retry.enabled` | `true` | Retry job; tắt chỉ khi dừng dispatch có kiểm soát. |
| `openerp.cross-plugin-write.retry-interval-seconds` | `10` | Chu kỳ retry job (S-28). |
| `openerp.cross-plugin-write.ack-timeout-seconds` | `1800` | Request chưa settlement quá TTL → failed settlement + audit; **phải lớn hơn ngân sách retry** (S-28). Công thức: `max-attempts × target-dispatch-timeout + Σbackoff(1..max-attempts) + retry-lease + margin`; với mặc định 8×10s + 915s + 60s ≈ 1055s, chọn 1800s. |
| `openerp.cross-plugin-write.ack-timeout-interval-seconds` | `60` | Chu kỳ job timeout (S-28). |
| `openerp.cross-plugin-write.ack-timeout-batch-size` | `50` | Batch quét request quá TTL (S-28). |
| `openerp.cross-plugin-write.status.max-keys` | `200` | Số `idempotency_key` tối đa mỗi lượt status; form chunk theo lô. |
| `openerp.cross-plugin-write.status.retention-hours` | `168` | Cửa sổ status khả dụng; `event_outbox` retention phải phủ; hết hạn → `NOT_FOUND`. |
| `form.entity-write.mode` (plugin) | `OUTBOX` | `OUTBOX` dùng command plane; `PROXY` là rollback tạm. |
| `form.entity-write.enqueue-timeout-seconds` (plugin) | `300` | `PENDING` không có event sau TTL → form đánh `FAILED` `CROSS_PLUGIN_WRITE_NOT_ENQUEUED`. |
| `form.entity-write.status-refresh.max-keys` (plugin) | `200` | Chunk khi refresh status; không hardcode 100. |

**Kiểm tra cấu hình fail-closed (S-28):** lúc khởi động, Core phải verify `ack-timeout-seconds` ≥ ngân sách retry tính từ các giá trị `max-attempts`/`base-backoff-seconds`/`max-backoff-seconds`/`retry-lease-seconds`/`target-dispatch-timeout-seconds`; vi phạm → log ERROR + metric + từ chối bật `cross-plugin-write` (không chạy với ngưỡng mâu thuẫn). QA dùng đúng các giá trị này khi test DLQ/timeout (T21-04/T21-06) và ghi vào `TP-S21-001`/TR.

## 14. Migration/rollout

| Bước | Hành động | Điều kiện | Rollback |
| :--- | :--- | :--- | :--- |
| 1 | Core control plane + secret store + audit | DES/ADR duyệt; reviewer xác nhận | Tắt control plane; không ảnh hưởng gateway |
| 2 | Backup/restore/health control plane + storage/key/drill DB pre-provisioned + verifier attestation | Q13 contract; M-06/M-07 reviewer/DBA xác nhận | Tắt control plane; giữ schema/role |
| 2b | **TASK-621/622/623:** migration `V11.0.0…V11.0.4` theo DES-DB §10.3; target manifest `cross_plugin_writes` (employee/catalog) publish **trước**; Core gateway + in-process gate denylist dispatch-only; target applier validate dispatch token/audience/scope + producer/field | Reviewer/PM Design ready; manifest mới publish; test âm T21-13/T21-14 pass | Tắt `cross-plugin-write.enabled`; form về `PROXY` hoặc tắt mapping; không xóa outbox/retry |
| 3 | SDK direct + pool + validation | P1 test PostgreSQL thật | Tắt cờ; dùng gateway |
| 4 | `SHADOW_READ` 1 plugin/tenant | Gateway còn; so sánh | Về `GATEWAY` |
| 5 | `DIRECT` canary | Cross-tenant/credential pass; **backup proof + restore drill pass** | Về `GATEWAY`; revoke |
| 6 | 9 plugin P4 | QA pass; gate/schema DDL đúng | Về `GATEWAY` từng plugin |
| 7 | Retire gRPC/Proxy | Không còn consumer | Khôi phục code/rule cũ |

## 15. Kiểm chứng

| Mã | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| V-ARCH-01 | Issue credential đúng tenant/plugin | Descriptor đúng; secret không log |
| V-ARCH-02 | Issue sai token/plugin/ledger | 401/403; không cấp |
| V-ARCH-03 | Pool 2 tenant | 2 pool; không lẫn; key đầy đủ |
| V-ARCH-04 | Validation `session_user`/tenant | Lệch → đóng pool/lỗi |
| V-ARCH-05 | Write → read ngay | Đọc primary trong cửa sổ |
| V-ARCH-06 | Replica fail | Fallback primary hoặc lỗi policy; write OK |
| V-ARCH-07 | Plugin DB down | Core UP; plugin health DOWN |
| V-ARCH-08 | Circuit breaker | Open/half-open; không treo Core |
| V-ARCH-09 | `SHADOW_READ` mismatch | Log/metric; không trả direct |
| V-ARCH-10 | Rollback `GATEWAY` | Plugin chạy lại gateway; dữ liệu nguyên |
| V-ARCH-11 | In-process 2 tenant | Không static; context đúng |
| V-ARCH-12 | Dedicated DB | Descriptor đúng DB; fail-closed registry lỗi |
| V-ARCH-13 | Role control-plane | `openerp_app` không `CREATEROLE`; chỉ service `SET LOCAL ROLE openerp_control`; audit; `RESET ROLE`; plugin không `SET ROLE`. |
| V-ARCH-14 | Contract grant qua rotation | Grant ở `<consumer_schema>_app`; 3 generation rotate vẫn đọc; revoke → mất quyền ngay. |
| V-ARCH-15 | Backup run/proof | Mở run → `pbk_*`/location/key; plugin dump/upload; verify → `VERIFIED`; audit. |
| V-ARCH-16 | Backup role | `pbk_*` chỉ SELECT; DML/DDL denied; hết TTL không login. |
| V-ARCH-17 | Restore drill (M-06) | Drill DB/schema pre-provisioned; plugin restore `--schema` không `--clean`; Core verify/reissue; drill DB drop; production fingerprint không đổi. |
| V-ARCH-18 | Restore production failure | Plugin `RESTORING`/`DEGRADED`; không activate; backup giữ; Core UP; runbook. |
| V-ARCH-19 | Proof gate (M-07) | Thiếu token/stale/mismatch/checksum/key sai → chặn DDL/schema drop; audit denial; không override; fake metadata không qua. |
| V-ARCH-20 | Health aggregate | Report tươi → UP; stale → UNKNOWN/DEGRADED; tenant A không ghi tenant B; Core readiness độc lập. |
| V-ARCH-21 | Health/backup alert | Backup stale/failed, drill overdue, proof denied → metric/alert/audit. |
| V-ARCH-22 | Không leak backup/secret | Metadata không secret; backup ngoài DB/log; grep log/image/docs 0 secret. |
| V-ARCH-23 | `log_statement` hợp lệ (M-01) | `SHOW log_statement` = `all` (pdb/pbk/prs), `ddl` (provisioner); không `ddl,mod`; `openerp_control`/`migrator`/`meta` là `NOLOGIN` nên audit ở application layer; pgaudit (nếu có) `read,write,ddl,role`. |
| V-ARCH-24 | Control không set SUSET (M-02) | `SET LOCAL ROLE openerp_control; ALTER ROLE ... SET log_statement` → `permission denied`; control set user-settable OK. |
| V-ARCH-25 | DBA settings gate (M-02) | Role `PENDING` không login; `APPLIED` → `LOGIN` + descriptor; quá deadline drop + audit + `PLUGIN_DB_LOG_SETTINGS_PENDING`. |
| V-ARCH-26 | `search_path`/unqualified SQL (M-03) | Role default resolve 2 schema; unqualified `SELECT/INSERT` OK cho `pdb_*`/`pbk_*`/`prs_*`; không `public`. |
| V-ARCH-27 | Audit sequence/append-only (M-04) | `INSERT ... RETURNING id` OK bằng app/migrator; `UPDATE/DELETE` denied. |
| V-ARCH-28 | Provisioning identity (M-05) | `openerp_migrator` login fail; `openerp_provisioner` login + `SET LOCAL ROLE` chain chạy migration; thiếu/sai → `PLUGIN_DB_PROVISIONER_NOT_READY`; audit. |
| V-ARCH-29 | M-06 drill pre-provision | Drill DB/schema/owner pre-created; `prs_*` không CREATE database/schema; `pg_restore --role=<schema>_owner --schema` không `--clean` exit 0; 4 row; object owner `<schema>_owner`; `DROP ROLE prs_*` rc=0; drill DB drop. |
| V-ARCH-30 | M-06 production restore | Core drop `api_*_v`; `--role=<schema>_owner --schema --clean --if-exists` không drop schema; object owner `<schema>_owner`; contract view reprovision + post-restore grant; fingerprint verified. |
| V-ARCH-31 | M-07 verifier/attestation | Fake checksum/key/location → HEAD/key fail; không token; gate `_TOKEN_REQUIRED`; DDL blocked. |
| V-ARCH-32 | M-07 token lifecycle | Expired/reused/wrong scope → `_TOKEN_EXPIRED`/`_TOKEN_CONSUMED`/`_TOKEN_MISMATCH`; valid → pass; audit. |
| V-ARCH-33 | M-07 metadata mutation | Backup checksum/size/location/key đổi sau token → `_CHECKSUM_MISMATCH`; fingerprint đổi → `_MISMATCH`; key revoke → `_UNVERIFIABLE`. |
| V-ARCH-34 | S-15/S-17 | Provisioner `search_path=pg_catalog`; audit `MIGRATION_ROLE_USED` ngoài transaction DDL; DDL fail vẫn audit. |
| V-ARCH-35 | Hạ tầng 100% (PgBouncer/MinIO/Vault/Replica/Prometheus/E2E) | PgBouncer cổng `6432` `pool_mode=session` + `auth_query` isolate tenant A/B & giữ `op_plugin_tenant()`; `VaultSecretStore` KV v2 issue/rotate/revoke + fail-closed khi Vault down; `openerp-minio` upload `backup.dump` + `manifest.json` + streaming SHA-256 verifier; `postgres-replica` `5433` + `DEDICATED` DB routing; Prometheus scrape đủ metrics + alert rules; `PLATFORM_ACCESS` & Core-read log sink có `application_name`; E2E 3 container `Core` + `form` + `employee`/`catalog` (`T21-11`). |
| V-ARCH-36 | M-06 `--role`/owner preflight (0.6) | `prs_*` member owner `SET TRUE, INHERIT FALSE`; `pg_has_role SET=t`; drill restore object owner `<schema>_owner`; lệnh cũ thiếu `--role` object owner `prs_*`/drop role fail; `REVOKE CREATE, CONNECT ... FROM PUBLIC`; prs `CREATE SCHEMA/DATABASE` fail; legacy owner `_OWNER_NOT_MIGRATED`. |
| V-ARCH-37 | M-06 contract view/post-restore grant (0.6) | Production dependent view: không drop view → exit 1; drop view → restore exit 0, schema OID unchanged, 4 row; reprovision `openerp_meta` + consumer grant; `app_can_select/insert/update/delete=t`; `contract_view_rows=4`; thiếu grant → `_VERIFY_FAILED`. |
| V-ARCH-38 | TASK-621 form producer | Submit có mapping: response `PENDING` commit trước, command plane 200 trong transaction Core, `event_outbox` tenant đúng, `event_id` = row id = header; không gọi `EntityWriteProxyClient` ở mode `OUTBOX`; response thiếu service token → fail-closed, không fanout; mapping thiếu quyền producer/field → 403, không event. |
| V-ARCH-39 | TASK-621 target dispatch | In-process handler nhận command, ghi một lần, trả aggregate id; SaaS target applier HTTP 2xx → `applied`; 422 → `failed` không retry; 5xx/timeout → retry/backoff; không handler/404 → failed + DLQ; không có REST plugin→plugin; target chỉ nhận dispatch token Core (`aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, tenant/target khớp). |
| V-ARCH-40 | TASK-621 idempotency/timeout | Kafka redelivery + duplicate request → một target write (inbox/checkpoint sau apply); delivery trùng ack **cùng loại** → 200 `_DUPLICATE`, không đổi trạng thái; **khác loại** → 409 `_ALREADY_SETTLED`, không ghi thêm; request quá TTL → `failed` `ACK_TIMEOUT` (hoặc `OUTBOX_DLQ` nếu request đã DLQ), một settlement; late settlement theo M-12 blocker §16.11, audit. |
| V-ARCH-41 | TASK-621 tenant/PII | Tenant A/B cùng `idempotency_key` tách biệt; status endpoint tenant A không thấy event B; `record`/answers không có trong log/audit/metric; outbox payload chỉ mapped fields; role DB tối thiểu + retention purge (S-32). |
| V-ARCH-42 | TASK-621 rollback (`S-30`) | `form.entity-write.mode=PROXY` gọi `InternalEntityWriteProxyResource` khi `entity-write-proxy-retired=false` và target plugin (`employee`, `catalog`) xử lý legacy `POST /api/v1/internal/entity-write` idempotent qua inbox + validate M-11; mode `OUTBOX` không gọi proxy; bật `entity-write-proxy-retired=true` → proxy & handler trả `410 ENTITY_WRITE_PROXY_RETIRED`. |
| V-ARCH-43 | M-10 / `S-35` / `S-33` target applier exposure | `POST /api/v1/plugins/runtime/{target}/api/v1/{target}/internal-entity-write` (và cả path không prefix `api/` nếu cấu hình asset public) chạy `PluginInternalCommandPaths.isForbidden()` **trước** nhánh `asset=true` → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`, không forward/rewrite; in-process gate từ chối JWT mang `aud=plugin-dispatch` hoặc `dispatch_scope` trên mọi path khác (`401 UNAUTHORIZED`); `dispatch-token-ttl-seconds > 60` fail-closed lúc startup (`S-33`); chỉ `forwardInternalCommand` + dispatch token `exp <= 60s` mới pass. |
| V-ARCH-44 | M-11 producer/field authorization | Producer không có entry `cross_plugin_writes` → 403 `_PRODUCER_FORBIDDEN`; field ngoài allowlist hoặc `tenant_id` trong record → 403 `_FIELD_FORBIDDEN`; target entity không thuộc plugin/không TENANT → 403/404; không outbox/settlement, audit DENY, target không ghi. |
| V-ARCH-45 | M-12 Phương án B (`CONF 1.3` A1) | Startup verify `ack-timeout-seconds` (1800s) > tổng budget retry/DLQ (~1055s); ack đến sau `ACK_TIMEOUT` bị từ chối đổi ngược `FAILED -> OK` (không `LATE_APPLIED`); kịch bản **ops replay có kiểm soát** kiểm tra `plg_<plugin>_cross_plugin_inbox` theo `event_id` không tạo bản ghi trùng, ghi audit `CROSS_PLUGIN_WRITE` + phát alert; ghi narrow residual `R-S21-19` vào TR. |
| V-ARCH-46 | M-13 duplicate settlement | Cùng loại `applied`/`failed` lặp → 200 `_DUPLICATE`, `created=false`, một row; khác loại → 409 `_ALREADY_SETTLED`; unique race (23505) map đúng same/different type; audit `SETTLE_DUPLICATE`/conflict. |

**Q14 evidence:** QA chạy E2E luồng cài plugin → direct → backup proof/attestation → restore drill pre-provisioned → health aggregate → cross-tenant/plugin denial → DDL denial → credential leak scan trên PostgreSQL/Redis thật; evidence và ảnh nhúng **một** `TR-S21-001` canonical. V-ARCH-07/09/15…22/29…35 map AC-S21-11/14/17; reviewer độc lập chỉ kiểm thiết kế/runtime proof, không thay QA sign-off.

## 16. Cross-plugin write runtime — form → target (TASK-621)

### 16.1. Quyết định và lý do

Chọn **Core command plane** (HANDOFF-S21-019 phương án 2): form gọi `POST /api/v1/internal/cross-plugin-writes` bằng `PLUGIN_SERVICE` JWT lấy từ `TenantContext.serviceToken()`; Core ghi `event_outbox` trong transaction của mình và điều phối target. **Không** chọn form-owned outbox (phương án 1).

| Tiêu chí | Core command plane (chọn) | Form-owned outbox (loại) |
| :--- | :--- | :--- |
| Transaction form response ↔ event | Không atomic hai datasource; response commit trước, enqueue idempotent sau; có residual §16.10 | Atomic nếu form ghi response + outbox trong một transaction schema form |
| Điều kiện runtime | Chạy được ngay ở `GATEWAY` hiện tại; Core TASK-610 đã có outbox/consumer/retry/DLQ | Cần form `DIRECT`, credential/control plane, refactor `PluginDataClient` sang SQL/ORM; TASK-611 runtime đang **Blocked** |
| Relay | Core relay/consumer hiện có | Plugin phải có relay/Kafka client hoặc Core đọc schema plugin — chưa có cơ chế, trái ranh giới schema |
| Auth | `PLUGIN_SERVICE` JWT đã hardening BUG-326, 32/32 test | Vẫn cần service token để enqueue/settle; không giảm auth |
| Rollback | `form.entity-write.mode=PROXY` + `entity-write-proxy-retired=false` | Phải giữ cả hai đường lâu hơn; rollback schema/table phức tạp |

**Kết luận:** form-owned outbox chỉ đạt atomicity khi form chạy `DIRECT` với transaction local và có relay; cả hai điều kiện chưa có trong Sprint 21. Core command plane là hướng duy nhất implementable, dù phải ghi residual atomicity.

**Đối chiếu ADR-S21-003:** §2.2.3 mô tả outbox trong schema plugin cho trường hợp plugin đã `DIRECT`; form hiện `GATEWAY` nên dùng command plane §2.2.4 (HANDOFF-S21-019 cho phép phương án 2). Khi form chuyển `DIRECT` và có relay/credential, có thể chuyển sang form-owned outbox theo §2.2.3 mà không đổi envelope/status API; đây là follow-up, không tự mở trong TASK-621.

**Bổ sung 0.10 — M-11:** quyền ghi chéo plugin không suy ra từ việc plugin `ACTIVE`. Target plugin khai báo allowlist `cross_plugin_writes` trong `plugin.json` (producer, target entity, field); Core là cổng kiểm soát chính khi enqueue, target applier kiểm lại lần hai. Không có khai báo → deny mặc định. Chi tiết §16.4, §16.5 và DES-API §3.1/§3.3.

**Bổ sung 0.12 — M-12 (`CONF-S21-001` 1.3 A1):** người dùng đã chốt **Phương án B** tại `CONF-S21-001` 1.3 (2026-12-12) — giữ `ack-timeout` 1800s > retry/DLQ ~1055s, không tự `FAILED -> OK`, không thêm `LATE_APPLIED`, xử lý ngoại lệ qua ops replay có kiểm soát + audit + alert, chấp nhận narrow residual (`R-S21-19`). Xem §16.11.

### 16.2. Ranh giới transaction

| Bước | Transaction | Ghi chú |
| :--- | :--- | :--- |
| 1. Form insert response | Data plane form (`GATEWAY` descriptor hoặc `DIRECT` SQL); commit | Trạng thái `PENDING` nếu có mapping, `SKIPPED` nếu không |
| 2. Enqueue command plane | Core DB transaction: authorize producer/field → `event_outbox` + `plugin_operation_logs` | Chỉ sau khi response đã commit; idempotency key = `form:<response_id>`; deny → 403, không ghi outbox |
| 3. Relay/consumer | Outbox relay publish Kafka; consumer dispatcher | At-least-once; event_id cố định |
| 4. Target apply | Transaction schema target + inbox row; target re-validate producer/field | Một lần theo `event_id`; trả aggregate id; deny → 403, rollback toàn bộ |
| 5. Settlement | Core DB transaction: ack `event_outbox` + audit | Một settlement cho mỗi request; timeout/DLQ cũng đi đường này |

**Bất biến thứ tự:** response phải commit **trước** khi enqueue. Vì vậy không có target write nếu response chưa tồn tại (không ghost write). Trường hợp ngược lại — response đã commit nhưng enqueue chưa xảy ra — được xử lý bằng retry idempotent khi submit lại/đọc và TTL `enqueue-timeout`; đây là eventual consistency có kiểm soát, không phải atomic hai pha.

**Vị trí outbox:** `public.event_outbox` (Core-owned, đã có từ V10.1.0 + RLS V10.2.0; relay `openerp_outbox_relay` SELECT/UPDATE; `openerp_app` INSERT/UPDATE theo tenant). TASK-621 **không** tạo bảng outbox mới trong schema form; chỉ thêm migration trạng thái ở §10.5 DES-DB và unique index settlement ở §10.6 DES-DB.

### 16.3. Producer — form plugin

```mermaid
sequenceDiagram
    participant F as Form plugin
    participant C as Core command plane
    participant O as event_outbox
    participant R as Outbox relay/Kafka
    participant D as CrossPluginWriteConsumer
    participant T as Target applier
    participant S as Status API
    F->>F: load form, validate, insert response (PENDING)
    F->>C: POST /api/v1/internal/cross-plugin-writes (PLUGIN_SERVICE JWT)
    C->>O: enqueue form.entity.write.requested (cùng transaction)
    O->>R: publish at-least-once
    R->>D: consume
    D->>T: apply (in-process handler hoặc HTTP applier)
    T-->>D: 2xx aggregate_id | 4xx error_code | 5xx retry
    D->>O: enqueue applied/failed + audit
    F->>S: POST /status (khi đọc response / submit lại)
    S-->>F: PENDING/APPLIED/FAILED/NOT_FOUND
    F->>F: update entity_write_status
```

Quy tắc producer:

1. Idempotency key của cross-plugin write = `form:<response_id>` (response id do DB sinh, globally unique; tối đa 41 ký tự). **Không** dùng trực tiếp `idempotency_key` của form response: `event_outbox.idempotency_key` unique toàn cục, hai tenant có thể trùng key và tenant thứ hai nhận 409 dù dữ liệu hợp lệ. Cùng một response luôn sinh cùng key; submit lại dùng response id cũ.
2. `target_plugin`/`target_entity`/`record` lấy từ `entity_mapping`; tất cả ref phải cùng một cặp target (quy tắc hiện hành); record chỉ chứa các field được map, không chứa toàn bộ `answers`. **M-11:** Core đối chiếu `producer` (từ JWT) với allowlist `cross_plugin_writes` của target manifest; mọi field trong `record` phải nằm trong danh sách field của entry tương ứng; sai → 403 `_PRODUCER_FORBIDDEN`/`_FIELD_FORBIDDEN`, không tạo event. Form không tự quyết định allowlist.
3. Token: `TenantContext.serviceToken()` do gateway mint theo request. Thiếu token → không gọi, response `FAILED` với `UNAUTHORIZED`; **không** dùng `plugin.fanout.token`/`plugin.data.service-token` tĩnh.
4. Kết quả enqueue:
   - 200 `CROSS_PLUGIN_WRITE_ACCEPTED`/`CROSS_PLUGIN_WRITE_DUPLICATE`: giữ `PENDING`, ghi `entity_write_event_id` best-effort.
   - 400/403/404/409/422 xác định: `FAILED` + `error_code` (mã Core, không dịch); 403 producer/field không retry.
   - 401: token thiếu/hết hạn; nếu đang trong request có token mới thì retry một lần; vẫn lỗi → `FAILED` `UNAUTHORIZED`.
   - 408/429/5xx/transport: giữ `PENDING`, metric/alert; submit lại cùng key sẽ retry enqueue idempotent.
5. Nếu không có mapping: `SKIPPED`, không gọi Core.
6. Sau khi insert, giữ publish `form.response.submitted` hiện hành; không đổi payload/event.
7. Đọc response (`get`/`list`): với các row `PENDING`, gọi status API theo lô (chunk `status-refresh.max-keys`, duyệt đến hết; không hardcode 100) với key `form:<response_id>` và cập nhật local. Nếu status `NOT_FOUND` và row cũ hơn `enqueue-timeout-seconds` → `FAILED` `CROSS_PLUGIN_WRITE_NOT_ENQUEUED`.
8. `entity_write_status` chỉ chuyển `PENDING → OK|FAILED`; ack trùng không đổi; `OK` không bị hạ về `FAILED`; `FAILED` không tự lên `OK` (theo **M-12 Phương án B**, `CONF-S21-001` 1.3 A1; không thêm `LATE_APPLIED`). Trường hợp ngoại lệ cực hiếm ack muộn > 1800s được xử lý bằng ops replay có kiểm soát (§16.11).

Mode:

| Mode | Hành vi |
| :--- | :--- |
| `OUTBOX` (mặc định) | Insert response trước, command plane; không gọi `EntityWriteProxyClient` |
| `PROXY` (rollback) | Giữ hành vi cũ: gọi `EntityWriteProxyClient` trước insert, status `OK/FAILED/SKIPPED`; không tạo event; chỉ dùng khi `entity-write-proxy-retired=false`. Để rollback chạy ở SaaS, `EntityWriteProxyClient` phải lấy `TenantContext.serviceToken()` (không dùng token tĩnh/fanout); nếu code hiện chỉ đọc config tĩnh, sửa nhỏ trong TASK-621 |

Trong `OUTBOX`, `FormResponseService` **không còn dependency/gọi `EntityWriteProxyClient`**; class/config chỉ còn cho mode `PROXY` đến khi `entity-write-proxy-retired=true` và TASK-609 xóa code.

### 16.4. Target consumer/dispatch

`CrossPluginWriteConsumerService` là dispatcher duy nhất; plugin target **không** tự consume Kafka và **không** gọi ngược Core trong background (tránh thiếu service token):

| Trường hợp | Hành vi |
| :--- | :--- |
| In-process (`SINGLE_COMPANY`, on-prem, test) và có bean `CrossPluginWriteTargetHandler` cho target | Gọi handler trong transaction tenant; handler validate dispatch scope (chỉ Core dispatcher gọi), producer/field theo manifest, entity thuộc plugin, dedupe theo `event_id`, ghi schema plugin, trả aggregate id; thành công → `appliedFromEvent`, lỗi `CrossPluginWriteException` → retry/failed theo `retryable` |
| SaaS container (Core không có bean plugin) | Core gọi `POST /api/v1/{targetPlugin}/internal-entity-write` qua **`PluginRuntimeGatewayService.forwardInternalCommand`** với dispatch token Core mint (`aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, tenant/target/event); body là envelope request; target tự validate/ghi schema và trả 2xx + `aggregate_id` hoặc lỗi 4xx/5xx |
| Request từ gateway công khai/in-process gate tới path `internal-entity-write` | **Luôn bị chặn** 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` trước khi forward/rewrite; không mint dispatch token, không ghi target/outbox; audit DENY ở Core |
| In-process nhưng target chưa có handler | Terminal failure `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE`; **không** gọi HTTP (in-process không có base URL container); cần handler bean hoặc chuyển target sang endpoint |
| Không có handler, target không `ACTIVE`, endpoint 404/405, hoặc entity không đăng ký | Terminal failure: ghi `form.entity.write.failed` (`CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE`/`_TARGET_NOT_FOUND`), DLQ/audit; không retry vô hạn |
| Target applier 2xx | `appliedFromEvent` với aggregate id; audit `APPLIED` |
| Target applier 400/403/404/409/422 | `failedFromEvent` với `error_code` target; không retry |
| Target applier 408/429/5xx/timeout | Retry/backoff theo `event_consumer_retry`; quá `max-attempts` → DLQ + `failedFromEvent` |
| Target applier 2xx nhưng response mất | Retry; target inbox trả lại aggregate id; không ghi trùng |

#### 16.4.1. Bảo vệ target applier — dispatch-only (M-10)

| Lớp | Quy định bắt buộc |
| :--- | :--- |
| Path công khai (**S-35**) | `internal-entity-write` và `internal/entity-write` là **dispatch-only / forbidden trên public gate**. Cả `PluginRuntimeGatewayResource`/`PluginRuntimeGatewayService.forward` và `PluginInProcessGateFilter` dùng chung `PluginInternalCommandPaths.isForbidden(pluginKey, rest)` (chuẩn hóa slash, percent-decode, từ chối `.`/`..`/double-slash/bad `%XX`, chặn segment `internal-entity-write` và prefix `internal/entity-write`). **Thứ tự bắt buộc trong `PluginInProcessGateFilter`:** (1) parse `/api/v1/plugins/runtime/{pluginKey}/...`; (2) validate `pluginKey`; (3) chạy `isForbidden(pluginKey, rest)` **TRƯỚC** nhánh public static-asset (`!rest.startsWith("api/") && !rest.startsWith("internal/")`) → trả ngay `403 PLUGIN_RUNTIME_PATH_FORBIDDEN`, không bypass qua asset public, không forward/rewrite; (4) xác thực request; (5) trong `fromServiceToken()`, mọi service JWT có `aud` chứa `plugin-dispatch` hoặc `dispatch_scope != null` trên các path thông thường phải bị từ chối `401 UNAUTHORIZED` (không để lọt token dispatch sang data/runtime API). |
| Đường Core | Chỉ `CrossPluginWriteTargetDispatcher` gọi `PluginRuntimeGatewayService.forwardInternalCommand(...)`; method này không nhận token/identity từ caller, tự mint dispatch token và không gửi header `X-User-*`. Public `forward(...)` không bao giờ gọi được path dispatch-only. |
| Dispatch token | `JwtTokenService.generatePluginDispatchToken(tenantId, targetPlugin, requestEventId, ttl)` phát JWT ký Core với: `type=PLUGIN_SERVICE`, `sub=core:cross-plugin-dispatcher`, `tenant_id`, `plugin_key=<target>`, `scope=TENANT`, `aud=plugin-dispatch` (khác `aud=plugin-data`), `dispatch_scope=CROSS_PLUGIN_WRITE`, `event_id`, `jti`, `exp` ≤ 60s. Không tái sử dụng token data-plane/runtime. |
| Target validate | Target applier chỉ nhận `X-Plugin-Service-Token`; bắt buộc verify **chữ ký** bằng public key/JWKS Core (cấu hình `mp.jwt.verify.publickey.location`/JWKS; thiếu cấu hình → fail-closed khi bật endpoint). Sau đó kiểm `type`, `aud=plugin-dispatch`, `dispatch_scope`, `tenant_id`, `plugin_key`/path/body khớp, `event_id`/`exp`; user context phải rỗng (không có `Authorization` user, `X-User-Id` rỗng). Thiếu/sai → 401 `CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED` hoặc 403 `CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN`, không ghi inbox/nghiệp vụ. |
| In-process | Không có HTTP path: chỉ bean `CrossPluginWriteTargetHandler` do `CrossPluginWriteConsumerService` gọi trong tiến trình Core. Gate từ chối path applier cho mọi caller bên ngoài; handler không đọc `X-Plugin-Service-Token` từ request. |
| Network | Deployment phải cô lập: plugin container không publish port ra ngoài; K8s NetworkPolicy chỉ cho Core backend (label Core) vào cổng 8080; ingress/public route không map `/internal-entity-write`. Ghi trong deployment guide/runbook (owner PM/DevOps). |
| Test âm | T21-13/V-API-39: user Bearer, plugin runtime token, service token thường (aud `plugin-data`) qua gateway → 403, không target write/outbox; direct target call thiếu dispatch token → 401/403; dispatch token sai tenant/target/aud/scope/hết hạn → 401/403; token Core hợp lệ → 200 một lần. Không tuyên bố Pass nếu chỉ test in-process trực tiếp. |

#### 16.4.2. Ủy quyền producer/field — M-11

| Lớp | Quy định |
| :--- | :--- |
| Nguồn allowlist | Manifest target (`plugin.json`) thêm block tùy chọn `cross_plugin_writes[]`, mỗi entry: `producer` (plugin key), `entity` (entity trong `entities[]`, `TENANT`), `fields[]` (subset field public của entity, không `*`/`tenant_id`/field lạ), `version=1.0`, `purpose`. Không có block → **deny mọi cross-plugin write** (fail-closed). |
| Core enqueue | `CrossPluginWriteService.request` sau bước auth/target registry gọi `CrossPluginWriteAuthorizationService.authorize(producer, targetPlugin, targetEntity, record)`: load manifest target theo version `tenant_plugins.installed_version`; tìm entry `(producer, entity)`; record key phải ⊆ `fields`, không rỗng, không `tenant_id`; thiếu entry → 403 `CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN`; field sai → 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`; không tạo outbox/settlement, audit DENY `REQUEST_DENIED` reason `PRODUCER_NOT_ALLOWED`/`FIELD_NOT_ALLOWED` (chỉ tên field, không value/PII). |
| Target applier | Re-validate lần hai: producer trong envelope phải có entry `cross_plugin_writes` cho `target_entity`; mọi field trong `record` phải nằm trong `fields`; field lạ/`tenant_id` → 403 `CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN`/`_TARGET_FIELD_FORBIDDEN`, rollback toàn bộ, không ghi inbox/nghiệp vụ. Không silent-skip field lạ. |
| Nguồn target | Target dùng allowlist biên dịch từ manifest (classpath `META-INF/openerp/plugin-manifests/<plugin>.json` hoặc hằng sinh tự động); build test bắt buộc so khớp tuyệt đối với `plugin.json` `cross_plugin_writes` để không lệch nguồn. Core manifest đã publish là nguồn kiểm soát chính; target là defense-in-depth. |
| Rollout | Publish manifest employee/catalog (và target khác có mapping) chứa `cross_plugin_writes` **trước** khi bật form `OUTBOX`; nếu chưa publish, write trả 403 và form ghi `FAILED` (không mất response). |
| Test âm | T21-14/V-API-40: producer khác form/plugin không khai báo → 403; field ngoài allowlist (ví dụ `national_id` chưa khai báo) → 403; target entity thuộc plugin khác/không TENANT → 403/404; không outbox/settlement/inbox; audit DENY; target không ghi một row nào. |

**Ví dụ khai báo manifest target (schema 2.1, block tùy chọn — không có block = deny mặc định):**

```json
"cross_plugin_writes": [
  {
    "producer": "form",
    "entity": "Employee",
    "fields": ["employee_code", "full_name", "work_email"],
    "version": "1.0",
    "purpose": "form_employee_onboarding"
  }
]
```

- `fields` phải là subset field public của `entities[].fields` của chính target, không `*`, không `tenant_id`, không field lạ; baseline ban đầu đúng bằng tập field applier hiện hành (`CrossPluginEntityWriteService.APPLIERS` cho employee); business owner/PM chốt danh sách cuối.
- `version` hiện `1.0`; thay đổi field là additive nếu thêm field mới nhưng phải publish manifest mới trước khi dùng; không silent mở rộng.
- `producer` là plugin key; một target entity có thể có nhiều entry cho nhiều producer, nhưng unique `(producer, entity)`.

**Vì sao Core gọi target thay vì plugin tự consume Kafka:** plugin runtime hiện không inject Kafka bootstrap/credential và không có service token cho background; target tự consume Kafka sẽ không settle được ack qua BUG-326. Core gọi endpoint nội bộ của target bằng service identity do Core mint là control-plane command, không phải plugin→plugin REST; target vẫn là chủ thể validate/ghi dữ liệu của mình. Khi plugin runtime có Kafka client + service identity cho background (ADR riêng), có thể chuyển sang consumer riêng mà không đổi envelope.

**Tuân thủ ranh giới:** caller của applier là Core qua `forwardInternalCommand`, cùng kênh Core→plugin đã dùng cho Event Hub/runtime gateway; **không** có plugin form gọi REST target, không có target gọi REST plugin khác, không ghi chéo schema. Target applier chỉ nhận dispatch token Core mint cho đúng tenant/target/event; endpoint dispatch-only không public và không route qua gateway. Endpoint này **không** tái sử dụng `InternalEntityWriteProxyResource` (đã retirement) và không phải proxy dữ liệu: Core không dựng SQL/không ghi schema target, target tự validate/ghi; chỉ command đã có event được giao.

**Transaction và checkpoint (S-31):** không giữ transaction DB Core trong lúc chờ HTTP target (timeout 10s). Luồng: transaction ngắn claim event + lease retry (`event_consumer_retry.next_attempt_at` với `FOR UPDATE SKIP LOCKED`) → gọi target ngoài transaction → transaction tenant mới ghi settlement/checkpoint hoặc retry state. `event_consumer_checkpoint` **chỉ được ghi sau khi target apply + settlement thành công** (như code hiện hành); “claim” ở đây là lease retry, **không** phải checkpoint. Checkpoint trước apply là cấm vì redelivery sẽ no-op và mất event. In-process handler chạy trong transaction tenant hiện hữu; lỗi được ghi retry transaction riêng. Mục tiêu: không giữ lock `event_outbox`/`event_consumer_retry` qua network I/O.

**Quan hệ với endpoint `/applied`/`/failed`:** hai endpoint §3.1 vẫn giữ cho consumer/target gọi trực tiếp (ví dụ test, target tự consume). Dispatcher TASK-621 dùng kết quả HTTP applier để gọi `appliedFromEvent`/`failedFromEvent`, không yêu cầu target gọi lại Core. Settlement unique bảo đảm nếu cả hai đường cùng settle thì chỉ một thắng; semantics duplicate theo §16.5/M-13.

**Hợp đồng target applier:** xem [DES-API-S21-001 §3.3](../api/01_DES-API-S21-001_plugin_connection_contract.md). Target phải idempotent theo `event_id`; bảng inbox `plg_<plugin>_cross_plugin_inbox` trong schema target, ghi cùng transaction với nghiệp vụ (DDL tại [DES-DB-S21-001 §10.7](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md)).

### 16.5. Idempotency, retry, DLQ, timeout

| Cơ chế | Thiết kế |
| :--- | :--- |
| Producer idempotency | Key `form:<response_id>` globally unique; `event_outbox.idempotency_key` unique; cùng key + cùng request → trả event cũ; khác request → 409; không dùng raw submit key (tránh trùng cross-tenant) |
| Event identity | `event_id` = `event_outbox.id` = payload `event_id` = Kafka header `event_id` = consumer checkpoint |
| Consumer idempotency | `event_consumer_checkpoint(consumer_group, event_id)`; group `cross-plugin-write-<target>`; duplicate → no-op; checkpoint chỉ sau apply+settlement (S-31) |
| Target idempotency | Inbox `(event_id)` + `(tenant_id, idempotency_key)` trong schema target; insert cùng transaction nghiệp vụ; duplicate trả aggregate id; producer/field phải pass M-11 trước khi insert |
| Settlement uniqueness | Một settlement cho mỗi request (applied/failed); unique partial index + service check. **Cùng loại** lặp (applied lặp/applied) → **200 `CROSS_PLUGIN_WRITE_DUPLICATE`**, `created=false`, không ghi thêm; **khác loại** (applied sau failed hoặc ngược lại) → **409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`**, không đổi trạng thái; unique race 23505 phải reload settlement rồi map đúng same/different type; audit `SETTLE_DUPLICATE`/conflict; xem DES-DB §10.6 |
| Retry producer | Outbox relay: attempts/backoff/`max-attempts`; quá hạn → `event_outbox.status=DLQ`, publish `openerp.events.dlq` |
| Retry consumer | `event_consumer_retry` (RETRY/DLQ) cho target applier 5xx/timeout; backoff lũy thừa; lease `next_attempt_at`; `retryDue`; giá trị tại §13.3 (S-28) |
| DLQ | Kafka `openerp.events.dlq` cho outbox; `event_consumer_retry.status=DLQ` + audit `DLQ` cho applier; replay có kiểm soát, không tự động; consumer DLQ settle `failed` với `error_code` target |
| Timeout ack | `CrossPluginWriteAckTimeoutJob` quét request `PENDING`/`PUBLISHED`/`DLQ` quá `ack-timeout-seconds` chưa có settlement → `failedFromEvent`; chọn mã theo trạng thái request: **`DLQ` → `CROSS_PLUGIN_WRITE_OUTBOX_DLQ`**, còn lại → `CROSS_PLUGIN_WRITE_ACK_TIMEOUT`; audit + metric; idempotent theo settlement unique. `ack-timeout` phải > ngân sách retry (§13.3/S-28) |
| Ack trùng | Settlement dedupe + form update điều kiện `PENDING`; cùng loại → 200 duplicate; khác loại → 409 conflict; không đổi trạng thái |
| Late settlement | Settlement **cùng loại** đến sau timeout → 200 `_DUPLICATE` (no-op); **khác loại** → 409 `_ALREADY_SETTLED`; form giữ `FAILED` — late-success thực sự là **M-12 blocker chưa duyệt** (§16.11), không tự reconcile |

- **Quét timeout xuyên tenant:** job chạy `TenantJpaContext.withPlatformContext` + `SET LOCAL ROLE openerp_outbox_relay` để chọn request due (như `OutboxRelayService`/`CrossPluginWriteRetryJob`); sau đó mở transaction `TenantJpaContext.withTenant(event.tenantId)` và settle bằng `openerp_app`. Không assume được relay role → fail-closed pass (0 row), metric/alert; không quét bằng owner/superuser. Mỗi row settle idempotent theo unique index.
- **Không log payload:** job/status/audit chỉ dùng event id/tenant/target/status/error_code; không đưa `record` vào log hay DLQ reason.

### 16.6. Đồng bộ `entity_write_status`

Core là nguồn sự thật của trạng thái settlement; form cập nhật cache local khi đọc:

**Bảng mapping xác định (S-29):**

| Request row (`event_outbox` của `form.entity.write.requested`) | Settlement row (applied/failed) | API status | `error_code` | Form `entity_write_status` |
| :--- | :--- | :--- | :--- | :--- |
| Không có row (chưa enqueue hoặc purge) | — | `NOT_FOUND` | `null` | `PENDING` trong TTL; `FAILED` `CROSS_PLUGIN_WRITE_NOT_ENQUEUED` sau `enqueue-timeout` |
| `PENDING` | Không có | `PENDING` | `null` | `PENDING` |
| `PUBLISHED` | Không có | `PENDING` | `null` | `PENDING` |
| `DLQ` | Không có | `FAILED` | `CROSS_PLUGIN_WRITE_OUTBOX_DLQ` | `FAILED` |
| Bất kỳ | `form.entity.write.applied` | `APPLIED` | `null` | `OK` |
| Bất kỳ | `form.entity.write.failed` | `FAILED` | `error_code` trong payload (`ACK_TIMEOUT`, `OUTBOX_DLQ`, mã target) | `FAILED` |
| Row đã purge | Settlement còn (nếu retention lệch) | `APPLIED`/`FAILED` theo settlement | theo settlement | `OK`/`FAILED` |

- **Thứ tự ưu tiên:** settlement thắng request row; nếu chưa có settlement, request row `DLQ` → `FAILED` `OUTBOX_DLQ` (DLQ thắng `ACK_TIMEOUT`); timeout job cũng chọn `OUTBOX_DLQ` khi request đã DLQ và settle sau đó, nên không có hai mã khác nhau cho cùng trạng thái. Nếu consumer DLQ đã ghi `failed` với mã target thì settlement đó thắng.
- **Query xác định:** (1) request = `event_outbox` theo `tenant_id` + `idempotency_key` + `event_type='form.entity.write.requested'`, payload `producer` = plugin JWT; (2) settlement = `event_outbox` theo `tenant_id` + `aggregate_id = request.id::text` + `event_type IN ('form.entity.write.applied','form.entity.write.failed')`. Unique index request (`idempotency_key`) và unique partial index settlement (`aggregate_id`) phục vụ hai truy vấn này; không full scan. Tenant GUC set trước query; row tenant/plugin khác trả `NOT_FOUND`.
- API status: [DES-API-S21-001 §3.2](../api/01_DES-API-S21-001_plugin_connection_contract.md); tenant/plugin từ service JWT; chỉ event do chính producer phát. Key là `form:<response_id>`; form parse UUID để update row `id` + `entity_write_status='PENDING'`.
- **Không push callback** (xem dưới): ack đến form qua status API; ack payload vẫn mang `idempotency_key` để đối chiếu nếu có consumer ack sau này.
- Không push callback trong Sprint 21: form không có service token ngoài request; tránh phụ thuộc callback. Hệ quả: row `PENDING` chỉ đổi khi có lượt đọc/submit lại; ghi residual §16.10.
- Nếu status API lỗi transport/5xx/503: giữ `PENDING`, tăng metric/alert, không làm fail lượt đọc response; lần đọc sau refresh lại. Không đánh `FAILED` chỉ vì status API tạm lỗi.
- Timeout job cập nhật settlement Core; form thấy `FAILED` ở lượt đọc kế tiếp. Late applied sau `FAILED` **không** tự đổi form sang `OK` — M-12 blocker §16.11.

### 16.7. Feature flag và rollback

| Cờ | Mặc định | Tác dụng |
| :--- | :--- | :--- |
| `form.entity-write.mode` (plugin) | `OUTBOX` | `PROXY` rollback tạm; đổi không cần migration |
| `openerp.cross-plugin-write.enabled` | `true` | Tắt enqueue/settle → 503; không tạo event giả |
| `openerp.cross-plugin-write.kafka-consumer.enabled` | `true` ở deployment có Kafka | Bắt buộc cho dispatch/settlement; thiếu → event nằm PENDING, timeout đánh FAILED |
| `openerp.plugin.data.entity-write-proxy-retired` | `false` | Giữ false đến khi QA evidence; form `GATEWAY` vẫn gọi proxy khi rollback |
| `openerp.plugin.db.direct-enabled` | `false` | Không đổi bởi TASK-621 |

Rollback:

1. Đặt `FORM_ENTITY_WRITE_MODE=PROXY`, restart/redeploy form; form gọi lại proxy cho mapping mới.
2. Giữ `entity-write-proxy-retired=false` và không xóa `EntityWriteProxyClient`/endpoint proxy.
3. Event đã enqueue vẫn được target xử lý; không xóa `event_outbox`/`event_consumer_retry`; form status của response cũ refresh theo status API hoặc giữ nguyên nếu không đọc.
4. Chỉ bật `entity-write-proxy-retired=true` sau khi form `OUTBOX` + target consumer + QA E2E pass và không còn Critical/High.
5. Nếu tắt Core cross-plugin write: đặt `enabled=false`; form `OUTBOX` nhận 503 → `FAILED` (không tạo event); rollback form `PROXY`.
6. **S-30 (`CONF-S21-001` 1.3 A3 — Closed in design):** để drill rollback `T21-08` (`FORM_ENTITY_WRITE_MODE=PROXY`, `entity-write-proxy-retired=false`) chạy thông suốt đầu-cuối trong Sprint 21 trước P4, target plugin (`employee`, `catalog`) cài đặt handler legacy `POST /api/v1/internal/entity-write` nhận payload `{ entity_name, record, idempotency_key }` từ Core `InternalEntityWriteProxyResource`. Handler này dùng chung `plg_<plugin>_cross_plugin_inbox` (idempotent theo `(tenant_id, idempotency_key)`) và M-11 validator nên không ghi trùng nếu chuyển đổi qua lại `PROXY <-> OUTBOX`; bị public/in-process gate chặn hoàn toàn từ bên ngoài (`403`); tự động trả `410 ENTITY_WRITE_PROXY_RETIRED` khi `entity-write-proxy-retired=true` và xóa hẳn sau P4.

### 16.8. Failure modes

| Tình huống | Kết quả | Trạng thái form |
| :--- | :--- | :--- |
| Mapping không có | Không event | `SKIPPED` |
| Mapping target mismatch | Không event, lỗi `MAPPING_TARGET_MISMATCH` | `FAILED` |
| Producer/field không được phép (M-11) | Không event; 403 `_PRODUCER_FORBIDDEN`/`_FIELD_FORBIDDEN`; audit DENY | `FAILED` (không retry) |
| Gateway/gate gọi path dispatch-only (M-10) | 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; không forward/rewrite/write | Không liên quan form |
| Dispatch token thiếu/sai aud/scope/tenant/target | 401/403 target; không ghi inbox/nghiệp vụ; Core retry/failed theo classification | `FAILED` sau DLQ |
| Service token thiếu/hết hạn | Không enqueue; 401 | `FAILED`/`PENDING` theo retry |
| Core disabled/outbox disabled | 503, không event | `FAILED` hoặc `PENDING` nếu retry; rollback `PROXY` |
| Target không registered/không TENANT | 404/400, không event | `FAILED` |
| Target không active/không handler/404 | Failed settlement + DLQ | `FAILED` khi đọc status |
| Target 422 validation | Failed settlement, không retry | `FAILED` |
| Target 5xx/timeout | Retry → DLQ → failed settlement | `FAILED` sau DLQ |
| Không có ack trong TTL | Timeout failed settlement (`ACK_TIMEOUT`); request DLQ → `OUTBOX_DLQ` | `FAILED` khi đọc status |
| Duplicate submit | Trả response cũ; retry enqueue nếu `PENDING` | Không đổi |
| Duplicate event/ack cùng loại | 200 `_DUPLICATE`, no-op | Không đổi |
| Settlement khác loại | 409 `_ALREADY_SETTLED`, audit conflict, không ghi đè | Không đổi (M-12 §16.11) |
| Tenant mismatch payload/header | Fail-closed 403/400, audit | `FAILED`/không event |
| Row `event_outbox` hết retention | Status `NOT_FOUND` | `FAILED` sau TTL (nếu chưa terminal) |

### 16.9. Test matrix (PostgreSQL/Redis/Kafka thật)

**Truy vết AC → thiết kế → item → QA:**

| AC | Thiết kế | Item dự kiến | QA |
| :--- | :--- | :--- | :--- |
| AC-S21-13 (form producer, event/outbox, không proxy) | §16.1–§16.3, §16.7 | TASK-621 (plugin form) | T21-01/02/08/09 |
| AC-S21-13 (target consumer, applied/failed) | §16.4, DES-API §3.3 | TASK-621 companion Core + item target plugin | T21-03/04/05/11/13/14 |
| AC-S21-13 (idempotent/retry/DLQ/timeout) | §16.5, DES-DB §10.6 | Core companion | T21-02/04/06/12 |
| AC-S21-13 (tenant isolation) | §16.3/§16.6 | Cả hai | T21-07 |
| AC-S21-13 (atomicity wording) | §16.2/§16.10 | **Đã quyết định:** CONF-S21-001 1.2 (2026-12-09) | Không tuyên bố Pass; residual đã duyệt; M-12 tách riêng |
| AC-S21-13 (M-10/M-11 security) | §16.4.1/§16.4.2, DES-API §3.3 | TASK-622/623 | T21-13/14 |
| AC-S21-13 (M-12 Phương án B — `CONF 1.3` A1) | §16.11 | **Đã chốt:** `CONF-S21-001` 1.3 (2026-12-12) | T21-15 kiểm tra budget, không auto `FAILED -> OK`, ops replay kiểm inbox + audit + alert, narrow residual `R-S21-19` |

| Mã | Kịch bản | Môi trường | Kỳ vọng |
| :--- | :--- | :--- | :--- |
| T21-01 | Form submit mapping, happy path | PG16 + Redis + Kafka; form + target handler in-process | Response `PENDING` → target row một lần → status `OK`; audit/outbox đúng tenant |
| T21-02 | Duplicate submit/event/redelivery | Kafka redelivery + submit lại cùng key + ack lặp | Một response, một event, một target row; checkpoint chỉ sau apply; status không đổi; cùng loại ack → 200 `_DUPLICATE` |
| T21-03 | Target lỗi validation | Target handler 422 | `FAILED`, `error_code` target; không retry; DLQ theo policy |
| T21-04 | Target 5xx/timeout | Target handler/HTTP lỗi tạm | Retry/backoff đúng §13.3; quá max → DLQ + `FAILED`; không ghi trùng; đo ngân sách < `ack-timeout` |
| T21-05 | Không handler/không active | Target không có bean/endpoint | Failed settlement `TARGET_UNAVAILABLE`; form `FAILED`; không treo |
| T21-06 | Timeout ack | Request không settlement quá TTL | `ACK_TIMEOUT` (hoặc `OUTBOX_DLQ` nếu request DLQ); một settlement; form `FAILED`; không settle trước khi hết retry |
| T21-07 | Tenant A/B | Hai tenant cùng raw submit key | Key cross-plugin `form:<response_id>` khác nhau; hai event/response riêng; status A không thấy B; audit đúng tenant |
| T21-08 | Proxy rollback (`S-30`) | `form.entity-write.mode=PROXY`, `entity-write-proxy-retired=false`, target legacy active | Proxy forward tới target `POST /api/v1/internal/entity-write` (`employee`/`catalog`), ghi một lần qua inbox idempotent + validate M-11, không outbox; bật `entity-write-proxy-retired=true` → proxy & target handler trả `410 ENTITY_WRITE_PROXY_RETIRED`. |
| T21-09 | PII/log/at-rest | Submit record có PII; scan log + role DB + metadata | Log/audit/metric không chứa record/answers/token; outbox chỉ mapped fields; role plugin không đọc payload; retention purge được chứng minh (S-32) |
| T21-10 | Status API | Poll PENDING/APPLIED/FAILED/NOT_FOUND + DLQ không settlement | Đúng mapping S-29, đúng 4 khuôn mẫu, không lộ event tenant khác, không trả record |
| T21-11 | SaaS target applier (E2E 3 container) | Docker compose `openerp-net`: `Core` + `form` container + `employee`/`catalog` container + PG16/Redis/Kafka | Dispatch token Core (`aud=plugin-dispatch`, `exp<=60s`) → target container `POST /api/v1/{target}/internal-entity-write` trả 2xx `applied`; 4xx `failed`; 5xx retry; form cập nhật `OK`; 0 REST plugin→plugin. |
| T21-12 | DLQ topic thật | Kafka `openerp.events.dlq` | Message có `dlq_reason`, event_id/tenant; replay có kiểm soát; DLQ + timeout không tạo hai settlement |
| T21-13 | M-10 negative exposure | Gateway công khai + in-process gate; user/runtime/service token thường | Path `internal-entity-write` → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; không forward/rewrite/write; dispatch token hợp lệ mới pass |
| T21-14 | M-11 producer/field authorization | Producer lạ; field ngoài manifest; entity sai plugin/không TENANT | 403/404 đúng mã; không outbox/settlement/inbox; audit DENY; target không ghi row |
| T21-15 | M-12 Phương án B (`CONF 1.3` A1) | PG16 + Redis + Kafka; ack sau TTL 1800s | Budget retry/DLQ (~1055s) < `ack-timeout` (1800s); ack muộn không tự đổi `FAILED -> OK`; ops replay kiểm `plg_<plugin>_cross_plugin_inbox` không ghi trùng, ghi audit + alert; ghi residual `R-S21-19` vào TR. |

### 16.10. Điều kiện môi trường, Blocked và residual (không hạ AC)

**Điều kiện môi trường tối thiểu để test/rollout:**

- PostgreSQL 16.16 + Redis + Kafka broker thật; không H2/in-memory.
- Core: `openerp.outbox.enabled=true`, transport `kafka`, `openerp.cross-plugin-write.enabled=true`, `openerp.cross-plugin-write.kafka-consumer.enabled=true`; migration `V11.0.0…V11.0.4` (DES-DB §10.3) đã apply, gồm `event_outbox`/`event_consumer_retry`/settlement unique.
- Form: migration `V1.1.0` applied; `form.entity-write.mode=OUTBOX`; gateway/runtime mint `PLUGIN_SERVICE` JWT; form plugin `ACTIVE` cho tenant.
- Target: plugin `ACTIVE`, entity đăng ký `TENANT`, migration inbox applied, handler bean (in-process) hoặc endpoint (SaaS) deployed; manifest target có `cross_plugin_writes` entry cho producer form/entity tương ứng.
- Core dispatch-only: gateway + in-process gate denylist đã deploy; target applier verify dispatch token `aud=plugin-dispatch`; deployment network policy chỉ Core → target.
- Proxy retirement: `openerp.plugin.data.entity-write-proxy-retired=false` đến khi có evidence; `openerp.plugin.db.direct-enabled` không bắt buộc cho TASK-621.

1. **Atomicity AC-S21-13 (đã duyệt 2026-12-09, CONF-S21-001 1.2):** người dùng đã duyệt residual `response-first + enqueue idempotent + status/read-repair` tại DES-ARCH 0.9 §16.10; **không tuyên bố atomic tuyệt đối**. Điều kiện QA: nếu mất event/không read-repair được thì vẫn **Fail**, không dùng residual để bỏ qua. **M-12 late-success là residual mới, chưa duyệt** — xem §16.11, không gộp vào mục này.
2. **Form `DIRECT`:** thiết kế này chạy ở `GATEWAY`; khi form chuyển `DIRECT`, response insert/update phải chuyển sang `PluginDbClient` SQL/ORM (TASK-611). Chưa có credential/control plane runtime → `Blocked`.
3. **Target applier code:** employee/catalog chưa có handler/endpoint/inbox. Cần item target plugin; trước đó mapping target đó trả `TARGET_UNAVAILABLE`.
4. **SaaS target:** cần target container endpoint `/internal-entity-write` + deploy; nếu chưa có, test T21-11 chưa chạy được. Không dùng Kafka consumer plugin vì thiếu Kafka bootstrap/service token background.
5. **Status/retention:** `event_outbox` retention phải phủ cửa sổ status 168 giờ; nếu purge sớm, status `NOT_FOUND` → form `FAILED` sau TTL. Retention chốt ở `TP-S21-001`; PII at-rest theo DES-DB §10.8/S-32.
6. **Push ack:** không có; nếu yêu cầu cập nhật form row ngay cả khi không đọc, cần item callback/Event Hub riêng (không thuộc TASK-621).
7. **UI `PENDING`:** form web model/badge phải thêm `PENDING` và i18n label; nếu không, UI hiển thị raw enum (debt i18n). Thay đổi additive, không phải màn hình mới.
8. **Late success sau timeout (`M-12` Phương án B — `CONF-S21-001` 1.3 A1):** người dùng đã chốt Phương án B (2026-12-12) — giữ `ack-timeout` 1800s > retry/DLQ ~1055s, không auto `FAILED -> OK`, không thêm `LATE_APPLIED`; xử lý ngoại lệ qua ops replay có kiểm soát + audit + alert, chấp nhận narrow residual (`R-S21-19`).
9. **Core dispatcher/status/timeout code:** TASK-621 plugin item không tự sửa backend eventhub; cần item Core companion để thay nhánh `no-core-handler` SKIPPED bằng HTTP target applier, thêm status API, timeout job và settlement unique. Nếu PM không mở item Core, form producer có thể code nhưng E2E form→target vẫn **Blocked**; không tuyên bố AC-S21-13 Pass.
10. **Proxy rollback end-to-end (`S-30` — đã chốt thiết kế tại `CONF-S21-001` 1.3 A3):** Core proxy forward tới target `POST /api/v1/internal/entity-write`; target plugin (`employee`, `catalog`) cài đặt handler legacy này chỉ kích hoạt khi `openerp.plugin.data.entity-write-proxy-retired=false` (tái sử dụng `plg_<plugin>_cross_plugin_inbox` + M-11 validation để đảm bảo idempotency, trả `410` khi flag bật `true` và xóa sau P4), cho phép `T21-08` chạy đầy đủ cả chiều form lẫn target trong Sprint 21.
11. **M-10 deployment:** gateway/in-process gate denylist và dispatch token là điều kiện rollout TASK-621/622; nếu chưa deploy, form `OUTBOX` có thể enqueue nhưng target call qua gateway sẽ bị chặn (fail-closed) — rollout theo §14 bước 2b.
12. **M-11 manifest rollout:** target manifest `cross_plugin_writes` phải publish trước khi bật form `OUTBOX`; manifest cũ không có block → deny mặc định (fail-closed). Đây là thay đổi additive schema 2.1, không đổi `contract_version` DB.

### 16.11. M-12 — Late-success sau ack-timeout (APPROVED — Phương án B, `CONF-S21-001` 1.3 A1)

> [!IMPORTANT]
> **Đã được người dùng chốt Phương án B tại `CONF-S21-001` 1.3 (2026-12-12).** Thiết kế giữ nguyên 4 trạng thái settlement (`PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`), giữ ràng buộc `uq_event_outbox_cross_plugin_settlement`, **không** thêm `LATE_APPLIED`, và **không** cho form tự động chuyển `FAILED -> OK`. Chấp nhận narrow residual risk (`SOL-S21-001` `R-S21-19`) kèm quy trình **ops replay có kiểm soát**.

**Bất biến & cấu hình bắt buộc:**

1. **Ngân sách retry < `ack-timeout`:** startup check bắt buộc `ack-timeout-seconds` (mặc định `1800s`) >= `max_attempts * target_dispatch_timeout_seconds + sum_backoff + retry_lease_seconds + margin` (~`1055s`, margin >= `700s`). Do đó mọi transient timeout/response mất trong retry + DLQ đều kết thúc **trước** khi `CrossPluginWriteAckTimeoutJob` settle `ACK_TIMEOUT`.
2. **Không tự động lật trạng thái:** nếu bất kỳ ack nào đến sau `ACK_TIMEOUT`/`FAILED` (ví dụ network partition/Kafka stall quá 1800s), settlement endpoint vẫn trả `409 CROSS_PLUGIN_WRITE_ALREADY_SETTLED` và form vẫn giữ `FAILED` (tránh race condition chuyển trạng thái ngược ngoài transaction).
3. **Quy trình ops replay có kiểm soát (chủ sở hữu: Platform Ops + Target Plugin Owner):**
   - **Bước 1 (Phát hiện):** `CrossPluginWriteAckTimeoutJob` (hoặc DLQ metric) bắn alert `CrossPluginWriteAckTimeout` + ghi `plugin_operation_logs` (`operation=CROSS_PLUGIN_WRITE`, `step=ACK_TIMEOUT`, `result=FAILED`, `event_id`, `idempotency_key`, `tenant_id`, `target_plugin`).
   - **Bước 2 (Đối chiếu inbox idempotency):** Ops/Admin dùng CLI/endpoint nội bộ vận hành kiểm tra `plg_<target>_cross_plugin_inbox` theo `event_id` (hoặc `(tenant_id, idempotency_key)`):
     - Nếu **đã có row inbox** (`target` đã ghi ở lần cuối trước khi timeout): **không** ghi trùng vào bảng target; ops đánh dấu sự cố đã reconcile trong audit vận hành và hướng dẫn tenant/user kiểm tra bản ghi đích (hoặc dùng flow sửa/bù thủ công có audit).
     - Nếu **chưa có row inbox**: ops kích hoạt replay event qua DLQ/`CrossPluginWriteTargetDispatcher` (dùng đúng `event_id` và `idempotency_key` gốc qua `CrossPluginWriteTargetApplier`), đảm bảo target inbox ghi đúng tối đa 1 lần.
   - **Bước 3 (Audit & kiểm chứng):** mọi thao tác ops replay bắt buộc ghi audit `CROSS_PLUGIN_WRITE` (kèm `actor_id`, `trace_id`, `event_id`, kết quả inbox check) và kiểm chứng không phát sinh bản ghi trùng tại `T21-15`/`V-ARCH-45`.

| Phương án | Kết luận (`CONF-S21-001` 1.3) | Điểm chốt |
| :--- | :--- | :--- |
| **A. Reconcile + `LATE_APPLIED`** | Không chọn | Đổi API enum/DB settlement unique; không cần thiết khi đã đảm bảo `ack-timeout` > retry/DLQ budget. |
| **B. `ack-timeout` > retry/DLQ + ops replay có kiểm soát + narrow residual** | **Đã chọn (Approved)** | Giữ contract API/DB 1.0, giảm cửa sổ late-success xuống gần 0, ops replay chống ghi trùng qua target inbox, audit + alert đầy đủ. |
| **C. Không làm gì** | Không chọn | Để mở High không kiểm soát. |

## 17. DIRECT read migration — TASK-625 (2026-12-09)

### 17.1. Quyết định và evidence

**Chọn hướng B — migrate read call-site của 9 plugin sang SQL/ORM qua `PluginDbClient`/`PluginDbSession`; không implement `PluginQueryRegistry` cho production DIRECT.** Quyết định chi tiết và so sánh A/B tại [SOL-S21-001 §8.4](../../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md); mục này chốt phần runtime/thiết kế kỹ thuật.

Evidence hiện hành: local V11 drill (HANDOFF-S21-021) đạt mode API 8/9 nhưng DIRECT read 0/9; `DirectPluginDataAccess` trả 410 `PLUGIN_DATA_PROTOCOL_RETIRED` vì không có `PluginQueryRegistry`; shadow `employee.list`/`catalog.types.visible` fallback gateway ([`S21-021_07_shadow_runtime.log`](../../08_testing/evidence/logs/S21-021_07_shadow_runtime.log)). Đây là lỗi thiếu năng lực direct, không phải lỗi mode API.

### 17.2. Inventory read/write theo plugin

Static inventory 2026-12-09 (parse `plugin.json` + grep literal call-site; **không phải runtime proof**):

| Plugin | Read ID dùng | Write ID dùng | Cross read ID | Manifest read/write |
| :--- | ---: | ---: | ---: | ---: |
| catalog | 42 | 35 | 0 | 46/35 |
| organization | 10 | 11 | 0 | 12/11 |
| in-app-notification | 3 | 7 | 0 | 3/7 |
| employee | 29 | 35 | 0 | 30/35 |
| workflow | 11 | 8 | 0 | 13/11 |
| form | 8 | 7 | 3 | 9/7 |
| attendance | 33 | 33 | 3 | 35/35 |
| document-template | 23 | 27 | 6 | 24/27 |
| office-webapp | 5 | 6 | 0 | 5/6 |
| **Tổng** | **164** | **169** | **12** | **177/174** |

- TASK-625 chỉ xử lý **164 read own-schema + 12 cross read**. 169 write ID thuộc item write migration; không migrate trong TASK-625.
- Inventory phải được Developer xác nhận lại theo endpoint P0 trước khi code; số static có thể thiếu ID sinh động hoặc ID chỉ dùng trong test.

### 17.3. Lý do không chọn `PluginQueryRegistry`

1. SPI `PluginQueryDefinition(sql, parameterOrder, write)` không có count SQL và không giữ row `RETURNING`; `DirectPluginDataAccess.write` trả `rows=[]`. Nhiều call-site dùng `PluginQueryResult.first()` sau write và `totalRows()` để phân trang; registry hiện tại không bảo toàn contract.
2. `PluginQueryCompiler`/`PluginManifest` nằm trong Core, dùng protobuf `Value`; manifest chỉ publish trong Core DB, không có trong jar plugin. Dùng descriptor ở direct runtime phải move/port compiler (~840 dòng) hoặc duplicate — tạo shared contract mới, cần ADR/review bảo mật. Registry static SQL cũng không đủ cho optional filter/search/sort động/`IN` động/`TREE`/`MERGED_LIST`; muốn đúng semantics phải viết binder/compiler hoặc codegen từ Core compiler.
3. Compiler sinh predicate `current_setting('app.tenant_id')::uuid`; direct pool hiện không set GUC. Registry sẽ phải set GUC (trái §6.1/§7) hoặc sửa compiler shared code.
4. Cross-plugin read không thể giải bằng registry: direct role chỉ đọc schema mình + contract view; 12 query cross-plugin vẫn phải viết SQL trên view.
5. ADR-S21-003 §2.2.1 chốt direct dùng SQL/ORM; registry chỉ là SPI chuyển tiếp tùy chọn, không phải kiến trúc đích.

### 17.4. Phạm vi, thứ tự và tranche

| Tranche | Plugin | Cross read kèm theo | Điều kiện vào |
| :--- | :--- | :--- | :--- |
| T1 | catalog, organization, in-app-notification | — (chuẩn bị contract view catalog/organization cho T2/T3) | Credential/binding APPLIED; view producer sẵn sàng |
| T2 | employee, workflow, form | form → catalog | Contract view catalog `TENANT_OR_SYSTEM` + cột descriptor được duyệt |
| T3 | attendance, document-template, office-webapp | attendance → employee/organization; document-template → employee/form/workflow/organization | Contract view employee assignment/profile PII, organization branch/department, form response/file, workflow instance được duyệt |

- Thứ tự gốc theo SOL §8.1; tranche chỉ nhóm để review/QA, không thay dependency kỹ thuật.
- Mỗi plugin "read-migrated" khi toàn bộ read call-site trong inventory P0 của plugin đã chuyển sang facade dual-mode (SQL direct chạy qua `PluginDbClient`/`PluginDbSession`); shadow fallback=0/mismatch=0 cho đúng tập query; query chưa migrate phải liệt kê residual.
- **Full DIRECT production** vẫn blocked cho đến khi: write call-site migrate xong, contract view cross-plugin đầy đủ, bulk/export row limit pass, QA E2E pass. TASK-625 không đóng AC-S21-13.

### 17.5. SDK contract bổ sung

1. **Facade dual-mode (bắt buộc):** bổ sung API SDK để call-site khai báo cặp `queryId` (descriptor cho gateway) + SQL direct. Đề xuất:
   ```java
   record PluginSqlQuery(String sql, String countSql, List<Object> args,
                         List<Object> countArgs, boolean write, boolean returnsRows) {}

   // PluginDataAccess / PluginDataClient
   PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams, boolean primary);
   PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams);
   ```
   - `GATEWAY`: chỉ gateway bằng `queryId` + `gatewayParams`; SQL/args bỏ qua.
   - `SHADOW_READ`: gateway + direct SQL; trả gateway; so sánh hash/count, metric fallback/mismatch.
   - `DIRECT`: chỉ direct SQL qua `PluginDbClient`/`PluginDbSession` với `args`/`countArgs`.
   - Call-site tự build SQL/args theo tham số thực dùng, hỗ trợ `IN` động/optional filter/search/sort mà không cần compiler; cross-plugin schema name build từ tenant id + producer key đã validate.
   - **Cấm** call-site gọi thẳng `PluginDbClient` khi plugin còn `GATEWAY`/`SHADOW_READ`; gọi thẳng sẽ vô hiệu mode/rollback và vi phạm AC-S21-13.
   - Descriptor `queryId` vẫn phải có trong manifest đến P4; TASK-625 không xóa `queries`.
   - Hiện thực: `GatewayPluginDataAccess` bỏ qua SQL, gọi gateway theo `queryId`; `DirectPluginDataAccess` chạy SQL qua `PluginDbClient`; `ShadowPluginDataAccess` chạy cả hai, trả gateway; `PluginDataClient` thêm overload delegate. Method named-query cũ của `DirectPluginDataAccess` vẫn 410.
2. **`PluginDbClient.queryPage(String sql, String countSql, List<Object> args, List<Object> countArgs, RowMapper<T> mapper, boolean primary)`** trả `PageResult<T>(List<T> rows, long totalRows)`. Page + count chạy trên **cùng một connection** (primary nếu trong read-after-write window hoặc `primary=true`), áp `maxRows`/timeout policy. `PluginDbSession` có method tương đương cho transaction.
3. **`PluginDbClient.queryMapsPrimary`/`PluginDbSession.queryMaps`** là đường bắt buộc cho write có `RETURNING` (item write migration). Không dùng `update()` rồi bỏ row.
4. **Normalization parity:** `PluginDbClient.readRow` phải khớp `PluginDataExecutor.plain(Object)`:
   - `Timestamp`/`OffsetDateTime`/`LocalDateTime`/`Instant` → ISO string;
   - `LocalDate`/`Time`/`OffsetTime` → string;
   - `byte[]` → Base64;
   - `Array` → `List<String>`;
   - `PGobject` → `getValue()`;
   - `Number`/`Boolean`/`String` giữ nguyên.
   Thiếu parity → shadow hash mismatch dù dữ liệu đúng.
5. **`DirectPluginDataAccess`** giữ fail-closed 410 cho named query; không thêm fallback gateway trong direct. `PluginQueryRegistry` không có bean production.
6. **Pagination:** giữ semantics gateway `page` 0-based (`offset = page * size`); không tự sửa call-site 1-based trong TASK-625. Count SQL phải cùng predicate/tenant với page SQL.
7. **Parameter/identifier:** value bind qua `PreparedStatement`; identifier cố định trong code; cross-plugin schema name build từ tenant id + producer key đã validate, không lấy từ request.

### 17.6. Tenant isolation, pool và row limit

- Tenant chỉ từ `TenantContext`/`InProcessRequestContext`; không nhận từ body/query/param.
- Pool giữ nguyên per `(tenant, plugin)`; không dùng datasource Core; `PluginDbConnectionManager` đã validate `session_user`/`op_plugin_tenant`.
- Bảng có `tenant_id`: bind predicate từ context là defense-in-depth; schema-per-tenant vẫn là ranh giới chính.
- Cross-plugin chỉ đọc `api_*_v`; view lọc `op_plugin_tenant()`; `TENANT_OR_SYSTEM` phải giữ row hệ thống (`tenant_id IS NULL`) và expose `tenant_id` nếu cần merge — xem DES-DB §7.7.
- Không dựa GUC `app.tenant_id`/`app.current_tenant_id` cho direct read; test tenant A/B, thiếu mapping 0 row.
- Row limit theo policy (`maxRows`); bulk/export phải `pageThrough` hoặc phân trang; không hardcode `size = 100`, không chỉ đọc trang 1.

### 17.7. Cross-plugin contract view dependency

12 cross read ID không được đọc bảng producer. Danh sách gap và view/cột cần bổ sung tại [DES-DB-S21-001 §7.7](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md). Nguyên tắc:

- Chỉ `SELECT` view do `openerp_meta` sở hữu; grant cho role ổn định `<consumer_schema>_app`; không grant bảng gốc.
- View phải trả đúng cột/kiểu mà direct SQL chọn để shadow hash khớp gateway; nếu cột PII chưa được duyệt, query đó ghi `Blocked`, không Pass.
- `TENANT_OR_SYSTEM` view phải gồm row hệ thống; nếu không, direct result thiếu row so với gateway.

### 17.8. Rollout, rollback, migration

| Hạng mục | Quyết định |
| :--- | :--- |
| DB migration | Không có bảng/cột/index/role/RLS mới cho TASK-625; contract view do provisioning Core quản. |
| Code | Read call-site dùng facade dual-mode (`queryId` + SQL); direct engine là `PluginDbClient`/`PluginDbSession`; `PluginDataClient`/gateway giữ cho write và plugin chưa migrate. |
| Shadow | `SHADOW_READ` chạy direct + gateway; fallback/mismatch phải 0 cho read ID đã migrate; gateway result vẫn trả. |
| DIRECT drill | Chỉ read-only; set `DIRECT`, gọi endpoint read đã migrate, rollback `GATEWAY`. Không gọi write trong DIRECT. |
| Rollback | `GATEWAY` hoặc `plugin.data.direct-enabled=false`; đóng pool direct; dữ liệu không đổi; không migrate ngược. |
| Production DIRECT | Chỉ sau write migration + contract view + QA pass; PM cấp item/gate. |

### 17.9. Kiểm chứng bổ sung

| Mã | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| V-ARCH-47 | Shadow read read-ID đã migrate | Direct branch chạy; `fallback=0`, `mismatch=0`; gateway vẫn trả result. |
| V-ARCH-48 | Direct read drill read-only | `DIRECT` + read endpoint trả đúng rows/totalRows/kiểu; rollback `GATEWAY` 200; write không bị gọi. |
| V-ARCH-49 | Count/pagination parity | `totalRows` khớp gateway; `page` 0-based; page/count cùng predicate; không trả `rows.size()` thay total. |
| V-ARCH-50 | Normalization parity | Timestamp/OffsetDateTime/LocalDateTime/LocalDate/Time/byte[]/Array/PGobject cho cùng hash với gateway. |
| V-ARCH-51 | Tenant A/B + cross-plugin view | A không đọc B; view thiếu/khác version fail-closed; base table denied; system row `TENANT_OR_SYSTEM` đúng. |
| V-ARCH-52 | Rollback/regression | `GATEWAY` trả hành vi cũ; không lỗi dữ liệu; audit mode giữ; write vẫn gateway. |
| V-ARCH-53 | Facade dual-mode routing | `GATEWAY`: chỉ gateway, SQL không chạy; `SHADOW_READ`: gateway + direct SQL, trả gateway, fallback/mismatch=0; `DIRECT`: chỉ direct SQL; `GATEWAY` rollback không cần sửa call-site. |

### 17.10. Residual/blocker

1. **Write 169 ID chưa migrate:** DIRECT production 410 ở write; cần item riêng, test `RETURNING`/idempotency. Không tuyên bố full DIRECT.
2. **Facade dual-mode chưa có trong write scope TASK-625:** cần PM cấp/expand item SDK cho `PluginDataAccess`/`PluginDataClient` API `queryId`+SQL; nếu không, `GATEWAY`/`SHADOW_READ`/rollback không giữ được và B phải dừng.
3. **Contract view cross-plugin (`TASK-627` — đã duyệt `CONF-S21-001` 1.3 A2):** 10 contract views + 2 PII allowlists (`TENANT_OR_SYSTEM` catalog, org-structure, workflow, `api_employee_profile_v`, `api_form_response_v`, `api_form_file_v`, `api_employee_assignment_v`) đã chốt tại `ADR-S21-001` 0.9 & `DES-DB-S21-001` 0.12 §7.4/§7.7; không còn `Blocked`.
4. **Bulk/export:** direct row limit và `pageThrough` phải test; không hardcode size.
5. **Pagination 0/1-based:** call-site không đồng nhất; giữ hành vi gateway trong TASK-625, ghi residual.
6. **Test doubles:** plugin test mock `PluginDataClient`; chuyển sang facade/`PluginDbClient` cần PostgreSQL thật/test slice phù hợp, không H2/mock DB cho luồng chính.
7. **Gate:** `M-12` đã chốt Phương án B tại `CONF-S21-001` 1.3 A1; hoàn thiện review tại `REV-S21-001` 1.6 và kiểm chứng QA trong `TR-S21-001`.

## 18. Câu hỏi mở

1. ORM/Hibernate per tenant có nằm trong Sprint 21 hay item sau? Đề xuất JDBC trước, ORM qua `DataSource` per tenant.
2. `pgaudit` có bắt buộc? Đề xuất không; dùng `log_statement='all'` (giá trị hợp lệ) và xử lý residual PII/literal (ADR-002 2.10, D07/S-07): che log sink, retention, QA scan. Nếu có pgaudit, `pgaudit.log='read,write,ddl,role'`; không dùng `mod` cho `pgaudit.log`.
3. `SHADOW_READ` có cần cho write? Không; chỉ read để tránh side effect.
4. Có cần admin UI? DES-UI N/A; API/CLI đủ; backup/restore/health dùng control plane API.
5. **M-06 chốt:** drill DB/schema do DBA/ops pre-provision (hoặc Core owner có `CREATEDB` tạo trước khi cấp `prs_*`); `prs_*` không tạo DB/schema; thiếu → fail-closed.
6. Health report interval/staleness/proof age/retention/proof token TTL cuối cùng do PM/QA chốt trong `TP-S21-001`; giá trị trong DES là mặc định đề xuất (token 300s, min 60/max 900).
7. Backup/restore chạy worker riêng hay job scheduler? Đề xuất job/worker tách request path; Developer chốt khi code.
8. **Atomicity TASK-621 (đã chốt 2026-12-09):** người dùng duyệt `response-first + enqueue idempotent + status/read-repair` tại CONF-S21-001 1.2; không tuyên bố atomic tuyệt đối; QA vẫn Fail nếu mất event/không read-repair được.
9. **Push ack vs poll status:** Sprint 21 chọn poll status khi đọc; nếu cần cập nhật form row ngay cả khi không đọc, mở item callback/Event Hub riêng.
10. **Retention `event_outbox` cho status API:** cần phủ bao lâu (đề xuất 168 giờ) và ai chịu trách nhiệm replay/DLQ; chốt trong `TP-S21-001`.
11. **M-12 Phương án B (đã chốt `CONF-S21-001` 1.3 A1):** áp dụng `ack-timeout` 1800s > retry/DLQ ~1055s + ops replay kiểm `plg_<plugin>_cross_plugin_inbox` + narrow accepted residual `R-S21-19` (§16.11). Không còn blocker chờ quyết định người dùng.
12. **Manifest `cross_plugin_writes` (M-11):** target plugin nào khai báo field nào cho producer form? Baseline là đúng tập field applier hiện hành; business owner/PM chốt danh sách cuối trong manifest trước rollout; không mở `*`.

## 19. Reopen amendment 2026-12-14 — gRPC data plane, stateless scale-out, rollback flag

Nguồn: [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 AC-S21-08/10/13/18/19/20. Các mục 5–18 giữ nguyên cho phần hạ tầng/backup/A1; mục này **thay thế** các luồng data-plane REST/string trước đó.

### 19.1. Data plane gRPC thay REST

| Thành phần | Thiết kế mới | Thay thế cái gì |
| :--- | :--- | :--- |
| Một proto canonical `cross_plugin_v1.proto` (`plugin-sdk`) chứa `CrossPluginCommandService`/`CrossPluginOpsService`/`WorkflowCommandService`/`WorkflowQueryService`/`WorkflowOpsService`/`EmployeeQueryService`/`TenantAdminQueryService`/`ScopeProjectionService`/`DocumentVerifyService`/`NotificationCommandService`/`PluginCrossPluginDataService` + event envelope | Proto typed field-level tại DES-API §20.1, cổng 9090, **mTLS bắt buộc** (`PluginMtlsInterceptor`, `PluginServiceIdentityResolver`), tenant/plugin/trace/idempotency từ metadata đã xác thực; **một** file, không `query_id`, không 3 proto (F-02 giữ nguyên) | 24 REST call-site (13 inbound + 11 outbound) tại ADR-S21-004 mục 4 **+ X1…X13** (F-01): `WorkflowInternalResource`, event receivers employee/attendance/workflow, `InternalPluginTenantsResource`, doctpl verify, `ScopeProjectionResource`, notification/plugin-events, `InternalWorkflowProxyResource`, **X13 catalog fanout**. Grep cả `@Path` lẫn path-string = 0 mới đạt AC-S21-18 |
| `CrossPluginWriteKafkaConsumerJob` + `CrossPluginWriteConsumerService` + inbox `plg_<plugin>_cross_plugin_inbox` | Giữ nguyên, là đường ghi chéo chuẩn; producer ghi outbox trong cùng transaction; A1 `ack-timeout` 1800s + DLQ + ops replay có kiểm soát | Internal Entity Write Proxy/S-30/settlement REST |
| **X13 catalog fanout → Kafka/outbox (bản 0.15, F-01)** | `PluginFanoutService` GET/POST `/internal/system-catalog/{snapshot,sync,tenant-sync}` + receiver `SystemCatalogSyncResource` + trigger `PlatformPluginAdminResource /catalog/fanout`,`/catalog/tenants/{tenantId}/sync` → sự kiện `CatalogSnapshotRequested`/`Published`/`Applied` + `CatalogTenantSyncRequested`/`Applied` trên `openerp.events`; inbox `plg_catalog_catalog_sync_inbox` khóa `(event_id,tenant_id)`, `idempotency_key=(tenant_id,snapshot_version)`; snapshot types/edges + counts + conflicts là typed DTO | 3 path HTTP + `HttpClient` call-site + `X-Plugin-Fanout-Token` (catalog snapshot/counts/conflicts mang business data, không phải control-plane A7) |
| `api_*_v` / `core_read.*` | Đọc DB trực tiếp bằng credential plugin (DB-level read contract), tenant filter `session_user`, audit | Không REST, không gRPC — O-R21-01 |
| Allowlist HTTP | Chỉ `PluginDbConnectionResource`/`PluginDbBackupResource`/`PluginDbHealthResource`/`PluginDbRestoreResource` control plane + `PluginRuntimeGatewayResource` UI edge (A5) + 9 resource `*/tenant/bootstrap` (A7) + `SupportSessionResource` (A8) + A9 (đường ngoài cross-plugin) — **A1–A9** tại ADR-S21-004 §5.2; không payload business data (A9 có field + điều kiện convert) | Mọi HTTP data còn lại bị xóa |

**Rà soát đầy đủ (bản 0.15, F-01):** ADR-S21-004 §4.2.2 phân loại **mọi** resource/outbound còn lại trong `src/backend`/`plugins`/`src/plugin-gateway` thành gRPC (G) / Kafka (K) / allowlist control (C) / miễn trừ ngoài cross-plugin (O) — gồm 9 resource `*/tenant/bootstrap`, `AttendanceIngestResource`, `EmployeeResource /internal/documents/{id}/scan-result`, public-verify edge, 4 plugin-DB control client. HTTP **hạ tầng** (MinIO/Vault/OCI registry/Captcha/S3 backup — ADR-S21-004 §5.3) là outbound tới dịch vụ hạ tầng, **không** cross-plugin data, miễn trừ có field/lý do và **không** tính vào AC-S21-18. QA grep `@Path` **lẫn** path-string call-site, kỳ vọng 0 cross-plugin data call-site; proto vẫn 1 file canonical, không `query_id`.

**Luồng end-to-end write (form → employee/catalog):** form ghi response + outbox trong cùng transaction (residual TASK-621 giữ nguyên) → relay phát `form.entity.write.requested` tới `openerp.events` → consumer target validate allowlist `cross_plugin_writes` + tenant/JWT-equivalent claim → ghi bằng **repository của chính plugin** trong schema `tenant_<id8>_<plugin>` → phát `applied`/`failed` → Core inbox cập nhật status → timeout job `FAILED` (`ACK_TIMEOUT`) nếu quá 1800s; không tự `FAILED -> OK`, không `LATE_APPLIED`. Không có bước HTTP nào trong luồng.

**Luồng end-to-end read (document-template → employee/form):** nếu là contract view đã duyệt A2 → plugin đọc `api_employee_profile_v`/`api_form_response_v` bằng credential mình (DB-level read contract); nếu là truy vấn use-case khác → gọi gRPC typed `EmployeeQueryService.*` tới plugin chủ sở hữu, server đọc bằng repository trong schema của mình; mọi lời gọi mang tenant context từ token/mTLS, có audit `CROSS_PLUGIN_READ`.

### 19.2. Stateless request path và tenant state

- Mọi tenant/plugin/credential/connection **resolve theo request đã xác thực**; không lưu trong `@ApplicationScoped` field, `static` hay ThreadLocal dùng chung cho business data.
- `TenantJpaContext` hiện có `static final ThreadLocal<UUID> EXPLICIT_TENANT` nhưng mọi entrypoint (`withTenant`, `runAsTenant`, `withPlatformContext`) đều activate/terminate CDI request context và dọn `EXPLICIT_TENANT` trong `finally`, đồng bộ với `TenantRequestContext` request-scoped. **Phép thử bắt buộc:** chạy hai tenant xen kẽ trên cùng instance/pool, chứng minh không lẫn tenant; nếu không đạt, đây là blocker và phải refactor sang request-scoped bean + retry/cancel-safe cleanup (V-S21-89). Không được chỉ dựa vào nhận định "có finally là an toàn".
- `DedicatedTenantDatasourceFactory` (`ConcurrentHashMap<UUID,CachedPool>`), `TenantDatabaseRegistryReader`, `TenantCacheIndex`, `CrossPluginWriteHandlerRegistry`, `PluginDescriptorRegistry` + plugin-local `KioskSecurityService`/`OrgDirectoryService`: refactor/invalidation **cụ thể theo bảng [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) §8.2.1** (key `(tenant,plugin,role,generation)`, TTL/Redis, immutable snapshot, owner từng dòng). Đây là **kế hoạch refactor, chưa xong**; nếu interleave 2 tenant fail → V-S21-89 `Blocked`, AC-S21-20 = KHÔNG + owner (F-07).
- **Phân giải schema `(tenant, plugin)` (F-03):** resolver Hibernate hiện có chỉ trả UUID/route database; schema `tenant_<id8>_<plugin>` được resolve bởi `TenantSchemaResolver` do **Core** cung cấp theo request đã xác thực, set `SET LOCAL search_path` trong connection provider do Core quản (thiết kế field-level + 6 bước cấu hình 9 plugin tại [DES-DB](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) §17.1.1). Repository plugin **không** tự set `search_path`, không dùng chuỗi bảng/cột; AC-S21-19 **Blocked** tới khi PoC trên PostgreSQL thật PASS.
- Service giống hệt trên mọi replica (không sticky session); config/secret nạp từ config store/Vault, không file cứng.

#### 19.2.1. Runtime wiring artifact SPI cho Entity/Repository (bản 0.16, Hướng A)

Nguồn: [HANDOFF-S21-054](../../05_solutions/14_HANDOFF-S21-054_architect_entity_feasibility.md) 1.0; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.3 §14.1**; [DES-DB](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.15 §17.1.2**. PM xác minh: plugin POM thiếu Panache, resolver/`@RegisterEntity` chỉ ở `src/backend`, REFACTOR-10 là typed-JDBC, compile FAIL 200 lỗi. Quyết định: **Hướng A** — publish `plugin-persistence-spi` (resolver + annotation) làm artifact dùng chung; backend và 9 plugin **cùng consume** (tránh drift/static state); thêm `quarkus-hibernate-orm-panache`/`pu-<plugin>` theo POM mẫu tại ADR §14.1.3.

Luồng runtime (không đổi §19.1–19.6): request đã xác thực → `TenantRequestContext` (request-scoped, V-S21-89) → `@PersistenceUnitExtension("pu-<plugin>")` extends `AbstractPuSchemaConnectionResolver` (plugin key cố định bởi PU config, `super("<plugin>")`, không lấy từ request) → `TenantSchemaResolver` validate `(tenant, plugin)` + regex schema → `TenantSchemaConnectionResolver` set `SET LOCAL search_path = tenant_<id8>_<plugin>` trong JTA, đảo chiều `finally` → `PanacheRepositoryBase<Entity,ID>` của plugin (field/`@Column` compile-time, không chuỗi bảng/cột) → write primary / read replica qua `ReadWriteRoutingService` (§19.3). Repository plugin **không** tự set `search_path`, không dùng `op_plugin_tenant()` làm ranh giới schema (chỉ lọc view). Entity Registry = `@RegisterEntity` do Core verify (không phải `PluginRepositoryRegistry` plugin-local). Kill switch `openerp.plugin.db.direct-enabled=false` → `GATEWAY` gRPC; rollback không migrate ngược. D-01/AC-S21-19 **vẫn Blocked** tới PoC compile + 2×2 interleave PASS (V-S21-94…97); `REV-S21-003` 1.2 PASS là design-level trước amendment → cần re-check kỹ thuật bổ sung. **Không** đổi scope/AC, không code/POM/rules, không tự ký.

> **Bản 0.17:** đoạn cuối "field/`@Column` compile-time, không chuỗi bảng/cột" nay được **siết** bởi §19.2.2 (b) — repository không được dùng `createNativeQuery` ngay cả với SQL hằng; mọi operation là typed query.

#### 19.2.2. Runtime query path (b) — typed query thật, zero SQL-string (bản 0.17)

Nguồn: chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1) + coordinator ([HANDOFF-S21-070](../../05_solutions/16_HANDOFF-S21-070_pm_pass_drive.md) 1.0 W1); [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.5 §14.1.8** (đảo ngược §14.1.7 (a)); [DES-DB](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.16 §17.1.3**. Luồng §19.2.1 giữ nguyên; mục này đổi **bước thực thi query** bên trong `PanacheRepositoryBase`.

**Thay đổi runtime path:** tại bước repository, thay vì `CatalogPanacheExecutor.createNativeQuery(catalogSql)` / `EmployeeRepository.createNativeQuery(statement.sql())`, mọi operation gọi **method repository typed**: `list("status", status, Sort.by(...))`, `find`, `count`, `persist`/`flush` (thay `RETURNING`), `@Query` JPQL field-path (`where t.validTo is null and t.tenantId = :tenant`), hoặc **CriteriaQuery + static metamodel** (`CatalogItem_.code`, `EmployeeEntity_.status`) cho predicate động/đệ quy. `tenantId` lấy từ `TenantContextBridge.currentTenantId()` (đã xác thực), bind làm parameter — **không** nối vào query. Schema vẫn do Core set `SET LOCAL search_path` (§19.2.1). 10 call-site catalog + `*Statements`/`BoundStatement` employee/form/workflow + `*TypedStatements`/`PluginDbClient` attendance/doctpl/office bị xóa khỏi `src/main` (ADR §14.1.8.3 bảng 11 miễn trừ + mở rộng). Query/repository chạy trên **cùng PU và routing primary/replica** (§19.3) → read-after-write/fail-closed giữ nguyên. Không đổi §19.1–19.6 khác (E2E, Kafka, rollback, load test).

**Live PU PoC (V-S21-99, chạy được bởi Developer/QA):** (1) cấu hình `pu-<plugin>` + `@PersistenceUnitExtension("pu-<plugin>")` (§19.2.1); dùng DB PostgreSQL thật riêng (vd `openerp_test_s21*`), **không H2**; (2) trong `TenantContextBridge.withTenant(tenant, () -> repo.method(...))`, connection provider `SET LOCAL search_path = tenant_<id8>_<plugin>` trong JTA và đảo chiều `finally`; (3) interleave **2 plugin × 2 tenant** trên cùng instance/pool, mỗi bên chỉ đọc đúng entity/schema/page của mình qua `EntityManager.createQuery`/Panache (**không** native); (4) thử đọc entity tenant khác & DDL từ role runtime → denied/fail-closed; (5) lưu log SQL/schema/tenant/trace + `quarkus:build` + runtime trace vào **một** `TR-S21-001` (tăng version). Mẫu harness: `plugins/persistence-spi/src/test/.../PluginSchemaInterleavePostgresTest.java`. AC-S21-19 giữ **Blocked** tới V-S21-98 ∧ V-S21-99 ∧ V-S21-100 PASS. `REV-S21-003` 1.4 PASS chỉ cho (a) → cần reviewer re-check §19.2.2/(b). Không tự ký, không tuyên bố implementable/AC Pass; scope re-approval Pending.

### 19.3. Pool lifecycle per `(tenant, plugin)`

1. Key pool = `(tenant_id, plugin_key, datasource_role)`; có `maxPoolSize` theo quota AC-S21-09; mở lazy khi có request đầu tiên; đóng connection idle quá `idleTimeout`; đóng pool khi credential bị revoke/rotation generation đổi.
2. Connection lấy từ pool phải là credential ngắn hạn do Core cấp (ADR-S21-002); không cache secret toàn cục; không DDL/owner.
3. Read/Write routing đi qua `ReadWriteRoutingService` dùng chung: write → primary; read → replica chỉ khi flag + L1 `WriteTracker` + L2 `ryw:` + header `strong` + lag `<= threshold` + healthy + **probe có sample tươi (TTL 2s)**; nếu không → `PRIMARY_FALLBACK` (primary + audit `DB_READ_ROUTE_DECISION` + alert) hoặc `HARD_ERROR`, catalog `code` canonical tại ADR-S21-004 §7.1.1; **`unknown` → fail-closed**, không trả stale. Probe: `pg_stat_replication.replay_lag`, 1s/TTL 2s, injection V-S21-88 (DES-DB §17.2). Ngưỡng đề xuất chờ O-R21-05.
4. PgBouncer session pooling + `auth_query` cổng 6432 giữ nguyên; đảm bảo `session_user` đúng cho tenant filter của view.

### 19.4. Rollback dual-mode qua gRPC flag

`tenant_plugins.data_access_mode` (`GATEWAY|DIRECT|SHADOW_READ`) + kill switch `openerp.plugin.db.direct-enabled`. `GATEWAY` mới dùng gRPC gateway (không REST): `GrpcGatewayPluginDataAccess` với cùng typed contract mục 19.1. `SHADOW_READ`: chạy direct repository + gRPC gateway, so sánh row hash/count, không dual-write, mismatch → metric/audit. Rollback: set `GATEWAY`, đóng pool direct, revoke credential, **không migrate dữ liệu ngược, không dựng lại S-30**. Kịch bản `T21-08` viết lại: rollback `FORM_ENTITY_WRITE_MODE` sang gRPC gateway thay vì `PROXY`.

### 19.5. Kafka outbox/consumer scale-out

- Topic `openerp.events` / `openerp.events.dlq`; group `openerp-cross-plugin-write-core`; cùng key → cùng partition → thứ tự; **partition >= số consumer mục tiêu** trước khi scale; mỗi consumer idempotent theo `event_id`/`idempotency_key` qua inbox; rebalance không trùng/mất event.
- Lag/throughput đo được qua consumer-group metrics; retry/backoff/DLQ/timeout giữ A1; S-33 dispatch token TTL max 60s giữ nguyên cho path command.
- Consumer là `@ApplicationScoped`/stateless; tenant context mở bằng `TenantJpaContext.withTenant` trong worker và terminate sau mỗi bản ghi; không chia sẻ connection giữa tenant.

### 19.6. Thiết kế load/scale test (chưa chạy)

| Bước | Hành động | Số liệu/evidence |
| :--- | :--- | :--- |
| L0 | baseline 1 replica backend/gateway, 1 consumer, pool mặc định, replicas mô phỏng 2+ tenant | command, timestamp, config dump |
| L1 | tăng replica backend/gateway/pgbouncer 1→N (N=2,4 là **đề xuất chờ O-R21-05**), tải nhiều tenant đồng thời | throughput req/s, p95/p99 latency, error rate |
| L2 | tăng Kafka consumer 1→N với partition >= N | lag giảm, throughput tăng, 0 duplicate |
| L3 | trong lúc scale: grep REST data call-site = 0; interleave 2 tenant; kiểm log không credential/PII | 0 cross-tenant leak, 0 REST data call-site |
| L4 | ghi log + baseline + lệnh + thời điểm vào **một** `TR-S21-001` canonical (tăng version), kết luận CÓ/KHÔNG + owner nếu KHÔNG | V-S21-89…92 |

Ngưỡng Pass là đề xuất, chờ xác nhận O-R21-05; không có số liệu giả. Kết quả chưa có → AC-S21-20 **Not Run** cho đến khi QA chạy.

## 20. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Draft kiến trúc runtime/control plane/SDK; pool per tenant; read replica; failure isolation; dual-mode; observability; config | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Design ready |
| 0.2 | 2026-12-08 | PM review D02/D04/D07: thêm `PluginDbRoleControlService`/`openerp_control`; bất biến grant ổn định; sequence role DDL; V-ARCH-13/14; residual log PII | PM review tại READ-S21-001 0.4 §10.3; Self-reviewed |
| 0.3 | 2026-12-08 | Q13/Q14 theo CONF 1.1: health plugin-owned + Core aggregate/staleness; thêm backup/restore control plane + SDK client + sequence 6.4; failure isolation 9.1–9.3; metrics/config/rollout; V-ARCH-15…22; bất biến 13–15 | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: mục 5.2 DBA/SUSET bootstrap + fail-closed; `openerp_provisioner` (M-05); role `NOLOGIN`/settings gate (M-02); `search_path`/log value (M-01/M-03); sequence audit (M-04); PgBouncer gate (S-03); failure/config/invariant/V-ARCH-23…28 | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | Remediation REV-S21-001 1.1: **M-06** sequence/rollout/preflight drill DB-schema pre-provisioned + `pg_restore --schema`; **M-07** `PluginDbBackupProofService`/attestation token, verifier HEAD/checksum/key, gate token; metrics V-ARCH-29…35; invariant 14/15; config proof TTL/pre-provision; S-11…S-22 rà | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **M-06 remediation theo evidence runtime `evidence_rev_1_2`:** §6.4 sequence `--role=<schema>_owner` + drop/reprovision `api_*_v` + post-restore grant; §9.2 failure rows; §13.1 `PluginDbRestorePort` preflight/drop/reprovision; §15 V-ARCH-29/30 cập nhật + V-ARCH-36/37. M-07 giữ 0.5, không thiết kế lại. Actual PG16.16 tại `06_designs/db/evidence_0_6/`. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; Self-reviewed; **chưa Design ready/Approved** |
| 0.8 | 2026-12-08 | **S-26 closure:** §11.2 audit drop/reprovision contract view dùng action first-class `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` (`varchar(64)`), `detail.error_code` chỉ mã lỗi gốc; không đổi luồng runtime/restore. **S-25:** đồng bộ refs SOL/ADR-001/ADR-002/ADR-003/DES-API/DES-DB 0.8, REV 1.3, HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. Actual PG16.16 `06_designs/db/evidence_0_8/01_s26_audit_action.log`. Không đổi Q1–Q14; M-06/M-07 giữ 0.6. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; REV `05_audit_action_gap_output.log`; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.9 | 2026-12-09 | **TASK-621 (HANDOFF-S21-019):** thêm §16 chốt Core command plane thay form-owned outbox; ranh giới transaction, producer, target dispatch in-process/HTTP, idempotency/retry/DLQ/timeout, status API/read-repair, feature flag rollback, failure modes, test matrix; V-ARCH-38…42; §16.10 ghi residual atomicity + Blocked form DIRECT/target applier/SaaS, đề xuất PM xin quyết định người dùng; không đổi Q1–Q14, M-06/M-07, direct/backup. | `sdlc-architect` theo HANDOFF-S21-019 1.0; ADR-S21-003 1.1; DES-API 1.2; DES-DB 0.9; TASK-621 0.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.10 | 2026-12-09 | **Remediation REV-S21-001 1.4/HANDOFF-S21-023:** M-10 §16.4.1 dispatch-only path + `forwardInternalCommand` + dispatch token `aud=plugin-dispatch`/`dispatch_scope` + target verify + network + test âm; M-11 §16.4.2 allowlist manifest `cross_plugin_writes`, Core chặn producer/field trước enqueue, target re-validate, audit DENY; M-13 §16.5 duplicate settlement cùng loại 200 `_DUPLICATE`/khác loại 409 `_ALREADY_SETTLED`; M-14 §16.10 residual atomicity đã duyệt CONF 1.2; S-27 migration numbering, S-28 config retry/backoff/ack-timeout + kiểm tra fail-closed, S-29 bảng mapping status/query, S-30 rollback E2E owner PM, S-31 checkpoint sau apply, S-32 PII at-rest; §16.11 **M-12 blocker cần người dùng quyết định** (A/B/C, đề xuất A/B, không tự duyệt); V-ARCH-43…46, T21-13…15; Design ready NOT READY. | HANDOFF-S21-023 1.0; REV-S21-001 1.4; CONF-S21-001 1.2; ADR-S21-003 1.1; DES-DB 0.10; DES-API 1.3; TASK-621 0.3/TASK-622 0.2/TASK-623 0.2; Self-reviewed; **chưa Design ready/Approved** |
| 0.11 | 2026-12-09 | **TASK-625 (HANDOFF-S21-027):** thêm §17 chốt hướng B — migrate read call-site 9 plugin sang SQL/ORM qua `PluginDbClient`/`PluginDbSession`; không implement `PluginQueryRegistry` production. Inventory 164 read + 12 cross read + 169 write; so sánh A/B; tranche T1–T3; **facade dual-mode `queryId`+SQL** (không gọi thẳng `PluginDbClient` khi còn GATEWAY/SHADOW); SDK `queryPage` + normalization parity + `queryMapsPrimary` cho `RETURNING` (item write sau); tenant/pool/row limit; contract view dependency; rollback GATEWAY; V-ARCH-47…53; residual write/contract view/bulk/pagination. Không đổi §16/M-10/M-11/M-12/M-13/M-14; không hạ AC-S21-13; Design ready NOT READY. | HANDOFF-S21-027 1.0; TASK-625 0.1; SOL-S21-001 0.9; `S21-021_07_shadow_runtime.log`; code `DirectPluginDataAccess`/`PluginDbClient`/`PluginDbSession`/`PluginQueryDefinition`/`PluginDataExecutor.plain`; manifest 9 plugin; Self-reviewed; **chưa Design ready/Approved** |
| 0.12 | 2026-12-12 | **Hoàn thiện 100% thiết kế (`HANDOFF-S21-028` & `CONF-S21-001` 1.3):** chốt `M-12` Phương án B (§16.11 + `V-ARCH-45` + `T21-15`); chốt `S-33` (`dispatch-token-ttl-seconds` `min 30 / max 60`, fail-closed startup); chốt `S-35` (§16.4.1 `PluginInProcessGateFilter` chạy `isForbidden` trước nhánh `asset=true` & chặn `aud=plugin-dispatch` ngoài dispatch path); chốt `S-30` (§16.7/§16.9/§16.10 legacy `/api/v1/internal/entity-write` trên `employee`/`catalog` chỉ phục vụ rollback `T21-08` trước retire `410`); chốt hạ tầng/runtime 100%: PgBouncer `session`+`auth_query` (6432), MinIO/S3 (`openerp-minio`) artifact verifier + client, `VaultSecretStore` KV v2 (`openerp.plugin.db.secret.provider=VAULT`), `postgres-replica` (5433) + `DEDICATED`, Prometheus metrics/alerts (§11.1), plugin `PluginDbBackupClient` (TOC filter `api_*_v`) / `PluginDbRestoreClient` / `PluginDbHealthReporter`, `PLATFORM_ACCESS` + Core-read log sink (§11.2), 3-container E2E `T21-11`; gỡ blocker `TASK-627` ở §17.10. Chờ `REV-S21-001` 1.6. | `CONF-S21-001` 1.3; `HANDOFF-S21-028` 1.0; `REV-S21-001` 1.5; `TR-S21-001` 1.4; `SOL` 1.0; `ADR-001` 0.9; `ADR-003` 1.2; `DES-DB` 0.12; `DES-API` 1.4; code `VaultSecretStore`, `SecretStoreRouter`, `PluginInProcessGateFilter`, `PluginInternalCommandPaths`, `docker/pgbouncer/pgbouncer.ini`, `docker-compose.yml`; Self-reviewed (`Ready for Independent Review`) |
| 0.13 | 2026-12-14 | **Reopen amendment:** thêm mục 19 — 24 REST call-site thay bằng gRPC typed/Kafka (DB-level view giữ theo O-R21-01), luồng end-to-end write/read, stateless request path (`TenantJpaContext` ThreadLocal phải chứng minh request-scoped hoặc refactor), pool per `(tenant, plugin)` + routing fail-closed, Kafka partition >= consumer + idempotency, rollback `GATEWAY` qua gRPC flag (xóa S-30), thiết kế load/scale L0–L4 với evidence; ngưỡng đề xuất chờ O-R21-05. Header note đánh dấu 0.12 data-plane lỗi thời. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending** |
| 0.14 | 2026-12-14 | **Sửa F-01/F-03/F-05/F-07:** §19.1 map REST đầy đủ 24 + 12 bổ sung (X1…X12), mTLS data plane bắt buộc, một proto canonical; §19.2 trỏ `TenantSchemaResolver` `(tenant, plugin)` (DES-DB §17.1.1) + bảng refactor/invalidation cache ADR §8.2.1 (chưa xong, interleave fail → KHÔNG); §19.3 probe lag 1s/TTL 2s/`unknown`→fail-closed + catalog canonical. Không đổi luồng E2E/Kafka/rollback/load-test. | `REV-S21-003` 1.0; [HANDOFF-S21-042](../../05_solutions/12_HANDOFF-S21-042_architect_review_remediation.md) 1.0; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check** |
| 0.15 | 2026-12-14 | **Đóng riêng F-01 (HANDOFF-S21-043 1.0), giữ FAIL 1.0/1.1 & F-02…F-08:** §19.1 thêm X13 catalog fanout → Kafka `openerp.events` (`CatalogSnapshot*`/`CatalogTenantSync*`, inbox), note rà soát đầy đủ §4.2.2 (G/K/C/O), gọi tên 9 bootstrap/A9, miễn trừ hạ tầng §5.3; grep `@Path` lẫn path-string = 0. Không đổi luồng E2E/Kafka khác/rollback/load-test/schema/probe; không đổi scope/AC. | `REV-S21-003` 1.1 F-01; [HANDOFF-S21-043](../../05_solutions/13_HANDOFF-S21-043_architect_f01_narrow.md) 1.0; grep source read-only; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check 1.2** |
| 0.16 | 2026-12-14 | **Entity feasibility resolution (Hướng A, không đổi scope/AC/luồng E2E/probe):** thêm §19.2.1 — runtime wiring `plugin-persistence-spi` (resolver + `@RegisterEntity` publish từ Core, backend + 9 plugin cùng consume), request-scoped `TenantRequestContext` → `@PersistenceUnitExtension("pu-<plugin>")` → `SET LOCAL search_path` do Core trong JTA → `PanacheRepositoryBase` → routing primary/replica; Entity Registry canonical `@RegisterEntity` (không phải registry plugin-local); kill switch `GATEWAY`; AC-S21-19 Blocked tới PoC, V-S21-94…97; cần reviewer re-check kỹ thuật bổ sung (REV 1.2 PASS là design-level trước amendment). | [HANDOFF-S21-054](../../05_solutions/14_HANDOFF-S21-054_architect_entity_feasibility.md) 1.0; [HANDOFF-S21-050](../../07_items/00_HANDOFF-S21-050_dev_tranche_c.md) 1.0; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.3 §14.1; [DES-DB](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.15 §17.1.2; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check kỹ thuật bổ sung** |
| 0.17 | 2026-12-14 | **Runtime query path reversal (b), không đổi luồng E2E/probe/rollback/load:** thêm §19.2.2 — data access qua repo typed `@Entity` (JPQL/Criteria/Panache), cấm `createNativeQuery`/SQL-string bảng-cột (đảo ngược (a) tại ADR 1.4); 10 catalog call-site + `*Statements`/`BoundStatement`/`PluginDbClient` convert typed; live PU PoC V-S21-99 (`pu-<plugin>` + `TenantContextBridge.withTenant` + `SET LOCAL search_path` JTA/restore `finally` + 2×2 interleave typed query thật + cross-tenant/DDL denial); V-S21-98/100; AC-S21-19 Blocked tới PoC. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); coordinator + [HANDOFF-S21-070](../../05_solutions/16_HANDOFF-S21-070_pm_pass_drive.md) 1.0 W1; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.5 §14.1.8; [DES-DB](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.16 §17.1.3; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check kỹ thuật + scope re-approval** |
