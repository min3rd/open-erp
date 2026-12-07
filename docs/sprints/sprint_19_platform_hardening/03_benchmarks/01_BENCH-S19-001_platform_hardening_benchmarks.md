# Đối Chuẩn Kỹ Thuật — Sprint 19: Gia Cố Nền Tảng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BENCH-S19-001 / Đối chuẩn / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / 2026-12-06 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập |
| Đầu vào | [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) 0.1; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) 0.1; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) / [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |

## 1. Mục đích, phương pháp và giới hạn nguồn

Tài liệu đối chuẩn các cơ chế kỹ thuật được Chủ dự án nêu trong 8 nhóm yêu cầu, rút ra bài học áp dụng cho open-erp, cảnh báo rủi ro và đề xuất hướng quyết định. Đây là **nghiên cứu tài liệu chính thức (desk research)**, không phải kết quả đo đạc trên hệ thống open-erp hay trên hệ thống bên ngoài.

Giới hạn nguồn:

- Ưu tiên tài liệu chính thức của PostgreSQL, PgBouncer, Apache Kafka, Module Federation, MDN, Playwright, OpenTelemetry, Node.js, Kubernetes và OCI.
- Các URL được ghi kèm ngày truy cập 2026-12-06. Tài liệu bên ngoài có thể thay đổi; khi triển khai phải kiểm tra lại phiên bản tương ứng.
- Với nguồn chưa chắc chắn đường dẫn hoặc nội dung, ghi rõ "nguồn official docs, cần kiểm tra lại"; không suy đoán số liệu, benchmark hay giới hạn hiệu năng khi chưa có đo đạc.
- Không sao chép nguyên văn dài từ nguồn; chỉ tóm tắt cơ chế và bài học.

## 2. Bảng đối chuẩn tổng hợp

| Mã | Chủ đề | Nguồn tham khảo | Cơ chế cốt lõi | Bài học cho open-erp | Rủi ro/cảnh báo | Quyết định đề xuất |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| B-S19-01 | PostgreSQL Row Level Security | PostgreSQL docs: `ddl-rowsecurity.html`, `sql-set.html` | Policy theo biểu thức; table owner bypass trừ khi `FORCE`; GUC đọc bằng `current_setting` | Áp RLS cho bảng tenant-scoped; runtime role không phải owner hoặc dùng `FORCE`; set GUC trong transaction | Owner bypass nếu thiếu `FORCE`; policy sai làm chặn IAM; GUC thiếu trả rỗng dễ gây lỗi khó hiểu | Dùng RLS + `FORCE`/role riêng; whitelist bảng platform |
| B-S19-02 | PgBouncer transaction pooling | PgBouncer docs: `features.html`, `config.html` | Transaction mode gán connection theo transaction, không giữ session state | Dùng `SET LOCAL`, tránh session state, cấu hình prepared statement phù hợp | Session state/prepared statement lỗi khi pooling; pool sizing sai gây cạn connection | Dùng transaction pooling; test qua PgBouncer trước khi chuẩn hóa |
| B-S19-03 | Transactional Outbox | microservices.io pattern | Ghi business row + outbox row cùng transaction; relay publish sau | Outbox phải cùng transaction; không dual-write DB + Kafka | Bảng outbox phình, relay tắc; publish ngoài transaction làm mất event | Outbox PostgreSQL + relay; consumer idempotent |
| B-S19-04 | Kafka retry/DLQ | Apache Kafka docs; Spring for Apache Kafka DLT (nguồn official docs, cần kiểm tra lại) | Kafka không có DLQ gốc; retry topic/DLT là quy ước tầng ứng dụng | Thiết kế retry/backoff, DLT, cảnh báo backlog; không giả định exactly-once | Retry vô hạn chặn partition; DLQ không có người vận hành; exactly-once không có | Retry có giới hạn + DLT + metric; idempotency key |
| B-S19-05 | Module Federation shared scope | Module Federation docs: `configure/shared.html`; webpack docs | `shared` khai báo singleton/version; host `init` cung cấp scope | Chia sẻ Angular runtime theo major; `singleton`, `strictVersion`, `requiredVersion` | Version skew làm hỏng DI/change detection; remote cache giữ bản cũ | Shared singleton theo major; chặn khác major có thông báo |
| B-S19-06 | Open Shadow DOM + CSS variables | MDN: Using shadow DOM; Using CSS custom properties | Shadow root cô lập style; CSS custom properties kế thừa qua boundary; slot/event | Theme qua CSS variables; bridge event; không đọc DOM host tùy tiện | Breaking plugin cũ; focus/a11y và thư viện bên thứ ba không hỗ trợ shadow | Open Shadow DOM + design token variables; feature flag |
| B-S19-07 | Playwright dual-mode | Playwright docs: test-projects, emulation, best-practices | Project/fixture theo viewport; device emulation; trace/screenshot | 2 project Desktop/Mobile 390x844; fixture bắt `console.error`; selector `#id` theo chuẩn dự án | Flaky do chờ cố định; selector text/class; thiếu dữ liệu seed | Playwright + 2 project; ảnh nhúng TR canonical |
| B-S19-08 | OpenTelemetry context propagation | OpenTelemetry docs: context-propagation; Quarkus OTel guide | Trace context lan qua HTTP/gRPC/message; span attribute | Propagate qua HTTP, gRPC, Kafka; span có tenant_id, không PII | Context mất qua Kafka nếu thiếu instrumentation; PII/high cardinality tăng chi phí | OTel + W3C Trace Context; sampling theo môi trường |
| B-S19-09 | OffscreenCanvas và Web Worker | MDN: OffscreenCanvas, Using web workers | Render trong worker, chuyển canvas control; giảm block main thread | PDF render/decrypt trong worker; fallback main thread; WASM/server cho tệp lớn | Safari/Firefox hỗ trợ khác; WASM tăng bundle; mật khẩu nằm trong bộ nhớ | Worker + OffscreenCanvas trước; fallback theo Q9 |
| B-S19-10 | Database-per-Tenant | AWS SaaS storage strategies (nguồn official docs, cần kiểm tra lại) | Mô hình silo/pool/bridge; tenant lớn tách database riêng | Tiering theo ngưỡng; runbook migration/backup/health; không mặc định cho mọi tenant | Chi phí vận hành nhiều DB; migration/backup phức tạp; chuyển tier sai | SHARED mặc định; DEDICATED theo tier khi đủ điều kiện |
| B-S19-11 | Node version và package release | Node.js docs: packages `engines`, previous releases | `engines` chỉ là khai báo; lockfile gắn với npm; LTS theo lịch | Một nguồn version; `.nvmrc`/`.node-version`; CI khóa version; Corepack | `engines` chỉ cảnh báo; lockfile/npm lệch; publish nhầm package private | Pin Node LTS; đồng bộ root/CLI/CI; publish private registry |
| B-S19-12 | OCI registry và K8s smoke | OCI distribution spec; Kubernetes Deployment docs | Image push/pull theo digest; rollout status/health | Smoke test thật: build, push, pull, deploy, rollout | Credential registry lộ; cluster test khác production; rollout treo | CI smoke với registry thật + cluster test; lưu log |

## 3. Điểm đặc thù và cảnh báo triển khai

### 3.1. PostgreSQL RLS: owner bypass và fail-closed

- PostgreSQL cho phép bật RLS bằng `ALTER TABLE ... ENABLE ROW LEVEL SECURITY`; **table owner mặc định vẫn bypass policy** trừ khi dùng `ALTER TABLE ... FORCE ROW LEVEL SECURITY`. Vì vậy chỉ bật `ENABLE` là chưa đủ nếu application chạy bằng role owner.
- Thiết kế an toàn: tạo role runtime riêng, không phải owner; hoặc bật `FORCE` cho bảng tenant-scoped; role migration/backfill dùng riêng và có audit.
- Policy nên dùng `tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid`. Khi GUC chưa set, `current_setting(..., true)` trả `NULL`; biểu thức so sánh với `NULL` không đúng, nên truy vấn trả 0 dòng (fail-closed). Cần test rõ hành vi này.
- Bảng có cột `tenant_id` cho phép `NULL` (system row) cần policy riêng, không dùng chung policy tenant.
- RLS không thay thế index: policy dùng `tenant_id` nên các truy vấn thường phải có index bắt đầu bằng `tenant_id` để tránh quét bảng.
- Precedent trong repo (`document-template`) dùng `ENABLE` và policy theo GUC; chưa thấy `FORCE`, nên đây là điểm phải quyết tại ADR.

### 3.2. PgBouncer transaction pooling: không có session state

- Transaction pooling gán connection theo transaction; `SET` session-level, prepared statement session-scoped, advisory lock session-scoped và `LISTEN` có thể không còn hiệu lực hoặc ảnh hưởng connection khác.
- Tenant GUC phải đặt bằng `SET LOCAL` hoặc `set_config(..., true)` **bên trong transaction**; khi commit/rollback, giá trị tự hết hiệu lực.
- Prepared statement: tùy phiên bản PgBouncer và driver, cần bật `max_prepared_statements` hoặc dùng unnamed statement; phải kiểm tra phiên bản thực tế trước khi chuẩn hóa.
- Không dùng `SET search_path` session-level cho tenant; nếu cần schema riêng, đặt trong transaction cùng GUC.
- Cần test smoke qua PgBouncer, không chỉ test trực tiếp PostgreSQL, vì lỗi pooling chỉ xuất hiện khi có nhiều transaction/tenant.

### 3.3. Transactional Outbox: cùng transaction, không dual-write

- Outbox giải quyết bài toán "ghi DB và publish message không nguyên tử" bằng cách ghi message vào bảng outbox **trong cùng transaction** với business data; relay đọc bảng và publish sau.
- Nếu ứng dụng gọi HTTP/Kafka publish trực tiếp sau khi commit, vẫn có cửa sổ mất message khi process chết giữa commit và publish.
- Relay có thể là polling worker hoặc CDC (Debezium); open-erp hiện có event hub DB-backed, có thể mở rộng thành outbox nếu đáp ứng thứ tự/idempotency.
- Cần chiến lược dọn outbox (retention/archive) và index theo trạng thái/thời gian để tránh phình bảng.
- Consumer phải idempotent; outbox đảm bảo at-least-once, không đảm bảo exactly-once.

### 3.4. Kafka retry/DLQ: không có DLQ gốc

- Apache Kafka không có khái niệm DLQ mặc định; DLQ/DLT là cách triển khai ở tầng consumer framework (ví dụ Spring for Apache Kafka) hoặc quy ước retry topic.
- Cần phân biệt lỗi tạm thời (retry) và lỗi vĩnh viễn/poison message (DLT); nếu retry vô hạn sẽ chặn partition.
- DLQ phải có người vận hành, công cụ xem/replay, retention và cảnh báo; nếu không, DLQ chỉ là nơi chôn message.
- Không giả định exactly-once; thiết kế idempotent theo `event_id`/`idempotency_key`, partition key theo aggregate để giữ thứ tự.

### 3.5. Module Federation shared scope: singleton và version

- `shared` trong Module Federation cho phép host cung cấp dependency dùng chung; `singleton: true` đảm bảo một instance; `strictVersion`/`requiredVersion` kiểm soát tương thích.
- Angular runtime không thể có hai bản trong cùng trang; nếu mỗi remote mang runtime riêng, có thể lỗi DI, change detection hoặc tăng bundle.
- Chỉ chia sẻ cho plugin cùng major; plugin khác major phải bị chặn hoặc tải runtime riêng có kiểm soát.
- `container.init({})` hiện tại không cung cấp shared scope; cần xây shared scope và test 2 plugin cùng major.
- Cần chiến lược cache/version remote entry; tránh tải nhầm phiên bản sau deploy.

### 3.6. Open Shadow DOM: CSS variables và bridge

- Shadow DOM cô lập style hai chiều; CSS custom properties **kế thừa xuyên shadow boundary**, nên theme nên truyền qua biến `--op-*`.
- `::part` và slot cho phép tùy biến có kiểm soát; event từ shadow root cần `composed: true` nếu muốn nổi ra host; event retargeting làm `event.target` khác với element bên trong.
- Angular có `ViewEncapsulation.ShadowDom` nhưng cần kiểm tra tương thích với plugin web component và CSS toàn cục hiện có.
- Accessibility (focus, aria) và keyboard navigation phải được test trong shadow root; một số thư viện bên thứ ba không hỗ trợ shadow DOM.
- Shadow DOM là breaking change: cần feature flag, chạy song song Light DOM, visual regression và rollback.

### 3.7. Playwright dual-mode: project, fixture và selector

- Playwright khuyến nghị project/fixture theo viewport và device; `devices['iPhone 13']` có viewport 390x844, phù hợp chuẩn Mobile của dự án.
- Dự án yêu cầu selector `#id` ổn định; Playwright best practice thiên về role/label, nhưng quy chuẩn nội bộ ưu tiên `#id`. Có thể kết hợp: `#id` cho phần tử nghiệp vụ, role cho accessibility assertion.
- Fixture nên bắt `console.error`, lưu trace/screenshot khi fail; ảnh nghiệm thu phải nhúng trong `TR-S19-001`, không tạo report thứ hai.
- Tránh `waitForTimeout`; dùng web-first assertion và network idle có kiểm soát để giảm flaky.
- Cần dữ liệu seed và tài khoản test riêng; không dùng dữ liệu production.

### 3.8. OpenTelemetry: propagation và PII

- OTel dùng W3C Trace Context (`traceparent`/`tracestate`) để propagate qua HTTP; với gRPC và Kafka cần instrumentation tương ứng để truyền context trong metadata/header.
- Quarkus có extension OTel; cần cấu hình exporter, sampler, resource attributes.
- Span attribute `tenant_id` hữu ích cho điều tra nhưng là dữ liệu có thể nhạy cảm; không đưa email, tên, số điện thoại, nội dung tài liệu vào span/log.
- Sampling theo môi trường; production có thể dùng tail sampling để giữ trace lỗi/chậm mà không tăng chi phí.
- Cần kiểm chứng trace xuyên Core -> Gateway -> Kafka -> consumer, không chỉ HTTP.

### 3.9. OffscreenCanvas và Web Worker cho PDF

- `OffscreenCanvas` cho phép render trong worker; main thread không bị block. Cần chuyển control từ canvas chính hoặc tạo canvas trong worker.
- Hỗ trợ trình duyệt khác nhau, đặc biệt Safari; phải có fallback main-thread và kiểm tra phiên bản tối thiểu.
- PDF mã hóa: giải mã trong worker giữ mật khẩu ngoài main thread; nhưng mật khẩu vẫn nằm trong bộ nhớ process, cần tránh log/telemetry và cân nhắc zeroization.
- WASM (ví dụ thư viện PDF) có thể tăng dung lượng tải; cần cân nhắc lazy load và license.
- Server-side fallback chỉ nên dùng khi có chính sách upload rõ ràng; tệp nhạy cảm không nên rời máy người dùng nếu không được phép.

### 3.10. Database-per-Tenant: tiering, không mặc định

- Mô hình silo (database riêng) cô lập tốt nhưng tăng chi phí vận hành: migration nhiều DB, backup/restore, monitoring, connection pool.
- Pool (dùng chung DB, schema riêng) và bridge (lai) là lựa chọn trung gian; cần tiêu chí rõ để chuyển tenant.
- Tiêu chí thường dùng: dung lượng, QPS, yêu cầu pháp lý/data residency, hợp đồng SLA, khả năng trả phí.
- Không nên chuyển tenant nhỏ sang DB riêng chỉ vì kỹ thuật; chi phí vận hành có thể lớn hơn lợi ích.
- Cần runbook provisioning, backup, restore, nâng cấp schema và health check riêng cho tenant DEDICATED.

### 3.11. Node version và package release

- `engines` trong `package.json` chỉ là khai báo; npm có thể chỉ cảnh báo tùy cấu hình. Cần `.nvmrc`/`.node-version` và CI pin version thực tế.
- `lockfileVersion` gắn với npm; root không có lockfile nhưng Web/Mobile có lockfile riêng là mô hình monorepo chấp nhận được nếu CI chạy đúng thư mục.
- `packageManager` (Corepack) giúp khóa npm version; cần đồng bộ với lockfile.
- Phát hành private registry cần `publishConfig`, scope, quyền token; CLI hiện `private: true` nên không thể publish.
- `@open-erp/ui-sdk` nên có version riêng, changelog và chính sách breaking change.

### 3.12. OCI registry và K8s smoke

- Smoke test cần build image, push lên registry thật, pull lại (hoặc deploy) và kiểm tra digest; chỉ build local không chứng minh được registry/credential.
- K8s smoke có thể dùng cluster tạm (kind/k3d) hoặc cluster test; cần image pull secret và rollout status.
- Pipeline phải fail khi rollout không hoàn tất hoặc health check lỗi; lưu log/artefact để điều tra.
- Credentials phải lấy từ secret manager, không hardcode trong workflow; token chỉ có quyền push/pull registry test.

## 4. Bài học áp dụng theo nhóm yêu cầu

| Nhóm | Bài học chính | Tham chiếu |
| :--- | :--- | :--- |
| G1 | RLS chỉ hiệu lực khi role không owner hoặc `FORCE`; GUC phải set trong transaction và fail-closed | B-S19-01, B-S19-02 |
| G2 | Read/write routing cần chính sách read-your-writes; PgBouncer transaction pooling không giữ session state; DB-per-Tenant theo tier | B-S19-02, B-S19-10 |
| G3 | Tách service phải giữ contract, tenant isolation và khả năng scale độc lập | B-S19-03, B-S19-08 |
| G4 | Outbox cùng transaction; Kafka at-least-once; DLQ là quy ước tầng ứng dụng; consumer idempotent | B-S19-03, B-S19-04 |
| G5 | Shared singleton theo major; Shadow DOM + CSS variables + slot/event bridge; breaking change có flag | B-S19-05, B-S19-06 |
| G6 | Một hợp đồng list state; payload có version; enum parity; `#id` ổn định; Node/package pin | B-S19-07, B-S19-11 |
| G7 | Worker/OffscreenCanvas giảm block; PDF mã hóa cần chính sách bảo mật; fallback theo trình duyệt | B-S19-09 |
| G8 | Playwright dual-mode; OTel propagate qua HTTP/gRPC/Kafka; smoke registry/K8s thật | B-S19-07, B-S19-08, B-S19-12 |

## 5. Điều không áp dụng hoặc cần xác minh

- Không áp dụng nguyên mẫu benchmark hiệu năng từ tài liệu bên ngoài cho open-erp; mọi ngưỡng phải đo trên môi trường thật ở bước DES/QA.
- Chưa xác minh phiên bản PgBouncer, PostgreSQL production và driver JDBC; các khuyến nghị prepared statement cần kiểm tra lại.
- Chưa xác minh mức hỗ trợ OffscreenCanvas trên trình duyệt người dùng thực tế; Q9 quyết định danh sách trình duyệt.
- Chưa xác minh license của thư viện WASM PDF nếu được chọn; cần review pháp lý trước khi tích hợp.
- Chưa xác minh CI platform và registry OCI thực tế; Q10 quyết định.
- Chưa xác minh OTel backend/collector hiện có; Q11 quyết định.
- Các URL đánh dấu "nguồn official docs, cần kiểm tra lại" phải được kiểm tra phiên bản/đường dẫn trước khi dùng làm căn cứ thiết kế.

## 6. Danh mục nguồn tham khảo

Truy cập ngày 2026-12-06. Đường dẫn có thể thay đổi theo phiên bản tài liệu; kiểm tra lại trước khi dùng làm căn cứ thiết kế.

| Mã | URL |
| :--- | :--- |
| B-S19-01 | https://www.postgresql.org/docs/current/ddl-rowsecurity.html ; https://www.postgresql.org/docs/current/sql-set.html |
| B-S19-02 | https://www.pgbouncer.org/features.html ; https://www.pgbouncer.org/config.html |
| B-S19-03 | https://microservices.io/patterns/data/transactional-outbox.html |
| B-S19-04 | https://kafka.apache.org/documentation/ ; https://docs.spring.io/spring-kafka/reference/retrytopic/dlt-strategies.html (nguồn official docs, cần kiểm tra lại) |
| B-S19-05 | https://module-federation.io/configure/shared.html ; https://webpack.js.org/concepts/module-federation/ |
| B-S19-06 | https://developer.mozilla.org/en-US/docs/Web/API/Web_components/Using_shadow_DOM ; https://developer.mozilla.org/en-US/docs/Web/CSS/Using_CSS_custom_properties |
| B-S19-07 | https://playwright.dev/docs/test-projects ; https://playwright.dev/docs/emulation ; https://playwright.dev/docs/best-practices |
| B-S19-08 | https://opentelemetry.io/docs/concepts/context-propagation/ ; https://quarkus.io/guides/opentelemetry |
| B-S19-09 | https://developer.mozilla.org/en-US/docs/Web/API/OffscreenCanvas ; https://developer.mozilla.org/en-US/docs/Web/API/Web_Workers_API/Using_web_workers |
| B-S19-10 | https://docs.aws.amazon.com/whitepapers/latest/multi-tenant-saas-storage-strategies/silo-pool-bridge-models.html (nguồn official docs, cần kiểm tra lại) |
| B-S19-11 | https://nodejs.org/api/packages.html ; https://nodejs.org/en/about/previous-releases |
| B-S19-12 | https://github.com/opencontainers/distribution-spec ; https://kubernetes.io/docs/concepts/workloads/controllers/deployment/ |

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo đối chuẩn 12 chủ đề, bài học và cảnh báo triển khai | BA soạn; chưa review độc lập |
