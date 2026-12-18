# Plugin Truy Cập CSDL Trực Tiếp — Hướng Dẫn Developer (Sprint 21, scope mở lại)

> **SUPERSEDED (2026-12-17) — Lịch sử, không còn hiệu lực cho phát triển mới.** Theo [ADR-S22-003](../sprints/sprint_22_modular_monolith/05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0 + chỉ thị người dùng 2026-12-17, open-erp dùng **một schema `public` + `tenant_id` + RLS fail-closed**, một role runtime `openerp_app`, PU `pu-*` giữ tên nhưng trỏ `<default>` + GUC transaction-local; cross-module **in-process** qua package `api/` hoặc outbox `module_outbox_events` — **không gRPC/Kafka nội bộ**, không credential/schema theo `(tenant, plugin)`, không `PluginDbClient`/`core_read.*` runtime. Hướng dẫn hiện hành: [coding_standards.md](coding_standards.md), [create_new_module_guide.md](create_new_module_guide.md), [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md), [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md). Nội dung dưới đây giữ nguyên làm lịch sử Sprint 21 (đã CLOSED 2026-12-15).

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | DEV-PLUGINDB-001 / Developer guide / Sprint 21 — plugin direct DB (rework 2026-12-14) |
| Trạng thái / phiên bản / cập nhật | **Reviewed (nội dung) — đồng bộ scope mở lại + closure Sprint 21 2026-12-15; không thay QA/PM DoD** / 1.3 / 2026-12-15 |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Đầu vào | [CONF-S21-001](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.4** (AC-S21-08/10/13/18/19/20); [ADR-S21-004](../sprints/sprint_21_plugin_direct_db/05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.6** (§3, §4, §6–8, §14.1.9); [DES-DB](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.16** §17; [DES-ARCH](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.17** §19; [DES-API](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.8** §20; [DES-UI](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) **0.9.1**; [REV-S21-003](../sprints/sprint_21_plugin_direct_db/09_review/05_REV-S21-003_independent_design_recheck.md) **1.5 PASS**; [TR-S21-001](../sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md) **3.0 PASS sign-off**; [REV-S21-002](../sprints/sprint_21_plugin_direct_db/09_review/02_REV-S21-002_pm_dod_gate.md) **5.0 CLOSED** |
| Đọc trước / đọc tiếp | [create_new_plugin_guide.md](create_new_plugin_guide.md), [coding_standards.md](coding_standards.md) / [deployment guide](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md) |

> [!IMPORTANT]
> **Scope mở lại 2026-12-14 — Sprint 21 CLOSED 2026-12-15.** Bản 1.1 mô tả mô hình SQL/string (`PluginSqlQuery`, query descriptor, REST proxy/S-30) của CONF 1.3 **đã bị đảo ngược**. Guide này mô tả scope đã được QA kiểm chứng: **Entity/Repository của framework** (`@Entity`/`PanacheRepositoryBase`/`@RegisterEntity`) thay khai báo bảng/cột bằng chuỗi; cross-plugin data **chỉ gRPC hoặc Kafka**, **ZERO REST**; ghi primary / đọc replica có read-after-write + fail-closed; schema routing `pu-<plugin>` theo `(tenant, plugin)`. `REV-S21-003` 1.5 PASS (design-level), `TR-S21-001` 3.0 PASS sign-off, `REV-S21-002` 5.0 CLOSED. **AC-S21-19 Pass** (typed 9/9 + live PU PoC V-S21-98/99/100); **scale-out KHÔNG được chứng minh là đã scale được** trên host đơn 8-vCPU — câu trả lời AC-S21-20 là **KHÔNG** kèm blocker/owner (xem mục 11); B4 service-token **KHÔNG mTLS** (backlog PM/SRE). Không thay QA sign-off/PM DoD.

## 1. Mục đích và người đọc

Dành cho developer viết/chuyển plugin đang đọc/ghi dữ liệu trong schema của chính plugin. Sau khi đọc, phải trả lời được: tenant lấy từ đâu, schema/persistence unit nào, dùng Entity/Repository thế nào, cross-plugin đi kênh nào, read-after-write/fail-closed ra sao, rollback bằng cờ gì, và khi nào dừng để hỏi Architect/PM.

## 2. Mô hình chuyển đổi (rework)

| Khía cạnh | `GATEWAY` (dual-mode, legacy) | `DIRECT` (reworked) |
| :--- | :--- | :--- |
| Data access | gRPC gateway typed qua một proto canonical `:9090`, mTLS | `@Entity` + `PanacheRepositoryBase<Entity, ID>` trong `pu-<plugin>` |
| Cross-plugin data | gRPC typed / Kafka outbox (giữ nguyên cả hai mode) | gRPC typed / Kafka outbox — **ZERO REST** |
| SQL/string | Không dùng descriptor chuỗi cho data access | Không `PluginSqlQuery`/SQL builder/`queryPage(string)`/`ResponseKey`-map cho data access |
| Schema | Core set `search_path` | `TenantSchemaResolver` theo `(tenant, plugin)` → `SET LOCAL search_path = tenant_<id8>_<plugin>` do Core trong JTA |
| DDL runtime | Cấm | Cấm; DDL chỉ qua migration do Core quản + backup proof gate |
| Đọc Core / plugin khác | DB-level view `core_read.*` / `api_*_v` bằng credential plugin | Giữ nguyên — đọc CSDL trực tiếp, **không phải REST, không đi gRPC** |
| Rollback | Mặc định | `openerp.plugin.db.direct-enabled=false` (Core) → mọi plugin về `GATEWAY` gRPC; **không dựng lại REST proxy/S-30** |

Bất biến không đổi: tenant từ request/token đã xác thực; mọi query trong schema `(tenant, plugin)`; runtime không DDL/`SUPERUSER`/`BYPASSRLS`; view read-only; mọi đổi credential/mode/migration/backup có audit; entity đăng ký Entity Registry.

Nguồn: [ADR-S21-004 §2–§9](../sprints/sprint_21_plugin_direct_db/05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md), [AGENTS.md](../../AGENTS.md) điều cấm #24.

### 2.1. Thứ tự rollout và kill switch

`GATEWAY` → `SHADOW_READ` → `DIRECT` → `GATEWAY` (rollback). Ở mọi mode, cross-plugin data luôn đi gRPC/Kafka; HTTP chỉ là allowlist control-plane A1–A9.

| Mode | Đọc/ghi | So sánh | Ghi chú |
| :--- | :--- | :--- | :--- |
| `GATEWAY` | gRPC gateway client (`PluginDataGatewayClient`, cổng 9090, mTLS) | — | Mặc định; rollback; không REST |
| `SHADOW_READ` | repository DIRECT + gRPC gateway | So sánh hash/count, luôn trả gateway | mismatch phải 0 mới chuyển `DIRECT`; không dual-write |
| `DIRECT` | repository typed + primary/replica routing | — | Chỉ sau compile + PoC schema + canary; lỗi trả mã canonical, **không fallback âm thầm** |

- Config SDK thực tế: **`plugin.data.mode`** (`GATEWAY`/`SHADOW_READ`/`DIRECT`, giá trị lạ fail-safe về `GATEWAY`); Core đọc/ghi `tenant_plugins.data_access_mode`, CHECK `GATEWAY|DIRECT|SHADOW_READ`.
- Kill switch: `plugin.data.direct-enabled=false` (cục bộ plugin) và `openerp.plugin.db.direct-enabled=false` (Core — key có thật trong `src/backend/src/main/resources/application.properties`). Core `false` **luôn** ép `GATEWAY` gRPC.
- **S-30 REST** (`/api/v1/internal/entity-write`, `/api/v1/{pluginId}/internal/entity-write`) đã xóa; `T21-08` rollback sang gRPC gateway mode, không sang `PROXY`.
- Flag data plane **`openerp.crossplugin.grpc-data-plane-enabled=false`** → fail-closed `CROSS_PLUGIN_GRPC_UNAVAILABLE`, **không** bật lại REST proxy.
- Đổi mode có preflight + audit `MODE_CHANGE`; rollback không migrate dữ liệu ngược.

## 3. Runtime, credential và tenant context

Luồng cấp credential (descriptor ngắn hạn, một lần) giữ nguyên so với thiết kế ADR-S21-001/002: request đã xác thực → Core verify token/ledger/policy → `SET LOCAL ROLE openerp_control` tạo role `pdb_*` `NOLOGIN` → DBA settings job áp GUC → `ALTER ROLE ... LOGIN` + ghi secret → trả descriptor `Cache-Control: no-store` → plugin mở pool theo `(tenant, plugin)`. Không hardcode username/password/token.

Thành phần chính: `PluginDbConnectionService`/`PluginDbRoleControlService`/`PluginDbProvisioner` (Core); `PluginDbConnectionManager` (SDK, pool per `(tenant, plugin)` gắn generation); repository typed của từng plugin (data access); `PluginDataGatewayClient` (gateway mode).

Descriptor: `contract_version`, `credential_id`, `generation`, `tenant_id`, `plugin_key`, `schema`, `role`, `primary`, `replica`, `search_path`, timeout, `application_name`, `max_pool_size`, `max_rows`, `read_after_write_window_ms`, `expires_at` (TTL 900s). Kiểm chứng trước dùng: `SELECT current_user, session_user, public.op_plugin_tenant()` → phải khớp role/tenant trong descriptor; `settings_status=APPLIED`; lệch → fail-closed, không fallback tenant khác. Không log descriptor/secret.

Tenant context: request-scoped (`TenantRequestContext` trong runtime mới; `TenantContext`/`InProcessRequestContext` trong plugin hiện hữu); **cấm** static field/singleton cho tenant/credential/connection (`TenantJpaContext` dạng `static ThreadLocal<UUID>` là blocker scale-out — xem mục 11). Pool/cache key gồm `tenant_id` + `plugin_key` + `generation`; rotation/revoke → evict.

## 4. Entity/Repository type-safe (thay SQL/string)

### 4.1. Artifact và cấu hình

- Artifact dùng chung: `com.vn9melody.openerp.plugins:plugin-persistence-spi` (module `plugins/persistence-spi/pom.xml`) là nguồn duy nhất của `TenantSchemaResolver`, `TenantSchemaConnectionResolver`, `AbstractPuSchemaConnectionResolver`, `AbstractPuSchemaTenantResolver` và `@RegisterEntity`. Backend và 9 plugin cùng consume; version do `quarkus-bom` 3.15.1 quản (`plugins/pom.xml`), không hardcode version/URL/user/pass DB.
- Mỗi plugin khai báo `@Entity`/`@Table(name=...)`/`@Column(name=...)` cố định trong class (`...<plugin>.entity`), repository `implements PanacheRepositoryBase<Entity, UUID>` trong `...<plugin>.repository`, và `@RegisterEntity(entityName, pluginId, schemaPattern, fields, repositorySignature)` — metadata là hằng compile-time, **không phải chuỗi từ manifest/input**.
- Cấu hình PU có thật trong `plugins/*/src/main/resources/application.properties`, ví dụ attendance:
  `quarkus.hibernate-orm."pu-attendance".datasource=${PLUGIN_PERSISTENCE_DATASOURCE:attendance-ds}`, `...multitenant=DATABASE`, `...packages=com.vn9melody.openerp.plugins.attendance.entity`; backend giữ template tương ứng trong `application.properties` (có comment giải thích TASK-632). `@ApplicationScoped @PersistenceUnitExtension("pu-<plugin>")` extends `AbstractPuSchema*Resolver`, gọi `super("<plugin>")`. Plugin key gắn với PU, **không đọc từ request**.

### 4.2. Sáu bước kích hoạt (thứ tự bắt buộc — ADR §14.1.4)

1. Publish `plugin-persistence-spi`; backend đổi sang consume chung artifact (`mvn -pl plugin-persistence-spi -am install`).
2. Sửa POM 9 plugin (Panache + JDBC + SPI) và map API cũ → repository typed; `mvn -pl <plugin> -am clean compile` phải PASS, 0 `cannot find symbol`.
3. Thêm `@Entity`/`@Column` + `PanacheRepositoryBase` + `@RegisterEntity`; grep `PluginSqlQuery|SqlBuilder|queryPage(string)|ResponseKey-map-data` = 0.
4. Cấu hình PU `pu-<plugin>` + resolver; PoC 2 plugin × 2 tenant interleave trên PostgreSQL thật; schema đúng, cross-tenant/DDL denial.
5. Đăng ký Entity Registry + migration checksum do Core verify; DDL qua Core + backup proof gate.
6. Bật `plugin.data.mode=DIRECT` từng plugin, canary theo tenant **sau** compile + PoC bước 4.

### 4.3. Execution seam và giới hạn nói rõ (ADR 1.4 §14.1.7)

Các repository là **framework type thật** (`PanacheRepositoryBase`, `@Entity`, `@RegisterEntity`); `@PluginEntity` tự định nghĩa = 0. Bên trong repository, runtime chạy qua **fixed bound-statement catalog** (SQL compile-time cố định + bound parameter) — đây là execution seam nội bộ, không phải khai báo bảng/cột từ input. Mọi predicate động là bound parameter; **cấm nối input**. Query động dùng named/typed query hoặc `CriteriaQuery`; identifier `search_path` do Core tính từ registry đã validate regex `^tenant_[0-9a-f]{8}_[a-z0-9-]+$`.

**Không nói quá đà:** compiler kiểm tra **entity/field/chữ ký repository**, không kiểm tra text SQL của catalog (đổi `@Column` không phát sinh compile lỗi ở catalog). Đây là residual đã được chấp nhận ở mức thiết kế, **không** phải "mọi query compile-time checked". AC-S21-19 giữ **Blocked** tới V-S21-98/99 (live PU PoC) trong `TR-S21-001` canonical.

`ResponseKey` vẫn bắt buộc cho **payload key của API response**, nhưng **không** dùng làm key map cho data access.

### 4.4. Nạp dữ liệu liên plugin/bulk

Cấm hardcode `size=100` hoặc chỉ đọc trang 1; dùng `pageThrough` (có trong SDK/SDK wrapper) duyệt hết các trang. Mọi read phân trang phải có predicate/tenant nhất quán giữa page và count. Không `SELECT *` cho API trả client; liệt cột tường minh.

## 5. Cross-plugin: gRPC / Kafka, ZERO REST

- **Đồng bộ cần kết quả ngay:** gRPC typed theo use-case từ **một** file canonical `cross_plugin_v1.proto` (`plugins/sdk/src/main/proto/`, package `openerp.crossplugin.v1`); dùng chung cho backend, gateway, 9 plugin. **Không** `Execute(query_id, params)` (descriptor chuỗi dưới tên khác), không 3 file proto trùng. Metadata `tenant_id`/`plugin_key`/`trace_id`/`idempotency_key` lấy từ mTLS/service token đã xác thực (`PluginMtlsInterceptor`/`PluginServiceIdentityResolver`), **không** từ body/header tự khai.
- **Bất đồng bộ:** Kafka/outbox topic `openerp.events` (+ `.dlq`) với `event_id`/`idempotency_key`, inbox idempotent bên nhận, retry/DLQ; A1 `ack-timeout=1800s` > ngân sách retry/DLQ ~1055s, không tự `FAILED -> OK`, không mở `LATE_APPLIED`.
- **DB-level read contract:** `api_*_v` (A2, `openerp_meta`, `security_barrier=true`) và `core_read.*` đọc trực tiếp bằng credential plugin, lọc `session_user`/`op_plugin_tenant()`, audit, cấm `SELECT *`, cấm bảng gốc/platform. Đây **không phải REST**, **không route qua gRPC**, không tính vào AC-S21-18.
- **ZERO REST data:** mọi call-site REST mang dữ liệu liên plugin/plugin→Core bị xóa (baseline 24 + X1…X13); endpoint tiêu biểu: `/api/v1/internal/entity-write/**`, `/api/v1/internal/cross-plugin-writes/**`, `/api/v1/workflow/internal/**` (data), `/api/v1/internal/tenants`, `/api/v1/internal/plugin-events`, `/internal/system-catalog/**`. QA grep **cả `@Path` lẫn path-string call-site** trên `src/backend`, `plugins`, `src/plugin-gateway`, `src/frontend` = 0. HTTP còn lại chỉ là **allowlist control-plane A1–A9**: A1–A4 endpoint `plugin-db` (connections/rotate/revoke/mode, backup-runs, restore-runs, health), A5 gateway UI first-party (`isForbidden` chặn command path trước auth → `403 PLUGIN_RUNTIME_PATH_FORBIDDEN`), A6 4 control client, A7 `*/tenant/bootstrap`, A8 support session, A9 đường ngoài cross-plugin (device ingest/public verify/own-plugin scan). Không có payload nghiệp vụ trong allowlist.
- Không dùng `HttpClient`/REST của plugin để đọc/ghi dữ liệu plugin khác hoặc Core (AGENTS #24, agent_developer §35).

## 6. Ghi primary / đọc replica / fail-closed

**Ghi luôn primary.** Đọc dùng replica **chỉ khi tất cả đúng**: `openerp.datasource.read.enabled=true` **và** request chưa ghi (L1 `WriteTracker`) **và** không có marker Redis `ryw:<tenant>:<user>` (L2) **và** không có header `strong` **và** lag đo được `<= ngưỡng` **và** replica healthy. Thiếu điều kiện → `PRIMARY_FALLBACK` (route primary, audit `DB_READ_ROUTE_DECISION`, metric/alert) — **explicit, audited**, không phải stale. Sau mutation, `recordMutation` đặt marker L1+L2 (TTL) → mọi read của tenant/user đó trong cửa sổ đi primary.

**Fail-closed catalog 6 mã canonical** (enum Java `core/enums/PluginDbReadFailureCode.java` ↔ TS `shared/enums/plugin-db-read-failure-code.enum.ts`; tên cũ chỉ là alias lịch sử, không phát ra):

| `code` (wire) | Ngữ cảnh | i18n key |
| :--- | :--- | :--- |
| `PLUGIN_DB_READ_REPLICA_LAG` | lag đo được > ngưỡng | `plugin.db.read.failure.replica_lag` |
| `PLUGIN_DB_READ_REPLICA_UNAVAILABLE` | replica down/timeout | `plugin.db.read.failure.replica_unavailable` |
| `PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN` | sample thiếu/stale/`NULL` → `unknown` | `plugin.db.read.failure.replica_lag_unknown` |
| `PLUGIN_DB_READ_FALLBACK_PRIMARY` | decision `PRIMARY_FALLBACK` đã audit | `plugin.db.read.decision.fallback_primary` |
| `PLUGIN_DB_READ_HARD_ERROR` | decision `HARD_ERROR` đã audit | `plugin.db.read.decision.hard_error` |
| `PLUGIN_DB_ROUTE_FAILED` | primary cũng lỗi; không fallback replica | `plugin.db.read.failure.route_failed` |

Hai policy: `PRIMARY_FALLBACK` (mặc đề xuất)_route primary + audit + alert; `HARD_ERROR` trả lỗi canonical. Cả hai đều fail-closed theo AC-S21-10 = **không trả dữ liệu cũ**. Lỗi trả envelope 4 khuôn mẫu, `code` UPPER_SNAKE_CASE, `message` tiếng Anh, `params` kỹ thuật (không PII). Frontend tra i18n qua `PluginDbReadFailureCode` + `PLUGIN_DB_READ_FAILURE_I18N_KEYS` (đã sync 6 mã); keys có trong `vi.json`/`en.json` của web và mobile.

Probe lag: `pg_stat_replication.replay_lag`/`write_lag` theo `application_name`, đối chiếu `pg_wal_lsn_diff(pg_current_wal_lsn(), replay_lsn)`; ghi Redis `db:replica-lag:<dbKey>` TTL 2s; sample cũ hơn TTL → `unknown` → fail-closed. Config có thật: `openerp.datasource.replica.probe.enabled` (mặc `false`), `openerp.datasource.replica-lag-probe-interval-ms` (`1000`), `openerp.datasource.replica-lag-ttl-seconds` (`2`), `openerp.datasource.read-your-writes-ttl-seconds` (`2`), `openerp.datasource.replica-lag-threshold-seconds` (`5`). **Mọi giá trị ngưỡng/TTL là đề xuất, chờ O-R21-05**; không trình bày là đã đo/đã duyệt. Key `openerp.plugin.db.replica.fail-mode` là **đề xuất, chưa có trong code** — đừng coi là cấu hình hiện hữu.

## 7. Cấu hình, secret và manifest

Config SDK/plugin (có thật trong `plugins/*/src/main/resources/application.properties`): `plugin.key`, `plugin.data.mode`, `plugin.data.direct-enabled`, `plugin.db.control-url` (không hardcode), `plugin.db.contract-version`, `plugin.db.request-timeout-ms`, `plugin.db.pool.*`, `plugin.db.statement-timeout-ms`, `plugin.db.read-after-write-window-ms`, `quarkus.hibernate-orm."pu-<plugin>".*`; Core: `openerp.plugin.db.direct-enabled`, `openerp.crossplugin.grpc-data-plane-enabled`, `openerp.plugin.schema.registry-cache-seconds`, `openerp.datasource.read.*` (mục 6). Không log/trace/error chứa password/connection string/token; secret từ env/Vault/KMS, rotation theo generation, không file tĩnh.

Manifest **schema 2.2** (thay 2.1): **0 `queries`, 0 `table`, 0 `columns` descriptor** — `database.access`, `database.schema`/`runtime_role`, `migrations[].checksum`/`rollback_file`/`destructive`/`requires_backup`, thuộc tính PU/resolver; contractor view vẫn khai báo nhu cầu đọc chéo theo A2 nhưng **không** khai báo tên bảng/cột dạng chuỗi cho data access. Không khai báo credential/URL/user/pass trong manifest.

## 8. Migration/Entity Registry

Core tạo/drop schema `tenant_<id8>_<plugin>`, role, migration history; plugin cung cấp migration + checksum; DDL chỉ qua Core + backup proof gate (Q13). Entity đăng ký **Entity Registry** do Core sở hữu, nguồn `@RegisterEntity` (`plugin_key`, `entity_name`, `schemaPattern`, `fields`/`publicFields`, `repositorySignature`, checksum); sai/không đăng ký → fail-closed, không cấp schema. `@PluginEntity`/`PluginRepositoryRegistry` của SDK là registry plugin-local, **không phải** Entity Registry lõi — phải thống nhất key về `@RegisterEntity`. Giữ nguyên checksum migration đã phát hành (không sửa file cũ; tạo version mới).

## 9. Backup/restore/health (phần plugin)

Giữ nguyên cơ chế Q13: plugin tự `pg_dump`/`pg_restore` bằng role tạm `pbk_*`/`prs_*` (không superuser), mã hóa client-side, checksum/manifest, upload MinIO/S3 bucket `openerp-plugin-backups` (hoặc `FILESYSTEM`); **D-19 TOC filter** loại mọi entry `api_*_v` (owner `openerp_meta`) trước restore; drill không `--clean`, production `--clean --if-exists --single-transaction --exit-on-error --role=<schema>_owner --schema`; Core giữ backup proof gate `op_assert_backup_proof` trước DROP/ALTER/uninstall/destructive migration và audit các lần backup/restore. `PluginDbHealthReporter` push `PUT /api/v1/internal/plugin-db/{pluginKey}/health` (chỉ trạng thái, không PII/secret); Core aggregate/staleness/alert. Chi tiết lệnh/kiểm chứng: [deployment guide](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md). Residual rủi ro: plugin backup sai có thể mất dữ liệu tenant — đã được chấp nhận kèm audit/health/cảnh báo/trách nhiệm hỗ trợ.

## 10. Lỗi, log và audit

Mã lỗi `UPPER_SNAKE_CASE`, 4 khuôn mẫu API, DTO `record`, `ResponseKey` cho payload key; cấm hardcode tiếng Việt vào `errors`. Audit `DB_READ_ROUTE_DECISION` (tenant/plugin/trace/decision/code/lag_ms/lag_source/reason), `MODE_CHANGE`, denial, credential events — chỉ field không-PII. `log_statement='all'` ghi literal SQL có thể chứa PII → luôn bind parameter, che/redact log sink, retention; **không tuyên bố "không log PII"**. Mã reopen bổ sung: `CROSS_PLUGIN_DATA_REST_FORBIDDEN`, `PLUGIN_ENTITY_TYPE_MISMATCH`, `PLUGIN_DATA_ACCESS_STRING_FORBIDDEN`, `CROSS_PLUGIN_GRPC_UNAVAILABLE`, `CROSS_PLUGIN_EVENT_DUPLICATE`. Enum fail-closed 6 mã ở mục 6.

## 11. Scale-out — trạng thái thật (KHÔNG tuyên bố đã scale được)

**Chưa chứng minh.** Thiết kế nghiêng về "CÓ có điều kiện", nhưng bằng chứng hiện tại: phép thử **interleave 2 tenant trên cùng instance PASS** (compile/schema resolve), **load test tăng replica 1→N: Not Run** (replica container `postgres-replica` ở trạng thái Created, cổng 5433 đóng); tồn tại **2 cache process-local** (`KioskSecurityService` failed-attempt/lockout/session, `OrgDirectoryService` org cache TTL 60s) và **`TenantJpaContext` dùng `static ThreadLocal<UUID>`** — blocker scale-out; 6 registry/cache khác (`DedicatedTenantDatasourceFactory`, `TenantDatabaseRegistryReader`, `TenantCacheIndex`, `CrossPluginWriteHandlerRegistry`, `PluginDescriptorRegistry`, `TenantRequestContext`) cần refactor/invalidation cụ thể. K8s base `replicas: 2` là cấu hình, không phải HPA tự động trong phạm vi chứng minh này.

Kết luận được phép ghi trong docs/TR: **KHÔNG — chưa proven**, điều kiện block + owner: `TenantJpaContext` → request-scoped (Developer runtime); 2 cache plugin-local → Redis keyed `(tenant, ...)` (plugin owner); 6 registry/cache → plan invalidate §8.2.1 (Developer/SRE); load N>1 + evidence → QA (V-S21-92). Chỉ đổi thành "CÓ" khi có throughput/latency/error đo được, 0 cross-tenant leak, 0 REST data call-site trong lúc scale, nhúng trong **một** `TR-S21-001`. Không bịa số liệu; ngưỡng pass chờ O-R21-05.

## 12. Phát triển và kiểm thử local

- PostgreSQL 16.x + Redis thật; **cấm H2/mock DB** cho luồng chính. `npm run infra` (primary + Redis); profile nặng (`pgbouncer`, `storage`, `vault`, `replica`, `kafka`) bật riêng khi cần (`docker compose --profile ... up -d ...`).
- Build/compile theo 6 bước mục 4.2; test repository/injection trên PostgreSQL thật; không viết `.spec.ts`.
- Harness QA còn hiện hành: `scripts/qa/s21/run_t21_3container_e2e.ps1`, `scripts/qa/s21/run_q13_backup_restore_health_e2e.ps1`, `scripts/qa/s21/verify_views_security.sql` — QA chạy và ghi `TR-S21-001`; guide này **chưa chạy** lệnh nào.
- Không tự tạo TR thứ hai; mọi retest tăng version trong TR canonical duy nhất.

## 13. UI Sprint 21 — N/A có lý do

Sprint 21 không phát sinh màn hình/route/component/i18n key/`id` mới. Rework là backend/hạ tầng (Entity/Repository, gRPC/Kafka, fail-closed, stateless/pool, phép thử tải); bằng chứng là grep/build/log/load-test nhúng trong TR, **không có ảnh UI để chụp**. AC-S21-16/17 và AC-S21-18/19/20 đều N/A cho UI. Nếu PM mở UI sau, phải có `DES-UI` riêng + Desktop/Mobile test, 0 `console.error`, `#id` ổn định, i18n 100%. Nguồn: [DES-UI 0.9.1](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md).

## 14. Checklist trước khi mở PR plugin

- [ ] Tenant từ `TenantContext`/token; không static/singleton; pool/cache key `(tenant, plugin, generation)`.
- [ ] `@Entity`/`@Column`/`PanacheRepositoryBase`/`@RegisterEntity` theo plugin; grep `PluginSqlQuery|SqlBuilder|queryPage(string)|ResponseKey-map-data` = 0; mọi predicate động là bound param, không nối input; `pageThrough` cho bulk/cross-plugin.
- [ ] Cross-plugin data chỉ gRPC canonical `cross_plugin_v1.proto` (typed, mTLS) hoặc Kafka/outbox; grep REST data call-site (`@Path` + path-string) = 0; HTTP chỉ A1–A9 control-plane.
- [ ] Ghi primary; read replica đủ điều kiện + RYW L1/L2; fail-closed 6 mã; không stale; audit `DB_READ_ROUTE_DECISION`.
- [ ] Config/mode/kill switch đúng (`plugin.data.mode`, `plugin.data.direct-enabled`, `openerp.plugin.db.direct-enabled`); rollback về `GATEWAY` gRPC, không REST proxy.
- [ ] Manifest 2.2: 0 `queries`/`table`/`columns` descriptor; migration checksum/rollback/destructive đúng; Entity Registry khớp.
- [ ] Không DDL/`SET ROLE`/superuser runtime; đọc view chỉ `core_read`/`api_*_v` đúng tenant; không log secret/PII.
- [ ] Scale-out: ghi rõ `KHÔNG proven` + blocker/owner nếu chưa có load test; không tuyên bố scale được.
- [ ] Test PostgreSQL/Redis thật; ghi phần chưa chạy; item `In Review`, không tự Done/QA Pass.

## 15. Tham chiếu

- [CONF-S21-001](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.4** · [ADR-S21-004](../sprints/sprint_21_plugin_direct_db/05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.6** · [REV-S21-003](../sprints/sprint_21_plugin_direct_db/09_review/05_REV-S21-003_independent_design_recheck.md) **1.5 PASS** · [TR-S21-001](../sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md) **3.0 PASS sign-off** · [REV-S21-002](../sprints/sprint_21_plugin_direct_db/09_review/02_REV-S21-002_pm_dod_gate.md) **5.0 CLOSED**.
- [DES-ARCH 0.16](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) · [DES-DB 0.15](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) · [DES-API 1.7](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) · [DES-UI 0.9.1](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md).
- [Deployment guide](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md) · [Plugin Manager infrastructure](../07_deployment_guides/plugin_manager_infrastructure_guide.md) · [Tạo plugin mới](create_new_plugin_guide.md) · [coding standards](coding_standards.md).
- Code thật: `plugins/persistence-spi/pom.xml` (artifact `plugin-persistence-spi`), `plugins/sdk/src/main/proto/cross_plugin_v1.proto`, `plugins/*/src/main/java/.../{entity,repository}/`, `plugins/*/src/main/resources/application.properties` (PU `pu-<plugin>`), `src/backend/src/main/java/com/vn9melody/openerp/core/enums/PluginDbReadFailureCode.java`, `src/frontend/shared/enums/plugin-db-read-failure-code.enum.ts`, `src/frontend/{web,mobile}/public/i18n/{vi,en}.json`, `scripts/qa/s21/`.
