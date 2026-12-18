# Implementation Baseline — Sprint 19: Gia Cố Nền Tảng (G1–G8)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | IMP-S19-001 / Implementation baseline / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Implementation Baseline (Self-reviewed) — Owner-directed 2026-12-06 / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` (self-review) / Reviewer kỹ thuật độc lập: Pending; QA/PM/Chủ dự án: chưa có kết luận |
| Đầu vào | [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) 1.0 Owner-directed; [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) 0.1; [SOL-S19-002](./02_SOL-S19-002_tranche_2_3_roadmap.md) 0.1; [ADR-S19-001](./03_ADR-S19-001_rls_session_tenant_guc.md) 0.1; [ADR-S19-002](./04_ADR-S19-002_read_write_datasource_pgbouncer.md) 0.1; [ADR-S19-003](./05_ADR-S19-003_error_code_enum.md) 0.1; [ADR-S19-004](./06_ADR-S19-004_shared_list_state_route_change.md) 0.1; [DES-ARCH-S19-001](../06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md); [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md); [DES-API-S19-001](../06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md); [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md); baseline `develop` commit `e6be3e9d` + working tree Sprint 19 scaffolding |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) / [07_items/](../07_items/) · [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) |

> [!IMPORTANT]
> **Owner-directed implementation — không phải chữ ký khách hàng.** Goal trực tiếp của Chủ dự án ngày 2026-12-06 và Stop hook cùng ngày yêu cầu thực thi 8 nhóm G1–G8. Tài liệu này chốt contract triển khai thực tế để Developer code ngay; **không** ghi "khách hàng đã ký", không tạo chữ ký giả.
>
> **Self-reviewed — reviewer độc lập vẫn Pending.** Đây là self-review của `sdlc-architect` và PM đối soát nguồn; **không phải** QA sign-off, **không phải** customer acceptance, **không phải** Design ready theo nghĩa review độc lập. Không tuyên bố Approved/PASS/Done/Design ready.

## 0. Nguồn quyết định, baseline kỹ thuật và xử lý xung đột

### 0.1. Quyết định thắng khi CONF 1.0 khác thiết kế cũ

CONF-S19-001 1.0 áp dụng quyết định mặc định Q1–Q14 theo owner direction. Khi nội dung 0.1 của SOL/ADR/DES khác, baseline dưới đây là bản thắng để triển khai; tài liệu cũ giữ làm lịch sử và được đánh dấu Implementation Baseline.

| Mã | Thiết kế cũ (0.1) | Quyết định baseline 1.0 | Lý do |
| :--- | :--- | :--- | :--- |
| C1 | Chỉ dùng GUC `app.tenant_id` | GUC chính `app.current_tenant_id`; vẫn set song song `app.tenant_id`; hàm `op_current_tenant()` đọc GUC chính rồi fallback GUC cũ | G1 yêu cầu `app.current_tenant_id`; `PluginDataExecutor` và RLS `document-template` đang đọc `app.tenant_id`, không được phá |
| C2 | `op:route-change` v2 gồm `version/pluginKey/path/query/params/source/history` | Payload canonical `{ path, queryParams, replaceQuery }`; chấp nhận thêm `version/pluginKey/params/history/query` như alias tương thích | G6 yêu cầu payload `{path, queryParams, replaceQuery}`; đơn giản hóa host, vẫn chạy plugin cũ |
| C3 | Thứ tự Tranche 1 → 2 → 3; code bị chặn đến khi ký | Thực thi theo sóng G1/G2/G6 → G3/G4 → G5/G7/G8 trong cùng chương trình | CONF 1.0 Q12 + Stop hook yêu cầu thực thi 8 nhóm |
| C4 | Database-per-Tenant ở Tranche 3 | Đưa vào G2, triển khai ngay theo tier `SHARED/DEDICATED` | CONF 1.0 Q2/Q12; owner yêu cầu G2 đầy đủ |
| C5 | Plugin Data Gateway ở Tranche 2 | Đưa vào G3, tách module/service ngay | CONF 1.0 Q6/Q12 |
| C6 | Outbox/Kafka ở Tranche 2 | Đưa vào G4, triển khai ngay | CONF 1.0 Q7/Q12 |
| C7 | Shadow DOM/shared runtime ở Tranche 3 | Đưa vào G5, có feature flag và Light DOM fallback | CONF 1.0 Q1/Q12 |
| C8 | PDF/Playwright/OTel ở Tranche 3 | Đưa vào G7/G8 | CONF 1.0 Q8–Q11/Q12 |
| C9 | `openerp_platform` và `openerp_job` có `BYPASSRLS` | **Không role runtime nào có `BYPASSRLS`.** `openerp_app`, `openerp_platform`, `openerp_job`, `openerp_gateway`, `openerp_migrator` đều `NOBYPASSRLS`; quyền cross-tenant đi qua GUC tường minh hoặc bảng whitelist có grant tối thiểu | CONF 1.0 Q4: "không dùng BYPASSRLS trần"; platform/job phải có policy/GUC tường minh và được đặt tên |
| C10 | `ErrorCode` Core 93 hằng, SDK 91 hằng, lệch 2 hằng; DES-API 0.1 đề xuất `PLUGIN_ROUTE_*` trong enum | Core đã chuyển enum và có `TENANT_CONTEXT_*`, `PLUGIN_ROUTE_*`; TS generate từ Core; SDK còn class String, chuyển tại REFACTOR-1; `OFFICE_PDF_*`/`PLUGIN_RUNTIME_*` giữ là khóa i18n/host error TS, không thêm vào `ErrorCode` Java | AC-S19-22; parity Core–TS trước, SDK hoàn tất sau, tránh phá build plugin |
| C11 | Node `>=20` | `engines` theo Angular 22: `^22.22.3 || ^24.15.0 || >=26.0.0`; pin `.nvmrc` `24.15.0` (working tree hiện tại) | Q13 + `node_modules/@angular/core/package.json`; tránh lệch lockfile/CI |
| C12 | Playwright Desktop `>=1280px` | Desktop `1440x900`; Mobile `390x844` | G8 yêu cầu 1440; giữ Mobile 390x844 |
| C13 | `%test` chỉ có deployer/image-builder noop; mailer default `mock=false` | Thêm `%test.quarkus.mailer.mock=true`; giữ noop cho unit/integration; smoke deploy chạy ngoài `%test` | AC-S19-32; không gửi mail thật khi test |

### 0.2. Baseline kỹ thuật tại thời điểm lập

| Hạng mục | Trạng thái | Bằng chứng |
| :--- | :--- | :--- |
| Nhánh/commit | `develop`, `e6be3e9d`; working tree có thay đổi Sprint 19 chưa commit | Git status ngày 2026-12-06 |
| `src/backend/pom.xml` | Đã thêm `quarkus-kafka-client`, `quarkus-opentelemetry` | [pom.xml](../../../../src/backend/pom.xml) |
| `application.properties` | Đã có `quarkus.datasource.read.*`, `openerp.outbox.*`, `kafka.bootstrap.servers`, `quarkus.opentelemetry.*` | [application.properties](../../../../src/backend/src/main/resources/application.properties) |
| `TenantBaseEntity` | Đã có trong working tree (triển khai song song); có `allowsNullTenantId()` cho bảng T2 | `src/backend/src/main/java/com/vn9melody/openerp/core/persistence/TenantBaseEntity.java` |
| RLS Core | Đã có migration `V10.0.0__core_rls_tenant_isolation.sql` (function, role bootstrap, whitelist inline, generic policy, assert) | `src/backend/src/main/resources/db/migration/` |
| Tenant GUC | Core dùng `app.current_tenant_id`; plugin hiện có dùng `app.tenant_id`; hàm fallback cả hai | `TenantGucFilter`, `op_current_tenant()` |
| Plugin Data Gateway | Đã có `src/plugin-gateway`; package `com.vn9melody.openerp.gateway`; HTTP 8089, gRPC 9091 | pom.xml (path lịch sử: `src/plugin-gateway/pom.xml`, đã xóa trong Sprint 22) |
| Outbox/Kafka producer | Đã có migration `V10.1.0__event_outbox.sql` và module `modules/eventhub/outbox`; relay/email dispatcher đang hoàn thiện | `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/outbox/` |
| Read replica | Compose có `postgres-replica` dùng `docker/postgres/replica-entrypoint.sh` (streaming); cần kiểm chứng `pg_is_in_recovery()` | [docker-compose.yml](../../../../docker-compose.yml) |
| PgBouncer | Đã có compose profile `pgbouncer` và manifest K8s `pgbouncer-*` | `docker/pgbouncer/`, `deployments/k8s/base/` |
| Playwright | Đã có `e2e/` với `playwright.config.ts` (desktop 1440x900, mobile 390x844) | `e2e/playwright.config.ts` |
| CI | Chưa nối CI platform; có workflow mẫu `deployments/k8s/smoke/ci/sprint19-smoke.yml` | Repo root |
| K8s | Base có backend/web/ingress/pgbouncer; smoke manifest có trong `deployments/k8s/smoke/`; chưa có plugin-gateway deployment | [deployments/k8s/base](../../../../deployments/k8s/base/kustomization.yaml) |
| CLI/SDK publish | CLI đã bỏ `private` và có `publishConfig`; `packages/ui-sdk` đã có package `@open-erp/ui-sdk` | [tools/open-erp-cli/package.json](../../../../tools/open-erp-cli/package.json), `packages/ui-sdk/package.json` |
| Migration cao nhất | `V10.1.0`; dải `V10.0.x` cho G1/G2 và `V10.1.x` cho G4 | `src/backend/src/main/resources/db/migration/` |
| Working tree | Nhiều file code đã thay đổi song song trong phiên owner-directed; không reset/xóa khi code | Git status |

> Working tree thay đổi liên tục trong phiên owner-directed. Các mục ghi "đã có" là snapshot tại thời điểm lập; Developer phải kiểm tra file thực tế trước khi tạo mới, không tạo migration/module trùng.

### 0.2b. Đồng bộ với implementation đang chạy

Bảng dưới đây ghi các contract đã thấy trong working tree tại thời điểm lập. Nguyên tắc: **code đã chạy + test là nguồn thực tế**; nếu tài liệu chi tiết bên dưới khác, cập nhật tài liệu theo code, không tạo cơ chế song song.

| Hạng mục | Implementation đang có | Baseline điều chỉnh |
| :--- | :--- | :--- |
| G1 RLS | `V10.0.0__core_rls_tenant_isolation.sql`: function `op_current_tenant()`, role `openerp_app`, whitelist inline, generic ENABLE/FORCE, assert coverage | Dùng đúng migration này; không tạo `V10.0.2`/`V10.0.3` trùng. Bảng whitelist riêng chỉ là cải tiến sau |
| G1 GUC | `TenantGucFilter`/interceptor; GUC chính `app.current_tenant_id`, fallback `app.tenant_id` | Giữ |
| G2 DBT | `V10.0.1__tenant_database_registry.sql`: `id` PK, `tenant_id` UNIQUE/FK, `tier`, `jdbc_url`, `username_secret_ref`, `status` ACTIVE/PROVISIONING/DISABLED | Dùng đúng cột hiện có; không tạo bảng khác |
| G3 Gateway | `src/plugin-gateway`, package `com.vn9melody.openerp.gateway`; `PluginDataGatewayGrpcService`, `GatewayDataExecutor`, `GatewayDescriptorRegistry`; HTTP 8089/gRPC 9091 | Dùng đúng package/class; Core proxy `PluginDataGatewayClient` |
| G3 Core proxy | `openerp.plugin.data.gateway-url`; `openerp.plugin.data.gateway-fallback-enabled=false` mặc định; fallback local chỉ khi bật | Dùng đúng property; không tạo `openerp.plugin.gateway.mode` |
| G4 Outbox | `V10.1.0__event_outbox.sql`: status `PENDING/PUBLISHED/DLQ`, `trace_id`, `event_consumer_checkpoint`; `modules/eventhub/outbox` | Dùng đúng schema/status; không tạo bảng `outbox_event` khác |
| G4 Cache | Channel `openerp:cache-invalidate`; event type `cache.invalidate`; `CacheInvalidationService`/`CacheInvalidationChannel` | Dùng đúng channel/type |
| G6 ErrorCode | Core đã enum, TS generate từ Core; có `TENANT_CONTEXT_*`, `PLUGIN_ROUTE_*`; SDK còn class String (đang chuyển) | Core/TS parity theo code; SDK hoàn tất tại REFACTOR-1 |
| G6 ListState | `path-list-state.ts` đã có `ListState`, `parseListState`, `buildListStateCommands`, `buildListStateQuery` | Dùng đúng hàm hiện có |
| G6 Route payload | `src/frontend/shared/plugin-host/plugin-route.ts` có `PluginRouteChangeV1/V2`, `PluginRouteChangePayload`, `replaceQuery` | Dùng đúng type; không tạo type `PluginRouteChange` mới |
| G6 Node | `.nvmrc` `24.15.0`; engines `^22.22.3 || ^24.15.0 || >=26.0.0` | Pin 24.15.0 theo working tree |
| G6 UI SDK | `packages/ui-sdk` (`@open-erp/ui-sdk` 0.1.0, `ngc` build, `publishConfig` registry nội bộ) | Dùng đúng package hiện có |
| G7 Office | `pdf-engine-adapters.ts`, `pdf-engine-factory.ts`, `pdf-engine-http.ts`, `office-runtime-config.ts`; giới hạn cấu hình | Dùng đúng adapter hiện có; `OFFICE_FILE_TOO_LARGE` là `OfficeErrorCode` plugin, không thêm vào Core `ErrorCode` |
| G8 E2E | `e2e/playwright.config.ts`, `e2e/tests/*.e2e.ts`, harness 1440x900/390x844 | Dùng đúng thư mục/config; không tạo Playwright thứ hai |

### 0.3. Nguyên tắc bất biến

1. Tenant context chỉ lấy từ token/phiên đã xác thực; không tin `tenant_id` client gửi.
2. Mọi truy vấn/mutation/cache/message tenant-scoped phải có tenant context; thiếu context phải fail-closed (0 dòng hoặc 4xx), không fallback truy vấn không lọc.
3. Không đưa nghiệp vụ chuyên biệt vào Core; giao tiếp liên plugin chỉ qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy.
4. Migration có backup/rollback; thay đổi lớn chạy ngoài giờ cao điểm hoặc theo runbook.
5. Backend test trên PostgreSQL/Redis thật; cấm H2/in-memory. Frontend không viết `.spec.ts`; QA dùng browser dual-mode.
6. UI 100% i18n, Zero-Emoji, route-driven state, stable `#id`, table sticky header/footer, context menu đầy đủ.
7. Không tuyên bố PASS/Approved/Done khi chưa có bằng chứng chạy thật và reviewer/QA tương ứng.

## 1. Thứ tự thực thi, dependency và gate nội bộ

### 1.1. Sóng thực thi

| Sóng | Nhóm | Điều kiện vào | Đầu ra bắt buộc | Gate nội bộ |
| :--- | :--- | :--- | :--- | :--- |
| W0 | Chuẩn bị | Baseline này + CONF 1.0 | Role/whitelist runbook, module skeleton, backup plan | PM xác nhận write scope |
| W1 | G1 + G6a | W0 | RLS/GUC/TenantBaseEntity; ErrorCode enum, ListState, route-change payload, stable ID API, Node | Migration chạy trên PostgreSQL thật; backend test G1; build Web/Mobile |
| W2 | G2 + G6b | G1 migration/role xong | Read/write datasource, PgBouncer, replica, DBT registry; publish CLI/UI SDK | Test read/write/replica; `npm pack`/Verdaccio local |
| W3 | G3 | G1/G2 xong; gateway module build được | Gateway service, Core proxy, compose/K8s | Build/health/gRPC; 2 replica; contract cũ |
| W4 | G4 | G3 xong (cache event từ Gateway); Kafka thật | `event_outbox`, relay, DLQ, after-commit OTP/email, cache invalidation SDK | Rollback/commit test; 2 tenant cache; Kafka retry |
| W5 | G5 + G7 | G6 route-change/stable ID xong | Shared runtime + Shadow DOM + 2 plugin mẫu; PDF worker/encrypted/large file | Build 2 plugin; browser Desktop/Mobile; PDF benchmark |
| W6 | G8 | G5/G7 xong; `#id` đủ | Playwright dual-mode, smoke K8s/OCI, OTel | Chạy được hoặc ghi BLOCKED có bằng chứng |

### 1.2. Đồ thị phụ thuộc

```text
W0 baseline
  |
  +--> G1 (RLS/GUC/TenantBaseEntity) --+--> G2 (read/write/PgBouncer/DBT) --+
  |                                     |                                   |
  +--> G6a (ErrorCode/ListState/route-change/#id/Node) --------------------+--> G3 (Gateway)
                                                                              |
                                                                              +--> G4 (Outbox/Kafka/cache)
                                                                              |
                                                                              +--> G5 (Shared runtime/Shadow DOM)
                                                                              +--> G7 (PDF worker/encrypted/large)
                                                                              +--> G8 (Playwright/K8s/OTel)
```

- G1 phải xong trước G2/G3/G4 vì mọi truy vấn phải có GUC/RLS.
- G2 phải xong trước G3 vì Gateway dùng tenant GUC, role `openerp_gateway`, read/write datasource và DBT registry.
- G3 phải xong trước G4 phần cache invalidation "từ Gateway"; outbox schema/relay có thể làm song song sau G1 nhưng tích hợp sau G3.
- G6a phải xong trước G5 (route-change/stable ID) và G8 (selector `#id`).
- G7 độc lập với G3/G4, có thể chạy song song G5 nếu nhân lực cho phép.
- G8 chạy cuối để phủ luồng E2E đầy đủ; nếu thiếu hạ tầng, ghi BLOCKED, không tuyên bố đạt.

### 1.3. Điều kiện dừng khẩn cấp

- Migration RLS làm hỏng đăng nhập hoặc trả 0 dòng diện rộng: dừng rollout, `ALTER TABLE <table_name> DISABLE ROW LEVEL SECURITY` theo bảng, khôi phục whitelist, điều tra trước khi bật lại.
- Gateway remote lỗi: Core proxy trả `PLUGIN_DATA_GATEWAY_UNAVAILABLE`, không fallback local; rollback image Core cũ hoặc bật `mode=local` trong cửa sổ chuyển tiếp.
- Outbox backlog/DLQ vượt ngưỡng: tắt relay, giữ ghi outbox, xử lý thủ công theo runbook.
- Shadow DOM lỗi style/a11y: đặt `isolation=light` theo plugin, không đổi route/dữ liệu.
- PDF worker lỗi: fallback main-thread, giữ giới hạn cấu hình hiện tại.

## 2. G1 — RLS, `TenantBaseEntity` và tenant GUC theo transaction

### 2.1. Contract GUC

| Hạng mục | Contract baseline | Ghi chú |
| :--- | :--- | :--- |
| GUC chính | `app.current_tenant_id` | Giá trị UUID dạng text; đặt trong transaction hiện tại |
| GUC tương thích | `app.tenant_id` | Vẫn set song song để `PluginDataExecutor` và policy `document-template` hiện có không gãy |
| Cách đặt | `SELECT set_config('app.current_tenant_id', :tenantId, true), set_config('app.tenant_id', :tenantId, true)` | `true` = transaction-local; cấm `SET` session-level |
| Thời điểm | Trước truy vấn tenant đầu tiên, trên cùng connection với truy vấn | Nếu dùng read datasource, đặt trên connection của read trong transaction |
| Sau commit/rollback | GUC tự hết hiệu lực; connection trả pool không còn tenant | Test connection reuse bắt buộc |
| Thiếu GUC | Policy trả 0 dòng; API chặn trước truy vấn bằng 4xx | Fail-closed, không fallback |

### 2.2. Hàm `op_current_tenant()`

```sql
CREATE OR REPLACE FUNCTION public.op_current_tenant()
RETURNS uuid
LANGUAGE plpgsql
STABLE
PARALLEL SAFE
AS $$
DECLARE
    raw text := current_setting('app.current_tenant_id', true);
BEGIN
    IF raw IS NULL OR raw = '' THEN
        raw := current_setting('app.tenant_id', true);
    END IF;
    IF raw IS NULL OR raw = '' THEN
        RETURN NULL;
    END IF;
    RETURN raw::uuid;
EXCEPTION WHEN invalid_text_representation THEN
    RETURN NULL;
END;
$$;
```

- Không `SECURITY DEFINER`; không đọc bảng; trả `NULL` khi thiếu/sai để policy so sánh với `NULL` cho 0 dòng.
- `STABLE` để PostgreSQL tối ưu trong transaction; hiệu năng phải đo trước/sau, không đặt ngưỡng số khi chưa có baseline.
- Mọi policy dùng `public.op_current_tenant()`, không đọc trực tiếp `current_setting` rải rác.

### 2.3. Role và quyền

| Role | Thuộc tính | Dùng cho | Quyền RLS | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| `openerp_app` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Runtime HTTP/gRPC Core | Không bypass, không owner | Datasource `write`/`read` mặc định |
| `openerp_migrator` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Flyway/DDL/backfill | Không bypass | Owner object hoặc được grant DDL; không dùng runtime |
| `openerp_job` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Job có tên: event hub relay, outbox relay, lifecycle | Không bypass | Job phải set GUC theo từng tenant hoặc chỉ chạm bảng whitelist có grant tối thiểu |
| `openerp_platform` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | `/api/v1/platform/**` sau xác thực platform token | Không bypass | Thao tác dữ liệu tenant phải set GUC đúng tenant đích và ghi audit |
| `openerp_gateway` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Plugin Data Gateway | Không bypass | GUC lấy từ service token; grant trên schema tenant và bảng registry/idempotency |
| `openerp` | Superuser dev / owner bootstrap | Dev, migration bootstrap | Owner | Không dùng cho HTTP production |

- **Không role runtime nào có `BYPASSRLS`.** Bảng cross-tenant phục vụ job/relay nằm trong whitelist và chỉ role tương ứng có grant; không dùng bypass làm lối tắt.
- `openerp_platform` không có quyền đọc chéo mặc định: platform request phải chỉ định tenant đích trong path/body đã xác thực; filter set GUC tenant đích; audit mọi truy cập.
- Cấp quyền tối thiểu: `USAGE` schema, `SELECT/INSERT/UPDATE/DELETE` bảng theo allowlist, `USAGE/SELECT` sequence; `ALTER DEFAULT PRIVILEGES` cho object tạo sau.
- Không grant `TRUNCATE`, `REFERENCES`, `TRIGGER` nếu không cần; không grant `SET ROLE` ngoài role được thiết kế.

### 2.4. Filter/interceptor wrap transaction

**Quyết định baseline:** dùng filter resolve tenant + interceptor mở transaction và set GUC, không dùng `SET` session-level.

| Thành phần | Trách nhiệm | Điểm nối |
| :--- | :--- | :--- |
| `TenantRequestContext` | Request-scoped holder: `tenantId`, `userId`, `platformToken` | CDI `@RequestScoped` |
| `TenantGucFilter` | Verify JWT qua `AccessTokenVerifier`; resolve `tenant_id`; whitelist `TenantRequestPolicy` (auth/platform/public/health/internal); thiếu tenant trả 401/403 `TENANT_CONTEXT_REQUIRED`; platform token gọi endpoint tenant trả 403 | JAX-RS `ContainerRequestFilter`, `@Priority(Priorities.AUTHENTICATION + 10)` |
| `TenantGucInterceptor` + `@TenantGucBound` | Với resource/method gắn annotation: gọi `TenantGucTransaction.execute`, set GUC trước khi resource chạy | CDI `@Interceptor`, đăng ký qua `TenantGucCdiExtension` |
| `TenantGucTransaction` | `@Transactional` mở JTA transaction; `set_config('app.current_tenant_id', ?, true)` + `set_config('app.tenant_id', ?, true)`; tùy chọn `SET LOCAL ROLE openerp_app` khi session được phép | Cùng thread với resource blocking; reactive endpoint tự set GUC trong transaction của nó |
| `TenantGucSupport` | Helper JDBC: `applyTenant`, `applyRuntimeRoleIfAvailable`, `currentTenant`; cấm `SET` session-level | Dùng bởi transaction/filter/test |
| `ReadQueryExecutor` | Với read datasource: set GUC trên connection read trước query | Xem G2 |

- `TenantGucFilter` **không** tự chạy truy vấn tenant; chỉ resolve/chặn.
- Endpoint `/api/v1/internal/**` không tự động bỏ qua tenant: nếu chạm dữ liệu tenant, service nội bộ phải set GUC tenant đích và kiểm tra service identity; không dùng whitelist làm lối tắt đọc chéo.
- Mọi resource tenant-scoped phải gắn `@TenantGucBound` hoặc gọi service đã gắn; reactive endpoint phải tự set GUC trong transaction.
- Spike bắt buộc tại TASK-555: chứng minh `set_config` nằm đúng transaction/connection, không rò sau commit/rollback, tương thích PgBouncer transaction pooling.
- Không dùng `@Transactional(readOnly=true)` làm tín hiệu đặt GUC hay định tuyến datasource.

### 2.5. RLS generic cho bảng có `tenant_id` và whitelist

**Whitelist inline trong `V10.0.0__core_rls_tenant_isolation.sql`** (implementation hiện tại; không dùng bảng whitelist riêng):

- Loại trừ khỏi vòng RLS: `tenants`, `users`, `user_tenants`, `plugin_catalog`, `plugin_versions`, `plugin_ui_slots`, `tenant_plugins`, `plugin_credentials`, `plugin_operation_logs`, `plugin_events`, `plugin_event_deliveries`, `plugin_public_sessions`, `tenant_database_registry`, `flyway_schema_history`; pattern `platform_audit_logs%`, `plg_%`.
- `user_tenants` có `tenant_id` nhưng đang loại trừ; cần review bảo mật: nếu không bật RLS, phải chứng minh mọi truy vấn `user_tenants` đều lọc tenant; nếu bật, phải có policy và test đăng nhập/tenant switch.
- `tenant_plugins` loại trừ vì platform quản lý cài đặt; nếu bật RLS sau phải set GUC platform và có test.
- `tenant_database_registry` loại trừ vì platform-global; `event_outbox` tạo ở `V10.1.0` sau `V10.0.0`, không nằm trong vòng RLS; chỉ role relay/admin có grant tối thiểu.
- `plugin_data_idempotency` có `tenant_id`, không loại trừ → RLS; Gateway set GUC trước khi đọc/ghi.
- `roles` có `tenant_id` nullable: policy đọc cho phép `tenant_id = GUC OR tenant_id IS NULL`; policy ghi chỉ `tenant_id = GUC`.
- `role_permissions` không có `tenant_id`: cần policy `EXISTS` qua `roles` hoặc whitelist có lý do; test coverage phải chứng minh không lộ dữ liệu.
- Migration hiện tại gộp function + role bootstrap + whitelist + generic `ENABLE`/`FORCE` + assert coverage trong một file. Nếu muốn tách nhỏ cho bảng lớn, dùng runbook ngoài Flyway; không tạo migration trùng.
- Policy T1: `USING (tenant_id = op_current_tenant()) WITH CHECK (tenant_id = op_current_tenant())`. Policy T2: `SELECT` cho phép `tenant_id IS NULL`; `FOR ALL` chỉ tenant hiện tại.
- Tên policy dài được rút gọn bằng hash; `DROP POLICY IF EXISTS` trước `CREATE` để migration idempotent.
- Assert coverage: mọi bảng `public` có `tenant_id` phải `relrowsecurity=true` hoặc nằm trong danh sách loại trừ; `openerp_app` phải `rolsuper=false`, `rolbypassrls=false`.

### 2.6. `TenantBaseEntity` và test kiến trúc

```java
package com.vn9melody.openerp.core.persistence;

@MappedSuperclass
public abstract class TenantBaseEntity extends PanacheEntityBase {
    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @PrePersist
    void requireTenantId() {
        if (tenantId == null && !allowsNullTenantId()) {
            throw new IllegalStateException(
                "tenant_id is required for tenant-scoped entity " + getClass().getSimpleName());
        }
    }

    /** T2 tables (e.g. role templates) override to allow tenant_id IS NULL. */
    protected boolean allowsNullTenantId() {
        return false;
    }
}
```

- Entity T1/T2 kế thừa `TenantBaseEntity`; entity T4/T5 không kế thừa; entity plugin schema riêng không áp dụng.
- `tenantId` do service gán từ `TenantRequestContext`, không lấy từ request body/query.
- Test kiến trúc `TenantIsolationArchitectureTest`:
  - Quét source Java `@Entity` + bảng; đối chiếu manifest `src/backend/src/test/resources/tenant-isolation/entity-classification.yaml` (T1/T2/T4/T5).
  - T1/T2 thiếu `TenantBaseEntity`/`tenantId` → fail; T4/T5 kế thừa → fail.
  - Quét migration mới `CREATE TABLE` không có `tenant_id` và không nằm trong danh sách loại trừ có review → fail.
  - Bảng được thêm vào danh sách loại trừ mà không có lý do/người review trong migration → fail review.
- Không dùng Hibernate `@Filter` trong baseline; RLS là lớp thực thi.

### 2.7. Migration thứ tự

| Thứ tự | File | Nội dung | Chạy bởi |
| :--- | :--- | :--- | :--- |
| 0 | `deployments/sql/001_tenant_rls_roles.sql` (runbook) | Role/credential production: `openerp_app`, `openerp_migrator`, `openerp_job`, `openerp_platform`, `openerp_gateway`; không chứa mật khẩu thật | DBA/DevOps |
| 1 | `V10.0.0__core_rls_tenant_isolation.sql` | `op_current_tenant()`, role bootstrap, whitelist inline, generic `ENABLE`/`FORCE`, assert coverage | Flyway/migrator |
| 2 | `V10.0.1__tenant_database_registry.sql` | Registry DBT `SHARED/DEDICATED` + index | Flyway/migrator |
| 3 | `V10.1.0__event_outbox.sql` | `event_outbox` + `event_consumer_checkpoint` + index | Flyway/migrator |

- Backfill cột `tenant_id` cho bảng lớn (nếu audit phát hiện) chạy bằng runbook ngoài Flyway: add cột nullable → backfill theo lô → `VALIDATE` → `SET NOT NULL`; không tạo migration trùng với `V10.0.0`.
- Trước migration: backup `pg_dump` schema `public` hoặc snapshot; ghi số dòng trước/sau.
- Rollback: `DISABLE ROW LEVEL SECURITY` + `DROP POLICY` theo bảng; `DROP COLUMN`/constraint; restore backup nếu cần. Không tắt RLS production khi chưa có quyết định PM/Architect.
- Với bảng đã `FORCE`, migration backfill tạm `NO FORCE` trong transaction rồi bật lại; ghi rõ trong migration.

### 2.8. Test cross-tenant bắt buộc

| ID | Kịch bản | Kỳ vọng | Môi trường |
| :--- | :--- | :--- | :--- |
| G1-T01 | Query bảng T1 không set GUC | 0 dòng, không lỗi | PostgreSQL thật, role `openerp_app` |
| G1-T02 | Set GUC A, query T1 | Chỉ dòng tenant A | Như trên |
| G1-T03 | Set GUC A, `INSERT tenant_id=B` | Bị `WITH CHECK` từ chối | Như trên |
| G1-T04 | Set GUC A, `UPDATE/DELETE` dòng B | 0 dòng | Như trên |
| G1-T05 | 2 request liên tiếp cùng connection, tenant A rồi B | Không rò dữ liệu/GUC | Pool thật |
| G1-T06 | Sau commit/rollback đọc GUC | Rỗng | PostgreSQL thật |
| G1-T07 | Endpoint tenant thiếu tenant | 403 `TENANT_CONTEXT_REQUIRED`; không chạy truy vấn | JUnit + RestAssured |
| G1-T08 | Tenant sai định dạng | 400 `TENANT_CONTEXT_INVALID` | JUnit + RestAssured |
| G1-T09 | Platform token gọi endpoint tenant | 403; không resolve tenant context | JUnit + RestAssured |
| G1-T10 | `openerp_app` kiểm `rolsuper/rolbypassrls` | `false/false` | DB |
| G1-T11 | PgBouncer 2 transaction, 2 tenant | Không rò GUC; không lỗi prepared statement | PgBouncer thật |
| G1-T12 | Read datasource + GUC | Chỉ dữ liệu tenant, không 0 dòng oan | Replica profile |
| G1-T13 | Architecture test entity/migration thiếu `tenant_id` | Build fail | CI |
| G1-T14 | Rollback disable RLS + drop policy | App chạy lại; dữ liệu nguyên | Staging |

- Test RLS **không** chạy bằng superuser; assert `current_user='openerp_app'`.
- Test data: 2 tenant A/B, mỗi tenant có user/role/branch/department; seed bằng migration test hoặc SQL fixture, không dùng H2.

### 2.9. Lỗi, rỗng, quyền và rollback G1

| Tình huống | Hành vi | Mã/i18n |
| :--- | :--- | :--- |
| Thiếu tenant context | 403 trước truy vấn | `TENANT_CONTEXT_REQUIRED` |
| Tenant claim sai định dạng | 400 trước truy vấn | `TENANT_CONTEXT_INVALID` |
| GUC thiếu do wiring | 0 dòng; metric `openerp.tenant_guc_missing_total`; alert | Log nội bộ, không lộ query |
| Cross-tenant đọc | 403/404, không tiết lộ tồn tại | `FORBIDDEN`/`NOT_FOUND` |
| Cross-tenant ghi | Từ chối DB + API | `FORBIDDEN` |
| Platform đọc tenant | Chỉ khi set GUC tenant đích + audit | Audit log |
| Rollback | Disable RLS theo bảng, giữ cột/index | Runbook |

## 3. G2 — Read/Write datasource, PgBouncer và Database-per-Tenant

### 3.1. Datasource contract

| Thành phần | Contract | Ghi chú |
| :--- | :--- | :--- |
| `write` (mặc định) | `quarkus.datasource.*` trỏ primary; role `openerp_app` | Mọi mutation, auth/RBAC, security context, idempotency, đọc cần dữ liệu mới |
| `read` | `quarkus.datasource.read.*` trỏ replica; role `openerp_app`; pool `max-size=8`, `min-size=0` | Chỉ endpoint được chỉ định; local default trỏ primary để app boot |
| `migrator` | Datasource riêng cho Flyway, role `openerp_migrator` | Production chạy K8s Job trước rollout; dev/test có thể dùng owner |
| Bật/tắt read | `openerp.datasource.read.enabled` (mặc định `false` ở dev, `true` ở staging/prod khi có replica) | Tắt = mọi query về write |
| RYW TTL | `openerp.datasource.read-your-writes-ttl-seconds=2` | Cửa sổ read-your-writes |
| Lag threshold | `openerp.datasource.replica-lag-threshold-seconds=5` | Vượt ngưỡng → fallback write |
| DBT bật/tắt | `openerp.datasource.dedicated.enabled=false` | `true` mới route tenant `DEDICATED`; mặc định SHARED |
| JDBC | `prepareThreshold=0` trong URL/pool | Tương thích PgBouncer transaction pooling |

- `application.properties` hiện có scaffold read datasource; Developer chỉnh username/password sang `openerp_app`, URL qua env, không hardcode.
- Không dùng `@Transactional(readOnly=true)` làm tín hiệu định tuyến; định tuyến tường minh qua `ReadQueryExecutor`.
- Auth/RBAC/permission/security context/idempotency **luôn** dùng `write`.

### 3.2. `ReadQueryExecutor` và read-your-writes

```java
public interface ReadQueryExecutor {
    <T> List<T> query(String sql, Map<String, Object> params, RowMapper<T> mapper);
    <T> Optional<T> queryOne(String sql, Map<String, Object> params, RowMapper<T> mapper);
    long count(String sql, Map<String, Object> params);
}
```

- Implementation inject `@DataSource("read") AgroalDataSource` (hoặc `DataSource` qualifier), mở connection, set GUC `app.current_tenant_id` + `app.tenant_id`, chạy query, đóng connection.
- `ReadWriteRoutingService` quyết định read/write theo `WriteTracker` (L1), Redis key `op:ryw:{tenantId}:{userId}` (L2), lag guard (L3), header `X-Consistency: strong`. Bất kỳ điều kiện xấu → dùng `write`.
- `WriteTracker` request-scoped: mutation service gọi `markWrite()` sau khi ghi thành công hoặc trước khi trả response.
- Header `X-Consistency: strong` chỉ siết lên `write`, không nới lỏng.
- Redis lỗi khi kiểm tra RYW → dùng `write` (an toàn), ghi metric `openerp.read_fallback_total{reason=redis}`.
- Endpoint read được chỉ định trong baseline: `PlatformTenantResource` danh sách tenant, `PlatformAuditResource` danh sách audit, `PlatformPluginResource` danh sách plugin, các danh sách phân trang không tham gia quyết định quyền. Danh sách cuối cùng chốt tại TASK-557 và ghi trong TR.
- Không đưa vào read: `SecurityContextService`, permission check, idempotency, plugin data gateway, bất kỳ truy vấn nào dùng để quyết định ghi.

### 3.3. Health check read/write

- `ReadReplicaHealthCheck` (`/q/health/read`): kiểm tra `pg_is_in_recovery()` trên read datasource; đọc lag từ `pg_last_wal_replay_lsn()`/`pg_last_wal_receive_lsn()` hoặc `pg_stat_replication` nếu có; trả `UP/DOWN` + `lag_seconds`.
- Readiness của app **không** phụ thuộc replica; replica lỗi → app vẫn phục vụ bằng primary và báo `degraded`.
- Health write (`/q/health/ready`) kiểm tra primary + Redis; Kafka/OTel là optional.

### 3.4. PgBouncer transaction pooling

| Tham số | Giá trị baseline | Ghi chú |
| :--- | :--- | :--- |
| `pool_mode` | `transaction` | Không giữ session state |
| `max_client_conn` | 500 khởi điểm | Đo và chỉnh |
| `default_pool_size` | 20 khởi điểm | Không vượt `max_connections` PostgreSQL |
| `min_pool_size` | 5 | Giữ kết nối ấm |
| `reserve_pool_size` | 5 | Burst ngắn |
| `server_reset_query` | rỗng | Không dùng reset query |
| `server_reset_query_always` | `0` | Tránh `DISCARD ALL` phá transaction pooling |
| `ignore_startup_parameters` | `extra_float_digits` | Theo driver thực tế |
| `auth_type` | `scram-sha-256` | Không `trust` ngoài local |
| JDBC `prepareThreshold` | `0` | Tránh prepared statement session-scoped |

- Compose service `pgbouncer` profile `pgbouncer`: image pin `edoburu/pgbouncer:v1.23.1-p2`; mount `docker/pgbouncer/pgbouncer.ini` và `docker/pgbouncer/userlist.txt`; health check `SHOW VERSION`.
- K8s: `pgbouncer-write` và `pgbouncer-read` Deployment/Service; secret credential; probe; resource limit.
- Không dùng `SET` session-level, advisory lock session-scoped, `LISTEN`; `search_path` plugin vẫn đặt trong transaction.
- Smoke bắt buộc: 2 transaction liên tiếp, 2 tenant, qua PgBouncer; không lỗi prepared statement, không rò GUC.

### 3.5. Read replica thật trong Docker Compose

Implementation hiện tại đã có entrypoint streaming; baseline yêu cầu kiểm chứng và giữ cấu hình:

- Primary: `wal_level=replica`, `max_wal_senders`, `hot_standby=on`; init SQL `docker/postgres/init/04-create-replication-role.sql` tạo role replication (dev only).
- Replica: `docker/postgres/replica-entrypoint.sh` chạy `pg_basebackup -h postgres-primary -U replicator -D "$PGDATA" -Fp -Xs -P -R` trước khi start PostgreSQL; volume riêng; health check `pg_is_in_recovery()`.
- `QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://postgres-replica:5432/openerp_dev`.
- Nếu môi trường không thể chạy replica, AC-S19-05 phải ghi BLOCKED, không tuyên bố đạt bằng cách trỏ read về primary.

### 3.6. Database-per-Tenant (DBT)

**Bảng registry** `public.tenant_database_registry` (T4, platform-global, không RLS tenant):

| Cột | Kiểu | Ràng buộc | Ghi chú |
| :--- | :--- | :--- | :--- |
| `id` | UUID | PK | Không có default trong migration; seed/import phải cấp |
| `tenant_id` | UUID | `NOT NULL`, FK `tenants(id)` `ON DELETE CASCADE`, `UNIQUE` | Một dòng mỗi tenant |
| `tier` | VARCHAR(16) | `CHECK (tier IN ('SHARED','DEDICATED'))`, default `SHARED` | Mặc định `SHARED` |
| `jdbc_url` | TEXT | NULL cho `SHARED`; `DEDICATED` bắt buộc | Không chứa password |
| `username_secret_ref` | VARCHAR(255) | NULL cho `SHARED`; `DEDICATED` bắt buộc | Tham chiếu secret manager, không lưu plaintext |
| `status` | VARCHAR(16) | `CHECK (status IN ('ACTIVE','PROVISIONING','DISABLED'))`, default `ACTIVE` | Rollout/health |
| `created_at`/`updated_at` | TIMESTAMPTZ | NOT NULL default `now()` | Audit |

- `TenantTier` enum Java `SHARED/DEDICATED` (không cần TS).
- `TenantDatasourceResolver.resolve(tenantId)`:
  - `SHARED` → datasource write/read mặc định.
  - `DEDICATED` → `DedicatedTenantDatasourceFactory` tạo/lấy `AgroalDataSource` theo `jdbc_url` + `username_secret_ref`, cache theo tenant; health riêng; migration riêng.
  - Không tạo datasource mới cho mỗi request; cache có eviction và đóng pool khi tenant `DISABLED`.
- `TenantDatasourceRouter` được dùng bởi service/repository cần tenant datasource; mọi query vẫn set GUC dù DB riêng (phòng lỗi cấu hình).
- Provisioning runbook:
  1. Tạo database + role riêng, cấp credential qua secret manager.
  2. Insert registry `PROVISIONING`.
  3. Chạy Flyway trên DB riêng bằng `openerp_migrator`.
  4. Health check + smoke read/write.
  5. Chuyển `ACTIVE`; cutover tenant theo runbook; audit.
- Rollback: chuyển tenant về `SHARED` theo runbook có di trú dữ liệu; không xóa DB ngay; giữ backup.
- Migration `V10.0.1__tenant_database_registry.sql` tạo bảng; seed `SHARED` cho tenant hiện có bằng `INSERT INTO tenant_database_registry (id, tenant_id, tier, status) SELECT gen_random_uuid(), id, 'SHARED', 'ACTIVE' FROM tenants ON CONFLICT (tenant_id) DO NOTHING`.

### 3.7. Test G2

| ID | Kịch bản | Kỳ vọng | Môi trường |
| :--- | :--- | :--- | :--- |
| G2-T01 | Ghi qua write, đọc qua read profile replica | Dữ liệu mới thấy từ replica | PostgreSQL primary + replica thật |
| G2-T02 | Ghi rồi đọc ngay cùng request | `WriteTracker` buộc write; không dữ liệu cũ | PostgreSQL + Redis |
| G2-T03 | Request mới sau ghi trong TTL RYW | Redis key khiến read dùng write | PostgreSQL + Redis |
| G2-T04 | Replica lag vượt ngưỡng | Fallback write; metric tăng | Replica profile |
| G2-T05 | Auth/RBAC endpoint | Luôn write | PostgreSQL |
| G2-T06 | PgBouncer 2 transaction/2 tenant | Không rò GUC; không lỗi prepare | PgBouncer + PostgreSQL |
| G2-T07 | Dedicated tenant mẫu | Registry/router trỏ DB riêng; read/write đúng; health riêng | PostgreSQL + DB riêng |
| G2-T08 | Tenant DEDICATED rollback về SHARED | Dữ liệu di trú/backup; app chạy | Staging |
| G2-T09 | Read datasource + RLS | Không 0 dòng oan; chỉ tenant hiện tại | Replica |

### 3.8. Lỗi/rỗng/quyền/rollback G2

| Tình huống | Hành vi | Mã/metric |
| :--- | :--- | :--- |
| Replica lỗi | Read fallback write; app `degraded` | `openerp.read_fallback_total{reason=down}` |
| Lag cao | Read fallback write | `openerp.read_replica_lag_seconds` |
| Redis lỗi khi RYW | Dùng write | `openerp.read_fallback_total{reason=redis}` |
| PgBouncer lỗi | App fail-fast; đổi URL trực tiếp primary | Runbook rollback |
| Dedicated DB lỗi/disabled | 403/503 theo resolver hiện có (`TenantDatasourceResolver`); không fallback SHARED tự động nếu dedicated bật | Metric/alert |
| Tenant SUSPENDED | 403/423 theo trạng thái tenant hiện có | Giữ mã hiện hữu |
| Rollback read | `openerp.datasource.read.enabled=false`; route read → write | Không cần migration |
| Rollback DBT | Chuyển tier về `SHARED` theo runbook; giữ backup | Audit |

## 4. G3 — Plugin Data Gateway độc lập

### 4.1. Ranh giới module

| Hạng mục | Contract |
| :--- | :--- |
| Module mới | `src/plugin-gateway/` (Maven Quarkus app, Java 21) |
| Package | `com.vn9melody.openerp.gateway` (grpc/data/identity/cache) |
| Artifact | `openerp-plugin-gateway` |
| Port | HTTP health `8089` (hoặc `8080` trong container), gRPC `9091` (hoặc `9090` trong container) |
| Phụ thuộc | `plugins/sdk` proto/generated stubs; PostgreSQL driver; Redis client; Micrometer/health; mTLS |
| Không phụ thuộc | Không import class Core `modules/iam`, `modules/platform`, `modules/plugin/service`; không dùng EntityManager Core |
| Dữ liệu | DB Core (cùng cluster) với role `openerp_gateway`; schema tenant `tenant_<tenant8>_<plugin>`; bảng `tenant_plugins`, `plugin_catalog`, `plugin_versions`, `plugin_data_idempotency` |

- Các lớp Gateway hiện có: `PluginDataGatewayGrpcService`, `GatewayDataExecutor`, `GatewayDescriptorRegistry`, `PluginQueryCompiler`, `PluginServiceIdentityResolver`, `PluginServiceIdentity`, `PluginManifest`, `PluginQueryDescriptor`, `PluginDataException`, `PluginDataMetadataInterceptor`, `PluginMtlsInterceptor`, `CacheInvalidationPublisher`.
- `GatewayDescriptorRegistry` dùng JDBC (không Panache Core) để đọc `plugin_catalog`, `plugin_versions`, `tenant_plugins`; tính schema `tenant_<tenant8>_<plugin>`; không import entity Core.
- `TenantDatasourceService` bổ sung grant cho `openerp_gateway`: `USAGE` schema tenant, `SELECT/INSERT/UPDATE/DELETE` trên bảng plugin, `SELECT` catalog/version, DML `plugin_data_idempotency`; schema hiện có cấp qua migration/runbook, schema mới cấp ngay khi tạo.
- Core giữ `PluginDataGrpcService` làm **compatibility proxy** cùng proto, chuyển tiếp sang Gateway; không còn thực thi SQL plugin trong Core sau cutover.
- Trong giai đoạn chuyển tiếp, Core có thể giữ implementation cũ dưới package `modules.plugin.data.local` và cờ `openerp.plugin.data.mode=proxy|local`; `local` chỉ dùng rollback ngắn hạn, ghi deprecated, không thêm tính năng.

### 4.2. Contract gRPC giữ nguyên

- `PluginDataService` giữ nguyên service name, method `Ping`, `Execute`, `ExecuteBatch`, field number và kiểu message. Không thêm required field; nếu thêm field mới phải optional và tương thích.
- `Ping` trả `service=openerp-plugin-data`, `version` lấy từ build.
- Lỗi gRPC giữ `x-error-code` metadata; mã hiện có giữ nguyên; mã mới `PLUGIN_DATA_GATEWAY_UNAVAILABLE` khi proxy không kết nối được Gateway.
- Idempotency: bảng `plugin_data_idempotency` (public) giữ nguyên khóa `(plugin_key, tenant_id, idem_key)`; Gateway set GUC tenant trước khi đọc/ghi bảng này.
- Tenant: lấy từ service token (`x-service-token`/JWT claim), từ chối `tenant_id` trong params/query; descriptor allowlist; cross-plugin chỉ READ; WRITE cross-plugin bị chặn.
- mTLS: Gateway yêu cầu client cert như Core hiện tại; cấu hình `QUARKUS_GRPC_SERVER_SSL_*` giữ nguyên; service token scoped, thời hạn theo config.
- 4 khuôn mẫu response áp dụng cho REST Core, không áp dụng cho gRPC; gRPC giữ envelope hiện có.

### 4.3. Core compatibility proxy

| Thành phần | Contract |
| :--- | :--- |
| `PluginDataGrpcService` (Core) | Cùng `@GrpcService`, cùng proto; `execute`/`executeBatch` gọi `PluginDataGatewayClient` |
| `PluginDataGatewayClient` | gRPC stub tới `openerp.plugin.data.gateway-url`, deadline `openerp.plugin.data.gateway-deadline-ms` (mặc định 5000); mTLS `gateway-tls-ca/cert/key`; service token |
| Bật/tắt proxy | URL rỗng = dùng executor local (rollback một bước); URL có giá trị = proxy sang Gateway |
| `openerp.plugin.data.gateway-fallback-enabled` | Mặc định `false`: Gateway lỗi trả `PLUGIN_DATA_GATEWAY_UNAVAILABLE`, không tự chạy local; bật `true` chỉ trong cửa sổ rollback có kiểm soát |
| `openerp.plugin.data.gateway-url` | `http://plugin-gateway:9091` (dev compose/K8s); không hardcode |
| Lỗi Gateway | `PLUGIN_DATA_GATEWAY_UNAVAILABLE`; circuit breaker theo instance; readiness degraded |
| Scale/restart | Gateway stateless; restart 1 replica không mất phiên đang chạy; Core không sập |
| Contract test | So sánh descriptor proto Core/Gateway (service/method/field number); chạy plugin SDK cũ với Gateway mới và ngược lại |

### 4.4. Triển khai compose/K8s

- Compose service `plugin-gateway-dev` (profile `dev`): build `src/plugin-gateway/Dockerfile`; env DB/Redis/JWT/mTLS; port `8089:8089` và `9091:9091`; health check `/q/health/ready`; `depends_on` postgres/redis/plugin-certs.
- `src/plugin-gateway/Dockerfile`: multi-stage Maven build; runtime JRE 21; non-root; expose HTTP + gRPC.
- K8s `deployments/k8s/base/plugin-gateway-deployment.yaml`: replicas >= 2; readiness/liveness; env từ ConfigMap/Secret; service port HTTP/gRPC; HPA optional; `kustomization.yaml` thêm resource.
- Core env: `OPENERP_PLUGIN_GATEWAY_URL` trỏ service Gateway; `OPENERP_PLUGIN_DATA_MODE=proxy`; giữ `OPENERP_PLUGIN_RUNTIME_GATEWAY_URL` cho plugin SDK (có thể trỏ Gateway hoặc Core proxy trong giai đoạn chuyển tiếp).
- Plugin SDK `plugin.data.gateway-url` vẫn là cấu hình; plugin không hardcode URL; rollback trỏ về Core proxy.

### 4.5. Test G3

| ID | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| G3-T01 | Build module Gateway | `mvn -f src/plugin-gateway/pom.xml test` thành công |
| G3-T02 | Health Gateway | `/q/health/ready` UP; gRPC `Ping` trả service/version |
| G3-T03 | Execute READ tenant A | Chỉ dữ liệu A; GUC set; không lộ B |
| G3-T04 | Execute WRITE với idempotency key | Ghi một lần; retry cùng key trả kết quả cũ |
| G3-T05 | Tenant B gọi query A | Bị từ chối; `x-error-code` đúng |
| G3-T06 | Token hết hạn/sai scope | Từ chối; không truy vấn |
| G3-T07 | Cross-plugin WRITE | Bị chặn |
| G3-T08 | Dừng 1 replica khi có request | Request còn lại phục vụ; phục hồi sau restart |
| G3-T09 | SDK cũ ↔ Gateway mới | Contract tương thích; không đổi payload |
| G3-T10 | Gateway down | Core proxy trả `PLUGIN_DATA_GATEWAY_UNAVAILABLE`; Core API khác vẫn chạy |

### 4.6. Lỗi/rỗng/quyền/rollback G3

| Tình huống | Hành vi | Mã |
| :--- | :--- | :--- |
| Gateway không sẵn sàng | 503 gRPC; Core API không sập | `PLUGIN_DATA_GATEWAY_UNAVAILABLE` |
| Service token thiếu/hết hạn | Từ chối trước query | `PLUGIN_DATA_SERVICE_TOKEN_REQUIRED`/`INVALID_IDENTITY` |
| Tenant không khớp token | Từ chối | `PLUGIN_DATA_IDENTITY_REQUIRED`/`FORBIDDEN` |
| Descriptor không tồn tại/quyền sai | Từ chối | Mã hiện hữu |
| Query trả rỗng | Trả `rows=[]`, `total=0`; không lỗi | - |
| Rollback | `mode=local` hoặc deploy Core cũ; giữ proto/DB | Runbook |

## 5. G4 — Transactional Outbox, Kafka retry/DLQ và cache invalidation

### 5.1. Bảng `event_outbox`

```sql
CREATE TABLE IF NOT EXISTS public.event_outbox (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID,
    event_type      VARCHAR(80) NOT NULL,
    aggregate_type  VARCHAR(80),
    aggregate_id    VARCHAR(120),
    payload         JSONB NOT NULL DEFAULT '{}'::jsonb,
    idempotency_key VARCHAR(160) NOT NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts        INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    last_error      TEXT,
    trace_id        VARCHAR(64),
    CONSTRAINT ck_event_outbox_status
        CHECK (status IN ('PENDING', 'PUBLISHED', 'DLQ'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_event_outbox_idempotency
    ON public.event_outbox (idempotency_key);
CREATE INDEX IF NOT EXISTS idx_event_outbox_relay
    ON public.event_outbox (status, next_attempt_at, created_at);
CREATE INDEX IF NOT EXISTS idx_event_outbox_tenant
    ON public.event_outbox (tenant_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_event_outbox_type
    ON public.event_outbox (event_type, created_at DESC);

CREATE TABLE IF NOT EXISTS public.event_consumer_checkpoint (
    consumer_group VARCHAR(80) NOT NULL,
    event_id       UUID NOT NULL,
    processed_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer_group, event_id)
);
```

- `tenant_id` nullable cho event platform; event tenant-scoped phải có tenant.
- `event_outbox` tạo ở `V10.1.0` sau migration RLS `V10.0.0`, nên không nằm trong vòng RLS; bảo vệ bằng grant tối thiểu: `openerp_app` chỉ `INSERT`; `openerp_job` `SELECT/UPDATE`; `openerp_platform` `SELECT/UPDATE` cho retry; không role tenant đọc toàn bảng.
- `event_consumer_checkpoint` giữ idempotency consumer theo `(consumer_group, event_id)`; TTL/cleanup do job vận hành, không xóa trong transaction nghiệp vụ.
- Chấp nhận at-least-once; consumer idempotent theo `event_id`/`idempotency_key`; không hứa exactly-once.

### 5.2. Ghi outbox cùng transaction

- `OutboxPublisher.publish(EventOutbox)` dùng `EntityManager` native insert trong transaction hiện tại; không mở transaction mới, không gọi Kafka trực tiếp.
- Service nghiệp vụ gọi `outboxPublisher.publish(event)` trong cùng `@Transactional` với ghi DB; rollback thì không có event; commit thì đúng một event.
- `EventOutbox` fields: `tenantId`, `eventType`, `aggregateType`, `aggregateId`, `payload`, `idempotencyKey`, `status`, `attempts`, `nextAttemptAt`, `traceId`.
- Event type wire name (`OutboxEventType`): `email.verification-otp`, `email.business-welcome`, `email.password-reset`, `plugin.data.changed`, `cache.invalidate`.
- Không đưa secret/PII vào payload: OTP chỉ chứa `otp_ref`, không chứa mã; email template dùng `template_key` + params không nhạy cảm.

### 5.3. Relay Kafka, retry/backoff, DLQ

| Thành phần | Contract |
| :--- | :--- |
| `OutboxRelayJob`/`OutboxRelayService` | `@Scheduled` mỗi `openerp.outbox.relay-interval-seconds` (mặc định 5); batch `openerp.outbox.batch-size` (50) |
| Chọn bản ghi | `SELECT * FROM event_outbox WHERE status='PENDING' AND next_attempt_at <= now() ORDER BY created_at FOR UPDATE SKIP LOCKED` |
| Publish | Kafka producer topic `openerp.outbox.topic` (mặc định `openerp.events`); key `tenant_id` hoặc `event_id`; header `event_id`, `event_type`, `idempotency_key`, `tenant_id`, `trace_id`, `traceparent` (OTel inject) |
| Retry | Lỗi publish: `attempts++`, backoff lũy thừa cơ số `openerp.outbox.base-backoff-seconds` (mặc định 5), trần `openerp.outbox.max-backoff-seconds` (mặc định 300) tối đa `openerp.outbox.max-attempts` (8); cập nhật `last_error`, `next_attempt_at` |
| DLQ | Sau ngưỡng: publish `openerp.outbox.dlq-topic` (`openerp.events.dlq`) kèm `dlq_reason`; set `status='DLQ'`; metric `openerp.outbox_dlq_total` |
| Thành công | `status='PUBLISHED'`, `published_at=now()`; metric `openerp.outbox_published_total` |
| Admin | `POST /api/v1/platform/outbox/{id}/retry` (platform token, audit) để đưa `DLQ` về `PENDING`; `GET` danh sách backlog/DLQ |
| Consumer | Idempotent theo `event_consumer_checkpoint (consumer_group, event_id)`; không tạo hiệu ứng hai lần |

- Khi `openerp.outbox.enabled=false`, vẫn ghi outbox (nếu nghiệp vụ gọi) nhưng không relay; dùng cho test/rollback.
- `%test.openerp.outbox.enabled=false`; test outbox bật riêng với Kafka thật/profile `kafka`.
- Relay chạy trên nhiều instance an toàn nhờ `SKIP LOCKED`; vẫn có thể publish trùng, consumer phải chống trùng.

### 5.4. OTP/email sau commit

| Luồng | Contract |
| :--- | :--- |
| OTP xác thực | Sinh mã trong transaction; **không** ghi Redis trước commit; sau commit ghi `otp:verify:{userId}` TTL 900s và `otp:resend:{userId}` TTL 60s; phát outbox `email.verification-otp` với `otp_ref` (không chứa mã) |
| Email OTP | Consumer đọc mã từ Redis theo `otp_ref`; gửi qua mailer; không log mã; nếu Redis thiếu, ghi metric và bỏ qua, user resend |
| Welcome email | `AuthService.registerBusiness` thay lời gọi trực tiếp `sendBusinessWelcomeEmail` bằng outbox `email.business-welcome` trong transaction; gửi sau commit qua `OutboxEmailDispatcher` |
| 2FA disabled alert | Nếu giữ, dùng outbox riêng sau commit; baseline không thêm type mới ngoài `OutboxEventType` khi chưa có yêu cầu |
| Rollback | Không ghi Redis OTP, không outbox, không mail |
| Commit | Đúng một outbox event; mail gửi đúng một lần theo idempotency key; retry có thể gửi lại nhưng consumer/mail log chống trùng |
| Test | `%test.quarkus.mailer.mock=true`; mail sink kiểm tra không gửi thật; test rollback/commit |

- Cơ chế after-commit: CDI observer `@Observes(during = TransactionPhase.AFTER_SUCCESS)` hoặc `TransactionSynchronizationRegistry`; nếu observer lỗi, ghi log/metric nhưng không rollback nghiệp vụ đã commit.
- Không đặt mã OTP trong payload outbox/DB; chỉ `otp_ref`.

### 5.5. Cache invalidation qua Redis Pub/Sub và `plugin-sdk`

**Event contract** `cache.invalidate`:

```json
{
  "tenant_id": "uuid",
  "namespace": "catalog:catalog-item",
  "key": "type:42",
  "version": "1.0.10",
  "idempotency_key": "uuid",
  "occurred_at": "2026-12-06T10:30:00Z"
}
```

- Phát từ Gateway/plugin-sdk sau khi nghiệp vụ commit; relay publish Kafka topic `openerp.cache.invalidation` và Redis Pub/Sub channel `openerp:cache-invalidate`.
- `tenant_id` bắt buộc; plugin chỉ invalidate khi `tenant_id` khớp tenant context; `namespace` nên có prefix plugin (ví dụ `catalog:catalog-item`) để tránh trùng.
- `key` là key cụ thể hoặc `*` cho toàn namespace; `version` giúp chống invalidate do event cũ.
- `plugin-sdk` hiện có:
  - `CacheInvalidationEvent`, `CacheInvalidationDispatcher`, `CacheInvalidationSubscriber`, `TenantScopedCache` trong `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/cache/`.
  - Plugin implement `CacheInvalidationSubscriber` và chỉ xóa cache sau khi kiểm tra tenant.
- Plugin không tự tạo kênh Redis riêng; dùng SDK để tránh xóa chéo tenant.
- Redis lỗi: log/metric; không fallback xóa toàn bộ cache; plugin có TTL ngắn để tự lành.
- Test: 2 tenant, invalidate tenant A không xóa key tenant B; Kafka consumer trùng event không gọi invalidate hai lần (idempotency theo `idempotency_key`/`event_consumer_checkpoint`).

### 5.6. Test G4

| ID | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| G4-T01 | Rollback nghiệp vụ | Không outbox, không mail, không OTP Redis |
| G4-T02 | Commit nghiệp vụ | Đúng một outbox event; mail/OTP sau commit |
| G4-T03 | Publish Kafka lỗi tạm thời | Retry/backoff; cuối cùng PUBLISHED |
| G4-T04 | Vượt max attempts | DLQ + FAILED + metric |
| G4-T05 | Consumer nhận trùng `event_id` | Không hiệu ứng hai lần |
| G4-T06 | 2 tenant cache invalidation | Không xóa chéo |
| G4-T07 | Redis Pub/Sub down | Không xóa toàn bộ; metric; TTL tự lành |
| G4-T08 | OTP rollback/commit | Không hiệu lực trước commit; hiệu lực sau commit |
| G4-T09 | Mailer test | Không gửi SMTP thật; mock nhận đúng |

### 5.7. Lỗi/rỗng/quyền/rollback G4

| Tình huống | Hành vi | Mã/metric |
| :--- | :--- | :--- |
| Outbox disabled | Ghi outbox nhưng không relay | `openerp.outbox.enabled=false` |
| Kafka down | Retry/backoff; backlog tăng; alert | `openerp.outbox_backlog` |
| DLQ vượt ngưỡng | FAILED; admin retry; alert | `openerp.outbox_dlq_total` |
| Mail lỗi | Retry theo outbox; không rollback nghiệp vụ | Log/metric |
| Cache event sai schema | Bỏ qua, log WARN; không crash plugin | Metric |
| Rollback | Tắt relay, giữ ghi outbox; consumer dừng; xử lý thủ công | Runbook |

## 6. G5 — Shared singleton runtime và Open Shadow DOM

### 6.1. Shared runtime contract

```ts
// src/frontend/shared/plugin-host/plugin-shared-runtime.service.ts
export interface SharedRuntimeScopeEntry {
  get: () => Promise<() => unknown>;
  loaded: boolean;
  from: string;
  eager: boolean;
  singleton: boolean;
  requiredVersion: string;
}
export type SharedRuntimeScope = Record<string, Record<string, SharedRuntimeScopeEntry>>;

export interface SharedRuntimeNegotiation {
  ok: boolean;
  rejected: string[];
  scope: SharedRuntimeScope;
}
```

- `PluginSharedRuntimeService` tạo scope từ dynamic import `@angular/core`, `@angular/common`, `@angular/common/http`, `@angular/forms`, `@angular/router`, `@angular/platform-browser`, `rxjs`, `rxjs/operators`; version lấy từ `VERSION.full`/lockfile.
- Loader `PluginModuleFederationLoaderComponent` gọi `sharedRuntime.negotiate(requiredVersions())`; lấy `scope` và truyền `container.init(scope)` thay vì `container.init({})`; scope cache theo plugin key.
- `requiredVersions()` lấy từ manifest `framework_version` (map `@angular/core`); lệch major → `failed.emit('PLUGIN_RUNTIME_VERSION_MISMATCH')`, không mount, không chạy nửa vời.
- Build: dùng webpack Module Federation share scope shape ở trên; plugin remote container `init(scope)`; không cần thêm UI library. Nếu build tool không tạo được share scope, dùng import map tương đương và ghi rõ.
- Hai plugin mẫu: `catalog` và `employee` (working tree đã có manifest entry/isolation); thêm `framework_version`/`isolation` khi cần; plugin cũ vẫn WEB_COMPONENT/Light DOM.
- Không bắt buộc migrate toàn bộ plugin trong G5; chỉ 2 mẫu + feature flag.

### 6.2. Open Shadow DOM và CSS variables

| Hạng mục | Contract |
| :--- | :--- |
| Kích hoạt | Manifest `isolation: "shadow"`; mặc định `light`; feature flag `openerp.plugin.shadow-dom.enabled` (frontend env) phải bật |
| Mount | `const root = host.attachShadow({ mode: 'open' });` append plugin element vào shadow root; không append vào Light DOM |
| CSS plugin | `link rel=stylesheet` hoặc `<style>` chèn vào shadow root; không chèn `document.head` |
| Theme | `PLUGIN_THEME_TOKENS` + `copyPluginThemeTokens(element)` copy `--op-*`/`--color-*` vào element trong shadow root; plugin dùng `var(--op-*)`; không hardcode theme |
| Event bridge | Event cần nổi dùng `composed: true`; loader listen trên host/shadow root; `op:route-change`, `op:navigate`, `op:notify`, `op:resize` giữ contract |
| Slot | Nếu plugin cần slot, khai báo trong manifest; host cung cấp slot name ổn định; không dùng Light DOM query xuyên shadow |
| Fallback | `isolation=light` giữ hành vi hiện tại; rollback không mất route/dữ liệu |
| Test | CSS plugin không rò host và ngược lại; theme đổi runtime; Desktop >= 1280px và Mobile 390x844; 0 `console.error` |

- `WebComponentLoaderComponent` và `PluginModuleFederationLoaderComponent` đều nhận `isolation`; hiện WC loader chỉ set `dataset.pluginIsolation`, phải thay bằng mount shadow thật.
- `PluginScreenHostComponent` và `ContributionOutletComponent` truyền `isolation` từ manifest; thêm field `isolation` vào `PluginHostScreen`.
- `PluginUiManifestService` đọc `isolation`/`runtime` từ `plugin.json`; backend trả trong `/api/v1/plugins/ui-manifest`.
- Theme variables lấy từ `ThemeService`/design tokens hiện có; không tạo bảng màu mới.

### 6.3. Test G5

| ID | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| G5-T01 | Build host + 2 plugin mẫu cùng major | Build thành công; không lặp Angular runtime trong bundle plugin (kiểm tra chunk/bundle) |
| G5-T02 | Mount 2 plugin cùng lúc | Cùng singleton scope; không nạp runtime trùng; không xung đột |
| G5-T03 | Plugin khác major | Bị từ chối với mã i18n; host không crash |
| G5-T04 | `isolation=shadow` | CSS không rò; theme variables hoạt động; event bridge hoạt động |
| G5-T05 | `isolation=light` rollback | Plugin cũ chạy; route/dữ liệu không đổi |
| G5-T06 | Desktop/Mobile browser | 0 `console.error`; UI đạt tiêu chí dual-mode |

### 6.4. Lỗi/rỗng/quyền/rollback G5

| Tình huống | Hành vi | Mã |
| :--- | :--- | :--- |
| Runtime major lệch | Từ chối mount; toast i18n | `PLUGIN_RUNTIME_VERSION_MISMATCH` |
| Manifest thiếu runtime | Fallback Light DOM/WC hiện tại | Không lỗi |
| Shadow mount lỗi | Fallback Light DOM nếu flag cho phép; log | `PLUGIN_HOST_RENDER_ERROR` |
| CSS không load | Plugin vẫn mount; style tối thiểu; metric | Log |
| Rollback | Đặt `isolation=light` theo plugin; không đổi route/dữ liệu | Runbook |

## 7. G6 — ErrorCode, List State, `op:route-change`, `#id`, Node và package

### 7.1. `ErrorCode` enum Java + TypeScript parity

- Core: `com.vn9melody.openerp.core.api.ErrorCode` đã là `enum`; giữ toàn bộ tên hiện có, gồm `TENANT_CONTEXT_REQUIRED`, `TENANT_CONTEXT_INVALID`, `PLUGIN_ROUTE_PAYLOAD_INVALID`, `PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED`, `PLUGIN_ROUTE_PLUGIN_MISMATCH`, `PLUGIN_ROUTE_PATH_FORBIDDEN`.
- TS: `src/frontend/shared/enums/error-code.enum.ts` được generate từ Core bằng `scripts/generate-error-code-ts.mjs`; không sửa tay; export qua `@shared/enums`.
- SDK: `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/api/ErrorCode.java` hiện vẫn là class String (91 hằng, có `PLUGIN_DATA_GATEWAY_UNAVAILABLE`). REFACTOR-1 phải chuyển sang enum, thêm overload `String` cho plugin-defined code; không phá plugin đang chạy.
- Nếu API cần mã mới (ví dụ `TENANT_DATASOURCE_UNAVAILABLE`, `DEDICATED_TENANT_DB_UNAVAILABLE`, `OUTBOX_EVENT_PUBLISH_FAILED`), thêm vào Core enum rồi regenerate TS; không thêm trực tiếp vào TS.
- Mã plugin-defined như `OFFICE_FILE_TOO_LARGE`, `OFFICE_PDF_PASSWORD_*`, `PLUGIN_RUNTIME_VERSION_MISMATCH` tiếp tục là `String`/`OfficeErrorCode`/khóa i18n, không ép vào `ErrorCode` Core.
- `PLUGIN_ROUTE_*` đang có trong Core/TS vì DES-API 0.1 đã chốt; host dùng cùng mã cho i18n; giữ parity, không tạo bộ mã thứ hai.

- Enum giữ cả success và error code như hiện trạng; không tách đôi.
- `@JsonValue` trên `code()` trả `name()`; `fromCode(String)` trả `null` nếu không có.
- `ApiException` thêm overload nhận enum, giữ overload `String` cho code plugin-defined (`PluginErrorCode`, `PluginDataException.Code`, `CatalogErrorCode`).
- `ApiResponse.success/successPaged/successList` thêm overload enum, giữ overload String.
- Không đổi tên code hiện có; không đổi payload; frontend cũ tra i18n theo chuỗi vẫn chạy.
- `ApiFieldError` nhận enum hoặc String; validation map `VALIDATION_*`.
- Script parity `scripts/generate-error-code-ts.mjs`: `--check` exit != 0 khi TS lệch Core; `npm run error-code:check` dùng trong CI/local; không allowlist mặc định, nếu cần ngoại lệ phải ghi lý do trong script/config.
- Test JUnit: regex `^[A-Z][A-Z0-9_]*$`, không trùng, `fromCode(name()) == value`; serialize success/error đúng 4 khuôn mẫu; `errors[]` có `field/code/params`, không tiếng Việt.
- Frontend fallback: code lạ → `COMMON_ERROR_UNKNOWN` (thêm key vào `vi.json`/`en.json`), không `console.error`.

### 7.2. List State `@shared`

Mở rộng `src/frontend/shared/utils/path-list-state.ts` (không tạo service thứ hai):

```ts
export interface ListState extends PathListState {
  q: string;
  tab: string | null;
  drawer: string | null;
  step: number | null;
  columns: string[] | null;
  columnOrder: string[] | null;
}

export type ListStateEncoding = 'path' | 'query';

export interface ListStateOptions {
  encoding?: ListStateEncoding;      // 'path' cho Web hiện hữu, 'query' cho Mobile/plugin
  history?: 'push' | 'replace';      // mặc định 'push' cho hành động rời rạc
  defaults?: Partial<ListState>;
}

export function parseListState(params: Params, query: ParamMap, options?: ListStateOptions): ListState;
export function buildListStateCommands(basePath: string, state: ListState, options?: ListStateOptions): unknown[];
export function buildListStateQuery(state: ListState, options?: ListStateOptions): Params;
```

- Giữ `PathListState`, `parsePathListState`, `buildPathListCommands` cho 10 màn hình Web; thêm `ListState`, `parseListState`, `buildListStateQuery`.
- URL keys giữ như DES-UI: `filter`, `sort`, `pageSize`, `page`, `id`, `mode`, `q`, `tab`, `drawer`, `step`, `cols`, `colOrder`.
- `pageSize` là số dòng (không phải chỉ số trang); `page` URL 1-based; API `page` 0-based; chuyển đổi tại service.
- `set()` mặc định `push` cho filter/sort/page/pageSize/tab/drawer/step; `replace` cho debounce search và chuẩn hóa URL.
- Parse giá trị sai → default, không throw/không `console.error`; giữ query lạ khi parse, chỉ chuẩn hóa khi `set`.
- Mobile: áp dụng encoding `query` cho màn hình đại diện `src/frontend/mobile/src/app/pages/settings/roles/roles.page.ts`; thay `keyword` signal bằng `PathListStateService`/`ListState`; thêm filter/search/page/pageSize nếu màn hình hỗ trợ; giữ touch >= 40px, overflow = 0.
- Web/plugin: giữ encoding path; bổ sung stable ID; QA hồi quy 10 màn hình.

### 7.3. `op:route-change` payload canonical

```ts
// src/frontend/shared/plugin-host/plugin-route.ts
export interface PluginRouteChangeV1 {
  path: string;                                  // có thể chứa '?'; tách ở host
}

export interface PluginRouteChangeV2 {
  version: 2;
  pluginKey?: string;
  path: string;                                  // bắt đầu '/', không chứa '?'
  queryParams?: Record<string, string>;           // canonical; replaceQuery điều khiển merge/replace
  query?: Record<string, string | number | boolean | null>; // alias ADR cũ
  params?: Record<string, string>;
  source?: 'web-component' | 'module-federation' | 'sdk';
  history?: 'push' | 'replace';
  replaceQuery?: boolean;                        // true = thay query; false/undefined = merge
}

export type PluginRouteChangePayload = PluginRouteChangeV1 | PluginRouteChangeV2;
```

- `path`: bắt buộc; bắt đầu `/`; không `//`, `\`, `..`, `://`, ký tự điều khiển; <= 512 ký tự; không `javascript:`/`data:`.
- `queryParams`: <= 32 key; key `^[a-z][a-z0-9_]{0,63}$`; value string/number/boolean/null; query string <= 2048; `null` bỏ.
- `replaceQuery=true`: thay toàn bộ query hiện tại bằng `queryParams` (rỗng = xóa query); `false/undefined`: merge vào query hiện tại.
- `version` vắng mặt = v1; `version=2` hoặc có `queryParams` = v2; `version>2` từ chối.
- `pluginKey` nếu có phải khớp plugin đang mount; lệch → `PLUGIN_ROUTE_PLUGIN_MISMATCH`.
- Alias tương thích: `query` map sang `queryParams`; `history='replace'` map sang `replaceUrl` của router; `params` reserved, host chưa substitute trong baseline.
- Host pipeline:
  1. Đọc payload; nếu không phải object → bỏ qua, log.
  2. Chuẩn hóa alias; validate version/pluginKey/path/queryParams.
  3. Ghép base `/settings/apps/<pluginKey>` + path + query; `navigateByUrl(target, { replaceUrl: history === 'replace' })`.
  4. URL không đổi → no-op.
  5. Lỗi → không điều hướng, toast i18n theo mã.
- Cập nhật type output của `WebComponentLoaderComponent`, `PluginModuleFederationLoaderComponent`, `ContributionOutletComponent`, `PluginScreenHostComponent` từ `string` sang `PluginRouteChangePayload`; `op:navigate` vẫn là string path.
- Helper SDK/plugin host `emitRouteChange(hostElement, payload)` tự điền `version=2`, `pluginKey`, `source`; plugin cũ phát `{path}` vẫn chạy.
- Log WARN một lần mỗi plugin khi gặp v1; chỉ bỏ v1 sau khi tất cả plugin phát v2 và PM xác nhận.

### 7.4. Stable ID cho shared component

| Component | Input hiện có | Bổ sung baseline | Ghi chú |
| :--- | :--- | :--- | :--- |
| `sharp-button` | `buttonId` | Giữ | Forward một `<button>` |
| `sharp-input` | `inputId`, legacy `id` | Giữ `inputId`; deprecate `id` | Forward một `<input>` |
| `sharp-select` | `inputId` | Giữ | Forward một `<select>` |
| `sharp-textarea` | chưa có | `inputId` | Forward một `<textarea>` |
| `sharp-toggle` | `buttonId` | Giữ | Forward một checkbox/button |
| `date-field`/`month-field` | chưa có | `inputId` | Forward một input |
| `pin-input` | chưa có | `inputId` | Forward một input |
| `drawer` | `panelId` | Giữ | Panel + title/close ID dẫn xuất |
| `table` | `tableId` | Giữ; thêm `hostId` nếu cần | Row/cell ID dẫn xuất từ scope |
| `pagination` | `paginationId` | Giữ | Page button ID dẫn xuất |
| `table-columns` | `buttonId`, `panelId` | Giữ | Panel + item |
| `table-sort` | chưa có | `buttonId` | Header sort |
| `filter-strip` | `idPrefix` | Giữ; thêm `buttonId` | Chip ID theo key |
| `context-menu` | chưa có | `panelId` | Singleton overlay; item ID theo action |
| `tab-strip` | `hostId`, `tabIdPrefix` | Giữ | Tab ID theo key |

- Khuôn mẫu `<plugin|module>-<screen>-<element>[-<key>]`, ASCII kebab-case, bắt đầu chữ cái; key là nghiệp vụ (UUID/code), không index mảng.
- Cấm input tên `id`; component dùng chung nhận input chuyên biệt và forward đúng một phần tử native.
- Inventory màn hình danh sách mẫu giữ như DES-UI: root, toolbar, search, filter, table, row, sort, pagination, page-size, columns panel, drawer, context menu, empty/skeleton/error/toast.
- QA chọn bằng `#id`; thiếu ID chặn luồng chính = High.

### 7.5. Node version alignment

- `engines.node` theo Angular 22: `^22.22.3 || ^24.15.0 || >=26.0.0` cho root, `src/frontend/web/package.json`, `src/frontend/mobile/package.json`, `tools/open-erp-cli/package.json`.
- `.nvmrc` (và/hoặc `.node-version`) pin `24.15.0` theo working tree; `packageManager` giữ `npm@11.12.1`.
- `tools/open-erp-cli/package-lock.json` đã có; giữ và chạy `npm ci`; Web/Mobile lockfile v3 giữ nguyên.
- CI dùng đúng Node 24.15.0; `npm ci` pass cho Web, Mobile, CLI; ghi lệnh trong developer guide.
- Không nâng Angular/lockfile ngoài phạm vi.

### 7.6. Phát hành `@open-erp/cli` và `@open-erp/ui-sdk`

**CLI**

- Bỏ `"private": true` trong `tools/open-erp-cli/package.json`; giữ `version` (tăng patch khi publish), `bin`, `files`, `engines`.
- `publishConfig` (`access: restricted`, registry `https://npm.9ms.io.vn/`); credential lấy từ `.npmrc`/CI secret, không hardcode token.
- `package-lock.json` đã có; `npm pack --dry-run` kiểm tra nội dung; `npm pack` tạo tarball; cài thử từ tarball trong thư mục tạm.
- Không đưa credential registry vào repo; dùng `NPM_TOKEN`/secret manager.

**UI SDK**

- Package `@open-erp/ui-sdk` hiện có tại `packages/ui-sdk`:
  - `packages/ui-sdk/package.json`: name/version 0.1.0, `publishConfig` registry nội bộ, `peerDependencies` Angular 22/RxJS 7, `files: ["dist","README.md"]`.
  - `packages/ui-sdk/tsconfig.lib.json`: `rootDir: ../../src/frontend/shared`, compile shared source, `outDir: dist`; `ngc` build.
  - Root script `npm run ui-sdk:build` (`npm --prefix packages/ui-sdk run build`) tạo `packages/ui-sdk/dist`; `npm run ui-sdk:pack` tạo tarball.
  - Cài thử tarball vào project tạm, import một component/enum, build pass.
- Không publish package chứa `.spec.ts` (dự án cấm), secret, hay source không cần thiết.
- `version` theo semver; breaking change có changelog; SDK không phụ thuộc Web/Mobile app.
- Verdaccio local: `tools/verdaccio/config.yaml` (storage tạm, uplinks none, max_users), chạy `npx verdaccio --config tools/verdaccio/config.yaml`; `npm publish --registry http://localhost:4873`; `npm install @open-erp/cli@0.2.0 --registry http://localhost:4873` trong thư mục tạm; nếu registry thật chưa có, ghi BLOCKED cho AC-25 phần publish, chỉ chứng minh `npm pack` + install tarball.

### 7.7. Test G6

| ID | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| G6-T01 | Serialize `ErrorCode.AUTH_LOGIN_SUCCESS` | `"AUTH_LOGIN_SUCCESS"` |
| G6-T02 | 4 khuôn mẫu response | Đúng trường; không tiếng Việt trong `errors` |
| G6-T03 | Java Core ↔ SDK ↔ TS parity | Script pass; sửa lệch → fail |
| G6-T04 | ListState parse/set Web | URL sync; F5/Back/Forward khôi phục |
| G6-T05 | ListState Mobile roles | Query encoding; F5/Back; overflow=0; touch>=40px |
| G6-T06 | route-change v1/v2/alias/lỗi | v1 chấp nhận; v2 validate; path lạ/mismatch bị chặn |
| G6-T07 | Stable ID shared component | QA chọn `#id` trên Desktop/Mobile |
| G6-T08 | Node `npm ci` Web/Mobile/CLI | Pass; `engines` khớp `.nvmrc` |
| G6-T09 | `npm pack`/Verdaccio | Cài và chạy được; CLI không `private` |

### 7.8. Lỗi/rỗng/quyền/rollback G6

| Tình huống | Hành vi | Mã |
| :--- | :--- | :--- |
| Error code lạ | Frontend fallback `COMMON_ERROR_UNKNOWN`; không crash | `COMMON_ERROR_UNKNOWN` |
| URL list state sai | Default; không throw | - |
| Route payload sai | Không điều hướng; toast i18n | `PLUGIN_ROUTE_*` |
| Plugin major lệch | Từ chối mount | `PLUGIN_RUNTIME_VERSION_MISMATCH` |
| ID trùng/thiếu | QA bug High; test selector fail | - |
| Rollback route-change | Host bỏ nhánh v2, đọc `path` như cũ | Feature flag |
| Rollback SDK | Giữ version cũ; `npm ci` pin | - |

## 8. G7 — PDF Web Worker, OffscreenCanvas, mã hóa và tệp lớn

### 8.1. Adapter contract

```ts
export interface PdfDocumentHandle {
  pageCount: number;
  pageSize(pageIndex: number): { width: number; height: number };
}

export interface PdfRenderAdapter {
  readonly kind: 'worker' | 'main-thread' | 'server';
  open(buffer: ArrayBuffer, password?: string): Promise<PdfDocumentHandle>;
  renderPage(handle: PdfDocumentHandle, pageIndex: number, target: OffscreenCanvas | HTMLCanvasElement, scale: number): Promise<void>;
  destroy(): void;
}
```

- `WorkerOffscreenAdapter`: `pdf-engine-worker.ts` + `pdf.worker.ts`, protocol `pdf-worker-protocol.ts`; transfer `ArrayBuffer`/`OffscreenCanvas`; message `open/render/cancel/progress/error`.
- `MainThreadAdapter`: `pdf-engine-main.ts`, fallback khi không có `OffscreenCanvas`/`Worker`; dùng renderer hiện có; vẫn không block lâu hơn ngưỡng đã đo.
- `ServerFallbackAdapter`: `pdf-engine-http.ts`, chỉ bật khi `pdfServerFallbackUrl` được cấu hình; upload qua TLS, không lưu mật khẩu; trả lỗi i18n nếu policy không cho phép.
- Factory `pdf-engine-factory.ts` chọn adapter theo `resolveOfficeRuntimeConfig()` (`office-runtime-config.ts`).
- Chọn adapter: worker nếu hỗ trợ; nếu không, main-thread; nếu tệp vượt ngưỡng và server fallback bật, hỏi người dùng trước khi upload.
- Không đưa mật khẩu vào log/telemetry/URL; chỉ giữ trong memory worker/component.

### 8.2. Xử lý `/Encrypt` có kiểm soát

- Phát hiện `/Encrypt` trong trailer; không ném ngay `OFFICE_ENCRYPTED_FILE_UNSUPPORTED`.
- Trích `/Filter /Standard`, `/V`, `/R`, `/O`, `/U`, `/P`, `/Length`; xác định thuật toán (RC4/AES-128/AES-256).
- Luồng UI: mở tài liệu → nếu cần mật khẩu, mở drawer `?drawer=pdf-password` (route-driven, không modal); nhập mật khẩu → worker thử giải mã.
- Kết quả:
  - Đúng mật khẩu → render bình thường.
  - Sai mật khẩu → `OFFICE_PDF_PASSWORD_INVALID` (i18n), cho nhập lại; không log mật khẩu.
  - Thiếu mật khẩu → `OFFICE_PDF_PASSWORD_REQUIRED`.
  - Thuật toán chưa hỗ trợ → `OFFICE_PDF_ENCRYPTION_UNSUPPORTED` (i18n), không crash; gợi ý server fallback nếu bật.
- Hỗ trợ baseline: R2/R3/R4 (RC4/AES-128) và R5/R6 (AES-256) nếu thư viện/WASM đáp ứng; nếu không, ghi rõ giới hạn trong TR và dùng server fallback có kiểm soát. Không tuyên bố hỗ trợ mọi PDF mã hóa.
- Mật khẩu không lưu DB/Redis/localStorage; không gửi telemetry; không đưa vào error message.

### 8.3. Ngưỡng tệp cấu hình

- Backend: `office.upload.max-bytes=${OFFICE_UPLOAD_MAX_BYTES:104857600}` trong `plugins/office-webapp/src/main/resources/application.properties`; thay hằng `MAX_UPLOAD_READ_BYTES` trong `OfficeDocumentResource`.
- Frontend: `resolveOfficeRuntimeConfig()` đọc theo thứ tự `window.__OPEN_ERP_OFFICE_CONFIG__` (`pdfMaxBytes`, `fileMaxBytes`, `pdfWorker`, `pdfServerFallbackUrl`), env `OFFICE_PDF_MAX_BYTES`/`OFFICE_FILE_MAX_BYTES`, meta tag `open-erp-office-*`; fallback 100 MB; không hardcode 25 MB.
- Q8 owner direction: mặc định client-side, không lưu mật khẩu; server fallback chỉ khi `pdfServerFallbackUrl` được cấu hình; ngưỡng do owner/deployer chốt; giá trị production ghi trong deployment guide.
- Tệp vượt ngưỡng: `OfficeErrorCode.OFFICE_FILE_TOO_LARGE` với `params.max_bytes`; không treo UI; có tiến trình/hủy.
- Backend kiểm tra cùng ngưỡng; trả envelope lỗi chuẩn, không đọc quá giới hạn.

### 8.4. Test/benchmark G7

| ID | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| G7-T01 | PDF thường render worker | Main thread không block; UI phản hồi |
| G7-T02 | Trình duyệt không OffscreenCanvas | Fallback main-thread; không crash |
| G7-T03 | PDF mã hóa đúng mật khẩu | Render đúng; không log mật khẩu |
| G7-T04 | PDF mã hóa sai/thiếu mật khẩu | Lỗi i18n đúng; cho nhập lại |
| G7-T05 | Thuật toán chưa hỗ trợ | `OFFICE_PDF_ENCRYPTION_UNSUPPORTED`; không crash |
| G7-T06 | Tệp vượt ngưỡng cấu hình | `OFFICE_FILE_TOO_LARGE`; backend 413 |
| G7-T07 | Benchmark 10/50/100 MB | Ghi thời gian render, long task; không regression không giải thích |
| G7-T08 | Desktop/Mobile | 0 `console.error`; overflow=0; touch>=40px |

### 8.5. Lỗi/rỗng/quyền/rollback G7

| Tình huống | Hành vi | Mã |
| :--- | :--- | :--- |
| Worker lỗi | Fallback main-thread nếu bật; log/metric | `OFFICE_PDF_WORKER_FAILED` (nội bộ) |
| OffscreenCanvas thiếu | Main-thread | Không lỗi |
| Mật khẩu sai | Thông báo i18n; không tiết lộ chi tiết | `OFFICE_PDF_PASSWORD_INVALID` |
| Mật khẩu đúng nhưng thuật toán lạ | Từ chối có kiểm soát | `OFFICE_PDF_ENCRYPTION_UNSUPPORTED` |
| Server fallback tắt | Không upload; thông báo | `OFFICE_FILE_TOO_LARGE`/policy |
| Rollback | Tắt worker/WASM; dùng render cũ; giữ ngưỡng cấu hình | Feature flag |

## 9. G8 — Playwright dual-mode, smoke K8s/OCI và OpenTelemetry

### 9.1. Playwright dual-mode

| Hạng mục | Contract |
| :--- | :--- |
| Package | `e2e/package.json` (`@open-erp/e2e`, `@playwright/test`); `e2e/playwright.config.ts`; `e2e/tests/**` |
| Project Desktop | `desktop-chromium`, viewport `1440x900`, baseURL `E2E_BASE_URL` (mặc định `http://localhost:4200`) |
| Project Mobile | `mobile-chromium`, viewport `390x844`, `isMobile: true`, `hasTouch: true`, deviceScaleFactor 2 |
| Selector | Chỉ `#id` ổn định; cấm text/class/index làm selector |
| Console | Fail nếu có `console.error`; ghi log |
| Screenshot | Chụp theo luồng nghiệp vụ; `testInfo.attach`; QA nhúng vào `TR-S19-001` |
| Trace | `trace: 'retain-on-failure'`; video tùy chọn |
| Luồng tối thiểu | Đăng nhập → chọn tenant → màn hình roles: filter/search/sort/page → mở drawer → lưu → F5 → Back → Forward; plugin catalog mở; document-template mở |
| Dữ liệu | Seed tenant A/B, user/role; không dùng production data |
| Auth | Fixture đăng nhập qua API/UI; token không hardcode |

- Không tạo TR thứ hai; ảnh/trace nằm trong `TR-S19-001`.
- Nếu browser chưa cài (`npx playwright install` bị chặn), ghi BLOCKED, không tuyên bố AC-29.

### 9.2. Smoke K8s/OCI registry

- Script `scripts/smoke-k8s.mjs` + manifest `deployments/k8s/smoke/`:
  1. Kiểm tra `docker`, `kubectl`, `kind`/`k3d`, registry; thiếu → in `BLOCKED`, exit 2, không PASS.
  2. Build image backend (dùng `src/backend/Dockerfile`; sửa `deployments/docker/Dockerfile.backend` nếu dùng), gateway (`src/plugin-gateway/Dockerfile`).
  3. Push lên registry thật (compose `registry:2` port 5001 hoặc registry CI), pull lại.
  4. Tạo cluster tạm (kind/k3d) hoặc dùng cluster test; `kubectl apply -k deployments/k8s/smoke` (manifest smoke hiện có); overlay `local` chỉ thêm nếu cần cấu hình riêng.
  5. `kubectl rollout status` backend/gateway/web; curl `/q/health/ready`; gRPC health nếu có `grpcurl`.
  6. Lưu log/artefact; cleanup cluster/image tùy chọn.
- Manifest: `deployments/k8s/base/plugin-gateway-deployment.yaml`, `pgbouncer-*`, `deployments/k8s/smoke/**`, `otel-collector` (optional); secret placeholder, không commit credential.
- CI: `deployments/k8s/smoke/ci/sprint19-smoke.yml` (hoặc GitLab CI nếu PM chốt) với job build/test/web/playwright/smoke; secret registry/OTel; fail pipeline khi lỗi. Nếu CI platform thật chưa nối, script là canonical, wrapper bổ sung sau khi PM chốt Q10; AC-30 ghi BLOCKED nếu chưa chạy.
- `%test` deployer/image-builder `noop` chỉ dùng unit/integration; smoke chạy profile ngoài `%test`.

### 9.3. OpenTelemetry

| Hạng mục | Contract |
| :--- | :--- |
| Dependency/config | `quarkus-opentelemetry` đã có; Core dùng `quarkus.opentelemetry.*`, Gateway dùng `quarkus.otel.*` theo file hiện tại; OTLP endpoint/sampler theo env |
| HTTP | Quarkus instrumentation tạo span; filter bổ sung attribute `tenant_id`, `route`, `query_id` nếu có |
| gRPC | OTel gRPC instrumentation + client/server propagation `traceparent`; span attribute `plugin_key`, `tenant_id`, `query_id` |
| Kafka | Outbox producer thêm header `traceparent`; consumer extract; span `messaging.system=kafka`, topic |
| Attribute | `tenant_id`, `plugin_key`, `query_id`, `route`, `http.status_code`; **không** PII: email, password, OTP, token, nội dung tài liệu |
| Sampling | Cấu hình theo môi trường; lỗi có thể tail sampling nếu backend hỗ trợ; không bật 100% production mặc định |
| Exporter | OTLP; backend do Q11 chốt (Tempo/Jaeger/vendor); local dùng collector/console |
| Test | Trace mẫu qua HTTP/gRPC/Kafka; assert có `trace_id`, `tenant_id`, `plugin_key`, `query_id`; assert không PII |

- `RequestTraceFilter` (`core/observability`) đọc `TenantRequestContext`, không tạo tenant mới; platform request ghi `platform=true`, không ghi dữ liệu nhạy cảm.
- `%test.quarkus.opentelemetry.enabled=false`; test tracing dùng profile riêng + collector thật/console exporter.
- Không log toàn bộ payload; chỉ attribute an toàn.

### 9.4. Test G8

| ID | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| G8-T01 | Playwright Desktop 1440x900 | Luồng E2E pass; 0 console.error; ảnh |
| G8-T02 | Playwright Mobile 390x844 | Luồng E2E pass; overflow=0; touch>=40px; ảnh |
| G8-T03 | Selector `#id` | Không dùng text/class; không flaky do ID đổi |
| G8-T04 | Smoke image/registry/K8s | Rollout/health pass; pipeline fail khi lỗi |
| G8-T05 | OTel HTTP/gRPC/Kafka | Trace liên dịch vụ; attribute đúng; không PII |
| G8-T06 | `%test` config | Mailer mock; deployer noop; không gửi mail thật |

### 9.5. Lỗi/rỗng/quyền/rollback G8

| Tình huống | Hành vi | Ghi chú |
| :--- | :--- | :--- |
| Thiếu browser/CI | BLOCKED; ghi môi trường | Không tuyên bố PASS |
| Thiếu K8s/registry | BLOCKED; giữ script/manifest | Không tuyên bố AC-30 |
| OTel backend thiếu | Console exporter/local collector; ghi BLOCKED production | Không bật 100% |
| Smoke fail | Pipeline fail; lưu log/artefact | Không bỏ qua |
| Rollback | Sampling=0/tắt exporter; tắt job smoke | Giữ code |

## 10. Cross-cutting concerns

### 10.1. Tenant context và bảo mật

- Tenant context chỉ từ JWT claim `tenant_id`/phiên đã xác thực; body/query `tenant_id` bị bỏ qua hoặc từ chối.
- Platform token không resolve tenant context mặc định; platform thao tác tenant phải chỉ định tenant đích, set GUC, audit.
- Gateway/outbox/cache/OTel đều mang `tenant_id`; cache key và Kafka key có tenant; message thiếu tenant bị từ chối (trừ event platform có lý do).
- Không log token/mật khẩu/OTP/PII; `tenant_id` được phép trong log/metric.
- Service token scoped theo plugin/tenant; mTLS; credential lấy từ secret manager.

### 10.2. UI/i18n/stable ID

- 100% nhãn/placeholder/tooltip/`aria-label`/trạng thái enum qua `TranslateDirective`/`TranslatePipe`; thêm key `vi.json`/`en.json` cho mọi mã mới.
- Zero-Emoji; icon SVG độc lập; không banner/subtitle dài; dùng tooltip.
- Route-driven state: tab/filter/sort/page/drawer/stepper/master-detail đồng bộ URL; không giữ thuần `signal()`.
- Table sticky header/footer, scroll trong content; filter/sort/column visibility/order/page size; context menu chuột phải đầy đủ, fallback Mobile >= 40px.
- Stable ID theo khuôn mẫu; input chuyên biệt `buttonId`/`panelId`/`inputId`/`tableId`/`paginationId`; cấm input tên `id`.
- Drawer thay modal; stacked drawer dùng `drawer=parent.child`; không thêm `.spec.ts`.

### 10.3. Error/empty/permission states

| Trạng thái | Hiển thị | Key i18n |
| :--- | :--- | :--- |
| Loading | Skeleton/table mờ; không nhảy layout | `COMMON_LOADING` |
| Empty không dữ liệu | Empty state | `COMMON_NO_DATA` |
| Empty không khớp filter | Empty + nút xóa filter | `COMMON_NO_RESULTS` |
| Error | Thông báo + retry; giữ filter | `COMMON_ERROR_GENERIC`, `COMMON_RETRY` |
| Thiếu quyền | 403 + thông báo; không lộ dữ liệu | `FORBIDDEN` |
| Thiếu tenant | 403 + redirect/toast theo luồng auth | `TENANT_CONTEXT_REQUIRED` |
| Mất kết nối | Retry có kiểm soát; không mất state URL | `COMMON_ERROR_NETWORK` (thêm nếu chưa có) |

- Không hiển thị chuỗi kỹ thuật/`message` backend khi thiếu key i18n.
- Error envelope không chứa tiếng Việt; frontend dịch theo `code` + `params`.

### 10.4. Rollback tổng hợp

| Nhóm | Feature flag/rollback | Điều kiện |
| :--- | :--- | :--- |
| G1 | `DISABLE ROW LEVEL SECURITY` theo bảng; giữ cột/index; whitelist tạm | Lỗi đăng nhập/0 dòng diện rộng |
| G2 | `openerp.datasource.read.enabled=false`; PgBouncer URL trực tiếp; DBT về SHARED | Replica/PgBouncer/DBT lỗi |
| G3 | `openerp.plugin.data.mode=local` hoặc deploy Core cũ; giữ proto | Gateway lỗi contract/latency |
| G4 | `openerp.outbox.enabled=false`; dừng consumer; xử lý outbox thủ công | Backlog/DLQ vượt ngưỡng |
| G5 | `isolation=light`; tắt `shadow-dom.enabled`; giữ route | Lỗi style/a11y |
| G6 | Giữ route-change v1; giữ SDK version cũ; revert enum nếu build fail | Plugin cũ gãy |
| G7 | Tắt worker/WASM; fallback main-thread; giữ ngưỡng config | Lỗi trình duyệt/hiệu năng |
| G8 | Sampling=0/tắt exporter; tắt job smoke | Chi phí/flaky |

### 10.5. Test data và môi trường

- PostgreSQL 16 primary + Redis thật; replica streaming thật khi test G2; PgBouncer thật khi test G1/G2; Kafka thật khi test G4.
- Seed 2 tenant A/B, user/role/branch/department; plugin catalog/document-template cài ACTIVE cho tenant mẫu.
- Không dùng H2/in-memory; không mock DB cho luồng chính.
- Frontend QA Desktop 1440x900 và Mobile 390x844; 0 `console.error`; ảnh trong `TR-S19-001`.

## 11. File ownership dự kiến

| Nhóm | Đường dẫn dự kiến | Loại | Owner |
| :--- | :--- | :--- | :--- |
| G1 | `src/backend/src/main/java/com/vn9melody/openerp/core/persistence/TenantBaseEntity.java` | Mới | Developer backend |
| G1 | `src/backend/src/main/java/com/vn9melody/openerp/core/context/TenantRequestContext.java` | Mới | Developer backend |
| G1 | `src/backend/src/main/java/com/vn9melody/openerp/core/security/TenantGucFilter.java`, `TenantGucInterceptor.java`, `TenantGucTransaction.java`, `TenantGucSupport.java` | Mới | Developer backend |
| G1 | `src/backend/src/main/resources/db/migration/V10.0.0__core_rls_tenant_isolation.sql` | Mới | Developer backend + DBA |
| G1 | `deployments/sql/001_tenant_rls_roles.sql` | Mới | DBA/DevOps |
| G1 | `src/backend/src/test/java/com/vn9melody/openerp/core/tenant/TenantIsolation*Test.java` | Mới | Developer backend |
| G2 | `src/backend/src/main/java/com/vn9melody/openerp/core/datasource/ReadQueryExecutor.java` | Mới | Developer backend |
| G2 | `src/backend/src/main/java/com/vn9melody/openerp/core/datasource/WriteTracker.java`, `ReadWriteRoutingService.java` | Mới | Developer backend |
| G2 | `src/backend/src/main/java/com/vn9melody/openerp/core/datasource/TenantDatasourceResolver.java`, `TenantDatabaseRegistry.java` | Mới | Developer backend |
| G2 | `src/backend/src/main/resources/db/migration/V10.0.1__tenant_database_registry.sql` | Mới | Developer backend |
| G2 | `deployments/pgbouncer/pgbouncer.ini`, `userlist.txt` | Mới | DevOps |
| G2 | `docker-compose.yml` (replica streaming, pgbouncer) | Sửa | DevOps |
| G2 | `deployments/k8s/base/pgbouncer-*.yaml` | Mới | DevOps |
| G3 | `src/plugin-gateway/**` | Mới | Developer backend |
| G3 | `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java` (proxy) | Sửa | Developer backend |
| G3 | `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/PluginDataClient.java` (config) | Sửa nhỏ | Developer backend |
| G3 | `docker-compose.yml`, `deployments/k8s/base/plugin-gateway-deployment.yaml` | Mới/Sửa | DevOps |
| G4 | `src/backend/src/main/java/com/vn9melody/openerp/modules/outbox/**` | Mới | Developer backend |
| G4 | `src/backend/src/main/resources/db/migration/V10.1.0__event_outbox.sql` | Mới | Developer backend |
| G4 | `src/backend/src/main/java/com/vn9melody/openerp/modules/iam/service/AuthService.java`, `VerificationOtpService.java`, `EmailNotificationService.java` | Sửa | Developer backend |
| G4 | `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/cache/**` | Mới | Developer plugin SDK |
| G5 | `src/frontend/shared/plugin-host/**` | Sửa | Developer frontend |
| G5 | `src/frontend/shared/plugin-host/plugin-shared-runtime.service.ts`, `plugin-theme-tokens.ts`, `plugin-route.ts` | Mới | Developer frontend |
| G5 | `plugins/catalog/web/**`, `plugins/document-template/web/**` (MF config) | Sửa | Developer plugin |
| G6 | `src/backend/src/main/java/com/vn9melody/openerp/core/api/ErrorCode.java` | Sửa | Developer backend |
| G6 | `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/api/ErrorCode.java` | Sửa | Developer backend |
| G6 | `src/frontend/shared/enums/error-code.enum.ts` | Mới | Developer frontend |
| G6 | `scripts/generate-error-code-ts.mjs`, `src/frontend/shared/enums/error-code.enum.ts` | Mới/Sửa | Developer |
| G6 | `src/frontend/shared/utils/path-list-state.ts` | Sửa | Developer frontend |
| G6 | `src/frontend/shared/plugin-host/web-component-loader/*`, `module-federation-loader/*`, `plugin-route.ts` | Sửa | Developer frontend |
| G6 | `src/frontend/web/src/app/features/apps/plugin-screen-host.component.*` | Sửa | Developer frontend |
| G6 | `src/frontend/mobile/src/app/pages/settings/roles/roles.page.*` | Sửa | Developer mobile |
| G6 | `src/frontend/shared/components/{sharp-textarea,sharp-toggle,context-menu,tab-strip,table-sort,filter-strip}` | Sửa | Developer frontend |
| G6 | `package.json`, `src/frontend/web/package.json`, `src/frontend/mobile/package.json`, `tools/open-erp-cli/package.json`, `.nvmrc` | Sửa/Mới | Developer/DevOps |
| G6 | `packages/ui-sdk/package.json`, `packages/ui-sdk/tsconfig.lib.json`, `tools/verdaccio/config.yaml` | Mới/Sửa | Developer |
| G7 | `plugins/office-webapp/web/src/app/core/office/pdf-*.ts`, `pdf-render.worker.ts` | Sửa/Mới | Developer office |
| G7 | `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/resource/OfficeDocumentResource.java`, config endpoint | Sửa | Developer office |
| G7 | `plugins/office-webapp/web/src/app/office-webapp.component.ts` | Sửa | Developer office |
| G8 | `e2e/playwright.config.ts`, `e2e/tests/**` | Mới | QA/Developer |
| G8 | `scripts/smoke-k8s.mjs`, `deployments/k8s/smoke/**` | Mới | DevOps/QA |
| G8 | `deployments/k8s/base/plugin-gateway-deployment.yaml`, `plugin-gateway-service.yaml` | Mới | DevOps |
| G8 | `deployments/k8s/smoke/ci/sprint19-smoke.yml` | Mới | DevOps |
| G8 | `src/backend/src/main/java/com/vn9melody/openerp/core/observability/RequestTraceFilter.java` | Mới | Developer backend |

- Architect không sửa các file trên; bảng là định hướng write scope cho Developer/PM.
- Một writer tại một thời điểm cho shared contract (`ErrorCode`, `ListState`, proto, migration); PM điều phối.

## 12. Lệnh kiểm chứng bắt buộc

| Nhóm | Lệnh | Kỳ vọng | Ghi chú |
| :--- | :--- | :--- | :--- |
| Chung | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_19_platform_hardening/05_solutions docs/sprints/sprint_19_platform_hardening/06_designs` | 0 lỗi link/anchor/metadata | Chạy sau khi sửa docs |
| G1 | `docker compose up -d postgres-primary redis` | Container healthy | PostgreSQL/Redis thật |
| G1 | `mvn -f src/backend/pom.xml test -Dtest=TenantIsolation*Test` | Pass trên role `openerp_app` | Không H2 |
| G1 | `mvn -f src/backend/pom.xml test` | Toàn bộ backend pass | Có thể lâu |
| G2 | `docker compose --profile replica up -d postgres-replica` | Replica `pg_is_in_recovery()=true` | Cần streaming thật |
| G2 | `docker compose --profile pgbouncer up -d pgbouncer` | PgBouncer healthy | Cần config |
| G2 | `mvn -f src/backend/pom.xml test -Dtest=ReadWriteRoutingTest,PgbouncerSmokeTest` | Pass | PostgreSQL + replica + PgBouncer |
| G3 | `mvn -f src/plugin-gateway/pom.xml test` | Pass | Java 21 |
| G3 | `docker compose --profile dev up -d plugin-gateway-dev` | Health UP; gRPC Ping | mTLS |
| G3 | `grpcurl -insecure -d '{"request_id":"smoke"}' localhost:9091 plugin.data.v1.PluginDataService/Ping` | Trả service/version | Có `grpcurl` |
| G4 | `docker compose --profile kafka up -d kafka` | Kafka healthy | Đủ RAM |
| G4 | `mvn -f src/backend/pom.xml test -Dtest=Outbox*Test` | Pass rollback/commit/retry | Kafka thật |
| G5 | `npm run catalog:ui:build` | Build pass | Plugin mẫu 1 |
| G5 | `npm run document-template:ui:build` | Build pass | Plugin mẫu 2 |
| G5 | `npm run web:build` | Build pass | Host |
| G6 | `npm run error-code:check` | Exit 0 | Script hiện có |
| G6 | `npm run backend:test` | Pass | ErrorCode enum |
| G6 | `npm run web:build && npm run mobile:build` | Pass | ListState/route-change |
| G6 | `npm run cli:test` | Pass | CLI |
| G6 | `npm pack --dry-run` trong `tools/open-erp-cli` | Danh sách file đúng | Không chứa secret |
| G6 | `npm run ui-sdk:build && npm run ui-sdk:pack` | Tarball hợp lệ | `ngc` + package hiện có |
| G7 | `npm run office:ui:build` | Build pass | Office web |
| G7 | `npm run office:test` | Manifest/smoke pass | Script hiện có |
| G7 | `npm run qa:pdf` | PDF smoke pass | Script hiện có; bổ sung encrypted |
| G7 | `npm run office:bench:large` | Ghi benchmark | Không đặt ngưỡng khi chưa đo |
| G8 | `npm --prefix e2e test` | 2 project pass; 0 console.error | Cần browser |
| G8 | `node scripts/smoke-k8s.mjs` | Pass hoặc BLOCKED rõ | Không PASS giả |
| G8 | `mvn -f src/backend/pom.xml test -Dtest=Tracing*Test` | Trace attribute đúng | OTel collector/console |
| G8 | `npm run backend:test` với `%test` | Mailer mock; không mail thật | Kiểm config |

- Lệnh nào không chạy được do môi trường phải ghi BLOCKED + log; không thay bằng H2/mock DB.
- Không chạy `git commit`/`git push` nếu người dùng chưa chỉ định.

## 13. Blocker môi trường có thể gặp

| Mã | Blocker | Ảnh hưởng | Cách xử lý | Không được tuyên bố |
| :--- | :--- | :--- | :--- | :--- |
| B1 | Docker/Compose không chạy được | Không có PostgreSQL/Redis/replica/PgBouncer/Kafka thật | Ghi BLOCKED; dùng hạ tầng test có sẵn; không H2 | Backend test pass |
| B2 | `postgres-replica` chưa phải streaming replica | AC-S19-05/06 không kiểm chứng được | Sửa compose theo mục 3.5; chạy `pg_basebackup` | Read replica đạt |
| B3 | PgBouncer image/config chưa chạy được | AC-S19-07 blocked | Dùng profile `pgbouncer`; pin image; smoke | PgBouncer đạt |
| B4 | Kafka profile cần RAM/không có Kafka | AC-S19-13/14 blocked | Bật profile `kafka`; giới hạn RAM; dùng cluster test | Outbox/Kafka đạt |
| B5 | Không có kubectl/Kind/k3d/registry | AC-S19-30 blocked | Ghi BLOCKED; giữ script/manifest; nhờ DevOps | Smoke K8s đạt |
| B6 | Không có private registry/Verdaccio | AC-S19-25 phần publish blocked | `npm pack` + install tarball; Verdaccio local nếu được phép | Publish registry thật đạt |
| B7 | Không tải được Playwright browser | AC-S19-29 blocked | Ghi BLOCKED; chạy trên CI có browser | E2E đạt |
| B8 | Không có OTel backend | AC-S19-31 production blocked | Console exporter/local collector; ghi BLOCKED | OTel production đạt |
| B9 | `@angular-architects/native-federation`/`ng-packagr` chưa tương thích Angular 22 | G5/G6b blocked | Pin phiên bản tương thích; fallback import map; ghi rõ | Shared runtime/SDK đạt |
| B10 | `deployments/docker/Dockerfile.backend` không khớp layout repo | Smoke image fail | Dùng `src/backend/Dockerfile` hoặc sửa Dockerfile | Smoke đạt |
| B11 | DBA chưa tạo role/whitelist | G1 migration/RLS blocked | Chạy runbook; xác nhận credential | RLS đạt |
| B12 | Windows shell/symlink/đường dẫn | Build plugin/script lỗi | Dùng script Node có sẵn; đường dẫn tuyệt đối; WSL nếu cần | Build pass |
| B13 | Working tree đang có thay đổi Sprint 19 chưa commit | Dễ mất scaffold | Không reset; đọc diff trước khi sửa | - |
| B14 | Chưa chốt CI platform (Q10) | AC-S19-30 chưa có pipeline | Script canonical; workflow GitHub mặc định; PM chốt | CI đạt |
| B15 | Mail SMTP/mailer môi trường test | AC-S19-15/32 | `%test.quarkus.mailer.mock=true`; mail sink | Gửi mail thật |
| B16 | Migration RLS trên dữ liệu lớn | Lock/timeout | Backup; batch; `lock_timeout`; cửa sổ bảo trì | Rollout không downtime |

- Blocker phải được ghi trong `TR-S19-001`/handoff với môi trường, lệnh, log; không biến blocker thành PASS.
- Nếu blocker chặn AC P0, PM quyết định giảm phạm vi hoặc gia hạn; Architect không tự đổi AC.

### 13.1. Rủi ro kỹ thuật chính

| Mã | Rủi ro | Tác động | Giảm thiểu | QA kiểm |
| :--- | :--- | :--- | :--- | :--- |
| R1 | GUC không gắn đúng transaction/connection | 0 dòng fail-closed hoặc rò tenant | `TenantGucTransaction` + spike TASK-555; test connection reuse | G1-T05/T06/T11 |
| R2 | Test chạy bằng superuser/owner bypass RLS | Test xanh giả | Assert `current_user=openerp_app`, `rolsuper=false`, `rolbypassrls=false` | G1-T10 |
| R3 | Migration RLS khóa bảng/backfill lâu | Downtime | Backup, batch, `lock_timeout`, cửa sổ bảo trì | G1-T12/G1-T14, review migration |
| R4 | PgBouncer prepared statement/session state | Lỗi truy vấn/rò GUC | `prepareThreshold=0`, transaction pooling, smoke 2 tenant | G2-T06 |
| R5 | Gateway lệch proto/hành vi | Plugin gãy | Proto descriptor test; old SDK/new Gateway; contract test | G3-T09 |
| R6 | Outbox publish trùng/mất event | Hiệu ứng hai lần hoặc mất mail | `event_consumer_checkpoint`; idempotency key; DLQ | G4-T03/T04/T05 |
| R7 | Shadow DOM phá plugin/theme/a11y | UI lỗi | Feature flag theo plugin; Light DOM rollback; browser test | G5-T04/T05/T06 |
| R8 | PDF password lộ qua log/telemetry | Rò bí mật tài liệu | Không log/telemetry; worker memory; test log scan | G7-T03/T04 |
| R9 | Playwright flaky do selector/ID đổi | CI không ổn định | Chỉ `#id`; stable ID; trace/video; retry có kiểm soát | G8-T01/T02/T03 |
| R10 | Credential registry/OTel lộ | Rò secret | Secret manager/CI secret; không commit `.env`/token | Review config, log scan |

## 14. Truy vết AC → contract → item → cách QA kiểm

| AC | Contract baseline | Item | Cách QA kiểm |
| :--- | :--- | :--- | :--- |
| AC-S19-01 | G1 mục 2.2–2.5 | FEAT-54, TASK-555, TASK-556 | JUnit/RestAssured PostgreSQL thật, role `openerp_app`: không GUC → 0 dòng; GUC A → chỉ A; INSERT B → từ chối |
| AC-S19-02 | G1 mục 2.1, 2.4 | TASK-555, TASK-556 | 2 request cùng connection; GUC rỗng sau commit/rollback; thiếu tenant 403 `TENANT_CONTEXT_REQUIRED` |
| AC-S19-03 | G1 mục 2.6 | TASK-554 | Architecture test entity/migration thiếu `tenant_id` → build fail; whitelist có review |
| AC-S19-04 | G1 mục 2.3, 2.5 | TASK-554, TASK-555 | Request tenant thường không đọc chéo; platform/job GUC tường minh; audit |
| AC-S19-05 | G2 mục 3.1, 3.3, 3.5 | FEAT-55, TASK-557 | Ghi write; đọc read qua replica thật; health riêng primary/replica |
| AC-S19-06 | G2 mục 3.2 | TASK-557 | Ghi rồi đọc ngay; `WriteTracker`/RYW/lag guard; không dữ liệu cũ sai nghiệp vụ |
| AC-S19-07 | G2 mục 3.4 | TASK-558 | Smoke PgBouncer 2 transaction/2 tenant; không lỗi prepare; không rò GUC |
| AC-S19-08 | G2 mục 3.6 | FEAT-56, TASK-559, TASK-560 | Tenant DEDICATED mẫu chạy; backup/restore; tiêu chí chuyển tier trong ADR/runbook |
| AC-S19-09 | G3 mục 4.1, 4.4 | FEAT-57, TASK-561, TASK-562 | Gateway build/health; >=2 replica; SDK trỏ config |
| AC-S19-10 | G3 mục 4.2 | TASK-561 | Cross-tenant/token hết hạn/quyền descriptor; từ chối `tenant_id` payload |
| AC-S19-11 | G3 mục 4.3 | TASK-562 | Dừng 1 replica khi có request; Core không sập; phục hồi |
| AC-S19-12 | G3 mục 4.2, 4.3 | TASK-561, TASK-562 | Proto descriptor test; SDK cũ ↔ Gateway mới; tài liệu migration |
| AC-S19-13 | G4 mục 5.1, 5.2 | TASK-563 | Rollback không event; commit đúng một event; PostgreSQL thật |
| AC-S19-14 | G4 mục 5.3 | TASK-564 | Retry/backoff; DLQ; consumer idempotent; metric backlog/DLQ |
| AC-S19-15 | G4 mục 5.4 | TASK-563 | Rollback không mail/OTP; commit gửi đúng một lần; mailer test mock |
| AC-S19-16 | G4 mục 5.5 | TASK-565 | 2 tenant không xóa chéo cache; Redis Pub/Sub; SDK subscriber |
| AC-S19-17 | G5 mục 6.1 | TASK-566 | 2 plugin cùng major chạy đồng thời; không nạp runtime trùng; plugin khác major bị từ chối |
| AC-S19-18 | G5 mục 6.2 | TASK-567 | Open Shadow DOM; CSS không rò; theme CSS variables; event bridge; Desktop/Mobile; 0 console.error |
| AC-S19-19 | G5 mục 6.2, 6.4 | TASK-566, TASK-567 | Plugin Light DOM cũ chạy; rollback không mất route/dữ liệu; tài liệu breaking change |
| AC-S19-20 | G6 mục 7.2 | FEAT-60, REFACTOR-2 | Web + Mobile roles: URL sync; F5/Back/Forward; 0 console.error |
| AC-S19-21 | G6 mục 7.3 | TASK-568 | Plugin phát v1/v2/alias/lỗi; host validate; không điều hướng sai |
| AC-S19-22 | G6 mục 7.1 | FEAT-61, REFACTOR-1 | Build fail khi Java/TS lệch; 4 khuôn mẫu; code UPPER_SNAKE_CASE |
| AC-S19-23 | G6 mục 7.4 | REFACTOR-3 | QA chọn `#id` Desktop/Mobile; component chưa hỗ trợ có lộ trình |
| AC-S19-24 | G6 mục 7.5 | TASK-569 | `.nvmrc`/engines khớp; `npm ci` pass Web/Mobile/CLI; CI đúng version |
| AC-S19-25 | G6 mục 7.6 | TASK-570 | `npm pack`/Verdaccio; cài/chạy; CLI không `private`; tài liệu release |
| AC-S19-26 | G7 mục 8.1 | TASK-571 | Worker/OffscreenCanvas; main thread không block; fallback |
| AC-S19-27 | G7 mục 8.2 | TASK-571 | Đúng/sai/thiếu mật khẩu; không lưu/log/telemetry; i18n |
| AC-S19-28 | G7 mục 8.3 | TASK-572 | Ngưỡng config; tiến trình/hủy; tệp vượt ngưỡng; không treo UI |
| AC-S19-29 | G8 mục 9.1 | TASK-573 | Playwright Desktop 1440x900 + Mobile 390x844; `#id`; 0 console.error; ảnh trong TR |
| AC-S19-30 | G8 mục 9.2 | TASK-574 | CI build/push/pull OCI thật; deploy K8s test; rollout/health; fail pipeline |
| AC-S19-31 | G8 mục 9.3 | TASK-575 | Trace HTTP/gRPC/Kafka; `trace_id`/`tenant_id`/`plugin_key`/`query_id`; không PII |
| AC-S19-32 | G8 mục 9.4, 10.5 | TASK-575 | `%test` mailer mock; deployer/image-builder noop; smoke ngoài noop; không mail thật |

## 15. Bàn giao cho PM

### 15.1. File đã tạo/sửa

| File | Trạng thái | Nội dung |
| :--- | :--- | :--- |
| `docs/sprints/sprint_19_platform_hardening/05_solutions/07_IMPLEMENTATION_BASELINE-S19-001.md` | Mới 1.0 | Baseline triển khai G1–G8 |
| `docs/sprints/sprint_19_platform_hardening/05_solutions/01_SOL-S19-001_platform_hardening_solution.md` | Sửa metadata + baseline link | Implementation Baseline (Self-reviewed) |
| `docs/sprints/sprint_19_platform_hardening/05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md` | Sửa metadata + baseline link | Implementation Baseline (Self-reviewed) |
| `docs/sprints/sprint_19_platform_hardening/05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md` | Sửa metadata + baseline link | Accepted (Self-reviewed, owner-directed) |
| `docs/sprints/sprint_19_platform_hardening/05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md` | Sửa metadata + baseline link | Accepted (Self-reviewed, owner-directed) |
| `docs/sprints/sprint_19_platform_hardening/05_solutions/05_ADR-S19-003_error_code_enum.md` | Sửa metadata + baseline link | Accepted (Self-reviewed, owner-directed) |
| `docs/sprints/sprint_19_platform_hardening/05_solutions/06_ADR-S19-004_shared_list_state_route_change.md` | Sửa metadata + baseline link | Accepted (Self-reviewed, owner-directed) |
| `docs/sprints/sprint_19_platform_hardening/06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md` | Sửa metadata + baseline link | Implementation Baseline (Self-reviewed) |
| `docs/sprints/sprint_19_platform_hardening/06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md` | Sửa metadata + baseline link | Implementation Baseline (Self-reviewed) |
| `docs/sprints/sprint_19_platform_hardening/06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md` | Sửa metadata + baseline link | Implementation Baseline (Self-reviewed) |
| `docs/sprints/sprint_19_platform_hardening/06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md` | Sửa metadata + baseline link | Implementation Baseline (Self-reviewed) |

### 15.2. Quyết định chính

1. GUC chính `app.current_tenant_id`, song song `app.tenant_id`; hàm `op_current_tenant()` fallback.
2. Không role runtime nào `BYPASSRLS`; `openerp_platform`/`openerp_job` dùng GUC tường minh/whitelist grant.
3. Tenant transaction bằng filter + interceptor `@TenantTransaction` + `QuarkusTransaction.requiringNew()`; spike TASK-555 xác nhận.
4. RLS generic cho mọi bảng `public` có `tenant_id`, trừ whitelist có review; `V10.0.x`.
5. Read/write datasource, PgBouncer transaction pooling, replica streaming thật, DBT `SHARED/DEDICATED` với registry.
6. Gateway `src/plugin-gateway`, Core proxy giữ proto; 2 replica; không fallback local tự động.
7. Outbox `event_outbox`, relay Kafka retry/DLQ, OTP/email sau commit, cache invalidation Redis Pub/Sub + `plugin-sdk`.
8. Shared runtime singleton + Open Shadow DOM + feature flag; 2 plugin mẫu.
9. `ErrorCode` enum + TS parity; ListState `@shared`; route-change `{path, queryParams, replaceQuery}`; stable ID; Node Angular 22; publish CLI/UI SDK.
10. PDF worker/OffscreenCanvas + adapter + `/Encrypt` có kiểm soát + ngưỡng config.
11. Playwright 1440x900/390x844; smoke K8s/OCI; OTel `trace_id`/`tenant_id`/`plugin_key`/`query_id`.

### 15.3. Item cần tạo

- Không đề xuất ID mới trong baseline này; dùng item hiện có `FEAT-54..64`, `TASK-554..575`, `REFACTOR-1..3` do PM đã cấp tại [07_items/](../07_items/).
- Nếu PM muốn tách nhỏ G5 (2 plugin mẫu) hoặc G7 (adapter/worker), PM cấp ID mới theo dải hiện hành; Architect không tự cấp.
- Không tái sử dụng `TASK-552`; `REFACTOR-3` kế thừa và hoàn thiện.

### 15.4. Trạng thái review/gate

| Gate | Trạng thái | Ghi chú |
| :--- | :--- | :--- |
| Scope approval | Owner-directed implementation | CONF 1.0; **không phải chữ ký khách hàng** |
| Design ready (độc lập) | Pending | Reviewer kỹ thuật độc lập chưa review |
| Implementation baseline | Self-reviewed | Tài liệu này; PM đối soát nguồn |
| QA sign-off | Pending | Chưa có TP/TR |
| Customer acceptance | Pending | Chưa có chữ ký |
| Closure | Pending | PM sau nghiệm thu |

- Không tuyên bố Approved/PASS/Done/Design ready.
- Reviewer độc lập cần kiểm: link/ID/phiên bản; contract DB/API/UI; migration/rollback; tenant isolation; lệnh kiểm chứng; truy vết AC; blocker.

## 16. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-06 | Tạo Implementation Baseline cho G1–G8; chốt GUC, RLS/role, read/write/PgBouncer/DBT, Gateway, outbox/cache, shared runtime/Shadow DOM, ErrorCode/ListState/route-change/#id/Node/package, PDF, Playwright/K8s/OTel; ghi xung đột với 0.1 và quyết định thắng | `sdlc-architect` self-review; PM đối soát nguồn; Reviewer độc lập/QA/Chủ dự án Pending; không phải chữ ký khách hàng |

