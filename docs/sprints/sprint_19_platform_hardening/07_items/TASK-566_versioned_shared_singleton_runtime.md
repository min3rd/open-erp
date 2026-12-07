# TASK-566: Shared singleton Angular runtime có kiểm soát phiên bản

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-566` |
| **Thuộc Feature** | [FEAT-59](./FEAT-59_shared_mfe_runtime_shadow_dom.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Frontend / Micro-frontend runtime |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; versioned shared runtime 10/10 (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (frontend/shared) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-59](./FEAT-59_shared_mfe_runtime_shadow_dom.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `FEAT-59`; Tranche 2 QA Pass; quyết định breaking change runtime |
| **Blocks** | `TASK-567`; giảm bundle plugin |

## 1. Mục tiêu

Chia sẻ singleton Angular/RxJS/shared UI giữa các plugin cùng major qua Module Federation shared scope, có kiểm soát phiên bản và fallback.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/frontend/shared/plugin-host/module-federation-loader/` | `container.init(sharedScope)`, version negotiation |
| `src/frontend/shared/plugin-host/` | Shared scope manifest |
| `plugins/*/web/` | Build config dùng shared scope; migrate theo major |
| `docs/08_developer_guides/plugin_web_packaging_guide.md` | Contract runtime/version |

## 3. Tiêu chí hoàn thành

- [ ] Plugin cùng major không bundle lặp Angular/RxJS; đo bundle trước/sau.
- [ ] `singleton`/`requiredVersion`/`strictVersion` được cấu hình; lệch major có cảnh báo/fallback.
- [ ] Host và plugin chia sẻ đúng instance; không lỗi DI/duplicate zone.
- [ ] Plugin cũ vẫn chạy trong cửa sổ tương thích.
- [ ] QA dual-mode PASS; 0 `console.error`; tài liệu cập nhật.

## 4. Kiểm chứng

- So sánh bundle size và số instance Angular; chạy plugin mẫu cùng/khác major.
- Ghi baseline/kết quả; không viết `.spec.ts`.

## 5. Ghi chú

- Đây là thay đổi breaking; cần lộ trình được Chủ dự án duyệt.
- Không bật chia sẻ mọi thư viện; chỉ singleton cần thiết.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-59 | PM |
