| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | DEV-READ-001 |
| Trạng thái | Reviewed |
| Phiên bản | 1.1 |
| Cập nhật | 2026-12-06 |
| Owner | Codex — Developer documentation |
| Reviewer | Codex kiểm tra tích hợp; Singer review độc lập theo phạm vi TASK-349; không phải phê duyệt của khách hàng |
| Phạm vi | Lộ trình đọc xuyên Sprint cho dev mới; không xác nhận QA hoặc đóng Sprint |
| Đầu vào | [Docs index](../README.md), [chuẩn tài liệu](../../.agents/rules/documentation_standards.md), source/config/scripts được dẫn trong [DEV-OVERVIEW-001 v1.0](01_project_walkthrough.md) |
| Đọc trước | [Docs index](../README.md) — chọn lộ trình theo vai trò |
| Đọc tiếp | [DEV-OVERVIEW-001 v1.0](01_project_walkthrough.md) — hiểu repo và request thật |

# Bắt đầu đọc dự án dành cho lập trình viên

Đây là điểm bắt đầu trong bộ hướng dẫn phát triển. Đọc lộ trình dev mới trước, sau đó mới tra lịch sử Sprint hoặc tài liệu chuyên sâu theo công việc. Tên các guide legacy được giữ nguyên để các liên kết hiện có tiếp tục dùng được.

`Reviewed` là trạng thái của tài liệu này; không phải xác nhận ứng dụng đã vượt qua QA hoặc Sprint đã được nghiệm thu. Nội dung mô tả checkout tại ngày cập nhật bằng cách đọc tài liệu, source và cấu hình; không chạy build, test hay hạ tầng trong lần biên soạn này.

## 1. Lộ trình dev mới: đọc theo thứ tự này

| Thứ tự | Tài liệu | Đọc để hiểu / kết quả cần đạt |
| :--- | :--- | :--- |
| 1 | [Bản đồ tài liệu dự án](../README.md) | Biết tài liệu toàn cục, Sprint-Pack và ba nhóm user/deployment/developer guides nằm ở đâu. |
| 2 | [Project walkthrough](01_project_walkthrough.md) | Hiểu Core, plugin, tenant; tìm được source; lần theo một request thật; biết cách build/run/test và nhận item. |
| 3 | [Quy tắc dự án](../../AGENTS.md), [Master Index SDLC](../../.agents/rules/sdlc_process.md), [Core SDLC](../../.agents/rules/core_sdlc.md) | Hiểu cổng xác nhận, thứ tự 00–09 và điều kiện đóng Sprint. |
| 4 | [System Blueprint](../system/architecture/SYSTEM_BLUEPRINT.md), [Entity Registry](../system/entity_registry/README.md) | Nắm kiến trúc mục tiêu, ranh giới Core/plugin và yêu cầu đăng ký entity. Đối chiếu phần hiện trạng trong walkthrough trước khi coi sơ đồ là implementation. |
| 5 | [Quy tắc Developer](../../.agents/rules/agent_developer.md), [API/i18n](../../.agents/rules/api_standards.md), [UI/UX](../../.agents/rules/ui_ux_standards.md), [Coding standards](coding_standards.md), [Chuẩn tài liệu](../../.agents/rules/documentation_standards.md) | Nắm chuẩn bắt buộc cho Java/Angular, DTO, tenant, i18n, shared UI, kiểm thử và tài liệu. Đọc cách đối chiếu nguồn ở mục 2. |
| 6 | [Local setup](../07_deployment_guides/local_setup_guide.md), [Scripts root](../../package.json), [Node runner](../../scripts/run.mjs) | Chuẩn bị môi trường và hiểu tác dụng thật của từng lệnh; không cần bật toàn bộ dịch vụ để đọc dự án. |
| 7 | [Hướng dẫn dùng Core IAM](../06_user_guides/sprint_01_core_iam_user_guide.md), [Hướng dẫn Super Admin/RBAC](../06_user_guides/sprint_02_superadmin_rbac_user_guide.md) | Nhận diện màn hình và hành vi người dùng bằng ảnh trước khi sửa source. |
| 8 | `00_READING_GUIDE.md` của Sprint chứa item được giao, chọn từ mục 4 | Theo các link 01 → 04 → 05 → 06 → 07; kiểm tra phạm vi đã xác nhận và thiết kế rồi mới implement. |
| 9 | [Quy trình nhận item và bàn giao](01_project_walkthrough.md#6-nhận-item-implement-và-bàn-giao-tài-liệu), [Quy tắc QA](../../.agents/rules/agent_qa.md), [Playbook SDLC](../../.agents/skills/sdlc-workflow/SKILL.md) | Biết điều gì cần ghi trong item, bằng chứng kiểm thử nào phải có và ai duyệt hoàn tất. |

Sau lộ trình này, dev nên tự chỉ ra được màn hình cần sửa, endpoint liên quan, service/model/migration, tenant context và item đang quản lý thay đổi.

## 2. Phân biệt quy tắc, thiết kế và implementation

- **Quy tắc** trong `AGENTS.md` và `.agents/rules/` mô tả điều bắt buộc khi làm việc. **Thiết kế** trong Blueprint/Sprint `06_designs/` mô tả phương án đã chọn. **Source/config/scripts** cho biết checkout đang thực thi gì. **Báo cáo QA** chỉ chứng minh phạm vi và thời điểm được ghi trong báo cáo.
- [coding_standards.md](coding_standards.md) dùng package `com.vn9melody.openerp`, cấu trúc module thật và `jakarta.transaction.Transactional`; truy vấn phải thể hiện tenant context. Backend hiện cấu hình datasource primary; read-replica cần thiết kế và triển khai routing riêng, không tự phát sinh từ annotation giao dịch.
- [shared_ui_contribution_guide.md](shared_ui_contribution_guide.md) dẫn exports `shared/index.ts`, mappings `@shared`/`@shared/*` và ví dụ `.ts`/`.html` tách riêng dùng component, i18n, design enums thực. Dùng các mẫu này để đóng góp tại `src/frontend/shared/` rồi mới tích hợp Web/Mobile.
- [create_new_plugin_guide.md](create_new_plugin_guide.md) có lệnh npm/npx cho CLI. CLI trong checkout có `private: true`; dùng runner local theo walkthrough, không suy ra gói đã được phát hành công khai lên npm.

Nếu source khác thiết kế hoặc guide, ghi khác biệt vào item và thống nhất cập nhật thiết kế trước khi đổi contract/schema; không xem khác biệt là ngoại lệ được tự động chấp thuận.

## 3. Chọn nhánh tài liệu theo việc được giao

| Công việc | Đọc tiếp theo thứ tự |
| :--- | :--- |
| Backend Core / RBAC / tổ chức | [Developer rules](../../.agents/rules/agent_developer.md) → thiết kế DB/API trong Sprint của item → [Core IAM Registry](../system/entity_registry/CORE_IAM_REGISTRY.md) / [Superadmin RBAC Registry](../system/entity_registry/SUPERADMIN_RBAC_REGISTRY.md) → source và test được dẫn trong walkthrough. |
| Shared UI / Web / Mobile | [UI/UX rules](../../.agents/rules/ui_ux_standards.md) → [Shared UI guide](shared_ui_contribution_guide.md) → [shared/index.ts](../../src/frontend/shared/index.ts) → UI spec của Sprint → [QA dual-mode](../../.agents/rules/agent_qa.md). |
| Plugin mới / Plugin Manager | [Plugin development guide](create_new_plugin_guide.md) → [CLI README local](../../tools/open-erp-cli/README.md) → [Sprint 06 reading guide](../sprints/sprint_06_plugin_dev_platform/00_READING_GUIDE.md) → [Web packaging](plugin_web_packaging_guide.md) → [Plugin infrastructure](../07_deployment_guides/plugin_manager_infrastructure_guide.md). |
| Build / triển khai | [Local setup](../07_deployment_guides/local_setup_guide.md) → [Docker deployment](../07_deployment_guides/docker_deployment_guide.md) → [K8s production](../07_deployment_guides/k8s_production_guide.md) → [deployments](../../deployments/). Lệnh build không đồng nghĩa với triển khai hay nghiệm thu. |
| Office WebApp / PDF | [Office WebApp developer guide](office_webapp_developer_guide.md) → [PDF renderer source](../../plugins/office-webapp/web/src/app/core/office/pdf-render.ts) → [Sprint 12 QA sign-off](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md). |
| Document Template | [Document Template developer guide](document_template_developer_guide.md) → [Sprint 16 reading guide](../sprints/sprint_16_plugin_document_template/00_READING_GUIDE.md) → [QA](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md). |

## 4. Tra lịch sử các Sprint sau khi hiểu dự án

Trạng thái dưới đây là trạng thái **được tài liệu hiện có ghi nhận**, không phải kết quả kiểm thử mới của lần biên soạn này. Đọc cả index, item và report; bảng tổng quan có thể chậm hơn các cập nhật chi tiết.

| Sprint | Phạm vi / trạng thái quản lý | Đọc tuần tự | Nguồn kiểm tra QA và nghiệm thu |
| :--- | :--- | :--- | :--- |
| 01 — Core IAM | Đăng ký, xác thực, tài khoản, tenant onboarding; biên bản ghi đã đóng 2026-09-18. | [Index 01](../sprints/sprint_01_core_iam/00_READING_GUIDE.md) | [QA report](../sprints/sprint_01_core_iam/08_testing/test_reports/test_report_sprint_01.md), [re-test](../sprints/sprint_01_core_iam/09_review/QA_RETEST_SPRINT_01.md), [sprint review](../sprints/sprint_01_core_iam/09_review/sprint_review.md). |
| 02 — Super Admin / RBAC | Quản trị nền tảng, tổ chức, quyền chức năng và data scopes; biên bản ghi đã đóng 2026-09-19, có TASK-293 Medium Deferred. | [Index 02](../sprints/sprint_02_superadmin_rbac/00_READING_GUIDE.md) | [QA report](../sprints/sprint_02_superadmin_rbac/08_testing/test_report.md), [sprint review](../sprints/sprint_02_superadmin_rbac/09_review/sprint_review.md). |
| 03 — Plugin Manager | Đã qua confirmation; code/QA hoàn tất; **đã đóng 2026-10-05** (QA-03 8/8 PASS, theo chỉ đạo chủ dự án; biên bản mục 9 ghi xác nhận qua chỉ đạo). | [Index 03](../sprints/sprint_03_plugin_manager/00_READING_GUIDE.md) | [QA-03 xác nhận cuối](../sprints/sprint_03_plugin_manager/08_testing/QA-03_qa_verification_2026-10-05.md), [sprint review](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md), [items](../sprints/sprint_03_plugin_manager/07_items/). |
| 04 — UI/UX Experience | Đã đóng 2026-10-06 (18/18 TC PASS, theo chỉ đạo chủ dự án): theme/design tokens, motion, icon, context menu, loading/skeleton, 13 locale. | [Index 04](../sprints/sprint_04_ui_ux_experience/00_READING_GUIDE.md) | [CONF-S04-001](../sprints/sprint_04_ui_ux_experience/04_confirmation/01_CONF-S04-001_sprint_04_scope.md), [FEAT-24…29](../sprints/sprint_04_ui_ux_experience/07_items/). |
| 05 — Catalog plugin | Đã đóng 2026-10-29 (REV-S05-001: PM DoD PASS + khách hàng nghiệm thu): plugin catalog độc lập zero-DB, gRPC gateway, shared runtime. | [Index 05](../sprints/sprint_05_catalog_plugin/00_READING_GUIDE.md) | [REV-S05-001](../sprints/sprint_05_catalog_plugin/09_review/01_REV-S05-001_sprint_05_dod_review.md), [TR-S05-002…004](../sprints/sprint_05_catalog_plugin/08_testing/). |
| 06 — Plugin dev platform | Đã đóng 2026-10-29 (REV-S06-001: PM DoD PASS + khách hàng nghiệm thu): template 2.0, CLI interact/CRUD/upgrade, slot runtime, bỏ iframe, notification 1.0.7, catalog WC 1.0.9. | [Index 06](../sprints/sprint_06_plugin_dev_platform/00_READING_GUIDE.md) | [REV-S06-001](../sprints/sprint_06_plugin_dev_platform/09_review/01_REV-S06-001_sprint_06_dod_review.md), [TR-S06-001](../sprints/sprint_06_plugin_dev_platform/08_testing/02_TR-S06-001_sprint_06_test_report.md). |
| 07 — Plugin Employee | **QA PASS implementation — chờ PM/customer review** (2026-10-31): employee 1.1.18 + organization 1.1.3 + notification 1.0.10 + catalog 1.0.9 + tenant switcher; catalog loại tài liệu, diff đề xuất, tenant defaults 8 phòng/2 bước duyệt, cấu hình duyệt sơ đồ node, role chip RBAC, notification link, unsaved guard, branch scope, DSAR export/erase, 64 ảnh/4 role; [TR-S07-001 1.15](../sprints/sprint_07_plugin_employee/08_testing/03_TR-S07-001_sprint_07_test_report.md). | [Index 07](../sprints/sprint_07_plugin_employee/00_READING_GUIDE.md) | [TR-S07-001 1.15](../sprints/sprint_07_plugin_employee/08_testing/03_TR-S07-001_sprint_07_test_report.md), [CONF-S07-001](../sprints/sprint_07_plugin_employee/04_confirmation/01_CONF-S07-001_sprint_07_scope_and_questions.md) 1.0 (chưa QA/REV). |

| 12 — Office WebApp | **ĐÃ ĐÓNG (CLOSED) 2026-12-05** ([REV-S12-001 2.0](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md)); QA retest toàn Sprint ĐẠT 2026-12-04: Word/Excel/PDF/Open/Integration PASS, 0 `Critical`/`High`/`Medium` mở (`BUG-279`/`BUG-280` Resolved); F2/F3 Medium accepted backlog; PowerPoint tạm dừng ngoài phạm vi đóng Sprint 12 (`TASK-476`/`TASK-548` backlog). | [Index 12](../sprints/sprint_12_office_webapp/00_READING_GUIDE.md) | [TR-S12-017](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 2.1, [REV-S12-001](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md) 2.0. |

| 16 — Document Template | **READY FOR OWNER ACCEPTANCE 2026-12-06**: plugin `document-template` (manifest 16 entity/51 query, 16 bảng + 2 seed), Studio kéo-thả/đa nguồn, render PDF/DOCX/XLSX/HTML, email/batch/audit; QA 4.3 PASS, 0 `Critical`/`High`/`Medium`/`Low` mở trong phạm vi; UI remediation đóng `TASK-551` + `BUG-292`…`BUG-300`; `TASK-S16-008` hardening Medium backlog. | [Index 16](../sprints/sprint_16_plugin_document_template/00_READING_GUIDE.md) | [TR-S16-001 4.3](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md), [REV-S16-001 2.0](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md), [DEV-S16-001](document_template_developer_guide.md). |
| 19 — Platform Hardening | **CLOSE-OUT KỸ THUẬT TR 1.7 2026-12-07 — QA PASS 32/32 AC, customer acceptance Pending**: 8 nhóm nền tảng (RLS + `TenantBaseEntity`; Read/Write datasource + PgBouncer + JPA Database-per-Tenant; Data Gateway 2 replica failover + proto 2 phiên bản; Outbox/Kafka/cache; shared MFE runtime + Shadow DOM + route/data rollback; `ErrorCode`/List State/route-change/Node/SDK; PDF Worker/PDFBox + progress/cancel; Playwright/K8s smoke/OTel). Backend **323 tests / 0 failures / 0 errors / 0 skipped, BUILD SUCCESS** (15m39s, PostgreSQL/Redis thật; OCI 4/4), gateway **7/7**, G2 JPA/provisioning/backup + 5 job context 14/14 PASS, G3 kill-pod failover PASS, G4 Kafka PASS, G5 12/12, G6 catalog 2/2 + route-change 2/2 + stable ID 1.398/0 + DOM 8+3 màn 0 trùng + build 11/11, G7 PDF 679/0 + E2E 8/8, G8 K8s/OCI PASS + OTel full-chain web `c8a40e…` 72 span/10 check + Kafka tenant `6b1d9e…` 14/14; `BUG-301`–`BUG-310` Resolved; `TASK-560` dashboard/staging backlog Sprint 20. | [Index 19](../sprints/sprint_19_platform_hardening/00_READING_GUIDE.md) · [TR 1.7](../sprints/sprint_19_platform_hardening/08_testing/02_TR-S19-001_platform_hardening_qa.md) · [REV 1.5](../sprints/sprint_19_platform_hardening/09_review/01_REV-S19-001_sprint_19_dod_review.md) | 0 mọi mức mở; customer acceptance Pending. |

Sprint 03 đã đóng 2026-10-05, Sprint 04 đã đóng 2026-10-06, Sprint 05 và 06 đã đóng 2026-10-29, Sprint 07 đã đóng 2026-11-02, Sprint 08 đã đóng 2026-11-11, Sprint 12 đã đóng 2026-12-05. Sprint 16 **READY FOR OWNER ACCEPTANCE 2026-12-06**. Sprint 17 và 18 mới có bước 00–04; `CONF-S17-001`/`CONF-S18-001` đã Approved nhưng chưa có `SOL`/`DES`/item. Sprint 19 **CLOSE-OUT KỸ THUẬT TR 1.7 2026-12-07** theo Owner-directed implementation; `CONF-S19-001` không phải chữ ký khách hàng; backend full suite **323 tests / 0 failures / 0 errors / 0 skipped, BUILD SUCCESS** (15m39s); gateway module **7/7**; build **11/11**; QA canonical `TR-S19-001` 1.7 **PASS 32/32 AC**; PM `REV-S19-001` 1.5 **ĐẠT kỹ thuật**; OTel full-chain/Kafka tái sử dụng Pass; `TASK-560` dashboard/staging backlog Sprint 20; 0 mọi mức mở. Sprint 02 vẫn để **chữ ký nghiệm thu khách hàng PENDING**. `In Review`, `Resolved`, build PASS hoặc QA do agent chạy **không** tự thay thế chữ ký độc lập. Xem diễn giải và giới hạn bằng chứng trong [walkthrough](01_project_walkthrough.md#7-trạng-thái-sprint-và-giới-hạn-bằng-chứng-qa).

## 5. Checklist trước khi nhận việc đầu tiên

- [ ] Đọc walkthrough; tìm được request, model, migration và test thật.
- [ ] Biết item thuộc Sprint nào, ai phụ trách, severity và trạng thái hiện tại.
- [ ] Có confirmation phù hợp và thiết kế DB/API/UI đủ cho phạm vi sửa.
- [ ] Phân biệt chuẩn bắt buộc với ví dụ legacy và chức năng mới chỉ nằm trong thiết kế.
- [ ] Biết backend test dùng PostgreSQL `openerp_test` và Redis `/1`; frontend kiểm thử browser hai chế độ và biết quy tắc id ổn định (`#id`) cho automation (UI/UX Mục 8).
- [ ] Biết nơi cập nhật item, QA evidence, user guide có ảnh và deployment/developer guide khi thay đổi cần tài liệu.

Quay lại [docs/README.md](../README.md) để tìm nhóm tài liệu khác; dùng [task board](../project_management/task_board.md) để tra tiến độ tổng quan, rồi đối chiếu file item trước khi bắt tay vào sửa.
