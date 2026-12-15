# TASK-600 — Dual-mode facade GATEWAY/DIRECT/SHADOW_READ

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-600 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — dual-mode GATEWAY/DIRECT/SHADOW_READ + rollback gRPC; AC-S21-13 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-599 / TASK-609, TASK-611 / FEAT-71 |
| Write scope / baseline | `plugins/sdk/src/main/java/.../data/PluginDataAccess.java`, `DirectPluginDataAccess.java`, `GatewayPluginDataAccess.java`, `ShadowPluginDataAccess.java`, config / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Giữ `PluginDataClient` tương thích; facade chọn GATEWAY/DIRECT/SHADOW_READ qua `plugin.data.mode` và kill switch; shadow so sánh read, fallback gateway.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-13 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Facade unit 7/7 PASS; 9 plugin build PASS; E2E shadow với Core gateway Not Run |

## 3. Các thao tác

- [x] Tạo interface/facade + 3 implementation; `PluginDataClient` delegate để plugin cũ không phải sửa.
- [x] Config `plugin.data.mode`, global kill switch, timeout; log/metric mode.
- [x] Test compile 9 plugin, direct smoke, shadow mismatch cảnh báo, fallback gateway khi cờ tắt.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation, 4 khuôn mẫu API (SDK không phát HTTP API), i18n/Zero-Emoji/stable ID nếu có UI (N/A).
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f plugins/sdk/pom.xml test` | **PASS** 35/35: facade 7/7 + direct suite 16/16 + contract/HTTP/cache | `logs/sprint21-dev/sdk-test-final-2.log` |
| `mvn -f plugins/sdk/pom.xml -Dtest=PluginDataFacadeTest test` | **PASS** 7/7: GATEWAY/DIRECT/kill switch/shadow mismatch/shadow fallback/shadow write/invalid mode | `plugins/sdk/target/surefire-reports/TEST-com.vn9melody.openerp.plugin.sdk.data.PluginDataFacadeTest.xml` |
| `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** exit 0 — SDK + 9 plugin compile/package | `logs/sprint21-dev/plugin-build-final.log` |

## 5. Bàn giao và lịch sử

### 5.1. File đã đổi

- `plugins/sdk/src/main/java/.../data/PluginDataAccess.java` — facade named-query + `health()` object.
- `.../data/PluginDataAccessRouter.java` — chọn mode; `plugin.data.direct-enabled=false` (hoặc Core `openerp.plugin.db.direct-enabled=false` khi in-process) luôn ép GATEWAY; mode lạ fail-safe GATEWAY.
- `.../data/GatewayPluginDataAccess.java` — bọc `PluginDataGatewayTransport` (legacy gRPC); health `UNKNOWN`.
- `.../data/DirectPluginDataAccess.java` — gọi `PluginDbClient`; named query cần `PluginQueryRegistry`, thiếu → `410 PLUGIN_DATA_PROTOCOL_RETIRED`.
- `.../data/ShadowPluginDataAccess.java` — read chạy gateway + direct, luôn trả gateway; so sánh count/hash SHA-256; mismatch/fallback log WARN không chứa row value/secret; write/executeBatch chỉ gateway.
- `.../data/PluginDataClient.java` — delegate toàn bộ method cũ sang facade; giữ `BatchStatement`; no-arg protected cho test subclass hiện hữu.
- `.../data/PluginDataSettings.java`, `PluginDataSettingsProducer.java` — mode/kill switch/timeout/pool config.

### 5.2. Kết quả thực tế

- GATEWAY → `GatewayPluginDataAccess`; DIRECT → `DirectPluginDataAccess`; SHADOW_READ → `ShadowPluginDataAccess`.
- Bật direct cần cả `plugin.data.mode=DIRECT|SHADOW_READ` và `plugin.data.direct-enabled=true` (mặc định false, fail-safe); Core `openerp.plugin.db.direct-enabled` (in-process, nếu có) ghi đè và false luôn ép GATEWAY.
- Kill switch false ép GATEWAY dù mode cấu hình DIRECT/SHADOW_READ; mode không hợp lệ → GATEWAY.
- Shadow mismatch tăng `mismatchCount` và log count/hash; direct lỗi tăng `fallbackCount` và trả gateway result; shadow write không gọi direct.
- 9 plugin không phải sửa source; build plugin PASS (xem TASK-599/REFACTOR-7).
- Health facade trả `PluginDbHealthSummary` (Q13 object) qua `PluginDataClient.health()`.

### 5.3. Not Run / Blocked

- Shadow E2E với Core gateway thật + credential direct thật: **Not Run** — cần Package D control plane và tenant test; unit test dùng fake gateway/direct, direct suite dùng PostgreSQL thật.
- `TenantContext.dataAccessMode` theo request: **Blocked ngoài write scope** (`runtime/**`); hiện mode là cấu hình `plugin.data.mode`.
- Metrics Prometheus/Micrometer cho mode/mismatch: **Not Run** — SDK chỉ log; metric thuộc Core/plugin runtime (DES-ARCH §11).
- QA/reviewer/TR: **Not Run**.

### 5.4. Rủi ro / điểm cần Architect-PM xác nhận

1. **Mode theo request:** cần thống nhất follow-up `TenantContext.dataAccessMode` (DES-ARCH §10) hoặc chấp nhận config tĩnh cho Sprint 21.
2. **Shadow named query:** nếu plugin còn dùng query descriptor trong SHADOW_READ, direct cần `PluginQueryRegistry`; thiếu registry thì shadow fallback gateway (không so sánh được). Đây là hành vi fail-safe, không phải PASS shadow thật.
3. **Log mismatch:** chỉ log hash/count, không log row value để tránh PII; QA cần metric/alert riêng nếu muốn ngưỡng go/no-go.
4. **Gateway transport:** code gRPC được di chuyển nguyên trạng; chưa chạy lại E2E gateway trong package này (plugin build compile PASS).

### 5.5. Bước tiếp

- PM giao reviewer/QA; QA test shadow/rollback khi có Core gateway + direct credential.
- Chỉ chuyển Done sau xác nhận reviewer/QA.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready | READ-S21-001 1.3; CONF 1.1 |
| 0.2 | 2026-12-08 | Developer Package F: facade + GATEWAY/DIRECT/SHADOW_READ; kill switch; shadow compare/fallback; `PluginDataClient` delegate; facade unit 7/7 PASS; ghi Not Run mode theo request | HANDOFF-S21-008 1.0 Package F; DES-ARCH 0.6 §10; ADR-003 0.6 |
