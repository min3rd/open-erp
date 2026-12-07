# Thiết Kế Kiến Trúc — Tranche 1: Runtime, Ranh Giới Tin Cậy và Luồng Dữ Liệu

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S19-001 / Design (Architecture) / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Implementation Baseline (Self-reviewed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật chưa review; phụ thuộc `CONF-S19-001` |
| Đầu vào | [SOL-S19-001](../../05_solutions/01_SOL-S19-001_platform_hardening_solution.md) 0.1; [ADR-S19-001](../../05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md); [ADR-S19-002](../../05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md); [ADR-S19-003](../../05_solutions/05_ADR-S19-003_error_code_enum.md); [ADR-S19-004](../../05_solutions/06_ADR-S19-004_shared_list_state_route_change.md) |
| Đọc trước / đọc tiếp | [SOL-S19-001](../../05_solutions/01_SOL-S19-001_platform_hardening_solution.md) / [DES-DB-S19-001](../db/01_DES-DB-S19-001_rls_tenant_base_entity.md) · [DES-API-S19-001](../api/01_DES-API-S19-001_error_code_enum_contract.md) · [DES-UI-S19-001](../ui/01_DES-UI-S19-001_shared_list_state_route_change.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Draft (Provisional), không phải Design ready.** `CONF-S19-001` chưa được ký; `Q1`–`Q14` chưa trả lời. Tài liệu mô tả **kiến trúc mục tiêu** của Tranche 1; phần **Đã triển khai** chỉ là những gì có tại baseline `e6be3e9d`. Không dùng để mở code.

> Implementation baseline: [IMP-S19-001](../../05_solutions/07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

> [!NOTE]
> Nhãn: **Đã triển khai** = có trong source baseline; **Đề xuất** = chưa có trong code; **Chưa kiểm chứng** = cần đo/kiểm tra. Sơ đồ mô tả target, không phải hệ thống đang chạy.

## 1. Mục đích và phạm vi

Tài liệu chốt:

1. Ranh giới tin cậy giữa client/plugin/Core/CSDL;
2. Luồng request HTTP với tenant GUC và RLS;
3. Luồng plugin gọi dữ liệu qua gRPC (giữ nguyên trong Tranche 1);
4. Luồng List State và `op:route-change` v2 ở frontend;
5. Luồng response `ErrorCode` enum;
6. Topology triển khai Tranche 1 (local tối giản và K8s);
7. Failure mode, retry/fallback, rollback và observability.

Ngoài phạm vi: tách Gateway (FEAT-57), outbox/Kafka (FEAT-58), Database-per-Tenant (FEAT-56), Shadow DOM (FEAT-59), PDF (FEAT-63), OTel/Playwright (FEAT-64). Các phần này chỉ được nêu ở mức hook/điểm nối.

## 2. Kiến trúc hiện tại và mục tiêu

### 2.1. Hiện tại (Đã triển khai tại baseline)

```mermaid
flowchart LR
    C["Client Web/Mobile/Plugin"] --> API["Core Quarkus"]
    API --> DS["Một datasource (pool 16)"]
    DS --> PG[("PostgreSQL primary")]
    PLG["Plugin runtime"] -->|gRPC| GRPC["PluginDataGrpcService trong Core"]
    GRPC --> DS
    GRPC -->|"set_config tenant + search_path"| PG
    API -.->|"không tenant GUC"| PG
```

Đặc điểm:

- Core đọc/ghi bằng role `openerp` (superuser trong Docker dev), không có RLS.
- Tenant context do code tự lọc; `SecurityContextService` build từ JWT + DB.
- Plugin data đã có tenant GUC theo connection (`PluginDataExecutor`), schema riêng theo tenant × plugin.
- Replica chỉ dùng health check.

### 2.2. Mục tiêu Tranche 1 (Đề xuất)

```mermaid
flowchart LR
    subgraph TB1["Trust boundary: untrusted"]
        C["Client Web/Mobile"]
        P["Plugin UI (WC/MF)"]
    end

    subgraph TB2["Trust boundary: Core"]
        API["REST API"]
        AUTH["JWT verify + tenant resolve"]
        GUC["Tenant GUC filter/transaction"]
        ROUTE["Read/Write routing"]
        GRPC["PluginDataGrpcService (giữ nguyên)"]
    end

    subgraph TB3["Trust boundary: data"]
        PBW["PgBouncer write (txn pooling)"]
        PBR["PgBouncer read (txn pooling)"]
        PGW[("PostgreSQL primary")]
        PGR[("PostgreSQL replica")]
        REDIS[("Redis")]
    end

    C --> API
    P --> API
    API --> AUTH --> GUC --> ROUTE
    ROUTE -->|"write / strong"| PBW --> PGW
    ROUTE -->|"read chỉ định"| PBR --> PGR
    API --> REDIS
    GRPC -->|"tenant GUC + search_path"| PGW
```

Điểm mới so với hiện tại:

| # | Thay đổi | Trạng thái |
| :--- | :--- | :--- |
| 1 | Role runtime `openerp_app` (không owner, `NOBYPASSRLS`) + `FORCE RLS` | Đề xuất |
| 2 | Tenant GUC cho request Core, đặt trong transaction | Đề xuất (cơ chế cần spike) |
| 3 | Datasource `read` + định tuyến tường minh + read-your-writes | Đề xuất |
| 4 | PgBouncer transaction pooling trước primary/replica | Đề xuất |
| 5 | `ErrorCode` enum + 4 khuôn mẫu response | Đề xuất |
| 6 | List State `@shared` + route-change v2 | Đề xuất |
| 7 | gRPC plugin data | **Giữ nguyên** trong Tranche 1 |

## 3. Ranh giới tin cậy

| Vùng | Ai kiểm soát | Dữ liệu tin cậy | Không tin |
| :--- | :--- | :--- | :--- |
| Browser/Mobile | Người dùng | Không có; mọi input phải validate server-side | `tenant_id`, role, permission, giá trị filter |
| Plugin UI | Plugin + host mount | Không có; plugin chạy trong trang | `pluginKey`, route, query do plugin phát |
| Plugin runtime | Service token | Identity do Core cấp; tenant do Core resolve | `tenant_id` trong query/body; quyền descriptor |
| Core REST | JWT + RBAC | `tenant_id` từ claim; permission từ `SecurityContextService` | Tenant/role client gửi |
| CSDL | Role + RLS | GUC do Core đặt trong transaction | Query không qua Core |
| PgBouncer | Credential/network | Connection pool | Session state giữa các transaction |

Nguyên tắc: **không có đường tắt**. Plugin không nhận DB credential; client không quyết định tenant; platform token không resolve tenant context.

## 4. Luồng request HTTP với RLS và tenant GUC

### 4.1. Luồng chuẩn

```mermaid
sequenceDiagram
    participant C as Client
    participant API as Core REST
    participant Auth as AccessTokenVerifier
    participant F as TenantGucFilter
    participant TX as Transaction
    participant DB as PostgreSQL (RLS)

    C->>API: Request + Bearer token
    API->>Auth: Verify JWT
    Auth-->>API: Claims (sub, tenant_id, scope)
    alt Endpoint whitelist (auth/platform/public)
        API->>TX: Begin (không set GUC)
    else Tenant endpoint
        API->>F: Resolve tenant từ claims
        alt Thiếu tenant
            F-->>C: 401/403 TENANT_CONTEXT_REQUIRED
        else Có tenant
            API->>TX: Begin
            TX->>DB: SELECT set_config('app.tenant_id', :tenantId, true)
            API->>DB: Query tenant-scoped
            DB-->>API: Rows filtered by RLS
        end
    end
    API->>TX: Commit/Rollback
    Note over TX,DB: GUC local tự hết hiệu lực khi transaction kết thúc
    API-->>C: Response envelope (code + params + data)
```

### 4.2. Điểm kiểm soát

| Bước | Thành phần | Kiểm tra | Thất bại |
| :--- | :--- | :--- | :--- |
| 1 | `AccessTokenVerifier` | Chữ ký, hạn, issuer | 401 `UNAUTHORIZED` |
| 2 | `SecurityContextService.currentClaims` | `sub`, `tenant_id`, platform token | 401/403 |
| 3 | `TenantGucFilter` | Whitelist + tenant bắt buộc | 4xx `TENANT_CONTEXT_REQUIRED` |
| 4 | Transaction + GUC | `set_config('app.tenant_id', ?, true)` cùng connection | 5xx; metric; không chạy truy vấn tenant |
| 5 | RLS policy | `tenant_id = op_current_tenant()` | 0 dòng (fail-closed) |
| 6 | Response builder | `ErrorCode` enum + 4 khuôn mẫu | Test contract fail |

### 4.3. Whitelist

| Nhóm | Endpoint/prefix | Lý do | Lưu ý |
| :--- | :--- | :--- | :--- |
| Auth | `/api/v1/auth/**` | Cần đọc identity/tenant trước khi có tenant context | Không trả dữ liệu tenant khác |
| Platform | `/api/v1/platform/**` | Platform token + RBAC riêng | Audit mọi truy cập tenant |
| Public | `/api/v1/public/**` | Bề mặt công khai có rate limit | Không đọc dữ liệu tenant nhạy cảm |
| Health/OpenAPI | `/q/**` | Hạ tầng | Không lộ dữ liệu |
| Internal | `/api/v1/internal/**` | Service-to-service token | Kiểm tra service identity, không tin body tenant |

Whitelist là cấu hình có review, không hardcode trong filter. Endpoint whitelist **không** được đọc bảng RLS nếu không set GUC; nếu cần, phải set GUC tường minh và có test.

### 4.4. Read/write routing trong luồng

- Mọi mutation, auth/RBAC, security context, idempotency → `write`.
- Chỉ endpoint đọc được chỉ định → `read` (replica), với read-your-writes L1/L2 và lag guard.
- GUC tenant phải được set trên **connection đang dùng**, kể cả `read`; nếu read dùng datasource khác, filter phải đặt GUC trên connection đó hoặc RLS sẽ trả 0 dòng. Đây là điểm dễ sai, phải có test riêng.

## 5. Luồng plugin gọi dữ liệu qua gRPC (giữ nguyên)

```mermaid
sequenceDiagram
    participant P as Plugin runtime
    participant G as PluginDataGrpcService
    participant R as Registry/Ledger
    participant DB as PostgreSQL

    P->>G: Query descriptor + service token
    G->>R: Verify service identity
    R-->>G: pluginKey + tenantId + ACTIVE + schema
    G->>DB: BEGIN
    G->>DB: set_config(search_path, app.tenant_id, statement_timeout, true)
    G->>DB: Compiled query (descriptor allowlist, tenant predicate)
    DB-->>G: Rows (RLS + schema)
    G->>DB: COMMIT
    G-->>P: rows / total / affected
```

Bất biến giữ nguyên:

- Plugin không nhận DB credential; Core sở hữu datasource.
- `tenant_id` client gửi bị từ chối (`PluginQueryCompiler`).
- Chỉ READ xuyên plugin; WRITE xuyên plugin bị chặn.
- Idempotency key cho WRITE; `statement_timeout` + row limit.
- Cross-plugin chỉ qua gRPC/Kafka/Core Internal Proxy; cấm REST chéo.

Tranche 1 **không** tách service; Tranche 2 (FEAT-57) mới tách. Khi tách, contract và các bất biến trên không đổi.

## 6. Luồng List State và `op:route-change` (frontend)

### 6.1. Web/Mobile

```mermaid
flowchart LR
    U["User action: filter/sort/page/tab/drawer/step"] --> R["Router.navigate / set()"]
    R --> URL["URL (path hoặc query)"]
    URL --> P["parseListState"]
    P --> S["ListState"]
    S --> API["API phân trang (page-1, size)"]
    API --> V["Render table/list"]
    F5["F5 / Back / Forward"] --> URL
```

- URL là nguồn sự thật; không giữ state điều hướng thuần trong `signal()`.
- Web giữ encoding path; Mobile/plugin mới dùng encoding query.
- `set()` mặc định push cho hành động rời rạc; replace cho chuẩn hóa và search debounce.

### 6.2. Plugin

```mermaid
sequenceDiagram
    participant PL as Plugin UI
    participant WC as WebComponentLoader/MF Loader
    participant H as PluginScreenHost
    participant R as Angular Router

    PL->>WC: op:route-change detail (v1 hoặc v2)
    WC->>H: routeChange(payload)
    H->>H: validate version/pluginKey/path/query/params
    alt Hợp lệ
        H->>R: navigateByUrl(base + path + query, push/replace)
        R-->>PL: route input cập nhật
    else Không hợp lệ
        H->>H: mã lỗi i18n, không điều hướng
    end
```

Chi tiết schema/validate tại [DES-UI-S19-001](../ui/01_DES-UI-S19-001_shared_list_state_route_change.md) mục 6.

## 7. Luồng response `ErrorCode`

```mermaid
flowchart LR
    S["Service"] -->|"throw ApiException(status, ErrorCode.X, params, errors)"| M["ExceptionMapper"]
    M --> E["ApiErrorResponse: success=false, code, message, params, errors, timestamp"]
    E --> FE["Frontend translate(code, params)"]
    FE -->|"có key"| I["i18n vi/en"]
    FE -->|"không key"| F["COMMON_ERROR_UNKNOWN"]
```

- `code` serialize bằng `@JsonValue` → chuỗi `UPPER_SNAKE_CASE`.
- `message` tiếng Anh kỹ thuật; không hardcode tiếng Việt trong envelope.
- `errors[]` gồm `field`, `code`, `params`; validation dùng `ErrorCode`/code chuẩn.
- Frontend không hiển thị chuỗi kỹ thuật khi thiếu key.

## 8. Topology triển khai Tranche 1

### 8.1. Local tối giản

| Thành phần | Mặc định | Profile | Ghi chú |
| :--- | :--- | :--- | :--- |
| PostgreSQL primary + Redis | Bật (`npm run infra`) | — | Theo quy định local dev tối giản |
| PostgreSQL replica | Tắt | `replica`/`full` | Cần cho AC-05 |
| PgBouncer | Tắt | `pooler` (đề xuất) | Cần cho AC-07 smoke |
| Kafka/Mongo/MinIO/Mail | Tắt | profile riêng | Không bật khi chỉ làm Tranche 1 |

### 8.2. K8s (mục tiêu)

```mermaid
flowchart TB
    ING["Ingress"] --> BE["backend Deployment (>=2 replica)"]
    BE --> PBW["pgbouncer-write Service"]
    BE --> PBR["pgbouncer-read Service"]
    PBW --> PGW[("PostgreSQL primary")]
    PBR --> PGR[("PostgreSQL replica")]
    BE --> REDIS[("Redis")]
```

| Thành phần | Yêu cầu |
| :--- | :--- |
| `backend` | Readiness/liveness; graceful shutdown; config qua ConfigMap/Secret; không hardcode URL |
| `pgbouncer-write` | `pool_mode=transaction`; auth scram; resource limit; probe `SHOW VERSION` |
| `pgbouncer-read` | Như trên; trỏ replica; có thể tách hoặc dùng chung instance với database khác nhau |
| Secret | `openerp_app`, `openerp_job`, `openerp_migrator`; không đưa vào image/repo |
| Migration | Job riêng chạy Flyway bằng `openerp_migrator`, trước khi rollout app mới |

**Chưa kiểm chứng:** repo chưa có PgBouncer deployment/Helm; phiên bản PgBouncer và cách cấp credential production chưa xác nhận.

## 9. Failure mode, retry/fallback

| Tình huống | Hành vi mong đợi | Kiểm chứng |
| :--- | :--- | :--- |
| Thiếu tenant context | 4xx `TENANT_CONTEXT_REQUIRED`; không chạy truy vấn tenant | Integration test |
| GUC thiếu do lỗi wiring | Truy vấn trả 0 dòng; metric/alert; không fallback sang truy vấn không lọc | Test + metric |
| Token tenant A đọc tài nguyên B | 403/404; không tiết lộ tồn tại | Test cross-tenant |
| Platform token gọi endpoint tenant | 403 | Test |
| Replica lỗi/lag | Read fallback primary; metric | Test + dashboard |
| PgBouncer lỗi | App fail-fast; rollback URL trực tiếp PostgreSQL | Smoke/runbook |
| Redis lỗi khi kiểm tra RYW | Dùng `write` (an toàn) | Test |
| Plugin payload sai | Từ chối điều hướng + mã lỗi i18n; không crash host | Browser test |
| Connection reuse sau rollback | GUC rỗng; request sau không thấy dữ liệu trước | Test connection reuse |

Retry: chỉ retry lỗi kết nối/idempotent; không retry mutation mù. Circuit: read fallback; Gateway (Tranche 2) sẽ có circuit riêng.

## 10. Observability hooks

| Loại | Hook | Dữ liệu | Không chứa |
| :--- | :--- | :--- | :--- |
| Log | Request hoàn tất | `request_id`, `tenant_id`, `route`, `status`, `duration_ms` | Token, mật khẩu, email, nội dung tài liệu |
| Log | RLS/GUC bất thường | `tenant_id`, `code`, `datasource` | Query parameters nhạy cảm |
| Metric | `openerp.tenant_guc_missing_total` | Đếm | — |
| Metric | `openerp.read_fallback_total{reason}` | Đếm | — |
| Metric | `openerp.read_replica_lag_seconds` | Gauge | — |
| Metric | `openerp.db.pool.wait_seconds{datasource}` | Histogram | — |
| Trace | Chưa bật trong Tranche 1 (FEAT-64) | — | — |

Thiết kế hook OTel (Tranche 3): propagate `traceparent` qua HTTP/gRPC/Kafka; span attribute `tenant_id`, `plugin_key`, `route`; **không** PII.

## 11. Truy vết AC → thiết kế → item

| AC | Mục thiết kế | FEAT/TASK |
| :--- | :--- | :--- |
| AC-S19-01 | Mục 4, 9; DES-DB mục 4–5 | FEAT-54, TASK-555, TASK-556 |
| AC-S19-02 | Mục 4.2, 9; DES-DB mục 5 | FEAT-54, TASK-555, TASK-556 |
| AC-S19-03 | DES-DB mục 3 | TASK-554 |
| AC-S19-04 | Mục 4.3; DES-DB mục 2, 4.4 | TASK-554, TASK-555 |
| AC-S19-05 | Mục 4.4, 8 | FEAT-55, TASK-557 |
| AC-S19-06 | Mục 4.4, 9 | TASK-557 |
| AC-S19-07 | Mục 4.4, 8, 9 | TASK-558 |
| AC-S19-20 | Mục 6.1; DES-UI mục 2–5 | FEAT-60, REFACTOR-2, TASK-568 |
| AC-S19-21 | Mục 6.2; DES-UI mục 6 | FEAT-60, TASK-568 |
| AC-S19-22 | Mục 7; DES-API mục 2–8 | FEAT-61, REFACTOR-1 |

## 12. Phần đã triển khai, phần mục tiêu, phần chưa kiểm chứng

| Hạng mục | Trạng thái |
| :--- | :--- |
| Plugin gRPC + tenant GUC theo connection | Đã triển khai |
| RLS precedent `document-template` | Đã triển khai (plugin, chưa FORCE) |
| `PathListStateService` cho Web | Đã triển khai |
| `op:route-change` v1 | Đã triển khai |
| RLS Core + role runtime + GUC request | Mục tiêu Tranche 1 (Đề xuất) |
| Read/write datasource + PgBouncer | Mục tiêu Tranche 1 (Đề xuất) |
| `ErrorCode` enum | Mục tiêu Tranche 1 (Đề xuất) |
| List State Mobile/plugin + route-change v2 | Mục tiêu Tranche 1 (Đề xuất) |
| Tách Gateway, outbox, DBT, Shadow DOM, PDF, OTel | Chưa triển khai (Tranche 2/3) |
| Hành vi Hibernate/Agroal khi set GUC trước `BEGIN` | Chưa kiểm chứng (spike TASK-555) |
| Phiên bản PgBouncer/credential production | Chưa kiểm chứng |

## 13. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo kiến trúc Tranche 1: hiện tại/mục tiêu, trust boundary, luồng HTTP/gRPC/ListState/ErrorCode, topology, failure mode, observability | `sdlc-architect` soạn từ SOL/ADR 0.1; chưa review độc lập; gate Pending |
| 1.0 | 2026-12-06 | Chuyển sang Implementation Baseline (Self-reviewed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
