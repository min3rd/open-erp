# DES-UI-S14-001 — Thiết Kế Giao Diện Module `crm` (Route, Data View, Stable ID, Context Continuity, Static Cache)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S14-001 / Thiết kế UI & Build/Route / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22); đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2 (QA Pass) 2026-12-23 — không tạo approval mới / `1.2` / `2026-12-23` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập). Bản 1.2 chỉ đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2, giữ nguyên Gate DES `REV-S14-002` 1.0 và không tạo approval mới |
| Đầu vào | [CONF-S14-001](../../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0; [ANL-S14-001](../../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 §6; [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1; [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) 1.1; [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.2; [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) 1.2; [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.2; [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) 1.3; [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) §1–§13; [agent_qa.md](../../../../../.agents/rules/agent_qa.md) §2.6; source `src/frontend/shared/module-host/*`, `src/frontend/shared/components/*`, `src/frontend/web/src/app/app.routes.ts`, `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts`, `scripts/build-web-sme.mjs`, `deployments/` nginx config, `plugins/crm/web/src/app/{crm-plugin-shell.component.ts,core/crm-api.service.ts,components/crm-data-view.component.ts,components/crm-doc-output-drawer.component.ts}`, `plugins/crm/web/src/styles.css` |
| Đọc trước / đọc tiếp | Đọc trước: [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) → [DES-ARCH-S14-001](../architecture/01_DES-ARCH-S14-001_crm_module_architecture.md). Đọc tiếp: [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Thiết kế route/alias, URL state, screen list, shared components, chuẩn đo được §7.2–§13, Context Continuity, stable ID, static cache/served==local, viewport matrix & QA |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Bổ sung Referral UI (field điều kiện form Lead/Customer, hiển thị tên + mã/fallback snapshot trên Customer 360/table, filter `referrer_type`, stable ID, i18n/Zero-Emoji, không khu vực hoa hồng); bỏ nhãn Pending; PM Gate DES PASS có điều kiện, independent reviewer Pending |
| 1.2 | 2026-12-23 | `sdlc-architect` | **Đồng bộ thiết kế với triển khai thực tế + `TR-S14-001` 1.2 (QA Pass)** — không tạo approval mới: thêm §2.4 deviation route `DEV-S14-ROUTE-01` (Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; root/alias hydrate `/home` replace; Settings `/settings/apps/crm/settings` + alias `/apps/crm/settings`; **không phải thiết kế đích**, không sửa Core, owner Architect/Core guard backlog); thêm §4.7 đồng bộ fix UI (`BUG-822`/`823` data-view compact/mobile, `BUG-825` doc-output không lộ raw UUID, `BUG-811` form schema `CRM_*`, `BUG-820` AR bucket labels/ID, `BUG-819` banner accent, tải tài liệu blob + `Authorization`); thêm §8.3 kết quả kiểm chứng thực tế (flows 84/84, viewport 169/169, routes 38/38, ID scan 9076 ID, static 58/58, 83 ảnh mới); giữ 1.0/1.1 lịch sử |

> **Trạng thái 1.2:** nội dung §1–§8.2 giữ nguyên **thiết kế nền** của bản 1.1 (mọi route/ID/i18n/tiêu chí là thiết kế đích); hành vi đã triển khai thực tế, deviation và kết quả kiểm chứng được đồng bộ tại **§2.4**, **§4.7**, **§8.3** theo `TR-S14-001` 1.2 (QA Pass). Gate DES `REV-S14-002` 1.0 giữ nguyên; không tạo approval mới; Owner acceptance vẫn "Chưa nghiệm thu".

---

## 1. Bất Biến UI Bắt Buộc

- **Một web dist same-origin**: module `crm` build thành `/modules/crm/main.js`, `/modules/crm/styles.css`, `/modules/crm/i18n/{vi,en}.json`; route `/apps/crm/...`; manifest `GET /api/v1/modules/ui-manifest` (nguồn `ModuleRegistry`, lọc module `ACTIVE` + permission).
- **Route-driven state**: mọi tab/filter/search/sort/page/size/column/drawer/stepper/master-detail/view mode lên URL; F5/Back/Forward/deep link khôi phục đúng; **cấm** giữ thuần `signal()` cục bộ.
- **Anti-modal**: dùng Nested Routes (Customer 360), Split-View và Stacked Drawers (`?drawer=...`); **không** modal popup che màn hình.
- **Shared components**: dùng `@shared/components/*` (`app-page-header`, `app-filter-toolbar`, `app-filter-field`, `app-filter-strip`, `app-form-grid`, `app-form-field`, `app-form-section`, `app-input-group`, `app-form-actions`, `app-info-tooltip`, `app-table`, `app-drawer`, `app-tab-strip`, `app-sharp-button/input/select/textarea/toggle`, `app-date-field`, `app-month-field`, `app-catalog-picker`, `app-context-menu`, `app-pagination`, `app-skeleton`) và `@shared/enums` (`ColorVariant`, `SizeVariant`, `ShapeVariant`); không cài thư viện UI ngoài; angular component tách `.html` riêng, không inline template.
- **100% i18n**: mọi nhãn/placeholder/tooltip/`aria-label`/trạng thái enum/chuỗi nội suy (`params`) qua `vi.json`/`en.json` (parity 100%); **Zero-Emoji** (icon SVG/IconComponent độc lập); 100% component tách `.html`.
- **High Density & Sharp**: font `text-xs` (12px)/`text-sm` (13px); spacing `p-1`, `p-1.5`, `p-2`, `gap-1`, `space-y-1.5`; mặc định `rounded-none`/`rounded-sm`; viền `border-neutral-200 dark:border-neutral-800`; cấm `rounded-xl`/`rounded-full`.
- **Data View chuẩn ERP**: bảng `@shared` cố định Header/Footer, chỉ cuộn content; mặc định 100 hàng/trang (`20/50/100/200`, UI gửi `size` tường minh); ẩn/hiện + đổi thứ tự cột; lọc/sắp xếp; **Context Menu chuột phải** đầy đủ chức năng theo quyền; fallback Mobile `>= 40px`.
- **Stable ID**: mọi phần tử tương tác/dữ liệu có `id` ổn định, duy nhất, ASCII `kebab-case` theo `<crm>-<screen>-<element>[-<key>]`; shared component nhận `hostId`/`titleId`/`inputId`/`buttonId`/`panelId` (cấm input tên `id`).
- **Served == local / static cache**: `/index.html` + SPA fallback/deep link `no-cache`; asset hash `public, max-age=31536000, immutable`; `/modules/**` + asset không hash `no-cache`; `styles.css?v=<build-token>` khớp meta `openerp-build-token`; đúng 1 header `Cache-Control`; 404 module không SPA fallback; sau triển khai CRM đủ **11/11** module `main.js`.
- **Không `.spec.ts`**, không native `fetch()` (dùng `HttpClient`/`ApiService` của `@shared`), không hardcode text, không emoji trong chuỗi i18n/template.

---

## 2. Route Map & Alias Matrix

### 2.1. Bảng route canonical

| Screen | Canonical route | Child/query state | Ghi chú |
| :--- | :--- | :--- | :--- |
| CRM Home / Overview | `/apps/crm/home` | query `?branch=&pipeline=` | Entry mặc định của module |
| Leads | `/apps/crm/leads` | `?status=&owner=&branch=&q=&page=&size=&sort=&direction=&columns=&drawer=lead&id=` | `?drawer=lead-new` tạo mới? Dùng `drawer=lead` + `id` rỗng/new; chi tiết ở §2.3 |
| Customers | `/apps/crm/customers` | `?customer_type=&status=&owner=&branch=&q=&page=&size=&sort=&direction=&columns=&drawer=account&id=` | Danh sách Account |
| Customer 360 | `/apps/crm/customers/:id/overview` | **Child routes**: `/orders`, `/debt`, `/tickets`, `/contacts`, `/activities` (tùy chọn query `?page=&size=&sort=&direction=&filters=1`) | Canonical detail; **không** dùng `/crm/...` cũ; tab là child route |
| Opportunities | `/apps/crm/opportunities` | `?view=kanban\|table&pipelineId=&stage=&owner=&branch=&q=&page=&size=&sort=&direction=&columns=&drawer=opportunity&id=` | `view` mặc định `table`? Đề xuất `kanban` nếu pipeline có; URL luôn ghi tường minh khi người dùng đổi |
| Price Lists | `/apps/crm/price-lists` | `?applies_to=&active=&q=&page=&size=&sort=&direction=&drawer=price-list&id=` | Quản lý bảng giá & dòng giá |
| Quotations | `/apps/crm/quotations` | `?status=&account=&owner=&branch=&q=&page=&size=&sort=&direction=&columns=&drawer=quotation&id=&tab=&subDrawer=` | `subDrawer=doc-output` / `credit-check`/`approval`; `tab=lines\|versions\|approval\|audit` |
| Sales Orders | `/apps/crm/orders` | `?status=&account=&owner=&branch=&q=&page=&size=&sort=&direction=&columns=&drawer=order&id=&tab=` | `tab=lines\|deliveries\|reservations\|approval\|audit` |
| Contracts | `/apps/crm/contracts` | `?status=&account=&owner=&branch=&q=&page=&size=&sort=&direction=&columns=&drawer=contract&id=&tab=` | `tab=info\|milestones\|orders\|audit` |
| Receivables / AR Aging | `/apps/crm/receivables` | `?agingBucket=&account=&branch=&asOf=&page=&size=&sort=&direction=&columns=&drawer=receipt&id=` | Tab chuyển giữa Tổng hợp tuổi nợ và Sổ công nợ (query `?tab=aging\|ledger`, mặc định `aging`) |
| Sales Returns (RMA) | `/apps/crm/returns` | `?status=&account=&method=&q=&page=&size=&sort=&direction=&columns=&drawer=rma&id=&tab=` | `tab=info\|lines\|settlements\|audit` |
| Tickets | `/apps/crm/tickets` | `?status=&priority=&slaStatus=&assignee=&branch=&q=&page=&size=&sort=&direction=&columns=&drawer=ticket&id=&tab=` | `tab=info\|sla\|csat\|audit` |
| Activities / Tasks | `/apps/crm/activities` | `?tab=activities\|tasks&activityType=&entityType=&assignee=&from=&to=&q=&page=&size=&sort=&direction=&columns=&drawer=activity&id=` | `tab` mặc định `activities`; `drawer=task&id=` cho task |
| Reports | `/apps/crm/reports` | `?tab=lead-funnel\|forecast\|win-loss\|sales-performance\|receivables-aging\|csat\|tickets-sla&from=&to=&branch=&owner=&pipelineId=&agingBucket=` | `app-tab-strip`; export gọi API |
| Settings (tenant) | `/settings/apps/crm` | `?section=general\|lead-routing\|duplicate\|sla\|workflow&filters=1` | Desktop-only; mobile replace về `/apps/crm/home` |
| Audit & Lineage drawer | Mở trên màn hiện tại: `?drawer=audit&entity=<type>&id=<id>&auditTab=approval\|diff\|lineage` | Stacked drawer; giữ query khác | `app-drawer`, `app-tab-strip` |
| Document output/email drawer | `?drawer=doc-output&entity=<type>&id=<id>&templateId=&format=pdf\|docx\|xlsx` | Stacked drawer | `app-drawer`, `app-form-*` |

### 2.2. Alias matrix (chính xác)

| Entry URL | Xử lý | History | Request | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| `/apps/crm` | Redirect `replaceUrl` → `/apps/crm/home` (giữ query hợp lệ nếu có) | 0 push thừa; +1 history khi vào từ trang khác; Back về trang trước | Đúng **1** `GET /api/v1/crm/overview` (scoped) | `crm-home-root`, 1 `<h1>` |
| `/apps/crm/` (trailing slash) | Chuẩn hóa bằng `replaceUrl` → `/apps/crm/home` | 0 push thừa | 1 request overview | Không kẹt vòng redirect |
| `/apps/crm/home` | Canonical; nếu có trailing slash `/apps/crm/home/` → `replaceUrl` bỏ slash | Ổn định; F5 giữ | 1 request overview | `crm-home-root` |
| `/apps/crm/home/` | `replaceUrl` → `/apps/crm/home` | 0 push thừa | 1 request overview | Ổn định |
| `/settings/apps/crm` | Canonical màn Settings CRM (desktop) | +1 khi vào; F5 giữ | 1 `GET /api/v1/crm/settings` (scoped) | `crm-settings-root` |
| `/settings/apps/crm/` | `replaceUrl` → `/settings/apps/crm` | 0 push thừa | 1 request settings | `crm-settings-root` |
| `/apps/crm/settings` | Alias `replaceUrl` → `/settings/apps/crm` | 0 push thừa | 1 request settings | `crm-settings-root` |
| `/apps/crm/leads` ... child | Canonical child; trailing slash `replaceUrl` bỏ slash | Ổn định | 1 request list scoped | Screen tương ứng |
| `/apps/crm/customers/:id/overview` | Child route canonical; nếu không có `:id` hoặc `:id` không tồn tại/quyền → 404/forbidden state | F5/Back đúng | 1 request overview + child data theo tab | `crm-customer-detail-root` |
| Route không nằm trong menu (ví dụ deep link child/drawer) | Vẫn xử lý bình thường | Đúng | Đúng request scoped | Không redirect về home |
| Module `crm` tắt | Manifest không có screen; route hiển thị `module-screen-disabled`; không gọi API nghiệp vụ | — | 0 request dữ liệu | Không console.error |

- **Customer 360**: mặc định vào `/apps/crm/customers/:id/overview`; tab con là child route `/orders`, `/debt`, `/tickets`, `/contacts`, `/activities` — **không** dùng `?tab=` cho tab chính để giữ nested route (có thể hỗ trợ query phụ cho filter/pagination). Không dùng route cũ `/crm/...`.
- **Route alias không tạo vòng redirect:** dùng guard so sánh URL đích; mọi thay đổi chỉ `replaceUrl`; Back về trang trước đúng; đúng 1 request overview/dữ liệu scoped cho mỗi lần vào.

### 2.3. Query param state contract

| Param | Giá trị | Áp dụng | Hành vi |
| :--- | :--- | :--- | :--- |
| `view` | `table`, `kanban` | Opportunities (và màn hỗ trợ) | Đổi view cập nhật URL `merge`; F5 giữ view; query-only không reload/remount |
| `filters` | `1` (mở filter mobile) / vắng (thu gọn) | Mọi màn có filter toolbar | Mobile mặc định thu gọn; toggle có ID ổn định; URL `?filters=1`; khi mở vẫn ≥40px, overflow 0, bảng ≥200px |
| `q` | chuỗi tìm kiếm (không lưu Context Continuity) | List screens | Debounce; sync URL; không log PII |
| Filter keys | `status`, `owner`, `branch`, `source`, `pipelineId`, `stage`, `agingBucket`, `priority`, `slaStatus`, `assignee`, `customer_type`, `method`, `from`, `to`, `tab`, `section`, `subDrawer`, `auditTab`, `entity`, `id`, `templateId`, `format`, `step` | Theo screen | Enum sai → 400 từ API; UI hiển thị lỗi i18n; URL giữ giá trị để người dùng sửa |
| `sort` + `direction` | `sort=<field>&direction=asc\|desc` | List tables | Click header xoay vòng `NONE → ASC → DESC`; map đúng allowlist API |
| `page` / `size` | `page` 0-based; `size` ∈ `20/50/100/200` (mặc định `100`, gửi tường minh) | List tables | Đổi size reset page về 0; URL giữ; F5/Back đúng |
| `columns` | danh sách cột ẩn/hiện + thứ tự (ví dụ `columns=c1,c2,...`; hoặc mã hóa trong query) | List tables | Lưu preference an toàn; đồng bộ URL; nút Khôi phục mặc định; không lưu dữ liệu nhạy cảm |
| `drawer` + `id` + `entity` + `tab/subDrawer/auditTab` | `?drawer=lead&id=<id>&tab=...` | Drawer/stacked drawer | Mở/đóng bằng URL; `Esc` đóng; F5 giữ drawer; không dùng modal |
| `step` | `1..n` | Drawer/stepper (nếu có) | Đồng bộ URL; Back/Forward đúng |
| `selected_id` | ID bản ghi đang chọn | Master-detail/split-view (nếu dùng) | Đồng bộ URL; không giữ signal-only |

- Quy tắc chung: mọi click/đổi trạng thái dùng `router.navigate([], { queryParams: {...}, queryParamsHandling: 'merge', replaceUrl: ... })`; không reload/remount khi chỉ đổi query; component đọc `ActivatedRoute` snapshot/observable để khôi phục; **cấm** lưu tab/filter/pagination/drawer thuần trong `signal()` cục bộ.
- Trạng thái rỗng/lỗi/loading: mọi màn có `empty`/`loading`/`error` state với ID ổn định (xem §8); lỗi quyền 403 hiển thị `forbidden` state; module tắt hiển thị `module-screen-disabled`.

### 2.4. Deviation route thực tế — `DEV-S14-ROUTE-01` (1.2)

> **Đây là deviation so với thiết kế đích §2.2, không phải thiết kế đích.** Bản 1.2 ghi nhận đúng hành vi đã triển khai của Core + module host theo `TR-S14-001` 1.2; **không sửa Core** trong Sprint 14; owner Architect/Core guard; đích backlog.

| Hạng mục | Hành vi thực tế đã triển khai (`TR-S14-001` 1.2) |
| :--- | :--- |
| Core guard | `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts` (`legacyModuleRedirectGuard`) rewrite `/apps/crm*` → `/settings/apps/crm*` (giữ query/child path) |
| Root / alias | `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` hydrate `/home` bằng `replaceUrl` → `/settings/apps/crm/home`; QA: `overview=1`, `push=0`, không loop, `replace=2` |
| Settings | Màn Settings thực tế tại `/settings/apps/crm/settings`; alias `/apps/crm/settings` → `/settings/apps/crm/settings` (`replace=1`, `overview=0`) |
| Khác §2.2 | §2.2 (thiết kế đích 1.1) ghi `/settings/apps/crm` = Settings và `/apps/crm` → `/apps/crm/home`; thực tế dùng prefix `/settings/apps/crm/*` cho mọi màn CRM (do Core guard + settings layout) |
| Phạm vi ảnh hưởng | Không sửa `src/frontend/web/src/app/**` (Core) trong Sprint 14; giữ `DEV-S14-ROUTE-01`; owner Architect/Core guard (backlog); QA AC-31 Pass với hành vi thực tế |

---

## 3. Danh Sách Màn Hình & Shared Components

| # | Màn hình | Route | Root ID | Title key (`<h1>`) | Info/subtitle | Shared components chính | Desktop | Mobile `390×844` |
| :---: | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | CRM Home | `/apps/crm/home` | `crm-home-root` | `crm.home.title` | 1 info tooltip `crm.home.info` | `app-page-header`, `app-info-tooltip`, `app-sharp-*`, `app-skeleton` | KPI + quick actions + danh sách việc cần làm | KPI gọn, quick actions lớn ≥40px, 1 cột |
| 2 | Leads | `/apps/crm/leads` | `crm-lead-list-root` | `crm.lead.list.title` | info `crm.lead.list.info` | `app-page-header`, `app-filter-toolbar`, `app-filter-field`, `app-filter-strip`, `app-table`, `app-context-menu`, `app-drawer`, `app-pagination`, `app-sharp-*`, `app-catalog-picker` | Bảng mặc định 100/trang, context menu chuột phải, drawer lead | Bảng/card cuộn trong, filter collapse `?filters=1`, menu hành động ≥40px |
| 3 | Customers | `/apps/crm/customers` | `crm-customer-list-root` | `crm.customer.list.title` | info `crm.customer.list.info` | Như Leads + `app-tab-strip` (nếu cần view B2B/B2C) | Bảng + context menu mở Customer 360/Tạo cơ hội/Báo giá/Đơn/Thu tiền/Ticket | Danh sách khách + quick call/note ≥40px |
| 4 | Customer 360 | `/apps/crm/customers/:id/overview` + children | `crm-customer-detail-root` | `crm.customer.detail.title` | info `crm.customer.detail.info` (không subtitle nếu đã có tooltip) | `app-page-header`, `app-tab-strip` (tab là child route), `app-table`, `app-drawer`, `app-form-grid`, `app-form-field` | Nested tabs `overview/orders/debt/tickets/contacts/activities`; split-view | Tra cứu rút gọn, gọi nhanh, check-in ghi chú; tab cuộn ngang trong vùng |
| 5 | Opportunities | `/apps/crm/opportunities` | `crm-opportunity-list-root` | `crm.opportunity.list.title` | info `crm.opportunity.list.info` | `app-page-header`, `app-filter-toolbar`, `app-table` (table mode), `app-sharp-*`/`app-info-tooltip` (Kanban), `app-context-menu`, `app-drawer` | Kanban kéo thả + sticky table; guardrails mở drawer bổ sung | Danh sách thẻ cơ hội, đổi stage/ghi chú ≥40px |
| 6 | Price Lists | `/apps/crm/price-lists` | `crm-price-list-root` | `crm.price_list.list.title` | info `crm.price_list.list.info` | `app-page-header`, `app-filter-toolbar`, `app-table`, `app-drawer`, `app-form-grid` | Bảng bảng giá + drawer items | Danh sách + xem dòng giá; không cấu hình phức tạp |
| 7 | Quotations | `/apps/crm/quotations` | `crm-quotation-list-root` | `crm.quotation.list.title` | info `crm.quotation.list.info` | `app-page-header`, `app-filter-toolbar`, `app-table`, `app-drawer` stacked, `app-tab-strip`, `app-form-grid`, `app-form-field`, `app-input-group`, `app-sharp-*`, `app-info-tooltip` | Bảng + drawer versioned lines/approval; stacked `doc-output`/audit | Xem trạng thái, lập báo giá nháp, kiểm tồn, gửi duyệt (≥40px) |
| 8 | Sales Orders | `/apps/crm/orders` | `crm-order-list-root` | `crm.order.list.title` | info `crm.order.list.info` | Như Quotations + `app-drawer` (credit check, delivery progress, reservations) | Bảng + drawer chi tiết; confirm/cancel/close remaining; credit check | Xem trạng thái đơn, theo dõi giao hàng, pre-order status |
| 9 | Contracts | `/apps/crm/contracts` | `crm-contract-list-root` | `crm.contract.list.title` | info `crm.contract.list.info` | `app-page-header`, `app-filter-toolbar`, `app-table`, `app-drawer`, `app-tab-strip`, `app-form-grid` | Hợp đồng + milestones + liên kết đơn | Xem cảnh báo gia hạn; không cấu hình |
| 10 | Receivables / AR Aging | `/apps/crm/receivables` | `crm-receivable-list-root` | `crm.receivable.list.title` | info `crm.receivable.list.info` | `app-page-header`, `app-tab-strip` (aging/ledger), `app-filter-toolbar`, `app-table`, `app-drawer`, `app-sharp-*` | 5 rổ tuổi nợ, ledger append-only, export | Xem công nợ tới/quá hạn, lọc rổ tuổi nợ |
| 11 | Sales Returns (RMA) | `/apps/crm/returns` | `crm-rma-list-root` | `crm.rma.list.title` | info `crm.rma.list.info` | `app-page-header`, `app-filter-toolbar`, `app-table`, `app-drawer`, `app-form-grid`, `app-form-field`, `app-input-group` | Tạo RMA từ đơn đã giao, biến thể 3 hình thức, trạng thái chờ kho | Tạo/xem RMA, đính kèm ảnh (nếu form động), ≥40px |
| 12 | Tickets | `/apps/crm/tickets` | `crm-ticket-list-root` | `crm.ticket.list.title` | info `crm.ticket.list.info` | `app-page-header`, `app-filter-toolbar`, `app-table`, `app-drawer`, `app-tab-strip` (sla/csat), `app-form-grid` | Danh sách + drawer SLA timeline/CSAT; đóng ticket | Danh sách ticket được giao, cập nhật/đính kèm ảnh, xem CSAT |
| 13 | Activities / Tasks | `/apps/crm/activities` | `crm-activity-list-root` | `crm.activity.list.title` | info `crm.activity.list.info` | `app-page-header`, `app-tab-strip` (`activities/tasks`), `app-filter-toolbar`, `app-table`, `app-drawer` | Timeline + task list; filter; context menu | Danh sách hoạt động/task, check-in nhanh |
| 14 | Reports | `/apps/crm/reports` | `crm-report-root` | `crm.report.title` | info `crm.report.info` | `app-page-header`, `app-tab-strip`, `app-filter-toolbar`, `app-table` (bảng chi tiết), `app-sharp-*` | 7 tab báo cáo + export | KPI cá nhân theo quyền; không cấu hình |
| 15 | Settings (tenant) | `/settings/apps/crm` | `crm-settings-root` | `crm.settings.title` | info `crm.settings.info` | `app-page-header`, `app-form-section`, `app-form-grid`, `app-form-field`, `app-table`, `app-drawer`, `app-form-actions` | Cấu hình tenant (lead routing, duplicate, SLA, workflow map, preorder, CSAT) | Desktop-only; mobile `replaceUrl` `/apps/crm/home` |
| 16 | Audit & Lineage drawer | `?drawer=audit` trên màn | `crm-audit-drawer-root` | `crm.audit.drawer.title` (`<h2>` của drawer) | info `crm.audit.drawer.info` | `app-drawer`, `app-tab-strip`, `app-table`, `app-info-tooltip` | 3 tab approval/diff/lineage, export | Stacked drawer trọn viewport, tab/touch ≥40px |
| 17 | Document output/email drawer | `?drawer=doc-output` | `crm-doc-output-drawer-root` | `crm.doc_output.drawer.title` (`<h2>`) | info `crm.doc_output.drawer.info` | `app-drawer`, `app-form-grid`, `app-form-field`, `app-sharp-select`, `app-input-group`, `app-form-actions`, `app-info-tooltip` | Chọn mẫu/định dạng, preview/tải, gửi email | Drawer trọn viewport; touch ≥40px; không đưa token vào URL |

### 3.1. Mapping shared component ↔ trách nhiệm

| Shared component | Dùng ở | Input ID bắt buộc | Ghi chú |
| :--- | :--- | :--- | :--- |
| `app-page-header` | Mọi màn cấp trang | `hostId`, `titleId` (forward `<h1>`), `subtitleId?`, `infoTooltipId?`; slot `[page-header-actions]` | Không input `id`; không lặp title/subtitle; actions giữ projection |
| `app-filter-toolbar` | Màn danh sách | `hostId`, `ariaLabelKey`; slot `[filter-actions]` | Responsive 1/2/3/4 cột; control 32±1 desktop/≥40 mobile |
| `app-filter-field` | Trường lọc | `hostId`/`inputId` cho control con | Label row 16px + control row + dòng lỗi 18px |
| `app-filter-strip` | Chip lọc nhanh | `hostId` | 1 dòng, không tràn |
| `app-form-grid` / `app-form-section` / `app-form-field` | Drawer/form/settings | `hostId`/`sectionId`/`inputId` | Giải phẫu field thống nhất; lỗi 1 nơi; không xô lệch |
| `app-input-group` | Field + nút inline (ví dụ chọn khách + tạo mới) | `hostId`, `inputId`, `buttonId` | Desktop cùng hàng lệch ≤1px; mobile xếp dọc full-width ≥40px |
| `app-form-actions` | Footer form/drawer | `hostId`, `buttonId` từng nút | Không nền/viền/padding; thứ tự phụ trước chính |
| `app-info-tooltip` | Info/help nghiệp vụ | `hostId`/`tooltipId` | 1 câu nghiệp vụ ≤140 ký tự; không copy kỹ thuật |
| `app-table` | Mọi bảng danh sách | `hostId`, `tableId`; cột dùng `columnId`; row ID ghép `<key>` | Sticky header/footer, chỉ cuộn body; context menu; hiển thị 100 mặc định |
| `app-drawer` | Drawer/stacked drawer | `panelId`, `hostId`/`idPrefix` (stacked) | Footer `[drawer-footer]` không thêm `bg-*`/`border-t`/`p-*`; mobile trọn viewport; `Esc` đóng |
| `app-tab-strip` | Tab nội màn/drawer | `hostId`, `tabIdPrefix` | `role=tab`/`aria-selected`; route/query-driven |
| `app-sharp-button/input/select/textarea/toggle` | Control chuẩn | `inputId`/`buttonId` | Forward đúng 1 phần tử native; thiếu ID là lỗi dev |
| `app-sharp-*` + `ColorVariant`/`SizeVariant`/`ShapeVariant` | Trạng thái, badge, nút | `hostId`/`buttonId` | Không enum variant riêng; Zero-Emoji |
| `app-context-menu` | Chuột phải bảng | `hostId`, item `menuItemId` | Đóng `Esc`/click ngoài; không tràn viewport; mobile fallback ≥40px |
| `app-pagination` | Footer bảng | `hostId`, `pageSizeId`, `nextId`, `prevId` | Luôn hiển thị đủ; `size` tường minh |
| `app-skeleton` | Loading state | `hostId` | Không layout shift lớn; ID ổn định |

---

## 4. Chuẩn UI `<h1>`, Copy, Filter/Toolbar, Form/Drawer

### 4.1. Screen Header (Theo rule §9)

- Mỗi màn cấp trang (không tính drawer) có **đúng 1 `<h1>` visible**; dùng `app-page-header`; `titleId` forward xuống `<h1>`; drawer dùng `<h2>` của `app-drawer` (không tính `<h1>`).
- Tối đa 1 subtitle **hoặc** 1 info tooltip; không đồng thời trùng mục đích; subtitle 1 dòng (`height <= lineHeight + 2px`), có `title` nếu truncate.
- **0 cặp text trùng** sau normalize (`trim`, lowercase, bỏ dấu câu cuối) giữa `<h1>`, subtitle, workspace-label, breadcrumb, section-bar, tab active; bỏ breadcrumb/workspace-label không thêm ngữ cảnh; bỏ section-bar lặp.
- `h1` high-density `text-sm font-semibold uppercase tracking-wider leading-5`; subtitle `text-[11px] leading-4 text-muted truncate`; header action buttons `app-sharp-button size="sm" shape="sharp"` cao `h-8` desktop / ≥40px mobile; giữ `[page-header-actions]` tĩnh, không ẩn nhầm; khi drawer mở dùng `hideActions()`/tương đương tránh ID/hành động trùng.
- Navigation phân tầng: `app-tab-strip`/`app-section-nav` `role=tab`, `aria-selected`, `aria-current`, route-driven; active rõ không chỉ bằng màu; mobile menu ẩn mặc định, mở off-canvas/drawer ≥40px, không đẩy nội dung xuống dưới.

### 4.2. Information Copy (Theo rule §10)

- Chỉ nội dung nghiệp vụ người dùng cuối (ý nghĩa trường/màn, điều kiện nghiệp vụ, hệ quả thao tác, bước tiếp theo); 1 câu, khuyến nghị ≤140 ký tự; không đoạn văn, không lặp label, không mô tả quy tắc giao diện.
- **Cấm** trong label/placeholder/hint/tooltip/`title`/`aria-label`/subtitle/error/toast: thuật ngữ kỹ thuật/kiến trúc/lập trình/danh sách từ cấm `ui_ux_standards.md` §10.3 (route, permission key `crm:*`, UUID/GUID, JSON/XML, stack trace, raw enum, tên bảng/cột, endpoint/API/REST, DB/Redis/backup/migration, component/state/scroll/DOM/CSS/viewport, test/QA/seed, "header/footer cố định", "chỉ cuộn phần dữ liệu").
- Lỗi map qua i18n theo `code`; không hiển thị mã lỗi kỹ thuật/đường dẫn/UUID trong copy.
- Ví dụ copy đạt:
  - Tooltip hạn mức công nợ: "Số dư nợ tối đa khách hàng được phép sử dụng trước khi cần duyệt ngoại lệ."
  - Tooltip Pre-order: "Đơn được xác nhận trước khi có hàng; chưa giữ tồn kho đến khi hàng về."
  - Hint `restocking_fee`: "Khoản khấu trừ khi nhận lại hàng không nguyên vẹn."
  - Empty state Leads: "Chưa có khách hàng tiềm năng nào trong phạm vi bạn xem."
  - Error hết hàng: "Kho không đủ hàng để giữ cho đơn này. Hãy chọn kho khác hoặc xem tồn kho gợi ý."
  - Tooltip Referral: "Người giới thiệu được lưu để tham khảo trên hồ sơ khách hàng; không tự động tính hoa hồng."
  - Error Referral: "Thông tin người giới thiệu chưa hợp lệ. Kiểm tra loại người giới thiệu và thông tin bắt buộc."
  - Fallback Referral: "Không còn hiệu lực" (khi nhân viên/khách giới thiệu đã ngừng hoạt động; vẫn hiển thị tên snapshot).
- 100% key `vi`/`en` parity; `npm run i18n:check`/`--strict` pass; 0 raw key/giá trị rỗng.

### 4.3. Filter/Toolbar (Theo rule §11)

- Bắt buộc `app-filter-toolbar`, `app-filter-field`, `app-filter-strip`, control `app-sharp-input/select`, `app-date-field`, `app-month-field`, `app-catalog-picker`, `app-sharp-toggle`; cấm `<input>`/`<select>` native hoặc label tự chế.
- Desktop `>=640px`: control cao `h-8` = **32px (±1px)**; label row `h-4` = 16px; gap label-control `gap-1` = 4px; dòng thông điệp `h-[18px]`; tổng field 74px (±1px) khi không lỗi; gap field–field và field–actions `gap-1.5` = 6px (±1px); field `min-w-0`.
- Mobile `<640px`: control/button/icon-button vùng chạm **≥ 40×40px** (`h-10`/`min-h-10`), 1 cột gọn; gap 6px ±1px.
- Thứ tự: label row trên → control row → dòng lỗi/hint; toggle/checkbox dùng `app-filter-field`, control row `min-h-10 sm:h-8` cùng baseline; nút `app-sharp-button size="sm" shape="sharp"` trong `[filter-actions]`, desktop 32±1px, mobile ≥40px, căn top/bottom ±1px với control.
- Responsive grid: mobile 1 cột; `sm` 2; `lg` 3; `xl` 4 (hoặc `columns` input); search field `span 2` nếu rõ; không field tràn cột.
- Mobile filter gọn: mặc định thu gọn bằng toggle ID ổn định + URL `?filters=1`; khi mở vẫn ≥40px/thẳng cột/overflow 0; vùng bảng còn tối thiểu **200px** chiều cao.
- Không tràn ngang: `document.documentElement.scrollWidth <= window.innerWidth`; mọi phần tử toolbar `right <= toolbar.right + 1px`; filter/search/sort đồng bộ URL; stable ID `crm-<screen>-filter-<key>`, `crm-<screen>-filters`; focus ring rõ; 0 `console.error`.

### 4.4. Form & Drawer (Theo rule §12)

- Component: `app-form-grid` (1/2/3 cột responsive, `gap-1.5`, `items-start`), `app-form-section` (`<h3>` high-density + info tooltip nghiệp vụ, không `<h1>`), `app-form-field` (field phức hợp: label row + control + lỗi/hint 18px; không bọc thêm quanh control đã tự render field), `app-input-group`, `app-form-actions`, `app-drawer`, `app-tab-strip`, `app-info-tooltip`.
- Giải phẫu field: label row `h-4` = 16px (`label[for]`, `truncate text-[11px] font-medium leading-4`, dấu `*` màu danger, info tooltip cùng hàng, hint ngắn `truncate max-w-[55%]` + `title`); gap 4px; control row `h-8` = 32px (±1px) desktop / `≥ 40px` mobile; readonly không mở picker/sửa; dòng lỗi/hint `h-[18px]` (`leading-[18px] text-[11px] truncate`) luôn dự trữ khi `reserveErrorSpace=true`; lỗi có `role="alert"`, `aria-invalid="true"`, `aria-describedby` trỏ ID lỗi.
- Validation 1 nơi: lỗi field inline dưới field; lỗi chung vùng lỗi form; không đồng thời inline + label + toast; khi lỗi xuất hiện/biến mất `getBoundingClientRect()` field/field khác không đổi (±1px); focus trường lỗi đầu; dữ liệu nhập còn nguyên.
- Footer: `app-form-actions` không nền/viền/padding (Drawer Footer Invariant); thứ tự **phụ/Hủy/Đóng trước → chính/Lưu/Đồng ý cuối (bên phải)**; chỉ 1 primary; footer dùng `[drawer-footer]` của `app-drawer`, **không** gán `bg-surface`/`bg-*`/`border-t`/`p-*` bên trong; thân drawer `overflow-y-auto` padding-bottom ≥ 24px + safe-area hoặc `scroll-padding-bottom` để field/nút cuối không bị footer che (`bottom <= footer.top - 4px`); drawer mobile trọn viewport `390×844`, tôn trọng safe-area; kiểm viewport thấp `911×433`; stacked drawer nhận `idPrefix`/scope để ID duy nhất; mở/đóng bằng URL `?drawer=...`, `Esc` đóng.
- `app-input-group`: desktop control + nút inline cùng hàng (`sm:flex-nowrap`, top/bottom lệch ≤1px, nút cao = control ±1px, control `min-w-0 flex-1`, nút `shrink-0`); mobile control xếp dọc, nút full-width ≥40px; không rớt dòng/cắt.
- **Referral fields (Owner-confirmed 2026-12-22 — chỉ lưu thông tin)**: form tạo/sửa Lead (`crm-lead-drawer-*`) và Customer (`crm-customer-drawer-*`) có field chọn loại người giới thiệu (`referrer_type`: NONE/EMPLOYEE/CUSTOMER/OTHER — nhãn i18n `enum.crm.referrer_type.*`, không hiển thị raw enum) và vùng field điều kiện cùng một section `app-form-section` với info tooltip: loại `EMPLOYEE` hiện picker nhân viên (tên + mã; active/trong phạm vi), loại `CUSTOMER` hiện picker khách hàng (tên + mã; không tự chọn chính khách đang sửa), loại `OTHER` hiện field `referrer_name` bắt buộc + `referrer_phone` + `referrer_note`; `NONE` ẩn và clear tham chiếu. Dùng shared picker (`app-catalog-picker` hoặc picker shared hiện hữu), không tự viết dropdown ad-hoc; nếu cần component chung mới đặt tại `src/frontend/shared/components/` và có `inputId`/`panelId`. Lỗi validate hiển thị một nơi dưới field, focus field lỗi đầu, không xô lệch layout; mọi field có stable ID riêng; form gửi đủ 6 trường `referrer_*` tường minh (`NONE` gửi null để xóa); **không** có ô nhập/công thức/phiếu/ledger hoa hồng. Customer 360 overview và bảng Leads/Customers hiển thị `referrer_display` (tên + mã; `OTHER` hiển thị tên) kèm loại; nếu referrer ngừng hoạt động, hiển thị tên snapshot + nhãn i18n "Không còn hiệu lực".

### 4.5. Data View, Sticky Table, Context Menu & Responsive (Theo rule §7)

- Mọi danh sách CRM dùng `app-table` (`@shared`): Leads, Customers, Contacts, Opportunities (table), Quotations, Sales Orders, Contracts, Receivables/Ledger, RMA, Tickets, Activities/Tasks, Price Lists, Audit tables. Bảng Leads/Customers có cột `referrer` (ẩn/hiện/đổi thứ tự như mọi cột; hiển thị `referrer_display` + fallback) và filter `referrer_type`; không có cột/công thức hoa hồng.
- Mặc định **100 bản ghi/trang**; lựa chọn `20/50/100/200`; UI gửi `size` tường minh; `page`/`size` URL; backend nhận allowlist (không fix `size=100`).
- Bố cục `flex-col`: `thead` sticky top-0 z-10; footer phân trang/tổng hợp (ví dụ tổng giá trị đơn, tổng dư nợ) là phần tử cuối khung flex, luôn hiển thị đủ mọi viewport kể cả `390×844`, `911×433`, footer trọn trái–phải (`rect.left/right` trong viewport), không bị che/cắt/đẩy lệch mép; chỉ `tbody`/vùng nội bộ cuộn dọc/ngang; không cuộn trang làm trôi header/footer.
- Tùy biến cột: ẩn/hiện, đổi thứ tự (kéo thả hoặc nút lên/xuống), Khôi phục mặc định, lưu bền vững theo màn/người dùng (local preference an toàn, không dữ liệu nhạy cảm); đồng bộ URL hoặc preference ngoài dữ liệu nhạy cảm.
- Lọc/sắp xếp: bộ lọc đa tiêu chí (tìm kiếm, trạng thái, owner, chi nhánh, khoảng ngày, pipeline/stage...); click header xoay vòng `NONE → ASC → DESC`; đồng bộ URL; giữ filter/sort/page/cột khi đóng/lưu drawer.
- **Context Menu chuột phải** bắt buộc trên mọi bảng dữ liệu; mục theo quyền, tối thiểu: Xem chi tiết/Mở Drawer, Sửa, Sao chép giá trị/mã, Thao tác nghiệp vụ (Duyệt/Từ chối/Chuyển trạng thái/Khóa/Mở khóa), Xóa/Lưu trữ (theo quyền), Lọc nhanh theo ô đang chọn, Sắp xếp, Cấu hình cột; đóng `Esc`/click ngoài; không tràn viewport; 100% i18n, Zero-Emoji, icon SVG; Mobile thay bằng nút hành động/menu ≥40px, không tràn ngang.
- Context menu theo thực thể: Leads (Gọi/Ghi chú, Chuyển đổi Lead, Gán/Chuyển người phụ trách, Đánh dấu không đạt); Customers (Mở Customer 360, Tạo Cơ hội mới, Tạo Báo giá nhanh, Tạo Đơn hàng, Ghi nhận phiếu thu, Mở Ticket mới); Quotations/Sales Orders (Xem chi tiết, Tạo phiên bản mới, Xác nhận đơn/Kiểm tra giữ hàng, In PDF/Xuất DOCX/Gửi Email qua `?drawer=doc-output`, Tạo RMA, Ghi nhận thanh toán); mọi bảng Khách hàng/Cơ hội/Báo giá/Đơn hàng/Hợp đồng có "Mở Audit & Lineage" (`?drawer=audit&entity=...&id=...`).
- Scroll Reachability: mọi nội dung vượt chiều cao/ngang tới được bằng cuộn; **cấm** `overflow-hidden`/`clip` không có vùng cuộn thay thế ở bất kỳ ancestor nào (module host, root screen, wrapper grid/flex); vùng cuộn đủ lớn khi viewport thấp; không double scrollbar vô ích; header/tab/footer cố định không chặn cuộn tới cuối.
- Empty/loading/error states: `app-skeleton` cho loading, empty state có CTA theo quyền, error state có thông báo i18n + nút thử lại; không raw key/console.error.

### 4.6. Anti-Modal, Mobile Ionic & i18n/Zero-Emoji

- Thay modal bằng Nested Routes (Customer 360), Split-View (danh sách + chi tiết) và Stacked Drawers (`?drawer=quotation&id=...&subDrawer=credit-check`; `?drawer=audit&auditTab=...`; `?drawer=doc-output`); đóng `Esc`.
- Mobile Ionic 8: viewport `390×844`; menu layout ẩn mặc định/off-canvas ≥40px, không đẩy nội dung xuống; nút/ô nhập/icon vùng chạm ≥40px; safe-area padding; `scrollWidth <= innerWidth`; 0 `console.error`; không `.spec.ts`; Ionic đặt ID trên host light-DOM và ghi selector xuyên shadow cho `ion-input/ion-textarea/ion-select/ion-searchbar/ion-toggle/ion-checkbox/ion-datetime`.
- 100% component tách `.html`; 100% text/tooltip/placeholder/`aria-label`/enum/params qua i18n; **0 emoji Unicode**; icon component độc lập; dùng `ColorVariant`/`SizeVariant`/`ShapeVariant`.

### 4.7. Đồng bộ fix UI thực tế (1.2 — `TR-S14-001` 1.2 QA Pass)

| Nhóm | Fix đã triển khai | Kiểm chứng thực tế |
| :--- | :--- | :--- |
| Data view compact/mobile (`BUG-822`/`BUG-823`) | `crm-data-view.component.ts`: `shortViewport` dùng `matchMedia('(max-height: 720px)')`; `styles.css`: compact `@media (max-height: 720px)`, mobile `.crm-dv-toolbar` `max-height: min(11rem, 20dvh)` + `overflow-y: auto` | `390×844` `?filters=1`: toolbar 169px tự cuộn, scroller 206px, cuộn tới dòng cuối, footer 725–835 ≤ 844; `840×700`: toggle hiển thị, toolbar thu gọn, scroller 467px (filters-open 406px), footer 645–687; 6 viewport 169/169; `BUG-822`/`BUG-823` Verified |
| Doc-output không lộ raw UUID (`BUG-825`) | `crm-doc-output-drawer.component.ts`: `templateOptions` bỏ qua UUID lịch sử, option hiện tại dùng nhãn i18n `crm.common.hidden_value`; `templatePayload()` gửi `template_code` cho mã thật hoặc `template_code: null` + `template_id` cho UUID ở cả render/email; mặc định không mẫu → `template_code: null` | Mặc định / `?templateId=<uuid>` / mã `QA_BAO_GIA` đều 200; không auto-select/không hiển thị UUID; 0 `console.error`; probe-825 10/10 |
| Form schema `CRM_*` (`BUG-811`) | `crm-api.service.ts` (`normalizeCrmFormEntityType`) chuẩn hóa short name → `CRM_*` trước khi gọi `/forms/{entityType}/schema` | 8/8 entity `CRM_*` schema 200; 7 drawer form động; 0 `console.error` |
| AR bucket labels/ID (`BUG-820`) | `crm-display.util.ts` đọc `buckets`/`aging_buckets`, nhãn `enum.crm.aging_bucket.*`; 5 ID duy nhất `crm-customer-detail-ar-bucket-current/-days_1_30/-days_31_60/-days_61_90/-over_90` | 5 nhãn dịch, 5 ID duy nhất, 0 raw key, 0 ID trùng |
| Banner info (`BUG-819`) | `border-info/40` → `border-accent/40` trong drawer Lead/Quotation | CSS serve có `border-accent\/40`; 0 `border-info` |
| Tải tài liệu | `crm-api.service.ts` `downloadSignedDocument` dùng `HttpClient` blob + `Authorization` từ `SESSION_TOKEN_KEY`; `downloadCrmBlob` lưu file; map lỗi 401/403/404/410 | PDF 4 loại tải 200; signed URL 401/403/404/410 expired; không token trên URL/history |

---

## 5. Context Continuity & Minimal Actions

### 5.1. Key, envelope & whitelist

| Hạng mục | Quy định |
| :--- | :--- |
| Key | `openerp.ctx.v1.crm.<tenantId>.<userId>` — scope đúng tenant + user hiệu lực của phiên đã xác thực; không nhận danh tính từ URL/body client |
| Envelope | `{ "v": 1, "schema": "crm.context.v1", "updated_at": "<ISO>", "sections": { ... } }`; sai version/schema/corrupt → bỏ qua im lặng |
| Giới hạn | Tổng chuỗi serialize UTF-8 **≤ 2048 byte**; vượt → bỏ section ít ưu tiên/không ghi, không chặn màn, không `console.error` |
| URL-first | Mọi tham số URL (deep link/query/path) là nguồn cao nhất; chỉ áp bộ nhớ cho khóa URL không khai báo; hydrate bằng `replaceUrl` (không push thừa, không nháy dữ liệu cũ); không gọi API dữ liệu trước khi resolve/validate ngữ cảnh |
| Validate trước khi áp | Chỉ áp khi người dùng còn quyền, ngữ cảnh còn tồn tại/khả dụng, thuộc phạm vi (chi nhánh/pipeline/price list); sai → bỏ qua im lặng, dùng URL/mặc định; server vẫn là lớp chặn cuối |
| Fallback | Nếu backend trả forbidden (ví dụ `CRM_DATA_SCOPE_DENIED`/`MODULE_DISABLED_FOR_TENANT`) do ngữ cảnh nhớ: xóa ngữ cảnh nhớ, bỏ tham số URL, fallback mặc định/yêu cầu chọn, tự retry tối đa **1 lần**, không hiển thị forbidden do bộ nhớ; deep link URL không hợp lệ vẫn giữ thông báo forbidden + nút reset, không tự áp ngữ cảnh nhớ |
| Hiển thị & xóa | Mọi màn dùng ngữ cảnh hiển thị chip nhãn nghiệp vụ + giá trị thực (tên/mô tả kèm mã), có đổi + bỏ chọn (quên); "Tất cả" là lựa chọn tường minh; bỏ chọn xóa cả URL + bộ nhớ; màn không lọc theo ngữ cảnh chỉ hiện chip đổi/bỏ chọn, không âm thầm lọc dữ liệu |
| Cô lập người dùng | User/tenant khác cùng trình duyệt không thấy chip/URL/request/context của người trước; đổi tenant/impersonation dùng danh tính hiệu lực |
| Storage lỗi | Storage bị chặn/đầy/dữ liệu hỏng/sai version → suy giảm im lặng, không crash, không xóa dữ liệu khác, 0 `console.error` |

### 5.2. Whitelist trường được nhớ

| Section | Trường cho phép | Ghi chú |
| :--- | :--- | :--- |
| `view` | `view` (`table/kanban`), `tab` (`activities/tasks`, `aging/ledger`, report tab), `section`, `auditTab` | Không lưu `step`/`drawer`/`id`/`selected_id` (URL-first, dữ liệu phiên) |
| `table` | `page`, `size`, `sort`, `direction`, `columns` (danh sách `columnId` ẩn/hiện + thứ tự) | `size` chỉ `20/50/100/200`; `columns` chỉ ID cột, không nhãn hiển thị |
| `filters` | `status`, `owner_employee_id`, `branch_id`, `pipeline_id`, `stage_id`, `aging_bucket`, `priority`, `sla_state`, `customer_type`, `method`, `applies_to`, `active`, `referrer_type`, `from`, `to` | **Không** lưu `q`/nội dung tìm kiếm; không lưu record ID; **không** lưu `referrer_name`/`referrer_phone`/`referrer_note`/`referrer_account_id` vào context (PII/ID) |
| `defaults` | `branch_id`, `pipeline_id`, `price_list_id`, `source_type`, `document_type`, `template_code` | Chỉ giá trị mặc định form tạo mới an toàn; validate lại theo danh mục/quyền hiện tại |
| `context` | `branch_id`, `pipeline_id` (ngữ cảnh làm việc đang chọn) | Chip hiển thị `Mã - Tên`; "Tất cả" tường minh |

**Cấm tuyệt đối trong context:** token/mật khẩu/session, PII (họ tên, email, SĐT, địa chỉ, MST), tên khách hàng, giá/chiết khấu/hạn mức công nợ, số lượng, lý do, serial/lô, số tham chiếu, dòng SKU/chứng từ, nội dung tìm kiếm `q`, UUID bản ghi (lead/account/order...), raw key kỹ thuật.

### 5.3. Luồng & Minimal Actions

1. **Chọn ngữ cảnh một lần:** người dùng chọn chi nhánh/pipeline ở chip ngữ cảnh → lưu vào `context` + URL (`?branch=&pipeline=`), đi qua các màn Leads/Customers/Opportunities/Orders/Receivables/Tickets → URL màn có lọc ngữ cảnh mang đúng tham số; F5/Back/Forward/re-login cùng user+tenant giữ ngữ cảnh (0 lần chọn lại).
2. **Deep link thắng bộ nhớ:** URL `?branch=B` khi bộ nhớ là A → tải/ hiển thị B ngay, không request dữ liệu với A, không nháy A, đúng 1 lần tải B; cập nhật bộ nhớ B.
3. **Validate & fallback:** ngữ cảnh nhớ bị xóa/thu hồi quyền/ngoài phạm vi → 0 request dữ liệu nghiệp vụ với ngữ cảnh không hợp lệ, 0 thông báo forbidden do bộ nhớ, fallback sạch, retry tối đa 1 lần.
4. **Prefill form tạo mới:** form tạo mới (Lead/Opportunity/Quotation/SO/Contract/RMA/Ticket) prefill `branch_id`, `pipeline_id`, `price_list_id`, `source_type`/`document_type` theo whitelist sau khi validate lại; ngày chứng từ mặc định hôm nay tươi, không lưu ngày; người dùng luôn đổi được; không lưu số lượng/giá/lý do/serial/lô/SKU.
5. **Continue-create / quick actions:** sau lưu/duyệt có hành động một chạm tạo mới cùng ngữ cảnh (form sạch, chống double-submit, chỉ hiện khi có quyền); chi tiết thực thể có quick action theo quyền (ẩn hoàn toàn nếu thiếu quyền, không nút chết); dòng dữ liệu mở màn liên quan giữ tham chiếu (ví dụ khách hàng + chi nhánh + tab).
6. **Giữ trạng thái danh sách:** đóng/lưu drawer hoặc tạo tiếp không làm mất filter/sort/page/size/cột của danh sách; mở drawer bằng URL (`?drawer=...`) nên F5/Back giữ đúng.
7. **Không phá contract:** giữ route canonical/stable ID/API contract; 100% i18n `vi`/`en`, Zero-Emoji, copy nghiệp vụ; Desktop `>=1280px`, Mobile `390×844` `overflow=0`, touch ≥40px, 0 `console.error`.

---

## 6. Stable Element ID Inventory

### 6.1. Quy tắc chung

- `<module>-<screen>-<element>[-<key>]`, ASCII thường, kebab-case, không dấu, không khoảng trắng, không emoji, bắt đầu bằng chữ cái; root mỗi màn `crm-<screen>-root` (ví dụ `crm-lead-list-root`, `crm-customer-detail-root`, `crm-report-root`, `crm-settings-root`).
- Dynamic key dùng khóa nghiệp vụ (`id` UUID hoặc `code` đã chuẩn hóa slug ASCII), **không** dùng index/thứ tự/text hiển thị/bản dịch/class/`Math.random()`/`uuid()` mỗi render; ID không đổi giữa render/reload/đổi ngôn ngữ/theme/filter/sort/page; giữ ID khi refactor trừ khi migration ghi rõ.
- Shared component: `app-page-header` nhận `hostId`/`titleId`/`subtitleId`/`infoTooltipId`; `app-sharp-input/select/textarea` nhận `inputId`; `app-sharp-button` nhận `buttonId`; `app-drawer` nhận `panelId`; `app-table` nhận `hostId`/`tableId`; `app-tab-strip` nhận `hostId`/`tabIdPrefix`; **cấm** input/attribute tên `id` trên component forward; thiếu `inputId` là lỗi dev (throw/console error), không sinh ID ngẫu nhiên; đồng bộ `label[for]`/`aria-*`.
- Drawer (kể cả stacked), context menu, popover, dropdown có ID duy nhất tại cùng thời điểm; stacked drawer dùng `idPrefix` (ví dụ `crm-quotation-drawer-<quotationId>-doc-output`).
- Màn quản trị module/Core dùng prefix `module-admin-*` (`/settings/modules`), `platform-modules-*` (`/platform/modules`), `platform-tenant-modules-*` (tenant detail); module host dùng `module-screen-host`, `module-screen-loading`, `module-screen-empty`, `module-screen-forbidden`, `module-screen-disabled`, `module-screen-not-found`.
- Ionic: đặt `id` trên host light-DOM (`<ion-button id="...">`, `<ion-input id="...">`); với `ion-input/ion-textarea/ion-select/ion-searchbar/ion-toggle/ion-checkbox/ion-datetime` ghi selector xuyên shadow (`#<host-id> input/textarea` hoặc `getInputElement()`) vào test script; ít nhất 1 luồng form Ionic end-to-end.

### 6.2. Bộ ID theo màn (mẫu bắt buộc; mở rộng theo cùng khuôn)

| Màn / component | Root / Header | Filter / Toolbar | Table / Row / Cell | Context menu / Drawer | Form / Action | Pagination / States |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Leads | `crm-lead-list-root`; `crm-lead-header`; `crm-lead-header-title`; `crm-lead-header-info`; `crm-lead-header-btn-create` | `crm-lead-filters`; `crm-lead-filter-toolbar`; `crm-lead-filter-status`; `crm-lead-filter-owner`; `crm-lead-filter-branch`; `crm-lead-filter-referrer-type`; `crm-lead-filter-search`; `crm-lead-filter-clear` | `crm-lead-list-table`; `crm-lead-list-col-<columnId>` (gồm `crm-lead-list-col-referrer`); `crm-lead-list-row-<leadId>`; `crm-lead-list-cell-<leadId>-<columnId>`; `crm-lead-list-row-<leadId>-actions` | `crm-lead-context-menu`; `crm-lead-context-menu-view/edit/convert/assign/copy/filter/columns`; `crm-lead-drawer-panel`; `crm-lead-drawer-close` | `crm-lead-drawer-form`; `crm-lead-drawer-field-name/phone/email/tax-code/owner/branch/source`; `crm-lead-drawer-field-referrer-type/referrer-employee/referrer-account/referrer-name/referrer-phone/referrer-note`; `crm-lead-drawer-referrer-summary`; `crm-lead-drawer-save`; `crm-lead-drawer-cancel` | `crm-lead-list-pagination`; `crm-lead-list-page-size`; `crm-lead-list-page-prev/next`; `crm-lead-list-empty/loading/error` |
| Customers / Customer 360 | `crm-customer-list-root`; `crm-customer-detail-root`; `crm-customer-header`; `crm-customer-header-title`; `crm-customer-header-info` | `crm-customer-filter-toolbar`; `crm-customer-filter-type/status/owner/branch/referrer-type/search`; `crm-customer-filters` | list: `crm-customer-list-table/row-<accountId>/cell-<accountId>-<columnId>` (gồm `crm-customer-list-col-referrer`); child tabs: `crm-customer-detail-tab-overview/orders/debt/tickets/contacts/activities` | `crm-customer-context-menu`; items `...-open-360/create-opportunity/create-quotation/create-order/record-receipt/create-ticket/audit`; `crm-customer-drawer-panel` | `crm-customer-drawer-form`; fields `...-field-name/tax-code/credit-limit/owner/branch/tier`; `...-field-referrer-type/referrer-employee/referrer-account/referrer-name/referrer-phone/referrer-note`; Customer 360 `crm-customer-detail-referrer` + `...-type/display/phone/note`; `crm-customer-drawer-save/cancel` | `crm-customer-list-pagination`; `crm-customer-detail-empty/loading/error` |
| Opportunities | `crm-opportunity-list-root`; `crm-opportunity-header`; `crm-opportunity-header-title`; `crm-opportunity-header-btn-create` | `crm-opportunity-filter-toolbar`; `crm-opportunity-filter-pipeline/stage/owner/branch/status/search`; `crm-opportunity-view-toggle` (table/kanban) | table: `crm-opportunity-list-table/row-<oppId>/cell-<oppId>-<columnId>`; board: `crm-opportunity-board`; column `crm-opportunity-board-col-<stageId>`; card `crm-opportunity-board-card-<oppId>` | `crm-opportunity-context-menu`; `crm-opportunity-drawer-panel`; stacked `crm-opportunity-drawer-<oppId>-audit` | `crm-opportunity-drawer-form`; fields `...-field-name/amount/probability/close-date/stage/lost-reason`; `crm-opportunity-drawer-save/cancel`; `crm-opportunity-drawer-btn-close-won/lost` | `crm-opportunity-list-pagination`; `crm-opportunity-list-empty/loading/error` |
| Quotations | `crm-quotation-list-root`; `crm-quotation-header`; `crm-quotation-header-title`; `crm-quotation-header-btn-create` | `crm-quotation-filter-toolbar`; `crm-quotation-filter-status/account/owner/branch/search`; `crm-quotation-filter-tab-lines/versions/approval/audit` | `crm-quotation-list-table/row-<quotationId>/cell-<quotationId>-<columnId>` | `crm-quotation-context-menu`; items `view/new-revision/print-email/convert-order/audit`; `crm-quotation-drawer-panel`; `crm-quotation-drawer-<quotationId>-subdrawer-doc-output` | `crm-quotation-drawer-form`; lines `crm-quotation-line-row-<lineNo>`; fields `...-field-valid-until/discount/note`; `crm-quotation-drawer-btn-submit/approve/accept` | `crm-quotation-list-pagination`; `crm-quotation-list-empty/loading/error` |
| Sales Orders | `crm-order-list-root`; `crm-order-header`; `crm-order-header-title`; `crm-order-header-btn-create` | `crm-order-filter-toolbar`; `crm-order-filter-status/account/owner/branch/search`; `crm-order-filter-tab-lines/deliveries/reservations/approval/audit` | `crm-order-list-table/row-<orderId>/cell-<orderId>-<columnId>` | `crm-order-context-menu`; items `view/confirm/cancel/close-remaining/print-email/create-rma/audit`; `crm-order-drawer-panel` | `crm-order-drawer-form`; fields `...-field-account/price-list/expected-date`; `crm-order-drawer-btn-confirm/cancel/close-remaining`; `crm-order-credit-check-panel` | `crm-order-list-pagination`; `crm-order-list-empty/loading/error` |
| Contracts | `crm-contract-list-root`; `crm-contract-header`; `crm-contract-header-title`; `crm-contract-header-btn-create` | `crm-contract-filter-toolbar`; `crm-contract-filter-status/account/owner/branch/search`; `crm-contract-filter-tab-info/milestones/orders/audit` | `crm-contract-list-table/row-<contractId>/cell-<contractId>-<columnId>` | `crm-contract-context-menu`; `crm-contract-drawer-panel` | `crm-contract-drawer-form`; fields `...-field-title/start-date/end-date/value`; milestones `crm-contract-milestone-row-<milestoneId>`; `crm-contract-drawer-btn-submit/terminate` | `crm-contract-list-pagination`; `crm-contract-list-empty/loading/error` |
| Receivables / AR Aging | `crm-receivable-list-root`; `crm-receivable-header`; `crm-receivable-header-title` | `crm-receivable-filter-toolbar`; `crm-receivable-filter-aging-bucket/account/branch/as-of`; `crm-receivable-filter-tab-aging/ledger` | `crm-receivable-aging-table`; `crm-receivable-ledger-table/row-<entryId>/cell-<entryId>-<columnId>` | `crm-receivable-context-menu` (view ledger / record receipt); `crm-receivable-drawer-panel` | `crm-receivable-export-btn`; `crm-receipt-drawer-form`; fields `...-field-amount/date/method/allocations` | `crm-receivable-list-pagination`; `crm-receivable-list-empty/loading/error` |
| Sales Returns (RMA) | `crm-rma-list-root`; `crm-rma-header`; `crm-rma-header-title`; `crm-rma-header-btn-create` | `crm-rma-filter-toolbar`; `crm-rma-filter-status/account/method/search`; `crm-rma-filter-tab-info/lines/settlements/audit` | `crm-rma-list-table/row-<rmaId>/cell-<rmaId>-<columnId>` | `crm-rma-context-menu`; `crm-rma-drawer-panel` | `crm-rma-drawer-form`; fields `...-field-order/method/reason/restocking-fee`; lines `crm-rma-line-row-<lineNo>`; `crm-rma-drawer-btn-submit/approve/settle/cancel` | `crm-rma-list-pagination`; `crm-rma-list-empty/loading/error` |
| Tickets | `crm-ticket-list-root`; `crm-ticket-header`; `crm-ticket-header-title`; `crm-ticket-header-btn-create` | `crm-ticket-filter-toolbar`; `crm-ticket-filter-status/priority/sla-status/assignee/branch/search`; `crm-ticket-filter-tab-info/sla/csat/audit` | `crm-ticket-list-table/row-<ticketId>/cell-<ticketId>-<columnId>` | `crm-ticket-context-menu`; `crm-ticket-drawer-panel`; `crm-ticket-drawer-<ticketId>-subdrawer-audit` | `crm-ticket-drawer-form`; fields `...-field-subject/priority/assignee/sla-policy/category`; `crm-ticket-drawer-btn-assign/status/close/send-csat` | `crm-ticket-list-pagination`; `crm-ticket-list-empty/loading/error` |
| Activities / Tasks | `crm-activity-list-root`; `crm-activity-header`; `crm-activity-header-title`; `crm-activity-header-btn-create` | `crm-activity-filter-toolbar`; `crm-activity-filter-tab-activities/tasks`; `crm-activity-filter-type/entity/assignee/date/search` | `crm-activity-list-table/row-<activityId>/cell-<activityId>-<columnId>`; `crm-task-list-table/row-<taskId>` | `crm-activity-context-menu`; `crm-activity-drawer-panel`; `crm-task-drawer-panel` | `crm-activity-drawer-form`; `crm-task-drawer-form`; `crm-task-drawer-btn-complete` | `crm-activity-list-pagination`; `crm-activity-list-empty/loading/error` |
| Price Lists | `crm-price-list-root`; `crm-price-list-header`; `crm-price-list-header-title` | `crm-price-list-filter-toolbar`; `crm-price-list-filter-applies-to/active/search` | `crm-price-list-table/row-<priceListId>/cell-<priceListId>-<columnId>` | `crm-price-list-context-menu`; `crm-price-list-drawer-panel` | `crm-price-list-drawer-form`; `crm-price-list-item-row-<itemId>`; `crm-price-list-drawer-btn-save` | `crm-price-list-list-pagination`; `crm-price-list-empty/loading/error` |
| Reports | `crm-report-root`; `crm-report-header`; `crm-report-header-title`; `crm-report-header-info` | `crm-report-filter-toolbar`; `crm-report-filter-tab-lead-funnel/forecast/win-loss/sales-performance/receivables-aging/csat/tickets-sla`; `crm-report-filter-from/to/branch/owner` | `crm-report-table-<reportCode>`; row `crm-report-row-<key>` | — | `crm-report-export-btn` | `crm-report-empty/loading/error` |
| Settings | `crm-settings-root`; `crm-settings-header`; `crm-settings-header-title`; `crm-settings-header-info` | `crm-settings-filter-section` | `crm-settings-rule-table`; row `crm-settings-rule-row-<ruleId>` | `crm-settings-drawer-panel` | `crm-settings-form-<section>`; fields `crm-settings-field-<name>`; `crm-settings-btn-save` | `crm-settings-empty/loading/error` |
| Audit drawer | `crm-audit-drawer-root`; `crm-audit-drawer-panel`; `crm-audit-drawer-close` | `crm-audit-drawer-tab-approval/diff/lineage` | `crm-audit-approval-table`; `crm-audit-diff-table`; `crm-audit-lineage-graph` | — | `crm-audit-drawer-btn-export` | `crm-audit-drawer-empty/loading/error` |
| Document output drawer | `crm-doc-output-drawer-root`; `crm-doc-output-drawer-panel`; `crm-doc-output-drawer-close` | — | — | — | `crm-doc-output-drawer-form`; fields `...-field-template/format/language/recipient`; `crm-doc-output-drawer-btn-preview/download/send-email` | `crm-doc-output-drawer-empty/loading/error` |

- Bảng trên là **tối thiểu bắt buộc**; implementation bổ sung ID cho mọi phần tử tương tác/dữ liệu còn lại theo cùng quy tắc. Thiếu ID ở phần tử thuộc luồng AC là defect (High nếu chặn luồng chính, Medium/Low cho phần tử phụ).

---

## 7. Static Cache, Build-Token & Served == Local

### 7.1. Header & cấu hình mong đợi

| Tài nguyên | `Cache-Control` | Ghi chú |
| :--- | :--- | :--- |
| `/index.html`, SPA fallback, deep link `/apps/crm/**`, `/settings/apps/crm` | `no-cache` | Cùng chính sách; đúng **1** header `Cache-Control` (không cộng dồn 2 header) |
| Root asset có hash (`main-*.js`, `styles-*.css`, chunk hash) | `public, max-age=31536000, immutable` | Chỉ asset có content hash |
| `/modules/**` (đặc biệt `main.js`, `styles.css`, `/modules/crm/i18n/{vi,en}.json`) và asset không hash (`i18n/`, `favicon.ico`...) | `no-cache` | `main.js`/`styles.css` tên cố định; chunk có hash trong module có thể immutable |
| `/modules/crm/styles.css?v=<build-token>` | `no-cache` + query `v` | Host thêm `v` từ meta `openerp-build-token` qua `versionModuleAssetUrl` |
| 404 dưới `/modules/**` | Không SPA fallback | `try_files $uri =404`; trả 404 |
| `/api/**` | Theo response API (`no-store` cho CRM) | Proxy giữ nguyên header backend |
| `/healthz` | `no-cache` hoặc không cache | 200 text |

- Build `scripts/build-web-sme.mjs` phải build đủ **11** project (thêm `crm-plugin`), merge `/modules/crm/{main.js,styles.css,i18n/{vi,en}.json}`, tính build-token (hash styles 11 module), inject `<meta name="openerp-build-token" content="<token>">` vào `index.html`, `validateOutput` fail nếu thiếu bất kỳ module nào.
- nginx: `location /modules/ { try_files $uri =404; }` + location con cho `main.js`/`styles.css`/i18n `no-cache`; `location /` SPA fallback `try_files $uri $uri/ /index.html`; không còn endpoint/runtime cũ; không log query string (tránh lộ token nếu có).

### 7.2. Kiểm chứng served == local (bắt buộc ghi TR)

1. `curl -I` kiểm header: `/`, `/apps/crm/home`, `/apps/crm/customers/<id>/overview`, `/modules/crm/main.js`, `/modules/crm/styles.css?v=<token>`, `/modules/crm/i18n/vi.json`, `/modules/not-found/main.js` (404 không trả `index.html`); xác nhận đúng 1 header `Cache-Control`.
2. So md5: `index.html` served == local `dist/web/browser/index.html`; `modules/crm/main.js` served == local; `styles.css` served == local; meta `openerp-build-token` == query `v` của styles.
3. Duyệt **11/11** file `modules/<key>/main.js` (sau triển khai CRM) và xác nhận 10 module cũ vẫn phục vụ đúng.
4. Test cache: **fresh** context; **warm/persistent** (cùng profile, điều hướng lại/F5); **old-cache** (client đã cache `index.html`/`/modules/<key>/styles.css` cũ) → ghi rõ giới hạn cần hard-refresh 1 lần nếu có; không chỉ test fresh.
5. Rebuild/redeploy đúng container; đối chiếu token/md5 sau deploy; không dùng asset cũ từ `plugins/crm/src/main/resources/META-INF/resources`.

---

## 8. Viewport Matrix & QA Evidence

### 8.1. Ma trận viewport bắt buộc

| Viewport | Vai trò | Tiêu chí |
| :--- | :--- | :--- |
| `1440×1000` | Desktop đầy đủ | Không overflow; header 1 `<h1>`; bảng sticky/footer đủ; filter 32±1px; drawer/split-view |
| `1366×768` | Desktop phổ biến | Như trên; bảng đủ header/footer; không cắt nội dung |
| `840×700` | Dải rail/tablet ngang | Grid filter responsive; không tràn; bảng cuộn đúng |
| `840×560` (quy tắc `~840×560`) | Rail thấp | Scroll reachability; footer bảng vẫn hiển thị; không bị che field/nút cuối |
| `911×433` | Viewport thấp | Header/footer bảng không che dòng cuối; drawer footer không che field; reachability |
| `390×844` | Mobile Ionic | `overflow=0`; touch ≥40px; safe-area; filter collapse `?filters=1`; bảng ≥200px; menu off-canvas; drawer trọn viewport |

- Mỗi màn/luồng chính ghi kết quả từng viewport (Pass/Fail/Not Run kèm lý do); `0 console.error`, `0 overflow`, touch ≥40px trên mobile; ảnh nghiệm thu mới 100% mỗi build/lượt, cross-dir md5 overlap `0`, nhúng đủ ảnh vào **1 TR canonical** (`TR-S14-001`), không tách ảnh/không tạo nhiều TR; TR có mục `## 0 Tài khoản test và dữ liệu test` ngay sau metadata (tenant, tài khoản email/username + nguồn credential + role/permission chính + xác nhận đăng nhập, fixture/dữ liệu seed + cách seed lại; không ghi JWT/token/hash/mật khẩu DB); test theo luồng nghiệp vụ end-to-end (actual/expected), không Pass cho `Not Run`/`Blocked`.
- Regression bắt buộc khi sửa shared/route/API/CSS/i18n/module host: chạy lại các bug đã `Verified` liên quan + matrix module/core settings + 10 module cũ (đặc biệt `/apps/*`, `/settings/modules`, `/platform/modules`, menu, manifest, static cache) và ghi kết quả/evidence; hồi quy thì reopen bug cũ hoặc tạo BUG mới kèm evidence.
- **Referral UI check (AC-34):** trên cùng luồng Lead/Customer, chọn đủ 4 loại `referrer_type`, kiểm field điều kiện/validate 1 nơi/data scope/lỗi 400-403-422 hiển thị i18n, lưu và xem lại trên bảng + Customer 360 (tên + mã), case referrer ngừng hoạt động hiển thị snapshot + "Không còn hiệu lực", 0 khu vực/công thức hoa hồng, stable ID đúng, mobile `390×844` touch ≥40px/overflow 0.

### 8.2. Not Run / Limitation dự kiến (tại bản 1.1 — đợt docs-only)

| Hạng mục | Trạng thái | Lý do |
| :--- | :---: | :--- |
| Build web 11 module / bundle `/modules/crm/main.js` | **Not Run** | Chưa triển khai code/module `crm-plugin`; chưa sửa `build-web-sme.mjs`/`angular.json` |
| Browser QA viewport matrix | **Not Run** | Chưa có UI/backend CRM để chạy; đợt 2026-12-22 docs-only |
| Backend test PostgreSQL/Redis | **Not Run** | Chưa có migration/entity/test CRM |
| Served==local header/md5 | **Not Run** | Chưa deploy build có CRM; sẽ chạy khi implementation + QA |
| Baseline tải trang CRM (DOMContentLoaded) | **Chưa có** | Ghi vào TR khi có build; không đặt ngưỡng blocking nếu Owner chưa chốt trong delta |
| Kết quả visual/touch | **Chưa có** | Chờ QA Dual-Mode |

### 8.3. Kết quả kiểm chứng thực tế (`TR-S14-001` 1.2 — QA Pass 2026-12-23)

| Hạng mục | Kết quả thực tế |
| :--- | :--- |
| Dual-Mode browser | 6 viewport (`1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844`): **169/169 Pass** (overflow 0, footer trong viewport, touch ≥40px, 0 `console.error`); flows E2E **84/84**; routes/context/cache **38/38**; module toggle **8/8**; smoke 13 màn cũ (0 overflow, 0 legacy request) |
| Static cache / served==local | **58/58 Pass** — served == image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 module `main.js` + 11 styles + crm i18n; token `c7c511cb9cb9192e`; đúng 1 header `Cache-Control`; `no-cache`/`immutable`; 404 module không SPA; fresh + warm + persistent + old-cache |
| Stable ID / i18n / Zero-Emoji | 22 màn/drawer: **9076 ID** (7646 `crm-*`), 0 ID trùng, 0 màn >1 `<h1>`, 0 raw key, 0 emoji, 0 `.spec.ts`; 5 bucket ID Customer 360 duy nhất; host vi/en 5028/5028, CRM vi/en 6614/6614 |
| Route alias (`DEV-S14-ROUTE-01`) | 4 root/alias → `/settings/apps/crm/home` `replace`, `overview=1`, `push=0`, không loop; `/apps/crm/settings` → `/settings/apps/crm/settings` `replace=1`; F5/Back/Forward đạt; deep link thắng bộ nhớ; context forget/invalid fallback Pass |
| Viewport thực tế | `390×844` `?filters=1` scroller 206px/footer 725–835; `840×700` scroller 467px (filters-open 406px); `911×433` 200/139; `840×560` 327/266; `1366×768` 304; `1440×1000` 536 — `BUG-822`/`BUG-823` Verified |
| Ảnh nghiệm thu | 83 ảnh mới 100% trong `08_testing/evidence/qa-2026-12-23-r2/` (83/83 md5 duy nhất; cross-dir md5 overlap 0), nhúng đủ `TR-S14-001` 1.2 |
| Not Run (TR 1.2) | XLSX export (deviation CSV-only); DOCX/HTML & VietQR visual; deep browser regression 10 module cũ (chỉ smoke 13 màn); cross-tenant UI browser; real Ionic device; real SMTP (mail mock) |
| Quan sát không tạo bug | ID cột/cell còn snake_case/UUID (`crm-lead-list-col-lead_code`, `crm-lead-list-cell-<uuid>-<col>`) — ổn định/duy nhất/ASCII, QA chọn `#id` được; đề nghị PM/Architect cân nhắc chuẩn hóa khi refactor |

---

## 9. Bộ Key i18n Mẫu & Copy Nghiệp Vụ

- Quy ước key: `<crm>.<screen>.<element>` (ví dụ `crm.lead.list.title`, `crm.lead.filter.status`, `crm.lead.table.col.code`, `crm.lead.context.convert`, `crm.lead.drawer.save`); enum `enum.crm.<enum_snake>.<value_snake>`; lỗi `crm.error.<code_lower_snake>`; thành công `crm.success.<code_lower_snake>`; module metadata `MODULE_CRM_NAME`, `MODULE_CRM_DESCRIPTION`; menu `CRM_MENU_*`, `CRM_SCREEN_TITLE`.
- 100% `vi.json`/`en.json` parity; không hardcode chuỗi; không copy kỹ thuật/emoji; sửa/xóa/thêm key đồng bộ cả hai ngôn ngữ + dictionary module (`plugins/crm/web/src/i18n/` merge vào `/modules/crm/i18n/`).

| Key | `vi` | `en` | Nhóm |
| :--- | :--- | :--- | :--- |
| `crm.home.title` | Tổng quan khách hàng | Customer overview | Header |
| `crm.home.info` | Theo dõi việc cần làm, cơ hội, đơn hàng và công nợ trong phạm vi bạn phụ trách. | Track tasks, opportunities, orders and receivables within your scope. | Tooltip |
| `crm.lead.list.title` | Khách hàng tiềm năng | Leads | Header |
| `crm.lead.header.btn_create` | Tạo tiềm năng | New lead | Action |
| `crm.lead.filter.status` | Trạng thái | Status | Filter |
| `crm.lead.table.col.code` | Mã tiềm năng | Lead code | Table |
| `crm.lead.context.convert` | Chuyển đổi khách hàng | Convert lead | Context menu |
| `crm.lead.drawer.title` | Thông tin khách hàng tiềm năng | Lead details | Drawer |
| `crm.lead.drawer.field.phone` | Điện thoại | Phone | Field |
| `crm.lead.drawer.btn.save` | Lưu | Save | Action |
| `crm.lead.list.empty` | Chưa có khách hàng tiềm năng trong phạm vi bạn xem. | No leads in your current scope. | Empty state |
| `crm.customer.list.title` | Khách hàng | Customers | Header |
| `crm.customer.detail.tab.overview` | Tổng quan | Overview | Tab |
| `crm.customer.detail.info` | Xem toàn bộ thông tin, đơn hàng, công nợ và yêu cầu hỗ trợ của khách hàng tại một nơi. | View profile, orders, receivables and support requests in one place. | Tooltip |
| `crm.opportunity.board.col.empty` | Chưa có cơ hội ở bước này. | No opportunities in this stage. | Empty state |
| `crm.quotation.drawer.btn.submit` | Gửi duyệt | Submit for approval | Action |
| `crm.order.drawer.btn.confirm` | Xác nhận đơn | Confirm order | Action |
| `crm.order.info.preorder` | Đơn được xác nhận trước khi có hàng; chưa giữ tồn kho đến khi hàng về. | The order is confirmed before stock arrives; stock is not reserved until goods arrive. | Tooltip |
| `crm.receivable.filter.aging_bucket` | Nhóm tuổi nợ | Aging bucket | Filter |
| `crm.receivable.table.col.remaining` | Còn phải thu | Outstanding | Table |
| `crm.rma.drawer.field.restocking_fee` | Phí khấu trừ | Restocking fee | Field |
| `crm.rma.drawer.field.restocking_fee_hint` | Khoản khấu trừ khi nhận lại hàng không nguyên vẹn. | Deduction when returned goods are not in original condition. | Hint |
| `crm.ticket.drawer.tab.sla` | Tiến độ xử lý | SLA progress | Tab |
| `crm.settings.title` | Cấu hình khách hàng | Customer settings | Header |
| `crm.settings.field.preorder_backorder` | Cho phép đặt trước khi chưa có hàng | Allow pre-order when out of stock | Field |
| `crm.settings.info.preorder` | Khi bật, đơn thiếu hàng có thể được xác nhận chờ hàng nhưng chưa giữ tồn kho. | When enabled, out-of-stock orders can be confirmed as backorders without reserving stock. | Tooltip |
| `enum.crm.sales_order_status.confirmed` | Đã xác nhận | Confirmed | Enum |
| `enum.crm.sales_order_status.confirmed_backorder` | Chờ hàng | Awaiting stock | Enum |
| `crm.error.credit_limit_exceeded` | Khách hàng đã vượt hạn mức công nợ. Cần duyệt ngoại lệ hoặc điều chỉnh đơn hàng. | The customer has exceeded the credit limit. An exception approval or order adjustment is required. | Error |
| `crm.error.order_insufficient_stock` | Kho không đủ hàng để giữ cho đơn này. Hãy chọn kho khác hoặc xem tồn kho gợi ý. | The warehouse does not have enough stock to reserve this order. Choose another warehouse or review suggested stock. | Error |
| `crm.success.sales_order_confirmed` | Đã xác nhận đơn hàng. | Order confirmed. | Success |
| `crm.referrer.tooltip` | Người giới thiệu được lưu để tham khảo trên hồ sơ khách hàng; không tự động tính hoa hồng. | The referrer is stored for reference on the customer profile; no commission is calculated automatically. | Tooltip |
| `crm.referrer.field.type` | Loại người giới thiệu | Referrer type | Field |
| `crm.referrer.field.employee` | Nhân viên giới thiệu | Referring employee | Field |
| `crm.referrer.field.account` | Khách hàng giới thiệu | Referring customer | Field |
| `crm.referrer.field.name` | Tên người giới thiệu | Referrer name | Field |
| `crm.referrer.field.phone` | Điện thoại người giới thiệu | Referrer phone | Field |
| `crm.referrer.field.note` | Ghi chú người giới thiệu | Referrer note | Field |
| `crm.referrer.inactive` | Không còn hiệu lực | No longer active | Badge |
| `crm.lead.table.col.referrer` | Người giới thiệu | Referrer | Table |
| `crm.customer.detail.referrer` | Người giới thiệu | Referrer | Detail |
| `crm.error.referrer_invalid` | Thông tin người giới thiệu chưa hợp lệ. Kiểm tra loại người giới thiệu và thông tin bắt buộc. | Referrer information is invalid. Check the referrer type and required details. | Error |
| `crm.error.referrer_self_reference` | Không thể chọn chính khách hàng này làm người giới thiệu. | A customer cannot refer itself. | Error |
| `enum.crm.referrer_type.none` | Không có | None | Enum |
| `enum.crm.referrer_type.employee` | Nhân viên | Employee | Enum |
| `enum.crm.referrer_type.customer` | Khách hàng | Customer | Enum |
| `enum.crm.referrer_type.other` | Khác | Other | Enum |

- Không đưa vào copy các từ khóa kỹ thuật (route/permission key/UUID/JSON/DB/cache/outbox/table/component...); khi cần giải thích quy tắc nghiệp vụ, dùng 1 câu ngắn + `app-info-tooltip`; key nào chỉ giải thích quy tắc giao diện thì xóa cả `vi`/`en` thay vì giữ tooltip vô nghĩa.

---

## 10. Liên Kết

- [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) · [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md)
- [DES-ARCH-S14-001](../architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-DB-S14-001](../db/01_DES-DB-S14-001_crm_database_design.md) · [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) · [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md)
- [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) · [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) · [TASK-816](../../07_items/TASK-816_crm_qa_retest_defect_fixes_round2.md) · [BUG-811](../../07_items/BUG-811_crm_form_schema_ui_entity_type_400.md) · [BUG-819](../../07_items/BUG-819_crm_info_banner_border_info_utility_missing.md) · [BUG-820](../../07_items/BUG-820_crm_customer360_ar_bucket_raw_key_duplicate_id.md) · [BUG-822](../../07_items/BUG-822_crm_840x700_table_scroll_region_below_200px.md) · [BUG-823](../../07_items/BUG-823_crm_mobile_filters_open_footer_clipped_scroller_zero.md) · [BUG-825](../../07_items/BUG-825_crm_doc_output_drawer_uuid_template_code_422.md)
- [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) · [agent_qa.md](../../../../../.agents/rules/agent_qa.md) · [CONF-S14-001](../../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md)
