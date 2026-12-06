# BUG-292: UI phơi khóa i18n thô, enum thô và UUID thô

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-292` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / i18n / Readable content |
| **Mức độ** | `High` — vi phạm bất biến "không bao giờ hiển thị ID/key thô"; ảnh hưởng mọi màn hình, không có workaround đọc hiểu |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.1: 0 key/enum thô, `en` sạch, 0 UUID trong text các màn/2 drawer; tàn dư tooltip Job ID full UUID tách `BUG-299` (Low), cột chứng từ batch tách `BUG-298` (Medium) |
| **Owner** | Developer Agent |
| **Phát hiện** | PM audit UI theo yêu cầu Chủ dự án 2026-12-06; đối chiếu TR-S16-001 3.0 |
| **Bằng chứng** | Mã nguồn và dictionary tại các đường dẫn nêu dưới |

## 1. Hiện tượng (tái hiện được)

### 1.1. Khóa i18n thô do thiếu bản dịch

| Khóa | Vị trí | Hệ quả |
| :--- | :--- | :--- |
| `COMMON_UP` | `pages/template-registry.component.html` nút di chuyển cột lên | Tooltip hiển thị nguyên chuỗi `COMMON_UP` |
| `COMMON_DOWN` | cùng file, nút di chuyển cột xuống | Tooltip hiển thị nguyên chuỗi `COMMON_DOWN` |

`TranslatePipe` trả lại chính `code` khi thiếu khóa (`I18nService.t`), nên mọi khóa thiếu đều lộ ra UI.

### 1.2. Enum thô không qua dictionary

- `pages/output-history.component.html`: `row.output_format`, `row.watermark_applied` (badge), detail `row.action_mode`, `row.watermark_applied`.
- `pages/settings.component.html`: `row.provider_type`, `row.status`, `row.asset_type`, `current.sod_mode`, `current.can_relax_sod ? 'true' : 'false'`, `row.active ? 'ACTIVE' : 'INACTIVE'`.
- `pages/batch-jobs.component.html`: `job.status`, `row.duplex_padding ? 'true' : 'false'`.
- `pages/verify.component.html`: `data.source_status`.
- `pages/studio.component.html`: `source.cardinality`, `source.status`, `group.status`, `field.field_type`, `field.sensitivity`, `selectedSource()?.join_type`, `on_missing`, `required ? 'true' : 'false'`, `item.scope_level`, `item.active ? 'ACTIVE' : 'INACTIVE'`.
- `pages/template-registry.component.html`: `item.event_type` (audit badge), `row.lang`, `row.paper_preset`, `row.module_code`, `row.entity_type`.
- `drawers/output-drawer.component.html`: version status badge raw; `entityType`; `recordId` UUID thô.

### 1.3. Dictionary `en.json` sai ngôn ngữ / trùng khóa

14 giá trị tiếng Việt nằm trong `en.json` (và bản sao core):

- `doctpl.preview.zoom`
- `doctpl.canvas.header`, `body`, `footer`, `pageBreak`, `image`, `barcode`
- `doctpl.settings.host`, `port`, `username`, `password`
- `enum.doctpl_sod_mode.ENFORCED`, `enum.doctpl_sod_mode.RELAXED_SINGLE_APPROVER`
- Khóa trùng có dấu cách cuối: `"enum.doctpl_cardinality.ONE "`

Hệ quả: người dùng chọn English vẫn thấy tiếng Việt ở các nhãn trên.

### 1.4. Text hardcode tiếng Việt trong mã

- `pages/studio.component.ts`: watermark `BẢN NHÁP`, `CHỜ DUYỆT`, `TỪ CHỐI`, `LƯU TRỮ`; default element `Nội dung văn bản`, `Trường dữ liệu`, cột `Tên`/`Giá trị`, chữ ký `BÊN A`, `Ký, ghi rõ họ tên`; paper label `TEM NHÃN (mm)`.
- `pages/template-registry.component.ts`: paper label `TEM NHÃN (mm)`.
- `drawers/output-drawer.component.ts`: subject mặc định `Document`, body mặc định `<p>Vui lòng xem tệp đính kèm.</p>`, và toast lỗi dùng mã trần `DOCTPL_EMAIL_RECIPIENT_INVALID` (không có tiền tố `doctpl.error.` nên không dịch được).

### 1.5. Mã lỗi API hiển thị trần (không prefix i18n)

- Hầu hết component gán `error.set(error?.code ?? 'doctpl.error.load')` rồi template dùng `{{ error() | translate }}`. API trả mã `UPPER_SNAKE_CASE` (ví dụ `DOCTPL_TEMPLATE_NOT_FOUND`) trong khi dictionary chỉ có `doctpl.error.DOCTPL_TEMPLATE_NOT_FOUND`; `TranslatePipe` trả nguyên mã khi thiếu khóa.
- `DoctplUiService.error(code)` và `toastMessage()` cũng nhận mã trần, nên toast lỗi hiển thị `DOCTPL_*`.
- `studio.component.html`/`source-editor.component.html` render `item.code`/`error` của diagnostics trần.
- `verify.component.html` render `warning | translate` với warning code trần.
- `output-drawer.component.ts` dùng `DOCTPL_EMAIL_RECIPIENT_INVALID` không prefix.

**Kỳ vọng:** chuẩn hóa mã lỗi qua helper (`doctpl.error.<UPPER_SNAKE>`), fallback thông điệp i18n chung; mã kỹ thuật chỉ trong tooltip/chi tiết, không hiển thị trần.

### 1.6. UUID/ID kỹ thuật hiển thị trực tiếp

- `drawers/output-drawer.component.html`: `recordId` UUID đầy đủ.
- `pages/studio.component.html`: `element.id` (ID sinh bằng `Date.now()`), `item.form_id` UUID, `source.named_query_id`, `schema_hash`.
- `pages/batch-jobs.component.html`: `jobIdShort` (chấp nhận mã rút gọn nếu có nhãn đọc hiểu; không hiển thị UUID đầy đủ).
- `studio/source-editor.component.html`: `schema_hash`, `plugin_key`, `named_query_id`, `query_version` trình bày như nội dung chính.

## 2. Kỳ vọng

1. Mọi khóa i18n sử dụng đều tồn tại trong cả `vi` và `en`; không fallback hiển thị key.
1a. Mã lỗi API được chuẩn hóa sang `doctpl.error.<CODE>` hoặc thông điệp chung `doctpl.error.unexpected`; mã trần chỉ nằm trong tooltip/chi tiết.
2. Mọi giá trị enum hiển thị qua dictionary `enum.doctpl_*`; bổ sung `enum.doctpl_watermark.*` (đang thiếu hoàn toàn).
3. `en.json` 100% tiếng Anh; không còn khóa trùng/dấu cách.
4. Không hardcode chuỗi tiếng Việt trong `.ts`/`.html`; mọi chuỗi qua i18n.
5. Không hiển thị UUID thô nơi người dùng đọc; dùng mã nghiệp vụ hoặc nhãn đọc hiểu. Thông tin kỹ thuật chỉ nằm trong tooltip/advanced disclosure có nhãn i18n.
6. Có kiểm tra tự động chặn tái phát (script audit khóa sử dụng + enum coverage + chuỗi tiếng Việt trong `en.json`).

## 3. Hướng sửa

- Bổ sung khóa còn thiếu, sửa `en.json`, xóa khóa trùng; đồng bộ cả `plugins/document-template/web/src/i18n` và `src/frontend/web/public/i18n`.
- Tạo helper/hàm map enum → khóa i18n dùng chung trong plugin; thay mọi chỗ render raw.
- Thay text hardcode bằng key; thêm khóa watermark/element default/signature/table column.
- Mask/omit UUID; thêm tooltip i18n cho metadata kỹ thuật.
- Thêm audit script (nếu chưa có) hoặc mở rộng `npm run i18n:check` cho phạm vi plugin.

## 4. Kiểm chứng

- Mở từng màn hình ở `vi` và `en`, không còn chuỗi dạng `doctpl.*`/`enum.*`/`COMMON_*`, không còn `NONE/DRAFT/PUBLISHED/true/false` thô ở vị trí nhãn.
- Chọn English: toàn bộ nhãn là tiếng Anh.
- Không còn UUID đầy đủ trên UI.
- QA cập nhật TR-S16-001 4.0 và đóng bug sau retest.

## 5. Bàn giao triển khai (Developer 2026-12-06)

- Bổ sung đủ key thiếu, sửa 14 giá trị tiếng Việt trong `en`, xóa khóa trùng `enum.doctpl_cardinality.ONE `; đồng bộ `plugins/document-template/web/src/i18n` và `src/frontend/web/public/i18n` (13 locale).
- Thêm `DoctplLabelPipe` (map enum → `enum.doctpl_*`/`doctpl.source.*`/`doctpl.sensitivity`/`doctpl.audit.event`…, fallback `doctpl.common.unknown`) và `DoctplErrorPipe` (`doctpl.error.<CODE>`, fallback `doctpl.error.unexpected`).
- Bỏ UUID thô khỏi nội dung chính: `recordId`, `templateId`, `jobId`, `form_id`, `schema_hash`, `named_query_id`, `plugin_key`, `element.id` chuyển sang mask 8 ký tự + tooltip/copy hoặc `<details>` "Thông tin kỹ thuật"; `provenance_manifest`/`error_items` hiển thị bảng key-value, JSON thô chỉ trong disclosure.
- Watermark/element default/signature/email default/change note/sample org chuyển qua i18n; watermark dùng `enum.doctpl_watermark.*`.
- Script chặn tái phát: `npm run document-template:ui:audit` (`scripts/qa/audit-doctpl-ui.mjs`) — key coverage, enum coverage, `en` sạch tiếng Việt, không hardcode tiếng Việt, không emoji, root ID.

Kiểm chứng: `document-template:ui:build` PASS; `document-template:ui:audit` PASS; `i18n:check`/`i18n:check:strict` PASS; `web:build` PASS.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM audit theo yêu cầu Chủ dự án; giao Developer qua TASK-551 | PM |
| 0.2 | 2026-12-06 | Developer triển khai i18n/display/technical disclosure + audit script; trạng thái `In Review` | Developer |
| 0.3 | 2026-12-06 | QA retest 4.0: key thô/enum thô/UUID trên các màn chính đã hết; còn UUID thô trong drawer Kiểm toán (`actor`) và drawer Lỗi lô (`record_id`) → giữ `In Review`, tạo `BUG-293` | QA/QC |
| 0.4 | 2026-12-06 | Developer xử lý tàn dư qua `BUG-293` (mask UUID) + thêm `doctpl.verify.sourceStatus.PUBLISHED`, `doctpl.error.DOCTPL_QR_TOKEN_INVALID`, `DOCTPL_TEMPLATE_NOT_PUBLISHED`; giữ `In Review` chờ QA retest | Developer |
| 0.5 | 2026-12-06 | QA retest 4.1: 5 màn + Settings 4 tab + Studio/Verify 0 key/enum thô; `en` 0 tiếng Việt; verify PUBLISHED/INVALID dịch đúng; 0 UUID text ở 2 drawer. Đóng bug; tàn dư tách `BUG-298`/`BUG-299` | QA/QC |
