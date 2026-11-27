# [TR-S12-004] Báo cáo Kiểm toán Giao diện & Chức năng Word Web so với Microsoft Word (Office 365) & Bộ Ticket Giai đoạn Tiếp theo

| Trường | Giá trị |
| :--- | :--- |
| **ID / Loại / Sprint** | `TR-S12-004` / Báo cáo Kiểm thử & Audit / Sprint 12 |
| **Trạng thái / Phiên bản / Cập nhật** | Draft / 2.0 / 2026-11-26 |
| **Owner / Reviewer** | QA Audit & Developer Agent / **QA Sign-off: Pending** |
| **Đối chuẩn gốc** | [02_BENCH-S12-002_m365_live_ui_verification.md](../03_benchmarks/02_BENCH-S12-002_m365_live_ui_verification.md), [04_AUDIT-S12-001_m365_web_command_coverage.md](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md), [word-editor-home.jpeg](../03_benchmarks/evidence/word-editor-home.jpeg), [word-file-menu.jpeg](../03_benchmarks/evidence/word-file-menu.jpeg) |
| **Bằng chứng kiểm thử live** | [word-365-gap-audit-report.json](evidence/word-365-gap-audit-report.json), [word-audit-1280-home-light.png](evidence/word-audit-1280-home-light.png), [word-audit-1280-table-light.png](evidence/word-audit-1280-table-light.png), [word-audit-1280-view-dark.png](evidence/word-audit-1280-view-dark.png), [word-audit-mobile-390.png](evidence/word-audit-mobile-390.png), [word-web-365-comment-card.png](evidence/word-web-365-comment-card.png), [word-web-365-find-replace.png](evidence/word-web-365-find-replace.png), [word-web-365-classic-ribbon.png](evidence/word-web-365-classic-ribbon.png), [word-web-365-mobile-390x844.png](evidence/word-web-365-mobile-390x844.png) |

---

## 1. Kết luận tổng quan: Đã giống Microsoft Word bản Web (Office 365) chưa?

**Trả lời ngắn gọn: Chưa đạt toàn diện.**

Ở **luồng lõi (core happy paths trên Desktop 1440px, Dark Mode)**, trình soạn thảo đã tái hiện được phần lớn diện mạo và hành vi nền tảng của Word for the Web (`484/484` smoke test xanh, xuất `.docx` mở sạch qua Microsoft Word 16 COM `COM_OK=True`, phân trang proposal giữ **546 = 546 trang** / `bodyDice = 0.9767`, `0` lỗi console khi chạy kịch bản chuẩn). Tuy nhiên, qua kiểm tra thực tế cả **Light Mode, 1280px, Mobile 390px và rà soát forensic toàn bộ Backend Quarkus/SQL/Plugin Manifest, Binary Parsers, 25 module OOXML authoring và Frontend/Mobile Runtime**, tổng cộng đợt 1 + đợt 2 đã ghi nhận **39 ticket** cần xử lý: **31 Bug (`14 Critical`, `15 High`, `2 Medium`)** và **8 Task (`4 High`, `4 Medium`)** (tổng cộng **14 Critical**, **19 High**, **6 Medium**).

| Khía cạnh đối chuẩn | Phần đã đạt chuẩn Word 365 Web | Phần còn lỗi / chưa hoàn thiện (xem ticket chi tiết) |
| :--- | :--- | :--- |
| **Shell, Title Bar, File & Dark UI** | Kích thước Title `48px` / Tab `31px` / Ribbon `45–46px` / Status `25px`; Dark Mode chrome + Switch Background trang trắng chữ `#111827`; File Export `.pdf` / `.pdf (comments)` / `.odt` / `.md` | Ô Search `Alt+Q` bị ẩn mặc định khỏi Title Bar; thiếu `Version History` & `Delete` trong File ERP (`S-A02b`); pane Settings chỉ là placeholder rỗng; Start Screen thiếu bảng `Recent` & danh sách ERP thiếu chuẩn bảng `@shared/*` (`TASK-525`, `BUG-211`) |
| **Ribbon, Popover & Light Mode** | Fluent SVG icons, 10×8 Table Grid, 70 ô màu, Style Gallery, Context Menu + Mini Toolbar | **5 split-button tab Bảng bị no-op** khi bấm nút chính; `Drawing`/`Draw` đẩy nhầm về Home; `layoutSpacing` Alt+Q no-op (`BUG-209`); Light Mode mất chữ `Style Options` trắng-trên-trắng, thumbnail `Plain 2..5` trắng giống nhau, Format Picture tối màu (`BUG-211`); 4/7 tab tràn `1280px` không có nút `...`; Single-Line Home thiếu `Line Spacing` & `More` (`BUG-212`, `TASK-526`) |
| **Soạn thảo, Bảng & Undo/Redo** | Gõ tiếng Việt, `Ctrl+B`/`I`/`U` tại con trỏ + tách run, `Enter`/`Backspace` & `Shift+Enter`, comment anchor, Track Changes cơ bản | Sửa đoạn chảy 2 trang **xóa nửa trang kia** (`BUG-205`); bật List trên `.docx` có sẵn `numbering.xml` **làm hỏng XML gốc** (`BUG-206`); hàng tách trang & bảng lồng cho gõ rồi **làm mất dữ liệu** (`BUG-207`); sửa/spellcheck phá Track Changes, comment range & hyperlink (`BUG-208`); format đoạn & `Ctrl+X` trong ô bảng sửa nhầm ngoài bảng; lệnh bảng làm hỏng `gridSpan`/`vMerge` (`BUG-214`); Undo làm sập multi-section & 17 lệnh bỏ qua lịch sử (`BUG-216`) |
| **Phân trang, Đa cột, Xuất PDF/DOCX** | Proposal 546 = 546 trang, Word 16 COM mở file export chuẩn `COM_OK=True`, không còn hộp viền giả LibreOffice, Ruler căn `0px` | Đa cột bỏ trống 50%–67% trang & lơ `columnBreak` (`TASK-527`); PDF export đặt text layer ẩn ở CSS px (`1.333×` lệch MediaBox); `saveDocx` để lại comment rels mồ côi & rơi `w:rStyle`/`val="0"` (`BUG-217`) |
| **Chế độ Xem, URL State & Mobile / ERP Standards** | Dual-mode overflow `overflowX = 0` trong `qa-word-web-365-parity.mjs`; 100% Web/Mobile i18n strict ở bản gộp `src/frontend/web` | Trạng thái F5 / Back-Forward mất hết trừ `?tab=` (`BUG-210`); `Viewing` không khóa hết nút mutating (`BUG-213`); Mobile `<= 640px` giữ 8 tab chết & Status Bar `32px` cắt nút `40px` (`BUG-218`); 4 lệnh `fetch()`, `window.prompt()`, thiếu 131 khóa ở `plugins/office-webapp/web/src/i18n/` (`TASK-529`, `TASK-531`) |

---

## 2. Kết quả kiểm chứng trực tiếp (Live Audit Measurements `2026-11-26`)

Nguồn số liệu tự động lưu tại [word-365-gap-audit-report.json](evidence/word-365-gap-audit-report.json):
- **Repro `BUG-206` (`ensureNumberingPart`)**: `applied: true`, **`prependedBeforeRoot: true`** (`<w:abstractNum w:abstractNumId="9001">` chèn tại byte `38` ngay trước `<w:numbering>` tại byte `487`).
- **Ribbon `1280×800` Light Mode**: `.op-word-search-wrap` `display: none` (`searchVisible: false`); 4/7 tab tràn ngang: `Trang chủ +214px` (`hasSpacing: false`, `hasMoreBtn: false`), `Bố cục +153px`, `Xem lại +143px`, `Xem +74px`.
- **`Insert > Drawing` (`BUG-209`)**: `clicked: true`, `hasInkTools: false`, `activeTab: null`, `dumpedToHome: true`.
- **Tab `Bảng` Light Mode (`BUG-209` + `BUG-211`)**: `openedOnMainClick: false` cho cả 5 nút (`tableBordersMenu`, `tableSelectMenu`, `tableDeleteMenu`, `tableInsertMenu`, `tableAlignMenu`); `tableStylePlain2..5` đều trả về `backgroundImage: "none"`.
- **Chế độ `Viewing` (`BUG-213`)**: `header`, `pageNumber`, `emoji`, `bookmark` đều `disabled: false`.
- **Route State (`BUG-210`)**: Bật Nav Pane + Dark Mode + Zoom xong URL chỉ là `http://127.0.0.1:.../index.html?tab=view`.
- **Mobile `390×844` (`BUG-218`)**: `tabsVisibleCount: 8`, `ribbonDisplay: "none"`, `statusBarH: 32`, `statusBtnH: 40`, **`statusBtnClipped: true`**.

---

## 3. Danh sách toàn bộ Ticket cho giai đoạn tiếp theo (39 Tickets: 31 Bug + 8 Task)

### 3.1. Bug Tickets đợt 1 (`BUG-205` .. `BUG-218`) — 14 Tickets (`6 Critical`, `8 High`)

| ID | Mức độ | Tiêu đề | Nhóm / Tệp chính | Trạng thái |
| :--- | :---: | :--- | :--- | :---: |
| [BUG-205](../07_items/BUG-205_word_split_paragraph_edit_data_loss.md) | `Critical` | Sửa đoạn văn chảy qua nhiều trang làm xóa vĩnh viễn nửa đoạn ở trang kia và mất định dạng inline | Soạn thảo / `office-webapp.component.ts` | `Open` |
| [BUG-206](../07_items/BUG-206_word_numbering_xml_corruption_on_list_apply.md) | `Critical` | Bật danh sách bullet/numbered trên file `.docx` đã có numbering làm hỏng XML `word/numbering.xml` | OOXML / `word-format.ts` | `Open` |
| [BUG-207](../07_items/BUG-207_word_split_table_rows_nested_tables_silent_edit_loss.md) | `Critical` | Hàng bảng bị tách trang và bảng lồng (`nested table`) cho phép gõ nhưng âm thầm làm mất toàn bộ nội dung vừa sửa | Bảng / `office-webapp.component.{html,ts}` | `Open` |
| [BUG-208](../07_items/BUG-208_word_edits_destroy_track_changes_comments_hyperlinks.md) | `Critical` | Thao tác sửa, định dạng hoặc sửa chính tả làm mất Track Changes (`w:ins`/`w:del`), phạm vi comment/bookmark và liên kết ngoài | OOXML / `word-runs.ts`, `track-changes.ts`, `word-markup.ts`, `word-spell.ts` | `Open` |
| [BUG-209](../07_items/BUG-209_word_table_ribbon_split_buttons_noop_and_drawing_dump.md) | `Critical` | 5 nút split-button trên tab Bảng bị vô hiệu khi bấm nút chính; nút Vẽ (`Drawing`/`Draw`) đẩy nhầm về tab Trang chủ | Ribbon / `word-ribbon.ts`, `office-webapp.component.{html,ts}` | `Open` |
| [BUG-210](../07_items/BUG-210_word_route_driven_state_lost_on_reload.md) | `Critical` | Trạng thái xem, Navigation, Zoom, Ruler và 25+ Drawer mất sạch khi F5 hoặc Back/Forward (vi phạm Route-Driven State) | ERP Shell / `office-webapp.component.ts`, `office-viewer.page.ts` | `Open` |
| [BUG-211](../07_items/BUG-211_word_light_mode_broken_table_tab_and_comments_filter.md) | `High` | Giao diện Sáng (Light Mode) vỡ hoàn toàn tab Bảng & Format Picture; filter Bình luận lặp mũi tên; banner cảnh báo giả & Dark Page làm chói chữ | UI Light/Dark / `styles.css`, `word-ribbon.ts` | `Open` |
| [BUG-212](../07_items/BUG-212_word_ribbon_overflow_clipping_and_missing_home_controls.md) | `High` | Ribbon tràn lề ngang ở `1280px` không có nút `...` thu gọn; Single-Line `Home` thiếu `Line Spacing` & `More`; menu caret không clamp viewport | Ribbon Layout / `styles.css`, `word-ribbon.ts`, `office-webapp.component.ts` | `Open` |
| [BUG-213](../07_items/BUG-213_word_viewing_mode_fails_to_lock_mutating_commands.md) | `High` | Chế độ Đang xem (`Viewing`) và tài liệu khóa không vô hiệu hóa đầy đủ các lệnh chỉnh sửa | Phân quyền UI / `office-webapp.component.ts` | `Open` |
| [BUG-214](../07_items/BUG-214_word_table_cell_formatting_cut_paste_and_merged_grid_bugs.md) | `High` | Định dạng đoạn văn & `Ctrl+X` trong ô bảng sửa nhầm đoạn ngoài bảng; thao tác bảng làm hỏng `gridSpan`/`vMerge`; Style Options ghi đè style bảng | Bảng / `office-webapp.component.{html,ts}`, `word-tables.ts` | `Open` |
| [BUG-215](../07_items/BUG-215_word_live_sync_selection_offset_and_rich_paste_bugs.md) | `High` | Đồng bộ khi gõ làm mất `Shift+Enter`/chỉ số/thuộc tính run; `captureWordSelection` lệch offset; Dán nhiều dòng mất hết định dạng & rơi run đặc biệt | Editor / `office-webapp.component.ts`, `word-paginate.ts` | `Open` |
| [BUG-216](../07_items/BUG-216_word_undo_redo_section_collapse_and_missing_history_hooks.md) | `High` | Undo/Redo làm sập tài liệu nhiều Section về 1 Section, sót state tài liệu, mất con trỏ và 17 lệnh bỏ qua lịch sử Undo | Lịch sử / `word-history.ts`, `office-webapp.component.ts` | `Open` |
| [BUG-217](../07_items/BUG-217_word_pdf_export_text_layer_offset_and_docx_save_roundtrip.md) | `High` | Lớp text ẩn xuất PDF sai hệ tọa độ pixel/point (`1.333×`); xuất DOCX rơi quan hệ comment, mất `w:rStyle`/`w:b w:val="0"` & lệch vị trí footnote | Xuất PDF/DOCX / `office-webapp.component.ts`, `word-pdf.ts`, `docx-save.ts`, `word-runs.ts`, `word-notes.ts` | `Open` |
| [BUG-218](../07_items/BUG-218_word_mobile_dead_tabs_clipped_statusbar_table_overflow.md) | `High` | Mobile `<= 640px` giữ tab chết không có công cụ sửa, Status Bar `32px` cắt nút `40px`, bảng 4 cột tràn viền trang; Ionic Viewer thiếu a11y & mất border bảng lồng | Mobile / `styles.css`, `office-viewer.page.{html,ts}` | `Open` |

### 3.1b. Bug Tickets đợt rà soát chuyên sâu lần 2 (`BUG-219` .. `BUG-235`) — 17 Tickets (`8 Critical`, `7 High`, `2 Medium`)

| ID | Mức độ | Tiêu đề | Nhóm / Tệp chính | Trạng thái |
| :--- | :---: | :--- | :--- | :---: |
| [BUG-219](../07_items/BUG-219_office_backend_plugin_json_missing_id_json_casing_gateway_auth.md) | `Critical` | `plugin.json` thiếu cột `id` ở 10/11 truy vấn (NPE 500), lệch camelCase/snake_case DTO và Frontend bỏ qua Gateway + Auth Interceptor | Backend / `plugin.json`, `OfficeDocumentService.java`, `office-storage.service.ts`, `plugin-main.ts` | `Open` |
| [BUG-220](../07_items/BUG-220_word_stored_and_file_based_xss_backend_mime_and_frontend_sanitizer.md) | `Critical` | Lỗ hổng Stored/File-Based XSS qua `mime_type` backend + `PluginRuntimeGatewayService` và `bypassSecurityTrustHtml` / SVG Blob trên Frontend | Security / `OfficeDocumentService.java`, `PluginRuntimeGatewayService.java`, `office-webapp.component.ts` | `Open` |
| [BUG-221](../07_items/BUG-221_word_cross_document_erp_overwrite_and_new_document_unsavable.md) | `Critical` | Mở file local hoặc tạo mới không xóa `erpDocId` gây ghi đè nhầm tài liệu ERP khác, và tài liệu `New Document` không thể lưu/xuất | Soạn thảo / `office-webapp.component.ts` | `Open` |
| [BUG-222](../07_items/BUG-222_word_newly_inserted_table_loses_all_cell_edits_on_save.md) | `Critical` | Bảng vừa chèn (`insertWordTable`) và block Bibliography/Mail-Merge thiếu `xmlNode`, làm mất sạch nội dung ô bảng khi lưu `.docx` | Bảng & Model / `word-insert.ts`, `word-citations.ts`, `word-mailmerge.ts` | `Open` |
| [BUG-223](../07_items/BUG-223_word_insert_section_break_wipes_header_footer_watermark_and_corrupts_rels.md) | `Critical` | `insertSectionBreak` xóa sạch Header/Footer/Watermark chưa lưu, tạo `r:id` treo và nhân bản xung đột quan hệ giữa các Section | Section & Header/Footer / `word-section.ts` | `Open` |
| [BUG-224](../07_items/BUG-224_word_mail_merge_ignores_selected_recipients_and_corrupts_if_rules_spaced_fields.md) | `Critical` | Mail Merge `finishMerge` bỏ qua `state.selected` (trộn sai người nhận), bỏ sót rule `IF` trong XML và làm rỗng trường có dấu cách | Mail Merge / `word-mailmerge.ts` | `Open` |
| [BUG-225](../07_items/BUG-225_word_zip_bomb_and_ole2_doc_oom_dos_bypass.md) | `Critical` | Vượt rào Zip Bomb, phóng đại bộ nhớ OLE2/`.doc` gây crash OOM trình duyệt và bypass kiểm tra file macro trên Backend | Bảo mật nhị phân / `zip.ts`, `ole2.ts`, `doc.ts`, `OfficeDocumentService.java` | `Open` |
| [BUG-226](../07_items/BUG-226_office_backend_rbac_ownership_soft_delete_and_role_share_bypasses.md) | `Critical` | Vượt quyền `office:document:delete` qua `PATCH`, cộng tác viên `WRITE` xóa/xem ACL của chủ sở hữu, rò rỉ file đã xóa và bỏ qua quyền `ROLE` | Backend Security / `OfficeDocumentResource.java`, `OfficeDocumentService.java`, `OfficeAccessPolicy.java` | `Open` |
| [BUG-227](../07_items/BUG-227_office_backend_20_row_truncation_upload_race_corruption_and_oom.md) | `High` | Cắt ngầm 20 dòng khi list, race condition ghi đè/hỏng phiên bản khi upload, OOM 25MB vs Gateway 10MB, rò rỉ `HttpClient` và vi phạm API/SQL | Backend / `plugin.json`, `OfficeDocumentService.java`, `OfficeBlobStore.java`, `V1.0.1/2` | `Open` |
| [BUG-228](../07_items/BUG-228_word_ime_vietnamese_composition_and_track_changes_live_typing_corruption.md) | `High` | Gõ tiếng Việt IME và gõ trực tiếp khi bật Track Changes làm hỏng văn bản, hồi sinh chữ đã xóa và giết con trỏ; lỗi `track-changes.ts` | IME & Review / `office-webapp.component.{html,ts}`, `track-changes.ts` | `Open` |
| [BUG-229](../07_items/BUG-229_word_unflushed_erp_save_export_dirty_discard_races_and_memory_leaks.md) | `High` | Lưu ERP/Xuất file mất 250ms gõ cuối, chuyển tài liệu âm thầm hủy sửa đổi chưa lưu, race condition tải bất đồng bộ và rò rỉ bộ nhớ | Runtime / `office-webapp.component.ts`, `office-storage.service.ts`, `office-viewer.page.ts` | `Open` |
| [BUG-230](../07_items/BUG-230_word_pdf_export_vietnamese_unicode_broken_and_font_spec_violation.md) | `High` | Xuất PDF hỏng hoàn toàn bảng mã `ToUnicode` cho chữ tiếng Việt (> `U+00FF`) và thiếu `/FontFile2` | Xuất PDF / `word-pdf.ts` | `Open` |
| [BUG-231](../07_items/BUG-231_word_parsers_docx_toc_odt_desync_rtf_vietnamese_and_xml_crashes.md) | `High` | Bộ đọc/ghi `.docx`, `.odt`, `.rtf`, `.doc`, `xml.ts` làm mất text TOC/multi-para fields, lệch đoạn ODT, hỏng tiếng Việt RTF `\fcharset0` và crash XML | Parsers / `docx.ts`, `odt.ts`, `odt-save.ts`, `rtf.ts`, `xml.ts`, `word-xml.ts`, `ole2.ts` | `Open` |
| [BUG-232](../07_items/BUG-232_word_ooxml_schema_corruption_across_ink_objects_smartart_citations_links_notes_comments.md) | `High` | Sai chuẩn XSD OOXML trên Ink (bẹp 22.16% đầu trang), Video, Object, Arrange, SmartArt, Citations, Section, Theme, Link, TOC, Notes và Comments | OOXML Modules / `word-ink.ts`, `word-object.ts`, `word-arrange.ts`, `word-section.ts`, ... | `Open` |
| [BUG-233](../07_items/BUG-233_word_global_keyboard_shortcut_hijacks_and_focus_traps.md) | `High` | Trình lắng nghe `document:keydown` toàn cục cướp phím tắt trong ô nhập liệu (drawer/Find), chặn `Ctrl+Shift+*` trình duyệt và xung đột AltGr | Keyboard / `office-webapp.component.ts` | `Open` |
| [BUG-234](../07_items/BUG-234_word_print_stylesheet_ink_zoom_drag_drop_header_footer_and_pdf_viewer_bugs.md) | `Medium` | Lỗi `@media print`, Ink biến dạng theo Zoom & Eraser, Mobile PDF treo ở file thứ 2, reload PDF thumbnails, kẹt kéo-thả chữ, Header/Footer trang 2+ | UI & Runtime / `styles.css`, `office-webapp.component.ts`, `office-viewer.page.ts` | `Open` |
| [BUG-235](../07_items/BUG-235_word_charts_equations_metrics_markdown_find_spell_protect_a11y_extra_bugs.md) | `Medium` | Các lỗi Charts, ngắt dòng `-`, Markdown table, Equation, Tìm `wholeWord`, Chính tả, Protect, Accessibility, Index, Extra và `zip`/`doc`/`thesaurus` | Modules phụ trợ / `chart.ts`, `word-text-metrics.ts`, `word-markdown.ts`, `word-spell.ts`, ... | `Open` |

### 3.2. Feature / Improvement Tickets (`TASK-525` .. `TASK-532`) — 8 Tickets (`4 High`, `4 Medium`)

| ID | Mức độ | Tiêu đề | Phạm vi chính | Trạng thái |
| :--- | :---: | :--- | :--- | :---: |
| [TASK-525](../07_items/TASK-525_word_shell_titlebar_search_file_erp_and_settings.md) | `High` | Hoàn thiện Shell Title Bar Search (`Alt+Q`), File Version History/Delete ERP, Pane Cài đặt thực, Màn hình Bắt đầu `Recent` & Status Bar tương tác | Shell / ERP Storage / Table Standard | `Open` |
| [TASK-526](../07_items/TASK-526_word_ribbon_overflow_classic_parity_and_missing_commands.md) | `High` | Ribbon Responsive Overflow (`...`), đồng bộ Classic vs. Single-Line & khôi phục các lệnh/gallery còn thiếu (`Online Video`, `Line Spacing`, `More`, `Table Color`, Bullet/Number Library) | Ribbon Web & Classic | `Open` |
| [TASK-527](../07_items/TASK-527_word_multicolumn_pagination_and_column_break_rendering.md) | `High` | Phân trang hỗ trợ đa cột (Multi-column Layout), render Column Break (`<w:br w:type="column"/>`) & Section Break tại con trỏ | `word-paginate.ts`, `word-section.ts` | `Open` |
| [TASK-528](../07_items/TASK-528_word_table_canvas_resize_and_keyboard_navigation.md) | `Medium` | Kéo giãn kích thước cột/hàng bảng trực tiếp trên trang, điều hướng phím mũi tên chuẩn Word trong bảng/lồng/xuyên trang & hỗ trợ bảng SDT | Canvas Bảng & Keyboard Navigation | `Open` |
| [TASK-529](../07_items/TASK-529_word_canvas_objects_ruler_tabs_and_inline_links.md) | `Medium` | Sửa TextBox nội tuyến (bỏ `window.prompt`), kéo kích thước góc/cạnh ảnh chuẩn, Ruler Tab Stops & Popover Liên kết/Checklist tương tác | Canvas Objects, Ruler, Links | `Open` |
| [TASK-530](../07_items/TASK-530_word_find_highlight_spellcheck_squiggles_and_authoring_tools.md) | `Medium` | Hoàn thiện Tìm & Thay thế, Gạch chân Chính tả trên trang, Đầu/Chân trang, Chú thích, Công thức & Immersive Reader | Review, Find, Header/Footer, Notes, Equation | `Open` |
| [TASK-531](../07_items/TASK-531_word_erp_standards_compliance_i18n_httpclient_shared_ui.md) | `High` | Chuẩn hóa tuân thủ Open-ERP (`HttpClient` thay `fetch()`, đồng bộ 131 khóa i18n standalone, loại bỏ text/enum cứng & lỗi nhỏ model) | Compliance & Model Fixes | `Open` |
| [TASK-532](../07_items/TASK-532_word_mobile_responsive_editing_and_ionic_viewer_parity.md) | `Medium` | Hoàn thiện trải nghiệm chỉnh sửa Word Web trên Mobile (`<= 640px`) và tính năng/a11y Mobile Ionic Viewer | Responsive & Ionic Viewer | `Open` |

---

## 4. Lộ trình khuyến nghị cho giai đoạn xử lý tiếp theo & Tình trạng DoD Gate

1. **Đợt 0 — P0 Bảo mật XSS, DoS, Phân quyền Backend & Hợp đồng Gateway (`Critical`)**: `BUG-219`, `BUG-220`, `BUG-225`, `BUG-226`.
2. **Đợt 1 — P0 An toàn dữ liệu Soạn thảo & Điều hướng cốt lõi (`Critical`)**: `BUG-205`, `BUG-206`, `BUG-207`, `BUG-208`, `BUG-209`, `BUG-210`, `BUG-221`, `BUG-222`, `BUG-223`, `BUG-224`.
3. **Đợt 2 — P1 Độ ổn định Backend, Parsers, OOXML Schema, IME Tiếng Việt, Giao diện Sáng/Tối, Ribbon & Chuẩn ERP (`High`)**: `BUG-211`, `BUG-212`, `BUG-213`, `BUG-214`, `BUG-215`, `BUG-216`, `BUG-217`, `BUG-218`, `BUG-227`, `BUG-228`, `BUG-229`, `BUG-230`, `BUG-231`, `BUG-232`, `BUG-233`, `TASK-525`, `TASK-526`, `TASK-527`, `TASK-531`.
4. **Đợt 3 — P2 Nâng cao UX & Sửa lỗi module phụ trợ (`Medium`)**: `BUG-234`, `BUG-235`, `TASK-528`, `TASK-529`, `TASK-530`, `TASK-532`.

> **Sprint DoD Gate**: Hiện tồn đọng **14 ticket `Critical`** và **19 ticket `High`** (cùng 6 `Medium`). Theo quy chuẩn dự án (`AGENTS.md`), Sprint **chưa đủ điều kiện đóng** (`QA Sign-off: Pending`) cho tới khi giải quyết và kiểm chứng hồi quy hoàn tất toàn bộ nhóm `Critical` & `High`.
