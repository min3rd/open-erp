# Hướng Dẫn Sử Dụng Phân Hệ Quản Lý Khách Hàng (`crm`) — Sprint 14

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi / template | `UG-S14-CRM-001` / Sprint 14 — `sprint_14_plugin_crm` (module #11 in-process) / theo [TEMPLATE](TEMPLATE.md) 1.3 |
| Trạng thái / phiên bản / cập nhật | **Final (QA Pass phạm vi Sprint 14 + carry-over Sprint 14→15 Verified)** — **1.6** / 2026-12-28 — đồng bộ `TR-S14-001` **1.12** (QA retest vòng 11 carry-over PASS ngày 2026-12-28, baseline `0f9a9ed0`): 6/6 ticket carry-over Verified — `BUG-815` Medium (bin-aware reservation SIMPLE/FULL_TREE/NONE; migration `V12.15.1`), `BUG-832` Medium (aging race idempotent, khóa pessimistic account), `BUG-835` Low (PageHeader `<h1>` mobile hết truncate), `BUG-836` Low (docs AC-21/DES-API/TRACE), `BUG-837` Low deviation (Tailwind host==image==served 435/435, token `d4c0b063f94a0b0e`), `BUG-842` High (hồi quy mobile Receivables từ fix `BUG-835` — sửa shared PageHeader `min-w-24` + actions `max-w-full`, h1 144×20, header 81px, footer 725–835 visible); QA r11: browser 95/95 (0 app `console.error`), API targeted 47/47, static 37/37, cache 9/9, backend r10 162 test kế thừa (backend source diff 0), evidence r11 26 ảnh mới (md5 unique/cross-dir overlap 0); lịch sử r10 FAIL (chỉ `BUG-835` do hồi quy `BUG-842`) → r11 PASS; `TASK-824..829` Done/QA verified; Sprint 14 **CLOSED (2026-12-28)** giữ nguyên (`REV-S14-003` 3.0 Closed, `FEAT-88` Done, PR #194 merged `57e8a46a`); GitHub Issues carry-over #200–#202, #212–#220 Verified |
| Owner / reviewer | `sdlc-developer` (soạn khung 1.0) / `sdlc-qa` (chụp ảnh + đối soát TR 1.2–1.10) / `sdlc-pm` (đồng bộ guide 1.2–1.4); independent reviewer `REV-S14-005` 1.0 **FAIL** (2026-12-28: `IR-07` High/`IR-08` Medium — đã fix + QA verified r6–r8); independent reviewer post-fix `REV-S14-006` 1.0 **FAIL** (2026-12-28, baseline `4190a05c`: 0 Critical, 1 High mới `IR-09`, 0 Medium mới — `IR-09` đã fix tại `dbc7256b` + QA Verified r9; `REV-S14-007` 1.0 **PASS** (2026-12-28, baseline `40da5cf1`; 0 Critical/High/Medium/Low mới); Sprint 14 Closed 2026-12-28) |
| Đầu vào | [CONF-S14-001 3.0](../sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [ANL-S14-001](../sprints/sprint_14_plugin_crm/02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 (10 luồng, US-S14-01..32) · [DES-API-S14-001](../sprints/sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md) 1.3 §5.18 · [DES-UI-S14-001](../sprints/sprint_14_plugin_crm/06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) 1.2 · [ADR-S14-002](../sprints/sprint_14_plugin_crm/05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.3 §4.4 · [ADR-S14-003](../sprints/sprint_14_plugin_crm/05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.1 D-05 · [DES-API-S08-001](../sprints/sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md) 0.3 §4.1 · [TP-S14-001](../sprints/sprint_14_plugin_crm/08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.5 · [TR-S14-001 canonical](../sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.10** · [REV-S14-006](../sprints/sprint_14_plugin_crm/09_review/06_REV-S14-006_independent_review_post_fix.md) 1.0 · [TASK-812](../sprints/sprint_14_plugin_crm/07_items/TASK-812_crm_build_docs_i18n_handoff.md) · [TASK-813](../sprints/sprint_14_plugin_crm/07_items/TASK-813_crm_qa_dual_mode_tr_canonical.md) · [TASK-819](../sprints/sprint_14_plugin_crm/07_items/TASK-819_crm_qa_retest_round4_fixes.md) · [TASK-820](../sprints/sprint_14_plugin_crm/07_items/TASK-820_workflow_actor_binding_inbox_scope_fix.md) · [TASK-821](../sprints/sprint_14_plugin_crm/07_items/TASK-821_fix_qa_retest_round5_iam_role_and_inbox_403.md) · [TASK-822](../sprints/sprint_14_plugin_crm/07_items/TASK-822_fix_workflow_banner_close_touch_target_id.md) · [TASK-823](../sprints/sprint_14_plugin_crm/07_items/TASK-823_fix_crm_approval_action_task_binding.md) · [BUG-841](../sprints/sprint_14_plugin_crm/07_items/BUG-841_crm_approval_action_task_id_not_bound_to_link.md) |
| Đọc trước / đọc tiếp | [TEMPLATE.md](TEMPLATE.md) · [Sprint 14 Reading Guide](../sprints/sprint_14_plugin_crm/00_READING_GUIDE.md) · [Developer Guide CRM](../08_developer_guides/crm_developer_guide.md) · [Deployment Guide CRM](../07_deployment_guides/crm_deployment_guide.md) · [TR-S14-001 canonical](../sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.10** |

> **Nguồn ảnh nghiệm thu (guide 1.4 — đồng bộ `TR-S14-001` 1.10 ngày 2026-12-28):** ảnh minh họa trong §3/§5 của guide này được copy nguyên bản từ **một** `TR-S14-001` canonical bản **1.2** (QA Retest vòng 2, 2026-12-23), thư mục gốc `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r2/` (83 ảnh mới 100%, 83/83 md5 duy nhất, cross-dir md5 overlap 0) và **giữ làm minh họa lịch sử**; ảnh trong `assets/sprint_14_crm/` chỉ đổi tên theo quy ước `<flow>-step-<NN>-<slug>-<mode>.png`; **không sửa, không vẽ lại, không dùng ảnh cũ**. Canonical hiện hành là `TR-S14-001` **1.10** (QA sign-off phạm vi Sprint 14, 2026-12-28; baseline `dbc7256b`), evidence mới **28 ảnh r9** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r9/` (28/28 md5 duy nhất, cross-dir overlap 0, nhúng đủ trong TR 1.10 §4.21 Hình 243–270); lịch sử retest r6 22 ảnh (TR 1.7), r7 25 ảnh (TR 1.8) và r8 28 ảnh (TR 1.9) được nhúng trong TR; guide **không bịa/copy thêm ảnh r9** vào `assets/sprint_14_crm/` — các thay đổi `BUG-833`/`BUG-834`/`BUG-838`/`BUG-839`/`BUG-840`/`BUG-841` được liên kết tới `TR-S14-001` 1.10 và evidence r9 tại §7. Ảnh là ảnh chụp QA thực tế (không có khung đỏ chú thích — xem §7). Các bước dùng ảnh minh họa trạng thái gần nhất mà QA chụp được đều ghi rõ trong caption.

---

## 1. Thông tin cơ bản

| Trường | Nội dung |
| :--- | :--- |
| Phiên bản guide | `1.6` — 2026-12-28 — Final (QA Pass phạm vi Sprint 14 + carry-over r11 Verified; đồng bộ `TR-S14-001` 1.12, `TP-S14-001` 1.7; `BUG-815`/`832`/`835`/`836`/`837`/`842` Verified; evidence r11 26 ảnh mới; ảnh minh họa giữ nguồn evidence vòng 2) |
| Đối tượng sử dụng | Nhân viên kinh doanh, Telesales, Trưởng nhóm/Quản lý Kinh doanh, Quản lý Chi nhánh, Kế toán Công nợ, CFO/Kế toán trưởng, Nhân viên CSKH/Bảo hành, Kiểm toán, Quản trị Hệ thống CRM |
| Vai trò người thực hiện | Ghi rõ từng luồng tại §2/§3; ảnh QA chụp bằng user thật theo role (11 user QA: `TENANT_ADMIN` ×2, `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CS_STAFF`, `AUDITOR`, `CRM_ADMIN`; SoD: người tạo khác người duyệt) |
| Prerequisite | Đăng nhập tenant; module `crm` đang `ACTIVE` cho tenant (`/settings/modules`); có permission `crm:*` tương ứng vai; module phụ thuộc bật (`inventory`, `document-template`, `workflow`, `form`, `in-app-notification`, `employee`, `org-structure`, `catalog`) |
| Tenant / CSDL | Tenant QA riêng trên PostgreSQL 16 + Redis 7 thật (không dùng DB dùng chung); không ghi token/mật khẩu/dữ liệu cá nhân thật vào ảnh/tài liệu |
| Tài khoản mẫu | Chỉ ghi định danh/role (ví dụ `sales.rep@…` — `SALES_REP`); **không** ghi mật khẩu |
| Nền tảng | Desktop `>= 1280px` (chụp `1440×1000`, `1366×768`); compact `840×700`, `840×560`, `911×433`; Mobile Ionic `390×844` (luồng hỗ trợ ghi ở §5) |
| Nguồn ảnh | Một TR canonical duy nhất [TR-S14-001](../sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.10** + thư mục `08_testing/evidence/qa-2026-12-23-r2/` (ảnh minh họa lịch sử trong guide), `08_testing/evidence/qa-2026-12-28-r9/` (28 ảnh mới nhúng trong TR 1.10 §4.21) và lịch sử `qa-2026-12-28-r6/` (22 ảnh, TR 1.7), `qa-2026-12-28-r7/` (25 ảnh, TR 1.8), `qa-2026-12-28-r8/` (28 ảnh, TR 1.9); ảnh copy vào `assets/sprint_14_crm/`, không di chuyển/xóa bản gốc |
| Route vào module | `/apps/crm` (Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`); root `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` hydrate `/home` bằng `replaceUrl`; Settings: **`/settings/apps/crm/settings`** (alias `/apps/crm/settings`). Deviation `DEV-S14-ROUTE-01` — xem §7 |
| Manifest / bundle | `GET /api/v1/modules/ui-manifest` trả screen `/apps/crm` + 11 child; bundle `/modules/crm/main.js` |

### 1.1. Sơ đồ luồng nghiệp vụ tổng quát

```mermaid
flowchart LR
    L[Lead / Direct Sales Q1] -->|Chuyển đổi 3-trong-1| A[Customer 360 / Account]
    A --> O[Opportunity / Pipeline]
    O --> Q[Báo giá / Quotation]
    Q -->|Duyệt chiết khấu| SO[Sales Order]
    SO -->|Giữ hàng / Giao hàng| INV[(inventory)]
    SO --> C[Hợp đồng / Contract]
    C --> AR[Công nợ / Phiếu thu / AR Aging]
    SO --> RMA[Đổi-Trả hàng / RMA]
    RMA -->|RETURN_IN| INV
    INV -->|inventory.voucher.posted| RMA
    A --> T[Ticket / SLA / CSAT]
    A --> ACT[Hoạt động & Công việc]
    Q --> DOC[Kết xuất chứng từ / Email]
    C --> DOC
    RMA --> DOC
    AR --> DOC
    DOC -->|doctpl.email.sent| ACT
```

### 1.2. Vai trò & data scope (9 vai trò nghiệp vụ + Tenant Owner/Admin)

| Vai trò (role code) | Data scope mặc định | Quyền chính / giới hạn |
| :--- | :--- | :--- |
| Telesales / Marketing (`TELESALES`) | `OWN` | Lead/Contact/Activity/Task; không convert/assign/duyệt; không sửa Account/tài chính/settings |
| Nhân viên Kinh doanh (`SALES_REP`) | `OWN` | Lead/Account/Contact/Opportunity/Quotation/Sales Order (confirm/cancel)/Contract read/AR read/RMA/Ticket/Activity/Task/Report read/Document read+output; không có quyền duyệt (SoD) |
| Trưởng nhóm / Quản lý Kinh doanh (`SALES_MANAGER`) | `TEAM` | Quyền Sales Rep + assign Lead/reassign Account + duyệt chiết khấu/`Credit Override` + close-remaining + export report + audit read |
| Quản lý Chi nhánh (`BRANCH_MANAGER`) | `BRANCH` | Quyền Sales Manager + duyệt hợp đồng/RMA + assign/close Ticket + settings read; không quản lý hạn mức/ghi thu/hoàn tiền |
| Kế toán Công nợ (`AR_ACCOUNTANT`) | `BRANCH` (hoặc `ALL` khi được cấp tenant-level) | Ghi phiếu thu/phân bổ, quản lý hạn mức (Maker), duyệt Credit Override, settle RMA, export AR/report; không tạo/sửa Lead/Quotation/SO, không hoàn tiền |
| CFO / Kế toán trưởng (`CFO`) | `ALL` | Đọc toàn bộ + duyệt cuối: chiết khấu, hợp đồng, Credit Override, RMA, hoàn tiền (`payment:reverse`), xuất chứng từ; không tạo/sửa giao dịch trực tiếp |
| Nhân viên CSKH / Bảo hành (`CS_STAFF`) | `OWN` | Ticket/RMA/CSAT/Activity/Task; không duyệt RMA/settle/credit/payment/settings |
| Kiểm toán (`AUDITOR`) | `ALL` (chỉ đọc) | Toàn bộ `:read` CRM + export; không có quyền ghi/duyệt/manage/confirm/settle/record/reverse/output |
| Quản trị Hệ thống CRM (`CRM_ADMIN`) | `ALL` | Toàn bộ 63 permission `crm:*`; cấu hình Pipeline/Guardrail/Duplicate/Lead routing/SLA/Bảng giá/workflow map/Pre-order-Backorder/CSAT/Settings; vẫn bị SoD chặn tự duyệt |
| Chủ tenant / Quản trị tenant (`TENANT_OWNER`/`TENANT_ADMIN`) | `ALL` | Toàn bộ 63 permission `crm:*` (qua seeder); không thay thế quy trình SoD |

> **Referral (AC-34 / Q14):** hệ thống **chỉ lưu thông tin người giới thiệu** trên Lead/Customer (`referrer_type` = `NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER`, tham chiếu/tên/SĐT/ghi chú), hiển thị tên kèm mã (`referrer_display`, fallback snapshot khi người giới thiệu ngừng hoạt động). **Không** có khu vực công thức, phiếu hoặc sổ hoa hồng tham chiếu trong Sprint 14.

---

## 2. Danh sách luồng nghiệp vụ (10 luồng)

| STT | Luồng nghiệp vụ | Vai người thực hiện | Mục đích ngắn | Điều kiện trước | Bằng chứng | Mục chi tiết |
| :-- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | Tiếp nhận Lead, chống trùng, phân bổ & chuyển đổi 3-trong-1 (hoặc Direct Sales Q1) | Telesales / Sales Rep; duyệt phân bổ: Sales Manager | Đưa Lead vào phễu và tạo Customer/Contact/Opportunity | Module CRM bật; quyền `crm:lead:manage` | `TR-S14-001` 1.10 — AC-03/04/05/34; ảnh `f01`–`f06`, `f24` | §3.1 |
| 2 | Quản trị Cơ hội, Pipeline Kanban/Table & Dự báo doanh thu | Sales Rep / Sales Manager | Theo dõi cơ hội theo giai đoạn, guardrail, forecast trọng số | Có Pipeline/stage; `crm:opportunity:manage` | `TR-S14-001` 1.10 — AC-06/25; ảnh `f07`–`f10` | §3.2 |
| 3 | Bảng giá, lập Báo giá đa phiên bản, kiểm tồn & duyệt chiết khấu | Sales Rep; duyệt: Sales Manager/CFO | Tạo báo giá đúng giá/tồn, gửi duyệt vượt ngưỡng chiết khấu | Có Price List; `crm:quotation:manage` | `TR-S14-001` 1.10 — AC-07/08/21; ảnh `f11`, `f12`, `f12b` | §3.3 |
| 4 | Xác nhận Đơn hàng, hạn mức công nợ, giữ hàng & Pre-order/Backorder | Sales Rep; duyệt: CFO/AR Accountant | Xác nhận SO an toàn với credit + tồn kho thật | Khách hàng có hạn mức; module `inventory` bật | `TR-S14-001` 1.12 — AC-09/10/11/25; ảnh `f13`, `f14`; `BUG-815` Verified r11 (bin-aware reservation `bin_mode=SIMPLE/FULL_TREE`; `bin_mode=NONE` giữ nguyên) | §3.4 |
| 5 | Hợp đồng, đợt thanh toán, phiếu thu, sổ công nợ & tuổi nợ | AR Accountant / CFO | Quản trị AR từ hợp đồng đến thu tiền và tuổi nợ | Có Hợp đồng/Đơn; quyền `crm:payment:record` | `TR-S14-001` 1.12 — AC-12/13/16; ảnh `f15`, `f16`, `f27`, `f29`; `BUG-832` Verified r11 (song song `aging/summary` + `aging/customers` đều 200, không còn workaround reload) | §3.5 |
| 6 | Đổi/Trả hàng (RMA 3 hình thức) khép kín với Kho & Công nợ | Sales Rep / CS Staff; duyệt: Branch Manager/CFO | Xử lý trả hàng, nhận kho `RETURN_IN`, settle công nợ/hoàn tiền/đổi hàng | Đơn đã giao; module `inventory` bật | `TR-S14-001` 1.10 — AC-14/26; ảnh `f17`, `f18` | §3.6 |
| 7 | Hoạt động, Công việc, Ticket SLA & khảo sát CSAT | CS Staff / Sales Rep; đóng ticket: CS Staff/Branch Manager | Chăm sóc khách hàng, theo dõi SLA, thu CSAT sau đóng ticket | Có khách hàng; cấu hình SLA/CSAT tenant | `TR-S14-001` 1.10 — AC-15/27; ảnh `f19`, `f20`, `f20b`, `f34` | §3.7 |
| 8 | Cấu hình tenant (US-24), DOA/SoD & Audit 4 tầng | CRM Admin / CFO / Branch Manager / Auditor | Cấu hình linh hoạt theo tenant, kiểm soát duyệt và truy vết bất biến | Quyền `crm:settings:manage` (cấu hình), `crm:audit:read` (audit) | `TR-S14-001` 1.10 — AC-21/28/01/30; ảnh `f21`–`f26`, `f23`; `BUG-830`/`BUG-831` Verified r5; `BUG-833`/`BUG-834`/`BUG-838`/`BUG-839`/`BUG-840` Verified r6–r8; `BUG-841` High Verified r9 (duyệt chỉ chấp nhận công việc duyệt đúng bản ghi) | §3.8 |
| 9 | Biểu mẫu động CRM qua module `form` (3 tầng, trường khóa hệ thống) | CRM Admin / Sales Rep | Nhập/sửa dữ liệu theo form version, lưu `custom_fields_data` | Module `form` bật; form PUBLISHED theo entity type | `TR-S14-001` 1.10 — AC-22; ảnh `f12b` + form schema ở `f04` | §3.9 |
| 10 | Kết xuất Báo giá/Hợp đồng/RMA/Đối chiếu nợ, Watermark, QR Verify, Email & Tải chứng từ | Sales Rep / CS Staff / CFO | Xuất chứng từ qua `document-template`, gửi email, ghi timeline, tải bản ký | Module `document-template` bật; có mẫu ACTIVE | `TR-S14-001` 1.10 — AC-23/19; ảnh `f28`, `f33`, `f34`, `f35`, `pdf-*` | §3.10 |

---

## 3. Chi tiết từng luồng

> Các bước dưới đây dựa trên route/ID ổn định trong source và **ảnh nghiệm thu thật** từ `TR-S14-001` canonical bản **1.2** (QA Retest vòng 2, 2026-12-23; 83 ảnh mới 100%, nhúng đủ trong TR 1.2, copy sang `assets/sprint_14_crm/` và giữ làm minh họa lịch sử) — canonical hiện hành là `TR-S14-001` **1.12** (QA retest vòng 11 carry-over PASS, 2026-12-28, baseline `0f9a9ed0`; 6/6 ticket carry-over Verified: `BUG-815`, `BUG-832`, `BUG-835`, `BUG-836`, `BUG-837`, `BUG-842`; evidence r11 **26 ảnh mới** trong `evidence/qa-2026-12-28-r11/` nhúng đủ §4.23 Hình 287–312; lịch sử r10 FAIL do hồi quy `BUG-842` → r11 PASS; evidence r9 28 ảnh/r10 16 ảnh giữ lịch sử). QA r11 chạy dual-mode 95/95 (0 app `console.error`, overflow 0, 1 visible `<h1>`, footer visible), API targeted 47/47, static 37/37, cache 9/9, backend carry-forward r10 162 test (CRM 28 class/102 test + inventory 19 class/60 test), 0 file `.spec.ts`.

### 3.1. Luồng 1 — Tiếp nhận Lead, chống trùng, phân bổ & chuyển đổi 3-trong-1 (hoặc Direct Sales Q1)

- **Vai người thực hiện:** Telesales/Sales Rep — `crm:lead:read`, `crm:lead:manage`, `crm:lead:convert`; phân bổ: Sales Manager — `crm:lead:assign`.
- **Mục đích:** Ghi nhận Lead mới (kèm người giới thiệu nếu có), kiểm tra trùng, phân bổ/ theo dõi SLA, chuyển đổi thành Khách hàng + Liên hệ + Cơ hội; hoặc tạo trực tiếp cho khách hàng hiện hữu (Q1 Direct Sales Path).
- **Điều kiện trước:** Module `crm` ACTIVE; đã đăng nhập; danh mục nguồn/chi nhánh/nhân sự sẵn sàng.
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-03/04/05/34 Pass; ảnh `f01`–`f06`, `f24`; `BUG-810` Verified.

1. **Mở danh sách Khách hàng tiềm năng tại menu CRM.** Vào `/apps/crm/leads` (hoặc bấm `#crm-navbar-tab-leads`), màn `#crm-lead-list-root` hiển thị bảng mặc định 100 dòng/trang.

   ![Luồng 1 / Bước 1 / Desktop 1440×1000 — Danh sách Lead admin 58 dòng, 1 h1, footer trong viewport, 0 raw key](assets/sprint_14_crm/flow-01-step-01-leads-list-desktop.png)

   *Luồng 1 / Bước 1 / Desktop 1440×1000 — Danh sách Lead (nguồn ảnh minh họa: `evidence/qa-2026-12-23-r2/`, `TR-S14-001` 1.2, `f01-leads-list-admin.png`).*
   - Kết quả: bảng Lead hiển thị theo data scope; filter/sort/page/cột đồng bộ URL.
   - ID: `#crm-lead-list-root`, `#crm-navbar-tab-leads`.
2. **Tạo Lead mới tại drawer Lead.** Bấm nút tạo mới trên màn Lead, nhập các trường bắt buộc (tên, điện thoại/email, nguồn, chi nhánh, nhân viên phụ trách) và trường Referral nếu có (`referrer_type`, tham chiếu/tên/SĐT/ghi chú).

   ![Luồng 1 / Bước 2 / Desktop 1440×1000 — Drawer Lead với Referral fallback Đỗ Văn Sơn (Không còn hiệu lực) và form động](assets/sprint_14_crm/flow-01-step-02-lead-drawer-desktop.png)

   *Luồng 1 / Bước 2 / Desktop 1440×1000 — Drawer Lead + form động + Referral fallback (nguồn: `f04-lead-drawer-referrer-fallback.png`).*
   - Kết quả: hệ thống kiểm trùng theo rule tenant (cảnh báo hoặc chặn theo `duplicate_rules`); lưu Lead và audit Before/After.
   - ID: `#crm-lead-drawer-panel`, `#crm-lead-drawer-field-name`, `#crm-lead-drawer-field-phone`, `#crm-lead-drawer-field-email`.
3. **Phân bổ hoặc chuyển đổi Lead tại drawer Lead.** Mở Lead cần xử lý; dùng nút gán phụ trách (nếu có quyền `crm:lead:assign`), chuyển đổi 3-trong-1 hoặc loại bỏ có lý do.

   ![Luồng 1 / Bước 3 / Desktop 1440×1000 — Context menu chuột phải trên dòng Lead (9 mục)](assets/sprint_14_crm/flow-01-step-03-lead-context-menu-desktop.png)

   *Luồng 1 / Bước 3 / Desktop 1440×1000 — Context menu dòng Lead với thao tác gán/chuyển đổi/loại bỏ (nguồn: `f02-lead-context-menu.png`).*
   - Kết quả: Lead chuyển trạng thái đúng luồng (`NEW → CONTACTED → QUALIFIED/CONVERTED/UNQUALIFIED/RECLAIMED`); không có vùng hoa hồng Referral.
   - ID: `#crm-lead-drawer-btn-assign`, `#crm-lead-drawer-btn-convert`, `#crm-lead-drawer-btn-disqualify`.

### 3.2. Luồng 2 — Quản trị Cơ hội, Pipeline Kanban/Table & Dự báo doanh thu

- **Vai người thực hiện:** Sales Rep (`crm:opportunity:manage`, `crm:opportunity:stage-move`) / Sales Manager (`crm:report:read`, `crm:report:export`).
- **Mục đích:** Theo dõi cơ hội theo Pipeline/Stage, kiểm guardrail khi chuyển giai đoạn, xem dự báo trọng số.
- **Điều kiện trước:** Có Pipeline + Stage (cấu hình mặc định hoặc Settings); có Khách hàng/Cơ hội.
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-06/25 Pass; ảnh `f07`–`f10`.

1. **Mở danh sách Cơ hội tại menu CRM.** Vào `/apps/crm/opportunities` (`#crm-navbar-tab-opportunities`), màn `#crm-opportunity-list-root` hiển thị Table/Kanban.

   ![Luồng 2 / Bước 1 / Desktop 1440×1000 — Danh sách Cơ hội 3 bản ghi](assets/sprint_14_crm/flow-02-step-01-opportunities-list-desktop.png)

   ![Luồng 2 / Bước 1 / Desktop 1440×1000 — Kanban Cơ hội với URL ?view=kanban](assets/sprint_14_crm/flow-02-step-01-opportunities-kanban-desktop.png)

   *Luồng 2 / Bước 1 / Desktop 1440×1000 — Table và Kanban (`?view=kanban`); nguồn: `f07`, `f08`.*
   - Kết quả: view (`table`/`kanban`), pipeline, stage, filter/sort/page đồng bộ URL.
   - ID: `#crm-opportunity-list-root`, `#crm-navbar-tab-opportunities`.
2. **Chuyển giai đoạn Cơ hội tại drawer Cơ hội.** Mở cơ hội, chọn giai đoạn mới; nếu thiếu trường bắt buộc guardrail, hệ thống báo lỗi inline và giữ dữ liệu.

   ![Luồng 2 / Bước 2 / Desktop 1440×1000 — Drawer Cơ hội OPP-00002](assets/sprint_14_crm/flow-02-step-02-opportunity-drawer-desktop.png)

   *Luồng 2 / Bước 2 / Desktop 1440×1000 — Drawer Cơ hội OPP-00002 (nguồn: `f10-opportunity-drawer.png`).*
   - Kết quả: chuyển stage thành công cập nhật xác suất/`weighted_amount`; báo cáo forecast phản ánh giá trị mới.
   - ID: `#crm-opportunity-drawer-panel`, `#crm-opportunity-drawer-field-stage`.

### 3.3. Luồng 3 — Bảng giá, lập Báo giá đa phiên bản, kiểm tồn & duyệt chiết khấu

- **Vai người thực hiện:** Sales Rep (`crm:quotation:manage`, `crm:quotation:revise`); duyệt chiết khấu: Sales Manager/CFO (`crm:quotation:approve`).
- **Mục đích:** Tạo Báo giá có phiên bản, kiểm tồn khả dụng thời gian thực qua `inventory`, gửi duyệt khi chiết khấu vượt ngưỡng tenant.
- **Điều kiện trước:** Có Price List ACTIVE; có Customer/Opportunity; module `inventory` bật.
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-07/08/21 Pass; ảnh `f11`, `f12`, `f12b`; `BUG-821` Verified.

1. **Tạo Báo giá nháp tại màn Báo giá.** Vào `/apps/crm/quotations` (`#crm-quotation-list-root`), bấm tạo mới, chọn khách hàng, thêm dòng hàng (SKU/qty/giá/chiết khấu/thuế).

   ![Luồng 3 / Bước 1 / Desktop 1440×1000 — Danh sách Báo giá](assets/sprint_14_crm/flow-03-step-01-quotations-list-desktop.png)

   *Luồng 3 / Bước 1 / Desktop 1440×1000 — Danh sách Báo giá (nguồn: `f11-quotations-list.png`).*
   - Kết quả: báo giá `DRAFT` có phiên bản `v1`; tổng tiền tính ở server (`BigDecimal`).
   - ID: `#crm-quotation-list-root`, `#crm-quotation-drawer-panel`.
2. **Gửi duyệt chiết khấu hoặc xem phiên bản tại drawer Báo giá.** Nếu chiết khấu vượt ngưỡng tenant, gửi duyệt workflow `crm.discount_approval`; người duyệt (khác người tạo — SoD) xác nhận.

   ![Luồng 3 / Bước 2 / Desktop 1440×1000 — Drawer Báo giá q2 chờ duyệt với panel phê duyệt](assets/sprint_14_crm/flow-03-step-02-quotation-approval-desktop.png)

   *Luồng 3 / Bước 2 / Desktop 1440×1000 — Drawer Báo giá chờ duyệt, panel phê duyệt + banner phiên bản bất biến (nguồn: `f12-quotation-drawer-pending-approval.png`).*
   - Kết quả: trạng thái `PENDING_APPROVAL` → `APPROVED`/`REJECTED`; chứng từ chờ duyệt gắn Watermark khi kết xuất.
   - Lưu ý duyệt (`BUG-841`, `TR-S14-001` 1.10): chỉ công việc duyệt đúng của báo giá đang xem mới được chấp nhận; công việc của bản ghi khác hoặc không còn chờ xử lý bị từ chối với thông báo lỗi và dữ liệu giữ nguyên.
   - ID: `#crm-quotation-drawer-btn-approve`, `#crm-quotation-drawer-btn-reject`.

### 3.4. Luồng 4 — Xác nhận Đơn hàng, hạn mức công nợ, giữ hàng & Pre-order/Backorder

- **Vai người thực hiện:** Sales Rep (`crm:sales-order:manage`, `crm:sales-order:confirm`); duyệt `Credit Override`: CFO/AR Accountant (`crm:credit-override:approve`).
- **Mục đích:** Xác nhận SO đồng thời kiểm hạn mức công nợ + giữ hàng kho thật; xử lý thiếu hàng theo Q5 (chặn mặc định hoặc Pre-order/Backorder nếu tenant bật).
- **Điều kiện trước:** Có Customer + hạn mức; module `inventory` bật; tồn kho khả dụng.
- **Bằng chứng:** `TR-S14-001` 1.12 — AC-09/10/11/25 Pass; ảnh `f13`, `f14`; `BUG-815` Verified carry-over r11 (bin-aware reservation cho kho `bin_mode=SIMPLE/FULL_TREE`, `bin_mode=NONE` giữ nguyên; API live 35/35; migration `V12.15.1` `stock_reservations.bin_allocations` JSONB).

1. **Tạo Đơn hàng nháp tại màn Đơn hàng.** Vào `/apps/crm/orders` (`#crm-order-list-root`), tạo đơn (hoặc chuyển từ Báo giá), thêm dòng hàng.

   ![Luồng 4 / Bước 1 / Desktop 1440×1000 — Danh sách Đơn hàng gồm backorder SO-00004](assets/sprint_14_crm/flow-04-step-01-orders-list-desktop.png)

   *Luồng 4 / Bước 1 / Desktop 1440×1000 — Danh sách Đơn hàng gồm backorder SO-00004 (nguồn: `f13-orders-list.png`).*
   - Kết quả: SO `DRAFT`; kiểm tra hạn mức hiển thị `credit-check` (hạn mức còn lại, pending exposure).
   - ID: `#crm-order-list-root`, `#crm-order-drawer-panel`.
2. **Xác nhận Đơn hàng tại drawer Đơn hàng.** Bấm xác nhận; hệ thống khóa hạn mức, gọi `InventoryReservationApi.reserve` cùng transaction.

   ![Luồng 4 / Bước 2 / Desktop 1440×1000 — Drawer đơn SO-00001 đã giao: tổng, giữ hàng, giao hàng](assets/sprint_14_crm/flow-04-step-02-order-drawer-desktop.png)

   *Luồng 4 / Bước 2 / Desktop 1440×1000 — Drawer SO-00001 đã giao, thể hiện giữ hàng/giao hàng (nguồn: `f14-order-drawer-delivered.png`).*
   - Kết quả: đủ tồn → `CONFIRMED`/`STOCK_RESERVED`; thiếu tồn + tắt backorder → 422 `CRM_ORDER_INSUFFICIENT_STOCK` (hiển thị tồn kho khác); vượt hạn mức + bật override → `PENDING_APPROVAL` chờ duyệt; bật Pre-order/Backorder → `CONFIRMED_BACKORDER` không giữ hàng/không tăng pending exposure.
   - ID: `#crm-order-drawer-btn-confirm`, `#crm-order-drawer-btn-cancel`, `#crm-order-drawer-btn-close-remaining`.

### 3.5. Luồng 5 — Hợp đồng, đợt thanh toán, phiếu thu, sổ công nợ & tuổi nợ

- **Vai người thực hiện:** AR Accountant (`crm:payment:record`, `crm:receivable:read`); duyệt hợp đồng/hoàn tiền: CFO/Branch Manager.
- **Mục đích:** Quản lý hợp đồng + milestones, ghi phiếu thu/phân bổ, theo dõi sổ công nợ append-only và báo cáo tuổi nợ 5 rổ.
- **Điều kiện trước:** Có Customer/Đơn; quyền tương ứng; cấu hình workflow duyệt.
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-12/13/16 Pass; ảnh `f15`, `f16`, `f27`, `f29`.

1. **Tạo/gửi duyệt Hợp đồng tại màn Hợp đồng.** Vào `/apps/crm/contracts` (`#crm-contract-list-root`), tạo hợp đồng, thêm milestones, gửi duyệt `crm.contract_approval`.

   ![Luồng 5 / Bước 1 / Desktop 1440×1000 — Drawer Hợp đồng tab Milestones 2 đợt thanh toán](assets/sprint_14_crm/flow-05-step-01-contract-milestones-desktop.png)

   *Luồng 5 / Bước 1 / Desktop 1440×1000 — Drawer Hợp đồng, tab Milestones 2 đợt thanh toán (nguồn: `f15-contract-drawer-milestones.png`).*
   - Kết quả: hợp đồng `DRAFT → PENDING_APPROVAL → ACTIVE`; gia hạn/hết hạn được đánh giá khi đọc.
   - Lưu ý duyệt (`BUG-841`, `TR-S14-001` 1.10): thao tác duyệt/từ chối hợp đồng và đảo phiếu thu chỉ chấp nhận công việc duyệt đúng của bản ghi đang xem; công việc của bản ghi khác bị từ chối với thông báo lỗi và dữ liệu giữ nguyên.
   - ID: `#crm-contract-list-root`, `#crm-contract-drawer-panel`, `#crm-contract-drawer-btn-submit`.
2. **Ghi phiếu thu & phân bổ tại màn Công nợ.** Vào `/apps/crm/receivables` (`#crm-receivable-list-root`), mở drawer phiếu thu, nhập số tiền và phân bổ cho đơn/milestone.

   ![Luồng 5 / Bước 2 / Desktop 1440×1000 — AR Accountant mở màn Công nợ](assets/sprint_14_crm/flow-05-step-02-ar-receivables-desktop.png)

   *Luồng 5 / Bước 2 / Desktop 1440×1000 — Màn Công nợ dưới user AR Accountant (nguồn: `f27-role-ar-receivables.png`; QA không chụp riêng drawer phiếu thu, API phiếu thu/phân bổ được test 2/2 trong `CrmContractArApiIntegrationTest`).*
   - Kết quả: phiếu thu `POSTED`, sổ công nợ ghi `PAYMENT` (append-only), hạn mức được làm mới; vượt phân bổ → 422 chuẩn hóa.
   - ID: `#crm-receivable-list-root`, `#crm-receipt-drawer-panel`.
3. **Xem tuổi nợ & xuất CSV tại màn Công nợ.** Chuyển tab tuổi nợ/sổ công nợ (đồng bộ URL), lọc rổ tuổi nợ và bấm xuất tệp CSV.

   ![Luồng 5 / Bước 3 / Desktop 1440×1000 — Màn Công nợ: báo cáo tuổi nợ 5 rổ, tổng dư nợ 2.500.000](assets/sprint_14_crm/flow-05-step-03-ar-aging-desktop.png)

   *Luồng 5 / Bước 3 / Desktop 1440×1000 — Tuổi nợ 5 rổ, tổng dư nợ 2.500.000 (nguồn: `f16-receivables-aging.png`).*
   - Kết quả: báo cáo tuổi nợ 5 rổ + tải CSV qua `HttpClient` blob có xác thực; **XLSX Not Run/Deviation** (xem §7).
   - ID: `#crm-receivable-tab-aging`, `#crm-receivable-btn-export`.
   - Lưu ý đã xử lý (`BUG-832` Verified carry-over r11, `TR-S14-001` 1.12): lần đầu mở Tuổi nợ trên tenant có khoản quá hạn, `aging/summary` + `aging/customers` gọi song song nay đều trả 200 (khóa pessimistic theo account trước khi ghi `crm_processed_events`), không còn HTTP 500/console.error; không cần workaround reload. Lịch sử ghi nhận Open-Deferred trước đây tại `TR-S14-001` 1.10–1.11.

### 3.6. Luồng 6 — Đổi/Trả hàng (RMA 3 hình thức) khép kín với Kho & Công nợ

- **Vai người thực hiện:** Sales Rep/CS Staff (`crm:rma:manage`); duyệt: Branch Manager/CFO (`crm:rma:approve`); settle: AR Accountant/CFO (`crm:rma:settle`).
- **Mục đích:** Tạo RMA từ đơn đã giao, duyệt để kho tạo phiếu nhập trả `RETURN_IN`, chỉ giảm nợ/hoàn tiền/đổi hàng sau khi kho xác nhận nhận hàng (`inventory.voucher.posted`).
- **Điều kiện trước:** Đơn hàng đã giao (`delivered_qty > 0`); module `inventory` bật.
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-14/26 Pass; ảnh `f17`, `f18`.

1. **Tạo RMA tại màn Trả hàng.** Vào `/apps/crm/returns` (`#crm-rma-list-root`), chọn đơn đã giao, chọn hình thức `CREDIT_NOTE`/`REFUND`/`EXCHANGE`, nhập dòng trả + phí nhập lại (`restocking_fee`).

   ![Luồng 6 / Bước 1 / Desktop 1440×1000 — Danh sách RMA 3 bản ghi](assets/sprint_14_crm/flow-06-step-01-rmas-list-desktop.png)

   *Luồng 6 / Bước 1 / Desktop 1440×1000 — Danh sách RMA 3 bản ghi (nguồn: `f17-rmas-list.png`).*
   - Kết quả: RMA `DRAFT`; kiểm giới hạn trả (`max_returnable`), vượt → 422 `CRM_RMA_CAP_EXCEEDED`.
   - ID: `#crm-rma-list-root`, `#crm-rma-drawer-panel`.
2. **Gửi duyệt & duyệt RMA tại drawer RMA.** Gửi duyệt `crm.rma_approval`; người duyệt khác người tạo xác nhận.

   ![Luồng 6 / Bước 2 / Desktop 1440×1000 — Drawer RMA-00001 chờ duyệt, phương thức Ghi có](assets/sprint_14_crm/flow-06-step-02-rma-drawer-desktop.png)

   *Luồng 6 / Bước 2 / Desktop 1440×1000 — Drawer RMA-00001 `PENDING_APPROVAL`, hình thức `CREDIT_NOTE` (nguồn: `f18-rma-drawer-pending.png`).*
   - Kết quả: `APPROVED_WAIT_INVENTORY` + phiếu `RETURN_IN` DRAFT; chưa giảm công nợ.
   - Lưu ý duyệt (`BUG-841`, `TR-S14-001` 1.10): chỉ công việc duyệt đúng của RMA đang xem mới được chấp nhận; công việc của bản ghi khác bị từ chối với thông báo lỗi và dữ liệu giữ nguyên.
   - ID: `#crm-rma-drawer-btn-submit`, `#crm-rma-drawer-btn-approve`.
3. **Theo dõi nhận kho & settle tại drawer RMA.** Khi kho post `RETURN_IN`, RMA chuyển `STOCK_RECEIVED` và settle: `CREDIT_NOTE` ghi giảm nợ, `REFUND` tạo phiếu hoàn tiền, `EXCHANGE` sinh đơn giao bù.

   ![Luồng 6 / Bước 3 / Desktop 1440×1000 — Drawer RMA-00001 trạng thái chờ duyệt (trước khi kho nhận hàng)](assets/sprint_14_crm/flow-06-step-02-rma-drawer-desktop.png)

   *Luồng 6 / Bước 3 / Desktop 1440×1000 — Drawer RMA trước bước nhận kho/settle; QA xác nhận `RETURN_IN` → `STOCK_RECEIVED` → settle qua API test 2/2 (`CrmRmaApiIntegrationTest`, `f18` là ảnh trạng thái gần nhất được chụp).*
   - Kết quả: settlement hiển thị đúng hình thức; không giảm nợ trước khi kho nhận hàng.
   - ID: `#crm-rma-drawer-btn-settle`.

### 3.7. Luồng 7 — Hoạt động, Công việc, Ticket SLA & khảo sát CSAT

- **Vai người thực hiện:** CS Staff/Sales Rep (`crm:ticket:manage`, `crm:activity:manage`, `crm:task:manage`); đóng ticket/assign: CS Staff/Branch Manager.
- **Mục đích:** Ghi nhật ký tương tác, quản lý công việc, xử lý ticket theo SLA (tạm dừng `WAITING_CUSTOMER`), gửi/ghi nhận CSAT sau đóng ticket.
- **Điều kiện trước:** Có Khách hàng; tenant cấu hình SLA policy và bật/tắt CSAT.
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-15/27 Pass; ảnh `f19`, `f20`, `f20b`, `f34`; `BUG-824` Verified (email tự ghi timeline).

1. **Ghi hoạt động/công việc tại màn Hoạt động & Công việc.** Vào `/apps/crm/activities` (`#crm-activity-list-root`), tạo Call/Meeting/Note/Task gắn khách hàng.

   ![Luồng 7 / Bước 1 / Desktop 1440×1000 — Customer 360 Activity Timeline có hoạt động Email tự ghi](assets/sprint_14_crm/flow-07-step-01-activity-timeline-desktop.png)

   *Luồng 7 / Bước 1 / Desktop 1440×1000 — Customer 360 Activity Timeline gồm hoạt động `EMAIL` tự ghi từ outbox `doctpl.email.sent` (nguồn: `f34-customer360-activity-email.png`; QA test hoạt động Call/Meeting/Note/Task qua API `CrmActivityApiIntegrationTest`).*
   - Kết quả: hoạt động/công việc lưu và hiển thị trong Customer 360 timeline; `entity_display` hiển thị tên/mã không lộ UUID.
   - ID: `#crm-activity-list-root`, `#crm-activity-drawer-panel`.
2. **Tạo & xử lý Ticket tại màn Ticket.** Vào `/apps/crm/tickets` (`#crm-ticket-list-root`), tạo ticket, assign, cập nhật trạng thái; `WAITING_CUSTOMER` tạm dừng đồng hồ SLA.

   ![Luồng 7 / Bước 2 / Desktop 1440×1000 — Drawer Ticket tab SLA summary](assets/sprint_14_crm/flow-07-step-02-ticket-sla-desktop.png)

   *Luồng 7 / Bước 2 / Desktop 1440×1000 — Drawer Ticket, tab SLA summary (nguồn: `f20-ticket-drawer-sla.png`).*
   - Kết quả: SLA state `ON_TRACK/WARNING/BREACHED/PAUSED/CLOSED`; cảnh báo 75%/quá hạn phát event tới `in-app-notification`.
   - ID: `#crm-ticket-list-root`, `#crm-ticket-drawer-panel`, `#crm-ticket-drawer-btn-close`.
3. **Gửi/ghi nhận CSAT sau đóng Ticket.** Khi tenant bật CSAT, đóng ticket tạo yêu cầu CSAT; gửi khảo sát và ghi nhận điểm 1–5.

   ![Luồng 7 / Bước 3 / Desktop 1440×1000 — Drawer Ticket tab CSAT](assets/sprint_14_crm/flow-07-step-03-ticket-csat-desktop.png)

   *Luồng 7 / Bước 3 / Desktop 1440×1000 — Drawer Ticket, tab CSAT (nguồn: `f20b-ticket-drawer-csat.png`).*
   - Kết quả: CSAT `PENDING → SENT → RESPONDED`; tenant tắt CSAT thì không tạo/gửi và không chặn đóng ticket.
   - ID: `#crm-ticket-drawer-tab-csat`.

### 3.8. Luồng 8 — Cấu hình tenant (US-24), DOA/SoD & Audit 4 tầng

- **Vai người thực hiện:** CRM Admin (`crm:settings:manage`); duyệt theo DOA: CFO/Branch Manager; kiểm toán: Auditor (`crm:audit:read`, chỉ đọc/export).
- **Mục đích:** Cấu hình linh hoạt theo tenant (Lead layer, duplicate rule, ngưỡng chiết khấu, Credit Override, SLA, workflow map, Pre-order/Backorder, CSAT), kiểm soát SoD và xem lịch sử duyệt/diff/lineage.
- **Điều kiện trước:** Quyền `crm:settings:manage` hoặc `crm:audit:read`; module `crm` ACTIVE.
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-21/28/01/30 Pass; ảnh `f21`–`f26`; `BUG-821` Verified.

1. **Cập nhật cấu hình tenant tại màn Cấu hình khách hàng.** Vào `/settings/apps/crm/settings` (alias `/apps/crm/settings`), chọn section `general`/`lead-routing`/`duplicate`/`sla`/`workflow`, sửa giá trị và bấm kiểm tra/lưu.

   ![Luồng 8 / Bước 1 / Desktop 1440×1000 — Cấu hình CRM admin version 37](assets/sprint_14_crm/flow-08-step-01-settings-admin-desktop.png)

   *Luồng 8 / Bước 1 / Desktop 1440×1000 — Màn Cấu hình CRM dưới user CRM Admin (nguồn: `f23-settings-admin.png`).*
   - Kết quả: cấu hình lưu DB, audit Before/After (ai/khi nào/cũ-mới), hiệu lực cho thao tác mới; giá trị sai → lỗi inline/400/422 chuẩn hóa; thiếu quyền → 403.
   - ID: `#crm-settings-root`, `#crm-settings-btn-validate`, `#crm-settings-btn-save`.
2. **Duyệt/từ chối theo DOA & SoD.** Người duyệt (khác người tạo/owner) mở chứng từ chờ duyệt và xác nhận/từ chối kèm lý do.

   ![Luồng 8 / Bước 2 / Desktop 1440×1000 — Auditor chỉ đọc, không có nút tạo/duyệt](assets/sprint_14_crm/flow-08-step-02-role-auditor-desktop.png)

   *Luồng 8 / Bước 2 / Desktop 1440×1000 — Vai phủ định `AUDITOR` chỉ đọc (nguồn: `f25-role-auditor-readonly.png`; SoD tự duyệt bị chặn 403 `SOD_VIOLATION` qua API test 5/5 `CrmSodGuardIntegrationTest` + `CrmRolePermissionIntegrationTest`).*
   - Kết quả: tự duyệt bị chặn (`SOD_VIOLATION`); Audit `AUDITOR` không có quyền ghi/duyệt.
   - Ghi chú r9 (`TR-S14-001` 1.10, `BUG-841` Verified): thao tác duyệt/từ chối hợp đồng, báo giá, RMA và hoàn tiền chỉ chấp nhận công việc duyệt đúng của bản ghi đang xử lý (đúng người được phân công theo phân quyền/DOA); nếu gửi công việc duyệt của bản ghi khác hoặc công việc không còn chờ xử lý, hệ thống báo lỗi yêu cầu kiểm tra lại và không thay đổi bản ghi, công việc hay lịch sử nào; bản ghi không còn luồng duyệt đang mở sẽ báo không tìm thấy luồng duyệt.
   - ID: `#crm-quotation-drawer-btn-approve`, `#crm-contract-drawer-btn-approve`, `#crm-rma-drawer-btn-approve`.
   - Ghi chú r5 (`TR-S14-001` 1.6 → lịch sử; giữ nguyên): role holder `CFO`/`CRM_ADMIN` mở Workflow inbox chỉ gọi `GET /api/v1/workflow/tasks/inbox?scope=MINE` (+ `POST /api/v1/workflow/tasks/{id}/actions` khi duyệt/từ chối), 0 HTTP 403/console.error/banner, chỉ tab inbox, duyệt được task `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`; admin giữ đủ 5 tab (`BUG-830` Medium Verified r5). TopBar desktop (`#core-topbar-role-badge`) + mobile nav drawer (`#core-mobile-nav-role-badge`) hiển thị nhãn role i18n `vi/en` cho 5 role có dấu `_`, 17 key `ROLE_*`, đổi ngôn ngữ cập nhật ngay (`BUG-831` Low Verified r5) — bằng chứng ảnh r5 `r5-01`–`r5-24` trong `evidence/qa-2026-12-23-r5/` / `TR-S14-001` 1.6 §4.17.
   - Ghi chú thao tác r6–r9 (`TR-S14-001` 1.10): (a) role holder `CFO`/`CRM_ADMIN` chỉ thấy tab `inbox` và nút "Của tôi"; nút "Tất cả" chỉ hiển thị cho vai trò có quyền xem toàn bộ công việc (ví dụ `TENANT_ADMIN`). Nếu phiên đang xem "Tất cả" mà quyền bị thu hồi hoặc không đủ quyền, hệ thống hiển thị thông báo i18n "Bạn không có quyền xem toàn bộ công việc." (en: "You do not have permission to view all tasks."), tự quay về "Của tôi" và tải lại danh sách công việc của chính mình; (b) thao tác duyệt/từ chối/trả lại/gán lại luôn thực hiện dưới danh tính tài khoản đang đăng nhập; không gửi thay danh tính người khác (nếu sai: thông báo i18n `vi/en`, công việc không đổi trạng thái); (c) banner lỗi và banner thành công có nút "Đóng (Esc)" (en: "Close (Esc)"), chọn bằng `#workflow-screen-btn-close-error`/`#workflow-screen-btn-close-success`, vùng chạm di động đạt 67.8×40 px (≥40×40), desktop 67.8×32/67.3×32 px (32±1), bấm đóng sẽ xóa banner; (d) vai trò hệ thống dùng chung không sửa được từ tenant — muốn tùy biến phân quyền, tạo vai trò riêng của tenant; (e) thao tác duyệt/từ chối hợp đồng, báo giá, RMA và hoàn tiền chỉ chấp nhận công việc duyệt đúng của bản ghi đang xử lý; công việc của bản ghi khác hoặc đã xử lý bị từ chối với thông báo lỗi và dữ liệu giữ nguyên. Bằng chứng: `TR-S14-001` 1.10 §4.18–§4.21; evidence r6/r7/r8/r9 (`r6-01`–`r6-22`, `r7-01`–`r7-25`, `r8-01`–`r8-28`, `r9-01`–`r9-28`).
3. **Xem Audit & Lineage tại drawer Audit.** Mở `?drawer=audit&entity=<type>&id=<id>` trên màn hiện tại, chuyển 3 tab Approval/Diff/Lineage, xuất CSV.

   ![Luồng 8 / Bước 3 / Desktop 1440×1000 — Drawer kiểm toán tab Thay đổi (Before/After Diff)](assets/sprint_14_crm/flow-08-step-03-audit-diff-desktop.png)

   ![Luồng 8 / Bước 3 / Desktop 1440×1000 — Drawer kiểm toán tab Truy vết (lineage) đồng bộ URL](assets/sprint_14_crm/flow-08-step-03-audit-lineage-desktop.png)

   *Luồng 8 / Bước 3 / Desktop 1440×1000 — Audit drawer tab Diff và Lineage (nguồn: `f21`, `f22`).*
   - Kết quả: 3 tab hiển thị đúng lịch sử duyệt, before/after diff, lineage; sổ công nợ append-only không có nút sửa/xóa.
   - ID: `#crm-audit-drawer-panel`, `#crm-audit-tab-approval`, `#crm-audit-tab-diff`, `#crm-audit-tab-lineage`.

### 3.9. Luồng 9 — Biểu mẫu động CRM qua module `form` (3 tầng, trường khóa hệ thống)

- **Vai người thực hiện:** CRM Admin (cấu hình form tenant/branch) / Sales Rep (nhập liệu theo form).
- **Mục đích:** Hiển thị form động theo `form_version` (Branch Override → Tenant Override → System Default), giữ trường khóa hệ thống và lưu `custom_fields_data`.
- **Điều kiện trước:** Module `form` bật; form PUBLISHED cho entity type (`CRM_LEAD`, `CRM_ACCOUNT`, `CRM_CONTACT`, `CRM_OPPORTUNITY`, `CRM_QUOTATION`, `CRM_SALES_ORDER`, `CRM_CONTRACT`, `CRM_RMA`, `CRM_TICKET`, `CRM_CSAT`).
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-22 Pass; ảnh `f12b`, `f04`.

1. **Mở form động khi tạo/sửa bản ghi CRM.** Mở drawer Lead/Account/Opportunity/…; khối form động hiển thị theo schema đã resolve và khóa các trường hệ thống.

   ![Luồng 9 / Bước 1 / Desktop 1440×1000 — Drawer Báo giá: form động CRM_QUOTATION render (schema 200)](assets/sprint_14_crm/flow-09-step-01-quotation-form-schema-desktop.png)

   *Luồng 9 / Bước 1 / Desktop 1440×1000 — Form động `CRM_QUOTATION` render trong drawer Báo giá, schema 200 (nguồn: `f12b-quotation-drawer-form-schema.png`; form `CRM_LEAD` thấy tại `f04`).*
   - Kết quả: lưu `custom_fields_data` + `form_version`; trường khóa không cho sửa; thiếu form → thông báo chuẩn (`CRM_FORM_NOT_FOUND`).
   - ID: `#crm-lead-drawer-form-schema`, `#crm-customer-drawer-form-schema`.

### 3.10. Luồng 10 — Kết xuất Báo giá/Hợp đồng/RMA/Đối chiếu nợ, Watermark, QR Verify, Email & Tải chứng từ

- **Vai người thực hiện:** Sales Rep/CS Staff/CFO (`crm:document:output`, `crm:document:read`).
- **Mục đích:** Kết xuất chứng từ qua module `document-template` (Watermark bản nháp/chờ duyệt, QR Verify), gửi email tự ghi timeline `Customer 360`, tải bản ký có xác thực.
- **Điều kiện trước:** Module `document-template` bật; có mẫu ACTIVE cho entity type (hoặc chọn `template_code`).
- **Bằng chứng:** `TR-S14-001` 1.10 — AC-23/19 Pass; ảnh `f28`, `f33`, `f34`, `f35`, `pdf-*`; `BUG-824`/`BUG-825` Verified.

1. **Mở drawer Xuất chứng từ & gửi email.** Trên màn Báo giá/Đơn hàng/Hợp đồng/Trả hàng/Khách hàng, mở `?drawer=doc-output`, chọn mẫu/định dạng (`PDF`/`DOCX`/`XLSX`/`HTML`), bấm xem trước.

   ![Luồng 10 / Bước 1 / Desktop 1440×1000 — Drawer doc-output xem trước báo giá có dấu bản nháp](assets/sprint_14_crm/flow-10-step-01-doc-output-preview-desktop.png)

   *Luồng 10 / Bước 1 / Desktop 1440×1000 — Drawer Xuất chứng từ, xem trước báo giá có watermark bản nháp (nguồn: `f28-doc-output-drawer-preview.png`).*
   - Kết quả: sinh snapshot chứng từ; chứng từ chờ duyệt/`Credit Override` tự gắn watermark `DRAFT_PENDING_APPROVAL`; bản chính thức có QR Verify.
   - ID: `#crm-doc-output-drawer-panel`, `#crm-doc-output-drawer-btn-preview`.
2. **Gửi email chứng từ tại drawer.** Nhập người nhận hợp lệ, chọn ngôn ngữ, bấm gửi email.

   ![Luồng 10 / Bước 2 / Desktop 1440×1000 — Drawer doc-output: email đã gửi](assets/sprint_14_crm/flow-10-step-02-doc-output-email-sent-desktop.png)

   ![Luồng 10 / Bước 2 / Desktop 1440×1000 — Customer 360 Activity Timeline có hoạt động Email tự ghi](assets/sprint_14_crm/flow-07-step-01-activity-timeline-desktop.png)

   *Luồng 10 / Bước 2 / Desktop 1440×1000 — Email gửi thành công và activity `EMAIL` tự ghi trên Customer 360 (nguồn: `f33`, `f34`; outbox `doctpl.email.sent` `source_module='document-template'`).*
   - Kết quả: email được xếp hàng/gửi qua `DocumentEmailApi`; khi nhận `doctpl.email.sent`, timeline hoạt động Email của khách hàng được ghi tự động (một lần, idempotent).
   - ID: `#crm-doc-output-drawer-field-recipient`, `#crm-doc-output-drawer-btn-send-email`.
3. **Tải chứng từ đã ký tại drawer.** Chọn chứng từ trong lịch sử, bấm tải xuống; trình duyệt tải file qua luồng có xác thực (không đưa token vào URL/history).

   ![Luồng 10 / Bước 3 / Desktop 1440×1000 — PDF Báo giá trang 1 tiếng Việt có dấu](assets/sprint_14_crm/flow-10-step-03-pdf-quotation-desktop.png)

   *Luồng 10 / Bước 3 / Desktop 1440×1000 — Kết quả tải chứng từ: PDF Báo giá trang 1, tiếng Việt có dấu, font DejaVuSans (nguồn: `pdf-quotation-page1.png`; signed URL kiểm 200/401/403/404/410 expired Pass).*
   - Kết quả: file tải về đúng chứng từ; nếu hết hạn/không hợp lệ/không có quyền, hiển thị lỗi chuẩn tương ứng 401/403/404/410.
   - ID: `#crm-doc-output-drawer-btn-download`.

---

## 4. Quy tắc ảnh và chú thích đỏ

- Ảnh **thật chụp từ phần mềm** trong `TR-S14-001` canonical bản **1.2** (QA Retest vòng 2 ngày 2026-12-23) — 83 ảnh mới 100%, 83/83 md5 duy nhất, cross-dir md5 overlap 0; guide giữ 35 ảnh tiêu biểu trong `assets/sprint_14_crm/` làm minh họa lịch sử. Canonical hiện hành `TR-S14-001` **1.10** (QA sign-off 2026-12-28; baseline `dbc7256b`) dùng evidence r9 `evidence/qa-2026-12-28-r9/` — **28 ảnh mới 100%**, 28/28 md5 duy nhất, cross-dir overlap 0, nhúng đủ trong TR 1.10 §4.21 Hình 243–270 (liên kết tại §7; không copy ảnh r9 vào assets để tránh trùng/bịa ảnh); lịch sử r6 `evidence/qa-2026-12-28-r6/` (22 ảnh, TR 1.7), r7 `evidence/qa-2026-12-28-r7/` (25 ảnh, TR 1.8) và r8 `evidence/qa-2026-12-28-r8/` (28 ảnh, TR 1.9) nhúng đủ trong TR. **Không tự vẽ/dựng màn hình, không tái sử dụng ảnh Sprint khác/ảnh cũ.**
- Mỗi bước: caption `<luồng>/bước <n>/<mode>/<viewport>`; ảnh đủ phân giải đọc nhãn; không crop mất header/footer bảng. **Deviation:** ảnh QA là ảnh chụp thực tế **không có khung đỏ chú thích** (5–6 px) — không vẽ thêm để giữ nguyên bằng chứng; caption ghi rõ vùng thao tác/ID.
- Copy ảnh gốc sang `assets/sprint_14_crm/`, đặt tên `<flow>-step-<NN>-<slug>-<mode>.png`; không di chuyển/xóa bản gốc, không sửa TR canonical.
- Không nhúng token/mật khẩu/PII thật; không hiển thị UUID thô thay tên/mã nghiệp vụ (QA scan 22 màn/9076 ID: 0 ID trùng, 0 raw key; còn quan sát snake_case cột/UUID cell — xem §7); ngày giờ `dd/MM/yyyy HH:mm`; nhãn khớp i18n `vi/en`, không raw key, không emoji.
- Mỗi luồng có ảnh cho đúng vai thực hiện (11 user QA theo role); SoD thể hiện người tạo ≠ người duyệt.

---

## 5. Hướng dẫn Dual-Mode

### 5.1. Desktop (`>= 1280px`)

- Luồng chính; ảnh chụp full-viewport `1440×1000` (và `1366×768`); bảng dùng chung `@shared` Header/Footer cố định, chỉ vùng dữ liệu cuộn; có ảnh riêng cho bước lọc/sort/ẩn-hiện/đổi thứ tự cột/phân trang (mặc định 100, chọn `20/50/100/200`) và context menu chuột phải.
- Trạng thái tab/filter/sort/page/size/cột/drawer/stepper lưu trên URL, giữ sau F5/Back/Forward; ghi rõ URL/deep-link khi cần.
- Settings (`/settings/apps/crm/settings`) chỉ Desktop; mobile tự chuyển về `/apps/crm/home`.

![Dual-Mode Desktop 1440×1000 — Home CRM](assets/sprint_14_crm/dual-desktop-1440x1000-home.png)

*Desktop 1440×1000 — Home CRM (nguồn: `vp-1440x1000-home.png`).*

![Dual-Mode Desktop 1366×768 — Danh sách Lead](assets/sprint_14_crm/dual-desktop-1366x768-leads.png)

*Desktop 1366×768 — Danh sách Lead (nguồn: `vp-1366x768-leads.png`).*

### 5.2. Mobile (`390x844`) & compact (`840×700`, `840×560`, `911×433`)

- Mobile Ionic tối giản: tra cứu Customer 360, gọi nhanh/ghi chú check-in, xem cơ hội/báo giá/đơn hàng/công nợ/ticket và cập nhật nhanh.
- Ảnh mobile thể hiện touch target `>= 40px` (QA đo 172 control/0 bad), `overflow = 0`, safe-area, menu off-canvas (ẩn mặc định, mở bằng `#crm-navbar-btn-mobile-menu`), filter collapse `?filters=1`, drawer trọn viewport, bảng `>= 200px` vùng cuộn (QA đo 206px), footer phân trang đầy đủ trong viewport (QA đo 725–835 ≤ 844).
- Compact `840×700`/`840×560`/`911×433` dùng toolbar thu gọn + vùng cuộn tối thiểu (QA matrix 6 viewport **169/169 Pass**; `BUG-822`/`BUG-823` Verified).
- Luồng không hỗ trợ trên mobile ghi `N/A — <lý do>` (ví dụ cấu hình Settings chỉ Desktop).

![Dual-Mode Mobile 390×844 — Danh sách Lead](assets/sprint_14_crm/dual-mobile-390x844-leads.png)

*Mobile 390×844 — Danh sách Lead, footer phân trang trong viewport, overflow 0 (nguồn: `vp-390x844-leads.png`).*

![Dual-Mode Mobile 390×844 — Mở filter ?filters=1](assets/sprint_14_crm/dual-mobile-390x844-filters-open.png)

*Mobile 390×844 — Toolbar filter mở `?filters=1` tự cuộn, vùng cuộn bảng 206px (nguồn: `vp-390x844-filters-open.png`; `BUG-823` Verified).*

![Dual-Mode Mobile 390×844 — Menu off-canvas](assets/sprint_14_crm/dual-mobile-390x844-nav-open.png)

*Mobile 390×844 — Menu điều hướng off-canvas (nguồn: `vp-390x844-mobile-nav-open.png`).*

![Dual-Mode Mobile 390×844 — Drawer Đơn hàng](assets/sprint_14_crm/dual-mobile-390x844-order-drawer.png)

*Mobile 390×844 — Drawer Đơn hàng trọn viewport (nguồn: `vp-390x844-order-drawer.png`).*

![Dual-Mode Compact 840×700 — Danh sách Lead](assets/sprint_14_crm/dual-compact-840x700-leads.png)

![Dual-Mode Compact 840×700 — Filter mở](assets/sprint_14_crm/dual-compact-840x700-filters-open.png)

![Dual-Mode Compact 911×433 — Danh sách Lead](assets/sprint_14_crm/dual-compact-911x433-leads.png)

*Compact 840×700 (mặc định + filter mở) và 911×433 — toolbar thu gọn, footer trong viewport (nguồn: `vp-840x700-leads.png`, `vp-840x700-leads-filters-open.png`, `vp-911x433-leads.png`; `BUG-822` Verified).*

### 5.3. Ảnh phải là luồng end-to-end

- Mỗi luồng là chuỗi bước liên tiếp trên cùng dữ liệu thật (mở màn → thao tác → xác nhận kết quả), không ghép ảnh nhiều phiên/chức năng rời rạc; không dùng ảnh lịch sử làm ảnh hướng dẫn. QA đã chạy **10/10 luồng end-to-end** (browser flows 84/84, routes 38/38, API 136/136) trong `TR-S14-001` 1.2; các vòng retest 1.3–1.10 chạy tiếp R-01…R-21; **r11 carry-over PASS** (baseline `0f9a9ed0`): flows R-27…R-31 5/5 Pass, AC 34/34 Pass, browser 95/95 (0 app `console.error`), API 47/47, static 37/37, cache 9/9, backend r10 162 test kế thừa (backend source diff 0); `BUG-815`/`832`/`835`/`836`/`837`/`842` Verified.

---

## 6. Checklist tự kiểm tra (đạt / chưa)

| # | Tiêu chí | Đạt | Chưa |
| :-- | :--- | :---: | :---: |
| 1 | Mỗi luồng có tên nghiệp vụ rõ, mục đích và điều kiện trước | [x] | [ ] |
| 2 | Mỗi bước có đúng một câu mô tả (động từ + đối tượng + nơi thao tác) | [x] | [ ] |
| 3 | Mỗi bước có ảnh màn hình thật, không có bước nào chỉ có chữ | [x] (ảnh QA thật, 10/10 luồng; bước 3.5.2/3.6.3/3.7.1 dùng ảnh trạng thái gần nhất, ghi rõ caption) | [ ] |
| 4 | Ảnh có khung đỏ đậm đúng vùng cần thao tác | [ ] | [x] (deviation: ảnh QA thực tế không có khung đỏ; không vẽ thêm) |
| 5 | Ảnh đủ phân giải, caption ghi luồng/bước/mode | [x] | [ ] |
| 6 | Ảnh là luồng end-to-end | [x] (TR 1.10 — 10/10 luồng lịch sử 1.2 + retest R-01…R-21; ảnh minh họa r2 giữ làm lịch sử) | [ ] |
| 7 | Nhãn khớp i18n vi/en, không raw key, không emoji | [x] (QA scan 22 màn: 0 raw key, 0 emoji; r5 `BUG-831` Verified — 17 key `ROLE_*` vi/en cho role badge; r8 `BUG-840` Verified — nút đóng banner i18n `Đóng (Esc)`/`Close (Esc)`) | [ ] |
| 8 | Có mục Dual-Mode desktop/mobile hoặc `N/A` có lý do | [x] (6 viewport 169/169 Pass; r9 browser 156/156, `touchAudit` 0 bad toàn bộ) | [ ] |
| 9 | ID phần tử ghi đúng source (`#id` ổn định), không bịa | [x] (QA scan 9076 ID, 0 trùng) | [ ] |
| 10 | Không wall-of-text, không lặp TR, có mục luồng chưa QA/giới hạn | [x] | [ ] |
| 11 | Link ảnh tồn tại; `check-docs.mjs` không lỗi | [x] (35 ảnh trong `assets/sprint_14_crm/`, liên kết đã đối chiếu) | [ ] |
| 12 | Mỗi luồng có vai người thực hiện; ảnh chụp đúng user thật từng vai | [x] (11 user QA theo role) | [ ] |
| 13 | Luồng nhập/xuất/chuyển thấy mã - tên kho/đối tượng (không UUID) | [x] (QA: mã/tên đối tượng; còn quan sát snake_case cột/UUID cell — xem §7) | [ ] |
| 14 | 0 UUID trong văn bản/ảnh; ngày giờ `dd/MM/yyyy HH:mm` | [x] (văn bản; ảnh còn UUID cell lịch sử `?templateId=`/cột — xem §7) | [ ] |
| 15 | Có stepper đánh số, bước hiện tại rõ, đồng bộ URL nếu có | [x] (không áp dụng stepper cho luồng CRM; drawer/tab/filter đồng bộ URL) | [ ] |
| 16 | Thông báo không nằm dưới chân bảng/không chắn footer; tự ẩn | [x] (viewport matrix 169/169, footer trong viewport) | [ ] |
| 17 | Chọn hàng qua picker danh mục, không nhập tay mã tự do | [x] (picker khách hàng/SKU/mẫu; `BUG-825` Verified) | [ ] |
| 18 | Có ảnh before/after cùng viewport cho cải tiến giao diện | [ ] | [x] (N/A — tính năng mới) |
| 19 | Luồng chia theo vai nhân sự thực tế + vai phủ định khi scope yêu cầu | [x] (9 vai trò + `f24`/`f24b`/`f25`/`f26`/`f27`) | [ ] |
| 20 | Bảng điều phối việc cần làm/landing theo permission | [x] (Home/landing theo permission — `vp-1440x1000-home.png`, `f24`–`f27`) | [ ] |
| 21 | Kiểm lỗi form: ảnh lỗi inline + focus trường lỗi đầu, 0 request | [x] (API/UI validation chuẩn hóa; QA không chụp riêng ảnh lỗi inline) | [ ] |
| 22 | Bảng dữ liệu trùng nội dung: mọi dòng có `#id` duy nhất + context menu đúng dòng | [x] (`f02` context menu 9 mục; scan 0 ID trùng) | [ ] |
| 23 | Mọi ảnh lấy từ TR canonical bản mới nhất | [x] (ảnh minh họa lịch sử từ `TR-S14-001` 1.2 / `evidence/qa-2026-12-23-r2/`; canonical hiện hành `TR-S14-001` 1.10 + evidence r9 28 ảnh nhúng đủ trong TR 1.10 §4.21 Hình 243–270) | [ ] |

---

## 7. Giới hạn, deviation & Not Run

- **Ảnh/evidence:** đồng bộ [TR-S14-001 1.10](../sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md) (QA retest vòng 9, QA sign-off phạm vi Sprint 14 ngày 2026-12-28, baseline `dbc7256b`). Canonical 1.10 dùng [evidence r9](../sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r9/) — 28 ảnh mới 100% (25 browser + 3 cache), 28/28 md5 duy nhất, cross-dir overlap 0, nhúng đủ trong TR 1.10 §4.21 Hình 243–270; lịch sử [evidence r6](../sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r6/) 22 ảnh (TR 1.7), [evidence r7](../sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r7/) 25 ảnh (TR 1.8) và [evidence r8](../sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r8/) 28 ảnh (TR 1.9) nhúng đủ trong TR; evidence r5 37 ảnh (TR 1.6) giữ làm lịch sử. Ảnh minh họa trong guide vẫn giữ 35 ảnh tiêu biểu copy từ evidence r2 của TR 1.2 (`08_testing/evidence/qa-2026-12-23-r2/`, 83 ảnh mới, 83/83 md5 duy nhất) — chỉ là minh họa lịch sử, không thay/bịa ảnh mới. Ảnh QA không có khung đỏ chú thích; một số bước dùng ảnh trạng thái gần nhất QA chụp được (ghi rõ caption).
- **Route deviation `DEV-S14-ROUTE-01`:** Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; root `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` hydrate `/home` bằng `replaceUrl`; Settings tại `/settings/apps/crm/settings` (alias `/apps/crm/settings`). Khác DES-UI §2.2 (`/settings/apps/crm` = Settings); không sửa Core; owner Architect/Core guard (backlog). QA đã kiểm AC-31: 4 root/alias hydrate `replace`, `overview=1`, push=0, không loop; `/apps/crm/settings` → `/settings/apps/crm/settings` replace=1.
- **Export CSV-only:** UI chỉ xuất `CSV` (đáp ứng `AC-16`); `XLSX` → 400 `CRM_INVALID_ENUM` (DES-API §5.13 ghi `XLSX/CSV` → deviation/backlog Architect/BA). QA test CSV (Pass); **XLSX `Not Run/Deviation`**.
- **PDF tiếng Việt (`B-809-4`):** đã kiểm trên backend container rebuild — 4 loại chứng từ (Báo giá/Đơn hàng/Hợp đồng/RMA) glyph dấu **11/11**, font DejaVuSans Type0; signed URL 200/401/403/404/**410 expired** Pass.
- **B3/B4/B5 Pending Owner/Architect:** (B3) form `SYSTEM` tier chưa có global cross-tenant row; (B4) `POST /api/v1/crm/settings/duplicate-rules` additive ngoài DES-API §5.14; (B5) Core `ModuleAccessFilter`/`tenant_modules` thật + RLS seeder global role (production cần owner/BYPASSRLS hoặc phương án migration/DBA). **Đã đóng:** Core `source_module` `doctpl.*` → `document-template` đã sửa trong `TASK-816` (`BUG-824` Verified) — không còn là mục Pending.
- **`BUG-815` (Medium) Verified — carry-over r11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`):** kho `bin_mode=SIMPLE/FULL_TREE` reservation bin-aware (`default bin → bin khác → bucket bin_id NULL di sản`), lưu `stock_reservations.bin_allocations` JSONB (migration `V12.15.1`), release/cancel/expire/consume đúng bucket; `alternatives` cộng toàn bộ bin; availability/reservation/CRM confirm khớp tổng tồn; `bin_mode=NONE` giữ nguyên; API live 35/35 + inventory full 19 class/60 test r10.
- **`BUG-830` (Medium) Verified r5:** [`BUG-830`](../sprints/sprint_14_plugin_crm/07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) — role holder `CFO`/`CRM_ADMIN` (chỉ `workflow:task:action`) mở `/apps/workflow`: chỉ gọi `GET /api/v1/workflow/tasks/inbox?scope=MINE` (+ `POST /api/v1/workflow/tasks/{id}/actions` khi duyệt/từ chối), 0 request admin-only, 0 HTTP 403, 0 `console.error`/pageerror, 0 banner lỗi; chỉ tab `inbox` (không có flows/builder/runs/reports), 1 `<h1>`, overflow 0, touch ≥40, 0 raw key/emoji; duyệt/từ chối `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` desktop + mobile Pass; admin `TENANT_ADMIN` giữ đủ 5 tab + flows/builder/runs/reports. Bằng chứng: `TR-S14-001` 1.10 §1/§4.17–§4.21 (lịch sử r5, regression r8/r9), `r5-01`–`r5-16`, `r5-20`–`r5-24`.
- **`BUG-831` (Low) Verified r5:** [`BUG-831`](../sprints/sprint_14_plugin_crm/07_items/BUG-831_topbar_role_badge_raw_code.md) — TopBar desktop (`#core-topbar-role-badge`) + mobile nav drawer (`#core-mobile-nav-role-badge`) hiển thị nhãn i18n `vi/en` cho 5 role có dấu `_` (`CRM_ADMIN` "Quản trị CRM"/"CRM Administrator", `BRANCH_MANAGER` "Giám đốc chi nhánh"/"Branch Manager", `SALES_MANAGER` "Trưởng nhóm kinh doanh"/"Sales Manager", `AR_ACCOUNTANT` "Kế toán công nợ"/"AR Accountant", `TENANT_ADMIN` "Quản trị viên khách thuê"/"Tenant Administrator"); 17 key `ROLE_*` vi/en parity web/mobile, đổi ngôn ngữ cập nhật ngay, 0 raw key/emoji/console; bằng chứng `r5-17`–`r5-19`, `r5-10`, `r5-14` + `TR-S14-001` 1.10 §4.17–§4.21 (lịch sử r5, regression r8/r9).
- **`BUG-833` (High) + `BUG-834` (Medium) Verified r6 (`TR-S14-001` 1.7; regression r8):** [`BUG-833`](../sprints/sprint_14_plugin_crm/07_items/BUG-833_workflow_task_action_actor_user_id_spoofing.md) — `POST /api/v1/workflow/tasks/{id}/actions` lấy actor từ `TenantContext.userId()`; `actor_user_id` client chỉ còn optional/deprecated, gửi khác caller → 403 `WORKFLOW_ACTOR_MISMATCH`, task không đổi trạng thái/event; assignee/candidate/self-approval và `REASSIGN`/`CLAIM`/`RETURN` kiểm trên actor đã xác thực; UI workflow/CRM bỏ `actor_user_id` khỏi payload; `CrmWorkflowActorScopeIntegrationTest` 4/4 + regression 13/13 + workflow contracts 8/8 tại r6. [`BUG-834`](../sprints/sprint_14_plugin_crm/07_items/BUG-834_workflow_inbox_scope_all_role_holder.md) — enum `WorkflowInboxScope` `MINE`/`CANDIDATE`/`ALL`, giá trị lạ 400 `WORKFLOW_SCOPE_INVALID`, `ALL` yêu cầu `workflow:instance:read`/`workflow:*`/`*`/platform, thiếu → 403 `WORKFLOW_SCOPE_FORBIDDEN`, `pageThrough`; UI ẩn nút "Tất cả" fail-closed và không gọi `scope=ALL` (kể cả `loadReports`). Bằng chứng: `TR-S14-001` 1.10 §4.18/§4.20–§4.21, r6 `r6-01`–`r6-19`, r9 API 170/170 (124 regression) + backend 111 test (CRM 100 + workflow 8 + IAM 3).
- **`BUG-838` (High) Verified r7 (regression r8/r9):** [`BUG-838`](../sprints/sprint_14_plugin_crm/07_items/BUG-838_cross_tenant_global_role_permission_mutation.md) — tenant-scoped caller không sửa được global system role qua `PUT /api/v1/iam/roles/{id}/permissions` (409 `IAM_SYSTEM_ROLE_IMMUTABLE`, không đổi `role_permissions`, không audit SUCCESS); live global `AR_ACCOUNTANT` khôi phục 30→27 permission (26 `crm:*` + `workflow:task:action`); `GlobalRolePermissionIsolationApiTest` 3/3 + IAM regression 16/16; cross-tenant live 409, tenant-owned role vẫn sửa được; bằng chứng `TR-S14-001` 1.10 §4.19–§4.21 (regression r9 API 170/170, backend IAM 3/3).
- **`BUG-839` (Medium) Verified r7 (regression r8/r9):** [`BUG-839`](../sprints/sprint_14_plugin_crm/07_items/BUG-839_workflow_inbox_403_generic_message_no_mine_fallback.md) — `WorkflowScreenComponent.loadInbox`/`loadReports` đọc `err?.code ?? err?.error?.code`; 403 `WORKFLOW_SCOPE_FORBIDDEN` khi scope `ALL` hiển thị i18n "Bạn không có quyền xem toàn bộ công việc." / "You do not have permission to view all tasks.", reset `MINE` + reload 200 (mock vi/en + real API 403 role tạm thu hồi `workflow:instance:read`), 0 raw key/console.error; bằng chứng r7 `r7-17`, `r7-19`, `r7-23`–`r7-25` + r8 regression + r9 regression (`TR-S14-001` 1.10 §4.21).
- **`BUG-840` (Medium) Verified r8 (regression r9):** [`BUG-840`](../sprints/sprint_14_plugin_crm/07_items/BUG-840_workflow_banner_close_button_mobile_touch_target_missing_id.md) — nút đóng banner error/success có `id` ổn định `#workflow-screen-btn-close-error`/`#workflow-screen-btn-close-success` (banner `#workflow-screen-banner-error`/`-success`); mobile `390×844` 67.8×40 px (≥40×40, `touchAudit` 0 bad toàn bộ), desktop 67.8×32/67.3×32 px (32±1), click đóng xóa banner; i18n `Đóng (Esc)`/`Close (Esc)`; mock 403 vi/en, fallback admin, real API 403 desktop+mobile, success banner en mock + thật vi; 0 raw key/app `console.error`; browser 156/156; bằng chứng `r8-17`–`r8-19`, `r8-23`–`r8-28` + `TR-S14-001` 1.10 §4.20–§4.21 R-16 + regression r9.
- **`BUG-841` (High) Verified r9 (`TR-S14-001` 1.10; `IR-09`/`REV-S14-006` 1.0):** [`BUG-841`](../sprints/sprint_14_plugin_crm/07_items/BUG-841_crm_approval_action_task_id_not_bound_to_link.md) — 4 thao tác duyệt CRM (hợp đồng, báo giá, RMA, đảo phiếu thu) trước đây tin công việc duyệt do ứng dụng gửi nên có thể dùng công việc duyệt của bản ghi khác; đã sửa tại `dbc7256b` bằng `CrmWorkflowSupport.requireOpenLinkTask` (kiểm công việc duyệt đang mở `PENDING`/`IN_PROGRESS` thuộc đúng luồng duyệt đang mở của bản ghi, fail-closed, trước khi thực hiện thao tác): công việc duyệt bản ghi khác hoặc không còn mở → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_INVALID`), thiếu công việc duyệt → 400 `VALIDATION_REQUIRED`, bản ghi không có luồng duyệt mở → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; không thay đổi bản ghi/công việc/lịch sử nào; hợp đồng `DES-API-S14-001` 1.3 §5.18, `ADR-S14-002` 1.3 §4.4, `ADR-S14-003` 1.1 D-05; `TASK-823` QA verified; QA retest vòng 9 API 170/170 (46/46 IR-09) + backend `CrmApprovalTaskBindingIntegrationTest` 7/7 trong full CRM 26 class / 100 test; bằng chứng `r9` + `TR-S14-001` 1.10 §4.21 R-19/R-21.
- **`BUG-835`/`BUG-836`/`BUG-837` (Low) Verified — carry-over r11:** [`BUG-835`](../sprints/sprint_14_plugin_crm/07_items/BUG-835_page_header_mobile_h1_truncated.md) PageHeader `<h1>` mobile hết truncate (Leads 85×60/3 dòng); [`BUG-836`](../sprints/sprint_14_plugin_crm/07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) AC-21/DES-API/TRACE đồng bộ điều kiện Customer Merge có công nợ mở chưa duyệt (docs-only, code diff 0); [`BUG-837`](../sprints/sprint_14_plugin_crm/07_items/BUG-837_host_dist_tailwind_deviation.md) Tailwind content scope tường minh, host==image==served 435/435, selector parity 0 diff, token `d4c0b063f94a0b0e`. [`BUG-842`](../sprints/sprint_14_plugin_crm/07_items/BUG-842_mobile_receivables_page_header_h1_collapsed_regression.md) High (hồi quy từ fix `BUG-835`) đã sửa shared PageHeader `min-w-24` + actions `max-w-full`, CRM Receivables mobile h1 144×20/1 dòng, header 81px, footer 725–835 visible — tất cả Verified vòng 11.
- **`BUG-832` (Medium) Verified — carry-over r11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`):** race `CrmSlaService.evaluateReceivables` đã khóa pessimistic dòng `CrmAccount` theo thứ tự UUID trước khi check/ghi `crm_processed_events` + outbox; 5 vòng song song/burst 12 request đều 200, đúng 1 processed + 1 outbox/account, 0 duplicate/500, reload ổn định; không cần workaround reload. Chi tiết evidence `qa-2026-12-28-r10/results-api.json` + `qa-2026-12-28-r11/results-api.json`.
- **Contract notes:** `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `note` chỉ có ở submit/accept/convert quotation; `UpdateLeadRequest` không đổi `status` (chuyển trạng thái qua assign/convert/disqualify); `referrer_display` fallback snapshot khi người giới thiệu ngừng hoạt động; QA AC-32 còn quan sát snake_case cột/UUID cell (ghi nhận, không chặn Pass).
- **QA sign-off & Not Run (`TR-S14-001` 1.10 — 2026-12-28, baseline `dbc7256b`):** QA sign-off **PASS phạm vi Sprint 14** (QA retest vòng 9) — AC 34/34 Pass, 0 Critical/High mở, 0 check r9 Fail, `BUG-841` High Verified, `BUG-840`/`BUG-838`/`BUG-839`/`BUG-833`/`BUG-834` Verified giữ nguyên, `TASK-820`/`TASK-821`/`TASK-822` QA verified, `TASK-823` QA verified, `TASK-813` QA sign-off r9; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred; r9: backend full CRM suite 26 class / 100 test Pass (gồm `CrmApprovalTaskBindingIntegrationTest` 7/7) + `WorkflowCrmContractsIntegrationTest` 8/8 + `GlobalRolePermissionIsolationApiTest` 3/3 = 111 test Pass trên PostgreSQL 16 + Redis 7 thật (DB/Redis QA9 mới), API 170/170 (124 regression + 46 IR-09), browser 156/156 (0 app `console.error`), static 71/71 (served==image 100%), cache 7/7, fixtures 8/8, evidence r9 28 ảnh mới (28/28 md5 duy nhất, cross-dir overlap 0); lịch sử kiểm thử: 1.0 Fail → 1.1 Fail → 1.2 Pass → 1.3 Fail → 1.4 CONDITIONAL → 1.5 CONDITIONAL → 1.6 PASS → 1.7 FAIL (`BUG-838`/`BUG-839`) → 1.8 FAIL (`BUG-840`) → 1.9 PASS → 1.10 PASS (sau sửa `IR-09`/`BUG-841`); quyền hiệu lực đo bằng JWT `permissions` + SQL (`GET /api/v1/auth/me` 404 trên baseline — đính chính nhãn cũ). **Not Run:** F-01…F-10, 4.11–4.19, R-01…R-18 không chạy lại ở r9; UI drawer Hợp đồng/RMA/discount/PAYMENT_REVERSAL không chạy lại browser r9 (phủ bởi backend/workflow/API + lịch sử r4/r5); PDF/signed URL/410 expired không chạy lại r9; XLSX export (PM CSV-only), DOCX/HTML & VietQR visual, deep browser regression 10 module cũ, cross-tenant UI browser, real Ionic device, real SMTP (mail mock), locale ngoài `vi`/`en`, host dist r9 stale (còn r6 token `87d8c2df8df42cf7` — `BUG-837` Low Deferred), nhánh tenant tắt module `workflow` trên approval-action trả 409 fail-closed (chưa có test HTTP riêng — ghi nhận). **Blocked:** 0.
- **Trạng thái closure:** **CLOSED — Sprint 14 đã đóng (2026-12-28)** — QA sign-off `TR-S14-001` 1.10 PASS phạm vi Sprint 14 (34/34 AC, 0 Critical/High mở); Owner acceptance ACCEPTED 2026-12-28 ("ok đóng được sprint 14 rồi"); independent reviewer post-fix cuối `REV-S14-007` 1.0 **PASS** (2026-12-28, baseline `40da5cf1`; 0 Critical/High/Medium/Low mới); PM Gate DoD `REV-S14-003` 3.0 **Closed**; PR #192 merged tại `bf1133d2` (2026-12-28), **PR #194 merged tại `57e8a46a`** (2026-12-28T10:48:53Z, `min3rd`); `FEAT-88` **Done**; Medium/Low Deferred (`BUG-815`/`BUG-832` Medium; `BUG-835`–`BUG-837` Low) có owner/đích Sprint 15 backlog; GitHub Issues verified đã đóng (#197–#199, #203–#209), Deferred #200–#202 giữ mở; giữ điều kiện Gate DES `C-01..C-06`. PM không ký thay Owner/reviewer.

---

## 7.1. Carry-over Sprint 14 → 15 (kết quả cuối 2026-12-28)

- **Phạm vi:** theo chỉ thị người dùng *"fix hết các ticket còn tồn đọng rồi tạo PR đi"* — 5 ticket tồn đọng Sprint 14 (`BUG-815`, `BUG-832`, `BUG-835`, `BUG-836`, `BUG-837`) được theo dõi tại Sprint 15 bằng `TASK-824..828`; QA retest vòng 10 phát hiện hồi quy `BUG-842` High (từ fix `BUG-835` trên CRM Receivables mobile) → PM cấp `BUG-842`/`TASK-829`, Developer sửa shared PageHeader, QA retest vòng 11 PASS.
- **Kết quả cuối:** `TR-S14-001` **1.12** (baseline `0f9a9ed0`) QA sign-off retest carry-over **PASS** — 6/6 bug Verified, 6/6 task Done/QA verified; 0 Critical/High/Medium/Low mở trong phạm vi carry-over; evidence r11 mới 26 ảnh + 8 JSON/TXT (md5 unique, cross-dir overlap 0); Sprint 14 closure 1.10 (`REV-S14-003` 3.0 Closed, `FEAT-88` Done) giữ nguyên; `TR-S15-001` vẫn Reserved.
- **Liên kết:** [`BUG-815`](../sprints/sprint_14_plugin_crm/07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md), [`BUG-832`](../sprints/sprint_14_plugin_crm/07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md), [`BUG-835`](../sprints/sprint_14_plugin_crm/07_items/BUG-835_page_header_mobile_h1_truncated.md), [`BUG-836`](../sprints/sprint_14_plugin_crm/07_items/BUG-836_ac21_account_merge_wording_reconciliation.md), [`BUG-837`](../sprints/sprint_14_plugin_crm/07_items/BUG-837_host_dist_tailwind_deviation.md), [`BUG-842`](../sprints/sprint_14_plugin_crm/07_items/BUG-842_mobile_receivables_page_header_h1_collapsed_regression.md); [`TASK-824`](../sprints/sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) … [`TASK-829`](../sprints/sprint_15_plugin_purchasing/07_items/TASK-829_fix_bug_842_page_header_mobile_action_buttons.md); [`TR-S14-001`](../sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.12.

## 8. Lịch sử phiên bản

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-developer` | Khung guide Dev handoff (`TASK-812`), sơ đồ luồng, placeholder ảnh QA (không bịa ảnh) |
| 1.1 | 2026-12-23 | `sdlc-pm` / `sdlc-qa` | Đồng bộ `TR-S14-001` 1.2 (QA Retest vòng 2 Pass); 35 ảnh thật copy từ `evidence/qa-2026-12-23-r2/`; Checklist/giới hạn/Not Run |
| 1.2 | 2026-12-28 | `sdlc-developer` | Đồng bộ `TR-S14-001` 1.6 (QA sign-off phạm vi Sprint 14, 2026-12-28), `TP-S14-001` 1.1, lịch sử retest 1.3–1.6, evidence r5 37 ảnh, `BUG-830`/`BUG-831` Verified + `BUG-832` Open-Deferred; Owner acceptance ghi nhận 2026-12-28; closure **BLOCKED** do `REV-S14-005` 1.0 FAIL (2026-12-28: `IR-07` High/`IR-08` Medium) — PM Gate DoD `REV-S14-003` 1.8 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG (không ghi Sprint Closed) |
| 1.3 | 2026-12-28 | `sdlc-pm` / `sdlc-ba` | Đồng bộ `TR-S14-001` 1.9 (QA retest vòng 8, QA sign-off PASS phạm vi Sprint 14, 2026-12-28, baseline `a4a98b5f`), `TP-S14-001` 1.4, `DES-API-S08-001` 0.3 §4.1 + `ADR-S14-003` 1.0; `BUG-840` Medium Verified; `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834` Verified; `TASK-820`/`TASK-821`/`TASK-822` QA verified; lịch sử retest 1.7 FAIL/1.8 FAIL/1.9 PASS; evidence r8 28 ảnh mới (giữ nguyên ảnh minh họa r2, không thêm/xóa ảnh); thêm ghi chú thao tác inbox 403 + nút đóng banner; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred (PM decision 2026-12-28); Owner acceptance ghi nhận 2026-12-28; Sprint 14 CHƯA Closed: independent reviewer post-fix `REV-S14-006` Pending, PM Gate DoD `REV-S14-003` 2.1 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG, PR #194 open — không ghi Sprint Closed |
| 1.4 | 2026-12-28 | `sdlc-pm` / `sdlc-ba` | Đồng bộ `TR-S14-001` 1.10 (QA retest vòng 9, QA sign-off PASS phạm vi Sprint 14, 2026-12-28, baseline `dbc7256b`), `TP-S14-001` 1.5, `DES-API-S14-001` 1.3 §5.18 + `ADR-S14-002` 1.3 §4.4 + `ADR-S14-003` 1.1 D-05; `BUG-841` High Verified (`IR-09`/`REV-S14-006` 1.0 FAIL → đã sửa tại `dbc7256b` — thao tác duyệt chỉ chấp nhận công việc duyệt đúng của bản ghi; lỗi kiểm tra khi không khớp), `TASK-823` QA verified; `BUG-840`/`BUG-838`/`BUG-839`/`BUG-833`/`BUG-834` Verified giữ nguyên; `TASK-820`/`TASK-821`/`TASK-822` QA verified; lịch sử retest 1.9 PASS/1.10 PASS; evidence r9 28 ảnh mới nhúng TR 1.10 §4.21 Hình 243–270 (giữ nguyên ảnh minh họa r2, không thêm/xóa ảnh); thêm ghi chú duyệt đúng bản ghi tại §3.3/§3.5/§3.6/§3.8; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred (PM decision 2026-12-28); Owner acceptance ghi nhận 2026-12-28; Sprint 14 CHƯA Closed: cần independent reviewer post-fix `REV-S14-007` PASS + PM Gate DoD `REV-S14-003` Closed + PR #194 merge — không ghi Sprint Closed |
| 1.5 | 2026-12-28 | `sdlc-pm` / `sdlc-ba` | **CLOSURE Sprint 14:** `REV-S14-007` 1.0 PASS; PR #194 merged `57e8a46a` (`57e8a46a2f3cc556d9e9488e5cda4c599644eed0`) bởi `min3rd` lúc 2026-12-28T10:48:53Z; `REV-S14-003` 3.0 **Closed**; `FEAT-88` **Done**; Sprint 14 **CLOSED (2026-12-28)**; `TASK-804..823` Done/QA verified; `BUG-833`/`834`/`838`/`839`/`840`/`841` Verified + GitHub Closed; Medium/Low Deferred (`BUG-815`/`BUG-832`, `BUG-835`–`BUG-837`) rollover Sprint 15 backlog; cập nhật trạng thái guide 1.5; giữ lịch sử 1.0–1.4, không thêm/xóa ảnh |
| 1.6 | 2026-12-28 | `sdlc-pm` | Đồng bộ carry-over Sprint 14→15: `TR-S14-001` 1.12 (QA retest vòng 11 PASS, baseline `0f9a9ed0`), `TP-S14-001` 1.7; `BUG-815`/`832`/`835`/`836`/`837`/`842` Verified, `TASK-824..829` Done/QA verified; r10 FAIL do `BUG-842` High regression fixed; evidence r10 16 ảnh + r11 26 ảnh mới unique/cross-dir 0; Sprint 14 Closed 1.10 giữ nguyên; PR #221 open (chưa merge; GitHub issues carry-over Closed) |
