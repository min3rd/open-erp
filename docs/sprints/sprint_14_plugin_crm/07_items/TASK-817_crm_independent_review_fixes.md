# [TASK-817] Sửa findings independent review — `BUG-826` (High, IR-01 audit data scope) + `BUG-827` (Medium, IR-02 workflow role users) (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-817` / Task sửa defect sau independent review (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Fixed — chờ QA retest** (`sdlc-developer` hoàn tất code + test PostgreSQL 16/Redis 7 thật trên working tree nhánh `fix/sprint-14-ir-01-02`, 2026-12-23; chưa commit/push; chờ `sdlc-qa` retest `TR-S14-001` 1.3+) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` (chốt semantics scope audit + contract Core IAM) / `sdlc-qa` retest cùng `TR-S14-001` (1.3+) / independent reviewer xác nhận lại; PM verify; independent reviewer **Pending** |
| Ngày / input version | 2026-12-23 / `REV-S14-004` 1.0 (`IR-01` High, `IR-02` Medium, `IR-03` Low docs đã sửa); `BUG-826` High; `BUG-827` Medium; `CONF-S14-001` 3.0 (`AC-01`, `AC-16`, `AC-21`, `AC-28`); `DES-API-S14-001` 1.2 §1.5; `TR-S14-001` 1.2; baseline `origin/develop` `c2eb7f02` |
| depends_on / blocks | depends_on: `TASK-804..816` (QA verified), `REV-S14-004` 1.0; blocks: QA retest `TR-S14-001` 1.3 → independent reviewer xác nhận lại → PM Gate DoD/closure; parent [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope | `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmAuditQueryService.java` (+ helper/resource nếu cần), `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmContextSupport.java`, `plugins/crm/src/test/java/.../CrmAuditApiIntegrationTest.java` + test mới/stub liên quan, `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/port/IamDirectoryPort.java`, `src/backend/src/main/java/com/vn9melody/openerp/core/security/IamDirectoryPortImpl.java`, `BUG-826`, `BUG-827`, `TASK-817`; **không** sửa ngoài scope, không migration cũ/AGENTS/rules/`.spec.ts`/docs PM/QA/`TR-S14-001`; không commit/push; không reset/rebuild container/volume dùng chung |

## 1. Mục tiêu & phạm vi

Sửa 2 finding từ independent review `REV-S14-004` 1.0 trên `origin/develop` `c2eb7f02`:
- **`BUG-826` / `IR-01` (High, bắt buộc):** `CrmAuditQueryService` inject `CrmDataScopeService` nhưng không dùng; 6 endpoint audit/export chỉ lọc `tenantId` → `SALES_MANAGER` (TEAM), `BRANCH_MANAGER`/`AR_ACCOUNTANT` (BRANCH) đọc/export được audit ngoài scope; token export không gắn actor. Yêu cầu: áp data scope cho `approvalHistory`, `fieldDiffs`, `lineage`, `entityBundle`, `export`, `download`; fail-closed với entity không xác định/ngoài scope cho vai trò scoped; `ALL` (`AUDITOR`/`CFO`/`CRM_ADMIN`/`TENANT_ADMIN`/`TENANT_OWNER`/platform) giữ hành vi; token export gắn actor (chỉ actor tạo token tải được, hoặc kiểm scope snapshot khi tải); trả 404/403 hoặc lọc 0 dòng đúng chuẩn API; test PostgreSQL/Redis thật cho `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `AUDITOR`/admin, cross-scope bị chặn/lọc, trong scope 200, token actor khác bị chặn.
- **`BUG-827` / `IR-02` (Medium, fix nếu khả thi trong cùng đợt):** `CrmContextSupport.roleUsers` không trả user giữ role `CFO`/`AR_ACCOUNTANT`/`CRM_ADMIN`/`BRANCH_MANAGER` (chỉ `TENANT_ADMIN` fallback) → user giữ role thực tế nhận 403 `WORKFLOW_TASK_NOT_ASSIGNEE`. Yêu cầu: bổ sung method additive tenant-scoped trên `IamDirectoryPort` (ví dụ `listUsersByRole(String roleCode)`) + impl `IamDirectoryPortImpl` query `user_roles`/`roles` active; `roleUsers` lấy user giữ role + manager của owner cho `SALES_MANAGER`/`BRANCH_MANAGER`; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có user giữ role; cập nhật `CrmTestDirectoryStub`; test PostgreSQL/Redis thật cho 8 workflow CRM với user giữ đúng role (CFO/AR_ACCOUNTANT/BRANCH_MANAGER/CRM_ADMIN/SALES_MANAGER) + owner không có manager. Nếu không khả thi trong scope, ghi blocker rõ để PM quyết định defer (owner/đích backlog).
- **Không sửa Low:** `IR-03` đã sửa docs (PM, guide 1.2); `IR-04` mobile `<h1>` truncate, `IR-05` AC-21 wording, `IR-06` host dist vs image dist — ghi backlog owner/đích, không sửa trong task này.

## 2. Kiểm chứng / đầu ra

- Test backend thật PostgreSQL 16 + Redis 7 (DB/Redis riêng, ví dụ `openerp_test_s14_817_crm` + Redis `/7`; override `-Dcrm.test.db`/`-Dcrm.test.redis.index`; không đụng DB/Redis của QA/người khác), không H2/mock DB; ghi rõ lệnh + kết quả thật.
- `CrmAuditApiIntegrationTest` + test mới: chứng minh `IR-01`; test workflow role users: chứng minh `IR-02` (nếu fix).
- `git diff --check` sạch; không sửa ngoài write scope; cập nhật `BUG-826`/`BUG-827` `Fixed — chờ QA retest` + §4B handoff; cập nhật `TASK-817` §4B + lịch sử; không commit/push.
- Báo cáo: file sửa, test đã chạy + kết quả, giới hạn/blocker, xác nhận `BUG-826`/`BUG-827` trạng thái.

## 4. Kiểm chứng (Dev)

- Môi trường: PostgreSQL 16 (`openerp-postgres-primary`) + Redis 7 (`openerp-redis`) thật, DB riêng `openerp_test_s14_817_crm`, Redis DB index `7` (override `-Dcrm.test.db` / `-Dcrm.test.redis.index`); không H2/mock DB; không reset/rebuild container/volume dùng chung.
- Lệnh build:
  - `mvn -B -f plugins/pom.xml -DskipTests install -q` → exit 0.
  - `mvn -B -f src/backend/pom.xml -DskipTests compile -q` → exit 0 (sau thay đổi `IamDirectoryPortImpl`).
- Lệnh test:
  - `mvn -B -f plugins/pom.xml -pl crm -Dtest='CrmWorkflowRoleUsersIntegrationTest' -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_817_crm -Dcrm.test.redis.index=7 test` → `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0` (BUILD SUCCESS; log `.tmp/dev-817-test-wf.log`).
  - `mvn -B -f plugins/pom.xml -pl crm -Dtest='CrmAuditApiIntegrationTest,CrmWorkflowRoleUsersIntegrationTest' -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_817_crm -Dcrm.test.redis.index=7 test` → `Tests run: 8, Failures: 0, Errors: 0, Skipped: 0` (log `.tmp/dev-817-test-final.log`).
- Kiểm tra khác: `git diff --check` → exit 0; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` → exit 0 (`101` markdown files, `2186` links, `955` items, `0` errors).

## 4B. Dev Handoff

| Hạng mục | Nội dung |
| :--- | :--- |
| Nhánh / baseline | `fix/sprint-14-ir-01-02` (base `origin/develop` `c2eb7f02`); thay đổi ở working tree, **chưa commit/push** |
| File đã sửa | `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmAuditQueryService.java`; `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmContextSupport.java`; `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/port/IamDirectoryPort.java`; `src/backend/src/main/java/com/vn9melody/openerp/core/security/IamDirectoryPortImpl.java`; `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmAuditApiIntegrationTest.java`; `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/support/CrmTestDirectoryStub.java`; file mới `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmWorkflowRoleUsersIntegrationTest.java`; docs `BUG-826`, `BUG-827`, `TASK-817` |
| Tóm tắt `BUG-826` / `IR-01` | `ScopeGate` trong `CrmAuditQueryService` áp data scope (`OWN`/`TEAM`/`BRANCH`/`ALL`) cho `approvalHistory`, `fieldDiffs`, `lineage`, `entityBundle`, `export`; resolve scope theo entity type thực tế (LEAD, ACCOUNT, CONTACT, ADDRESS, OPPORTUNITY, QUOTATION, QUOTATION_VERSION, SALES_ORDER, CONTRACT, RMA, TICKET, PAYMENT_RECEIPT, PAYMENT_MILESTONE, EMAIL_LOG, DOCUMENT, TASK, CSAT_RESPONSE, ACTIVITY, RECEIVABLE_LEDGER; entity lạ fail-closed cho scoped); `lineage`/`entityBundle` start ngoài scope/không xác định → 404 `CRM_ENTITY_NOT_FOUND`; list/export lọc dòng theo scope; token export key `crm:audit:export:<tenantId>:<actorId>:<token>` (TTL 900s, `text/csv`, `no-store`), sai actor/tenant → 404 `CRM_EXPORT_NOT_FOUND`; ALL giữ nguyên |
| Tóm tắt `BUG-827` / `IR-02` | `IamDirectoryPort.listUsersByRole(roleCode)` additive + impl `IamDirectoryPortImpl` query `user_roles`/`roles`/`users` active tenant-scoped; `CrmContextSupport.roleUsers` trả user giữ role nghiệp vụ (CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER/SALES_MANAGER) + manager trực tiếp của owner cho `SALES_MANAGER`/`BRANCH_MANAGER`; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có role holder; `CrmTestDirectoryStub` hỗ trợ role users; SoD/self-approval không đổi |
| Test đã chạy | `CrmAuditApiIntegrationTest` 5/5 Pass (gồm `auditScopeEnforcedForScopedRoles`, `auditExportScopeAndActorBoundToken`); `CrmWorkflowRoleUsersIntegrationTest` 3/3 Pass (8 workflow CRM với role holder thực tế, owner không manager, fallback tenant admin); backend compile PASS |
| Giới hạn / rủi ro | (1) `IamDirectoryPortImpl.listUsersByRole` mới kiểm chứng bằng compile + review SQL, chưa có test tích hợp Core chạy SQL thật trong write scope này; test CRM workflow dùng `CrmTestDirectoryStub` (test-scoped dependency `plugins/workflow`, backend main không nằm trên classpath test plugin-crm). (2) Điều kiện `r.tenant_id IS NULL OR r.tenant_id = ?1` giả định bảng `roles` có cột `tenant_id` (đã kiểm tra schema migration); QA cần test thực tế với role hệ thống + role tenant. (3) `lineage`/`entityBundle` ngoài scope trả 404 (không phân biệt 403) để tránh lộ tồn tại entity — đúng hướng fail-closed, cần QA xác nhận theo `DES-API-S14-001`. (4) Chưa sửa Low `IR-04`/`IR-05`/`IR-06` (backlog) |
| Việc tiếp theo cho QA | Retest trên PostgreSQL 16 + Redis 7 thật (DB/Redis riêng): (a) `SALES_MANAGER` TEAM, `BRANCH_MANAGER`/`AR_ACCOUNTANT` BRANCH, `SALES_REP` OWN (khi có `crm:audit:read`) chỉ thấy audit/lineage/bundle/export trong scope; ngoài scope 404 hoặc lọc 0 dòng; (b) `AUDITOR`/`CFO`/`CRM_ADMIN`/`TENANT_ADMIN`/`TENANT_OWNER` giữ hành vi ALL; (c) token export chỉ actor tạo tải được (actor khác → 404 `CRM_EXPORT_NOT_FOUND`); (d) user giữ role `CFO`/`AR_ACCOUNTANT`/`CRM_ADMIN`/`BRANCH_MANAGER`/`SALES_MANAGER` nhận và duyệt được task workflow tương ứng, owner không có manager vẫn gán role holder, tenant không có role holder fallback `TENANT_ADMIN`/`TENANT_OWNER`; (e) đối chiếu `TR-S14-001` 1.3+ và ảnh nghiệm thu |

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-23 | `sdlc-pm` | Tạo task sau `REV-S14-004` 1.0 FAIL; dispatch `sdlc-developer` fix `BUG-826` (High) + `BUG-827` (Medium); baseline `c2eb7f02`; không commit/push | **In Progress — dispatched `sdlc-developer` 2026-12-23** |
| 1.1 | 2026-12-23 | `sdlc-developer` | Fix `BUG-826`/`IR-01` (ScopeGate 6 phương thức audit + token export actor-bound) và `BUG-827`/`IR-02` (`listUsersByRole` additive + `roleUsers` lấy role holder/manager/fallback); thêm test PG 16/Redis 7 thật; cập nhật `BUG-826`/`BUG-827`; working tree nhánh `fix/sprint-14-ir-01-02`, chưa commit/push | **Fixed — chờ QA retest** |
