# FEAT-73 — Schema/migration ownership, Entity Registry và backup proof gate

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-73 / Feature / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — các task con High/Medium đã Done/Resolved theo TR 3.0 + REV-S21-002 5.0; bảng task con bên dưới giữ trạng thái lịch sử 2026-12-08, trạng thái hiện hành lấy từ file item con; không Critical/High mở |
| Owner/agent / reviewer | `sdlc-pm` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-601/620; TASK-597/598 / TASK-609, TASK-611, TASK-618 / Sprint 21 |
| Write scope / baseline | `docs/sprints/sprint_21_plugin_direct_db/07_items/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu

Core sở hữu schema/role/history; plugin cung cấp migration/checksum; runtime không DDL; destructive migration/gỡ plugin phải có backup proof/attestation; backup/restore/health control plane theo Q13.

## 2. Task con có file riêng

| Task | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-605](./TASK-605_migration_executor_provisioner_chain.md) | `sdlc-developer` | TASK-601, TASK-620 | `PluginMigrationExecutor.java`, `PluginSchemaBootstrap.java`, `TenantDatasourceService.java`, `PluginLifecycleService.java` (hook), test | Blocked |
| [TASK-606](./TASK-606_migration_checksum_rollback_lock.md) | `sdlc-developer` | TASK-605 | `PluginMigrationExecutor.java`, `tools/open-erp-cli/**`, `plugins/*/migrations/**` (tooling only) | Blocked |
| [TASK-607](./TASK-607_entity_registry_schema_verification.md) | `sdlc-developer` | TASK-605 | `PluginEntityRegistrar.java`, `PluginSchemaBootstrap.java`, registry/resource test | Blocked |
| [TASK-608](./TASK-608_backup_restore_health_contract_drill.md) | `sdlc-developer` | TASK-597, TASK-598, TASK-605, TASK-606 | `src/backend/.../db/backup/**`, `.../db/restore/**`, `.../db/health/**`, migration `V11.0.3__plugin_db_backup_restore_health.sql`, resource, test | Blocked |
| [TASK-616](./TASK-616_backup_proof_gate_verifier_job.md) | `sdlc-developer` | TASK-608 | `src/backend/.../db/proof/**`, migration `V11.0.4__plugin_db_backup_proof.sql`, verifier job, test | Blocked |
| [TASK-617](./TASK-617_health_report_aggregate_api.md) | `sdlc-developer` | TASK-608 | `src/backend/.../db/health/**`, resource, test | In Review |
| [TASK-629](./TASK-629_plugin_backup_health_client_and_container_e2e.md) | `sdlc-developer` | TASK-608, TASK-616, TASK-617, TASK-622, TASK-623, TASK-628 | SDK/plugin backup/restore/health client + E2E 3-container thật (`T21-11`/`08`/`AC-06`) | To Do |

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
