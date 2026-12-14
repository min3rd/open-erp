# HANDOFF-S21-016 — TASK-611 data-access-mode API + rollout evidence

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-016 / Work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — mode API 5/5 + regression 29/29 PASS; runtime 9 plugin Blocked — environment prerequisite** / 1.2 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; `TR-S21-001` 1.2 + retest BUG-326 đang chạy; BUG-326 hotfix 32/32 PASS; ADR-S21-003 1.1; DES-API 1.1; TASK-611/609/612 In Review runtime Blocked |
| Write scope | `src/backend/.../modules/plugin/db/resource/PluginDbConnectionResource.java` (platform resource class), service/support liên quan, test `.../plugin/db/**`; `tools/open-erp-cli` rollout evidence; `07_items/TASK-611_*.md`, `TASK-609_*.md`, `TASK-612_*.md` |
| Không thuộc scope | BUG-326 hotfix (đang chạy riêng), TASK-621 form outbox, sửa TR/design/ADR/rules, commit/push |

## 1. Mục tiêu

1. Bổ sung endpoint còn thiếu `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode` theo DES-API-S21-001 §8:
   - Platform `SUPER_ADMIN`; body `{mode, reason}` với `PluginDataAccessMode` GATEWAY/DIRECT/SHADOW_READ.
   - Cập nhật `public.tenant_plugins.data_access_mode` theo `(tenant_id, plugin_key)`; không tin tenant/plugin từ body; audit `DATA_ACCESS_MODE_CHANGED` (actor, previous/next, reason, trace).
   - Trả `PluginDbDataAccessModeUpdate` đúng khuôn mẫu Single; lỗi 400/403/404/409 chuẩn `UPPER_SNAKE_CASE`; không lộ secret.
   - Fail-closed: DIRECT/SHADOW_READ khi chưa có credential/binding `APPLIED` hoặc plugin không `ACTIVE` → 409/403 có mã xác định, không đổi mode.
2. Chạy rollout evidence theo SOL §8 cho 9 plugin:
   - Dùng control-plane/credential thật trong DB test; nếu thiếu role/schema/plugin container/Kafka, ghi **Blocked/Not Run** kèm lệnh, log, điều kiện môi trường; không hạ AC, không dùng package PASS thay runtime.
   - Với plugin chạy được: `GATEWAY` → `SHADOW_READ` → `DIRECT` theo thứ tự, so sánh read, rollback `GATEWAY`; ghi evidence từng plugin/tenant.
3. Chỉ sau khi có evidence 9 plugin + form outbox (TASK-621) mới xét bật `protocol-retired`/`entity-write-proxy-retired`; giữ mặc định false nếu chưa đủ.

## 2. Test bắt buộc

- Platform mode API: 200/400/403/404/409; idempotent cùng mode; audit row; tenant isolation (tenant A không đổi tenant B).
- DIRECT prerequisite thiếu credential/binding → fail-closed; sau khi cấp `APPLIED` → mode đổi được.
- `PluginDataProtocolRetirement` đọc mode mới: DIRECT bị chặn legacy; GATEWAY không bị chặn; rollback false.
- PostgreSQL/Redis thật; Kafka nếu chạy event; không H2/mock.
- Ghi log/evidence path vào TASK-611; cập nhật trạng thái **In Review** (không Done/QA Pass).

## 3. Điều kiện môi trường phải ghi rõ

- PostgreSQL 16.16 thật, role `openerp_provisioner`/`openerp_control`/`openerp_migrator` và credential/binding `APPLIED`.
- 9 plugin container/in-process runtime + `PLUGIN_SERVICE_TOKEN`, `PLUGIN_DB_CONTROL_URL`, `PLUGIN_DATA_MODE`, `PLUGIN_DATA_DIRECT_ENABLED`.
- Kafka `localhost:9092` nếu test event/outbox.
- Nếu thiếu bất kỳ điều kiện nào: ghi **Blocked — environment prerequisite** + command/log; không tuyên bố AC-S21-13 Pass.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM mở work order TASK-611: mode API + rollout evidence; ưu tiên sau BUG-326; ghi rõ điều kiện môi trường, không hạ AC | TR-S21-001 1.2; DES-API 0.8; TASK-611; quyết định điều phối viên 2026-12-08 |
| 1.1 | 2026-12-09 | Cập nhật baseline sau hotfix BUG-326 (32/32 PASS, ADR 1.1/DES-API 1.1); nhấn mạnh chỉ chạy Maven khi không có test/agent khác dùng chung PostgreSQL/Kafka; không sửa file BUG-326/TR | BUG-326 0.3; ADR-S21-003 1.1; DES-API 1.1; HANDOFF-S21-018 |
| 1.2 | 2026-12-09 | Developer bàn giao mode API DES-API 1.2 §8 + test 5/5 PASS, regression 29/29 PASS; runtime 9 plugin Blocked — on-prem V10.3.4/endpoint 404, dev DB V11.0.2 không backend/0 binding-credential; evidence `S21-016_rollout_env_prereq.log`; không hạ AC-S21-13 | `TASK-611` 0.4; logs `03/04/05/06/07_*`; `S21-016_rollout_env_prereq.log` |
