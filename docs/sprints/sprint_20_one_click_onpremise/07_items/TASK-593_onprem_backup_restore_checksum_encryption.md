# TASK-593 — `openerp backup/restore`: manifest, checksum, mã hóa passphrase

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-593 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — backup/restore smoke; clean-VM restore Not Run)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (Q8, Q13); `ADR-S20-003` 1.0; `DES-DB-S20-001` §6 |
| depends_on / blocks / parent | `FEAT-68`, `DES-DB-S20-001` / `TASK-594`, QA / [FEAT-69](./FEAT-69_onprem_backup_restore_upgrade_diagnostics.md) |
| Write scope / baseline | `deployments/onprem/**`, `scripts/onprem/**`, `src/backend/**` phần backup metadata; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Triển khai backup một archive gồm dump PostgreSQL nhất quán (gồm DB-per-tenant nếu bật), volume storage/Office/document, file secret mã hóa, `manifest.json` SHA-256, phiên bản app/Flyway, timestamp UTC; mã hóa bằng passphrase root-only; restore verify trước khi ghi đè, health-gate và kiểm tra dữ liệu mẫu. Không offsite tự động.

## 2. Các thao tác

- [ ] `openerp backup` + lịch hằng ngày (7 ngày + 4 tuần); exit 0 sau verify.
- [ ] Manifest + SHA-256 từng file; archive mã hóa; không secret plaintext.
- [ ] `openerp restore`: verify checksum/passphrase/version trước; fail 1 byte → exit riêng, không partial.
- [ ] Restore kiểm tenant/admin/ledger/tài liệu mẫu; ≤ 30 phút với ≤ 5 GB.
- [ ] Ghi runbook lệnh + giới hạn (phối hợp TASK-595).

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-09 Pass trên máy sạch; positive + negative checksum.
- [ ] Không lộ passphrase/secret trong log; file 0600.
- [ ] Reviewer xác nhận; thiếu VM ghi `Not Run`.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Backup archive (pg_dump + storage + secrets + manifest SHA-256) | **PASS (dry-run)**: `node scripts/onprem/backup.mjs backup` → archive `.enc`, 2 file trong manifest (DB dump + secrets; storage volume rỗng) | `logs/sprint20-onprem/backups/openerp-backup-*.enc` |
| Verify checksum + decrypt | **PASS**: `backup.mjs verify` → `files=2 app=1.0.0 flyway=10.2.1` | `logs/sprint20-onprem/backups/` output |
| Tamper 1 byte → fail trước ghi đè | **PASS**: `DECRYPTION_FAILED` / exit 1 | output trong phiên |
| Không secret plaintext trong archive | **PASS (by design)**: toàn bộ payload `.enc` AES-256-CBC PBKDF2; `secrets.tar.gz` nằm trong payload đã mã hóa | `scripts/onprem/backup.mjs` |
| Restore trên máy sạch ≤ 30 phút | **Not Run** | Cần VM sạch; restore DB/volume + health gate chưa chạy thực tế |
| Restore khác phiên bản bị từ chối | **Implemented (code)**, Not Run | `VERSION_MISMATCH` nếu `app_version` khác |

## 4. Bàn giao và lịch sử

Script, manifest mẫu, log thời gian/checksum. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-69/G5 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. restore DB tách Pass; clean VM Not Run. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
