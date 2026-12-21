# [HANDOFF-S13-FOLLOWUP5B-DEV] Work order PM → `sdlc-developer` — Fix round follow-up 5B cho `FEAT-87`: `BUG-803/806` (High) + `BUG-804/805/807/808` (Medium), QA retest TR 8.10 → 8.11

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP5B-DEV / 0.2 / **Delivered — Fixed 6/6, chờ QA retest TR 8.10 → 8.11** |
| Ngày / owner / người giao | 2026-12-21/22 / `sdlc-pm` → `sdlc-developer`; delivery `sdlc-developer` 2026-12-22 |
| Input hiện hành | [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) (Fail — QA không sign-off) · [TP-S13-001 5.9 §23](../08_testing/01_TP-S13-001_inventory_test_plan.md) · [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md) · [DES-UI-S13-005](../06_designs/ui/05_DES-UI-S13-005_context_continuity_minimal_actions.md) 0.1 · [CONF-S13-006](../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) · [HANDOFF-S13-FOLLOWUP5-DEV](./00_HANDOFF-S13-FOLLOWUP5-DEV.md) 0.3 · `BUG-803`, `BUG-804`, `BUG-805`, `BUG-806`, `BUG-807`, `BUG-808` |
| Baseline / môi trường | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C+4E+5 chưa commit; 4 container healthy; served `/index.html` md5 `7b553fda81d1d33412704f0459955c7a`, token `eb0ffb0ef2dfea89`, `modules/inventory/main.js` `f68d6687b083b535cf4427d1e276333b`; 6/6 login QA local 200; tenant `qa-s22-demo`; không reset/xóa DB/Redis/volume; cache policy BUG-789 giữ nguyên |
| depends_on / blocks | depends: QA TR 8.10 §29 phát hiện `BUG-803..808`; blocks: QA retest `TASK-797` TR 8.10 → **8.11 §30** + PM gate `REV-S13-011` + delivery gộp follow-up 3+4+5 commit/push/PR #176 |

## 1. Mục tiêu

Sửa tận gốc 6 lỗi QA phát hiện ở TR 8.10 trên bundle follow-up 5: **2 High** (`BUG-803`, `BUG-806`) trước, rồi **4 Medium** (`BUG-804`, `BUG-805`, `BUG-807`, `BUG-808`). Giữ nguyên toàn bộ hành vi follow-up 5 đã Pass (P0 32/32, `screens-v1`, `forbidden-branch` 10/10, `smart-defaults-continue` 18/18, `mobile-dyad` 10/10, regression 23/23, P1-B 100%, follow-up 3/4) và không phá cache/static token/ID/i18n. Sau fix, QA retest TR 8.11 phải đạt **0 Critical/High mở** và toàn bộ 6 bug Verified — Done.

**Không làm:** không đổi scope/AC/kiến trúc; không migration/schema mới (trừ khi bắt buộc và phải nêu rõ + backup/verify); không sửa nginx/loader/build token; không sửa follow-up 4 shared component contract ngoài phạm vi bug; không sửa TR/TP/evidence/BUG files ngoài cập nhật trạng thái `Fixed — chờ QA retest`; không ghi đè/sửa evidence cũ; không commit/push; không reset/xóa DB/Redis/volume/container; không in token/credential/PII.

## 2. Phạm vi từng bug (đọc kỹ BUG file tương ứng trong `07_items/`)

### 2.1. `BUG-803` — **High** — `/apps/inventory` bare/trailing slash mất `?warehouse=A`, push history, 2 overview, Back kẹt vòng
- **Hiện tượng:** V4 memory `QA4-W1`; rời module sang `/account/detail`, mở lại `/apps/inventory` (hoặc `/apps/inventory/`): URL cuối `/settings/apps/inventory/home` **thiếu `?warehouse=QA4-W1`**, history +2 (replace + push), **2 request** `GET /api/v1/inventory/workspace/overview?warehouse_id=...`, Back 2 lần vẫn đứng ở `/settings/apps/inventory/home`. Control `/apps/inventory/home` đạt (URL có param, replace, 1 request, Back về `/account/detail`).
- **Yêu cầu:** entry bare/trailing slash phải tương đương `/apps/inventory/home`: hydrate `?warehouse=QA4-W1` bằng **replace** (không push, history +1), **1 request** overview scoped A, Back về trang trước; không tạo vòng redirect; giữ chip/picker A và drawer prefill A; áp dụng cả khi memory = ALL/forget/không có memory (không thêm history thừa, ít nhất 1 request).
- **Gợi ý phân tích:** `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts` + `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts` (`applyHostRoute`/`emitRoute` dùng `navigation.consume()` push cho default segment) + `inventory-navigation.service.ts`/`inventory-working-context.service.ts`. Default segment (bare/root) phải emit bằng replace trước khi hydrate hoặc không push khi chỉ là default redirect; đảm bảo `?warehouse` không bị mất khi host nhận route.

### 2.2. `BUG-806` — **High** — API danh sách item catalog 500 khi lọc `relation_type`
- **Hiện tượng:** `GET /api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY&page=0&size=10` → **500** `INTERNAL_SERVER_ERROR`; tương tự `CLASSIFICATION`/`ALLOCATION`/`CUSTOM`; bỏ tham số → 200; `?status=ACTIVE&relation_type=HIERARCHY` → 500. Log: `QueryArgumentException: Argument [HIERARCHY] of type [String] did not match parameter type [CatalogRelationType]` tại `CatalogPanacheExecutor.bind(CatalogPanacheExecutor.java:357)` ← `selectEntities` ← `merged` ← `CatalogGateway.adminPage` ← `CatalogItemService.page` ← `CatalogTypeResource.listItems`.
- **Yêu cầu:** parse `relation_type` sang `CatalogRelationType` (hoặc tham số enum/cast đúng) để 200 với 4 giá trị hợp lệ; giá trị sai phải trả **400** validation đúng 4 khuôn mẫu API (không 500, không hardcode tiếng Việt vào `errors`); UI catalog lọc quan hệ tải được danh sách; giữ URL/memory `relation_type` follow-up 5.
- **Bắt buộc test:** thêm test backend chạy trên **PostgreSQL + Redis thật** (không H2/mock) cho `relation_type` 4 giá trị hợp lệ (200, đúng item/trang) + giá trị sai (400 code chuẩn) + kết hợp `status`.
- **Gợi ý file:** `plugins/catalog/src/main/java/**` (`CatalogPanacheExecutor`, repository/gateway/service/resource nếu cần), test trong `plugins/catalog/src/test/java/**` (theo profile test hiện hành `OPENERP_TEST_REDIS_HOSTS`/DB test thật như `S13Followup4cIntegrationTest`).

### 2.3. `BUG-804` — **Medium** — Đọc working context không validate độ dài/whitelist section
- **Hiện tượng:** envelope 3076 bytes (`junk.blob`) vẫn được áp dụng (chọn `QA4-W1`, URL/picker A), sau đó chọn `QA4-W2` thì localStorage không đổi mãi (merge >2048 → `return false` im lặng); section lạ `evil` còn sót sau khi ghi; field lạ trong `context` đã bị loại (đạt); JSON hỏng/v2/unsafe/blocked đạt.
- **Yêu cầu:** `parseEnvelope`/read kiểm tra `v===1`, `sections` object, **tổng UTF-8 ≤ 2048 bytes**, section/field thuộc whitelist scope; envelope quá dài/sai schema → coi là hỏng, bỏ qua, fallback `Tất cả kho`, 0 `console.error`. Khi ghi sau phải ghi đè được envelope sạch ≤2048 (kể cả key cũ quá dài) và không giữ section lạ; giữ giới hạn 2048 khi ghi và các ca đối chứng đạt.
- **Gợi ý file:** `src/frontend/shared/utils/working-context.ts` (và caller nếu cần truyền whitelist section theo scope/module).

### 2.4. `BUG-805` — **Medium** — Kết quả quét "Tìm trong tất cả kho" trùng `id` DOM
- **Hiện tượng:** 6 kết quả `match_type=BIN_CODE`, mã `QA4-B1` thuộc 6 kho → cả 6 nút cùng `id="inventory-home-scan-result-BIN_CODE-QA4-B1"`; `track` key trùng; chức năng điều hướng đúng (đạt).
- **Yêu cầu:** mỗi dòng kết quả có `id` **duy nhất, ổn định** `<hostId>-scan-result-<match_type>-<key>` với `<key>` phân biệt theo kho/dòng (ví dụ `warehouse_code` hoặc `item.id`/`bin_id`, slug ASCII an toàn, không index/ngẫu nhiên); track key duy nhất; giữ ID các control đã chốt (`-scan-input`, `-scan-submit`, `-scan-empty-context-hint`, `-scan-btn-all`, `-scan-scope-all`, prefix `-scan-result-`); điều hướng giữ nguyên.
- **Gợi ý file:** `plugins/inventory/web/src/app/components/inventory-scan-box.component.{ts,html}`.

### 2.5. `BUG-807` — **Medium** — Attendance route gốc không áp tab đã nhớ
- **Hiện tượng:** memory `state.tab="requests"`; mở `/settings/apps/attendance` → URL `?tab=self&page=0&size=100`, tab `Chấm công của tôi`, history `replace` rồi **`push`**; memory không bị ghi đè nhưng không áp dụng. Deep link path/`tab` thắng; `ty`/`ts` hydrate replace đạt; kiosk không đọc/ghi memory đạt.
- **Yêu cầu:** route gốc không khai báo tab + identity sẵn sàng → đọc memory, set tab hợp lệ theo `screenTabs()`, emit URL bằng **replace** (không push), F5 giữ, không ghi đè memory; localStorage trống giữ `self`; deep link thắng; kiosk vẫn không đọc/ghi memory. Fix gốc race identity (effect theo `tenantId/userId` hoặc resolve lại sau khi identity có).
- **Gợi ý file:** `plugins/attendance/web/src/app/attendance-screen.component.ts`.

### 2.6. `BUG-808` — **Medium** — Catalog route mặc định áp memory cho control/data nhưng không hydrate URL
- **Hiện tượng:** memory tenant `{filter:"COMMUNE", status:"INACTIVE", view:"tree"}`; mở `/settings/apps/catalog` hoặc `/all/-/100/1/-/list`: URL vẫn `/all/-/100/1/-/list` (thiếu `COMMUNE`/`status`/`view`), history có push, nhưng control đã INACTIVE/tree và request dùng `types/COMMUNE/items?status=INACTIVE`; deep link/edits đạt.
- **Yêu cầu:** route mặc định/`all` + memory hợp lệ → sau khi `types()` sẵn sàng hydrate URL **một lần bằng replace** (`/settings/apps/catalog/<CODE>/...?status=...&view=...`, đủ `as_of/relation_type` nếu có), không push, rồi mới tải dữ liệu; control và URL khớp; deep link vẫn thắng memory và cập nhật memory; các module khác giữ nguyên.
- **Gợi ý file:** `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts`, `plugins/catalog/web/src/app/core/catalog-plugin-shell.component.ts`, `catalog-runtime.service.ts` (nếu cần).

## 3. Write scope

- Frontend: `plugins/inventory/web/src/app/components/inventory-scan-box.component.{ts,html}`; `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts` + `core/inventory-navigation.service.ts`/`core/inventory-working-context.service.ts` (chỉ nếu cần cho BUG-803); `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts` (chỉ nếu cần, giữ redirect legacy); `src/frontend/shared/utils/working-context.ts`; `plugins/attendance/web/src/app/attendance-screen.component.ts`; `plugins/catalog/web/src/app/**`; i18n vi/en + mirror nếu thêm key.
- Backend: `plugins/catalog/src/main/java/**` + `plugins/catalog/src/test/java/**` (và test profile nếu cần) cho BUG-806; hạn chế tối đa file backend ngoài catalog; nếu sửa backend phải rebuild/redeploy `openerp-backend` giữ DB/Redis/volume.
- Docs Dev: cập nhật `BUG-803..808` (trạng thái `Fixed — chờ QA retest`, nguyên nhân/file/test), `TASK-796` (append fix round 5B), `FEAT-87` (giữ In Progress), `00_HANDOFF-S13-FOLLOWUP5B-DEV.md` **0.2** Delivery. Không sửa TR/TP/evidence/guides/reading guide/logs/REV/rule.
- `.tmp` không commit; không đưa script/credential vào repo docs.

## 4. Build / test / deploy / verify bắt buộc

- Backend (do sửa BUG-806): chạy test PG/Redis thật cho catalog + test follow-up 5 liên quan (`mvn -f plugins/pom.xml -pl catalog test` và test tích hợp theo profile hiện hành; ghi rõ lệnh/DB test/redis, không H2/mock); `docker compose build backend && docker compose up -d --no-deps backend` (giữ postgres/redis/volume; nếu web đổi thì rebuild/redeploy web; **được phép deploy ngay** vì QA đã xong 8.10).
- Web: `npm run inventory:ui:build` (nếu đổi inventory), `npm run web:build` EXIT 0 đủ 10 module, `npm run i18n:check` EXIT 0; static check 0 `.spec.ts`/inline/emoji/raw key/copy kỹ thuật; `git diff --check`.
- Verify sau deploy: 4 container healthy; `/healthz` 200; served `/index.html` md5/token mới ghi rõ; 10/10 module `main.js` served==local; cache BUG-789 intact (index `no-cache`, root hashed `immutable`, modules `no-cache`); note local vs Docker CSS/token difference như 0.3.
- Smoke thật (Playwright/Chromium, không claim QA Pass): bare `/apps/inventory` + trailing slash (BUG-803), `GET catalog items?relation_type=HIERARCHY` 200 + UI list (BUG-806), storage 3076/evil rewrite (BUG-804), scan ALL 6 row id unique (BUG-805), attendance root tab memory replace (BUG-807), catalog default route URL hydrate replace (BUG-808); hồi quy nhanh P0 chính + follow-up 4 + cache; ghi limitations; 0 `console.error` mới (trừ known baseline/403 forbidden đã phân loại).

## 5. Hoàn thành khi

- 6 bug đã sửa thật + test PG/Redis thật cho BUG-806; build/deploy/served verified; BUG files + `TASK-796` + FEAT-87 + handoff 5B 0.2 cập nhật trung thực; QA có thể nhận `HANDOFF-S13-FOLLOWUP5B-QA` để retest TR 8.10 → 8.11.

## 6. Delivery 0.2 — `sdlc-developer` (2026-12-22)

**Trạng thái:** **Delivered — Fixed 6/6 `BUG-803..808`, chờ QA retest TR 8.10 → 8.11**; không claim QA Pass, không tự đánh Done/Verified, không commit/push. Giữ nguyên DB/migration/nginx/build token/cache policy BUG-789; không sửa TR/TP/evidence/rules/guides/reading guide/logs/REV; không ghi đè evidence cũ; không tạo BUG mới.

### 6.1. Root cause → fix → file → kiểm chứng từng bug

- **`BUG-803` (High — `/apps/inventory` bare/trailing slash):**
  - Nguyên nhân: `legacyModuleRedirectGuard` đưa `/apps/inventory` (bare/`/`) về `/settings/apps/inventory` không có screen; Core route rỗng làm shell inventory chuyển `/home` bằng `push`, đè hydration replace trước đó, host remount gây 2 request `workspace/overview` và entry bare làm Back kẹt vòng; cache hydrate còn sót qua remount.
  - Fix: guard chuẩn hóa trực tiếp `inventory` bare/trailing slash → `/settings/apps/inventory/home` giữ query; shell inventory đánh dấu default/unknown redirect là URL normalization và emit `history:'replace'`; thêm `InventoryWorkingContextService.resetForShellMount()`.
  - File: `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts`, `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts`, `plugins/inventory/web/src/app/core/inventory-working-context.service.ts`.
  - Smoke Dev (bundle served): bare/slash → `/settings/apps/inventory/home?warehouse=QA4-W1`, 0 push / replace, 1 `overview?warehouse_id=<QA4-W1>`, history +1, Back `/account/detail`; no memory/ALL → `/home`, 0 push, 1 overview, Back account; 0 console error.

- **`BUG-806` (High — catalog items API 500 `relation_type`):**
  - Nguyên nhân: `relation_type` truyền raw `String` vào tham số HQL/JPQL kiểu enum `CatalogRelationType` trong `CatalogTypedQueries.itemsMerged/itemsExport` → Hibernate `QueryArgumentException` → 500; nhánh export tương tự.
  - Fix: validate/parse `CatalogRelationType` bằng `CatalogSupport.parseEnum(...)` tại `CatalogItemService.page` và `CatalogImportExportService.export` trước gateway/query; giá trị sai → 400 `VALIDATION_FAILED` (errors field `relation_type`, code `VALIDATION_INVALID`, params.field, timestamp; không text lokalize); typed query dùng `asRelationType(...)`.
  - File: `plugins/catalog/src/main/java/com/vn9melody/openerp/plugins/catalog/service/CatalogItemService.java`, `.../service/CatalogImportExportService.java`, `.../gateway/CatalogTypedQueries.java`; test mới `plugins/catalog/src/test/java/com/vn9melody/openerp/plugins/catalog/CatalogRelationFilterIntegrationTest.java`, `CatalogTestEnv.java`, `CatalogTestDb.java`, `CatalogTestTenantFilter.java`; `plugins/catalog/src/test/resources/application.properties`; `plugins/catalog/pom.xml` (test-scope Flyway deps, không đổi migration/schema).
  - Test PG/Redis thật: `mvn -f plugins/pom.xml -pl catalog test` → **EXIT 0 / BUILD SUCCESS**, `Tests run: 4, Failures: 0, Errors: 0` (`CatalogRelationFilterIntegrationTest` 1 test + `CatalogCrossPluginManifestTest` 3 test); DB PostgreSQL thật `openerp_test_s13_5b_catalog` được tạo lại + migrate bằng Flyway migrations hiện có (`src/backend/src/main/resources/db/migration`), Redis thật DB 1; không H2/mock. Test chứng minh 4 enum `HIERARCHY/CLASSIFICATION/ALLOCATION/CUSTOM` → 200 đúng items/page/size/total, kết hợp `status=ACTIVE/INACTIVE`, phân trang `size=1`, giá trị sai (kể cả kèm status) → 400 envelope chuẩn. Log test có 1 dòng cảnh báo Hibernate tenant-scope ngoài JTA lúc boot harness, không làm fail assertion nào.
  - Deploy + API served: 7/7 check Pass (4 enum 200, status+relation 200, invalid 400 đúng code/errors/params/timestamp/no localized text, invalid+status 400); UI catalog relation `HIERARCHY` gọi `GET /api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY&status=INACTIVE&page=0&size=100` → 200, 0 response 500.

- **`BUG-804` (Medium — working context read validation):**
  - Nguyên nhân: `parseEnvelope`/read không kiểm tổng UTF-8 ≤ 2048 bytes, không whitelist section/field; write merge lại section lạ (`junk`/`evil`) nên envelope >2048 làm lần ghi sau bị từ chối im lặng.
  - Fix: thêm whitelist section/field theo scope (`inventory`, `attendance`, `catalog`, `doctpl`, `employee`, `core-settings`); read bỏ envelope >2048 bytes/sai schema, lọc section/field lạ; write lọc lại whitelist, bỏ section lạ, ghi đè envelope hỏng/quá dài bằng envelope v1 sạch ≤2048; giữ giới hạn 2048 và các ca đối chứng.
  - File: `src/frontend/shared/utils/working-context.ts`.
  - Smoke Dev: envelope 3076 B (`junk.blob`) bị bỏ → fallback `Tất cả kho`; chọn `QA4-W2` ghi đè 57 B sạch; envelope `evil` + `token/search/qty` → áp `QA4-W1`, chọn `QA4-W2` ghi đè chỉ còn `sections.context.warehouseCode`; JSON hỏng/v2/`<script>` fallback ALL; 0 console error.

- **`BUG-805` (Medium — duplicate scan result IDs):**
  - Nguyên nhân: `resultRowId` với `BIN_CODE` chỉ dùng `bin_code`, cùng ô kệ ở nhiều kho trùng `id`; track key cũng trùng.
  - Fix: `resultKey(item)` thêm định danh kho/dòng (`BIN_CODE` gồm `bin_code` + `warehouse_code`; `LOT_NO`/`SERIAL_NO` gồm mã + id khi có; `SKU_CODE`/`BARCODE` giữ key cũ); template track theo `resultRowId(item)`; giữ prefix/ID các control đã chốt.
  - File: `plugins/inventory/web/src/app/components/inventory-scan-box.component.ts` + `.html`.
  - Smoke Dev: ALL `QA4-B1` trả 6 ID duy nhất `inventory-home-scan-result-BIN_CODE-QA4-B1-<warehouse>`, 0 trùng; click `#...-QA4-W2` điều hướng `warehouse=QA4-W2`, picker `QA4-W2`; 0 console error.

- **`BUG-807` (Medium — attendance root tab memory):**
  - Nguyên nhân: setter `route`/`initialRoute` bỏ qua chuỗi rỗng nên route gốc không chạy `handleRoute`; memory đọc trước khi identity sẵn sàng, không resolve lại; emit mặc định dùng push.
  - Fix: setter nhận cả route rỗng, luôn `handleRoute`; chờ identity rồi resolve lại một lần nếu người dùng chưa chọn tab; hydrate tab hợp lệ theo `screenTabs()` và emit `replace`; giữ deep link thắng memory, kiosk không đọc/ghi memory.
  - File: `plugins/attendance/web/src/app/attendance-screen.component.ts`.
  - Smoke Dev: memory `requests` → `/settings/apps/attendance/requests?tab=requests&page=0&size=100`, active `tab-requests`, 0 push / replace, F5 giữ, memory không đổi; deep link `/approvals` thắng; kiosk không ghi; rời kiosk route gốc áp `approvals` replace; 0 console error.

- **`BUG-808` (Medium — catalog default route hydrate URL):**
  - Nguyên nhân: default/`all` áp memory cho control/data nhưng không đồng bộ URL; shell emit default bằng push + emit trùng sau khi host route áp dụng; trong quá trình sửa phát hiện thêm click type không cập nhật URL do re-entrant hydration hủy navigation, và query-only edits không reload dữ liệu do state key thiếu query params — đã sửa cùng đợt.
  - Fix: catalog shell default route `replace` + chống emit trùng liên tiếp; catalog-admin hydrate memory một lần sau `types()` bằng một `listState.set(..., { history:'replace' })` gồm filter/status/as_of/relation_type/view; guard `hydrating`/`uiNavigationPending` trì hoãn emission trung gian; key chống apply trùng gồm query params; tắt fallback memory sau lần hydrate đầu để thao tác người dùng không bị ghi đè; query-only edits reload đúng.
  - File: `plugins/catalog/web/src/app/catalog-plugin-shell.component.ts`, `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts`.
  - Smoke Dev: edits → `/settings/apps/catalog/COMMUNE/-/100/1/-/list?status=INACTIVE&relation_type=HIERARCHY&view=tree`, memory `tenant` khớp; `/settings/apps/catalog` và `/settings/apps/catalog/all/-/100/1/-/list` → hydrate URL một lần bằng replace, 0 push, control khớp; deep link `?status=ACTIVE&view=multi` thắng memory; UI filter relation reload request có `relation_type=HIERARCHY&status=INACTIVE` → 200; 0 console error/500.

### 6.2. File đã thay đổi (phạm vi follow-up 5B)

- Frontend shared/core: `src/frontend/shared/utils/working-context.ts`; `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts`.
- Inventory: `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts`, `plugins/inventory/web/src/app/core/inventory-working-context.service.ts`, `plugins/inventory/web/src/app/components/inventory-scan-box.component.ts`, `plugins/inventory/web/src/app/components/inventory-scan-box.component.html`.
- Attendance: `plugins/attendance/web/src/app/attendance-screen.component.ts`.
- Catalog FE: `plugins/catalog/web/src/app/catalog-plugin-shell.component.ts`, `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts`.
- Catalog BE + test: `plugins/catalog/src/main/java/.../service/CatalogItemService.java`, `.../service/CatalogImportExportService.java`, `.../gateway/CatalogTypedQueries.java`; test mới `CatalogRelationFilterIntegrationTest.java`, `CatalogTestEnv.java`, `CatalogTestDb.java`, `CatalogTestTenantFilter.java`; `plugins/catalog/src/test/resources/application.properties`; `plugins/catalog/pom.xml` (test deps).
- Docs Dev: `BUG-803..808` (Fixed — chờ QA retest), `TASK-796` (append fix round 5B), `FEAT-87` (giữ In Progress), file này 0.2.
- Không sửa: DB/migration/Flyway migration/nginx/build token/cache policy/loader/Dockerfile; shared component follow-up 4; TR/TP/evidence/rules/guides/reading guide/logs/REV. Working tree còn thay đổi follow-up 3+4+5 chưa commit từ baseline HEAD `bbd53771`, không thuộc phạm vi fix 5B.

### 6.3. Build / test / static

- `npm run inventory:ui:build`: **EXIT 0**.
- `npm run web:build`: **EXIT 0**, 10/10 module bundle (lần cuối 187.2s; log `.tmp/web-build.log`), không còn debug log.
- `npm run i18n:check`: **EXIT 0** (vi 100%; locale khác giữ tỷ lệ incomplete baseline 97.3%/98.2%); không thêm i18n key mới.
- Static check các file chạm: 0 `.spec.ts`, 0 inline template, 0 emoji, 0 `console.log`/`debugger`; `git diff --check` phạm vi file 5B **EXIT 0** (chỉ cảnh báo LF/CRLF pre-existing).
- Backend test: `mvn -f plugins/pom.xml -pl catalog test` → **EXIT 0 / BUILD SUCCESS**, `Tests run: 4, Failures: 0, Errors: 0` (chi tiết PG/Redis thật ở §6.1 `BUG-806`).
- `node --check` các script smoke `.tmp` pass; `.tmp` không commit.

### 6.4. Deploy & verify served (kết quả thật)

- Backend: `docker compose build backend && docker compose up -d --no-deps backend` **EXIT 0** (`openerp-backend` recreated/started; giữ nguyên `openerp-postgres-primary`, `openerp-redis`, volume).
- Web: `docker compose build web && docker compose up -d --no-deps web` **EXIT 0** (`openerp-web` recreated/started; giữ backend/postgres/redis/volume).
- 4 container healthy: `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`, `openerp-web`; `GET http://localhost:8080/healthz` = **200**.
- Served `/index.html`: md5 `653fefec6870a22d12389fa82987ec85`; build token `eb0ffb0ef2dfea89` (không đổi vì module CSS hash không đổi; catalog JS mới đã được serve đúng md5 bên dưới, xác nhận từ container build).
- **10/10 module `main.js` served == local md5:** catalog **`a98c19ea3a5451b2a19b956fe0a2ff3c`**, org-structure `2e8f4cdace7575f6333df7fa12a09291`, employee `502a09401a9d4cbe28a185f8a69c4178`, form `855516d0e43666238a28d2278c158bb6`, workflow `3f084fe510add935bc119bddc07fdca9`, attendance `5c4b015912e5ca21e1a233bc643b2792`, document-template `b0177705d846f800b70c28b04f804c18`, in-app-notification `ed4da4bbfd2ac6aa8ceb4619869b8fb0`, office-webapp `5058b87b29168e6256408a9c5faa5f50`, inventory **`a24c7320d87bd2f2389b4a4dc727f75f`**.
- Cache BUG-789 intact: `/index.html` `Cache-Control: no-cache`; root hashed `styles-7HG2JV2N.css` `public, max-age=31536000, immutable`; `/modules/*/main.js` & `/modules/*/styles.css` `no-cache`. Ghi chú như 0.3: `npm run web:build` local quét thêm `.tmp` nên md5 `index.html` local khác Docker; artifact QA dùng bundle served từ `openerp-web` (đã verify 10/10 module served==local).

### 6.5. Smoke thật Playwright/Chromium trên bundle served (không claim QA Pass)

- **Bug smoke mới (`.tmp/s13-followup5b-dev/smoke.mjs`):** **35/35 Pass, 0 fail** — BUG-803 (bare, slash, no-memory, memory ALL, history delta +1, single scoped overview, Back account, console clean), BUG-804 (oversized 3076 B ignored + rewrite clean, evil/unknown fields rewrite clean, corrupt/v2/unsafe fallback ALL, console clean), BUG-805 (6 unique IDs + navigate QA4-W2), BUG-807 (root hydrate requests replace no push, F5, deeplink approvals, kiosk no write, after-kiosk approvals replace), BUG-808 (edits URL/memory, default `/catalog` hydrate replace no push, `/all/...` hydrate replace no push, deeplink ACTIVE/multi wins), BUG-806 UI relation filter 200 + request có `relation_type=HIERARCHY`; 0 `console.error`/`pageerror`/500.
- **API `BUG-806` trực tiếp trên backend served (`.tmp/s13-followup5b-dev/api806.mjs`):** **7/7 Pass** (4 enum 200, status+relation 200, invalid 400 envelope đúng field/code/params/timestamp/no localized text, invalid+status 400). Lưu ý: process Node thoát có assertion libuv Windows sau khi in `SUMMARY 7 0`; kết quả request/assertions đều Pass và được xác nhận lại bằng test tích hợp Maven.
- **Regression read-only (`.tmp/s13-followup5b-dev/regression-noevidence.mjs`, không ghi evidence):** **23/23 Pass** — cache BUG-789, login UI, BUG-791 technical copy 0 hit, follow-up 4 page-header/filter/form, footer 911×433, rail 840×700, map Esri/Photon, drawer tab không reload list, console clean (known baseline 404 `/api/v1/employee/me` được phân loại).
- **Mobile-dyad read-only:** **10/10 Pass** — mobile 390×844 offcanvas menu, touch target ≥40px, home/receipts context A overflow 0, create drawer prefill A/footer visible, console clean.
- **Screens-v1 read-only:** **3/3 Pass** — period-locks/audit context A chip không lọc/không push, console clean.
- **Không ghi đè evidence cũ:** mọi script smoke đặt trong `.tmp`, dùng bản `noevidence` (no-op `shot`/`saveData`), không chạy `saveData` vào `08_testing/evidence/`.
- **Limitations/honest notes:** (1) không chạy lại toàn bộ `p0-main` tạo/ghi sổ chứng từ để tránh thêm chứng từ vào fixture QA; P0 context/deep-link/scan/quick-action/regression được phủ bằng các smoke trên + screens/mobile/regression; QA E2E đầy đủ quyết định ở 8.11. (2) Không test `mpy/mpm` period fixture/catalog system scope (giữ nguyên limitation follow-up 5 như TR 8.10). (3) Log test catalog có 1 dòng cảnh báo tenant-scope ngoài JTA lúc boot harness, test vẫn Pass 4/4. (4) Không claim QA Pass/Done; không cập nhật TR/TP/evidence.

### 6.6. Việc QA cần retest (TR-S13-001 8.10 → 8.11 §30)

1. Retest `BUG-803..808` trên bundle served hiện tại (`openerp-web` + `openerp-backend`): bare `/apps/inventory` + `/apps/inventory/` với memory A/no-memory/ALL; API + UI catalog `relation_type` 4 enum + invalid + status; storage oversized 3076 B/evil rewrite/corrupt/v2/unsafe; scan ALL 6 row ID unique + navigate; attendance root tab memory replace + F5 + deep link + kiosk/after-kiosk; catalog default/`all` hydrate replace + edits/deep link + relation filter reload.
2. Ghi evidence mới cho 8.11 (không sửa/xóa evidence 8.10), cập nhật **một TR canonical** `TR-S13-001` 8.10 → 8.11 (§30), giữ §29 lịch sử; cập nhật TP nếu thêm case.
3. Chạy lại regression đầy đủ follow-up 5 (`p0-main`, `screens-v1`, `forbidden-branch`, `smart-defaults-continue`, `mobile-dyad`, `p1-quickwins`, `regression`) và backend suite PG/Redis thật (`mvn -f plugins/pom.xml -pl catalog test`); kiểm cache BUG-789, i18n, 0 `console.error` mới (trừ known baseline nếu còn).
4. Chỉ QA đánh Verified/Pass và cập nhật `BUG-803..808` Done; PM mới mở gate `REV-S13-011`/commit/push/PR #176 khi QA Pass và 0 Critical/High mở. Dev đã dừng ở `Fixed — chờ QA retest`.
