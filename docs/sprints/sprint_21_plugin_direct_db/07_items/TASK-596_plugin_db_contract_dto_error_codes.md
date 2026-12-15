# TASK-596 — Contract/DTO/error code cho plugin DB

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-596 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — DTO/error-code/enum contract hoàn tất; regression AC-S21-14 Pass (QA 1.6 + 3.0) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | Design ready PASS / TASK-597, TASK-598, TASK-599, TASK-608 / FEAT-71 |
| Write scope / baseline | `src/backend/.../modules/plugin/db/dto/**`, `.../db/api/**`, `PluginErrorCode.java`, `PluginResponseKey.java`, test `.../db/dto/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Tạo DTO record cho connection descriptor, credential issue/rotate/revoke, backup/restore/health/proof; định nghĩa error code `PLUGIN_DB_*` UPPER_SNAKE_CASE, ResponseKey i18n; giữ đúng 4 khuôn mẫu API.

**Đã triển khai (2026-12-08):**
- `modules/plugin/db/api`: 21 enum contract (mode/status/strategy/action/scope/format/compression/encryption/provider/proof operation…), `PluginDbContract` (version `1.0`, headers), `PluginDbApiTemplates` (4 khuôn mẫu), `PluginDbApiException` (map qua `GlobalExceptionMapper`).
- `modules/plugin/db/dto`: 12 request record + 22 payload record (descriptor/endpoint/session/limits, revoke/rotate/mode, backup run/proof/fail/list, restore run/result/list, health report/record/status, proof attestation/token) + `SecretString`.
- `PluginErrorCode`: thêm 16 success + 66 error `PLUGIN_DB_*`; không đổi mã cũ.
- `PluginResponseKey`: thêm các key payload DES-API §14.1 (không trùng), bổ sung 3 enum constant còn thiếu Json (`TENANT_SLUG`, `TENANT_NAME`, `LAST_ERROR_CODE`) và `BACKUP`. `Json` constant khớp 1-1 enum.
- Error envelope dùng canonical `ApiResponse`/`ApiErrorResponse`/`ApiFieldError`; không tạo envelope thứ hai.
- **S-26 (HANDOFF-S21-010):** `PluginDbCredentialAction` bổ sung đúng 3 giá trị `RESTORE_CONTRACT_VIEW_DROP`/`RESTORE_CONTRACT_VIEW_REPROVISION`/`RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED`, khớp CHECK `core_meta.plugin_db_audit.action varchar(64)` (DES-API 0.8 §14.3/V-API-33).

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-01, AC-S21-05, AC-S21-11 | Theo CONF 1.1; contract/DTO/error code đúng DES-API/DB, 4 khuôn mẫu, secret redacted | CONF 1.1; DES-API 0.6 §4–§18; DES-DB 0.7 §3/§11; ADR-002 0.7 | **PASS contract unit test 18/18**; HTTP runtime Not Run (Wave 2) |

## 3. Các thao tác

- [x] Đối chiếu DES-API §4–§12, tạo DTO/record và enum action/status; không dùng `Map<String,Object>` cho payload nghiệp vụ.
- [x] Thêm `PLUGIN_DB_*` vào `PluginErrorCode`/`PluginResponseKey`; không hardcode tiếng Việt trong `errors[]`.
- [x] Viết unit contract test cho serialize/deserialize, redaction secret, 4 khuôn mẫu.
- [x] Compile backend; ghi log `logs/sprint21-dev/wave1-b.log` (gitignored).
- [ ] Compile SDK: **Not Run** — SDK thuộc Package F (HANDOFF-S21-008), ngoài write scope Package B.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff source; docs liên quan không sửa (design/review ngoài scope).
- [x] Backend test JUnit 5 + Jackson trên contract thuần; không H2/in-memory DB; không chạm luồng DB nên không cần PostgreSQL/Redis cho package này. Frontend không viết `.spec.ts`.
- [x] 4 khuôn mẫu API, `errors[]` không tiếng Việt; secret `toString()` redacted; payload key qua `PluginResponseKey.Json`.
- [ ] Reviewer/QA xác nhận — chưa có; không tự chuyển Done.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** exit 0 (lần đầu FAIL do Package C đang sửa `PluginMigrationExecutor`/caller ngoài scope; retry sau khi Package C hoàn tất) | `logs/sprint21-dev/wave1-b.log` |
| `mvn -f src/backend/pom.xml -Dtest=PluginDbDtoSerializationTest,PluginDbApiTemplateTest,PluginDbContractCatalogTest test` | **PASS** 18/18, 0 failure/error/skip | `logs/sprint21-dev/wave1-b.log` |

## 5. Bàn giao và lịch sử

### 5.1. File đã đổi

- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/api/*` (24 file: 21 enum + `PluginDbContract`, `PluginDbApiTemplates`, `PluginDbApiException`).
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/dto/*` (35 file: 12 request record, 22 payload record, `SecretString`).
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/api/PluginErrorCode.java` (chỉ thêm `PLUGIN_DB_*`).
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/api/PluginResponseKey.java` (chỉ thêm key/constant; sửa 0 key cũ).
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/dto/PluginDbDtoSerializationTest.java`.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/dto/PluginDbApiTemplateTest.java`.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/dto/PluginDbContractCatalogTest.java`.
- **S-26:** `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/api/PluginDbCredentialAction.java` (thêm 3 action contract-view) và `PluginDbContractCatalogTest.java` (expected 41 giá trị).

### 5.2. Kết quả thực tế

- Serialize/deserialize: descriptor, issue/proof/restore/health request, enum wire value, `SecretString` scalar.
- Redaction: `SecretString.toString()`, descriptor/endpoint/proof-token `toString()` không chứa secret; status response không có password/host/port/secret_ref.
- 4 khuôn mẫu: single `success/code/message/params/data`; paginated `items/page/size/total_items/total_pages` (không `content`/`records`/`total_elements`/`total`); list `data.items`; error `success=false/code/message/params/errors[{field,code,params}]/timestamp`, JSON toàn ASCII (không tiếng Việt).
- Catalog: 82 mã `PLUGIN_DB_*`, `PluginDbCredentialAction` 41 giá trị trùng DB CHECK (38 cũ + 3 action S-26), `PluginResponseKey.Json` parity.

### 5.3. Not Run / Blocked

- HTTP resource/service runtime (Wave 2 TASK-597/598/619), backup/restore/health worker (TASK-608/616/617), SDK (Package F) — Not Run.
- TypeScript enum sync `@shared/enums`: ngoài write scope Package B và HANDOFF-S21-010 (chỉ Java enum). DES-API 0.8 yêu cầu enum TS cùng 3 action S-26; `@shared/enums` hiện chưa có `PluginDbCredentialAction` — cần task frontend riêng trước khi UI/consumer TS dùng audit action.
- QA/reviewer độc lập, TR-S21-001, DoD — không phải việc của Developer.

### 5.4. Rủi ro / điểm cần Architect-PM xác nhận

1. **DES-API §9 mâu thuẫn nội tại:** ví dụ trả `"health": "UP"` (scalar) nhưng Q13 yêu cầu `health` object (`status/reported_at/stale_after/stale`). Đã triển khai **Q13 object** (`PluginDbHealthSummary`) + accessor Java `healthStatus()`; cần Architect xác nhận trước khi consumer dùng.
2. **Thiếu success code cho 3 endpoint platform list:** DES-API §16 không liệt kê mã cho `/db-health`, `/db-backups`, `/db-restore-runs`. Đã thêm additive `PLUGIN_DB_HEALTH_LIST_SUCCESS`, `PLUGIN_DB_BACKUP_LIST_SUCCESS`, `PLUGIN_DB_RESTORE_RUN_LIST_SUCCESS`; cần Architect bổ sung vào DES-API/i18n.
3. **`verification` trong backup complete** không có vocabulary đóng trong design; giữ `String` thay vì tự tạo enum.
4. **`plugin_status`** dùng core `TenantPluginStatus`; design nhắc `RESTORING` nhưng enum hiện chưa có (thuộc lifecycle/Package A) — cần bổ sung khi triển khai restore.
5. **Concurrency:** Package C đã sửa `PluginMigrationExecutor`/`TenantDatasourceService` trong cùng working tree; Developer Package B không chỉnh các file này. Compile full chỉ PASS sau khi Package C đồng bộ caller.

### 5.5. Bước tiếp

- PM giao reviewer/QA kiểm contract; chuyển `Done` chỉ sau xác nhận.
- Wave 2 dùng `db/api` + `db/dto` cho `PluginDbConnectionResource`; Architect chốt 2 điểm 5.4(1)(2) trước khi viết consumer.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer triển khai Package B: 21 enum + 35 DTO/`SecretString` + `PluginDbContract`/`PluginDbApiTemplates`/`PluginDbApiException`; 82 mã `PLUGIN_DB_*`; key payload; test 18/18 PASS; trạng thái `In Review`; ghi 2 điểm cần Architect xác nhận | HANDOFF-S21-007 1.0 Package B; DES-API 0.6; DES-DB 0.7; ADR-002 0.7 |
| 0.3 | 2026-12-08 | S-26 (HANDOFF-S21-010): `PluginDbCredentialAction` 38 → 41 giá trị (3 action contract-view); cập nhật catalog test; `mvn compile` PASS, enum xác nhận trên class đã compile bằng jshell (41 giá trị, đúng 3 tên mới); `PluginDbContractCatalogTest` qua Maven **Not Run được** do lỗi Jandex/test-compile từ file agent khác đang sửa đồng thời (không phải file S-26) — không claim PASS; TS enum vẫn ngoài scope | DES-API 0.8 §14.3/V-API-33; DES-DB 0.8 §3.5; HANDOFF-S21-010 1.0 |
