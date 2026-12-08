# BUG-315 — `/q/health/ready` trả 503 trong compose mặc định do read datasource trỏ `localhost:5432`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-315 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — health-gate của installer/upgrade không bao giờ Pass với compose mặc định; AC-S20-02 yêu cầu `/q/health/ready` 200 / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1)** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.0) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 / Docker 29.6.2; image `openerp-backend-onprem:1.0.0`; PostgreSQL 16.16, Redis 7.2 |
| Input / dependency / write scope | `AC-S20-02`, `AC-S20-12`; `DES-ARCH-S20-001` §3.2 / `TASK-586`, `TASK-590` / `deployments/onprem/docker-compose.onprem.yml`, `deployments/onprem/backend-bundle/src/main/resources/application.properties` |

## 1. Hiện tượng và hệ quả

`application.properties` của bundle khai báo read datasource mặc định:

- `quarkus.datasource.read.jdbc.url=${QUARKUS_DATASOURCE_READ_JDBC_URL:jdbc:postgresql://localhost:5432/openerp_dev}`

Compose on-prem chỉ set datasource primary (`QUARKUS_DATASOURCE_JDBC_URL`, username/password), **không** set `QUARKUS_DATASOURCE_READ_*`. Trong container backend không có PostgreSQL ở `localhost:5432`, nên health check “Database connections” báo `read: DOWN`, kéo `/q/health/ready` xuống **503** dù primary/Redis/gRPC đều UP và ứng dụng đã start.

Installer thiết kế health-gate bằng `/q/health/ready` (DES-ARCH-S20-001 §5.6). Với compose mặc định, bước health-gate luôn fail, first-run không được gọi.

## 2. Tái hiện

1. Start backend bundle prod với PostgreSQL/Redis thật nhưng chỉ set primary datasource (đúng như `docker-compose.onprem.yml`):
   `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres:5432/openerp_qa_s20c`, username/password, `QUARKUS_REDIS_HOSTS=...`.
2. `curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/q/health/ready` → `503`.
3. `curl -s http://127.0.0.1:8080/q/health/ready` → `status: DOWN`, check `Database connections` với `read: "Unable to execute the validation check for DataSource 'read': Connection to localhost:5432 refused..."`, `<default>: UP`.
4. Thêm `QUARKUS_DATASOURCE_READ_JDBC_URL` trỏ cùng PostgreSQL → `/q/health/ready` 200, check `read: UP`.

## 3. Actual và expected

- **Actual:** compose mặc định → `/q/health/ready` 503; installer/upgrade health-gate fail; first-run không chạy.
- **Expected:** compose on-prem set read datasource trỏ primary (hoặc tắt read datasource/`openerp.datasource.read.enabled=false` theo cách Quarkus không tạo pool/health check); `/q/health/ready` 200 sau start; không có warning kết nối `localhost:5432`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA TR-S20-001 1.0 / `8281238e` + working tree / Docker 29.6.2 | Start với primary-only → health 503, read DOWN; thêm read env → health 200, read UP | **Fail — Open** | `logs/sprint20-qa/health-ready-503.json` (container `openerp-qa-prod`/`openerp-qa-glibc`); QA 2026-12-08 |
| Lần 2 / QA TR-S20-001 **1.1** / D2 rebuild / image `openerp-backend-onprem:qa2` | Start chỉ với primary datasource (`QUARKUS_DATASOURCE_PASSWORD_FILE`, không set `QUARKUS_DATASOURCE_READ_*`); entrypoint suy ra read từ primary → `/q/health/ready` **200**, `Database connections read=<default>=UP`, không còn `localhost:5432`; gRPC/Redis UP | **Pass — Done (QA)** | `logs/s20qa2/health-ready.json`; `docker-entrypoint.sh`; QA 2026-12-08 |

Yêu cầu sửa:
- Thêm `QUARKUS_DATASOURCE_READ_JDBC_URL/USERNAME/PASSWORD` (trỏ primary) vào compose hoặc tắt hẳn read datasource trong bundle.
- Cập nhật installer render/doctor/health-gate test cho khớp.
- QA retest: `docker compose up -d`, `/q/health/ready` 200, `docker ps` healthy ≥ 10 phút.

## 5. Bàn giao

Files: `deployments/onprem/docker-compose.onprem.yml`, `deployments/onprem/backend-bundle/src/main/resources/application.properties`, `scripts/onprem/install.mjs` (nếu render read DS). Không commit; QA retest trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Read datasource | bundle config mặc định `jdbc:postgresql://postgres:5432/openerp`; `%prod` override cùng host; entrypoint suy ra read URL/user/password từ primary |
| Health | start chỉ với primary datasource (không set `QUARKUS_DATASOURCE_READ_*`) → `/q/health/ready` 200, `Database connections` UP, không còn `localhost:5432` |
| Compose | backend/host dùng service `postgres`; không cần biến read riêng |

Evidence: `logs/sprint20-d2/health-ready.json`.
