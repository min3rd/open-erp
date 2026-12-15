# REFACTOR-7 — SDK PluginDataClient → PluginDataAccess/PluginDbClient

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REFACTOR-7 / Refactor / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — SDK plugin data client facade hoàn tất rồi được thay bằng typed facade REFACTOR-10 theo scope mở lại; AC-S21-08/13/19 Pass; không residual mở |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-599, TASK-600 / TASK-618 / FEAT-71 |
| Write scope / baseline | `plugins/sdk/src/main/java/.../data/**`, `plugins/sdk/pom.xml` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Tách facade `PluginDataAccess` khỏi `PluginDataClient`; direct client dùng descriptor/pool; giữ API tương thích 9 plugin; không đổi business logic.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-08, AC-S21-13 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / DES-ARCH-API 0.6 | SDK test PASS; 9 plugin build PASS; gateway runtime E2E Not Run |

## 3. Các thao tác

- [x] Tạo interface/facade + implementation.
- [x] Giữ `PluginDataClient` delegate.
- [x] Test compile 9 plugin + direct smoke catalog/attendance (direct suite PostgreSQL thật; plugin build).

## 4. Tiêu chí và kiểm chứng

- [x] Giữ hành vi plugin hiện hữu; build 9 plugin PASS.
- [x] Backend test PostgreSQL/Redis thật; không frontend `.spec.ts`.
- [ ] Reviewer/QA xác nhận; N/A có lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** exit 0 — SDK + 9 plugin compile/package, gồm test-compile các subclass `PluginDataClient` | `logs/sprint21-dev/plugin-build-final.log` |
| `mvn -f plugins/sdk/pom.xml test` | **PASS** 35/35, exit 0; gồm direct suite PostgreSQL 16.16 thật | `logs/sprint21-dev/sdk-test-final-2.log` |
| `mvn -f plugins/sdk/pom.xml -DskipTests -q package` | **PASS** exit 0 | `logs/sprint21-dev/sdk-package-final.log` |

## 5. Bàn giao và lịch sử

### 5.1. File đã đổi

- `plugins/sdk/src/main/java/.../data/PluginDataClient.java` — chỉ còn API tương thích, delegate sang `PluginDataAccess`; giữ `BatchStatement`, thêm `health()` object; constructor protected no-arg cho test subclass hiện hữu; Javadoc `@deprecated` theo ADR-003.
- `.../data/PluginDataGatewayTransport.java` — tách nguyên code gRPC/token/Otel khỏi `PluginDataClient`; `PluginDataBatchStatement` thay nested `BatchStatement` nội bộ.
- `.../data/PluginDataAccess.java`, `PluginDataAccessRouter.java`, `GatewayPluginDataAccess.java`, `DirectPluginDataAccess.java`, `ShadowPluginDataAccess.java`.
- `.../data/PluginDbClient.java`, `PluginDbConnectionManager.java`, `PluginDbSession.java`, DTO/enum/settings/error code (chi tiết TASK-599).
- `plugins/sdk/pom.xml` — JDBC driver/HikariCP/jsr310.
- Test `plugins/sdk/src/test/java/.../data/**`.

### 5.2. Kết quả thực tế

- 9 plugin không sửa source; các subclass test `extends PluginDataClient` vẫn compile nhờ constructor no-arg protected.
- Hành vi mặc định không đổi: `plugin.data.mode=GATEWAY` (default) + kill switch false → gọi transport gRPC cũ với cùng metadata/token/Otel.
- Direct path dùng `PluginDbClient`/pool/descriptor mới; shadow/fallback theo TASK-600.
- Build plugin PASS gồm test-compile (attendance, office-webapp có subclass `PluginDataClient`).

### 5.3. Not Run / Blocked

- Chạy E2E gateway cũ sau refactor (gRPC thật + service token): **Not Run** — không có gateway Core trong test SDK; code transport giữ nguyên và compile PASS.
- CDI runtime của plugin Quarkus app (khởi động app, inject `PluginDataClient`): **Not Run** — build/package PASS; QA E2E bước 08.
- QA/reviewer/TR: **Not Run**.

### 5.4. Rủi ro / điểm cần xác nhận

1. `PluginDataClient` được đánh dấu `@Deprecated`; plugin build có warning (không fail). Xóa class sau P4 theo ADR-003.
2. Constructor no-arg protected chỉ phục vụ test subclass; production phải dùng CDI để có `PluginDataAccess`.
3. Gateway transport được di chuyển nhưng không đổi logic; nếu QA phát hiện khác biệt hành vi, so sánh với baseline `PluginDataClient` trước refactor.

### 5.5. Bước tiếp

- PM giao reviewer/QA kiểm compile 9 plugin + gateway regression; chuyển Done sau xác nhận.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo REFACTOR sau Design ready | READ-S21-001 1.3; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Package F: tách transport, `PluginDataClient` delegate, no-arg cho test subclass; build 9 plugin PASS; SDK test PASS; ghi Not Run gateway E2E | HANDOFF-S21-008 1.0 Package F; ADR-003 0.6 §2.2.1 |
