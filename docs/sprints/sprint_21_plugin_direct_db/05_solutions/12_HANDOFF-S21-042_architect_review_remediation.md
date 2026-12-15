# HANDOFF-S21-042 — Work order Architect: sửa REV-S21-003 FAIL (8 findings, 3 High)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-042 / Work order (PM → Architect) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Dispatched 1.0 / 2026-12-14** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` nhận; reviewer độc lập `sdlc-qa` re-check |
| Nguồn | `REV-S21-003` **1.0 FAIL** (3 High must-fix); chỉ thị người dùng 2026-12-14; `CONF-S21-001` 1.4 |

## 1. Mục tiêu
Đưa thiết kế mở lại từ FAIL → đủ điều kiện cho reviewer re-check PASS. **Không mở Chặng 07, không cấp item code, không sửa rules/code** khi còn High. Sửa đúng 8 findings, không hạ AC, không tạo file review mới.

## 2. Input
- `09_review/05_REV-S21-003_independent_design_recheck.md` **1.0** — findings F-01…F-08 (đọc nguyên văn mục findings).
- `05_solutions/10_ADR-S21-004_*.md` 1.0; SOL 1.1; ADR-001 0.10; ADR-002 0.9; ADR-003 1.3; DES-ARCH 0.13; DES-DB 0.13; DES-API 1.5; DES-UI 0.9; `11_DELIVERY-S21-004` 1.0.
- `CONF-S21-001` 1.4; `09_review/evidence_reopen/00_code_inventory_2026_12_14.md` 0.1.

## 3. Write scope / dependency
- **Write:** ADR-S21-004 → **1.1**; SOL → 1.2; ADR-001 → 0.11; ADR-002 → 0.9.1 (hoặc 1.0); ADR-003 → 1.3.1 (chỉ note nếu cần); DES-ARCH → 0.14; DES-DB → 0.14; DES-API → 1.6; DES-UI → 0.9.1 (chỉ metadata F-08); `11_DELIVERY-S21-004` → 1.1.
- **Không ghi:** `09_review/05_REV-S21-003_*` (reviewer tự tăng 1.1), `AGENTS.md`, `.agents/rules/**`, `07_items/**`, `08_testing/**`, `00_READING_GUIDE.md`, PM indexes, code.
- `depends_on`: REV 1.0. `blocks`: reviewer re-check, Design ready, item code, QA.

## 4. Must-fix (từ REV-S21-003)

| ID | Mức | Yêu cầu cụ thể |
| :--- | :--- | :--- |
| F-01 | High | Rà **toàn source tree** (read-only) các resource REST mang data/command ngoài baseline 24: `WorkflowInternalResource` 3 path `/api/v1/workflow/internal/instances\|instances/{id}\|tasks/{id}/actions`, `InternalPluginTenantsResource` `/api/v1/internal/tenants`, `PublicDocumentVerifyResource` `/api/v1/doctpl/internal/verify/{token}`, event receiver employee/attendance/workflow, `ScopeProjectionResource`. Bổ sung từng cái vào map REST→gRPC/Kafka hoặc chứng minh control-plane thuần túy nằm allowlist; cập nhật deletion list/allowlist để `grep=0` khả thi cho AC-S21-18. |
| F-02 | High | Proto gRPC code-complete: định nghĩa **tất cả** message/rpc cần thiết (WorkflowCreate, OffboardingQuery, AdminList, AssignmentQuery, FormResponseQuery, CrossPluginCommandService, CrossPluginOpsService, GetStatus, …) với field/type; chốt **1 file proto canonical** (ADR §4.4 nói 3 file, DES-API §20.1 nói gom 1 — chọn một, cập nhật caller) để Developer sinh stub typed. |
| F-03 | High | Entity/Repository feasibility: thiết kế giải quyết thực tế resolver hiện tại (`HibernateTenantResolver` trả UUID tenant; `HibernateTenantConnectionResolver → TenantDatabaseRoutingService.openConnection` route DB; `TenantJpaContext` ThreadLocal<UUID>; config `multitenant=DATABASE` chỉ backend; **0 Hibernate config trong 9 plugin**). Phải nêu rõ cơ chế phân giải schema `tenant_<id8>_<plugin>` theo `(tenant, plugin)` (vd datasource per (tenant,plugin) + Hibernate schema-per-tenant hoặc resolver mở rộng), bước cấu hình cho 9 plugin, và cách không reintroduce string table/column. D-01 chỉ được tuyên bố khả thi sau khi có cơ chế này. |
| F-04 | Medium | Chốt **một** mã lỗi fail-closed canonical cho catalog (ADR-004/DES-DB/ADR-002/DES-API đang 4 mã khác nhau); tách rõ `PRIMARY_FALLBACK` vs `HARD_ERROR`. |
| F-05 | Medium | Nêu probe đo replica lag: nguồn (pg_stat_replication / lag metric), tần suất, giá trị `unknown` → fail-closed; để QA inject được. |
| F-06 | Medium | Allowlist A5 `PluginRuntimeGatewayResource`: liệt kê cụ thể route/payload control được phép, chứng minh không mang data nghiệp vụ. |
| F-07 | Low | 6 registry/cache (`TenantCacheIndex`, `CrossPluginWriteHandlerRegistry`, `PluginDescriptorRegistry`, `KioskSecurityService`, `OrgDirectoryService`, `DedicatedTenantDatasourceFactory`): nêu refactor/invalidation cụ thể nếu interleave two-tenant fail. |
| F-08 | Low | Sửa metadata input còn trỏ version tiền-reopen tại ADR-004 §Đầu vào, SOL 1.1, DES-UI 0.9. |

## 5. Output / kiểm chứng
- Mọi finding có dòng "đã sửa tại ⟨file:version:section⟩" trong DELIVERY 1.1; verification ID cập nhật; history đầy đủ, không xoá FAIL 1.0.
- `check-docs.mjs` 0 error trên file đã sửa; version metadata khớp; không tuyên bố PASS/Design ready; không code/item/rule.
- Reviewer sẽ re-check bằng cách tăng `REV-S21-003` lên 1.1 (giữ FAIL 1.0 trong lịch sử).

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | PM giao Architect sửa 8 findings REV 1.0 (3 High) | REV-S21-003 1.0; chỉ thị 2026-12-14 |
