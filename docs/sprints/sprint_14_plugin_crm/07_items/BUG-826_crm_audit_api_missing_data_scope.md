# [BUG-826] API Audit không áp Data Scope — vai trò scoped đọc/export được audit ngoài team/branch (`IR-01`, High)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-826` / Bug bảo mật–data scope (Audit API) / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **High** / **Verified** — QA retest vòng 3 trên baseline `origin/develop` `73cf7c4f` (PR #185) đạt toàn bộ kịch bản (`TR-S14-001` 1.3, 2026-12-23) |
| Reporter / owner-agent / reviewer | Independent reviewer (`REV-S14-004`) / `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` |
| Cập nhật / baseline / môi trường | 2026-12-23 / `origin/develop` `73cf7c4f0e7366d596a5e3383f64d5c10c59239c` (PR #185 merged) / PostgreSQL 16 + Redis 7 thật trên stack QA local; image `2cd240a16994`/`89e4e732e2b6`; test DB/Redis QA4 riêng (`openerp_test_s14_qa4_crm` + Redis `/3`) |
| Input / dependency / write scope | `REV-S14-004` 1.0 `IR-01`; `CONF-S14-001` 3.0 `AC-01` ("0 rò rỉ dữ liệu chéo tenant/scope"), `AC-16`, `AC-21`; `DES-API-S14-001` 1.2 §1.5; `ADR-S14-001` §4; write scope: `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmAuditQueryService.java` (+ helper/resource nếu cần), `plugins/crm/src/test/java/.../CrmAuditApiIntegrationTest.java` (hoặc test mới), `BUG-826`; không sửa ngoài scope, không sửa migration/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

`CrmAuditQueryService` inject `CrmDataScopeService` tại `CrmAuditQueryService.java:84` nhưng **không dùng**. Cả 6 phương thức audit (`approvalHistory` dòng 143, `fieldDiffs` dòng 185, `lineage` dòng 224, `entityBundle` dòng 232, `export` dòng 253, `download` dòng 321) chỉ lọc theo `tenantId` (và filter tùy chọn), không áp data scope. `CrmAuditResource` chỉ có `@RequirePermission("crm:audit:read")`; `CrmRolePermissionMatrix` cấp `crm:audit:read` cho `SALES_MANAGER` (TEAM), `BRANCH_MANAGER` (BRANCH), `AR_ACCOUNTANT` (BRANCH). Hệ quả: các vai trò scope hẹp đọc/export được approval history, field diffs, lineage, entity bundle và CSV audit của thực thể ngoài team/branch trong cùng tenant; token export lưu Redis theo `tenantId:token` không gắn `actorId` nên người khác trong tenant có token cũng tải được.

## 2. Tái hiện (theo `REV-S14-004` §4.2)

1. Tạo/seed thực thể (Lead/Account/Quotation/Order/Ticket…) thuộc team/branch khác với user `SALES_MANAGER` (TEAM) hoặc `BRANCH_MANAGER`/`AR_ACCOUNTANT` (BRANCH).
2. Gọi `GET /api/v1/crm/audit/approvals`, `/field-diffs`, `/lineage`, `/entities/{type}/{id}`, `POST /audit/export` bằng user scope hẹp → hiện trả dữ liệu ngoài scope.
3. Tải `/audit/export/{token}` bằng user khác trong tenant (có `crm:audit:read`) → hiện tải được.

## 3. Actual và expected

- **Actual:** audit API không lọc data scope; token export không gắn actor; QA chỉ test audit bằng admin/auditor (scope ALL).
- **Expected:** mọi truy vấn/export/download audit áp data scope của caller (fail-closed với entity không xác định/ngoài scope); `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` chỉ thấy dữ liệu trong scope; ngoài scope trả 404/403 hoặc lọc 0 dòng theo chuẩn; token export chỉ actor tạo token tải được (hoặc kiểm scope snapshot khi tải); `AUDITOR`/`CFO`/`CRM_ADMIN`/`TENANT_ADMIN`/`TENANT_OWNER` (ALL) giữ hành vi hiện tại; test PostgreSQL/Redis thật cho các vai trò trên.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `REV-S14-004` 1.0 (`IR-01`, High) trên `b9c00a03` | Audit API không áp data scope; 6 endpoint chỉ `crm:audit:read`; token export không gắn actor | **Open** — chờ `sdlc-developer` fix + `sdlc-qa` retest `TR-S14-001` 1.3+ | `REV-S14-004` §4.2 `IR-01`; `CrmAuditQueryService.java:84,143,185,224,232,253,321`; `CrmAuditResource.java:43,69,95,106,116,124`; `CrmRolePermissionMatrix.java:192,194-200,225` |
| Fix Dev — `TASK-817` 1.1, baseline `c2eb7f02` + working tree nhánh `fix/sprint-14-ir-01-02`; PG 16 `openerp_test_s14_817_crm` + Redis `/7`; lệnh: `mvn -B -f plugins/pom.xml -pl crm -Dtest='CrmAuditApiIntegrationTest,CrmWorkflowRoleUsersIntegrationTest' -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_817_crm -Dcrm.test.redis.index=7 test` | 6 phương thức audit áp `ScopeGate` (OWN/TEAM/BRANCH/ALL theo `CrmDataScopeService`); fail-closed entity không xác định/ngoài scope; `lineage`/`entityBundle` ngoài scope → 404 `CRM_ENTITY_NOT_FOUND`; list/export lọc theo scope; token export key `crm:audit:export:<tenantId>:<actorId>:<token>` (TTL 900s, `text/csv`, `no-store`), actor khác → 404 `CRM_EXPORT_NOT_FOUND`; ALL giữ hành vi | **Fixed — chờ QA retest** — `CrmAuditApiIntegrationTest`: 5/5 Pass (gồm `auditScopeEnforcedForScopedRoles`, `auditExportScopeAndActorBoundToken`); `CrmWorkflowRoleUsersIntegrationTest`: 3/3 Pass; backend compile PASS | `CrmAuditQueryService.java:97,198,239,277-303,322,370,386,398,406,420,700`; `CrmAuditApiIntegrationTest.java`; log `.tmp/dev-817-test-final.log`; báo cáo Dev `TASK-817` §4B — 2026-12-23 |
| QA retest vòng 3 — `TR-S14-001` 1.3, baseline `73cf7c4f` (PR #185), image backend `2cd240a16994`/web `89e4e732e2b6`, token served `c7c511cb9cb9192e`; PG 16 `openerp_test_s14_qa4_crm` + Redis `/3` (`-Duser.timezone=UTC`); API `api-r3.mjs`; browser `browser-r3.mjs`; static `static-check-v3.mjs` | Kỳ vọng: 6 endpoint audit áp data scope theo caller; `SALES_MANAGER` (TEAM), `BRANCH_MANAGER`/`AR_ACCOUNTANT` (BRANCH) chỉ thấy audit/lineage/bundle/export trong scope; ngoài scope `lineage`/`entityBundle` 404 `CRM_ENTITY_NOT_FOUND`, list/export 0 dòng; `AUDITOR`/`CFO`/`CRM_ADMIN`/`TENANT_ADMIN` ×2 (ALL) giữ hành vi cũ; token export chỉ issuer tải được (actor khác 404 `CRM_EXPORT_NOT_FOUND`); TTL/no-store giữ nguyên. Thực tế: 3 role scoped × 11 check Pass (approvals 200 total 73 có HĐ HN/không HCM; diffs 200 total 545; filter ngoài scope total 0; lineage/bundle ngoài scope 404 `CRM_ENTITY_NOT_FOUND`; unknown 404 fail-closed; export toàn bộ 200 rowCount 626 lọc scope; export entity ngoài scope 200 header-only 0 dòng); 5 role ALL × 7 check Pass (approvals 83, diffs 673, lineage/bundle ngoài scope 200, export 825 có HCM+HN) + `TENANT_OWNER` bổ sung 9/9 (approvals/field-diffs/lineage/bundle/export+download 200 trên tenant `qa-s14-fb`, cross-tenant 0 dữ liệu); `SALES_REP` 403 ×6; token issuer 200 CSV 326 byte có `ACC-S14-003`, 4 actor khác 404 `CRM_EXPORT_NOT_FOUND`, no-auth 401; `Cache-Control: no-store`, `Content-Type: text/csv`; Redis key actor-scoped TTL 900s, key cũ `tenant:token` không tồn tại; UI `BRANCH_MANAGER` audit diff 6 dòng/lineage 2 node/export CSV + `AUDITOR` HCM diff/export Pass, 0 `console.error`; `CrmAuditApiIntegrationTest` 5/5 Pass (xem `TR-S14-001` 1.3 §6.1) | **Verified** | `TR-S14-001` 1.3 §4.15 R-01, §6.1–6.2; `.tmp/qa-s14-r3/results-api.json` (140/143 — 3 Fail thuộc Finding A của `BUG-827`, không thuộc audit), `results-browser-r3.json`; ảnh `evidence/qa-2026-12-23-r3/r3-01`–`r3-05` — 2026-12-23 |

## 5. Liên kết

- Independent review: [`REV-S14-004`](../09_review/04_REV-S14-004_independent_review.md) 1.0 `IR-01`.
- QA retest: `TR-S14-001` (cập nhật cùng file, tăng version); PM Gate DoD [`REV-S14-003`](../09_review/03_REV-S14-003_dod_gate.md).
- Liên quan: `BUG-821` (SoD user/employee id — Verified), `BUG-810` (data scope OWN — Verified).
- Dev handoff: [`TASK-817`](./TASK-817_crm_independent_review_fixes.md) §4B — nhánh `fix/sprint-14-ir-01-02` (working tree, chưa commit/push); QA retest cần chạy lại các kịch bản cross-scope TEAM/BRANCH/OWN, ALL giữ nguyên, export/download token actor-bound trên PostgreSQL 16 + Redis 7 thật.
