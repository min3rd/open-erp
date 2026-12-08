# BUG-312 — Bundle on-prem chứa mật khẩu DB/Redis mặc định trong `application.properties`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-312 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — vi phạm AC-S20-07; prod override có giảm rủi ro nhưng artifact vẫn mang default secret / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1)** |
| Reporter / owner-agent / reviewer | PM (kiểm tra trực tiếp handoff D1) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-07 / working tree sau D1 / Windows + Docker |
| Input / dependency / write scope | `AC-S20-07`; `DES-ARCH-S20-001` §5.3–5.4 / `TASK-590`, `TASK-584` / `deployments/onprem/backend-bundle/src/main/resources/application.properties`, guard `scripts/onprem/**` |

## 1. Hiện tượng và hệ quả

`deployments/onprem/backend-bundle/src/main/resources/application.properties` còn các giá trị mặc định dev cho DB/Redis ở các dòng cấu hình không phải `%prod` (ví dụ `quarkus.datasource.password`, `quarkus.redis.hosts`, `openerp.plugin.runtime.redis-hosts`, các datasource dedicated). Profile `%prod` có override sang biến môi trường, nhưng artifact vẫn chứa default và có thể rơi vào đường chạy sai profile. AC-S20-07 yêu cầu không còn `openerp_dev_password`, `openerp_redis_password`, `changeit`, `dev-fanout-token`, `openerp/openerp` trong config/ảnh/log.

## 2. Tái hiện

1. Mở `deployments/onprem/backend-bundle/src/main/resources/application.properties`.
2. Tìm các key datasource/redis không có prefix `%prod`; quan sát giá trị default dev.
3. Build bundle và kiểm tra `target/classes/application.properties`.

## 3. Actual và expected

- **Actual:** default DB/Redis credential còn trong bundle config; installer chỉ render `.env` sạch, không sửa file trong artifact.
- **Expected:** mọi credential chỉ đọc từ env/secret (`${...}` không default hoặc default rỗng + fail-closed); build guard fail nếu phát hiện default; `%prod` không có fallback.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / D1 working tree / grep config | Default credential còn trong bundle | Not Run | PM phát hiện; chờ Developer |
| Lần 2 / QA `TR-S20-001` 1.0 / `8281238e` + working tree / build bundle `fast-jar` | App jar `application.properties` có 4 dòng `openerp_dev_password` (27/241/257/268) và 2 dòng `openerp_redis_password` (21/97); `%prod` override không xóa giá trị khỏi artifact; `changeit`/`dev-fanout-token`/`openerp/openerp` không xuất hiện | **Confirmed — Open (Fail)** | QA 2026-12-08; `logs/sprint20-qa/artifact-secret-scan.log`; `unzip -p …application.properties \| grep -c`; không ghi giá trị mật khẩu |
| Lần 3 / QA `TR-S20-001` **1.1** / D2 rebuild / run prod với `*_FILE` | App jar `application.properties`: `quarkus.datasource.password=${QUARKUS_DATASOURCE_PASSWORD:}`, `quarkus.redis.hosts=${QUARKUS_REDIS_HOSTS:redis://redis:6379}`; đếm `openerp_dev_password`/`openerp_redis_password`/`changeit`/`dev-fanout-token`/`openerp/openerp` = **0**; không literal assignment; container prod với PostgreSQL/Redis thật + `*_FILE` → health 200; `docker inspect` 0 plaintext secret | **Pass — Done (QA)** | `logs/s20qa2/app-application.properties` (443 dòng), `logs/s20qa2/health-ready.json`, docker inspect check; QA 2026-12-08 |

Yêu cầu sửa:
- Bỏ default credential ở mọi profile; dùng `${QUARKUS_DATASOURCE_PASSWORD}`/`${QUARKUS_REDIS_PASSWORD}` và fail-closed khi thiếu ở prod.
- Bổ sung guard quét `application.properties`/artifact cho danh sách default secret trong AC-S20-07.
- QA chạy `docker inspect` + grep artifact/log, xác nhận không còn default.

## 5. Bàn giao

Files: `deployments/onprem/backend-bundle/src/main/resources/application.properties`, guard liên quan. Không commit; QA re-test trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Bỏ default DB/Redis | `application.properties` bundle dùng `${QUARKUS_DATASOURCE_PASSWORD:}` / `${QUARKUS_REDIS_HOSTS:...}`; không còn `openerp_dev_password`/`openerp_redis_password` |
| Fail-closed | `docker-entrypoint.sh` yêu cầu DB password/AES/plugin master/JWT key ở `QUARKUS_PROFILE=prod`; thiếu → exit 78 |
| Guard artifact | `check-distribution.mjs` fail khi `application.properties` gán literal secret (regex cho datasource/AES/plugin master/MinIO/dedicated) |
| Start thật | container prod với `*_FILE` + PostgreSQL/Redis thật; health 200 |
| Ghi chú | `.env` installer không chứa giá trị DB/Redis; chỉ đường dẫn `OPENERP_SECRETS_DIR`. |

Evidence: `logs/sprint20-d2/compose-config.yml`, `logs/d2-runtime/.env`, `logs/d2-guard.log`.
