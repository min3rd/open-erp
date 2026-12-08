# BUG-322 — Preflight installer thiếu kiểm disk trống, port, clock skew, DNS theo AC-S20-01

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-322 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **Medium** — cài trên host thiếu disk/port/DNS/clock vẫn qua preflight rồi lỗi muộn ở image/start/health, trái yêu cầu "Fail rõ ràng trước khi cài" của AC-S20-01 / **Open** |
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
