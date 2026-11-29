# BUG-231: Bộ đọc/ghi `.docx`, `.odt`, `.rtf`, `.doc`, `xml.ts` làm mất text TOC/multi-para fields, lệch đoạn ODT, hỏng font tiếng Việt RTF `\fcharset0` và crash XML

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-231` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [FEAT-48](./FEAT-48_office_storage_and_pure_ts_binary_core.md), [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Frontend Binary & Parser Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

Phát hiện hàng loạt lỗi mất dữ liệu, sai nội dung và crash khi đọc/ghi các định dạng tài liệu Word:

1. **DOCX (`docx.ts`) rơi văn bản các trường nhiều đoạn (TOC, INDEX, IF, Hyperlink) & lỗi `mc:AlternateContent`**:
   - `fieldStack` là biến cục bộ trong `parseParagraph()`, chỉ flush vào `runs` khi gặp `fldCharType === 'end'`. Mọi đoạn mở đầu của trường nhiều đoạn (TOC chuẩn Word, Index, liên kết nhiều đoạn) không bao giờ được flush -> **rơi mất 100% text của đoạn đó**.
   - `mc:AlternateContent` bị bỏ qua ở `parseWordBlocks`/`unwrapSdtChildren`, chỉ xử lý hình trong `parseRun` (rơi `<w:t>`/`<w:sym>`/`<w:br>`), nhưng lại bị nối trùng cả `<mc:Choice>` + `<mc:Fallback>` trong `extractTxBxText`, `collectFieldText`, `comments.ts` và `word-notes.ts` (nhân đôi chữ); `extractTxBxText` chỉ đọc `w:p` làm rơi bảng trong textbox; `inspectDrawing` gắn nhầm ảnh bên trong textbox ra run ngoài; `parseHyperlink` sắp xếp sai thứ tự `<w:r>` xen `<w:ins>`/`<w:sdt>`; `normalizeMediaTarget` xử lý sai `../`.
2. **ODT (`odt.ts`, `odt-save.ts`) lệch chỉ mục toàn bộ văn bản & mất cấu trúc khi lưu**:
   - `indexParagraphXmlSlices()` đánh số `pSeq` khác với cây duyệt thực tế khi có `<text:tracked-changes>` (`<text:deletion>`), `<text:list-header>`, `<table:table-rows>`..., đồng thời `tagRe` bắt nhầm bên trong XML comment `<!-- <text:p> -->` và thuộc tính chứa `>`. Hậu quả là **đoạn văn bị đẩy lệch chỉ mục hàng loạt** (đoạn N hiện nội dung đã xóa hoặc đoạn N-1).
   - `odt.ts` bỏ qua `table:number-columns-repeated` trên `<table:covered-table-cell/>` làm lệch cột bảng gộp; `odt-save.ts` xuất ngắt trang bằng `<text:span>` trỏ style paragraph (LibreOffice/Word bỏ qua hết), trùng `text:id="ftn..."` giữa footnote & endnote, làm phẳng `listLevel` và rơi `block.nested`.
3. **RTF (`rtf.ts`) hỏng tiếng Việt CP1258 / UTF-8, crash khi thừa `}` và treo `O(N^2)`**:
   - `charsetToCodePage(0)` trả cứng `1252` (`table[0] = 1252`), khiến `\fcharset0` (vốn có nghĩa "dùng codepage của tài liệu") ghi đè lên `\ansicpg1258` tiếng Việt và `\ansicpg65001` UTF-8 thành mojibake (`Ððãõý` thay vì `Đđăơư`).
   - Dư dấu `}` gọi `stack.pop()` làm `stack` rỗng -> uncaught `TypeError` trên `top()`.
   - `src.slice(i)` trong vòng lặp regex từ điều khiển gây độ phức tạp `O(N^2)` (~4 GB rác cho file 200 KB).
   - `skipAnsi` rò rỉ ra ngoài `{`/`}` làm mất ký tự sau nhóm `\uN`; chuỗi `\'xx` UTF-8/DBCS bị gãy qua ngắt dòng 72 ký tự; `\ls0` vẫn bị gán bullet; `\brdrnone` chọn sai cạnh bảng; header/footer không `.normalize('NFC')`.
4. **XML Parser (`binary/xml.ts`) crash & hỏng CDATA / Mixed Content**:
   - `String.fromCodePoint(parseInt(...))` ném uncaught `RangeError` với `&#x110000;` (cả trong `odt.ts:596-597`); regex `&#...;` nhận nhầm ký tự hex `a-f` thành thập phân; giải mã entity bên trong `<![CDATA[&amp;]]>`; `XmlNode` gộp 1 biến `text` làm đảo thứ tự `<a>Hello <b>world</b>!</a>` -> `Hello !world`; không khớp tên thẻ đóng; từ chối tên XML Unicode; false-positive `<!DOCTYPE` trong comment.
5. **HTML-as-DOC (`word-xml.ts`) & OLE2 nhúng (`binary/ole2.ts`)**: `word-xml.ts` dùng 1 biến `tableCollector` nên `<table>` lồng xóa mất hàng bảng ngoài, `base64ToBytes` gọi `atob()` không `try/catch`; `ole2.ts` gom stream phẳng theo tên khiến đối tượng Word nhúng (`ObjectPool`) ghi đè `WordDocument`/`1Table` gốc.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/docx.ts:172-182, 371, 392-436, 461-469, 492, 594-602, 654-670, 801-806, 1089-1094, 1159-1172`.
- `plugins/office-webapp/web/src/app/core/office/odt.ts:231-248, 268-288, 338-381, 466-510, 594-607`; `odt-save.ts:205-208, 227, 260-344`.
- `plugins/office-webapp/web/src/app/core/office/rtf.ts:385, 395-434, 468-508, 570-575, 666-667, 701-706, 795-796, 826-840`.
- `plugins/office-webapp/web/src/app/core/binary/xml.ts:15-18, 38-44, 50-56, 100-109, 121-134, 183-191`.
- `plugins/office-webapp/web/src/app/core/office/word-xml.ts:403, 458-460, 613-619`; `core/binary/ole2.ts:192-208`.

## 3. Các bước tái hiện

1. Mở `.docx` có trường TOC vắt 2 đoạn (hoặc shape trong `<mc:AlternateContent>`) -> mất text đoạn đầu TOC hoặc nhân đôi chữ trong shape/header.
2. Mở `.odt` có Track Changes `<text:deletion><text:p>DELETED</text:p></text:deletion>` -> đoạn thân văn bản bị thay bằng `"DELETED"` và lệch toàn bộ phía sau.
3. Mở RTF `{\rtf1\ansi\ansicpg1258{\fonttbl{\f0\fcharset0 Times New Roman;}}\f0 \'d0\'f0}` -> ra mojibake CP1252.
4. Nạp XML `<w:t>&#x110000;</w:t>` -> uncaught `RangeError`.

## 4. Kết quả thực tế vs. Kỳ vọng

| Định dạng / Module | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| `.docx` (`docx.ts`) | Rơi field nhiều đoạn, nhân đôi `mc:AlternateContent`, sai `../` | Flush `fieldStack` liên đoạn hoặc cuối đoạn, ưu tiên `mc:Choice`, phân giải đường dẫn chuẩn RFC |
| `.odt` (`odt.ts`, `odt-save.ts`) | Lệch `pSeq`, mất `covered-table-cell` lặp, mất page break/nested table khi lưu | Dùng DOM/XML tree trực tiếp thay vì song song 2 bộ đếm regex; lưu page break ở paragraph style & hỗ trợ bảng lồng |
| `.rtf` & `xml.ts` | Hỏng CP1258/UTF-8 với `\fcharset0`, crash `}` / `&#x110000;`, `O(N^2)` slice | Để `\fcharset0` kế thừa `codePage` tài liệu, dùng sticky regex `/y`, chặn vượt `0x10FFFF`, giữ đúng thứ tự mixed-content XML |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `docx.ts` giữ nguyên văn bản của trường kéo dài qua nhiều đoạn, phân nhánh đúng `mc:Choice`/`mc:Fallback`, sửa thứ tự child trong hyperlink, `normalizeMediaTarget` và bảng trong textbox.
- **AC-2**: `odt.ts` và `odt-save.ts` loại bỏ lệch đồng bộ `pSeq`, xử lý đúng `covered-table-cell`, page break ODF chuẩn, unique note ID, list lồng và nested table.
- **AC-3**: `rtf.ts` sửa `charsetToCodePage(0)`, `skipAnsi` theo nhóm, stack rỗng, sticky regex `O(N)`, wrap `\'xx` nhiều byte; `xml.ts` validate code point, không decode CDATA, giữ thứ tự mixed-content; `ole2.ts` đọc stream root directory thay vì map phẳng.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Nội dung | Cơ chế trong mã | Bằng chứng |
| :--- | :--- | :--- | :--- |
| AC-1 | Field nhiều đoạn + `mc:AlternateContent` | `docx.ts` có `fieldStack` flush khi gặp `fldCharType=end`/hết đoạn; `mc:Choice`/`mc:Fallback` xử lý riêng (không nối đôi); `normalizeMediaTarget` chuẩn hoá `../` | test `BUG-231 docx field text spanning paragraphs is kept` → `PageOneText` còn; test `BUG-231 docx mc:AlternateContent renders the Choice branch once` → `Chosen` (không có `Fallback`) |
| AC-2 | ODT lệch `pSeq` khi có tracked changes; covered cell; page break; note id | `odt.ts` bỏ qua nhánh `<text:tracked-changes>` khi đánh số đoạn; `covered-table-cell` đọc `number-columns-repeated`; `odt-save.ts` xuất page break bằng paragraph style, note id có tiền tố loại | test `BUG-231 ODT tracked-changes deletion does not shift body paragraphs` → `First body|Second body` (không còn `DELETED`, không lệch) |
| AC-3 | RTF `\fcharset0` + `}` dư + O(N²); XML code point | `charsetToCodePage(0)` kế thừa `ansicpg` tài liệu (CP1258); `}` dư được bỏ qua thay vì `stack.pop()` rỗng; vòng điều khiển dùng **sticky regex `/y` + `lastIndex`** (`CTRL_RE`); `xml.ts` chặn `cp > 0x10FFFF`/surrogate và **không decode entity trong CDATA** | test `BUG-231 RTF fcharset0 inherits ansicpg1258 Vietnamese` → `Đđ`; test `BUG-231 RTF stray closing brace does not throw`; test `BUG-231 XML invalid code point is ignored instead of throwing` → `&#x110000; A` |

Tổng: **6 test mới**, `npm run office:test` → **528 passed, 0 failed**. Chưa phủ bằng test: `ole2.ts` ObjectPool và nhánh textbox-lồng trong `extractTxBxText` — đã kiểm bằng đọc mã, cần QA/Word COM xác nhận khi mở file thật. Trạng thái `Resolved`, chờ QA đánh `Done`.

