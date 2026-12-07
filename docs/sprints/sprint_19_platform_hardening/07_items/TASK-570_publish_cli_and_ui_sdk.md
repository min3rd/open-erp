# TASK-570: Phát hành `@open-erp/cli` và `@open-erp/ui-sdk` lên private registry

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-570` |
| **Thuộc Feature** | [FEAT-62](./FEAT-62_internal_standards_and_sdk_release.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Packaging / SDK release |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; Verdaccio publish/install PASS, CLI 0.1.1; UI SDK bundler PASS (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (tooling/frontend) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | [FEAT-62](./FEAT-62_internal_standards_and_sdk_release.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `TASK-569`; quyết định registry/package tại CONF |
| **Blocks** | Plugin ngoài repo dùng SDK |

## 1. Mục tiêu

Đóng gói `@open-erp/ui-sdk`, bỏ `private: true` đúng phạm vi phát hành cho CLI, và publish cả hai lên private registry với version/provenance/tài liệu cài đặt.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `tools/open-erp-cli/package.json` | `publishConfig`, bỏ private, files/bin |
| `src/frontend/shared/` hoặc package mới `packages/ui-sdk/` | Đóng gói shared components/models/enums/plugin host contract |
| `docs/08_developer_guides/` | Hướng dẫn cài/đùng SDK, versioning |
| `.github/workflows/` hoặc CI tương đương | Publish job có secret |

## 3. Tiêu chí hoàn thành

- [ ] `@open-erp/cli` và `@open-erp/ui-sdk` cài được từ private registry.
- [ ] Version SemVer, changelog, provenance; không publish nhầm public.
- [ ] `private: true` chỉ bỏ ở package phát hành; root vẫn private.
- [ ] Plugin ngoài repo scaffold/chạy được bằng SDK phát hành.
- [ ] Secret registry dùng CI secret; không lộ trong repo/log/docs.
- [ ] Tài liệu developer/deployment cập nhật.

## 4. Kiểm chứng

- `npm pack` và cài thử từ registry trên máy sạch; chạy CLI scaffold.
- Ghi baseline/version/kết quả; kiểm tra package contents.

## 5. Ghi chú

- Không đưa `.npmrc` chứa token vào repo.
- UI SDK phải có contract ổn định; tránh publish toàn bộ node_modules.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-62 | PM |
