# BUG-291: Nút làm mới trên Mobile nhỏ hơn 40px

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-291` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Mobile accessibility |
| **Mức độ** | `Low` — vùng chạm thiếu 4-6px |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.0 (2026-12-06): các nút Làm mới đạt 40×40; control khác còn <40px được tách theo dõi tại `BUG-297` (`Medium`) |
| **Owner** | Developer Agent |
| **Phát hiện** | QA live TR-S16-001 3.0 |
| **Bằng chứng** | CDP 390×844: nút refresh 36×40 và 34×40 |

## 1. Hiện tượng

Đo tại viewport `390×844`, các nút làm mới trong plugin có kích thước nhỏ hơn chuẩn touch target 40px:

| Màn hình | Kích thước |
| :--- | :--- |
| Kho mẫu / danh sách | 36×40 |
| Danh sách vận hành | 34×40 |

Nút thu gọn sidebar 28×28 thuộc Core, không tính trong bug này.

## 2. Kỳ vọng

Mọi nút thao tác trong plugin đạt tối thiểu `40×40px` trên Mobile.

## 3. Hướng sửa

Đổi class `h-9 w-9` / `h-8` của nút refresh thành `h-10 w-10` hoặc thêm `min-h-10 min-w-10`; kiểm tra lại tại 390×844.

## 4. Kiểm chứng đề xuất

- CDP 390×844: không còn phần tử plugin nào `<40px`; `scrollWidth == innerWidth == 390`.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Phát hiện trong QA live | QA/QC |
| 0.2 | 2026-12-06 | Developer triển khai trong `TASK-551`; thêm URL/selector kiểm chứng; trạng thái `In Review` | Developer |
| 0.3 | 2026-12-06 | QA retest 4.0: đo 390×844, nút Làm mới ≥40×40; đóng `Done (QA)`. Control khác (tab/columns/new 28–38px) tách `BUG-297` | QA/QC |
