# FEAT-61: Chuyển `ErrorCode` từ hằng String sang Enum định kiểu

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-61` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Type safety & API contract |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; ErrorCode enum; 0 High (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend/frontend) |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G6; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [ADR-S19-003](../05_solutions/05_ADR-S19-003_error_code_enum.md); [DES-API-S19-001](../06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md) |
| **AC liên quan** | `AC-S19-22` |
| **Depends on** | `CONF-S19-001`; `ADR-S19-003`; `DES-API-S19-001` |
| **Blocks** | `REFACTOR-1`; hợp đồng lỗi frontend/backend |

## 1. Mục tiêu

Loại bỏ `public static final String` cho mã lỗi/thành công, chuyển sang enum Java định kiểu và enum TypeScript tương ứng 1-1, giữ nguyên chuỗi JSON `UPPER_SNAKE_CASE` để không phá API hiện hữu.

## 2. Phạm vi

- Enum `ErrorCode` (hoặc tên tương đương) cho success/error; loại bỏ hằng String trùng lặp.
- Ánh xạ enum sang JSON string, validation, i18n key; enum TypeScript parity.
- Cập nhật `ApiException`, service/resource, test contract; không đổi hình dạng 4 khuôn mẫu response.
- Migration dần các module đang dùng String; ưu tiên Core.

## 3. Không thuộc phạm vi

- Đổi nội dung thông điệp i18n.
- Thêm mã lỗi nghiệp vụ mới ngoài nhu cầu hiện hữu.
- Đổi HTTP status hiện hữu nếu không có AC.

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [REFACTOR-1](./REFACTOR-1_error_code_string_to_enum.md) | Chuyển `ErrorCode` sang enum + parity TS + test | Blocked |

## 5. Tiêu chí hoàn thành

- [ ] Không còn khai báo mã lỗi dạng String rải rác trong Core; enum là nguồn duy nhất.
- [ ] JSON response vẫn trả `code` `UPPER_SNAKE_CASE`; client cũ không phải sửa.
- [ ] Enum TypeScript đồng bộ 1-1; build fail nếu lệch.
- [ ] Test contract cho 4 khuôn mẫu response PASS trên PostgreSQL/Redis thật.
- [ ] Không hardcode tiếng Việt trong `errors`.

## 6. Rủi ro

- Enum hóa toàn bộ mã lỗi có thể gây xung đột merge lớn.
- Serialization enum mặc định có thể đổi chữ hoa/thường; phải dùng `name()`/`@JsonValue`.
- Cần giữ tương thích với plugin đang gửi mã String.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT từ goal Chủ dự án | PM |
