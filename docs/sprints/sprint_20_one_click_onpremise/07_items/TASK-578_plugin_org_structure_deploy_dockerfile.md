# TASK-578 — `deploy/Dockerfile` cho plugin `org-structure`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-578 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — 9/9 plugin bundle/images verified D3)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (B-03); `DES-ARCH-S20-001` 1.0 |
| depends_on / blocks / parent | `TASK-577` / `FEAT-68` (sau Design ready) / `FEAT-68` |
| Write scope / baseline | `plugins/organization/deploy/**`, `plugins/organization/pom.xml` nếu cần packaging; không sửa nghiệp vụ. Baseline `develop` `8281238e` |

## 1. Mục tiêu và scope

Thêm `deploy/Dockerfile` cho plugin `organization` (plugin key `org-structure`) để chạy plugin-container trong `SAAS`, đủ điều kiện AC-S20-12 phủ 9 plugin. Không dùng Docker socket/image builder trên máy khách on-prem; image được build trong pipeline `TASK-577`.

## 2. Các thao tác

- [x] Dựa trên pattern `plugins/catalog/deploy/Dockerfile` và `plugins/document-template/deploy/Dockerfile`.
- [x] Multi-stage: build Maven plugin + UI bundle; runtime JRE 21; copy JAR/bundle/UI asset đúng vị trí.
- [x] Non-root user, healthcheck `/q/health/ready`, expose port, env plugin/gateway được inject runtime.
- [x] Không hardcode secret/URL; không copy Docker CLI.
- [x] Thêm tag/version vào manifest build của `TASK-577`.

## 3. Tiêu chí và kiểm chứng

- [x] Image build thành công; start với PostgreSQL/Redis thật; `/q/health/ready` 200.
- [ ] Plugin lifecycle install/disable hoạt động như `SAAS` hiện hành; schema/migration/entity/permission ACTIVE.
- [ ] UI manifest/asset tải được qua runtime gateway; 0 `console.error`.
- [ ] Không regression plugin-container hiện có.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Build image | **PASS** — `open-erp/plugin-org-structure:1.1.3`, image ID `sha256:07b4c019708bcdc6252f23331f54bd8a7521ab711c1afd4d317eba675bc8a9a9`, 370MB | `logs/sprint20-spike/task577-583-build-all.log`, `logs/sprint20-spike/plugin-images/manifest.json` |
| Start + health | **PASS** — container `openerp-org-s6` healthy, `/q/health/ready` 200 với PostgreSQL/Redis thật và gRPC mTLS env | `logs/sprint20-spike/s6-containers.txt` |
| Install/UI smoke | **PARTIAL** — in-process install ACTIVE cho tenant C (TASK-576 S4/S5); container-level lifecycle install chưa chạy, UI asset/browser console chưa đo | `logs/sprint20-spike/s5-inventory2.json`, `s6-containers.txt` |

Ghi chú: image non-root; healthcheck `/q/health/ready`; runtime env gateway/TLS/Redis được inject, không hardcode URL/secret; không copy Docker CLI/socket. BuildKit cảnh báo `ENV PLUGIN_KEY` (không phải secret) — chấp nhận.

## 4. Bàn giao và lịch sử

Image ref/digest, lệnh build, log, kiểm chứng health/install. Reviewer/QA xác nhận trước `Done`.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item Dockerfile theo quyết định B-03 | PM |
| 0.2 | 2026-12-07 | Thêm Dockerfile, build image, health container; chuyển `In Review` | `sdlc-developer` |
