# [HANDOFF-S13-REWORK5-FIX1-BE] Developer — Gói B backend document-template fix `BUG-778` (`GET /api/v1/doctpl/mail-channels` 500) Rework 5 FIX1 Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | `HANDOFF-S13-REWORK5-FIX1-BE` / Sprint 13 — Rework 5 FIX1 (2026-12-19) — Gói B backend document-template (`BUG-778`) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (Developer lập) / **In Review — bàn giao PM + chờ QA retest (`TR-S13-001` 8.1)** — KHÔNG phải QA Pass/Done/Verified/Approved |
| Người giao / nhận | `sdlc-pm` (work order [00_HANDOFF-S13-REWORK5-FIX1.md](./00_HANDOFF-S13-REWORK5-FIX1.md) 0.1 §1 Gói B) / `sdlc-pm` (gate, điều phối) + `sdlc-qa` (retest `R5-F06` sau khi PM giao lại) |
| Input đã đọc (bản hiện hành) | [00_HANDOFF-S13-REWORK5-FIX1.md](./00_HANDOFF-S13-REWORK5-FIX1.md) 0.1 **Issued** · [BUG-778](./BUG-778_doctpl_mail_channels_500_settings.md) 0.1 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.0 §18** · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 5.0 · [TASK-779](./TASK-779_dev_backend_rework5.md) · `DoctplMailChannelsEntity.java` + `DocumentTemplateTypedQueries.java` + `SettingsService.java` + `DocumentTemplateResource.java` · migration `V12.7.0__document_template_module_schema.sql` · `AGENTS.md` + `.agents/rules/{agent_developer,api_standards,documentation_standards}.md` |
| Baseline trước thi công | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 **chưa commit**; 4 container healthy: `openerp-web` (`c3c5e01ad649f24163c90159f23b5622dad4b19515c746f3954cb26a1fc23606`), `openerp-backend` (`dc173e5452be7aec1c65aa06c9460d3a46b0e4b3356e6d613cff36c86fdbfcac`, Flyway `V12.13.0`), `openerp-postgres-primary` (`32cec72a0ad17d1371b0d4dbda0c73f55aead487745a599c3aa3dc00fd983019`), `openerp-redis` (`16dfcf31d94a75c94ce659eaad815bdb59d62c642e444d2bfe4140a87a91996f`); tenant QA local `qa-s22-demo`; không reset/xoá DB/Redis/volume |
| Write scope đã dùng | `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/entity/DoctplMailChannelsEntity.java`; cập nhật [BUG-778](./BUG-778_doctpl_mail_channels_500_settings.md); tạo file này; cập nhật **chỉ** dòng Gói B trong §5 [00_HANDOFF-S13-REWORK5-FIX1.md](./00_HANDOFF-S13-REWORK5-FIX1.md) |
| Xác nhận bất biến | Không `git commit`/`git push`; không sửa frontend, `src/backend/**`, migration/DB schema, i18n, guide/rules/reading guide, `TR`/`TP`/evidence, bug khác, `TASK-779`; không thêm cột/bảng, không migration mới, không DDL runtime; không restart/chạm `openerp-web`/`openerp-postgres-primary`/`openerp-redis`; không in/log secret/token/password |

## 1. Tóm tắt kết quả Gói B

- Sửa **tận gốc `BUG-778`**: xóa field `and` khỏi `DoctplMailChannelsEntity` (cùng `@Column(name = "and")`, `getAnd()/setAnd()`, phần tử `"and"` trong `@RegisterEntity.fields`) — bảng `plg_doctpl_mail_channels` không có cột `and` nên Hibernate sinh SQL `select dmce1_0.id,dmce1_0.and,...` gây `SQLGrammarException` → HTTP 500.
- Thay đổi **chỉ 1 file source** (1 insertion / 6 deletions), không thêm cột DB, không migration, không đổi API/DTO/`ResponseKey`/permission/route/i18n/frontend.
- Build plugin `document-template` + backend EXIT 0; test hiện có của module document-template **8 tests / 0 failures / 0 errors / 0 skipped**; rebuild/restart **chỉ** `openerp-backend` healthy, Flyway giữ `V12.13.0`; gọi thật `GET /api/v1/doctpl/mail-channels` trả **HTTP 200** khuôn mẫu List `success/code/message/params/data.items` (`code=DOCTPL_MAIL_CHANNEL_LIST_SUCCESS`, `items=[]`), không token `401 UNAUTHORIZED`; log backend sau restart **0 `SQLGrammarException` / 0 `Unhandled exception`**.
- Trạng thái bug: `BUG-778` → **`Fixed — chờ QA retest`** (không Done/Verified/Closed).

## 2. File đã sửa / tạo (Gói B so với baseline working tree Rework 5)

| Loại | Đường dẫn (repo-relative) | Thay đổi |
| :--- | :--- | :--- |
| Main sửa | `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/entity/DoctplMailChannelsEntity.java` | Bỏ `"and"` khỏi `@RegisterEntity.fields`; bỏ `@Column(name = "and") private String and;`; bỏ `getAnd()/setAnd()`; giữ nguyên 25 cột còn lại + `publicFields` + metadata registry |
| Docs | `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-778_doctpl_mail_channels_500_settings.md` | Header `Fixed — chờ QA retest` + input FIX1; thêm §7 Triển khai Developer + §8 Lịch sử / retest |
| Docs | `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK5-FIX1-BE.md` (file này) | Handoff Gói B 0.1 |
| Docs | `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK5-FIX1.md` | Chỉ §5 dòng Gói B: `Accepted` + kết quả |

Không tạo file mới trong `plugins/document-template/src/**`; không sửa `pom.xml`, i18n, migration, DTO/resource/service/typed query, frontend/Core/shared. Log/script kiểm chứng đặt tại `.tmp/s13-rework5-fix1-be-*` (không commit, không chứa token/password).

## 3. Nguyên nhân gốc & bản sửa

- **Nguyên nhân gốc:** `DoctplMailChannelsEntity` khai báo 26 cột mapping nhưng bảng `plg_doctpl_mail_channels` (Flyway `V12.7.0__document_template_module_schema.sql` dòng 377–412) chỉ có 25 cột (không có `and`). `@RegisterEntity.fields` cũng chứa `"and"`. Khi `GET /api/v1/doctpl/mail-channels` chạy `doctpl.channel.list` (`SettingsService.mailChannels()` → `pagedList(DoctplMailChannelsEntity.class, CHANNEL_COLS, ...)`, `CHANNEL_COLS` không có `and`), Hibernate vẫn select toàn bộ mapped field của entity → SQL `select dmce1_0.id,dmce1_0.and,... from plg_doctpl_mail_channels` → PostgreSQL lỗi cú pháp cột `and` → `SQLGrammarException` bị `GlobalExceptionMapper` bắt → HTTP 500. Log backend trước khi sửa (không in secret): `2026-12-19 10:25:48,081` và `11:44:57,458` `Unhandled exception caught by GlobalExceptionMapper: org.hibernate.exception.SQLGrammarException: JDBC exception executing SQL [select dmce1_0.id,dmce1_0.and,...]`.
- **Rà soát liên quan:** `grep` toàn `plugins/document-template` cho `"and"` / `getAnd` / `setAnd` không còn tham chiếu field `and` ngoài entity; `CHANNEL_COLS` và `FieldSpec` của `doctpl.channel.get/insert/update` chỉ dùng 25 cột hợp lệ. So khớp tự động `@Column(name=...)` của entity với cột bảng `plg_doctpl_mail_channels`: **0 cột entity không có trong bảng**; `fields` không còn `"and"`.
- **Bản sửa:** xóa `"and"` khỏi `@RegisterEntity.fields`, xóa `@Column(name = "and") private String and;` và `getAnd()/setAnd()`. Không thêm/migration cột DB; không đụng bảng hay dữ liệu.

## 4. Kiểm chứng bắt buộc — kết quả thật (2026-12-19)

| # | Lệnh / bước (môi trường) | Kết quả thật | Log |
| :---: | :--- | :--- | :--- |
| 1 | `mvn -f plugins/pom.xml -pl document-template -am -DskipTests package` (repo root) | **EXIT 0 — BUILD SUCCESS** (reactor 1:41 min; `plugin-document-template-1.0.0-lib.jar` build OK) | `.tmp/s13-rework5-fix1-be-plugin-build.log` |
| 2 | `mvn -f plugins/pom.xml -pl document-template test` (test resources trỏ PostgreSQL thật `openerp_test_s21pc`, không H2/mock; 2 test class hiện có duy nhất của module — unit test formatter/expression, không chạm DB) | **EXIT 0 — BUILD SUCCESS: Tests run: 8, Failures: 0, Errors: 0, Skipped: 0** (`FormatterServiceTest` 4, `TemplateExpressionsTest` 4). Không có sẵn test mail-channel/DB integration trong module | `.tmp/s13-rework5-fix1-be-entity-test.log` |
| 3 | `mvn -f plugins/pom.xml -pl document-template -am -DskipTests install` (cần để backend lấy jar plugin mới) + `mvn -f src/backend/pom.xml -DskipTests package` | **EXIT 0 — BUILD SUCCESS** cả hai (install 41s; backend package 1:48 min) | `.tmp/s13-rework5-fix1-be-plugin-install.log`, `.tmp/s13-rework5-fix1-be-backend-build.log` |
| 4a | `docker compose build backend` (chỉ build image `openerp/openerp-backend:sme-local`; log trong container xác nhận `mvn -B -f plugins/pom.xml -DskipTests install` + `src/backend` package BUILD SUCCESS 2 lần) | **EXIT 0**; image mới `sha256:3b934576cb710cb7883f34e9426e827a9885efd605a84affde8dd4a142f20529` | `.tmp/s13-rework5-fix1-be-docker-build.log` |
| 4b | `docker compose up -d backend` | **EXIT 0** — chỉ `openerp-backend` Recreate/Started (id mới `0bd13950b4135dc6d8a76e4d9989c931423d034e8fdd66db84bad4efa483f913`); `openerp-web`/`openerp-postgres-primary`/`openerp-redis` **Running** không recreate/giữ nguyên id | `.tmp/s13-rework5-fix1-be-docker-up.log` |
| 4c | Smoke HTTP sau rebuild | `GET http://localhost:8088/q/health/ready` = **HTTP 200 `UP`** (Database read/default UP, Redis PONG); `openerp-backend` **healthy** (`started=2026-12-19T13:10:32Z`); Flyway mới nhất vẫn **`12.13.0` (rank 80, success `t`)** — không migration mới | `.tmp/s13-rework5-fix1-be-deploy-check.log`, `.tmp/s13-rework5-fix1-be-health-ready.json` |
| 4d | Trạng thái container sau rebuild (2026-12-19 20:10:59 +07) | `openerp-backend` id `0bd13950b413…` healthy; `openerp-web` `c3c5e01ad649…` healthy (không đổi); `openerp-postgres-primary` `32cec72a0ad1…` healthy (không đổi); `openerp-redis` `16dfcf31d94a…` healthy (không đổi) | `docker inspect` trong `.tmp/s13-rework5-fix1-be-deploy-check.log` |
| 5 | Gọi thật `GET http://localhost:8088/api/v1/doctpl/mail-channels` bằng token `qa-admin@example.com` (đọc từ `.tmp/qa-s22-r3-creds.json`, không in password/token; login `200 AUTH_LOGIN_SUCCESS`, `tokenPresent=true`) | **HTTP 200**, khuôn mẫu List `{success: true, code: "DOCTPL_MAIL_CHANNEL_LIST_SUCCESS", message, params, data: {items: []}}` — `itemsCount=0` (bảng tenant rỗng), **không 500**; không token = **HTTP 401 `UNAUTHORIZED` `success:false`**; log backend sau restart/smoke **0 `SQLGrammarException`, 0 `Unhandled exception`** | `.tmp/s13-rework5-fix1-be-smoke-mail-channels.log`/`.json`, `.tmp/s13-rework5-fix1-be-backend-logs-after-smoke.log` |
| 6 | Static self-check | `git diff --stat` chỉ 1 file source (1 insertion / 6 deletions); entity residual `"and"`/`getAnd`/`setAnd`/`name = "and"` = **NONE**; migration không có file mới/đổi bởi Gói B (`V12.13.0` untracked của Rework 5 giữ nguyên); HEAD vẫn `486e18f5` nhánh `feat/sprint-13-rework4-inventory` | `.tmp/s13-rework5-fix1-be-static.log` |
| 7 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` (sau cập nhật docs trong scope) | **EXIT 0 — 0 lỗi** | `.tmp/s13-rework5-fix1-be-check-docs.log` |

**MD5 artifact build local (2026-12-19):** `DoctplMailChannelsEntity.java` = `88ac6f95b3470b302ab7912104a71fb0`; `plugins/document-template/target/plugin-document-template-1.0.0-lib.jar` = `e548082384b6ae914c0b64331a68a2c6`; `src/backend/target/quarkus-app/quarkus-run.jar` = `9dcd103f416b874f6f31f6528f585686`. **Image Docker** = `sha256:3b934576cb710cb7883f34e9426e827a9885efd605a84affde8dd4a142f20529` (trên).

## 5. Giới hạn, chưa kiểm chứng, quyết định local & rủi ro

1. **Chưa retest browser/UI:** Gói B không sửa frontend và không chạy Playwright/QA full-flow; `BUG-778` retest desktop + mobile `/settings/apps/document-template/settings` (0 `console.error`, 0 response 500, các bảng doctpl khác giữ Pass) thuộc QA khi cập nhật `TR-S13-001` 8.1. API `/api/v1/doctpl/mail-channels` đã trả 200 nên nguồn `console.error` 500 kỳ vọng hết.
2. **Không gọi thử `POST`/`PUT /api/v1/doctpl/mail-channels`** để không ghi thêm dữ liệu vào DB `openerp` (tenant QA local giữ nguyên, không xoá fixture QA5); đã rà `doctpl.channel.insert/update` `FieldSpec` + `CHANNEL_COLS` không tham chiếu `and` và đối chiếu 25 cột khớp migration `V12.7.0`.
3. **Test tự động:** module document-template không có sẵn test tích hợp mail-channel/PostgreSQL; đã chạy 8 unit test hiện có (không chạm DB, cấu hình trỏ PG thật không H2/mock) + kiểm chứng API live thật trên backend container sau rebuild. Không thêm test mới trong phạm vi Gói B để giữ thay đổi tối thiểu.
4. **Không sửa tài liệu thiết kế/BA/TR/TP:** không có thay đổi contract API/DTO/permission; migration giữ `V12.13.0` (80 migration), không sửa schema/DB. Ghi chú FIX1 được đặt trong `BUG-778` (theo write scope) và work order §5 dòng Gói B; không sửa `TASK-779` vì ngoài write scope Gói B (đang `In Review`).
5. **Docker build lâu (~5 phút) do layer Maven bị invalidate bởi source thay đổi**; chỉ `openerp-backend` được recreate, các container `openerp-web`/`openerp-postgres-primary`/`openerp-redis` giữ nguyên id, không reset/xoá volume/DB.
6. **Secret hygiene:** không ghi password/token/JWT/hash/secret vào docs/log/handoff; script smoke đọc credential từ `.tmp/qa-s22-r3-creds.json` và chỉ in email/status/code/số item/tên field (không in token/password); log mới đặt `.tmp/s13-rework5-fix1-be-*` (không commit).

## 6. Việc tiếp theo

1. **PM:** đối soát handoff này + diff 1 file source + log `.tmp/s13-rework5-fix1-be-*.log`; cập nhật trạng thái Gói B trong work order §5 (đã đánh dấu `Accepted`) và giao `sdlc-qa` retest.
2. **QA (`TR-S13-001` 8.1 canonical):** retest `BUG-778`/flow `R5-F06` desktop + mobile `/settings/apps/document-template/settings`: `GET /api/v1/doctpl/mail-channels` trả 200 (khuôn mẫu List, `items` rỗng hoặc có dữ liệu), 0 `console.error`, 0 response 500; hồi quy các bảng doctpl templates/outputs/emails/batch-jobs (footer/pagination) và AC-12(b)/AC-06(e); xác nhận `openerp-backend` image `sha256:3b934576…` healthy, Flyway `V12.13.0`; cập nhật cùng TR canonical (giữ lịch sử 8.0 Fail), tạo evidence mới `rework5-fix1-2026-12-19/`.
3. **Không tự ký:** `sdlc-developer` không đánh Done/Verified/Closed; khách hàng/reviewer độc lập **Pending**; giữ working tree cho PM review, **không commit/push** cho tới khi có chỉ thị rõ ràng.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Người lập | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-developer` | Lập handoff Gói B FIX1: sửa tận gốc `BUG-778` (bỏ field/getter/setter `and` + `@RegisterEntity.fields` khỏi `DoctplMailChannelsEntity`); build plugin/backend EXIT 0; test document-template 8/0/0/0; rebuild/restart chỉ `openerp-backend` healthy, Flyway `V12.13.0`; `GET /api/v1/doctpl/mail-channels` HTTP 200 `DOCTPL_MAIL_CHANNEL_LIST_SUCCESS`, 401 không token, log 0 `SQLGrammarException`; file đổi, giới hạn, việc tiếp theo; **không commit/push** | Draft — In Review (chờ PM gate + QA retest `TR-S13-001` 8.1; không phải QA Pass/Done) |
