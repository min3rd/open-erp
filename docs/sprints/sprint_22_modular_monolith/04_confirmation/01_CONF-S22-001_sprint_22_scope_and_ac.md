# Xác Nhận Phạm Vi và Tiêu Chí Nghiệm Thu — Sprint 22: Modular Monolith cho doanh nghiệp vừa và nhỏ (SME)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | CONF-S22-001 / Confirmation / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | **Pending user confirmation — mở theo chỉ thị trực tiếp ngày 2026-12-17; chi tiết scope/AC và A-S22-01…10 chờ người dùng xác nhận** / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-ba` / Người dùng quyết định scope/AC; `sdlc-pm` đối soát nguồn; **BA/PM không tự ký thay khách hàng** |
| Nguồn xác nhận | `Nguồn = chỉ thị người dùng 2026-12-17 (mở Sprint theo yêu cầu trực tiếp); các giả định còn Pending`. Nguyên văn yêu cầu trực tiếp: RAW-S22-001 §1. Diễn giải D1–D7 (RAW §2) và giả định A-S22-01…10 (RAW §5) là đề xuất của điều phối/BA, chưa phải lời người dùng và chưa được xác nhận. |
| Đầu vào | [RAW-S22-001](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) 0.2; [ANL-S22-001](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) 1.0; [BENCH-S22-001](../03_benchmarks/01_BENCH-S22-001_modular_monolith_benchmarks.md) 1.0; [HANDOFF-S22-001](../01_raw_notes/02_HANDOFF-S22-001_sdlc_ba_work_order.md) 1.0; [READ-S22-001](../00_READING_GUIDE.md) 1.0 |
| Đọc trước / đọc tiếp | [READ-S22-001](../00_READING_GUIDE.md) · [RAW-S22-001](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) / `SOL-S22-001`, `ADR-S22-001…`, `DES-ARCH/DB/API/UI-S22-001` (chưa tạo — Architect chỉ thực hiện khi người dùng xác nhận scope) |

> **Cảnh báo trạng thái nguồn (đọc trước toàn tài liệu):**
> 1. Người dùng phiên chính ngày 2026-12-17 ra chỉ thị trực tiếp: `"@sdlc-pm (agent) loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ."` ([RAW-S22-001 mục 1](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md)). Đây là **nguồn trực tiếp** cho định hướng loại bỏ microservice/plugin hiện tại và chuyển sang monolithic phù hợp SME.
> 2. Phần chi tiết D1–D7, AC-S22-01…10, Desktop/Mobile, NFR và đặc biệt 10 giả định A-S22-01…10 trong tài liệu này là **đề xuất của BA/điều phối**, trạng thái **Pending — chờ người dùng xác nhận**. BA không tự ký `Approved` thay khách hàng.
> 3. Theo [agent_ba.md](../../../../.agents/rules/agent_ba.md) mục 2 (Confirmation Invariant), **chưa chuyển giao thiết kế/không code** cho đến khi người dùng xác nhận scope/AC. PM có thể giao Architect đọc/phân tích chuẩn bị, nhưng không chốt `DES`/item/code trước khi có xác nhận.
> 4. Các điều khoản hiện hành của [AGENTS.md](../../../../AGENTS.md), `.agents/rules/*` và [SYSTEM_BLUEPRINT.md](../../../system/architecture/SYSTEM_BLUEPRINT.md) đang mâu thuẫn với hướng monolithic; chỉ cập nhật sau `CONF` + `ADR` có nguồn người dùng.

## 1. Mục tiêu và nguyên tắc xác nhận

1. Chuyển yêu cầu "loại bỏ dạng microservice và plugin hiện tại, chuyển về monolithic phù hợp SME" thành scope/AC có thể thiết kế, kiểm chứng và truy vết.
2. Giữ các bất biến nền tảng: multi-tenant `tenant_id` + RLS fail-closed, RBAC/permission, audit, 100% i18n, shared UI, stable element ID, table/data-view standards, Entity Registry, backup/restore/health, test trên PostgreSQL + Redis thật, không H2/mock DB, không `.spec.ts`.
3. Giữ đủ nghiệp vụ 10 module hiện có (catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp, inventory), không thêm nghiệp vụ mới, không hồi quy các luồng chính đã có AC.
4. Làm rõ ranh giới "bỏ gì / giữ gì" và đường migration dữ liệu từ `tenant_<id8>_<plugin>` sang schema thống nhất.
5. Ghi nguồn xác nhận tách bạch: lời người dùng trực tiếp (2026-12-17) khác với diễn giải/giả định của BA/PM; không tuyên bố `Approved` khi người dùng chưa xác nhận.

## 2. Phạm vi

### 2.1. Trong phạm vi (đề xuất — chờ xác nhận)

| Nhóm | Hạng mục | Nội dung | AC liên quan |
| :--- | :--- | :--- | :--- |
| G1. Backend monolith | Một backend Quarkus duy nhất | Gộp Core + 10 module nghiệp vụ in-process; bỏ plugin container/deployer/runtime container mode; bỏ `src/plugin-gateway`, gRPC data plane; bỏ vòng đời install/uninstall/upgrade plugin, manifest-driven schema, image builder/OCI registry, mTLS plugin cert; cross-module in-process qua module API/service/contract view được duyệt | AC-S22-01, AC-S22-02 |
| G2. DB & migration | Một PostgreSQL, schema thống nhất | Gộp dữ liệu 10 module vào một schema thống nhất (đề xuất `public`, tên chính xác do ADR); mọi bảng tenant có `tenant_id` + RLS fail-closed; gộp migration; công cụ/script migrate dữ liệu từ `tenant_<id8>_<plugin>` không mất dữ liệu, có backup/verify/rollback; Entity Registry cập nhật cho module | AC-S22-03 |
| G3. Module registry & toggle | Bật/tắt theo tenant | `ModuleRegistry` trong code + bảng `tenant_modules` (đề xuất); API/admin quản lý trạng thái module theo tenant/gói; seed permission module và kiểm backend; module tắt chặn API/UI và không lộ dữ liệu | AC-S22-04 |
| G4. Frontend đơn lẻ | Một web app tích hợp UI 10 module | Bundle same-origin + registry tĩnh; bỏ `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `plugin_token`; giữ route module/deep link hợp lý; giữ 100% i18n, shared UI, stable element ID, table/data-view standards; Mobile gọi cùng API | AC-S22-05 |
| G5. Giữ nghiệp vụ | 10 module hiện có | Không mất tính năng/luồng chính của 10 module; regression E2E Desktop + Mobile | AC-S22-06 |
| G6. Hạ tầng SME | Tối giản, 1 lệnh, 4 container | Mặc định `web`, `backend`, `postgres`, `redis`; một lệnh cài/chạy; RAM/khởi động theo mục tiêu đo được; không cần Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container; backup/restore/health; cập nhật deployment docs | AC-S22-07 |
| G7. Tài liệu & rule | Cập nhật đồng bộ | `AGENTS.md`, `.agents/rules/*`, `SYSTEM_BLUEPRINT.md`, developer/deployment/user guides; guide tạo module thay tạo plugin; có ADR nêu điều khoản supersede, nguồn người dùng/ngày/version | AC-S22-08 |
| G8. Kiểm thử & QA | Chất lượng và bằng chứng | Backend test trên PostgreSQL/Redis thật; không `.spec.ts`; QA E2E Desktop 1280px + Mobile 390×844, 0 `console.error`, ảnh nhúng trong một TR canonical; 0 Critical/High mở | AC-S22-09 |
| G9. Ràng buộc thực hiện | Không phá baseline | Không revert/ghi đè working tree Sprint 13; không commit/push/merge/tag/PR khi chưa có chỉ thị; `check-docs` Pass | AC-S22-10 |

### 2.2. Ngoài phạm vi

1. Không thêm nghiệp vụ/module mới; không thay đổi quy trình nghiệp vụ đã có AC.
2. Không bỏ multi-tenant `tenant_id`/RLS/RBAC để đơn giản hóa; không chuyển sang single-tenant-only.
3. Không dùng H2/in-memory mock DB cho luồng chính; không viết `.spec.ts`; không thêm thư viện test frontend.
4. Không hạ cấp JWT/AES/TLS/audit/permission; không đưa secret thật vào docs/log/ảnh/response.
5. Không tuyên bố scale-out lớn/HA/K8s production hardening; không xử lý hạ tầng cloud ngoài repo trong Sprint 22.
6. Không revert/ghi đè thay đổi Sprint 13 chưa commit; không commit/push/merge/tag/PR nếu người dùng chưa chỉ thị.
7. Không sửa `AGENTS.md`/rules/blueprint trước khi có `CONF` + `ADR` và nguồn người dùng.
8. Không tạo item/code trước `CONF` + `DES`; không tuyên bố QA/DoD Pass khi chưa có bằng chứng.

### 2.3. Danh sách bỏ / giữ (đề xuất — chờ xác nhận)

**Loại bỏ hoặc đưa ra khỏi kiến trúc vận hành mặc định:**

| Thành phần/năng lực | Hiện trạng baseline | Đích đề xuất |
| :--- | :--- | :--- |
| Plugin runtime/deployer/container | `src/backend/.../modules/plugin/{runtime,deployer,...}`, mount `/var/run/docker.sock`, service `plugin-certs`, `catalog-*` trong [docker-compose.yml](../../../../docker-compose.yml) | Module in-process trong một JVM; không deployer/container plugin |
| Plugin gateway/gRPC data plane | `src/plugin-gateway`, `PluginDataServiceGrpc`, `quarkus-grpc`, `PluginDataClient`/`TypedQueryExecutor` cross-plugin | Module API/service in-process, contract view/module event trong tiến trình |
| Kafka bắt buộc/outbox relay | Service `kafka`, `kafka-ui`, `quarkus-kafka-client`, outbox relay cross-plugin | Sự kiện nội bộ in-process/outbox DB nếu cần; không cần container Kafka cho luồng chính |
| Plugin lifecycle/manifest | Install/enable/disable/uninstall/upgrade/rollback, artifact upload, `plugin.json` schema 2.2 chạy runtime, migration checksum theo schema, `plugin_schema_history` | `ModuleRegistry` + `tenant_modules`; Flyway thống nhất; metadata module tĩnh |
| Schema-per-(tenant, plugin) | `tenant_<id8>_<plugin>`, role `<schema>_owner/_app/_backup`, persistence unit `pu-<plugin>` | Một schema thống nhất + `tenant_id` + RLS fail-closed + role least privilege |
| Dynamic plugin UI | `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `plugin_token`, 10 project `*-plugin` trong [angular.json](../../../../src/frontend/web/angular.json) | Một web app + registry tĩnh/bundle same-origin theo module; route module tĩnh |
| Image builder/OCI/mTLS plugin | `distribution.type=IMAGE_REGISTRY`, OCI resolve, plugin certs/mTLS, `plugin_token` | Một backend image + web image; HTTPS qua proxy/web tùy chọn nếu triển khai |
| Dịch vụ nặng mặc định | PostgreSQL replica, PgBouncer, MongoDB, Kafka, MinIO, Vault, registry, ClamAV, Mailpit trong compose nhiều profile | Default 4 container `web`, `backend`, `postgres`, `redis`; dịch vụ nặng chỉ còn profile tùy chọn nếu không cản trở (tùy xác nhận) |

**Giữ nguyên:**

| Thành phần/năng lực | Yêu cầu |
| :--- | :--- |
| Multi-tenant & RLS | `tenant_id` từ context đã xác thực, RLS fail-closed trên mọi bảng tenant; role app không owner/không BYPASSRLS/không superuser |
| RBAC & permission | Role, permission, data scope; permission module seed và kiểm backend; UI chỉ phản ánh |
| 10 module nghiệp vụ | Catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp, inventory; giữ tính năng/luồng chính (AC-S22-06) |
| Entity Registry | Vẫn bắt buộc cho mọi entity module; điều chỉnh metadata `plugin_id` → `module_key` (hoặc tương đương) |
| UI/UX | 100% i18n, shared UI `@shared/*`, Zero-Emoji, stable element ID `kebab-case`, table/data-view sticky + filter/sort/column/row + context menu + URL state, anti-modal |
| Mobile | Ionic 8 + Angular giữ chức năng hiện có, gọi cùng API monolith |
| Audit & backup | Audit thao tác quan trọng; backup/restore/health trên topology mới; không lộ secret/PII |
| Quy trình SDLC | `CONF` → `SOL/ADR/DES` → item file riêng → code → một TR canonical → PM DoD; test PostgreSQL + Redis thật; `check-docs` |
| Working tree Sprint 13 | 111 file thay đổi chưa commit giữ nguyên, không revert/ghi đè |

## 3. Tiêu chí nghiệm thu (AC-S22-01…10) — đề xuất, chờ xác nhận

Quy ước: mỗi AC phải kiểm chứng được bằng lệnh/log/ảnh/báo cáo; cột **Desktop/Mobile** ghi N/A kèm lý do nếu không có UI. Các AC dưới đây được BA điều chỉnh từ HANDOFF-S22-001 cho đo được và giữ truy vết RAW/US/BR; **chưa phải AC đã duyệt** cho đến khi người dùng xác nhận tại mục 8.

| AC | Tiêu chí nghiệm thu đo được | Truy vết | Desktop/Mobile |
| :--- | :--- | :--- | :--- |
| AC-S22-01 | **Một backend artifact Quarkus duy nhất:** build một pipeline tạo một artifact chạy được chứa Core + cả 10 module nghiệp vụ in-process; khởi động một JVM backend phục vụ `/q/health` và API của cả 10 module khi được bật cho tenant; không còn plugin container/deployer/runtime container mode trong kiến trúc vận hành; default compose không có plugin container. Bằng chứng: log build 1 artifact, danh sách module nạp, gọi API đại diện 10 module trên cùng JVM, grep/static check không còn call-site deployer/runtime container/gateway active. | RAW §1; D1/D5; US-S22-03; BR-S22-04; S22-AC-01 | N/A (backend) |
| AC-S22-02 | **Bỏ các năng lực plugin/microservice đã nêu:** không còn gRPC data plane active (`cross_plugin_v1.proto`/server/gateway data), không cần Kafka để khởi động/chạy luồng chính, không còn image builder/OCI registry/mTLS plugin cert, không còn vòng đời install/uninstall/upgrade/rollback plugin, không còn manifest-driven schema/migration runtime; API plugin lifecycle cũ bị loại bỏ hoặc trả mã retired theo thiết kế; static check danh sách call-site/route/dependency cũ = 0 hoặc chỉ còn ngoài đường chạy đã được duyệt. | RAW §2 D2; US-S22-13; BR-S22-08; S22-AC-02 | N/A (backend) |
| AC-S22-03 | **Schema thống nhất + tenant_id + RLS + migration:** một schema thống nhất (đề xuất `public`; tên chính xác theo ADR) chứa dữ liệu tenant của 10 module; mọi bảng tenant có `tenant_id NOT NULL` và RLS `ENABLE` + `FORCE`, role app không owner/không `BYPASSRLS`; thiếu/rỗng tenant context fail-closed (0 dòng/không ghi được); test cross-tenant trên PostgreSQL thật cho cả 10 module Pass. Không còn schema `tenant_<id8>_<plugin>` được dùng runtime. Có công cụ/script migrate dữ liệu từ schema cũ: dry-run, backup, ánh xạ qua `tenant_plugins` (không đoán theo `id8`), idempotent, kiểm chứng số dòng/checksum, test fixture tenant migrate thành công, không mất dữ liệu, có rollback/giữ schema cũ đến khi nghiệm thu. | RAW §2 D2/D3; A-S22-02/A-S22-06; US-S22-06/07; BR-S22-02/09/10/11; S22-AC-03 | N/A (backend/DB) |
| AC-S22-04 | **ModuleRegistry + toggle theo tenant:** `ModuleRegistry` liệt kê 10 module (key, tên, dependency, permission, route UI/metadata); `tenant_modules` lưu trạng thái bật/tắt theo tenant; API quản trị bật/tắt có kiểm permission + audit và persisted; module tắt trả mã lỗi chuẩn hóa (`UPPER_SNAKE_CASE`, không lộ dữ liệu) ở API và bị ẩn/khóa ở UI; permission module được seed và kiểm backend; thay cơ chế plugin lifecycle; có test bật/tắt, permission, dependency và cross-tenant trên PostgreSQL/Redis thật. Nếu có màn hình quản trị module: Desktop ≥1280px và Mobile 390×844 (nếu DES-UI yêu cầu), `#id` ổn định, i18n 100%, 0 `console.error`. | RAW §2 D4; A-S22-04; US-S22-02/08; BR-S22-06/07; S22-AC-04 | Desktop bắt buộc nếu có UI quản trị; Mobile theo DES-UI (mặc định chỉ hiển thị module được bật) |
| AC-S22-05 | **Một web app tích hợp UI 10 module:** một build web app duy nhất phục vụ UI 10 module same-origin theo registry tĩnh/bundle; không còn request `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, không còn `plugin_token`; route module (đề xuất giữ `/apps/:key` hoặc route được duyệt) hoạt động/deep link hợp lý; giữ 100% i18n (chuỗi qua file i18n, không text tĩnh), shared UI `@shared/*`, Zero-Emoji, stable element ID, table/data-view standards (filter/sort/column-row/context menu/URL state); browser E2E 10 module screen trên Desktop 1280px+ và Mobile 390×844, overflow=0, touch target ≥40px, 0 `console.error`. | RAW §2 D2/D5; A-S22-05; US-S22-05; BR-S22-13/14; S22-AC-05 | Desktop + Mobile |
| AC-S22-06 | **Giữ đủ nghiệp vụ 10 module, không hồi quy:** regression matrix/E2E cho từng module trên monolith: catalog (types/items/lookup/import-export/system), org-structure (branch/department/membership/org-chart), employee (profile/assignment/self/change-request/onboarding/privacy), form (builder/public submit/entity write), workflow (definition/task/approval), attendance (check-in/request/leave/timesheet/lock/export/kiosk/report), document-template (template/preview/render/email/batch), in-app-notification (bell/list/settings), office-webapp (open/edit/save/version/permission/PDF), inventory (master/ledger/stock/receipt/issue/transfer/stocktake/period/audit). Tất cả luồng chính Pass; khác biệt hành vi (nếu có) phải ghi rõ và được người dùng chấp nhận; không mất chức năng mobile hiện có. | RAW §2 D3/D5; A-S22-01/A-S22-09; US-S22-05/11/12; BR-S22-12/15; S22-AC-06 | Desktop + Mobile (theo matrix mục 5) |
| AC-S22-07 | **Hạ tầng SME tối giản, đo được:** default compose/script chạy 1 lệnh từ môi trường sạch (sau khi có image): exit 0, 4/4 container `web`, `backend`, `postgres`, `redis` healthy; không cần Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container/Vault; health `/q/health/ready` + `/healthz` 200; backup logic + restore drill vào môi trường sạch Pass, đối chiếu dữ liệu; không mất dữ liệu khi backup/restore. Ghi số đo thực tế trong TR: RAM (mục tiêu đề xuất tổng limit ≤ 4 GB; nếu không đạt ghi số thực tế + owner), thời gian khởi động (mục tiêu đề xuất backend ready ≤60s, toàn stack healthy ≤120s trên host tham chiếu 4 vCPU/8 GB). | RAW §1; §2 D6; A-S22-07; US-S22-01/09; BR-S22-16/17; S22-AC-07 | Desktop/Mobile: web truy cập được sau 1 lệnh; admin UI nếu có; N/A backend |
| AC-S22-08 | **Tài liệu/quy chuẩn đồng bộ:** `AGENTS.md`, `.agents/rules/*`, `docs/system/architecture/SYSTEM_BLUEPRINT.md` được cập nhật theo modular monolith, ghi rõ điều khoản bị thay thế (supersede), điều khoản giữ, ADR ID + nguồn người dùng 2026-12-17/ngày/version; developer guide tạo module thay guide tạo plugin; local/deployment/onprem/k8s guides và user guide liên quan cập nhật (có ảnh nếu hành vi UI thay đổi); `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` exit 0, không link/ID lỗi; phân biệt quy định/đã triển khai/đã kiểm chứng/đề xuất/chưa kiểm chứng. | RAW §2 D7; US-S22-10; BR-S22-20; S22-AC-08 | N/A (tài liệu) |
| AC-S22-09 | **An toàn & chất lượng:** giữ cô lập tenant/RBAC/audit; backend tests chạy trên PostgreSQL + Redis thật (không H2/in-memory cho luồng chính), có test cross-tenant fail-closed, permission, module toggle, migration, audit; frontend không `.spec.ts`; QA E2E theo luồng nghiệp vụ end-to-end trên Desktop 1280px+ và Mobile 390×844, overflow=0, touch target ≥40px, 0 `console.error`, ảnh nghiệm thu nhúng trong một TR canonical duy nhất; 0 Critical/High mở. | RAW §2 D3; US-S22-06/08/11; BR-S22-01/02/03/07/18/19; S22-AC-09 | Desktop + Mobile |
| AC-S22-10 | **Ràng buộc thực hiện:** working tree Sprint 13 (111 file thay đổi) không bị revert/ghi đè — có đối chiếu trạng thái/diff trước sau; không commit/push/merge/tag/PR trong Sprint 22 khi chưa có chỉ thị rõ ràng của người dùng; không code khi chưa có `CONF` xác nhận + `DES`; `check-docs` Pass; không thay đổi ngoài write scope được PM giao. | RAW §6; US-S22-14; BR-S22-20/21; S22-AC-10 | N/A (quy trình) |

## 4. Ma trận Desktop / Mobile

Nguyên tắc: giữ trải nghiệm module hiện có; mọi màn hình/route thuộc luồng AC phải có `id` ổn định, i18n 100%, Zero-Emoji, shared UI, kiểm tra theo `ui_ux_standards`. Cột Mobile ghi tính năng theo `plugin.json` hiện tại; nếu DES-UI thay đổi phạm vi mobile phải cập nhật CONF.

| Module/màn hình | Desktop (>=1280px) | Mobile (390x844) | Ghi chú kiểm chứng |
| :--- | :--- | :--- | :--- |
| Core: đăng nhập, chọn tenant, tài khoản, RBAC | Đầy đủ | Theo màn hình hiện có (tối giản) | 0 `console.error`; route/auth |
| Core/Admin: bật/tắt module (`ModuleRegistry` UI) | Bắt buộc nếu có màn hình quản trị | Nếu DES-UI yêu cầu; mặc định chỉ hiển thị trạng thái module được bật | Permission admin + audit; test module tắt |
| Catalog (`catalog`) | Quản trị loại/bản ghi/quan hệ/quyền/import-export/system | `catalog_browse`, `catalog_picker` | `/apps/catalog`; mobile picker/browse |
| Organization (`org-structure`) | Chi nhánh/phòng ban/membership/branch access/org chart | `organization:org-chart:read` | `/apps/organization` |
| Employee (`employee`) | Hồ sơ, phân công, hợp đồng, yêu cầu thay đổi, tài liệu, onboarding, privacy | `employee:self:read`, `employee:self:update`, `employee:directory:read` | `/apps/employee`; menu contribution chuyển tĩnh |
| Form (`form`) | Builder, response, export | `form:public:fill` | `/apps/form`; public form route giữ nguyên |
| Workflow (`workflow`) | Định nghĩa, instance, task, báo cáo | `workflow:task:action`, `workflow:instance:read` | `/apps/workflow`; menu contribution chuyển tĩnh |
| Attendance (`attendance`) | Chấm công, ca, đơn từ, nghỉ phép, timesheet, báo cáo, kiosk | `attendance:checkin:self`, `attendance:request:submit`, `attendance:request:approve`, `attendance:timesheet:confirm` | `/apps/attendance`; kiosk route hiện có |
| Document Template (`document-template`) | Studio, data sources, preview/render, email, batch, audit | Đọc mẫu, xem trước, gửi email, duyệt mẫu | `/apps/document-template`; output drawer contribution chuyển tĩnh |
| In-app Notification (`in-app-notification`) | Bell, danh sách, cấu hình | `notification:read` | `/apps/in-app-notification`; bell/settings contribution chuyển tĩnh |
| Office WebApp (`office-webapp`) | Mở/sửa/lưu Word/Excel/PDF, phiên bản, quyền, export | Xem/tải tệp | `/apps/office`; luồng ERP Storage |
| Inventory (`inventory`) | 10 nhóm: kho/vị trí, SKU/UoM, tồn, nhập, xuất, chuyển, kiểm kê, thẻ kho, báo cáo, khóa kỳ | Quét/tra cứu tồn, nhận hàng, picking, chuyển kho, kiểm kê mù | `/apps/inventory` + 10 route con; `/apps/inventory/m` |
| Backend-only (DB/migration/tenant isolation) | N/A (kiểm API/DB/test) | N/A (kiểm API/DB/test) | Ghi lý do N/A trong TR |

## 5. Yêu cầu phi chức năng SME đo được (đề xuất — CHƯA ĐO)

| Mã | Yêu cầu | Mục tiêu đề xuất (chưa đo) | Cách đo/kiểm chứng | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| NFR-S22-01 | Số container mặc định | 4: `web`, `backend`, `postgres`, `redis`; proxy TLS là container thứ 5 tùy chọn profile `tls` | `docker compose config --services`, `docker compose ps` | Đề xuất, chờ xác nhận |
| NFR-S22-02 | Dịch vụ nặng | 0 bắt buộc: không Kafka, MongoDB, MinIO, read-replica, PgBouncer, ClamAV, OCI registry, plugin container, Vault | Khởi động default không cần chúng; grep compose/env | Đề xuất, chờ xác nhận |
| NFR-S22-03 | Cài/chạy 1 lệnh | 1 lệnh từ repo sạch sau khi có image: exit 0, 4/4 healthy, web mở được, đăng nhập/first-run thành công; rerun idempotent | Ghi lệnh/exit code/thời gian/log vào TR | Đề xuất, chưa đo |
| NFR-S22-04 | RAM mục tiêu | Tổng memory limit mặc định ≤ 4 GB (tham chiếu đề xuất: PostgreSQL 1 GB, Redis 256 MB, backend 2 GB, web 128 MB); đo RSS thực tế idle + luồng chính | `docker stats`/compose limits; ghi số đo trong TR. Baseline onprem hiện đặt limit 2g + 512m + 4g + 128m = 6,6 GB nên cần tối ưu nếu chốt ≤4 GB | Đề xuất, chưa đo |
| NFR-S22-05 | Thời gian khởi động | Trên host tham chiếu 4 vCPU/8 GB: backend `/q/health/ready` 200 ≤60s; 4 container healthy ≤120s sau khi image có local | Đo timestamp start→healthy; ghi log/TR | Đề xuất, chưa đo |
| NFR-S22-06 | Healthcheck | Backend `/q/health/ready`; web `/healthz`; container healthcheck; phản ánh DB/Redis | `docker compose ps`, curl; kịch bản DB/Redis down | Đề xuất, chưa đo |
| NFR-S22-07 | Backup/restore | 1 lệnh backup logic + 1 lệnh restore vào môi trường sạch; restore drill Pass; backup trước migration; không mất dữ liệu tenant; không lộ secret | Chạy thật trên PostgreSQL; đối chiếu dòng/checksum; ghi TR | Đề xuất, chưa đo |
| NFR-S22-08 | Không phụ thuộc dịch vụ ngoài | Chạy mặc định sau khi có image, không cần cloud/registry/SMTP bên ngoài cho luồng chính | Chạy default không mail/Mongo/Kafka; smoke luồng chính | Đề xuất, chưa đo |
| NFR-S22-09 | Cô lập tenant | 0 rò rỉ chéo tenant ở API/DB/cache/file/log/export mọi module; thiếu context fail-closed | Test xuyên tenant trên PostgreSQL/Redis thật; test thiếu/sai tenant | Bắt buộc theo D3; chưa có bằng chứng |
| NFR-S22-10 | Chất lượng kiểm thử | Backend PostgreSQL + Redis thật (không H2 cho luồng chính); frontend không `.spec.ts`; QA E2E Desktop/Mobile 0 `console.error`; ảnh trong một TR canonical | Chạy suite + QA browser; ghi TR | Bắt buộc theo AGENTS; chưa chạy |
| NFR-S22-11 | Scale-out/HA | Ngoài phạm vi Sprint 22; không tuyên bố đạt | Ghi rõ giới hạn tại CONF/REV | Đề xuất (A-S22-10), chờ xác nhận |

## 6. Giả định A-S22-01…10 và trạng thái xác nhận

Ghi chú: Người dùng chỉ nêu trực tiếp định hướng "loại bỏ dạng microservice và plugin hiện tại, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ". Không có giả định nào dưới đây được coi là đã người dùng xác nhận đầy đủ; riêng A-S22-03 có hướng trực tiếp nhưng phạm vi "bỏ hẳn/không dual-mode" vẫn cần xác nhận.

| Mã | Nội dung giả định | Mặc định đề xuất | Trạng thái |
| :--- | :--- | :--- | :--- |
| A-S22-01 | Giữ đúng 10 module nghiệp vụ hiện có, không thêm nghiệp vụ mới | Giữ 10 module | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-02 | Multi-tenant: một PostgreSQL, một schema thống nhất `public`, `tenant_id` + RLS fail-closed mọi bảng tenant | Đề xuất chốt | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-03 | Bỏ hẳn mã nguồn plugin runtime/deployer/gateway/gRPC/Kafka khỏi nhánh chính (không dual-mode) | Đề xuất bỏ hẳn (hướng "loại bỏ dạng microservice và plugin hiện tại" là chỉ thị trực tiếp; mức độ bỏ hẳn/không dual-mode cần xác nhận) | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-04 | Module bật/tắt theo tenant bằng `tenant_modules` + `ModuleRegistry`; không còn cài/gỡ/nâng cấp plugin runtime | Đề xuất chốt | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-05 | UI module build cùng pipeline web app, phục vụ same-origin theo registry tĩnh; không còn `plugin_token`, `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/runtime/*` | Đề xuất chốt | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-06 | Dữ liệu cũ ở `tenant_<id8>_<plugin>` migrate bằng công cụ/script có kiểm thử sang schema thống nhất; không mất dữ liệu tenant | Đề xuất chốt | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-07 | Hạ tầng tối thiểu 4 container (web, backend, postgres, redis); Kafka/Mongo/MinIO/read-replica/PgBouncer không bắt buộc (giữ tùy chọn ngoài default nếu không cản trở) | Đề xuất chốt | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-08 | Mã nguồn module nghiệp vụ ở `plugins/` tái cấu trúc thành module in-process; giữ đường dẫn cũ hay đổi tên thư mục cần quyết định theo chi phí link tài liệu lịch sử | Architect đề xuất, ghi rõ | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-09 | Mobile Ionic giữ nguyên chức năng hiện có, gọi cùng API monolith | Đề xuất chốt | Đề xuất — chờ người dùng xác nhận (Pending) |
| A-S22-10 | Phạm vi scale-out lớn, K8s production hardening không thuộc Sprint 22 | Đề xuất loại trừ | Đề xuất — chờ người dùng xác nhận (Pending) |

## 7. Câu hỏi cần người dùng xác nhận

| Mã | Câu hỏi | Đề xuất mặc định (chưa chốt) | Liên quan |
| :--- | :--- | :--- | :--- |
| Q-S22-01 | Xác nhận D1–D7 (RAW §2) và A-S22-01…10 (RAW §5) có phải scope Sprint 22 không? | Giữ theo RAW, chờ xác nhận | Toàn bộ scope/AC |
| Q-S22-02 | Có giữ đúng 10 module hiện có, không thêm/bớt trong Sprint 22? | Giữ 10 | A-S22-01; AC-S22-06 |
| Q-S22-03 | Schema thống nhất tên gì (`public` hay schema riêng)? Có giữ Database-per-Tenant tùy chọn cho tương lai? | `public` (đề xuất); Database-per-Tenant ngoài mặc định | A-S22-02; AC-S22-03 |
| Q-S22-04 | Bỏ hẳn code plugin runtime/gateway/gRPC/Kafka khỏi nhánh chính (không dual-mode) hay giữ optional? Kafka/Mongo/MinIO có được giữ dưới profile tùy chọn? | Bỏ hẳn khỏi kiến trúc vận hành; dịch vụ nặng chỉ còn profile tùy chọn nếu người dùng muốn | A-S22-03/A-S22-07; AC-S22-02/07 |
| Q-S22-05 | Module toggle có state `ACTIVE/INACTIVE` hay theo gói? Tắt module thì giữ dữ liệu hay xóa? Module mặc định cho tenant mới? Module dependency xử lý thế nào? | `ACTIVE/INACTIVE` + giữ dữ liệu; default/dependency do DES chốt | A-S22-04; AC-S22-04 |
| Q-S22-06 | Route UI giữ `/apps/:key` hay đổi `/modules/:key`? Có giữ deep link cũ? | Giữ `/apps/:key` để giảm hồi quy; alias nếu đổi | A-S22-05; AC-S22-05 |
| Q-S22-07 | Migration chạy bằng script offline hay tích hợp trong app? Cửa sổ downtime/rollback bao lâu? Có cần backup/restore/export theo từng tenant không? | Script offline có dry-run + backup; giữ schema cũ đến khi nghiệm thu; có restore drill | A-S22-06; AC-S22-03/07 |
| Q-S22-08 | Chấp nhận 4 container + proxy TLS là container tùy chọn? Có đồng ý mục tiêu tham chiếu RAM ≤4 GB, backend ready ≤60s, stack healthy ≤120s trên 4 vCPU/8 GB không? | Đồng ý mục tiêu đề xuất; đo thực tế tại QA | A-S22-07; NFR-S22-04/05 |
| Q-S22-09 | Cấu trúc source giữ `plugins/` hay đổi sang `modules/`? Có giữ `plugin.json`/migration cũ làm tài liệu lịch sử không? | Architect đề xuất; không xóa lịch sử đột ngột | A-S22-08; AC-S22-08 |
| Q-S22-10 | Mobile giữ nguyên? K8s/scale-out/HA ngoài phạm vi? | Có | A-S22-09/A-S22-10 |
| Q-S22-11 | Cross-module data trong monolith dùng module API/service in-process hay contract view DB? Entity Registry giữ metadata nào? | Architect quyết tại ADR/DES; BA yêu cầu ranh giới rõ, không gRPC/Kafka bắt buộc | D2/D3; AC-S22-01/09 |
| Q-S22-12 | Có cần màn hình quản trị bật/tắt module không? Desktop + Mobile hay chỉ Desktop? | Desktop có màn hình quản trị; Mobile chỉ hiển thị module được bật (nếu DES-UI yêu cầu thì kiểm thêm) | A-S22-04/A-S22-05; AC-S22-04/05 |
| Q-S22-13 | Có cần migration/cleanup xóa schema cũ ngay trong Sprint 22 hay giữ lại sau cửa sổ rollback? | Không DROP trước backup/verify/restore drill; ghi kế hoạch dọn sau | A-S22-06; AC-S22-03 |

## 8. Confirmation Checklist

| STT | Hạng mục | Trạng thái | Nguồn/Bằng chứng |
| :--- | :--- | :--- | :--- |
| 1 | Nguyên văn yêu cầu người dùng được lưu, không sửa chữ | Đạt | [RAW-S22-001 §1](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) (2026-12-17) |
| 2 | Tách rõ lời người dùng và diễn giải/giả định | Đạt | RAW §1/§2/§5; [ANL-S22-001 §1](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) |
| 3 | Phạm vi IN/OUT và danh sách bỏ/giữ | **Đề xuất — Pending** | CONF §2; chờ người dùng xác nhận |
| 4 | AC-S22-01…10 có tiêu chí kiểm chứng và truy vết | **Đề xuất — Pending** | CONF §3; chờ người dùng xác nhận |
| 5 | Giả định A-S22-01…10 | **Pending** | CONF §6; tất cả "Đề xuất — chờ người dùng xác nhận" |
| 6 | Ma trận Desktop/Mobile | **Đề xuất — Pending** | CONF §4; chờ xác nhận (đặc biệt màn hình quản trị module) |
| 7 | NFR SME đo được | **Đề xuất, CHƯA ĐO — Pending** | CONF §5; số liệu sẽ đo tại bước 06–08 |
| 8 | Câu hỏi mở Q-S22-01…13 | **Pending** | CONF §7; chờ người dùng trả lời |
| 9 | Người dùng xác nhận scope/AC (chat/chữ ký/nguồn ghi rõ người, thời điểm, nội dung, phiên bản) | **Chưa có — Pending** | Chưa có xác nhận ngoài chỉ thị định hướng 2026-12-17 |
| 10 | Tuyên bố `Approved` | **Chưa có** | BA/PM không tự ký thay khách hàng; theo [agent_ba.md](../../../../.agents/rules/agent_ba.md) mục 2 |

## 9. Gate và điều kiện chuyển bước

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Nguồn = chỉ thị người dùng 2026-12-17 (mở Sprint theo yêu cầu trực tiếp)** cho định hướng bỏ microservice/plugin, chuyển monolithic phù hợp SME; **chi tiết scope/AC + A-S22-01…10 = Pending — chờ người dùng xác nhận** | Người dùng/khách hàng | [RAW-S22-001 §1–2, §5](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md); CONF-S22-001 1.0 |
| Design ready | Pending | Architect/reviewer | Chưa có SOL/ADR/DES |
| Rule/blueprint update | Pending — chỉ sau CONF + ADR có nguồn | PM/BA | Chưa có |
| QA sign-off | Pending | QA | Chưa có |
| PM đánh giá DoD | Pending | PM | Chưa có |
| Customer acceptance | Pending | Khách hàng | Chưa có |
| Closure | Pending | PM sau nghiệm thu | Chưa có |

**Điều kiện bắt buộc trước khi chuyển Architect:** người dùng xác nhận scope/AC tại CONF (hoặc ghi rõ phần nào được chấp thuận, phần nào còn Pending). Trước thời điểm đó, Architect chỉ đọc/phân tích chuẩn bị, không chốt `SOL/ADR/DES` cuối và không code; mọi thay đổi rule/blueprint vẫn giữ nguyên hiện hành.
