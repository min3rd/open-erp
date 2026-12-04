# BUG-224: Mail Merge `finishMerge` bỏ qua danh sách người nhận đã chọn (`state.selected`), bỏ sót quy tắc `IF` khi lưu XML và làm rỗng trường có dấu cách

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-224` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Chức năng Trộn thư (`Mail Merge`) có các lỗi sai nghiêm trọng về dữ liệu đầu ra (có nguy cơ **rò rỉ sai thông tin/PII người nhận** khi trộn thư hàng loạt):

1. **Trộn sai hoàn toàn người nhận khi chọn lọc danh sách (`state.selected`)**: Trong `finishMerge`, mảng `selected` lưu chỉ số người nhận (ví dụ `[2, 4]` tương ứng người thứ 3 và thứ 5), nhưng code truyền biến đếm tuần tự `pointer` (`0`, `1`) trực tiếp làm `recordIndex` cho `setFieldResults` và `mergedBlock` mà **không bao giờ đọc `selected[pointer]`**. Kết quả luôn xuất dữ liệu của người nhận #1 và #2 thay vì #3 và #5.
2. **Quy tắc điều kiện `IF` không được đánh giá trong XML khi lưu `.docx`**: `mergedBlock` đánh giá `ruleResult()` chỉ để hiển thị UI, còn `setFieldResults` chỉ xử lý `NEXT` và `MERGEFIELD`. Toàn bộ trường `<w:fldSimple w:instr=' IF ... '>` giữ nguyên `trueText` tĩnh trong file `.docx` xuất ra dù điều kiện sai.
3. **Trường có dấu cách trong tiêu đề CSV (như `"Full Name"`, `"Họ và tên"`) bị lưu thành chuỗi rỗng**: `appendField` và `insertLabels` ghi `MERGEFIELD ${field}` không bọc ngoặc kép `""`, còn regex trong `setFieldResults` chỉ bắt từ đầu tiên `(\S+)` -> tra cứu `record["Full"] === undefined` -> ghi đè XML thành `""`.
4. **Lỗi so sánh số với chuỗi rỗng & bỏ qua bảng trong kiểm lỗi**: `ruleResult` dùng `Number.isFinite(Number(actual))`; vì `Number("") === 0` nên ô trống vẫn thỏa `"" > "-5"` hoặc `"" <= "0"`. `checkMergeErrors` và `mergeFieldList` chỉ duyệt `block.kind === 'paragraph'`, bỏ sót mọi merge field nằm trong bảng (kể cả Label sheets).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-mailmerge.ts:332-364` (`finishMerge`: truyền `recordIndex: pointer` thay vì `selected[pointer]`).
- `plugins/office-webapp/web/src/app/core/office/word-mailmerge.ts:82, 385` (`MERGEFIELD ${field}` không quote khi có khoảng trắng), `133-139, 212-264` (`setFieldResults` bỏ qua `IF`), `153-164` (`ruleResult` ép `""` thành `0`), `168-185, 405-415` (`checkMergeErrors`, `mergeFieldList` bỏ qua bảng).

## 3. Các bước tái hiện

1. Nạp danh sách 5 người nhận từ CSV (có cột `"Full Name"`), chỉ tích chọn người nhận #3 và #5 (`state.selected = [2, 4]`).
2. Chèn `MERGEFIELD` cho `"Full Name"` và 1 quy tắc `IF` (có trường hợp sai điều kiện).
3. Bấm `Finish & Merge` -> Save `.docx` -> mở xem kết quả.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Lọc `selected = [2, 4]` | Xuất ra dữ liệu của người #1 (`0`) và #2 (`1`) | Xuất đúng người `#3` (`selected[0]`) và `#5` (`selected[1]`) cho cả model lẫn XML |
| Field có dấu cách & quy tắc `IF` | `"Full Name"` thành rỗng khi Save `.docx`; rule `IF` luôn giữ `trueText` trong XML | Bọc ngoặc kép `"Full Name"` chuẩn Word và cập nhật kết quả nhánh Đúng/Sai thực tế vào XML khi merge |
| Ô rỗng & Merge field trong bảng | `""` bị tính như số `0`; field trong bảng không được kiểm lỗi | Không ép chuỗi rỗng/khoảng trắng thành `0`; kiểm lỗi đệ quy cả bảng |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `finishMerge` tra cứu đúng `selected[pointer]` (kể cả khi `NEXT` tăng con trỏ trong `selected`) cho cả `setFieldResults` và `mergedBlock`.
- **AC-2**: `appendField` và `insertLabels` bọc ngoặc kép `MERGEFIELD "..."` khi tên trường chứa khoảng trắng/ký tự đặc biệt; `setFieldResults` cập nhật kết quả thực tế cho cả trường `IF` trong XML.
- **AC-3**: Sửa `ruleResult` không ép `""`/whitespace thành `0`; cập nhật `checkMergeErrors` & `mergeFieldList` duyệt qua ô bảng; có unit test xác nhận cả preview lẫn `.docx` sau save khớp 100%.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cơ chế trong mã | Bằng chứng (smoke) |
| :--- | :--- | :--- |
| AC-1 | `finishMerge` dùng `MergeCursor { selected, pointer }`; `cursorRecord` tra `selected[pointer]`; `NEXT` tăng `pointer` **trong selected**; vòng `pass` cắt trang theo `lastUsed` để mỗi người nhận đã chọn có khối riêng | `BUG-224 finishMerge emits exactly the selected recipients in model and saved docx` → `selected [1,3]` cho `A1||A3` ở cả model và file sau save; `BUG-224 NEXT advances to the next selected recipient…` → `B1B2` |
| AC-2 | `quoteMergeField` bọc `MERGEFIELD "Full Name"`; `setFieldResults` xử lý nhánh `IF` (evaluate `ruleResult` và ghi đè `w:t`), không chỉ `NEXT`/`MERGEFIELD` | test cũ `BUG-224 finishMerge selected[], spaced field, XML IF eval…` → `mmP0Text = R2Pass` (field có dấu cách + IF sai/đúng ghi vào XML) |
| AC-3 | `ruleResult` coi chuỗi rỗng/khoảng trắng là **không phải số** (không ép `0`); `checkMergeErrors`/`mergeFieldList` đệ quy cả `w:tbl` và nested; test so model vs `.docx` sau `saveDocx → parseDocx` | test cũ → `mmNoBlankNumeric = No`, lỗi `MISSING_FIELD:Full Name` phát hiện từ bảng Labels; test mới so `mm2Text === mm2SavedText` |

Tổng: phần mã đã đúng từ trước; lỗ hổng là test chưa phủ **nhiều người nhận đã chọn** và **NEXT trong selected**, đã bổ sung 2 test. `npm run office:test` → **535 passed, 0 failed**. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

