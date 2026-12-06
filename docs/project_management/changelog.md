# Lịch Sử Thay Đổi Dự Án (Changelog)

Tất cả các thay đổi quan trọng trong dự án sẽ được ghi nhận tại file này theo định dạng chuẩn [Keep a Changelog](https://keepachangelog.com/). Phụ trách: **PM Agent**.

---

## [Unreleased]

### Sprint 16 — UI remediation hoàn tất: QA 4.3 PASS, PM DoD 2.0 (2026-12-06)

- **Kết quả**: [`TR-S16-001` 4.3](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md) **PASS**, 0 `Critical`/`High`/`Medium`/`Low` mở; [`REV-S16-001` 2.0](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md) **PM DoD PASS — Ready for Owner Acceptance**; Sprint 16 chưa đóng, chờ Chủ dự án nghiệm thu.
- **ID đã đóng**: [`TASK-551`](../sprints/sprint_16_plugin_document_template/07_items/TASK-551_ui_readability_density_and_interaction_remediation.md) và `BUG-292`…`BUG-300` (`Done (QA)`), gồm `BUG-297` mobile touch target (7 checkbox `h-10 w-10 sm:h-4 sm:w-4`, 19 màn/trạng thái 0 control `< 40×40`) và `BUG-298` cột "CHỨNG TỪ" (mask + copy, mã lỗi chỉ ở cột chi tiết); `TASK-S16-011` Merged.
- **Readable content**: 0 khóa i18n thô/enum thô/UUID thô trong text/title/aria; `en.json` sạch tiếng Việt; mask 8 ký tự + nút copy ID kỹ thuật; Stable ID slug; Sticky Table + URL/F5 + Context Menu giữ nguyên; 0 `console.error`.
- **Kiểm chứng**: backend 8/8; UI build `main 745.24 kB`/`styles 118.53 kB`; UI audit 0 lỗi; `i18n:check` + strict 100%; validate PASS; `check-docs` 0 lỗi; image `a93f8af1`, container `ad702fbf` ACTIVE.
- **Gate**: `DES-UI-S16-001` 0.5 trước code; TR canonical cập nhật 4.0 → 4.3; `TRACE-S16-001` 1.1 (Addendum 1f); tồn đọng ngoài phạm vi `TASK-S16-008` (Medium), `TASK-S16-010` (Low), `TASK-552`/`TASK-553` (Medium backlog).

### Quy trình QA — Một Test Report canonical (2026-12-06)

- **Ban hành quy tắc theo yêu cầu Chủ dự án**: mỗi sprint chỉ có **một Test Report duy nhất**; mọi lần chạy lại/retest/sửa UI cập nhật cùng file, tăng version và giữ lịch sử. TR phải đủ baseline/môi trường/dữ liệu, truy vết AC, test theo luồng nghiệp vụ end-to-end và **nhúng toàn bộ ảnh nghiệm thu** trong report; cấm report thứ hai và ảnh chức năng rời rạc.
- **Quy tắc**: [agent_qa.md](../../.agents/rules/agent_qa.md) §2; đồng bộ [core_sdlc.md](../../.agents/rules/core_sdlc.md), [documentation_standards.md](../../.agents/rules/documentation_standards.md), [agent_collaboration.md](../../.agents/rules/agent_collaboration.md), [sdlc_process.md](../../.agents/rules/sdlc_process.md), [AGENTS.md](../../AGENTS.md) (điều cấm 34) và [sdlc-workflow SKILL](../../.agents/skills/sdlc-workflow/SKILL.md).
- **Template**: [TEST_REPORT_TEMPLATE.md](../system/templates/TEST_REPORT_TEMPLATE.md); cập nhật [SPRINT_REVIEW_TEMPLATE.md](../system/templates/SPRINT_REVIEW_TEMPLATE.md) và [READING_GUIDE_TEMPLATE.md](../system/templates/READING_GUIDE_TEMPLATE.md). Sprint legacy giữ nguyên lịch sử; không tạo thêm report.

### Sprint 16 — PASS LIVE — DELIVERED 2026-12-06: Plugin Document Template

- **Triển khai hoàn thiện theo yêu cầu Chủ dự án 2026-12-05** — [REV-S16-001 1.4](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md), [TR-S16-001 3.0](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md): QA live trên Docker + UI redesign (PostgreSQL/Redis/MinIO/Mailpit), plugin cài **ACTIVE**, **0 bug `Critical`/`High` mở**; 16 lỗi QA đã sửa (gồm 2 High `BUG-287` revocation, `BUG-288` storage); hardening còn lại tại `TASK-S16-008` (Medium), `TASK-S16-010` (Low) & `TASK-S16-011` (route-state Medium/Low Backlog).
- **Bàn giao**: plugin `document-template` 1.0.0 (manifest 16 entity/51 query, 13 permission, Core slot `core.document.print-actions`); migration 16 bảng + RLS + append-only + 2 seed (`HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`); backend Quarkus registry/merge context/render PDF-DOCX-XLSX-HTML/email/batch/audit/settings; Studio kéo-thả/vẽ 3 vùng, Data Source Designer 5 bước đa nguồn, Live Preview + QR/watermark; 4 Sticky Table + Context Menu + Mobile read-only.
- **Kiểm chứng live**: plugin install `ACTIVE`; 2 seed; 35 outputs PDF/DOCX/XLSX/HTML; 8 email `SENT` (Mailpit 8); 12 batch (MERGED_PDF + ZIP); QR public `VALID`; backend 8/8 unit; build/i18n PASS; CDP 0 console error.
- **Deviation**: permission `doctpl:reprint:override` (thay mã 4-segment trong design để pass manifest validator); Office delegation fallback `DIRECT_UPLOAD_ONLY`; batch >20 xử lý khi poll tenant context.
- **UI redesign 2026-12-06**: nav ngang gọn, Kho mẫu có drawer chi tiết/cột và nút Thiết kế từng dòng, Studio 3 vùng (Thành phần/Lớp – Canvas – Xem trước/Thuộc tính), palette nhấn-để-thêm, Data Source Designer có nút Tiếp tục; sửa route F5 và proxy `/plugins-runtime`; bổ sung ẩn/hiện panel trái-phải + chế độ tập trung (zoom 75%, URL `left=0`/`right=0`); QA lại 1440/390, 0 `console.error`.
- **QA 3.0 theo template**: 6 flow end-to-end, 22 ảnh nhúng, ma trận 22 AC; phát hiện/sửa revocation list + storage container; backlog `BUG-289/290/291` tại `TASK-S16-011`.
- **Tài liệu**: [UG-S16-001](../06_user_guides/sprint_16_document_template_user_guide.md), [DEP-S16-001](../07_deployment_guides/document_template_deployment_guide.md), [DEV-S16-001](../08_developer_guides/document_template_developer_guide.md), [TR-S16-001 3.0](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md).

### Sprint 12 — ĐÓNG SPRINT (2026-12-05): Plugin Office WebApp

- **Sprint 12 CLOSED 2026-12-05** — [REV-S12-001 2.0](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md): PM DoD PASS theo chỉ đạo Chủ dự án, **0 `Critical`/`High` mở**; F2/F3 Medium accepted backlog; PowerPoint ngoài phạm vi (`TASK-476`/`TASK-548` backlog). Baseline commit `1db1609b`.
- **F1 Resolved 2026-12-05**: nháp IndexedDB lưu binary + autosave + drawer `?drawer=drafts` khôi phục/xóa; PDF shell M365 (toolbar icon, thumbnail rail, zoom/fit/rotate, text layer tiếng Việt, search, annotation, mobile) PASS.
- Bàn giao: plugin `office-webapp` mở/xem/sửa `.docx`/`.xlsx` và xem PDF ngay trên trình duyệt; Office Shell + File menu + Share ACL; lưu trữ phiên bản theo tenant qua ERP Storage (MinIO); IndexedDB draft; mở mọi tệp hệ thống bằng Office trong tab mới (`FEAT-53`/`TASK-549`); Word 47/47 item (546 trang parity, bodyDice 0,9759), Excel 26/26 item (505 hàm, 155 case kỳ vọng độc lập PASS), PDF 13/13 AC.
- Kiểm chứng: smoke **679/679**; `office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật; `office:ui:build`/`mobile:build`/`employee-plugin` PASS; i18n 0 missing; 0 `console.error` luồng chính; User/Deployment/Developer Guide đầy đủ. QA [TR-S12-017 2.1](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- Deviation công bố: AC-10 PARTIAL (Share chưa có role picker/E2E 2 tài khoản), AC-14 NOT PROVEN (`part-coverage.json` chưa có); không quảng cáo đạt đủ hai AC này.

### Sprint 07 — ĐÓNG SPRINT (2026-11-02): Plugin Employee

- **Sprint 07 CLOSED 2026-11-02** — [REV-S07-001 1.3](../sprints/sprint_07_plugin_employee/09_review/01_REV-S07-001_sprint_07_dod_review.md): PM DoD PASS + khách hàng nghiệm thu trực tiếp ("ok đóng sprint 7 tại đây"), **0 Critical/High, 0 item deferred còn mở**.
- **TASK-442** (hạng mục deferred cuối): WC employee **1.1.23** tải tài liệu qua **signed URL** thay blob + JWT (cả nhánh HR và self-service, không Bearer); DES-API-S07-001 **1.1** bổ sung 3 endpoint signed-url vào mục 4.4; plugin README bỏ ghi chú stale.
- Bàn giao Sprint 07: plugin `employee` (hồ sơ, phân công effective-dated, hợp đồng, self-service allowlist, duyệt nhiều cấp dạng node, tài liệu + ClamAV scan + signed URL, org chart/danh bạ, self-onboarding + notification, campaign, privacy consent/DSAR), plugin `org-structure` 1.1.3 always-on, tenant switcher web/mobile, **cutover C6** (Core projection-only, `V7.0.7` drop legacy), catalog `EMPLOYEE_DOCUMENT_TYPE` 1.0.10.
- Kiểm chứng: backend **254/254 PASS** (PostgreSQL + Redis thật), signed URL E2E **9/9**, plugin employee 18/18; browser desktop 12/12 + Ionic 7/7 + 64 ảnh 4 role; WC signed URL download PASS 2026-11-02 (TR-S07-001 **1.19** mục 2.7); BUG-161…176 Resolved.
- Ghi chú production: cấu hình `EMPLOYEE_DOCUMENT_SIGNED_URL_SECRET` riêng; staging chạy `org-cutover.mjs backup/copy/verify` + rollback drill trước deploy.

### Sprint 07 — KHỞI TẠO DISCOVERY (2026-10-29): Plugin Employee

- Tạo Sprint-Pack [sprint_07_plugin_employee](../sprints/sprint_07_plugin_employee/00_READING_GUIDE.md) bước 00–04: RAW, 2 ANL, BENCH, CONF.
- Phạm vi đã chọn (54/54 câu): hồ sơ nhân viên theo tenant, **đa phân công + effective-dated**, always-on, quản trị tenant/chi nhánh, self-service allowlist tenant, duyệt nhiều cấp, self-onboarding, chiến dịch cập nhật, org chart/danh bạ, tài liệu, privacy đầy đủ.
- Bổ sung **plugin `organization`** tách branch/department khỏi Core: organization giữ master data + access membership; employee giữ HR assignment; Core projection merge; big-bang migration; đổi namespace API/quyền/entity.
- Bổ sung **tenant switcher** trên header: UI trong employee header contribution, auth endpoint Core, revoke session cũ, clear tenant state.
- Chốt **offboarding guard**: chặn last owner/admin/platform role; chuyển quyền trước.
- [CONF-S07-001](../sprints/sprint_07_plugin_employee/04_confirmation/01_CONF-S07-001_sprint_07_scope_and_questions.md) **APPROVED 1.0** — 55/55 câu; chủ dự án duyệt scope/AC.
- Design **APPROVED 0.2** sau UI U1–U8; cấp **FEAT-36…38 / TASK-426…438**; Implementation To Do.
- **TASK-426 In Progress**: `plugins/organization` (key `org-structure`) scaffold + schema 5 bảng + model/DTO/service/resource + bootstrap endpoint; CLI validate PASS, Maven test PASS. Seed runtime pending TASK-427/428.
- **TASK-427 In Progress**: CRUD branch/department/membership/branch-access, validation/cycle/primary, outbox rows; CLI validate + Maven test PASS; projection sender TASK-428.
- **Vertical slice**: org CRUD/UI, Core projection + auth switch, employee backend (16 entities/23 permissions) + WC list/me, shared tenant switcher; plugins tests/backend/web/mobile/i18n/WC build PASS.
- **HANDOFF-S07-001**: QA partial; full scope chưa xong (cutover, permission/entity migration, employee offboard/contract/reporting, multi-level approval, onboarding/campaign/privacy, binary docs, admin UI/mobile).
- **Runtime 2026-10-30**: Docker Postgres/Redis chạy; backend `mvn test` PASS (migration V7.0.0); plugins tests PASS; employee link/unlink user endpoints added.
- **QA lần 3 (TR-S07-001 1.4)**: app thật Docker E2E desktop 12/12 + mobile Ionic 7/7 + tenant `minhvv` 4/4 (employee 1.0.4 + org-structure 1.0.0 ACTIVE), tenant switch 2 chiều, last-admin guard 409, cutover dev copy/verify PASS. 301 test Java; **BUG-164…173** resolved (tenant switcher, last-admin bypass Critical, plugin admin grant, missing slot, Docker Argon2 crash Critical, cutover conflict, self 404, mobile manifest 401, mobile route, artifact storage). `drop-legacy` deferred; QA PASS implementation.
- **UI thân thiện (TR-S07-001 1.5)**: thiết kế lại Employee WC + Công cụ HR (KPI, filter, section, mô tả, empty state), nhãn field đa ngôn ngữ, tự seed 15 field config, onboarding copy link; `employee` **1.0.6** ACTIVE trên QA + minhvv, 0 console error, desktop + mobile build PASS, i18n 1366/1055.
- **Phân công/hợp đồng + role (TR-S07-001 1.6)**: sub-tab hồ sơ có màn phân công (chi nhánh/phòng ban/quản lý/thời gian/primary) và hợp đồng (tạo/sửa trạng thái); **BUG-174** cấp quyền mặc định cho GENERAL_MANAGER/STAFF/VIEWER bằng V7.0.5 + `PluginPermissionSeeder`; role matrix 4 role PASS; `employee` **1.0.8**, 302 test Java, i18n 1383/1072, 0 console error.
- **Org UI parity + notification (TR-S07-001 1.7)**: copy màn organization từ Core sang plugin (sơ đồ, branch/department, member, branch access), bỏ menu/màn hình Core + redirect; **BUG-175** outbox JSON; onboarding invite gửi in-app notification cho email đã đăng ký (V7.0.6 + Core internal bridge); 59 ảnh 4 role; `employee` **1.1.0**, `org-structure` **1.1.3**, `in-app-notification` **1.0.9**; 302 test Java; i18n 1452/1141.
- **Catalog + tenant defaults (TR-S07-001 1.8)**: catalog `EMPLOYEE_DOCUMENT_TYPE` 9 loại; employee document select; bảng diff đề xuất; tenant mới có 8 phòng ban + luồng duyệt MANAGER → ROLE; `catalog` 1.0.9 ACTIVE QA + minhvv.
- **Approval UX + paging (TR-S07-001 1.9)**: cấu hình duyệt dạng card từng bước; paging server-side cho nhân viên/onboarding/đề xuất/chiến dịch/quyền riêng tư và client-side cho hợp đồng/phân công; bảng danh mục hiển thị text thay mã; employee 1.1.3.
- **Approval node flow (TR-S07-001 1.10)**: cấu hình duyệt thành sơ đồ node Đề xuất → bước → Hoàn tất có mũi tên, canvas chấm, chọn node + panel chi tiết, phạm vi chọn từ chi nhánh/phòng ban; ảnh desktop/mobile/minhvv; `employee` **1.1.8** ACTIVE QA + minhvv; 0 console error, overflow mobile 0.
- **Approval order fix (TR-S07-001 1.11)**: **BUG-176** — node sắp theo step_no và chọn theo object identity; backend two-phase park step để swap/reorder không vi phạm unique key; regression PASS, `employee` **1.1.11** ACTIVE QA + minhvv.
- **Role chip + notification link (TR-S07-001 1.12)**: `AuthUserInfo.rbac_role` lấy từ user_roles; topbar/dashboard hiển thị `GENERAL_MANAGER` thay vì `MEMBER`; notification drawer nhận diện URL trong body và mở link onboarding; `in-app-notification` **1.0.10** ACTIVE QA + minhvv.
- **Unsaved guard tenant switch (TR-S07-001 1.13)**: event `op:before-tenant-switch` cancelable; employee drawer mở chặn switch và hiện banner nhắc đóng biểu mẫu; `employee` **1.1.12** ACTIVE QA + minhvv.
- **Branch scope + DSAR + drop-legacy (TR-S07-001 1.14)**: gateway forward `X-User-Branch-Ids`; employee list `EXISTS branch_id IN` cho non-admin; DSAR export JSON + anonymize PII; drop legacy org tables QA sau backup/verify; `employee` **1.1.17**.
- **ClamAV scan (TR-S07-001 1.15)**: thêm ClamAV INSTREAM scan + compose profile `av`; image chỉ mở local socket nên chưa verify end-to-end; `employee` **1.1.18**.
- **Deferred closure hoàn tất (2026-11-01, chỉ đạo "hoàn tất tất cả, không đẩy sprint sau")**:
  - **Cutover C6 (ADR-S07-002)**: migration `V7.0.7__organization_cutover_drop_legacy.sql` — drop 4 bảng legacy `branches`/`departments`/`user_department_memberships`/`user_branch_assignments` + xóa permission `core:*` cũ + seed `org-structure` **locked default-install** (always-on Q44); xóa toàn bộ `modules/organization` (REST/entity/service); `SecurityContextService` **projection-only**; `AuthService` bỏ provisioning legacy (org plugin bootstrap đảm nhận); `TenantQuotaService` + `SampleRecordService` đọc projection; test fixtures chuyển projection; **backend suite 254/254 PASS** trên PostgreSQL thật.
  - **Signed URL tài liệu (TASK-433 0.3)**: `POST /documents/{id}/signed-url` + `POST /me/documents/{id}/signed-url` + `GET /signed-documents/{id}` — HMAC-SHA256 + TTL ngắn hạn (mặc định 300s); plugin 18/18 PASS; production cần cấu hình `EMPLOYEE_DOCUMENT_SIGNED_URL_SECRET` riêng.
  - **Catalog 1.0.10 manifest sync**: root + resource `plugin.json` đồng bộ (version/ui/tag); `open-erp validate` PASS; runtime rebuild chờ QA.
  - Items đồng bộ: FEAT-36…38 + TASK-426…438 **Done (QA)**; TR-S07-001 **1.17**; **[REV-S07-001 1.0](../sprints/sprint_07_plugin_employee/09_review/01_REV-S07-001_sprint_07_dod_review.md)** Draft ready — chờ chủ dự án duyệt để đóng Sprint.
- **Commit `52fee05c` + runtime E2E PASS (TR 1.18 / REV 1.1, 2026-11-01)**:
  - Commit toàn bộ Sprint 07 (464 file, +74.081/−5.449); backend mới deploy với **V7.0.7 apply thật** trên dev DB.
  - **employee 1.1.22** (signed URL trả gateway prefix + `tenant_id`), **catalog 1.0.10** (bundle JAR + UI document types) — publish/upgrade tenant QA ACTIVE, lifecycle 7 bước OK.
  - **Signed URL E2E 9/9**: tải tài liệu KHÔNG cần Bearer qua gateway signed passthrough (`PluginRuntimeGatewayResource` — GET `…/signed-documents/**` với `sig`+`tenant_id`); tampered/forged/expired đều 403, replay trong TTL 200; browser employee/catalog **0 console error**.
  - TR-S07-001 **1.18** (mục 2.6 runtime E2E), REV-S07-001 **1.1** Ready for review.

### Sprint 06 — ĐÃ ĐÓNG (2026-10-29): Nền tảng phát triển plugin

- Template 2.0 zero-DB + CLI tương tác: `create`, `generate entity|field|relation|crud|menu|ui-contribution`, `validate`, `upgrade`, `package`, `publish`, `dev`; CLI tests 11/11 ([FEAT-33](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-33_plugin_template_and_cli.md)).
- Core render UI extension: slot/contribution runtime, WC/MF loaders, plugin-hosted slots, `/settings/system`; bỏ `PluginRenderMode.IFRAME` ([FEAT-34](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-34_core_rendered_ui_and_iframe_removal.md)).
- Catalog migrate iframe → Web Component **1.0.9**, desktop + mobile read-only; `in-app-notification` **1.0.7** thay bell Core, bell drawer, platform defaults + tenant override; drop bảng `tenant_notifications` ([FEAT-35](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-35_in_app_notification_plugin.md), [TASK-424](../sprints/sprint_06_plugin_dev_platform/07_items/TASK-424_complete_in_app_notification.md)).
- QA: [TR-S06-001](../sprints/sprint_06_plugin_dev_platform/08_testing/02_TR-S06-001_sprint_06_test_report.md) 1.5 — **22/22 AC PASS**, 7 bug Resolved (BUG-154…160), backend 32/32, CLI 11/11, web/mobile build PASS, i18n 13/13, desktop + mobile 0 console error/overflow 0.
- Đóng gói: [REV-S06-001](../sprints/sprint_06_plugin_dev_platform/09_review/01_REV-S06-001_sprint_06_dod_review.md) — PM DoD PASS + khách hàng nghiệm thu, **Sprint 06 CLOSED 2026-10-29**; 0 Critical/High mở.
- Docs: UG-S06-001 1.4 + 13 ảnh; create plugin/web packaging/shared UI/deployment/CLI guides đồng bộ; bỏ hướng dẫn iframe/CORE_IN_PROCESS.

### Sprint 05 — ĐÃ ĐÓNG (2026-10-29): Catalog plugin

- Plugin catalog độc lập `plugins/catalog`: zero-DB + gRPC data gateway/mTLS, core-owned migrations, UI iframe desktop/mobile, shared runtime **1 container/version/scope** ([TASK-406](../sprints/sprint_05_catalog_plugin/07_items/TASK-406_plugin_runtime_per_version.md)).
- Quan hệ loại + workspace cha/con trong item drawer; clone/sync system type; bỏ action inline ở type list ([FEAT-31](../sprints/sprint_05_catalog_plugin/07_items/FEAT-31_catalog_type_relations_child_picker.md), [FEAT-32](../sprints/sprint_05_catalog_plugin/07_items/FEAT-32_catalog_tenant_system_type_clone_sync.md), [TASK-404](../sprints/sprint_05_catalog_plugin/07_items/TASK-404_catalog_item_relation_workspace_ux.md), [TASK-405](../sprints/sprint_05_catalog_plugin/07_items/TASK-405_catalog_type_list_remove_inline_actions.md)).
- QA: [TR-S05-002](../sprints/sprint_05_catalog_plugin/08_testing/03_TR-S05-002_plugin_architecture_test_report.md) PASS kiến trúc; [TR-S05-003](../sprints/sprint_05_catalog_plugin/08_testing/04_TR-S05-003_feat31_32_test_report.md) PASS FEAT-31/32; [TR-S05-004](../sprints/sprint_05_catalog_plugin/08_testing/05_TR-S05-004_task404_task406_test_report.md) PASS TASK-404/406. Backend 268 PASS/0 fail/1 skip; i18n 13/13; desktop + mobile 390×844 0 console error.
- Đóng gói: [REV-S05-001](../sprints/sprint_05_catalog_plugin/09_review/01_REV-S05-001_sprint_05_dod_review.md) — PM DoD PASS + khách hàng nghiệm thu, **Sprint 05 CLOSED 2026-10-29**; 0 Critical/High mở. Backlog Medium: [TASK-407](../sprints/sprint_05_catalog_plugin/07_items/TASK-407_cli_scaffold_zero_db.md) (CLI scaffold zero-DB) — **Done (QA) trong Sprint 06**.

### Sprint 03 — ĐÃ ĐÓNG (2026-10-05)

- Code: BUG-117 (data policy tenant-unique + backfill admin), BUG-118 (org mặc định khi đăng ký), BUG-119/120 (route-state + drawer flush), TASK-354 (avatar qua `TenantFileStorage`), BUG-98 (notification bell + banner), TASK-346 (cycle detection + recovery job), TASK-347 (CLI `publish`).
- [QA-03](../sprints/sprint_03_plugin_manager/08_testing/QA-03_qa_verification_2026-10-05.md) xác nhận **8/8 item PASS**; phát hiện + sửa 2 lỗi Medium (envelope lỗi endpoint binary; deep-link drawer organization).
- Đóng theo chỉ đạo chủ dự án; chữ ký độc lập/khách hàng ghi rõ tại mục 5/9 [biên bản Sprint 03](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md).

### Sprint 04 — KHỞI TẠO TÀI LIỆU (Discovery, 2026-10-05)

- Tạo Sprint-Pack `sprint_04_ui_ux_experience` bước 00–07 cho 6 mảng: theme/design tokens, motion & animation, icon Feather, context menu danh sách, loading bar & skeleton theo vùng, mở rộng đa ngôn ngữ.
- Trạng thái: RAW/ANL/BENCH/CONF/SOL/DES/FEAT đều **Draft/To Do**; **CONF-S04-001 Pending** (scope chờ khách xác nhận). Chưa có mã nguồn Sprint 04.
- Quyết định khách đã chốt: theme **theo tenant** (≥3 theme), context menu **chỉ Desktop**, **top progress bar** + skeleton theo vùng, **13 locale** (gồm `ar` ⇒ cần khung RTL), animation nhanh/ưu tiên hiệu năng; **vuông vắn chỉ bắt buộc theme mặc định** (đã cập nhật [ui_ux_standards](../../.agents/rules/ui_ux_standards.md) + [AGENTS.md](../../AGENTS.md)).

### Quy trình & tài liệu — 2026-10-05

- [TASK-349](../sprints/sprint_03_plugin_manager/07_items/TASK-349_standardize_sdlc_and_developer_documentation.md): thống nhất phối hợp AI, quyền ghi, dependency/handoff, ID/phiên bản/thứ tự đọc và nguồn gate.
- Bổ sung onboarding developer, sửa hướng dẫn coding/shared UI, bổ sung lộ trình đọc cho Sprint 01–03, chuẩn hóa templates và checker tài liệu.
- [Review workflow](../sprints/sprint_03_plugin_manager/09_review/04_REV-S03-004_sdlc_workflow_review.md) ghi kiểm chứng/giới hạn; đây là thay đổi tài liệu, không công bố release hoặc nghiệm thu sản phẩm.

### Sprint 01 - ĐÃ ĐÓNG (2026-09-18)
- Core IAM hoàn chỉnh: Đăng ký cá nhân/doanh nghiệp, Đăng nhập & chọn Workspace, Quên mật khẩu, 2FA TOTP, Quản lý tài khoản trên Web (Angular 22) + Mobile (Ionic 8).
- Chất lượng: 46/46 BUG Done; backend 30/30 test PASS; Web/Mobile build PASS; Theme Sáng/Tối/Hệ thống; responsive điện thoại.
- Tài liệu: UG-01 User Guide (25 ảnh), TR-01 Test Report, Entity Registry.

### Sprint 02 - CONFIRMATION GATE ĐÃ ĐƯỢC PHÊ DUYỆT (2026-09-18) - SẴN SÀNG LẬP TRÌNH
- Khách hàng đã ký duyệt `CONF-01` + toàn bộ **9 mục Phụ lục rà soát**; Confirmation Gate chính thức ĐÓNG, Sprint 02 chuyển sang Bước 7 (Lập trình).
- Tài liệu đã rà soát & đồng bộ: 22+ tài liệu BA/PM + Kiến trúc (7 Data Scopes, RBAC runtime `@RequirePermission`, quota enforcement, Break-Glass APIs, role-source migration, Tenant state machine + EXPIRED, Multi-Branch Manager, Audit Log Storage hash chain/partition, Super Admin Lifecycle + CLI, endpoint/i18n mapping/test cases, Flyway V2 + integrity constraints, guard FE/Mobile).
- Backlog: **65 item** trong `07_items/` (`BUG-49→73`, `TASK-267→297`, `FEAT-10→18`) — TASK-297 (guard SUPPORT_ENGINEER) bổ sung đầu Wave 3.
- **Wave 1 (Foundation) hoàn tất 2026-09-18**: Flyway `V2.0.0` + `V2.0.1` (13 bảng mới + partition audit tháng; seed 24 permissions, 5 system roles, 16 user_roles, 14 primary branch assignments); Entity Registry 20 entity; `/q/health` UP (Database + Redis); backend `mvn test` 51/51 PASS; Web + Mobile build PASS (i18n 578/316 key parity).
- **Wave 2 (Backend APIs + Enforcement Engine) hoàn tất 2026-09-18**: Enforcement Engine (`UserSecurityContext` Redis `sec:ctx` TTL 15 phút, `@RequirePermission` + `PermissionEnforcementFilter`, 7 Data Scope, `TenantQuotaService`, Reference Entity `/api/v1/core/sample-records`); Platform APIs (login `platform_role`, impersonation ≤30 phút, tenants/users/health, audit hash chain SHA-256 + verifier + partition/retention, admins lifecycle + CLI, tenant lifecycle job); Organization/IAM APIs (cây tổ chức, memberships/branch assignments, roles CRUD, role-permissions, user-role, data-resources/data-policies, cross-tenant guards). Full `mvn test` **157/157 PASS** (PostgreSQL + Redis thật); Web + Mobile build PASS; **48/64 item Done** (12 In Progress, 4 To Do).
- **Wave 3 (Tích hợp enforcement + sửa vòng lặp mật khẩu + guard SUPPORT_ENGINEER) hoàn tất 2026-09-18**: retrofit `@RequirePermission` toàn bộ IAM/Organization + API legacy (`PermissionRetrofitApiTest`, `AuditWiringTest`); quota call site thật `AuthService.registerBusiness/verifyEmail/resolveTenantAndIssueToken` → `AccountService.enforceUserQuota` (409 `PLATFORM_TENANT_QUOTA_EXCEEDED`); guard `@BlockDuringImpersonation` (403 `SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN`) cho export/change-password/2FA; plugin allowlist `TenantPluginAllowlistService` (403 canonical `PLATFORM_PLUGIN_NOT_ALLOWED`); fix vòng lặp `PLATFORM_PASSWORD_CHANGE_REQUIRED` (clear cờ + allowlist + audit `PLATFORM_ADMIN_PASSWORD_CHANGED`); guard SUPPORT_ENGINEER đồng bộ Web/Mobile; FE role matrix dùng GET thật, user picker `GET /iam/users`, guard đọc claim `permissions`, trang must-change-password. Full `mvn test` **178/178 PASS** (PostgreSQL + Redis thật); Web + Mobile build PASS; **55/65 item Done** (10 In Progress, 0 To Do).

### Sprint 02 - ĐÃ ĐÓNG (2026-09-19) - DoD Gate PASS
- **Nghiệm thu cuối (TR-02)**: fix & xác nhận PASS toàn bộ bug High còn lại — **BUG-78/82** (job sweeper impersonation chạy worker thread, phiên quá hạn tự đóng `TIMEOUT` + audit, 0 lỗi JTA/IO thread), **BUG-80** (catalog plugin tùy chọn + switch sales/unknown-x, không mất dữ liệu khi lưu), **BUG-81** (Web Platform hết tràn ngang 54px, Drawer full-width 390); nâng cấp **FEAT-19** (Canvas graph ~60 FPS, cây 405 node, zoom/pan/F5), **FEAT-20** (plugin list dọc + search + đếm X/Y), **TASK-298** (13 màn × 390/768 overflow 0) → Done. Phát sinh **BUG-83** (Medium, touch target shared topbar/nav) — FE đã fix + build PASS.
- **Kiểm chứng**: full `mvn test` **193/193 PASS** (PostgreSQL + Redis thật, không H2); Web + Mobile build PASS; **239 ảnh QA**, **0 console error**, overflow 0 toàn bộ; **0 Critical/High** mở.
- **Đóng gói tài liệu**: **REV-02** sprint review (demo checklist, retrospective, tồn đọng); **UG-02** User Guide kèm **27 ảnh** (`docs/06_user_guides/sprint_02_superadmin_rbac_user_guide.md`); cập nhật deployment guide (bootstrap secret/emails, plugin catalog, TTL impersonation, jobs nền, CLI `admin-cli`, timezone UTC); chuyển FEAT-10→18 sang `Done`, TASK-293 → `Deferred`.
- **Kết quả item**: **77/78 Done** (BUG-49→83: 35; FEAT-10→20: 11; TASK-267→298: 31), **1 Deferred** (TASK-293 Medium), 0 `To Do`/`In Progress`.

### Sprint 03 - Code hoàn tất & QA Dual-mode (2026-10-04) — `[ ]` CHƯA ĐÓNG (chờ ký duyệt)
- **Tính năng**: FEAT-21 (Plugin Manager — danh mục/phiên bản, một bảng `tenant_plugins`, vòng đời cài/gỡ/bật/tắt/nâng cấp/rollback, soft uninstall giữ dữ liệu, khóa khẩn cấp + cưỡng chế gỡ + thông báo, plugin riêng tenant, Marketplace Web + Mobile read-only); FEAT-22 (`@open-erp/cli` zero-dependency: `create`, `generate entity|menu|ui-contribution`, `validate`, `package` checksum SHA-256, `link`, `inspect`, `dev`); FEAT-23 (3 kênh phân phối Docker Hub / Image Registry / JAR + Web bundle, MinIO, image builder Docker/Kaniko, Deployer container-per-tenant Docker/K8s, Tenant Datasource Router schema riêng + DB role least privilege, Plugin Host WC/MF/iframe).
- **Kiểm thử**: backend full suite **211/211 PASS** trên PostgreSQL + Redis thật (không H2; bổ sung sau → **220/220 PASS**); Web/Mobile `ng build` PASS; CLI smoke 3/3; i18n parity Web 864/864 · Mobile 535/535. **QA dual-mode browser thật 40/40 PASS, 0 console error** (tenant 18/18, route-state 8/8, platform 6/6, Ionic 390×844 8/8) + các vòng bổ sung 4/4, 9/9, 5/5; ảnh tại `08_testing/evidence/screenshots/`.
- **E2E**: `npm run e2e:plugin` (CLI create → package → cài lên dev local → container/schema/ledger `ACTIVE`) PASS 2026-10-04; fix BUG-109/110/112/113/115/116/99 kèm bằng chứng.
- **Item**: **174 tổng** — **167 `Done`/`Resolved`**; **7 chưa hoàn tất** gồm 4 BUG `In Review` (**BUG-86, BUG-92, BUG-93, BUG-94** — chờ Reviewer ký) và 3 `Deferred → Sprint 04` (**BUG-98, TASK-346, TASK-347**); **TASK-348** `In Review` (7/7 màn chính Done); **TASK-331/TASK-337** `In Progress` (cần hạ tầng registry thật).
- **Tài liệu**: [REV-03 sprint_review.md](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md) trạng thái **CHƯA ĐÓNG — CHỜ KÝ DUYỆT**; cập nhật `task_board.md`, `work_log.md`. **User Guide UG-03 đang được soạn song song**, chưa ban hành.
- **Trạng thái**: **KHÔNG tuyên bố đã đóng Sprint**. Còn 4 điều kiện: Reviewer ký 4 BUG + TASK-348; ban hành UG-03 kèm ảnh; PM ban hành `sprint_review.md`; Khách hàng sign-off Bước 7/8/9.

### Known Issues
- Không còn issue mở cho Sprint 01 (đã đóng 2026-09-18).
- Sprint 02: **77/78 item Done**; **1 `Deferred`** (TASK-293 — cold archive audit MongoDB/S3 WORM + legal hold, Medium, cần Docker Compose profile `mongo`/`storage`); **0 `To Do`/`In Progress`**; **0 bug mở mức Critical/High** (toàn bộ BUG-49→83 đã Done). Sprint 02 đã **ĐÓNG theo DoD Gate ngày 2026-09-19**, chờ chữ ký nghiệm thu khách hàng tại REV-02.
- Tồn đọng chuyển Sprint 03: TASK-293 (cold archive); API mời/thêm thành viên (quota hiện enforce ở luồng đăng ký); storage quota (chờ module upload); Remote CLI script + subcommand mở rộng; QA re-measure BUG-83 runtime.

### Fixed
- BUG-51/TASK-267: Enforce quyền chức năng runtime toàn bộ IAM/Organization + API legacy (403 `IAM_PERMISSION_DENIED_FUNCTIONAL`); self-profile `GET/PUT /account/profile` default-allow có chủ đích.
- BUG-53: Wire quota call site thật trong luồng đăng ký (409 `PLATFORM_TENANT_QUOTA_EXCEEDED`, params `{limit, current}`).
- BUG-68: Chặn export secret/đổi mật khẩu/2FA trong phiên impersonation (403 `SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN`).
- TASK-270: Enforce plugin allowlist (403 canonical `PLATFORM_PLUGIN_NOT_ALLOWED`, audit `PLUGIN_ACCESS_DENIED`).
- Sửa vòng lặp `PLATFORM_PASSWORD_CHANGE_REQUIRED`: clear cờ sau đổi mật khẩu + allowlist `POST /account/change-password`/`GET /account/profile`, audit `PLATFORM_ADMIN_PASSWORD_CHANGED`.
- TASK-297: Đồng bộ guard platform Web/Mobile cho SUPPORT_ENGINEER (read-only, `/platform/admins` chỉ SUPER_ADMIN).
- BUG-74: Bổ sung `allowed_plugins` vào danh sách tenant để Drawer Hạn mức không ghi đè mất plugin.
- BUG-75: Impersonation token mang `session_id`, gọi được API org/iam trong phiên.
- BUG-76: Token cũ bị chặn sau đổi mật khẩu bắt buộc + tự điều hướng về `/login`.
- BUG-77: Toggle mobile đạt touch target ≥40px (44×40).
- BUG-78: Sửa vòng lặp phiên impersonation quá hạn chặn khóa tenant (đóng lại sau fix BUG-82).
- BUG-79: Timestamp hiển thị theo timezone/locale người dùng (+7h với `Asia/Ho_Chi_Minh`, null `—`).
- BUG-80: Catalog plugin config-driven `openerp.platform.plugin-catalog` + merge catalog, switch tùy chọn hoạt động.
- BUG-81: Web Platform hết tràn ngang tại 390×844 (+54px → 0), Drawer full-width.
- BUG-82: `ImpersonationTimeoutJob` chạy worker thread, phiên quá hạn tự đóng `TIMEOUT` + audit, hết lỗi JTA IO thread.
- BUG-83: Shared topbar hamburger + nav Settings đạt touch target ≥40px tại ≤639px (FE fix, build PASS; QA re-measure runtime Sprint 03).
- BUG-48: Enforce độ phức tạp mật khẩu (hoa+thường+số+đặc biệt) cho đăng ký cá nhân/doanh nghiệp và đặt lại mật khẩu; trả VALIDATION_PASSWORD_TOO_WEAK.
- BUG-47: Chuẩn hóa API contract 4 khuôn mẫu - validation errors[{field,code,params}], sessions data.items, envelope luôn có data (null), malformed JSON code.
- Sửa toàn bộ liên kết hỏng và chuẩn hóa đường dẫn theo cấu trúc Sprint-Pack (00-09) trong `docs/`, templates, changelog, work log và file quy tắc `.agents/`.
- Đồng bộ thiết kế 2FA (nơi lưu Backup Codes, endpoint, thời điểm trả mã dự phòng, khóa sau 3 lần nhập sai) giữa ANL-01, DES-01, DES-02 và FEAT-05.
- Bổ sung thiết kế Personal Workspace, dữ liệu tạm thời trong Redis và các endpoint auth còn thiếu (`refresh`, `logout`, `resend-verification`).

### Added
- Khởi tạo quy trình phát triển phần mềm chuẩn mực 9 bước Docs-driven Multi-Agent SDLC.
- Cấu hình quy tắc dự án trong `.agents/rules/sdlc_process.md` và `AGENTS.md`.
- Playbook kỹ năng đa vai trò trong `.agents/skills/sdlc-workflow/SKILL.md`.
- Bộ khung tài liệu giao tiếp và biểu mẫu trong thư mục `docs/`.
- Tích hợp mô hình Agile Sprints: Quản lý task, bug, feature, refactor dưới dạng từng file độc lập.
- Thiết lập quy tắc đóng Sprint nghiêm ngặt (Không còn item > Medium).
- Bộ biểu mẫu Agile trong `docs/system/templates/`.
- Ban hành quy chuẩn Kiến trúc Microservices và Multi-Tenant SaaS.
- Thiết lập ranh giới Core tối giản (Auth, Account, RBAC, Data RBAC, Plugin Manager) và hệ sinh thái Plugin nghiệp vụ độc lập.
- Thiết lập cơ chế Semantic Versioning và Data Migration hai chiều (`up`/`down`) an toàn theo từng Tenant.
- Ban hành bản thiết kế kiến trúc [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) và mẫu [PLUGIN_SPEC_TEMPLATE.md](../system/templates/PLUGIN_SPEC_TEMPLATE.md).
- Ban hành Tech Stack chuẩn mực: Backend **Quarkus (Java)**, Web **Angular >= 22 + Tailwind CSS v4**, Mobile **Ionic 8 + Angular**.
- Ban hành quy tắc Component-First cho Thư viện giao diện dùng chung (Shared UI Library) và hạn chế tối đa thư viện bên thứ 3.
- Ban hành cơ chế Entity Registry cho các thực thể CSDL của module/plugin.
- Tích hợp hạ tầng lưu trữ & messaging quy mô lớn: PostgreSQL (hỗ trợ Shared DB, Database-per-Tenant, Master - Slave / Read-Replicas), MongoDB Replica-Set, Redis và Apache Kafka.
- Ban hành ma trận phân định tính năng Desktop (đầy đủ) vs Mobile (tối giản).
- Tích hợp `docker-compose.yml` cho toàn bộ hệ sinh thái dịch vụ Local Dev (PostgreSQL Primary/Replica, MongoDB, Redis, Kafka, Kafka UI, MinIO, Mailpit).
- Cung cấp bộ công cụ điều phối tập trung đa nền tảng (`Makefile`, `scripts/dev/*.sh`, `scripts/dev/*.bat`) cho Backend Quarkus, Web Angular và Mobile Ionic.
- Xây dựng cấu hình đóng gói & triển khai Staging/Production (`deployments/docker/` và `deployments/k8s/` qua Kustomize) kèm script tự động (`scripts/deploy/`).
- Bổ sung 3 bộ tài liệu cốt lõi vào hệ thống tài liệu dự án:
  - `docs/06_user_guides/`: Hướng dẫn sử dụng phần mềm chuẩn mực, bắt buộc có hình ảnh trực quan (`assets/`).
  - `docs/07_deployment_guides/`: Hướng dẫn cài đặt & triển khai (Local, Docker Staging, K8s Production).
  - `docs/08_developer_guides/`: Hướng dẫn phát triển phần mềm (Coding standards Quarkus/Angular, Plugin guide, Shared UI guide).
- Tối ưu hóa tài nguyên Local Dev: Chuyển đổi `docker-compose.yml` sang cơ chế phân tầng Profiles. Mặc định chỉ chạy tối thiểu PostgreSQL Primary + Redis (~300MB RAM); các dịch vụ nặng (Kafka, MongoDB, Read-Replica, MinIO, Mailpit) chạy on-demand theo từng module. Bổ sung giới hạn memory cho toàn bộ local containers.
- Ban hành Chính Sách Kiểm Thử Thực Dụng: Bãi bỏ viết Unit Test cho Frontend (Angular/Ionic), chuyển sang Kiểm thử thủ công trên Trình duyệt (Browser Manual Testing) cho QA/QC; tập trung Unit Test tự động cho 100% logic Backend Quarkus Java.
- Ban hành Quy Chuẩn UI/UX ERP Hiện Đại: Mật độ thông tin cao (font chữ nhỏ `text-xs`/`text-sm`, đệm hẹp `p-1`/`p-2`), thiết kế vuông vắn sắc nét (`rounded-none`/`rounded-sm`), và triết lý Anti-Modal (thay thế Modal bằng Angular Router, Drawer trượt từ cạnh phải hỗ trợ xếp chồng, và Chia màn hình đa cột).
- Khởi động Sprint 01: Core Identity, Access & Account Management:
  - Thiết lập kế hoạch Sprint 01 (`sprint_plan.md`) và 6 Feature tracking files (FEAT-01 đến FEAT-06).
  - Hoàn tất tài liệu phân tích nghiệp vụ (RAW-01, ANL-01, BENCH-01, CONF-01).
  - Ban hành bản thiết kế giải pháp và chi tiết kỹ thuật (SOL-01, CORE_IAM_DATABASE_SCHEMA, CORE_IAM_API_SPEC, CORE_IAM_UI_SPEC).
- Ban hành Quy Chuẩn API Contract Đa Ngôn Ngữ (i18n Code-Driven): Bãi bỏ hardcode message văn bản trong API responses, chuẩn hóa envelope bằng mã định danh `code` và `params` nội suy cho Frontend tự chủ chuyển ngữ.
- Khách hàng phê duyệt xác nhận bổ sung tài liệu Sprint 01 sau rà soát nhất quán (CONF-01 Mục 3), chính thức chuyển sang Bước 7 - Lập trình.
- FEAT-07: Web responsive cho điện thoại + Mobile Navigation Drawer (menu/language/theme/logout) và Theme Switcher System/Light/Dark (class-based dark mode, persist localStorage).
- FEAT-08: Ionic Mobile Side Menu (thông tin tài khoản, menu, ngôn ngữ, theme, đăng xuất) + Theme Switcher class-based Sáng/Tối/Hệ thống (Ionic dark.class.css + Tailwind class strategy, persist localStorage).
- FEAT-09: Ionic Mobile - tối ưu màn hình Auth cho điện thoại (touch target, safe-area) và chuẩn hóa điều hướng NavController (forward/back/root, replaceUrl) cho back/forward mượt mà.
- **UG-02**: Hướng dẫn sử dụng Sprint 02 (Super Admin, RBAC & phân quyền dữ liệu) kèm **27 ảnh chụp thật** tại `docs/06_user_guides/sprint_02_superadmin_rbac_user_guide.md` + `assets/sprint_02_superadmin_rbac/`.
- **REV-02**: Biên bản nghiệm thu & đóng Sprint 02 với demo checklist, bài học kinh nghiệm và danh sách tồn đọng chuyển Sprint 03 (`docs/sprints/sprint_02_superadmin_rbac/09_review/sprint_review.md`).
- **Deployment config Sprint 02**: tài liệu hóa `OPENERP_ADMIN_BOOTSTRAP_SECRET`, `openerp.platform.bootstrap-emails`, `openerp.platform.plugin-catalog`, TTL impersonation, các job nền (partition/retention/lifecycle/impersonation-timeout), CLI `admin-cli` (bootstrap/list-admins/grant-admin/revoke-admin) và lưu ý timezone UTC trong bộ tài liệu `docs/07_deployment_guides/`.
