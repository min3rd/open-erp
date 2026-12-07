# REFACTOR-1: Chuyển `ErrorCode` từ hằng String sang Enum và đồng bộ TypeScript

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `REFACTOR-1` |
| **Thuộc Feature** | [FEAT-61](./FEAT-61_error_code_enum.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Refactor / API contract & type safety |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; ErrorCode string→enum (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend/frontend) |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-61](./FEAT-61_error_code_enum.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [DES-API-S19-001](../06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md) (dự kiến) |
| **Depends on** | `CONF-S19-001`; `ADR-S19-003`; `DES-API-S19-001` |
| **Blocks** | Hợp đồng lỗi frontend/backend; test contract |

## 1. Mục tiêu

Thay `public final class ErrorCode` chứa hằng `String` bằng enum định kiểu, giữ nguyên chuỗi JSON `UPPER_SNAKE_CASE`, đồng bộ enum TypeScript 1-1 và cập nhật toàn bộ consumer Core.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/java/com/vn9melody/openerp/core/api/ErrorCode.java` | Enum + `@JsonValue`/`name()` |
| `src/backend/src/main/java/com/vn9melody/openerp/core/api/ApiException.java` | Nhận enum; tương thích constructor cũ nếu cần |
| `src/backend/src/main/java/com/vn9melody/openerp/modules/**` | Thay tham chiếu hằng String |
| `src/frontend/shared/enums/` hoặc vị trí enum hiện hữu | Enum TS parity |
| `docs/08_developer_guides/coding_standards.md` | Quy ước mã lỗi |

## 3. Tiêu chí hoàn thành

- [ ] Không còn mã lỗi Core khai báo dạng String rải rác; enum là nguồn duy nhất.
- [ ] JSON `code` vẫn `UPPER_SNAKE_CASE`; 4 khuôn mẫu response không đổi.
- [ ] Enum TS đồng bộ 1-1; có kiểm tra/build fail khi lệch.
- [ ] `errors[].code`, `params` không hardcode tiếng Việt.
- [ ] Test contract/API PASS trên PostgreSQL/Redis thật; plugin gửi mã String cũ vẫn tương thích trong giai đoạn chuyển đổi.
- [ ] Không đổi HTTP status ngoài AC.

## 4. Kiểm chứng

- Chạy backend test + test contract; so sánh payload trước/sau.
- Grep xác nhận không còn hằng String mã lỗi trong Core.
- Build Web/Mobile nếu enum TS được dùng; ghi baseline/kết quả.

## 5. Ghi chú

- Có thể giữ adapter parse String → enum để tương thích plugin.
- Không gộp thêm mã lỗi nghiệp vụ mới nếu không có AC.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo refactor từ FEAT-61 | PM |
