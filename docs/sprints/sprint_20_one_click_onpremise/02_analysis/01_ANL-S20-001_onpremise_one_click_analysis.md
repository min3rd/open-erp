# Phân Tích Yêu Cầu — Sprint 20: One-click On-Premise cho Công ty nhỏ

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ANL-S20-001 / Phân tích yêu cầu / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / 2026-12-07 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; PM đối soát nguồn |
| Đầu vào | [RAW-S20-001](../01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md) 0.2; [READ-S20-001](../00_READING_GUIDE.md) 0.1; baseline `develop` commit `8281238e`, ngày khảo sát 2026-12-07 |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [RAW-S20-001](../01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md) / [BENCH-S20-001](../03_benchmarks/01_BENCH-S20-001_onpremise_one_click_benchmarks.md) · [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) |

## 1. Tóm tắt điều hành

Yêu cầu gốc là giảm "độ phình" khi triển khai open-erp cho **một công ty duy nhất** và cung cấp **cài đặt một lệnh** trên máy chủ on-premise, với chi phí vận hành thấp nhất. Phân tích repo tại baseline cho thấy vấn đề không chỉ là số container: gói triển khai hiện tại thiếu một entrypoint cài đặt, thiếu topology tự đứng (bản `docker-compose.prod.yml` không định nghĩa database/redis/kafka mà nó trỏ tới), thiếu first-run tạo công ty, và plugin runtime phụ thuộc Docker socket + image builder + registry ngay trên máy khách.

Sprint 20 vì vậy phải giải quyết đồng thời sáu nhóm: installer, topology tối thiểu, chế độ single-company, plugin runtime on-premise, vận hành backup/restore/upgrade/rollback, và tài liệu/QA trên máy ảo sạch. Tài liệu này **phân tích yêu cầu**, không thiết kế kỹ thuật và không chốt phương án thay Architect.

### 1.1. Kết luận chính

1. "Một lệnh" là khả thi về mặt nghiệp vụ, nhưng chỉ khi installer bao gồm **preflight, sinh secret, render cấu hình, lấy image, khởi chạy, health-gate, first-run và in thông tin truy cập**. Một script chỉ chạy `docker compose up` không đáp ứng.
2. Mục tiêu "≤ 6 container" trong reading guide **xung đột** với kiến trúc plugin hiện tại (mỗi plugin là một container riêng). Cần đo theo "dịch vụ nền tảng" và "container plugin", đồng thời chốt lại bộ plugin mặc định tại Q3.
3. Plugin runtime là rủi ro lớn nhất: 6/9 plugin chưa có `deploy/Dockerfile`, image production của backend không chứa Docker CLI, và cấu hình mặc định vẫn bật image builder + push registry.
4. Chế độ single-company hiện chưa tồn tại trong mã nguồn; các endpoint đăng ký công khai luôn bật và luồng xác thực email tự tạo tenant cá nhân. Cần cờ triển khai và luật chặn đăng ký sau first-run, không cần fork schema.
5. Backup/restore/upgrade chưa có lệnh hợp nhất; các script hiện có gắn với tên container và database dev (`openerp-postgres-primary`, `openerp_dev`), chưa phù hợp bàn giao cho khách tự vận hành.

## 2. Problem statement định lượng bằng bằng chứng repo

Mọi con số dưới đây là kết quả đọc file tại baseline `8281238e`, không phải số đo production.

**Số bước bootstrap thủ công:** đếm từ 4 guide hiện có, để có một URL đăng nhập cho một công ty cần **12–14 bước** tùy cách gộp: cài Docker/Compose; cài Node/make nếu dùng script repo; build image; cấp PostgreSQL/Redis; sinh JWT key; đặt bootstrap secret; đặt email bootstrap; đặt AES key; đặt DB/Redis credential; cấu hình CORS/frontend URL; chạy backend/web; đăng ký tenant công ty; cài/provision plugin; dựng reverse proxy/TLS. Không có bước nào được tự động hóa trong một entrypoint hiện tại.

| Mã | Vấn đề | Bằng chứng tại baseline | Hệ quả với một công ty | Nhóm |
| :--- | :--- | :--- | :--- | :--- |
| P1 | Cấu trúc compose phình và phân mảnh theo profile | `docker-compose.yml` có **19 service definition** và **11 tên profile** (`dev`, `test`, `full`, `replica`, `pgbouncer`, `mongo`, `kafka`, `storage`, `mail`, `registry`, `av`). Tổng `resources.limits.memory` khai báo của 17 service có limit là **9.472 MB** trên tất cả profile (không chạy đồng thời). Tập chạy `dev` (postgres, redis, backend, catalog-system, web, mobile) có limit cộng dồn **4.352 MB**, chưa tính container plugin sinh động. | Người vận hành phải hiểu nhiều profile; một bản chạy thật vẫn kéo theo container dev và plugin. | G2 |
| P2 | Bản "production" không tự đứng một mình | `deployments/docker/docker-compose.prod.yml` chỉ có **2 service** (`backend`, `web`); backend trỏ `postgres-primary`, `redis`, `kafka` nhưng cả ba không được định nghĩa. Không đặt `QUARKUS_DATASOURCE_USERNAME/PASSWORD` nên rơi về mặc định dev `openerp/openerp_dev_password`; không mount JWT key (prod profile trỏ `/deploy/secrets/jwt/*.pem`); không đặt `OPENERP_SECURITY_AES_KEY` (prod không có default); không có bootstrap secret; CORS/frontend URL dùng mặc định hardcoded `openerp.9ms.io.vn`; không healthcheck, volume, resource limit, reverse proxy/TLS. Ngoài ra `npm run build:images` dùng context repo root nhưng root **không có** `pom.xml`, `.mvn/`, `package-lock.json`; `Dockerfile.backend` lại `COPY pom.xml`/`.mvn/`/`src/` và `Dockerfile.web` chạy `npm ci`/`npm run build` tại root rồi copy `dist/openerp-web/browser`, không khớp cấu trúc monorepo hiện tại. | `deploy:staging`/`deploy:prod` không thể là gói cài hoàn chỉnh; chạy sẽ lỗi cấu hình, dùng credential dev, không build được image hoặc không kết nối được DB. | G1, G2 |
| P3 | K8s production quá nặng cho một máy | `base`: backend 2 replica × limit 1 GiB = 2 GiB; web 2 × 256 MiB = 0,5 GiB; PgBouncer 2 × 128 MiB = 0,25 GiB, tổng **2,75 GiB** trước PostgreSQL/Redis/Kafka. Overlay production: backend **5 replica** × 1 GiB = 5 GiB, web 3 × 256 MiB = 0,75 GiB, PgBouncer 0,25 GiB, cộng Plugin Gateway 2 × 512 MiB = 1 GiB, tổng **7 GiB limit**, chưa tính DB/Redis và image pull. Ingress yêu cầu TLS secret; không có manifest PostgreSQL/Redis. | Cần kỹ năng K8s, nhiều manifest và tài nguyên; không phù hợp mục tiêu "một máy chủ, một công ty". | G2 |
| P4 | Bootstrap thủ công, không có first-run công ty | Không có `install.sh`, `.env.example`, endpoint setup hay wizard first-run. Tài liệu yêu cầu tối thiểu: cài Docker/Compose, build image, cấp PostgreSQL/Redis, sinh JWT key, export `OPENERP_ADMIN_BOOTSTRAP_SECRET`, export `OPENERP_PLATFORM_BOOTSTRAP_EMAILS`, đặt `OPENERP_SECURITY_AES_KEY`, cấu hình CORS/frontend URL, chạy backend/web, gọi `registerBusiness`, cài plugin. `PlatformBootstrapService` chỉ tạo **platform SUPER_ADMIN**, không tạo tenant công ty. Có **9 nhóm secret** không có generator tập trung (JWT, AES, DB, Redis, bootstrap, plugin master key, plugin mTLS CA/server/client, document-template HMAC/verify/secret, SMTP). | Dễ sai, khó lặp lại, không có health-gate hoặc rollback; người IT kiêm nhiệm không thể tự làm theo tài liệu dev. | G1, G3 |
| P5 | Single-company chưa được thực thi | `AuthService.registerBusiness` tạo tenant cho bất kỳ email mới; `registerPersonal`/`verifyEmail` tự tạo **tenant cá nhân**; `resolveTenantAndIssueToken` trả danh sách tenant khi user có nhiều hơn một. Không có cờ `SAAS`/`SINGLE_COMPANY` hay chặn đăng ký công khai. Tenant switcher chỉ ẩn khi user có đúng một tenant, nhưng platform portal và quản trị đa tenant vẫn tồn tại. | Một công ty vẫn đi qua mô hình nền tảng nhiều tenant; người dùng khác có thể tạo tenant mới; không có first-run công ty/admin chuẩn. | G3 |
| P6 | Plugin runtime cần build + registry + Docker socket | `ProcessPluginRuntimeDeployer` chạy `docker run` cho mỗi `(plugin, version, scope)`, mặc định **512 MB / 0,5 CPU** mỗi container. `application.properties` đặt `openerp.plugin.image-builder=docker`, `builder.push=true`, `internal-registry=openerp-registry.local`. Chỉ **3/9 plugin** có `deploy/Dockerfile` (`catalog`, `document-template`, `in-app-notification`); manifest plugin dùng `distribution.registry_url` rỗng. `src/backend/Dockerfile` (dev) có Docker CLI, nhưng `deployments/docker/Dockerfile.backend` (prod) **không có** Docker CLI. | Không thể cài plugin trên máy khách nếu không build image, không có registry, hoặc không cấp socket; prod image hiện không chạy được deployer `docker`. | G4 |
| P7 | Vận hành thiếu lệnh hợp nhất | **55 migration Core** (`V1.0.0`…`V10.2.1`), `quarkus.flyway.migrate-at-start=true`, `baseline-on-migrate=true`; không có migration guard so sánh phiên bản app/DB. `scripts/ops/tenant-db-ops.mjs` và `tenant-schema-backup.mjs` mặc định gắn `openerp-postgres-primary`/`openerp_dev`, chỉ phục vụ backup schema tenant, không backup object storage + secret + toàn bộ database. Không có lệnh `backup`/`restore`/`upgrade`/`rollback` hợp nhất. `TASK-560` (Sprint 19) còn backlog dashboard/staging restore. | Không đủ an toàn để bàn giao khách tự vận hành; nâng cấp lỗi có thể mất dữ liệu hoặc không quay lại được. | G5 |
| P8 | Tài liệu triển khai lệch và thiếu luồng on-premise | 4 guide hiện có thiên về dev/staging/K8s; chưa có one-click, offline, single-company, backup định kỳ, restore máy sạch. `local_setup_guide.md` ghi "toàn bộ 8 dịch vụ" nhưng profile `full` thực tế có **10 service**; `k8s_production_guide.md` ghi host `staging.openerp.vn`/`app.openerp.vn` trong khi overlay dùng `staging.openerp.9ms.io.vn`/`openerp.9ms.io.vn`. | Người nhận bàn giao phải suy luận; tài liệu không đủ để QA đối chiếu hoặc khách tự chạy. | G6 |

### 2.1. Phần đã có, phải tái sử dụng (không xây lại)

| Thành phần | Vị trí | Cách Sprint 20 kế thừa |
| :--- | :--- | :--- |
| Luồng tạo tenant + admin công ty | `AuthService.registerBusiness` | Dùng lại nghiệp vụ tạo `Tenant` BUSINESS, `UserTenant` TENANT_ADMIN, role defaults, provisioning plugin; first-run gọi qua CLI/API nội bộ thay vì tạo schema mới. |
| Bootstrap idempotent, secret-gated | `PlatformBootstrapService` | Giữ nguyên mẫu "chỉ chạy khi thiếu, thiếu secret thì bỏ qua an toàn"; mở rộng cho first-run công ty nếu cần. |
| Trừu tượng deployer | `ProcessPluginRuntimeDeployer` (`docker`/`kubernetes`/`noop`) | Không phá interface; on-premise chọn mode không build/không registry. |
| Lưu trữ local | `LocalObjectStorage`, `OfficeBlobStore` (local disk mặc định), `doctpl.files.storage-dir` | Không cần MinIO cho gói nhỏ; phải mount volume bền vững và đưa vào backup. |
| Migration và snapshot | Flyway 55 migration; `PluginSnapshotService`; `scripts/ops/tenant-schema-backup.mjs` | Dùng làm nền migration guard/backup; không tạo cơ chế migration thứ hai. |
| Health endpoint | `/q/health/ready`, `/q/health/live` của backend và plugin | Installer health-gate dựa trên các endpoint này. |
| Offline CLI quản trị | `PlatformAdminCli` trong backend | Dùng cho hỗ trợ khẩn cấp; không tạo công cụ trùng. |

## 3. Persona và quy mô mục tiêu

Các số quy mô dưới đây là **giả định của BA**, phải được chốt tại Q1/Q10; không phải số liệu vận hành đã kiểm chứng.

| Persona | Bối cảnh | Điều họ cần | Tiêu chí thành công |
| :--- | :--- | :--- | :--- |
| Chủ doanh nghiệp nhỏ | 10–50 nhân sự, 1–3 chi nhánh, không có IT chuyên trách; ngân sách hạ tầng thấp | Cài một lần, dùng ngay; không quan tâm container/tenant | Trong ≤ 15 phút có URL đăng nhập, tài khoản admin, dữ liệu mẫu; chi phí máy chủ tối thiểu |
| IT kiêm nhiệm | Biết Linux cơ bản, Docker cơ bản; không biết K8s | Lệnh cài rõ, lỗi preflight dễ hiểu, backup/restore một lệnh, có chẩn đoán | Tự cài lại/khôi phục được theo runbook; không cần gọi nhà cung cấp cho sự cố thường gặp |
| Nhà cung cấp triển khai | Cài hộ nhiều khách, cần chuẩn hóa | Bundle offline, checklist, log/doctor, cập nhật an toàn | Cùng một bundle cài được nhiều khách; hỗ trợ từ xa có kiểm soát |
| Platform support | Hỗ trợ kỹ thuật nền tảng | Truy cập có thời hạn, có audit, không phá RLS | Hỗ trợ được khi khách đồng ý; mọi hành động có audit; không đọc chéo tenant |
| Người dùng cuối | Nhân viên công ty | Đăng nhập, dùng plugin mặc định trên Desktop; Mobile nếu bật | Không thấy khái niệm tenant; luồng nghiệp vụ chạy end-to-end |
| QA | Kiểm thử trên VM sạch | Số đo lặp lại được, `#id` ổn định, log/ảnh | AC Pass/Fail có bằng chứng; không tuyên bố Pass khi thiếu số đo |

### 3.1. Quy mô mục tiêu đề xuất (giả định, chờ chốt)

| Hạng mục | Đề xuất | Ghi chú |
| :--- | :--- | :--- |
| Số công ty | 1 | Chế độ `SINGLE_COMPANY` |
| Tổng người dùng | ≤ 50 | Không phải số đồng thời |
| Người dùng đồng thời | ≤ 10 | Đo tại AC-S20-03 |
| Chi nhánh | 1–3 | Dùng `org-structure` mặc định |
| Dữ liệu/năm | ≤ 20 GB | Gồm tệp đính kèm; vượt ngưỡng chuyển SaaS/K8s |
| Máy chủ tối thiểu | 2 vCPU / 4 GB RAM / 40 GB SSD | Đề xuất; khuyến nghị 4 vCPU / 8 GB |
| Hệ điều hành | Ubuntu 22.04/24.04 LTS, Debian 12, x86_64 | Không hỗ trợ Windows native, Alpine host, rootless Docker trong v1 |
| Trình duyệt | Chrome/Edge/Firefox bản hiện đại | Mobile chỉ khi bật Q4 |

## 4. Định nghĩa đo được của "1-click install"

"Một lệnh" trong Sprint 20 được hiểu là **một entrypoint duy nhất** trên máy chủ Linux đã có Docker Engine và Docker Compose plugin, thực hiện tuần tự:

| Bước | Nội dung bắt buộc | Bằng chứng |
| :--- | :--- | :--- |
| 1. Preflight | Kiểm tra OS/arch, quyền sudo, phiên bản Docker/Compose, RAM/disk khả dụng, port 80/443/8080/5432/6379/9090, DNS/domain, clock skew, kết nối internet (trừ offline) | Log preflight có từng mục Pass/Fail; lỗi có mã và hướng dẫn |
| 2. Lập kế hoạch | Chọn mode `SAAS`/`SINGLE_COMPANY`, bộ plugin, domain/TLS, đường dẫn dữ liệu | File plan in ra trước khi thay đổi hệ thống |
| 3. Sinh secret | JWT keypair, AES key, DB/Redis password, bootstrap secret, plugin master key, plugin mTLS, secret plugin, SMTP nếu có | File secret quyền 0600; không in ra màn hình |
| 4. Render cấu hình | Sinh `.env`/compose override từ template; không sửa tay | Diff cấu hình được lưu |
| 5. Lấy image | Online: pull theo digest; offline: `docker load` từ bundle có checksum | Danh sách image + digest khớp manifest |
| 6. Khởi chạy | `docker compose up -d` theo thứ tự phụ thuộc; không build image trên máy khách | Container healthy, không restart loop |
| 7. Health-gate | PostgreSQL `pg_isready`, Redis `PONG`, backend `/q/health/ready`, web HTTP 200, plugin `/q/health/ready`, migration thành công | Gate fail thì dừng, không in "success" |
| 8. First-run | Tạo đúng một tenant công ty + một admin; seed role/default plugin; không tạo tenant cá nhân | Đăng nhập được; truy vấn đếm tenant = 1 |
| 9. In thông tin | URL, email admin, cách đổi mật khẩu, vị trí log/backup, lệnh doctor | Không in secret |
| 10. Bàn giao | Ghi phiên bản, digest bundle, thời gian, kết quả từng bước vào file cài đặt | Có thể `--resume`/chẩn đoán sau |

**Định nghĩa "không sửa file thủ công":** người dùng chỉ cung cấp tối đa 3 giá trị bắt buộc (domain, email admin, tên công ty) qua flag hoặc prompt; mọi file cấu hình do installer sinh. Nếu người dùng phải mở editor để sửa compose/env, AC-01 Fail.

**Định nghĩa "idempotent":** chạy lại trong 10 phút không tạo tenant/admin/secret trùng; chạy lại sau lỗi tiếp tục từ bước lỗi, không phá dữ liệu đã có.

## 5. Topology tối thiểu và storage

### 5.1. Topology đề xuất

| Thành phần | Vai trò | Mặc định | Ghi chú |
| :--- | :--- | :--- | :--- |
| Reverse proxy | TLS, định tuyến `/api` và `/`, nén, giới hạn body | Có | Có thể là Nginx/Traefik/Caddy; Architect chốt |
| Web | Phục vụ Angular build tĩnh | Có | 1 container |
| Backend | Quarkus API + gRPC plugin gateway | Có | 1 container; JVM |
| Plugin runtime | Container plugin theo bộ mặc định | Có | 1 container/plugin; không build tại chỗ |
| PostgreSQL | Dữ liệu chính | Có | 1 instance; volume bền vững |
| Redis | Session/cache/lock | Có | 1 instance; volume nếu cần persistence |
| Kafka / MongoDB / Read-Replica / PgBouncer / MinIO / ClamAV / Mailpit / Registry | Dịch vụ nặng hoặc hạ tầng phụ | **Tắt** | Chỉ bật qua profile/cờ rõ ràng; tài liệu hóa |

**Đếm container:** 5 dịch vụ nền tảng (proxy, web, backend, PostgreSQL, Redis) + 1 container cho mỗi plugin mặc định. Không có container "plugin runtime" riêng; plugin runtime chính là các container plugin. Với bộ 5 plugin đề xuất, tổng là 10; với bộ 3 plugin, tổng là 8. Con số "≤ 6" trong reading guide chỉ đạt nếu gộp plugin vào backend hoặc chỉ chạy 1 plugin, cả hai đều không phù hợp kiến trúc hiện tại. Đây là **xung đột nguồn cần chốt tại Q3**, không phải lỗi của AC.

### 5.2. Storage khi không có MinIO

| Nhu cầu | Cơ chế hiện có | Điều kiện on-premise |
| :--- | :--- | :--- |
| Artifact/plugin storage của Core | `openerp.storage.provider=local` chọn `LocalObjectStorage`; đây là **build-time property** (`@IfBuildProperty`), không đổi runtime | Image backend phải build với `local`; đặt `openerp.storage.local.dir` tuyệt đối và mount volume; mặc định hiện là `java.io.tmpdir`, sẽ mất khi recreate container nếu không cấu hình |
| Tệp Office | `OfficeBlobStore` dùng local disk mặc định, MinIO chỉ khi có `office.document.minio-endpoint` | Mount volume cho `office.document.storage-dir`; đưa vào backup |
| Tệp document-template | `doctpl.files.storage-dir` mặc định `data/document-template-files` | Mount volume; đưa vào backup |
| Snapshot plugin | `PluginSnapshotService` + MinIO `plugin-snapshots` | Nếu không MinIO, phải có thư mục local tương đương hoặc tắt snapshot/rollback plugin; Architect chốt |
| Backup | Chưa có lệnh hợp nhất | Backup phải gồm PostgreSQL + tất cả volume trên + file secret |

**Ràng buộc:** không được tuyên bố "local storage hoạt động" nếu chưa chứng minh tệp tồn tại sau `docker compose down/up`, sau backup/restore, và sau nâng cấp image. Đây là nội dung AC-S20-09 và một phần AC-S20-06.

## 6. Chế độ single-company

### 6.1. Đề xuất mô hình

- Cờ triển khai: `openerp.deployment.mode=SAAS|SINGLE_COMPANY` (tên đề xuất; Architect có thể đổi, phải có lý do và cập nhật ADR). Cờ này là **cấu hình triển khai**, không phải thuộc tính tenant và không thay `TenantType`.
- `SINGLE_COMPANY` không tạo schema riêng, không bỏ `tenant_id`, không tắt RLS. Dữ liệu vẫn tenant-scoped; chỉ khác hành vi đăng ký, UI quản trị và first-run.
- First-run tạo đúng một tenant `BUSINESS` + một user `TENANT_ADMIN`; không tạo tenant `PERSONAL`; không cho đăng ký công khai tenant thứ hai sau first-run.
- UI người dùng thường: không hiển thị tenant switcher, không hiển thị màn hình platform/quản trị đa tenant; deep link tới route platform trả 403.
- Platform support: tài khoản `SUPER_ADMIN` không hiển thị cho tenant; nếu bật, phải qua CLI có thời hạn + audit (Q2/Q14). Không dùng chung mật khẩu master.
- Chuyển mode: chỉ cho `SAAS → SINGLE_COMPANY` khi đúng một tenant BUSINESS; ngược lại từ chối. `SINGLE_COMPANY → SAAS` không tự động mở đăng ký nếu chưa có xác nhận.
- Các job vòng đời tenant (TRIAL → EXPIRED, PENDING_DELETION → DELETED) phải không xóa công ty duy nhất ngoài ý muốn; cần cấu hình trạng thái vĩnh viễn hoặc tắt lifecycle cho tenant duy nhất. Đây là điểm cần DES xác nhận.

### 6.2. Điểm chưa xác định

- Có giữ đăng ký cá nhân (`registerPersonal`) trong `SINGLE_COMPANY` không? Đề xuất BA: tắt, vì mỗi người dùng cá nhân sẽ tạo thêm tenant và phá khái niệm "một công ty".
- Có cho phép mời người dùng ngoài công ty vào tenant không? Đề xuất: có, qua lời mời của TENANT_ADMIN, không tạo tenant mới.
- Platform admin có được impersonate tenant trong `SINGLE_COMPANY` không? Đề xuất: chỉ khi bật support mode có thời hạn, audit đầy đủ; mặc định tắt.

## 7. Plugin runtime on-premise: lựa chọn và trade-off

Đây là **phân tích lựa chọn**, không phải quyết định. Architect chốt tại `ADR-S20-002`.

| Phương án | Cách làm | Ưu điểm | Nhược điểm/rủi ro | Khi nào phù hợp |
| :--- | :--- | :--- | :--- | :--- |
| A. Prebuilt images + compose tĩnh | Build sẵn image core + từng plugin, pin digest; compose khai báo container plugin mặc định; installer pull/load | Không cần build/registry/socket tại khách; deterministic; offline dễ | Bộ plugin cố định theo bản phát hành; thêm plugin phải phát hành bundle mới; hiện 6/9 plugin chưa có deploy Dockerfile | Khuyến nghị cho mặc định |
| B. Bundle `docker save` | Đóng gói tất cả image vào tar + checksum; installer `docker load` | Air-gapped; không phụ thuộc registry | Dung lượng lớn; cần kiểm tra checksum; cập nhật toàn bộ bundle | Khuyến nghị cho offline |
| C. Giữ deployer Docker, bỏ image builder/registry | Backend dùng Docker CLI/socket để `docker run` image đã có sẵn | Linh hoạt bật/tắt plugin; tái sử dụng deployer hiện có | Cần Docker CLI trong image prod (hiện thiếu); cấp socket là rủi ro bảo mật cao; khó giới hạn tài nguyên; không deterministic | Chỉ opt-in cho khách nâng cao |
| D. Một container "plugin host" chạy nhiều plugin | Gộp nhiều plugin vào một process/container | Giảm số container | Phá cô lập/lifecycle độc lập; refactor lớn; không có tiền lệ trong repo | Không khuyến nghị |
| E. Nhúng plugin vào backend | Build plugin vào backend image | Ít container nhất | Phá ranh giới Core/Plugin; không đăng ký Entity Registry độc lập; trái AGENTS.md | Loại |

**Đề xuất của BA để Architect cân nhắc (Architect quyết định tại ADR):** A + B cho bộ mặc định; C chỉ là tùy chọn nâng cao có cảnh báo và không nằm trong AC bắt buộc. Lý do: mục tiêu là giảm chi phí vận hành và lỗi tại khách, không phải giữ khả năng cài plugin tùy ý. Điều kiện để A khả thi: bổ sung `deploy/Dockerfile` cho 4 plugin mặc định còn thiếu (org-structure, employee, form, workflow) và cho attendance nếu được chọn, kèm pipeline publish image theo digest; đây là việc của G4, không phải BA.

**Ràng buộc bắt buộc dù chọn phương án nào:**
- Không build image trên máy khách trong luồng cài mặc định.
- Không yêu cầu registry nội bộ hoặc tài khoản registry công khai khi cài offline.
- Mỗi plugin vẫn là module độc lập, có `plugin.json`, entity đăng ký Entity Registry, không gọi REST trực tiếp plugin khác.
- Nếu dùng Docker socket, phải ghi rõ trong ADR, cảnh báo bảo mật, và không bật mặc định.
- Nếu platform support cần plugin scope `system` (ví dụ catalog system), container system-scope phải được tính thêm vào ngưỡng hoặc tắt trong `SINGLE_COMPANY`; không được bỏ qua khi đếm container/RAM.

## 8. Phạm vi

### 8.1. Trong phạm vi

| Nhóm | Nội dung | FEAT dự kiến |
| :--- | :--- | :--- |
| G1. Installer | Entrypoint một lệnh; preflight; sinh secret; render cấu hình; pull/load image; start; health-gate; first-run; in thông tin; resume/idempotent; bundle offline | FEAT-65 |
| G2. Topology tối thiểu | Compose profile on-premise; reverse proxy + TLS; resource limit; healthcheck; dịch vụ nặng tắt mặc định | FEAT-66 |
| G3. Single-company | Cờ mode; seed một tenant/admin; chặn đăng ký thứ hai; ẩn UI đa tenant; giữ tenant_id/RLS; support mode | FEAT-67 |
| G4. Plugin runtime | Bộ plugin mặc định; image prebuilt/pinned; không builder/registry; storage local; Entity Registry | FEAT-68 |
| G5. Vận hành | Backup/restore có checksum; upgrade/rollback; migration guard; doctor/diagnostics; lịch backup | FEAT-69 |
| G6. Tài liệu & QA | Deployment guide on-premise; operator runbook; user guide first-run có ảnh; QA VM sạch; đo lường; check-docs | FEAT-70 |

### 8.2. Ngoài phạm vi

1. Thay thế hoặc hạ cấp gói Kubernetes cho khách lớn; K8s production giữ nguyên.
2. Thêm nghiệp vụ mới hoặc thay đổi scope Sprint 17/18.
3. Bán license/billing, quản lý subscription, marketplace plugin công khai.
4. Đưa nghiệp vụ vào Core; bỏ `tenant_id`/RLS; fork schema.
5. Dùng H2/in-memory DB cho luồng chính.
6. Multi-server HA, multi-region, DR toàn cầu, offsite backup tự động.
7. Đóng gói mail server thật, MinIO, Kafka, MongoDB, read-replica, PgBouncer, ClamAV trong gói mặc định.
8. Mobile app trong bundle mặc định; chỉ là tùy chọn bật sau.
9. Hỗ trợ Windows native, macOS host, Alpine host, rootless Docker trong v1.
10. Migration dữ liệu từ một tenant SaaS đang chạy sang on-premise; chỉ chấp nhận backup/restore cùng phiên bản.
11. SSO/LDAP, tích hợp thanh toán, cổng thông tin khách hàng.
12. Tự động nâng cấp không cần xác nhận.

### 8.3. Giả định

- A1: Khách có máy chủ Linux x86_64, quyền sudo, Docker Engine + Compose plugin; không có K8s.
- A2: Có domain hoặc chấp nhận self-signed cho LAN; nếu không, HTTP chỉ khi bật cờ rõ ràng.
- A3: Có SMTP của khách hoặc chấp nhận tắt email giao dịch.
- A4: Dữ liệu ban đầu nhỏ (≤ 20 GB/năm); không cần read-replica.
- A5: Một công ty, một tenant; không cần multi-tenant UI cho người dùng thường.
- A6: Bộ plugin mặc định đủ dùng; plugin khác là tùy chọn có bundle riêng.
- A7: Người vận hành đọc được tiếng Việt/tiếng Anh và làm theo lệnh copy-paste.

## 9. User stories

| Mã | Câu chuyện | Truy vết | AC |
| :--- | :--- | :--- | :--- |
| US-S20-01 | Là chủ doanh nghiệp nhỏ, tôi muốn cài toàn bộ hệ thống bằng một lệnh trên máy chủ của mình, để không phải thuê DevOps hoặc đọc tài liệu dài. | RAW mục 1; P1, P4 | AC-S20-01 |
| US-S20-02 | Là IT kiêm nhiệm, tôi muốn installer kiểm tra môi trường trước và báo lỗi rõ ràng, để tôi sửa đúng vấn đề thay vì đoán. | P1, P4 | AC-S20-01 |
| US-S20-03 | Là IT kiêm nhiệm, tôi muốn first-run tạo sẵn công ty và tài khoản quản trị, để tôi đăng nhập được ngay mà không sửa file cấu hình. | P4, P5 | AC-S20-04 |
| US-S20-04 | Là nhân viên công ty, tôi muốn giao diện chỉ có một công ty và không thấy tenant switcher/quản trị đa tenant, để không nhầm hoặc thấy chức năng không dùng. | P5 | AC-S20-05 |
| US-S20-05 | Là IT kiêm nhiệm, tôi muốn backup và restore có kiểm tra checksum, để khôi phục được khi máy hỏng hoặc nâng cấp lỗi. | P7 | AC-S20-09 |
| US-S20-06 | Là IT kiêm nhiệm, tôi muốn nâng cấp có backup trước, health-gate và rollback, để không mất dữ liệu khi bản mới lỗi. | P7 | AC-S20-10 |
| US-S20-07 | Là nhà cung cấp triển khai, tôi muốn cài offline từ bundle có checksum, để triển khai cho khách không có internet. | RAW mục 3; P4 | AC-S20-11 |
| US-S20-08 | Là IT kiêm nhiệm, tôi muốn một lệnh chẩn đoán xuất log/trạng thái đã che secret, để gửi hỗ trợ mà không lộ dữ liệu. | P7, P8 | AC-S20-12 |
| US-S20-09 | Là nhà cung cấp triển khai, tôi muốn plugin mặc định chạy từ image pin sẵn, để không phải build image hoặc dựng registry tại khách. | P6 | AC-S20-06 |
| US-S20-10 | Là platform support, tôi muốn hỗ trợ khách qua kênh có thời hạn và audit, để không phá cô lập tenant hoặc để lại quyền vĩnh viễn. | P5 | AC-S20-05 |
| US-S20-11 | Là QA/PM, tôi muốn số đo thời gian, container, RAM, disk và tài liệu được cập nhật, để nghiệm thu dựa trên bằng chứng chứ không dựa trên cảm nhận. | P1–P8 | AC-S20-03, AC-S20-12 |

## 10. Business rules

| Mã | Quy tắc | Lý do/nguồn | Kiểm chứng dự kiến |
| :--- | :--- | :--- | :--- |
| BR-S20-01 | Hệ thống có hai chế độ triển khai `SAAS` và `SINGLE_COMPANY`; chế độ là cấu hình triển khai, không phải thuộc tính tenant. | RAW C-01; P5 | Health/config hiển thị mode; test chuyển mode |
| BR-S20-02 | `SINGLE_COMPANY` có đúng một tenant công ty `BUSINESS`; không tạo tenant cá nhân; không cho đăng ký công khai tenant thứ hai sau first-run. | P5 | Đếm tenant; gọi register lần hai bị từ chối |
| BR-S20-03 | Không fork schema, không bỏ `tenant_id`, không tắt RLS, không đổi bộ migration giữa hai chế độ. | RAW C-01; AGENTS.md | So sánh Flyway history; test RLS cross-tenant |
| BR-S20-04 | Dịch vụ nặng (Kafka, MongoDB, read-replica, MinIO, PgBouncer, ClamAV, Mailpit, Registry) tắt mặc định; chỉ bật bằng cờ/profile có tài liệu. | RAW C-05; AGENTS.md điều cấm 8 | `docker ps` không có các container này |
| BR-S20-05 | Installer phải idempotent và resumable; chạy lại không tạo tenant/admin/secret trùng và không phá dữ liệu đã có. | P4 | Chạy lại 2 lần; so sánh số bản ghi |
| BR-S20-06 | Mọi secret phải sinh tự động tại chỗ, không dùng giá trị dev/default trong repo, không in ra log/màn hình, file quyền 0600. | P4; P6 | Quét config/container/log; kiểm tra quyền file |
| BR-S20-07 | Cài đặt chỉ thành công khi tất cả healthcheck lõi Pass và first-run hoàn tất; container "started" không đủ. | P4 | Health-gate fail thử nghiệm; exit code |
| BR-S20-08 | Backup phải có manifest và checksum; restore phải kiểm tra checksum và phiên bản trước khi ghi đè dữ liệu. | P7 | Sửa 1 byte archive; restore phải fail |
| BR-S20-09 | Nâng cấp bắt buộc backup trước, migration guard và health-gate; lỗi phải rollback được về image + dữ liệu trước đó. | P7 | Kịch bản migration lỗi; đo RTO |
| BR-S20-10 | Offline bundle phải tự chứa và xác minh được (manifest + SHA-256); thiếu/sai file phải fail trước khi load image. | RAW mục 4 | Cài trên máy không internet; sửa checksum |
| BR-S20-11 | Plugin on-premise chỉ chạy image đã pin digest; không build/push image và không cần registry trong luồng mặc định. | P6 | `docker images`, log installer |
| BR-S20-12 | UI single-company ẩn tenant switcher và quản trị đa tenant với người dùng thường; platform support chỉ qua kênh có audit và thời hạn. | P5; RAW | Kiểm tra route/API; log audit |
| BR-S20-13 | HTTPS mặc định; HTTP chỉ khi người vận hành bật cờ rõ ràng và nhận cảnh báo; không tự fallback im lặng. | RAW; P2 | Kiểm tra redirect, cert, flag |
| BR-S20-14 | Lệnh phá hủy (uninstall/purge/reset) phải tách khỏi cài/upgrade, yêu cầu xác nhận và backup gần nhất; không xóa dữ liệu mặc định. | P7 | Thử `uninstall` không cờ; dữ liệu còn |
| BR-S20-15 | Diagnostics phải che secret/PII (mật khẩu, token, key, cookie, email đầy đủ) trước khi đóng gói. | P8 | Quét bundle doctor; tìm chuỗi cấm |
| BR-S20-16 | Không dùng H2/in-memory DB; mọi kiểm chứng backend chạy trên PostgreSQL/Redis thật có migration/seed. | RAW C-03; AGENTS.md | Log test; dependency tree |

## 11. Luồng chính và edge cases

### 11.1. Luồng cài đặt chính

1. Người vận hành chạy một lệnh với `--domain`, `--admin-email`, `--company-name` (hoặc prompt).
2. Installer preflight; nếu Fail, in bảng lỗi và dừng trước khi thay đổi hệ thống.
3. Sinh secret và ghi file quyền hạn chế; render compose override.
4. Online: pull image theo digest; offline: xác minh bundle rồi `docker load`.
5. Khởi chạy PostgreSQL/Redis trước, chờ healthy; sau đó backend; chờ `/q/health/ready`; sau đó web/proxy/plugin.
6. Chạy first-run: tạo tenant công ty + admin + role defaults + plugin mặc định; đánh dấu `installed=true`.
7. Health-gate lần cuối; in URL, email admin, lệnh doctor/backup; ghi log cài đặt.
8. Người dùng đăng nhập, đổi mật khẩu, dùng plugin mặc định.

### 11.2. Edge cases

| Mã | Tình huống | Hành vi mong đợi | AC |
| :--- | :--- | :--- | :--- |
| EC-01 | Mất điện/reboot giữa cài | Lần chạy sau phát hiện trạng thái dở, `--resume` tiếp tục; không tạo tenant/admin trùng; không mất secret đã sinh | AC-S20-01, AC-S20-04 |
| EC-02 | Port 80/443/8080/5432/6379/9090 đã dùng | Preflight fail, chỉ rõ port và process gợi ý; không tự kill process | AC-S20-01 |
| EC-03 | Docker/Compose thiếu hoặc phiên bản cũ | Preflight fail với phiên bản tối thiểu; không cài Docker tự động nếu chưa được phép | AC-S20-01 |
| EC-04 | RAM thấp hơn tối thiểu | Preflight cảnh báo/fail; không khởi chạy để tránh OOM giữa migration | AC-S20-03 |
| EC-05 | Disk đầy giữa pull/load/backup | Dừng trước khi ghi dở; thông báo dung lượng cần; không để archive cụt | AC-S20-01, AC-S20-09 |
| EC-06 | TLS hết hạn hoặc renewal fail | `doctor` báo; kết nối bị cảnh báo; runbook gia hạn; không âm thầm chuyển HTTP | AC-S20-08 |
| EC-07 | Restore archive sai checksum | Fail trước khi ghi đè; giữ nguyên dữ liệu hiện có; exit code riêng | AC-S20-09 |
| EC-08 | Upgrade lỗi migration | Tự rollback image + restore backup; health trở lại; ghi incident; không mất dữ liệu | AC-S20-10 |
| EC-09 | Upgrade từ phiên bản quá cũ/nhảy cóc | Migration guard từ chối; yêu cầu nâng tuần tự hoặc restore đúng phiên bản | AC-S20-10 |
| EC-10 | Secret bị mất hoặc file secret hỏng | Không tự sinh lại (sẽ mất khả năng giải mã); fail rõ ràng; hướng dẫn restore từ backup | AC-S20-07, AC-S20-09 |
| EC-11 | Domain/DNS chưa trỏ hoặc Let's Encrypt fail | Fallback self-signed có cảnh báo hoặc HTTP nếu bật cờ; không treo cài | AC-S20-08 |
| EC-12 | Bundle offline thiếu một image | Phát hiện từ manifest trước khi load; liệt kê image thiếu; fail | AC-S20-11 |
| EC-13 | Plugin container unhealthy | Health-gate fail; không đánh dấu cài thành công; log plugin; rollback nếu upgrade | AC-S20-06, AC-S20-10 |
| EC-14 | Đăng ký tenant thứ hai ở `SINGLE_COMPANY` | Trả lỗi nghiệp vụ rõ ràng; không tạo tenant; audit | AC-S20-05 |
| EC-15 | Người dùng truy cập trực tiếp route platform | 403 theo permission; không lộ menu; audit nếu cố ý | AC-S20-05 |
| EC-16 | Backup chạy khi đang có ghi dữ liệu | Dùng transaction snapshot/pg_dump consistent; ghi rõ RPO; không khóa lâu | AC-S20-09 |
| EC-17 | Đổi domain sau cài | Có lệnh cập nhật cấu hình/CORS/cookie; không phải cài lại | AC-S20-08, AC-S20-12 |
| EC-18 | Host dùng SELinux/AppArmor chặn volume | Preflight phát hiện hoặc runbook có lệnh xử lý; không im lặng mất quyền ghi | AC-S20-01 |

## 12. Tiêu chí nghiệm thu nháp

Tham chiếu cuối cùng tại [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md); bảng này là bản nháp để phản biện.

| Mã nháp | Tiêu chí đo được | Truy vết | Nhóm | Ánh xạ CONF |
| :--- | :--- | :--- | :--- | :--- |
| ACD-01 | Trên VM sạch Linux (Ubuntu 22.04/24.04, Debian 12, x86_64) có Docker Engine + Compose plugin, **một lệnh** hoàn tất cài; không sửa file thủ công; online ≤ 15 phút, offline ≤ 20 phút; preflight và resume hoạt động. | US-S20-01, US-S20-02; P1, P4 | G1 | AC-S20-01 |
| ACD-02 | Không còn container Kafka/Mongo/Replica/PgBouncer/MinIO/ClamAV/Mailpit/Registry; dịch vụ nền tảng = 5; tổng container = 5 + số plugin mặc định; tất cả healthy. | P1, P3, P6 | G2 | AC-S20-02 |
| ACD-03 | RAM idle ≤ 2,5 GiB, peak ≤ 3,5 GiB trên 2 vCPU/4 GB với bộ plugin mặc định; 10 phiên đồng thời không lỗi 5xx; disk sau cài ≤ 20 GiB, bundle nén ≤ 8 GiB; không OOM. | P1, P3 | G2 | AC-S20-03 |
| ACD-04 | First-run tạo đúng 1 tenant công ty + 1 admin; đăng nhập được; không tạo tenant cá nhân; chạy lại không trùng. | US-S20-03; P4, P5 | G3 | AC-S20-04 |
| ACD-05 | Người dùng thường không thấy tenant switcher/quản trị đa tenant; route platform trả 403; `tenant_id`/RLS vẫn hoạt động; support mode có audit. | US-S20-04, US-S20-10; P5 | G3 | AC-S20-05 |
| ACD-06 | Bộ plugin mặc định cài và dùng được; image pin digest; không build/push/registry; entity nào cũng có Entity Registry. | US-S20-09; P6 | G4 | AC-S20-06 |
| ACD-07 | Toàn bộ secret sinh tự động; không còn giá trị dev/default; file 0600; không lộ trong log/doctor. | P4, P6 | G1, G5 | AC-S20-07 |
| ACD-08 | HTTPS mặc định; HTTP chỉ khi bật cờ rõ ràng; cert tự renew hoặc self-signed có cảnh báo; CORS/cookie đúng domain. | P2 | G2 | AC-S20-08 |
| ACD-09 | Backup có manifest/checksum gồm DB + volume + secret; restore máy sạch Pass; archive hỏng fail an toàn. | US-S20-05; P7 | G5 | AC-S20-09 |
| ACD-10 | Upgrade N-1 → N có backup, migration guard, health-gate; lỗi rollback được; không mất dữ liệu. | US-S20-06; P7 | G5 | AC-S20-10 |
| ACD-11 | Offline bundle cài trên máy không internet; checksum xác minh; không gọi mạng ngoài. | US-S20-07; P4 | G1, G6 | AC-S20-11 |
| ACD-12 | Diagnostics bundle che secret/PII; deployment guide + operator runbook + user guide có ảnh; check-docs Pass. | US-S20-08; P8 | G5, G6 | AC-S20-12 |
| ACD-13 | SaaS regression Pass: 2 tenant đăng ký/đăng nhập/RLS; không fork schema; Kafka/Mongo/MinIO vẫn opt-in. | P5; RAW C-01 | G3, G6 | AC-S20-12 |
| ACD-14 | Không H2/in-memory; test backend trên PostgreSQL/Redis thật; QA cài trên VM sạch có log/ảnh. | RAW C-03 | G6 | AC-S20-12 |

**Ghi chú xung đột:** ACD-02/ACD-03 không thể đạt nếu giữ đồng thời "≤ 6 container" và 5 plugin mỗi plugin một container. BA đề xuất đo theo "dịch vụ nền tảng" và "container plugin", chốt bộ plugin tại Q3. Nếu người có quyền chọn giữ nguyên "≤ 6 container", phạm vi plugin mặc định phải giảm còn 1 plugin hoặc thay đổi kiến trúc runtime; cả hai cần quyết định riêng, không tự suy diễn.

**Desktop/Mobile:** ACD-04 và ACD-05 kiểm tra Desktop ≥ 1280px và Mobile 390x844 (đăng nhập, ẩn tenant switcher/menu, route platform 403); ACD-12 kiểm tra Desktop và Mobile cho luồng đăng nhập/dùng plugin mặc định. Các ACD còn lại là CLI/hạ tầng nên ghi N/A có lý do, không yêu cầu browser.

## 13. Risk register

| Mã | Rủi ro | Xác suất | Tác động | Giảm thiểu | Owner đề xuất |
| :--- | :--- | :--- | :--- | :--- | :--- |
| R-01 | 6/9 plugin chưa có `deploy/Dockerfile`, không thể tạo prebuilt image cho bộ mặc định | Cao | Cao | Bổ sung Dockerfile/pipeline trong G4; chốt bộ plugin tối thiểu; QA build thử | Developer/Architect |
| R-02 | 4 GB RAM không đủ với 5 plugin JVM | Trung bình | Cao | Đo thực tế; giảm plugin mặc định; nâng tối thiểu lên 8 GB; giới hạn memory plugin | Architect/QA |
| R-03 | Docker socket cấp cho backend là rủi ro leo thang đặc quyền | Trung bình | Cao | Ưu tiên prebuilt + compose (không socket); nếu dùng socket, opt-in + cảnh báo + ADR | Architect/Security |
| R-04 | `docker-compose.prod.yml` và `Dockerfile.web` lỗi thời, không dùng được | Cao | Cao | Viết lại gói on-premise mới; không tái sử dụng prod compose hiện tại; QA cài thật | Architect/Developer |
| R-05 | Backup không gồm secret/volume → restore không giải mã được TOTP/plugin credential | Cao | Cao | Đưa secret + volume vào backup; test restore máy sạch; mã hóa archive | Architect/QA |
| R-06 | Migration phá hủy không rollback được bằng down-migration | Trung bình | Cao | Bắt buộc backup trước; rollback = restore backup + image cũ; migration guard; không auto-baseline prod | Architect |
| R-07 | Local storage mặc định nằm trong `java.io.tmpdir` hoặc không mount volume → mất tệp khi recreate | Cao | Cao | Đặt đường dẫn tuyệt đối + volume; test down/up; backup volume | Architect/QA |
| R-08 | TLS/Let's Encrypt fail do DNS/port 80, dẫn đến HTTP hoặc self-signed im lặng | Trung bình | Trung bình | Preflight DNS/port; fallback có cảnh báo; `--allow-http` tường minh; doctor | Architect |
| R-09 | Bundle offline cụt/hỏng do copy USB | Trung bình | Trung bình | Manifest + SHA-256; verify trước load; fail closed | Developer/QA |
| R-10 | `SINGLE_COMPANY` không chặn đăng ký, phát sinh tenant ngoài ý muốn | Trung bình | Trung bình | Chặn endpoint công khai sau first-run; test gọi lần hai; audit | Architect/Developer |
| R-11 | Tài liệu lệch thực tế (OS, SELinux, rootless, host name) | Cao | Trung bình | QA trên VM sạch; runbook theo OS; check-docs; xóa host name cũ | PM/QA |
| R-12 | Secret mặc định của document-template (`openerp-doctpl-dev-*`) lọt vào production | Trung bình | Cao | Installer override; quét config; test grep; xoay secret | Developer |
| R-13 | Backup chạy trùng giờ cao điểm gây chậm/lock | Trung bình | Trung bình | Lịch ban đêm; pg_dump consistent; đo thời gian; cảnh báo dung lượng | Architect |
| R-14 | Không có VM sạch để QA trong sprint | Trung bình | Cao | Chuẩn bị VM/container trước; nếu thiếu ghi Blocked, không tuyên bố Pass | PM/QA |
| R-15 | Người dùng kỳ vọng "một lệnh" nhưng mạng chậm/registry chặn | Trung bình | Trung bình | Đo với mạng ≥ 20 Mbps; offline bundle; mirror image; thông báo dung lượng | Architect/PM |

## 14. Câu hỏi mở

Q1–Q12 lấy đúng từ reading guide mục 10; Q13–Q14 là bổ sung của BA. Cột "Chặn thiết kế" xác định câu nào phải trả lời trước khi Architect có thể chốt SOL/DES.

| Mã | Câu hỏi | Đề xuất của BA | Chặn thiết kế? |
| :--- | :--- | :--- | :--- |
| Q1 | Cấu hình máy chủ tối thiểu mục tiêu? | 2 vCPU / 4 GB / 40 GB SSD; khuyến nghị 4 vCPU / 8 GB. Nếu AC-S20-03 không đạt trên cấu hình tối thiểu, nâng tối thiểu hoặc giảm plugin. | Không (chặn nghiệm thu) |
| Q2 | "Một công ty duy nhất" là chế độ riêng ẩn hoàn toàn đa tenant, hay chỉ seed một tenant nhưng vẫn giữ platform admin? | `SINGLE_COMPANY` ẩn tenant switcher/quản trị đa tenant; platform support tắt mặc định, bật bằng CLI có thời hạn + audit. | Có |
| Q3 | Bộ plugin mặc định gồm những plugin nào? | 5 plugin đang `default_install=TRUE`: catalog, org-structure, employee, form, workflow. document-template là add-on tùy chọn nếu bundle ≤ 8 GiB; office-webapp để sau. | Có |
| Q4 | Có cần Mobile (Ionic) trong gói on-premise nhỏ? | Web-only mặc định; Mobile là profile tùy chọn, không nằm trong bundle/AC bắt buộc. | Không |
| Q5 | Hệ điều hành mục tiêu? | Ubuntu 22.04/24.04 LTS và Debian 12, x86_64; không Windows native, không Alpine host, không rootless Docker trong v1. | Có |
| Q6 | Có cần cài offline/air-gapped ngay trong sprint này? | Có; bundle `docker save` + manifest + SHA-256; không registry. | Có |
| Q7 | TLS/domain: self-signed, Let's Encrypt hay HTTP nội bộ? | HTTPS mặc định; Let's Encrypt nếu có domain và mở 80/443; self-signed nếu LAN; HTTP chỉ khi bật cờ rõ ràng. | Có |
| Q8 | Backup tự động hằng ngày? Lưu bao lâu? Có offsite? | Hằng ngày, giữ 7 bản ngày + 4 bản tuần; thư mục cấu hình được; offsite ngoài phạm vi. | Không |
| Q9 | Email/SMTP: dùng SMTP của khách hay bundled mail server? | Dùng SMTP của khách; không đóng gói mail server; nếu thiếu, tắt email giao dịch và cảnh báo. | Không |
| Q10 | Quy mô người dùng/tenant mục tiêu? | ≤ 50 người dùng tổng, ≤ 10 đồng thời, 1–3 chi nhánh, ≤ 20 GB dữ liệu/năm; vượt ngưỡng chuyển SaaS/K8s. | Có |
| Q11 | Có cần UI first-run wizard hay chỉ CLI? | CLI là bắt buộc; wizard web tối giản 3 bước là tùy chọn (công ty, admin, domain/TLS), có `#id` ổn định. | Có |
| Q12 | Chính sách nâng cấp: tự động hay thủ công có xác nhận? | Thủ công có xác nhận, backup trước, health-gate, rollback; không auto-upgrade trong v1. | Không |
| Q13 | Backup có mã hóa bằng passphrase không? Ai giữ passphrase? | Có; sinh passphrase ngẫu nhiên, lưu file root-only và in một lần; restore bắt buộc passphrase. Nếu mất, backup không khôi phục được. | Không (chặn AC backup) |
| Q14 | Hỗ trợ từ xa/platform admin hoạt động thế nào? | Mặc định tắt; bật bằng CLI `support-enable --ttl 24h`, audit đầy đủ; không dùng mật khẩu master dùng chung. | Có (G3) |

## 15. Truy vết và bàn giao

### 15.1. Ma trận truy vết

| Nguồn RAW | Phân tích | Đối chuẩn | Xác nhận |
| :--- | :--- | :--- | :--- |
| Nguyên văn "phình to", "1-click", "on-premise", "tiết kiệm chi phí" | P1–P8; US-S20-01…11; BR-S20-01…16 | L01–L16 | AC-S20-01…12; Q1–Q14 |
| C-01 multi-tenant/RLS | BR-S20-03; US-S20-04; ACD-05, ACD-13 | L04, L07 | AC-S20-05, AC-S20-12 |
| C-02 Core/Plugin + Entity Registry | BR-S20-11; US-S20-09; ACD-06 | L03, L10 | AC-S20-06 |
| C-03 cấm H2 | BR-S20-16; ACD-14 | L15 | AC-S20-12 |
| C-04 migration/backup/rollback | BR-S20-08, BR-S20-09; US-S20-05, US-S20-06 | L06, L07, L08 | AC-S20-09, AC-S20-10 |
| C-05 dịch vụ nặng tắt mặc định | BR-S20-04; ACD-02 | L09 | AC-S20-02 |
| C-06 không hạ cấp bảo mật | BR-S20-06, BR-S20-13, BR-S20-15 | L05, L13 | AC-S20-07, AC-S20-08, AC-S20-12 |
| C-07 một máy chủ, không K8s | Topology mục 5; ACD-02 | L11, L12 | AC-S20-02 |
| C-08 tài liệu + QA máy sạch | US-S20-08, US-S20-11; ACD-12, ACD-14 | L12, L16 | AC-S20-12 |

### 15.2. Bàn giao cho Architect

Architect cần đọc mục 5, 6, 7 và trả lời trong SOL/ADR:

1. Chọn topology và proxy/TLS; tên dịch vụ, volume, healthcheck, thứ tự phụ thuộc.
2. Chốt phương án plugin runtime (A/B/C) và đường bổ sung image cho 5 plugin mặc định (4 plugin còn thiếu `deploy/Dockerfile`); cách pin digest và inject mTLS.
3. Chốt tên cờ mode, hành vi first-run, chặn đăng ký, support mode và tác động lên lifecycle/quota.
4. Chốt cơ chế migration guard, backup/restore/upgrade/rollback, định dạng archive, mã hóa và RTO/RPO.
5. Chốt hợp đồng API/CLI cho first-run, health, doctor, backup, restore, upgrade; mã lỗi `UPPER_SNAKE_CASE` và envelope chuẩn.
6. Chốt inventory `#id` cho wizard/doctor/backup UI nếu có UI.

### 15.3. Phần chưa kiểm chứng

- Chưa có câu trả lời Q1–Q14; mọi ngưỡng tài nguyên là đề xuất.
- Chưa đo dung lượng image/bundle thực tế; chưa có VM sạch để chạy thử.
- Chưa chạy `docker compose` với bản prod; các kết luận P2/P6 dựa trên đọc file.
- Chưa xác minh `Dockerfile.web` có build được trong monorepo hiện tại; chỉ thấy dấu hiệu lệch đường dẫn (`dist/openerp-web/browser` so với project Angular `web`).
- Chưa có quyết định về Docker socket, rootless/SELinux, hay backend image nào dùng cho on-prem.
- Chưa chạy `check-docs` trong phiên này (xem bàn giao PM).

## 16. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Khởi tạo phân tích từ RAW-S20-001, khảo sát repo baseline `8281238e`; 8 problem, 11 US, 16 BR, 18 edge case, 14 AC nháp, 15 risk, Q1–Q14 | `sdlc-ba`, từ work order PM ngày 2026-12-07; chưa review độc lập |
