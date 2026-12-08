# TASK-589 — UI single-company, ẩn đa tenant, support mode CLI có TTL + audit

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-589 / Task / Sprint 20 |
| Severity / trạng thái | High / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (Q2, Q14); `DES-UI-S20-001` §3–11; `DES-API-S20-001` §3.6 |
| depends_on / blocks / parent | `TASK-588` / `TASK-595`, QA / [FEAT-67](./FEAT-67_single_company_deployment_mode.md) |
| Write scope / baseline | `src/frontend/web/**`, `src/frontend/shared/**`, `src/backend/**` phần support CLI/audit; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Ẩn tenant switcher/platform portal với người dùng thường trong `SINGLE_COMPANY`, giữ route 403 đúng quyền; wizard first-run tối giản 3 bước (tùy chọn) có `#id` ổn định; support mode bật bằng CLI `support-enable --ttl`, audit đầy đủ và không hiển thị cho tenant. Desktop bắt buộc, Mobile 390×844 cho đăng nhập/empty state.

## 2. Các thao tác

- [ ] Bootstrap deployment context; guard route; shell ẩn switcher/menu đa tenant.
- [ ] Wizard first-run 3 bước dùng `@shared`, i18n 100%, Zero-Emoji, route-driven state, `#id` theo `DES-UI-S20-001` §11.
- [ ] Login/forbidden/empty dashboard theo DES; không `console.error`.
- [ ] Support mode CLI + API; audit ai/khi nào/làm gì; TTL hết hạn tự tắt.
- [ ] Không viết `.spec.ts`; QA browser kiểm.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-04/05 phần UI Pass Desktop ≥1280px và Mobile 390×844, overflow 0, touch ≥40px.
- [ ] 0 `console.error`; route F5/Back/Forward giữ trạng thái.
- [ ] `npm run web:build` Pass; ID coverage cho phần tử AC.
- [ ] Reviewer xác nhận; môi trường thiếu ghi `Not Run`.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Web build | **Not Run** (không sửa UI trong phiên) | — |
| Browser Desktop/Mobile | **Not Run** | — |
| Support CLI TTL + audit | **Blocked — Not Implemented** | Chưa có `support-enable`/`support-sessions` |
| Ẩn tenant switcher/platform portal | **Blocked — Not Implemented** | Chưa có cờ `SINGLE_COMPANY` trong UI |

## 4. Bàn giao và lịch sử

Files, ảnh/log QA sẽ do QA chụp; dev ghi lệnh build. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-67/G3 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. web build Pass; browser Blocked. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
