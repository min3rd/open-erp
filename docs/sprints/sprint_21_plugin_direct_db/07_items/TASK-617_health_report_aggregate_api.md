# TASK-617 — Health report/aggregate API

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-617 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — health report aggregate API; AC-S21-11 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.8; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.8; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.8; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-608 / TASK-618 / FEAT-73 |
| Write scope / baseline | `src/backend/.../db/health/**`, resource, test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Plugin health push/report; Core aggregate/staleness/circuit; plugin DB down không làm Core down; tenant isolation.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-11, AC-S21-14 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Tạo API push/aggregate; RLS/audit; không trả secret (health report không có secret nên không cần `no-store`).
- [x] Test stale/tenant spoof, plugin down/không plugin active, aggregate `UNKNOWN`; audit `HEALTH_REPORT`.
- [x] Ghi residual: chưa có runtime plugin push thật; metric/alert Prometheus chưa nối.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI (UI N/A).
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** (exit 0) | 2026-12-08 |
| `PluginDbHealthPgTest` | **PASS** 3/3, PostgreSQL 16.16 `s21_dev_g` | Log `logs/sprint21-dev/package-g-tests-2026-12-08.log` |
| Fresh report → `UP`; stale (`now() > stale_after`) → `UNKNOWN`, `stale=true`; list trả effective `UNKNOWN` | **PASS** | `PluginDbHealthPgTest#freshAndStaleAggregation` |
| Tenant A không ghi tenant B (`403 PLUGIN_DB_PLUGIN_NOT_ACTIVE`); row B giữ nguyên | **PASS** | `#tenantSpoofDoesNotOverwriteOtherTenant` |
| `checked_at` quá cũ/tương lai → `409 PLUGIN_DB_HEALTH_STALE_REPORT`, không upsert | **PASS** | `#staleReportRejected` |
| Audit `HEALTH_REPORT` ghi đúng tenant/plugin | **PASS** | Cùng test |

## 5. Bàn giao và lịch sử

**Files đổi (main):** `modules/plugin/db/health/{PluginDbHealthService,PluginDbHealthResource}.java`; dùng `db/backup/PluginDbControlSupport` + `PluginDbInternalAuth`. Không sửa `db/dto/**`, `db/api/**`, `db/credential/**`, V11.0.0/1/2.

**Files đổi (test):** `src/backend/src/test/java/.../plugin/db/health/PluginDbHealthPgTest.java`, harness `S21gTestDatabase.java`.

**Đã kiểm:** upsert theo `(tenant_id, plugin_key)` từ tenant token; `reported_at`/`stale_after` server-side; aggregate hiệu lực `UNKNOWN` khi stale; tenant spoof fail-closed; audit.

**Chưa kiểm / residual:**
- Chưa có plugin runtime gửi report thật (QA/plugin team); API contract đã sẵn.
- Chưa nối metric/alert Prometheus/Grafana; `HEALTH_REPORT` audit là nguồn hiện tại.
- Platform list yêu cầu `tenant_id` tường minh vì RLS app role; cross-tenant list chưa mở.
- `PluginDataAccessMode` health `mode` lấy từ body; token chỉ ràng tenant/plugin, không xác thực mode (plugin tự khai).

**Bước tiếp:** PM giao QA/reviewer độc lập; QA bước 08 chạy Q13-13/Q13-14 với plugin down/stale. Không tự chuyển Done.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Wave 3A: health push/aggregate + RLS/stale/spoof test PG16.16; chuyển In Review | HANDOFF-S21-011 1.0; DES-DB/ARCH/API 0.8; ADR-002 0.8 |
