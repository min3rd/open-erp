# TASK-524: Hoàn thiện xử lý đọc, hiển thị & thao tác soạn thảo file Word chuẩn Microsoft Word bản Web (Office 365)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-524` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Task (Word Reading / Rendering / Authoring 365 Parity Completion) |
| **Ưu tiên** | High |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md) |
| **Owner** | Developer Agent |
| **Bằng chứng** | [word-authoring-e2e-report.json](../08_testing/evidence/word-authoring-e2e-report.json), [word-authoring-e2e.png](../08_testing/evidence/word-authoring-e2e.png), [word-libreoffice-render-clean.png](../08_testing/evidence/word-libreoffice-render-clean.png), [word-web-365-parity-report.json](../08_testing/evidence/word-web-365-parity-report.json), [word-web-365-context-mini.png](../08_testing/evidence/word-web-365-context-mini.png), [word-view-layout.json](../08_testing/evidence/word-view-layout.json), [word-view-layout.png](../08_testing/evidence/word-view-layout.png) |

## 1. Mục tiêu

Hoàn thiện đồng bộ toàn bộ 3 tầng **Đọc & Lưu đa định dạng Word -> Phân trang & Hiển thị Web/Mobile -> Soạn thảo & Tương tác Word 365 Web**, xử lý triệt để các lỗi biên XML/ZIP/OOXML, bảo toàn style multi-run khi gõ/sửa, đồng bộ lịch sử/bình luận/track changes/table/floating object, đồng thời giữ nguyên chuẩn phân trang proposal **546 = 546 trang**.

## 2. Các hạng mục đã hoàn thiện

| Lớp | Tệp chính | Nội dung đã xử lý |
| :--- | :--- | :--- |
| Lõi nhị phân & Đọc/Lưu Word (`.docx`, `.doc`, `.rtf`, `.odt`, `.dotx`, XML) | `xml.ts`, `zip.ts`, `magic-bytes.ts`, `word-ooxml-util.ts`, `types.ts`, `word-runs.ts`, `docx.ts`, `docx-save.ts`, `odt.ts`, `odt-save.ts`, `rtf.ts`, `doc.ts`, `word-tables.ts`, `word-section.ts`, `word-object.ts`, `word-arrange.ts`, `word-insert.ts`, `word-format.ts`, `word-settings.ts`, `word-protect.ts`, `word-link.ts`, `word-theme.ts`, `word-citations.ts`, `word-toc.ts`, `word-smartart.ts`, `word-styles.ts`, `comments.ts`, `word-notes.ts`, `word-synthetic.ts`, `word-find.ts`, `word-markup.ts`, `track-changes.ts`, `word-history.ts` | - **XML/ZIP & Schema ECMA-376**: `escapeXml` loại ký tự điều khiển XML bất hợp lệ; `parseXml` chỉ kiểm tra `<!DOCTYPE`/`<!ENTITY` ngoài nội dung text/CDATA; `writeZip` hỗ trợ `store: true` (giữ `mimetype` ODT không nén `method=0`); bổ sung `word-ooxml-util.ts` (`insertInSchemaOrder` theo `CT_RPR_ORDER`/`CT_PPR_ORDER`/`CT_TCPR_ORDER`/`CT_SECTPR_ORDER`, `insertRelationshipXml`, `ensureContentTypeXml`); `docx-save.ts` tự bổ sung `_rels/.rels` trỏ `word/document.xml` nếu tài liệu tối giản thiếu (xác nhận mở sạch trong Microsoft Word 16 COM).<br>- **Reader, Styles, Borders & Lists (`word-styles.ts`, `docx.ts`, `word-format.ts`)**: Bỏ qua cạnh `<w:pBdr>` có `w:val="none"/"nil"` hoặc `w:sz="0"` (LibreOffice/Word template) và xóa viền kế thừa khi đoạn ghi đè `none` (chỉ bật `.op-word-borders` khi thực sự có nét vẽ); nhận diện Heading theo `w:name` (`heading 1..6`, `title`, `subtitle`) và `<w:outlineLvl>` ngoài `styleId`; kế thừa `indent`/`hangingIndent` cho danh sách từ `numbering.xml` + cập nhật lùi dòng mặc định (`720`/`360`) trong `applyParagraphFormat`.<br>- **Runs, Find, Markup, History**: Bổ sung `splitRunsAtOffset`, `applyFormatToParagraph`, `replaceRangeInParagraph` giữ định dạng từng run; `findWordMatches` tìm trong ô bảng theo tọa độ ô; `trackWordDiffEdit` tính diff prefix/suffix giữ XML phần không đổi; `snapshotWord`/`restoreWord` bảo toàn `comments` & `notes`. |
| Phân trang & Hiển thị Web/Mobile | `word-paginate.ts`, `styles.css`, `src/frontend/mobile/src/app/pages/office-viewer/office-viewer.page.{html,ts,css}` | - **Pagination**: Bảo toàn `nested` cho mảnh bảng cắt trang (`!repeatHeader`), sao chép `tableBorders`/`align`/`widthPct`/`rowMap` giữa các mảnh, `splitRows` theo từng hàng, hỗ trợ `keepTrailingBlockIndex` giữ đoạn trống đang soạn ở cuối tài liệu; đánh dấu `domVer` lên mỗi phần tử trang để `@for` tái tạo DOM chuẩn xác khi `wordDomVersion` tăng.<br>- **Web CSS & Mobile Ionic**: Đặt `font-weight`/`font-style` mặc định `'inherit'` trên run không chỉ định (hết đè italic/bold của style), đồng bộ màu đánh số Heading theo `runs[0].color`, bổ sung `<br class="op-word-empty-br" />` trong đoạn trống & thụt lề nhãn `::before` cho danh sách bullet/number; Ruler gắn `ResizeObserver` + đồng bộ scroll/zoom (`|rulerLeft - pageLeft| = 0px` cả khi đóng/mở Navigation Pane); `.op-word-page` dùng `color: #111827`; Mobile render đầy đủ & overflow 0. |
| Soạn thảo Word 365 Web | `office-webapp.component.{html,ts}`, `qa-word-authoring-e2e.mjs` | - Guard IME composition (`onWordComposition`), `selectedWordText`/`selectionHtml` & gõ/Enter/copy đa đoạn (`wordMultiSelection`) và trong ô bảng (`activeWordCellSelection`); gõ sau `Ctrl+B`/`I`/`U` tại con trỏ (`pendingRunFormat` cả trong thân & ô bảng + làm sáng nút Ribbon và nối đúng run cuối khi `pos <= end`); giữ nút/vùng chọn khi nhấn `Shift+Arrow`; đồng bộ xuống dòng mềm `Shift+Enter` (`\n` ↔ `<br>`/`<w:br/>`) qua `readWordDomText`/`caretOffset`/`domPointAtOffset`.<br>- Đồng bộ con trỏ trực tiếp (`syncDomSelectionCaret` dùng `cdr.markForCheck()`/`cdr.detectChanges()` giữ `scrollTop`, bỏ `setTimeout` 60–90ms gây rớt ký tự ngay sau Enter); gộp run giữ style (`mergeRuns` + `syncParagraphRunsFromDom`) khi nhấn `Delete`/`Backspace` cuối/đầu đoạn và `Backspace` gộp đoạn trong ô bảng; điều hướng `ArrowUp`/`ArrowDown` xuyên đoạn/bảng/trang (`moveWordCaretBoundary`); giữ con trỏ sau `applyWordParagraphFormat` & dán.<br>- Sửa/gõ bảng, `Tab` sang ô kế tiếp, `Shift+Click` + `Delete`, khóa thao tác khi lock (`WORD_MUTATING_COMMANDS`), `trackWordDiffEdit`, chèn tại con trỏ, tương tác ảnh/TextBox/Ruler/Comments. |
| i18n Web & Mobile | `plugins/office-webapp/web/public/i18n/*.json`, `src/frontend/web/public/i18n/*.json`, `src/frontend/mobile/src/assets/i18n/*.json` | Bổ sung `office.word.sectionBreak` và đồng bộ đầy đủ 13/13 ngôn ngữ Web (`3656` khóa) & 13/13 ngôn ngữ Mobile (`2009` khóa), zero-emoji, `0` khóa thiếu. |

## 3. Kết quả kiểm chứng sau chỉnh sửa cuối cùng

| Hạng mục | Kết quả quan sát |
| :--- | :--- |
| Manifest & Smoke (`npm run office:test`) | **PASS 484/484** (`484 passed, 0 failed`), manifest `0` lỗi (thêm 5 test regression LibreOffice `pBdr none/sz=0`, `w:name`/`w:outlineLvl`, `numbering.xml` indent, `w:br` ↔ `\n` round-trip) |
| Builds (`office:ui:build`, `mobile:build`) | **PASS** — Plugin UI `main.js` `1.94 MB` (`< 2300 kB`), `styles.css` `283.19 kB`; Mobile Ionic build exit `0` |
| Server Java (`office:server:test`, `office:server:build`) | **Maven `BUILD SUCCESS`** — `14 tests run, 0 Failures, 0 Errors` (`OfficeDocumentServicePostgresTest` bỏ qua qua `Assumptions` / `POSTGRES_IT_SKIP` do PostgreSQL tại `localhost:5432` không chạy ở lần chạy trước; không chỉnh sửa Java trong lượt này) |
| Word 365 Web Parity (`qa-word-web-365-parity.mjs`) | **PASS (exit 0)** — `0` `pageErrors`, `0` `consoleErrors`, Desktop + Mobile `390×844` `overflow=0`, `minTouchH=40`; Switch Background trang trắng chữ tối `#111827` |
| Đa định dạng Word (`qa-word-formats.mjs`) | **PASS (exit 0)** — `10/10` Desktop + `5/5` Mobile (`0` console error) |
| Chế độ xem & Ngắt từ (`qa-word-views.mjs`), Ribbon (`qa-ribbon-gaps.mjs`) | **PASS (exit 0)** — `webOn=true`, `printActive=true`, `hyphenClass=true`, `hyphenStyle="auto"`, `word/settings.xml` lưu `w:autoHyphenation`, `0` exception |
| E2E Soạn thảo, LibreOffice Fidelity & Word COM (`qa-word-authoring-e2e.mjs`) | **PASS (exit 0)** — Tài liệu kiểu LibreOffice `0` `.op-word-borders`, Heading 2 `fontWeight >= 600`, bullet `paddingLeft > 0`, Ruler `0px` lệch cả khi đóng/mở Nav Pane (`word-libreoffice-render-clean.png`); gõ tiếng Việt, `Ctrl+B` tại con trỏ + gõ đậm không lặp text (`word-authoring-e2e.png`), gõ ngay sau `Enter` không mất chữ, `Shift+Enter` giữ cùng đoạn, `Shift+ArrowRight` giữ vùng chọn, bôi đen đa đoạn thay ký tự, bảng `Enter`/`Tab`/`Backspace` gộp đoạn/`Delete` vùng ô, Undo/Redo, Track Changes/Accept All, Comment anchor, Page Break tại con trỏ, mở `.docx` bằng `WINWORD.EXE` Word 16 COM **`COM_OK=True paras=14 tables=1`**, `0` `pageErrors`/`consoleErrors` |
| Parity 546 trang (`qa-parity-capture.mjs` + `word-page-dice.mjs`) | **PASS 546 = 546 trang** (`settled="true"`, `errors=0`), `bodyDice mean = 0.9767` (`median = 0.9826`, `536/546 >= 0.90`, `546/546 >= 0.80`, **`0` trang `< 0.50`**), `startDice mean = 0.7792` (`0` trang `< 0.50`) |
| i18n (`qa-i18n-keys.mjs`, `npm run i18n:check:strict`) | **PASS** — Plugin `vi/en`: `1053` khóa (`missing=0`); Web `13/13` locale (`3656` khóa `100.0%`), Mobile `13/13` locale (`2009` khóa `100.0%`) |

## 4. Nghiệm thu & Gate

| Gate | Trạng thái | Ghi chú |
| :--- | :--- | :--- |
| Developer Verification | ✅ Hoàn tất | Toàn bộ suite đọc, hiển thị, soạn thảo Word 365 Web & parity 546 trang đạt xanh sau chỉnh sửa cuối |
| QA Sign-off | ⏳ Pending | Chờ QA / PM rà soát và đóng Gate |
