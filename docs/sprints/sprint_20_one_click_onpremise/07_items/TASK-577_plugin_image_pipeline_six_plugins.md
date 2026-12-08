# TASK-577 — Pipeline build image plugin cho 6 plugin còn thiếu

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-577 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — 9/9 plugin bundle/images verified D3)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (B-03); `DES-ARCH-S20-001/002` 1.0; `TASK-577…583` |
| depends_on / blocks / parent | `CONF-S20-001` 1.1 / `TASK-578…583`, AC-S20-12 / `FEAT-68` (sau Design ready) |
| Write scope / baseline | `scripts/onprem/**`, `package.json` (script mới), `deployments/onprem/plugin-images/**`; không sửa mã nghiệp vụ plugin. Baseline `develop` `8281238e` |

## 1. Mục tiêu và scope

Bổ sung pipeline đóng gói image cho 6 plugin còn thiếu `deploy/Dockerfile` để `SAAS` regression phủ đủ 9 plugin: org-structure, employee, form, workflow, attendance, office-webapp. Pipeline dùng chung, tái sử dụng pattern của `catalog`, `document-template`, `in-app-notification`; không dùng image builder/registry động trên máy khách on-prem.

## 2. Các thao tác

- [x] Khảo sát 3 `deploy/Dockerfile` hiện có và manifest/package của 6 plugin còn thiếu.
- [x] Tạo script build `scripts/onprem/build-plugin-images.mjs` + `npm run build:plugin-images:onprem`; multi-stage Maven/UI, runtime JRE 21, non-root, healthcheck, env chuẩn.
- [x] Gắn tag theo plugin/version; xuất `image`, `image_id`, `status`, `durationMs` vào manifest `logs/sprint20-spike/plugin-images/manifest.json`.
- [x] Không copy Docker CLI/socket vào image; không yêu cầu registry nội bộ ở runtime on-prem.
- [x] Ghi lệnh build và danh sách image vào handoff.

## 3. Tiêu chí và kiểm chứng

- [x] Cả 6 image build thành công trên local (xem manifest; thời điểm 2026-12-07).
- [x] Mỗi image start được với PostgreSQL/Redis thật và `/q/health/ready` trả 200 (catalog + 6 image mới; xem `s6-containers.txt`).
- [x] Image chạy non-root; không có secret hardcode; tag/version và kích thước ghi lại.
- [x] SaaS regression dùng image container + gRPC/mTLS không vỡ (catalog container trả 200 qua Core gRPC+mTLS).
- [x] Không viết unit test frontend; backend test trên PostgreSQL/Redis thật (spike S1–S7).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Build 6 image | **PASS** — script build tuần tự 6 plugin; manifest có image ref + image ID (local content digest; chưa push registry nên không có `RepoDigest`); BuildKit cảnh báo `ENV PLUGIN_KEY` (không phải secret) | `logs/sprint20-spike/task577-583-build-all.log`, `logs/sprint20-spike/plugin-images/manifest.json` |
| Start + health từng image | **PASS** — 6/6 image mới health 200; cùng catalog/document-template/in-app-notification = 9/9 plugin container healthy | `logs/sprint20-spike/s6-containers.txt` |
| SaaS regression container | **PASS (smoke)** — catalog container + gRPC mTLS trả 200; token enforcement (`require-token`) chưa bật, dùng metadata fallback như dev; full 2-tenant/UI E2E để QA | `s6-catalog-container.json`, `s6-containers.txt` |

Lệnh build: `npm run build:plugin-images:onprem` (hoặc `node scripts/onprem/build-plugin-images.mjs --only=org-structure`). Manifest mặc định `logs/sprint20-spike/plugin-images/manifest.json` (gitignored). Không có secret/URL hardcode; runtime env gateway/TLS/Redis inject từ compose.

## 4. Bàn giao và lịch sử

Danh sách image, lệnh build, digest, log, plugin build fail (nếu có), ảnh hưởng SaaS. Reviewer/QA xác nhận trước `Done`.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item pipeline theo quyết định B-03 | PM |
| 0.2 | 2026-12-07 | Thêm script pipeline + manifest, build 6 image, health container và gRPC/mTLS smoke; chuyển `In Review` | `sdlc-developer` |
