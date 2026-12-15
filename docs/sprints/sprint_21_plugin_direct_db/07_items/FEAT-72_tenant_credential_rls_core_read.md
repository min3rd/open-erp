# FEAT-72 — Cô lập tenant/credential/RLS, Core-read và cross-plugin contract

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-72 / Feature / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — các task con High/Medium đã Done/Resolved theo TR 3.0 + REV-S21-002 5.0; bảng task con bên dưới giữ trạng thái lịch sử 2026-12-08, trạng thái hiện hành lấy từ file item con; không Critical/High mở |
| Owner/agent / reviewer | `sdlc-pm` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | Design ready PASS; TASK-596 / TASK-599, TASK-605, TASK-611 / Sprint 21 |
| Write scope / baseline | `docs/sprints/sprint_21_plugin_direct_db/07_items/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu

Role least privilege, schema-per-(tenant, plugin), core_read view chỉ đọc dữ liệu Core trong tenant đã xác thực, contract view read-only cho cross-plugin; audit/fail-closed và chống đọc chéo tenant/plugin.

## 2. Task con có file riêng

| Task | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-601](./TASK-601_db_control_plane_roles_grants.md) | `sdlc-developer` | Design ready PASS | `src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql`, test SQL | To Do |
| [TASK-602](./TASK-602_core_read_contract_view_provisioning.md) | `sdlc-developer` | TASK-601 | `src/backend/.../modules/plugin/db/view/**`, migration `V11.0.2__plugin_core_read_contract_views.sql`, test | Blocked |
| [TASK-603](./TASK-603_security_fail_closed_tests.md) | `sdlc-developer` | TASK-599, TASK-601, TASK-602 | `src/backend/src/test/java/.../plugin/db/**`, `scripts/qa/s21/**` | Blocked |
| [TASK-604](./TASK-604_audit_leak_platform_boundary.md) | `sdlc-developer` | TASK-601, TASK-603 | `src/backend/.../db/audit/**`, test log/audit, `scripts/qa/s21/**` | Blocked |
| [TASK-620](./TASK-620_provisioner_bootstrap_audit_sequence.md) | `sdlc-developer` | TASK-601 | `docker/postgres/init/04-create-plugin-db-roles.sql`, `scripts/ops/s21/**`, test SQL | In Review |
| [TASK-627](./TASK-627_cross_plugin_contract_view_pii_gap.md) | `sdlc-developer` | TASK-602/603/604, TASK-625 | Contract views + PII allowlists (`api_*_v`), manifest `cross_plugin_reads` | To Do |
| [TASK-630](./TASK-630_observability_prometheus_platform_audit_schedulers.md) | `sdlc-developer` | TASK-598, TASK-604, TASK-619, TASK-622 | Prometheus metrics/alerts, `PLATFORM_ACCESS` audit, Core-read log sink, OBS-01/02/05/07 | To Do |

Task không có file riêng trong danh sách trên không được tính Done; mọi thay đổi phải truy vết về task/AC.

## 3. Tiêu chí hoàn thành

- [ ] Các task con cam kết đã Done có evidence.
- [ ] AC liên quan đã QA Pass trong `TR-S21-001` canonical.
- [ ] Không còn Critical/High mở trong phạm vi FEAT.
- [ ] Docs/guide liên quan đồng bộ; `check-docs` Pass.

## 4. Rủi ro và phụ thuộc

- Phụ thuộc Design ready + DB control plane; không sửa file Sprint 19/20.
- Direct DB/9 plugin là thay đổi lớn; rollout từng plugin, dual-mode/rollback.

## 5. Bàn giao

Baseline, output, test đã/chưa chạy, reviewer/QA, blocker. Link TR/REV thay vì sao chép kết quả.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo FEAT sau Design ready; cấp task con | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
