# FEAT-74 — Protocol retirement, rollout 9 plugin, docs và bằng chứng Q14

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-74 / Feature / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — các task con High/Medium đã Done/Resolved theo TR 3.0 + REV-S21-002 5.0; bảng task con bên dưới giữ trạng thái lịch sử 2026-12-08, trạng thái hiện hành lấy từ file item con; không Critical/High mở |
| Owner/agent / reviewer | `sdlc-pm` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | FEAT-71/72/73 hoàn tất phần nền; TASK-615 chỉ sau người dùng duyệt ADR-S21-003 / Sprint DoD, customer acceptance / Sprint 21 |
| Write scope / baseline | `docs/sprints/sprint_21_plugin_direct_db/07_items/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu

Chuyển từng plugin sang direct DB, bỏ gRPC/Internal Write Proxy sau khi đủ điều kiện, giữ Kafka cho event/outbox; regression SaaS/in-process; cập nhật developer/deployment guide; QA E2E và một TR canonical.

## 2. Task con có file riêng

| Task | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-609](./TASK-609_remove_grpc_internal_proxy.md) | `sdlc-developer` | TASK-599, TASK-600, TASK-611 | `PluginDataGrpcService.java`, `InternalEntityWriteProxyResource.java`, gateway routes/config, consumer | Blocked |
| [TASK-610](./TASK-610_kafka_form_write_outbox.md) | `sdlc-developer` | TASK-609 | `src/backend/.../eventhub/**`, `event_outbox` consumer/producer, test | Blocked |
| [TASK-611](./TASK-611_rollout_9_plugins.md) | `sdlc-developer` | TASK-599, TASK-600, TASK-602, TASK-605, TASK-607, TASK-608, TASK-616 | `plugins/*/plugin.json`, `plugins/*/src/main/resources/application.properties`, config/docs | Blocked |
| [TASK-612](./TASK-612_saas_inprocess_regression.md) | `sdlc-developer` | TASK-609, TASK-610, TASK-611 | `src/backend/.../runtime/**`, test regression, config | Blocked |
| [TASK-613](./TASK-613_developer_guide_plugin_db_access.md) | `sdlc-developer` | TASK-599, TASK-600, TASK-611 | `docs/08_developer_guides/create_new_plugin_guide.md`, `plugin_db_direct_access_guide.md` (mới), `docs/08_developer_guides/00_READING_GUIDE.md` | Blocked |
| [TASK-614](./TASK-614_deployment_guide_runbook.md) | `sdlc-developer` | TASK-601, TASK-608, TASK-616, TASK-620 | `docs/07_deployment_guides/plugin_db_direct_access_deployment_guide.md` (mới), `plugin_manager_infrastructure_guide.md` | Blocked |
| [TASK-615](./TASK-615_apply_rule_amendment_after_approval.md) | `sdlc-pm` (sau duyệt) | Người dùng duyệt ADR-S21-003; TASK-609/611 | `AGENTS.md` (#24), `.agents/rules/agent_architect.md` §2.7, docs liên quan | Blocked |
| [TASK-618](./TASK-618_q14_e2e_tr_canonical.md) | `sdlc-qa` | TASK-599…TASK-630; dev handoff | `docs/sprints/.../08_testing/01_TP-S21-001_*.md`, `02_TR-S21-001_*.md`, `08_testing/evidence/**` | In Progress |
| [TASK-621](./TASK-621_form_plugin_outbox_producer_target_consumer.md) | `sdlc-developer` | TASK-610, TASK-622, TASK-623 | Form producer OUTBOX + target applier | In Review |
| [TASK-622](./TASK-622_core_cross_plugin_write_companion.md) | `sdlc-developer` | TASK-610, TASK-621 | Core status/dispatch/settlement/timeout + S-34/OBS-05 | In Review |
| [TASK-623](./TASK-623_target_plugin_entity_write_applier.md) | `sdlc-developer` | TASK-622, TASK-621 | Employee/catalog applier + S-30 legacy endpoint | In Review |
| [TASK-624](./TASK-624_form_pending_entity_write_ui.md) | `sdlc-developer` | TASK-621 | Form `PENDING` UI badge/i18n (backlog) | Backlog |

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
