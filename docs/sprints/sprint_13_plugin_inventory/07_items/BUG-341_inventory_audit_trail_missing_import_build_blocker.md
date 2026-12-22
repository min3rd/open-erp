# [BUG-341] Inventory backend không biên dịch — thiếu import `InventoryAuditLogRepository`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-341 / Sprint 13 / Sprint 13 (working tree `feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **High** (build-blocker lịch sử) / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` (edit đồng thời, KHÔNG qua handoff) / PM |
| Cập nhật / baseline / môi trường | 2026-12-15 / HEAD `77064168…`, working tree bẩn; JDK 21.0.12.1, Maven 3.9.12, Windows 10 |
| Input / dependency / write scope | FEAT-75, TASK-658, AC-21 / `InventoryAuditTrail.java` / QA chỉ đọc, không sửa code |

## 1. Hiện tượng và hệ quả

Lần chạy đầu tiên `mvn -f plugins/pom.xml -pl inventory test` (17:12:16) thất bại ở bước `compiler:compile` trước khi chạy bất kỳ test nào:

```
[ERROR] /D:/Projects/open-erp/plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryAuditTrail.java:[18,5] cannot find symbol
  symbol:   class InventoryAuditLogRepository
  location: class com.vn9melody.openerp.plugins.inventory.service.InventoryAuditTrail
[ERROR] BUILD FAILURE   (EXIT_CODE=1)
```

`InventoryAuditTrail.java` (package `…service`) dùng `InventoryAuditLogRepository` (package `…repository`) nhưng **không có import** tương ứng — repository class tồn tại và đúng tên. Hệ quả: 0/11 test chạy được; mọi AC backend P0 bị chặn. Đây là lỗi xác nhận có log thật (`08_testing/evidence/backend-test-run.log`), không phải giả lập.

**Điểm đáng chú ý:** file bị sửa lúc `17:11:38` (ngay trước lần chạy) và được bổ sung import lúc `17:13:26` bởi một edit đồng thời trong working tree — **không** đi qua handoff dev chính thức. Baseline Sprint 13 đang thay đổi trong lúc QA; PM cần phối hợp freeze baseline.

## 2. Tái hiện

1. Trên baseline working tree lúc 17:12 (chưa có import dòng 6), từ repo root chạy `mvn -f plugins/pom.xml -pl inventory test`.
2. Quan sát `compiler:compile` báo `cannot find symbol: InventoryAuditLogRepository` tại `InventoryAuditTrail.java:18`, build dừng, không có test nào chạy.

## 3. Actual và expected

- **Actual:** BUILD FAILURE, "cannot find symbol", 0 test.
- **Expected:** biên dịch thành công rồi chạy 11 test trên PostgreSQL `openerp_test_s13` + Redis thật (đúng như handoff `HANDOFF-S13-BE` §4).
- Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/backend-test-run.log`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| 1 — 17:12:16 — `mvn -f plugins/pom.xml -pl inventory test` | compile fail / expected build ok | **Fail** | `backend-test-run.log` / QA / 2026-12-15 |
| 2 — 17:15:27 — edit đồng thời thêm `import …repository.InventoryAuditLogRepository;` (dòng 6, mtime 17:13:26), cùng lệnh | 11 tests, 0 failures/errors, BUILD SUCCESS / đúng expected | **Pass (retest)** | `backend-test-run-2.log` / QA / 2026-12-15 |

Developer chưa gửi handoff sửa lỗi riêng; QA tự retest trên working tree hiện hành. Resolved/Fixed không tự là Done — PM đối chiếu tại gate 09. Không còn Critical/High mở sau retest.

## 5. Bàn giao

- File đổi (ngoài QA): `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryAuditTrail.java` (thêm import). QA KHÔNG sửa.
- Người nhận: PM → Developer xác nhận nguồn edit & đưa vào item FEAT-75/TASK-658 lịch sử; giữ baseline ổn định cho các lần QA sau.
- Blocker liên quan (không phải bug sản phẩm, ghi trong TR §8): dev stack `openerp-backend-dev` exit do Flyway checksum mismatch trên DB `openerp_dev` dùng chung — chặn Dual-Mode browser; PM quyết reset DB hoặc repair.
- Không Deferred (đã Resolved + retest Pass).

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done. Historical reconciliation 2026-12-22: QA retest Pass tại `TR-S13-001` 2.1 (21 test PG/Redis thật); `REV-S13-001` 1.0 ghi nhận `BUG-341..343` Done khi đóng Sprint 13 ngày 2026-12-15. Không hồi tố; phạm vi sau đó được tái chuẩn hóa bởi Rework 4/5.
