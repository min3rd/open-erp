# Giải Pháp Tổng Thể — Sprint 19: Gia Cố Nền Tảng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S19-001 / Solution / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Implementation Baseline (Self-reviewed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; reviewer kỹ thuật và Chủ dự án chưa ký |
| Đầu vào | [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) 1.0 Owner-directed; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) 0.1; [BENCH-S19-001](../03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md) 0.1; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) 0.1; baseline `develop` commit `e6be3e9d` |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) / [SOL-S19-002](./02_SOL-S19-002_tranche_2_3_roadmap.md) · [ADR-S19-001](./03_ADR-S19-001_rls_session_tenant_guc.md) · [ADR-S19-002](./04_ADR-S19-002_read_write_datasource_pgbouncer.md) · [ADR-S19-003](./05_ADR-S19-003_error_code_enum.md) · [ADR-S19-004](./06_ADR-S19-004_shared_list_state_route_change.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — không phải Design ready.** `CONF-S19-001` đang ở bản `0.9 Draft - PENDING OWNER SIGN-OFF`; `Q1`–`Q14` chưa có câu trả lời của Chủ dự án. Toàn bộ nội dung 05–06 của Sprint 19 là **Draft (Provisional)**: dùng để review kỹ thuật và chuẩn bị triển khai, **không dùng để mở code**, không thay thế phê duyệt scope hay nghiệm thu. Các bảng phân loại bảng/RLS, ngưỡng hiệu năng và cấu hình hạ tầng còn phụ thuộc câu hỏi owner được ghi rõ tại Mục 12.

> Implementation baseline: [IMP-S19-001](./07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

> [!NOTE]
> **Quy ước nhãn trong tài liệu:** **Quy định** = bất biến của dự án; **Đã triển khai** = có trong source tại baseline `e6be3e9d`; **Đề xuất** = quyết định/quy ước của tài liệu này, chưa có trong code; **Chưa kiểm chứng** = cần đo đạc/kiểm tra trước khi chốt. Blueprint mục tiêu không được đọc như hiện trạng.

## 1. Mục đích, phạm vi và giới hạn

Tài liệu này là giải pháp tổng thể cho 8 nhóm việc gia cố nền tảng của Sprint 19. Nó trả lời ba câu hỏi:

1. Vì sao chọn hướng kỹ thuật này cho Tranche 1 và các nhóm còn lại;
2. Nhóm nào phụ thuộc nhóm nào, điều kiện nào phải có trước khi mở từng tranche;
3. Mỗi AC đã được dẫn tới tài liệu thiết kế và item dự kiến nào.

Tài liệu **không** lặp lại chi tiết contract. Contract DB/API/UI nằm tại [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md), [DES-API-S19-001](../06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md), [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md) và luồng runtime tại [DES-ARCH-S19-001](../06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md). Roadmap Tranche 2–3 nằm tại [SOL-S19-002](./02_SOL-S19-002_tranche_2_3_roadmap.md).

Giới hạn: mọi số liệu trong tài liệu là kết quả đọc source tại baseline, **không phải số liệu vận hành production**. Không có benchmark hiệu năng, không có đo tải, không có xác nhận phiên bản PostgreSQL production.

## 2. Bối cảnh

### 2.1. Vấn đề tổng quát

Nền tảng đang bảo vệ dữ liệu tenant bằng code (mỗi repository tự lọc `tenant_id`). Một truy vấn quên lọc là rò dữ liệu; CSDL không có lớp chặn thứ hai. Đồng thời, luồng dữ liệu plugin nằm chung process với IAM/Platform, một datasource duy nhất chịu cả đọc và ghi, hợp đồng UI/API phân mảnh giữa Web/Mobile/plugin, và các tác vụ phụ (mail/OTP/cache) không nằm trong cùng transaction với nghiệp vụ.

### 2.2. Hiện trạng đã kiểm chứng tại baseline `e6be3e9d`

| Mã | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| E1 | Không có class `TenantBaseEntity` trong `src/backend`; `ROW LEVEL SECURITY` chỉ xuất hiện trong `plugins/document-template/migrations/V1.0.0__document_template_schema.sql` (16 bảng, dùng `ENABLE`, chưa `FORCE`) | Đã kiểm chứng |
| E2 | `PluginDataExecutor.configureSession` đã dùng `set_config('search_path', ?, true)`, `set_config('app.tenant_id', ?, true)`, `set_config('statement_timeout', ?, true)`; `PluginQueryCompiler` chặn `tenant_id` từ client | Đã kiểm chứng |
| E3 | Core dùng một datasource, pool `max-size=16`, `min-size=2`; chưa có read/write datasource; replica chỉ dùng health check | Đã kiểm chứng |
| E4 | `TenantDatasourceService` tạo 1 schema + 1 login role cho mỗi cặp `(tenantId, pluginKey)` | Đã kiểm chứng |
| E5 | `ErrorCode` là class hằng `public static final String` ở Core (93 hằng) và plugin-sdk (91 hằng); `ApiException` nhận `String code` | Đã kiểm chứng |
| E6 | `PathListStateService`/`parsePathListState` có tại `src/frontend/shared/utils/path-list-state.ts`; 10 file Web + 1 plugin catalog dùng, 0 file Mobile | Đã kiểm chứng |
| E7 | `op:route-change` chỉ đọc `detail.path` tại `web-component-loader.component.ts`; payload chưa có `version/pluginKey/query/params` | Đã kiểm chứng |
| E8 | `ModuleFederationLoader` gọi `container.init({})`; mount Light DOM; CSS plugin chèn `document.head`; chưa có `ViewEncapsulation.ShadowDom` trong source | Đã kiểm chứng |
| E9 | Chưa có outbox/Kafka producer; event hub DB-backed `V7.0.8` relay HTTP retry tối đa 5 lần; mail welcome gửi trong method `@Transactional` trước commit; OTP Redis TTL 900s | Đã kiểm chứng |
| E10 | `office-webapp` chặn cứng 25 MB ở frontend và backend; PDF `/Encrypt` ném `OFFICE_ENCRYPTED_FILE_UNSUPPORTED`; PDF render main thread; Excel đã có worker | Đã kiểm chứng |
| E11 | Không có Playwright/OpenTelemetry; `%test` đặt deployer/image-builder `noop`; `quarkus.mailer.mock=false` ở default, chưa thấy override `%test` | Đã kiểm chứng |
| E12 | Shared component: 39 component; `sharp-button` (`buttonId`), `sharp-input`/`sharp-select` (`inputId`), `drawer` (`panelId`), `table-columns` (`buttonId`, `panelId`), `table` (`tableId`), `pagination` (`paginationId`); `context-menu`, `tab-strip` chưa có input id chuyên biệt; `filter-strip` chỉ có `idPrefix` | Đã kiểm chứng |
| E13 | Root `package.json`: `engines.node >=20`, `packageManager npm@11.12.1`, `private: true`; CLI `private: true`; chưa có `@open-erp/ui-sdk`; Web/Mobile lockfile v3; không có `.nvmrc`/`.node-version` | Đã kiểm chứng |

### 2.3. Điểm không làm lại

Các thành phần sau **đã có** và được kế thừa, không xây mới:

- Tenant GUC cho luồng plugin (`PluginDataExecutor`) — tổng quát hóa cho Core, không thay thế.
- RLS precedent của `document-template` — tham khảo cú pháp policy, bổ sung `FORCE`/role/whitelist.
- `PathListStateService` — mở rộng contract và độ phủ, không tạo cơ chế list state thứ hai.
- Event hub DB-backed — đánh giá mở rộng thành outbox ở Tranche 2, không phủ nhận.
- `ResponseKey` enum TypeScript — tiền lệ parity enum cho `ErrorCode`.
- API `buttonId`/`panelId`/`inputId`/`tableId`/`paginationId` ở 6 component — hoàn thiện theo cùng khuôn mẫu.

## 3. Mục tiêu và nguyên tắc thiết kế

### 3.1. Mục tiêu

| Mã | Mục tiêu | Thước đo |
| :--- | :--- | :--- |
| O1 | Dữ liệu tenant được bảo vệ tại CSDL, không chỉ bằng code | Truy vấn thiếu tenant context trả 0 dòng; `INSERT` chéo tenant bị từ chối |
| O2 | Luồng đọc/ghi mở rộng được và kiểm soát phình schema | Read/write datasource tách biệt; PgBouncer transaction pooling; có mô hình tier |
| O3 | Plugin Data Gateway scale độc lập | Ít nhất 2 replica; contract gRPC tương thích ngược |
| O4 | Nhất quán ngoài transaction và cache tập trung | Outbox cùng transaction; retry/DLQ; cache invalidation có tenant |
| O5 | Micro-frontend giảm bundle, cô lập style | Shared singleton theo major; Open Shadow DOM + CSS variables |
| O6 | Hợp đồng UI/API thống nhất | Một List State; route-change v2; `ErrorCode` enum; `#id`; Node/SDK |
| O7 | office-webapp xử lý tài liệu thật | PDF mã hóa/tệp lớn; không treo main thread |
| O8 | Lấp khoảng trống kiểm thử/giám sát | Playwright dual-mode; smoke K8s/OCI; OTel |

### 3.2. Nguyên tắc thiết kế

| Mã | Nguyên tắc | Diễn giải |
| :--- | :--- | :--- |
| P1 | **Tenant isolation fail-closed** | Thiếu hoặc sai tenant context phải dẫn tới 0 dòng/từ chối, không bao giờ fallback sang truy vấn không lọc. Tenant context chỉ lấy từ token/phiên đã xác thực; `tenant_id` client gửi bị bỏ qua hoặc từ chối. |
| P2 | **Bảo vệ đa lớp** | RLS ở CSDL là lớp cuối; code filter và RBAC vẫn giữ. Không lớp nào được phép nới lỏng lớp khác. |
| P3 | **Tương thích và chuyển tiếp** | Mọi contract đổi phải có cửa sổ tương thích (route-change v1, `ErrorCode` string cũ, Light DOM, datasource cũ). Breaking change phải có feature flag/rollback. |
| P4 | **Migration tăng dần, không big-bang** | Add cột nullable → backfill theo lô → constraint `NOT VALID`/`VALIDATE` → `NOT NULL` → bật RLS → monitor → siết. Mỗi bước có rollback. |
| P5 | **Một nguồn sự thật** | Danh mục bảng RLS, enum `ErrorCode`, List State, cấu hình Node đều có một nguồn và test kiểm tra lệch. |
| P6 | **Định tuyến tường minh** | Read/write datasource được chỉ định rõ tại nơi dùng; không giả định annotation `readOnly` tự định tuyến replica. |
| P7 | **Đo trước, chốt sau** | Ngưỡng hiệu năng/lag/sampling chỉ đặt sau khi đo trên PostgreSQL thật; tài liệu ghi rõ phần chưa kiểm chứng. |
| P8 | **Ranh giới Core/Plugin** | Core chỉ Auth, Account/Org, RBAC, Data Scoping, Plugin Manager. Nghiệp vụ ở plugin; giao tiếp liên plugin qua gRPC/Kafka/Core Internal Proxy, cấm REST chéo. |

## 4. Kiến trúc giải pháp tổng thể

```mermaid
flowchart TB
    subgraph Client["Trust boundary: client (không tin tenant_id)"]
        WEB["Web Angular"]
        MOB["Mobile Ionic"]
        PLG["Plugin UI (WC/MF)"]
    end

    subgraph Core["Core Quarkus (IAM, Platform, RBAC, Data Scoping, Plugin Manager)"]
        SEC["AccessTokenVerifier + SecurityContextService"]
        GUC["Tenant GUC filter/interceptor"]
        API["REST API + 4 response templates"]
        ROUTE["Read/Write routing"]
        GRPC["PluginDataGrpcService (Tranche 1 giữ nguyên)"]
    end

    subgraph Data["Data tier"]
        PBW["PgBouncer (transaction pooling)"]
        PBR["PgBouncer read (tuỳ chọn)"]
        PGW[("PostgreSQL primary")]
        PGR[("PostgreSQL replica")]
        REDIS[("Redis")]
    end

    WEB --> SEC
    MOB --> SEC
    PLG --> SEC
    SEC --> GUC --> API
    API --> ROUTE
    ROUTE -->|write| PBW --> PGW
    ROUTE -->|read có khai báo| PBR --> PGR
    API --> REDIS
    GRPC --> PGW
```

**Đã triển khai:** client → Core REST; Core → PostgreSQL primary; `PluginDataExecutor` đặt GUC theo connection.
**Đề xuất Tranche 1:** thêm tenant GUC cho request Core, RLS + role runtime, read datasource có khai báo, PgBouncer trước primary/replica.
**Chưa triển khai:** tách Gateway (Tranche 2), outbox/Kafka (Tranche 2), Shadow DOM (Tranche 3), Database-per-Tenant (Tranche 3), OTel (Tranche 3).

## 5. Quyết định tóm tắt

| Mã | Quyết định | Trạng thái | Tài liệu chi tiết |
| :--- | :--- | :--- | :--- |
| D1 | Bật RLS cho bảng Core tenant-scoped; `FORCE ROW LEVEL SECURITY`; role runtime `openerp_app` không phải owner, `NOBYPASSRLS`; policy dùng hàm `op_current_tenant()` đọc `current_setting('app.tenant_id', true)`; whitelist platform-global có review | Đề xuất | [ADR-S19-001](./03_ADR-S19-001_rls_session_tenant_guc.md), [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) |
| D2 | `TenantBaseEntity` là `@MappedSuperclass` bắt buộc `tenant_id UUID NOT NULL`; entity platform-global không kế thừa; test kiến trúc chặn entity/bảng thiếu `tenant_id` | Đề xuất | [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) |
| D3 | Tenant GUC đặt trong transaction hiện tại bằng `set_config('app.tenant_id', ?, true)`; không dùng `SET` session-level; cơ chế gắn vào transaction phải được spike và chứng minh bằng test connection reuse + PgBouncer | Đề xuất (cơ chế cần spike) | [ADR-S19-001](./03_ADR-S19-001_rls_session_tenant_guc.md) |
| D4 | Tách datasource `write` (mặc định) và `read`; định tuyến tường minh qua `ReadQueryExecutor` cho danh sách API được chỉ định; read-your-writes bằng `WriteTracker` request-scoped + replica-lag guard | Đề xuất | [ADR-S19-002](./04_ADR-S19-002_read_write_datasource_pgbouncer.md) |
| D5 | PgBouncer transaction pooling; `SET LOCAL`/`set_config(..., true)`; JDBC `prepareThreshold=0` trong Tranche 1; không dùng session state | Đề xuất | [ADR-S19-002](./04_ADR-S19-002_read_write_datasource_pgbouncer.md) |
| D6 | `ErrorCode` là enum Java ở Core và plugin-sdk, `@JsonValue` trả `name()`; enum TypeScript parity; `ApiException` giữ overload `String` cho code do plugin định nghĩa; test parity Java–Java (reflection) + Java–TS (CI script) | Đề xuất | [ADR-S19-003](./05_ADR-S19-003_error_code_enum.md), [DES-API-S19-001](../06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md) |
| D7 | Mở rộng `PathListStateService`/`parsePathListState` trong `@shared`; URL là nguồn sự thật; giữ encoding path hiện hữu cho 10 màn hình Web, bổ sung encoding query cho Mobile/plugin; `op:route-change` v2 có `version/pluginKey/path/query/params/source`, host validate/allowlist và chấp nhận v1 | Đề xuất | [ADR-S19-004](./06_ADR-S19-004_shared_list_state_route_change.md), [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md) |
| D8 | Gateway/outbox/DBT/MFE/PDF/OTel giữ ở roadmap có điều kiện; không thiết kế chi tiết khi Q tương ứng chưa trả lời | Đề xuất | [SOL-S19-002](./02_SOL-S19-002_tranche_2_3_roadmap.md) |

## 6. Mapping 8 nhóm → item → AC → tài liệu

| Nhóm | Chủ đề | FEAT | TASK/REFACTOR | AC | Tranche | ADR/DES |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| G1 | RLS + `TenantBaseEntity` + tenant GUC | FEAT-54 | TASK-554, TASK-555, TASK-556 | AC-S19-01..04 | 1 | ADR-S19-001; DES-DB-S19-001; DES-ARCH-S19-001 |
| G2 | Read/Write datasource + PgBouncer | FEAT-55 | TASK-557, TASK-558 | AC-S19-05..07 | 1 | ADR-S19-002; DES-DB-S19-001; DES-ARCH-S19-001 |
| G2 | Database-per-Tenant cho tenant lớn | FEAT-56 | TASK-559, TASK-560 | AC-S19-08 | 3 | SOL-S19-002 |
| G3 | Plugin Data Gateway độc lập | FEAT-57 | TASK-561, TASK-562 | AC-S19-09..12 | 2 | SOL-S19-002 |
| G4 | Outbox + Kafka retry/DLQ + cache invalidation | FEAT-58 | TASK-563, TASK-564, TASK-565 | AC-S19-13..16 | 2 | SOL-S19-002 |
| G5 | Shared MFE runtime + Open Shadow DOM | FEAT-59 | TASK-566, TASK-567 | AC-S19-17..19 | 3 | SOL-S19-002 |
| G6 | List State + `op:route-change` v2 | FEAT-60 | REFACTOR-2, TASK-568 | AC-S19-20..21 | 1 | ADR-S19-004; DES-UI-S19-001 |
| G6 | `ErrorCode` enum | FEAT-61 | REFACTOR-1 | AC-S19-22 | 1 | ADR-S19-003; DES-API-S19-001 |
| G6 | `#id` shared component, Node, publish SDK | FEAT-62 | REFACTOR-3, TASK-569, TASK-570 | AC-S19-23..25 | 2 | SOL-S19-002; DES-UI-S19-001 (phần `#id`) |
| G7 | PDF worker/WASM/server fallback | FEAT-63 | TASK-571, TASK-572 | AC-S19-26..28 | 3 | SOL-S19-002 |
| G8 | Playwright, smoke K8s/OCI, OTel | FEAT-64 | TASK-573, TASK-574, TASK-575 | AC-S19-29..32 | 3 | SOL-S19-002 |

> PM đã tạo file item tương ứng trong `07_items/` tại baseline `e6be3e9d`; bảng trên là mapping ID và trạng thái item (xem Danh mục ID tại reading guide). Các item Tranche 1 đang `Blocked` chờ `CONF-S19-001` và design review.

### 6.1. Mapping AC Tranche 1 → thiết kế → cách QA kiểm

| AC | Thiết kế | Item dự kiến | Cách QA kiểm |
| :--- | :--- | :--- | :--- |
| AC-S19-01 | DES-DB mục 4–5; ADR-001 mục 2 | FEAT-54, TASK-555, TASK-556 | JUnit 5 + RestAssured trên PostgreSQL thật: seed 2 tenant A/B; không GUC → 0 dòng; GUC A → chỉ A; `INSERT` tenant B → bị từ chối |
| AC-S19-02 | DES-ARCH mục 6; ADR-001 mục 2.4 | FEAT-54, TASK-555, TASK-556 | Test 2 request liên tiếp trên cùng connection; sau commit/rollback GUC rỗng; request thiếu tenant trả 4xx `TENANT_CONTEXT_REQUIRED` |
| AC-S19-03 | DES-DB mục 3 | TASK-554 | Test kiến trúc quét entity + migration; entity/bảng tenant-scoped thiếu `tenant_id` làm build fail |
| AC-S19-04 | DES-DB mục 2 và 4.4 | TASK-554, TASK-555 | Test request tenant thường không đọc được bảng/dòng tenant khác; whitelist có review |
| AC-S19-05 | DES-DB mục 7; ADR-002 mục 2 | FEAT-55, TASK-557 | Ghi qua `write`; đọc qua `read` (profile replica) thấy dữ liệu; health báo riêng primary/replica |
| AC-S19-06 | DES-ARCH mục 4.1; ADR-002 mục 2.4 | TASK-557 | Ghi rồi đọc ngay trong cùng request → dữ liệu mới; request mới chấp nhận eventual theo policy |
| AC-S19-07 | DES-DB mục 7.3; ADR-002 mục 2.5 | TASK-558 | Smoke qua PgBouncer 2 transaction liên tiếp, 2 tenant; không lỗi prepared statement; không rò GUC |
| AC-S19-20 | DES-UI mục 2–5 | FEAT-60, REFACTOR-2, TASK-568 | Browser Desktop + Mobile: đổi filter/sort/page → URL đổi; F5/Back/Forward khôi phục; 0 `console.error` |
| AC-S19-21 | DES-UI mục 6 | TASK-568 | Plugin phát v1 và v2; host chấp nhận v1, validate v2; path lạ/plugin mismatch bị chặn |
| AC-S19-22 | DES-API mục 2–8 | FEAT-61, REFACTOR-1 | Build fail khi Java–TS lệch; contract test 4 khuôn mẫu; serialization `UPPER_SNAKE_CASE`; code lạ fallback |

## 7. Trade-off và lý do chọn

| Vấn đề | Phương án A (chọn) | Phương án B (loại/để sau) | Lý do |
| :--- | :--- | :--- | :--- |
| Bảo vệ tenant | RLS + role non-owner + FORCE + whitelist | Chỉ code filter | Code filter đã có và đã từng thiếu; RLS là lớp độc lập với code, fail-closed |
| Tenant GUC | `set_config(..., true)` trong transaction | `SET` session-level | Session-level rò tenant khi pool tái sử dụng connection; không tương thích PgBouncer transaction pooling |
| Read routing | Tường minh qua `ReadQueryExecutor` cho danh sách chỉ định | Annotation magic/`@Transactional(readOnly)` | Hibernate read-only không tự đổi datasource; tường minh dễ kiểm chứng và rollback |
| Replica | Read-your-writes + lag guard | Đọc replica mặc định | Dữ liệu cũ gây sai nghiệp vụ; read-your-writes giữ đúng luồng vừa ghi |
| `ErrorCode` | Enum Java + TS parity + overload tương thích | Giữ String hoặc codegen ngay | Enum là nguồn duy nhất, compiler tìm đủ call site; codegen thêm toolchain chưa cần |
| Route-change | v2 có `version`, chấp nhận v1 | Breaking v2-only | Plugin hiện có gửi `{ path }`; phá ngay sẽ hỏng plugin đang chạy |
| List State | Mở rộng service hiện có, hai encoding | Tạo service mới | 10 màn hình Web đang dùng encoding path; tạo mới là cơ chế thứ hai trái quy định |
| Tranche 1 | Gọn: G1 + read/write + ListState/ErrorCode | Gộp thêm Gateway/outbox | Rủi ro cao, phụ thuộc Q6/Q7 chưa trả lời; làm gọn để mở đường |

## 8. Dependency và thứ tự triển khai

### 8.1. Đồ thị phụ thuộc

```mermaid
flowchart LR
    G1["G1 RLS + GUC"] --> G2A["G2 read/write + PgBouncer"]
    G1 --> G3["G3 Gateway"]
    G1 --> G4["G4 Outbox"]
    G3 --> G4C["G4 cache invalidation từ Gateway"]
    G6A["G6 ListState/route-change v2"] --> G5["G5 Shadow DOM"]
    G6B["G6 ErrorCode enum"] --> G3
    G6C["G6 #id"] --> G8["G8 Playwright"]
    G2A --> G8
    G4 --> G8
    G5 --> G8
    G6A --> G2B["G2 Database-per-Tenant"]
    G3 --> G2B
```

- G1 là nền của G2/G3/G4: mọi luồng dữ liệu phải có tenant context và RLS trước khi tách service hoặc outbox.
- G2 read/write + PgBouncer hoàn tất trước khi đo hiệu năng Gateway/outbox; Database-per-Tenant (G2 phần 3) cần policy G1 và routing G3.
- G3 trước G4 phần cache invalidation "từ Gateway" vì event phát từ Gateway.
- G6 route-change v2 trước G5 (plugin navigation trong Shadow DOM).
- G6 `#id` trước G8 Playwright (selector ổn định).
- G8 phụ thuộc tất cả nhóm còn lại để có luồng E2E đầy đủ.

### 8.2. Điều kiện mở tranche

| Mốc | Điều kiện bắt buộc | Nguồn xác nhận |
| :--- | :--- | :--- |
| Mở Tranche 1 (code) | `CONF-S19-001` được Chủ dự án ký; tối thiểu Q4, Q5, Q12 có câu trả lời; ADR-S19-001/002 và DES Tranche 1 được review kỹ thuật; role runtime và quy trình migration được DevOps xác nhận | CONF + biên bản review (chưa có) |
| Mở Tranche 2 | Tranche 1 QA Pass; Q3, Q6, Q7 có câu trả lời; SOL/ADR Gateway và Outbox được review | TR-S19-001 (chưa tạo) + CONF cập nhật |
| Mở Tranche 3 | Tranche 2 QA Pass; Q1, Q2, Q8, Q9, Q10, Q11 có câu trả lời; registry/CI/OTel và K8s test sẵn sàng | TR + CONF cập nhật + runbook hạ tầng |

## 9. Phạm vi Tranche 1

### 9.1. Trong phạm vi

1. **G1**: RLS bảng Core tenant-scoped; `TenantBaseEntity`; tenant GUC theo transaction; whitelist auth/platform; role runtime non-owner + `FORCE`; test cross-tenant/fail-closed/connection reuse.
2. **G2 một phần**: datasource `write`/`read`; định tuyến đọc tường minh cho danh sách chỉ định; read-your-writes; PgBouncer transaction pooling + smoke.
3. **G6 một phần**: List State `@shared` đủ Web/Mobile/plugin; `op:route-change` v2 + tương thích v1; ổn định ID cho control danh sách.
4. **G6 một phần**: `ErrorCode` enum Core + SDK + enum TS parity; 4 khuôn mẫu response; không còn hằng String làm `ErrorCode` Core.

### 9.2. Ngoài phạm vi Tranche 1

- Tách Plugin Data Gateway (FEAT-57), outbox/Kafka (FEAT-58), Database-per-Tenant (FEAT-56), Shadow DOM/shared runtime (FEAT-59), PDF worker/WASM (FEAT-63), Playwright/K8s smoke/OTel (FEAT-64).
- Retrofit toàn bộ shared component `#id`; publish `@open-erp/cli`/`@open-erp/ui-sdk`.
- Đổi scope/AC Sprint 17/18.
- Bất kỳ thay đổi nào khi `CONF-S19-001` còn Pending.

### 9.3. Đánh giá mức đủ để code (Architect)

| Hạng mục | Đủ để code sau gate? | Phần còn thiếu/điều kiện |
| :--- | :--- | :--- |
| RLS + tenant GUC | **Gần đủ, còn 1 điều kiện kỹ thuật** | Cơ chế gắn GUC vào transaction phải được spike (TASK-555) và chứng minh bằng test connection reuse + PgBouncer trước khi chốt. Danh mục bảng phụ thuộc Q4. |
| `TenantBaseEntity` + test kiến trúc | **Đủ** | Package/class name là đề xuất; Developer có thể triển khai theo DES-DB mục 3. |
| Read/write datasource | **Đủ về contract, phụ thuộc hạ tầng** | Cần Q5 (managed/self-hosted) và môi trường có replica để chạy AC-05; local mặc định read trỏ primary. |
| PgBouncer | **Đủ để dựng, phụ thuộc Q5** | Cần xác nhận phiên bản PgBouncer và cách cấp credential. |
| `ErrorCode` enum | **Đủ** | Cần xác nhận danh sách code dùng chung Core/SDK; code plugin-defined giữ String có chủ đích. |
| List State | **Đủ cho Web + plugin; Mobile phụ thuộc Q14** | Cần chọn màn hình Mobile đại diện (đề xuất `settings/roles`). |
| route-change v2 | **Đủ** | Cần chốt tên trường `source` và hành vi query khi vắng mặt (đã đề xuất tại DES-UI mục 6). |

Kết luận: **Tranche 1 đủ để Developer bắt đầu sau khi gate mở và spike GUC đạt**, trừ màn hình Mobile đại diện (chờ Q14) và môi trường replica (chờ Q5/hạ tầng). Không có hạng mục nào được phép code trước khi `CONF-S19-001` được ký.

## 10. Cross-cutting concerns

### 10.1. Bảo mật và tenant audit

- Tenant context chỉ từ JWT claim `tenant_id`/phiên đã xác thực (`SecurityContextService.currentClaims`); body/query `tenant_id` bị bỏ qua hoặc từ chối.
- Platform token (`platform_role`/`scope=PLATFORM`) không được resolve tenant context; endpoint platform dùng role/whitelist riêng.
- Mọi truy cập platform vào dữ liệu tenant (impersonation, hỗ trợ) phải đi qua endpoint platform có audit; không cấp `BYPASSRLS` cho role runtime.
- Role `openerp_job` có `BYPASSRLS` chỉ dùng cho job có tên (event hub relay, lifecycle), credential riêng, xoay vòng, không dùng cho HTTP.
- Role `openerp_platform` (nếu Q4 chấp thuận) chỉ dùng cho `/api/v1/platform/**` sau khi xác thực platform token; không dùng cho endpoint tenant; mọi truy cập có audit.
- Log không chứa token/mật khẩu/PII; `tenant_id` được phép trong log/metric để điều tra.

### 10.2. Hiệu năng và index

- Policy dùng `tenant_id`; mọi bảng tenant-scoped phải có index bắt đầu bằng `tenant_id` cho truy vấn thường gặp. Audit `pg_indexes` trước/sau.
- RLS thêm predicate vào mọi truy vấn; đo baseline trước/sau trên PostgreSQL thật (NFR-S19-02). Không đặt ngưỡng số khi chưa đo.
- Read replica chỉ có giá trị khi có index và truy vấn được định tuyến; lag guard tránh dữ liệu cũ.

### 10.3. Migration, backup, rollback

- Thứ tự: audit bảng → add cột nullable → backfill theo lô → constraint `NOT VALID` → `VALIDATE` → `NOT NULL` → `ENABLE`/`FORCE` RLS → policy → monitor → siết.
- Backup trước migration lớn; migration có `lock_timeout`/`statement_timeout`; rollback từng bước (xem DES-DB mục 6).
- Không chạy migration RLS trong giờ cao điểm khi chưa có cửa sổ bảo trì.

### 10.4. Kiểm thử

- Backend: JUnit 5 + RestAssured trên PostgreSQL/Redis thật; cấm H2/in-memory. Test RLS phải chạy bằng role `openerp_app` (không phải superuser) — nếu chạy bằng superuser, RLS bị bypass và test vô nghĩa.
- Frontend: không viết `.spec.ts`; QA dual-mode Desktop ≥1280px và Mobile 390x844px, 0 `console.error`.

### 10.5. Observability

- Log/metric có `tenant_id` (không PII): `openerp.tenant_guc_missing_total`, `openerp.rls_zero_rows_total` (nếu đo được), `openerp.read_replica_lag_seconds`, `openerp.read_fallback_total`, `openerp.pgbouncer_pool_wait_seconds`.
- Tranche 1 chưa bật OTel (thuộc FEAT-64); metric qua Micrometer/health check hiện có.

### 10.6. Tương thích Web/Mobile/plugin

- Web: 10 màn hình dùng `PathListStateService` giữ encoding path; không đổi URL hiện hữu.
- Mobile: dùng cùng service với encoding query; màn hình đại diện chờ Q14.
- Plugin: `op:route-change` v1 vẫn chấp nhận; SDK phát v2 khi có; không buộc plugin nâng cấp ngay.
- API: `ErrorCode` enum giữ nguyên chuỗi `UPPER_SNAKE_CASE`; frontend cũ tra cứu i18n theo chuỗi vẫn hoạt động.

## 11. Rủi ro

| Mã | Rủi ro | Tác động | Giảm thiểu | Owner |
| :--- | :--- | :--- | :--- | :--- |
| R1 | RLS chặn nhầm luồng IAM/đăng nhập do whitelist sai | Cao | Whitelist có review; test hồi quy đăng nhập; rollout theo bảng | Architect/Dev |
| R2 | GUC không gắn đúng transaction → fail-closed im lặng (0 dòng) | Cao | Spike + test connection reuse; metric/alert khi thiếu GUC; assert tenant context ở filter | Architect/Dev |
| R3 | Superuser trong test/dev bypass RLS làm test "xanh giả" | Cao | Bắt buộc role `openerp_app`; test khẳng định `current_user` không phải owner | Dev/QA |
| R4 | Backfill bảng lớn khóa bảng | Cao | Batch, `lock_timeout`, cửa sổ bảo trì, backup | Dev/DevOps |
| R5 | PgBouncer prepared statement/session state | Cao | `prepareThreshold=0`, smoke 2 tenant, không session state | Dev/DevOps |
| R6 | Replica lag trả dữ liệu cũ | Trung bình | Read-your-writes, lag guard, route primary khi lag cao | Architect/Dev |
| R7 | `ErrorCode` enum phá build plugin | Trung bình | Overload tương thích, migration theo bước, test 2 phiên bản | Dev |
| R8 | route-change v2 phá plugin cũ | Trung bình | Chấp nhận v1, feature flag theo plugin, test payload cũ/mới | Dev/QA |
| R9 | Tranche 1 quá rộng | Cao | Cắt P2 nếu owner đồng ý; gate rõ; không gộp Tranche 2 | PM/Architect |

## 12. Câu hỏi mở và phần bị chặn

| Mã | Câu hỏi | Ảnh hưởng thiết kế | Phần bị chặn |
| :--- | :--- | :--- | :--- |
| Q1 | Chấp nhận breaking change Shadow DOM/shared runtime? | Feature flag, lộ trình Light/Shadow | FEAT-59, TASK-566/567 |
| Q2 | Ngưỡng và lộ trình Database-per-Tenant | Tier, runbook, tiêu chí chuyển | FEAT-56 |
| Q3 | Registry private và quyền publish | `publishConfig`, scope, CI | FEAT-62, TASK-570 |
| Q4 | Phạm vi RLS và ngoại lệ auth/platform | Danh mục bảng, whitelist, role bypass | FEAT-54, TASK-554/555 (danh mục cuối cùng) |
| Q5 | PgBouncer managed hay self-hosted | Deployment, credential, pool sizing | FEAT-55, TASK-558 |
| Q6 | Phạm vi Gateway (gRPC-only hay cả proxy/fanout) | Ranh giới service, contract | FEAT-57 |
| Q7 | Kafka production, DLQ/retention, người vận hành | Outbox relay, DLT, runbook | FEAT-58 |
| Q8 | PDF mã hóa, lưu mật khẩu, ngưỡng tệp | Worker/WASM/server fallback | FEAT-63 |
| Q9 | Trình duyệt mục tiêu cho OffscreenCanvas | Fallback, test matrix | FEAT-63 |
| Q10 | CI runner, cluster K8s, registry OCI | Smoke pipeline | FEAT-64 |
| Q11 | OTel backend, sampling, PII | Exporter, sampler | FEAT-64 |
| Q12 | Thứ tự tranche và tiêu chí nghiệm thu | Toàn bộ kế hoạch | Tất cả |
| Q13 | Node 20/22/24 | Pin version, CI, SDK | FEAT-62, TASK-569 |
| Q14 | Phạm vi Mobile cho List State | Màn hình đại diện, mức retrofit | FEAT-60 |

Không câu hỏi nào được Architect tự trả lời thay Chủ dự án. Khi có câu trả lời, cập nhật CONF trước, sau đó cập nhật tài liệu này và các DES liên quan, tăng version và ghi lịch sử.

## 13. Bàn giao cho PM

| Hạng mục | Nội dung |
| :--- | :--- |
| File đã tạo | 10 file tại `05_solutions/` và `06_designs/` theo write scope |
| Quyết định chính | D1–D8 tại Mục 5 |
| Contract | DB tại DES-DB; API tại DES-API; UI tại DES-UI |
| Migration/dependency | DES-DB mục 6; dependency tại Mục 8 |
| Item đã tạo | FEAT-54..64; TASK-554..575; REFACTOR-1..3 (PM cấp file tại `07_items/`; Architect không tạo) |
| Rủi ro | Mục 11, ưu tiên R2/R3/R5 |
| QA kiểm | Bảng 6.1 |
| Trạng thái review | Chưa review độc lập; Design ready Pending; code Blocked |

## 14. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo giải pháp tổng thể, quyết định D1–D8, mapping 8 nhóm, phạm vi Tranche 1 và câu hỏi mở | `sdlc-architect` soạn từ CONF/ANL/RAW/BENCH 0.1; chưa review độc lập; gate Pending |
| 1.0 | 2026-12-06 | Chuyển sang Implementation Baseline (Self-reviewed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
