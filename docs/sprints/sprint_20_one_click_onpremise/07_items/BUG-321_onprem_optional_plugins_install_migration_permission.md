# BUG-321 — Plugin tùy chọn trong bundle (attendance, document-template, in-app-notification, office-webapp) không cài được: migration lỗi `permission denied for schema`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-321 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — 4/9 plugin đóng trong bundle in-process luôn ở `NOT_INSTALLED`; tenant admin bấm/ gọi install nhận **500**; `setup/plugins/retry` không khắc phục; state đứng ở `TENANT_READY` / **Open** |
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
