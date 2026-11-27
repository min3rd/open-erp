# TASK-531: Chuẩn hóa tuân thủ Open-ERP (`HttpClient`, đồng bộ 131 khóa i18n standalone, loại bỏ text/enum cứng & lỗi nhỏ model)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-531` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task / Refactor (Platform Architecture, API/Http & i18n Compliance) |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mục tiêu

Khắc phục triệt để các vi phạm quy chuẩn nền tảng `AGENTS.md` (cấm native `fetch()`, cấm thiếu i18n, cấm hiện thẳng chuỗi tĩnh hoặc giá trị enum thô) và các sai lệch model nhỏ đã ghi nhận trong đợt audit.

## 2. Phạm vi chi tiết

- **Thay thế 4 lời gọi native `fetch()` bằng Angular `HttpClient` (`AGENTS.md` Rule #23)**:
  - `plugins/office-webapp/web/src/app/office-webapp.component.ts`: lines `262`, `2561`, `2567`, `2948` (nạp `qa-row-floors`, `/word-calibration/...`, `/samples/...`, và đọc blob/ảnh từ URL).
- **Đồng bộ 131 khóa i18n còn thiếu sang bộ tệp standalone plugin (`plugins/office-webapp/web/src/i18n/{vi,en}.json`)**:
  - Các khóa như `office.menu.rename`, `office.menu.save`, `office.word.settings`, `office.settings.*`, `office.word.picture.*`, `office.word.table.*`, `office.ribbon.picture`, `office.search.noResults`, `office.status.language`, v.v. hiện chỉ nằm ở `src/frontend/web/public/i18n/`, thiếu ở thư mục gốc của plugin.
  - Đồng bộ lại đủ toàn bộ 13 ngôn ngữ và cập nhật script `qa-i18n-keys.mjs` kiểm tra cả thư mục standalone lẫn `src/frontend/web`.
- **Loại bỏ 100% chuỗi tĩnh không qua i18n và raw enum trong `office-webapp.component.html` (`AGENTS.md` #14, #29)**:
  - `line 2475`: `{{ app() }}` → map sang i18n key (`office.app.word` / `.excel` / `.ppt` / `.pdf`).
  - `line 2727`, `2776`: `i{{ note.numbering }}`, `n.d.` → dùng khóa i18n.
  - `lines 3451-3453, 3458`: `Alt:`, `H:`, `Table:`, `Alt`, `Tbl`, `H` → dùng khóa i18n.
  - `lines 3844, 3873`: `URL` → khóa i18n `office.word.url`.
  - `lines 4114-4115`: `<option value="Hình">` / `<option value="Bảng">` (cứng tiếng Việt ngay cả ở locale `en`) → dùng enum chuẩn `figure`/`table` + hiển thị nhãn theo i18n và nội dung tài liệu theo ngôn ngữ người dùng.
  - `lines 3412, 3581-3606, 4162-4165, 4890, 4913, 4917, 4592, 4598`: các nhãn đơn vị/kích thước/mẫu cấp (`cm`, `px`, `pt`, `A4`, `Letter`, `1. / 1.1.`) đưa vào tham số i18n hoặc format chuẩn hóa.
  - `lines 4432, 4465`: Raw backend enum `{{ item.doc_type }}`, `{{ permission.permission }}`, `{{ permission.subject_type }}` → map qua từ điển i18n (`office.erp.docType.*`, `office.erp.permission.*`, `office.erp.subjectType.*`).
- **Sửa các lỗi logic nhỏ đã kiểm chứng ở tầng model**:
  - `recomputeWordCount` (`office-webapp.component.ts:12058-12072`): không chèn khoảng trắng giả giữa các run thuộc cùng 1 từ (ví dụ **H**ello không còn bị đếm thành 2 từ) và đếm cả từ trong `nestedTables`.
  - `insertEmoji` (`5761-5779`): chèn đúng tại `caretOffset` hiện tại và giữ nguyên run formatting bằng `replaceParagraphRange` thay vì `setAcceptedText`.
  - `applyParagraphFormat` (`word-format.ts:159-170`): khi áp `Normal` xóa sạch cả `indentRight`, `firstLineIndent`, `hangingIndent`, `spaceBeforePx`, `spaceAfterPx`, `listNumId`, `listLevel`; khởi tạo `document.packageEntries ??= new Map()` thay vì tạo `new Map()` vứt đi.
  - `applyTableCellBorder` (`word-tables.ts:1057`): hỗ trợ truyền màu viền tùy chọn thay vì hardcode `w:color="auto"`.

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: `grep fetch(` trong `plugins/office-webapp/web/src/` trả về **0** kết quả; mọi tải file/asset đi qua Angular `HttpClient`.
- **AC-2**: `qa-i18n-keys.mjs` kiểm tra cả `plugins/office-webapp/web/src/i18n` và `src/frontend/web/public/i18n` đạt **0** khóa thiếu ở mọi ngôn ngữ (`i18n:check:strict` PASS); không còn raw enum `doc_type`/`permission`/`app()`/`Hình`/`Bảng` trên HTML.
- **AC-3**: Có smoke tests cho `recomputeWordCount` (multi-run 1 từ + nested table), `Normal` style reset đầy đủ, và màu viền ô tùy chọn.


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Thay toàn bộ `fetch()` trong `plugins/office-webapp/web/src/` bằng Angular `HttpClient`; đồng bộ i18n cả bản standalone (`plugins/office-webapp/web/src/i18n`) và bản host Web/Mobile (`0` missing ở mọi locale), xóa raw enum text trên HTML; sửa `recomputeWordCount`, `Normal` style reset đầy đủ và màu viền ô tùy chỉnh.
- **Kiểm chứng**: Kiểm tra `fetch(` = `0`, `window.prompt/alert/confirm` = `0`; `qa-i18n-keys.mjs` đạt **1222** khóa (`0` missing ở 13 ngôn ngữ + standalone `vi`/`en`); `npm run i18n:check:strict` **100.0% missing=0** cho `web` & `mobile` (**3266** khóa); smoke `TASK-531` PASS (**568/568**); `office:ui:build` & `mobile:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
