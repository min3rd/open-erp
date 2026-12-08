# BUG-317 — In-process gate bỏ roles/permissions của Bearer token; API plugin trả 403 cho người dùng thường

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-317 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **Medium** — có workaround bằng plugin session token (`/api/v1/plugins/session-token` + `X-Plugin-Token`), nhưng client dùng Bearer trực tiếp (shared service/mobile) bị 403 / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1; low-priv 403 Not Run)** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.0) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 / Docker 29.6.2; image diagnostic glibc; PostgreSQL 16.16, Redis 7.2 |
| Input / dependency / write scope | `AC-S20-05`, `AC-S20-06`, `AC-S20-12`; `DES-ARCH-S20-002` D-03 / `TASK-591` / `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/runtime/PluginInProcessGateFilter.java` |

## 1. Hiện tượng và hệ quả

`PluginInProcessGateFilter.authenticate` xử lý Bearer access token bằng cách chỉ lấy `tenant_id`/`sub`:

```java
return new Identity(token.tenantId(), token.userId(), Set.of(), Set.of(), Set.of(), Set.of(), false);
```

Roles, role ids, permissions và branch ids của token bị thay bằng tập rỗng trước khi set `PERMISSIONS_PROPERTY` cho plugin. Kết quả: một user có permission `catalog:item:read` trong access token vẫn bị plugin trả **403** `IAM_PERMISSION_DENIED_FUNCTIONAL` khi gọi qua `/api/v1/plugins/runtime/catalog/...` bằng `Authorization: Bearer`. Cùng token đó gọi Core `/api/v1/plugins/inprocess/inventory` (permission `core:plugin:read`) trả 200.

Workaround hiện có: `POST /api/v1/plugins/session-token` cấp `PLUGIN_RUNTIME` token mang đủ 96 permission; dùng `X-Plugin-Token`/`plugin_token` thì catalog API trả 200. Tuy vậy, bất kỳ client nào dùng trực tiếp Bearer (shared `CatalogService` ở mobile, tích hợp ngoài, test API) đều bị 403 dù có quyền.

## 2. Tái hiện

1. Start bundle in-process trên PostgreSQL/Redis thật; đăng ký tenant + login admin (image glibc).
2. Xác nhận access token có `catalog:item:read` (decode payload) và `GET /api/v1/plugins/inprocess/inventory` bằng Bearer → 200.
3. `GET /api/v1/plugins/runtime/catalog/api/v1/catalog/types` cùng Bearer → **403** `IAM_PERMISSION_DENIED_FUNCTIONAL`, `required_permission=catalog:item:read`.
4. `POST /api/v1/plugins/session-token` body `{"plugin_key":"catalog"}` → 200, token `PLUGIN_RUNTIME` 96 permission.
5. Gọi lại catalog types với `X-Plugin-Token: <plugin token>` → **200**.

## 3. Actual và expected

- **Actual:** Bearer path luôn mang permission rỗng → plugin API 403 dù token có quyền.
- **Expected:** Bearer path giữ roles/permissions (và branch ids) từ verified token như plugin runtime token, hoặc gate/plugin filter rehydrate quyền từ Core trước khi enforce; không thay đổi hành vi `plugin_token`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA TR-S20-001 1.0 / `8281238e` + working tree / image diagnostic glibc + PostgreSQL sạch | Bearer có `catalog:item:read` → plugin types 403; cùng token Core inventory 200; plugin_token → 200 | **Fail — Open** | `logs/sprint20-qa/catalog-types-A2.out`, `inventory-A2.json`, `catalog-types-A3.out`; QA 2026-12-08 |
| Lần 2 / QA `TR-S20-001` **1.1** / D2 rebuild / image `openerp-backend-onprem:qa2` | Bearer admin (96 permission, có `catalog:item:read`) → `GET /plugins/runtime/catalog/api/v1/catalog/types` **200**; không token → **401**; plugin runtime token `X-Plugin-Token` → **200**; Core inventory Bearer → 200. Low-priv user 403 chưa tạo được (chưa có user thiếu quyền) — **Not Run** | **Pass (Bearer/gate) — Done (QA)** | `logs/s20qa2/catalog-bearer.json`, `catalog-notoken.json`, `session-token.json`, `catalog-plugintoken.json`, `inventory.json`; QA 2026-12-08 |

Yêu cầu sửa:
- Giữ roles/permissions/branch ids từ `AccessTokenVerifier.VerifiedAccessToken` trong `Identity` của Bearer path; thêm test gate/permission cho Bearer.
- QA retest: Bearer user token gọi catalog CRUD/form/workflow → 200/201 đúng quyền; plugin_token vẫn 200; cross-tenant vẫn 0 dòng.

## 5. Bàn giao

Files: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/runtime/PluginInProcessGateFilter.java`, test liên quan. Không commit; QA retest trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Verified token | `VerifiedAccessToken` giữ `permissions` (xử lý `JsonString`/array claim) |
| Gate Bearer | `PluginInProcessGateFilter` truyền roles + permissions vào `Identity`, không còn `Set.of()` |
| Matrix | Bearer admin `catalog:item:read` → catalog types **200**; không token → **401**; plugin runtime token (`X-Plugin-Token`) → **200** |
| Còn lại | 403 với user thiếu quyền chưa chạy (chưa có user low-privilege trong DB D2) — **Not Run**, QA bổ sung |

Evidence: `logs/sprint20-d2/catalog-types-bearer.out`, `session-token.json`, `catalog-types-plugintoken.out`.
