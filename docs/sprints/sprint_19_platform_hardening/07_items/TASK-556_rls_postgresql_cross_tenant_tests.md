# TASK-556: Test PostgreSQL thật cho RLS và truy vấn chéo tenant

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-556` |
| **Thuộc Feature** | [FEAT-54](./FEAT-54_tenant_isolation_rls.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Integration test |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; RLS cross-tenant PostgreSQL tests 5/5 (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend) |
| **Reviewer** | QA/QC; Architect |
| **Nguồn** | [FEAT-54](./FEAT-54_tenant_isolation_rls.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `TASK-555` |
| **Blocks** | QA sign-off RLS; mở Tranche 2 |

## 1. Mục tiêu

Chứng minh bằng test tự động trên PostgreSQL thật rằng tenant A không đọc/ghi được dữ liệu tenant B, kể cả khi gọi SQL trực tiếp hoặc dùng connection pool.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/test/java/com/vn9melody/openerp/tenantisolation/` | Test RLS, GUC, fail-closed |
| `src/backend/src/test/resources/` | Dữ liệu seed 2 tenant; không H2 |
| `docs/sprints/sprint_19_platform_hardening/08_testing/` | Handoff test cho QA |

## 3. Tiêu chí hoàn thành

- [ ] Test positive: tenant A đọc/ghi đúng dữ liệu của A khi có GUC.
- [ ] Test negative: tenant A không đọc/ghi được dữ liệu B qua repository, native query và SQL trực tiếp.
- [ ] Test fail-closed: thiếu GUC trả lỗi, không trả toàn bộ bảng.
- [ ] Test platform scope: đường quản trị có kiểm soát, có audit, không dùng để đọc chéo tùy tiện.
- [ ] Test connection pool: 2 request liên tiếp tenant khác nhau không rò GUC.
- [ ] Chạy trên PostgreSQL + Redis thật; ghi baseline/lệnh/kết quả.

## 4. Kiểm chứng

- `mvn -f src/backend/pom.xml test` với PostgreSQL thật; test class RLS phải fail nếu policy bị gỡ.
- Ghi rõ số test, môi trường, dữ liệu seed, thời điểm; không dùng mock DB.

## 5. Ghi chú

- Không thay thế browser QA; đây là bằng chứng backend.
- Test phải deterministic, không phụ thuộc thứ tự tenant seed.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task từ FEAT-54 | PM |
