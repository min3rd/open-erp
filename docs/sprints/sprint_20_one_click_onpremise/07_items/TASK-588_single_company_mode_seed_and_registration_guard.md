# TASK-588 — Backend `SINGLE_COMPANY`: mode, first-run seed một tenant/admin, chặn tenant thứ hai

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-588 / Task / Sprint 20 |
| Severity / trạng thái | High / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (Q2, Q3); `ADR-S20-001` 1.0; `DES-DB-S20-001` §3.1, §4; `DES-API-S20-001` §3.1–3.4 |
| depends_on / blocks / parent | `DES-DB-S20-001`, `DES-API-S20-001` / `TASK-589`, `TASK-595` / [FEAT-67](./FEAT-67_single_company_deployment_mode.md) |
| Write scope / baseline | `src/backend/**` phần deployment/first-run theo DES; `src/backend/src/main/resources/db/migration/**`; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Triển khai deployment mode `SAAS`/`SINGLE_COMPANY`, bảng `deployment_settings`/`support_sessions`, API setup status/first-run/context, seed đúng một tenant `BUSINESS` + một `TENANT_ADMIN`, chặn đăng ký tenant thứ hai, kiểm tra chuyển mode. Giữ `tenant_id`/RLS và không fork schema.

## 2. Các thao tác

- [ ] Migration mới theo `DES-DB-S20-001` §3 (không sửa migration cũ; đăng ký Entity Registry nếu bảng mới thuộc Core).
- [ ] Mode resolver an toàn; từ chối `SAAS → SINGLE_COMPANY` khi không đúng một tenant BUSINESS.
- [ ] First-run transaction idempotent: 1 tenant ACTIVE + 1 admin; rerun không trùng/không đổi mật khẩu.
- [ ] Chặn public tenant registration ở `SINGLE_COMPANY` bằng code nghiệp vụ + audit.
- [ ] API 4 khuôn mẫu, `code` UPPER_SNAKE_CASE, DTO mạnh; không hardcode tiếng Việt trong `errors`.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-04 Pass backend trên PostgreSQL/Redis thật (không H2).
- [ ] AC-S20-05 phần API/RLS/registration/support: cross-tenant 0 dòng; route platform 403.
- [ ] Test JUnit/RestAssured trên DB thật; ghi lệnh/kết quả.
- [ ] Reviewer xác nhận; UI do TASK-589.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| First-run API | **Blocked — Not Implemented** | Chưa có `deployment_settings`/`support_sessions`, setup status/first-run/context API; không có migration mới |
| Registration guard/RLS | **Blocked — Not Implemented** | `SINGLE_COMPANY` mode flag chưa chặn đăng ký tenant thứ hai; RLS hiện có vẫn giữ nguyên |
| Seed one tenant + admin | **Not Run** | Phụ thuộc first-run API; installer chưa gọi |
| Lý do | Phase A (FEAT-68 Critical) được ưu tiên; TASK-588 vượt thời lượng phiên. Không tuyên bố Pass. | — |

## 4. Bàn giao và lịch sử

Migration, API, test output, giới hạn. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-67/G3 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. BUG-316 In Review, BUG-320. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
