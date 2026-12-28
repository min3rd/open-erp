# REV-S14-005 — Biên Bản Independent Review Re-review Sprint 14 — Module `crm` (Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `REV-S14-005` / **Independent Review Re-review** (rà soát lại `IR-01`–`IR-06` của `REV-S14-004`; không phải PM Gate DoD, không phải QA sign-off, không phải Owner acceptance) / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **FAIL independent review re-review** — 0 Critical, **1 High mới (`IR-07`)**, **1 Medium mới (`IR-08`)**; `IR-01` (High) đã xử lý và được xác nhận; `IR-02` (Medium) đã xử lý phần ánh xạ vai trò và được xác nhận (nhưng cùng đường duyệt phát sinh `IR-07`/`IR-08`); `IR-03` (Low) đã sửa; `IR-04`–`IR-06` (Low) còn backlog/ghi nhận; `1.0` / `2026-12-28` |
| Owner / reviewer | Reviewer độc lập: **agent `general-purpose` mới**, khởi tạo riêng cho re-review này, **không tham gia** bất kỳ vai trò nào của Sprint 14 (không phải BA/Architect/Developer/QA/PM), **không phải Chủ dự án/khách hàng**; không ký thay Owner/PM Gate / Chủ dự án — Owner acceptance và trạng thái item do PM/Chủ dự án quản lý |
| Đầu vào chính | [`REV-S14-004`](./04_REV-S14-004_independent_review.md) 1.0 · [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.6** · [`BUG-826`](../07_items/BUG-826_crm_audit_api_missing_data_scope.md) · [`BUG-827`](../07_items/BUG-827_crm_workflow_role_users_missing_roles.md) · [`BUG-828`](../07_items/BUG-828_crm_workflow_credit_merge_no_approval_path.md) · [`BUG-829`](../07_items/BUG-829_crm_contract_rma_ui_approval_missing_task_id.md) · [`BUG-830`](../07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) · [`BUG-831`](../07_items/BUG-831_topbar_role_badge_raw_code.md) · [`BUG-832`](../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) · [`BUG-815`](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) · [`TASK-817`](../07_items/TASK-817_crm_independent_review_fixes.md) · [`TASK-818`](../07_items/TASK-818_crm_qa_retest_round3_fixes.md) · [`TASK-819`](../07_items/TASK-819_crm_qa_retest_round4_fixes.md) · [`TASK-804..816`](../07_items/FEAT-88_crm_module_11_inprocess.md) · [`FEAT-88`](../07_items/FEAT-88_crm_module_11_inprocess.md) · [`REV-S14-003`](./03_REV-S14-003_dod_gate.md) 1.7 · [`READ-S14-001`](../00_READING_GUIDE.md) 4.4 · [`TP-S14-001`](../08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.1 · mã nguồn, test, UI, tài liệu và evidence `08_testing/evidence/qa-2026-12-23-r2/`, `qa-2026-12-23-r3/`, `qa-2026-12-23-r4/`, `qa-2026-12-23-r5/` |
| Baseline | Nhánh `docs/sprint-14-tr-1-6-closure`; `HEAD` = **`78c9d45091c7de405be5b940bc6e443822a7f2f5`** (`docs(sprint-14): record TR-S14-001 1.6 QA sign-off and closure gate blocked (BUG-832)`; PR #192 theo yêu cầu; nền `origin/develop` **`71fb4c78f044f1f89e839efc418d7575c3642bc1`**, merge PR #190 — parent của `78c9d450` là `82a09249d52ca042b8c17effeffb9ec0be2c9a4d`, tree `82a09249` = tree `71fb4c78` = `fcd2ad9b186ea23a3bc6a0956992d62d65f48273`); working tree sạch khi bắt đầu review; trong phiên review có thay đổi chưa commit của phiên khác ở 3 guide CRM và `docs/sprints/sprint_15_plugin_purchasing/00_READING_GUIDE.md` (không do reviewer tạo; ngoài phạm vi baseline) |
| Đầu ra / liên kết | Chỉ file này được tạo (không sửa file nào khác); kết luận **FAIL independent review re-review**; không thay thế Owner acceptance/PM Gate; không ghi Sprint Closed/`FEAT-88` Done; không commit/push |

---

## 1. Tuyên Bố Độc Lập & Phạm Vi Re-review

1. **Tính độc lập:** reviewer là một agent `general-purpose` mới, không tham gia bất kỳ bước nào của Sprint 14 (không phải tác giả RAW/ANL/CONF/SOL/ADR/DES/TRACE, không viết code/migration/UI/test, không chạy QA, không làm PM Gate, không phải Owner/khách hàng). Reviewer không ký thay Owner acceptance, không ký thay PM Gate DoD.
2. **Nguyên tắc:** không mặc định tin kết luận của PM hay QA; mọi nhận định trong biên bản này được đối chiếu lại với file nguồn, dòng mã, số liệu đếm được, bảng md5/evidence thực tế, lịch sử git và các item liên quan.
3. **Phạm vi re-review:**
   - (A) Đối chiếu lại từng mục `IR-01`–`IR-06` của `REV-S14-004` 1.0 trên sản phẩm hiện hành `TR-S14-001` 1.6, code, test, evidence r3/r4/r5 và item liên quan (`BUG-826..832`, `TASK-817..819`, `FEAT-88`).
   - (B) Kiểm tra tính nhất quán của `TR-S14-001` 1.6 (một TR canonical, AC 34/34, lịch sử, 0 Critical/High mở, Medium Open-Deferred có owner/đích/workaround) và evidence r5 (37 ảnh: md5, tham chiếu, cross-dir overlap).
   - (C) Rà soát nhanh rủi ro/regression còn lại trong phạm vi Sprint 14 (đặc biệt đường phê duyệt workflow mà `TASK-818`/`TASK-819` vừa mở rộng quyền), deviation/Not Run, trạng thái tài liệu so với TR 1.6.
   - (D) Kết luận rõ ràng **PASS/FAIL** theo điều kiện: chỉ PASS khi không còn finding `Critical`/`High` mở và `IR-01`/`IR-02` được xác nhận đã xử lý bằng code/test/evidence thực tế.
4. **Phạm vi ghi:** chỉ ghi đúng **1 file** `docs/sprints/sprint_14_plugin_crm/09_review/05_REV-S14-005_independent_review_rereview.md`. Không sửa code/test/migration/docs/guide/item/REV-004/TR; không tạo file khác; không commit/push; không reset DB/Redis/container/volume.
5. **Quan hệ với các gate khác:** biên bản này **không thay thế Owner acceptance** và **không thay thế PM Gate DoD**; không đổi trạng thái `FEAT-88`/`TASK-*`/`BUG-*`/`TR-S14-001`. Owner acceptance và trạng thái đóng Sprint là quyết định của Chủ dự án/PM, ngoài phạm vi ký của reviewer.

---

## 2. Phương Pháp & Giới Hạn Đã Thực Hiện

### 2.1. Kiểm chứng thực tế đã chạy (read-only)

| # | Lệnh / cách kiểm | Kết quả thực tế |
| :---: | :--- | :--- |
| 1 | `git status --short`; `git branch --show-current`; `git rev-parse HEAD 78c9d450 71fb4c78 82a09249`; `git rev-parse 71fb4c78^{tree} 82a09249^{tree}`; `git rev-list --parents -n 1 ...`; `git show --stat 78c9d450` | Nhánh `docs/sprint-14-tr-1-6-closure`; `HEAD` = `78c9d45091c7de405be5b940bc6e443822a7f2f5`; parent `82a09249d52ca042b8c17effeffb9ec0be2c9a4d`; tree `71fb4c78` = tree `82a09249` = `fcd2ad9b186ea23a3bc6a0956992d62d65f48273`; working tree sạch khi bắt đầu; commit `78c9d450` chứa TR 1.6, evidence r5 37 ảnh, `BUG-832`, cập nhật item/reading guide/TP/REV-003 1.7 |
| 2 | `git diff --stat a275a6cd..71fb4c78 -- '*.java' '*.sql' '*.xml' '*.properties'` | Rỗng — Java/SQL/cấu hình backend không đổi giữa r4 (`a275a6cd`) và r5 (`71fb4c78`); khớp tuyên bố TR 1.5/1.6 "backend suite r5 không chạy lại, giữ lịch sử r4 89/89" |
| 3 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` (trước khi tạo file này) | **EXIT 0** — `markdownFiles: 108`, `checkedLinks: 2352`, `checkedItems: 962`, `checkedDocumentIds: 50`, `errors: []` |
| 4 | Đếm + `md5sum` toàn bộ `evidence/qa-2026-12-23-r5/*.png`; so bảng md5 §7 TR 1.6; so refs trong TR; so md5 với **5131 ảnh PNG khác** trong `docs/` (tổng 5168 ảnh) | **37 ảnh**, **37/37 md5 duy nhất**, **37/37 md5 bảng §7 khớp file thật (0 mismatch, 0 thiếu)**, **37/37 ảnh được tham chiếu trong TR (0 thiếu/0 thừa)**, **cross-dir md5 overlap = 0**, 0 ảnh trùng trong r5 |
| 5 | Đối chiếu md5 bảng lịch sử r2/r3/r4 với file thật | r2: **83 bảng / 83 khớp**; r3: **20/20 khớp**; r4: **30/30 khớp**; đếm thư mục evidence: r2 83, r3 20, r4 30, r5 37 (khớp TR) |
| 6 | Đếm bảng AC, trạng thái AC, lịch sử version trong `TR-S14-001` 1.6; kiểm `08_testing/` | **34 dòng AC**, tất cả kết quả `Pass` (25 Pass thuần + 9 Pass có ghi chú); lịch sử đủ 1.0→1.6; `08_testing/` chỉ có `01_TP-S14-001`, **1 file TR duy nhất** `01_TR-S14-001` + `evidence/` |
| 7 | Đọc mã nguồn (read-only): `CrmAuditQueryService.java`, `CrmAuditResource.java`, `CrmDataScopeService.java`, `CrmAuditApiIntegrationTest.java`, `CrmContextSupport.java`, `CrmWorkflowSupport.java`, `CrmRolePermissionMatrix.java`, `CrmRolePermissionSeeder.java`, `IamDirectoryPort.java`, `IamDirectoryPortImpl.java`, `CrmQaRetestRound3IntegrationTest.java`, `CrmWorkflowRoleUsersIntegrationTest.java`, `WorkflowResource.java`, `WorkflowEngineService.java`, `WorkflowTask.java`, `WorkflowQueries.java`, `WorkflowCommandPortImpl.java`, `ModulePermissionSeeder.java`, `CrmAccountService.java`, `CrmSlaService.java`, `workflow-screen.component.{ts,html}`, `workflow.service.ts`, `role-label.pipe.ts`, `topbar.component.{ts,html}`, `mobile-nav-drawer.component.{ts,html}`, `page-header.component.html`, i18n `web`/`mobile` `vi`/`en` | Phục vụ §3–§6; các đường dẫn/dòng nêu cụ thể tại từng mục |
| 8 | Đọc tài liệu/item: `REV-S14-004` 1.0; `TR-S14-001` **1.6** (toàn bộ §0–§10); `BUG-826..832`, `BUG-815`; `TASK-817/818/819`; `TASK-804..816` header; `FEAT-88`; `REV-S14-003` 1.7; `TP-S14-001` 1.1; `READ-S14-001` 4.4; 3 bộ guide CRM (đọc bản tại HEAD baseline và nhận diện thay đổi working tree hiện hành); `DES-API-S14-001` §1.5/§5.15; `CONF-S14-001` AC-21; `DES-API-S08-001` contract task action | Phục vụ đối chiếu `IR-01`–`IR-06`, `IR-07`/`IR-08` và trạng thái tài liệu |
| 9 | Xem trực tiếp ảnh evidence: `r5-01`, `r5-06`, `r5-09`, `r5-10`, `r5-20`, `r5-34` (và trước đó `r3-01`) | Xác nhận UI evidence: CFO/CRM_ADMIN chỉ có tab inbox, badge role localized, admin 5 tab; `r5-34` vẫn thấy `<h1>` "KHÁCH H..." bị cắt trên mobile; ảnh r5-01/r5-06/r5-09 hiển thị nút scope "Của tôi" và "Tất cả" |
| 10 | Soát `git status` / timestamp cuối phiên | Ghi nhận thay đổi chưa commit của phiên khác trong lúc review: 3 guide CRM (`docs/06_user_guides/sprint_14_crm_user_guide.md`, `docs/07_deployment_guides/crm_deployment_guide.md`, `docs/08_developer_guides/crm_developer_guide.md`) và `docs/sprints/sprint_15_plugin_purchasing/00_READING_GUIDE.md`; reviewer không tạo/sửa các file này và không dùng chúng làm nguồn xác nhận thay đổi baseline |

### 2.2. Những việc KHÔNG chạy trong re-review này

- Không chạy lại backend test (`mvn test` / JUnit / RestAssured), không dựng DB/Redis test mới.
- Không chạy lại Playwright/browser flow, không chụp ảnh/evidence mới, không rebuild/redeploy container.
- Không đăng nhập API bằng credential, không gọi endpoint mutation, không truy vấn trực tiếp PostgreSQL/Redis/container dùng chung.
- Không đọc/in credential/token/mật khẩu từ `.env`; không in secret.
- Vì vậy các kết luận runtime (143/89/123/117 check, 84/84, 169/169, 9076 ID...) được đối chiếu gián tiếp qua code + log/artifact được TR mô tả + md5 evidence, không phải re-run. Riêng `IR-07`/`IR-08` là phát hiện **từ đọc mã nguồn và evidence UI** (chưa có bản chạy tái hiện trực tiếp trong re-review này); logic được phân tích tại §4 ở mức đường đi mã nguồn cụ thể, cần Dev/QA tái hiện trên PostgreSQL/Redis thật trước khi fix.

### 2.3. Ghi chú baseline & môi trường

- Baseline review cố định theo yêu cầu: commit **`78c9d450`** (nhánh `docs/sprint-14-tr-1-6-closure`), nền `origin/develop` `71fb4c78`. Trong thời gian làm việc, ref `origin/develop` cục bộ đã tiến thêm commit `d9b1a003` (tài liệu Sprint 15) — không thuộc baseline Sprint 14 đang rà soát; `71fb4c78` vẫn là ancestor của `origin/develop`.
- Working tree lúc bắt đầu review sạch; về cuối phiên có thay đổi chưa commit của phiên khác ở 3 guide CRM + Sprint 15 reading guide (xem §2.1 #10). Biên bản này đánh giá sản phẩm Sprint 14 trên baseline `78c9d450` + code/test/evidence; phần thay đổi working tree hiện hành của phiên khác không thuộc phạm vi ký của reviewer và không được ghi đè.

---

## 3. Đối Chiếu `IR-01`–`IR-06` (Kết Luận Từng Mục)

### 3.1. Bảng tổng hợp

| Mã | Mức (REV-004) | Nội dung | Kết luận re-review trên baseline `78c9d450` | Bằng chứng chính đã kiểm chứng |
| :--- | :---: | :--- | :---: | :--- |
| **IR-01** | High | Audit API không áp data scope (`CrmAuditQueryService` 6 phương thức) + token export không actor-bound | **ĐÃ XỬ LÝ — XÁC NHẬN** (đóng) | `CrmAuditQueryService.java:198,211,239,255,277-281,291-294,322,329,340,352-353,370-371,386,398-400,420-694`; `CrmAuditResource.java:116-119,124-128`; `CrmAuditApiIntegrationTest.java:404-663,665-790` (5 test); TR 1.3 §4.15 R-01, TR 1.4 §4.16 R-06, TR 1.5/1.6 API r5 regression; `BUG-826` Verified |
| **IR-02** | Medium | Workflow role users không tới user giữ role thực tế (`CFO`/`AR_ACCOUNTANT`/`CRM_ADMIN`/`BRANCH_MANAGER`) | **ĐÃ XỬ LÝ PHẦN ÁNH XẠ VAI TRÒ — XÁC NHẬN**; **phát sinh `IR-07` (High) + `IR-08` (Medium) trên cùng đường thực thi task workflow** | `IamDirectoryPort.java:21`; `IamDirectoryPortImpl.java:89-106`; `CrmContextSupport.java:304-335`; `CrmWorkflowSupport.java:43-51,94-97`; `CrmRolePermissionMatrix.java:31,46-47,366-388`; `CrmRolePermissionSeeder.java:138-168,172-184`; `CrmQaRetestRound3IntegrationTest.java:56-468`; TR 1.4 §4.16 R-04/R-05, TR 1.5 r5 R-09; `BUG-827`/`BUG-828`/`BUG-829` Verified |
| **IR-03** | Low | Guide còn tên event `doctpl.output.rendered` + câu lặp lỗi | **ĐÃ SỬA — XÁC NHẬN** (đóng) | Tại HEAD `78c9d450`: `docs/07_deployment_guides/crm_deployment_guide.md:162`, `docs/08_developer_guides/crm_developer_guide.md:72,145,154` chỉ còn `doctpl.output.issued`; grep `doctpl.output.rendered` = 0; câu `policy.sset` = 0 |
| **IR-04** | Low | `<h1>` mobile `390×844` bị cắt (`truncate`) | **CÒN MỞ (Low)** — chưa sửa, mới ở dạng backlog, chưa có item riêng | `src/frontend/shared/components/page-header/page-header.component.html:10` vẫn `truncate`; ảnh r5 `r5-34-mobile-leads-status-new-size20.png` vẫn hiển thị "KHÁCH H..." ở `390×844`; TR 1.6 không ghi nhận mục này |
| **IR-05** | Low | Account merge chỉ vào SoD/workflow khi có công nợ mở; AC-21 diễn đạt rộng hơn DES-API | **CÒN MỞ (Low, quan sát)** — chưa cập nhật văn bản AC/design | `CrmAccountService.java:705-729`; `DES-API-S14-001` dòng 288 ("không tự gộp nếu có công nợ mở khi chưa duyệt"); `CONF-S14-001` AC-21 dòng 124 chưa có điều kiện công nợ mở; chưa có quyết định văn bản cập nhật |
| **IR-06** | Low (deviation) | `index.html`/`styles.css` host dist khác image/served dist (served == image 100%) | **CÒN MỞ (Low, deviation đã ghi)** — chưa đổi build script; đã ghi giải trình | TR 1.6 §1/§6.3/§8: host token `87d8c2df8df42cf7`, served `c7c511cb9cb9192e`, hostOnlySelectors=80/imageOnlySelectors=0, served==image 100%; không có bằng chứng khắc phục khác trong baseline |

### 3.2. Chi tiết `IR-01` — Audit data scope & token export actor-bound

- **Code xác nhận:** `CrmAuditQueryService` đã dùng `CrmDataScopeService` qua lớp trong `ScopeGate` (`CrmAuditQueryService.java:420-694`). Cả 6 đường đều đi qua gate:
  - `approvalHistory` (`:186-228`, gate `:198`, lọc `gate.visible` `:211`); `fieldDiffs` (`:230-269`, gate `:239`, lọc `:255`);
  - `lineage` (`:271-283`, kiểm entity bắt đầu `:277-281` rồi `buildLineage` chỉ duyệt cạnh có cả hai đầu `gate.visible` `:720-725`);
  - `entityBundle` (`:285-308`, kiểm entity `:291-294`, history/diff/lineage/ledger của chính entity trong scope);
  - `export` (`:310-381`, gate `:322`, lọc từng row approval/diff/lineage theo scope `:329,340,352-353`; row limit sau lọc `:359-366`);
  - `download` (`:383-395`) đọc Redis theo key `crm:audit:export:<tenantId>:<actorId>:<token>` (`exportKey` `:398-400`), actor lấy từ `ctx.actorId()` ở resource (`CrmAuditResource.java:116-119,124-128`); không còn đọc key cũ `tenant:token`.
- **Độ bao phủ entity:** `ScopeGate.resolveInScope` xử lý 19 loại entity (`LEAD`, `ACCOUNT`, `CONTACT`, `ADDRESS`, `OPPORTUNITY`, `QUOTATION`, `QUOTATION_VERSION`, `SALES_ORDER`, `CONTRACT`, `RMA`, `TICKET`, `PAYMENT_RECEIPT`, `PAYMENT_MILESTONE`, `EMAIL_LOG`, `DOCUMENT`, `TASK`, `CSAT_RESPONSE`, `ACTIVITY`, `RECEIVABLE_LEDGER`); quét literal `recordDiff`/`recordApproval`/lineage trong CRM chỉ dùng các loại này; entity lạ fail-closed với role scoped (`default -> false`).
- **Test thật & nguồn QA:**
  - `CrmAuditApiIntegrationTest` trên PostgreSQL 16 + Redis thật (`plugins/crm/src/test/resources/application.properties`, `CrmTestEnv` dùng Flyway DB riêng `openerp_test_s14_*` + Redis index riêng; không H2/mock): `auditScopeEnforcedForScopedRoles` (`:404-663`) kiểm `SALES_MANAGER` TEAM, `BRANCH_MANAGER`/`AR_ACCOUNTANT` BRANCH, `SALES_REP` OWN (có grant audit trong test), `AUDITOR`/`CFO`/admin ALL, unknown entity 404; `auditExportScopeAndActorBoundToken` (`:665-790`) kiểm export lọc scope, token issuer-only, actor khác `404 CRM_EXPORT_NOT_FOUND`, cross-tenant 404.
  - TR 1.3 §4.15 R-01 (dòng 754–797) ghi 3 role scoped × 11 check + 5 role ALL × 7 check + `SALES_REP` 403 ×6 + token issuer-only/Redis TTL 900s + UI branchmgr/auditor; `BUG-826` Verified đúng nguồn TR 1.3. TR 1.4 §4.16 R-06 (dòng 1066) và TR 1.5/1.6 API r5 (`regression.bug826.*`, `regression.audit-all-old`, dòng 1386) xác nhận không hồi quy.
  - Ảnh evidence r3 `r3-01`–`r3-05` tồn tại, md5 khớp bảng TR (20/20 ảnh r3 khớp).
- **Kết luận:** `IR-01` đã xử lý đúng bản chất (cả 6 phương thức + token actor-bound), có test PostgreSQL/Redis thật và evidence QA; `BUG-826` Verified phù hợp nguồn.
- **Ghi chú tồn lưu (không mở lại IR-01):** `CrmDataScopeService.currentScope()` (`CrmDataScopeService.java:40-43`) trả `ALL` cho `AR_ACCOUNTANT` khi `effectiveBranchIds()` rỗng; test `CrmAuditApiIntegrationTest:595-603` (`arAllUser`) và TR chấp nhận là "existing design". Đây là bề mặt fail-open cần Architect xác nhận bằng văn bản (đưa vào §6), không phải lỗi do fix IR-01 gây ra.

### 3.3. Chi tiết `IR-02` — Workflow role users & các workflow phê duyệt

- **Code xác nhận phần gán vai trò:**
  - `IamDirectoryPort.listUsersByRole(roleCode)` thêm additive (`IamDirectoryPort.java:21`); `IamDirectoryPortImpl.java:89-106` query `user_roles`/`roles`/`users` active, tenant-scoped (`ur.tenant_id = ?1`, `r.code = ?2`, `u.status='ACTIVE'`, `r.tenant_id IS NULL OR r.tenant_id = ?1`).
  - `CrmContextSupport.roleUsers` (`:304-335`) lấy user giữ role thực tế + manager trực tiếp của owner cho `SALES_MANAGER`/`BRANCH_MANAGER`; fallback `TENANT_ADMIN` + `TENANT_OWNER` chỉ khi rỗng (`:321-322`); `CrmWorkflowSupport.open` truyền `roleUsers(role, ownerEmployeeId)` (`CrmWorkflowSupport.java:43-51,94-97`).
  - `CrmRolePermissionMatrix.java:31,46-47,366-388` và `CrmRolePermissionSeeder.java:138-168,172-184` cấp `workflow:task:action` idempotent cho 5 role nghiệp vụ + tenant owner/admin, không cấp cho 4 role non-approver, xóa cache `sec:ctx:*` khi grant thay đổi.
  - `CrmWorkflowSupport.pendingTaskId` (`:186-212`) trả task id đang mở; DTO contract/RMA/order expose `approval_task_id`.
- **Test & nguồn QA:**
  - `CrmWorkflowRoleUsersIntegrationTest` 3 test (gán role holder cho 8 workflow + owner không manager; fallback `TENANT_ADMIN`/`TENANT_OWNER`; approve qua các endpoint CRM) trên PostgreSQL/Redis thật.
  - `CrmQaRetestRound3IntegrationTest` 6 test (`:56-468`) kiểm grant/backfill/idempotent/cache, `CFO` duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE` qua workflow API, `CRM_ADMIN` duyệt `CUSTOMER_MERGE`, contract/RMA detail + approval-action.
  - TR 1.4 §4.16 R-04/R-05 ghi API + UI desktop/mobile duyệt `CREDIT_OVERRIDE`, `CREDIT_LIMIT_CHANGE`, `CUSTOMER_MERGE`, `CONTRACT_APPROVAL`, `RMA_APPROVAL`, `PAYMENT_REVERSAL`, `DISCOUNT_APPROVAL`; backend CRM 89/89 (gồm 2 class trên); TR 1.5/1.6 r5 API 123/123 + browser R-09 regression giữ Verified. `BUG-827`/`BUG-828`/`BUG-829` Verified đúng nguồn.
- **Kết luận:** phần ánh xạ vai trò và đường duyệt role holder đã được fix và xác nhận bằng code/test/API/UI/evidence thật.
- **Lưu ý bắt buộc:** chính vì `TASK-818` cấp `workflow:task:action` cho 5 role CRM và UI/API dùng `POST /api/v1/workflow/tasks/{id}/actions`, re-review phát hiện thêm lỗ hổng phân quyền ở endpoint này — xem `IR-07` (High) và `IR-08` (Medium) tại §4. Hai finding nằm trực tiếp trên đường thực thi vừa được mở rộng, không phải vấn đề tài liệu.

### 3.4. Chi tiết `IR-03`–`IR-06`

- **`IR-03` — Đã sửa:** tại HEAD `78c9d450`, `docs/07_deployment_guides/crm_deployment_guide.md:162` và `docs/08_developer_guides/crm_developer_guide.md:72,145,154` đã dùng `doctpl.output.issued`; không còn `doctpl.output.rendered` hay câu lặp `policy.sset` (kiểm bằng `git show HEAD:...` để tránh lẫn thay đổi working tree hiện hành).
- **`IR-04` — Còn mở (Low):** `page-header.component.html:10` vẫn đặt `truncate` trên `<h1>`; ảnh r5 `r5-34-mobile-leads-status-new-size20.png` vẫn hiển thị tiêu đề `KHÁCH H...` ở `390×844`; TR 1.6 không ghi nhận mục này trong §8 và chưa có file `BUG-*`/`TASK-*` riêng. Rủi ro hiển thị thấp, không chặn chức năng; đề nghị tạo item tracking có owner/đích hoặc sửa cùng đợt.
- **`IR-05` — Còn mở (Low, quan sát):** `CrmAccountService.java:705-729` vẫn chỉ vào workflow/SoD khi `sourceOpen.signum() > 0 && approvedLink == null`; `CONF-S14-001` AC-21 dòng 124 chưa bổ sung điều kiện "có công nợ mở", `DES-API-S14-001` dòng 288 vẫn là nguồn mô tả hẹp hơn AC. Chưa có cập nhật văn bản/quyết định Architect trong baseline; Low.
- **`IR-06` — Còn mở (Low, deviation đã ghi):** TR 1.6 §6.3/§8 giải trình host dist token `87d8c2df8df42cf7` khác image/served `c7c511cb9cb9192e` do Tailwind base (`hostOnlySelectors=80`, `imageOnlySelectors=0`); served==image được kiểm 67/67 ở r5. Chưa cố định phạm vi quét Tailwind trong build script; Low deviation.

---

## 4. Findings Mới & Tổng Hợp Mức Độ

### 4.1. Tổng hợp

| Mức độ | Số lượng mở | ID |
| :--- | :---: | :--- |
| Critical | **0** | — |
| High | **1 (mới)** | `IR-07` |
| Medium | **1 (mới)** | `IR-08` |
| Low | **3 (còn mở từ REV-004)** | `IR-04`, `IR-05`, `IR-06` |
| Đã xử lý/xác nhận đóng | 3 | `IR-01` (High), `IR-02` (Medium — phần gán vai trò), `IR-03` (Low) |

### 4.2. `IR-07` — [High] `POST /api/v1/workflow/tasks/{id}/actions` tin `actor_user_id` do client gửi: bất kỳ người giữ `workflow:task:action` có thể giả danh assignee khác để duyệt/từ chối/reassign task

- **Vùng:** Bảo mật phân quyền / Workflow task action / DOA–SoD — `AC-01` ("0 rò rỉ dữ liệu chéo tenant/scope"), `AC-21` (DOA/SoD), các AC duyệt `AC-08`, `AC-10`, `AC-12`, `AC-14`, `AC-26`; chính sách tin cậy danh tính từ token (không tin actor/tenant ID client gửi).
- **File / dòng:**
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/resource/WorkflowResource.java:125` — `TaskActionRequest` nhận `@JsonProperty("actor_user_id") UUID actorUserId`.
  - `WorkflowResource.java:154-164` — `act(...)` không đối chiếu `request.actorUserId()` với `context.userId()` đã xác thực (`TenantContext context` đã inject tại file, dùng chính cho `inbox`); truyền thẳng `request.actorUserId()` vào `engineService.act(...)`.
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/service/WorkflowEngineService.java:144-168` — kiểm tra quyền duyệt chỉ so `task.assignees().contains(actor)` / `task.candidates().contains(actor)`; kiểm tra self-approval chỉ so `initiator.equals(actor)`; `actor` chính là giá trị client gửi. `REASSIGN` (`:201-215`) đổi assignees sang `target_user_id` bất kỳ khi actor được coi là assignee.
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/resource/WorkflowResource.java:131-152` — `inbox` lọc `MINE` theo `context.userId()` nhưng mọi `scope` khác (kể cả `ALL`, `CANDIDATE`, giá trị lạ) trả **toàn bộ task** trong tenant (xem thêm `IR-08`).
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/model/WorkflowTask.java:7-31` — response task trả `assignees`, `candidates`, `id`, `instance_id`; query `WorkflowQueries.java:124-143` (`taskInbox`) chỉ lọc tenant + statuses, không lọc người dùng.
  - Nguồn quyền mới của Sprint 14: `CrmRolePermissionMatrix.java:31,46-47` (`WORKFLOW_TASK_ACTION = "workflow:task:action"`; `WORKFLOW_TASK_ACTION_ROLES = [SALES_MANAGER, BRANCH_MANAGER, AR_ACCOUNTANT, CFO, CRM_ADMIN]`); `CrmRolePermissionSeeder.java:138-168,172-184` grant cho 5 role + `TENANT_OWNER`/`TENANT_ADMIN` (đã kiểm chứng bằng test/API r4/r5). Ngoài ra `ModulePermissionSeeder.seedRoleDefaults()` đã cấp `workflow:task:action` cho `GENERAL_MANAGER`/`STAFF` từ trước.
  - UI cũng đẩy `actor_user_id` từ client: `plugins/workflow/web/src/app/workflow.service.ts:151-166`; `workflow-screen.component.ts:1121-1148` truyền `actorId()` của context; nhưng server không kiểm tra giá trị này so với danh tính đã xác thực.
  - Hợp đồng thiết kế Sprint 08 (`docs/sprints/sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md:55`) chỉ mô tả body `{action, comment?, target_step_node_id?, target_user_id?}` — không có `actor_user_id`; việc server tin field này là sai lệch so với mô hình actor lấy từ token.
- **Kịch bản khai thác (source-level):**
  1. Người dùng có `workflow:task:action` (ví dụ `CFO`, `CRM_ADMIN`, `AR_ACCOUNTANT`, `SALES_MANAGER`, `BRANCH_MANAGER` sau khi `TASK-818` grant; hoặc `TENANT_ADMIN`/`TENANT_OWNER`/`GENERAL_MANAGER`/`STAFF`) gọi `GET /api/v1/workflow/tasks/inbox?scope=ALL` → nhận toàn bộ task `PENDING`/`IN_PROGRESS` của tenant kèm `id`, `instance_id`, `assignees`, `candidates`.
  2. Chọn một task không thuộc vai trò mình (ví dụ `AR_ACCOUNTANT` chọn task `CONTRACT_APPROVAL`/`CREDIT_OVERRIDE` đang gán `CFO`), gọi `POST /api/v1/workflow/tasks/{id}/actions` với body `{"actor_user_id":"<user_id của CFO>","action":"APPROVE","comment":"..."}` → `WorkflowEngineService.act` coi `actor` là CFO nên `allowed=true`, vượt `WORKFLOW_TASK_NOT_ASSIGNEE`; đối với task có nhiều assignee hoặc khi muốn tránh self-approval, có thể dùng `action=REASSIGN` với `actor_user_id` là assignee khác và `target_user_id` = chính mình, sau đó `APPROVE` bằng chính user id.
  3. Hệ quả: bất kỳ role nào có `workflow:task:action` đều có thể duyệt/từ chối/trả về/reassign/claim task của người khác hoặc của vai trò khác trong cùng tenant; phá vỡ phân công DOA theo vai trò của `IR-02` và có thể vượt kiểm soát self-approval (`WORKFLOW_SELF_APPROVAL_FORBIDDEN`) bằng cách truyền `actor_user_id` là một assignee khác. Không vượt được ranh giới tenant (RLS/tenant context vẫn giữ), nhưng là leo thang đặc quyền trong tenant ở đường phê duyệt nghiệp vụ.
- **Vì sao QA/TR 1.6 chưa bắt được:** TR 1.5/1.6 §4.17 R-07 bước 1 và bước 7 (dòng 1121, 1127) + §6.2 dòng 1382 chỉ kiểm: (i) inbox mặc định `scope=MINE` trả 200; (ii) 5 endpoint admin trả 403; (iii) các test API/workflow đều gửi `actor_user_id` đúng bằng user đang đăng nhập (`CrmQaRetestRound3IntegrationTest.java:177-181,245-249,310-314`...). Không có test gửi `actor_user_id` khác caller, không có test gọi `inbox?scope=ALL` bằng `CFO`/`CRM_ADMIN`. Ảnh r5-01/r5-06/r5-09 cho thấy nút `Tất cả` (`workflow-screen.component.html:143-149`, `workflow-screen.component.ts:1009-1015`) vẫn hiện với role holder; QA chỉ ghi nhận request load mặc định.
- **Đề xuất sửa:**
  1. Trong `WorkflowResource.act`, bỏ `actor_user_id` khỏi nguồn tin cậy: lấy `context.userId()` (đã xác thực qua JWT/ModuleAccessFilter) làm actor; nếu nhận `actor_user_id` khác `context.userId()` → `403`/`400` (trừ platform token có kiểm soát rõ); `WorkflowEngineService.act` giữ nguyên kiểm tra assignees/candidates/self-approval nhưng trên actor đã xác thực.
  2. Rà các action `REASSIGN`/`CLAIM`/`RETURN`: chỉ cho phép khi actor xác thực nằm trong assignees/candidates; `REASSIGN` phải kiểm tra `target_user_id` thuộc tenant và chính sách phân quyền.
  3. Thêm integration test PostgreSQL/Redis thật (kiểm tra chéo `CrmQaRetestRound3IntegrationTest` hoặc class mới): caller `cfo` gửi `actor_user_id` của `crmadmin`/`salesmgr` → 403/400, task không đổi trạng thái; caller không phải assignee → 403; `REASSIGN` trái phép → 403; caller đúng assignee → 200; chạy cho cả 5 role nghiệp vụ + `admin`/`admin2`.
  4. QA retest cập nhật cùng `TR-S14-001` (tăng version > 1.6, giữ lịch sử, ảnh mới unique); cập nhật item/BUG và tài liệu liên quan.
- **Owner / đích:** `sdlc-developer` + `sdlc-architect` (chốt contract `TaskActionRequest`/actor từ context) + `sdlc-qa` retest. **Bắt buộc xử lý trước khi đóng Sprint 14 / trước khi independent review có thể chuyển PASS.**

### 4.3. `IR-08` — [Medium] `inbox?scope=ALL` (và mọi `scope` khác `MINE`) trả toàn bộ task workflow cho role chỉ có `workflow:task:action`; UI vẫn hiện nút "Tất cả" cho role holder

- **Vùng:** Bảo mật dữ liệu workflow trong tenant / phân tách quyền `workflow:task:action` vs `workflow:instance:read` — liên quan `BUG-830`/`TASK-819` (tuyên bố role holder chỉ dùng inbox MINE, không gọi endpoint admin) và `AC-01`.
- **File / dòng:**
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/resource/WorkflowResource.java:131-152` — endpoint chỉ cần `@RequirePermission("workflow:task:action")`; `mineOnly = scope == null || "MINE".equalsIgnoreCase(scope)`; nhánh `else` trả toàn bộ task của tenant. Giá trị `scope=CANDIDATE` hoặc rác cũng rơi vào nhánh trả tất cả (lệch contract Sprint 08 `scope=MINE|CANDIDATE`).
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/repository/WorkflowQueries.java:124-143` — `taskInbox` chỉ lọc tenant + `status IN (...)`; không lọc assignee/candidate.
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/model/WorkflowTask.java:7-31` — các field `assignees`, `candidates`, `instance_id`, `node_id`, `status` được serialize vào response.
  - UI: `plugins/workflow/web/src/app/workflow-screen.component.html:134-150` hiển thị cả nút `Của tôi` và `Tất cả` trong tab inbox; `workflow-screen.component.ts:1009-1015` `setScope('ALL')` chỉ kiểm `canActTasks()`, không kiểm `canReadInstances()`; `screenTabs` (`:399-447`) cho role holder chỉ tab `inbox` nhưng không ẩn scope `ALL`.
  - Bằng chứng ảnh r5: `evidence/qa-2026-12-23-r5/r5-01-cfo-workflow-inbox-credit-limit-desktop.png`, `r5-06-crmadmin-workflow-inbox-merge-desktop.png`, `r5-09-mobile-cfo-workflow-inbox-credit-limit.png` hiển thị nút "Tất cả" cạnh "Của tôi" cho `CFO`/`CRM_ADMIN`.
  - TR 1.6 §4.17 R-07/§6.2 (dòng 1121, 1127, 1382) chỉ kiểm `inbox` 200 + 5 endpoint admin 403, không kiểm `scope=ALL`; QA r5 chỉ ghi request `inbox?scope=MINE` trên luồng UI mặc định.
- **Mô tả:** Role holder chỉ được cấp `workflow:task:action` (không có `workflow:instance:read`) có thể gọi trực tiếp API `GET /api/v1/workflow/tasks/inbox?scope=ALL` và nhận danh sách toàn bộ task đang chờ/xử lý của mọi người trong tenant (kèm assignee/candidate để phục vụ `IR-07`); UI cũng mở sẵn nút "Tất cả". Điều này vượt ranh giới quyền mà `BUG-830`/`TASK-819` tuyên bố (role holder không có quyền đọc instance/admin, chỉ thấy việc của mình) và là tiền đề trực tiếp cho `IR-07`.
- **Đề xuất:** Chỉ cho phép `scope=ALL` (và `CANDIDATE` nếu triển khai) khi caller có `workflow:instance:read` hoặc là tenant admin/platform; role chỉ có `workflow:task:action` phải bị lọc `MINE`/`candidates` chứa chính họ hoặc trả 403; validate enum `scope`; UI ẩn nút "Tất cả" nếu không có `workflow:instance:read`; bổ sung test API PostgreSQL/Redis thật (`CFO`/`CRM_ADMIN` gọi `scope=ALL` → 403 hoặc chỉ trả task của mình; admin `scope=ALL` → 200; `scope=CANDIDATE` kiểm đúng candidate). Có thể gộp sửa cùng `IR-07`.
- **Owner / đích:** `sdlc-developer` + `sdlc-architect` + `sdlc-qa`; nên xử lý trước khi đóng Sprint 14.

### 4.4. Rủi ro/ghi chú cấp thấp khác (không tạo finding chặn mới)

- `WorkflowScreenComponent.can(permission)` (`workflow-screen.component.ts:388-397`) trả `true` khi `permissions` rỗng — bề mặt fail-open UI nếu context thiếu permission list; API vẫn chặn bằng `@RequirePermission` nên rủi ro thấp, nên đổi để fail-closed khi có dịp.
- `AR_ACCOUNTANT` không có branch projection → `DataScope.ALL` (`CrmDataScopeService.java:40-43`, test `arAllUser` `CrmAuditApiIntegrationTest.java:595-603`): cần Architect chốt semantics bằng văn bản (đã nêu trong `REV-S14-004` đề xuất #3 nhưng hiện mới được QA test "existing design", chưa có quyết định nguồn).
- `BUG-832` race `CrmSlaService.evaluateReceivables` (`CrmSlaService.java:208`, ghi processed events cạnh `CrmAuditService.recordProcessedEvent` `:447,451`): chưa sửa; Medium Open-Deferred theo PM decision 2026-12-28, owner `sdlc-developer`, đích Sprint 15 backlog + Architect, workaround reload — nhất quán trong TR 1.6/BUG-832.
- `BUG-815` kho `bin_mode=SIMPLE` (`InventoryAvailabilityApi` vs `InventoryReservationApi`): Medium Open-Deferred, owner `sdlc-developer`, đích Sprint 15 backlog + Architect, workaround `bin_mode=NONE` — nhất quán.

---

## 5. Kiểm Tra `TR-S14-001` 1.6 & Evidence r5

| Hạng mục | Kết quả kiểm chứng độc lập |
| :--- | :--- |
| Một TR canonical | `docs/sprints/sprint_14_plugin_crm/08_testing/` chỉ có `01_TP-S14-001`, **1 file TR** `01_TR-S14-001_crm_module_acceptance.md` + 6 thư mục evidence (`qa-2026-12-22` 60 ảnh, `qa-2026-12-23` 75, `r2` 83, `r3` 20, `r4` 30, `r5` 37); TR §10 có đủ lịch sử 1.0 Fail → 1.1 Fail → 1.2 Pass → 1.3 Fail → 1.4 CONDITIONAL → 1.5 CONDITIONAL → 1.6 PASS (QA sign-off phạm vi Sprint 14, 2026-12-28) |
| AC & verdict | 34 dòng AC đều `Pass`; verdict QA 1.6 **PASS phạm vi Sprint 14**; 0 Critical/High mở trong item register; 2 Medium Open-Deferred (`BUG-815`, `BUG-832`) có owner/đích/workaround; `BUG-830`/`BUG-831` Verified; `BUG-826`/`827`/`828`/`829` Verified; `BUG-810..825` còn lại Verified |
| Evidence r5 | 37 ảnh; **37/37 md5 duy nhất**; bảng §7 (Hình 131–167) khớp 37/37 file; 37/37 được tham chiếu trong TR (không thiếu/thừa); cross-dir overlap **0** với 5131 ảnh PNG khác trong `docs/`; r2/r3/r4 bảng md5 khớp 83/20/30 file; ảnh r5-01/r5-06/r5-09/r5-10/r5-20 xem trực tiếp khớp mô tả (CFO/CRM_ADMIN chỉ tab inbox, role badge localized, admin 5 tab); r5-34 xác nhận còn truncate `IR-04` |
| Baseline/commit | `78c9d450` chứa TR 1.6 + evidence r5 + `BUG-832` + reconciliation item/TP/reading guide/REV-003 1.7; tree `71fb4c78` == `82a09249` == `fcd2ad9b`; `git diff a275a6cd..71fb4c78` không đổi Java/SQL (backend image `552c856d2e11` giữ nguyên, khớp TR 1.5/1.6) |
| Khoảng trống QA phát hiện thêm | (1) Không test `inbox?scope=ALL` hay `actor_user_id` khác caller → bỏ sót `IR-07`/`IR-08`; (2) `IR-04` truncate mobile có trong ảnh r5-34 nhưng không được TR 1.6 ghi nhận; (3) 3 bộ guide tại baseline `78c9d450` vẫn là bản đồng bộ TR 1.2 (UG 1.1, DEP/DEV 1.2) — `REV-S14-003` 1.7 §5.1 điều 6 ghi PENDING; `TP-S14-001` đã lên 1.1 theo TR 1.6 |
| Trạng thái Owner/PM | Tại baseline `78c9d450`/`REV-S14-003` 1.7: Owner acceptance Pending ("Chưa nghiệm thu" lần 2), independent reviewer Pending, Sprint 14 chưa Closed, `FEAT-88` chưa Done. Reviewer không ký thay các gate này |

---

## 6. Rủi Ro Còn Lại, Deviation & Not Run

- **Chặn PASS (mới):** `IR-07` High — giả danh actor khi thực thi workflow task; `IR-08` Medium — `inbox?scope=ALL` và nút "Tất cả" cho role holder.
- **Medium Open-Deferred đã có chủ trương:** `BUG-815` (kho bin `SIMPLE`, workaround `bin_mode=NONE`), `BUG-832` (race receivables aging `crm_processed_events`, workaround reload) — owner `sdlc-developer`, đích Sprint 15 backlog + Architect; không chặn QA PASS theo DoD nhưng vẫn là rủi ro vận hành thật (đặc biệt `BUG-832` gây HTTP 500 + `console.error` lần đầu mở Receivables).
- **Low còn tồn:** `IR-04` (`<h1>` mobile truncate — vẫn thấy ở ảnh r5-34, chưa có item riêng), `IR-05` (AC-21/DES-API merge wording), `IR-06` (host dist khác image/served, đã ghi giải trình TR 1.6).
- **Tài liệu baseline:** 3 bộ guide tại `78c9d450` còn tham chiếu TR 1.2 (chưa sync TR 1.6/BUG-830–832); ghi nhận tại thời điểm kết thúc review có thay đổi chưa commit của phiên khác ở 3 guide CRM + Sprint 15 reading guide — reviewer không kiểm chứng/không ký các thay đổi đó trong biên bản này; PM cần kiểm lại Gate DoD sau khi các thay đổi được chốt.
- **Not Run (theo TR 1.6 §8, không Pass khống):** XLSX export (deviation CSV-only), DOCX/HTML & VietQR visual của AC-23, browser regression sâu 10 module cũ (chỉ smoke CRM R-09 ở r5), cross-tenant UI/RLS trên browser với tenant thứ 2, thiết bị Ionic thật, SMTP thật (mail mock), backend full suite không chạy lại ở r5 (giữ lịch sử r4 89/89 do Java không đổi), locale ngoài `vi`/`en` thiếu 17 key `ROLE_*` (non-strict).
- **Giới hạn của re-review:** không chạy lại test/browser/API/DB/Redis; các con số 143/89/123/117/84/169/9076 được đối chiếu từ TR/log/code/evidence chứ không tái lập; `IR-07`/`IR-08` là phát hiện từ đọc mã nguồn + ảnh evidence, cần Dev/QA tái hiện thực tế trước khi fix. Do đó kết luận FAIL dựa trên lỗi mã nguồn có đường đi rõ ràng (thiếu kiểm tra danh tính actor và thiếu giới hạn scope inbox), không phải suy đoán.

---

## 7. Kết Luận

### 7.1. Verdict

**Kết luận: FAIL independent review re-review.**

- **Lý do chính:** còn **1 finding High mới (`IR-07`)** — `POST /api/v1/workflow/tasks/{id}/actions` dùng `actor_user_id` do client gửi thay vì danh tính đã xác thực, cho phép bất kỳ người giữ `workflow:task:action` (gồm 5 vai trò CRM vừa được `TASK-818` cấp quyền, cùng `TENANT_ADMIN`/`TENANT_OWNER`/`GENERAL_MANAGER`/`STAFF`) giả danh assignee khác để duyệt/từ chối/reassign task, vượt phân công DOA và có thể vượt self-approval SoD; kèm **`IR-08` (Medium)** — `inbox?scope=ALL`/nút "Tất cả" trả toàn bộ task tenant cho role chỉ có `workflow:task:action` và cung cấp assignee cho `IR-07`.
- **Các mục đã xác nhận đóng:** `IR-01` (High, audit data scope + token export actor-bound) đã xử lý đúng code/test/evidence; `IR-02` (Medium, role users + các đường duyệt role holder) đã xử lý phần ánh xạ vai trò và xác nhận qua `BUG-827`/`BUG-828`/`BUG-829` Verified; `IR-03` (Low docs) đã sửa. `IR-04`/`IR-05`/`IR-06` Low vẫn là backlog/ghi nhận (không chặn theo tiêu chí Critical/High nhưng nên có item/owner rõ).
- **TR/evidence:** `TR-S14-001` 1.6 là 1 TR canonical, AC 34/34 Pass, lịch sử đầy đủ, evidence r5 37 ảnh hợp lệ (37/37 md5 duy nhất, 37/37 được tham chiếu, cross-dir overlap 0), `BUG-830`/`BUG-831` Verified, `BUG-815`/`BUG-832` Medium Open-Deferred có owner/đích/workaround nhất quán — **không phủ nhận kết quả QA đã ghi**, nhưng QA chưa bao phủ hai đường tấn công của `IR-07`/`IR-08` nên QA Pass không đủ điều kiện cho independent review PASS.
- **Critical:** 0.

### 7.2. Điều kiện để independent review chuyển PASS (đề xuất)

1. **Bắt buộc — sửa `IR-07`:** lấy actor từ `TenantContext.userId()` trong `WorkflowResource.act` (không tin `actor_user_id` client; nếu khác → 403/400), thực thi kiểm tra assignee/candidate/self-approval trên actor đã xác thực; rà `REASSIGN`/`CLAIM`/`RETURN`; bổ sung integration test PostgreSQL/Redis thật cho trường hợp caller ≠ assignee/body actor ≠ caller/REASSIGN trái phép trên 5 role CRM + admin; QA retest và cập nhật cùng `TR-S14-001` (version mới, giữ lịch sử, ảnh mới unique), cập nhật item/BUG liên quan.
2. **Bắt buộc/nên gộp — sửa `IR-08`:** chặn `scope=ALL` (và `CANDIDATE` chưa triển khai đúng) với role chỉ có `workflow:task:action`; yêu cầu `workflow:instance:read`/quyền phù hợp cho `ALL`; ẩn nút "Tất cả" trên UI với role holder; thêm test API/UI âm tính cho `CFO`/`CRM_ADMIN`.
3. **Không chặn PASS nhưng cần theo dõi:** `IR-04` (tạo item/owner hoặc sửa `<h1>` mobile), `IR-05` (Architect/BA làm rõ AC-21/TRACE/DES-API), `IR-06` (chốt deviation build script), đồng bộ 3 bộ guide theo TR 1.6 (tại baseline còn stale), `BUG-832`/`BUG-815` tiếp tục theo dõi ở Sprint 15 theo đúng owner/đích/workaround.
4. **Owner acceptance / PM Gate / Sprint Closed:** ngoài thẩm quyền của reviewer; reviewer không ký thay Owner/khách hàng, không ghi Sprint Closed/`FEAT-88` Done. Sau khi Dev fix `IR-07`/`IR-08` + QA retest (cập nhật TR canonical) + independent reviewer xác nhận lại, PM xét Gate DoD và Chủ dự án quyết định nghiệm thu/closure theo quy trình.

---

## 8. Lịch Sử

| Phiên bản | Ngày | Reviewer | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-28 | Independent reviewer (agent `general-purpose` mới, không tham gia Sprint 14) | Tạo `REV-S14-005` trên baseline `78c9d450` (nền `origin/develop` `71fb4c78`), đối chiếu `REV-S14-004` 1.0 `IR-01`–`IR-06` với `TR-S14-001` 1.6 + code/test/evidence; kiểm chứng md5/refs evidence r5 (37 ảnh, 37/37 duy nhất, 37/37 tham chiếu, cross-dir overlap 0) và r2/r3/r4; xác nhận `IR-01` (audit scope + token actor-bound) và `IR-02` (role users/role holder approvals) đã xử lý, `IR-03` đã sửa; ghi nhận `IR-04`/`IR-05`/`IR-06` Low còn backlog; phát hiện mới `IR-07` (High — `POST /workflow/tasks/{id}/actions` tin `actor_user_id` client, giả danh assignee, vượt DOA/SoD) và `IR-08` (Medium — `inbox?scope=ALL`/nút "Tất cả" cho role chỉ có `workflow:task:action`); kết luận **FAIL independent review re-review** (0 Critical, 1 High, 1 Medium mở); không thay Owner acceptance/PM Gate, không ghi Sprint Closed | **FAIL independent review re-review — chờ Dev/Architect sửa `IR-07` + `IR-08`, QA retest cập nhật `TR-S14-001`, reviewer xác nhận lại** |
