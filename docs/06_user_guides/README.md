# Hướng Dẫn Sử Dụng Phần Mềm (User Guides)

Thư mục này chứa toàn bộ các tài liệu hướng dẫn sử dụng dành cho khách hàng doanh nghiệp (Tenant Admin) và nhân viên nghiệp vụ (End-Users).

## Quy Định Bắt Buộc Khi Viết Hướng Dẫn Sử Dụng
1. **Bắt buộc có hình ảnh trực quan (Visual-First Rule)**:
   - Mỗi bước thao tác quan trọng **bắt buộc phải có hình ảnh chụp màn hình (screenshots)** hoặc biểu đồ trực quan minh họa vị trí nút bấm, trường nhập liệu, và kết quả hiển thị.
   - Tuyệt đối nghiêm cấm viết tài liệu chỉ toàn text mà không có hình ảnh.
2. **Lưu trữ hình ảnh**:
   - Tất cả hình ảnh minh họa được lưu tại thư mục con: `assets/<mã_tính_năng>/` (Ví dụ: `assets/sales/create_order_step1.png`).
3. **Mẫu tài liệu chuẩn**:
   - Sử dụng mẫu [TEMPLATE.md](TEMPLATE.md) để soạn thảo.
4. **Quy ước đặt tên theo thứ tự Sprint (Bắt buộc)**:
   - Tên file phải có tiền tố `sprint_XX_` để người đọc biết thứ tự đọc theo Sprint: `<sprint_XX>_<tên_nghiệp_vụ>_user_guide.md`.
   - Ví dụ: `sprint_01_core_iam_user_guide.md`, `sprint_02_sales_user_guide.md`.

---

## Thứ Tự Đọc Hướng Dẫn Theo Sprint

| Thứ Tự | Mã | Tài Liệu | Hình Ảnh |
| :---: | :--- | :--- | :--- |
| **1** | **UG-01** | [Sprint 01 - Core IAM: Định danh, Đăng nhập & Quản lý tài khoản](sprint_01_core_iam_user_guide.md) | [`assets/sprint_01_core_iam/`](assets/sprint_01_core_iam/) (25 ảnh) |
| **2** | **UG-02** | [Sprint 02 - Super Admin, Phân quyền chức năng & Phân quyền dữ liệu](sprint_02_superadmin_rbac_user_guide.md) | [`assets/sprint_02_superadmin_rbac/`](assets/sprint_02_superadmin_rbac/) (27 ảnh) |
| **3** | **UG-03** | [Sprint 03 - Plugin Manager, Marketplace & Plugin Host](sprint_03_plugin_manager_user_guide.md) | [`assets/sprint_03_plugin_manager/`](assets/sprint_03_plugin_manager/) (21 ảnh) |
| **6** | **UG-06** | [Sprint 06 - Plugin UI extension & Catalog Web Component](sprint_06_plugin_ui_extension_user_guide.md) | [`assets/sprint_06/`](assets/sprint_06/) (13 ảnh desktop + mobile) |
| **8** | **UG-08** | [Sprint 08 - Biểu mẫu động (Form Builder) & Quy trình phê duyệt (Workflow Engine)](sprint_08_form_workflow_user_guide.md) | [`assets/sprint_08/`](assets/sprint_08/) (12 ảnh desktop + mobile) |
| **12** | **UG-12** | [Sprint 12 - Office WebApp: Word, Excel, PDF & Mobile Viewer](sprint_12_office_webapp_user_guide.md) | [`assets/sprint_12/`](assets/sprint_12/) (9 ảnh desktop + mobile) |
| **14** | **UG-S14-CRM-001** | [Sprint 14 - CRM: Khách hàng 360, Bán hàng, Công nợ, RMA & CSKH](sprint_14_crm_user_guide.md) | **Chưa có ảnh** — Draft 1.0 (Dev handoff `TASK-812`); ảnh nghiệm thu bổ sung từ `TR-S14-001` canonical sau QA `TASK-813` (QA/independent reviewer Pending) |
| **22** | **UG-S22-001** | [Sprint 22 - Modular Monolith SME: Quản trị phân hệ, Module UI, Form công khai & Quy trình](sprint_22_modular_monolith_user_guide.md) | [`assets/sprint_22/`](assets/sprint_22/) (16 ảnh Desktop + Mobile từ TR-S22-001 1.1, guide 1.1 theo TR 1.3 + REV 1.1) |

> Các Sprint tiếp theo sẽ được bổ sung với tiền tố `sprint_04_`, `sprint_05_`... để giữ đúng thứ tự đọc tuần tự.

## Cập nhật kiến trúc Modular Monolith SME (Sprint 22 — 2026-12-17)

- Từ Sprint 22, các mục trong bảng trên là **lịch sử Sprint 01–21**; thuật ngữ "Plugin Manager/plugin" tương ứng được thay bằng **module in-process** và màn hình quản trị module `/settings/modules` (tenant) / `/platform/modules` (platform). Hướng dẫn hiện hành cho quản trị module, module UI, form công khai và quy trình là [User Guide Sprint 22](sprint_22_modular_monolith_user_guide.md) (Final 1.1 theo `TR-S22-001` 1.3 + `REV-S22-001` 1.1: QA PASS 1.3, PM DoD PASS — đủ điều kiện đóng Sprint; còn `BUG-712` Low → Sprint 23, F-09 Blocked baseline BUG-186; nghiệm thu người dùng/A-S22/Q-S22 Pending; hạ tầng SME 4 container đã kiểm chứng thật `npm run sme:up`).
- Khi viết guide mới, dùng route `/api/v1/<module-path>` và `#module-admin-*` / `#platform-modules-*` / `#module-screen-*` thay cho route/prefix plugin cũ; tham chiếu [TEMPLATE.md](TEMPLATE.md), [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 và [DES-UI-S22-001](../sprints/sprint_22_modular_monolith/06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md).
