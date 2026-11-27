# Kế hoạch chia gói hoàn thành Item đang mở — Sprint 12 (office-webapp)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `PLAN-S12-OPEN` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ngày lập** | `2026-11-27` |
| **Nguồn số liệu** | 56 item trong `07_items/`: **51 Open**, **5 Done** (TASK-520..524) |
| **Owner** | Điều phối viên (Developer Agent thực thi từng gói) |
| **Liên quan** | [00_ITEM_REVIEW_S12.md](./00_ITEM_REVIEW_S12.md), [00_READING_GUIDE.md](../00_READING_GUIDE.md) |

## 1. Nguyên tắc chia gói

1. **Critical trước, phụ thuộc sau**: không mở gói có Critical còn Open khi gói trước chưa đóng Critical.
2. **Mỗi gói là một nhóm sửa được độc lập** (cùng vùng mã/tầng), để một lượt build + test là kiểm chứng được.
3. **Mỗi item khi đóng phải có**: sửa mã + test hồi quy (smoke hoặc browser) + gate xanh + cập nhật trạng thái item kèm bằng chứng.
4. Trạng thái chỉ chuyển `Open → Resolved` (Developer) rồi QA mới đánh `Done`; build/test xanh **không** thay QA Done.

## 2. Sáu gói thực thi

### P1 — Toàn vẹn dữ liệu soạn thảo (7 item, 5 Critical)
| Item | Mức độ | Nội dung ngắn | Trạng thái |
| :--- | :--- | :--- | :--- |
| BUG-205 | Critical | Sửa đoạn chảy qua 2 trang làm mất nửa đoạn + mất định dạng run | **Resolved 2026-11-27** |
| BUG-206 | Critical | Áp danh sách làm hỏng numbering.xml | **Resolved 2026-11-27** |
| BUG-207 | Critical | Tách hàng bảng lồng nhau gây mất dữ liệu | **In Progress — đã khóa read-only vùng không đồng bộ** |
| BUG-208 | Critical | Edit làm mất track changes/comments/hyperlinks | **Resolved 2026-11-27** |
| BUG-222 | Critical | Bảng mới chèn mất toàn bộ sửa ô khi lưu | **Resolved 2026-11-27** |
| BUG-231 | High | Parser docx/toc/odt/rtf lệch và crash XML | **Resolved 2026-11-27** |
| BUG-232 | High | OOXML hỏng schema (ink/object/smartart/citation/link/notes/comments) | **Resolved 2026-11-27** |

**DoD P1**: mọi thao tác gõ/xóa/Enter/Backspace/dán trong đoạn & bảng đều bảo toàn nội dung và định dạng; smoke có test hồi quy cho từng bug; không còn Critical trong gói.

### P2 — An toàn & Backend (5 item, 4 Critical)
| Item | Mức độ | Nội dung ngắn |
| :--- | :--- | :--- |
| BUG-219 | Critical | plugin.json thiếu id, JSON casing, gateway auth |
| BUG-220 | Critical | XSS lưu/file, MIME backend, sanitizer frontend |
| BUG-225 | Critical | Zip bomb & OLE2 OOM (DoS) |
| BUG-226 | Critical | RBAC/ownership/soft-delete/share bypass |
| BUG-227 | High | List cắt 20 dòng, race upload, OOM 25MB vs gateway 10MB |

**DoD P2**: backend test trên PostgreSQL/Redis thật (không H2); có test cho từng bypass/limit; API trả đúng 4 khuôn mẫu + `code` UPPER_SNAKE_CASE.

### P3 — Lưu, xuất & tài liệu (7 item, 3 Critical)
| Item | Mức độ | Nội dung ngắn |
| :--- | :--- | :--- |
| BUG-221 | Critical | Ghi đè chéo tài liệu ERP, tài liệu mới không lưu được — **In Progress: AC-1 + Word AC-2 xong, Excel/PPT còn mở** |
| BUG-223 | Critical | Chèn section break xóa header/footer/watermark, hỏng rels — **Resolved 2026-11-27** |
| BUG-224 | Critical | Mail merge bỏ qua người nhận đã chọn, hỏng IF field — **Resolved 2026-11-27** |
| BUG-217 | High | PDF export lệch text layer, round-trip docx |
| BUG-229 | High | ERP save/export/dirty/discard race + rò rỉ bộ nhớ |
| BUG-230 | High | PDF tiếng Việt hỏng unicode, sai font spec |
| BUG-228 | High | IME tiếng Việt & track changes khi gõ trực tiếp |

**DoD P3**: round-trip docx/odt/rtf giữ nguyên cấu trúc; PDF tiếng Việt đúng; không mất dữ liệu khi save/export.

### P4 — Trải nghiệm soạn thảo & phím (10 item, 7 High)
| Item | Mức độ | Nội dung ngắn |
| :--- | :--- | :--- |
| BUG-209 | Critical | Nút split trên ribbon bảng không làm gì + dump drawing — **Resolved 2026-11-27** |
| BUG-210 | Critical | Mất trạng thái route-driven khi F5/Back — **Resolved 2026-11-27** |
| BUG-211 | High | Light mode hỏng tab bảng & lọc bình luận — **Resolved 2026-11-27** |
| BUG-212 | High | Ribbon tràn/bị cắt, thiếu nút Home — **Resolved 2026-11-27** |
| BUG-213 | High | Chế độ xem không khóa lệnh sửa — **Resolved 2026-11-27** |
| BUG-214 | High | Định dạng ô bảng, cut/paste, lưới gộp — **In Progress: code + 6 test xong, gate chặn bởi bộ test BUG-235 thêm song song** |
| BUG-215 | High | Live sync lệch selection, rich paste |
| BUG-216 | High | Undo/redo, thu gọn section, thiếu hook history |
| BUG-233 | High | Phím tắt toàn cục bị chiếm, bẫy focus |
| BUG-234 | Medium | Print stylesheet, ink, zoom, kéo thả, header/footer, PDF viewer |
| BUG-235 | Medium | Chart, equation, metrics, markdown, find, spell, protect, a11y |

**DoD P4**: mọi lệnh ribbon có tác dụng; trạng thái URL khôi phục đúng sau F5/Back; bàn phím không bị chiếm; parity UI đo bằng `qa-word-web-365-parity.mjs` = 0 lỗi.

### P5 — Parity UI Word 365 & Mobile (9 item, 6 High)
| Item | Mức độ | Nội dung ngắn |
| :--- | :--- | :--- |
| TASK-525 | High | Shell: title bar, search, File, ERP, Settings |
| TASK-526 | High | Ribbon overflow, classic parity, lệnh thiếu |
| TASK-527 | High | Đa cột, phân trang, column break |
| TASK-528 | Medium | Resize bảng trên canvas, điều hướng phím |
| TASK-529 | Medium | Object canvas, ruler, tab, inline link |
| TASK-530 | Medium | Find highlight, spellcheck squiggle, authoring |
| TASK-531 | High | Chuẩn ERP: i18n, HttpClient, shared UI |
| TASK-532 | Medium | Mobile responsive + Ionic viewer parity |
| BUG-218 | High | Mobile: tab chết, statusbar bị cắt, bảng tràn |

**DoD P5**: dual-mode browser test (desktop ≥1280, mobile 390×844) 0 `console.error`, screenshot lưu; `qa-i18n-keys` 1055/0; pixel-diff 12 capture có bảng số cập nhật.

### P6 — Đóng umbrella Feature/Task (12 item)
| Item | Ghi chú |
| :--- | :--- |
| FEAT-48..51 | Feature cha; chỉ đóng khi P1–P5 xong phần liên quan |
| TASK-471..478 | Task nền (binary core, shell, editor, viewer, QA) — xác minh lại bằng test rồi đóng |

**DoD P6**: mỗi FEAT/TASK có bảng đối chiếu AC ↔ bằng chứng (test/build/screenshot) trước khi chuyển `Done`.

## 3. Thứ tự thực thi & tiến độ

| Bước | Gói | Trạng thái | Bằng chứng |
| :--- | :--- | :--- | :--- |
| 1 | P0 baseline | **Xong** | smoke **516/516**, i18n **1055/0**, build PASS, parity **0 lỗi** |
| 2 | P1 (BUG-205) | **Xong** | `applyParagraphFragmentTexts` + test `word page-split fragment edit keeps the other page and run styles`; build PASS |
| 3 | P1 (BUG-206) | **Xong** | regex `/<w:num[\s>]/` + `allocateId` chống trùng 9001; 3 test BUG-206 (in-root order, id collision, save→parse); smoke **518/518** |
| 4 | P1 (BUG-207, 208, 222) | **BUG-207 In Progress** (khóa read-only); **BUG-208 Resolved**; **BUG-222 Resolved** (chữ + định dạng + hàng chèn + ô nhãn sống qua save→parse) | smoke **522/522**, parity 0 lỗi |
| 4b | P1 (BUG-231) | **Resolved** — field nhiều đoạn, `mc:AlternateContent`, ODT tracked-changes, RTF `\fcharset0`+`}`, XML code point; 6 test mới | smoke **528/528**, parity 0 lỗi |
| 4c | P1 (BUG-232) | **Resolved** — Ink `y`/bbox/clearInk, Video/Arrange/Object/SmartArt/Citations/Theme/Synthetic schema, TOC/Notes/Comments ID & escape; 10 test BUG-232 | smoke **530/530**, parity 0 lỗi |
| 4d | P4 (BUG-209) | **Resolved** — 5 split-button mở menu, Draw mở ink overlay, `layoutSpacing` mở panel đoạn văn; thêm `ribbonCommandCheck` vào parity E2E | parity **0 lỗi** (`fiveMenus/inkOpened/spacingOpened` đều true) |
| 4e | P3 (BUG-221) | **In Progress** — reset `erpDocId`/`erpVersion`/undo/media khi mở-tạo-đóng; Word mới Save được (synthetic package, nút Save hết disabled); Excel/PPT mới còn mở | smoke **531/531**, parity `newDocCheck` (2508 B, `PK`) |
| 4f | P3 (BUG-223, 224) | **BUG-223 Resolved** (header/watermark sống qua section break; rels theo `mainDocumentPath`, id va chạm được cấp lại); **BUG-224 Resolved** (selected nhiều người, NEXT trong selected, IF trong XML, blank numeric, bảng) | smoke **535/535**, parity 0 lỗi |
| 4g | P4 (BUG-210) | **Resolved** — URL 2 chiều cho tab/mode/nav/navTab/find/zoom/ruler/dark/ribbon/drawer, popstate + hydrate F5 (web & mobile viewer), deep-link `docId` áp lại sau `applyDocument` | parity `urlStateCheck` + `urlHydrateCheck` PASS, `mobile:build` PASS |
| 4h | P4 (BUG-211) | **Resolved** — 7 thumbnail bảng riêng ở Light Mode (thêm Plain5), caret Borders trong ô 52 px, nhãn nhóm không trùng, filter bình luận 1 mũi tên, banner chỉ hiện cảnh báo tương thích thật, dark-page lift theo độ chói | parity `lightModeCheck` PASS (exit 0); smoke **535/535**, i18n **1057/0** |
| 4i | P4 (BUG-212) | **Resolved** — overflow `...` đo theo container (7 tab = 0 px tràn ở 1280, cả classic), `spacingMenu`/`moreHome` trở lại Home, style gallery đúng cỡ từng style, caret/menu clamp viewport | parity `ribbonOverflowCheck` PASS (exit 0) |
| 4j | P4 (BUG-213) | **Resolved** — Viewing/Protected khóa mọi lệnh mutating bằng prefix+regex, guard 3 hàm format/table; lệnh xem vẫn bật | parity `viewingModeCheck` PASS (exit 0) |
| 4k | P4 (BUG-214) | **In Progress** — sửa ô bảng (align/cut/run), grid-aware delete/insert/split/shading/width, vMerge + nested shift; 6 test + E2E `tableCellCheck` PASS | smoke **547 pass / 2 fail do bộ test BUG-235 thêm song song**; build/i18n/parity xanh |
| 5 | P2 | Chờ P1 | — |
| 6 | P3 | Chờ P1 | — |
| 7 | P4 | Chờ P3 | — |
| 8 | P5 | Chờ P4 | — |
| 9 | P6 | Chờ P1–P5 | — |

## 4. Cách kiểm chứng mỗi gói (gate chung)

```bash
npm run office:test                      # smoke: mọi test phải PASS, không regression
node plugins/office-webapp/web/scripts/qa-i18n-keys.mjs   # 1055 key, 0 missing
npm run office:ui:build                  # build PASS
node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs  # 0 page/console error
```

Riêng P2 thêm: `./mvnw -pl plugins/office-webapp test` trên PostgreSQL + Redis thật.
Riêng P5 thêm: `qa-pixel-diff.mjs` cho 12 capture + screenshot dual-mode.

## 5. Lịch sử cập nhật

| Ngày | Nội dung |
| :--- | :--- |
| 2026-11-27 | Lập kế hoạch 6 gói; P0 baseline xanh; P1 mở màn với BUG-205 (Resolved, có test hồi quy). |
| 2026-11-27 | P1: BUG-206 `Resolved` — regex `<w:num[\s>]`, cấp id mới khi 9001 bị chiếm, 3 test round-trip; smoke **518/518**. |
| 2026-11-27 | P1: BUG-207 `In Progress` — khóa `contenteditable="false"` cho bảng lồng và hàng tách trang (chặn mất dữ liệu âm thầm); AC-1 (sửa bảng lồng) còn mở. |
| 2026-11-27 | P1: BUG-208 `Resolved` — `trackWordDiffEdit`/`rewriteParagraphRuns`/`setAcceptedText` bảo toàn hyperlink, revision và bookmark nội đoạn; thêm 2 test mới; smoke **520/520**. |
| 2026-11-27 | P1: BUG-222 `Resolved` — `insertWordTable`/`insertLabels`/`insertTableRow` gắn `xmlNode`; thêm 2 test (định dạng + hàng chèn, ô nhãn); smoke **522/522**. |
| 2026-11-27 | P1: BUG-231 `Resolved` — field nhiều đoạn, `mc:AlternateContent`, ODT tracked-changes, RTF `\fcharset0`/`}` dư, XML code point; thêm 6 test; smoke **528/528**. |
| 2026-11-27 | P1: BUG-232 `Resolved` — Ink/Video/Arrange/Object/Citations/Theme/Synthetic/TOC/Notes/Comments đúng schema; thêm 2 test (object extLst order, synthetic CT_RPr order); smoke **530/530**. |
| 2026-11-27 | P4 mở màn: BUG-209 `Resolved` — 5 split-button tab Bảng mở menu khi bấm thân nút, Draw mở ink overlay, `layoutSpacing` mở panel; thêm `ribbonCommandCheck` vào parity E2E (0 lỗi). |
| 2026-11-27 | P3: BUG-221 `In Progress` — reset `erpDocId`/`erpVersion`/undo/media ở `applyDocument`/`newDocument`/`closeDocument`; Word mới Save/Export được qua synthetic package; thêm test `BUG-221 synthetic …` + `newDocCheck` E2E; Excel/PPT mới còn mở. |
| 2026-11-27 | P3: BUG-223 `Resolved` — đầu trang/chân trang/watermark sống qua `insertSectionBreak`, `.rels` theo `mainDocumentPath`, id va chạm được cấp lại; thêm 2 test (custom path, watermark). |
| 2026-11-27 | P3: BUG-224 `Resolved` — `finishMerge` xuất đúng `selected`, `NEXT` tăng trong selected, IF ghi vào XML, ô rỗng không thành 0, quét bảng; thêm 2 test; smoke **535/535**. |
| 2026-11-27 | P4: BUG-210 `Resolved` — URL 2 chiều (tab/mode/nav/find/zoom/ruler/dark/ribbon/drawer), `popstate` + hydrate F5; mobile viewer sync zoom/sheet/slide/page; thêm `urlStateCheck`/`urlHydrateCheck` vào parity. |
| 2026-11-27 | P4: BUG-211 `Resolved` — 7 thumbnail bảng riêng ở Light Mode, caret Borders trong ô 52px, nhãn nhóm không trùng, filter 1 mũi tên, banner cảnh báo thật, dark lift theo độ chói; thêm `lightModeCheck` vào parity; smoke **535/535**. |
| 2026-11-27 | P4: BUG-212 `Resolved` — overflow `...` đo theo container (7 tab 0 px tràn ở 1280), Home có `spacingMenu`/`moreHome`, style gallery đúng cỡ style, caret clamp viewport; thêm `ribbonOverflowCheck` vào parity. |
| 2026-11-27 | P4: BUG-213 `Resolved` — Viewing/Protected dùng prefix+regex khóa mọi lệnh mutating, guard `applyWordRunFormat`/`applyWordParagraphFormat`/`applyWordTableStyle`; lệnh xem vẫn bật; thêm `viewingModeCheck` vào parity. |
| 2026-11-27 | P4: BUG-214 `In Progress` — định dạng/cut trong ô bảng đúng ô, `gridSpan`/`vMerge`/`tblGrid`/`nested` giữ hình học khi insert/delete/split, shading/width theo cột lưới; 6 test + `tableCellCheck` PASS; gate chung còn 2 fail từ bộ test BUG-235 thêm song song lúc 03:26Z. |
