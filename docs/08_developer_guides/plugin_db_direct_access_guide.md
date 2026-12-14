# Plugin Truy Cập CSDL Trực Tiếp — Hướng Dẫn Developer (Sprint 21)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | DEV-PLUGINDB-001 / Developer guide / Sprint 21 — plugin direct DB |
| Trạng thái / phiên bản / cập nhật | **Draft (In Review) — hướng dẫn kỹ thuật, không thay QA/Design ready** / 1.1 / 2026-12-12 |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Đầu vào | [CONF-S21-001](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [DES-DB-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12**; [DES-ARCH-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12**; [DES-API-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4**; [ADR-S21-001](../sprints/sprint_21_plugin_direct_db/05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../sprints/sprint_21_plugin_direct_db/05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../sprints/sprint_21_plugin_direct_db/05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [REV-S21-001](../sprints/sprint_21_plugin_direct_db/09_review/01_REV-S21-001_independent_design_review.md) **1.6** |
| Đọc trước / đọc tiếp | [create_new_plugin_guide.md](create_new_plugin_guide.md), [coding_standards.md](coding_standards.md) / [plugin_db_direct_access_deployment_guide.md](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md) |

> [!IMPORTANT]
> **Trạng thái áp dụng.** Thiết kế DB/API/runtime 0.12/1.4 đã được reviewer độc lập `REV-S21-001` 1.6 kết luận **PASS**; `CONF-S21-001` 1.3 duyệt phạm vi 100% gồm A1 (M-12 Phương án B), A2 (PII contract view allowlist) và A3 (PgBouncer `session` + `auth_query`, MinIO, Vault, replica, Prometheus, plugin-side health/backup/restore client, S-30). SDK direct-access và plugin-side client đã có trong working tree, nhưng **API/runtime/E2E chưa được QA bước 08**; UI Sprint 21 là **N/A có lý do**. Guide này mô tả contract đã duyệt và cách dùng SDK; không tuyên bố QA Pass, không thay `TR-S21-001`.

## 1. Mục đích và người đọc

Guide dành cho developer đang:

- Viết plugin mới cần đọc/ghi dữ liệu nghiệp vụ trong schema của chính plugin.
- Chuyển plugin hiện hữu từ mô hình zero-DB (gọi `PluginDataClient` qua Gateway/gRPC) sang direct DB.
- Cần hiểu descriptor, pool, tenant context, quyền, migration và backup/restore trước khi sửa code.

Sau khi đọc, developer phải trả lời được: plugin lấy tenant từ đâu, dùng role/schema nào, được phép SQL gì, cấu hình mode nào, migration do ai chạy, và khi nào phải dừng để hỏi Architect/PM.

## 2. Mô hình chuyển đổi: zero-DB sang direct DB

Sprint 21 chuyển data plane của plugin từ giao thức trung gian sang **JDBC trực tiếp tới PostgreSQL**, nhưng giữ nguyên các bất biến multi-tenant. Hai mô hình cùng tồn tại trong giai đoạn dual-mode:

| Khía cạnh | Zero-DB (GATEWAY — legacy) | Direct DB (DIRECT) |
| :--- | :--- | :--- |
| Đường dữ liệu | `PluginDataClient` → Gateway/gRPC → Core thực thi query | Plugin mở JDBC pool riêng → PostgreSQL |
| Credential | Service token ngắn hạn; không có DB credential | Connection descriptor ngắn hạn có role/password một lần |
| Role DB | Core dùng role nội bộ / `SET LOCAL ROLE <schema>_app` | Login role `pdb_<tenant8>_<pluginhash8>_<gen8>`, member role ổn định |
| Schema | Core sở hữu, chạy query thay plugin | Vẫn do Core sở hữu; plugin chỉ query schema `tenant_<id8>_<plugin>` của mình |
| DDL runtime | Core quản lý | **Cấm**; role DB từ chối `CREATE/ALTER/DROP` |
| Đọc Core | Qua gateway | Chỉ qua `core_read.*` view read-only (owner `openerp_meta`), đúng tenant |
| Đọc plugin khác | Qua gateway | Chỉ qua contract view `api_*_v` được Core provision; ghi chéo qua Kafka/outbox (S-30 legacy chỉ dùng cho drill rollback `PROXY` trước P4) |
| Rollback | Mặc định | `plugin.data.mode=GATEWAY` và/hoặc kill switch toàn cục `openerp.plugin.db.direct-enabled=false` |

Bất biến không đổi:

1. Tenant chỉ lấy từ request/token đã xác thực, không từ body/query/header client.
2. Mọi truy vấn chỉ trong schema của `(tenant, plugin)`; không đọc bảng gốc Core, không đọc tenant/plugin khác.
3. Runtime plugin không DDL, không `SUPERUSER`, không `BYPASSRLS`, không `CREATEDB`, không `CREATEROLE`.
4. Contract view/`core_read` là read-only; ghi chéo chỉ qua Kafka/outbox.
5. Mọi thay đổi credential/mode/migration/backup/restore/health đều có audit.

Nguồn chuẩn: [DES-ARCH-S21-001 mục 12](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md), [ADR-S21-001](../sprints/sprint_21_plugin_direct_db/05_solutions/02_ADR-S21-001_plugin_db_access_model.md).

### 2.1. Chuỗi rollout mode và fail-closed

Thứ tự chuyển đổi bắt buộc cho từng plugin: **`GATEWAY` → `SHADOW_READ` → `DIRECT` → `GATEWAY` (rollback)**.

| Bước | Điều kiện vào | Hành vi | Khi lỗi |
| :--- | :--- | :--- | :--- |
| `GATEWAY` | Mặc định; plugin chưa migrate read/write | Chỉ đi gateway theo `queryId` + `gatewayParams`; SQL direct bị bỏ qua | Fail-closed về `GATEWAY` nếu config mode lạ |
| `SHADOW_READ` | Read call-site đã có cặp `queryId` + `PluginSqlQuery` | Chạy gateway **và** direct read, luôn trả kết quả gateway; so sánh hash/count, ghi metric fallback/mismatch | Direct lỗi không được thay kết quả trả client; mismatch phải bằng 0 mới được chuyển tiếp |
| `DIRECT` | Shadow `fallback=0`, `mismatch=0`; contract view/grant đủ; credential `ACTIVE` | Chỉ chạy SQL/ORM direct qua `PluginDbClient`/`PluginDbSession` | Không tự fallback gateway trong `DIRECT`; lỗi trả mã `PLUGIN_DB_*` chuẩn hóa |
| `GATEWAY` (rollback) | Sự cố direct diện rộng | Đặt `plugin.data.mode=GATEWAY`, `plugin.data.direct-enabled=false`; đóng pool direct; dữ liệu không đổi | Không cần sửa call-site, không migrate ngược |

- Cấu hình SDK thực tế là **`plugin.data.mode`** (giá trị `GATEWAY`/`SHADOW_READ`/`DIRECT`, giá trị lạ fail-safe về `GATEWAY`); Core đọc/ghi mode qua `tenant_plugins.data_access_mode` và endpoint mode API. Work order/tài liệu cũ đôi khi gọi tắt là `openerp.plugin.data.mode`; **không** có key runtime nào khác ngoài `plugin.data.mode`.
- Kill switch hai lớp: `plugin.data.direct-enabled=false` (cục bộ plugin) và `openerp.plugin.db.direct-enabled=false` (Core, in-process) — Core `false` **luôn** ép `GATEWAY` kể cả khi plugin bật direct.
- `GATEWAY`/`SHADOW_READ` **cấm** call-site gọi thẳng `PluginDbClient` cho read đã migrate; gọi thẳng sẽ vô hiệu mode/rollback và vi phạm AC-S21-13.
- Đổi mode qua `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode` có preflight (manifest `database.access=DIRECT`, contract view/grant đủ, credential cấp được, không migration/rotation đang chạy) và audit `MODE_CHANGE`; xem mục 8.3.

## 3. Kiến trúc runtime và luồng cấp credential

```mermaid
sequenceDiagram
    participant UI as Request đã xác thực
    participant P as Plugin runtime
    participant C as Core control plane
    participant S as Secret store
    participant D as PostgreSQL

    UI->>P: request + tenant context
    P->>P: TenantContext (request-scoped)
    P->>C: issue credential (service token)
    C->>C: verify token/ledger/policy
    C->>D: SET LOCAL ROLE openerp_control; CREATE ROLE pdb_* NOLOGIN
    C->>C: chờ DBA settings_status=APPLIED
    C->>D: ALTER ROLE pdb_* LOGIN; ghi mapping/credential
    C->>S: lưu secret
    C-->>P: descriptor (Cache-Control: no-store)
    P->>D: mở pool; validate session_user + op_plugin_tenant()
    P->>D: parameterized SQL trong schema của mình
```

Thành phần liên quan:

| Thành phần | Vai trò |
| :--- | :--- |
| `PluginDbConnectionService` (Core) | Xác thực plugin identity, kiểm ledger/policy/quota, cấp/rotate/revoke descriptor |
| `PluginDbRoleControlService` (Core) | DDL role qua `SET LOCAL ROLE openerp_control` trong transaction ngắn, audit |
| `PluginDbDbaSettingsJob` (DBA/ops) | Áp GUC SUSET cho role động; dừng job thì role mới fail-closed |
| `PluginDbProvisioner` (Core) | Kết nối `openerp_provisioner` cho migration/provisioning |
| `PluginDbConnectionManager` (SDK) | Pool per `(tenant, plugin)` gắn với credential generation hiện hành; issue/reissue; evict; health |
| `PluginDbClient` (SDK) | Query/update/transaction parameterized; row limit; read/write routing |
| `PluginDataAccess` (SDK) | Facade chọn `GATEWAY`/`DIRECT`/`SHADOW_READ`; giữ tương thích plugin cũ |

### 3.1. Descriptor

Descriptor do Core cấp, là dữ liệu **ngắn hạn** cho một generation credential:

| Nhóm | Trường chính | Ghi chú |
| :--- | :--- | :--- |
| Contract | `contract_version`, `credential_id`, `generation` | Version hiện hành `1.0`; lệch → `PLUGIN_DB_CONTRACT_UNSUPPORTED` |
| Danh tính | `tenant_id`, `plugin_key`, `schema`, `role` | Core sinh từ token/ledger; plugin không gửi |
| Endpoint | `primary`, `replica` (nullable) | `sslmode` tối thiểu `require`; production khuyến nghị `verify-full` |
| Session | `search_path`, timeout, `application_name` | `search_path` chỉ gồm schema plugin + `pg_catalog` |
| Limits | `max_pool_size`, `max_rows`, `read_after_write_window_ms` | Policy per `(tenant, plugin)` |
| Expiry | `expires_at` | TTL mặc định 900 giây; không dùng sau hạn |

**Không** đưa descriptor/password vào log, metric, trace, error message hay file cấu hình. DTO secret phải redacted; response phải `Cache-Control: no-store`.

### 3.2. Kiểm chứng kết nối trước khi dùng

Sau khi mở connection, SDK kiểm:

```sql
SELECT current_user, session_user, public.op_plugin_tenant();
```

Kỳ vọng: `current_user = session_user = role` trong descriptor và `op_plugin_tenant()` trả đúng `tenant_id`. Lệch → đóng pool, lỗi `PLUGIN_DB_IDENTITY_MISMATCH`; không fallback sang tenant khác.

`settings_status` phải là `APPLIED` trước khi pool được mở. Nếu `PENDING_DBA`, Core trả `PLUGIN_DB_LOG_SETTINGS_PENDING` thay vì descriptor — đây là fail-closed có chủ đích, không phải lỗi cấu hình plugin.

## 4. Tenant context

| Runtime | Nguồn tenant hợp lệ | Không được dùng |
| :--- | :--- | :--- |
| `SAAS` container | Core gateway header từ token đã xác thực + service token | Body/query/header do client tự gửi |
| `SINGLE_COMPANY` in-process | `InProcessRequestContext` do Core filter tạo | Header client, static/global |
| Background job | Job context/`TenantJpaContext.withTenant` với tenant rõ ràng | Job không tenant cho dữ liệu tenant |
| Platform admin | Platform context riêng | Dùng platform token cho dữ liệu plugin |

Quy tắc code:

- `TenantContext` là request-scoped; cấm lưu vào static field hoặc singleton.
- Pool/cache key phải có đầy đủ `tenant_id` + `plugin_key` và gắn credential generation hiện hành; không có pool toàn cục. Khi rotation/revoke, đóng pool và tạo lại theo generation mới.
- Direct path **không** set `app.current_tenant_id` và không dựa vào GUC; tenant được xác định bởi role binding `pdb_*` và `op_plugin_tenant()`.
- In-process không được để plugin đọc context của request khác.

## 5. SDK facade và ví dụ

### 5.1. Chọn entry point

| Entry point | Dùng khi | Trạng thái |
| :--- | :--- | :--- |
| `PluginDataAccess` | Plugin cũ còn named-query descriptor; cần route theo mode | Có trong SDK working tree |
| `PluginDataClient` | Tương thích 9 plugin hiện hữu | Có, `@Deprecated`; sẽ bỏ sau P4 |
| `PluginDbClient` | Code mới dùng SQL parameterized/transaction | Có trong SDK working tree |
| `PluginDbSession` | ORM/native JDBC cần connection do caller quản | Có trong SDK working tree |
| `PluginDbDataSourceProvider` | ORM per tenant theo thiết kế | **Đề xuất** — chưa có trong working tree; dùng `PluginDbSession` trước |

### 5.2. Call-site đọc/ghi mới: `PluginSqlQuery` và `queryPage`

Read call-site mới khai báo đồng thời `queryId` (descriptor cho gateway) và `PluginSqlQuery` (SQL direct), để facade chọn đúng nhánh theo mode. Dùng factory thật trong `plugins/sdk/.../data/PluginSqlQuery.java`:

| Factory | Dùng cho | Ghi chú |
| :--- | :--- | :--- |
| `PluginSqlQuery.read(sql, args...)` / `read(sql, List<?>)` | Read không phân trang | `args` positional, **không nối chuỗi** |
| `PluginSqlQuery.readPage(sql, countSql, args, countArgs)` | Read phân trang | `countSql` bắt buộc; page + count chạy **cùng một connection** |
| `PluginSqlQuery.write(sql, args...)` | INSERT/UPDATE/DELETE không cần row | Trả affected rows |
| `PluginSqlQuery.writeReturning(sql, args...)` | Write có `RETURNING` | Trả row đã chuẩn hóa; dùng `writeReturningMaps`/`queryMapsPrimary` |

```java
// Dual-mode read: gateway dùng queryId, direct dùng SQL + bind args.
PluginQueryResult page = dataAccess.query(
        "catalog.items.by.type",
        PluginSqlQuery.readPage(
                "SELECT id, code, name FROM api_catalog_item_v "
                        + "WHERE type_id = ? AND status = ? ORDER BY sort_order, id LIMIT ? OFFSET ?",
                "SELECT count(*) FROM api_catalog_item_v WHERE type_id = ? AND status = ?",
                List.of(typeId, status, size, offset),
                List.of(typeId, status)),
        Map.of("typeId", typeId, "status", status, "page", page, "size", size));
```

```java
// Direct engine: page + count trên một connection, trả PageResult(rows,totalRows).
PageResult<Map<String, Object>> page = db.queryMapsPage(
        pageSql, countSql, List.of(typeId, status, size, offset), List.of(typeId, status), false);
long totalRows = page.totalRows(); // KHÔNG dùng rows.size()
```

- `PluginDbClient.queryPage(...)`/`queryMapsPage(...)` và `PluginDbSession.queryPage(...)` giữ semantics gateway `page` 0-based (`offset = page * size`); count SQL phải cùng predicate/tenant với page SQL.
- Write có `RETURNING` phải đi `writeReturning`/`queryMapsPrimary`; **không** gọi `update()` rồi bỏ row.
- **Normalization parity** với gateway `PluginDataExecutor.plain(Object)` (nếu lệch, shadow hash mismatch dù dữ liệu đúng): `Timestamp`/`OffsetDateTime`/`LocalDateTime`/`Instant` → ISO string; `LocalDate`/`Time`/`OffsetTime` → string; `byte[]` → Base64; `Array` → `List<String>`; `PGobject` → `getValue()`; `Number`/`Boolean`/`String` giữ nguyên.
- **Cấm** `SELECT *` trong query trả client hoặc cross-plugin; liệt kê cột tường minh.
- **Cấm** hardcode `size = 100` hoặc chỉ đọc trang 1 khi nạp dữ liệu liên plugin/bulk/export; dùng vòng `pageThrough` (như `CatalogGateway.pageThrough`, `FormCatalogService.pageThrough`, `MergeContextService.pageThrough` — test thật đã chứng minh lấy đủ 205 row > 200, không cắt ở 100).
- **Cấm** nối chuỗi SQL từ input; identifier lấy từ hằng số/allowlist, giá trị bind qua `PreparedStatement`.

### 5.3. Ví dụ SQL parameterized

```java
@ApplicationScoped
public class InvoiceRepository {

    @Inject
    PluginDbClient db;

    public List<InvoiceRow> findOpen(int limit) {
        return db.query(
                "SELECT id, code, total FROM invoice WHERE status = ? ORDER BY code LIMIT ?",
                row -> new InvoiceRow(
                        row.getObject("id", java.util.UUID.class),
                        row.getString("code"),
                        row.getBigDecimal("total")),
                "OPEN", limit);
    }

    public int markPaid(java.util.UUID invoiceId) {
        return db.transaction(session -> {
            int updated = session.update(
                    "UPDATE invoice SET status = ? WHERE id = ? AND status = ?",
                    "PAID", invoiceId, "OPEN");
            session.update(
                    "INSERT INTO invoice_event (invoice_id, event_type, created_at) VALUES (?, ?, now())",
                    invoiceId, "PAID");
            return updated;
        });
    }
}
```

- `query` định tuyến replica ngoài cửa sổ read-after-write; `queryPrimary` ép primary; `update`/`transaction` luôn primary và mở cửa sổ read-after-write sau commit.
- Row limit lấy từ descriptor; vượt → `PLUGIN_DB_ROW_LIMIT_EXCEEDED`.
- Transaction tự commit/rollback và trả connection về pool.

### 5.4. Ví dụ facade tương thích

```java
@Inject
PluginDataAccess dataAccess;

PluginQueryResult result = dataAccess.query("invoice.findOpen", Map.of("status", "OPEN"));
```

Trong `DIRECT`, named-query descriptor chỉ còn chạy được nếu có `PluginQueryRegistry` (transitional). Không có registry → `410 PLUGIN_DATA_PROTOCOL_RETIRED`. Code mới phải dùng `PluginDbClient` với SQL/ORM, không thêm named-query mới.

### 5.5. ORM/native JDBC

```java
try (PluginDbSession session = db.session()) {
    // Dùng session.connection() để cấu hình ORM/native JDBC.
    // Không lấy DataSource toàn cục, không dùng EntityManager của Core.
}
```

- ORM/Hibernate (nếu dùng) phải resolve tenant từ `TenantContext`, không từ GUC.
- Không join transaction với Core; không inject `EntityManager` Core.
- Caller-owned session phải đóng; không giữ connection qua request không cần thiết.

## 6. Quy tắc SQL/ORM

### 6.1. Bắt buộc

| Quy tắc | Lý do |
| :--- | :--- |
| Mọi giá trị bind qua `PreparedStatement` (`?` + tham số) | Chống SQL injection; `log_parameter_max_length=0` chỉ bảo vệ bind |
| Identifier (bảng/cột) lấy từ allowlist/hằng số trong code | Không nối chuỗi từ input |
| Chỉ schema của plugin; tên schema do role `search_path` quyết định | Không qualify chéo schema |
| `LIMIT`/row limit theo policy | Tránh kéo toàn bảng |
| Write qua `PluginDbClient.update/transaction` | Đảm bảo primary + read-after-write |
| Lỗi map sang `PluginDbErrorCode` chuẩn | Frontend/i18n và audit thống nhất |

### 6.2. Cấm

- Cấm DDL runtime: `CREATE/ALTER/DROP/TRUNCATE/GRANT/REVOKE/COMMENT`, `SET ROLE`, `SET SESSION AUTHORIZATION`.
- Cấm dùng `Statement`/nối chuỗi SQL; cấm `SELECT *` cho API trả client khi không kiểm soát cột.
- Cấm đọc bảng gốc Core, bảng platform-admin, schema plugin khác hoặc tenant khác.
- Cấm tự tạo/grant/drop contract view; cấm tự cấp quyền cho role khác.
- Cấm lưu credential ra file/DB/cache bền; cấm log password/connection string.
- Cấm dùng superuser hoặc role `openerp_migrator`/`openerp_control` cho runtime.

Quyền DDL bị chặn bởi **role DB**, không phải bởi kiểm tra chuỗi trong SDK. Plugin cố DDL sẽ nhận `42501` → `PLUGIN_DB_PERMISSION_DENIED` (HTTP 403).

### 6.3. Mapping lỗi SQLSTATE (SDK)

| SQLSTATE | Mã SDK | HTTP |
| :--- | :--- | ---: |
| `42501` | `PLUGIN_DB_PERMISSION_DENIED` | 403 |
| `28P01`, `28000`, `3D000` | `PLUGIN_DB_CONNECTION_UNAVAILABLE` | 503 |
| `57014` | `PLUGIN_DB_TIMEOUT` | 504 |
| `53300` | `PLUGIN_DB_QUOTA_EXCEEDED` | 429 |
| `23505`, `23503`, `23514`, `23502` | `PLUGIN_DB_CONSTRAINT_VIOLATION` | 409 |
| `40001`, `40P01` | `PLUGIN_DB_TRANSACTION_CONFLICT` | 409 |
| Khác | `PLUGIN_DB_QUERY_FAILED` | 500 |

Không trả SQL/stacktrace chứa dữ liệu cho client; error message generic, params chỉ mã chuẩn hóa.

## 7. Contract view và allowlist đọc chéo

Đọc chéo plugin **chỉ** qua **contract view read-only** do Core provision. Tuyệt đối **không** đọc/ghi bảng gốc của plugin khác, không tạo/grant/drop view, không dùng `SELECT *`.

### 7.1. Quy tắc chung

| Hạng mục | Quy tắc |
| :--- | :--- |
| Khai báo | Manifest producer/consumer khai báo `cross_plugin_reads` với `producer`, `contract` (dùng gạch dưới, ví dụ `employee_identity`), `view`, `columns[]`, `version`, `data_classification` |
| View | `api_<contract>_v`, owner `openerp_meta`, `security_barrier=true`, `REVOKE ALL ... FROM PUBLIC` |
| Cột | Allowlist cột tường minh trong manifest và trong DDL `CREATE VIEW`; không `SELECT *`, không PII ngoài contract |
| Lọc tenant | View dùng `WHERE <alias>.tenant_id = public.op_plugin_tenant()`; view `TENANT_OR_SYSTEM` dùng `WHERE tenant_id IS NULL OR tenant_id = public.op_plugin_tenant()` và expose `tenant_id` (`NULL` cho system) |
| Danh tính | Cô lập theo `session_user`/`op_plugin_tenant()`, không theo GUC `app.*`; thiếu mapping → 0 row hoặc fail-closed |
| Grant | Core grant một lần cho role ổn định `<consumer_schema>_app`; login generation chỉ nhận membership, **không** grant theo generation |
| Revoke | Core revoke + terminate connection consumer; plugin không tự revoke |
| Version | Lệch version → `PLUGIN_DB_CONTRACT_UNSUPPORTED`/`PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`, fail-closed |
| Ghi chéo | Không qua view; chỉ Kafka/outbox (S-30 legacy `POST /api/v1/{pluginId}/internal/entity-write`, D-20 plugin-scoped, chỉ tồn tại cho drill rollback `PROXY` tới P4) |
| Rollback | Query cross-plugin đã migrate vẫn rollback được về `GATEWAY` bằng `plugin.data.mode=GATEWAY`; không cần đổi SQL |

### 7.2. 10 contract view đã duyệt (`CONF-S21-001` 1.3 A2, `TASK-627`)

| Producer | View | Consumer | Phân loại | Cột allowlist (rút gọn) |
| :--- | :--- | :--- | :--- | :--- |
| `employee` | `api_employee_identity_v` | `attendance` | `INTERNAL` | 8 cột: `employee_id`, `employee_code`, `full_name`, `user_id`, `status`, `employee_type`, `exit_date`, `updated_at` |
| `employee` | `api_employee_assignment_v` | `attendance`, `document-template` | `INTERNAL` | 11 cột: `id`, `employee_id`, `branch_id`, `department_id`, `job_title`, `manager_employee_id`, `is_primary`, `valid_from`, `valid_to`, `status`, `updated_at` |
| `employee` | `api_employee_profile_v` | `document-template` | **`PII` (A2)** | **32 cột allowlist** (thay draft `api_employee_document_v`); loại trừ `tenant_id`, `photo_url`, `notes`, `scope_sync_status`, `archived_at`, `version` |
| `form` | `api_form_response_v` | `document-template` | **`PII` (A2)** | **11 cột**: `id`, `form_id`, `form_version`, `status`, `responder_email`, `submitted_by_user_id`, `submitted_at`, `answers`, `entity_write_status`, `entity_write_error`, `entity_write_event_id` |
| `form` | `api_form_file_v` | `document-template` | `INTERNAL`/`PII` | 9 cột: `id`, `form_id`, `response_id`, `storage_key`, `original_name`, `content_type`, `size_bytes`, `scan_status`, `created_at` |
| `catalog` | `api_catalog_type_v` | `form` | `INTERNAL` | **`TENANT_OR_SYSTEM`**, 18 cột |
| `catalog` | `api_catalog_item_v` | `form` | `INTERNAL` | **`TENANT_OR_SYSTEM`**, 18 cột; loại trừ `created_by`/`updated_by` |
| `org-structure` | `api_org_branch_v` | `attendance`, `document-template` | `INTERNAL` | 9 cột |
| `org-structure` | `api_org_department_v` | `attendance` | `INTERNAL` | 9 cột |
| `workflow` | `api_workflow_instance_v` | `document-template` | `INTERNAL` | 10 cột; loại trừ `context`, `idempotency_key` |

**Cấm loại trừ tường minh:** bảng gốc; `plg_employee_contracts`, `plg_employee_documents`, `plg_employee_consents`, `plg_employee_privacy_requests`; `plg_form_responses.tenant_id`/`ip_hash`/`idempotency_key`/`workflow_instance_id`; bảng platform-admin. PII chỉ được đọc qua `api_employee_profile_v`/`api_form_response_v` với audit đầy đủ.

### 7.3. Dựng tên schema producer an toàn

Call-site cross-plugin dựng tên schema từ **tenant đã xác thực** và **producer key đã validate**, không lấy từ request. Dùng helper đã có trong plugin (`AttendanceSqlBuilder.producerSchema`, `DocumentTemplateSqlBuilder.producerSchema`) thay vì nối chuỗi thủ công:

```java
String schema = AttendanceSqlBuilder.producerSchema(tenantId, "employee");
String sql = "SELECT employee_id, full_name FROM " + schema + ".api_employee_identity_v WHERE status = ?";
```

- `tenantId` lấy từ `TenantContext`/`InProcessRequestContext`; `producerPlugin` từ hằng số đã đăng ký manifest, không từ body/query.
- View phải được grant trước; thiếu grant → `42501` → `PLUGIN_DB_PERMISSION_DENIED` (fail-closed), không tự grant.

### 7.4. Core-read view

Được phép (đúng tenant, read-only): `core_read.user_scope_v`, `core_read.user_manager_edge_v`, `core_read.department_closure_v`, owner `openerp_meta`. Không được đọc bảng gốc `core_*`/platform.

Chi tiết provision/grant/revoke và SQL mẫu: [DES-DB-S21-001 mục 6–7.7](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md).

## 8. Cấu hình, secret và dual-mode

### 8.1. Config SDK

| Key | Mặc định | Ghi chú |
| :--- | :--- | :--- |
| `plugin.key` | `catalog` | Phải set đúng plugin key khi đóng gói |
| `plugin.data.mode` | `GATEWAY` | `GATEWAY`/`SHADOW_READ`/`DIRECT`; giá trị lạ fail-safe về `GATEWAY` |
| `plugin.data.direct-enabled` | `false` | Kill switch cục bộ của plugin |
| `openerp.plugin.db.direct-enabled` | none | Kill switch Core cho in-process; `false` luôn ép `GATEWAY` |
| `plugin.db.control-url` (hoặc `plugin.data.control-url`, `plugin.core.internal-url`) | none | Endpoint Core control plane; không hardcode |
| `plugin.db.contract-version` | `1.0` | Gửi trong request |
| `plugin.db.request-timeout-ms` | `2000` | Timeout issue credential |
| `plugin.db.pool.max-size` | `5` | Descriptor có thể ghi đè |
| `plugin.db.statement-timeout-ms` | `3000` | Descriptor có thể ghi đè |
| `plugin.db.read-after-write-window-ms` | `2000` | Descriptor có thể ghi đè |
| `plugin.data.strict-replica` | `false` | `true` → replica lỗi trả `PLUGIN_DB_REPLICA_UNAVAILABLE`, không fallback |
| `plugin.data.pool.idle-timeout-ms` | `60000` | Idle pool |
| `plugin.data.pool.max-lifetime-ms` | `600000` | Phải nhỏ hơn TTL credential |
| `plugin.data.credential-expiry-skew-ms` | `30000` | Làm mới trước hạn |
| `plugin.data.health.stale-after-seconds` | `180` | Stale health |

Backup client dùng `plugin.db.backup.*` (binary `pg_dump`/`pg_restore` 16.x, temp dir ngoài schema) theo [DES-API-S21-001 mục 15](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md).

Ví dụ dev (không chứa secret):

```properties
plugin.key=attendance
plugin.data.mode=DIRECT
plugin.data.direct-enabled=true
plugin.db.control-url=http://localhost:8088
plugin.db.contract-version=1.0
```

Service token do Core gateway/runtime cấp tại thời điểm chạy (inject qua env hoặc cơ chế runtime), **không** đặt trong file cấu hình repo/source; không có `plugin.db.username`/`plugin.db.password` tĩnh.

### 8.2. Secret

- Password chỉ có trong descriptor, trả một lần với `Cache-Control: no-store`; SDK giữ trong memory, không ghi file.
- Không log/trace/error chứa password, connection string hoặc token.
- Core lưu secret trong `VaultSecretStore` hoặc `EncryptedDatabaseSecretStore`; master key từ env/KMS, không trong repo/image.
- Rotation: generation mới trước hạn; generation cũ `ROTATING` rồi revoke sau grace. Không tự đổi generation bằng tay trong DB.

### 8.3. Dual-mode

| Mode | Đọc | Ghi | Trả kết quả | Dùng khi |
| :--- | :--- | :--- | :--- | :--- |
| `GATEWAY` | Gateway | Gateway | Gateway | Mặc định, rollback |
| `SHADOW_READ` | Direct + Gateway | Gateway | Gateway | Kiểm chứng đọc trước khi chuyển |
| `DIRECT` | Direct | Direct | Direct | Đã canary/QA pass |

- `SHADOW_READ` chỉ đọc, không dual-write; mismatch log/metric, không trả direct result.
- Đổi mode qua platform API có preflight (manifest hỗ trợ DIRECT, contract view/grant đủ, credential cấp được, không migration/rotation đang chạy).
- Rollback: đặt `plugin.data.mode=GATEWAY` và/hoặc kill switch; không cần đổi code.
- Direct write chỉ bật sau canary read + write test + backup proof/restore drill theo Q13.

Chi tiết API mode: [DES-API-S21-001 mục 8](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md).

### 8.4. Manifest schema 2.1

`plugin.json` của plugin direct DB khai báo `schema_version: "2.1"` (9 plugin đã có trong working tree; validator `validateManifest2` chấp nhận 2.0/2.1). Các block bắt buộc:

| Block/trường | Ý nghĩa | Ví dụ |
| :--- | :--- | :--- |
| `database.access` | Chế độ truy cập dữ liệu; phải `DIRECT` để mode API cho phép chuyển | `"access": "DIRECT"` |
| `database.schema` / `runtime_role` | Schema/role runtime thuộc `(tenant, plugin)` | `"TENANT_PLUGIN"` |
| `database.contract_version` | Version contract SDK ⇄ Core | `"1.0"` |
| `database.max_pool_size` / `statement_timeout_ms` / `max_rows` / `read_replica` | Limit/policy runtime | `5` / `3000` / `1000` / `"CONTROLLED"` |
| `cross_plugin_reads[]` | Khai báo view cross-plugin; `contract` dùng **gạch dưới** (`employee_identity`), kèm `view`, `columns[]`, `version`, `purpose`, `data_classification` | `producer: "employee"`, `contract: "employee_identity"`, `view: "api_employee_identity_v"` |
| `migrations[].checksum` | SHA-256 normalized (`sha256:` + 64 hex) để Core kiểm trước khi chạy | `"sha256:..."` |
| `migrations[].rollback_file` | File down/rollback tương ứng (nếu có); validator kiểm cặp `rollback_file`/`rollback_checksum` | `"V1.1.0__form_entity_write_async.down.sql"` |
| `migrations[].destructive` / `requires_backup` | Migration phá hủy/bắt buộc backup proof; `true` → Core gọi `op_assert_backup_proof` trước DDL | `false` / `false` |

- Manifest 2.1 (`database`, `cross_plugin_reads`, migration rollback/checksum) đang ở trạng thái **In Review** (`REFACTOR-8`/`REFACTOR-9`), không phải contract phát hành đã QA; vẫn phải theo đúng validator và không tự sửa generated code.
- Không khai báo credential/URL/username/password trong manifest.

## 9. Quyền sở hữu migration

| Hạng mục | Core | Plugin |
| :--- | :--- | :--- |
| Schema | Tạo/drop `tenant_<id8>_<plugin>`; owner `<schema>_owner` | Không tạo/drop |
| Role | Tạo `pdb_*`, `<schema>_app`, `<schema>_backup`, tenant reader; cấp qua `openerp_control` | Không tạo/grant |
| Migration execution | `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner`; advisory lock; audit | Không chạy DDL runtime |
| Migration file | Chạy file + checksum theo manifest; lưu history | Cung cấp SQL forward-only + checksum/rollback |
| DDL phá hủy | Yêu cầu backup proof gate trước `DROP/ALTER SCHEMA`, uninstall, migration `destructive=true` | Không bypass; không tự drop |
| Contract view | Provision owner `openerp_meta`, grant consumer | Chỉ khai báo nhu cầu |

Plugin phải:

- Gửi migration kèm SHA-256; không sửa file đã phát hành (tạo version mới).
- Không dùng lệnh chỉ superuser chạy được; không tham chiếu schema khác.
- Khai báo `destructive`/`requires_backup` đúng; thiếu proof token → migration bị chặn.
- Không `SET ROLE` sang owner; chain role do Core quản.

Chi tiết: [DES-DB-S21-001 mục 9–10](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md), [ADR-S21-002 mục 2.9](../sprints/sprint_21_plugin_direct_db/05_solutions/03_ADR-S21-002_credential_migration_ownership.md).

## 10. Backup/restore/health — phần plugin phải làm

Q13 chia trách nhiệm: **plugin tự chạy backup/restore/health** schema của mình; Core cấp hạ tầng, proof gate và audit.

| Hạng mục | Plugin | Core |
| :--- | :--- | :--- |
| Backup | `pg_dump` bằng `pbk_*` (SELECT-only), mã hóa client-side, upload, tính checksum/manifest, báo complete | Mở run, cấp location/key, verify HEAD/checksum/key, retention, audit |
| Restore | `pg_restore --role=<schema>_owner --schema=...` bằng `prs_*`, verify row/fingerprint, báo kết quả | Preflight target, cấp role/key, drop/reprovision contract view, re-grant ACL, verify |
| Health | Tự kiểm DB/pool/migration/backup/restore drill; push report định kỳ | Aggregate/staleness/alert; không query dữ liệu plugin |
| Metadata | Không ghi `plugin_db_backup`/`plugin_db_restore_run` | Core là writer duy nhất |

### 10.1. `PluginDbHealthReporter` — health push

- Chạy trong plugin, tự probe DB/pool/query/migration/checksum/schema fingerprint/backup age/restore drill rồi `PUT /api/v1/internal/plugin-db/{pluginKey}/health` bằng JWT `PLUGIN_SERVICE`; tenant lấy từ token, **không** đặt trong body.
- Bật bằng `plugin.data.health.report-enabled=true`; chu kỳ đọc từ `openerp.plugin.db.health.report-interval-seconds` (fallback `plugin.data.health.report-interval-seconds`, mặc định `60` giây); timeout `plugin.data.health.report-timeout-ms` (mặc định `2000`).
- Staleness `plugin.data.health.stale-after-seconds` (mặc định `180` = 3 chu kỳ); report cũ/thiếu khiến Core aggregate trả `UNKNOWN`/`DEGRADED`, **không** giữ `UP`.
- `health()` trả object `PluginDbHealth`/`PluginDbHealthSummary`, không phải scalar; report không chứa secret/PII, `last_error_code` là mã chuẩn hóa.
- Đăng ký outcome: `recordBackupOutcome(...)`, `recordRestoreDrillOutcome(...)` để health phản ánh backup/restore drill gần nhất.

### 10.2. `PluginDbBackupClient` — backup (D-19 TOC filter)

- `startBackupRun(pluginKey, reason, ...)` gọi Core mở run, nhận `backup_run_id`/`location_uri`/`key_id`/`public_key`/`schema_fingerprint`/`deadline_at`/`retention_until` + role `pbk_*` password một lần (không log/copy).
- `executeBackup(descriptor)` chạy `pg_dump --format=custom --schema=<schema> --no-owner --no-privileges` bằng `pbk_*`, sau đó **D-19 TOC filter**: `pg_restore --list` rồi loại mọi entry `api_*_v` (owner `openerp_meta`), ghi `toc_filtered=true`; nếu còn `api_*_v` trong TOC → fail, không upload.
- Mã hóa client-side (AGE_X25519 hoặc AES_256_GCM), tính **SHA-256** trên ciphertext + manifest JSON, upload lên **MinIO/S3** hoặc **`FILESYSTEM`** theo `storage.provider`; prefix `<tenant_id>/<plugin_key>/<backup_id>/`.
- `completeBackupRun(...)` gửi `artifact_sha256`, `artifact_size_bytes`, `taken_at`, `schema_fingerprint`, `table_count`, `tool_version`, `pg_version`; Core verifier HEAD artifact/manifest + recompute SHA-256 + kiểm `key_id` `ACTIVE` mới `VERIFIED`. Metadata plugin gửi **không được tin**.
- Tool `pg_dump` phải cùng major PostgreSQL **16.x** (`plugin.data.backup.pg-tool-mode`, `pg-dump-binary`); lệch version → `PLUGIN_DB_BACKUP_TOOL_VERSION_MISMATCH`, fail-closed, không fallback Core credential.
- Cấu hình: `plugin.data.backup.s3.endpoint`/`region`/`bucket` (mặc định `openerp-plugin-backups`)/`access-key`/`secret-key`/`path-style`/`timeout-ms`. Secret lấy từ env/secret manager, không commit.

### 10.3. `PluginDbRestoreClient` — restore/drill

- `preflightTarget(descriptor)` fail-closed **trước** khi dùng `prs_*`/key: DB target phải tồn tại (nếu thiếu, `has_database_privilege` raise SQLSTATE **`3D000`** → `503 PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`); `prs_*` phải có membership `SET` trên `<schema>_owner`; `prs_*` **không** được có `CREATE` trên DB; drill schema phải rỗng (`PLUGIN_DB_RESTORE_SCHEMA_NOT_READY`); object owner legacy → `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`.
- `executeRestore(...)` dùng TOC đã lọc D-19 (`-L toc.filtered.list`), `--role=<schema>_owner --schema=<schema> --no-owner --no-privileges`:
  - **`DRILL`** (`DRILL_EMPTY_SCHEMA`): **không** `--clean`, `--exit-on-error -j 1` vào schema rỗng pre-provisioned.
  - **`PRODUCTION`** (`RESTORE_IN_PLACE`): Core drop `api_*_v` trước, rồi `--clean --if-exists --single-transaction --exit-on-error -j 1`; schema đã tồn tại, **không** drop/create schema.
- **Cấm** `--clean` thiếu `--schema`; **cấm** `--no-owner` thiếu `--role` (sẽ tạo object owner `prs_*` khiến `DROP ROLE` fail).
- Kết thúc: terminate backend, `REVOKE ALL ON DATABASE <target_db> FROM <prs_role>`, `DROP ROLE prs_*` (đúng thứ tự), xóa artifact/decrypted temp; Core reprovision `api_*_v` + re-grant ACL rồi verify bằng role thật trước `VERIFIED`.

Lưu ý bắt buộc:

- Backup loại trừ contract view `api_*_v` (owner `openerp_meta`); plugin không backup/restore view của Core.
- Restore drill dùng DB/schema **pre-provisioned**, schema rỗng, không `--clean`.
- Production restore cần Core drop contract view trước; sau restore Core reprovision + re-grant; plugin không tự làm.
- Role `pbk_*`/`prs_*` chỉ sống trong run, `CONNECTION LIMIT 1`, TTL ngắn; không dùng cho runtime thường.
- Artifact/decrypted file nằm trong temp dir ephemeral, xóa sau run; không log path chứa secret.

Lệnh vận hành đầy đủ nằm trong [plugin_db_direct_access_deployment_guide.md](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md).

## 11. Lỗi, log và audit

- Mã lỗi chuẩn hóa `UPPER_SNAKE_CASE`; không hardcode tiếng Việt trong response/`errors`.
- Control plane API dùng đúng 4 khuôn mẫu (Single/Paginated/List/Error) tại [DES-API-S21-001 mục 13](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); DTO `record` định kiểu mạnh, key qua `ResponseKey`; không trả `Map<String,Object>` tự do.
- Log có `tenant_id`, `plugin_key`, `credential_id`, `generation`, `trace_id`; **không** password/bind values.
- `log_statement='all'` của role direct ghi cả câu SQL chứa literal. Vì vậy: không đưa PII/secret vào literal; luôn bind tham số; che/mã hóa log sink; giới hạn retention/quyền đọc log. Đây là residual đã ghi nhận, không tuyên bố "không log PII".
- Denial/permission error phải audit (control plane) và không làm lộ schema/tenant khác.
- `health()` trả object `PluginDbHealth`/`PluginDbHealthSummary`, không phải scalar; report health không chứa secret/PII.

### 11.1. Bảng mã lỗi bắt buộc (UPPER_SNAKE_CASE)

| Mã | HTTP | Ngữ cảnh | Hành vi |
| :--- | ---: | :--- | :--- |
| `PLUGIN_DATA_PROTOCOL_RETIRED` | 410 | Named-query cũ trong `DIRECT` không có `PluginQueryRegistry` | Fail-closed; code mới dùng `PluginSqlQuery` + `PluginDbClient`, không thêm named-query |
| `PLUGIN_DB_PERMISSION_DENIED` | 403 | DDL runtime, sai schema, thiếu grant contract view/base table | Không retry mù; kiểm grant/migration; audit DENY |
| `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` | 503 | Drill DB không tồn tại (`3D000`) hoặc chưa pre-provision | Không cấp `prs_*`/key; DBA/ops pre-provision rồi chạy lại |
| `PLUGIN_RUNTIME_PATH_FORBIDDEN` | 403 | Gateway/in-process gate chặn path dispatch-only (`internal-entity-write`, `internal/entity-write` kể cả pattern plugin-scoped `/api/v1/{pluginId}/internal/entity-write` — D-20) | Không forward/rewrite/write; chỉ `forwardInternalCommand` + dispatch token hợp lệ mới pass |
| `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN` | 403 | `record` có field ngoài allowlist `cross_plugin_writes.fields[]` hoặc có `tenant_id` | Không tạo outbox/settlement; audit DENY chỉ tên field, không value/PII |
| `ENTITY_WRITE_PROXY_RETIRED` | 410 | `entity-write-proxy-retired=true` sau P4 | Cả Core proxy và endpoint legacy target trả 410 trước khi xóa code |

Các mã `PLUGIN_DB_*` còn lại (`CONTRACT_UNSUPPORTED`, `IDENTITY_MISMATCH`, `ROW_LIMIT_EXCEEDED`, `TIMEOUT`, `QUOTA_EXCEEDED`, `CONSTRAINT_VIOLATION`, `TRANSACTION_CONFLICT`, `BACKUP_*`, `RESTORE_*`, `HEALTH_*`) xem `PluginDbErrorCode` và [DES-API-S21-001 mục 4.3/10/11/12/16](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); không hardcode tiếng Việt trong `errors`.

## 12. Phát triển và kiểm thử local

- Bắt buộc PostgreSQL 16.x và Redis thật; **cấm H2/in-memory mock DB** cho luồng chính.
- Khởi động hạ tầng: `npm run infra` (PostgreSQL primary + Redis) theo [local setup](../07_deployment_guides/local_setup_guide.md).
- Chạy test SDK (working tree có `PluginDbDirectIntegrationTest`, `PluginDataFacadeTest`, `PluginDbContractSerializationTest`):

```bash
mvn -f plugins/sdk/pom.xml test
```

- Test dual-mode read thật (PostgreSQL/Redis, không mock DB) đã có trong plugin: `CatalogDualModePostgresIntegrationTest`, `FormDualModePostgresIntegrationTest`, `AttendanceDualModePostgresIntegrationTest`, `DocumentTemplateDualModePostgresIntegrationTest` — kiểm contract view, base-table denial (`403`), `pageThrough` > 200 row, PII allowlist.
- Harness QA (không thay QA sign-off): `scripts/qa/s21/run_t21_3container_e2e.ps1` (E2E 3 container Core + form + employee, M-10/M-11/T21-11), `scripts/qa/s21/run_q13_backup_restore_health_e2e.ps1` (health push/backup/restore drill/production restore trên PostgreSQL 16.16 + MinIO thật), `scripts/qa/s21/verify_views_security.sql`.
- Test cần DB dev đã migrate và biến môi trường credential do môi trường cung cấp; không hardcode secret trong source/docs. Lần cập nhật tài liệu này **chưa chạy** các lệnh trên — QA bước 08 chạy và ghi `TR-S21-001`.

- Không viết `.spec.ts`/unit test frontend. Sprint 21 không có UI mới (xem mục 13).
- Với plugin cũ: chạy test ở cả `GATEWAY` và `SHADOW_READ` trước khi bật `DIRECT`; so sánh row/count/hash theo [DES-ARCH-S21-001 mục 10](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md).

## 13. UI Sprint 21 — N/A có lý do

Sprint 21 không tạo màn hình/route/component/i18n key/`id` mới. Backup/restore/health vận hành qua API/CLI/control plane; tenant xem trạng thái qua API `GET /api/v1/tenant/plugins/{pluginKey}/database`. Vì vậy không có ảnh nghiệm thu UI và không tạo ảnh giả. Nếu PM mở UI sau, phải có `DES-UI` riêng và tuân thủ đầy đủ UI/UX standards. Nguồn: [DES-UI-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md).

## 14. Checklist trước khi mở PR plugin

- [ ] Tenant lấy từ `TenantContext`/token, không từ body/query/static.
- [ ] Mọi SQL dùng bind parameter; identifier từ allowlist/`producerSchema`; không `SELECT *`, không nối chuỗi.
- [ ] Read phân trang dùng `PluginSqlQuery.readPage`/`queryMapsPage` (page + count cùng connection); write `RETURNING` dùng `writeReturning`/`queryMapsPrimary`.
- [ ] Không hardcode `size = 100`/chỉ đọc trang 1; nạp liên plugin/bulk/export dùng `pageThrough`.
- [ ] Không có DDL/`SET ROLE`/superuser trong runtime.
- [ ] Đọc Core/plugin khác chỉ qua `core_read`/10 contract view `api_*_v`; không bảng gốc, không PII ngoài allowlist A2.
- [ ] Không log/lưu password, connection string, token.
- [ ] Cấu hình mode/kill switch đúng (`plugin.data.mode`, `plugin.data.direct-enabled`, `openerp.plugin.db.direct-enabled`); đi đúng thứ tự `GATEWAY → SHADOW_READ → DIRECT → GATEWAY` và test rollback.
- [ ] Manifest 2.1 (`database.access`, `cross_plugin_reads`, migration checksum/rollback/destructive) khớp validator.
- [ ] Migration forward-only, checksum ổn định, khai báo destructive/requires_backup đúng.
- [ ] Health reporter (`PluginDbHealthReporter`) và backup/restore client (`PluginDbBackupClient`/`PluginDbRestoreClient`) không ghi metadata Core, không log secret.
- [ ] Test trên PostgreSQL/Redis thật; không H2/mock; ghi rõ phần chưa chạy.
- [ ] Item Sprint 21 cập nhật trạng thái `In Review`; không tự đánh Done/QA Pass.

## 15. Tham chiếu

- [CONF-S21-001 — scope/AC](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**.
- [DES-ARCH-S21-001 — runtime/flow/config](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12**.
- [DES-DB-S21-001 — schema/role/RLS/backup proof/contract view](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12**.
- [DES-API-S21-001 — connection/backup/restore/health contract](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4**.
- [ADR-S21-001 — access model](../sprints/sprint_21_plugin_direct_db/05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**.
- [ADR-S21-002 — credential/migration ownership](../sprints/sprint_21_plugin_direct_db/05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8.
- [ADR-S21-003 — protocol disposition](../sprints/sprint_21_plugin_direct_db/05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**.
- [REV-S21-001 — independent design review](../sprints/sprint_21_plugin_direct_db/09_review/01_REV-S21-001_independent_design_review.md) **1.6**.
- [Deployment guide/runbook](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md), [Plugin Manager infrastructure](../07_deployment_guides/plugin_manager_infrastructure_guide.md).
- [Tạo plugin mới](create_new_plugin_guide.md), [coding standards](coding_standards.md).
- Code thật để đối chiếu: `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/` (`PluginSqlQuery`, `PluginDataAccess`, `PluginDataClient`, `PluginDbClient`, `PluginDbHealthReporter`, `PluginDbBackupClient`, `PluginDbRestoreClient`), `docker/pgbouncer/pgbouncer.ini`, `scripts/qa/s21/`.
