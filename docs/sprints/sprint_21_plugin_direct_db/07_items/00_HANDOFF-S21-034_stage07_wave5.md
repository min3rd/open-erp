# Work Order Chặng 07 — Wave 5 (Local V11 9/9 Rollout & Retirement Regression + Guide/Runbook Sync)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-034 / Handoff (Work Order) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **In Progress — đã giao `W5-A` và `W5-B`** / 1.0 / 2026-12-14 |
| Người giao / người nhận | `sdlc-pm` / `sdlc-developer` (2 gói song song, write scope không trùng: `W5-A` runtime/items, `W5-B` docs) |
| Baseline | Nhánh `feat/sprint-21-plugin-direct-db` + Wave 1–3 (`HANDOFF-S21-030/031/032`) + Wave 4 (`HANDOFF-S21-033`: 9/9 plugin call-site dual-mode, plugin-side backup/restore/health client, E2E 3-container harness) |
| Input chuẩn | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (A1/A2/A3); [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) **1.0**; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) **0.8**; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12**; [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12**; [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4**; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) **1.6**; [HANDOFF-S21-021](00_HANDOFF-S21-021_local_v11_runtime_rollout.md) 1.0 (drill trước: 8/9) |

## 1. Gói W5-A — Full Local V11 Rollout 9/9, Regression & Retirement Switch

### 1.1. Mục tiêu & AC
1. Dựng lại local V11 từ source hiện hành (Core backend + on-prem in-process bundle 9 plugin) trong **bản copy tạm** và **DB/port cách ly** theo pattern `HANDOFF-S21-021`: không dùng chung `src/backend/target` với tiến trình khác, DB `openerp_s21v11r2`, HTTP port riêng, gRPC port riêng.
2. Chứng minh rollout mode API **9/9 plugin** `GATEWAY → SHADOW_READ → DIRECT → GATEWAY` (bao gồm `catalog` đã hết BUG-327), ledger cuối `GATEWAY`, audit `MODE_CHANGE` đầy đủ.
3. Chứng minh **DIRECT read/write thật** không còn fallback `PLUGIN_DATA_PROTOCOL_RETIRED` cho 9/9 plugin, dựa trên:
   - integration test dual-mode của từng plugin (`AttendanceDualModePostgresIntegrationTest`, `DocumentTemplateDualModePostgresIntegrationTest`, `OfficeDualModePostgresIntegrationTest` từ `W4-A`, và test T1/T2 của Wave 2/3); và
   - ít nhất một luồng read + một luồng write DIRECT chạy trên runtime bundle/plugin container thật, ghi log chứng minh SQL được thực thi (không phải gateway result).
4. `SHADOW_READ`: `fallback=0`, `mismatch=0` cho các luồng so sánh được; nếu một luồng không so sánh được, ghi rõ lý do, không đánh PASS khống.
5. Regression `SAAS` multi-tenant + `SINGLE_COMPANY` in-process: chạy lại `PluginDbDataAccessModeApiTest`, `PluginDataGatewayTest`, `PluginDataProtocolRetirementTest`, `PluginDataProtocolRetiredSwitchTest`, `OnpremInProcessRegressionTest`, `CrossPluginWrite*Test` trên PostgreSQL/Redis/Kafka thật.
6. Retirement switch check: `openerp.plugin.data.entity-write-proxy-retired=true` → legacy `POST /api/v1/internal/entity-write` trả `410 ENTITY_WRITE_PROXY_RETIRED`; `openerp.plugin.data.protocol-retired=true` → gRPC trả `PLUGIN_DATA_PROTOCOL_RETIRED`; đặt lại `false` → rollback hoạt động. Không bật mặc định.
7. Đóng bằng chứng `T21-08`/`T21-11`/`T21-15` từ `W4-B` (harness 3-container + Q13) và `T21-15` M-12 Phương án B (ack-timeout/startup fail-closed/ops replay) — đối chiếu log harness, không chạy lại nếu log đã đủ.

### 1.2. Write scope `W5-A`
- Item files: `TASK-611_rollout_9_plugins.md`, `TASK-609_remove_grpc_internal_proxy.md`, `TASK-612_saas_inprocess_regression.md`, `TASK-621_form_plugin_outbox_producer_target_consumer.md`
- Log evidence: `08_testing/evidence/logs/S21-034_*`
- Không sửa code sản phẩm trừ khi phát hiện lỗi chặn rollout trong phạm vi tối thiểu; nếu phải sửa, ghi rõ file/lý do/test lại.
- CẤM: CONF/DES/TR/READ/REV/HANDOFF; `git commit`/`git push`; H2/mock; restart `openerp-postgres-primary`/`openerp-redis`.

### 1.3. Kiểm chứng bắt buộc `W5-A`
- Log: `S21-034_00_w5a_build.log`, `S21-034_01_w5a_control_plane.log`, `S21-034_02_w5a_mode_rollout_9.log`, `S21-034_03_w5a_direct_runtime.log`, `S21-034_04_w5a_regression.log`, `S21-034_05_w5a_retirement_switch.log`, `S21-034_06_w5a_summary.log`.
- `MODE_CHANGE` audit count; ledger cuối 9/9 `GATEWAY`; không secret/PII trong log.
- Nếu wall môi trường: ghi `Blocked` + lệnh/exit code/lỗi chính xác; không hạ AC, không đánh PASS.

## 2. Gói W5-B — Developer Guide & Deployment Guide/Runbook Sync

- Mục tiêu, write scope và kiểm chứng: xem work order giao `sdlc-developer` cùng lượt (đồng bộ `plugin_db_direct_access_guide.md`, `create_new_plugin_guide.md`, `docs/08_developer_guides/00_READING_GUIDE.md`, `plugin_db_direct_access_deployment_guide.md`, `plugin_manager_infrastructure_guide.md`; `check-docs.mjs` exit 0).
- Item: `TASK-613`, `TASK-614`.

## 3. Ràng buộc chung Wave 5
- Shell Windows Git Bash; Docker infra 7 container đang chạy; không restart container nền.
- Không đưa secret/token/PII thật vào code/log/docs.
- Không tuyên bố `Done`/`QA Pass`; không `git commit`/`git push`.

## 4. Kết quả bàn giao thực tế Wave 5

| Gói | Items | Trạng thái item | Kiểm chứng thực tế | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **W5-A** | `TASK-611`, `TASK-609`, `TASK-612`, `TASK-621` | Pending | Chờ bàn giao | — |
| **W5-B** | `TASK-613` (0.4), `TASK-614` (0.4) | **In Review** | Developer guide **1.1**, Deployment guide/runbook **1.1**, `create_new_plugin_guide.md`, `docs/08_developer_guides/00_READING_GUIDE.md` **1.3**, `plugin_manager_infrastructure_guide.md` đồng bộ `CONF 1.3` (A1/A2/A3); `check-docs.mjs` **PASS 51 file/1.879 link/664 item/0 error**; 0 emoji, 0 dev secret. Log `S21-033_20`. | Chờ QA kiểm chứng nội dung guide ở bước 08 |
