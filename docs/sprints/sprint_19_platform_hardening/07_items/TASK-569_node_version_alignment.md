# TASK-569: Đồng bộ yêu cầu Node giữa root, Web, Mobile, CLI và CI

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-569` |
| **Thuộc Feature** | [FEAT-62](./FEAT-62_internal_standards_and_sdk_release.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Tooling / Build reproducibility |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; Node version alignment (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (tooling) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-62](./FEAT-62_internal_standards_and_sdk_release.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `FEAT-62`; quyết định Node LTS tại CONF |
| **Blocks** | `TASK-570`; build/CI ổn định |

## 1. Mục tiêu

Thống nhất phiên bản Node/package manager giữa root, Web, Mobile, CLI và CI; loại bỏ lệch `engines`/lockfile gây build không tái lập.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `package.json` | `engines`, `packageManager` |
| `src/frontend/web/package.json` | `engines`, lockfile |
| `src/frontend/mobile/package.json` | `engines`, lockfile |
| `tools/open-erp-cli/package.json` | `engines` |
| `.nvmrc` / `.node-version` | Phiên bản chuẩn |
| CI workflow | Node setup, cache |

## 3. Tiêu chí hoàn thành

- [ ] Root/Web/Mobile/CLI cùng `engines.node` và package manager; không còn lệch.
- [ ] Có `.nvmrc` hoặc `.node-version`; tài liệu developer cập nhật.
- [ ] Lockfile tương thích; `npm ci` PASS ở các workspace.
- [ ] CI dùng đúng phiên bản; build Web/Mobile/CLI PASS.
- [ ] Không nâng dependency ngoài phạm vi nếu không có AC.

## 4. Kiểm chứng

- Chạy `npm ci` và build tại root/Web/Mobile/CLI với phiên bản chuẩn.
- Ghi baseline/lệnh/kết quả; kiểm tra CI log.

## 5. Ghi chú

- Chọn LTS ổn định; tránh nâng major không cần thiết.
- Không đưa token registry vào CI log.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-62 | PM |
