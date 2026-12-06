# TASK-551: Chuẩn hóa khả năng đọc, mật độ UI và tương tác toàn bộ Sprint 16

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-551` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI remediation / Readability & density |
| **Mức độ** | `High` — Chủ dự án tuyên bố giao diện chưa đạt nghiệm thu; vi phạm bất biến nội dung đọc hiểu và mật độ ERP trên toàn bộ plugin |
| **Trạng thái** | `Done (QA)` — QA retest TR-S16-001 4.3 (2026-12-06) đạt: 7 checkbox touch target xử lý xong (mobile 40×40 cho 4 ca live, 3 ca Studio/Source không render ở mobile read-only; desktop 16×16); 19 trạng thái mobile 0 phần tử <40×40; regression `BUG-298/299/300` Pass; `BUG-297` Done (QA) |
| **Owner** | Developer Agent |
| **Reviewer** | QA/QC Agent; PM kiểm DoD; Chủ dự án nghiệm thu |
| **Nguồn** | Yêu cầu trực tiếp Chủ dự án 2026-12-06 (nguyên văn tại §1); hợp nhất `TASK-S16-011`, `BUG-289`, `BUG-290`, `BUG-291`; liên quan `BUG-292` |
| **Depends on** | `DES-UI-S16-001` 0.5 (Architect cập nhật readable-content invariant trước khi code) |
| **Blocks** | QA retest TR-S16-001 4.0; PM DoD/closure Sprint 16 |

## 1. Yêu cầu gốc của Chủ dự án

> "giao diện sprint 16 chưa đạt. cần phải làm thông minh, tối ưu và thuận tiện cho người dùng hơn. tối ưu diện tích bằng cách giảm các label, subtitle đi, tận dụng tối đa icon và tooltip. ngoài ra phải đảm bảo luôn hiển thị nội dung người dùng có thể đọc hiểu đừng có hiển thị id rồi key trong i18n"

Phân loại của PM: **thay đổi UI trong scope Sprint 16 đã duyệt**, không đổi nghiệp vụ/AC. Không mở lại `CONF-S16-001`; Architect cập nhật `DES-UI-S16-001` lên 0.5 trước khi Developer code.

## 2. Mục tiêu

1. Không còn bất kỳ khóa i18n thô, enum thô, ID/UUID thô hoặc text hardcode không dịch nào hiển thị cho người dùng.
2. Giảm label/subtitle/banner/đoạn mô tả dài; thông tin phụ chuyển thành icon ngữ nghĩa + tooltip i18n.
3. Tăng mật độ theo chuẩn ERP (`text-xs`/`text-sm`, `p-1`/`p-2`, `gap-1`, `space-y-1.5`).
4. Giữ nguyên các bất biến: Sticky Scroll Table, URL-driven state, Context Menu chuột phải, Stable Element ID, Mobile touch target ≥ 40 px, 0 `console.error`, Zero-Emoji, anti-modal.
5. Hợp nhất và đóng `TASK-S16-011` + `BUG-289`/`BUG-290`/`BUG-291` trong cùng một lần triển khai, không làm trùng.

## 3. Phạm vi màn hình

| Màn hình | File chính | Trọng tâm |
| :--- | :--- | :--- |
| App shell/nav | `document-template-app.component.ts/html` | Bỏ subtitle dài; tab icon + tooltip; ID ổn định; giữ tab trên URL |
| Kho mẫu | `pages/template-registry.component.ts/html` | Bỏ subtitle; label cột/giá trị đọc hiểu; mask UUID; stable ID; filter/sort/columns/page/URL; context menu |
| Studio | `pages/studio.component.ts/html` | Bỏ text hardcode; tên phần tử thay ID; tooltip cho metadata; stable ID; panel toggle |
| Data Source Designer | `studio/source-editor.component.ts/html` | Không hiển thị `schema_hash`/UUID thô; enum type/sensitivity/join/on_missing qua i18n; stable ID; stepper URL |
| Lịch sử xuất | `pages/output-history.component.ts/html` | Format/action/watermark/copy qua i18n; ẩn JSON/provenance thô sau affordance đọc hiểu; drawer URL |
| Nhật ký email | `pages/mail-log.component.ts/html` | Status/trigger/bounce qua i18n; drawer URL; filter/sort/page/URL |
| Batch jobs | `pages/batch-jobs.component.ts/html` | Status/type/duplex Boolean qua i18n; job ID mask; drawer URL; filter/sort/page/URL |
| Cài đặt | `pages/settings.component.ts/html` | Bỏ hint/subtitle dài; provider/status/asset/SoD/Boolean qua i18n; bảng có filter/sort/columns/page + URL; mobile không tràn ngang |
| Verify | `pages/verify.component.ts/html` | `source_status`/warning qua i18n; bỏ hint dài thay tooltip |
| Output Drawer | `drawers/output-drawer.component.ts/html` | Version status qua i18n; không hiển thị UUID record thô; stable ID; footer invariant |
| Canvas/Preview | `components/visual-canvas.component.*`, `components/preview-renderer.component.*` | Nhãn band/element qua i18n; không lộ ID kỹ thuật |
| i18n | `plugins/document-template/web/src/i18n/vi.json`, `en.json`; `src/frontend/web/public/i18n/vi.json`, `en.json` | Bổ sung khóa thiếu; sửa 14 giá trị tiếng Việt trong `en.json`; xóa khóa trùng có dấu cách |

## 4. Tiêu chí nghiệm thu bắt buộc

### 4.1. Nội dung đọc hiểu (Readable Content Invariant)

- [ ] Không còn chuỗi nào trên UI trùng với khóa i18n (`doctpl.*`, `enum.*`, `COMMON_*`, `PLUGIN_*`).
- [ ] Không còn enum thô: watermark (`NONE/DRAFT/PENDING_APPROVAL/CANCELLED/COPY_N`), status, action, provider, asset type, source status, cardinality, field type, sensitivity, join type, missing policy, trigger, verify status, audit event type.
- [ ] Không hiển thị UUID thô (`recordId`, `job_id`, `form_id`, `branch_id`, `template_id`, `snapshot_id`) ở vị trí người dùng đọc; dùng mã nghiệp vụ (`document_code`, `template_code`, `job code` rút gọn) hoặc nhãn đọc hiểu.
- [ ] Thông tin kỹ thuật nội bộ (`schema_hash`, `named_query_id`, `query_version`, `plugin_key`, `element.id`, `provenance_manifest`) không là nội dung chính; nếu cần, đặt trong tooltip/advanced disclosure có nhãn i18n.
- [ ] `en.json` không còn giá trị tiếng Việt; xóa khóa `enum.doctpl_cardinality.ONE ` (dấu cách cuối).
- [ ] 100% chuỗi động, `title`, `aria-label`, `placeholder`, badge, tooltip, lỗi, cột bảng, drawer, mobile qua `TranslatePipe`/`TranslateDirective`.
- [ ] Không còn hardcode tiếng Việt trong `.ts`/`.html` (watermark `BẢN NHÁP`, `Nội dung văn bản`, `Trường dữ liệu`, `Tên`, `Giá trị`, `BÊN A`, `Ký, ghi rõ họ tên`, `TEM NHÃN (mm)`, toast/aria).
- [ ] Khóa i18n thiếu phải bổ sung cả `vi` và `en`; không fallback hiển thị key.
- [ ] Mã lỗi API/diagnostics/verify warning được chuẩn hóa qua helper (`doctpl.error.<CODE>`), fallback `doctpl.error.unexpected`; toast/error/diagnostics không hiển thị mã trần.
- [ ] Không render JSON thô (`provenance_manifest`, `error_items`) làm nội dung chính; hiển thị bảng key-value/tiêu chí đọc hiểu, JSON chỉ sau nút "Chi tiết kỹ thuật" có nhãn i18n.

### 4.2. Mật độ & icon/tooltip

- [ ] Xóa subtitle lặp ở app header và Kho mẫu; thay bằng title ngắn + icon `info`/tooltip.
- [ ] Hint dài trong Settings/Studio/Verify/Output Drawer chuyển thành tooltip cạnh icon; không banner/subtitle chiếm dòng.
- [ ] Nút hành động ưu tiên icon + `title`/`aria-label`; chỉ giữ chữ khi thật cần và ở breakpoint đủ rộng.
- [ ] Dùng `text-xs`/`text-sm`, padding `p-1`/`p-2`, `gap-1`, `space-y-1.5`; không tăng cỡ chữ/padding để lấp chỗ.
- [ ] Không dùng emoji; icon là SVG/`app-icon`.

### 4.3. Stable Element ID

- [ ] Mọi màn hình/phần tử tương tác/dữ liệu có `id` duy nhất, ASCII `kebab-case` theo `<plugin>-<screen>-<element>[-<key>]`, ví dụ `doctpl-templates-search`, `doctpl-templates-btn-new`, `doctpl-outputs-filter-format`, `doctpl-settings-tab-mail`.
- [ ] `app-sharp-select`/shared input nhận `inputId` (hoặc `id` chuyên biệt theo chuẩn shared) và forward đúng một phần tử native; không dùng text/class làm selector.
- [ ] Không ID ngẫu nhiên/trùng; ID phần tử động có khóa ổn định (ví dụ `doctpl-studio-layer-<elementId>` vẫn phải deterministic từ dữ liệu, không `Date.now()` cho ID hiển thị/QA).
- [ ] Có inventory ID trong handoff để QA chọn `#id`.

### 4.4. Bảng dữ liệu & URL state

- [ ] Cả 4 bảng chính + 3 bảng Settings: header/footer cố định, chỉ scroll content; filter/sort/column visibility/order/page size hoạt động.
- [ ] Filter/sort/page/size/tab/drawer/stepper đồng bộ 2 chiều URL; F5/Back/Forward khôi phục.
- [ ] Context Menu chuột phải đầy đủ; Mobile dùng Action Sheet/drawer thay thế, touch ≥ 40×40 px.
- [ ] URL không lặp tiền tố plugin (`BUG-290`).
- [ ] Drawer footer là `bg-transparent flex items-center gap-2`, không thêm nền/viền/padding (AGENTS #26).
- [ ] Bỏ `size = 100` cố định trong `OutputDrawerComponent.loadTemplates`; dùng `pageThrough`/phân trang lặp đủ (AGENTS #25).

### 4.5. Mobile & chất lượng

- [ ] 390×844: `scrollWidth == innerWidth` (overflow 0) trên mọi tab/drawer; bảng Settings không `min-w-[820px]` gây tràn.
- [ ] Touch target ≥ 40 px cho mọi nút/ô nhập/checkbox ở mobile.
- [ ] 0 `console.error`, 0 page error.
- [ ] Build UI PASS; `npm run i18n:check` PASS; `open-erp validate` PASS.

## 5. Write scope

- `plugins/document-template/web/src/app/**/*.ts`
- `plugins/document-template/web/src/app/**/*.html`
- `plugins/document-template/web/src/i18n/vi.json`, `en.json`
- `src/frontend/web/public/i18n/vi.json`, `en.json` (chỉ khóa `doctpl.*`/`enum.doctpl*`/`PLUGIN_DOCTPL_*` của plugin)
- `plugins/document-template/src/main/resources/META-INF/resources/**` (chỉ output build UI)
- **Shared UI (chỉ thay đổi additive, tương thích ngược — tối thiểu để đạt R-05/DES-UI 0.5)**:
  - `src/frontend/shared/components/sharp-select/sharp-select.component.*` (thêm `inputId`, giữ `id` legacy, bỏ random default)
  - `src/frontend/shared/components/sharp-input/sharp-input.component.*` (thêm `inputId`, bỏ random default)
  - `src/frontend/shared/components/sharp-button/sharp-button.component.*` (thêm `buttonId`)
  - `src/frontend/shared/components/drawer/drawer.component.*` (`panelId`, `titleId` deterministic khi có `panelId`, nút close ID)
  - `src/frontend/shared/components/table/table.component.*` (`tableId`, ID header theo cột)
  - `src/frontend/shared/components/pagination/pagination.component.*` (`paginationId`)
  - `src/frontend/shared/components/filter-strip/filter-strip.component.*` (`idPrefix`)
  - `src/frontend/shared/components/table-columns/table-columns.component.*` (nhãn generic `COMMON_*`, `buttonId`/`panelId`/`itemIdPrefix`)
  - `src/frontend/shared/components/context-menu/context-menu.component.html` (ID panel/item)
  - `src/frontend/shared/components/badge/badge.component.*` (`badgeId`)
  - `src/frontend/web/public/i18n/vi.json`, `en.json` cho các khóa `COMMON_*` mới (nếu chưa có).
  - **Giới hạn**: không migrate toàn bộ consumer shared trong Sprint 16; phần migrate triệt để theo dõi tại `TASK-552`.
- Không sửa backend Java, migration, `plugin.json`, `deploy/Dockerfile` trừ khi build bắt buộc và phải báo PM.
- Không đổi API contract, không đổi enum nghiệp vụ, không đổi hành vi backend.

## 6. Cách kiểm chứng

1. `npm run document-template:ui:build`
2. `npm run i18n:check`
3. `npm run document-template:validate`
4. Audit tự động: grep key i18n trong template/TS; script đối chiếu khóa sử dụng với `vi/en`; phát hiện chuỗi tiếng Việt trong `en.json`.
5. QA live Docker: rebuild image plugin, recreate container trên `openerp-net`, test Web ≥ 1280 px + Mobile 390×844, chụp ảnh luồng end-to-end, cập nhật TR-S16-001 4.0.

## 7. Bàn giao triển khai (Developer, 2026-12-06)

### 7.1. Phạm vi đã triển khai

- **i18n (4 dictionary + 13 locale Core)**: `en` sạch tiếng Việt; thêm toàn bộ `enum.doctpl_watermark/format/paper/lang/field_type/join/missing/asset_type/bounce/sort`, `doctpl.source.type/status`, `doctpl.sensitivity`, `doctpl.audit.event.*`, `doctpl.verify.warning/sourceStatus`, `doctpl.severity`, `doctpl.common.*`, `doctpl.copy.*`, `doctpl.studio.elementDefault/signature/default.*`, `doctpl.tooltip.*`, `doctpl.error.*`; xóa khóa trùng `enum.doctpl_cardinality.ONE `.
- **Helper hiển thị**: `pipes/doctpl-label.pipe.ts` (`doctplLabel`, `doctplError` fallback `doctpl.error.unexpected`/`doctpl.common.unknown`) và `services/doctpl-display.util.ts` (`maskId`, `readablePairs`, `friendlyMime`, `versionLabel`).
- **Route state**: `DoctplRouteService.navigate` chỉ phát segment tương đối và idempotent (BUG-290); templates/outputs/emails/batch/studio/settings đọc–ghi query hai chiều; drawer `output/email/job/create` lên URL; Output Drawer dùng key namespaced `doctplDrawer/doctplStep/doctplRecordId/doctplTemplateId/doctplFormat` + `popstate`.
- **Bảng & mobile**: 4 bảng chính + 3 bảng Settings có filter/sort/ẩn-hiện/đổi thứ tự cột/page size/context menu/pagination; bỏ `min-w-[820px]`; touch target `min-h-10 min-w-10` mobile; bỏ `size=100` cố định trong Output Drawer, dùng vòng lặp `pageThrough` (catalog/source cũng vậy).
- **Đọc hiểu**: UUID chỉ còn trong tooltip/copy hoặc query; `schema_hash`/`named_query_id`/`plugin_key` chỉ trong `<details>` "Thông tin kỹ thuật"; `provenance_manifest`/`error_items` dạng bảng key/value, JSON thô trong `<details>`; mã lỗi qua `doctplError`; watermark/element/signature defaults qua i18n.
- **Stable ID**: shared UI additive (`inputId`, `buttonId`, `panelId`, `tableId` + header cell, `paginationId`, `filter-strip` `idPrefix`, `badgeId`, context menu item id); plugin root/tab/control/row/badge/drawer/pagination/context item đều có ID; `element.id` mới deterministic `${band}-${type}-${seq}`.

### 7.2. ID inventory chính (QA chọn bằng `#id`)

| Màn hình | ID gốc | Phần tử chính |
| :--- | :--- | :--- |
| App shell | `doctpl-app-root` | `doctpl-app-tab-{templates,outputs,emails,batch-jobs,settings}`, `doctpl-app-btn-refresh`, `doctpl-app-toast`, `doctpl-app-toast-close` |
| Kho mẫu | `doctpl-templates-root` | `doctpl-templates-search`, `-filter-module`, `-filter-status`, `doctpl-templates-filter-scope-item-<scope>`, `-btn-columns`, `-btn-new`, `-btn-refresh`, `doctpl-templates-table` (`-col-<key>`, `-row-<template_id>`, `-empty`), `doctpl-templates-pagination`, drawer `doctpl-templates-{detail,create,clone,audit,columns,actions}-drawer` |
| Lịch sử xuất | `doctpl-outputs-root` | `doctpl-outputs-search`, `-filter-format`, `-filter-action`, `-btn-columns`, `-size`, `doctpl-outputs-table`/`-row-<snapshot_id>`, `doctpl-outputs-pagination`, `doctpl-output-drawer` + `-copy-sha`, `-download`, `-close` |
| Nhật ký email | `doctpl-emails-root` | `doctpl-emails-search`, `-filter-status`, `-filter-trigger`, `-size`, `doctpl-emails-table`/`-row-<email_log_id>`, `doctpl-emails-detail-drawer` |
| Batch jobs | `doctpl-batch-root` | `doctpl-batch-search`, `-filter-status`, `-filter-type`, `doctpl-batch-table`/`-row-<job_id>`, `doctpl-batch-create-drawer`, `doctpl-batch-errors-drawer` + `doctpl-batch-errors-table` |
| Settings | `doctpl-settings-root` | `doctpl-settings-tab-{mail,sod,brands,params}`, `doctpl-settings-mail-table`/`-row-<id>`, `doctpl-settings-brands-table`/`-row-<id>`, `doctpl-settings-params-table`/`-row-<id>`, `doctpl-settings-channel-drawer` |
| Verify | `doctpl-verify-root` | `doctpl-verify-token`, `-btn-submit`, `-result`, `-warning-<n>` |
| Studio | `doctpl-studio-root` | `-btn-back`, `-version`, `-tab-{design,sources,email,params}`, `doctpl-studio-palette-<TYPE>`, `doctpl-studio-layer-<element.id>`, `doctpl-studio-source-fields-table`/`-source-field-<field_id>`, `-prop-*`, `-email-*`, `doctpl-source-drawer` |
| Output Drawer | `doctpl-output-drawer-root` | `doctpl-output-drawer-btn-open`, `-template`, `-format`, `-step-preview`, `-step-email`, `-preview`, `-btn-send`, `-btn-download`, `-btn-close` |
| Canvas / Preview | `doctpl-canvas-root`, `doctpl-preview-root` | `doctpl-canvas-page`, `doctpl-canvas-band-{header,body,footer}`, `doctpl-canvas-<element.id>` |

### 7.3. Kiểm chứng đã chạy (2026-12-06)

- `npm run document-template:ui:build` — PASS.
- `npm run document-template:ui:audit` — PASS (0 lỗi; 595 key plugin, 4742 key Core).
- `npm run i18n:check` / `i18n:check:strict` — PASS 100% (web 13 locale, mobile 12 locale).
- `npm run document-template:validate` — PASS.
- `npm run document-template:server:test` — PASS 8/8.
- `npm run web:build` — PASS (shared UI additive không phá consumer).

### 7.4. Rủi ro / chưa kiểm

- Chưa chạy browser dual-mode; QA cần kiểm live 390×844 & ≥1280 px, 0 `console.error`, URL/F5/Back/Forward, context menu, output drawer namespaced.
- Một số `common` key mới được thêm vào cả 13 locale Core dạng tiếng Anh để giữ `i18n:check:strict` 100% (ngoài phạm vi vi/en ban đầu); PM xác nhận hướng này.
- Shared UI mới chỉ additive cho plugin; consumer cũ giữ `[id]` legacy — migrate toàn bộ theo `TASK-552`.

### 7.5. Vòng sửa 2 theo QA retest 4.0 (Developer, 2026-12-06)

- `BUG-293` (High): actor UUID ở audit drawer và record UUID ở batch error drawer chỉ còn dạng mask 8 ký tự + tooltip; hiển thị `doctpl.common.none` khi chỉ có UUID; thêm copy ID kỹ thuật. `isUuid()` dùng chung.
- `BUG-294` (High): thêm `safeIdPart()` và áp dụng cho mọi ID động từ `field_id`/`source_key`/`element.id` ở Studio + Source Designer; `branch.name` → `branch-name`, giữ `data-field-id` để ánh xạ ngược.
- `BUG-295` (Medium): 4 select size toolbar dùng `[selected]="option === size()"`.
- `BUG-296` (Medium): `openSourceEditor` lấy `sourceKey` từ nguồn đang sửa, luôn ghi URL.
- `BUG-297` (Medium): 6 control + shared `app-table-columns` trigger đạt `min-w-10` (mobile), giữ `min-h-10`.
- Low đã sửa: `closeDrawer` xóa `auditTab`; `app-table-columns` đóng bằng Esc (additive); thêm `doctpl.verify.sourceStatus.PUBLISHED`, `doctpl.error.DOCTPL_QR_TOKEN_INVALID`, `doctpl.error.DOCTPL_TEMPLATE_NOT_PUBLISHED` vào 4 dictionary + 13 locale Core.
- Low không sửa: action Outputs reprint/resend/audit (chưa có API trực tiếp theo snapshot, không bịa endpoint); Back/Forward từng filter do Core host `replaceUrl:true` ngoài write scope (ghi nhận cho PM/Architect).
- Kiểm chứng: UI build PASS; UI audit PASS (601 key plugin / 4748 Core); i18n check + strict 100%; validate PASS; server test 8/8; web build PASS. Chưa chạy browser live.

### 7.6. Vòng sửa 3 theo QA retest 4.1 (Developer, 2026-12-06)

Handoff cho QA (không tự đánh Done/DoD):

- `BUG-297` (Medium, tàn dư): thêm `min-w-10 justify-center` cho `doctpl-batch-btn-new` và 6 control Studio (`doctpl-studio-btn-new-version`, `-btn-validate`, `-btn-save`, `doctpl-studio-tab-{design,email,params}`; tab `sources` dùng chung class). Giữ `min-h-10`/`h-10`, không tăng height quá 40. QA đo lại toàn bộ control visible tại 390×844; kỳ vọng 0 phần tử < 40×40, `scrollWidth == innerWidth == 390`.
- `BUG-298` (Medium): `errorRows()` chỉ lấy cột "CHỨNG TỪ" từ `record_code`/`source_doc_code`/`document_code`/`label`; không dùng `code`/`error_code`. Chỉ có `record_id` → `doctpl.common.none` + `[title]=maskId(record_id)` + nút copy ID kỹ thuật; mã lỗi chỉ ở cột "CHI TIẾT LỖI" qua `doctplError`.
- `BUG-299` (Low): `[title]` Job ID ở bảng Hàng loạt và drawer Lỗi lô đổi sang `maskId()`; mask thêm `[title]="item.form_id"` ở Studio tab Tham số. Các `[title]` UUID ngoài write scope (output-drawer, template-registry, mail-log, source-editor) đã ghi nhận tại `BUG-299` §7 để PM cấp gói riêng nếu cần.
- Chỉ sửa: `pages/batch-jobs.component.{ts,html}`, `pages/studio.component.{ts,html}`, không đổi shared component/i18n key/API/route. Stable ID hiện có giữ nguyên.
- Kiểm chứng static: `document-template:ui:build` PASS (main.js 744.99 kB raw / 160.29 kB transfer); `document-template:ui:audit` PASS (0 lỗi; 601 key plugin, 4748 key Core); `i18n:check` + `:strict` 100%; `document-template:validate` PASS; `document-template:server:test` 8/8 PASS; `check-docs` 0 lỗi.
- Chưa kiểm: browser live dual-mode 390×844 / ≥1280 px, 0 `console.error`, đo `getBoundingClientRect()` thực tế. QA sở hữu TR-S16-001 4.2 và quyết định Done.

### 7.7. Vòng sửa 4 theo `BUG-300` (Developer, 2026-12-06)

Handoff cho QA (không tự đánh Done/DoD). Phạm vi hẹp, chỉ tooltip; không đổi layout, route, stable ID, API:

- `pages/template-registry.component.html:241` — `[title]` template ID: `row.template_id` → `maskedTemplateId(row)` (8 ký tự + `…`; full UUID chỉ qua nút copy).
- `pages/template-registry.component.html:419` — `[title]` audit badge: `item.event_type` → `auditEventLabel(item.event_type)` (nhãn i18n, fallback `OTHER`).
- `pages/mail-log.component.html:57` và `:113` — `[title]` provider ID: `row.provider_message_id` → `providerMessage(row)` (mask 10 ký tự + `…`).
- `drawers/output-drawer.component.html:31` — `[title]` record ID: `recordId` → `recordLabel()` (mask 8 ký tự + `…`; full UUID qua nút copy).
- Không sửa `.ts`: 4 helper (`maskedTemplateId`, `auditEventLabel`, `providerMessage`, `recordLabel`) đã có sẵn. Không thêm key i18n.
- Giữ nguyên theo chỉ đạo: `error()`, `row.error_code`, `item.sha256_hash`, `named_query_id`, `webhook_url` (mã nghiệp vụ/lỗi được phép tại tooltip).
- Rà `[title]`/`aria-label` 3 file: 0 UUID 36 ký tự, 0 enum thô.
- Kiểm chứng static: `document-template:ui:build` PASS (main.js 745.02 kB / 160.35 kB transfer); `document-template:ui:audit` PASS (0 lỗi; 601 plugin/4748 Core); `i18n:check` + `:strict` 100% (web 12, mobile 12); `document-template:validate` PASS; `document-template:server:test` 8/8 PASS; `check-docs` 0 lỗi.
- Chưa kiểm: hover tooltip browser thật. QA đo Web ≥ 1280 px và Mobile 390×844, xác nhận tooltip chỉ còn mask/nhãn và 0 `console.error`; QA sở hữu TR-S16-001 4.2.

### 7.8. QA retest 4.2 (2026-12-06)

Kết quả QA live trên baseline `611174c1` + working tree; image `7c351e40`; container `743ba084`; UI `745.02/118.44 kB`:

- `BUG-298/299/300`: **Done (QA)** — xem chi tiết trong từng bug.
- `BUG-297`: **giữ Open (Medium)** — 7 control vòng 3 đã ≥40×40, nhưng quét lại toàn bộ control visible tại 390×844 còn `doctpl-settings-sod-mask` 16×16 (tab Settings → SoD). Đây là tàn dư cùng bản chất touch target, không tạo bug trùng.
- Regression: 4/6 flow Pass, F-06 Pass một phần (do `BUG-297`), F-03 `Not Run` vì không có fixture `.docx`.
- Static gates: UI build PASS (745.02/118.44); UI audit PASS (601/4748); i18n check + strict 100%; validate PASS; server test 8/8; check-docs 0 lỗi (49 file/386 link/534 item/31 ID).
- Browser: 1440×1000 & 390×844; overflow `390=390`; 0 `console.error`, 0 page error; EN 5 màn 0 key thô/0 nhãn tiếng Việt; URL/F5 sort/size/filter, cột ẩn/order, context menu + Esc, drawer footer invariant đều đạt.
- **Chưa đạt điều kiện `Done (QA)`** vì còn 1 Medium mở. PM quyết định mở vòng sửa 5 (chỉ checkbox SoD) hoặc defer có nguồn; TASK-551 tiếp tục `In Review`.

### 7.9. Vòng sửa 5 theo `BUG-297` (Developer, 2026-12-06)

Handoff cho QA (không tự đánh Done/DoD). Phạm vi hẹp, chỉ touch target checkbox; không đổi layout desktop, ID, i18n, route, API:

- Nguyên nhân: CSS mobile `.op-doctpl-root input:not([type='checkbox'])` cố ý bỏ qua checkbox, nên `class="h-4 w-4"` giữ nguyên 16×16 trên mobile.
- Áp `h-10 w-10 shrink-0 sm:h-4 sm:w-4` cho toàn bộ 7 checkbox của plugin (không chỉ ca SoD): `doctpl-batch-create-duplex`, `doctpl-settings-sod-mask`, `doctpl-settings-channel-tls`, `doctpl-studio-prop-show-header`, `doctpl-studio-prop-bold`, `doctpl-templates-columns-toggle-<key>`, `doctpl-source-required`.
- Mobile < `sm`: input đo 40×40 (đáp AC); desktop >= `sm`: `sm:h-4 sm:w-4` giữ 16×16, row height/layout desktop không đổi. `shrink-0` bảo toàn 40px trong flex; label bọc input nên vẫn bấm được cả nhãn; danh sách Columns dùng `truncate` nên không tràn 390.
- Chỉ sửa 5 file HTML trong write scope: `pages/batch-jobs.component.html`, `pages/settings.component.html`, `pages/studio.component.html`, `pages/template-registry.component.html`, `studio/source-editor.component.html`. Không sửa `.ts`, shared component, i18n, `08_testing/*`, REV, `docs/project_management/*`.
- Kiểm chứng static: UI build PASS (`main.js` 745.24/160.35 kB; `styles.css` 118.53/14.90 kB); UI audit PASS (0 lỗi; 601/4748); i18n check + strict 100% (web 4748, mobile 3599, 12 locale); validate PASS; server test 8/8; check-docs 0 lỗi (49 file/415 link/534 item/31 ID).
- Chưa kiểm: browser live 390×844 & >= 640px, đo `getBoundingClientRect()` thực tế của 7 input. QA sở hữu TR-S16-001 4.3 và quyết định Done.

### 7.10. QA retest 4.3 (2026-12-06)

Kết quả QA live trên baseline `611174c1` + working tree vòng sửa 5; image `a93f8af1`; container `ad702fbf`; UI `745.24/118.53 kB`:

- `BUG-297`: **Done (QA)** — 7 checkbox `h-10 w-10 shrink-0 sm:h-4 sm:w-4`: `doctpl-batch-create-duplex`, `doctpl-settings-sod-mask`, `doctpl-settings-channel-tls` và 11 `doctpl-templates-columns-toggle-*` đo live **40×40** tại 390×844; `doctpl-studio-prop-show-header`, `-prop-bold`, `doctpl-source-required` không render ở mobile read-only (Studio chỉ đọc — DES-UI 0.5 §4.5/§5), class probe 40×40 + desktop live 16×16. Toàn bộ 7 checkbox desktop trở lại 16×16, layout không đổi.
- Quét 19 màn/trạng thái mobile: **0 phần tử <40×40** trên 463 lượt control; `scrollWidth = innerWidth = 390`; 0 `console.error`/page error.
- Regression: `BUG-298` (cột "CHỨNG TỪ" = `—` + mask `6faa0712…` + copy; chi tiết dịch), `BUG-299` (tooltip mã lô mask), `BUG-300` (0 UUID title/aria 5 màn + drawer) đều **Pass**; context menu 7 mục + Esc; URL/F5 `q/sort/dir/size`; footer drawer `bg-transparent`; EN 5 màn + Settings 4 tab + Studio + Verify 0 key thô.
- Static gates: UI build PASS (`745.24/118.53`); UI audit PASS (601/4748); i18n check + strict 100% (web 4748, mobile 3599, 12 locale); validate PASS; server test 8/8; check-docs 0 lỗi (49 file/444 link/534 item/31 ID).
- Ảnh mới hậu tố `-v43` (29 ảnh) nhúng trong TR 4.3. **Kết luận:** `Done (QA)`; TR-S16-001 4.3 là canonical duy nhất, QA sign-off `PASS` (0 Critical/High/Medium/Low mở).

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM cấp ID sau audit UI; hợp nhất TASK-S16-011/`BUG-289`/`BUG-290`/`BUG-291`; mở gói Architect + Developer | PM |
| 0.2 | 2026-12-06 | Developer triển khai trọn gói UI remediation; thêm §7 bàn giao, ID inventory và kết quả kiểm chứng; trạng thái `In Review` | Developer |
| 0.3 | 2026-12-06 | QA retest 4.0: i18n/enum/UUID key trên màn chính Pass; phát hiện `BUG-293` (High), `BUG-294` (High), `BUG-295/296/297` (Medium); chưa đạt DoD, giữ `In Review` | QA/QC |
| 0.4 | 2026-12-06 | Developer vòng sửa 2 xử lý 2 High + 3 Medium và các Low an toàn; thêm §7.5; giữ `In Review` chờ QA retest | Developer |
| 0.5 | 2026-12-06 | QA retest TR-S16-001 4.1: hết High; `BUG-292/293/294/295/296` Done (QA); phát hiện `BUG-297` tàn dư (batch/studio control <40) và `BUG-298` (cột chứng từ lô in mã lỗi thô) → giữ `In Review`, chưa Done | QA/QC |
| 0.6 | 2026-12-06 | Developer vòng sửa 3 xử lý `BUG-297/298/299`; thêm §7.6 handoff và kết quả kiểm chứng; giữ `In Review` chờ QA retest 4.2 | Developer |
| 0.7 | 2026-12-06 | Developer vòng sửa 4 đóng `BUG-300` (mask 5 tooltip UUID/enum thô ở template registry, mail log, output drawer); thêm §7.7; giữ `In Review` chờ QA retest 4.2 | Developer |
| 0.8 | 2026-12-06 | QA retest 4.2: `BUG-298/299/300` Done (QA); `BUG-297` còn 1 Medium (checkbox SoD 16×16) → giữ `In Review`, chưa Done; thêm §7.8 | QA/QC |
| 0.9 | 2026-12-06 | Developer vòng sửa 5 xử lý `BUG-297`: touch target responsive cho 7 checkbox (mobile 40×40, desktop 16×16); thêm §7.9 handoff; giữ `In Review` chờ QA retest 4.3 | Developer |
| 0.10 | 2026-12-06 | QA retest 4.3: `BUG-297` Done (QA); 19 trạng thái mobile 0 phần tử <40×40; regression `BUG-298/299/300` Pass; static gates PASS; thêm §7.10; chuyển `Done (QA)` | QA/QC |
