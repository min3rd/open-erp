# TASK-695 — W8 — Module admin UI: `/settings/modules`, `/platform/modules`, tenant module switch, i18n/ID/URL state/context menu/Desktop+Mobile

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-695 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-04, AC-S22-05 |
| depends_on / blocks | TASK-691, TASK-694 / TASK-697 |
| Write scope | `src/frontend/web/src/app/features/settings/modules/**`, `features/platform/modules/**`, `features/platform/tenants/module-switch-list.*`, `src/frontend/web/public/i18n/{vi,en}.json`, shared components bổ sung nếu thiếu |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W8 — Module admin UI: `/settings/modules`, `/platform/modules`, tenant module switch, i18n/ID/URL state/context menu/Desktop+Mobile

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | Developer triển khai W8 (module admin tenant/platform, tenant module switch, shared ID/context-menu/columns bổ sung, i18n vi/en), cập nhật bằng chứng build/kiểm chứng thực tế, chuyển **In Review / Testing** | DES-UI-S22-001 §5–§8; DES-API-S22-001 §3–§5; ADR-S22-005 |

## 4. Bàn giao của Developer (W8) — 2026-12-17

### 4.1. Tóm tắt triển khai

- **`/settings/modules` (tenant admin):** `ModuleAdminComponent` gọi `GET /api/v1/tenant/modules`; Data View dùng `@shared` `app-table` (sticky header/footer, chỉ cuộn body), `app-pagination`, `app-table-columns`, `app-sharp-input/select/button`, `app-badge`, `app-icon`, `app-drawer`, shared `ContextMenuComponent/Service`. Có filter/search/sort/page/column visibility/column order/page size đồng bộ URL 2 chiều (`q,status,platform,sort,page,size,cols,colOrder,drawer,module` — giữ F5/Back/Forward), chuẩn hóa giá trị không hợp lệ về mặc định. Context menu chuột phải + nút `module-admin-row-menu-<key>` (mobile bottom-sheet qua shared context menu, item ≥40px): Bật/Tắt, Xem chi tiết, Sao chép mã, Tải lại. Drawer route `?drawer=toggle&module=<key>` xác nhận bật/tắt, lỗi 409 dependency/conflict inline i18n theo `code` + `params`, 404/403/network i18n; `?drawer=detail&module=<key>` xem chi tiết (có stacked `?drawer=toggle.detail&module=<key>` nếu mở từ drawer xác nhận); `?drawer=filters` cho toolbar mobile. Toggle gọi `PUT /api/v1/tenant/modules/{moduleKey}` body `{status, expected_version}`; thành công toast `MODULE_ADMIN_SUCCESS_ENABLED/DISABLED` (params module), đóng drawer, cập nhật list, gọi `ModuleHostService.refreshManifest(true)` để cập nhật menu; 409 `MODULE_STATUS_CONFLICT` reload list; thiếu `core:module:manage` disable nút + tooltip `MODULE_ADMIN_NO_PERMISSION`; 403 GET hiển thị `module-admin-forbidden`. Trạng thái loading `module-admin-loading`, empty `module-admin-empty` + xóa lọc, error `module-admin-error` + retry `module-admin-retry`.
- **`/platform/modules` (platform admin, read-only):** `PlatformModuleAdminComponent` gọi `GET /api/v1/platform/modules`; cùng cơ chế Data View/URL state/context menu/drawer chi tiết (`?drawer=detail&module=<key>`), columns Module/Version/Phụ thuộc/Nền tảng/Thứ tự/Default enabled; không gọi toggle (DES-API không có `PUT /api/v1/platform/modules/{key}`). Toolbar/ID `platform-modules-*`, loading/empty/error/retry + drawer close theo DES-UI §6.
- **Platform tenant detail:** thêm `PlatformTenantModuleSwitchListComponent` (`features/platform/tenants/module-switch-list.component.*`) gọi `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[/{moduleKey}]`; gắn vào `tenant-quota-drawer` thay vị trí `plugin-switch-list` đã xóa (drawer quota có `shiftLeft` cho stacked drawer). URL state query params `moduleStatus`, `moduleDrawer`, `moduleKey`; context menu + drawer xác nhận/chi tiết; ID `platform-tenant-modules-*`; tự xóa các query param này khi mở/đóng drawer quota trong `tenant-list`.
- **Shared components (tương thích ngược):** `TableComponent` nhận `contextMenuPanelId`/`contextMenuAriaLabelKey`; `ContextMenuService/Component` nhận `panelId` theo lần mở, hiển thị bottom-sheet trên mobile (<640px) có safe-area và item ≥40px; `TableColumnsComponent` nhận `toggleIdPrefix`/`moveUpIdPrefix`/`moveDownIdPrefix`, `lockedColumns`, label i18n và disabled state; `SharpButtonComponent` nhận `title`; `SectionNavComponent` render `itemId` + `<itemId>-label` (menu `module-admin-menu-item`); `DrawerComponent` thêm safe-area padding bottom.
- **Route & placeholder:** `/settings/modules` → `ModuleAdminComponent` (guard `core:module:read` giữ nguyên), `/platform/modules` → `PlatformModuleAdminComponent`; xóa `features/module-admin/module-admin-placeholder.component.*`.
- **i18n:** thêm 62 key mới `MODULE_ADMIN_*` vào `src/frontend/web/public/i18n/{vi,en}.json` (tổng 66 key `MODULE_ADMIN_*` gồm 4 key W7; đủ vi/en; key lỗi/API `MODULE_*` đã có từ W7). Không emoji, không chuỗi tĩnh/aria-label/tooltip hardcode, không `console.error`, không native `fetch()`, không tham chiếu `/api/v1/plugins/**`.

### 4.2. File chính đã tạo / sửa / xóa

| Nhóm | Đường dẫn |
| :--- | :--- |
| Tạo | `src/frontend/web/src/app/features/settings/modules/{module-admin.component.ts,module-admin.component.html,module-admin-query.ts}`; `src/frontend/web/src/app/features/platform/modules/{platform-module-admin.component.ts,platform-module-admin.component.html}`; `src/frontend/web/src/app/features/platform/tenants/module-switch-list.component.{ts,html}`; `src/frontend/web/src/app/core/services/module-admin.service.ts` |
| Sửa | `src/frontend/web/src/app/app.routes.ts` (chỉ route `/settings/modules`, `/platform/modules`); `features/platform/tenants/{tenant-quota-drawer.component.ts,tenant-quota-drawer.component.html,tenant-list.component.ts}`; `src/frontend/shared/components/{table/table.component.ts,table-columns/*,context-menu/*,sharp-button/*,section-nav/*,drawer/drawer.component.ts}`; `src/frontend/web/public/i18n/{vi,en}.json` |
| Xóa | `src/frontend/web/src/app/features/module-admin/module-admin-placeholder.component.{ts,html}` (placeholder W7) |

### 4.3. Kiểm chứng thực tế

| Lệnh | Kết quả |
| :--- | :--- |
| `npm --prefix src/frontend/web run build -- --configuration production` | **PASS** — exit 0 (11.2s lần cuối; lazy chunks `module-admin-component` 39.98kB, `platform-module-admin-component` 27.44kB); cảnh báo có sẵn `initial` 885.33kB > 800kB warning, không lỗi |
| `node scripts/build-web-sme.mjs` | **PASS** — exit 0, 221.4s (lần chạy cuối sau khi thêm `panelAlign` cho cột trên mobile), `(10 module bundles merged)`; `dist/web/browser/index.html` + `i18n/{vi,en}.json` (có key `MODULE_ADMIN_HELP_TOOLTIP`) + đủ 10 `modules/<key>/main.js` (`catalog` 427.5kB, `org-structure` 335.2kB, `employee` 373.1kB, `form` 515.5kB, `workflow` 350.6kB, `attendance` 601.7kB, `document-template` 651.0kB, `in-app-notification` 271.9kB, `office-webapp` 2.73MB, `inventory` 421.7kB); warning ngân sách có sẵn (`office-webapp` 3.64MB > 3MB; `inventory` 1.00MB > 900kB; `web` initial > 800kB), không lỗi |
| `node scripts/check-i18n-parity.mjs` | **PASS** (non-strict, exit 0): web `vi` 100% missing=0 extra=0; `en` reference; mobile `vi` 100%. Các locale khác vẫn `INCOMPLETE` do baseline W7 (chỉ thêm key mới ở vi/en theo phạm vi). `--strict` chưa chạy/không yêu cầu ở W8 |
| `git status --porcelain plugins/*/src/main/resources/META-INF/resources` | **PASS** — chỉ còn 4 file `plugins/inventory/.../META-INF/resources/*` từ baseline Sprint 13; build không tạo thay đổi mới |
| Static checks (new files) | **PASS** — `ZERO_PLUGIN_RUNTIME_REFS`; không `console.error`; không native `fetch()`; không emoji trong template/i18n module; không text tiếng Việt hardcode trong TS; không `title`/`aria-label`/`placeholder` tĩnh không qua i18n; ID ổn định theo DES-UI §6 (`module-admin-*`, `platform-modules-*`, `platform-tenant-modules-*`, menu `module-admin-menu-item(-label)`, context menu items/panel, column toggles/moves, drawer/confirm/cancel/close) |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | **PASS** — exit 0, `markdownFiles: 38`, `checkedLinks: 493`, `checkedItems: 792`, `checkedDocumentIds: 38`, `errors: []` |

### 4.4. Giới hạn, dependency và handoff

- **Backend W4 chưa sẵn sàng:** FE code theo contract DES-API-S22-001 §3–§5 (`GET /api/v1/modules`, `GET/PUT /api/v1/tenant/modules[/{key}]`, `GET /api/v1/platform/modules`, `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[/{key}]`, payload `status`/`expected_version`). Đã đối chiếu DTO backend W4 đang có trong working tree (`TenantModuleAdminDto`, `TenantModuleStatusDto`, `PlatformModuleSummaryDto`, `UpdateModuleStatusRequest`, `ResponseKey.Json`) khớp field snake_case phía FE; resource REST W4 chưa thấy đủ khi kiểm, chưa chạy E2E/browser QA và chưa xác nhận hành vi thực tế 409/403/404/idempotent; QA cần backend + DB seeded để kiểm TR.
- **Sai lệch nhỏ cần PM/Architect xác nhận:** DES-API §8.4 `TenantModuleAdminDto` không có field `order` nhưng DES-UI §5.1 có cột "Thứ tự"; FE chấp nhận `order?` tùy chọn và fallback theo thứ tự trả về của API (mặc định sắp theo registry). DES-UI yêu cầu stacked drawer chi tiết từ context menu — FE hỗ trợ `?drawer=toggle.detail&module=<key>` (mở từ nút "Xem chi tiết" trong drawer xác nhận) bên cạnh `?drawer=detail&module=<key>` đơn.
- **Thiết kế lại UI:** `platform-tenant-modules` nằm trong drawer quota hiện có (`tenant-quota-drawer`) thay `plugin-switch-list` đã xóa; module confirm/detail drawer mở stacked trên drawer quota (dùng shared `DrawerComponent`). Cần QA kiểm tra hiển thị stacked drawer trên Desktop/Mobile thực tế.
- **i18n locale khác:** mới bổ sung đầy đủ `vi`/`en`; các locale `ar/de/es/fr/id/ja/ko/pt-BR/ru/th/zh-CN` chưa dịch key mới (theo tiền lệ W7; parity non-strict PASS, strict sẽ fail).
- **Chưa kiểm:** QA Dual-Mode Browser (390x844/1280px), screenshot/TR canonical, E2E toggle + menu ẩn sau `refreshManifest(true)` + gọi API module tắt 403 `MODULE_DISABLED_FOR_TENANT`, mobile bottom-sheet/touch target/overflow, backend tests W4, chưa commit/push.
- **Rủi ro chính:** contract response backend có thể lệch field (`name_key`/`dependents`/`can_enable`/`can_disable`/`row_version`/`updated_at`); menu settings phụ thuộc `MODULE_ADMIN_*` i18n; nested drawer trong drawer quota có `transform` ancestor (cần QA quan sát vị trí/overlay trên browser thật).
- **Việc tiếp cho QA (qua PM):** sau khi W4 merge, kiểm `/settings/modules` (10 module, filter/sort/columns/page size/URL F5-Back-Forward, context menu chuột phải + mobile bottom-sheet, drawer toggle/detail/stacked, 409 dependency + params, 403 permission, menu ẩn/bật lại sau toggle), `/platform/modules` read-only + detail, tenant detail quota drawer `platform-tenant-modules-*` toggle + context menu, 0 `console.error`, overflow=0, touch ≥40px, screenshot end-to-end theo luồng TR.

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
