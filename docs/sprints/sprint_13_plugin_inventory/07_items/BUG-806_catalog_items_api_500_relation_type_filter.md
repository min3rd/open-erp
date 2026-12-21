# [BUG-806] API danh sách item catalog trả 500 khi lọc `relation_type` (mọi giá trị enum) — bộ lọc quan hệ không dùng được

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-806 / Bug backend — catalog module (`GET /api/v1/catalog/types/{code}/items?relation_type=...`) / Sprint 13 — follow-up 5 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (owner `sdlc-developer` — catalog backend; QA phát hiện TR 8.10; sửa xong 2026-12-22; test PG/Redis thật Pass; QA retest TR 8.11 §30 ngày 2026-12-22 — Pass thật) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP5-QA 0.3, P1-A catalog relation filter); đề nghị `sdlc-developer` sửa `CatalogPanacheExecutor.bind` (catalog repository) |
| AC / flow / mức | `AC-S13-006-07` P1-A catalog: `relation` filter URL-first + nhớ an toàn, `S-F87-13`; CATALOG relation filter hiện có trong UI (`#catalog-admin-filter-relation`) và được follow-up 5 ghi nhớ/khôi phục từ URL → khi áp dụng sẽ gọi API lỗi · **High** (lọc theo quan hệ luôn 500 `INTERNAL_SERVER_ERROR`, danh sách không tải được; người dùng chỉ có workaround bỏ bộ lọc quan hệ) |
| Cập nhật / input version | 2026-12-22 / [TR-S13-001 8.11 §30](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) · DES-UI-S13-005 §5.3 |
| depends_on / blocks / parent | parent: [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md); liên quan `TASK-798` (P1-A catalog); không thấy diff backend trong follow-up 5 (ghi nhận là lỗi phát hiện trên baseline 8.10, có thể pre-existing) |

## 1. Hiện tượng (đo thật, admin, tenant T1)

- Gọi trực tiếp API:
  - `GET /api/v1/catalog/types/COMMUNE/items?page=0&size=10` → **200** `CATALOG_ITEM_FETCH_SUCCESS`.
  - `GET /api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY&page=0&size=10` → **500** `INTERNAL_SERVER_ERROR`.
  - Tương tự 500 với `relation_type=CLASSIFICATION`, `ALLOCATION`, `CUSTOM`; `?status=INACTIVE` đơn lẻ → 200; `?status=ACTIVE&relation_type=HIERARCHY` → 500.
- UI (`/settings/apps/catalog/...`): chọn type `COMMUNE`, đổi bộ lọc quan hệ (`#catalog-admin-filter-relation` = `HIERARCHY`) → trình duyệt gọi `/api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY&status=INACTIVE&page=0&size=100` → 3 request 500 trong luồng, console có `Failed to load resource: 500`, danh sách item lỗi.
- Backend log (`openerp-backend`, `GlobalExceptionMapper`):
  `org.hibernate.query.QueryArgumentException: Argument [HIERARCHY] of type [java.lang.String] did not match parameter type [com.vn9melody.openerp.plugins.catalog.api.CatalogRelationType (n/a)]`
  tại `CatalogPanacheExecutor.bind(CatalogPanacheExecutor.java:357)` ← `selectEntities(:338)` ← `merged(:256)` ← `CatalogGateway.adminPage(:476–477)` ← `CatalogItemService.page(:72)` ← `CatalogTypeResource.listItems(CatalogTypeResource.java:201)`.
- Đối chứng đạt: lưu `relation_type` vào memory/URL của catalog hoạt động (`catalog.user_edits_url_and_memory` Pass) — lỗi nằm ở API backend khi thực thi bộ lọc.

## 2. Kết quả mong đợi

- `GET /api/v1/catalog/types/{code}/items?relation_type=<enum hợp lệ>` trả 200 theo đúng 4 khuôn mẫu API (hoặc 400 validation nếu giá trị không hợp lệ) — không 500.
- Bộ lọc quan hệ trên UI catalog tải được danh sách; các giá trị `HIERARCHY`/`CLASSIFICATION`/`ALLOCATION`/`CUSTOM` hoạt động; giữ nguyên URL/memory `relation_type` của follow-up 5.

## 3. Bước tái hiện & evidence

1. (Admin token) `GET /api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY&page=0&size=10` → 500 `INTERNAL_SERVER_ERROR`.
2. Lặp với `CLASSIFICATION/ALLOCATION/CUSTOM` → 500; bỏ tham số → 200.
3. UI: `/settings/apps/catalog/all/-/100/1/-/list` → chọn type COMMUNE → chọn relation filter → network có request 500; panel item lỗi.

- Evidence: `08_testing/evidence/followup5-2026-12-21/data/p1-quickwins.json` — check `catalog.console_clean` (`catalogConsole.net500Count: 3`, `net500Sample` URL `/api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY&status=INACTIVE&page=0&size=100`), `catalog.user_edits_url_and_memory`, `catalog.deeplink_wins_url_first_updates_memory`; ảnh `f07-p1-quickwins/1440x1000/04-catalog-filters-tree-memory.png`; log backend (trích ở §1, thời điểm 2026-12-21 17:55 UTC).

## 4. Phân tích kỹ thuật gợi ý (QA đọc log/code, không sửa)

- `CatalogPanacheExecutor.bind` truyền tham số `relation_type` dạng `String` (`"HIERARCHY"`) vào tham số HQL/JPQL kiểu enum `CatalogRelationType` → Hibernate `QueryArgumentException`.
- Đề xuất: parse `relation_type` sang `CatalogRelationType` (hoặc dùng `enum` parameter/cast DB) và trả 400 `catalog` validation code nếu chuỗi không thuộc enum; thêm test backend PostgreSQL/Redis thật cho 4 giá trị relation + giá trị sai.

## 5. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA follow-up 5 (P1-A catalog) phát hiện API items 500 với mọi `relation_type`; log stack `CatalogPanacheExecutor.bind`; evidence JSON + log |
| 0.2 | 2026-12-22 | `sdlc-developer` | **Fixed — chờ QA retest** | Parse `relation_type` sang enum trước khi query; 4 enum 200, sai 400 chuẩn; test tích hợp PG/Redis thật 4/4 Pass; deploy backend + smoke API/UI Pass; chờ QA retest TR 8.11 |
| 0.3 | 2026-12-22 | `sdlc-qa` | **Verified — Done** | QA retest TR 8.11 §30 trên bundle served 5B + tự chạy lại backend test PG/Redis thật: API `relation_type` 4 enum 200 + status/paging; invalid 400 đúng 4 khuôn mẫu không 500/không tiếng Việt; UI relation filter 200, 0 network 500, 0 console; backend `mvn -f plugins/pom.xml -pl catalog test` 4/4 Pass; 21/21 check Pass |

## 6. Fix Dev (2026-12-22) — Fixed, chờ QA retest

- **Nguyên nhân:** `relation_type` được truyền thẳng dạng `String` vào tham số HQL/JPQL kiểu enum `CatalogRelationType` trong `CatalogTypedQueries.itemsMerged/itemsExport` (qua gateway), gây Hibernate `QueryArgumentException` → 500 `INTERNAL_SERVER_ERROR`; nhánh export cũng tương tự.
- **Sửa:** validate/parse `relation_type` sang `CatalogRelationType` bằng `CatalogSupport.parseEnum(...)` tại `CatalogItemService.page` và `CatalogImportExportService.export` trước khi gọi gateway/query; giá trị sai trả 400 `VALIDATION_FAILED` (errors field `relation_type`, code `VALIDATION_INVALID`, params.field, timestamp; không hardcode tiếng Việt); `CatalogTypedQueries.itemsMerged/itemsExport` dùng `asRelationType(params.get("relation_type"))` cho tham số enum.
- **File:** `plugins/catalog/src/main/java/com/vn9melody/openerp/plugins/catalog/service/CatalogItemService.java`, `.../service/CatalogImportExportService.java`, `.../gateway/CatalogTypedQueries.java`; test: `plugins/catalog/src/test/java/com/vn9melody/openerp/plugins/catalog/CatalogRelationFilterIntegrationTest.java`, `CatalogTestEnv.java`, `CatalogTestDb.java`, `CatalogTestTenantFilter.java`; `plugins/catalog/src/test/resources/application.properties`; `plugins/catalog/pom.xml` (test-scope Flyway deps để migrate DB test thật từ migration hiện có).
- **Test PG/Redis thật:** `mvn -f plugins/pom.xml -pl catalog test` → **BUILD SUCCESS**, `Tests run: 4, Failures: 0, Errors: 0` (`CatalogRelationFilterIntegrationTest` 1 test + `CatalogCrossPluginManifestTest` 3 test); DB PostgreSQL thật `openerp_test_s13_5b_catalog` được tạo lại và migrate bằng Flyway migrations hiện có của backend, Redis thật DB 1; không H2/mock. Test chứng minh 4 giá trị `HIERARCHY/CLASSIFICATION/ALLOCATION/CUSTOM` trả 200 đúng item/page/size/total; kết hợp `status=ACTIVE/INACTIVE`; phân trang `size=1`; giá trị sai (kể cả kèm status) trả 400 đúng envelope.
- **Deploy + kiểm chứng Dev (không phải QA Pass):** rebuild/redeploy `openerp-backend` giữ nguyên postgres/redis/volume; API served 7/7 check Pass (4 enum 200, status+relation 200, invalid 400 đúng envelope/no localized text, invalid+status 400); UI catalog chọn relation `HIERARCHY` gọi `GET /api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY&status=INACTIVE&page=0&size=100` → 200, 0 response 500/console.error. Chi tiết: `00_HANDOFF-S13-FOLLOWUP5B-DEV.md` 0.2 §6.

## 7. QA retest (TR-S13-001 8.11 §30 — 2026-12-22) — Verified — Done

- **Kết quả:** **Pass 21/21** — `data/bug-806.json`; backend `data/backend-test-catalog.txt` + `data/backend-test-catalog.json` (EXIT 0, BUILD SUCCESS, Tests run 4 / Failures 0 / Errors 0 / Skipped 0; `CatalogRelationFilterIntegrationTest` 1 — 73.15 s, `CatalogCrossPluginManifestTest` 3 — 0.152 s; PostgreSQL thật DB riêng `openerp_test_s13_5b_catalog` + Redis thật DB 1, không H2/mock); ảnh Hình 30-41..30-42 (`f02-bug806-catalog-relation/1440x1000/01-catalog-job-relation-allocation-deeplink.png`, `1366x768/02-catalog-commune-relation-hierarchy-tree-1366x768.png`).
- **Đo thực API:** `HIERARCHY`/`CLASSIFICATION`/`ALLOCATION`/`CUSTOM` → 200 `CATALOG_ITEM_FETCH_SUCCESS` envelope paginated; `status=ACTIVE`/`INACTIVE` + relation → 200; paging `page=0/1&size=5` → 200; không relation (control) → 200; nhánh dữ liệu `QA-S22-TYPE` có 1 item `QA-S22-ITEM-01`; `NOT_A_RELATION` → **400** `VALIDATION_FAILED` (`errors:[{field:"relation_type",code:"VALIDATION_INVALID",params:{field:"relation_type"}}]`, `timestamp`, không chuỗi tiếng Việt); `BOGUS&status=ACTIVE` → 400 tương tự; **0 lần 500**. Quan sát: `relation_type=hierarchy` lowercase được `CatalogSupport.parseEnum` trim/upper-case → 200 (chỉ giá trị ngoài enum mới 400). Backend test QA tự chạy lại xác nhận seeded PG: HIERARCHY total 2 (`HA-*`,`HI-*`), ACTIVE 1 (`HA-*`), INACTIVE 1 (`HI-*`), `relation_type=HIERARCHY&status=ACTIVE&size=1` → 1 item/total_pages 1, invalid → 400 không text bản địa.
- **Đo thực UI:** catalog COMMUNE relation options `["HIERARCHY"]` khớp `allowed_relations`; request `types/COMMUNE/items?relation_type=HIERARCHY&status=INACTIVE&page=0&size=100` → 200, **0 network 500**, 0 app console.error; URL + memory giữ `status=INACTIVE&relation_type=HIERARCHY&view=tree`; F5 giữ; JOB options `["CLASSIFICATION","ALLOCATION"]`, deep link `relation_type=ALLOCATION&status=ACTIVE` áp dụng, request 200.
