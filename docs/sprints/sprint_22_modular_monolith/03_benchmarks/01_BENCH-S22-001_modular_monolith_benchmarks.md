# Đối Chuẩn — Sprint 22: Mô hình Modular Monolith ERP cho doanh nghiệp vừa và nhỏ (SME)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BENCH-S22-001 / Đối chuẩn / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Draft / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; `sdlc-pm` đối soát nguồn |
| Đầu vào | [RAW-S22-001](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) 0.2; [ANL-S22-001](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) 1.0; baseline `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree |
| Đọc trước / đọc tiếp | [ANL-S22-001](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) / [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) |

## 1. Mục đích, phương pháp và giới hạn nguồn

Tài liệu đối chuẩn cách các hệ thống ERP/self-host và pattern modular monolith xử lý các câu hỏi của Sprint 22:

1. Tổ chức module trong một ứng dụng/artifact duy nhất và giữ ranh giới module như thế nào?
2. Bật/tắt module theo nhu cầu doanh nghiệp (module toggle) ra sao?
3. Cô lập dữ liệu tenant trong shared database được bảo đảm bằng gì (RLS, role, DB-per-tenant)?
4. Cài/chạy tối giản cho SME (container/compose/service) và cấu hình mặc định bao gồm gì?
5. Kinh nghiệm migration từ schema-per-tenant/schema-per-plugin sang schema thống nhất và quản lý thay đổi schema?

**Phương pháp:** desk research tài liệu chính thức/công khai, truy cập ngày **2026-12-17** bằng WebFetch/WebSearch. Tài liệu này không phải đo đạc hiệu năng trên open-erp hoặc hệ thống bên ngoài; không sao chép nguyên văn dài; chỉ tóm tắt cơ chế và rút ra bài học áp dụng/không áp dụng.

**Giới hạn nguồn:**

- Chỉ dùng trang tài liệu chính thức hoặc blog kỹ thuật của chủ dự án đã truy cập được trong phiên; URL và ngày truy cập ghi tại mục 6.
- Một số trang không truy cập được hoặc không có nội dung phù hợp (ví dụ trang modules của Tryton trả 404; không tìm thấy trang tài liệu chính thức của Forgejo để xác minh trong phiên) — **không dùng** các nguồn đó làm căn cứ.
- Nguồn bên ngoài có thể thay đổi theo phiên bản; khi triển khai phải kiểm tra lại với phiên bản đang dùng.
- Không suy đoán số liệu hiệu năng, chi phí hay mức độ bảo mật khi nguồn không nêu.

## 2. Bảng đối chuẩn tổng hợp

| Mã | Hệ thống/pattern | Mô hình module/ứng dụng | Module toggle | Cô lập dữ liệu | Bài học cho open-erp |
| :--- | :--- | :--- | :--- | :--- | :--- |
| B-S22-01 | Odoo | Một ứng dụng Python (nhiều worker) + một PostgreSQL; tính năng là addon/module với `__manifest__.py`, model ORM, dữ liệu/asset; tài liệu ORM mô tả model phụ thuộc module đã cài trên database | Manifest có `installable`, `auto_install`, `depends`; cài/gỡ theo module; hook cài/gỡ | Multi-company trong một database; company field quyết định bản ghi dùng chung hay theo công ty; tài liệu không mô tả cô lập kiểu tenant bằng RLS | Modular monolith + một PostgreSQL là mô hình ERP đã được dùng rộng; manifest/module metadata và static asset bundle nên học; không dùng company như ranh giới tenant bảo mật |
| B-S22-02 | Frappe/ERPNext | Bench chứa nhiều site; mỗi site là một tenant với database riêng; app cài theo site | App phải có trong `apps.txt`; `bench get-app`/`new-app`; cài cho từng site | DB-per-site là cô lập vật lý; site config riêng, common config chung | App-per-site trực quan nhưng nhiều database/backup phức tạp; open-erp chọn shared DB + RLS cho SME nếu được duyệt, ghi nhận trade-off và giữ khả năng dedicated DB dài hạn |
| B-S22-03 | Tryton | Tryton server là ứng dụng trung tâm; tài liệu có phần cài đặt, cấu hình, database, module, model, access rights; cấu hình database URI PostgreSQL hoặc SQLite, hỗ trợ danh sách database (`database.list`/`default_name`) | Tài liệu mô tả module/nhóm module; BA không truy cập được trang modules chi tiết (404) nên không kết luận cơ chế enable/disable chi tiết | Cấu hình database URI/list; dữ liệu cô lập theo database | Một server + module/access rights là mô hình gọn; đa database là tùy chọn, nhưng chi phí vận hành tăng theo số DB nên SME mặc định một DB |
| B-S22-04 | Dolibarr | Ứng dụng PHP với module/addon trong `htdocs/custom/<module>/`; descriptor `mod*.class.php` khai báo metadata | Bật/tắt module trong Setup > Modules; descriptor quyết định menu, quyền, SQL | Dùng chung database với tiền tố `llx_`; chưa thấy cơ chế RLS đa tenant trong trang module | Module descriptor + enable/disable + permission/menu là pattern SME gần với `ModuleRegistry` + `tenant_modules`; nhưng open-erp cần cô lập tenant chặt hơn shared schema không RLS |
| B-S22-05 | Shopify — modular monolith | Một app/repo duy nhất, code chia theo miền nghiệp vụ (component), không tách microservice theo tầng | Không có module toggle tenant như ERP; có ranh giới component/package | Component sở hữu dữ liệu và công bố public API; các miền khác không dùng internals | Giữ một deployable, ranh giới module rõ, công bố API nội bộ; tránh microservice khi không cần độc lập vận hành; cần công cụ/kiểm tra tự động phát hiện gọi chéo trái phép |
| B-S22-06 | Spring Modulith | Ứng dụng Spring Boot chia module theo package/miền; công cụ kiểm tra phụ thuộc module | Không phải cơ chế bật/tắt theo tenant; hỗ trợ event publication registry, externalization | Không quy định multi-tenant; module ẩn internals sau API/event | Có thể áp dụng ý tưởng verify ranh giới module (test kiến trúc) và event in-process có lưu vết; không bắt buộc dùng thư viện |
| B-S22-07 | PostgreSQL RLS | Không phải ERP; cơ chế bảo vệ dữ liệu theo dòng | Không áp dụng | RLS bổ sung trên `GRANT`; bật RLS mà không có policy → default deny; superuser/`BYPASSRLS` luôn bypass; table owner bypass trừ `FORCE ROW LEVEL SECURITY`; `USING`/`WITH CHECK`; `current_setting(..., true)` NULL → fail-closed | Bắt buộc dùng RLS + `FORCE` + role không owner/không BYPASSRLS cho mọi bảng tenant; test xuyên tenant thật; tránh fallback permissive; lưu ý `TRUNCATE`/FK/unique không bị RLS |
| B-S22-08 | Azure Architecture Center — multitenant storage | Hướng dẫn shared DB, sharding, dedicated DB cho SaaS đa tenant | Không áp dụng | Shared DB mật độ/cost tốt nhưng noisy neighbor; dedicated cô lập cao, cost/automation cao; RLS phức tạp thiết kế/test; antipattern: table-per-tenant, tùy biến schema theo tenant, sửa schema thủ công, phụ thuộc version schema | Chọn shared schema + `tenant_id` cho SME; một pipeline migration tự động, track version; tránh tách bảng/schema theo tenant; chuẩn bị backup/restore chọn lọc tenant; chấp nhận noisy neighbor |
| B-S22-09 | ParallelChange (expand–contract) | Pattern thay đổi giao diện/dữ liệu theo 3 pha: expand → migrate → contract | Không áp dụng | Không áp dụng trực tiếp | Áp dụng cho migration schema: thêm bảng/schema mới bên cạnh, copy/backfill, chuyển dần, chỉ xóa cấu trúc cũ sau khi xác minh; tránh big-bang |
| B-S22-10 | Docker Compose profiles | Cơ chế gom service tùy chọn vào profile | Service không profile luôn chạy; service có profile chỉ chạy khi bật `--profile`/`COMPOSE_PROFILES` | Không áp dụng | Giữ stack mặc định tối giản (4 container); đặt dịch vụ nặng (Kafka/Mongo/MinIO/replica/PgBouncer/ClamAV/registry...) ngoài profile mặc định; một lệnh `docker compose up -d` không cần profile |

## 3. Chi tiết nguồn và bài học

### 3.1. B-S22-01 — Odoo: addon module trong một ứng dụng PostgreSQL

**Nguồn đã đọc (2026-12-17):**

- Odoo Module reference: https://www.odoo.com/documentation/17.0/developer/reference/backend/module.html
- Odoo ORM reference: https://www.odoo.com/documentation/17.0/developer/reference/backend/orm.html
- Odoo Multi-company: https://www.odoo.com/documentation/17.0/applications/general/companies/multi_company.html

**Nội dung chính đã kiểm chứng:**

- Module Odoo là Python package có `__manifest__.py`; manifest khai báo `name`, `version`, `depends`, `data`, `demo`, `assets`, `auto_install`, `installable`, `external_dependencies`, hook `pre_init_hook`/`post_init_hook`/`uninstall_hook`...
- `depends` được cài và nạp trước; `auto_install` dùng để tự cài module cầu nối khi có đủ module phụ thuộc; `installable` kiểm soát hiển thị/cài đặt; `assets` định nghĩa front-end bundle.
- ORM ghi dữ liệu vào PostgreSQL; tài liệu ghi model phụ thuộc module được cài trên database ("available models depend on which modules are installed on that database").
- Multi-company trong một database: người dùng được giới hạn company; bản ghi sản phẩm/liên hệ/thiết bị có thể để trống company (dùng chung) hoặc gắn company (chỉ công ty đó); báo giá/hóa đơn thường gắn company đang hoạt động.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** mô hình một ứng dụng + một PostgreSQL với module/addon là cách làm ERP phổ biến; open-erp có thể giữ một backend artifact và một PostgreSQL thay vì nhiều service.
- **Áp dụng:** metadata module tĩnh (key, tên, dependency, permission, route UI, entity) + bundle asset theo module là ý tưởng đúng cho `ModuleRegistry` và UI tĩnh.
- **Áp dụng có điều kiện:** `installable`/`auto_install` gợi ý cách xử lý module bật/tắt và dependency; không copy cơ chế hook cài/gỡ database runtime vì rủi ro migration (open-erp nên dùng migration tập trung + toggle logic).
- **Không áp dụng:** dùng multi-company/record rules làm ranh giới bảo mật tenant. Tài liệu Odoo mô tả cô lập logic của company, không mô tả cô lập bằng RLS/role; open-erp phải giữ `tenant_id` + RLS fail-closed.

### 3.2. B-S22-02 — Frappe/ERPNext: site-per-tenant, database riêng

**Nguồn đã đọc (2026-12-17):**

- Frappe Framework — Sites: https://docs.frappe.io/framework/user/en/basics/sites

**Nội dung chính đã kiểm chứng:**

- Frappe hỗ trợ multi-tenant: mỗi tenant tương ứng một site với database riêng; các site nằm dưới thư mục `frappe-bench/sites`.
- App phải được liệt kê trong `apps.txt` trước khi cài; `bench get-app`/`bench new-app` thêm app; cài đặt nhắm tới một site cụ thể.
- HTTP routing chọn site theo `Host` hoặc header `X-Frappe-Site-Name`; `bench --site <site> serve` ép một site khi phát triển; `bench use <site>` đặt site mặc định.
- `common_site_config.json` giữ cấu hình dùng chung; `site_config.json` giữ cấu hình riêng; thư mục site chứa khóa scheduler, file public/private, backup, log và asset build.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** app cài theo site là cách tổ chức module/toggle rõ ràng; backup/file/config theo site dễ hiểu với khách hàng.
- **Áp dụng:** nếu open-erp chọn shared DB (A-S22-02 đề xuất), cần mô phỏng lại khả năng "backup/restore theo tenant" bằng công cụ export/restore chọn lọc vì không có DB riêng cho từng tenant.
- **Không áp dụng trực tiếp:** DB-per-site làm tăng số database, backup, migration và vận hành; SME với mục tiêu 1 PostgreSQL/ít container không phù hợp nếu chưa có yêu cầu cô lập vật lý hoặc tenant lớn.

### 3.3. B-S22-03 — Tryton: server module, database URI và danh sách database

**Nguồn đã đọc (2026-12-17):**

- Tryton Server documentation (trang chủ): https://docs.tryton.org/projects/server/en/latest/
- Tryton Server configuration: https://docs.tryton.org/projects/server/en/latest/topics/configuration.html
- Trang `topics/modules.html` trả **HTTP 404** khi truy cập trong phiên; không dùng làm căn cứ.

**Nội dung chính đã kiểm chứng:**

- Tài liệu server bao gồm cài đặt, cấu hình, thiết lập database, module, định nghĩa model, field/domain/access rights, view/report/action.
- Cấu hình dạng INI theo section; biến môi trường có tiền tố `TRYTOND_<SECTION>__<NAME>`.
- `[database] uri` nhận URI kết nối (ví dụ PostgreSQL `postgresql://...` hoặc SQLite); `[database] list` bật danh sách database; `default_name` cho database mặc định (PostgreSQL dùng `template1`).
- Không thấy mô tả cơ chế enable/disable module theo tenant trên các trang đã đọc; không kết luận thêm.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** một server trung tâm + model/access rights + cấu hình database là mô hình gọn; open-erp có thể giữ một backend + một PostgreSQL và dùng module/access rights của Core/module.
- **Áp dụng:** cấu hình qua file/env có thể là đầu vào cho compose tối giản; nhưng secret nên dùng secret file/secret store như baseline onprem đã làm, không nhúng plaintext.
- **Không áp dụng:** giả định đa database là mặc định; "SME" phù hợp với một database và backup đơn giản hơn, giữ đa database như tùy chọn dài hạn.

### 3.4. B-S22-04 — Dolibarr: module descriptor, bật/tắt và permission

**Nguồn đã đọc (2026-12-17):**

- Dolibarr Wiki — Module development: https://wiki.dolibarr.org/index.php/Module_development

**Nội dung chính đã kiểm chứng:**

- Dolibarr yêu cầu module descriptor (`core/modules/mod<Name>.class.php`) với metadata như `numero`, `name`, `version`, family...; module được bật/tắt từ Setup > Modules.
- SQL của module nằm trong `mymodule/sql` (mỗi bảng một file `llx_<table>.sql`, có thể có `.key.sql`, `data.sql`); `init` tạo bảng khi kích hoạt; lỗi cần kiểm tra log/SQL thủ công.
- Permission định nghĩa bằng `rights_class` và mảng `rights` (r/w/d...), kiểm tra bằng `$user->rights->...`.
- Menu khai báo trong descriptor (`top`/`left`, URL, title, language, position, permission, target, user scope); tab, box, export, CSS/JS, template, hook và trigger xử lý sự kiện nghiệp vụ đều gắn với module.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** mô hình descriptor + bật/tắt module + permission/menu gắn module là tiền lệ gần nhất cho `ModuleRegistry` + `tenant_modules`; nên lưu metadata module (key, tên, permission, route/menu) ở một nguồn tĩnh trong code và trạng thái bật/tắt theo tenant ở DB.
- **Áp dụng:** giữ nguyên permission của 10 module khi chuyển vào monolith, seed vào RBAC và kiểm backend.
- **Không áp dụng:** chạy DDL tạo bảng lúc bật module (open-erp nên dùng Flyway tập trung, idempotent) và mô hình shared database không có RLS (open-erp phải có RLS fail-closed).
- **Không áp dụng:** cơ chế hook/trigger động thay thế code module; open-erp giữ module API/event in-process có kiểm soát.

### 3.5. B-S22-05 — Shopify: modular monolith, component sở hữu dữ liệu và public API

**Nguồn đã đọc (2026-12-17):**

- Shopify Engineering — "Deconstructing the Monolith: Designing Software that Maximizes Developer Productivity": https://shopify.engineering/deconstructing-monolith-designing-software-maximizes-developer-productivity

**Nội dung chính đã kiểm chứng:**

- Shopify chọn **modular monolith**: một app/repo, code tổ chức theo miền nghiệp vụ thay vì tầng kỹ thuật.
- Mỗi component nên kiểm soát dữ liệu của mình và công bố "public API"; khu vực khác dùng interface đó thay vì internals.
- Họ theo dõi các lời gọi chéo vùng trái phép, quan hệ object và kế thừa; mục tiêu thực thi bằng cách nạp tường minh dependency và fail test/runtime khi truy cập ngoài API.
- Tránh microservice vì thêm pipeline, hạ tầng, khó truy cập dữ liệu, latency/rủi ro tin cậy và refactor/deploy phối hợp.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** một deployable với module chia theo miền nghiệp vụ là lựa chọn phù hợp; ranh giới module phải biểu hiện bằng API/interface công bố, không gọi trực tiếp repository/entity chéo.
- **Áp dụng:** cần kiểm tra tự động phát hiện gọi chéo trái phép (ví dụ test kiến trúc/ArchUnit hoặc command kiểm tra trong CI) để tránh "monolith rối" sau khi bỏ plugin boundary.
- **Áp dụng:** giữ cross-module trong tiến trình (không gRPC/Kafka cho data) để giảm độ phức tạp vận hành; event nội bộ/outbox chỉ khi cần phục hồi/đồng bộ.
- **Không áp dụng:** mô hình không có tenant/RBAC/ERP; open-erp vẫn phải thêm RLS/permission/audit và UI standards.

### 3.6. B-S22-06 — Spring Modulith: kiểm tra module và event publication registry

**Nguồn đã đọc (2026-12-17):**

- Spring Modulith Reference Documentation: https://docs.spring.io/spring-modulith/reference/

**Nội dung chính đã kiểm chứng:**

- Spring Modulith là toolkit cho ứng dụng Spring Boot theo hướng domain-driven, modular: application module là lát cắt chức năng/domain; che internals sau API/event.
- Có thể sinh cấu trúc module và verify tự động (ví dụ `ApplicationModules.of(Application.class).verify()`) để phát hiện cross-module access trái phép hoặc vòng phụ thuộc.
- Event publication registry lưu event đã publish cho đến khi listener giao dịch hoàn tất; event chưa xong có thể retry/replay sau lỗi/khởi động lại.
- Hỗ trợ externalize event/module sau này mà không thiết kế lại toàn bộ ứng dụng.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** ý tưởng verify ranh giới module bằng test kiến trúc (không fight framework, có thể tự viết kiểm tra package/import hoặc dùng ArchUnit nếu được duyệt) để thay thế lớp bảo vệ schema-per-plugin.
- **Áp dụng:** event in-process + bảng outbox/event registry (nếu cần độ tin cậy) thay cho Kafka bắt buộc; giữ khả năng externalize sau này nếu scale lớn.
- **Không áp dụng trực tiếp:** thư viện Spring không dùng trong Quarkus; chỉ học pattern/kiểm tra tư duy, không thêm dependency ngoài khi chưa cần.
- **Không áp dụng:** cơ chế module toggle theo tenant (Spring Modulith không giải quyết); open-erp cần `ModuleRegistry` + `tenant_modules`.

### 3.7. B-S22-07 — PostgreSQL RLS: fail-closed và giới hạn

**Nguồn đã đọc (2026-12-17):**

- PostgreSQL Documentation — Row Security Policies: https://www.postgresql.org/docs/current/ddl-rowsecurity.html

**Nội dung chính đã kiểm chứng:**

- RLS lọc dòng bổ sung trên quyền `GRANT`; bật RLS mà không có policy áp dụng là **default deny** (không thấy/không sửa dòng nào).
- Superuser và role có `BYPASSRLS` luôn bypass RLS; table owner thường bypass trừ khi `FORCE ROW LEVEL SECURITY`; chỉ owner mới bật/tắt RLS và quản lý policy.
- Policy có `USING` (dòng hiện có) và `WITH CHECK` (dòng mới); nhiều policy permissive kết hợp `OR`, restrictive kết hợp `AND`.
- `current_setting('app.tenant_id', true)` trả `NULL` khi chưa set; so sánh `NULL` không thỏa → 0 dòng: fail-closed nếu không có fallback permissive.
- `TRUNCATE` và `REFERENCES` không bị RLS; kiểm tra toàn vẹn tham chiếu/unique/FK bypass RLS (có thể tạo kênh covert); policy có subquery/function cần chú ý race; `row_security=off` không bypass mà báo lỗi khi query sẽ bị lọc.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** thiết kế mọi bảng tenant với `tenant_id` và RLS `ENABLE`; dùng `FORCE ROW LEVEL SECURITY`; role application không phải owner, `NOBYPASSRLS`, `NOSUPERUSER`.
- **Áp dụng:** set tenant context trong transaction (GUC `app.tenant_id`/tương đương) từ token đã xác thực; policy dùng `nullif(current_setting(..., true), '')` để thiếu context fail-closed; reset/không lưu context toàn cục.
- **Áp dụng:** test cross-tenant thật cho từng module; kiểm tra `pg_policies` không thiếu bảng; không dùng unique/FK để dò dữ liệu tenant khác.
- **Không áp dụng:** chỉ dựa vào code lọc `WHERE tenant_id = ?` hoặc schema naming; không dùng policy fallback `coalesce(..., '*')` không chủ đích.

### 3.8. B-S22-08 — Azure multitenant storage: chọn shared DB cho SME và tránh antipattern

**Nguồn đã đọc (2026-12-17):**

- Microsoft Learn — Architectural Approaches for Storage and Data in Multitenant Solutions (cập nhật 2026-11-19): https://learn.microsoft.com/en-us/azure/architecture/guide/multitenant/approaches/storage-data

**Nội dung chính đã kiểm chứng:**

- Shared multitenant database: mật độ tenant cao, chi phí thấp, quản lý đơn giản; nhược điểm scale limit, noisy neighbor, khó tùy biến schema theo tenant, khó đáp ứng backup/availability/vị trí dữ liệu riêng.
- Sharding: nhiều database mỗi shard nhiều tenant; scale tốt nhưng routing phức tạp.
- Dedicated database per tenant: cô lập/tùy biến tốt nhưng chi phí cao, cần tự động hóa provisioning/management.
- RLS có thể cung cấp cô lập bảo mật trong shared DB nhưng phức tạp để thiết kế, triển khai, test, bảo trì; cần propagate tenant identity vào datastore mỗi query; nhiều giải pháp không dùng vì độ phức tạp.
- Antipattern: table-per-tenant, column-level tenant customization, manual schema changes, version dependency; nên dùng bảng dùng chung có cột tenant hoặc DB riêng, migration tự động, track schema version và tương thích ít nhất một phiên bản schema trước.
- Backup/restore shared DB có thể cần restore toàn bộ rồi trích xuất dữ liệu tenant; cần tự động hóa onboarding/migration/retention/offboarding.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** shared schema + `tenant_id` + RLS phù hợp mục tiêu SME (chi phí/vận hành thấp); chấp nhận noisy neighbor và ghi rõ giới hạn scale.
- **Áp dụng:** tránh schema/table-per-tenant; một pipeline migration tự động, track version; không sửa schema riêng cho từng tenant.
- **Áp dụng:** phải tính công sức thiết kế/test/bảo trì RLS và cung cấp cách backup/restore/export dữ liệu tenant; không coi RLS là miễn phí.
- **Không áp dụng ngay:** sharding/deployment stamps/geo-distribution; ngoài phạm vi Sprint 22 (A-S22-10 đề xuất).

### 3.9. B-S22-09 — ParallelChange (expand–contract) cho migration schema

**Nguồn đã đọc (2026-12-17):**

- Martin Fowler — ParallelChange: https://martinfowler.com/bliki/ParallelChange.html

**Nội dung chính đã kiểm chứng:**

- Pattern gồm 3 pha: **expand** (thêm interface/cấu trúc mới bên cạnh cái cũ, giữ cái cũ), **migrate** (chuyển người dùng/consumer dần sang mới, hai bên cùng tồn tại), **contract** (xóa cái cũ sau khi hoàn tất).
- Thay đổi additive trước, không bắt buộc đổi big-bang; giữ tương thích trong lúc chuyển; cuối cùng phải dọn dẹp để không tồn tại hai phiên bản.
- Nguồn không mô tả quy trình rollback; an toàn đến từ các pha có thể phát hành và giữ đường cũ đến lúc contract.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** migration từ `tenant_<id8>_<plugin>` sang schema thống nhất nên theo expand → copy/verify → cutover → contract; giữ schema cũ đến khi verify/restore drill thành công.
- **Áp dụng:** không xóa plugin manifest/migration/schema cũ trong cùng bước với chuyển đổi; tách bước dọn dẹp sau khi có bằng chứng.
- **Không áp dụng:** giữ hai hệ thống song song lâu dài (dual-mode) nếu người dùng chọn bỏ hẳn — A-S22-03; chỉ giữ trong cửa sổ migration có kiểm soát.

### 3.10. B-S22-10 — Docker Compose profiles cho stack mặc định tối giản

**Nguồn đã đọc (2026-12-17):**

- Docker Docs — Using profiles with Compose: https://docs.docker.com/compose/how-tos/profiles/

**Nội dung chính đã kiểm chứng:**

- Service không có profile luôn chạy với `docker compose up`; service có `profiles: [name]` không chạy cho đến khi bật (`docker compose --profile name up`, `COMPOSE_PROFILES=...`).
- Có thể bật nhiều profile bằng nhiều flag hoặc danh sách; `down` chỉ ảnh hưởng service tương ứng profile nếu không truyền selector.

**Bài học áp dụng cho open-erp:**

- **Áp dụng:** đưa `web`, `backend`, `postgres`, `redis` vào default không profile; đặt các dịch vụ nặng còn giữ lại (nếu có) vào profile tùy chọn, tránh bắt SME phải chạy Kafka/Mongo/MinIO/replica/PgBouncer.
- **Áp dụng:** tài liệu deployment cần ghi rõ lệnh một bản (default) và lệnh profile tùy chọn; QA kiểm cả hai nếu có.
- **Không áp dụng:** giữ quá nhiều service/profile phức tạp trong file mặc định khiến người dùng SME bối rối; cân nhắc tách file compose on-prem tối giản.

## 4. Bài học áp dụng theo nhóm Sprint 22

| Nhóm | Bài học chính | Nguồn |
| :--- | :--- | :--- |
| G1. Backend monolith | Một ứng dụng + một PostgreSQL với module/addon là mô hình ERP phổ biến; cần ranh giới module rõ, public API nội bộ, kiểm tra kiến trúc tự động; không cần microservice cho data nội bộ | B-S22-01, B-S22-05, B-S22-06 |
| G2. Module toggle | Descriptor module + enable/disable + permission/menu gắn module là tiền lệ tốt; open-erp làm `ModuleRegistry` + `tenant_modules` + RBAC backend | B-S22-01, B-S22-04 |
| G3. Shared DB & RLS | Shared schema + `tenant_id` phù hợp SME; bắt buộc RLS `ENABLE`/`FORCE`, role không owner/BYPASSRLS, fail-closed khi thiếu context; tránh table/schema-per-tenant; test xuyên tenant thật | B-S22-02, B-S22-07, B-S22-08 |
| G4. Frontend/UI | Bundle UI theo module tĩnh + manifest metadata tĩnh (như Odoo assets) đơn giản hơn dynamic plugin UI; vẫn phải lọc theo tenant/quyền ở backend | B-S22-01, B-S22-04 |
| G5. Hạ tầng SME | Mặc định 4 container; dịch vụ nặng ngoài profile; một lệnh chạy; backup/restore/health rõ; chấp nhận noisy neighbor của shared DB | B-S22-02, B-S22-08, B-S22-10 |
| G6. Migration | Expand–migrate–contract; backup/verify trước khi drop; một pipeline migration; không sửa schema thủ công; tính backup/restore chọn lọc tenant | B-S22-08, B-S22-09, B-S22-07 |

## 5. Điều không áp dụng hoặc cần xác minh

- Không áp dụng nguyên mẫu hiệu năng/chi phí từ tài liệu bên ngoài; mọi ngưỡng RAM/thời gian khởi động phải đo trên môi trường open-erp tại DES/QA.
- Không kết luận Odoo/Dolibarr "an toàn cho plugin độc hại": tài liệu mô tả module tin cậy trong cùng runtime; monolith có đánh đổi tin cậy nội bộ, cần RLS/role/kiểm tra ranh giới.
- Không tìm thấy và không sử dụng trang tài liệu chính thức của Forgejo trong phiên (kết quả tìm kiếm không có nội dung xác minh trực tiếp); không đưa Forgejo vào kết luận.
- Chưa xác minh chi tiết cơ chế module của Tryton do trang modules trả 404; chỉ dùng các thông tin đã đọc ở trang chủ và cấu hình.
- Chưa có nguồn chính thức riêng cho bài toán "migrate schema-per-tenant/schema-per-plugin sang shared schema"; khuyến nghị ở ANL §10 là tổng hợp từ B-S22-07, B-S22-08, B-S22-09 và hiện trạng repo, cần Architect kiểm chứng bằng PoC/DES.
- Chưa xác minh phiên bản PostgreSQL production, PgBouncer/driver JDBC; các khuyến nghị RLS/role cần kiểm tra phiên bản thực tế (baseline dùng PostgreSQL 16).

## 6. Danh sách nguồn và ngày truy cập

Tất cả truy cập ngày **2026-12-17** (giờ phiên làm việc):

| Mã | Nguồn | URL | Trạng thái truy cập |
| :--- | :--- | :--- | :--- |
| S-B22-01 | Odoo 17 — Module reference | https://www.odoo.com/documentation/17.0/developer/reference/backend/module.html | Đã đọc |
| S-B22-02 | Odoo 17 — ORM reference | https://www.odoo.com/documentation/17.0/developer/reference/backend/orm.html | Đã đọc (phần đầu tài liệu) |
| S-B22-03 | Odoo 17 — Multi-company | https://www.odoo.com/documentation/17.0/applications/general/companies/multi_company.html | Đã đọc |
| S-B22-04 | Frappe Framework — Sites | https://docs.frappe.io/framework/user/en/basics/sites | Đã đọc |
| S-B22-05 | Tryton Server — documentation | https://docs.tryton.org/projects/server/en/latest/ | Đã đọc |
| S-B22-06 | Tryton Server — configuration | https://docs.tryton.org/projects/server/en/latest/topics/configuration.html | Đã đọc |
| S-B22-07 | Tryton Server — modules | https://docs.tryton.org/projects/server/en/latest/topics/modules.html | HTTP 404 — không dùng |
| S-B22-08 | Dolibarr Wiki — Module development | https://wiki.dolibarr.org/index.php/Module_development | Đã đọc |
| S-B22-09 | Shopify Engineering — Deconstructing the Monolith | https://shopify.engineering/deconstructing-monolith-designing-software-maximizes-developer-productivity | Đã đọc |
| S-B22-10 | Spring Modulith Reference | https://docs.spring.io/spring-modulith/reference/ | Đã đọc (tổng quan) |
| S-B22-11 | PostgreSQL — Row Security Policies | https://www.postgresql.org/docs/current/ddl-rowsecurity.html | Đã đọc |
| S-B22-12 | Microsoft Learn — Multitenant storage and data | https://learn.microsoft.com/en-us/azure/architecture/guide/multitenant/approaches/storage-data | Đã đọc (cập nhật 2026-11-19) |
| S-B22-13 | Martin Fowler — ParallelChange | https://martinfowler.com/bliki/ParallelChange.html | Đã đọc |
| S-B22-14 | Docker Docs — Compose profiles | https://docs.docker.com/compose/how-tos/profiles/ | Đã đọc |

**Nguồn chưa xác minh trong phiên:** Forgejo architecture/docs (WebSearch không trả nội dung chính thức truy cập được; không dùng); các trang tài liệu bên ngoài khác không được liệt kê ở trên thì không dùng làm căn cứ.
