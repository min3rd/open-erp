# TASK-599 — SDK direct client, pool/quota/replica

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-599 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — SDK direct pool/quota/replica; AC-S21-09/10 Pass (replica fail-closed 4/4) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-596, TASK-597, TASK-598, TASK-601 / TASK-600, TASK-609, TASK-611 / FEAT-71 |
| Write scope / baseline | `plugins/sdk/pom.xml`, `plugins/sdk/src/main/java/.../data/**`, test `.../data/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

`PluginDbClient` parameterized query/update/transaction; pool per tenant/plugin; quota/timeout/row limit; primary write/replica read/read-after-write; validate `session_user`/`op_plugin_tenant`; không log secret.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-08, AC-S21-09, AC-S21-10 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Direct suite 16/16 PASS trên PostgreSQL 16.16 thật; unit contract/redaction PASS; E2E Core control plane Not Run |

## 3. Các thao tác

- [x] Thêm dependency JDBC/pool; config endpoint/secret/pool size/timeout.
- [x] Tạo `PluginDbClient`/`PluginDbConnectionManager`; chỉ parameterized, cấm nối chuỗi SQL.
- [x] Validate session identity; quota/row limit; replica fallback/read-after-write.
- [x] Test direct query/write schema, cross-tenant denied, DDL denied, injection, pool exhaustion, revoke.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation, 4 khuôn mẫu API (SDK không phát HTTP API), i18n/Zero-Emoji/stable ID nếu có UI (N/A).
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f plugins/sdk/pom.xml -DskipTests -q package` | **PASS** exit 0 | `logs/sprint21-dev/sdk-package-final.log` |
| `mvn -f plugins/sdk/pom.xml test` | **PASS** 35/35, 0 failure/error, exit 0; có direct suite 16/16 trên PostgreSQL 16.16 thật | `logs/sprint21-dev/sdk-test-final-2.log`; `plugins/sdk/target/surefire-reports/` |
| `mvn -f plugins/sdk/pom.xml -Dtest=PluginDbDirectIntegrationTest test` | **PASS** 16/16, 0 failure/error; 129.2 s; database `sdk_s21_*` tạo/xóa trong test | `logs/sprint21-dev/sdk-direct-test-final.log` |

## 5. Bàn giao và lịch sử

### 5.1. File đã đổi

- `plugins/sdk/pom.xml` — thêm `org.postgresql:postgresql`, `com.zaxxer:HikariCP:6.3.3`, `jackson-datatype-jsr310`.
- `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/`:
  - `PluginDbConnectionManager.java` — pool per `(tenant, plugin, credential)`; issue/reissue/evict/revoke; validate `current_user`/`session_user`/`public.op_plugin_tenant()`/`current_schemas`; session `search_path`/timeout/`application_name`; không set GUC SUSET.
  - `PluginDbClient.java`, `PluginDbSession.java`, `RowMapper.java` — query/update/transaction parameterized; `setMaxRows(max_rows+1)`; timeout; writes primary; read-after-write window; SQLSTATE map (`42501`, `57014`, `53300`, …).
  - `PluginDbConnectionDescriptor.java`, `PluginDbEndpoint.java`, `PluginDbSessionSettings.java`, `PluginDbLimits.java`, `PluginDbSettingsStatus.java`, `SecretString.java`, `PluginDbHealth.java`, `PluginDbHealthSummary.java`, `PluginDbHealthStatus.java` — descriptor theo DES-API §4.2/§14.2, **không có `mode`**; health Q13 dạng object.
  - `PluginDbCredentialProvider.java`, `HttpPluginDbCredentialProvider.java`, `PluginDbCredentialPurpose.java` — adapter control plane `POST /api/v1/internal/plugin-db/{pluginKey}/connections` + `DELETE .../{credentialId}`; `Cache-Control` không áp dụng phía client; không log secret/body.
  - `PluginDataSettings.java`, `PluginDataSettingsProducer.java` — `plugin.data.mode`, kill switch `plugin.data.direct-enabled` (fallback Core `openerp.plugin.db.direct-enabled`), timeout/pool/TTL; alias `plugin.db.*` theo DES-API §15 khi có.
  - `PluginDbErrorCode.java`, `PluginDataJson.java`.
- Test:
  - `plugins/sdk/src/test/java/.../data/PluginDbDirectIntegrationTest.java` (16 case, PostgreSQL thật).
  - `plugins/sdk/src/test/java/.../data/SdkTestDatabase.java` (helper tạo/xóa DB/role/schema riêng).
  - `plugins/sdk/src/test/java/.../data/PluginDbContractSerializationTest.java`.
  - `plugins/sdk/src/test/java/.../data/HttpPluginDbCredentialProviderTest.java`.

### 5.2. Kết quả thực tế

- Direct query/write chỉ trong schema `search_path`; `current_schema()` trả schema plugin.
- Read sau write trong cửa sổ đi primary; hết cửa sổ đi replica (2 database thật khác nhau).
- Cross-tenant đọc schema tenant khác bị `42501` → `PLUGIN_DB_PERMISSION_DENIED`.
- DDL runtime (`CREATE TABLE`) bị `42501` → `PLUGIN_DB_PERMISSION_DENIED`.
- Injection: tham số `' OR 1=1 --` được bind, không đổi kết quả; update với tham số độc hại affected 0.
- Row limit (`max_rows=1`) → `PLUGIN_DB_ROW_LIMIT_EXCEEDED`; statement timeout 200 ms → `PLUGIN_DB_TIMEOUT`.
- Pool max 1 + connection timeout 300 ms → `PLUGIN_DB_QUOTA_EXCEEDED` (DES-API §16, HTTP 429).
- Revoke: pool bị evict, control-plane revoke được gọi, kết nối mới fail `PLUGIN_DB_CONNECTION_UNAVAILABLE`.
- `op_plugin_tenant()` lệch tenant → `PLUGIN_DB_IDENTITY_MISMATCH`; settings `PENDING_DBA` → `PLUGIN_DB_LOG_SETTINGS_PENDING`; contract `2.0` → `PLUGIN_DB_CONTRACT_UNSUPPORTED`.
- Replica lỗi → fallback primary; `strict_replica=true` → `PLUGIN_DB_REPLICA_UNAVAILABLE`.
- Transaction rollback giữ dữ liệu nguyên; health trả `PluginDbHealthSummary` 4 field (không scalar).
- Descriptor/endpoint `toString()` redacted; JSON descriptor không có field `mode`.

### 5.3. Not Run / Blocked

- E2E cấp credential với Core control-plane thật (`PluginDbConnectionResource`, Package D): **Not Run** — resource chưa có trong working tree tại thời điểm Package F; HTTP adapter được test bằng envelope local + fake provider.
- `TenantContext.dataAccessMode` theo DES-ARCH §10: **Blocked ngoài write scope** — `runtime/TenantContext.java`/filter không thuộc `data/**`; hiện mode lấy từ `plugin.data.mode` + kill switch (đúng yêu cầu Package F). Cần task follow-up nếu muốn mode theo request.
- mTLS control-plane (`plugin.db.require-mtls`, CA/cert), `sslrootcert`/client cert cho PostgreSQL, PgBouncer session pooling, DEDICATED DB, replica lag measurement: **Not Run / Blocked** theo DES-ARCH (S-03/S-11/S-21); QA bước 08.
- QA/reviewer độc lập, TR-S21-001, DoD: **Not Run** — không phải việc Developer.
- Một lần chạy full suite gặp `SocketTimeoutException` khi admin mở connection tới PostgreSQL trong `@BeforeEach` (container chịu tải từ tiến trình song song), không phải assert code; rerun sạch PASS 35/35. Ghi nhận là flake hạ tầng, không tuyên bố bỏ qua.

### 5.4. Rủi ro / điểm cần Architect-PM xác nhận

1. **Mode theo request:** DES-ARCH §10 nói `TenantContext.dataAccessMode`, nhưng `runtime/**` ngoài write scope. Hiện `plugin.data.mode` là cấu hình tĩnh; cần thống nhất follow-up trước khi QA test đổi mode theo tenant.
2. **Tên config:** SDK giữ prefix hiện hữu `plugin.data.*` và bổ sung alias `plugin.db.control-url/contract-version/request-timeout-ms/pool.max-size/statement-timeout-ms/read-after-write-window-ms`; các key `plugin.data.*` khác (pool idle/lifetime, kill switch) chưa có alias. Architect xác nhận bảng key cuối cùng trong DES-API §15.
3. **Named query DIRECT:** ADR-003 nói direct dùng SQL/ORM và descriptor query bị retire. `DirectPluginDataAccess` trả `410 PLUGIN_DATA_PROTOCOL_RETIRED` nếu không có `PluginQueryRegistry`; 9 plugin vẫn chạy GATEWAY mặc định.
4. **TLS/options descriptor:** `options`/`sslmode` được dùng một phần (`sslmode` allowlist); `sslrootcert`/client cert chưa map. Production `verify-full` cần hạ tầng CA; QA xác nhận.
5. **Pool lifecycle:** replica pool lazy-create và cache lỗi đến khi pool refresh; retry sau sự cố replica cần evict/refresh từ Core hoặc chu kỳ credential mới.

### 5.5. Bước tiếp

- PM giao reviewer/QA kiểm direct suite + contract; QA bổ sung E2E Core control plane khi Package D sẵn sàng.
- Không tự chuyển Done; chờ reviewer/QA xác nhận.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Package F: JDBC/Hikari pool per tenant/plugin; `PluginDbClient`; identity/quota/timeout/row limit; primary/replica/read-after-write; credential HTTP adapter; direct suite 16/16 + unit PASS; `In Review`, ghi Blocked/Not Run | HANDOFF-S21-008 1.0 Package F; DES-ARCH/API/DB 0.6/0.7; ADR-002 0.7 |
