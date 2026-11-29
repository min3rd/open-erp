# BUG-239: Vỏ panel phải + lớp phủ + bố cục editor (Word) — reserve lệch chiều rộng panel, ESC/click ngoài không đóng, mobile tràn, state drawer rơi khỏi URL, z-index rải rác

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-239` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UI + hành vi) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (Developer — 2026-11-29; QA evidence đã gắn, chờ QA Agent ký `Done`) |
| **Phụ thuộc** | [BUG-238](./BUG-238_word_ribbon_tabs_layout_and_command_parity.md), [TASK-525](./TASK-525_word_shell_titlebar_search_file_erp_and_settings.md), [TASK-534](./TASK-534_word_draw_design_mailings_depth_and_insert_overflow.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | Chủ dự án (yêu cầu trực tiếp `2026-11-29`: "xử lý nốt các lỗi tồn đọng, hoàn thiện layout tổng thể của word đi từ editor đến cách bố trí các panel, modal") |
| **Bằng chứng** | `08_testing/evidence/word-panels-modals-report.json`, `word-panels-dock-1440.png`, `word-panels-overlay-1024.png`, `word-panels-mobile-390x844.png`, `word-mailmerge-wizard.png`; gate mới `plugins/office-webapp/web/scripts/qa-word-panels-modals.mjs` |

## 1. Mô tả lỗi & Tác động

Sau khi ribbon 10 tab hoàn tất ở `BUG-238`, khảo sát trực tiếp **50 panel phải** và các lớp phủ (popover, menu, toast, backstage, present) trên bundle thật cho thấy vỏ shell bị **lệch giữa phần dự trữ và phần vẽ**: canvas dự trữ một chiều rộng cứng, còn panel vẽ theo chiều rộng riêng, và mỗi panel lại tự đóng/mở theo một danh sách tay khác nhau. Hệ quả là panel đè lên trang, hở khoảng trống, không đóng được bằng ESC/click ngoài, không lên URL và xếp lớp sai thứ tự.

| # | Loại | Lỗi xác nhận (đo trên bundle) | Bằng chứng trước khi sửa |
| :-- | :-- | :-- | :-- |
| 1 | Giao diện | Canvas dự trữ **cứng 344 px** trong khi panel thật hẹp/rộng hơn: Cài đặt 321 px → hở **31 px**, Thông tin 320 px → hở **32 px**, ERP/Chia sẻ 560 px → panel **phủ lên trang 208 px** | `padding-right 344` vs `panel.width` |
| 2 | Giao diện | Panel Bình luận nằm trong lề (`right: 12px`, rộng 320 px) nhưng reserve chỉ 320 px → hở **20 px** | `panel.left − stage.right` |
| 3 | Hành vi | **ESC không đóng** panel phải: chỉ đóng popover/menu, panel vẫn nguyên và `?drawer=` vẫn còn | `keydown Escape` → panel còn |
| 4 | Hành vi | Dưới ngưỡng dock (1180 px) panel trôi **không có scrim**, bấm ra ngoài không đóng, không có cách đóng ngoài nút X | 1024×800: `document.querySelector('.op-panel-scrim') === null` |
| 5 | Giao diện | Mobile 390×844: panel Cài đặt chỉ rộng **321 px** và lệch `x=69` (do `width` cứng của panel thắng rule mobile) | `panel.width 321` tại `innerWidth 390` |
| 6 | Chức năng | `?drawer=clipboardPane` bị **xoá khỏi URL** (không nằm trong danh sách `urlDrawers()`), `?drawer=stylesPane` **không mở** dù URL được giữ | `syncUrlState` → `drawer null` |
| 7 | Kiến trúc | **Ba danh sách panel** tự bảo trì và lệch nhau: map handler **48**, mảng `urlDrawers()` **47**, danh sách template **24** → panel mở được nhưng không lên URL, hoặc ngược lại | đếm phần tử 3 nguồn |
| 8 | Kiến trúc | `closeRightWordPanels('wordSettings')` dùng **khoá cũ** (id đúng là `settings`) → mở Cài đặt không đóng panel khác | grep `'wordSettings'` |
| 9 | Giao diện | **z-index rải rác** giữa 55/60/70/80/90/100, không có token: toast (60) nằm **dưới** popover (90) nên thông báo bị che | `getComputedStyle(...).zIndex` |
| 10 | Giao diện | Popover **không có `max-height`/scroll**, kẹp bằng hằng số cứng 340/370 → popover dài (font, màu, kiểu) tràn ra ngoài viewport ở cửa sổ thấp | `popover.bottom > innerHeight` |
| 11 | Kỹ thuật | CSS chết và trùng lặp: `.op-word-nav{width:340px!important}` cạnh reserve 280 px, các lớp reserve trùng nhau | grep `340px!important` |

Ghi chú: ghi nhận trước đó "rail bình luận không có header/nút đóng" là **dương tính giả** (detector chỉ tìm `.op-info-head`, thực tế rail dùng `.op-comments-rail-head` có tiêu đề/lọc/điều hướng/đóng) — **không** đưa vào phạm vi sửa.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts`
  - `urlDrawers()` dựng **mảng tay** 47 phần tử, tách rời khỏi template và khỏi map đóng/mở → 3 nguồn sự thật.
  - `hasRightWordPanel()` / reserve đọc hằng số, không đọc chiều rộng panel thật.
  - `onKeydown()` chỉ xử lý ESC cho popover/menu.
  - `onDocumentPointerDown()` không có nhánh đóng panel trôi.
  - `syncUrlState()` bỏ qua các panel không có trong mảng tay (`clipboardPane`).
  - `closeRightWordPanels()` gọi khoá `'wordSettings'` (không tồn tại trong registry).
- `plugins/office-webapp/web/src/app/office-webapp.component.html`
  - Không có thuộc tính đánh dấu panel đang mở trên `<main>` → CSS không thể suy ra reserve; không có scrim.
  - Panel mail merge là **một form phẳng** 8 khối, không có bước, không lên URL.
- `plugins/office-webapp/web/src/styles.css`
  - Reserve viết cứng 344 px; mỗi panel tự khai `width` riêng; `z-index` là số trần rải rác; `.op-popover` không có `max-height`.

## 3. Các bước tái hiện

1. `npm run office:ui:build`, `node plugins/office-webapp/web/scripts/serve-qa.mjs 4412`, mở `http://127.0.0.1:4412/index.html`, nạp `plugins/office-webapp/web/samples/sample.docx`.
2. Mở Cài đặt (bánh răng) → đo `main.paddingRight` (**344**) và `panel.width` (**321**) → hở 31 px; mở ERP → panel 560 px đè lên trang 208 px.
3. Nhấn `Escape` → panel vẫn mở, `?drawer=settings` vẫn còn.
4. Thu cửa sổ về 1024×800 → mở Cài đặt: không có `.op-panel-scrim`, bấm ra ngoài canvas không đóng.
5. Emulate 390×844 → panel Cài đặt rộng **321 px** tại `x=69`.
6. `history.replaceState('/?drawer=clipboardPane')` + `popstate` → URL bị xoá; `?drawer=stylesPane` → không panel nào mở.
7. Mở popover chọn font ở cửa sổ 1440×600 → đáy popover vượt `innerHeight`; toast hiển thị dưới popover.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Trước | Sau |
| :--- | :--- | :--- |
| Nguồn sự thật panel | 3 danh sách tay (48/47/24) | **1 registry** `core/office/word-panels.ts` (50 panel: id, width, inset, url) |
| Reserve canvas | cứng 344 px | `--op-word-panel-w` **bind từ TS** = `width + inset`, padding = reserve **+ 8 px** gutter |
| Khe canvas ↔ panel | −208…+32 px tuỳ panel | **đúng 8 px** ở **46/46 panel** URL |
| Bình luận (rail trong lề) | hở 20 px | `width 320 + inset 12` → reserve 332, khe **8 px** |
| ESC | không đóng | đóng panel, xoá `?drawer=`, trả focus về nút mở |
| Dưới 1180 px | không scrim, không click-ngoài | `.op-panel-scrim` (z 15) dưới panel (z 20); click scrim đóng + xoá URL |
| Mobile 390×844 | panel 321 px tại x=69 | panel **390 px**, `scrollWidth 390`, touch target ≥ **40 px** |
| URL drawer | 47 mục, rơi `clipboardPane`, hỏng `stylesPane` | **46 panel `url:true`** round-trip đúng; 4 panel phụ thuộc vùng chọn (`insertTable`, `arrange`, `splitCells`, `formatPicture`) **cố ý** không lên URL |
| Đóng panel khác | khoá `wordSettings` sai | vòng lặp theo registry, 1 panel mở tại một thời điểm |
| z-index | 55/60/70/80/90/100 rời rạc | **thang token** `--op-z-*`: scrim 15, panel 20, nav 22, mini-toolbar 55, context 60, ribbon-overlay 65, backstage 70, menu 80, popover 90, toast 95, present 100 |
| Popover | tràn viewport | `max-height: calc(100vh - 16px)` + `overflow-y:auto`, `keepPopoverInViewport()` sau khi đặt vị trí |
| Trộn thư | form phẳng | **wizard 4 bước** + `?mergeStep=` round-trip |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Một registry duy nhất (`WORD_RIGHT_PANELS`) là nguồn cho đóng/mở, reserve và `?drawer=`; không còn danh sách tay thứ hai.
- **AC-2**: Với mọi panel `url:true`, khi mở: panel dock sát mép phải, canvas dự trữ đúng `width + inset`, **khe 8 px**, `--op-word-panel-w` = reserve.
- **AC-3**: `Escape` đóng panel đang mở và xoá `?drawer=`; focus quay về phần tử đã mở panel.
- **AC-4**: Dưới 1180 px: panel trôi có scrim nằm **dưới** panel; click scrim đóng panel; mobile 390 px panel rộng 100 %, không tràn ngang, touch target ≥ 40 px.
- **AC-5**: `?drawer=` round-trip cho **100 %** panel `url:true`; panel phụ thuộc vùng chọn không xuất hiện trong URL.
- **AC-6**: Mọi lớp phủ dùng token `--op-z-*`, thang tăng đơn điệu, `toast > popover`; popover luôn nằm trong viewport và cuộn được.
- **AC-7**: Trộn thư chạy đủ 4 bước bằng nút Trước/Tiếp, bước hiện tại lên `?mergeStep=`, không lộ raw key i18n.
- **AC-8**: `office:ui:build` PASS, `office:test` **578/578**, `i18n:check:strict` 100 %, `qa-ribbon-audit.mjs` OK, `qa-word-panels-modals.mjs` PASS, `qa-word-web-365-parity.mjs` exit 0.

## 6. Ghi nhận xử lý (Developer — 2026-11-29)

- **Registry `core/office/word-panels.ts`**: 50 panel `{ id, width, inset?, url }`; `wordPanelWidth()` / `wordPanelReserve()`; `comments` khai `inset: 12` cho rail nằm trong lề; 4 panel phụ thuộc vùng chọn khai `url:false`.
- **Một map handler** `wordPanelHandles` (50 khoá) + `urlDrawers()` **suy ra** từ registry; `hasRightWordPanel()`, `activePanelId()`, `rightPanelWidth()` tính từ registry; `closeRightWordPanels()` lặp trên map (hết khoá `wordSettings`).
- **Reserve một chiều**: `<main [style.--op-word-panel-w]>` bind `rightPanelWidth() + 'px'`; CSS `padding-right: calc(var(--op-word-panel-w, 344px) + 8px)` → hết bảng `[data-panel='…']{--op-word-panel-w}` trùng lặp.
- **Đóng bằng bàn phím/chuột**: `onKeydown` ESC ưu tiên panel; `closeActiveWordPanel()` xoá mọi handle, ghi `panelFocusReturn` và trả focus; `onDocumentPointerDown` đóng panel trôi khi bấm ngoài.
- **Lớp phủ**: `.op-panel-scrim` + `compactShell` (resize cập nhật) + `z-index` theo token; mobile ép `width:100% !important` cho mọi panel, header panel sticky.
- **Popover**: `max-height: calc(100vh - 16px)` + `overflow-y:auto`; `keepPopoverInViewport()` hiệu chỉnh sau `positionPopover` thay cho hằng số 340/370.
- **Trộn thư**: `mergeStep` signal + `mergeSteps` (4 bước) + `mergeStepNext()/mergeStepPrev()` + `?mergeStep=`; mỗi bước là một khối `@if (mergeStep() === n)` trên đúng dữ liệu cũ, thêm gợi ý `office.mailMerge.noData` khi chưa chọn nguồn.
- **i18n**: thêm `office.rb.group.drawSelect`, `office.mailMerge.step.{start,recipients,fields,preview}`, `office.mailMerge.back`, `office.mailMerge.forward` cho 13 locale × 3 bản nguồn (`src/frontend/web/public/i18n`, `src/frontend/mobile/public/i18n`, `plugins/office-webapp/web/src/i18n`); bản runtime trong `META-INF/resources/i18n` do build sinh ra.
- **Gate mới `qa-word-panels-modals.mjs`**: đọc registry bằng regex (không thể lệch), mở lần lượt 50 panel, khẳng định chiều rộng/reserve/khe 8 px/flush/`data-panel`/CSS var/nút đóng/URL, ESC, scrim 1024, mobile 390, thang z-index, popover trong viewport, wizard Trộn thư, và 3 nhóm tab Vẽ + 3 nhóm tab Thiết kế.

## 7. Kiểm chứng (QA evidence — 2026-11-29)

| Gate | Kết quả |
| :--- | :--- |
| `npm run office:ui:build` | PASS (chỉ còn cảnh báo bundle budget có sẵn) |
| `npm run office:test` | **578 passed, 0 failed** |
| `npm run i18n:check:strict` | web & mobile **0 missing / 0 extra** (13/13 locale 100 %) |
| `node plugins/office-webapp/web/scripts/qa-ribbon-audit.mjs` | **OK** — `controls 35`, `popoverControls 31`, `actionControls 5`, `items 261`, `commands 252`, `labelKeys 122`, `uncapturedGroups 0`, `failures []` |
| `node plugins/office-webapp/web/scripts/qa-word-panels-modals.mjs` | **PASS** — 50 panel đăng ký, 46 panel URL: đúng chiều rộng, reserve + 8 px, khe **8 px**, flush, CSS var, `data-panel`, nút đóng, URL round-trip; 4 panel vùng chọn không lên URL |
| ↳ overlay 1024×800 | `hasScrim true`, `scrimZ 15 < panelZ 20`, click scrim đóng + `drawer null` |
| ↳ ESC | `drawer comments` → `null`, `activeId null`, panel ẩn |
| ↳ mobile 390×844 | `panelW 390 = viewport`, `scrollWidth 390`, `hasScrim true`, `minButtonH 40` |
| ↳ z-index | `15,20,22,55,60,65,70,80,90,95,100` — đơn điệu, `toast 95 > popover 90` |
| ↳ popover | `top 143 / bottom 245` trong `vh 900`, `overflowY auto` |
| ↳ Trộn thư | 4 bước, `mergeStep` URL `2 → 3 → 4`, nút Tiếp `disabled` ở bước 4, không raw key |
| `node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs` | exit **0** — `labelClip 0`, `bad []`, 10 tab × {classic **104 px**, single **44 px**} `clip:false`, `exclusivePanelCheck strictlyOne`, `ribbonOverflowCheck overflow 0`, `pageErrors []`, `consoleErrors []` |
| Screenshot | `word-panels-dock-1440.png`, `word-panels-overlay-1024.png`, `word-panels-mobile-390x844.png`, `word-mailmerge-wizard.png` |

QA Agent cần đối chiếu 4 ảnh trên với Word 365 web rồi ký `Done`.

## 8. Tồn đọng đã biết (ngoài phạm vi đã duyệt)

- Drawer **stacked** (mở panel thứ hai chồng lên panel thứ nhất như Word) chưa làm: hiện panel phải vẫn **loại trừ lẫn nhau** (1 panel mở).
- Panel trôi dưới 1180 px chưa hỗ trợ **resize bằng chuột** (Word web cho kéo mép).
- Registry chưa mô tả **thứ tự ưu tiên** khi hai panel cùng được yêu cầu qua API (chỉ xử lý qua URL/click).
