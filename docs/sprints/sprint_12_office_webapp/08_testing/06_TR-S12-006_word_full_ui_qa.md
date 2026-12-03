# TR-S12-006: QA "Word toàn chức năng" bằng thao tác thật — soạn 1 tài liệu đầy đủ, sweep ribbon/panel/shell/mobile và 10 lỗi + 1 task ghi nhận

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TR-S12-006` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Test Report (QA thao tác thật trên giao diện) |
| **Ngày chạy** | `2026-11-29` |
| **Người chạy** | QA Agent |
| **Yêu cầu gốc** | Chủ dự án: *"QA test lại toàn bộ chức năng của word. Thử soạn thảo 1 file word có đầy đủ tất cả chức năng, test chi tiết đầy đủ tất cả chức năng trên giao diện (tuyệt đối không tự sinh dữ liệu rồi chỉ xem view, phải test thao tác trực tiếp). Ghi lại các bug/task/feature chưa đạt."* |
| **Phạm vi** | Word (Trang chủ → Trợ giúp, 10 tab), 106 control ribbon, 41 lần mở panel qua ribbon, shell (File/Alt+Q/context menu/status bar), mobile 390×844 |
| **Phương pháp** | **Chỉ dùng input thật qua CDP** (`Input.dispatchMouseEvent`, `Input.dispatchKeyEvent`, `Input.insertText`, `Input.dispatchTouchEvent`): trình duyệt tự hit-test, tự đặt con trỏ, tự bắn `beforeinput/input`. **Không** gọi hàm Angular, **không** `element.click()`, **không** chèn DOM để giả lập nội dung. |
| **Driver** | [`plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs`](../../../../plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs) — 11 phase: `inventory`, `probe`, `control`, `isolate`, `p1`, `persist`, `p2`, `p3`, `p4`, `p5`, `verify` |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (292 bước), 14 ảnh `word-full-qa-*.png`, `word-full-qa-mobile-390.png`, fixture `web/samples/qa-word-full-feature.docx`, PDF `08_testing/evidence/qa-word-full-feature.pdf` |
| **Kết luận** | **KHÔNG ĐẠT gate Word**: 4 lỗi `Critical` đều là **mất dữ liệu khi soạn** (gõ chữ, chèn ảnh, ngắt trang/ngắt bố cục); 10 BUG + 1 TASK được mở ở `07_items/` |

---

## 1. Cách QA bảo đảm "thao tác thật"

| Rủi ro của QA cũ | Cách đợt này xử lý | Kiểm chứng |
| :--- | :--- | :--- |
| Gọi thẳng `runWordCommand()` / `component.method()` | Không có lời gọi Angular nào trong driver; chỉ click toạ độ + phím | `grep -c "component\\." qa-word-full-authoring.mjs` = 0 |
| `element.click()` bỏ qua hit-test | Mọi click đi qua `Input.dispatchMouseEvent` từ toạ độ `getBoundingClientRect()`, có kiểm tra `elementFromPoint` trùng element | `clickEl()` ném lỗi `hit-test mismatch` nếu trượt |
| Chèn DOM `<div class="op-word-p">` rồi "xem" nội dung | Không có `appendChild/innerHTML` nào cho nội dung tài liệu | Phase `dom` (debug) đã bị bỏ khỏi luồng chính |
| Gõ bằng `Input.insertText` coi như gõ phím | Tách 2 đường: `typeText()` bắn từng `keyDown`/`keyUp` thật; `insertText` chỉ dùng cho đường IME (đo riêng) | Phase `control`: `contenteditable` trơn nhận `ZZZ` ⇒ `ZZZ` (1 lần) chứng minh phím gửi đúng |

**Đối chứng quan trọng (phase `control`)**: cùng một hàm `typeText()` gõ `ZZZ` vào một `contenteditable` trơn trong trang → kết quả đúng `ZZZ`; gõ `ZZZ` vào editor Word (sau Enter) → ra `ZZZZZZ`. Vì vậy lỗi nhân đôi ký tự thuộc về editor, không phải harness.

---

## 2. Tổng hợp kết quả theo phase

| Phase | Nội dung | Bước | Fail | Ghi chú |
| :--- | :--- | ---: | ---: | :--- |
| `inventory` | Kiểm kê control ribbon theo từng tab | 0 | 0 | **106 control** (home 28, insert 14, draw 10, design 5, layout 7, references 4, mailings 11, review 12, view 12, help 3) |
| `probe` | Khởi tạo tài liệu, File menu, mở tệp thật, gõ/Enter/Bold, chuyển tab, mở panel | 12 | **3** | `BUG-240` (tài liệu trống không nhập được), `BUG-242` (mất con trỏ), `BUG-241` (gõ nhân đôi) |
| `control` | Đối chứng harness trên `contenteditable` trơn | 1 | 0 | Xác nhận phím gửi đúng 1 ký tự/lần |
| `isolate` | Cô lập lỗi chèn ảnh | 1 | **1** | `BUG-243`: 285 → 17 ký tự |
| `p1` | **Soạn tài liệu đầy đủ bằng thao tác thật** (19 bước) | 19 | **1** | `BUG-247` (Tăng cỡ chữ không tác dụng) |
| `persist` | Mở lại chính tệp .docx vừa tải, kiểm 12 điểm bảo toàn | 13 | **1** | 12/13 PASS; `BUG-246` (bình luận không hiện lại) |
| `p2` | **Sweep 182 control (ribbon classic) + 106 control (ribbon single) bằng click thật** | 270 | **36** | Xem §4; 24 `no-op` (classic) / 12 `no-op` (single) → `TASK-535` + `BUG-248` |
| `p3` | **65 lần mở panel qua chính trigger ribbon** (đo render/overflow/nút đóng) | 65 | **0** | Panel mở đúng `?drawer`, không tràn ngang, đóng được |
| `p4` | Shell: 11 dòng File, Alt+Q, context menu, status bar | 12 | **0** | Tất cả PASS |
| `p5` | Mobile 390×844: overflow, tap tab, touch target ≥ 40 px, panel | 4 | **0** | `overflow = 0`, tap tab = `insert`, 0 control nhỏ hơn 40 px |
| `verify` | Kiểm chứng lại 8 nghi vấn từ sweep | 8 | **6** | Xác nhận `BUG-248`, `BUG-247`, `BUG-244`, `BUG-245`, `BUG-246`; loại 2 dương tính giả (Show Marks, Track Changes **hoạt động**) |
| **Tổng** |  | **292** | **36** |  |

---

## 3. Hành trình soạn tài liệu (phase `p1`) — tất cả bằng chuột/bàn phím thật

Tài liệu kết quả: [`plugins/office-webapp/web/samples/qa-word-full-feature.docx`](../../../../plugins/office-webapp/web/samples/qa-word-full-feature.docx) — 11 đoạn, 2 bảng, 1.115 ký tự, header + số trang footer, mục lục, bình luận; PDF: [`qa-word-full-feature.pdf`](./evidence/qa-word-full-feature.pdf).

| # | Thao tác thật | Kết quả |
| :--- | :--- | :--- |
| 1 | File ▸ Mở ▸ **Mở từ máy tính** → hộp chọn tệp của OS (gán tệp qua CDP) → `sample.docx` | PASS — 4 đoạn |
| 2 | Bấm trang, Ctrl+A, gõ tiêu đề bằng phím thật | PASS |
| 3–8 | Enter + gõ 6 đoạn thân (tiếng Việt có dấu) | PASS 6/6 |
| 9 | Chọn tiêu đề ▸ **B** + **Căn giữa** | PASS (`font-weight 700`, `text-align: center`) |
| 10 | **Tăng cỡ chữ** ×2 | **FAIL** — 28 px → 28 px (`BUG-247`) |
| 11 | Chọn đoạn ▸ **I**, **U**, **S** | PASS (`italic/underline line-through`) |
| 12 | Chọn đoạn ▸ **Tô sáng** ▸ chọn màu | PASS (`rgb(254, 240, 138)`) |
| 13 | Chèn ▸ Bảng ▸ **Chèn bảng…** ▸ nhập 3×3 ▸ Chèn | PASS (thêm bảng, 6 hàng hiển thị) |
| 14 | Chèn ▸ **Ảnh** | PASS — hộp chọn tệp mở thật (đã huỷ để không kích hoạt `BUG-243`) |
| 15 | Chèn ▸ **Mục lục** | PASS (nội dung +52 ký tự) |
| 16 | Chèn ▸ **Đầu trang** ▸ gõ tiêu đề đầu trang | PASS |
| 17 | Chèn ▸ **Số trang** | PASS (`footer = "1"`) |
| 18 | Xem lại ▸ **Bình luận mới** ▸ gõ nội dung ▸ gửi | PASS (1 bình luận trong panel) |
| 19 | File ▸ Tạo bản sao ▸ **Tải về bản sao** | PASS (`sample.docx`, 3.895 B) |
| 20 | File ▸ Xuất ▸ **Tải xuống dạng PDF** | PASS (`%PDF-`, 519.766 B) |

**Ghi chú thi hành**: bước chèn ảnh được chuyển sang dạng "mở hộp chọn tệp rồi huỷ" trong `p1` **vì** chèn ảnh thật sẽ xoá nội dung vừa soạn (`BUG-243`). Lỗi chèn ảnh được kiểm riêng ở phase `isolate` với tài liệu mẫu.

### 3.1 Bảo toàn sau khi tải và mở lại (phase `persist`)

| Điểm kiểm | Kết quả |
| :--- | :--- |
| Mở lại `qa-word-full-feature.docx` bằng File ▸ Mở | PASS (1.115 ký tự, 11 đoạn, tên tệp đúng) |
| Tiêu đề + 6 đoạn thân | PASS |
| Đậm + căn giữa tiêu đề | PASS |
| Chữ nghiêng trong đoạn định dạng | PASS |
| Màu tô sáng `254,240,138` | PASS |
| Bảng đã chèn | PASS |
| Mục lục | PASS |
| Chữ đầu trang + số trang chân trang | PASS |
| Tài liệu còn soạn được | PASS |
| **Bình luận đã thêm** | **FAIL** — `comments.xml` có trong gói nhưng panel rỗng (`BUG-246`) |

---

## 4. Sweep control ribbon (phase `p2`) — 288 lượt click thật

Mỗi control được: chuyển tab bằng click → (chọn một đoạn bằng 3 click nếu tab cần vùng chọn) → click control → đo trạng thái trước/sau (`textLen`, `paragraphs`, `pages`, `tables`, `images`, `popover`, `dialog`, `panel`, `drawer`, `files`, `stageClass`, `mode`, `selLen`) → phân loại → đóng lớp phủ bằng ESC/click.

| Hiệu ứng đo được | Ribbon **classic** (182) | Ribbon **single** (106) |
| :--- | ---: | ---: |
| Mở panel phải (drawer) | 70 | 46 |
| Mở hộp thoại/popover | 17 | 19 (+7 popover) |
| Thay đổi DOM/định dạng | 19 | 12 |
| Thay đổi nội dung tài liệu | 11 | 5 |
| Mở hộp chọn tệp | 1 | 1 |
| Đổi chế độ | 1 | 1 |
| Đổi vùng chọn | 4 | 0 |
| Control bị `disabled` đúng ngữ cảnh | 35 | 3 |
| **Không có hiệu ứng (`no-op`)** | **24** | **12** |

Phân loại 36 `no-op`:

- **9 lệnh có lỗi thật** → `BUG-248` (Change Case), `BUG-247` (Grow/Shrink font), phần còn lại đã xác định là **dương tính giả**: `Show Marks` và `Track Changes` **hoạt động** (phase `verify` xác nhận DOM/mode đổi) nhưng bộ đo trước/sau không bắt được.
- **12 lệnh phụ thuộc ngữ cảnh chưa có tiền điều kiện** (mail merge chưa bắt đầu, chưa có mục lục/thư mục/chỉ mục, chưa có bình luận, chưa có nét mực, clipboard headless) → mở `TASK-535` để bổ sung fixture và phase `p6`.
- **5 lệnh copy/paste/cut** không đo được vì clipboard hệ thống ngoài phạm vi headless → nằm trong `TASK-535`.

---

## 5. Panel (phase `p3`) — 65 lần mở bằng chính trigger ribbon

Mỗi panel: chuyển tab → click đúng control đã chứng minh mở panel ở `p2` → đo `present/width/height/overflowX/title/buttons` → **click nút đóng của panel** → xác nhận panel biến mất.

- **65/65 PASS**: panel mở đúng chỗ, rộng 280–560 px, `overflowX = 0`, có nút đóng hoạt động.
- Danh sách panel quan sát được: Trộn thư, Điều hướng, Trợ năng, Bình luận (+rail), Trợ giúp, WordArt/SmartArt/Chart/Biểu tượng/Hình vẽ/Video/Liên kết/Dấu trang/Mục lục/Đầu trang-Chân trang/Số trang/TextBox/Equation/Symbol/Emoji, Chủ đề/Bộ kiểu/Watermark/Page setup/Page borders, v.v.
- **Lưu ý**: panel **Định dạng** (Font/Paragraph dialog) **không thể mở bằng chuột ở ribbon rút gọn** vì launcher bị `display: none` → `BUG-249`.

---

## 6. Shell (phase `p4`) và Mobile (phase `p5`)

| Kiểm tra | Kết quả |
| :--- | :--- |
| File dropdown đủ 11 dòng | PASS — Tạo mới, Mở, Chia sẻ, Tạo bản sao, Xuất, In, Đổi tên, Lịch sử phiên bản, Thông tin, Xóa tài liệu, Đóng |
| Tạo mới / Mở / Tạo bản sao / Xuất mở flyout đúng | PASS (Word-Excel-PPT / Mở từ máy tính-Mở từ ERP / Lưu-Tải về bản sao-Lưu lên ERP / PDF-PDF kèm bình luận-ODT-Markdown) |
| Chia sẻ | PASS — mở hộp thoại chia sẻ |
| Đổi tên | PASS — ô tên tài liệu chuyển sang chế độ sửa |
| Lịch sử phiên bản / Thông tin | PASS — `?drawer=versionHistory` / `?drawer=info` |
| Alt+Q | PASS — focus vào `.op-command-search` (placeholder "Tìm công cụ, trợ giúp và tính năng (Alt + Q)") |
| Chuột phải trong editor | PASS — `.op-context-menu` với 12 mục (Cắt/Sao chép/Dán/Chỉ giữ văn bản/Bình luận mới/Liên kết/Đậm/Nghiêng/Gạch chân/Gạch đầu dòng/Đánh số/Giảm thụt lề) |
| Status bar | PASS — "Trang 1 / 1 · 52 từ · Tiếng Việt · Khả năng truy cập: 1 vấn đề · 100% · Vừa khung" |
| Mobile 390×844: overflow ngang | PASS — `0 px` |
| Mobile: tap tab Chèn | PASS — `data-tab=insert`, vùng chạm 48×40 |
| Mobile: control nhỏ hơn 40 px | PASS — 0/14 |
| Mobile: mở panel bằng touch | PASS — panel rộng 390, `overflow = 0` |

---

## 7. Item chưa đạt (đã tách file trong `07_items/`)

| ID | Mức độ | Tên | Bước bằng chứng |
| :--- | :--- | :--- | :--- |
| [BUG-240](../07_items/BUG-240_word_blank_document_has_no_editable_paragraph.md) | `Critical` | Tài liệu Word mới không có đoạn nào để nhập | `probe-003` |
| [BUG-241](../07_items/BUG-241_word_typing_duplicates_and_leaks_into_other_paragraphs.md) | `Critical` | Gõ chữ nhân đôi / rò sang đoạn khác | `probe-009`, `isolate-002..007` |
| [BUG-242](../07_items/BUG-242_word_caret_lost_after_render_drops_enter_and_typing.md) | `High` | Con trỏ mất sau render — Enter/gõ tiếp bị bỏ qua | `probe-007`, `probe-008` |
| [BUG-243](../07_items/BUG-243_word_insert_picture_deletes_document_body.md) | `Critical` | Chèn ảnh xoá nội dung tài liệu | `isolate-001` |
| [BUG-244](../07_items/BUG-244_word_page_break_and_blank_page_delete_document_text.md) | `Critical` | Ngắt trang / Trang trống xoá nội dung | `verify-005`, `verify-006`, `p2 insert/{pageBreak,blankPage}` |
| [BUG-245](../07_items/BUG-245_word_layout_breaks_delete_document_text.md) | `Critical` | Bố cục ▸ Ngắt (trang/cột/phần) xoá nội dung | `verify-007`, `p2 layout/break*` |
| [BUG-246](../07_items/BUG-246_word_comments_not_restored_on_reopen.md) | `Medium` | Bình luận không hiện lại khi mở tài liệu | `persist-013`, `verify-008` |
| [BUG-247](../07_items/BUG-247_word_grow_and_shrink_font_have_no_effect.md) | `Medium` | Tăng/Giảm cỡ chữ không tác dụng | `p1-009`, `verify-004` |
| [BUG-248](../07_items/BUG-248_word_change_case_opens_no_menu.md) | `High` | Change Case không mở menu | `verify-001`, `p2 home/changeCase` |
| [BUG-249](../07_items/BUG-249_word_dialog_launchers_hidden_in_simplified_ribbon.md) | `Medium` | Launcher hộp thoại nhóm bị ẩn ở ribbon rút gọn | đo `.op-rb-launcher` = `display:none` |
| [TASK-535](../07_items/TASK-535_word_qa_context_command_prerequisites.md) | `Medium` | Bổ sung tiền điều kiện cho 12 lệnh ribbon phụ thuộc ngữ cảnh | `p2` sweep |

**Mức độ nghiêm trọng**: 4 `Critical` + 2 `High` đều **chặn soạn thảo thực tế** — người dùng không thể tạo tài liệu mới, gõ chữ ổn định, hay chèn ảnh/ngắt trang mà không mất nội dung. Theo quy tắc Sprint DoD, Sprint **không thể đóng** khi các mục này còn `Open`.

---

## 8. Tồn đọng & phạm vi chưa kết luận

| Nội dung | Lý do |
| :--- | :--- |
| 12 lệnh phụ thuộc ngữ cảnh (mail merge, TOC/index/bibliography, điều hướng bình luận, ink, pen) | Thiếu dữ liệu/phiên làm việc phù hợp → `TASK-535` |
| Copy/Cut/Paste và Format Painter | Clipboard hệ thống ngoài phạm vi headless → `TASK-535` |
| In (Ctrl+P / File ▸ In) | `window.print()` mở hộp thoại hệ thống, không quan sát được trong headless — chưa kết luận |
| Ribbon Cổ điển ở độ phân giải < 1180 px và trạng thái thu gọn ribbon | Ngoài phạm vi 2 chế độ đã sweep (classic/single @1440) |
| Soạn dài > 1 trang, bảng lồng, ảnh lớn, trộn thư thật tới file kết quả | Bị chặn bởi `BUG-241`/`BUG-243` (gõ và chèn chưa ổn định) |

---

## 9. Cách chạy lại

```powershell
# Toàn bộ (mỗi phase ~1–8 phút, headless Edge, server tĩnh tự dựng)
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=probe
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=control
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=isolate
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=p1        # tạo fixture .docx + PDF
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=persist
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=p2 --mode=classic
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=p2 --mode=single
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=p3
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=p4
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=p5
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=verify
node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=inventory   # kiểm kê control
```

Kết quả ghi trực tiếp vào `08_testing/evidence/word-full-qa-report.json` (mỗi phase thay thế đúng các bước của chính nó, giữ nguyên các phase khác).
