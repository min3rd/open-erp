# BUG-311 — Artifact on-premise nhúng JWT private key vào distribution

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-311 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **Critical** — private signing key nằm trong artifact bàn giao khách hàng; nếu chạy nhầm profile dev, token có thể bị giả mạo / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1)** |
| Reporter / owner-agent / reviewer | PM (kiểm tra trực tiếp handoff D1) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-07 / working tree sau D1 / Windows + Docker; build context repo root |
| Input / dependency / write scope | `AC-S20-07`, `AC-S20-12`; `DES-ARCH-S20-001` §5.3 / `TASK-590`, `TASK-591` / `deployments/onprem/backend-bundle/**`, build guard `scripts/onprem/**` |

## 1. Hiện tượng và hệ quả

Handoff D1 tạo `deployments/onprem/backend-bundle/src/main/resources/privateKey.pem` và `publicKey.pem`. Hai file trùng byte-for-byte với dev key đang có tại `src/backend/src/main/resources/`. Build distribution copy chúng vào `target/classes/` (và gói trong artifact), nên image/backend bundle on-premise chứa private key ký JWT.

Production profile có override `%prod.smallrye.jwt.sign.key.location=${OPENERP_JWT_PRIVATE_KEY:/deploy/secrets/jwt/privateKey.pem}` và compose đặt `QUARKUS_PROFILE=prod`, nên đường chạy chuẩn dùng secret mount. Tuy vậy, artifact vẫn mang khóa dev; nếu profile cấu hình sai hoặc operator chạy ngoài prod, khóa đã biết trong repo có thể dùng để ký token. Đây là vi phạm AC-S20-07 (không có secret/default key trong artifact) và không được bàn giao.

## 2. Tái hiện

1. Mở `deployments/onprem/backend-bundle/src/main/resources/`.
2. Quan sát `privateKey.pem` (1704 byte) và `publicKey.pem` (451 byte); so khớp SHA-256 với `src/backend/src/main/resources/privateKey.pem`.
3. Build bundle: `mvn -f deployments/onprem/backend-bundle/pom.xml clean package -DskipTests`.
4. Quan sát `target/classes/privateKey.pem` và `target/classes/publicKey.pem` có trong distribution.

## 3. Actual và expected

- **Actual:** artifact on-prem chứa private key dev; guard `check-plugin-jar.mjs` chỉ kiểm plugin JAR, không kiểm bundle distribution.
- **Expected:** bundle/distribution không chứa bất kỳ `*.pem` private key hay secret default; JWT key chỉ đến từ secret mount `/deploy/secrets/jwt/` do installer sinh (AC-S20-07). Build phải fail nếu phát hiện key trong artifact.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / D1 working tree / Windows build | Key nằm trong `src/main/resources` và `target/classes` | Not Run | Ảnh hưởng bởi PM; chờ Developer |
| Lần 2 / QA `TR-S20-001` 1.0 / `8281238e` + working tree / Windows + Docker / build bundle `fast-jar` | `deployments/onprem/backend-bundle/src/main/resources/privateKey.pem` (1704 byte) và `publicKey.pem` (451 byte) trùng SHA-256 với `src/backend/src/main/resources/`; `target/classes` và app jar trong `target/quarkus-app/app/openerp-backend-onprem-1.0.0-SNAPSHOT.jar` đều chứa `privateKey.pem` (sha256 `4fbbc02d…`) / `publicKey.pem` (sha256 `84c61a09…`) | **Confirmed — Open (Fail)** | QA 2026-12-08; `logs/sprint20-qa/build-bundle.log`, `logs/sprint20-qa/artifact-secret-scan.log`; SHA-256 so khớp; không ghi giá trị khóa |
| Lần 3 / QA `TR-S20-001` **1.1** / D2 working tree / rebuild Core + 9 plugin + bundle `fast-jar` / Windows + Docker | Build lại sạch: bundle source không có `*.pem`; `find target/quarkus-app -name '*.pem'` rỗng; quét mọi JAR trong distribution không có entry `(privateKey|publicKey).pem`; Core lib jar cũng không còn PEM; `check-distribution.mjs` → `OK` exit 0; fixture âm chứa PEM + `openerp_dev_password` → exit 1. Start prod với JWT secret mount → `/q/health/ready` 200 | **Pass — Done (QA)** | `logs/s20qa2/build-bundle.log`, `logs/s20qa2/build-manifest.log`, guard positive/negative output, `logs/s20qa2/health-ready.json`; QA 2026-12-08 |

Yêu cầu sửa:
- Bỏ `privateKey.pem`/`publicKey.pem` khỏi `deployments/onprem/backend-bundle/src/main/resources/`; cấu hình dev-only (nếu cần) đặt ngoài artifact hoặc dùng profile riêng không đóng gói.
- Mở rộng build guard để fail khi distribution chứa `*.pem` private key, `openerp_dev_password`, `openerp_redis_password`, `changeit`, `dev-fanout-token`.
- QA kiểm lại `jar tf`/`find target` và `docker run` với prod profile, xác nhận app start bằng secret mount.

## 5. Bàn giao

Files: `deployments/onprem/backend-bundle/src/main/resources/`, `deployments/onprem/backend-bundle/Dockerfile`, `scripts/onprem/check-plugin-jar.mjs` (hoặc guard mới). Không commit; QA re-test trước Done.

**PM containment 2026-12-08:** Đã xóa `privateKey.pem`/`publicKey.pem` khỏi `deployments/onprem/backend-bundle/src/main/resources/`, xóa `deployments/onprem/backend-bundle/target/` (chứa bản sao trong `target/classes` và app jar) và xóa image local `openerp-backend-onprem:1.0.0`. Bug vẫn **Open**: Developer phải thêm build guard chặn `*.pem` private key trong distribution và xác nhận app khởi động bằng secret mount `/deploy/secrets/jwt/`; QA retest trong `TR-S20-001`.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Xóa key khỏi bundle source/target | PM đã xóa; D2 build lại `target/` sạch |
| Distribution guard | `node scripts/onprem/check-distribution.mjs <quarkus-app>` → `OK`, exit 0; negative fixture chứa `openerp_dev_password` → exit 1 |
| Không còn PEM trong distribution | `find target/quarkus-app -name '*.pem'` → rỗng; guard đọc cả entry JAR/ZIP |
| Start prod từ secret mount | image `openerp-backend-onprem:1.0.0` start với `/deploy/secrets/jwt/*`; `/q/health/ready` 200 |
| Ghi chú | Build script sanitize entry `privateKey.pem`/`publicKey.pem` khỏi JAR dependency trước guard. Không commit secret. |

Evidence: `logs/d2-guard.log`, `logs/sprint20-d2/health-ready.json`, `logs/sprint20-d2/setup-status.json`.
