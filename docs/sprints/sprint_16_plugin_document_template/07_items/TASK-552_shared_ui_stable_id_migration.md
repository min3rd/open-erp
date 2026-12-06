# TASK-552: Chuẩn hóa Stable ID cho shared UI toàn repo (`inputId`/`buttonId`/`panelId`)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-552` |
| **Sprint** | Backlog sau Sprint 16 (theo dõi tại Sprint 16) |
| **Loại** | Refactor / Shared UI / Stable Element ID |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Backlog` |
| **Owner** | Developer Agent (khi mở sprint đích) |
| **Nguồn** | `TASK-551`, `DES-UI-S16-001` 0.5 §8; `ui_ux_standards.md` §8.4 |
| **Đích** | Sprint 17 hoặc sprint hardening shared UI |

## 1. Bối cảnh

`TASK-551` chỉ sửa tối thiểu shared UI để đạt stable ID cho Sprint 16. Các component dùng chung hiện còn:

- `app-sharp-input` / `app-sharp-select` khai báo input tên `id` và default random; chưa có `inputId` đúng chuẩn.
- `app-sharp-button` chưa có `buttonId`.
- `app-drawer` sinh `titleId` random, chưa có `panelId`.
- `app-table`/`app-pagination`/`app-filter-strip`/`app-table-columns`/`app-context-menu`/`app-badge` thiếu input ID đầy đủ hoặc dùng khóa i18n của module khác.

Toàn repo có hơn 100 usage `app-sharp-select`; không thể migrate trong Sprint 16 mà không mở scope/regression.

## 2. Mục tiêu

- Chuyển shared component sang `inputId`/`buttonId`/`panelId`/`hostId` đúng `ui_ux_standards.md` §8.4; giữ alias `id` tạm thời nếu cần, có deprecation.
- Loại bỏ hoàn toàn default random; thiếu ID tường minh là lỗi dev (throw/console error) theo chuẩn.
- Migrate toàn bộ consumer Web/Mobile/Plugin; QA script chọn `#id` trực tiếp, không cần selector neo.
- Thêm inventory/automation check ID trùng/thiếu.

## 3. Phạm vi

- `src/frontend/shared/components/**`
- Consumer trong `src/frontend/web`, `src/frontend/mobile`, `plugins/*/web`
- Script QA/automation liên quan.

## 4. Tiêu chí hoàn thành

- 0 component shared dùng input tên `id`; 0 default random.
- 100% consumer truyền ID tường minh; build Web/Mobile/plugin liên quan PASS.
- QA chọn được `#id` cho button/input/table/row/header/badge/drawer/context menu/pagination.
- Không đổi hành vi nghiệp vụ/API; cập nhật docs và TR tương ứng khi triển khai.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tách follow-up từ `TASK-551`/DES-UI 0.5 §8 | PM |
