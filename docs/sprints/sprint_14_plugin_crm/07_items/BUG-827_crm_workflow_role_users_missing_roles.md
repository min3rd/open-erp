# [BUG-827] Gán người duyệt workflow theo role không tới user giữ role thực tế (CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER) (`IR-02`, Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-827` / Bug ánh xạ vai trò workflow–DOA / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **Medium** / **Fixed — chờ QA retest** (`sdlc-developer` đã sửa trên nhánh `fix/sprint-14-ir-01-02`, 2026-12-23; chờ `sdlc-qa` retest `TR-S14-001` 1.3+) |
| Reporter / owner-agent / reviewer | Independent reviewer (`REV-S14-004`) / `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` |
| Cập nhật / baseline / môi trường | 2026-12-23 / `origin/develop` `b9c00a03` / PostgreSQL 16 + Redis 7 thật; test DB/Redis riêng của Dev |
| Input / dependency / write scope | `REV-S14-004` 1.0 `IR-02`; `CONF-S14-001` 3.0 `AC-21`, `AC-28`; `DES-API-S14-001` 1.2 §1.5; `UG-S14-CRM-001` 1.1 §2/§3.4/§3.6; write scope (nếu fix): `plugins/sdk/.../IamDirectoryPort.java`, `src/backend/.../IamDirectoryPortImpl.java`, `plugins/crm/.../CrmContextSupport.java` (+ test stub), test workflow/CRM; không sửa migration/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

`CrmWorkflowSupport.APPROVER_ROLES` map `DISCOUNT_APPROVAL→SALES_MANAGER`, `CREDIT_OVERRIDE→CFO`, `RMA_APPROVAL→BRANCH_MANAGER`, `CONTRACT_APPROVAL→CFO`, `PAYMENT_REVERSAL→CFO`, `CUSTOMER_MERGE→CRM_ADMIN`, `CREDIT_LIMIT_CHANGE→CFO`, `OWNER_REASSIGN→SALES_MANAGER`. `CrmContextSupport.roleUsers` chỉ thêm manager trực tiếp của owner (với `SALES_MANAGER`/`BRANCH_MANAGER`) hoặc `tenantAdminUserIds()` (chỉ role hệ thống `TENANT_ADMIN`) cho `CFO`/`CRM_ADMIN`/`AR_ACCOUNTANT`; user giữ role nghiệp vụ `CFO`/`CRM_ADMIN`/`AR_ACCOUNTANT`/`BRANCH_MANAGER` không phải assignee/candidate nên nhận `403 WORKFLOW_TASK_NOT_ASSIGNEE` khi duyệt. QA chỉ duyệt bằng `salesmgr` và `admin2` (`TENANT_ADMIN`).

## 2. Tái hiện (theo `REV-S14-004` §4.2)

1. Tenant có user giữ role `CFO`/`AR_ACCOUNTANT`/`CRM_ADMIN`/`BRANCH_MANAGER` (không phải `TENANT_ADMIN`).
2. Tạo task duyệt `CREDIT_OVERRIDE`/`CONTRACT_APPROVAL`/`CUSTOMER_MERGE`/`RMA_APPROVAL` theo workflow CRM.
3. User giữ đúng role duyệt task → hiện `403 WORKFLOW_TASK_NOT_ASSIGNEE`; chỉ `TENANT_ADMIN` duyệt được.

## 3. Actual và expected

- **Actual:** role users của `CFO`/`CRM_ADMIN`/`AR_ACCOUNTANT`/`BRANCH_MANAGER` rỗng → fallback `TENANT_ADMIN`; `SALES_MANAGER`/`BRANCH_MANAGER` chỉ lấy manager trực tiếp của owner.
- **Expected:** `roleUsers` trả đúng user đang giữ role nghiệp vụ (tenant-scoped, active), hợp nhất manager của owner cho `SALES_MANAGER`/`BRANCH_MANAGER`; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có user giữ role; test PostgreSQL/Redis thật cho 8 workflow CRM với user giữ đúng role; hoặc nếu giữ thiết kế "chỉ tenant admin duyệt thay" phải ghi deviation có văn bản Owner/Architect trong DES/UG/TR.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `REV-S14-004` 1.0 (`IR-02`, Medium) trên `b9c00a03` | Role users CFO/AR/CRM_ADMIN/BRANCH_MANAGER không có user giữ role; QA chỉ duyệt bằng `salesmgr`/`admin2` | **Open** — chờ PM quyết định fix trong đợt hay defer Sprint 15 + Architect | `REV-S14-004` §4.2 `IR-02`; `CrmWorkflowSupport.java:43-51,94-97`; `CrmContextSupport.java:301-316`; `IamDirectoryPortImpl.java:73-85`; `WorkflowEngineService.java:156-167` |
| Fix Dev — `TASK-817` 1.1, baseline `c2eb7f02` + working tree nhánh `fix/sprint-14-ir-01-02`; PG 16 `openerp_test_s14_817_crm` + Redis `/7`; lệnh: `mvn -B -f plugins/pom.xml -pl crm -Dtest='CrmWorkflowRoleUsersIntegrationTest' -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_817_crm -Dcrm.test.redis.index=7 test` | Bổ sung additive `IamDirectoryPort.listUsersByRole(roleCode)` + impl Core `IamDirectoryPortImpl` (query `user_roles`/`roles`/`users` active, tenant-scoped, `r.tenant_id IS NULL OR r.tenant_id = tenantId`); `CrmContextSupport.roleUsers` trả user giữ role nghiệp vụ + manager trực tiếp của owner cho `SALES_MANAGER`/`BRANCH_MANAGER`; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi rỗng; `CrmTestDirectoryStub` cập nhật; không đổi SoD/self-approval | **Fixed — chờ QA retest** — `CrmWorkflowRoleUsersIntegrationTest`: 3/3 Pass (8 workflow CRM với role holder thực tế, owner không manager, fallback tenant admin); backend compile PASS | `IamDirectoryPort.java:21`; `IamDirectoryPortImpl.java:89`; `CrmContextSupport.java:304,327`; `CrmTestDirectoryStub.java:202`; `CrmWorkflowRoleUsersIntegrationTest.java`; log `.tmp/dev-817-test-wf.log` + `.tmp/dev-817-test-final.log`; báo cáo Dev `TASK-817` §4B — 2026-12-23 |

## 5. Liên kết

- Independent review: [`REV-S14-004`](../09_review/04_REV-S14-004_independent_review.md) 1.0 `IR-02`.
- QA retest: `TR-S14-001`; PM Gate DoD [`REV-S14-003`](../09_review/03_REV-S14-003_dod_gate.md).
- Dev handoff: [`TASK-817`](./TASK-817_crm_independent_review_fixes.md) §4B — nhánh `fix/sprint-14-ir-01-02` (working tree, chưa commit/push); lưu ý `IamDirectoryPortImpl.listUsersByRole` mới chỉ kiểm chứng compile + review SQL, test tích hợp Core/plugin dùng stub `CrmTestDirectoryStub` (xem giới hạn §4B).
