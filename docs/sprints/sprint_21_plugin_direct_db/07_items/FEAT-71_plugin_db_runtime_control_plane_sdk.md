# FEAT-71 — Plugin DB runtime/control plane và SDK direct access

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-71 / Feature / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — các task con High/Medium đã Done/Resolved theo TR 3.0 + REV-S21-002 5.0; bảng task con bên dưới giữ trạng thái lịch sử 2026-12-08, trạng thái hiện hành lấy từ file item con; không Critical/High mở |
| Owner/agent / reviewer | `sdlc-pm` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | Design ready PASS; TASK-596/601/620 nền / TASK-603, TASK-605, TASK-609, TASK-611, TASK-618 / Sprint 21 |
| Write scope / baseline | `docs/sprints/sprint_21_plugin_direct_db/07_items/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu

Cấp connection descriptor theo (tenant, plugin), quản lý secret/credential, SDK mở pool và truy cập PostgreSQL trực tiếp trong schema của plugin; dual-mode GATEWAY/DIRECT/SHADOW_READ có cờ và rollback.

## 2. Task con có file riêng

| Task | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-596](./TASK-596_plugin_db_contract_dto_error_codes.md) | `sdlc-developer` | Design ready PASS | `src/backend/.../modules/plugin/db/dto/**`, `.../db/api/**`, `PluginErrorCode.java`, `PluginResponseKey.java`, `docs/sprints/.../06_designs/api/**` (chỉ đọc) | To Do |
| [TASK-597](./TASK-597_secret_store_encrypted_secret.md) | `sdlc-developer` | TASK-596 | `src/backend/.../modules/plugin/db/secret/**`, config secret manager, test `.../db/secret/**` | Blocked |
| [TASK-598](./TASK-598_credential_lifecycle_issue_rotate_revoke.md) | `sdlc-developer` | TASK-596, TASK-597, TASK-601, TASK-620 | `src/backend/.../modules/plugin/db/credential/**`, `.../db/resource/PluginDbConnectionResource.java`, test | Blocked |
| [TASK-599](./TASK-599_sdk_direct_pool_quota_replica.md) | `sdlc-developer` | TASK-596, TASK-597, TASK-598, TASK-601 | `plugins/sdk/pom.xml`, `plugins/sdk/src/main/java/.../data/**`, test `.../data/**` | Blocked |
| [TASK-600](./TASK-600_dual_mode_facade_gateway_direct_shadow.md) | `sdlc-developer` | TASK-599 | `plugins/sdk/src/main/java/.../data/PluginDataAccess.java`, `DirectPluginDataAccess.java`, `GatewayPluginDataAccess.java`, `ShadowPluginDataAccess.java`, config | Blocked |
| [TASK-619](./TASK-619_dba_settings_gate_role_activation.md) | `sdlc-developer` | TASK-597, TASK-601, TASK-620 | `src/backend/.../modules/plugin/db/settings/**`, job/scheduler config, test | In Review |
| [TASK-625](./TASK-625_direct_read_named_query_gap.md) | `sdlc-developer` | TASK-599, TASK-600, TASK-603 | SDK facade dual-mode (`PluginSqlQuery` / `queryPage`), 9 plugin read call-sites | To Do |
| [TASK-626](./TASK-626_direct_write_call_site_migration.md) | `sdlc-developer` | TASK-625, TASK-599/600 | 9 plugin 169 write call-sites sang SQL/ORM + `RETURNING` | To Do |
| [TASK-628](./TASK-628_infra_pgbouncer_minio_vault_replica.md) | `sdlc-developer` | TASK-597, TASK-599, TASK-608, TASK-616 | `docker-compose.yml`, `docker/pgbouncer/**`, MinIO/Vault/Replica/DEDICATED | To Do |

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
