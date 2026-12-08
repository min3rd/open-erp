# TASK-594 — Upgrade/rollback, migration guard và `doctor` diagnostics

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-594 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — guard/doctor; upgrade N-1→N Not Run backlog)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (Q12); `ADR-S20-003` 1.0; `DES-DB-S20-001` §5; `DES-ARCH-S20-001` §7 |
| depends_on / blocks / parent | `TASK-593` / QA upgrade/rollback / [FEAT-69](./FEAT-69_onprem_backup_restore_upgrade_diagnostics.md) |
| Write scope / baseline | `deployments/onprem/**`, `scripts/onprem/**`, `src/backend/**` migration guard/doctor; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Triển khai `openerp upgrade --bundle <vN>` có preflight dung lượng/tương thích, backup bắt buộc, maintenance mode, Flyway, health-gate, smoke; fail thì rollback image + restore backup + volume. Migration guard từ chối DB ahead/app cũ và baseline production. `openerp doctor --bundle` xuất chẩn đoán che secret/PII ≤ 10 MB. Không auto-upgrade/down-migration.

## 2. Các thao tác

- [ ] Upgrade state machine + exit code; incident log; báo phiên bản N-1 sau rollback.
- [ ] `GuardedFlywayMigrationStrategy`/`MigrationRunner` ordering trước `Flyway.migrate()`; không auto-baseline.
- [ ] Rollback image/volume/DB, health trở lại; so checksum bảng chính trước/sau.
- [ ] `doctor --bundle`: phiên bản, health, container, disk/RAM, migration, log gần nhất; che secret/PII.
- [ ] Test positive N-1→N và negative DB-ahead/baseline/checksum.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-10 Pass; AC-S20-12 phần doctor Pass.
- [ ] Không mất dữ liệu critical; RTO ≤ 30 phút ghi nhận.
- [ ] Reviewer xác nhận; thiếu VM ghi `Not Run`.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `doctor` xuất phiên bản/health/container/disk/RAM/Flyway/log, che secret, ≤10 MB | **PASS (partial)**: `node scripts/onprem/doctor.mjs` exit 0, 1.846 byte; mật khẩu/secret bị `<redacted>`; Flyway báo lỗi vì container onprem chưa chạy | `logs/sprint20-onprem/doctor.json` |
| Upgrade N-1→N, backup bắt buộc, health gate, smoke | **Not Run** | `scripts/onprem/upgrade.mjs` đã viết nhưng chưa chạy full stack |
| Rollback image + restore backup | **Not Run** | Chưa có môi trường N-1/N |
| Migration guard DB ahead/app ahead | **Implemented (code)** `MIGRATION_GUARD_DB_AHEAD_OF_APP`; Not Run | `scripts/onprem/upgrade.mjs` |
| Doctor redaction/PII | **Partial**: password value redacted; chưa có bộ lọc email/PII đầy đủ | `scripts/onprem/doctor.mjs` |

## 4. Bàn giao và lịch sử

Script, log positive/negative, bundle diagnostics mẫu (che secret). Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-69/G5 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. upgrade N-1→N/rollback Not Run. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
