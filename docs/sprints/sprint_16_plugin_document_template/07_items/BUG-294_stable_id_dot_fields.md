# BUG-294: ID phần tử field nguồn chứa dấu chấm nên không chọn được bằng `#id`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-294` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Stable Element ID (UI/UX §8.2–§8.3) |
| **Mức độ** | `High` — script QA bắt buộc chọn `#id` không định vị được row field và nút copy tag trong luồng Data Source Designer/Studio |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.1: 10 ID field/copy-tag không còn dấu chấm, `#id` chọn được, 0 ID trùng; `data-field-id` giữ nguyên |
| **Owner** | Developer Agent |
| **Phát hiện** | QA retest TR-S16-001 4.0 |
| **Bằng chứng** | DOM Studio, `pages/studio.component.html` dòng 607 + 616; log selector bên dưới |
| **Liên quan** | `TASK-551` §4.3, `DES-UI-S16-001` 0.5 §1.3 |

## 1. Hiện tượng

Row field và nút copy tag dùng `field.field_id` (chứa dấu chấm, ví dụ `branch.name`) trực tiếp trong `id`:

```html
<tr [id]="'doctpl-studio-source-field-' + field.field_id">          <!-- doctpl-studio-source-field-branch.name -->
<button [id]="'doctpl-studio-btn-copy-tag-' + field.field_id"> ...  <!-- doctpl-studio-btn-copy-tag-branch.name -->
```

Trong CSS selector, dấu `.` được hiểu là class separator, nên `#doctpl-studio-source-field-branch.name` không khớp phần tử nào:

```text
document.querySelector('#doctpl-studio-source-field-branch.name')  -> null
document.querySelector('[id="doctpl-studio-source-field-branch.name"]')-> <tr>  (chỉ attribute selector)
```

Có **10 ID** không chọn được bằng `#id` trên màn Studio (5 field `name/code/phone/address/logo_url` × row + copy-tag). Vi phạm quy tắc `<key>` an toàn ASCII/kebab-case: "Khóa nghiệp vụ chứa ký tự không an toàn phải chuẩn hóa slug ASCII hoặc dùng UUID".

## 2. Bước tái hiện

1. Mở `/settings/apps/document-template/studio/<templateId>?studioTab=sources`.
2. Chọn nguồn `branch` → bảng field hiển thị các row `name`, `code`, `phone`, `address`, `logo_url`.
3. Chạy:
   ```js
   document.querySelector('#doctpl-studio-source-field-branch.name')            // null
   document.querySelector('#doctpl-studio-btn-copy-tag-branch.name')             // null
   document.querySelector('#doctpl-studio-source-field-branch\\.name')           // không dùng được theo quy ước QA
   ```

## 3. Kỳ vọng / Thực tế

| Kỳ vọng | Thực tế |
| :--- | :--- |
| Mọi ID khớp `^doctpl-[a-z0-9-]+$`, chọn được bằng `#id` | ID chứa `.`, `#id` trả `null` cho 10 phần tử |

## 4. Ảnh hưởng

- Script end-to-end của Data Source Designer / merge field không thể chọn row field hoặc nút copy tag bằng `#id` theo yêu cầu `agent_qa.md` §2 và UI/UX §8.5.
- Workaround duy nhất là attribute selector `[id="..."]`, trái quy định selector chính.

## 5. Hướng sửa

- Chuẩn hóa slug khóa: thay `.` bằng `-` (ví dụ `branch-name`) hoặc dùng `field_id` đã slug; áp dụng cho row, copy-tag và mọi ID dẫn xuất từ `field_path`/`source_key`.
- Giữ ánh xạ ngược tới `field_path` thật trong data attribute/tooltip, không đổi dữ liệu.
- Thêm kiểm tra audit: mọi `id` khớp `^doctpl-[a-z0-9-]+$` và `document.querySelector('#'+id)` trả đúng phần tử.

## 6. Kiểm chứng sau sửa

- `document.querySelector('#'+id)` trả đúng row/nút cho toàn bộ field ở `branch`, `employee`, `employee_assignments`.
- QA retest cập nhật TR-S16-001 4.x và đóng bug khi Pass.

## 7. Bàn giao triển khai (Developer 2026-12-06)

- `doctpl-display.util.ts`: thêm `safeIdPart(value)` — lowercase, thay ký tự ngoài `[a-z0-9-]` bằng `-`, gộp/trim `-`, fallback `x`.
- Áp dụng cho mọi ID động dựa trên khóa nghiệp vụ:
  - Studio: `doctpl-studio-source-field-<safe>`, `doctpl-studio-btn-copy-tag-<safe>`, `doctpl-studio-field-<safe>`, `doctpl-studio-source-*`, `doctpl-studio-mobile-source-*`, `doctpl-studio-layer-*`, `doctpl-studio-btn-copy-block-*`, `doctpl-studio-param-*`.
  - Source Designer: `doctpl-source-field-row-<safe>`, `doctpl-source-alias-<safe>`, `doctpl-source-formatter-<safe>`.
- `field_id` gốc giữ nguyên trong cột `field_path` và `data-field-id` để ánh xạ ngược.
- Kiểm chứng static: `branch.name` → `doctpl-studio-source-field-branch-name` và `doctpl-studio-btn-copy-tag-branch-name`; không còn nối trực tiếp `field_id`/`source_key` vào `id`. Build/audit/i18n/validate/server test/web build PASS (chưa chạy browser live).

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | QA retest 4.0 phát hiện ID chứa dấu chấm; tạo bug `High` | QA/QC |
| 0.2 | 2026-12-06 | Developer thêm `safeIdPart`, chuẩn hóa toàn bộ ID động; `Fixed (dev)` chờ QA retest | Developer |
| 0.3 | 2026-12-06 | QA retest 4.1: `#doctpl-studio-source-field-branch-name` và `#doctpl-studio-btn-copy-tag-branch-name` chọn được, 10 ID slug, 0 trùng; Source Designer step 3 cũng 0 dấu chấm; copy tag toast Pass. Đóng bug | QA/QC |
