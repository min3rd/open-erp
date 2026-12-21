# [BUG-765] (Mục 9) Phiên đăng nhập ngắn — cứ 15 phút bị đăng xuất

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-765 / Bug auth/session (Core + shared/web/mobile) / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **High** / **Verified — Done** — QA 8.0 API 10/10 Pass, browser Fail do `BUG-772` → FIX1 `BUG-772` Verified — Done; QA 8.1 `R5-F10` desktop 5/5 Pass + mobile Not Run (PM gate `REV-S13-006` Owner-directed) |
| Owner/agent / reviewer | `sdlc-ba`/`sdlc-architect` (policy phiên) → `sdlc-developer` / `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `486e18f5` |
| depends_on / blocks / parent | `TASK-772` (policy) / `TASK-773`/`TASK-774`, `TASK-779`/`TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mô tả (nguyên văn người dùng)

> “Lỗi phiên đăng nhập ngắn thế, cứ 15 phút bị thoát ra rồi????”

Hiện trạng đã đọc sơ bộ:
- Backend `JwtTokenService.generateAccessToken` đặt `expiresIn(Duration.ofMinutes(15))`; `application.properties` có `smallrye.jwt.new-token.lifespan=900` (15 phút). Refresh token 7 ngày (`generateRefreshToken`), `SessionManager` Redis TTL 7 ngày, endpoint `POST /api/v1/auth/refresh` có tồn tại.
- Web `auth.interceptor.ts` chỉ refresh khi request nhận 401; `auth.guard.ts` cho qua nếu còn refresh token; mobile `auth.interceptor.ts` tương tự. Cần BA/Architect điều tra nguyên nhân thực tế bị thoát sau 15 phút (refresh có chạy không, token response trả thiếu `refresh_token`, endpoint refresh bị chặn bởi filter/401, hay guard/nơi khác clear session, hay `AuthService.refresh` không được gọi khi idle/route change) và chốt policy: access token ngắn + refresh/sliding session đủ dài theo chuẩn bảo mật, không bắt người dùng đăng nhập lại mỗi 15 phút; xử lý cả web + mobile; ghi cấu hình config-driven.

## 2. Kiểm chứng

Theo quyết định `ADR-S13-010`/DES và `CONF-S13-005` (AC-S13-005-09); developer bổ sung test backend cho refresh/sliding (PostgreSQL+Redis thật) và kiểm end-to-end; QA kiểm thực tế luồng refresh/sliding (mô phỏng access token hết hạn/refresh, không chỉ đọc config), đăng nhập lại/không bị out sau thời điểm 15 phút khi còn hoạt động, logout vẫn thu hồi đúng; desktop + mobile. Xác nhận trong `TASK-781`.


## PM closure — 2026-12-19

- QA 8.0 API 10/10 Pass, browser Fail do `BUG-772` → FIX1 `BUG-772` Verified — Done; QA 8.1 `R5-F10` desktop 5/5 Pass + mobile Not Run. PM gate `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending); không commit/push.
