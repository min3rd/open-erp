# Phân Tích Yêu Cầu — Sprint 22: Chuyển open-erp sang Modular Monolith cho doanh nghiệp vừa và nhỏ (SME)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ANL-S22-001 / Phân tích yêu cầu / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Draft — chưa được duyệt / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; `sdlc-pm` đối soát nguồn; người dùng duyệt scope/AC tại CONF |
| Đầu vào | [RAW-S22-001](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) 0.2; [READ-S22-001](../00_READING_GUIDE.md) 1.0; [HANDOFF-S22-001](../01_raw_notes/02_HANDOFF-S22-001_sdlc_ba_work_order.md) 1.0; baseline branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 chưa commit |
| Đọc trước / đọc tiếp | [RAW-S22-001](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) · [READ-S22-001](../00_READING_GUIDE.md) / [BENCH-S22-001](../03_benchmarks/01_BENCH-S22-001_modular_monolith_benchmarks.md) · [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) |

> Tài liệu này **phân tích yêu cầu**, không thiết kế kỹ thuật, không chốt phương án kiến trúc và không trả lời thay người dùng. Mọi đề xuất về cấu trúc thư mục, tên schema, cơ chế module, migration hay API chỉ là **đầu vào để Architect và người dùng cân nhắc**. Không dùng tài liệu này để mở code.

## 1. Tóm tắt điều hành

1. Người dùng phiên chính ngày 2026-12-17 yêu cầu trực tiếp: **loại bỏ dạng microservice và plugin hiện tại, chuyển open-erp về kiến trúc monolithic phù hợp doanh nghiệp vừa và nhỏ (SME)** ([RAW-S22-001 mục 1](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md)).
2. Hiện trạng baseline (`453e9017` + working tree Sprint 13) là một nền tảng nhiều lớp: Core Quarkus + 10 module nghiệp vụ đóng gói như plugin (`plugins/*`, mỗi module có `plugin.json` schema 2.2, migration và UI riêng), runtime/deployer plugin trong `modules/plugin` (~174 file Java), gateway riêng `src/plugin-gateway` cho gRPC, manifest/UI động phía web, schema PostgreSQL riêng `tenant_<id8>_<plugin>` cho từng cặp `(tenant, plugin)`, cross-plugin qua gRPC/Kafka/outbox và contract view `api_*_v`.
3. Với SME, chi phí vận hành và bảo trì mô hình trên không tương xứng: nhiều service/container/profile, cấp phát schema/role/credential theo từng cặp tenant-plugin, vòng đời cài/gỡ/nâng cấp plugin, thêm một hop gRPC/Kafka và một cơ chế nạp UI động. Nền tảng đã có bằng chứng in-process khả thi: `deployments/onprem/backend-bundle/pom.xml` gom Core lib + 9 plugin lib + asset thành một JVM duy nhất; `deployments/onprem/docker-compose.onprem.yml` đã mô tả topology 4 container mặc định. Tuy nhiên bundle này vẫn giữ manifest/lifecycle/schema plugin, chưa gồm module `inventory` thứ 10 và chưa bỏ các đường runtime plugin.
4. Yêu cầu làm rõ hai nhóm chức năng phải giữ nguyên giá trị: (a) **nghiệp vụ của 10 module** và trải nghiệm Desktop/Mobile hiện có; (b) **nền tảng an toàn**: multi-tenant `tenant_id` + RLS fail-closed, RBAC, permission module, audit, 100% i18n, shared UI, stable element ID, Entity Registry, backup/restore/health, test trên PostgreSQL + Redis thật.
5. Yêu cầu **xung đột trực tiếp** với các điều khoản hiện hành trong [AGENTS.md](../../../../AGENTS.md) (ranh giới Core/Plugin, điều cấm #24/#25, stack Kafka/Mongo/read-replica), [agent_architect.md](../../../../.agents/rules/agent_architect.md), [agent_developer.md](../../../../.agents/rules/agent_developer.md) và [SYSTEM_BLUEPRINT.md](../../../system/architecture/SYSTEM_BLUEPRINT.md). Vì vậy Architect phải có ADR nêu rõ điều khoản bị thay thế và điều khoản được giữ; PM/BA chỉ cập nhật rule/blueprint sau khi có `CONF` + `ADR` và nguồn người dùng.
6. **Phần người dùng giao trực tiếp** là định hướng chuyển sang monolithic cho SME. Các diễn giải chi tiết D1–D7 (RAW §2) và giả định kỹ thuật A-S22-01…10 (RAW §5) là **đề xuất, đang Pending**; BA không tự ký thay khách hàng. Theo [agent_ba.md](../../../../.agents/rules/agent_ba.md) mục 2, chưa chuyển giao thiết kế/không code cho đến khi người dùng xác nhận scope/AC.
7. Rủi ro lớn nhất của Sprint 22 không phải là viết lại cấu trúc package, mà là **dữ liệu và cô lập tenant**: gộp từ nhiều schema `tenant_<id8>_<plugin>` sang một schema thống nhất có thể làm mất dữ liệu, trùng lặp/ánh xạ sai tenant hoặc làm mất lớp cô lập vật lý hiện có nếu RLS/role/tenant context không fail-closed. Rủi ro thứ hai là **hồi quy nghiệp vụ 10 module** và **phá vỡ working tree Sprint 13 chưa commit**.

## 2. Problem statement: vấn đề thực và mong muốn

### 2.1. Vấn đề thực có bằng chứng trong repo baseline

Các điểm dưới đây là đọc source/config tại baseline, không phải số đo production và không phải lời phàn nàn trực tiếp của người dùng:

| Mã | Vấn đề | Bằng chứng baseline | Ảnh hưởng với SME |
| :--- | :--- | :--- | :--- |
| P-S22-01 | Vận hành nhiều dịch vụ/container và profile | [docker-compose.yml](../../../../docker-compose.yml) có `postgres-primary`, `redis`, `postgres-replica`, `pgbouncer`, `mongodb`, `kafka`, `kafka-ui`, `minio`, `mailpit`, `registry`, `vault`, `clamav`, `plugin-certs`, `backend-dev`, các service plugin container (`catalog-*`), `backend-scale`, `web-dev`, `mobile-dev`; `backend-dev` mount `/var/run/docker.sock` và đặt `OPENERP_PLUGIN_DEPLOYER_RUNTIME=docker`; `src/plugin-gateway` là service riêng cho `PluginDataServiceGrpc` | SME khó cài đặt, nâng cấp, sao lưu và giám sát; yêu cầu Docker socket và mạng plugin tăng rủi ro bảo mật/vận hành |
| P-S22-02 | Vòng đời plugin và manifest nặng | [plugins/pom.xml](../../../../plugins/pom.xml) build 10 module + `sdk` + `persistence-spi`; mỗi module có `plugin.json` schema 2.2 (permission, entity, migration checksum, `distribution.type=IMAGE_REGISTRY`, `ui_manifest`); `src/backend` có `modules/plugin` ~174 file (runtime, deployer, datasource, migration, manifest, credential, health, backup/restore) | Mỗi thay đổi module phải theo vòng đời install/enable/disable/upgrade/rollback, checksum manifest, credential/schema provisioning; khó hiểu và khó bảo trì với đội IT nhỏ |
| P-S22-03 | Schema-per-(tenant, plugin) và role-per-pair | TenantDatasourceService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`, đã xóa trong Sprint 22) tạo schema `tenant_<id8>_<plugin>` (id8 là 8 ký tự hex đầu của tenant UUID; plugin key chuẩn hóa `[a-z0-9]`, tối đa 40 ký tự), role `<schema>_owner`, `<schema>_app`, `<schema>_backup`; migration chạy theo schema; persistence unit `pu-<plugin>`/`TenantSchemaConnectionProvider` đặt `search_path` theo request | Số schema/role/credential tăng theo `số tenant × số module`; vận hành, backup, restore, migration và kiểm toán phức tạp; thêm PgBouncer/dedicated pool càng nặng hơn |
| P-S22-04 | Cô lập tenant không đồng nhất | Theo hiện trạng Sprint 21 ([READ-S21-001](../../sprint_21_plugin_direct_db/00_READING_GUIDE.md)), phần lớn module dựa vào schema isolation; chỉ `inventory` (migration `V1.0.4__inventory_rls_immutability.sql`) và `document-template` (`V1.0.2__tenant_rls_role_binding.sql`) có RLS policy. Các module còn lại chưa có RLS trên schema riêng | Khi gộp về một schema thống nhất, không có RLS trên mọi bảng tenant là lỗ hổng nghiêm trọng; không thể chỉ dựa vào tên schema hay code lọc |
| P-S22-05 | Cross-plugin data phụ thuộc gRPC/Kafka/contract view | `plugins/*/plugin.json` khai báo `cross_plugin_reads` (ví dụ catalog cung cấp `api_catalog_type_v`/`api_catalog_item_v`; organization cung cấp `api_org_branch_v`/`api_org_department_v`; employee cung cấp `api_employee_identity_v`/`api_employee_assignment_v`/`api_employee_profile_v`; form cung cấp `api_form_response_v`/`api_form_file_v`; workflow cung cấp `api_workflow_instance_v`); `src/backend/pom.xml` phụ thuộc `plugin-sdk` (gRPC), `quarkus-grpc`, `quarkus-kafka-client`; inventory publish/subscribe event qua outbox/Kafka | Thêm dịch vụ trung gian, proto, outbox relay, contract view và kiểm soát quyền cho những luồng gọi nội bộ trong cùng một sản phẩm; SME không cần độ phức tạp phân tán này |
| P-S22-06 | Dynamic plugin UI và token runtime | plugin-host.service.ts (path lịch sử: `src/frontend/shared/plugin-host/plugin-host.service.ts`, đã xóa/đổi tên trong Sprint 22) gọi `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, ghép `plugin_token` vào `/api/v1/plugins/runtime/{pluginKey}/...`; plugin-screen-host.component.ts (path lịch sử: `src/frontend/web/src/app/features/apps/plugin-screen-host.component.ts`, đã xóa/đổi tên trong Sprint 22) nạp custom element theo manifest; [angular.json](../../../../src/frontend/web/angular.json) có 10 project `*-plugin` build độc lập vào `META-INF/resources` | Phải bảo trì manifest UI, session token ngắn hạn, gateway runtime, Shadow DOM/feature flag và 10 pipeline build UI riêng; deep link/route và slot trở nên khó kiểm soát hơn |
| P-S22-07 | Tài liệu/quy chuẩn ràng buộc mô hình cũ | [AGENTS.md](../../../../AGENTS.md) yêu cầu nghiệp vụ phải tách plugin, đăng ký Entity Registry; điều cấm #24/#25 ràng buộc gRPC/Kafka/schema `tenant_<id8>_<plugin>`; [SYSTEM_BLUEPRINT.md](../../../system/architecture/SYSTEM_BLUEPRINT.md) mô tả "Microservices & Modular Plugin-based Architecture" với Kafka/MongoDB/Replica-Set | Nếu không cập nhật đồng bộ, developer/Architect/QA sẽ tiếp tục tạo code theo mô hình plugin cũ; ngược lại, không được tự sửa rule trước khi có ADR/nguồn |
| P-S22-08 | Bundle on-prem chưa phủ đủ 10 module và vẫn dính cơ chế plugin | deployments/onprem/backend-bundle/pom.xml (path lịch sử: `deployments/onprem/backend-bundle/pom.xml`, đã xóa/đổi tên trong Sprint 22) gồm Core lib + 9 plugin lib (không có `plugin-inventory`), copy `plugin-manifests`, `plugin-migrations`, `META-INF/plugin-ui`; docker-compose.onprem.yml (path lịch sử: `deployments/onprem/docker-compose.onprem.yml`, đã xóa/đổi tên trong Sprint 22) đặt `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_BUNDLE_MANIFEST`, secret `OPENERP_PLUGIN_FANOUT_TOKEN_FILE`, `OPENERP_PLUGIN_MASTER_KEY_FILE` | Đã chứng minh in-process khả thi nhưng chưa phải monolith thật; nếu chuyển sang monolith phải hợp nhất `inventory` và bỏ các cơ chế manifest/token/fanout còn lại |

### 2.2. Mong muốn của người dùng (diễn giải có kiểm soát)

Yêu cầu "loại bỏ dạng microservice và plugin hiện tại, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ" thể hiện mong muốn:

- **Đơn giản vận hành:** một sản phẩm backend duy nhất, một web app duy nhất, một PostgreSQL và một Redis là đủ cho một doanh nghiệp SME; cài/chạy nhanh, ít container, ít cấu hình.
- **Đơn giản phát triển:** thêm/sửa nghiệp vụ trong cùng codebase và cùng pipeline build/test; không phải làm plugin manifest, image registry, mTLS, deployer hay nhiều schema.
- **Bật/tắt nghiệp vụ theo nhu cầu:** doanh nghiệp chỉ dùng một số module (ví dụ kho, nhân sự, chấm công) mà không cần cài/gỡ plugin runtime; quyền và giao diện phải theo cấu hình đó.
- **Giữ giá trị cốt lõi:** dữ liệu tenant vẫn an toàn tuyệt đối; ứng dụng vẫn đa ngôn ngữ, dùng chung UI, có audit/backup và giữ đủ nghiệp vụ đã có.

Các mong muốn này **hợp lý**, nhưng chưa có bằng chứng định lượng về giảm RAM/thời gian khởi động hay cải thiện năng suất trong repo. BA không tự tạo số liệu; mọi ngưỡng SME là **mục tiêu đề xuất, chưa đo**, Architect/QA phải đo và ghi bằng chứng.

### 2.3. Điều không phải vấn đề

- Không phải bug chức năng hiện tại: hệ thống đang chạy theo kiến trúc plugin/microservice hiện hành; yêu cầu đổi mô hình sản phẩm và kiến trúc.
- Không phải yêu cầu bỏ multi-tenant: phải giữ `tenant_id` + RLS; không chuyển sang single-tenant-only.
- Không phải yêu cầu bỏ RBAC, permission, audit, i18n, shared UI, stable element ID hay table/data-view standards.
- Không phải yêu cầu thêm nghiệp vụ mới hoặc đổi quy trình nghiệp vụ đã có AC.
- Không phải yêu cầu scale-out lớn/HA/K8s production hardening trong Sprint 22 (đề xuất loại trừ, chờ xác nhận A-S22-10).

### 2.4. Chi phí chuyển đổi

| Nhóm chi phí | Nội dung |
| :--- | :--- |
| Bảo mật/cô lập tenant | Bỏ schema-per-plugin làm mất một lớp cô lập vật lý; phải bù bằng RLS fail-closed, role least privilege, tenant context theo request, test xuyên tenant và kiểm soát module boundary trong cùng tiến trình |
| Dữ liệu | Phải kiểm kê schema/role/dữ liệu hiện có, backup, ánh xạ `tenant_id`/module key, copy dữ liệu, kiểm chứng số dòng/checksum, đổi migration history, rollback và giữ dữ liệu không mất |
| Kỹ thuật | Gộp 10 module in-process, bỏ `modules/plugin` runtime/deployer/gateway, thay `plugin-sdk`/`persistence-spi` call-site, gộp build Maven/Flyway, thay dynamic plugin UI bằng bundle tĩnh, giữ module boundary |
| Nghiệp vụ | 10 module có tổng cộng hàng chục Resource/API, hàng trăm UI screen/component và nhiều luồng cross-module; mọi luồng chính phải regression test trên monolith |
| Vận hành/tài liệu | Cập nhật compose/onprem/k8s docs, script backup/restore/health, rule/AGENTS/blueprint và developer/user guides; cập nhật hoặc thay thế quy trình tạo plugin bằng tạo module |
| Quy trình | Cần `CONF` xác nhận chi tiết, `ADR` thay thế các điều khoản xung đột, review thiết kế, item file riêng, QA một TR canonical và DoD; không được nhảy cóc |

## 3. Stakeholder và actor

| Actor | Bối cảnh | Điều họ cần | Tiêu chí thành công |
| :--- | :--- | :--- | :--- |
| Chủ doanh nghiệp SME / Tenant admin | Doanh nghiệp vừa/nhỏ, đội IT mỏng hoặc thuê ngoài | Cài đặt/chạy/nâng cấp/báo cáo đơn giản; bật tắt nghiệp vụ theo nhu cầu; dữ liệu an toàn; sao lưu khôi phục được | Một lệnh chạy; ít container; không cần đội vận hành Kafka/Mongo/K8s; module bật/tắt rõ ràng |
| Người dùng cuối | Nhân viên, quản lý, HR, kho, kế toán... dùng Web/Mobile | Màn hình quen thuộc, dữ liệu đúng, quyền đúng, không hồi quy; mobile dùng được | Luồng nghiệp vụ 10 module Pass E2E Desktop/Mobile; 0 `console.error`; 0 Critical/High |
| Platform admin | Quản trị nền tảng, cấp tenant, hỗ trợ tenant | Quản lý tenant, gói/module, quyền, audit, vẫn cô lập tenant | Không truy cập dữ liệu tenant trái phép; thao tác quản trị có audit |
| Developer module | Phát triển nghiệp vụ trong repo open-erp | Codebase một backend/một web, ranh giới module rõ, test dễ chạy, không phải làm manifest/image/gRPC | Tạo module mới trong monolith; build/test trên PostgreSQL + Redis thật; không sửa cross-module tùy tiện |
| DevOps/SRE on-prem | Triển khai, backup, restore, nâng cấp cho khách SME | Topology tối giản, healthcheck, biến môi trường/secret rõ, lệnh vận hành chuẩn | 4 container healthy; backup/restore drill Pass; nâng cấp không mất dữ liệu |
| QA/QC | Kiểm thử end-to-end và bảo mật | Seed/migration rõ, ID ổn định, kịch bản tenant isolation, ảnh nghiệm thu | Một TR canonical; AC Pass có bằng chứng; 0 Critical/High mở |
| Security/Compliance | Cô lập tenant, quyền, audit, PII | RLS fail-closed mọi bảng tenant; không có đường vòng; audit đầy đủ; không lộ secret | Test xuyên tenant bị chặn; DB role không BYPASSRLS; log/response không chứa secret/PII |
| Khách hàng hiện hữu có dữ liệu | Dữ liệu đang ở schema `tenant_<id8>_<plugin>` | Chuyển đổi không mất dữ liệu, có backup/rollback và hướng dẫn | Migration test Pass; số dòng/checksum khớp; rollback đã kiểm chứng |
| PM/BA/Architect | Điều phối, xác nhận scope, thiết kế | Nguồn rõ, AC đo được, xung đột rule được xử lý bằng ADR | `CONF` có nguồn người dùng; `ADR/DES` truy vết AC; không tự ký thay khách hàng |

## 4. User stories (đề xuất của BA — chưa được duyệt)

| Mã | User story | Truy vết |
| :--- | :--- | :--- |
| US-S22-01 | Là chủ doanh nghiệp/tenant admin SME, tôi muốn cài và chạy toàn bộ open-erp bằng một lệnh với ít dịch vụ để vận hành với đội IT nhỏ. | RAW §1; D6; A-S22-07; AC-S22-07 |
| US-S22-02 | Là tenant admin, tôi muốn bật/tắt từng module nghiệp vụ theo nhu cầu công ty mà không phải cài/gỡ plugin hay khởi động lại nhiều dịch vụ. | RAW §2 D4; A-S22-04; AC-S22-04 |
| US-S22-03 | Là developer, tôi muốn thêm/sửa nghiệp vụ trong một codebase backend duy nhất có ranh giới module rõ ràng để build và test đơn giản. | RAW §2 D1/D5; A-S22-03; AC-S22-01/02 |
| US-S22-04 | Là developer, tôi muốn module gọi module khác qua API in-process hoặc cơ chế dữ liệu được kiểm soát thay vì gRPC/Kafka để giảm phức tạp mà vẫn giữ ranh giới. | RAW §2 D2/D3; AC-S22-01/02/06/09 |
| US-S22-05 | Là người dùng, tôi muốn dùng một web app thống nhất với menu/route module như hiện tại, không thấy khác biệt luồng nghiệp vụ. | RAW §2 D5; A-S22-05; AC-S22-05/06 |
| US-S22-06 | Là tenant admin/security, tôi muốn dữ liệu của tenant tôi được cô lập tuyệt đối bằng `tenant_id` + RLS fail-closed. | RAW §2 D3; A-S22-02; AC-S22-03/09 |
| US-S22-07 | Là khách hàng hiện hữu, tôi muốn dữ liệu đang có ở schema `tenant_<id8>_<plugin>` được chuyển sang schema thống nhất không mất dữ liệu, có backup/rollback. | RAW §2 D2/D3; A-S22-06; AC-S22-03 |
| US-S22-08 | Là platform admin/tenant admin, tôi muốn permission module được seed và thực thi ở backend; module tắt thì API bị chặn và UI ẩn/khóa. | RAW §2 D3/D4; AC-S22-04/09 |
| US-S22-09 | Là DevOps/SRE SME, tôi muốn backup/restore/health hoạt động trên topology 4 container và không cần Kafka/Mongo/MinIO/read-replica/PgBouncer. | RAW §2 D6; A-S22-07; AC-S22-07 |
| US-S22-10 | Là developer/Architect, tôi muốn Entity Registry và tài liệu quy chuẩn được cập nhật cho monolith để code mới không rơi lại mô hình plugin. | RAW §2 D3/D7; AC-S22-08/09 |
| US-S22-11 | Là QA, tôi muốn kiểm thử end-to-end 10 module trên PostgreSQL/Redis thật và desktop/mobile, có một TR canonical. | RAW §2 D3; AC-S22-06/09 |
| US-S22-12 | Là người dùng Mobile, tôi muốn giữ chức năng mobile hiện có khi gọi cùng API monolith. | A-S22-09; AC-S22-06 |
| US-S22-13 | Là nhà phát triển/vận hành nâng cấp, tôi muốn không còn vòng đời install/uninstall/upgrade plugin, image registry, mTLS plugin cert; nâng cấp theo phiên bản ứng dụng. | RAW §2 D2/D5; A-S22-03; AC-S22-02/08 |
| US-S22-14 | Là PM/QA, tôi muốn working tree Sprint 13 không bị ảnh hưởng và không commit/push/merge/tag/PR ngoài chỉ thị. | RAW §6; AC-S22-10 |

## 5. Business rules (đề xuất — phải xác nhận tại CONF)

| Mã | Quy tắc | Nguồn |
| :--- | :--- | :--- |
| BR-S22-01 | Tenant context chỉ lấy từ token/phiên đã xác thực; không nhận `tenant_id` từ client, query param, header hay body. | AGENTS multi-tenant; RAW §3 D3 |
| BR-S22-02 | Mọi bảng dữ liệu tenant của mọi module phải có `tenant_id NOT NULL` và RLS được bật; thiếu tenant context hoặc context rỗng phải fail-closed (không trả/ghi dữ liệu). | RAW §2 D3; §5 A-S22-02 |
| BR-S22-03 | Không rò rỉ dữ liệu chéo tenant qua API, cache, queue/event, file storage, log, export hay báo cáo; test xuyên tenant là bắt buộc. | AGENTS; D3 |
| BR-S22-04 | Một backend artifact Quarkus duy nhất chứa Core + cả 10 module nghiệp vụ in-process; không còn plugin container/deployer/runtime container mode trong kiến trúc vận hành. | RAW §1; D1/D5; A-S22-03 |
| BR-S22-05 | Module sở hữu bảng/entity của mình; truy cập chéo module chỉ qua API/service công bố hoặc contract view/event được duyệt; không dùng trực tiếp repository/entity của module khác, không khai báo bảng/cột bằng chuỗi cho data access, không DDL runtime. | D3; AGENTS điều cấm #24; Sprint 21 Entity/Repository |
| BR-S22-06 | Bật/tắt module theo tenant bằng `ModuleRegistry` + bảng trạng thái (`tenant_modules` đề xuất), thực thi ở API + UI; module tắt trả mã lỗi chuẩn hóa và không lộ dữ liệu. | D4; A-S22-04 |
| BR-S22-07 | Permission của module được seed và kiểm ở backend (RBAC); UI chỉ phản ánh quyền; không tin kiểm tra phía client. | D3; AGENTS RBAC |
| BR-S22-08 | Loại bỏ vòng đời plugin runtime: install/enable/disable/uninstall/upgrade/rollback, artifact upload, image builder/OCI registry, mTLS plugin cert, plugin token/session, dynamic UI manifest/runtime gateway, manifest-driven schema/migration. | D2; A-S22-03; A-S22-05 |
| BR-S22-09 | Migration dữ liệu từ `tenant_<id8>_<plugin>` sang schema thống nhất phải có backup trước, dry-run, idempotent, kiểm chứng số dòng/checksum, bảo toàn khóa/ID/tenant_id và không mất dữ liệu nghiệp vụ. | D2/D3; A-S22-06 |
| BR-S22-10 | Ánh xạ tenant khi migrate phải dựa trên ledger/`tenant_plugins` (tenant UUID + plugin key), không chỉ dựa vào chuỗi `id8` của tên schema; phát hiện trùng `id8`, schema mồ côi/không thuộc ledger phải dừng và fail-closed để xử lý thủ công. | Hiện trạng `TenantDatasourceService`; A-S22-06 |
| BR-S22-11 | Schema thống nhất (đề xuất `public`; tên chính xác do ADR) chứa dữ liệu tenant; tên bảng không trùng giữa các module; bảng platform/global tách riêng và có kiểm soát truy cập. | D3; A-S22-02 |
| BR-S22-12 | Giữ đúng 10 module nghiệp vụ hiện có; không thêm nghiệp vụ mới, không thay đổi quy trình nghiệp vụ đã có AC; mọi khác biệt phải được ghi và người dùng xác nhận. | RAW §1; A-S22-01 |
| BR-S22-13 | Một web app duy nhất tích hợp UI 10 module, phục vụ same-origin theo registry tĩnh/bundle; không còn `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `plugin_token`; giữ route `/apps/:key` hoặc phương án được duyệt và deep link hợp lý. | D2/D5; A-S22-05 |
| BR-S22-14 | Giữ 100% i18n (chuỗi qua `vi.json`/`en.json` và locale hiện có), shared UI `@shared/*`, Zero-Emoji, stable element ID `kebab-case`, table/data-view sticky + filter/sort/column/row + context menu + URL state. | AGENTS; UI/UX standards; D3 |
| BR-S22-15 | Mobile Ionic giữ nguyên chức năng hiện có và gọi cùng API monolith; không có plugin runtime riêng cho mobile. | A-S22-09 |
| BR-S22-16 | Topology mặc định 4 container (`web`, `backend`, `postgres`, `redis`), cài/chạy 1 lệnh; Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container không bắt buộc, nếu còn chỉ là profile tùy chọn ngoài default. | RAW §1; D6; A-S22-07 |
| BR-S22-17 | Backup/restore/health phải hoạt động trên topology mới; backup trước thao tác phá hủy; có restore drill; không đưa secret thật vào docs/log/ảnh. | D3/D6; AGENTS điều cấm #4 |
| BR-S22-18 | Entity Registry vẫn bắt buộc cho mọi entity module; metadata cập nhật từ plugin sang module; entity thiếu đăng ký phải bị test phát hiện. | D3; AGENTS Entity Registry |
| BR-S22-19 | Audit được giữ và mở rộng cho đăng nhập/quyền/thao tác admin/bật-tắt module/migration; không ghi PII hay secret không cần thiết. | D3; AGENTS audit |
| BR-S22-20 | Quy trình: không code trước `CONF` + `DES`; sửa rule/blueprint/guide chỉ sau `CONF` + `ADR` có nguồn; mỗi item có file riêng trong `07_items/`; đúng một TR canonical trong `08_testing/`; test backend trên PostgreSQL/Redis thật, không H2; frontend không `.spec.ts`; `check-docs` Pass. | [core_sdlc.md](../../../../.agents/rules/core_sdlc.md); [documentation_standards.md](../../../../.agents/rules/documentation_standards.md); AGENTS |
| BR-S22-21 | Không revert/ghi đè 111 file thay đổi working tree Sprint 13; không commit/push/merge/tag/PR khi chưa có chỉ thị rõ ràng của người dùng. | RAW §6 |
| BR-S22-22 | Không thêm thư viện UI bên thứ ba hoặc component ad-hoc ngoài `@shared/*`; mọi API trả đúng 4 khuôn mẫu, `code` `UPPER_SNAKE_CASE`, DTO định kiểu mạnh. | AGENTS; api_standards; ui_ux_standards |

## 6. Inventory 10 module nghiệp vụ (baseline `453e9017` + working tree)

Ghi chú kiểm kê: số bảng/entity/migration lấy từ `plugin.json` và các file `migrations/*.sql` tại baseline; các con số này là **quan sát hiện trạng**, Architect phải đối chiếu lại khi thiết kế schema thống nhất. Tất cả 10 module đều có project UI riêng trong [angular.json](../../../../src/frontend/web/angular.json) (schema `*-plugin`) và đều có `platforms.desktop` + `platforms.mobile` trong manifest, dù danh sách feature mobile khác nhau.

### 6.1. Bảng tổng hợp

| Key (plugin.json) | Thư mục / artifact | Package gốc | Route UI chính | Cross-module chính |
| :--- | :--- | :--- | :--- | :--- |
| `catalog` | `plugins/catalog` / `plugin-catalog` | `com.vn9melody.openerp.plugins.catalog` | `/apps/catalog`, `/platform/apps/catalog` | Cung cấp catalog type/item; nhận ghi chéo từ form |
| `org-structure` | `plugins/organization` / `plugin-organization` | `com.vn9melody.openerp.plugins.organization` | `/apps/organization` | Cung cấp branch/department; nền cho employee/workflow/attendance/document-template/inventory |
| `employee` | `plugins/employee` / `plugin-employee` | `com.vn9melody.openerp.plugins.employee` | `/apps/employee` | Cung cấp profile/assignment/identity; nhận ghi chéo từ form; dùng workflow |
| `form` | `plugins/form` / `plugin-form` | `com.vn9melody.openerp.plugins.form` | `/apps/form` (mobile public fill) | Đọc catalog; ghi chéo CatalogItem/Employee; cung cấp response/file |
| `workflow` | `plugins/workflow` / `plugin-workflow` | `com.vn9melody.openerp.plugins.workflow` | `/apps/workflow` | Dùng org-structure; subscribe sự kiện `*`; cung cấp instance |
| `attendance` | `plugins/attendance` / `plugin-attendance` | `com.vn9melody.openerp.plugins.attendance` | `/apps/attendance` | Đọc employee/org/catalog/form/workflow; subscribe workflow |
| `document-template` | `plugins/document-template` / `plugin-document-template` | `com.vn9melody.openerp.plugins.doctpl` | `/apps/document-template` | Đọc employee/form/workflow/org; publish sự kiện doctpl |
| `in-app-notification` | `plugins/in-app-notification` / `plugin-in-app-notification` | `com.vn9melody.openerp.plugins.inappnotification` | `/apps/in-app-notification` | Không đọc chéo; soft-ref `core.user` |
| `office-webapp` | `plugins/office-webapp` / `plugin-office-webapp` | `com.vn9melody.openerp.plugins.office` | `/apps/office` | Không đọc chéo; dùng ERP Storage |
| `inventory` | `plugins/inventory` / `plugin-inventory` | `com.vn9melody.openerp.plugins.inventory` | `/apps/inventory` (+10 route con), `/apps/inventory/m` | Đọc org/catalog/employee/workflow/form; publish/subscribe workflow |

### 6.2. Catalog — Danh mục & quản trị danh mục

- **Định danh:** key `catalog`; thư mục [plugins/catalog](../../../../plugins/catalog/plugin.json); artifact `plugin-catalog`; package `com.vn9melody.openerp.plugins.catalog`.
- **Tính năng/API chính:** quản trị loại danh mục, bản ghi danh mục, quan hệ đa cha (`edges`), quan hệ loại (`type relations`), quyền theo loại (`grants`), phiên bản/hiệu lực bản ghi, tra cứu (`/api/v1/catalog/lookup`), import/export Excel (`/api/v1/catalog/export`, import/template), tạo nhanh giá trị (`inline-create`), danh mục hệ thống cho platform (`/api/v1/catalog/system`), bootstrap tenant nội bộ.
- **Migration/bảng:** 6 migration: `V1.0.0__initial_schema.sql`, `V1.0.1__type_relations.sql`, `V1.1.0__type_clone_sync.sql`, `V1.1.1__catalog_cross_plugin_write_inbox.sql`, `V1.1.2__catalog_inbox_system_columns.sql`, `V1.2.0__catalog_sync_inbox.sql`. 8 bảng: `catalog_types`, `catalog_items`, `catalog_item_edges`, `catalog_type_grants`, `catalog_audit`, `catalog_type_relations`, `plg_catalog_cross_plugin_inbox`, `plg_catalog_catalog_sync_inbox`; manifest khai báo 6 entity (gồm `CrossPluginWriteInbox`).
- **UI:** project `catalog-plugin`; route `/apps/catalog` (desktop + mobile), `/platform/apps/catalog` (desktop); tag `op-catalog-app`; mobile features `catalog_browse`, `catalog_picker`.
- **Quan hệ:** cung cấp `api_catalog_type_v`, `api_catalog_item_v` (form, inventory...); nhận cross-plugin write `CatalogItem` từ form qua inbox; không phụ thuộc module khác.

### 6.3. Organization Structure (org-structure)

- **Định danh:** key `org-structure`; thư mục [plugins/organization](../../../../plugins/organization/plugin.json); artifact `plugin-organization`; package `com.vn9melody.openerp.plugins.organization`. Lưu ý tên folder `organization` khác key `org-structure`; `TenantDatasourceService.sanitize` biến key thành `org_structure` khi tạo schema.
- **Tính năng/API chính:** chi nhánh (`OrgBranch`), phòng ban có phân cấp (`OrgDepartment`), membership (`OrgMembership`), quyền truy cập chi nhánh (`OrgBranchAccess`), sơ đồ tổ chức; là nguồn dữ liệu cho data scope của Core; API `/api/v1/org` và `/internal/.../bootstrap`.
- **Migration/bảng:** 1 migration `V1.0.0__initial_schema.sql`; 5 bảng: `plg_organization_branches`, `plg_organization_departments`, `plg_organization_memberships`, `plg_organization_branch_access`, `plg_organization_outbox`; 5 entity.
- **UI:** project `organization-plugin`; route `/apps/organization`; tag `op-org-structure-app`; mobile hỗ trợ `organization:org-chart:read`.
- **Quan hệ:** cung cấp `api_org_branch_v`, `api_org_department_v` cho attendance, document-template, inventory (và nhu cầu Core); được employee, workflow, attendance, document-template khai báo `dependencies`.

### 6.4. Employee

- **Định danh:** key `employee`; thư mục [plugins/employee](../../../../plugins/employee/plugin.json); artifact `plugin-employee`; package `com.vn9melody.openerp.plugins.employee`.
- **Tính năng/API chính:** hồ sơ nhân sự (trạng thái `DRAFT/PROBATION/ACTIVE/SUSPENDED/LEFT/RETIRED`, loại nhân sự), phân công (`EmployeeAssignment`), quan hệ báo cáo, hợp đồng, lịch sử công việc, cấu hình trường/duyệt, yêu cầu thay đổi (`change-requests` + step duyệt), tài liệu nhân sự (`EmployeeDocument`), onboarding invite, chiến dịch cập nhật (`update campaigns`), consent/privacy request (DSAR), danh bạ/tự phục vụ (`/me`); API `/api/v1/employee`, `/me`, `/change-requests`, `/internal/.../bootstrap`.
- **Migration/bảng:** 6 migration: `V1.0.0__employee_schema.sql`, `V1.0.1__employee_offboarding.sql`, `V1.0.2__employee_onboarding_campaign_privacy.sql`, `V1.2.0__employee_workflow_runtime.sql`, `V1.2.1__employee_cross_plugin_write_inbox.sql`, `V1.2.2__employee_inbox_system_columns.sql`. 17 bảng `plg_employee_*` (gồm `plg_employee_profiles`, `assignments`, `reporting_relationships`, `documents`, `contracts`, `job_history`, `field_config`, `approval_config`, `change_requests`, `change_request_steps`, `onboarding_invites`, `update_campaigns`, `update_campaign_recipients`, `consents`, `privacy_requests`, `outbox`, `cross_plugin_inbox`); 17 entity.
- **UI:** project `employee-plugin`; route `/apps/employee`; tag `op-employee-app` + contribution `op-employee-menu-item`; mobile hỗ trợ `employee:self:read`, `employee:self:update`, `employee:directory:read`.
- **Quan hệ:** phụ thuộc `catalog`, `org-structure`, `workflow`; subscribe `workflow` event `*`; phát sự kiện outbox; cung cấp `api_employee_identity_v`, `api_employee_assignment_v`, `api_employee_profile_v`; nhận cross-plugin write `Employee` từ form (onboarding).

### 6.5. Form Builder

- **Định danh:** key `form`; thư mục [plugins/form](../../../../plugins/form/plugin.json); artifact `plugin-form`; package `com.vn9melody.openerp.plugins.form`.
- **Tính năng/API chính:** thiết kế form (sections, nhiều loại câu hỏi, skip logic), versioning định nghĩa, công khai form (`public_access`, `/api/v1/form/public`, trang `/public/forms/{tenantSlug}/{formSlug}` ở Core), thu response/file, mapping sang entity và ghi chéo bất đồng bộ (inbox/idempotency), publish `form.response.submitted`; API `/api/v1/form`, `/api/v1/form/public`, `/api/v1/form/internal`.
- **Migration/bảng:** 2 migration: `V1.0.0__form_schema.sql`, `V1.1.0__form_entity_write_async.sql`; 5 bảng: `plg_form_definitions`, `plg_form_definitions_versions`, `plg_form_responses`, `plg_form_files`, `plg_form_public_events`; 4 entity (`FormDefinition`, `FormDefinitionVersion`, `FormResponse`, `FormFile`).
- **UI:** project `form-plugin`; route `/apps/form` (desktop trong manifest); mobile hỗ trợ `form:public:fill`.
- **Quan hệ:** phụ thuộc `catalog`; đọc `api_catalog_type_v`/`api_catalog_item_v`; cung cấp `api_form_response_v`/`api_form_file_v` cho document-template và inventory; ghi chéo `CatalogItem` (catalog) và `Employee` (employee).

### 6.6. Workflow Engine

- **Định danh:** key `workflow`; thư mục [plugins/workflow](../../../../plugins/workflow/plugin.json); artifact `plugin-workflow`; package `com.vn9melody.openerp.plugins.workflow`.
- **Tính năng/API chính:** định nghĩa versioned (`DRAFT/PUBLISHED/ARCHIVED`), instance, task inbox, điều kiện rẽ nhánh, bước song song, phê duyệt nhiều chế độ, trigger `MANUAL/API/EVENT/WEBHOOK/BOOTSTRAP`, SLA, audit, webhook; subscribe sự kiện `*`; API `/api/v1/workflow`.
- **Migration/bảng:** 1 migration `V1.0.0__workflow_schema.sql`; 6 bảng: `plg_workflow_definitions`, `plg_workflow_instances`, `plg_workflow_tasks`, `plg_workflow_events`, `plg_workflow_triggers`, `plg_workflow_webhook_endpoints`; 6 entity.
- **UI:** project `workflow-plugin`; route `/apps/workflow`; tag `op-workflow-app` + contribution `op-workflow-menu-item`; mobile hỗ trợ `workflow:task:action`, `workflow:instance:read`.
- **Quan hệ:** phụ thuộc `org-structure`; subscribe mọi nguồn sự kiện; cung cấp `api_workflow_instance_v` cho attendance, document-template, inventory; được employee/attendance/document-template khai báo dependency.

### 6.7. Attendance & Timesheet

- **Định danh:** key `attendance`; thư mục [plugins/attendance](../../../../plugins/attendance/plugin.json); artifact `plugin-attendance`; package `com.vn9melody.openerp.plugins.attendance`.
- **Tính năng/API chính:** chấm công đa nguồn (web/mobile GPS/kiosk/thiết bị), ca làm việc (`ShiftDefinition`/`ShiftTemplate`/`ShiftAssignment`), ngày lễ, log chấm công, tính record/overtime, yêu cầu/đơn từ (`AttendanceRequest`), nghỉ phép (`LeaveType`/`LeaveLedger`/`LeaveBalance`), timesheet + xác nhận + khóa + template export, báo cáo (`/api/v1/attendance/reports`), thiết bị/kiosk (`/api/v1/attendance/kiosks`), audit; API `/api/v1/attendance`, `/api/v1/attendance/admin`, `/api/v1/attendance/confirmations`, `/api/v1/attendance/internal`; Core có `AttendanceIngestResource` `/api/v1/attendance-ingest`.
- **Migration/bảng:** 6 migration: `V1.0.0__attendance_schema.sql`, `V1.1.0__attendance_timesheet_and_leave_schema.sql`, `V1.2.0__widen_attendance_approval_mode.sql`, `V1.4.0__attendance_audit_logs.sql`, `V1.5.0__attendance_kiosk_pin.sql`, `V1.6.0__attendance_device_public_token.sql`; 21 bảng `plg_attendance_*` (shift definitions/templates/assignments, holidays, logs, records, ot_windows, hanging_checks, devices, settings, employee_refs, outbox, request_types, requests, leave_types, leave_ledger, leave_balances, timesheets, timesheet_confirmations, export_templates, audit_logs); 21 entity.
- **UI:** project `attendance-plugin`; route `/apps/attendance`; tag `op-attendance-app` + menu contribution; mobile hỗ trợ `attendance:checkin:self`, `attendance:request:submit`, `attendance:request:approve`, `attendance:timesheet:confirm`.
- **Quan hệ:** phụ thuộc `catalog`, `org-structure`, `employee`, `form`, `workflow`; đọc `api_employee_identity_v`, `api_employee_assignment_v`, `api_org_branch_v`, `api_org_department_v`; subscribe `workflow.instance.completed`; publish `attendance.record.needs_review`, `attendance.timesheet.locked`, `attendance.request.created`.

### 6.8. Document Template Studio

- **Định danh:** key `document-template`; thư mục [plugins/document-template](../../../../plugins/document-template/plugin.json); artifact `plugin-document-template`; package `com.vn9melody.openerp.plugins.doctpl` (khác tên key/folder).
- **Tính năng/API chính:** thiết kế mẫu kéo-thả, versioned template, data sources (Entity/Form/Workflow/Param), merge fields, preview, render PDF/DOCX/XLSX/HTML, output snapshot/download/revoke, print counter/reprint override, email/distribution/batch job, mail channel, brand asset, tenant policy/SoD, audit lineage, xác minh tài liệu ký (`/api/v1/doctpl/signed-documents`); API `/api/v1/doctpl`.
- **Migration/bảng:** 3 migration: `V1.0.0__document_template_schema.sql`, `V1.0.1__system_seeded_templates.sql`, `V1.0.2__tenant_rls_role_binding.sql`; 16 bảng `plg_doctpl_*` (templates, template_versions, runtime_param_bindings, data_sources, approval_logs, template_diffs, output_snapshots, output_revocations, print_counters, reprint_overrides, distribution_ledger, email_logs, batch_jobs, mail_channels, brand_assets, tenant_policies); 16 entity.
- **UI:** project `document-template-plugin`; route `/apps/document-template`; tag `op-document-template-app` + contribution `op-doctpl-output-drawer`; mobile hỗ trợ đọc mẫu, xem trước, gửi email, duyệt mẫu.
- **Quan hệ:** phụ thuộc `org-structure`, `catalog`, `form`, `workflow`; đọc `api_employee_profile_v`, `api_employee_assignment_v`, `api_form_response_v`, `api_form_file_v`, `api_workflow_instance_v`, `api_org_branch_v`; publish các event `doctpl.template.published`, `doctpl.output.issued`, `doctpl.batch.completed`, `doctpl.email.*`.

### 6.9. In-app Notification

- **Định danh:** key `in-app-notification`; thư mục [plugins/in-app-notification](../../../../plugins/in-app-notification/plugin.json); artifact `plugin-in-app-notification`; package `com.vn9melody.openerp.plugins.inappnotification` (lưu ý key sanitize thành `in_app_notification`).
- **Tính năng/API chính:** thông báo trong ứng dụng (header bell), danh sách thông báo, đánh dấu đã đọc, cấu hình nhận thông báo theo người dùng/tenant; API `/api/v1/in-app-notification`; Core có resource platform/tenant notification defaults (`/api/v1/platform/notification-settings`, `/api/v1/tenant/notification-defaults`).
- **Migration/bảng:** 3 migration: `V1.0.0__initial_schema.sql`, `V1.0.1__tenant_notification_settings.sql`, `V1.0.2__nullable_tenant_overrides.sql`; 2 bảng: `plg_in_app_notification_notifications`, `plg_in_app_notification_preferences`; 2 entity.
- **UI:** project `notification-plugin`; route `/apps/in-app-notification`; tag `op-in-app-notification-app` + contributions `op-in-app-notification-bell`, `op-in-app-notification-settings`; mobile hỗ trợ `notification:read`.
- **Quan hệ:** không đọc chéo module; soft-ref `core.user` cho người nhận/người dùng.

### 6.10. Office WebApp

- **Định danh:** key `office-webapp`; thư mục [plugins/office-webapp](../../../../plugins/office-webapp/plugin.json); artifact `plugin-office-webapp`; package `com.vn9melody.openerp.plugins.office`.
- **Tính năng/API chính:** đọc/sửa/lưu tệp Office trên trình duyệt (`.docx`, `.doc`, `.dotx`, `.rtf`, `.odt`, `.xml`, `.xlsx`, `.pptx`, `.csv`, `.pdf`), quản lý phiên bản tài liệu, phân quyền tài liệu, lưu trữ ERP Storage, xuất/xem PDF; API `/api/v1/office/documents`, `/api/v1/office/pdf`; desktop edit/exports, mobile view/download.
- **Migration/bảng:** 4 migration: `V1.0.0__office_documents.sql`, `V1.0.1__office_document_versions.sql`, `V1.0.2__office_document_permissions.sql`, `V1.0.3__office_document_constraints_and_indexes.sql`; 3 bảng: `plg_office_documents`, `plg_office_document_versions`, `plg_office_document_permissions`; 3 entity.
- **UI:** project `office-webapp-plugin`; route `/apps/office`; tag `op-office-webapp-app`; desktop + mobile.
- **Quan hệ:** không đọc chéo module; phụ thuộc ERP Storage (hiện có thể dùng object storage/MinIO hoặc volume; khi bỏ MinIO khỏi topology mặc định phải có cơ chế storage local/volume tương đương — Architect xác nhận).

### 6.11. Inventory — Quản lý kho, xuất nhập & tồn kho

- **Định danh:** key `inventory`; thư mục [plugins/inventory](../../../../plugins/inventory/plugin.json); artifact `plugin-inventory`; package `com.vn9melody.openerp.plugins.inventory`. Lưu ý deployments/onprem/backend-bundle/pom.xml (path lịch sử: `deployments/onprem/backend-bundle/pom.xml`, đã xóa/đổi tên trong Sprint 22) hiện chưa gom `plugin-inventory`.
- **Tính năng/API chính:** master kho/zone/rack/bin, SKU/UoM, lô/serial, sổ cái tồn kho bất biến, 5 chỉ số tồn (on_hand/reserved/available/in_transit/incoming), giữ hàng (`reservations`), nhập + QC + backorder, xuất FEFO/FIFO/serial, chuyển 2 bước (`transfer`), kiểm kê mù (`stocktake`), khóa kỳ, AVCO, audit 4 tầng/lineage, outbox/inbox, form snapshot; API `/api/v1/inventory` (master data, stock, governance...); UI 10 route con (`/apps/inventory/warehouses`, `/skus`, `/stock`, `/receipts`, `/issues`, `/transfers`, `/stocktakes`, `/stock-card`, `/reports`, `/period-locks`) và `/apps/inventory/m`.
- **Migration/bảng:** 7 migration: `V1.0.0__inventory_master_schema.sql`, `V1.0.1__inventory_ledger_balance.sql`, `V1.0.2__inventory_vouchers.sql`, `V1.0.3__inventory_audit_integration.sql`, `V1.0.4__inventory_rls_immutability.sql`, `V1.0.5__inventory_seed.sql`, `V1.0.6__inventory_read_contracts.sql`; 25 bảng (warehouses, warehouse_zones, warehouse_racks, warehouse_bins, skus, sku_uoms, lots, serials, stock_ledger_entries, stock_balances, stock_reservations, period_locks, avco_cost_history, inventory_vouchers, inventory_voucher_lines, qc_inspections, transfer_discrepancies, stocktake_sessions, stocktake_lines, approval_history, inventory_audit_logs, inventory_lineage, inventory_outbox, inventory_inbox, inventory_form_snapshots) + view đọc; 25 entity; migration `V1.0.4` có RLS và trigger bất biến.
- **UI:** project `inventory-plugin`; desktop 10 menu + mobile route `/apps/inventory/m`; tag `op-inventory-app`; mobile features `stock_scan_lookup`, `receiving_count`, `picking_scan`, `transfer_receive`, `blind_cycle_count`.
- **Quan hệ:** đọc `api_org_branch_v`, `api_catalog_item_v`, `api_catalog_type_v`, `api_employee_profile_v`, `api_workflow_instance_v`, `api_form_response_v`; subscribe `workflow.instance.completed`; publish `inventory.*` (reservation, voucher, transfer, period, low_stock, lot_near_expiry, transit_stale); không có cross-plugin write.

## 7. Phân tích phạm vi bỏ / giữ

### 7.1. Thành phần phải bỏ/loại khỏi kiến trúc vận hành đích (theo D2 — chờ xác nhận)

| Nhóm | Hiện trạng baseline | Thay thế/đích đề xuất | Ghi chú |
| :--- | :--- | :--- | :--- |
| Plugin runtime/deployer | `src/backend/.../modules/plugin/{runtime,deployer,...}`, container plugin, mount Docker socket, `plugin-certs`, `catalog-*` service | Module in-process trong một JVM; không deployer/container plugin | Cần ADR supersede rule plugin |
| Plugin gateway/gRPC data plane | `src/plugin-gateway`, `PluginDataServiceGrpc`, `quarkus-grpc`, `cross_plugin_v1.proto` (data call-site), gateway endpoints | Gọi API/service module in-process hoặc contract view/module event trong tiến trình | Không còn hop mạng nội bộ |
| Kafka bắt buộc/outbox relay | Service `kafka`, `kafka-ui`, `quarkus-kafka-client`, outbox relay, event cross-plugin | Sự kiện nội bộ in-process (transactional event/outbox bảng nếu cần phục hồi); không container Kafka mặc định | Chưa chốt bỏ hoàn toàn code Kafka hay giữ optional — Q-S22 |
| Plugin lifecycle/manifest | install/enable/disable/upgrade/rollback, artifact upload, `plugin.json` schema 2.2 runtime, manifest-driven migration/checksum, `plugin_schema_history` | `ModuleRegistry` trong code + `tenant_modules`; migration Flyway thống nhất; metadata module tĩnh | Entity Registry điều chỉnh sang module |
| Schema-per-(tenant, plugin) | `tenant_<id8>_<plugin>` + role `<schema>_app/_owner/_backup` + persistence unit `pu-<plugin>` + `search_path` | Một schema thống nhất + `tenant_id` + RLS fail-closed + role least privilege | Đường migrate dữ liệu bắt buộc |
| Dynamic plugin UI | `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `plugin_token`, 10 build project `*-plugin`, UI slot runtime | Một web app + module registry tĩnh/bundle same-origin; route module tĩnh; i18n/shared UI giữ nguyên | `employee-menu-item`, `workflow-menu-item`, `notification-bell/settings`, `doctpl-output-drawer` chuyển thành component/contribution tĩnh |
| Image builder/OCI/mTLS | `distribution=IMAGE_REGISTRY`, OCI resolve, plugin certs/mTLS, `plugin_token` JWT | Build một backend image/web image; TLS kết thúc ở proxy/web nếu triển khai HTTPS (tùy chọn) | Không cần registry nội bộ |
| Hạ tầng nặng mặc định | `docker-compose.yml` nhiều profile (replica, pgbouncer, Mongo, Kafka, MinIO, ClamAV, registry, Vault, Mailpit) | Mặc định `web`, `backend`, `postgres`, `redis`; dịch vụ nặng chỉ còn profile tùy chọn nếu không cản trở | docker-compose.onprem.yml (path lịch sử: `deployments/onprem/docker-compose.onprem.yml`, đã xóa/đổi tên trong Sprint 22) là tiền đề 4 container |

### 7.2. Thành phần phải giữ

| Nhóm | Nội dung | Bằng chứng/Ý nghĩa |
| :--- | :--- | :--- |
| Multi-tenant & RLS | `tenant_id`, tenant context từ token, RLS fail-closed, role app không `BYPASSRLS`/không owner bảng | AGENTS; yêu cầu người dùng giữ an toàn dữ liệu |
| RBAC & permission | Role, permission, data scope, permission module seed/kiểm backend | AGENTS; 10 module permission manifest hiện có |
| 10 module nghiệp vụ | Toàn bộ tính năng đã có AC/QA của catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp, inventory | D3; RAW §3; `plugins/*/plugin.json` |
| Entity Registry | Entity đăng ký, metadata phục vụ tham chiếu/kiểm tra; chuyển `plugin_id` sang `module_key` | D3; AGENTS |
| UI/UX | 100% i18n (`vi.json`/`en.json` và locale hiện có), shared UI `@shared/*`, Zero-Emoji, stable element ID, table/data-view sticky + context menu + URL state, anti-modal, high-density | AGENTS; `ui_ux_standards.md` |
| Mobile | Ionic 8 + Angular giữ chức năng hiện có, gọi cùng API | A-S22-09 |
| Audit & backup | Audit thao tác quan trọng; backup/restore/health; không lộ secret/PII | D3/D6 |
| Quy trình SDLC | `CONF` → `SOL/ADR/DES` → item file riêng → code → một TR canonical → PM DoD; test PostgreSQL + Redis thật; không H2; không `.spec.ts` | [core_sdlc.md](../../../../.agents/rules/core_sdlc.md); `AGENTS.md` |
| Working tree Sprint 13 | 111 file thay đổi chưa commit giữ nguyên | RAW §6 |

## 8. Kiến trúc đích tóm tắt (định hướng phân tích, không thay SOL/DES/ADR)

Sơ đồ dưới đây chỉ mô tả **đích mong muốn ở mức nghiệp vụ/kỹ thuật tổng quát** để thống nhất scope; Architect chốt chi tiết tại bước 05–06:

```mermaid
flowchart LR
    U["Web Desktop (Angular) + Mobile (Ionic)"] -->|"HTTPS / same-origin API"| B["Một backend Quarkus (một artifact)<br/>Core + 10 module in-process"]
    B --> R["Redis (session/cache/lock)"]
    B -->|"một schema thống nhất + tenant_id + RLS"| P["PostgreSQL (primary)"]
    B -->|"module API / event in-process"| M["ModuleRegistry + tenant_modules"]
    B --> S["Local/volume storage cho tệp (không bắt buộc MinIO)"]
```

1. **Một backend artifact:** một Quarkus app duy nhất chứa Core + 10 module nghiệp vụ in-process; build/test một pipeline; không plugin container/deployer/gateway. Có thể giữ ranh giới package/module rõ ràng và kiểm tra tự động (gợi ý tham khảo Spring Modulith/ArchUnit trong BENCH, không bắt buộc thư viện).
2. **Một web app:** UI 10 module tích hợp trong một ứng dụng Angular, chia chunk theo module tĩnh cùng origin; danh sách route/module/permission lấy từ registry tĩnh hoặc API module registry đã kiểm quyền; bỏ dynamic manifest/session token/runtime gateway. Giữ `@shared/*`, i18n, stable ID và các chuẩn table/data-view.
3. **Một PostgreSQL + một Redis:** dữ liệu tenant trong một schema thống nhất (đề xuất `public`; ADR chốt), mọi bảng tenant có `tenant_id` và RLS fail-closed; migration bằng một chuỗi Flyway tập trung; không schema `tenant_<id8>_<plugin>`. Backup/restore ở mức database hoặc tenant export tùy chiến lược được duyệt.
4. **Module registry và toggle:** `ModuleRegistry` định nghĩa 10 module (key, tên, dependency, permission, route UI, metadata entity); trạng thái bật/tắt theo tenant lưu ở bảng `tenant_modules` (đề xuất); API quản trị bật/tắt; module tắt bị chặn ở backend và ẩn/khóa ở UI; permission module được seed. Thay vòng đời plugin bằng cấu hình module + phiên bản ứng dụng.
5. **Ranh giới module:** module sở hữu bảng/entity; giao tiếp đồng bộ qua module API/service in-process (interface công bố) hoặc đọc dữ liệu qua contract view/module API có kiểm soát; ghi chéo qua module API/event in-process; không gọi REST nội bộ, gRPC hay Kafka bắt buộc; không truy cập trực tiếp repository module khác. Entity Registry vẫn bắt buộc.
6. **Hạ tầng SME:** default 4 container `web`, `backend`, `postgres`, `redis`; một lệnh chạy; tùy chọn `tls` proxy ngoài default; không Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container bắt buộc; healthcheck và backup/restore hoạt động.
7. **Tài liệu/quy chuẩn:** `AGENTS.md`, `.agents/rules/*`, `SYSTEM_BLUEPRINT.md`, developer/deployment/user guides cập nhật theo monolith sau `CONF` + `ADR`.

## 9. Yêu cầu phi chức năng SME (mục tiêu đề xuất — CHƯA ĐO)

Mọi con số dưới đây là **mục tiêu tham chiếu đề xuất của BA**, chưa phải kết quả đo; Architect/Developer/QA phải chốt lại sau xác nhận người dùng và đo thực tế tại bước 06–08, ghi bằng chứng trong TR. Không dùng các số này làm kết luận Pass.

| Mã | Yêu cầu | Mục tiêu đề xuất | Cách kiểm chứng | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| NFR-S22-01 | Số container mặc định | Đúng 4 container: `web`, `backend`, `postgres`, `redis` (proxy TLS là container thứ 5 tùy chọn profile `tls`, không bắt buộc) | `docker compose config --services` / `docker compose ps`; đếm service chạy | Đề xuất, chưa đo |
| NFR-S22-02 | Dịch vụ nặng | 0 dịch vụ bắt buộc ngoài 4 container: không Kafka, MongoDB, MinIO, read-replica, PgBouncer, ClamAV, OCI registry, plugin container, Vault | Khởi động default không cần các service này; grep compose/env | Đề xuất, chưa đo |
| NFR-S22-03 | Cài/chạy 1 lệnh | 1 lệnh (script/Make/compose) từ repo sạch sau khi có image: exit 0, 4/4 healthy, web mở được, đăng nhập/first-run thành công; chạy lại idempotent | Ghi lệnh, exit code, thời gian, log trong TR | Đề xuất, chưa đo |
| NFR-S22-04 | RAM mục tiêu | Tổng memory limit mặc định ≤ 4 GB (đề xuất phân bổ tham chiếu: PostgreSQL 1 GB, Redis 256 MB, backend 2 GB, web 128 MB); đo RSS thực tế khi idle và khi chạy luồng chính | `docker stats` / `deploy.resources.limits.memory`; ghi số đo thực tế | Đề xuất, chưa đo; baseline onprem hiện đặt limit 2g + 512m + 4g + 128m = 6,6 GB nên cần tối ưu nếu chốt mục tiêu |
| NFR-S22-05 | Thời gian khởi động | Trên host tham chiếu 4 vCPU/8 GB: backend `/q/health/ready` 200 trong ≤ 60 giây; toàn bộ 4 container healthy trong ≤ 120 giây sau khi image đã có local (cold start riêng nếu cần) | Đo timestamp từ lệnh start đến healthcheck; ghi log | Đề xuất, chưa đo |
| NFR-S22-06 | Healthcheck | Backend có `/q/health/ready`; web có `/healthz`; container có healthcheck; trạng thái healthy phản ánh DB/Redis | `docker compose ps`, curl endpoint; kịch bản DB/Redis down | Đề xuất, chưa đo |
| NFR-S22-07 | Backup/restore | 1 lệnh backup logic (PostgreSQL) + 1 lệnh restore vào môi trường sạch; restore drill Pass; backup trước migration; không mất dữ liệu tenant; secret không nằm trong backup log/ảnh | Chạy backup/restore thật trên PostgreSQL; đối chiếu số dòng/checksum; ghi TR | Đề xuất, chưa đo |
| NFR-S22-08 | Không cần dịch vụ ngoài | Mặc định chạy offline sau khi có image; không phụ thuộc cloud/registry/SMTP bên ngoài cho luồng chính; mail nếu có là tùy chọn | Chạy default không có mail/Mongo/Kafka; kiểm luồng chính | Đề xuất, chưa đo |
| NFR-S22-09 | Cô lập tenant | 0 rò rỉ chéo tenant trên API/DB/cache/file/log/export ở mọi module; thiếu tenant context fail-closed | Test xuyên tenant trên PostgreSQL/Redis thật; test thiếu/sai tenant | Bắt buộc theo D3; chưa có bằng chứng Sprint 22 |
| NFR-S22-10 | Chất lượng kiểm thử | Backend test trên PostgreSQL + Redis thật (không H2/in-memory cho luồng chính); frontend không `.spec.ts`; QA E2E Desktop ≥1280px + Mobile 390×844, overflow=0, touch target ≥40px, 0 `console.error`, ảnh nhúng trong một TR canonical | Chạy suite + QA browser/thiết bị mô phỏng; ghi TR | Bắt buộc theo AGENTS; chưa chạy |
| NFR-S22-11 | Khả năng mở rộng/HA | Không tuyên bố scale-out/HA/K8s production hardening trong Sprint 22; ghi rõ giới hạn | Ghi ngoài phạm vi tại CONF/REV | Đề xuất (A-S22-10), chờ xác nhận |

## 10. Kế hoạch migration dữ liệu từ schema `tenant_<id8>_<plugin>`

### 10.1. Hiện trạng cần thay đổi

- Mỗi cặp `(tenant, plugin)` có schema `tenant_<id8>_<plugin>`; `id8` là 8 ký tự hex đầu của tenant UUID, plugin key được `sanitize` thành `[a-z0-9_]` và cắt tối đa 40 ký tự (`TenantDatasourceService.ensureDatasource`).
- Mỗi schema có role `<schema>_owner`, `<schema>_app`, `<schema>_backup`; migration ghi lịch sử/checksum theo schema; `tenant_plugins` là ledger trạng thái tenant-plugin (`ACTIVE`/...) và schema.
- Phần lớn module dựa vào schema isolation; RLS chỉ hiện diện ở `inventory` (`V1.0.4__inventory_rls_immutability.sql`, policy theo `app.tenant_id`) và `document-template` (`V1.0.2__tenant_rls_role_binding.sql`); các module khác cần bổ sung RLS khi chuyển sang schema thống nhất.
- Dữ liệu cross-plugin đang dùng contract view `api_*_v` và event/outbox; một số bảng có trigger (inventory immutability/audit), sequence, JSONB, khóa ngoại nội bộ.

### 10.2. Nguyên tắc migration đề xuất

1. **Không mất dữ liệu và có thể rollback:** backup toàn bộ database + metadata schema trước khi đụng dữ liệu; giữ schema cũ ở trạng thái chỉ đọc cho đến khi verify và hết cửa sổ rollback; không DROP schema cũ khi chưa có backup proof/restore drill.
2. **Ánh xạ theo ledger, không đoán theo tên schema:** lấy `tenant_id`, `plugin_key`, `storage_schema` từ `tenant_plugins`; đối chiếu với schema thực có; phát hiện `id8` trùng giữa nhiều tenant UUID, schema mồ côi, plugin key lạ/không còn module tương ứng; dừng fail-closed nếu không ánh xạ chắc chắn.
3. **Mở rộng trước, thu hẹp sau (expand–migrate–contract):** tạo schema thống nhất + bảng đích + `tenant_id` + RLS + index/constraint trước; copy/backfill; kiểm chứng; chuyển ứng dụng; sau đó mới archive/drop schema cũ.
4. **Một nguồn migration thống nhất:** gộp migrations 10 module thành chuỗi Flyway của backend monolith (đánh version/ordering rõ ràng); không còn `plugin_schema_history` runtime; migration tooling phải idempotent, có dry-run và log không chứa PII/secret.
5. **Bảo toàn hành vi dữ liệu:** giữ nguyên UUID/khóa chính, timestamp/timezone, JSON, enum; xử lý sequence (setval theo max), trigger bất biến/audit (tạm disable có kiểm soát hoặc chạy theo thứ tự), foreign key nội bộ; bảng outbox/inbox/idempotency phải giữ để không xử lý trùng sự kiện cũ.
6. **Kiểm chứng bắt buộc trước cutover:** đối chiếu số dòng theo từng bảng/từng tenant; checksum/aggregate cột khóa; kiểm tra orphan/FK; chạy test RLS/xên tenant; chạy smoke 10 module; ghi biên bản migration vào TR/REV.
7. **Không trộn với logic nghiệp vụ mới:** migration chỉ chuyển dữ liệu/schema; không thêm nghiệp vụ trong cùng thay đổi để dễ rollback và đối soát.

### 10.3. Rủi ro migration và biện pháp

| Rủi ro | Kịch bản | Mức | Biện pháp đề xuất |
| :--- | :--- | :--- | :--- |
| Ánh xạ sai tenant | `id8` trùng hoặc schema không có trong ledger; copy dữ liệu tenant A vào `tenant_id` B | Critical | Ánh xạ bắt buộc từ ledger; báo lỗi/dừng khi trùng/mồ côi; test fixture 2 tenant trùng `id8` giả lập; verify chéo |
| Mất/thiếu dữ liệu | Copy sót bảng, sót tenant, dừng giữa chừng, sequence sai, trigger chặn insert | Critical | Inventory đầy đủ bảng; dry-run; copy theo batch có transaction; đối chiếu count/checksum từng bảng; backup + restore drill |
| Trùng tên bảng/cột | Bảng cùng tên giữa các module hoặc trùng bảng Core khi gộp schema | High | Kiểm kê tên bảng toàn bộ migration; quy ước prefix/namespace hoặc mapping rõ; test tạo schema sạch; ADR/DES-DB chốt |
| Bỏ sót RLS | Bảng tenant không có policy; role owner/BYPASSRLS; policy thiếu `WITH CHECK` | Critical | Bật `ENABLE` + `FORCE ROW LEVEL SECURITY` cho mọi bảng tenant; role app không owner/không BYPASSRLS; test cross-tenant từng module; kiểm tra catalog `pg_policies` |
| Rò GUC/connection pool | Tenant context còn sót trên connection trả pool; request sau đọc nhầm tenant | Critical | Set tenant context transaction-local và reset; test tái sử dụng connection; không cache tenant toàn cục; kiểm tra `current_setting` rỗng fail-closed |
| Hồi quy nghiệp vụ | Bỏ plugin-sdk/gRPC/UI host làm gãy luồng, slot, public/kiosk, outbox | High | Danh sách call-site; refactor từng module có test; regression E2E 10 module; contract view/module API thay thế |
| Mất mát do clean-up sớm | Drop schema cũ trước khi verify/restore drill | Critical | Giữ schema cũ đến hết cửa sổ rollback; backup proof gate; không drop nếu chưa có xác nhận |
| Ảnh hưởng working tree Sprint 13 | Ghi đè 111 file đang sửa | High | Không revert/ghi đè; kiểm tra `git status`/diff trước-sau; tách commit sau theo chỉ thị người dùng |
| Downtime vượt dự kiến | Dữ liệu lớn, copy lâu | Medium | Đo khối lượng, ước lượng cửa sổ, chạy dry-run, chuẩn bị rollback; ghi rõ trong deployment guide |
| Lộ secret/PII | Log migration chứa dữ liệu nhân sự/tài liệu | High | Log chỉ số liệu tổng hợp/định danh bảng; che PII; secret đọc từ file/secret store |

## 11. Threat model và tenant isolation (đề xuất)

### 11.1. Tài sản và ranh giới tin cậy

| Tài sản | Ghi chú |
| :--- | :--- |
| Dữ liệu nghiệp vụ tenant (10 module) | Bảng trong schema thống nhất; có PII (employee/document/form), dữ liệu kho, tài liệu Office |
| Danh tính/phiên/quyền | JWT, session Redis, role, permission, data scope, `tenant_modules` |
| Metadata module & Entity Registry | Danh mục module, entity, permission, route UI |
| Audit/log/backup | Chứa dấu vết thao tác; backup có toàn bộ tenant nên là tài sản Critical |
| Secret/cấu hình | DB/Redis password, JWT key, AES key, SMTP...; không lưu trong docs/log/ảnh |
| Ranh giới tin cậy | Trong monolith, 10 module chạy cùng tiến trình và cùng quyền DB (trừ khi Architect tách role); ranh giới module là logic/code + RLS/GRANT, không còn schema-per-plugin cách ly vật lý |

### 11.2. Mối đe dọa chính và kiểm soát

| Mã | Mối đe dọa | Hậu quả | Kiểm soát phải có/kiểm chứng |
| :--- | :--- | :--- | :--- |
| T-S22-01 | Người dùng tenant A gọi API/ID của tenant B (IDOR, thiếu predicate, thiếu RLS) | Đọc/ghi dữ liệu tenant khác | RLS `ENABLE`+`FORCE`, role không owner/BYPASSRLS, tenant context từ token, repository/filter bắt buộc, test xuyên tenant mọi module |
| T-S22-02 | Thiếu tenant context hoặc context rỗng bị fallback trả toàn bộ dữ liệu | Rò dữ liệu | Policy fail-closed (`current_setting(..., true)` NULL/empty → 0 dòng); test request thiếu/sai tenant |
| T-S22-03 | Tenant context bị rò qua connection pool/cache/thread-local | Request sau thấy dữ liệu tenant trước | Set/clear trong transaction; không lưu tenant toàn cục/static; test pool reuse; khóa cache theo tenant |
| T-S22-04 | Bỏ schema-per-plugin làm module đọc trực tiếp bảng module khác | Phá ranh giới, khó kiểm soát quyền | Module API/contract view được duyệt; kiểm tra kiến trúc tự động; cấm repository/entity chéo; audit đọc chéo nếu có |
| T-S22-05 | Module tắt nhưng API/UI vẫn gọi được hoặc menu vẫn hiện | Vượt gói quyền/tenant | Kiểm `tenant_modules` ở backend cho mọi request module; UI đọc registry đã lọc; test bật/tắt; mã lỗi chuẩn hóa |
| T-S22-06 | Bỏ permission backend, chỉ ẩn nút UI | Vượt quyền | Permission seed + kiểm tra backend trên mọi endpoint; test user không quyền gọi API trực tiếp bị 403 |
| T-S22-07 | Query/xuất file/báo cáo/export chứa dữ liệu tenant khác hoặc PII | Rò dữ liệu | Phạm vi tenant trong mọi query/export; che PII theo permission; test export; audit |
| T-S22-08 | Migration ánh xạ sai tenant (`id8` trùng/schema mồ côi) hoặc sót RLS | Dữ liệu vào sai tenant, mất cô lập | Đối chiếu ledger; dừng fail-closed khi trùng; verify count/checksum; test RLS sau migrate; backup/rollback |
| T-S22-09 | Role app là owner bảng hoặc có `BYPASSRLS`/superuser | Vô hiệu hóa RLS | Provisioning dùng role least privilege; `NOBYPASSRLS`, `NOSUPERUSER`, không owner bảng app; kiểm tra `pg_roles` |
| T-S22-10 | Kẻ tấn công/malware có quyền trong một module đọc bảng Core/platform hoặc secret | Chiếm nền tảng | Không dùng chung credential platform; giới hạn quyền bảng/role; secret lưu ngoài DB (file/secret store); audit |
| T-S22-11 | Backup/restore/dump/log làm lộ dữ liệu hoặc secret | Rò dữ liệu | Mã hóa/secret file permission; không đưa secret vào docs/log/ảnh; kiểm soát quyền truy cập backup; redaction log |
| T-S22-12 | Static UI bundle lộ route/module chưa bật hoặc tải chunk lỗi | Sai trải nghiệm/rò metadata | Registry lọc theo tenant/quyền; backend vẫn là nguồn kiểm soát; test route module tắt; 0 console.error |
| T-S22-13 | Public/kiosk endpoint (form public, attendance kiosk, document verify) bị lạm dụng | Spam/đọc dữ liệu trái phép | Giữ kiểm soát hiện có (token/slug/captcha/rate limit nếu có); test sau khi bỏ plugin gateway; audit |
| T-S22-14 | Một module lỗi làm sập toàn bộ monolith (khác với cô lập container) | Gián đoạn toàn hệ thống | Đây là đánh đổi chấp nhận của monolith SME; cần test lỗi/exception boundary, health, log; ghi rõ residual risk |

**Residual risk cần ghi nhận:** trong monolith, 10 module tin cậy chạy cùng tiến trình; một lỗi/lỗ hổng trong một module có thể ảnh hưởng toàn bộ ứng dụng và dữ liệu dùng chung nếu RLS/role/ranh giới module không chặt. Người dùng cần chấp nhận đánh đổi này khi chọn monolith cho SME (so với cô lập theo container/schema hiện tại).

## 12. Rủi ro tổng thể và câu hỏi mở

### 12.1. Rủi ro tổng thể

| Mã | Rủi ro | Mức | Hướng xử lý đề xuất | Owner |
| :--- | :--- | :--- | :--- | :--- |
| R-S22-01 | Migration dữ liệu mất/sai tenant hoặc mất cô lập RLS | Critical | Kế hoạch migration §10; backup/restore drill; test xuyên tenant; rollback | Architect/Developer/QA |
| R-S22-02 | Hồi quy nghiệp vụ 10 module khi bỏ plugin runtime/gRPC/UI host | High | Inventory call-site; refactor theo module; regression E2E đầy đủ; so sánh AC cũ | Developer/QA |
| R-S22-03 | Phá working tree Sprint 13 (111 file) | High | Không revert/ghi đè; backup/checkpoint; không commit/push nếu chưa có chỉ thị | PM/Developer |
| R-S22-04 | Xung đột rule/blueprint kéo dài, code làm sai mô hình cũ/mới lẫn lộn | High | ADR supersede sớm sau CONF; cập nhật rule/blueprint đồng bộ; QA static check | PM/Architect |
| R-S22-05 | Phạm vi quá rộng cho một Sprint (10 module + DB + UI + infra + docs) | High | Người dùng xác nhận scope/AC; Architect chia item/phase rõ; không cắt bớt AC đã duyệt nếu chưa được duyệt lại | PM/Architect |
| R-S22-06 | Bỏ MinIO nhưng tệp Office/tài liệu nhân sự vẫn cần lưu trữ | Medium | Dùng volume/local storage hoặc profile tùy chọn; kiểm thử upload/open/download | Architect/Developer |
| R-S22-07 | Bỏ Kafka nhưng luồng event/outbox cross-module cần đồng bộ | Medium | In-process event/outbox trong DB; kiểm tra idempotency/retry; ghi rõ hành vi | Architect/Developer |
| R-S22-08 | Môi trường test/hạ tầng không đủ (chưa có DB `openerp_test`/`openerp_read` theo RAW) | Medium | Tạo DB test đúng chuẩn PostgreSQL + Redis thật; ghi lệnh/baseline trong TR | Developer/QA |
| R-S22-09 | Người dùng chưa xác nhận A-S22-01…10 | High | Không tự duyệt; chờ xác nhận trước khi chốt DES/code; ghi rõ phần chờ | PM/BA |
| R-S22-10 | Tài liệu/guide lạc hậu sau khi đổi kiến trúc | Medium | Cập nhật guide trong DoD; `check-docs`; rà soát link cũ `plugin` | PM/BA |

### 12.2. Câu hỏi mở cần người dùng/Architect làm rõ

| Mã | Câu hỏi | Đề xuất mặc định (chưa chốt) | Ảnh hưởng |
| :--- | :--- | :--- | :--- |
| Q-S22-01 | Xác nhận D1–D7 và A-S22-01…10 có giữ làm scope Sprint 22 không? | Giữ theo RAW, chờ người dùng xác nhận | Toàn bộ scope/AC |
| Q-S22-02 | Giữ đúng 10 module, không thêm/bớt? | Giữ 10 | Inventory, ước lượng |
| Q-S22-03 | Schema thống nhất tên gì (`public` hay schema riêng)? Có giữ Database-per-Tenant tùy chọn? | `public` theo A-S22-02 (đề xuất); Database-per-Tenant ngoài mặc định | DB/RLS/migration |
| Q-S22-04 | Bỏ hẳn code plugin runtime/gateway/gRPC/Kafka khỏi nhánh chính hay giữ optional? | Bỏ hẳn khỏi kiến trúc vận hành; Kafka/MinIO... chỉ còn nếu người dùng muốn profile tùy chọn | Build/deps/infra/static check |
| Q-S22-05 | Module toggle: trạng thái `ACTIVE`/`INACTIVE` hay gói/bundle? Tắt module giữ dữ liệu hay xóa? Module mặc định cho tenant mới? Dependency module xử lý thế nào? | `ACTIVE`/`INACTIVE` + giữ dữ liệu; default cấu hình tại DES; dependency chặn bật thiếu | ModuleRegistry/UI/DB |
| Q-S22-06 | Route UI giữ `/apps/:key` hay đổi `/modules/:key`? Có giữ deep link cũ? | Giữ `/apps/:key` để giảm hồi quy; alias nếu đổi | Web/QA |
| Q-S22-07 | Migration chạy bằng script offline hay tích hợp trong app? Cửa sổ downtime/rollback bao lâu? Có cần tenant-scoped restore/export? | Script offline có dry-run + backup; giữ schema cũ đến khi nghiệm thu | DB/vận hành |
| Q-S22-08 | Topology 4 container có chấp nhận proxy TLS là container tùy chọn? Ngưỡng RAM/khởi động có đồng ý mục tiêu đề xuất? | 4 container + proxy tùy chọn; RAM ≤ 4 GB, startup ≤ 120s (đề xuất) | Infra/QA |
| Q-S22-09 | Cấu trúc source giữ `plugins/` hay đổi sang `modules/`? Có giữ `plugin.json` làm tài liệu lịch sử? | Architect đề xuất; giữ lịch sử bằng tài liệu/không xóa đột ngột nếu ảnh hưởng link | Repo/guide |
| Q-S22-10 | Mobile giữ nguyên? K8s/scale-out/HA ngoài phạm vi? | Có (A-S22-09/A-S22-10) | Scope/QA |
| Q-S22-11 | Cross-module data trong monolith đi qua module API/service in-process hay DB view? Entity Registry còn metadata nào? | Architect quyết tại ADR/DES; BA chỉ nêu yêu cầu ranh giới/không gRPC/Kafka bắt buộc | Kiến trúc/DES |
| Q-S22-12 | Có cần màn hình quản trị bật/tắt module không? Nếu có, Desktop + Mobile hay chỉ Desktop? | Đề xuất Desktop có màn hình quản trị, Mobile chỉ hiển thị module được bật | UI/QA |

### 12.3. AC nháp (chốt tại CONF)

| AC nháp | Nội dung tóm tắt | Truy vết |
| :--- | :--- | :--- |
| AC-S22-01 | Một backend artifact Quarkus duy nhất chứa Core + 10 module in-process; không plugin container/deployer/gateway/runtime container mode | US-S22-03; D1/D5; BR-S22-04 |
| AC-S22-02 | Bỏ gRPC data plane, Kafka bắt buộc, image builder/OCI, mTLS plugin, lifecycle install/uninstall/upgrade, manifest-driven schema | US-S22-13; D2; BR-S22-08 |
| AC-S22-03 | Một schema thống nhất + `tenant_id` + RLS fail-closed mọi bảng module; không `tenant_<id8>_<plugin>`; migration không mất dữ liệu | US-S22-06/07; D2/D3; A-S22-02/06 |
| AC-S22-04 | `ModuleRegistry` + `tenant_modules` bật/tắt theo tenant; permission seed + kiểm backend; thay plugin lifecycle | US-S22-02/08; D4; A-S22-04 |
| AC-S22-05 | Một web app tích hợp UI 10 module same-origin/static registry; bỏ UI manifest/session-token/runtime/plugin_token; giữ i18n/shared UI/ID/table standards | US-S22-05; D2/D5; A-S22-05 |
| AC-S22-06 | Giữ đủ tính năng nghiệp vụ 10 module, không hồi quy luồng chính; Desktop + Mobile | US-S22-05/11/12; D3/D5; A-S22-01 |
| AC-S22-07 | Hạ tầng SME tối giản 4 container, 1 lệnh, RAM/khởi động theo mục tiêu đo được, không Kafka/Mongo/MinIO/read-replica/PgBouncer, backup/restore/health | US-S22-01/09; D6; A-S22-07 |
| AC-S22-08 | Cập nhật `AGENTS.md`, rules, `SYSTEM_BLUEPRINT.md`, developer/deployment/user guides đồng bộ monolith, có ADR + nguồn người dùng | US-S22-10; D7; BR-S22-20 |
| AC-S22-09 | Giữ cô lập tenant/RBAC/audit; test PostgreSQL + Redis thật; không `.spec.ts`; QA E2E Desktop/Mobile 0 Critical/High | US-S22-06/08/11; D3 |
| AC-S22-10 | Không phá working tree Sprint 13; không commit/push/merge/tag/PR; check-docs Pass | US-S22-14; RAW §6 |

## 13. Truy vết nguồn (RAW → ANL → CONF dự kiến)

| Nguồn | Diễn giải/đề xuất | US/BR | AC nháp |
| :--- | :--- | :--- | :--- |
| RAW §1 (lời người dùng trực tiếp) | Bỏ microservice/plugin hiện tại, chuyển monolithic cho SME | US-S22-01/03/05 | AC-S22-01/05/07 |
| RAW §2 D1 | Kiến trúc modular monolith SME | US-S22-03 | AC-S22-01 |
| RAW §2 D2 | Danh sách bỏ: plugin runtime/gateway/gRPC/Kafka/image/mTLS/schema-plugin/UI động | US-S22-13 | AC-S22-02/03/05 |
| RAW §2 D3 | Danh sách giữ: tenant/RLS/RBAC/i18n/shared UI/10 module/Entity Registry/audit/backup | US-S22-06/10/11 | AC-S22-03/06/09 |
| RAW §2 D4 | Module hóa, bật/tắt theo tenant thay plugin | US-S22-02/08 | AC-S22-04 |
| RAW §2 D5 | Một backend artifact, một web app, một PostgreSQL + Redis | US-S22-03/05 | AC-S22-01/05/07 |
| RAW §2 D6 | NFR SME: 1 lệnh, 4 container, RAM thấp, không dịch vụ nặng, cập nhật guide | US-S22-01/09 | AC-S22-07/08 |
| RAW §2 D7 | Cập nhật AGENTS/rules/blueprint/guides | US-S22-10 | AC-S22-08 |
| RAW §5 A-S22-01…10 | Giả định chi tiết (chờ xác nhận) | Toàn bộ US liên quan | AC-S22-01…10 (chi tiết tại CONF) |
| RAW §6 | Ràng buộc thực hiện (working tree, không commit, test thật, docs) | US-S22-14 | AC-S22-09/10 |
