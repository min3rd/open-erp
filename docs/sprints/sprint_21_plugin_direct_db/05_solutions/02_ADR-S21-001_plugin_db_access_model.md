# ADR-S21-001 — Ranh Giới Core/Plugin và Mô Hình Truy Cập Bảng Core

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S21-001 / Architecture Decision Record / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed, Pending PM đối soát + reviewer độc lập re-check; KHÔNG Design ready, KHÔNG Approved** — 0.11 làm rõ cơ chế phân giải schema theo `(tenant, plugin)` cho Entity/Repository (F-03); 0.10 bổ sung ranh giới Entity/Repository + làm rõ view là DB-level read contract (O-R21-01); ma trận Core/contract view 0.9 giữ nguyên / 0.11 / 2026-12-14 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; reviewer kỹ thuật độc lập **Pending re-check `REV-S21-003` 1.1**; Design ready **Pending** |
| Đầu vào | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3 (Q1/Q2/Q7/Q8/Q13/Q14 + A2 TASK-627 PII allowlist); [HANDOFF-S21-028](./09_HANDOFF-S21-028_architect_100pct_design.md) 1.0; [SOL-S21-001](./01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.5; [TASK-627](../07_items/TASK-627_cross_plugin_contract_view_pii_gap.md); [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) mục 8–9/12 |
| Đọc trước / đọc tiếp | [SOL-S21-001](./01_SOL-S21-001_plugin_direct_db_solution.md) / [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) · [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md) · [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) · [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) |

> [!IMPORTANT]
> **Đây là ADR Proposed, chưa được duyệt.** Q1–Q14 đã chốt tại CONF 1.1. Q13/Q14 không thay đổi mô hình truy cập bảng Core/contract view; Q13 bổ sung role `<schema>_owner`/`<schema>_backup`/`openerp_verifier` và backup proof gate, chi tiết tại [ADR-S21-002](./03_ADR-S21-002_credential_migration_ownership.md) 0.8 mục 2.1.1/2.11. Bản 0.4 sửa **M-01…M-05** của [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md): `log_statement` dùng giá trị hợp lệ, GUC SUSET do DBA set, `search_path` không quote cả danh sách, grant sequence audit, và login role provisioning `openerp_provisioner` (giữ `openerp_migrator` NOLOGIN). Bản **0.6** là consistency pass theo REV 1.1 + evidence runtime: **M-06** dùng `pg_restore --role=<schema>_owner`, production drop/reprovision `api_*_v` + post-restore grant; **M-07** giữ 0.5 (verifier HEAD/checksum/key + attestation/token). Bản **0.8** đồng bộ **S-26**: audit drop/reprovision contract view dùng action first-class `RESTORE_CONTRACT_VIEW_*` (`varchar(64)`), `detail.error_code` chỉ mã lỗi gốc; đồng thời sửa **S-25** refs. **Không đổi ma trận quyền truy cập Core, contract view hay baseline kỹ thuật 0.4**. ADR này **không** sửa `AGENTS.md`/rules; nội dung sửa rule nằm tại [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md) và chỉ có hiệu lực sau khi người dùng duyệt. Không dùng ADR để mở code trước Design ready + reviewer độc lập.
>
> **Bản 0.9 (2026-12-12, HANDOFF-S21-028 & CONF-S21-001 1.3 A2):** người dùng đã duyệt `TASK-627` PII contract view allowlists tại `CONF-S21-001` 1.3 (A2). Bản 0.9 chốt ma trận **10 cross-plugin contract view**: bổ sung `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`, chế độ `TENANT_OR_SYSTEM` cho `api_catalog_type_v`/`api_catalog_item_v`, chuẩn hóa `api_employee_profile_v` (32 cột PII allowlist thay thế draft `api_employee_document_v`), mở rộng `api_form_response_v` (11 cột PII allowlist gồm `responder_email`, `entity_write_*`) và `api_form_file_v`, kèm quy tắc `DROP VIEW + CREATE VIEW` khi mở rộng cột view hiện hữu. Chờ `REV-S21-001` 1.6 xác nhận.

## 1. Bối cảnh

### 1.1. Vấn đề cần quyết định

Sprint 21 cho phép plugin tự kết nối PostgreSQL. Q1 cho plugin **đọc cả bảng Core** nhưng giới hạn cứng:

1. Chỉ dữ liệu Core trong **tenant đã xác thực**.
2. **Read-only**, qua role/view/RLS do Core cấp.
3. Cấm đọc tenant khác và cấm bảng **platform-admin/toàn cục**.
4. Phải có **ma trận bảng/cột/view/role/điều kiện tenant/audit** và chứng minh **fail-closed** bằng test.

Q2 giữ **schema-per-(tenant, plugin)**. Q7 bỏ `PluginDataServiceGrpc` và Core Internal Write Proxy. Q8 cấm ghi chéo trực tiếp, chỉ event/outbox qua Kafka.

### 1.2. Rủi ro nền tảng: GUC không còn là ranh giới

Hiện trạng Sprint 19 dùng:

- `TenantGucFilter` set `app.current_tenant_id` trong transaction.
- RLS policy `tenant_id = public.op_current_tenant()`.
- `PluginDataExecutor` set `search_path`, `app.tenant_id`, `app.current_tenant_id` trước khi chạy query.

Khi plugin có SQL tự do, plugin có thể gọi `set_config('app.current_tenant_id', '<tenant khác>', true)` vì đây là built-in function mà role thường có quyền gọi. Nếu view/policy Core-table dựa vào GUC, **plugin độc hại đọc được tenant khác**. Vì vậy ADR này chọn cơ chế **ánh xạ role đăng nhập → tenant** (`session_user`) và **view do Core sở hữu**, không dựa vào GUC cho đường plugin.

### 1.3. Hiện trạng cross-plugin

Các luồng đọc chéo đang có (không phải giả định):

| Consumer | Query ID hiện hành | Producer |
| :--- | :--- | :--- |
| attendance | `employee.assignment.list` | employee |
| document-template | `employee.get`, `employee.assignment.list` | employee |
| document-template | `form.response.get`, `form.file.get` | form |
| form | `catalog.types.visible`, `catalog.types.by.code`, `catalog.items.by.type` | catalog |

`PluginDataExecutor.resolve` cho phép query ID prefix plugin khác để READ từ schema đích. Bỏ gateway mà không có cơ chế thay thế sẽ gãy các luồng này. Cấp `SELECT` bảng gốc cho consumer sẽ phá ranh giới module; vì vậy ADR chọn **contract view read-only do Core sở hữu**.

### 1.4. Hiện trạng RLS trên schema plugin

Phần lớn migration plugin **không** bật `ENABLE ROW LEVEL SECURITY`; chỉ `document-template` có policy. Cô lập hiện dựa vào schema `tenant_<id8>_<plugin>` + quyền role + `search_path` + tenant predicate do Core sinh. ADR này **không giả định RLS** trên bảng plugin; role/schema là ranh giới chính.

## 2. Quyết định

### 2.1. Mô hình truy cập dữ liệu

| Đối tượng | Quyền của plugin | Cơ chế | Ghi chú |
| :--- | :--- | :--- | :--- |
| Dữ liệu của chính plugin | `SELECT/INSERT/UPDATE/DELETE` trong schema `tenant_<id8>_<plugin>` | Role login ngắn hạn; schema/role/grant | Không DDL; không owner. |
| Bảng Core trong tenant | `SELECT` read-only | View `core_read.*` do Core sở hữu; lọc `session_user` → tenant | Chỉ bảng/cột trong ma trận mục 3. |
| Dữ liệu plugin khác | `SELECT` read-only theo hợp đồng | Contract view `api_*_v` trong schema producer; grant riêng consumer | Không mặc định grant; manifest + Core duyệt. |
| Ghi dữ liệu plugin khác | **Không** | Kafka/outbox | Không direct write, không Proxy. |
| Bảng platform-admin/toàn cục | **Không** | Không grant | Danh sách cấm mục 3.4. |
| Metadata Core (`tenant_plugins`, `core_meta.*`) | **Không** | Core control plane | Plugin không đọc/ghi. |

#### 2.1.1. Reopen 2026-12-14 — ranh giới Entity/Repository và DB-level read contract

Quyết định trung tâm nằm tại [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; ADR này chỉ làm rõ hai điểm thuộc phạm vi của mình:

1. **Ranh giới dữ liệu của chính plugin (reverse Q6):** dòng "Dữ liệu của chính plugin" ở bảng 2.1 hiện được hiểu là truy cập qua **Entity + Repository định kiểu** (Panache `@Entity`/`PanacheRepositoryBase` theo O-R21-04), không phải `PluginSqlQuery`/SQL builder/query descriptor/`queryPage` string-based. Việc này **không làm đổi** schema `tenant_<id8>_<plugin>`, role `<schema>_app`, quy tắc "không DDL/không owner" hay ma trận mục 2.2–2.5. Entity vẫn đăng ký Entity Registry (Q5). Compiler kiểm entity/field/chữ ký repository; HQL động dùng named/typed query/Criteria, cấm nối input (không tuyên bố mọi query đều compile-time checked). **Hiệu chỉnh F-03 (0.11):** resolver Hibernate hiện có trả UUID tenant và route theo **database**, không phân giải schema plugin; cơ chế phân giải `tenant_<id8>_<plugin>` theo `(tenant, plugin)` là `TenantSchemaResolver` do Core cung cấp, thiết kế field-level tại [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) §17.1 + [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) §19.2. Cho đến khi có PoC/build PASS, AC-S21-19 ghi **Blocked**; ma trận Core/contract view của ADR này **không đổi**.
2. **DB-level read contract (O-R21-01):** dòng "Bảng Core trong tenant" và "Dữ liệu plugin khác" ở bảng 2.1 là **đọc CSDL trực tiếp** qua view `core_read.*` / `api_*_v` do Core sở hữu, bằng **chính credential/connection đã cấp cho plugin**, lọc theo `session_user`/`op_plugin_tenant()`, có audit. Các view này **không phải REST** và **không route qua gRPC**; vì vậy không nằm trong danh sách xóa của AC-S21-18. Ma trận 10 contract view tại mục 2.6.2 và ràng buộc PII A2 giữ nguyên; cross-plugin data còn lại đi gRPC/Kafka theo ADR-S21-004 mục 4.
3. Không thay đổi cơ chế "ánh xạ `session_user` → tenant, không dùng GUC" (mục 2.3); fail-closed và audit theo mục 2.7/2.8.

### 2.2. Schema và role

| Đối tượng | Tên | Thuộc tính | Mục đích |
| :--- | :--- | :--- | :--- |
| Schema dữ liệu | `tenant_<id8>_<plugin>` | Owner `<schema>_owner`; `openerp_migrator` là member `SET TRUE, INHERIT FALSE` | Dữ liệu plugin theo tenant. |
| Role quyền ổn định | `<schema>_app` | `NOLOGIN` (container legacy có thể `LOGIN` để giữ hành vi S20), `NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; `USAGE` schema; DML bảng/sequence | Giữ grant ổn định; legacy gateway/in-process `SET LOCAL ROLE`; contract reader ổn định. |
| Role login direct | `pdb_<tenant8>_<pluginhash8>_<generation8>` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT CONNECTION LIMIT <n> VALID UNTIL '<ts>'`; member của `<schema>_app` và `tenant_<id8>_reader`; tạo `NOLOGIN` trước, chỉ `LOGIN` sau khi DBA áp GUC SUSET | Credential ngắn hạn theo `(tenant, plugin)`. |
| Role đọc Core | `tenant_<id8>_reader` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; `USAGE core_read`; `SELECT` các view | Chỉ đọc view Core đã duyệt. |
| Role sở hữu view/function | `openerp_meta` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Sở hữu `core_meta`, `core_read`, contract view; đọc bảng Core qua grant cột tối thiểu + policy `USING (true)` có tên nếu bảng đã bật RLS; không login. |
| Role control-plane | `openerp_control` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE`; `pg_signal_backend` | Tạo/alter/drop role login, membership, GUC **user-settable**, terminate backend; chỉ Core dùng qua `SET LOCAL ROLE` có audit; **không** set GUC SUSET. |
| Role migration | `openerp_migrator` | `NOLOGIN`; member `<schema>_owner` (`SET TRUE, INHERIT FALSE`) và `openerp_meta` (`SET TRUE, INHERIT FALSE`, chỉ provisioning) | Không login/runtime; DDL chỉ qua `SET LOCAL ROLE`. |
| Role login provisioning | `openerp_provisioner` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; member `openerp_migrator` (`SET TRUE, INHERIT FALSE`); `CONNECTION LIMIT` nhỏ; network loopback/backend | Connection identity hợp lệ cho migration/provisioning; **M-05**; không dùng cho runtime HTTP. |
| Role verifier proof (M-07) | `openerp_verifier` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; `USAGE core_meta`; `SELECT` backup/policy/key; `INSERT` audit; `EXECUTE` `op_schema_fingerprint`/`op_issue_backup_proof_attestation` | Chỉ `PluginDbBackupProofService` dùng qua `SET LOCAL ROLE`; HEAD artifact/manifest/checksum/key trước khi phát attestation/token; audit `VERIFIER_ROLE_USED`; không login/DML backup/plugin/credential. |
| Role owner schema (Q13) | `<schema>_owner` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; owner object schema | Cho restore role `prs_*` mượn quyền DDL đúng schema; chi tiết ADR-002 2.1.1. |
| Role backup (Q13) | `<schema>_backup` | `NOLOGIN`; chỉ `USAGE` + `SELECT` bảng/sequence | Cấp login `pbk_*` tạm cho plugin backup. |

**Quy tắc:**

- Plugin direct **không** là owner bảng/schema/sequence; **không** có `CREATE` trên schema/database/`public`.
- `<schema>_app` chỉ có `USAGE` trên schema, **không** `CREATE`; grant DML trên bảng/sequence hiện có và `ALTER DEFAULT PRIVILEGES` DML.
- `pdb_*` không nhận grant trực tiếp; hưởng qua membership `<schema>_app` + `tenant_<id8>_reader`.
- `openerp_meta` không login, không là member của role khác, chỉ sở hữu object và đọc bảng nguồn qua grant cột tối thiểu.
- `openerp_migrator`/`openerp_control`/`openerp_meta` vẫn `NOLOGIN`; mọi connection migration/provisioning dùng `openerp_provisioner` rồi `SET LOCAL ROLE` (M-05). GUC SUSET (`log_statement`, `log_parameter_max_length`, `log_min_duration_statement`, `temp_file_limit`) do DBA/superuser áp; control-plane chỉ set `search_path`, `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout`, `application_name` (M-02).

### 2.3. Ánh xạ tenant bằng `session_user`, không bằng GUC

Hàm trung tâm (đề xuất, chi tiết DES-DB):

```sql
CREATE OR REPLACE FUNCTION public.op_plugin_tenant()
RETURNS uuid
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
    SELECT b.tenant_id
    FROM core_meta.plugin_db_role_binding b
    WHERE b.role_name = session_user::text
      AND b.status = 'ACTIVE'
      AND (b.valid_until IS NULL OR b.valid_until > now())
$$;

REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO tenant_<id8>_reader;
```

**Vì sao `session_user`:**

- `session_user` là role đăng nhập của session; không đổi khi plugin gọi `SET ROLE` (không phải superuser).
- Plugin không thể `SET SESSION AUTHORIZATION` sang role khác nếu không có superuser.
- Mapping chỉ `ACTIVE` và còn `valid_until`; revoke mapping → hàm trả `NULL` → view 0 dòng.
- Không đọc GUC; plugin set GUC nào cũng không ảnh hưởng.

### 2.4. Ma trận quyền truy cập bảng Core

Đây là **danh sách đầy đủ** các bảng Core được đọc trong Sprint 21. Không có bảng nào khác được cấp.

| STT | Bảng Core gốc | View cấp | Cột được đọc | Role nhận | Điều kiện tenant | Mục đích | Phân loại | Audit |
| ---: | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `public.core_user_scope` | `core_read.user_scope_v` | `user_id`, `primary_branch_id`, `primary_department_id`, `member_branch_ids`, `managed_branch_ids`, `department_ids`, `version`, `updated_at` | `tenant_<id8>_reader` (mọi role direct của tenant) | `tenant_id = public.op_plugin_tenant()` | Plugin tự lọc dữ liệu theo phạm vi user/branch/department mà không gọi Core API. | INTERNAL | `log_statement='all'` (DBA set, giá trị hợp lệ) trên role direct; audit credential; metric `plugin_db_core_read_total{view}` |
| 2 | `public.core_user_manager_edge` | `core_read.user_manager_edge_v` | `manager_user_id`, `subordinate_user_id`, `source`, `updated_at` | `tenant_<id8>_reader` | `tenant_id = public.op_plugin_tenant()` | Xác định quan hệ quản lý cho approval/attendance. | INTERNAL | như trên |
| 3 | `public.core_department_closure` | `core_read.department_closure_v` | `ancestor_id`, `descendant_id`, `depth` | `tenant_<id8>_reader` | `tenant_id = public.op_plugin_tenant()` | Duyệt cây phòng ban theo tenant. | INTERNAL | như trên |

**Quy tắc cấp:**

- View do `openerp_meta` sở hữu, `WITH (security_barrier = true)`, không `security_invoker`; `REVOKE ALL ON <view> FROM PUBLIC`; `GRANT SELECT` cho `tenant_<id8>_reader`.
- `openerp_meta` chỉ được `GRANT SELECT (cột)` trên bảng nguồn; không `ALL`, không `INSERT/UPDATE/DELETE`.
- `tenant_<id8>_reader` chỉ có `USAGE` trên schema `core_read` và `SELECT` trên 3 view; không có quyền bảng gốc.
- Không cấp `tenant_id` trong view; plugin đã biết tenant từ context. Nếu cần debug, view có thể thêm `tenant_id`; mặc định không thêm để giảm bề mặt.
- Không cấp cột PII/sensitive. `core_user_scope` chỉ chứa ID/array ID; `core_user_manager_edge` chỉ ID; `core_department_closure` chỉ ID/depth.

### 2.5. Danh sách bảng/platform bị cấm

| Nhóm | Bảng | Lý do |
| :--- | :--- | :--- |
| Platform-admin | `tenants`, `platform_super_admins`, `platform_impersonation_logs`, `platform_audit_logs`, `tenant_database_registry` | Dữ liệu/quản trị platform; Q1 cấm. |
| Identity toàn cục | `users`, `user_tenants`, `user_credentials`, `user_two_factor`, `user_profiles`, `password_reset_tokens` | Không có `tenant_id` trên `users`; PII; plugin dùng employee contract thay thế. |
| RBAC | `permissions`, `roles`, `role_permissions`, `user_roles`, `role_data_policies` | Plugin dùng permission trong token; không tự đọc RBAC. |
| Plugin metadata | `plugin_catalog`, `plugin_versions`, `plugin_ui_slots`, `plugin_credentials`, `plugin_operation_logs`, `tenant_plugins` | Core/Platform quản lý; plugin không đọc. |
| Event/outbox Core | `event_outbox`, `plugin_events`, `plugin_event_deliveries`, `plugin_public_sessions` | Core/job cross-tenant; plugin có outbox riêng trong schema. |
| Registry/migration | `sys_entity_registry`, `flyway_schema_history`, `core_meta.*` | Metadata Core; plugin không đọc. |
| Bảng cũ đã drop | `branches`, `departments`, `user_department_memberships`, `user_branch_assignments` | Đã drop bởi V7.0.7; organization plugin sở hữu master data. Nếu còn trong deployment cũ, vẫn cấm. |
| Khác | `core_sample_records`, `tenant_notifications` | Không cần cho Sprint 21; giữ least privilege. |

### 2.6. Cross-plugin read contract

#### 2.6.1. Nguyên tắc

1. **Không mặc định grant** bảng plugin khác. Mỗi contract phải:
   - Producer khai báo view + version + cột trong manifest (`cross_plugin_reads`/`contract_views`).
   - Consumer khai báo contract + purpose trong manifest.
   - Core duyệt và tạo view bằng SQL do Core sở hữu; plugin không tự tạo view.
2. View nằm trong schema producer (`tenant_<id8>_<producer>`), tên `api_<contract>_v`; owner `openerp_meta`; `security_barrier=true`.
3. View lọc `tenant_id = public.op_plugin_tenant()`; consumer chỉ thấy tenant của chính mình.
4. Consumer chỉ nhận `USAGE` schema producer + `SELECT` đúng view; **không** nhận `SELECT` bảng gốc. Grant gắn với **role ổn định `<consumer_schema>_app`**, không gắn role generation `pdb_*`; role generation mới thừa hưởng qua membership, nên rotation không làm mất quyền.
5. Contract có `contract_version`; lệch version → install/upgrade fail `PLUGIN_CROSS_PLUGIN_CONTRACT_VERSION_MISMATCH`.
6. Cột nhạy cảm (PII) phải khai báo `data_classification`; chỉ cấp khi purpose được duyệt; audit.
7. Cross-plugin **write** không có contract; chỉ Kafka/outbox.

#### 2.6.2. Ma trận 10 contract đã chốt (`CONF-S21-001` 1.3 A2 — `TASK-627`)

| Consumer | Producer | Contract/view | Cột cấp (allowlist chính xác) | Phân loại | Ghi chú |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `attendance` | `employee` | `employee.identity` v1.0 / `api_employee_identity_v` | `id AS employee_id`, `employee_code`, `full_name`, `user_id`, `status`, `employee_type`, `exit_date`, `updated_at` (8 cột) | `INTERNAL` | Lọc `tenant_id = public.op_plugin_tenant()`; không cấp PII (ngày sinh, địa chỉ, email cá nhân, giấy tờ). |
| `document-template` | `employee` | `employee.profile` v1.0 / `api_employee_profile_v` | **32 cột allowlist A2 (thay thế draft `api_employee_document_v`):** `id`, `employee_code`, `user_id`, `status`, `employee_type`, `full_name`, `date_of_birth`, `gender`, `nationality`, `marital_status`, `national_id`, `national_id_issue_date`, `national_id_issue_place`, `tax_code`, `social_insurance_no`, `health_insurance_no`, `personal_email`, `work_email`, `phone`, `current_address`, `permanent_address`, `emergency_contact_name`, `emergency_contact_relationship`, `emergency_contact_phone`, `education_level`, `school`, `major`, `graduation_year`, `exit_date`, `exit_reason`, `created_at`, `updated_at` | `PII` | Chỉ cấp cho `document-template` với mục đích `employee.get`/merge context; **cấm `SELECT *`**; loại trừ `tenant_id`, `photo_url`, `notes`, `scope_sync_status`, `archived_at`, `version`; audit `log_statement='all'` + PII log scan. |
| `attendance`, `document-template` | `employee` | `employee.assignment` v1.0 / `api_employee_assignment_v` | `id`, `employee_id`, `branch_id`, `department_id`, `job_title`, `manager_employee_id`, `is_primary`, `valid_from`, `valid_to`, `status`, `updated_at` (11 cột) | `INTERNAL` | Quá trình công tác; không cấp lương/hợp đồng. |
| `document-template` | `form` | `form.response` v1.0 / `api_form_response_v` | **11 cột allowlist A2:** `id`, `form_id`, `form_version`, `status`, `responder_email`, `submitted_by_user_id`, `submitted_at`, `answers`, `entity_write_status`, `entity_write_error`, `entity_write_event_id` | `PII` | Chỉ cấp cho `document-template`; `answers` và `responder_email` phân loại PII; loại trừ `tenant_id`, `ip_hash`, `idempotency_key`, `workflow_instance_id`; audit. |
| `document-template` | `form` | `form.file` v1.0 / `api_form_file_v` | `id`, `form_id`, `response_id`, `storage_key`, `original_name`, `content_type`, `size_bytes`, `scan_status`, `created_at` (9 cột) | `INTERNAL` / `PII` (file) | `storage_key` chỉ cấp cho `document-template`; không cấp `scan_error`/`tenant_id`. |
| `form` | `catalog` | `catalog.type` v1.0 / `api_catalog_type_v` | `id`, `tenant_id`, `code`, `name_key`, `description_key`, `hierarchy_mode`, `allowed_relations`, `allowed_parent_types`, `max_depth`, `min_parents`, `allow_free_text`, `versioned`, `effective_dated`, `attributes_schema`, `status`, `created_at`, `updated_at`, `system_type_id` (18 cột) | `INTERNAL` | **`TENANT_OR_SYSTEM`:** `WHERE t.tenant_id IS NULL OR t.tenant_id = public.op_plugin_tenant()` để render system catalog types và tenant types. |
| `form` | `catalog` | `catalog.item` v1.0 / `api_catalog_item_v` | `id`, `tenant_id`, `type_id`, `version_group_id`, `version`, `code`, `name`, `name_en`, `description`, `attributes`, `sort_order`, `status`, `valid_from`, `valid_to`, `supersedes_item_id`, `system_item_id`, `created_at`, `updated_at` (18 cột) | `INTERNAL` | **`TENANT_OR_SYSTEM`:** `WHERE i.tenant_id IS NULL OR i.tenant_id = public.op_plugin_tenant()`; loại trừ `created_by`, `updated_by`. |
| `attendance`, `document-template` | `org-structure` | `organization.branch` v1.0 / `api_org_branch_v` | `id`, `code`, `name`, `phone`, `address`, `is_default`, `status`, `created_at`, `updated_at` (9 cột) | `INTERNAL` | Nguồn `tenant_<id8>_org_structure.plg_organization_branches`; lọc `tenant_id = public.op_plugin_tenant()`. |
| `attendance` | `org-structure` | `organization.department` v1.0 / `api_org_department_v` | `id`, `branch_id`, `parent_id`, `code`, `name`, `manager_user_id`, `status`, `created_at`, `updated_at` (9 cột) | `INTERNAL` | Nguồn `tenant_<id8>_org_structure.plg_organization_departments`; lọc `tenant_id = public.op_plugin_tenant()`. |
| `document-template` | `workflow` | `workflow.instance` v1.0 / `api_workflow_instance_v` | `id`, `definition_id`, `definition_version`, `status`, `outcome`, `trigger_type`, `source_ref`, `initiated_by`, `created_at`, `completed_at` (10 cột) | `INTERNAL` | Nguồn `tenant_<id8>_workflow.plg_workflow_instances`; loại trừ `context` JSONB và `idempotency_key`. |

**Quy tắc mở rộng/thay đổi cột view hiện hữu:** PostgreSQL không cho phép `CREATE OR REPLACE VIEW` thêm/đổi vị trí cột ở giữa view (`SQLSTATE 42P16`); mọi thay đổi cột trên view đã tồn tại phải dùng `DROP VIEW IF EXISTS <schema>.<view>; CREATE VIEW <schema>.<view> WITH (security_barrier = true) ...; ALTER VIEW ... OWNER TO openerp_meta; REVOKE ALL ...; GRANT SELECT ...` trong cùng transaction provisioning/upgrade.

**Không cấp:** `employee.contracts` (`plg_employee_contracts` — lương/HĐLĐ), `employee.documents` (`plg_employee_documents` — file hồ sơ gốc), `plg_employee_consents`, `plg_employee_privacy_requests`, các cột loại trừ trên `plg_employee_profiles` (`notes`, `photo_url`, `scope_sync_status`, `archived_at`, `version`), `form.ip_hash`, `form.idempotency_key`, `form.workflow_instance_id`, `workflow.context`, `catalog.created_by/updated_by`, và các bảng system/platform Core. Draft `api_employee_document_v` được hợp nhất và thay thế hoàn toàn bởi canonical `api_employee_profile_v`.

### 2.7. Fail-closed

| # | Tình huống | Hành vi bắt buộc |
| ---: | :--- | :--- |
| 1 | `session_user` không có trong `plugin_db_role_binding` | `op_plugin_tenant()` trả `NULL`; view Core trả 0 dòng. |
| 2 | Mapping `REVOKED`/hết `valid_until` | Như trên; kết nối mới bị từ chối; backend cũ bị terminate. |
| 3 | Role direct không phải member `tenant_<id8>_reader` | `SELECT core_read.*` → `permission denied`. |
| 4 | Role direct không có `USAGE` schema producer | `SELECT contract view` → `permission denied`. |
| 5 | Role direct `SELECT` bảng gốc Core/producer | `permission denied` (không grant). |
| 6 | Role direct `INSERT/UPDATE/DELETE` Core/producer | `permission denied` (chỉ SELECT view). |
| 7 | Role direct `CREATE/ALTER/DROP` schema | `permission denied` (không `CREATE`, không owner). |
| 8 | Role direct `SET ROLE` sang role khác tenant | `permission denied` (không membership). |
| 9 | Role direct `SET SESSION AUTHORIZATION` | `permission denied` (không superuser). |
| 10 | Plugin set GUC `app.current_tenant_id` sang tenant khác | Không ảnh hưởng view Core; vẫn chỉ tenant của `session_user`. |
| 11 | Thiếu `tenant_id`/sai tenant trong bảng plugin | Trigger `enforce_tenant_column` (đề xuất) từ chối; nếu chưa bật trigger, dữ liệu sai trong schema riêng, không rò tenant khác. |
| 12 | Contract view thiếu/lệch version | Install/upgrade fail; plugin không `ACTIVE`. |
| 13 | Credential hết hạn/revoked | Login fail `28P01`/`28000`; không fallback credential khác. |
| 14 | `openerp_meta` thiếu grant cột nguồn | View creation fail; preflight fail; không cấp bừa. |
| 15 | Plugin đọc `core_meta`/`pg_authid`/`pg_stat_activity` người khác | `permission denied`/không thấy; không grant `pg_read_all_stats`. |

### 2.8. Audit

- **Credential/DDL/migration:** `core_meta.plugin_db_audit`, `core_meta.plugin_migration_run`; actor, tenant, plugin, trace, action, result; không secret.
- **Core-table read:** PostgreSQL per-role `log_statement='all'` (giá trị hợp lệ; **M-01**), `log_parameter_max_length=0`, `log_min_duration_statement=-1`; `application_name` có `openerp:<tenant8>:<plugin>:<trace_id>`; log shipping/retention. Đây là GUC **SUSET**, DBA/superuser áp bằng bootstrap/job (M-02); `openerp_control` không set. Nếu có `pgaudit`, DBA bật `pgaudit.log='read,write,ddl,role'` (đúng lớp pgaudit; **không** dùng `mod` cho `pgaudit.log`) cho role direct; không bắt buộc nếu thiếu extension.
- **Cross-plugin contract read:** cùng cơ chế log; thêm `core_meta.plugin_cross_plugin_grant` để audit grant/revoke.
- **Không audit secret/PII:** SQL bind values không log (`log_parameter_max_length=0`); DTO secret redacted; test grep.
- **Leak detection:** job quét log sink theo mẫu `password=`, `:password@`, fingerprint; phát hiện → revoke + alert.

### 2.9. Vị trí của RLS

- **Bảng Core:** RLS hiện hành (V10.0.0) giữ cho Core runtime (`openerp_app` + GUC). Plugin **không** đọc bảng gốc, nên không phụ thuộc policy GUC.
- **Bảng plugin:** không giả định RLS; cô lập bằng schema + role + grant. RLS hiện có (document-template) giữ nguyên, không thay thế.
- **View Core/contract:** owner `openerp_meta` là `NOLOGIN`, **không `BYPASSRLS`**; nếu 3 bảng Core scope đã bật RLS thì thêm policy `FOR SELECT TO openerp_meta USING (true)` (policy tên) để view đọc nguồn; nếu chưa RLS thì chỉ grant cột. View lọc tenant bằng `op_plugin_tenant()`. Với bảng plugin (chưa RLS), `openerp_meta` chỉ nhận `SELECT` cột nguồn tối thiểu. Không cho plugin sở hữu view.
- **Không dùng `SECURITY DEFINER` cho SQL động:** chỉ hàm `op_plugin_tenant()` cố định, `search_path` khóa, không tham số SQL.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Ưu điểm | Nhược điểm | Kết luận |
| :--- | :--- | :--- | :--- | :--- |
| A. Grant SELECT bảng Core trực tiếp | Grant cột/bảng cho role plugin; dựa RLS/GUC | Ít object | GUC spoof; column grant phức tạp; plugin thấy bảng gốc; khó chặn platform | Loại |
| B. View dựa GUC | View `WHERE tenant_id = op_current_tenant()` | Tái dùng hàm Sprint 19 | Plugin set GUC → đọc chéo; Critical | Loại |
| C. View dựa `session_user` + role mapping (chọn) | `op_plugin_tenant()` + `core_read.*` + contract view | Không spoof GUC; allowlist cột; audit; fail-closed | Thêm role/view/function; cần quản lý mapping | **Chọn** |
| D. Giữ gateway cho Core/cross-plugin | Không direct DB cho 2 luồng này | Ít thay đổi | Trái Q1/Q7; vẫn phụ thuộc Core | Loại |
| E. Grant rộng bảng plugin cho nhau | Consumer SELECT bảng producer | Đơn giản | Phá ranh giới module; khó thu hồi; rủi ro cao | Loại |
| F. Database-per-plugin | Tách DB vật lý | Cô lập mạnh | Trái Q2/Q12; chi phí cao | Loại |

## 4. Hệ quả

### 4.1. Tích cực

- Q1 được đáp ứng mà không phá cô lập tenant; plugin không thể spoof GUC để đọc Core.
- Cross-plugin read có hợp đồng rõ, không grant bảng gốc; dễ audit/thu hồi.
- Rollback rẻ: drop view/grant/mapping; dữ liệu plugin không đổi.
- Tận dụng schema/role hiện có; không thêm DB/hạ tầng per-tenant.

### 4.2. Tiêu cực

- Thêm `core_meta`, `core_read`, role `openerp_meta`, `tenant_<id8>_reader`, mapping và view; vận hành phải quản lý.
- `openerp_meta` là `NOLOGIN`, không `BYPASSRLS`; vẫn là role mạnh vì sở hữu view/function và (nếu Core scope bật RLS) có policy `USING (true)` trên 3 bảng; phải audit, không login, không grant.
- Contract view phải version hóa và cập nhật khi producer đổi schema; nếu không, consumer gãy.
- Log `log_statement='all'` cho role direct tăng dung lượng log và có residual literal/PII; cần retention/rotation, che log sink và QA scan (S-07).
- Cross-plugin write qua Kafka làm chậm/không đồng bộ; form phải đổi trạng thái `PENDING`/`APPLIED`/`FAILED`.

### 4.3. Trung tính

- Không đổi schema dữ liệu plugin; direct/gateway dùng cùng bảng.
- Không đổi `tenant_id`/RLS Core.
- Không đổi UI nghiệp vụ; chỉ API/CLI quản trị.

## 5. Điểm rủi ro và mức độ

| Hạng mục | Vì sao là thay đổi lớn | Mức | Giảm thiểu |
| :--- | :--- | :--- | :--- |
| Q1 — đọc bảng Core | Mở quyền đọc Core cho plugin; nếu sai là rò tenant/platform | **Critical** | View + `session_user` mapping; ma trận; test cross-tenant; audit; không grant bảng gốc. |
| Q7 — bỏ gRPC/Proxy | Gãy 9 plugin/cross-plugin nếu không có đường thay thế | **High** | Dual-mode; contract view; Kafka; canary; rollback. |
| Q11 — từng plugin/dual-mode | Nhiều trạng thái, dễ lẫn gateway/direct | **High** | `data_access_mode`; shadow read; test matrix; PM theo dõi. |
| Cross-plugin contract | Producer/consumer lệch version | High | Manifest version; install check; fail-closed. |
| `openerp_meta` policy `USING (true)` trên 3 bảng Core scope | Role mạnh nếu bị lạm dụng, dù không `BYPASSRLS` | High | `NOLOGIN`; không grant; policy chỉ `SELECT`; view lọc tenant; audit; review. |
| `openerp_control` `CREATEROLE`/`pg_signal_backend` | Role control-plane mạnh | High | `NOLOGIN`; chỉ dùng qua `SET LOCAL ROLE` trong transaction có audit; `openerp_app` không có `CREATEROLE`; DBA review. |
| Log volume/PII | `log_statement='all'` ghi literal SQL | Medium | Chỉ role direct; parameterized SQL; `log_parameter_max_length=0`; che log sink; retention; QA scan (S-07). |

## 6. Kiểm chứng

| Mã | Kịch bản | Kỳ vọng | Loại test |
| :--- | :--- | :--- | :--- |
| V-S21-01 | Role tenant A/plugin X `SELECT core_read.user_scope_v` | Chỉ rows tenant A | PostgreSQL thật |
| V-S21-02 | Role A `SET app.current_tenant_id = B` rồi `SELECT core_read.*` | Vẫn chỉ A | PostgreSQL thật |
| V-S21-03 | Role A `SELECT` schema B / contract view B | `permission denied` | PostgreSQL thật |
| V-S21-04 | Role A `SELECT` bảng gốc Core/producer | `permission denied` | PostgreSQL thật |
| V-S21-05 | Role A `INSERT/UPDATE/DELETE core_read.*`/bảng Core | `permission denied` | PostgreSQL thật |
| V-S21-06 | Mapping revoke; role A đọc lại `core_read.*` | 0 dòng/permission denied | PostgreSQL thật |
| V-S21-07 | Role A `SET ROLE` role B | `permission denied` | PostgreSQL thật |
| V-S21-08 | Role A `SET SESSION AUTHORIZATION` | `permission denied` | PostgreSQL thật |
| V-S21-09 | Contract view thiếu/lệch version | Install fail mã xác định | Integration |
| V-S21-10 | Audit log Core-read | Có tenant/plugin/role/view/trace; không secret | Log + DB |
| V-S21-11 | `openerp_meta` không login; không grant cho plugin | `permission denied` | PostgreSQL thật |
| V-S21-12 | Platform-admin table access | `permission denied` | PostgreSQL thật |

**Không dùng H2/mock DB.** Test suite phải chạy bằng role thật (`openerp_app`, `pdb_*`), không superuser; assert `rolsuper=false`, `rolbypassrls=false`, `rolcreatedb=false`, `rolcreaterole=false`.

## 7. Rollout và rollback

| Bước | Hành động | Rollback |
| :--- | :--- | :--- |
| 1 | Tạo `core_meta`, `core_read`, mapping, function, view; chưa grant cho plugin | Drop schema/view/function; không ảnh hưởng dữ liệu |
| 2 | Provision `tenant_<id8>_reader`, grant view; tạo direct role thử | Revoke role/grant; drop role |
| 3 | Bật direct cho 1 plugin/tenant; theo dõi | Về `GATEWAY`; revoke credential |
| 4 | Mở rộng theo plugin | Về `GATEWAY` từng plugin |
| 5 | Retire gateway path | Giữ tag/backup; có thể khôi phục code cũ |

## 8. Câu hỏi mở

1. Có cần cấp `tenant_id` trong `core_read` view để debug? Mặc định không; nếu cần, thêm cột nhưng vẫn lọc tenant.
2. Có cần `pgaudit` bắt buộc? Mặc định dùng `log_statement='all'` built-in (DBA set); `pgaudit.log='read,write,ddl,role'` tùy chọn nếu có extension. `pgaudit` không thay thế yêu cầu grant/Role; không dùng `mod` cho `pgaudit.log`.
3. Trigger `enforce_tenant_column` có bật cho mọi bảng plugin không? Đề xuất bật cho bảng có `tenant_id`; cần đo overhead và test migration seed.
4. Q13 đã chốt plugin tự backup/restore/health; role/backup proof gate chi tiết ADR-002 0.8 mục 2.1.1/2.11. **M-06/M-07/S-26 đã được xử lý tại các bản 0.6–0.8.** Bản **0.9** chốt thêm 10 cross-plugin contract view + PII allowlist `TASK-627` theo `CONF-S21-001` 1.3 (A2), đồng bộ `DES-DB-S21-001` 0.12 §7.4/§7.7. Không còn điểm pending thiết kế ở phạm vi ma trận truy cập.
5. Q14 là chuẩn bước 08; ADR này không tuyên bố QA Pass.

## 9. Tham chiếu

- [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) mục 3 AC-S21-04, mục 4 Q1/Q2/Q7/Q8.
- [AGENTS.md](../../../../AGENTS.md) — Multi-tenant, Entity Registry, điều cấm #3/#4/#24.
- [ADR-S19-001](../../sprint_19_platform_hardening/05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md) — RLS/GUC hiện hành.
- [DES-DB-S19-001](../../sprint_19_platform_hardening/06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) — phân loại bảng Core.
- [V10.0.0](../../../../src/backend/src/main/resources/db/migration/V10.0.0__core_rls_tenant_isolation.sql) — RLS Core.
- [V7.0.7](../../../../src/backend/src/main/resources/db/migration/V7.0.7__organization_cutover_drop_legacy.sql) — drop bảng org cũ.
- [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) — DDL/view/grant chi tiết.

## 10. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Đề xuất mô hình direct own + Core read view + contract view; ma trận 3 bảng Core; 8 contract cross-plugin; fail-closed; risk Q1/Q7/Q11 | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Approved/Design ready |
| 0.2 | 2026-12-08 | Revision sau PM review 0.1: bỏ `BYPASSRLS` khỏi `openerp_meta`; thêm `openerp_control`; grant contract view cho role ổn định `<consumer_schema>_app`; cập nhật risk | PM review READ-S21-001 §10.3 R-S21-D01/D02/D04/D05; Self-reviewed; chưa Design ready |
| 0.3 | 2026-12-08 | Revalidate Q13/Q14: thêm role `<schema>_owner`/`<schema>_backup` vào mô hình role; Q13/Q14 chuyển Decided, tham chiếu ADR-002 2.1.1/2.11; không đổi ma trận Core-read/contract view | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: thêm `openerp_provisioner` (M-05), sửa owner schema về `<schema>_owner`, control chỉ set GUC user-settable và DBA set SUSET (M-02), `log_statement='all'` hợp lệ + pgaudit đúng lớp (M-01), ghi residual log/PII S-07; cập nhật ma trận audit/role và lịch sử | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | **Consistency pass REV-S21-001 1.1; không đổi ma trận Core-read/contract view hay baseline 0.4.** Đồng bộ tham chiếu M-06/M-07 với ADR-002 0.5 (restore drill pre-provisioned/`--schema`, verifier `openerp_verifier` + attestation/token), DES-DB 0.5, DES-ARCH 0.5, DES-API 0.5; bổ sung role `openerp_verifier` vào ghi chú Q13; cập nhật input REV 1.1/HANDOFF 1.8/baseline `86198b68` | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **Consistency pass M-06 theo evidence runtime `evidence_rev_1_2`; không đổi ma trận Core-read/contract view hay baseline 0.4.** Cập nhật tham chiếu M-06 sang ADR-002 0.6/DES-DB 0.6/DES-ARCH 0.6/DES-API 0.6: `pg_restore --role=<schema>_owner`, production drop/reprovision `api_*_v` + post-restore grant; M-07 giữ 0.5. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; Self-reviewed; **chưa Design ready/Approved** |
| 0.8 | 2026-12-08 | **S-26 + S-25 đồng bộ; không đổi ma trận Core-read/contract view hay baseline 0.4.** S-26: audit contract view dùng action first-class `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` (`action varchar(64)`), `detail.error_code` chỉ mã lỗi gốc; tham chiếu ADR-002/DES-DB/DES-ARCH/DES-API 0.8. S-25: sửa refs REV 1.3/HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. Actual PG16.16 `06_designs/db/evidence_0_8/01_s26_audit_action.log`. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.9 | 2026-12-12 | **Chốt ma trận 10 cross-plugin contract view & A2 PII allowlists (`CONF-S21-001` 1.3 / `TASK-627`):** thêm `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`; mở rộng `api_catalog_type_v`/`api_catalog_item_v` sang `TENANT_OR_SYSTEM` (`WHERE tenant_id IS NULL OR tenant_id = public.op_plugin_tenant()`); chuẩn hóa canonical `api_employee_profile_v` (32 cột PII allowlist thay draft `api_employee_document_v`) và `api_form_response_v` (11 cột PII allowlist gồm `responder_email`, `entity_write_*`); bổ sung quy tắc `DROP VIEW + CREATE VIEW` khi đổi danh sách cột view hiện hữu. Đồng bộ `SOL` 1.0, `DES-DB` 0.12. | `CONF-S21-001` 1.3 (A2); `HANDOFF-S21-028` 1.0; `TASK-627`; `DES-DB-S21-001` 0.12; Self-reviewed (`Ready for Independent Review`) |
| 0.10 | 2026-12-14 | **Reopen amendment (phạm vi của ADR này):** thêm §2.1.1 làm rõ dữ liệu chính plugin đi qua Entity/Repository định kiểu (reverse Q6) và view `core_read.*`/`api_*_v` là DB-level read contract đọc bằng credential plugin, không REST/không gRPC (O-R21-01). **Không đổi** ma trận Core 2.4, 10 contract view 2.6.2, role 2.2, GUC/session_user 2.3. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; Self-reviewed; **Draft/Proposed, Pending** |
| 0.11 | 2026-12-14 | **F-03:** §2.1.1 hiệu chỉnh tuyên bố feasibility — resolver Hibernate hiện có trả UUID/route database, không phân giải schema plugin; trỏ cơ chế `TenantSchemaResolver` theo `(tenant, plugin)` tới DES-DB §17.1/DES-ARCH §19.2, AC-S21-19 Blocked tới khi PoC. Không đổi ma trận Core/contract view. | `REV-S21-003` 1.0 F-03; [HANDOFF-S21-042](./12_HANDOFF-S21-042_architect_review_remediation.md) 1.0; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check** |
