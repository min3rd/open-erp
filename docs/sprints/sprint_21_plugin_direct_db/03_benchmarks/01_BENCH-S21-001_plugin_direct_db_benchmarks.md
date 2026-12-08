# Đối Chuẩn — Sprint 21: Mô hình plugin truy cập CSDL trực tiếp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BENCH-S21-001 / Đối chuẩn / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / 2026-12-08 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; `sdlc-pm` đối soát nguồn |
| Đầu vào | [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) 0.2; [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) 0.1; baseline `develop` commit `8281238e` |
| Đọc trước / đọc tiếp | [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) |

## 1. Mục đích, phương pháp và giới hạn nguồn

Tài liệu đối chuẩn cách các hệ thống ERP/self-host và các pattern PostgreSQL xử lý ba câu hỏi của Sprint 21:

1. Plugin/module truy cập dữ liệu như thế nào (in-process, gateway, DB trực tiếp)?
2. Cô lập tenant/module được bảo đảm ở tầng nào (database, schema, role, RLS, code)?
3. Ai sở hữu migration/credential và vận hành backup/rotation ra sao?

Phương pháp: **desk research tài liệu chính thức**, truy cập ngày **2026-12-08**. Đây không phải đo đạc hiệu năng trên open-erp hoặc trên hệ thống bên ngoài; không sao chép nguyên văn dài; chỉ tóm tắt cơ chế và bài học.

Giới hạn nguồn:

- Chỉ dùng tài liệu chính thức của Odoo, Frappe/ERPNext, Tryton, PostgreSQL, Microsoft Azure Architecture Center và HashiCorp Vault.
- Một số URL không truy cập được hoặc trả nội dung khác; đã ghi rõ tại mục 6 và **không dùng** làm căn cứ.
- Tài liệu bên ngoài có thể thay đổi theo phiên bản; khi triển khai phải kiểm tra lại phiên bản tương ứng.
- Không suy đoán số liệu hiệu năng, chi phí hay mức độ bảo mật khi nguồn không nêu.

## 2. Bảng đối chuẩn tổng hợp

| Mã | Hệ thống/pattern | Mô hình DB và truy cập dữ liệu | Cô lập tenant/module | Migration/credential | Bài học cho open-erp |
| :--- | :--- | :--- | :--- | :--- | :--- |
| B-S21-01 | Odoo | Một database PostgreSQL chứa dữ liệu; addon là module Python nạp trong server, dùng ORM ánh xạ model sang bảng; có thể nhiều công ty trong cùng database. | Cô lập theo **company** và record rules ở tầng ứng dụng; không phải DB-per-tenant mặc định. | Manifest `__manifest__.py` khai báo `version`, `depends`, `data`; tài liệu trang manifest không mô tả chi tiết upgrade script. Không thấy cơ chế credential riêng cho từng addon. | Plugin in-process + ORM trực tiếp là khả thi trong **một trust domain**. Không dùng company/record rules làm ranh giới tenant cho plugin không tin cậy. |
| B-S21-02 | Frappe/ERPNext | Mỗi **site** có database riêng; app cài theo site; bench chứa nhiều site và chọn site theo `Host`/`X-Frappe-Site-Name`. | DB-per-site là ranh giới vật lý; app chạy trong cùng bench/process. | App phải có trong `apps.txt` trước khi cài lên site; cấu hình/file/backup theo site. | DB-per-tenant đã được chứng minh cho ERP self-host; nhưng phải có credential/connection routing theo site và backup từng site. |
| B-S21-03 | Tryton | Server là ứng dụng chính; cấu hình `[database] uri`, danh sách nhiều database, `default_name`; module nạp trong server, dùng model layer. | Tài liệu dùng khái niệm database, không dùng "tenant"; mỗi database có admin/user và bộ module riêng. | `trytond-admin -c ... -d ... --all` khởi tạo/nâng cấp module; phải backup trước vì DB bị sửa trực tiếp; cài module qua `-u`/client. | DB-per-tenant khả thi nhưng migration/backup từng DB là gánh nặng vận hành; phải tự động hóa trước khi nhân số DB. |
| B-S21-04 | PostgreSQL RLS + role + function security | Shared DB có thể cô lập bằng RLS; role quyết định quyền; function `SECURITY DEFINER` có thể gom quyền. | RLS: default deny, `USING`/`WITH CHECK`, owner bypass trừ `FORCE`, superuser/`BYPASSRLS` luôn bypass; unique/FK bypass RLS. Role: `LOGIN/NOLOGIN`, `NOBYPASSRLS`, membership, `SET ROLE`. | Không có credential lifecycle tự động; phải tự quản lý role/password/GRANT. `SECURITY DEFINER` phải khóa `search_path`, revoke `PUBLIC`. | Shared DB + RLS chỉ an toàn khi role không owner/không bypass, policy đúng, context đúng và test thật. Không dùng `SECURITY DEFINER` cho SQL động tùy ý. |
| B-S21-05 | Azure multitenant storage approaches | Shared multitenant DB, sharding, dedicated DB per tenant; RLS là một lựa chọn nhưng phức tạp. | Shared: chi phí thấp, noisy neighbor, khó tùy biến schema; dedicated: cô lập cao, chi phí cao, cần tự động hóa; sharding: trung gian. | Antipattern: table-per-tenant, column-level tenant customization, manual schema changes, version dependency. | Chọn mô hình theo tier; ưu tiên shared + tenant_id hoặc dedicated DB; không table-per-tenant; migration tự động và version-aware. |
| B-S21-06 | HashiCorp Vault database secrets engine | Không trực tiếp là mô hình DB, mà là cách cấp credential động cho ứng dụng. | Credential theo role; least privilege; audit. | Dynamic credentials có TTL/lease, gia hạn/thu hồi; static roles xoay password theo `rotation_period`/cron; password policy. | Credential nên ngắn hạn, thu hồi được, không nằm trong config/image; Core có thể đóng vai trò cấp phát thay Vault nếu on-prem nhẹ. |

## 3. Chi tiết từng nguồn và bài học

### 3.1. B-S21-01 — Odoo: addon in-process, ORM trực tiếp, multi-company trong một database

**Nguồn đã đọc:**

- Odoo 18 ORM reference: model/recordset, `_auto`/`_table`, dữ liệu lưu trong PostgreSQL, ORM xử lý cache/truy vấn/phân quyền.
- Odoo 18 module manifest: `__manifest__.py` với `name`, `version`, `depends`, `data`, `demo`, hooks `pre_init_hook`/`post_init_hook`/`uninstall_hook`.
- Odoo 18 multi-company: "multiple companies can be configured under one database"; bản ghi có thể dùng chung hoặc gắn company; hóa đơn/báo giá gắn company và chỉ hiển thị trong company đó.

**Mô hình và truy cập dữ liệu:** addon Odoo là module server-side nạp trong cùng process; model kế thừa `Model` ánh xạ bảng PostgreSQL; ORM là lớp truy cập chính. Tài liệu manifest không mô tả cơ chế cấp credential riêng cho từng addon, nên có thể hiểu đây là **một trust domain**: addon chạy với quyền của server.

**Cô lập:** multi-company là cô lập **logic** ở tầng ứng dụng/record rules, không phải DB-per-tenant. Trang multi-company mô tả trường Company và phạm vi hiển thị, không mô tả một cơ chế bảo mật chống addon độc hại.

**Migration/credential:** manifest có `version` và `depends`; trang manifest chỉ nêu semantic versioning, không mô tả chi tiết upgrade script. Không thấy credential per addon.

**Bài học áp dụng cho open-erp:**

- Áp dụng: mô hình plugin in-process dùng ORM trực tiếp là khả thi khi plugin nằm trong cùng trust domain và không cần cô lập vật lý (gần với `SINGLE_COMPANY`).
- Áp dụng có điều kiện: `depends`/`version` trong manifest là metadata cần thiết; open-erp đã có `core_version_compatibility` và migrations, nên giữ và mở rộng thay vì thay bằng cơ chế mới.
- Không áp dụng: dùng company/record rules làm ranh giới tenant cho plugin không tin cậy. Với open-erp, tenant isolation phải do DB (role/schema/database/RLS) bảo đảm, không chỉ ở code.

### 3.2. B-S21-02 — Frappe/ERPNext: site-per-tenant, database riêng

**Nguồn đã đọc:** Frappe Framework — Sites.

**Mô hình:** mỗi site là một tenant, "A site has its own database"; site có thư mục riêng trong `sites/` chứa `site_config.json`, `private`, `public`, `locks`, `task-logs`; `common_site_config.json` cho cấu hình chung. `apps.txt` ở cấp bench liệt kê app; app phải có trong danh sách trước khi "installed on a site". Request được route theo `Host` hoặc `X-Frappe-Site-Name`; có thể ép site bằng `bench --site ... serve` hoặc `bench use ...`.

**Truy cập dữ liệu:** app Frappe được cài theo site và chạy trong bench; tài liệu trang site không mô tả chi tiết lớp ORM/process hay credential riêng cho từng app; site context quyết định database. Đây vẫn là mô hình app tin cậy trong cùng runtime.

**Cô lập:** DB-per-site là ranh giới vật lý mạnh; nhưng app chạy trong cùng process có thể giữ cấu hình nhiều site nếu runtime cho phép. Cần kiểm soát credential/connection theo site.

**Migration:** app cài theo site; bench quản lý app; trang không mô tả chi tiết migration từng site. Bài học là **app lifecycle gắn với site**, không phải toàn bộ bench.

**Bài học áp dụng cho open-erp:**

- Áp dụng: DB-per-tenant (Q2 phương án C) là mô hình đã được dùng thực tế cho ERP self-host; phù hợp tenant lớn/on-prem.
- Áp dụng: connection routing theo tenant phải dựa trên tenant đã xác thực, không dựa trên host/header client nếu header có thể giả.
- Không áp dụng: sao chép nguyên mô hình bench/site vì open-erp có tenant ledger, RLS và plugin manifest riêng; chỉ dùng làm đối chứng về DB-per-tenant và app-per-site.

### 3.3. B-S21-03 — Tryton: server module in-process, nhiều database

**Nguồn đã đọc:** Tryton Server index; Configuration file; How to setup a database.

**Mô hình:** Tryton Server là "main application" cùng client; cấu hình `[database] uri` theo RFC 3986, `[database] list` cho phép liệt kê database, `default_name` chọn database mặc định; `minconn`/`maxconn` mặc định 1/64 mỗi tiến trình; `timeout` đóng connection idle sau 1800 giây.

**Truy cập dữ liệu:** module nạp trong server; model layer cung cấp ORM/field/domain/access rights; tài liệu không mô tả cơ chế cấp credential riêng cho module. Đây là mô hình module tin cậy trong cùng server.

**Cô lập:** tài liệu dùng khái niệm database, không dùng "tenant"; mỗi database có admin/user và bộ module riêng. Có thể xem mỗi database là một đơn vị cô lập vận hành, nhưng **nguồn không tuyên bố** đây là mô hình multi-tenant chính thức.

**Migration:** `trytond-admin -c <config> -d <database> --all` khởi tạo database và nâng cấp module; tài liệu cảnh báo phải **backup trước** vì database bị sửa trực tiếp; cài module bằng `-u <module> --activate-dependencies` hoặc client; thêm ngôn ngữ bằng `--all -l`.

**Bài học áp dụng cho open-erp:**

- Áp dụng: DB-per-tenant khả thi nhưng migration/backup từng database là gánh nặng; open-erp phải có orchestrator và health trước khi nhân DB.
- Áp dụng: cần tách "database admin" khỏi "application user"; Tryton phân biệt user database trong URI với user `admin` của ứng dụng.
- Không áp dụng: giả định mỗi database tự cô lập plugin; vẫn cần schema/role trong DB nếu nhiều plugin dùng chung database.

### 3.4. B-S21-04 — PostgreSQL: RLS, role và function security

**Nguồn đã đọc:** PostgreSQL Row Security Policies; Database Roles; CREATE FUNCTION.

**RLS (trang 5.10):**

- RLS là lớp bổ sung cho quyền SQL, không thay thế `GRANT`.
- `ENABLE ROW LEVEL SECURITY`; không có policy thì **default deny**.
- Table owner thường bypass; `FORCE ROW LEVEL SECURITY` buộc owner chịu policy. Superuser và role `BYPASSRLS` **luôn bypass**, kể cả khi `FORCE`.
- Policy `USING` cho row hiện có; `WITH CHECK` cho row mới; policy permissive kết hợp `OR`, restrictive kết hợp `AND`.
- `TRUNCATE`/`REFERENCES` không bị RLS; unique/FK luôn bypass RLS, có thể tạo covert channel.
- `current_setting(..., true)` trả `NULL` khi chưa set → so sánh không đúng → 0 dòng/không ghi được: fail-closed.

**Role (trang Database Roles):**

- PostgreSQL quản lý quyền bằng role; role có thể là user, group hoặc cả hai; role có thể sở hữu object và grant quyền; membership cho phép dùng quyền của role khác.
- Các thuộc tính quan trọng: `LOGIN/NOLOGIN`, `SUPERUSER/NOSUPERUSER`, `CREATEDB/NOCREATEDB`, `CREATEROLE/NOCREATEROLE`, `INHERIT/NOINHERIT`, `BYPASSRLS/NOBYPASSRLS`, `CONNECTION LIMIT`, `VALID UNTIL`.
- Thực hành least privilege: role nhóm `NOLOGIN`, grant quyền tối thiểu, hạn chế `SUPERUSER`, thu hồi quyền mặc định trên `public`.

**Function security (trang CREATE FUNCTION):**

- `SECURITY INVOKER` (mặc định) chạy bằng quyền người gọi; `SECURITY DEFINER` chạy bằng quyền owner.
- `SECURITY DEFINER` phải đặt `search_path` an toàn, loại schema do user không tin cậy ghi được; đặt `pg_temp` cuối; tham chiếu object đầy đủ schema.
- `EXECUTE` mặc định grant cho `PUBLIC`; phải `REVOKE ALL ... FROM PUBLIC` và `GRANT EXECUTE` chọn lọc; tạo function và grant trong cùng transaction.
- Không dùng `SECURITY DEFINER` cho plugin nhận SQL động tùy ý, vì người gọi sẽ thực thi được mọi thứ owner làm được.

**Bài học áp dụng cho open-erp:**

- Shared DB + RLS (Q2 phương án A) chỉ an toàn khi: role app không owner, không `BYPASSRLS`, `FORCE RLS`, policy đúng, GUC set trong transaction, test cross-tenant thật.
- Với plugin có SQL tự do, **không dựa duy nhất vào GUC**: custom GUC có thể bị chính plugin set. Cần role-per-tenant/database hoặc policy dựa trên `current_user`/bảng ánh xạ.
- `SECURITY DEFINER` chỉ dùng cho API hẹp/allowlist, không cho SQL động; đây là pattern "plugin sandbox" ở tầng DB.
- Role NOLOGIN + `SET LOCAL ROLE` phù hợp in-process; container cần login credential ngắn hạn/secret mount.

### 3.5. B-S21-05 — Azure: shared, sharded, dedicated database

**Nguồn đã đọc:** Azure Architecture Center — Architectural Approaches for Storage and Data in Multitenant Solutions (cập nhật 2026-11-19).

**Nội dung chính:**

- Shared multitenant database: mật độ tenant cao, chi phí thấp, quản lý đơn giản; nhưng có giới hạn scale, noisy neighbor, khó tùy biến schema theo tenant, khó đáp ứng yêu cầu backup/availability/vị trí dữ liệu riêng.
- Sharding: nhiều database, mỗi shard chứa một hoặc nhiều tenant; scale tốt nhưng routing phức tạp, khó tùy biến theo tenant/khóa mã hóa riêng.
- Dedicated database per tenant: cô lập dữ liệu, có thể tùy biến; chi phí cao hơn, cần tự động hóa provisioning/management.
- RLS: có thể cung cấp cô lập bảo mật trong shared DB, nhưng phức tạp để thiết kế/triển khai/test/bảo trì; cần propagate identity/tenant vào datastore mỗi query; nhiều giải pháp không dùng RLS vì độ phức tạp.
- Antipattern: table-per-tenant, column-level tenant customization, manual schema changes, version dependency; nên dùng bảng multitenant chung có cột tenant hoặc DB riêng, migration tự động, track schema version, app tương thích ít nhất một phiên bản schema trước.

**Bài học áp dụng cho open-erp:**

- Áp dụng: mô hình hybrid/tiered (Q2 phương án E) là hướng dài hạn; shared cho tenant nhỏ, dedicated cho tenant lớn; registry routing và fail-closed.
- Áp dụng: không table-per-tenant; không sửa schema riêng cho một tenant; migration phải tự động và version-aware.
- Áp dụng: RLS không miễn phí; phải có test và vận hành chuyên biệt. Nếu chọn A, phải tính chi phí này.
- Không áp dụng: copy nguyên mô hình Azure vì open-erp self-host PostgreSQL, không có elastic pool/PaaS; nhưng trade-off tương tự.

### 3.6. B-S21-06 — HashiCorp Vault: credential động, TTL, thu hồi

**Nguồn đã đọc:** Vault Database Secrets Engine.

**Nội dung chính:**

- Vault tạo tài khoản DB theo từng role; ứng dụng không cần lưu credential cố định; mỗi dịch vụ dùng tài khoản riêng, thuận tiện audit.
- Credential gắn lease, có TTL và có thể gia hạn; hết hạn thì Vault thu hồi, tài khoản mất hiệu lực.
- Static roles ánh xạ 1:1 với user DB; Vault xoay password theo `rotation_period` hoặc cron, có `rotation_window`; retry nền đến khi thành công hoặc hết cửa sổ.
- Password policy; least privilege: user Vault riêng, giới hạn quyền DB và creation statements theo role; credential ngắn hạn giảm phạm vi ảnh hưởng khi lộ.

**Bài học áp dụng cho open-erp:**

- Áp dụng: credential plugin nên ngắn hạn, thu hồi được, không nằm trong manifest/image/log; Core có thể cấp động thay vì lưu password cố định.
- Áp dụng: mỗi `(tenant, plugin)` nên có role/credential riêng; audit việc cấp/thu hồi.
- Không áp dụng ngay: Vault là dịch vụ nặng, không phù hợp mặc định on-prem nhẹ; Q4 có thể chọn Core-issued short-lived credential hoặc K8s Secret cho on-prem, Vault cho SaaS lớn.

## 4. Bài học áp dụng theo nhóm Sprint 21

| Nhóm | Bài học chính | Nguồn |
| :--- | :--- | :--- |
| G1. Mô hình kết nối | Plugin in-process dùng ORM trực tiếp khả thi trong trust domain; DB-per-tenant/site là mô hình đã được dùng thực tế; connection routing phải dựa trên tenant đã xác thực. | B-S21-01, B-S21-02, B-S21-03 |
| G2. Cô lập và bảo mật | RLS/role là lớp DB bắt buộc nếu shared; không dựa duy nhất vào GUC; DB-per-tenant cho cô lập vật lý; credential ngắn hạn/thu hồi. | B-S21-04, B-S21-05, B-S21-06 |
| G3. Schema và migration | Migration gắn với phiên bản/module; phải backup trước; không manual schema change; track schema version; tránh version dependency. | B-S21-01, B-S21-03, B-S21-05 |
| G4. Giao thức và tương thích | Không có nguồn nào bỏ hoàn toàn kênh trung gian khi còn plugin chưa chuyển đổi; mô hình thực tế thường giữ app lifecycle + DB trực tiếp song song. | B-S21-01, B-S21-02 |
| G5. Vận hành và kiểm chứng | Nhiều DB/schema làm backup/migration/health phức tạp; phải tự động hóa; RLS cần test chuyên biệt; credential phải audit. | B-S21-04, B-S21-05, B-S21-06 |

## 5. Điều không áp dụng hoặc cần xác minh

- Không áp dụng nguyên mẫu hiệu năng/chi phí từ tài liệu bên ngoài; mọi ngưỡng phải đo trên môi trường open-erp tại DES/QA.
- Không kết luận Odoo/Frappe/Tryton "an toàn cho plugin độc hại": tài liệu của họ mô tả module/app tin cậy trong cùng runtime, không mô tả sandbox đối kháng.
- Chưa xác minh phiên bản PostgreSQL production, PgBouncer và driver JDBC; các khuyến nghị RLS/role cần kiểm tra phiên bản thực tế.
- Chưa xác minh Vault/K8s Secret có sẵn trong môi trường on-prem; Q4 quyết định.
- Chưa xác minh chi phí vận hành DB-per-tenant/(tenant, plugin) trên hạ tầng thật; cần số liệu từ ops trước khi chọn C/D.
- Chưa xác minh Odoo upgrade script/migration chi tiết; trang manifest đã đọc không mô tả, nên không dùng làm căn cứ.
- Chưa xác minh Frappe credential per site; trang site đã đọc chỉ mô tả cấu hình/file/backup theo site.

## 6. Danh mục nguồn và trạng thái truy cập

Truy cập ngày **2026-12-08**. Đường dẫn có thể thay đổi theo phiên bản tài liệu.

| Mã | URL | Trạng thái |
| :--- | :--- | :--- |
| B-S21-01 | https://www.odoo.com/documentation/18.0/developer/reference/backend/orm.html | Truy cập được; đã đọc phần ORM |
| B-S21-01 | https://www.odoo.com/documentation/18.0/developer/reference/backend/module.html | Truy cập được; đã đọc manifest |
| B-S21-01 | https://www.odoo.com/documentation/18.0/applications/general/companies/multi_company.html | Truy cập được; đã đọc multi-company |
| B-S21-02 | https://docs.frappe.io/framework/user/en/basics/sites | Truy cập được; đã đọc site model |
| B-S21-03 | https://docs.tryton.org/en/latest/server/index.html | Truy cập được; mục lục server |
| B-S21-03 | https://docs.tryton.org/en/latest/server/topics/configuration.html | Truy cập được; đã đọc cấu hình database |
| B-S21-03 | https://docs.tryton.org/en/latest/server/topics/setup_database.html | Truy cập được; đã đọc setup/upgrade database |
| B-S21-04 | https://www.postgresql.org/docs/current/ddl-rowsecurity.html | Truy cập được; đã đọc RLS |
| B-S21-04 | https://www.postgresql.org/docs/current/user-manag.html | Truy cập được; đã đọc role/membership/attributes |
| B-S21-04 | https://www.postgresql.org/docs/current/sql-createfunction.html | Truy cập được; đã đọc SECURITY DEFINER/search_path/EXECUTE |
| B-S21-05 | https://learn.microsoft.com/en-us/azure/architecture/guide/multitenant/approaches/storage-data | Truy cập được; đã đọc shared/sharded/dedicated/RLS |
| B-S21-06 | https://developer.hashicorp.com/vault/docs/secrets/databases | Truy cập được; đã đọc dynamic/static roles, TTL/rotation |

### 6.1. Nguồn không truy cập được hoặc không dùng

| URL dự kiến | Kết quả | Xử lý |
| :--- | :--- | :--- |
| https://docs.aws.amazon.com/whitepapers/latest/multi-tenant-saas-storage-strategies/silo-pool-bridge-models.html | Trả về nội dung SaaS Lens, không phải trang silo/pool/bridge như dự kiến | **Không dùng**; thay bằng Azure Architecture Center (B-S21-05) |
| https://ofbiz.apache.org/apache-ofbiz-project-overview.html | HTTP 404 | Không dùng |
| https://ofbiz.apache.org/developers.html | Trang cài đặt/dev, không mô tả multi-tenant/DB isolation | Không dùng làm căn cứ |
| https://docs.tryton.org/en/latest/server.html | HTTP 404 | Đã dùng `/server/index.html` và các trang con |
| https://www.odoo.com/documentation/18.0/developer/tutorials/server_framework_101.html | Chỉ là mục lục, không đủ nội dung | Đã dùng ORM/module reference thay thế |

## 7. Kết luận đối chuẩn (đề xuất, không phải quyết định)

1. Không có mô hình nào vừa **cô lập mạnh**, vừa **rẻ**, vừa **đơn giản vận hành**. Đây là trade-off phải do người dùng chọn tại Q2.
2. Nếu giữ shared DB, **B (schema-per-tenant, plugin) là mô hình gần hiện trạng và ít rủi ro chuyển đổi nhất**; A (shared schema + RLS) rẻ hơn nhưng không an toàn cho plugin không tin cậy nếu chỉ dựa vào GUC.
3. Nếu cần cô lập vật lý, **C (DB-per-tenant)** là bước trung gian hợp lý; **D (DB-per-(tenant, plugin))** chỉ nên cho số ít tenant/yêu cầu pháp lý vì chi phí vận hành.
4. **E (hybrid)** là hướng dài hạn cho SaaS, nhưng không nên là bước đầu khi chưa có registry routing và tự động hóa migration/backup.
5. Bất kể mô hình nào, **credential ngắn hạn/thu hồi được, audit, quota connection, backup/restore và test cross-tenant trên PostgreSQL thật** là điều kiện bắt buộc.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | BA đối chuẩn 6 nhóm nguồn thật (Odoo, Frappe/ERPNext, Tryton, PostgreSQL, Azure, Vault); ghi URL/ngày truy cập; nêu nguồn không truy cập được; rút bài học theo G1–G5 | `sdlc-ba` theo [HANDOFF-S21-001](../01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md) 1.0; desk research 2026-12-08; chưa review độc lập |
