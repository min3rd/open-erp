# [TR-S14-001] Báo cáo kiểm thử Sprint 14 — Module CRM #11 in-process (`sprint_14_plugin_crm`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TR-S14-001` / Test Report / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / cập nhật | **CONDITIONAL — QA Retest vòng 4 (`TASK-818`/PR #187): `BUG-827`, `BUG-828` (Finding A, High), `BUG-829` (Finding B, Medium) `Verified`; 0 Critical/High mở; AC 34/34 Pass; 3 flow R-04…R-06 Pass; quan sát mới OBS-01 → PM đã cấp `BUG-830` (Medium, Open) + OBS-02 → `BUG-831` (Low, Open) + `TASK-819` In Progress (dispatched Dev); `BUG-815` Open-Deferred** / `1.4` / `2026-12-23` |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` (QA Retest vòng 4 theo work order PM trên baseline `origin/develop` `a275a6cd`, stack QA local) / PM Gate DoD **Pending**; independent reviewer **Pending** |
| Baseline | `origin/develop` `a275a6cd9d6347110b75ca707d5c457349e4d4d0` (merge PR #187 — `TASK-818`, `BUG-827`/`BUG-828`/`BUG-829`; local HEAD `802beffea20fa68ab727b0856a2de2377c7dc5b5` branch `docs/sprint-14-tr-1-3-final`, tree `205bbad6208a4feffafbb95b3d55e48054bfa3fd` giống hệt `origin/develop`, working tree sạch chỉ thêm evidence r4 untracked); rebuild/redeploy từ baseline: `openerp/openerp-backend:sme-local` **`552c856d2e11`** + `openerp/openerp-web:sme-local` **`6c8bd25d66e4`** (2026-12-23 12:21–12:24 +07); token served **`c7c511cb9cb9192e`**; Flyway `V12.14.0` + `V12.15.0` giữ nguyên trên DB `openerp` |
| Môi trường | Windows 10 Pro, Node 24, Java 21 (`21.0.12`), Maven 3.9.12; PostgreSQL 16 (`openerp-postgres-primary` :5432, uptime 39h), Redis 7.2 (`openerp-redis` :6379, uptime 39h), `openerp-backend` :8088, `openerp-web` :8080 (4 container healthy, start backend 2026-12-23 05:23:47Z / web 05:24:09Z; PostgreSQL/Redis/volume không reset); Playwright chromium headless (`e2e/node_modules/playwright`), viewport `1440×1000`, `390×844` (retest r4) + lịch sử `1366×768`, `840×700`, `840×560`, `911×433` |
| Tenant / tài khoản / role | Tenant QA riêng `qa-s14-crm` (`5e14c0de-0000-4000-8000-000000000001`), 11 user `qa-s14-*@example.com` (TENANT_ADMIN ×2, TELESALES, SALES_REP, SALES_MANAGER, BRANCH_MANAGER, AR_ACCOUNTANT, CFO, CS_STAFF, AUDITOR, CRM_ADMIN); 11/11 module ACTIVE; sau deploy role holder nghiệp vụ + `TENANT_ADMIN`/`TENANT_OWNER` có `workflow:task:action` (7 role=1; 4 role không approver=0); tenant fallback QA `qa-s14-fb` (TENANT_ADMIN, TENANT_OWNER, CFO inactive); chi tiết §0 |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 14**; mọi retest cập nhật cùng file, tăng version, giữ lịch sử (1.0/1.1/1.2/1.3 lưu trong §10) |
| Đọc trước / đọc tiếp | `CONF-S14-001` 3.0 (`AC-01..AC-34`), `TP-S14-001` 1.0, `TRACE-S14-001` 1.1, `DES-ARCH/DB/API/UI-S14-001` 1.1, `DES-API-S14-001` 1.2 §1.5, `00_HANDOFF-S14-DEV.md` 1.0, `TASK-813` §4E, `TASK-816` §4B/§4C, `TASK-817` 1.1 §4B, `TASK-818` 1.0 §4B, `REV-S14-004` 1.0 §4.2, `BUG-810..829`, `REV-S14-002` 1.0, PM Gate DoD, Owner acceptance |

> **Quy tắc bất biến (theo [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2):** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại, retest, sửa bug, bổ sung ảnh hoặc QA lại UI đều cập nhật **file này**, tăng version và ghi lịch sử; không tạo report thứ hai. Kết quả chỉ dùng `Pass`/`Fail`/`Blocked`/`Not Run`; không Pass cho `Not Run`/`Blocked`; không sign-off khi còn `Critical`/`High` mở.

## 0. Tài khoản test và dữ liệu test (đọc trước khi test)

### 0.1. Môi trường truy cập

| Hạng mục | Giá trị |
| :--- | :--- |
| Ứng dụng / URL | Web `http://localhost:8080` (SPA same-origin, API `/api/v1` qua nginx → backend :8088); đăng nhập `http://localhost:8080/login`; backend health `http://localhost:8088` |
| Tenant | `QA S14 CRM` — slug `qa-s14-crm`, UUID `5e14c0de-0000-4000-8000-000000000001` (tenant QA riêng, additive; không đụng tenant khác) |
| Module / phân hệ ACTIVE | 11/11: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`, `crm` |
| Hạ tầng / baseline | Stack SME local 4 container (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), image backend `552c856d2e11` + web `6c8bd25d66e4` rebuild từ baseline `a275a6cd` ngày 2026-12-23 12:21–12:24 +07; PostgreSQL 16 + Redis 7.2 thật, giữ nguyên volume `openerp-pgdata`/`openerp-storage` (uptime 39h, không reset) |
| Cảnh báo phạm vi | Repo public — **không** ghi token/mật khẩu/JWT/secret vào TR/log/ảnh; credential QA chỉ lưu cục bộ trong `.tmp/qa-s14/state.json`, `.tmp/qa-s14-r3/state.json`, `.tmp/qa-s14-r4/state.json` + `.tmp/qa-s22-r3-creds.json` (gitignored, không commit); chỉ dùng cho local QA |

### 0.2. Tài khoản test

| # | Email | Nguồn cấp credential | Role claim | Vai trò | Permission chính (đếm từ `GET /api/v1/auth/me` sau đăng nhập) | Đăng nhập đã xác nhận |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `qa-s14-admin@example.com` | Mật khẩu QA local sinh ngẫu nhiên, lưu `.tmp/qa-s14/state.json` (không ghi vào TR) | `TENANT_ADMIN` | Quản trị tenant (all) | 183 permission, 63 `crm:*` | HTTP 200 |
| 2 | `qa-s14-admin2@example.com` | Như trên | `TENANT_ADMIN` | Quản trị tenant thứ 2 (SoD maker-checker: duyệt template, đảo phiếu thu, approver khác cho SoD) | 183 / 63 `crm:*` | HTTP 200 |
| 3 | `qa-s14-telesales@example.com` | Như trên | `TELESALES` | Telesales (Lead only) | 10 / 10 `crm:*` | HTTP 200 |
| 4 | `qa-s14-salesrep@example.com` | Như trên | `SALES_REP` | Nhân viên bán hàng (data scope `OWN`) | 35 / 35 `crm:*` | HTTP 200 |
| 5 | `qa-s14-salesmgr@example.com` | Như trên | `SALES_MANAGER` | Trưởng nhóm (`TEAM`) | 43 / 42 `crm:*` | HTTP 200 |
| 6 | `qa-s14-branchmgr@example.com` | Như trên | `BRANCH_MANAGER` | Quản lý chi nhánh (`BRANCH`) | 49 / 48 `crm:*` | HTTP 200 |
| 7 | `qa-s14-ar@example.com` | Như trên | `AR_ACCOUNTANT` | Kế toán công nợ | 27 / 26 `crm:*` | HTTP 200 |
| 8 | `qa-s14-cfo@example.com` | Như trên | `CFO` | Giám đốc tài chính | 34 / 33 `crm:*` | HTTP 200 |
| 9 | `qa-s14-cs@example.com` | Như trên | `CS_STAFF` | Chăm sóc khách hàng (Ticket) | 19 / 19 `crm:*` | HTTP 200 |
| 10 | `qa-s14-auditor@example.com` | Như trên | `AUDITOR` | Kiểm toán chỉ đọc + export | 25 / 25 `crm:*` | HTTP 200 |
| 11 | `qa-s14-crmadmin@example.com` | Như trên | `CRM_ADMIN` | Quản trị cấu hình CRM | 64 / 63 `crm:*` | HTTP 200 |

- User ID QA: `5e14c000-0000-4000-8000-000000000001` … `…0011` (admin → admin2), gán trong bảng `user_roles` theo role code hệ thống (`roles.tenant_id IS NULL`).
- Không ghi JWT/refresh token/mật khẩu/hash vào TR, ảnh hay log; script QA đọc credential từ `.tmp/` lúc chạy.
- **Bổ sung lượt retest vòng 3 (IR-02):** quan sát `GET /api/v1/auth/me` trên baseline `73cf7c4f`: 6 vai trò nghiệp vụ (`CFO`, `AR_ACCOUNTANT`, `CRM_ADMIN`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AUDITOR`) có `crm:audit:read=true` nhưng **`workflow:task:action=false`**; `admin`/`admin2` (`TENANT_ADMIN`) có `workflow:task:action=true`. Tenant fallback riêng `qa-s14-fb` (`5e14fb00-0000-4000-8000-000000000001`): `qa-s14-fb-admin@example.com` (`TENANT_ADMIN`), `qa-s14-fb-owner@example.com` (`OWNER` trong `user_tenants`), `qa-s14-fb-cfo-inactive@example.com` (`CFO`, `users.status='INACTIVE'`) — dùng cho kịch bản fallback `TENANT_ADMIN`/`TENANT_OWNER` và lọc inactive/tenant-scoped; không ghi mật khẩu vào TR.
- **Bổ sung lượt retest vòng 4 (`TASK-818`):** sau deploy baseline `a275a6cd`, seeder CRM cấp `workflow:task:action` cho 5 vai trò nghiệp vụ `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT`/`CFO`/`CRM_ADMIN` + `TENANT_OWNER`/`TENANT_ADMIN` (SQL `role_permissions` =1; 4 role `TELESALES`/`SALES_REP`/`CS_STAFF`/`AUDITOR` =0) và xóa 11 key `sec:ctx:*` cũ. Tổng permission tăng +1 ở 5 vai trò nghiệp vụ (43/42, 49/48, 27/26, 34/33, 64/63); số `crm:*` **không đổi**; 4 role không approver giữ nguyên (10, 35, 19, 25) và `admin`/`admin2` 183/63. Token cũ trước deploy (JWT không có `workflow:task:action`) vẫn gọi inbox 200 nhờ context dựng lại từ PostgreSQL; `salesrep` 403; login mới có permission đúng.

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
- **Bổ sung lượt retest vòng 4 (`TASK-818`, additive, không xóa dữ liệu cũ):** 2 phiếu nhập `PURCHASE_IN` bổ sung **40** SKU-S14-002 vào kho `WH-QA-HN` (`bin_mode=NONE`) để phục hồi tồn khả dụng sau các reservation ACTIVE tồn đọng của đơn DELIVERED cũ (không reset dữ liệu); báo giá/hợp đồng/RMA/đơn credit-override/credit-limit/merge additive mới cho API và UI fixture: đơn UI desktop `SO-00033`, đơn UI mobile retest `SO-00038`, đơn reject `SO-00035`, hợp đồng `CTR-00026`/`CTR-00027`, RMA `RMA-00012`/`RMA-00013`, account credit-limit UI `QA r4 UI Credit Limit …`, cặp merge UI `QA r4 Merge Source/Target …`; đơn/account phục vụ API r4 (OVAP/OVRJ/credit-limit/merge) và tenant fallback `qa-s14-fb`; `credit_override_enabled` bật tạm khi tạo fixture rồi **restore** về giá trị trước (`false`). Tổng dòng tại thời điểm chạy r4: Leads **63** (mobile filter `?status=NEW` 62), Orders **38**, Contracts **27**, RMA **13**; không xóa tenant `qa-s14-fb`/dữ liệu cũ, không reset volume.
- **Ghi chú dữ liệu QA:** (1) kho QA dùng `bin_mode=NONE` để tránh `BUG-815` (kho `bin_mode=SIMPLE` tái hiện riêng, giữ Open-Deferred); (2) `EMP-S14-014` được thêm để test SoD duyệt báo giá q4; (3) `WH-S14-HN/HCM` cũ đã đảo phiếu nhập bằng `admin2` (SoD) trước khi chuyển sang kho QA; (4) số dòng danh sách tăng do fixture additive (Leads 58, Quotations 15, Orders 12, Contracts 6, Receivables 5, Tickets 7, Email logs 25) — mọi so sánh trong TR dùng số đo thật tại thời điểm chạy; (5) 7 dòng outbox `doctpl.email.sent` và 42 dòng `doctpl.output.issued` lịch sử vẫn `source_module='core'` (không backfill theo `TASK-816`); các dòng mới sau rebuild có `source_module='document-template'`; (6) để kiểm replay idempotent, QA cập nhật tạm 1 dòng outbox của tenant QA (`status='PENDING'`, `attempts=0`, `processed_at=null`) rồi chờ relay drain lại — không đụng tenant khác.

## 1. Tóm tắt và verdict

**Verdict QA: `CONDITIONAL` — phạm vi retest `TASK-818` đạt (`BUG-827`, `BUG-828`, `BUG-829` Verified; 0 Critical/High mở; AC 34/34 Pass; 3 flow R-04…R-06 Pass), nhưng QA chưa mark Pass tuyệt đối do phát sinh quan sát mới OBS-01 (workflow inbox 8×403 `console.error` + banner lỗi khi `CFO`/`CRM_ADMIN` mở `/apps/workflow`) → PM đã cấp **`BUG-830` (Medium, Open)** và OBS-02 (badge role `CRM_ADMIN` raw code trên TopBar) → **`BUG-831` (Low, Open)**, giao **`TASK-819`** (`In Progress`); không chặn nghiệp vụ duyệt; `BUG-815` Medium Open-Deferred.** QA Retest vòng 4 theo work order PM trên baseline `origin/develop` `a275a6cd` (PR #187, cập nhật **1.3 → 1.4**):

- **`BUG-827` (Medium, IR-02) → `Verified`:** `listUsersByRole` thật khớp SQL 5/5 role; 8/8 workflow gán đúng role holder (không admin/admin2; owner không manager vẫn gán branchmgr); fallback `qa-s14-fb` chỉ `TENANT_ADMIN`+`TENANT_OWNER`, owner duyệt workflow API 200 → contract `ACTIVE`; **7/7 workflow có trigger HTTP duyệt được bởi role holder:** `DISCOUNT_APPROVAL` (salesmgr 200 `APPROVED`), `CONTRACT_APPROVAL`/`PAYMENT_REVERSAL`/`CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE` (cfo 200), `RMA_APPROVAL` (branchmgr 200 `APPROVED_WAIT_INVENTORY`), `CUSTOMER_MERGE` (crmadmin 200); `OWNER_REASSIGN` vẫn không có trigger HTTP (quan sát C, không đổi); UI order drawer + Hợp đồng/RMA desktop + mobile `390×844` Pass.
- **`BUG-828` (High, Finding A) → `Verified`:** sau deploy, `CFO` duyệt `CREDIT_OVERRIDE` 200 → đơn `CONFIRMED`, link `APPROVED`, `approval_task_id=null`; reject 200 → `DRAFT`, link `REJECTED`; `CFO` duyệt `CREDIT_LIMIT_CHANGE` 200 → `credit_limit=5000000`, `NET45`, pending `null`; reject 200 → hạn mức giữ nguyên `0`, pending `null`; `CRM_ADMIN` duyệt `CUSTOMER_MERGE` 200 → source `INACTIVE`, `merged_into=target`, `archived_at`, target `ACTIVE`; reject 200 → source `ACTIVE` tách riêng, link `REJECTED`; `admin`/`admin2` vẫn 403 `WORKFLOW_TASK_NOT_ASSIGNEE` khi có role holder; fallback `qa-s14-fb` chỉ `TENANT_ADMIN`+`TENANT_OWNER`; seeder xóa 11 key `sec:ctx:*`, token cũ CFO/CRM_ADMIN/admin2 gọi inbox 200, salesrep 403; `CFO` nhận `workflow:task:action` (34/33), `CRM_ADMIN` (64/63), 5 role nghiệp vụ +1 total, `crm:*` không đổi. UI order drawer `SO-00033` (desktop) + `SO-00038` (mobile) có panel + `#crm-order-drawer-btn-approve`/`#crm-order-drawer-btn-reject`, duyệt → `CONFIRMED`/`ĐÃ XÁC NHẬN`, reject thiếu lý do → lỗi inline `Vui lòng nhập lý do từ chối.` + `aria-invalid=true`, reject có lý do → `DRAFT`/`NHÁP`; overflow 0, 1 `<h1>`, touch ≥40, 0 raw key/emoji, 0 `console.error`; inbox `/apps/workflow` duyệt được `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` (nghiệp vụ Pass) nhưng có **OBS-01/OBS-02** (xem dưới).
- **`BUG-829` (Medium, Finding B) → `Verified`:** `ContractDetailDto`/`SalesReturnDetailDto` trả `approval_task_id` đúng task id khi `PENDING_APPROVAL`, `null` khi draft/sau duyệt (snake_case); drawer Hợp đồng/RMA desktop + mobile `390×844`: trạng thái `CHỜ DUYỆT`, nút Duyệt/Từ chối, dialog `unavailable=0`/`submitBtn=1`, duyệt end-to-end → `ACTIVE`/`ĐANG HIỆU LỰC` (CFO) và `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO` (BRANCH_MANAGER), `approval_task_id=null`, nút duyệt biến mất, overflow 0, 1 `<h1>`, touch 109/0 và 78/0 bad, 0 raw key/emoji, 0 `console.error`; API `POST /crm/contracts/{id}/approval-action`/`/sales-returns/{id}/approval-action` 200.
- **OBS-01 (mới — PM đã cấp [`BUG-830`](../07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md), Medium, Open; [`TASK-819`](../07_items/TASK-819_crm_qa_retest_round4_fixes.md) In Progress):** `CFO`/`CRM_ADMIN` mở `/apps/workflow` thấy banner đỏ "Không tải được lượt chạy." và **8 `console.error`/lượt** (6 HTTP 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`: `/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`, `/workflow/instances/{id}` + 2 app error log) do màn inbox gọi eager các endpoint admin-only dù role holder chỉ có `workflow:task:action`; task vẫn hiển thị và duyệt thành công. Đây là lỗi mới phát sinh khi role holder nghiệp vụ được cấp quyền vào inbox (không phải hồi quy CRM); 2 browser check `R4.inbox.credit-limit.console-zero`, `R4.inbox.merge.console-zero` Fail, ảnh `r4-06`, `r4-09`.
- **OBS-02 (mới — PM đã cấp [`BUG-831`](../07_items/BUG-831_topbar_role_badge_raw_code.md), Low, Open; [`TASK-819`](../07_items/TASK-819_crm_qa_retest_round4_fixes.md) In Progress):** TopBar hiển thị badge role dạng raw code `CRM_ADMIN` (không qua i18n) → `scanText` bắt `rawKey=["CRM_ADMIN"]` trên ảnh `r4-09`; là hành vi sẵn có của shared TopBar, chỉ lộ khi role có dấu `_`; `CFO`/`BRANCH_MANAGER` không bị.
- **Regression:** login 11 user 11/11 200 + permission matrix đúng (5 role nghiệp vụ +1 `workflow:task:action`, `crm:*` không đổi; 4 role non-approver không cấp); audit ALL cũ `AUDITOR` 200/155; main CRM API 200; `BUG-826` checks Pass (branchmgr HCM lineage 404, auditor HCM lineage 200, salesrep audit 403); `settings` restore; admin Leads 63 dòng/1 `<h1>`/footer visible/overflow 0/0 raw key; Customer 360 `ACC-S14-002` 4 KPI + 5 rổ; auditor Leads 63 dòng readonly; mobile `390×844` Leads `?status=NEW` 62 dòng/overflow 0/touch 180-0 bad; 0 `console.error` toàn bộ luồng CRM/regression/cache.
- **Backend độc lập PostgreSQL 16 + Redis 7 thật (DB/Redis QA5 riêng mới):** CRM full suite **89/89 test — 0 Fail/Error/Skipped** trên `openerp_test_s14_qa5_crm` (+ `_qa5_append`/`_qa5_backfill`/`_qa5_rls`) + Redis `/9`, `-Duser.timezone=UTC`, 24 class gồm `CrmQaRetestRound3IntegrationTest` 6/6, `CrmWorkflowRoleUsersIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5, `CrmAuditApiIntegrationTest` 5/5, `CrmContractArApiIntegrationTest` 2/2, `CrmRmaApiIntegrationTest` 2/2; 65 test còn lại của r3 (inventory/doctpl/form/workflow/notification/boundary/foundation/RLS/core) giữ kết quả lịch sử 148/148.
- **Static/served==local:** **58/58 Pass** — served == Docker image dist md5 `index.html` `da61048471c7987d2db93934045b845e`, 11/11 module `main.js` (crm `42f630b8044903f1d47766edf8675ad8`) + 11 styles + crm i18n `vi` `03eab2c5613fadb5876cf67b9191f591`/`en` `ee9d661f7f40310c7ce8190a260106b3`; token served `c7c511cb9cb9192e`; host dist rebuild khớp image `crm main.js`/i18n; headers no-cache/immutable; 404 module không SPA; old-cache/revalidate Pass; cache browser fresh/warm/old-token/persistent **5/5 Pass**.
- **API checks:** **106/106 effective Pass** (`api-r4.mjs` 105/106, 1 Fail do assertion kỳ vọng cũ chưa cộng `workflow:task:action`; `api-perm-recheck.mjs` hiệu chỉnh 1/1 Pass — `crm:*` không mở rộng); fallback `qa-s14-fb` 8/8; regression 6/6.
- **Browser Dual-Mode:** `browser-r4.mjs` **44/48 Pass** ban đầu + `fix-mobile-order.mjs` **8/8 Pass** + `recapture-r4.mjs` **3/3 Pass** + `cache-check-r4.mjs` **5/5 Pass**; 3 Fail còn lại = OBS-01 (2 console-zero inbox) + OBS-02 (1 rawKey role badge); 0 `console.error` trên order drawer/contract/RMA/regression/cache; desktop `1440×1000` + mobile `390×844` overflow 0/touch ≥40.
- **Evidence:** **30 ảnh nghiệm thu mới 100%** trong `08_testing/evidence/qa-2026-12-23-r4/` (**30/30 md5 duy nhất; cross-dir md5 overlap 0** với 5101 ảnh PNG docs khác — 3 ảnh trùng ngữ cảnh cũ đã chụp lại với ngữ cảnh mới), nhúng đủ trong file này (§4.16 Hình 101–130).
- **AC: 34 Pass / 0 Fail / 0 Blocked / 0 Not Run** (AC-20 ghi chú OBS-01/OBS-02). 3 flow retest: R-04 Pass, R-05 Pass, R-06 Pass.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow E2E retest vòng 4 | 3 (R-04…R-06) |
| Pass / Fail / Blocked / Not Run (flow r4) | 3 / 0 / 0 / 0 (R-04 nghiệp vụ Pass; bước 11 `console.error` inbox Fail ghi nhận `BUG-830`/`BUG-831` Open ngoài CRM) |
| Flow lịch sử F-01…F-10 (1.2), R-01…R-03 (1.3) | 10 + 3 Pass lịch sử — không chạy lại toàn bộ ở r4; regression smoke R-06 + backend CRM full suite phủ hồi quy |
| AC Pass / Fail / Blocked / Not Run | 34 / 0 / 0 / 0 (ghi chú OBS-01/OBS-02 ngoài CRM) |
| Critical / High mở | **0 / 0** (`BUG-828` High Verified; `BUG-826` High Verified không hồi quy) |
| Medium / Low mở | `BUG-830` Medium Open (OBS-01, PM cấp + `TASK-819` In Progress) + `BUG-831` Low Open (OBS-02) + `BUG-815` Medium Open-Deferred; `BUG-827`/`BUG-829` Verified |
| Backend tests (PostgreSQL + Redis thật) | **89/89 Pass** (CRM r4, 24 class) + 65/65 Pass các suite còn lại r3 (lịch sử 148/148); 0 H2/mock |
| API checks | 106/106 effective Pass (`api-r4` 105/106 + `api-perm-recheck` 1/1) |
| Static cache / served==local | 58/58 Pass; cache browser fresh/warm/old-token/persistent 5/5 |
| Browser Dual-Mode | r4: 48 check 44 Pass/4 Fail ban đầu → mobile order retest 8/8 Pass; còn 3 Fail = OBS-01 (2 console-zero inbox) + OBS-02 (1 rawKey `CRM_ADMIN`); 0 `console.error` luồng CRM/order/contract/RMA/regression/cache; recapture 3/3; cache 5/5; 30 ảnh |
| Ảnh nghiệm thu | 30 ảnh mới 100% trong `08_testing/evidence/qa-2026-12-23-r4/` (30/30 md5 duy nhất; cross-dir md5 overlap 0), nhúng đủ trong TR |
| Baseline/build đã kiểm | `origin/develop` `a275a6cd` (local `802beffe`, tree trùng); image backend `552c856d2e11`, web `6c8bd25d66e4`; token `c7c511cb9cb9192e` |

## 2. Phạm vi và truy vết AC

> **Phạm vi cập nhật 1.4:** PR #187 (`TASK-818`) sửa backend CRM (`CrmRolePermissionMatrix`/`CrmRolePermissionSeeder`/`CrmWorkflowSupport`/DTO contract-RMA-sales-order), UI order drawer + i18n và test; bundle web CRM có `main.js`/i18n mới (`42f630b8…`/`03eab2…`/`ee9d66…`), static 58/58. Các AC không ghi chú r4 giữ kết quả 1.2/1.3 (bằng chứng lịch sử trong §4), được phủ hồi quy bởi backend CRM full suite §6.1 + regression R-06; các AC có thay đổi/ghi chú r4: `AC-01`, `AC-08`, `AC-10`, `AC-12`, `AC-14`, `AC-17`, `AC-19`, `AC-20`, `AC-21`, `AC-30`, `AC-33`.

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 | Multi-tenant & Data Scope | `CrmRlsIntegrationTest` 6/6, `UnifiedSchemaRlsTest` 11/11, `CrmOwnDataScopeIntegrationTest` 2/2, `CrmAuditApiIntegrationTest` 5/5; API scope 11 user/9 role (OWN salesrep/telesales/CS, TEAM, BRANCH, ALL); **r3 audit scope (`BUG-826` Verified):** 3 role scoped (`SALES_MANAGER` TEAM, `BRANCH_MANAGER`/`AR_ACCOUNTANT` BRANCH) × 11 check lọc scope + ngoài scope 404 `CRM_ENTITY_NOT_FOUND`/0 dòng; 5 role ALL × 7 check giữ hành vi cũ; `SALES_REP` 403 ×6; token export issuer-only + Redis actor-scoped TTL 900s; UI F8 salesrep/CS + r3 `BRANCH_MANAGER`/`AUDITOR` audit drawer + export; **r4 regression:** `AUDITOR` audit ALL cũ 200/155, `BUG-826` checks Pass (branchmgr HCM lineage 404 `CRM_ENTITY_NOT_FOUND`, auditor HCM lineage 200, salesrep audit 403), `CrmRlsIntegrationTest` 6/6 + `CrmAuditApiIntegrationTest` 5/5 | **Pass** | `results-api.json` r3 `scope.*` 15/15 + `audit.*` + r4 `regression.bug826.*`/`regression.audit-all-old`; `f24`, `f24b`; `r3-01`–`r3-05`; log `02-crm-suite` r4 |
| AC-02 | Ranh giới & Entity Registry | `ModuleBoundaryArchitectureTest` 6/6, `ModuleRegistryTest` 6/6, `ModuleFoundationIntegrationTest` 4/4, manifest 11 module | **Pass** | Log `08-boundary-registry`, `09-foundation`; static `served.module.crm.main.js` |
| AC-03 | Lead & Duplicate Guard | `CrmLeadApiIntegrationTest` 8/8; F-01 leads (58 dòng), filter referrer, context menu 9 mục | **Pass** | Log `02-crm-suite`; `f01`, `f02`, `f03` |
| AC-04 | Convert Lead 3-trong-1 | `CrmLeadApiIntegrationTest` (convert 3-trong-1), seed `convertedLead2`, F-01 Customer 360 | **Pass** | Log `02-crm-suite`; `f05` |
| AC-05 | Customer 360 & Contacts | `CrmAccountApiIntegrationTest` 7/7; F-01 nested route + tab URL `/orders`, `/debt`, 4 KPI, 5 rổ tuổi nợ dịch đúng + 5 ID duy nhất | **Pass** | Log `02-crm-suite`; `f05`, `f06`; `F1.customer360.ar-buckets` |
| AC-06 | Pipeline Kanban & Guardrails | `CrmOpportunityApiIntegrationTest` 2/2; F-02 Kanban `?view=kanban`, stage filter `?stage=…&view=table` | **Pass** | Log `02-crm-suite`; `f07`–`f10` |
| AC-07 | Bảng giá & Báo giá Versioning | `CrmQuotationApiIntegrationTest` 3/3; F-03 quotations (15 dòng), drawer q2, banner immutable `border-accent/40` | **Pass** | Log `02-crm-suite`; `f11`, `f12`, `f12b` |
| AC-08 | Duyệt Chiết khấu `workflow` | `CrmQuotationApiIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5; SoD API: maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED`; owner≠creator 403, approver khác 200; **r3:** `DISCOUNT_APPROVAL` gán `SALES_MANAGER` (role holder), maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED` qua CRM approval-action; UI drawer duyệt được desktop + mobile `390×844` (overflow 0, 1 `<h1>`, touch 92/0 bad); **r4 regression:** `wf.discount.assigned-salesmgr`, maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED`, `regression.salesmgr-old-approval` 200 | **Pass** | Log `02-crm-suite`; API r3 `sod.*` 18/18 + r4 `wf.discount.*`/`regression.salesmgr-old-approval`; `f12`; `r3-12`–`r3-15` |
| AC-09 | Sales Order & Kho (`inventory`) | `CrmSalesOrderApiIntegrationTest` 3/3, `InventoryInProcessApiIntegrationTest` 5/5; SO1 DELIVERED, reserve/delivery, 422 `CRM_ORDER_INSUFFICIENT_STOCK`; merge SO DELIVERED qua kho `WH-QA-HCM` | **Pass** (ghi chú **BUG-815** Medium Open — Deferred theo PM decision; workaround `bin_mode=NONE`) | Log `02-crm-suite`, `03-inventory-inprocess`; `f13`, `f14`; API `sod.merge.*` |
| AC-10 | Hạn mức Công nợ & Concurrency | `CrmCreditConcurrencyIntegrationTest` 1/1; credit 422 `CRM_CREDIT_LIMIT_EXCEEDED`; **r3:** đơn vượt hạn mức `SO-00019` và yêu cầu tăng hạn mức tạo `PENDING_APPROVAL` + gán CFO, nhưng không có đường duyệt HTTP/UI cho role holder (Finding A — ghi tại AC-21; concurrency vẫn 1/1 Pass); **r4 (`BUG-828` Verified):** `CFO` duyệt `CREDIT_OVERRIDE` qua workflow API 200 → đơn `CONFIRMED`, link `APPROVED`; reject 200 → `DRAFT`, link `REJECTED`; `CFO` duyệt `CREDIT_LIMIT_CHANGE` 200 → `credit_limit=5000000`/`NET45`/pending `null`; reject 200 → hạn mức giữ nguyên `0`; `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; UI order drawer desktop + mobile `390×844` duyệt/reject Pass; inbox `/apps/workflow` duyệt `CREDIT_LIMIT_CHANGE` Pass (OBS-01 console) | **Pass** (BUG-828 Verified; ghi chú OBS-01 inbox) | Log `02-crm-suite`; API r4 `wf.credit-override.*`, `wf.credit-limit.*`; browser `R4.order.*`, `R4.inbox.credit-limit.*`; ảnh `r4-01`–`r4-08` |
| AC-11 | Hủy Đơn Nhả Giữ Hàng | `CrmSalesOrderApiIntegrationTest` 3/3; cancel `CANCELLED`, backorder không giữ ảo | **Pass** | Log `02-crm-suite`; F-03 backorder row `SO-00004` |
| AC-12 | Hợp đồng & Milestones | `CrmContractArApiIntegrationTest` 2/2, `CrmNotificationEventHandlerIntegrationTest` 5/5; F-04 2 milestone/1 order; **r3:** `CONTRACT_APPROVAL` gán `CFO` (admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`), CFO duyệt 200 `ACTIVE` qua CRM approval-action; UI drawer Hợp đồng báo chưa có công việc phê duyệt (Finding B); **r4 (`BUG-829` Verified):** detail draft `approval_task_id=null`, pending = task id, sau duyệt `null` (snake_case); `CFO` duyệt qua drawer desktop + mobile `390×844`: dialog `unavailable=0`/`submitBtn=1`, 200 `ACTIVE`, UI `ĐANG HIỆU LỰC`, nút duyệt biến mất, overflow 0/1 `<h1>`/touch 109-0 bad/0 raw key/0 `console.error`; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE` | **Pass** (BUG-829 Verified) | Log `02-crm-suite`; API r4 `bug829.contract.*`, `wf.contract.*`; browser `R5.contract.*`; `f15`; `r4-12`–`r4-14`; `r3-06`–`r3-08` |
| AC-13 | Phiếu Thu, AR Ledger & Tuổi nợ | `CrmContractArApiIntegrationTest` 2/2, `CrmAppendOnlyIntegrationTest` 3/3; F-04 aging 5 rổ, outstanding 2.500.000 | **Pass** | Log `02-crm-suite`; `f16` |
| AC-14 | Đổi / Trả Hàng (`RMA`) Khép Kín | `CrmRmaApiIntegrationTest` 2/2, `CrmOutboxIdempotencyIntegrationTest` 4/4; RMA1 PENDING_APPROVAL, `RETURN_IN`; **r3:** `RMA_APPROVAL` gán `BRANCH_MANAGER` (owner không manager vẫn gán), branchmgr duyệt 200 `APPROVED_WAIT_INVENTORY` qua CRM approval-action; UI drawer RMA báo chưa có công việc phê duyệt (Finding B); **r4 (`BUG-829` Verified):** detail draft `approval_task_id=null`, pending = task id, sau duyệt `null`; `BRANCH_MANAGER` duyệt qua drawer desktop + mobile `390×844`: dialog `unavailable=0`/`submitBtn=1`, 200 `APPROVED_WAIT_INVENTORY`, UI `CHỜ NHẬP KHO`, nút duyệt biến mất, overflow 0/1 `<h1>`/touch 78-0 bad/0 raw key/0 `console.error`; owner `empSalesRep` manager `NULL` vẫn gán branchmgr | **Pass** (BUG-829 Verified) | Log `02-crm-suite`; API r4 `bug829.rma.*`, `wf.rma.*`; browser `R5.rma.*`; `f17`, `f18`; `r4-15`–`r4-17`; `r3-09`–`r3-11` |
| AC-15 | Ticket `SLA` & Tạm Dừng | `CrmTicketApiIntegrationTest` 2/2; F-06 SLA summary + CSAT section | **Pass** | Log `02-crm-suite`; `f19`, `f20`, `f20b` |
| AC-16 | Báo cáo & Thống kê | `CrmReportApiIntegrationTest` 1/1; F-10 reports 6 metric node | **Pass** | Log `02-crm-suite`; `f29` |
| AC-17 | API Contract & Code Quality | `CrmApiContractIntegrationTest` 6/6; API contract checks 5/5 (envelope, error 404 + errors/timestamp, page-size 400, enum 400, no-auth 401); **r4:** DTO mới `approval_task_id` serialize snake_case (contract/RMA/order detail), `CrmApiContractIntegrationTest` 6/6 + `CrmQaRetestRound3IntegrationTest` 6/6 | **Pass** | Log `02-crm-suite` r4; API `bug829.*approval-task-id`, `wf.credit-override.order-approval-task-id` |
| AC-18 | Data View, Sticky Table & Context Menu | F-10 default 100/20-50-100-200, sticky header, ẩn/hiện cột + reset, sort/size URL, context menu 9 item; viewport matrix **169/169**: `390×844` `?filters=1` toolbar 169px tự cuộn, vùng cuộn **206px**, cuộn tới dòng cuối OK, footer **725–835 ≤ 844**, touch 172/0 bad; `840×700` toggle hiển thị, toolbar thu gọn, vùng cuộn **467px** mặc định / **406px** filters-open, footer 645–687; `911×433` 200/139, `840×560` 327/266, `1366×768` 304, `1440×1000` 536; mọi viewport footer trong viewport, chỉ content cuộn, overflow 0 | **Pass** | `vp.390x844.filters-open.*`, `vp.840x700.*`, `probe-840x700-leads.png`, `probe-390x844-filters-open.png`, `vp-390x844-filters-open.png`, `vp-840x700-leads-filters-open.png`, `f02`, `f30`, `f31`; **`BUG-823`, `BUG-822` Verified** |
| AC-19 | Anti-Modal, Route-State, i18n & Zero-Emoji | Nested route/drawer URL/F5/Back/Forward đạt; 0 emoji; 0 `.spec.ts`; shared component; scan 22 màn 0 raw key; host + crm i18n parity (5028/5028, 6625/6625 r4); **r4:** URL drawer `?drawer=order&id=…&tab=approval`/`?drawer=contract&id=…`/`?drawer=rma&id=…` giữ state; 0 emoji, 0 raw key trên order/contract/RMA; workflow inbox merge có rawKey `CRM_ADMIN` từ badge role TopBar → **OBS-02** (Low đề xuất, báo PM); `npm run i18n:check` exit 0 | **Pass** (ghi chú OBS-02) | `results-id-scan.json`; `results-browser-routes.json`; r4 `results-browser-r4.json`; `logs/i18n-check.log`; ảnh `r4-01`–`r4-17` |
| AC-20 | Kiểm thử Thực dụng & Dual-Mode QA | **r4:** backend CRM **89/89** Pass trên PG/Redis thật (`_qa5_crm` + Redis `/9`, 24 class; 65 test còn lại r3 lịch sử 148/148); API **106/106** effective Pass (`api-r4` 105/106 + `api-perm-recheck` 1/1); browser `browser-r4` 44/48 + `fix-mobile-order` 8/8 + `recapture-r4` 3/3 + `cache-check-r4` 5/5; 0 `console.error` toàn bộ luồng CRM/order/contract/RMA/regression/cache; 3 Fail còn lại = OBS-01 (2 console-zero inbox `/apps/workflow`) + OBS-02 (1 rawKey role badge) — **quan sát mới ngoài CRM, báo PM**; desktop `1440×1000` + mobile `390×844` overflow 0/touch ≥40; static 58/58; **30 ảnh mới unique** (cross-dir overlap 0); 1 TR; served==local; regression R-06 Pass | **Pass** (quy trình/evidence đạt; OBS-01/OBS-02 ghi §5/§8) | `results-api.json` r4, `results-browser-r4.json`, `results-mobile-order-fix.json`, `results-recapture-r4.json`, `results-cache-r4.json`, `static-check-results.json`; §6 |
| AC-21 | Phê duyệt `SoD` & Lưu vết 4 Tầng | `CrmAuditApiIntegrationTest` 5/5, `CrmRolePermissionIntegrationTest` 5/5, `CrmSodGuardIntegrationTest` 5/5, `CrmQaRetestRound3IntegrationTest` 6/6; SoD 403 `SOD_VIOLATION` (quotation/contract/merge/reassign); audit scope 4 tầng + audit drawer diff + lineage Pass (`BUG-826` Verified không hồi quy); **r3 role-based DOA (`BUG-827` Open):** 8/8 workflow gán đúng role holder, fallback `TENANT_ADMIN`+`TENANT_OWNER` đúng, 4/8 workflow duyệt được; **r4 (`BUG-827`/`BUG-828`/`BUG-829` Verified):** 7/7 workflow có trigger HTTP duyệt được bởi role holder — `DISCOUNT_APPROVAL` salesmgr 200 `APPROVED`; `CONTRACT_APPROVAL` cfo 200 `ACTIVE` (drawer desktop+mobile); `RMA_APPROVAL` branchmgr 200 `APPROVED_WAIT_INVENTORY` (drawer desktop+mobile); `PAYMENT_REVERSAL` cfo 200 `REVERSED`; `CREDIT_OVERRIDE` cfo 200 → `CONFIRMED`/reject `DRAFT` (drawer desktop+mobile); `CREDIT_LIMIT_CHANGE` cfo 200 → `5000000`/reject giữ nguyên (inbox); `CUSTOMER_MERGE` crmadmin 200 → source `INACTIVE` merged/target `ACTIVE`/reject tách riêng (inbox); `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; fallback `qa-s14-fb` owner 200 → contract `ACTIVE`; `OWNER_REASSIGN` vẫn không trigger HTTP (quan sát C); OBS-01/OBS-02 mới trên inbox/topbar báo PM | **Pass** (BUG-827/828/829 Verified; ghi chú OBS-01/OBS-02) | Log `02-crm-suite` r4; API r4 `wf.*`, `fallback.*`, `perm.*`, `regression.*`; browser `R4.*`, `R5.*`; ảnh `r4-01`–`r4-17` |
| AC-22 | Tích hợp Dynamic Form Builder | `CrmFormIntegrationTest` 2/2, `FormDefinitionQueryContractsIntegrationTest` 5/5; schema TENANT/BRANCH + system locked + snapshot; UI 7 drawer form động, schema `CRM_*` 200, 0 console.error | **Pass** | API `form.*`; `F1..F6.drawer-form-schema`; `F10.form-schema.all-200-CRM`; `f12b` |
| AC-23 | Kết xuất Báo giá, Hợp đồng, `VietQR` & Email | PDF 4 loại 200 + watermark + glyph dấu 11/11 + DejaVuSans Type0; signed URL 200; lỗi 401/403/404; 410 expired Pass; email drawer 200 + history + email row 22; gửi email mới qua drawer ghi outbox `doctpl.email.sent` `source_module='document-template'` → `crm_processed_events` + `crm_email_logs` + activity `EMAIL`/`EMAIL_SENT` trong API + Customer 360 Activity Timeline, replay idempotent; `doctpl.output.issued` render mới ghi document link + processed event; drawer không tự chọn/không hiển thị UUID, default/`templateId`/mã `QA_BAO_GIA` đều 200, 0 `console.error` | **Pass** | API `document.*` 25/25, `signed.*` 6/6, `email.*` 7/7, `render.*` 2/2; probe-824 15/15, probe-825 10/10; `f28`, `f33`–`f35`, `bug824-r2-*`, `bug825-r2-*`, `pdf-*-page1.png`; **`BUG-824`, `BUG-825` Verified**; ghi chú DOCX/HTML/VietQR visual — §8 |
| AC-24 | Module #11 in-process & Lifecycle | `ModuleRegistryTest` 6/6 (11 module, 183 permission/63 `crm:*`), boundary 6/6, foundation 4/4; toggle off → 403 `MODULE_DISABLED_FOR_TENANT` (leads/overview), manifest/menu ẩn, UI báo module tắt; bật lại dữ liệu còn (API total 58; UI rows 58) | **Pass** | API `module.*` 9/9; `module-toggle-ui.mjs` 8/8; log `08`, `09`; `module-toggle-*.png` |
| AC-25 | Direct Sales Path (Q1) & Pre-order/Backorder (Q5) | Seed direct opp/quote/SO, Q1 audit; backorder `CONFIRMED_BACKORDER` không reserve; thiếu hàng 422 + alternatives; cancel release | **Pass** | Log `02-crm-suite`; F-02/F-03; `f13` |
| AC-26 | RMA Variants (Credit Note / Refund / Exchange / Restocking Fee) | `CrmRmaApiIntegrationTest` 2/2; RMA-00001/2/3 đủ 3 hình thức; state machine; `RETURN_IN` | **Pass** | Log `02-crm-suite`; `f17`, `f18` |
| AC-27 | CSAT Sau Đóng Ticket | `CrmTicketApiIntegrationTest` 2/2; F-06 CSAT section; tắt CSAT theo tenant | **Pass** | Log `02-crm-suite`; `f20b` |
| AC-28 | Tenant Configuration (US-24) | `CrmSettingsApiIntegrationTest` 5/5; API settings 9/9: 422 `CRM_SETTINGS_INVALID`, 403 salesrep, crmadmin cập nhật (lead_sla_hours=48, pct=20), audit 472, restore | **Pass** | Log `02-crm-suite`; API `settings.*`; `f23`, `f26` |
| AC-29 | Context Continuity & Minimal Actions | Key/scope/212 byte/whitelist/no PII/URL-first/3 records giảm 100%/isolation Pass; forget xóa URL + `context` + `filters.branch_id`, màn sau không tái áp dụng; branch/pipeline không hợp lệ bị bỏ qua im lặng, 0 request sai, memory dọn sạch | **Pass** | `results-browser-routes.json` `ctx.*`; §4.12 |
| AC-30 | Screen Header, Info Copy, Filter/Toolbar & Form/Drawer | 1 `<h1>`/màn (0 màn lỗi/22 màn scan), control desktop 32/40, drawer footer không che field cuối, validation 1 nơi, 0 raw key/emoji/console.error; **r4:** order/contract/RMA drawer desktop + mobile `390×844` 1 `<h1>`, overflow 0, touch ≥40 (order 126/0, contract 109/0, RMA 78/0 bad), reject thiếu lý do hiển thị 1 lỗi inline + `aria-invalid=true`; 0 raw key/emoji/console.error trên toàn bộ màn CRM; OBS-02 badge role `CRM_ADMIN` TopBar (workflow inbox) | **Pass** (ghi chú OBS-02) | `results-id-scan.json`; `results-browser-viewports.json`; `results-browser-r4.json`; `results-mobile-order-fix.json`; ảnh `r4-01`–`r4-24` |
| AC-31 | URL-Driven State & Route Alias | 4 root/alias hydrate `/settings/apps/crm/home` replace, **overview=1**, push=0, không loop; `/apps/crm/settings` → `/settings/apps/crm/settings` replace=1; F5/Back/Forward đạt; deep link thắng bộ nhớ | **Pass** | `results-browser-routes.json` `route.*`; §4.12 |
| AC-32 | Stable Element ID | 22 màn/**9076 ID** (7646 `crm-*`), 0 ID trùng, 0 raw key, 5 bucket ID duy nhất; quan sát snake_case cột/UUID cell (§8) | **Pass** | `results-id-scan.json`; `F1.customer360.ar-buckets` |
| AC-33 | Static Cache, Build-Token & Served==Local | **r4:** `static-check-r4.mjs` 58/58 Pass — served==image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 `main.js` (crm `42f630b8044903f1d47766edf8675ad8`) + 11 styles + crm i18n `vi` `03eab2c5613fadb5876cf67b9191f591`/`en` `ee9d661f7f40310c7ce8190a260106b3`; token served `c7c511cb9cb9192e`; 1 `Cache-Control`; no-cache/immutable; 404 module không SPA; old-cache/revalidate Pass; host dist rebuild khớp image crm `main.js`/i18n; `cache-check-r4.mjs` fresh/warm/old-token/persistent 5/5 (0 console.error) | **Pass** | `static-check-results.json` r4; `results-cache-r4.json`; ảnh `r4-22`–`r4-24`; §6.3 |
| AC-34 | Referral — Lưu Người Giới Thiệu | API 14/14 (4 loại, inactive/not-found, missing name, invalid type, none shape, self-ref 422, out-of-scope 403, no commission endpoint/field, fallback `Đỗ Văn Sơn` inactive); audit diff referrer | **Pass** | API `referral.*`; `f03`, `f04`; log `02-crm-suite` |

Chỉ ghi `Pass` khi có baseline, actual/expected và ảnh/log tương ứng. `Not Run`/`Blocked` không thay `Pass`.

## 3. Môi trường, baseline và dữ liệu

- **Baseline:** `origin/develop` `a275a6cd9d6347110b75ca707d5c457349e4d4d0` (merge PR #187 — `TASK-818`, `BUG-827`/`BUG-828`/`BUG-829`); local HEAD `802beffea20fa68ab727b0856a2de2377c7dc5b5` (nhánh `docs/sprint-14-tr-1-3-final`) có tree `205bbad6208a4feffafbb95b3d55e48054bfa3fd` **giống hệt** `origin/develop` `205bbad6…`; working tree sạch trước khi chạy (chỉ thêm thư mục evidence r4 untracked; không commit/push trong phiên QA).
- **Image/container:** rebuild/redeploy từ baseline `a275a6cd` lúc 2026-12-23 12:21:31 +07 (backend) / 12:23:09 +07 (web): `openerp/openerp-backend:sme-local` `552c856d2e111935da3f733ea503ac5490c485271db63797c72ab56edef237d7`, `openerp/openerp-web:sme-local` `6c8bd25d66e4a3bc56c63f94dff54dff252a4b4a5ed521ccf85fe3080c345d47`; `docker compose up -d --no-deps backend web` giữ nguyên PostgreSQL/Redis/volume (`openerp-pgdata`, `openerp-storage`); container start 2026-12-23 05:23:47Z / 05:24:09Z (12:23:47 / 12:24:09 +07), 4 container `Up … (healthy)`; PostgreSQL/Redis start 2026-12-21 14:03:09Z, uptime 39h (không reset, không `down -v`).
- **Schema/migration:** Flyway trên `openerp`: `12.14.0 crm module schema` success=`t`, `12.15.0 crm module seed` success=`t` (không đổi); không có migration mới ở r4 (PR #187 chỉ sửa Java/DTO/UI/test); tenant QA `qa-s14-crm` giữ 11 module ACTIVE; tenant `qa-s14-fb` giữ nguyên; seeder CRM chạy lúc startup: xóa 11 key `sec:ctx:*`, chèn 5 dòng `role_permissions` (`workflow:task:action`).
- **Hạ tầng thật:** PostgreSQL 16-alpine + Redis 7.2-alpine (16 DB index 0–15). Backend r4 dùng DB/Redis riêng: `openerp_test_s14_qa5_crm` (CRM, Redis DB 9) + các property `_qa5_append`/`_qa5_backfill`/`_qa5_rls` cho test `db.*` (tự tạo/drop; sau chạy chỉ còn `_qa5_crm`); đối chiếu `PG_VERSION` (`logs/pgversion-check.txt`): trong cửa sổ 05:16–06:04 UTC chỉ `openerp_test_s14_qa5_crm` thay đổi; DB protected có `PG_VERSION` ≤ 2026-12-23 05:04:37 UTC; 4 harness `_807_*` và các suite ngoài CRM không chạy lại r4 (giữ kết quả lịch sử r3). Không dùng H2/mock DB.
- **Dữ liệu:** seed additive tenant `qa-s14-crm` (§0.3); r4 chỉ bổ sung fixture additive (2 phiếu nhập 40 SKU-S14-002 vào `WH-QA-HN`, account/order/contract/RMA/credit-limit/merge UI/API) + bật/tắt `credit_override_enabled` có restore; không sửa/xóa tenant khác, không reset volume, không xóa tenant `qa-s14-fb`.
- **Công cụ:** Playwright chromium (headless) qua `e2e/node_modules/playwright`, script QA tạm `.tmp/qa-s14-r4/{postdeploy-check.mjs,api-r4.mjs,api-perm-recheck.mjs,browser-r4.mjs,fix-mobile-order.mjs,recapture-r4.mjs,cache-check-r4.mjs,static-check-r4.mjs,backend-r4.sh,pwlib.mjs,lib.mjs}`; kết quả thô `.tmp/qa-s14-r4/results-*.json`, `static-check-results.json`, `evidence-md5.json`; log `.tmp/qa-s14-r4/logs/`; selector theo `#id` (UI/UX Mục 8); `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` kiểm tài liệu.
- **Giới hạn môi trường:** (1) Redis 7 chỉ 16 DB (0–15) → r4 dùng riêng `/9` cho CRM (không flush DB nào); (2) không có SMTP/Mailpit thật — mail mock (`OPENERP_MAIL_MOCK=true`); (3) `CrmTestEnv` (CRM) recreate `openerp_test_s14_qa5_crm` mỗi lần chạy; (4) `-Duser.timezone=UTC` dùng cho CRM suite để tránh flake múi giờ; (5) host dist token `87d8c2df8df42cf7` khác image/served `c7c511cb9cb9192e` do Tailwind (`hostOnlySelectors=80`, `imageOnlySelectors=0`; crm `main.js`/i18n host==image); (6) màn workflow inbox `/apps/workflow` gọi eager endpoint admin-only → 403/console errors/banner cho role holder (OBS-01); badge role `CRM_ADMIN` raw code TopBar (OBS-02); (7) tồn kho SKU-S14-002 bị reservation ACTIVE cũ giữ chỗ → phải nhập bổ sung additive 40 để test mobile order (BUG-815 deferred, dữ liệu QA); (8) r4 chỉ chạy lại CRM full suite 89/89 (24 class), 65 test ngoài CRM giữ kết quả r3.

## 4. Kiểm thử theo luồng sử dụng

> **Lịch sử 1.2/1.3:** các flow F-01…F-10, 4.11 viewport, 4.12 route/cache, 4.13 regression 10 module, 4.14 module toggle và R-01…R-03 (§4.15) được chạy trên baseline 1.2/1.3 — giữ nguyên làm bằng chứng lịch sử. **Lượt retest vòng 4 (baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`) chạy 3 flow R-04…R-06 tại §4.16**, kèm regression smoke + cache trong R-06; không chạy lại toàn bộ F-01…F-10, 4.11–4.14, R-01…R-03 (backend CRM full suite §6.1 + regression R-06 phủ hồi quy).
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

### 4.16. Retest vòng 4 — `TASK-818` (`BUG-827`, `BUG-828`, `BUG-829`), baseline `a275a6cd`

> Lượt retest vòng 4 (baseline `a275a6cd`, image backend `552c856d2e11` + web `6c8bd25d66e4`, token served `c7c511cb9cb9192e`) chạy 3 flow R-04…R-06; F-01…F-10/4.11–4.14/R-01…R-03 giữ bằng chứng lịch sử; regression smoke + cache ở R-06 và backend CRM full suite §6.1. Script: `.tmp/qa-s14-r4/{postdeploy-check.mjs,api-r4.mjs,api-perm-recheck.mjs,browser-r4.mjs,fix-mobile-order.mjs,recapture-r4.mjs,cache-check-r4.mjs,static-check-r4.mjs,backend-r4.sh}`; kết quả thô `.tmp/qa-s14-r4/results-*.json`; log `.tmp/qa-s14-r4/logs/`.

#### R-04 — Duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` theo role holder (`BUG-828`, `BUG-827`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `CFO` (role holder) duyệt/từ chối `CREDIT_OVERRIDE` qua drawer đơn hàng desktop + mobile `390×844` và duyệt `CREDIT_LIMIT_CHANGE` qua workflow inbox `/apps/workflow`; `CRM_ADMIN` duyệt `CUSTOMER_MERGE` qua inbox; `admin`/`admin2` thử duyệt; tenant fallback `qa-s14-fb` (`TENANT_ADMIN`/`TENANT_OWNER`) |
| Tiền điều kiện | Baseline `a275a6cd` deploy lại giữ PostgreSQL/Redis/volume; 11 key `sec:ctx:*` cũ bị xóa; 5 role nghiệp vụ + `TENANT_ADMIN`/`TENANT_OWNER` có `workflow:task:action`; fixture additive r4 (order `SO-00033`/`SO-00038`/`SO-00035`, credit-limit, merge); kho `WH-QA-HN` được nhập bổ sung 40 SKU-S14-002 |
| AC liên quan | AC-08, AC-10, AC-12, AC-14, AC-20, AC-21 |
| Kết quả | **Pass** (nghiệp vụ `BUG-828`/`BUG-827` Verified; bước 11 `console.error` inbox Fail = **`BUG-830`** Medium + **`BUG-831`** Low Open — PM đã cấp, `TASK-819` In Progress; verdict tổng `CONDITIONAL`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Post-deploy: quét Redis `sec:ctx:*`; gọi inbox bằng token cũ trước deploy (CFO/CRM_ADMIN/admin2/salesrep); đăng nhập mới 11 user; SQL `role_permissions` | Key cũ bị xóa; token cũ role holder inbox 200 (context dựng lại từ DB dù JWT cũ thiếu quyền); salesrep 403; login mới đúng ma trận; 7 role approver/fallback=1, 4 role non-approver=0 | `postdeploy-check.mjs` **11/11 Pass**: `sec:ctx` before 11 → after 0; token cũ CFO/CRM_ADMIN/admin2 inbox 200, salesrep 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; JWT CFO cũ `workflow:task:action=false`; login mới CFO 34/33, CRM_ADMIN 64/63, salesmgr 43/42, branchmgr 49/48, ar 27/26, salesrep 35/35; SQL grants 7=1/4=0; log seeder `CRM role seed invalidated 11 cached security context(s)`, `5 row(s) inserted` | Pass |
| 2 | `CREDIT_OVERRIDE`: đơn vượt hạn mức `PENDING_APPROVAL` gán CFO; `admin2`/`admin` thử duyệt; `CFO` gọi `POST /api/v1/workflow/tasks/{id}/actions`; kiểm callback; nhánh reject | `admin2`/`admin` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200; đơn `CONFIRMED`/`CONFIRMED_BACKORDER`, link `APPROVED`, `approval_task_id=null`; reject 200 → `DRAFT`, link `REJECTED` | assignee CFO; `admin2`/`admin` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200 `WORKFLOW_TASK_ACTION_SUCCESS`; callback `CONFIRMED`, link `APPROVED`, `approval_task_id=null`; reject 200 → `DRAFT`, link `REJECTED` | Pass |
| 3 | `CREDIT_LIMIT_CHANGE`: yêu cầu tăng hạn mức `PENDING_APPROVAL` gán CFO; `admin2` thử duyệt; `CFO` duyệt; nhánh reject | `admin2` 403; CFO 200 → `credit_limit=5000000`, `NET45`, pending `null`, link `APPROVED`; reject → giữ nguyên `0`, pending `null`, link `REJECTED` | `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200; `credit_limit=5000000`, `payment_term=NET45`, `credit_limit_pending=null`, link `APPROVED`; reject 200 → `credit_limit=0`, pending `null`, link `REJECTED` | Pass |
| 4 | `CUSTOMER_MERGE`: `admin2` tạo yêu cầu merge account nguồn có receivable mở; `admin2` thử duyệt; `CRM_ADMIN` duyệt; nhánh reject | Assignee `CRM_ADMIN`; `admin2` 403; CRM_ADMIN 200 → source `INACTIVE`, `merged_into=target`, `archived_at`, target `ACTIVE`, link `APPROVED`; reject → source `ACTIVE` tách riêng, link `REJECTED` | assignee `…0010`; `admin2` 403; CRM_ADMIN 200; source `INACTIVE`/`merged_into=target`/`archived=true`, target `ACTIVE`, link `APPROVED`; reject 200 → source `ACTIVE`, `merged_into=null`, `archived=null`, link `REJECTED` | Pass |
| 5 | Fallback tenant `qa-s14-fb`: submit hợp đồng; đọc assignees; `fb-owner` duyệt workflow API | Chỉ `TENANT_ADMIN`+`TENANT_OWNER` của `qa-s14-fb`; owner duyệt 200 → hợp đồng `ACTIVE` | Assignees chỉ `…fb-admin` + `…fb-owner` (loại CFO inactive + CFO tenant QA); `fb-owner` 200 `WORKFLOW_TASK_ACTION_SUCCESS`; hợp đồng `ACTIVE` | Pass |
| 6 | Order drawer UI desktop `1440×1000` — `CFO` mở `SO-00033` tab Phê duyệt; duyệt; mở lại drawer | Panel duyệt + nút Duyệt/Từ chối (`unavailable=0`); duyệt → `CONFIRMED`/`ĐÃ XÁC NHẬN`, nút duyệt biến mất, `idle=1`; overflow 0, 1 `<h1>`, 0 raw key/emoji, 0 `console.error` | `panel=1 approveBtn=1 rejectBtn=1 unavailable=0 status="Chờ duyệt" approve="Duyệt" reject="Từ chối"`; approve → `CONFIRMED`, `approval_task_id=null`; final UI `ĐÃ XÁC NHẬN`, `approveBtn=0`, `idle=1`; overflow 0, h1=1, rawKey=[], emoji=[], consoleErrors=0 | Pass |
| 7 | Order drawer UI mobile `390×844` — `CFO` mở `SO-00038` tab Phê duyệt; duyệt; mở lại drawer | Panel + nút; overflow 0, 1 `<h1>`, touch ≥40; duyệt → `CONFIRMED`/`ĐÃ XÁC NHẬN` | `panel=1 overflow=0 h1=1 touch=126/bad=0 rawKey=[] emoji=[] status="Chờ duyệt" approveBtn=1 rejectBtn=1`; approve → `CONFIRMED`, `approval_task_id=null`; final `ĐÃ XÁC NHẬN`, `approveBtn=0`, `idle=1`, overflow 0, h1=1, consoleErrors=0 (`fix-mobile-order.mjs` 8/8 Pass) | Pass |
| 8 | Order drawer UI desktop — `CFO` reject `SO-00035`: bấm Từ chối không nhập lý do; nhập lý do rồi xác nhận | Lỗi inline 1 nơi `Vui lòng nhập lý do từ chối.` + `aria-invalid=true`; reject → `DRAFT`/`NHÁP`, nút duyệt biến mất, 0 console | `errorText="Vui lòng nhập lý do từ chối." aria-invalid=true`; reject → `DRAFT`, `approval_task_id=null`; UI `NHÁP`, `approveBtn=0`; consoleErrors=0 | Pass |
| 9 | Workflow inbox `/apps/workflow` — `CFO` mở task `CREDIT_LIMIT_CHANGE`, xem drawer, bấm "Đồng ý"; kiểm account | Task hiện trong "Việc của tôi"; drawer có nút Đồng ý/Từ chối; duyệt → `credit_limit=5000000`, pending `null` | `openBtn=1`, drawer `#workflow-screen-drw-1` có `approveBtn=1`/`rejectBtn=1`; bấm Đồng ý → account `credit_limit=5000000`, `credit_limit_pending=null`; overflow 0, h1=1, rawKey=[], emoji=[]; **consoleErrors=8** (OBS-01) | Pass (nghiệp vụ; OBS-01) |
| 10 | Workflow inbox `/apps/workflow` — `CRM_ADMIN` mở task `CUSTOMER_MERGE`, xem drawer, bấm "Đồng ý"; kiểm account | Task hiện trong inbox; drawer có nút; duyệt → source `INACTIVE` merged, target `ACTIVE` | `openBtn=1`, overflow 0, h1=1, emoji=[]; drawer `approveBtn=1`/`rejectBtn=1`; duyệt → source `INACTIVE`/`merged_into=target`/`archived=true`, target `ACTIVE`; rawKey `["CRM_ADMIN"]` từ badge role TopBar (OBS-02); **consoleErrors=8** (OBS-01) | Pass (nghiệp vụ; OBS-01/OBS-02) |
| 11 | Kiểm tra `console.error`/UI inbox cho cả 2 lượt (CFO + CRM_ADMIN) | 0 `console.error`, không banner lỗi | **Fail** — 8 `console.error`/lượt: 403 `/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`, `/workflow/instances/{id}` + 2 app error log; banner đỏ "Không tải được lượt chạy." trên đầu tab Việc của tôi → **OBS-01 = `BUG-830`** (Medium, Open; `TASK-819` In Progress); badge `CRM_ADMIN` raw code → **OBS-02 = `BUG-831`** (Low, Open; `TASK-819` In Progress) | **Fail** (OBS-01/OBS-02 → `BUG-830`/`BUG-831` Open) |

**Bằng chứng**

![Hình 101 — R-04 — CFO mở drawer đơn SO-00033 chờ duyệt: panel duyệt + nút Duyệt/Từ chối](evidence/qa-2026-12-23-r4/r4-01-cfo-order-pending-approval-desktop.png)

*Hình 101 — R-04 — `CFO` mở drawer đơn `SO-00033` (credit override) tab Phê duyệt: trạng thái "Chờ duyệt", panel ý kiến, nút `#crm-order-drawer-btn-approve` "Duyệt" + `#crm-order-drawer-btn-reject` "Từ chối"; desktop 1440×1000, 1 `<h1>`, overflow 0.*

![Hình 102 — R-04 — Đơn SO-00033 sau khi CFO duyệt: ĐÃ XÁC NHẬN](evidence/qa-2026-12-23-r4/r4-02-cfo-order-approved-final-desktop.png)

*Hình 102 — R-04 — Sau khi `CFO` duyệt trên drawer: trạng thái `ĐÃ XÁC NHẬN` + `ĐÃ GIỮ TỒN KHO`, nút duyệt biến mất, thông báo "Đơn hàng chưa ở trạng thái chờ duyệt."*

![Hình 103 — R-04 — Mobile 390×844: CFO mở drawer đơn SO-00038 chờ duyệt](evidence/qa-2026-12-23-r4/r4-03-mobile-cfo-order-pending-approval.png)

*Hình 103 — R-04 — Mobile `390×844`: drawer đơn `SO-00038` "CHỜ DUYỆT" có nút Duyệt/Từ chối, overflow 0, 1 `<h1>`, touch 126/0 bad.*

![Hình 104 — R-04 — Mobile 390×844: đơn SO-00038 ĐÃ XÁC NHẬN sau khi CFO duyệt](evidence/qa-2026-12-23-r4/r4-04-mobile-cfo-order-approved-final.png)

*Hình 104 — R-04 — Mobile `390×844`: sau khi `CFO` bấm Duyệt, đơn `SO-00038` hiển thị `ĐÃ XÁC NHẬN`/`ĐÃ GIỮ TỒN KHO`, nút duyệt biến mất, 0 `console.error`.*

![Hình 105 — R-04 — Đơn SO-00035 sau khi CFO từ chối có lý do: NHÁP](evidence/qa-2026-12-23-r4/r4-05-cfo-order-rejected-draft-desktop.png)

*Hình 105 — R-04 — Reject có lý do: đơn `SO-00035` chuyển `NHÁP` (DRAFT), nút duyệt biến mất; trước đó reject thiếu lý do hiển thị lỗi inline "Vui lòng nhập lý do từ chối." + `aria-invalid=true`.*

![Hình 106 — R-04 — CFO mở workflow inbox /apps/workflow: task CREDIT_LIMIT_CHANGE](evidence/qa-2026-12-23-r4/r4-06-cfo-workflow-inbox-credit-limit.png)

*Hình 106 — R-04 — `CFO` mở `/apps/workflow` "Việc của tôi" (20 task): task credit-limit hiển thị, 1 `<h1>`, overflow 0, 0 raw key/emoji; banner đỏ "Không tải được lượt chạy." + 8 `console.error` 403 (OBS-01).*

![Hình 107 — R-04 — Drawer task CREDIT_LIMIT_CHANGE của CFO với nút Đồng ý/Từ chối](evidence/qa-2026-12-23-r4/r4-07-cfo-workflow-task-drawer-credit-limit.png)

*Hình 107 — R-04 — Drawer `#workflow-screen-drw-1` task `CREDIT_LIMIT_CHANGE`: nút "Đồng ý" (`#workflow-screen-btn-30`) + "Từ chối" (`#workflow-screen-btn-29`).*

![Hình 108 — R-04 — Workflow inbox CFO sau khi duyệt credit limit](evidence/qa-2026-12-23-r4/r4-08-cfo-workflow-inbox-after-credit-limit.png)

*Hình 108 — R-04 — Sau khi `CFO` bấm Đồng ý: task biến mất khỏi inbox (19 task), account `credit_limit=5000000`, pending `null`.*

![Hình 109 — R-04 — CRM_ADMIN mở workflow inbox: task CUSTOMER_MERGE](evidence/qa-2026-12-23-r4/r4-09-crmadmin-workflow-inbox-merge.png)

*Hình 109 — R-04 — `CRM_ADMIN` mở `/apps/workflow` (8 task): task merge hiển thị, 1 `<h1>`, overflow 0; badge role `CRM_ADMIN` trên TopBar là raw code (OBS-02); banner lỗi + 8 `console.error` (OBS-01).*

![Hình 110 — R-04 — Drawer task CUSTOMER_MERGE của CRM_ADMIN](evidence/qa-2026-12-23-r4/r4-10-crmadmin-workflow-task-drawer-merge.png)

*Hình 110 — R-04 — Drawer task `CUSTOMER_MERGE`: nút Đồng ý/Từ chối; `CRM_ADMIN` là assignee.*

![Hình 111 — R-04 — Workflow inbox CRM_ADMIN sau khi duyệt merge](evidence/qa-2026-12-23-r4/r4-11-crmadmin-workflow-inbox-after-merge.png)

*Hình 111 — R-04 — Sau khi `CRM_ADMIN` bấm Đồng ý: task biến mất khỏi inbox; account nguồn `INACTIVE` merged vào target `ACTIVE`.*

#### R-05 — Duyệt Hợp đồng/RMA từ drawer (`BUG-829`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `CFO` duyệt Hợp đồng, `BRANCH_MANAGER` duyệt RMA qua drawer trên desktop `1440×1000` + mobile `390×844`; API detail trả `approval_task_id` |
| Tiền điều kiện | Baseline `a275a6cd`; hợp đồng `CTR-00026` (desktop)/`CTR-00027` (mobile) `PENDING_APPROVAL` gán CFO; RMA `RMA-00012` (desktop)/`RMA-00013` (mobile) `PENDING_APPROVAL` gán BRANCH_MANAGER |
| AC liên quan | AC-12, AC-14, AC-17, AC-20, AC-21 |
| Kết quả | **Pass** (`BUG-829` Verified; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API detail Hợp đồng draft → submit → pending → CFO `POST /crm/contracts/{id}/approval-action` → detail sau duyệt | `approval_task_id=null` khi draft, = task id khi pending (snake_case), `null` sau duyệt; CFO 200 `ACTIVE`; `admin2` 403 | draft `approval_task_id=null` snakeKey=true; pending = task id; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200 `CRM_CONTRACT_APPROVAL_ACTION_SUCCESS` `ACTIVE`; sau duyệt `approval_task_id=null` | Pass |
| 2 | API detail RMA draft → submit → pending → BRANCH_MANAGER `POST /crm/sales-returns/{id}/approval-action` → detail sau duyệt | `approval_task_id=null` khi draft, = task id khi pending, `null` sau duyệt; branchmgr 200 `APPROVED_WAIT_INVENTORY`; owner `empSalesRep` manager `NULL` vẫn gán branchmgr | draft `approval_task_id=null`; pending = task id; `empSalesRep.manager_employee_id=NULL` vẫn gán `…0005`; branchmgr 200 `CRM_RMA_APPROVAL_ACTION_SUCCESS` `APPROVED_WAIT_INVENTORY`; sau duyệt `null` | Pass |
| 3 | UI Hợp đồng desktop — CFO mở `CTR-00026`, bấm Duyệt, submit dialog, mở lại drawer | Pending `CHỜ DUYỆT`, nút Duyệt/Từ chối, overflow 0, 1 `<h1>`, 0 raw key; dialog `unavailable=0`/`submitBtn=1`; duyệt → `ACTIVE`/`ĐANG HIỆU LỰC`, nút duyệt mất, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `ACTIVE`, `approval_task_id=null`; final `ĐANG HIỆU LỰC`, `approveBtn=0`, overflow 0; consoleErrors=0 | Pass |
| 4 | UI RMA desktop — BRANCH_MANAGER mở `RMA-00012`, duyệt, mở lại drawer | Pending `CHỜ DUYỆT`, nút; dialog khả dụng; duyệt → `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO`, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `APPROVED_WAIT_INVENTORY`, `approval_task_id=null`; final `CHỜ NHẬP KHO`, `approveBtn=0`; consoleErrors=0 | Pass |
| 5 | UI Hợp đồng mobile `390×844` — CFO mở `CTR-00027`, duyệt | Overflow 0, 1 `<h1>`, touch ≥40, 0 raw key; dialog khả dụng; duyệt → `ACTIVE`/`ĐANG HIỆU LỰC`, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 touch=109/bad=0 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `ACTIVE`, `approval_task_id=null`; final `ĐANG HIỆU LỰC`, `approveBtn=0`, overflow 0; consoleErrors=0 | Pass |
| 6 | UI RMA mobile `390×844` — BRANCH_MANAGER mở `RMA-00013`, duyệt | Overflow 0, 1 `<h1>`, touch ≥40, 0 raw key; dialog khả dụng; duyệt → `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO`, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 touch=78/bad=0 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `APPROVED_WAIT_INVENTORY`, `approval_task_id=null`; final `CHỜ NHẬP KHO`, `approveBtn=0`; consoleErrors=0 | Pass |

**Bằng chứng**

![Hình 112 — R-05 — Desktop: CFO mở drawer Hợp đồng CTR-00026 chờ duyệt](evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-desktop.png)

*Hình 112 — R-05 — Desktop `1440×1000`: drawer hợp đồng `CTR-00026` "CHỜ DUYỆT", nút Duyệt/Từ chối, overflow 0, 1 `<h1>`.*

![Hình 113 — R-05 — Mobile 390×844: CFO mở drawer Hợp đồng CTR-00027 chờ duyệt](evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-mobile.png)

*Hình 113 — R-05 — Mobile `390×844`: drawer hợp đồng `CTR-00027` "CHỜ DUYỆT" có nút Duyệt/Từ chối, overflow 0, touch 109/0 bad.*

![Hình 114 — R-05 — Desktop: dialog Phê duyệt Hợp đồng khả dụng](evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-desktop.png)

*Hình 114 — R-05 — Dialog `#crm-contract-drawer-approval-dialog`: `unavailable=0`, nút submit Duyệt hiển thị, không còn thông báo "Chưa có công việc phê duyệt…".*

![Hình 115 — R-05 — Mobile 390×844: dialog Phê duyệt Hợp đồng khả dụng](evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-mobile.png)

*Hình 115 — R-05 — Mobile `390×844`: dialog Phê duyệt Hợp đồng có nút Duyệt, overflow 0, touch ≥40.*

![Hình 116 — R-05 — Desktop: Hợp đồng CTR-00026 ACTIVE sau khi CFO duyệt](evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-desktop.png)

*Hình 116 — R-05 — Desktop: sau khi duyệt, hợp đồng `CTR-00026` hiển thị `ĐANG HIỆU LỰC`, nút duyệt biến mất, `approval_task_id=null`.*

![Hình 117 — R-05 — Mobile 390×844: Hợp đồng CTR-00027 ACTIVE sau khi CFO duyệt](evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-mobile.png)

*Hình 117 — R-05 — Mobile `390×844`: hợp đồng `CTR-00027` `ĐANG HIỆU LỰC`, nút duyệt biến mất, 0 `console.error`.*

![Hình 118 — R-05 — Desktop: BRANCH_MANAGER mở drawer RMA-00012 chờ duyệt](evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-desktop.png)

*Hình 118 — R-05 — Desktop `1440×1000`: drawer RMA `RMA-00012` "CHỜ DUYỆT", nút Duyệt/Từ chối, overflow 0, 1 `<h1>`.*

![Hình 119 — R-05 — Mobile 390×844: BRANCH_MANAGER mở drawer RMA-00013 chờ duyệt](evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-mobile.png)

*Hình 119 — R-05 — Mobile `390×844`: drawer RMA `RMA-00013` "CHỜ DUYỆT" có nút Duyệt/Từ chối, overflow 0, touch 78/0 bad.*

![Hình 120 — R-05 — Desktop: dialog Phê duyệt Trả hàng khả dụng](evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-desktop.png)

*Hình 120 — R-05 — Dialog `#crm-rma-drawer-approval-dialog`: `unavailable=0`, nút submit Duyệt hiển thị.*

![Hình 121 — R-05 — Mobile 390×844: dialog Phê duyệt Trả hàng khả dụng](evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-mobile.png)

*Hình 121 — R-05 — Mobile `390×844`: dialog Phê duyệt Trả hàng có nút Duyệt, overflow 0, touch ≥40.*

![Hình 122 — R-05 — Desktop: RMA-00012 CHỜ NHẬP KHO sau khi BRANCH_MANAGER duyệt](evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-desktop.png)

*Hình 122 — R-05 — Desktop: sau khi duyệt, RMA `RMA-00012` hiển thị `CHỜ NHẬP KHO`, nút duyệt biến mất, `approval_task_id=null`.*

![Hình 123 — R-05 — Mobile 390×844: RMA-00013 CHỜ NHẬP KHO sau khi BRANCH_MANAGER duyệt](evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-mobile.png)

*Hình 123 — R-05 — Mobile `390×844`: RMA `RMA-00013` `CHỜ NHẬP KHO`, nút duyệt biến mất, 0 `console.error`.*

#### R-06 — Regression smoke, static cache & warm/persistent cache

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` (`admin`), `AUDITOR`, mobile `390×844`; static-check + cache browser / Xác nhận luồng CRM/static không hồi quy sau `TASK-818` |
| Tiền điều kiện | Baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`, token served `c7c511cb9cb9192e`; host dist đã rebuild |
| AC liên quan | AC-01, AC-03, AC-05, AC-08, AC-19, AC-20, AC-30, AC-33 |
| Kết quả | **Pass** (0 `console.error`; 0 raw key/emoji; 3 ảnh recapture ngữ cảnh mới) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API regression: settings restore, main CRM API, audit ALL cũ, salesmgr duyệt quotation cũ, `BUG-826` checks | Tất cả 200, dữ liệu cũ giữ nguyên, quyền audit scope không hồi quy | `regression.settings.restored` 200; leads/accounts/orders 200; auditor approvals 200/155; branchmgr HCM lineage 404 `CRM_ENTITY_NOT_FOUND`; auditor HCM lineage 200; salesrep audit 403; salesmgr approval 200 | Pass |
| 2 | Admin mở `/settings/apps/crm/leads` | 63 dòng, 1 `<h1>`, footer visible, overflow 0, 0 raw key/emoji, nút tạo hiển thị, 0 console | `rows=63 h1=1 footerVisible=true overflow=0 rawKey=[] createBtn=1`; consoleErrors=0 | Pass |
| 3 | Admin mở Customer 360 `ACC-S14-002` overview | 4 KPI, 5 rổ tuổi nợ, overflow 0, 1 `<h1>`, 0 raw key/emoji/console | `kpi=4 buckets=[true,true,true,true,true] overflow=0 h1=1 rawKey=[] emoji=[] consoleErrors=0` | Pass |
| 4 | `AUDITOR` mở `/leads` | Đọc được danh sách, không nút tạo, 0 console | `rows=63 createBtn=0`; consoleErrors=0 | Pass |
| 5 | Mobile `390×844` admin mở `/leads?status=NEW` | Danh sách lọc còn dòng, 1 `<h1>`, footer visible, overflow 0, touch ≥40, 0 console | `filter=status:NEW rows=62 h1=1 footerVisible=true overflow=0 touch=180/bad=0 consoleErrors=0` | Pass |
| 6 | Static `static-check-r4.mjs` | 58/58 Pass; served==image dist; token `c7c511cb9cb9192e`; headers/cache đúng; 404 module không SPA; old-cache/revalidate | **58/58 Pass**; index md5 `da61048471c7987d2db93934045b845e`; crm `main.js` `42f630b8044903f1d47766edf8675ad8`; crm i18n vi `03eab2c5613fadb5876cf67b9191f591`/en `ee9d661f7f40310c7ce8190a260106b3`; hostMatch true; token served `c7c511cb9cb9192e`; host token `87d8c2df8df42cf7` (deviation Tailwind); `hostOnlySelectors=80`, `imageOnlySelectors=0` | Pass |
| 7 | Cache browser `cache-check-r4.mjs`: fresh, warm reload, old-token styles, persistent profile reopen | Meta token == served; styles `?v=<token>`; warm assets 304; old token 200 `no-cache`; persistent reopen renders, 0 console | fresh meta `c7c511cb9cb9192e` links `styles.css?v=c7c511cb9cb9192e` DCL 77ms/load 109ms; warm DCL 91ms/load 92ms, `/modules/crm/main.js` 304 `no-cache`, root hashed `immutable`; old-token 200 len 126867 `no-cache`; persistent home DCL 109ms/load 111ms, contacts `ACC-S14-002` visible, overflow 0, h1=1; **5/5 Pass**, consoleErrors=0 | Pass |

**Bằng chứng**

![Hình 124 — R-06 — Admin Leads 63 dòng sau rebuild baseline a275a6cd](evidence/qa-2026-12-23-r4/r4-18-admin-leads-regression.png)

*Hình 124 — R-06 — Admin `/settings/apps/crm/leads`: 63 dòng, 1 `<h1>`, footer trong viewport, overflow 0, 0 raw key/emoji, 0 `console.error`.*

![Hình 125 — R-06 — Customer 360 ACC-S14-002: 4 KPI, 5 rổ tuổi nợ](evidence/qa-2026-12-23-r4/r4-19-admin-customer360-regression.png)

*Hình 125 — R-06 — Customer 360 `ACC-S14-002` (ngữ cảnh mới, tránh trùng ảnh r3): 4 KPI, 5 rổ tuổi nợ, overflow 0, 1 `<h1>`, 0 raw key/emoji/console.*

![Hình 126 — R-06 — AUDITOR chỉ đọc danh sách Leads, không nút tạo](evidence/qa-2026-12-23-r4/r4-20-auditor-leads-readonly.png)

*Hình 126 — R-06 — `AUDITOR` mở `/leads`: 63 dòng, không nút tạo, 0 `console.error`.*

![Hình 127 — R-06 — Mobile 390×844 Leads lọc ?status=NEW: footer hiển thị, overflow 0, touch 180/0 bad](evidence/qa-2026-12-23-r4/r4-21-mobile-leads-regression.png)

*Hình 127 — R-06 — Mobile `390×844` `/leads?status=NEW` (ngữ cảnh lọc mới): 62 dòng, 1 `<h1>`, footer trong viewport, overflow 0, touch 180/0 bad, 0 `console.error`.*

![Hình 128 — R-06 — Cache fresh: trang chủ CRM với meta build token và styles ?v=token](evidence/qa-2026-12-23-r4/r4-22-cache-fresh-home.png)

*Hình 128 — R-06 — Fresh load `/settings/apps/crm/home`: meta `openerp-build-token=c7c511cb9cb9192e`, link `styles.css?v=c7c511cb9cb9192e`, 0 `console.error`.*

![Hình 129 — R-06 — Cache warm: tab Hoạt động khách hàng sau reload](evidence/qa-2026-12-23-r4/r4-23-cache-warm-activities.png)

*Hình 129 — R-06 — Warm reload → Customer 360 tab Hoạt động; asset CRM revalidate 304 `no-cache`, root hashed `immutable`.*

![Hình 130 — R-06 — Persistent profile reopen: tab Liên hệ khách hàng ACC-S14-002](evidence/qa-2026-12-23-r4/r4-24-cache-persistent-contacts.png)

*Hình 130 — R-06 — Đóng/mở lại cùng browser profile: CRM render bình thường, token khớp served, tab Liên hệ `ACC-S14-002` hiển thị, overflow 0, 1 `<h1>`, 0 `console.error`.*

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
| [`BUG-827`](../07_items/BUG-827_crm_workflow_role_users_missing_roles.md) | Medium | Gán người duyệt workflow theo role không tới user giữ role thực tế (CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER) (`IR-02`, `REV-S14-004`) | Tenant có user giữ role nghiệp vụ; tạo task duyệt; role holder duyệt | Expected: role holder là assignee/candidate và duyệt được; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có role holder; Actual (trước fix): role users rỗng, chỉ tenant admin duyệt được | **Verified** — QA retest vòng 4 trên baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`: giữ `listUsersByRole` thật 5/5 role khớp SQL; 8/8 workflow gán đúng role holder (không admin/admin2; owner không manager vẫn gán branchmgr); fallback `qa-s14-fb` chỉ `TENANT_ADMIN`+`TENANT_OWNER`, owner duyệt 200 → contract `ACTIVE`; **7/7 workflow có trigger HTTP duyệt được bởi role holder:** `DISCOUNT_APPROVAL` salesmgr 200 `APPROVED`; `CONTRACT_APPROVAL` cfo 200 `ACTIVE` (drawer desktop+mobile); `RMA_APPROVAL` branchmgr 200 `APPROVED_WAIT_INVENTORY` (drawer desktop+mobile); `PAYMENT_REVERSAL` cfo 200 `REVERSED`; `CREDIT_OVERRIDE` cfo 200 → `CONFIRMED`/reject `DRAFT` (drawer desktop+mobile); `CREDIT_LIMIT_CHANGE` cfo 200 → `5000000`/reject giữ nguyên (inbox); `CUSTOMER_MERGE` crmadmin 200 → source `INACTIVE` merged/target `ACTIVE`/reject tách riêng (inbox); `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; `OWNER_REASSIGN` vẫn không có trigger HTTP (quan sát C); OBS-01/OBS-02 mới trên inbox/topbar báo PM (không chặn nghiệp vụ); `CrmWorkflowRoleUsersIntegrationTest` 3/3 + `CrmQaRetestRound3IntegrationTest` 6/6 | **QA retest vòng 4 2026-12-23 (`TR-S14-001` 1.4)** — API `perm.*`/`sql.listUsersByRole.*`/`wf.*`/`fallback.*` Pass; browser `R4.order.*`/`R4.inbox.*`/`R5.*` Pass (ghi chú OBS-01/OBS-02); ảnh `r4-01`–`r4-17`; lịch sử r3 giữ nguyên: 3 API Fail + 2 browser Fail, `r3-06`–`r3-14`, `r3-20` |
| [`BUG-828`](../07_items/BUG-828_crm_workflow_credit_merge_no_approval_path.md) (`Finding A`) | **High** | Sau fix IR-02, `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE` (CFO) và `CUSTOMER_MERGE` (CRM_ADMIN) gán đúng role holder nhưng role holder thiếu `workflow:task:action`, CRM không có endpoint approval-action cho 3 workflow này, `admin`/`admin2` không còn là assignee → không actor nào duyệt được task qua HTTP/UI (trên 1.2 admin/admin2 duyệt được qua workflow API) | Tạo đơn vượt hạn mức → `SO-00019` PENDING_APPROVAL / yêu cầu tăng hạn mức / merge account; CFO/CRM_ADMIN gọi `POST /workflow/tasks/{id}/actions`; admin2 gọi tương tự; mở drawer đơn tab Phê duyệt | Expected: role holder duyệt được 200; Actual (trước fix): CFO/CRM_ADMIN 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`, admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`, UI `approveButtons=0` | **Verified** — QA retest vòng 4 trên baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`: CFO duyệt `CREDIT_OVERRIDE` 200 → `CONFIRMED` (reject → `DRAFT`); CFO duyệt `CREDIT_LIMIT_CHANGE` 200 → `credit_limit=5000000`/`NET45`/pending `null` (reject giữ nguyên `0`); CRM_ADMIN duyệt `CUSTOMER_MERGE` 200 → source `INACTIVE` merged/target `ACTIVE` (reject tách riêng); `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; fallback `qa-s14-fb` owner 200 → contract `ACTIVE`; seeder xóa 11 `sec:ctx:*`, token cũ role holder inbox 200; UI order drawer desktop + mobile `SO-00033`/`SO-00038` duyệt/reject Pass, 0 console; inbox `/apps/workflow` duyệt được `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` (nghiệp vụ Pass; **OBS-01/OBS-02** mới trên inbox/topbar báo PM); `CrmQaRetestRound3IntegrationTest` 6/6 | **QA retest vòng 4 2026-12-23 (`TR-S14-001` 1.4)** — baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`, token `c7c511cb9cb9192e`: `postdeploy-check` 11/11; API `wf.credit-override.*`/`wf.credit-limit.*`/`wf.merge.*`/`fallback.*` Pass; browser `R4.order.*`/`R4.inbox.*` (nghiệp vụ Pass; OBS-01/OBS-02); ảnh `r4-01`–`r4-11`; lịch sử Fail r3 giữ nguyên: `r3-20`, `results-api.json` 3 Fail |
| [`BUG-829`](../07_items/BUG-829_crm_contract_rma_ui_approval_missing_task_id.md) (`Finding B`) | Medium | Drawer Hợp đồng/RMA không hiển thị nút Duyệt/Từ chối khi có task chờ duyệt: `ContractDetailDto`/`SalesReturnDetailDto` thiếu `approval_task_id` (Quotation có) → panel "Chưa có công việc phê duyệt đang chờ…"; role holder nghiệp vụ không có `workflow:task:action` nên không duyệt được từ UI | Role holder mở drawer Hợp đồng/RMA đang PENDING_APPROVAL, xem tab Phê duyệt | Expected: panel duyệt + nút Duyệt/Từ chối; Actual (trước fix): "Chưa có công việc phê duyệt đang chờ cho hợp đồng/phiếu trả hàng này.", `submitBtn=0` | **Verified** — QA retest vòng 4 trên baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`: API detail Hợp đồng/RMA trả `approval_task_id` = task id khi pending, `null` khi draft/sau duyệt (snake_case); CFO duyệt drawer Hợp đồng desktop (`CTR-00026`) + mobile (`CTR-00027`) → `ACTIVE`/`ĐANG HIỆU LỰC`; BRANCH_MANAGER duyệt drawer RMA desktop (`RMA-00012`) + mobile (`RMA-00013`) → `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO`; dialog `unavailable=0`/`submitBtn=1`, overflow 0, 1 `<h1>`, touch 109/0 và 78/0 bad, 0 raw key/emoji, 0 `console.error`; `CrmQaRetestRound3IntegrationTest` 6/6 | **QA retest vòng 4 2026-12-23 (`TR-S14-001` 1.4)** — API `bug829.contract.*`/`bug829.rma.*`, browser `R5.*` 24/24 Pass, ảnh `r4-12`–`r4-17`; lịch sử Fail r3 giữ nguyên: `r3-07`, `r3-10` |
| Quan sát C — *không tạo bug* | — | `OWNER_REASSIGN` không có trigger HTTP: `POST /crm/accounts/{id}/reassign` thực hiện reassign trực tiếp 200 `CRM_ACCOUNT_REASSIGNED`, không mở workflow; workflow `OWNER_REASSIGN` chỉ được mở qua test nội bộ | Gọi reassign endpoint | Expected (theo quan sát): ghi nhận đường kích hoạt; Actual: reassign trực tiếp 200 | Quan sát — ghi §8 | Baseline `73cf7c4f`; `wf.owner-reassign.http-trigger-absent`; `CrmWorkflowRoleUsersIntegrationTest` |

| [`BUG-830`](../07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) (`OBS-01`) | Medium (PM cấp) | Workflow inbox `/apps/workflow` cho role holder nghiệp vụ (`CFO`/`CRM_ADMIN`): màn gọi eager các endpoint admin-only → 6 HTTP 403 + 2 app error log = **8 `console.error`/lượt**, banner đỏ "Không tải được lượt chạy."; task vẫn hiển thị và duyệt thành công | `CFO` hoặc `CRM_ADMIN` đăng nhập → mở `/apps/workflow` → xem banner/console; mở task credit-limit/merge → Đồng ý | Expected: 0 `console.error`, không banner lỗi trên đường duyệt; Actual: 8 `console.error` 403 (`/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`, `/workflow/instances/{id}`) + banner lỗi; duyệt vẫn 200 và callback đúng | **Open** — PM đã cấp `BUG-830` + `TASK-819` (In Progress, dispatched `sdlc-developer`); chưa sửa, không chặn `BUG-827`/`BUG-828` (nghiệp vụ duyệt Pass) | Baseline `a275a6cd`; `results-browser-r4.json` 2 Fail `R4.inbox.credit-limit.console-zero`, `R4.inbox.merge.console-zero`; ảnh `r4-06`, `r4-09`; `workflow-screen.component.ts` gọi `loadInbox/loadFlows/loadRuns/loadDirectoryLookups` |
| [`BUG-831`](../07_items/BUG-831_topbar_role_badge_raw_code.md) (`OBS-02`) | Low (PM cấp) | TopBar hiển thị badge role dạng raw code `CRM_ADMIN` (không qua i18n) khi role có dấu `_` | `CRM_ADMIN` mở `/apps/workflow` | Expected: nhãn role dịch/không raw code; Actual: badge `CRM_ADMIN` → `scanText` rawKey `["CRM_ADMIN"]` | **Open** — PM đã cấp `BUG-831` + `TASK-819` (In Progress); hành vi sẵn có shared TopBar, không phải hồi quy `TASK-818` | Baseline `a275a6cd`; `results-browser-r4.json` `R4.inbox.merge.inbox-visible`; ảnh `r4-09` |

Không đóng Sprint khi còn Critical/High. Giữ lịch sử Fail/Blocked cũ khi retest. **Lượt retest vòng 4 (`1.4`): `BUG-827`, `BUG-828`, `BUG-829` Verified; 0 Critical/High mở; `BUG-815` Medium Open-Deferred; OBS-01 → PM đã cấp `BUG-830` (Medium, Open) + OBS-02 → `BUG-831` (Low, Open), giao `TASK-819` (In Progress); AC 34/34 Pass; 3 flow R-04…R-06 Pass; verdict `CONDITIONAL` do `BUG-830`/`BUG-831` mới cần Dev fix + QA retest 1.5.** PM Gate DoD, independent reviewer và Owner acceptance vẫn **Pending**.

## 6. Kiểm chứng bổ trợ

### 6.1. Backend tests — PostgreSQL 16 + Redis 7 thật (không H2/mock DB)

Môi trường: PostgreSQL 16 `openerp-postgres-primary` + Redis 7.2 `openerp-redis`; DB/Redis QA5 riêng của lượt retest vòng 4 (`openerp_test_s14_qa5_crm` + Redis `/9`; các property `crm.db.append/backfill/rls` trỏ `_qa5_*` cho test `db.*`, sau chạy chỉ còn `_qa5_crm`). Không đụng DB test của task khác: đối chiếu `PG_VERSION` tại `.tmp/qa-s14-r4/logs/pgversion-check.txt` — trong cửa sổ chạy 05:16–06:04 UTC chỉ `openerp_test_s14_qa5_crm` (05:58:43 UTC); các DB protected (`_s13_r4`, `_804`, `_807_*`, `_808`, `_809`, `_812_*`, `_814_*`, `_815_*`, `_816_*`, `_817_*`, `_818_*`, `_qa_*`, `_qa2_*`, `_qa3_*`, `_qa4_*`) có `PG_VERSION` ≤ 2026-12-23 05:04:37 UTC (trước khi suite bắt đầu 05:16 UTC). Log: `.tmp/qa-s14-r4/logs/01-plugins-install.log`, `02-crm-suite.log`, `00-summary.txt`, `pgversion-check.txt`, `backend-r4-driver.log`.

| Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 01 | `mvn -B -f plugins/pom.xml -DskipTests install` | — | BUILD SUCCESS | Cài reactor module từ baseline `a275a6cd` (12:16:08–12:24:07 +07) |
| 02 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa5_crm -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_qa5_append -Dcrm.db.backfill=openerp_test_s14_qa5_backfill -Dcrm.db.rls=openerp_test_s14_qa5_rls test` | `openerp_test_s14_qa5_crm` (+ `_qa5_append`/`_qa5_backfill`/`_qa5_rls` tự tạo-drop) + Redis `/9` | **89/89 Pass** — 24 class, 0 Fail/Error/Skipped (39:51) | Breakdown bên dưới; gồm `CrmQaRetestRound3IntegrationTest` **6/6**, `CrmWorkflowRoleUsersIntegrationTest` **3/3**, `CrmRolePermissionIntegrationTest` **5/5**, `CrmAuditApiIntegrationTest` **5/5**, `CrmContractArApiIntegrationTest` **2/2**, `CrmRmaApiIntegrationTest` **2/2**, `CrmSalesOrderApiIntegrationTest` **3/3**; `-Duser.timezone=UTC`, không flake; `BUILD SUCCESS` |
| 03–11 | Không chạy lại ở r4: inventory 5, doctpl 9, form 5, workflow 8, notification 5, boundary+registry 12, foundation 4, UnifiedSchemaRls 11, Core event 6 | Lịch sử r3 (`openerp_test_s14_qa4_*` + Redis `/3`, `/8`, `_807_*`) | **65/65 Pass** (r3) | PR #187 chỉ sửa CRM/DTO/UI; CRM suite r4 phủ hồi quy CRM; không chạy lại 9 bước này để tránh recreate DB protected |
| — | **Tổng r4 (CRM)** | — | **89/89 Pass — 0 Fail / 0 Error / 0 Skipped** | 2/2 bước `EXIT=0` (`logs/00-summary.txt`, 12:16:08–13:04:02 +07); lịch sử r3 tổng 148/148 |

- **CRM 24 class / 89 test** (`logs/02-crm-suite.log`): `CrmAccountApiIntegrationTest` 7, `CrmApiContractIntegrationTest` 6, `CrmAuditApiIntegrationTest` 5, `CrmContractArApiIntegrationTest` 2, `CrmCreditConcurrencyIntegrationTest` 1, `CrmDocumentApiIntegrationTest` 4, `CrmFormIntegrationTest` 2, `CrmLeadApiIntegrationTest` 8, `CrmOpportunityApiIntegrationTest` 2, `CrmOutboxIdempotencyIntegrationTest` 4, `CrmOwnDataScopeIntegrationTest` 2, `CrmQaRetestRound3IntegrationTest` **6**, `CrmQuotationApiIntegrationTest` 3, `CrmReportApiIntegrationTest` 1, `CrmRmaApiIntegrationTest` 2, `CrmRolePermissionIntegrationTest` 5, `CrmSalesOrderApiIntegrationTest` 3, `CrmSettingsApiIntegrationTest` 5, `CrmSodGuardIntegrationTest` 5, `CrmTicketApiIntegrationTest` 2, `CrmWorkflowRoleUsersIntegrationTest` 3, `db.CrmAppendOnlyIntegrationTest` 3, `db.CrmMigrationBackfillIntegrationTest` 2, `db.CrmRlsIntegrationTest` 6. So với r3 (23 class/83 test): +1 class/+6 test `CrmQaRetestRound3IntegrationTest`.
- Script điều phối: `.tmp/qa-s14-r4/backend-r4.sh`; log `.tmp/qa-s14-r4/logs/01-plugins-install.log`, `02-crm-suite.log`, `00-summary.txt`, `backend-r4-driver.log`; quét `BUILD FAILURE|Failures: [1-9]|Errors: [1-9]` trên log suite = không có; `02-crm-suite EXIT=0`, `BACKEND_R4_EXIT=0`.
- **Lưu ý `CrmWorkflowRoleUsersIntegrationTest` 3/3 Pass:** test này duyệt bằng `workflowPort.act(...)` + handler; đường HTTP/UI thật được kiểm riêng ở §6.2/§4.16 (`CrmQaRetestRound3IntegrationTest` 6/6 + `api-r4.mjs` + `browser-r4.mjs`).
- **Protected DB check:** script snapshot `00-protected-dbs-before/after.txt` ban đầu ghi rỗng do lỗi câu query heredoc (không dùng làm bằng chứng); QA thay bằng truy vấn `PG_VERSION` trực tiếp lúc 13:05 +07 (`pgversion-check.txt`) — không có DB protected nào có `PG_VERSION` trong cửa sổ 05:16–06:04 UTC; chỉ DB QA5 của lượt này bị tạo/ghi. Không dùng H2/mock DB.
- **Timezone:** CRM suite chạy `-Duser.timezone=UTC` để tránh flake `CrmAuditApiIntegrationTest` dùng `LocalDate.now()` local vs ngày UTC.

### 6.2. API checks (stack đã deploy, tenant `qa-s14-crm` + `qa-s14-fb`)

`node .tmp/qa-s14-r4/api-r4.mjs` → `.tmp/qa-s14-r4/results-api.json`: **106 check — 105 Pass / 1 Fail** (Fail duy nhất `perm.roles.no-crm-permission-widening` do assertion kỳ vọng cũ chưa cộng `workflow:task:action` cho 5 role nghiệp vụ; `api-perm-recheck.mjs` hiệu chỉnh → **1/1 Pass**, `crm:*` không đổi) → **effective 106/106 Pass**. Log `.tmp/qa-s14-r4/logs/api-r4.log`, `api-perm-recheck.log`. Ghi chú: lần chạy đầu `api-r4.mjs` 91/105 do fixture SKU-S14-001 tự chọn kho `bin_mode=SIMPLE` (`BUG-815` deferred → `CRM_ORDER_INSUFFICIENT_STOCK`), dòng RMA đã trả hết (`CRM_RMA_CAP_EXCEEDED`), và merge do chính `crmadmin` tạo bị `WORKFLOW_SELF_APPROVAL_FORBIDDEN`; đã chuyển sang SKU-S14-002, chọn dòng returnable động và maker `admin2`, chạy lại 105/106.

- Post-deploy `postdeploy-check.mjs` **11/11 Pass**: `sec:ctx:*` trước 11 → sau 0; token cũ CFO/CRM_ADMIN/admin2 inbox 200, salesrep 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; JWT CFO cũ không có `workflow:task:action`; login mới 11/11 200; SQL grant 7 role=1 (`SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT`/`CFO`/`CRM_ADMIN`/`TENANT_OWNER`/`TENANT_ADMIN`), 4 role=0 (`TELESALES`/`SALES_REP`/`CS_STAFF`/`AUDITOR`).
- Login 11 user: 11/11 200; permission/`crm:*`: admin 183/63, admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, ar 27/26, cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; `crm:audit:read=true` cho auditor/cfo/crmadmin/salesmgr/branchmgr/ar, `salesrep=false`; `workflow:task:action=true` cho admin/admin2 + 5 role nghiệp vụ, false cho telesales/salesrep/cs/auditor; `perm.workflow-inbox.cfo-200`/`salesrep-403`.
- `BUG-829` detail/API: contract draft `approval_task_id=null` snakeKey, pending = task id, `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`, CFO `POST /crm/contracts/{id}/approval-action` 200 `ACTIVE`, sau duyệt `null`; RMA draft `null`, pending = task id, `empSalesRep.manager_employee_id=NULL` vẫn gán branchmgr, branchmgr 200 `APPROVED_WAIT_INVENTORY`, sau duyệt `null`.
- Workflow role holders (`BUG-827`/`BUG-828`): `sql.listUsersByRole.*` 5/5 khớp SQL; 8/8 assignees đúng role holder; `DISCOUNT_APPROVAL` maker 403 `SOD_VIOLATION` → salesmgr 200 `APPROVED`; `CONTRACT_APPROVAL` cfo 200 `ACTIVE`; `RMA_APPROVAL` branchmgr 200 `APPROVED_WAIT_INVENTORY`; `PAYMENT_REVERSAL` cfo 200 `REVERSED`; `CREDIT_OVERRIDE` admin/admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`, cfo 200 → `CONFIRMED`/link `APPROVED`/`approval_task_id=null`, reject 200 → `DRAFT`/link `REJECTED`; `CREDIT_LIMIT_CHANGE` admin2 403, cfo 200 → `credit_limit=5000000`/`NET45`/pending `null`/link `APPROVED`, reject 200 → `0`/pending `null`/link `REJECTED`; `CUSTOMER_MERGE` admin2 403, crmadmin 200 → source `INACTIVE`/`merged_into=target`/`archived=true`/target `ACTIVE`/link `APPROVED`, reject 200 → source `ACTIVE`/`merged_into=null`/`archived=null`/link `REJECTED`; `wf.owner-reassign.http-trigger-absent` quan sát (200 `CRM_ACCOUNT_REASSIGNED`).
- Fallback tenant `qa-s14-fb` (8/8): login admin/owner 200 + `workflowTaskAction=true`; bootstrap workflow 200; account 200; contract submit `PENDING_APPROVAL`; assignees chỉ `fb TENANT_ADMIN` + `fb TENANT_OWNER`; `fb-owner` duyệt workflow API 200 → contract `ACTIVE`.
- Regression (6/6): `regression.settings.restored` 200; main CRM API leads/accounts/orders 200; `regression.audit-all-old` auditor approvals 200/155; `regression.bug826.branchmgr-hcm-lineage-404` 404 `CRM_ENTITY_NOT_FOUND`; `regression.bug826.auditor-hcm-lineage-200`; `regression.bug826.salesrep-audit-403`.
- UI fixtures additive được tạo trong `api-r4.mjs` (orderDesktop `SO-00033`, orderReject `SO-00035`, contract `CTR-00026`/`CTR-00027`, RMA `RMA-00012`/`RMA-00013`, credit-limit account/task, merge source/target/task); orderMobile ban đầu `SO-00034` được thay bằng `SO-00038` sau khi nhập bổ sung tồn kho (`fix-mobile-order.mjs`).
- Ghi chú: hành vi `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE` khi đã có role holder là thay đổi có chủ đích theo `TASK-817`/`TASK-818` (fallback chỉ khi không có role holder); `AR_ACCOUNTANT` không nằm trong `APPROVER_ROLES` workflow CRM nào (chỉ kiểm `listUsersByRole(AR_ACCOUNTANT)` + grant `workflow:task:action`).

### 6.3. Static cache, build-token, served==local

`node .tmp/qa-s14-r4/static-check-r4.mjs` → `.tmp/qa-s14-r4/static-check-results.json`: **58/58 Pass** trên baseline `a275a6cd` (image web `6c8bd25d66e4`); host dist đã rebuild (`node scripts/build-web-sme.mjs`, 833.8s) để `crm main.js`/i18n khớp image; token served `c7c511cb9cb9192e` giữ nguyên (tính theo styles module), crm `main.js`/i18n đổi md5 do fix UI. Log `.tmp/qa-s14-r4/logs/static-check.log`.

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Served == Docker image dist | md5 `index.html` `da61048471c7987d2db93934045b845e` (served == artifact); 11/11 module `main.js` khớp (crm `42f630b8044903f1d47766edf8675ad8`, hostMatch true); 11/11 module `styles.css` khớp (crm `9f1e7df1d11a3b664b0d6ecb69e0444c`); `/modules/crm/i18n/vi.json` `03eab2c5613fadb5876cf67b9191f591`, `en.json` `ee9d661f7f40310c7ce8190a260106b3` (served==artifact==host); root hashed `main-FJYWFE5V.js` `d8f7126d0990c1098cb2898e0db75b03`, `styles-7HG2JV2N.css` `b1e4387c84195afd69af048da560aa9a` |
| Build-token | Meta `openerp-build-token=c7c511cb9cb9192e` == `styles.css?v=c7c511cb9cb9192e` == sha256(11 module styles theo thứ tự key) `c7c511cb9cb9192e`; link CRM `styles.css?v=c7c511cb9cb9192e`; host local dist token `87d8c2df8df42cf7` (khác token image do Tailwind base — xem dòng dưới) |
| Header cache (đúng 1 header `Cache-Control`) | `/`, `/index.html`, deep link `/apps/crm/home`, `/settings/apps/crm/leads?status=NEW`, `/apps/crm/customers/…/overview`, `/settings/apps/crm`: `no-cache`; `/modules/crm/main.js`, `/modules/crm/styles.css?v=…` (kể cả token cũ `?v=0000000000000000`), `/modules/crm/i18n/{vi,en}.json`, `/i18n/vi.json`, `/favicon.ico`: `no-cache`; root hashed `main-FJYWFE5V.js`: `public, max-age=31536000, immutable` |
| 404 module | `/modules/not-found/main.js` → 404 (không SPA fallback), content-type `text/html`, 153 byte |
| SPA fallback deep link | `/apps/crm/leads?status=NEW`, `/settings/apps/crm/settings` → 200 md5 `index.html` `da61048471c7987d2db93934045b845e` |
| Old-cache | ETag cũ index → 200 md5 hiện hành `da61048471c7987d2db93934045b845e` `no-cache`; token cũ styles → 200 md5 hiện hành `9f1e7df1d11a3b664b0d6ecb69e0444c`; revalidate ETag hiện hành → 304 `no-cache` |
| Fresh / warm / persistent (browser) | `cache-check-r4.mjs` **5/5 Pass**: fresh meta `c7c511cb9cb9192e`, links `styles.css?v=c7c511cb9cb9192e`, DCL 77ms/load 109ms; warm reload DCL 91ms/load 92ms (asset 304 `no-cache`, root hashed `immutable`); old-token fetch 200 len 126867 `no-cache`; persistent reopen home DCL 109ms/load 111ms + contacts `ACC-S14-002` visible, overflow 0, h1=1, 0 `console.error` |
| Served vs host dist (giải trình) | Host dist (build cục bộ) token `87d8c2df8df42cf7`, crm `main.js` `42f630b8044903f1d47766edf8675ad8` == image, crm i18n host==image; crm `styles.css` host 132997 byte / image 126867 byte; `hostOnlySelectors=80`, **`imageOnlySelectors=0`**; nguyên nhân: Tailwind v4 auto-source quét từ git root (host) rộng hơn Docker build context. **Served == Docker image dist 100%**; không selector nào trong bundle serve bị thiếu so với host — ghi nhận deviation giải trình (như 1.0/1.1), không phải defect |
| Baseline hiệu năng | Không đặt ngưỡng blocking — Owner chưa chốt; fresh DCL 77ms/load 109ms, warm DCL 91ms/load 92ms, persistent DCL 109ms/load 111ms |

### 6.4. PDF tiếng Việt, signed URL & 410 expired (backend container rebuild)

> Số đo dưới đây từ lượt 1.2; lượt r4 không chạy lại (PR #187 chỉ sửa role permission/DTO/UI drawer + test, không đổi pipeline document-template; CRM full suite r4 vẫn phủ `CrmDocumentApiIntegrationTest` 4/4 và contract tests).

- Render `POST /api/v1/crm/documents/render` 4 loại: Báo giá (`QA_BAO_GIA-E18034B2`, watermark `DRAFT_PENDING_APPROVAL`), Đơn hàng (`QA_DON_HANG-F8EDAC8A`, `NONE`), Hợp đồng (`QA_HOP_DONG-29AEF3CA`, watermark), RMA (`QA_PHIEU_RMA-98A4ED95`, watermark) — 4/4 HTTP 200.
- `POST /api/v1/crm/documents/{id}/download-url` 4/4 200 → `GET /api/v1/doctpl/signed-documents/<token>?sig=&exp=` với Bearer 4/4 200 `%PDF` 21–22 KB, `Cache-Control: private, no-store`; 4/4 glyph dấu tiếng Việt **11/11 token** (kể cả `ă â đ ê ô ơ ư`), 0 U+FFFD, font nhúng `DejaVuSans` Type0 (PyMuPDF).
- Signed URL lỗi: không Bearer 401 `UNAUTHORIZED`; sửa `sig` 401 `DOCTPL_SIGNED_URL_INVALID`; sửa `exp` 401 `DOCTPL_SIGNED_URL_INVALID`; token lạ 401; invalid bearer 401; tài liệu ngẫu nhiên 404 `CRM_DOCUMENT_NOT_FOUND`; telesales download-url 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; render telesales/auditor 403.
- **410 expired (đã kiểm thật trên build mới):** `signed-expiry.mjs` — render 200, download-url 200 (`expires_at` = +300s), GET ngay 200 `%PDF`; chờ 320s, GET lại → **410 `DOCTPL_SIGNED_URL_EXPIRED`** (`results-signed-expiry.json`).

### 6.5. Stable Element ID, i18n, Zero-Emoji, chất lượng tĩnh

> Số đo dưới đây từ lượt 1.2; r4 không chạy lại `scan-ids` toàn bộ 22 màn (bundle CRM đổi UI drawer nên đã kiểm bổ sung raw key/emoji/overflow/`<h1>`/stable ID trên các màn R-04/R-05/R-06; static 58/58 + `npm run i18n:check` exit 0 + `npm run audit:shared-ids` PASS). r4 phát hiện **OBS-02**: badge role `CRM_ADMIN` trên TopBar là raw code (workflow inbox, ngoài CRM).

- `scan-ids.mjs` (22 màn/drawer CRM, 1.2): **9076 ID, 7646 ID prefix `crm-*`**; **0 ID trùng** (`dupScreens=[]`, `visibleDupScreens=[]`); 0 màn có hơn 1 `<h1>` (`h1Bad=[]`); `rawKeyScreens=[]`; 0 emoji; console.error 0.
- **r4 stable ID đã dùng:** order drawer `#crm-order-drawer-panel`, `#crm-order-drawer-approval-panel`, `#crm-order-drawer-approval-status`, `#crm-order-drawer-btn-approve`, `#crm-order-drawer-btn-reject`, `#crm-order-drawer-field-approval-comment`, `#crm-order-drawer-field-approval-comment-error`, `#crm-order-drawer-approval-idle`, `#crm-order-drawer-approval-unavailable`; contract `#crm-contract-drawer-panel`, `#crm-contract-drawer-btn-approve`, `#crm-contract-drawer-approval-dialog`, `#crm-contract-drawer-approval-unavailable`, `#crm-contract-drawer-btn-approval-submit`; RMA `#crm-rma-drawer-*` tương ứng; workflow inbox `#workflow-screen-header`, `#workflow-screen-btn-open-<taskId>`, `#workflow-screen-drw-1`, `#workflow-screen-btn-29`/`-30`; regression `#crm-lead-list-root`, `#crm-lead-list-footer`, `#crm-lead-header-btn-create`, `#crm-customer-detail-*`. `npm run i18n:check` exit 0 (vi 100%); `npm run audit:shared-ids` exit 0 (`Shared-ID audit PASS (component API level)`).
- 5 bucket ID Customer 360 duy nhất: `crm-customer-detail-ar-bucket-current`, `-days_1_30`, `-days_31_60`, `-days_61_90`, `-over_90`; nhãn dịch `enum.crm.aging_bucket.*` đủ 5.
- Quan sát (không tạo bug, như 1.0/1.1): nhiều ID chứa khóa cột snake_case (`crm-lead-list-col-lead_code`, `crm-quotation-list-col-quotation_no`…) và cell ID chứa UUID bản ghi (`crm-lead-list-cell-<uuid>-<col>`) — ổn định, duy nhất, ASCII, QA chọn `#id` được; không thuần kebab-case ở phần key; đề nghị PM/Architect cân nhắc chuẩn hóa khi refactor.
- i18n: host `/i18n/vi.json` 5028 key, `en.json` 5028 key (parity 0 lệch); `CRM_SCREEN_TITLE` + 12 `CRM_MENU_*` có đủ trong host vi/en; crm `vi.json` **6625** key, `en.json` **6625** key (parity 0 lệch, r4 static); 0 emoji; 0 file `.spec.ts` toàn repo; 0 native `fetch(` trong `plugins/crm/web/src`; `npm run i18n:check` exit 0.
- CSS: selector `border-accent\/40` có trong CSS serve; 0 selector `border-info`.
- Regression 10 module cũ: xem §4.13 (13 màn smoke; 0 overflow; 0 màn >1 `<h1>`; 1 console do admin thiếu hồ sơ nhân viên trong tenant QA; 0 legacy request).

## 7. Evidence index

**Lượt retest vòng 4 (`1.4`):** **30 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r4/` (chụp từ baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`, ngày 2026-12-23 12:30–12:53 +07, viewport full-page=false; **30/30 md5 duy nhất; cross-dir md5 overlap 0** so với 5101 ảnh PNG khác trong `docs/` — đối chiếu `.tmp/qa-s14-r4/evidence-md5.json`); tất cả đã nhúng trong §4.16 (Hình 101–130). 3 ảnh `r4-19`, `r4-21`, `r4-24` được chụp lại với ngữ cảnh mới (ACC-S14-002, `?status=NEW`, persistent profile ACC-S14-002) để loại md5 trùng với ảnh r2/r3 cũ.

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 101 | `evidence/qa-2026-12-23-r4/r4-01-cfo-order-pending-approval-desktop.png` | R-04 | 1440×1000 | `ad77c85b7648e557f3b00aba536a9f55` |
| 102 | `evidence/qa-2026-12-23-r4/r4-02-cfo-order-approved-final-desktop.png` | R-04 | 1440×1000 | `f9cf5c67f7b89e46b3f0458e97bcb5c9` |
| 103 | `evidence/qa-2026-12-23-r4/r4-03-mobile-cfo-order-pending-approval.png` | R-04 | 390×844 | `f23607fbccca6ff63d4b3ac8ffdc2c64` |
| 104 | `evidence/qa-2026-12-23-r4/r4-04-mobile-cfo-order-approved-final.png` | R-04 | 390×844 | `8e0ea6a61d0ba802452109abece6004c` |
| 105 | `evidence/qa-2026-12-23-r4/r4-05-cfo-order-rejected-draft-desktop.png` | R-04 | 1440×1000 | `882703f3121eb4c6a574cb3f63f5398a` |
| 106 | `evidence/qa-2026-12-23-r4/r4-06-cfo-workflow-inbox-credit-limit.png` | R-04 (OBS-01) | 1440×1000 | `6630ed6ce831f59430e17b9e1b7f51c5` |
| 107 | `evidence/qa-2026-12-23-r4/r4-07-cfo-workflow-task-drawer-credit-limit.png` | R-04 | 1440×1000 | `5fca68151be84ddd535f0f35d8172f18` |
| 108 | `evidence/qa-2026-12-23-r4/r4-08-cfo-workflow-inbox-after-credit-limit.png` | R-04 | 1440×1000 | `68be22ca8d440aaa0cafa3033e050ae7` |
| 109 | `evidence/qa-2026-12-23-r4/r4-09-crmadmin-workflow-inbox-merge.png` | R-04 (OBS-01/02) | 1440×1000 | `b6294e6e6c361875e051ef27039621ac` |
| 110 | `evidence/qa-2026-12-23-r4/r4-10-crmadmin-workflow-task-drawer-merge.png` | R-04 | 1440×1000 | `60f134748f88859c03711b234756e8b6` |
| 111 | `evidence/qa-2026-12-23-r4/r4-11-crmadmin-workflow-inbox-after-merge.png` | R-04 | 1440×1000 | `e4adece15a717270bdbcce5e0bb5bb42` |
| 112 | `evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-desktop.png` | R-05 | 1440×1000 | `a2236635b4a8eaa44178a4ab8412e11a` |
| 113 | `evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-mobile.png` | R-05 | 390×844 | `8d0256b694322933fe0171ffe85a8877` |
| 114 | `evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-desktop.png` | R-05 | 1440×1000 | `550c2ee05c6bc0290110868066ee8087` |
| 115 | `evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-mobile.png` | R-05 | 390×844 | `0da1898b0e6ed9a993a07fda801d69aa` |
| 116 | `evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-desktop.png` | R-05 | 1440×1000 | `3e61ec988ed0838b02fdd8e2c5e3f39f` |
| 117 | `evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-mobile.png` | R-05 | 390×844 | `80473feda299c0b50aef36975306b441` |
| 118 | `evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-desktop.png` | R-05 | 1440×1000 | `0a2369ebe4f77c818b6bf360ee5dfc6b` |
| 119 | `evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-mobile.png` | R-05 | 390×844 | `150013b1083e55088f021a97db53df87` |
| 120 | `evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-desktop.png` | R-05 | 1440×1000 | `89650e32d85fc93d430531b8314fd756` |
| 121 | `evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-mobile.png` | R-05 | 390×844 | `fdd315e434534441204deea18f77ba7d` |
| 122 | `evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-desktop.png` | R-05 | 1440×1000 | `1e31cd4bcae2b511722f630ce47321e1` |
| 123 | `evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-mobile.png` | R-05 | 390×844 | `de8ca9bd69aaed63bfff6758d890c6ec` |
| 124 | `evidence/qa-2026-12-23-r4/r4-18-admin-leads-regression.png` | R-06 | 1440×1000 | `15cbf82b42d96459fba5d0ca51f5c563` |
| 125 | `evidence/qa-2026-12-23-r4/r4-19-admin-customer360-regression.png` | R-06 | 1440×1000 | `13525a23f0c2a4ef728163172b963af1` |
| 126 | `evidence/qa-2026-12-23-r4/r4-20-auditor-leads-readonly.png` | R-06 | 1440×1000 | `8435e577683afd4b842d90626e354e2c` |
| 127 | `evidence/qa-2026-12-23-r4/r4-21-mobile-leads-regression.png` | R-06 | 390×844 | `081c64b60bebf3da38b8055c570d82cd` |
| 128 | `evidence/qa-2026-12-23-r4/r4-22-cache-fresh-home.png` | R-06 (cache) | 1440×1000 | `1c10d12db331683683b65c1e4341406a` |
| 129 | `evidence/qa-2026-12-23-r4/r4-23-cache-warm-activities.png` | R-06 (cache) | 1440×1000 | `a7370fa848d05d5d7eb5d6effb471bcf` |
| 130 | `evidence/qa-2026-12-23-r4/r4-24-cache-persistent-contacts.png` | R-06 (cache) | 1440×1000 | `d3211a5366cec301287744de0e0225fc` |

**Lịch sử 1.3 — 20 ảnh trong `qa-2026-12-23-r3/` (20/20 md5 duy nhất, cross-dir overlap 0 tại thời điểm 1.3; nhúng §4.15 Hình 81–100):**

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

- **Verdict 1.4 `CONDITIONAL` — phạm vi retest `TASK-818` đạt; 0 Critical/High mở.** `BUG-827`, `BUG-828` (High, Finding A), `BUG-829` (Medium, Finding B) đã `Verified`; `BUG-826` (High) giữ `Verified` không hồi quy; `BUG-810..814`, `BUG-816..825` giữ `Verified` (backend CRM full suite + regression R-06). PM đã cấp **`BUG-830`** (Medium, Open — OBS-01) + **`BUG-831`** (Low, Open — OBS-02) và giao **`TASK-819`** (`In Progress`, dispatched `sdlc-developer`); QA retest 1.5 sau fix.
- **Mở / quan sát mới:**
  - **[`BUG-830`](../07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) (Medium, Open — OBS-01):** `CFO`/`CRM_ADMIN` mở `/apps/workflow` thấy banner "Không tải được lượt chạy." + 8 `console.error`/lượt (6 HTTP 403 + 2 app error log) do màn gọi eager các endpoint admin-only (`/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`, `/workflow/instances/{id}`); task vẫn hiển thị và duyệt thành công. Lỗi UI workflow inbox khi role holder nghiệp vụ được cấp `workflow:task:action`; PM đã dispatch `TASK-819` (`sdlc-developer`).
  - **[`BUG-831`](../07_items/BUG-831_topbar_role_badge_raw_code.md) (Low, Open — OBS-02):** TopBar hiển thị badge role raw code `CRM_ADMIN` (không i18n) khi role có dấu `_`; hành vi sẵn có shared TopBar, không phải hồi quy `TASK-818`; PM đã dispatch `TASK-819`.
  - **`BUG-815` (Medium) — Open — Deferred** theo PM decision 2026-12-23 (Sprint 15 backlog + Architect, workaround `bin_mode=NONE`); r4 gặp lại dữ liệu tồn kho bị reservation ACTIVE cũ giữ chỗ nên phải nhập bổ sung 40 SKU-S14-002 vào `WH-QA-HN` (additive) để test mobile order; không phải defect mới.
- **Đã Verified (19):** `BUG-810`–`BUG-814`, `BUG-816`–`BUG-825`, `BUG-826`, **`BUG-827`, `BUG-828`, `BUG-829`** (retest vòng 4).
- **Not Run (chưa kiểm, không Pass):**
  1. **Toàn bộ F-01…F-10, 4.11 viewport matrix, 4.12 route/cache, 4.13 smoke 10 module, 4.14 module toggle, R-01…R-03** — không chạy lại toàn bộ ở r4 (giữ kết quả lịch sử 1.2/1.3; bundle CRM đổi UI drawer nên r4 chạy regression R-06 + backend CRM full suite 89/89 + static 58/58 + cache 5/5).
  2. **XLSX export** — `Not Run/Deviation` theo quyết định PM (CSV-only).
  3. **DOCX/HTML & VietQR visual của `AC-23`** — chưa kiểm (như 1.2).
  4. **Browser regression sâu 10 module cũ** — chỉ smoke R-06 + backend contract tests lịch sử r3.
  5. **Cross-tenant UI/RLS trên browser với tenant thứ 2** — không chạy trên browser; RLS kiểm bằng backend suite (`CrmRlsIntegrationTest` 6/6).
  6. **Thiết bị Ionic thật** — chỉ emulation Chromium `390×844`.
  7. **Email thật qua SMTP** — chỉ mail mock (`OPENERP_MAIL_MOCK=true`).
  8. **Các tab admin của workflow inbox (`Luồng`/`Thiết kế`/`Lượt chạy`/`Báo cáo`) cho role holder nghiệp vụ** — 403/không truy cập do thiếu quyền admin (OBS-01); không test sâu ngoài luồng duyệt task.
  9. **Các suite backend ngoài CRM ở r4** (inventory/doctpl/form/workflow/notification/boundary/foundation/UnifiedSchemaRls/Core event) — không chạy lại; giữ kết quả r3 65 test Pass (CRM r4 89/89; r3 tổng 148/148 lịch sử).
- **Deviation/ghi nhận môi trường:**
  - **Baseline local vs `origin/develop`:** local HEAD `802beffea20fa68ab727b0856a2de2377c7dc5b5` (nhánh `docs/sprint-14-tr-1-3-final`) khác hash `origin/develop` `a275a6cd9d6347110b75ca707d5c457349e4d4d0` nhưng tree hash **`205bbad6208a4feffafbb95b3d55e48054bfa3fd` giống hệt**; working tree sạch (chỉ thêm thư mục evidence r4 untracked); không commit/push trong phiên QA.
  - **Deploy:** rebuild/redeploy backend + web từ baseline, giữ PostgreSQL/Redis/volume (`openerp-pgdata`, `openerp-storage`; uptime 39h); image backend `552c856d2e111935da3f733ea503ac5490c485271db63797c72ab56edef237d7`, web `6c8bd25d66e4a3bc56c63f94dff54dff252a4b4a5ed521ccf85fe3080c345d47`; container start 2026-12-23 05:23:47Z / 05:24:09Z; không `down -v`, không xóa tenant `qa-s14-crm`/`qa-s14-fb`.
  - **Host dist rebuild:** chạy `node scripts/build-web-sme.mjs` (833.8s) để host `crm main.js`/i18n khớp image; token host vẫn `87d8c2df8df42cf7` khác served `c7c511cb9cb9192e` do Tailwind quét từ git root (`hostOnlySelectors=80`, `imageOnlySelectors=0`); served==image 100%; crm `main.js`/i18n host==image.
  - **Test DB/Redis:** CRM suite dùng DB riêng `openerp_test_s14_qa5_crm` (+ property `_qa5_append`/`_qa5_backfill`/`_qa5_rls` tự tạo-drop; sau chạy chỉ còn `_qa5_crm`) + Redis `/9` (không dùng chung DB/Redis với stack); `-Duser.timezone=UTC`; không H2/mock. Đối chiếu `PG_VERSION` (`logs/pgversion-check.txt`): chỉ `_qa5_crm` trong cửa sổ chạy; snapshot `00-protected-dbs-before/after.txt` bị rỗng do lỗi query heredoc nên không dùng làm bằng chứng.
  - **Fixture recovery:** tồn khả dụng SKU-S14-002 tại `WH-QA-HN` cạn do nhiều `stock_reservations` ACTIVE còn sót trên đơn DELIVERED cũ (dữ liệu QA/BUG-815 deferred) → `SO-00034` mobile duyệt lỗi `CRM_ORDER_INSUFFICIENT_STOCK`; đã nhập bổ sung additive 40 SKU-S14-002 (2 phiếu `PURCHASE_IN`), tạo lại đơn `SO-00038` và retest mobile 8/8 Pass (ghi nhận lần Fail đầu trong `.tmp/qa-s14-r4/results-browser-r4.json`, retest trong `results-mobile-order-fix.json`). Lần chạy API đầu 91/105 do fixture SKU-S14-001/bin SIMPLE + RMA cap + self-approval merge; đã điều chỉnh fixture và chạy lại 105/106 + hiệu chỉnh assertion permission 1/1.
  - **Recapture 3 ảnh:** `r4-19`, `r4-21`, `r4-24` ban đầu trùng md5 ảnh r2/r3 do cùng UI/ngữ cảnh; đã chụp lại với ngữ cảnh mới (ACC-S14-002, `?status=NEW`, persistent profile ACC-S14-002) → 30/30 md5 duy nhất, cross-dir overlap 0.
  - **Permission assertion:** `api-r4` kỳ vọng cũ `total == crm` không còn đúng vì 5 role nghiệp vụ được cấp thêm `workflow:task:action` (+1 total, `crm:*` không đổi); `api-perm-recheck.mjs` xác nhận đúng ma trận — không phải nới quyền CRM.
  - **Workflow inbox:** màn `/apps/workflow` gọi eager các endpoint admin-only; với role holder chỉ có `workflow:task:action` sinh 403/console errors/banner (OBS-01); đây là hành vi màn workflow (không phải CRM), được ghi nhận riêng thay vì che trong kết quả duyệt.
  - Hành vi `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE` khi có role holder và `crmadmin` tự tạo merge bị `WORKFLOW_SELF_APPROVAL_FORBIDDEN` là thay đổi/SoD có chủ đích (`TASK-817`/`TASK-818`), không phải hồi quy.
- **Quan sát không tạo bug:** (a) ID chứa khóa cột snake_case / UUID cell (§6.5, từ 1.2); (b) `/settings/apps/employee` với admin trả `/api/v1/employee/me` 404 (từ 1.2); (c) Customer 360 account timeline gồm activity `EMAIL` của báo giá (từ 1.2); (d) `OWNER_REASSIGN` không có trigger HTTP — reassign endpoint thực hiện trực tiếp 200, workflow chỉ mở qua test nội bộ; (e) OBS-01 workflow inbox 403/console errors/banner cho role holder nghiệp vụ; (f) OBS-02 badge role `CRM_ADMIN` raw code TopBar; (g) scope ALL gọi audit cho entity không tồn tại/khác tenant trả 200 rỗng thay vì 404 (hành vi sẵn có từ 1.2, không rò dữ liệu).
- **Điều kiện vào QA/Deviation:** `DEV-S14-ROUTE-01` giữ nguyên; `REV-S14-002` Gate DES PASS có điều kiện `C-01..C-06` giữ nguyên; `REV-S14-004` `IR-01` Verified, `IR-02` Verified qua `BUG-827`/`BUG-828`/`BUG-829` (r4), `IR-03..06` Low không chặn; independent reviewer **Pending**; PM Gate DoD **Pending**; Owner acceptance **Pending**.

## 9. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **CONDITIONAL — phạm vi retest `TASK-818` đạt, chưa Pass tuyệt đối** — `BUG-827`/`BUG-828`/`BUG-829` Verified; 0 Critical/High mở; AC 34/34 Pass; 3 flow R-04…R-06 Pass; `BUG-830` Medium Open (OBS-01) + `BUG-831` Low Open (OBS-02), `TASK-819` In Progress; `BUG-815` Open-Deferred | `sdlc-qa` / 2026-12-23 | `TR-S14-001` 1.4, `origin/develop` `a275a6cd` (local `802beffe`, tree trùng), image `552c856d2e11`/`6c8bd25d66e4`, token `c7c511cb9cb9192e` |
| PM Gate DoD | Pending | `sdlc-pm` / — | PM đã cấp `BUG-830`/`BUG-831` + dispatch `TASK-819`; chờ Dev fix + QA retest `TR-S14-001` 1.5 và xét Gate DoD |
| Independent reviewer | Pending | — / — | `REV-S14-004` 1.0; `IR-01`/`IR-02` Verified qua `TR-S14-001` 1.4, independent reviewer chưa ký lại |
| Customer acceptance | Pending | Khách hàng / — | Chưa có xác nhận |

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-qa` | HEAD `9bf01cbb` + working tree Phase 1/2A/2B/2C; image `e8e13ef71031`/`0bc8494d6dda`; token `712be611c889c00a` | Lần chạy đầu: backend 128 test (PostgreSQL/Redis thật, DB/Redis QA riêng), API 104 check (102 Pass), static/served==local 51 check, browser Dual-Mode 6 viewport/10 flow/60 ảnh mới (`qa-2026-12-22`), ID scan 22 màn, regression smoke 13 màn; phát hiện 11 bug `BUG-810..820` (4 High, 6 Medium, 1 Low); AC 24 Pass/10 Fail; verdict **Fail** | **Fail** (4 High, 6 Medium, 1 Low mở) |
| 1.1 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815`; image rebuild `c353167ad755`/`5a25aaa82588`; token `3a3e73eae15a5e18` | QA Retest theo `TASK-813` §4C: rebuild/redeploy giữ volume; backend 135 test trên DB/Redis QA riêng mới (`_qa2_crm`+`/3`, `_qa2_inv`+`/10`, `_qa2_be`+`/6`, `UnifiedSchemaRlsTest`; 4 contract harness `_807_*` deviation; 1 class audit chạy lại UTC 3/3); static/served==local 58/58; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + **410 expired Pass**; API 129/130; browser flows 78/78 (0 console.error), viewports 154/157, routes 38/38, ID scan 22 màn/7825 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; **75 ảnh mới 100%** (`qa-2026-12-23`, 75/75 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **11 bug Verified** (`BUG-810..814`, `BUG-816..821`), `BUG-815` Open-Deferred theo PM decision; **4 bug mới** `BUG-822` Medium, `BUG-823` **High**, `BUG-824` Medium, `BUG-825` Medium; AC 32 Pass / 2 Fail (`AC-18`, `AC-23`); 10 flow 9 Pass / 1 Fail (F-09); verdict **Fail** | **Fail** (1 High mới + 2 AC Fail; 0 Critical/High cũ) |
| 1.2 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815` + `TASK-816`; image rebuild `d5e1542ae1a9`/`8b7d34223576`; token `c7c511cb9cb9192e` | QA Retest vòng 2 theo `TASK-813` §4E: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); backend 143 test trên DB/Redis QA riêng mới (`_qa3_crm`+`/3`, `_qa3_inv`+`/10`, `_qa3_be`+`/4`, `_qa3_core`+`/5`, `UnifiedSchemaRlsTest`, 4 contract harness `_807_*` deviation, `-Duser.timezone=UTC`); static/served==local 58/58 token `c7c511cb9cb9192e`; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + 410 expired; API 136/136; browser flows 84/84 (0 console.error), viewports 169/169, routes 38/38, ID scan 22 màn/9076 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; probe-824 15/15, probe-825 10/10; **83 ảnh mới 100%** (`qa-2026-12-23-r2`, 83/83 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-822..825` Verified**, 11 bug cũ Verified không hồi quy, `BUG-815` Open-Deferred theo PM decision; AC 34/34 Pass; 10 flow 10 Pass; verdict **Pass** | **Pass** (0 Critical/High mở; PM Gate DoD/Owner acceptance Pending) |
| 1.3 | 2026-12-23 | `sdlc-qa` | `origin/develop` `73cf7c4f` (merge PR #185 — `TASK-817`, `BUG-826`, `BUG-827`); image rebuild `2cd240a16994`/`89e4e732e2b6`; token `c7c511cb9cb9192e` | QA Retest vòng 3 theo `TASK-817` §4B: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); backend **148 test** trên DB/Redis QA4 riêng mới (`_qa4_crm`+`/3`, `_qa4_inv`+`/8`, `_qa4_be`+`/3`, `_qa4_core`+`/8`, `UnifiedSchemaRlsTest`, 4 contract harness `_807_*` deviation, `-Duser.timezone=UTC`); static/served==local 58/58 token `c7c511cb9cb9192e`; API 140/143 (3 Fail Finding A) + bổ sung `TENANT_OWNER` 9/9; browser 38/40 (2 Fail Finding B), 0 console.error, desktop `1440×1000` + mobile `390×844`; **20 ảnh mới 100%** (`qa-2026-12-23-r3`, 20/20 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-826` Verified**; **`BUG-827` Open** (đạt một phần: gán role holder 8/8 + fallback + 4/8 workflow duyệt được); phát hiện **Finding A** (High — hồi quy duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`) + **Finding B** (UI duyệt Hợp đồng/RMA không khả dụng, đề xuất Medium); PM đã cấp `BUG-828`/`BUG-829` + `TASK-818` (Dev fix `02ee7f33` chờ QA retest 1.4+); AC 33 Pass / 1 Fail (`AC-21`); 3 flow r3: 2 Pass / 1 Fail (R-02); verdict **Fail** | **Fail** (1 High mới `BUG-828` + `BUG-827` Medium Open; `BUG-826` Verified) |
| 1.4 | 2026-12-23 | `sdlc-qa` | `origin/develop` `a275a6cd` (merge PR #187 — `TASK-818`, `BUG-827`/`BUG-828`/`BUG-829`; local `802beffe`, tree trùng `205bbad6`); image rebuild `552c856d2e11`/`6c8bd25d66e4`; token `c7c511cb9cb9192e` | QA Retest vòng 4 theo work order PM: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy, uptime 39h); `postdeploy-check` 11/11 (`sec:ctx` 11→0, token cũ role holder inbox 200, salesrep 403, SQL grant 7/1-4/0); backend CRM full suite **89/89 Pass** trên `openerp_test_s14_qa5_crm` + Redis `/9` (24 class gồm `CrmQaRetestRound3IntegrationTest` 6/6, `CrmWorkflowRoleUsersIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5, `CrmAuditApiIntegrationTest` 5/5, `CrmContractArApiIntegrationTest` 2/2, `CrmRmaApiIntegrationTest` 2/2); API **106/106 effective Pass** (105/106 + `api-perm-recheck` 1/1); static/served==local 58/58 token `c7c511cb9cb9192e` (host dist rebuild khớp image `crm main.js` `42f630b8…`, i18n `03eab2…`/`ee9d66…`); cache browser 5/5; browser `browser-r4` 44/48 + `fix-mobile-order` 8/8 + `recapture-r4` 3/3; **30 ảnh mới 100%** (`qa-2026-12-23-r4`, 30/30 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-827`/`BUG-828`/`BUG-829` Verified**, `BUG-826` + `BUG-810..814`/`BUG-816..825` không hồi quy, `BUG-815` Open-Deferred; phát hiện **OBS-01** → PM cấp **`BUG-830`** (workflow inbox 8×403 console.error/banner, Medium, Open) + **OBS-02** → **`BUG-831`** (badge role `CRM_ADMIN` raw code TopBar, Low, Open) + **`TASK-819`** (`In Progress`, dispatched Dev); AC 34/34 Pass; 3 flow R-04…R-06 Pass; verdict **CONDITIONAL** | **CONDITIONAL** (phạm vi retest Pass; 0 Critical/High mở; `BUG-830`/`BUG-831` Open + `TASK-819` In Progress) |



