# TASK-584 — CLI installer: preflight, sinh secret, render cấu hình, resume

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-584 / Task / Sprint 20 |
| Severity / trạng thái | High / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1; `DES-ARCH-S20-001` 1.0/1.1 §5.1–5.4 |
| depends_on / blocks / parent | `DES-ARCH-S20-001` / `TASK-585`, `TASK-595` / [FEAT-65](./FEAT-65_one_click_installer_offline_first_run.md) |
| Write scope / baseline | `deployments/onprem/**`, `scripts/onprem/**`, `package.json` script; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Tạo entrypoint cài đặt một lệnh (`openerp-onprem` hoặc `install.sh`) với state machine rõ ràng: preflight (OS/arch Docker/Compose, RAM, disk, port, clock), sinh secret an toàn, render config/compose, lưu log, exit code phân biệt và `--resume` idempotent. Không cài image/container trong task này; không dùng secret default.

## 2. Các thao tác

- [ ] CLI wrapper + state machine theo `DES-ARCH-S20-001` §5.1; flag domain/email/tên công ty, `--allow-http`, `--resume`, `--offline-bundle`.
- [ ] Preflight Fail rõ mã lỗi + hướng dẫn; không tự sửa host.
- [ ] Sinh JWT RSA ≥2048, AES 32 byte, DB/Redis password ≥24, bootstrap/fanout ≥32, mTLS CA/server/client; file 0600; không in secret.
- [ ] Render config/compose từ template, không sửa file tay; log cài đặt.
- [ ] Idempotent: chạy lại 10 phút không tạo tenant/secret trùng.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-01/07 phần preflight + secret + render Pass trên Linux/Docker thật.
- [ ] Không còn `openerp_dev_password`, `changeit`, `dev-fanout-token`, `openerp/openerp` trong config/log/inspect.
- [ ] Script có test khô trên PowerShell/Git Bash (không thay thế QA Linux); `shellcheck` nếu có.
- [ ] Reviewer xác nhận; phần không chạy được ghi `Not Run` + lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Preflight trên host hiện tại (Windows) | **PASS (negative)**: exit 10, `UNSUPPORTED_OS`, `DOMAIN_REQUIRED`; không tự sửa host | `logs/sprint20-onprem/installer-preflight.out` |
| Linux VM preflight (Docker/Compose/RAM/disk/port/clock) | **Not Run** | Không có VM Linux trong phiên; chỉ chạy dry-run |
| Sinh secret JWT/AES/DB/Redis/bootstrap/fanout/mTLS/doctpl | **PASS (dry-run)**: 11 secret + mTLS CA/server/client; không in secret | `logs/sprint20-onprem/installer-dryrun/install-summary.json`, `logs/sprint20-onprem/installer-render.out` |
| Render `.env` + proxy config | **PASS**: `.env` mode 0600 (Linux); proxy `server_name=erp.example.com`, redirect 301, block internal | `logs/sprint20-onprem/installer-dryrun/.env`, `.../proxy/nginx.conf` |
| Không còn default secret | **PASS**: grep không thấy `openerp_dev_password`, `openerp_redis_password`, `changeit`, `dev-fanout-token`, `openerp/openerp` | `logs/sprint20-onprem/installer-render.out` |
| Resume/idempotent | **PASS**: `--resume` không đổi hash secret/không tạo trùng | `logs/sprint20-onprem/installer-resume.out` |
| File mode 0600 trên Linux | **Not Run** | Windows NTFS hiển thị 644; script gọi chmod 0600, QA Linux phải xác nhận |
| Không start image/container (đúng scope TASK-584) | **PASS** | Script dừng sau render |

## 4. Bàn giao và lịch sử

Files, lệnh đã chạy, log, giới hạn môi trường. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-65/G1 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. BUG-320, BUG-322. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
