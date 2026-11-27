# TASK-525: Hoàn thiện Shell Title Bar Search (`Alt+Q`), File Version History/Delete ERP, Pane Cài đặt thực, Màn hình Bắt đầu `Recent` & Status Bar tương tác

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-525` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task (Shell & ERP Workspace Parity with Word 365 Web) |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md), [TASK-473](./TASK-473_office_shell_ribbon_file_menu_storage_bridge.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [02_BENCH-S12-002_m365_live_ui_verification.md](../03_benchmarks/02_BENCH-S12-002_m365_live_ui_verification.md), [04_AUDIT-S12-001_m365_web_command_coverage.md](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md), [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mục tiêu

Đưa toàn bộ phần vỏ ứng dụng (Title Bar, File Menu, Settings Drawer, Start Screen, ERP Document List & Status Bar) đạt tương đương Word for the Web đồng thời tuân thủ triệt để quy chuẩn Bảng dữ liệu & UX của Open-ERP (`AGENTS.md` #33).

## 2. Phạm vi chi tiết

| Hạng mục | Hiện trạng cần xử lý | Yêu cầu hoàn thiện |
| :--- | :--- | :--- |
| Ô tìm kiếm `Alt+Q` trên Title Bar | Bị ẩn hoàn toàn (`styles.css:1798`) cho tới khi tự bấm `Alt+Q`; thiếu nút/link quay lại App Launcher / Breadcrumb thư mục ERP | Hiển thị cố định ô tìm lệnh `Search / Tell Me (Alt+Q)` có kính lúp căn giữa Title Bar 48px như `word-editor-home.jpeg`; bổ sung nút App/Workspace breadcrumb + giữ pill cloud chỉ hiện icon & tooltip vị trí (chuyển text `Autosaved...` vào đầu menu `Tệp`) |
| Menu `Tệp` bổ sung ERP (`S-A02b`) | Chỉ có 9 mục, thiếu `Version History` và `Delete` dù nằm trong scope ERP của `AUDIT-S12-001` | Thêm mục **Lịch sử phiên bản (`Version History`)** kết nối API version ERP (hiển thị danh sách mốc thời gian, người sửa, xem trước/khôi phục phiên bản) và **Xóa tài liệu (`Delete`)** kèm drawer/popover xác nhận |
| Pane `Cài đặt` (`Settings`) | Chỉ là placeholder rỗng 2 dòng text tĩnh (`office-webapp.component.html:3519-3533`) | Xây dựng các tùy chọn thật: Theme Sáng/Tối, Đơn vị thước kẻ (inch/cm), Chế độ Ribbon (Single/Classic), Ngôn ngữ UI, Tự động lưu nháp cục bộ/ERP |
| Màn hình Bắt đầu (`Recent`) & Danh sách Tài liệu ERP | Start screen chỉ có 4 card + 2 nút; ERP Document list & Share permissions dùng `<ul>` thô không filter/sort/cột/phân trang/context menu (`AGENTS.md` #33) | Bổ sung bảng `Gần đây (Recent)` có cột Tên/Ngày mở/Chủ sở hữu/Hoạt động theo `BENCH-S12-002 §8.7`; nâng cấp danh sách ERP Documents & Share dùng shared table standards (`@shared/*`, filter, sort, ẩn/đổi thứ tự cột, phân trang, cố định header/footer, context menu chuột phải) |
| Status Bar | Nhãn ngôn ngữ tĩnh không bấm được; icon Accessibility không có nhãn trạng thái | Click vào nhãn Ngôn ngữ mở popover chọn Proofing Language; Accessibility hiển thị trạng thái ngắn gọn (`Tốt` / `Cần kiểm tra: N`) và click mở Accessibility drawer; thêm nút chuyển Web Layout trên Status Bar |

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: Trên viewport Desktop `>= 1280px`, thanh Title Bar 48px luôn hiển thị ô `Tìm kiếm (Alt+Q)` căn giữa và cloud status chuẩn Word Web.
- **AC-2**: Menu `Tệp` có đủ 11 mục gồm `Lịch sử phiên bản` và `Xóa` hoạt động với backend ERP / mock service không lỗi console.
- **AC-3**: Pane `Cài đặt` lưu và áp dụng ngay ít nhất Theme, Đơn vị đo (inch/cm), và Chế độ Ribbon.
- **AC-4**: Bảng `Recent` / ERP Documents đạt 100% quy chuẩn `Data View & Sticky Scroll Table Invariant` (`AGENTS.md` #33), i18n 100%, zero-emoji, đồng bộ filter/sort/page lên URL.


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Title Bar `48px` hiển thị thường trực `op-word-search-wrap` (`Alt+Q`) và trạng thái lưu cloud; Menu `Tệp` (`268px`) có đủ mục gồm `versionHistory` và xóa tài liệu ERP; Pane `Cài đặt` lưu/áp dụng Theme, đơn vị đo (inch/cm) và chế độ Ribbon; màn hình Bắt đầu có bảng `op-start-recent op-data-table-wrap` theo chuẩn sắp xếp/lọc/ẩn-hiện cột/menu ngữ cảnh và đồng bộ URL; Status Bar mở popover Proofing Language, trạng thái Accessibility & nút Web Layout.
- **Kiểm chứng**: `qa-word-web-365-parity.mjs` (`startCheck`, `loaded`, `fileCheck`) & `qa-word-authoring-e2e.mjs` exit `0`, `0` lỗi console; `qa-i18n-keys.mjs` `1222` khóa `0` missing; `office:ui:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
