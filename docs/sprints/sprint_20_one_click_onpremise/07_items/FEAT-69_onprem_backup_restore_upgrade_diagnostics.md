# FEAT-69 — Backup/restore, upgrade/rollback, migration guard và diagnostics on-premise

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / severity / trạng thái | FEAT-69 / Sprint 20 / High / **Done (QA — local acceptance 1.2; upgrade/rollback Not Run backlog)** |
| Owner / reviewer / cập nhật | `sdlc-developer` / `sdlc-architect` + QA / 2026-12-07 |
| Input / dependency | `CONF-S20-001` 1.1 (Q8, Q12, Q13); `ADR-S20-003` 1.0; `DES-ARCH-S20-001` §7; `DES-DB-S20-001` §5–6 / `FEAT-68` |

## 1. Nhu cầu và phạm vi

Là người vận hành on-premise, tôi muốn backup/restore có checksum và mã hóa, nâng cấp có backup trước/health-gate/rollback, migration guard và lệnh doctor xuất chẩn đoán che secret, để tự vận hành an toàn. Trong phạm vi: `openerp backup/restore/upgrade/doctor`, manifest SHA-256, passphrase root-only, maintenance mode, rollback image + dữ liệu, từ chối DB-ahead/baseline, diagnostics ≤ 10 MB. Ngoài phạm vi: offsite tự động, down-migration, auto-upgrade.

## 2. AC và truy vết

| AC đầy đủ | Given/When/Then | Design/version | Test case/evidence |
| :--- | :--- | :--- | :--- |
| `CONF-S20-001/AC-S20-09` | Backup một archive gồm DB/volume/secret/manifest; exit 0 sau verify; mã hóa passphrase; restore máy sạch ≤ 30 phút; sửa 1 byte Fail trước ghi đè | `ADR-S20-003`; `DES-DB-S20-001` §6 | **Partial**: backup/verify/tamper PASS; restore máy sạch **Not Run** |
| `CONF-S20-001/AC-S20-10` | Upgrade N-1→N có preflight, backup bắt buộc, maintenance, Flyway, health, smoke; fail thì rollback; migration guard từ chối DB ahead/app cũ; không auto-baseline | `ADR-S20-003`; `DES-DB-S20-001` §5 | **Not Run** — script skeleton `upgrade.mjs`; chưa có môi trường N-1/N |
| `CONF-S20-001/AC-S20-12` | `openerp doctor --bundle` xuất phiên bản/health/container/disk/RAM/migration/log, che secret/PII, ≤ 10 MB | `DES-ARCH-S20-001` §7.5; `DES-API-S20-001` §3.7 | **Partial**: doctor exit 0, 1.846 byte, secret redacted; PII filter chưa đủ |

## 3. Task con có file riêng

| ID/link file | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-593](./TASK-593_onprem_backup_restore_checksum_encryption.md) | `sdlc-developer` | `FEAT-68`, `DES-DB-S20-001` | `deployments/onprem/**`, `scripts/onprem/**`, `src/backend/**` (backup metadata) | **Done (QA — 1.2)** |
| [TASK-594](./TASK-594_onprem_upgrade_rollback_migration_guard_doctor.md) | `sdlc-developer` | `TASK-593`, `DES-DB-S20-001` §5 | `deployments/onprem/**`, `scripts/onprem/**`, `src/backend/**` (migration guard/doctor) | **Done (QA — 1.2)** |

## 4. Bàn giao

CLI + runbook, manifest/checksum mẫu, log kiểm chứng positive/negative (checksum sai, DB ahead, baseline cấm). QA phải restore trên máy sạch; không có môi trường thì `Not Run`, không Pass.

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. AC-S20-09/10 Blocked/Not Run. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.

## PM Gate — 2026-12-08 (D3)

- QA canonical `TR-S20-001` 1.2 **PASS — local acceptance scope** theo `CONF-S20-001` 1.2 §4.3; LAS-01…LAS-08 Pass; **0 Critical/High/Medium/Low mở**.
- Task con đã chuyển `Done (QA — 1.2)`; phần VM Linux/HTTPS thật/air-gap/upgrade/rollback/browser/SaaS ghi `Not Run` và chuyển backlog production hardening tại `REV-S20-001` 1.2 §3.
- Sprint **Ready for Owner Acceptance**, **chưa đóng**; customer acceptance Pending.
