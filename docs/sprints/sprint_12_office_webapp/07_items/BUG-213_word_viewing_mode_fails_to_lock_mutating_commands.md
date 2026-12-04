# BUG-213: Chế độ Đang xem (`Viewing`) và tài liệu khóa không vô hiệu hóa đầy đủ các lệnh chỉnh sửa

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-213` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [word-365-gap-audit-report.json](../08_testing/evidence/word-365-gap-audit-report.json), [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Khi người dùng chuyển sang chế độ **Đang xem (`Viewing`)** (hoặc mở tài liệu bị bảo vệ `Restrict Editing` / khóa chỉnh sửa, tức `wordLocked() === true`), tập lệnh chặn `WORD_MUTATING_COMMANDS` bỏ sót hàng loạt lệnh chèn, định dạng bảng, ảnh, hình và liên kết. Kết quả kiểm thử live cho thấy trên tab `Chèn`, các nút `Đầu trang & chân trang` (`header`), `Số trang` (`pageNumber`), `Biểu tượng cảm xúc` (`emoji`), `Dấu trang` (`bookmark`) đều **vẫn bật (`disabled: false`)** và có thể bấm để chỉnh sửa nội dung dù tài liệu đang ở chế độ Chỉ xem.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:11198-11253` (`WORD_MUTATING_COMMANDS`):
  - Danh sách không chứa các ID lệnh sau:
    - Chèn / Tham chiếu: `header`, `footer`, `pageNumber`, `emoji`, `bookmark`, `crossReference`, `insertCitation`, `bibliography`, `pasteSpecial`.
    - Bảng & Đối tượng: toàn bộ các preset `tableStyle*` (`tableStyleWordGrid`, `tableStyleGridLight`, `tableStylePlain1..5`, v.v.), kiểu ảnh (`simpleFrame`, `beveledMatte`, `metalFrame`, `dropShadow`, `reflectedRounded`, và các preset khác), `formatPicture`, `shapeFill`, `shapeOutline`, `altText`, `objectSize`.

## 3. Các bước tái hiện

1. Mở `sample.docx` trên desktop.
2. Bấm menu chế độ ở góc phải tab strip (`Đang chỉnh sửa ▾`) → chọn `Đang xem` (`Viewing`).
3. Mở tab `Chèn` và kiểm tra `[data-id="header"]`, `[data-id="pageNumber"]`, `[data-id="emoji"]`, `[data-id="bookmark"]`.
4. Thực tế (`viewModeAudit.enabledInViewing`): cả 4 nút đều có `disabled: false`; bấm vào vẫn mở panel/chèn dữ liệu vào tài liệu.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Các nút chỉnh sửa trong chế độ `Viewing` / Protected | Hàng loạt nút Chèn, Tham chiếu, Table Styles, Picture/Shape Styles vẫn clickable (`disabled: false`) và thay đổi được model | Trong chế độ Chỉ xem / Bảo vệ, 100% lệnh làm thay đổi nội dung hoặc định dạng tài liệu phải bị `disabled` và bị chặn ở tầng `runWordCommand` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Bổ sung đầy đủ toàn bộ lệnh mutating (`header`, `footer`, `pageNumber`, `emoji`, `bookmark`, `crossReference`, `insertCitation`, `bibliography`, `pasteSpecial`, tất cả `tableStyle*`, tất cả picture/shape style & arrange/size/crop/altText) vào `WORD_MUTATING_COMMANDS` và/hoặc chặn theo prefix/allowlist view-only (`find`, `zoom`, `navigation`, `wordCount`, `darkMode`, `print`, `export`, v.v.).
- **AC-2**: Bổ sung test trong `smoke.mts` / `qa-word-authoring-e2e.mjs` xác nhận trong chế độ `Viewing` không còn nút chỉnh sửa nào bật (`disabled === false`).

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý | Bằng chứng E2E |
| :--- | :--- | :--- |
| AC-1 | Thay blocklist thủ công bằng `isWordMutatingCommand(id)` = `WORD_MUTATING_COMMANDS` ∪ **prefix** (`table*`, `insert*`, `shape*`, `picture*`, `draw*`, `ink*`, `metric*`, `paste*`, `align*`, `style*`, `font*`, picture/shape presets) ∪ **regex id** (`header`, `footer`, `pageNumber`, `emoji`, `bookmark`, `crossReference`, `insertCitation`, `bibliography`, `formatPicture`, `objectSize`, `altText`, `shapeFill/Outline`, `position`, `wrapText`, `spacingMenu`, mail-merge, revision…). Dùng cùng hàm cho cả `wordCommandDisabled` và `runWordCommand`; thêm guard `wordLocked()` vào `applyWordRunFormat`/`applyWordParagraphFormat`/`applyWordTableStyle` để popover điều khiển không lách được | Viewing mode: `header/pageNumber/emoji/bookmark = disabled`, `bold=disabled`, `tableStyleWordGrid=disabled`, `insertCitation=disabled`, `insertFootnote=disabled`; bấm `header` **không mở** panel soạn header/footer |
| AC-2 | Các lệnh xem vẫn bật: `navigation`, `darkMode`, `wordCount`; trở lại Editing hoạt động | `navEnabled=true`, `darkEnabled=true`, `wordCountEnabled=true`, `modeAfter='editing'` |

Gate: smoke **535/535**, i18n **1057 keys / 0 missing**, build PASS, parity **exit 0** (`viewingModeCheck` + toàn bộ check cũ). Trạng thái `Resolved`, chờ QA xác nhận `Done`.

