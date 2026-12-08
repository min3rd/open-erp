# BUG-314 — Backend image Alpine SIGSEGV khi băm mật khẩu (Argon2/JNA) — đăng ký làm sập JVM

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-314 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **Critical** — `POST /api/v1/auth/register/business` làm container backend exit 139; `/auth/login` dùng cùng Argon2 native nên cùng rủi ro; first-run/admin login bất khả thi trên image production / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1)** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.0) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 / Docker 29.6.2; image `openerp-backend-onprem:1.0.0` base `eclipse-temurin:21-jre-alpine`; PostgreSQL 16.16, Redis 7.2 |
| Input / dependency / write scope | `AC-S20-04`, `AC-S20-06`, `AC-S20-12`; `DES-ARCH-S20-001` §4.1 / `TASK-590`, `TASK-591` / `deployments/onprem/backend-bundle/Dockerfile`, `src/backend/pom.xml` (argon2-jvm) |

## 1. Hiện tượng và hệ quả

Image production dùng `eclipse-temurin:21-jre-alpine` (musl). `src/backend/pom.xml` khai báo `de.mkammerer:argon2-jvm:2.11`, thư viện nạp native `libargon2.so` qua JNA. Trong container Alpine:

- JVM log `UnsatisfiedLinkError: Error loading shared library libargon2.so: No such file or directory` (thực chất là thiếu loader glibc `/lib/ld-linux-x86-64.so.2` trên musl).
- Khi có request băm mật khẩu, JNA gọi vào vùng nhớ native sai và JVM `SIGSEGV` (`Problematic frame: C [jna*.tmp+0x523a]`, Java frame `argon2id_hash_encoded`), container exit **139**.

Vì vậy trên image production, luồng tạo tài khoản (kể cả first-run admin) làm sập backend; luồng đăng nhập dùng cùng `argon2.verify` nên cùng đường native, chưa chạy riêng vì register đã crash trước. Cùng mã nguồn chạy trên image JRE glibc (chỉ đổi base) hoạt động bình thường — lỗi nằm ở lựa chọn base image/đóng gói native library, không phải logic nghiệp vụ.

## 2. Tái hiện

1. Build image production: `docker build -f deployments/onprem/backend-bundle/Dockerfile -t openerp-backend-onprem:1.0.0 .`.
2. Start với PostgreSQL/Redis sạch, `QUARKUS_PROFILE=prod`, JWT/AES secrets mount đúng; chờ `/q/health/ready` 200.
3. Gửi:
   `POST /api/v1/auth/register/business` với body hợp lệ (email/mật khẩu đủ policy).
4. Quan sát `curl: (52) Empty reply from server`; `docker inspect` state `exited`, exit code `139`; log JVM có `SIGSEGV` tại frame JNA/Argon2.

## 3. Actual và expected

- **Actual:** đăng ký trên image Alpine làm sập JVM; không có response; container restart loop nếu `restart: unless-stopped`.
- **Expected:** đăng ký 201 (và đăng nhập 200 sau khi có user) trên image production; Argon2 native library tương thích musl hoặc image dùng glibc; không SIGSEGV; health giữ 200 sau request.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA TR-S20-001 1.0 / `8281238e` + working tree / Docker 29.6.2 / image Alpine | `/q/health/ready` 200; `POST /auth/register/business` → empty reply, exit 139, SIGSEGV JNA/Argon2 | **Fail — Open** | `logs/sprint20-qa/hs_err_pid1.log` (JNA/Argon2 frames), container `openerp-qa-alpine`; QA 2026-12-08 |
| Đối chứng cùng artifact, base `eclipse-temurin:21-jre` (glibc) | Health 200; register 201; login 200; Argon2 hoạt động | Diagnostic pass — chứng minh nguyên nhân base image | `logs/sprint20-qa/register-glibc.out`, `login.out`; QA 2026-12-08 |
| Lần 2 / QA `TR-S20-001` **1.1** / D2 rebuild / image `openerp-backend-onprem:qa2` base `eclipse-temurin:21-jre-jammy` | `POST /api/v1/setup/first-run` (băm Argon2id mật khẩu admin) → 200; `POST /api/v1/auth/login` → 200 `AUTH_LOGIN_SUCCESS`; container không restart; PID 1 java UID **10001**; health 200 | **Pass — Done (QA)** | `logs/s20qa2/first-run.json`, `logs/s20qa2/login.json`, `docker ps`/`/proc/1/status` UID 10001; QA 2026-12-08 |

Yêu cầu sửa:
- Dùng base glibc (Ubuntu/Debian JRE) cho image production, hoặc đóng gói `libargon2` tương thích musl và kiểm tra `ldd`.
- Thêm smoke test trong pipeline: start image, gọi register/login trên PostgreSQL/Redis thật, fail build nếu JVM không sống.
- QA retest đúng image production: register 201, login 200, container exit 0/không restart, health 200.

## 5. Bàn giao

Files: `deployments/onprem/backend-bundle/Dockerfile`, `src/backend/pom.xml` (nếu đổi thư viện native), pipeline build image. Không commit; QA retest trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Base image | đổi sang `eclipse-temurin:21-jre-jammy` (glibc); Dockerfile cài `curl` cho healthcheck |
| Argon2/JNA | first-run tự tạo admin (Argon2id hash) + `POST /api/v1/auth/login` → 200 `AUTH_LOGIN_SUCCESS`; container không restart |
| Image | `openerp-backend-onprem:1.0.0`, ~669 MB (Docker Desktop), digest `sha256:aaadac0b202f…` (image `aaadac0b`, ~223.4 MB compressed / ~669 MB on disk) |
| Ghi chú | Không còn image Alpine production; healthcheck dùng `curl`. |

Evidence: `logs/sprint20-d2/login.out`, `logs/sprint20-d2/health-ready.json`, `logs/d2-docker-backend.log`.
