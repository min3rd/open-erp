# TASK-586 — Compose on-premise: topology 4–5 container, healthcheck, resource limits

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-586 / Task / Sprint 20 |
| Severity / trạng thái | High / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (Q1, Q10); `DES-ARCH-S20-001` §3.1–3.3 |
| depends_on / blocks / parent | `DES-ARCH-S20-001`; `FEAT-68` / `TASK-585`, `TASK-587` / [FEAT-66](./FEAT-66_onprem_topology_proxy_tls_resource_limits.md) |
| Write scope / baseline | `deployments/onprem/**`; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Tạo compose/profile onprem chỉ gồm PostgreSQL, Redis, backend Core (plugin in-process), web và proxy tùy chọn; tắt mặc định Kafka/MongoDB/read-replica/MinIO/PgBouncer/ClamAV/Mailpit/Registry; healthcheck và thứ tự phụ thuộc; giới hạn RAM/CPU; volume/quyền/network. Không dùng Docker socket/image builder runtime.

## 2. Các thao tác

- [ ] `docker-compose.onprem.yml` + profile/biến môi trường; không trùng với compose dev.
- [ ] Healthcheck cho 4–5 service; `depends_on` có điều kiện; tên service deterministic.
- [ ] `mem_limit`/`cpus`/`pids` theo ngân sách 16 GiB; backend JVM heap hợp lý; swap ≤ 1 GiB.
- [ ] Volume có quyền đúng (PostgreSQL data, Redis, storage/Office/document); không mount Docker socket vào backend.
- [ ] Ghi rõ lệnh kiểm `docker ps`, `docker stats --no-stream`, `df`, `free`.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-02: đúng 4–5 container, không container plugin/dịch vụ nặng, healthy ≥ 10 phút.
- [ ] AC-S20-03: số đo idle/peak trên 8 vCPU/16 GiB do QA thực hiện; task chỉ cung cấp cấu hình đo.
- [ ] Không secret hardcode; không `network_mode: host` mặc định.
- [ ] Reviewer xác nhận; `Not Run` nếu chưa có Docker Linux.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Compose config hợp lệ, 4 service mặc định, proxy profile `tls` | **PASS**: `docker compose --env-file ... -f deployments/onprem/docker-compose.onprem.yml config` exit 0; 4 image mặc định; proxy chỉ trong profile `tls` | `logs/sprint20-onprem/compose-config.yml`, `compose-config.err` |
| Start PostgreSQL + Redis thật | **PASS**: `openerp-onprem-postgres`/`openerp-onprem-redis` healthy | `docker ps` output trong phiên |
| Full backend + web + proxy healthy ≥ 10 phút | **Not Run** | Backend/web onprem container chưa start bằng compose (image đã build) |
| Không Kafka/Mongo/MinIO/PgBouncer/ClamAV/registry/plugin container | **PASS (định nghĩa)**: compose chỉ postgres, redis, backend, web, proxy profile | `deployments/onprem/docker-compose.onprem.yml` |
| Resource limits/volumes/healthchecks | **PASS (định nghĩa)**: `deploy.resources.limits`, named volumes, healthcheck từng service | `deployments/onprem/docker-compose.onprem.yml` |

## 4. Bàn giao và lịch sử

Compose/profile, resource limits, lệnh kiểm. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-66/G2 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. AC-S20-02 Blocked. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
