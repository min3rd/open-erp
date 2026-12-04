# FEAT-53: Mở mọi tệp trong hệ thống bằng Office WebApp trong tab mới

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-53` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Feature (System-wide file open integration) |
| **Ưu tiên** | High |
| **Trạng thái** | ✅ `Done` — QA `2026-12-03` ([TR-S12-013](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Owner** | Developer Agent / QA Agent |
| **Tài liệu nguồn** | [00_READING_GUIDE.md](../00_READING_GUIDE.md), [DES-ARCH-S12-001](../06_designs/arch/01_DES-ARCH-S12-001_components_and_flows.md) |

> **Cập nhật 2026-12-04:** hành động mở Office được đóng gói thành component dùng chung `<app-file-row>` (`TASK-550`): plugin chỉ truyền tên tệp + URL/docId hoặc resolver signed URL; nút icon-only + tooltip, tự ẩn khi plugin Office chưa bật. File Hub trong Office mở tài liệu tại chỗ, tab mới chỉ qua Context Menu (`BUG-278`).

---

## 1. Mục tiêu

Khi plugin `office-webapp` được tenant kích hoạt:

1. Mọi tệp Office đang có trong hệ thống (kho tài liệu Office và tài liệu của plugin Employee) đều mở được bằng một thao tác nhấn.
2. Tệp mở trong **tab trình duyệt mới**, tab hiện tại (và bản nháp chưa lưu) không bị thay thế.
3. URL deep-link ổn định: `?docId=&version=` cho kho Office, `?fileUrl=&fileName=` cho tệp cùng origin.
4. Không plugin nào gọi REST API của plugin khác: chỉ mở URL của Office, Office tự tải tệp bằng phiên người dùng.
5. Nút **Mở bằng Office** chỉ hiện khi plugin Office có trong `ui-manifest` (đã kích hoạt và user có quyền).

## 2. Task con

| Task ID | Tên | Trạng thái | File |
| :--- | :--- | :--- | :--- |
| `TASK-549` | Deep-link mở tệp, File Hub toàn hệ thống, tab mới & tích hợp Employee Documents | ✅ `Done` (QA 2026-12-03) | [TASK-549](./TASK-549_system_wide_file_open_in_office_new_tab.md) |

## 3. Tiêu chí nghiệm thu cấp Feature

- [x] AC-53-01 File Hub liệt kê toàn bộ tài liệu Office của tenant, giữ filter/sort/column/page trên URL.
- [x] AC-53-02 Nhấn một dòng trong File Hub mở tab mới `?docId=&version=`; tab hiện tại giữ nguyên.
- [x] AC-53-03 Deep-link `?docId` mở đúng tài liệu và phiên bản trong tab mới.
- [x] AC-53-04 Deep-link `?fileUrl=&fileName=` mở tệp cùng origin (tài liệu Employee) mà không gọi API chéo plugin.
- [x] AC-53-05 Nút “Mở bằng Office” chỉ hiện khi plugin Office đã kích hoạt; ẩn khi chưa kích hoạt.
- [x] AC-53-06 0 `console.error`; không thay đổi dữ liệu tab hiện tại khi mở tab mới.
- [x] AC-53-07 Tệp ngoài allowlist Office (ảnh, zip, …) không hiện nút mở.
- [x] AC-53-08 Link tệp Office cùng origin trong Core được chặn tải xuống và mở bằng Office ở tab mới; có `data-office-ignore` để opt-out.

## 4. Ngoài phạm vi

- Tệp đính kèm của form public (không có phiên tenant) — chỉ tải xuống.
- Chỉnh sửa trực tiếp ngược vào storage của plugin nguồn; khi lưu, Office tạo bản trong kho Office hoặc lưu theo quyền hiện có.
- Mở nhiều tệp trong cùng một cửa sổ dạng tab nội bộ; mỗi tệp là một tab trình duyệt.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-03 | Thêm cơ chế mở tệp toàn hệ thống bằng tab mới; deep-link `docId`/`fileUrl`; tích hợp Employee Documents | Chủ dự án; TR-S12-013 |
