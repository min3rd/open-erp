# [TASK-839] Accounting Backend Foundation, 50 Entities/Repositories, RBAC & 7 Seeders Layer A/B

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-839` / Task / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #236 (https://github.com/min3rd/open-erp/issues/236) |
| Severity / trạng thái | **High** / **Done** |
| Parent / depends_on | `FEAT-90` / `TASK-837`, `TASK-838` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/accounting/pom.xml`, `plugins/accounting/src/main/java/com/vn9melody/openerp/plugins/accounting/{api,bootstrap,dto,entity,repository}/**`, `AccountingTx.java`, `AccountingContextSupport.java`, `AccSodGuard.java`, `AccountingAuditService.java`, `AccountingStarterPackService.java` |

## 1. Mục tiêu
- Khởi tạo Maven module `plugin-accounting` (`classifier=lib`), đầy đủ 23 enums 1-1, `AccountingErrorCode`, `AccountingResponseKey`, `AccountingSupport`, DTO `record` (`@JsonProperty("snake_case")`, `BigDecimal`).
- Tạo đủ **50 `@Entity`** (`@RegisterEntity(moduleKey = "accounting", schema = "public")`) và **50 Panache repositories** (`@PersistenceUnit("pu-accounting")`).
- Triển khai `AccountingTx`, `AccountingContextSupport`, `AccSodGuard` (so `userId`, chặn `AUDITOR`), `AccountingAuditService` (4 tầng bất biến), `AccountingRolePermissionMatrix`/`Seeder`.
- Triển khai 7 Seeders Lớp A/B (`AccountingStarterPackService`: bootstrap không ghi đè, Readiness checklist, seed `Công ty Minh An` `is_demo_data=true`, reset `XOA DEMO` giữ nguyên 100% dữ liệu thật).

## 2. Tiêu chí kiểm chứng
- `AccountingIntegrationTest`: 50 bảng + RLS + seed idempotent + reset `XOA DEMO` giữ dữ liệu thật.

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
