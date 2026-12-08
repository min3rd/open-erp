# BUG-321 — Plugin tùy chọn trong bundle (attendance, document-template, in-app-notification, office-webapp) không cài được: migration lỗi `permission denied for schema`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-321 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — 4/9 plugin đóng trong bundle in-process luôn ở `NOT_INSTALLED`; tenant admin bấm/ gọi install nhận **500**; `setup/plugins/retry` không khắc phục; state đứng ở `TENANT_READY` / **Done (QA) — retest D3 Pass** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.1) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 (D2) / PostgreSQL 16.16 `qa2-postgres`; image `openerp-backend-onprem:qa2`; tenant `de8c756a-4ca3-4cfd-9e76-b9a29a125ee9` |
| Input / dependency / write scope | `AC-S20-06`, `AC-S20-12`; `src/backend/.../plugin/data/PluginMigrationExecutor.java`, `PluginLifecycleService.java`, `Old: PluginTenantBootstrapService.java`; `plugins/{attendance,document-template,in-app-notification,office-webapp}/migrations/**` |

## 1. Hiện tượng và hệ quả

Sau first-run, `GET /api/v1/plugins/inprocess/inventory` trả 9 plugin nhưng chỉ 5 `ACTIVE` (`catalog`, `employee`, `form`, `org-structure`, `workflow`). Bốn plugin tùy chọn còn lại (`attendance`, `document-template`, `in-app-notification`, `office-webapp`) ở `NOT_INSTALLED`.

Gọi `POST /api/v1/tenant/plugins/attendance/install` (quyền `core:plugin:install` của `TENANT_ADMIN`) trả **500 INTERNAL_SERVER_ERROR**. Log backend:

```
PluginMigrationExecutor ... Plugin migration failed plugin=attendance version=1.0.2
schema=tenant_de8c756a_attendance: ERROR: permission denied for schema tenant_de8c756a_attendance
...
PLUGIN_DATA_MIGRATION_FAILED
```

`POST /api/v1/setup/plugins/retry` trả 200 nhưng `plugins_pending=true`, 4 plugin vẫn `NOT_INSTALLED`. Như vậy mặc dù 4 plugin được đóng trong bundle in-process (đúng kiến trúc), khách hàng **không thể bật** chúng trên bản on-premise. `PluginProvisioningService` cố ý chỉ entitlement các default `locked=false` (không auto-install), nhưng đường cài thủ công bị chặn bởi lỗi migration quyền schema.

## 2. Tái hiện

1. DB sạch + first-run đã hoàn tất (1 BUSINESS + 1 TENANT_ADMIN); backend `/q/health/ready` 200.
2. `GET /api/v1/plugins/inprocess/inventory` với Bearer admin → 9 item; 4 item `NOT_INSTALLED`.
3. `POST /api/v1/tenant/plugins/attendance/install` với Bearer admin (`core:plugin:install`) body `{}` → `500 INTERNAL_SERVER_ERROR`.
4. Log backend: `PluginMigrationExecutor` báo `permission denied for schema tenant_de8c756a_attendance`.
5. SQL: schema `tenant_de8c756a_attendance` tồn tại, **0 bảng**; `tenant_de8c756a_catalog` (plugin locked, cài qua onboarding) có 7 bảng.

## 3. Actual và expected

- **Actual:** 4/9 plugin bundle không thể cài; install trả 500; retry không đổi; state `TENANT_READY`, `plugins_pending=true`.
- **Expected:** tenant admin cài được mọi plugin có trong bundle; migration tạo bảng trong schema tenant; plugin chuyển `ACTIVE`; hoặc nếu optional plugin cố ý không cài tự động, phải có đường enable hoạt động và state/UX phản ánh đúng.

## 4. Retest / evidence

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA `TR-S20-001` 1.1 / D2 build / `qa2-postgres` / image `openerp-backend-onprem:qa2` | inventory 9 item: 5 ACTIVE + 4 NOT_INSTALLED; `tenant/plugins/attendance/install` → 500; log `PluginMigrationExecutor ... permission denied for schema tenant_de8c756a_attendance` → `PLUGIN_DATA_MIGRATION_FAILED`; schema attendance 0 bảng; retry 200 nhưng vẫn pending / cài được, ACTIVE, state READY | **Open — Confirmed (Fail)** | `logs/s20qa2/inventory.json`, `logs/s20qa2/att-install.json`, `docker logs qa2-backend` (04:59:49), SQL `pg_namespace`/`pg_tables`; QA 2026-12-08 |

Ghi chú: D2 handoff ghi "4 default plugins pending do `PluginTenantBootstrapService` in-process bootstrap unreachable at startup". Retest độc lập cho thấy lỗi quan sát được là **migration quyền schema** khi cài ad-hoc, không chỉ bootstrap.

## 5. Yêu cầu sửa

- Sửa `PluginMigrationExecutor`/`PluginLifecycleService`: bảo đảm schema tenant mới được cấp `USAGE, CREATE` cho role migration **trước** khi chạy `CREATE TABLE` (hoặc migration chạy bằng owner/role có quyền), áp dụng cho cả cài ad-hoc lẫn provisioning.
- Kiểm tra lại đường `PluginTenantBootstrapService` (loopback in-process) sau khi migration thành công.
- Thêm test tích hợp: cài từng plugin tùy chọn trên tenant mới → `ACTIVE`, schema có bảng, bootstrap 200.
- Quyết định rõ với BA/Architect: 4 plugin tùy chọn phải `ACTIVE` mặc định hay chỉ entitlement; cập nhật AC-S20-06 cho khớp.

## 6. Bàn giao

Files: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, `.../service/PluginLifecycleService.java`, `.../service/PluginProvisioningService.java`, migration/grant liên quan. Không commit; QA retest trước Done.

## 7. D3 fix — 2026-12-08

| Hạng mục | Kết quả |
| :--- | :--- |
| Nguyên nhân gốc 1 (quyền schema) | `PluginMigrationExecutor` dùng `DataSource` trong request transaction; `TenantGucFilter` đã chạy `SET LOCAL ROLE openerp_app` nên DDL (`CREATE TABLE`/history) thực thi bằng role runtime, role này không có `CREATE` trên schema `tenant_<id8>_<plugin>` → `permission denied for schema`. Các plugin locked cài lúc onboarding chạy ngoài request nên không lỗi, giải thích đúng 5 ACTIVE / 4 NOT_INSTALLED. |
| Sửa gốc 1 | `PluginMigrationExecutor` mở **connection owner riêng** bằng `DriverManager` với `openerp.plugin.provisioning.username/password` (fallback datasource user), `RESET ROLE`, `autocommit=false`, chạy toàn bộ migration + history trong một transaction rồi commit/rollback. DDL không còn phụ thuộc role/GUC của request. `TenantDatasourceService` chuẩn hoá ownership schema (`ALTER SCHEMA ... OWNER TO` provisioning user) và grant `USAGE, CREATE` trước `CREATE TABLE`, xử lý schema tồn tại do role khác. |
| Nguyên nhân gốc 2 (manifest cũ) | Sau khi hết lỗi quyền, `document-template` lộ `PLUGIN_DATA_MIGRATION_CHECKSUM_MISMATCH:1.0.0`: `OnpremPluginCatalogSeeder` bỏ qua version đã tồn tại, nên manifest Flyway cũ (`sha256:39bc…`) vẫn được dùng trong khi file bundle có checksum `sha256:bb0b…`. |
| Sửa gốc 2 | `OnpremPluginCatalogSeeder` cập nhật manifest/distribution/permissions/entities/UI của version đã tồn tại từ bundle (bundle là nguồn sự thật on-prem); thêm `ensureSeeded()` idempotent và gọi từ `FirstRunBootstrap` trước first-run để bundle versions (catalog 1.0.10, employee 1.2.2, …) có mặt trước khi provisioning cài plugin mặc định. |
| Bootstrap in-process | Sau migration, `PluginTenantBootstrapService` gọi loopback `/api/v1/plugins/runtime/<key>/internal/tenant/bootstrap`; 404 được coi là "plugin không có endpoint bootstrap" và không chặn ACTIVE. |
| Test tích hợp | `mvn -f src/backend/pom.xml test -Dtest=OnpremOptionalPluginInstallTest,PluginMigrationExecutorTest` → `Tests run: 3, Failures: 0, Errors: 0` trên PostgreSQL/Redis thật. Test dựng tenant, cài 5 plugin mặc định rồi cài cả 4 plugin tùy chọn trong transaction có `SET LOCAL ROLE openerp_app`, kiểm schema có bảng. |
| E2E thật | Installer local `--fresh`: inventory 9 item ACTIVE (`attendance 1.0.2`, `catalog 1.0.10`, `document-template 1.0.0`, `employee 1.2.2`, `form 1.0.8`, `in-app-notification 1.0.10`, `office-webapp 1.0.0`, `org-structure 1.1.3`, `workflow 1.0.13`); SQL 9 schema tenant có 3–22 bảng, không 500. |
| Evidence | `logs/s20d3/backend-test-plugin-install.log`, `install-local.log`, `inventory.json`, `sql-evidence.txt`, `sql-plugin-schemas.txt`, `docker logs openerp-onprem-backend` (gitignored). |
| Trạng thái | Giữ **Open** cho QA retest; Developer không đánh Done. |

## 8. QA retest D3 — 2026-12-08 (TR-S20-001 1.2)

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Retest độc lập D3 / image `openerp-backend-onprem:1.0.0` build lại / `openerp-onprem-postgres` sạch / installer local một lệnh | Installer log `plugins: attendance ACTIVE`, `document-template ACTIVE`, `in-app-notification ACTIVE`, `office-webapp ACTIVE`, `9/9 ACTIVE`; `GET /api/v1/plugins/inprocess/inventory` 200, 9/9 `ACTIVE`; SQL `tenant_plugins` đủ 9 plugin ACTIVE với version bundle / không còn 4 plugin `NOT_INSTALLED`, không 500 | **Pass — Done (QA)** | `logs/s20qa3/install-local.log`, `inventory.json`, `inventory-summary.txt`, `sql-plugin-ledger.txt`; QA 2026-12-08 |
| Schema tenant sau cài | 9 schema `tenant_40ce8a5e_*` có bảng (attendance 22, catalog 7, document-template 17, employee 17, form 6, in-app-notification 3, office-webapp 4, org-structure 6, workflow 7) / migration tạo bảng thật | **Pass** | `logs/s20qa3/sql-plugin-schemas.txt`; QA 2026-12-08 |
| Ad-hoc API trên tenant thật | `POST /api/v1/tenant/plugins/in-app-notification/uninstall` 200 `PLUGIN_UNINSTALL_SUCCESS` status `UNINSTALLED`; `POST .../install` 200 `PLUGIN_INSTALL_SUCCESS` status `ACTIVE`; inventory cuối 9/9 ACTIVE / uninstall/install hoạt động, không 500 | **Pass** | `logs/s20qa3/ad-hoc-uninstall.json`, `ad-hoc-install.json`, `ad-hoc-final-inventory.txt`; QA 2026-12-08 |
| Regression tự động PostgreSQL/Redis thật | `OnpremOptionalPluginInstallTest` 1/1 Pass (cài 4 plugin tùy chọn trong transaction có `SET LOCAL ROLE openerp_app`, schema có bảng); `PluginMigrationExecutorTest` 2/2; tổng cụm 7/7 Pass | **Pass** | `logs/s20qa3/backend-test-targeted-rerun.log`; QA 2026-12-08 |

**Kết luận QA:** cả nguyên nhân quyền schema và manifest cũ đã được sửa; 9/9 plugin cài được trên tenant mới, ad-hoc API và test tích hợp Pass. Trạng thái **Done (QA)**.
