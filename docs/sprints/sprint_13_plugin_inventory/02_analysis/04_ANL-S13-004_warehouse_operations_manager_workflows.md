# [ANL-S13-004] Luồng Làm Việc Vai Quản Lý Vận Hành Kho (Warehouse Operations Manager) — Rework 4 Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-004 / Phân tích luồng công việc theo vai (Bước 02) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 4 (2026-12-18), vai V3 — Quản lý vận hành kho |
| Trạng thái / phiên bản / cập nhật | Draft 0.1 — Ba nguồn, chờ `sdlc-pm` gate `TASK-765`; nghiệm thu khách hàng/reviewer độc lập Pending / 0.1 / 2026-12-18 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-765`); nguồn yêu cầu Chủ dự án 2026-12-18 (Owner-directed), không tự ký thay |
| Đầu vào | [READ-S13-001](../00_READING_GUIDE.md) 1.6 §10 · [HANDOFF-S13-REWORK4](../07_items/00_HANDOFF-S13-REWORK4.md) 0.1 · [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) 0.1 · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [ANL-S13-001](./01_ANL-S13-001_inventory_workflows.md) 0.6 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 · [CONF-S13-003](../04_confirmation/03_CONF-S13-003_inventory_cold_chain_shelf_life_2026-12-16.md) 1.0 (Blocked — không mở) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.7 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 · [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2 · [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md) 0.2 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · code đọc trực tiếp: `plugins/inventory/plugin.json`; `plugins/inventory/web/src/app/{inventory-plugin-shell.component.ts,core/*,screens/inventory-list-screen.component.ts,components/*}`; `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/{resource/*,service/*,api/InventoryErrorCode.java,dto/InventoryRequestDtos.java}` |
| Đọc trước / đọc tiếp | Đọc trước: HANDOFF-S13-REWORK4, READ-S13-001 §10, RAW-S13-002, BENCH-S13-002, ANL-S13-001. Đọc tiếp (qua PM, không giao thẳng): `ANL-S13-005` (V4), `ANL-S13-006` (hành trình liên vai/UX/gap), `CONF-S13-004` → PM gate `TASK-765` → Architect `TASK-766`. |
| Quy tắc áp dụng | [AGENTS.md](../../../../AGENTS.md) · [agent_ba.md](../../../../.agents/rules/agent_ba.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) |

> **Phân biệt nguồn:** **Đã kiểm chứng** = đọc trực tiếp code/tài liệu và ghi `file:line` hoặc ID nguồn; **Chưa kiểm chứng** = BA chưa chạy runtime/DB/browser, chưa seed role/user, chưa gọi API thật trong phiên này; **Đề xuất** = diễn giải/giả định/ưu tiên của BA, chưa phải quyết định của Chủ dự án hay `CONF-S13-004`. Tài liệu này **không** đổi trạng thái item, **không** mở `FEAT-76`/Blocked, **không** tự ký approval.

---

## 1. Mục tiêu, phạm vi và quy ước

### 1.1. Mục tiêu
Đặc tả luồng làm việc thực tế của vai **Quản lý vận hành kho (V3 — Warehouse Operations Manager)** cho Sprint 13 Rework 4: nhịp làm việc, quyền/SoD, điều hướng/landing, luồng end-to-end chính & ngoại lệ, trạng thái, KPI/cảnh báo, yêu cầu Desktop/Mobile, đau điểm UX/UI hiện tại và AC đề xuất chuyển `CONF-S13-004`.

### 1.2. Trong phạm vi / ngoài phạm vi
- **Trong phạm vi:** persona/JTBD, trách nhiệm & ma trận quyền (16 permission hiện có + đề xuất), điều hướng/landing/task inbox, nhịp ngày/tuần/tháng & chuyển giao ca, 9 luồng chính + 2 luồng ngoại lệ `FL-R4-V3-xx`, bảng trạng thái, KPI/cảnh báo, yêu cầu Desktop `1440×1000` & Mobile `390×844`, pain point đối chiếu code hiện tại, AC đề xuất (`AC-S13-004-V3-xx`), giả định và câu hỏi mở.
- **Ngoài phạm vi:** code/HTML/CSS, thiết kế DB/API chi tiết (Architect), viết TR/test report (QA), sửa user guide/TEMPLATE/reading guide/item; không đổi scope/AC lịch sử `CONF-S13-001` 1.0 / `CONF-S13-002` 2.0 / `CONF-S13-003` 1.0; không mở `FEAT-76` hay item `Blocked`.
- **Workflow engine/notification:** nếu phụ thuộc module khác (`workflow`, `in-app-notification`) → ghi rõ **P1/dependency**, không tự viết engine; không thêm dịch vụ nặng; giữ Modular Monolith SME theo [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0.

### 1.3. Quy ước mã và mức ưu tiên
- `V1` Quản trị hệ thống · `V2` Quản trị kho · `V3` Quản lý vận hành kho · `V4` Nhân sự vận hành kho (work order).
- Mã nội bộ tài liệu này: `US-R4-V3-xx`, `FL-R4-V3-xx` (kèm `EX`), `BR-R4-V3-xx`, `UXP-R4-V3-xx`, `A-R4-V3-xx`, `Q-R4-V3-xx`, `AC-S13-004-V3-xx` (mã đề xuất, `CONF-S13-004` chốt/đánh lại). Tham chiếu dùng nguyên mã: `D-R4-xx`, `A-R4-xx`, `Q-R4-xx`, `GAP-R4-xx`, `BL-R4-xx` từ [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) / [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md).
- Mức: **`[Hiện có]`** đã có trong code đã đọc; **`[Hiện có một phần]`** có backend hoặc UI nhưng chưa đủ luồng; **`[Cần bổ sung: P0]`** khả thi trong một đợt Rework 4 trên monolith (nối UI↔API hiện có, sửa quyền/hiển thị, bổ sung màn trong module); **`[Cần bổ sung: P1]`** phụ thuộc module/Core hoặc cần thiết kế delta lớn; **`[Cần bổ sung: P2]`** để sau.
- Quy ước đọc AC: **Given/When/Then** đo được; **Mode** Desktop + Mobile (N/A có lý do); **Truy vết** tới luồng/BR/nguồn.

### 1.4. Đối soát nguồn & mâu thuẫn đã thấy (không tự sửa)
- **Mã `GAP-R4-xx` trùng dải nhưng khác nội dung** giữa [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) §3.4 (ví dụ `GAP-R4-01` = không lập được phiếu trên UI) và [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) §5.2 (ví dụ `GAP-R4-01` = chưa có landing theo vai). Tài liệu này trích kèm tên file khi dẫn gap; đề nghị `ANL-S13-006`/PM thống nhất một bảng gap trước `CONF-S13-004`.
- **Baseline tenant khác nhau:** [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2/`TR-S13-001` 4.7 dùng `openerp_qa_s13`/tenant `42b58388-17a7-4258-8f57-e36d98477c09`; READ-S13-001 §10/HANDOFF dùng tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`). QA/PM xác nhận môi trường Rework 4; BA không chạy DB.
- **`plugin.json` còn manifest schema 2.2** (`TENANT_PLUGIN`, entry `/plugins-runtime/inventory/main.js`, `database`, `cross_plugin_reads`) là lịch sử; runtime monolith `/modules/inventory/main.js`, schema `public` + `tenant_id` + RLS, API `/api/v1/inventory/**`, module `inventory` in-process (ADR-S22-001; DEV-GUIDE 0.2 §1). Không dùng manifest cũ làm ràng buộc thiết kế mới.
- **Xung đột trạng thái item đã ghi nhận trong RAW/HANDOFF** (`TASK-665` To Do vs TR/REV Done; `plugin.json` 16 permission vs tài liệu cũ nói khác; `DES-UI` 0.7/`TR` 4.7 là hiện hành lịch sử) — giữ nguyên, không tự sửa.

---

## 2. Persona & JTBD

### 2.1. Hồ sơ vai V3
| Đặc điểm | Mô tả (dựa trên yêu cầu Chủ dự án 2026-12-18; kỳ vọng thực tế SME Việt Nam) |
| :--- | :--- |
| Vai trò | Quản lý vận hành kho: điều phối nhập/xuất/chuyển/kiểm kê trong ca, giám sát việc tồn đọng, xử lý ngoại lệ/lệch/thiếu/thừa, kiểm soát kỳ & báo cáo, bàn giao ca |
| Nơi làm việc | Văn phòng kho/khu điều phối; đi hiện trường khi kiểm kê hoặc sự cố; phụ trách một hoặc nhiều kho/chi nhánh theo phân quyền |
| Tần suất | Liên tục trong ca (đầu/giữa/cuối ca); hằng ngày (tồn đọng, duyệt, lệch); hằng tuần (tồn thấp/cận hạn, kiểm kê cuốn chiếu, chuyển kho); hằng tháng (khóa kỳ, XNT/Aging, đối soát) |
| Thiết bị | Desktop `1440×1000` là chính; Mobile `390×844` cho tra cứu/duyệt nhanh/xác nhận ngoại lệ tại hiện trường (phạm vi mobile cụ thể chờ xác nhận `Q-R4-09`/`Q-R4-V3-08`) |
| Áp lực thời gian | Hàng chờ nhận/QC/xuất trong ngày; chuyến in-transit không được treo; chốt kỳ đúng hạn; quyết định lệch/thiếu cần nhanh nhưng không được phá SoD hoặc ghi sổ sai |
| Rủi ro khi làm sai | Ghi sổ sai/âm tồn, duyệt khống/tự duyệt, thất thoát hàng lệch/QC fail không xử lý, khóa/mở kỳ không kiểm soát, mất truy vết kiểm toán |

### 2.2. JTBD / User Stories (`US-R4-V3-xx`)
| Mã | As a…, I want…, so that… | Ưu tiên |
| :--- | :--- | :---: |
| `US-R4-V3-01` | Là Quản lý vận hành kho, tôi muốn thấy ngay việc tồn đọng và bất thường trong phạm vi kho khi vào ca, để phân công và ưu tiên đúng việc trong ngày. | P0 |
| `US-R4-V3-02` | … tôi muốn duyệt/từ chối phiếu ngoại lệ (kiểm kê, xuất hủy, đầu kỳ, lệch chuyển kho, mở kỳ) kèm lý do và xem chứng từ sinh ra, để kiểm soát hợp lệ mà không tự duyệt phiếu mình lập. | P0 (kiểm kê/đảo/lệch/mở kỳ) / P1 (workflow phiếu) |
| `US-R4-V3-03` | … tôi muốn xử lý khép kín nhập thiếu/backorder, QC fail/cách ly, thiếu hàng xuất và chênh lệch chuyển kho, để tồn kho và sổ cái không treo hoặc sai lệch. | P0 (hiển thị/điều phối/lệch) / P1 (QC action) |
| `US-R4-V3-04` | … tôi muốn đảo chứng từ sai trong kỳ mở và khóa/mở kỳ có người duyệt khác, để dữ liệu đúng mà vẫn giữ sổ cái bất biến và lịch sử kiểm toán. | P0 |
| `US-R4-V3-05` | … tôi muốn theo dõi tồn 5 chỉ số, tồn thấp/cận hạn/in-transit, xem thẻ kho – XNT – Aging và xuất file thật theo bộ lọc, để điều hành và đối soát. | P0 (báo cáo/export) / P1 (KPI/cảnh báo) |
| `US-R4-V3-06` | … tôi muốn xem lệnh giữ hàng theo kho/trạng thái và giải phóng/hủy giữ hàng khi không dùng, để tồn khả dụng đúng và không giữ chỗ vô ích. | P1 |
| `US-R4-V3-07` | … tôi muốn xem lịch sử duyệt, thay đổi trước/sau và chuỗi truy vết của phiếu/tồn, để giải trình khi có sự cố hoặc kiểm toán. | P0 |
| `US-R4-V3-08` | … tôi muốn mọi màn hình thao tác được trên Desktop và Mobile với trạng thái tải/trống/lỗi/thành công rõ ràng, không lỗi ngầm, để làm việc tin cậy khi áp lực thời gian. | P0 |

---

## 3. Trách nhiệm, quyền hạn & ma trận quyền

### 3.1. Trách nhiệm chính và giới hạn lời (mặc định, chờ Chủ dự án chốt `Q-R4-01`/`Q-R4-03`)
- **Chịu trách nhiệm:** điều phối & ưu tiên công việc theo ca/kho; phê duyệt theo thẩm quyền và SoD; xử lý ngoại lệ (nhập thiếu/QC fail/lệch chuyển kho/thiếu hàng); đảo chứng từ sai & yêu cầu mở kỳ có checker; khóa kỳ, giám sát kỳ; theo dõi KPI/báo cáo; chuyển giao ca; leo thang sự cố.
- **Không làm mặc định:** lập/sửa chứng từ thay V4 (`inventory:voucher:manage` là việc của nhân sự vận hành); quản trị master kho/SKU (`warehouse:manage`/`sku:manage` — V2); cấu hình chính sách (`config:manage` — V1/V2); tự duyệt phiếu mình lập; sửa/xóa chứng từ đã `POSTED` hay ledger; tự ký approval thay khách hàng.

### 3.2. Ma trận 16 permission hiện có (`plugins/inventory/plugin.json:79-96`) đối với V3
| # | Permission | Nơi API yêu cầu (đã đọc) | V3 | Ghi chú |
| :-- | :--- | :--- | :---: | :--- |
| 1 | `inventory:warehouse:read` | `GET /warehouses`, `/warehouses/{id}`, `/bins`, `/zones` (`InventoryMasterDataResource.java:47,62,97,111`) | Có | Đọc phạm vi kho/vị trí cho picker & lọc |
| 2 | `inventory:warehouse:manage` | POST/PUT/PATCH warehouse/zone/rack/bin/freeze (`:70,79,87,119,130,139,148`) | Không | Vai V2; V3 chỉ đọc |
| 3 | `inventory:sku:read` | `GET /skus`, `/{id}`, `/skus/{id}/uoms`, `/lots`, `/serials` (`:157,171,205,222,242`) | Có | Đọc SKU, tracking, min/max/safety, lô/serial |
| 4 | `inventory:sku:manage` | POST/PUT/PATCH SKU, UoM, `lots/{id}/qc-hold` (`:179,188,196,213,234`) | Không | V2; riêng `qc-hold` cần bàn giao vai (xem FL-04) |
| 5 | `inventory:stock:read` | GET stock-balances, available, stock-card, xnt, export, aging (`InventoryStockResource.java:32,48,58,74,91,106`) | Có | Nền dữ liệu tồn & báo cáo |
| 6 | `inventory:stock:write` | Khai báo trong `plugin.json:85` nhưng **không thấy** `@RequirePermission("inventory:stock:write")` trên resource nào (grep resource) | Không rõ | Đề nghị Architect/PM rà soát; không tự dùng |
| 7 | `inventory:reservation:manage` | GET/POST reservations, release, cancel (`InventoryReservationResource.java:37,51,58,67,76`) | Có (P1 UI) | Cần để xem/giải phóng giữ hàng; UI chưa có màn |
| 8 | `inventory:voucher:read` | GET receipts/issues/transfers/stocktakes (`InventoryReceiptResource.java:37,54,62`, `InventoryIssueResource.java:36,50,58,74`, `InventoryTransferResource.java:38`, `InventoryStocktakeResource.java:36,104`) | Có | Đọc danh sách & chi tiết chứng từ |
| 9 | `inventory:voucher:manage` | POST receipts/create, submit, issues/create, transfers/create (`ReceiptResource:69,78`; `IssueResource:65`; `TransferResource:50`) | Không mặc định | Việc lập phiếu của V4; nếu V3 kiêm nhiệm theo `Q-R4-03` |
| 10 | `inventory:voucher:post` | POST receipts/receive, qc; issues/pick, post; transfers/dispatch, receive (`ReceiptResource:86,94`; `IssueResource:84,92`; `TransferResource:59,68`) | Có điều kiện | Cần nếu V3 được thay mặt ghi sổ; vẫn chịu SoD (DISPOSAL_OUT/OPENING_BALANCE) |
| 11 | `inventory:voucher:approve` | `POST /stocktakes/{id}/approve`, `POST /vouchers/{id}/reverse`, `POST /transfers/{id}/resolve-discrepancy`, `POST /period-locks/{id}/unlock` (`StocktakeResource:94`; `GovernanceResource:43`; `TransferResource:77`; `GovernanceResource:73`) | Có | Quyền duyệt lõi của V3 hiện có |
| 12 | `inventory:stocktake:manage` | GET/POST stocktakes, start, lines, counts, review (`StocktakeResource:48,57,65,78,86`) | Có | Lập/điều phối kiểm kê; hiện cũng bắt buộc để đọc dòng |
| 13 | `inventory:period:manage` | GET/POST period-locks, unlock (`GovernanceResource:52,64,73`) | Có | Khóa/mở kỳ; unlock cần checker ≠ maker/actor |
| 14 | `inventory:cost:view` | Ẩn/hiện `unit_cost`/`stock_value` (`InventoryPermissionGuard.java:56-58`; `ReportService.balances`) | Theo chính sách | Chờ `Q-R4-05`/`Q-R4-V3-07` |
| 15 | `inventory:audit:read` | GET `/audit`, `/audit/{entityType}/{entityId}` (`GovernanceResource:82,96`) | Có | Lịch sử duyệt/truy vết |
| 16 | `inventory:config:manage` | GET/PUT `/config`, `/plugin-manifest` (`GovernanceResource:110,118,139`) | Không | V1/V2; V3 chưa đọc được chính sách đang áp dụng |

### 3.3. Đề xuất bổ sung (mã **Đề xuất**, chưa tồn tại trong repo — cần PM/Chủ dự án chốt)
- **`[Đề xuất]` Role IAM riêng cho V3** (tên do PM cấp, ví dụ `INV_WAREHOUSE_OPS_MANAGER`) với tập tối thiểu: `warehouse:read`, `sku:read`, `stock:read`, `voucher:read`, `voucher:approve`, `stocktake:manage`, `period:manage`, `audit:read`, `reservation:manage`; thêm `voucher:post` nếu `Q-R4-03` cho phép thay mặt ghi sổ; thêm `cost:view` nếu `Q-R4-V3-07` duyệt. Không cấp `warehouse:manage`, `sku:manage`, `config:manage`.
- **`[Đề xuất]` `inventory:config:read`** (chỉ đọc chính sách kho cho V3) hoặc mục "Chính sách đang áp dụng" read-only trên landing; hiện `GET /config` yêu cầu `config:manage` nên V3 không xem được ngưỡng/cho phép âm tồn/require_qc.
- **`[Đề xuất]` quyền xem hộp thư duyệt** nếu triển khai workflow P1 (dùng permission của module `workflow` nếu có; không bịa mã đã có).
- **`[Đề xuất]` `inventory:stocktake:approve`** tách khỏi `voucher:approve` chỉ khi Architect/PM thấy cần; trước mắt giữ `voucher:approve` để không phá contract hiện có.

### 3.4. Điểm bất kiêm nhiệm (SoD) đã đọc trong code
| Hành động | Quy tắc chặn | Bằng chứng |
| :--- | :--- | :--- |
| Duyệt kiểm kê | `actor ≠ session.createdBy`; trùng → 403 `SOD_VIOLATION` | `StocktakeService.java:215`; `SodGuard.java:11-15` |
| Đảo chứng từ | `actor ≠ voucher.createdBy`; trùng → 403 `SOD_VIOLATION` | `ReversalService.java:67` |
| Giải quyết chênh lệch chuyển kho | `actor ≠ voucher.createdBy` | `TransferService.java:235` |
| Mở khóa kỳ | `reason` bắt buộc; `checker_user_id` hợp lệ; `checker ≠ closedBy` và `checker ≠ actor`; sai → 400/403 | `ReversalService.java:171-210` (BUG-355 đã sửa) |
| Ghi sổ xuất hủy / đầu kỳ | `actor ≠ createdBy` khi `DISPOSAL_OUT`/`OPENING_BALANCE` | `IssueService.java:294-298` |
| QC | Chưa có SoD: `inspectorId` do client gửi (`InventoryRequestDtos.java:78-79`; `ReceiptService.java:272-323`) | **Đề xuất** lấy inspector từ actor/SoD & ghi audit; xác nhận trong `CONF-S13-004` |
| Giới hạn | `SodGuard` chỉ chặn khi `makerId == checkerId` và cả hai không null; luồng mới phải tự bảo đảm maker lấy từ DB, không từ client | `SodGuard.java:11-15` |

### 3.5. Phạm vi dữ liệu (tenant / chi nhánh / kho)
- **Tenant:** `InventoryPermissionGuard.tenantId()` lấy từ `TenantContext` đã xác thực (`InventoryPermissionGuard.java:36-42`); mọi truy vấn lọc `tenant_id` + RLS fail-closed (ADR-S22-001; DEV-GUIDE 0.2 §3); không nhận tenant từ client.
- **Chi nhánh/kho:** `requireWarehouse` (`InventoryPermissionGuard.java:61-80`) kiểm kho cùng tenant; nếu `tenantContext.branchIds()` không rỗng thì kho phải thuộc chi nhánh được giao, nếu null/rỗng thì **cho qua** (fail-open nhánh khi chưa có scope). `warehouse_ids` đầy đủ chưa có (DEV-GUIDE §5; `TR-S13-001` 4.7 Not Run).
- **Phát hiện (Đã kiểm chứng) — scope đọc chưa nhất quán:** các endpoint đọc danh sách/báo cáo nhận `warehouse_id` nhưng không gọi `requireWarehouse` (ví dụ `InventoryReceiptResource.java:36-50`, `InventoryStockResource.java:30-44,72-86`; `InventoryStocktakeResource.java:35-45`), trong khi mutation gọi (`ReceiptService.create` → `guard.requireWarehouse`). Riêng `GET /stock-balances/available` có gọi (`ReportService.java:160`). Hệ quả: V3 đa kho cần phạm vi nhất quán trên cả đọc & ghi → đề xuất AC/Architect chốt cơ chế scope (không tự sửa).
- **Phạm vi đề xuất cho V3:** tất cả kho thuộc chi nhánh/danh sách kho được giao; chọn kho ngoài phạm vi → 403 `INV_WAREHOUSE_FORBIDDEN` (i18n); picker/lọc chỉ hiển thị kho trong phạm vi; báo cáo/tồn không trả kho ngoài phạm vi.

---

## 4. Điều hướng, màn hình & landing mong đợi

### 4.1. Nhóm chức năng/menu đề xuất (mức yêu cầu, chưa phải thiết kế UI)
1. **Tổng quan vận hành (landing V3):** việc cần làm, KPI, ngoại lệ, tiến độ, tóm tắt ca.
2. **Nhập kho:** phiếu nhập (chờ nhận/QC/partial/backorder), QC & cách ly lô, danh sách giữ hàng (`reservation`).
3. **Xuất kho:** phiếu xuất (chờ pick/sẵn sàng giao/ghi sổ), giữ hàng, gợi ý FEFO/FIFO/SERIAL.
4. **Chuyển kho:** phiếu chuyển, hàng đang đi đường (`IN_TRANSIT`), lệch & xử lý lệch.
5. **Kiểm kê:** đợt kiểm kê mở, bảng chênh lệch, đếm lại, duyệt & chứng từ bù trừ.
6. **Tồn kho & báo cáo:** tồn 5 chỉ số, thẻ kho, XNT, Aging, KPI, xuất file.
7. **Kiểm soát & truy vết:** khóa/mở kỳ, đảo chứng từ, lịch sử duyệt & truy vết.
8. **Danh mục (đọc):** kho/vị trí, SKU (min/max/safety), lô/serial.

Điều hướng giữ hai cấp: menu Core → tab strip plugin (`inventory-plugin-shell.component.ts:29-40,73-84`); mọi tab/lọc/phân trang/drawer/bước lên URL (không modal); màn mới phải có tab/menu entry và quyền tương ứng, ẩn nếu thiếu quyền.

### 4.2. Landing mong đợi — thấy ngay khi đăng nhập (Desktop & Mobile)
| Khối | Nội dung tối thiểu | Nguồn dữ liệu (đã đọc) | Ưu tiên |
| :--- | :--- | :--- | :---: |
| Đầu trang | Tiêu đề ngắn + picker phạm vi (kho/chi nhánh) + ngày/ca; icon `info` + tooltip thay banner dài | `GET /warehouses`; ngày/ca đề xuất | P0 |
| KPI cards | Chờ nhận; chờ QC/partial; chờ pick/xuất; chuyến in-transit; kiểm kê mở; chờ duyệt; tồn dưới Min; cận hạn. Click card → danh sách đã lọc tương ứng | `receipts/issues/transfers/stocktakes` (status); `stock-balances?below_min=true&near_expiry=true`; `reservations?status=ACTIVE` | P0 (số đếm thật từ API hiện có) |
| Task inbox | Nhóm việc theo trạng thái/ưu tiên, thời gian chờ, link mở drawer/danh sách; lọc theo kho/trạng thái (URL) | Các list API + `created_at/posting_at` | P0 (hiển thị & điều hướng) / P1 (SLA, phân công) |
| Exceptions | Lệch chuyển kho; nhập thiếu/backorder; QC fail; chờ duyệt quá hạn; giữ hàng quá hạn; kỳ khóa chặn | `transfers?status=RECEIVED_WITH_DISCREPANCY`; `receipts?status=IN_QC/PARTIAL_POSTED`; `lots?qc_status=FAIL`; `reservations`; `period-locks` | P0 (hiển thị) / P1 (cảnh báo) |
| Tiến độ | Số phiếu theo trạng thái trong ca/ngày; việc đang thực hiện | Các list API theo `status` | P0 |
| Tóm tắt ca | Việc đã xử lý/tồn lại + ghi chú bàn giao ca (lưu vết cần entity/migration hoặc audit — Architect quyết) | Tổng hợp dữ liệu + ghi chú | P0 (tóm tắt đọc) / P1 (lưu vết ca) |
| Quick actions | Mở nhanh các nhóm, tạo đợt kiểm kê, xuất XNT, mở khóa kỳ (đúng quyền) | API hiện có | P0 |

### 4.3. Đối chiếu 10 màn hiện tại (`inventory-screen-configs.ts:126-397`) với nhu cầu V3
| Màn hiện tại | V3 dùng thế nào | Khoảng trống chính (đã đọc) | Ưu tiên |
| :--- | :--- | :--- | :---: |
| `warehouses` | Đọc phạm vi kho/vị trí cho picker | Không cần thao tác V2; đủ đọc | — |
| `skus` | Đọc SKU, tracking, min/max/safety | Bảng không có cột `min_qty/safety_stock` (`:155-162`); form chưa thu thập (`TASK-674`, AC-33) | P0 hiển thị / P1 form |
| `stock` | Màn chính: stat cards, 5 chỉ số, lọc `below_min`/`near_expiry`, tab view, context `view_card` | `warehouse_id` text (`:193`); `view` bị backend bỏ qua (`ReportService.java:87-156`); cận hạn cứng 7 ngày (`ReportService.java:141-147`); thiếu KPI/alerts | P0 |
| `receipts` | Xem chờ nhận/QC/partial; drawer stepper; Nhận/Nhập bù | `actions: []` (`:232`); không tạo/submit/QC; không lô/HSD/serial/bin; không liên kết backorder; step 3 sơ sài | P0 |
| `issues` | Xem chờ pick/ready; strategy; gợi ý; pick/post | `actions: []` (`:260`); không tạo; gợi ý thiếu bin/HSD; pick không gửi lot/serial/bin; lỗi thiếu hàng chỉ toast | P0 |
| `transfers` | Direction/status; band from→to; dispatch/receive | `actions: []` (`:287`); không load lines (resource chưa có endpoint lines); gửi `lines: []`; không nhập nhận thiếu/hư; không xử lý lệch | P0 |
| `stocktakes` | Xem phiên, blind, đếm, review, approve | `actions: []` (`:310`); không tạo đợt; không bảng lệch/chứng từ; review gating sai; không gửi `threshold_check` | P0 |
| `stock-card` | Tra cứu thẻ kho | `sku_id`/`warehouse_id`/`from`/`to` là text (`:329-334`) | P0 picker/date |
| `reports` | XNT/Aging + export | Export giả (`ts:629-632`); filter text; thiếu KPI/tồn thấp/cận hạn; XNT bắt buộc from/to | P0 |
| `period-locks` | Danh sách kỳ; khóa/mở khóa | Unlock lý do + `checker_user_id` text UUID; `unlock_approver_name` null; không lọc | P0 |

**Màn thiếu so với nhu cầu V3:** landing/task inbox, duyệt/từ chối chứng từ (workflow), reservations, QC/lô cách ly, xử lý chênh lệch chuyển kho, cấu hình chính sách (V2/V1), KPI dashboard, trung tâm audit (hiện chỉ drawer).

### 4.4. Trải nghiệm mục tiêu (mức yêu cầu)
- **Task-first:** từ việc cần làm → mở đúng phiếu → hành động duyệt/xử lý ngay; không bắt người dùng tự đoán tab rồi tự lọc.
- **Trạng thái đầy đủ:** loading skeleton, empty state có hướng dẫn tiếp theo, error i18n (ưu tiên lỗi theo trường từ `errors[]`), success toast; xác nhận trước duyệt/ghi sổ/đảo/mở kỳ.
- **Route-driven:** `?drawer=`, `?id=`, `?step=`, `?warehouse=`, `?status=`, `?page=`, `?size=`, `?sort=`, `?view=` đồng bộ hai chiều; F5/Back/Forward khôi phục (`BUG-688` đang mở); không giữ tab/filter/page/drawer thuần `signal()` cục bộ.
- **Hiển thị an toàn:** không UUID thô (kho/SKU/người duyệt/lô/serial hiển thị mã–tên/mã lô), ngày `dd/MM/yyyy HH:mm`, enum qua i18n vi/en, Zero-Emoji, stable ID, touch `>= 40px`, safe-area.

---

## 5. Nhịp công việc thực tế

### 5.1. Ngày / tuần / tháng
| Nhịp | Việc V3 làm | Luồng |
| :--- | :--- | :--- |
| Đầu ca | Xem tồn đọng, bất thường, chuyến đang đi; phân công V4; nhận/giao ca | FL-01 |
| Trong ca | Duyệt kiểm kê; xử lý lệch chuyển kho, nhập thiếu/QC, thiếu hàng xuất; đảo phiếu khi phát hiện sai; mở khóa kỳ khi cần | FL-02..08 |
| Cuối ca | Tổng kết việc đã xử lý/tồn lại; ghi chú bàn giao ca sau | FL-01 |
| Hằng ngày | Rà soát tồn dưới Min/cận hạn, in-transit, phiếu chờ duyệt/QC | FL-05, FL-09 |
| Hằng tuần | Rà soát Aging/giữ hàng; kiểm kê cuốn chiếu; xuất báo cáo | FL-02, FL-06, FL-09 |
| Hằng tháng | Khóa kỳ; báo cáo XNT/Aging; đối soát; mở khóa nếu có sai sót | FL-07, FL-08, FL-09 |

### 5.2. Đầu ca / giữa ca / cuối ca
- **Đầu ca:** kiểm tra phạm vi kho; đọc việc chờ từ ca trước; xác nhận việc ưu tiên; phân công cho V4; ghi nhận nhận ca.
- **Giữa ca:** theo dõi tiến độ; quyết định ngoại lệ; leo thang khi vượt ngưỡng; không tự ghi sổ thay V4 nếu chưa được giao quyền/SoD.
- **Cuối ca:** chốt danh sách đã xử lý/tồn đọng; ghi chú sự cố; bàn giao ca sau; việc chưa xong vẫn giữ nguyên trạng thái chứng từ (không tự động chốt).

### 5.3. Điểm bàn giao liên vai (để `ANL-S13-006` tổng hợp `CJ-R4-xx`)
| Điểm bàn giao | Từ → Đến | Dữ liệu/trạng thái | Luồng |
| :--- | :--- | :--- | :--- |
| Phân công & báo cáo ca | V3 ↔ V4 | Việc chờ nhận/QC/xuất/chuyển/kiểm kê; ghi chú ca | FL-01 |
| Phiếu chờ duyệt | V4 (lập) → V3/Checker | Chứng từ chờ duyệt kèm lý do | FL-02, FL-03 |
| Nhập thiếu/backorder/QC fail | V4 → V3 quyết định | Receipt `PARTIAL_POSTED`/`IN_QC`, lô `FAIL` | FL-04 |
| Lệch chuyển kho | Kho đích (V4) → V3 xử lý | `RECEIVED_WITH_DISCREPANCY`, `TransferDiscrepancy OPEN` | FL-05 |
| Thiếu hàng xuất / giữ hàng | V4 → V3 điều phối | `available`, reservation `ACTIVE`/quá hạn | FL-06 |
| Sai sót đã ghi sổ | V3/V4/Kế toán phát hiện → V3 đảo (≠ maker) | Voucher `POSTED` → `REVERSED` + phiếu đảo | FL-07 |
| Khóa/mở kỳ | V3 (khóa) → Checker khác (mở) | `PeriodLock` ACTIVE → UNLOCKED | FL-08 |
| Cảnh báo tồn/cận hạn/treo | Hệ thống → V3/V2 | Outbox `LOW_STOCK`, `LOT_NEAR_EXPIRY`, `TRANSIT_STALE` | FL-09, EX1 |

### 5.4. Luồng bất thường / leo thang
- Lệch/thiếu/hư chuyển kho treo quá ngưỡng → xử lý lệch hoặc leo thang (P1 notification/SLA).
- Nhập thiếu nhiều đợt/backorder treo → rà soát, tiếp tục chờ hoặc đóng không nhận (cần API nếu chưa có).
- QC fail/hàng hỏng/hết hạn → cách ly (`qc-hold`), xúc tiến trả NCC/xuất hủy (phụ thuộc quy trình V2/V3; `DISPOSAL_OUT` cần SoD).
- Tự duyệt/trùng người duyệt → chặn 403 `SOD_VIOLATION`, chuyển người khác (EX2).
- Kỳ khóa chặn giao dịch → đảo/tạo phiếu trong kỳ mở có kiểm soát; mở kỳ có checker (FL-07/08, EX2).
- Tồn không đủ (`available`) → chặn 422, điều phối chuyển kho hoặc giải phóng giữ hàng (FL-06, EX2).

---

## 6. Các luồng end-to-end (`FL-R4-V3-xx`)

> Quy ước cột: **Bước** tương tác; **Tác nhân / hành động & UI mong đợi**; **Dữ liệu vào → hệ thống/phản hồi/trạng thái**; **Thông báo/lỗi**. Phân loại ghi trong từng luồng: `[Hiện có]` / `[Hiện có một phần]` / `[Cần bổ sung: P0/P1/P2]`. Không bịa endpoint/trường chưa có: phần thiếu ghi rõ là nhu cầu cho Architect/Dev.

### 6.1. `FL-R4-V3-01` — Đầu ca: nắm việc tồn đọng, phân công & chuyển giao ca
- **Mục tiêu:** trong 5–10 phút đầu ca, V3 thấy việc chờ/bất thường theo phạm vi kho, ưu tiên và phân công cho V4, chốt bàn giao ca.
- **Kích hoạt / tiền điều kiện:** đăng nhập & mở module `inventory` hoặc "Tổng quan vận hành"; module ACTIVE; có quyền đọc (`stock:read`, `voucher:read`, `audit:read`…); có dữ liệu phiếu trong tenant/kho.
- **Phân loại:** landing/task inbox `[Cần bổ sung: P0]`; các API danh sách `[Hiện có]`; tổng hợp đa trạng thái/cảnh báo/SLA `[Cần bổ sung: P1]`; lưu vết phân công/bàn giao ca `[Cần bổ sung: P0 một phần — cần Architect quyết entity/audit/DDL]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 mở landing V3 (không mặc định `/stock` cho mọi vai `plugin-shell.component.ts:14`); chọn phạm vi kho (picker) & ngày/ca | `GET /stock-balances`, `/receipts`, `/issues`, `/transfers`, `/stocktakes`, `/reservations` lọc theo tenant/kho | Thiếu quyền/kho ngoài phạm vi → 403 `INV_WAREHOUSE_FORBIDDEN` (i18n); lỗi tải hiện error state + thử lại |
| 2 | V3 xem KPI cards & nhóm việc: chờ nhận / chờ QC-partial / chờ pick-xuất / in-transit-lệch / kiểm kê mở / chờ duyệt; click card → danh sách đã lọc | Trạng thái: voucher `READY_TO_RECEIVE, IN_QC, PARTIAL_POSTED, READY_TO_DISPATCH, IN_TRANSIT, RECEIVED_WITH_DISCREPANCY`; stocktake `COUNTING, REVIEWING`; reservation `ACTIVE` | Empty state "không có việc" + hướng dẫn; URL giữ `?warehouse=&status=&page=` |
| 3 | V3 xem cảnh báo tồn: `below_min`, `near_expiry` | `GET /stock-balances?below_min=true`, `?near_expiry=true`; ngưỡng cận hạn hiện cứng 7 ngày (`ReportService.java:141-147`) | Ghi rõ ngưỡng đang dùng; đề xuất P1 cấu hình ngưỡng |
| 4 | V3 phân công/ghi chú ca & bàn giao (mục tiêu) | Chưa có entity/API riêng cho phân công/biên bản ca; P0 tối thiểu hiển thị tổng hợp; nếu cần lưu vết → Architect thiết kế | P0: nêu trạng thái "chưa lưu vết" thay vì giả lập lưu |

- **Hậu điều kiện & bàn giao:** V3 có danh sách ưu tiên/phân công; không thay đổi sổ cái; V4 nhận việc; V1/V2 nhận cảnh báo chính sách/sự cố.
- **BR:** `BR-R4-V3-01`, `02`, `06`, `12`, `15`.

### 6.2. `FL-R4-V3-02` — Rà soát & duyệt kiểm kê, chốt cân bằng chênh lệch
- **Mục tiêu:** V3/Checker rà soát chênh lệch, yêu cầu đếm lại nếu cần, duyệt cân bằng sinh chứng từ gain/loss có SoD và audit.
- **Kích hoạt / tiền điều kiện:** phiên `COUNTING`/`REVIEWING`; người duyệt khác người tạo; quyền `voucher:approve` (approve) và `stocktake:manage` (review/counts); kỳ mở.
- **Phân loại:** API + SoD `[Hiện có]`; UI đếm/review/approve cơ bản `[Hiện có một phần]`; tạo đợt/threshold/bảng chênh lệch tổng hợp/voucher list/gating đúng quyền `[Cần bổ sung: P0]`; luồng yêu cầu đếm lại từ V3 `[Cần bổ sung: P1]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 mở việc "Kiểm kê chờ duyệt" → `?drawer=stocktake&id=…` | `GET /stocktakes/{id}`, `/lines` (UI pageThrough mọi trang `ts:805-828`); phiên `REVIEWING` hoặc `COUNTING` | Nếu blind & `COUNTING`: API không trả `system_qty`/`variance` (`StocktakeService.java:142,156-160`); hiển thị badge "đang đếm mù" i18n |
| 2 | V3 yêu cầu đếm lại / xem tiến độ đếm; V4 lưu đếm | `POST /stocktakes/{id}/counts` (`stocktake:manage`); `line.recountCount` tăng | Chưa có trạng thái "yêu cầu đếm lại" riêng (`P1`); lỗi lưu hiện inline + field |
| 3 | V3 rà soát: `POST /stocktakes/{id}/review` → `REVIEWING` | API hiện yêu cầu `stocktake:manage` (`StocktakeResource:86`), nhưng UI đang gating nút Rà soát bằng `canApproveVoucher()` (`html:481`) → sửa P0 | Lỗi trạng thái → 409 `INV_STOCKTAKE_INVALID_STATE` |
| 4 | V3 xem bảng chênh lệch thừa/thiếu, xác nhận, duyệt | `POST /stocktakes/{id}/approve` (`voucher:approve`); actor = creator → 403 `SOD_VIOLATION`; `threshold_check=true` và `abs(variance)>1` → 422 `INV_VARIANCE_THRESHOLD` (`StocktakeService:215,224-228`); kỳ khóa → `ERR_PERIOD_CLOSED`; **chưa có endpoint từ chối/trả lại phiên** (chỉ approve) | UI hiện chưa có bảng lệch/confirm/`threshold_check` → P0; nút Từ chối + lý do (trả phiên về đếm lại) `[Cần bổ sung: P0/P1 tùy scope]`; thông báo SoD nêu rõ "cần người khác duyệt" |
| 5 | Hệ thống sinh `STOCKTAKE_GAIN`/`STOCKTAKE_LOSS` `POSTED`, cập nhật tồn/ledger/audit, phiên `POSTED`; V3 xem chứng từ | `GET /stocktakes/{id}/vouchers` (`StocktakeResource:102-108`) — API có, UI chưa nối → P0 | Toast thành công góc trên phải/inline drawer; link mở chi tiết/thẻ kho |

- **Hậu điều kiện & bàn giao:** phiên `POSTED`; chứng từ bù trừ tồn tại; tồn khớp ledger; audit/SoD ghi nhận; bàn giao V4 đếm, kế toán đối soát.
- **BR:** `BR-R4-V3-01`, `03`, `04`, `05`, `06`, `07`, `12`, `13`.

### 6.3. `FL-R4-V3-03` — Duyệt/từ chối chứng từ ngoại lệ theo DOA/SoD (workflow)
- **Mục tiêu:** V3 duyệt/từ chối chứng từ nhập/xuất/chuyển có ngoại lệ (xuất hủy `DISPOSAL_OUT`, đầu kỳ `OPENING_BALANCE`, xuất nội bộ vượt ngưỡng, ngoại lệ khác) kèm lý do, không tự duyệt phiếu mình lập.
- **Kích hoạt / tiền điều kiện:** chứng từ cần duyệt; module `workflow`/DOA có hợp đồng; quyền `voucher:approve`; actor ≠ creator.
- **Phân loại:** **chưa có backend/UI** cho duyệt/từ chối nhập/xuất/chuyển: status `PENDING_APPROVAL`/`REJECTED`/`CANCELLED` có trong enum nhưng không thấy service chuyển trạng thái; `ApprovalHistory` entity/repository tồn tại nhưng không service nào ghi (grep); không có endpoint approve/reject ngoài các thao tác đã nêu. → **`[Cần bổ sung: P1]` phụ thuộc module `workflow` / `AC-17`, `AC-21`**; không tự viết engine.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 mở inbox "Chờ duyệt": loại phiếu, người lập, thời gian chờ, giá trị/số lượng, phạm vi kho | Nguồn: task/workflow API (chưa tồn tại trong module); hiện chỉ hiển thị chứng từ trạng thái tương ứng nếu có dữ liệu | P1; nếu chưa có dữ liệu hiển thị empty state trung thực |
| 2 | V3 mở chi tiết, xem dòng/nguồn/lịch sử; nhập lý do duyệt hoặc từ chối; xác nhận | DTO workflow/approval (chưa có); cần lưu `ApprovalHistory` + lý do; thay đổi trạng thái `PENDING_APPROVAL →` bước sau hoặc `REJECTED` | P1; lỗi trùng actor → 403 `SOD_VIOLATION`; lý do rỗng → 400 field |
| 3 | Hệ thống kiểm SoD (actor ≠ creator), ghi lịch sử duyệt, phát thông báo | `ApprovalHistory` (`approval_history`) + outbox/notification (chưa nối) | P1; không ghi sổ trước khi duyệt |
| 4 | V4 tiếp nhận/ghi sổ/xuất theo kết quả | Trạng thái sau duyệt phải khớp state machine (`READY_TO_RECEIVE`/`READY_TO_DISPATCH`/…) | P1; không tự động post |

- **Hậu điều kiện & bàn giao:** quyết định duyệt/từ chối có lý do, lưu vết, thông báo người lập; **P0 hiện có chỉ là chặn SoD** `DISPOSAL_OUT`/`OPENING_BALANCE` tự ghi sổ (`IssueService.java:294-298`) và các SoD kiểm kê/đảo/resolve/unlock ở các luồng khác.
- **BR:** `BR-R4-V3-03`, `04`, `05`, `12`, `14`.

### 6.4. `FL-R4-V3-04` — Nhập thiếu / backorder & QC fail / cách ly
- **Mục tiêu:** kiểm soát nhập thực tế, phần thiếu (backorder), hàng chờ QC/cách ly; không tính hàng chưa pass vào tồn khả dụng.
- **Kích hoạt / tiền điều kiện:** phiếu nhập `READY_TO_RECEIVE`/`PARTIAL_POSTED`/`IN_QC`; lô `PENDING`/`FAIL`; `require_qc` theo kho/SKU.
- **Phân loại:** nhận một phần/backorder backend + UI cơ bản `[Hiện có một phần]`; nhập lô/HSD/serial/bin & QC & qc-hold `[Cần bổ sung: P0 hiển thị trạng thái / P1 hành động]`; liên kết backorder `[Cần bổ sung: P0 hiển thị]`; đóng/không nhận backorder `[Cần bổ sung: P1]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 xem danh sách phiếu nhập & trạng thái; mở drawer xem dòng, dự kiến/thực nhận | `GET /receipts?status=&warehouse_id=`; `GET /receipts/{id}/lines`; expected/actual | `voucher_type` filter hiện chỉ 3 loại (`configs:223-228`); kho text (`:229`) → P0 picker |
| 2 | V4 nhập `actual_qty` + chọn Nhận (`COMPLETE_SHORT`) / Nhập bù (`BACKORDER`) | `POST /receipts/{id}/receive` (`voucher:post`); thiếu + BACKORDER → sinh phiếu con `…-BO` `DRAFT` (`ReceiptService.java:254-257,334-355`); UI hiện chỉ gửi `line_id` + `actual_qty` (`ts:985-1002`) | Thiếu lô/HSD/serial/bin → P1; lỗi trạng thái 409 `ERR_VOUCHER_INVALID_STATE` |
| 3 | V3 xem backorder: phiếu con, SL thiếu, trạng thái; quyết định chờ/đóng | Dữ liệu `parentVoucherId`/`referenceId` tồn tại nhưng DTO list chưa trả rõ liên kết; UI chưa hiển thị → P0 (hiển thị) / P1 (đóng/không nhận — cần API) | Empty state khi không có backorder |
| 4 | QC (khi `require_qc` + `LOT_EXPIRY`): V4/V3 ghi pass/fail | `POST /receipts/{id}/qc` (`voucher:post`): `inspectorId`, `passQty`, `failQty`; pass mới post vào tồn, fail giữ lô `FAIL` (`ReceiptService.java:272-323`); UI chưa có → P1 | P0: hiển thị `IN_QC`/lô `PENDING`, "không khả dụng"; lỗi tổng pass+fail ≠ actual → 422 `INV_QC_SUM_MISMATCH` |
| 5 | Hàng fail: giữ cách ly/khóa lô, trả NCC/xuất hủy | `POST /lots/{id}/qc-hold` (`sku:manage`), `DISPOSAL_OUT` + SoD self-post (`IssueService.java:294-298`) — UI chưa có → P1 | P0 chỉ hiển thị trạng thái `FAIL`/`BLOCKED`; không tự xử lý |

- **Hậu điều kiện & bàn giao:** tồn chỉ tăng phần pass; backorder có phiếu chờ; lô fail cách ly không available; bàn giao V4 nhận/QC, V2 chính sách, kế toán giá vốn.
- **BR:** `BR-R4-V3-04`, `06`, `09`, `10`, `12`, `13`.

### 6.5. `FL-R4-V3-05` — Theo dõi chuyển kho 2 bước & xử lý chênh lệch
- **Mục tiêu:** theo dõi hàng đang đi đường, nhận đủ/thiếu/hư, xử lý `TransferDiscrepancy` để `In-Transit = 0` sạch sẽ.
- **Kích hoạt / tiền điều kiện:** phiếu chuyển `IN_TRANSIT` hoặc `RECEIVED_WITH_DISCREPANCY`; quyền `voucher:post` (dispatch/receive) hoặc `voucher:approve` (resolve); resolve cần actor ≠ creator.
- **Phân loại:** tạo/dispatch/receive/resolve backend `[Hiện có]`; nhận đủ trên UI `[Hiện có]`; load dòng chuyển, nhập nhận thiếu/hư + lý do, nút xử lý lệch `[Cần bổ sung: P0]`; cảnh báo chuyến treo `[Cần bổ sung: P1]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 mở Chuyển kho, lọc `direction`, `status`; xem from→to, `in_transit_qty` | `GET /transfers`; hiển thị `from_warehouse_code/name`, `to_warehouse_code/name` (DTO có; `ts:283-314`) | Kho hiển thị dạng `mã - tên`, không UUID |
| 2 | V3 mở drawer xem dòng xuất/thực nhận/lệch | UI chưa load lines cho transfer (`ts:733-783` thiếu case) → P0; backend resource hiện chỉ có `GET /transfers` (list) + các `POST`, **chưa có** endpoint chi tiết/lines chuyển kho (`InventoryTransferResource.java:37-82`) → cần Architect/Dev bổ sung contract hoặc xác nhận dùng list+create | P0: empty/loading/error state rõ |
| 3 | Kho đích nhận đủ: bấm Nhận hàng | `POST /transfers/{id}/receive` với `lines: []` → backend coi nhận toàn bộ (`TransferService.java:176-181`) → `POSTED` | `[Hiện có]` |
| 4 | Kho đích nhận thiếu/hư: nhập `receivedQty`, `damagedQty`, `reasonCode` | UI chưa có form; backend tạo `TransferDiscrepancy OPEN`, phiếu `RECEIVED_WITH_DISCREPANCY` (`TransferService.java:182-213`) | P0; thiếu lý do/field → 400 field |
| 5 | V3 xử lý lệch: chọn resolution `DISPOSED`/`COMPENSATED`/`CLEARED` + lý do | `POST /transfers/{id}/resolve-discrepancy` (`voucher:approve`) cần `lineId`; hiện **chưa thấy endpoint đọc lines/discrepancy** để UI lấy `lineId` (`InventoryTransferResource.java:37-82`) → P0 bổ sung read contract (Architect); actor = creator → 403; `in_transit != 0` → 409 `INV_TRANSIT_NOT_ZERO`; thành công → `POSTED` (`TransferService.java:224-251`) | P0 UI; toast + audit `DISCREPANCY_RESOLVED` |
| 6 | Theo dõi chuyến treo | Hiện `TRANSIT_STALE` chỉ là hằng số (`InventoryOutboxPublisher.java:35`), chưa thấy nơi phát/scheduler → tính tuổi từ `posting_at` trên danh sách (P0 nếu dữ liệu có) + cảnh báo P1 | P1 |

- **Hậu điều kiện & bàn giao:** `In-Transit = 0`; phiếu `POSTED`; discrepancy có resolution + audit; bàn giao V4 xuất/nhận, kế toán tổn thất, V3 chốt.
- **BR:** `BR-R4-V3-03`, `04`, `06`, `08`, `12`, `13`, `15`.

### 6.6. `FL-R4-V3-06` — Xuất thiếu hàng, giữ hàng & giải phóng tồn khả dụng
- **Mục tiêu:** điều phối khi xuất không đủ hàng, quản lý giữ hàng (reservation), không âm tồn/không double allocation.
- **Kích hoạt / tiền điều kiện:** phiếu xuất `DRAFT`/`READY_TO_DISPATCH`; `available` không đủ; reservation `ACTIVE`/quá hạn; quyền `reservation:manage` hoặc `voucher:post`.
- **Phân loại:** pick/post backend + UI cơ bản `[Hiện có một phần]`; lỗi thiếu tồn theo dòng/kho khác & gợi ý bin/HSD `[Cần bổ sung: P0]`; màn/giải phóng/hủy reservation `[Cần bổ sung: P1]`; scheduler hết hạn `[Cần bổ sung: P1]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 xem phiếu xuất & tồn liên quan; gợi ý lấy hàng FEFO/FIFO/SERIAL | `GET /issues/{id}/picking-suggestions?strategy=`; DTO có `bin_code`/`expiry_date` (`inventory-api.service.ts:138-149`) nhưng UI chỉ hiện `lot_no` (`html:382-392`) → P0 hiển thị đủ | `?strategy=` giữ trên URL/F5 (`ts:191-201`); lỗi tải → error state |
| 2 | V4 pick; nếu vượt available API chặn | `POST /issues/{id}/pick` (`voucher:post`); 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` kèm `available`,`requested`; UI chỉ toast code (`ts:1131-1138`) → P0 lỗi theo dòng | Đề xuất gợi ý kho khác qua `GET /stock-balances?sku_id=` |
| 3 | V3 kiểm tra giữ hàng đang hoạt động | `GET /reservations?status=ACTIVE&reference_type=&warehouse_id=`; backend có (`InventoryReservationResource.java:36-81`) nhưng không có màn UI → P1 | P1: chưa có màn thì nêu rõ trong tài liệu, không giả lập |
| 4 | V3 giải phóng/hủy phần không dùng | `POST /reservations/{id}/release` / `/cancel` (`reservation:manage`); cập nhật `reserved/available`, **không ghi ledger 0-qty**, audit diff RELEASE (`InventoryPostingService.java:259-295`); audit event `RELEASE` | P1 UI; lỗi trạng thái `CONSUMED`/`RELEASED` → 409 |
| 5 | Giữ hàng quá `hold_expires_at` | Hook `releaseExpired` có (`ReservationService.java:211`) nhưng scheduler chưa wired (DEV-GUIDE 0.2 §5; TR 4.7 Not Run) → P1 | Không tự coi đã nhả hàng; hiển thị cảnh báo |
| 6 | Xuất hủy/đầu kỳ: V3 cố tự ghi sổ | `POST /issues/{id}/post` actor = creator → 403 `SOD_VIOLATION` (`IssueService.java:294-298`) | Hiển thị i18n + hướng chuyển người khác |

- **Hậu điều kiện & bàn giao:** tồn khả dụng đúng; `STRICT_BLOCK` chặn âm kho (hoặc theo chính sách); giữ hàng giải phóng có audit; bàn giao V4 pick/post, V3 điều phối, V2 chính sách.
- **BR:** `BR-R4-V3-02`, `06`, `11`, `13`.

### 6.7. `FL-R4-V3-07` — Đảo chứng từ sai trong kỳ mở
- **Mục tiêu:** xử lý sai sót trên chứng từ đã ghi sổ bằng phiếu đảo đối dấu, giữ sổ cái bất biến, tôn trọng SoD & kỳ khóa.
- **Kích hoạt / tiền điều kiện:** phiếu `POSTED`; người đảo khác người lập; quyền `voucher:approve`; `postingAt` thuộc kỳ mở; lịch sử không âm nếu đảo.
- **Phân loại:** API đảo/SoD/kiểm kỳ/kiểm lịch sử `[Hiện có]`; nút đảo + form lý do + xác nhận + hiển thị lỗi `[Cần bổ sung: P0]`; hủy phiếu nháp `[Cần bổ sung: P1 nếu Chủ dự án yêu cầu — chưa có endpoint]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 tìm phiếu trong nhập/xuất/chuyển; thấy trạng thái `POSTED`; mở nút "Đảo chứng từ" (chỉ hiện với `POSTED` + quyền) | Hiện không có action đảo trong config/UI (`inventory-screen-configs.ts:126-397`; `ts:588-636`) → P0 | Nếu phiếu không `POSTED` → nêu trạng thái, không hiện nút |
| 2 | V3 nhập lý do bắt buộc, chọn ngày ghi sổ (mặc định hiện tại), xác nhận | Gọi `POST /vouchers/{id}/reverse` (`voucher:approve`) với `{reason, postingAt}`; `checkerUserId` trong DTO nhưng service dùng `actorId` (`ReversalService.java:67,52-134`) → UI không gửi UUID checker | Thiếu lý do → 400 field; chưa có xác nhận UI → P0 |
| 3 | Hệ thống kiểm tra & tạo phiếu đảo | `checkPeriod` → 422/409 `ERR_PERIOD_CLOSED` (`:62`); actor = `original.createdBy` → 403 `SOD_VIOLATION` (`:67`); đảo gây âm lịch sử → 422 `ERR_REVERSAL_WOULD_NEGATIVE` (`:73-85`); hợp lệ → tạo `REVERSAL` `POSTED` đối dấu, gốc `REVERSED`, ledger/audit/outbox `VOUCHER_REVERSED` | Toast lỗi i18n nêu lý do & hướng xử lý; không đổi dữ liệu khi lỗi |
| 4 | V3 hậu kiểm: xem chứng từ đảo, thẻ kho, audit/lineage | `GET /audit/{entityType}/{entityId}`/drawer 3 tab; UI cần link tới phiếu đảo | P0 hiển thị liên kết |
| 5 | Nếu cần phiếu đúng thay thế | V4 lập phiếu nhập/xuất mới; V3 theo dõi (chưa có UI tạo phiếu → P0/P1 tùy scope) | Không sửa/xóa phiếu gốc; lỗi cũ `ERR_VOUCHER_IMMUTABLE` |

- **Hậu điều kiện & bàn giao:** phiếu gốc `REVERSED` bất biến; phiếu đảo tồn tại; tồn khôi phục; audit/lineage; bàn giao V4 lập phiếu đúng, kế toán đối soát.
- **BR:** `BR-R4-V3-03`, `04`, `05`, `12`, `13`.

### 6.8. `FL-R4-V3-08` — Khóa kỳ & mở khóa kỳ có checker
- **Mục tiêu:** khóa kỳ đúng hạn, chặn giao dịch/đảo thuộc kỳ khóa; mở khóa chỉ khi có lý do + người duyệt khác maker/actor.
- **Kích hoạt / tiền điều kiện:** cuối kỳ hoặc phát hiện sai sót kỳ đã khóa; quyền `period:manage`; nhánh mở khóa cần checker hợp lệ.
- **Phân loại:** khóa/mở khóa backend + SoD + UI danh sách/tạo/mở `[Hiện có một phần]`; user-picker thay UUID text `[Cần bổ sung: P0, phụ thuộc hợp đồng user-directory TASK-685/AC-33]`; hiển thị tên người duyệt `[Cần bổ sung: P1]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 mở Khóa kỳ, xem danh sách kỳ (tháng, `closed_until`, trạng thái) | `GET /period-locks`; trạng thái `ACTIVE`/`UNLOCKED` (`InventoryDtoEnricher.java:279`); UI chưa có filter/lọc | Lọc tháng/trạng thái (P1) |
| 2 | V3 tạo khóa kỳ: chọn tháng, `closed_until` | `POST /period-locks` (`period:manage`); trùng tháng → 409 `INV_PERIOD_OVERLAP` (`ReversalService.closePeriod:151-154`) | Toast + badge; validation tháng/ngày |
| 3 | Mọi ghi sổ/đảo/duyệt có `posting_at <= closed_until` bị chặn | `ERR_PERIOD_CLOSED` (`InventoryPostingService.requireOpenPeriod:337-346`; `ReversalService:62`; `StocktakeService:216`) | i18n có `{closed_until}` (`vi.json:268`) |
| 4 | V3 mở khóa: nhập lý do + chọn checker | UI hiện ô text UUID (`html:682-697`; `ts:960-976`); backend yêu cầu reason + checker UUID, chặn checker = `closedBy` hoặc = actor → 403 `SOD_VIOLATION`; ghi `unlock_reason/unlock_approver_id/unlocked_at` (`ReversalService.java:171-210`) | P0: user-picker exclude maker (phụ thuộc nguồn user Core/IAM); chưa có thì nêu blocker, không dán UUID |
| 5 | Hiển thị người duyệt mở kỳ | `unlock_approver_name` hiện null do chưa có user-directory (`inventory-api.service.ts:215-216`) | P0: thay bằng "Chưa có tên" i18n, không lộ UUID |

- **Hậu điều kiện & bàn giao:** kỳ khóa chặn giao dịch cũ; mở khóa có lý do/checker/audit; bàn giao V4 ghi sổ đúng kỳ, kế toán, V1 giám sát.
- **BR:** `BR-R4-V3-03`, `04`, `05`, `12`, `13`.

### 6.9. `FL-R4-V3-09` — Giám sát tồn thấp/cận hạn/treo, báo cáo & xuất file
- **Mục tiêu:** theo dõi tồn 5 chỉ số, thẻ kho, XNT, Aging; xuất file thật theo bộ lọc; chuẩn bị KPI/cảnh báo.
- **Kích hoạt / tiền điều kiện:** hằng ngày/tuần/tháng; quyền `stock:read`; báo cáo cần khoảng ngày hợp lệ.
- **Phân loại:** bảng tồn/thẻ kho/XNT/Aging `[Hiện có]`; sửa export tải file thật (CSV) `[Cần bổ sung: P0]`; picker/date + hiển thị tab view đúng `[Cần bổ sung: P0]`; KPI dashboard, alert/notification, XLSX thật `[Cần bổ sung: P1]`.

| Bước | Tác nhân / hành động & UI mong đợi | Dữ liệu vào → hệ thống/phản hồi/trạng thái | Thông báo/lỗi |
| :-- | :--- | :--- | :--- |
| 1 | V3 mở Tồn kho: 5 stat cards + bảng 5 chỉ số; lọc `q`, `below_min`, `near_expiry`, kho | `GET /stock-balances`; `below_min` so `available <= min_qty` (`ReportService:134-140`); `near_expiry` cứng 7 ngày (`:141-147`); kho text (`configs:193`) → P0 picker | Tab `by-sku/by-lot/by-serial` (`configs:197-202`) nhưng backend bỏ qua `view` (`ReportService:87-156`) → ẩn/ghi rõ (P0) hoặc implement (P1) |
| 2 | V3 mở Thẻ kho theo SKU/kho/thời gian (từ context `view_card`) | `GET /stock-card`; filter `sku_id/warehouse_id/from/to` text (`configs:329-334`) → P0 picker/date | Ngày `dd/MM/yyyy HH:mm`; lỗi ngày → i18n |
| 3 | V3 mở Báo cáo XNT/Aging | `GET /reports/xnt` (bắt buộc `from`,`to`; UI fail-fast `ts:497-505`); `GET /reports/aging`; XNT `Đầu + Nhập − Xuất = Cuối`; Aging theo bucket | 0 UUID thô; empty/error state rõ |
| 4 | V3 bấm "Xuất file" | UI hiện chỉ đổi `format` URL + toast (`ts:629-632`); backend `GET /reports/xnt/export` trả attachment nhưng `exportXnt` luôn CSV, kể cả `format=xlsx` (`ReportService.java:297-313`); vượt `maxExportRows` 20000 → 413 `INV_EXPORT_TOO_LARGE` | P0: tải file thật đúng filter; P1: XLSX thật; báo lỗi giới hạn, không cắt im lặng |
| 5 | Cảnh báo & KPI | `LOW_STOCK` phát khi `available <= min_qty` (`InventoryPostingService.java:355-359`); `LOT_NEAR_EXPIRY` phát mỗi lần post nếu lot có `expiry_date` (`:360-367`, chưa theo ngưỡng); `TRANSIT_STALE` chưa thấy phát; chưa có consumer/UI (AC-16 Not Run) | P1: tiêu chí cận hạn theo cấu hình/chính sách, notification & KPI cards; P0: hiển thị số liệu thật hiện có |

- **Hậu điều kiện & bàn giao:** báo cáo đúng filter; file tải được; số liệu khớp ledger; bàn giao V1/V2 chính sách, kế toán.
- **BR:** `BR-R4-V3-01`, `02`, `06`, `12`, `15`.

### 6.10. `FL-R4-V3-EX1` — Cảnh báo & leo thang sự cố (ngoại lệ)
- **Mục tiêu:** không bỏ sót chuyến treo, phiếu chờ quá ngưỡng, tồn thấp/cận hạn, giữ hàng quá hạn.
- **Kích hoạt / tiền điều kiện:** sự kiện outbox (`LOW_STOCK`, `LOT_NEAR_EXPIRY`, `TRANSIT_STALE` — hằng số có tại `InventoryOutboxPublisher.java:33-35`, chưa thấy scheduler phát `TRANSIT_STALE`) hoặc tuổi chờ tính từ `posting_at`/`created_at`.
- **Luồng mục tiêu:** hệ thống gom sự cố → hiển thị trên landing/notification theo ngưỡng → V3 xem danh sách, nhận xử lý/leo thang, ghi chú → thông báo V1/V2/V4 liên quan; **không tự động ghi sổ**.
- **Hiện trạng & phân loại:** chưa có consumer/UI notification (`AC-16` P1/Not Run); `P0` tối thiểu có thể lọc/sắp xếp theo tuổi chờ trên landing nếu dữ liệu sẵn có; cảnh báo/notification/leo thang `[Cần bổ sung: P1]` phụ thuộc module `in-app-notification` + scheduler. **BR:** `BR-R4-V3-12`, `14`.

### 6.11. `FL-R4-V3-EX2` — SoD / thiếu quyền / kỳ khóa / âm tồn (ngoại lệ)
- **Kích hoạt:** V3 thao tác trái quy tắc (tự duyệt, thiếu quyền, đảo/ghi sổ kỳ khóa, đảo gây âm lịch sử, xuất vượt available, resolve khi in-transit chưa 0).
- **Luồng mục tiêu:** UI ẩn/disable đúng quyền + tooltip i18n → nếu vẫn gọi API: trả lỗi chuẩn (`403 SOD_VIOLATION`, 403 quyền, 409 `ERR_VOUCHER_IMMUTABLE`, 422 `ERR_PERIOD_CLOSED`, 422 `ERR_REVERSAL_WOULD_NEGATIVE`, 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK`, 409 `INV_TRANSIT_NOT_ZERO`…) → UI hiển thị thông báo i18n nêu lý do + bước tiếp theo (chuyển người duyệt khác; đảo trong kỳ mở; lập phiếu mới; liên hệ quản trị) → không thay đổi dữ liệu; ghi audit nếu có.
- **Phân loại:** backend `[Hiện có]` (mã lỗi xem `InventoryErrorCode.java`); UI hiển thị lỗi rõ/field-level + không bấm rồi mới 403 `[Cần bổ sung: P0]`. **BR:** `BR-R4-V3-03`, `04`, `05`, `08`, `11`, `13`.

---

## 7. Quy tắc nghiệp vụ đề xuất (`BR-R4-V3-xx`)

| Mã | Quy tắc (bắt buộc cho V3 & hệ thống) | Nguồn/căn cứ |
| :--- | :--- | :--- |
| `BR-R4-V3-01` | Cô lập tenant: mọi đọc/ghi lọc `tenant_id` từ TenantContext đã xác thực + RLS fail-closed; cấm nhận tenant/kho từ client. | ADR-S22-001; `InventoryPermissionGuard.java:36-42`; DEV-GUIDE 0.2 §3 |
| `BR-R4-V3-02` | Phạm vi kho/chi nhánh: chỉ thao tác/đọc kho trong phạm vi được cấp; ngoài phạm vi → 403 `INV_WAREHOUSE_FORBIDDEN`; scope phải nhất quán cho cả đọc & ghi (hiện đọc danh sách/báo cáo chưa gọi `requireWarehouse` — đề xuất bổ sung). | `InventoryPermissionGuard.java:61-80`; `InventoryReceiptResource.java:36-50`; `InventoryStockResource.java:30-44,72-86` |
| `BR-R4-V3-03` | SoD: người duyệt/đảo/resolve/mở kỳ phải khác người lập (và checker mở kỳ khác cả actor); vi phạm → 403 `SOD_VIOLATION`; không sửa/xóa chứng từ `POSTED`. | `StocktakeService.java:215`; `ReversalService.java:67,202`; `TransferService.java:235`; `IssueService.java:294-298` |
| `BR-R4-V3-04` | Sổ cái bất biến: chỉ ghi qua `InventoryPostingService`; `POSTED` không sửa/xóa; sai sót dùng phiếu đảo đối dấu; đảo chặn nếu gây âm tồn lịch sử. | `ReversalService.java:52-134`; `BR-W10`/`AC-12` (`ANL-S13-001`) |
| `BR-R4-V3-05` | Khóa kỳ: giao dịch/đảo/duyệt có `posting_at <= closed_until` bị chặn `ERR_PERIOD_CLOSED`; mở khóa bắt buộc lý do + checker hợp lệ. | `InventoryPostingService.java:337-346`; `ReversalService.java:171-210` |
| `BR-R4-V3-06` | 5 chỉ số: `On-Hand`, `Reserved`, `Available = On-Hand − Reserved`, `In-Transit`, `Incoming`; cập nhật trong cùng transaction khóa `FOR UPDATE`; reservation release/cancel không ghi ledger 0-qty (ADR-S13-004) nhưng cập nhật reserved/available + audit. | `ANL-S13-001` §1.1; `InventoryPostingService.java:244-312` |
| `BR-R4-V3-07` | Kiểm kê mù: khi `blind_count=true` và phiên `COUNTING`, API không trả `system_qty`/`variance`; chỉ duyệt từ `REVIEWING`; duyệt sinh phiếu `STOCKTAKE_GAIN`/`STOCKTAKE_LOSS`; kiểm tra ngưỡng lệch `threshold_check`. | `StocktakeService.java:110-160,192-268`; `BR-W09`/`AC-11` |
| `BR-R4-V3-08` | Chuyển kho: `In-Transit` bảo toàn (`Delta OnHand nguồn + Delta InTransit đích = 0`); nhận thiếu/hư tạo `TransferDiscrepancy`; resolve phải có resolution + lý do và `In-Transit = 0` mới `POSTED`. | `TransferService.java:134-252`; `BR-W08`/`AC-10` |
| `BR-R4-V3-09` | Nhập thiếu/backorder: `actual < expected`; `COMPLETE_SHORT` chốt thiếu hoặc `BACKORDER` ghi sổ phần nhận + sinh tối đa một phiếu con `-BO` `DRAFT` (idempotent theo `parentVoucherId`). | `ReceiptService.java:254-257,334-355` |
| `BR-R4-V3-10` | QC/cách ly: hàng chờ QC không được tính available; pass mới post vào tồn; fail giữ lô `FAIL`; tổng pass+fail phải bằng thực nhận; QC cần SoD/audit cho `inspector` (đề xuất). | `ReceiptService.java:227-323`; `BR-W07`/`AC-05` |
| `BR-R4-V3-11` | Permission UI khớp API: `voucher:post` cho receive/qc/pick/post/dispatch/receive; `voucher:manage` cho tạo/submit phiếu; `stocktake:manage` cho tạo/start/lines/counts/review; `voucher:approve` cho approve/reverse/resolve/unlock; `period:manage` cho khóa/mở kỳ. Nút disable + tooltip i18n khi thiếu quyền, không bấm rồi 403. | `InventoryReceiptResource.java:69,78,86,94`; `InventoryIssueResource.java:65,84,92`; `InventoryTransferResource.java:50,59,68,77`; `InventoryStocktakeResource.java:48,57,65,78,86,94`; `InventoryGovernanceResource.java:43,73` |
| `BR-R4-V3-12` | Audit & hiển thị: mọi thao tác nhạy cảm ghi audit/lineage; xuất hiện trong drawer 3 tab hoặc timeline; hiển thị code-name/ngày `dd/MM/yyyy HH:mm` thay UUID/ISO (`unlock_approver_name` null → nhãn i18n, không UUID). | `InventoryAuditDrawerComponent`; `inventory-display.util.ts:20-31`; `inventory-api.service.ts:215-216`; AC-24/26 |
| `BR-R4-V3-13` | Idempotency & concurrency: mutation dùng `idempotency_key` (correlation token, không phải identity) + khóa `FOR UPDATE`/Redis; lỗi 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` nêu `available`/`requested`; cấm sinh UUID client làm identity (AC-33). | `InventoryLockService`; `ReservationService.java:53-133`; `InventoryPostingService`; AC-33 |
| `BR-R4-V3-14` | Workflow/notification ngoài phạm vi P0 nếu phụ thuộc module khác: duyệt đa cấp dùng `workflow` (AC-17/21); cảnh báo dùng `in-app-notification` (AC-16); không tự viết engine/Kafka/gRPC nội bộ. | ADR-S22-001; `TR-S13-001` 4.7; `DEV-GUIDE-INV-001` §5 |
| `BR-R4-V3-15` | Báo cáo/export: bắt buộc khoảng ngày hợp lệ cho XNT; xuất file đúng filter hiện hành; vượt giới hạn (20000) báo lỗi rõ 413 `INV_EXPORT_TOO_LARGE`, không cắt im lặng; hiện backend chỉ CSV (xlsx chưa thật). | `ReportService.java:245-313`; `InventoryStockResource.java:88-102`; `BR-W12`/`AC-15` |
| `BR-R4-V3-16` | Không bịa dữ liệu/quyền: thiếu hợp đồng (user-directory `TASK-685`, catalog `TASK-683`, workflow/notification) → nêu blocker/P1, không giả lập kết quả, không đổi mã permission đã có. | `RAW-S13-002` §2.4; `CONF-S13-002` AC-33; `CONF-S13-004` (chờ) |

---

## 8. Trạng thái & chuyển trạng thái liên quan vai V3

| Đối tượng | Trạng thái hiện có (enum/code) | Hành động V3 | Ai được làm (permission + SoD) | UI cần hiển thị / thông báo |
| :--- | :--- | :--- | :--- | :--- |
| Phiếu nhập (`InventoryVoucher` receipt) | `DRAFT → READY_TO_RECEIVE → PARTIAL_POSTED / IN_QC → POSTED`; `REVERSED`; enum `PENDING_APPROVAL/REJECTED/CANCELLED` chưa có transition (`ReceiptService.java:128-270`; `ReceiptResource.java:68-98`) | Xem, duyệt (P1), đảo (`POSTED`), theo dõi backorder | Đảo: `voucher:approve`, actor ≠ creator; receive/qc `voucher:post`; tạo/submit `voucher:manage` | Badge i18n, stepper 1-2-3, trạng thái lô/QC, liên kết backorder, lỗi SoD/kỳ |
| Phiếu xuất (`issue`) | `DRAFT → READY_TO_DISPATCH → POSTED`; `REVERSED` (`IssueService.java:133-325`) | Xem, duyệt (P1), đảo (`POSTED`) | `voucher:post` (DISPOSAL/OPENING actor ≠ creator); đảo `voucher:approve` ≠ creator | Badge, gợi ý FEFO/FIFO/SERIAL kèm lô/bin/HSD, lỗi thiếu tồn theo dòng |
| Phiếu chuyển (`transfer`) | Tạo → `READY_TO_DISPATCH` → `IN_TRANSIT` → `RECEIVED_WITH_DISCREPANCY` → `POSTED` (`TransferService.java:89-252`) | Xem, theo dõi, xử lý lệch | dispatch/receive `voucher:post`; resolve `voucher:approve`, actor ≠ creator | Band kho nguồn→đích code-name, `in_transit_qty`, badge lệch, form nhận thiếu/hư, resolution |
| Kiểm kê (`StocktakeSession`) | `DRAFT → COUNTING → REVIEWING → POSTED`; enum `PENDING_APPROVAL/CANCELLED` (`StocktakeService.java:87-268`; enum `InventoryStocktakeStatus`) | Tạo đợt, rà soát, duyệt, xem chứng từ | manager `stocktake:manage`; approve `voucher:approve`, actor ≠ creator | Blind notice, bảng chênh lệch, `threshold_check`, phiếu gain/loss, lỗi SoD/kỳ |
| Kỳ kho (`PeriodLock`) | `ACTIVE` (chưa mở) → `UNLOCKED` (`InventoryDtoEnricher.java:279`) | Khóa kỳ, mở khóa | `period:manage`; unlock: checker ≠ `closedBy` và ≠ actor, lý do bắt buộc | Badge ACTIVE/UNLOCKED, `closed_until`, lý do, người duyệt (tên nếu có) |
| Giữ hàng (`StockReservation`) | `ACTIVE → PARTIAL → RELEASED`; `CONSUMED`, `EXPIRED` (`ReservationService.java`) | Xem, giải phóng/hủy, theo dõi hết hạn | `reservation:manage`; release hết hạn qua scheduler (P1) | `reserved/available`, hạn giữ, lịch sử, lý do giải phóng |
| Chênh lệch chuyển kho (`TransferDiscrepancy`) | `OPEN → DISPOSED / COMPENSATED / CLEARED` (`TransferService.java:199-251`) | Xử lý lệch | `voucher:approve`, actor ≠ creator; yêu cầu `In-Transit = 0` | SL xuất/thực nhận/hư/lệch, lý do, resolution, trạng thái |
| Tồn kho (`StockBalance`) | Không state; 5 chỉ số (`InventoryPostingService.java:244-312`) | Xem/lọc, phân tích | `stock:read`; cost theo `cost:view` | 5 chỉ số đúng nhãn i18n; `unit_cost`/`stock_value` ẩn nếu thiếu quyền |

---

## 9. KPI, cảnh báo & công việc ưu tiên

| Nhóm | Chỉ số/cảnh báo | Nguồn dữ liệu (đã đọc) | Ưu tiên / ghi chú |
| :--- | :--- | :--- | :--- |
| Tồn kho | 5 chỉ số; tổng theo kho; số SKU dưới Min (`available <= min_qty`); cận hạn (`near_expiry`); in-transit; giá trị tồn (`cost:view`) | `GET /stock-balances`, `/stock-balances/available`; `ReportService.java:87-156`; `guard.canViewCost()` | P0 (chỉ số hiện có); P1 (ngưỡng cận hạn theo cấu hình, giá trị tồn theo quyền) |
| Vận hành | Chờ nhận; chờ QC; partial/backorder; chờ pick/ready; in-transit; lệch chuyển kho; kiểm kê `COUNTING`/`REVIEWING`; chờ duyệt; giữ hàng `ACTIVE`/quá hạn | Các list API theo trạng thái; `reservations?status=ACTIVE` | P0 (hiển thị số thật); P1 (chờ duyệt workflow, SLA) |
| Chất lượng | Tỷ lệ chính xác kiểm kê; số lần đếm lại; số lần đảo; số lệch chưa xử lý | `stocktake_lines.counted_qty/system_qty`; `transfer_discrepancies`; audit/ledger | P1; công thức tỷ lệ chính xác cần Chủ dự án/PM chốt (`Q-R4-V3-06`) |
| Cảnh báo | `LOW_STOCK`; `LOT_NEAR_EXPIRY`; `TRANSIT_STALE`; phiếu chờ duyệt/chờ xử lý quá ngưỡng | `InventoryOutboxPublisher.java:27-35`; `InventoryPostingService.java:355-367`; `AC-16` Not Run | P1; `TRANSIT_STALE` chưa thấy phát; SLA chưa có ngưỡng |
| Việc ưu tiên (đề xuất) | 1) Lệch/chuyến treo in-transit; 2) hàng chờ QC/cách ly; 3) chờ nhận trong ngày; 4) chờ pick/xuất; 5) chờ duyệt; 6) kiểm kê mở; 7) báo cáo định kỳ | Tổng hợp từ các nhóm trên | **Đề xuất** — Chủ dự án xác nhận; không tự áp dụng thay người dùng |

---

## 10. Yêu cầu Desktop & Mobile (hành vi; chi tiết ID/UI do `DES-UI-S13-002` chốt)

### 10.1. Nguyên tắc UX/UI (`UXP-R4-V3-xx`) & bất biến giữ nguyên
- `UXP-R4-V3-01` **Task-first:** vào vai thấy việc trước, dữ liệu sau; mỗi việc mở ra hành động được ngay.
- `UXP-R4-V3-02` **Progressive disclosure:** card → danh sách đã lọc → drawer chi tiết/hành động; không modal.
- `UXP-R4-V3-03` **Trạng thái rõ:** loading skeleton, empty state có hướng dẫn, error state i18n, success toast; badge trạng thái i18n.
- `UXP-R4-V3-04` **An toàn thao tác:** xác nhận + lý do trước duyệt/ghi sổ/đảo/mở kỳ; thông báo SoD/kỳ khóa nêu bước tiếp theo.
- `UXP-R4-V3-05` **Route-driven:** URL là nguồn sự thật (tab/filter/sort/page/size/drawer/step/warehouse/strategy); F5/Back/Forward khôi phục.
- `UXP-R4-V3-06` **Hiển thị nhất quán:** `mã - tên` cho kho/SKU, không UUID thô; ngày `dd/MM/yyyy HH:mm`; enum i18n; số có định dạng.
- `UXP-R4-V3-07` **Mobile ergonomics:** touch `>= 40px`, safe-area, overflow ngang = 0, ưu tiên cột/việc chính.
- `UXP-R4-V3-08` **i18n & accessibility:** 100% chuỗi qua dictionary `vi`/`en` parity, Zero-Emoji, `aria-label` đã dịch cho nút icon-only, role alert/status, focus visible, `label[for]` khớp `inputId`.

Bất biến giữ nguyên: `@shared/*` (không thư viện UI thứ 3), không `.spec.ts`, 0 `console.error`, high-density (`text-xs`/`text-sm`, `p-1`/`p-2`), `rounded-none`/`rounded-sm`, sticky table (header/footer cố định, chỉ scroll tbody), ẩn/hiện & đổi thứ tự cột, chọn số hàng/trang, context menu chuột phải + fallback 3 chấm mobile, drawer thay modal, stacked drawer, `[drawer-footer]` không `bg-surface`/`border-t`, toast góc trên phải z-40 + inline drawer.

**Stable ID (mức yêu cầu, ID cụ thể để DES-UI chốt):** giữ nguyên toàn bộ ID hiện hành QA đang dùng: `#inventory-root`, `#inventory-navbar-tab-<screen>`, `#inventory-<prefix>-list-table`, `#inventory-<prefix>-filter-<key>`, `#inventory-<prefix>-stepper`, `#inventory-<prefix>-step-<n>`, `#inventory-<prefix>-warehouse-picker`, `#inventory-<prefix>-warehouse-context`, `#inventory-toast-{success|error|warning}`, `#inventory-audit-drawer-panel`, `#inventory-context-menu`, `#inventory-period-input-checker-user-id`, `#inventory-period-input-unlock-reason`, các `row-*`/`cell-*`/`badge-*` theo business key. Màn/khối mới (landing/task inbox, approve/reject, discrepancy, QC, export, reservation…) phải có ID `inventory-<screen-or-scope>-<element>[-<key>]` ASCII kebab-case, không index/random, không dùng text hiển thị làm selector.

### 10.2. Desktop `1440×1000` và Mobile `390×844` theo nhóm luồng
| Nhóm luồng | Desktop `1440×1000` (chính) | Mobile `390×844` |
| :--- | :--- | :--- |
| FL-01 Đầu ca/landing | Grid KPI cards + task inbox + ngoại lệ + tiến độ; lọc phạm vi kho; click card mở danh sách đã lọc; drawer chi tiết | 1 cột: ưu tiên việc & ngoại lệ trước, KPI gọn/cuộn; touch `>= 40px`; không overflow; F5/Back giữ `?warehouse=&status=` |
| FL-02 Kiểm kê | Drawer rộng xem dòng, bảng chênh lệch, confirm duyệt + `threshold_check`; link chứng từ gain/loss | Full-screen drawer (không modal), danh sách đếm gọn, nút duyệt sticky footer `>= 40px`, lỗi SoD ở đầu drawer; cuộn vùng nội dung |
| FL-03 Duyệt workflow (P1) | Inbox + chi tiết + lý do duyệt/từ chối | Cùng danh sách/chi tiết nếu Chủ dự án duyệt mobile (ghi N/A nếu không — `Q-R4-V3-08`) |
| FL-04 Nhập/QC | Drawer dòng: expected/actual, lô/HSD/serial/bin, trạng thái QC, backorder | Dòng dạng card, input `>= 40px`, badge trạng thái; scroll trong vùng nội dung |
| FL-05 Chuyển kho/lệch | Band from→to, bảng dòng, form received/damaged/reason, nút xử lý lệch + xác nhận | Form 1 cột, picker/lý do, hiển thị lệch, touch `>= 40px` |
| FL-06 Xuất/giữ hàng | Bảng tồn + phiếu xuất + reservation; lỗi thiếu hàng theo dòng; gợi ý bin/HSD | Danh sách thẻ gọn + lọc kho/SKU; action sheet `>= 40px`; không phụ thuộc hover |
| FL-07 Đảo chứng từ | Form lý do + xác nhận; hiển thị lỗi kỳ/âm lịch sử/SoD | Drawer/sheet + lý do + xác nhận nếu được duyệt mobile; ưu tiên desktop |
| FL-08 Khóa/mở kỳ | Danh sách kỳ + tạo + mở khóa (checker picker) | Xem/duyệt nhanh nếu duyệt; nếu không, chỉ đọc (ghi rõ) |
| FL-09 Báo cáo/export | Bảng sticky + bộ lọc picker/date + tải file thật | Bảng cuộn ngang trong khung (hiện ~3/9 cột theo `TR-S13-001` 4.7 §4 — giới hạn đã biết), ưu tiên cột chính; export tải file |
| Toast/feedback | Stack góc trên phải z-40; trong drawer inline; auto-hide; không đè footer | Safe-area trên/dưới, không đè CTA; cùng role alert/status |

### 10.3. Tìm kiếm/lọc/quét/picker & lỗi
- Thay input text `warehouse_id`, `sku_id` bằng picker plugin-owned (tenant/kho scoped, `pageThrough`, không `size=100`, không REST liên plugin); `from`/`to` dùng date input có validation; giữ key query param & ID cũ (`inventory-<prefix>-filter-<key>`).
- SKU picker hiện có (`inventory-sku-picker`) giữ autocomplete 250ms, bàn phím, hiển thị mã–tên–ĐVT–tracking; mở rộng cho dòng chứng từ và bộ lọc nếu được duyệt; không nhập tay mã lạ.
- Quét barcode/QR & mobile camera: chưa có trong module UI (RAW-S13-002 §3.2); P1/P2, phụ thuộc phạm vi mobile (`Q-R4-09`), không cam kết P0.
- Lỗi API: map `code` → i18n; ưu tiên hiển thị `errors[]` theo trường (`field`, `code`, `params`) cạnh ô nhập/trong drawer; lỗi chung dùng `#inventory-toast-error`; 403/409/422 nêu hướng xử lý, không lộ mã kỹ thuật.

---

## 11. Đau điểm UX/UI hiện tại & yêu cầu cải thiện cụ thể

| # | Hiện tại (bằng chứng đã đọc) | Mong muốn (yêu cầu) | Phạm vi | Ưu tiên |
| :-- | :--- | :--- | :--- | :---: |
| 1 | Mọi vai vào `/stock` mặc định; 10 tab chung (`inventory-plugin-shell.component.ts:14,29-40,73-84`) | Landing/task inbox theo vai V3 + nhóm tác vụ; mở việc từ card; giữ tab/deep-link | inventory | P0 |
| 2 | Không inbox/duyệt/ngoại lệ: configs không có màn (`inventory-screen-configs.ts:126-397`); `PENDING_APPROVAL/REJECTED` không có transition; `ApprovalHistory` không được service dùng | KPI cards + inbox + ngoại lệ + duyệt kiểm kê; duyệt chứng từ workflow | inventory (`workflow` P1) | P0/P1 |
| 3 | Không lập phiếu trên UI: `actions: []` tại `:232,260,287,310`; `onToolbarAction` không có create (`ts:588-636`) dù API POST có (`ReceiptResource:68-70`; `IssueResource:64-66`; `TransferResource:49-51`; `StocktakeResource:47-49`) | Nút Tạo phiếu/kiểm kê + form nhiều bước trong drawer/split; không modal | inventory | P0 |
| 4 | Kiểm kê thiếu bảng lệch/voucher/threshold; review gating sai: `html:469-499`; `ts:1084-1104`; `StocktakeService.java:215,224`; `StocktakeResource:86,94` | Bảng chênh lệch, chứng từ gain/loss, `threshold_check` theo chính sách, nút đúng quyền, xác nhận trước duyệt | inventory | P0 |
| 5 | Gating quyền lệch API: `canManage` là `voucher:manage` (`ts:236`) dùng cho receive/pick/dispatch/receive (`html:309,396,529,540`) trong khi API cần `voucher:post` (`ReceiptResource:86`, `IssueResource:84`, `TransferResource:59,68`); nút Review gating bằng `canApproveVoucher` (`html:481`) trong khi API cần `stocktake:manage` (`StocktakeResource:86`) | UI dùng đúng permission API; disable + tooltip i18n; không bấm rồi 403; test role thật | inventory | P0 |
| 6 | Nhập kho thiếu lô/HSD/serial/bin & QC: `ts:985-1002`; `html:273-337`; API đã có `ReceiveLine` lotNo/expiryDate/serialIds/binId (`InventoryRequestDtos.java:73-76`) & `/qc` (`ReceiptResource:92-98`) | Form đầy đủ theo `tracking_mode`; hiển thị trạng thái QC/backorder; action QC/`qc-hold` (P1) | inventory | P0/P1 |
| 7 | Xuất: gợi ý không hiện `bin_code`/`expiry_date` dù DTO có (`html:382-392`; `inventory-api.service.ts:138-149`); pick không gửi lot/serial/bin (`ts:1004-1026`) | Hiển thị & gửi đủ lot/serial/bin; lỗi thiếu tồn theo dòng + gợi ý kho khác | inventory | P0/P1 |
| 8 | Chuyển kho: không load dòng (`ts:733-783` thiếu case `transfer`); `lines: []` (`ts:1040-1073`); không form nhận thiếu/hư/resolve dù API có (`TransferResource:75-78`; `TransferService:168-252`) | Xem dòng, nhập received/damaged/reason, xử lý lệch có lý do & xác nhận | inventory | P0 |
| 9 | Đảo phiếu: API có (`GovernanceResource:41-48`; `ReversalService:52-134`) nhưng không nút/action UI (`configs:126-397`; `ts:588-636`) | Nút đảo cho phiếu `POSTED`, form lý do + xác nhận, hiển thị lỗi kỳ/âm lịch sử/SoD | inventory | P0 |
| 10 | Mở kỳ nhập UUID text, lý do text: `html:682-697`; `ts:960-976`; `unlock_approver_name` null (`inventory-api.service.ts:215-216`) | User-picker exclude maker + lý do danh mục có "Khác"; hiển thị tên/không UUID; phụ thuộc hợp đồng user (`TASK-685`) | inventory + Core/IAM | P0 (dependency) |
| 11 | Export giả: chỉ đổi `format` URL + toast (`ts:629-632`); `exportXnt` luôn CSV (`ReportService:297-313`); `/reports/xnt/export` có trả attachment (`StockResource:88-102`) | Tải file thật đúng filter; báo lỗi giới hạn rõ; XLSX thật nếu duyệt (P1) | inventory | P0 CSV / P1 XLSX |
| 12 | Bộ lọc text (kho/SKU/from-to): `configs:193,229,306,329-334,364-372`; `view` bị bỏ qua (`ReportService:87-156`); cận hạn cứng 7 ngày (`:141-147`) | Picker/date picker; tab `view` có tác dụng hoặc ẩn/ghi rõ; ngưỡng cận hạn theo chính sách (P1) | inventory | P0 (picker/tab) / P1 (ngưỡng) |
| 13 | Lỗi chỉ toast code (`ts:1131-1138`); chưa xác nhận trước duyệt/ghi sổ/đảo (`html:404-413,490-499`); chưa map `errors[]` theo trường | Inline field error, bước xác nhận, thông báo i18n có hướng xử lý | inventory | P0 |
| 14 | Mobile: bảng rộng (374px khung vs 1063px bảng, ~3/9 cột) & footer dưới viewport ban đầu (`TR-S13-001` 4.7 §4); tab 10 mục; vẫn BUG-688/384/385 mở | Ưu tiên task-first/cột chính, sticky header/footer, touch `>= 40px`, safe-area, overflow 0; kiểm chứng Dual-Mode | inventory (+ shared chrome) | P0/P1 |
| 15 | Tồn đọng shared/Core: `BUG-384`, `BUG-385`, `TASK-671`..`TASK-675`, `TASK-686`, `TASK-687`, `BUG-688`, `BUG-377` Deferred | Không nhận vào scope inventory nếu owner Core/shared; PM tách đề xuất/cập nhật gate riêng; QA vẫn cần baseline mới | shared/Core | theo item nguồn |

**Phụ thuộc shared/Core tách riêng (không tự sửa, nêu để PM quyết):** `app-pagination` (`TASK-671`/`BUG-384`), `app-sharp-button` `ariaLabel` (`TASK-684`/`BUG-385`), `app-section-nav` (`TASK-687`), UI-manifest children (`TASK-686`/`TASK-672`/`TASK-673`), drawer Back/Forward desync (`BUG-688`), touch/font Core (`BUG-377` Deferred C1), scope `warehouse_ids` (Core projection — DEV-GUIDE §5; TR 4.7 Not Run), user-directory (`TASK-685`), catalog contract (`TASK-683`).

**Đối chiếu item mở liên quan V3 (giữ nguyên trạng thái, không đóng/đổi):** `TASK-679` (QA retest AC-29..33 + TR 4.8/guide 1.3 — chưa có TR 4.8); `BUG-384` (footer/pagination lệch, lặp tổng); `BUG-385` (action row/aria-label/ẩn 3 mục disable); `TASK-671` (shared pagination `totalId/showTotal`); `TASK-672` (10 màn thành submenu); `TASK-673` (Core settings menu children); `TASK-674` (ô lô/HSD/serial + min/max/safety); `TASK-675` (picker kho/SKU/user + lý do); `TASK-686` (UI-manifest children); `TASK-687` (section-nav `itemId`); `BUG-688` (Back/Forward bỏ drawer nhưng drawer vẫn mở); `BUG-377` (touch/font Core, Deferred C1); `TASK-666` (môi trường, Blocked); `FEAT-76` + `TASK-676..678` (kho lạnh/shelf-life, Blocked — không mở).

---

## 12. AC đề xuất (`AC-S13-004-V3-xx` — chuyển `CONF-S13-004` tổng hợp/đánh lại số)

> Đây là AC đề xuất có mã tạm theo vai; **chỉ `CONF-S13-004` chốt** mã/tiêu chí cuối. Mỗi AC kiểm chứng được bằng dữ liệu thật + UI Dual-Mode; giữ 4 khuôn mẫu API, tenant/RLS, RBAC/SoD, i18n, Zero-Emoji, stable ID, không `.spec.ts`/H2.

| Mã | Ưu tiên | Tiêu chí đo được (Given/When/Then) | Mode | Truy vết |
| :--- | :---: | :--- | :--- | :--- |
| `AC-S13-004-V3-01` | P0 | Given tenant có dữ liệu phiếu nhiều trạng thái và user V3 có quyền đọc; When V3 mở module/landing; Then thấy tối thiểu 6 nhóm việc (chờ nhận, chờ QC/partial, chờ xuất/pick, in-transit/lệch, kiểm kê mở, cảnh báo tồn thấp/cận hạn) với số đếm khớp API; click nhóm mở danh sách đã lọc giữ URL; F5/Back khôi phục; không UUID thô; 0 `console.error`/overflow. | Desktop + Mobile | FL-01, BR 01/02/06/12; RAW GAP-17; BL-16 |
| `AC-S13-004-V3-02` | P0 | Given phiên kiểm kê `REVIEWING` do user X tạo; When V3 (khác X, có `voucher:approve`) xem chênh lệch, xác nhận và duyệt; Then 200, phiên `POSTED`, `GET /stocktakes/{id}/vouchers` trả chứng từ `STOCKTAKE_GAIN/LOSS`; When V3 là người tạo → 403 `SOD_VIOLATION` hiển thị i18n, không đổi dữ liệu; nút disable khi thiếu quyền + tooltip; nếu scope cho phép, nút Từ chối + lý do trả phiên về đếm lại lưu vết (hiện chưa có API). | Desktop + Mobile | FL-02, BR 03/04/05/06/07/12; AC-11/AC-21 |
| `AC-S13-004-V3-03` | P0 | Given V3 có `stocktake:manage`; When tạo đợt (kho picker, scope, blind, freeze) → start → lưu đếm (pageThrough đủ dòng >1 trang) → review; Then trạng thái `DRAFT→COUNTING→REVIEWING`; blind ẩn `system_qty`/`variance` tới khi review; UI gating đúng API (start/counts/review=`stocktake:manage`, approve=`voucher:approve`). | Desktop + Mobile | FL-02, BR 07/11/13; `TASK-679` |
| `AC-S13-004-V3-04` | P0 | Given phiếu `IN_TRANSIT`; When kho đích nhận thiếu/hư với `receivedQty/damagedQty/reasonCode`; Then tạo `TransferDiscrepancy OPEN`, phiếu `RECEIVED_WITH_DISCREPANCY`; When V3 (≠creator) resolve với `lineId` + resolution + lý do; Then `In-Transit = 0`, phiếu `POSTED`; trùng creator → 403; thiếu lý do → 400 field; UI hiển thị from/to code-name, dòng lệch (cần read contract lines/discrepancy); Desktop+Mobile. | Desktop + Mobile | FL-05, BR 03/04/06/08/12/13; AC-10 |
| `AC-S13-004-V3-05` | P0 | Given phiếu `POSTED` trong kỳ mở, V3 ≠ creator, có `voucher:approve`; When đảo với lý do + xác nhận; Then tạo phiếu `REVERSAL` `POSTED`, gốc `REVERSED`, tồn khôi phục, audit/lineage ghi; lỗi 403 `SOD_VIOLATION` / `ERR_PERIOD_CLOSED` / `ERR_REVERSAL_WOULD_NEGATIVE` hiển thị i18n; nút chỉ có với `POSTED`. | Desktop + Mobile | FL-07, BR 03/04/05/12/13; AC-12 |
| `AC-S13-004-V3-06` | P0 | Given V3 có `period:manage`; When khóa kỳ (tháng, `closed_until`); Then ghi sổ/đảo/duyệt có `posting_at <= closed_until` bị chặn `ERR_PERIOD_CLOSED`; When mở khóa nhập lý do + chọn checker ≠ maker/actor; Then 200 `UNLOCKED` + audit; thiếu lý do/checker → 400 field; trùng → 403 SoD; không cho gõ UUID tay (picker khi có hợp đồng user-directory; nếu chưa, nêu blocker). | Desktop + Mobile | FL-08, BR 03/04/05/12/13; `TASK-685`/AC-33 |
| `AC-S13-004-V3-07` | P0 | Given phiếu nhập `PARTIAL_POSTED`/`IN_QC`; When mở drawer; Then thấy expected/actual, trạng thái QC/lô, phiếu backorder con `-BO` + liên kết; nhãn i18n; nút nhận/nhập bù gating đúng `voucher:post` (không dùng `voucher:manage`); lỗi nhập liệu hiển thị theo trường. | Desktop + Mobile | FL-04, BR 09/10/11/12; AC-05/AC-33 |
| `AC-S13-004-V3-08` | P1 | Given hàng chờ QC (`IN_QC`); When V4/V3 ghi pass/fail; Then tổng pass+fail=actual (sai → 422 `INV_QC_SUM_MISMATCH`), pass mới vào tồn, fail giữ lô `FAIL`; `inspector` lấy từ actor/SoD/audit; `qc-hold` lô và xử lý fail có UI + quyền `sku:manage`/SoD. | Desktop + Mobile | FL-04, BR 10/12/16; `Q-R4-V3-09` |
| `AC-S13-004-V3-09` | P0 | Given xuất vượt `available`; When pick/post; Then 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` hiển thị theo dòng kèm `available`/`requested` + gợi ý kho khác; gợi ý FEFO/FIFO/SERIAL hiển thị bin/HSD khi có dữ liệu; pick gửi lot/serial/bin; `?strategy=` giữ URL/F5. | Desktop + Mobile | FL-06, BR 04/06/11/13; AC-08/AC-28 |
| `AC-S13-004-V3-10` | P1 | Given có reservation `ACTIVE`/quá hạn; When V3 xem danh sách/lọc và release/cancel có lý do; Then `reserved/available` cập nhật đúng, không ghi ledger 0-qty, audit `RELEASE` ghi; permission `reservation:manage`; phạm vi tenant/kho. | Desktop + Mobile | FL-06, BR 02/06/12/13; RAW GAP-02 |
| `AC-S13-004-V3-11` | P0 | Given báo cáo XNT/Aging với bộ lọc (kho/SKU picker, `from/to` date); When V3 bấm Xuất file; Then trình duyệt tải file thật từ `/reports/xnt/export` đúng filter (tối thiểu CSV); vượt 20000 dòng → lỗi 413 hiển thị i18n, không cắt im lặng; XLSX thật nếu được duyệt (P1). | Desktop + Mobile | FL-09, BR 12/15; AC-15 |
| `AC-S13-004-V3-12` | P0 | Given các màn tồn/phiếu/báo cáo/thẻ kho; When V3 lọc/lọc lại/sắp xếp/đổi trang/đổi tab/đổi kho; Then picker plugin-owned thay input text `warehouse_id`/`sku_id`, `from/to` là date, key query & ID cũ giữ nguyên; tab `view` không gây dữ liệu không đổi (ẩn/ghi rõ hoặc implement); F5/Back/Forward khôi phục. | Desktop + Mobile | FL-01..09, BR 01/02/15; `TASK-674`, `TASK-675` |
| `AC-S13-004-V3-13` | P0 | Given role V3 theo tập permission được chốt (`Q-R4-01`/`Q-R4-03`); When thao tác được phép/không được phép; Then UI hiển thị/disable đúng permission API; truy cập trái quyền → 403 message i18n; phạm vi tenant + chi nhánh/kho nhất quán cho cả đọc & ghi; backend test PostgreSQL/Redis thật (không H2). | Desktop + Mobile | §3, BR 01/02/11/14; `RAW GAP-13`; Core scope |
| `AC-S13-004-V3-14` | P0 | Given mọi màn V3 mới/sửa; Then 100% i18n vi/en parity, 0 emoji/raw key, 0 UUID thô, ngày `dd/MM/yyyy HH:mm`, stable ID cho 100% phần tử tương tác/dữ liệu, drawer không modal, touch `>= 40px`, safe-area, `aria-label` dịch, role alert/status, F5/Back giữ drawer/filter/tab, 0 `console.error`, overflow=0 trên Desktop `1440×1000` + Mobile `390×844`. | Desktop + Mobile | §10, UXP 01–08; AC-18/19/20/24/26/27 |
| `AC-S13-004-V3-15` | P1 | Given module `workflow` + `in-app-notification` sẵn sàng; When có phiếu chờ duyệt/sự cố vượt ngưỡng; Then inbox chờ duyệt, duyệt/từ chối có lý do, SoD (actor ≠ creator), `ApprovalHistory`, thông báo người lập; cảnh báo `LOW_STOCK`/`LOT_NEAR_EXPIRY`/`TRANSIT_STALE` + SLA hiển thị; không tự viết engine. Nếu chưa có dependency → Not Run/P1, không tính P0. | Desktop + Mobile | FL-03, FL-EX1, BR 12/14; AC-16/17/21 |
| `AC-S13-004-V3-16` | P1 | Given dữ liệu thật các bảng/phiếu; When V3 xem dashboard/tóm tắt ca; Then KPI cards (tồn 5 chỉ số, số SKU dưới Min, cận hạn, phiếu/chuyến tồn, tỷ lệ chính xác kiểm kê theo công thức được duyệt) + tóm tắt ca/ghi chú bàn giao có lưu vết (nếu DDL được duyệt) hiển thị số thật, không giả lập. | Desktop + Mobile | FL-01, FL-09, FL-EX1, BR 12/14 |

---

## 13. Giả định, câu hỏi mở, giới hạn kiểm chứng & bàn giao

### 13.1. Giả định bổ sung (`A-R4-V3-xx`) — kế thừa `A-R4-01..10` từ RAW
| Mã | Giả định |
| :--- | :--- |
| `A-R4-V3-01` | V3 là vai nghiệp vụ; tập permission đề xuất ở §3.3 cần Chủ dự án/PM chốt trước khi seed role IAM (`Q-R4-01`, `Q-R4-03`), không tự tạo role. |
| `A-R4-V3-02` | V3 làm chính trên Desktop; Mobile để xem/tra cứu/duyệt nhanh nếu Chủ dự án đồng ý (`Q-R4-09`), không mặc định toàn bộ luồng duyệt/đảo trên mobile. |
| `A-R4-V3-03` | Workflow duyệt đa cấp & notification không phải P0 nếu module `workflow`/`in-app-notification` chưa có hợp đồng/callback (`AC-16/17/21` Not Run); P0 dùng SoD hiện có (kiểm kê/đảo/resolve/unlock). |
| `A-R4-V3-04` | "Thay mặt duyệt/điều chỉnh" chỉ qua actor được giao quyền hợp lệ và vẫn chịu SoD; chưa có cơ chế ủy quyền/thay mặt thì không cam kết. |
| `A-R4-V3-05` | Mọi KPI/báo cáo phải lấy từ dữ liệu/API module hiện có (stock_balances, ledger, stocktake_lines, vouchers, discrepancies); không thêm DB/DDL trong phạm vi BA. |
| `A-R4-V3-06` | Cảnh báo P1 phụ thuộc `in-app-notification` + scheduler; outbox constants đã có nhưng `TRANSIT_STALE` chưa thấy phát. |
| `A-R4-V3-07` | Các item mở/blocked (`TASK-679`, `BUG-384/385`, `TASK-671..675`, `TASK-684/686/687`, `BUG-688`, `BUG-377` Deferred, `TASK-666`, `FEAT-76`/`TASK-676..678`, `TASK-683/685`) giữ nguyên trạng thái, chỉ là đầu vào gap; không mở `FEAT-76`. |
| `A-R4-V3-08` | Ngưỡng SLA/leo thang và công thức tỷ lệ chính xác kiểm kê chưa có trong code (chỉ `near_expiry` 7 ngày cứng, `staleTransitDays`/`nearExpiryDays` trong config nhưng chưa thấy filter dùng) — cần Chủ dự án chốt. |

### 13.2. Câu hỏi mở (`Q-R4-V3-xx`) — kế thừa `Q-R4-01..16` từ RAW (không lặp)
| Mã | Câu hỏi | Ảnh hưởng |
| :--- | :--- | :--- |
| `Q-R4-V3-01` | V3 có là role IAM riêng không; tập permission nào (đề xuất §3.3); có kiêm nhiệm `voucher:post`/`voucher:manage` không? (`Q-R4-01`, `Q-R4-03`) | `AC-S13-004-V3-13`, seed role, SoD |
| `Q-R4-V3-02` | DOA/ngưỡng duyệt: V3 được duyệt loại nào (xuất hủy/đầu kỳ/xuất nội bộ/kiểm kê lệch/lệch chuyển kho/mở kỳ)? Ngưỡng `threshold_check` kiểm kê đang là `abs(variance) > 1` đơn vị base (`StocktakeService.java:224`) có đúng chính sách? | AC-02/03/04/06; cần chốt trước Dev |
| `Q-R4-V3-03` | V3 có được ghi sổ thay (post/pick/dispatch/receive) hay chỉ duyệt? Có ủy quyền/thay mặt không? (`Q-R4-12`) | Ma trận quyền, SoD, nút UI |
| `Q-R4-V3-04` | Duyệt phiếu nhập/xuất/chuyển có thuộc Rework 4 hay P1/sprint sau (phụ thuộc `workflow`/`AC-17`,`AC-21`)? | `AC-S13-004-V3-15`; scope P0/P1 |
| `Q-R4-V3-05` | Landing/task inbox & KPI cards mức nào trong P0; tóm tắt ca/ghi chú bàn giao có cần lưu vết DB (entity/migration) hay chỉ hiển thị? Dữ liệu dashboard có cần endpoint KPI mới không? | `AC-S13-004-V3-01,16`; design |
| `Q-R4-V3-06` | SLA/leo thang: ngưỡng thời gian chờ duyệt/chờ xử lý/chuyến treo? Kênh thông báo (`in-app-notification` hay khác)? Công thức tỷ lệ chính xác kiểm kê? | FL-EX1; AC-15/16 |
| `Q-R4-V3-07` | V3 có được xem giá vốn/giá trị tồn (`cost:view`) không? (`Q-R4-05`) | Cột/API masking; KPI giá trị tồn |
| `Q-R4-V3-08` | V3 có bắt buộc thao tác duyệt/xử lý lệch/đảo trên Mobile không hay chỉ desktop? (`Q-R4-09`) | AC Dual-Mode; phạm vi mobile |
| `Q-R4-V3-09` | Quy trình hàng QC fail (trả NCC/xuất hủy/điều chỉnh) có thuộc Rework 4 không; ai duyệt/xử lý; `inspectorId` có lấy từ actor không? | `AC-S13-004-V3-08`; SoD/audit |
| `Q-R4-V3-10` | Giữ hàng (reservation): V3 có tạo/giải phóng/hủy trên UI không; màn riêng hay gộp vào tồn kho? (RAW xếp P1) | FL-06; AC-10 |
| `Q-R4-V3-11` | Export định dạng nào (CSV đủ chưa; XLSX thật có bắt buộc không); ai được xuất? | FL-09; AC-11 |
| `Q-R4-V3-12` | Ngưỡng cận hạn dùng 7 ngày cứng hay `nearExpiryDays`/theo SKU (tránh mở `FEAT-76` Blocked)? | FL-09; §6.9 |

### 13.3. Giới hạn kiểm chứng (ghi rõ)
- **Đã kiểm chứng (đọc trực tiếp):** `READ-S13-001` 1.6; `HANDOFF-S13-REWORK4` 0.1; `RAW-S13-002`; `BENCH-S13-002`; `ANL-S13-001`; `CONF-S13-001` 1.0; `CONF-S13-002` 2.0; `CONF-S13-003` 1.0 (**không mở nội dung** — theo ranh giới Blocked); `DES-UI-S13-001` 0.7 (mục lục/§15); `DES-API-S13-001` 0.4 (mục lục); `TR-S13-001` 4.7 (phần đầu/§2/§4); `UG-S13-INV-001` 1.2; `DEV-GUIDE-INV-001` 0.2; `ADR-S22-001` 1.0; `SYSTEM_BLUEPRINT` 2.0 (mục 1–3); `plugin.json`; `inventory-screen-configs.ts`; `inventory.enum.ts`; `inventory-api.service.ts`; `inventory-display.util.ts`; `inventory-plugin-shell.component.{ts,html}`; `inventory-list-screen.component.{ts,html}`; `inventory-data-view.component.{ts,html}`; `inventory-stepper.component.ts`; `inventory-audit-drawer.component.ts`; `inventory-sku-picker.component.ts`; 8 `Inventory*Resource.java`; `InventoryPermissionGuard.java`; `SodGuard.java`; các service đã đọc đoạn liên quan: `ReceiptService`, `IssueService`, `TransferService`, `StocktakeService`, `ReservationService`, `ReversalService`, `ReportService`, `InventoryPostingService`, `InventoryOutboxPublisher`, `InventoryErrorCode`, `InventoryRequestDtos`.
- **Chưa kiểm chứng:** chưa chạy runtime/DB/Redis/browser/Dual-Mode, chưa gọi API thật, chưa seed role/user V3, chưa chạy `check-docs.mjs` trong tác vụ này; số liệu KPI/kiểm kê là mục tiêu đề xuất chưa có dữ liệu đo; chưa đọc toàn văn `DES-UI` 0.7/`DES-API` 0.4/`TR-S13-001` 4.7 (file lớn); một số hành vi suy từ code (ví dụ `TRANSIT_STALE` chưa phát) dựa trên grep, cần QA/Architect xác nhận khi triển khai.

### 13.4. Bàn giao & bước tiếp
- **Gửi `sdlc-pm`:** tài liệu này (`ANL-S13-004` 0.1) là 1 trong 4 file vai của `TASK-763`; đề nghị PM gate `TASK-765` sau khi đủ `ANL-S13-002..006` và `CONF-S13-004`.
- **Đề nghị PM/Chủ dự án:** chốt `Q-R4-V3-01..12` (đặc biệt role/permission, DOA/ngưỡng, workflow scope, landing/tóm tắt ca, user-picker, export); thống nhất bảng `GAP-R4` giữa RAW/BENCH; xác nhận baseline tenant; tách đề xuất shared/Core (§11) thành item riêng nếu cần.
- **Không** tự ký, **không** đổi trạng thái item, **không** mở `FEAT-76`/Blocked, **không** commit/push.

### 13.5. Lịch sử phiên bản
| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-ba` | Tạo `ANL-S13-004` cho Rework 4: persona/JTBD V3, ma trận 16 permission + đề xuất role, SoD, phạm vi dữ liệu, landing/task inbox, đối chiếu 10 màn, nhịp ngày/tuần/tháng & bàn giao ca, 9 luồng `FL-R4-V3-01..09` + 2 ngoại lệ `EX1..EX2`, 16 `BR-R4-V3-xx`, bảng trạng thái, KPI/cảnh báo, yêu cầu Desktop/Mobile + 8 `UXP-R4-V3-xx`, 15 đau điểm UX/UI kèm bằng chứng code, 16 AC đề xuất `AC-S13-004-V3-xx`, 8 giả định, 12 câu hỏi mở, giới hạn kiểm chứng. | Draft 0.1 — chờ `sdlc-pm` gate `TASK-765`; khách hàng/reviewer độc lập Pending |





