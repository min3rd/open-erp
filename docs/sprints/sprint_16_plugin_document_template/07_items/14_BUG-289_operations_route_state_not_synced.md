# BUG-289: Màn hình vận hành mất filter/trang/drawer khi F5

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-289` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Route-driven state |
| **Mức độ** | `Medium` — có workaround thao tác lại |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.0 (2026-12-06): drawer/filter/page/size/sort lên URL, F5 mở lại đúng drawer ở outputs/emails/batch. Riêng hiển thị select size toolbar sau F5 tách theo dõi tại `BUG-295` (`Medium`) |
| **Owner** | Developer Agent |
| **Phát hiện** | QA live TR-S16-001 3.0 |
| **Bằng chứng** | URL không đổi khi mở drawer; search mất sau reload |

## 1. Hiện tượng

Ba màn hình vận hành dùng `signal()` cục bộ thay vì query URL:

- `/outputs`: search, format, action, page, size, sort, drawer chi tiết.
- `/emails`: filter, page, size, drawer chi tiết.
- `/batch-jobs`: filter, page, size, drawer lỗi.

Khi mở drawer bằng double-click, URL không thêm `?drawer=...&...`; F5 đóng drawer và reset filter/trang. Riêng tab Cài đặt (`settingsTab=sod`) sống sót qua F5.

## 2. Kỳ vọng

Mọi filter/search/page/size/sort/drawer phải đồng bộ hai chiều lên URL và khôi phục sau F5/Back/Forward:

```text
/settings/apps/document-template/outputs?q=HR&format=PDF&page=1&size=50&drawer=output&snapshotId=...
/settings/apps/document-template/emails?status=SENT&page=0&drawer=email&emailLogId=...
/settings/apps/document-template/batch-jobs?jobType=MERGED_PDF&drawer=job&jobId=...
```

## 3. Hướng sửa

- Đọc query trong `ngOnInit` của từng component.
- Dùng `DoctplRouteService.patchQuery()` khi filter/page/sort/drawer thay đổi.
- Mở drawer theo `drawer` + ID trên URL; đóng drawer xoá query tương ứng.
- Giữ `settingsTab` hiện có làm mẫu.

## 4. Kiểm chứng đề xuất

- Mở drawer outputs/emails/batch → URL có query; F5 mở lại đúng drawer.
- Đổi search/filter/page → F5 giữ nguyên; Back/Forward khôi phục từng bước.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Phát hiện trong QA live | QA/QC |
| 0.2 | 2026-12-06 | Developer triển khai trong `TASK-551`; thêm URL/selector kiểm chứng; trạng thái `In Review` | Developer |
| 0.3 | 2026-12-06 | QA retest 4.0: `outputs` `?drawer=output&snapshotId`, `emails` `?drawer=email&emailLogId`, `batch` `?drawer=job&jobId`; search/page/sort/F5 Pass. Đóng `Done (QA)`; select size toolbar tách `BUG-295` | QA/QC |
