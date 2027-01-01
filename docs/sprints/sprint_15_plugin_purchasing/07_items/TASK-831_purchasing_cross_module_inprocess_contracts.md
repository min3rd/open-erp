# [TASK-831] Hợp Đồng In-Process Liên Module (`inventory`, `crm`, `form`, `workflow`, `document-template`, `catalog`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-831` / Task / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #224 (https://github.com/min3rd/open-erp/issues/224) |
| Severity / trạng thái | **High** / **Done (`CLOSED` — PR #230 Open, Pending Owner merge)** |
| Parent / depends_on | `FEAT-89` / `TASK-830` |
| Owner / reviewer | `sdlc-architect` + `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/inventory/src/main/java/.../api/*`, `plugins/crm/src/main/java/.../api/*`, `plugins/form/src/main/java/.../api/*`, `plugins/workflow/src/main/java/.../api/*`, `plugins/document-template/src/main/java/.../api/*`, `ModuleBoundaryArchitectureTest.java` |

## 1. Mục tiêu
- Bổ sung hợp đồng in-process additive (DTO `record`, ZERO REST/gRPC/Kafka):
  - `inventory`: `InventoryPurchasingApi` (`listBelowMinSkus`, `syncPurchaseIncoming`, `cancelPurchaseIncoming`, `createSupplierReturn`, `applyLandedCost`).
  - `crm`: `CrmBackToBackDemandApi` (`listPendingPurchaseDemands`).
  - `form`: nhận diện `PUR_*` entity types (`PUR_SUPPLIER`, `PUR_PR`, `PUR_RFQ`, `PUR_PO`, `PUR_SES`, `PUR_BILL`, `PUR_RETURN`).
  - `workflow`: `WorkflowPurchasingDefinitions` (9 definition keys `purchasing.*`).
  - `document-template`: hỗ trợ template codes `PUR_TPL_*` (6 mẫu in/email).
- Cập nhật `CROSS_MODULE_ALLOWLIST` trong `ModuleBoundaryArchitectureTest.java`.

## 2. Tiêu chí kiểm chứng
- Biên dịch toàn bộ modules sạch; `ModuleBoundaryArchitectureTest` PASS (chỉ allowlist `api/` công bố).

## 3. Bằng chứng hoàn thành (2027-01-01)
- `InventoryPurchasingApi` + impl, `CrmBackToBackDemandApi` + impl, `FormDefinitionQueryApiImpl` (7 `PUR_*` entity types), `WorkflowPurchasingDefinitions` (9 `purchasing.*` workflow keys).
- `ModuleBoundaryArchitectureTest`: **6/6 PASS** (12 modules, 190 entities, 41 purchasing entities, `CROSS_MODULE_ALLOWLIST` sạch).
