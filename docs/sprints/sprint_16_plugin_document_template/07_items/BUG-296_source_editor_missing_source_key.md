# BUG-296: Mở Sửa nguồn khi chưa chọn nguồn không ghi `sourceKey`; F5 mất nguồn đang sửa

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-296` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Route-driven state (Data Source Designer) |
| **Mức độ** | `Medium` — có workaround (chọn nguồn trước khi Sửa), nhưng F5 đổi ngữ cảnh sang "Thêm nguồn" gây nhập nhằng |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.1: Sửa trực tiếp (không chọn thẻ) ghi `sourceKey=branch`; F5 giữ "CẤU HÌNH NGUỒN DỮ LIỆU" |
| **Owner** | Developer Agent |
| **Phát hiện** | QA retest TR-S16-001 4.0 |
| **Bằng chứng** | `pages/studio.component.ts:450-452`; log URL bên dưới |
| **Liên quan** | `DES-UI-S16-001` 0.5 §2.2/§4.1a (yêu cầu `sourceKey` trên URL), `QA-16-10` cũ |

## 1. Hiện tượng

Tại `studioTab=sources`, khi bấm **Sửa** trong khi chưa click chọn thẻ nguồn:

- Drawer mở đúng nguồn mặc định (`sources[0]`, ví dụ `branch`), nhưng URL **không có** `sourceKey`:
  ```text
  .../studio/<templateId>?studioTab=sources&drawer=source-editor&step=2
  ```
- F5 → drawer mở lại ở chế độ **THÊM NGUỒN DỮ LIỆU** với form "Định danh" trống, mất nguồn đang sửa.

Nguyên nhân: `openSourceEditor(step, source)` dùng `this.selectedSourceKey()` cho `patchQuery`, nhưng `selectedSourceKey` chỉ được set khi click thẻ nguồn (`selectSource`) hoặc sau lưu; nó không lấy `source.source_key` truyền vào.

Nếu người dùng click thẻ nguồn trước rồi Sửa thì URL có `sourceKey=employee` và F5 khôi phục đúng — nên đây là lỗi thiếu đồng bộ ở đường tắt.

## 2. Bước tái hiện

1. Mở `/settings/apps/document-template/studio/<templateId>?studioTab=sources`.
2. Không click thẻ nguồn; bấm nút **Sửa** (`#doctpl-studio-btn-edit-source`).
3. Quan sát URL thiếu `sourceKey`; F5.
4. Kỳ vọng: vẫn "CẤU HÌNH NGUỒN DỮ LIỆU" của `branch`; thực tế: "THÊM NGUỒN DỮ LIỆU" trống.

## 3. Kỳ vọng / Thực tế

| Kỳ vọng | Thực tế |
| :--- | :--- |
| URL có `sourceKey=<đang sửa>`, F5 khôi phục đúng nguồn/bước | URL thiếu `sourceKey`, F5 chuyển sang thêm nguồn |

## 4. Ảnh hưởng

- Mất ngữ cảnh khi refresh; dễ tạo nguồn trùng hoặc bỏ dở cấu hình.
- Workaround: chọn thẻ nguồn trước khi Sửa.

## 5. Hướng sửa

- Trong `openSourceEditor`, set `selectedSourceKey` từ `source?.source_key` trước khi `patchQuery`; luôn ghi `sourceKey` (hoặc xóa cả `drawer/step/sourceKey` khi đóng).
- Đảm bảo `closeSourceEditor` xóa `sourceKey`/`step` của drawer nhưng giữ `sourceKey` đang chọn nếu cần.
- Bổ sung assertion QA: mọi lần mở `drawer=source-editor` ở chế độ sửa đều có `sourceKey`, F5 giữ nguyên bước/nguồn.

## 6. Kiểm chứng sau sửa

- Sửa trực tiếp (không chọn thẻ) → URL có `sourceKey`; F5 mở đúng nguồn/bước.
- QA retest cập nhật TR-S16-001 4.x và đóng bug khi Pass.

## 7. Bàn giao triển khai (Developer 2026-12-06)

- `studio.component.ts` `openSourceEditor`: `sourceKey = source?.source_key ?? selectedSourceKey() ?? ''`; set `selectedSourceKey` và `sourceEditorSource` (từ tham số `source`, hoặc tìm theo `sourceKey` khi `step >= 2`); `patchQuery` luôn ghi `sourceKey` khi có.
- Đường tắt "Sửa" không cần click thẻ nguồn trước; F5 đọc `sourceKey` trong `applyQuery` và mở lại đúng bước/nguồn thay vì "Thêm nguồn".
- Kiểm chứng static: mọi nhánh mở `drawer=source-editor` với `step >= 2` đều có `sourceKey`; chưa chạy browser live (QA retest Sửa trực tiếp → F5).

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | QA retest 4.0 phát hiện thiếu `sourceKey` khi Sửa trực tiếp; tạo bug `Medium` | QA/QC |
| 0.2 | 2026-12-06 | Developer lấy `sourceKey` từ nguồn đang sửa; `Fixed (dev)` chờ QA retest | Developer |
| 0.3 | 2026-12-06 | QA retest 4.1: URL `...&drawer=source-editor&step=2&sourceKey=branch`; F5 mở đúng "CẤU HÌNH NGUỒN DỮ LIỆU" (không phải "Thêm nguồn"), field Định danh = `branch`. Đóng bug | QA/QC |
