# HANDOFF-S21-063b — Developer grep/scan evidence cho QA (TASK-639)

| Trường | Giá trị |
| :--- | :--- |
| ID / item / sprint | `00_HANDOFF-S21-063b` / `TASK-639` / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản | **In Review / Testing 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`; không đánh Pass thay QA |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Baseline | git HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410`, branch `feat/sprint-21-plugin-direct-db`; **working tree hiện hành** (có thay đổi chưa commit, kể cả `GrpcDispatchTransport.java` của TASK-644 đang chạy song song) |
| Run ID / thời điểm | `S21-063_20261214T135504Z` (UTC) |
| Đầu vào | `ADR-S21-004` 1.4 §4.2.2/§4.3/§5.2 A1–A9/§5.3/§14.1.7, V-S21-81/83/98/99; `CONF-S21-001` 1.4 AC-S21-18/19; `TP-S21-001` 1.1 §11; `EVID-REOPEN-001` 0.1; `AGENTS.md` #24; `agent_developer.md` §35 |
| Write scope đã dùng | `scripts/qa/s21/**`, `08_testing/evidence/logs/S21-063_*`, file handoff này. KHÔNG sửa TR, design, rules, code nghiệp vụ, item khác |
| Ghi chú đặt tên | Item file ghi reservation `S21-043_*`/`00_HANDOFF-S21-04x_*`; work order PM ghi rõ `S21-063_*`/`00_HANDOFF-S21-063b_*` — tôi dùng tên theo work order, PM đối chiếu reservation |

## 1. Tóm tắt

Đã tạo script quét tái hiện được + 5 file log bằng chứng + danh mục entity 9 plugin. **Kết quả thật: REST data call-site KHÔNG phải 0** — còn **4 dòng / 3 nhóm logic** (chi tiết mục 4). String-based data access = **0** (sau 11 hit được miễn trừ có tên). Entity inventory: **82 `@Entity`, 59 `implements PanacheRepositoryBase`, 82 `@RegisterEntity`, 0 `@PluginEntity` declaration**. Không fabrication: số liệu phản ánh đúng working tree tại baseline nêu trên.

## 2. File tạo mới

- `scripts/qa/s21/s21_grep_evidence.sh` — script chính, 3 scan + baseline + summary; nhận `OUTPUT_DIR` tùy chọn; mỗi lần chạy ghi bộ log có timestamp mới.
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-063_20261214T135504Z_00_baseline.log`
- `.../_00_summary.log`
- `.../_01_rest_data_callsites.log`
- `.../_02_string_based_data_access.log`
- `.../_03_entity_repository_inventory.log`

(Hai lần chạy thử `134955Z`/`135301Z` đã xóa; chỉ giữ bộ `135504Z` làm evidence pack duy nhất.) Root `.gitignore` có rule `logs/`, nên 5 file log đã được `git add -f` vào **staging** (không commit) để PM/QA review được; script + handoff vẫn ở working tree dạng `??`.

## 3. Lệnh đã chạy và kết quả

```bash
cd D:/Projects/open-erp
bash scripts/qa/s21/s21_grep_evidence.sh
# → ghi 5 file S21-063_20261214T135504Z_*.log
```

Script tự ghi trong log: baseline/branch/timestamp/shell/grep version/source roots/excluded dirs/`git status --short` + **lệnh grep đầy đủ** + từng hit được gán nhãn + số đếm. Không có secret/PII value trong log (chỉ đọc dòng source; `git status` chỉ liệt kê path).

| # | Bucket count (từ log) | Kết quả |
| :--- | :--- | :--- |
| 1 | `broad_candidate_lines=56`, `outbound_http_lines=27`; `DATA_CALLSITE_COUNT=4`, `LOGICAL_DATA_GROUP_COUNT=3`, `REVIEW_UNCLASSIFIED_COUNT=0` | **Không đạt expected 0** — 3 nhóm data call-site còn sống (mục 4). A5 deny constants (2), A7/A8/A1–A6 allowlist, §5.3 infra (10 outbound), A9 edge, UI stable ID (8) đều được gán nhãn, không tính vào data. |
| 2 | `STRING_BASED_HIT_COUNT=0`, `EXEMPT_HIT_COUNT=11` | Đạt expected 0. 10 hit `CatalogSqlBuilder` catalog + 1 hit `plugin.json` attendance `"name":"columns"` được gán nhãn miễn trừ có tên. |
| 3 | `TOTAL @Entity=82 / PanacheRepositoryBase=59 / @RegisterEntity=82 / @PluginEntity=0` | Mỗi 9 plugin đều có `@Entity` > 0 (xem CATALOG). `@PluginEntity` = 0 declaration (catalog chỉ có 1 lần nhắc trong Javadoc). |

Build/verify **KHÔNG chạy lại trong task này** (cần PostgreSQL/Redis/Kafka thật + override datasource; tránh giả lập). Tôi **cited** evidence có sẵn thay vì tự nhận PASS: `HANDOFF-S21-069` (`S21-054_01…06_*.log`), `HANDOFF-S21-057` (catalog/org/notif verify PASS trên `openerp_test_s21ra`), `HANDOFF-S21-058` (employee/workflow/form trên `openerp_test_s21rb`), `HANDOFF-S21-059` (attendance 118 / document-template 15 / office-webapp 26 test PASS). QA phải tự chạy lại trước khi xét gate V-S21-98/99.

## 4. Blocks / rủi ro — 3 nhóm REST data call-site còn tồn tại

Tất cả **không phải** TASK-644; không nằm A1–A9 hay §5.3; không phải deny-pattern constant hay comment. Đều là main-source, có path-string hoặc `@Path` declaration thật. PM cần điều phối item sửa hoặc QA đối chiếu deletion list §4.3 trước khi tuyên bố AC-S21-18.

| Nhóm | Evidence `file:line` | Payload / bản chất | Đối chiếu ADR | Đề xuất |
| :--- | :--- | :--- | :--- | :--- |
| **D1 — X8 verify hop (Core→plugin)** | `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/PublicDocumentVerifyResource.java:73,76-78` (`baseUrl + "/api/v1/doctpl/internal/verify/"` + `HttpClient` + service token); receiver `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/resource/InternalVerifyResource.java:29` (`@Path("/verify/{token}")` trên class `@Path("/api/v1/doctpl/internal")`) |signed QR token → `QrVerifyResultDto` (business data) | §4.2.1 X8 / §4.2.2 / **§4.3** (`/api/v1/doctpl/internal/verify/{token}` chỉ hop Core→plugin); group **G** `DocumentVerifyService.Verify`. Edge browser→Core `/api/v1/public/document-verify/{token}` vẫn giữ A9 — không tính | Map sang gRPC typed; xóa hop HTTP + receiver internal. Không có lớp `DocumentVerifyService` nào trong source hiện tại |
| **D2 — event delivery tới `/internal-events`** | `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/service/PluginEventHubService.java:193-196` (`gatewayService.forward(..., "POST", "/api/v1/" + target + "/internal-events", ..., body)`), gọi bởi `PluginEventRelayJob.java:27` | `event_delivery_id`, `event`, `source_plugin`, `entity`, `aggregate_id`, `payload` (business data) | §4.2.1 X4/X5/X6/X11, §4.2.2 group **K**, §4.3 xóa path HTTP; phải là Kafka `openerp.events` + inbox | Map sang Kafka/outbox typed; dừng HTTP relay. HANDOFF-S21-061 chỉ báo đã xóa HTTP publish `/api/v1/internal/plugin-events`, **không** xóa đường deliver `/internal-events` này |
| **D3 — X10 onboarding-invite** | `src/backend/src/main/java/com/vn9melody/openerp/modules/notification/resource/InternalNotificationResource.java:32,71-72` (`@Path("/api/v1/internal/notifications")` + `@POST @Path("/onboarding-invite")`); outbound tiếp `:100-119` (`objectMapper...Map.of(...)`, `gatewayService.forward(..., "POST", "/api/v1/in-app-notification/notifications", ..., payload)`) | `email`, `invite_link`, `title`, `body` (PII) + forward record | §4.2.1 X10, §4.2.2 group **G**, §4.3 xóa; §5.2 **loại khỏi allowlist** → gRPC `NotificationCommandService.NotifyOnboarding` | Map sang gRPC; xóa resource HTTP + forward. Ngoài ra source có 2 chuỗi tiếng Việt hardcode tại `:95`/`:98` (i18n) — nằm ngoài write scope TASK-639, chỉ ghi nhận cho PM |

**TASK-644:** `GrpcDispatchTransport.java` đang là file untracked (`??`) trong `eventhub/grpc`; `CrossPluginWriteTargetDispatcher` đã dùng `DispatchTransport` typed (không REST). Log ghi nhãn `TYPED_GRPC_OR_PENDING_TASK644`; **không** tính vi phạm. Sau khi TASK-644 land, PM yêu cầu chạy lại `bash scripts/qa/s21/s21_grep_evidence.sh` và đối chiếu số mới trước khi QA chốt.

**Rủi ro diễn giải khác (không phải count):** `CatalogSqlBuilder.build(queryId, params, tenantId)` vẫn nhận `queryId` descriptor string; ADR §14.1.7(a) chấp nhận là fixed bound-statement catalog (HANDOFF-S21-057 §1/§43), nhưng V-S21-98/99 vẫn **Blocked** tới live PU PoC. PM/Architect cần chốt cách QA đọc "string-based" để không đổi AC ngầm. Filter grep chỉ thấy literal/path trực tiếp; `@Path` tách class+method (vd `/api/v1/doctpl/internal` + `/verify/{token}`) đã được xử lý riêng cho 2 trường hợp trên — QA nên mở lại source khi đối chiếu.

## 5. CATALOG entity / repository theo 9 plugin

Số declaration (đếm theo dòng bắt đầu `^@Entity`, `implements PanacheRepositoryBase`, `^@RegisterEntity` trong `src/main`, không tính Javadoc). `@PluginEntity` = 0 ở cả 9 plugin.

| Plugin | `@Entity` | `PanacheRepositoryBase` | `@RegisterEntity` | `@PluginEntity` |
| :--- | ---: | ---: | ---: | ---: |
| attendance | 21 | 21 | 21 | 0 |
| catalog | 7 | 8 | 7 | 0 |
| document-template | 16 | 16 | 16 | 0 |
| employee | 17 | 1 | 17 | 0 |
| form | 4 | 1 | 4 | 0 |
| in-app-notification | 3 | 3 | 3 | 0 |
| office-webapp | 3 | 3 | 3 | 0 |
| organization | 5 | 5 | 5 | 0 |
| workflow | 6 | 1 | 6 | 0 |
| **TOTAL** | **82** | **59** | **82** | **0** |

Employee/form/workflow chỉ có 1 repository base vì tranche C dùng SDK `PluginDbClient` typed-JDBC (HANDOFF-S21-059); catalog có 8 repo base / 7 entity do 1 repository phụ dùng chung. Entity Registry metadata lấy từ `@RegisterEntity` trong artifact `plugin-persistence-spi` (DES-DB §17.1.2). Danh sách **tên class đầy đủ** nằm trong `_03_entity_repository_inventory.log` mục `=== CATALOG ===` (82 dòng, đã sort theo plugin).

## 6. Chưa chạy / việc tiếp theo

- **Không chạy** build/verify lại, không chạy dual-mode browser, không chạy load test, không viết/sửa TR — đúng phân quyền QA. Không dùng H2, không `.spec.ts`.
- **QA**: chạy lại script trên baseline do PM chốt, đối chiếu 3 nhóm mục 4 với deletion list §4.3, cập nhật **cùng** `TR-S21-001` (tăng version), giữ `AC-S21-18` = Fail/Blocked nếu chưa sửa; `AC-S21-19` giữ Blocked tới V-S21-98+99 PASS trên PostgreSQL thật.
- **PM**: giao item sửa D1/D2/D3 (ngoài write scope TASK-639); phối hợp re-run sau TASK-644; xác nhận reservation naming `S21-043` vs `S21-063`; xin người dùng/Architect chốt diễn giải fixed bound-statement catalog nếu QA đọc hẹp hơn.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Tạo script + 5 log evidence + inventory 9 plugin; ghi thật 3 nhóm REST data call-site còn sống, string-based = 0; In Review/Testing | `sdlc-developer` theo work order PM 2026-12-14; Self-reviewed; không commit/push |
