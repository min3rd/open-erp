# Phân Tích Yêu Cầu — Sprint 19: Gia Cố Nền Tảng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ANL-S19-001 / Phân tích yêu cầu / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / 2026-12-06 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; PM đối soát nguồn |
| Đầu vào | [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) 0.1; goal Chủ dự án 2026-12-06; baseline `develop` commit `e6be3e9d` |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) / [BENCH-S19-001](../03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md) · [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |

## 1. Tóm tắt điều hành và problem statement

### 1.1. Tóm tắt

Sprint 19 gồm 8 nhóm việc nền tảng, chia 3 tranche. Tranche 1 tập trung vào bảo vệ dữ liệu tại CSDL (RLS, tenant GUC), mở rộng luồng đọc/ghi (read/write datasource, PgBouncer) và chuẩn hóa hợp đồng UI/API (List State, route-change, ErrorCode enum) vì đây là các nền tảng mà Tranche 2/3 kế thừa. Tranche 2 tách Plugin Data Gateway và xây outbox/Kafka/cache invalidation; Tranche 3 xử lý Database-per-Tenant, shared MFE runtime/Shadow DOM, PDF worker và E2E/observability.

Tài liệu này phân tích yêu cầu, không thiết kế. Mọi con số trong mục 1.2 là kết quả kiểm tra repo tại baseline, không phải số liệu vận hành production; BA không suy diễn số tenant, dung lượng hay tải thực tế khi chưa có dữ liệu.

### 1.2. Problem statement định lượng bằng bằng chứng repo

| Mã | Vấn đề | Bằng chứng kiểm tra tại baseline `e6be3e9d` | Hệ quả | Nhóm |
| :--- | :--- | :--- | :--- | :--- |
| P1 | Cô lập tenant phụ thuộc code | 0 class `TenantBaseEntity`; `ROW LEVEL SECURITY` chỉ xuất hiện trong 1 file migration của `document-template`; tenant GUC `app.tenant_id` chỉ có trong luồng dữ liệu plugin (`PluginDataExecutor`), không có trong Core IAM/Platform | Một truy vấn Core thiếu `tenant_id` có thể trả dữ liệu tenant khác mà CSDL không chặn | G1 |
| P2 | Một primary, một datasource, schema phình | 1 datasource mặc định, pool `max-size=16`; replica chỉ dùng cho health check; mỗi cặp `(tenant, plugin)` tạo 1 schema + 1 login role | Primary chịu toàn bộ tải đọc; backup/migration/monitoring nặng khi số tenant × plugin tăng | G2 |
| P3 | Gateway nằm trong Core monolith | `PluginDataGrpcService` nằm trong module backend; không có deployment Gateway độc lập trong `deployments/k8s` | Scale dữ liệu plugin đồng nghĩa scale cả IAM/Platform; plugin nặng ảnh hưởng đăng nhập | G3 |
| P4 | Nhất quán ngoài transaction và cache rời rạc | Email welcome gửi trong method `@Transactional` trước commit và service nuốt lỗi SMTP; OTP lưu Redis TTL 900 giây; event hub DB-backed relay HTTP tối đa 5 lần; không có Kafka client trong `pom.xml` | Mail/OTP có thể gửi trước commit hoặc mất khi rollback; sự kiện liên plugin không có retry tập trung; cache mỗi plugin tự xử lý | G4 |
| P5 | MFE lặp runtime và rò rỉ CSS | Host gọi `container.init({})`; mount Light DOM; không có `ViewEncapsulation.ShadowDom` trong source; CSS plugin chèn vào `document.head` toàn cục | Bundle lặp Angular runtime; style plugin ghi đè host/plugin khác | G5 |
| P6 | Phân mảnh UI/SDK và nợ chuẩn | `PathListStateService` có nhưng 10 file Web + 1 plugin dùng, 0 file Mobile; `op:route-change` chỉ đọc `path`; 2 class `ErrorCode` hằng String (Core 93 hằng, SDK có bản riêng); 39 shared component, chỉ 6 component (12 file html/ts) có `buttonId`/`panelId`/`inputId`; chưa có `@open-erp/ui-sdk`; CLI `private: true`; không có `.nvmrc` | Mất trạng thái khi F5/Back; QA không định vị được phần tử; không tái sử dụng ngoài repo; lệch Node giữa dev/CI | G6 |
| P7 | office-webapp giới hạn client-side | Chặn cứng 25 MB ở frontend và backend; PDF có `/Encrypt` bị ném `OFFICE_ENCRYPTED_FILE_UNSUPPORTED`; PDF render trên main thread; chỉ Excel có worker | Không mở được PDF mã hóa/tệp lớn thường gặp; treo UI khi render | G7 |
| P8 | Thiếu E2E, smoke deploy và tracing | 0 dependency Playwright; 0 dependency OpenTelemetry; không thấy cấu hình CI trong repo; `%test` đặt deployer/image-builder `noop`; `quarkus.mailer.mock=false` ở default và chưa thấy override `%test` | Hồi quy UI không bị phát hiện; deploy lỗi phát hiện muộn; không truy vết xuyên dịch vụ | G8 |

### 1.3. Nguyên tắc phân tích: không làm lại phần đã có

BA xác định các phần sau **đã tồn tại** và phải được kế thừa, không xây lại:

| Thành phần đã có | Vị trí | Cách Sprint 19 sử dụng |
| :--- | :--- | :--- |
| `PathListStateService` và `parsePathListState` | `src/frontend/shared/utils/path-list-state.ts` | Mở rộng hợp đồng, bổ sung Mobile/plugin; không tạo cơ chế list state thứ hai |
| Tenant GUC cho luồng plugin | `PluginDataExecutor.configureSession` dùng `set_config(..., true)` | Tái sử dụng cách làm cho Core; bổ sung cho HTTP/gRPC/job |
| RLS precedent | `plugins/document-template/migrations/V1.0.0__document_template_schema.sql` | Tham khảo policy `current_setting('app.tenant_id', true)`; bổ sung `FORCE`/role analysis |
| Event hub DB-backed | `modules/eventhub` + migration `V7.0.8` | Đánh giá mở rộng thành outbox hoặc thay bằng outbox/Kafka; không phủ nhận phần đã có |
| Plugin data compiler chặn `tenant_id` từ client | `PluginQueryCompiler` từ chối `tenant_id` trong query | Giữ nguyên nguyên tắc "tenant do gateway quản lý" khi tách service |
| `buttonId`/`panelId`/`inputId` ở một số component | `sharp-button`, `sharp-input`, `table-columns`, `drawer`... | Hoàn thiện theo cùng khuôn mẫu, không đổi tên input |
| `ResponseKey` enum phía TypeScript (chưa có `ErrorCode` enum) | `src/frontend/shared/enums/response-key.enum.ts` | Dùng làm tiền lệ parity enum; bổ sung `ErrorCode` enum |

## 2. Stakeholders và personas

| Vai trò | Quan tâm chính | Tiêu chí thành công | Liên quan |
| :--- | :--- | :--- | :--- |
| Chủ dự án | Chi phí, rủi ro, lộ trình, quyết định breaking change | 8 nhóm có quyết định, tranche rõ, không vượt ngân sách/thời gian | Tất cả |
| Platform Admin | Cô lập tenant, quản trị platform an toàn, audit | Không có đường đọc chéo tenant; ngoại lệ platform được kiểm soát | G1, G3, G4 |
| Tenant Admin | Dữ liệu tenant chính xác, hiệu năng, không mất trạng thái UI | RLS không làm hỏng nghiệp vụ; list/filter giữ trạng thái | G1, G2, G6 |
| Plugin developer | Contract ổn định, SDK rõ, không phải sửa nhiều khi host đổi | Gateway/route-change/runtime có version và tương thích ngược | G3, G5, G6 |
| QA | Selector ổn định, E2E hai chế độ, bằng chứng | Chọn được `#id`; Playwright chạy Desktop/Mobile; 0 console.error | G6, G8 |
| DevOps/SRE | Deploy, scale, backup, quan sát | Gateway scale độc lập; PgBouncer ổn định; trace và smoke CI | G2, G3, G4, G8 |
| Security/Audit | Không rò dữ liệu, không lộ bí mật tài liệu | RLS fail-closed; PDF password không log; span không PII | G1, G7, G8 |
| Người dùng cuối | Mở tài liệu, thao tác mượt trên Web/Mobile | PDF mã hóa/tệp lớn mở được; UI không treo | G7, G6 |

## 3. Phạm vi

### 3.1. Trong phạm vi Tranche 1

1. **G1 — Tenant isolation tại CSDL**: RLS cho danh mục bảng Core tenant-scoped, `TenantBaseEntity`/cơ chế tương đương, tenant GUC theo transaction, ngoại lệ auth/platform được kiểm soát.
2. **G2 (một phần) — Read/Write datasource và PgBouncer**: tách datasource đọc/ghi, chính sách read-your-writes, PgBouncer transaction pooling. Database-per-Tenant thuộc Tranche 3.
3. **G6 (một phần) — List State và route-change**: hợp đồng List State dùng chung cho Web/Mobile/plugin; payload `op:route-change` v2 có version/pluginKey/query/params.
4. **G6 (một phần) — ErrorCode enum**: chuyển Core và plugin-sdk sang enum, đồng bộ enum TypeScript.

### 3.2. Roadmap Tranche 2

1. **G3 — Plugin Data Gateway độc lập**: tách service stateless, giữ contract gRPC, scale ngang.
2. **G4 — Outbox/Kafka/cache invalidation**: outbox cùng transaction, relay retry/DLQ, consumer idempotent, event cache invalidation qua `plugin-sdk`.
3. **G6 (phần còn lại) — Chuẩn nội bộ và phát hành SDK**: hoàn thiện API `#id` shared component, đồng bộ Node, phát hành `@open-erp/cli` và `@open-erp/ui-sdk`.

### 3.3. Roadmap Tranche 3

1. **G2 (phần còn lại) — Database-per-Tenant cho tenant lớn**: tiering, provisioning, backup/health riêng.
2. **G5 — Shared MFE runtime và Open Shadow DOM**: singleton runtime theo major, Shadow DOM, CSS variables, bridge.
3. **G7 — PDF worker/WASM/server fallback**: giải mã/render PDF ngoài main thread, ngưỡng tệp cấu hình.
4. **G8 — E2E/CI/observability**: Playwright dual-mode, smoke K8s/OCI, OpenTelemetry.

### 3.4. Ngoài phạm vi

- Thay đổi scope/AC của Sprint 17 (`plugin_accounting`) và Sprint 18 (`plugin_project_task`). Hai sprint này chỉ kế thừa contract sau khi Sprint 19 có kết quả.
- Tính năng nghiệp vụ mới, thay đổi quy trình nghiệp vụ, thiết kế lại giao diện người dùng ngoài phạm vi chuẩn hóa nêu trên.
- Chuyển toàn bộ plugin sang Shadow DOM ngay trong một lần; chỉ làm theo feature flag và lộ trình.
- Xây dựng lại event hub hiện có nếu đánh giá cho thấy có thể mở rộng đáp ứng yêu cầu.
- Hạ tầng multi-region, DR toàn cầu, tối ưu chi phí cloud, hoặc thay đổi nhà cung cấp hạ tầng.
- Viết unit test frontend `.spec.ts` (dự án cấm); chỉ dùng E2E browser.

### 3.5. Giả định và ràng buộc

- Giả định A1–A6 tại [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) mục 4.
- Ràng buộc dự án: backend test trên PostgreSQL/Redis thật, cấm H2; UI 100% i18n, Zero-Emoji, `#id` ổn định; một TR canonical; không code khi chưa có CONF và DES.
- Ràng buộc thời gian: Tranche 1 phải gọn để mở đường cho Tranche 2/3; các hạng mục Medium có thể dời nếu owner đồng ý.

## 4. User stories và AC nháp

### 4.1. Bảng tổng hợp

| US | Vai trò | Mong muốn | Truy vết | Tranche | AC |
| :--- | :--- | :--- | :--- | :--- | :--- |
| US-S19-01 | Platform Admin / Chủ dự án | Mọi truy vấn Core tenant-scoped được RLS bảo vệ tại CSDL | G1 | 1 | AC-S19-01..04 |
| US-S19-02 | DevOps/SRE | Tách luồng đọc/ghi, đặt PgBouncer và có lộ trình database riêng cho tenant lớn | G2 | 1 (một phần), 3 | AC-S19-05..08 |
| US-S19-03 | Plugin developer / SRE | Plugin Data Gateway là service stateless độc lập, scale ngang | G3 | 2 | AC-S19-09..12 |
| US-S19-04 | Platform Admin / Developer | Tác vụ phụ chạy qua outbox/Kafka có retry/DLQ, cache invalidation tập trung | G4 | 2 | AC-S19-13..16 |
| US-S19-05 | Plugin developer | Plugin cùng major chia sẻ singleton runtime, cô lập style bằng Shadow DOM | G5 | 3 | AC-S19-17..19 |
| US-S19-06 | Developer / QA | List State, route-change, ErrorCode, `#id`, Node và package được chuẩn hóa | G6 | 1 (một phần), 2 | AC-S19-20..25 |
| US-S19-07 | Người dùng office-webapp | Mở PDF mã hóa và tệp lớn mà không treo trình duyệt | G7 | 3 | AC-S19-26..28 |
| US-S19-08 | QA / DevOps | E2E dual-mode, smoke K8s/OCI và tracing xuyên suốt | G8 | 3 | AC-S19-29..32 |

Ghi chú: G6 có 6 AC (nhiều hơn 3–4 AC/US) vì nhóm này gồm 3 nhóm việc độc lập tương ứng `FEAT-60`, `FEAT-61`, `FEAT-62`; tổng AC toàn sprint vẫn là 32. Nếu PM muốn chuẩn hóa 3–4 AC/US, có thể gộp AC-S19-20 với AC-S19-21 và AC-S19-24 với AC-S19-25, nhưng phải cập nhật item đang tham chiếu các AC này.

### 4.2. US-S19-01 — Bảo vệ dữ liệu tenant tại CSDL

**Câu chuyện:** Là Platform Admin/Chủ dự án, tôi muốn mọi truy vấn Core tenant-scoped được PostgreSQL RLS bảo vệ tại tầng CSDL, để một lỗi code không thể làm rò dữ liệu giữa các tenant.

**Lý do:** Cơ chế hiện tại dựa vào việc service/repository tự lọc `tenant_id`. Chỉ cần một truy vấn quên lọc là rò dữ liệu; RLS tạo lớp bảo vệ thứ hai độc lập với code.

**Truy vết:** G1, P1. **Tranche:** 1. **Ràng buộc:** fail-closed; không chặn auth/platform ngoài danh mục ngoại lệ.

**AC nháp:**

- **AC-S19-01:** Bật RLS cho 100% bảng Core tenant-scoped trong danh mục chốt tại DES-DB-S19-001. Với role runtime không phải owner (hoặc dùng `FORCE ROW LEVEL SECURITY`), trên dữ liệu seed 2 tenant A/B: truy vấn không set tenant GUC trả 0 dòng; set GUC A chỉ trả dữ liệu A; `INSERT` dòng mang `tenant_id` B bị từ chối. Kiểm chứng bằng test JUnit 5 + RestAssured trên PostgreSQL thật.
- **AC-S19-02:** Mọi request Core đã xác thực tenant đặt tenant GUC trong transaction hiện tại bằng `SET LOCAL` hoặc `set_config(..., true)`. Sau commit/rollback, connection trả pool không còn GUC; hai request liên tiếp dùng lại cùng connection không rò dữ liệu. Request thiếu tenant (trừ endpoint auth/platform được whitelist) trả lỗi 4xx theo `ErrorCode` enum và không chạy truy vấn dữ liệu tenant.
- **AC-S19-03:** Có cơ chế bắt buộc `tenant_id` cho entity tenant-scoped mới (`TenantBaseEntity` hoặc tương đương được DES chốt). Test kiến trúc quét entity/migration phát hiện entity/bảng thiếu `tenant_id` và làm build fail; danh sách ngoại lệ platform-global nằm trong cấu hình có review, không hardcode rải rác.
- **AC-S19-04:** Danh sách ngoại lệ auth/platform được liệt kê và kiểm chứng: bảng platform-global không bị policy tenant; nếu có role bypass thì chỉ dùng cho job platform được đặt tên. Test chứng minh request tenant thường không dùng bypass và không đọc được bảng dữ liệu của tenant khác.

**Kiểm chứng Desktop/Mobile:** Không áp dụng trực tiếp (backend/DB); bằng chứng là test tích hợp và kết quả API.

### 4.3. US-S19-02 — Mở rộng luồng đọc/ghi và kiểm soát schema

**Câu chuyện:** Là DevOps/SRE, tôi muốn tách luồng đọc/ghi và đặt PgBouncer trước PostgreSQL, đồng thời có lộ trình database riêng cho tenant lớn, để giảm tải primary và kiểm soát phình schema.

**Lý do:** Một datasource duy nhất và pool 16 connection không đủ khi số tenant/plugin tăng; mỗi tenant × plugin tạo schema/role riêng làm nặng vận hành.

**Truy vết:** G2, P2. **Tranche:** 1 cho read/write + PgBouncer; 3 cho Database-per-Tenant.

**AC nháp:**

- **AC-S19-05:** Quarkus cấu hình read datasource và write datasource độc lập; mọi thao tác ghi dùng write; health check báo riêng primary/replica. Test trên PostgreSQL thật (bật replica profile nếu môi trường có) chứng minh ghi vào primary và đọc được từ replica.
- **AC-S19-06:** Danh sách API đọc được chỉ định dùng read datasource. Với thao tác ghi ngay trước đó, API đọc trả dữ liệu mới theo chính sách read-your-writes (đọc primary trong cửa sổ chờ hoặc cơ chế tương đương); test end-to-end trên PostgreSQL thật, không có dữ liệu cũ gây sai nghiệp vụ.
- **AC-S19-07:** PgBouncer transaction pooling chạy trước PostgreSQL trong môi trường deploy. Ứng dụng không dùng session state ngoài transaction (`SET` session, prepared statement session-scoped, advisory lock session-scoped). Smoke test qua PgBouncer với 2 transaction liên tiếp và 2 tenant; tài liệu hóa pool mode và tham số.
- **AC-S19-08:** Có mô hình tier tenant (`SHARED`/`DEDICATED`) và route datasource tương ứng. Tenant `DEDICATED` dùng database riêng theo runbook provisioning/backup/health; test trên một tenant mẫu; tiêu chí chuyển tier được ghi trong ADR.

**Kiểm chứng Desktop/Mobile:** Không áp dụng (hạ tầng/backend). AC-S19-05..07 kiểm bằng test tích hợp và smoke deploy; AC-S19-08 kiểm bằng runbook + test tenant mẫu.

### 4.4. US-S19-03 — Tách Plugin Data Gateway

**Câu chuyện:** Là plugin developer/SRE, tôi muốn Plugin Data Gateway là dịch vụ stateless độc lập, để scale ngang mà không kéo theo Core monolith.

**Lý do:** Luồng dữ liệu plugin hiện nằm trong cùng process với IAM/Platform; một plugin nặng có thể làm chậm đăng nhập và quản trị tenant.

**Truy vết:** G3, P3. **Tranche:** 2. **Ràng buộc:** giữ contract `PluginDataServiceGrpc`, tenant isolation và idempotency.

**AC nháp:**

- **AC-S19-09:** Plugin Data Gateway là service/deployment riêng, stateless và scale được ít nhất 2 replica. Plugin-sdk trỏ tới Gateway qua cấu hình, không hardcode URL; không có state cục bộ ảnh hưởng correctness.
- **AC-S19-10:** Gateway xác thực service identity và lấy tenant từ service token; từ chối `tenant_id` trong query payload; khi cấu hình cho phép metadata, tenant phải khớp mTLS role. Giữ nguyên idempotency và 4 khuôn mẫu lỗi hiện có. Test cross-tenant, token hết hạn và quyền descriptor.
- **AC-S19-11:** Scale hoặc restart Gateway không làm mất phiên plugin đang chạy; lỗi Gateway không làm sập API Core (degrade/circuit). Test dừng 1 replica trong lúc có request và kiểm tra phục hồi.
- **AC-S19-12:** Contract gRPC tương thích ngược trong cùng major: plugin build bằng SDK cũ chạy với Gateway mới và ngược lại; có test 2 phiên bản và tài liệu migration.

**Kiểm chứng Desktop/Mobile:** Không áp dụng (backend/hạ tầng); kiểm bằng contract test, test scale và log/metric.

### 4.5. US-S19-04 — Nhất quán ngoài transaction và cache invalidation

**Câu chuyện:** Là Platform Admin/Developer, tôi muốn tác vụ phụ (mail/OTP/cache invalidation) chạy qua outbox/Kafka có retry/DLQ, để không mất nhất quán ngoài transaction và không còn cache cũ.

**Lý do:** Email/OTP đang nằm trong hoặc sát transaction DB; mỗi plugin tự quản lý cache, dễ bỏ sót invalidation hoặc xóa nhầm tenant.

**Truy vết:** G4, P4. **Tranche:** 2. **Ràng buộc:** outbox cùng transaction; consumer idempotent; cache key có tenant.

**AC nháp:**

- **AC-S19-13:** Outbox record được ghi cùng transaction DB với nghiệp vụ. Rollback thì không có event; commit thì có đúng một event. Kiểm chứng bằng test PostgreSQL thật (rollback và commit).
- **AC-S19-14:** Relay publish Kafka at-least-once có retry/backoff; sau ngưỡng lỗi chuyển DLQ/DLT; consumer idempotent theo `event_id`/`idempotency_key`. Test gửi trùng không tạo hiệu ứng hai lần; có metric/log backlog và DLQ.
- **AC-S19-15:** Email OTP/welcome và thông báo không gửi trong transaction DB; phát qua outbox/async sau commit; OTP Redis chỉ hiệu lực sau khi nghiệp vụ commit. Test rollback không gửi mail, commit gửi đúng một lần; cấu hình mailer cho profile test được xác nhận tường minh.
- **AC-S19-16:** Cache invalidation event phát từ Gateway/plugin-sdk mang `tenant_id` và namespace/key; plugin subscribe và chỉ invalidate cache tenant mình. Test 2 tenant không xóa chéo cache.

**Kiểm chứng Desktop/Mobile:** Không áp dụng trực tiếp; kiểm bằng test tích hợp, test Kafka/consumer và log/metric.

### 4.6. US-S19-05 — Shared runtime và Shadow DOM cho micro-frontend

**Câu chuyện:** Là plugin developer, tôi muốn plugin cùng major chia sẻ singleton Angular runtime và cô lập style bằng Shadow DOM + CSS variables, để giảm bundle và chấm dứt xung đột CSS.

**Lý do:** Mỗi plugin đang đóng gói runtime riêng và mount Light DOM; style chèn toàn cục gây ghi đè khó truy vết.

**Truy vết:** G5, P5. **Tranche:** 3. **Ràng buộc:** breaking change có feature flag và giai đoạn tương thích.

**AC nháp:**

- **AC-S19-17:** Host chia sẻ singleton Angular runtime cho plugin cùng major qua shared scope; hai plugin cùng major chạy đồng thời không nạp runtime trùng; plugin khác major bị từ chối với mã lỗi i18n. Kiểm chứng bằng build và chạy thực tế.
- **AC-S19-18:** Khi plugin khai báo `isolation=shadow`, host mount Open Shadow DOM: CSS plugin không rò ra host và ngược lại; theme truyền qua CSS variables; slot/event bridge hoạt động theo hợp đồng. Kiểm chứng Desktop >= 1280px và Mobile 390x844px, 0 `console.error`.
- **AC-S19-19:** Plugin cũ dùng Light DOM vẫn chạy trong giai đoạn chuyển tiếp qua feature flag; rollback về Light DOM không mất dữ liệu và không đổi route. Tài liệu hóa breaking change và điều kiện bỏ flag.

**Kiểm chứng Desktop/Mobile:** Có. AC-S19-18 bắt buộc QA Dual-Mode; AC-S19-17/19 kiểm bằng build/runtime và regression plugin.

### 4.7. US-S19-06 — Chuẩn hóa UI, enum và SDK nội bộ

**Câu chuyện:** Là developer/QA, tôi muốn List State, route-change payload, `ErrorCode` enum, `#id`, Node và package SDK được chuẩn hóa, để giảm phân mảnh và nợ chuẩn nội bộ.

**Lý do:** List State chỉ phủ Web; route-change thiếu metadata; ErrorCode có hai bản hằng String; nhiều shared component thiếu API `#id`; Node/package chưa đủ điều kiện phát hành.

**Truy vết:** G6, P6. **Tranche:** 1 cho List State/route-change/ErrorCode; 2 cho `#id`/Node/package.

**AC nháp:**

- **AC-S19-20:** List State dùng chung `@shared` cho Web, Mobile và plugin với hợp đồng `filter`/`sort`/`page`/`pageSize`/`mode`/`id`. URL là nguồn sự thật, đồng bộ hai chiều; F5, Back, Forward giữ trạng thái trên Desktop và Mobile; 0 `console.error`.
- **AC-S19-21:** Payload `op:route-change` v2 có `version`, `pluginKey`, `path`, `query`, `params`; host validate/sanitize trước khi điều hướng. Plugin cũ gửi `{ path }` vẫn được chấp nhận trong giai đoạn chuyển tiếp. Test navigation kèm query và path lạ.
- **AC-S19-22:** `ErrorCode` là enum Java ở Core và plugin-sdk, đồng bộ 1-1 với enum TypeScript; API trả code `UPPER_SNAKE_CASE` đúng 4 khuôn mẫu. Build/test fail nếu Java và TypeScript lệch; không còn hằng String làm `ErrorCode`.
- **AC-S19-23:** Mọi shared component trong danh sách chốt có input `buttonId`/`panelId`/`inputId` forward xuống đúng một phần tử native; QA chọn được bằng `#id` trên Desktop và Mobile. Component chưa hỗ trợ được liệt kê kèm lộ trình.
- **AC-S19-24:** Node version đồng bộ giữa root, CLI và lockfile; có `.nvmrc` hoặc `.node-version` và `engines` khớp; CI dùng đúng version; `npm ci` pass cho Web, Mobile và CLI.
- **AC-S19-25:** `@open-erp/cli` và `@open-erp/ui-sdk` publish được lên private registry; cài từ registry và chạy được; package có `version`/`publishConfig`; CLI không còn `private: true`; có tài liệu release.

**Kiểm chứng Desktop/Mobile:** AC-S19-20/21/23 bắt buộc Desktop và Mobile 390x844; AC-S19-22/24/25 kiểm bằng build/test/CI.

### 4.8. US-S19-07 — PDF mã hóa, tệp lớn và render ngoài main thread

**Câu chuyện:** Là người dùng office-webapp, tôi muốn mở PDF mã hóa và tệp lớn mà không treo trình duyệt, để làm việc với tài liệu thật trong ERP.

**Lý do:** Hợp đồng, biên bản, hồ sơ thường có mật khẩu hoặc dung lượng lớn; chặn cứng 25 MB và render trên main thread làm gián đoạn công việc.

**Truy vết:** G7, P7. **Tranche:** 3. **Ràng buộc:** mật khẩu không log/telemetry; có fallback theo trình duyệt.

**AC nháp:**

- **AC-S19-26:** PDF render chạy trong Web Worker + OffscreenCanvas khi trình duyệt hỗ trợ; main thread không bị block; có fallback main-thread khi không hỗ trợ. Test với tệp lớn và đo phản hồi UI.
- **AC-S19-27:** PDF mã hóa: người dùng nhập mật khẩu, giải mã trong worker hoặc server fallback theo quyết định Q8; sai mật khẩu trả lỗi i18n chuẩn; mật khẩu không lưu, không log, không telemetry. Test tệp mã hóa.
- **AC-S19-28:** Ngưỡng tệp lớn có cấu hình (giá trị do Q8 quyết định); luồng xử lý có tiến trình/hủy và không treo UI; test tệp vượt ngưỡng qua worker/WASM/server fallback; giới hạn 25 MB cũ được thay bằng cấu hình và thông báo i18n.

**Kiểm chứng Desktop/Mobile:** Có. Desktop >= 1280px và Mobile 390x844px; kiểm cả trường hợp trình duyệt không hỗ trợ OffscreenCanvas.

### 4.9. US-S19-08 — E2E, smoke deploy và tracing

**Câu chuyện:** Là QA/DevOps, tôi muốn E2E dual-mode, smoke K8s/OCI và tracing xuyên suốt, để phát hiện hồi quy UI và rút ngắn thời gian xử lý sự cố.

**Lý do:** Dự án không có unit test frontend; plugin tăng nhanh nhưng không có lưới E2E. Deploy và tracing chưa được kiểm chứng end-to-end.

**Truy vết:** G8, P8. **Tranche:** 3. **Ràng buộc:** Playwright chọn theo `#id`; một TR canonical; span không PII.

**AC nháp:**

- **AC-S19-29:** Playwright có ít nhất 2 project: Desktop >= 1280px và Mobile 390x844px; selector chỉ dùng `#id` ổn định; 0 `console.error`; ảnh nghiệm thu nhúng trong `TR-S19-001` (không tạo test report thứ hai).
- **AC-S19-30:** CI smoke build image, push/pull OCI registry thật, deploy lên K8s test và kiểm tra rollout/health; pipeline fail nếu lỗi; log/artefact được lưu.
- **AC-S19-31:** OpenTelemetry propagate context qua HTTP, gRPC và Kafka; span có `tenant_id` nhưng không có PII; sampling cấu hình được; kiểm chứng bằng backend OTel đã chọn.
- **AC-S19-32:** Cấu hình `%test` được rà soát và tài liệu hóa: deployer/image-builder `noop` chỉ dùng cho unit/integration và không dùng chứng minh deploy; smoke test K8s/OCI chạy ngoài `noop`; mailer profile test được đặt mock/giả tường minh, không phụ thuộc SMTP ngoài; không test nào gửi mail thật.

**Kiểm chứng Desktop/Mobile:** AC-S19-29 bắt buộc cả hai chế độ; AC-S19-30/31/32 kiểm bằng CI, trace backend và cấu hình.

## 5. Business rules

| Mã | Nhóm | Quy tắc | Cách kiểm chứng | Truy vết |
| :--- | :--- | :--- | :--- | :--- |
| BR-S19-01 | Tenant context | Tenant context chỉ lấy từ token/phiên đã xác thực; `tenant_id` do client gửi trong body/query bị bỏ qua hoặc từ chối | Test token tenant A gửi `tenant_id` B; API trả 403/không đổi tenant | G1, G3 |
| BR-S19-02 | Tenant schema | Mọi bảng Core tenant-scoped bắt buộc cột `tenant_id NOT NULL` và nằm trong danh mục RLS chốt tại DES-DB | Test kiến trúc + migration review | G1 |
| BR-S19-03 | RLS policy | Policy dùng `tenant_id = current_setting('app.tenant_id')::uuid`; runtime role không phải owner hoặc bật `FORCE ROW LEVEL SECURITY`; thiếu GUC phải fail-closed | Test cross-tenant, test thiếu GUC | G1 |
| BR-S19-04 | Tenant GUC | Chỉ đặt GUC trong transaction hiện tại (`SET LOCAL`/`set_config(..., true)`); cấm `SET` session-level trên connection pool | Test 2 request liên tiếp trên cùng connection | G1, G2 |
| BR-S19-05 | Platform ngoại lệ | Bảng platform-global (`tenants`, `users`, `plugin_catalog`, audit platform) thuộc danh mục ngoại lệ có review; nếu có role bypass chỉ dùng cho job platform đặt tên | Review cấu hình + test request tenant thường | G1 |
| BR-S19-06 | Read/write routing | Mọi ghi đi primary; đọc có thể đi replica; thao tác cần read-your-writes đọc primary trong cửa sổ chờ hoặc dùng cơ chế tương đương | Test ghi rồi đọc ngay | G2 |
| BR-S19-07 | Pooling | Không dùng session state/advisory lock/prepared statement session-scoped khi chạy transaction pooling; dùng `SET LOCAL` | Smoke test qua PgBouncer, review code | G2 |
| BR-S19-08 | Outbox | Outbox ghi cùng transaction nghiệp vụ; relay at-least-once; consumer idempotent theo `event_id`; DLQ sau ngưỡng lỗi | Test rollback/commit, test trùng lặp | G4 |
| BR-S19-09 | Mail/OTP | Mail/OTP/thông báo không nằm trong transaction DB; phát sau commit; OTP chỉ hiệu lực khi nghiệp vụ đã commit | Test rollback không gửi, commit gửi một lần | G4 |
| BR-S19-10 | Cache key | Cache key và invalidation event phải có `tenant_id` và namespace; plugin chỉ invalidate tenant mình | Test 2 tenant, review key | G4 |
| BR-S19-11 | MFE version | Plugin khai báo major Angular/runtime; host chỉ chia sẻ singleton cho cùng major; khác major bị chặn có thông báo | Build + chạy 2 plugin cùng/khác major | G5 |
| BR-S19-12 | Shadow isolation | Shadow DOM là Open; theme qua CSS variables; plugin không đọc DOM host ngoài slot/event hợp đồng | Visual test + review event bridge | G5 |
| BR-S19-13 | Route payload | Payload `op:route-change` v2 có `version`, `pluginKey`, `path`, `query`, `params`; host validate/sanitize trước navigate | Test payload cũ/mới/path lạ | G6 |
| BR-S19-14 | List state | Một hợp đồng list state dùng chung cho Web/Mobile/plugin; URL là nguồn sự thật; cấm state cục bộ thuần cho filter/sort/page | QA F5/Back/Forward Desktop/Mobile | G6 |
| BR-S19-15 | ErrorCode | `ErrorCode` là enum duy nhất (Core + SDK), code `UPPER_SNAKE_CASE`; enum TS đồng bộ 1-1; cấm hardcode string | Build parity test + API contract test | G6 |
| BR-S19-16 | Package release | Package phát hành có `version`, `publishConfig`, không `private`; Node version một nguồn; CI khóa version | `npm ci`, cài từ registry, review package | G6 |
| BR-S19-17 | Test/observability | Browser test theo `#id`; backend test PostgreSQL/Redis thật; trace propagation bắt buộc; span không PII | QA evidence + CI + trace check | G8 |
| BR-S19-18 | Tài liệu nhạy cảm | PDF mã hóa: mật khẩu không lưu/log/telemetry; ngưỡng tệp cấu hình; server fallback chỉ khi chính sách dữ liệu cho phép | Test tệp mã hóa, log scan, review cấu hình | G7 |

## 6. Luồng end-to-end mức phân tích (Tranche 1)

### 6.1. Luồng Core đọc/ghi với tenant GUC và RLS

**Điều kiện trước:** Người dùng đã đăng nhập, token hợp lệ, tenant đã chọn; endpoint thuộc danh mục cần bảo vệ tenant (không thuộc ngoại lệ auth/platform).

1. Client gọi API kèm access token. Tầng bảo mật xác thực JWT và lấy `tenantId` từ claim/phiên; không đọc `tenant_id` từ body/query.
2. Tầng hạ tầng mở transaction và đặt tenant GUC bằng `SELECT set_config('app.tenant_id', :tenantId, true)` (tương đương `SET LOCAL`).
3. Repository/EntityManager thực thi truy vấn. RLS dùng GUC để lọc; nếu GUC thiếu hoặc sai, kết quả là 0 dòng thay vì toàn bộ dữ liệu.
4. Với endpoint platform/auth được whitelist, policy/role riêng được áp dụng; không set GUC tenant.
5. Commit hoặc rollback; connection trả pool; GUC local tự hết hiệu lực.

**Nhánh lỗi và trạng thái:**

| Tình huống | Hành vi mong đợi |
| :--- | :--- |
| Thiếu tenant context | Trả 401/403 bằng `ErrorCode` enum; không chạy truy vấn dữ liệu tenant |
| Token tenant A truy cập tài nguyên tenant B | 403; không tiết lộ tồn tại tài nguyên |
| GUC thiếu/sai do lỗi hạ tầng | 0 dòng (fail-closed), ghi log/alert; không fallback sang truy vấn không lọc |
| PgBouncer transaction pooling | Không dùng `SET` session; prepared statement được cấu hình phù hợp; test 2 transaction liên tiếp |
| Background job không có tenant | Dùng role/policy platform riêng; không set GUC giả |

```mermaid
sequenceDiagram
    participant C as Client
    participant API as Core API
    participant DB as PostgreSQL (RLS)
    C->>API: Request + access token
    API->>API: Verify token, resolve tenant from claims
    API->>DB: BEGIN; set_config('app.tenant_id', tenant, true)
    API->>DB: Query tenant-scoped tables
    DB-->>API: Rows filtered by RLS policy
    API->>DB: COMMIT (GUC local cleared)
    API-->>C: Response envelope with code
```

**Điểm kiểm chứng:** AC-S19-01, AC-S19-02, AC-S19-07; BR-S19-01..05.

### 6.2. Luồng plugin gọi dữ liệu qua gRPC Gateway

**Điều kiện trước:** Plugin runtime đã được cấp service identity; tenant đã cài plugin; descriptor/query hợp lệ.

1. Plugin runtime gọi `PluginDataServiceGrpc` với service token và tenant context.
2. Gateway xác thực service identity, resolve `pluginKey` + `tenantId`, kiểm tra quyền descriptor và manifest.
3. Gateway mở connection, đặt `search_path` theo schema, `app.tenant_id` và `statement_timeout` trong transaction.
4. Query compiler chèn predicate tenant (hoặc dựa trên schema riêng nhưng vẫn kiểm tra), thực thi và trả rows/total.
5. Với thao tác ghi, `idempotency_key` được kiểm tra để tránh ghi trùng.

**Nhánh lỗi:**

| Tình huống | Hành vi mong đợi |
| :--- | :--- |
| Token sai/hết hạn | `UNAUTHENTICATED` với code chuẩn, không lộ chi tiết |
| Plugin không có quyền descriptor | `PERMISSION_DENIED` |
| `tenant_id` client gửi trong query | Từ chối (giữ nguyên hành vi compiler hiện tại) |
| Tenant mismatch giữa token và descriptor | Từ chối, ghi audit |
| Timeout/statement quá lâu | `DEADLINE_EXCEEDED`/`EXECUTION_FAILED` theo hợp đồng |
| Gateway replica chết | Request được chuyển replica khác; plugin thấy lỗi tạm thời có thể retry idempotent |

**Điểm kiểm chứng:** AC-S19-09..12; BR-S19-01, BR-S19-07, BR-S19-08.

### 6.3. Luồng màn hình danh sách Web/Mobile dùng List State chung

**Điều kiện trước:** Màn hình danh sách có filter/sort/page; route đã khai báo.

1. URL là nguồn sự thật: path hoặc query chứa `filter`, `sort`, `pageSize`, `page`, `id`, `mode`.
2. `parsePathListState` chuẩn hóa giá trị; thiếu hoặc sai thì dùng mặc định, không crash.
3. Component bind `PathListStateService`, gọi API phân trang và render bảng/danh sách.
4. Người dùng đổi filter/sort/page -> router cập nhật URL -> subscription tải lại dữ liệu.
5. F5, Back, Forward khôi phục đúng trạng thái; Mobile dùng cùng service; plugin dùng cùng hợp đồng qua host bridge.

**Nhánh lỗi và trạng thái:**

| Tình huống | Hành vi mong đợi |
| :--- | :--- |
| URL thiếu/sai tham số | Dùng mặc định, không `console.error` |
| API lỗi | Error state i18n, có retry; không mất filter hiện tại |
| Danh sách rỗng | Empty state i18n, phân biệt "không có dữ liệu" và "không khớp filter" |
| F5/Back/Forward | Khôi phục đúng filter/sort/page/mode |
| Mobile 390x844 | Không tràn ngang (`overflow = 0`), touch target >= 40px |

**Điểm kiểm chứng:** AC-S19-20, AC-S19-21; BR-S19-13, BR-S19-14; QA Desktop và Mobile.

### 6.4. Luồng API trả `ErrorCode` enum

**Điều kiện trước:** Service ném lỗi nghiệp vụ; mapper chung xử lý response.

1. Service ném `ApiException` với `ErrorCode` enum (không truyền string).
2. Mapper ghi response lỗi đúng khuôn mẫu: `success=false`, `code` `UPPER_SNAKE_CASE`, `message` key i18n, `params`, `errors[]` với `field`/`code`/`params`.
3. Frontend map `code` sang key i18n; code lạ dùng fallback chung và ghi log (không hiển thị chuỗi kỹ thuật).
4. Build/test parity so sánh enum Java và enum TypeScript; lệch thì fail.

**Nhánh lỗi:**

| Tình huống | Hành vi mong đợi |
| :--- | :--- |
| Code không có trong enum TS | Fallback i18n + log; không crash UI |
| Thiếu `params` | Mapper trả lỗi cấu hình trong test; production dùng message mặc định |
| Enum Java/SDK lệch | Build parity fail |
| API trả sai khuôn mẫu | Contract test fail |

**Điểm kiểm chứng:** AC-S19-22; BR-S19-15; test serialization 4 khuôn mẫu.

## 7. Trường hợp biên

| Mã | Tình huống | Hướng xử lý mong đợi |
| :--- | :--- | :--- |
| EC-S19-01 | Background job platform không có tenant | Dùng role/policy platform riêng; không set GUC giả; có audit |
| EC-S19-02 | Tenant mới chưa có dữ liệu | RLS trả 0 dòng; UI empty state đúng, không lỗi |
| EC-S19-03 | Migration/backfill chạy dưới owner role | Có kế hoạch/role riêng; tránh bypass ngoài ý muốn; test sau migration |
| EC-S19-04 | Connection pool tái sử dụng sau lỗi | GUC local phải reset; test 2 request liên tiếp |
| EC-S19-05 | PgBouncer + prepared statement | Cấu hình đúng; test lỗi "prepared statement already exists" |
| EC-S19-06 | Replica lag | Đọc sau ghi trả cũ; áp dụng read-your-writes cho màn hình quan trọng |
| EC-S19-07 | Outbox event trùng | Consumer idempotent; không tạo hiệu ứng hai lần |
| EC-S19-08 | Kafka down | Outbox backlog tăng; không mất event; alert và retry |
| EC-S19-09 | Plugin khác major | Host chặn có thông báo i18n; không crash toàn trang |
| EC-S19-10 | PDF sai mật khẩu | Lỗi i18n; không log mật khẩu; cho phép thử lại |
| EC-S19-11 | Tệp vượt ngưỡng | Progress/cancel, không treo UI; thông báo ngưỡng |
| EC-S19-12 | `op:route-change` path lạ | Host validate/allowlist; không điều hướng ngoài phạm vi |

## 8. Risk register

| Mã | Loại | Rủi ro | Tác động | Khả năng | Giảm thiểu | Owner | Tranche |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| R-S19-01 | Kỹ thuật | RLS chặn nhầm truy vấn IAM/Platform | Cao | Trung bình | Whitelist ngoại lệ, test hồi quy đăng nhập, rollout theo bảng | Architect/Dev | 1 |
| R-S19-02 | Bảo mật | RLS + PgBouncer transaction pooling rò tenant hoặc lỗi prepared statement | Cao | Trung bình | `SET LOCAL`, role không owner/FORCE, test qua PgBouncer | Architect/DevOps | 1 |
| R-S19-03 | Dữ liệu | Backfill `tenant_id` trên bảng lớn gây khóa bảng/downtime | Cao | Trung bình | Backfill theo lô, constraint `NOT VALID`, cửa sổ bảo trì, backup | Dev/DevOps | 1 |
| R-S19-04 | Dữ liệu | Đọc replica trả dữ liệu cũ | Trung bình | Cao | Chính sách read-your-writes, route đọc quan trọng về primary | Architect/Dev | 1 |
| R-S19-05 | Tiến độ | Tranche 1 quá rộng, trượt gate | Cao | Trung bình | Ưu tiên P0, cắt AC P2 nếu owner đồng ý, gate rõ | PM/BA | 1 |
| R-S19-06 | Tương thích | Tách Gateway phá contract plugin | Cao | Trung bình | Contract test 2 phiên bản, dual-run, SDK version | Architect/Dev | 2 |
| R-S19-07 | Dữ liệu | Outbox/consumer trùng hoặc sai thứ tự | Trung bình | Trung bình | Idempotency key, partition key, test trùng lặp | Dev | 2 |
| R-S19-08 | Vận hành | Kafka/DLQ vượt năng lực vận hành | Trung bình | Cao | Managed Kafka hoặc gate Q7; retention/DLQ runbook | DevOps/Chủ dự án | 2 |
| R-S19-09 | Bảo mật | PDF password lộ qua log/telemetry | Cao | Thấp | Không log/telemetry, zeroization, review code | Dev/Security | 3 |
| R-S19-10 | Giao diện | Shadow DOM phá plugin/theme/a11y | Cao | Trung bình | Feature flag, visual regression, slot/event bridge, rollback | Architect/QA | 3 |
| R-S19-11 | Vận hành | CI/K8s/OCI credentials bị lộ hoặc pipeline không ổn định | Cao | Thấp | Secret manager, token scoped, runner cô lập | DevOps | 3 |
| R-S19-12 | Vận hành | OTel tăng chi phí/hiệu năng | Trung bình | Trung bình | Sampling, retention, đo overhead trước khi bật toàn bộ | DevOps | 3 |
| R-S19-13 | Kỹ thuật | Nâng Node/package phá build | Trung bình | Trung bình | Pin version, CI matrix, `npm ci` | Dev | 2 |
| R-S19-14 | Tiến độ | Retrofit `#id` nhiều component gây hồi quy | Trung bình | Cao | Danh sách ưu tiên, làm tăng dần, QA theo luồng | Dev/QA | 2 |

## 9. Thứ tự tranche, dependency và điều kiện mở khóa

### 9.1. Thứ tự và lý do

| Tranche | Nhóm | Lý do ưu tiên | Dependency |
| :--- | :--- | :--- | :--- |
| 1 | G1, G2 (read/write, PgBouncer), G6 (List State, route-change, ErrorCode) | Là nền bảo vệ dữ liệu và hợp đồng mà các nhóm sau kế thừa; rủi ro cao nhất nếu để muộn | CONF + ADR/DES Tranche 1 |
| 2 | G3, G4, G6 (phần còn lại) | Cần tenant GUC/RLS ổn định trước khi tách Gateway và outbox; SDK/package cần Node/`#id` ổn định | Tranche 1 QA Pass; Q3, Q6, Q7 |
| 3 | G2 (DB-per-Tenant), G5, G7, G8 | Phụ thuộc hạ tầng/registry/OTel và hợp đồng route-change/runtime; rủi ro breaking change cao | Tranche 2 QA Pass; Q1, Q2, Q8, Q9, Q10, Q11 |

### 9.2. Dependency giữa các nhóm

- G1 là nền của G2, G3, G4: mọi luồng dữ liệu phải có tenant context và RLS trước khi tách service/outbox.
- G2 (read/write + PgBouncer) phải hoàn tất trước khi đo hiệu năng Gateway/outbox; DB-per-Tenant (G2 phần 3) cần G1 policy và G3 routing.
- G3 phải xong trước G4 phần cache invalidation "từ Gateway" vì event phát từ Gateway.
- G6 route-change v2 phải xong trước G5 (plugin navigation trong Shadow DOM).
- G6 `#id` phải xong trước G8 Playwright (selector ổn định).
- G8 phụ thuộc tất cả nhóm còn lại để có luồng E2E đầy đủ.

### 9.3. Điều kiện mở khóa

| Mốc | Điều kiện |
| :--- | :--- |
| Mở Tranche 1 | `CONF-S19-001` được Chủ dự án ký; tối thiểu Q4, Q5, Q12 có câu trả lời; ADR-S19-001/002 và DES-DB/API/UI Tranche 1 được review |
| Mở Tranche 2 | Tranche 1 QA Pass; Q3, Q6, Q7 có câu trả lời; SOL/ADR Gateway và Outbox được review |
| Mở Tranche 3 | Tranche 2 QA Pass; Q1, Q2, Q8, Q9, Q10, Q11 có câu trả lời; registry/CI/OTel và môi trường K8s test sẵn sàng |

## 10. Truy vết và phần chưa kiểm chứng

### 10.1. Ma trận truy vết

| Nhóm | RAW | US | AC nháp | BR | Tranche |
| :--- | :--- | :--- | :--- | :--- | :--- |
| G1 | RAW-S19-001 mục 2.1 | US-S19-01 | AC-S19-01..04 | BR-S19-01..05 | 1 |
| G2 | RAW-S19-001 mục 2.2 | US-S19-02 | AC-S19-05..08 | BR-S19-04, 06, 07 | 1 (05..07), 3 (08) |
| G3 | RAW-S19-001 mục 2.3 | US-S19-03 | AC-S19-09..12 | BR-S19-01, 07 | 2 |
| G4 | RAW-S19-001 mục 2.4 | US-S19-04 | AC-S19-13..16 | BR-S19-08..10 | 2 |
| G5 | RAW-S19-001 mục 2.5 | US-S19-05 | AC-S19-17..19 | BR-S19-11, 12 | 3 |
| G6 | RAW-S19-001 mục 2.6 | US-S19-06 | AC-S19-20..25 | BR-S19-13..16 | 1 (20..22), 2 (23..25) |
| G7 | RAW-S19-001 mục 2.7 | US-S19-07 | AC-S19-26..28 | BR-S19-18 | 3 |
| G8 | RAW-S19-001 mục 2.8 | US-S19-08 | AC-S19-29..32 | BR-S19-17 | 3 |

### 10.2. Phần chưa kiểm chứng

- Cấu hình mailer thực tế ở profile `%test`: chưa thấy override `quarkus.mailer.mock`; cần kiểm tra khi triển khai AC-S19-15/32.
- Phiên bản PostgreSQL và role runtime ở production: repo dùng PostgreSQL 16 trong Docker; production chưa xác minh.
- Số lượng tenant/plugin thực tế, dung lượng dữ liệu và tải QPS: không có dữ liệu production trong repo; các ngưỡng phải do Chủ dự án quyết.
- Danh sách plugin đang dùng Module Federation so với Web Component: cần rà soát trước khi lên kế hoạch G5.
- Kích thước bundle thực tế của từng plugin: cần đo ở bước DES/SOL, không suy đoán.
- Nền tảng CI hiện tại (GitHub Actions/GitLab/Jenkins) và registry OCI: chưa có cấu hình trong repo.
- Mức hỗ trợ OffscreenCanvas trên trình duyệt người dùng thực tế: cần Q9 và số liệu truy cập.
- Hiệu năng PDF lớn và chi phí WASM/server fallback: cần benchmark ở Tranche 3.

### 10.3. Điểm cần PM/Architect/Chủ dự án quyết

Xem bảng C-S19-01..12 tại [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) mục 3 và danh sách Q1–Q14 tại [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md).

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo phân tích 8 nhóm, 8 US, 32 AC nháp, 18 BR, luồng Tranche 1, risk và tranche | BA soạn từ RAW-S19-001; chưa review độc lập |
