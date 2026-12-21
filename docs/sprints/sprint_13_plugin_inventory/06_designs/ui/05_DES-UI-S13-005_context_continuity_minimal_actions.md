# [DES-UI-S13-005] Thiết Kế Context Continuity & Minimal Actions (FEAT-87) — Working Context Store, Inventory P0 & P1 Quick Wins

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | DES-UI-S13-005 / Thiết kế UI/UX & hành vi dùng chung (Bước 06) / Sprint 13 — `sprint_13_plugin_inventory`, follow-up 5 (2026-12-21); phạm vi: shared `@shared` working-context utility, module `inventory` web (P0), P1 `attendance`/`catalog`/`document-template`/`employee` + core settings `modules`/`sample-records`, báo cáo inventory; i18n liên quan |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed** (`Self-reviewed`; PM gate follow-up 5 Pending; `sdlc-developer` triển khai Pending; `sdlc-qa` kiểm chứng Pending; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-21 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate follow-up 5 Pending; `sdlc-qa` chưa kiểm chứng |
| Đầu vào | [HANDOFF-S13-FOLLOWUP5-ARCH](../../07_items/00_HANDOFF-S13-FOLLOWUP5-ARCH.md) 0.1 · [ANL-S13-010](../../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md) 0.1 · [CONF-S13-006](../../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) 0.1 · [FEAT-87](../../07_items/FEAT-87_context_continuity_minimal_actions.md) 0.1 · [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) (Mục 1–13, bổ sung Mục 13) · [agent_architect.md](../../../../../.agents/rules/agent_architect.md) · [core_sdlc.md](../../../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../../../.agents/rules/documentation_standards.md) · [agent_ba.md](../../../../../.agents/rules/agent_ba.md) · [DES-UI-S13-004](./04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md) 0.1 · [DES-UI-S13-003](./03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md) · code đọc trực tiếp (chỉ đọc) baseline HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3/4 (không sửa code/TR/TP/evidence/BUG/reading guide/guides) |
| Đọc trước / đọc tiếp | Đọc trước: HANDOFF-S13-FOLLOWUP5-ARCH 0.1, ANL-S13-010 0.1, CONF-S13-006 0.1, FEAT-87 0.1, ui_ux_standards Mục 3/7/8/9–13. Đọc tiếp (qua PM, không giao thẳng): `HANDOFF-S13-FOLLOWUP5-DEV` → Dev follow-up 5 (`TASK-796..798` dự kiến) → QA (`TASK-799`, `TP/TR-S13-001` canonical) → PM gate follow-up 5 |

> **Tính chất tài liệu:** Thiết kế **docs/rules/design only** cho FEAT-87 "Context Continuity & Minimal Actions". Không sửa code, API/DB/DTO/migration/permission/Entity Registry, TR/TP/evidence, BUG files, FEAT/CONF/ANL, reading guide, guides/logs, `agent_qa.md` hay item status. Mọi thay đổi UI/hành vi là **thiết kế mục tiêu**, chưa triển khai/kiểm chứng; `Đã kiểm chứng` = đọc trực tiếp code/tài liệu tại baseline nêu trên; `Chưa kiểm chứng` = Dev/QA phải xác nhận bằng code/runtime. Không tuyên bố `DES Approved`, không tuyên bố QA Pass.

---

## 0. Quy ước & phạm vi

1. **Ngôn ngữ & định dạng:** tiếng Việt có dấu, Zero-Emoji; tên file/selector/input/output/ID/key i18n/route/URL param giữ ASCII đúng contract. Mọi liên kết nội bộ dùng đường dẫn tương đối tính từ file này.
2. **Trạng thái nhận định:** `Đã kiểm chứng` = đọc trực tiếp code/tài liệu tại baseline; `Chưa kiểm chứng` = theo contract thiết kế, Dev/QA xác nhận bằng code/chạy thật; `Đề xuất` = kiến nghị chờ PM/quyết định.
3. **Quyết định phạm vi kỹ thuật cốt lõi:**
   - **Không đổi API/DB/DTO/backend/migration/Entity Registry/permission/role.** Working context dùng `localStorage` scope `tenant_id + user_id` là đủ cho P0/P1; server preference/API/DB là P2 ngoài scope.
   - **Không thêm thư viện UI/thư viện test; không `.spec.ts`; không inline template; không H2/in-memory DB.**
   - **P0 inventory:** liên tục ngữ cảnh kho (14 màn), cô lập tenant/user, URL-first, hiển thị chip/đổi/xóa, smart defaults form tạo mới, "Tạo phiếu mới cùng kho", quick action chi tiết kho, dòng tồn/SKU/lô giữ SKU+kho, home/scan dùng ngữ cảnh, giữ list state.
   - **P1 đợt này:** `attendance`, `catalog`, `document-template`, `employee` (ưu tiên 1); core settings `modules`, `sample-records` + kỳ báo cáo inventory (ưu tiên 2, cùng đợt FEAT-87 nếu đủ thời gian; nếu cắt phải ghi Not Run rõ, không tự đánh Done).
   - **P2 backlog (không cam kết đợt này):** `organization`, `form`, `workflow` (cần thiết kế URL state trước), `in-app-notification`, `office-webapp`, chuẩn hóa key localStorage cũ không scoped, recent items/presets, mobile Ionic native inventory, đồng bộ preference lên server.
4. **File dự kiến tạo/sửa (Dev làm ở follow-up 5; tài liệu này chỉ mô tả contract):**
   - Shared: `src/frontend/shared/utils/working-context.ts` (mới) + export tại `src/frontend/shared/utils/index.ts`, `src/frontend/shared/index.ts`.
   - Inventory core: `inventory-runtime.service.ts`, `inventory-plugin-shell.component.ts`, `inventory-list-state.service.ts`, `inventory-navigation.service.ts` (mới), `inventory-working-context.ts` (mới), `inventory-working-context.service.ts` (mới), `inventory-context-bar.component.{ts,html}` (mới), `inventory-create-drawer.component.{ts,html}`, `inventory-warehouse-drawer.component.{ts,html}`, `inventory-sku-drawer.component.ts`, `inventory-receipt-drawer.component.{ts,html}`, `inventory-issue-drawer.component.{ts,html}`, `inventory-transfer-drawer.component.{ts,html}`, `inventory-stocktake-drawer.component.{ts,html}`, `inventory-scan-box.component.{ts,html}`, screens `inventory-list-screen.component.{ts,html}`, `inventory-home-screen.component.{ts,html}`, `inventory-policy-screen.component.{ts,html}`, `inventory-audit-screen.component.{ts,html}`, i18n `plugins/inventory/web/src/i18n/{vi,en}.json` + mirror `src/frontend/web/public/i18n-inventory/{vi,en}.json` (sync bằng `node scripts/sync-inventory-i18n.mjs`).
   - P1: `plugins/attendance/web/src/app/attendance-screen.component.ts`, `plugins/catalog/web/src/app/{catalog-plugin-shell.component.ts,core/catalog-runtime.service.ts,features/catalog/catalog-admin.component.ts}`, `plugins/document-template/web/src/app/{document-template-app.component.ts,services/doctpl-route.service.ts,pages/template-registry.component.ts}`, `plugins/employee/web/src/app/employee-screen.component.ts`, core `src/frontend/web/src/app/features/settings/modules/module-admin.component.ts`, `src/frontend/web/src/app/features/settings/sample-records/sample-record-list.component.ts`.
   - Rules: `.agents/rules/ui_ux_standards.md` (bổ sung Mục 13). Không sửa `agent_qa.md`; chưa cần sửa `agent_ba.md`/`documentation_standards.md` vì quy tắc copy/i18n hiện hành (agent_ba §4, documentation_standards §7) đã bao phủ, Mục 13 dẫn chiếu DES này.
5. **Tài liệu nền đã kiểm chứng (code hiện trạng, không sửa):** [inventory-plugin-shell.component.ts](../../../../../plugins/inventory/web/src/app/inventory-plugin-shell.component.ts) (`KEEP_WAREHOUSE_SCREENS` 7 màn, `onScreenChange`, `emitRoute` luôn `history: 'push'`), [inventory-list-screen.component.ts](../../../../../plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts) (`WAREHOUSE_CONTEXT_SCREENS` 5 màn, `warehouseGate`, `warehouseForbidden`, `prepareReportDefaults`, `goStockCard(sku,'')`, context menu, drawer wiring), [inventory-home-screen.component.ts](../../../../../plugins/inventory/web/src/app/screens/inventory-home-screen.component.ts), [inventory-create-drawer.component.ts](../../../../../plugins/inventory/web/src/app/components/inventory-create-drawer.component.ts), [inventory-warehouse-drawer.component.ts](../../../../../plugins/inventory/web/src/app/components/inventory-warehouse-drawer.component.ts), [inventory-sku-drawer.component.ts](../../../../../plugins/inventory/web/src/app/components/inventory-sku-drawer.component.ts), [inventory-scan-box.component.ts](../../../../../plugins/inventory/web/src/app/components/inventory-scan-box.component.ts), [inventory-list-state.service.ts](../../../../../plugins/inventory/web/src/app/core/inventory-list-state.service.ts), [inventory-permission.service.ts](../../../../../plugins/inventory/web/src/app/core/inventory-permission.service.ts), [inventory-screen-configs.ts](../../../../../plugins/inventory/web/src/app/core/inventory-screen-configs.ts), [inventory-policy-screen.component.ts](../../../../../plugins/inventory/web/src/app/screens/inventory-policy-screen.component.ts), [inventory-audit-screen.component.ts](../../../../../plugins/inventory/web/src/app/screens/inventory-audit-screen.component.ts), [module-web-component-loader.component.ts](../../../../../src/frontend/shared/module-host/module-web-component-loader/module-web-component-loader.component.ts), [module-route.ts](../../../../../src/frontend/shared/module-host/module-route.ts), [module-context.service.ts](../../../../../src/frontend/web/src/app/core/services/module-context.service.ts), [path-list-state.ts](../../../../../src/frontend/shared/utils/path-list-state.ts), [attendance-screen.component.ts](../../../../../plugins/attendance/web/src/app/attendance-screen.component.ts), [catalog-admin.component.ts](../../../../../plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts), [template-registry.component.ts](../../../../../plugins/document-template/web/src/app/pages/template-registry.component.ts), [employee-screen.component.ts](../../../../../plugins/employee/web/src/app/employee-screen.component.ts), [module-admin-query.ts](../../../../../src/frontend/web/src/app/features/settings/modules/module-admin-query.ts), [module-admin.component.ts](../../../../../src/frontend/web/src/app/features/settings/modules/module-admin.component.ts), [sample-record-list.component.ts](../../../../../src/frontend/web/src/app/features/settings/sample-records/sample-record-list.component.ts).

---

## 1. Quyết định thiết kế chính (D1–D14)

| ID | Quyết định | Lý do | Hệ quả triển khai |
| :--- | :--- | :--- | :--- |
| D1 | **Working context lưu `localStorage` scope `tenant_id + user_id`**, không server/API/DB | ANL/CONF: localStorage scoped đủ; không đổi backend; giữ sau đăng xuất/đăng nhập lại cùng trình duyệt | Tạo utility dùng chung `@shared/utils/working-context.ts`; key `openerp.ctx.v1.<scope>.<tenantId>.<userId>`; schema version 1; try/catch toàn bộ |
| D2 | **Danh tính lấy từ `ModuleContext` hiệu lực của phiên** (`context.tenant.id`, `context.user.id`), không từ URL/query/body; không chứa email/tên | `module-web-component-loader` đã set `context`/`tenant`/`user` lên element; tenant switch reload toàn trang | Inventory shell thêm input `context`/`tenant`/`user` ghi vào `InventoryRuntimeService`; attendance/employee/document-template đọc `context`; catalog shell thêm input ghi vào `CatalogRuntimeService`; thiếu/sai định danh thì tắt ghi nhớ (chỉ URL/mặc định) |
| D3 | **URL-first tuyệt đối; hydrate bằng `replaceUrl`/history replace; chờ resolve xong mới gọi API dữ liệu** | AC-S13-006-01(b), 03(a,b); tránh nháy A/tải 2 lần/Back kẹt vòng | Thêm `InventoryNavigationService` đánh dấu `history: 'replace'` cho lần emit kế tiếp; `InventoryListStateService.bind()` seed params đồng bộ từ snapshot; `resolveScreen` + gate `resolved()` trước `load()`/`syncOverview` |
| D4 | **Phân biệt ALL tường minh (`warehouseCode:"ALL"`) với chưa có ngữ cảnh (absent); có hành động "Bỏ chọn kho" (quên) xóa cả bộ nhớ lẫn URL param** | Q-F87-02; "Tất cả kho" là lựa chọn được nhớ, không tái áp A | `forgetWarehouse()` xóa field `warehouseCode` khỏi section `context` + patch URL `warehouse:null, warehouse_id:null, page:null`; nút mới `inventory-<prefix>-btn-forget-warehouse` / home / policy / audit; reset ở banner forbidden cũng xóa ngữ cảnh nhớ để không tái áp A |
| D5 | **Xác thực 2 lớp, fallback sạch khi backend trả `INV_WAREHOUSE_FORBIDDEN` do bộ nhớ** | `GET /warehouses` không lọc branch scope (ANL R-F87-03); không thêm API | Lớp 1: quyền `warehouse:read` + kho tồn tại trong danh sách + `ACTIVE` (khi khôi phục tự động). Lớp 2: chỉ khi provenance=`memory`, bắt `INV_WAREHOUSE_FORBIDDEN` → xóa ngữ cảnh nhớ, bỏ param URL (replace), về ALL, retry đúng 1 lần, không hiện lỗi; URL-origin giữ hành vi hiện tại; server vẫn chặn cuối |
| D6 | **Ma trận màn:** chip/ngữ cảnh hiển thị trên **14/14 màn** (khi có `warehouse:read`); chỉ **8 màn có lọc/ngữ nghĩa dữ liệu kho** hydrate URL từ bộ nhớ; màn không lọc chỉ chip + đổi + bỏ chọn, không lọc dữ liệu | AC-S13-006-01(a,b), 03; Q-F87-06; tránh thay đổi query semantics của warehouses/skus/lots/policy/period-locks/audit | `WAREHOUSE_URL_SCREENS = {home, stock, receipts, issues, transfers, stocktakes, stock-card, reports}`; `KEEP_WAREHOUSE_SCREENS` shell mở rộng đủ 14 màn để giữ param khi đã có trên URL; giữ nguyên `SCREEN_LIST_QUERY_KEYS` (không thêm `warehouse` cho màn không lọc) |
| D7 | **Whitelist smart defaults** đúng §4.3, gồm `stocktakeScopeType`/`stocktakeBlindCount`; chi nhánh lưu **branch code** (không UUID); ngày không lưu; lưu sau tạo thành công | Q-F87-03; AC-S13-006-04; tránh dữ liệu nhạy cảm | `section "defaults"` trong key inventory; sanitizer kiểm enum/pattern/date; context kho lưu khi chọn/URL hợp lệ hoặc tạo chứng từ thành công |
| D8 | **Tự prefill kho khi chỉ có 1 kho khả dụng: CHỈ cho form tạo mới** (không tự lọc danh sách/home) | Q-F87-04; tránh "âm thầm lọc" và thay đổi baseline/QA; AC-04(a) chỉ yêu cầu form | `singleWarehouseForForm()` dùng khi URL không có `warehouse`, không có context hợp lệ và không phải ALL tường minh; hiển thị rõ trong picker form; không hydrate URL danh sách |
| D9 | **"Tạo phiếu mới cùng kho"** là output `createNext` từ 4 drawer chi tiết (receipt/issue/transfer/stocktake) lên list screen; mở form tạo mới sạch cùng kho + loại + mặc định an toàn, giữ filter/sort/page/cột | AC-S13-006-05(a,e) | Nút `inventory-<kind>-drawer-btn-create-next`; chỉ hiện khi có quyền tạo; handler set context về kho chứng từ rồi patch `drawer:'create', kind, id:null, step:null, confirm:null, warehouse:<code>` (không reset q/sort/page/order/hidden); chống double-click |
| D10 | **Quick action chi tiết kho** (Nhập/Xuất/Kiểm kê/Xem tồn) ẩn khi thiếu quyền; bấm set ngữ cảnh kho đó rồi điều hướng kèm `?warehouse=<code>` | AC-S13-006-05(b); V2 | Warehouse drawer inject `Router` + permission + context service; ID `inventory-warehouse-btn-quick-*`; chỉ hiện ở mode detail (không hiện mode create/edit) |
| D11 | **Dòng SKU/lô/tồn giữ SKU+kho; bổ sung dòng tồn "Tạo phiếu nhập", lô/serial "Xem thẻ kho"** | AC-S13-006-05(c); sửa lỗi `goStockCard(sku,'')` | SKU row dùng kho ngữ cảnh; lots row dùng kho ngữ cảnh; serial row ưu tiên `current_warehouse_code`; stock row thêm `create-receipt`; drawer chi tiết tồn thêm nút tạo nhập/xuất |
| D12 | **Home/scan dùng ngữ cảnh hiệu lực; scan giữ ưu tiên ngữ cảnh A; thêm gợi ý + nút "Tìm trong tất cả kho" khi rỗng** | Q-F87-10; R-F87-11; AC-S13-006-05(d) | Scan box thêm chế độ `searchedAll`; kết quả SKU/LÔ dùng kho kết quả khi tìm tất cả; không đổi API scan |
| D13 | **Phasing P1:** đợt A `attendance` → `catalog` → `document-template` → `employee`; đợt B `/settings/modules`, `/settings/sample-records` (chỉ `pageSize` an toàn), kỳ báo cáo inventory; `organization`/`form`/`workflow` chuyển P2 backlog | Q-F87-09; AC-S13-006-07/08; tránh phình scope các màn chưa có URL state | Không đổi route/ID hiện có; `organization`/`form`/`workflow` cần DES URL state riêng trước khi làm; `sample-records` ghi rõ N/A bộ lọc (UI chưa có control lọc) |
| D14 | **Không đụng key localStorage cũ không scoped** (`inventory-<screen>-order/-hidden`, `openerp_org_view`, `openerp.doctpl.table.templates.prefs.v2`, `openerp_menu_collapsed`) | R-F87-05; tránh mất preference người dùng | Ghi nhận P2; key mới namespace `openerp.ctx.v1.*` tách biệt; không copy/rename/xóa key cũ |

---

## 2. Working Context Store & helper dùng chung (`@shared`)

### 2.1. Key, scope, định danh

| Hạng mục | Contract |
| :--- | :--- |
| File | `src/frontend/shared/utils/working-context.ts` (mới); export qua `src/frontend/shared/utils/index.ts` và `src/frontend/shared/index.ts` (re-export từ `./utils`) |
| Tiền tố / version | `WORKING_CONTEXT_PREFIX = 'openerp.ctx.v1'`; `WORKING_CONTEXT_SCHEMA_VERSION = 1` |
| Định dạng key | `openerp.ctx.v1.<scope>.<tenantId>.<userId>` |
| `scope` cho phép | `inventory`, `attendance`, `catalog`, `doctpl`, `employee`, `core-settings` |
| `tenantId`/`userId` | Chuỗi hiệu lực của phiên đã xác thực, thỏa `^[A-Za-z0-9_-]{1,64}$`; lấy từ `ModuleContext` (`context.tenant.id`, `context.user.id`) hoặc property `tenant`/`user` loader set. Không nhận từ query/body; không dùng email/tên/số điện thoại; nếu chứa `@`, khoảng trắng hoặc sai pattern → trả `null` (tắt ghi nhớ, không lỗi) |
| Ví dụ key | `openerp.ctx.v1.inventory.7f1b2c3d-1111-4a2b-9c3d-000000000001.0a1b2c3d-2222-4b3c-8d4e-000000000002` |
| Không hash | ID tenant/user là UUID/slug opaque, không phải PII; giữ rõ để QA rà scope bằng devtools; không dùng tên/email trong key |
| TTL / cleanup | Không TTL; validate mỗi lần đọc; dọn key hỏng/lệch version bằng cách bỏ qua khi đọc và ghi đè v1 ở lần ghi kế tiếp; không quét/xóa key khác của người dùng |
| Storage lỗi | `typeof localStorage === 'undefined'`, private mode, quota, JSON hỏng: mọi hàm trả `null`/`false`/no-op, **không throw, không `console.error`**, không chặn màn |

### 2.2. Envelope schema v1

```json
{
  "v": 1,
  "sections": {
    "<section>": { "<field>": "<whitelisted value>" }
  }
}
```

| Ràng buộc envelope | Giá trị |
| :--- | :--- |
| `v` | Bắt buộc `1`; khác `1` hoặc thiếu → coi như không có dữ liệu (trả `null`), không throw |
| `sections` | Plain object; tối đa `12` section; mỗi section là plain object, tối đa `24` field; không mảng ở cấp section trừ field được whitelist là mảng (chỉ `core-settings.modules.visibleColumns`/`columnOrder`) |
| Kích thước | Toàn bộ JSON UTF-8 ≤ `2048` bytes; vượt → từ chối ghi (`false`), không cắt im lặng |
| Chuỗi | Mỗi chuỗi ≤ `64` ký tự (trừ ngày ISO `10` ký tự); pattern kiểm theo từng field; không control character; không URL |
| Sanitize khi đọc/ghi | Module truyền `sanitize(raw): T \| null`; field sai/không whitelist bị loại; section rỗng bị xóa; giá trị không hợp lệ → bỏ qua dùng mặc định, không hiện lỗi |
| Merge ghi | `writeWorkingContextSection` đọc envelope hiện có (nếu hợp lệ), thay đúng section được truyền (đã sanitize), giữ section khác; nếu sanitize trả `null` → không ghi, trả `false` |

### 2.3. API helper (chữ ký contract)

```ts
export type WorkingContextScopeKey =
  | 'inventory' | 'attendance' | 'catalog' | 'doctpl' | 'employee' | 'core-settings';

export interface WorkingContextIdentity {
  scope: WorkingContextScopeKey;
  tenantId: string;
  userId: string;
}

export const WORKING_CONTEXT_PREFIX = 'openerp.ctx.v1';
export const WORKING_CONTEXT_SCHEMA_VERSION = 1;
export const WORKING_CONTEXT_MAX_BYTES = 2048;
export const WORKING_CONTEXT_MAX_STRING = 64;
export const WORKING_CONTEXT_MAX_SECTIONS = 12;
export const WORKING_CONTEXT_MAX_SECTION_KEYS = 24;

export function isValidWorkingContextId(value: unknown): value is string;
export function isSafeWorkingToken(value: unknown, maxLength?: number): value is string;
export function isIsoDateOnly(value: unknown): value is string;
export function isOneOf<T extends string>(value: unknown, allowed: readonly T[]): value is T;

export function workingContextStorageKey(identity: WorkingContextIdentity): string | null;
export function readWorkingContext(identity: WorkingContextIdentity): Record<string, unknown> | null;
export function readWorkingContextSection<T>(
  identity: WorkingContextIdentity,
  section: string,
  sanitize: (raw: unknown) => T | null,
): T | null;
export function writeWorkingContextSection<T>(
  identity: WorkingContextIdentity,
  section: string,
  value: T,
  sanitize: (raw: unknown) => T | null,
): boolean;
export function clearWorkingContextSection(identity: WorkingContextIdentity, section: string): void;
export function clearWorkingContext(identity: WorkingContextIdentity): void;
```

Quy tắc hàm:
- `isSafeWorkingToken`: `^[A-Za-z0-9][A-Za-z0-9_.-]{0,63}$` (mã kho, SKU/UoM/branch code, enum dạng chuỗi an toàn). `isIsoDateOnly`: `^\d{4}-\d{2}-\d{2}$` và là ngày lịch hợp lệ, năm `2000..2100`.
- `workingContextStorageKey`: trả `null` nếu `scope` không thuộc danh sách hoặc `tenantId`/`userId` không qua `isValidWorkingContextId`.
- `readWorkingContext`: đọc + parse + kiểm `v === 1` + kiểm `sections` là object; trả `sections` (chỉ các value plain object) hoặc `null`. Không bao giờ ném lỗi.
- `readWorkingContextSection`: lấy `sections[section]` rồi gọi `sanitize` trong try/catch; lỗi → `null`.
- `writeWorkingContextSection`: sanitize value; nếu `null` trả `false`; đọc envelope hiện có, cập nhật section, serialize, kiểm byte ≤ 2048, `setItem`; lỗi/quota → `false`; không xóa key khác.
- `clearWorkingContextSection`: xóa section; nếu sections rỗng thì `removeItem` key đó; lỗi bỏ qua.
- `clearWorkingContext`: `removeItem` key đó; lỗi bỏ qua.
- Không import Angular trong utility này (dùng được cho Web, Mobile sau này; không tạo `.spec.ts`). QA kiểm bằng browser/devtools + kịch bản E2E.

Ví dụ value inventory (ví dụ minh họa, không thay đặc tả):

```json
{
  "v": 1,
  "sections": {
    "context": { "warehouseCode": "WH-A" },
    "defaults": {
      "receiptType": "PURCHASE_IN",
      "toWarehouseCode": "WH-B",
      "branchCode": "BR-A",
      "baseUomCode": "PCS",
      "reportPeriod": { "from": "2026-12-01", "to": "2026-12-21" }
    }
  }
}
```

### 2.4. Whitelist trường theo module

| Key scope | Section | Trường whitelist | Giá trị & validate | Cấm tuyệt đối |
| :--- | :--- | :--- | :--- | :--- |
| `inventory` | `context` | `warehouseCode` | `"ALL"` hoặc mã kho `isSafeWorkingToken` | Tên kho, UUID kho, tên/email user, token |
| `inventory` | `defaults` | `receiptType` | Một trong `PURCHASE_IN`, `RETURN_IN`, `OPENING_BALANCE`, `OTHER_IN` | Số lượng, giá/cost, lý do, reference, dòng SKU |
| `inventory` | `defaults` | `issueType` | Một trong `DELIVERY_OUT`, `INTERNAL_ISSUE`, `SUPPLIER_RETURN`, `DISPOSAL_OUT`, `OTHER_OUT` | serial, lô, số chứng từ, ghi chú |
| `inventory` | `defaults` | `toWarehouseCode` | Mã kho `isSafeWorkingToken` (khác kho nguồn khi áp) | ID/UUID kho đích, tên kho đích |
| `inventory` | `defaults` | `stocktakeScopeType` | `FULL` hoặc `CYCLE` | Danh sách bin/ô, số đếm |
| `inventory` | `defaults` | `stocktakeBlindCount` | boolean | Kết quả kiểm kê |
| `inventory` | `defaults` | `warehouseType` | `PHYSICAL`, `QUARANTINE`, `VIRTUAL_TRANSIT`, `CONSIGNMENT` | tên địa chỉ/tọa độ kho (PII địa lý) |
| `inventory` | `defaults` | `binMode` | `NONE`, `SIMPLE`, `FULL_TREE` | mã bin/kệ |
| `inventory` | `defaults` | `branchCode` | Mã chi nhánh `isSafeWorkingToken` | UUID/tên chi nhánh |
| `inventory` | `defaults` | `baseUomCode` | `^[A-Za-z0-9][A-Za-z0-9_.-]{0,31}$` | barcode, SKU, tracking |
| `inventory` | `defaults` | `reportPeriod` | `{ from, to }` ngày ISO hợp lệ, `from <= to` | kỳ/doanh số/số liệu báo cáo |
| `attendance` | `state` | `tab` | Khóa tab hợp lệ trong `screenTabs` (`self`, `requests`, `my-timesheet`, `team`, `approvals`, `admin-timesheets`, `admin-shifts`, `admin-records`, `admin-logs`, `admin-leave`, `admin-reports`, `admin-workflows`, `admin-kiosk`, `admin-activity`); **không lưu `kiosk`** | dữ liệu chấm công, tên nhân viên, lý do nghỉ, GPS, ảnh |
| `attendance` | `state` | `myPeriodYear`, `myPeriodMonth` | Số nguyên năm `2000..2100`, tháng `1..12` | ID kỳ, bảng công, giờ công |
| `attendance` | `state` | `adminTimesheetYear`, `adminTimesheetStatus` | `ALL` hoặc năm 4 chữ số; `ALL` hoặc token trạng thái `isSafeWorkingToken` (uppercase ≤ 32) | tên nhân viên, dữ liệu lương |
| `catalog` | `tenant`, `system` | `filter` | Mã type `isSafeWorkingToken`, validate lại trong `types()` đã load theo scope | tên item, attributes, giá |
| `catalog` | `tenant`, `system` | `status` | `ACTIVE` hoặc `INACTIVE` | dữ liệu item |
| `catalog` | `tenant`, `system` | `asOf` | Ngày ISO hợp lệ | lịch sử giá |
| `catalog` | `tenant`, `system` | `relationType` | `HIERARCHY`, `CLASSIFICATION`, `ALLOCATION`, `CUSTOM` | quan hệ cụ thể |
| `catalog` | `tenant`, `system` | `view` | `list`, `tree`, `multi` | `typeSearch` |
| `doctpl` | `templates` | `status` | `ALL`, `ACTIVE`, `ARCHIVED` (khớp options hiện có; giá trị khác bỏ qua) | nội dung mẫu, template code, q |
| `doctpl` | `templates` | `scope` | `ALL`, `SYSTEM`, `TENANT`, `BRANCH` | tên mẫu, phiên bản |
| `doctpl` | `templates` | `module` | `ALL` hoặc `^[a-z0-9_-]{1,64}$`; validate trong `moduleOptions()` khi áp | dữ liệu xuất/mail |
| `employee` | `state` | `tab` | `list`, `requests`, `directory`, `me`, `config`, `tools`; validate theo `tabs` quyền hiện tại | hồ sơ, lương, hợp đồng, PII |
| `employee` | `state` | `status` | ``, `DRAFT`, `ACTIVE`, `PROBATION`, `LEAVE`, `LEFT`, `RETIRED` | ô tìm kiếm `search`, tên |
| `employee` | `state` | `type` | ``, `EMPLOYEE`, `CONTRACTOR`, `INTERN` | tài liệu, file |
| `core-settings` | `modules` | `status`, `platform`, `size`, `visibleColumns`, `columnOrder` | `status` ∈ `ALL/ACTIVE/INACTIVE`; `platform` ∈ `ALL/desktop/mobile`; `size` ∈ `20/50/100/200`; `visibleColumns`/`columnOrder` mảng token `^[a-z0-9_]{1,32}$` ∈ `QUERY_OPTIONS.columns`, tối đa `32`, không trùng | `q`, `page`, `sort`, `drawer`, `moduleKey` |
| `core-settings` | `sampleRecords` | `pageSize` | `20`, `50`, `100`, `200` | `q`, bản ghi, filter (UI chưa có) |

> **Tuyệt đối cấm lưu:** token/refresh token/mật khẩu/session id, PII (họ tên, email, điện thoại, địa chỉ), tên kho/chi nhánh, số lượng, đơn giá/giá vốn/thành tiền, lý do, serial, số lô, số tham chiếu/chứng từ, dòng SKU/chứng từ, ghi chú, nội dung tìm kiếm, dữ liệu nghiệp vụ của bảng công/hồ sơ/mẫu/biên bản. QA rà toàn bộ key `openerp.ctx.v1.*` sau mỗi luồng (mục 8.4).

### 2.5. Ghi chú P2 — key localStorage cũ không scoped

Các key hiện hữu không nằm trong FEAT-87 và **không bị đổi/xóa/copy** trong đợt này:
- `inventory-<screen>-order`, `inventory-<screen>-hidden` (`InventoryListStateService`, `inventory-list-state.service.ts:142-165`) — cột bảng.
- `openerp_org_view` (`org-structure.component.ts`), `openerp.doctpl.table.templates.prefs.v2` (`template-registry.component.ts:62,367-374`), `openerp_menu_collapsed` (`settings-layout.component.ts:22,116,273`).
Chuẩn hóa các key này sang scope tenant+user là P2 backlog, cần thiết kế/copy dữ liệu riêng khi được duyệt; không ảnh hưởng key mới.

---

## 3. Luồng ngữ cảnh kho inventory (URL-first, validation, fallback)

### 3.1. Phân loại màn & ma trận hiển thị/URL

| Màn (`screenKey`, list `idPrefix`) | `WAREHOUSE_URL_SCREENS` (hydrate URL từ bộ nhớ) | Dữ liệu lọc theo `warehouseId` | Ngữ cảnh hiển thị | Điều khiển đổi kho | Ghi chú |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `home` (`home`) | Có | `GET /workspace/overview?warehouse_id=` | Chip/nhãn + picker trong toolbar | `inventory-home-warehouse-picker` (giữ) + nhãn mới + nút bỏ chọn | Quick/scan dùng ngữ cảnh hiệu lực |
| `warehouses` (`warehouse`) | Không | Không | Context bar (nhãn + picker + giá trị + bỏ chọn) | `inventory-warehouse-warehouse-picker` | Không lọc danh sách; chip only |
| `skus` (`sku`) | Không | Không | Context bar | `inventory-sku-warehouse-picker` | Không lọc; dòng SKU xem thẻ kho dùng kho ngữ cảnh |
| `lots` (`lot`) | Không | Không | Context bar | `inventory-lot-warehouse-picker` | Không lọc; dòng lô/serial xem thẻ kho giữ kho |
| `stock` (`stock`) | Có | `listStockBalances` | Context bar (giữ ID cũ) | `inventory-stock-warehouse-picker` | Lọc + hydrate; dòng tồn giữ SKU+kho |
| `receipts` (`receipt`) | Có | `listReceipts` | Context bar (giữ ID cũ) | `inventory-receipt-warehouse-picker` | Lọc + hydrate; form tạo prefill |
| `issues` (`issue`) | Có | `listIssues` | Context bar (giữ ID cũ) | `inventory-issue-warehouse-picker` | Lọc + hydrate; form tạo prefill |
| `transfers` (`transfer`) | Có | `listTransfers` | Context bar (giữ ID cũ) | `inventory-transfer-warehouse-picker` | Lọc + hydrate; kho đích mặc định |
| `stocktakes` (`stocktake`) | Có | `listStocktakes` | Context bar (giữ ID cũ) | `inventory-stocktake-warehouse-picker` | Lọc + hydrate; scope/blind mặc định |
| `stock-card` (`stock-card`) | Có | `stockCard` | Chip-bar (nhãn + giá trị + bỏ chọn; **không** picker thứ hai) | Picker filter sẵn có `inventory-stock-card-filter-warehouse` | Tránh trùng control/ID; hydrate URL |
| `reports` (`report`) | Có | `xntReport`/`agingReport`/`exportXntCsv` | Chip-bar (không picker thứ hai) | Picker filter sẵn có `inventory-report-filter-warehouse` | Hydrate URL; nhớ kỳ báo cáo (P1-B) |
| `policy` (`policy` component) | Không | Không | Context bar riêng `inventory-policy-warehouse-context` | `inventory-policy-warehouse-picker` | Không lọc danh sách kho/policy; highlight dòng kho: P2 (không làm đợt này) |
| `period-locks` (`period`) | Không | Không | Context bar | `inventory-period-warehouse-picker` | Không lọc |
| `audit` (`audit` component) | Không | Không | Context bar riêng `inventory-audit-warehouse-context` | `inventory-audit-warehouse-picker` | Không lọc; home `openAuditRow` vẫn truyền `warehouse` |

- `KEEP_WAREHOUSE_SCREENS` trong shell mở rộng thành **toàn bộ 14 screen key** để khi URL hiện tại có `warehouse=<code>` thì điều hướng nội bộ giữ param sang mọi màn. Khi URL hiện tại không có param, màn đích tự resolve từ bộ nhớ (màn thuộc `WAREHOUSE_URL_SCREENS` hydrate URL bằng `replaceUrl`; màn còn lại chỉ hiển thị chip từ bộ nhớ, không tự thêm param URL).
- Với màn không lọc: `warehouse` **không** được thêm vào `SCREEN_LIST_QUERY_KEYS`; đổi kho tại context bar chỉ cập nhật ngữ cảnh + URL param (để route-driven/giữ khi điều hướng), **không** gọi lại API danh sách.
- Với `stock-card`/`reports`: filter picker hiện có là điều khiển đổi kho; khi đổi phải ghi cả bộ nhớ (code hoặc `ALL`). Context bar chỉ hiển thị nhãn + `CODE - Name`/`Tất cả kho` + nút bỏ chọn.
- `canReadWarehouse = inventory:warehouse:read`: không có quyền này → không render context bar/picker/chip, không đọc/ghi ngữ cảnh nhớ; hành vi URL warehouse hiện tại trên màn lọc (forbidden + reset) giữ nguyên.

### 3.2. Thuật toán resolve ngữ cảnh (`resolveScreen`)

Gọi trong `effect` phản ứng theo `state.params()['warehouse']` và `contextService.warehousesReady()` ở 4 nơi: list screen (11 màn), home, policy, audit. Trạng thái `provenance`: `'none' | 'url' | 'memory' | 'user'`.

1. **Chưa có `warehouse:read`:** `resolved = true`, `effectiveCode = ''`, `provenance = 'none'`; không đọc bộ nhớ. Nếu màn lọc và URL có `warehouse` → `urlForbidden = true` (giữ hành vi hiện tại: message `INV_WAREHOUSE_FORBIDDEN` + nút reset).
2. **Có quyền, chưa tải xong danh sách kho:** `resolved = false` (màn hiển thị loading skeleton; **không** gọi API dữ liệu nghiệp vụ). Danh sách kho tải bằng `ensureWarehouses()` (pageThrough `listWarehouses({page, size:200})` đến hết `total_pages`, giới hạn an toàn 100 trang, tái sử dụng kết quả trong shell; lỗi mạng → `warehousesFailed=true`, `warehousesReady=true`, không ném lỗi).
3. **URL có `warehouse=<code>` (không rỗng):**
   - `provenance = 'url'`. Nếu `code` trùng `memoryAppliedCode` đã hydrate ở bước 5 → giữ `provenance = 'memory'` (để fallback forbidden hoạt động đúng sau hydrate).
   - `found = warehouses.find(code)`.
   - Màn lọc + không tìm thấy → `urlForbidden = true`, `resolved = true`, `effectiveCode = ''`; **không** áp bộ nhớ, **không** hydrate. Giữ nguyên banner forbidden + nút reset hiện có.
   - Màn không lọc + không tìm thấy → `resolved = true`, `effectiveCode = ''`, không banner lỗi, không áp bộ nhớ; giữ nguyên URL (không tự xóa).
   - Tìm thấy: `effectiveCode = code`, `effectiveWarehouse = found`, `urlForbidden = false`, `resolved = true`. Nếu `found` đang `ACTIVE` (`status === 'ACTIVE' || is_active === true`, thiếu cả hai field coi như active): ghi bộ nhớ `context.warehouseCode = code` (Q-F87-01: URL hợp lệ cập nhật bộ nhớ). Nếu inactive: không ghi đè bộ nhớ; URL vẫn giữ hành vi hiện tại (tải theo code).
4. **URL không có `warehouse`:**
   - Nếu `suppressed = true` (vừa fallback do forbidden từ bộ nhớ trong phiên màn này) → `resolved = true`, `effectiveCode = ''`, `provenance = 'none'`; không đọc bộ nhớ.
   - Đọc `context.warehouseCode`:
     - `"ALL"` → `resolved = true`, `effectiveCode = ''`, `effectiveWarehouse = null`, `provenance = 'none'`, `hasStoredWarehouse = true`; **không** hydrate URL (URL contract chỉ nhận mã kho).
     - `code` → validate `found && isActive(found) && canReadWarehouse`:
       - Hợp lệ: `effectiveCode = code`, `effectiveWarehouse = found`, `provenance = 'memory'`, `resolved = true`. Nếu màn thuộc `WAREHOUSE_URL_SCREENS` và chưa hydrate cho cặp `(screenKey, code)` này → gọi `onHydrate(code)` **một lần** (screen patch `{ warehouse: code }` với `replace=true`, đánh dấu history replace). Ghi nhận `memoryAppliedCode = code` để lần resolve kế tiếp (URL đã có `code`) vẫn giữ `provenance = 'memory'`.
       - Không hợp lệ (không tồn tại/inactive): xóa field `warehouseCode` khỏi section `context` (nếu là mã) và `resolved = true`, `effectiveCode = ''`, `provenance = 'none'`; **không** lỗi/không banner, **không** hydrate.
     - Không có field → `resolved = true`, `effectiveCode = ''`, `provenance = 'none'`, `hasStoredWarehouse = false`.
5. **Không get dữ liệu trước resolve:** list screen `load()` nếu `!ctx.resolved()` → `loading=true; return;`; home effect chỉ gọi `syncOverview` khi `ctx.resolved()`; `listKeyValue`/`queryKey` chứa `resolved`, `effectiveWarehouseId`, `urlForbidden` để load đúng 1 lần khi resolve xong.

### 3.3. Hành động người dùng & URL

| Hành động | Xử lý bộ nhớ | URL (list/home/policy/audit `state.patch`) | Hệ quả |
| :--- | :--- | :--- | :--- |
| Chọn kho A ở picker/chip hoặc filter picker (`stock-card`/`reports`) | `selectWarehouse('A')`: ghi `context.warehouseCode='A'`, `provenance='user'`, `suppressed=false` | `{ warehouse: 'A', warehouse_id: null, page: null }` (history push) | Màn lọc reload dữ liệu A; màn không lọc chỉ hiển thị chip; context giữ xuyên màn |
| Chọn "Tất cả kho" | `selectAll()`: ghi `context.warehouseCode='ALL'` | `{ warehouse: null, warehouse_id: null, page: null }` | Dữ liệu toàn bộ kho được phép; không tự áp lại kho A cũ khi quay lại |
| Bấm "Bỏ chọn kho" (quên ngữ cảnh) | `forgetWarehouse()`: xóa field `warehouseCode` khỏi `context`; `suppressed=false` | `{ warehouse: null, warehouse_id: null, page: null }` (replace nếu đang không có param) | Về chưa có ngữ cảnh; nút bỏ chọn disabled; dữ liệu ALL |
| URL `?warehouse=B` hợp lệ khi nhớ A | Ghi đè bộ nhớ thành B (bước 3) | Không đổi URL; dữ liệu tải 1 lần theo B | B thắng tuyệt đối, không nháy A |
| URL `?warehouse=B` không hợp lệ (màn lọc) | Không đọc/áp bộ nhớ A | Giữ nguyên URL B; banner `INV_WAREHOUSE_FORBIDDEN` + nút reset hiện có | Reset = `clearStoredWarehouseForForbiddenReset()` + patch `{warehouse:null, warehouse_id:null, page:null}` replace → về ALL, **không** tái áp A |
| API trả `INV_WAREHOUSE_FORBIDDEN` khi `provenance='memory'` | `handleMemoryForbidden`: xóa `warehouseCode`, `suppressed=true`, `fallbackUsed=true`, `provenance='none'` | Patch `{warehouse:null, warehouse_id:null, page:null}` replace | Ẩn lỗi forbidden; retry đúng 1 lần với ALL; nếu retry lỗi khác → hiện lỗi thường |
| API trả `INV_WAREHOUSE_FORBIDDEN` khi `provenance` là `url`/`user` | Không tự xóa bộ nhớ | Không đổi | Giữ hiển thị lỗi/nút retry hiện tại (hành vi URL không đổi) |
| Đổi tenant/đăng xuất rồi user khác đăng nhập | Key theo tenant+user hiệu lực mới; key cũ còn trong storage nhưng không đọc/áp | URL có thể còn param cũ? Khi đăng nhập mới Core điều hướng mặc định; nếu mở lại URL cũ có `warehouse=A` mà user mới không quyền → hành vi URL hiện tại (forbidden), không rò bộ nhớ của user cũ | Không leak DOM/URL/request từ key người khác |

### 3.4. Không nháy, không tải 2 lần, Back/Forward & lịch sử

- `InventoryListStateService.bind()` **seed `params` đồng bộ** từ `route.snapshot.queryParamMap` trước khi subscribe `queryParamMap` (chuẩn hóa alias như hiện tại). Tránh effect đọc `{}` và tưởng URL không có `warehouse`.
- Khi hydrate từ bộ nhớ: gọi `patch({ warehouse: code, warehouse_id: null }, true)` với `replaceUrl: true`; đồng thời gọi `InventoryNavigationService.markNext('replace')` để shell phát `emitModuleRouteChange(hostElement, { moduleKey: 'inventory', path: pathOnly, query, source: 'web-component', history: 'replace' })`; Core host `module-screen-host.component.ts:102-108` dùng `replaceUrl: result.target.history !== 'push'`. Vì vậy browser history không thêm entry; Back không bị kẹt vòng; F5 giữ URL đã hydrate.
- `promise` navigate lỗi/bị hủy phải `clear()` cờ history để không ảnh hưởng điều hướng sau; NavigationEnd tiêu thụ cờ một lần (`consume()`).
- Các lời gọi `patch(patchObj, true)` (replace) hiện có (ví dụ `prepareReportDefaults`) cũng phát history `replace` cho nhất quán; các thao tác người dùng (đổi filter/sort/page/drawer) vẫn `push`.
- Khi Browser Back/Forward làm đổi `route`: shell đã có `browserSyncPending` không echo lại route; màn nhận `state.params()` mới → resolve lại theo URL. Nếu URL đích không có `warehouse`, bước 4 áp bộ nhớ (nếu hợp lệ) với `replaceUrl` — replace không tạo entry mới nên Back/Forward ổn định.
- **Không gọi API dữ liệu khi chưa resolve:** list gate `ctx.resolved()`; home effect chờ `ctx.resolved()`; `warehouseGate` cũ thay bằng `resolved` (đã bao gồm danh sách kho). Kế hoạch network QA: deep link B khi nhớ A chỉ có **1** request danh sách dữ liệu mang `warehouse_id=B` (và các request `GET /warehouses` phục vụ validate); không có request với `warehouse_id=A` hoặc không có `warehouse_id`.

### 3.5. Fallback forbidden do bộ nhớ — contract chi tiết

- Chỉ kích hoạt khi **đồng thời**: `error.code === 'INV_WAREHOUSE_FORBIDDEN'`; `provenance() === 'memory'`; `fallbackUsed === false`; request là dữ liệu màn hình (list `load`, home `getWorkspaceOverview`).
- Xử lý đồng bộ một lần: `fallbackUsed = true`; `suppressed = true`; xóa `context.warehouseCode`; cập nhật signals `resolved=true`, `effectiveCode=''`, `effectiveWarehouse=null`, `provenance='none'`, `hasStoredWarehouse=false`; screen gọi callback `resetUrl()` (patch `{warehouse:null, warehouse_id:null, page:null}` replace) rồi `retry()` (list: `refreshList()`; home: `syncOverview(null, key baru)`).
- Screen **không** set `errorText`/`forbiddenWarehouse` cho lỗi đã handled (`handleMemoryForbidden(code, callbacks) === true`). Nếu retry phát sinh lỗi khác → hiển thị lỗi bình thường kèm retry.
- Nếu request secondary (ví dụ drawer submit) trả `INV_WAREHOUSE_FORBIDDEN` không thuộc luồng resolve list/home: không tự động fallback; giữ xử lý lỗi field/form hiện tại; server vẫn chặn. (Ghi rõ limitation.)
- Không `console.error`; không toast lỗi forbidden do bộ nhớ; test S-F87-09 kiểm 0 request với kho cấm (sau retry) và 0 thông báo forbidden.

### 3.6. Danh tính tenant/user trong module UI

| Module | Nguồn hiện có | Thay đổi thiết kế |
| :--- | :--- | :--- |
| `inventory` | `module-web-component-loader` set property `context`, `tenant`, `user`; shell chưa khai báo nhận | `InventoryPluginShellComponent` thêm `@Input() set context(value)` + `@Input() set tenant(value)` + `@Input() set user(value)`; setter ghi vào `InventoryRuntimeService` (`tenantId`, `userId` signals, sanitize qua `isValidWorkingContextId`; ưu tiên `context.tenant.id`/`context.user.id`, fallback `tenant.id`/`user.id`, còn lại giữ rỗng). `identityReady = computed(() => isValidWorkingContextId(tenantId()) && isValidWorkingContextId(userId()))`. Không đọc `openerp_user`/token trực tiếp trong module |
| `attendance` | `@Input() context: PluginContext` có `user`, chưa có `tenant` trong interface | Bổ sung `tenant?: { id?: string } \| null` vào interface `PluginContext`; lấy `context.tenant.id` + `context.user.id` (hoặc `context.userId` nếu có) qua helper; thiếu → tắt ghi nhớ |
| `catalog` | `CatalogPluginShellComponent` chưa có input context/tenant/user | Thêm `@Input() set context/tenant/user` ghi `tenantId`/`userId` vào `CatalogRuntimeService`; `catalog-admin` đọc runtime |
| `document-template` | `DocumentTemplateAppComponent` `@Input context` có `tenant`/`user` | Dùng trực tiếp `context.tenant.id` + `context.user.id` |
| `employee` | `@Input() set context(ctx: any)` hiện chỉ set language | Đọc `ctx.tenant.id` + `ctx.user.id` lưu vào field/signal; validate pattern |
| `core settings` | Core web `AuthService.user()` có `tenant_id`, `user_id`; `ModuleContextService` dựng `context` | Tạo/đặt helper nhỏ trong core settings (dùng `AuthService.user()` qua service hiện có) truyền `{scope:'core-settings', tenantId: user.tenant_id, userId: user.user_id}`; không lộ token; nếu user null → tắt ghi nhớ |

- Key được tính lại mỗi lần đọc/ghi từ `tenantId/userId` hiện tại (không cache key toàn cục). Đổi tenant Core reload toàn trang (`module-context.service.ts:35-39`); impersonation/đăng nhập mới dựng context mới → key đúng danh tính hiệu lực (Q-F87-11). Logout core chỉ xóa key phiên (`openerp_token`, refresh token, session id, `openerp_user`) nên key `openerp.ctx.v1.*` còn lại đúng yêu cầu giữ ngữ cảnh khi đăng nhập lại cùng tài khoản.

---

## 4. Inventory P0 — thiết kế triển khai chi tiết

### 4.1. Service & helper inventory

| File (mới/sửa) | Contract |
| :--- | :--- |
| `plugins/inventory/web/src/app/core/inventory-working-context.ts` (mới) | Typed facade trên `@shared/utils/working-context`: `InventoryIdentity` (scope `'inventory'`), `INVENTORY_SCOPE = 'inventory'`, `readInventoryContext(identity)`, `readInventoryDefaults(identity)`, `writeInventoryWarehouseCode(identity, code: string \| null)` (`null` xóa field, nếu section rỗng xóa section), `writeInventoryDefaults(identity, patch)` (merge + sanitize), `sanitizeReceiptType`, `sanitizeIssueType`, `sanitizeWarehouseType`, `sanitizeBinMode`, `sanitizeScopeType`, `sanitizeBranchCode`, `sanitizeBaseUomCode`, `sanitizeReportPeriod({from,to})`, hằng `APPROVED_RECEIPT_TYPES`, `APPROVED_ISSUE_TYPES`, `APPROVED_WAREHOUSE_TYPES`, `APPROVED_BIN_MODES`, `APPROVED_SCOPE_TYPES` |
| `plugins/inventory/web/src/app/core/inventory-working-context.service.ts` (mới) | `@Injectable({ providedIn: 'root' })`. Signals: `warehouses`, `warehousesReady`, `warehousesFailed`, `resolved`, `effectiveCode` (`''` khi ALL/unset), `effectiveWarehouse`, `urlForbidden`, `provenance`, `hasStoredWarehouse`, `identityReady`, `canUseContext`. Methods contract §4.1.1 |
| `plugins/inventory/web/src/app/core/inventory-navigation.service.ts` (mới) | `@Injectable({providedIn:'root'})`: `markNext('push'\|'replace')`, `consume(): 'push'\|'replace'`, `clear()`. Shell NavigationEnd dùng `consume()` để truyền `history` vào `emitModuleRouteChange` |
| `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts` (sửa) | Nhận `context`/`tenant`/`user`; `KEEP_WAREHOUSE_SCREENS` mở rộng toàn bộ `SCREEN_KEYS`; `emitRoute(url, history)` truyền `history` vào `emitModuleRouteChange`; không đổi route/alias |
| `plugins/inventory/web/src/app/core/inventory-list-state.service.ts` (sửa) | `bind()` seed `params` từ `route.snapshot.queryParamMap` (alias normalize), sau đó subscribe; `patch(patch, replace)` khi `replace=true` gọi `navigation.markNext('replace')` trước `router.navigate([], { relativeTo: this.route, queryParams, queryParamsHandling: 'merge', replaceUrl: true })`; lỗi/hủy navigate gọi `navigation.clear()`. Không đổi tên key storage cột cũ |
| `plugins/inventory/web/src/app/core/inventory-runtime.service.ts` (sửa) | Thêm `tenantId = signal('')`, `userId = signal('')`, `identityReady` |
| `plugins/inventory/web/src/app/components/inventory-context-bar.component.{ts,html}` (mới) | Component dùng chung trong plugin cho list/policy/audit: inputs `hostId` (bắt buộc), `warehouses: WarehouseDto[]`, `valueCode: string`, `valueText: string`, `showPicker: boolean`, `showForget: boolean`, `canReadWarehouse: boolean`; outputs `warehouseChange = output<string>()` (mã kho hoặc `''` cho ALL), `forget = output<void>()`. Template tách `.html`; giữ ID xem §4.9; nhãn dùng i18n; `select` có `aria-label`/`title`; nút bỏ chọn có `title`/`aria-label`; mobile touch ≥ 40px |

#### 4.1.1. Contract `InventoryWorkingContextService`

```ts
type Provenance = 'none' | 'url' | 'memory' | 'user';

interface ResolveOptions {
  screenKey: string;
  urlCode: string;
  usesWarehouseFilter: boolean; // true cho stock/receipts/issues/transfers/stocktakes/stock-card/reports
  hydrateUrl: boolean;          // true cho WAREHOUSE_URL_SCREENS
  onHydrate: (code: string) => void; // screen patch warehouse=code replace
}

interface MemoryForbiddenCallbacks {
  resetUrl: () => void; // patch warehouse:null, warehouse_id:null, page:null (replace)
  retry: () => void;    // gọi đúng 1 lần
}
```

| Method | Contract |
| :--- | :--- |
| `ensureWarehouses(): void` | Idempotent; gọi `listWarehouses({page, size:200})` lặp đến `total_pages` (cap 100 trang), set `warehouses`, `warehousesReady=true`; lỗi → `warehousesFailed=true`, `warehousesReady=true`, không toast/console.error |
| `resolveScreen(options: ResolveOptions): void` | Thuật toán §3.2; idempotent theo `(screenKey, urlCode, warehousesReady)`; reset `fallbackUsed/suppressed` khi đổi `screenKey` mount; lưu `memoryAppliedCode` để giữ `provenance='memory'` sau hydrate; không gọi `onHydrate` quá 1 lần cho cùng cặp `(screenKey, code)` |
| `selectWarehouse(code: string): void` | Validate `code` có trong `warehouses`; ghi `context.warehouseCode = code`; set `effectiveCode`, `effectiveWarehouse`, `provenance='user'`, `suppressed=false`, `hasStoredWarehouse=true` |
| `selectAll(): void` | Ghi `context.warehouseCode='ALL'`; `effectiveCode=''`, `effectiveWarehouse=null`, `provenance='user'`, `suppressed=false`, `hasStoredWarehouse=true` |
| `forgetWarehouse(): void` | Xóa field `warehouseCode`; `effectiveCode=''`, `effectiveWarehouse=null`, `provenance='none'`, `suppressed=false`, `hasStoredWarehouse=false` |
| `clearStoredWarehouseForForbiddenReset(): void` | Như `forgetWarehouse()` + `urlForbidden=false`; dùng cho nút reset banner forbidden |
| `handleMemoryForbidden(errorCode: string \| undefined, cb: MemoryForbiddenCallbacks): boolean` | Trả `true` nếu đã xử lý fallback (chỉ khi `INV_WAREHOUSE_FORBIDDEN` + `provenance==='memory'` + `!fallbackUsed`); thực hiện §3.5: clear bộ nhớ, `suppressed=true`, signals ALL, gọi `cb.resetUrl()` rồi `cb.retry()`; ngược lại `false` |
| `resolveFormPrefill(urlCode: string \| undefined): { code: string; warehouse: WarehouseDto \| null; source: 'url' \| 'context' \| 'single' \| 'none' }` | Cho drawer tạo chứng từ: (1) `urlCode` có & tìm thấy trong `warehouses` → dùng (source `url`); (2) context hiệu lực có code & active → dùng (`context`); (3) nếu section `context` **không** có `warehouseCode` (unset, không phải ALL) và `warehouses` active có đúng 1 kho → dùng kho đó (`single`, Q-F87-04); (4) còn lại `none` |
| `readDefaults()` | Trả `InventoryDefaults` đã sanitize (từ `defaults` section); không có → `{}` |
| `recordVoucherCreated(input: { kind: 'receipt' \| 'issue' \| 'transfer' \| 'stocktake'; warehouseCode: string; voucherType?: string; toWarehouseCode?: string; stocktakeScopeType?: string; stocktakeBlindCount?: boolean }): void` | Ghi `context.warehouseCode = input.warehouseCode` (nếu safe token; kể cả khi trước đó unset/ALL, đây là ngữ cảnh đang làm) và `defaults`: `receiptType`/`issueType` theo kind (nếu có), `toWarehouseCode` (transfer, nếu khác nguồn), `stocktakeScopeType`/`stocktakeBlindCount` (stocktake) |
| `recordWarehouseCreated({warehouseType, binMode, branchCode})` | Ghi 3 field vào `defaults` (sanitize; branchCode chỉ khi có) |
| `recordSkuCreated(baseUomCode: string)` | Ghi `baseUomCode` vào `defaults` nếu qua pattern |
| `recordReportPeriod(from: string, to: string): boolean` | Chỉ khi cả hai ngày ISO hợp lệ và `from <= to`; ghi `defaults.reportPeriod` |
| `readReportPeriod()` | Trả `{from,to}` hợp lệ hoặc `null` |

### 4.2. Context bar / chip / picker / bỏ chọn

- **Nhãn hiển thị:** `inventory.context.warehouse.label` = "Kho đang thao tác"; giá trị `CODE - Name` (fallback `code`) hoặc `inventory.context.warehouse.all` = "Tất cả kho" khi ALL/chưa có. Không chỉ dựa vào màu; có `title` (tooltip nghiệp vụ) và `aria-label` trên picker/nút.
- **List screens (11 màn):** thay block `warehouseContextVisible`/context bar hiện có bằng component `inventory-context-bar`:
  - `showContextBar = canReadWarehouse()` (dùng permission service; bỏ qua nếu không có quyền).
  - `showPicker = screenKey() !== 'stock-card' && screenKey() !== 'reports'`.
  - `valueCode = ctx.effectiveCode()`; `valueText = ctx.effectiveWarehouse() ? 'CODE - Name' : t('inventory.context.warehouse.all')`.
  - `showForget = ctx.hasStoredWarehouse() || Boolean(state.params()['warehouse'])` (cho phép xóa cả khi URL explicit nhưng chưa lưu? URL hợp lệ đã lưu; vẫn bật khi có param để quên).
  - `warehouseChange`: code rỗng → `ctx.selectAll()`; code khác rỗng → `ctx.selectWarehouse(code)`; sau đó `state.patch({ warehouse: code || null, warehouse_id: null, page: null })`. Với `stock-card`/`reports`, filter picker trong toolbar gọi cùng handler (qua `onFilterChange` key `warehouse`) để đồng bộ bộ nhớ.
  - `forget`: `ctx.forgetWarehouse()`; `state.patch({ warehouse: null, warehouse_id: null, page: null })`.
  - Banner forbidden hiện có giữ nguyên ID `hostId + '-warehouse-forbidden'` + nút `hostId + '-btn-clear-warehouse'`; handler đổi thành `clearStoredWarehouseForForbiddenReset()` + patch URL (`replace=true`, để không thêm history khi reset? giữ push/replace: dùng `replace=true` cho reset an toàn).
- **Home:** giữ picker `inventory-home-warehouse-picker` trong toolbar; thêm `<span id="inventory-home-warehouse-context-label">` nhãn; thêm `<span id="inventory-home-warehouse-context-value">` hiển thị `CODE - Name` hoặc "Tất cả kho" (bọc wrap gọn, mobile không tràn); thêm nút `inventory-home-btn-forget-warehouse` (variant outline, size sm, mobile ≥40px); giữ nút reset trong banner forbidden `inventory-home-btn-clear-warehouse` (handler clear stored + URL) và ID `inventory-home-warehouse-forbidden`. Picker có `[title]` dùng key copy nghiệp vụ mới; `[aria-label]` = nhãn.
- **Policy & audit:** chèn `<app-inventory-context-bar [hostId]="'inventory-policy'" [warehouses]="ctx.warehouses()" [valueCode]="ctx.effectiveCode()" [valueText]="contextValueText()" [showPicker]="true" [showForget]="showForget()" [canReadWarehouse]="canReadWarehouse()" (warehouseChange)="onContextWarehouseChange($event)" (forget)="onForgetWarehouse()" />` (audit dùng `hostId="inventory-audit"`) ngay dưới header/toolbar hoặc trên vùng nội dung; `showPicker=true`; `showForget` theo trạng thái; đổi kho → `ctx.selectWarehouse(code)` hoặc `ctx.selectAll()` + `state.patch({ warehouse: code || null })` (policy/audit state bind giữ param; không reload dữ liệu vì không có trong query key). `hydrateUrl=false`; nếu URL có `warehouse` hợp lệ → hiển thị chip; không hợp lệ → chip ALL/none, không banner lỗi, không đổi URL.
- **Màn không lọc dữ liệu:** chỉ hiển thị chip/đổi/xóa; không thêm filter; không gọi lại API danh sách khi đổi kho (`SCREEN_LIST_QUERY_KEYS` giữ nguyên).

### 4.3. Smart defaults form tạo mới (whitelist & luồng áp)

Nguyên tắc chung: mọi giá trị khôi phục phải validate lại theo enum/danh mục/quyền hiện tại; sai → bỏ qua im lặng, dùng mặc định lần đầu; chỉ ghi **sau khi tạo thành công** (trừ ngữ cảnh kho ghi khi người dùng chọn/URL hợp lệ hoặc tạo chứng từ thành công); người dùng luôn sửa được; không đổi payload/API/validation hiện có.

| Form / trường | Field bộ nhớ | Mặc định khi chưa có / không hợp lệ | Khi nào ghi | Validate khi áp | Mã/i18n/ID |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Drawer tạo phiếu: Kho nguồn (receipt/issue/transfer/stocktake) | `context.warehouseCode` | URL `warehouse` hợp lệ → context hiệu lực (A) → nếu unset (không phải ALL) và đúng 1 kho active → kho đó (Q-F87-04) → trống | Khi chọn kho hợp lệ/URL hợp lệ; khi tạo chứng từ thành công ghi kho nguồn | Tồn tại trong `warehouses`; context yêu cầu active; URL giữ hành vi hiện tại | `state.get('warehouse')` vẫn ưu tiên; picker `inventory-create-input-warehouse` giữ; không thêm ID |
| Loại phiếu nhập | `defaults.receiptType` | `PURCHASE_IN` | Lưu khi `createReceipt` thành công | Thuộc `receiptTypeOptions` (4 enum) | `inventory-create-select-voucher-type` giữ |
| Loại phiếu xuất | `defaults.issueType` | `DELIVERY_OUT` | Lưu khi `createIssue` thành công | Thuộc `issueTypeOptions` (5 enum) | `inventory-create-select-voucher-type` giữ |
| Kho đích chuyển kho | `defaults.toWarehouseCode` | Trống | Lưu khi `createTransfer` thành công | Mã tồn tại trong `warehouses`, **khác** kho nguồn; nếu bằng nguồn thì bỏ qua (trống) | `inventory-create-input-to-warehouse` giữ |
| Kiểm kê: loại phạm vi | `defaults.stocktakeScopeType` | `FULL` | Lưu khi `createStocktake` thành công | `FULL` hoặc `CYCLE`; nếu `CYCLE` cần nguồn có bin (logic hiện có) | `inventory-create-select-scope` giữ |
| Kiểm kê: không cho xem tồn (blind) | `defaults.stocktakeBlindCount` | `true` | Lưu khi `createStocktake` thành công | boolean | `inventory-create-toggle-blind` giữ |
| Tạo kho: loại kho | `defaults.warehouseType` | `PHYSICAL` | Lưu khi `createWarehouse` thành công | Thuộc 4 enum `warehouseTypeOptions` | `inventory-warehouse-drawer-input-type` giữ |
| Tạo kho: chế độ ô kệ | `defaults.binMode` | `NONE` | Lưu khi `createWarehouse` thành công | `NONE`/`SIMPLE`/`FULL_TREE` | `inventory-warehouse-drawer-input-bin-mode` giữ |
| Tạo kho: chi nhánh | `defaults.branchCode` | Ưu tiên: `branchCode` nhớ hợp lệ → chi nhánh của kho ngữ cảnh A (`selectedWarehouse.branch_code` nếu có) → trống | Lưu `branchCode` khi tạo kho thành công và có chọn | Map sang `branch_id` qua `branchOptions()`/`branches` (`branch.code` khớp; `branchesAvailable` true); không lưu UUID | `inventory-warehouse-drawer-input-branch` giữ |
| Tạo SKU: đơn vị cơ bản | `defaults.baseUomCode` | Trống | Lưu khi `createSku` thành công | Pattern `baseUomCode` (không có API danh mục UoM độc lập; validate format + trim) | `inventory-sku-drawer-input-base-uom-code` giữ |
| Ngày chứng từ / ngày hủy sổ | Không lưu | `todayIso()` mỗi lần mở (reverse drawer); form tạo hiện chưa có trường ngày | — | Nếu sau này thêm trường ngày: mặc định hôm nay tươi, không đọc/ghi storage | `inventory-reverse-input-posting-at` giữ (nếu component bị tái sử dụng giữa các lần mở, reset `todayIso()` khi mở voucher mới) |
| Báo cáo XNT `from`/`to` | `defaults.reportPeriod` | `firstOfMonthIso()` → `todayIso()` (như hiện tại) | Khi màn `reports` XNT có cặp `from`/`to` hợp lệ (`from<=to`) từ URL hoặc người dùng nhập | ISO ngày lịch hợp lệ, `from<=to`; chỉ áp khi URL **không có cả** `from` và `to`; nếu URL có một trong hai → URL thắng, không bù | `inventory-report-filter-from/to` giữ; patch `from/to` replace |

Chi tiết triển khai:
- `InventoryCreateDrawerComponent.resolvePrefills()`: thay lời gọi `api.listWarehouses({q: warehouseCode})` bằng dữ liệu `ctx.warehouses()` (chờ `warehousesReady`; nếu chưa sẵn thì effect theo dõi `ctx.warehousesReady()` rồi resolve một lần). Thứ tự áp: `warehouse` (từ `resolveFormPrefill(state.get('warehouse'))`), `sku` (giữ logic hiện tại), `voucherType` (từ `ctx.readDefaults()` theo kind, fallback hiện tại), `toWarehouse` (transfer), `scopeType`/`blindCount` (stocktake, đặt scope trước khi gọi `onWarehouseChanged` để nạp bin nếu CYCLE). Effect theo `kind()` hiện đang reset `voucherType`; sửa để chỉ reset khi đổi kind thực sự, dùng giá trị nhớ nếu hợp lệ.
- Lưu sau thành công: trong `submitReceipt`/`submitIssue`/`submitTransfer`/`submitStocktake` (nhánh `next` sau khi có id/ghi sổ thành công) gọi `ctx.recordVoucherCreated({ kind, warehouseCode, voucherType, toWarehouseCode?, stocktakeScopeType?, stocktakeBlindCount? })` (đúng kiểu input §4.1.1) trước `this.state.patch`/`saved.emit()`. Không ghi khi lỗi/bị hủy.
- `InventoryWarehouseDrawerComponent` mode create: khi `branchesAvailable()` có dữ liệu và lần đầu vào create, áp defaults (warehouseType/binMode/branchCode→branchId theo ưu tiên D7); không ghi đè nếu người dùng đã nhập (dùng cờ `prefilledCreate`). Khi tạo thành công gọi `ctx.recordWarehouseCreated` trước emit.
- `InventorySkuDrawerComponent` mode create: áp `baseUomCode` từ `ctx.readDefaults().baseUomCode` (nếu khác rỗng và người dùng chưa nhập); tạo thành công gọi `ctx.recordSkuCreated(base)` trước emit.
- `prepareReportDefaults()` (reports XNT): khi URL thiếu cả `from` và `to` → lấy `ctx.readReportPeriod()` hợp lệ hay fallback first-of-month/today; patch replace như hiện tại. Khi state/reports XNT có cặp `fromDate`/`toDate` hợp lệ (`!rangeInvalid()`) → ghi `ctx.recordReportPeriod(from, to)` (idempotent, gọi sau khi validate; không ghi khi thiếu một ngày hoặc `from>to`). Không áp cho aging (không có `from/to`).
- Không thêm payload/trường mới vào request; không đổi schema API.

### 4.4. "Tạo phiếu mới cùng kho" sau lưu/ghi sổ

- **Vị trí:** footer 4 drawer chi tiết (receipt/issue/transfer/stocktake), đặt trước/ cạnh nút Đóng theo `app-form-actions` (nút phụ trước, không thêm nền/viền trong `[drawer-footer]`):
  - `inventory-receipt-drawer-btn-create-next`
  - `inventory-issue-drawer-btn-create-next`
  - `inventory-transfer-drawer-btn-create-next`
  - `inventory-stocktake-drawer-btn-create-next`
- **Nhãn i18n:** `inventory.create.next.receipt` ("Tạo phiếu nhập mới cùng kho {code}"), `.issue` ("Tạo phiếu xuất mới cùng kho {code}"), `.transfer` ("Tạo phiếu chuyển mới cùng kho {code}"), `.stocktake` ("Tạo kiểm kê mới cùng kho {code}"); `en`: "New receipt for {code}", "New issue for {code}", "New transfer for {code}", "New stocktake for {code}".
- **Điều kiện hiển thị:** có quyền tạo (`canCreate` input truyền từ list: receipt/issue/transfer = `perms.has('inventory:voucher:manage')`; stocktake = `perms.has('inventory:stocktake:manage')`) **và** xác định được mã kho của chứng từ/session đang xem (`warehouse_code`/`from_warehouse_code` cho voucher; `warehouse_code` cho stocktake; fallback `ctx.effectiveCode()` nếu voucher chưa có code). Không hiện khi thiếu quyền (không nút chết). Với detail ở mọi trạng thái chứng từ (`DRAFT`, `READY_TO_RECEIVE`, `IN_QC`, `POSTED`, `IN_TRANSIT`, `COUNTING`, `REVIEWING`, `RECEIVED_WITH_DISCREPANCY`) vẫn hiện vì mục tiêu là tạo phiếu mới cùng kho; không phụ thuộc trạng thái chứng từ.
- **Hành vi:** drawer emit output mới `createNext = output<{ kind: 'receipt'|'issue'|'transfer'|'stocktake'; warehouseCode: string }>()`; list screen handler `onCreateNext(event)`:
  1. Chống double-click: cờ/nút disable trong drawer khi đã emit; handler idempotent (nếu `drawer() === 'create'` bỏ qua).
  2. Xác định mã kho `code`; nếu có trong `ctx.warehouses()` và active → `ctx.selectWarehouse(code)`; nếu không có trong danh sách nhưng là mã hợp lệ từ DTO → `ctx.selectWarehouse` bỏ qua (không ghi); vẫn dùng URL param `warehouse: code` để form prefill.
  3. Patch `state.patch({ drawer: 'create', kind: event.kind === 'receipt' ? 'receipt' : event.kind, id: null, step: null, confirm: null, edit: null, warehouse: code, warehouse_id: null })` **không** đụng `q/status/sort/direction/page/size/order/hidden/tab/report/from/to` → giữ filter/sort/page/cột của danh sách phía sau. Không reset `page` (AC-05(e)); nếu `code` trùng URL hiện tại thì không đổi URL ngoài drawer/kind/id.
  4. Drawer tạo mới là component mới (`@if drawer() === 'create'` tách nhánh khỏi `@if drawer() === 'receipt'`), do đó form sạch: không mang `lines`, `referenceCode`, `selectedBinIds`, `errorText`, `fieldErrors` của phiếu trước; prefill theo §4.3 (kho = code, loại phiếu = mặc định nhớ theo kind, kho đích/scope/blind theo defaults). Không gọi API tạo trùng; không đổi chứng từ vừa lưu.
  5. Đóng form bẩn vẫn dùng `confirm: 'discard'` hiện có (`inventory-create-btn-cancel` → `inventory-create-btn-confirm-discard`/`-cancel-confirm`); vì là form mới với `dirty()` chỉ tính dữ liệu mới.
- **Lưu ý dữ liệu:** không copy dòng SKU/số lượng/giá/lý do/reference/serial/lô của phiếu trước sang form mới; chỉ prefill ngữ cảnh an toàn.

### 4.5. Quick action chi tiết kho

- **Vị trí:** `inventory-warehouse-drawer.component.html` footer, chỉ khi `mode() === 'detail'` và `!editMode()`; ẩn hoàn toàn nếu thiếu quyền (không disabled) và **không** hiển thị ở mode `create`/`edit`. Thứ tự nút phụ trước nút Đóng; cho phép `flex-wrap`; không thêm nền/viền trong `[drawer-footer]`; mobile nút ≥ 40px (dùng `app-sharp-button size="sm"`, container footer đã đảm bảo touch rule).
- **Nút & quyền:**

| Nút / ID | Điều kiện quyền | Hành vi |
| :--- | :--- | :--- |
| `inventory-warehouse-btn-quick-receipt` — "Nhập kho" | `inventory:voucher:manage` | Set ngữ cảnh kho hiện tại (`ctx.selectWarehouse(code)`), rồi `router.navigate(['/receipts'], { queryParams: { warehouse: code, drawer: 'create', kind: 'receipt' } })` |
| `inventory-warehouse-btn-quick-issue` — "Xuất kho" | `inventory:voucher:manage` | Set ngữ cảnh + `/issues?warehouse=code&drawer=create&kind=issue` |
| `inventory-warehouse-btn-quick-stocktake` — "Kiểm kê" | `inventory:stocktake:manage` | Set ngữ cảnh + `/stocktakes?warehouse=code&drawer=create&kind=stocktake` |
| `inventory-warehouse-btn-quick-stock` — "Xem tồn kho" | `inventory:stock:read` | Set ngữ cảnh + `/stock?warehouse=code` |

- Nguồn kho: `warehouse()` DTO của drawer; nếu đang detail mà `warehouse()` null (đang tải) → ẩn nút (không disable chết). `code` hợp lệ mới điều hướng. Không thay đổi trạng thái/SoD; mở form tạo qua query `drawer=create&kind=receipt|issue|stocktake` hiện có; form prefill theo warehouse trên URL/ngữ cảnh. Nếu người dùng thiếu quyền tạo phiếu nhưng có `stock:read` → chỉ thấy "Xem tồn kho". V1 không có `voucher:manage` → không thấy Nhập/Xuất; nếu có `stock:read` vẫn thấy Xem tồn.
- Drawer inject `InventoryPermissionService`, `Router`, `InventoryWorkingContextService`; không cần output mới lên list (điều hướng trong plugin memory router). Sau khi rời `/warehouses` sang `/receipts` với `warehouse=code`, list screen đích resolve URL code và mở drawer tạo; ngữ cảnh nhớ cập nhật code.

### 4.6. Dòng tồn / SKU / lô & thẻ kho

| Vị trí | Hiện trạng | Thiết kế |
| :--- | :--- | :--- |
| Context menu dòng `skus` — "Xem thẻ kho" | `goStockCard(sku_code, '')` làm mất kho (`inventory-list-screen.component.ts:1388`) | Truyền `ctx.effectiveCode()` (kho ngữ cảnh nếu có, `''` nếu ALL/unset); `goStockCard(sku, wh)` giữ `?sku=X&warehouse=A`; nếu context A chưa hydrate URL thì `stock-card` là màn URL → tự hydrate A nếu cần |
| Context menu dòng `lots` (tab lots) | Chỉ lọc/lock/audit, chưa có thẻ kho | Thêm item `add('view-card', 'inventory.context.view_card', IconName.TABLE, () => this.goStockCard(String(row.sku_code), ctx.effectiveCode()))` → ID `inventory-lot-context-menu-view-card`; chỉ hiện khi `row.sku_code` có |
| Context menu dòng `lots` (tab serials) | Có `current_warehouse_code` trong cột/dữ liệu | Thêm `view-card` tương tự: `goStockCard(row.sku_code, row.current_warehouse_code || ctx.effectiveCode())` — ưu tiên kho thực của serial, fallback kho ngữ cảnh; nếu cả hai rỗng thì mở thẻ kho không warehouse (người dùng chọn) |
| Context menu dòng `stock` | Đã có `view-card` giữ SKU+kho, `create-issue` giữ SKU+kho; chưa có "Tạo phiếu nhập" | Giữ nguyên 2 mục cũ; thêm `create-receipt` (`voucher:manage`) → `router.navigate(['/receipts'], { queryParams: { drawer: 'create', kind: 'receipt', sku: row.sku_code, warehouse: row.warehouse_code } })`; ID `inventory-stock-context-menu-create-receipt`; `create-issue` giữ ID cũ `inventory-stock-context-menu-create-issue` |
| Drawer chi tiết dòng `stock` | Có nút "Xem thẻ kho" ID `inventory-stock-card-link` | Giữ ID/hành vi; thêm nút `inventory-stock-drawer-btn-create-receipt` (voucher:manage) và `inventory-stock-drawer-btn-create-issue` (voucher:manage) cùng khu vực nút, dùng `row.sku_code` + `row.warehouse_code`; ẩn khi thiếu quyền; không đổi layout ngoài wrap |
| Drawer chi tiết tồn/cột khác | Không đổi | Giữ nguyên dữ liệu/format |

- `goStockCard(sku, wh)` giữ `router.navigate(['/stock-card'], { queryParams })`; không thêm tham số lạ; nếu `wh` rỗng vẫn giữ `sku` (hành vi cũ).
- Context menu vẫn tuân thủ Zero-Emoji/icon/i18n/ID ổn định; mục mới dùng `labelKey` đã thêm (`inventory.context.create_receipt`).

### 4.7. Home, quick actions & scan box

- **Home resolve:** constructor gọi `ctx.ensureWarehouses()`; effect theo `ctx.resolved()` + `ctx.effectiveCode()` mới gọi `syncOverview`; xóa `loadWarehouses()` riêng và `warehousesReady` cục bộ (dùng tín hiệu service; map `selectedWarehouseCode/Id` từ `ctx.effectiveWarehouse()`). `state.bind('inventory-home')` seed params đồng bộ như §3.4.
- **Home picker/URL:** `onWarehouseChange`: code → `ctx.selectWarehouse(code)`; rỗng → `ctx.selectAll()`; `state.patch({ warehouse: code || null })`; `clearWarehouse()` (banner forbidden) → `ctx.clearStoredWarehouseForForbiddenReset()` + `state.patch({ warehouse: null }, true)`; thêm `forgetWarehouse()` cho nút mới → `ctx.forgetWarehouse()` + `state.patch({ warehouse: null })`.
- **Home quick action:** `go(screen, query, keepWarehouse=true)` dùng `ctx.effectiveCode()` (hoặc `state.params()['warehouse']` sau hydrate) để thêm `warehouse`; khi `keepWarehouse=false` giữ nguyên hành vi (dùng cho điều hướng rời ngữ cảnh nếu có). Quick Nhập/Xuất/Chuyển/Kiểm kê mở đúng `drawer=create&kind=receipt|issue|transfer|stocktake` + `warehouse=A`; nếu không có quyền tạo → đi danh sách trạng thái như hiện tại kèm `warehouse=A`; form tạo prefill A. `quickSearch`/`quickScan` giữ; `openAuditRow` thêm `warehouse` theo `ctx.effectiveCode()` (nếu có). `goCheck`/cards giữ logic `go()` (tự kèm warehouse nếu có) — không đổi đích/ID.
- **Scan box (`inventory-scan-box.component.ts`):**
  - Inputs giữ `hostId`, `warehouseId`, `warehouseCode`; nhận từ home `ctx.effectiveWarehouse()?.id`/code (sau resolve). Không gọi scan trước khi home resolve (scan box chỉ render trong nội dung sau resolve).
  - Khi `submit()`: gọi `api.scan(q, searchedAll() ? null : warehouseId() || null)`; lưu `searchedAll` cho lần tìm hiện tại.
  - Kết quả rỗng (`searched && results.length===0`) khi có ngữ cảnh kho (`warehouseCode` không rỗng và chưa `searchedAll`): hiển thị hint `inventory-home-scan-empty-context-hint` ("Không có kết quả trong kho đang thao tác {code}") + nút `inventory-home-scan-btn-all` ("Tìm trong tất cả kho"); khi bấm: set `searchedAll=true`, gọi lại `api.scan(q, null)`; trong lúc tìm tất cả hiển thị dấu hiệu phạm vi `inventory-home-scan-scope-all` ("Đang tìm trong tất cả kho"). Không đổi kết quả/ID dòng kết quả hiện có; thêm ID cho hint/nút/scope.
  - `onResult(item)`: kho điều hướng `whCode` = nếu `searchedAll` → `item.warehouse_code || warehouseCode()`; ngược lại (mặc định ưu tiên ngữ cảnh A như Q-F87-10) → `warehouseCode() || item.warehouse_code`. `whId` tương ứng dùng `item.warehouse_id` khi `searchedAll` ưu tiên item; còn lại `warehouseId()` ưu tiên context. Điều hướng giữ như hiện tại (SKU/BARCODE → `/stock?sku&warehouse`; LOT_NO → `/stock?q&warehouse`; SERIAL_NO → `/lots?tab=serials&serial_no[&warehouse]`; BIN_CODE → `/warehouses?drawer=warehouse&tab=locations&id&highlight[&warehouse]`) — với SERIAL_NO/BIN_CODE thêm `warehouse=whCode` nếu có (không đổi path/query khác). Khi `warehouse` trên URL đến màn đích hợp lệ → cập nhật bộ nhớ theo Q-F87-01 (ví dụ mở tồn kho B từ tìm tất cả).
  - Không âm thầm lọc kho khác khi người dùng chọn ALL: nếu ALL (`warehouseId=''`) → `api.scan(q, null)` như hiện tại, kết quả dùng `item.warehouse_code` để điều hướng.
- **Home context label/chip/forget:** xem §4.2; `inventory-home-warehouse-picker-option-all` giữ ID (lựa chọn ALL ghi `selectAll`).

### 4.8. Giữ trạng thái danh sách (filter/sort/page/cột)

- Hiện trạng đã route-driven: `InventoryListStateService` ghi URL; drawer `patch` merge query nên filter/sort/page/cột (`order`, `hidden`) giữ nguyên khi mở/đóng/lưu drawer (`refreshList()` không reset state). Thiết kế giữ nguyên cơ chế; chỉ đảm bảo:
  - `onCreateNext` chỉ patch `drawer/kind/id/step/confirm/edit/warehouse/warehouse_id` (không `page`/`sort`/`direction`/`q`/các filter/cột).
  - `clearWarehouseContext`/`forget`/context change hiện có reset `page:null` như hành vi cũ khi đổi filter kho — giữ (đổi phạm vi kho thì trang về 1); **trừ** reset trên `replace` hydration (không đổi page) và `onCreateNext` (giữ page).
  - Hydrate `warehouse` từ bộ nhớ chỉ patch `{warehouse, warehouse_id:null}` (không reset filter/sort/page/cột khác).
  - `load()` không chạy khi chưa resolve; `listKeyValue` thêm `resolved`/`effectiveWarehouseId`/`urlForbidden` để tránh tải 2 lần.
- QA xác nhận: mở stock-card/reports/receipts với filter + sort + page + cột ẩn; mở/đóng drawer, lưu, dùng "Tạo phiếu mới cùng kho", quay lại URL vẫn đúng.

### 4.9. Danh sách stable ID (giữ nguyên & mới)

**Giữ nguyên toàn bộ ID hiện có** (không đổi sang text/class), gồm tối thiểu:
- Context bar cũ: `inventory-<prefix>-warehouse-context`, `inventory-<prefix>-warehouse-picker`, `inventory-<prefix>-warehouse-picker-option-all`, `inventory-<prefix>-warehouse-picker-option-<warehouseId>`, `inventory-<prefix>-warehouse-context-value`, `inventory-<prefix>-warehouse-forbidden`, `inventory-<prefix>-btn-clear-warehouse` (với `<prefix>` ∈ `stock`, `receipt`, `issue`, `transfer`, `stocktake`).
- Home: `inventory-home-warehouse-picker`, `inventory-home-warehouse-picker-option-all`, `inventory-home-warehouse-picker-option-<warehouseId>`, `inventory-home-warehouse-forbidden`, `inventory-home-btn-clear-warehouse`, toàn bộ `inventory-home-*` hiện có.
- Filter picker: `inventory-stock-card-filter-warehouse`, `inventory-report-filter-warehouse` (và label/field/error tương ứng do `inventory-data-view` sinh).
- Drawer/table/context menu hiện có: các nhóm `inventory-create-*`, `inventory-warehouse-drawer-*`, `inventory-warehouse-btn-*`, `inventory-sku-drawer-*`, `inventory-receipt-*`, `inventory-issue-*`, `inventory-transfer-*`, `inventory-stocktake-*`, `inventory-stock-detail-*`, `inventory-stock-card-detail-*`, `inventory-stock-card-link`, `inventory-<prefix>-context-menu-*`, `inventory-<prefix>-list-table`, `inventory-<prefix>-row-*`, `inventory-<prefix>-filters`, `inventory-<prefix>-filter-<key>*`, `inventory-<prefix>-pagination*`, `inventory-<prefix>-total` (giữ đúng theo DES-UI-S13-001/002/003/004; không đổi/vui lòng không đổi tên bất kỳ ID nào đang được script QA dùng).
- P1: giữ `employee-tab-*`, `employee-list-filter-status`, `employee-list-filter-type`, `employee-list-clear-filters`, `employee-list-page-prev/next`, `attendance-*`, `catalog-admin-*`, `doctpl-*`, `module-admin-*`, `settings-sample-records-*`.

**ID mới (bắt buộc, ASCII kebab-case, duy nhất trong DOM tại một thời điểm):**

| Nhóm | ID mẫu / công thức | Ghi chú |
| :--- | :--- | :--- |
| Context bar list (mọi prefix 11 màn) | `inventory-<prefix>-warehouse-context-label`, `inventory-<prefix>-btn-forget-warehouse` | `<prefix>` = `idPrefix` hiện có (`warehouse`, `sku`, `lot`, `stock`, `receipt`, `issue`, `transfer`, `stocktake`, `stock-card`, `report`, `period`); value đã dùng `inventory-<prefix>-warehouse-context-value` (mau mới ở các màn chưa có) |
| Picker mới cho màn chưa có | `inventory-<prefix>-warehouse-picker`, `-warehouse-picker-option-all`, `-warehouse-picker-option-<warehouseId>` | Theo công thức `hostId + suffix`; ví dụ `inventory-warehouse-warehouse-picker`, `inventory-sku-warehouse-picker`, `inventory-lot-warehouse-picker`, `inventory-period-warehouse-picker` |
| Home | `inventory-home-warehouse-context-label`, `inventory-home-warehouse-context-value`, `inventory-home-btn-forget-warehouse` | Cạnh picker cũ |
| Policy | `inventory-policy-warehouse-context`, `inventory-policy-warehouse-context-label`, `inventory-policy-warehouse-picker`, `inventory-policy-warehouse-picker-option-all`, `inventory-policy-warehouse-picker-option-<warehouseId>`, `inventory-policy-warehouse-context-value`, `inventory-policy-btn-forget-warehouse` | Không có banner forbidden mới |
| Audit | `inventory-audit-warehouse-context`, `inventory-audit-warehouse-context-label`, `inventory-audit-warehouse-picker`, `inventory-audit-warehouse-picker-option-all`, `inventory-audit-warehouse-picker-option-<warehouseId>`, `inventory-audit-warehouse-context-value`, `inventory-audit-btn-forget-warehouse` | Không lọc dữ liệu |
| Warehouse quick actions | `inventory-warehouse-btn-quick-receipt`, `inventory-warehouse-btn-quick-issue`, `inventory-warehouse-btn-quick-stocktake`, `inventory-warehouse-btn-quick-stock` | Ẩn theo quyền |
| Continue-create | `inventory-receipt-drawer-btn-create-next`, `inventory-issue-drawer-btn-create-next`, `inventory-transfer-drawer-btn-create-next`, `inventory-stocktake-drawer-btn-create-next` | Output `createNext` |
| Stock row/drawer | `inventory-stock-context-menu-create-receipt`, `inventory-stock-drawer-btn-create-receipt`, `inventory-stock-drawer-btn-create-issue` | Giữ `inventory-stock-card-link` |
| Lot row | `inventory-lot-context-menu-view-card` | Dùng cho cả 2 tab lots/serials |
| Scan | `inventory-home-scan-empty-context-hint`, `inventory-home-scan-btn-all`, `inventory-home-scan-scope-all` | Theo `hostId` scan box: `${hostId}-scan-empty-context-hint`, `${hostId}-scan-btn-all`, `${hostId}-scan-scope-all` |
| P1 | Không thêm ID mới (chỉ URL param, không thêm control) | `mpy`/`mpm` không cần control mới; `employee` dùng control/ID hiện có |

Kiểm tra trùng ID: `inventory-<prefix>-warehouse-context-value` hiện chưa có ở `stock-card`/`report` và màn mới; nếu đã được sinh bởi component khác thì Dev rà `document.querySelectorAll('[id="' + id + '"]').length === 1` cho từng ID trên 11 màn + home/policy/audit. Component dùng chung `app-inventory-context-bar` nhận `hostId` và forward tường minh (không input `id`).

### 4.10. i18n keys, copy & Zero-Emoji

Nguyên tắc: 100% key mới qua `vi`/`en` parity; Zero-Emoji; icon qua `app-icon`; copy nghiệp vụ theo ui_ux_standards Mục 10 (không thuật ngữ kỹ thuật, không nhắc localStorage/context/bộ nhớ kỹ thuật, không mô tả rule giao diện); không hardcode chuỗi. Cập nhật đúng nguồn: `plugins/inventory/web/src/i18n/{vi,en}.json` → chạy `node scripts/sync-inventory-i18n.mjs` đồng bộ `src/frontend/web/public/i18n-inventory/{vi,en}.json`; backend `META-INF/resources/i18n` không cần đổi (không thêm mã lỗi backend). Sau khi sửa chạy `npm run i18n:check` (và `--strict` khi release) đạt parity; không key rỗng/mồ côi.

| Key mới / sửa | vi | en | Dùng ở |
| :--- | :--- | :--- | :--- |
| `inventory.context.warehouse.label` (mới) | `Kho đang thao tác` | `Working warehouse` | Nhãn context bar/chip/home/policy/audit |
| `inventory.context.warehouse.all` (mới) | `Tất cả kho` | `All warehouses` | Giá trị chip khi ALL/unset |
| `inventory.context.btn.forget_warehouse` (mới) | `Bỏ chọn kho` | `Clear warehouse` | Nút bỏ chọn (nhãn ngắn; có thể hiển thị text hoặc icon+title) |
| `inventory.context.btn.forget_warehouse_hint` (mới) | `Bỏ chọn kho hiện tại; lần sau mở ứng dụng sẽ không tự chọn lại kho này` | `Clear the current warehouse; it will not be selected automatically next time` | `title`/`aria-label` nút bỏ chọn |
| `inventory.tooltip.warehouse_context` (sửa copy) | `Kho đang thao tác được dùng cho các màn hình và biểu mẫu tiếp theo` | `The working warehouse is reused on subsequent screens and forms` | Tooltip picker/nhãn (bỏ cụm kỹ thuật "mã định danh kỹ thuật" theo Mục 10) |
| `inventory.toast.warehouse_context_forgotten`? — **không thêm** | — | — | Không cần toast; trạng thái chip đủ rõ, tránh ồn |
| `inventory.create.next.receipt` (mới) | `Tạo phiếu nhập mới cùng kho {code}` | `New receipt for {code}` | Nút tiếp tục drawer receipt |
| `inventory.create.next.issue` (mới) | `Tạo phiếu xuất mới cùng kho {code}` | `New issue for {code}` | Drawer issue |
| `inventory.create.next.transfer` (mới) | `Tạo phiếu chuyển mới cùng kho {code}` | `New transfer for {code}` | Drawer transfer |
| `inventory.create.next.stocktake` (mới) | `Tạo kiểm kê mới cùng kho {code}` | `New stocktake for {code}` | Drawer stocktake |
| `inventory.warehouse.quick.receipt` (mới) | `Nhập kho` | `Receive` | Quick action chi tiết kho |
| `inventory.warehouse.quick.issue` (mới) | `Xuất kho` | `Issue` | Quick action |
| `inventory.warehouse.quick.stocktake` (mới) | `Kiểm kê` | `Stocktake` | Quick action |
| `inventory.warehouse.quick.stock` (mới) | `Xem tồn kho` | `View stock` | Quick action |
| `inventory.context.create_receipt` (mới) | `Tạo phiếu nhập` | `Create receipt` | Context menu/dòng tồn & drawer tồn |
| `inventory.scan.empty_in_context` (mới) | `Không có kết quả trong kho đang thao tác {code}` | `No results in working warehouse {code}` | Hint khi rỗng trong ngữ cảnh |
| `inventory.scan.btn.search_all` (mới) | `Tìm trong tất cả kho` | `Search all warehouses` | Nút tìm tất cả |
| `inventory.scan.scope_all` (mới) | `Đang tìm trong tất cả kho` | `Searching all warehouses` | Dấu hiệu phạm vi tìm tất cả |
| `inventory.scan.tooltip` (kiểm tra/sửa nếu trùng copy cũ) | giữ/ rà theo Mục 10 | giữ/ rà | Không thêm thuật ngữ kỹ thuật |

- Kiểm tra các key hiện dùng `inventory.tooltip.warehouse_context` là **nhãn hiển thị** ở context bar cũ (list-screen HTML dòng 14) → thay bằng `inventory.context.warehouse.label`; tooltip picker dùng key đã sửa.
- Không xóa/thêm key backend; không đổi key P1 trừ khi cần (P1 không thêm chuỗi UI mới).
- QA quét visible text + `title`/`aria-label`/`placeholder` toàn màn theo danh sách từ cấm Mục 10.3; `npm run i18n:check` parity.

### 4.11. Desktop/Mobile, trạng thái lỗi/rỗng & a11y

- Desktop `1440×1000` (và `1366×768` nếu QA chạy), Mobile `390×844`: context bar `flex-wrap`, nhãn/value truncate có `title`, picker/`app-sharp-button` đạt vùng chạm ≥ 40×40px mobile (`max-sm:min-h-10`), không tràn ngang (`document.documentElement.scrollWidth <= innerWidth`), 0 `console.error`.
- `inventory-context-bar` không tự đổi chiều cao bất thường; đặt trong vùng `shrink-0` như context bar cũ; `app-filter-toolbar` không bị đẩy lệch (DES-UI-S013-004 vẫn áp dụng). Bàn phím: picker native nhận focus; nút bỏ chọn `type="button"`, `aria-label`/`title` đã dịch, focus ring rõ. Không chỉ dùng màu để phân biệt ALL/A (có text "Tất cả kho" / `CODE - Name`).
- **Trạng thái màn:** loading khi resolve chưa xong → skeleton/`aria-busy` (list dùng skeleton hiện có, home dùng `inventory-home-skeleton`; không render dữ liệu ALL giả); empty giữ hiện có; error giữ hiện có + retry; forbidden URL giữ banner cũ; forbidden do bộ nhớ **không** hiện banner (fallback im lặng); success/tạo xong giữ toast hiện có.
- Không thêm banner/subtitle mô tả dài; hint ngắn 1 dòng (`text-[11px] text-muted`), không dùng icon chỉ chứa rule giao diện.

---

## 5. P1 Quick Wins — phạm vi, contract & giới hạn

### 5.1. Phạm vi chốt đợt này (Q-F87-09)

| Đợt | Màn / module | Trạng thái đợt này | Lý do |
| :--- | :--- | :--- | :--- |
| P1-A (ưu tiên 1) | `attendance` | Trong scope | Đã route-driven (`handleRoute`/`buildRoute`), chỉ bổ sung nhớ tab/kỳ + hydrate replace + `mpy`/`mpm` |
| P1-A | `catalog` | Trong scope | Đã route-driven (`PathListStateService`, `viewMode`); bổ sung nhớ type/filter an toàn + hydrate replace |
| P1-A | `document-template` (templates) | Trong scope | Đã query-driven; bổ sung nhớ status/scope/module + hydrate replace |
| P1-A | `employee` | Trong scope | Chưa URL sync; bổ sung URL `tab/status/type` (+ `page` cho tab list) + nhớ mặc định; không nhớ `search` |
| P1-B (ưu tiên 2) | Core `/settings/modules` | Trong scope | Route-driven `module-admin-query.ts`; nhớ `status/platform/size/columns` an toàn |
| P1-B | Core `/settings/sample-records` | Trong scope (giới hạn) | Chỉ có `pageSize` an toàn để nhớ; UI chưa có control lọc trạng thái → ghi rõ N/A filter, không thêm filter mới |
| P1-B | Báo cáo inventory XNT | Trong scope | Nhớ `from`/`to` hợp lệ (Q-F87-12) |
| P2 backlog | `organization`, `form`, `workflow` | **Không làm đợt này** | Chưa có URL state hoạt động (`org` tab action signal, `OrgListStateService` no-op; `form`/`workflow` chưa đọc route query); cần DES URL state riêng trước khi nhớ để không phá route/ID |
| P2 backlog | `in-app-notification`, `office-webapp`, key localStorage cũ không scoped, recent items/presets, mobile Ionic native inventory, server preference | Không làm | Ngoài scope FEAT-87 đợt này; giữ backlog cho PM/Chủ dự án |

> Nếu PM/Dev không đủ thời gian cho P1-B trong cùng work order, PM ghi rõ phần Not Run/defer trong handoff/REV; không tự đánh Done cho AC-S13-006-08 phần chưa làm. P1-A không được phép lùi vì AC-S13-006-07.

### 5.2. `attendance`

| Hạng mục | Contract |
| :--- | :--- |
| Key bộ nhớ | `openerp.ctx.v1.attendance.<tenantId>.<userId>`, section `state`: `tab`, `myPeriodYear`, `myPeriodMonth`, `adminTimesheetYear`, `adminTimesheetStatus` |
| URL hiện có | Path tab + query `tab`, `drawer`, `id`, `sub`, `ty`, `ts`, `tq`, `rt`, `rs`, `rf`, `rto`, `tf`, `tto`, `td`, `ss`, `sq`, `work_date`, `rq`, `review`, `ls`, `lf`, `lto`, `lq`, `rfm`, `rtm`, `rd`, `lv`, `lt`, `le`, `page`, `size`, `mtab`; `mpy`, `mpm` (mới, chỉ tab `my-timesheet`) |
| URL-first | `tab` trên URL/path hợp lệ thắng bộ nhớ; `ty`/`ts` trên URL thắng bộ nhớ; `mpy`/`mpm` trên URL thắng bộ nhớ; chỉ áp bộ nhớ cho khóa URL không khai báo |
| Hydrate & replace | Khi URL không khai báo `tab` (route root/empty/không có path tab) và bộ nhớ có `tab` hợp lệ theo `screenTabs()` (quyền/role) → set `activeTab`, ghi `mpy`/`mpm`? không, chỉ tab → phát `emitModuleRouteChange` v2 (`moduleKey:'attendance', path: buildRoute(), history:'replace', source:'web-component'`). Nếu URL path/tab rõ ràng → giữ URL, ghi `tab` vào bộ nhớ (nếu không phải `kiosk`) |
| Kiosk an toàn | `tab === 'kiosk'` hoặc path kết thúc `/kiosk`, `isStandaloneKioskMode` → **không** đọc/ghi/áp bộ nhớ, không hydrate; public kiosk không bị ảnh hưởng |
| `my-timesheet` period | `loadMyTimesheets()` sau khi có `periods`: chọn kỳ theo thứ tự (1) URL `mpy`/`mpm` hợp lệ (khớp `period_year`/`period_month`) → (2) nếu URL thiếu cả `mpy`/`mpm` và `myPeriodYear`/`myPeriodMonth` bộ nhớ hợp lệ & khớp kỳ → chọn + emit replace URL `{mpy, mpm}` → (3) kỳ mới nhất hiện tại (không tự thêm URL). Khi người dùng đổi kỳ (`onMyPeriodChange`) → chọn + emit URL `mpy`/`mpm` (push) + ghi bộ nhớ `myPeriodYear`/`myPeriodMonth`. Khi `selectMyPeriod` tự chọn từ kỳ mới nhất (không URL/memory) cũng ghi bộ nhớ year/month của kỳ đó để lần sau nhớ |
| `admin-timesheets` | Khi `activeTab==='admin-timesheets'` và URL thiếu `ty`/`ts`: áp bộ nhớ hợp lệ (`ty='ALL'` hoặc 4 số năm; `ts='ALL'` hoặc token trạng thái), sau đó emit replace với route mới. Khi URL có `ty`/`ts` hợp lệ → ghi bộ nhớ. Khi người dùng đổi filter → URL push + ghi bộ nhớ (ALL ⇒ xóa/đặt ALL tường minh; thống nhất lưu `'ALL'` và coi ALL là giá trị mặc định không thay đổi URL hiện có) |
| Không nhớ | `tq`, `lq`, `rq`, `sq`, `tf/tto` (team report dates), `rf/rto`, `lf/lto`, `work_date`, `page/size`, `id`, dữ liệu chấm công/lương/PII |
| Validation | `tab` thuộc `screenTabs().keys` (role/permission hiện tại); không hợp lệ → bỏ qua, giữ `self`/tab đầu; period chỉ chấp nhận trong `myTimesheetPeriods()` của chính user; năm/tháng hợp lệ; trạng thái token an toàn |
| Route/ID/UI | Không đổi route path, không thêm control; giữ toàn bộ ID `attendance-*` hiện có; bỏ đoạn echo route khi host áp route (cờ `applyingHostRoute`); chỉ 1 lần gọi API dữ liệu cho trạng thái sau khi resolve (hydrate trước khi load nếu có thể; tránh load 2 lần) |
| Lưu ý no-breakage | Khi localStorage trống: hành vi giống hệt hiện tại (mọi tab/filter mặc định); deep link có `tab`/`ty`/`ts`/`mpy`/`mpm` thắng tuyệt đối; F5/Back/Forward giữ trạng thái qua URL |

### 5.3. `catalog`

| Hạng mục | Contract |
| :--- | :--- |
| Key bộ nhớ | `openerp.ctx.v1.catalog.<tenantId>.<userId>`, sections `tenant` và `system` (theo `scope()`): `filter`, `status`, `asOf`, `relationType`, `view` |
| URL hiện có | Path encoding `/filter/sort/pageSize/page/id/mode`; query `status`, `as_of`, `relation_type`, `view`, `q`, `tab`, `drawer`, `step`, `cols`, `colOrder`; shell `DEFAULT_ROUTE = '/all/-/100/1/-/list'` |
| URL-first & default type | Nếu host route có `filter` cụ thể (khác `all` và khớp type đã load) → URL thắng, ghi bộ nhớ `filter`; nếu route là mặc định (`/` → `/all/-/100/1/-/list` hoặc `filter='all'`) → sau khi load `types()` (scope hiện tại) thử áp bộ nhớ `filter` nếu có trong `types()` (đã lọc quyền); không có/không hợp lệ → giữ hành vi hiện tại (`all`/type đầu). Các khóa `status`/`as_of`/`relation_type`/`view`: URL có khóa (query key hiện diện) → dùng URL; thiếu → áp bộ nhớ hợp lệ; nếu áp bộ nhớ → một lần `listState.set(patch, keyword, extraQuery, { history: 'replace' })` (replaceUrl) sau khi `types()` sẵn sàng, không gọi `loadItemsIfNeeded` trước khi hydrate |
| Validation | `status` ∈ `CatalogStatus`; `as_of` ISO ngày hợp lệ; `relationType` ∈ `CatalogRelationType`; `view` ∈ `list|tree|multi`; `filter` ∈ `types().map(t=>t.code)`; `module` không áp dụng; scope key `tenant`/`system` tách riêng (không dùng chung filter giữa 2 catalog) |
| Ghi bộ nhớ | Khi `selectType` (filter), khi đổi `status`/`as_of`/`relation`/`view`, khi `readQuery`/URL có giá trị hợp lệ rõ ràng; khi người dùng xóa/đặt mặc định (rỗng/ALL) → xóa field tương ứng khỏi bộ nhớ để không hồi sinh filter cũ; không ghi `typeSearch`, `q`, `id`, `mode`, `page`, `sort`, `size` |
| Route/ID/UI | Không đổi path/query đã có, không thêm control/ID; giữ `catalog-admin-*` IDs và `CatalogPluginShellComponent` default route; hydration không tạo history entry; deep link có `filter/status/as_of/relation_type/view` thắng bộ nhớ; localStorage trống giữ hành vi hiện tại |
| Bảo mật | Type/filter áp lại theo `types()` của scope & quyền hiện tại; không lưu tên item/attribute/giá; identity lấy từ context ở shell (`CatalogRuntimeService`) |

### 5.4. `document-template` (màn templates)

| Hạng mục | Contract |
| :--- | :--- |
| Key bộ nhớ | `openerp.ctx.v1.doctpl.<tenantId>.<userId>`, section `templates`: `status`, `scope`, `module` |
| URL hiện có | Path `/templates` (base `/settings/apps/document-template`), query `q`, `status`, `scope`, `module`, `page`, `size`, `sort`, `dir`, `drawer`, `templateId`, `auditTab`; `TEMPLATE_SCOPE_LEVELS = SYSTEM/TENANT/BRANCH` |
| URL-first | `query.has('status'|'scope'|'module')` (khác `readQuery` mặc định `'ALL'`): nếu URL có param → dùng URL (validate; rỗng/`ALL` coi là ALL và xóa bộ nhớ field đó khi ghi); nếu URL không có param → áp bộ nhớ hợp lệ; nếu áp bộ nhớ → `patchQuery`/emit route một lần với `history: 'replace'` (mở rộng `DoctplRouteService.navigate(path, { history })` phát `emitModuleRouteChange` v2 hoặc detail v2 `{version:2,moduleKey:'document-template',path,history}` để Core host dùng `replaceUrl`) |
| Validation | `status` ∈ `ALL|ACTIVE|ARCHIVED`; `scope` ∈ `ALL|SYSTEM|TENANT|BRANCH`; `module` ∈ `ALL` hoặc mã module có trong `moduleOptions()` khi rows đã load (nếu chưa load được danh sách module, chỉ kiểm pattern; khi rows về validate lại, giá trị không còn trong options → bỏ qua không lỗi) |
| Ghi bộ nhớ | Khi người dùng đổi `status`/`scope`/`module` (`onStatus/onScope/onModule`) hoặc URL có giá trị hợp lệ; khi chọn `ALL` → xóa field khỏi bộ nhớ (không giữ giá trị cũ); không ghi `q`, `page`, `size`, `sort`, `dir`, `drawer`, `templateId`, `auditTab` |
| Không đổi | `PREFS_KEY` cột bảng (`openerp.doctpl.table.templates.prefs.v2`) giữ nguyên (P2); các tab khác (`outputs/emails/batch-jobs/settings`) không thuộc P1; route canonical không đổi; giữ ID `doctpl-*`; localStorage trống giữ hành vi hiện tại |
| Tránh tải 2 lần | `ngOnInit`/host route setter: đọc URL + resolve bộ nhớ trước khi gọi `load()` lần đầu; phát replace một lần; `readQuery` từ host route sau đó không echo ngược (cờ applying) |

### 5.5. `employee`

| Hạng mục | Contract |
| :--- | :--- |
| Key bộ nhớ | `openerp.ctx.v1.employee.<tenantId>.<userId>`, section `state`: `tab`, `status`, `type` |
| URL contract (mới, additive) | `/apps/employee?tab=<list|requests|directory|me|config|tools>&status=<enum>&type=<enum>&page=<n>` (query trên base `/apps/employee`; `page` chỉ có ý nghĩa với tab `list`, 0-based, integer ≥ 0). Không đưa `q`/search lên URL/bộ nhớ |
| URL-first & hydrate | Parse route (`@Input() set route(value)` nhận từ host, chứa `?query` hoặc rỗng); nếu URL có `tab` hợp lệ theo `tabs` hiện tại (quyền theo `can(permission)`) → dùng; nếu không có → bộ nhớ `tab` hợp lệ theo `tabs` → fallback `defaultTab()`; tương tự `status`/`type` theo `employeeStatusOptions`/`employeeTypeOptions` (URL có khóa nhưng sai → dùng rỗng, không lấy bộ nhớ); `page` chỉ đọc khi tab `list` (URL có `page` hợp lệ → `employeePage`; không có → 0; không nhớ page). Sau khi resolve nếu URL thiếu khóa mà bộ nhớ đã điền (hoặc tab từ memory) → phát `emitModuleRouteChange(hostEl, { moduleKey:'employee', path:'/', query:{tab, status?, type?, page?}, history:'replace', source:'web-component' })` một lần; các thay đổi người dùng phát `history:'push'` |
| Ghi bộ nhớ | `selectTab` và khi URL đổi tab hợp lệ → ghi `tab`; `onStatusFilterChange`/`onTypeFilterChange`/`clearFilters` → ghi `status`/`type` (rỗng = xóa field); URL có giá trị hợp lệ → ghi lại cùng giá trị; không ghi `search`, page, draft form, dữ liệu nhân sự |
| Page/URL | `changePage`/`prevPage`/`nextPage` cho `employee` (tab `list`): cập nhật `employeePage` + URL `page` (bỏ `page` khi 0), gọi `load()`; các phân trang khác (request/invite/campaign/privacy/contract/assignment) giữ cục bộ như hiện tại (ghi rõ limitation) |
| Validation quyền | Tab không có trong `tabs` (theo `can(permission)` hiện tại) → bỏ qua, fallback `defaultTab()`; không gọi API của tab không có quyền; status/type ngoài options → bỏ qua về rỗng |
| Route/ID/UI | Không thêm control mới; giữ toàn bộ ID `employee-tab-*`, `employee-list-filter-*`, `employee-list-clear-filters`, `employee-list-page-*`, `employee-list-table`; không đổi schema API; `@Input() route` mới nhận property loader set; `emitModuleRouteChange` dùng host element (`inject(ElementRef)`); cờ chống echo route host→plugin→host; `load()` chỉ 1 lần cho trạng thái cuối sau khi resolve (khi hydrate, áp state trước rồi mới gọi load) |
| localStorage trống | Hành vi giống hiện tại: tab `defaultTab()`, filter rỗng, page 0; deep link `?tab=<tab>&status=<status>&type=<type>&page=<page>` hợp lệ thắng; URL sai/không quyền fallback an toàn |

### 5.6. Core settings `/settings/modules`

| Hạng mục | Contract |
| :--- | :--- |
| Key bộ nhớ | `openerp.ctx.v1.core-settings.<tenantId>.<userId>`, section `modules`: `status`, `platform`, `size`, `visibleColumns` (mảng), `columnOrder` (mảng) |
| URL hiện có | `module-admin-query.ts`: `q`, `status`, `platform`, `sort`, `page`, `size`, `cols`, `colOrder`, `drawer`, `module`; mặc định ALL/ALL/100 |
| URL-first theo khóa | Với từng khóa `status`/`platform`/`size`/`cols`/`colOrder`: nếu `queryParamMap.has(key)` → dùng URL (đã parse/chuẩn hóa); nếu thiếu → áp bộ nhớ hợp lệ. Nếu có ít nhất một khóa được bổ sung từ bộ nhớ → sau khi parse lần đầu, ghi URL một lần bằng `router.navigate([], { relativeTo: route, queryParams: mergedQueryParams, replaceUrl: true })` (không push history), rồi để subscription cập nhật `query` và load 1 lần; cờ `hydrated` chống lặp |
| Validation | `status` ∈ `ALL/ACTIVE/INACTIVE`; `platform` ∈ `ALL/desktop/mobile`; `size` ∈ `20/50/100/200`; `visibleColumns`/`columnOrder` là mảng token hợp lệ thuộc `QUERY_OPTIONS.columns` (tối đa 32, không trùng, giữ pinned `actions` cuối theo `normalizeModuleAdminColumnOrder`/`normalizeModuleAdminVisibleColumns`); giá trị mặc định (`ALL`/`100`/mảng mặc định) không bắt buộc lưu (xóa field khi người dùng chọn lại mặc định để không hồi sinh) |
| Ghi bộ nhớ | Khi người dùng đổi filter/size/columns/order (các handler hiện có) hoặc URL có giá trị hợp lệ; xóa field khi đặt lại mặc định/`clearFilters`; không ghi `q`, `page`, `sort`/`sortField`, `drawer`, `moduleKey` |
| Tránh tải 2 lần | `load()` hiện là gọi API danh sách module 1 lần; hydration chạy trong nhánh `ngOnInit` trước/đồng bộ với `load()` lần đầu; không gọi `load()` lặp do thay query |
| Không đổi | Route `/settings/modules`, ID `module-admin-*` (bao gồm `module-admin-filter-status`, `module-admin-filter-platform`, `module-admin-page-size`, `module-admin-clear-filters`), cột hiển thị mặc định, hành vi drawer/toggle; localStorage trống giữ hành vi hiện tại |

### 5.7. Core settings `/settings/sample-records`

| Hạng mục | Contract |
| :--- | :--- |
| Key bộ nhớ | `openerp.ctx.v1.core-settings.<tenantId>.<userId>`, section `sampleRecords`: `pageSize` (20/50/100/200) |
| Hiện trạng & giới hạn | Màn dùng `PathListStateService` path encoding (`/settings/sample-records/all/-/100/1/-/list`); **UI hiện tại không có control lọc trạng thái/tìm kiếm** (dù service có `status`), chỉ có phân trang và drawer CRUD. Do đó đợt này chỉ nhớ `pageSize`; ghi rõ **N/A** cho "bộ lọc/trạng thái an toàn", không tự thêm filter mới ngoài scope |
| URL-first & hydrate | URL có `pageSize` khác mặc định (path segment ≠ `100`) → URL thắng, ghi bộ nhớ nếu thuộc `20/50/100/200`; URL ở mặc định (`pageSize=100`, `page=1`, `filter=all`, `sort=-`, `id=null`, `mode=list`, `q=''`) và bộ nhớ có `pageSize` hợp lệ khác `100` → gọi `listState.set({ pageSize: mem, page: 1 }, undefined, undefined, { history: 'replace' })` **trước** khi gọi `load()` lần đầu (bỏ qua load của emission đầu, chỉ load ở emission đã hydrate); cờ `hydrated` chống lặp |
| Ghi bộ nhớ | Khi người dùng đổi `pageSize` (nếu UI cho chọn; hiện `PaginationComponent` hỗ trợ size) → ghi nếu khác 100; chọn 100 → xóa field; không ghi `page`, `id`, `mode`, `q` (không có) |
| Không đổi | Route path encoding, ID `settings-sample-records-*` (`settings-sample-records-sample-record-list-*`), phân trang, drawer; localStorage trống giữ hành vi hiện tại (100/trang) |

---

## 6. Quyết định cho câu hỏi mở `Q-F87-01..12`

| Mã | Quyết định (chốt cho Dev/QA) | Lý do / ghi chú |
| :--- | :--- | :--- |
| `Q-F87-01` | **Có.** URL `?warehouse=B` hợp lệ (tồn tại trong danh sách tenant + `ACTIVE` + có `warehouse:read`) thắng bộ nhớ và **ghi đè bộ nhớ thành B**. B không hợp lệ/không tìm thấy: giữ hành vi URL hiện tại (`INV_WAREHOUSE_FORBIDDEN` + reset) và **không** áp bộ nhớ A; B inactive: URL chạy theo hành vi hiện tại nhưng **không** ghi đè bộ nhớ (vì restore yêu cầu active). Reset trong banner forbidden xóa cả bộ nhớ kho | AC-01(b), AC-03(a); tránh nháy/tải 2 lần; xem §3.2–3.3 |
| `Q-F87-02` | **Lưu `ALL` tường minh** (`warehouseCode:"ALL"`) khi chọn "Tất cả kho"; **có nút "Bỏ chọn kho" (quên ngữ cảnh)** xóa field `context.warehouseCode` + URL `warehouse`/`warehouse_id` (page null), đưa về unset/ALL dữ liệu. Không có TTL; nút bỏ chọn disabled khi không có ngữ cảnh đã lưu/URL | AC-01(d); `hasStoredWarehouse` phân biệt hiển thị |
| `Q-F87-03` | **Whitelist đúng §2.4/§4.3**, có `stocktakeScopeType`/`stocktakeBlindCount`; chi nhánh lưu `branchCode` (không UUID); không lưu ngày; lưu sau tạo thành công; context kho lưu khi chọn/URL hợp lệ hoặc tạo chứng từ thành công | AC-04(b,c,e); R-F87-08 |
| `Q-F87-04` | **Có, nhưng chỉ form tạo mới:** khi URL không có `warehouse`, section `context` không có `warehouseCode` (unset, không phải ALL) và danh sách có đúng 1 kho active + có `warehouse:read` → prefill kho đó cho form tạo phiếu (receipt/issue/transfer source/stocktake). **Không** tự lọc danh sách/home và **không** tự thêm `?warehouse` vào URL danh sách | Tránh âm thầm lọc/đổi baseline; AC-04(a) chỉ yêu cầu form |
| `Q-F87-05` | **Hai lớp, không thêm API:** lớp 1 validate quyền + tồn tại + active khi khôi phục bộ nhớ; lớp 2 fallback sạch khi API dữ liệu trả `INV_WAREHOUSE_FORBIDDEN` chỉ với `provenance='memory'`: xóa ngữ cảnh nhớ, bỏ URL param (replace), ALL, retry đúng 1 lần, không hiện forbidden; server vẫn là lớp chặn cuối. URL-origin forbidden giữ hiển thị hiện tại | AC-02(b,d); R-F87-03; §3.5 |
| `Q-F87-06` | Màn không lọc kho (`warehouses`, `skus`, `lots`, `policy`, `period-locks`, `audit`): **chỉ chip + đổi + bỏ chọn**, không lọc dữ liệu, không thêm filter/query semantics. Highlight dòng kho ở `policy`: hoãn P2 (không bắt buộc AC) | AC-01(a); A-F87-08 |
| `Q-F87-07` | **Không TTL**; validate mỗi lần đọc; key `openerp.ctx.v1.<scope>.<tenantId>.<userId>` dạng UUID/slug opaque (không email/tên, không hash); bỏ qua im lặng dữ liệu hỏng/lệch version; không quét dọn key người dùng khác | AC-02(a,c); R-F87-02 |
| `Q-F87-08` | Mobile Ionic native inventory **ngoài scope** đợt này; chỉ kiểm web responsive `390×844`; P2 nếu PM mở scope | AC-S13-006 §2.2 ngoài scope; tiết kiệm thời gian P0/P1 |
| `Q-F87-09` | **P1-A** (ưu tiên 1, bắt buộc đợt này): `attendance` → `catalog` → `document-template` → `employee`. **P1-B** (ưu tiên 2, cùng đợt nếu đủ thời gian; nếu cắt ghi Not Run): `/settings/modules`, `/settings/sample-records` (chỉ `pageSize`), kỳ báo cáo inventory. **P2 backlog:** `organization`/`form`/`workflow` (cần thiết kế URL state trước), `in-app-notification`, `office-webapp`, key cũ không scoped, recent/presets, Ionic native, server preference | AC-07/08; tránh phình scope các màn signal-only (R-F87-12) |
| `Q-F87-10` | **Giữ ưu tiên ngữ cảnh A** khi quét (API scan nhận `warehouseId` của A; kết quả điều hướng dùng kho A trước). Khi không có kết quả trong A → hiển thị hint rõ kho A + nút "Tìm trong tất cả kho" (gọi lại `scan(q, null)`); ở chế độ tìm tất cả (`searchedAll`), điều hướng ưu tiên `item.warehouse_code`/`item.warehouse_id` rồi mới fallback context; không âm thầm lọc khi chọn ALL | Q-F87-10; R-F87-11; §4.7 |
| `Q-F87-11` | Dùng **đúng danh tính hiệu lực của phiên** (`ModuleContext` sau switch/impersonation; Core reload khi switch tenant): `tenantId/userId` mới → key mới; không kế thừa ngữ cảnh admin/tenant/user cũ; key cũ tồn tại trong trình duyệt nhưng không đọc/áp/hiển thị bởi phiên khác | AC-02(a,e); §2.1, §3.6 |
| `Q-F87-12` | **Có (P1-B):** nhớ `defaults.reportPeriod` `{from,to}` trên màn `reports` XNT; chỉ áp khi URL **không có cả** `from` và `to`; validate ISO ngày lịch + `from <= to`; sai/thiếu → mặc định đầu tháng → hôm nay như hiện tại; ghi bộ nhớ khi người dùng/URL có cặp ngày hợp lệ; không áp cho `stock-card`/aging; không lưu ngày vào trường ngày chứng từ | AC-04(d), AC-08(a); S-F87-14 |

---

## 7. Truy vết AC → thiết kế → item dự kiến → kiểm chứng QA

| AC | Thiết kế (mục) | Item dự kiến (PM xác nhận) | QA kiểm chứng (mục 8) |
| :--- | :--- | :--- | :--- |
| `AC-S13-006-01` | §3.1–3.5, §4.2, §4.7, §4.8, §5.6 | `TASK-796` (context continuity + UI chip/URL) | `S-F87-01,02,03,07,08`, storage assertions, e2e luồng A |
| `AC-S13-006-02` | §2.1–2.4, §3.2, §3.5, §3.6 | `TASK-796` | `S-F87-03,09,10`, rà localStorage/key scope, tài khoản NEG/khác tenant/branch-limited, API direct 403 |
| `AC-S13-006-03` | §3.2–3.4, §4.1–4.2, §4.9, §4.10 | `TASK-796` | `S-F87-07,08`, network 1 request/B, F5/Back/Forward, ID uniqueness, i18n/copy/mobile |
| `AC-S13-006-04` | §4.3, §2.4, §6 (`Q-F87-03/04/12`) | `TASK-796` | `S-F87-01,02,11,12`, `S-F87-14`, rà storage không có dữ liệu nhạy cảm |
| `AC-S13-006-05` | §4.4–4.7, §4.9 | `TASK-797` | `S-F87-04,05,06`, quick action theo quyền, continue-create form sạch/giữ list state, home/scan |
| `AC-S13-006-06` | Toàn bộ P0 + §8 | `TASK-799` (QA) | Bảng before/after §8.3; hồi quy nghiệp vụ; backend PG/Redis thật; 1 `TR-S13-001` canonical |
| `AC-S13-006-07` | §5.1, §5.2–5.5 | `TASK-798` | `S-F87-13` cho attendance/catalog/document-template/employee; F5/Back/Forward/deep link; ID/route |
| `AC-S13-006-08` | §5.1, §5.6–5.7, §4.3 (report period) | `TASK-798` | `S-F87-13` cho modules/sample-records; `S-F87-14`; ghi Not Run nếu P1-B chưa làm |

---

## 8. QA đo được — kịch bản, dữ liệu, ma trận giảm thao tác & checklist

### 8.1. Dữ liệu & tài khoản test đề xuất (QA local fixtures, không phải API/DB mới)

> QA dùng PostgreSQL + Redis thật (docker-compose local), dữ liệu seeded/migrated/tenant test; **không** dùng production, **không** tạo bảng/API/migration mới. Nếu fixture chưa có, tạo bằng chức năng hiện có (ui/API sẵn có) hoặc ghi rõ phần Not Run.

| Hạng mục | Chuẩn bị |
| :--- | :--- |
| Tenant T1 | 2 kho active: `WH-A` (branch `BR-A`), `WH-B` (branch `BR-B`); 1 kho inactive `WH-C` (cùng tenant) để test ngưng; `WH-D` active thuộc `BR-B` để test branch-limited; SKU `SKU-X` (base UoM `PCS`), `SKU-Y` (base UoM `BOX`, tracking `LOT_EXPIRY` với lô `LOT-1`), serial `SER-1` thuộc `WH-B`; tồn tại `WH-A` và `WH-B`; 1 phiếu nhập, 1 phiếu xuất, 1 chuyển kho, 1 kiểm kê mẫu; báo cáo XNT/aging có dữ liệu; employee/attendance/catalog/document-template/module sample dữ liệu tối thiểu |
| Tenant T2 | 1 kho `WH-T2` (để test user tenant khác cùng trình duyệt không đọc key T1) |
| V1 Quản trị hệ thống | Có `warehouse:read`, `stock:read`, `config:manage`, `period:manage`, `audit:read`; **không** `voucher:manage`/`stocktake:manage` (kiểm tra ẩn quick action tạo phiếu) |
| V2 Quản trị kho | `warehouse:read/manage`, `sku:read/manage`, `stock:read` (+ `voucher:manage`/`stocktake:manage` nếu mapping V2 hiện có; ghi rõ permission thực tế trong TR mục 0) |
| V3 Quản lý vận hành | `voucher:read`, `voucher:approve`/`post` theo mapping hiện có, `stock:read`, `stocktake:manage`, `warehouse:read`, `audit:read` |
| V4 Nhân sự vận hành | `warehouse:read`, `stock:read`, `voucher:read/manage`, `stocktake:manage`, `sku:read` (đủ luồng nhập/xuất/chuyển/kiểm kê/tra cứu/quét) |
| NEG | User có `stock:read` nhưng **không** `warehouse:read` (hoặc user không có quyền inventory) |
| User B (cùng T1) | Có `warehouse:read`, `stock:read` — dùng test cô lập cùng tenant |
| User D (branch-limited) | T1, chỉ access branch `BR-A` (nếu seed được bằng branch access hiện có); nếu không seed được ghi Not Run/Blocked rõ và vẫn test fallback bằng cách thu hồi quyền/khóa kho |
| Platform/admin | Cho `/settings/modules`, `/settings/sample-records`; có thể dùng cùng user T1 nếu có quyền `core:module:read`, `core:sample-record:read` |
| Lưu ý thu hồi | Test S-F87-09 bằng: (a) gán user D (branch-limited) nhớ `WH-D`; (b) hoặc đổi trạng thái kho nhớ sang INACTIVE/tạm khóa/xóa quyền rồi quay lại; ghi rõ cách seed trong TR mục 0 |

### 8.2. Ma trận kịch bản & ngưỡng đo (theo ANL/CONF, QA ghi số thực tế)

| Mã | Kịch bản (tóm tắt) | Before (baseline) | After (mục tiêu) | Kiểm chứng chi tiết |
| :--- | :--- | :--- | :--- | :--- |
| `S-F87-01` | V4: chọn A ở Tổng quan → Nhập kho → Lưu nháp → về Tổng quan → Nhập kho | 6 thao tác, 2 lần chọn kho | 5 thao tác, 1 lần chọn kho; chu kỳ sau 0 lần chọn kho | Chip/nhãn A ở home; drawer prefill A/loại phiếu; URL `?warehouse=A`; không chọn lại khi quay lại; F5 giữ |
| `S-F87-02` | V4: đang A, sang Settings/module khác rồi quay lại `/apps/inventory` → Nhập kho | +3 thao tác, +2 lần chọn kho | +1 thao tác, 0 lần chọn kho | Mở `/settings/modules` (hoặc module khác) rồi quay lại `/apps/inventory` → home hydrate `?warehouse=A` replaceUrl; chip A; drawer prefill A |
| `S-F87-03` | V4: logout → login lại cùng user/tenant/trình duyệt → Nhập kho | 2 lần chọn kho | 0 lần chọn kho | Key `openerp.ctx.v1.inventory.<T1>.<V4>` còn sau logout; không bị xóa bởi `clearSession`; chip A + prefill |
| `S-F87-04` | V4: sau lưu/ghi sổ từ chi tiết phiếu → tạo phiếu nhập tiếp cùng kho | 2 thao tác (đóng chi tiết + Tạo mới); qua Tổng quan thêm 1 selection | 1 thao tác ("Tạo phiếu mới cùng kho"), 0 selection | Bấm `inventory-receipt-drawer-btn-create-next` → form sạch prefill A + loại phiếu; không có dòng/số lượng cũ; list filter/sort/page/cột giữ nguyên; không tạo phiếu trùng |
| `S-F87-05` | V2: từ chi tiết kho A → Nhập/Xuất/Kiểm kê/Xem tồn | 5 thao tác, 1 selection | 2 thao tác, 0 selection | Bấm `inventory-warehouse-btn-quick-receipt` / `-quick-issue` / `-quick-stocktake` / `-quick-stock`: mở đúng màn/drawer tạo với `?warehouse=A&drawer=create&kind=receipt|issue|stocktake` (hoặc stock lọc A); ẩn nút thiếu quyền (V1 không thấy Nhập/Xuất/Kiểm kê nếu thiếu; NEG không thấy) |
| `S-F87-06` | V1/V2/V4: đang A, từ dòng SKU X → thẻ kho | 2 thao tác, 1 selection | 1 thao tác, 0 selection | Context menu SKU/lô/serial → `/stock-card?sku=X&warehouse=A`; serial ưu tiên `current_warehouse_code`; không mất kho |
| `S-F87-07` | Chọn ALL → Tổng quan → Danh mục → Tồn → quay lại | Chưa có bộ nhớ | 0 lần chọn lại; A cũ không tự áp | Chọn "Tất cả kho" → key có `warehouseCode:"ALL"`; URL không tự thêm `warehouse=A`; đổi màn/quay lại vẫn ALL; nút bỏ chọn hoạt động |
| `S-F87-08` | Deep link `?warehouse=B` khi nhớ A | URL B thắng (không có bộ nhớ) | B thắng, không nháy A; B cập nhật bộ nhớ; F5 giữ B | Đếm network: không có request dữ liệu với A hoặc `warehouse_id` rỗng trước B; chỉ 1 lần tải B; URL/back không thêm history do hydrate; key thành B |
| `S-F87-09` | Kho A bị thu hồi quyền/branch/xóa/ngưng khi đang nhớ | Chưa có bộ nhớ | Không tự áp A, không lỗi forbidden do bộ nhớ, không gọi API A; fallback ALL/chọn | Với memory A không hợp lệ (inactive/xóa) → không hydrate, key bị xóa field, ALL; với branch-limited API trả `INV_WAREHOUSE_FORBIDDEN` → ẩn lỗi, bỏ param URL, retry 1 lần ALL, 0 request A sau retry, 0 `console.error`; URL forbidden trực tiếp vẫn hiện banner + reset như cũ và reset không tái áp A |
| `S-F87-10` | User B cùng tenant / user T2 đăng nhập cùng trình duyệt sau A | Chưa có bộ nhớ | Không thấy/filter A; không leak DOM/URL/request | Sau khi user A chọn A → logout/login user B (cùng T1) hoặc T2: không có chip/lọc A, không request A; rà localStorage thấy key B/T2 riêng (key A còn nhưng không đọc); URL không tự thêm A |
| `S-F87-11` | V2 tạo 3 SKU liên tiếp cùng base UoM | 3 lần chọn UoM | 1 lần + 0 cho 2 lần sau | Lần 1 chọn `PCS`, tạo thành công; lần 2/3 mở form prefill `PCS`; đổi UoM → lần sau dùng mới; key chỉ lưu `baseUomCode`, không barcode/quantity |
| `S-F87-12` | V2 tạo 3 kho cùng loại/chế độ/chi nhánh | 9 lần chọn (3 trường x 3) | 3 lần + 0 cho 2 lần sau; branch theo A nếu có | Lần 1 chọn PHYSICAL/NONE/BR-A → lần 2/3 prefill đúng; nếu context A có branch thì ưu tiên branch nhớ nếu hợp lệ; giá trị sai/không hợp lệ fallback mặc định; key lưu `branchCode` không UUID |
| `S-F87-13` | P1: employee/attendance/catalog/document-template/core modules/sample-records — đặt tab/filter/kỳ, rời/Back/F5 | Mỗi màn 1–2 lần chọn lại/mất trạng thái | 0 lần chọn lại; URL đúng | Từng màn: URL-first (deep link có param thắng); URL thiếu param → hydrate replace từ bộ nhớ; F5/Back/Forward đúng; localStorage trống giữ mặc định; không phá ID/route/script QA; ghi before/after từng màn |
| `S-F87-14` | V3: báo cáo XNT cùng kỳ, rời/quay lại khi URL không có `from/to` | Chọn lại 2 ngày | Nhớ kỳ gần nhất hợp lệ; 0 chọn | URL không `from/to` → áp bộ nhớ `reportPeriod`; URL có cả hai → thắng + ghi bộ nhớ; URL chỉ có một → không bù; ngày sai/from>to bỏ qua về đầu tháng→hôm nay; 0 dữ liệu nhạy cảm trong key |

**Chỉ tiêu tổng (theo CONF §5.1/§5.3):**
- P0: tổng lần chọn kho lặp giảm **≥ 80%** so baseline; từng kịch bản `S-F87-01..10` đạt cột After hoặc ngoại lệ có lý do PM/Owner chấp thuận; không tăng thao tác ở luồng hiện có.
- P1: từng màn/mục được chốt giảm **≥ 50%** thao tác chọn lại (mục tiêu 0 khi quay lại/F5).
- Không diff API/DB/migration/permission; backend suite JUnit 5 + RestAssured trên PostgreSQL/Redis thật pass; không `.spec.ts`; 0 `console.error`; `overflow=0`; touch `>= 40px`; parity i18n.

### 8.3. Kịch bản E2E chính (QA thực hiện tuần tự, ảnh nhúng trong `TR-S13-001` canonical)

1. **Chuẩn bị (mỗi kịch bản):** đăng nhập đúng vai; xóa key `openerp.ctx.v1.*` + xóa query `order/hidden/warehouse` (fresh context); xác nhận dữ liệu/seed; mở buồng network/console; chụp ảnh desktop `1440×1000` và mobile `390×844` cho luồng chính.
2. **Luồng E2E kho A (AC-01, AC-03, AC-06):** V4 đăng nhập → `/apps/inventory` (home) chọn kho A ở `#inventory-home-warehouse-picker` → kiểm chip `#inventory-home-warehouse-context-value` + URL `?warehouse=A` → mở Nhập kho qua quick action → kiểm drawer prefill A (`#inventory-create-input-warehouse`) → thêm dòng SKU + số lượng → Lưu nháp → chi tiết phiếu hiện → bấm `#inventory-receipt-drawer-btn-create-next` → form sạch prefill A → đóng/ hủy (xác nhận discard nếu bẩn) → về Tổng quan → Danh mục kho (`#inventory-warehouse-screen`, chip A không lọc list) → Tồn kho (`#inventory-stock-screen` lọc A) → Xuất kho (`#inventory-issue-screen` lọc A, context bar A) → quay lại Nhập kho → F5 → Back/Forward → rời sang Settings rồi quay lại `/apps/inventory` → logout/login cùng V4/T1 → mở Nhập kho: tất cả 0 lần chọn lại A; ảnh trước/sau; localStorage chỉ key đúng scope/whitelist.
3. **Deep link & lịch sử (AC-03):** khi bộ nhớ A, dán `/apps/inventory/receipts?warehouse=B` → không nháy A, 1 lần tải B, URL/network đúng; F5 giữ B; Back về trang trước không kẹt vòng; bộ nhớ cập nhật B. Sau đó dán `?warehouse=KHONG-TON-TAI` → banner forbidden hiện (hành vi cũ), bấm reset → về ALL, không tự nhảy B/A, key không còn field kho.
4. **ALL & bỏ chọn (AC-01):** chọn "Tất cả kho" → chuyển màn/quay lại → không tự áp A; URL không thêm `warehouse=A`; bấm bỏ chọn → key mất `warehouseCode`, URL mất param, nút disabled.
5. **Forbidden do bộ nhớ (AC-02):** user branch-limited D (hoặc thu hồi quyền/thu hồi branch với kho A) nhớ A → mở màn lọc (stock/receipts/home) → không hiện `INV_WAREHOUSE_FORBIDDEN`; key clear; URL sạch; retry 1 lần ALL; 0 request A; 0 `console.error`. Đối chiếu: user mở trực tiếp URL `?warehouse=A` không quyền → banner forbidden hiện như cũ + reset.
6. **Cô lập (AC-02):** cùng trình duyệt: user A1 chọn A → logout → user A2 (cùng T1) đăng nhập → không thấy A; user T2 đăng nhập → không thấy A; rà localStorage: key scope đúng tenant+user, không có token/PII/số lượng/giá/lý do/serial/lô/reference; dump key ghi vào TR.
7. **Smart defaults (AC-04):** tạo 3 SKU liên tiếp (S-F87-11); tạo 3 kho liên tiếp (S-F87-12); tạo phiếu nhập/xuất/chuyển/kiểm kê với loại khác mặc định → mở lại kiểm prefill loại/kho đích/scope/blind; xác nhận không lưu dữ liệu dòng; ngày hủy sổ hiện tại là hôm nay.
8. **Continue-create & quick actions (AC-05):** S-F87-04 từng loại phiếu (receipt/issue/transfer/stocktake) đủ quyền và thiếu quyền; S-F87-05 4 quick action từ chi tiết kho; kiểm double-click nút create-next không tạo/nhảy 2 lần; kiểm form cũ dữ liệu không rò sang form mới; kiểm list filter/sort/page/cột còn nguyên sau lưu/đóng/continue; S-F87-06 SKU/lô/serial/stock + tạo nhập/xuất từ dòng tồn.
9. **Home/scan (AC-05d):** context A → quét SKU thuộc A → điều hướng stock có `warehouse=A`; context A → quét mã thuộc B (hoặc mã không có trong A) → rỗng → thấy hint + `#inventory-home-scan-btn-all` → bấm → tìm thấy B → điều hướng có `warehouse=B`, context cập nhật B nếu URL B hợp lệ; chọn ALL → quét trả kết quả mọi kho, điều hướng dùng `item.warehouse_code` (không âm thầm lọc).
10. **P1 (AC-07/08):** từng màn attendance/catalog/document-template/employee/modules/sample-records + báo cáo XNT: đặt tab/filter/kỳ → F5 → rời/quay lại → URL không param → hydrate replace; deep link có param thắng; localStorage trống giữ mặc định; kiểm ID/route/không reload 2 lần; ghi số chọn lại before/after.
11. **Chất lượng (AC-06):** Desktop `1440×1000` + Mobile `390×844` (và `1366×768` nếu có): `overflow=0`, touch `>= 40px`, 0 `console.error`, 0 raw key/emoji, parity i18n (`npm run i18n:check`), ID duy nhất cho mọi phần tử mới/giữ, copy quét từ cấm Mục 10.3, backend tests PG/Redis thật pass, `git diff` không có backend/API/DB/migration/permission.

### 8.4. Assertions localStorage & bảo mật (bắt buộc ghi vào TR)

- Liệt kê key bắt đầu `openerp.ctx.v1.` sau mỗi luồng: đúng `openerp.ctx.v1.inventory.<tenantId>.<userId>` (hoặc scope P1 tương ứng), không có key chứa email/tên, không có key của user khác bị đọc/áp (key của user A còn tồn tại khi user B đăng nhập là bình thường nhưng phải chứng minh không đọc/không hiển thị).
- Parse JSON value: chỉ có `v: 1`, `sections` whitelist; không có `token`, `refresh_token`, `password`, `email`, `name`, `phone`, `qty`, `price`, `cost`, `reason`, `serial`, `lot`, `reference`, `lines`, `sku_code`, `voucher_no` hoặc chuỗi tìm kiếm. Với inventory, kiểm cả sau khi tạo phiếu/kho/SKU và sau khi nhập lý do hủy sổ (không xuất hiện trong key).
- Hỏng dữ liệu: sửa value thành JSON lỗi/sai `v`/field lạ/quá dài → tải lại màn: không crash, 0 `console.error`, dùng URL/mặc định, lần ghi sau ghi đè schema hợp lệ; giả lập storage bị chặn (private mode/devtools override) → màn vẫn chạy bằng URL/mặc định, 0 `console.error`.
- Server vẫn chặn cuối: gọi API trực tiếp với kho không quyền (curl/DevTools) vẫn trả `403/404` i18n như hiện tại; không có diff backend/API/DB/permission/RLS.

### 8.5. Đề xuất checklist bổ sung cho `agent_qa.md` (không sửa file này trong bước Architect; PM/QA phối hợp sau)

- [ ] Rà localStorage key `openerp.ctx.v1.*`: đúng scope `tenant_id+user_id`, đúng schema version, chỉ trường whitelist, 0 dữ liệu nhạy cảm (token/PII/số lượng/giá/lý do/serial/lô/reference/dòng SKU).
- [ ] URL-first: deep link/query luôn thắng bộ nhớ; hydrate dùng replace (không thêm history); Back/Forward không kẹt vòng; F5 giữ trạng thái; không gọi API dữ liệu trước khi resolve ngữ cảnh; không tải 2 lần/nháy dữ liệu cũ.
- [ ] Ngữ cảnh hiển thị rõ + đổi được + bỏ chọn được trên mọi màn có quyền; màn không lọc không âm thầm lọc; ALL tường minh không bị áp lại kho cũ; khôi phục/xóa ngữ cảnh sau logout-login cùng user/tenant.
- [ ] Kho nhớ không hợp lệ/không quyền/branch-limited: không tự áp, không lỗi forbidden do bộ nhớ, retry tối đa 1 lần, 0 request với kho cấm; URL forbidden trực tiếp giữ hành vi cũ; reset không tái áp bộ nhớ.
- [ ] Cô lập trình duyệt dùng chung: user khác cùng tenant/tenant khác không thấy chip/lọc/URL/request mang ngữ cảnh người trước.
- [ ] Form tạo mới prefill ngữ cảnh hợp lệ; tạo liên tiếp giảm >= 60% chọn lại; giá trị sai fallback im lặng; không lưu ngày/ô tìm kiếm/số lượng trong storage.
- [ ] "Tạo phiếu mới cùng kho": 1 chạm, form sạch, đúng quyền, không double-submit, giữ filter/sort/page/cột; quick action chi tiết kho đúng đích; dòng SKU/lô/tồn mở thẻ kho/tạo phiếu giữ SKU+kho; home/scan đúng ngữ cảnh/ALL.
- [ ] P1: tab/filter/kỳ an toàn nhớ khi URL không khai báo; URL/deep link thắng; F5/Back/Forward đúng; không phá route/ID/script QA; giảm >= 50% chọn lại; ghi rõ Not Run nếu phần P1-B chưa làm.
- [ ] Chất lượng: Desktop `1440×1000` + Mobile `390×844` `overflow=0`, touch `>=40px`, 0 `console.error`, 0 raw key/emoji, parity i18n, copy nghiệp vụ, stable ID duy nhất, không diff API/DB/migration/permission, backend PG/Redis thật pass, một `TR-S13-001` canonical nhúng ảnh luồng E2E.

---

## 9. Rollback, tương thích & migration dữ liệu localStorage

| Hạng mục | Thiết kế |
| :--- | :--- |
| DB/API/migration | **Không có** thay đổi DB/schema/migration/API/DTO/Entity Registry/permission; rollback DB = N/A |
| Rollback code | Revert các file frontend/shared/P1 ở trên và rebuild web/module bundles; không cần rollback dữ liệu |
| Tương thích localStorage | Key mới `openerp.ctx.v1.*` tách biệt; không đọc/ghi key cũ; dữ liệu v1 còn sót sau khi revert chỉ là key vô hại, có thể xóa thủ công; nâng schema tương lai dùng `v: 2`, đọc `v !== 1` bỏ qua, không crash |
| Không có key / storage lỗi | Hành vi giống baseline: URL/mặc định; mọi tính năng vẫn dùng được, chỉ mất tiện ích nhớ ngữ cảnh |
| Thiết bị/trình duyệt khác | Ngữ cảnh theo trình duyệt/origin (localStorage), không đồng bộ đa thiết bị — đúng ngoài scope server preference |
| QA script/URL contract | Route canonical giữ nguyên; query `?warehouse=<code>` giữ nguyên; P1 thêm param additive (`mpy`, `mpm` attendance; `tab/status/type/page` employee) không phá URL cũ; ID cũ giữ nguyên, ID mới ghi §4.9; script QA nên xóa key `openerp.ctx.v1.*` khi cần baseline trống |
| Điều kiện dừng | Nếu phát sinh bắt buộc đổi API/DB/backend/permission: dừng, báo PM, tách scope + thiết kế/duyệt lại (CONF §2.3) |

---

## 10. Rủi ro & giới hạn còn lại

| Mã | Rủi ro/giới hạn | Mức | Giảm thiểu/ghi chú |
| :--- | :--- | :--- | :--- |
| R-F87-01 | Ngữ cảnh cũ trỏ kho xóa/ngưng/thu hồi quyền → lọc sai/lỗi | Cao | Validate 2 lớp + fallback forbidden 1 lần; test S-F87-09; server chặn cuối |
| R-F87-02 | Rò ngữ cảnh giữa user/tenant dùng chung trình duyệt | Cao | Key tenant+user hiệu lực; không đọc key người khác; test S-F87-10 |
| R-F87-03 | `GET /warehouses` không phản ánh branch scope | Cao | Fallback `INV_WAREHOUSE_FORBIDDEN` từ bộ nhớ; không nới backend; test branch-limited (hoặc báo Not Run nếu không seed được) |
| R-F87-04 | URL vs bộ nhớ xung đột/nháy A/tải 2 lần | Trung bình | URL-first; hydrate replace; gate resolve trước API; test network S-F87-08 |
| R-F87-05 | Key localStorage cũ không scoped | Trung bình | Không tái sử dụng/không đổi; P2 chuẩn hóa |
| R-F87-06 | Phá QA script/ID/route do thêm control/param | Trung bình | Giữ ID hiện có; ID mới bảng §4.9; param P1 additive; QA cập nhật script theo DES |
| R-F87-07 | Xung đột follow-up 4 (`BUG-790..793`) working tree chưa commit | Trung bình | Dev follow-up 5 làm trên baseline tích hợp sau follow-up 4 theo thứ tự PM; không chồng file ngoài scope; QA test bản tích hợp |
| R-F87-08 | Lưu dữ liệu nhạy cảm/quá lớn vào localStorage | Cao | Whitelist cứng §2.4; max 2048 bytes; rà key/value bằng script/QA |
| R-F87-09 | Thiếu cặp i18n/copy kỹ thuật/emoji/tràn mobile khi thêm nhãn/nút | Trung bình | Bảng key §4.10; copy nghiệp vụ; `npm run i18n:check`; QA Desktop+Mobile |
| R-F87-10 | localStorage bị chặn/private mode/hỏng/mất key | Thấp | Try/catch degrade im lặng; tách khỏi key phiên; test storage lỗi |
| R-F87-11 | Scan ưu tiên A khi mã thuộc B gây hiểu nhầm | Trung bình | Hint rõ + nút tìm tất cả; test quét chéo kho; không âm thầm đổi sang B khi chưa chọn tìm tất cả |
| R-F87-12 | P1 đụng màn signal-only (employee) hoặc phình scope | Trung bình | Phasing Q-F87-09; employee chỉ URL tab/status/type/page list + memory; org/form/workflow để P2 có thiết kế riêng |
| R-F87-13 (mới) | Sau hydrate, F5 biến provenance thành `url`; nếu quyền bị thu hồi đúng lúc giữa hydrate và F5, lỗi forbidden có thể hiện như URL | Thấp | Chấp nhận: URL đã chứa `warehouse` sau hydrate (hành vi deep link hiện hành); fallback memory bảo vệ lần đầu; ghi rõ limitation |
| R-F87-14 (mới) | Attendance kiosk công khai nếu đọc bộ nhớ sẽ rò/áp nhầm tab của tài khoản nội bộ trên cùng thiết bị | Cao | Quy tắc cứng: `kiosk`/`isStandaloneKioskMode` không đọc/ghi/áp bộ nhớ, không hydrate; ưu tiên route kiosk tuyệt đối |
| R-F87-15 (mới) | `sample-records` không có control lọc trạng thái nên chỉ nhớ `pageSize`; AC-08 phần "bộ lọc/trạng thái" là N/A | Thấp | Ghi rõ trong design/TR; không tự thêm filter ngoài scope; P2 nếu muốn bổ sung filter |
| R-F87-16 (mới) | `organization`/`form`/`workflow` chưa có URL state nên không nhớ đợt này | Thấp | Đã chuyển P2 backlog có điều kiện thiết kế URL state riêng; không ghi Done cho phần chưa làm |
| R-F87-17 (mới) | Nhiều màn P1 cập nhật URL qua cơ chế host khác nhau (v1/v2 event) dễ echo/loop hoặc push thừa | Trung bình | Dùng `emitModuleRouteChange` v2 với `history` rõ ràng; cờ chống echo; hydrate 1 lần; test Back/Forward + network/URL |

---

## 11. Tự review kỹ thuật, phần Pending & bàn giao PM

- **Đã review kỹ thuật (Self-reviewed):** đối chiếu trực tiếp code baseline `bbd53771` + working tree follow-up 3/4 (không sửa code) cho shell/list/home/policy/audit/drawers/scan/state/permission/i18n; module-host context + route validation/history; attendance/catalog/document-template/employee/modules/sample-records; xác nhận **không** cần đổi API/DB/DTO/migration/permission; hợp đồng store/key/schema/whitelist/URL-first/fallback/ID/i18n/Q-F87 nhất quán với CONF-S13-006 và ui_ux_standards Mục 13; xác định rõ P1 phasing và các điểm N/A/P2.
- **Chưa kiểm chứng / Pending:** PM gate follow-up 5 (chấp thuận thiết kế + giao `HANDOFF-S13-FOLLOWUP5-DEV`); Dev triển khai và cập nhật code i18n sync; QA chạy `TP/TR-S13-001` canonical với browser thật (Dual-Mode), network/localStorage assertions, backend PG/Redis thật; nghiệm thu khách hàng/reviewer độc lập **Pending**. Các con số before/after là mục tiêu từ ANL/CONF, QA ghi số thực tế.
- **Không tuyên bố:** `DES Approved`, QA Pass, item Done; không sửa FEAT/CONF/ANL/BUG/reading guide/guides/logs/`agent_qa.md`; không commit/push.
- **Check-docs:** đã chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` sau khi tạo file này và cập nhật `ui_ux_standards.md` ngày 2026-12-21: kết quả `{ markdownFiles: 276, checkedLinks: 5241, checkedItems: 902, checkedDocumentIds: 221, errors: [] }`, exit code 0 (xem thêm báo cáo bàn giao PM; không sửa reading guide để chèn link — PM cập nhật ở `TASK-800`).

**Bàn giao PM (tóm tắt):** tạo DES-UI-S13-005 0.1 (Draft/Proposed, Self-reviewed); cập nhật `ui_ux_standards.md` Mục 13; chốt `Q-F87-01..12` theo §6; phạm vi Dev follow-up 5 = P0 inventory theo §3–§4 + P1-A/P1-B theo §5 (P2 backlog rõ §5.1); QA dùng kịch bản §8 + checklist đề xuất §8.5; không có thay đổi API/DB/backend.
