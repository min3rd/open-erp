# FEAT-60: Chuẩn hóa List State và payload `op:route-change` về `@shared`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-60` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Shared frontend contract |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.7 PASS; catalog journey 2/2 với `aria-sort`/F5/Back/Forward; route-change v2/v1 thật 2/2; BUG-309 Resolved (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (frontend/shared) |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G6; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **AC liên quan** | `AC-S19-20`, `AC-S19-21` |
| **Depends on** | `CONF-S19-001`; `ADR-S19-004`; `DES-UI-S19-001` |
| **Blocks** | `REFACTOR-2`, `TASK-568`; QA automation dùng URL state |

## 1. Mục tiêu

Đưa List State và payload điều hướng plugin về một contract `@shared` duy nhất, dùng được cho Web, Mobile và plugin; loại bỏ workaround dấu `?` và state cục bộ không đồng bộ URL.

## 2. Phạm vi

- Kiểm kê việc dùng `PathListState` hiện có; xác định khoảng trống Mobile/plugin.
- Contract List State: filter/sort/page/size/columns/tab/drawer/stepper, serialize/parse URL hai chiều.
- Payload `op:route-change` phiên bản hóa: path, query, pluginKey, source, version; tương thích ngược.
- Cập nhật host loader, plugin SDK/UI SDK, consumer Web/Mobile; giữ stable ID cho QA.

## 3. Không thuộc phạm vi

- Đổi nghiệp vụ màn hình cụ thể.
- API backend phân trang (giữ chuẩn hiện hữu).
- ErrorCode enum (thuộc `FEAT-61`).

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [REFACTOR-2](./REFACTOR-2_shared_list_state_consolidation.md) | Hợp nhất và mở rộng List State trong `@shared` | Done (QA) |
| [TASK-568](./TASK-568_route_change_payload_v2.md) | Payload `op:route-change` v2 + tương thích host/plugin | Done (QA) |

## 5. Tiêu chí hoàn thành

- [ ] Chỉ có một contract List State trong `@shared`; Web/Mobile/plugin dùng chung, không copy logic.
- [ ] Filter/sort/page/size/columns/tab/drawer/stepper đồng bộ hai chiều URL; F5/Back/Forward khôi phục.
- [ ] Payload `op:route-change` có version và trường chuẩn; plugin cũ vẫn chạy trong giai đoạn chuyển đổi.
- [ ] Không còn workaround dấu `?` trong routing plugin.
- [ ] QA chọn phần tử bằng `#id`; 0 `console.error`; dual-mode Web/Mobile PASS.

## 6. Rủi ro

- `path-list-state.ts` đã tồn tại; nếu thiết kế lại toàn bộ dễ gây hồi quy. Cần gap analysis trước.
- Payload v2 có thể phá plugin đang chạy; cần compatibility window.
- State URL dài có thể vượt giới hạn; cần chuẩn hóa key.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT từ goal Chủ dự án | PM |
| 0.2 | 2026-12-07 | QA TR-S19-001 1.3: catalog journey 2/2 desktop/mobile với `aria-sort`, F5/Back/Forward, filter/drawer `#id`; `BUG-309` Resolved; `REFACTOR-2`/`TASK-568` Done (QA) | QA/QC; `s19-tr13-qa-catalog-e2e-clean-20261207-0737.log` |
