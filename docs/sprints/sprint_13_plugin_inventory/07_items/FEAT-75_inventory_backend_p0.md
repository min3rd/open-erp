# [FEAT-75] Plugin Inventory backend — P0 core engine (Sprint 13)

- **Mã Công Việc**: FEAT-75
- **Phân Loại**: Feature
- **Mức Độ Ưu Tiên**: [x] Critical / [ ] High / [ ] Medium / [ ] Low
- **Người Phụ Trách (Assignee)**: sdlc-developer
- **Reviewer**: PM (Self-reviewed) · QA kiểm chứng sau bàn giao
- **Thuộc Sprint**: Sprint 13 — Plugin Inventory (backend)
- **Trạng Thái**: [ ] To Do / [ ] In Progress / [ ] In Review / [ ] Testing / [x] **Done — Verified** — PM reconciliation 2026-12-22 (xem ghi chú cuối file)
- **AC phủ**: AC-01..AC-15, AC-17(API), AC-20(backend), AC-21(chặn SoD + 4 bảng audit)
- **Baseline**: branch `feat/sprint-13-plugin-inventory` @ `770641682f81822c5be150496b80cb8ee7dc7d93` (`origin/develop`)
- **Input**: CONF-S13-001 v1.0 · SOL-S13-001 0.1 §6 · TRACE-S13-001 §2 · DES-DB/API/ARCH/UI 0.1
- **depends_on**: SOL/ADR/DES đã bàn giao; blocks D-13-QA & Frontend (contract DES-API)

## Tóm Tắt
Triển khai backend plugin `inventory` độc lập (direct DB, `pu-inventory`) theo thiết kế DES-S13 đã bàn giao. P0 gồm skeleton/manifest/migration 7 file, 25 entity+repository đăng ký registry, master data, ledger bất biến + 5 chỉ số + AVCO, giữ hàng concurrency, nhập/QC/backorder, xuất FEFO/FIFO/serial, chuyển 1&2 bước, kiểm kê mù, đảo phiếu, khóa kỳ, báo cáo, audit/outbox, i18n và integration test trên PG/Redis thật.

## Task Con
| Task | Phạm vi |
| :--- | :--- |
| TASK-652 | Skeleton, pu-inventory, manifest, error/response key, RLS/registry, 4 envelope, i18n |
| TASK-653 | Master data Warehouse/Zone/Rack/Bin/SKU/UoM/Lot/Serial + tenant/warehouse scope |
| TASK-654 | Ledger/5 chỉ số/AVCO/reversal/period lock + trigger bất biến |
| TASK-655 | Reservation concurrency (Redis + FOR UPDATE) + release hook |
| TASK-656 | Receipt/QC/backorder + issue FEFO/FIFO/serial + âm kho |
| TASK-657 | Transfer 1&2 bước + stocktake mù + GAIN/LOSS |
| TASK-658 | Stock card/XNT/aging/export + audit/config/outbox + tests |

## Write Scope
`plugins/inventory/**` (trừ `web/**` của agent Frontend), `plugins/pom.xml`, `docs/system/entity_registry/README.md`, 7 item backend + handoff. KHÔNG sửa confirmation/design/TR/reading guide/index, KHÔNG commit/push.

## Kiểm Chứng (lệnh / môi trường / kết quả thật)
- `mvn -f plugins/pom.xml -pl inventory -am -DskipTests package` → **PASS**
- `mvn -f plugins/pom.xml -pl inventory test` → **PASS (11 tests, 0 failures/errors)** trên PostgreSQL `openerp_test_s13` + Redis thật
- Environment: Windows 10, OpenJDK 21.0.12.1, Maven 3.9.12, PostgreSQL localhost:5432 (user `openerp`), Redis localhost:6379 (password env), DB test `openerp_test_s13`.
- Static: 25entity `@RegisterEntity` (xem `entity_registry/README.md`), 0 `Map<String,Object>` cho response DTO, 0 H2, 0 emoji, 0 REST cross-plugin, i18n vi/en 174 key đồng nhất.
- Chưa chạy: `mvn -f plugins/pom.xml -pl inventory -am test` bị chặn bởi SDK test `PluginDbBackupRestoreMinioIntegrationTest` (MinIO không sẵn trong môi trường — ngoài write scope); đã chạy riêng module inventory bằng artifact SDK đã cài.

## Rủi Ro / Phần Chưa Làm (trung thực, KHÔNG đánh Done)
- Không tự đánh Done/Pass/Approved; chờ QA TR-S13-001.
- Warehouse scope Mapping: SDK TenantContext chỉ có `branchIds()` (không có `warehouse_ids`); dùng branch scope từ JWT làm ranh kho — cần Core bổ sung `warehouse_ids` projection để phủ AC-01 toàn phần.
- Auto-release reservation quá hạn có hook `ReservationService.releaseExpired(tenantId)` nhưng chưa wired scheduler single-leader theo tenant registry (P1/hệ thống).
- Outbox ghi row PENDING trong cùng transaction; Kafka drain publisher chưa triển khai (đúng nghĩa vụ P0 AC-16 là phát event).
- Workflow/form/document-template callback & UI là P1 theo SOL §6.2 — chỉ chừa contract/hook, không code.


## Lịch Sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Developer tạo/thực hiện P0, bàn giao In Review | Gói D-13-DEV-BE |

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified. Historical reconciliation 2026-12-22: feature tổng v1.0 hoàn tất phạm vi P0 — `TR-S13-001` 2.1/3.1 Pass, `REV-S13-001` 1.0 CLOSED 2026-12-15 (Owner-directed); P1/P2 carry-over ghi tại `09_review/sprint_review.md`; phạm vi UI/AC sau đó được tái chuẩn hóa bởi Rework 4/5 (`FEAT-85`, `FEAT-86`, `FEAT-87`).
