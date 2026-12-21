# [DES-UI-S13-004] Thiết Kế Dùng Chung — Screen Header, Information Copy, Filter Toolbar & Form Layout (Toàn Bộ Module + Core)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | DES-UI-S13-004 / Thiết kế UI/UX dùng chung (Bước 06) / Sprint 13 — `sprint_13_plugin_inventory`, Follow-up 4 (2026-12-21); phạm vi: shared `@shared`, 10 module web, core settings/platform web, i18n dictionaries liên quan |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed** (`Self-reviewed`; PM gate DES/Dev follow-up 4 Pending; QA kiểm chứng Pending; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-21 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate follow-up 4 Pending; `sdlc-qa` chưa kiểm chứng |
| Đầu vào | [HANDOFF-S13-FOLLOWUP4-ARCH](../../07_items/00_HANDOFF-S13-FOLLOWUP4-ARCH.md) 0.1 · [BUG-790](../../07_items/BUG-790_duplicate_screen_title_subtitle_section_bar.md) 0.1 · [BUG-791](../../07_items/BUG-791_technical_rule_copy_in_user_facing_info.md) 0.1 · [BUG-792](../../07_items/BUG-792_filter_search_toolbar_misalignment.md) 0.1 · [BUG-793](../../07_items/BUG-793_form_drawer_layout_field_alignment.md) 0.1 · [FEAT-86](../../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) (đợt 2026-12-19) · [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) (Mục 9–12 bổ sung 2026-12-21) · [agent_ba.md](../../../../../.agents/rules/agent_ba.md) · [documentation_standards.md](../../../../../.agents/rules/documentation_standards.md) · [AGENTS.md](../../../../../AGENTS.md) · [DES-UI-S13-003](./03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 (nền, giữ lịch sử) · code baseline `bbd53771` + follow-up 3/4 working tree (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: HANDOFF-S13-FOLLOWUP4-ARCH 0.1, BUG-790..793 0.1, ui_ux_standards Mục 7–12, DES-UI-S13-003 0.1, DES-UI-S13-001/002 (tham chiếu ID canonical). Đọc tiếp (qua PM, không giao thẳng): `HANDOFF-S13-FOLLOWUP4-DEV` → Dev follow-up 4 → QA matrix + `TR-S13-001` bản kế tiếp → PM `REV-S13-010` |

> **Tính chất tài liệu:** Thiết kế **docs/rules/design only** cho 4 bug High toàn màn `BUG-790` (header lặp), `BUG-791` (copy kỹ thuật), `BUG-792` (filter/toolbar lệch), `BUG-793` (form/drawer lệch). Không sửa code, nginx/loader/build, DB/API/DTO, migration, TR/TP/evidence, BUG files, reading guide/guides/logs, `agent_qa.md` hay item status. Mọi thay đổi UI là **thiết kế mục tiêu**, chưa triển khai/kiểm chứng; `Đã kiểm chứng` chỉ là đọc code/tài liệu hiện hành, `Chưa kiểm chứng` là hành vi sẽ kiểm ở Dev/QA. Không tuyên bố `DES Approved`.

---

## 0. Quy ước & phạm vi

1. **Ngôn ngữ & định dạng:** tiếng Việt có dấu, Zero-Emoji; tên file/selector/input/output/ID/key i18n/route giữ ASCII đúng contract.
2. **Trạng thái nhận định:** `Đã kiểm chứng` = đọc trực tiếp code/tài liệu tại baseline nêu trên; `Chưa kiểm chứng` = theo contract thiết kế, Dev/QA phải xác nhận bằng code/chạy thật; `Đề xuất` = kiến nghị chờ PM/khách hàng.
3. **Phạm vi thay đổi sản phẩm (Dev follow-up 4 sẽ làm):**
   - Shared UI mới/sửa trong `src/frontend/shared/components/**` + `src/frontend/web/src/styles.css` + `components/index.ts` (tách `.html`/`.ts`, không inline template, không `.spec.ts`, không thư viện UI ngoài).
   - 10 module web: `plugins/{inventory,employee,workflow,form,organization,catalog,document-template,in-app-notification,office-webapp,attendance}/web/src/app/**` + i18n dictionaries.
   - Core web: `src/frontend/web/src/app/features/{settings,platform,dashboard,setup,forbidden,auth,public-form,public-kiosk,apps}/**` + `src/frontend/web/public/i18n/**`.
   - Copy/string i18n: host `public/i18n*`, module `web/src/i18n`, backend resource `META-INF/resources/i18n` nơi có; note `PublicFormPageResource` (không đổi API/DB).
4. **Ngoài phạm vi:** không đổi API/DB/DTO/enum backend; không migration; không đổi cơ chế module host/shadow DOM/BUG-789 cache-busting; không sửa mobile layout (shared component vẫn tương thích ngược; mobile dictionaries được quét copy theo Mục 10 rule nếu trùng key); không thêm route/query param mới bắt buộc (giữ route-driven state hiện có).
5. **Contract liên quan:** [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) Mục 9 (Screen Header), Mục 10 (Information Copy), Mục 11 (Filter & Toolbar), Mục 12 (Form Layout); [agent_ba.md](../../../../../.agents/rules/agent_ba.md) §4; [documentation_standards.md](../../../../../.agents/rules/documentation_standards.md) §7. Tài liệu này là contract chi tiết component + migration + tiêu chí QA đo được; nếu xung đột, ui_ux_standards là chuẩn bắt buộc và tài liệu này bổ sung cách thi hành.

---

## 1. Quyết định thiết kế chính

| ID | Quyết định | Lý do | Hệ quả |
| :--- | :--- | :--- | :--- |
| D1 | Tạo `app-page-header` + `app-info-tooltip` dùng chung cho mọi header màn hình trong shell; màn public/auth không shell vẫn đủ 1 `<h1>` + tối đa 1 subtitle/tooltip | BUG-790 lặp title/subtitle/section-bar/workspace label ở nhiều module; cần một nguồn markup duy nhất, giữ ID QA | Dev tạo 2 component mới, thay header ở mọi màn trong danh sách §7; bỏ breadcrumb/workspace-label/section-bar trùng |
| D2 | **Giữ** `app-filter-strip` cho dải chip lọc nhanh 1 dòng; **tạo mới** `app-filter-toolbar` + `app-filter-field` cho toolbar field có label/control | `filter-strip` là tablist chip cuộn ngang (attendance kiosk, document-template scope), không có label row/control/error slot; mở rộng nó thành lưới field sẽ phá consumer hiện có và trộn 2 trách nhiệm | Không phá `filter-strip`; mọi toolbar filter/search field chuyển sang `app-filter-toolbar` + `app-filter-field` |
| D3 | Giải phẫu field chuẩn do control sở hữu (`sharp-input/select/textarea/date-field/month-field/toggle/catalog-picker` + picker plugin đồng bộ class); `app-form-field` chỉ là wrapper cho nội dung phức hợp/tùy chỉnh; `app-input-group` cho hàng control + nút inline | Tránh lặp label/error slot khi control đã có cấu trúc; giữ tương thích ngược với hàng trăm consumer hiện có | Dev chuẩn hóa label row/control height/error slot ở control + theme classes; không bọc `app-form-field` quanh control đã có `[label]` |
| D4 | Chiều cao nút `h-8` desktop / ≥40px mobile được ép bởi **container hành động** (`app-page-header` actions, `app-filter-toolbar` actions, `app-input-group` action, `app-form-actions`, footer `app-drawer`, trigger `app-table-columns`) thay vì đổi toàn bộ `app-sharp-button` | Tránh làm cao nút hành động trong ô bảng dày (row 28–34px) và tránh hồi quy toàn hệ thống; vẫn đạt yêu cầu nút toolbar/form cùng chiều cao control | CSS wrapper `[&_button]:min-h-10 sm:[&_button]:h-8`; button ngoài các container trên (ví dụ trong ô bảng) giữ kích thước hiện tại |
| D5 | Copy Rule thi hành bằng: rule Mục 10 + scan regex i18n (mọi locale) + scan browser (innerText/title/aria-label/placeholder) + parity `i18n:check` | BUG-791 có chuỗi hardcode/lộ kỹ thuật nằm rải rác module + host dictionary + resource i18n; cần tiêu chí đo được, không chỉ sửa vài key ví dụ | Dev sửa key + delete key UI-only + sync dictionary build (host/module/resource); QA quét 0 hit theo Mục 10.3 |
| D6 | Giữ ID canonical hiện có cho `title`, `subtitle`, filter control; ID trùng bị bỏ (breadcrumb/section-bar/workspace label/duplicate h1) có bảng retired ID + replacement rõ trong §8 | QA script hiện dùng `#inventory-<screen>-title`...; không được phá selector luồng AC, nhưng không giữ phần tử lặp chỉ vì ID cũ | Dev giữ ID còn ý nghĩa; QA cập nhật script cho retired IDs theo bảng mapping §8 |
| D7 | Hỗ trợ **open Shadow DOM** (module host) mà không đổi cơ chế host: new components chỉ dùng Tailwind tokens/classes đã quét qua `@source '../../shared'`; không CSS `#id`; QA dùng selector xuyên open shadow | `module-web-component-loader` mount một số module trong open shadow root; CSS/ID/QA selector khác light DOM | Dev không thêm `<style>` inline/`#id`; QA ghi selector shadow-aware; rebuild đủ 10 module bundles + cache-bust token BUG-789 |

---

## 2. Contract component dùng chung

> **Quy tắc chung cho mọi component mới/sửa:** file `.ts` + `.html` riêng trong `src/frontend/shared/components/<folder>/`; export qua `src/frontend/shared/components/index.ts` (và `@shared`); signal `input()`/`output()`; **không** input tên `id`; input ID chuyên biệt (`hostId`, `titleId`, `subtitleId`, `infoId`, `fieldId`, `labelId`, `gridId`, `sectionId`, `actionsId`, `inputId`, `buttonId`, `panelId`); không sinh ID ngẫu nhiên; 100% i18n qua `TranslatePipe`/`I18nService`; Zero-Emoji; icon qua `app-icon`; không CSS target `#id`; không `<style>` inline mới; không thư viện ngoài.

### 2.1. `app-page-header` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/page-header/page-header.component.{ts,html}` / `app-page-header` |
| Inputs | `hostId = input<string>('')`; `titleId = input.required<string>()`; `titleKey = input<string>('')`; `titleText = input<string>('')`; `titleParams = input<Record<string, string \| number>>({})`; `subtitleId = input<string>('')`; `subtitleKey = input<string>('')`; `subtitleText = input<string>('')`; `subtitleParams = input<Record<string, string \| number>>({})`; `infoTooltipId = input<string>('')`; `infoTooltipKey = input<string>('')`; `infoTooltipParams = input<Record<string, string \| number>>({})` |
| Outputs | Không có |
| Slots | `<ng-content select="[page-header-actions]">` (nút hành động); không slot subtitle/tabs |
| Nội dung template | `<header [attr.id]="hostId() \|\| null" class="flex min-w-0 shrink-0 flex-wrap items-start justify-between gap-2 border-b border-default bg-surface px-2 py-1.5 sm:px-3">` chứa trái: `<h1 [attr.id]="titleId()" class="min-w-0 truncate text-sm font-semibold uppercase tracking-wider leading-5 text-ink">` + `app-info-tooltip` (nếu `infoTooltipKey` và không có subtitle); dưới `h1`: `<p [attr.id]="subtitleId() \|\| null" class="truncate text-[11px] leading-4 text-muted" [attr.title]="resolvedSubtitle()">` (nếu subtitle); phải: `<div class="flex shrink-0 flex-wrap items-center gap-1 [&_button]:min-h-10 sm:[&_button]:h-8"><ng-content select="[page-header-actions]"></ng-content></div>` |
| Thứ tự ưu tiên text | Tiêu đề: `titleKey` nếu non-empty (dịch với `titleParams`), ngược lại `titleText`. Subtitle: `subtitleKey` nếu non-empty, ngược lại `subtitleText`. Nếu cả `titleKey` và `titleText` rỗng: dev error (QA static check bắt; không render h1 rỗng) |
| Quy tắc 1 subtitle/tooltip | Nếu subtitle non-empty (`subtitleKey` hoặc `subtitleText`): render subtitle, **không** render info icon dù có `infoTooltipKey`. Nếu không subtitle và có `infoTooltipKey`: render `app-info-tooltip` với `[infoId]="infoTooltipId()"`. Nếu không cả hai: chỉ `h1`. Runtime không throw/không `console.error` |
| ID forwarding | `hostId` → `<header>`; `titleId` → đúng `<h1>`; `subtitleId` → đúng `<p>` subtitle; `infoTooltipId` → `app-info-tooltip` host span; không đặt ID lên host component |
| A11y | `h1` có `[attr.aria-describedby]="showSubtitle() ? (subtitleId() \|\| null) : null"`; subtitle có `title` nếu truncate; info tooltip có `title` + `aria-label` đã dịch |
| i18n keys | Không có key nội bộ; consumer truyền `titleKey`/`subtitleKey`/`infoTooltipKey` đã tồn tại hoặc thêm mới theo quy trình; không hardcode text |
| Trạng thái | Không có loading/empty/error; header luôn render khi màn có quyền; màn forbidden dùng header của chính màn forbidden (`core-forbidden-title` giữ) |
| Kích thước | Header không subtitle: ~44–48px desktop (py-1.5=12px + h1 20px + border); có subtitle: ~64px; subtitle luôn 1 dòng (`truncate`) |
| Backward compat | Component mới; thay thế markup header cũ; giữ ID cũ qua `titleId`/`subtitleId` |

### 2.2. `app-info-tooltip` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/info-tooltip/info-tooltip.component.{ts,html}` / `app-info-tooltip` |
| Inputs | `infoId = input<string>('')`; `tooltipKey = input.required<string>()`; `tooltipParams = input<Record<string, string \| number>>({})` |
| Outputs | Không có |
| Nội dung template | `<span [attr.id]="infoId() \|\| null" role="img" [attr.title]="tooltipText()" [attr.aria-label]="tooltipText()" class="inline-flex h-4 w-4 shrink-0 items-center justify-center text-muted"><app-icon name="info" size="xs" [decorative]="true" /></span>`; `tooltipText()` = `i18n.t(tooltipKey(), tooltipParams())` |
| Tính tương tác | Phần tử hiển thị thụ động (không phải button/link, không focusable); tooltip bằng `title` + `aria-label`; không mở popover; không yêu cầu vùng chạm 40px (không phải control) |
| Quy tắc nội dung | `tooltipKey` phải là copy nghiệp vụ theo ui_ux_standards Mục 10; cấm dùng cho rule giao diện; nếu không có nội dung nghiệp vụ thì không render component và xóa key |
| ID | `infoId` forward host span; consumer truyền ID ổn định (`<space>-info`, `<space>-sticky-info` nếu giữ cho QA); không input tên `id` |

### 2.3. `app-filter-toolbar` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/filter-toolbar/filter-toolbar.component.{ts,html}` / `app-filter-toolbar` |
| Inputs | `hostId = input.required<string>()`; `ariaLabelKey = input<string>('COMMON_FILTERS')`; `columns = input<FilterToolbarColumns>('auto')` với `type FilterToolbarColumns = 'auto' \| 1 \| 2 \| 3 \| 4` |
| Outputs | Không có |
| Slots | Default slot: các `app-filter-field` (hoặc field khác đã theo chuẩn); `<ng-content select="[filter-actions]">`: nút hành động toolbar (`app-sharp-button size="sm" shape="sharp"`) |
| Template | `<section [attr.id]="hostId()" [attr.aria-label]="ariaLabelKey() \| translate" class="flex min-w-0 shrink-0 flex-col gap-1.5 border-b border-default bg-surface p-2 lg:flex-row lg:items-start">` chứa `<div class="grid min-w-0 flex-1 items-start gap-1.5" [ngClass]="gridClass()"><ng-content></ng-content></div>` và `<div [id]="hostId() + '-actions'" class="flex shrink-0 flex-wrap items-center justify-end gap-1.5 empty:hidden max-sm:w-full [&_button]:min-h-10 max-sm:[&_button]:w-full sm:[&_button]:h-8" [ngClass]="labelRowOffset() ? 'lg:pt-5' : ''"><ng-content select="[filter-actions]"></ng-content></div>` |
| Grid classes | `auto` → `grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4`; `1` → `grid-cols-1`; `2` → `grid-cols-1 sm:grid-cols-2`; `3` → `grid-cols-1 sm:grid-cols-2 lg:grid-cols-3`; `4` → `grid-cols-1 sm:grid-cols-2 lg:grid-cols-4` (chuỗi class tĩnh trong TS để Tailwind quét) |
| Căn actions | `lg:pt-5` = 20px = label row 16px + gap 4px để nút thẳng hàng control row; mobile: actions xuống hàng riêng full-width (`max-sm:w-full`), nút full-width ≥40px; không `items-end` lệch theo error slot |
| Trạng thái | Không loading/empty/error nội bộ; consumer không render toolbar nếu không có filter; không giữ state; filter state vẫn đọc/ghi URL ở consumer |
| ID | `hostId` root (giữ `<space>-filters` cũ), `hostId + '-actions'` cho vùng nút; nút con giữ `buttonId` của consumer; không ID trùng |
| i18n | `ariaLabelKey` mặc định `COMMON_FILTERS` (key mới, xem §3.4); nhãn field/nút do consumer truyền key |
| Responsive | Mobile 1 cột; `sm` 2 cột; `lg` 3 cột; `xl` 4 cột; field rộng có thể `class="sm:col-span-2"` trên `app-filter-field` host; tổng thể không tràn ngang `overflow=0` |

### 2.4. `app-filter-field` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/filter-field/filter-field.component.{ts,html}` / `app-filter-field` |
| Inputs | `fieldId = input<string>('')`; `labelKey = input<string>('')`; `labelId = input<string>('')`; `forId = input<string>('')`; `required = input<boolean>(false)`; `infoTooltipKey = input<string>('')`; `infoTooltipId = input<string>('')`; `hintKey = input<string>('')`; `error = input<string \| null>(null)`; `errorId = input<string>('')` |
| Outputs | Không có |
| Template | Root `<div [attr.id]="fieldId() \|\| null" class="flex min-w-0 flex-col gap-1">`; label row `flex h-4 min-w-0 items-center gap-1` (có `labelKey`: `<label [attr.id]="labelId() \|\| null" [attr.for]="forId() \|\| null" class="min-w-0 flex-1 truncate text-[11px] font-medium leading-4 text-ink">` + required `*` `text-danger aria-hidden="true"`; `infoTooltipKey` → `app-info-tooltip`; không label thì render spacer `<span class="h-4 min-w-0 flex-1" aria-hidden="true"></span>` để giữ cột); control row `<div class="flex min-w-0 items-stretch gap-1.5"><ng-content></ng-content></div>`; message row `<p [attr.id]="messageElementId()" [attr.title]="messageText() \|\| null" [attr.aria-hidden]="messageText() ? null : 'true'" role="alert" class="h-[18px] overflow-hidden truncate text-[11px] leading-[18px]" [class.text-danger]="hasError()" [class.text-muted]="!hasError()">{{ messageText() }}</p>` |
| Message | `messageText()` = `error` (danger) nếu có, ngược lại `hintKey` dịch (muted), ngược lại rỗng; message row **luôn** giữ `h-[18px]` để mọi field cao bằng nhau; `messageElementId()` = `errorId()` nếu có, ngược lại `fieldId() + '-error'`, ngược lại `forId() + '-filter-error'`, ngược lại `null` |
| Control bên trong | Bắt buộc dùng shared control với `[reserveErrorSpace]="false"`, **không** truyền `[label]`/`[error]`/`[hint]` (tránh lặp); lỗi/hint đặt ở `app-filter-field`; `forId` trỏ tới `inputId` control; toggle/checkbox đặt control trong control row |
| Tổng chiều cao | Desktop: label 16 + gap 4 + control 32 + gap 4 + message 18 = **74px** (±1px); Mobile control 40 → **82px** (±1px); không đổi khi lỗi/hint xuất hiện |
| ID | `fieldId` giữ `<space>-filter-<key>-field`; `labelId` giữ `<space>-filter-<key>-label`; `errorId` ổn định không trùng; consumer truyền tường minh |
| i18n | `labelKey`, `hintKey`, `infoTooltipKey` qua `TranslatePipe`; `error` là chuỗi đã dịch từ i18n của màn (không hardcode tiếng Việt trong component) |

### 2.5. `app-form-grid` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/form-grid/form-grid.component.{ts,html}` / `app-form-grid` |
| Inputs | `gridId = input<string>('')`; `columns = input<FormGridColumns>('2')` với `type FormGridColumns = 1 \| 2 \| 3` |
| Outputs | Không có |
| Template / classes | `<div [attr.id]="gridId() \|\| null" [class]="gridClasses()"><ng-content></ng-content></div>`; `gridClasses()`: `1` → `grid min-w-0 items-start gap-1.5 grid-cols-1`; `2` → `grid min-w-0 items-start gap-1.5 grid-cols-1 sm:grid-cols-2`; `3` → `grid min-w-0 items-start gap-1.5 grid-cols-1 sm:grid-cols-2 lg:grid-cols-3` |
| Field span | Consumer đặt class trên phần tử con trực tiếp: `class="sm:col-span-2"` hoặc `class="lg:col-span-3"`; field luôn `min-w-0`; cấm `items-center`/`items-end` trên grid |
| Gap | `gap-1.5` = 6px cả `gap-x` và `gap-y`; không override per-screen trừ ghi rõ trong DES con |
| Trạng thái | Không loading/empty/error nội bộ; form có nhiều section dùng nhiều `app-form-grid` trong `app-form-section` |

### 2.6. `app-form-field` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/form-field/form-field.component.{ts,html}` / `app-form-field` |
| Inputs | `fieldId = input<string>('')`; `labelKey = input<string>('')`; `labelId = input<string>('')`; `forId = input<string>('')`; `required = input<boolean>(false)`; `infoTooltipKey = input<string>('')`; `infoTooltipId = input<string>('')`; `hintKey = input<string>('')`; `error = input<string \| null>(null)`; `errorId = input<string>('')`; `reserveErrorSpace = input<boolean>(true)` |
| Outputs | Không có |
| Mục đích | Wrapper field chuẩn cho nội dung phức hợp/tùy chỉnh: nhóm toggle/radio, cặp read-only, nội dung ngoài control; **không** bọc quanh control đã render field (`sharp-input/select/textarea/date-field/month-field/toggle/catalog-picker` có `[label]`) |
| Template | Root `flex min-w-0 flex-col gap-1`; label row `h-4` (label + required + info tooltip, hoặc spacer nếu không label); content `<div class="min-w-0"><ng-content></ng-content></div>`; message row `p h-[18px]` id = `errorId() \|\| (fieldId() ? fieldId() + '-error' : null)`; nội dung = `error` (danger) nếu có, ngược lại `hintKey` (muted) nếu có; `[class.hidden]="!reserveErrorSpace() && !hasMessage()"` (mặc định form dự trữ 18px) |
| A11y | `forId` cho control đơn; với nhóm, consumer đặt `role="group"` + `[attr.aria-labelledby]="labelId"`; `errorId` + `role="alert"`; `aria-describedby` trỏ `errorId` ở control/nhóm |
| Content bên trong | Nếu chứa `app-input-group`: truyền `[labelRowOffset]="false"` cho group; control trong group không label/error; nếu chứa các control đã có label thì không dùng `app-form-field` |

### 2.7. `app-form-section` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/form-section/form-section.component.{ts,html}` / `app-form-section` |
| Inputs | `sectionId = input<string>('')`; `titleKey = input<string>('')`; `titleId = input<string>('')`; `infoTooltipKey = input<string>('')`; `infoTooltipId = input<string>('')` |
| Outputs | Không có |
| Template | Root `<section [attr.id]="sectionId() \|\| null" class="flex min-w-0 flex-col gap-1.5">`; heading row `flex h-4 min-w-0 items-center gap-1`; `<h3 [attr.id]="titleId() \|\| null" class="min-w-0 truncate text-[11px] font-semibold uppercase tracking-wider leading-4 text-muted">{{ titleKey() \| translate }}</h3>` (nếu `titleKey`); `app-info-tooltip` nếu `infoTooltipKey`; content `<ng-content></ng-content>` |
| Border/padding | Component không tự thêm border/padding; consumer đặt class trên host (`class="border border-default p-1.5"`) hoặc bọc ngoài; luôn giữ heading typography/location thống nhất |
| Heading level | Luôn `<h3>`, không `<h1>`/`<h2>`; không dùng làm title màn |

### 2.8. `app-input-group` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/input-group/input-group.component.{ts,html}` / `app-input-group` |
| Inputs | `hostId = input<string>('')`; `labelRowOffset = input<boolean>(true)` |
| Outputs | Không có |
| Slots | Default: control(s) (`app-sharp-input/select/date-field/...`, mỗi control consumer gắn `class="min-w-0 flex-1"` hoặc bọc div tương đương); `<ng-content select="[input-group-action]">`: nút `app-sharp-button size="sm" shape="sharp"` |
| Template | `<div [attr.id]="hostId() \|\| null" class="flex min-w-0 flex-col gap-1.5 sm:flex-row sm:items-start"><div class="flex min-w-0 flex-1 flex-col items-stretch gap-1.5 sm:flex-row sm:items-start"><ng-content></ng-content></div><div class="flex min-w-0 shrink-0 flex-col items-stretch gap-1.5 max-sm:w-full sm:flex-row sm:items-center max-sm:[&_button]:w-full [&_button]:min-h-10 sm:[&_button]:h-8" [ngClass]="labelRowOffset() ? 'sm:pt-5' : ''"><ng-content select="[input-group-action]"></ng-content></div></div>` |
| Căn chỉnh | `labelRowOffset=true`: sibling field có label row 16px + gap 4px = `sm:pt-5` (20px) đưa nút trùng top control row; `false`: dùng khi nằm trong `app-form-field`/`app-filter-field` (label do wrapper sở hữu) hoặc control không label |
| Hành vi | Không state; desktop 1 hàng không wrap; mobile control xếp dọc, nút full-width ≥40px; nút không rớt/không bị footer cắt; error slot của control sibling vẫn dự trữ 18px nên nút không lệch khi lỗi; nếu group nằm trong `app-form-field`, control con truyền `reserveErrorSpace=false` và field hiển thị lỗi |
| ID | `hostId` root (nếu cần QA); nút/control giữ ID consumer truyền; nếu group có nhiều control, consumer truyền `inputId` riêng từng control |

### 2.9. `app-form-actions` (mới)

| Thuộc tính | Contract |
| :--- | :--- |
| File / selector | `src/frontend/shared/components/form-actions/form-actions.component.{ts,html}` / `app-form-actions` |
| Inputs | `actionsId = input<string>('')`; `align = input<'end' \| 'start' \| 'between'>('end')` |
| Outputs | Không có |
| Template | `<div [attr.id]="actionsId() \|\| null" class="flex min-w-0 w-full flex-wrap items-center gap-1.5 [&_button]:min-h-10 sm:[&_button]:h-8" [ngClass]="justifyClass()"><ng-content></ng-content></div>`; `justifyClass()`: `end` → `justify-end`, `start` → `justify-start`, `between` → `justify-between` |
| Ràng buộc nền/viền | **Không** thêm `bg-*`, `border-t`, `p-*` (giữ Drawer Footer Invariant Mục 3); khi đặt trong `<div drawer-footer>` hoặc `<app-form-actions drawer-footer>` không tạo 2 lớp nền/viền |
| Thứ tự nút | Trái → phải: hành động phụ (outline/ghost), Hủy/Đóng (outline), hành động chính (primary) **cuối cùng bên phải**; tối đa 1 primary; view-only mode: Đóng/Thao tác phụ giữ phải |
| Footer không che nội dung | Với `app-drawer`: thân drawer `pb-8` (32px) + footer là sibling trong flex column (không overlap); với form có footer sticky: vùng cuộn `pb-[calc(5rem+env(safe-area-inset-bottom))]` hoặc `scroll-pb-24`; QA cuộn tối đa kiểm field/nút cuối `bottom <= footer.top - 4px` |

### 2.10. Shared component hiện có — thay đổi (tương thích ngược)

> Tất cả thay đổi giữ input/ID cũ còn dùng; input mới đều optional trừ ghi rõ. Không đổi selector, không đổi tên file. Mobile app dùng shared control vẫn hoạt động (vùng chạm 40px được giữ/tăng).

| Component | Thay đổi contract | ID / tương thích |
| :--- | :--- | :--- |
| `app-sharp-input` | Label row cố định `flex h-4 items-center justify-between gap-1`; `label` `truncate text-[11px] font-medium leading-4 text-ink`; required `*` `text-danger`; `hint` phía phải `max-w-[55%] truncate text-[10px] leading-4 text-muted` + `[attr.title]="hint()"`; thêm `infoTooltipKey = input<string>('')`, `infoTooltipId = input<string>('')`; input class `h-10 sm:h-8` (mobile 40 / desktop 32); giữ error slot `h-[18px]` + `reserveErrorSpace` + `aria-invalid`/`aria-describedby` hiện có | Giữ `inputId`, legacy `id`, `errorId`, `-error`; new code dùng `inputId`; khi dùng trong `app-filter-field`: truyền `[reserveErrorSpace]="false"`, không `label`/`hint`/`error` |
| `app-sharp-select` | Như `app-sharp-input` (label row/hint/info); `select` class `h-10 sm:h-8`; `SelectOption` thêm `id?: string` (optional) forward `[attr.id]="option.id \|\| null"` để giữ option ID QA; giữ error slot 18px | Giữ `inputId`, `id`, `errorId`; option cũ không có `id` vẫn chạy |
| `app-sharp-textarea` | Label row/hint/info như input; `textarea` `min-h-10` (không ép h-8); error slot 18px | Giữ `inputId`, `errorId`, `reserveErrorSpace` |
| `app-sharp-toggle` | Thêm `label = input<string>('')`, `labelId = input<string>('')`, `required = input<boolean>(false)`, `hint = input<string>('')`, `infoTooltipKey = input<string>('')`, `infoTooltipId = input<string>('')`, `error = input<string \| null>(null)`, `errorId = input<string>('')`, `reserveErrorSpace = input<boolean>(true)`. Nếu `label` non-empty: render field anatomy (label row h-4 + control row `flex min-h-10 sm:h-8 items-center gap-2` + error slot 18px); nếu rỗng: giữ legacy button-only (consumer cũ). Button hit area `h-10 w-10 sm:h-8 sm:w-8` (track visual `h-4 w-7` giữ nguyên), `aria-labelledby` khi có `labelId`, `aria-describedby` error; giữ `size` (`sm`/`touch`) và `ariaLabel`/`title` | Giữ `buttonId`, `checked`, `size`; consumer mới dùng `label`/`labelId` và bỏ `<span>`/`<div class="flex items-center">` bọc ngoài |
| `app-date-field` | Thêm `label = input<string>('')`, `required = input<boolean>(false)`, `hint = input<string>('')`, `infoTooltipKey = input<string>('')`, `infoTooltipId = input<string>('')`, `reserveErrorSpace = input<boolean>(true)`. Render label row h-4 khi có `label`; input `h-10 sm:h-8 w-full pe-9`; picker button `h-10 w-10 sm:h-7 sm:w-7` đặt trong control; error slot 18px `[class.hidden]="!reserveErrorSpace() && !error()"`; giữ `ariaLabel` | Giữ `inputId`, `-picker`, `-native`, `-error`; consumer đang bọc `<label>` ngoài chuyển sang `label` input hoặc `app-filter-field` |
| `app-month-field` | Như `app-date-field` (label/required/hint/info/reserve, `h-10 sm:h-8`, picker 40px mobile) | Giữ `inputId`, `-picker`, `-native`, `-error` |
| `app-catalog-picker` | Thêm `label = input<string>('')`, `required = input<boolean>(false)`, `hint = input<string>('')`, `infoTooltipKey = input<string>('')`, `infoTooltipId = input<string>('')`, `error = input<string \| null>(null)`, `errorId = input<string>('')`, `reserveErrorSpace = input<boolean>(true)`. Bọc chuẩn field: label row h-4 + control wrapper `min-h-10 sm:h-8` (inner chips wrap, padding gọn) + error slot 18px; `optionsError` vẫn trong dropdown; giữ chips/remove/clear/toggle `min-h-10 min-w-10` mobile | Giữ root `[id]="inputId() + '-host'"`, input `inputId`, `-list`, option IDs; không phá chọn đơn/đa/free-text/inline save |
| `app-table-columns` | Trigger button `h-10 sm:h-8` (mobile 40 / desktop 32) để thẳng hàng toolbar/actions; giữ panel/checkbox/order controls | Giữ `buttonId`, `panelId`, `toggleIdPrefix`, `moveUpIdPrefix`, `moveDownIdPrefix` |
| `app-filter-strip` | Giữ dải chip 1 dòng; item button thêm `max-sm:min-h-10`; scroll buttons `h-10 w-10 sm:h-7 sm:w-6`; giữ keyboard/aria/scroll | Giữ `idPrefix` (`-item-<key>`, `-scroll-left/right`), `filter-strip-scroll`; không dùng thay `app-filter-toolbar` |
| `app-drawer` | Thân drawer `p-4 pb-8` (thêm `pb-8` để field/nút cuối không sát footer); footer wrapper giữ nguyên `Drawer Footer Invariant` + thêm `[&_button]:min-h-10 sm:[&_button]:h-8`; giữ title `<h2>`, close button, focus trap | Giữ `panelId`, `-title`, `-close`, `[drawer-footer]`; không thêm nền/viền vào slot |
| `src/frontend/web/src/styles.css` | Mở rộng media `max-width: 639px` cho `app-date-field input:not([type='date'])`, `app-month-field input:not([type='month'])`, `app-catalog-picker input`, `app-catalog-picker button`, `app-filter-toolbar` chip/toggle nếu thiếu; giữ rule hiện có cho `sharp-input/select/textarea/toggle/button` | Chỉ selector tag/class (không `#id`); không đổi token/theme |
| `src/frontend/shared/components/index.ts` | Export `PageHeaderComponent`, `InfoTooltipComponent`, `FilterToolbarComponent`, `FilterFieldComponent`, `FormGridComponent`, `FormFieldComponent`, `FormSectionComponent`, `InputGroupComponent`, `FormActionsComponent` | `@shared` re-export qua `shared/index.ts` hiện có; module coach import từ `@shared` |

### 2.11. Quy tắc ID & accessibility chung cho component mới

- Không khai báo input tên `id`; mọi ID truyền qua input chuyên biệt; host element không tự gắn `id` (trừ khi chính host là root được consumer gán qua `hostId`/`fieldId`/`gridId`/`sectionId`/`actionsId`).
- Button/nút trong các component dùng `app-sharp-button` với `buttonId`; label dùng `<label for>` bound tới `forId`/`controlId`; nhóm dùng `role="group"` + `aria-labelledby=labelId`; lỗi dùng `role="alert"` + `aria-describedby`; required dùng `[required]` trên control + `*` `aria-hidden="true"` + label text không chứa ký tự trang trí khác.
- Không dùng `Math.random()`/uuid cho ID/`for`/aria; không dùng text i18n làm ID.
- Mọi nội dung text lấy từ i18n key hoặc dữ liệu nghiệp vụ đã có; không hardcode tiếng Việt/Anh trong component; params dùng `{name}` và `TranslatePipe`/`I18nService.t`.
- Không tạo `.spec.ts`; không inline template; không thêm thư viện UI thứ 3.

---

## 3. Screen Header Rule (BUG-790) — áp dụng & di trú

### 3.1. Mẫu sử dụng chuẩn

Ví dụ cho màn danh sách inventory (`inventory-data-view`), giữ ID canonical:

```html
<app-page-header
  [hostId]="hostId() + '-header'"
  [titleId]="hostId() + '-title'"
  [titleKey]="config().titleKey"
  [subtitleId]="hostId() + '-subtitle'"
  [subtitleText]="subtitleText()"
>
  <ng-container page-header-actions>
    <!-- giữ nguyên các app-sharp-button ID hostId + '-btn-...', app-table-columns, refresh -->
  </ng-container>
</app-page-header>
```

- Bỏ hoàn toàn khối `[id]="hostId() + '-breadcrumb'"`, `[id]="hostId() + '-sticky-info'"` và nhánh `@else` `[id]="hostId() + '-section-bar'"`; giữ tối đa 1 subtitle ngắn (`subtitleText()` đã bỏ tiền tố lặp title nếu cần) hoặc thay bằng info tooltip nghiệp vụ. Không giữ phần tử ẩn/`sr-only` để bảo toàn ID đã retire.
- Với màn có tiêu đề động (document-template studio, form title): truyền `[titleText]="summary()?.name || ('doctpl.common.none' | translate)"` + `titleId` ổn định; không dùng dữ liệu làm ID.
- Với màn có hành động nút ở header: đặt tất cả trong `[page-header-actions]` (không tự dựng div giấy `items-start` khác); nút giữ `size="sm" shape="sharp"` + `buttonId`; wrapper của `app-page-header` ép `h-8` desktop / ≥40px mobile.
- Meta phụ (ví dụ `inventory-home-generated-at`, warehouse context selector): **không** biến thành subtitle thứ hai; đặt trong `[page-header-actions]` (hoặc toolbar filter ngay dưới nếu là filter control) và giữ ID; không lặp title.
- Trang không có shell (auth/login/register/reset/verify-2fa/select-tenant/public kiosk/public form/verify): vẫn đảm bảo 1 `<h1>` cấp trang; nếu giữ markup card riêng thì chuyển heading hiện có (`h2`) thành `h1` + class tương đương, không thêm subtitle trùng; form-fill đổi các heading section từ `<h1>` sang `<h2>`/`<h3>`.

### 3.2. Quy tắc bỏ phần trùng theo màn (tóm tắt)

| Màn/khu vực | Hiện tượng đã kiểm chứng | Thiết kế mục tiêu |
| :--- | :--- | :--- |
| `inventory-data-view` (SKU, kho, tồn, phiếu, báo cáo, audit...) | breadcrumb `PLUGIN_INVENTORY_TITLE` + `<h1>` title + subtitle + info `sticky` + section-bar lặp subtitle | Dùng `app-page-header`: 1 `<h1>` `hostId-title`; 1 subtitle ngắn `hostId-subtitle` (bỏ nếu muốn gọn) hoặc info tooltip nghiệp vụ; bỏ breadcrumb, sticky-info, section-bar; giữ tabs + filters + actions |
| `inventory-home` | `<h1>` + info tooltip + breadcrumb `PLUGIN_INVENTORY_TITLE` + generated_at + warehouse select native | `app-page-header` title `inventory-home-title` + info tooltip `inventory-home-info` (tooltip nghiệp vụ `inventory.home.tooltip` giữ, đã rà copy); bỏ breadcrumb `inventory-home-breadcrumb`; generated_at là meta trong actions; warehouse picker chuyển thành `app-filter-field` trong `app-filter-toolbar` (giữ ID `inventory-home-warehouse-picker` + option ID) |
| `inventory-policy` | `<h1>` + info tooltip `inventory-policy-sticky-info` + header tự dựng | `app-page-header` title `inventory-policy-title` + info tooltip (tooltip nghiệp vụ `inventory.policy.tooltip`, rà từ "tenant" → "doanh nghiệp" nếu phù hợp); giữ nút audit trong actions |
| `inventory-list-screen`, `inventory-audit-screen` | Header/filter tự dựng một phần, tab/sub-tab | Header dùng `app-page-header`; các nhãn nhóm/tab giữ `app-tab-strip`; bỏ heading/section lặp |
| `employee-screen` | Workspace label `PLUGIN_EMPLOYEE_WORKSPACE` + `<h1>` + subtitle `headerSubtitleKey` + tab trùng subtitle + section/hint | `app-page-header` title mới `employee-screen-title` (key `PLUGIN_EMPLOYEE_TITLE`); bỏ workspace label; bỏ subtitle nếu trùng tab active hoặc viết lại 1 câu nghiệp vụ khác (ví dụ quản lý hồ sơ nhân sự); KPI giữ là dữ liệu (không header); tabs giữ |
| `workflow-screen` | Workspace label + `<h1>` + help-circle tooltip + KPI row + tabs | `app-page-header` `titleId="workflow-screen-title"` + info tooltip giữ ID cũ `workflow-screen-icon-2` (tooltip nghiệp vụ `PLUGIN_WORKFLOW_SUBTITLE`); bỏ workspace label; KPI row đặt ngoài header (dữ liệu); tabs giữ; các heading con trong form/drawer là h2/h3 |
| `form-screen`, `form-fill` | Workspace label + `<h1>` + help tooltip + KPI + tabs; form-screen có thêm 2 `<h1>` section; form-fill có 3 `<h1>` (thanks/title/section) | `app-page-header` `form-screen-title` + info tooltip giữ ID `form-screen-icon-2`; bỏ workspace label; KPI ngoài header; section trong builder/form-fill đổi sang `<h2>`/`<h3>`; form-fill mỗi trạng thái hiển thị đúng 1 `<h1>` |
| `organization` (`org-screen`, `org-structure`) | `org-screen` có `<h1>ORGANIZATION_STRUCTURE</h1>` + subtitle `ORGANIZATION_CHART` trùng tab structure; `org-structure` có `<h1>` trùng lặp | `org-screen` dùng `app-page-header` title `organization-org-screen-title` (`ORGANIZATION_STRUCTURE`); bỏ subtitle trùng tab (tab `organization-org-screen-tab-structure` giữ); `org-structure` bỏ `<h1>`, giữ hàng nút thêm phòng ban/chi nhánh (ID `organization-org-structure-btn-1/2`) như toolbar phải, không heading lặp |
| `catalog-admin` | `<h1>` + subtitle `CATALOG_SYSTEM_NOTICE` (system scope) + cột aside heading h2 | `app-page-header` title `catalog-admin-title`; subtitle chỉ giữ khi system-scope thật sự cần và không trùng tab/nav (nếu giữ dùng `subtitleId="catalog-admin-subtitle"`); aside headings giữ `<h2>` `catalog-types-title`/`catalog-items-title` |
| `document-template` pages | `template-registry` có h1; `batch-jobs`/`mail-log`/`output-history`/`settings`/`studio`/`verify` không có hoặc thiếu header chuẩn | Thêm `app-page-header` cho từng page (`titleId` mới: `doctpl-templates-title`, `doctpl-batch-jobs-title`, `doctpl-mail-log-title`, `doctpl-output-history-title`, `doctpl-settings-title`, `doctpl-studio-title`, `doctpl-verify-title`); nếu h1 trùng nhãn tab shell đang active → rút gọn/đổi nhãn tab hoặc title để không trùng chuỗi; studio dùng `titleText` tên mẫu |
| `in-app-notification` | `<h1>` + subtitle unread count + nút | `app-page-header` title `in-app-notification-title` (key `PLUGIN_IN_APP_NOTIFICATION_MENU`); subtitle unread count là dữ liệu trạng thái, giữ qua `subtitleKey` có params hoặc đưa vào KPI/badge nếu không muốn subtitle; không lặp title |
| `office-webapp` | `<h1>office.workspace.title</h1>` + hint paragraph `office.workspace.hint`; titlebar/panel heading riêng | Trạng thái start (không document): `app-page-header` title `office-webapp-title` + tối đa 1 subtitle ngắn hoặc info tooltip (copy nghiệp vụ đã rà); titlebar/panel dùng `<h2>`/`<strong>`, không `<h1>`; khi có document, titlebar hiển thị tên tệp (không phải `<h1>` thứ hai) |
| `attendance-screen` | 3 `<h1>` ở 3 nhánh loại trừ nhau (access denied kiosk, kiosk terminal, workspace) | Giữ đúng 1 `<h1>` hiển thị trên mỗi nhánh; workspace dùng `app-page-header` `titleId="attendance-screen-title"` + info tooltip giữ ID cũ `attendance-screen-icon-3` (copy nghiệp vụ); kiosk/access denied giữ `<h1>` riêng của nhánh (không render đồng thời); heading khác hạ xuống h2/h3 |
| Core settings (`module-admin`, `roles`, `sample-records`, `system`, `setup`, `dashboard`) | Hầu hết có `<h1>` không ID; `roles` (role-matrix) **không có h1**; system có subtitle `SETTINGS_SYSTEM_HINT` | Dùng `app-page-header` cho tất cả; thêm ID ổn định theo prefix màn hình (ví dụ `module-admin-title`, `settings-roles-title`, `settings-sample-records-title`, `settings-system-title`, `setup-title`, `dashboard-title`); `roles` thêm header mới; system giữ subtitle nghiệp vụ ngắn hoặc info tooltip; bỏ heading lặp nếu có |
| Core platform (`admins`, `audit-logs`, `health`, `modules`, `notification-settings`, `tenants`, `users`, `change-password`) | Mỗi màn có `<h1>` nhưng không ID, style/khối header khác nhau; `tenant-list` trộn filter vào header | Dùng `app-page-header` với ID `<prefix>-title` (ví dụ `platform-tenant-list-title`, `platform-user-list-title`, `platform-admin-list-title`, `platform-audit-log-list-title`, `platform-health-title`, `platform-module-admin-title`, `platform-notification-settings-title`, `platform-change-password-title`); filter tách sang `app-filter-toolbar`; nút hành động trong `[page-header-actions]` |
| Auth/public (`auth/*`, `public-form-page`, `public-kiosk`, `forbidden`, `module-screen-host`) | Auth dùng `<h2>` card title; public pages có heading riêng; forbidden có `core-forbidden-title` | Auth/public: mỗi trạng thái đúng 1 `<h1>` cấp trang (đổi `h2` card title thành `h1`, giữ class); `core-forbidden-title` giữ; `module-screen-host` chỉ hiển thị state (không thêm h1 lặp) |

### 3.3. Ví dụ di trú header theo module

- `plugins/inventory/web/src/app/components/inventory-data-view.component.html`: bỏ dòng breadcrumb 8–11, sticky-info 16–22, subtitle/section-bar 24–26 + 98–105; thay bằng `app-page-header` ở đầu; các nút `hostId + '-btn-...'`, `app-table-columns`, refresh giữ trong `[page-header-actions]`; phần filter theo §5.
- `plugins/employee/web/src/app/employee-screen.component.html`: thay `<header>` 2–34 (giữ KPI 36–71 và tabs 74–92); bỏ dòng workspace label 5–8; tiêu đề mới `employee-screen-title`; không còn dòng subtitle trùng tab "Danh sách nhân viên".
- `plugins/workflow/web/src/app/workflow-screen.component.html` và `plugins/form/web/src/app/form-screen.component.html`: thay header 2–53 (workflow) / 2–60 (form); giữ KPI + tabs; section h1 trong form-screen (958, 2554) đổi `<h2>`; `form-fill.component.html` dòng 18/30/144 chỉ còn 1 `<h1>` visible theo trạng thái, các section đổi h3.
- `plugins/organization/web/src/app/org-screen.component.html` + `org-structure.component.html`: `org-screen` dùng `app-page-header`; xoá `<h1>` trong `org-structure`.
- `plugins/document-template/web/src/app/pages/*.component.html`: thêm `app-page-header` vào 6 page thiếu; `studio` dùng `titleText`; giữ tab shell `document-template-app`.
- `src/frontend/web/src/app/features/settings/roles/role-matrix.component.html`: thêm `app-page-header` `titleId="settings-roles-title"` trên đầu `#settings-roles-screen`; các panel con dùng heading `<h2>`/`<span>` hiện có.

---

## 4. Information Copy Rule (BUG-791) — phạm vi, từ cấm, sửa cụ thể

### 4.1. Phạm vi quét & nguyên tắc

- Áp dụng cho **mọi** chuỗi hiển thị/đọc được: label, placeholder, hint, tooltip, `title`, `aria-label`, `aria-describedby`, subtitle, empty/error/success/confirm/toast, badge/enum label, nội dung info icon; mọi key i18n và chuỗi hardcode trong template/component/backend public HTML.
- Copy phải trả lời ý nghĩa nghiệp vụ (trường/màn làm gì, điều kiện, hệ quả, bước tiếp theo), 1 câu, khuyến nghị ≤ 140 ký tự; không mô tả giao diện/code/kiến trúc; không trùng label.
- Quy chuẩn đầy đủ + từ cấm: [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) Mục 10. BA rule: [agent_ba.md](../../../../../.agents/rules/agent_ba.md) §4; documentation rule: [documentation_standards.md](../../../../../.agents/rules/documentation_standards.md) §7.

### 4.2. Bảng chuỗi/key vi phạm cụ thể đã khảo sát (đã kiểm chứng trong i18n baseline)

| Key (nguồn) | Hiện tại (vi / en) | Đề xuất vi | Đề xuất en |
| :--- | :--- | :--- | :--- |
| `inventory.tooltip.sticky` | "Header và footer cố định, chỉ cuộn phần dữ liệu" / "Fixed header/footer, only data scrolls" | **Xóa key** + xóa icon `sticky-info` | **Delete key** + remove icon |
| `inventory.tooltip.warehouse_context` | "Kho đang thao tác; hiển thị mã và tên kho thay vì mã định danh kỹ thuật" / "Active warehouse; shows code and name instead of technical identifier" | "Kho đang thao tác" | "Active warehouse" |
| `inventory.policy.storage_hint` | "Chính sách đang lưu ở Redis; chưa nằm trong bản sao lưu PostgreSQL — rủi ro mất khi khôi phục DB (chuyển sang DB là P1)." / "Policy is stored in Redis; not covered by PostgreSQL backup yet — loss risk on DB restore (DB storage is P1)." | "Chính sách áp dụng cho toàn bộ hoạt động kho của doanh nghiệp." | "Policy applies to all warehouse operations of the company." |
| `inventory.warehouse.field.immutable_hint` | "Kho trường immutable hint" / "Warehouse field immutable hint" | "Loại kho và cách quản lý vị trí không thể thay đổi sau khi tạo." | "Warehouse type and location mode cannot be changed after creation." |
| `inventory.warehouse.field.bin_mode_hint` | "NONE tự tạo ô DEFAULT; SIMPLE/FULL_TREE cho phép tạo ô kệ chi tiết" / tương tự mã enum | "Không chia vị trí: dùng một vị trí mặc định; Chia kệ: quản lý theo khu và kệ; Chia ô chi tiết: quản lý theo khu, kệ và ô." | "No locations: one default location is used; Racks: manage by zone and rack; Detailed bins: manage by zone, rack and bin." |
| `inventory.home.admin.tooltip` | "Lối vào cấu hình Core (/settings/modules, /settings/roles) và danh sách quyền hiệu lực của bạn" | "Mở cấu hình hệ thống để quản lý module và phân quyền." | "Open system settings to manage modules and permissions." |
| `inventory.home.v1.roles_hint` | "Tạo role, gán quyền inventory:* và gán người dùng tại Core /settings/roles" | "Tạo vai trò, gán quyền kho và gán người dùng trong phần Phân quyền." | "Create roles, assign warehouse permissions and users in Permissions." |
| `inventory.home.v1.module_note` | "Module inventory đang bật cho tenant này; bật/tắt và phụ thuộc được quản lý tại trang Module của Core." | "Chức năng Kho đang được bật cho doanh nghiệp này. Bật/tắt tại phần Quản lý module." | "Warehouse is enabled for this company. Turn it on/off in Module management." |
| `inventory.period.field.checker_user_id` | "Người duyệt mở kỳ (UUID)" | "Người kiểm tra" | "Checker" |
| `inventory.period.unlock.checker_fallback_hint` | "Chưa có picker người dùng: nhập UUID người kiểm tra từ Core (không hiển thị lại sau khi gửi)" | "Chọn hoặc nhập mã người kiểm tra khác người khóa kỳ." | "Select or enter a checker different from the closer." |
| `inventory.period.unlock.checker_sod_note` | "Người kiểm tra phải khác người khóa kỳ (SoD)" | "Người kiểm tra phải khác người khóa kỳ." | "The checker must be different from the closer." |
| `inventory.period.unlock.sod_hint` | "Người kiểm tra (checker) phải khác người khóa kỳ; nhập UUID người kiểm tra" | "Người kiểm tra phải khác người khóa kỳ." | "The checker must be different from the person who closed the period." |
| `inventory.stocktake.threshold.hint` | "... (vẫn kiểm kỳ/SoD)" | "Khi bật: không cho duyệt nếu có dòng lệch lớn hơn 1 đơn vị cơ bản; khi tắt: bỏ kiểm ngưỡng lệch (vẫn kiểm kỳ và người thực hiện)." | "When on: approval is blocked if any line differs by more than 1 base unit; when off: skip the difference threshold (period and separation of duties still apply)." |
| `inventory.transfer.resolve.sod_hint` | "Người xử lý lệch phải khác người lập phiếu; hệ thống chặn bằng SoD" | "Người xử lý lệch phải khác người lập phiếu." | "The discrepancy handler must be different from the voucher creator." |
| `inventory.policy.costing.readonly_hint` | "AVCO cố định trong đợt này; đổi phương pháp bị chặn theo nguyên tắc phân tách nhiệm vụ" | "Phương pháp bình quân gia quyền (AVCO) được cố định cho kỳ này." | "Weighted average (AVCO) costing is fixed for this period." |
| `inventory.audit.key.entity_id` / `entity_type` | "Kiểm toán key entity id" / "Audit key entity id" | "Mã đối tượng" / "Loại đối tượng" | "Object ID" / "Object type" |
| `inventory.error.INV_CROSS_PLUGIN_UNAVAILABLE` | "Dịch vụ plugin khác chưa sẵn sàng" | "Một số chức năng liên quan tạm thời không khả dụng. Vui lòng thử lại sau." | "A related feature is temporarily unavailable. Please try again later." |
| `inventory.error.INV_TENANT_SCHEMA_UNAVAILABLE` | "Schema tenant chưa sẵn sàng" | "Dữ liệu doanh nghiệp tạm thời không khả dụng. Vui lòng thử lại sau." | "Company data is temporarily unavailable. Please try again later." |
| `inventory.error.ERR_VOUCHER_IMMUTABLE` | "Phiếu đã ghi sổ không thể thay đổi" (en "Posted voucher is immutable") | "Phiếu đã ghi sổ không thể thay đổi." | "A posted voucher cannot be changed." |
| `inventory.error.INV_SKU_TRACKING_IMMUTABLE` | "Không thể thay đổi chế độ theo dõi của SKU..." (en immutable) | "Không thể thay đổi chế độ theo dõi của SKU sau khi đã phát sinh giao dịch." | "SKU tracking mode cannot be changed after transactions exist." |
| `inventory.error.*_INVALID_STATE` | "... invalid state" | "Không thể thực hiện thao tác này ở trạng thái hiện tại của chứng từ." | "This action is not available in the document's current state." |
| `doctpl.tooltip.source.technical` | "Thông tin kỹ thuật của nguồn: plugin, entity, named query" | "Nguồn dữ liệu dùng để tạo mẫu." | "Data source used to generate the template." |
| `doctpl.tooltip.studio.elementId` | "Mã kỹ thuật phần tử: {id}" | "Mã phần tử: {id}" | "Element code: {id}" |
| `doctpl.tooltip.drawer.recordId` | "Mã chứng từ kỹ thuật: {id}" | "Mã chứng từ: {id}" | "Document code: {id}" |
| `doctpl.tooltip.source.schemaHash` | "Băm lược đồ nguồn; đổi giá trị cần kiểm tra lại" | **Xóa tooltip** hoặc "Phiên bản cấu trúc nguồn dữ liệu." | **Delete tooltip** or "Data source structure version." |
| `doctpl.tooltip.studio.officeLimits` + `doctpl.studio.office.hint` | "Chỉ nhận .docx/.xlsx; Office WebApp dùng Core Proxy khi khả dụng." | "Chỉ hỗ trợ tệp Word (.docx) và Excel (.xlsx)." | "Supports Word (.docx) and Excel (.xlsx) files only." |
| `doctpl.batch.recordIdsHint` | chứa hướng dẫn UUID | "Chọn bản ghi cần xuất." | "Select records to export." |
| `doctpl.common.technicalInfo` | "Thông tin kỹ thuật" | "Thông tin nguồn dữ liệu" (hoặc chuyển chi tiết kỹ thuật sang màn admin có quyền, không để mặc định) | "Data source information" |
| `doctpl.tooltip.output.sha256` | "Mã toàn vẹn SHA-256 của tệp" | "Mã đối chiếu tệp" | "File checksum" |
| `PLUGIN_FORM_BUILDER_HINT` | "Sửa document JSON (items: SECTION/câu hỏi); logic chỉ tham chiếu câu hỏi phía trước." | "Chỉnh sửa câu hỏi và nhóm câu hỏi của biểu mẫu; điều kiện rẽ nhánh chỉ tham chiếu câu hỏi phía trước." | "Edit form questions and sections; branching conditions can only reference earlier questions." |
| `PLUGIN_FORM_API_URL_HINT` | "URL endpoint REST trả về danh sách dữ liệu." | "Nguồn dữ liệu ngoài trả về danh sách lựa chọn." | "External data source that returns option values." |
| `PLUGIN_FORM_CATALOG_PREVIEW_DESC` | "Nạp tự động từ endpoint Catalog: /api/v1/catalog/lookup/{type}/options" | "Danh sách lựa chọn được lấy tự động từ Danh mục." | "Options are loaded automatically from Catalog." |
| `PLUGIN_FORM_CATALOG_TYPE_HINT` | "Dữ liệu được nạp tự động từ Plugin Danh mục (Catalog)." | "Lựa chọn được lấy từ danh mục tương ứng." | "Options are taken from the selected catalog." |
| `office.excel.dataHint` | "Sort ghi lại thứ tự ô vào sheet XML; filter chỉ ẩn dòng trên canvas." | "Sắp xếp đổi thứ tự ô; lọc chỉ ẩn dòng đang hiển thị." | "Sort reorders cells; filter only hides rows in the view." |
| `office.excel.formatHint` | "Áp dụng cho ô đang chọn; lưu vào styles.xml + thuộc tính s của ô." | "Áp dụng định dạng cho ô đang chọn." | "Apply formatting to the selected cells." |
| `office.ppt.notesHint` | "Ghi chú lưu vào notesSlide.xml của slide hiện tại." | "Ghi chú được lưu cùng slide hiện tại." | "Notes are saved with the current slide." |
| `office.ppt.smartart.hint` | "Sửa text từng node; nội dung lưu vào ppt/diagrams/data*.xml khi Lưu." | "Sửa nội dung từng nhánh; thay đổi được lưu cùng tệp." | "Edit each SmartArt node; changes are saved with the file." |
| `office.rb.textBoxHint` | "Tạo wps:wsp text box trong document.xml." | "Chèn hộp văn bản vào trang hiện tại." | "Insert a text box on the current page." |
| `office.rb.themesHint` | "Đổi accent1 + font trong word/theme/theme1.xml." | "Đổi màu nhấn và phông chữ của tài liệu." | "Change the document accent color and font." |
| `office.rb.watermarkHint` | "Ghi VML textpath vào header của section đầu." | "Chèn hình mờ cho các trang trong tài liệu." | "Add a watermark to document pages." |
| `office.word.inkHint` | "Bật Mực rồi vẽ trực tiếp trên trang; nét lưu vào customXml/ink.xml." | "Bật Mực rồi vẽ trực tiếp trên trang; nét vẽ được lưu cùng tài liệu." | "Turn on Ink and draw on the page; strokes are saved with the document." |
| `office.word.videoHint` | "Lưu URL vào w:drawing/wp15:webVideoPr của document.xml." | "Chèn liên kết video vào tài liệu; video phát khi mở tệp có mạng." | "Embed a video link in the document; it plays when opened online." |
| `office.arrange.groupHint` | "Nhóm được lưu dưới dạng wpg:wgp chuẩn OOXML." | "Nhóm các đối tượng đã chọn để di chuyển và định dạng cùng nhau." | "Group selected objects to move and format them together." |
| `office.settings.localNote` | "Giao diện và tài liệu được lưu trong trình duyệt của bạn; plugin không gọi dịch vụ Microsoft." | "Tài liệu và cài đặt được lưu trên trình duyệt của bạn." | "Documents and settings are saved in your browser." |
| Các key `office.*Hint`/`office.*hint`/`office.*Note` khác (BUG-791 ghi ~17 chuỗi) | có thể còn tham chiếu XML/sheet/styles | Rà toàn bộ theo regex §4.3; viết lại hiệu ứng nghiệp vụ người dùng thấy | Rewrite to visible user effect |
| `PLUGIN_WORKFLOW_REASSIGN_HINT` | "Dán mã người dùng (UUID)." | "Chọn người xử lý thay thế." (dùng danh sách người dùng/picker hiện có của workflow) | "Select the replacement assignee." |
| `PLUGIN_WORKFLOW_ASSIGN_USER_HINT` | "Mã người dùng (UUID)." | "Chọn người phụ trách bước này." | "Select the assignee for this step." |
| `PLUGIN_WORKFLOW_ADVANCED_HINT` | "Sửa toàn bộ bước (nhánh điều kiện, webhook, entity...)." | "Chỉnh sửa điều kiện rẽ nhánh và các bước xử lý tự động của quy trình." | "Edit branching conditions and automated workflow steps." |
| `PLUGIN_IN_APP_NOTIFICATION_DESCRIPTION` / `MODULE_IN_APP_NOTIFICATION_DESCRIPTION` | "Header bell, tab cấu hình và danh sách thông báo." | "Nhận và quản lý thông báo trong ứng dụng." | "Receive and manage in-app notifications." |
| `PLUGIN_E2E_SAMPLE_DESCRIPTION` | "Plugin mẫu cho kiểm thử E2E." | "Module mẫu để trải nghiệm quy trình nghiệp vụ." | "Sample module for exploring business workflows." |
| `PLUGIN_MARKETPLACE_SUBTITLE` | "Cài đặt, nâng cấp và quản lý plugin của khách thuê" | "Bật, tắt và quản lý các module nghiệp vụ của doanh nghiệp." | "Enable, disable and manage business modules for tenants." |
| `PLUGIN_PORTAL_SUBTITLE` | "Danh mục plugin, phiên bản, tenant đang cài và khóa khẩn cấp" | "Danh mục module, phiên bản, doanh nghiệp đang sử dụng và thao tác tạm khóa." | "Module catalog, versions, active tenants and emergency suspension." |
| `PLUGIN_TENANT_CREDENTIALS_SUBTITLE` | "Thông tin đăng nhập registry riêng cho plugin của tenant" | "Thông tin kết nối riêng của doanh nghiệp cho module mở rộng." | "Tenant-specific connection details for extension modules." |
| `PLUGIN_TENANT_PRIVATE_SUBTITLE` | "Giám sát plugin do tenant tự đăng ký và khóa khi cần" | "Theo dõi module mở rộng do doanh nghiệp tự đăng ký và tạm khóa khi cần." | "Monitor tenant-registered extension modules and suspend them when needed." |
| `PLUGIN_UPGRADE_SNAPSHOT_HINT` | "Khuyến nghị bật snapshot nếu plugin có migration dữ liệu." | "Nên sao lưu dữ liệu trước khi nâng cấp phiên bản mới." | "Back up data before upgrading to a new version." |
| `PLUGIN_BLOCK_CONFIRM_HINT` | "Gõ lại plugin key để xác nhận" | "Nhập lại tên module để xác nhận tạm khóa." | "Re-enter the module name to confirm suspension." |
| `SETTINGS_SYSTEM_GENERAL_HINT` | "Thông tin chung và các phần do plugin đóng góp." | "Thông tin chung và các thiết lập hệ thống." | "General information and system settings." |
| `SETTINGS_SYSTEM_PLUGINS_HINT` | "Mở quản lý plugin để bật/tắt plugin." | "Bật/tắt các module nghiệp vụ của doanh nghiệp." | "Turn business modules on or off for the tenant." |
| `SETTINGS_SYSTEM_HINT` (nếu còn nói kỹ thuật) | rà theo regex | Viết lại mô tả nghiệp vụ của màn Cài đặt hệ thống | Rewrite to business meaning |

### 4.3. Scan bắt buộc & xử lý xóa/placeholder

- **Regex gợi ý cho static scan i18n** (case-insensitive, áp cho value mọi key mọi locale; Dev/QA có thể tách pattern nhưng không bỏ hạng mục):
  `/(redis|postgres(ql)?|\bdb\b|database|cơ sở dữ liệu|\bsql\b|backup|bản sao lưu|snapshot|restore|khôi phục|migration|migrat|\bp[0-3]\b|backlog|cache|\bqueue\b|outbox|grpc|kafka|minio|vault|clamav|\bregistry\b|\brls\b|tenant_id|endpoint|\brest\b|\bapi\b|\/api\/|\/settings\/|\burl\b|\bhttp\b|status code|\bjson\b|\bxml\b|ooxml|\bvml\b|styles\.xml|document\.xml|notesslide|customxml|webvideopr|wpg:wgp|wps:wsp|\bentity\b|named query|schema|\bhash\b|sha-?256|immutable|uuid|guid|permission key|plugin|core proxy|webhook|\btoken\b|\bcomponent\b|\bstate\b|\bscroll\b|\bdom\b|\bcss\b|tailwind|viewport|header[^.]{0,24}footer cố định|định danh kỹ thuật|kiểm thử|\be2e\b|\btest\b|\bqa\b|\bseed\b|mã kỹ thuật)/iu`
- **Ngoại lệ allowlist (kiểm tay, không tự động pass):** cột dữ liệu platform admin hiển thị mã module/tenant slug như dữ liệu (`Mã module`, `Mã doanh nghiệp`); tên tệp định dạng nghiệp vụ người dùng chọn (`.docx`, `.xlsx`); mã chứng từ/SKU/hợp đồng do người dùng nhập (không phải UUID kỹ thuật). Không allowlist bất kỳ tooltip/hint/subtitle nào còn nội dung kỹ thuật.
- **Xóa key/icon UI-only:** `inventory.tooltip.sticky` + icon `hostId-sticky-info`; các key `*tooltip*`/`*hint*` sau khi rà nếu chỉ mô tả bố cục/scroll/header/footer/state → xóa cả key ở mọi locale + xóa icon; không để key mồ côi.
- **Placeholder lỗi:** `inventory.warehouse.field.immutable_hint` ("Kho trường immutable hint") xóa khỏi template tooltip; thay bằng business hint (bảng §4.2) hoặc bỏ hẳn. `inventory.sku.tracking.immutable_hint` dùng làm tooltip `title` trên wrapper hiện tại — chuyển thành tooltip/label nghiệp vụ hợp lệ (không dùng "immutable").
- **Giữ thông tin nghiệp vụ hữu ích:** FEFO, số lượng thực nhận, SoD diễn đạt bằng "người kiểm tra khác người khóa kỳ"/"phân tách trách nhiệm" — giữ bản rút gọn 1 câu; không đổi ý nghĩa nghiệp vụ.
- **Không lộ dữ liệu kỹ thuật trong lỗi/thông báo:** lỗi map qua i18n theo `code`; không hiển thị raw code/URL/stack/UUID; `inventory.field.invalid_uuid` nếu còn dùng ở field người dùng phải đổi thành thông báo nghiệp vụ ("Người kiểm tra không hợp lệ.") — đồng bộ với việc dùng picker/danh sách người dùng.

### 4.4. Nguồn dictionary cần cập nhật đồng bộ

| Phạm vi | Nguồn phải sửa | Ghi chú build/parity |
| :--- | :--- | :--- |
| Shared/core web | `src/frontend/web/public/i18n/{vi,en,ar,de,es,fr,id,ja,ko,pt-BR,ru,th,zh-CN}.json` | Thêm key mới `COMMON_FILTERS` (vi "Bộ lọc", en "Filters") và cập nhật các key core/module nằm trong host; `npm run i18n:check` phải 100% parity; `--strict` khi release |
| Inventory | `plugins/inventory/web/src/i18n/{vi,en}.json` → sync `src/frontend/web/public/i18n-inventory/{vi,en}.json`; `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`; 33 key overlap trong host `public/i18n` nếu sửa | Module build copy `public/i18n-inventory` vào `/modules/inventory/i18n`; backend resource dùng đúng 2 locale inventory; kiểm built `/modules/inventory/i18n/{vi,en}.json` sau build |
| Form, workflow | `plugins/form/web/src/i18n/*.json` (13), `plugins/workflow/web/src/i18n/*.json` (13) + host `public/i18n/*.json` (13) + `plugins/<key>/src/main/resources/META-INF/resources/i18n/*.json` (13) | Build module copy host `public/i18n`; `mergeModuleSourceI18n` chỉ thêm key thiếu, **không override** key đã có trong host → sửa cả host và module source; cập nhật resource backend |
| Document-template | `plugins/document-template/web/src/i18n/{vi,en}.json` + host `public/i18n/*.json` (13; 601 key đều nằm trong host) | Không có thư mục resource i18n backend (kiểm lại khi Dev); bắt buộc sửa host vì build copy host dict |
| Office-webapp | `plugins/office-webapp/web/src/i18n/{vi,en}.json` + host `public/i18n/*.json` (13) + `plugins/office-webapp/src/main/resources/META-INF/resources/i18n/*.json` (13) | Hầu hết key office nằm trong host; 17 key chỉ có module web cần sync |
| Catalog, employee, attendance, in-app-notification, organization | Host `public/i18n/*.json` (13) + `plugins/<key>/src/main/resources/META-INF/resources/i18n/*.json` (13); không có web source i18n | Dev thêm key mới (nếu có) vào cả host (đủ 13 locale) và resource (13 locale) |
| Mobile | `src/frontend/mobile/public/i18n/*.json` (13) nếu key bị sửa tồn tại ở mobile | Quét copy rule cho mobile dictionaries; giữ parity mobile; UI layout mobile ngoài phạm vi |
| Backend public form shell | `src/backend/src/main/java/com/vn9melody/openerp/core/publicapi/PublicFormPageResource.java` | Xem §4.5 |

### 4.5. `PublicFormPageResource` — kiểm tra chuỗi UI hardcode (Đã kiểm chứng)

- `PublicFormPageResource.page()` trả HTML inline có các chuỗi hiển thị hardcode: `Loading form...`, `Form is unavailable.`, `Too many requests. Please retry later.`, `This form is not available.` và `<html lang="vi">`; các chuỗi này **không** nằm trong bất kỳ dictionary i18n nào (module form web i18n có 13 locale gồm `PLUGIN_FORM_FILL_*`/`PLUGIN_FORM_*` nhưng không chứa shell string).
- **Đề xuất Dev follow-up (không đổi API/DB/DTO, không thuộc bước Architect):** đưa 4 chuỗi shell vào nguồn i18n public của module form (hoặc dictionary public riêng) theo ngôn ngữ mặc định/`lang`, bỏ chuỗi kỹ thuật nếu thêm; nếu chưa làm trong follow-up 4, PM ghi nhận là hạng mục copy mở (không được để tồn tại vĩnh viễn trong release). `form-fill.component.html` vẫn kiểm 1 `<h1>` theo trạng thái (thanks/form) và section h3 theo §3.

### 4.6. Tiêu chí QA đo được (B — Information Copy)

- **Static scan:** chạy regex §4.3 trên mọi JSON i18n đang phát hành (core web 13 locale, mobile 13 locale nếu có key bị đổi, module web i18n, `public/i18n-inventory`, `META-INF/resources/i18n`) → **0 hit** ngoài allowlist đã ghi trong báo cáo QA; kiểm cả key/value rỗng, key mồ côi đã xóa khỏi mọi nơi.
- **Browser scan:** mở từng màn chính + drawer/form/panel ở Desktop `1440×1000` và Mobile `390×844`, thu thập `document.body.innerText`, `[title]`, `[aria-label]`, `[placeholder]` → **0** chuỗi khớp regex §4.3; không còn icon `info` chỉ mô tả rule UI (kiểm `#inventory-...-sticky-info` không tồn tại ở data-view); placeholder không rỗng/nghĩa lỗi; `title`/`aria-label` có nghĩa nghiệp vụ.
- **Đa ngôn ngữ:** chuyển `vi`/`en` trên ít nhất 1 màn mỗi module có thay đổi: mọi tooltip/hint/subtitle/placeholder đổi ngôn ngữ đúng, không raw key; `npm run i18n:check` báo 100% key parity; ghi lệnh + kết quả vào `TR-S13-001` bản kế tiếp.
- **Ghi nhận:** QA tổng hợp danh sách key đã sửa/xóa (theo bảng §4.2 + scan) và ảnh trước–sau cho các màn có thay đổi copy; kết quả 0 chuỗi lộ kỹ thuật là điều kiện Pass B.

---

## 5. Filter & Toolbar Alignment (BUG-792) — áp dụng

### 5.1. Mẫu chuẩn cho toolbar filter

```html
<app-filter-toolbar [hostId]="hostId() + '-filters'" ariaLabelKey="COMMON_FILTERS">
  <app-filter-field
    [fieldId]="hostId() + '-filter-' + filter.key + '-field'"
    [labelId]="hostId() + '-filter-' + filter.key + '-label'"
    [labelKey]="filter.labelKey"
    [forId]="hostId() + '-filter-' + filter.key"
  >
    <app-sharp-select
      [inputId]="hostId() + '-filter-' + filter.key"
      [options]="optionsFor(filter)"
      [value]="filterValue(filter.key)"
      [reserveErrorSpace]="false"
      (valueChange)="onSelect(filter.key, $event)"
    />
  </app-filter-field>
  <!-- các app-filter-field khác -->
  <ng-container filter-actions>
    <!-- app-sharp-button size="sm" shape="sharp" giữ buttonId -->
  </ng-container>
</app-filter-toolbar>
```

- **Loại control trong filter:** `app-sharp-input` (search/text; `[reserveErrorSpace]="false"`), `app-sharp-select` (`[reserveErrorSpace]="false"`, dùng `SelectOption.id` nếu cần giữ option ID), `app-date-field`/`app-month-field` (`[reserveErrorSpace]="false"`), `app-catalog-picker` (`[reserveErrorSpace]="false"`), picker plugin inventory (`reserveErrorSpace=false`, `labelKey=""`), `app-sharp-toggle` (`label=""`, `size="sm"`, `buttonId` giữ nguyên; label ở `app-filter-field`). Tất cả control bên trong **không** truyền `label`/`hint`/`error`; label/required/info/hint/error (nếu có) đặt ở `app-filter-field`.
- **Không dùng `app-filter-field` lồng label:** field lọc có label row cố định 16px + control row + message row 18px; khi nhiều filter trong cùng toolbar mọi field có cùng chiều cao 74px desktop (82px mobile) → các control thẳng hàng ngang/dọc.
- **Nút toolbar:** đặt trong `[filter-actions]`; `app-sharp-button size="sm" shape="sharp"`; giữ `buttonId` (ví dụ `inventory-...-btn-create`, `doctpl-...-btn-reset`); nút trong `[page-header-actions]` (Tạo mới, Xuất, Cột hiển thị, Làm mới) không bị trùng lặp ở toolbar dưới — mỗi hành động chỉ ở một vị trí rõ ràng. Với `app-table-columns` đặt trong actions, trigger đã được chuẩn hóa `h-10 sm:h-8`.
- **Toolbar lọc không có label?** Không có ngoại lệ: mọi field trong toolbar có label row (kể cả toggle/checkbox); nếu screen có hàng nút toàn cục (không lọc) thì dùng `app-form-actions`/page-header actions, không đưa vào `app-filter-toolbar` như field.
- **`filter-strip`:** giữ ở attendance kiosk (bộ lọc chữ cái) và document-template scope; nó không thay field toolbar; chip button đạt ≥40px mobile; không trộn chip với field input trong cùng `app-filter-field`.

### 5.2. Áp dụng theo màn có filter/search

| Module/khu vực | Vị trí hiện tại (đã kiểm chứng) | Thiết kế áp dụng |
| :--- | :--- | :--- |
| Inventory data-view | `inventory-data-view.component.html` 108–215: grid `grid-cols-1 sm:grid-cols-2 lg:flex lg:flex-wrap lg:items-end`; label ngoài + `sharp-select/date/input` + toggle row `min-h-8`; picker tự dựng | Thay bằng `app-filter-toolbar` (`hostId()-filters` giữ ID, mặc định `columns="auto"` 1/2/3/4); mỗi filter `app-filter-field`; bỏ label ngoài trùng; toggle label lên field; date/picker `reserveErrorSpace=false`; giữ ID `hostId()-filter-<key>`/`-field`/`-label`; actions (nếu có) trong `[filter-actions]` |
| Inventory home | warehouse select native `inventory-home-warehouse-picker` trong header; scan box; nút refresh/help | Warehouse picker vào `app-filter-toolbar` + `app-filter-field` (label `inventory.filter.warehouse`) dùng `app-sharp-select` hoặc giữ select plugin với class chuẩn `h-10 sm:h-8`, giữ `inputId` + option IDs; scan box/nút giữ vị trí toolbar riêng, nút → h-8; không native select không chuẩn |
| Inventory audit/location grid | `inventory-audit-screen` filter/header; `inventory-location-grid` chọn khu `#inventory-location-grid-filter-zone` | Đưa vào `app-filter-toolbar`/`app-filter-field` nếu là cụm filter; control giữ ID; grid zone selector `h-10 sm:h-8`; nút xem grid/list cùng actions |
| Inventory policy | không có filter dữ liệu lớn; có header + nút | Không tạo toolbar rỗng; nút trong page-header actions |
| Employee screen | `employee-screen.component.html` 495–529: search raw `<input type="search">` + 2 `<select>` native + clear button + count `ms-auto pb-1`; `sm:min-h-8` lệch | `app-filter-toolbar` với `app-filter-field` search/status/type/clear; search dùng `app-sharp-input` (hoặc input có icon với class chuẩn) `inputId="employee-list-search"` giữ ID; select dùng `app-sharp-select` `inputId="employee-list-filter-status/type"`; clear `app-sharp-button` hoặc nút trong actions giữ `employee-list-clear-filters`; count đưa vào actions/meta không lệch baseline |
| Workflow screen | task/flow/run filter rows (input + select + count `filtered/ total`) | Mỗi cụm filter dùng `app-filter-toolbar`/`app-filter-field`; giữ `inputId`/`buttonId` hiện có; count đặt trong actions (text muted, cùng control row) hoặc subtitle dữ liệu; tabs/flows giữ |
| Form screen | list form filters + builder filters | Dùng `app-filter-toolbar`/`app-filter-field`; filter trong panel builder/table rows dùng cùng control shared; không native |
| Catalog admin | type search `catalog-admin-type-search` bên aside; item search/select/as-of/relation `catalog-admin-search/filter-status/filter-as-of/filter-relation` | Type search trong aside dùng `app-sharp-input` chuẩn field (hoặc `app-filter-field` trong toolbar aside); item filter dùng `app-filter-toolbar` + `app-filter-field`; giữ ID; `catalog-admin-filter-as-of` dùng date-field hoặc input chuẩn h-8; aside headings h2 giữ |
| Attendance screen | nhiều raw `<select>` filter (approvals/timesheets/admin logs), date-field bọc `<label>` (1238–1234, 2527–2533, 3017+, 3533+), search raw input, kpi toggle | Tất cả cụm filter dùng `app-filter-toolbar`/`app-filter-field`; date chuyển sang `app-date-field [label]` hoặc `app-filter-field` + `app-date-field`; select → `app-sharp-select` (giữ option IDs nếu QA dùng bằng option id); kiosk `filter-strip` giữ + touch 40px |
| Document-template pages | `template-registry` select + `app-filter-strip`; `batch-jobs`/`mail-log`/`output-history`/`settings` các select filter `doctpl-*-filter-*` | Cụm select filter → `app-filter-toolbar` + `app-filter-field` (giữ `inputId`); `filter-strip` scope giữ; các filter trong tab settings dùng cùng toolbar; không lẫn `w-40` cố định ngoài grid (đặt span/field width theo grid) |
| Organization | `org-members`, `org-branch-access`, `org-structure` tìm kiếm/lọc (rà khi Dev) | Cụm filter/tìm kiếm dùng `app-filter-toolbar`/`app-filter-field`; raw input/select bỏ; ID giữ |
| In-app notification | màn danh sách thông báo (nếu có lọc trạng thái) | Nếu có filter → toolbar chuẩn; nếu không chỉ giữ nút/empty; không thêm filter rỗng |
| Office-webapp | tìm kiếm/nội bộ panel (find/replace, ERP panel filter nếu có) | Control tìm kiếm/form trong dialog/panel dùng `app-sharp-input`/`app-form-field` có label hoặc aria-label + label row ẩn hợp lệ; toolbar panel dùng `app-filter-toolbar` nếu là bộ lọc dữ liệu; giữ `op-*` CSS riêng không phá layout |
| Core settings/platform | `module-admin` toolbar; `sample-records`; `roles` search; `platform-module-admin`; `tenant-list` (search/select trong header); `platform-user-list`, `platform-admin-list`, `platform-audit-log-list`, `platform health/notification settings` nếu có filter | Thay thanh filter/header bằng `app-page-header` + `app-filter-toolbar` riêng; field dùng `app-filter-field`; giữ ID filter (`module-admin-search`, `module-admin-filter-status/platform`, `platform-tenant-list-filter-status`, `platform-tenant-list-search`, `settings-roles-search`, ...); nút actions (`module-admin-columns-toggle`, clear filters, create/export) cùng h-8 desktop; bỏ `[&_input]:min-h-10 sm:[&_input]:min-h-0` hack nếu control đã chuẩn |

### 5.3. Đo kiểm C (Filter & Toolbar Alignment) — script/ngưỡng

- Với mỗi màn có filter/search, mở Desktop `1440×1000`, `840×700` và Mobile `390×844`; đo bằng `getBoundingClientRect()` trong đúng context (nếu module trong shadow root, dùng locator xuyên open shadow root):
  - **Control height:** `Math.abs(rect.height - 32) <= 1` cho mọi `input`, `select`, nút picker trigger, control trong `app-filter-field` (desktop); mobile `rect.height >= 40`; nút icon `rect.width >= 40 && rect.height >= 40`.
  - **Cột thẳng:** trong cùng hàng field (cùng `top` label ±1px): label `rect.top` ±1px; control `rect.top` ±1px, `rect.height` ±1px; `forId`/`labelId` không trùng.
  - **Gap:** khoảng cách ngang giữa 2 field kề = 6px ±1px (`gap-1.5`); khoảng cách label–control = 4px ±1px (`gap-1`).
  - **Nút actions:** nút trong `[filter-actions]`/`[page-header-actions]`: `Math.abs(btn.height - control.height) <= 1`; `Math.abs(btn.top - control.top) <= 1` (hoặc `Math.abs(btn.bottom - control.bottom) <= 1` theo wrapper) trên desktop; mobile `btn.height >= 40`.
  - **Overflow:** `document.documentElement.scrollWidth <= window.innerWidth` (hoặc scrollWidth của root module nếu shadow root); không phần tử nào trong toolbar có `rect.right > toolbar.getBoundingClientRect().right + 1`; không cắt bởi ancestor `overflow-hidden` (Mục 7.3).
  - **Hành vi:** thay đổi filter → URL query đổi tương ứng, F5/Back/Forward khôi phục filter + kết quả; nút clear/search hoạt động; focus ring thấy; 0 raw key/0 emoji/0 `console.error`; ảnh Desktop + Mobile cập nhật TR canonical.
- **Bổ sung QA checklist đề xuất (QA tự cập nhật `agent_qa.md`):** thêm mục "Filter/Toolbar Alignment" kiểm đồng thời control+label+button trong cùng toolbar, ghi viewport `1440×1000`, `840×700`, `390×844`; không chấp nhận ảnh chỉ chụp riêng toolbar mà thiếu ảnh toàn màn luồng E2E (giữ luật 1 TR canonical + ảnh nhúng).

---

## 6. Form Layout & Field Alignment (BUG-793) — áp dụng

### 6.1. Mẫu chuẩn

**A. Field đơn + grid:**

```html
<app-form-grid gridId="inventory-warehouse-detail-form" [columns]="2">
  <app-sharp-input
    inputId="inventory-warehouse-drawer-input-code"
    [label]="'inventory.warehouse.field.code' | translate"
    [value]="code()"
    [required]="true"
    [error]="fieldError('code')"
    errorId="inventory-warehouse-drawer-input-code-error"
    (valueChange)="code.set($event)"
  />
  <app-sharp-select
    inputId="inventory-warehouse-drawer-input-branch"
    [label]="'inventory.warehouse.field.branch' | translate"
    [options]="branchOptions()"
    [value]="branchId()"
    [error]="fieldError('branch_id')"
    errorId="inventory-warehouse-drawer-input-branch-error"
    (valueChange)="branchId.set($event)"
  />
  <app-sharp-input class="sm:col-span-2" inputId="inventory-warehouse-drawer-input-name-en" ... />
</app-form-grid>
```

**B. Toggle/checkbox và nhóm phức hợp:**

```html
<app-form-field
  fieldId="inventory-warehouse-toggle-fields"
  labelKey="inventory.warehouse.section.flags"
  labelId="inventory-warehouse-toggle-fields-label"
>
  <div role="group" aria-labelledby="inventory-warehouse-toggle-fields-label" class="grid grid-cols-1 gap-1.5 sm:grid-cols-2">
    <app-sharp-toggle
      buttonId="inventory-warehouse-drawer-input-allow-negative"
      label="'inventory.warehouse.field.allow_negative' | translate"
      [checked]="allowNegative()"
      (checkedChange)="allowNegative.set($event)"
    />
    <app-sharp-toggle
      buttonId="inventory-warehouse-drawer-input-require-qc"
      label="'inventory.warehouse.field.require_qc' | translate"
      [checked]="requireQc()"
      (checkedChange)="requireQc.set($event)"
    />
  </div>
</app-form-field>
```

Hoặc đơn giản hơn cho từng toggle độc lập: dùng `app-sharp-toggle [label]="..."` trong `app-form-grid` (toggle tự có label row + control row + error slot 18px) — **không** dùng `app-form-field` bọc quanh toggle khi toggle đã có `label`. Mọi toggle/checkbox trong form phải chiếm 1 field/grid cell hoặc block full-row có tiêu đề rõ; cấm `<div class="flex items-center gap-2">` không label row.

**C. Input-group (control + nút inline):**

```html
<app-input-group hostId="inventory-warehouse-map-search-group">
  <app-sharp-input
    class="min-w-0 flex-1"
    inputId="inventory-warehouse-map-input-search"
    [label]="'inventory.warehouse.map.btn.search' | translate"
    [placeholder]="'inventory.warehouse.map.search_placeholder' | translate"
    [value]="searchQuery()"
    [reserveErrorSpace]="false"
    (valueChange)="searchQuery.set($event)"
    (keydown)="onSearchKeydown($event)"
  />
  <app-sharp-button
    input-group-action
    buttonId="inventory-warehouse-map-btn-search"
    size="sm"
    shape="sharp"
    variant="outline"
    [disabled]="searchBusy() || !searchQuery().trim()"
    (clicked)="runSearch()"
  >
    {{ 'inventory.warehouse.map.btn.search' | translate }}
  </app-sharp-button>
</app-input-group>
```

- Nếu input có label row và nằm trong `app-input-group`, giữ `labelRowOffset=true` (mặc định) để nút `sm:pt-5` thẳng control row; nếu input không có label (hoặc nằm trong `app-form-field`), truyền `labelRowOffset=false`.
- Không đặt nút inline bằng `flex items-end` cạnh `app-sharp-input` vì error slot 18px làm nút lệch; không bọc nút trong `<div class="flex flex-col gap-0.5">`.

**D. Footer:**

```html
<div drawer-footer>
  <app-form-actions actionsId="inventory-warehouse-drawer-actions">
    <app-sharp-button buttonId="inventory-warehouse-drawer-btn-cancel-edit" size="sm" shape="sharp" variant="outline" (clicked)="cancelEdit()">
      {{ 'COMMON_CANCEL' | translate }}
    </app-sharp-button>
    <app-sharp-button buttonId="inventory-warehouse-drawer-save" size="sm" shape="sharp" variant="primary" [disabled]="busy()" (clicked)="save()">
      {{ 'PLUGIN_ACTION_SAVE' | translate }}
    </app-sharp-button>
  </app-form-actions>
</div>
```

- Thứ tự: phụ/Hủy/Đóng trước, primary cuối; view-only: `Đóng` cuối; `[drawer-footer]` không thêm `bg-*`/`border-t`/`p-*`.
- Drawer body đã `pb-8`; form dài cuộn hết vẫn thấy field/nút cuối phía trên footer.

### 6.2. Sửa các lỗi cụ thể đã khảo sát

| Màn/file | Hiện tượng | Thiết kế sửa |
| :--- | :--- | :--- |
| `inventory-warehouse-drawer` create/edit | Grid `grid-cols-1 gap-1.5 sm:grid-cols-2`; toggle "Cho phép tồn âm"/"Yêu cầu QC" là `div.flex.items-center.gap-2` không label row, `size="touch"` khác sibling; hint `bin_mode_hint` wrap 2 dòng làm lệch hàng; `immutable_hint` tooltip placeholder; nút "Tìm vị trí" trong map bị footer cắt/lệch | Grid → `app-form-grid [columns]="2"`; toggle → `app-sharp-toggle [label]="..."` (hoặc `app-form-field` nhóm) cùng cell/field; bỏ `size="touch"` mặc định dùng `size="sm"` (mobile hit 40px do class chuẩn); hint `bin_mode_hint` viết lại nghiệp vụ + đặt 1 dòng truncate/tooltip info (không wrap đẩy hàng); bỏ tooltip `immutable_hint` khỏi `<p>` (hoặc thay business hint); map search dùng `app-input-group`; `app-drawer` `pb-8` + footer order Cancel→Save; footer không che nút |
| `inventory-sku-drawer` | Khu "Đơn vị quy đổi": grid `items-end sm:grid-cols-4`; nút "Thêm đơn vị"/"Xóa" lệch/cao thấp hơn input; extra row lỗi nằm trong `div.flex.flex-col.gap-0.5` dưới nút; `tracking.immutable_hint` tooltip | Base UoM: `app-input-group`/`app-form-grid` với input code + factor (label row/control/error) + action button align control row; extra rows: `app-input-group` (3 input + nút remove trong `[input-group-action]`, `labelRowOffset=true`) hoặc grid 4 cột có nút align control row; chuyển lỗi extra row hiển thị inline trong `errorId` của control (không thêm `<p>` rời dưới nút); bỏ tooltip immutable → copy nghiệp vụ; footer order |
| `inventory-warehouse-map` | Search row `flex flex-wrap items-end gap-1`; input `reserveErrorSpace=false` + button `size=sm` lệch; lat/lng/address grid riêng `sm:grid-cols-2`; hint text dài | Search → `app-input-group`; lat/lng/address dùng `app-form-grid [columns]="2"` + `app-sharp-input` chuẩn label/control/error; địa chỉ full-width `sm:col-span-2`; hint/map controls giữ ID; nút search/clear/retry h-8 desktop |
| `inventory-location-drawer` / `inventory-lot-drawer` / `inventory-issue-drawer` / `inventory-receipt-drawer` / `inventory-transfer-drawer` / `inventory-stocktake-drawer` / `inventory-period-drawer` / `inventory-reverse-drawer` / `inventory-create-drawer` / `inventory-bin-freeze-drawer` | Nhiều grid `items-end`/`items-center` tự chế; input + button inline; date/number field tự bọc label; footer lệch/đầu cuối | Dùng `app-form-grid` + `app-form-section`; control shared/plugin picker theo khuôn field; input+button → `app-input-group`; footer `app-form-actions` + thứ tự phụ→chính; error slot 18px + validation 1 nơi (DES-UI-S003 §9); giữ toàn bộ `inputId`/`buttonId`/`errorId`; drawer body `pb-8` đã xử lý ở `app-drawer` |
| `inventory-location-grid-wizard` | Form nhiều field + preview + footer; field grid tự dựng; nút Preview/Save | `app-form-grid` + `app-form-section`; `app-input-group` cho cặp số kệ/ô nếu cần; preview errors vùng cố định `#inventory-location-grid-wizard-preview-errors` + global error `#...-wizard-error` giữ ID; footer `app-form-actions`; không xô lệch khi lỗi |
| `inventory-sku-picker` / `inventory-warehouse-picker` / `inventory-lot-picker` / `inventory-bin-picker` | Label/error slot khác nhau; input/select chưa `h-8`/mobile 40; dùng trong filter + form | Chuẩn hóa class: label row `h-4` + `text-[11px] font-medium leading-4 text-ink truncate`, control `h-10 sm:h-8`, error slot `h-[18px]` (ẩn khi `reserveErrorSpace=false` hoặc không lỗi), thêm input `reserveErrorSpace = input<boolean>(true)` và cho phép `labelKey=""` ẩn label khi dùng trong `app-filter-field`; giữ `inputId`, option IDs, dropdown behavior, `aria-invalid`/`aria-describedby`; chọn hiển thị `mã - tên` như DES-UI-S003 §8 |
| `inventory-confirm-summary` / `inventory-field-error` | Vùng lỗi/CTA lệch; field-error rời không slot | Chuyển sang error slot control + `app-form-actions` cho nút; `inventory-field-error` chỉ còn cho hàng động nếu cần, slot cố định 18px + 1 ID; không toast lỗi field |
| `employee-screen` drawers (profile/assignment/contract/document/reject/self fields) | Drawer form chia tab/section, grid/input/select/toggle; nút lưu/hủy; input-group duyệt/từ chối | `app-form-grid`/`app-form-section` cho từng tab/section; `app-input-group` cho hành động reject + lý do nếu inline; toggle/checkbox field chuẩn; footer thứ tự Hủy→Lưu; giữ `employee-drawer-*` ID |
| `workflow-screen` forms/builder/advanced | Flow builder form dài, điều kiện/bước động; assign/reassign user input (UUID); section/heading; footer | `app-form-section` + `app-form-grid` cho từng bước; bảng bước động có header + ô + nút căn cột; user chọn từ danh sách người dùng hiện có (workflow có `filteredAssigneeUsers`/`filteredReassignUsers`) thay nhập UUID; copy business; footer `app-form-actions`; error slot/global error giữ |
| `form-screen` / `form-fill` builder | Form builder sections/fields/options; form settings (API URL/catalog picker); form fill dynamic sections; input-group/rows | Builder dùng `app-form-section` + `app-form-grid` + `app-form-field` cho nhóm option/radio; form dynamic rows align control/button; public form fill: 1 cột/2 cột rõ, label row/control/error chuẩn, nút submit footer full-width ≥40px mobile; giữ ID hiện có |
| `catalog-*-drawer` (8 drawer) | Form nhiều section, grid/input/select/picker; cụm thêm parent/child có nút cạnh input (`items-end`/`flex-wrap`); footer | `app-form-section` + `app-form-grid`; cụm picker/input + nút "Thêm" → `app-input-group`; giữ `catalog-*-drawer-*` ID; footer `app-form-actions`; copy không lộ kỹ thuật |
| `document-template` studio/settings/source-editor/preview | Studio form/sidebar nhiều field/grid/input-group; settings nhiều tab form; source editor/input; verify form | `app-form-section`/`app-form-grid` trong panel/sidebar; input-group cho editor actions; verify form field chuẩn + nút; 1 `<h1>` theo page header; footer/action rows h-8; giữ ID |
| `organization` branch/department drawers + org-members/branch-access | Drawer form grid/textarea; filters/actions; graph canvas controls | `app-form-grid`/`app-form-section`; textarea label row/hint; footer; graph canvas toolbar buttons h-8 chỉnh nếu có input; giữ ID |
| `attendance-screen` drawers/forms (request, timesheet, admin log, kiosk) | Nhiều form/select/date; date bọc `<label>`; kiosk form | `app-form-grid`/`app-form-field` cho field/group; `app-date-field [label]`; kiosk giữ touch ≥40px, form 1 cột; footer `app-form-actions`; giữ ID (`attendance-*`) |
| `office-webapp` dialogs/forms | Dialog tạo/đổi tên/lưu tệp, settings, find/replace, insert link/table, password | Dùng `app-form-field`/`app-form-grid`/`app-input-group` cho dialog (không modal lạm dụng; giữ luồng hiện có); label row/control/error chuẩn; nút footer cùng height/thứ tự; copy XML → nghiệp vụ; chú ý CSS `op-*` riêng không phá layout và shadow DOM |
| `in-app-notification` settings | Form toggles/fields lưu cấu hình thông báo | `app-form-grid`/`app-sharp-toggle [label]` hoặc `app-form-field`; footer actions; giữ ID |
| Core settings/platform drawers & forms (`role-form-drawer`, `assign-users-drawer`, `sample-record-form-drawer`, `grant-admin-drawer`, `audit-log-detail-drawer`, `impersonate-confirm-drawer`, `tenant-quota-drawer`, `break-glass-drawer`, `system-settings` tabs, auth forms) | Mỗi drawer/form tự dựng grid/field/footer; nút lệch/cuối bị che; input/select native lẫn shared | `app-form-grid`/`app-form-section`/`app-form-field`/`app-input-group`/`app-form-actions`; control shared; drawer body `pb-8`; footer thứ tự phụ→chính; validation 1 nơi + error slot; giữ toàn bộ `#id` |

### 6.3. Validation, lỗi & accessibility (giữ DES-UI-S003 §9)

- Mỗi lỗi chỉ hiển thị **một nơi**: inline dưới field (slot 18px của control) hoặc vùng lỗi form global (`inventory-form-error-slot min-h-9`, `role="alert"`), không đồng thời toast/label; lỗi field **không** toast.
- `reserveErrorSpace=true` mặc định cho form; khi lỗi xuất hiện/biến mất, chiều cao/vị trí field không đổi (±1px); `aria-invalid="true"` + `aria-describedby` trỏ error ID; focus field lỗi đầu tiên; dữ liệu nhập giữ nguyên.
- Global error slot giữ chỗ `min-h-9` (36px) và chỉ hiển thị khi có lỗi toàn form; không `@if` làm xô lệch field phía trên.
- Label `for`/`id` khớp control; nhóm dùng `role="group"` + `aria-labelledby`; toggle `aria-checked`; disabled/readonly cùng class/opacity và readonly không mở picker/calendar; Zero-Emoji.
- Không thêm modal mới; form trong dialog hiện có giữ luồng nhưng chuẩn hóa field/footer; form nhiều bước giữ `?step=` URL; không giữ state bước thuần signal.

### 6.4. Đo kiểm D (Form Layout & Field Alignment) — script/ngưỡng

- Mở **mọi** drawer/form chính 10 module + core settings/platform ở 3 viewport `1440×1000`, `840×700`, `390×844` (danh sách §7; tối thiểu các drawer liệt kê ở §6.2 + main forms); với mỗi form ghi matrix form × viewport vào `TR-S13-001` bản kế tiếp + ảnh trước/sau:
  - **Field hàng:** control `height` 32±1px desktop, ≥40px mobile; `label row` (label) `top` ±1px giữa các field cùng hàng; control `top` ±1px; gap 6px ±1px (dọc/ngang).
  - **Label/hint:** label không wrap (chiều cao label row 16±1px); hint không làm row cao thêm; required `*` cùng vị trí; info tooltip không đẩy label xuống dòng.
  - **Toggle/checkbox:** có label row/field chuẩn, `top`/`height` control row khớp sibling ±1px; vùng chạm ≥40×40px mobile; không còn `<div class="flex items-center gap-2">` lửng lơ không label.
  - **Input-group:** button và control cùng hàng desktop (không wrap), `top` ±1px, `height` ±1px; `button.right <= group.right + 1`; không `bottom > scrollContainer.bottom` (không bị footer cắt/che); mobile control xếp dọc, button full-width ≥40px, `scrollWidth <= innerWidth`.
  - **Footer:** tất cả nút footer cùng `height` ±1px, `gap` 6px ±1px, thứ tự phụ→chính (primary cuối); cuộn hết form, phần tử cuối (field/nút) `bottom <= footer.top - 4` và hiển thị; `[drawer-footer]` không có nền/viền lồng; không double border.
  - **Lỗi:** kích hoạt lỗi field (submit thiếu/trùng mã) → đo trước/sau `getBoundingClientRect()` các field ±1px không đổi; lỗi 1 nơi; `aria-invalid`/`aria-describedby` đúng; focus field lỗi đầu; không toast trùng.
  - **Chung:** `document.documentElement.scrollWidth <= innerWidth` (`overflow=0`), 0 `console.error`, 0 raw key/0 emoji; `#id` ổn định, không trùng; F5/Back/Forward giữ `?drawer=`, `?tab=`, `?step=`; nếu màn ở open shadow root, QA ghi selector xuyên shadow; ghi rõ giới hạn nếu form không mở được (ví dụ cần permission/dữ liệu seed).

---

## 7. Danh sách file/màn cần áp dụng (migration scope)

> Đây là danh sách điểm xuất phát đã khảo sát; Dev phải grep toàn bộ theo pattern ở từng module trước khi hoàn tất (không bỏ sót file phát sinh). Mọi file đều giữ scope đúng BUG tương ứng: **A=BUG-790**, **B=BUG-791**, **C=BUG-792**, **D=BUG-793**.

### 7.1. Shared (`src/frontend/shared/**`, `src/frontend/web/src/styles.css`)

| Loại | File | BUG |
| :--- | :--- | :--- |
| Mới | `src/frontend/shared/components/page-header/page-header.component.{ts,html}` | A |
| Mới | `src/frontend/shared/components/info-tooltip/info-tooltip.component.{ts,html}` | A, B, D |
| Mới | `src/frontend/shared/components/filter-toolbar/filter-toolbar.component.{ts,html}` | C |
| Mới | `src/frontend/shared/components/filter-field/filter-field.component.{ts,html}` | C |
| Mới | `src/frontend/shared/components/form-grid/form-grid.component.{ts,html}` | D |
| Mới | `src/frontend/shared/components/form-field/form-field.component.{ts,html}` | D |
| Mới | `src/frontend/shared/components/form-section/form-section.component.{ts,html}` | D |
| Mới | `src/frontend/shared/components/input-group/input-group.component.{ts,html}` | D |
| Mới | `src/frontend/shared/components/form-actions/form-actions.component.{ts,html}` | D |
| Sửa | `sharp-input/sharp-input.component.{ts,html}`, `sharp-select/*`, `sharp-textarea/*`, `sharp-toggle/*`, `date-field/*`, `month-field/*`, `catalog-picker/catalog-picker.component.{ts,html}` | C, D, B |
| Sửa | `table-columns/table-columns.component.html`, `filter-strip/filter-strip.component.{ts,html}`, `drawer/drawer.component.html` | C, D |
| Sửa | `src/frontend/shared/components/index.ts` (export component mới), `src/frontend/web/src/styles.css` (rule mobile cho control mới) | C, D |
| i18n | `src/frontend/web/public/i18n/*.json` (13 locale): thêm `COMMON_FILTERS` | C |
| Không làm | Không sửa `.spec.ts` (không tồn tại), không thêm thư viện UI, không inline template, không CSS `#id`, không đổi `module-host`/loader/nginx/build token | — |

### 7.2. 10 module web

| Module | File/màn áp dụng | BUG |
| :--- | :--- | :--- |
| **inventory** (`plugins/inventory/web/src/app/**`) | Screens: `screens/inventory-home-screen.component.*`, `inventory-policy-screen.component.*`, `inventory-list-screen.component.*`, `inventory-audit-screen.component.*`; shell/nav: `inventory-plugin-shell.component.*`, `components/inventory-nav.component.*`; data/form: `components/inventory-data-view.component.*`, `inventory-warehouse-drawer`, `inventory-sku-drawer`, `inventory-location-drawer`, `inventory-lot-drawer`, `inventory-issue-drawer`, `inventory-receipt-drawer`, `inventory-transfer-drawer`, `inventory-stocktake-drawer`, `inventory-period-drawer`, `inventory-reverse-drawer`, `inventory-create-drawer`, `inventory-bin-freeze-drawer`, `inventory-audit-drawer`, `inventory-audit-json`, `inventory-confirm-summary`, `inventory-warehouse-map`, `inventory-location-grid`, `inventory-location-grid-wizard`, `inventory-warehouse-picker`, `inventory-sku-picker`, `inventory-lot-picker`, `inventory-bin-picker`, `inventory-serial-input`, `inventory-scan-box`, `inventory-field-error`, `inventory-stepper`, `inventory-toast-stack` (kiểm tra không có form/header lặp); i18n: `plugins/inventory/web/src/i18n/{vi,en}.json` → sync `src/frontend/web/public/i18n-inventory/{vi,en}.json` + `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` + host overlay key nếu sửa | A, B, C, D |
| **employee** (`plugins/employee/web/src/app/**`) | `employee-screen.component.{html,ts}` (header, KPI/subtitle, tabs, filter bar raw input/select → toolbar; toàn bộ drawer/tab form: profile, assignments, contracts, documents, reject reason, self fields); `employee-menu-item.component.html` (kiểm tra copy/heading nếu hiển thị); i18n host `public/i18n` 13 + `plugins/employee/src/main/resources/META-INF/resources/i18n` 13 | A, B, C, D |
| **workflow** (`plugins/workflow/web/src/app/**`) | `workflow-screen.component.{html,ts}` (header, KPI, tabs, task/flow/run filter rows, flow builder/advanced form, task action/reassign/assign user forms/drawers, footer); `workflow-menu-item.component.html`; i18n `plugins/workflow/web/src/i18n/*.json` 13 + host `public/i18n` 13 + `plugins/workflow/src/main/resources/META-INF/resources/i18n` 13 | A, B, C, D |
| **form** (`plugins/form/web/src/app/**`) | `form-screen.component.{html,ts}` (header, KPI, tabs, list filter rows, builder sections/fields/options, form settings, response/detail), `form-fill.component.{html,ts}` (public fill: 1 h1 theo trạng thái, section h3, form field/rows/footer); i18n `plugins/form/web/src/i18n/*.json` 13 + host `public/i18n` 13 + `plugins/form/src/main/resources/META-INF/resources/i18n` 13; backend `PublicFormPageResource` chỉ ghi nhận đề xuất §4.5 | A, B, C, D |
| **organization** (`plugins/organization/web/src/app/**`) | `org-screen.component.{html,ts}`, `org-structure.component.{html,ts}`, `org-members.component.{html,ts}`, `org-branch-access.component.{html,ts}`, `branch-form-drawer.component.{html,ts}`, `department-form-drawer.component.{html,ts}`, `department-graph-canvas.component.{html,ts}`; i18n host `public/i18n` 13 + `plugins/organization/src/main/resources/META-INF/resources/i18n` 13 | A, B, C, D |
| **catalog** (`plugins/catalog/web/src/app/**`) | `catalog-plugin-shell.component.{html,ts}`, `features/catalog/catalog-admin.component.{html,ts}`, `catalog-api-drawer`, `catalog-edge-drawer`, `catalog-grants-drawer`, `catalog-import-export-drawer`, `catalog-item-detail-drawer`, `catalog-item-drawer`, `catalog-sync-drawer`, `catalog-type-drawer` (đủ 10 HTML); i18n host `public/i18n` 13 + `plugins/catalog/src/main/resources/META-INF/resources/i18n` 13 | A, B, C, D |
| **document-template** (`plugins/document-template/web/src/app/**`) | `document-template-app.component.{html,ts}`, `pages/template-registry.component.{html,ts}`, `pages/batch-jobs.component.{html,ts}`, `pages/mail-log.component.{html,ts}`, `pages/output-history.component.{html,ts}`, `pages/settings.component.{html,ts}`, `pages/studio.component.{html,ts}`, `pages/verify.component.{html,ts}`, `drawers/output-drawer.component.{html,ts}`, `components/preview-renderer.component.{html,ts}`, `components/visual-canvas.component.{html,ts}`, `studio/source-editor.component.{html,ts}` (đủ 12 HTML); i18n `plugins/document-template/web/src/i18n/{vi,en}.json` + host `public/i18n` 13 | A, B, C, D |
| **in-app-notification** (`plugins/in-app-notification/web/src/app/**`) | `notification-screen.component.{html,ts}`, `notification-settings.component.{html,ts}`, `notification-bell.component.{html,ts}`; i18n host `public/i18n` 13 + `plugins/in-app-notification/src/main/resources/META-INF/resources/i18n` 13 | A, B, C, D |
| **office-webapp** (`plugins/office-webapp/web/src/app/**`) | `office-webapp.component.{html,ts}` (start h1/hint, titlebar/panel heading, toolbar/search/dialogs/forms, footer/actions), `ui/excel/excel-grid.component.{html,ts}` (toolbar/filter/form controls); i18n `plugins/office-webapp/web/src/i18n/{vi,en}.json` + host `public/i18n` 13 + `plugins/office-webapp/src/main/resources/META-INF/resources/i18n` 13 (các key office) | A, B, C, D |
| **attendance** (`plugins/attendance/web/src/app/**`) | `attendance-screen.component.{html,ts}` (3 nhánh h1, workspace header, tabs, filter/select/date/search, kiosk, request/timesheet/admin log forms, drawers, footer), `attendance-menu-item.component.html`; i18n host `public/i18n` 13 + `plugins/attendance/src/main/resources/META-INF/resources/i18n` 13 | A, B, C, D |

### 7.3. Core web settings/platform + public/auth

| Khu vực | File/màn áp dụng | BUG |
| :--- | :--- | :--- |
| Settings layout & screens | `src/frontend/web/src/app/features/settings/settings-layout.component.{html,ts}` (menu/title liên quan nếu lặp), `settings/modules/module-admin.component.{html,ts}` (header, toolbar filter/actions, bảng, copy help tooltip), `settings/roles/role-matrix.component.{html,ts}` (thêm page header + heading/panel + filter/toolbar nếu có), `settings/roles/role-form-drawer.component.{html,ts}`, `settings/roles/assign-users-drawer.component.{html,ts}`, `settings/sample-records/sample-record-list.component.{html,ts}`, `settings/sample-records/sample-record-form-drawer.component.{html,ts}`, `settings/system/system-settings.component.{html,ts}` | A, B, C, D |
| Platform layout & screens | `features/platform/platform-layout.component.{html,ts}`, `platform-topbar/platform-topbar.component.{html,ts}`, `platform/admins/platform-admin-list.component.{html,ts}`, `platform/admins/grant-admin-drawer.component.{html,ts}`, `platform/audit-logs/audit-log-list.component.{html,ts}`, `platform/audit-logs/audit-log-detail-drawer.component.{html,ts}`, `platform/change-password/change-password.component.{html,ts}`, `platform/health/platform-health.component.{html,ts}`, `platform/modules/platform-module-admin.component.{html,ts}`, `platform/notification-settings/platform-notification-settings.component.{html,ts}`, `platform/tenants/tenant-list.component.{html,ts}`, `platform/tenants/module-switch-list.component.{html,ts}`, `platform/tenants/impersonate-confirm-drawer.component.{html,ts}`, `platform/tenants/tenant-quota-drawer.component.{html,ts}`, `platform/users/platform-user-list.component.{html,ts}`, `platform/users/break-glass-drawer.component.{html,ts}`, `platform/impersonation-banner/impersonation-banner.component.{html,ts}` | A, B, C, D |
| Core chung/auth/public | `features/dashboard/dashboard.component.{html,ts}`, `features/setup/setup.component.{html,ts}`, `features/forbidden/forbidden.component.{html,ts}` (giữ `core-forbidden-title`), `features/apps/module-screen-host.component.{html,ts}`, `features/auth/**` (login, register-business, register-personal, forgot-password, reset-password, select-tenant, verify-2fa, verify-email: đúng 1 h1/trạng thái, form/footer chuẩn), `features/dashboard/account-drawer/**` (account-detail, account-security, account-sessions, disable-2fa, setup-2fa: form/footer/input-group), `features/public-form/public-form-page.component.{html,ts}`, `features/public-kiosk/public-kiosk.component.{html,ts}` | A, B, C, D |
| Core i18n | `src/frontend/web/public/i18n/*.json` (13 locale) — copy rule + `COMMON_FILTERS`; `src/frontend/mobile/public/i18n/*.json` quét copy nếu trùng key | B, C |

> **Ghi chú phạm vi:** danh sách trên bao phủ 10 module + core settings/platform + auth/public; Dev rà thêm bằng `grep` cho `app-sharp-input|app-sharp-select|app-date-field|app-month-field|app-sharp-toggle|app-catalog-picker|<h1|<title|tooltip|hint` trong `plugins/*/web/src` và `src/frontend/web/src/app/features` để không bỏ sót file/drawer. Mobile Ionic (`src/frontend/mobile`) không thuộc phạm vi layout Follow-up 4; chỉ đảm bảo shared component thay đổi tương thích ngược và dictionaries mobile được quét copy rule nếu trùng key.

---

## 8. Chiến lược giữ stable ID cho QA script

1. **Nguyên tắc:** phần tử còn tồn tại sau khi sửa giữ nguyên `id` canonical (kể cả ID hơi lịch sử như `inventory-policy-sticky-info` nếu icon còn và tooltip được viết lại nghiệp vụ); phần tử bị bỏ do trùng/lặp **không** giữ bằng phần tử ẩn/`sr-only`/duplicate DOM. Dev lập "ID diff" theo module trong PR/handoff để QA cập nhật script cùng đợt.
2. **ID được giữ (không đổi):**
   - Inventory: `<hostId>-title`, `<hostId>-subtitle` (nếu subtitle còn), `<hostId>-filters`, `<hostId>-filter-<key>`, `-filter-<key>-field`, `-filter-<key>-label`, `-filter-<key>-error`, `inventory-home-title`, `inventory-home-info`, `inventory-home-generated-at`, `inventory-home-warehouse-picker` (+ `-option-<id>`), `inventory-policy-title`, `inventory-policy-sticky-info`, toàn bộ `inventory-<prefix>-input-*`, `inventory-<prefix>-btn-*`, `inventory-<drawer>-save/close`, `inventory-*-error`, tab/nav IDs (DES-UI-S003 §12).
   - Modules khác: `employee-tab-<key>`, `employee-list-search`, `employee-list-filter-status`, `employee-list-filter-type`, `employee-list-clear-filters`, `employee-export/create/refresh/import-file`; `workflow-screen-tab-<key>`, `workflow-screen-btn-*`, `workflow-screen-icon-*`; `form-screen-tab-<key>`, `form-screen-btn-*`, `form-screen-icon-*`; `organization-org-screen-tab-*`, `organization-org-structure-btn-*`; `catalog-admin-*` (type search, filter, buttons, drawers); `doctpl-*-filter-*`, `doctpl-templates-filter-scope*`; `in-app-notification-notification-screen-*`; `attendance-screen-date-*`, `attendance-screen-btn-*`; `office-*` IDs hiện có.
   - Core: `core-forbidden-title`, `module-admin-search`, `module-admin-filter-status`, `module-admin-filter-platform`, `module-admin-columns-toggle`, `settings-roles-search`, `settings-roles-btn-create`, `settings-sample-records-sample-record-list-*`, `platform-tenant-list-filter-status`, `platform-tenant-list-search`, `platform-*-*-*` hiện có.
3. **ID mới cho header/field chưa có ID:**
   - Employee `employee-screen-title`; Workflow `workflow-screen-title`; Form `form-screen-title`; Organization `organization-org-screen-title`; Catalog `catalog-admin-title`; Notification `in-app-notification-title`; Office `office-webapp-title`; Attendance `attendance-screen-title`.
   - Document-template: `doctpl-templates-title`, `doctpl-batch-jobs-title`, `doctpl-mail-log-title`, `doctpl-output-history-title`, `doctpl-settings-title`, `doctpl-studio-title`, `doctpl-verify-title`.
   - Core: `<screen-root-prefix>-title` theo root hiện có (ví dụ `module-admin-title`, `settings-roles-title`, `settings-sample-records-title`, `settings-system-title`, `platform-tenant-list-title`, `platform-user-list-title`, `platform-admin-list-title`, `platform-audit-log-list-title`, `platform-health-title`, `platform-module-admin-title`, `platform-notification-settings-title`, `platform-change-password-title`, `setup-title`, `dashboard-title`).
4. **ID bị retire (bỏ hẳn) + replacement cho QA:**

| ID retired / phần tử bị bỏ | Nơi | Replacement / cách QA thao tác |
| :--- | :--- | :--- |
| `inventory-<screen>-breadcrumb` | `inventory-data-view` | Dùng `<hostId>-title` hoặc nav tab `inventory-navbar-tab-<screen>` |
| `inventory-<screen>-section-bar` | `inventory-data-view` | `<hostId>-subtitle` (nếu subtitle giữ) hoặc bỏ assert; title `<hostId>-title` |
| `inventory-<screen>-sticky-info` | `inventory-data-view` | Icon bị xóa theo BUG-791; không assert; kiểm 0 icon rule UI |
| `inventory-home-breadcrumb` | `inventory-home` | `inventory-home-title` + `inventory-navbar-tab-home` |
| `<h1>` thứ hai trong `org-structure` (không có ID) | organization | `organization-org-screen-title` duy nhất; `organization-org-structure-btn-1/2` vẫn dùng |
| Workspace label / subtitle trùng (không có ID) | employee, workflow, form, org | Không có selector; QA dùng text check 0 trùng theo A |
| Các `<h1>` section trong form-screen/form-fill (không ID) | form | Dùng heading cấp section mới (`h2`/`h3`) + ID field/form hiện có |
| `doctpl` h1 cũ không ID | document-template | Dùng ID mới ở mục 3 |
| Icon info rule UI khác (nếu có) | nhiều module | Không assert; quét theo B |

5. **Không tái dùng/không trùng:** ID mới không trùng ID nào khác trong cùng document/shadow root; stacked drawer dùng prefix riêng; desktop/mobile nếu cùng DOM không trùng (`inventory-navbar-tab-<screen>` chỉ render một nhánh tại một thời điểm); component render nhiều lần nhận prefix (ví dụ `app-filter-field` nhận `fieldId`/`labelId` khác nhau).
6. **Shadow DOM:** module trong open shadow root — QA chọn bằng locator xuyên open shadow (Playwright CSS tự xuyên open shadow; script `document.querySelector` phải đi qua `host.shadowRoot`); Dev không đổi ID khi mount shadow/light; ghi rõ selector đã dùng trong TR.

---

## 9. Rủi ro responsive, Shadow DOM & rebuild

| Rủi ro | Mức | Giảm thiểu / kiểm chứng |
| :--- | :--- | :--- |
| Hạ tầng module mount **open Shadow DOM** (`module-web-component-loader` khi `isolation='shadow'`): CSS/Tailwind của component mới phải nằm trong bundle `/modules/<key>/styles.css`; `document.querySelector` không thấy ID trong shadow root | High | Shared classes được quét qua `@source '../../shared'` trong `src/frontend/web/src/styles.css` mà mọi plugin `styles.css` import; Dev không thêm CSS inline/`@layer` riêng khó quét; QA dùng locator xuyên open shadow; rebuild đủ 10 module bundles; kiểm `data-module-isolation` |
| Thay đổi shared control ảnh hưởng toàn bộ 10 module + mobile + screens ngoài danh sách điểm khởi đầu | High | Thay đổi additive/tương thích ngược; không đổi tên input cũ; kiểm `sharp-button` không đổi chiều cao ngoài container (D4); QA regression toàn màn chính + mobile touch ≥40; Dev grep consumer |
| Lưới filter mobile xếp 1 cột làm toolbar cao, bóp vùng bảng (đặc biệt inventory data-view `shrink-0`) | Medium | Tuân thủ Mục 7.3: không cắt nội dung; nếu thiếu chỗ, cho phép vùng filter/toolbar cuộn hoặc dùng pattern thu gọn hiện có + URL state (`?filters=1`) chỉ khi cần (không bắt buộc thêm param mới); QA kiểm viewport thấp `~840×560` và `390×844` vẫn cuộn tới bảng/footer |
| Footer drawer/form che nút/field cuối | High | `app-drawer` body `pb-8` + footer sibling; `app-form-actions` không nền/viền; form sticky footer có padding cuộn; QA cuộn hết đo `bottom <= footer.top - 4`; đặc biệt warehouse map "Tìm vị trí", SKU "Thêm đơn vị" |
| Copy key nằm trong host `public/i18n` bị bản cũ override khi build module (merge chỉ thêm key thiếu) | High | Bảng §4.4: sửa cả host + module source/resource; kiểm built `/modules/<key>/i18n/{vi,en}.json`; static scan dictionary build; rebuild + cache-bust token (BUG-789) trước QA |
| Sửa copy 13 locale nhưng dịch sót locale khác để lại chuỗi kỹ thuật | Medium | Bắt buộc cập nhật mọi locale đang phát hành cho key core; static scan regex trên tất cả JSON; `npm run i18n:check` 100% key parity; QA quét vi/en browser |
| `app-filter-field` quên `[reserveErrorSpace]="false"` hoặc truyền `[label]` vào control con gây lặp label/error, lệch chiều cao | Medium | Contract ghi rõ; Dev static grep/template review; QA đo 74px desktop/82px mobile và duplicate label text; thêm kiểm DOM `label[for]` 1 label/field |
| Form builder/document-template studio, office-webapp canvas/dialog dùng CSS riêng (`op-*`), form động nhiều tầng khó đồng bộ tuyệt đối | Medium | Áp dụng `app-form-field`/`app-form-grid`/`app-input-group` cho form/dialog/toolbar hiển thị; CSS canvas nội bộ không phá layout; QA đo các form/dialog mở được và ghi rõ giới hạn nếu canvas không đo bounding-box |
| Mobile app dùng shared control (`account-detail/security`...) bị ảnh hưởng bởi label row/height mới | Medium | Giữ tương thích ngược; mobile rules 40px giữ; QA mobile smoke account pages (hoặc ít nhất shared component compile); không đổi UI layout mobile ngoài phạm vi |
| Thay đổi nhiều file (>100 HTML + i18n 13 locale) dễ sót module/file | High | Chia task Dev theo shared → inventory → 6 module form/list → office/attendance/core; hoàn tất toàn bộ trước QA; checklist §7 + grep; QA matrix A/B/C/D đủ 10 module + core; không tuyên bố Pass nếu thiếu màn |
| `PublicFormPageResource` shell string hardcode ngoài i18n | Low | Ghi nhận §4.5; Dev follow-up xử lý nếu trong scope hoặc PM tạo item copy mở; không đổi API/DB |

---

## 10. Tiêu chí QA đo được tổng hợp (A/B/C/D)

> QA sở hữu `agent_qa.md`, `TR-S13-001`/TP/evidence; Architect không sửa các file này. Đề xuất QA bổ sung checklist tương ứng vào `agent_qa.md` và ghi kết quả vào `TR-S13-001` bản kế tiếp (không tạo report mới). Mọi kiểm chứng chạy trên build đã rebuild đủ module + cache-busting BUG-789; ghi baseline/commit/ngày/lệnh.

| Mã | Bug | Phạm vi kiểm | Desktop | Mobile | Pass criteria |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **A** | BUG-790 Screen Header | Tất cả màn chính 10 module + core settings/platform + dashboard/setup/forbidden + public form/verify/kiosk (tối thiểu danh sách §7); mở thêm drawer để xác nhận không tính h1 drawer | `1440×1000` (bổ sung `1366×768` nếu có) | `390×844` | Mỗi màn visible `<h1>` = 1; 0 cặp text trùng giữa h1/subtitle/workspace/breadcrumb/section-bar/tab active; subtitle/tooltip ≤1; subtitle ≤1 dòng; 0 section-bar lặp; giữ tab phân tầng + route state F5/Back/Forward; ID title/subtitle ổn định; 0 console.error; overflow 0 |
| **B** | BUG-791 Information Copy | Static scan all i18n dictionaries + browser scan mọi màn/drawer/form/panel đã mở | `1440×1000` | `390×844` | Static regex 0 hit ngoài allowlist; browser innerText/title/aria-label/placeholder 0 hit; 0 icon info rule UI; placeholder nghiệp vụ; vi/en chuyển đúng; `npm run i18n:check` 100% parity; ghi danh sách key đã sửa/xóa |
| **C** | BUG-792 Filter & Toolbar | Tất cả màn có filter/search: inventory data-view/audit/home, employee, workflow, form, catalog, attendance, document-template, organization, in-app-notification (nếu có), office-webapp panel, core settings/platform lists | `1440×1000`, `840×700` | `390×844` | Control height 32±1px desktop; label/control top ±1px cùng hàng; gap 6±1px; nút actions same height ±1px & canh control ±1px; toggle cùng baseline/label row; mobile touch ≥40×40 (nút icon cả width/height), không tràn ngang (`scrollWidth <= innerWidth`), không bị cắt; filter URL F5/Back/Forward; 0 console.error; ảnh trước–sau |
| **D** | BUG-793 Form Layout | Tối thiểu toàn bộ drawer/form chính 10 module + core settings/platform theo §6.2 + §7; form động/builder/stepper/dialog | `1440×1000`, `840×700` | `390×844` | Field cùng hàng: control 32±1px desktop, ≥40px mobile; label/control top ±1px; gap 6±1px; toggle field label row + cùng baseline; input-group cùng hàng desktop, nút/control top±1 & height±1, không rớt/không cắt; footer nút same height ±1, thứ tự phụ→chính, field/nút cuối `bottom <= footer.top - 4`; lỗi không xô lệch (±1px), 1 nơi, aria-invalid/describedby, focus first; overflow 0; 0 console.error; ảnh trước–sau + matrix form × viewport |
| **Cross** | Chung | Static: 0 `.spec.ts` mới, 0 inline template, 0 emoji, 0 CSS `#id`; i18n parity; stable ID unique; shadow-aware selector ghi rõ | như trên | như trên | Tất cả đạt; TR canonical 1 file nhúng đủ ảnh luồng E2E; mọi giới hạn ghi rõ |

**Đề xuất QA checklist bổ sung (QA tự cập nhật `agent_qa.md`, không phải Architect sửa):**
- Thêm nhóm kiểm **A** đo `visible h1 count = 1` + trùng text normalize cho toàn bộ route chính; chụp ảnh màn E2E (không chụp header rời).
- Thêm nhóm kiểm **B** quét copy bằng regex thống nhất cho cả static JSON lẫn browser; ghi rõ allowlist platform admin nếu có.
- Thêm nhóm kiểm **C** đo bounding-box control/label/button theo script, kiểm `scrollWidth <= innerWidth` và touch ≥40 ở mobile; ghi viewport.
- Thêm nhóm kiểm **D** cho mọi drawer/form: đo trước/sau khi lỗi, cuộn tới cuối kiểm footer không che, kiểm toggle/input-group; matrix form × viewport.
- Thêm điều kiện cấm Pass khi còn bất kỳ High nào của `BUG-790..793` hoặc thiếu ảnh luồng E2E; cập nhật cùng `TR-S13-001` bản mới, không tạo report thứ hai.

---

## 11. Truy vết BUG → quy chuẩn → component → migration → QA

| Bug | Quy chuẩn | Component/quyết định | Migration chính | Tiêu chí QA |
| :--- | :--- | :--- | :--- | :--- |
| BUG-790 | ui_ux_standards §9; DES-UI-S13-004 §2.1, §2.2, §3, §8 | D1 `app-page-header`, `app-info-tooltip`; D6 giữ/retire ID | §3.2/§3.3 + §7 toàn bộ header 10 module/core | A |
| BUG-791 | ui_ux_standards §10; agent_ba §4; documentation_standards §7; DES-UI-S13-004 §2.2, §4 | D5 copy rule + scan + dictionary sync; `app-info-tooltip` nội dung nghiệp vụ | §4.2 key table, §4.3 scan/xóa, §4.4 nguồn dictionary, §4.5 public form note | B |
| BUG-792 | ui_ux_standards §11; DES-UI-S13-004 §2.3, §2.4, §2.10, §5 | D2 `app-filter-toolbar` + `app-filter-field` (giữ `filter-strip`), D4 nút h-8 theo container | §5.2 theo màn; §2.10 control shared + table-columns | C |
| BUG-793 | ui_ux_standards §12; DES-UI-S13-004 §2.5–§2.9, §2.10, §6 | D3/D4 `app-form-grid/field/section`, `app-input-group`, `app-form-actions`; control field anatomy; drawer pb-8 | §6.2 lỗi cụ thể + §7 toàn bộ form/drawer; giữ DES-UI-S13-003 §9 validation | D |
| FEAT-86 | — | Follow-up 4 thuộc đợt phản hồi 2026-12-19/21; không đổi scope/AC/DB/API | §7 scope, §12 open items | TR canonical 8.x |

---

## 12. Điểm mở, phụ thuộc & lịch sử

- **Phụ thuộc PM/QA/Dev:** PM tạo work order Dev follow-up 4 theo contract này; Dev triển khai shared trước rồi migration theo lô module + rebuild đủ 10 module + cache-bust BUG-789; QA giữ `TR-S13-001` canonical (QA đang đồng thời cập nhật TR/TP/BUG-789/TASK-789/`agent_qa.md`/evidence — Architect không chạm các file này) và bổ sung checklist A/B/C/D.
- **Điểm mở cần PM/BA xác nhận:**
  1. `inventory` kiểm tra người kiểm tra kỳ đang nhập UUID thủ công: copy đã chuyển nghiệp vụ ("Người kiểm tra"), nhưng để bỏ hẳn nhập UUID cần user picker từ danh sách người dùng (workflow đã có picker nội bộ; inventory chưa có). Đề xuất: PM/BA quyết định có tạo item picker riêng hay chấp nhận field nghiệp vụ vẫn nhập mã người dùng trong đợt này (không lộ chữ UUID/Core).
  2. `doctpl` các thông tin `elementId`/`schemaHash`/`recordId`/`technicalInfo`: nếu vẫn cần cho chẩn đoán admin, đặt dưới màn/khu vực platform admin có quyền thay vì tooltip nghiệp vụ mặc định; nếu không cần, dùng nhãn nghiệp vụ như §4.2.
  3. Dịch 13 locale core cho các copy đã sửa: cần BA/Dev cung cấp bản dịch đủ (không để locale cũ chứa thuật ngữ kỹ thuật) và chạy parity; nếu PM muốn giới hạn chỉ vi/en trước, phải ghi rõ ngoại lệ trong TR/backlog và vẫn phải xóa thuật ngữ kỹ thuật khỏi mọi locale đang phát hành.
  4. `PublicFormPageResource` shell copy (§4.5): xác nhận có xử lý trong Dev follow-up 4 hay tạo item copy mở.
  5. Phạm vi QA form matrix: xác nhận danh sách form/drawer tối thiểu ở §6.2 + §7 là đủ cho D, hay yêu cầu mở thêm mọi dialog office/auth (ghi rõ trong TR).
- **Chưa kiểm chứng:** toàn bộ hành vi browser, bounding box, i18n parity sau sửa, shadow DOM selector, cache-busting — sẽ do Dev/QA kiểm chứng sau PM gate; tài liệu này không tuyên bố `DES Approved`, không đóng bug/item, không thay bằng chứng QA.
- **Không nằm trong phạm vi đã làm:** không sửa code/nginx/loader/build, không sửa TR/TP/evidence/BUG-790..793, không sửa reading guide/guides/logs/`agent_qa.md`, không commit/push.

### 12.1. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-architect` | Thiết kế dùng chung Follow-up 4: component contract `page-header`, `info-tooltip`, `filter-toolbar`, `filter-field`, `form-grid`, `form-field`, `form-section`, `input-group`, `form-actions` + chuẩn hóa shared control; migration 10 module + core; bảng copy vi phạm + đề xuất vi/en + nguồn dictionary; ID giữ/retire; rủi ro shadow DOM/rebuild; tiêu chí QA A/B/C/D | Draft — Proposed (`Self-reviewed`; PM gate Pending; QA Pending; khách hàng/reviewer độc lập Pending) |



