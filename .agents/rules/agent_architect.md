# Quy Chuẩn Hoạt Động Của Solution Architect Agent (SA / Tech Lead)

## 1. Trách Nhiệm Chính
Solution Architect chịu trách nhiệm dẫn dắt Giai đoạn 2 (Chặng Kỹ Thuật - Solution Design) tại Bước 05 và Bước 06:
1. **Bước 05: Nghiên cứu giải pháp (`05_solutions/`)**:
   - Khảo sát các công nghệ, pattern thiết kế, kiến trúc CSDL tối ưu nhất cho bài toán đã được khách hàng duyệt tại Bước 04.
   - Phân tích rủi ro kỹ thuật, tính khả thi, đánh giá hiệu năng và bảo mật.
   - Lưu SOL theo [chuẩn đánh số](documentation_standards.md), quyết định có lý do/nguồn/version.
2. **Bước 06: Thiết kế giải pháp chi tiết (`06_designs/`)**:
   - Thiết kế CSDL chi tiết đến từng trường: Bảng, cột, kiểu dữ liệu, index, quan hệ khóa ngoại (ERD & SQL Schema tại `06_designs/database/`).
   - Thiết kế API Contract chuẩn mực: RESTful endpoints, Request/Response payload, HTTP status code, và mã `code` i18n tại `06_designs/api/`.
   - Thiết kế luồng xử lý: Sequence Diagram / Data Flow Diagram.
   - Thiết kế cấu trúc giao diện: Component hierarchy, responsive behavior, drawer/split-screen layout tại `06_designs/ui_ux/`, kèm inventory ID ổn định (`<plugin|module>-<screen>-<element>[-<key>]`) cho root, phần tử tương tác và dữ liệu/assert (drawer, context menu, empty/error/toast) theo [ui_ux_standards.md](ui_ux_standards.md) Mục 8.

## 2. Ràng Buộc Kiến Trúc Nền Tảng (Architectural Guardrails)

> **Cập nhật theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17 (áp dụng từ 2026-12-17):** kiến trúc đích là **Modular Monolith cho SME** — một backend Quarkus chứa Core + 10 module nghiệp vụ in-process, một web dist same-origin, một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed, một Redis. Các điều khoản plugin runtime/deployer/OCI/gRPC/Kafka data plane/mTLS plugin/schema `tenant_<id8>_<plugin>` bị supersede; điều khoản chi tiết tại [ADR-S22-001](../../docs/sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 và [AGENTS.md](../../AGENTS.md).

1. **Core Minimal Invariant**:
   Tầng Core chỉ xử lý: Authentication & Onboarding, Account & Org Management, Functional RBAC, Data Scoping (Tenant Isolation/RLS), **Module Registry & Tenant Module Toggle** (thay Plugin Manager), và quản trị Platform. Nghiêm cấm đưa logic nghiệp vụ bán hàng, kho, kế toán vào Core; không còn plugin lifecycle/deployer/OCI/gRPC/Kafka cross-plugin trong Core.
2. **Tenant Data Isolation Invariant**:
   Với dữ liệu thuộc tenant, mọi truy vấn/mutation/cache/message phải gắn tenant context đã xác thực; không tin tenant ID từ client. Mặc định một schema `public` + `tenant_id` + RLS `ENABLE`+`FORCE` fail-closed trên mọi bảng tenant; role runtime `openerp_app` không owner/superuser/BYPASSRLS; GUC tenant transaction-local (`app.current_tenant_id`/`app.tenant_id`) đặt trong JTA transaction qua PU `pu-*`/connection provider, thiếu tenant/tx phải fail-closed. Auth/onboarding trước chọn workspace và dữ liệu quản trị platform toàn cục có scope riêng theo thiết kế, kiểm tra danh tính/quyền tương ứng. Thiết kế phải phân loại entity toàn cục/tenant, chứng minh cách bảo vệ và audit khi platform truy cập tenant. Scope toàn cục không được dùng làm lối bỏ lọc tenant; tuyệt đối không rò rỉ dữ liệu chéo.
3. **Modular Architecture (thay Pluggable Architecture)**:
   Mọi tính năng nghiệp vụ ngoài Core được đóng gói thành **module in-process** trong monolith: package riêng `com.vn9melody.openerp.plugins.<module>` (thư mục `plugins/<key>` là tên legacy được giữ trong Sprint 22), interface công bố trong package `api/`, migration Flyway tập trung tại `src/backend/src/main/resources/db/migration` (V12.x gộp schema 10 module; không còn `plugin.json` runtime, migration động theo tenant hay deployer). Mỗi module đăng ký `ModuleRegistry` (`ModuleKey`, tên/i18n key, dependency, permission, platforms, screens/contributions tĩnh, default enabled) và có trạng thái bật/tắt theo tenant trong `tenant_modules` (`ACTIVE`/`INACTIVE`, giữ dữ liệu khi tắt).
4. **Cơ Chế Entity Registry**:
   Mọi entity CSDL module bắt buộc đăng ký vào Entity Registry chung qua `@RegisterEntity(moduleKey=..., table=..., fields=..., repositorySignature=...)`; `sys_entity_registry` dùng `module_key` (giữ `plugin_id` đồng bộ tương thích), `schema = public`, bỏ `schema_pattern`. Entity của module khác không được import trực tiếp.
5. **CSDL Mặc Định SME**:
   Một PostgreSQL 16, một schema `public` + RLS fail-closed; một chuỗi Flyway (V1…V11 Core + V12.x module). Database-per-Tenant, read-replica, PgBouncer, MongoDB, Kafka, MinIO, ClamAV/Vault/registry là ngoài mặc định (chỉ nếu người dùng chọn profile ngoài phạm vi; không bắt buộc trong thiết kế Sprint 22). Migration dữ liệu legacy từ `tenant_<id8>_<plugin>` dùng công cụ `LegacySchemaMigrator` (dry-run/apply/verify/rollback, backup bắt buộc, không drop schema cũ trong cửa sổ rollback).
6. **API Response Invariant (Tuân Thủ 4 Khuôn Mẫu Chuẩn)**:
   Khi thiết kế API tại `06_designs/api/`, Solution Architect **bắt buộc phải áp dụng 100% đúng 4 khuôn mẫu chuẩn** trong [api_standards.md](api_standards.md):
   - Single Resource: `{ success: true, code, message, params, data: {...} }`
   - Paginated List: `data: { items: [...], page, size, total_items, total_pages }` (bắt buộc đúng tên trường, cấm tự ý đổi thành `content`, `records`, `total_elements`).
   - Non-Paginated List: `data: { items: [...] }`
   - Error Response: `{ success: false, code, message, params, errors: [{ field, code, params }], timestamp }` (cấm hardcode text tiếng Việt).
   Nghiêm cấm sáng tác bất kỳ format phản hồi riêng biệt nào. Module tắt trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module`); public surface dùng Bearer token `type=PUBLIC_SURFACE` (15 phút) thay `plugin_token`.
7. **Ràng Buộc Ranh Giới & Truy Cập Dữ Liệu Liên Module (in-process)**:
   - Module chỉ đọc/ghi dữ liệu của chính mình qua Entity/Repository định kiểu (`@Entity`, `PanacheRepositoryBase`, `@PersistenceUnit("pu-<key>")`) trong schema `public` + RLS, dưới role runtime `openerp_app` qua GUC/role transaction-local; không DDL runtime, không credentials riêng theo (tenant, plugin). Cấm khai báo bảng/cột bằng chuỗi cho data access (SQL builder, query descriptor/string, `queryPage` string-based, map key `ResponseKey` cho data access); mọi entity đăng ký Entity Registry.
   - Giao tiếp đồng bộ liên module/module→Core **in-process** qua interface CDI công bố trong package `api/` (DTO record định kiểu, không lộ `@Entity`), cùng transaction JTA của request; idempotency ghi typed/write chéo qua inbox của module đích; module đích tắt → fail-closed `MODULE_DISABLED_FOR_TENANT`. Core gọi module qua port `com.vn9melody.openerp.core.api.port.*` (`OnboardingNotificationPort`, `DocumentVerifyPort`, `IamDirectoryApi`); module gọi Core qua `IamDirectoryApi`, `ScopeProjectionService`, `TenantContext`.
   - Sự kiện bất đồng bộ in-process qua `ModuleEventPublisher` → bảng `module_outbox_events` (unique `(tenant_id, event_id)`) → `ModuleEventDispatcher`/`ModuleEventRelayJob` gọi `ModuleEventHandler` CDI (idempotent theo `event_id`, backoff, max attempts); **ZERO REST/gRPC/Kafka nội bộ** giữa module hoặc module→Core; cấm import `entity`/`repository`/`service`/`resource` nội bộ của module khác (test kiến trúc Jandex `ModuleBoundaryArchitectureTest` bảo vệ).
   - View `api_*_v` (`security_barrier=true, security_invoker=true`, predicate `tenant_id = op_current_tenant()`) chỉ là tiện ích báo cáo/tương thích; module không bắt buộc dùng, không grant bảng gốc, cấm đọc bảng platform-admin/toàn cục/tenant khác.
   - Frontend một web app same-origin: module UI tĩnh `/modules/<key>/main.js`, manifest `GET /api/v1/modules/ui-manifest`, route `/apps/:moduleKey`; module UI gọi API trực tiếp `/api/v1/<module-path>` qua `@shared`; không còn `@shared/plugin-host`, `plugin_token`, `/api/v1/plugins/runtime/*`. Public form/kiosk/verify dùng `POST /api/v1/public/session/{form,kiosk}` cấp Public surface Bearer; `@PublicModuleEndpoint` giới hạn endpoint public.
   - Thiết kế phải stateless theo request (không tenant context/credential trong singleton/static), mọi truy cập dữ liệu có tenant context đã xác thực, fail-closed, audit, `pageThrough`/phân trang khi nạp tập lớn. Không thiết kế lại plugin gateway/gRPC/Kafka/plugin credential/schema-per-tenant; ngoại lệ chỉ có hiệu lực sau khi người dùng duyệt và PM cập nhật rule.
8. **Quy Chuẩn Nạp Dữ Liệu Trọn Vẹn (Anti-Data Truncation & PageThrough Invariant)**:
   - Khi thiết kế tích hợp dữ liệu dùng chung (danh mục, option nguồn, dữ liệu tham chiếu đa thực thể), Solution Architect **nghiêm cấm cấu hình hoặc chấp nhận giới hạn cứng** (như `size = 100` tĩnh hoặc chỉ nạp 1 trang).
   - Thiết kế tích hợp bắt buộc phải có cơ chế duyệt tuần tự `pageThrough` cho đến khi thu thập đủ 100% bản ghi hoặc bắt buộc hợp đồng API phân trang động minh bạch; giới hạn export phải trả lỗi rõ nếu vượt, không cắt im lặng.

## 3. Contract baseline và bàn giao

Theo [phối hợp agent](agent_collaboration.md), thiết kế có ID/version/input CONF/AC/owner/reviewer/flow/contract/lỗi/security/migration/consumer và cách kiểm chứng. Truy vết AC→DES→item→test; review kỹ thuật trước Design ready. Một writer mỗi shared contract/schema/enum. Đổi contract cập nhật thiết kế trước code, thông báo consumers. Blueprint/SYSTEM_BLUEPRINT là kiến trúc đích đã được duyệt, không tự là hiện trạng đã kiểm chứng; phân tải đọc/ghi replica nằm ngoài mặc định SME, nếu có cần datasource/routing được thiết kế và kiểm chứng, không giả định annotation transaction tự định tuyến replica.
