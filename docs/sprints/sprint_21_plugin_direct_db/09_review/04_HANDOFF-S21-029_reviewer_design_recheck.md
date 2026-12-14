# HANDOFF-S21-029 — Reviewer re-check thiết kế 100% Sprint 21 (REV-S21-001 1.6)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-029 / Independent reviewer work order / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Delivered — `REV-S21-001` 1.6 PASS (0 Critical/High/Medium; 4 Low `S-36`..`S-39`)** / 1.0 / 2026-12-12 |
| Baseline | `feat/sprint-21-plugin-direct-db` (đã đồng bộ `origin/develop` `bd8b9f4b`); `REV-S21-001` 1.5 FAIL; `CONF-S21-001` **1.3** (2026-12-12); `SOL-S21-001` 1.0; `ADR-S21-001` 0.9; `ADR-S21-003` 1.2; `DES-ARCH` 0.12; `DES-DB` 0.12; `DES-API` 1.4; `HANDOFF-S21-028` 1.0; `TASK-621…630` |
| Write scope | `09_review/01_REV-S21-001_independent_design_review.md` (thêm addendum 1.6, giữ lịch sử 1.0–1.5), `09_review/evidence_rev_1_6/**` nếu cần; không sửa design/code/TR/item/CONF/rules |
| Không thuộc scope | QA sign-off bước 08 (`TR-S21-001`), PM DoD/Design ready, sửa code/design, commit/push |

## 1. Phạm vi re-check

1. **M-12 Phương án B (đã duyệt tại `CONF-S21-001` 1.3):** xác nhận nguồn quyết định, kiểm tra thiết kế `ack-timeout` > ngân sách retry/DLQ (1800s > ~1055s + startup fail-closed check), cơ chế ops replay có kiểm soát (không thêm `LATE_APPLIED`, không tự `FAILED -> OK`, không duplicate target row), residual hẹp và test `T21-15`/`V-ARCH-45`/`V-API-41` nhất quán giữa `CONF 1.3`, `SOL 1.0`, `DES-ARCH 0.12`, `DES-API 1.4`.
2. **TASK-625 (hướng B SQL/ORM facade dual-mode):** kiểm tra `SOL 1.0` §8.4, `DES-ARCH 0.12` §17, `TASK-625 0.3` (SDK facade `PluginSqlQuery`, `PluginDataAccess`/`PluginDataClient` overload, `PluginDbClient.queryPage`, normalization parity, tenant isolation không dựa GUC, `pageThrough`, rollback `GATEWAY`, `T625-01…07` / `V-ARCH-47…53`).
3. **TASK-627 Contract Views & PII Allowlists (`CONF 1.3` A2):** kiểm tra `ADR-S21-001 0.9`, `DES-DB 0.12` §7.4/§7.7:
   - Toàn bộ 12 cross-plugin read IDs (`form -> catalog` `TENANT_OR_SYSTEM`, `attendance -> organization`, `document-template -> employee.get / form.response.get / form.file.get / workflow.instance.list / org.branch.list`, `attendance / document-template -> employee.assignment.list`).
   - Ràng buộc PII (`api_employee_profile_v`, `api_form_response_v` + `responder_email`): allowlist cột tường minh (không `SELECT *`), `openerp_meta` owner (`security_barrier=true`), `op_plugin_tenant()` theo `session_user`, không bảng gốc/platform, quy tắc `DROP VIEW` + `CREATE VIEW` khi mở rộng cột view cũ, kiểm chứng SQL parity.
4. **Đóng M-14, S-30, S-33, S-34, S-35, OBS-05/06:**
   - **M-14:** `TASK-621` 0.7 và `TASK-622` 0.7 không còn mâu thuẫn residual atomicity `CONF 1.2`/`1.3`.
   - **S-30:** Hợp đồng endpoint legacy `/api/v1/internal/entity-write` trên target cho `PROXY` rollback `T21-08` khi chưa retire (`entity-write-proxy-retired=false`) và trả `410` sau P4.
   - **S-33:** `dispatch-token-ttl-seconds` max = 60s đồng bộ giữa §13.3, §16.4.1 và `DES-API` §3.3.
   - **S-34:** Write scope `TASK-622` 0.7 và `TASK-627` 0.2 đã bao phủ `PluginManifest`/`PluginDescriptorRegistry` (`cross_plugin_writes` / `cross_plugin_reads`).
   - **S-35:** Thứ tự denylist trước asset public và từ chối `aud=plugin-dispatch` ngoài path dispatch trong `PluginInProcessGateFilter`.
   - **OBS-05/06:** Đồng bộ `ADR-S21-003` 1.2 & `DES-API` 1.4 (`401`, thứ tự fanout 403 trước JWT, `CrossPluginWritePayloadKey` `DECISION`/`REASON`/`CODE`/`TRACE`, §8 `404`/`MODE_CHANGE`/guard, D-11/D-12).
5. **Mở rộng hạ tầng 100% (`CONF 1.3` A3):** rà soát tính đầy đủ của thiết kế & mapping sang `TASK-628`, `TASK-629`, `TASK-630` cho `PgBouncer` (`session` + `auth_query`), `MinIO` S3 storage adapter, `Vault` KV v2, `postgres-replica` / `DEDICATED`, `Prometheus` metrics/alert, plugin-side health push & backup/restore client, `PLATFORM_ACCESS` app-layer audit & log sink, E2E 3 container thật.

## 2. Cách kiểm chứng

- Đọc đối chiếu toàn bộ `CONF 1.3`, `SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES-ARCH 0.12`, `DES-DB 0.12`, `DES-API 1.4`, `TASK-621…630` và source hiện hành (read-only).
- Ghi verdict **PASS / FAIL** vào cùng `REV-S21-001`, tăng **1.6**, giữ nguyên lịch sử 1.0–1.5.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` đạt 0 lỗi; không commit/push.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-12 | PM tạo work order re-check thiết kế 100% (`CONF 1.3`, `SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES 0.12/0.12/1.4`, `TASK-621…630`) cho `REV-S21-001` 1.6 | CONF-S21-001 1.3; HANDOFF-S21-028; REV-S21-001 1.5 |
