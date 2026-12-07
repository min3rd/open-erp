# REFACTOR-2: Hợp nhất và mở rộng List State trong `@shared`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `REFACTOR-2` |
| **Thuộc Feature** | [FEAT-60](./FEAT-60_shared_list_state_route_change.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Refactor / Shared frontend state |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; list/filter/sort/page/columns/tab/drawer URL state F5/Back/Forward; BUG-309 Resolved (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (frontend/shared) |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-60](./FEAT-60_shared_list_state_route_change.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md) (dự kiến) |
| **Depends on** | `CONF-S19-001`; `ADR-S19-004`; `DES-UI-S19-001` |
| **Blocks** | `TASK-568`; đồng bộ URL state Web/Mobile/plugin |

## 1. Bối cảnh

`src/frontend/shared/utils/path-list-state.ts` đã tồn tại và được nhiều màn hình Web dùng, nhưng độ phủ Mobile/plugin và mức chuẩn hóa chưa thống nhất. Task này **không tạo lại từ đầu**; kiểm kê, hợp nhất và mở rộng contract hiện có.

## 2. Mục tiêu

Một contract List State duy nhất trong `@shared` cho filter/sort/page/size/columns/tab/drawer/stepper, serialize/parse URL hai chiều, dùng được Web/Mobile/plugin.

## 3. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/frontend/shared/utils/path-list-state.ts` | Contract, parser/serializer, default, validation |
| `src/frontend/shared/utils/index.ts` | Export công khai |
| `src/frontend/web/src/app/features/**` | Consumer hiện hữu; bỏ logic trùng |
| `src/frontend/mobile/src/app/**` | Consumer Mobile nếu có |
| `plugins/*/web/src/**` | Consumer plugin; theo lộ trình |
| `docs/08_developer_guides/shared_ui_contribution_guide.md` | Hướng dẫn dùng |

## 4. Tiêu chí hoàn thành

- [ ] Có inventory nơi dùng List State và khoảng trống; không bỏ sót Mobile/plugin.
- [ ] Contract xử lý filter/sort/page/size/columns/tab/drawer/stepper; URL là nguồn sự thật.
- [ ] F5/Back/Forward khôi phục trạng thái; không mất state khi đổi tab.
- [ ] Không còn implementation trùng trong Web/plugin cho cùng chức năng.
- [ ] Stable ID cho control; QA chọn `#id`; dual-mode PASS; 0 `console.error`.
- [ ] Tài liệu shared UI/plugin cập nhật; build Web/Mobile/plugin liên quan PASS.

## 5. Kiểm chứng

- So sánh hành vi trước/sau trên màn hình mẫu Web + Mobile + plugin.
- Kiểm tra URL trực tiếp, F5, Back/Forward; ghi ảnh và baseline.
- Không viết `.spec.ts`.

## 6. Ghi chú

- Giữ tương thích API hiện hữu của `PathListStateService` nếu đã có consumer; thêm migration dần.
- Không đổi backend phân trang.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo refactor từ FEAT-60; ghi nhận `path-list-state.ts` đã tồn tại | PM |
| 0.2 | 2026-12-07 | QA TR-S19-001 1.3: catalog journey 2/2 desktop/mobile — sort `name-asc/name-desc` + `aria-sort`, F5 giữ URL/state, Back/Forward, filter/drawer bằng `#id`, 0 console/overflow; `BUG-309` Resolved → `Done (QA)` | QA/QC; `s19-tr13-qa-catalog-e2e-clean-20261207-0737.log`, `s19-tr13-qa-catalog-e2e-summary-20261207.json` |
