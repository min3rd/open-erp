# TASK-627 — Contract view/PII gap cho cross-plugin read DIRECT

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-627 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** (Developer hoàn tất W1-B: 10 contract views + PII allowlists + `S-37`/`S-38` + `V-DB-627-01..06` PASS trên PostgreSQL 16 thật; chờ QA bước 08 nghiệm thu trên `TR-S21-001`) |
| Owner/agent / reviewer | `sdlc-developer` (đã triển khai) / `sdlc-qa` |
| Cập nhật / input version | 2026-12-12 / CONF **1.3** (A2); DES-DB **0.12** §7.4/§7.7; DES-ARCH **0.12** §17; SOL **1.0** §8.4; ADR-S21-001 **0.9**; REV-S21-001 **1.6** (`S-37`, `S-38`); HANDOFF-S21-030 **1.0** (W1-B) |
| depends_on / blocks / parent | TASK-602/603/604, TASK-625 / TASK-625 T2/T3, AC-S21-04 / FEAT-72 |
| Write scope | `src/backend/.../modules/plugin/db/view/PluginDbContractCatalog.java`, `PluginDbContractViewService.java`, migration/provisioning view, `plugins/{form,attendance,document-template,catalog,organization,workflow,employee}/plugin.json` (`cross_plugin_reads`), test; không sửa TR/CONF |

## 1. Vấn đề

DES-DB 0.11 §7.7 ghi gap:
- form → catalog: view `TENANT_OR_SYSTEM` thiếu system row/`tenant_id`/cột descriptor.
- attendance → organization: thiếu `api_org_branch_v`, `api_org_department_v`, manifest `cross_plugin_reads`.
- document-template → employee PII, form `responder_email`/entity-write columns, workflow `instance.list`, organization branch: thiếu view/contract hoặc cần duyệt PII.

Chưa xử lý thì cross-plugin read DIRECT của TASK-625 T2/T3 không thể QA; không được hạ AC-S21-04.

## 2. Mục tiêu

1. Theo `CONF-S21-001` 1.3 (A2, 2026-12-12) và `DES-DB-S21-001` 0.12 §7.7, Architect đã chốt đầy đủ view + cột allowlist cho cả non-PII và PII (`api_employee_profile_v`, `api_form_response_v` kèm `responder_email` + `entity_write_*`, `api_catalog_type_v`/`api_catalog_item_v` `TENANT_OR_SYSTEM`, `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`, `api_form_file_v`).
2. Developer cập nhật `PluginDbContractCatalog` / provisioning (`DROP VIEW` + `CREATE VIEW` khi mở rộng cột) + grant cho `<consumer_schema>_app` + manifest `cross_plugin_reads`; test tenant A/B, system row (`TENANT_OR_SYSTEM`), base-table denied, version mismatch fail-closed, audit không lộ PII value. Bắt buộc áp dụng `REV-S21-001` 1.6 Low: **`S-37`** điều kiện view `TENANT_OR_SYSTEM` dùng `public.op_plugin_tenant() IS NOT NULL AND (tenant_id IS NULL OR tenant_id = public.op_plugin_tenant())` để fail-closed 0 dòng khi role bị revoke; **`S-38`** tên contract trong `plugins/*/plugin.json` tuân thủ `PluginManifest.CONTRACT_PATTERN` (`^[a-z][a-z0-9_]{1,119}$`, chỉ dùng dấu gạch dưới).
3. QA chạy kiểm chứng cross-plugin read DIRECT 9/9 sau khi có view/grant; ghi cùng `TR-S21-001`.

## 3. Điều kiện hoàn thành

- Không còn gap view/PII chưa có quyết định/owner.
- Base table denied; chỉ contract view; tenant isolation PASS.
- Không commit/push khi chưa có chỉ thị.

## 4. Kết quả triển khai & Kiểm chứng (W1-B — 2026-12-12)

### 4.1. File đã thay đổi / bổ sung
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/view/PluginDbContractCatalog.java`:
  - Khai báo đầy đủ **10 contract views v1.0** với danh sách cột tường minh (cấm `SELECT *`), enum `TenantScope` (`TENANT_ONLY` / `TENANT_OR_SYSTEM`), `DataClassification` (`NON_PII` / `PII`), helper `findByViewName(...)`, và dedupe `sourceColumns()` bằng `LinkedHashSet` để tránh trùng `tenant_id` khi `GRANT SELECT (...)` trên view `TENANT_OR_SYSTEM`.
  - Danh mục 10 view: `api_employee_identity_v` (8 cột), `api_employee_assignment_v` (11 cột), `api_employee_profile_v` (32 cột allowlist A2, `PII`, thay thế draft `api_employee_document_v`), `api_form_response_v` (11 cột gồm `responder_email`, `answers`, `entity_write_*`, `PII`), `api_form_file_v` (9 cột), `api_catalog_type_v` (18 cột, `TENANT_OR_SYSTEM`), `api_catalog_item_v` (18 cột, `TENANT_OR_SYSTEM`, loại trừ `created_by`/`updated_by`), `api_org_branch_v` (9 cột, producer `org-structure`), `api_org_department_v` (9 cột, producer `org-structure`), `api_workflow_instance_v` (10 cột, loại trừ `context`/`idempotency_key`).
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/view/PluginDbContractViewService.java`:
  - Áp dụng bắt buộc **`S-37`**: view `TENANT_OR_SYSTEM` sinh điều kiện `WHERE public.op_plugin_tenant() IS NOT NULL AND (s.tenant_id IS NULL OR s.tenant_id = public.op_plugin_tenant())` để role bị revoke hoặc rogue role (`op_plugin_tenant() IS NULL`) luôn nhận 0 dòng (fail-closed đúng `V-S21-06`).
  - Thực thi `DROP VIEW IF EXISTS ...; CREATE VIEW ... WITH (security_barrier = true) AS SELECT ...; ALTER VIEW ... OWNER TO openerp_meta; REVOKE ALL ... FROM PUBLIC;` trong 1 transaction provisioning + re-grant `USAGE`/`SELECT` cho consumer hiện tại và mọi `<consumer_schema>_app` đang `ACTIVE` (tránh `SQLSTATE 42P16` khi nâng cấp cột và không làm mất quyền consumer cùng view); ghi audit `VIEW_REVOKE` (`UPGRADE_REPLACED`) + `VIEW_GRANT` không chứa giá trị/tên cột PII.
  - Dọn draft `api_employee_document_v` (nếu còn tồn tại và thuộc `openerp_meta`) và thu hồi grant cũ khi reprovision `employee`.
- 7 manifest `plugins/{catalog,organization,workflow,employee,form,attendance,document-template}/plugin.json`: đồng bộ `cross_plugin_reads` khớp 10 contract views + cột allowlist chính xác và tên contract gạch dưới tuân thủ **`S-38`** (`PluginManifest.CONTRACT_PATTERN`).
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/view/PluginDbContractViewTask627Test.java`: thêm 7 test chạy trên PostgreSQL 16 thật phủ đầy đủ `V-DB-627-01..06` và kiểm tra danh mục 10 view.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginManifestSchema21Test.java`: bổ sung test đối chiếu parity 100% giữa `cross_plugin_reads` trong toàn bộ manifest với `PluginDbContractCatalog` và quy tắc `S-38`.

### 4.2. Bằng chứng kiểm chứng thật (PostgreSQL 16 & Redis)
- Lệnh chạy (Windows PowerShell 5.1, port riêng `-Dquarkus.http.test-port=18091`):
  `mvn -f src/backend/pom.xml -B -ntp "-Dquarkus.http.test-port=18091" "-Dtest=PluginDbContractView*,PluginDbCoreRead*,PluginManifestSchema21Test,PluginAdminServiceManifestValidationTest,PluginDbDataAccessModeApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- Kết quả thật (`EXIT_CODE=0`, **36/36 PASS, 0 Failures, 0 Errors, 0 Skipped**):
  - `PluginManifestSchema21Test`: 10/10 PASS
  - `PluginDbDataAccessModeApiTest`: 5/5 PASS
  - `PluginDbContractViewServiceTest`: 5/5 PASS
  - `PluginDbContractViewTask627Test` (`V-DB-627-01..06` + catalog check): 7/7 PASS
  - `PluginAdminServiceManifestValidationTest`: 9/9 PASS
- Chưa chạy trong phạm vi W1-B: full backend test suite & QA bước 08 (`TR-S21-001`), và `mvn -f plugins/pom.xml` (tránh xung đột `plugins/sdk/target` với gói W1-A song song; đã đọc tĩnh xác nhận `EmployeeCrossPluginManifestTest`/`CatalogCrossPluginManifestTest`/`FormCrossPluginManifestTest` không chạm `cross_plugin_reads`).

### 4.3. Lưu ý chuyển tiếp cho Wave 2 / QA (ngoài write scope W1-B)
1. `PluginDbSecurityFailClosedTest.contractAllowlistDoesNotExposeHardDeniedPiiOrSystemColumns()` (nằm ngoài write scope W1-B) đang viết theo baseline `DES-DB` 0.8 trước khi `CONF-S21-001` 1.3 (A2) duyệt `national_id`/`tax_code`/`social_insurance_no`/`health_insurance_no`/`responder_email` trên các view `DataClassification.PII` (`api_employee_profile_v`, `api_form_response_v`) và `system_type_id`/`system_item_id` trên view `TENANT_OR_SYSTEM` (`api_catalog_type_v`, `api_catalog_item_v`); cần cập nhật test này ở Wave 2 để chỉ cấm các cột PII trên view `NON_PII` và giữ hard-deny cho `ip_hash`, `scan_error`, `created_by`, `updated_by`, `notes`, `photo_url`, `scope_sync_status`, `archived_at`, `version`, `context`, `idempotency_key`.
2. `PluginDbDataAccessModeService.assertContracts(...)` (nằm ngoài write scope W1-B) hiện kiểm tra `grantActive(tenant, pluginKey, producer, view)` cho mọi phần tử `cross_plugin_reads` kể cả bản ghi export của chính producer (`producer.equals(pluginKey)`); cần bỏ qua entry tự export (`producer.equals(pluginKey)`) ở Wave 2 trước khi chuyển các plugin producer (`catalog`, `employee`, `form`, `org-structure`, `workflow`) sang `DIRECT`.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-09 | PM tạo item từ DES-DB 0.11 §7.7; PII cần người dùng/owner duyệt trước | DES-DB 0.11 §7.7; DES-ARCH 0.11 §17; HANDOFF-S21-027 |
| 0.2 | 2026-12-12 | PM cập nhật theo `CONF-S21-001` 1.3 (A2 đã duyệt PII allowlist qua `api_*_v`) và `HANDOFF-S21-028`; mở rộng write scope rõ file Core/manifest; chuyển **To Do (chờ Design ready `REV-S21-001` 1.6)** | CONF-S21-001 1.3; HANDOFF-S21-028 |
| 0.3 | 2026-12-12 | `REV-S21-001` 1.6 **PASS**; Design ready **READY**; PM bổ sung ràng buộc triển khai `S-37` (`op_plugin_tenant() IS NOT NULL` cho `TENANT_OR_SYSTEM`) và `S-38` (`CONTRACT_PATTERN` gạch dưới trong `plugin.json`) | REV-S21-001 1.6 |
| 0.4 | 2026-12-12 | Developer hoàn tất W1-B (10 contract views, `S-37`, `S-38`, 7 `plugin.json`, `V-DB-627-01..06` 36/36 PASS trên PG16/Redis thật); chuyển **In Review** | HANDOFF-S21-030 1.0 (W1-B) |
