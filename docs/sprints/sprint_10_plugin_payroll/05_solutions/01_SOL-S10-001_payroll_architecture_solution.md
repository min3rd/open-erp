# [SOL-S10-001] Giải Pháp Kiến Trúc Tổng Thể — Module Tiền Lương & Phân Tích Lương (`payroll`, Module #15 In-Process)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `SOL-S10-001` / Giải pháp tổng thể / Sprint 10 (`sprint_10_plugin_payroll`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [CONF-S10-001](../04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md) (v1.0/1.1 APPROVED + Delta v1.2 Pending), [ANL-S10-001](../02_analysis/01_ANL-S10-001_payroll_plugin.md) (v1.0 — Điểm Review 1), [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) (v1.0) |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S10-001](../02_analysis/01_ANL-S10-001_payroll_plugin.md) / Đọc tiếp: [DES-ARCH-S10-001](../06_designs/architecture/01_DES-ARCH-S10-001_payroll_module_architecture.md), [DES-DB-S10-001](../06_designs/db/01_DES-DB-S10-001_payroll_database_design.md), [DES-API-S10-001](../06_designs/api/01_DES-API-S10-001_payroll_api_design.md), [DES-UI-S10-001](../06_designs/ui/01_DES-UI-S10-001_payroll_ui_ux.md) |

---

## 1. Mục Đích & Delta Kiến Trúc So Với `CONF-S10-001` 1.0/1.1

| Khía cạnh | Quy định lịch sử (`CONF-S10-001` 1.0, 2026-11-02) | Kiến trúc hiện hành (`ADR-S22-001` 1.0, 2026-12-17) | Trạng thái |
| :--- | :--- | :--- | :--- |
| Đóng gói backend | Plugin container độc lập | Module in-process `plugins/payroll` (`ModuleKey.PAYROLL`), package `com.vn9melody.openerp.plugins.payroll.*` | Delta kiến trúc — chờ xác nhận Delta 1.2 |
| Cơ sở dữ liệu | Schema riêng theo tenant/plugin | Một schema `public`, **34 bảng `pay_*`**, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, `@PersistenceUnit("pu-payroll")`, Flyway `V12.22.0`/`V12.23.0` | Delta kiến trúc |
| Giao tiếp liên module | Event Hub / REST nội bộ | Interface CDI trong `api/` (DTO `record`) + outbox `module_outbox_events` (idempotent qua `pay_inbox_events`). ZERO REST/gRPC/Kafka nội bộ | Delta kiến trúc |
| Frontend & API | `/plugins-runtime/payroll/main.js` | Same-origin `/modules/payroll/main.js`, API trực tiếp `/api/v1/payroll/**` | Delta kiến trúc |
| Phạm vi nghiệp vụ & AC | 16 câu + 28 tiêu chí AC v1.0/1.1 | **Giữ nguyên 100%** phạm vi nghiệp vụ | Không đổi |

---

## 2. Đánh Giá Hiện Trạng Hợp Đồng Liên Module (Đã Có Thật vs `PROPOSED`)

| Module đích | Interface CDI / Outbox **đã có thật trên `develop`** | Phần **`PROPOSED` additive** khi triển khai Sprint 10 | Hành vi khi module đích `INACTIVE` / chưa cài |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Registry`) | `TenantContext`, `IamDirectoryApi`, `ScopeProjectionService`, `ModuleRegistry`, `ModuleEventPublisher` | Thêm `ModuleKey.PAYROLL` (Module #15), quyền `payroll:*` & `payroll:self:read` | Nền tảng luôn bật |
| `attendance` (S09) | Đã có `TimesheetService`, `TimesheetDtos` trong monolith (chưa công bố package `api/` đọc công) | **PROPOSED**: `AttendanceTimesheetQueryApi` + outbox `attendance.timesheet.locked` | Cảnh báo thiếu công, cho nhập tay qua `pay_period_inputs` |
| `document-template` (S16) | `DocumentOutputApi`, `DocumentEmailApi`, outbox `doctpl.email.sent` | Seed **5 mẫu `PAY_TPL_*`** + Batch Mail-Merge riêng từng nhân viên | Khóa nút in/gửi email, giữ tính & khóa lương |
| `form` (S08) | `FormDefinitionQueryApi` | Đăng ký **5 entity types `PAY_*`** kèm khóa trường lõi | Fallback khung trường lõi mặc định |
| `workflow` (S08) | Pattern `WorkflowCrmDefinitionSeeder` | `WorkflowPayrollDefinitionSeeder` cho **6 key `payroll.*`** (`PUBLISHED v1`) | Khóa gửi duyệt, báo rõ |
| `employee` (S07) | Đã có trong monolith | Đọc hồ sơ, hợp đồng, chức danh, người phụ thuộc qua CDI `api/` | Khóa chạy lương thiếu hồ sơ |
| `kpi` (S11) / `project-task` (S18) / `accounting` (S17) | Chưa có code trên `develop` | Outbox `kpi.period.closed`, `project_task.timesheets.period_closed`, `payroll.run.locked`, `accounting.advance.payroll_deduct` | Kênh KPI/kế toán chờ sẵn, nhập tay & xuất Excel bình thường |

---

## 3. 12 Quyết Định Kỹ Thuật Trọng Tâm (`DEC-S10-01` – `DEC-S10-12`)

| Mã quyết định | Chủ đề | Phương án chọn | Lý do |
| :--- | :--- | :--- | :--- |
| `DEC-S10-01` | Cô lập & Migration | Schema `public` + **34 bảng `pay_*`** + RLS `ENABLE/FORCE` + Flyway `V12.22.0`/`V12.23.0` | Tuân thủ `ADR-S22-001`, 0 schema động |
| `DEC-S10-02` | Formula Sandbox Engine | Parser AST tự viết (chỉ hỗ trợ `+ - * / ( ) MIN MAX ROUND IF` + biến trắng), cấm `eval`/Groovy/JS scripting; kiểm DFS chống circular | Ngăn RCE & lỗi tính lương |
| `DEC-S10-03` | `Net -> Gross` Converter | Thuật toán lặp nhị phân `BigDecimal` (`tolerance <= 1 VND`, tối đa `60` vòng); không hội tụ trả `422 PAYROLL_NET_TO_GROSS_NOT_CONVERGED` | Chính xác, tất định, dễ test |
| `DEC-S10-04` | Số học tài chính | `NUMERIC(19,4)` & `BigDecimal` (`RoundingMode.HALF_UP`), làm tròn theo `pay_tenant_policies.round_mode` | Không sai số float/double |
| `DEC-S10-05` | Tách bạch quyền & `Access Audit` | Quyền `payroll:read` tách khỏi `payroll:self:read`; ghi `pay_access_logs` cho **mọi lượt xem/tải/xuất** | Bảo vệ dữ liệu nhạy cảm nhất |
| `DEC-S10-06` | `PaySodGuard` | So sánh chuẩn hóa `userId` (`Creator != Approver`, `Maker != Checker`) | Ngăn tái diễn `BUG-821` |
| `DEC-S10-07` | Chống race condition | `SELECT ... FOR UPDATE` trên `pay_payroll_runs` khi chạy tính lại / duyệt / khóa kỳ | An toàn dưới thao tác đồng thời (`E15`) |
| `DEC-S10-08` | Bất biến cấp DB | Trigger `fn_pay_prevent_mutation()` chặn `UPDATE`/`DELETE` trên 5 bảng audit/access/lineage | Bảo vệ bằng chứng kiểm toán |
| `DEC-S10-09` | Pin version cấu trúc | `pay_payslips` lưu `structure_version` & `calc_version`; sửa cấu trúc đã có payslip buộc tạo version mới | Không làm lệch phiếu lương lịch sử |
| `DEC-S10-10` | `Hybrid Form Schema` | Trường lõi cột cứng (`system_locked`), trường động `custom_fields_data JSONB` + `form_version` | Đảm bảo mở lại đúng lịch sử |
| `DEC-S10-11` | **Seed 2 Lớp (7 Seeders)** | Lớp A (6 seeders, 0 giao dịch giả) + Lớp B (`PayrollDemoDataSeeder` — Công ty Minh An, `is_demo_data = true`) | DN nhỏ dùng ngay, production sạch |
| `DEC-S10-12` | Static Cache & UI | `/modules/payroll/main.js`, `styles.css?v=<build-token>`, `no-cache` cho `/modules/**` | Chống stale cache (`BUG-789`) |

### 3.2. Danh Mục 7 Seeder / Bootstrap Chuẩn Hóa (`Lớp A` vs `Lớp B`)
| Seeder Component | Lớp | Trigger | Dữ liệu khởi tạo | Idempotent |
| :--- | :---: | :--- | :--- | :---: |
| `CatalogPayrollSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 6 nhóm danh mục | `ON CONFLICT DO NOTHING` |
| `PayrollComponentAndTaxSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 15 thành phần/10+ phụ cấp + Thuế/BH 2026 | Không ghi đè bản đã sửa |
| `PayrollPolicySeeder` | Lớp A | Bật module / `bootstrap-defaults` | `pay_tenant_policies` SME | `ON CONFLICT DO NOTHING` |
| `FormPayrollDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 5 biểu mẫu `PAY_*_FORM` | Không ghi đè bản đã sửa |
| `DocumentTemplatePayrollSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 5 mẫu in/email `PAY_TPL_*` | Không ghi đè bản đã sửa |
| `WorkflowPayrollDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 6 quy trình `payroll.*` (`PUBLISHED v1`) | Không ghi đè bản đã sửa |
| `PayrollDemoDataSeeder` | **Lớp B** | **Chỉ khi Admin/QA bấm nút** | Công ty Minh An (3 `PayBand`, 2 cấu trúc, 1 QĐ, 1 tạm ứng, 1 kỳ lương `DEMO-RUN-2026-11`) | Reset chỉ xóa `is_demo_data = true` |

---

## 4. Rủi Ro & Biện Pháp Giảm Thiểu

- **Pháp lý thuế/BH 2026:** Toàn bộ tham số lưu bảng versioned (`effective_from`), đánh dấu cần rà soát văn bản pháp lý chính thức trước go-live production.
- **Rò rỉ dữ liệu lương qua Batch Mail-Merge:** Gửi tách biệt từng PDF theo đúng `employee_id`, ghi log kiểm toán cả gửi lẫn tải.
- **Lẫn dữ liệu `DEMO`:** Lọc cứng `is_demo_data = false` mặc định khi đẩy `payroll.run.locked` sang `accounting`.

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo giải pháp kiến trúc Module #15 in-process, 12 quyết định và 7 seeders Lớp A/B | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
