# BUG-290: URL plugin bị lặp tiền tố `/apps/document-template`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-290` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Routing |
| **Mức độ** | `Low` — điều hướng vẫn hoạt động, URL không chuẩn |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.0 (2026-12-06): tab/Studio/drawer/F5 chỉ còn một prefix `/settings/apps/document-template/...` |
| **Owner** | Developer Agent |
| **Phát hiện** | QA live TR-S16-001 3.0 |
| **Bằng chứng** | URL thực tế khi chuyển tab/studio |

## 1. Hiện tượng

Core host ghép `/settings/apps/${pluginKey}` với route plugin. Plugin lại gửi route đã có `/apps/document-template`, tạo URL lặp:

```text
/settings/apps/document-template/apps/document-template/outputs
/settings/apps/document-template/apps/document-template/studio/{id}
```

URL vẫn tải đúng nhưng sai canonical, khó đọc và dễ lỗi khi deep-link/chia sẻ.

## 2. Kỳ vọng

```text
/settings/apps/document-template/outputs
/settings/apps/document-template/studio/{id}
```

## 3. Hướng sửa

Trong `document-template-app.component.ts`, `setTab()` đổi path nội bộ thành `/templates`, `/outputs`, `/emails`, `/batch-jobs`, `/settings` (không kèm `/apps/document-template`). `DoctplRouteService.normalizedPath()` đã hỗ trợ cả hai dạng.

## 4. Kiểm chứng đề xuất

- Click từng tab, mở Studio, F5: URL chỉ có một tiền tố; deep link vẫn mở đúng màn hình.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Phát hiện trong QA live | QA/QC |
| 0.2 | 2026-12-06 | Developer triển khai trong `TASK-551`; thêm URL/selector kiểm chứng; trạng thái `In Review` | Developer |
| 0.3 | 2026-12-06 | QA retest 4.0: URL templates/outputs/emails/batch/studio/verify/settings đều một prefix; đóng `Done (QA)` | QA/QC |
