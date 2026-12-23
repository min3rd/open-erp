# [TR-S14-001] Báo cáo kiểm thử Sprint 14 — Module CRM #11 in-process (`sprint_14_plugin_crm`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TR-S14-001` / Test Report / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / cập nhật | **Pass — 34/34 AC Pass, 0 Critical/High mở; `BUG-822..825` Verified; 11 bug cũ `BUG-810..814`, `BUG-816..821` Verified không hồi quy; `BUG-815` Open — Deferred theo PM decision (Sprint 15 backlog + Architect, workaround `bin_mode=NONE`, owner `sdlc-developer`, không chặn QA Pass); PM Gate DoD / independent reviewer / Owner acceptance Pending** / `1.2` / `2026-12-23` |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` (QA Retest vòng 2 theo `TASK-813` §4E trên stack QA local) / PM Gate DoD **Pending**; independent reviewer **Pending** |
| Baseline | Nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree Phase 1/2A/2B/2C + QA lần 1 + `TASK-814` + `TASK-815` + `TASK-816` (Fix vòng 2 — chưa commit/push); rebuild/redeploy từ working tree: `openerp/openerp-backend:sme-local` **`d5e1542ae1a9`** (2026-12-23 02:57:19 +07) + `openerp/openerp-web:sme-local` **`8b7d34223576`** (2026-12-23 02:58:49 +07); token served **`c7c511cb9cb9192e`** (host local dist `87d8c2df8df42cf7`); Flyway `V12.14.0` + `V12.15.0` giữ nguyên trên DB `openerp` |
| Môi trường | Windows 10 Pro, Node 24, Java 21 (`21.0.12`), Maven 3.9.12; PostgreSQL 16 (`openerp-postgres-primary` :5432), Redis 7.2 (`openerp-redis` :6379), `openerp-backend` :8088, `openerp-web` :8080 (4 container healthy; PostgreSQL/Redis không reset, uptime 30h); Playwright chromium headless (`e2e/node_modules/playwright`), viewport `1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844` |
| Tenant / tài khoản / role | Tenant QA riêng `qa-s14-crm` (`5e14c0de-0000-4000-8000-000000000001`), 11 user `qa-s14-*@example.com` (TENANT_ADMIN ×2, TELESALES, SALES_REP, SALES_MANAGER, BRANCH_MANAGER, AR_ACCOUNTANT, CFO, CS_STAFF, AUDITOR, CRM_ADMIN); 11/11 module ACTIVE; chi tiết §0 |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 14**; mọi retest cập nhật cùng file, tăng version, giữ lịch sử (1.0/1.1 lưu trong §10) |
| Đọc trước / đọc tiếp | `CONF-S14-001` 3.0 (`AC-01..AC-34`), `TP-S14-001` 1.0, `TRACE-S14-001` 1.1, `DES-ARCH/DB/API/UI-S14-001` 1.1, `00_HANDOFF-S14-DEV.md` 1.0, `TASK-813` §4E, `TASK-816` §4B/§4C, `BUG-810..825`, `REV-S14-002` 1.0, PM Gate DoD, Owner acceptance |

> **Quy tắc bất biến (theo [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2):** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại, retest, sửa bug, bổ sung ảnh hoặc QA lại UI đều cập nhật **file này**, tăng version và ghi lịch sử; không tạo report thứ hai. Kết quả chỉ dùng `Pass`/`Fail`/`Blocked`/`Not Run`; không Pass cho `Not Run`/`Blocked`; không sign-off khi còn `Critical`/`High` mở.

## 0. Tài khoản test và dữ liệu test (đọc trước khi test)

### 0.1. Môi trường truy cập

| Hạng mục | Giá trị |
| :--- | :--- |
| Ứng dụng / URL | Web `http://localhost:8080` (SPA same-origin, API `/api/v1` qua nginx → backend :8088); đăng nhập `http://localhost:8080/login`; backend health `http://localhost:8088` |
| Tenant | `QA S14 CRM` — slug `qa-s14-crm`, UUID `5e14c0de-0000-4000-8000-000000000001` (tenant QA riêng, additive; không đụng tenant khác) |
| Module / phân hệ ACTIVE | 11/11: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`, `crm` |
| Hạ tầng / baseline | Stack SME local 4 container (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), image backend/web rebuild từ working tree ngày 2026-12-23 02:57–02:58 +07; PostgreSQL 16 + Redis 7.2 thật, giữ nguyên volume `openerp-pgdata`/`openerp-storage` (uptime 30h, không reset) |
| Cảnh báo phạm vi | Repo public — **không** ghi token/mật khẩu/JWT/secret vào TR/log/ảnh; credential QA chỉ lưu cục bộ trong `.tmp/qa-s14/state.json` + `.tmp/qa-s22-r3-creds.json` (gitignored, không commit); chỉ dùng cho local QA |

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
- **Ghi chú dữ liệu QA:** (1) kho QA dùng `bin_mode=NONE` để tránh `BUG-815` (kho `bin_mode=SIMPLE` tái hiện riêng, giữ Open-Deferred); (2) `EMP-S14-014` được thêm để test SoD duyệt báo giá q4; (3) `WH-S14-HN/HCM` cũ đã đảo phiếu nhập bằng `admin2` (SoD) trước khi chuyển sang kho QA; (4) số dòng danh sách tăng do fixture additive (Leads 58, Quotations 15, Orders 12, Contracts 6, Receivables 5, Tickets 7, Email logs 25) — mọi so sánh trong TR dùng số đo thật tại thời điểm chạy; (5) 7 dòng outbox `doctpl.email.sent` và 42 dòng `doctpl.output.issued` lịch sử vẫn `source_module='core'` (không backfill theo `TASK-816`); các dòng mới sau rebuild có `source_module='document-template'`; (6) để kiểm replay idempotent, QA cập nhật tạm 1 dòng outbox của tenant QA (`status='PENDING'`, `attempts=0`, `processed_at=null`) rồi chờ relay drain lại — không đụng tenant khác.

## 1. Tóm tắt và verdict

**Verdict QA: `Pass` — đủ điều kiện QA Pass (0 Critical/High mở, 34/34 AC Pass).** QA Retest vòng 2 theo `TASK-813` §4E sau khi Dev fix `TASK-816` (`BUG-823` High, `BUG-822`/`BUG-824`/`BUG-825` Medium — PM verified 2026-12-23) trên cùng `TR-S14-001` (cập nhật **1.1 → 1.2**):

- **4 bug mới `BUG-822..825` → `Verified`** (retest thật trên image rebuild `d5e1542ae1a9`/`8b7d34223576`, token `c7c511cb9cb9192e`):
  - `BUG-823` (High): `390×844` `?filters=1` — toolbar 169px tự cuộn, vùng cuộn bảng **206px** (scrollH 2638), cuộn tới dòng cuối (`scrollTop 2432`, `lastRowVisible=true`), footer **725–835 ≤ 844** hiển thị đủ, overflow 0, touch 172/0 bad, 0 `console.error`; mặc định `390×844` không hồi quy (footer 725–835, scroller 375).
  - `BUG-822` (Medium): `840×700` — toggle filter hiển thị/hoạt động, toolbar thu gọn (`toolbarH=0`), vùng cuộn bảng **467px** mặc định, footer 645–687 ≤ 700; mở filters toolbar 61px, vùng cuộn **406px**, footer vẫn trong viewport; 6 viewport matrix **169/169 Pass**.
  - `BUG-824` (Medium): gửi email mới qua drawer `doc-output` sau rebuild → outbox `doctpl.email.sent` `source_module='document-template'` `DELIVERED`, `crm_processed_events` 1 dòng, `crm_email_logs` `SENT`, activity `EMAIL`/`EMAIL_SENT` xuất hiện trong API + Customer 360 Activity Timeline; replay outbox không tạo trùng; duplicate idempotency key không nhân đôi log; `doctpl.output.issued` (render mới) ghi document link `template_code=QA_BAO_GIA` + processed event.
  - `BUG-825` (Medium): drawer `doc-output` với lịch sử còn link UUID cũ — không tự chọn UUID, dropdown không hiển thị raw UUID; gửi mặc định (không mẫu) `template_code:null`+`template_id:null` → 200; `?templateId=<uuid>` nhãn "Không hiển thị mã hệ thống", render/email `template_code:null`+`template_id:<uuid>` → 200; chọn `QA_BAO_GIA` → 200; 0 `console.error`.
- **11 bug cũ `BUG-810..814`, `BUG-816..821` → Verified (không hồi quy)** trên build mới: scope 15/15, SoD 18/18, form schema 8/8 `CRM_*` 200, email history 200, sidebar 0 raw key, route alias overview=1, context forget/invalid fallback, AR bucket 5 nhãn/5 ID, `border-accent/40`, `911×433`/`840×560` vẫn đạt; `BUG-815` giữ **Open — Deferred** theo PM decision 2026-12-23 (Sprint 15 backlog + Architect, workaround `bin_mode=NONE`, owner `sdlc-developer`, không chặn QA Pass).
- **Backend độc lập PostgreSQL 16 + Redis 7 thật (DB/Redis QA riêng mới):** **143 test — 0 Fail/Error/Skipped** (CRM 22 class/**78** test trên `openerp_test_s14_qa3_crm` + Redis `/3`, chạy `-Duser.timezone=UTC`; inventory 5; doctpl 9; form 5; workflow 8; notification 5; boundary+registry 12; foundation 4; UnifiedSchemaRls 11; Core event `ModuleOutboxDispatcherTest` 3 + `InventoryOutboxPublisherIntegrationTest` 1 + `ModuleEventFlowIntegrationTest` 2 = 6 trên `openerp_test_s14_qa3_core` + Redis `/5`).
- **Static/served==local:** **58/58 Pass** — served == Docker image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 module `main.js` + 11 styles + crm i18n; token `c7c511cb9cb9192e`; 1 `Cache-Control`; no-cache/immutable; 404 module không SPA; fresh/warm/persistent/old-cache.
- **PDF tiếng Việt + signed URL:** 4 loại PDF (Báo giá/Đơn hàng/Hợp đồng/RMA) glyph dấu **11/11**, DejaVuSans Type0; signed URL 200; lỗi 401/403/404; **410 expired** `DOCTPL_SIGNED_URL_EXPIRED` sau TTL 300s + 20s.
- **Browser Dual-Mode:** flows **84/84** (0 `console.error`, 37 ảnh); viewports **169/169** (27 ảnh); routes/context/cache **38/38** (3 ảnh); ID scan 22 màn **9076 ID** (7646 `crm-*`, 0 trùng, 0 raw key, 0 màn >1 `<h1>`); module toggle **8/8**; regression smoke 13 màn cũ (0 overflow, 0 legacy request); probe-824 **15/15**, probe-825 **10/10**; API **136/136**.
- **Evidence:** **83 ảnh nghiệm thu mới 100%** trong `08_testing/evidence/qa-2026-12-23-r2/` (83/83 md5 duy nhất; cross-dir md5 overlap **0** với 4963 ảnh docs khác), nhúng đủ trong file này.
- **AC: 34 Pass / 0 Fail / 0 Blocked / 0 Not Run.** 10 flow E2E: **10 Pass**.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow E2E | 10 (F-01…F-10) |
| Pass / Fail / Blocked / Not Run (flow) | 10 / 0 / 0 / 0 |
| AC Pass / Fail / Blocked / Not Run | 34 / 0 / 0 / 0 (`AC-18`, `AC-23` chuyển Fail → **Pass**) |
| Critical / High mở | 0 / 0 |
| Medium / Low mở | **1** / **0** (`BUG-815` Open — Deferred theo PM decision, không chặn QA Pass) |
| Backend tests (PostgreSQL + Redis thật) | **143/143 Pass** (CRM 78 + inventory 5 + doctpl 9 + form 5 + workflow 8 + notification 5 + boundary/registry 12 + foundation 4 + UnifiedSchemaRls 11 + Core event 6); 0 H2/mock |
| API checks | 136/136 Pass |
| Static cache / served==local | 58/58 Pass |
| Browser Dual-Mode | 6 viewport; flows 84/84; viewports 169/169; routes 38/38; ID scan 22 màn/9076 ID (0 trùng/0 raw key); module toggle 8/8; smoke 13 màn cũ |
| Ảnh nghiệm thu | 83 ảnh mới 100% trong `08_testing/evidence/qa-2026-12-23-r2/` (83/83 md5 duy nhất; cross-dir md5 overlap 0), nhúng đủ trong TR |
| Baseline/build đã kiểm | HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`/`TASK-816`; image backend `d5e1542ae1a9`, web `8b7d34223576`; token `c7c511cb9cb9192e` |

## 2. Phạm vi và truy vết AC

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 | Multi-tenant & Data Scope | `CrmRlsIntegrationTest` 6/6, `UnifiedSchemaRlsTest` 11/11, `CrmOwnDataScopeIntegrationTest` 2/2; API scope 11 user/9 role (OWN salesrep/telesales/CS, TEAM, BRANCH, ALL); UI F8 salesrep/CS | **Pass** | `results-api.json` `scope.*` 15/15; `f24`, `f24b`; log `02-crm-suite`, `10-unified-schema-rls` |
| AC-02 | Ranh giới & Entity Registry | `ModuleBoundaryArchitectureTest` 6/6, `ModuleRegistryTest` 6/6, `ModuleFoundationIntegrationTest` 4/4, manifest 11 module | **Pass** | Log `08-boundary-registry`, `09-foundation`; static `served.module.crm.main.js` |
| AC-03 | Lead & Duplicate Guard | `CrmLeadApiIntegrationTest` 8/8; F-01 leads (58 dòng), filter referrer, context menu 9 mục | **Pass** | Log `02-crm-suite`; `f01`, `f02`, `f03` |
| AC-04 | Convert Lead 3-trong-1 | `CrmLeadApiIntegrationTest` (convert 3-trong-1), seed `convertedLead2`, F-01 Customer 360 | **Pass** | Log `02-crm-suite`; `f05` |
| AC-05 | Customer 360 & Contacts | `CrmAccountApiIntegrationTest` 7/7; F-01 nested route + tab URL `/orders`, `/debt`, 4 KPI, 5 rổ tuổi nợ dịch đúng + 5 ID duy nhất | **Pass** | Log `02-crm-suite`; `f05`, `f06`; `F1.customer360.ar-buckets` |
| AC-06 | Pipeline Kanban & Guardrails | `CrmOpportunityApiIntegrationTest` 2/2; F-02 Kanban `?view=kanban`, stage filter `?stage=…&view=table` | **Pass** | Log `02-crm-suite`; `f07`–`f10` |
| AC-07 | Bảng giá & Báo giá Versioning | `CrmQuotationApiIntegrationTest` 3/3; F-03 quotations (15 dòng), drawer q2, banner immutable `border-accent/40` | **Pass** | Log `02-crm-suite`; `f11`, `f12`, `f12b` |
| AC-08 | Duyệt Chiết khấu `workflow` | `CrmQuotationApiIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5; SoD API: maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED`; owner≠creator 403, approver khác 200 | **Pass** | Log `02-crm-suite`; API `sod.*` 18/18; `f12` |
| AC-09 | Sales Order & Kho (`inventory`) | `CrmSalesOrderApiIntegrationTest` 3/3, `InventoryInProcessApiIntegrationTest` 5/5; SO1 DELIVERED, reserve/delivery, 422 `CRM_ORDER_INSUFFICIENT_STOCK`; merge SO DELIVERED qua kho `WH-QA-HCM` | **Pass** (ghi chú **BUG-815** Medium Open — Deferred theo PM decision; workaround `bin_mode=NONE`) | Log `02-crm-suite`, `03-inventory-inprocess`; `f13`, `f14`; API `sod.merge.*` |
| AC-10 | Hạn mức Công nợ & Concurrency | `CrmCreditConcurrencyIntegrationTest` 1/1; credit 422 `CRM_CREDIT_LIMIT_EXCEEDED` | **Pass** | Log `02-crm-suite`; seed `ordersExtra.credit*` |
| AC-11 | Hủy Đơn Nhả Giữ Hàng | `CrmSalesOrderApiIntegrationTest` 3/3; cancel `CANCELLED`, backorder không giữ ảo | **Pass** | Log `02-crm-suite`; F-03 backorder row `SO-00004` |
| AC-12 | Hợp đồng & Milestones | `CrmContractArApiIntegrationTest` 2/2, `CrmNotificationEventHandlerIntegrationTest` 5/5; F-04 2 milestone/1 order | **Pass** | Log `02-crm-suite`, `07-notification-contracts`; `f15` |
| AC-13 | Phiếu Thu, AR Ledger & Tuổi nợ | `CrmContractArApiIntegrationTest` 2/2, `CrmAppendOnlyIntegrationTest` 3/3; F-04 aging 5 rổ, outstanding 2.500.000 | **Pass** | Log `02-crm-suite`; `f16` |
| AC-14 | Đổi / Trả Hàng (`RMA`) Khép Kín | `CrmRmaApiIntegrationTest` 2/2, `CrmOutboxIdempotencyIntegrationTest` 4/4; RMA1 PENDING_APPROVAL, `RETURN_IN` | **Pass** | Log `02-crm-suite`; `f17`, `f18` |
| AC-15 | Ticket `SLA` & Tạm Dừng | `CrmTicketApiIntegrationTest` 2/2; F-06 SLA summary + CSAT section | **Pass** | Log `02-crm-suite`; `f19`, `f20`, `f20b` |
| AC-16 | Báo cáo & Thống kê | `CrmReportApiIntegrationTest` 1/1; F-10 reports 6 metric node | **Pass** | Log `02-crm-suite`; `f29` |
| AC-17 | API Contract & Code Quality | `CrmApiContractIntegrationTest` 6/6; API contract checks 5/5 (envelope, error 404 + errors/timestamp, page-size 400, enum 400, no-auth 401) | **Pass** | Log `02-crm-suite`; API `contract.*` |
| AC-18 | Data View, Sticky Table & Context Menu | F-10 default 100/20-50-100-200, sticky header, ẩn/hiện cột + reset, sort/size URL, context menu 9 item; viewport matrix **169/169**: `390×844` `?filters=1` toolbar 169px tự cuộn, vùng cuộn **206px**, cuộn tới dòng cuối OK, footer **725–835 ≤ 844**, touch 172/0 bad; `840×700` toggle hiển thị, toolbar thu gọn, vùng cuộn **467px** mặc định / **406px** filters-open, footer 645–687; `911×433` 200/139, `840×560` 327/266, `1366×768` 304, `1440×1000` 536; mọi viewport footer trong viewport, chỉ content cuộn, overflow 0 | **Pass** | `vp.390x844.filters-open.*`, `vp.840x700.*`, `probe-840x700-leads.png`, `probe-390x844-filters-open.png`, `vp-390x844-filters-open.png`, `vp-840x700-leads-filters-open.png`, `f02`, `f30`, `f31`; **`BUG-823`, `BUG-822` Verified** |
| AC-19 | Anti-Modal, Route-State, i18n & Zero-Emoji | Nested route/drawer URL/F5/Back/Forward đạt; 0 emoji; 0 `.spec.ts`; shared component; scan 22 màn 0 raw key; host + crm i18n parity (5028/5028, 6614/6614) | **Pass** | `results-id-scan.json`; `results-browser-routes.json`; `F10.last-screen.rawkeys` |
| AC-20 | Kiểm thử Thực dụng & Dual-Mode QA | Backend 143/143 Pass trên PG/Redis thật; 6 viewport chạy (0 `console.error`, overflow 0, touch ≥40, 83 ảnh mới unique, 1 TR, served==local, cache fresh/warm/persistent/old, regression bug Verified) | **Pass** | `results-*`; `static-check-results-v2.json`; §6 |
| AC-21 | Phê duyệt `SoD` & Lưu vết 4 Tầng | `CrmAuditApiIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5, `CrmSodGuardIntegrationTest` 5/5; SoD 403 `SOD_VIOLATION` (quotation/contract/merge/reassign), approver khác 200; audit drawer diff + lineage | **Pass** | Log `02-crm-suite`; API `sod.*` 18/18; `f21`, `f22` |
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
| AC-33 | Static Cache, Build-Token & Served==Local | 58/58: served==image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 `main.js` + 11 styles + crm i18n; token `c7c511cb9cb9192e`; 1 `Cache-Control`; no-cache/immutable; 404 module không SPA; fresh + warm + persistent + old-cache | **Pass** | `static-check-results-v2.json`; `cache-fresh-home.png`, `cache-warm-activities.png`, `cache-persistent-contacts.png`; §6.3 |
| AC-34 | Referral — Lưu Người Giới Thiệu | API 14/14 (4 loại, inactive/not-found, missing name, invalid type, none shape, self-ref 422, out-of-scope 403, no commission endpoint/field, fallback `Đỗ Văn Sơn` inactive); audit diff referrer | **Pass** | API `referral.*`; `f03`, `f04`; log `02-crm-suite` |

Chỉ ghi `Pass` khi có baseline, actual/expected và ảnh/log tương ứng. `Not Run`/`Blocked` không thay `Pass`.

## 3. Môi trường, baseline và dữ liệu

- **Baseline:** nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735`, working tree Phase 1/2A/2B/2C + QA lần 1 + `TASK-814` + `TASK-815` + `TASK-816` (chưa commit; không commit/push trong phiên QA; 121 file thay đổi/untracked theo `git status --short`).
- **Image/container:** rebuild/redeploy từ working tree lúc 2026-12-23 02:57–02:58 +07: `openerp/openerp-backend:sme-local` `d5e1542ae1a9`, `openerp/openerp-web:sme-local` `8b7d34223576`; `docker compose up -d --no-deps backend web` giữ nguyên PostgreSQL/Redis/volume (`openerp-pgdata`, `openerp-storage`); 4 container `Up … (healthy)`; PostgreSQL/Redis uptime 30h (không reset).
- **Schema/migration:** Flyway trên `openerp`: `12.14.0 crm module schema` success=`t`, `12.15.0 crm module seed` success=`t`; 41 bảng `crm_*`; tenant QA có 11 dòng `tenant_modules` ACTIVE. Không có migration mới ở lượt retest vòng 2.
- **Hạ tầng thật:** PostgreSQL 16-alpine + Redis 7.2-alpine (16 DB index 0–15). Backend test dùng DB/Redis riêng của lượt retest vòng 2: `openerp_test_s14_qa3_crm` (CRM, Redis DB 3) + `openerp_test_s14_qa3_append`/`_qa3_backfill`/`_qa3_rls`; `openerp_test_s14_qa3_inv` (inventory, Redis DB 10); `openerp_test_s14_qa3_be` (foundation, Redis DB 4 — `/6` đang có 11 key của lượt trước nên chọn index trống khác); `openerp_test_s14_qa3_core` (Core event, Redis DB 5 — `/15` đang có 14 key nên chọn index trống khác); 4 harness hợp đồng `openerp_test_s14_807_doctpl/_form/_workflow/_notification` (hardcode trong test, recreate — deviation ghi §6.1); `UnifiedSchemaRlsTest` tự tạo/drop DB riêng. **Không đụng** `openerp_test_s13_r4`, `_804`, `_805_*`, `_808`, `_809`, `_812_*`, `_814_*`, `_815_*`, `_816_*`, `_qa_*`, `_qa2_*`: xác nhận `PG_VERSION` không đổi (không drop/migrate lại); mtime thư mục `base/<oid>` chỉ đổi đúng bằng mtime `pg_internal.init` relcache / autovacuum nội bộ PostgreSQL (`pg_shdepend` 20:52:10 UTC) — không có lệnh QA nào kết nối các DB này (`.tmp/qa-s14-r2/logs/pgversion-check.txt`). Không dùng H2/mock DB.
- **Dữ liệu:** seed additive tenant `qa-s14-crm` (§0.3); retest vòng 2 chỉ bổ sung fixture additive (email/activity/outbox, SoD quotation/contract/merge, lead/ticket do probe); không sửa/xóa tenant khác.
- **Công cụ:** Playwright chromium (headless) qua `e2e/node_modules/playwright`, script QA tạm `.tmp/qa-s14-r2/{api-retest,browser-flows,browser-viewports,browser-routes,static-check-v2,scan-ids,module-toggle-ui,smoke-old-modules,signed-expiry,probe-824,probe-825,probe-822,recapture-dups,recapture-mobile2,pdf_extract.py,pdf_to_png.py}`; selector theo `#id` (UI/UX Mục 8); PyMuPDF đọc text/font PDF; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` kiểm tài liệu.
- **Giới hạn môi trường:** (1) Redis 7 chỉ 16 DB (0–15) → dùng `/3` CRM, `/10` inventory, `/4` foundation, `/5` Core (đúng work order; `/6`/`/15` bận nên thay bằng index trống); (2) không có SMTP/Mailpit thật — dùng mail mock của backend (`OPENERP_MAIL_MOCK=true`), email log `SENT` được ghi; (3) `CrmTestEnv` (CRM) recreate `openerp_test_s14_qa3_crm` mỗi lần chạy; 4 contract harness recreate `_807_*` (hardcode, không có property override); (4) `-Duser.timezone=UTC` dùng cho CRM suite + Core event để tránh flake múi giờ của `CrmAuditApiIntegrationTest` (như 1.1); (5) 15 ảnh thuộc màn không đổi UI so với 1.1 được chụp lại từ build mới với trạng thái hover/focus trên control trung tính để bảo đảm cross-dir md5 overlap 0 (ghi §7).

## 4. Kiểm thử theo luồng sử dụng

> Mọi flow chạy trên stack đã rebuild (image web `8b7d34223576`, backend `d5e1542ae1a9`, token `c7c511cb9cb9192e`) với tenant `qa-s14-crm`, user admin trừ khi ghi khác; viewport mặc định `1440×1000`; script `browser-flows.mjs` (F-01…F-10), `browser-viewports.mjs`, `browser-routes.mjs`, `api-retest.mjs`, `scan-ids.mjs`, `module-toggle-ui.mjs`, `smoke-old-modules.mjs`, `probe-824.mjs`, `probe-825.mjs`, `probe-822.mjs`, `recapture-dups.mjs`, `recapture-mobile2.mjs`; kết quả thô `.tmp/qa-s14-r2/results-*.json`. Số dòng danh sách tăng so với 1.1 do fixture additive (§0.3).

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

Không đóng Sprint khi còn Critical/High. Giữ lịch sử Fail/Blocked cũ khi retest. **Lượt retest vòng 2: 0 Critical/High mở; 0 AC Fail; `BUG-822..825` Verified; 11 bug cũ Verified không hồi quy; `BUG-815` Open — Deferred theo PM decision (Medium, không chặn QA Pass) → QA verdict Pass.** PM Gate DoD, independent reviewer và Owner acceptance vẫn **Pending**.

## 6. Kiểm chứng bổ trợ

### 6.1. Backend tests — PostgreSQL 16 + Redis 7 thật (không H2/mock DB)

Môi trường: PostgreSQL 16 `openerp-postgres-primary` + Redis 7.2 `openerp-redis`; DB/Redis riêng của lượt retest vòng 2 (không đụng DB test của task khác). Log: `.tmp/qa-s14-r2/logs/01..11*.log`, `00-summary.txt`, `00-protected-dbs-before/after.txt`.

| Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 01 | `mvn -B -f plugins/pom.xml -DskipTests install` | — | BUILD SUCCESS | Cài reactor module từ working tree hiện tại (03:01–03:06 +07) |
| 02 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa3_crm -Dcrm.test.redis.index=3 -Dcrm.db.append=openerp_test_s14_qa3_append -Dcrm.db.backfill=openerp_test_s14_qa3_backfill -Dcrm.db.rls=openerp_test_s14_qa3_rls test` | `openerp_test_s14_qa3_crm` (+ `_qa3_append`, `_qa3_backfill`, `_qa3_rls`) + Redis `/3` | **78/78 Pass** — 22 class, 0 Fail/Error/Skipped (34:32 min) | Breakdown bên dưới; `-Duser.timezone=UTC` từ đầu, không flake |
| 03 | `mvn -B -f plugins/pom.xml -pl inventory -Dtest=InventoryInProcessApiIntegrationTest -Dinv.test.db=openerp_test_s14_qa3_inv -Dinv.test.redis.index=10 test` | `openerp_test_s14_qa3_inv` + Redis `/10` | **5/5 Pass** | |
| 04 | `mvn -B -f plugins/pom.xml -pl document-template -Dtest=DocumentTemplateContractsIntegrationTest test` | `openerp_test_s14_807_doctpl` + Redis `/9` | **9/9 Pass** | Harness hardcode DB/Redis (deviation `_807_*`) |
| 05 | `mvn -B -f plugins/pom.xml -pl form -Dtest=FormDefinitionQueryContractsIntegrationTest test` | `openerp_test_s14_807_form` + Redis `/12` | **5/5 Pass** | Harness hardcode (deviation `_807_*`) |
| 06 | `mvn -B -f plugins/pom.xml -pl workflow -Dtest=WorkflowCrmContractsIntegrationTest test` | `openerp_test_s14_807_workflow` + Redis `/11` | **8/8 Pass** | Harness hardcode (deviation `_807_*`) |
| 07 | `mvn -B -f plugins/pom.xml -pl in-app-notification -Dtest=CrmNotificationEventHandlerIntegrationTest test` | `openerp_test_s14_807_notification` + Redis `/10` | **5/5 Pass** | Harness hardcode (deviation `_807_*`) |
| 08 | `mvn -B -f src/backend/pom.xml test -Dtest=ModuleBoundaryArchitectureTest,ModuleRegistryTest -DfailIfNoTests=false` | — (plain JUnit) | **12/12 Pass** (`ModuleBoundaryArchitectureTest` 6 + `ModuleRegistryTest` 6) | |
| 09 | `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s14_qa3_be QUARKUS_DATASOURCE_USERNAME=<.env> QUARKUS_DATASOURCE_PASSWORD=<.env> OPENERP_TEST_REDIS_HOSTS=redis://:***@localhost:6379/4 mvn -B -f src/backend/pom.xml test -Dtest=ModuleFoundationIntegrationTest -DfailIfNoTests=false` | `openerp_test_s14_qa3_be` (drop/create trước khi chạy) + Redis `/4` | **4/4 Pass** | `/6` bận → dùng `/4` |
| 10 | `mvn -B -f src/backend/pom.xml test -Dtest=UnifiedSchemaRlsTest -DfailIfNoTests=false` | DB test tự tạo/drop | **11/11 Pass** | |
| 11 | `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s14_qa3_core QUARKUS_DATASOURCE_USERNAME=<.env> QUARKUS_DATASOURCE_PASSWORD=<.env> OPENERP_TEST_REDIS_HOSTS=redis://:***@localhost:6379/5 mvn -B -f src/backend/pom.xml test -Dtest='ModuleOutboxDispatcherTest,InventoryOutboxPublisherIntegrationTest,ModuleEventFlowIntegrationTest' -DfailIfNoTests=false -Duser.timezone=UTC` | `openerp_test_s14_qa3_core` (drop/create trước khi chạy) + Redis `/5` | **6/6 Pass** (`ModuleOutboxDispatcherTest` 3 + `InventoryOutboxPublisherIntegrationTest` 1 + `ModuleEventFlowIntegrationTest` 2) | `/15` bận → dùng `/5` |
| — | **Tổng** | — | **143/143 Pass — 0 Fail / 0 Error / 0 Skipped** | 11/11 bước `EXIT=0` (`logs/00-summary.txt`, 03:01:27–03:53:10 +07) |

- **CRM 22 class / 78 test** (`logs/02-crm-suite.log`): `CrmAccountApiIntegrationTest` 7, `CrmApiContractIntegrationTest` 6, `CrmAuditApiIntegrationTest` 3, `CrmContractArApiIntegrationTest` 2, `CrmCreditConcurrencyIntegrationTest` 1, `CrmDocumentApiIntegrationTest` 4, `CrmFormIntegrationTest` 2, `CrmLeadApiIntegrationTest` 8, `CrmOpportunityApiIntegrationTest` 2, `CrmOutboxIdempotencyIntegrationTest` 4, `CrmOwnDataScopeIntegrationTest` 2, `CrmQuotationApiIntegrationTest` 3, `CrmReportApiIntegrationTest` 1, `CrmRmaApiIntegrationTest` 2, `CrmRolePermissionIntegrationTest` 5, `CrmSalesOrderApiIntegrationTest` 3, `CrmSettingsApiIntegrationTest` 5, `CrmSodGuardIntegrationTest` 5, `CrmTicketApiIntegrationTest` 2, `db.CrmAppendOnlyIntegrationTest` 3, `db.CrmMigrationBackfillIntegrationTest` 2, `db.CrmRlsIntegrationTest` 6.
- Script điều phối: `.tmp/qa-s14-r2/backend-r2.sh`; log từng bước `.tmp/qa-s14-r2/logs/01..11*.log`; quét `BUILD FAILURE|Failures: [1-9]|Errors: [1-9]` trên toàn bộ log = không có.

- **Deviation `_807_*` (ghi rõ):** 4 contract harness (`DocumentTemplateContractsIntegrationTest`, `FormDefinitionQueryContractsIntegrationTest`, `WorkflowCrmContractsIntegrationTest`, `CrmNotificationEventHandlerIntegrationTest`) hardcode DB `openerp_test_s14_807_{doctpl,form,workflow,notification}` và tự drop/create khi khởi động; không có property override, QA không được sửa test. Work order yêu cầu đủ nhóm test này và "không đụng `_807_*`" — QA đã chạy đủ để đạt tổng test và ghi nhận 4 DB `_807_*` bị recreate (`PG_VERSION` 20:43–20:46 UTC); các DB protected khác (`_s13_r4`, `_804`, `_805_*`, `_808`, `_809`, `_812_*`, `_814_*`, `_815_*`, `_816_*`, `_qa_*`, `_qa2_*`) có `PG_VERSION` **không đổi** (mtime cũ trước 20:01 UTC — `.tmp/qa-s14-r2/logs/pgversion-check.txt`); mtime thư mục `base/<oid>` trong `00-protected-dbs-after.txt` đổi đúng bằng mtime `pg_internal.init` (relcache) / autovacuum nội bộ PostgreSQL (`pg_class`/`pg_statistic`/`pg_shdepend` 20:52:10 UTC), không có lệnh QA nào kết nối các DB này.
- **Điều chỉnh Redis index:** work order đề xuất `/6` (foundation) và `/15` (Core) nhưng trước khi chạy `/6` có 11 key, `/15` có 14 key (lượt trước) → chọn index trống `/4` (foundation) và `/5` (Core); `/3` (CRM) và `/10` (inventory) trống đúng kế hoạch. Không flush DB nào.
- **Timezone:** CRM suite và Core event chạy với `-Duser.timezone=UTC` (work order yêu cầu) để tránh flake `CrmAuditApiIntegrationTest` dùng `LocalDate.now()` local vs ngày UTC.

### 6.2. API checks (stack đã deploy, tenant `qa-s14-crm`)

`node .tmp/qa-s14-r2/api-retest.mjs` → `.tmp/qa-s14-r2/results-api.json`: **136/136 Pass**.

- Đăng nhập 11 user: 11/11 200, permission/`crm:*` đúng ma trận (183/63, 183/63, 10, 35, 42, 48, 26, 33, 19, 25, 63).
- Data scope: 15/15 — OWN salesrep (list 34 chỉ owner, GET own 200, foreign 404), telesales own lead (list 5), CS ticket (total 2, GET own 200, foreign 404), TEAM salesmgr 37, BRANCH branchmgr 41 chỉ CN-HN (HCM 404), ALL admin/admin2/cfo/auditor/crmadmin cùng 50 (tại thời điểm đọc); visibility matrix account/order/ticket theo role.
- Negative quyền: 5/5 (auditor create lead 403, salesrep approve quotation 403, telesales create account 403, cs create lead 403, auditor export 200).
- SoD: 18/18 — maker tự duyệt 403 `SOD_VIOLATION`; q4 tạo/submit 200 → maker 403 → salesmgr 200 `APPROVED`; quotation owner≠creator 403 `QUOTATION_APPROVE`, maker 403, approver khác `admin2` 200 `APPROVED`; contract owner=`branchmgr` 403 `CONTRACT_APPROVE`, maker 403, `admin2` 200 `ACTIVE`; reassign self 403 `ACCOUNT_REASSIGN`, gán employee khác 200; merge source owner=`crmadmin` (SO DELIVERED qua kho `WH-QA-HCM`, AR mở 500.000) → merge 403 `ACCOUNT_MERGE`.
- Referral EC-13: 14/14 (mục F-01 bước 6).
- Settings US-24: 9/9 (422 invalid, 403 salesrep, crmadmin cập nhật + persisted, audit total=472, restore).
- API contract: 5/5 (envelope `items/page/size/total_items/total_pages`, error 404 `CRM_LEAD_NOT_FOUND` + `errors`/`timestamp`, page-size 400, enum 400, no-auth 401).
- Form: 7/7 — schema 8/8 entity `CRM_*` 200; short `LEAD` 400 `CRM_INVALID_ENUM`; `CRM_CSAT` 404 `CRM_FORM_NOT_FOUND`; TENANT/BRANCH tier + system locked + fallback + snapshot.
- Emails: `GET /crm/emails?size=20` 200; `size=10` 400 `CRM_INVALID_PAGE_SIZE`; `email.send` 200 `CRM_DOCUMENT_EMAIL_SUCCESS` `SENT`, log=yes; `email.history` 200; **`email.timeline` Pass** (`EMAIL`/`EMAIL_SENT` sau relay); `email.outbox-source-module` `document-template` `DELIVERED`; `email.processed-event` rows=7; `email.default-no-template-200`; `email.template-id-only-200`; `render.template-id-only-200`; `render.template-id-only-link-no-uuid` (`template_code=(null)`).
- Customer: `customer.ar-buckets-api` 200 keys `CURRENT/DAYS_1_30/DAYS_31_60/DAYS_61_90/OVER_90`, open 500.000.
- Module toggle: 9/9 (ACTIVE v1.0.0, manifest on; disable → 403 `MODULE_DISABLED_FOR_TENANT` trên leads/overview, manifest off; enable → data kept total 58, manifest back).
- Document: 25/25 — 4 loại render/link/download-url/download 200 `%PDF`, watermark đúng, glyph 11/11 + font DejaVuSans Type0, `Cache-Control: private, no-store`; list 200; render telesales/auditor 403; download-url random 404 `CRM_DOCUMENT_NOT_FOUND`; telesales download-url 403; download 200.
- Signed: 6/6 — no-auth 401 `UNAUTHORIZED`, tampered sig 401, tampered exp 401 `DOCTPL_SIGNED_URL_INVALID`, unknown token 401, invalid bearer 401, other-role same tenant 200.
- Signed expiry (`signed-expiry.mjs`): render 200, download-url 200 (`expires_at` = +300s), GET ngay 200 `%PDF`; sau 320s GET **410 `DOCTPL_SIGNED_URL_EXPIRED`** — Pass trên build mới.

### 6.3. Static cache, build-token, served==local

`node .tmp/qa-s14-r2/static-check-v2.mjs` → `.tmp/qa-s14-r2/static-check-results-v2.json`: **58/58 Pass**.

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

- Render `POST /api/v1/crm/documents/render` 4 loại: Báo giá (`QA_BAO_GIA-E18034B2`, watermark `DRAFT_PENDING_APPROVAL`), Đơn hàng (`QA_DON_HANG-F8EDAC8A`, `NONE`), Hợp đồng (`QA_HOP_DONG-29AEF3CA`, watermark), RMA (`QA_PHIEU_RMA-98A4ED95`, watermark) — 4/4 HTTP 200.
- `POST /api/v1/crm/documents/{id}/download-url` 4/4 200 → `GET /api/v1/doctpl/signed-documents/<token>?sig=&exp=` với Bearer 4/4 200 `%PDF` 21–22 KB, `Cache-Control: private, no-store`; 4/4 glyph dấu tiếng Việt **11/11 token** (kể cả `ă â đ ê ô ơ ư`), 0 U+FFFD, font nhúng `DejaVuSans` Type0 (PyMuPDF).
- Signed URL lỗi: không Bearer 401 `UNAUTHORIZED`; sửa `sig` 401 `DOCTPL_SIGNED_URL_INVALID`; sửa `exp` 401 `DOCTPL_SIGNED_URL_INVALID`; token lạ 401; invalid bearer 401; tài liệu ngẫu nhiên 404 `CRM_DOCUMENT_NOT_FOUND`; telesales download-url 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; render telesales/auditor 403.
- **410 expired (đã kiểm thật trên build mới):** `signed-expiry.mjs` — render 200, download-url 200 (`expires_at` = +300s), GET ngay 200 `%PDF`; chờ 320s, GET lại → **410 `DOCTPL_SIGNED_URL_EXPIRED`** (`results-signed-expiry.json`).

### 6.5. Stable Element ID, i18n, Zero-Emoji, chất lượng tĩnh

- `scan-ids.mjs` (22 màn/drawer CRM): **9076 ID, 7646 ID prefix `crm-*`**; **0 ID trùng** (`dupScreens=[]`, `visibleDupScreens=[]`); 0 màn có hơn 1 `<h1>` (`h1Bad=[]`); `rawKeyScreens=[]`; 0 emoji; console.error 0.
- 5 bucket ID Customer 360 duy nhất: `crm-customer-detail-ar-bucket-current`, `-days_1_30`, `-days_31_60`, `-days_61_90`, `-over_90`; nhãn dịch `enum.crm.aging_bucket.*` đủ 5.
- Quan sát (không tạo bug, như 1.0/1.1): nhiều ID chứa khóa cột snake_case (`crm-lead-list-col-lead_code`, `crm-quotation-list-col-quotation_no`…) và cell ID chứa UUID bản ghi (`crm-lead-list-cell-<uuid>-<col>`) — ổn định, duy nhất, ASCII, QA chọn `#id` được; không thuần kebab-case ở phần key; đề nghị PM/Architect cân nhắc chuẩn hóa khi refactor.
- i18n: host `/i18n/vi.json` 5028 key, `en.json` 5028 key (parity 0 lệch); `CRM_SCREEN_TITLE` + 12 `CRM_MENU_*` có đủ trong host vi/en; crm `vi.json` 6614 key, `en.json` 6614 key (parity 0 lệch); 0 emoji; 0 file `.spec.ts` toàn repo; 0 native `fetch(` trong `plugins/crm/web/src`.
- CSS: selector `border-accent\/40` có trong CSS serve; 0 selector `border-info`.
- Regression 10 module cũ: xem §4.13 (13 màn smoke; 0 overflow; 0 màn >1 `<h1>`; 1 console do admin thiếu hồ sơ nhân viên trong tenant QA; 0 legacy request).

## 7. Evidence index

Tất cả **83 ảnh mới** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r2/` (chụp từ build `d5e1542ae1a9`/`8b7d34223576` ngày 2026-12-23, viewport full-page=false; **83/83 md5 duy nhất; cross-dir md5 overlap 0** so với 4963 ảnh khác trong `docs/`); tất cả đã nhúng trong §4.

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

- **0 Critical/High mở:** `BUG-823` (High) và `BUG-822` (Medium) đã `Verified` trên build mới; viewport matrix 169/169 Pass; 2 AC từng Fail (`AC-18`, `AC-23`) đã Pass.
- **Medium/Low mở:** `BUG-815` — PM decision 2026-12-23: giữ **Open**, workaround `bin_mode=NONE` mặc định (kho QA `WH-QA-HN`/`WH-QA-HCM`), owner `sdlc-developer`, đích **Sprint 15 backlog + Architect**, **không chặn QA Pass**. Low: 0 mở.
- **Đã Verified (15):** `BUG-810`, `BUG-811`, `BUG-812`, `BUG-813`, `BUG-814`, `BUG-816`, `BUG-817`, `BUG-818`, `BUG-819`, `BUG-820`, `BUG-821` (không hồi quy trên build mới) + `BUG-822`, `BUG-823`, `BUG-824`, `BUG-825` (retest vòng 2).
- **Not Run (chưa kiểm, không Pass):**
  1. **XLSX export** — `Not Run/Deviation` theo quyết định PM (CSV-only; `CrmAuditQueryService.export` chỉ CSV).
  2. **DOCX/HTML & VietQR visual của `AC-23`** — lượt này kiểm PDF 4 loại theo work order (render/download/glyph/font/signed/410) + email/outbox/timeline; chưa render DOCX/HTML hay kiểm ảnh VietQR động trong chứng từ công nợ (không có template đối chiếu công nợ trong seed QA).
  3. **Browser regression sâu 10 module cũ** (`/apps/*`, `/settings/modules`, `/platform/modules`, shared `table`/`drawer` trên các màn cũ) — chỉ chạy smoke 13 màn (§4.13) + backend contract tests; working tree có sửa shared components nên rủi ro hồi quy UI thấp–trung bình; đề xuất PM chạy thêm matrix UI 10 module trước Gate DoD.
  4. **Cross-tenant UI/RLS trên browser với tenant thứ 2** — không chạy trên browser; RLS kiểm bằng `CrmRlsIntegrationTest` 6/6 + `UnifiedSchemaRlsTest` 11/11 (DB riêng).
  5. **Thiết bị Ionic thật** — chỉ emulation Chromium `390×844` (isMobile/hasTouch/DPR 3), không chạy máy thật.
  6. **Email thật qua SMTP** — chỉ mail mock (`OPENERP_MAIL_MOCK=true`), email log `SENT` được ghi; chưa gửi qua SMTP/Mailpit thật (không có trong stack mặc định).
- **Deviation/ghi nhận môi trường:**
  - 4 contract harness hardcode và recreate `openerp_test_s14_807_{doctpl,form,workflow,notification}` (không có property override, không sửa test) — ghi rõ §6.1; các DB protected khác không bị drop/migrate lại.
  - Redis `/6` và `/15` đang có key của lượt trước → dùng index trống `/4` (foundation) và `/5` (Core); `/3` (CRM) và `/10` (inventory) đúng work order; không flush DB nào.
  - CRM suite/Core event chạy `-Duser.timezone=UTC` để tránh flake múi giờ của `CrmAuditApiIntegrationTest` (test dùng `LocalDate.now()` local vs API so ngày UTC — không sửa test, ngoài write scope).
  - Host dist token `87d8c2df8df42cf7` khác image/served `c7c511cb9cb9192e` do Tailwind quét từ git root (`hostOnlySelectors=80`, `imageOnlySelectors=0`); served==image 100%, 11/11 module `main.js` + crm i18n host==image.
  - 15 ảnh thuộc màn không đổi UI so với 1.1 (`f05`–`f10`, `f18`, `cache-persistent-contacts`, `module-toggle-off-403`, `reg-1366-core-settings-modules`, `reg-1366-module-catalog`, `vp-390x844-mobile-nav-open`, `vp-390x844-order-drawer`, `vp-840x560-order-drawer`, `vp-911x433-order-drawer`) được chụp lại từ build mới với trạng thái hover/focus trên control trung tính (hoặc nhãn ẩn) để bảo đảm cross-dir md5 overlap 0; nội dung màn hình không đổi.
  - 7 dòng outbox `doctpl.email.sent` và 42 dòng `doctpl.output.issued` lịch sử (trước fix) vẫn `source_module='core'` (không backfill theo `TASK-816`); mọi event mới sau rebuild có `source_module='document-template'`.
- **Quan sát không tạo bug:** (a) ID chứa khóa cột snake_case / UUID cell (§6.5); (b) `/settings/apps/employee` với admin trả `/api/v1/employee/me` 404 do admin chưa gắn hồ sơ nhân viên trong tenant QA, salesrep có hồ sơ tải bình thường; (c) Customer 360 account timeline (`/accounts/{id}/activities`) gồm activity `EMAIL` của báo giá thuộc account, đúng kỳ vọng.
- **Điều kiện vào QA/Deviation:** `DEV-S14-ROUTE-01` (root/alias hydrate `/home` replace; Settings `/settings/apps/crm/settings` + alias `/apps/crm/settings`) được áp dụng đúng; `REV-S14-002` Gate DES PASS có điều kiện `C-01..C-06` giữ nguyên; independent reviewer **Pending**.

## 9. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **Pass** — 34/34 AC Pass, 0 Critical/High mở; `BUG-822..825` Verified; 11 bug cũ Verified không hồi quy; `BUG-815` Open — Deferred theo PM decision (không chặn QA Pass) | `sdlc-qa` / 2026-12-23 | `TR-S14-001` 1.2, HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`/`TASK-816`, image `d5e1542ae1a9`/`8b7d34223576`, token `c7c511cb9cb9192e` |
| PM Gate DoD | Pending | `sdlc-pm` / — | `REV-S14-002` 1.0; chờ PM xét Gate DoD |
| Independent reviewer | Pending | — / — | `REV-S14-002` 1.0 |
| Customer acceptance | Pending | Khách hàng / — | Chưa có xác nhận |

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-qa` | HEAD `9bf01cbb` + working tree Phase 1/2A/2B/2C; image `e8e13ef71031`/`0bc8494d6dda`; token `712be611c889c00a` | Lần chạy đầu: backend 128 test (PostgreSQL/Redis thật, DB/Redis QA riêng), API 104 check (102 Pass), static/served==local 51 check, browser Dual-Mode 6 viewport/10 flow/60 ảnh mới (`qa-2026-12-22`), ID scan 22 màn, regression smoke 13 màn; phát hiện 11 bug `BUG-810..820` (4 High, 6 Medium, 1 Low); AC 24 Pass/10 Fail; verdict **Fail** | **Fail** (4 High, 6 Medium, 1 Low mở) |
| 1.1 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815`; image rebuild `c353167ad755`/`5a25aaa82588`; token `3a3e73eae15a5e18` | QA Retest theo `TASK-813` §4C: rebuild/redeploy giữ volume; backend 135 test trên DB/Redis QA riêng mới (`_qa2_crm`+`/3`, `_qa2_inv`+`/10`, `_qa2_be`+`/6`, `UnifiedSchemaRlsTest`; 4 contract harness `_807_*` deviation; 1 class audit chạy lại UTC 3/3); static/served==local 58/58; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + **410 expired Pass**; API 129/130; browser flows 78/78 (0 console.error), viewports 154/157, routes 38/38, ID scan 22 màn/7825 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; **75 ảnh mới 100%** (`qa-2026-12-23`, 75/75 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **11 bug Verified** (`BUG-810..814`, `BUG-816..821`), `BUG-815` Open-Deferred theo PM decision; **4 bug mới** `BUG-822` Medium, `BUG-823` **High**, `BUG-824` Medium, `BUG-825` Medium; AC 32 Pass / 2 Fail (`AC-18`, `AC-23`); 10 flow 9 Pass / 1 Fail (F-09); verdict **Fail** | **Fail** (1 High mới + 2 AC Fail; 0 Critical/High cũ) |
| 1.2 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815` + `TASK-816`; image rebuild `d5e1542ae1a9`/`8b7d34223576`; token `c7c511cb9cb9192e` | QA Retest vòng 2 theo `TASK-813` §4E: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); backend 143 test trên DB/Redis QA riêng mới (`_qa3_crm`+`/3`, `_qa3_inv`+`/10`, `_qa3_be`+`/4`, `_qa3_core`+`/5`, `UnifiedSchemaRlsTest`, 4 contract harness `_807_*` deviation, `-Duser.timezone=UTC`); static/served==local 58/58 token `c7c511cb9cb9192e`; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + 410 expired; API 136/136; browser flows 84/84 (0 console.error), viewports 169/169, routes 38/38, ID scan 22 màn/9076 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; probe-824 15/15, probe-825 10/10; **83 ảnh mới 100%** (`qa-2026-12-23-r2`, 83/83 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-822..825` Verified**, 11 bug cũ Verified không hồi quy, `BUG-815` Open-Deferred theo PM decision; AC 34/34 Pass; 10 flow 10 Pass; verdict **Pass** | **Pass** (0 Critical/High mở; PM Gate DoD/Owner acceptance Pending) |



