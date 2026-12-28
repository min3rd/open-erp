# TP-S14-001 — Kế Hoạch Kiểm Thử Module `crm` (Sprint 14, Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TP-S14-001` / Test Plan / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **Executed — QA retest vòng 6 `TR-S14-001` 1.7 FAIL / QA KHÔNG sign-off (2026-12-28): `BUG-833`/`BUG-834` Verified; `BUG-838` High mới + `BUG-839` Medium mới chặn sign-off/closure; `BUG-835`/`836`/`837` Low Deferred** / `1.2` / `2026-12-28` |
| Owner / reviewer | `sdlc-qa` (owner — thực thi QA các vòng r1–r6 và cập nhật TR 1.7) / `sdlc-pm` (reviewer — theo dõi Gate DoD/closure); `sdlc-developer` cung cấp handoff; independent reviewer `REV-S14-005` 1.0 FAIL, chờ xác nhận lại; **Pending** |
| Input version | [READ-S14-001](../00_READING_GUIDE.md) 4.4 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 · [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.2 · [DES-ARCH/DB/API/UI-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.2 · [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0 · [FEAT-88](../07_items/FEAT-88_crm_module_11_inprocess.md) · [REV-S14-005](../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0 · [TR-S14-001](./01_TR-S14-001_crm_module_acceptance.md) 1.7 |
| Tr phụ trách / đầu ra | `TR-S14-001` — **một TR canonical duy nhất** (đã tạo, cập nhật đến `1.7` — QA retest vòng 6 FAIL/không sign-off, 2026-12-28; lịch sử 1.0–1.6 giữ trong TR §10): [01_TR-S14-001_crm_module_acceptance.md](./01_TR-S14-001_crm_module_acceptance.md); mọi retest cập nhật cùng file, tăng version, giữ lịch sử |
| Phạm vi | `AC-01`–`AC-34`, 10 luồng, `US-S14-01..32`, `BR-C01..C24`, `EC-01..EC-13`; backend PostgreSQL/Redis thật, API contract, UI Dual-Mode Desktop + Mobile Ionic, static cache/served==local, regression 10 module + Core settings |

> **Trạng thái hiện hành (TP 1.2, 2026-12-28):** TP 1.0 (2026-12-22) là kế hoạch QA sau Gate DES; TP đã được **thực thi** trên code/migration/UI CRM thật qua các vòng QA r1–r6 và cập nhật tại chỗ theo [TR-S14-001](./01_TR-S14-001_crm_module_acceptance.md) **1.7** — **QA retest vòng 6 FAIL, QA KHÔNG sign-off phạm vi Sprint 14** (baseline `aaeca824`): `BUG-833` (High, `IR-07`) + `BUG-834` (Medium, `IR-08`) **Verified** (backend 13/13 + 8/8, API/UI actor binding + scope gate Pass); nhưng phát hiện mới `BUG-838` **High** (tenant admin sửa global system role `AR_ACCOUNTANT` ảnh hưởng tenant khác — live AR `scope=ALL` 200/31 task, instances/definitions 200) + `BUG-839` Medium (UI inbox 403 `WORKFLOW_SCOPE_FORBIDDEN` hiển thị generic, không reset `MINE`/reload) → còn High mở, chặn QA sign-off/closure; AC 33 Pass / 1 Fail (AC-01 do `BUG-838`); `BUG-815`/`BUG-832` Medium Open-Deferred + `BUG-835`/`836`/`837` Low Open-Deferred theo PM decision 2026-12-28; evidence r6 22 ảnh mới md5 duy nhất/cross-dir overlap 0 nhúng TR 1.7. **Closure BLOCKED** (independent reviewer `REV-S14-005` chờ xác nhận lại, PM Gate DoD/closure, Owner acceptance Pending sau r6). PM Gate DES `REV-S14-002` 1.0 vẫn là **PASS có điều kiện**; QA không ký thay Owner/khách hàng.

---

## 1. Mục Tiêu & Chiến Lược Kiểm Thử

1. Xác minh module `crm` là **module thứ 11 in-process** trong Modular Monolith: `ModuleKey.CRM`, `ModuleRegistry` 11 module/157 module permission/159 tổng permission, `pu-crm` thứ 11, 41 bảng `crm_*`/149 entity/151 bảng RLS, UI `/modules/crm/main.js` + route `/apps/crm`, toggle module theo tenant (`403 MODULE_DISABLED_FOR_TENANT`). Không chấp nhận plugin runtime/container riêng, giao thức hoặc hàng đợi nội bộ, REST nội bộ hay `/api/v1/internal/*`.
2. Kiểm thử **theo luồng nghiệp vụ end-to-end** (không test chức năng rời rạc): từ Lead/Customer 360/Referral → Cơ hội/Báo giá → Đơn hàng/Kho/Công nợ → Hợp đồng/AR → RMA → Ticket/SLA/CSAT → Báo cáo/Audit/Document; nhánh direct Q1, Pre-order Q5, RMA 3 hình thức, Tenant config/role, Referral chỉ lưu thông tin.
3. Kiểm tra **dữ liệu thật**: backend JUnit 5 + RestAssured trên **PostgreSQL & Redis thật** với dữ liệu seeded/migrated (schema/DB test riêng); **cấm H2/in-memory mock DB**; frontend **không viết `.spec.ts`**, QA dùng browser thật + Dual-Mode.
4. Mọi kết quả QA ghi vào **một TR canonical duy nhất**, ảnh nghiệm thu **mới 100%** mỗi build/lượt, cross-dir md5 overlap `0`, nhúng đủ ảnh vào TR; **không Pass cho `Not Run`/`Blocked`**; không sign-off khi còn `Critical`/`High` mở.

---

## 2. Tài Khoản Test & Dữ Liệu Test (Bắt Buộc Trong TR `## 0`)

> `TR-S14-001` đã có phần **`## 0 Tài khoản test và dữ liệu test`** ngay sau metadata (xem [TR-S14-001](./01_TR-S14-001_crm_module_acceptance.md) §0): tenant QA `qa-s14-crm` (`5e14c0de-0000-4000-8000-000000000001`) + tenant fallback `qa-s14-fb` (`5e14fb00-0000-4000-8000-000000000001`), 11 user `qa-s14-*@example.com` (9 vai trò nghiệp vụ + `TENANT_ADMIN` ×2), nguồn credential QA local trong `.tmp/` (không ghi JWT/token/secret/mật khẩu DB vào TR), permission đếm từ `GET /api/v1/auth/me`, fixture seed additive + cách seed lại (script QA tạm không commit).

| Nhóm | Chuẩn bị cho QA (dự kiến; thực tế xem `TR-S14-001` 1.6 §0) |
| :--- | :--- |
| Tenant / môi trường | Tenant test riêng trên stack SME local/QA dùng PostgreSQL 16 + Redis 7 thật (không dùng DB dùng chung/reset dữ liệu chung); hệ thống có module `crm` ACTIVE, các module phụ thuộc `catalog`, `org-structure`, `employee`, `form`, `workflow`, `document-template`, `in-app-notification`, `inventory` ACTIVE |
| Vai trò (9) | `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `BRANCH_MANAGER` (mới), `AR_ACCOUNTANT`, `CFO` (mới), `CS_STAFF`, `AUDITOR` (mới), `CRM_ADMIN`; `TENANT_OWNER`/`TENANT_ADMIN` all 63; mỗi role ít nhất 1 user test được gán role và branch/team phù hợp data scope (`OWN/TEAM/BRANCH/ALL`) |
| Dữ liệu seed | Tối thiểu: 2 tenant (để test cross-tenant RLS), 2 chi nhánh/nhiều team, nhân viên active/inactive, Lead ở các trạng thái, Customer B2B/B2C + Contact + địa chỉ, Pipeline/Stage + guardrails, Price list + SKU/UoM, Quotation versions, Sales Order các trạng thái, Contract/Milestone, Receipt/Ledger, RMA 3 method, Ticket/CSAT, Tenant settings; fixture Referral đủ 4 loại `NONE/EMPLOYEE/CUSTOMER/OTHER` + referrer inactive/archived cho fallback |
| Tài khoản QA/Secret | Credential test cung cấp qua kênh an toàn/UI đăng nhập; **không** ghi token/mật khẩu/hash/secret vào TR, ảnh hay logs; không chụp màn hình chứa token |
| Role phủ định | User thiếu permission (`SALES_REP` duyệt chiết khấu/credit override/RMA), `AUDITOR` cố ghi/duyệt, tenant khác, module `crm` bị tắt; user bị thu hồi quyền/chi nhánh để test fallback Context Continuity |

- **Đã thực thi (`TR-S14-001` 1.6 §0):** tenant QA `qa-s14-crm` + tenant fallback `qa-s14-fb`, 11/11 module ACTIVE, 11 tài khoản `qa-s14-*@example.com` (đăng nhập HTTP 200; permission `crm:*` 10–63 tùy vai trò), fixture seed additive và cách seed lại ghi đầy đủ trong `TR-S14-001` §0.2–§0.3.

---

## 3. Ma Trận Kiểm Thử Backend / API (PostgreSQL & Redis Thật)

| Nhóm | Nội dung bắt buộc | AC | Test class dự kiến (mới/cập nhật) — thực thi theo `TR-S14-001` 1.6 |
| :--- | :--- | :--- | :--- |
| Module lifecycle & registry | Boot 11 PU; `ModuleRegistry` 11 module/157 module permission/159 tổng; seed 3 role mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 vai trò; manifest `/apps/crm`; toggle off → API 403 `MODULE_DISABLED_FOR_TENANT`, dữ liệu giữ; bật lại phục hồi; dependency conflict | AC-02, AC-17, AC-24 | `CrmModuleLifecycleIntegrationTest`, `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`, `PlatformTenantModuleApiTest`, `CrmRolePermissionIntegrationTest` |
| Roles & data scope | 9 vai trò × permission/data scope; Auditor chỉ đọc/export; SoD self-approval 403 `SOD_VIOLATION`; branch manager trong branch; referrer employee/account ngoài scope bị chặn; RLS tenant A không thấy tenant B dưới `openerp_app` | AC-01, AC-21, AC-34 | `CrmRolePermissionIntegrationTest`, `CrmRlsIntegrationTest`, `CrmApiContractIntegrationTest` |
| Schema/RLS/migration | 41 bảng CRM + 151 RLS; ENABLE/FORCE; thiếu GUC fail-closed; append-only 7 bảng; V12.14/V12.15 idempotent/backfill 11 module/tenant; Referral columns/shape/FK không tự giới thiệu | AC-01, AC-02, AC-24, AC-34 | `UnifiedSchemaRlsTest`, `CrmRlsIntegrationTest`, `CrmAppendOnlyIntegrationTest`, `CrmMigrationBackfillIntegrationTest` |
| Lead/Customer/Referral | CRUD, duplicate WARN/BLOCK, routing/SLA reclaim, convert 3-trong-1 (copy/keep referrer), direct Q1, Customer 360 overview/subresources; Referral 4 loại validate 400/403/422/audit/fallback; không bảng/endpoint/công thức hoa hồng | AC-01, AC-03–AC-05, AC-17, AC-25, AC-34 | `CrmLeadApiIntegrationTest`, `CrmAccountApiIntegrationTest`, `CrmFormIntegrationTest` |
| Pipeline/Quotation/Form/Activity/Audit | Guardrails/lost reason/forecast; price priority/quotation revision immutable/discount workflow; form 3 tầng/system locked/form_version; activity/task; audit 4 tầng/lineage/field diff; Settings US-24 validate/audit/hiệu lực | AC-06–AC-08, AC-16, AC-17, AC-21, AC-22, AC-28 | `CrmOpportunityApiIntegrationTest`, `CrmQuotationApiIntegrationTest`, `CrmFormIntegrationTest`, `CrmSettingsApiIntegrationTest`, `CrmAuditApiIntegrationTest` |
| Sales Order/Credit/Inventory | Confirm reserve cùng JTA; thiếu hàng 422 + rollback + tồn kho khác; **5 request đồng thời chỉ 1 thành công**; Pre-order/Backorder không reserve/Pending Exposure ảo; cancel release khi delivered=0, chặn khi đã giao; `DELIVERY_OUT` event idempotent | AC-09–AC-11, AC-20, AC-25 | `CrmSalesOrderApiIntegrationTest`, `CrmCreditConcurrencyIntegrationTest` |
| Contract/AR/RMA/Ticket | Milestones/receipt/allocation/AR ledger append-only/aging 5 rổ/reversal; RMA cap, 3 method, restocking fee, `RETURN_IN` → STOCK_RECEIVED → settle, exchange; Ticket SLA pause/warning 75-100/CSAT/tắt CSAT; Reports; Document/Email + `doctpl.email.sent` timeline | AC-12–AC-15, AC-20, AC-23, AC-26, AC-27 | `CrmContractArApiIntegrationTest`, `CrmRmaApiIntegrationTest`, `CrmTicketApiIntegrationTest`, `CrmDocumentApiIntegrationTest`, `CrmReportApiIntegrationTest` |
| API contract & negative | Mọi endpoint list/detail/subresource trả đúng 4 khuôn mẫu; `code` UPPER_SNAKE_CASE; DTO record; `ResponseKey`; `@JsonProperty` snake_case; enum/filter invalid 400; 401/403 scope/module tắt; 404/409/422 đúng; **không 500**; URL frontend dùng `@ConfigProperty`; không H2/mock DB | AC-17, AC-20 | `CrmApiContractIntegrationTest` + tất cả class CRM |
| In-process contracts/outbox | Inventory APIs 3 contract + payload event additive; workflow 8 definition key + callback; doctpl CDI/event; form definition API; notification consumer; outbox rollback/retry/idempotency `event_id`; module đích tắt fail-closed | AC-02, AC-07, AC-09, AC-14, AC-22, AC-23, AC-25 | `CrmOutboxIdempotencyIntegrationTest`, test tích hợp các module liên quan |

- **Nguyên tắc chạy:** mỗi nhóm ghi rõ lệnh Maven/test, DB test riêng, Redis DB/index riêng, seeded/migrated; không reset volume/DB dùng chung; ghi actual/expected và log lỗi thật vào TR; nếu test đã chạy ở Dev handoff, QA vẫn xác minh độc lập hoặc chạy lại theo `TP` (không tin báo cáo suông).
- **Thực thi (`TR-S14-001` 1.7 §6.1–§6.2):** QA retest vòng 6 — backend PG 16/Redis 7 thật: `CrmWorkflowActorScopeIntegrationTest` 4/4 + `CrmQaRetestRound3IntegrationTest` 6/6 + `CrmWorkflowRoleUsersIntegrationTest` 3/3 = **13/13**, `WorkflowCrmContractsIntegrationTest` **8/8** (DB/Redis riêng `openerp_test_s14_qa6_crm` `/10`, `openerp_test_s14_qa6_wf` `/9`); full CRM suite `Crm*IntegrationTest` chạy bổ sung trên DB/Redis riêng `openerp_test_s14_qa6_crm` `/10`: **14/25 class / 53 test Pass — 0 Fail/Error/Skipped**, dừng chủ động khi đang chạy `CrmRmaApiIntegrationTest` (ngoài gói bắt buộc; 11 class còn lại Not Run, chi tiết TR 1.7 §6.1/§8); API checks r6 **100/102** (2 fail thuộc `BUG-838`); browser **85/87** (2 fail thuộc `BUG-839`); static **71/71**, cache **6/6**; không dùng H2/in-memory mock DB. Lịch sử r4 CRM **89/89 Pass**, r3 **148/148**, r5 API 123/123.

---

## 4. Kịch Bản Frontend Dual-Mode & Static Cache

### 4.1. Luồng E2E bắt buộc (một hành trình có dữ liệu seed)

1. **Lead → Customer 360 → Referral:** tạo/import Lead, kiểm trùng, phân bổ; chọn referrer đủ 4 loại; convert 3-trong-1; xem Customer 360 nested, Referral hiển thị tên+mã/fallback; kiểm EC-13 lỗi validate/ngoài scope/tự giới thiệu.
2. **Direct Sales Path (Q1) & Pipeline:** tạo trực tiếp Opportunity/Quotation/SO cho khách hiện hữu không qua Lead; Kanban/Table chuyển stage có guardrails; forecast; audit.
3. **Price/Quotation → Sales Order (Q5):** báo giá versioning; vượt ngưỡng chiết khấu mở workflow (SoD chặn tự duyệt); xác nhận SO giữ hàng thật; thiếu hàng chặn mặc định; bật Pre-order/Backorder tenant → `CONFIRMED_BACKORDER` không giữ ảo; cancel release.
4. **Hợp đồng → AR → Aging:** tạo Hợp đồng/milestone, phiếu thu, phân bổ, sổ nợ append-only, báo cáo tuổi nợ; kiểm role AR/CFO; đảo phiếu thu Maker-Checker.
5. **RMA khép kín:** tạo RMA 3 hình thức `CREDIT_NOTE`/`REFUND`/`EXCHANGE` + restocking fee; duyệt workflow; `RETURN_IN`; chỉ giảm nợ sau kho nhận; exchange sinh SO giao bù; cap trả.
6. **Ticket SLA → CSAT:** tạo Ticket, pause `WAITING_CUSTOMER`, cảnh báo 75/100 qua notification, đóng Ticket gửi CSAT; tenant tắt CSAT; báo cáo CSAT/SLA.
7. **Audit 4 tầng & Drawer:** mở Drawer `?drawer=audit` trên Customer 360/Báo giá/Đơn hàng/Hợp đồng, xem Approval History/Before-After Diff/Lineage/AR Ledger; Auditor chỉ đọc; export bằng chứng.
8. **Tenant config & 9 vai trò:** `CRM_ADMIN` đổi settings (lead layer, duplicate, discount, credit override, SLA, DOA/SoD, Pre-order, CSAT), validate/audit; test user từng vai trò (Sales/Manager/Branch Manager/AR/CFO/CSKH/Auditor/Telesales/Admin), dữ liệu bị scope chặn đúng.
9. **Form động & Document/Email:** form 3 tầng Branch→Tenant→System, system locked, custom_fields/form_version; render Báo giá/SO/Hợp đồng/AR VietQR/RMA; watermark chờ duyệt; QR verify; gửi email từ `?drawer=doc-output`; email tự ghi Timeline.
10. **Báo cáo & Data View chuẩn:** mọi danh sách dùng `@shared` table mặc định 100/20-50-100-200, sticky header/footer, ẩn/hiện/đổi cột/khôi phục, lọc/sort URL, context menu chuột phải đầy đủ, scroll reachability, empty/loading/error.

> **Kết quả thực thi:** 10 luồng F-01…F-10 đã chạy Pass tại `TR-S14-001` 1.2 (TR §4.1–§4.10); các vòng retest chạy R-01…R-09 (TR §4.15–§4.17; r5 R-07…R-09 Pass). Kết quả hiện hành: **`TR-S14-001` 1.6 — QA sign-off Pass phạm vi Sprint 14** (2026-12-28).

### 4.2. Viewport & Rule UI bắt buộc

- **Viewport matrix:** `1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844`; ghi kết quả từng viewport; `overflow = 0`, `0 console.error`, touch `>= 40px` trên mobile, safe-area; footer bảng luôn hiển thị đủ kể cả `390×844`/`911×433`; drawer footer không che field cuối; mobile filter collapse `?filters=1`, bảng ≥200px.
- **Screen header/copy/alignment:** đúng 1 `<h1>`/màn visible; 0 cặp text trùng; copy nghiệp vụ (không thuật ngữ kỹ thuật/route/permission/UUID/raw enum); filter/form control 32±1px desktop/≥40px mobile; validation 1 nơi không xô lệch layout (±1px); focus lỗi đầu.
- **URL-driven/route alias:** `/apps/crm`, `/apps/crm/`, `/apps/crm/home`, `/settings/apps/crm` (trailing slash), Customer 360 `/apps/crm/customers/:id/overview` + children; F5/Back/Forward giữ filter/sort/page/tab/drawer; hydrate `replace`, 0 push thừa, 1 request overview; không thuần cờ nội bộ.
- **Context Continuity:** key `openerp.ctx.v1.crm.<tenantId>.<userId>` ≤2048 byte; URL-first/deep link thắng; whitelist filter/sort/page/view/context (không `q`/PII/referrer name/phone/ID/giá/số lượng/serial); chip/clear; prefill an toàn; fallback sạch retry 1 lần; 0 forbidden do bộ nhớ; user/tenant khác không thấy ngữ cảnh người trước; tạo 3 bản ghi liên tiếp giảm ≥60% thao tác chọn lại.
- **Stable ID:** quét `#id` theo `DES-UI` §6.2, prefix `<crm>-<screen>-<element>[-<key>]`, 0 ID trùng/ngẫu nhiên/text selector; Referral fields/IDs có đủ; shared component dùng `inputId`/`buttonId`/`panelId`/`hostId`; admin prefix `module-admin-*`/`platform-*`/`module-screen-*`.
- **i18n/Zero-Emoji:** 100% nhãn/placeholder/tooltip/aria-label/enum/error/success qua `vi.json`/`en.json` parity; 0 emoji Unicode; 0 raw key; không `.spec.ts`; không native `fetch()`.
- **Kết quả thực thi (`TR-S14-001` 1.6):** viewport matrix **169/169 Pass** (`1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844`; overflow 0, touch ≥40, footer trong viewport; `BUG-814`/`BUG-822`/`BUG-823` Verified); route/URL/Context Continuity Pass; ID scan 22 màn **9076 ID** (0 trùng, 0 raw key); i18n/Zero-Emoji và stable ID Pass — chi tiết TR §2, §4.11–§4.12, §6.5.

### 4.3. Static Cache & Pre-flight Served==Local

- **Pre-flight trước QA:** xác nhận `local dist` == bundle served: md5 `index.html`, `/modules/crm/main.js`, `/modules/crm/styles.css`, `/modules/crm/i18n/{vi,en}.json`; `styles.css?v=<build-token>` khớp meta `openerp-build-token`; đúng 1 header `Cache-Control`; `/index.html`/SPA fallback/module `/modules/**`/asset không hash `no-cache`; root asset hash `immutable`; 404 module không SPA fallback; đủ **11/11** module `main.js`; test fresh + warm/persistent + old-cache (ghi giới hạn hard-refresh 1 lần nếu có; rebuild/redeploy đúng container).
- **Regression:** khi chạm shared/route/API/CSS/i18n/module host: chạy lại bug đã `Verified` liên quan + matrix 10 module cũ (`/apps/*`, `/settings/modules`, `/platform/modules`, menu, manifest, static cache) + core settings; ghi kết quả/evidence; hồi quy reopen BUG cũ hoặc tạo BUG mới.
- **Baseline hiệu năng:** ghi thời gian tải/`DOMContentLoaded` màn CRM vào TR; không đặt ngưỡng blocking ngoài baseline SME nếu Owner chưa chốt.
- **Kết quả thực thi (`TR-S14-001` 1.6):** `static-check-r5.mjs` **67/67 Pass** (served==image dist md5, 11/11 module `main.js` + styles + i18n, token served `c7c511cb9cb9192e`, no-cache/immutable, 404 module không SPA, old-cache/revalidate); cache browser fresh/warm/old-token/persistent **5/5 Pass** trên route sạch; regression 10 module + Core settings Pass; ghi chú `BUG-832` Medium Open-Deferred (race receivables aging, ngoài phạm vi `TASK-819`) — chi tiết TR §6.3.

---

## 5. Bằng Chứng, Quản Lý Bug & Tiêu Chí Vào/Ra

| Hạng mục | Quy định bắt buộc |
| :--- | :--- |
| TR canonical | **Một** `TR-S14-001` duy nhất (`08_testing/01_TR-S14-001_crm_module_acceptance.md`); mọi lượt chạy/retest cập nhật cùng file, tăng version, giữ lịch sử; không tạo TR thứ hai |
| Evidence ảnh | Ảnh nghiệm thu **mới 100%** mỗi build/lượt; cross-dir md5 overlap = **0**; nhúng đủ ảnh trong TR (không tách rời); 0 ảnh cũ sửa; 0 secret/token/PII trong ảnh; đặt trong `08_testing/evidence/<lượt>/` (không ghi đè bằng chứng cũ) |
| Nội dung TR | Metadata + baseline commit/build; `## 0 Tài khoản test và dữ liệu test`; kết quả `AC-01..AC-34`; 10 flow actual/expected; viewport/static cache/backend/regression; Not Run/Blocked kèm lý do; verdict Pass/Fail; không Pass khống |
| Bug | File riêng `BUG-810..839` theo mẫu item; severity `Critical`/`High`/`Medium`/`Low`; owner `sdlc-developer`; retest cập nhật TR/evidence mới; không đóng bug khi chưa retest. Trạng thái theo [TR-S14-001](./01_TR-S14-001_crm_module_acceptance.md) 1.7 §5: `BUG-810..814`, `BUG-816..831`, `BUG-833`, `BUG-834` **Verified**; `BUG-815`/`BUG-832` Medium `Open — Deferred` + `BUG-835`/`BUG-836`/`BUG-837` Low `Open — Deferred` (PM decision 2026-12-28); [`BUG-838`](../07_items/BUG-838_cross_tenant_global_role_permission_mutation.md) **High Open** (cross-tenant global role permission mutation/live AR drift — chặn QA sign-off) + [`BUG-839`](../07_items/BUG-839_workflow_inbox_403_generic_message_no_mine_fallback.md) Medium Open (UI 403 generic/no-MINE fallback); **còn 1 High mở** |
| Tiêu chí vào QA | Dev handoff `00_HANDOFF-S14-DEV.md` đầy đủ; build/commit baseline; test backend CRM + regression đã chạy thật (ghi rõ lệnh/kết quả); 3 bộ docs cập nhật; không còn blocker dependency contract (TASK-806/807) hoặc đã fail-closed có kiểm chứng |
| Tiêu chí Pass QA | `AC-01..AC-34` Pass/Not Run hợp lệ có lý do; **0 Critical/High mở**; defect Medium/Low có owner/đích backlog rõ; 0 `console.error`/overflow/touch <40px; evidence đủ rule; QA không ký thay Owner/khách hàng; PM Gate DoD/closure riêng |
| Không đạt | Còn Critical/High mở; Not Run/Blocked ở luồng P0; evidence thiếu/cũ/trùng md5/không nhúng; served != local; `.spec.ts`/H2/mock DB; tự ý sửa rule/scope hoặc Pass khống → QA Fail/Blocked, ghi rõ trong TR |

- **Đối chiếu tại QA retest vòng 6 (`TR-S14-001` 1.7, 2026-12-28):** AC 33 Pass / 1 Fail (`AC-01` do `BUG-838`); **còn 1 High mở (`BUG-838`) + 1 Medium mới (`BUG-839`)** → **QA KHÔNG sign-off**; `BUG-833`/`BUG-834` Verified; `BUG-815`/`BUG-832` Medium + `BUG-835`/`836`/`837` Low `Open — Deferred`; evidence r6 22 ảnh mới nhúng đủ (22/22 md5 duy nhất, cross-dir overlap 0); 1 TR canonical; closure BLOCKED (xử lý `BUG-838`/`BUG-839` + retest, independent reviewer, PM Gate DoD, Owner acceptance r6). Lịch sử 1.6 QA sign-off Pass giữ nguyên trong TR §10/§1.

---

## 6. Truy Vết Test Case & Kết Quả Thực Thi

| TC | AC / phạm vi | Nguồn thiết kế | Kết quả (`TR-S14-001` 1.7, retest r6) |
| :--- | :--- | :--- | :--- |
| `TC-S14-001`–`TC-S14-020` | AC-01..AC-20, 10 luồng, backend/API/dual-mode | [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) §1, §4 | **Fail (r6) — AC-01 Fail do `BUG-838` High (cross-tenant global role mutation/IAM); AC-08/10/12/14/19/20 Pass (r6 backend/API/UI + lịch sử r5); F-01…F-10 giữ Pass lịch sử (không chạy lại toàn bộ r6)** |
| `TC-S14-021`–`TC-S14-033` | AC-21..AC-33 (SoD/audit, form, document, NFR UI/context/ID/cache) | `TRACE-S14-001` §1, §4 | **Fail (r6) — AC-21 Pass phần actor/SoD `BUG-833` Verified + ghi chú `BUG-838`/`BUG-839`; AC-30/32/33 Pass (static 71/71, cache 6/6, 22 ảnh unique); AC-26 giữ Pass lịch sử; các AC khác giữ Pass lịch sử (TR §2, §4.11–§4.18)** |
| `TC-S14-034` | AC-34 Referral (4 loại, scope/self-ref/audit/fallback/không hoa hồng) | `TRACE-S14-001` §1; `DES-API` §1.4–§1.5, §5.2–§5.3; `DES-UI` §4.4, §4.5, §6.2 | **Pass (lịch sử, không chạy lại r6)** — AC-34 Pass (TR §2 AC-34, F-01) |

- **Kết quả tổng (`TR-S14-001` 1.7, retest vòng 6):** AC **33 Pass / 1 Fail (`AC-01` do `BUG-838`)**, 0 Blocked / 0 Not Run; flow r6 R-10/R-11/R-12: **2 Pass (R-11, R-12 phần regression/static/cache) + R-10 Fail một phần** (IR-08 server/UI 4 role Pass, AR fail do `BUG-838`; UI 403 fallback fail do `BUG-839`); lịch sử F-01…F-10 (1.2), R-01…R-03 (1.3), R-04…R-06 (1.4), R-07…R-09 (1.5) giữ nguyên Pass; **1 High mở (`BUG-838`) + 1 Medium mới (`BUG-839`)** → **QA KHÔNG sign-off (verdict FAIL)**; closure BLOCKED.

---

## 7. Trạng Thái & Việc Tiếp Theo

- **Hiện tại (TP 1.2, 2026-12-28):** **Executed — QA retest vòng 6 `TR-S14-001` 1.7 FAIL / QA KHÔNG sign-off (2026-12-28); closure BLOCKED.** Đã thực thi các vòng QA r1–r6 (`TASK-813`, `TASK-816`, `TASK-818`, `TASK-819`, `TASK-820`); `TR-S14-001` cập nhật đến 1.7 (lịch sử 1.0–1.6 giữ trong TR §10); baseline `aaeca824`, image backend `32e393e3c814` / web `e478fb3fdb43`, token `c7c511cb9cb9192e`; `BUG-833`/`BUG-834` Verified; `BUG-838` High mới + `BUG-839` Medium mới → AC 33 Pass / 1 Fail (`AC-01`); `BUG-815`/`BUG-832` Medium + `BUG-835`/`836`/`837` Low Open-Deferred; evidence r6 22 ảnh mới md5 duy nhất/cross-dir overlap 0 nhúng đủ TR 1.7.
- **Lịch sử (TP 1.0, 2026-12-22):** TP 1.0 là kế hoạch QA sau Gate DES — khi đó chưa chạy test/QA nào, chưa tạo TR, chưa có code/migration/UI CRM; `TR-S14-001` và `BUG-810..820` ở trạng thái reserved.
- **Điều kiện bắt đầu (đã đáp ứng):** PM có chỉ thị triển khai + Dev hoàn tất `TASK-804..812` + handoff `00_HANDOFF-S14-DEV.md`; PM giao work order QA `TASK-813`.
- **Việc tiếp theo / closure:** QA đã cập nhật TP 1.2 theo TR 1.7 (file này); closure **BLOCKED** — (1) Dev/Architect xử lý `BUG-838` High (chặn tenant sửa global role + khôi phục permission `AR_ACCOUNTANT` global về seed 27 + invalidate cache) và `BUG-839` Medium (UI 403 `WORKFLOW_SCOPE_FORBIDDEN` đọc `err.code`, reset `MINE`/reload, i18n); (2) QA retest cùng TR > 1.7 + evidence mới; (3) independent reviewer xác nhận lại `REV-S14-005`; (4) PM Gate DoD/closure, Owner acceptance r6; `BUG-835`/`836`/`837` Low Deferred và `BUG-815`/`832` Medium Deferred giữ nguyên; QA không ký thay Owner/khách hàng.

---

## 8. Liên Kết

- [READ-S14-001](../00_READING_GUIDE.md) 4.4 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 · [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.2
- [DES-UI-S14-001](../06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) · [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) · [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) · [FEAT-88](../07_items/FEAT-88_crm_module_11_inprocess.md) · [TASK-813](../07_items/TASK-813_crm_qa_dual_mode_tr_canonical.md)
- [TR-S14-001](./01_TR-S14-001_crm_module_acceptance.md) 1.6 (QA sign-off Pass phạm vi Sprint 14) · [BUG-832](../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) · [TASK-819](../07_items/TASK-819_crm_qa_retest_round4_fixes.md)
- [REV-S14-003](../09_review/03_REV-S14-003_dod_gate.md) 1.7 §5.1 · [REV-S14-004](../09_review/04_REV-S14-004_independent_review.md) 1.0
- [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2.6 · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §1–§13

## 9. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` (soạn kế hoạch QA sau Gate DES) | Tạo TP cho AC-01..AC-34, backend/API PostgreSQL/Redis thật, Dual-Mode viewport, static cache/served==local, evidence/regression/bug; chưa chạy, chưa tạo TR | **Ready for execution after Dev handoff — chưa chạy** |
| 1.1 | 2026-12-28 | `sdlc-qa` (cập nhật tại chỗ theo `TR-S14-001` 1.6) | Cập nhật theo `TR-S14-001` 1.6 — QA sign-off Pass phạm vi Sprint 14 (2026-12-28): baseline `origin/develop` `71fb4c78` (local `82a09249`, tree `fcd2ad9b`); 0 Critical/High mở; AC 34/34 Pass; `BUG-810..831` Verified trừ `BUG-815` Medium Open-Deferred; `BUG-832` Medium Open-Deferred (PM decision 2026-12-28); thay các ghi chú "chưa chạy/chưa tạo TR/BUG-810..820 reserved" bằng trạng thái đã thực thi r1–r5; bổ sung kết quả thực thi vào §1–§7, bảng bug + link `BUG-832`; cập nhật input version `READ-S14-001` 4.4, `TR-S14-001` 1.6; giữ lịch sử 1.0 | **Executed — QA sign-off `TR-S14-001` 1.6 Pass phạm vi Sprint 14 (2026-12-28); closure Pending** |
| 1.2 | 2026-12-28 | `sdlc-qa` (cập nhật tại chỗ theo `TR-S14-001` 1.7) | Cập nhật theo `TR-S14-001` 1.7 — QA retest vòng 6 (baseline `aaeca824`, image backend `32e393e3c814` / web `e478fb3fdb43`, token `c7c511cb9cb9192e`): `BUG-833`/`BUG-834` Verified (backend 13/13 + 8/8, API/UI Pass); phát hiện mới `BUG-838` **High** (cross-tenant global role `AR_ACCOUNTANT` mutation — live AR `scope=ALL` 200/31 task, instances/definitions 200; GitHub #203) + `BUG-839` Medium (UI inbox 403 `WORKFLOW_SCOPE_FORBIDDEN` generic/no-MINE fallback; GitHub #204); verdict **FAIL — QA không sign-off**, AC 33 Pass / 1 Fail (AC-01), API 100/102, browser 85/87, static 71/71, cache 6/6, 22 ảnh r6 unique/cross-dir overlap 0; `BUG-815`/`832` Medium + `BUG-835`/`836`/`837` Low Deferred giữ nguyên; cập nhật §1–§8, giữ lịch sử 1.0–1.1 | **Executed — QA retest r6 FAIL/không sign-off; closure BLOCKED** |
