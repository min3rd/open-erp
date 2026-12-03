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

> Các Sprint tiếp theo sẽ được bổ sung với tiền tố `sprint_04_`, `sprint_05_`... để giữ đúng thứ tự đọc tuần tự.
