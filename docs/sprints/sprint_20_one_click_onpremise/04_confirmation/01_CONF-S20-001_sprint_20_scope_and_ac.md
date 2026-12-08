# Xác Nhận Phạm Vi và Tiêu Chí Nghiệm Thu — Sprint 20: One-click On-Premise

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | CONF-S20-001 / Confirmation / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | **Approved — Scope approval; điều chỉnh nghiệm thu local (D3); D4 bug-fix note (BUG-324)** / **1.3** / 2026-12-08 |
| Owner / reviewer | `sdlc-ba` / Người dùng phiên chính (quyết định scope); PM đối soát nguồn |
| Đầu vào | [RAW-S20-001](../01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md) 0.2; [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) 0.1; [BENCH-S20-001](../03_benchmarks/01_BENCH-S20-001_onpremise_one_click_benchmarks.md) 0.1; baseline `develop` commit `8281238e`; chỉ thị người dùng phiên chính 2026-12-08 (D3) |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) / `SOL-S20-001`, `ADR-S20-001..003`, `DES` |

> **Trạng thái hiệu lực:** `Scope approval` đã **Approved 1.0** theo quyết định của người dùng phiên chính ngày 2026-12-07 (nguồn: tin nhắn điều phối ghi lại câu trả lời Q1, Q3, Q6, Q10 và chấp nhận đề xuất cho các câu còn lại). Bản **1.1** ghi quyết định B-01…B-05 cùng ngày: cho phép spike S1–S7, đo RAM, bổ sung Dockerfile cho 6 plugin, chấp nhận bundle/version, giữ `TASK-560` tại Sprint 19. Bản **1.2** ghi điều chỉnh phạm vi bằng chứng nghiệm thu theo chỉ thị trực tiếp của người dùng phiên chính ngày 2026-12-08: kết quả bắt buộc là **một lệnh cài chạy được trên máy Windows 10 + Docker Desktop hiện tại và mở được port web local**; **không** yêu cầu test VM Linux, HTTPS/domain thật, air-gap hay môi trường ngoài. BA không tự ký thay; PM ghi nguồn/ngày/phiên bản.

## 1. Mục tiêu Sprint 20

Tạo **gói triển khai on-premise tinh gọn, cài bằng một lệnh** cho một công ty nhỏ chạy trên một máy chủ Linux, giảm tối đa chi phí vận hành (số container, RAM, thời gian cài, thao tác thủ công), đồng thời:

1. Không phá kiến trúc multi-tenant SaaS, ranh giới Core/Plugin, `tenant_id`/RLS và chính sách PostgreSQL/Redis thật.
2. Có chế độ `SINGLE_COMPANY` tạo đúng một tenant công ty + một admin, ẩn quản trị đa tenant với người dùng thường nhưng vẫn có đường hỗ trợ.
3. Có backup, restore, upgrade, rollback, diagnostics đủ để khách tự vận hành.
4. Có bằng chứng QA trên máy ảo sạch, tài liệu triển khai/vận hành cập nhật.

## 2. Phạm vi

### 2.1. Trong phạm vi

| Nhóm | Hạng mục bàn giao | FEAT dự kiến | AC chính |
| :--- | :--- | :--- | :--- |
| G1. Installer | Entrypoint một lệnh; preflight; sinh secret; render cấu hình; pull/load image; start; health-gate; first-run; in thông tin; resume/idempotent; bundle offline | FEAT-65 | AC-S20-01, AC-S20-07, AC-S20-11 |
| G2. Topology tối thiểu | Compose profile on-premise; reverse proxy + TLS; resource limit; healthcheck; thứ tự phụ thuộc; dịch vụ nặng tắt mặc định | FEAT-66 | AC-S20-02, AC-S20-03, AC-S20-08 |
| G3. Single-company | Cờ mode; seed một tenant/admin; chặn đăng ký thứ hai; ẩn UI đa tenant; giữ tenant_id/RLS; support mode có audit | FEAT-67 | AC-S20-04, AC-S20-05 |
| G4. Plugin runtime | `SINGLE_COMPANY`: plugin nạp **in-process cùng tiến trình Core**, không container/plugin, không builder/registry; `SAAS` giữ plugin-container; **bổ sung `deploy/Dockerfile` + pipeline cho 6 plugin còn thiếu để phủ đủ 9 plugin**; storage local có volume cố định; Entity Registry và cô lập tenant đầy đủ | FEAT-68 | AC-S20-06, AC-S20-12 |
| G5. Vận hành | Backup/restore có checksum; upgrade/rollback; migration guard; doctor/diagnostics; lịch backup; mã hóa backup | FEAT-69 | AC-S20-07, AC-S20-09, AC-S20-10, AC-S20-12 |
| G6. Tài liệu & QA | Deployment guide on-premise; operator runbook; user guide first-run có ảnh; QA VM sạch; đo thời gian/container/RAM/disk; check-docs | FEAT-70 | AC-S20-11, AC-S20-12 |

### 2.2. Ngoài phạm vi

1. Thay thế hoặc hạ cấp gói Kubernetes cho khách lớn; K8s production giữ nguyên.
2. Thêm nghiệp vụ mới hoặc thay đổi scope Sprint 17/18.
3. Bán license/billing, subscription, marketplace plugin công khai.
4. Đưa nghiệp vụ vào Core; bỏ `tenant_id`/RLS; fork schema; tắt migration hiện có.
5. Dùng H2/in-memory DB cho luồng chính.
6. Multi-server HA, multi-region, DR toàn cầu, offsite backup tự động.
7. Đóng gói mail server thật, MinIO, Kafka, MongoDB, read-replica, PgBouncer, ClamAV trong gói mặc định.
8. Mobile app trong bundle mặc định; chỉ là profile tùy chọn.
9. Hỗ trợ Windows native, macOS host, Alpine host, rootless Docker trong v1.
10. Migration dữ liệu từ tenant SaaS đang chạy sang on-premise; chỉ backup/restore cùng phiên bản.
11. SSO/LDAP, tích hợp thanh toán, cổng khách hàng.
12. Tự động nâng cấp không cần xác nhận.

### 2.3. Điều kiện biên

- Q3 đã chốt **thay đổi kiến trúc**: trong `SINGLE_COMPANY`, plugin chạy in-process cùng Core, không tách container/plugin; trong `SAAS`, đường plugin-container giữ nguyên. AC-S20-02/03/06 được viết lại theo quyết định này; Architect phải chứng minh khả thi và không phá ranh giới Core/Plugin, Entity Registry, cô lập tenant.
- Q1 đã chốt **8 vCPU / 16 GB RAM / 160 GB disk**; AC-S20-03 đo trên cấu hình này, không dùng ngưỡng 2 vCPU/4 GB cũ.
- Q6 đã chốt **offline/air-gapped ngay trong sprint**; AC-S20-11 giữ bắt buộc, không chuyển backlog.
- Q2 dùng đề xuất mặc định: `SINGLE_COMPANY` ẩn tenant switcher/quản trị đa tenant; platform support tắt mặc định, bật qua CLI có TTL + audit. AC-S20-05 giữ phần support mode.

## 3. Ánh xạ AC về workstream

| AC | Tên ngắn | G1 | G2 | G3 | G4 | G5 | G6 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S20-01 | Một lệnh cài, preflight, thời gian | Chính |  |  |  |  | Phụ |
| AC-S20-02 | Topology, số container, dịch vụ nặng |  | Chính |  | Phụ |  |  |
| AC-S20-03 | RAM/disk, không OOM |  | Chính |  | Phụ |  | Phụ |
| AC-S20-04 | First-run một tenant + một admin | Phụ |  | Chính | Phụ |  |  |
| AC-S20-05 | Single-company UI/API, RLS, support |  |  | Chính |  | Phụ | Phụ |
| AC-S20-06 | Plugin in-process, Entity Registry, không container/builder/registry |  |  |  | Chính |  | Phụ |
| AC-S20-07 | Secret sinh tự động, không default | Chính |  | Phụ | Phụ | Chính |  |
| AC-S20-08 | HTTPS/TLS/domain |  | Chính |  |  |  | Phụ |
| AC-S20-09 | Backup/restore có checksum |  |  |  |  | Chính | Phụ |
| AC-S20-10 | Upgrade/rollback/migration guard |  |  |  |  | Chính | Phụ |
| AC-S20-11 | Offline bundle | Chính |  |  | Phụ |  | Chính |
| AC-S20-12 | SaaS regression, no H2, docs, diagnostics |  |  | Phụ |  | Chính | Chính |

## 4. Tiêu chí nghiệm thu cuối cùng

**Quy ước:** tất cả AC dưới đây là **bắt buộc** để QA Pass. Cột "Desktop/Mobile" ghi N/A kèm lý do nếu không có UI. Số đo lấy trên VM sạch theo Q1/Q5; mỗi AC phải có log/ảnh/bằng chứng trong `TR-S20-001` (một TR canonical duy nhất).

| AC | Tiêu chí nghiệm thu và ngưỡng đo | Truy vết | Desktop/Mobile |
| :--- | :--- | :--- | :--- |
| AC-S20-01 | Trên VM sạch Linux x86_64 (Ubuntu 22.04/24.04 LTS hoặc Debian 12) đã có Docker Engine ≥ 24 và Compose plugin ≥ 2.20, cấu hình mục tiêu 8 vCPU/16 GB/160 GB, **một lệnh** hoàn tất cài đặt. Người dùng chỉ cung cấp tối đa 3 giá trị (domain, email admin, tên công ty) qua flag/prompt; **không sửa file cấu hình thủ công**. Online với mạng ≥ 20 Mbps: từ lúc chạy lệnh đến khi in thông tin truy cập **≤ 15 phút**. Preflight phải Fail rõ ràng (mã lỗi + hướng dẫn) khi thiếu Docker/Compose, RAM khả dụng < 8 GB (cảnh báo nếu < 16 GB), disk trống < 40 GB, port 80/443/8080/5432/6379/9090 bị chiếm, OS/arch không hỗ trợ, clock skew > 5 phút. Chạy lại trong 10 phút không tạo tenant/admin/secret trùng; `--resume` tiếp tục sau lỗi. Exit code phân biệt preflight/image/start/health/first-run; log cài đặt được lưu. | US-S20-01, US-S20-02; RAW; ANL P1/P4 | N/A (CLI/hạ tầng) |
| AC-S20-02 | Sau cài ở `SINGLE_COMPANY`, **không** có container Kafka, MongoDB, read-replica, PgBouncer, MinIO, ClamAV, Mailpit, Registry và **không có container plugin**. Topology mặc định **4–5 container**: PostgreSQL, Redis, backend Core (nạp plugin in-process), web; reverse proxy là container thứ 5 nếu TLS không gộp vào web. Tất cả container healthy/running ổn định ≥ 10 phút, không restart loop; backend `/q/health/ready` 200; web 200; PostgreSQL `pg_isready` Pass; Redis `PING` trả `PONG`; plugin in-process được backend phơi trạng thái qua `/q/health/ready` và endpoint inventory plugin. Tên container/dịch vụ deterministic, không phụ thuộc thứ tự start. | US-S20-09, US-S20-11; ANL P1/P3/P6; BENCH L09; Q3 | N/A (hạ tầng) |
| AC-S20-03 | Trên máy **8 vCPU/16 GB/160 GB SSD** (Q1) với toàn bộ plugin in-process cần dùng, sau 10 phút không có traffic: tổng RSS các container **≤ 4 GiB**; peak trong kịch bản E2E (đăng nhập, catalog CRUD, form submit, workflow approve, mở/xuất một tài liệu, backup) với **25 phiên đồng thời** (Q10) trong 60 giây **≤ 10 GiB**; không container nào bị OOM kill; swap dùng **≤ 1 GiB**; không có lỗi 5xx. Nếu vượt ngưỡng RAM hoặc có lỗi, ghi rõ và điều chỉnh Q1/Q10, không được bỏ qua. Dung lượng: bundle nén **≤ 8 GiB**; sau cài + seed **≤ 40 GiB**; còn **≥ 100 GiB** trống. Số đo lấy bằng `docker stats --no-stream` lặp 10 lần và `memory.peak` của cgroup; ghi min/max/median vào TR. | US-S20-11; ANL P1/P3; BENCH L12; Q1/Q10 | N/A (hạ tầng) |
| AC-S20-04 | First-run tạo **đúng 1 tenant `BUSINESS`** ở trạng thái `ACTIVE` và **đúng 1 user `TENANT_ADMIN`** với email do installer cung cấp. Không tạo tenant `PERSONAL`; không tạo tenant thứ hai qua đăng ký công khai. Admin đăng nhập được bằng mật khẩu đã đặt; sai mật khẩu trả lỗi theo envelope chuẩn, không lộ thông tin; mật khẩu không xuất hiện trong log. Truy vấn đếm tenant công ty = 1, đếm user của tenant = 1 trước khi mời thêm. Chạy lại first-run không tạo bản ghi trùng và không đổi mật khẩu admin hiện có. Sau đăng nhập, dashboard/tenant chưa có dữ liệu hiển thị empty state rõ ràng, không lỗi và không `console.error`. | US-S20-03; ANL P4/P5; BENCH L10 | Desktop bắt buộc; Mobile 390x844 kiểm tra đăng nhập và empty state |
| AC-S20-05 | Ở `SINGLE_COMPANY`: người dùng thường **không thấy** tenant switcher, menu/quản trị đa tenant hoặc platform portal; truy cập trực tiếp route/API platform trả **403** theo permission, không lộ dữ liệu. `tenant_id` vẫn có trên dữ liệu tenant; RLS cross-tenant test vẫn Pass; schema/Flyway history giống `SAAS`. Đăng ký tenant thứ hai bị từ chối bằng mã lỗi nghiệp vụ rõ ràng và có audit. Nếu bật support mode (Q2/Q14): chỉ qua CLI có thời hạn, mọi hành động ghi audit, không hiển thị cho tenant, không dùng mật khẩu master dùng chung. Chuyển `SAAS → SINGLE_COMPANY` chỉ thành công khi đúng một tenant BUSINESS; ngược lại từ chối. Plugin nạp in-process phải dùng đúng tenant context/RLS; test cross-tenant plugin in-process Pass; đường plugin-container `SAAS` không bị ảnh hưởng. | US-S20-04, US-S20-10; ANL P5; BENCH L02; Q3 | Desktop và Mobile: kiểm tra ẩn switcher/menu; route 403 |
| AC-S20-06 | Ở `SINGLE_COMPANY`, toàn bộ plugin cần dùng được đóng gói/nạp **in-process cùng tiến trình Core backend** (classpath/module/plugin bundle có version pin); **không** có container/plugin, `docker build`, `docker push`, image builder hoặc registry nội bộ trong log/runtime. Plugin vẫn đăng ký đầy đủ Entity Registry, permission, UI manifest, schema/migration theo tenant; Core không compile phụ thuộc nghiệp vụ plugin. Bộ plugin theo Q3 (toàn bộ plugin cần dùng, không chốt 5/6/3) cài và dùng được end-to-end: catalog CRUD, org-structure, employee, form submit, workflow approve. Ở `SAAS`, plugin-container vẫn chạy như cũ và regression Pass. Thêm plugin ngoài bundle phải qua phiên bản bundle mới, không upload UI trong luồng on-prem mặc định. | US-S20-09; ANL P6; BENCH L03; Q3 | Desktop: smoke UI plugin; Mobile: N/A trừ khi Q4 bật |
| AC-S20-07 | Toàn bộ secret được sinh tự động tại chỗ: JWT RSA keypair (≥ 2048-bit), AES key đúng 32 byte, DB password ≥ 24 ký tự, Redis password ≥ 24 ký tự, bootstrap secret ≥ 32 ký tự, plugin credentials master key 32 byte, plugin mTLS CA/server/client, document-template HMAC/verify/secret key, SMTP credential nếu cấu hình. Trong file cấu hình đã render, `docker inspect` và log **không còn** các giá trị dev/default: `openerp_dev_password`, `openerp_redis_password`, `changeit`, `openerp-doctpl-dev-*`, `dev-fanout-token`, `openerp/openerp`. File secret quyền **0600**, owner root hoặc user dịch vụ; không world-readable. Installer chỉ in URL + email admin, không in secret. Có lệnh kiểm tra/rotate secret và runbook khi mất secret (không tự sinh lại). | US-S20-02; ANL P4/P6; BENCH L05/L13 | N/A (hạ tầng) |
| AC-S20-08 | HTTPS là mặc định. Nếu có domain trỏ đúng và mở 80/443: cấp certificate hợp lệ (Let's Encrypt hoặc CA nội bộ), tự động gia hạn và có kiểm tra `doctor`; HTTP chuyển hướng 301 sang HTTPS. Nếu không có domain: self-signed có cảnh báo rõ; trình duyệt truy cập được sau khi chấp nhận. HTTP chỉ khi người vận hành bật cờ `--allow-http` (hoặc tương đương) và nhận cảnh báo; **không fallback im lặng**. Reverse proxy truyền `X-Forwarded-*`; backend tin proxy đúng cấu hình; CORS origin = domain cấu hình; cookie `Secure`, `HttpOnly`, `SameSite` phù hợp. TLS tối thiểu 1.2. | US-S20-01; ANL P2; BENCH L16 | Desktop: kiểm tra redirect/cert qua trình duyệt; Mobile: N/A |
| AC-S20-09 | `openerp backup` tạo **một archive** gồm: dump PostgreSQL nhất quán (toàn bộ database, gồm DB-per-tenant nếu bật), volume object storage của backend, Office, document-template, file secret (mã hóa), `manifest.json` với SHA-256 từng file, phiên bản app, phiên bản Flyway cao nhất, timestamp UTC. Lệnh chỉ exit 0 sau khi verify checksum. Archive mã hóa bằng passphrase theo Q13; không có secret plaintext. Restore trên máy sạch cùng phiên bản bundle: verify checksum, restore, health-gate, kiểm tra số tenant, đăng nhập admin, số ledger plugin, checksum một tài liệu mẫu; **≤ 30 phút** với dữ liệu ≤ 5 GB. Archive bị sửa 1 byte phải Fail **trước khi** ghi đè dữ liệu hiện có, exit code riêng, không partial restore. Restore khác phiên bản bị từ chối trừ khi có cờ `--allow-version-mismatch` kèm cảnh báo và backup. | US-S20-05; ANL P7; BENCH L07/L08 | N/A (CLI/hạ tầng) |
| AC-S20-10 | `openerp upgrade --bundle <vN>`: preflight dung lượng (≥ 2× kích thước backup), kiểm tra tương thích phiên bản, **bắt buộc backup thành công**, bật maintenance mode, load/pull image, chạy Flyway, health-gate, smoke (đăng nhập + plugin health + một CRUD), rồi exit 0. Nếu bất kỳ bước nào Fail: tự rollback image cũ + restore backup + volume, health trở lại, phiên bản báo N-1, lưu incident log; dữ liệu critical (số dòng/checksum bảng chính) khớp trước nâng cấp. Migration guard từ chối khi DB Flyway max version > phiên bản app hoặc app cũ hơn DB; không auto-baseline ở production. Nâng cấp N-1 → N được test; hạ cấp chỉ qua restore backup, không down-migration. RTO mục tiêu ≤ 30 phút; RPO theo lịch backup Q8. | US-S20-06; ANL P7; BENCH L04/L14 | N/A (CLI/hạ tầng) |
| AC-S20-11 | Bundle offline gồm tar + `manifest.json` + `SHA256SUMS` + image `docker save` cho backend (kèm plugin bundle in-process), web, proxy, PostgreSQL, Redis; **không cần image plugin**; tổng **≤ 8 GiB nén**. Cài trên máy **không có route internet** (kiểm chứng bằng lệnh curl/HTTP thất bại hoặc network namespace cô lập) hoàn tất **≤ 20 phút**, tất cả healthcheck Pass, không có kết nối outbound ngoài localhost. Thiếu/sai checksum hoặc thiếu một image trong manifest phải Fail trước khi `docker load`/tạo container, thông báo chính xác image thiếu. Bundle copy qua USB, không chứa đường dẫn tuyệt đối của máy build, cài được trên VM sạch thứ hai. | US-S20-07; ANL P4; BENCH L03/L09 | N/A (CLI/hạ tầng) |
| AC-S20-12 | Regression SaaS trên cùng mã nguồn: đăng ký 2 tenant BUSINESS, đăng nhập, user nhiều tenant thấy tenant selection, RLS cross-tenant test Pass, platform admin hoạt động; **plugin-container SaaS regression Pass cho đủ 9 plugin** (catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp), trong đó 6 plugin còn thiếu `deploy/Dockerfile` được bổ sung trong Sprint 20 (`TASK-577…TASK-583`); **plugin in-process `SINGLE_COMPANY` RLS cross-tenant Pass**; tất cả trên PostgreSQL/Redis thật, **không H2/in-memory**. Không fork schema: Flyway history và migration giống `SAAS`; `tenant_id`/RLS không bị tắt; Kafka/MongoDB/MinIO/read-replica vẫn opt-in. Diagnostics `openerp doctor --bundle` xuất phiên bản, health, trạng thái container, disk/RAM, phiên bản migration, log lỗi gần nhất; **che secret/PII**; kích thước ≤ 10 MB. Tài liệu: deployment guide on-premise, operator runbook (install/backup/restore/upgrade/rollback/doctor/renew TLS), user guide first-run có ảnh; `check-docs` Pass; không link gãy. | US-S20-08, US-S20-11; ANL P8; BENCH L11/L15 | Desktop bắt buộc; Mobile 390x844 cho luồng đăng nhập/dùng plugin mặc định |

### 4.1. Xung đột "≤ 6 container" đã được giải quyết bởi Q3

Reading guide 0.1 từng đặt AC-02 "số container mặc định ≤ 6". Với kiến trúc cũ, mỗi plugin là một container riêng; 5 plugin + 5 dịch vụ nền tảng = 10. BA đã ghi nhận xung đột và tạm đo theo ngưỡng 10/8. Người dùng đã quyết định **thay đổi kiến trúc tại Q3**: trong `SINGLE_COMPANY`, plugin nạp in-process cùng Core, không tách container/plugin. Do đó AC-S20-02 chuyển sang **4–5 container, không container plugin**; ngưỡng 10/8 chỉ còn là lịch sử, không có hiệu lực nghiệm thu.

### 4.2. Ràng buộc kiến trúc của quyết định Q3 (plugin in-process)

Quyết định Q3 **không miễn trừ** các guardrail kiến trúc của dự án. Architect phải chứng minh trong `ADR-S20-002` và `DES-ARCH-S20-001`:

1. **Phạm vi:** chỉ `SINGLE_COMPANY` dùng in-process; `SAAS` giữ nguyên plugin-container, gateway gRPC, mTLS và hợp đồng plugin hiện hành.
2. **Ranh giới Core/Plugin:** plugin vẫn là module/bundle độc lập có manifest, phiên bản, permission, entity, migration và UI manifest; **không** copy mã nghiệp vụ plugin vào Core, **không** để Core compile-time phụ thuộc module nghiệp vụ plugin. Cơ chế nạp phải qua SPI/classloader/plugin bundle có kiểm soát.
3. **Entity Registry:** mọi entity plugin in-process vẫn đăng ký đầy đủ; schema/migration theo tenant vẫn do Core quản lý.
4. **Cô lập tenant:** mọi truy cập dữ liệu plugin in-process dùng tenant context/RLS đã xác thực; không dùng static/global state; có test cross-tenant.
5. **Failure isolation và classloading:** nêu rõ xử lý xung đột thư viện, lỗi nạp plugin, plugin không tương thích và khởi động lỗi; không được làm sập Core.
6. **Data gateway:** nêu rõ in-process adapter thay cho gRPC khi cùng tiến trình, nhưng vẫn giữ contract cho `SAAS`; không bỏ kiểm tra quyền/tenant.
7. **Đóng gói:** bundle plugin có version pin, kiểm tra toàn vẹn và đường nâng cấp; không registry/image builder trên máy khách.
8. Nếu một ràng buộc không thể chứng minh trong sprint, Architect phải trả **blocker** cho PM kèm phương án, không tự hạ guardrail hoặc giả lập thiết kế.

### 4.3. Điều chỉnh phạm vi bằng chứng nghiệm thu — chỉ thị người dùng 2026-12-08 (D3)

**Nguồn:** người dùng phiên chính, tin nhắn trực tiếp ngày 2026-12-08 (nguyên văn: *"hoàn thiện sprint 20 đi. kết quả 1-click install là ra được port chạy local là được, không cần test vm/https hay ngoài gì cả. cái đó hướng dẫn cài reverse proxy qua docs là được"*; bổ sung: *"tạo thành nhánh riêng rồi commit nhé"*). Đây là **điều chỉnh phạm vi bằng chứng**, không phải QA tự Pass và không thay thế nghiệm thu của khách hàng.

**Kết quả bắt buộc để đóng Sprint 20 trong đợt D3:**

| Mã | Điều kiện nghiệm thu local (bắt buộc) | Bằng chứng |
| :--- | :--- | :--- |
| LAS-01 | Từ trạng thái sạch (không container/volume on-prem cũ; giữ nguyên infra dev), **một lệnh cài duy nhất** được tài liệu hóa chạy được trên Windows 10 + Docker Desktop hiện tại, dựng đủ stack và mở web tại `http://localhost:8080`. Không sửa file cấu hình thủ công. | Log cài đặt, `docker ps`, HTTP 200 web |
| LAS-02 | 4 container mặc định healthy: PostgreSQL, Redis, backend bundle, web. Backend `/q/health/ready` 200; Redis `PONG`; PostgreSQL `pg_isready`; web 200. | `docker ps`, health JSON, web HTML |
| LAS-03 | First-run tự động tạo đúng **1 tenant `BUSINESS` ACTIVE + 1 user `TENANT_ADMIN`**, email admin đúng; đăng nhập admin 200; chạy lại installer idempotent, không tạo trùng/không đổi mật khẩu hiện có. | SQL đếm tenant/user, login JSON, log rerun |
| LAS-04 | `SINGLE_COMPANY` chặn đăng ký tenant thứ hai: business lần hai **403** + audit, personal 403; `GET /api/v1/setup/status` và `GET /api/v1/deployment/context` 200 đúng mode. | HTTP JSON + SQL `platform_audit_logs` |
| LAS-05 | 9/9 plugin trong bundle hiện diện; cả 4 plugin tùy chọn (attendance, document-template, in-app-notification, office-webapp) cài/bật được lên **ACTIVE**, schema có bảng, không 500. | Inventory 9 item, install JSON, SQL `pg_tables`/ledger |
| LAS-06 | Preflight có disk/port/clock/DNS với chế độ local Windows hợp lý (không chặn nhầm local; Linux production vẫn giữ kiểm tra chặt); audit denial trước first-run có ghi. | Log preflight dương/âm, SQL audit |
| LAS-07 | Backup/restore/doctor smoke chạy được trong môi trường local; compose config mặc định và `docker compose --profile tls config` hợp lệ. | Log `.enc`, verify/restore, doctor JSON, compose config |
| LAS-08 | Tài liệu reverse proxy/TLS/domain (nginx, Let's Encrypt/self-signed, DNS/firewall) rõ ràng trong `docs/07_deployment_guides/` + operator runbook, ghi chú **chưa test HTTPS thật** theo quyết định người dùng; `check-docs` Pass. | File docs, `check-docs` output |

**Không bắt buộc trong đợt D3 (ghi `Not Run` có lý do, không đánh Pass):**

- AC-S20-01 phần VM Linux sạch/online ≤15 phút; AC-S20-03 đo RAM/25 phiên trên 8 vCPU/16 GiB.
- AC-S20-08 test HTTPS/domain/certificate/renew thật và browser redirect; chỉ cần `--profile tls config` hợp lệ + docs.
- AC-S20-10 upgrade N-1→N/rollback/RTO; AC-S20-11 cài air-gapped trên máy không Internet; AC-S20-12 SaaS 2-tenant/9-plugin-container regression và browser Mobile 390x844 nếu môi trường không có browser automation.
- Các phần này giữ trạng thái `Not Run`/`Blocked` và là **backlog production hardening** sau Sprint 20; không được dùng để tuyên bố Pass.

**Ràng buộc giữ nguyên:** không dùng H2/in-memory; PostgreSQL/Redis thật trong container; không hạ bảo mật (secret sinh tự động, không default password, không PEM trong artifact, secret 0600 trên Linux); không phá compose dev; `SINGLE_COMPANY` vẫn giữ `tenant_id`/RLS và đường `SAAS` plugin-container không bị sửa. Đường Linux production vẫn phải strict preflight và giữ khả năng chạy; chế độ local chỉ là bổ sung có kiểm soát.

### 4.4. Hậu kiểm D4 — BUG-324 (2026-12-08)

Sau nghiệm thu local D3, người dùng test UI và báo mọi plugin `PLUGIN_HOST_UNAVAILABLE`. PM/QA tái hiện: `GET /api/v1/plugins/runtime/<plugin>/main.js?plugin_token=<JWT>` trả **414 Request-URI Too Large**; `plugin_token` JWT dài **4.303–4.323** ký tự, URI **4.374–4.409** > mặc định Vert.x `max-initial-line-length` **4.096**; config chưa set giới hạn này. Mở **`BUG-324` (High)**; Sprint 20 reopen.

D4 đã sửa: thêm `quarkus.http.limits.max-initial-line-length=16384` (Core + bundle), nginx `client_header_buffer_size 16k`/`large_client_header_buffers 4 16k`, `log_format` dùng `$uri` + bỏ Referer, `proxy_max_temp_file_size 0`; rebuild backend/web image và redeploy local. QA `TR-S20-001` **1.3** PASS — local acceptance scope (D4): cài sạch lại bằng một lệnh **73 s**, rerun **5 s**, 4/4 container healthy, 1 BUSINESS + 1 TENANT_ADMIN, login 200, 9/9 plugin ACTIVE; **browser 9/9 plugin render**, asset `main.js` **200** (không còn 414), **0 `PLUGIN_HOST_UNAVAILABLE`, 0 console.error**, mobile 390×844 overflow 0; log web/backend **0 `plugin_token=`/`eyJ`**; backend 7/7 test PostgreSQL/Redis thật; 11 ảnh nhúng TR §7.3. `BUG-324` **Done (QA)**; `REV-S20-001` **1.5 CLOSED — local acceptance scope (D4)**; 0 Critical/High/Medium/Low. Scope/AC không đổi; đây là bug-fix trong cùng phạm vi local đã chấp thuận.

## 5. Câu hỏi cần người có quyền trả lời

Cột "Trả lời" **để trống** cho đến khi người dùng/chủ dự án trả lời. BA không điền thay, không suy diễn approval.

| Mã | Câu hỏi | Đề xuất của BA | Chặn thiết kế? | Trả lời của người có quyền (để trống) |
| :--- | :--- | :--- | :--- | :--- |
| Q1 | Cấu hình máy chủ tối thiểu mục tiêu? | 2 vCPU / 4 GB / 40 GB SSD; khuyến nghị 4 vCPU / 8 GB. Nếu AC-S20-03 không đạt, nâng tối thiểu hoặc giảm plugin. | Không (chặn nghiệm thu) | **8 vCPU / 16 GB RAM / 160 GB disk.** AC-S20-03 đo lại theo mức này. Nguồn: người dùng phiên chính 2026-12-07. |
| Q2 | "Một công ty duy nhất" là chế độ riêng ẩn hoàn toàn đa tenant, hay chỉ seed một tenant nhưng vẫn giữ platform admin? | `SINGLE_COMPANY` ẩn tenant switcher/quản trị đa tenant; platform support tắt mặc định, bật qua CLI có thời hạn + audit. | Có | **Chấp nhận đề xuất mặc định.** Nguồn: người dùng phiên chính 2026-12-07. |
| Q3 | Bộ plugin mặc định gồm những plugin nào? | 5 plugin `default_install=TRUE`: catalog, org-structure, employee, form, workflow. document-template là add-on tùy chọn nếu bundle ≤ 8 GiB; office-webapp để sau. | Có | **THAY ĐỔI KIẾN TRÚC:** trong `SINGLE_COMPANY`, plugin phải chạy chung cùng Core, **không tách riêng thành từng container nhỏ**; toàn bộ plugin cần dùng trong gói single-tenant được đóng gói/nạp cùng tiến trình Core backend. Không chốt danh sách 5/6/3. `SAAS` giữ nguyên plugin-container. Nguồn: người dùng phiên chính 2026-12-07. |
| Q4 | Có cần Mobile (Ionic) trong gói on-premise nhỏ? | Web-only mặc định; Mobile là profile tùy chọn, không nằm trong bundle/AC bắt buộc. | Không | **Chấp nhận đề xuất mặc định (web-only).** Nguồn: người dùng phiên chính 2026-12-07. |
| Q5 | Hệ điều hành mục tiêu? | Ubuntu 22.04/24.04 LTS và Debian 12, x86_64; không Windows native, không Alpine host, không rootless Docker trong v1. | Có | **Chấp nhận đề xuất mặc định.** Nguồn: người dùng phiên chính 2026-12-07. |
| Q6 | Có cần cài offline/air-gapped ngay trong sprint này? | Có; bundle `docker save` + manifest + SHA-256; không registry. | Có | **Có, làm ngay trong sprint này**, kèm bundle offline `docker save` + SHA-256. Nguồn: người dùng phiên chính 2026-12-07. |
| Q7 | TLS/domain: self-signed, Let's Encrypt hay HTTP nội bộ? | HTTPS mặc định; Let's Encrypt nếu có domain và mở 80/443; self-signed nếu LAN; HTTP chỉ khi bật cờ rõ ràng. | Có | **Chấp nhận đề xuất mặc định.** Nguồn: người dùng phiên chính 2026-12-07. |
| Q8 | Backup tự động hằng ngày? Lưu bao lâu? Có offsite? | Hằng ngày, giữ 7 bản ngày + 4 bản tuần; thư mục cấu hình được; offsite ngoài phạm vi. | Không | **Chấp nhận đề xuất mặc định.** Nguồn: người dùng phiên chính 2026-12-07. |
| Q9 | Email/SMTP: dùng SMTP của khách hay bundled mail server? | Dùng SMTP của khách; không đóng gói mail server; nếu thiếu, tắt email giao dịch và cảnh báo. | Không | **Chấp nhận đề xuất mặc định.** Nguồn: người dùng phiên chính 2026-12-07. |
| Q10 | Quy mô người dùng/tenant mục tiêu? | ≤ 50 người dùng tổng, ≤ 10 đồng thời, 1–3 chi nhánh, ≤ 20 GB dữ liệu/năm; vượt ngưỡng chuyển SaaS/K8s. | Có | **≤ 100 user / ≤ 25 đồng thời.** AC-S20-03 đo lại theo mức này. Nguồn: người dùng phiên chính 2026-12-07. |
| Q11 | Có cần UI first-run wizard hay chỉ CLI? | CLI bắt buộc; wizard web tối giản 3 bước là tùy chọn (công ty, admin, domain/TLS), có `#id` ổn định. | Có | **Chấp nhận đề xuất mặc định (CLI bắt buộc, wizard tùy chọn).** Nguồn: người dùng phiên chính 2026-12-07. |
| Q12 | Chính sách nâng cấp: tự động hay thủ công có xác nhận? | Thủ công có xác nhận, backup trước, health-gate, rollback; không auto-upgrade trong v1. | Không | **Chấp nhận đề xuất mặc định.** Nguồn: người dùng phiên chính 2026-12-07. |
| Q13 | Backup có mã hóa bằng passphrase không? Ai giữ passphrase? | Có; sinh passphrase ngẫu nhiên, lưu file root-only và in một lần; restore bắt buộc passphrase; mất passphrase thì backup không khôi phục được. | Không (chặn AC-S20-09) | **Chấp nhận đề xuất mặc định (backup mã hóa bằng passphrase).** Nguồn: người dùng phiên chính 2026-12-07. |
| Q14 | Hỗ trợ từ xa/platform admin hoạt động thế nào? | Mặc định tắt; bật bằng CLI `support-enable --ttl 24h`, audit đầy đủ; không dùng mật khẩu master dùng chung. | Có (G3) | **Chấp nhận đề xuất mặc định.** Nguồn: người dùng phiên chính 2026-12-07. |

**Trạng thái câu hỏi:** Q1–Q14 đã được trả lời/chấp nhận đề xuất bởi người dùng phiên chính ngày 2026-12-07. Không còn câu hỏi chặn scope. Tuy nhiên Q3 là **thay đổi kiến trúc lớn** (plugin in-process trong `SINGLE_COMPANY`); Architect phải chứng minh khả thi và trả blocker nếu không đảm bảo ranh giới Core/Plugin, Entity Registry, cô lập tenant hoặc đường `SAAS`.

### 5.1. Quyết định blocker Design ready (B-01…B-05)

Nguồn: người dùng phiên chính 2026-12-07, ghi qua điều phối. B-03 là **mở rộng scope có duyệt** (thêm Dockerfile/pipeline cho 6 plugin); không phải chữ ký khách hàng bên ngoài.

| Mã | Quyết định | Tác động / điều kiện |
| :--- | :--- | :--- |
| B-01 | **APPROVED:** cho phép chạy spike S1–S7 trước khi code; cấp `TASK-576` và giao `sdlc-developer`. | Chỉ chốt Design ready và tạo `FEAT-65…70`/`TASK-584…595` sau khi S1–S7 Pass + reviewer kỹ thuật. Nếu fail, PM trình fallback sidecar/plugin-container/đổi AC kèm dữ liệu đo. |
| B-02 | **DEFAULT ACCEPTED:** đo RAM thực tế trong spike trên 8 vCPU/16 GB; giữ ngưỡng idle ≤4 GiB / peak ≤10 GiB. | Nếu vượt, điều chỉnh bundle hoặc ngưỡng theo dữ liệu đo và ghi lại trong TR/ADR; không bỏ qua. |
| B-03 | **CHỌN bổ sung Dockerfile trong Sprint 20:** thêm `deploy/Dockerfile` + pipeline cho 6 plugin còn thiếu (org-structure, employee, form, workflow, attendance, office-webapp) để AC-S20-12 phủ đủ 9 plugin. | Scope expansion approved; task `TASK-577…TASK-583`. Không thay đổi kiến trúc plugin-container `SAAS`. |
| B-04 | **ACCEPTED:** plugin ngoài bundle phải phát hành bundle/version mới; không upload UI động trong luồng on-prem mặc định. | Ghi vào CONF và `DES-ARCH-S20-002`; không dùng image builder/registry trên máy khách. |
| B-05 | **CONFIRMED:** giữ nguyên `TASK-560` tại Sprint 19, không tái sử dụng ID. | Sprint 20 chỉ carry-over backup/restore; liên kết item gốc khi cần. |

## 6. Gate

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Approved 1.1; điều chỉnh nghiệm thu local 1.2** | Người dùng phiên chính | Quyết định Q1/Q3/Q6/Q10 và chấp nhận đề xuất Q2/Q4/Q5/Q7/Q8/Q9/Q11/Q12/Q13/Q14, ghi qua điều phối ngày 2026-12-07; điều chỉnh phạm vi bằng chứng local 2026-12-08 (`CONF-S20-001` 1.2 §4.3); BA không tự ký |
| Design ready | Pending | Architect + reviewer kỹ thuật | SOL/ADR/DES 1.0 Draft/Proposed; **chờ `TASK-576` spike S1–S7 Pass + reviewer kỹ thuật** |
| QA sign-off | Pending | QA | Chưa có; chưa có TP/TR |
| PM đánh giá DoD | Pending | PM | Chưa có |
| Customer acceptance | Pending | Người dùng/khách hàng | Chưa có |
| Closure | Pending | PM sau nghiệm thu | Chưa có |

> **Bước 05/06 đã mở; bước 07 code chưa mở.** PM đã ghi `Scope approval` 1.0, Architect bàn giao `SOL/ADR/DES` 1.0 Draft/Proposed. PM đã tạo item `TASK-576` (spike S1–S7) và `TASK-577…583` (Dockerfile/pipeline) theo quyết định B-01/B-03. **Chỉ sau khi spike Pass + reviewer kỹ thuật mới chốt Design ready và tạo `FEAT-65…70`/`TASK-584…595`.** Đây là quyết định của người dùng phiên chính, không phải chữ ký khách hàng bên ngoài.

## 7. Điều kiện nghiệm thu và bằng chứng QA

1. Một `TR-S20-001` canonical duy nhất trong `08_testing/`; mọi lần chạy lại cập nhật cùng file, tăng version, giữ lịch sử; ảnh nghiệm thu nhúng trong TR, không tách rời.
2. VM sạch cho mỗi kịch bản: online, offline, upgrade N-1 → N, restore máy sạch. Ghi baseline OS, Docker/Compose version, CPU/RAM/disk, ngày giờ.
3. Số đo AC-S20-01/02/03 phải có lệnh và output thật (thời gian, `docker ps`, `docker stats`, `df`, `free`), không chỉ mô tả.
4. AC-S20-04/05/06/12 có kiểm thử browser Desktop ≥ 1280px và Mobile 390x844 cho phần UI; 0 `console.error`; phần tử tương tác có `#id` ổn định.
5. AC-S20-09/10/11 có kịch bản lỗi cố ý (archive hỏng, migration fail, thiếu image) và bằng chứng fail an toàn/rollback, không chỉ happy path.
6. AC-S20-12 có log test backend trên PostgreSQL/Redis thật; không có H2 trong dependency/classpath; `check-docs` Pass.
7. Không đánh Pass cho AC chưa chạy hoặc thiếu bằng chứng; ghi `Blocked`/`Not Run` với lý do.

## 8. Phần chưa làm và chưa kiểm chứng

- **Q1–Q14 và B-01…B-05 đã được trả lời/chấp nhận** bởi người dùng phiên chính ngày 2026-12-07; các ngưỡng Q1/Q10 và hướng B-01/B-03 đã cập nhật.
- **SOL/ADR/DES 1.0 Draft/Proposed đã có** (SOL-S20-001, ADR-S20-001..003, DES-ARCH/DES-DB/DES-API/DES-UI); chưa có reviewer kỹ thuật độc lập và **chưa chốt Design ready**.
- **Đã có item** `TASK-576` (spike S1–S7) và `TASK-577…583` (pipeline + 6 Dockerfile); **chưa có `FEAT-65…70`/`TASK-584…595`** cho tới khi spike Pass.
- **Chưa có QA** trên VM sạch; chưa đo thời gian/RAM/container/disk thực tế; chưa có ảnh.
- **`check-docs`**: BA không chạy được trong phiên của mình (không có shell); PM đã chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs`, exit 0, 0 lỗi tại thời điểm 2026-12-07.
- **Chưa xác minh** build image production và compose on-prem; spike S1–S7 + pipeline TASK-577 sẽ chứng minh.
- **B-04 đã chốt** bundle/version; **B-03 đã mở scope** 6 Dockerfile; **B-05** giữ `TASK-560` tại Sprint 19.
- **Chưa có** license/billing, offsite backup, multi-server HA, migration tenant SaaS sang on-prem.

## 9. Truy vết

| Nguồn | Phân tích | Đối chuẩn | Xác nhận |
| :--- | :--- | :--- | :--- |
| [RAW-S20-001](../01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md) nguyên văn + C-01…C-08 | [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) P1–P8, US-S20-01…11, BR-S20-01…16 | [BENCH-S20-001](../03_benchmarks/01_BENCH-S20-001_onpremise_one_click_benchmarks.md) L01–L16 | `CONF-S20-001` AC-S20-01…12, Q1–Q14 |
| C-01 multi-tenant/RLS | BR-S20-03, US-S20-04, AC nháp ACD-05/13 | L07/L15 | AC-S20-05, AC-S20-12 |
| C-02 Core/Plugin + Entity Registry | BR-S20-11, US-S20-09, ACD-06 | L03/L10 | AC-S20-06 |
| C-03 cấm H2 | BR-S20-16, ACD-14 | L15 | AC-S20-12 |
| C-04 migration/backup/rollback | BR-S20-08/09, US-S20-05/06 | L06/L07/L08 | AC-S20-09, AC-S20-10 |
| C-05 dịch vụ nặng tắt mặc định | BR-S20-04, ACD-02 | L09 | AC-S20-02 |
| C-06 không hạ cấp bảo mật | BR-S20-06/13/15 | L05/L13/L16 | AC-S20-07, AC-S20-08, AC-S20-12 |
| C-07 một máy chủ, không K8s | Topology ANL mục 5, ACD-02 | L11/L12 | AC-S20-02 |
| C-08 tài liệu + QA máy sạch | US-S20-08/11, ACD-12/14 | L12/L16 | AC-S20-12 |

## 10. Bước tiếp theo

1. Người dùng phiên chính đã trả lời Q1/Q3/Q6/Q10, chấp nhận đề xuất cho các câu còn lại và quyết B-01…B-05; `CONF-S20-001` 1.1 ghi nguồn/ngày/phiên bản.
2. PM đã chuyển Scope approval sang Approved, mở bước 05/06, tạo `TASK-576…583` và giao `sdlc-developer` chạy spike + bổ sung Dockerfile/pipeline.
3. `sdlc-developer` báo kết quả S1–S7, RAM, danh sách plugin build được, SaaS regression; reviewer kỹ thuật xác nhận.
4. Nếu spike Pass + reviewer: PM chốt Design ready, tạo `FEAT-65…70`/`TASK-584…595`, giao Developer code. Nếu fail: PM trình fallback sidecar/plugin-container/đổi AC kèm dữ liệu đo để người dùng quyết.
5. QA lập `TP-S20-001`, cài trên VM sạch và cập nhật một `TR-S20-001` canonical.

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Khởi tạo scope/AC Sprint 20; 12 AC; Q1–Q14; gate Pending; chưa mở 05/06/07 | `sdlc-ba`, từ work order PM ngày 2026-12-07; chưa có xác nhận của người có quyền |
| 1.0 | 2026-12-07 | **Scope approval Approved.** Q1 = 8 vCPU/16 GB/160 GB; Q3 = plugin in-process cùng Core cho `SINGLE_COMPANY`, `SAAS` giữ plugin-container; Q6 = offline ngay; Q10 = ≤100 user/≤25 đồng thời; các câu còn lại dùng đề xuất mặc định. Cập nhật AC-S20-01/02/03/05/06/12, topology 4–5 container, ràng buộc kiến trúc mục 4.2, mở bước 05 | Người dùng phiên chính 2026-12-07 (nguồn: điều phối ghi lại); PM ghi nhận; BA không tự ký |
| 1.1 | 2026-12-07 | **B-01…B-05 resolved:** B-01 cho phép spike S1–S7 (`TASK-576`); B-02 đo RAM giữ ngưỡng 4/10 GiB; B-03 mở scope 6 Dockerfile/pipeline (`TASK-577…583`) và AC-S20-12 phủ 9 plugin; B-04 chấp nhận bundle/version; B-05 giữ `TASK-560` tại Sprint 19. Design ready vẫn Pending tới khi spike Pass + reviewer | Người dùng phiên chính 2026-12-07 qua điều phối; PM ghi nhận |
| 1.2 | 2026-12-08 | **Điều chỉnh phạm vi bằng chứng nghiệm thu (D3):** kết quả bắt buộc là một lệnh cài chạy được trên Windows 10 + Docker Desktop hiện tại, mở port web local `http://localhost:8080`, first-run 1 BUSINESS + 1 TENANT_ADMIN, login admin, chặn tenant thứ hai 403 + audit, 9/9 plugin cài được ACTIVE, preflight local + audit denial, backup/restore/doctor smoke; **không** test VM Linux/HTTPS/air-gap/môi trường ngoài — reverse proxy/TLS chỉ hướng dẫn trong docs và `--profile tls config` hợp lệ. Thêm §4.3 LAS-01…LAS-08; các AC VM/HTTPS/air-gap/SaaS giữ `Not Run` và chuyển backlog production hardening | Người dùng phiên chính 2026-12-08 (tin nhắn trực tiếp); PM ghi nhận; BA không tự ký |
| 1.3 | 2026-12-08 | **D4 bug-fix note — `BUG-324` High:** UI plugin `PLUGIN_HOST_UNAVAILABLE` do asset runtime 414 vì `plugin_token` JWT 4,3 KB > `max-initial-line-length` 4.096; sửa config Core/bundle + nginx buffer/log redaction, rebuild/redeploy. QA `TR-S20-001` 1.3 PASS browser 9/9 plugin, asset 200, 0 console.error; `REV-S20-001` 1.5 CLOSED lại — local acceptance scope (D4). Scope/AC không đổi; không mở lại scope | PM từ báo cáo người dùng 2026-12-08 và QA retest D4 |
