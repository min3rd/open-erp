# TASK-567: Open Shadow DOM host và theme bằng CSS Variables

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-567` |
| **Thuộc Feature** | [FEAT-59](./FEAT-59_shared_mfe_runtime_shadow_dom.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Frontend / Style isolation |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; Open Shadow DOM + CSS variables (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (frontend/shared) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-59](./FEAT-59_shared_mfe_runtime_shadow_dom.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `TASK-566`; quyết định breaking change Shadow DOM |
| **Blocks** | Cô lập CSS plugin; theme thống nhất |

## 1. Mục tiêu

Chuyển host plugin sang Open Shadow DOM, truyền theme qua CSS custom properties và bridge event/route/i18n, loại bỏ rò rỉ style.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/frontend/shared/plugin-host/web-component-loader/` | Attach Open Shadow Root, style/theme bridge |
| `src/frontend/shared/plugin-host/module-federation-loader/` | Mount vào shadow root; event bridge |
| `src/frontend/shared/styles/` | CSS variables token |
| `plugins/*/web/` | Plugin tương thích Shadow DOM |

## 3. Tiêu chí hoàn thành

- [ ] Host dùng Open Shadow DOM; plugin mount/render đúng.
- [ ] Theme sáng/tối, màu, spacing, radius qua CSS variables; không hardcode.
- [ ] Style plugin không rò ra host và ngược lại.
- [ ] Route/event/notify/resize/i18n hoạt động xuyên shadow boundary.
- [ ] Overlay/drawer/context menu hiển thị đúng (portal hoặc trong shadow).
- [ ] QA dual-mode PASS; 0 `console.error`.

## 4. Kiểm chứng

- Kiểm tra computed style trước/sau; chạy plugin mẫu; chụp ảnh desktop/mobile.
- Ghi baseline/kết quả; không viết `.spec.ts`.

## 5. Ghi chú

- Chỉ dùng Open Shadow DOM, không Closed, để QA/automation truy cập.
- Giữ stable ID trong shadow root theo chuẩn.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-59 | PM |
