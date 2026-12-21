# [TASK-779] Developer (Backend) — Triển khai đợt bổ sung 2026-12-19 (Rework 5)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-779 / Task Dev Backend / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified** — QA `TR-S13-001` 8.1 Pass (inventory 49 + auth 36 test PG/Redis thật, API 47/47); FIX1 Gói B `BUG-778` (doctpl mail-channels 200, 8 test) Verified — Done; PM gate `REV-S13-006` Owner-directed |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm`, `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 · [HANDOFF-S13-REWORK5-DEV](./00_HANDOFF-S13-REWORK5-DEV.md) 0.1 (Issued) · [HANDOFF-S13-REWORK5-BE](./00_HANDOFF-S13-REWORK5-BE.md) 0.1 |
| depends_on / blocks / parent | `TASK-773`, `TASK-774` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Phạm vi dự kiến (chốt theo DES)

Backend Quarkus trong Modular Monolith (`plugins/inventory/src/main/**`, `src/backend/src/main/**`, migration Flyway mới trong `src/backend/src/main/resources/db/migration/`):
- Mục 3: cột tọa độ/địa chỉ kho nullable (migration additive, không sửa migration cũ), Entity Registry `Warehouse` cập nhật field, DTO/validate/API đọc-ghi, tenant/RLS.
- Mục 4: API tạo hàng loạt khu/kệ/ô (nếu DES chốt) idempotent/validate trùng mã/giới hạn/audit, giữ tương thích API lẻ.
- Mục 7: enrichment tên/mô tả trong DTO nếu DES yêu cầu.
- Mục 9: policy phiên/refresh/sliding (cấu hình config-driven, test refresh/sliding).
- Test JUnit 5 + RestAssured trên PostgreSQL + Redis thật (không H2/in-memory mock DB); cập nhật test khi thêm cột/API.

## 2. Kiểm chứng

Chạy `mvn -f plugins/pom.xml -pl inventory ... test` (và build backend) trên PG/Redis thật; ghi lệnh/kết quả thực tế; handoff `00_HANDOFF-S13-REWORK5-BE.md`.

## 3. Bàn giao Rework 5 (2026-12-19)

- **Handoff chi tiết:** [00_HANDOFF-S13-REWORK5-BE.md](./00_HANDOFF-S13-REWORK5-BE.md) 0.1 — trạng thái `In Review`, **không** phải QA Pass/Done/Fixed/Resolved; PM/Architect rà quyết định local, QA `TASK-781` kiểm end-to-end sau `TASK-780`.
- **File đã sửa/tạo (37 file mã nguồn + 2 docs):** migration mới `V12.13.0__inventory_feedback_columns.sql`; backend property + `core/security/{JwtTokenService,SessionManager}.java` + `modules/iam/{dto/response/RefreshTokenResponse,resource/AuthResource,service/AuthService}.java`; plugin inventory main: `api/Inventory{ErrorCode,ResponseKey}`, `dto/Inventory{Request,Response}Dtos`, entity `Warehouse`/`WarehouseRack`/`WarehouseBin`, resource `InventoryMasterDataResource`/`InventoryWorkspaceResource`, service `MasterDataService`/`InventoryDtoEnricher`/`ReportService`/`InventoryWorkspaceService`/`IssueService` + mới `LocationGridService`/`InventoryLocationGridIdempotency`, i18n `vi/en.json`, `application.properties`; test mới `InventoryWarehouseLocationTest` (3), `InventoryLocationBulkTest` (3), `InventoryDtoNameEnrichmentTest` (2), `InventoryPageSizeContractTest` (1), `InventoryMapConfigOverrideTest` (1), `MapConfigOverrideProfile`, `AuthSessionRotationTest` (8), `AuthSessionAbsoluteExpiryTest` (1), `ShortSessionRotationProfile`, `AbsoluteShortSessionProfile`, sửa `TestDb`. **Không sửa frontend** (thuộc `TASK-780`).
- **Kiểm chứng thật (PG/Redis thật, không H2/mock):**
  - `mvn -f plugins/pom.xml -pl inventory test`: **EXIT 0 — 49 tests, 0 failures, 0 errors, 0 skipped** (39 cũ + 10 mới), log `.tmp/s13-rework5-be-inventory-final.log`.
  - `mvn -f src/backend/pom.xml -Dtest=AuthServiceTest,AuthResourceApiTest test`: **EXIT 0 — 27 tests pass**, log `.tmp/s13-rework5-be-auth-existing2.log`.
  - `mvn -f src/backend/pom.xml -Dtest=AuthSessionRotationTest,AuthSessionAbsoluteExpiryTest test`: **EXIT 0 — 9 tests pass**, log `.tmp/s13-rework5-be-auth-session2.log`.
  - `mvn -f plugins/pom.xml -DskipTests install` + `mvn -f src/backend/pom.xml -DskipTests package`: **EXIT 0 — BUILD SUCCESS**, log `.tmp/s13-rework5-be-build.log`.
  - Deploy/kiểm container backend: `docker compose build backend` → `docker compose up -d backend` **EXIT 0** (chỉ recreate `openerp-backend`, container `dc173e5452be`, image `sha256:599acb9b…ea16a508`; postgres/redis/web không bị chạm); sau deploy `openerp-backend` healthy, `/q/health/ready` **HTTP 200 `UP`**, Flyway `openerp` lên `12.13.0` (rank 80, success), counts giữ nguyên `warehouses=24/racks=11/bins=24`, `GET /workspace/map-config` không token = **HTTP 401 `UNAUTHORIZED`**; log `.tmp/s13-rework5-be-docker-build.log`, `.tmp/s13-rework5-be-docker-up.log`, `.tmp/s13-rework5-be-deploy-check.log`.
- **Rủi ro/blocker:** không có blocker thiết kế; các quyết định local (tile URL config, bulk error code tái sử dụng, refresh rỗng 400 validation, mặc định API 20/MAX 200 giữ nguyên) đã ghi trong handoff §4 chờ PM/Architect xác nhận.
- **Việc tiếp theo:** PM/Architect gate handoff; `TASK-780` web/shared/mobile + mirror 7 i18n key mới; `TASK-781` QA cập nhật `TR-S13-001` canonical; giữ working tree, **không commit/push** tới khi có chỉ thị.
