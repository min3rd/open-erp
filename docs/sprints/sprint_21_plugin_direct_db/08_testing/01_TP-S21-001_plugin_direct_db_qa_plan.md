# TP-S21-001 — Kế hoạch kiểm thử Sprint 21: Plugin tự kết nối CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S21-001 / Test Plan / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** / **1.1** / 2026-12-14 (bản 1.0 "Executed" giữ nguyên trong mục 10; **không test case nào được chạy lại ở bản 1.1**) |
| Owner / tester | `sdlc-qa` / chưa chạy scope mở lại — chờ dev handoff baseline mới |
| Baseline | **Chưa có dev handoff cho scope mở lại → Blocked, mọi TC mới = `Not Run`.** Baseline lịch sử 1.0/TR 1.6: nhánh `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9 — **chỉ là tham chiếu cũ, không tự áp dụng cho AC mới**. Baseline mới phải do PM giao kèm commit/working tree + file + lệnh build. |
| Input | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.4** (block "Reopen amendment 2026-12-14": AC-S21-08/10/13 viết lại, AC-S21-18/19/20 mới); [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) 0.1 (nguyên văn + D1–D5); [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) 0.1; [BENCH-S21-002](../03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md) 0.1; [agent_qa.md](../../../../.agents/rules/agent_qa.md) (một TR canonical, PG/Redis/Kafka thật, cấm H2, cấm `.spec.ts`, ảnh nhúng); input lịch sử 1.0 giữ nguyên tại mục 10 |
| Output | `02_TR-S21-001_plugin_direct_db_qa.md` — **TR canonical duy nhất, hiện vẫn 1.6 (scope cũ)**; sẽ tăng version khi có retest scope mới. Không tạo TR/report thứ hai, không tạo `test_reports/` mới. Evidence nhúng `08_testing/evidence/**`. Bug tách riêng `07_items/BUG-<n>_<slug>.md` do PM cấp ID. |
| Đọc trước / đọc tiếp | CONF 1.4 "Reopen amendment 2026-12-14" → RAW-S21-002 → ANL-S21-002 → bản TP này / TR-S21-001 (chỉ đọc, **không sửa ở bước này**); PM DoD `REV-S21-002` (đã vô hiệu cho phần bị đảo ngược) |

> [!IMPORTANT]
> **Trạng thái thực tế của bản 1.1: Draft / In Review — tests `Not Run`, không có PASS/FAIL nào.**
> Đây là **ma trận kiểm chứng được chuẩn bị sẵn** cho thời điểm Developer bàn giao scope mở lại. Chưa có baseline/handoff mới, chưa chạy lệnh grep/build/load, chưa chụp ảnh. Mọi ô "Actual" ở dưới là placeholder `<chưa chạy>`. Không được suy diễn kết quả từ `TR-S21-001` **1.6 PASS** của scope cũ: CONF 1.4 gate ghi rõ QA **Reopened — pending re-test**. `TR-S21-001` giữ nguyên **1.6** cho đến khi retest thật cập nhật **cùng file** lên version mới. Không ký duyệt, không đóng Sprint.

## 1. Mục tiêu và phạm vi (cập nhật theo CONF 1.4)

Kiểm chứng trên **PostgreSQL 16.16 (primary + replica thật), Redis 7.2, Kafka 7.6.0, MinIO/Vault thật** — không H2/mock DB, không `.spec.ts` — rằng Sprint 21 (scope mở lại) đáp ứng **AC-S21-01…20**, trong đó:

- **AC-S21-08/13 bị viết lại** (Entity/Repository thay khai báo chuỗi; cross-plugin dữ liệu chỉ gRPC/Kafka, ZERO REST).
- **AC-S21-10 siết lại** (ghi primary / đọc replica, read-after-write, fail-closed khi lag/lỗi).
- **AC-S21-18/19/20 là AC mới** (zero-REST call-site = 0; Entity/Repository conversion + compile-time proof; bằng chứng scale-out CÓ/KHÔNG).
- Các AC-S21-01…07/09/11/12/14…17 **giữ nguyên, không hạ cấp** → chạy lại như regression.

**Ngoài phạm vi:** không tạo Sprint 22; không sửa code, `05_solutions`, `06_designs`, `07_items`, `AGENTS.md`, rules; không tự ký thay khách hàng; scope mới chưa `Approved` (chờ xác nhận lại phần bị đảo ngược + O-R21-01…05). Không có UI quản trị connection/health trong thiết kế hiện hành → AC-S21-16 dự kiến N/A, phải ghi lý do trong TR. Không kiểm MongoDB/Redis direct.

## 2. Môi trường và baseline

| Hạng mục | Giá trị |
| :--- | :--- |
| OS / toolchain | Windows 10 Pro 19045; JDK 21.0.12.1 (Temurin); Maven 3.9.12; Node 24.15.0 |
| PostgreSQL | Container `openerp-postgres-primary`, image `postgres:16-alpine`, server 16.16, `localhost:5432` **+ container replica thật** (tên service/profile đối chiếu `docker-compose.yml` lúc handoff) |
| Redis | Container `openerp-redis`, `redis:7.2-alpine`, `localhost:6379`; key read-after-write `ryw:` (cấu hình index DB theo handoff) |
| Kafka | Container `openerp-kafka`, `confluentinc/cp-kafka:7.6.0`, `localhost:9092` |
| MinIO / Vault | Profile hạ tầng thật (A3); không mock, không stub |
| DB kiểm thử | `openerp_test` (shared, Flyway V11.0.3) + DB disposable do harness tạo/xóa; schema `tenant_<id8>_<plugin>`; không H2 |
| Web/Mobile | Chỉ regression hiện hữu nếu có: desktop ≥1280px (1440×900) + mobile 390×844; agent-browser/Chrome headless; 0 `console.error`; selector `#id` ổn định |
| Baseline git | **Chờ PM handoff** (commit + working tree + danh sách file + lệnh build). TR 1.6 dùng `bd8b9f4b` + W9 — **không tự dùng làm baseline scope mới** |
| Cấm | H2/in-memory/mock DB thay chứng; `.spec.ts`; ảnh rời TR; TR thứ hai |

## 3. Dữ liệu kiểm thử

| Fixture | Mô tả | Dùng cho |
| :--- | :--- | :--- |
| Tenant/plugin disposable | `PluginDbTestFixture`/`S21gTestDatabase`/`SdkTestDatabase`: tenant UUID, `plugin_catalog`, `tenant_plugins ACTIVE`, schema `tenant_<id8>_<plugin>`, role `<schema>_app/_owner/_backup`, reader, login `pdb_*`; cleanup cuối test | TC-33/34/36 |
| Tenant A/B SQL | `tenant_aaaaaaaa_*` / `tenant_bbbbbbbb_*` để đo cross-tenant leak trong lúc scale | TC-30/32/33 |
| Migration/backup fixtures | `plugin_schema_history`, `plugin_migration_run`, manifest + checksum/rollback; artifact backup + `manifest.json` + attestation; drill DB pre-provisioned; contract view `api_*_v` | TC-35/36 |
| Kafka fixtures | `event_outbox`, `event_consumer_retry`, outbox topic có partition >= consumer mục tiêu; consumer-group/idempotency key | TC-31/37 |
| Static scan fixture | Source tree đầy đủ 4 root: `src/backend`, `plugins` (9 plugin + `sdk`), `src/plugin-gateway`, `src/frontend` (`web`/`mobile`/`shared`); kèm `pom.xml` để build | TC-24…27 |
| Read-after-write fixture | Bảng ghi/đọc trong schema tenant, L1 tracker phía service, key Redis `ryw:`, header strong-consistency; replica container có thể điều khiển lag/lỗi | TC-28/29 |
| Browser fixtures | 9 plugin đã cài; không tạo dữ liệu nghiệp vụ mới | TC-39 (dự kiến N/A) |

## 4. Điều kiện vào/ra

**Entry (bắt buộc, hiện chưa đạt):** (1) PM handoff scope mở lại có baseline + file + lệnh build + danh mục endpoint đã xóa + allowlist HTTP điều khiển; (2) Architect cập nhật SOL/ADR/DES theo AC-S21-08/10/13/18/19/20 và reviewer kỹ thuật kiểm lại; (3) CONF xác nhận lại phần bị đảo ngược + O-R21-01…05 (đặc biệt **O-R21-05** ngưỡng scale, **O-R21-03** allowlist HTTP); (4) PostgreSQL primary+replica, Redis, Kafka, MinIO, Vault thật sẵn sàng. Thiếu → ghi `Blocked`, báo PM; **không tự suy diễn Pass**.

**Exit (QA):** mọi AC-S21-01…20 có `Pass/Fail/Blocked/Not Run` kèm evidence trong **một TR canonical**; 0 Critical/High mở mới được QA Pass; bug tách file; TR tăng version kèm lịch sử; **không tuyên bố DoD/Closure**.

## 5. Luồng kiểm thử end-to-end

| Flow | Actor / mục tiêu | Phạm vi | AC |
| :--- | :--- | :--- | :--- |
| F-01 | Plugin runtime / nhận credential, mở kết nối, đọc-ghi dữ liệu mình, thu hồi thì không nối mới | issue → DBA → ACTIVE → DIRECT → revoke; no-store; secret không plaintext/log | AC-S21-01/05/08/17 (regression) |
| F-02 | Plugin tenant A / không đọc-ghi tenant B, không DDL/injection, không vượt quota | cross-tenant, cross-plugin, GUC spoof, base table Core, contract view, DDL, prepared statement, pool/timeout | AC-S21-02/03/04/07/08/09 |
| F-03 | Platform/Core / sở hữu schema/role/migration, một writer, checksum/rollback, proof gate | provisioner→migrator→owner, checksum mismatch, advisory lock, rollback, destructive proof | AC-S21-06/07 |
| F-04 | Plugin team + ops / backup, verify proof, restore drill, health aggregate | backup run → verifier HEAD/checksum/key → token → gate; drill; production restore `api_*_v`; health stale/spoof | AC-S21-11/12/14 |
| F-05 | Ops/plugin / dual-mode **và dữ liệu liên plugin chỉ gRPC/Kafka** | GATEWAY/DIRECT/SHADOW_READ, kill switch, outbox→Kafka→consumer→applied/failed/DLQ; **không REST data**; 9 plugin rollout; SAAS/SINGLE_COMPANY | AC-S21-13 (viết lại)/18 |
| F-06 | PM/Dev/QA / tài liệu và rule | ADR-003 nội dung mới, AGENTS #24/§2.7 theo amendment, developer/deployment guide, check-docs | AC-S21-15 |
| F-07 | Tenant admin / regression Web desktop + Mobile emulation | login → dashboard → plugin list/filter/detail → F5/Back/Forward → theme → i18n → menu/touch/overflow; 0 console.error | AC-S21-16 (dự kiến N/A) |
| **F-08 (mới)** | Architect + QA / chứng minh ZERO-REST và Entity/Repository type-safe trên toàn source tree | grep/scan 4 root → đối chiếu endpoint đã xóa → negative HTTP 404/410 → allowlist HTTP điều khiển → grep string-based data access = 0 → build PASS + chữ ký repository + Entity Registry → injection retest | AC-S21-08 (viết lại)/13 (viết lại)/18/19 |
| **F-09 (mới)** | Plugin runtime + ops / ghi primary, đọc replica, không đọc stale âm thầm | write→primary → read→replica → read-after-write (L1 + `ryw:` L2 + strong header) → tiêm lag/lỗi replica → fail-closed, ghi không mất | AC-S21-10 |
| **F-10 (mới)** | SRE / trả lời CÓ/KHÔNG tự scale out kèm số liệu | review stateless + pool per `(tenant, plugin)` lazy/bounded → Kafka partition >= consumer → load test replica 1→N → throughput/latency/error-rate → 0 cross-tenant leak, 0 REST data call-site lúc scale | AC-S21-20 |

Luồng F-08/F-09/F-10 đi xuyên tầng thật: source → build → PostgreSQL primary/replica → Redis → Kafka → HTTP/gRPC → quan sát/đo. Static grep/build là bước trong luồng, **không thay browser QA** và không tự chứng minh runtime (F-01…F-07 vẫn chạy lại).

## 6. Ma trận test case (bổ sung TC-S21-24…40)

| TC | Flow | Mô tả | Mức | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| TC-S21-01…23 | F-01…F-07 | Giữ nguyên từ bản 1.0 (xem mục 6 lịch sử trong TR 1.6) | Bắt buộc | **Not Run** ở bản 1.1 (phải chạy lại regression) |
| TC-S21-24 | F-08 | Zero-REST: grep/scan 4 root → call-site REST data = 0; checklist endpoint đã xóa; negative probe 404/410/absent | Bắt buộc | Not Run |
| TC-S21-25 | F-08 | Allowlist "HTTP điều khiển thuần túy" liệt kê riêng, tối thiểu, duyệt riêng (O-R21-03); không miễn trừ chung chung, không tính check-docs/build script | Bắt buộc | Not Run |
| TC-S21-26 | F-08 | 9 plugin: data access qua Entity + Repository định kiểu; khai báo bảng/cột bằng chuỗi = 0 (`PluginSqlQuery`, SQL builder, `queryPage` string, query descriptor, `ResponseKey` map) | Bắt buộc | Not Run |
| TC-S21-27 | F-08 | Compile-time proof: build PASS + chữ ký repository/field entity + đăng ký Entity Registry; HQL động dùng named/typed/Criteria, không nối input; injection test AC-08 giữ lại | Bắt buộc | Not Run |
| TC-S21-28 | F-09 | Ghi→primary, đọc→replica; read-after-write trong cửa sổ cấu hình (L1 tracker + Redis `ryw:` L2 + strong header) | Bắt buộc | Not Run |
| TC-S21-29 | F-09 | Fail-closed khi lag vượt ngưỡng/lỗi replica; 0 stale read âm thầm; ghi không mất khi replica lỗi; metric/alert | Bắt buộc | Not Run |
| TC-S21-30 | F-10 | Stateless: không tenant/credential trong static/threadlocal/singleton; pool per `(tenant, plugin)` bounded + lazy → trả lời CÓ/KHÔNG | Bắt buộc | Not Run |
| TC-S21-31 | F-10 | Kafka consumer-group scale-out: partitions >= consumers; tăng consumer 1→N lag giảm/throughput tăng; idempotency khi rebalance | Bắt buộc | Not Run |
| TC-S21-32 | F-10 | Load test tăng replica 1→N: throughput/latency/error-rate + 0 cross-tenant leak + 0 REST data call-site lúc scale; **ngưỡng đề xuất, chờ O-R21-05** | Bắt buộc | Not Run (Blocked nếu chưa có ngưỡng) |
| TC-S21-33 | F-02 | Regression AC-02/03/04: cross-tenant isolation, least privilege, contract view A2 (`api_*_v`, `security_barrier`, allowlist PII, `session_user`) | Bắt buộc | Not Run |
| TC-S21-34 | F-01 | Regression AC-05: xoay/thu hồi credential, generation cũ grace, connect mới fail, audit, không secret trong log | Bắt buộc | Not Run |
| TC-S21-35 | F-03 | Regression AC-06/07: migration + checksum, một writer, rollback, DDL denial `42501`, backup proof gate trước thao tác phá hủy | Bắt buộc | Not Run |
| TC-S21-36 | F-04 | Regression AC-11/12/14: health aggregate stale/spoof, audit không secret/PII, backup/restore drill + proof gate Q13 | Bắt buộc | Not Run |
| TC-S21-37 | F-05 | Regression AC-13 (đã viết lại): 9-plugin dual-mode **flag theo hướng gRPC/Kafka**, Kafka outbox A1 (M-12 B, không `LATE_APPLIED`), regression SAAS + SINGLE_COMPANY, plugin chưa chuyển đổi vẫn chạy | Bắt buộc | Not Run |
| TC-S21-38 | F-06 | Regression AC-15: ADR nội dung mới, AGENTS #24/§2.7 theo amendment, guide cập nhật, `check-docs` 0 error | Bắt buộc | Not Run |
| TC-S21-39 | F-07 | AC-16: **N/A nếu không có UI**; nếu có UI cấu hình/health thì Desktop ≥1280 + Mobile 390×844, 0 console.error, `#id` ổn định, i18n, filter/sort/page lên URL | Điều kiện | Not Run / N/A có lý do |
| TC-S21-40 | F-01…F-10 | AC-17: `TR-S21-001` **một file duy nhất**, tăng version, ảnh full viewport nhúng trong TR, evidence index khớp file; script cô lập chéo tenant/plugin/DDL denial/không leak credential | Bắt buộc | Not Run |

## 6b. Chi tiết test case mới (TC-S21-24…40)

Quy ước chung cho mọi TC dưới đây: **environment** = PostgreSQL 16.16 thật (primary + replica ở TC-28/29/30/32), Redis 7.2 thật, Kafka 7.6.0 thật, MinIO/Vault thật; **cấm H2/mock DB**; **Actual** = `<chưa chạy — điền khi retest>`; **Trạng thái** = `Not Run`; **Evidence** = nhúng trong `02_TR-S21-001_plugin_direct_db_qa.md` (file gốc tại `08_testing/evidence/`), không link rời.

### TC-S21-24 — Zero-REST: call-site REST data = 0 + checklist endpoint đã xóa + negative probe
- **AC / flow:** AC-S21-18 (+ AC-S21-13 viết lại) / F-08. **Actor → mục tiêu:** Architect/QA chứng minh không còn kênh dữ liệu REST nào giữa plugin↔plugin và plugin→Core.
- **Tiền điều kiện:** PM handoff danh mục endpoint đã xóa + baseline commit/working tree + source tree 4 root đầy đủ; dev build PASS.
- **Bước:** (1) chạy lệnh grep (mục 11.1/11.2) trên `src/backend`, `plugins`, `src/plugin-gateway`, `src/frontend`; (2) đếm call-site REST dùng cho dữ liệu và đối chiếu từng endpoint trong checklist: `/api/v1/internal/entity-write` (S-30), `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes` (+ status/applied/failed/replay), legacy resources, `EntityWriteProxyClient`, `FormEntityWriteClient`, plugin→Core data client; (3) negative test: gọi từng path còn lộ ra → `404`/`410` hoặc route/client vắng mặt; (4) ghi output grep + response code vào evidence.
- **Expected / Actual:** Expected `0` call-site REST data, mọi endpoint checklist absent hoặc `404/410`. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** file log grep có lệnh + timestamp, bảng đối chiếu endpoint→kết quả, response negative. **Severity nếu Blocked:** `High` (lõi reopen, AC mới).
- **Trạng thái:** Not Run.

### TC-S21-25 — Allowlist HTTP điều khiển thuần túy
- **AC / flow:** AC-S21-18 / F-08. **Actor → mục tiêu:** Architect/QA đảm bảo HTTP còn lại chỉ là orchestration/config/health, được liệt kê và duyệt riêng — không miễn trừ chung chung.
- **Tiền điều kiện:** O-R21-03 đã được người dùng trả lời; danh sách endpoint điều khiển từ PM/Architect.
- **Bước:** (1) liệt kê từng HTTP call-site còn lại sau TC-24 kèm mục đích; (2) phân loại data vs. control; (3) với data → Fail; với control → đối chiếu allowlist đã duyệt, kiểm tối thiểu hóa; (4) xác nhận `check-docs`/build script **không** nằm trong miễn trừ; (5) ghi danh sách đã duyệt vào TR.
- **Expected / Actual:** Expected mọi HTTP còn lại nằm trong allowlist riêng, 0 data call-site lọt qua. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** bảng allowlist + nguồn duyệt + output scan. **Severity nếu Blocked:** `High`. **Trạng thái:** Not Run.

### TC-S21-26 — Entity/Repository conversion cho 9 plugin + string-based = 0
- **AC / flow:** AC-S21-19 (+ AC-S21-08 viết lại) / F-08. **Actor → mục tiêu:** Plugin developer/QA chứng minh 100% data access đi qua Entity + Repository định kiểu.
- **Tiền điều kiện:** giải pháp SDK/ADR xác nhận Panache hay JPA (O-R21-04); source 9 plugin + `plugins/sdk` sẵn sàng.
- **Bước:** (1) với từng plugin trong 9 plugin, lập danh mục entity/repository đã chuyển đổi (file + class + chữ ký); (2) chạy grep string-based (mục 11.3) tìm `PluginSqlQuery`, SQL builder, query descriptor/`queryPage` string, `ResponseKey` map dùng cho data access; (3) đếm hit = 0; (4) đối chiếu injection test cũ TC-S21-09 vẫn giữ lại.
- **Expected / Actual:** Expected 9/9 plugin có Entity+Repository, `0` khai báo bảng/cột bằng chuỗi. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** bảng 9 plugin → entity/repo → grep count; output grep. **Severity nếu Blocked:** `High`. **Trạng thái:** Not Run.

### TC-S21-27 — Compile-time proof + Entity Registry + HQL động + injection retest
- **AC / flow:** AC-S21-19 / F-08. **Actor → mục tiêu:** QA có bằng chứng compiler kiểm entity/field/chữ ký repository — **không tuyên bố quá đà "mọi query compile-time checked"**.
- **Tiền điều kiện:** build chạy được (`pom.xml` backend/plugins/gateway); Entity Registry có metadata đăng ký.
- **Bước:** (1) chạy `mvn clean verify` (mục 11.4) → build PASS; (2) liệt kê chữ ký `PanacheRepository`/`PanacheRepositoryBase`/interface repository + entity field và đối chiếu code gọi (sai field → compile error); (3) kiểm tra entity đăng ký Entity Registry; (4) với query động: xác nhận dùng named/typed query hoặc Criteria, **không nối input** (HQL/PanacheQL vẫn là string — ghi rõ); (5) chạy lại injection test `' OR 1=1 --` (TC-S21-09).
- **Expected / Actual:** Expected build PASS, chữ ký typed, registry đầy đủ, 0 nối chuỗi input, injection không đổi kết quả. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** log build, danh mục chữ ký, registry dump, log injection. **Severity nếu Blocked:** `High`. **Trạng thái:** Not Run.

### TC-S21-28 — Primary ghi / replica đọc + read-after-write
- **AC / flow:** AC-S21-10 / F-09. **Actor → mục tiêu:** Plugin runtime đọc đúng dữ liệu vừa ghi trong cửa sổ đồng bộ cấu hình.
- **Tiền điều kiện:** PostgreSQL primary + **replica container thật** đang replicate; Redis chạy; cấu hình cửa sổ RYW + header strong-consistency có trong handoff.
- **Bước:** (1) ghi bản ghi qua path write → xác nhận đến primary; (2) đọc ngay qua path read → xác nhận đi replica (`pg_is_in_recovery()`/endpoint); (3) trong cửa sổ: kiểm tra L1 tracker đánh dấu key, key Redis `ryw:` tồn tại với TTL, và client gửi strong header → đọc trả dữ liệu mới; (4) ngoài cửa sổ: đọc replica bình thường; (5) ghi log routing.
- **Expected / Actual:** Expected write→primary, read→replica, read-after-write đúng trong window, 0 stale. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** log routing primary/replica, key Redis + TTL snapshot, response so sánh. **Severity nếu Blocked:** `High`. **Trạng thái:** Not Run.

### TC-S21-29 — Fail-closed khi replica lag/lỗi
- **AC / flow:** AC-S21-10 / F-09. **Actor → mục tiêu:** Ops đảm bảo không âm thầm trả dữ liệu cũ và không mất ghi khi replica hỏng.
- **Tiền điều kiện:** replica có thể tiêm lag/lỗi; ngưỡng lag do handoff/CONF (không tự bịa).
- **Bước:** (1) tiêm lag replica vượt ngưỡng → request read → Expected fail-closed (lỗi/chuyển primary theo chính sách duyệt + audit), **không** trả stale; (2) dừng replica (error) → read fail-closed; (3) trong lỗi replica vẫn thực hiện ghi → xác nhận ghi tới primary không mất; (4) kiểm tra metric/alert được phát; (5) phục hồi replica → read bình thường.
- **Expected / Actual:** Expected fail-closed, 0 silent stale read, 0 lost write, có alert. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** log tiêm lag/lỗi, response fail-closed, metric/alert, bản ghi ghi còn tồn tại. **Severity nếu Blocked:** `Critical/High` (đọc stale dữ liệu tenant = rủi ro bảo mật). **Trạng thái:** Not Run.

### TC-S21-30 — Statelessness + pool per (tenant, plugin) bounded/lazy
- **AC / flow:** AC-S21-20 / F-10. **Actor → mục tiêu:** SRE trả lời CÓ/KHÔNG với bằng chứng service stateless.
- **Tiền điều kiện:** source review được phép; workload 2 tenant A/B; handoff cấu hình pool.
- **Bước:** (1) grep/scan static/threadlocal/singleton tìm tenant context/credential/connection (mục 11.5); (2) cấu hình pool per `(tenant, plugin)` có limits + lazy open/idle close; (3) interleave request A/B trên cùng instance → không nhầm tenant; (4) ghi kết luận CÓ/KHÔNG + điều kiện block + owner nếu KHÔNG.
- **Expected / Actual:** Expected 0 state in-memory chứa tenant/credential; pool bounded/lazy; 0 cross-tenant. Actual `<chưa chạy — điền khi retest>`; **kết luận CÓ/KHÔNG = `<chưa chạy>`**.
- **Evidence nhúng TR:** output scan, config pool, log interleave, câu trả lời CÓ/KHÔNG. **Severity nếu Blocked:** `High`. **Trạng thái:** Not Run.

### TC-S21-31 — Kafka consumer-group scale-out
- **AC / flow:** AC-S21-20 (+ AC-S21-13) / F-10. **Actor → mục tiêu:** SRE đo tăng consumer có thật sự tăng throughput.
- **Tiền điều kiện:** Kafka thật; topic outbox có số partition >= consumer mục tiêu; idempotency key.
- **Bước:** (1) `--describe` topic xác nhận partition >= consumer; (2) chạy 1 consumer đo lag/throughput; (3) tăng lên N consumer, rebalance → đo lag giảm/throughput tăng; (4) gửi event trùng key → kiểm idempotency, 0 duplicate apply; (5) ghi số liệu.
- **Expected / Actual:** Expected partition đủ, lag giảm/throughput tăng khi tăng consumer, 0 duplicate. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** output `kafka-topics --describe`, `kafka-consumer-groups --describe`, biểu đồ lag/throughput. **Severity nếu Blocked:** `High`. **Trạng thái:** Not Run.

### TC-S21-32 — Load test replica 1→N (ngưỡng chờ O-R21-05)
- **AC / flow:** AC-S21-20 / F-10. **Actor → mục tiêu:** SRE có số liệu throughput/latency/error-rate khi tăng replica, khẳng định 0 leak/0 REST data lúc scale.
- **Tiền điều kiện:** **O-R21-05 đã xác nhận** ngưỡng pass (số replica, tenant, tải, độ trễ) — nếu chưa có → `Blocked`, **không tự bịa số liệu**; môi trường scale được (compose/k8s target từ handoff).
- **Bước:** (1) chạy tải baseline 1 replica; (2) tăng 1→N, mỗi mức đo throughput/latency p95/error-rate; (3) trong lúc scale chạy lại grep REST (TC-24) và truy vấn chéo tenant A/B → Expected 0/0; (4) ghi baseline, thời điểm, lệnh, log; (5) đối chiếu ngưỡng O-R21-05 → CÓ/KHÔNG.
- **Expected / Actual:** Expected tăng replica tăng throughput theo ngưỡng đã duyệt, 0 cross-tenant leak, 0 REST data call-site. Actual `<chưa chạy — điền khi retest>`.
- **Evidence nhúng TR:** log load test + số liệu + lệnh + timestamp + output grep lúc scale. **Severity nếu Blocked:** `High` (hoặc `Blocked` do thiếu O-R21-05). **Trạng thái:** Not Run.

### TC-S21-33…40 — Regression AC giữ nguyên
Mỗi TC dùng chung environment PG/Redis/Kafka/MinIO/Vault thật, Actual `<chưa chạy — điền khi retest>`, evidence nhúng TR, status `Not Run`, severity if blocked như dưới.

| TC | AC / flow | Bước kiểm chứng (tóm tắt) | Severity nếu Blocked |
| :--- | :--- | :--- | :--- |
| TC-S21-33 | AC-02/03/04 / F-02 | Tenant A không đọc/ghi B; role không owner/SUPERUSER/BYPASSRLS; GUC spoof vô hiệu; contract view `api_*_v` của `openerp_meta`, `security_barrier=true`, allowlist PII A2, `session_user`, 0 `SELECT *`, 0 bảng gốc/platform | `Critical/High` |
| TC-S21-34 | AC-05 / F-01 | `ACTIVE`→issue, rotate generation mới (cũ ROTATING/grace), revoke→NOLOGIN/terminate+connect fail, no-store, audit, 0 secret trong log | `High` |
| TC-S21-35 | AC-06/07 / F-03 | Provisioner→migrator→owner, checksum mismatch/version trùng/advisory lock, rollback file, DDL `42501`, destructive thiếu proof → fail-closed | `High` |
| TC-S21-36 | AC-11/12/14 / F-04 | Health fresh→UP/stale→UNKNOWN/spoof không ghi đè/409; audit có tenant/plugin/trace, 0 secret/PII; backup verify token one-time, drill `--role --schema` không `--clean`, restore có `api_*_v`, proof gate Q13 | `High` |
| TC-S21-37 | AC-13 (viết lại) / F-05 | 9 plugin chuyển đổi theo flag **gRPC/Kafka** (không REST data), GATEWAY/DIRECT/SHADOW_READ + kill switch, outbox→Kafka→consumer idempotent/retry/DLQ A1 B (không `LATE_APPLIED`), SAAS + SINGLE_COMPANY Pass, plugin chưa chuyển vẫn chạy | `High` |
| TC-S21-38 | AC-15 / F-06 | ADR nội dung mới (Entity/Repo + ZERO REST + primary/replica + scale), AGENTS #24/§2.7 đúng amendment, developer/deployment guide, `node …/check-docs.mjs` 0 error | `Medium` |
| TC-S21-39 | AC-16 / F-07 | N/A nếu không có UI — ghi rõ lý do; nếu có UI: Desktop ≥1280 + Mobile 390×844, overflow=0, touch ≥40px, 0 console.error, `#id` ổn định, i18n vi/en, filter/sort/page lên URL | `High` nếu có UI; `N/A` có lý do nếu không |
| TC-S21-40 | AC-17 / F-01…F-10 | Script cô lập chéo tenant/plugin, DDL denial, 0 credential leak; **một** `TR-S21-001`, version tăng, ảnh full viewport nhúng, evidence index khớp file, không TR thứ hai | `High` |

## 7. Truy vết AC → flow → TC (cập nhật 1.1)

| AC | Flow | TC | Ghi chú |
| :--- | :--- | :--- | :--- |
| AC-S21-01 | F-01 | TC-01/02/03 | Giữ nguyên (regression, Not Run ở 1.1) |
| AC-S21-02 | F-02 | TC-06, **TC-33** | Cross-tenant isolation |
| AC-S21-03 | F-02 | TC-07, **TC-33** | Least privilege |
| AC-S21-04 | F-02 | TC-10/19, **TC-33** | Contract view A2 |
| AC-S21-05 | F-01 | TC-04/05, **TC-34** | Rotate/revoke |
| AC-S21-06 | F-03 | TC-11/12, **TC-35** | Migration/proof |
| AC-S21-07 | F-02/03 | TC-08/11/12, **TC-35** | DDL denial |
| **AC-S21-08 (viết lại)** | F-01/02/08 | **TC-24/26/27** (+ TC-03/09) | Entity/Repository; giữ injection |
| AC-S21-09 | F-02 | TC-09 | Quota/timeout |
| **AC-S21-10 (siết)** | F-09 | **TC-28/29** | Primary/replica + fail-closed |
| AC-S21-11 | F-04 | TC-16, **TC-36** | Health |
| AC-S21-12 | F-04 | TC-13, **TC-36** | Audit |
| **AC-S21-13 (viết lại)** | F-05/08 | TC-17/18/19, **TC-24/25/31/37** | gRPC/Kafka + ZERO REST; giữ dual-mode/regression |
| AC-S21-14 | F-04 | TC-13/14/15/16, **TC-36** | Backup Q13 |
| AC-S21-15 | F-06 | TC-20, **TC-38** | Docs/check-docs |
| AC-S21-16 | F-07 | TC-21/22/23, **TC-39** | N/A nếu không có UI |
| AC-S21-17 | F-01…F-10 | **TC-40** + toàn bộ TR | Một TR canonical + ảnh nhúng |
| **AC-S21-18 (mới)** | F-08 | **TC-24/25** | ZERO REST call-site = 0 + allowlist |
| **AC-S21-19 (mới)** | F-08 | **TC-26/27** | Entity/Repo + compile-time proof |
| **AC-S21-20 (mới)** | F-10 | **TC-30/31/32** | Scale-out CÓ/KHÔNG + evidence |

## 8. Rủi ro và giới hạn của kế hoạch

1. **Chưa có dev handoff/baseline mới** → mọi TC mới `Not Run`, gate Entry chưa đạt. Không suy Pass từ TR 1.6.
2. **Scope chưa được xác nhận lại** (CONF 1.4 = `Reopened — pending re-approval`); AC mới có nguồn chỉ thị 2026-12-14 nhưng chưa `Approved` → không tự ký thay khách hàng.
3. **O-R21-01…05 mở**: A2 contract view có phải cross-plugin data không; S-30 rollback thay thế; allowlist HTTP điều khiển; Panache/JPA; **ngưỡng scale** → TC-25/32 `Blocked` nếu chưa trả lời, không tự bịa số liệu.
4. **TR 1.6 vẫn PASS/scope cũ** — phải giữ nguyên; retest cập nhật cùng file lên version mới, không tạo TR thứ hai, không tách ảnh.
5. **Replica thật + tiêm lag/lỗi** cần container/profile xác định lúc handoff; nếu không dựng được → TC-28/29/32 `Blocked`.
6. **PgBouncer, MinIO S3, Vault server, Prometheus** thật: fail-closed test được; adapter thật `Not Run` nếu thiếu runtime.
7. **Static grep/build không thay runtime QA** — F-08 chỉ chứng minh source/build; vẫn phải chạy F-01…F-07, F-09 trên hạ tầng thật.
8. **Browser regression** là baseline hiện hữu ngoài thay đổi; ghi observation, không tạo Pass giả.

## 9. Vai trò và lịch

| Vai trò | Trách nhiệm |
| :--- | :--- |
| QA | Giữ TP/TR canonical, chạy grep/build/PG-replica/Redis/Kafka/load thật khi có handoff, browser regression, evidence, bug tách file |
| Developer | Bàn giao baseline + endpoint checklist + allowlist + typed entity/repo + cấu hình replica/pool; fix bug theo PM |
| PM | Cấp ID bug, xác nhận lại scope/O-R21-01…05, điều phối retest, gate DoD; không thay QA sign-off |
| Architect | Cập nhật SOL/ADR/DES theo AC mới; xác nhận allowlist HTTP + ngưỡng scale |

Lịch: bản 1.1 lập **2026-12-14**, **Draft/In Review**. Chạy khi PM handoff scope mở lại + baseline mới; retest cập nhật **cùng TR canonical**, tăng version, giữ lịch sử Fail/Blocked cũ.

## 10. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | Lập TP và thực thi lần đầu: 7 flow, 23 TC, ma trận AC-S21-01…17, môi trường PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0, browser desktop/mobile; ghi rõ UI Sprint 21 N/A | HANDOFF-S21-013 1.0; CONF 1.1; REV 1.3; DES/ADR 0.8; dev handoff |
| **1.1** | **2026-12-14** | **Draft/In Review — cập nhật kế hoạch cho scope mở lại, KHÔNG chạy test, KHÔNG đổi TR:** thêm flow F-08/F-09/F-10; thêm TC-S21-24…40 ánh xạ AC-S21-18/19/20 và AC-S21-08/10/13 viết lại + regression AC-02/03/04/05/06/07/11/12/13/14/15/16/17; thêm mục 6b (chi tiết TC: actor/flow/precondition/environment thật/steps/expected-vs-actual placeholder/evidence/status Not Run/severity nếu blocked), mục 11 (lệnh grep/build/scale/check-docs) và mục 12 (khẳng định không có PASS/FAIL, TR giữ 1.6). Giữ nguyên TC-01…23 và lịch sử 1.0. | **Chỉ thị người dùng phiên chính 2026-12-14** (PM chuyển tiếp; [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1) + [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.4** (block Reopen amendment); [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) 0.1; [BENCH-S21-002](../03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md) 0.1; [agent_qa.md](../../../../.agents/rules/agent_qa.md) |

## 11. Lệnh kiểm chứng (chạy khi có baseline/handoff mới)

> Các lệnh dưới là **kế hoạch**; tên service/profile/topic/plugin thay thế phải đối chiếu `docker-compose.yml`, `pom.xml` và handoff lúc chạy. Không tự bịa số liệu/ngưỡng. Mọi output lưu log vào `08_testing/evidence/` và nhúng TR.

> **Lệnh quét canonical (S21-077):** `bash scripts/qa/s21/s21_grep_evidence.sh <OUTPUT_DIR>` — script tái hiện được, gán nhãn từng hit vào bucket có tên. Sau option (b) + B5/B6, kỳ vọng `DATA_CALLSITE_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `DENY_PATTERN_CONTROL_COUNT>0` (A5/B6 control-plane deny — **không** phải call-site), `STRING_BASED_HIT_COUNT=0`, `EXEMPT_HIT_COUNT=0` (không exemption cho data access), `ALLOWLIST_PAYLOAD_FIELD_COUNT=1` (`plugin.json` `"name":"columns"` = payload field, ADR-S21-004 §14.1.8.3 dòng 11). Các lệnh grep thủ công dưới đây là đối chiếu bổ sung, **không** thay script.

**11.1 — Zero-REST data call-site (TC-S21-24), 4 root bắt buộc:**
```bash
cd D:/Projects/open-erp
grep -RInE --include='*.java' --include='*.ts' --include='*.html' --include='*.properties' \
  -e 'entity-write' -e 'cross-plugin-writes' -e '/api/v1/internal/' \
  -e 'EntityWriteProxyClient' -e 'FormEntityWriteClient' -e 'InternalWriteProxy' \
  src/backend plugins src/plugin-gateway src/frontend
```
**11.2 — Inventory HTTP client call-site để đối chiếu allowlist (TC-S21-24/25):**
```bash
grep -RInE --include='*.java' --include='*.ts' \
  -e '@RestClient' -e 'RestTemplate' -e 'WebClient' -e 'java.net.http.HttpClient' \
  -e 'fetch\(' -e '\.post\(' \
  src/backend plugins src/plugin-gateway src/frontend
# Negative probe từng endpoint checklist → kỳ vọng 404/410 hoặc absent
```
**11.3 — String-based data access = 0 (TC-S21-26):**
```bash
grep -RInE --include='*.java' \
  -e 'PluginSqlQuery' -e 'queryPage\(' -e 'createNativeQuery' \
  -e 'ResponseKey\.[A-Z_]+\("' -e 'select[[:space:]].*from[[:space:]]' \
  plugins src/backend src/plugin-gateway
```
**11.4 — Compile-time proof (TC-S21-27):**
```bash
mvn -f src/backend/pom.xml clean verify
mvn -f plugins/pom.xml clean verify
mvn -f src/plugin-gateway/pom.xml clean verify
grep -RInE --include='*.java' \
  -e 'extends PanacheRepository' -e 'extends PanacheEntity' -e 'interface .*Repository' plugins
```
**11.5 — Stateless / tenant state scan (TC-S21-30):**
```bash
grep -RInE --include='*.java' -e 'static .*[Tt]enant' -e 'ThreadLocal' \
  -e 'static .*[Cc]redential' -e 'ConcurrentHashMap.*[Tt]enant' \
  src/backend plugins src/plugin-gateway
```
**11.6 — Hạ tầng thật + replica + scale (TC-S21-28/29/31/32):**
```bash
npm run infra                                      # PostgreSQL primary + Redis
# bật replica/MinIO/Vault/Kafka theo profile trong docker-compose.yml (xác nhận ở handoff)
docker compose --profile <replica|minio|vault|kafka> up -d
# Kafka scale-out: partition >= consumer
kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic <outbox-topic>
kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group <plugin-group>
# Load test 1→N replica (ngưỡng chờ O-R21-05)
docker compose up -d --scale <service>=<N>
```
**11.7 — Docs (TC-S21-38):**
```bash
node D:/Projects/open-erp/.agents/skills/sdlc-workflow/scripts/check-docs.mjs \
  docs/sprints/sprint_21_plugin_direct_db/08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md
```

## 12. Khẳng định trạng thái (bản 1.1)

- **Chưa test case nào được chạy; không có kết quả PASS/FAIL nào trong bản 1.1.** Mọi Actual là placeholder; mọi TC mới là `Not Run`.
- `02_TR-S21-001_plugin_direct_db_qa.md` **giữ nguyên 1.6 (scope cũ)** — **không sửa ở bước này**; chỉ retest thật mới cập nhật cùng file lên version mới (1.7…) và giữ lịch sử 1.0–1.6.
- Không tạo Sprint 22; không tạo TR/report thứ hai; không tách ảnh khỏi TR; không sửa code/design/confirmation/rules; không ký duyệt hay tuyên bố DoD/Closure.
- Khi có handoff: chạy mục 11, điền Actual/evidence, cập nhật **cùng TR canonical**, ghi bug tách file nếu phát hiện, và báo PM verdict kèm rủi ro/giới hạn.
