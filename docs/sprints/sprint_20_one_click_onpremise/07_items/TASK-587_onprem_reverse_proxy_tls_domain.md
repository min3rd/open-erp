# TASK-587 — Reverse proxy, HTTPS/TLS, domain và header forwarding

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-587 / Task / Sprint 20 |
| Severity / trạng thái | High / **Done (QA — docs + tls config; HTTPS runtime Not Run)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `CONF-S20-001` 1.1 (Q7); `DES-ARCH-S20-001` §3.4, §4.4 |
| depends_on / blocks / parent | `TASK-586` / `TASK-585` / [FEAT-66](./FEAT-66_onprem_topology_proxy_tls_resource_limits.md) |
| Write scope / baseline | `deployments/onprem/**`; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Cấu hình reverse proxy cho web + API + `/plugins-runtime/*`, HTTPS mặc định (Let's Encrypt khi có domain, self-signed khi LAN), HTTP chỉ khi bật cờ, redirect 301, TLS ≥ 1.2, `X-Forwarded-*`, CORS theo domain, cookie an toàn. Chặn `/internal/*` từ ngoài.

## 2. Các thao tác

- [ ] Proxy config template + biến domain/email; chứng chỉ tự động/gia hạn hoặc self-signed.
- [ ] Redirect HTTP→HTTPS 301; cảnh báo rõ khi `--allow-http`.
- [ ] Forward header; backend tin proxy đúng cấu hình; CORS origin = domain.
- [ ] Chặn `/api/v1/plugins/runtime/*/internal/*` và `/internal/*` từ ngoài.
- [ ] `doctor` kiểm hạn chứng chỉ (phối hợp TASK-594).

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-08 Pass trên trình duyệt Desktop: cert/redirect/header.
- [ ] Không fallback HTTP im lặng; không lộ internal route.
- [ ] Reviewer xác nhận; `Not Run` nếu không có domain/VM.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Template HTTPS/TLS 1.2+, redirect 301, X-Forwarded-*, block `/internal/*` | **PASS (render)**: installer render `server_name=erp.example.com`, `return 301`, TLSv1.2/1.3, `location ~ ^/api/v1/(internal|plugins/runtime/[^/]+/internal)` 403 | `logs/sprint20-onprem/installer-dryrun/proxy/nginx.conf`, `deployments/onprem/proxy/nginx.conf.template` |
| Self-signed cert generated | **PASS (dry-run)**: `secrets/tls/ca.crt`, `server.crt`, `server.key`, `client.crt`, `client.key` | `logs/sprint20-onprem/installer-dryrun/secrets/tls/` |
| HTTPS browser / cert chain / renew | **Not Run** | Cần VM Linux + domain + browser QA |
| HTTP redirect thực tế | **Not Run** | Proxy container chưa start |
| Let's Encrypt flow | **Not Implemented** | Template có ACME location; chưa có certbot/acme job |

## 4. Bàn giao và lịch sử

Proxy config, cert flow, log kiểm. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-66/G2 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. HTTPS/domain/browser Not Run. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
