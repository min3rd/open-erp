# [HANDOFF-S13-BE] Gói D-13-DEV-BE — Bàn giao backend `plugins/inventory` cho PM/QA

| Trường | Giá trị |
| :--- | :--- |
| Gói việc | D-13-DEV-BE (owner `sdlc-developer`, reviewer PM Self-reviewed) |
| Baseline | `feat/sprint-13-plugin-inventory` @ `770641682f81822c5be150496b80cb8ee7dc7d93` |
| Ngày bàn giao | 2026-12-15 |
| Trạng thái item | FEAT-75 + TASK-652..658 = **In Review / Testing**, không item nào Done |
| Không commit/push | Đúng chỉ thị; mọi thay đổi ở working tree |

## 1. Tóm tắt
Backend P0 thật, chạy được, cho plugin `inventory` theo CONF-S13-001 v1.0 + DES-S13 0.1. Direct DB (`pu-inventory`, 25 entity/repository typed), ZERO REST mang dữ liệu liên plugin, 7 migration SQL + RLS/trigger bất biến, ledger/AVCO/5 chỉ số, reservation concurrency (Redis + `FOR UPDATE`), nhập/QC/backorder, xuất FEFO/FIFO/serial, chuyển 2 bước, kiểm kê mù, reversal/period lock, báo cáo/audit/outbox, i18n vi/en.

## 2. Item & AC
| Item | Trạng thái | AC |
| :--- | :--- | :--- |
| FEAT-75 | In Review | tổng hợp P0, link 6 task |
| TASK-652 | In Review | AC-01, AC-02, AC-17(API) |
| TASK-653 | In Review | AC-01, AC-03 |
| TASK-654 | In Review | AC-04, AC-12, AC-13, AC-14 |
| TASK-655 | In Review | AC-06, AC-07(hook), AC-09 |
| TASK-656 | In Review | AC-05, AC-08, AC-09 |
| TASK-657 | In Review | AC-10, AC-11 |
| TASK-658 | In Review | AC-15, AC-16(outbox), AC-20(backend), AC-21(audit) |

**P1/KHÔNG code** (đúng phân rã SOL §6.2): AC-16 end-to-end notification (mới phát outbox), AC-17 workflow callback, AC-21 workflow DOA + Drawer Audit UI, AC-22 form resolve 3 tầng, AC-23 document-template render/email. Chỉ chừa hook/contract.

## 3. File đã tạo/sửa (đường dẫn tuyệt đối)
- `D:\Projects\open-erp\plugins\inventory\pom.xml`, `plugin.json`, `.gitignore`, `migrations\*.sql` (7 + 7 down)
- `D:\Projects\open-erp\plugins\inventory\src\main\resources\application.properties`, `META-INF\resources\i18n\{vi,en}.json`
- `D:\Projects\open-erp\plugins\inventory\src\main\java\com\vn9melody\openerp\plugins\inventory\{api,dto,entity,repository,service,resource,tenancy}\*` (92 file Java)
- `D:\Projects\open-erp\plugins\inventory\src\test\java\com\vn9melody\openerp\plugins\inventory\{InventoryRealDbIntegrationTest,InventoryContractTest}.java`, `src\test\resources\application.properties`
- `D:\Projects\open-erp\plugins\pom.xml` (thêm module)
- `D:\Projects\open-erp\docs\system\entity_registry\README.md` (danh sách 25 entity inventory)
- 7 item `FEAT-75`/`TASK-652..658` + file này trong `docs\sprints\sprint_13_plugin_inventory\07_items\`

KHÔNG đụng: `04_confirmation/**`, `05_solutions/**`, `06_designs/**`, `08_testing/**`, `09_review/**`, `00_READING_GUIDE.md`, `plugins/inventory/web/**`, index/ID của PM.

## 4. Lệnh đã chạy & kết quả thật
| Lệnh | Kết quả |
| :--- | :--- |
| `mvn -f plugins/pom.xml -pl inventory -am -DskipTests package` | **PASS** |
| `mvn -f plugins/pom.xml -pl inventory test` | **PASS — 11 tests, 0 failures, 0 errors** (8 integration trên PG/Redis thật + 3 contract) |
| `mvn -f plugins/pom.xml -pl inventory -am test` | **FAIL ngoài scope**: SDK `PluginDbBackupRestoreMinioIntegrationTest` lỗi `Backup storage provider is unavailable` (MinIO không bật). Đã chạy riêng module inventory với SDK artifact có sẵn → PASS. |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/07_items` | xem kết quả trong phần cập nhật cuối |

Môi trường: Windows 10 Pro, OpenJDK 21.0.12.1, Maven 3.9.12, PostgreSQL `localhost:5432/openerp_test_s13` (user `openerp`), Redis `localhost:6379`, quarkus 3.15.1.

## 5. Bằng chứng test (fixture thật)
`FIX-S13-TENANT-01` (2 tenant chồng code `WH1`), `FIX-S13-CONC-01` (10 request → 1×201/9×422), `FIX-S13-UOM-01` (base UoM BigDecimal), `FIX-S13-QC-01` (QC/Backorder), `FIX-S13-TRANSFER-01` (2 bước conservation), `FIX-S13-BLIND-01` (không có `system_qty`), `FIX-S13-REVERSE-01` (period close chặn reverse), SoD `maker==checker` → 403. Schemas tạo/drop từ 7 migration trong `@BeforeAll/@AfterAll`; KHÔNG H2/mock repo.

## 6. Rủi ro / Blocker / Việc tiếp theo cho QA
- R1: SDK upstream test fail do MinIO (ngoài write scope) → PM quyết bật MinIO profile hoặc exclude khi chạy `-am`.
- R2: `TenantContext` SDK chỉ có `branchIds()`, không có `warehouse_ids`; scope kho dùng branch scope từ JWT. Cần Core bổ sung projection để phủ AC-01 toàn phần.
- R3: `releaseExpired(tenantId)` là hook, chưa có scheduler single-leader; outbox chưa có Kafka drain (đúng nghĩa vụ P0 AC-16 là phát row).
- R4: Frontend build ghi đè `src/main/resources/META-INF/resources/` (đã xảy ra 1 lần với i18n backend); file i18n đã khôi phục — PM kiểm tra lại trước QA nếu Frontend build lại.
- QA: chạy TR-S13-001 canonical (1 file, tăng version), Dual-Mode Desktop `>=1280px` + Mobile Ionic `390x844` (`overflow=0`, touch `>=40px`, `0 console.error`), nhúng ảnh luồng end-to-end; kiểm chứng stable ID theo DES-UI §4. Không tự đánh Done/Pass thay QA.
