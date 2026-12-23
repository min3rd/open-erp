# [TR-S14-001] Báo cáo kiểm thử Sprint 14 — Module CRM #11 in-process (`sprint_14_plugin_crm`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TR-S14-001` / Test Report / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / cập nhật | **Fail — QA Retest vòng 3 (`TASK-817`/PR #185): `BUG-826` (IR-01, High) Verified; `BUG-827` (IR-02, Medium) Open (đạt gán role holder + 4/8 workflow duyệt được; 3/8 workflow không có đường duyệt HTTP/UI cho role holder); phát hiện mới `BUG-828` (High, `Finding A` — hồi quy quy trình duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`) + `BUG-829` (Medium, `Finding B` — UI duyệt Hợp đồng/RMA không khả dụng); AC 33 Pass / 1 Fail (`AC-21`); 3 flow retest: 2 Pass / 1 Fail** / `1.3` / `2026-12-23` |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` (QA Retest vòng 3 theo `TASK-817` §4B trên baseline `origin/develop` `73cf7c4f`, stack QA local) / PM Gate DoD **Pending**; independent reviewer **Pending** |
| Baseline | Nhánh `develop`, HEAD `73cf7c4f0e7366d596a5e3383f64d5c10c59239c` (merge PR #185 — `TASK-817`, `BUG-826`, `BUG-827`; working tree sạch, chỉ thêm thư mục evidence r3 untracked); rebuild/redeploy từ baseline: `openerp/openerp-backend:sme-local` **`2cd240a16994`** + `openerp/openerp-web:sme-local` **`89e4e732e2b6`** (2026-12-23 10:36–10:40 +07); token served **`c7c511cb9cb9192e`** (host local dist `87d8c2df8df42cf7`, md5 bundle giống hệt 1.2); Flyway `V12.14.0` + `V12.15.0` giữ nguyên trên DB `openerp` |
| Môi trường | Windows 10 Pro, Node 24, Java 21 (`21.0.12`), Maven 3.9.12; PostgreSQL 16 (`openerp-postgres-primary` :5432, uptime 38h), Redis 7.2 (`openerp-redis` :6379, uptime 38h), `openerp-backend` :8088, `openerp-web` :8080 (4 container healthy; PostgreSQL/Redis/volume không reset); Playwright chromium headless (`e2e/node_modules/playwright`), viewport `1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844` |
| Tenant / tài khoản / role | Tenant QA riêng `qa-s14-crm` (`5e14c0de-0000-4000-8000-000000000001`), 11 user `qa-s14-*@example.com` (TENANT_ADMIN ×2, TELESALES, SALES_REP, SALES_MANAGER, BRANCH_MANAGER, AR_ACCOUNTANT, CFO, CS_STAFF, AUDITOR, CRM_ADMIN); 11/11 module ACTIVE; tenant fallback QA `qa-s14-fb` (TENANT_ADMIN, TENANT_OWNER, CFO inactive) cho kịch bản fallback IR-02; chi tiết §0 |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 14**; mọi retest cập nhật cùng file, tăng version, giữ lịch sử (1.0/1.1/1.2 lưu trong §10) |
| Đọc trước / đọc tiếp | `CONF-S14-001` 3.0 (`AC-01..AC-34`), `TP-S14-001` 1.0, `TRACE-S14-001` 1.1, `DES-ARCH/DB/API/UI-S14-001` 1.1, `DES-API-S14-001` 1.2 §1.5, `00_HANDOFF-S14-DEV.md` 1.0, `TASK-813` §4E, `TASK-816` §4B/§4C, `TASK-817` 1.1 §4B, `REV-S14-004` 1.0 §4.2, `BUG-810..827`, `REV-S14-002` 1.0, PM Gate DoD, Owner acceptance |

> **Quy tắc bất biến (theo [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2):** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại, retest, sửa bug, bổ sung ảnh hoặc QA lại UI đều cập nhật **file này**, tăng version và ghi lịch sử; không tạo report thứ hai. Kết quả chỉ dùng `Pass`/`Fail`/`Blocked`/`Not Run`; không Pass cho `Not Run`/`Blocked`; không sign-off khi còn `Critical`/`High` mở.

## 0. Tài khoản test và dữ liệu test (đọc trước khi test)

### 0.1. Môi trường truy cập

| Hạng mục | Giá trị |
| :--- | :--- |
| Ứng dụng / URL | Web `http://localhost:8080` (SPA same-origin, API `/api/v1` qua nginx → backend :8088); đăng nhập `http://localhost:8080/login`; backend health `http://localhost:8088` |
| Tenant | `QA S14 CRM` — slug `qa-s14-crm`, UUID `5e14c0de-0000-4000-8000-000000000001` (tenant QA riêng, additive; không đụng tenant khác) |
| Module / phân hệ ACTIVE | 11/11: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`, `crm` |
| Hạ tầng / baseline | Stack SME local 4 container (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), image backend `2cd240a16994` + web `89e4e732e2b6` rebuild từ baseline `73cf7c4f` ngày 2026-12-23 10:36–10:40 +07; PostgreSQL 16 + Redis 7.2 thật, giữ nguyên volume `openerp-pgdata`/`openerp-storage` (uptime 38h, không reset) |
| Cảnh báo phạm vi | Repo public — **không** ghi token/mật khẩu/JWT/secret vào TR/log/ảnh; credential QA chỉ lưu cục bộ trong `.tmp/qa-s14/state.json`, `.tmp/qa-s14-r3/state.json` + `.tmp/qa-s22-r3-creds.json` (gitignored, không commit); chỉ dùng cho local QA |

### 0.2. Tài khoản test

| # | Email | Nguồn cấp credential | Role claim | Vai trò | Permission chính (đếm từ `GET /api/v1/auth/me` sau đăng nhập) | Đăng nhập đã xác nhận |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `qa-s14-admin@example.com` | Mật khẩu QA local sinh ngẫu nhiên, lưu `.tmp/qa-s14/state.json` (không ghi vào TR) | `TENANT_ADMIN` | Quản trị tenant (all) | 183 permission, 63 `crm:*` | HTTP 200 |
| 2 | `qa-s14-admin2@example.com` | Như trên | `TENANT_ADMIN` | Quản trị tenant thứ 2 (SoD maker-checker: duyệt template, đảo phiếu thu, approver khác cho SoD) | 183 / 63 `crm:*` | HTTP 200 |
| 3 | `qa-s14-telesales@example.com` | Như trên | `TELESALES` | Telesales (Lead only) | 10 / 10 `crm:*` | HTTP 200 |
| 4 | `qa-s14-salesrep@example.com` | Như trên | `SALES_REP` | Nhân viên bán hàng (data scope `OWN`) | 35 / 35 `crm:*` | HTTP 200 |
| 5 | `qa-s14-salesmgr@example.com` | Như trên | `SALES_MANAGER` | Trưởng nhóm (`TEAM`) | 42 / 42 `crm:*` | HTTP 200 |
| 6 | `qa-s14-branchmgr@example.com` | Như trên | `BRANCH_MANAGER` | Quản lý chi nhánh (`BRANCH`) | 48 / 48 `crm:*` | HTTP 200 |
| 7 | `qa-s14-ar@example.com` | Như trên | `AR_ACCOUNTANT` | Kế toán công nợ | 26 / 26 `crm:*` | HTTP 200 |
| 8 | `qa-s14-cfo@example.com` | Như trên | `CFO` | Giám đốc tài chính | 33 / 33 `crm:*` | HTTP 200 |
| 9 | `qa-s14-cs@example.com` | Như trên | `CS_STAFF` | Chăm sóc khách hàng (Ticket) | 19 / 19 `crm:*` | HTTP 200 |
| 10 | `qa-s14-auditor@example.com` | Như trên | `AUDITOR` | Kiểm toán chỉ đọc + export | 25 / 25 `crm:*` | HTTP 200 |
| 11 | `qa-s14-crmadmin@example.com` | Như trên | `CRM_ADMIN` | Quản trị cấu hình CRM | 63 / 63 `crm:*` | HTTP 200 |

- User ID QA: `5e14c000-0000-4000-8000-000000000001` … `…0011` (admin → admin2), gán trong bảng `user_roles` theo role code hệ thống (`roles.tenant_id IS NULL`).
- Không ghi JWT/refresh token/mật khẩu/hash vào TR, ảnh hay log; script QA đọc credential từ `.tmp/` lúc chạy.
- **Bổ sung lượt retest vòng 3 (IR-02):** quan sát `GET /api/v1/auth/me` trên baseline `73cf7c4f`: 6 vai trò nghiệp vụ (`CFO`, `AR_ACCOUNTANT`, `CRM_ADMIN`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AUDITOR`) có `crm:audit:read=true` nhưng **`workflow:task:action=false`**; `admin`/`admin2` (`TENANT_ADMIN`) có `workflow:task:action=true`. Tenant fallback riêng `qa-s14-fb` (`5e14fb00-0000-4000-8000-000000000001`): `qa-s14-fb-admin@example.com` (`TENANT_ADMIN`), `qa-s14-fb-owner@example.com` (`OWNER` trong `user_tenants`), `qa-s14-fb-cfo-inactive@example.com` (`CFO`, `users.status='INACTIVE'`) — dùng cho kịch bản fallback `TENANT_ADMIN`/`TENANT_OWNER` và lọc inactive/tenant-scoped; không ghi mật khẩu vào TR.

### 0.3. Dữ liệu test / fixture

| Fixture | ID / mã | Tên / thuộc tính chính | Nguồn / seed |
| :--- | :--- | :--- | :--- |
| Chi nhánh | `8021677a-7475-450a-99e6-65a425b75258` (CN-HN) · `7cd0eeb5-7c74-4ef6-9605-add1a5281538` (CN-HCM) | Chi nhánh Hà Nội / Hồ Chí Minh | `setup-tenant.mjs` (SQL fixture) |
| Kho QA | `WH-QA-HN` `0cfe1cc7-1d77-423e-8f9c-f72856eb315a` · `WH-QA-HCM` `2470f186-09cc-4855-9b6b-dc2228a66e96` | Kho vật lý, `bin_mode=NONE` (workaround `BUG-815`; kho bin SIMPLE `WH-S14-*`/`WH-QA-BIN-*` chỉ dùng tái hiện) | `seed.mjs` (API) |
| SKU | `SKU-S14-001` `609e2d41-b444-416d-93fa-ca86b470219e` · `SKU-S14-002` `753659bf-f94a-46ae-a5dc-cf8756c2d80e` | Có tồn kho thật qua phiếu nhập `PURCHASE_IN` đã post | `seed.mjs` |
| Khách hàng | `ACC-S14-001` `026e299b-ab4d-40f5-98bd-bee1e1caf060` (Công ty Cổ phần Minh Phát, CN-HN, hạn mức 50.000.000) · `ACC-S14-002` `5f12fa1c-2ccd-4198-8666-eda3d22b6956` (Khách lẻ Nguyễn Lan — account của báo giá q3) · `ACC-S14-003`…`ACC-S14-005` | B2B/B2C, công nợ, hạn mức, địa chỉ, contact | `seed.mjs` |
| Lead | Seed `l1..l5` + lead additive; tổng **58** lead tại cuối lượt retest 2 (additive do các probe scope/referral/SoD/settings) | Đủ trạng thái, referrer 4 loại + referrer inactive fallback (Đỗ Văn Sơn) | `seed.mjs` + `api-retest.mjs` |
| Pipeline / Price list / SLA | `QA_SALES` `9884dba8-df8d-459d-8a52-4c394bcfa55b` (OPEN/NEGOTIATION/WON/LOST) · bảng giá QA · SLA HIGH | Dùng cho Kanban/guardrails/forecast | `seed.mjs` |
| Cơ hội | `direct` `986aed7b…`, `neg` `07e81b7b…`, `converted` `a4b7c0d5…` | Direct Q1, đàm phán, convert từ Lead | `seed.mjs` |
| Báo giá | `q1` `73388ca2…` (CONVERTED) · `q2` `622f1608…` (PENDING_APPROVAL, task `54c14851…`) · `q3` `e18034b2-ef8f-44e7-9ff8-0d13217bdd82` (báo giá có lịch sử link `template_code` UUID cũ `6ada41f1…`) · `q4` `f6eccd0e…` (APPROVED) + báo giá SoD additive mỗi lượt | Versioning, duyệt chiết khấu, watermark; tổng **15** báo giá cuối lượt | `seed.mjs` + `api-retest.mjs` |
| Đơn hàng | `SO-00001` `f8edac8a-c9f0-4762-8e05-7d928a9b9b11` (DELIVERED) · backorder `bac496bb…` (`SO-00004`) · cancel `acc21708…` · thiếu hàng `f655c827…` · vượt hạn mức `19cbe16b…` · merge SoD additive; tổng **12** đơn cuối lượt | SO confirm/reserve/delivery/backorder/cancel | `seed.mjs` + `api-retest.mjs` |
| Hợp đồng / Phiếu thu | HĐ `29aef3ca-fc7e-402a-b2ba-3514b3b9af98` (2 milestone, gắn SO1) · phiếu thu `e554bd31…`, `e3c3bf99…` · HĐ SoD additive; tổng **6** hợp đồng cuối lượt | AR ledger, allocation, aging | `seed.mjs` + `api-retest.mjs` |
| RMA | `RMA-00001` `de91d509…` (PENDING_APPROVAL, `CREDIT_NOTE`), `RMA-00002` `98a4ed95…` (`REFUND`), `RMA-00003` `a209ecb2…` | 3 hình thức, restocking fee, RETURN_IN | `seed.mjs` |
| Ticket | `TKT-00001` `28596a07…` (NEW), `TKT-00002` `ce7975ee…` + ticket additive; tổng **7** ticket cuối lượt | SLA summary, CSAT | `seed.mjs` + `api-retest.mjs` |
| Công nợ | 5 dòng receivable (aging `TRONG HẠN 2.500.000 {5} khách hàng`, outstanding 2.500.000) | AR aging 5 rổ | `seed.mjs` + `api-retest.mjs` |
| Mẫu chứng từ | `QA_BAO_GIA` `6ada41f1…` · `QA_DON_HANG` `7dc4b6a8…` · `QA_HOP_DONG` `948757fe…` · `QA_PHIEU_RMA` `3b8a79a9…` | Đã publish + approve (admin tạo, admin2 duyệt — SoD) | `seed.mjs` |
| Form động | `qa-lead-tenant` (CRM_LEAD, TENANT) + `qa-lead-branch-hn` (CRM_LEAD, BRANCH CN-HN) + 7 form TENANT `qa-crm-{account,opportunity,quotation,sales-order,contract,rma,ticket}-tenant` | 8 entity `CRM_*` đã publish; 3 tầng, system locked fields, render form động ở drawer | `api-retest.mjs` (publish qua API) |
| Email/outbox (retest vòng 2) | `crm_email_logs` **25** dòng; `crm_activities` **18** `EMAIL`/`EMAIL_SENT`; outbox `doctpl.email.sent`: 7 dòng lịch sử `source_module='core'` (không backfill, trước fix) + **18** dòng mới `source_module='document-template'` `DELIVERED`; `doctpl.output.issued`: 42 lịch sử `core` + **26** mới `document-template` `DELIVERED`; `crm_processed_events`: 18 `doctpl.email.sent` + 26 `doctpl.output.issued` | Mail mock `OPENERP_MAIL_MOCK=true`; gửi từ drawer UI + API + probe replay | `api-retest.mjs`, `probe-824.mjs`, `probe-825.mjs`, `browser-flows.mjs` |
| Nhân viên | `EMP-S14-001`…`EMP-S14-014` (gồm `EMP-S14-014` gắn manager `empSalesMgr` cho test SoD; `empInactive` cho fallback referrer) | Data scope OWN/TEAM/BRANCH, referrer | `setup-tenant.mjs` + `seed.mjs` |

- **Cách seed lại (script QA tạm, không commit, nằm trong `.tmp/qa-s14/`):** `node .tmp/qa-s14/setup-tenant.mjs` → `node .tmp/qa-s14/seed.mjs`. Dữ liệu QA **additive** trên tenant `qa-s14-crm`; không xóa/reset dữ liệu tenant khác; không reset volume PostgreSQL/Redis. Lượt retest vòng 2 chỉ bổ sung fixture additive (email/activity/outbox, báo giá/hợp đồng/account merge SoD, lead/ticket do probe scope) — không xóa dữ liệu cũ.
- **Bổ sung lượt retest vòng 3 (IR-01/IR-02, additive, không xóa dữ liệu cũ):** account HCM sẵn có `ACC-S14-003` (Công ty HCM Đối Tác, CN-HCM) + lead HCM mới (`QA r3 HCM lead …`), hợp đồng HCM (`QA r3 HCM Contract …`) và hợp đồng CN-HN (`UI CFO …`) chờ duyệt, báo giá chờ duyệt `QUO-00023`/`QUO-00022`, RMA chờ duyệt `RMA-00009`, đơn vượt hạn mức `SO-00019` (credit override), account credit-limit 0 (`QA r3 Credit Limit …`), cặp account merge nguồn/đích (`QA r3 Merge Source/Target …`, đơn `SO-00018` DELIVERED + receivable mở), lead additive `QA r3…`; tenant fallback `qa-s14-fb` (§0.2). Số dòng danh sách tại thời điểm chạy r3: Leads **63**, Orders **20**, Contracts **19**, RMA **9**, Quotations **23**; không xóa tenant `qa-s14-fb`/dữ liệu cũ.
- **Ghi chú dữ liệu QA:** (1) kho QA dùng `bin_mode=NONE` để tránh `BUG-815` (kho `bin_mode=SIMPLE` tái hiện riêng, giữ Open-Deferred); (2) `EMP-S14-014` được thêm để test SoD duyệt báo giá q4; (3) `WH-S14-HN/HCM` cũ đã đảo phiếu nhập bằng `admin2` (SoD) trước khi chuyển sang kho QA; (4) số dòng danh sách tăng do fixture additive (Leads 58, Quotations 15, Orders 12, Contracts 6, Receivables 5, Tickets 7, Email logs 25) — mọi so sánh trong TR dùng số đo thật tại thời điểm chạy; (5) 7 dòng outbox `doctpl.email.sent` và 42 dòng `doctpl.output.issued` lịch sử vẫn `source_module='core'` (không backfill theo `TASK-816`); các dòng mới sau rebuild có `source_module='document-template'`; (6) để kiểm replay idempotent, QA cập nhật tạm 1 dòng outbox của tenant QA (`status='PENDING'`, `attempts=0`, `processed_at=null`) rồi chờ relay drain lại — không đụng tenant khác.

## 1. Tóm tắt và verdict

**Verdict QA: `Fail` — chưa đủ điều kiện QA Pass/đóng Sprint (0 Critical; 1 High mới Finding A + `BUG-827` Medium Open + Finding B Medium đề xuất; AC 33 Pass / 1 Fail `AC-21`).** QA Retest vòng 3 theo `TASK-817` §4B (PR #185) trên baseline `origin/develop` `73cf7c4f` (cập nhật **1.2 → 1.3**):

- **`BUG-826` (High, IR-01) → `Verified`:** cả 6 endpoint audit áp data scope theo caller — `SALES_MANAGER` (TEAM), `BRANCH_MANAGER`/`AR_ACCOUNTANT` (BRANCH) chỉ thấy approvals/field-diffs/lineage/bundle/export trong scope (approvals 200 total 73 có HĐ HN/không HCM; diffs 200 total 545; filter ngoài scope `total=0`; `lineage`/`entityBundle` ngoài scope 404 `CRM_ENTITY_NOT_FOUND`; bundle unknown 404 fail-closed; export toàn bộ 200 rowCount 626 lọc scope; export entity ngoài scope 200 header-only 0 dòng); `AUDITOR`/`CFO`/`CRM_ADMIN`/`admin`/`admin2` (ALL) giữ hành vi cũ (approvals 83, diffs 673, lineage/bundle ngoài scope 200, export 825 có HCM+HN); `TENANT_OWNER` (ALL) bổ sung 9/9 Pass trên `qa-s14-fb`; `SALES_REP` 403 ×6; token export chỉ issuer tải được (admin2/salesmgr/cfo/crmadmin → 404 `CRM_EXPORT_NOT_FOUND`, no-auth 401), Redis key actor-scoped TTL 900s, key cũ `tenant:token` không tồn tại, `Cache-Control: no-store` + `text/csv`; UI `BRANCH_MANAGER` audit diff 6 dòng/lineage/export CSV + `AUDITOR` HCM diff/export Pass, 0 `console.error` (r3-01…r3-05); `CrmAuditApiIntegrationTest` 5/5.
- **`BUG-827` (Medium, IR-02) → `Open` (đạt một phần):** `IamDirectoryPortImpl.listUsersByRole` chạy thật trên backend + PostgreSQL (SQL đối chiếu khớp 5 role, tenant-scoped + active); 8/8 workflow gán đúng role holder (không còn admin/admin2; owner không manager vẫn gán branchmgr); fallback tenant `qa-s14-fb` assignees chỉ `TENANT_ADMIN`+`TENANT_OWNER` (loại CFO inactive + CFO tenant QA), owner duyệt workflow API 200 → contract `ACTIVE`; 4/8 workflow role holder duyệt được qua HTTP/UI: `DISCOUNT_APPROVAL` (salesmgr 200 `APPROVED`, UI desktop + mobile `390×844`), `CONTRACT_APPROVAL` (cfo 200 `ACTIVE`), `RMA_APPROVAL` (branchmgr 200 `APPROVED_WAIT_INVENTORY`), `PAYMENT_REVERSAL` (cfo 200 `REVERSED`). **Chưa đạt:** 3/8 workflow `CREDIT_OVERRIDE`, `CREDIT_LIMIT_CHANGE` (CFO) và `CUSTOMER_MERGE` (CRM_ADMIN) không có đường duyệt HTTP/UI → **Finding A**; UI drawer Hợp đồng/RMA báo "Chưa có công việc phê duyệt đang chờ…" → **Finding B**.
- **Finding A (mới, đề xuất High — PM đã cấp `BUG-828`):** sau fix IR-02, role holder là assignee nhưng 6 vai trò nghiệp vụ không có `workflow:task:action` (chỉ admin/admin2), CRM không có endpoint approval-action cho `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`, `admin`/`admin2` không còn là assignee (403 `WORKFLOW_TASK_NOT_ASSIGNEE`) → không actor nào duyệt được task qua HTTP/UI (role holder 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; UI đơn `SO-00019` `approveButtons=0`). Trên 1.2 admin/admin2 duyệt được qua workflow API → **hồi quy quy trình duyệt**; 3 API check Fail (`wf.credit-override.cfo-approves-http`, `wf.credit-limit.cfo-approves-http`, `wf.merge.crmadmin-approves-http`), ảnh `r3-20`.
- **Finding B (mới, đề xuất Medium — PM đã cấp `BUG-829`):** `ContractDetailDto`/`SalesReturnDetailDto` thiếu `approval_task_id` (Quotation có) → drawer Hợp đồng/RMA hiển thị panel "Chưa có công việc phê duyệt đang chờ…" thay vì nút Duyệt/Từ chối (`submitBtn=0`), dù API duyệt 200; 2 browser check Fail (`R2.cfo.contract.ui-approval-available`, `R2.branchmgr.rma.ui-approval-available`), ảnh `r3-07`, `r3-10`.
- **Quan sát C:** `OWNER_REASSIGN` không có trigger HTTP — reassign endpoint thực hiện trực tiếp 200 `CRM_ACCOUNT_REASSIGNED`; workflow chỉ mở qua test nội bộ.
- **Regression:** login 11 user 11/11 200 + permission matrix đúng; admin Leads 63 dòng/1 `<h1>`/footer visible/overflow 0/0 raw key; Customer 360 4 KPI + 5 rổ; auditor Leads 63 dòng readonly; mobile `390×844` Leads 63 dòng/overflow 0/touch 182-0 bad; 0 `console.error` toàn bộ browser checks; `settings` restore + main CRM API + audit ALL cũ + salesmgr duyệt cũ Pass. Hành vi `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE` khi đã có role holder là thay đổi có chủ đích theo `TASK-817` (fallback chỉ khi không có role holder).
- **Backend độc lập PostgreSQL 16 + Redis 7 thật (DB/Redis QA4 riêng mới):** **148/148 test — 0 Fail/Error/Skipped** (CRM 23 class/**83** test trên `openerp_test_s14_qa4_crm` + Redis `/3`, `-Duser.timezone=UTC`; inventory 5; doctpl 9; form 5; workflow 8; notification 5; boundary+registry 12; foundation 4; UnifiedSchemaRls 11; Core event 6 trên `openerp_test_s14_qa4_core` + Redis `/8`). `CrmWorkflowRoleUsersIntegrationTest` 3/3 Pass nhưng duyệt qua `workflowPort.act` + handler trực tiếp (không qua REST/CRM approval-action) nên không phát hiện Finding A.
- **Static/served==local:** **58/58 Pass** — served == Docker image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 module `main.js` + 11 styles + crm i18n; token `c7c511cb9cb9192e`; 1 `Cache-Control`; no-cache/immutable; 404 module không SPA; old-cache/revalidate Pass; md5 bundle giống hệt 1.2.
- **Evidence:** **20 ảnh nghiệm thu mới 100%** trong `08_testing/evidence/qa-2026-12-23-r3/` (20/20 md5 duy nhất; cross-dir md5 overlap **0** với 5081 ảnh PNG docs khác), nhúng đủ trong file này (§4.15 Hình 81–100).
- **AC: 33 Pass / 1 Fail (`AC-21`) / 0 Blocked / 0 Not Run.** 3 flow retest: R-01 Pass, R-02 Fail, R-03 Pass.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow E2E retest vòng 3 | 3 (R-01…R-03) |
| Pass / Fail / Blocked / Not Run (flow r3) | 2 / 1 / 0 / 0 (`R-02` Fail) |
| Flow lịch sử F-01…F-10 (1.2) | 10 Pass — không chạy lại ở r3 (bundle web served md5 giống hệt 1.2; backend full suite phủ hồi quy) |
| AC Pass / Fail / Blocked / Not Run | 33 / 1 / 0 / 0 (`AC-21` Fail) |
| Critical / High mở | 0 / **1** (Finding A = `BUG-828` — PM đã cấp ID; Dev fix `TASK-818` chờ QA retest 1.4+) |
| Medium / Low mở | `BUG-827` Open + Finding B (= `BUG-829`, PM đã cấp ID) + `BUG-815` Open-Deferred; Low: 0 |
| Backend tests (PostgreSQL + Redis thật) | **148/148 Pass** (CRM 83 + inventory 5 + doctpl 9 + form 5 + workflow 8 + notification 5 + boundary/registry 12 + foundation 4 + UnifiedSchemaRls 11 + Core event 6); 0 H2/mock |
| API checks | 140/143 Pass (3 Fail = Finding A) + bổ sung `TENANT_OWNER` 9/9 |
| Static cache / served==local | 58/58 Pass |
| Browser Dual-Mode | r3: 38/40 Pass (2 Fail = Finding B), 0 `console.error`, 20 ảnh; desktop `1440×1000` + mobile `390×844`; regression UI 5/5 |
| Ảnh nghiệm thu | 20 ảnh mới 100% trong `08_testing/evidence/qa-2026-12-23-r3/` (20/20 md5 duy nhất; cross-dir md5 overlap 0), nhúng đủ trong TR |
| Baseline/build đã kiểm | `origin/develop` `73cf7c4f` (PR #185); image backend `2cd240a16994`, web `89e4e732e2b6`; token `c7c511cb9cb9192e` |

## 2. Phạm vi và truy vết AC

> **Phạm vi cập nhật 1.3:** PR #185 (`TASK-817`) chỉ sửa backend `CrmAuditQueryService`/`CrmContextSupport`/`IamDirectoryPortImpl` + test; bundle web served có md5 giống hệt 1.2 (static 58/58). Do đó các AC không ghi chú r3 giữ kết quả 1.2 (bằng chứng 1.2 trong §4), được phủ hồi quy bởi backend full suite §6.1 + regression R-03; các AC có thay đổi/ghi chú r3: `AC-01`, `AC-08`, `AC-10`, `AC-12`, `AC-14`, `AC-20`, `AC-21`, `AC-33`.

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 | Multi-tenant & Data Scope | `CrmRlsIntegrationTest` 6/6, `UnifiedSchemaRlsTest` 11/11, `CrmOwnDataScopeIntegrationTest` 2/2, `CrmAuditApiIntegrationTest` 5/5; API scope 11 user/9 role (OWN salesrep/telesales/CS, TEAM, BRANCH, ALL); **r3 audit scope (`BUG-826` Verified):** 3 role scoped (`SALES_MANAGER` TEAM, `BRANCH_MANAGER`/`AR_ACCOUNTANT` BRANCH) × 11 check lọc scope + ngoài scope 404 `CRM_ENTITY_NOT_FOUND`/0 dòng; 5 role ALL × 7 check giữ hành vi cũ; `SALES_REP` 403 ×6; token export issuer-only + Redis actor-scoped TTL 900s; UI F8 salesrep/CS + r3 `BRANCH_MANAGER`/`AUDITOR` audit drawer + export | **Pass** | `results-api.json` `scope.*` 15/15 + `audit.*` (r3); `f24`, `f24b`; `r3-01`–`r3-05`; log `02-crm-suite`, `10-unified-schema-rls` |
| AC-02 | Ranh giới & Entity Registry | `ModuleBoundaryArchitectureTest` 6/6, `ModuleRegistryTest` 6/6, `ModuleFoundationIntegrationTest` 4/4, manifest 11 module | **Pass** | Log `08-boundary-registry`, `09-foundation`; static `served.module.crm.main.js` |
| AC-03 | Lead & Duplicate Guard | `CrmLeadApiIntegrationTest` 8/8; F-01 leads (58 dòng), filter referrer, context menu 9 mục | **Pass** | Log `02-crm-suite`; `f01`, `f02`, `f03` |
| AC-04 | Convert Lead 3-trong-1 | `CrmLeadApiIntegrationTest` (convert 3-trong-1), seed `convertedLead2`, F-01 Customer 360 | **Pass** | Log `02-crm-suite`; `f05` |
| AC-05 | Customer 360 & Contacts | `CrmAccountApiIntegrationTest` 7/7; F-01 nested route + tab URL `/orders`, `/debt`, 4 KPI, 5 rổ tuổi nợ dịch đúng + 5 ID duy nhất | **Pass** | Log `02-crm-suite`; `f05`, `f06`; `F1.customer360.ar-buckets` |
| AC-06 | Pipeline Kanban & Guardrails | `CrmOpportunityApiIntegrationTest` 2/2; F-02 Kanban `?view=kanban`, stage filter `?stage=…&view=table` | **Pass** | Log `02-crm-suite`; `f07`–`f10` |
| AC-07 | Bảng giá & Báo giá Versioning | `CrmQuotationApiIntegrationTest` 3/3; F-03 quotations (15 dòng), drawer q2, banner immutable `border-accent/40` | **Pass** | Log `02-crm-suite`; `f11`, `f12`, `f12b` |
| AC-08 | Duyệt Chiết khấu `workflow` | `CrmQuotationApiIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5; SoD API: maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED`; owner≠creator 403, approver khác 200; **r3:** `DISCOUNT_APPROVAL` gán `SALES_MANAGER` (role holder), maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED` qua CRM approval-action; UI drawer duyệt được desktop + mobile `390×844` (overflow 0, 1 `<h1>`, touch 92/0 bad) | **Pass** | Log `02-crm-suite`; API `sod.*` 18/18 + `wf.discount.*`; `f12`; `r3-12`–`r3-15` |
| AC-09 | Sales Order & Kho (`inventory`) | `CrmSalesOrderApiIntegrationTest` 3/3, `InventoryInProcessApiIntegrationTest` 5/5; SO1 DELIVERED, reserve/delivery, 422 `CRM_ORDER_INSUFFICIENT_STOCK`; merge SO DELIVERED qua kho `WH-QA-HCM` | **Pass** (ghi chú **BUG-815** Medium Open — Deferred theo PM decision; workaround `bin_mode=NONE`) | Log `02-crm-suite`, `03-inventory-inprocess`; `f13`, `f14`; API `sod.merge.*` |
| AC-10 | Hạn mức Công nợ & Concurrency | `CrmCreditConcurrencyIntegrationTest` 1/1; credit 422 `CRM_CREDIT_LIMIT_EXCEEDED`; **r3:** đơn vượt hạn mức `SO-00019` và yêu cầu tăng hạn mức tạo `PENDING_APPROVAL` + gán CFO, nhưng không có đường duyệt HTTP/UI cho role holder (Finding A — ghi tại AC-21; concurrency vẫn 1/1 Pass) | **Pass** (concurrency; ghi chú Finding A/AC-21) | Log `02-crm-suite`; seed `ordersExtra.credit*`; `r3-20`; `results-api.json` `fixture.credit-*` |
| AC-11 | Hủy Đơn Nhả Giữ Hàng | `CrmSalesOrderApiIntegrationTest` 3/3; cancel `CANCELLED`, backorder không giữ ảo | **Pass** | Log `02-crm-suite`; F-03 backorder row `SO-00004` |
| AC-12 | Hợp đồng & Milestones | `CrmContractArApiIntegrationTest` 2/2, `CrmNotificationEventHandlerIntegrationTest` 5/5; F-04 2 milestone/1 order; **r3:** `CONTRACT_APPROVAL` gán `CFO` (admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`), CFO duyệt 200 `ACTIVE` qua CRM approval-action; UI drawer Hợp đồng báo chưa có công việc phê duyệt (Finding B) | **Pass** (ghi chú Finding B — UI duyệt Hợp đồng) | Log `02-crm-suite`, `07-notification-contracts`; `f15`; `r3-06`–`r3-08` |
| AC-13 | Phiếu Thu, AR Ledger & Tuổi nợ | `CrmContractArApiIntegrationTest` 2/2, `CrmAppendOnlyIntegrationTest` 3/3; F-04 aging 5 rổ, outstanding 2.500.000 | **Pass** | Log `02-crm-suite`; `f16` |
| AC-14 | Đổi / Trả Hàng (`RMA`) Khép Kín | `CrmRmaApiIntegrationTest` 2/2, `CrmOutboxIdempotencyIntegrationTest` 4/4; RMA1 PENDING_APPROVAL, `RETURN_IN`; **r3:** `RMA_APPROVAL` gán `BRANCH_MANAGER` (owner không manager vẫn gán), branchmgr duyệt 200 `APPROVED_WAIT_INVENTORY` qua CRM approval-action; UI drawer RMA báo chưa có công việc phê duyệt (Finding B) | **Pass** (ghi chú Finding B — UI duyệt RMA) | Log `02-crm-suite`; `f17`, `f18`; `r3-09`–`r3-11` |
| AC-15 | Ticket `SLA` & Tạm Dừng | `CrmTicketApiIntegrationTest` 2/2; F-06 SLA summary + CSAT section | **Pass** | Log `02-crm-suite`; `f19`, `f20`, `f20b` |
| AC-16 | Báo cáo & Thống kê | `CrmReportApiIntegrationTest` 1/1; F-10 reports 6 metric node | **Pass** | Log `02-crm-suite`; `f29` |
| AC-17 | API Contract & Code Quality | `CrmApiContractIntegrationTest` 6/6; API contract checks 5/5 (envelope, error 404 + errors/timestamp, page-size 400, enum 400, no-auth 401) | **Pass** | Log `02-crm-suite`; API `contract.*` |
| AC-18 | Data View, Sticky Table & Context Menu | F-10 default 100/20-50-100-200, sticky header, ẩn/hiện cột + reset, sort/size URL, context menu 9 item; viewport matrix **169/169**: `390×844` `?filters=1` toolbar 169px tự cuộn, vùng cuộn **206px**, cuộn tới dòng cuối OK, footer **725–835 ≤ 844**, touch 172/0 bad; `840×700` toggle hiển thị, toolbar thu gọn, vùng cuộn **467px** mặc định / **406px** filters-open, footer 645–687; `911×433` 200/139, `840×560` 327/266, `1366×768` 304, `1440×1000` 536; mọi viewport footer trong viewport, chỉ content cuộn, overflow 0 | **Pass** | `vp.390x844.filters-open.*`, `vp.840x700.*`, `probe-840x700-leads.png`, `probe-390x844-filters-open.png`, `vp-390x844-filters-open.png`, `vp-840x700-leads-filters-open.png`, `f02`, `f30`, `f31`; **`BUG-823`, `BUG-822` Verified** |
| AC-19 | Anti-Modal, Route-State, i18n & Zero-Emoji | Nested route/drawer URL/F5/Back/Forward đạt; 0 emoji; 0 `.spec.ts`; shared component; scan 22 màn 0 raw key; host + crm i18n parity (5028/5028, 6614/6614) | **Pass** | `results-id-scan.json`; `results-browser-routes.json`; `F10.last-screen.rawkeys` |
| AC-20 | Kiểm thử Thực dụng & Dual-Mode QA | **r3:** backend **148/148** Pass trên PG/Redis thật (CRM 83 gồm `CrmAuditApiIntegrationTest` 5/5 + `CrmWorkflowRoleUsersIntegrationTest` 3/3); API 140/143 (3 Fail = Finding A) + `TENANT_OWNER` 9/9; browser 38/40 (2 Fail = Finding B), 0 `console.error`, desktop `1440×1000` + mobile `390×844` overflow 0/touch ≥40; static 58/58; **20 ảnh mới unique** (cross-dir overlap 0); 1 TR; served==local; regression R-03 Pass | **Pass** (quy trình/evidence đạt; Finding A/B ghi tại AC-21) | `results-api.json`, `results-browser-r3.json`, `results-extra-owner.json`, `static-check-results-v2.json`; §6 |
| AC-21 | Phê duyệt `SoD` & Lưu vết 4 Tầng | `CrmAuditApiIntegrationTest` 5/5, `CrmRolePermissionIntegrationTest` 5/5, `CrmSodGuardIntegrationTest` 5/5; SoD 403 `SOD_VIOLATION` (quotation/contract/merge/reassign); audit scope 4 tầng + audit drawer diff + lineage Pass (`BUG-826` Verified); **r3 role-based DOA (`BUG-827` Open):** 8/8 workflow gán đúng role holder, fallback `TENANT_ADMIN`+`TENANT_OWNER` đúng, 4/8 workflow duyệt được (`DISCOUNT_APPROVAL` salesmgr, `CONTRACT_APPROVAL`/`PAYMENT_REVERSAL` cfo, `RMA_APPROVAL` branchmgr); **3/8 workflow `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` không actor nào duyệt được qua HTTP/UI (Finding A — đề xuất High)**; UI duyệt Hợp đồng/RMA không khả dụng (Finding B) | **Fail** | Log `02-crm-suite`; API `sod.*` 18/18 + `audit.*` r3 Pass + 3 Fail `wf.*-approves-http`; browser 2 Fail `R2.*.ui-approval-available`; `r3-06`–`r3-14`, `r3-20` |
| AC-22 | Tích hợp Dynamic Form Builder | `CrmFormIntegrationTest` 2/2, `FormDefinitionQueryContractsIntegrationTest` 5/5; schema TENANT/BRANCH + system locked + snapshot; UI 7 drawer form động, schema `CRM_*` 200, 0 console.error | **Pass** | API `form.*`; `F1..F6.drawer-form-schema`; `F10.form-schema.all-200-CRM`; `f12b` |
| AC-23 | Kết xuất Báo giá, Hợp đồng, `VietQR` & Email | PDF 4 loại 200 + watermark + glyph dấu 11/11 + DejaVuSans Type0; signed URL 200; lỗi 401/403/404; 410 expired Pass; email drawer 200 + history + email row 22; gửi email mới qua drawer ghi outbox `doctpl.email.sent` `source_module='document-template'` → `crm_processed_events` + `crm_email_logs` + activity `EMAIL`/`EMAIL_SENT` trong API + Customer 360 Activity Timeline, replay idempotent; `doctpl.output.issued` render mới ghi document link + processed event; drawer không tự chọn/không hiển thị UUID, default/`templateId`/mã `QA_BAO_GIA` đều 200, 0 `console.error` | **Pass** | API `document.*` 25/25, `signed.*` 6/6, `email.*` 7/7, `render.*` 2/2; probe-824 15/15, probe-825 10/10; `f28`, `f33`–`f35`, `bug824-r2-*`, `bug825-r2-*`, `pdf-*-page1.png`; **`BUG-824`, `BUG-825` Verified**; ghi chú DOCX/HTML/VietQR visual — §8 |
| AC-24 | Module #11 in-process & Lifecycle | `ModuleRegistryTest` 6/6 (11 module, 183 permission/63 `crm:*`), boundary 6/6, foundation 4/4; toggle off → 403 `MODULE_DISABLED_FOR_TENANT` (leads/overview), manifest/menu ẩn, UI báo module tắt; bật lại dữ liệu còn (API total 58; UI rows 58) | **Pass** | API `module.*` 9/9; `module-toggle-ui.mjs` 8/8; log `08`, `09`; `module-toggle-*.png` |
| AC-25 | Direct Sales Path (Q1) & Pre-order/Backorder (Q5) | Seed direct opp/quote/SO, Q1 audit; backorder `CONFIRMED_BACKORDER` không reserve; thiếu hàng 422 + alternatives; cancel release | **Pass** | Log `02-crm-suite`; F-02/F-03; `f13` |
| AC-26 | RMA Variants (Credit Note / Refund / Exchange / Restocking Fee) | `CrmRmaApiIntegrationTest` 2/2; RMA-00001/2/3 đủ 3 hình thức; state machine; `RETURN_IN` | **Pass** | Log `02-crm-suite`; `f17`, `f18` |
| AC-27 | CSAT Sau Đóng Ticket | `CrmTicketApiIntegrationTest` 2/2; F-06 CSAT section; tắt CSAT theo tenant | **Pass** | Log `02-crm-suite`; `f20b` |
| AC-28 | Tenant Configuration (US-24) | `CrmSettingsApiIntegrationTest` 5/5; API settings 9/9: 422 `CRM_SETTINGS_INVALID`, 403 salesrep, crmadmin cập nhật (lead_sla_hours=48, pct=20), audit 472, restore | **Pass** | Log `02-crm-suite`; API `settings.*`; `f23`, `f26` |
| AC-29 | Context Continuity & Minimal Actions | Key/scope/212 byte/whitelist/no PII/URL-first/3 records giảm 100%/isolation Pass; forget xóa URL + `context` + `filters.branch_id`, màn sau không tái áp dụng; branch/pipeline không hợp lệ bị bỏ qua im lặng, 0 request sai, memory dọn sạch | **Pass** | `results-browser-routes.json` `ctx.*`; §4.12 |
| AC-30 | Screen Header, Info Copy, Filter/Toolbar & Form/Drawer | 1 `<h1>`/màn (0 màn lỗi/22 màn scan), control desktop 32/40, drawer footer không che field cuối, validation 1 nơi, 0 raw key/emoji/console.error | **Pass** | `results-id-scan.json`; `results-browser-viewports.json`; `f05`, `vp-*` |
| AC-31 | URL-Driven State & Route Alias | 4 root/alias hydrate `/settings/apps/crm/home` replace, **overview=1**, push=0, không loop; `/apps/crm/settings` → `/settings/apps/crm/settings` replace=1; F5/Back/Forward đạt; deep link thắng bộ nhớ | **Pass** | `results-browser-routes.json` `route.*`; §4.12 |
| AC-32 | Stable Element ID | 22 màn/**9076 ID** (7646 `crm-*`), 0 ID trùng, 0 raw key, 5 bucket ID duy nhất; quan sát snake_case cột/UUID cell (§8) | **Pass** | `results-id-scan.json`; `F1.customer360.ar-buckets` |
| AC-33 | Static Cache, Build-Token & Served==Local | **r3:** `static-check-v3.mjs` 58/58 Pass — served==image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 `main.js` + 11 styles + crm i18n; token `c7c511cb9cb9192e`; 1 `Cache-Control`; no-cache/immutable; 404 module không SPA; old-cache/revalidate Pass; fresh + warm + persistent đo ở 1.2 (bundle md5 giống hệt) | **Pass** | `static-check-results-v2.json` (r3); `cache-fresh-home.png`, `cache-warm-activities.png`, `cache-persistent-contacts.png` (1.2); §6.3 |
| AC-34 | Referral — Lưu Người Giới Thiệu | API 14/14 (4 loại, inactive/not-found, missing name, invalid type, none shape, self-ref 422, out-of-scope 403, no commission endpoint/field, fallback `Đỗ Văn Sơn` inactive); audit diff referrer | **Pass** | API `referral.*`; `f03`, `f04`; log `02-crm-suite` |

Chỉ ghi `Pass` khi có baseline, actual/expected và ảnh/log tương ứng. `Not Run`/`Blocked` không thay `Pass`.

## 3. Môi trường, baseline và dữ liệu

- **Baseline:** nhánh `develop`, HEAD `73cf7c4f0e7366d596a5e3383f64d5c10c59239c` (merge PR #185 — `TASK-817`: `BUG-826`/`BUG-827`; commit trước `36174b20`), working tree sạch trước khi chạy (chỉ thêm thư mục evidence r3 untracked; không commit/push trong phiên QA).
- **Image/container:** rebuild/redeploy từ baseline `73cf7c4f` lúc 2026-12-23 10:35:42 +07 (backend) / 10:38:43 +07 (web): `openerp/openerp-backend:sme-local` `2cd240a16994f9bab970ae3cd58a1efd3d07f27ad6afcc6ab8781ca14e271783`, `openerp/openerp-web:sme-local` `89e4e732e2b67cff90fb4d97c2603a5cc3693600720b44997db6d090c290e64a`; `docker compose up -d --no-deps backend web` giữ nguyên PostgreSQL/Redis/volume (`openerp-pgdata`, `openerp-storage`); container start 10:39:46 / 10:40:08 +07, 4 container `Up … (healthy)`; PostgreSQL/Redis uptime 38h (không reset, không `down -v`).
- **Schema/migration:** Flyway trên `openerp`: `12.14.0 crm module schema` success=`t`, `12.15.0 crm module seed` success=`t`; 41 bảng `crm_*`; tenant QA có 11 dòng `tenant_modules` ACTIVE; tenant `qa-s14-fb` thêm bởi fixture r3. Không có migration mới ở lượt retest vòng 3 (PR #185 chỉ sửa Java + test).
- **Hạ tầng thật:** PostgreSQL 16-alpine + Redis 7.2-alpine (16 DB index 0–15). Backend test dùng DB/Redis riêng của lượt retest vòng 3: `openerp_test_s14_qa4_crm` (CRM, Redis DB 3) + `openerp_test_s14_qa4_append`/`_qa4_backfill`/`_qa4_rls`; `openerp_test_s14_qa4_inv` (inventory, Redis DB 8); `openerp_test_s14_qa4_be` (foundation, Redis DB 3 — chạy sau CRM); `openerp_test_s14_qa4_core` (Core event, Redis DB 8 — chạy sau inventory); 4 harness hợp đồng `openerp_test_s14_807_doctpl/_form/_workflow/_notification` (hardcode trong test, recreate — deviation ghi §6.1); `UnifiedSchemaRlsTest` tự tạo/drop DB riêng. **Không đụng** các DB protected (`openerp_test_s13_r4`, `_804`, `_805_*`, `_808`, `_809`, `_812_*`, `_814_*`, `_815_*`, `_816_*`, `_817_*`, `_qa_*`, `_qa2_*`, `_qa3_*`): `PG_VERSION` của các DB này sau chạy đều cũ hơn 2026-12-23 03:40 UTC (không drop/migrate lại), trừ 4 harness `_807_*` hardcode bị recreate 04:44–04:52 UTC (`.tmp/qa-s14-r3/logs/pgversion-check.txt`); snapshot mtime thư mục `base/<oid>` trước/sau (`00-protected-dbs-before.txt`/`-after.txt`) có đổi ở vài DB do container PostgreSQL dùng chung với tiến trình khác trong lúc chạy (ví dụ `openerp_test_s14_818_*` tạo 04:56–05:04 UTC), không phải lệnh QA. Không dùng H2/mock DB.
- **Dữ liệu:** seed additive tenant `qa-s14-crm` (§0.3); retest vòng 3 chỉ bổ sung fixture additive + tenant fallback `qa-s14-fb`; không sửa/xóa tenant khác, không reset volume.
- **Công cụ:** Playwright chromium (headless) qua `e2e/node_modules/playwright`, script QA tạm `.tmp/qa-s14-r3/{api-r3.mjs,browser-r3.mjs,static-check-v3.mjs,backend-r3.sh,pwlib.mjs,lib.mjs}`; kết quả thô `.tmp/qa-s14-r3/results-api.json`, `results-browser-r3.json`, `static-check-results-v2.json`; log `.tmp/qa-s14-r3/logs/`; selector theo `#id` (UI/UX Mục 8); `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` kiểm tài liệu.
- **Giới hạn môi trường:** (1) Redis 7 chỉ 16 DB (0–15) → dùng `/3` CRM + foundation (tuần tự), `/8` inventory + Core (tuần tự); 4 contract harness dùng `/9`, `/12`, `/11`, `/10` (hardcode); không flush DB nào; (2) không có SMTP/Mailpit thật — mail mock (`OPENERP_MAIL_MOCK=true`); (3) `CrmTestEnv` (CRM) recreate `openerp_test_s14_qa4_crm` mỗi lần chạy; 4 contract harness recreate `_807_*` (hardcode, không có property override); (4) `-Duser.timezone=UTC` dùng cho CRM suite + Core event để tránh flake múi giờ; (5) `listUsersByRole` được kiểm chứng trên backend thật + PostgreSQL (SQL đối chiếu trực tiếp) thay vì chỉ stub như Dev; (6) host dist token `87d8c2df8df42cf7` khác image/served `c7c511cb9cb9192e` (deviation giải trình như 1.0–1.2; `hostOnlySelectors=80`, `imageOnlySelectors=0`; bundle md5 served giống hệt 1.2).

## 4. Kiểm thử theo luồng sử dụng

> **Lịch sử 1.2:** các flow F-01…F-10, 4.11 viewport, 4.12 route/cache, 4.13 regression 10 module, 4.14 module toggle bên dưới được chạy trên baseline 1.2 (`9bf01cbb` + working tree, image `d5e1542ae1a9`/`8b7d34223576`, token `c7c511cb9cb9192e`) — giữ nguyên làm bằng chứng lịch sử; bundle web baseline 1.3 có md5 served giống hệt 1.2 (static 58/58). **Lượt retest vòng 3 (baseline `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6`) chạy 3 flow R-01…R-03 tại §4.15**, kèm regression smoke trong R-03; không chạy lại toàn bộ F-01…F-10, 4.11–4.14 (backend full suite ở §6.1 phủ hồi quy).
>
> Script 1.2: `browser-flows.mjs`, `browser-viewports.mjs`, `browser-routes.mjs`, `api-retest.mjs`, `scan-ids.mjs`, `module-toggle-ui.mjs`, `smoke-old-modules.mjs`, `probe-824.mjs`, `probe-825.mjs`, `probe-822.mjs`, `recapture-dups.mjs`, `recapture-mobile2.mjs` (`.tmp/qa-s14-r2/`).

### F-01 — Lead → Customer 360 → Referral (EC-13)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` (`qa-s14-admin`) / Quản lý Lead, xem Customer 360, kiểm Referral 4 loại + fallback + validate |
| Tiền điều kiện | Lead additive (58 dòng tại thời điểm chạy), Account `ACC-S14-001` có HĐ/SO/phiếu thu, referrer inactive `Đỗ Văn Sơn`, 4 user role khác đã đăng nhập |
| AC liên quan | AC-03, AC-04, AC-05, AC-19, AC-30, AC-32, AC-34 |
| Kết quả | **Pass** (0 `console.error`, 0 raw key, 0 emoji) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/settings/apps/crm/leads` | Bảng đầy đủ, 1 `<h1>` `Khách hàng tiềm năng` (`#crm-lead-header-title`), footer `#crm-lead-list-footer` trong viewport, overflow 0, 0 raw key/emoji | `rows=58`, `h1=1`, footer 929–987 ≤ 1000, `overflowPx=0`, `raw=[]`, `emoji=[]` | Pass |
| 2 | Chuột phải dòng Lead | Context menu `#crm-lead-context-menu` đủ mục, đóng bằng Esc/click ngoài | 9 item có `id`; ảnh `f02` | Pass |
| 3 | Lọc `?referrer_type=EMPLOYEE` | Danh sách lọc theo referrer, badge "Không còn hiệu lực" cho referrer inactive | 10 dòng, 1 badge inactive; URL giữ filter | Pass |
| 4 | Mở drawer lead `?drawer=lead&id=cbca1e3a…` rồi Esc | Drawer URL-driven, form động `CRM_LEAD` render, phần Người giới thiệu hiển thị tên + trạng thái; Esc đóng và trả URL | URL `…?referrer_type=EMPLOYEE&drawer=lead&id=…`; schema `CRM_LEAD` 200; "Đỗ Văn Sơn - Không còn hiệu lực"; Esc → URL bỏ `drawer`/`id` | Pass |
| 5 | Mở Customer 360 `/settings/apps/crm/customers/026e299b…/overview`, đổi tab Đơn hàng/Công nợ | Nested route, 1 `<h1>` `Hồ sơ khách hàng`, 4 KPI, 5 rổ tuổi nợ dịch đúng + 5 ID duy nhất, tab URL `/orders`, `/debt` | `h1=1`, `kpis=4`, 5 bucket ID `crm-customer-detail-ar-bucket-current/-days_1_30/-days_31_60/-days_61_90/-over_90`, 0 raw key; URL `/orders` và `/debt` đúng | Pass |
| 6 | Referral EC-13 qua API (14 check) | `EMPLOYEE`/`CUSTOMER`/`OTHER` hợp lệ 200; inactive/not-found/missing-name/invalid-type/none-shape 400 `CRM_REFERRER_INVALID`; self-ref 422; out-of-scope 403; không endpoint/công thức hoa hồng; fallback | 14/14 Pass; `referral.no-commission-endpoint` 404 `NOT_FOUND`; `referral.fallback.inactive-referrer` display `Đỗ Văn Sơn active=false` | Pass |

**Bằng chứng**

![Hình 1 — F-01 — Danh sách Lead admin 58 dòng, 1 h1, footer trong viewport, 0 raw key](evidence/qa-2026-12-23-r2/f01-leads-list-admin.png)

*Hình 1 — F-01 — `#crm-lead-list-root` admin: 58 bản ghi (additive), footer 929–987 trong viewport 1000; sidebar không raw key.*

![Hình 2 — F-01 — Context menu chuột phải trên dòng Lead (9 mục)](evidence/qa-2026-12-23-r2/f02-lead-context-menu.png)

*Hình 2 — F-01 — Context menu `#crm-lead-context-menu` 9 mục có `id`, không tràn viewport.*

![Hình 3 — F-01 — Lọc Lead theo referrer EMPLOYEE, badge Không còn hiệu lực](evidence/qa-2026-12-23-r2/f03-leads-referrer-filter.png)

*Hình 3 — F-01 — `?referrer_type=EMPLOYEE`: 10 dòng, badge "Không còn hiệu lực" cho referrer inactive.*

![Hình 4 — F-01 — Drawer Lead với Referral fallback Đỗ Văn Sơn (Không còn hiệu lực) và form động](evidence/qa-2026-12-23-r2/f04-lead-drawer-referrer-fallback.png)

*Hình 4 — F-01 — Drawer `?drawer=lead&id=…`: form động `CRM_LEAD` render (schema 200) và section Người giới thiệu fallback.*

![Hình 5 — F-01 — Customer 360 overview: 4 KPI, 5 rổ tuổi nợ dịch đúng, ID duy nhất](evidence/qa-2026-12-23-r2/f05-customer-360-overview.png)

*Hình 5 — F-01 — Customer 360 `/customers/026e299b…/overview`: 1 `<h1>` "Hồ sơ khách hàng", 4 KPI; 5 rổ công nợ nhãn tiếng Việt, 5 ID duy nhất.*

![Hình 6 — F-01 — Customer 360 tab Đơn hàng đồng bộ URL /orders](evidence/qa-2026-12-23-r2/f06-customer-360-orders-tab.png)

*Hình 6 — F-01 — Tab Đơn hàng của Customer 360: URL `/customers/026e299b…/orders`.*

### F-02 — Direct Sales Path (Q1) & Pipeline

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Tạo trực tiếp cơ hội cho khách hiện hữu, chuyển Kanban/Table có URL state |
| Tiền điều kiện | Pipeline `QA_SALES` (OPEN/NEGOTIATION/WON/LOST), 3 cơ hội `direct`/`neg`/`converted` |
| AC liên quan | AC-06, AC-19, AC-25, AC-31 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/settings/apps/crm/opportunities` | Bảng 3 cơ hội, 1 `<h1>` | `rows=3` | Pass |
| 2 | Bấm `#crm-opportunity-view-toggle-kanban` | Board `#crm-opportunity-board` hiển thị, URL `?view=kanban` | `board=true`, URL `…/opportunities?view=kanban` | Pass |
| 3 | Chuyển Table + lọc `?stage=59cf9c64…` | Bảng lọc theo stage, URL giữ `stage` + `view=table` | `rows=1`, URL `?stage=59cf9c64…&view=table` | Pass |
| 4 | Mở drawer `?drawer=opportunity&id=986aed7b…` | Drawer URL-driven hiển thị mã cơ hội + form động `CRM_OPPORTUNITY` | `code=OPP-00002`; schema `CRM_OPPORTUNITY` 200, form render; 0 console.error | Pass |

**Bằng chứng**

![Hình 7 — F-02 — Danh sách Cơ hội 3 bản ghi](evidence/qa-2026-12-23-r2/f07-opportunities-list.png)

*Hình 7 — F-02 — `/settings/apps/crm/opportunities` dạng bảng, 3 cơ hội.*

![Hình 8 — F-02 — Kanban Cơ hội với URL ?view=kanban](evidence/qa-2026-12-23-r2/f08-opportunity-kanban.png)

*Hình 8 — F-02 — Board Kanban `#crm-opportunity-board`, URL `?view=kanban`.*

![Hình 9 — F-02 — Lọc Cơ hội theo stage, URL ?stage=…&view=table](evidence/qa-2026-12-23-r2/f09-opportunity-stage-filter.png)

*Hình 9 — F-02 — Lọc stage NEGOTIATION: 1 dòng, URL 2 chiều.*

![Hình 10 — F-02 — Drawer Cơ hội OPP-00002](evidence/qa-2026-12-23-r2/f10-opportunity-drawer.png)

*Hình 10 — F-02 — Drawer `?drawer=opportunity&id=…`: mã `OPP-00002`, form động `CRM_OPPORTUNITY`.*

### F-03 — Price/Quotation → Sales Order (Q5)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` (maker) + `SALES_MANAGER`/`BRANCH_MANAGER`/`admin2` (approver) / Duyệt chiết khấu SoD, xác nhận SO giữ hàng thật, thiếu hàng chặn, backorder, cancel |
| Tiền điều kiện | Báo giá q2 PENDING_APPROVAL, q4 APPROVED, SoD quotation additive; SO1 DELIVERED, backorder `SO-00004`, cancel, thiếu hàng 422, merge SO DELIVERED; tồn kho thật `WH-QA-HN/HCM` |
| AC liên quan | AC-07, AC-08, AC-09, AC-10, AC-11, AC-21, AC-25 |
| Kết quả | **Pass** (ghi chú `BUG-815` Medium Open — Deferred; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/quotations` | Danh sách báo giá, 1 `<h1>` | `rows=15` (additive) | Pass |
| 2 | Drawer q2 `?drawer=quotation&id=622f1608…` + tab Phê duyệt | Dòng báo giá 1 dòng, panel "Chờ duyệt" + người phụ trách + nút Duyệt/Từ chối; banner immutable viền `border-accent/40`; form động `CRM_QUOTATION` | `lines=1`; panel "Trạng thái Chờ duyệt / Người phụ trách Nguyễn Văn An (EMP-S14-001) / Ý kiến duyệt Duyệt Từ chối"; banner `border-accent/40` computed `oklab(…/0.4)`; schema `CRM_QUOTATION` 200 | Pass |
| 3 | Mở `/orders` | Danh sách đơn, dòng backorder `SO-00004` hiển thị `CHỜ HÀNG` | `rows=12`; `backorderRow=SO-00004 … CHỜ HÀNG … 15.000.000 0 VND` | Pass |
| 4 | Drawer SO1 `?drawer=order&id=f8edac8a…` + tab Giữ hàng/Giao hàng | Tổng 2.000.000; 1 reservation, 1 delivery; form động `CRM_SALES_ORDER` | `grand=2.000.000`, `reservations=1`, `deliveries=1`, `reservationRows=1`, `deliveryRows=1`; schema `CRM_SALES_ORDER` 200 | Pass |
| 5 | API SoD + Q5 | Maker tự duyệt 403 `SOD_VIOLATION`; owner ≠ creator quotation/contract/merge 403 `SOD_VIOLATION`, reassign self 403; approver khác 200; thiếu hàng 422 kèm `alternatives`; backorder không giữ; cancel `CANCELLED`; vượt hạn mức 422 | `sod.*` 18/18: quotation owner 403 `QUOTATION_APPROVE`, contract owner 403 `CONTRACT_APPROVE`, merge owner 403 `ACCOUNT_MERGE`, reassign self 403 `ACCOUNT_REASSIGN`; `admin2` duyệt 200 `APPROVED`/`ACTIVE`; `ordersExtra.*` đúng | Pass |

**Bằng chứng**

![Hình 11 — F-03 — Danh sách Báo giá](evidence/qa-2026-12-23-r2/f11-quotations-list.png)

*Hình 11 — F-03 — `/settings/apps/crm/quotations`, 15 báo giá (additive).*

![Hình 12 — F-03 — Drawer Báo giá q2 chờ duyệt với panel phê duyệt](evidence/qa-2026-12-23-r2/f12-quotation-drawer-pending-approval.png)

*Hình 12 — F-03 — Drawer q2 `PENDING_APPROVAL`: tab Phê duyệt hiển thị panel duyệt và người phụ trách.*

![Hình 12b — F-03 — Drawer Báo giá: form động CRM_QUOTATION render (schema 200)](evidence/qa-2026-12-23-r2/f12b-quotation-drawer-form-schema.png)

*Hình 12b — F-03 — Drawer báo giá với form động `CRM_QUOTATION` (trường động từ form TENANT `qa-crm-quotation-tenant`).*

![Hình 13 — F-03 — Danh sách Đơn hàng gồm backorder SO-00004](evidence/qa-2026-12-23-r2/f13-orders-list.png)

*Hình 13 — F-03 — `/settings/apps/crm/orders`: 12 đơn, gồm `SO-00004` trạng thái chờ hàng.*

![Hình 14 — F-03 — Drawer đơn SO-00001 đã giao: tổng, giữ hàng, giao hàng](evidence/qa-2026-12-23-r2/f14-order-drawer-delivered.png)

*Hình 14 — F-03 — Drawer `SO-00001` DELIVERED: tổng 2.000.000, tab Giữ hàng 1 dòng, tab Giao hàng 1 dòng.*

### F-04 — Hợp đồng → AR → Aging

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Xem hợp đồng - milestones - đơn gắn kèm, công nợ và báo cáo tuổi nợ |
| Tiền điều kiện | HĐ `29aef3ca…` (2 milestone, gắn SO1), HĐ SoD additive, phiếu thu, receivable |
| AC liên quan | AC-12, AC-13 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/contracts` | Danh sách hợp đồng, 1 `<h1>` | `rows=6` (additive) | Pass |
| 2 | Drawer `?drawer=contract&id=29aef3ca…` + tab Milestones/Đơn hàng | 2 milestone, 1 đơn gắn kèm; form động `CRM_CONTRACT` | `milestoneRows=2`, `orderRows=1`; schema `CRM_CONTRACT` 200 | Pass |
| 3 | Mở `/receivables` | Aging 5 rổ đúng, outstanding | `rows=5`; aging `TRONG HẠN 2.500.000 {5} khách hàng`, 4 rổ còn lại 0, `outstanding=2.500.000` | Pass |

**Bằng chứng**

![Hình 15 — F-04 — Drawer Hợp đồng tab Milestones 2 đợt thanh toán](evidence/qa-2026-12-23-r2/f15-contract-drawer-milestones.png)

*Hình 15 — F-04 — Drawer hợp đồng `29aef3ca…`: tab Milestones 2 dòng, tab Đơn hàng 1 dòng, form động `CRM_CONTRACT`.*

![Hình 16 — F-04 — Màn Công nợ: báo cáo tuổi nợ 5 rổ, tổng dư nợ 2.500.000](evidence/qa-2026-12-23-r2/f16-receivables-aging.png)

*Hình 16 — F-04 — `/settings/apps/crm/receivables`: 5 dòng, aging 5 rổ, tổng outstanding 2.500.000.*

### F-05 — RMA khép kín

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Kiểm RMA 3 hình thức, thông tin trả hàng, trạng thái chờ duyệt |
| Tiền điều kiện | `RMA-00001` PENDING_APPROVAL (`CREDIT_NOTE`), `RMA-00002` (`REFUND`), `RMA-00003` |
| AC liên quan | AC-14, AC-26 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/returns` | 3 RMA, 1 `<h1>` | `rows=3` | Pass |
| 2 | Drawer `?drawer=rma&id=de91d509…` | Khách hàng, giá trị chấp nhận trả, phương thức "Ghi có", settlements; form động `CRM_RMA` | `info=Khách hàng Công ty Cổ phần Minh Phát (ACC-S14-001) / Giá trị chấp nhận trả 390.000 / Phiếu nhập kho — / Thời điểm nhận hàng —`; `method=Ghi có`; `settlements=0`; schema `CRM_RMA` 200 | Pass |
| 3 | Drawer `?drawer=rma&id=98a4ed95…` | Phương thức "Hoàn tiền" | `method=Hoàn tiền` | Pass |

**Bằng chứng**

![Hình 17 — F-05 — Danh sách RMA 3 bản ghi](evidence/qa-2026-12-23-r2/f17-rmas-list.png)

*Hình 17 — F-05 — `/settings/apps/crm/returns`: 3 RMA (`RMA-00001`…`RMA-00003`).*

![Hình 18 — F-05 — Drawer RMA-00001 chờ duyệt, phương thức Ghi có](evidence/qa-2026-12-23-r2/f18-rma-drawer-pending.png)

*Hình 18 — F-05 — Drawer `RMA-00001` PENDING_APPROVAL: thông tin trả hàng và phương thức `Ghi có`.*

### F-06 — Ticket SLA → CSAT

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Xem Ticket, SLA summary và bảng CSAT |
| Tiền điều kiện | `TKT-00001` (NEW), `TKT-00002` + ticket additive (7 ticket) |
| AC liên quan | AC-15, AC-27 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/tickets` | Danh sách ticket, 1 `<h1>` | `rows=7` (additive) | Pass |
| 2 | Drawer `?drawer=ticket&id=28596a07…` + tab SLA | Tóm tắt hạn phản hồi/xử lý, trạng thái SLA; form động `CRM_TICKET` | `sla=Hạn phản hồi đầu tiên 23/12/2026 01:06 / Hạn xử lý xong 23/12/2026 21:06 / Thời gian tạm dừng (phút) — / Trạng thái SLA Quá hạn`; schema `CRM_TICKET` 200 | Pass |
| 3 | Tab CSAT | Bảng CSAT hiển thị | `csatTable=1` | Pass |

**Bằng chứng**

![Hình 19 — F-06 — Danh sách Ticket](evidence/qa-2026-12-23-r2/f19-tickets-list.png)

*Hình 19 — F-06 — `/settings/apps/crm/tickets`: 7 ticket (additive).*

![Hình 20 — F-06 — Drawer Ticket tab SLA summary](evidence/qa-2026-12-23-r2/f20-ticket-drawer-sla.png)

*Hình 20 — F-06 — Drawer ticket `TKT-00001`: tab SLA hiển thị hạn phản hồi, hạn xử lý, trạng thái SLA.*

![Hình 20b — F-06 — Drawer Ticket tab CSAT](evidence/qa-2026-12-23-r2/f20b-ticket-drawer-csat.png)

*Hình 20b — F-06 — Tab CSAT của drawer ticket: bảng CSAT.*

### F-07 — Audit 4 tầng & Drawer

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` + `AUDITOR` / Xem kiểm toán - truy vết, xuất bằng chứng, kiểm auditor chỉ đọc |
| Tiền điều kiện | SO1 có field diff (delivery) và lineage; auditor có quyền export |
| AC liên quan | AC-21, AC-16 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/orders?drawer=audit&entity=SALES_ORDER&id=f8edac8a…&auditTab=diff` | Drawer kiểm toán tab Thay đổi hiển thị bảng diff cũ/mới | Panel "KIỂM TOÁN & TRUY VẾT / Phê duyệt / Thay đổi / Truy vết / Đối tượng: Đơn hàng / Xuất dữ liệu"; dòng diff `delivery — {"amount":20…` | Pass |
| 2 | Bấm tab Truy vết (`lineage`) | URL giữ `auditTab=lineage`, bảng lineage | URL `…&auditTab=lineage` | Pass |
| 3 | API auditor: export + ghi | Export 200 `CRM_AUDIT_EXPORT_SUCCESS`; tạo Lead 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` | Đúng | Pass |

**Bằng chứng**

![Hình 21 — F-07 — Drawer kiểm toán tab Thay đổi (Before/After Diff)](evidence/qa-2026-12-23-r2/f21-audit-drawer-diff.png)

*Hình 21 — F-07 — Drawer `?drawer=audit…&auditTab=diff`: bảng diff trường `delivery`.*

![Hình 22 — F-07 — Drawer kiểm toán tab Truy vết (lineage) đồng bộ URL](evidence/qa-2026-12-23-r2/f22-audit-drawer-lineage.png)

*Hình 22 — F-07 — Tab Truy vết: URL `…&auditTab=lineage`, bảng lineage.*

### F-08 — Tenant config & 9 vai trò

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN`, `CRM_ADMIN`, `SALES_REP`, `CS_STAFF`, `AUDITOR`, `AR_ACCOUNTANT` / Kiểm cấu hình tenant (US-24) và phân quyền/data scope từng vai trò |
| Tiền điều kiện | 11 user QA đăng nhập được; settings version 37; lead additive 58; 5 receivable |
| AC liên quan | AC-01, AC-21, AC-28, AC-30 |
| Kết quả | **Pass** (`BUG-810`, `BUG-813` không hồi quy; mỗi role 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Admin mở `/settings/apps/crm/settings` | Form cấu hình, version hiện hành, 6 nút | `version=37`, `buttons=6` | Pass |
| 2 | `SALES_REP` mở `/leads` | Thấy lead do chính mình tạo/được giao (data scope `OWN`) | `rows=37`, "Tổng: 37 bản ghi", console 0; API `scope.own.salesrep-created-lead-visible` list 34 chỉ owner salesrep, GET own 200; foreign GET 404 | Pass |
| 3 | `CS_STAFF` mở `/tickets` | Thấy ticket được giao (OWN) | `rows=2`, console 0; API total 2, GET own 200, foreign ticket 404 | Pass |
| 4 | `AUDITOR` mở `/leads` | Đọc danh sách, không nút tạo | `rows=58`, `createBtn=0`, console 0 | Pass |
| 5 | `CRM_ADMIN` mở `/settings/apps/crm/settings`; `AR_ACCOUNTANT` mở `/receivables` | Thấy màn cấu hình / công nợ | `settingsRoot=1`; `rows=5`; console 0 | Pass |
| 6 | API US-24 | `discount_pct=150`/`sla_hours=0` → 422 `CRM_SETTINGS_INVALID`; salesrep → 403; crmadmin cập nhật `lead_sla_hours=48`, `discount_pct=20` persisted; audit ghi; restore VND | `settings.*` 9/9 Pass (`settings.audit.recorded` total=472) | Pass |

**Bằng chứng**

![Hình 23 — F-08 — Cấu hình CRM admin version 37](evidence/qa-2026-12-23-r2/f23-settings-admin.png)

*Hình 23 — F-08 — `/settings/apps/crm/settings` admin: version 37, 6 hành động.*

![Hình 24 — F-08 — Sales Rep thấy 37 lead của mình (BUG-810 không hồi quy)](evidence/qa-2026-12-23-r2/f24-role-salesrep-leads-own.png)

*Hình 24 — F-08 — `SALES_REP` mở `/leads`: 37 bản ghi (lead do salesrep tạo/được giao).*

![Hình 24b — F-08 — CS Staff thấy ticket được giao](evidence/qa-2026-12-23-r2/f24b-role-cs-tickets-own.png)

*Hình 24b — F-08 — `CS_STAFF` mở `/tickets`: 2 ticket được giao, 0 console.error.*

![Hình 25 — F-08 — Auditor chỉ đọc, không nút tạo](evidence/qa-2026-12-23-r2/f25-role-auditor-readonly.png)

*Hình 25 — F-08 — `AUDITOR` xem được danh sách lead (58), không có nút tạo.*

![Hình 26 — F-08 — CRM Admin mở màn cấu hình](evidence/qa-2026-12-23-r2/f26-role-crmadmin-settings.png)

*Hình 26 — F-08 — `CRM_ADMIN` mở `/settings/apps/crm/settings`.*

![Hình 27 — F-08 — AR Accountant mở Công nợ](evidence/qa-2026-12-23-r2/f27-role-ar-receivables.png)

*Hình 27 — F-08 — `AR_ACCOUNTANT` mở `/receivables`: 5 dòng công nợ.*

### F-09 — Form động & Document/Email

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` + `TELESALES`/`AUDITOR` (negative) / Kiểm form 3 tầng, render PDF tiếng Việt, watermark, signed URL, gửi email qua drawer + Activity Timeline, template UUID |
| Tiền điều kiện | Template `QA_BAO_GIA`/`QA_DON_HANG`/`QA_HOP_DONG`/`QA_PHIEU_RMA` approved; 8 form `CRM_*` đã publish (§0.3); tài liệu q3/SO1/HĐ/RMA; mail mock; q3 còn link lịch sử `template_code` UUID cũ `6ada41f1…` |
| AC liên quan | AC-22, AC-23, AC-19 |
| Kết quả | **Pass** (schema/form động/PDF/signed/410/email timeline/`templateId`/mã mẫu đều đạt; `BUG-824`, `BUG-825` Verified; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API form schema 8 entity `CRM_*` + short name + unpublished | `CRM_*` 200; short `LEAD` 400 `CRM_INVALID_ENUM`; `CRM_CSAT` 404 `CRM_FORM_NOT_FOUND` | 8/8 schema 200 (`CRM_FORM_SCHEMA_SUCCESS`, scope TENANT/BRANCH); short name 400; `CRM_CSAT` 404; snapshot 200 | Pass |
| 2 | Mở 7 drawer Lead/Cơ hội/Báo giá/Đơn/HĐ/RMA/Ticket | UI gọi schema `CRM_*` 200, form động render, 0 `console.error` | 7/7 drawer có `crm-*-drawer-form-field-*`, schema `CRM_*` 200; `F10.form-schema.all-200-CRM`; `F10.console.zero` 0 | Pass |
| 3 | Mở `?drawer=doc-output&entity=QUOTATION&id=e18034b2…&templateId=6ada41f1…` | Drawer xem trước chứng từ, watermark bản nháp; nhãn template không lộ raw UUID | `formVisible=true`; preview "XEM TRƯỚC CHỨNG TỪ CÓ DẤU BẢN NHÁP (CHỜ DUYỆT). Mã chứng từ QA_BAO_GIA-E18034B2"; select nhãn "Không hiển thị mã hệ thống" | Pass |
| 4 | Lịch sử email trong drawer `doc-output` | `GET /crm/emails?…&size=20` 200, lịch sử email + document render, 0 `console.error` | `/crm/emails?size=20` 200 `CRM_EMAIL_LIST_SUCCESS`; `historyRendered=true`, `emailRows=22`; `size=10` vẫn 400 (contract allowlist) | Pass |
| 5 | API render/download 4 loại + signed URL + lỗi + hết hạn | 4/4 render 200; glyph dấu 11/11; DejaVuSans Type0; signed 200 `%PDF`; 401/403/404; 410 expired | 4/4 render/download 200 `%PDF` 21–22 KB, watermark `DRAFT_PENDING_APPROVAL` cho q/HĐ/RMA, `NONE` cho SO; glyph 11/11, 0 U+FFFD, font `DejaVuSans` Type0; signed: no-auth 401, tampered sig/exp 401 `DOCTPL_SIGNED_URL_INVALID`, unknown token 401, invalid bearer 401, telesales 403, random doc 404, auditor render 403; **410 expired** sau TTL 300s+20s → `DOCTPL_SIGNED_URL_EXPIRED` | Pass |
| 6 | Gửi **email mới** qua drawer `doc-output` (chọn `QA_BAO_GIA`) → kiểm outbox/processed/Activity Timeline + replay | 200 `CRM_DOCUMENT_EMAIL_SUCCESS` `SENT`; outbox `doctpl.email.sent` `source_module='document-template'` `DELIVERED`; `crm_processed_events` ghi `doctpl.email.sent`; `crm_email_logs` `SENT`; activity `EMAIL`/`EMAIL_SENT` xuất hiện API + Customer 360 Activity Timeline; replay/idempotent không trùng; `doctpl.output.issued` render mới ghi document link + processed event | Email 200 `SENT`; outbox `document-template` `DELIVERED` (event `98cbfd1a…`), processed 1 dòng, activity 1 dòng `EMAIL`/`EMAIL_SENT`; API `total=13` có EMAIL; Customer 360 account timeline `emailCount=13` + UI 15 dòng có EMAIL; replay outbox re-queue → activity/log/processed không tăng (`11/18/1` trước = sau); duplicate idempotency key → cùng `email_log_id`, chỉ 1 log mới; render mới → outbox `doctpl.output.issued` `document-template` `DELIVERED`, processed 1 dòng, document link `template_code=QA_BAO_GIA` (không UUID) — **BUG-824 Verified** | Pass |
| 7 | Drawer `doc-output` với lịch sử còn link UUID cũ: mở không `templateId`, gửi mặc định; `?templateId=<uuid>` render + gửi; chọn mã `QA_BAO_GIA` | Không tự chọn UUID, dropdown không hiện raw UUID; mặc định `template_code:null`+`template_id:null` → 200; `?templateId=<uuid>` gửi `template_code:null`+`template_id:<uuid>` → 200; chọn mã `QA_BAO_GIA` → 200; 0 `console.error` | Auto-select `QA_BAO_GIA` (mã hợp lệ), option chỉ `Mẫu mặc định`/`QA_BAO_GIA`, 0 nhãn UUID; mặc định gửi 200 payload `{template_code:null,template_id:null}`; `?templateId=<uuid>` nhãn "Không hiển thị mã hệ thống", render 200 + email 200 payload `{template_code:null,template_id:"6ada41f1…"}`; mã `QA_BAO_GIA` 200 payload `{template_code:"QA_BAO_GIA",template_id:null}`; 0 `console.error` — **BUG-825 Verified** | Pass |

**Bằng chứng**

![Hình 28 — F-09 — Drawer doc-output xem trước báo giá có dấu bản nháp](evidence/qa-2026-12-23-r2/f28-doc-output-drawer-preview.png)

*Hình 28 — F-09 — Drawer `?drawer=doc-output…`: preview báo giá `QA_BAO_GIA-E18034B2` với dấu "BẢN NHÁP (CHỜ DUYỆT)".*

![Hình 29 — F-09 — PDF Báo giá trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-quotation-page1.png)

*Hình 29 — F-09 — PDF Báo giá (`QA_BAO_GIA-E18034B2`) trang 1: tiếng Việt có dấu, font DejaVuSans Type0.*

![Hình 30 — F-09 — PDF Đơn hàng trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-sales-order-page1.png)

*Hình 30 — F-09 — PDF Đơn hàng (`QA_DON_HANG-F8EDAC8A`) trang 1.*

![Hình 31 — F-09 — PDF Hợp đồng trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-contract-page1.png)

*Hình 31 — F-09 — PDF Hợp đồng (`QA_HOP_DONG-29AEF3CA`) trang 1.*

![Hình 32 — F-09 — PDF Phiếu RMA trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-rma-page1.png)

*Hình 32 — F-09 — PDF Phiếu RMA (`QA_PHIEU_RMA-98A4ED95`) trang 1.*

![Hình 33 — F-09 — Gửi email qua drawer doc-output thành công (SENT)](evidence/qa-2026-12-23-r2/f33-doc-output-email-sent.png)

*Hình 33 — F-09 — Drawer `doc-output` (`?templateId=<uuid>`): gửi email 200 `CRM_DOCUMENT_EMAIL_SUCCESS`, section kết quả `SENT`.*

![Hình 34 — F-09 — Customer 360 Activity Timeline có activity EMAIL sau khi gửi email](evidence/qa-2026-12-23-r2/f34-customer360-activity-email.png)

*Hình 34 — F-09 — Customer 360 tab Hoạt động của account báo giá: dòng `EMAIL`/`EMAIL_SENT` xuất hiện sau khi outbox `doctpl.email.sent` được xử lý (`BUG-824` Verified).*

![Hình 35 — F-09 — Drawer doc-output mở không templateId: không tự chọn UUID, gửi mặc định 200](evidence/qa-2026-12-23-r2/f35-doc-output-default-template-ok.png)

*Hình 35 — F-09 — Drawer mở không `templateId`: chọn `Mẫu mặc định` (không mẫu) → gửi email 200 `SENT`, không hiển thị raw UUID (`BUG-825` Verified).*

![Hình 36 — F-09 — Gửi email mới qua drawer: kết quả SENT](evidence/qa-2026-12-23-r2/bug824-r2-doc-output-email-sent.png)

*Hình 36 — F-09 — Probe `BUG-824`: gửi email mới qua drawer `doc-output` (chọn `QA_BAO_GIA`) → 200 `SENT`.*

![Hình 37 — F-09 — Customer 360 Activity Timeline hiển thị activity EMAIL (probe BUG-824)](evidence/qa-2026-12-23-r2/bug824-r2-customer360-activities-email.png)

*Hình 37 — F-09 — Probe `BUG-824`: Customer 360 account timeline hiển thị 13 dòng `EMAIL`/`EMAIL_SENT` bên cạnh `DIRECT_SALES`.*

![Hình 38 — F-09 — Drawer doc-output mở từ lịch sử UUID: dropdown không hiển thị raw UUID](evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-no-uuid.png)

*Hình 38 — F-09 — Probe `BUG-825`: drawer mở không `templateId` sau khi có link UUID cũ — dropdown chỉ `Mẫu mặc định`/`QA_BAO_GIA`, không raw UUID.*

![Hình 39 — F-09 — Drawer doc-output gửi mặc định (không mẫu) thành công](evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-send-ok.png)

*Hình 39 — F-09 — Probe `BUG-825`: gửi email với `template_code:null` + `template_id:null` → 200 `SENT`.*

![Hình 40 — F-09 — Drawer doc-output với ?templateId=<uuid>: nhãn ẩn, gửi template_id thành công](evidence/qa-2026-12-23-r2/bug825-r2-templateid-uuid-send-ok.png)

*Hình 40 — F-09 — Probe `BUG-825`: `?templateId=<uuid>` hiển thị nhãn "Không hiển thị mã hệ thống", render/email gửi `template_code:null` + `template_id:<uuid>` → 200.*

### F-10 — Báo cáo & Data View chuẩn

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Kiểm Reports, Data View mặc định 100/20-50-100-200, sticky header/footer, ẩn/hiện cột, sort/size URL, context menu filter |
| Tiền điều kiện | Lead additive; bảng `@shared` |
| AC liên quan | AC-16, AC-18, AC-31, AC-32 |
| Kết quả | **Pass** (0 `console.error`, 0 raw key) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/reports` | Màn báo cáo hiển thị, 6 metric node | `rootVisible=true`, `metricNodes=6` | Pass |
| 2 | Kiểm mặc định bảng Leads | `size=100`, options `20/50/100/200` | `default=100`, `options=20,50,100,200` | Pass |
| 3 | Cuộn bảng, kiểm sticky header + footer | Header cố định, footer hiển thị đủ sau cuộn | `sticky=true` (thead top 393 trước/sau), footer 929–987 trong viewport 1000 | Pass |
| 4 | Đổi size=50, sort `lead_code asc` | URL đồng bộ `size=50`, `sort=lead_code&direction=asc` | URL `…?referrer_type=EMPLOYEE&size=50&sort=lead_code&direction=asc` | Pass |
| 5 | Ẩn cột phone, rồi Khôi phục mặc định | URL `columns=…` không có `phone`; reset trả lại `phone` | `phoneColumn=0` + URL columns; reset `phoneColumn=1` | Pass |
| 6 | Context menu → Lọc nhanh theo trạng thái | URL thêm `status=CONVERTED` | URL `…&status=CONVERTED`; 0 console.error, 0 CRM API 4xx/5xx | Pass |

**Bằng chứng**

![Hình 41 — F-10 — Màn Báo cáo 6 metric](evidence/qa-2026-12-23-r2/f29-reports-screen.png)

*Hình 41 — F-10 — `/settings/apps/crm/reports`: 6 metric node.*

![Hình 42 — F-10 — Ẩn cột phone trên bảng Leads, URL columns đồng bộ](evidence/qa-2026-12-23-r2/f30-leads-dataview-hidden-column.png)

*Hình 42 — F-10 — Bảng Leads sau khi ẩn cột phone: URL `columns=…` không chứa `phone`.*

![Hình 43 — F-10 — Lọc nhanh từ context menu áp status=CONVERTED](evidence/qa-2026-12-23-r2/f31-leads-context-filter-applied.png)

*Hình 43 — F-10 — Sau Lọc nhanh từ context menu: URL thêm `status=CONVERTED`, bảng lọc theo trạng thái.*

### 4.11. Viewport matrix (Dual-Mode)

Chạy `browser-viewports.mjs`: mỗi viewport mở `home`, `leads`, `orders`, `customers/…/overview`, `settings`, `reports`, drawer đơn (`?drawer=order&id=SO1`) và mobile thêm nav/filter/touch; viewport thấp (`height ≤ 720`) thêm trạng thái mở/đóng filters (`#crm-*-filters-toggle`). Kết quả tổng: **169/169 check Pass**, 0 Fail, 0 `console.error` tại mọi viewport. `BUG-823`/`BUG-822` Verified: `390×844` `?filters=1` scroller **206px** (scrollH 2638), cuộn tới dòng cuối `lastRowVisible=true`, footer **725–835 ≤ 844**; `840×700` toggle hiển thị, toolbar thu gọn (`toolbarH=0`), scroller **467px** mặc định / **406px** filters-open, footer **645–687**.

| Viewport | overflow | 1 `<h1>`/màn | Footer bảng | Vùng cuộn bảng | Sticky | Control | Drawer (field cuối + footer) | Touch ≥40px | Console.error | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `1440×1000` | 0 mọi màn | 1 | visible (929–987 ≤ 1000) | 536px | true | 32,32,32,40 | field cuối tới được, footer 946–978 ≤ 1000 | — | 0 | Pass |
| `1366×768` | 0 | 1 | visible (697–755 ≤ 768) | 304px | true | 32,32,32,40 | tới được, footer 714–746 ≤ 768 | — | 0 | Pass |
| `840×700` | 0 | 1 | visible (645–687 ≤ 700) | **467px** mặc định; filters-open 406px (toolbar 61px, toggle hiển thị) | true | 32 | tới được, footer 646–678 ≤ 700 | — | 0 | **Pass** (`BUG-822` Verified) |
| `840×560` | 0 | 1 | visible (505–547 ≤ 560) | 327px; filters-open 266px | true | 32 | tới được, footer 506–538 ≤ 560 | — | 0 | Pass |
| `911×433` | 0 | 1 | visible (378–420 ≤ 433) | 200px; filters-open 139px | true | 32 | tới được, footer 379–411 ≤ 433 | — | 0 | Pass |
| `390×844` | 0 | 1 | mặc định visible (725–835 ≤ 844, cao 110); **filters-open visible (725–835 ≤ 844)** | mặc định 375px; **filters-open 206px** (toolbar 169px tự cuộn, scroll tới dòng cuối OK) | true | min 40 | tới được, footer 786–826 ≤ 844 | 172 control, 0 bad | 0 | **Pass** (`BUG-823` Verified) |

- `840×700`: height 700 ≤ 720 → `shortViewport=true`; toggle `#crm-lead-filters-toggle` hiển thị, toolbar thu gọn mặc định (`toolbarH=0`, scroller 467px), mở filters toolbar 61px (scroller 406px), footer 645–687, `docScrollH=700=innerH` (chỉ content cuộn), `overflowPx=0`; không hồi quy `911×433`/`840×560`/`1366×768`/`1440×1000`/`390×844` mặc định.
- `390×844` filters-open: toolbar 169px (tự cuộn, `max-height: min(11rem, 20dvh)`), scroller 206px (scrollH 2638), cuộn tới cuối `scrollTop=2432` + `lastRowVisible=true`, footer 725–835 trong viewport cả trước/sau cuộn, toggle 40px, touch 172/0 bad, overflow 0; đóng filters → URL bỏ `filters=1`, footer 725–835, scroller 375px.

![Hình 44 — 4.11 — 1440×1000 Home](evidence/qa-2026-12-23-r2/vp-1440x1000-home.png)

*Hình 44 — 4.11 — `1440×1000` — Home CRM.*

![Hình 45 — 4.11 — 1440×1000 Leads](evidence/qa-2026-12-23-r2/vp-1440x1000-leads.png)

*Hình 45 — 4.11 — `1440×1000` — Leads: footer 929–987 hiển thị đủ, vùng cuộn 536px, sticky header.*

![Hình 46 — 4.11 — 1440×1000 Drawer đơn](evidence/qa-2026-12-23-r2/vp-1440x1000-order-drawer.png)

*Hình 46 — 4.11 — `1440×1000` — Drawer đơn: field cuối tới được, footer drawer 946–978 không che.*

![Hình 47 — 4.11 — 1366×768 Home](evidence/qa-2026-12-23-r2/vp-1366x768-home.png)

*Hình 47 — 4.11 — `1366×768` — Home CRM.*

![Hình 48 — 4.11 — 1366×768 Leads](evidence/qa-2026-12-23-r2/vp-1366x768-leads.png)

*Hình 48 — 4.11 — `1366×768` — Leads, footer 697–755 trong viewport, vùng cuộn 304px.*

![Hình 49 — 4.11 — 1366×768 Drawer đơn](evidence/qa-2026-12-23-r2/vp-1366x768-order-drawer.png)

*Hình 49 — 4.11 — `1366×768` — Drawer đơn.*

![Hình 50 — 4.11 — 840×700 Home](evidence/qa-2026-12-23-r2/vp-840x700-home.png)

*Hình 50 — 4.11 — `840×700` — Home CRM.*

![Hình 51 — 4.11 — 840×700 Leads: toggle hiển thị, toolbar thu gọn, vùng cuộn 467px (BUG-822 Verified)](evidence/qa-2026-12-23-r2/vp-840x700-leads.png)

*Hình 51 — 4.11 — `840×700` — Leads mặc định: toggle hiển thị, toolbar thu gọn, vùng cuộn 467px, footer 645–687 — `BUG-822` Verified.*

![Hình 52 — 4.11 — 840×700 Leads mở filters: toolbar 61px, vùng cuộn 406px, footer trong viewport](evidence/qa-2026-12-23-r2/vp-840x700-leads-filters-open.png)

*Hình 52 — 4.11 — `840×700` — Leads filters-open: toolbar 61px, vùng cuộn 406px, footer 645–687.*

![Hình 53 — 4.11 — 840×700 Orders mở filters](evidence/qa-2026-12-23-r2/vp-840x700-orders-filters-open.png)

*Hình 53 — 4.11 — `840×700` — Orders filters-open: vùng cuộn 406px, footer trong viewport.*

![Hình 54 — 4.11 — 840×700 Drawer đơn](evidence/qa-2026-12-23-r2/vp-840x700-order-drawer.png)

*Hình 54 — 4.11 — `840×700` — Drawer đơn: field cuối tới được, footer 646–678.*

![Hình 55 — 4.11 — Probe 840×700: toolbar 0, scroller 467px, toggle hiển thị](evidence/qa-2026-12-23-r2/probe-840x700-leads.png)

*Hình 55 — 4.11 — Probe `840×700` Leads: toolbar 0px (thu gọn), scroller 467px, footer 645–687, toggle hiển thị — `BUG-822` Verified.*

![Hình 56 — 4.11 — 840×560 Home](evidence/qa-2026-12-23-r2/vp-840x560-home.png)

*Hình 56 — 4.11 — `840×560` — Home CRM.*

![Hình 57 — 4.11 — 840×560 Leads: footer trong viewport, vùng cuộn 327px](evidence/qa-2026-12-23-r2/vp-840x560-leads.png)

*Hình 57 — 4.11 — `840×560` — Leads: footer 505–547 trong viewport 560, vùng cuộn 327px.*

![Hình 58 — 4.11 — 840×560 Drawer đơn](evidence/qa-2026-12-23-r2/vp-840x560-order-drawer.png)

*Hình 58 — 4.11 — `840×560` — Drawer đơn: field cuối và footer drawer 506–538 vẫn tới được.*

![Hình 59 — 4.11 — 840×560 Leads mở filters: vùng cuộn 266px, footer trong viewport](evidence/qa-2026-12-23-r2/vp-840x560-leads-filters-open.png)

*Hình 59 — 4.11 — `840×560` — Leads filters-open: toolbar 61px, vùng cuộn 266px, footer 505–547 trong viewport.*

![Hình 60 — 4.11 — 840×560 Orders mở filters](evidence/qa-2026-12-23-r2/vp-840x560-orders-filters-open.png)

*Hình 60 — 4.11 — `840×560` — Orders filters-open: vùng cuộn 266px, footer trong viewport.*

![Hình 61 — 4.11 — 911×433 Home](evidence/qa-2026-12-23-r2/vp-911x433-home.png)

*Hình 61 — 4.11 — `911×433` — Home CRM.*

![Hình 62 — 4.11 — 911×433 Leads: footer 378–420 trong viewport, vùng cuộn 200px](evidence/qa-2026-12-23-r2/vp-911x433-leads.png)

*Hình 62 — 4.11 — `911×433` — Leads: footer 378–420 trong viewport 433, vùng cuộn 200px.*

![Hình 63 — 4.11 — 911×433 Drawer đơn](evidence/qa-2026-12-23-r2/vp-911x433-order-drawer.png)

*Hình 63 — 4.11 — `911×433` — Drawer đơn: footer 379–411.*

![Hình 64 — 4.11 — 911×433 Leads mở filters: vùng cuộn 139px, footer vẫn trong viewport](evidence/qa-2026-12-23-r2/vp-911x433-leads-filters-open.png)

*Hình 64 — 4.11 — `911×433` — Leads filters-open: toolbar 61px, vùng cuộn 139px, footer 378–420.*

![Hình 65 — 4.11 — 911×433 Orders mở filters](evidence/qa-2026-12-23-r2/vp-911x433-orders-filters-open.png)

*Hình 65 — 4.11 — `911×433` — Orders filters-open.*

![Hình 66 — 4.11 — 390×844 Home](evidence/qa-2026-12-23-r2/vp-390x844-home.png)

*Hình 66 — 4.11 — `390×844` — Home CRM mobile.*

![Hình 67 — 4.11 — 390×844 Leads mặc định: footer 725–835 hiển thị đủ, vùng cuộn 375px](evidence/qa-2026-12-23-r2/vp-390x844-leads.png)

*Hình 67 — 4.11 — `390×844` — Leads mặc định (filters thu gọn): footer 110px hiển thị đủ, vùng cuộn 375px, overflow 0.*

![Hình 68 — 4.11 — 390×844 kiểm touch target](evidence/qa-2026-12-23-r2/vp-390x844-leads-touch.png)

*Hình 68 — 4.11 — `390×844` — Kiểm touch target: 172 control, 0 control < 40px.*

![Hình 69 — 4.11 — 390×844 menu mobile off-canvas (nhóm đã thu gọn)](evidence/qa-2026-12-23-r2/vp-390x844-mobile-nav-open.png)

*Hình 69 — 4.11 — `390×844` — Menu mobile mở dạng off-canvas (panel 320×735), không đẩy nội dung; bấm toggle nhóm thu gọn hoạt động.*

![Hình 70 — 4.11 — 390×844 Drawer đơn](evidence/qa-2026-12-23-r2/vp-390x844-order-drawer.png)

*Hình 70 — 4.11 — `390×844` — Drawer đơn: field cuối tới được, footer drawer 786–826 ≤ 844.*

![Hình 71 — 4.11 — 390×844 mở filters (?filters=1): toolbar 169px, scroller 206px, footer 725–835 (BUG-823 Verified)](evidence/qa-2026-12-23-r2/vp-390x844-filters-open.png)

*Hình 71 — 4.11 — `390×844` — Filters mở: toolbar 169px tự cuộn, scroller 206px, footer 725–835 hiển thị đủ, overflow 0 — `BUG-823` Verified.*

![Hình 72 — 4.11 — Probe 390×844 filters-open: scroller 206px, cuộn tới dòng cuối được](evidence/qa-2026-12-23-r2/probe-390x844-filters-open.png)

*Hình 72 — 4.11 — Probe `390×844` `?filters=1`: toolbar 169px, scroller 206px (scrollH 2638), footer 725–835, cuộn tới dòng cuối OK, đóng filters scroller 375px.*

### 4.12. Route alias, URL state, Context Continuity và static cache (browser)

Chạy `browser-routes.mjs` (**38/38 Pass**) và `static-check-v2.mjs` (**58/58 Pass**):

| Nhóm | Kết quả thực tế | Kết luận |
| :--- | :--- | :--- |
| Alias `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` | Về `/settings/apps/crm/home`, `push=0`, `replace=2`, **`overview=1`**, `h1=1`, không loop | Pass |
| Alias `/apps/crm/home` | Về `/settings/apps/crm/home`, `push=0`, `replace=1`, `overview=1` | Pass |
| `/apps/crm/settings` (alias) + `/settings/apps/crm/settings` (đích) | Về `/settings/apps/crm/settings`, `replace=1`, `overview=0` | Pass |
| Query/child route | `/apps/crm/leads?status=NEW&size=20` giữ query; Customer 360 mặc định `/overview`, con `/orders`; `/apps/crm/lead` → `/leads`; `/apps/crm/unknown-screen` → `/home` | Pass |
| F5 / Back / Forward | F5 drawer còn nguyên; F5 tab `/orders` còn; Back đóng drawer, Forward mở lại; `historyDelta=1` | Pass |
| Console route | 0 error | Pass |
| Context key/envelope | `openerp.ctx.v1.crm.<tenantId>.<userId>` 212 byte ≤ 2048, schema `crm.context.v1`, `v:1`, không PII/`q`; URL-first; propagate sang Orders; 3 bản ghi liên tiếp `reselects=0`, giảm 100%; isolation admin có key / salesmgr `null`, URL/selector sạch | Pass |
| Forget | URL bỏ context + `q`, `context=null`, `filters=null`; mở `/orders` kế tiếp URL sạch, không tái áp `?branch=` | Pass |
| Context không hợp lệ | `branch=00000000-0000-4000-8000-000000000999` bị bỏ qua im lặng, rows=58, URL sạch, `badReqs=[]`, memory `null`, 0 console.error; pipeline sai tương tự (rows=3) | Pass |
| Fresh/Warm/Persistent/Old-cache | Fresh meta `c7c511cb9cb9192e`, link `/modules/crm/styles.css?v=c7c511cb9cb9192e`, DCL 57ms/load 122ms; warm reload DCL 50ms/load 51ms (asset 304); persistent reopen home DCL 114ms/load 116ms, 0 console.error; old-token `?v=0000000000000000` 200 md5 hiện hành len 126867; old ETag index 200 md5 hiện hành; revalidate 304 | Pass |

![Hình 73 — 4.12 — Fresh cache Home CRM, meta build-token c7c511cb9cb9192e](evidence/qa-2026-12-23-r2/cache-fresh-home.png)

*Hình 73 — 4.12 — Home CRM tải fresh: meta `openerp-build-token=c7c511cb9cb9192e`, link styles `?v=c7c511cb9cb9192e`.*

![Hình 74 — 4.12 — Warm reload: Customer 360 tab Hoạt động sau reload](evidence/qa-2026-12-23-r2/cache-warm-activities.png)

*Hình 74 — 4.12 — Warm reload (DCL 50ms) rồi điều hướng Customer 360 tab Hoạt động — tải bình thường, 0 console.error.*

![Hình 75 — 4.12 — Persistent profile mở lại: Customer 360 tab Liên hệ](evidence/qa-2026-12-23-r2/cache-persistent-contacts.png)

*Hình 75 — 4.12 — Persistent profile mở lại (DCL 114ms): home render rồi Customer 360 tab Liên hệ — 0 console.error.*

### 4.13. Regression 10 module cũ + core settings (smoke UI)

Chạy `smoke-old-modules.mjs` (sau rebuild, 1366×768): 13 màn (`/settings/apps/<key>` cho 10 module + `/settings/modules`, `/platform/modules`, `/settings`): **overflow 0 mọi màn**, **0 màn nhiều hơn 1 `<h1>`**, 0 request legacy `/api/v1/plugins/*`/`plugin_token`, 10/10 module load đúng bundle `/modules/<key>/main.js`. Ghi chú: `/settings/apps/employee` với admin (chưa gắn hồ sơ nhân viên trong tenant QA) trả `GET /api/v1/employee/me` 404 (1 console) — đăng nhập `salesrep` (có hồ sơ `EMP-S14-001`) màn tải bình thường → **không phải hồi quy sản phẩm**. Backend regression: `DocumentTemplateContractsIntegrationTest` 9/9, `FormDefinitionQueryContractsIntegrationTest` 5/5, `WorkflowCrmContractsIntegrationTest` 8/8, `CrmNotificationEventHandlerIntegrationTest` 5/5, `InventoryInProcessApiIntegrationTest` 5/5, `ModuleFoundationIntegrationTest` 4/4, `UnifiedSchemaRlsTest` 11/11 Pass. **Chưa chạy** browser regression sâu các màn 10 module cũ (chỉ smoke 13 màn) — ghi §8.

![Hình 76 — 4.13 — Core /settings/modules sau rebuild](evidence/qa-2026-12-23-r2/reg-1366-core-settings-modules.png)

*Hình 76 — 4.13 — `/settings/modules` (1366×768): tải bình thường, 0 overflow, 0 console.error.*

![Hình 77 — 4.13 — Module inventory host sau rebuild](evidence/qa-2026-12-23-r2/reg-1366-module-inventory.png)

*Hình 77 — 4.13 — `/settings/apps/inventory`: 1 `<h1>`, 0 overflow, 0 console.error.*

![Hình 78 — 4.13 — Module catalog host sau rebuild](evidence/qa-2026-12-23-r2/reg-1366-module-catalog.png)

*Hình 78 — 4.13 — `/settings/apps/catalog`: 1 `<h1>`, 0 overflow, 0 console.error.*

### 4.14. Module toggle off/on (UI + API)

`module-toggle-ui.mjs` **8/8 Pass** + `api-retest.mjs` `module.*` 9/9: CRM ACTIVE v1.0.0; PUT `/tenant/modules/crm` `INACTIVE` → 200 `MODULE_DISABLED_SUCCESS`; API `/crm/leads` và `/crm/overview` → 403 `MODULE_DISABLED_FOR_TENANT`; manifest ẩn CRM, menu CRM ẩn (`crmLinks:0`), UI route CRM hiển thị thông báo "Phân hệ này đang tắt..." và không gọi API CRM; bật lại `ACTIVE` → 200 `MODULE_ENABLED_SUCCESS`, dữ liệu còn (API total 58; UI rows 58, `crmLinks:11`), manifest trở lại, 0 console.error.

![Hình 79 — 4.14 — CRM tắt: menu ẩn, route hiển thị thông báo phân hệ đang tắt](evidence/qa-2026-12-23-r2/module-toggle-off-403.png)

*Hình 79 — 4.14 — Module CRM INACTIVE: menu/manifest ẩn, route `/settings/apps/crm/leads` báo "Phân hệ này đang tắt...", API CRM trả 403 `MODULE_DISABLED_FOR_TENANT`.*

![Hình 80 — 4.14 — CRM bật lại: menu + dữ liệu khôi phục](evidence/qa-2026-12-23-r2/module-toggle-on-restored.png)

*Hình 80 — 4.14 — Bật lại CRM ACTIVE: menu CRM trở lại, danh sách Leads hiển thị dữ liệu cũ (58 dòng), 0 console.error.*

### 4.15. QA Retest vòng 3 — IR-01 (`BUG-826`) & IR-02 (`BUG-827`) trên baseline `73cf7c4f`

Chạy trên stack rebuild từ baseline `73cf7c4f` (image backend `2cd240a16994`, web `89e4e732e2b6`, token served `c7c511cb9cb9192e`), tenant `qa-s14-crm` + tenant fallback `qa-s14-fb`: `.tmp/qa-s14-r3/api-r3.mjs` (**143 check: 140 Pass / 3 Fail** — 3 Fail đều thuộc Finding A), `.tmp/qa-s14-r3/browser-r3.mjs` (**40 check: 38 Pass / 2 Fail** — 2 Fail thuộc Finding B; **0 `console.error`**; **20 ảnh**), `.tmp/qa-s14-r3/static-check-v3.mjs` (**58/58 Pass**, token `c7c511cb9cb9192e`, md5 bundle giống 1.2). Log `.tmp/qa-s14-r3/logs/{api-r3,browser-r3,static-check}.log`; kết quả thô `.tmp/qa-s14-r3/results-{api,browser-r3}.json`.

#### R-01 — Audit data scope theo vai trò & token export (`BUG-826` / IR-01)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `SALES_MANAGER` (TEAM), `BRANCH_MANAGER` (BRANCH), `AR_ACCOUNTANT` (BRANCH), `SALES_REP` (không quyền), `AUDITOR`/`CFO`/`CRM_ADMIN`/`TENANT_ADMIN` ×2 (ALL) / Chỉ thấy audit/lineage/bundle/export trong scope; ngoài scope 404 hoặc 0 dòng; token export chỉ issuer tải được |
| Tiền điều kiện | Account HCM `ACC-S14-003`, lead HCM mới, hợp đồng HCM + hợp đồng HN chờ duyệt; SO1/ACC-S14-001 CN-HN có diff; 11 user QA; Redis thật |
| AC liên quan | AC-01, AC-21, AC-16 |
| Kết quả | **Pass** (`BUG-826` **Verified**; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đăng nhập 11 user + `GET /auth/me` | 11/11 200; 6 vai trò nghiệp vụ có `crm:audit:read=true`, `SALES_REP` false; `workflow:task:action` chỉ `admin`/`admin2` | 11/11 200; `auditRead=true` cho auditor/cfo/crmadmin/salesmgr/branchmgr/ar, `salesrep=false`; `workflowTaskAction` chỉ admin/admin2 | Pass |
| 2 | `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` gọi 6 endpoint audit (approvals, field-diffs, lineage, entities, export, download) | Chỉ dữ liệu trong scope; ngoài scope 404/0 dòng; export lọc theo scope | 3 role × 11 check: approvals 200 total 73 có HĐ HN, không HCM; diffs 200 total 545 có `ACC-S14-001`, không HCM; filter entity ngoài scope `total=0` (approvals/diffs/lead); lineage in-scope 200 nodes 2 edges 2; lineage ngoài scope 404 `CRM_ENTITY_NOT_FOUND`; bundle in-scope 200; bundle ACCOUNT/CONTRACT/LEAD ngoài scope 404 `CRM_ENTITY_NOT_FOUND`; bundle unknown 404 fail-closed; export toàn bộ 200 rowCount 626 không chứa HCM, có HN; export entity ngoài scope 200 chỉ header 0 dòng dữ liệu; download 200 | Pass |
| 3 | `AUDITOR`/`CFO`/`CRM_ADMIN`/`admin`/`admin2` (ALL) gọi lại 6 endpoint | Giữ hành vi cũ: thấy cả HCM + HN | 5 role × 7 check: approvals 200 total 83 có HCM+HN; diffs 200 total 673 + lọc HCM account/lead + HN account; lineage/bundle ngoài scope 200; bundle unknown 200; export 200 rowCount 825 có HCM+HN | Pass |
| 4 | `SALES_REP` gọi 6 endpoint audit | 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` | 6/6 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` | Pass |
| 5 | Token export: `AUDITOR` export account HCM → tải bằng issuer / actor khác / không auth; kiểm header + Redis | Issuer 200 CSV `text/csv` `no-store`; actor khác 404 `CRM_EXPORT_NOT_FOUND`; no-auth 401; key Redis actor-scoped TTL ≤900s, key cũ `tenant:token` không tồn tại | Issuer 200 CSV 326 byte có `ACC-S14-003`; headers `cache-control=no-store`, `content-type=text/csv`; `admin2`/`salesmgr`/`cfo`/`crmadmin` 404 `CRM_EXPORT_NOT_FOUND`; no-auth 401 `UNAUTHORIZED`; key `crm:audit:export:<tenant>:<actor>:<token>` TTL 900s, `oldKeyExists=0` | Pass |
| 6 | UI `BRANCH_MANAGER` mở `/settings/apps/crm/orders?drawer=audit&entity=SALES_ORDER&id=SO1&auditTab=diff` → lineage → export | Drawer audit URL-driven, diff/lineage trong scope, export CSV tải được, 1 `<h1>`, overflow 0, 0 raw key/emoji, 0 console.error | diffRows=6, h1=1, overflow=0, rawKey=[], emoji=[]; URL giữ `drawer=audit…&auditTab=diff`; lineage nodes=2 edges=2, URL `auditTab=lineage`; nút Xuất dữ liệu → tải `crm-audit-sales_order.csv`; 0 console.error | Pass |
| 7 | UI `AUDITOR` mở audit account HCM (ALL) → export | Thấy diff HCM (ALL), export CSV, 0 console.error | diffRows=1 entityType "Khách hàng"; export tải `crm-audit-account.csv`; 0 console.error | Pass |

- **Bổ sung `TENANT_OWNER` (ALL):** `extra-owner-audit.mjs` 9/9 Pass trên tenant `qa-s14-fb` — approvals 200 total 5, field-diffs 200 total 13, lineage 200 nodes 1, bundle 200, export+download 200 rowCount 1; cross-tenant id trả 200 rỗng 0 dữ liệu (§6.2).

**Bằng chứng**

![Hình 81 — R-01 — BRANCH_MANAGER audit drawer tab Thay đổi trong scope (SO-00001)](evidence/qa-2026-12-23-r3/r3-01-branchmgr-audit-diff-in-scope.png)

*Hình 81 — R-01 — `BRANCH_MANAGER` mở drawer Kiểm toán & Truy vết cho `SO-00001` (CN-HN, trong scope): 6 dòng diff, 1 `<h1>`, overflow 0, 0 raw key/emoji.*

![Hình 82 — R-01 — BRANCH_MANAGER audit tab Truy vết (lineage) đồng bộ URL auditTab=lineage](evidence/qa-2026-12-23-r3/r3-02-branchmgr-audit-lineage.png)

*Hình 82 — R-01 — Tab Truy vết: 2 node/2 cạnh, URL `…&auditTab=lineage`.*

![Hình 83 — R-01 — BRANCH_MANAGER xuất dữ liệu audit CSV thành công](evidence/qa-2026-12-23-r3/r3-03-branchmgr-audit-export-ready.png)

*Hình 83 — R-01 — Panel xuất dữ liệu sẵn sàng; bấm tải xuống tạo file `crm-audit-sales_order.csv`.*

![Hình 84 — R-01 — AUDITOR (ALL) xem audit account HCM ngoài scope chi nhánh](evidence/qa-2026-12-23-r3/r3-04-auditor-audit-hcm-all.png)

*Hình 84 — R-01 — `AUDITOR` (ALL) thấy diff account HCM `ACC-S14-003` (giữ hành vi cũ).*

![Hình 85 — R-01 — AUDITOR xuất dữ liệu audit account HCM](evidence/qa-2026-12-23-r3/r3-05-auditor-audit-export-hcm.png)

*Hình 85 — R-01 — `AUDITOR` xuất CSV audit account HCM thành công (`crm-audit-account.csv`).*

#### R-02 — Gán & duyệt workflow theo role nghiệp vụ (`BUG-827` / IR-02) + Finding A/B/C

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `SALES_MANAGER`, `CFO`, `BRANCH_MANAGER`, `CRM_ADMIN`, `AR_ACCOUNTANT`, `TENANT_ADMIN`/`TENANT_OWNER` (fallback) / Task duyệt gán đúng role holder, role holder duyệt được end-to-end, fallback đúng khi không có role holder |
| Tiền điều kiện | 8 workflow CRM (`DISCOUNT_APPROVAL`, `CONTRACT_APPROVAL`, `RMA_APPROVAL`, `PAYMENT_REVERSAL`, `CREDIT_OVERRIDE`, `CREDIT_LIMIT_CHANGE`, `CUSTOMER_MERGE`, `OWNER_REASSIGN`); fixture additive r3; tenant fallback `qa-s14-fb` |
| AC liên quan | AC-08, AC-10, AC-12, AC-14, AC-21, AC-26 |
| Kết quả | **Fail** (`BUG-827` **Open** — đạt gán role holder + 4/8 workflow duyệt được; 3/8 workflow không có đường duyệt HTTP/UI → **Finding A** = `BUG-828`; UI duyệt Hợp đồng/RMA không khả dụng → **Finding B** = `BUG-829`; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đối chiếu `IamDirectoryPortImpl.listUsersByRole` trên backend thật + SQL trực tiếp `user_roles`/`roles`/`users` | 5 role trả đúng user active trong tenant | SQL khớp API: `SALES_MANAGER`→uid `…0004`, `CFO`→`…0007`, `BRANCH_MANAGER`→`…0005`, `CRM_ADMIN`→`…0010`, `AR_ACCOUNTANT`→`…0006` | Pass |
| 2 | Tạo task cho 8 workflow, đọc `assignees` | Gán role holder; không còn `admin`/`admin2`; owner không manager vẫn gán role holder | 8/8 assignee đúng role holder (`DISCOUNT`→salesmgr, `CONTRACT`/`PAYMENT_REVERSAL`/`CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`→cfo, `RMA`→branchmgr, `CUSTOMER_MERGE`→crmadmin, `OWNER_REASSIGN`→salesmgr), không chứa admin/admin2; `empSalesRep.manager_employee_id=NULL` vẫn gán branchmgr | Pass |
| 3 | Tenant fallback `qa-s14-fb` (không có role holder active): tạo/submit hợp đồng → đọc assignees → `TENANT_OWNER` duyệt qua workflow API | Assignees gồm `TENANT_ADMIN` + `TENANT_OWNER`; loại CFO inactive + CFO tenant QA; owner duyệt 200 → hợp đồng ACTIVE | Assignees `["…fb-admin","…fb-owner"]`; không chứa `qa-s14-fb-cfo-inactive` hay CFO tenant QA; `fb-owner` 200 `WORKFLOW_TASK_ACTION_SUCCESS`; hợp đồng `ACTIVE` | Pass |
| 4 | `DISCOUNT_APPROVAL`: maker tự duyệt → salesmgr duyệt qua CRM approval-action; UI desktop + mobile | Maker 403 `SOD_VIOLATION`; salesmgr 200 `APPROVED`; UI drawer pending → nút Duyệt/Từ chối hoạt động → ĐÃ DUYỆT; mobile overflow 0, 1 `<h1>`, touch ≥40, 0 console.error | maker 403 `SOD_VIOLATION`; salesmgr 200 `CRM_QUOTATION_APPROVAL_ACTION_SUCCESS` `APPROVED`; UI `QUO-00022` pending → duyệt → `ĐÃ DUYỆT`, nút duyệt biến mất; mobile `390×844` overflow 0, h1=1, touch 92/0 bad; 0 console.error | Pass |
| 5 | `CONTRACT_APPROVAL`: `admin2` thử duyệt → `CFO` duyệt qua CRM approval-action; UI drawer trước/sau duyệt | `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE` (fallback chỉ khi không có role holder); CFO 200 `ACTIVE`; UI có nút duyệt; sau duyệt hiển thị ĐANG HIỆU LỰC | `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200 `CRM_CONTRACT_APPROVAL_ACTION_SUCCESS` `ACTIVE`; UI drawer pending hiển thị panel "PHÊ DUYỆT HỢP ĐỒNG / Chưa có công việc phê duyệt đang chờ cho hợp đồng này." (`unavailable=1`, `submitBtn=0`) → **Finding B Fail**; sau API duyệt UI `ĐANG HIỆU LỰC`, nút duyệt biến mất; 0 console.error | **Fail** (Finding B) |
| 6 | `RMA_APPROVAL`: `BRANCH_MANAGER` duyệt qua CRM approval-action; UI drawer trước/sau duyệt | Branchmgr 200 `APPROVED_WAIT_INVENTORY`; UI có nút duyệt; sau duyệt CHỜ NHẬP KHO | Branchmgr 200 `CRM_RMA_APPROVAL_ACTION_SUCCESS` `APPROVED_WAIT_INVENTORY`; UI drawer `RMA-00009` pending hiển thị "Chưa có công việc phê duyệt đang chờ cho phiếu trả hàng này." (`unavailable=1`, `submitBtn=0`) → **Finding B Fail**; sau API duyệt UI `CHỜ NHẬP KHO`; 0 console.error | **Fail** (Finding B) |
| 7 | `PAYMENT_REVERSAL`: `CFO` duyệt qua CRM reversal-action | CFO 200 `REVERSED` | CFO 200 `CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS` `REVERSED` | Pass |
| 8 | `CREDIT_OVERRIDE`: đơn vượt hạn mức `SO-00019` PENDING_APPROVAL; `CFO` / `admin2` / `admin` thử duyệt qua workflow API; UI drawer đơn tab Phê duyệt | CFO (role holder) duyệt được 200; UI có nút duyệt | CFO 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` (thiếu `workflow:task:action`); `admin2`/`admin` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CRM không có endpoint approval-action cho credit override; UI tab Phê duyệt chỉ có bước "GỬI DUYỆT", `approveButtons=0` → task kẹt | **Fail** (Finding A) |
| 9 | `CREDIT_LIMIT_CHANGE`: yêu cầu tăng hạn mức PENDING_APPROVAL; `CFO` / `admin2` thử duyệt workflow API | CFO duyệt được 200 | CFO 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; không có endpoint approval-action → task kẹt | **Fail** (Finding A) |
| 10 | `CUSTOMER_MERGE`: merge account nguồn có receivable mở → PENDING_APPROVAL; `CRM_ADMIN` / `admin2` thử duyệt workflow API | CRM_ADMIN duyệt được 200 | `crmadmin` 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; không có endpoint approval-action → task kẹt | **Fail** (Finding A) |
| 11 | `OWNER_REASSIGN`: gọi `POST /accounts/{id}/reassign` | Quan sát đường kích hoạt HTTP | Reassign trực tiếp 200 `CRM_ACCOUNT_REASSIGNED`; không có trigger HTTP mở workflow `OWNER_REASSIGN` (chỉ có trong integration test) — **quan sát C** | Pass (quan sát) |

**Bằng chứng**

![Hình 86 — R-02 — CFO mở drawer Hợp đồng chờ duyệt](evidence/qa-2026-12-23-r3/r3-06-cfo-contract-pending.png)

*Hình 86 — R-02 — `CFO` mở drawer hợp đồng `CTR-00019` trạng thái CHỜ DUYỆT.*

![Hình 87 — R-02 — Drawer Hợp đồng báo chưa có công việc phê duyệt (Finding B)](evidence/qa-2026-12-23-r3/r3-07-cfo-contract-ui-approval-unavailable.png)

*Hình 87 — R-02 — Tab Phê duyệt của drawer Hợp đồng: "Chưa có công việc phê duyệt đang chờ cho hợp đồng này." — không có nút Duyệt/Từ chối (Finding B).*

![Hình 88 — R-02 — Hợp đồng ACTIVE sau khi CFO duyệt qua API](evidence/qa-2026-12-23-r3/r3-08-cfo-contract-approved-api.png)

*Hình 88 — R-02 — Sau khi `CFO` duyệt qua CRM approval-action (200), drawer hiển thị ĐANG HIỆU LỰC, nút duyệt biến mất.*

![Hình 89 — R-02 — BRANCH_MANAGER mở drawer RMA-00009 chờ duyệt](evidence/qa-2026-12-23-r3/r3-09-branchmgr-rma-pending.png)

*Hình 89 — R-02 — `BRANCH_MANAGER` mở drawer `RMA-00009` trạng thái CHỜ DUYỆT.*

![Hình 90 — R-02 — Drawer RMA báo chưa có công việc phê duyệt (Finding B)](evidence/qa-2026-12-23-r3/r3-10-branchmgr-rma-ui-approval-unavailable.png)

*Hình 90 — R-02 — Tab Phê duyệt của drawer RMA: "Chưa có công việc phê duyệt đang chờ cho phiếu trả hàng này." — không có nút Duyệt/Từ chối (Finding B).*

![Hình 91 — R-02 — RMA chuyển CHỜ NHẬP KHO sau khi BRANCH_MANAGER duyệt qua API](evidence/qa-2026-12-23-r3/r3-11-branchmgr-rma-approved-api.png)

*Hình 91 — R-02 — Sau khi `BRANCH_MANAGER` duyệt qua CRM approval-action (200), drawer hiển thị CHỜ NHẬP KHO.*

![Hình 92 — R-02 — SALES_MANAGER mở drawer báo giá chờ duyệt QUO-00022](evidence/qa-2026-12-23-r3/r3-12-salesmgr-quotation-pending.png)

*Hình 92 — R-02 — `SALES_MANAGER` mở drawer báo giá `QUO-00022` CHỜ DUYỆT: tab Duyệt có nút Duyệt/Từ chối.*

![Hình 93 — R-02 — SALES_MANAGER duyệt báo giá thành công trên UI (ĐÃ DUYỆT)](evidence/qa-2026-12-23-r3/r3-13-salesmgr-quotation-approved.png)

*Hình 93 — R-02 — Sau khi `SALES_MANAGER` duyệt trên drawer: trạng thái ĐÃ DUYỆT, nút duyệt biến mất.*

![Hình 94 — R-02 — Mobile 390×844: SALES_MANAGER mở báo giá chờ duyệt](evidence/qa-2026-12-23-r3/r3-14-mobile-salesmgr-quotation-pending.png)

*Hình 94 — R-02 — Mobile `390×844`: drawer báo giá chờ duyệt có nút Duyệt/Từ chối, overflow 0, 1 `<h1>`, touch 92/0 bad.*

![Hình 95 — R-02 — Mobile 390×844: báo giá ĐÃ DUYỆT sau thao tác duyệt](evidence/qa-2026-12-23-r3/r3-15-mobile-salesmgr-quotation-approved.png)

*Hình 95 — R-02 — Mobile `390×844`: sau khi duyệt, báo giá hiển thị ĐÃ DUYỆT, 0 console.error.*

![Hình 96 — R-02 — Đơn SO-00019 chờ duyệt credit override: tab Phê duyệt không có nút duyệt (Finding A)](evidence/qa-2026-12-23-r3/r3-20-order-credit-override-pending-no-approval.png)

*Hình 96 — R-02 — `TENANT_ADMIN` mở `SO-00019` CHỜ DUYỆT (credit override): tab Phê duyệt chỉ có bước GỬI DUYỆT, không có nút duyệt (`approveButtons=0`) — Finding A.*

#### R-03 — Regression smoke sau fix IR-01/IR-02

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN`, `AUDITOR`, mobile `390×844` / Xác nhận luồng chính CRM không hồi quy sau PR #185 |
| Tiền điều kiện | Baseline `73cf7c4f`, tenant `qa-s14-crm`, fixture additive r3 |
| AC liên quan | AC-03, AC-05, AC-19, AC-20, AC-30, AC-33 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đăng nhập 11 user + permission matrix; API regression (`settings` restore, main CRM API, audit ALL cũ, salesmgr duyệt quotation cũ) | 11/11 200; 4/4 regression check Pass | 11/11 200; `regression.settings.restored`, `regression.main-crm-api`, `regression.audit-all-old`, `regression.salesmgr-old-approval` Pass | Pass |
| 2 | Admin mở `/settings/apps/crm/leads` | 63 dòng (additive), 1 `<h1>`, footer trong viewport, overflow 0, 0 raw key/emoji, nút tạo hiển thị | rows=63, h1=1, footerVisible=true, overflow=0, rawKey=[], emoji=[], createBtn=1 | Pass |
| 3 | Admin mở Customer 360 `ACC-S14-001` | 4 KPI, 5 rổ tuổi nợ | kpi=4, buckets=[true,true,true,true,true] | Pass |
| 4 | `AUDITOR` mở `/leads` | Đọc được danh sách, không nút tạo | rows=63, createBtn=0 | Pass |
| 5 | Mobile `390×844` mở `/leads` | 63 dòng, 1 `<h1>`, footer visible, overflow 0, touch ≥40 | rows=63, h1=1, footerVisible=true, overflow=0, touch=182/0 bad | Pass |
| 6 | Static cache/served==local (`static-check-v3.mjs`) | 58/58 Pass, token `c7c511cb9cb9192e`, served==image dist | 58/58 Pass; index md5 `da61048471c7987d2db93934045b845e`; 11/11 `main.js` + styles + crm i18n khớp artifact; token `c7c511cb9cb9192e`; `hostOnlySelectors=80`, `imageOnlySelectors=0` | Pass |

**Bằng chứng**

![Hình 97 — R-03 — Admin Leads 63 dòng sau rebuild baseline 73cf7c4f](evidence/qa-2026-12-23-r3/r3-16-admin-leads-regression.png)

*Hình 97 — R-03 — Admin `/settings/apps/crm/leads`: 63 dòng (additive), 1 `<h1>`, footer trong viewport, 0 raw key/emoji.*

![Hình 98 — R-03 — Customer 360 ACC-S14-001: 4 KPI, 5 rổ tuổi nợ](evidence/qa-2026-12-23-r3/r3-17-admin-customer360-regression.png)

*Hình 98 — R-03 — Customer 360 `ACC-S14-001`: 4 KPI, 5 rổ tuổi nợ hiển thị đúng.*

![Hình 99 — R-03 — AUDITOR chỉ đọc danh sách Leads, không nút tạo](evidence/qa-2026-12-23-r3/r3-18-auditor-leads-readonly.png)

*Hình 99 — R-03 — `AUDITOR` mở `/leads`: 63 dòng, không nút tạo.*

![Hình 100 — R-03 — Mobile 390×844 Leads: footer hiển thị, overflow 0, touch 182/0 bad](evidence/qa-2026-12-23-r3/r3-19-mobile-leads-regression.png)

*Hình 100 — R-03 — Mobile `390×844` `/leads`: 63 dòng, 1 `<h1>`, footer trong viewport, overflow 0, touch 182 control/0 bad.*

## 5. Defect phát hiện

| ID | Severity | Mô tả | Bước tái hiện | Expected / Actual | Trạng thái | Retest |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| [`BUG-810`](../07_items/BUG-810_crm_own_data_scope_user_id_vs_employee_id.md) | **High** | Data scope `OWN` so sánh user id với `owner_employee_id` → Sales Rep/CS không thấy bản ghi của chính mình | Login `salesrep`, tạo lead → `/leads` 0 dòng; GET own 404; `cs` tickets 0 | Expected: thấy bản ghi của mình; Actual: 0/404 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: scope 15/15 + UI F8 rows 37/2; `CrmOwnDataScopeIntegrationTest` 2/2) |
| [`BUG-811`](../07_items/BUG-811_crm_form_schema_ui_entity_type_400.md) | **High** | UI gọi form schema bằng short name → 400 `CRM_INVALID_ENUM`, form động rỗng, 8 `console.error` | Mở drawer CRM | Expected: 200 schema + form động; Actual: 400 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: schema 8/8 `CRM_*` 200, 7 drawer form động, 0 console.error) |
| [`BUG-812`](../07_items/BUG-812_crm_doc_output_email_history_size10_400.md) | **High** | Drawer `doc-output` gọi email list `size=10` → 400 `CRM_INVALID_PAGE_SIZE`, lịch sử email không tải | Mở drawer `doc-output` | Expected: size hợp lệ 200 + lịch sử; Actual: 400 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: `/crm/emails?size=20` 200, emailRows=22, 0 console.error) |
| [`BUG-813`](../07_items/BUG-813_crm_sidebar_raw_i18n_keys.md) | Medium | Sidebar Core hiển thị raw key `CRM_SCREEN_TITLE`, `CRM_MENU_*` | Mở bất kỳ màn CRM | Expected: nhãn dịch; Actual: raw key | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: host vi/en có CRM keys, scan 22 màn `rawKeyScreens=[]`) |
| [`BUG-814`](../07_items/BUG-814_crm_short_viewport_table_footer_unreachable.md) | **High** | `911×433`/`840×560`: toolbar 301px → vùng cuộn 0, footer ngoài viewport, trang không cuộn | Mở `/leads`, `/orders` ở viewport thấp | Expected: footer trong viewport, vùng cuộn ≥200px; Actual: footer 569/598, scroller 0 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: 911×433 scroller 200/139, footer 378–420; 840×560 327/266, footer 505–547; viewport matrix 169/169; `BUG-822`/`BUG-823` Verified) |
| [`BUG-815`](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) | Medium | Kho `bin_mode=SIMPLE`: availability 5 vs reservation 0 → CRM confirm 422; workaround `bin_mode=NONE` | Tạo kho bin SIMPLE + nhập 5 SKU + confirm SO → 422 | Expected: confirm được/khớp availability; Actual: 422 | **Open — Deferred** (PM decision 2026-12-23: Sprint 15 backlog + Architect; workaround `bin_mode=NONE`; owner `sdlc-developer`; không chặn QA Pass) | Không retest sửa theo PM decision; SO merge retest 2 dùng kho `WH-QA-HCM` `bin_mode=NONE` thành công |
| [`BUG-816`](../07_items/BUG-816_crm_forget_context_branch_reapplied.md) | Medium | Forget xóa `context` + URL nhưng giữ `filters.branch_id` → màn kế tiếp tái áp chi nhánh | `/leads?branch=<CN-HCM>` → `#crm-context-btn-forget` → `/orders` | Expected: không còn branch; Actual: `?branch=` | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: `ctx.forget*` Pass) |
| [`BUG-817`](../07_items/BUG-817_crm_invalid_remembered_context_not_validated.md) | Medium | Ngữ cảnh nhớ chứa chi nhánh không tồn tại vẫn áp vào URL + request (0 dòng), không dọn | Gán `context.branch_id=…999`, mở `/leads` | Expected: bỏ qua, 0 request sai, dọn memory; Actual: áp `?branch=…999`, rows 0 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: invalid branch/pipeline fallback Pass, rows 58/3, `badReqs=[]`, memory sạch) |
| [`BUG-818`](../07_items/BUG-818_crm_root_alias_hydration_two_overview_requests.md) | Medium | Root/alias hydrate `/home` replace nhưng gọi 2× `GET /crm/overview` | Mở từng URL trong tab mới | Expected: 1 overview, 0 push; Actual: 2 overview | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: overview=1, push=0, replace đúng) |
| [`BUG-819`](../07_items/BUG-819_crm_info_banner_border_info_utility_missing.md) | Low | Utility `border-info/40` không sinh do thiếu token `--color-info`; banner viền mặc định | Đối chiếu CSS serve | Expected: selector tồn tại; Actual: 0 selector `border-info` | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: CSS serve có `border-accent\/40`, 0 `border-info`; banner computed border đúng) |
| [`BUG-820`](../07_items/BUG-820_crm_customer360_ar_bucket_raw_key_duplicate_id.md) | Medium | Customer 360 AR bucket đọc `bucket.bucket` → 5 raw key + 5 ID trùng; số tiền đúng | Mở Customer 360 overview | Expected: 5 nhãn dịch, ID duy nhất; Actual: raw key ×5, ID trùng ×5 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: 5 nhãn dịch, 5 ID duy nhất, 0 raw key, 0 ID trùng) |
| [`BUG-821`](../07_items/BUG-821_crm_sod_guard_user_id_vs_employee_id.md) | **High** | SoD guard so user id với employee id → owner ≠ creator vẫn tự duyệt được quotation/contract/merge/reassign | Owner (≠ creator) tự duyệt; reassign về chính mình | Expected: 403 `SOD_VIOLATION`; Actual: cho phép | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: `CrmSodGuardIntegrationTest` 5/5; API `sod.*` 18/18) |
| [`BUG-822`](../07_items/BUG-822_crm_840x700_table_scroll_region_below_200px.md) | Medium | `840×700`: toolbar 301px, toggle ẩn → vùng cuộn bảng 89px (< 200px) trên Leads/Orders | Mở `/leads` hoặc `/orders` ở `840×700` | Expected: vùng cuộn ≥200px mặc định; Actual: 89px | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — image `d5e1542ae1a9`/`8b7d34223576`, token `c7c511cb9cb9192e`: toggle hiển thị, toolbar 0, scroller **467px** mặc định / **406px** filters-open, footer 645–687; viewport matrix 169/169; `vp-840x700-leads.png`, `vp-840x700-leads-filters-open.png`, `probe-840x700-leads.png` |
| [`BUG-823`](../07_items/BUG-823_crm_mobile_filters_open_footer_clipped_scroller_zero.md) | **High** | Mobile `390×844` mở filters (`?filters=1`): footer 757–867 bị cắt, scroller 0, bảng 2278px không cuộn tới được | Mở `/leads?filters=1` ở `390×844` | Expected: footer hiển thị đủ + bảng cuộn được; Actual: footer cắt 23px, scroller 0 | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — `390×844` `?filters=1`: toolbar 169px tự cuộn, scroller **206px** (scrollH 2638), cuộn tới dòng cuối `scrollTop=2432` `lastRowVisible=true`, footer **725–835 ≤ 844**, overflow 0, touch 172/0 bad, 0 console.error; default 390×844 footer 725–835/scroller 375; `vp-390x844-filters-open.png`, `probe-390x844-filters-open.png` |
| [`BUG-824`](../07_items/BUG-824_crm_email_outbox_timeline_activity_missing.md) | Medium | Gửi email qua drawer không ghi Customer 360 Activity Timeline: outbox `doctpl.email.sent` có `source_module='core'` → `CrmDoctplEventHandler.supports()` false; `crm_activities` 0 `EMAIL` | Gửi email qua drawer → mở Customer 360 tab Hoạt động | Expected: activity `EMAIL`/`EMAIL_SENT`; Actual: `total=0`, outbox DELIVERED nhưng CRM không xử lý | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — email mới qua drawer → outbox `source_module='document-template'` `DELIVERED`, `crm_processed_events` 1 dòng, `crm_email_logs` `SENT`, activity `EMAIL`/`EMAIL_SENT` API + Customer 360 UI; replay idempotent (11/18/1 trước=sau); duplicate idempotency key cùng log; `doctpl.output.issued` render mới → processed + link `template_code=QA_BAO_GIA`; Core `ModuleOutboxDispatcherTest` 3/3 + CRM `CrmOutboxIdempotencyIntegrationTest` 4/4; `bug824-r2-*.png`, `f34` |
| [`BUG-825`](../07_items/BUG-825_crm_doc_output_drawer_uuid_template_code_422.md) | Medium | Drawer `doc-output` tự chọn `template_code` UUID từ lịch sử → gửi email 422 `CRM_DOCUMENT_TEMPLATE_UNAVAILABLE`; dropdown hiện UUID | Mở drawer không `templateId` sau khi có link lịch sử UUID → Gửi Email | Expected: chọn mã mẫu hợp lệ/gửi `template_id`, 200; Actual: 422, chọn `QA_BAO_GIA` mới 200 | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — không tự chọn/không hiển thị raw UUID; mặc định `template_code:null`+`template_id:null` → 200; `?templateId=<uuid>` nhãn ẩn, render/email `template_code:null`+`template_id:<uuid>` → 200; mã `QA_BAO_GIA` → 200; 0 console.error; probe-825 10/10; `CrmDocumentApiIntegrationTest` 4/4; `bug825-r2-*.png`, `f35` |
| [`BUG-826`](../07_items/BUG-826_crm_audit_api_missing_data_scope.md) | **High** | Audit API không áp Data Scope: vai trò scoped đọc/export được audit ngoài team/branch; token export không gắn actor (`IR-01`, `REV-S14-004`) | User `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` gọi 6 endpoint audit cho entity ngoài scope; tải token export bằng user khác | Expected: scope theo caller, ngoài scope 404/0 dòng, token issuer-only; Actual (trước fix): dữ liệu ngoài scope, token dùng chung | **Verified** | **QA retest vòng 3 2026-12-23 (`TR-S14-001` 1.3)** — baseline `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6`: 3 role scoped × 11 check Pass (approvals/diffs lọc scope, ngoài scope 404 `CRM_ENTITY_NOT_FOUND` hoặc 0 dòng, export lọc scope); 5 role ALL × 7 check Pass giữ hành vi cũ; `SALES_REP` 403 ×6; token issuer-only (4 actor khác 404 `CRM_EXPORT_NOT_FOUND`, no-auth 401), Redis key actor-scoped TTL 900s, old key absent, `no-store`/`text/csv`; UI branchmgr/auditor audit + export Pass; `CrmAuditApiIntegrationTest` 5/5; ảnh `r3-01`–`r3-05` |
| [`BUG-827`](../07_items/BUG-827_crm_workflow_role_users_missing_roles.md) | Medium | Gán người duyệt workflow theo role không tới user giữ role thực tế (CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER) (`IR-02`, `REV-S14-004`) | Tenant có user giữ role nghiệp vụ; tạo task duyệt; role holder duyệt | Expected: role holder là assignee/candidate và duyệt được; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có role holder; Actual (trước fix): role users rỗng, chỉ tenant admin duyệt được | **Open** — đạt một phần: `listUsersByRole` thật trên backend đúng 5 role (tenant-scoped, active); 8/8 workflow gán đúng role holder (không còn admin/admin2); fallback `qa-s14-fb` đúng `TENANT_ADMIN`+`TENANT_OWNER` (loại inactive/khác tenant) và owner duyệt 200; 4/8 workflow role holder duyệt được qua HTTP/UI (`DISCOUNT_APPROVAL` salesmgr UI desktop+mobile, `CONTRACT_APPROVAL` cfo API, `RMA_APPROVAL` branchmgr API, `PAYMENT_REVERSAL` cfo API). **Chưa đạt:** 3/8 workflow (`CREDIT_OVERRIDE`, `CREDIT_LIMIT_CHANGE` → CFO; `CUSTOMER_MERGE` → CRM_ADMIN) không có đường duyệt HTTP/UI (role holder 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin/admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`) → Finding A; UI duyệt Hợp đồng/RMA không khả dụng do DTO thiếu `approval_task_id` → Finding B; `OWNER_REASSIGN` không có trigger HTTP (quan sát C) | **QA retest vòng 3 2026-12-23 (`TR-S14-001` 1.3)** — baseline `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6`: API 3 Fail (`wf.credit-override.cfo-approves-http`, `wf.credit-limit.cfo-approves-http`, `wf.merge.crmadmin-approves-http`); browser 2 Fail (`R2.cfo.contract.ui-approval-available`, `R2.branchmgr.rma.ui-approval-available`); `CrmWorkflowRoleUsersIntegrationTest` (xem §6.1); ảnh `r3-06`–`r3-14`, `r3-20`; chờ Dev/PM xử lý Finding A/B |
| [`BUG-828`](../07_items/BUG-828_crm_workflow_credit_merge_no_approval_path.md) (`Finding A`) | **High** (đề xuất — hồi quy quy trình duyệt) | Sau fix IR-02, `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE` (CFO) và `CUSTOMER_MERGE` (CRM_ADMIN) gán đúng role holder nhưng role holder thiếu `workflow:task:action`, CRM không có endpoint approval-action cho 3 workflow này, `admin`/`admin2` không còn là assignee → không actor nào duyệt được task qua HTTP/UI (trên 1.2 admin/admin2 duyệt được qua workflow API) | Tạo đơn vượt hạn mức → `SO-00019` PENDING_APPROVAL / yêu cầu tăng hạn mức / merge account; CFO/CRM_ADMIN gọi `POST /workflow/tasks/{id}/actions`; admin2 gọi tương tự; mở drawer đơn tab Phê duyệt | Expected: role holder duyệt được 200; Actual: CFO/CRM_ADMIN 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`, admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`, UI `approveButtons=0` | **Open tại baseline `73cf7c4f`** — PM đã cấp `BUG-828`; `sdlc-developer` gửi fix `TASK-818` (commit `02ee7f33`) chờ QA retest `TR-S14-001` 1.4+ (chưa kiểm chứng) | Baseline `73cf7c4f`; `results-api.json` 3 Fail + `results-browser-r3.json` `R2.finding.credit-override-no-ui-approval`; ảnh `r3-20` |
| [`BUG-829`](../07_items/BUG-829_crm_contract_rma_ui_approval_missing_task_id.md) (`Finding B`) | Medium (đề xuất — UI defect, có workaround API) | Drawer Hợp đồng/RMA không hiển thị nút Duyệt/Từ chối khi có task chờ duyệt: `ContractDetailDto`/`SalesReturnDetailDto` thiếu `approval_task_id` (Quotation có) → panel "Chưa có công việc phê duyệt đang chờ…"; role holder nghiệp vụ không có `workflow:task:action` nên không duyệt được từ UI | Role holder mở drawer Hợp đồng/RMA đang PENDING_APPROVAL, xem tab Phê duyệt | Expected: panel duyệt + nút Duyệt/Từ chối; Actual: "Chưa có công việc phê duyệt đang chờ cho hợp đồng/phiếu trả hàng này.", `submitBtn=0` | **Open tại baseline `73cf7c4f`** — PM đã cấp `BUG-829`; `sdlc-developer` gửi fix `TASK-818` (commit `02ee7f33`) chờ QA retest `TR-S14-001` 1.4+ (chưa kiểm chứng) | Baseline `73cf7c4f`; `results-browser-r3.json` 2 Fail; ảnh `r3-07`, `r3-10` |
| Quan sát C — *không tạo bug* | — | `OWNER_REASSIGN` không có trigger HTTP: `POST /crm/accounts/{id}/reassign` thực hiện reassign trực tiếp 200 `CRM_ACCOUNT_REASSIGNED`, không mở workflow; workflow `OWNER_REASSIGN` chỉ được mở qua test nội bộ | Gọi reassign endpoint | Expected (theo quan sát): ghi nhận đường kích hoạt; Actual: reassign trực tiếp 200 | Quan sát — ghi §8 | Baseline `73cf7c4f`; `wf.owner-reassign.http-trigger-absent`; `CrmWorkflowRoleUsersIntegrationTest` |

Không đóng Sprint khi còn Critical/High. Giữ lịch sử Fail/Blocked cũ khi retest. **Lượt retest vòng 3 (`1.3`): `BUG-826` Verified; `BUG-827` Open (đạt một phần); 0 Critical mở; 1 High mới `BUG-828` (`Finding A`) + 1 Medium mới `BUG-829` (`Finding B`) + `BUG-827` Medium Open + `BUG-815` Medium Open-Deferred; AC 33 Pass / 1 Fail (`AC-21`); 3 flow r3: 2 Pass / 1 Fail → QA verdict Fail.** PM đã cấp `BUG-828`/`BUG-829`; `sdlc-developer` gửi fix `TASK-818` (commit `02ee7f33`) — chưa kiểm chứng, chờ QA retest `TR-S14-001` 1.4+ theo work order mới. PM Gate DoD, independent reviewer và Owner acceptance vẫn **Pending**.

## 6. Kiểm chứng bổ trợ

### 6.1. Backend tests — PostgreSQL 16 + Redis 7 thật (không H2/mock DB)

Môi trường: PostgreSQL 16 `openerp-postgres-primary` + Redis 7.2 `openerp-redis`; DB/Redis QA4 riêng của lượt retest vòng 3 (không đụng DB test của task khác; `PG_VERSION` các DB protected không đổi — trừ 4 harness `_807_*` hardcode, xem deviation). Log: `.tmp/qa-s14-r3/logs/01..11*.log`, `00-summary.txt`, `00-protected-dbs-before/after.txt`, `pgversion-check.txt`.

| Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 01 | `mvn -B -f plugins/pom.xml -DskipTests install` | — | BUILD SUCCESS | Cài reactor module từ baseline `73cf7c4f` (10:40:51–10:48:26 +07) |
| 02 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa4_crm -Dcrm.test.redis.index=3 -Dcrm.db.append=openerp_test_s14_qa4_append -Dcrm.db.backfill=openerp_test_s14_qa4_backfill -Dcrm.db.rls=openerp_test_s14_qa4_rls test` | `openerp_test_s14_qa4_crm` (+ `_qa4_append`, `_qa4_backfill`, `_qa4_rls`) + Redis `/3` | **83/83 Pass** — 23 class, 0 Fail/Error/Skipped (51:38) | Breakdown bên dưới; gồm `CrmAuditApiIntegrationTest` **5/5** + `CrmWorkflowRoleUsersIntegrationTest` **3/3**; `-Duser.timezone=UTC`, không flake |
| 03 | `mvn -B -f plugins/pom.xml -pl inventory -Dtest=InventoryInProcessApiIntegrationTest -Dinv.test.db=openerp_test_s14_qa4_inv -Dinv.test.redis.index=8 test` | `openerp_test_s14_qa4_inv` + Redis `/8` | **5/5 Pass** | |
| 04 | `mvn -B -f plugins/pom.xml -pl document-template -Dtest=DocumentTemplateContractsIntegrationTest test` | `openerp_test_s14_807_doctpl` + Redis `/9` | **9/9 Pass** | Harness hardcode DB/Redis (deviation `_807_*`) |
| 05 | `mvn -B -f plugins/pom.xml -pl form -Dtest=FormDefinitionQueryContractsIntegrationTest test` | `openerp_test_s14_807_form` + Redis `/12` | **5/5 Pass** | Harness hardcode (deviation `_807_*`) |
| 06 | `mvn -B -f plugins/pom.xml -pl workflow -Dtest=WorkflowCrmContractsIntegrationTest test` | `openerp_test_s14_807_workflow` + Redis `/11` | **8/8 Pass** | Harness hardcode (deviation `_807_*`) |
| 07 | `mvn -B -f plugins/pom.xml -pl in-app-notification -Dtest=CrmNotificationEventHandlerIntegrationTest test` | `openerp_test_s14_807_notification` + Redis `/10` | **5/5 Pass** | Harness hardcode (deviation `_807_*`) |
| 08 | `mvn -B -f src/backend/pom.xml test -Dtest=ModuleBoundaryArchitectureTest,ModuleRegistryTest -DfailIfNoTests=false` | — (plain JUnit) | **12/12 Pass** (`ModuleBoundaryArchitectureTest` 6 + `ModuleRegistryTest` 6) | |
| 09 | `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s14_qa4_be QUARKUS_DATASOURCE_USERNAME=<.env> QUARKUS_DATASOURCE_PASSWORD=<.env> OPENERP_TEST_REDIS_HOSTS=redis://:***@localhost:6379/3 mvn -B -f src/backend/pom.xml test -Dtest=ModuleFoundationIntegrationTest -DfailIfNoTests=false` | `openerp_test_s14_qa4_be` (drop/create trước khi chạy) + Redis `/3` | **4/4 Pass** | `/3` chạy tuần tự sau CRM |
| 10 | `mvn -B -f src/backend/pom.xml test -Dtest=UnifiedSchemaRlsTest -DfailIfNoTests=false` | DB test tự tạo/drop (`openerp_test_s22_w1_rls`/`_backfill`) | **11/11 Pass** | |
| 11 | `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s14_qa4_core QUARKUS_DATASOURCE_USERNAME=<.env> QUARKUS_DATASOURCE_PASSWORD=<.env> OPENERP_TEST_REDIS_HOSTS=redis://:***@localhost:6379/8 mvn -B -f src/backend/pom.xml test -Dtest='ModuleOutboxDispatcherTest,InventoryOutboxPublisherIntegrationTest,ModuleEventFlowIntegrationTest' -DfailIfNoTests=false -Duser.timezone=UTC` | `openerp_test_s14_qa4_core` (drop/create trước khi chạy) + Redis `/8` | **6/6 Pass** (`ModuleOutboxDispatcherTest` 3 + `InventoryOutboxPublisherIntegrationTest` 1 + `ModuleEventFlowIntegrationTest` 2) | `/8` chạy tuần tự sau inventory |
| — | **Tổng** | — | **148/148 Pass — 0 Fail / 0 Error / 0 Skipped** | 11/11 bước `EXIT=0` (`logs/00-summary.txt`, 10:40:51–12:04:33 +07) |

- **CRM 23 class / 83 test** (`logs/02-crm-suite.log`): `CrmAccountApiIntegrationTest` 7, `CrmApiContractIntegrationTest` 6, `CrmAuditApiIntegrationTest` **5**, `CrmContractArApiIntegrationTest` 2, `CrmCreditConcurrencyIntegrationTest` 1, `CrmDocumentApiIntegrationTest` 4, `CrmFormIntegrationTest` 2, `CrmLeadApiIntegrationTest` 8, `CrmOpportunityApiIntegrationTest` 2, `CrmOutboxIdempotencyIntegrationTest` 4, `CrmOwnDataScopeIntegrationTest` 2, `CrmQuotationApiIntegrationTest` 3, `CrmReportApiIntegrationTest` 1, `CrmRmaApiIntegrationTest` 2, `CrmRolePermissionIntegrationTest` 5, `CrmSalesOrderApiIntegrationTest` 3, `CrmSettingsApiIntegrationTest` 5, `CrmSodGuardIntegrationTest` 5, `CrmTicketApiIntegrationTest` 2, `CrmWorkflowRoleUsersIntegrationTest` **3**, `db.CrmAppendOnlyIntegrationTest` 3, `db.CrmMigrationBackfillIntegrationTest` 2, `db.CrmRlsIntegrationTest` 6. So với 1.2: +2 test audit +3 test workflow role users, +1 class.
- Script điều phối: `.tmp/qa-s14-r3/backend-r3.sh`; log từng bước `.tmp/qa-s14-r3/logs/01..11*.log`; quét `BUILD FAILURE|Failures: [1-9]|Errors: [1-9]` trên toàn bộ log = không có.
- **Lưu ý `CrmWorkflowRoleUsersIntegrationTest` 3/3 Pass:** `roleHoldersReceiveAndApproveAllCrmWorkflows` duyệt bằng `workflowPort.act(...)` + gọi thẳng `workflowHandler.handle(...)` (bỏ qua REST `@RequirePermission("workflow:task:action")` và CRM approval-action), nên không phát hiện Finding A; đường HTTP/UI thật được kiểm ở §6.2/§4.15 và Fail 3 API + 2 browser check.
- **Deviation `_807_*` (ghi rõ):** 4 contract harness (`DocumentTemplateContractsIntegrationTest`, `FormDefinitionQueryContractsIntegrationTest`, `WorkflowCrmContractsIntegrationTest`, `CrmNotificationEventHandlerIntegrationTest`) hardcode DB `openerp_test_s14_807_{doctpl,form,workflow,notification}` và tự drop/create khi khởi động; không có property override, QA không được sửa test. QA chạy đủ nhóm test này và ghi nhận 4 DB `_807_*` bị recreate (`PG_VERSION` 2026-12-23 04:44–04:52 UTC); `PG_VERSION` các DB protected khác (`_s13_r4`, `_804`, `_808`, `_809`, `_812_*`, `_814_*`, `_815_*`, `_816_*`, `_817_*`, `_qa_*`, `_qa2_*`, `_qa3_*`) **không đổi** (đều cũ hơn 2026-12-23 03:40 UTC — `.tmp/qa-s14-r3/logs/pgversion-check.txt`).
- **Ghi chú PG dùng chung:** mtime thư mục `base/<oid>` trong `00-protected-dbs-before/after.txt` đổi ở một số DB protected vì container PostgreSQL dùng chung có hoạt động song song ngoài QA trong lúc chạy (ví dụ `openerp_test_s14_818_crm/_818_pm/_818_reg2/_818_so` được tiến trình khác tạo 04:56–05:04 UTC; không script QA r3 nào tham chiếu `818`); kiểm tra tin cậy là `PG_VERSION` (không đổi). Không có lệnh QA nào kết nối các DB protected ngoài 4 harness `_807_*`.
- **Timezone:** CRM suite và Core event chạy với `-Duser.timezone=UTC` để tránh flake `CrmAuditApiIntegrationTest` dùng `LocalDate.now()` local vs ngày UTC.

### 6.2. API checks (stack đã deploy, tenant `qa-s14-crm` + `qa-s14-fb`)

`node .tmp/qa-s14-r3/api-r3.mjs` → `.tmp/qa-s14-r3/results-api.json`: **143 check — 140 Pass / 3 Fail** (lượt 1.2: 136/136 Pass — lịch sử §10). Log `.tmp/qa-s14-r3/logs/api-r3.log`.

- Đăng nhập 11 user: 11/11 200, permission/`crm:*` đúng ma trận (183/63, 183/63, 10, 35, 42, 48, 26, 33, 19, 25, 63); `crm:audit:read=true` cho auditor/cfo/crmadmin/salesmgr/branchmgr/ar, `salesrep=false`; `workflow:task:action` chỉ `admin`/`admin2` (quan sát dùng phân tích BUG-827).
- Audit scope (`BUG-826`): 3 role scoped (salesmgr TEAM, branchmgr BRANCH, ar BRANCH) × 11 check Pass — approvals 200 total 73 có HĐ HN không HCM; field-diffs 200 total 545 có `ACC-S14-001` không HCM; filter ngoài scope `total=0`; lineage in-scope 200 nodes 2 edges 2; lineage ngoài scope 404 `CRM_ENTITY_NOT_FOUND`; bundle in-scope 200; bundle ACCOUNT/CONTRACT/LEAD ngoài scope 404; bundle unknown 404 fail-closed; export toàn bộ 200 rowCount 626 không HCM có HN; export entity ngoài scope 200 header-only 0 dòng; download 200. 5 role ALL (auditor/cfo/crmadmin/admin/admin2) × 7 check Pass — approvals 200 total 83 có HCM+HN; diffs 200 total 673; lineage/bundle ngoài scope + unknown 200; export 200 rowCount 825. `SALES_REP` × 6 check 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`.
- Token export: issuer download 200 CSV 326 byte có `ACC-S14-003`; `Cache-Control: no-store`, `Content-Type: text/csv`; actor khác (admin2/salesmgr/cfo/crmadmin) 404 `CRM_EXPORT_NOT_FOUND`; no-auth 401 `UNAUTHORIZED`; Redis key `crm:audit:export:<tenant>:<actor>:<token>` TTL 900s, key cũ `tenant:token` không tồn tại.
- Workflow role holders (`BUG-827`): `sql.listUsersByRole.*` 5/5 khớp SQL trực tiếp; assignees 8/8 workflow đúng role holder (không admin/admin2); `DISCOUNT_APPROVAL` maker 403 `SOD_VIOLATION` → salesmgr 200 `APPROVED`; `CONTRACT_APPROVAL` `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE` → cfo 200 `ACTIVE`; `RMA_APPROVAL` branchmgr 200 `APPROVED_WAIT_INVENTORY` (owner không manager vẫn gán); `PAYMENT_REVERSAL` cfo 200 `REVERSED`; **3 Fail:** `wf.credit-override.cfo-approves-http` (cfo 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin2/admin 403 `WORKFLOW_TASK_NOT_ASSIGNEE`), `wf.credit-limit.cfo-approves-http` (cfo 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`), `wf.merge.crmadmin-approves-http` (crmadmin 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`); `wf.owner-reassign.http-trigger-absent` quan sát.
- Fallback tenant `qa-s14-fb`: login admin/owner 200; bootstrap workflow 200; tạo account 200; submit contract `PENDING_APPROVAL`; assignees chỉ `fb TENANT_ADMIN` + `fb TENANT_OWNER` (loại CFO inactive + CFO tenant QA); `fb-owner` duyệt workflow API 200 `WORKFLOW_TASK_ACTION_SUCCESS` → contract `ACTIVE` (8/8 check Pass).
- Regression: `regression.settings.restored`, `regression.main-crm-api`, `regression.audit-all-old`, `regression.salesmgr-old-approval` 4/4 Pass.
- **Bổ sung `TENANT_OWNER` (ALL)** — `node .tmp/qa-s14-r3/extra-owner-audit.mjs` → `.tmp/qa-s14-r3/results-extra-owner.json`: **9/9 Pass** trên tenant `qa-s14-fb` (`qa-s14-fb-owner@example.com`, `crm:audit:read=true`): approvals 200 total 5, field-diffs 200 total 13, lineage 200 nodes 1, bundle 200, export+download 200 rowCount 1. Cross-tenant (owner `qa-s14-fb` hỏi audit account thuộc `qa-s14-crm`): lineage/bundle/export 200 nhưng **0 dữ liệu** (nodes 1/edges 0, approvals 0, diffs 0, ledger 0, export row_count 0, CSV 0 dòng dữ liệu) — cùng hành vi "unknown entity" của scope ALL từ 1.2, không rò dữ liệu chéo tenant; ghi nhận quan sát §8.
- Ghi chú: hành vi `admin2` không còn là assignee khi đã có role holder là **thay đổi có chủ đích** theo `TASK-817` (fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có role holder) — `wf.contract.admin2-not-assignee-403` Pass; không phải hồi quy. `AR_ACCOUNTANT` không nằm trong `APPROVER_ROLES` của workflow CRM nào (chỉ kiểm `listUsersByRole(AR_ACCOUNTANT)` + quyền audit BRANCH).

### 6.3. Static cache, build-token, served==local

`node .tmp/qa-s14-r3/static-check-v3.mjs` → `.tmp/qa-s14-r3/static-check-results-v2.json`: **58/58 Pass** trên baseline `73cf7c4f` (image web `89e4e732e2b6`); md5 `index.html`/root hashed/11 module `main.js`+styles/crm i18n và token `c7c511cb9cb9192e` **giống hệt lượt 1.2** (web code không đổi trong PR #185). Bảng dưới giữ số đo 1.2, đã xác nhận lại đúng ở r3:

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Served == Docker image dist | md5 `index.html` `da61048471c7987d2db93934045b845e` (served == artifact); 11/11 module `main.js` md5 khớp (crm `4ef308c2d58b83d1d9ecfa5da7fac4e0`, hostMatch true); 11/11 module `styles.css` khớp (crm `9f1e7df1d11a3b664b0d6ecb69e0444c`); `/modules/crm/i18n/vi.json` `9ff707cfc2913f68d5eaf1c3c9e0f476`, `en.json` `43d4706465ba157b2c5186f3349e69a2` (served==artifact==host); root hashed `main-FJYWFE5V.js` `d8f7126d0990c1098cb2898e0db75b03`, `styles-7HG2JV2N.css` `b1e4387c84195afd69af048da560aa9a` |
| Build-token | Meta `openerp-build-token=c7c511cb9cb9192e` == `styles.css?v=c7c511cb9cb9192e` == sha256(11 module styles theo thứ tự key) `c7c511cb9cb9192e`; link CRM `styles.css?v=c7c511cb9cb9192e`; host local dist token `87d8c2df8df42cf7` (khác token image do Tailwind base — xem dòng dưới) |
| Header cache (đúng 1 header `Cache-Control`) | `/`, `/index.html`, deep link `/apps/crm/home`, `/settings/apps/crm/leads?status=NEW`, `/apps/crm/customers/…/overview`, `/settings/apps/crm`: `no-cache`; `/modules/crm/main.js`, `/modules/crm/styles.css?v=…` (kể cả token cũ `?v=0000000000000000`), `/modules/crm/i18n/{vi,en}.json`, `/i18n/vi.json`, `/favicon.ico`: `no-cache`; root hashed `main-FJYWFE5V.js`: `public, max-age=31536000, immutable` |
| 404 module | `/modules/not-found/main.js` → 404 (không SPA fallback), content-type `text/html`, 153 byte |
| SPA fallback deep link | `/apps/crm/leads?status=NEW`, `/settings/apps/crm/settings` → 200 md5 `index.html` `da61048471c7987d2db93934045b845e` |
| Old-cache | ETag cũ index → 200 md5 hiện hành `da61048471c7987d2db93934045b845e` `no-cache`; token cũ styles → 200 md5 hiện hành `9f1e7df1d11a3b664b0d6ecb69e0444c`; revalidate ETag hiện hành → 304 `no-cache` |
| Fresh / warm / persistent (browser) | Fresh meta `c7c511cb9cb9192e`, DCL 57ms/load 122ms; warm reload DCL 50ms/load 51ms (asset 304); persistent reopen home DCL 114ms/load 116ms, 0 console.error; old-token fetch 200 len 126867 |
| Served vs host dist (giải trình) | Host dist (build cục bộ) token `87d8c2df8df42cf7`, crm `main.js` `4ef308c2d58b83d1d9ecfa5da7fac4e0` == image, crm i18n host==image; crm `styles.css` host 132997 byte / image 126867 byte; `hostOnlySelectors=80`, **`imageOnlySelectors=0`**; nguyên nhân: Tailwind v4 auto-source quét từ git root (host) rộng hơn Docker build context. **Served == Docker image dist 100%**; không selector nào trong bundle serve bị thiếu so với host — ghi nhận deviation giải trình (như 1.0/1.1), không phải defect |
| Baseline hiệu năng | Login UI + màn Leads đo trong flows (không đặt ngưỡng blocking — Owner chưa chốt); fresh DCL 57ms/load 122ms, warm DCL 50ms, persistent DCL 114ms |

### 6.4. PDF tiếng Việt, signed URL & 410 expired (backend container rebuild)

> Số đo dưới đây từ lượt 1.2; lượt r3 không chạy lại (PR #185 chỉ sửa audit scope/workflow role users + test, không đổi pipeline document-template; backend full suite r3 vẫn phủ `CrmDocumentApiIntegrationTest` và contract tests).

- Render `POST /api/v1/crm/documents/render` 4 loại: Báo giá (`QA_BAO_GIA-E18034B2`, watermark `DRAFT_PENDING_APPROVAL`), Đơn hàng (`QA_DON_HANG-F8EDAC8A`, `NONE`), Hợp đồng (`QA_HOP_DONG-29AEF3CA`, watermark), RMA (`QA_PHIEU_RMA-98A4ED95`, watermark) — 4/4 HTTP 200.
- `POST /api/v1/crm/documents/{id}/download-url` 4/4 200 → `GET /api/v1/doctpl/signed-documents/<token>?sig=&exp=` với Bearer 4/4 200 `%PDF` 21–22 KB, `Cache-Control: private, no-store`; 4/4 glyph dấu tiếng Việt **11/11 token** (kể cả `ă â đ ê ô ơ ư`), 0 U+FFFD, font nhúng `DejaVuSans` Type0 (PyMuPDF).
- Signed URL lỗi: không Bearer 401 `UNAUTHORIZED`; sửa `sig` 401 `DOCTPL_SIGNED_URL_INVALID`; sửa `exp` 401 `DOCTPL_SIGNED_URL_INVALID`; token lạ 401; invalid bearer 401; tài liệu ngẫu nhiên 404 `CRM_DOCUMENT_NOT_FOUND`; telesales download-url 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; render telesales/auditor 403.
- **410 expired (đã kiểm thật trên build mới):** `signed-expiry.mjs` — render 200, download-url 200 (`expires_at` = +300s), GET ngay 200 `%PDF`; chờ 320s, GET lại → **410 `DOCTPL_SIGNED_URL_EXPIRED`** (`results-signed-expiry.json`).

### 6.5. Stable Element ID, i18n, Zero-Emoji, chất lượng tĩnh

> Số đo dưới đây từ lượt 1.2; r3 không chạy lại `scan-ids`/i18n vì bundle web served có md5 giống hệt 1.2 (static 58/58). r3 kiểm bổ sung 0 raw key/emoji/overflow/`<h1>` trên các màn R-01/R-03 (Leads, Customer 360, audit drawer).

- `scan-ids.mjs` (22 màn/drawer CRM): **9076 ID, 7646 ID prefix `crm-*`**; **0 ID trùng** (`dupScreens=[]`, `visibleDupScreens=[]`); 0 màn có hơn 1 `<h1>` (`h1Bad=[]`); `rawKeyScreens=[]`; 0 emoji; console.error 0.
- 5 bucket ID Customer 360 duy nhất: `crm-customer-detail-ar-bucket-current`, `-days_1_30`, `-days_31_60`, `-days_61_90`, `-over_90`; nhãn dịch `enum.crm.aging_bucket.*` đủ 5.
- Quan sát (không tạo bug, như 1.0/1.1): nhiều ID chứa khóa cột snake_case (`crm-lead-list-col-lead_code`, `crm-quotation-list-col-quotation_no`…) và cell ID chứa UUID bản ghi (`crm-lead-list-cell-<uuid>-<col>`) — ổn định, duy nhất, ASCII, QA chọn `#id` được; không thuần kebab-case ở phần key; đề nghị PM/Architect cân nhắc chuẩn hóa khi refactor.
- i18n: host `/i18n/vi.json` 5028 key, `en.json` 5028 key (parity 0 lệch); `CRM_SCREEN_TITLE` + 12 `CRM_MENU_*` có đủ trong host vi/en; crm `vi.json` 6614 key, `en.json` 6614 key (parity 0 lệch); 0 emoji; 0 file `.spec.ts` toàn repo; 0 native `fetch(` trong `plugins/crm/web/src`.
- CSS: selector `border-accent\/40` có trong CSS serve; 0 selector `border-info`.
- Regression 10 module cũ: xem §4.13 (13 màn smoke; 0 overflow; 0 màn >1 `<h1>`; 1 console do admin thiếu hồ sơ nhân viên trong tenant QA; 0 legacy request).

## 7. Evidence index

**Lượt retest vòng 3 (`1.3`):** **20 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r3/` (chụp từ baseline `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6`, ngày 2026-12-23 10:46–10:51 +07, viewport full-page=false; **20/20 md5 duy nhất; cross-dir md5 overlap 0** so với 5081 ảnh PNG khác trong `docs/` — đối chiếu `.tmp/qa-s14-r3/other-png-md5.txt`); tất cả đã nhúng trong §4.15 (Hình 81–100). Bảng 1.2 bên dưới giữ nguyên làm lịch sử (83 ảnh `qa-2026-12-23-r2/`, 83/83 md5 duy nhất, cross-dir overlap 0 với 4963 ảnh tại thời điểm 1.2).

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 81 | `evidence/qa-2026-12-23-r3/r3-01-branchmgr-audit-diff-in-scope.png` | R-01 | 1440×1000 | `cf9b4a93723398e6c48d18fe183bc375` |
| 82 | `evidence/qa-2026-12-23-r3/r3-02-branchmgr-audit-lineage.png` | R-01 | 1440×1000 | `c6cfe383865f0cba2f421e153c2615a2` |
| 83 | `evidence/qa-2026-12-23-r3/r3-03-branchmgr-audit-export-ready.png` | R-01 | 1440×1000 | `8c6020208f130e1e0182f0e58f330f88` |
| 84 | `evidence/qa-2026-12-23-r3/r3-04-auditor-audit-hcm-all.png` | R-01 | 1440×1000 | `cdf380fb7b892cdb939a692f61a9663d` |
| 85 | `evidence/qa-2026-12-23-r3/r3-05-auditor-audit-export-hcm.png` | R-01 | 1440×1000 | `a3452ae491552c80604a4905bddaca71` |
| 86 | `evidence/qa-2026-12-23-r3/r3-06-cfo-contract-pending.png` | R-02 | 1440×1000 | `dd18c21a02f08c7bc6f44cd8820e0891` |
| 87 | `evidence/qa-2026-12-23-r3/r3-07-cfo-contract-ui-approval-unavailable.png` | R-02 (Finding B) | 1440×1000 | `48777fb542b4d355b6151c3669da4034` |
| 88 | `evidence/qa-2026-12-23-r3/r3-08-cfo-contract-approved-api.png` | R-02 | 1440×1000 | `f9e62d2dd3e3011a139e4487c8ce32c7` |
| 89 | `evidence/qa-2026-12-23-r3/r3-09-branchmgr-rma-pending.png` | R-02 | 1440×1000 | `9e891b745d0478a6cc40cf167d5566b6` |
| 90 | `evidence/qa-2026-12-23-r3/r3-10-branchmgr-rma-ui-approval-unavailable.png` | R-02 (Finding B) | 1440×1000 | `d7860f9bbeafd6cc101a8afe215c0ff7` |
| 91 | `evidence/qa-2026-12-23-r3/r3-11-branchmgr-rma-approved-api.png` | R-02 | 1440×1000 | `dc9fec6fb5fdc645b2f1fde4c9231fc8` |
| 92 | `evidence/qa-2026-12-23-r3/r3-12-salesmgr-quotation-pending.png` | R-02 | 1440×1000 | `57bccf081df4e029828f35f9174b996a` |
| 93 | `evidence/qa-2026-12-23-r3/r3-13-salesmgr-quotation-approved.png` | R-02 | 1440×1000 | `0c218a5f5c3ee49b692faf58b07b26b5` |
| 94 | `evidence/qa-2026-12-23-r3/r3-14-mobile-salesmgr-quotation-pending.png` | R-02 | 390×844 | `56b5bace4e9781ee9fed6076f5e915d5` |
| 95 | `evidence/qa-2026-12-23-r3/r3-15-mobile-salesmgr-quotation-approved.png` | R-02 | 390×844 | `259163519fdc46277db839a27e7a4b0a` |
| 96 | `evidence/qa-2026-12-23-r3/r3-20-order-credit-override-pending-no-approval.png` | R-02 (Finding A) | 1440×1000 | `daa7f539abe225c3c32b0bd5504ecc2d` |
| 97 | `evidence/qa-2026-12-23-r3/r3-16-admin-leads-regression.png` | R-03 | 1440×1000 | `51840a8f778ce18f5e47c1d8ad31b6d3` |
| 98 | `evidence/qa-2026-12-23-r3/r3-17-admin-customer360-regression.png` | R-03 | 1440×1000 | `db1832fea70531fe924e8f853d4bf912` |
| 99 | `evidence/qa-2026-12-23-r3/r3-18-auditor-leads-readonly.png` | R-03 | 1440×1000 | `173282641ccae3e1342bc18abc94d2d5` |
| 100 | `evidence/qa-2026-12-23-r3/r3-19-mobile-leads-regression.png` | R-03 | 390×844 | `b8aea7adbb94bad3176dce6bb2201fe5` |

**Lịch sử 1.2 — 83 ảnh trong `qa-2026-12-23-r2/`:**

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `evidence/qa-2026-12-23-r2/f01-leads-list-admin.png` | F-01 | 1440×1000 | `c2e2c9980c70106b1dc56aa4689af082` |
| 2 | `evidence/qa-2026-12-23-r2/f02-lead-context-menu.png` | F-01 | 1440×1000 | `68829e8bc8f127eee8e6714ab1ae1d6d` |
| 3 | `evidence/qa-2026-12-23-r2/f03-leads-referrer-filter.png` | F-01 | 1440×1000 | `896103d19bdae14b0f77daff0d6a6edd` |
| 4 | `evidence/qa-2026-12-23-r2/f04-lead-drawer-referrer-fallback.png` | F-01 | 1440×1000 | `d939e614fe228f027b3e3579163c692c` |
| 5 | `evidence/qa-2026-12-23-r2/f05-customer-360-overview.png` | F-01 | 1440×1000 | `2db132f5579366b315161aeef76c671a` |
| 6 | `evidence/qa-2026-12-23-r2/f06-customer-360-orders-tab.png` | F-01 | 1440×1000 | `7bfc1d5abf35fd2e982a3d347193d8fe` |
| 7 | `evidence/qa-2026-12-23-r2/f07-opportunities-list.png` | F-02 | 1440×1000 | `dbb8370c21a66b3faf9cae5dae08102c` |
| 8 | `evidence/qa-2026-12-23-r2/f08-opportunity-kanban.png` | F-02 | 1440×1000 | `da23988caadd90719576206b526ebec5` |
| 9 | `evidence/qa-2026-12-23-r2/f09-opportunity-stage-filter.png` | F-02 | 1440×1000 | `abe784f2408137c9a295fe492711fb0f` |
| 10 | `evidence/qa-2026-12-23-r2/f10-opportunity-drawer.png` | F-02 | 1440×1000 | `89da6904f0362ac968f5efa012fe5c0c` |
| 11 | `evidence/qa-2026-12-23-r2/f11-quotations-list.png` | F-03 | 1440×1000 | `6ac9601dcc4b6366f8d672f24927f79d` |
| 12 | `evidence/qa-2026-12-23-r2/f12-quotation-drawer-pending-approval.png` | F-03 | 1440×1000 | `00d5ebb9c18e78b3925197c1662c88db` |
| 12b | `evidence/qa-2026-12-23-r2/f12b-quotation-drawer-form-schema.png` | F-03 | 1440×1000 | `14d4dfecf59e7fba24a57e8e29fe327e` |
| 13 | `evidence/qa-2026-12-23-r2/f13-orders-list.png` | F-03 | 1440×1000 | `3eba7db010f355fbbd2a30ef11b69797` |
| 14 | `evidence/qa-2026-12-23-r2/f14-order-drawer-delivered.png` | F-03 | 1440×1000 | `c50810a5eba22a5414fcbd2ae0981944` |
| 15 | `evidence/qa-2026-12-23-r2/f15-contract-drawer-milestones.png` | F-04 | 1440×1000 | `14a0543a299dcfcdcf5859de39179259` |
| 16 | `evidence/qa-2026-12-23-r2/f16-receivables-aging.png` | F-04 | 1440×1000 | `11155e9ec2a60201518c397f72cf97f4` |
| 17 | `evidence/qa-2026-12-23-r2/f17-rmas-list.png` | F-05 | 1440×1000 | `9cb2cb6bf80ffced47bfe29c32110537` |
| 18 | `evidence/qa-2026-12-23-r2/f18-rma-drawer-pending.png` | F-05 | 1440×1000 | `640dfe70d260fe112e3fa019cd406b17` |
| 19 | `evidence/qa-2026-12-23-r2/f19-tickets-list.png` | F-06 | 1440×1000 | `853aa3334a59678e566e5e8203822a5c` |
| 20 | `evidence/qa-2026-12-23-r2/f20-ticket-drawer-sla.png` | F-06 | 1440×1000 | `039cfce8c2c4d597e35de63dac946e50` |
| 20b | `evidence/qa-2026-12-23-r2/f20b-ticket-drawer-csat.png` | F-06 | 1440×1000 | `bb87b75c3b621c7b8c763f9aa89b0056` |
| 21 | `evidence/qa-2026-12-23-r2/f21-audit-drawer-diff.png` | F-07 | 1440×1000 | `64f041e1d816e5e47ede248cceb3ed56` |
| 22 | `evidence/qa-2026-12-23-r2/f22-audit-drawer-lineage.png` | F-07 | 1440×1000 | `3229d734ab39ea75d7c3e2acbae26ca6` |
| 23 | `evidence/qa-2026-12-23-r2/f23-settings-admin.png` | F-08 | 1440×1000 | `ca1a5ac0e5002c722b95cca1fb3c936e` |
| 24 | `evidence/qa-2026-12-23-r2/f24-role-salesrep-leads-own.png` | F-08 | 1440×1000 | `4d68fe431b51ffd0674d48950ff8732b` |
| 24b | `evidence/qa-2026-12-23-r2/f24b-role-cs-tickets-own.png` | F-08 | 1440×1000 | `5d6d6f98ea5fc70da833775419466415` |
| 25 | `evidence/qa-2026-12-23-r2/f25-role-auditor-readonly.png` | F-08 | 1440×1000 | `bbaa8a47a3cd8c4a7f6dfac98ee6e2bc` |
| 26 | `evidence/qa-2026-12-23-r2/f26-role-crmadmin-settings.png` | F-08 | 1440×1000 | `30c2eda633c80b5afd9ce1ff1f42710c` |
| 27 | `evidence/qa-2026-12-23-r2/f27-role-ar-receivables.png` | F-08 | 1440×1000 | `268c445eda45d5dbc128df48f299ced8` |
| 28 | `evidence/qa-2026-12-23-r2/f28-doc-output-drawer-preview.png` | F-09 | 1440×1000 | `7c4f9bfec9cc852df314a78ab97c7e96` |
| 29 | `evidence/qa-2026-12-23-r2/pdf-quotation-page1.png` | F-09 | PDF A4 | `c6a6b9f9bf98b144b998ccb129876ebb` |
| 30 | `evidence/qa-2026-12-23-r2/pdf-sales-order-page1.png` | F-09 | PDF A4 | `ba634a961a55707fb1d8a1ee0faf3132` |
| 31 | `evidence/qa-2026-12-23-r2/pdf-contract-page1.png` | F-09 | PDF A4 | `d73039d4362ec12c06f0648136f28eba` |
| 32 | `evidence/qa-2026-12-23-r2/pdf-rma-page1.png` | F-09 | PDF A4 | `d8173fbbe759ed18f3051a39acf392f9` |
| 33 | `evidence/qa-2026-12-23-r2/f33-doc-output-email-sent.png` | F-09 | 1440×1000 | `009239925ef6308e2737616682621631` |
| 34 | `evidence/qa-2026-12-23-r2/f34-customer360-activity-email.png` | F-09 | 1440×1000 | `281338864ba269d227dfbba4196f10f5` |
| 35 | `evidence/qa-2026-12-23-r2/f35-doc-output-default-template-ok.png` | F-09 | 1440×1000 | `d79c1e3da953c9c8cb53bc2d4411ea69` |
| 36 | `evidence/qa-2026-12-23-r2/bug824-r2-doc-output-email-sent.png` | F-09 | 1440×1000 | `a1a06079d11c93c654d77f07cac9a616` |
| 37 | `evidence/qa-2026-12-23-r2/bug824-r2-customer360-activities-email.png` | F-09 | 1440×1000 | `a4d1d78ed25a489baf2063bf97b4b608` |
| 38 | `evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-no-uuid.png` | F-09 | 1440×1000 | `700e5de3c0103bb6a79f926cf72fab8a` |
| 39 | `evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-send-ok.png` | F-09 | 1440×1000 | `50135369595e66dc167f9f1009ecadd6` |
| 40 | `evidence/qa-2026-12-23-r2/bug825-r2-templateid-uuid-send-ok.png` | F-09 | 1440×1000 | `d7e3ec0d97c75ac28b4030f0048b24e9` |
| 41 | `evidence/qa-2026-12-23-r2/f29-reports-screen.png` | F-10 | 1440×1000 | `a633f042792a0c9d4f18620e28a22c77` |
| 42 | `evidence/qa-2026-12-23-r2/f30-leads-dataview-hidden-column.png` | F-10 | 1440×1000 | `50497ecfa2dac9840c670c77c1df5f18` |
| 43 | `evidence/qa-2026-12-23-r2/f31-leads-context-filter-applied.png` | F-10 | 1440×1000 | `d93be46ae4690708ec79bbc14e7cd3a0` |
| 44 | `evidence/qa-2026-12-23-r2/vp-1440x1000-home.png` | 4.11 | 1440×1000 | `3075c7d0c469269f36c5f5fd00341f62` |
| 45 | `evidence/qa-2026-12-23-r2/vp-1440x1000-leads.png` | 4.11 | 1440×1000 | `1931b99aa6dfe90e24d75b2a40b02cc1` |
| 46 | `evidence/qa-2026-12-23-r2/vp-1440x1000-order-drawer.png` | 4.11 | 1440×1000 | `75ad62130e82f0f535be80520b9f9a97` |
| 47 | `evidence/qa-2026-12-23-r2/vp-1366x768-home.png` | 4.11 | 1366×768 | `5f674b039ded2aa014f5596b8320302e` |
| 48 | `evidence/qa-2026-12-23-r2/vp-1366x768-leads.png` | 4.11 | 1366×768 | `e91c92167cf011c18e61a031ce754838` |
| 49 | `evidence/qa-2026-12-23-r2/vp-1366x768-order-drawer.png` | 4.11 | 1366×768 | `ca1a587741573cc93060a7d4023c23a1` |
| 50 | `evidence/qa-2026-12-23-r2/vp-840x700-home.png` | 4.11 | 840×700 | `365ba87a3cadd5e8eac3fd314ac6e333` |
| 51 | `evidence/qa-2026-12-23-r2/vp-840x700-leads.png` | 4.11 | 840×700 | `1f34e18c2355e667cfb5b404006a9475` |
| 52 | `evidence/qa-2026-12-23-r2/vp-840x700-leads-filters-open.png` | 4.11 | 840×700 | `816649d9e8450f73f5393395ad95bae3` |
| 53 | `evidence/qa-2026-12-23-r2/vp-840x700-orders-filters-open.png` | 4.11 | 840×700 | `0f3b92ac325f417abc25e42d71ed7df0` |
| 54 | `evidence/qa-2026-12-23-r2/vp-840x700-order-drawer.png` | 4.11 | 840×700 | `8a05d5c872cc044c055396fb3fa5488c` |
| 55 | `evidence/qa-2026-12-23-r2/probe-840x700-leads.png` | 4.11 | 840×700 | `a7d771f4d9d25cfafb61969f80031f41` |
| 56 | `evidence/qa-2026-12-23-r2/vp-840x560-home.png` | 4.11 | 840×560 | `fc6bd6bf7f46c4845324b0fd4d26e599` |
| 57 | `evidence/qa-2026-12-23-r2/vp-840x560-leads.png` | 4.11 | 840×560 | `314f25d81af99351831ef9bd59268bbe` |
| 58 | `evidence/qa-2026-12-23-r2/vp-840x560-order-drawer.png` | 4.11 | 840×560 | `5dc5110e4d9da7b96d837b46894e205b` |
| 59 | `evidence/qa-2026-12-23-r2/vp-840x560-leads-filters-open.png` | 4.11 | 840×560 | `90b19967a647f76f0f9ab3280856f52f` |
| 60 | `evidence/qa-2026-12-23-r2/vp-840x560-orders-filters-open.png` | 4.11 | 840×560 | `9de1d58668be5f087340355fbdb5a2e4` |
| 61 | `evidence/qa-2026-12-23-r2/vp-911x433-home.png` | 4.11 | 911×433 | `00f66bb28a52177764bfffaf7b293a1f` |
| 62 | `evidence/qa-2026-12-23-r2/vp-911x433-leads.png` | 4.11 | 911×433 | `607273453efb71c0b9b6e4a26c65e009` |
| 63 | `evidence/qa-2026-12-23-r2/vp-911x433-order-drawer.png` | 4.11 | 911×433 | `50b39c88d348175ac8b3fe87e4abcd93` |
| 64 | `evidence/qa-2026-12-23-r2/vp-911x433-leads-filters-open.png` | 4.11 | 911×433 | `738f5ff5d17ec0f3c836fa44e59d1cb4` |
| 65 | `evidence/qa-2026-12-23-r2/vp-911x433-orders-filters-open.png` | 4.11 | 911×433 | `1ff622eff6fceab3570ed38cc56d5291` |
| 66 | `evidence/qa-2026-12-23-r2/vp-390x844-home.png` | 4.11 | 390×844 | `28531c95c9ecdef5328d805060342ce5` |
| 67 | `evidence/qa-2026-12-23-r2/vp-390x844-leads.png` | 4.11 | 390×844 | `d06312d568892eed73a21a8168c71c8e` |
| 68 | `evidence/qa-2026-12-23-r2/vp-390x844-leads-touch.png` | 4.11 | 390×844 | `92b7bbd83b663514124af7e54ebb8406` |
| 69 | `evidence/qa-2026-12-23-r2/vp-390x844-mobile-nav-open.png` | 4.11 | 390×844 | `03adc244acf6113011921edc91630207` |
| 70 | `evidence/qa-2026-12-23-r2/vp-390x844-order-drawer.png` | 4.11 | 390×844 | `d765041f278bfd7ac3322225846a4c1d` |
| 71 | `evidence/qa-2026-12-23-r2/vp-390x844-filters-open.png` | 4.11 | 390×844 | `708a940e997e80b06f6d212425ed6124` |
| 72 | `evidence/qa-2026-12-23-r2/probe-390x844-filters-open.png` | 4.11 | 390×844 | `9252ff1775def72706bcd54890d79cf2` |
| 73 | `evidence/qa-2026-12-23-r2/cache-fresh-home.png` | 4.12 | 1440×1000 | `a8351d22d3902ff204c2f3042f922801` |
| 74 | `evidence/qa-2026-12-23-r2/cache-warm-activities.png` | 4.12 | 1440×1000 | `737cf371cd54ecb76ad26107c11fdf9e` |
| 75 | `evidence/qa-2026-12-23-r2/cache-persistent-contacts.png` | 4.12 | 1440×1000 | `a95677307faed7ce801dc5e9b49b60c2` |
| 76 | `evidence/qa-2026-12-23-r2/reg-1366-core-settings-modules.png` | 4.13 | 1366×768 | `d022ed2d9de94526cdfeecb330f13779` |
| 77 | `evidence/qa-2026-12-23-r2/reg-1366-module-inventory.png` | 4.13 | 1366×768 | `5e0f4802b00eb8e747af663c190873b8` |
| 78 | `evidence/qa-2026-12-23-r2/reg-1366-module-catalog.png` | 4.13 | 1366×768 | `461311205dd8d04a113e9dc8aaca11f0` |
| 79 | `evidence/qa-2026-12-23-r2/module-toggle-off-403.png` | 4.14 | 1440×1000 | `85a477a7d8b0ec75b0370364c7c44649` |
| 80 | `evidence/qa-2026-12-23-r2/module-toggle-on-restored.png` | 4.14 | 1440×1000 | `ecfd483fdbe8ec6b6edd39ee9c64d4b7` |

## 8. Rủi ro tồn đọng và giới hạn

- **Verdict 1.3 `Fail` — còn High mới `BUG-828` (`Finding A`) + `BUG-827` Medium Open + `BUG-829` (`Finding B`, Medium); AC-21 Fail.** `BUG-826` (High) đã `Verified`; các bug `BUG-810..814`, `BUG-816..825` giữ `Verified` (không hồi quy theo backend suite + regression R-03). PM đã cấp `BUG-828`/`BUG-829`; Dev gửi fix `TASK-818` (`02ee7f33`) chờ QA retest `TR-S14-001` 1.4+ (chưa kiểm chứng).
- **Mở:**
  - **`BUG-828` (`Finding A`, đề xuất High):** `CREDIT_OVERRIDE`, `CREDIT_LIMIT_CHANGE` (CFO) và `CUSTOMER_MERGE` (CRM_ADMIN) gán đúng role holder nhưng không actor nào duyệt được task qua HTTP/UI (role holder thiếu `workflow:task:action`; admin/admin2 không còn là assignee; CRM không có approval-action cho 3 workflow này). Trên 1.2 admin/admin2 duyệt được qua workflow API → **hồi quy quy trình duyệt**; không đủ điều kiện QA Pass/đóng Sprint.
  - **`BUG-827` (Medium) — Open (đạt một phần):** đạt `listUsersByRole` thật + gán role holder 8/8 + fallback + 4/8 workflow duyệt được; chưa đạt 3/8 workflow (`BUG-828`) + UI duyệt Hợp đồng/RMA (`BUG-829`).
  - **`BUG-829` (`Finding B`, đề xuất Medium):** drawer Hợp đồng/RMA thiếu `approval_task_id` trong DTO → panel duyệt báo "Chưa có công việc phê duyệt đang chờ…"; workaround duyệt qua API CRM (200); ảnh hưởng trực tiếp role holder nghiệp vụ vì không có `workflow:task:action`.
  - **`BUG-815` (Medium) — Open — Deferred** theo PM decision 2026-12-23 (Sprint 15 backlog + Architect, workaround `bin_mode=NONE`).
- **Đã Verified (16):** `BUG-810`–`BUG-814`, `BUG-816`–`BUG-825` + **`BUG-826`** (retest vòng 3).
- **Not Run (chưa kiểm, không Pass):**
  1. **Toàn bộ F-01…F-10, 4.11 viewport matrix, 4.12 route/cache, 4.13 smoke 10 module, 4.14 module toggle** — không chạy lại ở r3 (giữ kết quả 1.2; bundle web served md5 giống hệt 1.2, backend full suite §6.1 phủ hồi quy); r3 chỉ chạy R-01…R-03.
  2. **XLSX export** — `Not Run/Deviation` theo quyết định PM (CSV-only).
  3. **DOCX/HTML & VietQR visual của `AC-23`** — chưa kiểm (như 1.2).
  4. **Browser regression sâu 10 module cũ** — chỉ smoke 1.2 + backend contract tests r3.
  5. **Cross-tenant UI/RLS trên browser với tenant thứ 2** — không chạy trên browser; RLS kiểm bằng backend suite.
  6. **Thiết bị Ionic thật** — chỉ emulation Chromium `390×844`.
  7. **Email thật qua SMTP** — chỉ mail mock (`OPENERP_MAIL_MOCK=true`).
  8. **UI duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`** — không có nút/đường duyệt để kiểm (Finding A).
- **Deviation/ghi nhận môi trường:**
  - 4 contract harness hardcode và recreate `openerp_test_s14_807_{doctpl,form,workflow,notification}` (không có property override, không sửa test) — ghi rõ §6.1; các DB protected khác có `PG_VERSION` không đổi theo snapshot trước/sau.
  - Redis 7 chỉ 16 DB: `/3` dùng tuần tự cho CRM rồi foundation; `/8` dùng tuần tự cho inventory rồi Core; 4 harness hardcode `/9`, `/12`, `/11`, `/10`; không flush DB nào.
  - CRM suite/Core event chạy `-Duser.timezone=UTC` để tránh flake múi giờ (không sửa test).
  - Host dist token `87d8c2df8df42cf7` khác image/served `c7c511cb9cb9192e` do Tailwind quét từ git root (`hostOnlySelectors=80`, `imageOnlySelectors=0`); served==image 100%; bundle md5 served giống hệt 1.2 dù image web ID đổi do rebuild.
  - Hành vi `admin2` không còn là assignee khi có role holder là thay đổi có chủ đích theo `TASK-817` (fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có role holder) — không phải hồi quy.
- **Quan sát không tạo bug:** (a) ID chứa khóa cột snake_case / UUID cell (§6.5, từ 1.2); (b) `/settings/apps/employee` với admin trả `/api/v1/employee/me` 404 (từ 1.2); (c) Customer 360 account timeline gồm activity `EMAIL` của báo giá (từ 1.2); (d) `OWNER_REASSIGN` không có trigger HTTP — reassign endpoint thực hiện trực tiếp 200, workflow chỉ mở qua test nội bộ; (e) 6 vai trò nghiệp vụ không có `workflow:task:action` — đường duyệt dự kiến là CRM approval-action/UI drawer; (f) drawer đơn hàng `SO-00019` tab Phê duyệt chỉ hiển thị bước GỬI DUYỆT, không có nút duyệt (Finding A); (g) scope ALL gọi audit cho entity không tồn tại/khác tenant trả 200 rỗng (0 node/diff/row) thay vì 404 — hành vi sẵn có từ 1.2 (`bundle.unknown-200`), không rò dữ liệu; nếu muốn fail-closed 404 cho mọi scope cần PM/Architect xem xét ngoài phạm vi `BUG-826`.
- **Điều kiện vào QA/Deviation:** `DEV-S14-ROUTE-01` giữ nguyên; `REV-S14-002` Gate DES PASS có điều kiện `C-01..C-06` giữ nguyên; `REV-S14-004` independent review FAIL (`IR-01` Verified, `IR-02` Open một phần, `IR-03..06` Low không chặn); independent reviewer **Pending**.

## 9. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **Fail — chưa sign-off** — `BUG-826` Verified; `BUG-827` Open (đạt một phần); `BUG-828` (High, `Finding A`) + `BUG-829` (Medium, `Finding B`); AC 33 Pass / 1 Fail (`AC-21`); 3 flow r3: 2 Pass / 1 Fail | `sdlc-qa` / 2026-12-23 | `TR-S14-001` 1.3, `origin/develop` `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6`, token `c7c511cb9cb9192e` |
| PM Gate DoD | Pending | `sdlc-pm` / — | Chờ QA retest `TASK-818` (`BUG-827`/`BUG-828`/`BUG-829`) ở `TR-S14-001` 1.4+ và xét Gate DoD |
| Independent reviewer | Pending | — / — | `REV-S14-004` 1.0 (FAIL) |
| Customer acceptance | Pending | Khách hàng / — | Chưa có xác nhận |

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-qa` | HEAD `9bf01cbb` + working tree Phase 1/2A/2B/2C; image `e8e13ef71031`/`0bc8494d6dda`; token `712be611c889c00a` | Lần chạy đầu: backend 128 test (PostgreSQL/Redis thật, DB/Redis QA riêng), API 104 check (102 Pass), static/served==local 51 check, browser Dual-Mode 6 viewport/10 flow/60 ảnh mới (`qa-2026-12-22`), ID scan 22 màn, regression smoke 13 màn; phát hiện 11 bug `BUG-810..820` (4 High, 6 Medium, 1 Low); AC 24 Pass/10 Fail; verdict **Fail** | **Fail** (4 High, 6 Medium, 1 Low mở) |
| 1.1 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815`; image rebuild `c353167ad755`/`5a25aaa82588`; token `3a3e73eae15a5e18` | QA Retest theo `TASK-813` §4C: rebuild/redeploy giữ volume; backend 135 test trên DB/Redis QA riêng mới (`_qa2_crm`+`/3`, `_qa2_inv`+`/10`, `_qa2_be`+`/6`, `UnifiedSchemaRlsTest`; 4 contract harness `_807_*` deviation; 1 class audit chạy lại UTC 3/3); static/served==local 58/58; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + **410 expired Pass**; API 129/130; browser flows 78/78 (0 console.error), viewports 154/157, routes 38/38, ID scan 22 màn/7825 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; **75 ảnh mới 100%** (`qa-2026-12-23`, 75/75 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **11 bug Verified** (`BUG-810..814`, `BUG-816..821`), `BUG-815` Open-Deferred theo PM decision; **4 bug mới** `BUG-822` Medium, `BUG-823` **High**, `BUG-824` Medium, `BUG-825` Medium; AC 32 Pass / 2 Fail (`AC-18`, `AC-23`); 10 flow 9 Pass / 1 Fail (F-09); verdict **Fail** | **Fail** (1 High mới + 2 AC Fail; 0 Critical/High cũ) |
| 1.2 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815` + `TASK-816`; image rebuild `d5e1542ae1a9`/`8b7d34223576`; token `c7c511cb9cb9192e` | QA Retest vòng 2 theo `TASK-813` §4E: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); backend 143 test trên DB/Redis QA riêng mới (`_qa3_crm`+`/3`, `_qa3_inv`+`/10`, `_qa3_be`+`/4`, `_qa3_core`+`/5`, `UnifiedSchemaRlsTest`, 4 contract harness `_807_*` deviation, `-Duser.timezone=UTC`); static/served==local 58/58 token `c7c511cb9cb9192e`; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + 410 expired; API 136/136; browser flows 84/84 (0 console.error), viewports 169/169, routes 38/38, ID scan 22 màn/9076 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; probe-824 15/15, probe-825 10/10; **83 ảnh mới 100%** (`qa-2026-12-23-r2`, 83/83 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-822..825` Verified**, 11 bug cũ Verified không hồi quy, `BUG-815` Open-Deferred theo PM decision; AC 34/34 Pass; 10 flow 10 Pass; verdict **Pass** | **Pass** (0 Critical/High mở; PM Gate DoD/Owner acceptance Pending) |
| 1.3 | 2026-12-23 | `sdlc-qa` | `origin/develop` `73cf7c4f` (merge PR #185 — `TASK-817`, `BUG-826`, `BUG-827`); image rebuild `2cd240a16994`/`89e4e732e2b6`; token `c7c511cb9cb9192e` | QA Retest vòng 3 theo `TASK-817` §4B: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); backend **148 test** trên DB/Redis QA4 riêng mới (`_qa4_crm`+`/3`, `_qa4_inv`+`/8`, `_qa4_be`+`/3`, `_qa4_core`+`/8`, `UnifiedSchemaRlsTest`, 4 contract harness `_807_*` deviation, `-Duser.timezone=UTC`); static/served==local 58/58 token `c7c511cb9cb9192e`; API 140/143 (3 Fail Finding A) + bổ sung `TENANT_OWNER` 9/9; browser 38/40 (2 Fail Finding B), 0 console.error, desktop `1440×1000` + mobile `390×844`; **20 ảnh mới 100%** (`qa-2026-12-23-r3`, 20/20 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-826` Verified**; **`BUG-827` Open** (đạt một phần: gán role holder 8/8 + fallback + 4/8 workflow duyệt được); phát hiện **Finding A** (High — hồi quy duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`) + **Finding B** (UI duyệt Hợp đồng/RMA không khả dụng, đề xuất Medium); PM đã cấp `BUG-828`/`BUG-829` + `TASK-818` (Dev fix `02ee7f33` chờ QA retest 1.4+); AC 33 Pass / 1 Fail (`AC-21`); 3 flow r3: 2 Pass / 1 Fail (R-02); verdict **Fail** | **Fail** (1 High mới `BUG-828` + `BUG-827` Medium Open; `BUG-826` Verified) |



