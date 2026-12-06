# [DES-UI-S16-001] Thiết Kế Giao Diện UI/UX Web & Mobile Ionic (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S16-001 / Thiết kế UI/UX (Web & Mobile) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | **Design Ready — Owner-requested UI refinement 2026-12-06** (Self-reviewed; chưa có phê duyệt độc lập cho DES 0.5) / **0.5** / 2026-12-06 |
| Owner / reviewer | Solution Architect / Self-reviewed; Pending independent review (Owner request 2026-12-06) |
| Đầu vào | [DES-API-S16-001](../api/01_DES-API-S16-001_document_template_api.md) 0.4, [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md), [CONF-S16-001](../../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (`AC-18`–`AC-20`), [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (`Q-S16-21`, `Q-S16-24`, `Q-S16-26`), [TASK-551](../../07_items/TASK-551_ui_readability_density_and_interaction_remediation.md) 0.1, [BUG-292](../../07_items/BUG-292_raw_i18n_keys_and_identifiers_exposed.md) 0.1, `BUG-289`/`BUG-290`/`BUG-291` |
| Đọc trước / đọc tiếp | [DES-API-S16-001](../api/01_DES-API-S16-001_document_template_api.md) / [TRACE-S16-001](../01_TRACE-S16-001_requirements_traceability.md) |

> **Phạm vi 0.5 (UI refinement trong scope Sprint 16 đã duyệt).** Chỉ siết bất biến hiển thị, mật độ, route-state và i18n của giao diện hiện hành. **Không đổi nghiệp vụ, AC, API, DB hay quyền.** Baseline kỹ thuật là working tree hiện tại của `plugins/document-template/web` (gồm các thay đổi chưa commit của phiên trước); 0.5 thay thế các quy tắc UI mâu thuẫn ở 0.4, không thay thế contract API/DB.

---

## 1. Quy chuẩn bất biến bắt buộc (`ui_ux_standards.md` & `AGENTS.md`)

### 1.1. Readable Content Invariant (bắt buộc, áp dụng cho 100% màn hình)

Không một vị trí nào trên UI được hiển thị nội dung mà người dùng nghiệp vụ không đọc hiểu. Phạm vi gồm: label, title, tooltip, `aria-label`, `placeholder`, badge, cột bảng, ô dữ liệu, empty/error state, toast, drawer, context menu, action sheet, mobile.

**R1 — Không lộ khóa i18n thô.** Chuỗi hiển thị không được trùng mẫu khóa: `doctpl.*`, `enum.*`, `PLUGIN_DOCTPL_*`, `COMMON_*`, `DOCTPL_*`. `TranslatePipe`/`I18nService.t` trả lại key khi thiếu khóa là **defect**, không phải fallback chấp nhận được. Mọi key dùng trong `.html`/`.ts` phải tồn tại ở **cả `vi` và `en`** của cả hai bản dictionary (§5).

**R2 — Không hardcode chuỗi hiển thị.** Cấm text tiếng Việt/tiếng Anh viết trực tiếp trong `.html` hoặc `.ts` cho nhãn, watermark, tên phần tử mặc định, cột bảng mặc định, chữ ký mẫu, toast, `aria-label`, `title`, `placeholder` (kể cả `'—'`, `'ACTIVE'`, `'INACTIVE'`, `'true'`, `'false'`). Toàn bộ đi qua key i18n; chuỗi có tham số dùng `params` (`{n}`, `{value}`, `{code}`), không cộng chuỗi trong template.

**R3 — `en.json` phải là tiếng Anh.** Không còn ký tự tiếng Việt (`à-ỹ`, `À-Ỹ`, `đ/Đ`) trong giá trị của `en.json`. Không còn khóa trùng hoặc khóa có khoảng trắng đầu/cuối (ví dụ `"enum.doctpl_cardinality.ONE "`); khóa trùng kiểu này làm bản dịch không bao giờ được dùng và lộ giá trị sai.

**R4 — Enum phải qua từ điển.** Mọi giá trị enum đóng (do nền tảng sở hữu) phải render qua `enum.doctpl_*` hoặc nhóm tương ứng; không render `NONE/DRAFT/PUBLISHED/PENDING_APPROVAL/CANCELLED/COPY_N/true/false/ACTIVE/INACTIVE` thô ở bất kỳ vị trí nào. Danh mục bắt buộc:

| Nhóm enum | Nguồn giá trị | Nhóm khóa bắt buộc | Trạng thái hiện tại |
| :--- | :--- | :--- | :--- |
| Phạm vi mẫu | `SYSTEM/TENANT/BRANCH` | `enum.doctpl_scope.*` | Đủ |
| Chế độ thiết kế | `OFFICE_FILE/VISUAL_PRINT/VISUAL_LABEL` | `enum.doctpl_designer.*` | Đủ |
| Trạng thái phiên bản | `DRAFT/PENDING_APPROVAL/PUBLISHED/REJECTED/ARCHIVED` | `enum.doctpl_status.*` | Đủ |
| Watermark | `NONE/DRAFT/PENDING_APPROVAL/CANCELLED/COPY_N` | `enum.doctpl_watermark.*` | **Thiếu hoàn toàn** |
| Định dạng xuất | `PDF/DOCX/XLSX/HTML` | `enum.doctpl_format.*` | Chưa có; đang hiện raw/`label` thô |
| Hành động xuất | `EXPORT/PRINT/EMAIL_ATTACHMENT/BATCH` | `enum.doctpl_action.*` | Đủ |
| Trạng thái/loại lô | `QUEUED/PROCESSING/COMPLETED/PARTIAL_FAILED/FAILED`, `MERGED_PDF/BULK_ZIP` | `enum.doctpl_batch_status.*`, `enum.doctpl_batch_type.*` | Đủ |
| Trạng thái/kích hoạt email | 7 trạng thái giao, 3 trigger | `enum.doctpl_email_status.*`, `enum.doctpl_trigger.*` | Đủ |
| Nhà cung cấp email | 6 provider | `enum.doctpl_mail_provider.*` | Đủ |
| Kết quả QR | `VALID/STALE_MODIFIED/SOURCE_CANCELLED/REVOKED/INVALID_TOKEN` | `enum.doctpl_verify.*` | Đủ |
| Chế độ SoD | `ENFORCED/RELAXED_SINGLE_APPROVER` | `enum.doctpl_sod_mode.*` | Đủ (phải sửa giá trị tiếng Việt trong `en.json`) |
| Loại nguồn dữ liệu | `ENTITY/FORM/WORKFLOW/PARAM/COMPUTED` | `doctpl.source.type.*` | Chưa có; đang hiện `cardinality_hint`/kind thô |
| Vòng đời nguồn | `DRAFT/VALIDATED/STALE/DISABLED` | `doctpl.source.status.*` | Chưa có; đang hiện raw |
| Số lượng bản ghi | `ONE/MANY` | `enum.doctpl_cardinality.*` | Đủ; **xóa khóa có dấu cách cuối** |
| Kiểu trường | `STRING/NUMBER/DECIMAL/BOOLEAN/DATE/DATETIME/ENUM/IMAGE/SIGNATURE/GRID/JSON` | `enum.doctpl_field_type.*` | Chưa có; đang hiện raw |
| Độ nhạy cảm | `PUBLIC/INTERNAL/PII/FINANCIAL/SECRET` | `doctpl.sensitivity.*` | Chưa có; đang hiện raw |
| Kiểu liên kết | `INNER/LEFT` | `enum.doctpl_join.*` | Đang dùng `doctpl.join.*` trả chữ INNER/LEFT |
| Khi thiếu dữ liệu | `FAIL/EMPTY` | `enum.doctpl_missing.*` | Đang dùng `doctpl.missing.*` |
| Khổ giấy | `A4/A5/K80/K58/LABEL_MM` | `enum.doctpl_paper.*` | Chưa có; `LABEL_MM` hardcode `TEM NHÃN (mm)` |
| Ngôn ngữ | `vi/en` | `enum.doctpl_lang.*` | Chưa có; đang hiện raw |
| Loại tài sản | `LOGO/STAMP/SIGNATURE` | `enum.doctpl_asset_type.*` | Chưa có; đang hiện raw |
| Trạng thái bản ghi | `ACTIVE/INACTIVE` | `doctpl.status.active`, `doctpl.status.inactive` | `inactive` chưa có |
| Mức chẩn đoán | `FAIL/WARN` | `doctpl.severity.*` | Chưa có |
| Loại sự kiện kiểm toán | `APPROVAL_*`, `OUTPUT_*`, `TEMPLATE_DIFF`, ledger events | `doctpl.audit.event.*` | Chưa có; đang hiện raw |

**R5 — Enum mở / mã nghiệp vụ ngoài plugin.** `module_code`, `entity_type`, `source_entity_type` là mã nghiệp vụ (không phải enum đóng) và được hiển thị dưới nhãn cột i18n; không hiển thị UUID thay thế. Nếu API trả `display_name`, ưu tiên `display_name`; nếu không, hiển thị mã nghiệp vụ đã trim. Giá trị lạ của enum đóng **không được render raw**: map qua từ điển, thiếu thì dùng `doctpl.common.unknown`; raw code chỉ nằm trong tooltip kỹ thuật có nhãn i18n.

**R6 — UUID/ID kỹ thuật.** Quy tắc hiển thị cố định:

| Nhóm | Ví dụ | Quy tắc |
| :--- | :--- | :--- |
| Mã nghiệp vụ | `document_code`, `template_code`, mã lô rút gọn | Hiển thị trực tiếp, có nhãn cột i18n |
| UUID | `recordId`, `snapshot_id`, `job_id`, `form_id`, `branch_id`, `template_id` | **Không hiển thị đầy đủ.** Ưu tiên mã nghiệp vụ/tên đọc hiểu; nếu không có, hiển thị `doctpl.common.none`. Tooltip chỉ chứa mã rút gọn 8 ký tự (`maskId()`); copy đầy đủ chỉ qua hành động "Sao chép ID kỹ thuật" tường minh |
| Mã toàn vẹn | `sha256_hash` | Bảng hiển thị 12 ký tự đầu + `…`; drawer chi tiết hiển thị đầy đủ trong khối có nhãn `doctpl.table.sha256` và nút copy |
| Metadata kỹ thuật | `schema_hash`, `named_query_id`, `query_version`, `plugin_key`, `element.id`, `provenance_manifest` | Chỉ trong `<details>` "Thông tin kỹ thuật"/"Nguồn gốc dữ liệu" (mặc định đóng, summary i18n) hoặc tooltip có nhãn i18n. Không là nội dung chính của panel/step/drawer |
| Tenant nội bộ | `tenant_id` | **Không hiển thị ở mọi màn hình plugin** |
| `{{...}}` | `{{employee.full_name}}` | Chỉ được xuất hiện trong ngữ cảnh tác giả (Merge Field Picker, canvas thiết kế, ô binding) và phải có nhãn i18n giải thích; **cấm** trong preview/output/danh sách/drawer/verify |

**R7 — Boolean/null.** `true/false` thay bằng `doctpl.common.yes/no`; giá trị rỗng/`null`/`undefined` thay bằng `doctpl.common.none` (giá trị `—` nằm trong dictionary, không hardcode dấu gạch).

**R8 — Lỗi và cảnh báo.** `code` API render qua `doctpl.error.<UPPER_SNAKE_CASE>`; mã QR warning qua `doctpl.verify.warning.<CODE>`; diagnostic qua `doctpl.error.<CODE>`. Không có key thì hiển thị `doctpl.error.generic`/`doctpl.common.unknown`; raw code chỉ trong tooltip. Không đưa tiếng Việt/tiếng Anh tự do vào `errors` phía backend (giữ nguyên contract API).

**R9 — Số copy / watermark.** `copy_number = 0` hiển thị `doctpl.copy.original`; `copy_number = n > 0` hiển thị `doctpl.copy.nth` với `params {n}`. Watermark hiển thị `enum.doctpl_watermark.*`; `COPY_N` dùng `enum.doctpl_watermark.COPY_N` với `{n}`. Không dùng chuỗi `BẢN NHÁP/CHỜ DUYỆT/TỪ CHỐI/LƯU TRỮ` hardcode.

**R10 — Kiểm tra tại mọi ngôn ngữ.** Mọi màn hình phải được kiểm ở `vi` và `en`; chuyển ngôn ngữ không được để lại nhãn cũ, key thô hoặc tiếng Việt trong `en`.

### 1.2. Density & Tooltip Invariant

- **Mật độ ERP**: nền `text-xs` (12px), tiêu đề panel `text-sm` (13px), phụ đề tối đa `text-[11px]`; padding `p-1`, `p-1.5`, `p-2`; `gap-1`, `space-y-1.5`; chiều cao dòng bảng 28–34px (`py-1.5`); toolbar 40–44px. Không tăng cỡ chữ/padding để lấp chỗ.
- **Bỏ subtitle/banner/hint dài mặc định**: mỗi màn hình/panel chỉ giữ **một tiêu đề ngắn**. Các khối phải xóa/thay:

| Vị trí | Nội dung hiện tại | Thay thế bắt buộc |
| :--- | :--- | :--- |
| App header | Dòng `PLUGIN_DOCTPL_SUBTITLE` | Bỏ dòng; icon `info` cạnh tiêu đề + `doctpl.tooltip.app.about` |
| Kho mẫu | `<p>` subtitle dưới `<h1>` | Bỏ; icon `info` + `doctpl.tooltip.templates.about` |
| Settings > Kênh email | `doctpl.settings.mail.hint` | Bỏ dòng; icon `info` + `doctpl.tooltip.settings.mail` |
| Settings > Thương hiệu | `doctpl.settings.brands.hint` | Bỏ dòng; icon `info` + `doctpl.tooltip.settings.brands` |
| Settings > Form tham số | `doctpl.settings.params.hint` | Bỏ dòng; icon `info` + `doctpl.tooltip.settings.params` |
| Settings > SoD | `doctpl.settings.sod.hint` | Bỏ dòng; icon `info` + `doctpl.tooltip.settings.sod` |
| Settings > Mail footer | Banner `doctpl.settings.mail.smtpHint` | Icon `info` cạnh tiêu đề bảng + tooltip cùng key |
| Verify | `doctpl.verify.hint` | Bỏ dòng; icon `info` + `doctpl.tooltip.verify` |
| Output Drawer | `doctpl.outputDrawer.previewHint` | Icon `info` + tooltip `doctpl.tooltip.output.preview` |

- **Icon + tooltip thay nhãn phụ**: mọi thông tin giải thích/SLA/giới hạn/điều kiện nghiệp vụ chuyển vào tooltip i18n. Tooltip chỉ bổ trợ, **không thay thế** thông tin bắt buộc phải thấy: trạng thái, lỗi chặn, quyền, cảnh báo SoD, số copy, watermark vẫn hiển thị trực tiếp.
- **Quy tắc tooltip**: dùng `app-icon` (`info`, `help-circle`, `shield`, `clock`, `filter`, `settings`, `lock`) + `[title]` và `[attr.aria-label]` cùng một key i18n; nội dung tối đa 1 câu, không emoji, không HTML. Mobile không phụ thuộc hover: thông tin quan trọng giữ visible hoặc đưa vào action sheet.
- **Breakpoint giữ/ẩn chữ**:

| Breakpoint | Hành vi nhãn nút | Ghi chú |
| :--- | :--- | :--- |
| `>= 1280px` (`xl`) | Nút hành động chính: icon + nhãn ngắn; tiện ích: icon-only + tooltip | Không dùng subtitle |
| `768–1279px` (`md`–`lg`) | Hành động chính giữ nhãn nếu đủ chỗ; tiện ích icon-only | Toolbar không wrap quá 2 hàng |
| `< 768px` | Toàn bộ icon-only, touch `>= 40x40px`, tooltip qua `aria-label`; thao tác phụ gom Action Sheet | Không cắt nhãn thành chữ vô nghĩa |

- **Zero-Emoji**: 0 ký tự emoji/Unicode trang trí trong template, i18n, context menu, action sheet. Icon luôn là `app-icon`/SVG độc lập. Cấm dùng `↑`/`↓` text trong template; dùng icon `chevron-up`/`chevron-down` hoặc component sort.
- **Design Token**: dùng `ColorVariant`, `SizeVariant`, `ShapeVariant` từ `@shared/enums`; không tạo variant cục bộ, không `rounded-xl`/`rounded-full`.

### 1.3. Stable Element ID Invariant

- Khuôn mẫu `<plugin>-<screen>-<element>[-<key>]`, ASCII `kebab-case`. Plugin namespace chính thức trên UI là **`doctpl`** (alias ngắn của plugin id `document-template`, khớp permission `doctpl:*` và TASK-551); custom element do Core mount giữ nguyên `op-doctpl-*`.
- Root mỗi màn hình: `doctpl-app-root`, `doctpl-templates-root`, `doctpl-studio-root`, `doctpl-source-root`, `doctpl-outputs-root`, `doctpl-emails-root`, `doctpl-batch-root`, `doctpl-settings-root`, `doctpl-verify-root`, `doctpl-output-drawer-root`, `doctpl-canvas-root`, `doctpl-preview-root`.
- 100% phần tử tương tác và dữ liệu cần assert có `id`: tab, nút, input/select/textarea, checkbox, filter chip, cột, dòng, ô, badge trạng thái, empty/loading/error, drawer, context menu item, action sheet item, phân trang.
- `<key>` dùng khóa nghiệp vụ ổn định: `template_id`, `snapshot_id`, `job_id`, `email_log_id`, `channel_id`, `field_id`, `element.id` đã persist. Không dùng index mảng khi đã có khóa nghiệp vụ; không dùng text hiển thị/i18n/class làm selector.
- **`element.id` của Visual Studio**: cấm sinh bằng `Date.now()`/`Math.random()` cho phần tử mới. Sinh deterministic `${band}-${type.toLowerCase()}-${seq}` (ví dụ `body-text-1`, `header-image-2`), `seq` là số nguyên kế tiếp chưa dùng trong band; persist vào layout. Layout cũ đã có ID random vẫn giữ nguyên dữ liệu (không migration), DOM id suy ra deterministic từ giá trị đã persist; không hiển thị ID thô trên toolbar (chỉ tooltip `doctpl.tooltip.studio.elementId`).
- **Component dùng chung**: `app-sharp-input`/`app-sharp-select` phải nhận ID tường minh từ consumer; cấm bỏ trống để rơi vào default random. Trong scope TASK-551, mọi usage phải truyền `[id]` ổn định; refactor shared sang `inputId`/`buttonId`/`panelId`/`hostId` là **follow-up ngoài scope** (ghi tại §8). Với `app-sharp-button` chưa có `buttonId`, QA dùng selector neo `#<id> button` và selector này phải ghi trong inventory.
- **Không ID trùng** trong cùng document, kể cả stacked drawer/context menu. ID không đổi khi đổi filter/sort/page/ngôn ngữ/theme/F5.
- Developer bàn giao **ID inventory** (màn hình, phần tử, ID, selector QA) trong item/handoff trước khi QA retest.

---

## 2. Bản đồ Route & Đồng bộ URL (Route-Driven State)

### 2.1. Canonical path & chống lặp tiền tố (BUG-290)

- URL canonical bên ngoài: `/settings/apps/document-template/<segment>?<query>`; Core ghép prefix **đúng một lần**.
- Plugin chỉ phát **segment tương đối**: `/templates` (hoặc rỗng), `/outputs`, `/emails`, `/batch-jobs`, `/settings`, `/studio/:templateId`, `/verify/:token`.
- `DoctplRouteService.navigate()` là nơi duy nhất được phép ghép path tuyệt đối và phải **idempotent**: nếu nhận path đã có `/apps/document-template` thì chuẩn hóa về một prefix, không ghép thêm. Component không hardcode `/apps/document-template` trong `navigate`/`patchQuery`; `patchQuery` dùng `routePath()` (pathname hiện tại).
- Chấp nhận legacy `?tab=templates|outputs|...` khi đọc, chuẩn hóa sang segment và redirect giữ nguyên filter; mọi ghi mới dùng segment.
- Kiểm chứng: click tab, mở Studio, mở drawer, F5 — URL cuối chỉ có một chuỗi `/apps/document-template`.

### 2.2. Bảng route/query contract

| Màn hình | Path canonical | Query keys bắt buộc | Ghi chú |
| :--- | :--- | :--- | :--- |
| App shell | `/templates` \| `/outputs` \| `/emails` \| `/batch-jobs` \| `/settings` | Không thêm `tab` khi ghi mới | Tab = segment; `?tab=` chỉ đọc legacy |
| Kho mẫu | `/templates` | `q`, `module`, `scope`, `status`, `designerMode`, `lang`, `branchId`, `sort`, `dir`, `page`, `size`, `drawer=detail\|create\|clone\|audit\|columns`, `templateId`, `auditTab=lineage\|approval\|diff\|print-log` | Filter đổi ⇒ `page=0`; đóng drawer xóa `drawer` + key ID |
| Studio | `/studio/:templateId` | `versionId`, `studioTab=design\|sources\|email\|params`, `leftPanel=blocks\|data`, `rightPanel=preview\|properties`, `zoom`, `previewZoom`, `previewRecordId`, `paper` | `versionId` mặc định = bản mới nhất; panel chỉ là tab, không phải state ẩn |
| Data Source Designer | `/studio/:templateId` | `drawer=source-editor`, `step=1..5`, `sourceKey`, `sourceTab=fields\|join\|limits\|errors`, `q` (tìm field/nguồn), `fieldSort`, `fieldDir`, `fieldPage`, `fieldSize` | Mở/đóng drawer và bước đều lên URL; F5 khôi phục đúng |
| Lịch sử xuất | `/outputs` | `q`, `format`, `actionMode`, `sort`, `dir`, `page`, `size`, `drawer=output`, `snapshotId` | Double-click row = mở `?drawer=output&snapshotId=...` |
| Nhật ký email | `/emails` | `q`, `status`, `triggerMode`, `sort`, `dir`, `page`, `size`, `drawer=email`, `emailLogId` | Như trên |
| Batch jobs | `/batch-jobs` | `q`, `status`, `jobType`, `sort`, `dir`, `page`, `size`, `drawer=job`, `jobId` | Drawer lỗi dùng `jobId` rút gọn trên UI nhưng query giữ UUID |
| Settings | `/settings` | `settingsTab=mail\|sod\|brands\|params` + query riêng từng bảng (§2.3) | `settingsTab` mặc định `mail`; đổi tab reset page riêng tab đó |
| Verify | `/verify/:token` | `token` (path), không cần state khác | Token không log ra console/URL khác |
| Output Drawer (cross-plugin) | Host route (không thuộc plugin) | `doctplDrawer=doc-output`, `doctplStep=preview\|email`, `doctplRecordId`, `doctplTemplateId`, `doctplFormat`, `doctplAuditTab` | **Namespaced** để không đè `drawer` của plugin host; stacked audit dùng `doctplDrawer=audit` |
| Mobile | `/m/document-template` (theo DES 0.4) | Giữ `mTab`, `drawer`, `step` tương ứng | Chỉ đọc danh sách/preview; không mở Source Editor |

- **Drawer key theo ngữ cảnh**: khi màn hình do plugin tự sở hữu (Templates/Studio) dùng `drawer=`; khi `<op-doctpl-output-drawer>` mount trên màn hình của plugin khác, dùng `doctplDrawer=` để hiện thực `AC-19` (`doc-output|audit`) mà không đè `drawer` của host. Không ghi hai key cùng lúc.

### 2.3. Query riêng 3 bảng Settings (client-side)

Ba API Settings trả list (không phân trang); UI lọc/sắp xếp/phân trang **phía client** trên dữ liệu đã tải, không đổi backend.

| Bảng | Query keys | Mặc định |
| :--- | :--- | :--- |
| Kênh email | `mailQ`, `mailProvider`, `mailScope`, `mailStatus`, `mailSort`, `mailDir`, `mailPage`, `mailSize` | `mailSort=updated_at`, `mailDir=desc`, `mailPage=0`, `mailSize=20` |
| Tài sản thương hiệu | `brandQ`, `brandType`, `brandStatus`, `brandSort`, `brandDir`, `brandPage`, `brandSize` | `brandSort=created_at`, `brandDir=desc` |
| Form tham số | `paramQ`, `paramScope`, `paramActive`, `paramSort`, `paramDir`, `paramPage`, `paramSize` | `paramSort=template_code`, `paramDir=asc` |

Giá trị mặc định **không ghi lên URL**; filter đổi reset page của bảng đó; đổi `settingsTab` không làm mất query của tab khác (F5 trên tab nào khôi phục tab đó).

### 2.4. Đồng bộ hai chiều

- Mọi thao tác tab/filter/sort/page/size/drawer/stepper ghi URL qua `patchQuery`; đọc lại trong `ngOnInit` và subscribe path/query để Back/Forward cập nhật UI.
- Cấm giữ trạng thái điều hướng thuần `signal()` không lên URL.
- `page` luôn là 0-based; `size` chỉ nhận `20/50/100/200`; sort mặc định theo bảng.
- Drawer mở = thêm query; đóng = xóa query; stacked drawer giữ key của drawer dưới.
- Đổi filter/sort làm reset `page=0` (trừ khi query chỉ đổi `page`/`size`).

---

## 3. Kiến trúc Sticky Scroll Table & Context Menu Chuột Phải (`AC-18`)

### 3.1. Bảy bảng dữ liệu bắt buộc

Bốn bảng nghiệp vụ (Kho mẫu, Lịch sử xuất, Nhật ký email, Batch jobs) và **ba bảng Settings** (Kênh email, Tài sản thương hiệu, Form tham số) đều dùng `@shared/components/table` (`app-table`, `app-table-columns`, `app-pagination`, `app-filter-strip`) + `ContextMenuService`.

| Bảng | Cột mặc định (ẩn/đổi thứ tự được) | Bộ lọc | Context menu (Desktop) / Action Sheet (Mobile) |
| :--- | :--- | :--- | :--- |
| **Kho mẫu** | `template_code`, `name`, `module_code`, `scope_level`, `branch_name`, `designer_mode`, `paper_preset`, `lang`, `active_version_number`, `version_status`, `updated_at` | `q`, `module`, `scope`, `status`, `designerMode`, `lang`, `branchId` | Mở Studio; Xem trước; Nhân bản Override; Trình duyệt; Duyệt Publish; Audit; Lưu trữ; Lọc theo ô; Sắp xếp; Cấu hình cột |
| **Lịch sử xuất** | `source_doc_code`, `source_entity_type`, `template_code`, `template_version_number`, `output_format`, `action_mode`, `watermark_applied`, `copy_number`, `sha256_hash` (rút gọn), `created_by_name`, `created_at` | `q`, `format`, `actionMode`, `from`, `to` | Xem chi tiết; Tải tệp; Copy SHA-256; In lại bản gốc (Reprint Override); Gửi lại email; Thu hồi; Audit; Lọc theo ô; Sắp xếp; Cấu hình cột |
| **Nhật ký email** | `source_doc_code`, `to_addresses`, `subject`, `trigger_mode`, `status`, `bounce_reason`, `retry_count`, `provider_message_id`, `sent_at` | `q`, `status`, `triggerMode`, `from`, `to` | Xem nội dung; Xem lỗi SMTP/Bounce; Gửi lại; Mở PDF đính kèm; Lọc theo ô; Sắp xếp; Cấu hình cột |
| **Batch jobs** | `job_id` (rút gọn), `job_type`, `entity_type`, `template_code`, `total_count`, `processed_count`, `failed_count`, `status`, `duplex_padding`, `created_at` | `q`, `status`, `jobType` | Tải kết quả; Xem lỗi; Chạy lại lỗi; Lọc theo ô; Sắp xếp; Cấu hình cột |
| **Settings — Kênh email** | `provider_type`, `scope_level`, `sender_email`, `webhook_url`, `status`, `updated_at` | `mailQ`, `mailProvider`, `mailScope`, `mailStatus` | Cấu hình kênh; Copy Webhook URL; Copy email người gửi; Lọc theo nhà cung cấp; Sắp xếp; Cấu hình cột |
| **Settings — Tài sản thương hiệu** | `asset_type`, `name`, `scope_level`, `mime_type`, `sha256_hash` (rút gọn), `status` | `brandQ`, `brandType`, `brandStatus` | Xem tệp (Signed URL); Copy checksum; Lọc theo loại; Sắp xếp; Cấu hình cột |
| **Settings — Form tham số** | `template_code`, `entity_type`, `scope_level`, `form_ref` (phiên bản form ghim `v{n}` hoặc `doctpl.common.none`), `active` | `paramQ`, `paramScope`, `paramActive` | Lọc theo mẫu; Lọc theo trạng thái; Sắp xếp; Cấu hình cột |

Không thêm action cần API mới (ví dụ "Đặt mặc định", "Tắt kênh") trong 0.5. Chỉ dùng action đã có ở API hiện hành.

### 3.2. Vỏ cuộn cố định Header/Footer

- Cấu trúc: `<div class="flex min-h-0 flex-1 flex-col overflow-hidden">` → toolbar `shrink-0` → `<div class="min-h-0 flex-1 overflow-auto">` chứa bảng → footer `app-pagination` `shrink-0 border-t`.
- `thead` `sticky top-0 z-10 bg-surface-muted`; chỉ `tbody` cuộn dọc; cuộn ngang nằm trong container bảng, không làm page scroll.
- **Mobile `< 768px`**: bỏ `min-w-[820px]` trên 3 bảng Settings. Dùng container `overflow-x-auto` với cột đầu sticky hoặc ẩn bớt cột qua preference; `document.documentElement.scrollWidth == innerWidth` (390). Không có scroll ngang cấp trang.
- Empty/loading/error dùng `app-skeleton`, key empty i18n, error banner `code` + nút thử lại i18n.

### 3.3. Cột & preference

- `app-table-columns` cho bật/tắt cột, đổi thứ tự, nút khôi phục mặc định; lưu `localStorage` theo khóa `doctpl.table.<screen>.prefs` (`.templates`, `.outputs`, `.emails`, `.batch`, `.settings-mail`, `.settings-brands`, `.settings-params`).
- `pageSizeOptions = [20, 50, 100, 200]`; page/size nằm trên URL, không chỉ localStorage.
- Header cell hiển thị nhãn i18n; sort indicator bằng icon, không dùng ký tự `↑`/`↓`.

### 3.4. Context menu & Mobile fallback

- Mỗi bảng có `contextMenuItems`; menu đóng bằng `Esc`/click ngoài, tự né mép viewport; item có `id` dạng `doctpl-<screen>-context-<action>`.
- Context menu tối thiểu có nhóm: xem/mở, thao tác nghiệp vụ theo quyền, copy mã, lọc nhanh theo giá trị ô, sắp xếp, cấu hình cột.
- Mobile: mỗi row có nút `...` `>= 40x40px` mở Action Sheet/Drawer cùng danh sách item; item cao `>= 40px`; không phụ thuộc chuột phải.

---

## 4. Đặc tả các giao diện trọng tâm

### 4.0. Ma trận Screen → Nội dung đọc hiểu → Dữ liệu kỹ thuật → ID prefix

| Màn hình | Nội dung phải đọc hiểu | Dữ liệu kỹ thuật phải ẩn/tooltip | ID prefix |
| :--- | :--- | :--- | :--- |
| App shell | Tên plugin, 5 tab icon + nhãn, hành động làm mới | Không có | `doctpl-app-*` |
| Kho mẫu | Tên/mã mẫu, phạm vi, chế độ, khổ giấy, ngôn ngữ, trạng thái, ngày cập nhật | `template_id` (tooltip mở drawer/Audit); audit `metadata` | `doctpl-templates-*` |
| Studio | Tên mẫu, `template_code`, phiên bản, trạng thái, paper, palette, layers, thuộc tính | `element.id` (tooltip), `versionId` (tooltip), `source_key` kỹ thuật | `doctpl-studio-*` |
| Data Source Designer | Tên nguồn, loại nguồn, số bản ghi, số trường, trạng thái, lỗi đọc hiểu | `plugin_key`, `entity_type`, `named_query_id`, `query_version`, `schema_hash`, `tenant_id` (không hiển thị) | `doctpl-source-*` |
| Lịch sử xuất | Mã chứng từ, mẫu, phiên bản, định dạng, hành động, watermark, số copy, người tạo, thời gian | `snapshot_id`, `provenance_manifest`, `sha256_hash` đầy đủ | `doctpl-outputs-*` |
| Nhật ký email | Người nhận, tiêu đề, trigger, trạng thái, bounce, số lần gửi lại | `email_log_id`, `provider_message_id` (tooltip/copy) | `doctpl-emails-*` |
| Batch jobs | Mã lô rút gọn, loại lô, tiến độ, trạng thái, đệm 2 mặt | `job_id` đầy đủ, `error_items` JSON thô | `doctpl-batch-*` |
| Settings | Tab, kênh/provider, scope, người gửi, webhook, trạng thái; tài sản; form tham số; SoD | `channel_id`, `form_id`, `sha256_hash` đầy đủ, secret | `doctpl-settings-*` |
| Verify | Kết quả, mã chứng từ, trạng thái nguồn, thời điểm, cảnh báo | Token thô (chỉ input), warning code gốc | `doctpl-verify-*` |
| Output Drawer | Tên mẫu, định dạng, trạng thái phiên bản, chứng từ nguồn, bước, email | `recordId` (mask/tooltip), `template_id` | `doctpl-output-drawer-*` |
| Canvas | Band/mục, nhãn phần tử, binding tác giả | `element.id` (tooltip) | `doctpl-canvas-*` |
| Preview | Giá trị đã trộn, watermark, số trang | Không hiển thị ID/kỹ thuật | `doctpl-preview-*` |

### 4.1. Dual-Mode Split-View Studio (`/studio/:templateId`)

- **Top compact toolbar (40–44px)**: Quay lại, tên mẫu + badge phạm vi phiên bản, chọn phiên bản (label `v{n} · enum status`), `Lưu nháp`, `Kiểm tra`, `Trình duyệt Publish`. Bỏ subtitle; metadata phụ (`template_code`, `module_code`, paper) hiển thị 1 dòng `text-[11px]` có nhãn/tooltip, không thêm banner.
- **Tab**: `Thiết kế | Nguồn dữ liệu | Email | Form tham số`; `studioTab` lên URL. Panel trái/phải là tab (`leftPanel`, `rightPanel`) lên URL; trạng thái mở/đóng panel lưu localStorage (`doctpl.studio.panels`) vì là layout, không phải điều hướng.
- **Khung trái**: Merge Field Picker + Layers; search; nhóm `org.*`, `doc.*`, `custom.*`, `approval.*`, `params.*`, formatters. Field hiển thị `alias` đọc hiểu + badge `doctpl.sensitivity.*`; `field_path` chỉ tooltip. Copy tag giữ toast i18n.
- **Khung giữa**: Canvas (Visual) hoặc Office toolbar. Office hiển thị trạng thái `source_format`; giới hạn upload đặt trong tooltip `doctpl.tooltip.studio.officeLimits`, không banner.
- **Khung phải**: Preview PDF; chọn chứng từ mẫu bằng input có placeholder `doctpl.studio.preview.recordPlaceholder` (không phải "UUID"); `previewRecordId` lên URL; zoom lên URL; diagnostics hiển thị message `doctpl.error.<CODE>` + source `source_key`; raw code trong tooltip.
- **Thuộc tính phần tử**: nhãn `X/Y/Rộng/Cao/Font/Căn lề/Đậm/Lặp tiêu đề` qua i18n; giá trị mm/pt hiển thị số + đơn vị (đơn vị nằm trong key i18n hoặc hậu tố kỹ thuật cho phép). Không hiển thị `element.id` trên toolbar; chỉ tooltip.
- **Danh sách phiên bản**: option hiển thị `v{n} · {enum version status}`; không raw `DRAFT/PUBLISHED`.
- **Mobile**: read-only shell; danh sách nguồn/field hiển thị `source_key` + badge `doctpl.source.status.*`/`enum.doctpl_cardinality.*`; preview PDF; không mở canvas/source-editor; thông báo read-only ngắn, không banner dài.

### 4.1a. Data Source Designer — thiết kế văn bản từ nhiều nguồn (`DR-S16-09` — Closed)

Giữ nguyên kiến trúc 3 vùng + luồng 5 bước + URL state. **Sửa quy tắc hiển thị của 0.4**: `schema_hash`, `plugin_key`, `named_query_id`, `query_version` **không còn là nội dung chính**.

**Wireframe mật độ cao (Desktop `>= 1280px`):**

```
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ [←] HR_LABOR_CONTRACT   [Hệ thống] [v2 Nháp]   Thiết kế | Nguồn dữ liệu | Email | Tham số    │
├─────────────────────┬──────────────────────────────────────────────┬─────────────────────────┤
│ NGUỒN DỮ LIỆU (300) │ VÙNG THIẾT KẾ (flex)                        │ XEM TRƯỚC (42%)         │
│ [+] Thêm nguồn      │ ┌──────────────────────────────────────────┐ │ ┌─────────────────────┐ │
│ ┌─────────────────┐ │ │ docx / visual canvas                     │ │ │ PDF preview          │ │
│ │ Nhân viên (Một) │ │ │  {{employee.full_name}}                  │ │ │ zoom 75/100/125      │ │
│ │  ├ Hồ sơ        │ │ │  {{#each lines}} ... {{/each}}           │ │ │ diagnostics          │ │
│ │  └ Hợp đồng     │ │ └──────────────────────────────────────────┘ │ │ source badges        │ │
│ ├ Dòng hàng (Nhiều)│ ├──────────────────────────────────────────────┤ │                     │ │
│ │  ├ Mã hàng      │ │ Tab: Trường | Liên kết | Giới hạn | Lỗi     │ │                     │ │
│ │  └ Số tiền      │ │ (bảng field + nguồn/alias/kiểu/độ nhạy)      │ │                     │ │
│ └ Duyệt (Nhiều)    │ └──────────────────────────────────────────────┘ │                     │ │
│ [Kiểm tra tất cả]  │ [Lưu nháp] [Kiểm tra biến] [Trình duyệt Publish]│ [Tải PDF mẫu]           │ │
└─────────────────────┴──────────────────────────────────────────────┴─────────────────────────┘
```

| Vùng | Thành phần bắt buộc | Hành vi & quy tắc đọc hiểu |
| :--- | :--- | :--- |
| Cột trái `300px` | `app-filter-strip` tìm nguồn/field; cây nguồn; badge `Một/Nhiều`, `doctpl.source.type.*`, `doctpl.source.status.*`; nút Thêm nguồn; Kiểm tra tất cả | Click nguồn ⇒ `?sourceKey=...&sourceTab=fields`. Badge `PII/FINANCIAL` qua `doctpl.sensitivity.*`. `plugin_key`/`named_query_id` không hiển thị dòng phụ; chỉ tooltip ngắn hoặc `<details>` ở bước 2/5 |
| Vùng giữa (flex) | Canvas + tab `Trường/Liên kết/Giới hạn/Lỗi`; bảng field sticky header, ẩn/hiện & đổi thứ tự cột, lọc theo nguồn/kiểu | Cột: Đường dẫn, Alias, Kiểu (`enum.doctpl_field_type.*`), Độ nhạy (`doctpl.sensitivity.*`), Formatter. `source_key` hiển thị như tên nguồn; đường dẫn field là kỹ thuật tác giả, được phép trong ngữ cảnh designer |
| Cột phải `42%` | Live PDF Preview + zoom + badge nguồn đã dùng + diagnostics + Tải PDF mẫu | `previewRecordId` trên URL; không tạo snapshot; lỗi theo `source_key`; raw diagnostic code trong tooltip |
| Thanh dưới | Lưu nháp, Kiểm tra biến, Trình duyệt Publish; trạng thái dirty/validation | `Publish` disabled khi `FAIL`/`STALE`/`ALIAS_CONFLICT`/chưa Validate; tooltip i18n nêu đúng mã lỗi |

**Luồng 5 bước (Drawer,không modal):**

1. **Chọn nguồn**: tìm theo tên/loại; thẻ nguồn hiển thị `display_name`, `doctpl.source.type.*`, badge `Một/Nhiều`, trạng thái khả dụng; **không** hiển thị dòng `plugin_key · named_query_id` như nội dung chính (đưa vào tooltip `doctpl.tooltip.source.technical`). Gọi `GET /data-source-catalog`.
2. **Đặt định danh**: `source_key` (snake_case), `alias`, `cardinality`. Khối chính chỉ gồm: Tên hiển thị, Loại nguồn, Số lượng bản ghi, Trạng thái. Metadata `plugin_key`, `entity_type`, `named_query_id`, `query_version`, `schema_hash` nằm trong `<details>` **"Thông tin kỹ thuật"** (`doctpl.common.technicalInfo`) mặc định đóng; bên trong dùng nhãn `doctpl.sources.pluginLabel`/`entityLabel`/`queryLabel`/`queryVersion`/`schemaHash`; `schema_hash` rút gọn + copy. **Không hiển thị `tenant_id`**.
3. **Ánh xạ field**: chọn field, alias, formatter allowlist, `permission`/`sensitivity` kế thừa. `MANY` bắt buộc `default_sort` + `max_rows`. Bảng field có stable ID per row; select/input có `inputId` tường minh.
4. **Liên kết & giới hạn**: `join_type` (`enum.doctpl_join.*`), `join_path` tối đa 3 cấp, `timeout_ms`, `is_required` (Có/Không), `on_missing` (`enum.doctpl_missing.*`); preview 20 dòng + row count + provenance disclosure.
5. **Validate & hoàn tất**: `POST .../validate`; diagnostics hiển thị message i18n + field; trạng thái `VALIDATED` mới cho đóng/Publish; `DRAFT` hiển thị `doctpl.source.status.DRAFT` + nhãn "Chưa kiểm tra". `schema_hash` đổi ⇒ `STALE`. Giữ `?drawer=source-editor&sourceKey=...&step=1..5`.

**Đồng bộ URL:** `/studio/:templateId?versionId=...&studioTab=sources&sourceKey=...&sourceTab=fields|join|limits|errors&drawer=source-editor&step=1..5&previewRecordId=...&q=...&fieldSort=...&fieldDir=...&fieldPage=0&fieldSize=50`.

**Trạng thái nguồn & hiển thị lỗi:**

| Trạng thái | Hiển thị bắt buộc | Hành động |
| :--- | :--- | :--- |
| `LOADING` | Skeleton theo source; `Publish` disabled | Hủy request |
| `EMPTY` | `doctpl.sources.emptyPreview`; optional không phải lỗi | Thêm nguồn/chạy preview |
| `FAIL`/`FORBIDDEN` | `doctpl.error.<CODE>`, tên nguồn, field liên quan, hướng xử lý | Sửa binding/liên hệ admin; chặn Publish |
| `PARTIAL_FAILURE`/`TIMEOUT` | Nguồn lỗi + dữ liệu đã nạp + Retry; không phát hành preview thiếu | Retry từng source; đổi `on_missing` |
| `STALE` | Badge `doctpl.source.status.STALE` + nút Validate lại | Re-validate; chặn Publish |
| `ALIAS_CONFLICT`/`JOIN_INVALID`/`SORT_REQUIRED`/`ROW_LIMIT_EXCEEDED` | Lỗi tại field/join, link tới tab Lỗi | Sửa alias/join/sort/limit |

**Quy tắc UI bắt buộc:** không modal; tạo/sửa nguồn là Drawer; lỗi là panel/tab; lineage là Stacked Drawer. Formatter chỉ từ allowlist. Copy tag qua service `@shared`; toast i18n. Mobile read-only: chỉ xem danh sách nguồn/field/trạng thái/preview; không mở canvas/source-editor; action sheet `>= 40px`, `overflow = 0`. **Không hiển thị `tenant_id`, UUID nội bộ, `schema_hash` đầy đủ hay metadata plugin khác ngoài phạm vi quyền.**

**Kịch bản nghiệm thu UI (`DR-S16-09`):** giữ `UI-DS-01..06` của 0.4; bổ sung assertion đọc hiểu: không có `doctpl.*`/`enum.*` thô, không UUID thô, `schema_hash` chỉ trong disclosure, `en` không tiếng Việt.

### 4.2. Reusable Cross-Plugin Stacked Drawer (`<op-doctpl-output-drawer>`)

- Slot `core.document.print-actions`; route state dùng **key namespaced** (`doctplDrawer`, `doctplStep`, `doctplRecordId`, `doctplTemplateId`, `doctplFormat`, `doctplAuditTab`) để không đè `drawer` của host.
- **Cột trái `320–360px`**: chọn mẫu (nhãn tầng), chọn định dạng (`enum.doctpl_format.*`; `DOCX/XLSX` khóa kèm tooltip), badge trạng thái phiên bản qua `enum.doctpl_status.*`, badge nguồn `{n} nguồn` + `doctpl.source.status.*`; nếu nguồn bắt buộc `FAIL/STALE` khóa `In`/`Gửi Email` + link mở Designer (Desktop) hoặc thông báo liên hệ admin (Mobile). Stepper `Xem & In` / `Gửi Email`.
- **Chứng từ nguồn**: hiển thị `document_code` nếu host truyền; nếu chỉ có `recordId` thì hiển thị `doctpl.common.none` + tooltip `doctpl.tooltip.drawer.recordId` (mã rút gọn), **không** in UUID đầy đủ.
- **Cột phải**: PDF preview thật; empty/loading i18n; `iframe title` i18n.
- **Footer**: `<div drawer-footer class="bg-transparent flex items-center gap-2">`; nút Làm mới, Tải xuống, In ngay (`BẢN SAO LẦN N` dùng `doctpl.copy.nth` + cảnh báo), Gửi Email. Không `bg-*`/`border-t`/`p-*` trong footer.
- Stacked `Audit & Lineage`: `doctplDrawer=audit`, `doctplAuditTab=lineage|approval|diff|print-log`; footer cùng invariant.

### 4.3. Mobile Ionic (`390x844 px`) & QR Verify

- `overflow = 0` (`documentElement.scrollWidth == innerWidth`), touch target `>= 40x40px`, safe-area padding `env(safe-area-inset-bottom)`.
- Tab/nút hành động icon-only; nhãn qua `aria-label` i18n; thao tác phụ trong Action Sheet `>= 40px`.
- Danh sách mẫu hiệu lực theo chi nhánh (chỉ đọc), tìm kiếm/lọc đơn giản.
- Xem nhanh PDF + Chia sẻ/In OS + Gửi Email nhanh; Output Drawer dùng query namespaced.
- Quét QR: camera + nhập tay; kết quả `enum.doctpl_verify.*`; màu badge theo trạng thái; warning qua `doctpl.verify.warning.*`; không lộ token ra ngoài input.
- Duyệt SoD: lý do bắt buộc, nút `>= 44px`; lỗi `doctpl.error.DOCTPL_SOD_VIOLATION`.
- Bảng Settings không tràn ngang; dùng scroll trong container hoặc ẩn cột; cấm `min-w-[820px]`.

### 4.4. Tab Cài Đặt (`settingsTab`)

1. **Kênh email**: 3 bảng theo §3.1. Drawer cấu hình chọn `MailProviderType` qua `enum.doctpl_mail_provider.*`; scope qua `enum.doctpl_scope.*`; webhook URL có Copy; API key/secret dạng password, không trả lại sau lưu; SMTP hint nằm trong tooltip `doctpl.tooltip.settings.mail.smtp`.
2. **SoD**: chỉ user có `doctpl:sod:configure` được sửa; badge `enum.doctpl_sod_mode.*`; `active_approver_count` số; `can_relax_sod` hiển thị Có/Không; mode select dùng dictionary; lý do bắt buộc `>= 10` ký tự, tooltip; cảnh báo `doctpl.settings.sod.relaxedWarning` hiển thị trực tiếp (không giấu trong tooltip); `sod_relaxed_reason` hiển thị text người dùng nhập.
3. **Tài sản thương hiệu**: bảng + upload; `asset_type` qua `enum.doctpl_asset_type.*`; `mime_type` hiển thị nhãn thân thiện (`PNG/JPEG/SVG`) + raw trong tooltip; `sha256_hash` rút gọn; signed URL mở tệp.
4. **Form tham số**: bảng; `active` qua `doctpl.status.active/inactive`; `template_code`/`entity_type` đọc hiểu; cột `form_ref` chỉ hiển thị `pinned_form_version` dạng `v{n}` (hoặc `doctpl.common.none`); `form_id` không hiển thị đầy đủ (tooltip/copy).
5. `settingsTab` lên URL; filter/sort/page/size của từng bảng theo §2.3; không mất state khi F5/Back/Forward.

### 4.5. Danh sách vận hành & Verify

- **Outputs**: `format` qua `enum.doctpl_format.*`; `action_mode` qua `enum.doctpl_action.*`; `watermark_applied` qua `enum.doctpl_watermark.*`; `copy_number` qua `doctpl.copy.original/nth`; `sha256` rút gọn ở bảng, đầy đủ trong drawer; `provenance_manifest` trong `<details>` "Nguồn gốc dữ liệu" với bảng key/value đọc hiểu + JSON thô ở tầng con; `snapshotId` lên URL nhưng không hiển thị.
- **Emails**: status/trigger qua dictionary; `error_code` qua `doctpl.error.<CODE>` + raw trong tooltip; `bounce_type` qua `enum.doctpl_bounce.*` (chuẩn hóa `permanent → HARD`, `transient → SOFT`, khác → `UNKNOWN`; fallback `doctpl.common.unknown`); `error_detail`/`bounce_reason` là text người dùng đọc được từ provider, được hiển thị; `provider_message_id` trong tooltip/copy.
- **Batch**: `job_id` hiển thị `#<8 ký tự>` + label "Mã lô"; full UUID chỉ tooltip/copy; `status`/`job_type` qua dictionary; `duplex_padding` Có/Không; `error_items` render bảng lỗi (mã lỗi i18n, record code) thay `<pre>` JSON; nếu API chỉ có JSON thô, bọc trong `<details>` "Chi tiết lỗi" và map các khóa đã biết.
- **Verify**: `source_status` qua `doctpl.verify.sourceStatus.*` (ACTIVE/CANCELLED/UNKNOWN); warning qua `doctpl.verify.warning.*`; `document_code` hiển thị; token chỉ trong input; hint chuyển tooltip; kết quả màu theo `enum.doctpl_verify.*`.

### 4.6. Canvas & Preview

- Canvas: band labels `doctpl.canvas.*`; element text/binding là ngữ cảnh tác giả, được phép hiển thị `{{...}}`; user-authored table column labels giữ nguyên; default labels lấy từ `doctpl.studio.elementDefault.*`; signature defaults từ `doctpl.studio.signature.*`; `symbology` hiển thị `doctpl.canvas.qr`/`doctpl.canvas.barcode`, không raw `QR`.
- Preview: render giá trị đã trộn; không hiển thị binding thô nếu không resolve được (dùng `doctpl.common.none`); watermark lấy `enum.doctpl_watermark.*`; không hiển thị `element.id`.
- Watermark text: `watermarkText()` phải trả chuỗi i18n theo `watermark_applied` + copy number; không hardcode `BẢN NHÁP/CHỜ DUYỆT/TỪ CHỐI/LƯU TRỮ`.

---

## 5. Danh mục nhóm i18n Keys & Trạng thái UI

### 5.1. Quy tắc dictionary

- Nguồn chuẩn của plugin: `plugins/document-template/web/src/i18n/vi.json` và `en.json`. Bản mirror bắt buộc: `src/frontend/web/public/i18n/vi.json` và `en.json` cho các nhóm `doctpl.*`, `enum.doctpl*`, `PLUGIN_DOCTPL_*`.
- Hai bản phải **trùng key 100%**; thêm/xóa key phải làm đồng thời cả 4 file. Không để key chỉ có ở plugin hoặc chỉ có ở Core.
- `en.json` 100% tiếng Anh; không ký tự Việt; không key trùng; không key có khoảng trắng đầu/cuối.
- Khóa enum dạng `enum.doctpl_<group>.<VALUE>`; khóa nghiệp vụ dạng `doctpl.<screen>.<element>`; khóa lỗi `doctpl.error.<UPPER_SNAKE_CASE>`; khóa tooltip `doctpl.tooltip.<screen>.<element>`.
- Không dùng string literal làm key trong TS; dùng hằng/enum hoặc helper `enumKey(group, value)`. Helper enum phải có fallback `doctpl.common.unknown`, không trả raw.

### 5.2. Nhóm khóa bắt buộc

`doctpl.nav.*`, `doctpl.tab.*`, `doctpl.table.*`, `doctpl.context.*`, `doctpl.action.*`, `doctpl.studio.*`, `doctpl.studio.sources.*` (danh sách nguồn, tab Trường/Liên kết/Giới hạn/Lỗi), `doctpl.sources.*` (nhãn panel), `doctpl.drawer.*`, `doctpl.verify.*`, `doctpl.batch.*`, `doctpl.settings.mail.*`, `doctpl.settings.sod.*`, `doctpl.error.<CODE>`.

### 5.3. Khóa mới/bổ sung tối thiểu (thêm cả `vi` và `en`)

| Nhóm key | Thành viên bắt buộc | Ghi chú |
| :--- | :--- | :--- |
| `enum.doctpl_watermark.*` | `NONE`, `DRAFT`, `PENDING_APPROVAL`, `CANCELLED`, `COPY_N` | `COPY_N` chứa `{n}`; dùng cho badge và watermark text |
| `enum.doctpl_format.*` | `PDF`, `DOCX`, `XLSX`, `HTML` | Thay `label: format` raw |
| `enum.doctpl_paper.*` | `A4`, `A5`, `K80`, `K58`, `LABEL_MM` | `LABEL_MM` thay hardcode `TEM NHÃN (mm)` |
| `enum.doctpl_lang.*` | `VI`, `EN` | Thay `row.lang` raw; map từ `vi/en` bằng uppercase |
| `enum.doctpl_field_type.*` | `STRING`, `NUMBER`, `DECIMAL`, `BOOLEAN`, `DATE`, `DATETIME`, `ENUM`, `IMAGE`, `SIGNATURE`, `GRID`, `JSON` | Bảng field/source |
| `enum.doctpl_join.*` | `INNER`, `LEFT` | Thay `doctpl.join.*` |
| `enum.doctpl_missing.*` | `FAIL`, `EMPTY` | Thay `doctpl.missing.*` |
| `enum.doctpl_asset_type.*` | `LOGO`, `STAMP`, `SIGNATURE` | Settings brands |
| `enum.doctpl_bounce.*` | `HARD`, `SOFT`, `UNKNOWN` | Fallback `unknown` |
| `doctpl.source.type.*` | `ENTITY`, `FORM`, `WORKFLOW`, `PARAM`, `COMPUTED` | Loại nguồn |
| `doctpl.source.status.*` | `DRAFT`, `VALIDATED`, `STALE`, `DISABLED` | Vòng đời nguồn |
| `doctpl.sensitivity.*` | `PUBLIC`, `INTERNAL`, `PII`, `FINANCIAL`, `SECRET` | Badge độ nhạy |
| `doctpl.audit.event.*` | `APPROVAL_SUBMIT`, `APPROVAL_APPROVE`, `APPROVAL_REJECT`, `APPROVAL_REPRINT_OVERRIDE`, `OUTPUT_EXPORT`, `OUTPUT_PRINT`, `OUTPUT_EMAIL_ATTACHMENT`, `OUTPUT_BATCH`, `TEMPLATE_DIFF`, `PRINT_ORIGINAL`, `PRINT_COPY`, `PREVIEW_EXPORT`, `DOWNLOAD`, `EMAIL_SENT`, `EMAIL_FAILED`, `BATCH_GENERATED`, `QR_VERIFIED`, `OTHER` | `OTHER` là fallback, raw code trong tooltip |
| `doctpl.verify.warning.*` | `DOCTPL_QR_REVOKED`, `DOCTPL_QR_STALE_MODIFIED`, `DOCTPL_QR_SOURCE_CANCELLED` | Thay `warning \| translate` raw |
| `doctpl.verify.sourceStatus.*` | `ACTIVE`, `CANCELLED`, `UNKNOWN` | `source_status` verify; mở rộng khi gặp giá trị mới |
| `doctpl.severity.*` | `FAIL`, `WARN` | Diagnostics |
| `doctpl.common.*` | `yes`, `no`, `none`, `copy`, `more`, `unknown`, `technicalInfo`, `advanced`, `maskedId` | `none` = `—`; `yes/no` thay boolean |
| `doctpl.copy.*` | `original` ("Bản gốc"), `nth` ("Bản sao lần {n}") | `copy_number` |
| `doctpl.studio.elementDefault.*` | `text`, `fieldLabel`, `tableColumnName`, `tableColumnValue`, `paperLabel` | Thay hardcode `Nội dung văn bản`, `Trường dữ liệu`, `Tên`, `Giá trị`, `TEM NHÃN (mm)` |
| `doctpl.studio.signature.*` | `partyA`, `partyB`, `createdBy`, `approvedBy`, `signHint` | Thay `BÊN A`, `BÊN B`, `NGƯỜI LẬP`, `NGƯỜI DUYỆT`, `Ký, ghi rõ họ tên` |
| `doctpl.tooltip.*` | `app.about`, `templates.about`, `table.refresh`, `table.columns`, `table.rowActions`, `studio.panels`, `studio.elementId`, `studio.previewRecord`, `studio.officeLimits`, `source.technical`, `source.schemaHash`, `source.status`, `output.preview`, `output.provenance`, `output.sha256`, `output.watermark`, `output.copyNumber`, `batch.jobId`, `batch.duplex`, `verify`, `verify.sourceStatus`, `verify.warning`, `settings.mail`, `settings.mail.smtp`, `settings.mail.webhook`, `settings.sod`, `settings.sod.relax`, `settings.brands`, `settings.params`, `drawer.recordId`, `audit.metadata`, `mobile.actions` | Nội dung 1 câu, không emoji |
| `doctpl.error.*` bổ sung | `DOCTPL_DATA_SOURCE_ROW_LIMIT_EXCEEDED`, `DOCTPL_DATA_SOURCE_FORBIDDEN`, `DOCTPL_DATA_SOURCE_VERSION_CONFLICT`, `DOCTPL_SNAPSHOT_NOT_FOUND`, `DOCTPL_FORBIDDEN`, `DOCTPL_RENDER_FAILED`, `DOCTPL_STORAGE_FAILED`, `DOCTPL_MAIL_SEND_FAILED`, `DOCTPL_INVALID_ASSET_TYPE`, `generic` | `DOCTPL_QR_*` dùng nhóm warning |
| `COMMON_UP` / `COMMON_DOWN` | Thêm cả hai bản | Sửa lỗi tooltip cột hiện tại |

Giá trị gợi ý `vi` cho nhóm mới (EN do Developer viết đúng nghĩa, không copy tiếng Việt): `enum.doctpl_watermark.NONE` = "Không"; `DRAFT` = "Bản nháp"; `PENDING_APPROVAL` = "Chờ duyệt"; `CANCELLED` = "Đã hủy"; `COPY_N` = "Bản sao lần {n}"; `doctpl.common.none` = "—"; `doctpl.common.maskedId` = "Mã kỹ thuật rút gọn"; `doctpl.copy.original` = "Bản gốc"; `doctpl.copy.nth` = "Bản sao lần {n}".

### 5.4. Audit dictionary (bắt buộc trong QA)

- So khớp key `vi` ↔ `en` ↔ plugin ↔ Core: `node -e` đọc 4 file, báo key thiếu/thừa, key có khoảng trắng đầu/cuối, key trùng (parse thủ công để phát hiện duplicate bị JSON nuốt).
- Quét `en.json` tìm `[à-ỹÀ-ỸđĐ]`; kết quả phải rỗng.
- Trích key literal trong `*.html`/`*.ts` (`'doctpl.…'`, `'enum.…'`, `'PLUGIN_DOCTPL_…'`, `'COMMON_…'`) và đối chiếu dictionary; key thiếu là defect.
- Enum coverage: với mỗi mảng enum trong `models/doctpl.model.ts`, assert đủ key `vi` + `en`.

---

## 6. Checklist Kiểm Chứng Dual-Mode Browser QA (Bước 08)

### 6.1. Kiểm tra tự động (bắt buộc, chạy trước QA live)

| Mã | Kiểm tra | Cách kiểm / ngưỡng |
| :--- | :--- | :--- |
| `R-01` | Không key i18n thô trên DOM | Crawl text/title/aria-label/placeholder của từng màn hình; regex `^(doctpl\.\|enum\.\|PLUGIN_DOCTPL_\|COMMON_[A-Z]\|DOCTPL_[A-Z])` phải 0 kết quả; static scan key literal đối chiếu dictionary |
| `R-02` | Đủ enum coverage | Mọi giá trị enum đóng trong §1.1 R4 có key `vi` + `en`; DOM không chứa `NONE/DRAFT/PUBLISHED/PENDING_APPROVAL/true/false/ACTIVE/INACTIVE` thô ở label/badge/cell |
| `R-03` | `en.json` sạch | 0 ký tự `[à-ỹÀ-ỸđĐ]`; 0 key trùng; 0 key có `^\s\|\s$`; key set `vi` = `en` = plugin = Core |
| `R-04` | Không UUID thô trong DOM text | Regex UUID trong text node/title/aria-label = 0; ngoại lệ: input ẩn/value người dùng nhập, `recordId` trong query string; hash dài chỉ trong khối SHA/technical disclosure |
| `R-05` | Stable ID inventory | Mọi phần tử tương tác + row/cell/badge/drawer có `id`; không trùng; khớp `^doctpl-[a-z0-9-]+$`; `#id` chọn được trong Playwright/CDP; `app-sharp-button` dùng `#id button` |
| `R-06` | Mobile 390x844 | `scrollWidth === innerWidth === 390`; mọi touch target `>= 40x40`; không `min-w-[820px]`; action sheet mở/đóng được |
| `R-07` | Console | 0 `console.error`, 0 page error, 0 Angular error trong toàn bộ luồng |
| `R-08` | Zero-Emoji & template | 0 emoji trong `.html`/`.json`; 0 `.spec.ts`; component mới tách `.html` |
| `R-09` | Drawer footer | `<div drawer-footer>` chỉ `bg-transparent flex items-center gap-2`, không `bg-*`/`border-t`/`p-*` |

### 6.2. Kiểm tra thủ công dual-mode

| Hạng mục | Desktop `>= 1280px` | Mobile `390x844` |
| :--- | :--- | :--- |
| Sticky table + URL sync | Cuộn trong `tbody`, header/footer cố định; F5 giữ tab/filter/sort/page/size | Action sheet thay chuột phải; không tràn ngang |
| 7 bảng | 4 bảng chính + 3 bảng Settings có filter/sort/columns/page size/context menu | 3 bảng Settings không `min-w`; touch `>= 40px` |
| Context menu | Đủ mục theo quyền, đóng `Esc`, không tràn mép | Action Sheet `>= 40px` |
| Studio / Office | `office-session` qua Core Proxy, `adapter_status`, copy/paste tag, `Sync & Validate`, fallback `DIRECT_UPLOAD_ONLY`, preview tiếng Việt | Read-only shell; không canvas/editor |
| Data Source Designer | 2 `ONE` + 1 `MANY`, alias/join/limit, diagnostics, `STALE` chặn Publish, `schema_hash` chỉ trong disclosure | Chỉ đọc; không mở source-editor |
| Settings | Webhook URL/secret; SoD khóa khi `>= 2` approver; 3 bảng có filter/sort/page | Chỉ xem trạng thái, không tràn |
| Output / Audit drawer | Mở `doctplDrawer=doc-output`, chồng `doctplDrawer=audit`; footer invariant; 0 `console.error` | Xem PDF + email nhanh + QR scanner |
| Đọc hiểu `vi`/`en` | Không key thô, không enum thô, không UUID, `en` 100% tiếng Anh | Như Desktop |

### 6.3. Bằng chứng

- QA cập nhật **một** `TR-S16-001` lên 4.0, nhúng ảnh luồng end-to-end (Desktop + Mobile) và log kết quả `R-01..R-09`. Không tạo TR thứ hai, không tách ảnh ra ngoài.

---

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Thiết kế UI/UX Desktop Web, Reusable Drawer, Sticky Table/Context Menu và Mobile Ionic | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật `office-webapp` sang ủy thác lưu trữ (`?docId=` + Copy/Paste + Sync), bổ sung Settings Provider Webhook & Tenant `SoD` (`doctpl:sod:configure`), mở rộng trạng thái Email `DELIVERED/COMPLAINT` | Solution Architect |
| 0.3 | 2026-12-05 | Bổ sung Data Sources panel, source-level preview/errors và URL state đa nguồn | Solution Architect |
| 0.4 | 2026-12-05 | Đóng `DR-S16-04/09`: Data Source Designer 3 vùng + luồng 5 bước + diagnostics + 6 kịch bản nghiệm thu; adapter S12 qua Core Proxy, fallback `DIRECT_UPLOAD_ONLY`; cập nhật route/checklist QA | Solution Architect |
| 0.5 | 2026-12-06 | Thêm §1.1 Readable Content Invariant, §1.2 Density & Tooltip, stable ID chi tiết; mở rộng §2 route-state (`settingsTab`, filter/sort/page/size, chống lặp prefix); mở rộng §3 cho 3 bảng Settings; thêm §4.0 ma trận screen/ID; sửa §4.1a không hiển thị `schema_hash`/metadata kỹ thuật; bổ sung §5 key i18n và §6 kiểm tra tự động `R-01..R-09` | Solution Architect — yêu cầu Chủ dự án 2026-12-06 (`TASK-551`, `BUG-292`) |

---

## 8. Ghi chú triển khai, phụ thuộc & phần còn Pending

- **Không đổi API/DB/nghiệp vụ**: 3 bảng Settings lọc/sắp xếp/phân trang phía client trên list API hiện có; không yêu cầu endpoint mới.
- **Shared component**: `app-sharp-input`/`app-sharp-select` hiện có input tên `id` với default random; TASK-551 yêu cầu mọi usage truyền ID tường minh. Refactor sang `inputId`/`buttonId`/`panelId`/`hostId` đúng `ui_ux_standards` §8.4 là **follow-up ngoài write scope TASK-551**; PM cần cấp scope riêng nếu muốn đóng triệt để. `app-sharp-button` chưa có `buttonId`: QA dùng selector neo `#id button`.
- **Không chặn tiến độ**: trong scope plugin, Developer có thể đạt toàn bộ invariant bằng ID tường minh, dictionary, helper enum và route-state hiện có. Không có blocker kỹ thuật đã biết.
- **Phần Pending độc lập**: DES 0.5 mới ở trạng thái Design Ready theo yêu cầu Owner; chưa có biên bản phê duyệt DES 0.5 riêng. QA retest TR 4.0 và PM DoD vẫn phụ thuộc kết quả triển khai `TASK-551`/`BUG-292`.
- **Không ghi đè ngoài scope**: 0.5 chỉ sửa file thiết kế UI này (và addendum trace nếu có); không sửa code, item, TR, REV, reading guide, task board.
