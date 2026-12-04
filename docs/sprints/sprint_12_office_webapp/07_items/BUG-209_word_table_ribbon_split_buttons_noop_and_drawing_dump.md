# BUG-209: 5 nút split-button trên tab Bảng bị vô hiệu khi bấm nút chính; nút Vẽ (`Drawing`/`Draw`) đẩy nhầm về tab Trang chủ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-209` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md), [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [word-audit-1280-table-light.png](../08_testing/evidence/word-audit-1280-table-light.png), [word-365-gap-audit-report.json](../08_testing/evidence/word-365-gap-audit-report.json), [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Kiểm thử trực tiếp trên trình duyệt cho thấy 3 nhóm lệnh trên Ribbon và `Alt+Q` bị **chết hoàn toàn (no-op)** hoặc **nhảy sai tab**:
1. **5 split-button trên tab ngữ cảnh `Bảng`**: bấm vào phần thân nút chính của **Đường viền (`tableBordersMenu`)**, **Chọn (`tableSelectMenu`)**, **Xóa (`tableDeleteMenu`)**, **Chèn (`tableInsertMenu`)** và **Căn lề (`tableAlignMenu`)** hoàn toàn **không có phản ứng gì** (người dùng buộc phải bấm trúng mũi tên nhỏ bên cạnh mới mở được menu).
2. **Nút Vẽ (`Insert > Drawing`, `Picture > Draw` và `Review > Start Inking`)**: bấm vào chuyển màn hình về giao diện lệnh của tab **Trang chủ (`Home`)** mà không sáng tab nào và không hề mở công cụ vẽ nét mực.
3. **Lệnh `layoutSpacing` từ `Alt+Q`**: tìm kiếm lệnh giãn cách bố cục trên `Alt+Q` hiển thị mục kết quả nhưng chọn Enter/click không làm gì (no-op).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-ribbon.ts:907, 915-917, 941`: Khai báo 5 item `tableBordersMenu`, `tableSelectMenu`, `tableDeleteMenu`, `tableInsertMenu`, `tableAlignMenu` chỉ có caret menu.
- `plugins/office-webapp/web/src/app/office-webapp.component.html:856-883` & `office-webapp.component.ts:11255-11483`: Không có `control` / `@case` đặc biệt ở HTML và không có `case` tương ứng trong `runWordCommand()` → bấm phần thân nút chính rơi xuống `default: break`.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:1702-1735, 6970-6973, 11355`:
  - `runWordCommand('drawing')` (`11355`) và `startInkReview()` (`6971`) gọi `this.setTab('draw')`.
  - Tuy nhiên `tabs()` (`1705-1715`) không chứa `'draw'` và `wordRibbonGroups()` (`1728-1730`) fallback mọi tab không hợp lệ về `'home'`.
- `plugins/office-webapp/web/src/app/core/office/word-ribbon.ts:456`: Item `layoutSpacing` có `control: 'spacing'` khiến `officeCommandEntries()` (`1768`) đưa vào `Alt+Q`, nhưng `runWordCommand` chỉ bắt `'spacing'`, bỏ qua `'layoutSpacing'`.

## 3. Các bước tái hiện

1. Click vào ô bất kỳ của bảng trong `sample.docx` → chuyển sang tab `Bảng`. Click vào biểu tượng/nhãn chính của `Đường viền`, `Chọn`, `Xóa`, `Chèn`, `Căn lề` → quan sát không có menu/hành động nào xảy ra (`openedOnMainClick: false` cho cả 5 nút).
2. Chuyển sang tab `Chèn`, bấm `Vẽ` (`[data-id="drawing"]`) → quan sát Ribbon lập tức chuyển về nút Đậm/Nghiêng/Gạch chân của tab Trang chủ và không có thanh tab nào được đánh dấu active (`activeTab: null, hasInkTools: false, dumpedToHome: true`).

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Lệnh / Thao tác | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Bấm nút chính `Đường viền` / `Chọn` / `Xóa` / `Chèn` / `Căn lề` | Không có phản hồi (no-op) | Bấm nút chính mở menu thả xuống (hoặc áp dụng tác vụ mặc định giống Word Web như viền tất cả / chèn dưới) |
| Bấm `Chèn > Vẽ` hoặc `Bắt đầu vẽ` | Nhảy sang lệnh tab Trang chủ, không bật chế độ vẽ | Mở khung canvas Vẽ / bật chế độ vẽ nét mực với đầy đủ công cụ Bút / Highlight / Tẩy / Chọn |
| Chọn `layoutSpacing` trong `Alt+Q` | No-op | Chuyển sang tab Bố cục / mở bảng tùy chọn Giãn cách đoạn văn |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Cả 5 split-button tab Bảng đều phản hồi khi bấm phần thân nút chính (mở menu caret hoặc thực thi lệnh mặc định theo đúng hành vi Word Web).
- **AC-2**: `Insert > Drawing`, `Picture > Draw` và `Start Inking` mở giao diện/chế độ vẽ nét mực thật (overlay canvas + toolbar Bút/Màu/Độ dày/Tẩy/Thoát), tuyệt đối không rơi về tab Home.
- **AC-3**: Sửa ánh xạ lệnh `layoutSpacing` để thực thi được từ `Alt+Q`.
- **AC-4**: Bổ sung test E2E trình duyệt xác nhận click trực tiếp vào từng nút trên đạt kết quả đúng.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý trong mã | Bằng chứng E2E |
| :--- | :--- | :--- |
| AC-1 | `runWordCommand` thêm nhánh cho 5 id `tableBordersMenu`, `tableSelectMenu`, `tableDeleteMenu`, `tableInsertMenu`, `tableAlignMenu` → `openRibbonCaret(id)`; `openRibbonCaret` nhận `event` tuỳ chọn và tự tìm `[data-id]` khi bấm phần thân nút | `qa-word-web-365-parity.mjs` → `openedMenus: tableBordersMenu:true, tableSelectMenu:true, tableDeleteMenu:true, tableInsertMenu:true, tableAlignMenu:true` (`.op-rb-menu` mở sau mỗi cú click) |
| AC-2 | `case 'drawing'` đổi từ `setTab('draw')` sang `toggleInk()`; `startInkReview()` mở `toggleInk()` + `setInkStyle('pen')` thay vì nhảy tab không tồn tại (Word web không có tab Draw) | `inkOpened: true` (`.op-word-ink.op-ink-active`), `jumpedToHome: false`, tab vẫn là `Chèn` |
| AC-3 | `runWordCommand` thêm `case 'layoutSpacing'` mở cùng panel với `spacing` (`.op-comments-panel` “Tùy chọn đoạn”) | `spacingOpened: true` sau khi chọn “Giãn dòng” trong Alt+Q |
| AC-4 | Thêm khối `ribbonCommandCheck` vào `qa-word-web-365-parity.mjs`, gắn vào điều kiện fail của gate | `fiveMenus: true`, `inkOpened: true`, `spacingOpened: true`, `pageErrors: []`, `consoleErrors: []` |

Tổng: gate browser **0 lỗi**, smoke **530/530**, i18n **1055/0**, build PASS. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

