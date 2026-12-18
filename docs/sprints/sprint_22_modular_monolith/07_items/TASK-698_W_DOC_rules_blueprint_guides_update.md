# TASK-698 — W-DOC — Cập nhật AGENTS.md, `.agents/rules/*`, SYSTEM_BLUEPRINT, developer/deployment/user guides theo ADR-S22-001

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-698 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-ba` (nháp) + `sdlc-pm` (chốt/duyệt theo nguồn người dùng) / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-08 |
| depends_on / blocks | ADR-S22-001 (PM chốt gate) / TASK-697 docs check |
| Write scope | `AGENTS.md`, `.agents/rules/**`, `docs/system/architecture/SYSTEM_BLUEPRINT.md`, `docs/README.md`, `docs/08_developer_guides/**`, `docs/07_deployment_guides/**`, `docs/06_user_guides/**` |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W-DOC — Cập nhật AGENTS.md, `.agents/rules/*`, SYSTEM_BLUEPRINT, developer/deployment/user guides theo ADR-S22-001

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | BA bàn giao W-DOC: cập nhật AGENTS.md, rules/skill, SYSTEM_BLUEPRINT 2.0, docs/README, developer/deployment/user guides; tạo `create_new_module_guide.md`; đánh dấu Superseded guide plugin cũ; chuyển item sang In Review / Testing | RAW-S22-001 §1; CONF-S22-001 1.0; ADR-S22-001…005 1.0; DES-ARCH/DB/API/UI-S22-001 1.0; DELIVERY-S22-001 §4–§5; work order W-DOC |

## 4. Bàn giao W-DOC (BA, 2026-12-17)

### 4.1. File đã tạo

- `docs/08_developer_guides/create_new_module_guide.md` (DEV-MODULE-001 1.0 — Draft kiến trúc đích, thay thế `create_new_plugin_guide.md`).

### 4.2. File đã sửa

- Quản trị/rules: `AGENTS.md`; `.agents/rules/agent_architect.md`, `agent_developer.md`, `agent_qa.md`, `agent_pm.md`, `sdlc_process.md`, `documentation_standards.md`, `ui_ux_standards.md`, `api_standards.md`; `.agents/skills/sdlc-workflow/SKILL.md`.
- Blueprint/index: `docs/system/architecture/SYSTEM_BLUEPRINT.md` (2.0 — Modular Monolith cho SME, phân biệt kiến trúc đích/đã triển khai/đang triển khai); `docs/README.md` (Sprint 22 OPEN — Implementation, cây thư mục, rules index).
- Developer guides: `docs/08_developer_guides/00_READING_GUIDE.md` 1.5, `01_project_walkthrough.md` 1.1, `coding_standards.md` 1.2, `shared_ui_contribution_guide.md` 1.2, `inventory_developer_guide.md` 0.2, `document_template_developer_guide.md` 1.3, `office_webapp_developer_guide.md` 1.1; gắn **SUPERSEDED (2026-12-17)** giữ lịch sử: `create_new_plugin_guide.md`, `plugin_web_packaging_guide.md`, `plugin_db_direct_access_guide.md`, `onprem_bundle_build.md`.
- Deployment guides: `docs/07_deployment_guides/local_setup_guide.md`, `docker_deployment_guide.md`, `k8s_production_guide.md`, `onpremise_deployment_guide.md`, `onpremise_operator_runbook.md` (4 container `npm run sme:up`/`make up`, `docker-compose.yml` + `docker-compose.extras.yml`, `sme:backup`/`sme:restore`/`sme:doctor`/`sme:migrate-legacy`, mục SME hiện hành + nhãn LỊCH SỬ/Superseded cho phần Sprint 20 cũ); `inventory_deployment_guide.md` 0.2, `document_template_deployment_guide.md`, `office_webapp_deployment_guide.md`, `org_cutover_runbook.md` (cập nhật monolith/legacy migration); gắn **SUPERSEDED** giữ lịch sử: `plugin_manager_infrastructure_guide.md`, `plugin_db_direct_access_deployment_guide.md`.
- User guides: `docs/06_user_guides/README.md` (ghi chú lịch sử Sprint 01–21 + backlog user guide Sprint 22 chờ ảnh QA), `TEMPLATE.md` (prefix `#<module>-…` và thuật ngữ module).

### 4.3. Nội dung chính đã đồng bộ

- Core chỉ giữ Auth/Onboarding, Tài khoản/Tổ chức, RBAC chức năng, Data scope/RLS/Tenant isolation, **Module Registry & bật/tắt module theo tenant**, quản trị Platform; 10 module nghiệp vụ in-process trong `plugins/` (tên legacy giữ Sprint 22).
- Một backend Quarkus fast-jar, một web dist same-origin (`/modules/<key>/main.js`, `@shared/module-host`, manifest `/api/v1/modules/ui-manifest`), một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed (`openerp_app`, PU `pu-*` trỏ `<default>` + GUC/role transaction-local), một Redis, 4 container mặc định.
- Bỏ plugin container/deployer/`src/plugin-gateway`/OCI/mTLS/gRPC data plane/Kafka bắt buộc/`plugin.json` runtime/schema `tenant_<id8>_<plugin>`/`/api/v1/plugins/runtime/**`/`/api/v1/plugins/ui-manifest`/`/api/v1/plugins/session-token`/`plugin_token`; cross-module qua CDI `api/` in-process hoặc `module_outbox_events`; Core qua cổng `core.api.port.*`; views `api_*_v` chỉ là helper đọc.
- `ModuleRegistry` tĩnh 10 module/96 permission + `tenant_modules` (`ACTIVE`/`INACTIVE`, giữ dữ liệu) + `ModuleAccessFilter` (`403 MODULE_DISABLED_FOR_TENANT`); `LegacySchemaMigrator` (`dry-run`/`apply`/`verify`/`rollback`, backup bắt buộc, không drop schema cũ trong Sprint 22).
- Cập nhật các lệnh SME dự kiến theo `DELIVERY-S22-001`/DES (`npm run sme:up`/`make up`, `sme:down/status/logs`, `sme:backup`, `sme:restore`, `sme:doctor`, `sme:migrate-legacy`) — ghi rõ **đang triển khai W9, kiểm chứng thực tế tại `TR-S22-001`**, không tuyên bố Pass/số liệu NFR.
- Giữ nguyên lịch sử Sprint 01–21, bất biến nền tảng (multi-tenant, RBAC, audit, shared UI, i18n 100%, Zero-Emoji, stable ID, table/data-view, test PostgreSQL + Redis thật, không H2/`.spec.ts`, 4 khuôn mẫu API).

### 4.4. Chưa làm / chưa kiểm chứng

- **User guide Sprint 22 chưa tạo** — cần ảnh chụp nghiệm thu thật (Desktop/Mobile) từ `TR-S22-001` canonical sau khi QA chạy; ghi backlog PM/QA, không chụp ảnh giả.
- **`check-docs` chưa chạy trong phiên BA** (không có shell) — PM chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` để xác nhận link/format (TASK-697).
- Chưa chạy build/test/code Sprint 22 (ngoài write scope BA; code đang triển khai song song W1–W10); chưa có `TP-S22-001`/`TR-S22-001`/`REV-S22-001`.
- Giả định A-S22-01…10 và câu hỏi Q-S22-01…13 vẫn Pending; không có approval nào do BA tự ký.
- Không sửa `docs/sprints/sprint_22_modular_monolith/**` khác ngoài item này; không sửa `docs/project_management/**`, `docs/sprints/sprint_01..21`, code; không commit/push; không revert 111 file working tree Sprint 13.

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
