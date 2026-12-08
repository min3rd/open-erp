# FEAT-65 — Installer một lệnh, bundle offline và first-run

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / severity / trạng thái | FEAT-65 / Sprint 20 / High / **Done (QA — local acceptance 1.2)** |
| Owner / reviewer / cập nhật | `sdlc-developer` / `sdlc-architect` + QA / 2026-12-07 |
| Input / dependency | `CONF-S20-001` 1.1 (Q6, Q11); `DES-ARCH-S20-001` 1.0/1.1; `DES-API-S20-001` 1.0; `DES-DB-S20-001` 1.0 / `FEAT-68`, `FEAT-66` |

## 1. Nhu cầu và phạm vi

Là người vận hành công ty nhỏ, tôi muốn cài open-erp on-premise bằng **một lệnh** trên máy Linux sạch có Docker Engine + Compose plugin, kể cả máy không có Internet, để không phải hiểu nhiều profile/container hay sửa file cấu hình thủ công. Trong phạm vi: CLI installer `openerp-onprem`/`install.sh`, preflight, sinh secret, render cấu hình, pull/load image, start, health-gate, first-run, thông tin truy cập, resume/idempotent và bundle offline. Ngoài phạm vi: license/billing, HA, Windows/macOS host, migration dữ liệu từ SaaS.

## 2. AC và truy vết

| AC đầy đủ | Given/When/Then | Design/version | Test case/evidence |
| :--- | :--- | :--- | :--- |
| `CONF-S20-001/AC-S20-01` | VM Linux sạch có Docker/Compose; chạy một lệnh; không sửa file tay; online ≤ 15 phút; preflight Fail rõ; rerun/resume idempotent | `DES-ARCH-S20-001` §5, §8 | **Partial**: preflight negative exit 10; render/resume idempotent PASS (Windows dry-run); VM Linux online **Not Run** |
| `CONF-S20-001/AC-S20-07` | Secret JWT/AES/DB/Redis/bootstrap/fanout sinh tự động; không default trong config/inspect/log; file 0600 | `DES-ARCH-S20-001` §5.3; `DES-ARCH-S20-002` D-07 | **Partial**: 11 secret + mTLS generated, no default strings; Linux 0600 **Not Run** |
| `CONF-S20-001/AC-S20-11` | Bundle offline tar + manifest + SHA256SUMS + image `docker save`; cài máy không Internet ≤ 20 phút; sai checksum Fail trước load | `DES-ARCH-S20-001` §6 | **Partial**: 5 image save + verify + tamper Fail PASS; air-gapped install **Not Run** |

## 3. Task con có file riêng

| ID/link file | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-584](./TASK-584_onprem_installer_cli_preflight_secrets_config.md) | `sdlc-developer` | `DES-ARCH-S20-001`; `FEAT-68` | `deployments/onprem/**`, `scripts/onprem/**`, `package.json` | **Done (QA — 1.2)** |
| [TASK-585](./TASK-585_onprem_installer_offline_bundle_health_first_run.md) | `sdlc-developer` | `TASK-584`, `TASK-586`, `TASK-590` | `deployments/onprem/**`, `scripts/onprem/**` | **Done (QA — 1.2)** |

## 4. Bàn giao

Baseline `develop` `8281238e` + working tree; output CLI, bundle manifest, log cài đặt; QA xác nhận trên VM sạch online/offline. Không đánh Done trước QA; môi trường không có VM 8 vCPU/16 GiB phải ghi `Not Run`.

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. BUG-322, AC-S20-02 Blocked. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.

## PM Gate — 2026-12-08 (D3)

- QA canonical `TR-S20-001` 1.2 **PASS — local acceptance scope** theo `CONF-S20-001` 1.2 §4.3; LAS-01…LAS-08 Pass; **0 Critical/High/Medium/Low mở**.
- Task con đã chuyển `Done (QA — 1.2)`; phần VM Linux/HTTPS thật/air-gap/upgrade/rollback/browser/SaaS ghi `Not Run` và chuyển backlog production hardening tại `REV-S20-001` 1.2 §3.
- Sprint **Ready for Owner Acceptance**, **chưa đóng**; customer acceptance Pending.
