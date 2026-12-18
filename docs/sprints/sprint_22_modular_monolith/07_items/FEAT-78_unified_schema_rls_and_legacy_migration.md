# FEAT-78 — Một schema thống nhất + tenant_id + RLS fail-closed + migration dữ liệu legacy

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-78 / Feature / Sprint 22 (`sprint_22_modular_monolith`) |
| Severity / trạng thái | **High** / **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186) |
| Owner/agent / reviewer | `sdlc-pm` / `sdlc-pm` + QA |
| Cập nhật / input version | 2026-12-17 / [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-03 |
| Task con có file riêng | TASK-688, TASK-689 |

## 1. Mục tiêu

Một schema thống nhất + tenant_id + RLS fail-closed + migration dữ liệu legacy

## 2. Task con

| Task | Owner | depends_on | Trạng thái |
| :--- | :--- | :--- | :--- |
| [TASK-688](./TASK-688_W1_unified_db_migration_rls_migrator.md) | `sdlc-developer` | — | Done |
| [TASK-689](./TASK-689_W2_pu_public_schema_guc_entity_registry.md) | `sdlc-developer` | — | Done |

## 3. Tiêu chí hoàn thành

- [ ] Các task con cam kết Done có bằng chứng (build/test/QA).
- [ ] AC liên quan được QA Pass trong TR-S22-001 canonical (hoặc ghi rõ Not Run/Blocked).
- [ ] Không còn Critical/High mở trong phạm vi FEAT.
- [ ] Tài liệu/guide liên quan đồng bộ; `check-docs` Pass.

> Trạng thái thật lấy từ file item con + TR; không suy từ checkbox.

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
