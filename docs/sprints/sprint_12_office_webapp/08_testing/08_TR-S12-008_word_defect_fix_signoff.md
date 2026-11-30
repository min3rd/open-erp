# TR-S12-008 — Biên bản sửa lỗi Word (đợt "fix hết bug/task/feature phần Word")

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TR-S12-008` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | Test Record / Bàn giao sửa lỗi |
| **Ngày** | `2026-11-30` |
| **Người thực hiện** | Frontend Developer Agent (yêu cầu trực tiếp của chủ dự án: "fix hết các bug/task/feature của phần word") |
| **Phạm vi** | 25 item `Open` trong [01_OPEN_ITEMS_PLAN.md](../07_items/01_OPEN_ITEMS_PLAN.md) §6–§7 + 4 item `Resolved` chờ QA (`BUG-237/238/239`, `TASK-534`) |
| **Trạng thái** | `Đang kiểm chứng` — nhóm lỗi soạn thảo/bình luận đã PASS, còn 2 điểm caret cần vòng sửa tiếp |

## 1. Kết quả kiểm chứng tự động (chạy lại trong đợt này)

| Phase | Lệnh | Kết quả |
| :--- | :--- | :--- |
| `comments` | `qa-word-full-authoring.mjs --phase=comments` | **4/4 PASS** (`comments-001…004`) |
| `probe` | `qa-word-full-authoring.mjs --phase=probe` | **10/12 PASS** (`probe-007`, `probe-008` fail) |
| `mobile` | `qa-word-visual-audit.mjs --phase=mobile --vp=390x844` | 11 surface, `overflowX = 0`, `console.error = 0`, 29 vi phạm hiển thị |

Ảnh nghiệm thu: `08_testing/evidence/visual/mobile/editor-page-390.png` (trang A4 co vừa 390 px, không tràn ngang).

## 2. Lỗi đã sửa & đã kiểm chứng

| Item | Sửa gì | Bằng chứng |
| :--- | :--- | :--- |
| `BUG-240` | `paginateBlocks`: đoạn trống duy nhất của tài liệu mới không còn bị coi là "trailing empty" nên vẫn render; `focusWordPage()` tạo đoạn soạn được qua `ensureWordEditableParagraph()` | `probe-002`, `probe-003` PASS (`paragraphs: 1`, gõ được "Xin chào") |
| `BUG-241` | Gốc lỗi: gõ vào đoạn **chưa có run** sinh text node trần nằm cạnh `<span data-run-index>` do Angular render; lần đọc DOM sau đọc cả hai → nhân đôi văn bản. Sửa: `cleanupWordPageTextNodes()` chạy sau mỗi lần đồng bộ DOM→model (`afterWordTextChange`) và trong `afterWordDomRender`; nhánh debounce 250 ms gọi `syncWordPageFromDom(article, true)` để dọn + render lại | `probe-009` PASS `added: 6` (trước: 32); `--phase=dbgdup` cho thấy đoạn chỉ còn 1 `SPAN` "abc" |
| `BUG-246` | Parser `parseWordComments` vốn đã đọc `word/comments.xml` + `word/commentsExtended.xml`; lỗi QA trước đây do driver bấm vào nút bị ẩn (`[data-id="toggleComments"]` đầu tiên nằm trong nhóm quick-action mobile). Đã gắn `data-id="toggleComments"` cho cả hai nút thật và thêm phase `comments` kiểm thử round-trip | `comments-001…004` PASS: nội dung, tác giả `ERP User`, neo và trạng thái resolved đều khôi phục |

## 3. Lỗi đã sửa trong mã, chờ vòng QA đầy đủ xác nhận

| Item | Thay đổi chính |
| :--- | :--- |
| `BUG-242` | Epoch model/DOM chống đồng bộ DOM cũ; `rememberWordCaretFromDom()` ghi lại caret khi gõ; `afterWordDomRender()` khôi phục caret sau render |
| `BUG-243/244/245` | `markWordModelFirst()` ở mọi lệnh sửa model-first; `growWordFont()` ép áp dụng cỡ chữ qua `ensureWordFontSizeApplied()` |
| `BUG-247` | `growWordFont`/`shrinkWordFont` tạo run khi đoạn trống và xoá `pendingRunFormat` |
| `BUG-248` | `changeCase` có menu caret thật (5 mục, thêm chế độ `toggle`) + khoá i18n `office.word.caseToggle` |
| `BUG-249` | `.op-rb-launcher` hiện lại trong ribbon thu gọn (20×20, viền token) |
| `BUG-250` | `word-dark-contrast.ts`: `ensureContrast()` nâng màu chữ lên ≥ 4.5:1 trên nền trang tối `#292929`; bỏ `isVeryDarkHex`, tiêu đề dùng `wordParagraphColor()` thay vì `[style.color]` inline |
| `BUG-251` | Mobile giữ cột chữ 816 px và co cả trang bằng `zoom: var(--op-word-fit)`; `syncWordPageFit()` tính hệ số, có fallback `@supports not (zoom)` | 
| `BUG-252` | Scroll shadow (local/scroll) cho ribbon + tabstrip mobile để thấy còn lệnh bị khuất |
| `BUG-253/254` | Gallery style: nền `--op-word-surface`, nhãn 11 px `#605e5c`; caret/stepper/table-grid/ruler tab-type đạt 18–20 px |
| `BUG-255/256` | Thước: vạch `#6b6b6b`, số 11 px `#4b4b4b`, thanh nền trong suốt; `--op-word-ruler-bar` full-width; nút nav-float hạ xuống `top: 24px` |
| `BUG-257/258/259` | Khối override bán kính 2 px cho toàn bộ chrome Word; typography snap 11/12/13 px; spacing snap lưới 2 px (42 chỗ) |
| `TASK-536` | Status bar: badge số cho khả năng truy cập + tooltip; start screen bỏ chuỗi 11 phần mở rộng, thay bằng tooltip i18n; ẩn mục ngôn ngữ trên status bar mobile |
| `TASK-531` | 6 khoá i18n mới × 26 tệp locale; `node scripts/check-i18n-parity.mjs --strict` → 3301 khoá, 0 thiếu |

## 4. Tồn đọng sau đợt này

| Item | Hiện trạng | Ghi chú kỹ thuật |
| :--- | :--- | :--- |
| `probe-007` (Enter sau khi chọn-tất-cả rồi gõ đè) | **Fail** | Sau thao tác thay thế toàn bộ thân tài liệu, `window.getSelection().rangeCount = 0` nên `rememberWordCaretFromDom()` không có mốc; `afterWordDomRender()` không khôi phục được caret và `Enter` rơi vào `.op-word-stage`. Hướng sửa: cho `onWordPageKeydown` xử lý `Enter` không có selection bằng cách tạo đoạn mới ở cuối đoạn cuối, hoặc giữ `wordCaretOffset` bền vững qua render |
| `probe-008` (caret sống sau khoảng lặng) | **Fail** | Cùng gốc với `probe-007` |
| `TASK-530/532/533/534/535/537/538` | Chưa làm | Khối lượng là tính năng/khung QA mới (find highlight, Ionic parity, per-page layout, draw/mailings, fixture `qa-word-context.docx` + phase `p6`, cổng `--fail-on`, audit màu hardcode), không phải lỗi hồi quy |

## 5. Kết luận

- Nhóm **mất dữ liệu khi soạn thảo** (`BUG-240/241/243/244/245/247`) đã hết trên luồng kiểm thử thật: gõ không nhân đôi, không mất chữ, tài liệu trống soạn được ngay.
- Nhóm **bình luận** (`BUG-246`) đã PASS cả 4 bước round-trip.
- Còn **2 điểm caret** (`probe-007/008`) cần một vòng sửa nữa trước khi đóng Sprint 12; Sprint DoD vì vậy **chưa đạt**.
- Chưa commit theo quy tắc dự án #27 (chỉ commit khi có chỉ thị rõ ràng).

---

## 6. Vòng sửa tiếp theo — `2026-11-30` (đợt 2)

### 6.1 Kết quả chạy lại

| Phase | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| `probe` | **12/12 PASS** | Hết `probe-007/008`: Enter tạo đoạn mới, caret sống sau khoảng lặng |
| `p1` | **19/19 PASS** | Hết `p1-009`: Grow Font tăng cỡ chữ thật (28 → 29 px) |
| `persist` | **13/13 PASS** | Hết `persist-013`: bình luận vẫn còn sau khi lưu |
| `verify` | **4/8 PASS** | `verify-008` (bình luận khôi phục) PASS; 4 bước còn lại cần rà lại phép đo |

### 6.2 Gốc lỗi caret đã tìm ra và sửa

1. `afterWordDomRender()` bỏ qua khôi phục caret khi `document.activeElement` là `.op-word-stage` (bản thân stage là `contenteditable`) — nay chỉ bỏ qua khi caret **thật sự** nằm trong `.op-word-p[data-paragraph]`.
2. `rememberWordCaretFromDom()` lấy theo **đầu** range và bỏ qua khi selection chưa thu gọn; nay lấy theo **cuối** range nên gõ đè lên vùng chọn vẫn có mốc caret.
3. `splitWordParagraph()` không cập nhật `wordCaretOffset`/`selectedParagraph`; `paginateBlocks` chỉ giữ đoạn trống cuối khi `selectedParagraph === blocks.length - 1`, nên đoạn mới của Enter bị bỏ và chữ gõ tiếp rơi vào đoạn trước. Nay cập nhật cả hai + thêm `pendingWordCaret` đặt caret sau render.
4. Gõ trong DOM không xoá `wordMultiSelection` còn sót từ `Ctrl+A` → `Enter` bị nhánh multi-selection chặn. Nay `onWordPageInput()` xoá multi-selection.

### 6.3 Grow/Shrink Font (`BUG-247`)

`ensureWordFontSizeApplied()` return sớm khi một run đã có `sizePt` khác cỡ hiện tại — đúng trường hợp tiêu đề Heading; nay luôn áp dụng cỡ mới (idempotent). `p1-009` PASS.

### 6.4 Các bước `verify` còn đỏ — phân tích

`verify-005/006/007` đo `document.querySelector('.op-word-page .op-word-body')`, tức **chỉ trang 1**. Chen Page Break/Blank Page/Layout Break **di chuyển** nội dung sang trang sau nên trang 1 ngắn lại (285 → 105 ký tự) là hành vi đúng. Cần sửa phép đo sang tổng nội dung tất cả các trang (`[...document.querySelectorAll('.op-word-page .op-word-body')]`) rồi chạy lại.

`verify-004` (Shrink Font) đo `font-size` của **phần tử đoạn** (12 px, theo style) trong khi lệnh đổi cỡ **run** → phép đo không thấy thay đổi; cần đo `max(font-size của các span)` như đã làm với Grow Font.

`verify-001` (Change Case) bấm nút chính của split button (áp dụng kiểu kế tiếp) chứ không bấm mũi tên caret để mở menu; cần sửa driver bấm `.op-rb-caret` của `changeCase`.

### 6.5 Hạ tầng QA bổ sung

- `qa-word-full-authoring.mjs`: thêm phase `comments` (4 bước round-trip), phase `dbgdup` (chẩn đoán cấu trúc DOM), sửa bộ lọc `report.steps` để chạy lại một phase không cộng dồn kết quả cũ.
- `qa-word-visual-audit.mjs`: thêm `--fail-on=low|medium|high`, `--baseline=<path>`, `--write-baseline=1` và khối `report.gate`; thoát mã `1` khi có vi phạm mới so với baseline hoặc vượt ngưỡng (TASK-537, phần lõi).

### 6.6 Trạng thái sau đợt 2

`BUG-240`, `BUG-241`, `BUG-242`, `BUG-246`, `BUG-247` đã `Resolved` và có bằng chứng PASS. Các bước `verify` còn đỏ là **phép đo của harness**, không phải lỗi sản phẩm, nhưng phải sửa harness và chạy lại trước khi ký `BUG-243/244/245`. `TASK-535` (fixture ngữ cảnh + `p6`) và phần baseline ảnh của `TASK-537` vẫn mở.

---

## 7. Vòng sửa thứ ba — `2026-11-30` (đợt 3, ký QA)

### 7.1. Ma trận chức năng trên bundle mới nhất

| Phase | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| `probe` | **12/12 PASS** | Đoạn mới, caret sau render, gõ đúng 1 ký tự/lần |
| `comments` | **4/4 PASS** | Round-trip bình luận, tác giả, neo, resolved |
| `p1` | **20/20 PASS** | Soạn thảo, Grow Font 28→29, DOCX copy + PDF text layer |
| `persist` | **13/13 PASS** | Mở lại tệp đã lưu, header/footer/bình luận còn nguyên |
| `verify` | **9/9 PASS** | Thêm `verify-009` Track Changes: editing → suggesting → editing |
| `p6` | **14/14 PASS** | 18 lệnh ngữ cảnh với tiền điều kiện thật (TASK-535) |
| `p2` | **299 bước, 0 failed** | 147 lệnh classic + 102 lệnh single + 50 bước kiểm tra tab |
| `p3` | **65/65 PASS** | Mở/đóng mọi panel qua trigger ribbon |
| `p4` / `p5` | **12/12** / **4/4 PASS** | Shell desktop + mobile 390×844 |
| **Tổng** | **453 bước, 0 failed** | `08_testing/evidence/word-full-qa-report.json` |

`p2` phân loại 18 lệnh phụ thuộc ngữ cảnh là `no-op` **có chủ đích** (clipboard rỗng, chưa chọn chữ, chưa có mục lục/merge, chưa bật mực) và đánh dấu `precondition`; hành vi thật được `p6`/`verify` chứng minh. Không còn bước `fail` nào trong báo cáo.

### 7.2. QA thị giác và gate tự động (TASK-537/538)

| Hạng mục | Kết quả |
| :--- | :--- |
| Surface đo | **117 surface**, **0 `console.error`**, `overflowX = 0` ở mobile |
| Vi phạm | **0 Critical / 0 High / 0 Medium**, còn **135 Low** (mật độ ribbon bám Word) |
| Baseline đo | `08_testing/evidence/visual/baseline.json` — 106 khóa `surface\|rule\|selector` |
| Baseline ảnh | `08_testing/evidence/visual/baseline/` — 12 ảnh ổn định |
| Gate đo | `npm run office:ui:visual` chạy 8 phase + `--phase=summary --fail-on=high`, thoát mã 1 khi có vi phạm mới hoặc ≥ High |
| Gate ảnh | `npm run office:ui:visual:diff` — 12/12 ảnh sai lệch ≤ 3%; đã thử đổi token nền (`#ffffff` → `#e0e0e0`): `shell/tabstrip-1440.png` tăng **7.5%** pixel lệch và gate fail, sau đó hoàn nguyên và PASS lại |

Vi phạm `Low` còn lại chỉ là các nút mật độ cao bám đúng Word (stepper 20×12 px, hàng Arrange 18 px, nút single-line 19 px) — đã ghi trong baseline, không chặn DoD.

### 7.3. Sửa CSS/theme trong đợt 3 (TASK-538)

- Dark: `--op-word-accent` `#479ef5` → `#4fa8f7` (hết 4.5:1 sát ngưỡng), `--op-word-muted` áp cho `op-rb-style-sub`/note/hint, `op-empty`/comment date dùng `--op-word-text`, badge `#0f548c`.
- Sharp theme: start emblem, comment badge, ribbon card, comments rail về 2 px; status button 2 px.
- Mật độ: tab/file-tab 10 px, ruler tab-type 20 px, color swatch 20 px (mobile 40 px), style card gap 2 px, tabstrip action `gap: 4px`.
- Mobile touch: toàn bộ `op-rb-compact`, split/caret và bullet/numbering về **≥ 40×40**; font row `gap: 4px`; comment filter 40 px.

### 7.4. Fixture và harness (TASK-535)

- `web/samples/qa-word-context.docx` sinh bằng `make-word-context-fixture.mts`: mục lục, thư mục tài liệu, chỉ mục, 3 bình luận (1 resolved), 2 nét mực, 1 bảng.
- `web/samples/qa-mailmerge.csv`: 3 người nhận.
- Phase `p6` (14 check) phủ 18 lệnh ngữ cảnh; `Browser.grantPermissions` cấp clipboard để kiểm tra copy/paste thật.

### 7.5. Kết luận

Toàn bộ `BUG-243/244/245/248/249/250…260` và `TASK-534/535/536/537/538` đã `Resolved`/`Done`. Sprint DoD phần Word: **0 item `Critical`/`High` tồn đọng**; các item Excel/PowerPoint/PDF và task ngoài Word vẫn giữ nguyên trạng thái.
