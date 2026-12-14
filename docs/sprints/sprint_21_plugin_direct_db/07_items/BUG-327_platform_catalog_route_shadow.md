# BUG-327 — Platform catalog route literal chiếm subtree, mode API/credential endpoint 404

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-327 / Bug / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Resolved** — developer đã tách route + regression test PASS (HANDOFF-S21-026); **QA retest độc lập 2026-12-09 PASS** (`PlatformCatalogRouteTest` 4/4; catalog + employee mode 200; detail/installations 200; fanout giữ URL; sync route giữ URL tĩnh) — xem §6; TASK-611 runtime 9/9 vẫn Blocked bởi TASK-625/626/627, không phải lỗi route |
| Owner / phát hiện | `sdlc-developer` / PM-ops qua HANDOFF-S21-021 (local V11 runtime) |
| Môi trường / baseline | `develop` `86198b68` + working tree Sprint 21; bundle V11 build từ source; DB riêng `openerp_s21v11` 11.0.4; HTTP 18088 |
| Liên quan | TASK-611, AC-S21-13; TASK-617 (catalog platform API); `S21-021_06_mode_rollout.log`; `PlatformCatalogFanoutResource`; `PluginDbPlatformCredentialResource` |

## 1. Tóm tắt

`PlatformCatalogFanoutResource` khai báo `@Path("/api/v1/platform/plugins/catalog")` — một literal path chiếm toàn bộ subtree `/api/v1/platform/plugins/catalog/**`. Vì vậy `PluginDbPlatformCredentialResource` với `@Path("/api/v1/platform/plugins/{pluginKey}")` không bao giờ match khi `pluginKey=catalog`; mọi request mode/credential của catalog trả `404 NOT_FOUND`. Các endpoint platform catalog cũ (`GET /api/v1/platform/plugins/catalog`, `/installations`) cũng 404 trong runtime drill.

## 2. Tái hiện

1. Dựng local V11 (HANDOFF-S21-021), tenant `815326cf…`, 9 plugin ACTIVE, credential/binding APPLIED.
2. Gọi `POST /api/v1/platform/plugins/catalog/tenants/{tenantId}/data-access-mode` với body `GATEWAY`/`SHADOW_READ`/`DIRECT` và platform SUPER_ADMIN.
3. Kỳ vọng: 200/409 preflight như 8 plugin còn lại. Thực tế: **404 `NOT_FOUND`** ở cả 4 lần; credential ISSUE vẫn 200 vì endpoint khác path.
4. Encode `%63atalog`/biến thể vẫn 404. Evidence `08_testing/evidence/logs/S21-021_06_mode_rollout.log` (mục `plugin=catalog`).

## 3. Nguyên nhân

JAX-RS/RESTEasy chọn literal `/catalog` trước template `/{pluginKey}`; class `PlatformCatalogFanoutResource` chiếm subtree và không có route riêng cho catalog trong resource platform mới. TASK-611 test dùng plugin key tổng hợp nên không phát hiện.

## 4. Hướng xử lý đề xuất

- Tách literal catalog khỏi namespace `/{pluginKey}` (ví dụ đổi base path fanout sang `/api/v1/platform/plugin-catalog/**` hoặc thêm route catalog tường minh trong `PluginDbConnectionResource`/`PluginDbPlatformCredentialResource`).
- Giữ backward compatibility endpoint cũ nếu đang dùng; thêm test HTTP cho `catalog` + `employee` trên cùng runtime.
- Không hạ AC-S21-13; sau fix chạy lại mode rollout catalog + rollback GATEWAY, QA retest trong `TR-S21-001`.

## 5. Xử lý (HANDOFF-S21-026)

- **Bỏ literal shadow:** xóa `PlatformCatalogFanoutResource` (không còn class `@Path("/api/v1/platform/plugins/catalog")`); hai endpoint `POST /api/v1/platform/plugins/catalog/fanout` và `POST /api/v1/platform/plugins/catalog/tenants/{tenantId}/sync` chuyển nguyên URL sang `PlatformPluginAdminResource` (`@Path("/api/v1/platform/plugins")`, method `@Path("/catalog/fanout")`, `@Path("/catalog/tenants/{tenantId}/sync")`), vẫn platform guard + audit như cũ. Nhờ vậy template `/{pluginKey}` của `PluginDbPlatformCredentialResource` match `pluginKey=catalog` trở lại; các endpoint detail/installations cũng vào đúng resource.
- **Không đổi contract:** URL, method, body, response, quyền của fanout/sync giữ nguyên; không cần migration.
- **Regression test:** `PlatformCatalogRouteTest` (HTTP, PostgreSQL/Redis thật) — catalog `data-access-mode` 200, employee `data-access-mode` 200, catalog detail/installations 200, fanout giữ URL và đi tới service (trả `PLUGIN_NOT_INSTALLED` do fixture chưa cài system tenant, không phải routing 404). **PASS 4/4** tại `S21-026_06_failed_tests_retry.log`; có mặt trong full targeted suite `S21-026_07_core_targeted_suite_clean.log`.
- **Chưa làm:** chưa chạy lại local V11 rollout thật cho catalog (môi trường/DB riêng chưa dựng lại); QA cần retest mode rollout catalog + rollback GATEWAY trong `TR-S21-001` trước khi đóng bug. TASK-611 vẫn giữ runtime 8/9 + BUG-327 resolved-chờ-QA.

## 6. QA verdict — TR-S21-001 1.4 (2026-12-09)

- **Kết quả: Resolved (QA).** Retest độc lập trên `develop` `86198b68` + working tree Sprint 21, PostgreSQL 16.16/Redis 7.2 thật, DB disposable `openerp_qa_s21_14`, HTTP test port 18096; không H2/mock.
- `PlatformCatalogRouteTest` **4/4 PASS**:
  - `POST /api/v1/platform/plugins/catalog/tenants/{tenantId}/data-access-mode` body `GATEWAY` → **200** `PLUGIN_DB_MODE_UPDATED` (`data.mode=GATEWAY`).
  - `POST /api/v1/platform/plugins/employee/tenants/{tenantId}/data-access-mode` → **200** (không regression).
  - `GET /api/v1/platform/plugins/catalog` và `/catalog/installations` → **200**.
  - `POST /api/v1/platform/plugins/catalog/fanout` giữ URL và tới service: **404 `PLUGIN_NOT_INSTALLED`** (mã nghiệp vụ, không phải routing 404).
- `POST /api/v1/platform/plugins/catalog/tenants/{tenantId}/sync` được xác nhận cùng resource `PlatformPluginAdminResource` (`@Path("/catalog/tenants/{tenantId}/sync")`), không còn `PlatformCatalogFanoutResource`/literal shadow; **không chạy HTTP riêng** vì fixture không cài catalog trên system tenant — ghi giới hạn, không phải lỗi.
- **Chưa chạy lại local V11 full rollout catalog** (môi trường riêng theo HANDOFF-S21-021); TASK-611/AC-S21-13 vẫn **Blocked** bởi TASK-625/626/627 (DIRECT read/write 9 plugin). Bug route không còn là blocker.
- Evidence: `08_testing/evidence/logs/35-qa-s21-1.4-core-crossplugin.log`, `37-qa-s21-1.4-bug327.log`; TR-S21-001 1.4 §4.4.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-09 | PM tạo bug từ local V11 runtime drill; catalog mode API 404, 8/9 plugin còn lại PASS | HANDOFF-S21-021; `S21-021_06_mode_rollout.log`; TASK-611 0.5 |
| 0.2 | 2026-12-09 | Developer HANDOFF-S21-026: xóa `PlatformCatalogFanoutResource`, chuyển fanout/sync sang `PlatformPluginAdminResource` giữ nguyên URL; `PlatformCatalogRouteTest` **PASS 4/4** (catalog + employee mode, detail/installations, fanout); chuyển **Fixed — In Review** (không tự Resolved), QA retest `TR-S21-001` pending | HANDOFF-S21-026 1.0; `S21-026_06/07`; TASK-611 0.6 |
| 0.3 | 2026-12-09 | QA retest độc lập TR-S21-001 1.4: `PlatformCatalogRouteTest` **4/4 PASS** trên DB disposable/Redis thật; catalog + employee mode 200, detail/installations 200, fanout URL tới service, sync route giữ URL tĩnh; chuyển **Resolved** (QA verdict); TASK-611 9/9 DIRECT runtime vẫn Blocked bởi TASK-625/626/627 | TR-S21-001 1.4; logs `35-qa-s21-1.4-core-crossplugin.log`, `37-qa-s21-1.4-bug327.log` |
