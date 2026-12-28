# [ID] Tên tài liệu

> Copy vào bước SDLC phù hợp, đặt tên theo [chuẩn tài liệu](../../../.agents/rules/documentation_standards.md). Thay mọi placeholder trước review.
>
> **Biểu mẫu chuyên biệt cho 2 Điểm Review trọng tâm của Chủ dự án:**
> - Bước 02 (`ANL` — Điểm Review 1): dùng [BA_ANALYSIS_TEMPLATE.md](./BA_ANALYSIS_TEMPLATE.md) (luồng nghiệp vụ chi tiết theo từng thao tác `FLxx-Syy`).
> - Bước 06 (`DES-UI` — Điểm Review 2): dùng [SA_UI_DESIGN_TEMPLATE.md](./SA_UI_DESIGN_TEMPLATE.md) (thiết kế từng màn hình và từng nút bấm ánh xạ 1-1 theo `FLxx-Syy`).

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | <TYPE-SXX-NNN> / <loại> / <sprint> |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / YYYY-MM-DD |
| Owner / reviewer | <owner cụ thể> / Chưa review |
| Đầu vào | <link + ID/phiên bản; nguồn xác nhận nếu có> |
| Đọc trước / đọc tiếp | <link và mục tiêu đọc> |

## 1. Mục đích và bối cảnh

Người đọc là ai, cần biết gì trước; tài liệu giúp họ quyết định/làm được gì.

## 2. Phạm vi và nguồn yêu cầu

In-scope/out-of-scope, nguồn yêu cầu, giả định và câu hỏi mở; dẫn AC/BR liên quan.

## 3. Luồng và quyết định

Giải thích từ nghiệp vụ tới giải pháp; so sánh phương án và lý do. Đánh nhãn Quy định/Đã triển khai/Đề xuất/Chưa kiểm chứng.

## 4. Contract hoặc hướng dẫn chi tiết

DB/API/UI theo loại tài liệu; hoặc thao tác/lệnh cho guide. Dẫn code/config, ví dụ, lỗi và giới hạn; không dùng ví dụ thay đặc tả.

## 5. Kiểm chứng và bàn giao

Baseline, môi trường, phương pháp, actual/expected, kết quả Not Run/Pass/Fail/Blocked, artifact link. Phần không áp dụng ghi N/A có lý do.

## 6. Vấn đề mở và đọc tiếp

Owner, việc tiếp, blocker và link tiếp theo.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | YYYY-MM-DD | Bản nháp | Chưa review |
