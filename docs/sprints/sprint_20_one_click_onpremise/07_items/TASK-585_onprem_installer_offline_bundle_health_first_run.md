# TASK-585 — Installer: pull/load image, health-gate, first-run, offline bundle

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-585 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — local install 1.2; air-gap Not Run backlog)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (Q6); `DES-ARCH-S20-001` §5.5–5.8, §6 |
| depends_on / blocks / parent | `TASK-584`, `TASK-586`, `TASK-590` / `TASK-595` / [FEAT-65](./FEAT-65_one_click_installer_offline_first_run.md) |
| Write scope / baseline | `deployments/onprem/**`, `scripts/onprem/**`; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Hoàn tất luồng cài: pull image online hoặc `docker load` offline từ bundle, start theo thứ tự, health-gate, gọi first-run, in URL + email admin, hỗ trợ resume. Tạo bundle offline tar + `manifest.json` + `SHA256SUMS` cho backend bundle/web/proxy/PostgreSQL/Redis; không cần image plugin. Không làm first-run business logic (thuộc TASK-588).

## 2. Các thao tác

- [ ] `docker pull` online hoặc verify checksum + `docker load` offline trước khi tạo container.
- [ ] Start + health-gate `/q/health/ready`, web 200, PostgreSQL `pg_isready`, Redis `PONG`; timeout/retry rõ.
- [ ] Gọi first-run idempotent; in URL/email admin; không in secret; exit code.
- [ ] Script tạo bundle offline (tar, manifest, SHA256SUMS, image save), kiểm tra sai/thiếu image Fail trước load.
- [ ] Resume sau lỗi; không tạo secret/tenant trùng.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-01 online ≤ 15 phút và AC-S20-11 offline ≤ 20 phút trên VM sạch (QA).
- [ ] Sửa 1 byte checksum → Fail trước load, thông báo đúng image.
- [ ] Bundle ≤ 8 GiB nén; không đường dẫn tuyệt đối máy build.
- [ ] Reviewer xác nhận; môi trường thiếu ghi `Not Run`.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `docker save` 5 image (backend, web, proxy, postgres, redis) + manifest + SHA256SUMS | **PASS**: 5/5 image, bundle 361 MB (< 8 GiB), `manifest.json` + `SHA256SUMS` + `VERSION` | `logs/sprint20-onprem/bundle/` |
| Verify SHA256 trước load | **PASS**: `--verify` OK 5 image | output `bundle: VERIFY_OK images=5` |
| Tamper 1 byte → fail trước load | **PASS**: `CHECKSUM_MISMATCH image-redis.tar`, exit 20 | `logs/sprint20-onprem/bundle-tamper` (đã xóa sau test) |
| Offline VM không có Internet, cài ≤ 20 phút | **Not Run** | Không có VM air-gapped trong phiên |
| Health-gate + first-run + access info | **Not Run** | Phụ thuộc TASK-588/589 first-run API/UI chưa implement |
| `docker load` + start topology | **Not Run** | Mới verify/save; chưa chạy full compose với image bundle trên VM sạch |

## 4. Bàn giao và lịch sử

Bundle manifest, log cài, thời gian đo, giới hạn. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-65/G1 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. AC-S20-01 Fail/VM Not Run. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
