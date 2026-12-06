# TASK-S16-011: Đồng bộ route state màn hình vận hành & touch target Mobile

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-S16-011` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI hardening / Route-driven state |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Merged into TASK-551` — phạm vi route-state/touch target được hợp nhất, không chạy trùng |
| **Owner** | Developer Agent (thực thi trong `TASK-551`) |
| **Nguồn** | `BUG-289`, `BUG-290`, `BUG-291` |
| **Đích** | Triển khai cùng `TASK-551` (2026-12-06); QA retest TR-S16-001 4.0 |

## 1. Mục tiêu

Đưa ba màn hình vận hành (`/outputs`, `/emails`, `/batch-jobs`) về đúng invariant route-driven: filter/search/page/size/sort/drawer nằm trên URL, F5 và Back/Forward khôi phục đúng. Sửa URL lặp tiền tố và nâng touch target Mobile.

## 2. Phạm vi

- `output-history.component.ts/html`
- `mail-log.component.ts/html`
- `batch-jobs.component.ts/html`
- `document-template-app.component.ts` (`setTab`)
- Nút refresh/action Mobile trong plugin.

## 3. Tiêu chí hoàn thành

- Mở drawer outputs/emails/batch → URL có `drawer` + ID; F5 mở lại đúng drawer.
- Search/filter/page/size/sort → URL cập nhật; F5/Back/Forward khôi phục.
- URL chỉ còn một tiền tố `/settings/apps/document-template/...`.
- CDP 390×844: không còn touch target plugin `<40×40`; `scrollWidth == innerWidth`.
- Retest và cập nhật TR-S16-001, đóng BUG-289/290/291.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Tạo backlog từ QA live 3.0 | QA/QC |
| 0.2 | 2026-12-06 | Hợp nhất vào `TASK-551` theo yêu cầu Chủ dự án; giữ `BUG-289`/`BUG-290`/`BUG-291` làm defect con | PM |
| 0.3 | 2026-12-06 | Developer triển khai trong `TASK-551`: route state URL cho outputs/emails/batch, chống lặp prefix, touch target 40px; trạng thái `In Review` | Developer |
| 0.4 | 2026-12-06 | QA retest 4.0: `BUG-289/290/291` đóng `Done (QA)`; phần còn thiếu (size toolbar, sourceKey, touch target khác) theo dõi `BUG-295/296/297` | QA/QC |
