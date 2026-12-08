# Đối Chuẩn — Sprint 20: One-click / Self-host On-Premise

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BENCH-S20-001 / Đối chuẩn / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / 2026-12-07 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; PM đối soát nguồn |
| Đầu vào | [RAW-S20-001](../01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md) 0.2; [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) 0.1; tài liệu công khai của 6 hệ thống, truy cập 2026-12-07 |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) · [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) / [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) |

## 1. Mục tiêu và phương pháp

Mục tiêu là học cách các sản phẩm mã nguồn mở phổ biến đóng gói self-host/one-click, để chọn bài học phù hợp cho open-erp và tránh lặp lại anti-pattern. Phương pháp:

- Chỉ đọc tài liệu công khai trên trang chính thức/GitHub/Docker Hub; **không chạy thử** hệ thống nào trong sprint này (xem mục 6).
- Ghi rõ URL và ngày truy cập; không suy diễn thông số không có trong nguồn.
- Phân biệt **áp dụng**, **không áp dụng**, **cần kiểm chứng** trong bảng bài học.
- Không copy nguyên văn tài liệu nước ngoài; chỉ tóm tắt và diễn giải cho bối cảnh open-erp.

## 2. Bảng tổng hợp

| Hệ thống | Mô hình đóng gói | Thành phần mặc định | Secret/config | Backup | Upgrade | Mức phù hợp |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Odoo (official Docker image) | Image ứng dụng + PostgreSQL riêng; không có bundle all-in-one | 2 service tối thiểu: Odoo, PostgreSQL | Config `/etc/odoo/odoo.conf`; env DB; mặc định `odoo/odoo` phải đổi | Không có lệnh trong nguồn; volume `/var/lib/odoo` và DB | Kéo image/tag mới; không có quy trình rollback trong nguồn | Trung bình: đơn giản nhưng thiếu installer/backup/TLS |
| ERPNext / Frappe `frappe_docker` | Base compose + nhiều override; image dựng sẵn; có demo `pwd.yml` dùng một lần | Nhiều service: backend, DB, Redis, worker, scheduler, proxy (theo override) | `.env` + override; tạo site bằng `bench new-site` | Tài liệu vận hành riêng; không có trong trang chính | Tài liệu nâng cấp riêng; không một lệnh | Trung bình: mô hình compose linh hoạt nhưng lắp ghép nhiều file |
| GitLab Omnibus | Một gói Linux cài tất cả service | Một package bundle toàn bộ service; cấu hình `/etc/gitlab/gitlab.rb` | `gitlab-secrets.json`; mật khẩu root ngẫu nhiên trong `/etc/gitlab/initial_root_password` | `gitlab-backup create`; **không** gồm config/secret | `apt`/package + reconfigure; restore phải đúng phiên bản | Cao về vận hành, thấp về mô hình container |
| Nextcloud AIO | Mastercontainer điều khiển các container con qua Docker socket | Nextcloud, PostgreSQL, Redis/APCu, push; add-on tùy chọn | Volume mastercontainer; mật khẩu backup; TLS tự động | BorgBackup, hằng ngày, local/remote; restore archive + password | Qua giao diện AIO hoặc script | Cao về trải nghiệm một lệnh + UI |
| Supabase self-host | `setup.sh` một lệnh + Docker Compose nhiều service | Envoy, Auth, PostgREST, Realtime, Storage, Edge Runtime, meta, Studio, PostgreSQL, Supavisor, imgproxy | `.env` sinh bằng `utils/generate-keys.sh`; `run.sh secrets` | Nguồn **không** nêu quy trình backup tổng quát | `update.sh` three-way merge; ghi `.supabase-version` | Thấp về độ nặng; cao về script sinh secret |
| Metabase | Một container ứng dụng + PostgreSQL cho production | 1 app container; DB ngoài | Env `MB_DB_*`; hỗ trợ `_FILE` cho secret | Backup bằng dump DB ứng dụng; H2 mặc định rủi ro mất dữ liệu | Pin tag cố định; nâng image | Trung bình: tối giản nhưng không có proxy/backup bundle |

## 3. Chi tiết từng hệ thống

### 3.1. Odoo — official Docker image

**Nguồn:** [hub.docker.com/_/odoo](https://hub.docker.com/_/odoo), truy cập 2026-12-07. Trang tài liệu Odoo 18 (`odoo.com/documentation/...`) trả nội dung rỗng khi truy cập trong phiên này, nên không dùng làm nguồn cho các kết luận dưới đây.

**Mô hình:** image Odoo chỉ chạy ứng dụng; **bắt buộc** có PostgreSQL riêng ("This image requires a running PostgreSQL server"). Ví dụ compose tối thiểu gồm `odoo` và `postgres`, Odoo expose `8069`, DB alias phải là `db`.

**Cấu hình:** file chính `/etc/odoo/odoo.conf`, mount thư mục `/etc/odoo`; addon mount `/mnt/extra-addons`; volume `/var/lib/odoo` cho filestore và `/var/lib/postgresql/data` cho DB. Biến `HOST`, `PORT`, `USER`, `PASSWORD` mặc định lần lượt `db`, `5432`, `odoo`, `odoo`.

**Điểm mạnh:** image chính thức, ít thành phần, dễ hiểu; phù hợp làm mốc "tối thiểu" về số service.

**Không phù hợp:** không có installer, không có reverse proxy/TLS, không có first-run tạo công ty, không có backup/restore/upgrade hợp nhất; mật khẩu mặc định `odoo/odoo` là anti-pattern nếu không đổi. Một công ty vẫn phải tự dựng PostgreSQL, volume và proxy.

### 3.2. ERPNext / Frappe — `frappe_docker`

**Nguồn:** [github.com/frappe/frappe_docker](https://github.com/frappe/frappe_docker), truy cập 2026-12-07.

**Mô hình:** repo cung cấp `compose.yaml` là "Base Compose file for production setups" và các override "opinionated" cho từng kiểu triển khai. Có `pwd.yml` cho demo nhưng tài liệu ghi rõ "Disposable demo only", "short-lived evaluation only", không cài được custom app. Ảnh production dùng image dựng sẵn; `images/` chứa Dockerfile để build image cho custom app.

**Cấu hình/secret:** trang chính không mô tả chi tiết; tài liệu vận hành nằm trong `docs/`. Việc tạo site là bước riêng (`bench new-site`, cài app), không nằm trong `docker compose up`.

**Điểm mạnh:** tách base + override rõ ràng; image pin theo phiên bản; có đường build custom app; demo một lệnh cho đánh giá nhanh.

**Không phù hợp:** production phải lắp nhiều file compose; số service lớn (DB, Redis, worker, scheduler, proxy); first-run site/app là bước thủ công; không có "một lệnh" cho production. Bài học: **không dùng file demo làm file production**.

### 3.3. GitLab — Omnibus Linux package

**Nguồn:** [docs.gitlab.com/omnibus/](https://docs.gitlab.com/omnibus/), [docs.gitlab.com/omnibus/installation/](https://docs.gitlab.com/omnibus/installation/), [docs.gitlab.com/install/package/ubuntu/](https://docs.gitlab.com/install/package/ubuntu/), [docs.gitlab.com/administration/backup_restore/backup_gitlab/](https://docs.gitlab.com/administration/backup_restore/backup_gitlab/), truy cập 2026-12-07.

**Mô hình:** một package duy nhất ("single package (also known as Omnibus GitLab)") bundle tất cả service và tool cần thiết; tài liệu nêu ưu điểm "quicker to install and easier to upgrade". Trang không liệt kê từng thành phần, nên báo cáo này không khẳng định danh sách chi tiết.

**Cài đặt:** Ubuntu 22.04/24.04/26.04; thêm repo rồi một lệnh `sudo EXTERNAL_URL="https://gitlab.example.com" apt install gitlab-ee` (hoặc `gitlab-ce`). Mật khẩu root ngẫu nhiên ghi trong `/etc/gitlab/initial_root_password`, bị xóa sau 24 giờ hoặc lần `gitlab-ctl reconfigure` đầu tiên; biến `GITLAB_ROOT_EMAIL`/`GITLAB_ROOT_PASSWORD` chỉ có tác dụng lần cài đầu.

**Backup/restore:** `sudo gitlab-backup create` tạo một tar gồm database, account/group, repo, artifact, upload, CI, registry... **không** gồm Redis, object storage blob không nằm trên filesystem, cấu hình và secret (`/etc/gitlab/gitlab.rb`, `/etc/gitlab/gitlab-secrets.json`). Restore chỉ được vào **đúng phiên bản và loại CE/EE**; không backup/restore qua PgBouncer; phải không có job nền đang chạy.

**Điểm mạnh:** một gói, một lệnh cài sau khi thêm repo; vận hành trưởng thành; backup có lệnh chuẩn; tài liệu cảnh báo rõ phần không được backup.

**Không phù hợp:** gói gắn với OS/package manager, không phải mô hình container; tài nguyên lớn; backup không đầy đủ nếu người vận hành không đọc kỹ; restore cứng nhắc theo phiên bản.

### 3.4. Nextcloud AIO

**Nguồn:** [github.com/nextcloud/all-in-one](https://github.com/nextcloud/all-in-one), truy cập 2026-12-07.

**Mô hình:** "official Nextcloud installation method"; bundle Nextcloud, client-push backend, Redis/APCu, PostgreSQL; add-on tùy chọn gồm Office, Talk/TURN, BorgBackup, Imaginary, ClamAV, full-text search, Whiteboard, Docker socket proxy. TLS Let's Encrypt, HTTP/2, HTTP/3, single domain.

**Cài đặt:** cần Docker; **không** hỗ trợ Docker cài bằng snap. Quick start Linux là một lệnh `docker run` cho **mastercontainer**, publish port 80, 8080, 8443, mount Docker socket read-only và named volume. Mở giao diện `https://<server-ip>:8080` (dùng IP, không dùng domain cho port này). Compose được khuyến nghị cho production. Mastercontainer điều khiển Docker, tạo/quản lý container con; giao diện làm install, maintenance, update, log, chọn add-on, backup.

**Backup/restore/upgrade:** BorgBackup tùy chọn, có thể bật backup hằng ngày, sau đó tự cập nhật container/Nextcloud/app; backup local hoặc remote Borg; restore chỉ cần archive + password; nâng cấp qua giao diện hoặc script. Config mastercontainer nằm trong volume `nextcloud_aio_mastercontainer`, không được đổi tên vì backup phụ thuộc.

**Điểm mạnh:** trải nghiệm gần nhất với "một lệnh + giao diện"; orchestration tập trung; backup/restore có password; TLS tự động; add-on tắt mặc định.

**Không phù hợp:** mastercontainer cần Docker socket (đặc quyền cao); nhiều port đặc thù; mô hình "một container điều khiển tất cả" khó áp dụng nguyên xi cho open-erp nếu không muốn cấp socket. Bài học chính là **installer/orchestrator + UI**, không nhất thiết là kiến trúc mastercontainer.

### 3.5. Supabase self-hosting

**Nguồn:** [supabase.com/docs/guides/self-hosting/docker](https://supabase.com/docs/guides/self-hosting/docker), truy cập 2026-12-07.

**Mô hình:** Docker Compose nhiều service: Envoy API gateway, Auth, PostgREST, Realtime, Storage, Edge Runtime, postgres-meta, Studio, PostgreSQL, Supavisor; tùy chọn analytics (Logflare/Vector), imgproxy. Yêu cầu tối thiểu **4 GB RAM, 2 core, 40 GB SSD**.

**Cài đặt:** Linux quick start `curl -fsSL https://supabase.link/setup.sh | sh` — cài prerequisite, clone cấu hình Docker, **sinh secret**, hỏi URL, pull image. Manual: clone repo, copy `supabase/docker/.`, tạo `.env` từ example, chạy `sh run.sh start` (tương đương `docker compose up -d --wait`).

**Secret:** `sh utils/generate-keys.sh`, sau đó `sh utils/add-new-auth-keys.sh`; secret trong `.env`; `sh run.sh secrets` để xem. Tài liệu cảnh báo "never start your self-hosted Supabase using these defaults"; phải đặt `DASHBOARD_PASSWORD` trước khi start.

**Backup/upgrade:** nguồn **không** nêu quy trình backup tổng quát; `reset.sh` xóa toàn bộ dữ liệu và volume, chỉ backup `.env` thành `.env.old`. Snapshot Docker phát hành khoảng hằng tháng; `update.sh` pull cấu hình mới và three-way merge; cài đặt ghi phiên bản vào `.supabase-version`; trộn phiên bản service không được bảo đảm.

**Điểm mạnh:** script setup một lệnh có sinh secret; tài liệu dung lượng tối thiểu rõ; version file; storage local bind mount mặc định; gateway tập trung.

**Không phù hợp:** quá nhiều service cho một công ty nhỏ; backup không được tài liệu hóa đầy đủ; update ba chiều phức tạp; nhiều thành phần optional dễ bật nhầm.

### 3.6. Metabase on Docker

**Nguồn:** [metabase.com/docs/latest/installation-and-operation/running-metabase-on-docker](https://www.metabase.com/docs/latest/installation-and-operation/running-metabase-on-docker), truy cập 2026-12-07.

**Mô hình:** một container app, ví dụ `metabase/metabase:v0.65.8`, port 3000. Compose mẫu có thêm PostgreSQL nhưng tài liệu ghi "not meant for production", chỉ cho local/testing.

**Database/secret:** mặc định dùng H2 nhúng trong container; xóa container là mất dữ liệu ứng dụng. Production phải dùng PostgreSQL qua `MB_DB_TYPE`, `MB_DB_DBNAME`, `MB_DB_PORT`, `MB_DB_USER`, `MB_DB_PASS`, `MB_DB_HOST`; schema tự tạo. Hỗ trợ Docker secret bằng hậu tố `_FILE` (ví dụ `MB_DB_PASS_FILE`).

**Backup/upgrade:** backup bằng copy/dump DB ứng dụng; H2 có thể copy `/metabase.db/metabase.db.mv.db` hoặc bind mount `MB_DB_FILE`; khuyến nghị dùng tag cố định thay `latest`.

**Điểm mạnh:** tối giản; pin tag; secret `_FILE`; tài liệu cảnh báo H2 rất rõ.

**Không phù hợp:** chỉ là app đơn lẻ, không có first-run công ty, proxy, backup tự động; compose mẫu không dùng được cho production.

## 4. Bài học áp dụng cho open-erp

| Mã | Bài học | Nguồn | Phân loại | Áp dụng cho Sprint 20 |
| :--- | :--- | :--- | :--- | :--- |
| L01 | Entrypoint một lệnh phải bao gồm preflight, sinh secret, cấu hình và pull/load image, không chỉ `compose up`. | Supabase `setup.sh`; Nextcloud AIO | Áp dụng | AC-S20-01, AC-S20-07 |
| L02 | Có thể dùng một orchestrator/installer có giao diện để giảm thao tác, nhưng không nhất thiết cấp Docker socket thường trực cho ứng dụng. | Nextcloud AIO | Cần kiểm chứng | Thiết kế installer; ADR plugin runtime |
| L03 | Image phải dựng sẵn và pin theo phiên bản/digest; không build trên máy khách. | Frappe image dựng sẵn; Metabase fixed tag; Supabase version file | Áp dụng | AC-S20-06, AC-S20-11 |
| L04 | Ghi lại phiên bản cài đặt và digest bundle để hỗ trợ/rollback. | Supabase `.supabase-version` | Áp dụng | AC-S20-01, AC-S20-10 |
| L05 | Secret phải sinh tự động, lưu một nơi bảo vệ, không dùng default; in một lần nếu người vận hành cần giữ. | Supabase `generate-keys.sh`; GitLab initial root password | Áp dụng | AC-S20-07, Q13 |
| L06 | Một gói duy nhất giảm bước cài nhưng gắn với package manager/OS; open-erp nên đóng gói compose + image + script thay vì `.deb`. | GitLab Omnibus | Áp dụng một phần | AC-S20-01, AC-S20-11 |
| L07 | Backup phải gồm cấu hình và secret, không chỉ database; tài liệu phải nói rõ phần bị loại. | GitLab backup warning; Metabase H2 warning | Áp dụng | AC-S20-09 |
| L08 | Restore phải kiểm tra phiên bản và checksum; không restore mù vào phiên bản khác. | GitLab restore same version | Áp dụng | AC-S20-09, AC-S20-10 |
| L09 | Thành phần nặng/optional phải tắt mặc định và bật có ý thức. | Nextcloud AIO add-on; Supabase optional analytics | Áp dụng | AC-S20-02 |
| L10 | Giao diện first-run/maintenance giúp người không chuyên, nhưng phải có CLI tương đương cho tự động hóa/support. | Nextcloud AIO interface | Áp dụng | Q11; AC-S20-04 |
| L11 | Không dùng file compose demo làm production. | Frappe `pwd.yml` "disposable demo only"; Metabase compose "not meant for production" | Áp dụng | AC-S20-01, AC-S20-12 |
| L12 | Dung lượng tối thiểu phải ghi rõ và preflight phải chặn nếu thiếu. | Supabase 4 GB/2 core/40 GB | Áp dụng | AC-S20-01, AC-S20-03 |
| L13 | Có đường xoay/khôi phục secret; mất secret phải fail rõ, không tự sinh lại. | GitLab `gitlab-secrets.json`; Metabase `_FILE` | Cần kiểm chứng | AC-S20-07, AC-S20-09 |
| L14 | Nâng cấp cần cơ chế merge cấu hình hoặc migration guard, không ghi đè mù. | Supabase `update.sh` three-way merge | Áp dụng ý tưởng | AC-S20-10 |
| L15 | Không dùng database nhúng/H2 cho production; phải dùng PostgreSQL thật. | Metabase H2 warning; dự án cấm H2 | Áp dụng | AC-S20-12 |
| L16 | TLS nên tự động khi có domain, nhưng phải có fallback rõ và không âm thầm hạ cấp. | Nextcloud AIO Let's Encrypt; GitLab `EXTERNAL_URL` | Áp dụng | AC-S20-08 |

### 4.1. Không áp dụng

| Bài học/anti-pattern | Lý do không áp dụng |
| :--- | :--- |
| Mô hình GitLab Omnibus đóng gói bằng package OS | open-erp là ứng dụng container; đóng gói `.deb` sẽ khóa OS và khó tái sử dụng image |
| Mastercontainer giữ Docker socket thường trực | Rủi ro đặc quyền cao; open-erp ưu tiên prebuilt + compose, socket chỉ là opt-in |
| Topology 10+ service của Supabase | Vượt mục tiêu chi phí thấp; open-erp chỉ cần 5 dịch vụ nền tảng + plugin |
| Bật analytics/observability mặc định | Tốn RAM/CPU; phải là profile tùy chọn |
| Dùng H2 mặc định như Metabase | Trái chính sách dự án và rủi ro mất dữ liệu |
| Auto-update sau mỗi backup như Nextcloud AIO | Chưa phù hợp v1; cần kiểm soát phiên bản và rollback thủ công |

### 4.2. Cần kiểm chứng

- Máy 2 vCPU/4 GB có đủ cho backend + 5 plugin JVM hay không; nếu không, phải giảm plugin hoặc nâng tối thiểu.
- Có thể tạo prebuilt image cho cả 5 plugin mặc định trong thời gian sprint không (hiện 6/9 plugin thiếu `deploy/Dockerfile`).
- Docker socket có thực sự cần cho installer không, hay chỉ cần cho chế độ plugin nâng cao.
- Let's Encrypt có khả thi với khách không có domain/cổng 80; cần fallback self-signed được chấp nhận.
- Dung lượng bundle thực tế và thời gian pull/load trên mạng 20 Mbps.
- SELinux/AppArmor/rootless Docker ảnh hưởng volume và socket như thế nào.

## 5. So sánh với mục tiêu open-erp

| Tiêu chí | Odoo | Frappe | GitLab | Nextcloud AIO | Supabase | Metabase | Mục tiêu open-erp |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Một lệnh cài | Không | Không (production) | Gần (sau thêm repo) | Có | Có | Không | Có |
| Số service mặc định | 2 | Nhiều | 1 package | Nhiều container con | 10+ | 1–2 | 5 + plugin |
| Secret tự sinh | Không | Không rõ | Một phần | Một phần | Có | Không | Có |
| Backup tích hợp | Không | Không rõ | Có (thiếu config/secret) | Có (Borg) | Không rõ | Không | Có, đầy đủ |
| Upgrade/rollback tích hợp | Không | Không rõ | Có upgrade, restore theo version | Có | Một phần | Không | Có, có rollback |
| Offline/air-gapped | Có thể pull/save | Có thể | Không điển hình | Hạn chế | Hạn chế | Có thể | Có bundle |
| Phù hợp công ty nhỏ | Trung bình | Trung bình | Thấp (nặng) | Cao | Thấp (nặng) | Trung bình | Cao |

## 6. Giới hạn của đối chuẩn

1. **Không chạy thử** Odoo, ERPNext, GitLab, Nextcloud AIO, Supabase hay Metabase trong sprint này; mọi kết luận là đọc tài liệu, không phải kết quả benchmark hiệu năng.
2. Tài liệu có thể thay đổi sau ngày truy cập 2026-12-07; số phiên bản và port có thể khác bản mới.
3. Trang tài liệu Odoo 18 trả nội dung rỗng khi truy cập; báo cáo chỉ dùng Docker Hub chính thức cho Odoo và không khẳng định các chi tiết không có nguồn.
4. Không so sánh giá license/enterprise, không so sánh tính năng nghiệp vụ ERP; chỉ so sánh mô hình đóng gói/vận hành.
5. Không copy nội dung tài liệu nước ngoài vào repo; các trích dẫn chỉ để đối chiếu.

## 7. Nguồn

Tất cả truy cập ngày 2026-12-07.

1. Odoo official Docker image — https://hub.docker.com/_/odoo
2. Frappe `frappe_docker` — https://github.com/frappe/frappe_docker
3. GitLab Omnibus — https://docs.gitlab.com/omnibus/
4. GitLab Omnibus installation — https://docs.gitlab.com/omnibus/installation/
5. GitLab Linux package on Ubuntu — https://docs.gitlab.com/install/package/ubuntu/
6. GitLab backup — https://docs.gitlab.com/administration/backup_restore/backup_gitlab/
7. Nextcloud All-in-One — https://github.com/nextcloud/all-in-one
8. Supabase self-hosting with Docker — https://supabase.com/docs/guides/self-hosting/docker
9. Metabase on Docker — https://www.metabase.com/docs/latest/installation-and-operation/running-metabase-on-docker

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Khởi tạo đối chuẩn 6 hệ thống; bảng bài học L01–L16; giới hạn không chạy thử | `sdlc-ba`, từ work order PM ngày 2026-12-07; nguồn công khai truy cập cùng ngày; chưa review độc lập |
