# HANDOFF-S21-028 — Thiết kế hoàn thiện 100% phạm vi Sprint 21 (A1/A2/A3 + S-33/S-35/S-30/OBS-05-06)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-028 / Architect work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Architect** / 1.0 / 2026-12-12 |
| Baseline | `feat/sprint-21-plugin-direct-db` (đã đồng bộ `origin/develop` `bd8b9f4b`, giải quyết xong conflict); `CONF-S21-001` **1.3** (2026-12-12); `SOL-S21-001` 0.9; `ADR-S21-001` 0.8; `ADR-S21-003` 1.1; `DES-ARCH-S21-001` 0.11; `DES-DB-S21-001` 0.11; `DES-API-S21-001` 1.3; `REV-S21-001` 1.5; `TR-S21-001` 1.4 |
| Write scope | `05_solutions/01_SOL-S21-001_*.md`, `05_solutions/02_ADR-S21-001_*.md`, `05_solutions/04_ADR-S21-003_*.md`, `06_designs/architecture/01_DES-ARCH-S21-001_*.md`, `06_designs/db/01_DES-DB-S21-001_*.md`, `06_designs/api/01_DES-API-S21-001_*.md` (chỉ sửa 6 file này; không sửa code/test/CONF/TR/REV/items) |
| Không thuộc scope | Viết code `src/`/`plugins/`, sửa `CONF-S21-001`, sửa `07_items/`, sửa `TR-S21-001`/`REV-S21-001`, tự ký Design ready/QA, `git commit`/`push` |

## 1. Bối cảnh và quyết định đã được người dùng duyệt (`CONF-S21-001` 1.3, 2026-12-12)

1. **A1 (M-12 late-success):** Người dùng chọn **Phương án B** tại `DES-ARCH-S21-001` §16.11 — cấu hình `ack-timeout` > ngân sách retry/DLQ (`1800s` > `~1055s`), ops replay có kiểm soát, và **chấp nhận residual hẹp** (nếu rớt response ở lần cuối cùng sau retry/DLQ, target có thể có data trong khi form giữ `FAILED`, bắt buộc cảnh báo + ops replay có kiểm soát, không tự `FAILED -> OK`, không thêm `LATE_APPLIED`).
2. **A2 (TASK-627 PII contract view):** Người dùng duyệt mở contract view PII theo **allowlist chặt chẽ** (`employee profile` + `responder_email`) chỉ qua `api_*_v` của `openerp_meta` (`security_barrier=true`), lọc `op_plugin_tenant()` theo `session_user`, có audit và tenant isolation, để 9/9 plugin chạy `DIRECT`.
3. **A3 (Phạm vi 100%):** Làm đầy đủ 100% Sprint 21 gồm endpoint legacy **S-30** (`/api/v1/internal/entity-write`) trên target plugin cho `PROXY` rollback tạm trước khi retire (`T21-08`), và bật/kiểm chứng đầy đủ hạ tầng & runtime (`PgBouncer` session pooling + `auth_query`, `MinIO` S3 storage adapter, `Vault` KV v2 secret store, `postgres-replica`, `Prometheus` metric/alert, plugin-side health push & backup/restore client, `PLATFORM_ACCESS` app-layer audit + Core-read log sink, E2E 3 container thật `T21-11`).

## 2. Yêu cầu cập nhật chi tiết theo từng mục

1. **Chốt M-12 Phương án B (`SOL-S21-001`, `DES-ARCH-S21-001` §16.11, `DES-API-S21-001`):**
   - Chuyển trạng thái M-12 từ `Pending user decision` sang **Phương án B đã duyệt tại `CONF-S21-001` 1.3 (2026-12-12)**.
   - Đặc tả cơ chế **ops replay có kiểm soát** (query/filter request DLQ/`ACK_TIMEOUT` có cảnh báo, kiểm tra target inbox theo `event_id` hoặc replay an toàn idempotent qua target applier mà không tạo bản ghi thứ hai, audit `CROSS_PLUGIN_WRITE` replay/ops actor, không đổi status enum 4 giá trị `PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`).
   - Cập nhật **T21-15 / V-ARCH-45 / V-API-41**: chuyển từ `Blocked` sang kịch bản kiểm chứng Phương án B (budget check `ack-timeout >= retry_budget`, DLQ/late-attempt replay có kiểm soát, không duplicate target row, ghi nhận residual hẹp).
2. **Đóng `S-33`, `S-35`, `S-30`, `OBS-05/06`:**
   - **S-33:** Đồng bộ `openerp.cross-plugin-write.dispatch-token-ttl-seconds` trong `DES-ARCH` §13.3 thành `min 30 / max 60` (khớp §16.4.1 & `DES-API` §3.3 `exp <= 60s`), kèm startup fail-closed check.
   - **S-35:** Bổ sung rõ vào `DES-ARCH` §16.4.1 & `DES-API` §3.3 thứ tự kiểm tra tại `PluginInProcessGateFilter`: denylist `PluginInternalCommandPaths.isDispatchOnly` chạy **trước** nhánh asset public (`asset=true`), và gate từ chối token có `aud=plugin-dispatch` / `dispatch_scope` trên mọi internal path khác (`401`/`403`, không rewrite).
   - **S-30:** Cập nhật `DES-ARCH` §16.10 #10, `DES-API` §3.3, `ADR-S21-003` §2.2.1: bổ sung hợp đồng endpoint legacy `POST /api/v1/internal/entity-write` (hoặc route tương ứng Core Proxy forward) trên target plugin (`employee`, `catalog`) chỉ phục vụ kiểm chứng `T21-08` rollback `FORM_ENTITY_WRITE_MODE=PROXY` khi `entity-write-proxy-retired=false`, dùng lại idempotency inbox để không duplicate; sau P4 bật `entity-write-proxy-retired=true` vẫn trả `410 ENTITY_WRITE_PROXY_RETIRED` và xóa sau P4.
   - **OBS-05 / OBS-06:** Rà và chốt đồng bộ giữa `ADR-S21-003` 1.1 §2.2.4 và `DES-API` 1.3 §3.1: giữ thứ tự fanout header -> 403 trước JWT, giữ mã 401 hiện hữu (`UNAUTHORIZED` / `TENANT_CONTEXT_REQUIRED` / `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`), và chốt bổ sung wire keys `DECISION`/`REASON`/`CODE`/`TRACE` (wire `trace`) vào `CrossPluginWritePayloadKey` (bỏ string literal). Đồng bộ các discrepancy nhỏ ở `DES-API` §8 (`404 PLUGIN_NOT_FOUND`, audit action `MODE_CHANGE`, platform guard `SUPER_ADMIN`) và D-11/D-12 (`PluginDbHealthSummary`, 3 list success codes).
3. **Chốt thiết kế chi tiết `TASK-627` Contract Views & PII Allowlists (`ADR-S21-001`, `DES-DB-S21-001` §7.4 & §7.7, `DES-API-S21-001`):**
   - Chuyển toàn bộ bảng §7.7 từ `Pending`/`Blocker` sang **Approved design theo `CONF-S21-001` 1.3**, liệt kê đầy đủ view name, source table, SQL `WHERE` (`op_plugin_tenant()` hoặc `TENANT_OR_SYSTEM` `tenant_id IS NULL OR tenant_id = public.op_plugin_tenant()`), danh sách cột chính xác (`allowlist`), phân loại `data_classification`, consumer plugin, và manifest `cross_plugin_reads`:
     - `form -> catalog`: `api_catalog_type_v` (`TENANT_OR_SYSTEM`, expose `tenant_id` + cột descriptor cần thiết), `api_catalog_item_v` (`TENANT_OR_SYSTEM`, expose `tenant_id` + cột descriptor/parent/version cần thiết).
     - `attendance -> organization`: `api_org_branch_v`, `api_org_department_v` (tenant-scoped).
     - `document-template -> organization`: `api_org_branch_v`.
     - `document-template -> workflow`: `api_workflow_instance_v` (tenant-scoped).
     - `document-template -> employee` (`employee.get`, **A2 PII allowlist**): `api_employee_profile_v` (chốt rõ allowlist cột hồ sơ PII được phép đọc qua view — không `SELECT *`, không cấp bảng gốc, audit + `log_statement='all'` + scan không PII leak).
     - `document-template -> form` (`form.response.get`, **A2 PII allowlist**): `api_form_response_v` bổ sung `responder_email`, `entity_write_status`, `entity_write_error`, `entity_write_event_id`; `api_form_file_v` đồng bộ `created_at` + manifest `cross_plugin_reads`.
     - `attendance / document-template -> employee` (`employee.assignment.list`): `api_employee_assignment_v` đồng bộ manifest.
   - Bổ sung SQL mẫu/quy tắc `DROP VIEW` + `CREATE VIEW` khi mở rộng cột view hiện có (`api_catalog_type_v`, `api_catalog_item_v`, `api_form_response_v`) và kiểm chứng SQL parity cho `TASK-627`.
4. **Rà soát & chuẩn hóa thiết kế cho phần mở rộng hạ tầng 100% (`SOL-S21-001`, `DES-ARCH-S21-001`, `DES-DB-S21-001`, `DES-API-S21-001`):**
   - **PgBouncer:** cập nhật config/design `docker/pgbouncer/pgbouncer.ini` chuyển `pool_mode = session` + `auth_query` (thay static `userlist.txt` chỉ có `openerp`) khi dùng cho plugin direct DB, đảm bảo `session_user = pdb_*`, `op_plugin_tenant()`, `CONNECTION LIMIT` và test trên port 6432.
   - **MinIO (`S3`/`MINIO` backup storage):** đặc tả adapter S3/MinIO cho `PluginDbBackupArtifactVerifier` + luồng upload/verify `backup.dump` + `manifest.json` của plugin lên `openerp-minio` (thay vì reject `_STORAGE_UNAVAILABLE`).
   - **Vault (KV v2 secret store):** đặc tả profile/cấu hình Vault dev + E2E lifecycle `VaultSecretStore` (`openerp.plugin.db.secret.provider=VAULT`), fail-closed khi thiếu config/down.
   - **PostgreSQL Read-Replica (`postgres-replica`):** xác nhận route read/read-after-write/fallback/strict-replica giữa `postgres-primary` (5432) và `postgres-replica` (5433) + `DEDICATED` descriptor route.
   - **Prometheus metrics & alert (`AC-S21-09`), plugin-side backup/restore/health runtime client (`AC-S21-11`/`14`), `PLATFORM_ACCESS` app-layer audit & Core-read log sink (`AC-S21-12`):** rà soát đồng bộ tên metric, endpoint/audit action (`PLATFORM_ACCESS` đã có trong enum DB `V11.0.0` và `PluginDbCredentialAction`), cơ chế plugin scheduler push health + chạy `pg_dump` (kèm TOC filter `api_*_v`) / `pg_restore` lên MinIO, và container E2E 3 plugin (`T21-11`).
5. **Cập nhật version, lịch sử, header input (`CONF-S21-001` 1.3) và chạy `check-docs.mjs` cho 6 file thiết kế trước khi bàn giao PM.**

## 3. Gate bàn giao
- 0 mâu thuẫn giữa `CONF-S21-001` 1.3, `SOL`, `ADR-001`, `ADR-003`, `DES-ARCH`, `DES-DB`, `DES-API`.
- Không còn điểm `Pending user decision` hay `Blocker chờ duyệt` trên `M-12`, `TASK-627` PII, `S-30`, `S-33`, `S-35`, `OBS-05/06`.
- Đủ contract DB/API/runtime/infra để `sdlc-qa` re-check thành `REV-S21-001` 1.6 PASS và Developer triển khai ngay.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` trên các file đã sửa trả 0 lỗi.
