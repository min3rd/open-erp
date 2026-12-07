# Hệ Thống Tài Liệu Dự Án Open-ERP (Docs-driven Architecture)

## 0. Bắt đầu theo vai trò

| Người đọc | Thứ tự đọc | Kết quả cần đạt |
| :--- | :--- | :--- |
| Developer mới | [Developer Reading Guide](08_developer_guides/00_READING_GUIDE.md) → [Project walkthrough](08_developer_guides/01_project_walkthrough.md) → local setup/quy chuẩn → sprint mục tiêu | Hiểu hệ thống, tìm source, lần theo request, nhận việc và kiểm chứng đúng |
| Khách hàng | Index sprint → 01–04 → QA/review 08–09 | Xác nhận đúng scope/AC và nghiệm thu có bằng chứng |
| AI agent | [Master Index](../.agents/rules/sdlc_process.md) → [Core SDLC](../.agents/rules/core_sdlc.md) → [Phối hợp](../.agents/rules/agent_collaboration.md) → [Chuẩn tài liệu](../.agents/rules/documentation_standards.md) → role rules → item | Nhận input/version, write scope/dependency, bàn giao đúng người |
| Tra lịch sử | [Sprint 01](sprints/sprint_01_core_iam/00_READING_GUIDE.md) → [Sprint 02](sprints/sprint_02_superadmin_rbac/00_READING_GUIDE.md) → [Sprint 03](sprints/sprint_03_plugin_manager/00_READING_GUIDE.md) → [Sprint 04](sprints/sprint_04_ui_ux_experience/00_READING_GUIDE.md) → [Sprint 05](sprints/sprint_05_catalog_plugin/00_READING_GUIDE.md) → [Sprint 06](sprints/sprint_06_plugin_dev_platform/00_READING_GUIDE.md) → [Sprint 07](sprints/sprint_07_plugin_employee/00_READING_GUIDE.md) → [Sprint 08](sprints/sprint_08_plugin_form_workflow/00_READING_GUIDE.md) → [Sprint 12](sprints/sprint_12_office_webapp/00_READING_GUIDE.md) → [Sprint 16](sprints/sprint_16_plugin_document_template/00_READING_GUIDE.md) → [Sprint 19](sprints/sprint_19_platform_hardening/00_READING_GUIDE.md) | Đọc mỗi pack 00–09; đối chiếu scope/design/QA/closure riêng; Sprint 08/12 ĐÃ ĐÓNG, Sprint 16 READY FOR OWNER ACCEPTANCE, Sprint 19 CLOSE-OUT KỸ THUẬT TR 1.7 — QA PASS 32/32 AC, customer acceptance Pending |

Trạng thái sản phẩm lấy ở artifact gốc, không từ cây thư mục mô tả bên dưới. Sprint 01 đã đóng; Sprint 02 DoD PASS nhưng **chữ ký nghiệm thu khách hàng còn PENDING** (không có nguồn); Sprint 03 **đã đóng 2026-10-05** (QA-03 xác nhận, theo chỉ đạo chủ dự án); Sprint 04 **đã đóng 2026-10-06** (18/18 TC PASS, theo chỉ đạo chủ dự án); Sprint 05 **đã đóng 2026-10-29** (REV-S05-001: PM DoD PASS + khách hàng nghiệm thu, 0 Critical/High); Sprint 06 **đã đóng 2026-10-29** (REV-S06-001: PM DoD PASS + khách hàng nghiệm thu, 0 Critical/High). Sprint 06 gồm template 2.0 + CLI create/entity/field/relation/CRUD/validate/upgrade/package, slot runtime, `/settings/system`, notification **1.0.7** (bell drawer; nguồn duy nhất), catalog WC 1.0.9, xoá iframe, platform defaults + tenant override, bỏ `tenant_notifications`. **TR-S06-001 1.5: QA PASSED/SIGN-OFF (Q19/Q20)** — 22/22 AC PASS, 7 bug Resolved (BUG-154…160), backend 32/32, CLI 11/11, web/mobile build PASS, desktop + mobile 0 console error; UG-S06-001 1.4 + 13 ảnh. Đây là đọc hồ sơ, không phải kiểm thử mới. Quyết định từng gate dẫn tại index sprint. **Sprint 07 — ĐÃ ĐÓNG 2026-11-02** ([REV-S07-001 1.3](sprints/sprint_07_plugin_employee/09_review/01_REV-S07-001_sprint_07_dod_review.md): PM DoD PASS + khách hàng nghiệm thu trực tiếp, 0 Critical/High, 0 item deferred). **Sprint 08 — ĐÃ ĐÓNG 2026-11-11** ([REV-S08-001 1.2](sprints/sprint_08_plugin_form_workflow/09_review/01_REV-S08-001_sprint_08_dod_review.md): PM DoD PASS + khách hàng nghiệm thu trực tiếp, 0 Critical/High/Medium/Low): 2 plugin nền tảng mặc định luôn bật `form` 1.0.8 & `workflow` 1.0.13 (`V8.0.0`), 30/30 AC PASS, đại tu UI ERP Workspace `@shared`, Excel Grid mật độ cao, trọn bộ 32 loại trường Form, Single-row tabs, Undo/Redo Engine cho cả 2 Studio (`TASK-447`, `TASK-448`), sửa dứt điểm BUG-179/182, tuân thủ Rule 23 (ZERO fetch), 100.0% strict i18n parity 13 ngôn ngữ, 56 ảnh minh chứng browser Dual-Mode. **Sprint 12 — ĐÃ ĐÓNG 2026-12-05** ([REV-S12-001 2.0](sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md): PM DoD PASS theo chỉ đạo Chủ dự án, 0 `Critical`/`High` mở; F2/F3 Medium accepted backlog; PowerPoint ngoài phạm vi, `TASK-476`/`TASK-548` backlog): plugin `office-webapp` mở/sửa Word, Excel, PDF và shell trên trình duyệt, lưu trữ phiên bản theo tenant qua ERP Storage, mở tệp toàn hệ thống trong tab mới; smoke **679/679**, backend 20/20 trên PostgreSQL + MinIO thật, Web/Mobile build PASS, i18n 0 missing, User/Deployment/Developer Guide đầy đủ.
**Sprint 16 — READY FOR OWNER ACCEPTANCE 2026-12-06** ([REV-S16-001 2.0](sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md), [TR-S16-001 4.3](sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md): QA live trên Docker PostgreSQL/Redis/MinIO/Mailpit; plugin ACTIVE; 0 `Critical`/`High`/`Medium`/`Low` mở trong phạm vi; UI remediation 5 vòng đóng `TASK-551` + `BUG-292`…`BUG-300`; hardening `TASK-S16-008`/`TASK-S16-010` và follow-up `TASK-552`/`TASK-553` backlog): plugin `document-template` với manifest 16 entity/51 query, migration 16 bảng + 2 mẫu seed, Studio 3 vùng kéo-thả/nhấn-để-thêm, ẩn/hiện panel + chế độ tập trung, đa nguồn dữ liệu, live preview PDF, Sticky Table/Context Menu + URL state, mobile 19 màn/trạng thái 0 control `< 40×40`; 0 khóa i18n/enum/UUID thô trong text-title-aria; backend 8/8 unit test, web build PASS, UI audit 0 lỗi, i18n strict 100%, dual-mode 1440/390 `overflow=0` + 0 `console.error`; **6 flow/99 ảnh nhúng** tại TR canonical. [User Guide](06_user_guides/sprint_16_document_template_user_guide.md) · [Deployment Guide](07_deployment_guides/document_template_deployment_guide.md) · [Developer Guide](08_developer_guides/document_template_developer_guide.md).
**Sprint 19 — CLOSE-OUT KỸ THUẬT TR 1.7 2026-12-07 (QA PASS 32/32 AC; customer acceptance Pending)** ([READ-S19-001](sprints/sprint_19_platform_hardening/00_READING_GUIDE.md) 1.7, [TR-S19-001 1.7](sprints/sprint_19_platform_hardening/08_testing/02_TR-S19-001_platform_hardening_qa.md), [REV-S19-001 1.5](sprints/sprint_19_platform_hardening/09_review/01_REV-S19-001_sprint_19_dod_review.md)): 8 nhóm nền tảng đã kiểm chứng — backend **323 tests / 0 failures / 0 errors / 0 skipped, BUILD SUCCESS** (15m39s, PostgreSQL/Redis thật, không H2; OCI 4/4); gateway module **7/7** + proto compat **2/2 + 5/5**; G2 JPA/EntityManager Database-per-Tenant + provisioning/backup/health + **5 job tenant context 14/14 PASS**; G3 gateway 2 replica + kill pod thật **FAILOVER_PASS**; G4 Kafka production/DLQ/retention/metrics PASS; G5 runtime **12/12** + route/data rollback; G6 catalog journey 2/2 + route-change **2/2** + stable ID **1.398/0**, build **11/11**, DOM 8+3 màn 0 trùng, `npm ci` CLI/web/mobile exit 0 (`BUG-306` Resolved); G7 PDF **679/0** office + Playwright **8/8** progress/cancel/oversize/decrypt desktop/mobile, 10 ảnh; G8 Playwright login 6/6 + K8s/OCI PASS + **OTel full-chain web `c8a40e…` 72 span/10 check và Kafka tenant `6b1d9e…` 14/14** (AC-S19-31/32 Pass). `BUG-301`–`BUG-310` Resolved; **0 mọi mức mở**; `TASK-560` dashboard/staging restore backlog Sprint 20. Sprint 17/18 hiện chỉ có bước 00–04, đã có CONF nhưng chưa có SOL/DES/item.


## 0.1. Cách đọc mã và tìm bản hiện hành

Thứ tự đọc, ID và version riêng biệt. Docs sprint mới: `<NN>_<TYPE>-S<XX>-<NNN>_<slug>.md`, ví dụ `01_DES-API-S04-001_inventory_api.md`; item giữ `TASK-349` theo số toàn dự án. File lịch sử giữ tên, alias xuyên sprint như `S03/RAW-01` có link đầy đủ. Quy tắc và tương thích tại [documentation_standards](../.agents/rules/documentation_standards.md).

[Templates chuẩn](system/templates/READING_GUIDE_TEMPLATE.md) dẫn tới [document](system/templates/DOCUMENT_TEMPLATE.md), [handoff](system/templates/HANDOFF_TEMPLATE.md), [test report canonical](system/templates/TEST_REPORT_TEMPLATE.md), [traceability](system/templates/TRACEABILITY_TEMPLATE.md) và templates item/review. Templates để Draft/Pending/Not Run; phải điền nguồn/baseline trước kết luận. Review workflow lần này tại [REV-S03-004](sprints/sprint_03_plugin_manager/09_review/04_REV-S03-004_sdlc_workflow_review.md).

Thư mục này là trung tâm giao tiếp và bàn giao công việc giữa các Agent và Khách Hàng trong dự án theo quy trình SDLC chuẩn mực 9 bước với **Mô hình Sprint-Pack Tuần Tự (00 - 09)**.

## Cấu Trúc Thư Mục Chuẩn Mực

```
docs/
├── sprints/                         # Quản lý trọn gói toàn bộ tài liệu theo từng Sprint
│   ├── sprint_01_core_iam/          # Gói Sprint 01 - Core Identity & Access Management (ĐÃ ĐÓNG)
│   ├── sprint_02_superadmin_rbac/   # Gói Sprint 02 - Super Admin, RBAC & Multi-Scope Data Access (ĐÃ ĐÓNG 2026-09-19)
│   │   ├── 00_READING_GUIDE.md      # BẢN ĐỒ ĐỌC BẮT ĐẦU: Lộ trình đọc tuần tự & Checklist Confirm
│   │   ├── 01_raw_notes/            # Bước 1: Tiếp nhận yêu cầu thô (BA Agent)
│   │   ├── 02_analysis/             # Bước 2: Phân tích nghiệp vụ & User Stories (BA Agent)
│   │   ├── 03_benchmarks/           # Bước 3: Nghiên cứu đối chuẩn hệ thống tương tự (BA Agent)
│   │   ├── 04_confirmation/         # Bước 4: BIÊN BẢN XÁC NHẬN VỚI KHÁCH HÀNG (CONFIRMATION GATE)
│   │   ├── 05_solutions/            # Bước 5: Nghiên cứu giải pháp kỹ thuật (Solution Architect)
│   │   ├── 06_designs/              # Bước 6: Thiết kế chi tiết DB, API, UI/UX (Solution Architect)
│   │   ├── 07_items/                # Bước 7: Phân rã nhiệm vụ dạng file (FEAT-10 -> FEAT-16)
│   │   ├── 08_testing/              # Bước 8: Kế hoạch & Báo cáo kiểm thử (QA/QC Agent)
│   │   └── 09_review/               # Bước 9: Biên bản nghiệm thu đóng Sprint (PM Agent)
│   ├── sprint_03_plugin_manager/    # Gói Sprint 03 - Plugin Manager, Plugin CLI & Phân phối plugin (ĐÃ ĐÓNG 2026-10-05)
│   ├── sprint_04_ui_ux_experience/  # Gói Sprint 04 - Theme, Animation, Icon, Context Menu, Loading/Skeleton & Đa ngôn ngữ (ĐÃ ĐÓNG 2026-10-06)
│   ├── sprint_05_catalog_plugin/    # Gói Sprint 05 - Plugin Danh mục (CLOSED 2026-10-29 — plugin độc lập, zero-DB)
│   ├── sprint_06_plugin_dev_platform/ # Gói Sprint 06 - Template, CLI interact & Core render UI extension (CLOSED 2026-10-29)
│   ├── sprint_07_plugin_employee/   # Gói Sprint 07 - Plugin Employee: hồ sơ nhân viên & tự phục vụ (ĐÃ ĐÓNG 2026-11-02)
│   ├── sprint_08_plugin_form_workflow/ # Gói Sprint 08 - Plugin Form Builder & Workflow (ĐÃ ĐÓNG 2026-11-11)
│   └── sprint_XX_.../               # Các Sprint tiếp theo độc lập tương tự
├── system/                          # Tài liệu kiến trúc toàn cục dùng chung toàn hệ thống
│   ├── architecture/                # Kiến trúc tổng thể, SYSTEM_BLUEPRINT.md, Sequence Diagrams
│   ├── entity_registry/             # Danh bạ đăng ký thực thể dùng chung giữa các Plugin
│   └── templates/                   # Biểu mẫu thiết kế kỹ thuật & PLUGIN_SPEC_TEMPLATE.md
├── project_management/              # Quản lý tiến độ tổng quan toàn dự án (PM Agent)
│   ├── task_board.md                # Bảng trạng thái công việc tổng quan
│   ├── work_log.md                  # Nhật ký cập nhật công việc hàng ngày
│   └── changelog.md                 # Lịch sử phiên bản và thay đổi
├── 06_user_guides/                  # Hướng Dẫn Sử Dụng (Bắt buộc có hình ảnh trực quan)
│   ├── TEMPLATE.md                  # Mẫu hướng dẫn sử dụng chuẩn
│   ├── sprint_01_core_iam_user_guide.md          # UG-01: Core IAM (ĐÃ BAN HÀNH)
│   ├── sprint_02_superadmin_rbac_user_guide.md   # UG-02: Super Admin, RBAC & Data Scopes (ĐÃ BAN HÀNH)
│   └── assets/                      # Hình ảnh screenshots, diagrams minh họa (sprint_01_core_iam/, sprint_02_superadmin_rbac/)
├── 07_deployment_guides/            # Hướng Dẫn Cài Đặt & Triển Khai
│   ├── local_setup_guide.md         # Hướng dẫn chạy môi trường Local với Docker Compose
│   ├── docker_deployment_guide.md   # Hướng dẫn đóng gói Docker & triển khai Staging
│   ├── k8s_production_guide.md      # Hướng dẫn triển khai Kubernetes Production
│   └── plugin_manager_infrastructure_guide.md # Sprint 03: MinIO, Deployer Docker/K8s, registry allowlist, snapshot
└── 08_developer_guides/             # Hướng Dẫn Phát Triển Phần Mềm
    ├── coding_standards.md          # Quy chuẩn lập trình Quarkus Java & Angular 22
    ├── create_new_plugin_guide.md   # Hướng dẫn phát triển một Plugin mới (CLI-first)
    ├── plugin_web_packaging_guide.md # Sprint 03/06: hợp đồng đóng gói Web plugin (WC/MF, slot/contribution)
    └── shared_ui_contribution_guide.md # Hướng dẫn đóng góp Component vào thư viện dùng chung
```

## Quy Định Bàn Giao, Kiến Trúc & Quản Lý Agile
1. **Trước khi bắt đầu bất kỳ bước nào**, Agent phải kiểm tra tài liệu đầu ra của bước trước đó.
2. **Không tự ý code** khi chưa có biên bản xác nhận từ khách hàng tại `docs/sprints/sprint_XX_<tên_sprint>/04_confirmation/` và tài liệu thiết kế tại `docs/sprints/sprint_XX_<tên_sprint>/06_designs/`.
3. **Tuân thủ Kiến trúc Cốt Lõi**: Tham chiếu [SYSTEM_BLUEPRINT.md](system/architecture/SYSTEM_BLUEPRINT.md). Core chỉ gồm Auth, Account, RBAC, Data RBAC, Plugin Manager, Entity Registry. Mọi nghiệp vụ khác phải xây dựng dạng Plugin độc lập.
4. **Chuẩn Công Nghệ Bắt Buộc**:
   - Backend: **Quarkus** (ngôn ngữ chuẩn: **Java**, phiên bản Java LTS 21+).
   - Frontend: **Angular >= 22** + **Tailwind CSS v4** (Web) và **Ionic 8 + Angular** (Mobile).
   - Data & Messaging: **PostgreSQL** (hỗ trợ Shared DB / Database-per-Tenant, cơ chế Master - Slave / Read-Replicas) + **MongoDB** (Replica-Set HA khi cần) + **Redis** (cache/session) + **Apache Kafka** (message broker).
5. **Quy Tắc Thư Viện Dùng Chung (Component-First Rule)**: Mọi component giao diện mới phải được đưa vào `shared-ui-lib` trước khi sử dụng trong Web hoặc Mobile. Hạn chế tối đa thư viện bên thứ 3.
6. **Phân Định Nền Tảng (Desktop vs. Mobile)**: Mọi Plugin phải phân tách rõ chức năng hỗ trợ trên Desktop (đầy đủ) và Mobile (tối giản).
7. **Đăng Ký Thực Thể (Entity Registry)**: Mọi entity CSDL của module/plugin bắt buộc phải đăng ký vào Entity Registry chung để các plugin khác có thể tham chiếu.
8. **Cô lập dữ liệu Tenant**: Dữ liệu thuộc tenant phải có context `tenant_id` đã xác thực cho đọc/ghi/cache/message. Auth/platform toàn cục có scope/phân quyền riêng theo thiết kế; không được dùng để bỏ lọc dữ liệu tenant. Xem [Architect rules](../.agents/rules/agent_architect.md).
9. **Quản lý Version & Data Migration**: Mỗi Plugin phải có phiên bản SemVer và kịch bản migration riêng biệt (`up`/`down`) cho từng Tenant khi cài đặt, nâng cấp hoặc gỡ bỏ.
10. **Mỗi yêu cầu/lỗi là một file riêng**: Mọi task, bug, feature, refactor phát sinh phải được lập file độc lập trong thư mục `07_items/` của Sprint tương ứng để theo dõi trạng thái, tránh bỏ sót.
11. **Điều kiện đóng Sprint (Sprint DoD Gate)**: Một Sprint **chỉ được phép đóng** khi không còn bất kỳ task, bug nào có mức độ ưu tiên **lớn hơn Medium (`Critical`, `High`)** chưa hoàn tất. Mọi item mức `Critical` và `High` bắt buộc phải `Done`.
12. Docs mới theo [chuẩn đánh số](../.agents/rules/documentation_standards.md); item dùng `<ID>_<slug>.md`, docs theo thứ tự đọc và namespace sprint. Giữ IDs/paths lịch sử, thêm alias có phạm vi tại index.
13. **Tài liệu Hướng Dẫn Sử Dụng (User Guides)**: Phải đặt trong `docs/06_user_guides/` và **bắt buộc phải có hình ảnh trực quan** (screenshots, mockups, sơ đồ từ thư mục `assets/`). Nghiêm cấm hướng dẫn thuần văn bản thiếu minh họa. **Tên file bắt buộc có tiền tố thứ tự Sprint**: `sprint_XX_<tên_nghiệp_vụ>_user_guide.md` (ví dụ `sprint_01_core_iam_user_guide.md`) để người đọc biết thứ tự đọc.
14. **Tài liệu Triển Khai & Phát Triển**: Mọi thay đổi về kiến trúc, plugin, quy trình build/run/deploy bắt buộc phải cập nhật đồng bộ vào `docs/07_deployment_guides/` (Local Docker Compose, Staging/Prod K8s) và `docs/08_developer_guides/` (Coding standards, Plugin guide, Shared UI guide).
15. **Chính Sách Kiểm Thử Thực Dụng**: Unit Test chỉ viết cho logic nghiệp vụ backend (Quarkus Java). Tuyệt đối KHÔNG viết unit test cho frontend (Angular/Ionic). QA/QC bắt buộc thực hiện kiểm thử thủ công trực tiếp trên trình duyệt (Browser Manual Testing).
16. **Quy Chuẩn UI/UX ERP Nhỏ Gọn & Anti-Modal**: Giao diện thiết kế theo phong cách công nghiệp hiện đại, mật độ thông tin cao (font chữ nhỏ `text-xs`/`text-sm`, đệm hẹp `p-1`/`p-2`), vuông vắn (`rounded-none`/`rounded-sm`). Hạn chế tối đa Modal; thay thế bằng Angular Router, Drawer trượt từ cạnh phải (hỗ trợ xếp chồng đa tầng) và Chia màn hình đa phần (Split-Screen). Mọi màn hình/phần tử tương tác/dữ liệu có id ổn định cho QA/automation theo [UI/UX standards](../.agents/rules/ui_ux_standards.md) Mục 8.
17. **Chuẩn Mực API Contract Đa Ngôn Ngữ (i18n Code-Driven)**: Mọi API response bắt buộc phải trả về thuộc tính `code` dạng `UPPER_SNAKE_CASE` đại diện cho kết quả/mã lỗi. Tuyệt đối không hardcode text tiếng Việt hay ngôn ngữ địa phương trong API contract làm message người dùng. Frontend tự quản lý từ điển đa ngôn ngữ (`i18n/{lang}.json`) để hiển thị theo `code` và `params`.
