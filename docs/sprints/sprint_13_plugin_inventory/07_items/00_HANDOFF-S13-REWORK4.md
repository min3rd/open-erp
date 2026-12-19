# [HANDOFF-S13-REWORK4] Work order PM → `sdlc-ba`: Làm lại toàn bộ Sprint 13 theo nghiệp vụ thực tế 4 vai nhân sự & UI hoàn thiện, thân thiện

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK4 / Sprint 13 — Rework 4 (2026-12-18) / 0.1 |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-ba`**; người nhận Accepted/Returned: Pending |
| Ngày giao / người giao / người nhận | 2026-12-18 / `sdlc-pm` / `sdlc-ba` (review gate: `sdlc-pm`) |
| Item liên quan | [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) · [TASK-761](./TASK-761_ba_raw_s13_002_requirements_gap.md) · [TASK-762](./TASK-762_ba_bench_s13_002_software_benchmark.md) · [TASK-763](./TASK-763_ba_anl_s13_002_005_four_persona_workflows.md) · [TASK-764](./TASK-764_ba_anl_s13_006_conf_s13_004_ux_gap_and_scope.md) |
| Input / đọc trước | [READ-S13-001](../00_READING_GUIDE.md) **1.6** §10 (bắt buộc) · yêu cầu trực tiếp Chủ dự án 2026-12-18 · toàn bộ Sprint 13 pack hiện hành · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 |
| Baseline | `develop` HEAD `4b4bdda6` (working tree clean); kiến trúc **Modular Monolith SME** (áp dụng từ 2026-12-17); stack 4 container healthy: `openerp-postgres-primary`, `openerp-redis`, `openerp-backend` (:8088, `/q/health` & `/q/health/ready` 200), `openerp-web` (:8080, 200); tenant `qa-s22-demo` có 10/10 `tenant_modules` ACTIVE gồm `inventory` |
| Dependency | BA deliverables (TASK-761..764) → PM gate [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md) → Architect [TASK-766](./TASK-766_architect_rework4_ui_ux_and_api_db_design.md) → PM gate [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) → Dev [TASK-768](./TASK-768_dev_backend_rework4.md)/[TASK-769](./TASK-769_dev_web_ui_rework4.md) → QA [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) → PM [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (`REV-S13-005`) |

---

## 1. Mục tiêu và phạm vi

Chủ dự án yêu cầu trực tiếp trong phiên chính ngày 2026-12-18 (nguyên văn tại [READ-S13-001 §10.1](../00_READING_GUIDE.md)):

> “@sdlc-pm sửa lại toàn bộ sprint 13 theo nghiệp vụ thực tế và giao diện phải hoàn thiện và thân thiện với người dùng hơn, @sdlc-ba phải tham khảo các phần mềm khác và đưa ra các luồng làm việc của từng nhân sự từ quản trị hệ thống, quản trị kho, quản lý vận hành kho đến các nhân sự vận hành kho.”

**Nhiệm vụ BA**: đặc tả lại toàn bộ nghiệp vụ Sprint 13 theo **nghiệp vụ thực tế** và **luồng làm việc của 4 nhóm vai nhân sự** (Quản trị hệ thống, Quản trị kho, Quản lý vận hành kho, Nhân sự vận hành kho), có **đối chuẩn phần mềm khác**, đồng thời làm rõ yêu cầu **giao diện hoàn thiện, thân thiện với người dùng** và khoảng trống so với hiện tại; từ đó đề xuất scope/AC delta trình PM gate `CONF-S13-004`.

**Trong phạm vi BA (bước 00–04)**:
1. Ghi nhận yêu cầu và hiện trạng/khoảng trống (`RAW-S13-002`).
2. Đối chuẩn nhiều phần mềm quản lý kho/ERP khác có nguồn thật (`BENCH-S13-002`).
3. Phân tích luồng công việc từng vai (4 tài liệu `ANL-S13-002..005`).
4. Tổng hợp hành trình liên vai, yêu cầu UX/UI, gap matrix, lộ trình ưu tiên (`ANL-S13-006`).
5. Đề xuất scope/AC delta, truy vết, điều kiện nghiệm thu, ngoài phạm vi, câu hỏi mở (`CONF-S13-004`).

**Giới hạn**:
- Không viết code, không viết thiết kế kỹ thuật DB/API/UI (thuộc Architect), không viết TR/test report (thuộc QA), không sửa reading guide (PM), không sửa guide/TEMPLATE (PM).
- Không mở khóa `FEAT-76` (kho lạnh/shelf-life) và các item `Blocked` khác (`TASK-666`, `TASK-683`, `TASK-685`...) nếu chưa có yêu cầu/xác nhận riêng; có thể ghi nhận liên quan/đề xuất/câu hỏi.
- Không đổi trạng thái các item đang mở (`TASK-679`, `BUG-384/385`, `TASK-671..675`, `TASK-684/686/687`, `BUG-688`, `BUG-377` Deferred, `REFACTOR-13`, `TASK-665`...) trừ ghi nhận làm đầu vào; không đóng khống.
- Không tuyên bố APPROVED thay khách hàng; `CONF-S13-004` ghi rõ **Owner-directed (Chủ dự án 2026-12-18)**, nghiệm thu khách hàng/reviewer độc lập **Pending**.
- Không commit/push; mỗi file một writer tại một thời điểm.

---

## 2. Input bắt buộc đọc (theo thứ tự)

1. [AGENTS.md](../../../../AGENTS.md); [sdlc_process.md](../../../../.agents/rules/sdlc_process.md), [core_sdlc.md](../../../../.agents/rules/core_sdlc.md), [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md), [documentation_standards.md](../../../../.agents/rules/documentation_standards.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) (Mục 1–8), [api_standards.md](../../../../.agents/rules/api_standards.md) (Mục 1–5); skill [sdlc-workflow](../../../../.agents/skills/sdlc-workflow/SKILL.md).
2. [READ-S13-001](../00_READING_GUIDE.md) **1.6**, đặc biệt §10 (Rework 4), §9 (scope delta 2026-12-16), §7–§8 (lịch sử); §5.1 ID reservation.
3. Kiến trúc hiện hành: [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0; (tham khảo thêm ADR-S22-002..005 và [READ-S22-001](../../sprint_22_modular_monolith/00_READING_GUIDE.md)). **Lưu ý**: tài liệu Sprint 13 cũ còn mô tả plugin/gRPC/Kafka/schema theo plugin — đó là **lịch sử**; yêu cầu mới phải diễn đạt trên **Modular Monolith SME**: một backend Quarkus in-process, module `inventory` trong `plugins/inventory` (tên thư mục legacy, package `com.vn9melody.openerp.plugins.inventory`), UI `plugins/inventory/web` build same-origin `/modules/inventory/main.js`, API `/api/v1/inventory/**`, một schema `public` + `tenant_id` + RLS fail-closed, `ModuleRegistry`/`tenant_modules`, Entity Registry `module_key`, outbox in-process/Module API công bố, 4 khuôn mẫu API, `ResponseKey`/DTO record. Không mô tả lại plugin runtime/gRPC/Kafka.
4. Sprint 13 pack hiện hành:
   - [RAW-S13-001](../01_raw_notes/01_RAW-S13-001_inventory_requirements.md), [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md), [BENCH-S13-001](../03_benchmarks/01_BENCH-S13-001_inventory_warehouse_benchmarks.md).
   - [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (APPROVED 2026-11-15, lịch sử), [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 (Owner-directed 2026-12-16, AC-29..33), [CONF-S13-003](../04_confirmation/03_CONF-S13-003_inventory_cold_chain_shelf_life_2026-12-16.md) 1.0 (Draft/Blocked — không mở).
   - [SOL-S13-001](../05_solutions/01_SOL-S13-001_inventory_solution.md) + [ADR-S13-001..004](../05_solutions/).
   - [DES-ARCH-S13-001](../06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md), [DES-DB-S13-001](../06_designs/db/01_DES-DB-S13-001_inventory_schema.md), [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4, [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.7**, [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md).
   - [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 (một TR canonical — lịch sử), [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 3.1, [REV-S13-004](../09_review/04_REV-S13-004_inventory_rework4_gate.md) 1.0.
   - [User Guide Sprint 13](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2 (10 luồng/4 vai hiện ghi nhận — đầu vào để tìm khoảng trống, không coi là đủ).
   - Các item đang mở/blocked liên quan: [TASK-679](./TASK-679_inventory_qa_tr48_guide13.md), [BUG-384](./BUG-384_inventory_footer_pagination_alignment.md), [BUG-385](./BUG-385_inventory_row_actions_and_aria.md), [TASK-671](./TASK-671_shared_pagination_total_id.md)..[TASK-675](./TASK-675_inventory_pickers_and_reason_catalog.md), [TASK-684](./TASK-684_shared_sharp_button_aria_label.md), [TASK-686](./TASK-686_backend_ui_manifest_children.md), [TASK-687](./TASK-687_shared_section_nav_item_id.md), [BUG-688](./BUG-688_inventory_back_forward_drawer_desync.md), [BUG-377](./BUG-377_inventory_mobile_touch_labels_and_button_font.md), [TASK-665](./TASK-665_inventory_rework2_full_flow_qa_comparison.md), [TASK-666](./TASK-666_xac_nhan_moi_truong_cai_inventory.md), [TASK-683](./TASK-683_blocked_catalog_grpc_contract.md), [TASK-685](./TASK-685_blocked_iam_user_directory_contract.md), [FEAT-76](./FEAT-76_inventory_cold_chain_shelf_life.md) + `TASK-676..678`.
5. Hiện trạng code (chỉ đọc): `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/**` (api/dto/entity/repository/resource/service/tenancy), `plugins/inventory/src/main/resources/**` (i18n backend), `plugins/inventory/web/src/app/**` (shell + screens + components), `plugins/inventory/migrations/**` (Flyway). Không sửa.

Ghi chú nguồn: một số trạng thái trong reading guide/bảng cũ có thể lệch file item (PM đã ghi nhận, ví dụ `TASK-665` file ghi `To Do` trong khi `REV-S13-004` ghi Done; `TR-S13-001` hiện hành 4.7; `DES-UI` 0.7). BA dùng **file nguồn hiện hành** và ghi rõ nếu thấy xung đột; không tự sửa file khác.

---

## 3. Write scope và sản phẩm bàn giao

**Chỉ được tạo/sửa các file sau** (đường dẫn trong `docs/sprints/sprint_13_plugin_inventory/`):

| File | ID | Gói item |
| :--- | :--- | :--- |
| `01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md` | `RAW-S13-002` | TASK-761 |
| `03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md` | `BENCH-S13-002` | TASK-762 |
| `02_analysis/02_ANL-S13-002_system_admin_workflows.md` | `ANL-S13-002` | TASK-763 |
| `02_analysis/03_ANL-S13-003_warehouse_admin_workflows.md` | `ANL-S13-003` | TASK-763 |
| `02_analysis/04_ANL-S13-004_warehouse_operations_manager_workflows.md` | `ANL-S13-004` | TASK-763 |
| `02_analysis/05_ANL-S13-005_warehouse_operations_staff_workflows.md` | `ANL-S13-005` | TASK-763 |
| `02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md` | `ANL-S13-006` | TASK-764 |
| `04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md` | `CONF-S13-004` | TASK-764 |
| `07_items/TASK-761..TASK-764` (chỉ cập nhật trạng thái/kiểm chứng/bàn giao của 4 item do BA sở hữu) | — | TASK-761..764 |

**Không được sửa**: `00_READING_GUIDE.md`, `FEAT-85`, `TASK-765..771`, các item khác, tài liệu BA/Architect/QA/REV cũ, code, user guide/TEMPLATE, `docs/project_management/**`, `.agents/**`. Thấy cần đổi ngoài phạm vi → ghi đề xuất trong handoff gửi PM, không tự sửa.

---

## 4. Yêu cầu nội dung tối thiểu từng tài liệu

Mọi tài liệu: version `0.1` Draft, bảng metadata đầu trang theo [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) (ID/loại/phạm vi, trạng thái/version/cập nhật, Owner/reviewer, Input, Đọc trước/đọc tiếp), tiếng Việt có dấu, không emoji, link tương đối, giữ lịch sử; ghi rõ `Đã kiểm chứng`/`Chưa kiểm chứng`/`Đề xuất`.

### 4.1. `RAW-S13-002` (TASK-761)

- Nguyên văn yêu cầu Chủ dự án 2026-12-18 + nguồn/ngày; tách rõ **lời người dùng** và **diễn giải của BA** (D-R4-xx), giả định (A-R4-xx), câu hỏi mở (Q-R4-xx).
- Hiện trạng đã kiểm tra: baseline monolith/stack/tenant; tài liệu và UI hiện tại (10 màn data-view, hành trình 4 vai theo user guide/TR lịch sử); khác biệt doc cũ (plugin) vs monolith hiện hành; khoảng trống/vấn đề thực tế mức RAW đối với nghiệp vụ 4 vai, luồng công việc và trải nghiệm UI/UX.
- Liệt kê sơ bộ các item/blocked liên quan và câu hỏi cần Chủ dự án xác nhận; không kết luận thay CONF.

### 4.2. `BENCH-S13-002` (TASK-762)

- Khảo sát/đối chuẩn **tối thiểu 8–12 sản phẩm** WMS/ERP/quản lý kho quốc tế + Việt Nam (gợi ý: Odoo Inventory, ERPNext, SAP EWM/MM, NetSuite WMS, Zoho Inventory, InvenTree, Fishbowl, Cin7, MISA AMIS Kho, KiotViet, Sapo, 1Office, Haravan... tuỳ nguồn truy cập được), kèm **nguồn/link thật đã kiểm chứng** (WebSearch/WebFetch) + ngày truy cập; nếu không truy cập được ghi rõ, không bịa.
- Bảng phân tích theo tiêu chí thống nhất: mô hình vai & phân quyền; luồng nhập/đặt cất/QC; xuất/lấy hàng/đóng gói/giao; chuyển kho; kiểm kê; trả hàng/điều chỉnh/hủy; báo cáo/dashboard; trải nghiệm UI/UX & mobile/barcode/scan; quy trình thực tế SME.
- **Bài học chọn/lọc** (BL-R4-xx): áp dụng vào open-erp monolith (khả thi, không kéo dịch vụ nặng trở lại), phần không áp dụng/lý do; liên hệ 4 vai.

### 4.3. `ANL-S13-002..005` — 4 vai (TASK-763)

Mỗi file một vai, tối thiểu gồm:

| Vai | File / ID | Trọng tâm bắt buộc |
| :--- | :--- | :--- |
| Quản trị hệ thống (System Admin) | `ANL-S13-002` | Quản trị tenant/người dùng/vai trò/permission; bật/tắt module (`tenant_modules`/ModuleRegistry); cấu hình chính sách kho; danh mục dùng chung; audit/giám sát; sao lưu/khôi phục (phần hệ thống — không xung đột Core, không đưa nghiệp vụ vào Core); phân quyền/chuyển giao vai |
| Quản trị kho (Warehouse Admin) | `ANL-S13-003` | Master kho/Zone/Rack/Bin; SKU/UoM/lô/serial; chính sách lưu kho (FEFO/FIFO, âm tồn, kỳ khóa); phân quyền theo kho/chi nhánh; cấu hình cảnh báo; thiết lập danh mục & quy tắc |
| Quản lý vận hành kho (Warehouse Operations Manager) | `ANL-S13-004` | Kế hoạch/điều phối; duyệt/ngoại lệ; theo dõi tiến độ; xử lý lệch/thiếu/thừa; KPI; báo cáo; thay mặt duyệt/điều chỉnh; chuyển giao ca; giám sát tồn/kỳ |
| Nhân sự vận hành kho (Warehouse Operations Staff) | `ANL-S13-005` | Nhập kho/nhận hàng/QC; cất hàng; lấy hàng/đóng gói/xuất; chuyển kho; kiểm kê (đếm mù); quét mã/lô/serial; xử lý lỗi/thiếu; mobile-first tại hiện trường |

Mỗi file phải có:
- Persona/JTBD (As a `<vai>`...) và ngữ cảnh sử dụng (nơi làm việc, tần suất, thiết bị).
- Trách nhiệm & quyền hạn; màn hình/menu/landing mong đợi; ma trận quyền (permission hiện có + đề xuất bổ sung, ghi rõ mã permission nếu biết, không bịa).
- Luồng công việc theo nhịp ngày/tuần/tháng + luồng bất thường.
- **Từng luồng end-to-end** (ID nội bộ `FL-R4-xx`): bước, tác nhân, dữ liệu vào, trạng thái/chuyển trạng thái, phản hồi hệ thống/UI, thông báo/lỗi, điểm bàn giao cho vai khác; dùng đúng nghiệp vụ kho hiện hành (stock ledger bất biến, 5 chỉ số on-hand/reserved/available/in-transit/incoming, reservation, FEFO/FIFO, reversal, period lock, audit, RLS/tenant, RBAC).
- KPI/cảnh báo; Desktop & Mobile (hành vi, touch `>=40px`, mobile-first ở vai vận hành).
- **UX/UI pain point hiện tại & yêu cầu cải thiện cụ thể** (đối chiếu 10 màn data-view hiện tại, thiếu luồng theo vai, form/feedback, tìm kiếm/lọc/sắp xếp, bảng, drawer/route-state...).
- AC đề xuất đo được (đưa sang `ANL-S13-006`/`CONF-S13-004`), câu hỏi/giả định.

### 4.4. `ANL-S13-006` (TASK-764)

- Bản đồ hành trình end-to-end liên vai (quy trình hiện tại vs mục tiêu); state machine chính (chứng từ nhập/xuất/chuyển/kiểm kê, giữ hàng, kỳ khóa).
- RACI 4 vai; **ma trận khoảng trống hiện tại ↔ yêu cầu** theo tính năng/quyền/màn hình/API (bao gồm các item mở đã liệt kê).
- **Nguyên tắc UX/UI toàn diện**: điều hướng theo vai, landing/task inbox, màn hình task-first thay vì chỉ data-view chung, form/validation, feedback loading/empty/error/success, tìm kiếm/lọc/sắp xếp, bảng dữ liệu (header/footer cố định, context menu, tùy chỉnh cột/thứ tự), mobile ergonomics/touch ≥40px, i18n tiếng Việt có dấu, Zero-Emoji, stable ID `#id`, drawer/route-driven state, accessibility; tuân thủ `ui_ux_standards.md`.
- Phân loại ưu tiên P0/P1/P2 khả thi trong một đợt Rework 4; phụ thuộc shared/Core (nếu có) tách rõ; danh sách AC đề xuất chuyển CONF.

### 4.5. `CONF-S13-004` (TASK-764)

- Chốt **scope/AC delta** Rework 4 (giữ lịch sử CONF cũ; không sửa CONF-S13-001/002/003): AC mới/sửa đổi với ID `AC-S13-004-xx` (hoặc scheme nêu rõ), truy vết AC ↔ luồng/vai ↔ nguồn (RAW/BENCH/ANL); mỗi AC có Given/When/Then đo được + tiêu chí Desktop/Mobile/tenant isolation/RBAC/i18n/UX.
- Ngoài phạm vi rõ (không mở `FEAT-76`/Blocked; không đổi kiến trúc; không thêm dịch vụ nặng; không `.spec.ts`/H2).
- Giả định/câu hỏi mở cần Chủ dự án xác nhận; nguồn quyết định: **Chủ dự án trực tiếp 2026-12-18, Owner-directed**; khách hàng/independent review **Pending** — BA/PM không tự ký.
- Ghi rõ các item đang mở/blocked nào được đề xuất thay thế/giữ nguyên/đưa vào phạm vi (không tự đổi trạng thái).

---

## 5. Ràng buộc nền tảng và bất biến phải giữ

- **Modular Monolith SME** theo ADR-S22-001 1.0: một backend Quarkus (Core + 10 module in-process), một web dist `/modules/<key>/`, một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed, một Redis; không bắt buộc Kafka/MongoDB/MinIO/read-replica/PgBouncer/ClamAV/Vault/registry; không thiết kế lại plugin runtime/gRPC/plugin container.
- Giao tiếp liên module in-process qua interface CDI trong `api/` hoặc outbox in-process (`module_outbox_events`); cấm REST/gRPC/Kafka nội bộ; cấm import entity/repository/service của module khác; cấm chữ ký/URL frontend hardcode.
- API 4 khuôn mẫu, `code` UPPER_SNAKE_CASE, `ResponseKey`, DTO record định kiểu (không `Map<String,Object>`); Entity đăng ký Entity Registry `module_key`; migration Flyway một nguồn; không DDL runtime.
- UI: shared `@shared/*`, 100% i18n (vi/en parity), Zero-Emoji, stable ID theo `<module>-<screen>-<element>[-<key>]` (màn hình quản trị module theo prefix chuẩn), anti-modal/drawer/route-driven state, data view/table standards, mobile touch `>=40px`, Desktop `>=1280px` + Mobile `390×844`, 0 `console.error`; **cấm `.spec.ts`**; backend test thật PostgreSQL/Redis (cấm H2/mock DB).
- Mọi số liệu/kết luận phải có nguồn hoặc đánh dấu `Đề xuất`/`Chưa kiểm chứng`; không bịa benchmark/nguồn; không đưa dữ liệu bí mật/PII vào docs.

---

## 6. Trình tự thực hiện và dependency

1. `sdlc-ba` đọc input, xác nhận đủ; cập nhật TASK-761..764 sang `In Progress` khi bắt đầu (một file một writer).
2. Làm TASK-761 (`RAW-S13-002`) → TASK-762 (`BENCH-S13-002`) → TASK-763 (`ANL-S13-002..005`) → TASK-764 (`ANL-S13-006` + `CONF-S13-004`).
3. Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory`; sửa lỗi trong write scope; ghi kết quả thật.
4. Bàn giao lại PM: cập nhật từng item TASK-761..764 (file đổi, lệnh/kết quả, giới hạn, câu hỏi), đánh dấu `In Review` chờ PM gate; **không tự chuyển Done**.
5. PM gate [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md): đối soát `CONF-S13-004` → chỉ sau khi đạt mới giao Architect [TASK-766](./TASK-766_architect_rework4_ui_ux_and_api_db_design.md) (`SOL-S13-002`/`ADR-S13-005+`/`DES-UI-S13-002`/`DES-API-DB-ARCH` mới) → PM gate [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) → Dev [TASK-768](./TASK-768_dev_backend_rework4.md)/[TASK-769](./TASK-769_dev_web_ui_rework4.md) → QA [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) (cập nhật **một** `TR-S13-001` canonical bản mới, dự kiến 5.0, ảnh luồng đầy đủ) → PM [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (`UG-S13-INV-001` 2.0, `TEMPLATE.md` nếu cần, `REV-S13-005`).
6. Không nhảy cóc sang code/design/QA khi chưa có CONF/DES; không tạo TR thứ hai.

---

## 7. Acceptance / kiểm chứng của gói BA

- 8 tài liệu mới tồn tại đúng tên/ID/version 0.1 Draft, metadata chuẩn, link tương đối hợp lệ, tiếng Việt có dấu, không emoji; không sửa file ngoài write scope (kiểm bằng `git status`/diff báo PM).
- `RAW-S13-002` có nguyên văn + diễn giải + hiện trạng/gap; `BENCH-S13-002` ≥8 sản phẩm có nguồn thật; 4 `ANL` có persona/quyền/luồng/UX/AC; `ANL-S13-006` có hành trình/state machine/RACI/gap matrix/nguyên tắc UX/P0-P1-P2; `CONF-S13-004` có AC đo được + truy vết + ngoài phạm vi + câu hỏi mở + trạng thái Owner-directed/Pending.
- Không mở `FEAT-76`/Blocked, không đổi trạng thái item khác, không tự ký approval/QA.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` chạy thật, ghi kết quả; nếu còn lỗi ngoài write scope ghi rõ thay vì tự sửa.

| Lệnh/bước kiểm tra | Kết quả | Evidence |
| :--- | :--- | :--- |
| Tạo 8 tài liệu + cập nhật TASK-761..764 | Not Run | Chưa có |
| `check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | Not Run | Chưa có |

---

## 8. Trạng thái người nhận & bước tiếp

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-ba` | — | Pending | Chưa nhận/phản hồi |

- **Bước tiếp**: `sdlc-ba` thực thi TASK-761..764 theo work order này; trả lại PM gate TASK-765. Nếu thiếu input/quyết định nghiêm trọng, ghi câu hỏi mở trong tài liệu + báo PM, không bịa.
- **Không** coi Issued là Approved/QA Pass; không commit/push; không restart/xoá DB.
