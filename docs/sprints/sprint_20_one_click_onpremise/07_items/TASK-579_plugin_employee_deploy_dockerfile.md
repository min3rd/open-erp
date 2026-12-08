# TASK-579 — `deploy/Dockerfile` cho plugin `employee`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-579 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — 9/9 plugin bundle/images verified D3)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (B-03); `DES-ARCH-S20-001` 1.0 |
| depends_on / blocks / parent | `TASK-577` / `FEAT-68` (sau Design ready) / `FEAT-68` |
| Write scope / baseline | `plugins/employee/deploy/**`, `plugins/employee/pom.xml` nếu cần packaging; không sửa nghiệp vụ. Baseline `develop` `8281238e` |

## 1. Mục tiêu và scope

Thêm `deploy/Dockerfile` cho plugin `employee` để chạy plugin-container trong `SAAS`, đủ AC-S20-12 phủ 9 plugin. Image build trong pipeline `TASK-577`, không dùng builder/registry động trên máy khách.

## 2. Các thao tác

- [x] Dựa trên pattern `catalog`/`document-template`.
- [x] Multi-stage Maven + UI; runtime JRE 21; copy JAR/bundle/UI asset; non-root; healthcheck; env runtime.
- [x] Không hardcode secret/URL; không copy Docker CLI.
- [x] Thêm tag/version vào manifest build.

## 3. Tiêu chí và kiểm chứng

- [x] Build thành công; start với PostgreSQL/Redis thật; health 200.
- [ ] Install/disable plugin-container hoạt động; migration/entity/permission ACTIVE.
- [ ] UI manifest/asset tải được; 0 `console.error`.
- [ ] Không regression `SAAS`.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Build image | **PASS** — `open-erp/plugin-employee:1.2.2`, image ID `sha256:c9378b8de9fd751c6ba6d724e0f506e59282b80c44338c0084f8df4a8736add8` | `logs/sprint20-spike/task577-583-build-all.log`, `logs/sprint20-spike/plugin-images/manifest.json` |
| Start + health | **PASS** — container `openerp-employee-s6` healthy, `/q/health/ready` 200 với PostgreSQL/Redis thật và gRPC mTLS env | `logs/sprint20-spike/s6-containers.txt` |
| Install/UI smoke | **PARTIAL** — in-process install ACTIVE cho tenant C (TASK-576 S5); container-level lifecycle install chưa chạy, UI asset/browser console chưa đo | `logs/sprint20-spike/s5-inventory2.json`, `s6-containers.txt` |

Ghi chú: image non-root; healthcheck `/q/health/ready`; env runtime inject, không hardcode secret/URL; không copy Docker CLI/socket. Plugin `employee` chưa có `plugin_versions` seed trong Core migrations — cần publish version trong bundle on-prem (xem TASK-576 mục 4.1).

## 4. Bàn giao và lịch sử

Image ref/digest, lệnh, log, kiểm chứng. Reviewer/QA xác nhận trước `Done`.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item Dockerfile theo quyết định B-03 | PM |
| 0.2 | 2026-12-07 | Thêm Dockerfile, build image, health container; chuyển `In Review` | `sdlc-developer` |
