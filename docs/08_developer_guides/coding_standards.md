| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | DEV-CODE-001 |
| Loại / phạm vi | Developer guide — Java Core/module (Modular Monolith SME), Angular Web/Ionic Mobile |
| Trạng thái / phiên bản | Reviewed / 1.2 (cập nhật theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17; Sprint 22 đang triển khai code — chưa QA Pass) |
| Cập nhật | 2026-12-17 |
| Owner / reviewer | Codex — Developer documentation / Self-reviewed |
| Đầu vào | [Developer rules](../../.agents/rules/agent_developer.md), [API standards](../../.agents/rules/api_standards.md), [UI/UX standards](../../.agents/rules/ui_ux_standards.md), source được dẫn bên dưới |
| Đọc trước | [Reading guide](00_READING_GUIDE.md), [walkthrough](01_project_walkthrough.md) |
| Đọc tiếp | [Shared UI contribution](shared_ui_contribution_guide.md), thiết kế và item của Sprint được giao |

# Quy Chuẩn Lập Trình Dự Án (Coding Standards & Best Practices)

Tài liệu này bắt buộc áp dụng cho tất cả Developer Agent và lập trình viên khi tham gia viết mã nguồn trong dự án `open-erp`.

Quy tắc quy trình và tài liệu lấy từ [Core SDLC](../../.agents/rules/core_sdlc.md), [chuẩn tài liệu](../../.agents/rules/documentation_standards.md), [phối hợp agent](../../.agents/rules/agent_collaboration.md) và [SDLC workflow](../../.agents/skills/sdlc-workflow/SKILL.md). Các ví dụ dưới đây là hướng dẫn theo source tại ngày cập nhật, không phải kết quả runtime QA; source có thể đổi đồng thời, cần đối chiếu baseline trước khi implement.

---

## 1. Quy Chuẩn Backend: Quarkus (Java 21+)

> **Cập nhật theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17 (áp dụng từ 2026-12-17):** backend là **một artifact fast-jar duy nhất** chứa Core + 10 module nghiệp vụ in-process (`plugins/*` classifier `lib`); CSDL là **một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed** + Redis; cross-module in-process qua `api`/outbox. Quy tắc plugin manifest/schema `tenant_<id8>_<plugin>`/gRPC/Kafka data plane/plugin credential đã bị supersede — xem [create_new_module_guide.md](create_new_module_guide.md) và [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md).

### 1.1. Kiến Trúc & Cấu Trúc Gói (Package Structure)
```
com.vn9melody.openerp/
├── core/                              # Core: api/envelope, context, security, tenancy, module (ModuleRegistry/TenantModuleService), event (outbox), registry (Entity Registry), audit
├── modules/                           # Core domain packages (iam, platform, deployment, notification…)
└── plugins.<pkg>/                     # Module nghiệp vụ in-process (thư mục gốc plugins/<key>, tên legacy giữ Sprint 22)
    ├── api/                           # Hợp đồng công bố: interface CDI, DTO record, enum domain/error — module khác CHỈ import package này
    ├── entity/                        # @Entity + @Table/@Column + @RegisterEntity(moduleKey="<key>", schema="public", ...)
    ├── repository/                    # PanacheRepositoryBase<Entity, UUID> + @PersistenceUnit("pu-<key>")
    ├── service/                       # Nghiệp vụ + impl interface api; @ApplicationScoped; stateless theo request
    ├── resource/                      # JAX-RS @Path("/api/v1/<module-path>"); @RequirePermission; 4 khuôn mẫu
    ├── tenancy/                       # *PuSchemaConnectionResolver / *PuSchemaTenantResolver (extends AbstractPuSchema*, moduleKey)
    └── data/ (nếu cần)                # typed local, không gateway/PluginDbClient/credential
```

Đây là cấu trúc tham chiếu; Core ví dụ [modules/iam](../../src/backend/src/main/java/com/vn9melody/openerp/modules/iam/) còn dùng Panache Active Record trực tiếp trên [User](../../src/backend/src/main/java/com/vn9melody/openerp/modules/iam/model/User.java). API/security/enums/registry dùng chung ở [core](../../src/backend/src/main/java/com/vn9melody/openerp/core/). Module nghiệp vụ giữ package `com.vn9melody.openerp.plugins.<pkg>` (tên legacy; không còn cấu trúc CLI plugin container/`plugin.json`). Nghiệp vụ chuyên biệt không đưa vào Core. Chi tiết tạo module mới: [create_new_module_guide.md](create_new_module_guide.md).

### 1.2. Quy Tắc Lập Trình Cốt Lõi
- **Bắt buộc ngữ cảnh `tenant_id` + RLS fail-closed**: Entity và truy vấn dữ liệu tenant phải thể hiện tenant context đã xác thực; điều kiện tenant áp dụng cả đọc và mutation. Mặc định dùng schema `public` + `tenant_id` + RLS `ENABLE`+`FORCE` fail-closed (policy `tenant_id = public.op_current_tenant()`), role runtime `openerp_app` không owner/superuser/BYPASSRLS; PU `pu-<key>` trỏ `<default>` và connection provider đặt GUC `app.current_tenant_id`/`app.tenant_id` + `SET LOCAL ROLE openerp_app` **trong JTA transaction**, thiếu tenant/tx fail-closed. Theo [CoreSampleRecordRepository](../../src/backend/src/main/java/com/vn9melody/openerp/modules/core/repository/CoreSampleRecordRepository.java) và [SecurityContextService](../../src/backend/src/main/java/com/vn9melody/openerp/core/context/SecurityContextService.java). Auth toàn cục như `User` liên kết workspace qua `UserTenant` (allowlist Core, không thêm `tenant_id` giả).
- **Ranh giới giao dịch đọc / ghi**:
  - Dùng `jakarta.transaction.Transactional` (hoặc `TenantGucTransaction.execute`) cho transaction, đặc biệt thao tác ghi nhiều entity/ghi chéo; xem [AuthService](../../src/backend/src/main/java/com/vn9melody/openerp/modules/iam/service/AuthService.java). Truy vấn đọc module cần transaction hợp lệ để PU có GUC/role; annotation này không có thuộc tính `readOnly`.
  - [application.properties](../../src/backend/src/main/resources/application.properties) là nguồn cấu hình duy nhất (gom cấu hình module; 10 PU `pu-*` trỏ `<default>`). Read-replica/PgBouncer nằm ngoài mặc định SME (`openerp.datasource.read.enabled=false`); nếu bật cần thiết kế routing và kiểm chứng riêng, annotation transaction không tự định tuyến.
- **Ranh giới module (Modular Monolith)**: module chỉ import package `api/` của module khác (và SDK/SPI/Core public API được duyệt); cấm import `entity`/`repository`/`service`/`resource` nội bộ của module khác, cấm `modules.plugin.*`/`modules.eventhub.*`/`io.quarkus.grpc.*`/`org.apache.kafka.*`/`PluginDb*`; test kiến trúc Jandex `ModuleBoundaryArchitectureTest` bảo vệ (không thêm ArchUnit). Đồng bộ qua CDI `api` cùng JTA transaction; bất đồng bộ qua `ModuleEventPublisher` → `module_outbox_events` → `ModuleEventDispatcher`/`ModuleEventRelayJob` → `ModuleEventHandler`; không REST/gRPC/Kafka nội bộ, không `/api/v1/internal/**` dữ liệu. Module đích tắt → fail-closed `MODULE_DISABLED_FOR_TENANT`.
- **Migration & Entity Registry**: mọi thay đổi schema qua Flyway `src/backend/src/main/resources/db/migration` (V1…V11 Core + V12.x module/RLS/`tenant_modules`/`module_outbox_events`/views); không sửa migration đã áp dụng, không DDL runtime. Mọi `@Entity` module có `@RegisterEntity(moduleKey=..., schema="public", table=..., fields=..., repositorySignature=...)`; `sys_entity_registry` dùng `module_key`. Cấm khai báo bảng/cột bằng chuỗi cho data access, cấm SQL builder/query descriptor/`queryPage` string-based/map key `ResponseKey` cho data access; predicate động là bound parameter. Chuyển dữ liệu legacy `tenant_<id8>_<plugin>` bằng `LegacySchemaMigrator` (`npm run sme:migrate-legacy`).
- **Sử dụng DTO**: Tuyệt đối không trả Entity trực tiếp ra API Response (kể cả qua `api/`). Luôn ánh xạ qua DTO `record` định kiểu mạnh.
- **Dependency Injection**: Ưu tiên Constructor Injection hoặc `@Inject` trên field của bean `@ApplicationScoped`.

### 1.3. Tiêu Chuẩn Unit Test Backend (Bắt Buộc)
- **Công nghệ**: JUnit 5, RestAssured, `@QuarkusTest`; PostgreSQL và Redis thật, cấm H2/in-memory mock DB. Xem [test config](../../src/backend/src/test/resources/application.properties): database `openerp_test`, Redis index `/1`. Không dùng mock database để thay bằng chứng tenant isolation. Toàn bộ test monolith chạy trong `src/backend` (Core + 10 module đã nạp in-process).
- **Bao phủ**: 100% logic nghiệp vụ tính toán (giá cả, thuế, chiết khấu), quy trình duyệt đơn, và phân quyền cô lập dữ liệu giữa các Tenant; module registry/toggle + dependency + audit; outbox idempotent; public session token; `LegacySchemaMigrator`; RLS bằng role `openerp_app` (thiếu GUC → 0 dòng/insert bị chối); `ModuleBoundaryArchitectureTest`.
- **Kiểm thử Multi-Tenant**: Service xử lý dữ liệu tenant phải có case xác nhận Tenant A không thể đọc/sửa dữ liệu Tenant B. Service auth/onboarding hoặc platform toàn cục kiểm thử danh tính, phạm vi quyền và ranh giới user/workspace/platform tương ứng; không thêm tenant filter giả vào dữ liệu toàn cục. Platform thao tác tenant vẫn phải kiểm tenant đích, quyền và audit trong `TenantGucTransaction`/`TenantJpaContext` (không BYPASSRLS).

### 1.4. Chuẩn Mực API Response Envelope & Mã Thông Điệp / Mã Lỗi (i18n Ready)
- **Không hardcode message tiếng Việt trong backend**: Mọi controller/resource REST của Quarkus bắt buộc đóng gói phản hồi qua `ApiResponse<T>` hoặc `ApiErrorResponse`.
- **Dùng envelope có sẵn**: [ApiResponse](../../src/backend/src/main/java/com/vn9melody/openerp/core/api/ApiResponse.java), [ApiErrorResponse](../../src/backend/src/main/java/com/vn9melody/openerp/core/api/ApiErrorResponse.java), [ApiFieldError](../../src/backend/src/main/java/com/vn9melody/openerp/core/api/ApiFieldError.java). Không khai báo thêm envelope khác trong module.
- **Ví dụ từ resource đăng ký** (các import/field nằm trong [AuthResource.java](../../src/backend/src/main/java/com/vn9melody/openerp/modules/iam/resource/AuthResource.java)):

```java
@POST
@Path("/register/personal")
public Response registerPersonal(@Valid PersonalRegisterRequest req) {
    PersonalRegisterResponse data = authService.registerPersonal(req);
    return Response.status(Response.Status.CREATED).entity(
        ApiResponse.success(ErrorCode.AUTH_REGISTER_SUCCESS,
            "Registration successful. Please verify your email.", data)
    ).build();
}
```

- **Contract bắt buộc**: Single Resource có `success/code/message/params/data`; list phân trang dùng `items/page/size/total_items/total_pages` (page API bắt đầu 0); list không phân trang bọc `{ items: [...] }`; lỗi có `errors: [{ field, code, params }]` và `timestamp`. Theo [API standards](../../.agents/rules/api_standards.md), service trả DTO cố định; payload keys đồng bộ `ResponseKey`, các `@JsonProperty` đúng snake_case; frontend dịch theo `code/params`.
- **Quy tắc Enum mã lỗi**: Toàn bộ mã phản hồi phải được quản lý bằng Java Enum theo chuẩn. Hiện [ErrorCode](../../src/backend/src/main/java/com/vn9melody/openerp/core/api/ErrorCode.java) là lớp hằng số `String`, còn [ResponseKey](../../src/backend/src/main/java/com/vn9melody/openerp/core/enums/ResponseKey.java) là enum; không có các lớp `AuthMessageCode`/`AuthErrorCode` trong ví dụ này. Đây là khác biệt implementation cần theo dõi bằng item/thiết kế và kiểm tra consumer, không tự thay contract trong một module.

---

## 2. Quy Chuẩn Frontend: Angular 22 & Ionic 8

### 2.1. Kiến Trúc Hướng Component (Standalone & Signals)
- **100% Standalone Components**: Không sử dụng `NgModule`.
- **Quản lý trạng thái bằng Signals**: Sử dụng `signal()`, `computed()`, và `effect()` thay vì biến cục bộ thông thường hoặc lạm dụng `BehaviorSubject`.
- **Control Flow Mới**: Bắt buộc dùng `@if`, `@for`, `@switch` thay cho `*ngIf`, `*ngFor`.
- **Template và i18n**: Component dùng `templateUrl` tới file `.html`, mọi nhãn/title/placeholder/thông báo qua `TranslateDirective`/`TranslatePipe` và từ điển vi/en. Dùng chung `ColorVariant`, `SizeVariant`, `ShapeVariant` từ `@shared/enums`, không tạo variant enum riêng cho từng component.
- **Shared-first**: Component tái sử dụng đặt tại `src/frontend/shared/components/`; export qua `components/index.ts` rồi `shared/index.ts`. Web/Mobile import `@shared`/`@shared/*` theo mapping trong [Web tsconfig](../../src/frontend/web/tsconfig.json) và [Mobile tsconfig](../../src/frontend/mobile/tsconfig.json). Ví dụ tách `.ts`/`.html` ở [Shared UI guide](shared_ui_contribution_guide.md).
- **Một web app + module UI tĩnh same-origin (ADR-S22-004 1.0)**: `@shared/module-host` gọi `GET /api/v1/modules/ui-manifest`, nạp bundle tĩnh `/modules/<key>/main.js` (không token/query, không Module Federation/plugin host), route `/apps/:moduleKey` giữ deep link; module UI gọi API trực tiếp `/api/v1/<module-path>` qua `ApiService`/`HttpClient` của `@shared`, không `plugin_token`; public form/kiosk dùng Public surface Bearer. Project module trong `angular.json` xuất `dist/modules/<key>` (không ghi `plugins/*/src/main/resources/META-INF/resources`); build bằng `scripts/build-web-sme.mjs`.

### 2.2. Quy Chuẩn UI/UX ERP: Nhỏ Gọn, Vuông Vắn & Mật Độ Cao
- **Typography Nhỏ Gọn (Compact Typography)**:
  - Dữ liệu bảng, form nhập liệu: `text-xs` (12px) hoặc `text-sm` (13px).
  - Tiêu đề cột / nhãn form: `text-xs font-medium text-neutral-500`.
  - Tiêu đề section: `text-sm font-semibold`.
- **Đệm & Lề Tối Thiểu (Tight Spacing)**:
  - Hạn chế tối đa khoảng trống dư thừa.
  - Dùng `p-1`, `p-1.5`, `p-2`, `gap-1`, `gap-2`, `space-y-1.5`.
  - Chiều cao dòng bảng (table row): `h-7` (28px) đến `h-8` (32px).
- **Thiết Kế Vuông Vắn (Sharp & Square Aesthetic)**:
  - Sử dụng góc vuông hoặc bo góc siêu nhỏ: `rounded-none` hoặc `rounded-sm` (1px - 2px).
  - Không sử dụng bo tròn lớn (`rounded-lg`, `rounded-xl`, `rounded-full`).
  - Viền mỏng, sắc nét: `border border-neutral-200 dark:border-neutral-800`.
- **Hạn chế thư viện bên thứ 3**: Tự xây dựng component trên nền HTML5 + Tailwind 4, không cài thư viện UI nặng nề từ npm.

### 2.3. Triết Lý Điều Hướng Không Dùng Modal (Anti-Modal Pattern)
- **Hạn chế tối đa Modal**: Nghiêm cấm sử dụng Modal pop-up nổi giữa màn hình che khuất dữ liệu làm việc.
- **Cơ chế thay thế bắt buộc**:
  1. **Angular Router (Nested Routes)**: Dùng route con để mở chi tiết mà vẫn giữ URL và breadcrumb điều hướng.
  2. **Drawer (Side Sheet trượt từ cạnh phải)**:
     - Dùng cho tác vụ tạo mới nhanh, xem chi tiết hoặc chỉnh sửa.
     - Hỗ trợ **xếp chồng đa tầng (Stacked Drawers)** khi mở thêm dữ liệu liên quan từ trong drawer hiện tại.
  3. **Split-Screen (Chia màn hình đa cột)**:
     - Chia layout thành 2 hoặc 3 cột cố định (ví dụ: Master-Detail — danh sách bên trái 35%, chi tiết bên phải 65%).

### 2.4. Chuẩn Route Cho Màn Hình Dạng Bảng (Path-Segment List State)

**Quy định cho màn Web dạng danh sách/bảng khi tạo mới hoặc rollout theo item**: lưu trạng thái thao tác vào **path segments** theo khuôn mẫu dưới đây. **Hiện trạng**: helper và routes được mô tả ở mục này nằm trong Web; Mobile Ionic có routes riêng và phần rollout được theo dõi tại [TASK-348](../sprints/sprint_03_plugin_manager/07_items/TASK-348_route_state_rollout_sprint01_02.md). Không coi mô tả này là xác nhận Mobile đã áp dụng contract hoặc yêu cầu import source Web vào Mobile.

```
/<module>/:filter/:sort/:pageSize/:page/:id/:mode
```

| Segment | Ý nghĩa | Giá trị mặc định |
| :--- | :--- | :--- |
| `:filter` | Bộ lọc chính (trạng thái/scope/result) | `all` |
| `:sort` | Sắp xếp (`field` hoặc `-field` cho giảm dần) | `-` |
| `:pageSize` | Số dòng/trang | `20` |
| `:page` | Trang, **1-based** trên URL | `1` |
| `:id` | Bản ghi đang chọn | `-` (không chọn) |
| `:mode` | Ngữ cảnh Drawer/Chi tiết: `list`, `detail`, `create`, `edit`, `delete`, … | `list` |

- URL ngắn (`/settings/modules`, `/platform/modules`) **redirect** về dạng canonical đầy đủ (ví dụ `/settings/modules/all/-/20/1/-/list`).
- Từ khóa tìm kiếm tự do giữ ở query param `q`; các tham số phụ (ví dụ `scope/version/tenant` của Drawer khóa) cũng dùng query param.
- Trong Web, dùng `PathListStateService` + `parsePathListState`/`buildPathListCommands` tại `src/frontend/web/src/app/core/utils/path-list-state.ts`; đây là helper dùng chung giữa các màn Web, chưa phải thư viện `@shared` cho cả hai app. Component khai báo `providers: [PathListStateService]` và chỉ ghi state qua `set()/updateState()`.
- F5, deep-link và Back của trình duyệt phải khôi phục đúng filter/trang/dòng chọn/Drawer.
- Routes khai báo qua helper `listState(loadComponent)` trong `app.routes.ts` (children component-less với redirect tiến dần).

**Mobile rollout**: trước khi triển khai phải chốt contract và navigation với Architect, cập nhật item/thiết kế và QA 390×844. Nếu chia sẻ helper giữa hai app, đặt logic độc lập nền tảng trong `src/frontend/shared/` rồi tích hợp từng consumer; không import xuyên `src/frontend/web`. Phần này cần triển khai/kiểm chứng theo item, không phát sinh thay đổi source từ việc sửa guide. TASK-348 còn mô tả query params cho Mobile trong lịch sử; khi nhận phần Mobile, đối soát với quyết định path-segment hiện hành trước code.

### 2.5. Chính Sách Không Viết Unit Test Frontend (Zero-Unit-Test Policy)
- **Tuyệt đối KHÔNG viết Unit Test cho Frontend**: Không tạo các file `.spec.ts` cho Angular components hay Ionic pages (tránh lãng phí thời gian và chi phí bảo trì giòn gãy khi code bằng AI).
- **Quy trình Kiểm thử QA/QC**: Bắt buộc thực hiện **Kiểm thử thủ công trên Trình duyệt (Browser Manual Testing)** để kiểm tra tính toàn vẹn giao diện, sự mượt mà của Drawer, font chữ nhỏ gọn và tính đáp ứng đa màn hình.

### 2.6. Định Danh Phần Tử Cho Kiểm Thử Script (Stable Element IDs)
- **Bắt buộc**: Mọi component/màn hình, phần tử tương tác (button, input/select/textarea, tab, menu item, phân trang) và phần tử dữ liệu cần assert (bảng, header cell, row, drawer, badge, empty/error/toast) phải có `id`.
- **Khuôn mẫu**: `<module>-<screen>-<element>[-<key>]`, ASCII `kebab-case`; ví dụ `crm-contact-list-table`, `crm-contact-list-row-<contactId>`, `crm-contact-drawer-save`, `crm-contact-filter-status`; màn hình quản trị module dùng `module-admin-*` (`/settings/modules`), `platform-modules-*`, `platform-tenant-modules-*`; module host dùng `module-screen-*`.
- **Ổn định & duy nhất**: ID không đổi theo i18n/theme/filter/sort/page; dùng khóa nghiệp vụ/UUID, không dùng index mảng, text hiển thị hoặc `Math.random()`/counter. Component render nhiều lần (stacked drawer, context menu) phải nhận scope/`idPrefix` từ consumer.
- **Binding**: static `id="..."`, động `[id]="'crm-contact-list-row-' + row.id"`. Component dùng chung khai báo đúng một input id chuyên biệt (`inputId`/`buttonId`/`panelId`/`tableId`/`hostId`, cấm input tên `id`) và forward xuống đúng một native element; form control bắt buộc `inputId`, không random mặc định; giữ đồng bộ với `label[for]`/`aria-*`.
- **Ionic & module host**: id trên host light-DOM; form Ionic thao tác qua `#<host-id> input/textarea` hoặc `getInputElement()`; module UI host nạp `/modules/<key>/main.js` tĩnh, root custom element dùng `<module_key>-root`/`<module_key>-<screen>-root`, phần tử bên trong `<module_key>-<screen>-<element>[-<key>]`, open shadow root cho luồng AC (UI/UX Mục 8.6); module tắt hiển thị `module-screen-disabled`, thiếu quyền `module-screen-forbidden`, không có `module-screen-not-found`.
- **Không lạm dụng**: cấm CSS/Tailwind target `#id`; ID không thay route param hay khóa dữ liệu. Script QA chọn theo `#id`; thiếu ID ở luồng AC là defect.
- Đối chiếu quy tắc đầy đủ tại [UI/UX standards](../../.agents/rules/ui_ux_standards.md) Mục 8 và [QA rules](../../.agents/rules/agent_qa.md).

---

## 3. Quy Chuẩn Git & Commit Message
Tuân thủ chuẩn [Conventional Commits](https://www.conventionalcommits.org/):
- `feat(<scope>): <mô tả>` (Tính năng mới)
- `fix(<scope>): <mô tả>` (Sửa lỗi)
- `refactor(<scope>): <mô tả>` (Tái cấu trúc mã nguồn)
- `docs(<scope>): <mô tả>` (Cập nhật tài liệu)
- `test(<scope>): <mô tả>` (Bổ sung test case Backend)
