# TASK-568: Chuẩn hóa payload `op:route-change` phiên bản 2

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-568` |
| **Thuộc Feature** | [FEAT-60](./FEAT-60_shared_list_state_route_change.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Frontend / Plugin host contract |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; route-change v2 + host/plugin convergence, F5/Back/Forward; BUG-309 Resolved (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (frontend/shared) |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-60](./FEAT-60_shared_list_state_route_change.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md) (dự kiến) |
| **Depends on** | `CONF-S19-001`; `ADR-S19-004`; `DES-UI-S19-001` |
| **Blocks** | Plugin routing không cần workaround `?`; QA automation |

## 1. Mục tiêu

Chuẩn hóa payload `op:route-change` giữa plugin và host: có version, `pluginKey`, path, query/params, source; host/plugin cũ vẫn chạy trong cửa sổ tương thích.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/frontend/shared/plugin-host/plugin-host.model.ts` | Kiểu payload v2, union tương thích |
| `src/frontend/shared/plugin-host/web-component-loader/` | Parse/dispatch v1/v2 |
| `src/frontend/shared/plugin-host/module-federation-loader/` | Bridge route/navigate cho remote |
| `plugins/*/web/src/` | Consumer mẫu; không sửa hàng loạt nếu chưa có kế hoạch |
| `docs/08_developer_guides/plugin_web_packaging_guide.md` | Contract v2 |

## 3. Tiêu chí hoàn thành

- [ ] Payload v2 có `version`, `path`, `pluginKey`, `query`/`params` và source; không còn workaround dấu `?`.
- [ ] Host nhận v1 và v2; plugin cũ không crash; có cảnh báo deprecation.
- [ ] Điều hướng giữ tab/filter/page/drawer trên URL; F5/Back/Forward đúng.
- [ ] Không dùng `signal()` cục bộ thay URL state; stable ID cho phần tử điều hướng.
- [ ] QA browser desktop/mobile PASS; 0 `console.error`; tài liệu plugin cập nhật.

## 4. Kiểm chứng

- Test host với plugin mẫu v1/v2; kiểm tra route/query sau F5.
- QA chọn `#id`; ghi ảnh và baseline vào TR khi sprint mở.
- Không viết `.spec.ts`; dùng browser QA/Playwright khi có.

## 5. Ghi chú

- Đây là contract dùng chung; thay đổi phải thông báo consumer và giữ version.
- Không đổi payload `op:navigate` nếu không có AC riêng.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task từ FEAT-60 | PM |
| 0.2 | 2026-12-07 | QA TR-S19-001 1.3: catalog journey 2/2 xác nhận route/query state 2 chiều, F5/Back/Forward và plugin host convergence; `BUG-309` Resolved → `Done (QA)` | QA/QC; `s19-tr13-qa-catalog-e2e-clean-20261207-0737.log` |
