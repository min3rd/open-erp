# TP-S14-001 — Kế Hoạch Kiểm Thử Module `crm` (Sprint 14, Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TP-S14-001` / Test Plan / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **Ready for execution after Dev handoff — chưa chạy** / `1.0` / `2026-12-22` |
| Owner / reviewer | `sdlc-qa` (thực thi sau handoff) / `sdlc-pm` (theo dõi Gate) / `sdlc-developer` cung cấp handoff; independent reviewer **Pending** |
| Input version | [READ-S14-001](../00_READING_GUIDE.md) 2.1 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 · [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1 · [DES-ARCH/DB/API/UI-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1 · [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0 · [FEAT-88](../07_items/FEAT-88_crm_module_11_inprocess.md) |
| Tr phụ trách / đầu ra | `TR-S14-001` — **một TR canonical duy nhất** (reserved, **chưa tạo**): `08_testing/01_TR-S14-001_crm_module_acceptance.md`; mọi retest cập nhật cùng file, tăng version, giữ lịch sử |
| Phạm vi | `AC-01`–`AC-34`, 10 luồng, `US-S14-01..32`, `BR-C01..C24`, `EC-01..EC-13`; backend PostgreSQL/Redis thật, API contract, UI Dual-Mode Desktop + Mobile Ionic, static cache/served==local, regression 10 module + Core settings |

> **Trạng thái trung thực:** Đây là **kế hoạch** QA sau Gate DES; **chưa chạy** bất kỳ test/QA nào, **chưa tạo TR**, chưa có code/migration/UI CRM. PM Gate DES `REV-S14-002` chỉ là **PASS có điều kiện**; independent reviewer **Pending**; không có kết quả Pass/QA Done nào ở đợt docs-only 2026-12-22.

---

## 1. Mục Tiêu & Chiến Lược Kiểm Thử

1. Xác minh module `crm` là **module thứ 11 in-process** trong Modular Monolith: `ModuleKey.CRM`, `ModuleRegistry` 11 module/157 module permission/159 tổng permission, `pu-crm` thứ 11, 41 bảng `crm_*`/149 entity/151 bảng RLS, UI `/modules/crm/main.js` + route `/apps/crm`, toggle module theo tenant (`403 MODULE_DISABLED_FOR_TENANT`). Không chấp nhận plugin runtime/container riêng, giao thức hoặc hàng đợi nội bộ, REST nội bộ hay `/api/v1/internal/*`.
2. Kiểm thử **theo luồng nghiệp vụ end-to-end** (không test chức năng rời rạc): từ Lead/Customer 360/Referral → Cơ hội/Báo giá → Đơn hàng/Kho/Công nợ → Hợp đồng/AR → RMA → Ticket/SLA/CSAT → Báo cáo/Audit/Document; nhánh direct Q1, Pre-order Q5, RMA 3 hình thức, Tenant config/role, Referral chỉ lưu thông tin.
3. Kiểm tra **dữ liệu thật**: backend JUnit 5 + RestAssured trên **PostgreSQL & Redis thật** với dữ liệu seeded/migrated (schema/DB test riêng); **cấm H2/in-memory mock DB**; frontend **không viết `.spec.ts`**, QA dùng browser thật + Dual-Mode.
4. Mọi kết quả QA ghi vào **một TR canonical duy nhất**, ảnh nghiệm thu **mới 100%** mỗi build/lượt, cross-dir md5 overlap `0`, nhúng đủ ảnh vào TR; **không Pass cho `Not Run`/`Blocked`**; không sign-off khi còn `Critical`/`High` mở.

---

## 2. Tài Khoản Test & Dữ Liệu Test (Bắt Buộc Trong TR `## 0`)

> Khi tạo `TR-S14-001`, phần **`## 0 Tài khoản test và dữ liệu test`** phải đặt ngay sau metadata, ghi rõ tenant test, tài khoản/email/username + nguồn credential (không ghi JWT/token/secret/mật khẩu DB), role/permission chính, xác nhận đăng nhập; fixture/dữ liệu seed + cách seed lại.

| Nhóm | Chuẩn bị cho QA (dự kiến) |
| :--- | :--- |
| Tenant / môi trường | Tenant test riêng trên stack SME local/QA dùng PostgreSQL 16 + Redis 7 thật (không dùng DB dùng chung/reset dữ liệu chung); hệ thống có module `crm` ACTIVE, các module phụ thuộc `catalog`, `org-structure`, `employee`, `form`, `workflow`, `document-template`, `in-app-notification`, `inventory` ACTIVE |
| Vai trò (9) | `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `BRANCH_MANAGER` (mới), `AR_ACCOUNTANT`, `CFO` (mới), `CS_STAFF`, `AUDITOR` (mới), `CRM_ADMIN`; `TENANT_OWNER`/`TENANT_ADMIN` all 63; mỗi role ít nhất 1 user test được gán role và branch/team phù hợp data scope (`OWN/TEAM/BRANCH/ALL`) |
| Dữ liệu seed | Tối thiểu: 2 tenant (để test cross-tenant RLS), 2 chi nhánh/nhiều team, nhân viên active/inactive, Lead ở các trạng thái, Customer B2B/B2C + Contact + địa chỉ, Pipeline/Stage + guardrails, Price list + SKU/UoM, Quotation versions, Sales Order các trạng thái, Contract/Milestone, Receipt/Ledger, RMA 3 method, Ticket/CSAT, Tenant settings; fixture Referral đủ 4 loại `NONE/EMPLOYEE/CUSTOMER/OTHER` + referrer inactive/archived cho fallback |
| Tài khoản QA/Secret | Credential test cung cấp qua kênh an toàn/UI đăng nhập; **không** ghi token/mật khẩu/hash/secret vào TR, ảnh hay logs; không chụp màn hình chứa token |
| Role phủ định | User thiếu permission (`SALES_REP` duyệt chiết khấu/credit override/RMA), `AUDITOR` cố ghi/duyệt, tenant khác, module `crm` bị tắt; user bị thu hồi quyền/chi nhánh để test fallback Context Continuity |

---

## 3. Ma Trận Kiểm Thử Backend / API (PostgreSQL & Redis Thật)

| Nhóm | Nội dung bắt buộc | AC | Test class dự kiến (mới/cập nhật) |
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

### 4.2. Viewport & Rule UI bắt buộc

- **Viewport matrix:** `1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844`; ghi kết quả từng viewport; `overflow = 0`, `0 console.error`, touch `>= 40px` trên mobile, safe-area; footer bảng luôn hiển thị đủ kể cả `390×844`/`911×433`; drawer footer không che field cuối; mobile filter collapse `?filters=1`, bảng ≥200px.
- **Screen header/copy/alignment:** đúng 1 `<h1>`/màn visible; 0 cặp text trùng; copy nghiệp vụ (không thuật ngữ kỹ thuật/route/permission/UUID/raw enum); filter/form control 32±1px desktop/≥40px mobile; validation 1 nơi không xô lệch layout (±1px); focus lỗi đầu.
- **URL-driven/route alias:** `/apps/crm`, `/apps/crm/`, `/apps/crm/home`, `/settings/apps/crm` (trailing slash), Customer 360 `/apps/crm/customers/:id/overview` + children; F5/Back/Forward giữ filter/sort/page/tab/drawer; hydrate `replace`, 0 push thừa, 1 request overview; không thuần cờ nội bộ.
- **Context Continuity:** key `openerp.ctx.v1.crm.<tenantId>.<userId>` ≤2048 byte; URL-first/deep link thắng; whitelist filter/sort/page/view/context (không `q`/PII/referrer name/phone/ID/giá/số lượng/serial); chip/clear; prefill an toàn; fallback sạch retry 1 lần; 0 forbidden do bộ nhớ; user/tenant khác không thấy ngữ cảnh người trước; tạo 3 bản ghi liên tiếp giảm ≥60% thao tác chọn lại.
- **Stable ID:** quét `#id` theo `DES-UI` §6.2, prefix `<crm>-<screen>-<element>[-<key>]`, 0 ID trùng/ngẫu nhiên/text selector; Referral fields/IDs có đủ; shared component dùng `inputId`/`buttonId`/`panelId`/`hostId`; admin prefix `module-admin-*`/`platform-*`/`module-screen-*`.
- **i18n/Zero-Emoji:** 100% nhãn/placeholder/tooltip/aria-label/enum/error/success qua `vi.json`/`en.json` parity; 0 emoji Unicode; 0 raw key; không `.spec.ts`; không native `fetch()`.

### 4.3. Static Cache & Pre-flight Served==Local

- **Pre-flight trước QA:** xác nhận `local dist` == bundle served: md5 `index.html`, `/modules/crm/main.js`, `/modules/crm/styles.css`, `/modules/crm/i18n/{vi,en}.json`; `styles.css?v=<build-token>` khớp meta `openerp-build-token`; đúng 1 header `Cache-Control`; `/index.html`/SPA fallback/module `/modules/**`/asset không hash `no-cache`; root asset hash `immutable`; 404 module không SPA fallback; đủ **11/11** module `main.js`; test fresh + warm/persistent + old-cache (ghi giới hạn hard-refresh 1 lần nếu có; rebuild/redeploy đúng container).
- **Regression:** khi chạm shared/route/API/CSS/i18n/module host: chạy lại bug đã `Verified` liên quan + matrix 10 module cũ (`/apps/*`, `/settings/modules`, `/platform/modules`, menu, manifest, static cache) + core settings; ghi kết quả/evidence; hồi quy reopen BUG cũ hoặc tạo BUG mới.
- **Baseline hiệu năng:** ghi thời gian tải/`DOMContentLoaded` màn CRM vào TR; không đặt ngưỡng blocking ngoài baseline SME nếu Owner chưa chốt.

---

## 5. Bằng Chứng, Quản Lý Bug & Tiêu Chí Vào/Ra

| Hạng mục | Quy định bắt buộc |
| :--- | :--- |
| TR canonical | **Một** `TR-S14-001` duy nhất (`08_testing/01_TR-S14-001_crm_module_acceptance.md`); mọi lượt chạy/retest cập nhật cùng file, tăng version, giữ lịch sử; không tạo TR thứ hai |
| Evidence ảnh | Ảnh nghiệm thu **mới 100%** mỗi build/lượt; cross-dir md5 overlap = **0**; nhúng đủ ảnh trong TR (không tách rời); 0 ảnh cũ sửa; 0 secret/token/PII trong ảnh; đặt trong `08_testing/evidence/<lượt>/` (không ghi đè bằng chứng cũ) |
| Nội dung TR | Metadata + baseline commit/build; `## 0 Tài khoản test và dữ liệu test`; kết quả `AC-01..AC-34`; 10 flow actual/expected; viewport/static cache/backend/regression; Not Run/Blocked kèm lý do; verdict Pass/Fail; không Pass khống |
| Bug | File riêng `BUG-810..820` (reserved, chưa dùng) theo mẫu item; severity `Critical`/`High`/`Medium`/`Low`; owner `sdlc-developer`; retest cập nhật TR/evidence mới; không đóng bug khi chưa retest |
| Tiêu chí vào QA | Dev handoff `00_HANDOFF-S14-DEV.md` đầy đủ; build/commit baseline; test backend CRM + regression đã chạy thật (ghi rõ lệnh/kết quả); 3 bộ docs cập nhật; không còn blocker dependency contract (TASK-806/807) hoặc đã fail-closed có kiểm chứng |
| Tiêu chí Pass QA | `AC-01..AC-34` Pass/Not Run hợp lệ có lý do; **0 Critical/High mở**; defect Medium/Low có owner/đích backlog rõ; 0 `console.error`/overflow/touch <40px; evidence đủ rule; QA không ký thay Owner/khách hàng; PM Gate DoD/closure riêng |
| Không đạt | Còn Critical/High mở; Not Run/Blocked ở luồng P0; evidence thiếu/cũ/trùng md5/không nhúng; served != local; `.spec.ts`/H2/mock DB; tự ý sửa rule/scope hoặc Pass khống → QA Fail/Blocked, ghi rõ trong TR |

---

## 6. Truy Vết Test Case Dự Kiến

| TC | AC / phạm vi | Nguồn thiết kế |
| :--- | :--- | :--- |
| `TC-S14-001`–`TC-S14-020` | AC-01..AC-20, 10 luồng, backend/API/dual-mode | [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) §1, §4 |
| `TC-S14-021`–`TC-S14-033` | AC-21..AC-33 (SoD/audit, form, document, NFR UI/context/ID/cache) | `TRACE-S14-001` §1, §4 |
| `TC-S14-034` | AC-34 Referral (4 loại, scope/self-ref/audit/fallback/không hoa hồng) | `TRACE-S14-001` §1; `DES-API` §1.4–§1.5, §5.2–§5.3; `DES-UI` §4.4, §4.5, §6.2 |

---

## 7. Trạng Thái & Việc Tiếp Theo

- **Hiện tại:** TP 1.0 Ready for execution; **chưa chạy test/QA nào**, **chưa tạo TR**, chưa có code/migration/UI CRM. `TR-S14-001` reserved; `BUG-810..820` reserved.
- **Điều kiện bắt đầu:** PM có chỉ thị triển khai + Dev hoàn tất `TASK-804..812` + handoff `00_HANDOFF-S14-DEV.md`; PM giao work order QA `TASK-813`.
- **Sau QA:** QA cập nhật TP nếu cần, tạo/cập nhật duy nhất `TR-S14-001`, bug riêng; PM kiểm Gate DoD/closure; Owner acceptance + independent reviewer vẫn **Pending** cho tới khi có xác nhận thật.

---

## 8. Liên Kết

- [READ-S14-001](../00_READING_GUIDE.md) · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 · [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1
- [DES-UI-S14-001](../06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) · [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) · [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) · [FEAT-88](../07_items/FEAT-88_crm_module_11_inprocess.md) · [TASK-813](../07_items/TASK-813_crm_qa_dual_mode_tr_canonical.md)
- [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2.6 · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §1–§13

## 9. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` (soạn kế hoạch QA sau Gate DES) | Tạo TP cho AC-01..AC-34, backend/API PostgreSQL/Redis thật, Dual-Mode viewport, static cache/served==local, evidence/regression/bug; chưa chạy, chưa tạo TR | **Ready for execution after Dev handoff — chưa chạy** |
