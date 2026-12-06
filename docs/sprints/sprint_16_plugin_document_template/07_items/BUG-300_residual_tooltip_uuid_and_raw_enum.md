# BUG-300: Tooltip còn lộ UUID đầy đủ và enum thô ngoài phạm vi batch/studio

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-300` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Readable content (R6 UUID, R3 enum thô) |
| **Mức độ** | `Low` — chỉ lộ khi hover tooltip, không phải nội dung chính; nhưng vi phạm trực tiếp yêu cầu "không hiển thị ID/key thô" của Chủ dự án |
| **Trạng thái** | `Done (QA)` — QA retest 4.2: template ID mask, audit badge dịch, 0 UUID title/aria 5 màn + 2 drawer; provider/form ref không có dữ liệu nên kiểm static |
| **Owner** | Developer Agent |
| **Phát hiện** | Developer handoff vòng 3 (2026-12-06), đối chiếu TR-S16-001 4.1 và `DES-UI-S16-001` 0.5 R3/R6 |
| **Bằng chứng** | Các dòng `[title]` dưới đây trong template plugin |
| **Liên quan** | `BUG-299` (đã xử lý batch + studio), `TASK-551`, `DES-UI-S16-001` 0.5 §1.1 R3/R6 |

## 1. Hiện tượng

Rà toàn bộ `[title]` không qua i18n trong `plugins/document-template/web/src/app/**/*.html` sau vòng sửa 3, còn các điểm sau hiển thị giá trị kỹ thuật thô khi hover:

| File / dòng | Binding hiện tại | Giá trị thực tế | Vi phạm |
| :--- | :--- | :--- | :--- |
| `pages/template-registry.component.html:241` | `[title]="row.template_id"` | UUID template, trong khi text đã mask | R6 |
| `pages/template-registry.component.html:419` | `[title]="item.event_type"` | enum thô (ví dụ `PUBLISHED`), trong khi badge đã dịch | R3 |
| `pages/mail-log.component.html:57` | `[title]="row.provider_message_id"` | mã provider đầy đủ, trong khi text đã mask | R6 |
| `pages/mail-log.component.html:113` | `[title]="row.provider_message_id"` | mã provider đầy đủ, trong khi text đã mask | R6 |
| `drawers/output-drawer.component.html:31` | `[title]="recordId"` | UUID record đầy đủ, trong khi text đã mask | R6 |

Các trường hợp sau **không thuộc phạm vi bug này** vì là mã nghiệp vụ/mã lỗi được phép ở tooltip theo R8: `source.named_query_id` (business key), `item.code`/`row.error_code` (mã lỗi trong tooltip chi tiết), `webhook_url` (dữ liệu cấu hình), `sha256_hash` (đã ghi nhận Low tại TR 4.1 §8).

## 2. Kỳ vọng

- `title` UUID: chỉ `maskId(value)` (8 ký tự), full UUID chỉ qua nút "Sao chép ID kỹ thuật" đã có.
- `title` enum: dùng nhãn đã dịch qua `auditEventLabel(...)` hoặc bỏ `title` nếu nhãn đã hiển thị.
- Zero-Emoji, không thêm key i18n mới nếu nhãn đã tồn tại; không đổi stable ID/route/API.

## 3. Phạm vi sửa

- `plugins/document-template/web/src/app/pages/template-registry.component.html`
- `plugins/document-template/web/src/app/pages/mail-log.component.html`
- `plugins/document-template/web/src/app/drawers/output-drawer.component.html` (+ `.ts` nếu cần expose helper mask)
- Chỉnh trạng thái/lịch sử file này và handoff `TASK-551`.

## 4. Kiểm chứng

- Regex UUID trong `title`/`aria-label` tại 5 màn chính + 2 drawer = 0 (trừ nút copy không đặt UUID vào title).
- Tooltip Kho mẫu (mã template), Nhật ký email (mã provider), Output drawer (record) chỉ còn 8 ký tự mask.
- Badge audit event không còn enum thô trong `title`.
- `document-template:ui:build`, `document-template:ui:audit`, `i18n:check(:strict)`, `document-template:validate`, `document-template:server:test`, `check-docs` PASS.
- QA retest cùng TR-S16-001 (4.2) và đóng bug khi Pass.

## 5. Bàn giao sửa (Developer, 2026-12-06, vòng 4)

| File / dòng | Trước | Sau | Giá trị tooltip thực tế |
| :--- | :--- | :--- | :--- |
| `pages/template-registry.component.html:241` | `[title]="row.template_id"` | `[title]="maskedTemplateId(row)"` | 8 ký tự + `…` (helper `maskId` hiện có) |
| `pages/template-registry.component.html:419` | `[title]="item.event_type"` | `[title]="auditEventLabel(item.event_type)"` | Nhãn i18n `doctpl.audit.event.*`, fallback `OTHER` |
| `pages/mail-log.component.html:57` | `[title]="row.provider_message_id"` | `[title]="providerMessage(row)"` | Mask 10 ký tự + `…` (helper hiện có) |
| `pages/mail-log.component.html:113` | `[title]="row.provider_message_id"` | `[title]="providerMessage(row)"` | Mask 10 ký tự + `…` |
| `drawers/output-drawer.component.html:31` | `[title]="recordId"` | `[title]="recordLabel()"` | Mask 8 ký tự + `…` (`recordLabel` computed hiện có) |

- Không cần sửa `.ts`: `maskedTemplateId()`, `auditEventLabel()`, `providerMessage()`, `recordLabel()` đều đã tồn tại.
- Giữ nguyên theo chỉ đạo: `error()` (mã lỗi trang), `row.error_code`, `item.sha256_hash`, `source.named_query_id`, `webhook_url` — là mã nghiệp vụ/mã lỗi được phép tại tooltip (R8 / §1).
- Rà `[title]`/`aria-label` 3 file sau sửa: 0 UUID 36 ký tự, 0 enum thô; toàn bộ nhãn còn lại qua `translate` hoặc helper mask.
- Zero-Emoji, không thêm key i18n, stable ID/route/API không đổi.

### Kiểm chứng static (2026-12-06)

| Lệnh | Kết quả |
| :--- | :--- |
| `npm run document-template:ui:build` | PASS (main.js 745.02 kB raw / 160.35 kB transfer) |
| `npm run document-template:ui:audit` | PASS (0 lỗi; 601 key plugin, 4748 key Core) |
| `npm run i18n:check` / `i18n:check:strict` | PASS 100% (web 12 locale, mobile 12 locale) |
| `npm run document-template:validate` | PASS (16 entities, 13 permissions, 1 contribution) |
| `npm run document-template:server:test` | PASS 8/8 |
| `check-docs` Sprint 16 | 0 lỗi (49 file, 386 link, 534 item, 31 document ID) |

Chưa kiểm: browser live hover thực tế. QA cần đo tooltip trên Web ≥ 1280 px và Mobile 390×844, xác nhận không còn UUID/enum thô và 0 `console.error`. QA sở hữu TR-S16-001 4.2 và quyết định Done.

## 7. Retest 4.2 (QA, 2026-12-06)

Baseline TR-S16-001 4.2 (`611174c1` + working tree; image `7c351e40`; container `743ba084`):

| Vị trí | Kỳ vọng | Thực tế 4.2 |
| :--- | :--- | :--- |
| Kho mẫu — Thông tin kỹ thuật | Mask 8 ký tự | `2903d0f7…` trong text + `title`; nút copy ID |
| Kho mẫu — badge audit | Nhãn i18n, không enum | `IN TÀI LIỆU` / `XUẤT HÀNG LOẠT`, `title` = "In tài liệu" / "Xuất hàng loạt" |
| Nhật ký email — cột + drawer provider message ID | Mask | 8/8 bản ghi có `provider_message_id` rỗng → không có tooltip để hover; source đã dùng `providerMessage(row)` (mask 10 ký tự) |
| Output drawer — record ID | Mask/nhãn đọc hiểu | Live: "employee" (không UUID); component `drawers/output-drawer.component.*` không được mount, source dùng `recordLabel()` |
| Regex UUID trong title/aria 5 màn chính | 0 | **0** (templates, outputs, emails, batch-jobs, settings) |
| Regex UUID trong title/aria drawer Audit + Lỗi lô + Email + Output | 0 | **0** |

Bằng chứng: `08_testing/evidence/bug-300-template-id-v42.png`, `bug-300-audit-event-v42.png`, `flow-09-email-drawer-v42.png`, `flow-08-output-drawer-v42.png`. **Kết luận:** `Done (QA)`; provider/form ref thiếu dữ liệu thực tế nên chỉ đánh giá static, ghi limitation tại TR 4.2 §8.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM cấp ID sau handoff Developer vòng 3; ghi 5 điểm tooltip UUID/enum thô | PM |
| 0.2 | 2026-12-06 | Developer vòng 4 mask 5 tooltip (template ID, audit event, provider ID ×2, record ID), thêm §5 bàn giao + kiểm chứng; trạng thái `Fixed (dev)`, chờ QA retest 4.2 | Developer |
| 0.3 | 2026-12-06 | QA retest 4.2: template ID `title="2903d0f7…"`; audit badge `title` = "In tài liệu"/"Xuất hàng loạt"; 0 UUID title/aria 5 màn + drawer Audit/Lỗi lô/Email/Output; provider/form ref kiểm static; `Done (QA)` | QA/QC |
| 0.4 | 2026-12-06 | QA retest 4.3 regression: 0 UUID text/title/aria tại 5 màn chính + drawer Email/Output/Lỗi lô; template ID/audit badge giữ mask/nhãn dịch; `Done (QA)` giữ nguyên | QA/QC |
