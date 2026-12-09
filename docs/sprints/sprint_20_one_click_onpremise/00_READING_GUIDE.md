# Sprint 20 Reading Guide — One-click On-Premise cho Công ty nhỏ (Single-Company Edition)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | READ-S20-001 / Reading guide / Sprint 20 — `sprint_20_one_click_onpremise` |
| Trạng thái / phiên bản / cập nhật | **CLOSED hoàn toàn — PR #170 MERGED (merge commit `ac04433e`, merged by `min3rd`, 2026-12-09); local acceptance scope D4; không còn việc mở** / **2.2** / 2026-12-09 |
| Owner / reviewer | `sdlc-pm` / Chưa review độc lập |
| Đầu vào | Yêu cầu trực tiếp của người dùng ngày 2026-12-07 (nguyên văn tại `01_raw_notes/01_RAW-S20-001`); baseline `develop` commit `8281238e`, working tree sạch tại thời điểm mở sprint |
| Đọc trước / đọc tiếp | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../.agents/rules/documentation_standards.md) / [RAW-S20-001](./01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md) |

## 1. Mục tiêu Sprint 20

Hiện trạng triển khai open-erp được thiết kế cho mô hình **multi-tenant SaaS** và môi trường phát triển đầy đủ. Khi triển khai cho **một công ty duy nhất** tại chỗ (on-premise), cấu trúc này phình to về số container, RAM, số bước cấu hình và số thành phần bắt buộc. Sprint 20 tạo ra một **gói triển khai on-premise tinh gọn, cài bằng một lệnh** cho công ty nhỏ, đồng thời **không phá vỡ** kiến trúc multi-tenant SaaS, ranh giới Core/Plugin, chính sách PostgreSQL/Redis thật và quy trình migration/backup.

Kết quả mong đợi:

1. Một lệnh cài duy nhất trên một máy chủ Linux đã có Docker Engine + Docker Compose plugin.
2. Topology mặc định tối thiểu: reverse proxy, web, backend, plugin runtime cần thiết, PostgreSQL, Redis; Kafka/MongoDB/Read-Replica/MinIO/PgBouncer/ClamAV **tắt mặc định**.
3. Chế độ triển khai **single-company** tạo đúng một tenant và một quản trị viên, ẩn nghiệp vụ quản trị đa tenant khỏi người dùng thường nhưng vẫn giữ khả năng hỗ trợ kỹ thuật.
4. Trong `SINGLE_COMPANY`, plugin **nạp in-process cùng Core** (không container/plugin); `SAAS` giữ nguyên plugin-container, gateway và mTLS.
5. Có backup, restore, upgrade, rollback và chẩn đoán sự cố ngay trong gói on-premise.
6. Tài liệu triển khai/vận hành cập nhật, có bằng chứng QA trên máy ảo sạch (8 vCPU/16 GB/160 GB, ≤100 user/≤25 đồng thời).

### 1.1. Cách hiểu mục tiêu "một khối triển khai" (chốt 2026-12-07)

Mục tiêu là **một artifact backend duy nhất** (một Quarkus runner chứa Core + toàn bộ plugin cần dùng, build-time composition) và **một artifact web** (một web dist/shell + UI asset của plugin), thay vì mỗi plugin là một container/service riêng như `SAAS`. **Không** phải "một container duy nhất chứa cả PostgreSQL/Redis": hạ tầng phụ trợ vẫn là container riêng trong on-prem stack, đúng topology 4–5 container tại `CONF-S20-001` AC-S20-02 (PostgreSQL, Redis, backend bundle, web, proxy tùy chọn).

Cách hiểu này khớp Q3/AC-S20-06 và không mở scope mới; phần còn thiếu là **production hóa** shared runner (hiện mới có spike 6/9 plugin), web bundle on-prem, installer/topology/single-company/ops.

## 2. Phạm vi dự kiến (BA chốt tại CONF)

### 2.1. Trong phạm vi

| Nhóm | Nội dung |
| :--- | :--- |
| G1. Installer | Một entrypoint cài đặt (ví dụ `./install.sh` hoặc `openerp-onprem install`) gồm preflight, sinh secret, nạp/pull image, khởi chạy, health-gate, first-run và in thông tin truy cập. Hỗ trợ bundle offline. |
| G2. Topology tối thiểu | Docker Compose profile on-premise riêng; giới hạn RAM/CPU; dịch vụ nặng tắt mặc định; reverse proxy + TLS/domain; healthcheck và thứ tự phụ thuộc. |
| G3. Single-company mode | Cờ cấu hình triển khai (`SAAS` / `SINGLE_COMPANY` hoặc tương đương); seed đúng một tenant + admin; ẩn tenant switcher/quản trị đa tenant với người dùng thường; giữ tenant_id trong dữ liệu và RLS. |
| G4. Plugin runtime gọn | `SINGLE_COMPANY`: plugin nạp in-process cùng Core, không container/plugin, không image builder/registry; `SAAS`: giữ plugin-container. Vẫn giữ plugin là module/bundle độc lập, đăng ký Entity Registry và cô lập tenant. |
| G5. Vận hành | Backup/restore có kiểm chứng; upgrade có backup trước và health-gate; rollback; log/diagnostics bundle; migration guard. |
| G6. Tài liệu & QA | Deployment guide on-premise, operator runbook, cập nhật developer guide; QA cài trên VM sạch, đo thời gian/RAM/số container, kiểm tra end-to-end. |

### 2.2. Ngoài phạm vi

- Không thay thế gói Kubernetes cho khách lớn; K8s production giữ nguyên.
- Không thêm nghiệp vụ mới hoặc thay đổi scope Sprint 17/18.
- Không bán license/billing trong sprint này.
- Không đưa nghiệp vụ vào Core, không bỏ `tenant_id`, không dùng H2/in-memory DB.
- Không hạ cấp bảo mật (JWT, AES key, TLS, RLS) để đổi lấy sự đơn giản.

## 3. Hiện trạng cần thu gọn (khảo sát của PM, baseline `8281238e`)

| Khu vực | Hiện trạng | Hệ quả với một công ty |
| :--- | :--- | :--- |
| [docker-compose.yml](../../../docker-compose.yml) | Mặc định PostgreSQL + Redis; profile `dev` thêm backend, web, mobile, plugin-certs, catalog-system; backend mount `/var/run/docker.sock`; giới hạn RAM khai báo cộng dồn khoảng 4,3 GB. | Muốn có một bản chạy thật vẫn phải hiểu nhiều profile và container dev. |
| [local_setup_guide.md](../../07_deployment_guides/local_setup_guide.md) | `infra:full` ghi yêu cầu RAM 8 GB cho 8 dịch vụ; hướng dẫn dài, nhiều lệnh. | Không phù hợp người vận hành công ty nhỏ. |
| [docker-compose.prod.yml](../../../deployments/docker/docker-compose.prod.yml) | Chỉ định nghĩa `backend` + `web`; backend trỏ tới `postgres-primary`, `redis`, `kafka` nhưng các service này không có trong file. | Bản "prod" hiện không tự đứng một mình; chưa phải gói cài hoàn chỉnh. |
| Build image | `npm run build:images` dùng context repo root với [Dockerfile.backend](../../../deployments/docker/Dockerfile.backend) (`COPY .mvn/`, `COPY pom.xml`, `COPY src/`) và [Dockerfile.web](../../../deployments/docker/Dockerfile.web) (`npm ci`, `npm run build` tại root, copy `dist/openerp-web/browser`). Repo root không có `.mvn/`, `pom.xml`, `package-lock.json` hay `dist/openerp-web`. | Lệnh đóng gói image được tài liệu hướng dẫn có khả năng không chạy được; installer on-premise phải sửa luồng build/context trước khi tính là one-click. Cần Architect xác nhận và thiết kế lại. |
| [deployments/k8s/base](../../../deployments/k8s/base/kustomization.yaml) | Backend 2 replica × 1 GiB, web 2 replica, PgBouncer 2 replica; overlay production nâng backend lên 5 replica, web 3; Plugin Gateway 2 × 512 MiB; yêu cầu TLS secret và nhiều manifest. | Quá nặng và phức tạp cho một máy chủ on-premise. |
| Multi-tenant platform | Đăng ký doanh nghiệp tạo tenant; có platform SUPER_ADMIN, quota, lock/unlock, impersonation, tenant lifecycle, audit partition, RLS/GUC, Database-per-Tenant opt-in. | Một công ty vẫn phải đi qua mô hình nền tảng nhiều tenant. |
| Plugin runtime | `ProcessPluginRuntimeDeployer` hỗ trợ `docker`/`kubernetes`/`noop`; backend cần Docker socket; image builder đẩy lên registry; mỗi plugin container mặc định 512 MB. | Cần Docker-in-Docker/host socket, registry và image build ngay trên máy khách. |
| Bootstrap | Phải tự sinh JWT key, đặt AES key, bootstrap secret, email SUPER_ADMIN; chưa có first-run wizard. | Nhiều bước thủ công, dễ sai và khó rollback. |
| Vận hành | Chưa có lệnh backup/restore/upgrade/rollback hợp nhất cho on-premise; `TASK-560` (S19) còn backlog dashboard/staging restore. | Không đủ an toàn để bàn giao cho khách tự vận hành. |
| Tài liệu | Deployment guide hiện có mục Staging/Docker/K8s nhưng chưa có luồng one-click, single-company, offline, backup định kỳ. | Người nhận bàn giao phải suy luận từ tài liệu dev. |

### 3.1. Hiện trạng artifact bundle on-prem tại working tree (2026-12-08, sau D2)

PM và QA đã kiểm tra trực tiếp file, không suy từ item. Baseline `8281238e` + thay đổi chưa commit. Kết quả QA canonical: `TR-S20-001` 1.0 **FAIL**.

| Artifact | Hiện có | Phạm vi / giới hạn |
| :--- | :--- | :--- |
| `deployments/onprem/backend-bundle/{pom.xml,Dockerfile}` | Distribution production Core + 9 plugin `lib` + `fast-jar`; 9 plugin manifest/UI/migration; build PASS | Đã build/start local; còn `BUG-311` (private key trong artifact), `BUG-312`/`BUG-318` (secret dev), `BUG-315` (health read datasource 503) |
| `deployments/onprem/web-bundle/{Dockerfile,nginx.conf}` | Web image on-prem; 9 plugin UI dưới `META-INF/plugin-ui/<key>/` | Asset catalog 200; full 9 plugin browser E2E **Not Run** |
| `deployments/onprem/docker-compose.onprem.yml`, `proxy/nginx.conf.template` | 4 service mặc định + proxy profile `tls`; resource limits/volume/healthcheck; HTTPS template | Compose config PASS; full topology healthy/HTTPS **Not Run**; `*_FILE` chưa được backend đọc (`BUG-313`) |
| `scripts/onprem/*` | `install.mjs`, `bundle-images.mjs`, `backup.mjs`, `upgrade.mjs`, `doctor.mjs`, build/guard scripts | Dry-run/preflight/bundle/backup/doctor PASS một phần; Linux VM/air-gap/restore/upgrade N-1→N **Not Run** |
| `plugins/*/deploy/Dockerfile` | 9/9 plugin có Dockerfile (3 cũ + 6 mới TASK-578…583) | Build/health 9/9; SaaS 2-tenant/RLS/UI E2E **Not Run** |
| Chưa có / chưa đạt | `SINGLE_COMPANY` first-run API/migration/seed; UI ẩn tenant switcher/support mode; deployment guide/operator runbook/user guide; restore/upgrade thực tế; VM Linux 8 vCPU/16 GiB; air-gap; fix Critical/High `BUG-311…319` | G3 và phần lớn G6 chưa có; G1/G2/G4/G5 mới đạt một phần, QA **FAIL** |

**Kết luận gap:** "một backend runner + một web artifact" đã có artifact production build được, nhưng chưa đủ điều kiện bàn giao do Critical/High bảo mật/runtime và thiếu first-run/single-company/docs/VM. Đây là gap triển khai trong scope đã duyệt, không phải scope-change.

### 3.2. Kết quả D3 và QA retest 1.2 (2026-12-08)

Theo điều chỉnh phạm vi bằng chứng của người dùng phiên chính (`CONF-S20-001` 1.2 §4.3), D3 hoàn thiện **một lệnh cài local trên Windows 10 + Docker Desktop** và QA retest độc lập trong cùng `TR-S20-001`:

- Lệnh chính: `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"` → **exit 0, 454 giây**, web `http://localhost:8080` 200; rerun **16 giây**, `SECRETS_UNCHANGED=YES`.
- 4/4 container healthy (PostgreSQL, Redis, backend bundle, web), backend `/q/health/ready` 200, quan sát ~30 phút `RestartCount=0`.
- First-run tự tạo **1 tenant BUSINESS + 1 TENANT_ADMIN**, login 200; business/personal lần hai **403** + audit (trước first-run actor `SYSTEM`, sau first-run actor admin); setup/context 200.
- **9/9 plugin ACTIVE**, 9 schema `tenant_*_<plugin>` có bảng; ad-hoc uninstall/install 200/ACTIVE.
- Preflight local kiểm disk/port/clock/DNS, không chặn nhầm dev 5432/6379; backup/verify/tamper/restore/doctor/compose 4–5 service Pass.
- Backend test **7/7** trên PostgreSQL 16.16 + Redis 7.2 thật, không H2; `check-docs` exit 0; i18n/error-code OK.
- **Not Run** theo phạm vi local: VM Linux 8 vCPU/16 GiB/25 phiên, HTTPS/domain/cert thật, air-gap, upgrade/rollback N-1→N, restore máy sạch, SaaS 2-tenant/9-plugin container, browser Desktop/Mobile/ảnh, full backend suite, ca âm disk/clock.

**Kết luận:** QA `TR-S20-001` 1.2 **PASS — local acceptance scope**; PM `REV-S20-001` 1.2 **DoD MET local**; người dùng phiên chính xác nhận phạm vi local ngày 2026-12-08, `REV-S20-001` 1.3 ghi **Customer acceptance Approved** và **Sprint 20 CLOSED — local acceptance scope**. Các mục production `Not Run` là backlog hardening, không phải Critical/High.

**REOPENED — 2026-12-08 (hậu kiểm UI):** người dùng mở plugin sau cài local và báo **`PLUGIN_HOST_UNAVAILABLE`** cho mọi plugin. PM/QA tái hiện: `GET /api/v1/plugins/runtime/<plugin>/main.js?plugin_token=<JWT>` trả **414 Request-URI Too Large**; token JWT dài **4.307** ký tự, URI **4.381** > mặc định Vert.x `max-initial-line-length` **4.096**; config chưa set giới hạn này. Mở **`BUG-324` (High)**; `REV-S20-001` 1.4 **REOPENED**, PR #170 giữ mở. QA 1.2 chỉ test API/inventory nên bỏ sót browser navigation.

**D4 FIXED — CLOSED lại 2026-12-08:** Developer thêm `quarkus.http.limits.max-initial-line-length=16384` (Core + bundle), nginx buffer 16k, `log_format` dùng `$uri` + bỏ Referer, `proxy_max_temp_file_size 0`; rebuild backend/web image và redeploy. QA `TR-S20-001` **1.3**: cài sạch lại bằng một lệnh **73 s**, rerun **5 s**, 4/4 container healthy, first-run/login 1/1, 9/9 plugin ACTIVE; **browser Chromium mở 9/9 plugin**, asset `main.js` **200**, 9/9 màn hình render, **0 `PLUGIN_HOST_UNAVAILABLE`, 0 console.error**, mobile 390×844 overflow 0; log web/backend **0 `plugin_token=`/`eyJ`**; backend 7/7 test PostgreSQL/Redis thật; **11 ảnh nhúng TR §7.3**. `BUG-324` **Done (QA)**; `REV-S20-001` 1.5 **CLOSED — local acceptance scope (D4)**; 0 Critical/High/Medium/Low.

**MERGED — 2026-12-09:** người dùng xác nhận đã merge và yêu cầu đóng Sprint tại đây. GitHub xác minh **PR #170** `state=closed`, `merged=true`, `merged_by=min3rd`, `merged_at=2026-12-09T00:19:59Z`, merge commit **`ac04433ee482bff325b9cabc386cbd485f5bbae9`**; head `0a5924fd`; `origin/develop` chứa `001dc489` (D3), `b2a2e8cb` (closure docs), `ac04433e` (D4); remote `feature/sprint-20-one-click-onprem` đã xoá. **Sprint 20 CLOSED hoàn toàn — local acceptance scope (D4)**; `REV-S20-001` 1.6; không còn việc mở, không merge thêm.

## 4. Lộ trình đọc và bản đồ tài liệu

Khách hàng đọc 01–04 và 08–09. Developer đọc CONF, SOL/ADR, DES, item, QA/review. Người mới đọc [Developer Reading Guide](../../08_developer_guides/00_READING_GUIDE.md) trước.

| Thứ tự | ID | Link file | Nội dung/câu hỏi được giải đáp | Owner | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 00 | READ-S20-001 | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Mục tiêu, hiện trạng, lộ trình, gate, danh mục ID | PM | Draft 0.1 |
| 01.01 | RAW-S20-001 | [01_RAW-S20-001_onpremise_one_click_requirements.md](./01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md) | Nguyên văn yêu cầu, diễn giải, ràng buộc, giả định A-S20-01…07 | BA (PM ghi nhận gốc) | Draft 0.2 |
| 02.01 | ANL-S20-001 | [01_ANL-S20-001_onpremise_one_click_analysis.md](./02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) | P1–P8, US-S20-01…11, BR-S20-01…16, 18 edge case, 14 AC nháp, risk R-01…15 | BA | Draft 0.1 |
| 03.01 | BENCH-S20-001 | [01_BENCH-S20-001_onpremise_one_click_benchmarks.md](./03_benchmarks/01_BENCH-S20-001_onpremise_one_click_benchmarks.md) | Đối chuẩn Odoo, ERPNext/Frappe, GitLab Omnibus, Nextcloud AIO, Supabase, Metabase; 16 bài học | BA | Draft 0.1 |
| 04.01 | CONF-S20-001 | [01_CONF-S20-001_sprint_20_scope_and_ac.md](./04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) | 12 AC-S20-01…12, Q1–Q14, scope Approved 1.1 | BA + người dùng phiên chính | Approved 1.1 |
| 05.01 | SOL-S20-001 | [01_SOL-S20-001_onpremise_one_click_solution.md](./05_solutions/01_SOL-S20-001_onpremise_one_click_solution.md) | Giải pháp installer, topology, single-company, plugin in-process/container | Architect | Draft (Proposed) 1.0 — Self-reviewed |
| 05.02 | ADR-S20-001 | [02_ADR-S20-001_deployment_mode_single_company.md](./05_solutions/02_ADR-S20-001_deployment_mode_single_company.md) | Quyết định deployment mode `SAAS`/`SINGLE_COMPANY` | Architect | Proposed 1.0 |
| 05.03 | ADR-S20-002 | [03_ADR-S20-002_plugin_inprocess_vs_container.md](./05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) | Plugin in-process; D-01…D-07, verdict spike S1–S7, Design readiness | Architect | Proposed **1.1** — Self-reviewed; B-06 reviewer Pending |
| 05.04 | ADR-S20-003 | [04_ADR-S20-003_backup_restore_upgrade_migration_guard.md](./05_solutions/04_ADR-S20-003_backup_restore_upgrade_migration_guard.md) | Backup/restore/upgrade/migration guard | Architect | Proposed 1.0 |
| 06.01 | DES-ARCH-S20-001 | [01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md](./06_designs/architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) | Topology 4–5 container, installer, first-run, upgrade, rollback | Architect | Draft (Proposed) **1.1** — fanout secret, manifest checksum |
| 06.02 | DES-ARCH-S20-002 | [02_DES-ARCH-S20-002_plugin_inprocess_runtime.md](./06_designs/architecture/02_DES-ARCH-S20-002_plugin_inprocess_runtime.md) | Plugin in-process: build, filter, transport, lifecycle, health, D-01…D-07 | Architect | Draft (Proposed) **1.1** — §10 cập nhật theo spike |
| 06.03 | DES-DB-S20-001 | [01_DES-DB-S20-001_single_tenant_seed_migration_backup.md](./06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) | Seed tenant đơn, migration guard, backup/restore, không fork schema | Architect | Draft (Proposed) **1.1** — seeder checksum, S7 ordering caveat |
| 06.04 | DES-API-S20-001 | [01_DES-API-S20-001_first_run_health_diagnostics.md](./06_designs/api/01_DES-API-S20-001_first_run_health_diagnostics.md) | API first-run/setup, health, diagnostics, contract lỗi | Architect | Draft (Proposed) 1.0 |
| 06.05 | DES-UI-S20-001 | [01_DES-UI-S20-001_first_run_single_company.md](./06_designs/ui/01_DES-UI-S20-001_first_run_single_company.md) | First-run wizard, chế độ single-company, ẩn/hiện màn hình đa tenant | Architect | Draft (Proposed) 1.0 |
| 07 | FEAT/TASK | `07_items/` | `TASK-576` spike; `TASK-577…583` Dockerfile/pipeline; `FEAT-65…70` + `TASK-584…595` code on-prem; `BUG-311…323` | Developer | **D3 Done:** `FEAT-65…70`/`TASK-576…595` `Done (QA — 1.2)`; `BUG-311…323` `Done (QA)`; 0 Critical/High/Medium/Low mở; residual production hardening tại REV 1.2 §3 |
| 08.01 | TP-S20-001 | [01_TP-S20-001_sprint_20_test_plan.md](./08_testing/01_TP-S20-001_sprint_20_test_plan.md) | Test plan 16 TC, trace AC-S20-01…12, 10 flow | QA | 1.0, 2026-12-08 |
| 08.02 | TR-S20-001 | [02_TR-S20-001_sprint_20_qa.md](./08_testing/02_TR-S20-001_sprint_20_qa.md) — một TR canonical duy nhất | **FAIL 1.1**, 0/12 AC Pass; 0 Critical, 3 High (`BUG-316/320/321`); sign-off withheld | QA | 1.1, 2026-12-08 |
| 09.01 | REV-S20-001 | [01_REV-S20-001_sprint_20_dod_review.md](./09_review/01_REV-S20-001_sprint_20_dod_review.md) | PM DoD **NOT MET**; backlog D3; chưa đóng Sprint | PM | 1.1, 2026-12-08 |

## 5. Gate riêng biệt

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Approved 1.1; điều chỉnh nghiệm thu local 1.2** | Người dùng phiên chính | Q1/Q3/Q6/Q10 + đề xuất mặc định Q2/Q4/Q5/Q7/Q8/Q9/Q11/Q12/Q13/Q14 (`CONF-S20-001` 1.1, 2026-12-07); điều chỉnh phạm vi bằng chứng local + không test VM/HTTPS/ngoài (`CONF-S20-001` 1.2 §4.3, 2026-12-08) |
| Design ready | **Ready for implementation (conditional) — 2026-12-07** | PM sau đối soát Architect | `ADR-S20-002`/`DES-ARCH-S20-002` **1.1** hợp nhất D-01…D-07 + evidence spike; B-02 `Not Run` (QA); B-06 reviewer độc lập Pending; **không phải QA Pass** |
| QA sign-off | **PASS — local acceptance scope (D4)** | QA | `TR-S20-001` 1.3, 2026-12-08; browser 9/9 plugin render, asset 200, 0 console.error, mobile overflow 0; `BUG-324` Done (QA); 0 Critical/High/Medium/Low |
| PM đánh giá DoD | **MET — local acceptance scope (D4)** | PM | `REV-S20-001` 1.5, 2026-12-08; BUG-324 Done; 0 Critical/High; production hardening backlog |
| Customer acceptance | **Approved — local acceptance scope; giữ lịch sử; D4 bug-fix đã xử lý** | Người dùng phiên chính | 2026-12-08, sau khi xem `TR-S20-001` 1.2/`REV-S20-001` 1.2; người dùng báo lỗi UI, yêu cầu sửa; D4 Pass và Sprint re-closed |
| Closure | **CLOSED hoàn toàn — PR #170 MERGED (ac04433e)** | PM + người dùng | `REV-S20-001` 1.6, 2026-12-09; merged by `min3rd` lúc 2026-12-09T00:19:59Z; `origin/develop` chứa D3/D4/closure docs; không còn việc mở |

## 6. Confirmation Checklist

| Hạng mục | Mô tả kiểm tra | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| `RAW-S20-001` | Giữ nguyên văn yêu cầu, tách diễn giải/ràng buộc khỏi lời người dùng | Draft 0.2 | PM ghi nhận; BA chuẩn hóa, giữ nguyên mục 1 |
| `ANL-S20-001` | Problem statement, persona, scope, rules, AC nháp, risk, open questions | Draft 0.1 | BA đã tạo; PM đối soát nguồn, chưa review độc lập |
| `BENCH-S20-001` | Có nguồn thật cho các gói self-host/one-click; bài học áp dụng | Draft 0.1 | BA đã tạo; 6 hệ thống, 16 bài học, có URL/ngày truy cập |
| `CONF-S20-001` | Scope/AC và Q1–Q14 được trả lời, có nguồn/ngày/phiên bản | **Approved 1.1; điều chỉnh nghiệm thu local 1.2** | 12 AC và 14 câu hỏi đã chốt; nguồn người dùng phiên chính 2026-12-07; §4.3 LAS-01…LAS-08 theo chỉ thị người dùng 2026-12-08; BA không tự ký |
| `SOL/ADR` | Chốt deployment mode, topology, plugin in-process/container, backup/rollback, trade-off | Draft (Proposed) 1.1 | ADR-S20-002 1.1 hợp nhất D-01…D-07; Self-reviewed; reviewer độc lập B-06 Pending |
| `DES` | Đủ contract DB/API/UI/ops để code: first-run, seed, migration, health, upgrade | Draft (Proposed) 1.1 | DES-ARCH-001/002 và DES-DB 1.1; DES-API/UI 1.0 đủ contract; B-02 `Not Run` do QA |
| Item files | Mỗi FEAT/TASK có file riêng, dependency, severity, write scope | `FEAT-65…70` + `TASK-584…595` created | 6 FEAT và 12 TASK có file riêng; `TASK-576…583` In Review; nhóm G4 Critical |
| QA | Một `TR-S20-001` canonical; máy local sạch; đo thời gian/container; browser 9/9 plugin | **PASS 1.3 — local acceptance scope (D4)** | Cài sạch 73 s; 4/4 healthy; 1/1 first-run; 9/9 plugin ACTIVE; browser 9/9 render, asset 200, 0 console.error, mobile overflow 0; 11 ảnh nhúng; BUG-324 Done; 7/7 backend test PG/Redis thật; production `Not Run` giữ backlog |

## 7. Danh mục ID và reservation

### 7.1. Tài liệu Sprint 20

| ID | File/reservation | Owner | Tình trạng |
| :--- | :--- | :--- | :--- |
| READ-S20-001 | `00_READING_GUIDE.md` | PM | Used |
| RAW-S20-001 | `01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md` | BA | Reserved |
| ANL-S20-001 | `02_analysis/` | BA | Reserved |
| BENCH-S20-001 | `03_benchmarks/` | BA | Reserved |
| CONF-S20-001 | `04_confirmation/` | BA + người có quyền | Reserved |
| SOL-S20-001 | `05_solutions/` | Architect | Reserved |
| ADR-S20-001 | Deployment mode `SAAS` / `SINGLE_COMPANY` | Architect | Reserved |
| ADR-S20-002 | Plugin runtime on-premise không cần image builder/registry | Architect | Reserved |
| ADR-S20-003 | Backup/restore/upgrade/rollback và migration guard | Architect | Reserved |
| DES-ARCH-S20-001 | `06_designs/architecture/` | Architect | Reserved |
| DES-DB-S20-001 | `06_designs/db/` | Architect | Reserved |
| DES-API-S20-001 | `06_designs/api/` | Architect | Reserved |
| DES-UI-S20-001 | `06_designs/ui/` | Architect | Reserved |
| TP-S20-001 | `08_testing/` | QA | Reserved |
| TR-S20-001 | `08_testing/` — một TR canonical duy nhất | QA | Reserved |
| REV-S20-001 | `09_review/` | PM | Reserved |

### 7.2. Item reservation và item đã tạo

Mức cao nhất trước Sprint 20: `FEAT-64`, `TASK-575`, `BUG-310`, `REFACTOR-3`. Sprint 20 reserve:

| Dải | Workstream dự kiến | Ghi chú |
| :--- | :--- | :--- |
| `FEAT-65`…`FEAT-70` | Installer; topology tối thiểu; single-company mode; plugin runtime on-prem; vận hành backup/upgrade; tài liệu & QA | **Đã tạo** 6 file FEAT, `To Do` (chờ PM chốt Design ready) |
| `TASK-576` | Spike S1–S7 feasibility | **Đã tạo**, In Review (S1/S2/S4/S7 Pass; S3/S5/S6 partial có điều kiện), chờ reviewer kỹ thuật + PM |
| `TASK-577` | Pipeline build image plugin on-prem/SaaS 6 plugin | **Đã tạo**, In Review |
| `TASK-578`…`TASK-583` | `deploy/Dockerfile` cho org-structure, employee, form, workflow, attendance, office-webapp | **Đã tạo**, In Review (build/health Pass; lifecycle/UI chờ QA) |
| `TASK-584`…`TASK-595` | Task con theo từng FEAT: 2 installer, 2 topology/proxy, 2 single-company, 3 in-process bundle, 2 ops, 1 tài liệu | **Đã tạo** 12 file TASK, `To Do` |
| `BUG-311`…`BUG-325` | Bug phát sinh trong sprint | Cấp tăng dần, không tái sử dụng. **`BUG-324`** đã dùng 2026-12-08 (High, plugin runtime 414 do token JWT dài; owner `sdlc-developer`, QA retest `TR-S20-001` 1.3) |
| `REFACTOR-4`…`REFACTOR-6` | Refactor compose/script/cấu hình phục vụ on-prem | Chỉ khi cần, giữ ID |

Không tái sử dụng ID. `TASK-560` (S19, backup/restore dashboard và staging restore) là backlog chuyển tiếp có đích Sprint 20 nhưng **giữ nguyên ID và file tại Sprint 19**; nếu nhận vào sprint này phải ghi quan hệ carry-over trong item gốc, không cấp lại số.

## 8. Phân rã workstream dự kiến

| Nhóm | FEAT | Task con | Nội dung | Phụ thuộc |
| :--- | :--- | :--- | :--- | :--- |
| G1 | [FEAT-65](./07_items/FEAT-65_one_click_installer_offline_first_run.md) | TASK-584, TASK-585 | One-click installer + offline bundle + preflight/secret/first-run | CONF; DES-ARCH-001 |
| G2 | [FEAT-66](./07_items/FEAT-66_onprem_topology_proxy_tls_resource_limits.md) | TASK-586, TASK-587 | Compose on-premise tối thiểu, resource limits, proxy/TLS | CONF; DES-ARCH-001 |
| G3 | [FEAT-67](./07_items/FEAT-67_single_company_deployment_mode.md) | TASK-588, TASK-589 | Single-company mode, seed một tenant/admin, ẩn multi-tenant UI, support mode | CONF; ADR-S20-001; DES-DB/API/UI |
| G4 | [FEAT-68](./07_items/FEAT-68_inprocess_plugin_runtime_onprem.md) | TASK-590…592 | Plugin runtime on-premise in-process, không image builder/registry; `SAAS` giữ plugin-container | ADR-S20-002 1.1; `TASK-577…583` |
| G5 | [FEAT-69](./07_items/FEAT-69_onprem_backup_restore_upgrade_diagnostics.md) | TASK-593, TASK-594 | Backup/restore/upgrade/rollback, diagnostics, migration guard | ADR-S20-003; `TASK-560` |
| G6 | [FEAT-70](./07_items/FEAT-70_onprem_documentation_and_qa.md) | TASK-595 | Deployment guide, operator runbook, QA VM sạch, đo lường | DES; QA plan |

## 9. Tiêu chí nghiệm thu hiện hành

Nguồn chốt duy nhất là [`CONF-S20-001`](./04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) §5, với đúng 12 mã `AC-S20-01`…`AC-S20-12`. Bảng draft cũ (đánh số `AC-01…AC-12`, có trùng `AC-06`) đã bị thay thế và không dùng để nghiệm thu.

| Mã | Tên ngắn |
| :--- | :--- |
| AC-S20-01 | Một lệnh cài, preflight và thời gian |
| AC-S20-02 | Topology 4–5 container, không container plugin/dịch vụ nặng |
| AC-S20-03 | RAM/disk trên 8 vCPU/16 GB, 25 phiên đồng thời |
| AC-S20-04 | First-run đúng một tenant + một admin |
| AC-S20-05 | Single-company UI/API, RLS, đăng ký thứ hai, support mode |
| AC-S20-06 | Plugin in-process, Entity Registry, không builder/registry |
| AC-S20-07 | Secret sinh tự động, không default |
| AC-S20-08 | HTTPS/TLS/domain |
| AC-S20-09 | Backup/restore checksum + mã hóa |
| AC-S20-10 | Upgrade/rollback/migration guard |
| AC-S20-11 | Bundle offline |
| AC-S20-12 | SaaS regression, diagnostics, tài liệu, không H2 |

**Đợt D3 (2026-12-08):** nghiệm thu theo **LAS-01…LAS-08** tại `CONF-S20-001` 1.2 §4.3. `TR-S20-001` 1.2 ghi AC local **8 Pass/4 Not Run** (`AC-S20-03/08/10/11` Not Run do không test VM/HTTPS/air-gap/upgrade); không đánh Pass cho phần chưa chạy. Production hardening được liệt kê tại `REV-S20-001` 1.2 §3.

## 10. Quyết định đã chốt (Q1–Q14)

Nguồn: người dùng phiên chính, ghi qua điều phối ngày 2026-12-07; chi tiết trả lời trong `CONF-S20-001` 1.0.

| Mã | Quyết định |
| :--- | :--- |
| Q1 | **8 vCPU / 16 GB RAM / 160 GB disk.** AC-S20-03 đo lại theo mức này. |
| Q2 | Dùng đề xuất: `SINGLE_COMPANY` ẩn tenant switcher/quản trị đa tenant; support tắt mặc định, bật bằng CLI có TTL + audit. |
| Q3 | **Thay đổi kiến trúc:** trong `SINGLE_COMPANY`, plugin chạy chung cùng Core, nạp in-process; không tách container/plugin. `SAAS` giữ nguyên plugin-container. Không chốt danh sách 5/6/3; toàn bộ plugin cần dùng được đóng gói/nạp cùng tiến trình Core. |
| Q4 | Web-only mặc định; mobile là profile tùy chọn. |
| Q5 | Ubuntu 22.04/24.04 LTS, Debian 12, x86_64; không Windows native/Alpine/rootless Docker trong v1. |
| Q6 | **Có, làm offline/air-gapped ngay trong sprint**, bundle `docker save` + SHA-256. |
| Q7 | HTTPS mặc định; Let's Encrypt nếu có domain, self-signed nếu LAN, HTTP chỉ khi bật cờ rõ ràng. |
| Q8 | Backup hằng ngày, giữ 7 bản ngày + 4 bản tuần; offsite ngoài phạm vi. |
| Q9 | Dùng SMTP của khách; không đóng gói mail server. |
| Q10 | **≤100 user / ≤25 đồng thời.** AC-S20-03 đo lại theo mức này. |
| Q11 | CLI bắt buộc; wizard web tối giản 3 bước là tùy chọn, có `#id` ổn định. |
| Q12 | Nâng cấp thủ công có xác nhận, backup trước, health-gate, rollback; không auto-upgrade. |
| Q13 | Backup mã hóa bằng passphrase; passphrase lưu root-only; restore bắt buộc passphrase. |
| Q14 | Support mặc định tắt; bật bằng CLI `support-enable --ttl 24h`, audit đầy đủ. |

## 11. Phụ thuộc, ràng buộc và việc không làm

- Sprint 19 (RLS, tenant GUC, gateway, outbox/Kafka opt-in, Database-per-Tenant opt-in) là nền tảng; Sprint 20 không được làm suy yếu hoặc bỏ các cơ chế này khi chạy SaaS.
- `dedicated-jpa` và Kafka vẫn opt-in; gói on-premise nhỏ không bật mặc định.
- `document-template` và `office-webapp` cần storage; nếu không đóng gói MinIO, phải chứng minh local storage hoạt động và có backup.
- Q3 (plugin in-process) là **thay đổi kiến trúc lớn**: Architect phải chứng minh ranh giới Core/Plugin (plugin vẫn là module/bundle độc lập, Core không compile phụ thuộc nghiệp vụ), Entity Registry, cô lập tenant/RLS, classloading/failure isolation và đường `SAAS` plugin-container không bị phá. Nếu không chứng minh được, Architect trả blocker cho PM, không tự hạ guardrail.
- Không code trước Design ready. Ngoại lệ được duyệt: `TASK-576` spike S1–S7 và `TASK-577…583` Dockerfile/pipeline đã tạo theo quyết định B-01/B-03; đây là công việc chứng minh/đóng gói, không phải code nghiệp vụ.

### 11.1. Design readiness review (2026-12-07)

Architect đã đồng bộ ADR-S20-002 và DES-ARCH-S20-002 lên **1.1**, hợp nhất D-01…D-07 thành contract bắt buộc. PM chốt **Design ready có điều kiện** ngày 2026-12-07: đủ contract để code, nhưng reviewer kỹ thuật độc lập vẫn Pending và B-02 do QA đo.

| Mã | Blocker | Trạng thái / quyết định | Đích |
| :--- | :--- | :--- | :--- |
| B-01 | Build-time composition (Core library JAR + plugin JAR + Quarkus index) chưa được chứng minh; ADR-S20-002 yêu cầu spike S1–S7 | **Resolved kỹ thuật:** spike S1/S2/S4/S5/S7 Pass; D-01/D-02 thành contract; không còn blocker kiến trúc. Production vẫn phải chứng minh lại | `TASK-590…592` |
| B-02 | RAM 6 plugin in-process chưa đo đúng cấu hình; ngưỡng idle ≤4 GiB/peak ≤10 GiB có thể không đạt | **Not Run, không chặn code:** S5 chỉ feasibility trên host 7,31 GiB; QA phải đo lại 8 vCPU/16 GiB với E2E 25 phiên; giữ nguyên ngưỡng | QA `TR-S20-001` |
| B-03 | `SAAS` regression cần plugin-container nhưng chỉ 3/9 plugin có `deploy/Dockerfile` | **Resolved một phần:** 6 Dockerfile + pipeline đã tạo; build/health 9/9 Pass; lifecycle/UI SaaS E2E chờ QA | `TASK-577…583` / QA |
| B-04 | Plugin ngoài bundle phải phát hành bundle/version mới | **Resolved:** người dùng chấp nhận mô hình bundle/version; không upload UI động | CONF 1.1 + DES-ARCH-002 |
| B-05 | `TASK-560` (S19) là carry-over backup/restore | **Resolved:** giữ nguyên ID/file Sprint 19; không tái sử dụng | PM |
| B-06 | Chưa có reviewer kỹ thuật độc lập cho ADR/DES 1.1 | **Pending, ghi nhận:** nội dung là Self-reviewed; PM chấp nhận mở code có điều kiện, không coi là review độc lập/Approved | PM + reviewer sau |

**Item đã tạo:** `TASK-576` (spike S1–S7, In Review), `TASK-577…583` (pipeline + 6 Dockerfile, In Review), `FEAT-65…70` và `TASK-584…595` (To Do, sẵn sàng giao Developer).
- Không tạo TR thứ hai; `TR-S20-001` là canonical duy nhất.
- Không dùng H2/mock DB; không commit/push khi chưa có chỉ thị.

## 12. Việc tiếp theo

1. `CONF-S20-001` 1.1 duyệt scope; người dùng chốt dứt khoát GOAL dual-deployment thuộc Sprint 20 (không mở lại Sprint 12).
2. `sdlc-architect` đã đồng bộ `ADR-S20-002` và `DES-ARCH-S20-002` lên **1.1**, hợp nhất D-01…D-07 và cập nhật §10 theo evidence spike; reviewer độc lập vẫn Pending (B-06).
3. PM đã chốt **Design ready có điều kiện**, tạo `FEAT-65…70` + `TASK-584…595` và giao `sdlc-developer`.
4. D1/D2 đã sửa bundle/secret/`*_FILE`/first-run/single-company/docs; QA 1.1 còn 3 High (`BUG-316/320/321`) + `BUG-322` Medium + `BUG-323` Low.
5. **D3 + QA retest 1.2 (2026-12-08):** một lệnh cài local Windows 10 + Docker Desktop exit 0/454 s; 4/4 container healthy; first-run 1 BUSINESS + 1 TENANT_ADMIN; login 200; 9/9 plugin ACTIVE; tenant thứ hai 403 + audit trước/sau first-run; backup/restore/doctor/compose Pass; 7/7 backend test PostgreSQL/Redis thật; `BUG-316/320/321/322/323` **Done (QA)**. `TR-S20-001` 1.2 **PASS — local acceptance scope**; `REV-S20-001` 1.2 **DoD MET local**; **0 Critical/High/Medium/Low mở**.
6. **Sprint 20 CLOSED — local acceptance scope (2026-12-08) → REOPENED cùng ngày:** người dùng test UI sau cài local báo mọi plugin `PLUGIN_HOST_UNAVAILABLE`; PM/QA tái hiện asset runtime **414** do `plugin_token` JWT 4.307 ký tự vượt `max-initial-line-length` 4.096. Mở `BUG-324` High; `REV-S20-001` 1.4 REOPENED; PR #170 giữ mở.
7. **D4 hoàn tất — Sprint 20 CLOSED lại (local acceptance scope):** Developer thêm `max-initial-line-length=16384`, nginx buffer 16k, log redaction `$uri`, rebuild/redeploy; QA `TR-S20-001` **1.3** Pass browser 9/9 plugin, asset 200, 0 console.error, mobile overflow 0, 11 ảnh nhúng; `BUG-324` **Done (QA)**, 0 Critical/High/Medium/Low. PM `REV-S20-001` **1.5 CLOSED — local acceptance scope (D4)**.
8. **PR #170 MERGED — Sprint 20 CLOSED hoàn toàn (2026-12-09):** người dùng xác nhận đã merge; GitHub xác minh `merged=true`, `merged_by=min3rd`, `merged_at=2026-12-09T00:19:59Z`, merge commit **`ac04433e`**; head `0a5924fd`; `origin/develop` chứa `001dc489`/`b2a2e8cb`/`ac04433e`; remote feature branch đã xoá. `REV-S20-001` 1.6; **không còn việc mở**, không merge thêm. Backlog production hardening (VM Linux, HTTPS thật, air-gap, upgrade/rollback, clean-VM restore, SaaS container, full backend suite, UI touch target/F5 sâu) là backlog riêng, không mở lại Sprint.

## 13. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Khởi tạo Sprint-Pack 20, reading guide, audit hiện trạng, reserve ID, work order BA | PM từ yêu cầu trực tiếp của người dùng ngày 2026-12-07; chưa review độc lập |
| 0.2 | 2026-12-07 | Bổ sung phát hiện build image `npm run build:images` dùng sai context (root thiếu `.mvn/`, `pom.xml`, `package-lock.json`, `dist/openerp-web`) vào audit hiện trạng | PM kiểm tra trực tiếp file; chưa review độc lập |
| 0.3 | 2026-12-07 | BA bàn giao RAW 0.2, ANL 0.1, BENCH 0.1, CONF 0.1; cập nhật link/trạng thái, hợp nhất ngưỡng container thành 5 nền tảng + 1/plugin (10/8) theo CONF | PM đối soát; `check-docs` exit 0; chưa có xác nhận của người có quyền |
| 1.0 | 2026-12-07 | **Scope Approved.** Q1 = 8 vCPU/16 GB/160 GB; Q3 = plugin in-process cho `SINGLE_COMPANY`, `SAAS` giữ plugin-container; Q6 = offline ngay; Q10 = ≤100 user/≤25 đồng thời; topology 4–5 container; mở bước 05 giao Architect | Người dùng phiên chính 2026-12-07 qua điều phối; PM ghi nhận; `CONF-S20-001` 1.0 |
| 1.1 | 2026-12-07 | Architect bàn giao SOL/ADR/DES 1.0 (Draft/Proposed, Self-reviewed); PM giữ Design ready **Pending** vì B-01 spike S1–S7 và B-02 RAM; chưa tạo item/code | PM đối soát; `check-docs` exit 0; chưa có reviewer độc lập |
| 1.2 | 2026-12-07 | **B-01…B-05 resolved.** Cấp `TASK-576` spike S1–S7 và `TASK-577…583` pipeline/Dockerfile; AC-S20-12 phủ 9 plugin; Design ready vẫn Pending tới khi spike Pass + reviewer | Người dùng phiên chính 2026-12-07 qua điều phối; PM ghi nhận; `CONF-S20-001` 1.1 |
| 1.3 | 2026-12-07 | **Đồng bộ trạng thái index:** `TASK-576` là In Review (không phải In Progress); `TASK-577…583` In Review; `FEAT-65…70` chưa tạo; chuyển sang bước đồng bộ ADR/DES theo D-01…D-07 trước khi chốt Design ready | PM đối soát item/evidence; chưa review độc lập; không đổi scope |
| 1.4 | 2026-12-07 | **Design ready có điều kiện.** Architect đồng bộ ADR-S20-002/DES-ARCH-S20-002 1.1 (D-01…D-07, §10); PM tạo `FEAT-65…70` + `TASK-584…595`, giao Developer; B-02 `Not Run` QA, B-06 reviewer độc lập Pending; sửa danh mục AC về `CONF-S20-001` §5 | PM quyết định trong quyền điều phối; dựa trên Self-reviewed của Architect + evidence `logs/sprint20-spike`; không phải QA Pass/Approved |
| 1.5 | 2026-12-08 | **QA FAIL, Sprint không đóng.** `TP-S20-001` + một `TR-S20-001` 1.0: 0/12 AC Pass (7 Fail/3 Blocked/2 Not Run), 2 Critical + 6 High + 1 Medium mở; PM `REV-S20-001` 1.0 DoD NOT MET; item sync `In Progress/Blocked — QA Fail 1.0`; PM thu hồi private key khỏi artifact, ghi `BUG-311` | QA `TR-S20-001` 1.0; PM `REV-S20-001` 1.0; `check-docs` exit 0; không commit |
| 1.6 | 2026-12-08 | **D2 bàn giao, chờ QA retest.** Developer sửa BUG-311…319 + TASK-588/589/595: bỏ PEM/default secret, base image `jammy`, entrypoint `*_FILE`, read datasource `postgres`, first-run/single-company API/UI/migrations, doctor version, restore DB tách, 3 guide; bug/task chuyển `In Review — D2`. QA Q2 đã rebuild nhưng chưa xuất `TR-S20-001` 1.1; gate vẫn **QA FAIL 1.0 / DoD NOT MET / Not closed** | Developer D2 handoff; PM đối soát file; QA retest chưa hoàn tất trong lượt; `check-docs` exit 0; không commit |
| 1.7 | 2026-12-08 | **QA retest 1.1 hoàn tất.** `TR-S20-001` 1.1 FAIL: 0 Critical (BUG-311/314 Done), 8/9 bug cũ Done; còn 3 High (`BUG-316` In Review, `BUG-320` password policy, `BUG-321` 4/9 plugin install 500), `BUG-322` Medium, `BUG-323` Low; AC 0 Pass/4 Fail/6 Blocked/2 Not Run. PM `REV-S20-001` 1.1 DoD NOT MET; Sprint **không đóng** | QA `TR-S20-001` 1.1; PM `REV-S20-001` 1.1; `check-docs` exit 0; không commit |
| 1.8 | 2026-12-08 | **D3 + QA retest 1.2 PASS local.** Scope được điều chỉnh theo chỉ thị người dùng 2026-12-08 (`CONF-S20-001` 1.2 §4.3): một lệnh cài local Windows 10 + Docker Desktop, web `http://localhost:8080`, first-run 1 BUSINESS + 1 TENANT_ADMIN, login, chặn tenant thứ hai + audit, 9/9 plugin ACTIVE, backup/restore/doctor/compose smoke; không test VM/HTTPS/air-gap/ngoài. `TR-S20-001` 1.2 **PASS — local acceptance scope**; `REV-S20-001` 1.2 **DoD MET local**, **0 Critical/High/Medium/Low**; Sprint **Ready for Owner Acceptance** (customer acceptance Pending). Item `FEAT-65…70`/`TASK-576…595`/`BUG-311…323` Done; production hardening backlog tại REV §3 | QA `TR-S20-001` 1.2; PM `REV-S20-001` 1.2; `check-docs` exit 0; chưa commit |
| 1.9 | 2026-12-08 | **Sprint 20 CLOSED — local acceptance scope.** Người dùng phiên chính xác nhận ngày 2026-12-08 (nguyên văn qua điều phối: "ok commit và push rồi tạo pull request trên github đi nhé"); `REV-S20-001` 1.3 ghi **Customer acceptance Approved**, **Closure CLOSED**, **DoD MET local**. Các mục production `Not Run` (VM 8 vCPU/16 GiB/25 phiên, HTTPS/domain thật, air-gap, upgrade/rollback N-1→N, clean-VM restore, SaaS 2-tenant/9-plugin, browser Desktop/Mobile + ảnh, full backend suite) giữ trạng thái backlog hardening, **không phải Critical/High**, không mở lại Sprint. Đồng bộ changelog/task board/work log/docs/README; commit docs đóng sprint, push nhánh và tạo PR | PM sau xác nhận người dùng phiên chính; `check-docs` Sprint 20 exit 0 |
| 2.0 | 2026-12-08 | **REOPENED — `BUG-324` High.** Người dùng báo UI mọi plugin `PLUGIN_HOST_UNAVAILABLE`; PM/QA tái hiện asset runtime **414** do `plugin_token` JWT **4.307** ký tự > `max-initial-line-length` **4.096**; cấu hình chưa set giới hạn. QA 1.2 Pass oan phần UI vì chỉ test API. `REV-S20-001` 1.4 REOPENED; PR #170 giữ mở; giao Developer D4 + QA `TR-S20-001` 1.3 browser 9/9 plugin. Chỉ đóng lại khi BUG-324 Done (QA) + 0 Critical/High | PM từ báo cáo người dùng + tái hiện thực tế; chưa commit |
| 2.1 | 2026-12-08 | **CLOSED lại — local acceptance scope (D4); `BUG-324` Done (QA).** Developer thêm `max-initial-line-length=16384`, nginx buffer 16k, log redaction `$uri`, rebuild/redeploy. QA `TR-S20-001` 1.3: cài sạch 73 s, rerun 5 s, 4/4 healthy, 1/1 first-run, 9/9 plugin ACTIVE; browser 9/9 plugin render, asset 200, 0 `PLUGIN_HOST_UNAVAILABLE`/console.error, mobile overflow 0; log 0 token; backend 7/7 PG/Redis thật; 11 ảnh nhúng. `REV-S20-001` 1.5 CLOSED; 0 Critical/High/Medium/Low; PR #170 cập nhật, không merge | QA `TR-S20-001` 1.3; Developer D4; PM gate; chưa commit |
| 2.2 | 2026-12-09 | **PR #170 MERGED — Sprint 20 CLOSED hoàn toàn.** Người dùng xác nhận đã merge và yêu cầu đóng Sprint; GitHub xác minh `merged=true`, `merged_by=min3rd`, `merged_at=2026-12-09T00:19:59Z`, merge commit **`ac04433e`**, head `0a5924fd`; `origin/develop` chứa `001dc489`/`b2a2e8cb`/`ac04433e`; remote feature branch đã xoá. `REV-S20-001` 1.6; **không còn việc mở**, không merge thêm | PM; nguồn người dùng qua điều phối + GitHub API |
