# BUG-322 — Preflight installer thiếu kiểm disk trống, port, clock skew, DNS theo AC-S20-01

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-322 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **Medium** — cài trên host thiếu disk/port/DNS/clock vẫn qua preflight rồi lỗi muộn ở image/start/health, trái yêu cầu "Fail rõ ràng trước khi cài" của AC-S20-01 / **Done (QA) — retest D3 Pass; ca âm DISK_LOW/CLOCK_SKEW chưa mô phỏng được** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.1) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 (D2) / Windows 10 (Git Bash) + Docker 29.6.2 |
| Input / dependency / write scope | `AC-S20-01`; `DES-ARCH-S20-001` §5.1 / `TASK-584` / `scripts/onprem/install.mjs` |

## 1. Hiện tượng và hệ quả

Hàm `preflight()` trong `install.mjs` chỉ kiểm: OS Linux, arch x64, `docker --version`, `docker compose version`, RAM (<8 GiB fail, <16 GiB warn), `--domain`/`--email`. Không kiểm:

- Disk trống < 40 GB.
- Port 80/443/8080/5432/6379/9090 bị chiếm.
- Clock skew > 5 phút.
- DNS/domain phân giải.

AC-S20-01 yêu cầu preflight "Fail rõ ràng (mã lỗi + hướng dẫn)" cho đúng các điều kiện trên trước khi cài. Thiếu kiểm nghĩa là lỗi chỉ lộ ra ở bước image/pull/start/health, khó chẩn đoán cho operator.

## 2. Tái hiện

1. Đọc `scripts/onprem/install.mjs` hàm `preflight()` (dòng ~97–145): chỉ thấy các check OS/arch/docker/compose/RAM/domain/email.
2. Chạy `node scripts/onprem/install.mjs --domain=erp.preflight.example --email=admin@preflight.example --company="Preflight" --out=logs/s20qa2/installer-preflight` trên host Windows.
3. Quan sát output: `WARN RAM below recommended 16 GiB`, `WARN cannot stat docker root`, `FAIL UNSUPPORTED_OS` — không có mã `DISK_LOW`/`PORT_IN_USE`/`CLOCK_SKEW`/`DNS_UNRESOLVED`.

## 3. Actual và expected

- **Actual:** preflight bỏ qua disk/port/clock/DNS.
- **Expected:** preflight kiểm và fail với mã lỗi riêng cho disk trống < 40 GB, port bị chiếm, clock skew > 5 phút, DNS/domain không phân giải; log hướng dẫn khắc phục.

## 4. Retest / evidence

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA `TR-S20-001` 1.1 / D2 / Windows + Docker | Chỉ OS/arch/docker/compose/RAM/domain/email; thiếu disk/port/clock/DNS | **Open — Confirmed** | `scripts/onprem/install.mjs` `preflight()`; `logs/s20qa2/installer-preflight.log`; QA 2026-12-08 |

## 5. Yêu cầu sửa

- Bổ sung check disk (statfs / `df`), port (`net.createConnection` tới 80/443/8080/5432/6379/9090), clock skew (so NTP/HTTP Date hoặc `timedatectl`), DNS (`dns.resolve`/`getent hosts <domain>`).
- Mỗi điều kiện có mã lỗi riêng + hướng dẫn; giữ exit code preflight.
- QA retest: mô phỏng từng điều kiện thiếu trên VM/host và xác nhận đúng mã lỗi.

## 6. Bàn giao

Files: `scripts/onprem/install.mjs`. Không commit; QA retest trước Done.

## 7. D3 fix — 2026-12-08

| Hạng mục | Kết quả |
| :--- | :--- |
| Chế độ local | Thêm `--local` (documented) cho Windows 10 + Docker Desktop; không còn `UNSUPPORTED_OS` khi chạy local. Linux production không có `--local` giữ nguyên nhánh strict. |
| Docker | Kiểm `docker --version`, `docker compose version`, `docker info --format {{.OSType}}`; daemon tắt → `DOCKER_UNAVAILABLE`, không phải Linux containers → `DOCKER_NOT_LINUX_CONTAINERS`, mỗi mã có remediation. |
| Disk | `fs.statfsSync` trên `<out>`: local fail < 10 GiB, warn < 40 GiB; Linux fail < 40 GiB; không xác định được → local warn, Linux `DISK_UNKNOWN` fail. |
| Port | TCP connect thật: local kiểm cổng web (`--port`, mặc định 8080) + 80/443 khi TLS; Linux kiểm 80/443/8080/5432/6379/9090. Cổng đang do `openerp-onprem-web` phục vụ được coi là resume hợp lệ; còn lại fail `PORT_IN_USE` + hướng dẫn. |
| Clock | Linux `timedatectl timesync-status`/`chronyc tracking`; Windows `w32tm /stripchart`; fallback HTTP `Date`. Lệch > 5 phút fail `CLOCK_SKEW`; local warn nếu không xác định nguồn, Linux fail. |
| DNS | Chỉ khi có `--domain` và không phải local: `dns.promises.lookup` thật, fail `DNS_UNRESOLVED` + hướng dẫn. |
| RAM/email/domain | Local warn < 8 GiB; Linux fail < 8, warn < 16; email bắt buộc và validate cả khi HTTP; domain bắt buộc trên Linux trừ `--allow-http`. |
| Evidence dương | `logs/s20d3/install-local.log`: `preflight: OK` với local/Docker OSType/ports. |
| Evidence âm | `logs/s20d3/preflight-negative.log`: exit 10, `UNSUPPORTED_OS`, `DOMAIN_REQUIRED`, `PORT_IN_USE` 5432/6379 (Linux strict trên host có infra dev). `logs/s20d3/preflight-port.log`: exit 10, `PORT_IN_USE` 18080 khi có listener giả. |
| Chưa mô phỏng | `DISK_LOW` (không tạo được ổ <10 GiB trong phiên), `DNS_UNRESOLVED`/`CLOCK_SKEW` trên Linux (không có VM Linux). Ghi rõ để QA/backlog, không đánh Pass các mục này. |
| Trạng thái | Giữ **Open** cho QA retest; Developer không đánh Done. |

## 8. QA retest D3 — 2026-12-08 (TR-S20-001 1.2)

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Positive local / `install.mjs --local --email=admin@example.com --company="Open ERP"` trên host có infra dev 5432/6379 | `preflight: OK`; không `UNSUPPORTED_OS`; không chặn nhầm 5432/6379 của dev infra; stack 4 container cài thành công / local Windows hợp lệ | **Pass** | `logs/s20qa3/install-local.log` (dòng preflight), `docker-ps.txt`; QA 2026-12-08 |
| Thiếu email | Exit **10**, `EMAIL_REQUIRED` + remediation / fail rõ trước cài | **Pass** | `logs/s20qa3/preflight-noemail.log`; QA 2026-12-08 |
| Port web bị chiếm (listener 18080) | Exit **10**, `PORT_IN_USE TCP port 18080` + remediation / fail rõ | **Pass** | `logs/s20qa3/preflight-port.log`; QA 2026-12-08 |
| Windows không `--local`, domain không phân giải | Exit **10**, `UNSUPPORTED_OS`, `DNS_UNRESOLVED`, `PORT_IN_USE` 5432/6379 (Linux-strict) / giữ nhánh production chặt | **Pass** | `logs/s20qa3/preflight-strict.log`; QA 2026-12-08 |
| Clock | `w32tm /stripchart` offset **+0.894 s** (< 300 s); preflight local không fail / clock hợp lệ | **Pass** | `logs/s20qa3/clock-w32tm.txt`; QA 2026-12-08 |
| Code path `DISK_LOW`, `CLOCK_SKEW`, `DOCKER_UNAVAILABLE`, `DOCKER_NOT_LINUX_CONTAINERS` | Tồn tại trong `install.mjs` dòng 347/352/381/417/419/423/436; local fail < 10 GiB, Linux < 40 GiB; clock fail > 5 phút / kiểm tra có thật | **Pass (code inspection)** | `logs/s20qa3/preflight-code-checks.txt`; QA 2026-12-08 |
| Mô phỏng âm `DISK_LOW`/`CLOCK_SKEW` | Không tạo được ổ < 10 GiB và không đổi clock host trong phiên QA; ghi rõ **Not Run** cho ca âm này / không đánh Pass giả | **Not Run (môi trường)** | Lý do ghi tại TR 1.2 mục 8; QA 2026-12-08 |

**Kết luận QA:** preflight đã có đủ disk/port/clock/DNS, local không chặn nhầm, Linux-strict và DNS/port/email fail đúng mã; hai ca âm disk/clock chưa mô phỏng được nhưng code path đã kiểm. Trạng thái **Done (QA)** kèm giới hạn đã ghi.
