# ADR-S22-001 — Thay Thế Kiến Trúc Microservice/Plugin Hiện Hành Bằng Modular Monolith Cho SME

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S22-001 / Architecture Decision Record / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Proposed (chờ review/người dùng xác nhận scope) — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate; người dùng sở hữu quyết định scope (A-S22-01…10 Pending) |
| Đầu vào | [RAW-S22-001 §1](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) (nguyên văn chỉ thị người dùng 2026-12-17); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [ANL-S22-001](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) 1.0; [BENCH-S22-001](../03_benchmarks/01_BENCH-S22-001_modular_monolith_benchmarks.md) 1.0; [SOL-S22-001](./01_SOL-S22-001_modular_monolith_solution.md) 1.0 |
| Đọc trước / đọc tiếp | [SOL-S22-001](./01_SOL-S22-001_modular_monolith_solution.md) / [ADR-S22-002](./03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) → [ADR-S22-003](./04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) → [ADR-S22-004](./05_ADR-S22-004_single_web_app_and_module_ui.md) → [ADR-S22-005](./06_ADR-S22-005_module_registry_toggle_and_permissions.md) → [DELIVERY-S22-001](./07_DELIVERY-S22-001_architect_delivery.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Ban hành ADR theo HANDOFF-S22-002 1.0; nêu rõ điều khoản supersede/giữ; chưa cập nhật rule/blueprint (chờ PM/BA theo nguồn) |

## 1. Bối cảnh

1. Người dùng phiên chính ngày 2026-12-17 yêu cầu trực tiếp: **“loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ.”** — nguyên văn tại [RAW-S22-001 §1](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md). Đây là nguồn trực tiếp cho định hướng thay thế kiến trúc; diễn giải D1–D7 (RAW §2) và giả định A-S22-01…10 (RAW §5/CONF §6) là đề xuất đang **Pending** chờ người dùng xác nhận.
2. Baseline `453e9017` + working tree Sprint 13 là **microservice + plugin runtime**: Core Quarkus + 10 plugin (`plugins/*`) với manifest `plugin.json` schema 2.2, vòng đời install/enable/disable/upgrade/uninstall/rollback, schema PostgreSQL riêng `tenant_<id8>_<plugin>` + role riêng, `src/plugin-gateway` gRPC service riêng, Kafka/outbox cross-plugin, dynamic plugin UI + `plugin_token`, hạ tầng compose nhiều profile/service.
3. Quy định hiện hành (`AGENTS.md`, `.agents/rules/*`, `docs/system/architecture/SYSTEM_BLUEPRINT.md`) đang **ràng buộc trực tiếp** mô hình microservice/plugin. Theo xử lý xung đột tại READ-S22-001 §4: Architect phải viết ADR nêu rõ điều khoản bị thay thế/giữ; **PM/BA chỉ cập nhật rule/blueprint sau khi có CONF + ADR và nguồn người dùng**. Tài liệu này chỉ đề xuất nội dung sửa, không tự sửa rule.
4. Mục tiêu SME: một sản phẩm dễ cài/chạy/vận hành (4 container, 1 lệnh, RAM thấp, không cần Kafka/Mongo/MinIO/read-replica/PgBouncer), giữ nguyên giá trị cốt lõi (multi-tenant `tenant_id` + RLS fail-closed, RBAC, 100% i18n, shared UI, 10 module nghiệp vụ, Entity Registry, audit, backup), test PostgreSQL + Redis thật.

## 2. Quyết định

**Chấp nhận kiến trúc Modular Monolith in-process cho open-erp (SME)** và **supersede** các quyết định/điều khoản ràng buộc microservice/plugin dưới đây.

### 2.1. Quyết định cốt lõi

| Mã | Quyết định | Chi tiết |
| :--- | :--- | :--- |
| D-001 | Một backend Quarkus duy nhất | `src/backend` build ra một artifact (fast-jar) chứa Core + 10 module nghiệp vụ in-process; các module giữ là Maven library (`plugins/*`, classifier `lib`) được `src/backend/pom.xml` phụ thuộc; không còn `src/plugin-gateway`, plugin container/deployer/OCI/image builder/mTLS plugin cert |
| D-002 | Bỏ plugin lifecycle & manifest runtime | Xóa vòng đời install/enable/disable/upgrade/uninstall/rollback, artifact upload, `plugin.json` runtime, checksum migration theo schema, `plugin_schema_history`; thay bằng `ModuleRegistry` trong code + bảng `tenant_modules` + Flyway thống nhất + metadata module tĩnh (ADR-S22-005) |
| D-003 | Bỏ gRPC data plane & Kafka bắt buộc | Xóa `quarkus-grpc`, `cross_plugin_v1.proto`, `src/plugin-gateway`, gRPC adapters/services, `quarkus-kafka-client`, outbox relay Kafka; cross-module bằng module API CDI in-process + tên miền sự kiện qua transactional outbox + dispatcher in-process (ADR-S22-002) |
| D-004 | Một schema PostgreSQL thống nhất + RLS fail-closed | Schema `public`; mọi bảng tenant có `tenant_id` + RLS `ENABLE`+`FORCE`; role runtime `openerp_app` `NOSUPERUSER`/`NOBYPASSRLS`/không owner; PU `pu-*` giữ tên nhưng resolver đặt GUC + role trong transaction; công cụ migrate dữ liệu legacy từ `tenant_<id8>_<plugin>` theo ledger (ADR-S22-003) |
| D-005 | Một web app tích hợp 10 module UI | Build một dist same-origin (`/modules/<key>/main.js`); `/api/v1/modules/ui-manifest` tĩnh từ `ModuleRegistry`; bỏ `/api/v1/plugins/ui-manifest`, `/session-token`, `/runtime/*`, `plugin_token`; thay bằng public surface token cho form/kiosk/verify; thêm màn hình quản trị module (ADR-S22-004) |
| D-006 | Module toggle theo tenant | `ModuleRegistry` + `tenant_modules` + API tenant/platform có permission/audit; module tắt chặn API (`MODULE_DISABLED_FOR_TENANT` 403), ẩn/khóa UI, giữ dữ liệu; thay vòng đời plugin (ADR-S22-005) |
| D-007 | Hạ tầng SME tối giản | Default compose 4 service (`postgres-primary`, `redis`, `backend`, `web`); 1 lệnh `npm run sme:up`/`make up`; dịch vụ nặng chỉ ở `docker-compose.extras.yml` profile tùy chọn; backup/restore/doctor cập nhật (DES-ARCH §7) |
| D-008 | Giữ nguyên bất biến nền tảng | Multi-tenant `tenant_id` từ token đã xác thực + RLS fail-closed; RBAC/permission; 10 module nghiệp vụ; Entity Registry (`module_key`); i18n 100%; shared UI; Zero-Emoji; stable element ID; table/data-view standards; audit; backup; test PostgreSQL+Redis thật; không H2; không `.spec.ts` |

### 2.2. Điều khoản bị **SUPERSEDE / THAY THẾ** (đề xuất PM/BA cập nhật sau ADR + nguồn người dùng 2026-12-17)

| Nguồn hiện hành | Điều khoản bị thay thế | Nội dung thay thế (nguồn ADR) |
| :--- | :--- | :--- |
| `AGENTS.md` — `Ràng Buộc Kiến Trúc & Kỹ Thuật Nền Tảng / Ranh giới Core vs. Plugins` | “Core chỉ giữ Auth, Tài khoản, Phân quyền… Nghiệp vụ khác phải tách Plugin độc lập, khai báo rõ tính năng Desktop vs. Mobile và đăng ký mọi entity vào Entity Registry.” | Core giữ Auth/Onboarding, Account/Org management, Functional RBAC, Data Scoping (Tenant Isolation), **Module Registry & Module Placement** (thay Plugin Manager). Nghiệp vụ tách thành **module in-process** có package/interface công bố rõ ràng trong cùng backend, khai báo platform desktop/mobile và đăng ký entity vào Entity Registry với `module_key`. (ADR-S22-001, ADR-S22-002, ADR-S22-005) |
| `AGENTS.md` — `Tech Stack` (mục Backend/Frontend/CSDL & Infra) | “CSDL & Infra: PostgreSQL…, MongoDB (Replica-Set), Redis, Apache Kafka.” | Stack mặc định SME: **PostgreSQL 16 (một schema `public`, RLS) + Redis**; Kafka/MongoDB/MinIO/read-replica/PgBouncer/ClamAV/Vault/registry **không bắt buộc**, chỉ ở `docker-compose.extras.yml` profile tùy chọn; backend **Quarkus** một artifact; frontend một web Angular 22 + mobile Ionic 8. (ADR-S22-001, ADR-S22-002, ADR-S22-004) |
| `AGENTS.md` — điều cấm #4 | “Cài/nâng cấp/gỡ Plugin phá vỡ CSDL hoặc mất dữ liệu Tenant không qua Migration/Backup.” | Thay bằng: “Thay đổi schema module/cập nhật phiên bản ứng dụng phá vỡ CSDL hoặc mất dữ liệu tenant khi chưa qua Flyway migration + backup/verify; bật/tắt module giữ dữ liệu.” (ADR-S22-003, ADR-S22-005) |
| `AGENTS.md` — điều cấm #6 | “Khai báo Entity Plugin mà không đăng ký Entity Registry.” | “Khai báo Entity module mà không đăng ký Entity Registry (`@RegisterEntity`, `module_key`).” (ADR-S22-002) |
| `AGENTS.md` — điều cấm #8 | “Tự bật toàn bộ dịch vụ nặng (Kafka, MongoDB, Read-Replica, MinIO) khi chỉ phát triển cơ bản.” | “Bắt buộc Kafka/Mongo/Read-Replica/MinIO/PgBouncer/ClamAV/Vault/registry hoặc plugin container cho luồng mặc định; dịch vụ nặng chỉ chạy qua profile tùy chọn khi thật cần.” (ADR-S22-001) |
| `AGENTS.md` — điều cấm #24 | Cấm REST liên plugin; dữ liệu chỉ qua gRPC/Kafka/outbox; schema `tenant_<id8>_<plugin>`; `PluginSqlQuery`/query descriptor; cấm `pageThrough`… | **Thay thế bằng luật module monolith:** module chỉ giao tiếp qua interface CDI công bố trong `api` hoặc event in-process; cấm REST/gRPC/Kafka nội bộ giữa các module trong monolith; cấm đọc trực tiếp `entity`/`repository` module khác; mọi truy cập DB qua Entity/Repository định kiểu (cấm khai báo bảng/cột bằng chuỗi cho data access, cấm DDL runtime); schema thống nhất `public` + `tenant_id` + RLS fail-closed; dữ liệu lớn nạp `pageThrough`/phân trang chuẩn. (ADR-S22-002, ADR-S22-003) |
| `AGENTS.md` — điều cấm #25 | “Fix cứng `size = 100` hoặc chỉ đọc trang 1 khi nạp dữ liệu liên plugin (phải dùng `pageThrough` duyệt hết).” | Giữ tinh thần anti-truncation nhưng đổi thuật ngữ: “Fix cứng `size = 100` hoặc chỉ đọc trang 1 khi nạp dữ liệu liên module/cho màn hình danh sách; phải phân trang/duyệt hết theo module API hoặc truy vấn phân trang chuẩn.” (ADR-S22-002) |
| `AGENTS.md` — `Local Dev Tối Giản` | Mô tả compose nhiều profile mặc định PostgreSQL Primary + Redis; scripts `npm run infra` và danh sách service nặng. | Giữ tinh thần; bổ sung stack mặc định **4 container** (`postgres`, `redis`, `backend`, `web`), 1 lệnh `npm run sme:up`/`make up`; `npm run infra` vẫn chỉ dậy PostgreSQL+Redis cho dev; dịch vụ nặng ở `docker-compose.extras.yml` (DES-ARCH §7). |
| `AGENTS.md` — `Kiểm Thử Thực Dụng & Cấm H2` | “Backend viết JUnit 5 + RestAssured… trên PostgreSQL và Redis thật…; plugin…” | Giữ nguyên hoàn toàn; bỏ thuật ngữ plugin trong ví dụ; test monolith chạy trong `src/backend` với PostgreSQL `openerp_test` + Redis thật; không H2; frontend không `.spec.ts`. |
| `AGENTS.md` — `Quy Chuẩn UI/UX ERP` | Nhắc “plugin” trong stable ID `<plugin\|module>-...`, “UI 6 module…” | Thay thuật ngữ plugin bằng module; **giữ nguyên** high-density/sharp, anti-modal & route-driven state, Data View & Sticky Scroll Table Invariant, stable element ID `<module>-<screen>-<element>[-<key>]` (dùng `module` thay `plugin`), i18n 100%, Zero-Emoji, shared UI `@shared/*`, 3 design token enums. Thêm quy tắc module UI tĩnh same-origin `/modules/<key>/...` (thay plugin WC/MF runtime). |
| `AGENTS.md` — `Định Danh & Domain`, `Git, Deploy & Bộ Ba Tài Liệu`, `Backend & API Contract` | Các điều khoản về K8s/3 bộ docs, 4 khuôn mẫu API, enum Java↔TS, `ResponseKey`, DTO định kiểu, config URL frontend | **Giữ nguyên**; bổ sung K8s base cho monolith (backend/web không gRPC/plugin-gateway) và luật module API in-process trả DTO định kiểu. |
| `.agents/rules/agent_architect.md` mục 2.1 (Core Minimal Invariant) | “Core chỉ xử lý 5 nhiệm vụ… và Plugin Manager.” | Core xử lý 5 nhiệm vụ: Authentication & Onboarding, Account & Org Management, Functional RBAC, Data Scoping (Tenant Isolation), **Module Registry & Tenant Module Toggle**; không đưa nghiệp vụ module vào Core. (ADR-S22-001, ADR-S22-005) |
| `agent_architect.md` mục 2.3 (Pluggable Architecture) | “Mọi tính năng nghiệp vụ ngoài Core phải đóng gói thành Plugin độc lập (có manifest `plugin.json`, script migration `up`/`down` theo từng Tenant).” | “Mọi tính năng nghiệp vụ ngoài Core được đóng gói thành **module** trong monolith: package riêng `com.vn9melody.openerp.plugins.<module>` (legacy name) hoặc `modules/<module>`, interface công bố `api`, migration Flyway tập trung (không migration động theo tenant), đăng ký `ModuleRegistry` + Entity Registry; không cần `plugin.json` runtime.” (ADR-S22-002) |
| `agent_architect.md` mục 2.4 (Entity Registry) | “Mọi entity CSDL mới bắt buộc đăng ký Entity Registry chung để các plugin khác tham chiếu an toàn.” | Giữ bắt buộc; metadata `module_key` thay `plugin_id`; `schema_pattern` thay bằng `schema = public`; entity module khác không được import trực tiếp. (ADR-S22-002, DES-DB) |
| `agent_architect.md` mục 2.5 (CSDL Quy Mô Lớn) | Hỗ trợ Shared DB (RLS) hoặc Database-per-Tenant, Master-Slave, Replica-Set MongoDB. | Mặc định SME: **một PostgreSQL, một schema `public` + RLS**; Database-per-Tenant/read-replica/MongoDB ngoài mặc định (chỉ nếu người dùng chọn profile ngoài phạm vi Sprint 22). (ADR-S22-003) |
| `agent_architect.md` mục 2.7 (Ranh giới dữ liệu liên plugin) | Toàn bộ điều khoản plugin credential, schema `tenant_<id8>_<plugin>`, gRPC mTLS/Kafka cho data, read contract view `api_*_v`/`core_read.*`, pool theo (tenant, plugin), dual-mode gRPC gateway rollback. | **Thay bằng:** module sở hữu bảng/entity của mình trong schema `public`; giao tiếp đồng bộ qua interface CDI trong package `api` (DTO record định kiểu, không lộ entity); giao tiếp bất đồng bộ qua `ModuleEventPublisher` + outbox `module_outbox_events` + dispatcher in-process; Core đọc dữ liệu module/ngược lại qua Core published API (`IamDirectoryApi`, `ScopeProjectionService`, `OnboardingNotificationPort`, `DocumentVerifyPort`); cấm REST/gRPC/Kafka nội bộ; RLS + role `openerp_app` + test kiến trúc thay cô lập schema; giữ anti-truncation/pageThrough và stateless theo request. (ADR-S22-002, ADR-S22-003) |
| `agent_architect.md` mục 2.8 | Anti-Data Truncation & PageThrough | **Giữ nguyên**; bỏ chữ “plugin” trong ví dụ. |
| `.agents/rules/agent_developer.md` | Quy tắc giao tiếp liên plugin gRPC/Kafka, cấm REST; cấu trúc plugin; hướng dẫn tạo plugin; schema/PU plugin. | Cập nhật sang luật module: không tạo plugin/migration riêng/manifest; tạo module trong `plugins/<key>` (legacy path) với entity/repository type-safe, interface `api`, đăng ký `ModuleRegistry` + `@RegisterEntity(moduleKey=...)`; cross-module chỉ gọi interface `api` hoặc event; không import internal module khác; test duy nhất `src/backend` PostgreSQL+Redis thật; frontend một web app build module UI vào `/modules/<key>`. (ADR-S22-002, ADR-S22-004) |
| `.agents/rules/ui_ux_standards.md` mục 8.2, 8.6 | `<plugin\|module>-...`; “Plugin WC/MF & Shadow DOM” mô tả `plugin_token`/manifest động/PluginHost. | Đổi 8.6 thành **Module UI host**: bundle tĩnh `/modules/<key>/main.js`, manifest từ `/api/v1/modules/ui-manifest`, không token trong asset URL; giữ stable ID `<module>-<screen>-<element>[-<key>]`, open shadow root/light DOM, host ID ổn định; UI module vẫn tuân thủ shared table/data-view/i18n/Zero-Emoji. (ADR-S22-004) |
| `.agents/rules/api_standards.md` | 4 khuôn mẫu, `code` UPPER_SNAKE_CASE, `ResponseKey`, DTO định kiểu, i18n code-driven. | **Giữ nguyên 100%**; bổ sung quy ước module registry/toggle + public surface token response dùng khuôn mẫu Single/List/Paged/Error. |
| `.agents/rules/agent_qa.md`, `agent_pm.md`, `core_sdlc.md`, `sdlc_process.md`, skill `sdlc-workflow`, `docs/README.md` | Thuật ngữ “plugin”, hướng dẫn tạo/kiểm plugin, gate cũ. | Thay thuật ngữ plugin → module nơi thuần khái niệm; **giữ nguyên** quy trình 9 bước, 1 TR canonical, DoD 0 Critical/High, checklist; bổ sung static check không còn plugin runtime/route cũ; giữ lịch sử sprint cũ không xóa/viết lại. (DELIVERY §5) |
| `docs/system/architecture/SYSTEM_BLUEPRINT.md` | “Microservices & Modular Plugin-based Architecture”, sơ đồ nhiều service, mục Plugin manifest/lifecycle/DB MongoDB/Kafka/Replica-Set, UI plugin host. | Viết lại theo **Modular Monolith SME**: 1 backend artifact, 1 web app + module UI tĩnh, 1 PostgreSQL schema `public` + RLS, 1 Redis, 4 container; Core vs 10 module in-process; `ModuleRegistry` + `tenant_modules`; Entity Registry `module_key`; cross-module in-process + outbox; K8s/deploy tối giản. (ADR-S22-001…005) |

### 2.3. Điều khoản **GIỮ NGUYÊN** (không thay đổi)

1. **Multi-tenant & Tenant Data Isolation Invariant**: mọi query/mutation/cache/message dùng tenant context đã xác thực từ token; không tin tenant ID client gửi; platform/auth/public có scope riêng, fail-closed.
2. **RBAC & permission**: role, permission, data scope; kiểm tra ở backend; UI chỉ phản ánh; permission module được seed và kiểm (`@RequirePermission`).
3. **API Response Invariant**: đúng 4 khuôn mẫu tại `api_standards.md`; `code` `UPPER_SNAKE_CASE`; `params`; `errors` field/code/params; không nhét tiếng Việt vào `errors`; enum Java ↔ TypeScript 1-1; `ResponseKey`; DTO định kiểu mạnh (cấm `Map<String,Object>` cho nghiệp vụ); `@ConfigProperty` cho URL frontend.
4. **UI/UX standards**: 100% i18n, Zero-Emoji, high-density/sharp, anti-modal/route-driven state, Data View & Sticky Scroll Table Invariant (filter/sort/column visibility+order/page-size + context menu + URL state), stable element ID `<module>-<screen>-<element>[-<key>]`, shared UI `@shared/*`, không thư viện UI ngoài, component tách file `.html`.
5. **Kiểm thử thực dụng**: JUnit 5 + RestAssured trên PostgreSQL + Redis thật, không H2/in-memory cho luồng chính; frontend không `.spec.ts`; QA Dual-Mode Browser Testing (Desktop ≥1280px + Mobile 390×844, overflow=0, touch target ≥40px, 0 `console.error`, ảnh nghiệm thu nhúng trong 1 TR canonical).
6. **Entity Registry** bắt buộc cho mọi entity module; **audit** thao tác quan trọng; **backup/restore/health**; **Git/Deploy/3 bộ docs**; quy trình 9 bước, `CONF` → `SOL/ADR/DES` → item file riêng → code → 1 TR canonical → PM DoD; `check-docs`.
7. **Ràng buộc Sprint 22**: không revert/ghi đè 111 file working tree Sprint 13; không commit/push/merge/tag/PR khi chưa có chỉ thị; không tự sửa `AGENTS.md`/rules/blueprint trong bước Architect.

## 3. Hệ quả

### 3.1. Hệ quả tích cực

- Đúng yêu cầu người dùng: bỏ microservice/plugin runtime; 1 backend, 1 web app, 1 PostgreSQL + 1 Redis, 4 container.
- Giảm đáng kể bề mặt vận hành: không deployer/Docker socket, không registry/OCI/mTLS/plugin cert, không Kafka/Mongo/read-replica/PgBouncer bắt buộc, không credential/schema theo cặp tenant-plugin.
- Một quy trình build/test/migration; entity/repository type-safe vẫn giữ; module boundary kiểm bằng test kiến trúc (thay schema isolation).
- RLS fail-closed đồng nhất 10 module thay cô lập không đồng nhất hiện nay (chỉ 2/10 module có RLS).

### 3.2. Hệ quả tiêu cực / đánh đổi phải chấp nhận

1. **Residual risk cô lập module:** tất cả module tin cậy chạy chung tiến trình và dùng chung role DB `openerp_app` (không owner, NOBYPASSRLS). Một lỗi/lỗ hổng trong một module có thể ảnh hưởng toàn hệ thống; ranh giới module được bảo vệ bằng interface `api` + test kiến trúc Jandex + review, không bằng container/schema/role riêng. Người dùng cần chấp nhận đánh đổi này khi chọn monolith SME (ANL §11 residual risk).
2. **Không scale-out ngang per-module/HA production hardening** trong Sprint 22 (A-S22-10 đề xuất loại trừ); một backend có thể chạy nhiều replica sau này nếu cần, nhưng không tuyên bố HA.
3. **Breaking change API/UI:** các route plugin cũ bị xóa (trả 404 envelope chuẩn), public session đổi path/token; frontend/web/mobile/scripts QA phải cập nhật đồng bộ trong Sprint 22. `plugin_*`/`tenant_plugins` tables giữ làm lịch sử, không xóa ngay (chờ cửa sổ rollback).
4. **Migration dữ liệu legacy** là hạng mục Critical: có backup/dry-run/verify/idempotent/rollback; không drop schema cũ trong Sprint 22.

### 3.3. Việc cần làm tiếp (owner)

| Việc | Owner | Điều kiện |
| :--- | :--- | :--- |
| Xác nhận/điều chỉnh A-S22-01…10 và Q-S22-01…13 | Người dùng/PM/BA | Trước khi code/đổi scope; nếu bác giả định → cập nhật CONF/DES |
| Cập nhật `AGENTS.md`, `.agents/rules/*`, `SYSTEM_BLUEPRINT.md`, docs/guides theo bảng §2.2 | PM/BA (không tự sửa trong bước Architect) | Sau khi ADR được PM ghi gate và có nguồn người dùng 2026-12-17; ghi ngày/version/ADR ID |
| Review độc lập SOL/ADR/DES, chốt Design gate | PM/reviewer | Trước khi giao Developer (bước 07) |
| Triển khai W1–W9 | `sdlc-developer` theo [DELIVERY-S22-001](./07_DELIVERY-S22-001_architect_delivery.md) | Sau khi item được PM cấp ID trong `07_items/` |

## 4. Liên kết

- ADR liên quan: [ADR-S22-002](./03_ADR-S22-002_module_structure_and_inprocess_boundaries.md), [ADR-S22-003](./04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md), [ADR-S22-004](./05_ADR-S22-004_single_web_app_and_module_ui.md), [ADR-S22-005](./06_ADR-S22-005_module_registry_toggle_and_permissions.md).
- Thiết kế: [DES-ARCH-S22-001](../06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md), [DES-DB-S22-001](../06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md), [DES-API-S22-001](../06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md), [DES-UI-S22-001](../06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md).
- Nguồn người dùng: [RAW-S22-001 §1](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md).
