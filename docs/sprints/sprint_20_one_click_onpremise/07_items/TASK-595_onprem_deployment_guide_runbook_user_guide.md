# TASK-595 — Deployment guide on-prem, operator runbook, user guide first-run

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-595 / Task / Sprint 20 |
| Severity / trạng thái | High / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / PM + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (AC-S20-11, AC-S20-12); toàn bộ DES Sprint 20 |
| depends_on / blocks / parent | `TASK-584…594` / QA docs / [FEAT-70](./FEAT-70_onprem_documentation_and_qa.md) |
| Write scope / baseline | `docs/07_deployment_guides/**`, `docs/06_user_guides/**`, `docs/08_developer_guides/**`; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Viết deployment guide on-premise (yêu cầu host, online/offline, cấu hình, TLS, first-run, vận hành), operator runbook (install/backup/restore/upgrade/rollback/doctor/renew TLS), user guide first-run có ảnh, và cập nhật developer guide cho build bundle. Không sửa reading guide Sprint 20 (PM sở hữu).

## 2. Các thao tác

- [ ] Deployment guide: điều kiện, lệnh thật, thời gian kỳ vọng, topology, offline bundle, troubleshooting.
- [ ] Operator runbook: từng lệnh + rollback + xử lý mất secret/passphrase.
- [ ] User guide first-run: đăng nhập, empty state, mời user; ảnh do QA/dev chụp, nhúng trong guide.
- [ ] Developer guide: build bundle 9 plugin, guard, version pin, chạy local.
- [ ] Link chéo đúng; không hardcode path máy cá nhân/secret.

## 3. Tiêu chí và kiểm chứng

- [ ] `check-docs` Pass; không link gãy.
- [ ] Guide khớp lệnh/flag thực tế của TASK-584…594.
- [ ] User guide có ảnh first-run; PM document review.
- [ ] Reviewer xác nhận; phần chưa có môi trường ghi rõ.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `check-docs` | **Not Run** (không sửa docs ngoài item; không thêm guide) | — |
| Guide/runbook review | **Not Run** | — |
| Lý do | Phase A/B kỹ thuật ưu tiên; docs người dùng cần số đo VM + ảnh first-run từ QA (TASK-588/589) nên chưa thể viết đúng. | — |

## 4. Bàn giao và lịch sử

Files docs, kết quả `check-docs`, danh sách ảnh. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-70/G6 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. guide có; user guide thiếu ảnh; AC-S20-12 Fail. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
