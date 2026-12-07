# REFACTOR-3: Hoàn thiện API định danh `#id` cho shared component

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `REFACTOR-3` |
| **Thuộc Feature** | [FEAT-62](./FEAT-62_internal_standards_and_sdk_release.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Refactor / Shared UI & automation |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.6: codemod 98 template/1.205 mount/1.212 attribute, strict audit **1.398 mount / 0 thiếu ID**, idempotent 0/0/0; web/mobile/9 plugin build 11/11; DOM 8 web + 3 Ionic 0 trùng ID; `BUG-306` Resolved (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (frontend/shared) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-62](./FEAT-62_internal_standards_and_sdk_release.md); `TASK-552` Sprint 16; [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) Mục 8 |
| **Depends on** | `FEAT-62`; Tranche 1 QA Pass; `TASK-552` |
| **Blocks** | Playwright E2E ổn định; QA chọn `#id` |

## 1. Bối cảnh

`TASK-552` (Sprint 16 backlog) đã xác định nhiều shared component thiếu `inputId`/`buttonId`/`panelId` hoặc dùng input tên `id`/random. Task này hoàn thiện toàn bộ, không tái sử dụng ID `TASK-552`.

## 2. Mục tiêu

100% shared component có API định danh chuyên biệt, forward xuống đúng một phần tử native; consumer truyền ID tường minh; không còn ID random.

## 3. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/frontend/shared/components/**` | `inputId`/`buttonId`/`panelId`/`hostId`; bỏ input `id`/random |
| `src/frontend/web/src/**` | Consumer truyền ID |
| `src/frontend/mobile/src/**` | Consumer Mobile |
| `plugins/*/web/src/**` | Consumer plugin |
| `scripts/` hoặc tooling | Kiểm tra thiếu/trùng ID |

## 4. Tiêu chí hoàn thành

- [ ] 0 shared component dùng input tên `id` hoặc default random.
- [ ] 100% consumer truyền ID tường minh; build Web/Mobile/plugin PASS.
- [ ] QA chọn được `#id` cho button/input/table/row/header/badge/drawer/context menu/pagination.
- [ ] Có kiểm tra tự động phát hiện ID thiếu/trùng trong phạm vi.
- [ ] Không đổi hành vi nghiệp vụ/API; tài liệu shared UI cập nhật.

## 5. Kiểm chứng

- Grep/script kiểm input `id`; chạy build và QA browser.
- Ghi inventory ID và baseline; không viết `.spec.ts`.

## 6. Ghi chú

- Giữ alias `id` tạm thời nếu cần deprecation, nhưng không dùng làm selector.
- Phối hợp FEAT-64 để Playwright dùng ID ổn định.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo refactor roadmap, kế thừa TASK-552 | PM |
| 1.0 | 2026-12-07 | Đóng: codemod `scripts/codemod-shared-ids.mjs`, 1.220→0 mount, strict 1.398/0, idempotent, build 11/11, DOM 8+3 màn 0 trùng; `BUG-306` Resolved; TR 1.6 | QA/Developer |
