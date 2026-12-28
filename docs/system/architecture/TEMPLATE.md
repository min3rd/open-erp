# [MÃ_TÍNH_NĂNG] Thiết Kế Kiến Trúc Hệ Thống (Architecture Design)

- **Tính năng**: [Tên tính năng]
- **Phụ trách**: Solution Architect Agent
- **Ngày lập**: YYYY-MM-DD

---

## 1. Sơ Đồ Kiến Trúc Thành Phần (Component Architecture)
```mermaid
graph TD
    Client[Web / Mobile Client] --> API Gateway
    API Gateway --> ServiceA[Module Service]
    ServiceA --> DB[(Database)]
    ServiceA --> Cache[(Redis Cache)]
```

---

## 2. Luồng Xử Lý (Sequence Diagram)
```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Frontend
    participant Backend
    participant DB

    User->>Frontend: Thao tác gửi dữ liệu
    Frontend->>Backend: Gửi Request API
    Backend->>DB: Truy vấn / Lưu trữ dữ liệu
    DB-->>Backend: Kết quả
    Backend-->>Frontend: Trả về Response
    Frontend-->>User: Hiển thị giao diện hoàn tất
```

---

## 3. Quản Lý Trạng Thái & Luồng Dữ Liệu (State Machine / Data Flow)
- Liệt kê các trạng thái (States): `Draft` -> `Pending_Approval` -> `Approved` -> `Completed` / `Cancelled`.
- Điều kiện chuyển trạng thái (Transitions & Triggers).

> **Lưu ý thiết kế giao diện (Điểm Review 2):** Tài liệu kiến trúc không thay thế đặc tả màn hình/nút bấm. Khi chuyển sang thiết kế UI chi tiết (`06_designs/ui/`), SA bắt buộc dùng [SA_UI_DESIGN_TEMPLATE.md](../templates/SA_UI_DESIGN_TEMPLATE.md) để ánh xạ 1-1 từng thao tác BA (`FLxx-Syy`) sang từng màn hình (`SCR-*`), nút bấm (`ACT-*`) và `#id` ổn định.
