# [BUG-827] Gán người duyệt workflow theo role không tới user giữ role thực tế (CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER) (`IR-02`, Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-827` / Bug ánh xạ vai trò workflow–DOA / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **Medium** / **Open — chờ fix/backlog** (owner `sdlc-developer` + `sdlc-architect` chốt contract Core IAM; phát hiện bởi independent review `REV-S14-004` 1.0 — `IR-02`) |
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

## 5. Liên kết

- Independent review: [`REV-S14-004`](../09_review/04_REV-S14-004_independent_review.md) 1.0 `IR-02`.
- QA retest: `TR-S14-001`; PM Gate DoD [`REV-S14-003`](../09_review/03_REV-S14-003_dod_gate.md).
