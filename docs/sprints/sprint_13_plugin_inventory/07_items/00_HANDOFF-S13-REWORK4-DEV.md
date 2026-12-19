# [HANDOFF-S13-REWORK4-DEV] Work order PM → `sdlc-developer`: Triển khai Rework 4 Sprint 13 (backend trước, web/UI sau)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK4-DEV / Sprint 13 — Rework 4 (2026-12-18) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer`**; người nhận Accepted/Returned: Pending |
| Ngày giao / người giao / người nhận | 2026-12-18 / `sdlc-pm` / `sdlc-developer` (bàn giao chờ PM/QA đối soát: `sdlc-pm`; QA kiểm chứng sau: `sdlc-qa`) |
| Item liên quan | [TASK-768](./TASK-768_dev_backend_rework4.md) (gói 1 — backend) · [TASK-769](./TASK-769_dev_web_ui_rework4.md) (gói 2 — web/UI) · [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) (QA, chờ cả hai) · [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (PM, chờ QA) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) · [TASK-766](./TASK-766_architect_rework4_ui_ux_and_api_db_design.md) / [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) (đã Done — Verified) |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-18 (nguyên văn tại [READ-S13-001](../00_READING_GUIDE.md) §10.1); gate DES `TASK-767` **Design Accepted (Owner-directed) — Ready for Dev**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay) |
| Input bắt buộc (đọc trước) | [READ-S13-001](../00_READING_GUIDE.md) **1.8 §10.8** · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 · [SOL-S13-002](../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-005](../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 |
| Quy tắc bắt buộc | [agent_developer.md](../../../../.agents/rules/agent_developer.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md) · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md) 0.2 |
| Baseline kỹ thuật | `develop` HEAD `4b4bdda6` + working tree tài liệu Rework 4 chưa commit (không có file code/config/migration bị sửa); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) 10/10 `tenant_modules` ACTIVE gồm `inventory`; DB `openerp` có sẵn `openerp_test`, `openerp_read`, `openerp_tenant_dedicated`; Flyway mới nhất `V12.12.0__tenant_modules_backfill.sql`; i18n 4 file hiện 358 key/file khớp parity |
| Dependency / thứ tự | Gate DES `TASK-767` **Done — Verified** → **gói 1 [TASK-768](./TASK-768_dev_backend_rework4.md) (backend) TRƯỚC** → bàn giao `In Review` + tạo `00_HANDOFF-S13-REWORK4-BE.md` → **gói 2 [TASK-769](./TASK-769_dev_web_ui_rework4.md) (web/UI)** → bàn giao `In Review` + tạo `00_HANDOFF-S13-REWORK4-WEB.md` → QA [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) (một `TR-S13-001` canonical bản mới) → PM [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (`UG-S13-INV-001` 2.0, `REV-S13-005`) |

> **Tính chất:** work order này thực thi **Design Accepted (Owner-directed)** — nguồn Chủ dự án 2026-12-18, **không phải** nghiệm thu khách hàng/reviewer độc lập (Pending). Thiết kế đạt gate là 7 tài liệu `SOL/ADR/DES-ARCH/DES-API/DES-DB/DES-UI/TRACE` ở version ghi trên. Dev không tự ký `Approved`/`QA Pass`/`Done`; phần máy móc/chưa chạy phải ghi rõ `Chưa kiểm chứng`/`Not Run`.

---

## 1. Mục tiêu và phạm vi

Triển khai Rework 4 theo **24 AC** `AC-S13-004-01..24` của [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1:
- **20 AC P0** (`AC-S13-004-01..14, 16..20, 24`) — phải triển khai đủ contract DB/API/UI/ARCH theo DES (không hứa hẹn ngoài DES; không hạ P0 thành Done).
- **4 AC P1** (`AC-S13-004-15, 21, 22, 23`) — chỉ **khung/dependency/fallback**, không Pass P0, không chiếm việc P0. Không tự viết engine notification/workflow/document-template/catalog; phần thuộc dependency Core/shared giữ mặc định an toàn và ghi rõ.

**Tuyệt đối không**:
- Không mở `FEAT-76`/`CONF-S13-003`/`TASK-676..678`/item `Blocked`/`Deferred`/`Open` khác (`TASK-666`, `TASK-671..675`, `TASK-679`, `TASK-680..687`, `BUG-377`, `BUG-384/385`, `BUG-688`, `REFACTOR-13`...) — giữ nguyên trạng thái, chỉ dùng fallback/ghi rõ dependency.
- Không sửa `src/backend/**` (chỉ đọc/chạy test), `src/frontend/**`, `src/frontend/shared/**`, Core, module khác, `.agents/**`, BA/CONF/design/guide/reading guide/TR/TP/REV/`docs/project_management/**` (PM sở hữu), `plugins/inventory/plugin.json`, `plugins/inventory/migrations/**`.
- Không tạo/sửa bất kỳ file **Flyway/migration** nào (`src/backend/src/main/resources/db/migration/**` giữ nguyên tới `V12.12.0`); không DDL runtime; không thêm entity (Entity Registry giữ 25).
- Không thêm dịch vụ/container/dependency nặng; không REST/gRPC/Kafka nội bộ; không `Map<String,Object>` cho payload nghiệp vụ; không `size=100` cứng/cắt im lặng; không H2/mock DB; không `.spec.ts`/thư viện UI-test mới; không sinh UUID client làm identity; không emoji/raw key.
- Không commit/push; không reset/xóa DB (`openerp`/`openerp_test`...), volume hay Redis; không restart/xóa `openerp-postgres-primary`/`openerp-redis`; không tự ký QA/khách hàng.

---

## 2. Gate DES đã đạt — quyết định PM phê chuẩn (điều kiện triển khai)

| # | Quyết định thiết kế | Mã | Nội dung PM phê chuẩn |
| :--- | :--- | :---: | :--- |
| 1 | Ma trận quyền 4 vai | **A** | **15 permission hiệu lực** (`ADR-S13-005` 0.2 D3, `DES-API` §3): `warehouse:read/manage`, `sku:read/manage`, `stock:read`, `reservation:manage`, `voucher:read/manage/post/approve`, `stocktake:manage`, `period:manage`, `cost:view`, `audit:read`, `config:manage`. `inventory:stock:write` (F-01) giữ khai báo legacy trong `plugin.json`/`ModuleRegistry`, **không enforce** ở bất kỳ endpoint/guard/UI/seed nào. F-02 giữ `config:manage`/`period:manage`/`reservation:manage` cho cả đọc (`GET /config`, `/period-locks`, `/reservations`). Không sửa Core/`ModuleRegistry`, không thêm permission/role. Core `/settings/roles` vẫn hiển thị 16 mã khai báo (ghi rõ, không sửa Core). |
| 2 | API delta additive | **A** | Chấp nhận toàn bộ additive `DES-API-S13-003` **0.3**: N1–N8 (`GET /workspace/overview`, `/workspace/branches`, `/scan`, `/transfers/{id}`, `/transfers/{id}/lines`, `/transfers/{id}/discrepancies`, `/warehouses/{id}/racks`, `PATCH /bins/{id}/default`), các sửa additive §2.2 và **A1–A8 §14**. Không đổi path/method/permission/status/field cũ; field mới optional `@JsonInclude(NON_NULL)`. Ngoại lệ có chủ đích duy nhất: `ConfigDto`/`ConfigUpdateRequest.near_expiry_days` từ `JsonNode` sang `Integer` (mặc định 7, 0..365) và `AuditLogDto.actor` đổi từ UUID sang tên hiển thị hoặc `null`. |
| 3 | Near-expiry / export / audit | **A** | `near_expiry_days` nối config (mặc định 7) vào lọc `near_expiry`; export `GET /reports/xnt/export` chỉ CSV, `pageThrough` trang 200, `totalItems > 20000` → 413 `INV_EXPORT_TOO_LARGE` params `max_rows`, CSV UTF-8 BOM cột `sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty`, nhận `branch_id`; audit writer dùng bảng `inventory_audit_logs` sẵn có theo `DES-API` §10 (không cột/bảng mới). |
| 4 | Không migration | **A** | `DES-DB-S13-003` 0.2 xác nhận **không có migration `V12.13.0`**; mọi dữ liệu dùng 25 bảng/cột/index/RLS/grant hiện có. **Dev không được tạo/sửa file Flyway**; thấy thiếu schema → dừng, báo PM/Architect, không tự thêm DDL. |
| 5 | Policy lưu Redis | **A** | Giữ Redis (`inventory:config:<tenantId>`) trong Rework 4; `PUT /config` validate + audit before/after trong PostgreSQL, Redis lỗi → 503 `INV_CROSS_PLUGIN_UNAVAILABLE` và không audit; **rủi ro backup Redis không nằm trong `pg_dump`** đã ghi rõ (SOL/ADR-007/DES-DB §5) — Dev ghi chú vào handoff, không tự chuyển DB. |
| 6 | Idempotency / định danh | **A** | Server-side identity: mọi ID do server sinh; bỏ hoàn toàn `newUuid()`/`crypto.randomUUID`/`idempotency_key`/UUID `base_uom_id` từ web; field `idempotency_key` legacy giữ trong DTO nhưng bị bỏ qua; chống lặp bằng state machine (409/422) + UI disable in-flight. |
| 7 | Error/success code & `ResponseKey` | **A** | 10 error code mới + 8 success code mới theo `DES-API` §6 (UPPER_SNAKE_CASE), `ResponseKey` + `Json` 1-1 mới theo §7/§14 (lưu ý `REVERSAL_OF_ID`/`TRACKING_MODE`/`SKU_CODE`/`SKU_NAME`/`UOM_CODE` đã tồn tại — không thêm trùng; thêm mới `PARENT_VOUCHER_ID`, `REVERSAL_VOUCHER_ID`, `BACKORDER_VOUCHER_ID`, `CURRENT_WAREHOUSE_CODE` cùng các key bảng §7); i18n 4 file parity; `errors[].field` theo quy ước `lines[<index>].<field>`/`lines[<line_id>].<field>`. |
| 8 | Chuyển kho & bin khóa | **A** | Read contract N4–N6; receive bắt buộc đủ `lines` + `reason_code` khi lệch; resolve chỉ `DISPOSED`, `COMPENSATED`, `CLEARED` + reason + SoD + trạng thái; `bin_id` additive; bin frozen bị chặn ở receive/pick/dispatch/receive transfer/tạo kiểm kê CYCLE (`bin_ids` → 409 `INV_BIN_FROZEN`) và `start()` bỏ balance bin frozen; `bin_mode != NONE` thiếu bin → `INV_BIN_REQUIRED`/bin default; giữ `ONE_STEP`/cùng kho 409 `INV_SAME_WAREHOUSE_ONE_STEP`. |
| 9 | Kiểm kê | **A** | `scope_type` validate `FULL`, `CYCLE`; `start()` lọc `bin_ids`/`category_ids`; blind `COUNTING` không trả `system_qty`/`variance_qty`; `counts` chỉ lưu dòng gửi (≥0, không ghi 0); `review` dùng `stocktake:manage`; `approve` dùng `voucher:approve` + SoD ≠ creator + `threshold_check` (`abs(variance) > 1` → 422 `INV_VARIANCE_THRESHOLD`) + kỳ khóa; audit `STOCKTAKE_SESSION` `CREATE`/`UPDATE` (start/review)/`POST`. |
| 10 | Dependency shared/Core/catalog/IAM | **A** | `TASK-671/672/673/674/675/683/684/685/686/687/688`, `BUG-377/384/385/688`, `REFACTOR-13`, `warehouse_ids`, policy DB/backup, XLSX/camera/Ionic/offline, notification/workflow P1 giữ **ngoài write scope Dev**, trạng thái item giữ nguyên; dùng fallback đã ghi trong `DES-ARCH` §7 / `DES-UI` §10.6 (`available=false`/null + i18n, fallback picker `checker_user_id` validate, `branchIds` scope, dừng ở mức plugin-owned); mọi đề xuất Core/shared ghi `[Đề xuất tách item]` + báo PM, không sửa file ngoài scope. |
| 11 | Test harness backend | **A (điều kiện)** | PM kiểm trực tiếp: `plugins/inventory/src/test/java/...` hiện chỉ có `InventoryContractTest.java` (3 test) + `src/test/resources/application.properties`; `pom.xml` đã có `quarkus-junit5` + `rest-assured` test scope và `inventory.export.max-rows` (mặc định 20000) ở `application.properties` backend. Dev **phải bổ sung test class/harness** trong `plugins/inventory/src/test/**` (config PG/Redis thật trong `src/test/resources/**`; dùng `openerp_test` hoặc DB test riêng, **không xóa/reset/ghi đè DB `openerp`**, cấm H2/mock DB) cho N1–N8/§2.2/A1–A8/quyền âm 403/SoD/kỳ khóa/scope/audit/export. Nếu cần test dependency thêm trong `plugins/inventory/pom.xml`, chỉ thêm khi thật cần và ghi rõ lý do. |
| 12 | Khối lượng web/UI | **A (điều kiện)** | Chấp nhận phạm vi ~14 route/3 màn mới + 20 component mới + i18n ~630–700 key/file (`DES-UI` 0.2); **bám checklist `DES-UI` §10 theo thứ tự** (Core FE/contract → shared-lite/screen → component → i18n/styles → build), ưu tiên đủ contract P0 trước. Nếu không kịp toàn bộ, **ghi rõ phần chưa làm** trong item/handoff (không Pass khống); PM không hạ P0 và QA sẽ đánh giá trung thực. |

---

## 3. Gói 1 — [TASK-768](./TASK-768_dev_backend_rework4.md) (Developer backend; thực thi trước)

**Mục tiêu:** triển khai delta backend module `inventory` đúng `DES-API-S13-003` 0.3, `DES-ARCH-S13-002` 0.2, `DES-DB-S13-003` 0.2, `ADR-S13-005..007` 0.2, `SOL-S13-002` 0.2; bổ sung test thật; giữ build/regression.

**Write scope (chỉ các đường dẫn này):**
- `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/**`
- `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/**`
- `plugins/inventory/src/test/resources/**` (harness/config test PG/Redis thật)
- `plugins/inventory/pom.xml` (chỉ khi thật cần test dependency/harness; ghi rõ lý do trong item/handoff)
- `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` (thêm key backend error/success, giữ parity)
- Cập nhật `07_items/TASK-768_dev_backend_rework4.md`; tạo `07_items/00_HANDOFF-S13-REWORK4-BE.md`

**Không sửa:** `src/backend/**` (chỉ đọc/chạy test), `src/frontend/**`, `plugins/inventory/web/**`, `plugins/inventory/plugin.json`, `plugins/inventory/migrations/**`, `src/backend/src/main/resources/db/migration/**` (**không migration mới**), module khác, Core, `.agents/**`, BA/CONF/design/guide/reading guide/TR/TP/REV, `docs/project_management/**` (PM sở hữu).

**Nội dung bắt buộc (đối chiếu `DES-API-S13-003` 0.3):**
- N1–N8 §2.3, sửa additive §2.2, DTO mới/bổ sung §4, đặc tả §5, error/success code §6, `ResponseKey`/`Json` §7, idempotency §8, phân trang/`pageThrough`/export §9, audit writer §10, test §12, additive A1–A8 §14 + đối soát 0.3 §14.3.
- Tuân thủ: DTO `record`/class định kiểu (cấm `Map<String,Object>`), `ResponseKey` + `Json` 1-1, `@RequirePermission`, tenant từ `TenantContext`/RLS fail-closed, 4 khuôn mẫu API, code `UPPER_SNAKE_CASE`, không H2/mock DB, không `.spec.ts`, không REST/gRPC/Kafka nội bộ, không import chéo module; audit trong cùng transaction; không sinh UUID client làm identity; không `size=100` cứng; không sửa `ModuleBoundaryArchitectureTest`/`InventoryContractTest` để nới lỏng (chỉ bổ sung test additive).

**Kiểm chứng bắt buộc (chạy thật, ghi lệnh + kết quả + log vào item/handoff; không tự nhận QA Pass):**
1. `mvn -f plugins/pom.xml -pl inventory -am -DskipTests package` — EXIT 0.
2. `mvn -f plugins/pom.xml -pl inventory test` với **PostgreSQL + Redis thật** — bổ sung test cho N1–N8/§2.2/A1–A8, quyền âm 403 (`stock:write` không mở quyền), SoD, kỳ khóa, tenant/kho scope, audit, export; dùng DB test thật (`openerp_test` hoặc tạo DB test riêng, **không xóa/ghi đè DB `openerp`**); cấu hình test trong `src/test/**`; cấm H2/in-memory mock DB.
3. `mvn -f src/backend/pom.xml -DskipTests package` và `mvn -f src/backend/pom.xml test` — các test kiến trúc Core hiện có (`ModuleBoundaryArchitectureTest`, `UnifiedSchemaRlsTest`, `InventoryOutboxPublisherIntegrationTest`...) phải Pass; nếu full suite không chạy được vì lý do môi trường, chạy các test liên quan và ghi rõ lý do.
4. Rebuild/restart **chỉ** `backend`: `docker compose build backend` + `docker compose up -d backend` (hoặc lệnh tương đương; **không** restart/xóa `openerp-postgres-primary`/`openerp-redis`/volume); chờ `http://localhost:8088/q/health/ready` = 200; kiểm cơ bản `GET /api/v1/inventory/workspace/overview` (401/200 theo token) nếu được; ghi md5 jar/source và log `.tmp/s13-rework4-be-*.log`.
5. `git status --short` xác nhận chỉ file trong write scope (chưa commit).

**Bàn giao:** cập nhật `TASK-768` **In Review** (không Done) + tạo `00_HANDOFF-S13-REWORK4-BE.md`: file đổi, quyết định/triển khai, lệnh + kết quả thật, md5/build, test counts, giới hạn/chưa làm, dependency cho web/QA, việc tiếp theo, không tự nhận QA Pass/Approved, không commit.

---

## 4. Gói 2 — [TASK-769](./TASK-769_dev_web_ui_rework4.md) (Developer web/UI; chỉ bắt đầu sau khi gói 1 bàn giao)

**Điều kiện bắt đầu:** gói 1 đã bàn giao `TASK-768` **In Review** + có `00_HANDOFF-S13-REWORK4-BE.md`; người nhận đọc BE handoff + `DES-UI-S13-002` 0.2 + `DES-API-S13-003` 0.3 (§14 A1–A8) + `DES-ARCH-S13-002` 0.2. Không chạy song song gói 1/gói 2 (i18n 4 file dùng chung).

**Mục tiêu:** triển khai toàn bộ UI/UX Rework 4 theo `DES-UI-S13-002` 0.2: 3 màn mới (`home`/`policy`/`audit`) + 14 route canonical (giữ 10 route cũ + alias), ~20 component mới (`.html` riêng, standalone, OnPush), sửa shell/data-view/list-screen/sku-picker/stepper/audit-drawer/screen-configs/state, core services mới (`inventory-permission.service`, `inventory-error.mapper`), i18n key mới 4 file parity (0 raw key, 0 emoji, giữ 358 key cũ), styles (mobile `390×844`, safe-area, drawer toàn màn, sticky), bỏ `newUuid()`/`idempotency_key`/filter chết (`direction`, `blind`)/`pageSize=100`, stable ID registry §8 + giữ canonical cũ, permission gating theo `InventoryPermissionService` (không hardcode role), route/drawer-driven state sống F5/Back/Forward trong phạm vi plugin (`BUG-688`), a11y.

**Write scope (chỉ các đường dẫn này):**
- `plugins/inventory/web/src/**`
- `plugins/inventory/web/src/i18n/{vi,en}.json`
- `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` (chỉ thêm key UI tương ứng để 4 file parity; **giữ key backend**)
- Cập nhật `07_items/TASK-769_dev_web_ui_rework4.md`; tạo `07_items/00_HANDOFF-S13-REWORK4-WEB.md`
- Có thể dùng `scripts/sync-inventory-i18n.mjs` (chỉ đọc/chạy, không sửa script)

**Không sửa:** `src/frontend/shared/**`, `src/frontend/web/**` ngoài plugin, `src/backend/**`, `plugins/inventory/src/main/java/**`, migration, BA/CONF/design/guide/reading guide/TR/docs/project_management.

**Nội dung bắt buộc:** bám checklist `DES-UI-S13-002` 0.2 §10 (10.1 Core FE/contract → 10.2 shared-lite/screens → 10.3 20 component → 10.4 i18n/styles/dọn nợ → 10.5 build/self-check), §8 stable ID, §9 QA hooks/seed, §11 additive A1–A8 đã được duyệt ở §14 DES-API; không thêm thư viện UI ngoài; không inline template; không `.spec.ts`; fallback `DES-UI` §10.6 khi dependency chưa có (ghi rõ `Blocked`/`Not Run`, không Pass khống).

**Kiểm chứng bắt buộc (chạy thật, ghi vào item/handoff; không tự nhận QA Pass):**
1. `node scripts/sync-inventory-i18n.mjs`; so sánh 4 file i18n khớp key 100% (lưu ý: script chỉ copy web→`src/frontend/web/public/i18n-inventory`; backend resource phải cập nhật song song; `InventoryContractTest` kiểm parity backend resource); `npm run i18n:check` + `npm run i18n:check:strict` (ghi kết quả thật; lưu ý baseline PM 2026-12-18: `i18n:check` báo `vi` 100% nhưng các locale khác của web/mobile thiếu 69 key có sẵn ngoài scope, `--strict` FAIL do phần ngoài scope — ghi rõ nếu không đổi; không sửa ngoài scope).
2. `npm run inventory:ui:build` EXIT 0; `npm run web:build` EXIT 0.
3. Static self-check: 0 `.spec.ts`; 0 inline template trong `.ts`; 0 emoji; 0 `console.error` mới do app; 0 `newUuid()`/`crypto.randomUUID`/`idempotency_key` trong plugin web; 0 hardcoded role names; ID canonical cũ còn + ID mới đúng registry (grep mẫu); không thay đổi shared/Core.
4. Rebuild/restart **chỉ** web: `docker compose build web` + `docker compose up -d web` (**không** restart/xóa postgres/redis; backend đã do gói 1 chạy; nếu backend cần rebuild vì i18n resource mới thì chỉ rebuild `backend` và chờ healthy); app `http://localhost:8080` load OK; smoke nhanh bằng browser/curl nếu được (`/apps/inventory` → `/home`), ghi kết quả; **không** chạy full QA evidence/chụp TR (thuộc QA).
5. `git status --short` xác nhận chỉ file trong scope (chưa commit).

**Bàn giao:** cập nhật `TASK-769` **In Review** (không Done) + tạo `00_HANDOFF-S13-REWORK4-WEB.md`: file đổi, số route/màn/component/key/ID, lệnh + kết quả thật, log `.tmp/s13-rework4-web-*.log`, giới hạn/chưa làm, ghi chú cho QA về seed/route/selector, không tự nhận QA Pass, không commit.

---

## 5. Ranh giới chung & xử lý sai lệch thiết kế

- **Không sửa** design/BA/CONF/TR/TP/guide/reading guide/`docs/project_management`/`.agents/**`; không commit/push; không reset/xóa DB/volume; không mở `FEAT-76`/item Blocked.
- **Phụ thuộc Core/shared nếu thiếu** → fallback như DES + ghi rõ, không vượt scope; không sửa shared/Core.
- **Phát hiện design thiếu/sai chặn code** → ghi blocker trong item/handoff + báo PM; **local patch tối thiểu được phép nếu additive, không phá contract**, ghi rõ trong item/handoff.
- **Sai lệch enum đã thấy khi PM kiểm code (2026-12-18):** enum Java thực tế là nguồn chuẩn: `InventoryBinMode` = `NONE|SIMPLE|FULL_TREE`; `InventoryWarehouseType` = `PHYSICAL|QUARANTINE|VIRTUAL_TRANSIT|CONSIGNMENT`; `InventoryLotQcStatus` = `PENDING|PASS|FAIL|BLOCKED|EXPIRED`; `InventoryTrackingMode` = `NONE|LOT_EXPIRY|SERIAL`; `InventoryAuditEvent` = `CREATE|UPDATE|STATUS_CHANGE|POST|REVERSE|PERIOD_CLOSE|PERIOD_UNLOCK|QC|RESERVE|RELEASE`; `InventoryDiscrepancyResolution` = `OPEN|DISPOSED|COMPENSATED|CLEARED`; `InventorySerialStatus` = `IN_STOCK|RESERVED|IN_TRANSIT|ISSUED|DISPOSED|RETURNED`; `InventoryVoucherType` có `TRANSFER_IN` (không tạo). Một số bảng nhãn i18n ở `DES-UI` §7 ghi giá trị chưa đúng enum thật (`ZONE_RACK_BIN`, `SCAN`, `VIRTUAL`, `TRANSIT`, `UNVERIFIED`, `PASSED`...): Dev map nhãn i18n theo **enum Java thật**, không bịa/enum mới; ghi rõ trong handoff nếu sửa key nhãn.
- **Ghi chú i18n/sync:** `scripts/sync-inventory-i18n.mjs` chỉ copy `plugins/inventory/web/src/i18n/{vi,en}.json` → `src/frontend/web/public/i18n-inventory/{vi,en}.json` (không ghi backend resource); `npm run i18n:check`/`--strict` kiểm `src/frontend/{web,mobile}/public/i18n` toàn cục (không kiểm trực tiếp 4 file plugin). Vì vậy phải tự đối chiếu 4 file plugin (số key/tập key) và chạy `InventoryContractTest`.
- **Ghi chú test DB:** DB `openerp` đang dùng cho runtime/QA; được dùng `openerp_test` hoặc DB test riêng (không đặt tên trùng `openerp`), tuyệt đối không truncate/reset `openerp` hay tenant `qa-s22-demo`; seed/cleanup trong DB test riêng.

---

## 6. Trạng thái người nhận & bước tiếp

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-developer` | — | Pending | Nhận gói 1 `TASK-768` trước; gói 2 `TASK-769` sau khi gói 1 bàn giao `In Review` |

- **Bước tiếp:** `sdlc-developer` nhận gói 1 `TASK-768`, đọc input §2/§3, triển khai đúng write scope, chạy kiểm chứng thật, bàn giao `In Review` + `00_HANDOFF-S13-REWORK4-BE.md`; sau đó nhận gói 2 `TASK-769`; bàn giao xong cả hai → PM giao QA `TASK-770` (một `TR-S13-001` canonical bản mới, Dual-Mode Desktop `1440×1000` + Mobile `390×844`, ảnh luồng end-to-end).
- **Pending/không tự ký:** nghiệm thu khách hàng/reviewer độc lập Pending; các `Q-R4-*` còn mở (`Q-R4-01/25`, `Q-R4-26/28/29/31/32/33`...) dùng fallback/mặc định đã ghi trong DES; dev không tự chốt thay Chủ dự án; QA ghi `Blocked`/`Not Run` nếu phần phụ thuộc chưa có.
- **Handoff files dự kiến:** `00_HANDOFF-S13-REWORK4-BE.md` (Dev lập khi bàn giao `TASK-768`), `00_HANDOFF-S13-REWORK4-WEB.md` (Dev lập khi bàn giao `TASK-769`); ID `HANDOFF-S13-REWORK4-BE`/`HANDOFF-S13-REWORK4-WEB` PM ghi nhận trong danh mục ID.

---

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-pm` | Lập work order PM → `sdlc-developer` sau gate DES `TASK-767` **Design Accepted (Owner-directed) — Ready for Dev**: input/version, 12 quyết định phê chuẩn (15 permission/F-01/F-02, additive API 0.3 + A1–A8, near-expiry/export/audit, không migration, policy Redis, idempotency, code/ResponseKey, transfer/bin frozen, stocktake, fallback dependency, test harness, khối lượng web), write scope + kiểm chứng 2 gói `TASK-768` (backend trước) / `TASK-769` (web sau), ranh giới chung, sai lệch enum/i18n đã kiểm, bước tiếp | Issued — Ready for `sdlc-developer` |
