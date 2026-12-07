# Xác Nhận Phạm Vi và Tiêu Chí Nghiệm Thu — Sprint 19: Gia Cố Nền Tảng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | CONF-S19-001 / Confirmation / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Owner-directed implementation (goal 2026-12-06) / 1.0 / 2026-12-06 — **không phải chữ ký khách hàng** |
| Owner / reviewer | `sdlc-ba` + Chủ dự án / Chưa có chữ ký; PM đối soát nguồn |
| Đầu vào | Goal trực tiếp của Chủ dự án trong phiên chính ngày 2026-12-06; baseline `develop` commit `e6be3e9d`; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) 0.1; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) 0.1; [BENCH-S19-001](../03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md) 0.1 |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) / `SOL-S19-001`, `ADR-S19-001..004`, `DES` Tranche 1 (chưa tạo) |

> [!IMPORTANT]
> **Owner-directed implementation — không phải chữ ký khách hàng.** Goal trực tiếp của Chủ dự án ngày 2026-12-06 và chỉ đạo Stop hook cùng ngày yêu cầu **thực thi 8 nhóm G1–G8 ngay trong phiên**, không dừng ở tài liệu. Vì vậy `CONF-S19-001` được chuyển sang `Owner-directed implementation` để mở code; **không** ghi "khách hàng đã ký", không tạo chữ ký giả. Các câu hỏi `Q1`–`Q14` được PM/Architect áp dụng quyết định mặc định dưới đây; nếu Chủ dự án đổi quyết định, cập nhật CONF, AC và thiết kế trước khi merge.

## 0. Quyết định mặc định theo Owner-directed implementation

| Mã | Quyết định áp dụng trong phiên | Hệ quả |
| :--- | :--- | :--- |
| Q1 | Chấp nhận breaking change có kiểm soát: shared singleton runtime theo major + Open Shadow DOM sau feature flag; plugin cũ giữ Light DOM trong giai đoạn chuyển tiếp | Triển khai `FEAT-59`; ít nhất 2 plugin mẫu; rollback Light DOM |
| Q2 | Database-per-Tenant theo tier: registry `SHARED/DEDICATED`, resolver datasource, migration path; ngưỡng cụ thể đo sau | Triển khai `FEAT-56`; không chuyển toàn bộ tenant |
| Q3 | Private registry: cấu hình `publishConfig`; nếu chưa có registry thật, dùng `npm pack` + Verdaccio local để test cài đặt | `@open-erp/cli` bỏ `private`; tạo `@open-erp/ui-sdk` |
| Q4 | RLS cho bảng tenant-scoped; runtime role `openerp_app` non-owner/`NOBYPASSRLS`; **không dùng BYPASSRLS trần**; platform/job role phải có policy/GUC tường minh và được đặt tên | `FEAT-54`; test cross-tenant; whitelist platform có review |
| Q5 | PgBouncer transaction pooling, self-hosted compose/K8s; PostgreSQL replica dựng bằng Docker Compose cho test | `FEAT-55`; test read/write thật |
| Q6 | Tách Plugin Data Gateway phần `PluginDataServiceGrpc` trước; giữ contract cũ | `FEAT-57`; Core proxy tương thích |
| Q7 | Transactional Outbox + Kafka producer, retry/backoff + DLQ; local bật profile Kafka khi test | `FEAT-58`; OTP/email sau commit |
| Q8 | PDF cho phép adapter WASM/server fallback; không lưu mật khẩu; giới hạn tệp cấu hình | `FEAT-63`; encrypted PDF có thông báo kiểm soát |
| Q9 | Trình duyệt mục tiêu Chrome/Edge hiện đại; fallback main-thread khi thiếu OffscreenCanvas | `FEAT-63`; test dual-mode |
| Q10 | CI Playwright + smoke K8s/OCI bằng KinD/k3s/registry nội bộ; nếu môi trường thiếu, ghi blocker và giữ script/manifest | `FEAT-64`; không tuyên bố PASS phần chưa chạy |
| Q11 | OpenTelemetry tracing với `trace_id`, `tenant_id`, `plugin_key`, `query_id`; exporter cấu hình theo môi trường | `FEAT-64`; span không PII |
| Q12 | Giữ thứ tự Tranche 1 → 2 → 3; trong phiên này thực thi theo dependency G1/G2/G6 → G3/G4 → G5/G7/G8 | Không đảo gate |
| Q13 | Node theo engines của Angular 22 trong lockfile; pin `.nvmrc` và đồng bộ root/Web/Mobile/CLI | `TASK-569` |
| Q14 | Mobile List State: shared lib + một màn hình đại diện trong phiên; phần còn lại theo lộ trình | `REFACTOR-2`; QA Mobile 390x844 |

## 1. Confirmation Checklist theo 8 nhóm

| Nhóm | Nội dung cần xác nhận | Tài liệu nguồn | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| G1 | Phạm vi RLS, `TenantBaseEntity`, tenant GUC, ngoại lệ auth/platform, role bypass | RAW mục 2.1; ANL US-S19-01; Q4 | Owner-directed decision applied | Applied — Owner-directed; 24/24 targeted backend tests PASS trên PostgreSQL thật; role runtime/independent review production Pending
| G2 | Read/write datasource, PgBouncer transaction pooling, ngưỡng Database-per-Tenant | RAW mục 2.2; ANL US-S19-02; Q2, Q5 | Owner-directed decision applied | Applied — read/write datasource, replica streaming, PgBouncer transaction pooling PASS; dedicated DB resolver mới, chưa route JPA
| G3 | Phạm vi tách Plugin Data Gateway, contract, SLO, scale | RAW mục 2.3; ANL US-S19-03; Q6 | Owner-directed decision applied | Applied — module `src/plugin-gateway` + 4/4 gRPC tests PASS; deploy/scale thật chưa chạy
| G4 | Outbox, Kafka, retry/DLQ, cache invalidation, mail/OTP | RAW mục 2.4; ANL US-S19-04; Q7 | Owner-directed decision applied | Applied — outbox/retry/DLQ/cache contract có code/test; Kafka production và cache subscriber QA Pending
| G5 | Shared MFE runtime, Open Shadow DOM, CSS variables, breaking change | RAW mục 2.5; ANL US-S19-05; Q1 | Owner-directed decision applied | Applied sau feature flag — shared runtime/Shadow DOM build PASS; dual-mode browser QA Pending
| G6 | List State, route-change payload, ErrorCode enum, `#id`, Node, package | RAW mục 2.6; ANL US-S19-06; Q3, Q13, Q14 | Owner-directed decision applied | Applied — List State/route v2/ErrorCode/Node/pack PASS; 1.274 mount consumer thiếu `#id` là backlog REFACTOR-3
| G7 | PDF mã hóa, ngưỡng tệp lớn, worker/WASM/server fallback, font | RAW mục 2.7; ANL US-S19-07; Q8, Q9 | Owner-directed decision applied | Applied một phần — worker/adapters/build PASS; WASM/server decryptor thật và mobile chưa kiểm
| G8 | Playwright dual-mode, smoke K8s/OCI, OpenTelemetry | RAW mục 2.8; ANL US-S19-08; Q10, Q11 | Owner-directed decision applied | Partial — Playwright harness 12 PASS, OCI push/pull PASS; K8s deploy BLOCKED, OTel config cần sửa key

## 2. Phạm vi

### 2.1. Trong phạm vi

| Tranche | Hạng mục | Nhóm | Điều kiện mở khóa |
| :--- | :--- | :--- | :--- |
| 1 | RLS + `TenantBaseEntity` + tenant GUC; Read/Write datasource + PgBouncer; List State `@shared` + `op:route-change` v2; `ErrorCode` enum | G1, G2 (một phần), G6 (một phần) | CONF được ký; Q4, Q5, Q12 có câu trả lời; ADR/DES Tranche 1 được review |
| 2 | Plugin Data Gateway độc lập; Transactional Outbox + Kafka retry/DLQ + cache invalidation `plugin-sdk`; API `#id` shared component; đồng bộ Node; phát hành `@open-erp/cli`/`@open-erp/ui-sdk` | G3, G4, G6 (phần còn lại) | Tranche 1 QA Pass; Q3, Q6, Q7 có câu trả lời; SOL/ADR được review |
| 3 | Database-per-Tenant cho tenant lớn; shared MFE runtime + Open Shadow DOM; PDF worker/WASM/server fallback; Playwright dual-mode + smoke K8s/OCI + OpenTelemetry | G2 (phần còn lại), G5, G7, G8 | Tranche 2 QA Pass; Q1, Q2, Q8, Q9, Q10, Q11 có câu trả lời; hạ tầng CI/registry/OTel sẵn sàng |

### 2.2. Ngoài phạm vi

1. Thay đổi scope/AC của Sprint 17 và Sprint 18; chỉ kế thừa contract sau khi Sprint 19 có kết quả.
2. Tính năng nghiệp vụ mới hoặc thiết kế lại toàn bộ giao diện ngoài phạm vi chuẩn hóa.
3. Chuyển toàn bộ plugin sang Shadow DOM trong một lần; chỉ làm theo feature flag và lộ trình.
4. Multi-region, DR toàn cầu, tối ưu chi phí cloud, thay đổi nhà cung cấp hạ tầng.
5. Unit test frontend `.spec.ts` (dự án cấm); chỉ dùng E2E browser.
6. Tạo test report thứ hai ngoài `TR-S19-001`.

### 2.3. Phần chưa làm trong bản này

- Chưa có câu trả lời chính thức của Chủ dự án cho `Q1`-`Q14`; các quyết định mặc định đang áp dụng theo Owner-directed implementation (Mục 0).
- Đã có `SOL-S19-001`, `SOL-S19-002`, `ADR-S19-001..004` và `DES` Tranche 1 ở trạng thái **Implementation Baseline (Self-reviewed) 1.0**; reviewer kỹ thuật độc lập vẫn Pending.
- Đã có 36 item trong `07_items/`; `TP-S19-001`, `TR-S19-001` và `REV-S19-001` vẫn Pending.
- Chưa xác minh cấu hình mailer production, phiên bản PostgreSQL production, danh sách plugin dùng MFE thực tế, kích thước bundle production, CI platform và registry OCI thật.
- Chưa có số liệu production về số tenant, dung lượng, QPS để đặt ngưỡng Database-per-Tenant; mới có resolver và sample dedicated database.
- Các blocker K8s/OTel/registry/WASM decrypt được ghi tại handoff và `TR-S19-001`; không tuyên bố PASS cho phần chưa chạy.

## 3. Tiêu chí nghiệm thu chính thức

**Quy ước ưu tiên:** P0 = bắt buộc, chặn mở tranche; P1 = bắt buộc trong tranche; P2 = quan trọng, có thể điều chỉnh thứ tự trong tranche nếu Chủ dự án đồng ý. Ưu tiên AC không thay severity của item (PM quản lý). Mọi AC được kiểm chứng theo luồng nghiệp vụ, không kiểm tra chức năng rời rạc.

### 3.1. G1 — Cô lập dữ liệu Core (US-S19-01)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-01 | Bật RLS cho 100% bảng Core tenant-scoped trong danh mục chốt tại DES-DB-S19-001. Với role runtime không phải owner (hoặc dùng `FORCE ROW LEVEL SECURITY`), trên dữ liệu seed 2 tenant A/B: truy vấn không set tenant GUC trả 0 dòng; set GUC A chỉ trả dữ liệu A; `INSERT` dòng mang `tenant_id` B bị từ chối. Kiểm chứng bằng test JUnit 5 + RestAssured trên PostgreSQL thật. | US-S19-01 / G1 | 1 | P0 | N/A (backend) |
| AC-S19-02 | Mọi request Core đã xác thực tenant đặt tenant GUC trong transaction hiện tại bằng `SET LOCAL` hoặc `set_config(..., true)`. Sau commit/rollback, connection trả pool không còn GUC; hai request liên tiếp dùng lại cùng connection không rò dữ liệu. Request thiếu tenant (trừ endpoint auth/platform được whitelist) trả lỗi 4xx theo `ErrorCode` enum và không chạy truy vấn dữ liệu tenant. | US-S19-01 / G1 | 1 | P0 | N/A (backend) |
| AC-S19-03 | Có cơ chế bắt buộc `tenant_id` cho entity tenant-scoped mới (`TenantBaseEntity` hoặc tương đương được DES chốt). Test kiến trúc quét entity/migration phát hiện entity/bảng thiếu `tenant_id` và làm build fail; danh sách ngoại lệ platform-global nằm trong cấu hình có review, không hardcode rải rác. | US-S19-01 / G1 | 1 | P0 | N/A (backend) |
| AC-S19-04 | Danh sách ngoại lệ auth/platform được liệt kê và kiểm chứng: bảng platform-global không bị policy tenant; nếu có role bypass thì chỉ dùng cho job platform được đặt tên. Test chứng minh request tenant thường không dùng bypass và không đọc được bảng dữ liệu của tenant khác. | US-S19-01 / G1 | 1 | P0 | N/A (backend) |

### 3.2. G2 — Read/Write datasource, PgBouncer và Database-per-Tenant (US-S19-02)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-05 | Quarkus cấu hình read datasource và write datasource độc lập; mọi thao tác ghi dùng write; health check báo riêng primary/replica. Test trên PostgreSQL thật (bật replica profile nếu môi trường có) chứng minh ghi vào primary và đọc được từ replica. | US-S19-02 / G2 | 1 | P0 | N/A (hạ tầng) |
| AC-S19-06 | Danh sách API đọc được chỉ định dùng read datasource. Với thao tác ghi ngay trước đó, API đọc trả dữ liệu mới theo chính sách read-your-writes (đọc primary trong cửa sổ chờ hoặc cơ chế tương đương); test end-to-end trên PostgreSQL thật, không có dữ liệu cũ gây sai nghiệp vụ. | US-S19-02 / G2 | 1 | P1 | N/A (hạ tầng) |
| AC-S19-07 | PgBouncer transaction pooling chạy trước PostgreSQL trong môi trường deploy. Ứng dụng không dùng session state ngoài transaction (`SET` session, prepared statement session-scoped, advisory lock session-scoped). Smoke test qua PgBouncer với 2 transaction liên tiếp và 2 tenant; tài liệu hóa pool mode và tham số. | US-S19-02 / G2 | 1 | P0 | N/A (hạ tầng) |
| AC-S19-08 | Có mô hình tier tenant (`SHARED`/`DEDICATED`) và route datasource tương ứng. Tenant `DEDICATED` dùng database riêng theo runbook provisioning/backup/health; test trên một tenant mẫu; tiêu chí chuyển tier được ghi trong ADR. | US-S19-02 / G2 | 3 | P1 | N/A (hạ tầng) |

### 3.3. G3 — Plugin Data Gateway (US-S19-03)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-09 | Plugin Data Gateway là service/deployment riêng, stateless và scale được ít nhất 2 replica. Plugin-sdk trỏ tới Gateway qua cấu hình, không hardcode URL; không có state cục bộ ảnh hưởng correctness. | US-S19-03 / G3 | 2 | P0 | N/A (backend) |
| AC-S19-10 | Gateway xác thực service identity và lấy tenant từ service token; từ chối `tenant_id` trong query payload; khi cấu hình cho phép metadata, tenant phải khớp mTLS role. Giữ nguyên idempotency và 4 khuôn mẫu lỗi hiện có. Test cross-tenant, token hết hạn và quyền descriptor. | US-S19-03 / G3 | 2 | P0 | N/A (backend) |
| AC-S19-11 | Scale hoặc restart Gateway không làm mất phiên plugin đang chạy; lỗi Gateway không làm sập API Core (degrade/circuit). Test dừng 1 replica trong lúc có request và kiểm tra phục hồi. | US-S19-03 / G3 | 2 | P1 | N/A (backend) |
| AC-S19-12 | Contract gRPC tương thích ngược trong cùng major: plugin build bằng SDK cũ chạy với Gateway mới và ngược lại; có test 2 phiên bản và tài liệu migration. | US-S19-03 / G3 | 2 | P0 | N/A (backend) |

### 3.4. G4 — Outbox, Kafka và cache invalidation (US-S19-04)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-13 | Outbox record được ghi cùng transaction DB với nghiệp vụ. Rollback thì không có event; commit thì có đúng một event. Kiểm chứng bằng test PostgreSQL thật (rollback và commit). | US-S19-04 / G4 | 2 | P0 | N/A (backend) |
| AC-S19-14 | Relay publish Kafka at-least-once có retry/backoff; sau ngưỡng lỗi chuyển DLQ/DLT; consumer idempotent theo `event_id`/`idempotency_key`. Test gửi trùng không tạo hiệu ứng hai lần; có metric/log backlog và DLQ. | US-S19-04 / G4 | 2 | P0 | N/A (backend) |
| AC-S19-15 | Email OTP/welcome và thông báo không gửi trong transaction DB; phát qua outbox/async sau commit; OTP Redis chỉ hiệu lực sau khi nghiệp vụ commit. Test rollback không gửi mail, commit gửi đúng một lần; cấu hình mailer cho profile test được xác nhận tường minh. | US-S19-04 / G4 | 2 | P1 | N/A (backend) |
| AC-S19-16 | Cache invalidation event phát từ Gateway/plugin-sdk mang `tenant_id` và namespace/key; plugin subscribe và chỉ invalidate cache tenant mình. Test 2 tenant không xóa chéo cache. | US-S19-04 / G4 | 2 | P1 | N/A (backend) |

### 3.5. G5 — Shared runtime và Shadow DOM (US-S19-05)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-17 | Host chia sẻ singleton Angular runtime cho plugin cùng major qua shared scope; hai plugin cùng major chạy đồng thời không nạp runtime trùng; plugin khác major bị từ chối với mã lỗi i18n. Kiểm chứng bằng build và chạy thực tế. | US-S19-05 / G5 | 3 | P1 | N/A (build/runtime) |
| AC-S19-18 | Khi plugin khai báo `isolation=shadow`, host mount Open Shadow DOM: CSS plugin không rò ra host và ngược lại; theme truyền qua CSS variables; slot/event bridge hoạt động theo hợp đồng. Kiểm chứng Desktop >= 1280px và Mobile 390x844px, 0 `console.error`. | US-S19-05 / G5 | 3 | P1 | Desktop + Mobile |
| AC-S19-19 | Plugin cũ dùng Light DOM vẫn chạy trong giai đoạn chuyển tiếp qua feature flag; rollback về Light DOM không mất dữ liệu và không đổi route. Tài liệu hóa breaking change và điều kiện bỏ flag. | US-S19-05 / G5 | 3 | P0 | Desktop + Mobile |

### 3.6. G6 — List State, route-change, ErrorCode, `#id`, Node, package (US-S19-06)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-20 | List State dùng chung `@shared` cho Web, Mobile và plugin với hợp đồng `filter`/`sort`/`page`/`pageSize`/`mode`/`id`. URL là nguồn sự thật, đồng bộ hai chiều; F5, Back, Forward giữ trạng thái trên Desktop và Mobile; 0 `console.error`. | US-S19-06 / G6 | 1 | P0 | Desktop + Mobile |
| AC-S19-21 | Payload `op:route-change` v2 có `version`, `pluginKey`, `path`, `query`, `params`; host validate/sanitize trước khi điều hướng. Plugin cũ gửi `{ path }` vẫn được chấp nhận trong giai đoạn chuyển tiếp. Test navigation kèm query và path lạ. | US-S19-06 / G6 | 1 | P0 | Desktop + Mobile |
| AC-S19-22 | `ErrorCode` là enum Java ở Core và plugin-sdk, đồng bộ 1-1 với enum TypeScript; API trả code `UPPER_SNAKE_CASE` đúng 4 khuôn mẫu. Build/test fail nếu Java và TypeScript lệch; không còn hằng String làm `ErrorCode`. | US-S19-06 / G6 | 1 | P0 | N/A (backend/build) |
| AC-S19-23 | Mọi shared component trong danh sách chốt có input `buttonId`/`panelId`/`inputId` forward xuống đúng một phần tử native; QA chọn được bằng `#id` trên Desktop và Mobile. Component chưa hỗ trợ được liệt kê kèm lộ trình. | US-S19-06 / G6 | 2 | P1 | Desktop + Mobile |
| AC-S19-24 | Node version đồng bộ giữa root, CLI và lockfile; có `.nvmrc` hoặc `.node-version` và `engines` khớp; CI dùng đúng version; `npm ci` pass cho Web, Mobile và CLI. | US-S19-06 / G6 | 2 | P1 | N/A (build/CI) |
| AC-S19-25 | `@open-erp/cli` và `@open-erp/ui-sdk` publish được lên private registry; cài từ registry và chạy được; package có `version`/`publishConfig`; CLI không còn `private: true`; có tài liệu release. | US-S19-06 / G6 | 2 | P1 | N/A (release) |

### 3.7. G7 — PDF mã hóa và tệp lớn (US-S19-07)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-26 | PDF render chạy trong Web Worker + OffscreenCanvas khi trình duyệt hỗ trợ; main thread không bị block; có fallback main-thread khi không hỗ trợ. Test với tệp lớn và đo phản hồi UI. | US-S19-07 / G7 | 3 | P1 | Desktop + Mobile |
| AC-S19-27 | PDF mã hóa: người dùng nhập mật khẩu, giải mã trong worker hoặc server fallback theo quyết định Q8; sai mật khẩu trả lỗi i18n chuẩn; mật khẩu không lưu, không log, không telemetry. Test tệp mã hóa. | US-S19-07 / G7 | 3 | P0 | Desktop + Mobile |
| AC-S19-28 | Ngưỡng tệp lớn có cấu hình (giá trị do Q8 quyết định); luồng xử lý có tiến trình/hủy và không treo UI; test tệp vượt ngưỡng qua worker/WASM/server fallback; giới hạn 25 MB cũ được thay bằng cấu hình và thông báo i18n. | US-S19-07 / G7 | 3 | P1 | Desktop + Mobile |

### 3.8. G8 — E2E, smoke deploy và tracing (US-S19-08)

| AC | Tiêu chí nghiệm thu | Truy vết | Tranche | Ưu tiên | Desktop/Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S19-29 | Playwright có ít nhất 2 project: Desktop >= 1280px và Mobile 390x844px; selector chỉ dùng `#id` ổn định; 0 `console.error`; ảnh nghiệm thu nhúng trong `TR-S19-001` (không tạo test report thứ hai). | US-S19-08 / G8 | 3 | P0 | Desktop + Mobile |
| AC-S19-30 | CI smoke build image, push/pull OCI registry thật, deploy lên K8s test và kiểm tra rollout/health; pipeline fail nếu lỗi; log/artefact được lưu. | US-S19-08 / G8 | 3 | P1 | N/A (CI) |
| AC-S19-31 | OpenTelemetry propagate context qua HTTP, gRPC và Kafka; span có `tenant_id` nhưng không có PII; sampling cấu hình được; kiểm chứng bằng backend OTel đã chọn. | US-S19-08 / G8 | 3 | P1 | N/A (observability) |
| AC-S19-32 | Cấu hình `%test` được rà soát và tài liệu hóa: deployer/image-builder `noop` chỉ dùng cho unit/integration và không dùng chứng minh deploy; smoke test K8s/OCI chạy ngoài `noop`; mailer profile test được đặt mock/giả tường minh, không phụ thuộc SMTP ngoài; không test nào gửi mail thật. | US-S19-08 / G8 | 3 | P2 | N/A (config/CI) |

## 4. Yêu cầu phi chức năng

| Mã | Nhóm | Yêu cầu | Cách kiểm chứng |
| :--- | :--- | :--- | :--- |
| NFR-S19-01 | Tenant isolation | 0 dòng dữ liệu chéo tenant trong test; thiếu tenant context phải fail-closed; mọi truy cập platform có audit | Test cross-tenant, test thiếu GUC, review audit |
| NFR-S19-02 | Hiệu năng | Không đặt ngưỡng số khi chưa có baseline; DES phải đo baseline và đặt ngưỡng cho API list, RLS, Gateway; không chấp nhận suy giảm không giải thích được | Benchmark trước/sau trên PostgreSQL thật |
| NFR-S19-03 | Sẵn sàng | Gateway scale >= 2 replica; RLS/backfill có kế hoạch rollout không downtime hoặc cửa sổ bảo trì rõ; rollback có kiểm chứng | Smoke deploy, test rollback, runbook |
| NFR-S19-04 | Bảo mật | Không log mật khẩu/token/PII; PDF password không lưu; service token scoped; secret lấy từ secret manager | Review code, log scan, test bảo mật |
| NFR-S19-05 | Quan sát | Trace/metric/log có `tenant_id` (không PII); cảnh báo backlog outbox/DLQ, replication lag, pool exhaustion | Kiểm tra dashboard/alert, trace mẫu |
| NFR-S19-06 | Tương thích Web/Mobile | Desktop >= 1280px và Mobile Ionic 390x844px; `overflow = 0`, touch target >= 40px, safe-area; 0 `console.error` | QA Dual-Mode theo TR canonical |
| NFR-S19-07 | Migration/rollback | Migration RLS/backfill có script rollback; feature flag cho Shadow DOM/PDF; backup trước thay đổi lớn | Review migration, test rollback |
| NFR-S19-08 | Vận hành | Runbook cho PgBouncer, Kafka DLQ, tenant DEDICATED, registry/CI, OTel | Review runbook, diễn tập |
| NFR-S19-09 | Kiểm thử | Backend test trên PostgreSQL/Redis thật, cấm H2; frontend chỉ E2E browser; một TR canonical | Kiểm tra cấu hình test và TR |
| NFR-S19-10 | UI standards | 100% i18n, Zero-Emoji, `#id` ổn định, route-driven state, không modal lạm dụng | QA theo checklist UI/UX |

## 5. Câu hỏi cần Chủ dự án quyết định

| Mã | Chủ đề | Phương án | Đề xuất của BA | Phản hồi của Chủ dự án |
| :--- | :--- | :--- | :--- | :--- |
| Q1 | Chấp nhận breaking change Shadow DOM/shared runtime | (A) Chấp nhận, có feature flag và giai đoạn chuyển tiếp Light DOM/Shadow DOM. (B) Chỉ áp dụng cho plugin mới. (C) Chưa làm trong Sprint 19. | (A) có flag, plugin cũ giữ Light DOM đến khi migrate | Chưa có - Pending |
| Q2 | Ngưỡng và lộ trình Database-per-Tenant | (A) Theo tiêu chí kỹ thuật cụ thể (dung lượng/QPS/SLA). (B) Chỉ khi khách trả phí dedicated. (C) Chưa làm. | (B) kèm tiêu chí kỹ thuật; số cụ thể do Chủ dự án quyết | Chưa có - Pending |
| Q3 | Registry và phạm vi package `@open-erp/cli`, `@open-erp/ui-sdk` | (A) Private registry nội bộ (Nexus/Artifactory/GitHub Packages). (B) npm private scope. (C) Chưa phát hành. | (A) hoặc (B) theo hạ tầng hiện có; cần chốt quyền publish | Chưa có - Pending |
| Q4 | Phạm vi RLS và ngoại lệ auth/platform | (A) Tất cả bảng tenant-scoped + role riêng/FORCE + whitelist platform. (B) Chỉ bảng mới. (C) Chỉ plugin. | (A), whitelist được review và test | Chưa có - Pending |
| Q5 | PgBouncer managed hay self-hosted | (A) Managed. (B) Self-hosted trong K8s. (C) Chưa dùng. | (B) cho hiện tại; (A) nếu có cloud phù hợp | Chưa có - Pending |
| Q6 | Phạm vi Plugin Data Gateway | (A) Chỉ `PluginDataServiceGrpc`. (B) Cả internal proxy/fanout. (C) Không tách. | (A) trước, mở rộng (B) sau khi ổn định | Chưa có - Pending |
| Q7 | Kafka production và DLQ/retention | (A) Bắt buộc, managed. (B) Bắt buộc, self-hosted. (C) Chỉ outbox nội bộ, chưa Kafka. | (A) hoặc (B) tùy hạ tầng; phải có người vận hành DLQ | Chưa có - Pending |
| Q8 | PDF mã hóa, lưu mật khẩu, ngưỡng tệp | (A) Chỉ client-side, không lưu mật khẩu, ngưỡng mới do owner chốt. (B) Cho phép server fallback, upload theo policy. (C) Giữ 25 MB và thông báo. | (A) mặc định; (B) chỉ khi có policy dữ liệu rõ | Chưa có - Pending |
| Q9 | Trình duyệt mục tiêu cho OffscreenCanvas | (A) Chrome/Edge >= 2 phiên bản gần nhất. (B) Thêm Safari/Firefox. (C) Tất cả trình duyệt phổ biến. | (A) + fallback main-thread cho trình duyệt khác | Chưa có - Pending |
| Q10 | CI runner, cluster K8s test, registry OCI | (A) GitHub Actions + GHCR + kind. (B) GitLab CI + registry nội bộ + k3d. (C) Jenkins. | Theo hạ tầng hiện có; cần chốt trước Tranche 3 | Chưa có - Pending |
| Q11 | OTel backend, sampling, retention | (A) Tempo/Jaeger self-hosted. (B) Vendor OTLP. (C) Chưa bật production. | (A) + sampling theo môi trường, tail sampling cho lỗi | Chưa có - Pending |
| Q12 | Thứ tự tranche và tiêu chí nghiệm thu | (A) Giữ như reading guide. (B) Đổi thứ tự G4 trước G3. (C) Gộp T1 và T2. | (A) | Chưa có - Pending |
| Q13 | Phiên bản Node chuẩn | (A) Node 22 LTS. (B) Node 24 LTS. (C) Giữ `>=20`. | (B) nếu dependency tương thích; nếu không (A) | Chưa có - Pending |
| Q14 | Phạm vi Mobile cho List State | (A) Hợp đồng chung + 1 màn hình Mobile đại diện trong T1, phần còn lại T2. (B) Tất cả màn hình Mobile trong T1. (C) Web trước, Mobile T2. | (A) | Chưa có - Pending |

## 6. Gate

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Owner-directed implementation** | Chủ dự án (goal 2026-12-06) + Stop hook | `CONF-S19-001` 1.0; không phải chữ ký khách hàng |
| Design ready | **Implementation Baseline (Self-reviewed)** | Architect self-review + PM | SOL/ADR/DES sẽ cập nhật baseline; reviewer độc lập vẫn Pending |
| QA sign-off | Pending | QA | Chưa có TP/TR |
| PM đánh giá DoD | Pending | PM | Chưa có |
| Customer acceptance | Pending | Chủ dự án | Chưa có chữ ký |
| Closure | Pending | PM sau nghiệm thu | Chưa có |

> Không tự ký thay Chủ dự án. Mọi thay đổi scope/AC sau này phải ghi rõ người, thời điểm, nội dung, phiên bản và chỉ xác nhận phần thay đổi.

## 7. Điều kiện chuyển sang Architect/Developer

1. PM/Architect áp dụng quyết định mặc định tại Mục 0 theo owner-directed implementation; ghi rõ đây không phải chữ ký.
2. PM cập nhật reading guide/gate; Architect chốt `DES` sang **Implementation Baseline (Self-reviewed)**.
3. Developer chỉ code khi `CONF` owner-directed và `DES` implementation baseline đã ghi; mọi thay đổi scope/AC sau đó phải có xác nhận của Chủ dự án.
4. Architect review lại các điểm C-S19-01..12 tại RAW mục 3 và ghi quyết định thực tế vào baseline.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.9 | 2026-12-06 | Bản đề xuất scope/AC, 32 AC, 14 câu hỏi, gate Pending | BA soạn từ RAW/ANL/BENCH; chưa có chữ ký Chủ dự án |
| 1.0 | 2026-12-06 | Chuyển sang Owner-directed implementation để thực thi 8 nhóm; bổ sung quyết định mặc định Q1–Q14 | Chủ dự án goal 2026-12-06 + Stop hook yêu cầu thực thi; **không phải chữ ký khách hàng** |
