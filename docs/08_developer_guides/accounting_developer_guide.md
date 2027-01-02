# Hướng Dẫn Phát Triển — Module Thu Chi & Kế Toán (`accounting`, Sprint 17)

## 1. Cấu trúc mã nguồn
- **Backend (`plugins/accounting/`)**:
  - `api/`: `AccountingErrorCode`, `AccountingResponseKey`, `AccountingSupport`, `AccountingEnums` (đồng bộ 1-1 với `src/frontend/shared/enums/accounting.enum.ts`)
  - `dto/`: `AccountingDtos` (DTO `record` định kiểu mạnh, JSON `snake_case`, không trả `Map<String, Object>`)
  - `entity/` & `repository/`: **50 `@Entity`** gắn `@RegisterEntity(moduleKey="accounting", schema="public", table="acc_*")` và **50 `PanacheRepositoryBase`** gắn `@PersistenceUnit("pu-accounting")`
  - `tenancy/`: `AccountingPuSchemaConnectionResolver`, `AccountingPuSchemaTenantResolver`
  - `bootstrap/`: `AccountingRolePermissionMatrix` (**61** quyền 3 đoạn `accounting:*:*`), `AccountingRolePermissionSeeder`
  - `event/`: `AccountingOutboxEventHandler` (idempotent theo `event_id` cho sự kiện `crm`, `inventory`, `purchasing`, `payroll`)
  - `service/`: `AccountingTx`, `AccountingContextSupport`, `AccSodGuard`, `AccountingAuditService`, `AccountingStarterPackService` (Lớp A/B seed `Công ty Minh An`, reset `XOA DEMO`, `getFormSchema`, `renderDocument`, `emailDocument` fail-closed), `AccountingSetupAndTreasuryService`, `AccountingBankAndArApService`, `AccountingGlAssetVatClosingService`, `AccountingFsAndIpoService`
  - `resource/`: 5 JAX-RS resources dưới `/api/v1/accounting`: `AccountingWorkspaceResource`, `AccountingTreasuryResource`, `AccountingBankArApResource`, `AccountingGlTaxResource`, `AccountingFsIpoResource`
- **Frontend (`plugins/accounting/web/`)**:
  - Custom element `op-accounting-app`, đóng gói same-origin `/modules/accounting/main.js`
  - **20 màn hình (`SCR-S17-00..19`)** hỗ trợ cả prefix `/settings/apps/accounting/<screen>` lẫn `/apps/accounting/<screen>` (có `OnChanges` đồng bộ `@Input() routePath` khi bấm sidebar host)
  - **13/13 ngôn ngữ bản ngữ** (`vi`, `en`, `zh-CN`, `ja`, `ko`, `es`, `fr`, `de`, `pt-BR`, `ru`, `ar` RTL, `th`, `id`), **248 keys/locale** (`228` key merge vào bundle sau khi loại key menu đã có ở host), Zero-Emoji, **0 file `.spec.ts`**
  - Components chuyên biệt: `accounting-nav`, `accounting-data-view`, `accounting-form-schema`, `accounting-doc-output-drawer`, `accounting-proof-capture`, `accounting-audit-drawer`
  - Căn chỉnh chuẩn `@shared/*`: `app-page-header` (`titleKey`/`infoTooltipKey`), `ContextMenuService`/`app-context-menu` (`panelId="accounting-context-menu"`), `[reserveErrorSpace]="true"`, `.acc-col-full`

## 2. Ranh giới liên module (`ModuleBoundaryArchitectureTest`)
`accounting` chỉ tham chiếu các interface CDI công bố trong package `api/` được allowlist:
- `DocumentOutputApi`, `DocumentEmailApi` (`document-template`)
- `FormDefinitionQueryApi` (`form`)
- `WorkflowAccountingDefinitions` (`workflow`)

Cấm import `entity/`, `repository/`, `service/`, `resource/` của module khác; cấm gRPC/Kafka/REST nội bộ.

## 3. Lưu ý Hibernate ORM `persist()` trong `pu-accounting`
Do Hibernate 6 snapshot giá trị tại thời điểm gọi `persist()` trong Quarkus Panache, **mọi cột `NOT NULL` phải được gán giá trị đầy đủ TRƯỚC khi gọi `repo.persist(entity)`** (hoặc `repo.flush()` khi cần cập nhật tổng hợp sau insert con).

## 4. Kiểm thử thực dụng (cấm H2, cấm `.spec.ts`)
- Integration test backend: `mvn -f plugins/accounting/pom.xml test -Dtest=AccountingIntegrationTest` (chạy trên PostgreSQL 16 DB riêng `openerp_test_s17` + Redis 7 DB `/10`).
- Architecture & registry tests: `mvn -f src/backend/pom.xml test "-Dtest=ModuleRegistryTest,ModuleBoundaryArchitectureTest"`.
- Build frontend bundle & 13 module dist: `node scripts/build-web-sme.mjs`.
