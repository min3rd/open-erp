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
