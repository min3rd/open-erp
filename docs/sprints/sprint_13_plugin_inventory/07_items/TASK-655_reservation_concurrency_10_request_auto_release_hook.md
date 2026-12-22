# [TASK-655] Reservation concurrency 10 request & auto-release hook

- **Mã Công Việc**: TASK-655
- **Phân Loại**: Technical Task
- **Mức Độ Ưu Tiên**: [x] Critical / [ ] High / [ ] Medium / [ ] Low
- **Người Phụ Trách (Assignee)**: sdlc-developer
- **Reviewer**: PM (Self-reviewed) · QA kiểm chứng sau bàn giao
- **Thuộc Sprint**: Sprint 13 — Plugin Inventory (backend)
- **Trạng Thái**: [ ] To Do / [ ] In Progress / [ ] In Review / [ ] Testing / [x] **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file)
- **AC phủ**: AC-06, AC-07 (hook), AC-09 (phần reserve)
- **Baseline**: branch `feat/sprint-13-plugin-inventory` @ `770641682f81822c5be150496b80cb8ee7dc7d93` (`origin/develop`)
- **Input**: CONF-S13-001 v1.0 · SOL-S13-001 0.1 §6 · TRACE-S13-001 §2 · DES-DB/API/ARCH/UI 0.1
- **depends_on**: SOL/ADR/DES đã bàn giao; blocks D-13-QA & Frontend (contract DES-API)

## Đã Làm
- `ReservationService.create`: Redis lock `SET NX PX` theo `(tenant, warehouse, sku)` (fail-closed `INV_LOCK_UNAVAILABLE`), `FOR UPDATE` balance, idempotency_key unique, SERIAL bị chặn giữ, thiếu tồn → 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK`.
- `release/cancel`: trả `Available` (**KHÔNG** ghi dòng ledger 0-qty — xem [ADR-S13-004](../05_solutions/05_ADR-S13-004_reservation_release_ledger.md) v0.1, PM chốt 2026-12-15 để giải quyết mâu thuẫn `chk_ledger_qty_nonzero` với DES-API §8; vẫn ghi audit RELEASE + outbox, `on_hand` giữ nguyên), phát outbox. `releaseExpired(tenantId)` cho job nền (AC-07); consume khi xuất POSTED. Enum `RESERVATION_RELEASE` giữ trong contract Java/TS nhưng không persist vào ledger.
- Test concurrency: 10 request đồng thời trên `Available=1` → đúng 1×201, 9×422, tồn không âm (đã chạy thật).

## File Đã Đổi / Tạo
`.../service/{ReservationService,InventoryLockService}.java`, `.../resource/InventoryReservationResource.java`, `.../dto/InventoryRequestDtos.java`.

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

- **Trạng thái hiện hành:** Done — Verified (historical). Lịch sử v1.0: `TR-S13-001` 2.1/3.1 + `REV-S13-001` 1.0 CLOSED 2026-12-15 (Owner-directed; P0 31 Pass/0 Fail, backend 21 test PG/Redis thật); AC/UI sau đó được tái chuẩn hóa bởi Rework 4/5 (`FEAT-85/86/87`, TR 7.0/8.9/8.11). File từng ghi In Review/Testing — đã đối soát theo nguồn TR/REV.
