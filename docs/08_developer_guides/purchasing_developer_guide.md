# Hướng Dẫn Phát Triển — Module Mua Hàng & Cung Ứng (`purchasing`, Sprint 15)

## 1. Cấu trúc mã nguồn
- **Backend (`plugins/purchasing/`)**:
  - `api/`: `PurchasingErrorCode`, `PurchasingResponseKey`, `PurchasingSupport`
  - `enums/`: `PurchasingEnums` (đồng bộ 1-1 với `src/frontend/shared/enums/purchasing.enum.ts`)
  - `entity/` & `repository/`: 41 `@Entity` gắn `@RegisterEntity(moduleKey="purchasing", schema="public", table="pur_*")` và 41 repository gắn `@PersistenceUnit("pu-purchasing")`
  - `tenancy/`: `PurchasingPuSchemaConnectionResolver`, `PurchasingPuSchemaTenantResolver`
  - `bootstrap/`: `PurchasingRolePermissionMatrix` (36 permissions, 7 roles), `PurchasingRolePermissionSeeder`
  - `service/`: `PurchasingContextSupport`, `PurchasingTx`, `PurSodGuard`, `PurchasingAuditService`, `PurchasingSupplierService`, `PurchasingBudgetAndPrService`, `PurchasingRfqAndOrderService`, `PurchasingExecutionAndApService` (đã ràng buộc `poId` ownership cho `po_line_id` trong `createSes`/`decideSes`), `PurchasingStarterPackService` (gồm `getFormSchema`, `renderDocument`, `sendDocumentEmail`, `getDocumentDownloadUrl` fail-closed có allowlist `DOC_ENTITY_TYPES` & kiểm tra tồn tại theo `tenant_id`)
  - `event/`: `PurchasingEventHandler` (`inventory.voucher.posted`)
  - `resource/`: `PurchasingModuleGuardFilter`, `PurchasingSupplierResource`, `PurchasingSourcingResource`, `PurchasingExecutionResource`, `PurchasingWorkspaceResource` (thêm `GET /forms/{entityType}/schema`, `POST /documents/{entityType}/{entityId}/email`, `GET /documents/{snapshotId}/download-url`)
- **Frontend (`plugins/purchasing/web/`)**:
  - Custom element `op-purchasing-app` đóng gói same-origin `/modules/purchasing/main.js`
  - **13/13 ngôn ngữ bản ngữ** (`vi`, `en`, `zh-CN`, `ja`, `ko`, `es`, `fr`, `de`, `pt-BR`, `ru`, `ar` RTL, `th`, `id`), **439 keys/locale**, parity 100%, `PurchasingI18nService` fallback `EN`, Zero-Emoji, 0 file `.spec.ts`
  - Components chuyên biệt: `purchasing-nav`, `purchasing-data-view`, `purchasing-form-schema` (render biểu mẫu động từ `FormDefinitionQueryApi`), `purchasing-doc-output-drawer` (13 ngôn ngữ từ `LANGUAGES`, mặc định `currentLang()`), `purchasing-proof-capture` (photo input `capture="environment"` + pointer-event HTML5 canvas signature pad)
  - Căn chỉnh form/drawer chuẩn: `[reserveErrorSpace]="true"` đồng nhất, `.pur-col-full` & `.pur-embed app-form-grid > * { min-width: 0; width: 100%; }` (`maxTopDelta=0px` trên 13 drawer/form)

## 2. Ranh giới liên module (`ModuleBoundaryArchitectureTest`)
`purchasing` chỉ tham chiếu các interface công bố trong `api/` được allowlist:
- `InventoryPurchasingApi` (`inventory`)
- `CrmBackToBackDemandApi` (`crm`)
- `DocumentOutputApi`, `DocumentEmailApi` (`document-template`)
- `FormDefinitionQueryApi` (`form`)
- `WorkflowPurchasingDefinitions` (`workflow`)

Cấm import `entity/`, `repository/`, `service/`, `resource/` của module khác; cấm gRPC/Kafka/REST nội bộ.

## 3. Kiểm thử thực dụng (cấm H2, cấm `.spec.ts`)
- Integration test backend: `mvn -f plugins/pom.xml -pl purchasing test -Dtest=PurchasingIntegrationTest` (chạy trên PostgreSQL 16 DB riêng `openerp_test_s15` + Redis 7 DB `/9`).
- Architecture & registry tests: `mvn -f src/backend/pom.xml test "-Dtest=ModuleRegistryTest,ModuleBoundaryArchitectureTest"`.
- Build frontend bundle: `node scripts/build-web-sme.mjs`.
