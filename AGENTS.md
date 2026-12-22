# Project Guidelines & Agent Instructions

Dự án áp dụng mô hình **Multi-Agent hướng tài liệu (Docs-driven SDLC 9 bước)**. Mọi Agent bắt buộc tuân thủ:
- Master Index: [.agents/rules/sdlc_process.md](.agents/rules/sdlc_process.md) | Tài liệu dự án: [docs/README.md](docs/README.md) | Skill: [.agents/skills/sdlc-workflow/SKILL.md](.agents/skills/sdlc-workflow/SKILL.md)
- Bộ quy tắc chuyên biệt: [core_sdlc](.agents/rules/core_sdlc.md) · [agent_collaboration](.agents/rules/agent_collaboration.md) · [documentation_standards](.agents/rules/documentation_standards.md) · [agent_ba](.agents/rules/agent_ba.md) · [agent_architect](.agents/rules/agent_architect.md) · [agent_developer](.agents/rules/agent_developer.md) · [agent_qa](.agents/rules/agent_qa.md) · [agent_pm](.agents/rules/agent_pm.md) · [ui_ux_standards](.agents/rules/ui_ux_standards.md) · [api_standards](.agents/rules/api_standards.md)

## Điều Phối & Tài Liệu Cho Người Đọc
- Điều phối viên cấp ID & cập nhật index; mỗi file chỉ 1 writer tại một thời điểm; giao việc ghi rõ input/version, owner, write scope, dependency, output, kiểm chứng.
- Mỗi item có file riêng trong `07_items/` (`FEAT/TASK/BUG/REFACTOR-<n>`); `FEAT` dẫn link task con; task inline lịch sử không tự tính là Done.
- Tách thứ tự đọc, ID và version: tài liệu sprint mới dùng `<NN>_<TYPE>-S<XX>-<NNN>_<slug>.md`; giữ tên/ID lịch sử và dùng alias tại reading guide.
- Chỉnh docs theo yêu cầu làm ngay, không tự tạo approval sản phẩm; sửa scope đã duyệt dùng gate cũ, đổi scope/AC phải xác nhận phần đổi. Resolved/build PASS không thay QA Done; gate phải ghi nguồn/baseline/người quyết định.
- Dev mới bắt đầu từ [Developer Reading Guide](docs/08_developer_guides/00_READING_GUIDE.md) rồi đọc index sprint mục tiêu.

## Cửa Vào Duy Nhất & Subagent Chuyên Biệt (`.claude/agents/`)
- **Mọi yêu cầu của người dùng trong phiên chính phải giao cho agent `sdlc-pm` trước** (tính năng mới, sửa lỗi, thay đổi tài liệu/quy trình, review, câu hỏi nghiệp vụ). Không tự nhảy vai hoặc giao thẳng cho `sdlc-ba`/`sdlc-architect`/`sdlc-developer`/`sdlc-qa`, trừ khi người dùng chỉ định rõ agent.
- PM cấp ID, đọc/cập nhật Sprint-Pack, giao gói việc có input/write scope/output/kiểm chứng, rồi kiểm gate DoD. Agent chuyên biệt chỉ nhận work order từ PM, không tự mở rộng scope hoặc gọi lại PM.
- Nếu môi trường không cho phép PM spawn subagent, PM thực hiện tuần tự theo vai trò và ghi `Self-reviewed` đúng thực tế; không giả lập review/approval/QA độc lập.
- Agent được đăng ký khi bắt đầu phiên; sau khi thêm/sửa `.claude/agents/*.md`, mở phiên mới để harness nạp `sdlc-pm` và các agent chuyên biệt.

## Quy Trình 9 Bước & Sprint-Pack (`docs/sprints/sprint_XX_<tên>/`)
Toàn bộ bước 00–09 đóng gói trong thư mục Sprint (cấm xé lẻ ra ngoài), bắt buộc có `00_READING_GUIDE.md` và bảng Confirmation Checklist:
`00_READING_GUIDE.md` → `01_raw_notes/` (BA) → `02_analysis/` (BA) → `03_benchmarks/` (BA) → `04_confirmation/` (BA & Khách hàng Gate) → `05_solutions/` (Architect) → `06_designs/` (Architect: DB/API/UI) → `07_items/` & `src/` (Developer) → `08_testing/` (QA/QC) → `09_review/` (PM DoD Gate).
- **File-based Tracking**: Mọi task, bug, feature, refactor phải tách file riêng trong `07_items/`.
- **Một TR Canonical / Sprint**: `08_testing/` chỉ có **một test report duy nhất** (`TR-SXX-NNN`). Mọi lần QA lại/retest/sửa UI cập nhật cùng file, tăng version và giữ lịch sử; TR phải test theo luồng nghiệp vụ end-to-end và nhúng đầy đủ ảnh nghiệm thu trong report, không chụp ảnh chức năng rời rạc.
- **Sprint DoD Gate**: Chỉ đóng Sprint khi **0 item** có mức độ `Critical` hoặc `High` còn tồn đọng.
- **Bài học Sprint 13 — phòng ngừa lỗi lặp lại (Owner-directed 2026-12-22):** Mọi agent phải áp dụng checklist tại [core_sdlc.md](.agents/rules/core_sdlc.md) §5 và các điều 36–44 dưới đây: static cache/cache-bust & kiểm chứng served==local; 1 `<h1>`/màn + copy nghiệp vụ; căn chỉnh filter/form/footer/scroll & shared components; context continuity tenant+user URL-first + route alias replace; URL state + stable ID; API↔UI JSON contract + test PostgreSQL/Redis thật cho mọi endpoint; QA evidence mới 100%/warm-cache/regression; closure đối soát item/severity + Owner acceptance + PR merge/trạng thái merge. Chi tiết tại [ui_ux_standards.md](.agents/rules/ui_ux_standards.md) §9–§13, [api_standards.md](.agents/rules/api_standards.md) §6, [agent_qa.md](.agents/rules/agent_qa.md) §2.6, [agent_pm.md](.agents/rules/agent_pm.md) §2.

## Ràng Buộc Kiến Trúc & Kỹ Thuật Nền Tảng
- **Định danh & Domain**: Package Backend `com.vn9melody.openerp`; Domain `openerp.9ms.io.vn`.
- **Multi-tenant SaaS**: Cô lập dữ liệu `tenant_id` triệt để; mọi query, mutation, cache, message lấy tenant context đã xác thực (không tin tenant ID client gửi). Auth/onboarding và quản trị platform có scope/phân quyền/audit riêng, không bỏ lọc tenant.
- **Tech Stack (mô hình Modular Monolith SME — cập nhật theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17; áp dụng từ 2026-12-17)**:
  - Backend: **Quarkus** (Java, `com.vn9melody.openerp`) — **một artifact fast-jar duy nhất** chứa Core + 10 module nghiệp vụ in-process (`plugins/*` classifier `lib`).
  - Frontend Web: **Angular >= 22** + **Tailwind CSS v4** — một web dist same-origin (`/modules/<key>/main.js`); Mobile: **Ionic 8 + Angular** (tối giản chức năng).
  - CSDL & Infra mặc định SME: **PostgreSQL** (một schema `public`, `tenant_id` + RLS fail-closed) + **Redis** (cache/session/lock/pub-sub). **MongoDB, Apache Kafka, MinIO, read-replica, PgBouncer, ClamAV, Vault, registry** là dịch vụ tùy chọn ngoài mặc định, chỉ bật qua `docker-compose.extras.yml` profile khi thật cần.
- **Shared UI (`src/frontend/shared/`, `@shared/*`)**: Shared components, enums, models dùng chung cho Web (`src/frontend/web`) & Mobile (`src/frontend/mobile`). Component mới thêm vào shared trước; hạn chế tối đa thư viện thứ 3.
- **Ranh giới Core vs. Business Modules**: Core giữ Auth/Onboarding, Tài khoản/Cơ cấu tổ chức, Phân quyền chức năng (Functional RBAC), Phân quyền dữ liệu/Tenant isolation (RLS fail-closed), **Module Registry & bật/tắt module theo tenant** và quản trị Platform. Nghiệp vụ là **10 module in-process** (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`) trong cùng backend artifact; thư mục `plugins/` và package `com.vn9melody.openerp.plugins.*` là tên legacy được giữ trong Sprint 22. Module khai báo rõ nền tảng Desktop/Mobile, đăng ký `ModuleRegistry` + `@RegisterEntity(moduleKey=...)` vào Entity Registry; không còn plugin container/deployer/runtime/gRPC/Kafka data plane. Giao tiếp liên module chỉ qua interface CDI công bố trong package `api/` của module sản xuất hoặc outbox in-process (`module_outbox_events`); cấm import `entity`/`repository`/`service` nội bộ của module khác.
- **Local Dev & Hạ tầng SME Tối Giản**: Phát triển local dậy PostgreSQL + Redis bằng `docker-compose.yml` (`npm run infra`); cụm SME đầy đủ 4 container (`postgres-primary`, `redis`, `backend`, `web`) bằng một lệnh `npm run sme:up` (alias `make up`); dịch vụ nặng (`kafka`, `mongodb`, `minio`, `mailpit`, `registry`, `vault`, `clamav`, `postgres-replica`, `pgbouncer`, `proxy`/TLS) chỉ ở `docker-compose.extras.yml` theo profile tùy chọn. Backup/restore/doctor/migrate-legacy: `npm run sme:backup`, `npm run sme:restore`, `npm run sme:doctor`, `npm run sme:migrate-legacy` (trạng thái triển khai thực tế kiểm chứng tại `TR-S22-001`). Scripts tập trung tại `package.json` (`scripts/run.mjs`, `scripts/sme/*`) & `Makefile` (`infra`, `backend`, `web`, `mobile`, `dev`, `up`, `down`, `sme-*`).
- **Kiểm Thử Thực Dụng & Cấm H2**:
  - Backend viết JUnit 5 + RestAssured chạy trực tiếp trên **PostgreSQL và Redis thật** với dữ liệu seeded/migrated (cấm H2/in-memory mock DB cho luồng chính).
  - Frontend **TUYỆT ĐỐI KHÔNG viết `.spec.ts`**; QA thực hiện **Dual-Mode Browser Testing**: Web Desktop (`>= 1280px`) & Mobile Ionic Device Emulation (`390x844 px`, `overflow = 0`, touch target `>= 40px`, safe-area padding), **0 `console.error`**, lưu screenshot nghiệm thu.
- **Quy Chuẩn UI/UX ERP**:
  - **High Density & Sharp**: Font `text-xs` (12px) / `text-sm` (13px), spacing `p-1`, `p-2`, `gap-1`, `space-y-1.5`. Theme mặc định dùng `rounded-none`/`rounded-sm`, viền `border-neutral-200 dark:border-neutral-800`; theme khác dùng `ShapeVariant` nhưng cấm bo tròn lớn (`rounded-xl`, `rounded-full`).
  - **Anti-Modal & Route-Driven State**: Cấm lạm dụng Modal; thay bằng Nested Routes, Drawer (hỗ trợ stacked drawers) và Split-Screen. Mọi tab, phân trang, filter/search, drawer (`?drawer=...`), stepper, master-detail phải đồng bộ 2 chiều lên URL (Query Params / Child Routes), cấm giữ thuần `signal()` cục bộ.
  - **Màn Hình Dữ Liệu & Table Tối Ưu (`Data View & Sticky Scroll Table Invariant`)**: Mọi màn hình dữ liệu phải hỗ trợ **bộ lọc, sắp xếp, tùy chỉnh số lượng cột (ẩn/hiện), số lượng hàng/trang và thứ tự hiển thị cột** (đồng bộ filter/sort/page lên URL). Table dùng chung (`@shared/*`, không cài thư viện ngoài) bắt buộc **cố định Header & Footer, chỉ cuộn phần content dữ liệu bên trong**; **footer phân trang/tổng hợp luôn hiển thị đầy đủ, không bị che trên mọi bảng** (kể cả mobile); **mặc định hiển thị 100 bản ghi/trang** (lựa chọn `20/50/100/200`, UI gửi `size` tường minh — khác với cấm fix cứng `size = 100` trong service/`pageThrough` tại điều 25); hỗ trợ đổi thứ tự cột, lọc, sắp xếp và **bắt buộc tích hợp Context Menu chuột phải** đầy đủ chức năng (tuân thủ i18n 100%, Zero-Emoji, có fallback Mobile `>= 40px`).
  - **Chi Tiết, Lỗi Form, Tham Chiếu & Điều Hướng Phân Tầng**: màn chi tiết/drawer tách biệt label–giá trị rõ ràng (tối thiểu `gap-2`/12px); mỗi lỗi validation chỉ hiển thị **một nơi** (inline dưới field hoặc vùng lỗi form, không trùng toast/label) và **không làm xô lệch layout**; tham chiếu hiển thị **tên/mô tả kèm mã** (không chỉ mã); điều hướng/tab **phân tầng, phân nhóm** rõ ràng; menu layout trên mobile **ẩn mặc định** và mở dạng off-canvas/drawer, không đẩy nội dung xuống dưới.
  - **Tối Ưu Diện Tích & Tooltip**: Cấm banner/subtitle mô tả dài dòng; dùng Icon ngữ nghĩa (`info`, `help-circle`, `settings`, `filter`...) kèm Tooltip (`title`/directive).
  - **Định Danh Phần Tử (`Stable Element ID Invariant`)**: Mọi màn hình/component và phần tử tương tác/dữ liệu phải có `id` ổn định, duy nhất, ASCII `kebab-case` theo khuôn mẫu `<module>-<screen>-<element>[-<key>]` để QA/script chọn bằng `#id` (cấm ID ngẫu nhiên, ID trùng, text hiển thị/class làm selector); component dùng chung phải có input id chuyên biệt (`inputId`/`buttonId`/`panelId`, cấm input tên `id`) và forward xuống đúng một phần tử native. Màn hình quản trị module dùng prefix `module-admin-*`, `platform-modules-*`, `platform-tenant-modules-*`, `module-screen-*`. Chi tiết tại [ui_ux_standards.md](.agents/rules/ui_ux_standards.md) Mục 8.
  - **Module UI Tĩnh Same-Origin `@shared/module-host`**: UI 10 module build cùng pipeline web (`scripts/build-web-sme.mjs`) thành `/modules/<key>/main.js`; manifest từ `GET /api/v1/modules/ui-manifest` (lọc module ACTIVE + permission); route `/apps/:moduleKey`; bỏ `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `@shared/plugin-host` và `plugin_token`. Public form/kiosk/verify dùng Public surface Bearer do `POST /api/v1/public/session/form` và `/kiosk` cấp (token ngắn hạn 15 phút); module tắt ẩn khỏi manifest/menu, API trả `403 MODULE_DISABLED_FOR_TENANT`.
- **Component, i18n & Tokens**:
  - 100% component Angular tách file `.html` riêng (cấm inline template).
  - **Zero-Emoji**: Cấm chèn emoji (`⚠️`, `✓`, `✕`, `🔒`, `📍`, `⏱️`, `➕`...) trong nhãn, nút, tiêu đề, badge; icon phải là SVG/icon component độc lập.
  - **100% i18n**: Mọi nhãn, placeholder, tooltip, `aria-label`, trạng thái enum và chuỗi nội suy động (`params`) phải qua `TranslateDirective`/`TranslatePipe` từ `vi.json`/`en.json`.
  - Dùng chung Design Token Enums `@shared/enums`: `ColorVariant`, `SizeVariant`, `ShapeVariant`. Cụm UI dùng >= 2 nơi (`LanguageSwitcher`, `TopBar`, `NavBar`...) đóng gói tại `src/frontend/shared/components/`.
- **Backend & API Contract**:
  - Config-driven URL qua `@ConfigProperty(name = "openerp.frontend.url", defaultValue = "https://openerp.9ms.io.vn")` (cấm hardcode URL frontend).
  - Enum Java đồng bộ 1-1 Enum TypeScript. Dùng `ResponseKey` cho mọi key map (cấm string literal). Service trả về DTO `record`/class định kiểu mạnh (cấm `Map<String, Object>`).
  - Mọi API trả `code` `UPPER_SNAKE_CASE` và đúng 4 khuôn mẫu tại [.agents/rules/api_standards.md](.agents/rules/api_standards.md): (1) Single `{ success: true, code, message, params, data }`; (2) Paginated `{ items, page, size, total_items, total_pages }`; (3) List `{ items }`; (4) Error `{ success: false, code, message, params, errors: [{ field, code, params }], timestamp }` (cấm hardcode tiếng Việt vào `errors`).
- **Git, Deploy & Bộ Ba Tài Liệu**:
  - Root, `src/backend`, `src/frontend/web`, `src/frontend/mobile` có `.gitignore` riêng (`target/`, `dist/`, `.angular/`, `node_modules/`, `.env`, `*.pem`).
  - Multi-stage Dockerfile + Kubernetes Base/Overlays trong `deployments/k8s/`.
  - Đủ 3 bộ docs: `docs/06_user_guides/` (kèm screenshots/flows), `docs/07_deployment_guides/`, `docs/08_developer_guides/`.

> **NGHIÊM CẤM**:
>
> Ghi chú hiệu lực: các điều khoản kiến trúc trong file này đã được cập nhật theo **ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17** (áp dụng từ 2026-12-17): Modular Monolith SME — 1 backend artifact, 1 web dist, 1 PostgreSQL schema `public` + RLS, 1 Redis, 4 container mặc định. Các bất biến không bị thay thế (multi-tenant `tenant_id`/RLS, RBAC, audit, 100% i18n, Zero-Emoji, shared UI, stable element ID, table/data-view standards, Entity Registry, test PostgreSQL + Redis thật, không H2, không `.spec.ts`, 4 khuôn mẫu API, quy trình SDLC) vẫn giữ nguyên hiệu lực.
> 1. Nhảy cóc sang lập trình khi chưa có xác nhận `CONF` và thiết kế `DES` trong `docs/`.
> 2. Đóng Sprint/release khi còn task/bug mức `Critical` hoặc `High`.
> 3. Đưa nghiệp vụ chuyên biệt vào Core hoặc truy vấn dữ liệu Tenant thiếu `tenant_id` đã xác thực.
> 4. Cập nhật schema/module hoặc bật/tắt module phá vỡ CSDL/mất dữ liệu Tenant khi chưa qua Flyway migration + backup/verify; tắt module phải giữ dữ liệu.
> 5. Viết UI component ad-hoc ngoài `@shared/*` hoặc tự cài thư viện UI bên thứ 3.
> 6. Khai báo Entity module mà không đăng ký Entity Registry (`@RegisterEntity`, `module_key`).
> 7. Bàn giao/đóng Sprint thiếu User Guide (kèm ảnh) hoặc Deployment Guide.
> 8. Bắt buộc Kafka/MongoDB/Read-Replica/MinIO/PgBouncer/ClamAV/Vault/registry hoặc plugin container cho luồng mặc định; dịch vụ nặng chỉ chạy qua profile tùy chọn khi thật cần.
> 9. Viết unit test Frontend (`.spec.ts`) hoặc tự thêm thư viện test frontend.
> 10. Lạm dụng Modal popup thay cho Drawer trượt, Split-View hoặc Nested Router.
> 11. Trả API response thiếu `code` `UPPER_SNAKE_CASE` chuẩn hóa cho i18n Frontend.
> 12. Lưu docs Sprint ngoài `docs/sprints/sprint_XX/` hoặc thiếu `00_READING_GUIDE.md`.
> 13. Dùng H2 / in-memory mock DB thay vì PostgreSQL & Redis thật khi test backend.
> 14. Viết inline HTML trong `.ts` hoặc hardcode text tĩnh không qua i18n.
> 15. Dùng chuỗi tự do thay vì Enum chuẩn cho style, option, status, role.
> 16. Đặt UI dùng chung vào riêng thư mục Web hoặc Mobile.
> 17. Hardcode URL frontend trong Backend thay vì `@ConfigProperty`.
> 18. Tạo enum variant phân mảnh cho từng component thay vì `ColorVariant`/`SizeVariant`/`ShapeVariant`.
> 19. Copy-paste markup lặp lại (`TopBar`, `LanguageSwitcher`...) thay vì đóng gói component dùng chung.
> 20. Hardcode string literals cho key payload thay vì `ResponseKey`.
> 21. Service backend trả `Map<String, Object>` tự do thay vì Response DTO định kiểu mạnh.
> 22. Trả API sai 4 khuôn mẫu chuẩn trong [.agents/rules/api_standards.md](.agents/rules/api_standards.md) (`content`/`total_elements` thay `items`/`total_items`, nhét tiếng Việt vào `errors`).
> 23. Dùng native `fetch()` trong Angular thay `HttpClient`/`ApiService` của `@shared`.
> 24. Giao tiếp dữ liệu liên module trong monolith: module chỉ giao tiếp in-process qua interface CDI trong package `api/` được công bố của module sản xuất (DTO record định kiểu, không lộ `@Entity`) hoặc event in-process qua `ModuleEventPublisher` + outbox `module_outbox_events` (idempotency theo `event_id`); ZERO REST/gRPC/Kafka nội bộ giữa module hoặc module→Core (cấm `/api/v1/internal/*` mang dữ liệu nghiệp vụ, cấm `@GrpcService`/`ManagedChannel`, cấm `KafkaProducer`/`KafkaConsumer`/Kafka template). Cấm import `entity`/`repository`/`service`/`resource` nội bộ của module khác; Core gọi module qua port `core.api.port.*`, module gọi Core qua API công bố (`IamDirectoryApi`, `ScopeProjectionService`, `TenantContext`). Dữ liệu module tự sở hữu trong schema thống nhất `public` + `tenant_id` + RLS fail-closed bằng Entity/Repository định kiểu (`@Entity`/`PanacheRepositoryBase`/`@PersistenceUnit("pu-<key>")`) dưới role runtime `openerp_app` (không owner/superuser/BYPASSRLS) qua `TenantGucTransaction`/connection provider đặt GUC transaction-local; cấm khai báo bảng/cột bằng chuỗi cho data access (SQL builder, query descriptor/string, queryPage string-based, map key dạng `ResponseKey` cho truy cập dữ liệu); mọi entity đăng ký Entity Registry với `module_key`; cấm đọc bảng platform-admin/toàn cục/tenant khác; cấm DDL runtime (migration chỉ qua Flyway `db/migration` một nguồn). View `api_*_v` chỉ là tiện ích báo cáo/tương thích, module không bắt buộc dùng.
> 25. Fix cứng `size = 100` hoặc chỉ đọc trang 1 khi nạp dữ liệu liên module/cho danh sách (phải phân trang chuẩn hoặc `pageThrough` duyệt hết theo module API; giới hạn export phải trả lỗi rõ, không cắt im lặng).
> 26. Gán `bg-surface`/`bg-*` hoặc `border-t` vào `<div drawer-footer>` gây 2 lớp nền/viền lồng nhau.
> 27. Tự ý chạy `git commit` khi chưa có chỉ thị rõ ràng từ người dùng.
> 28. Chèn emoji Unicode (`⚠️`, `✓`, `✕`, `🔒`, `📍`, `⏱️`, `➕`...) vào nhãn, nút, tiêu đề hoặc template.
> 29. Hardcode giá trị hiển thị (enum status, badge, tooltip, aria-label, chuỗi nội suy động) không qua i18n.
> 30. Đặt subtitle/banner mô tả dài, RACI matrix hoặc nhãn phụ chiếm màn hình thay vì Tooltip + cột dữ liệu ngắn.
> 31. Lưu tab, filter, phân trang, drawer, stepper thuần trong state nội bộ khiến mất trạng thái khi F5 hoặc Back/Forward.
> 32. Chỉ viết Unit Test với dữ liệu giả lập (mocked repos, in-memory stubs) thay vì test trên PostgreSQL và Redis thật có dữ liệu seeded/migrated.
> 33. Xây dựng màn hình dữ liệu hoặc bảng (table) thiếu bộ lọc/sắp xếp, không cho người dùng tùy chỉnh số cột/số hàng/thứ tự cột, để table cuộn trôi mất Header/Footer thay vì chỉ scroll vùng nội dung bên trong, hoặc thiếu Context Menu chuột phải đầy đủ chức năng.
> 34. Tạo từ 2 test report trở lên trong một Sprint, tách ảnh nghiệm thu ra ngoài TR, hoặc kiểm thử/chụp ảnh từng chức năng rời rạc thay vì luồng sử dụng end-to-end.
> 35. Thiếu `id` ổn định trên thành phần giao diện/phần tử thuộc luồng nghiệp vụ, dùng ID ngẫu nhiên/trùng/text hiển thị làm selector khiến script QA không định vị được.
> 36. Phục vụ `index.html`/SPA fallback hoặc asset `/modules/**`/asset không hash với `immutable`/`max-age` dài, thiếu `no-cache` hoặc bỏ cache-bust `?v=<build-token>` cho asset động không hash; rebuild/redeploy thiếu container hoặc không kiểm chứng served asset/header == local dist.
> 37. Lặp title/subtitle/section-bar/breadcrumb/workspace-label hoặc có nhiều hơn một `<h1>` trên một màn; đưa nội dung kỹ thuật/kiến trúc/rule lập trình/route/permission key/UUID/XML vào copy/info/tooltip người dùng.
> 38. Refactor shared header/filter/form làm mất header actions, lệch control desktop 32±1px/mobile ≥40px, footer che field cuối, cắt nội dung bằng `overflow-hidden` không có vùng cuộn (Scroll Reachability), hoặc mobile filter ép bảng/drawer lệch khung.
> 39. Bắt người dùng chọn lại cùng ngữ cảnh; lưu ngữ cảnh sai scope tenant+user, dữ liệu nhạy cảm; hoặc hydrate route alias/root bằng push tạo history thừa, 2 request hoặc kẹt Back/Forward.
> 40. Để tab/filter/search/pagination/drawer/stepper/master-detail ngoài URL (kể cả Employee/Workflow/Form/Organization), hoặc làm mất/đổi/trùng stable ID khi refactor (kể cả tab/field trong drawer).
> 41. Backend↔frontend JSON naming lệch nhau (camelCase/snake_case không có `@JsonProperty` contract); endpoint list/detail (kể cả documents/subresource) không có test PostgreSQL/Redis thật với dữ liệu seeded và trả 500; enum/filter param API↔UI không đồng bộ 200/400.
> 42. QA chỉ test fresh context, không kiểm warm/persistent/old-cache; không đối chiếu bundle served==local; dùng lại ảnh/file cũ hoặc trùng md5 giữa các build; không nhúng đủ ảnh vào TR canonical; Pass cho Not Run/Blocked.
> 43. Ghi `Closed` khi còn item stale (`In Review`/`To Do`/`Blocked` trái nguồn) hoặc mất severity (`****`/rỗng), khi chưa có Owner/customer acceptance, hoặc chưa xác nhận PR merge/trạng thái merge; tự merge/force-push hoặc để remote/local lệch không ghi rõ.
> 44. Kết thúc phiên bị ngắt với working tree thay đổi dở dang không ghi baseline/file/lệnh/việc tiếp trong item, handoff hoặc work log.
