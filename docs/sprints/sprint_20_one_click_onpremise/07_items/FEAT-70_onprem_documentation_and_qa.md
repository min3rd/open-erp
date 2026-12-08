# FEAT-70 — Tài liệu triển khai/vận hành on-premise và nghiệm thu QA

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / severity / trạng thái | FEAT-70 / Sprint 20 / High / **Done (QA — local acceptance 1.2; browser/VM Not Run)** |
| Owner / reviewer / cập nhật | `sdlc-developer` (docs) → `sdlc-qa` (nghiệm thu) / PM / 2026-12-07 |
| Input / dependency | `CONF-S20-001` 1.1 (AC-S20-11, AC-S20-12); toàn bộ DES Sprint 20 / `FEAT-65…69` |

## 1. Nhu cầu và phạm vi

Là khách hàng và người vận hành, tôi muốn deployment guide on-premise, operator runbook (install/backup/restore/upgrade/rollback/doctor/TLS), user guide first-run có ảnh và bằng chứng QA trên VM sạch, để bàn giao tự vận hành được. Trong phạm vi: `docs/07_deployment_guides/` guide on-prem, `docs/06_user_guides/` first-run, cập nhật developer guide; QA lập TP và một TR canonical. Ngoài phạm vi: tài liệu marketing/license.

## 2. AC và truy vết

| AC đầy đủ | Given/When/Then | Design/version | Test case/evidence |
| :--- | :--- | :--- | :--- |
| `CONF-S20-001/AC-S20-11` | Guide offline bundle + cài máy không Internet, lệnh và thời gian thực tế | `DES-ARCH-S20-001` §6 | Not Run |
| `CONF-S20-001/AC-S20-12` | Deployment guide/runbook/user guide first-run có ảnh; `check-docs` Pass; QA VM sạch; đo thời gian/container/RAM/disk; SaaS regression | Toàn bộ DES | Not Run |

## 3. Task con có file riêng

| ID/link file | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-595](./TASK-595_onprem_deployment_guide_runbook_user_guide.md) | `sdlc-developer` | `TASK-584…594` | `docs/07_deployment_guides/**`, `docs/06_user_guides/**`, `docs/08_developer_guides/**` | **Done (QA — 1.2)** |

QA lập `TP-S20-001` và cập nhật duy nhất `TR-S20-001` trong `08_testing/`; ảnh nhúng trong TR. PM lập `REV-S20-001` sau QA.

## 4. Bàn giao

Guide + ảnh + link `check-docs`; TR canonical có baseline/môi trường/lệnh/số đo. Không đánh Done nếu thiếu guide, ảnh hoặc số đo trên VM sạch.

**PM điều chỉnh 2026-12-07:** Developer từng ghi severity `Medium`; PM giữ **High** vì deployment guide/runbook/user guide là một phần bắt buộc của `AC-S20-12` và DoD, không được hạ mức để tránh gate. Trạng thái `Blocked` giữ nguyên.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | PM tạo item từ FEAT-70/G6 | PM |
| 0.2 | 2026-12-07 | Developer báo `Blocked — Not Implemented` (docs/QA VM chưa có) | `sdlc-developer` |
| 0.3 | 2026-12-07 | PM giữ severity High (không chấp nhận hạ Medium); ghi rõ lý do DoD/AC-S20-12 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. docs Pass một phần; AC-S20-12 Fail (SaaS/ảnh guide). Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.

## PM Gate — 2026-12-08 (D3)

- QA canonical `TR-S20-001` 1.2 **PASS — local acceptance scope** theo `CONF-S20-001` 1.2 §4.3; LAS-01…LAS-08 Pass; **0 Critical/High/Medium/Low mở**.
- Task con đã chuyển `Done (QA — 1.2)`; phần VM Linux/HTTPS thật/air-gap/upgrade/rollback/browser/SaaS ghi `Not Run` và chuyển backlog production hardening tại `REV-S20-001` 1.2 §3.
- Sprint **Ready for Owner Acceptance**, **chưa đóng**; customer acceptance Pending.
