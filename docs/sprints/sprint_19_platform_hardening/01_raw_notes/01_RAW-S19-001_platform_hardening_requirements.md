# Yêu Cầu Gốc — Sprint 19: Gia Cố Nền Tảng (Tenant Isolation, Dữ Liệu, Gateway, Sự Kiện, Micro-Frontend)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | RAW-S19-001 / Raw notes / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / 2026-12-06 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; PM đối soát nguồn |
| Đầu vào | Goal trực tiếp của Chủ dự án trong phiên chính ngày 2026-12-06; baseline `develop` commit `e6be3e9d`, working tree CLEAN |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [AGENTS.md](../../../../AGENTS.md) / [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) |

## 1. Bối cảnh, nguồn yêu cầu và phạm vi ghi nhận

### 1.1. Bối cảnh

open-erp đã hoàn thành các sprint nghiệp vụ 09–18 và đang vận hành nền tảng multi-tenant với Core Quarkus, các plugin độc lập, frontend Web Angular, Mobile Ionic và hạ tầng PostgreSQL/Redis/Kafka tùy chọn. Sau khi số lượng plugin và tenant tăng, Chủ dự án xác định nền tảng cần một chương trình gia cố kiến trúc thay vì thêm tính năng nghiệp vụ: cô lập dữ liệu phải được bảo vệ ở tầng CSDL, luồng đọc/ghi phải mở rộng được, Plugin Data Gateway phải tách khỏi Core, tác vụ phụ phải nhất quán ngoài transaction, micro-frontend phải giảm bundle và xung đột CSS, chuẩn nội bộ phải được hợp nhất, office-webapp phải xử lý tài liệu thật, và khoảng trống kiểm thử/giám sát phải được lấp.

Sprint 19 là **chương trình gia cố nền tảng**, không thay thế nghiệp vụ Sprint 17/18. Hai sprint 17/18 hiện chỉ có bước 00–04; `CONF-S17-001`/`CONF-S18-001` đã có xác nhận trước ngày mở Sprint 19 nhưng chưa có `SOL`/`DES`; Sprint 19 không chiếm dụng ID hoặc pack của hai sprint này.

### 1.2. Nguồn yêu cầu

Nguồn duy nhất của tài liệu này là **goal trực tiếp của Chủ dự án trong phiên chính ngày 2026-12-06**, được PM ghi lại thành 8 nhóm vấn đề/giải pháp và chuyển cho BA trong gói việc bước 01–04. Tài liệu không bổ sung yêu cầu nghiệp vụ mới ngoài nguồn này.

### 1.3. Baseline và phạm vi ghi nhận

- Baseline kỹ thuật: nhánh `develop`, commit `e6be3e9d`, working tree CLEAN tại thời điểm nhận việc.
- Tài liệu ghi nhận **nguyên văn** 8 nhóm vấn đề/giải pháp, tách rõ:
  - **Yêu cầu**: kết quả/ hành vi mong muốn mà Chủ dự án đặt ra.
  - **Phương hướng kỹ thuật cần làm rõ**: giải pháp cụ thể được Chủ dự án nêu; BA không mặc nhiên coi là thiết kế đã chốt, Architect phải đánh giá trade-off và đề xuất.
- Bằng chứng trong repo chỉ là **kiểm tra sơ bộ** để xác định khoảng trống, không phải kết luận thiết kế hay cam kết triển khai.
- Tài liệu không phê duyệt, không thay đổi scope Sprint 17/18, không tạo item hay thiết kế.

### 1.4. Quy ước đọc

- Đoạn trong khối trích dẫn đánh dấu **Nguyên văn** là lời Chủ dự án/PM, giữ nguyên nội dung.
- Đoạn **Diễn giải của BA** là cách hiểu có thể kiểm chứng; nếu mâu thuẫn với nguyên văn thì nguyên văn là nguồn ưu tiên.
- Đường dẫn file trong tài liệu là đường dẫn tương đối từ gốc repo, dùng để tra cứu; số dòng có thể thay đổi sau các sprint tiếp theo.
- Ghi chú "PM kiểm tra ngày 2026-12-06" là bằng chứng do PM cung cấp trong gói việc; "BA xác nhận lại" là lần kiểm tra độc lập của BA cùng ngày.

## 2. Tám nhóm vấn đề và giải pháp nguyên văn

### 2.0. Bảng tổng hợp

| Mã | Tên nhóm | Phân loại | Hệ quả chính nếu không làm | Tranche đề xuất tại reading guide |
| :--- | :--- | :--- | :--- | :--- |
| G1 | Cô lập dữ liệu Core phụ thuộc code | Yêu cầu + Phương hướng kỹ thuật | Rò dữ liệu chéo tenant do một lỗi truy vấn; không có lớp bảo vệ tại CSDL | Tranche 1 |
| G2 | Nghẽn single-primary và phình schema | Yêu cầu + Phương hướng kỹ thuật | Primary quá tải, thời gian chờ tăng; hàng nghìn schema/role khó vận hành | Tranche 1 (Read/Write, PgBouncer); Tranche 3 (Database-per-Tenant) |
| G3 | Core monolith kiêm nhiệm Data Gateway | Yêu cầu + Phương hướng kỹ thuật | Không scale ngang được luồng dữ liệu plugin; mọi tải plugin dồn vào Core | Tranche 2 |
| G4 | Mất nhất quán ngoài transaction DB và stale cache | Yêu cầu + Phương hướng kỹ thuật | Mất mail/OTP khi rollback hoặc gửi trước khi commit; cache cũ sau cập nhật | Tranche 2 |
| G5 | Phình dung lượng và xung đột CSS micro-frontend | Yêu cầu + Phương hướng kỹ thuật | Bundle lặp runtime; style plugin rò rỉ và ghi đè lẫn nhau | Tranche 3 |
| G6 | Phân mảnh UI, thiếu SDK ngoài repo và nợ chuẩn nội bộ | Yêu cầu + Phương hướng kỹ thuật | Mỗi màn hình/plugin làm khác nhau; QA không định vị được phần tử; không tái sử dụng ngoài repo | Tranche 1 (List State, route-change, ErrorCode); Tranche 2 (#id, Node, package) |
| G7 | Giới hạn office-webapp thuần client-side | Yêu cầu + Phương hướng kỹ thuật | Không mở được PDF mã hóa/tệp lớn; treo UI; trải nghiệm tài liệu thật bị chặn | Tranche 3 |
| G8 | Khoảng trống kiểm thử hạ tầng và giám sát | Yêu cầu + Phương hướng kỹ thuật | Hồi quy UI không bị phát hiện; deploy hỏng không rõ nguyên nhân; không truy vết xuyên dịch vụ | Tranche 3 |

### 2.1. G1 — Cô lập dữ liệu Core phụ thuộc code

**Vấn đề (nguyên văn):**

> Cô lập dữ liệu Core phụ thuộc code: chưa bật PostgreSQL RLS toàn cục, không có TenantBaseEntity bắt buộc.

**Giải pháp (nguyên văn):**

> PostgreSQL RLS + gắn tenant_id theo phiên kết nối (SET LOCAL) để bảo vệ đa lớp tại CSDL.

**Phân loại:** Yêu cầu (cô lập dữ liệu đa lớp, không chỉ dựa vào code) + Phương hướng kỹ thuật cần làm rõ (RLS, `TenantBaseEntity`, `SET LOCAL`, phạm vi bảng và role).

**Diễn giải của BA:**

- Yêu cầu thực sự là **fail-closed tại CSDL**: nếu tầng ứng dụng quên lọc `tenant_id`, CSDL vẫn phải từ chối hoặc trả rỗng thay vì trả dữ liệu tenant khác.
- "Toàn cục" cần được định nghĩa thành danh mục bảng cụ thể; không thể áp RLS máy móc cho các bảng platform-global như `tenants`, `platform_super_admins`, `plugin_catalog` mà không có policy riêng.
- `TenantBaseEntity` là một cách chuẩn hóa; Architect có thể đề xuất cơ chế tương đương (annotation, interface, test kiến trúc) miễn đạt mục tiêu bắt buộc `tenant_id` cho entity tenant-scoped.

**Hệ quả nếu không làm:**

- Một truy vấn thiếu điều kiện `tenant_id` trong service/repository có thể trả dữ liệu của tenant khác; hậu quả là rò rỉ dữ liệu tài chính, nhân sự, tài liệu.
- Không có bằng chứng kiểm chứng tự động rằng mọi bảng nghiệp vụ đều có `tenant_id`; nợ kỹ thuật tăng theo từng plugin mới.
- Khó trả lời khách hàng/kiểm toán về cơ chế bảo vệ dữ liệu đa lớp.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| Class `TenantBaseEntity` trong backend | Không có kết quả grep | `src/backend` (grep toàn bộ Java) | PM kiểm tra 2026-12-06; BA xác nhận lại cùng ngày |
| RLS trong migration SQL | Chỉ 1 file có `ROW LEVEL SECURITY` | `plugins/document-template/migrations/V1.0.0__document_template_schema.sql` | PM kiểm tra 2026-12-06 |
| Cách bật RLS tại document-template | Dùng `ENABLE ROW LEVEL SECURITY`, policy theo `current_setting('app.tenant_id', true)`; chưa thấy `FORCE ROW LEVEL SECURITY` | Cùng file, khoảng dòng 501–535 | BA xác nhận lại 2026-12-06 |
| Tenant GUC trong Core | Chỉ có trong luồng dữ liệu plugin: `set_config('app.tenant_id', ?, true)` và predicate `current_setting('app.tenant_id')` | `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java`; `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginQueryCompiler.java` | BA xác nhận lại 2026-12-06 |
| Migration Core | Nhiều bảng IAM/RBAC có `tenant_id` nhưng không bật RLS | `src/backend/src/main/resources/db/migration/V1.0.0__init_core_iam_schema.sql`, `V2.0.0__superadmin_rbac_schema.sql` | BA xác nhận lại 2026-12-06 |

### 2.2. G2 — Nghẽn single-primary và phình schema

**Vấn đề (nguyên văn):**

> Nghẽn Single-Primary và phình schema: chưa có định tuyến read-replica; mô hình tenant × plugin tạo quá nhiều schema/role trên cùng cụm PostgreSQL.

**Giải pháp (nguyên văn):**

> Tách Read/Write datasource trong Quarkus, PgBouncer phía trước, Database-per-Tenant cho khách thuê lớn.

**Phân loại:** Yêu cầu (giảm tải primary, kiểm soát phình schema, có đường mở rộng cho tenant lớn) + Phương hướng kỹ thuật cần làm rõ (datasource routing, pool mode, ngưỡng tenant lớn, chi phí vận hành).

**Diễn giải của BA:**

- Read-replica chỉ có giá trị khi ứng dụng thực sự định tuyến được truy vấn đọc và chấp nhận độ trễ replication; cần chính sách read-your-writes cho thao tác vừa ghi.
- PgBouncer transaction pooling là lựa chọn hợp lý nhưng không giữ session state; mọi `SET`, prepared statement session-scoped và advisory lock session-scoped phải được rà soát.
- Database-per-Tenant là giải pháp **theo tier**, không phải mặc định cho mọi tenant; cần tiêu chí định lượng và runbook backup/restore/health.

**Hệ quả nếu không làm:**

- Primary chịu toàn bộ tải đọc, tăng độ trễ và nguy cơ cạn connection khi số tenant/plugin tăng.
- Số schema và login role tăng theo `tenant × plugin`, làm nặng backup, migration, monitoring và cấp quyền.
- Không có đường lui khi một tenant lớn vượt ngưỡng dùng chung.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| Cấu hình datasource | Một datasource mặc định, pool `max-size=16`, `min-size=2`; không có read/write datasource | `src/backend/src/main/resources/application.properties` (khoảng dòng 24–29) | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Replica | Chỉ là service Docker profile `full`/`replica`, không được app dùng để đọc | `docker-compose.yml` (khoảng dòng 53–58) | BA xác nhận lại 2026-12-06 |
| Kiểm tra replica | Chỉ health check `pg_is_in_recovery()` và lag, không định tuyến truy vấn | `src/backend/src/main/java/com/vn9melody/openerp/modules/platform/service/PlatformHealthService.java` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Schema/role theo tenant × plugin | Mỗi cặp `(tenantId, pluginKey)` tạo 1 schema và 1 login role | `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java` (khoảng dòng 16–18, 42–47) | BA xác nhận lại 2026-12-06 |
| PgBouncer | Không có tham chiếu trong repo | Toàn repo | PM kiểm tra 2026-12-06 |

### 2.3. G3 — Core Monolith kiêm nhiệm Data Gateway

**Vấn đề (nguyên văn):**

> Core Monolith kiêm nhiệm Data Gateway: một ứng dụng Quarkus vừa xử lý IAM/Platform vừa gánh toàn bộ truy vấn gRPC từ plugin zero-DB.

**Giải pháp (nguyên văn):**

> Tách Plugin Data Gateway thành dịch vụ stateless độc lập để scale ngang.

**Phân loại:** Yêu cầu (scale độc lập luồng dữ liệu plugin, bảo vệ Core IAM/Platform) + Phương hướng kỹ thuật cần làm rõ (ranh giới service, contract gRPC, auth service identity, deployment).

**Diễn giải của BA:**

- "Stateless" phải được hiểu là không giữ state cục bộ ảnh hưởng correctness; cache/session dùng chung phải có tenant context.
- Việc tách service không được phá vỡ contract `PluginDataServiceGrpc` và plugin-sdk hiện có; cần giai đoạn tương thích và test hai phiên bản.
- Gateway vẫn phải thực thi tenant isolation và phân quyền descriptor như hiện tại, không được nới lỏng để dễ scale.

**Hệ quả nếu không làm:**

- Mọi tải dữ liệu plugin dồn vào cùng process với IAM/Platform; scale theo chiều dọc hoặc scale cả Core.
- Một plugin nặng có thể làm chậm hoặc sập đăng nhập/tenant management.
- Khó đặt SLO riêng cho luồng dữ liệu plugin và luồng quản trị.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| gRPC service nằm trong Core | `PluginDataGrpcService` nằm trong module `src/backend` | `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java` | BA xác nhận lại 2026-12-06 |
| Plugin gọi Core | SDK gọi gRPC + mTLS + service token tới Core; tenant lấy từ token | `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/PluginDataClient.java` | BA xác nhận lại 2026-12-06 |
| Deployment riêng | Không có deployment/module Gateway độc lập trong `deployments/k8s` | `deployments/k8s/base/` | BA xác nhận lại 2026-12-06 |

### 2.4. G4 — Mất nhất quán ngoài transaction DB và stale cache

**Vấn đề (nguyên văn):**

> Mất nhất quán ngoài transaction DB và stale cache: OTP Redis và email SMTP nằm ngoài transaction PostgreSQL; mỗi plugin tự quản lý Redis cache rời rạc.

**Giải pháp (nguyên văn):**

> Transactional Outbox + Kafka (retry/DLQ) cho tác vụ phụ; phát sự kiện vô hiệu hóa cache tập trung từ Gateway qua plugin-sdk.

**Phân loại:** Yêu cầu (nhất quán giữa DB và tác vụ phụ; cache không stale) + Phương hướng kỹ thuật cần làm rõ (outbox schema, relay, Kafka, DLQ, idempotency, cache event contract).

**Diễn giải của BA:**

- Outbox phải ghi **cùng transaction** với nghiệp vụ; nếu chỉ gọi HTTP publish sau khi ghi DB thì vẫn có cửa sổ mất sự kiện.
- Kafka là phương tiện phân phối, không thay thế idempotency; consumer phải chống trùng theo `event_id`/`idempotency_key`.
- "DLQ" trong Kafka không phải khái niệm có sẵn của broker; cần quy ước tầng ứng dụng (retry topic/DLT) và quy trình vận hành.
- Event hub nội bộ hiện có là điểm khởi đầu tốt, nhưng cần đánh giá xem có đáp ứng yêu cầu outbox/Kafka hay phải mở rộng.

**Hệ quả nếu không làm:**

- Email/OTP có thể gửi trước khi transaction commit (khách nhận OTP nhưng tài khoản chưa tồn tại) hoặc mất khi rollback.
- Sự kiện liên plugin bị mất khi publish lỗi, không có retry tập trung.
- Cache mỗi plugin tự xử lý, dễ quên invalidation hoặc xóa nhầm key tenant khác.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| OTP | Lưu Redis với TTL 900 giây, resend 60 giây | `src/backend/src/main/java/com/vn9melody/openerp/core/security/VerificationOtpService.java` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Email trong transaction | `sendBusinessWelcomeEmail` gọi trong method `@Transactional` trước khi commit; service nuốt lỗi SMTP | `src/backend/src/main/java/com/vn9melody/openerp/modules/iam/service/AuthService.java` (khoảng dòng 243–257); `src/backend/src/main/java/com/vn9melody/openerp/modules/iam/service/EmailNotificationService.java` | BA xác nhận lại 2026-12-06 |
| Outbox/Kafka producer | Không có implementation outbox/Kafka producer trong backend; `pom.xml` không có Kafka client | `src/backend/pom.xml`; grep `Outbox`/`KafkaProducer` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Event hub hiện có | Có bảng event + delivery, relay HTTP chu kỳ, retry backoff, tối đa 5 lần rồi `FAILED`; không phải Kafka | `src/backend/src/main/resources/db/migration/V7.0.8__plugin_event_hub.sql`; `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/service/PluginEventHubService.java`; `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/model/PluginEventDelivery.java` | BA xác nhận lại 2026-12-06 |
| Kafka hạ tầng | Chỉ bật qua Docker Compose profile `full`/`kafka` | `docker-compose.yml` (khoảng dòng 95–124) | BA xác nhận lại 2026-12-06 |

### 2.5. G5 — Phình dung lượng và xung đột CSS micro-frontend

**Vấn đề (nguyên văn):**

> Phình dung lượng và xung đột CSS micro-frontend: mỗi plugin đóng gói Angular runtime riêng; Light DOM rò rỉ style.

**Giải pháp (nguyên văn):**

> Shared singleton runtime có kiểm soát phiên bản cho plugin cùng major; Open Shadow DOM + CSS Variables cho theme.

**Phân loại:** Yêu cầu (giảm bundle, cô lập style, theme nhất quán) + Phương hướng kỹ thuật cần làm rõ (shared scope, version compatibility, Shadow DOM, bridge sự kiện/theme).

**Diễn giải của BA:**

- "Cùng major" cần định nghĩa theo Angular major và/hoặc SDK major; plugin khác major phải bị từ chối với thông báo rõ thay vì chạy sai.
- Shadow DOM là **breaking change** với plugin đang đọc DOM host hoặc dùng CSS toàn cục; phải có feature flag, giai đoạn chuyển tiếp và rollback.
- Theme phải đi qua CSS custom properties kế thừa vào shadow root; slot/event bridge phải đủ cho nhu cầu hiện tại (notify, resize, route-change).

**Hệ quả nếu không làm:**

- Bundle mỗi plugin lặp Angular runtime, tăng thời gian tải và bộ nhớ.
- Style plugin ghi đè host hoặc plugin khác; lỗi giao diện khó tái hiện và khó quy trách nhiệm.
- Không thể chạy nhiều plugin cùng lúc một cách ổn định trên cùng trang.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| Module Federation shared scope | Host gọi `container.init({})`, không chia sẻ singleton | `src/frontend/shared/plugin-host/module-federation-loader/module-federation-loader.component.ts` (khoảng dòng 68) | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Mount plugin | Mount Light DOM, chỉ gắn `dataset.pluginIsolation`; không tạo shadow root | `src/frontend/shared/plugin-host/web-component-loader/web-component-loader.component.ts` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Shadow DOM trong source | Không có `ViewEncapsulation.ShadowDom` ngoài `node_modules` | `src/frontend` (grep) | PM kiểm tra 2026-12-06 |
| CSS plugin | Chèn `<link>` stylesheet vào `document.head` toàn cục | `web-component-loader.component.ts` (khoảng dòng 177–194) | BA xác nhận lại 2026-12-06 |

### 2.6. G6 — Phân mảnh UI, thiếu SDK ngoài repo và nợ chuẩn nội bộ

**Vấn đề (nguyên văn):**

> Phân mảnh UI, thiếu SDK ngoài repo và nợ chuẩn nội bộ: List State chỉ có trên Web; routing plugin cần workaround dấu '?'; ErrorCode là hằng String; thiếu API buttonId/panelId/inputId ở một số shared component; lệch yêu cầu Node giữa root và lockfile; CLI còn private: true.

**Giải pháp (nguyên văn):**

> List State về @shared; chuẩn hóa payload op:route-change; ErrorCode về Enum; hoàn thiện API #id; đồng bộ Node; phát hành @open-erp/cli và @open-erp/ui-sdk lên private registry.

**Phân loại:** Yêu cầu (một hợp đồng UI/SDK thống nhất, giảm nợ chuẩn nội bộ) + Phương hướng kỹ thuật cần làm rõ (phạm vi @shared, payload v2, enum parity, danh sách component, chính sách version/registry).

**Diễn giải của BA:**

- List State **đã có một phần** trong `src/frontend/shared/utils/path-list-state.ts`; khoảng trống thực tế là độ phủ Mobile/plugin và mức chuẩn hóa hợp đồng, không phải "chưa có". Tài liệu phân tích phải ghi đúng để tránh làm lại.
- "Workaround dấu '?'" liên quan cách plugin phát route; payload hiện tại chỉ có `{ path?: string }`, chưa có query/params/version.
- `ErrorCode` đang tồn tại **hai bản** (Core và plugin-sdk) dưới dạng class hằng String; chuyển enum phải xử lý parity Java–TypeScript và tránh phá vỡ API.
- `#id` là yêu cầu bắt buộc của dự án cho QA tự động; một số shared component đã có `buttonId`/`panelId`/`inputId`, nhiều component chưa có.
- Node và package là điều kiện để phát hành SDK ra ngoài repo; cần một nguồn version duy nhất và registry private.

**Hệ quả nếu không làm:**

- Mỗi màn hình/plugin tự giữ state, mất trạng thái khi F5/Back; QA không có selector ổn định.
- Không thể tái sử dụng UI/SDK ngoài repo; plugin bên thứ ba phụ thuộc bản copy nội bộ.
- Lệch Node giữa máy dev/CI/lockfile gây lỗi build không tái hiện được.
- Hai nguồn `ErrorCode` lệch nhau làm frontend hiển thị sai thông điệp.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| List State | Đã có `PathListStateService` và export qua `@shared/utils` | `src/frontend/shared/utils/path-list-state.ts`; `src/frontend/shared/utils/index.ts` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Độ phủ List State | 10 file Web core + 1 plugin catalog dùng; 0 file Mobile | `src/frontend/web/src/app/features/**`; `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts` | BA xác nhận lại 2026-12-06 |
| `op:route-change` | Chỉ đọc `detail.path`, không có version/pluginKey/query/params | `web-component-loader.component.ts` (khoảng dòng 127–132) | PM kiểm tra 2026-12-06; BA xác nhận lại |
| ErrorCode | Core có 93 hằng `public static final String`; plugin-sdk có class `ErrorCode` riêng | `src/backend/src/main/java/com/vn9melody/openerp/core/api/ErrorCode.java`; `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/api/ErrorCode.java` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| API #id shared component | 39 component; grep `buttonId`, `panelId`, `inputId` chỉ thấy 23 match trong 12 file (6 component); table, pagination, context-menu, filter-strip, tab-strip chưa có | `src/frontend/shared/components/` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Node và package | Root `engines.node >=20`, `packageManager npm@11.12.1`; CLI `private: true`, `engines.node >=20`; chưa có `@open-erp/ui-sdk`; lockfile Web/Mobile `lockfileVersion 3`; không có lockfile gốc, không có `.nvmrc`/`.node-version` | `package.json`; `tools/open-erp-cli/package.json`; `src/frontend/web/package-lock.json`; `src/frontend/mobile/package-lock.json` | PM kiểm tra 2026-12-06; BA xác nhận lại |

### 2.7. G7 — Giới hạn office-webapp thuần client-side

**Vấn đề (nguyên văn):**

> Giới hạn office-webapp thuần client-side: chưa hỗ trợ PDF mã hóa, giới hạn tệp 25 MB, chỉ render bằng font hệ thống.

**Giải pháp (nguyên văn):**

> Đẩy giải mã/render PDF sang Web Worker (OffscreenCanvas) + adapter WASM/server-side fallback cho tệp lớn/mã hóa.

**Phân loại:** Yêu cầu (mở được tài liệu thật: PDF mã hóa, tệp lớn, font nhất quán) + Phương hướng kỹ thuật cần làm rõ (worker, OffscreenCanvas, WASM, server fallback, xử lý mật khẩu).

**Diễn giải của BA:**

- Xử lý PDF mã hóa là yêu cầu **bảo mật**: mật khẩu không được ghi log/telemetry, không lưu plaintext; cần quyết định giải mã ở client hay server và chính sách upload.
- "Tệp lớn" cần ngưỡng cấu hình và luồng có tiến trình/hủy; không chỉ nâng hằng số 25 MB.
- Font hệ thống là nguyên nhân sai layout; cần chiến lược font nhúng hoặc font chuẩn đi kèm, nhưng không thuộc phạm vi bắt buộc nếu Chủ dự án chưa ưu tiên.

**Hệ quả nếu không làm:**

- Người dùng không mở được hợp đồng/tài liệu PDF có mật khẩu hoặc tệp lớn thường gặp trong ERP.
- Render PDF trên main thread làm treo UI, ảnh hưởng trải nghiệm Desktop/Mobile.
- Sai font làm sai bố cục, ảnh hưởng in ấn/nghiệm thu tài liệu.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| Giới hạn 25 MB | Frontend chặn `buffer.byteLength > 25 * 1024 * 1024`; backend `MAX_UPLOAD_READ_BYTES = 25 * 1024 * 1024` | `plugins/office-webapp/web/src/app/office-webapp.component.ts` (khoảng dòng 4977); `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/resource/OfficeDocumentResource.java` (khoảng dòng 50) | PM kiểm tra 2026-12-06; BA xác nhận lại |
| PDF mã hóa | Ném `OFFICE_ENCRYPTED_FILE_UNSUPPORTED` khi thấy `/Encrypt` | `plugins/office-webapp/web/src/app/core/office/pdf.ts` (khoảng dòng 13–15); `plugins/office-webapp/web/src/app/core/office/pdf-objects.ts` (khoảng dòng 314) | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Web Worker hiện có | Chỉ có worker cho tính toán Excel, chưa có OffscreenCanvas cho PDF | `plugins/office-webapp/web/src/app/core/office/office-calc.worker.ts`; `plugins/office-webapp/web/src/app/core/office/excel-calc-client.ts` | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Font | Render bằng font hệ thống | `plugins/office-webapp/web/src/app/core/office/` (chưa thấy font bundle) | PM kiểm tra 2026-12-06; cần kiểm tra thêm khi làm G7 |

### 2.8. G8 — Khoảng trống kiểm thử hạ tầng và giám sát

**Vấn đề (nguyên văn):**

> Khoảng trống kiểm thử hạ tầng và giám sát: môi trường %test đặt noop cho deployer/image-builder và dùng mock mailer; Zero-Unit-Test Frontend dễ phát sinh hồi quy khi plugin tăng.

**Giải pháp (nguyên văn):**

> Playwright E2E song chế độ Desktop và Mobile 390x844 dựa trên #id; smoke test K8s/OCI registry thật trong CI/CD; OpenTelemetry tracing xuyên suốt.

**Phân loại:** Yêu cầu (lấp khoảng trống hồi quy UI và vận hành) + Phương hướng kỹ thuật cần làm rõ (framework E2E, môi trường CI, registry, OTel backend/sampling).

**Diễn giải của BA:**

- Dự án cấm unit test frontend (`.spec.ts`); E2E browser là lưới an toàn chính, phải chạy theo **luồng nghiệp vụ end-to-end** và dựa trên `#id` ổn định.
- "Mock mailer" trong câu nguyên văn cần được **xác minh cấu hình thực tế**: `application.properties` đang đặt `quarkus.mailer.mock=false` ở default và chưa thấy override `%test`; BA không khẳng định là đã mock.
- `%test` đặt noop cho deployer/image-builder là quyết định hợp lý cho unit/integration, nhưng không được dùng để chứng minh luồng deploy thật; cần smoke test riêng.
- OTel phải propagate context qua HTTP, gRPC và Kafka; span không chứa PII.

**Hệ quả nếu không làm:**

- Hồi quy UI/plugin chỉ phát hiện khi người dùng báo; không có bằng chứng Desktop/Mobile.
- Deploy image/registry lỗi không bị chặn ở CI; phát hiện muộn trên môi trường thật.
- Không truy vết được request xuyên Core, Gateway, Kafka khi sự cố.

**Bằng chứng sơ bộ:**

| Nội dung kiểm tra | Kết quả | Đường dẫn | Người kiểm tra |
| :--- | :--- | :--- | :--- |
| Playwright | Không có dependency Playwright trong bất kỳ `package.json` | Toàn repo | PM kiểm tra 2026-12-06; BA xác nhận lại |
| OpenTelemetry | Không có dependency OTel | Toàn repo | PM kiểm tra 2026-12-06; BA xác nhận lại |
| CI | Không thấy `.github/workflows` hoặc `.gitlab-ci.yml` trong repo | Repo root | BA xác nhận lại 2026-12-06 |
| `%test` deployer/image-builder | Đặt `noop` | `src/backend/src/main/resources/application.properties` (khoảng dòng 189–190) | PM kiểm tra 2026-12-06; BA xác nhận lại |
| Mailer | `quarkus.mailer.mock=false` ở default; chưa thấy override `%test` | `application.properties` (khoảng dòng 54–57) | PM kiểm tra 2026-12-06; BA xác nhận cần kiểm tra thêm |

## 3. Điểm cần BA/Architect làm rõ (không tự chốt)

| Mã | Nội dung cần làm rõ | Vì sao quan trọng | Ai quyết | Sẽ chốt ở |
| :--- | :--- | :--- | :--- | :--- |
| C-S19-01 | Phạm vi RLS: danh mục bảng bắt buộc, bảng platform-global ngoại lệ, policy cho `tenant_id IS NULL`, có dùng `FORCE ROW LEVEL SECURITY` | Áp sai sẽ chặn IAM/đăng nhập hoặc không thực sự bảo vệ dữ liệu | Architect + Chủ dự án (Q4) | ADR-S19-001, DES-DB-S19-001 |
| C-S19-02 | Role runtime của ứng dụng: owner hay role riêng; quyền bypass cho job platform; xử lý migration/backfill | Owner bypass RLS mặc định; nếu không kiểm soát thì RLS chỉ là hình thức | Architect + DevOps | ADR-S19-001, DES-DB-S19-001 |
| C-S19-03 | Cơ chế set tenant GUC khi dùng PgBouncer transaction pooling, cho HTTP, gRPC và background job | `SET` session-level sẽ rò tenant hoặc mất khi đổi connection | Architect | ADR-S19-001, ADR-S19-002 |
| C-S19-04 | Ngưỡng "tenant lớn" và mô hình tier (số tenant, dung lượng, QPS, chi phí) | Không có ngưỡng thì không thể quyết định Database-per-Tenant | Chủ dự án (Q2) + Architect | SOL-S19-002, FEAT-56 |
| C-S19-05 | Phạm vi tách Plugin Data Gateway: chỉ `PluginDataServiceGrpc` hay cả internal proxy/fanout; SLO và mô hình scale | Tách quá rộng làm tăng độ phức tạp, tách quá hẹp không giải quyết nghẽn | Architect + Chủ dự án (Q6) | SOL-S19-001, FEAT-57 |
| C-S19-06 | Kafka production: managed hay self-hosted, retention, DLQ/DLT, ai vận hành | Ảnh hưởng chi phí và năng lực vận hành | Chủ dự án (Q7) | ADR/SOL-S19-001, FEAT-58 |
| C-S19-07 | Hợp đồng cache invalidation qua `plugin-sdk`: key namespace, event type, phiên bản | Nếu không thống nhất, plugin xóa nhầm cache hoặc bỏ sót | Architect + plugin developer | SOL-S19-001, DES-UI/DES-API |
| C-S19-08 | Payload `op:route-change` v2 và tương thích ngược với plugin đang dùng `{ path }` | Phá vỡ plugin hiện có nếu không có giai đoạn chuyển tiếp | Architect | ADR-S19-004, DES-UI-S19-001 |
| C-S19-09 | Phạm vi `@open-erp/ui-sdk`: component/enum/model nào, ai dùng, versioning và registry | Xác định khối lượng phát hành và trách nhiệm bảo trì | Chủ dự án (Q3) + Architect | FEAT-62, TASK-570 |
| C-S19-10 | Chính sách PDF mã hóa: giải mã client hay server, có lưu mật khẩu không, log/telemetry | Rủi ro lộ bí mật tài liệu | Chủ dự án (Q8) + Architect | FEAT-63, DES-UI |
| C-S19-11 | Trình duyệt mục tiêu cho OffscreenCanvas/Web Worker và fallback | Safari/Firefox có mức hỗ trợ khác nhau; ảnh hưởng kiến trúc | Chủ dự án (Q9) + Architect | FEAT-63, DES-UI |
| C-S19-12 | OTel backend, sampling, retention và chính sách PII | Ảnh hưởng chi phí, hiệu năng và tuân thủ dữ liệu | Chủ dự án (Q11) + DevOps | FEAT-64 |

## 4. Câu hỏi mở cho Chủ dự án và giả định

Các câu hỏi dưới đây sẽ được chuẩn hóa thành `Q1`–`Q14` tại [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md). Tại bước RAW, chưa có câu trả lời.

| Mã nháp | Câu hỏi | Liên quan |
| :--- | :--- | :--- |
| Q1 | Có chấp nhận breaking change Shadow DOM/shared runtime cho plugin không, và có cho phép giai đoạn chạy song song Light DOM/Shadow DOM? | G5 |
| Q2 | Ngưỡng và lộ trình Database-per-Tenant cho tenant lớn là gì (số tenant, dung lượng, QPS, tier)? | G2 |
| Q3 | Private registry nào, ai có quyền publish, `@open-erp/cli` và `@open-erp/ui-sdk` có nằm cùng registry/scope không? | G6 |
| Q4 | Phạm vi RLS: bảng nào bắt buộc, bảng platform-global nào ngoại lệ, có cho phép role bypass không? | G1 |
| Q5 | PgBouncer managed hay self-hosted, transaction pooling có bắt buộc ở mọi môi trường không? | G2 |
| Q6 | Plugin Data Gateway tách những API nào, SLO mục tiêu và mô hình scale? | G3 |
| Q7 | Kafka có bắt buộc ở production không, DLQ/retention và người vận hành? | G4 |
| Q8 | PDF mã hóa: cho phép nhập mật khẩu, có lưu mật khẩu, có upload lên server fallback, ngưỡng tệp mới? | G7 |
| Q9 | Danh sách trình duyệt mục tiêu cho OffscreenCanvas/Web Worker và chính sách fallback? | G7 |
| Q10 | CI runner, cluster K8s test và registry OCI dùng cho smoke test là gì? | G8 |
| Q11 | OTel backend, sampling, retention và chính sách PII? | G8 |
| Q12 | Thứ tự ưu tiên tranche và tiêu chí nghiệm thu từng tranche có giữ như reading guide không? | Tất cả |
| Q13 | Phiên bản Node chuẩn (20 hay 22 LTS) và chính sách nâng cấp? | G6 |
| Q14 | Phạm vi Mobile cho List State/route-change là bắt buộc ngay Tranche 1 hay chỉ Web trước? | G6 |

**Giả định tạm thời (chưa được xác nhận):**

| Mã | Giả định | Ảnh hưởng nếu sai |
| :--- | :--- | :--- |
| A1 | Tenant context luôn lấy từ token/phiên đã xác thực, không nhận từ client | Nếu có luồng nhận tenant từ client, phải bổ sung kiểm tra và AC riêng |
| A2 | Plugin hiện tại có thể chạy Light DOM trong giai đoạn chuyển tiếp | Nếu có plugin bắt buộc Shadow DOM ngay, cần làm sớm hơn |
| A3 | PostgreSQL 16 là baseline (theo `docker-compose.yml`), RLS và `FORCE RLS` khả dụng | Nếu production dùng phiên bản cũ hơn, cần kiểm tra tương thích |
| A4 | Kafka có thể dùng managed hoặc cluster riêng ở production; dev chỉ bật khi cần | Nếu không có Kafka production, outbox phải có relay nội bộ |
| A5 | Sprint 17/18 giữ nguyên scope, chỉ kế thừa contract sau Sprint 19 | Nếu phải sửa scope 17/18, cần gate riêng |
| A6 | Người dùng office-webapp chủ yếu dùng Chrome/Edge hiện đại | Nếu Safari/Firefox chiếm tỷ lệ lớn, fallback phải hoàn thiện hơn |

## 5. Truy vết nguồn và lịch sử

### 5.1. Truy vết nguồn

| Nguồn | Ngày | Nội dung | Người cung cấp | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| Goal trực tiếp của Chủ dự án | 2026-12-06 | 8 nhóm vấn đề/giải pháp | Chủ dự án qua phiên chính | Nguồn duy nhất của RAW-S19-001 |
| Gói việc của PM | 2026-12-06 | Ranh giới ghi 4 file, bằng chứng sơ bộ | `sdlc-pm` | BA chỉ ghi trong write scope |
| [00_READING_GUIDE.md](../00_READING_GUIDE.md) | 2026-12-06 | Mục tiêu, tranche, danh mục ID | `sdlc-pm` | Draft 0.1 |
| Baseline repo | `e6be3e9d` | Trạng thái code làm bằng chứng | Git | Nhánh `develop`, working tree CLEAN |

### 5.2. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo RAW từ goal 8 nhóm, thêm bằng chứng sơ bộ và câu hỏi mở | BA soạn; PM đối soát nguồn; chưa review độc lập |
