# TASK-581 — `deploy/Dockerfile` cho plugin `workflow`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-581 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — 9/9 plugin bundle/images verified D3)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (B-03); `DES-ARCH-S20-001` 1.0 |
| depends_on / blocks / parent | `TASK-577` / `FEAT-68` (sau Design ready) / `FEAT-68` |
| Write scope / baseline | `plugins/workflow/deploy/**`, `plugins/workflow/pom.xml` nếu cần packaging; không sửa nghiệp vụ. Baseline `develop` `8281238e` |

## 1. Mục tiêu và scope

Thêm `deploy/Dockerfile` cho plugin `workflow` (default-install trong SaaS) để chạy plugin-container, đủ AC-S20-12 phủ 9 plugin. Image build trong pipeline `TASK-577`.

## 2. Các thao tác

- [x] Dựa trên pattern `catalog`/`document-template`.
- [x] Multi-stage Maven + UI; runtime JRE 21; copy JAR/bundle/UI asset; non-root; healthcheck; env runtime.
- [x] Không hardcode secret/URL; không copy Docker CLI.
- [x] Thêm tag/version vào manifest build.

## 3. Tiêu chí và kiểm chứng

- [x] Build thành công; start với PostgreSQL/Redis thật; health 200.
- [ ] Install/disable plugin-container hoạt động; migration/entity/permission ACTIVE.
- [ ] UI manifest/asset tải được; 0 `console.error`.
- [ ] Không regression `SAAS`, đặc biệt workflow approve.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Build image | **PASS** — `open-erp/plugin-workflow:1.0.13`, image ID `sha256:b2a2503fc1d0553c7345947588db593cfd214a35b298a967f685465f29f76edd` | `logs/sprint20-spike/task577-583-build-all.log`, `logs/sprint20-spike/plugin-images/manifest.json` |
| Start + health | **PASS** — container `openerp-workflow-s6` healthy, `/q/health/ready` 200 với PostgreSQL/Redis thật và gRPC mTLS env | `logs/sprint20-spike/s6-containers.txt` |
| Install/workflow smoke | **PARTIAL** — in-process install ACTIVE cho tenant C; container-level lifecycle install và workflow approve E2E chưa chạy | `logs/sprint20-spike/s5-inventory2.json`, `s6-containers.txt` |

Ghi chú: image non-root; healthcheck `/q/health/ready`; env runtime inject, không hardcode secret/URL; không copy Docker CLI/socket.

## 4. Bàn giao và lịch sử

Image ref/digest, lệnh, log, kiểm chứng. Reviewer/QA xác nhận trước `Done`.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item Dockerfile theo quyết định B-03 | PM |
| 0.2 | 2026-12-07 | Thêm Dockerfile, build image, health container; chuyển `In Review` | `sdlc-developer` |
