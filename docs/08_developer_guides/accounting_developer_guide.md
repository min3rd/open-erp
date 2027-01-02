# Hướng Dẫn Phát Triển — Module Thu Chi & Kế Toán (`accounting`, Sprint 17)

## 1. Cấu trúc mã nguồn
- **Backend (`plugins/accounting/`)**:
  - `api/`: `AccountingErrorCode`, `AccountingResponseKey`, `AccountingSupport`, `AccountingEnums` (đồng bộ 1-1 với `src/frontend/shared/enums/accounting.enum.ts`)
  - `dto/`: `AccountingDtos` (DTO `record` định kiểu mạnh, JSON `snake_case`, không trả `Map<String, Object>`)
  - `entity/` & `repository/`: **50 `@Entity`** gắn `@RegisterEntity(moduleKey="accounting", schema="public", table="acc_*")` và **50 `PanacheRepositoryBase`** gắn `@PersistenceUnit("pu-accounting")`
  - `tenancy/`: `AccountingPuSchemaConnectionResolver`, `AccountingPuSchemaTenantResolver`
  - `bootstrap/`: `AccountingRolePermissionMatrix` (**61** quyền 3 đoạn `accounting:*:*`), `AccountingRolePermissionSeeder`
  - `event/`:
    - `AccountingEventPublisher` (phát 6 sự kiện outbox `accounting.*` sang `module_outbox_events`)
    - `AccountingOutboxEventHandler` (`implements ModuleEventHandler` tiêu thụ `inventory.*`, `crm.*`, `purchasing.*`; tách 3 transaction `QuarkusTransaction.requiringNew()` bên trong `TenantContextBridge.withTenant(...)` để lưu bền vững bản ghi `acc_inbox_events` trạng thái `FAILED` khi nghiệp vụ rollback)
  - `service/`: `AccountingTx`, `AccountingContextSupport`, `AccSodGuard`, `AccountingAuditService`, `AccountingStarterPackService` (Lớp A/B seed `Công ty Minh An`, auto-seed templates/workflows, `buildRichMergeData`, `formatPlainMoney`, `getDocumentHistory`, `renderDocument`, `emailDocument` fail-closed), `AccountingSetupAndTreasuryService` (`WorkflowCommandPort.openInstance`), `AccountingBankAndArApService`, `AccountingGlAssetVatClosingService`, `AccountingFsAndIpoService`, `AccountingLookupService` (`listModuleLinks`, `listPartners`, `listEmployees`, `listBranches`, `listDepartments`, `listCatalogOptions`, `syncOpenItemsFromSources` với vòng lặp phân trang `while (true)`)
  - `resource/`: **7 JAX-RS resources** dưới `/api/v1/accounting`:
    1. `AccountingWorkspaceResource`
    2. `AccountingTreasuryResource`
    3. `AccountingBankArApResource`
    4. `AccountingGlTaxResource`
    5. `AccountingFsIpoResource`
    6. `AccountingLookupResource` (`/lookups/*`, `POST /ar-ap/sync-sources`)
    7. `AccountingExportResource` (UTF-8 BOM CSV + formula-injection protection: `/exports/payment-runs/{id}/bank.csv`, `/exports/trial-balance.csv`, `/exports/pnl.csv`, `/exports/ar-ap-aging.csv`, `/exports/vat-register.csv`, `/exports/fs-dossier/{id}.csv`)
- **Frontend (`plugins/accounting/web/`)**:
  - Custom element `op-accounting-app`, đóng gói same-origin `/modules/accounting/main.js` (`706.1 kB`)
  - **20 màn hình (`SCR-S17-00..19`)** hỗ trợ `/settings/apps/accounting/<screen>` và `/apps/accounting/<screen>` (có `OnChanges` đồng bộ `@Input() routePath`)
  - Helper `@shared/office`: `core/accounting-office-helper.ts` gọi `openOfficeTarget` / `buildOfficeOpenUrl` mở trực tiếp PDF/DOCX/XLSX và CSV trong `/settings/apps/office-webapp?fileUrl=...&fileName=...`
  - Components chuyên biệt: `accounting-home`, `accounting-nav`, `accounting-data-view` (đổi thứ tự cột, lọc trạng thái, nút Office export), `accounting-treasury-ops-panel`, `accounting-gl-fs-panel`, `accounting-form-schema`, `accounting-doc-output-drawer` (direct Office preview + authenticated `HttpClient` Blob download + lịch sử snapshot), `accounting-proof-capture`, `accounting-audit-drawer`
  - **13/13 ngôn ngữ bản ngữ**, **`348` keys/locale** (`328` merged), `spec=0`, `emoji=0`, `usedIcons=38`, `badIcons=[]`

## 2. Ranh giới liên module (`ModuleBoundaryArchitectureTest` — Allowlist `api/`)
`accounting` chỉ tham chiếu các interface CDI công bố trong package `api/` và SDK ports:
- `document-template`: `DocumentOutputApi`, `DocumentEmailApi`, `AccountingTemplateBootstrapApi` (`AccountingTemplateBootstrapApiImpl` tự seed 10 `ACC_TPL_*`)
- `form`: `FormDefinitionQueryApi`
- `workflow`: `WorkflowAccountingDefinitions`, `WorkflowAccountingBootstrapApi`, `WorkflowCommandPort` (`WorkflowAccountingDefinitionSeeder` tự seed 10 `accounting.*`)
- `crm`: `CrmAccountingLookupApi` (DTO records: `CustomerRef`, `SalesOrderReceivableRef`)
- `purchasing`: `PurchasingAccountingLookupApi` (DTO records: `SupplierRef`, `VendorBillPayableRef`; `postBill` phát `purchasing.vendor_bill.posted`)
- `in-app-notification`: `AccountingNotificationEventHandler` + `AccountingNotificationRenderer` (guard fail-closed `tenantId` mismatch)

Cấm import `entity/`, `repository/`, `service/`, `resource/` của module khác; cấm gRPC/Kafka/REST nội bộ.

## 3. Lưu ý kỹ thuật quan trọng
- **Hibernate ORM `persist()` trong `pu-accounting`**: mọi cột `NOT NULL` phải gán đầy đủ TRƯỚC khi gọi `repo.persist(entity)`.
- **PDF Watermark**: `OutputService.watermarkFor` trả chuỗi `"NONE"`; cả `PdfLayoutEngine.drawWatermark` và `DocumentRenderService.html` đã kiểm tra `!"NONE".equalsIgnoreCase(watermark.trim())`.
- **Authenticated Office Preview**: `src/frontend/shared/services/auth-header.interceptor.ts` đã bỏ `/api/v1/doctpl/signed-documents/` khỏi `PUBLIC_API_PREFIXES` và guard `!callerProvidedAuth` cho cả `Authorization` lẫn `X-Session-Id`.
- **Idempotency snapshot**: `DocumentOutputApiImpl.render()` trả về snapshot cũ theo `idempotencyKey`; nếu cần render lại bản mới sau khi đổi mẫu/nội dung chứng từ, cần key mới gắn version/fingerprint hoặc render trên chứng từ mới.

## 4. Kiểm thử thực dụng (cấm H2, cấm `.spec.ts`)
- Install modified plugins: `mvn -f plugins/pom.xml -pl document-template,in-app-notification,accounting install -DskipTests -q`
- Integration test backend (PG16 `openerp_test_s17` + Redis 7 `/10`): `mvn -f plugins/accounting/pom.xml test "-Dtest=AccountingIntegrationTest"` (**4/4 PASS**)
- Architecture & registry tests: `mvn -f src/backend/pom.xml test "-Dtest=ModuleBoundaryArchitectureTest,ModuleRegistryTest"` (**12/12 PASS**)
- Build frontend bundle & 13 module dist: `node scripts/build-web-sme.mjs`
