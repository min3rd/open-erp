# [BUG-778] `/settings/apps/document-template/settings` gọi `/api/v1/doctpl/mail-channels` trả 500 + `console.error`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-778 / Bug API/UI document-template settings (pre-existing, phát hiện trong phạm vi AC-12) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F06`) / `sdlc-developer` (backend `DoctplMailChannelsEntity` — đã sửa 2026-12-19, chờ QA retest) |
| AC / flow / mức | AC-S13-005-12(b) `0 console.error`, AC-S13-005-06(e) · flow `R5-F06` (s13) · **Medium** (pre-existing) |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) 0.1 Gói B · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080, `openerp-backend` :8088; tenant `qa-s22-demo`; admin desktop 1440×1000. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-12(b) (0 `console.error`) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Mở màn `/settings/apps/document-template/settings` bằng tenant admin: frontend gọi `GET /api/v1/doctpl/mail-channels` (danh sách mail channel cho tab Cài đặt) và nhận HTTP 500, sinh `console.error` `Failed to load resource: ... 500` + `badResponses=["500 /api/v1/doctpl/mail-channels"]`. Lỗi nằm ngoài diff Rework 5 (settings component chỉ đổi layout bảng/footer/pagination theo TASK-783; lời gọi `doctpl.service.ts` `mail-channels` không đổi) nhưng là console.error trong phạm vi kiểm AC-06/AC-12.

## 2. Kỳ vọng (Expected)

- Mở `/settings/apps/document-template/settings` (desktop + mobile): các API cần cho màn (kể cả `/api/v1/doctpl/mail-channels`) trả 200/4xx nghiệp vụ có kiểm soát (không 500), 0 `console.error` do app; sidebar settings/topbar vẫn hiển thị, không có banner lỗi thô.
- Nếu tab mail channel không cần tải ở tab mặc định thì chỉ gọi khi mở tab tương ứng và xử lý lỗi i18n gọn.

## 3. Thực tế (Actual)

`R5-F06` s13 desktop (`/settings/apps/document-template/settings`, admin): `console=[{"text":"Failed to load resource: the server responded with a status of 500 (Internal Server Error)","url":"/api/v1/doctpl/mail-channels","line":0}]`; `bad=["500 /api/v1/doctpl/mail-channels"]`; nội dung màn vẫn hiển thị shell settings (`ERP | OPEN-ERP | ...`). Các màn doctpl templates/outputs/emails/batch-jobs khác Pass.

## 4. Bước tái hiện

1. Đăng nhập tenant admin desktop 1440×1000, mở DevTools Network/Console.
2. Mở `/settings/apps/document-template/settings`.
3. Quan sát request `GET /api/v1/doctpl/mail-channels` → HTTP 500; console có lỗi 500 tương ứng.
4. Kiểm tra log backend `openerp-backend` quanh thời điểm gọi để xác định exception (không thực hiện thay đổi dữ liệu).

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F06` s13 (`console`, `bad`).
- [`12-doctpl-settings.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/12-doctpl-settings.png) — R5-F06/desktop/1440×1000 — màn document-template settings phát sinh lỗi 500 mail-channels.

![BUG-778 — R5-F06/desktop/1440×1000 — document-template settings gọi /api/v1/doctpl/mail-channels trả 500](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/12-doctpl-settings.png)

Hình — BUG-778 — R5-F06/desktop/1440×1000 — màn doctpl settings gây `console.error` 500 từ `/api/v1/doctpl/mail-channels`.

## 6. Đề xuất xử lý & tiêu chí retest

- Điều tra exception backend của `GET /api/v1/doctpl/mail-channels` (tenant context/RLS/query/validation) và sửa nguyên nhân; frontend thêm xử lý lỗi có i18n và chỉ gọi khi cần.
- Retest desktop + mobile: `/settings/apps/document-template/settings` nhận 200 (hoặc rỗng hợp lệ), 0 `console.error`, 0 response 500; các bảng doctpl (templates/outputs/emails/batch-jobs) vẫn Pass footer/pagination và 0 lỗi bất biến.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói B, chờ QA retest)

- **Nguyên nhân gốc xác nhận:** `DoctplMailChannelsEntity` (`plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/entity/DoctplMailChannelsEntity.java`) khai báo `@Column(name = "and") private String and;`, getter/setter `getAnd()/setAnd()` và phần tử `"and"` trong `@RegisterEntity.fields`; bảng `plg_doctpl_mail_channels` (Flyway `V12.7.0__document_template_module_schema.sql`) **không có cột `and`** → Hibernate sinh SQL `select dmce1_0.id,dmce1_0.and,... from plg_doctpl_mail_channels` → `SQLGrammarException` → HTTP 500 (log backend trước khi sửa: `2026-12-19 10:25:48` và `11:44:57` `Unhandled exception ... SQLGrammarException: JDBC exception executing SQL [select dmce1_0.id,dmce1_0.and,...]`). Không có code nào khác trong `plugins/document-template` tham chiếu field `and`.
- **Sửa tối thiểu (1 file source):** xóa `@Column(name = "and") private String and;`, `getAnd()/setAnd()` và phần tử `"and"` khỏi `@RegisterEntity.fields` của `DoctplMailChannelsEntity`; giữ nguyên 25 mapper cột còn lại (khớp bảng `plg_doctpl_mail_channels`), `publicFields`, `moduleKey/table/repositorySignature`, `DoctplMailChannelsRepository`, các typed query `doctpl.channel.*` (`CHANNEL_COLS`/`FieldSpec` không tham chiếu `and`), `SettingsService`, DTO/resource/route/permission `doctpl:settings:manage`. Không thêm cột/bảng, không migration, không sửa schema/DB, không đổi API contract/DTO/`ResponseKey`/i18n, không sửa frontend.
- **Kiểm chứng thật (log `.tmp/s13-rework5-fix1-be-*.log`):**
  - `mvn -f plugins/pom.xml -pl document-template -am -DskipTests package`: **EXIT 0 — BUILD SUCCESS** (`.tmp/s13-rework5-fix1-be-plugin-build.log`).
  - `mvn -f plugins/pom.xml -pl document-template test`: **EXIT 0 — BUILD SUCCESS, Tests run: 8, Failures: 0, Errors: 0, Skipped: 0** (`FormatterServiceTest` 4, `TemplateExpressionsTest` 4 — test hiện có duy nhất của module document-template, unit test formatter/expression không chạm DB; module không có sẵn test mail-channel/DB integration; cấu hình test trỏ PostgreSQL thật `openerp_test_s21pc`, không H2/mock) (`.tmp/s13-rework5-fix1-be-entity-test.log`).
  - `mvn -f plugins/pom.xml -pl document-template -am -DskipTests install`: **EXIT 0 — BUILD SUCCESS** (`.tmp/s13-rework5-fix1-be-plugin-install.log`); `mvn -f src/backend/pom.xml -DskipTests package`: **EXIT 0 — BUILD SUCCESS** (`.tmp/s13-rework5-fix1-be-backend-build.log`).
  - Chỉ rebuild/restart `openerp-backend`: `docker compose build backend` **EXIT 0** (image `sha256:3b934576…f20529`); `docker compose up -d backend` **EXIT 0** — chỉ `openerp-backend` recreate (id mới `0bd13950b413…`, healthy); `openerp-web` (`c3c5e01ad649…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm (`.tmp/s13-rework5-fix1-be-docker-build.log`, `.tmp/s13-rework5-fix1-be-docker-up.log`, `.tmp/s13-rework5-fix1-be-deploy-check.log`).
  - Sau deploy: `/q/health/ready` **HTTP 200 `UP`** (DB read/default UP, Redis PONG); Flyway mới nhất vẫn **`12.13.0` (rank 80, success `t`)** — không thêm migration (`.tmp/s13-rework5-fix1-be-deploy-check.log`).
  - Gọi thật `GET http://localhost:8088/api/v1/doctpl/mail-channels` bằng token `qa-admin@example.com` (đọc từ `.tmp/qa-s22-r3-creds.json`, không in password/token; login `AUTH_LOGIN_SUCCESS` 200): **HTTP 200**, khuôn mẫu List `{ success: true, code: "DOCTPL_MAIL_CHANNEL_LIST_SUCCESS", message, params, data: { items: [] } }` — `itemsCount=0` (bảng mail channel tenant rỗng), không 500; gọi không token **HTTP 401 `UNAUTHORIZED`** (`.tmp/s13-rework5-fix1-be-smoke-mail-channels.log`/`.json`). Log backend sau restart/smoke: **0 `SQLGrammarException` / 0 `Unhandled exception`** (`.tmp/s13-rework5-fix1-be-backend-logs-after-smoke.log`).
- **Chưa kiểm chứng / giới hạn:** chưa retest browser desktop/mobile `/settings/apps/document-template/settings` (thuộc QA; không sửa frontend — request `/mail-channels` trước đây 500 nay 200 nên `console.error` 500 kỳ vọng hết); chưa gọi thử `POST`/`PUT /mail-channels` để không ghi thêm dữ liệu vào DB `openerp` (typed query insert/update không tham chiếu `and`, đã rà `CHANNEL_COLS`/`FieldSpec`); module document-template chỉ có 8 unit test hiện có, không có test tích hợp mail-channel trên PostgreSQL/Redis thật (đã bù bằng API live thật).
- **Trạng thái / owner:** `sdlc-developer`; **`Fixed — chờ QA retest`** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-BE.md](./00_HANDOFF-S13-REWORK5-FIX1-BE.md). Không commit/push.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 flow `R5-F06`; `/api/v1/doctpl/mail-channels` trả 500 |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói B: xóa field `and` khỏi `DoctplMailChannelsEntity` (+ getter/setter + `@RegisterEntity.fields`); build plugin/backend EXIT 0; test document-template 8/0/0/0; chỉ rebuild/restart `openerp-backend` healthy, Flyway `V12.13.0`; `GET /api/v1/doctpl/mail-channels` HTTP 200 `DOCTPL_MAIL_CHANNEL_LIST_SUCCESS`, 0 `SQLGrammarException`; chờ QA retest desktop+mobile `R5-F06`/`TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 bỏ mapping cột `and` — `GET /api/v1/doctpl/mail-channels` 200, settings desktop+mobile 0 lỗi; `R5-F06` s13 + `bug778-doctpl-mail-channels.json` (desktop + mobile) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F06` s13 + `bug778-doctpl-mail-channels.json` (desktop + mobile).
- **Kết quả đo (actual):** API thật: có token `GET /api/v1/doctpl/mail-channels` **200** `DOCTPL_MAIL_CHANNEL_LIST_SUCCESS` `items=[]`; không token **401** `UNAUTHORIZED`; browser desktop + mobile `/settings/apps/document-template/settings`: request `/api/v1/doctpl/mail-channels` **200**, `consoleErrors=[]`, `badResponses=[]`, `overflowPx=0`, vẫn render shell settings + form channels; F06 s13 desktop `console=[]`, `bad=[]`; các bảng doctpl templates/outputs/emails/batch-jobs vẫn Pass footer/pagination (F06 s9–s12, s23); static entity residual `and` = false.
- **Kiểm chứng mở rộng trong đợt:** API trực tiếp có/không token 200/401; 8 unit test document-template hiện có 0 failure/error/skip (unit test formatter/expression — module không có integration test mail-channel; bù bằng API live thật); F06 các bảng doctpl khác Pass.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-778 — R5-F06/desktop/1440×1000 — doctpl settings 0 console.error/0 500](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/25-doctpl-settings-fix1-desktop.png)

Hình 778.1 — BUG-778 — R5-F06/desktop/1440×1000 — doctpl settings 0 console.error/0 500.

![BUG-778 — R5-F06/mobile/390×844 — doctpl settings mobile 0 console.error/0 500](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/mobile/26-doctpl-settings-fix1-mobile.png)

Hình 778.2 — BUG-778 — R5-F06/mobile/390×844 — doctpl settings mobile 0 console.error/0 500.

![BUG-778 — R5-F06/desktop/1440×1000 — lần chạy F06 b3 cũng 0 lỗi](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/12-doctpl-settings.png)

Hình 778.3 — BUG-778 — R5-F06/desktop/1440×1000 — lần chạy F06 b3 cũng 0 lỗi.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
