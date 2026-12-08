# FEAT-66 — Topology on-premise tối thiểu, proxy/TLS và resource limits

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / severity / trạng thái | FEAT-66 / Sprint 20 / High / **Done (QA — local acceptance 1.2; HTTPS runtime Not Run)** |
| Owner / reviewer / cập nhật | `sdlc-developer` / `sdlc-architect` + QA / 2026-12-07 |
| Input / dependency | `CONF-S20-001` 1.1 (Q1, Q5, Q7, Q10); `DES-ARCH-S20-001` 1.0/1.1 §3 / `FEAT-68` |

## 1. Nhu cầu và phạm vi

Là người vận hành, tôi muốn một compose profile on-premise gọn với đúng 4–5 container, HTTPS mặc định và giới hạn tài nguyên rõ ràng, để máy 8 vCPU/16 GiB chạy ổn định mà không bật Kafka/MongoDB/MinIO/PgBouncer/ClamAV/Registry. Trong phạm vi: `docker-compose.onprem.yml` (hoặc tương đương), healthcheck/thứ tự phụ thuộc, volume/quyền, network, reverse proxy + TLS/domain, resource limits. Ngoài phạm vi: K8s production, multi-server HA.

## 2. AC và truy vết

| AC đầy đủ | Given/When/Then | Design/version | Test case/evidence |
| :--- | :--- | :--- | :--- |
| `CONF-S20-001/AC-S20-02` | Sau cài `SINGLE_COMPANY`: không container plugin/dịch vụ nặng; 4–5 container healthy ≥ 10 phút; health backend/web/PostgreSQL/Redis Pass | `DES-ARCH-S20-001` §3.1–3.4 | **Partial**: compose config PASS, định nghĩa 4 service + proxy profile; full backend/web health **Not Run** |
| `CONF-S20-001/AC-S20-03` | 8 vCPU/16 GB/160 GB: idle RSS ≤ 4 GiB; peak 25 phiên ≤ 10 GiB; swap ≤ 1 GiB; disk theo ngưỡng | `DES-ARCH-S20-001` §3.2; `ADR-S20-002` D-06 | **Not Run** — QA đo trên VM 8 vCPU/16 GiB |
| `CONF-S20-001/AC-S20-08` | HTTPS mặc định; Let's Encrypt/self-signed; HTTP chỉ khi bật cờ; redirect 301; proxy truyền `X-Forwarded-*`; TLS ≥ 1.2 | `DES-ARCH-S20-001` §3.4, §4.4 | **Partial**: template render PASS; browser/HTTPS **Not Run**; Let's Encrypt **Not Implemented** |

## 3. Task con có file riêng

| ID/link file | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-586](./TASK-586_onprem_compose_profile_topology_resource_limits.md) | `sdlc-developer` | `DES-ARCH-S20-001`; `FEAT-68` | `deployments/onprem/**` | **Done (QA — 1.2)** |
| [TASK-587](./TASK-587_onprem_reverse_proxy_tls_domain.md) | `sdlc-developer` | `TASK-586` | `deployments/onprem/**` | **Done (QA — 1.2)** |

## 4. Bàn giao

Compose/profile, proxy config, resource limits, lệnh health; QA đo `docker ps`/`docker stats`/`df` trên VM sạch. Không đánh Done nếu AC-S20-03 chưa có số đo đúng cấu hình.

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. AC-S20-02/03 Blocked (VM). Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.

## PM Gate — 2026-12-08 (D3)

- QA canonical `TR-S20-001` 1.2 **PASS — local acceptance scope** theo `CONF-S20-001` 1.2 §4.3; LAS-01…LAS-08 Pass; **0 Critical/High/Medium/Low mở**.
- Task con đã chuyển `Done (QA — 1.2)`; phần VM Linux/HTTPS thật/air-gap/upgrade/rollback/browser/SaaS ghi `Not Run` và chuyển backlog production hardening tại `REV-S20-001` 1.2 §3.
- Sprint **Ready for Owner Acceptance**, **chưa đóng**; customer acceptance Pending.
