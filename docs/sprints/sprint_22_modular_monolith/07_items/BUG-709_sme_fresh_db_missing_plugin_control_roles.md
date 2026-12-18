# [BUG-709] PostgreSQL khởi tạo sạch của SME compose thiếu role control-plane Sprint 21 → Flyway V11.0.0 fail `PLUGIN_DB_CONTROL_ROLE_MISSING`, backend crash-loop

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-709 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done** — QA retest TR-S22-001 1.3 (2026-12-18): volume Postgres mới tinh (init 01–04) đủ 5 role control-plane; backend Flyway chạy trọn 79 migration → `v12.12.0`, healthy |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.2, Phase A chạy thật `npm run sme:up` / first boot trên DB sạch) / `sdlc-developer` — `docker-compose.yml` (postgres init mounts) + `docker/postgres/init/04-create-plugin-db-roles.sql` |
| AC / dependency | AC-S22-07 (hạ tầng SME 4 container healthy, first-run), AC-S22-03 (migration/init schema); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) 1.2 §12; [BUG-708](BUG-708_sme_web_image_build_fails_shared_angular_resolution.md) |
| Component / write scope đề xuất | `docker-compose.yml` service `postgres-primary` (danh sách init script mount) / quy trình bootstrap DB của SM; QA chỉ đọc, không sửa `V12*.sql`/init script |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10 Pro, Docker Desktop; image `postgres:16-alpine`, `openerp/openerp-backend:sme-local` (build từ working tree); volume mới `openerp-pgdata` khởi tạo lần đầu bởi SME compose (DB `openerp`, user `openerp`) |

## 1. Hiện tượng và bằng chứng

Khi chạy stack SME với DB sạch (volume `openerp-pgdata` mới, sau khi vượt qua bước build web bằng cách build riêng backend / QA harness dùng đúng image `openerp/openerp-backend:sme-local` và cùng biến môi trường compose):

1. Container `openerp-postgres-primary` khởi tạo DB `openerp` chỉ với 3 init script được mount trong `docker-compose.yml`: `01-create-test-database.sql`, `02-create-read-database.sql`, `03-create-runtime-roles.sql`. Script `docker/postgres/init/04-create-plugin-db-roles.sql` có trong repo nhưng **không được mount** vào `/docker-entrypoint-initdb.d/`.
2. Backend container khởi động profile `prod`, Flyway chạy V1.0.0 → V10.3.4 thành công, rồi **fail tại V11.0.0 – plugin direct db control plane**:
   `Migration of schema "public" to version "11.0.0 - plugin direct db control plane" failed! Changes successfully rolled back.`
   `Caused by: org.postgresql.util.PSQLException: ERROR: PLUGIN_DB_CONTROL_ROLE_MISSING: openerp_control, openerp_meta, openerp_migrator, openerp_provisioner, openerp_verifier` (SQL State `P0001`, file `V11.0.0__plugin_direct_db_control_plane.sql`).
3. `Failed to start application: java.lang.RuntimeException: Failed to start quarkus`; container `openerp-backend` lặp lại khởi động/thất bại liên tục (log lặp lỗi V11.0.0 nhiều lần, mỗi lần rollback về `10.3.4`), không bao giờ ready/healthy.
4. Đối chứng: khi QA chạy thủ công script có sẵn trong repo `docker exec -i openerp-postgres-primary psql -U openerp -d postgres -v ON_ERROR_STOP=1 < docker/postgres/init/04-create-plugin-db-roles.sql` (workaround QA harness, không sửa file repo), Flyway mới chạy tiếp 79 migration tới `v12.12.0`. Điều này xác nhận đúng nguyên nhân thiếu 5 role control-plane trong khởi tạo DB mới.

Bằng chứng: [qa-sme-backend-first-boot-migration-fail.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-backend-first-boot-migration-fail.log) (dòng 120–140 lỗi V11.0.0 + `PLUGIN_DB_CONTROL_ROLE_MISSING`, lặp lại nhiều lần) · [qa-sme-up.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-up.log) (bước build web fail trước đó; sau khi build riêng backend, stack dùng cùng compose) · `docker-compose.yml` dòng 29–47 (mount 01/02/03) và `docker/postgres/init/04-create-plugin-db-roles.sql` hiện hữu trong repo.

## 2. Các bước tái hiện

1. Tạo môi trường sạch với volume Postgres mới (không dùng volume cũ `open-erp_postgres_primary_data`); chạy `npm run sme:up` cho tới bước backend (sau khi vượt BUG-708 bằng `docker compose build backend` + chạy lại/khởi động container backend, hoặc dùng image backend build từ repo).
2. Quan sát log `docker logs <backend container>`: Flyway V1.0.0…V10.3.4 pass, V11.0.0 fail với `PLUGIN_DB_CONTROL_ROLE_MISSING: openerp_control, openerp_meta, openerp_migrator, openerp_provisioner, openerp_verifier`; backend restart lặp lại.
3. Kiểm tra `\du` trong Postgres mới: không có 5 role `openerp_meta`, `openerp_migrator`, `openerp_control`, `openerp_provisioner`, `openerp_verifier` (chỉ có các role từ 03-create-runtime-roles.sql).
4. Chạy thủ công `04-create-plugin-db-roles.sql` (workaround) rồi khởi động lại backend: Flyway đi tới V12.12.0 (79 migration) — xác nhận thiếu init mount.

## 3. Expected / Actual

- **Expected:** `npm run sme:up` trên DB sạch khởi tạo đủ role/ràng buộc cần thiết (gồm 5 role control-plane của V11.0.0) trước hoặc trong quá trình bootstrap để Flyway chạy trọn 79 migration V1.0.0 → V12.12.0 và backend đạt `/q/health/ready` 200 UP.
- **Actual:** DB mới chỉ có 3 init script 01–03; backend fail migration V11.0.0 với `PLUGIN_DB_CONTROL_ROLE_MISSING`, crash-loop, không ready; phải can thiệp thủ công script 04 mới migrate tiếp được.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** bất kỳ cài đặt SME mới nào (DB sạch) đều không thể khởi động backend, kể cả sau khi sửa BUG-708; chặn AC-S22-07 (1 lệnh, 4 container healthy, first-run). Đây là mâu thuẫn giữa hạ tầng SME 4-service mới và prerequisite role control-plane Sprint 21 vẫn nằm trong Flyway V11.0.0. Lỗi tái hiện trên DB mới, không do dữ liệu cũ.
- **Đề xuất:** đưa `docker/postgres/init/04-create-plugin-db-roles.sql` vào danh sách mount `/docker-entrypoint-initdb.d/` của service `postgres-primary` trong `docker-compose.yml` (đặt tên thứ tự trước/sau 03 phù hợp, script idempotent), hoặc bổ sung bước tạo role tương đương trong bootstrap/docker-entrypoint của backend/SME script trước khi Flyway chạy; xác nhận `04-create-plugin-db-roles.sql` an toàn/idempotent (đã có guard). Kiểm chứng bằng `npm run sme:up` trên volume `openerp-pgdata` sạch → 79 migration pass, backend healthy. Không sửa `V12*.sql`.
- **QA/PM gate:** QA không sửa compose/init script hay `V12*.sql`; chuyển PM giao `sdlc-developer`; retest 1.3 phải chạy lại `npm run sme:up` sạch + xác nhận `sme:status`/`sme:doctor` 4/4 healthy trước khi đóng AC-S22-07.

## 5. Fix vòng 3 (2026-12-18)

> Trạng thái fix: **Resolved** — Developer đã sửa và kiểm chứng thật trên PostgreSQL 16 sạch (init 01–04) + backend image mới; chờ QA retest TR-S22-001 1.3 xác nhận Verified/Done. Bug chưa được đánh Verified/Closed.

- **Nguyên nhân gốc:** `docker-compose.yml` service `postgres-primary` chỉ mount 3 script init (`01-create-test-database.sql`, `02-create-read-database.sql`, `03-create-runtime-roles.sql`), không mount `docker/postgres/init/04-create-plugin-db-roles.sql` (đã có sẵn trong repo). Flyway V11.0.0 yêu cầu 5 role control-plane `openerp_control`, `openerp_meta`, `openerp_migrator`, `openerp_provisioner`, `openerp_verifier` → DB mới fail `PLUGIN_DB_CONTROL_ROLE_MISSING`.
- **File sửa:** `docker-compose.yml` — thêm bind mount `./docker/postgres/init/04-create-plugin-db-roles.sql` → `/docker-entrypoint-initdb.d/04-create-plugin-db-roles.sql:ro` (sau `03-create-runtime-roles.sql`), cập nhật comment. Không sửa `04-create-plugin-db-roles.sql`, không sửa `V11*.sql`/`V12*.sql`.
- **Kiểm chứng thật:**
  - Dựng container Postgres 16 tạm với volume anonymous sạch, bind mount **đúng 4 script 01–04** như compose: init chạy xong cả 04; truy vấn `pg_roles` trả đủ 5 role `openerp_control`, `openerp_meta`, `openerp_migrator`, `openerp_provisioner`, `openerp_verifier`; chạy lại `04-create-plugin-db-roles.sql` lần 2 bằng `psql -v ON_ERROR_STOP=1` → **exit 0** (idempotent). Log: `.tmp/s22-fix3/bug709-roles.txt`, `.tmp/s22-fix3/bug709-rerun04.log`.
  - Build lại backend image từ source (`docker build -f deployments/docker/Dockerfile.backend -t openerp/openerp-backend:sme-local .` → exit 0, log `.tmp/s22-fix3/docker-build-backend.log`), chạy container với env tương đương compose trỏ vào Postgres 16 tạm sạch (vừa init 01–04) + Redis tạm: Flyway log `Successfully validated 79 migrations` / `Successfully applied 79 migrations to schema "public", now at version v12.12.0`; truy vấn `flyway_schema_history` → `79|12.12.0`; backend `/q/health/ready` 200 UP và container **healthy**. Log: `.tmp/s22-fix3/evidence-container-check.log`, `.tmp/s22-fix3/health-ready.json`; log test backend trên DB sạch `openerp_test_s22_fix3` (cũng chạy đủ 79 migration) `.tmp/s22-fix3/mvn-test-platform-module.log`.
- **Chưa chạy / giới hạn:** Developer không chạy full `npm run sme:up` 4/4 (QA retest 1.3). Lưu ý QA: script init Postgres chỉ chạy khi data dir **trống**; retest first-run thật cần volume mới (ví dụ tạo volume mới/đổi tên volume trong retest, không xóa volume cũ `openerp-pgdata`). Nếu giữ volume cũ đã có workaround 5 role thì compose vẫn chạy được (không chạy lại init) nhưng không chứng minh được kịch bản fresh init.

## 6. QA retest TR-S22-001 1.3 (2026-12-18) — Pass / Verified/Done

**Baseline retest:** chạy thật `npm run sme:up` trên volume `openerp-pgdata` mới tinh (volume QA 1.2 cũ được backup sang `openerp-pgdata-qa12-bak` với `diff -r` OK, 3.140 file, rồi mới xoá `openerp-pgdata`; toàn bộ volume `open-erp_*` không bị đụng tới); log sanitized tại `../08_testing/evidence/s22-qa-2026-12-18-r3/`.

- **Fresh init Postgres 16:** container `openerp-postgres-primary` khởi tạo DB `openerp` (cùng `openerp_test`, `openerp_read`, `openerp_tenant_dedicated`) và chạy init script 01–04 đã mount (gồm `04-create-plugin-db-roles.sql`); truy vấn `pg_roles` xác nhận đủ **5 role control-plane**: `openerp_control`, `openerp_meta`, `openerp_migrator`, `openerp_provisioner`, `openerp_verifier` (NOLOGIN trừ `openerp_provisioner`; đều NOSUPERUSER/NOBYPASSRLS).
- **Flyway first boot trên volume sạch:** log backend container `openerp-backend` ghi `Successfully validated 79 migrations` và `Successfully applied 79 migrations to schema "public", now at version v12.12.0 (execution time 01:20.915s)`; không còn lỗi `PLUGIN_DB_CONTROL_ROLE_MISSING`; `SELECT count(*) FROM flyway_schema_history WHERE success` = **79**, bản ghi mới nhất theo `installed_rank` = `12.12.0` (`tenant modules backfill`), `11.0.0` success.
- **Container healthy, không crash-loop:** `openerp-backend` đạt `healthy` (cold boot; xem TR-S22-001 1.3 §13.4); `sme:status` báo `all 4 services healthy: yes`; `sme:doctor` PASS 13/13; sau warm restart vẫn healthy và ready.
- **Kết luận:** mount `04-create-plugin-db-roles.sql` trong `docker-compose.yml` xử lý đúng kịch bản DB sạch — **Verified/Done** (QA chuyển trạng thái; PM quyết định đóng item).
- **Bằng chứng:** [qa-r3-volume-backup-remove.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-volume-backup-remove.log) · [qa-r3-backend-first-boot.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-backend-first-boot.log) · [qa-r3-fresh-db-and-containers.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-fresh-db-and-containers.log) · [qa-r3-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-db-readonly-snapshot.log) · [qa-r3-first-status-doctor.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-first-status-doctor.log).

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | QA tạo bug từ Phase A retest TR-S22-001 1.2: first boot backend trên DB SME sạch fail Flyway V11.0.0 `PLUGIN_DB_CONTROL_ROLE_MISSING`; trạng thái Open, severity High | QA retest 2026-12-18; evidence `../08_testing/evidence/s22-qa-2026-12-18/qa-sme-backend-first-boot-migration-fail.log` |
| 0.2 | 2026-12-18 | Developer fix vòng 3: mount `04-create-plugin-db-roles.sql` trong `docker-compose.yml`; kiểm chứng init Postgres 16 sạch đủ 5 role, rerun 04 exit 0, backend image mới chạy Flyway 79 migration → v12.12.0, `/q/health/ready` 200 UP/healthy; chuyển trạng thái **Resolved** (chờ QA retest 1.3) | Developer fix vòng 3 — xem mục 5; log `.tmp/s22-fix3/bug709-roles.txt`, `.tmp/s22-fix3/bug709-rerun04.log`, `.tmp/s22-fix3/evidence-container-check.log` |
| 0.3 | 2026-12-18 | QA retest TR-S22-001 1.3 trên volume Postgres sạch: init 01–04 tạo đủ 5 role control-plane; Flyway log 79 migration → v12.12.0; DB `flyway_schema_history` 79 success/latest 12.12.0; backend healthy không crash-loop; `sme:doctor` 13/13 Pass → chuyển trạng thái **Verified/Done** | QA retest 2026-12-18; TR-S22-001 1.3 §13; evidence `../08_testing/evidence/s22-qa-2026-12-18-r3/` |
