# FEAT-62: Hoàn thiện chuẩn nội bộ, API định danh shared UI và phát hành SDK

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-62` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Internal standards & SDK release |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.7 PASS; publish/install PASS; Node/npm ci/CI 24.15.0; BUG-306 Resolved (strict ID 1.398/0, DOM 0 trùng) (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (frontend/shared/tooling) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G6; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) |
| **AC liên quan** | `AC-S19-23`, `AC-S19-24`, `AC-S19-25` |
| **Depends on** | Tranche 1 QA Pass; quyết định registry/package tại `CONF-S19-001`; `TASK-552` |
| **Blocks** | `REFACTOR-3`, `TASK-569`, `TASK-570`; plugin ngoài repo dùng SDK |

## 1. Mục tiêu

Khép nợ chuẩn nội bộ: shared component có API `inputId`/`buttonId`/`panelId` đầy đủ, Node thống nhất giữa root/Web/Mobile/CLI, và `@open-erp/cli`/`@open-erp/ui-sdk` được phát hành lên private registry để plugin ngoài repo dùng được.

## 2. Phạm vi

- Hoàn thiện API ID cho shared component, bỏ input tên `id`/random mặc định, migration consumer.
- Đồng bộ `engines.node`, `packageManager`, lockfile và CI giữa root/Web/Mobile/CLI; thêm `.nvmrc`/`.node-version` nếu cần.
- Đóng gói `@open-erp/ui-sdk` (shared components/models/enums/plugin host contract) và publish `@open-erp/cli`.
- `publishConfig`, versioning, provenance, tài liệu cài đặt; bỏ `private: true` đúng phạm vi phát hành.

## 3. Không thuộc phạm vi

- Phát hành công khai lên npm public.
- Thay đổi nghiệp vụ plugin.
- Shadow DOM runtime (thuộc `FEAT-59`).

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [REFACTOR-3](./REFACTOR-3_shared_component_stable_id_api.md) | API ID shared component + migration consumer | To Do |
| [TASK-569](./TASK-569_node_version_alignment.md) | Đồng bộ Node/packageManager/CI | To Do |
| [TASK-570](./TASK-570_publish_cli_and_ui_sdk.md) | Đóng gói/publish CLI + UI SDK private registry | To Do |

## 5. Tiêu chí hoàn thành

- [ ] 0 shared component dùng input tên `id` hoặc default random; consumer truyền ID tường minh.
- [ ] Root/Web/Mobile/CLI cùng yêu cầu Node; lockfile/CI khớp; build PASS.
- [ ] `@open-erp/ui-sdk` và `@open-erp/cli` cài được từ private registry, có version/provenance.
- [ ] Plugin ngoài repo scaffold/chạy được bằng SDK phát hành.
- [ ] Tài liệu developer/deployment cập nhật; không lộ token registry trong repo.

## 6. Rủi ro

- Migration hơn 100 usage shared component có thể gây hồi quy UI.
- Registry credentials là thông tin nhạy cảm; không đưa vào docs.
- Tách UI SDK có thể trùng lặp với shared hiện hữu; cần contract rõ.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT roadmap từ goal Chủ dự án | PM |
