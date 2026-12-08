# FEAT-67 — Chế độ `SINGLE_COMPANY`: seed một tenant, ẩn đa tenant, support mode

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / severity / trạng thái | FEAT-67 / Sprint 20 / High / **Done (QA — local acceptance 1.2)** |
| Owner / reviewer / cập nhật | `sdlc-developer` / `sdlc-architect` + QA / 2026-12-07 |
| Input / dependency | `CONF-S20-001` 1.1 (Q2, Q3, Q14); `ADR-S20-001` 1.0; `DES-DB-S20-001` 1.0; `DES-API-S20-001` 1.0; `DES-UI-S20-001` 1.0 / `FEAT-65` |

## 1. Nhu cầu và phạm vi

Là công ty nhỏ chạy on-premise, tôi muốn hệ thống tạo đúng một tenant công ty và một admin, ẩn toàn bộ quản trị đa tenant khỏi người dùng thường, nhưng vẫn giữ `tenant_id`/RLS và đường hỗ trợ kỹ thuật có audit. Trong phạm vi: deployment mode `SAAS`/`SINGLE_COMPANY`, seed first-run, chặn tenant thứ hai, ẩn tenant switcher/platform portal, API trả 403 đúng quyền, support mode CLI có TTL + audit, chuyển mode có kiểm tra. Ngoài phạm vi: bỏ RLS, fork schema, mật khẩu master dùng chung.

## 2. AC và truy vết

| AC đầy đủ | Given/When/Then | Design/version | Test case/evidence |
| :--- | :--- | :--- | :--- |
| `CONF-S20-001/AC-S20-04` | First-run tạo đúng 1 tenant `BUSINESS` ACTIVE + 1 `TENANT_ADMIN`; đăng nhập được; rerun không trùng/không đổi mật khẩu; empty state không lỗi | `DES-DB-S20-001` §4; `DES-API-S20-001` §3.1–3.2; `DES-UI-S20-001` §4–5 | Not Run |
| `CONF-S20-001/AC-S20-05` | Người dùng thường không thấy tenant switcher/platform; route/API platform 403; RLS cross-tenant Pass; đăng ký tenant 2 bị từ chối + audit; support mode qua CLI TTL/audit; chuyển mode đúng điều kiện | `DES-DB-S20-001` §3.1–3.2, §7; `DES-API-S20-001` §3.4, §3.6; `DES-UI-S20-001` §7 | Not Run |

## 3. Task con có file riêng

| ID/link file | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-588](./TASK-588_single_company_mode_seed_and_registration_guard.md) | `sdlc-developer` | `DES-DB-S20-001`, `DES-API-S20-001` | `src/backend/**` (deployment/first-run theo DES), `src/backend/src/main/resources/db/migration/**` | **Done (QA — 1.2)** |
| [TASK-589](./TASK-589_single_company_ui_support_mode_audit.md) | `sdlc-developer` | `TASK-588`, `DES-UI-S20-001` | `src/frontend/web/**`, `src/frontend/shared/**`, `src/backend/**` (support CLI/audit) | **Done (QA — 1.2)** |

## 4. Bàn giao

Migration mới theo `DES-DB-S20-001` (deployment_settings, support_sessions), API setup/context/support, UI shell single-company; test backend trên PostgreSQL/Redis thật; QA Desktop + Mobile 390×844. Không đánh Done nếu RLS/cross-tenant chưa được kiểm.

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. BUG-316 In Review, BUG-320. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.

## PM Gate — 2026-12-08 (D3)

- QA canonical `TR-S20-001` 1.2 **PASS — local acceptance scope** theo `CONF-S20-001` 1.2 §4.3; LAS-01…LAS-08 Pass; **0 Critical/High/Medium/Low mở**.
- Task con đã chuyển `Done (QA — 1.2)`; phần VM Linux/HTTPS thật/air-gap/upgrade/rollback/browser/SaaS ghi `Not Run` và chuyển backlog production hardening tại `REV-S20-001` 1.2 §3.
- Sprint **Ready for Owner Acceptance**, **chưa đóng**; customer acceptance Pending.
