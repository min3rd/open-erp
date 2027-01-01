# Hướng Dẫn Phát Triển — Module Mua Hàng & Cung Ứng (`purchasing`, Sprint 15)

## 1. Cấu trúc mã nguồn
- **Backend (`plugins/purchasing/`)**:
  - `api/`: `PurchasingErrorCode`, `PurchasingResponseKey`, `PurchasingSupport`
  - `enums/`: `PurchasingEnums` (đồng bộ 1-1 với `src/frontend/shared/enums/purchasing.enum.ts`)
  - `entity/` & `repository/`: 41 `@Entity` gắn `@RegisterEntity(moduleKey="purchasing", schema="public", table="pur_*")` và 41 repository gắn `@PersistenceUnit("pu-purchasing")`
  - `tenancy/`: `PurchasingPuSchemaConnectionResolver`, `PurchasingPuSchemaTenantResolver`
  - `bootstrap/`: `PurchasingRolePermissionMatrix` (36 permissions, 7 roles), `PurchasingRolePermissionSeeder`
  - `service/`: `PurchasingContextSupport`, `PurchasingTx`, `PurSodGuard`, `PurchasingAuditService`, `PurchasingSupplierService`, `PurchasingBudgetAndPrService`, `PurchasingRfqAndOrderService`, `PurchasingExecutionAndApService`, `PurchasingStarterPackService`
  - `event/`: `PurchasingEventHandler` (`inventory.voucher.posted`)
  - `resource/`: `PurchasingModuleGuardFilter`, `PurchasingSupplierResource`, `PurchasingSourcingResource`, `PurchasingExecutionResource`, `PurchasingWorkspaceResource`
- **Frontend (`plugins/purchasing/web/`)**:
  - Custom element `op-purchasing-app` đóng gói same-origin `/modules/purchasing/main.js`
  - 100% i18n `vi.json` / `en.json` (168 keys), Zero-Emoji, 0 file `.spec.ts`

## 2. Ranh giới liên module (`ModuleBoundaryArchitectureTest`)
`purchasing` chỉ tham chiếu các interface công bố trong `api/` được allowlist:
- `InventoryPurchasingApi` (`inventory`)
- `CrmBackToBackDemandApi` (`crm`)
- `DocumentOutputApi`, `DocumentEmailApi` (`document-template`)
- `WorkflowPurchasingDefinitions` (`workflow`)

Cấm import `entity/`, `repository/`, `service/`, `resource/` của module khác; cấm gRPC/Kafka/REST nội bộ.

## 3. Kiểm thử thực dụng (cấm H2, cấm `.spec.ts`)
- Integration test backend: `mvn -f plugins/pom.xml -pl purchasing test -Dtest=PurchasingIntegrationTest` (chạy trên PostgreSQL 16 DB riêng `openerp_test_s15` + Redis 7 DB `/9`).
- Architecture & registry tests: `mvn -f src/backend/pom.xml test -Dtest=ModuleRegistryTest,ModuleBoundaryArchitectureTest`.
- Build frontend bundle: `node scripts/build-web-sme.mjs`.
