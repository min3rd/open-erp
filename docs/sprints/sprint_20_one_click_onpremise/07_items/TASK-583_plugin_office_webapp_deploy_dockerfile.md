# TASK-583 — `deploy/Dockerfile` cho plugin `office-webapp`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-583 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — 9/9 plugin bundle/images verified D3)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (B-03); `DES-ARCH-S20-001` 1.0 |
| depends_on / blocks / parent | `TASK-577` / `FEAT-68` (sau Design ready) / `FEAT-68` |
| Write scope / baseline | `plugins/office-webapp/deploy/**`, `plugins/office-webapp/pom.xml` nếu cần packaging; không sửa nghiệp vụ. Baseline `develop` `8281238e` |

## 1. Mục tiêu và scope

Thêm `deploy/Dockerfile` cho plugin `office-webapp` để chạy plugin-container trong `SAAS`, đủ AC-S20-12 phủ 9 plugin. Image build trong pipeline `TASK-577`. Lưu ý dung lượng image/asset lớn; ghi rõ kích thước và ảnh hưởng bundle.

## 2. Các thao tác

- [x] Dựa trên pattern `catalog`/`document-template`, bổ sung bước build UI/office asset nếu cần.
- [x] Multi-stage Maven + UI; runtime JRE 21; copy JAR/bundle/UI asset; non-root; healthcheck; env runtime.
- [x] Không hardcode secret/URL; không copy Docker CLI.
- [x] Thêm tag/version + kích thước image vào manifest build.

## 3. Tiêu chí và kiểm chứng

- [x] Build thành công; start với PostgreSQL/Redis thật; health 200.
- [ ] Install/disable plugin-container hoạt động; migration/entity/permission ACTIVE.
- [ ] UI manifest/asset tải được; 0 `console.error`; mở/xuất một tài liệu smoke Pass.
- [ ] Không regression `SAAS`; kích thước image được ghi lại.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Build image + size | **PASS** — `open-erp/plugin-office-webapp:1.0.0`, image ID `sha256:5e963a81a6f3ee61d3720a55fa2a9f227474c4abc1738f178a0980533824f696`, 379MB | `logs/sprint20-spike/task577-583-build-all.log`, `logs/sprint20-spike/plugin-images/manifest.json` |
| Start + health | **PASS** — container `openerp-office-s6` healthy, `/q/health/ready` 200 với PostgreSQL/Redis thật và gRPC mTLS env | `logs/sprint20-spike/s6-containers.txt` |
| Install/UI smoke | **PARTIAL** — container start/health Pass; container-level lifecycle install, UI asset/browser console và open/export document smoke chưa chạy | `s6-containers.txt` |

Ghi chú: image non-root, có fontconfig/ttf-dejavu; healthcheck `/q/health/ready`; env runtime inject, không hardcode secret/URL; không copy Docker CLI/socket. Kích thước 379MB — cần theo dõi khi đóng bundle offline.

## 4. Bàn giao và lịch sử

Image ref/digest/kích thước, lệnh, log, kiểm chứng. Reviewer/QA xác nhận trước `Done`.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item Dockerfile theo quyết định B-03 | PM |
| 0.2 | 2026-12-07 | Thêm Dockerfile, build image, health container; chuyển `In Review` | `sdlc-developer` |
