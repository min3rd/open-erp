# [ANL-S10-001] Phân Tích Nghiệp Vụ Chi Tiết Theo Từng Thao Tác — Quản Lý, Tính Lương & Phân Tích Lương (`payroll`)

> **Điểm Review 1 của Chủ dự án / Khách hàng:** Tài liệu này được chuẩn hóa theo [BA_ANALYSIS_TEMPLATE.md](../../../system/templates/BA_ANALYSIS_TEMPLATE.md) và là **một trong hai điểm review trọng tâm** (cùng [DES-UI-S10-001](../06_designs/ui/01_DES-UI-S10-001_payroll_ui_ux.md) — **Điểm Review 2**). Toàn bộ **14 luồng (`FL01`–`FL14`) / 58 thao tác (`FL01-S01`..`FL14-S04`)** được đặc tả đủ 8 cột kèm công thức pháp lý VN (§1.5) và **4 Phụ lục Gói Khởi tạo DN nhỏ (SME Starter & Test Pack)**.

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `ANL-S10-001` / Phân tích nghiệp vụ (BA — Điểm Review 1) / Sprint 10 (`sprint_10_plugin_payroll`) |
| Trạng thái / phiên bản / cập nhật | In Review — Pending Owner Review (Self-reviewed) / `1.0` / `2026-12-28` |
| Owner / reviewer | `sdlc-ba` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner Review |
| Đầu vào | [RAW-S10-001](../01_raw_notes/01_RAW-S10-001_payroll_plugin_requirements.md) (v0.3), [BENCH-S10-001](../03_benchmarks/01_BENCH-S10-001_payroll_benchmarks.md) (v0.1), [CONF-S10-001](../04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md) (v1.0/1.1 APPROVED + Delta v1.2 Pending) |
| Đọc trước / đọc tiếp | Đọc trước: [00_READING_GUIDE.md](../00_READING_GUIDE.md) -> [RAW-S10-001](../01_raw_notes/01_RAW-S10-001_payroll_plugin_requirements.md) / Đọc tiếp: [CONF-S10-001](../04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md) -> [DES-UI-S10-001](../06_designs/ui/01_DES-UI-S10-001_payroll_ui_ux.md) (Điểm Review 2) |

---

## 1. Bối Cảnh, Phạm Vi, Vai Trò, Trạng Thái & Công Thức Pháp Lý VN

### 1.1. Bối Cảnh & Phạm Vi Nghiệp Vụ
Module **`payroll` (Module #15 in-process trong Modular Monolith SME theo `ADR-S22-001` 1.0)** vận hành chuỗi khép kín: **Nhận công chốt (`attendance` S09) + Đầu vào thủ công/KPI -> Tính `Gross <-> Net` + `BH` + `Thuế TNCN` versioned -> Duyệt & Khóa kỳ -> Phiếu lương `Payslip` & Xác nhận nhân viên -> Xuất kế toán (`accounting` S17) & Phân tích chi phí / `Pay Band`**.

- **Trong phạm vi (`In-Scope`):** toàn bộ mục §2.1 của `CONF-S10-001` v1.0/1.1 + Gói Khởi tạo DN nhỏ 2 lớp (`Q17`–`Q20`, `AC-D01`–`AC-D04`).
- **Ngoài phạm vi (`Out-of-Scope`):** chi trả file ngân hàng trực tiếp, bút toán tự động kế toán, báo cáo BHXH D02-LT/TMX61-LS, benchmark lương thị trường ngoài, dự báo chi phí ML, hoàn thuế năm, chữ ký số thực, multi-currency, EOR/global payroll.

### 1.2. Ma Trận Vai Trò, Quyền Hạn & Phạm Vi Dữ Liệu (`Actors & Data Scope`)

| Vai trò (Actor) | Mã vai trò | Phạm vi dữ liệu | Thao tác chính được phép | Giới hạn / Bất kiêm nhiệm (`SoD`) |
| :--- | :--- | :--- | :--- | :--- |
| Chuyên viên C&B | `hr_cb_specialist` | `BRANCH / ALL` | Quản trị thành phần, cấu trúc, `PayBand`, quyết định lương, tạo/chạy kỳ lương, nhập đầu vào, xuất báo cáo | Không tự duyệt quyết định lương/bảng lương do mình lập |
| Trưởng phòng Nhân sự | `hr_manager` | `ALL` | Duyệt quyết định lương, duyệt bảng lương cấp 1, cấu hình thuế/BH, duyệt tạm ứng, chốt quá hạn xác nhận | Cần `tenant_admin` duyệt bước cuối/mở khóa kỳ đã khóa |
| Quản trị viên Tenant | `tenant_admin` | `ALL` | Duyệt cuối & khóa/mở khóa kỳ lương, cấu hình chính sách `pay_tenant_policies`, đồng bộ gói mặc định Lớp A, nạp/xóa mẫu Lớp B | Bật `sod_relaxed_small_team` bắt buộc lý do + log `CRITICAL` |
| Quản lý Bộ phận | `dept_manager` | `DEPT` | Xem báo cáo chi phí lương nhóm theo scope, duyệt tạm ứng nhân sự thuộc phòng | Cấm xem chi tiết lương phòng khác (`403`) |
| Nhân viên | `employee` | `OWN` | Xem/tải PDF phiếu lương **của chính mình** (`payroll:self:read`), xác nhận/từ chối phiếu lương, đăng ký/xem tạm ứng của mình | Cấm truy cập dữ liệu lương người khác (`403`) |
| Kiểm toán viên | `payroll_auditor` | `ALL` (chỉ đọc) | Xem `Audit & Lineage` 4 tầng (cả log **xem** và **sửa** dữ liệu lương nhạy cảm) | `Read-Only` tuyệt đối |

### 1.3. Ranh Giới Tích Hợp Liên Module (`Modular Monolith SME — In-Process`)
Mọi giao tiếp đồng bộ dùng interface CDI trong `api/` (DTO `record`, cấm lộ `@Entity`); bất đồng bộ dùng `ModuleEventPublisher` / `module_outbox_events` (idempotent qua `pay_inbox_events`). Cấm REST nội bộ, gRPC hay Kafka data plane.

| Module / Nền tảng | Dữ liệu / Trách nhiệm | Chiều tích hợp với `payroll` | Xử lý khi module đích `INACTIVE` / chưa cài |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Registry`) | `tenant_id`, RBAC, Data Scope, `ModuleRegistry` | Đọc `TenantContext`, `IamDirectoryApi`, `ScopeProjectionService` | Nền tảng luôn bật |
| `employee` (S07) | Hồ sơ NV, hợp đồng, chức danh, người phụ thuộc | Đọc CDI `api/` (phân trang trọn vẹn) | Khóa chạy lương thiếu hồ sơ |
| `attendance` (S09 — đã có) | Bảng công kỳ đã chốt, `ot_minutes`, làm đêm | `AttendanceTimesheetQueryApi` + outbox `attendance.timesheet.locked` (`PROPOSED`) | Đánh dấu NV thiếu công, cho nhập tay qua đầu vào kỳ |
| `form` (S08) | 5 biểu mẫu động 3 tầng (`System -> Tenant -> Branch`) | `FormDefinitionQueryApi` (**đã có thật**) | Fallback khung trường lõi mặc định |
| `workflow` (S08) | 6 quy trình duyệt `payroll.*` (`PUBLISHED v1`) | `WorkflowPayrollDefinitionSeeder` (`PROPOSED`) | Khóa gửi duyệt, báo quy trình tạm ngưng |
| `document-template` (S16) | Kết xuất PDF/DOCX/XLSX & Batch Mail-Merge | `DocumentOutputApi`, `DocumentEmailApi` (**đã có thật**) | Khóa nút in/gửi email, giữ tính & khóa lương |
| `kpi` (S11) / `project-task` (S18) | Điểm KPI chốt kỳ & giờ công dự án | Kênh input mở + outbox (`PROPOSED`) | Cho nhập thưởng KPI thủ công |
| `accounting` (S17) | Nhận `payroll.run.locked`, gửi cấn trừ tạm ứng `141` | Outbox 2 chiều (`PROPOSED`) | Vẫn xuất Excel `payroll-ready` |
| `in-app-notification` | Báo chờ duyệt, chờ xác nhận, payslip sẵn sàng, kỳ khóa | Outbox `module_outbox_events` | Bỏ qua thông báo, không rollback |

### 1.4. Mô Hình Trạng Thái (`Entity State Machines`)

| Đối tượng | Chuỗi trạng thái | Điều kiện chuyển & Ai thực hiện | Sửa / Xóa |
| :--- | :--- | :--- | :--- |
| `SalaryStructure` | `DRAFT` -> `ACTIVE` -> `SUPERSEDED` | Sửa cấu trúc đã phát sinh payslip phải tạo phiên bản mới (payslip pin version) | Cấm xóa bản đã gắn payslip |
| `SalaryDecision` | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` -> `APPLIED` / `REJECTED` | `Creator != Approver`; áp dụng `effective_from` không sửa kỳ đã khóa | Cấm xóa sau `APPROVED` |
| `PayrollRun` | `DRAFT` -> `CALCULATED` -> `PENDING_APPROVAL` -> `APPROVED` -> `LOCKED` (`REOPENED` bởi Admin) | `Maker != Checker`; mở khóa ghi log `CRITICAL` | Cấm sửa sau `LOCKED` |
| `Payslip` | `DRAFT` -> `PUBLISHED` -> `CONFIRMED` / `DISPUTED` / `FORCE_CLOSED` | NV xác nhận hoặc HR chốt quá hạn | Hủy phiên bản khi tính lại |
| `EmployeeAdvance` | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` -> `DISBURSED` -> `REPAYING` -> `SETTLED` | Kiểm trần `% net` kỳ trước | Cấm xóa sau `DISBURSED` |
| `Tax / Insurance Config` | `DRAFT` -> `ACTIVE` -> `EXPIRED` | Chọn theo `effective_from <= period_date` | Cấm sửa bản đã dùng chốt kỳ |
| `PayBand` | `ACTIVE` / `INACTIVE` | Gắn chức danh/grade (`min < mid < max`) | Không xóa bản đang tham chiếu |

### 1.5. Bộ Công Thức Pháp Lý VN & Quản Trị Lương (`BigDecimal`)

1. **`Gross -> Net` (mặc định VND làm tròn nguyên đồng, `RoundingMode.HALF_UP`):**
   - `Base_Prorated = ROUND(Base_Salary * Actual_Work_Days / Standard_Work_Days)` *(giữa kỳ đổi cấu trúc tính tách 2 đoạn theo ngày hiệu lực — `E02`)*
   - `Gross = Base_Prorated + Allowances + OT_Pay + Auto_Bonus + Manual_Earnings + KPI_Bonus`
   - `Ins_Base = MIN(Salary_For_Insurance, Cap_By_Type)` *(sàn tối thiểu vùng cấu hình theo `InsuranceConfig`)*
   - `BH_NLD = SUM(ROUND(Ins_Base_t * emp_rate_t))` *(tham chiếu 2026: BHXH `8%`, BHYT `1.5%`, BHTN `1%` = `10.5%`)*
   - `BH_DN = SUM(ROUND(Ins_Base_t * er_rate_t))` *(tham chiếu 2026: tổng `21.5%`, hạch toán riêng `EMPLOYER_CONTRIBUTION`)*
   - `Taxable_Income (TNCT) = MAX(0, Gross - Exempt_Allowances_And_OT_Premium)`
   - `Assessable_Income (TNTT) = MAX(0, TNCT - BH_NLD - Personal_Deduction - Dependents * Dependent_Deduction)` *(seed tham chiếu 2026: `15.500.000` / `6.200.000 VND/tháng` theo NQ 110/2025/UBTVQH15 — kiểm chứng pháp lý khi seed production)*
   - `PIT = SUM_slab(TNTT)` *(biểu thuế lũy tiến 7 bậc 5–35% versioned theo `effective_from`)*
   - `Raw_Net = Gross - BH_NLD - PIT - Manual_Deductions - Advance_Deduction`
   - **Chống âm Net:** nếu `Raw_Net < 0` -> `Net = 0`, phần âm lưu `pay_negative_net_carryovers` trừ kỳ sau (khi bật `carryover_negative_net = true`).
2. **`Net -> Gross` (lặp nhị phân `BigDecimal`, `tolerance <= 1 VND`, `max_iter = 60`):**
   - Tìm `G*` sao cho `calcNet(G*) == Target_Net` (`|calcNet(G*) - Target_Net| <= 1 VND`). Phần `PIT` và `BH_NLD` do doanh nghiệp chịu hiển thị riêng ở nhóm `EMPLOYER_CONTRIBUTION`. Không hội tụ -> trả `422 PAYROLL_NET_TO_GROSS_NOT_CONVERGED`.
3. **Tính `OT Pay` (từ `attendance` S09):**
   - `Hourly_Rate = Base_Salary / (Standard_Work_Days * Hours_Per_Day)`
   - `OT_Pay = ROUND(Hourly_Rate * (ot_minutes / 60) * day_type_multiplier)` *(cấu hình mặc định: thường `150%`, cuối tuần `200%`, lễ `300%`, làm đêm `+30%`)*.
4. **`Pay Band Compa-Ratio`:**
   - `Compa_Ratio % = ROUND(Employee_Base / Band_Mid * 100, 2)` (`< Band_Min` cảnh báo thấp hơn khung; `> Band_Max` cảnh báo vượt khung).
5. **Trần Tạm ứng:**
   - `Max_Advance = ROUND(Previous_Period_Net * max_advance_pct / 100)` *(mặc định `50%`; kỳ đầu chưa có lương dùng `Base_Salary`)*.
6. **Seed 2 Lớp & `SoD` đội siêu nhỏ:** Lớp A (`is_demo_data = false`, 0 giao dịch giả); Lớp B (`is_demo_data = true` / `DEMO-*`). `sod_relaxed_small_team = false` mặc định; bật `true` bắt buộc lý do `>= 20` ký tự + log `CRITICAL`.

---

## 2. Danh Mục 14 Luồng Nghiệp Vụ (`Business Flow Index`)

| Mã luồng | Tên luồng nghiệp vụ | Vai trò chính | Kết quả sau luồng | Nền tảng | Liên kết `US / BR / AC` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01` | Thành phần, Cấu trúc lương, `PayBand` & 10+ Phụ cấp | `hr_cb_specialist` | Cấu trúc versioned + cảnh báo khung lương | Desktop | `US-S01..04`, `BR-P01`, `AC-S01..03`, `AC-I02` |
| `FL02` | Quyết định lương (`SalaryDecision`) & Xuất PDF | `hr_cb_specialist`, `hr_manager` | Quyết định `effective-dated` + PDF `QR Verify` | Desktop | `US-S03`, `BR-P08/13`, `AC-S04` |
| `FL03` | Thuế TNCN, Bảo hiểm 2026, Hộp cát `Gross<->Net` & `OT`/Thưởng | `hr_manager`, `hr_cb_specialist` | Bộ quy tắc pháp lý versioned | Desktop | `US-T01..03`, `BR-P02/06/07`, `AC-T01..04`, `AC-R07` |
| `FL04` | Tạo kỳ lương, Nhận công `S09`, Đầu vào tay & Kênh `KPI` | `hr_cb_specialist` | Kỳ lương đủ đầu vào | Desktop | `US-R01..03`, `BR-P03`, `AC-R01`, `AC-R03`, `AC-I03/05` |
| `FL05` | Chạy tính lương (`Gross<->Net`), Sửa dòng, Duyệt & Khóa kỳ | `hr_cb_specialist`, `hr_manager`, `tenant_admin` | Bảng lương `LOCKED` bất biến + tổng hợp tháng | Desktop | `US-R04..07`, `BR-P04/09`, `AC-R02`, `AC-R04..06` |
| `FL06` | Tạm ứng lương, Dư nợ & Tự cấn trừ kỳ sau | `employee`, `dept_manager`, `hr_manager` | Sổ dư nợ tạm ứng & tự khấu trừ | Desktop & Mobile | `BR-P12`, `AC-I04` |
| `FL07` | Sinh `Payslip`, Batch Mail-Merge `S16` & Xác nhận NV | `hr_cb_specialist`, `employee` | Phiếu lương PDF + trạng thái xác nhận | Desktop & Mobile | `US-P01..04`, `BR-P11/13`, `AC-P01..02` |
| `FL08` | Dashboard chi phí lương, `Pay Band Analytics` & Team | `hr_manager`, `dept_manager` | Phân tích chi phí & xuất Excel | Desktop | `US-A01..04`, `AC-A01..04` |
| `FL09` | Xuất Excel `payroll-ready`, BHXH & Đồng bộ `accounting` S17 | `hr_cb_specialist` | File kế toán chuẩn & outbox `payroll.run.locked` | Desktop | `US-I01`, `BR-P11/13`, `AC-I01` |
| `FL10` | Kiểm toán nhạy cảm (`Xem/Sửa`), Tách quyền & Chính sách | `payroll_auditor`, `tenant_admin` | Audit 4 tầng & cấu hình Tenant | Desktop | `BR-P05/10/19`, `AC-I07` |
| `FL11` | Biểu mẫu động (`form` S08) & Xuất mẫu (`document-template` S16) | `tenant_admin`, `hr_cb_specialist` | Form 3 tầng + PDF/DOCX/XLSX | Desktop & Mobile | `BR-P13/14`, `AC-P01`, `AC-S04` |
| `FL12` | Lọc bảng lương, `Sticky Scroll Table`, `Split-View` & `Context Menu` | `hr_cb_specialist`, `hr_manager` | Bảng 100 dòng/trang đồng bộ URL | Desktop | `AC-I07` |
| `FL13` | Trải nghiệm Di động Ionic (`390x844px`, `>= 40px`) | `employee`, `dept_manager`, `hr_manager` | Xem/xác nhận payslip, tạm ứng, duyệt nhanh | Mobile | `US-I02`, `AC-I06`, `AC-R05` |
| `FL14` | Gói Khởi tạo DN nhỏ & Dữ liệu mẫu test 2 lớp (`Minh An`) | Hệ thống, `tenant_admin` | Lớp A sẵn sàng; Lớp B nạp/reset sạch | Desktop | `US-D01..04`, `BR-P17..20`, `AC-D01..04` |

---

## 3. Đặc Tả Chi Tiết Từng Luồng Theo Từng Thao Tác (`58 Thao Tác: FL01-S01 .. FL14-S04`)

### 3.1. `FL01` — Thành Phần, Cấu Trúc Lương, `PayBand` & 10+ Phụ Cấp
- **Mục tiêu:** Mô hình hóa chính sách lương linh hoạt bằng công thức thuần, gán theo ngày hiệu lực và cảnh báo lệch khung lương.
- **Điều kiện tiên quyết:** Vai trò `hr_cb_specialist`; có hồ sơ `employee` (S07).
- **Kết quả sau luồng:** Bộ thành phần không vòng lặp, cấu trúc versioned, khung `PayBand` và danh sách gán NV.
- **Liên kết:** `US-S01..04`, `BR-P01`, `AC-S01..03`, `AC-I02`.

```mermaid
flowchart LR
    S01["FL01-S01: Component & Sandbox"] --> S02["FL01-S02: SalaryStructure"]
    S02 --> S03["FL01-S03: Gán NV effective-dated"]
    S01 --> S04["FL01-S04: PayBand"]
    S01 --> S05["FL01-S05: 10+ Phụ cấp chuẩn"]
```

**Bảng Thao Tác Chi Tiết (`FL01`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | `hr_cb_specialist` · Desktop | Cấu trúc lương -> Thành phần lương | Bấm **Thêm thành phần**, chọn loại (`EARNING`/`DEDUCTION`/`EMPLOYER_CONTRIBUTION`), nhập công thức thuần + điều kiện, bấm **Chạy thử** rồi **Lưu** | Mã duy nhất, công thức chỉ dùng toán tử an toàn & biến kỳ; chặn tham chiếu vòng | Chạy parser AST kiểm circular dependency và chạy sandbox giả lập | Lưu `pay_components`, hiển thị kết quả tính thử | Công thức vòng lặp -> `422 PAYROLL_FORMULA_CIRCULAR`; cú pháp sai -> lỗi inline |
| `FL01-S02` | `hr_cb_specialist` · Desktop | Cấu trúc lương -> Danh sách Cấu trúc | Bấm **Tạo/Sửa cấu trúc**, kéo chọn các thành phần lương và thứ tự tính, bấm **Lưu** | Nếu cấu trúc đã gắn payslip thì bắt buộc tạo **phiên bản mới** (`pin version`) | Lưu `pay_structures` + `pay_structure_items` | Cấu trúc chuyển `ACTIVE`; payslip cũ giữ nguyên version cũ | Tự ghi đè bản đã có payslip -> `409` buộc tạo version mới |
| `FL01-S03` | `hr_cb_specialist` · Desktop | Cấu trúc lương -> Gán nhân viên | Chọn nhân viên, cấu trúc, mức lương cơ bản, kiểu tính (`GROSS_TO_NET`/`NET_TO_GROSS`), ngày hiệu lực, bấm **Gán** | Kiểm tra ngày không chồng lấn; cảnh báo nếu ngoài `PayBand` | Lưu `pay_employee_assignments`, tính `Compa-Ratio %` | Nhân viên có cấu trúc hợp lệ từ `effective_from` | Ngoài khung `PayBand` -> cảnh báo vàng rõ |
| `FL01-S04` | `hr_cb_specialist` · Desktop | Cấu trúc lương -> `PayBand` | Bấm **Thêm khung lương**, chọn chức danh/bậc, nhập `min`, `mid`, `max`, bấm **Lưu** | `0 <= min <= mid <= max` | Lưu `pay_bands` | Khung lương áp dụng cảnh báo toàn công ty | `min > mid` hoặc `mid > max` -> lỗi inline |
| `FL01-S05` | `hr_cb_specialist` · Desktop | Cấu trúc lương -> Phụ cấp | Xem/chỉnh 10+ phụ cấp chuẩn (ăn trưa, xăng xe, điện thoại, chuyên cần, trách nhiệm, nhà ở, thai sản, ốm đau, công tác, trực đêm) | Gắn cờ miễn thuế TNCN (nếu có) & điều kiện số ngày công | Cập nhật `pay_components` nhóm phụ cấp | Phụ cấp sẵn sàng đưa vào cấu trúc lương | Xóa phụ cấp đang gắn cấu trúc -> `409` |

### 3.2. `FL02` — Quyết Định Lương (`SalaryDecision`) & Xuất PDF
- **Mục tiêu:** Mọi lần tăng lương/thưởng/điều chỉnh đều có chứng từ phê duyệt và tự động áp dụng đúng ngày hiệu lực.
- **Điều kiện tiên quyết:** Nhân viên đang hoạt động.
- **Kết quả sau luồng:** Quyết định `APPROVED`/`APPLIED`, in PDF khung chữ ký & `QR Verify`.
- **Liên kết:** `US-S03`, `BR-P08`, `BR-P13`, `AC-S04`.

```mermaid
flowchart LR
    S01["FL02-S01: Lập SalaryDecision"] --> S02["FL02-S02: Duyệt workflow SoD"]
    S02 --> S03["FL02-S03: Áp dụng effective-dated"]
    S02 --> S04["FL02-S04: Xuất PDF QR Verify"]
```

**Bảng Thao Tác Chi Tiết (`FL02`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL02-S01` | `hr_cb_specialist` · Desktop | Quyết định lương -> Tạo mới | Nhập số QĐ, loại (tăng lương/thưởng/điều chỉnh), nhân viên, mức mới, ngày hiệu lực, bấm **Lưu & Gửi duyệt** | Số QĐ duy nhất; ngày hiệu lực không rơi vào kỳ lương đã `LOCKED` | Lưu `pay_salary_decisions` + `form_version`, khởi tạo `workflow` `payroll.salary_decision` | Trạng thái `Chờ duyệt` | Trùng số QĐ -> `409`; ngày thuộc kỳ khóa -> `409` |
| `FL02-S02` | `hr_manager`, `tenant_admin` · Desktop | Quyết định lương -> Ngăn chi tiết | Đối chiếu mức cũ/mới & khung `PayBand`, bấm **Phê duyệt** hoặc **Từ chối** | `approver_user_id != creator_user_id` (`SoD`) | Gọi `PaySodGuard`, cập nhật trạng thái `APPROVED` | Sẵn sàng áp dụng & in quyết định | Tự duyệt -> `403 PAYROLL_SOD_VIOLATION` |
| `FL02-S03` | Hệ thống / `hr_cb_specialist` · Desktop | Quyết định lương -> Áp dụng | Bấm **Áp dụng** (hoặc tự động theo ngày hiệu lực) | Chỉ áp dụng kỳ chưa `LOCKED` | Tạo `pay_employee_assignments` hiệu lực từ `effective_from`, giữ nguyên lịch sử cũ | Trạng thái `Đã áp dụng`, kỳ lương chứa ngày D tính tách 2 đoạn (`E02`) | Kỳ đã khóa -> chặn `409` |
| `FL02-S04` | `hr_cb_specialist`, `hr_manager` · Desktop | Quyết định lương -> Ngăn `doc-output` | Bấm **Xuất PDF/DOCX**, chọn mẫu `PAY_TPL_DECISION` | Gắn `Watermark BẢN NHÁP` nếu chưa duyệt, khung chữ ký giữ chỗ & `QR Verify` | Gọi `DocumentOutputApi` (`document-template` S16) | Xem trước/tải PDF quyết định lương chuẩn đẹp | `document-template` tắt -> khóa nút xuất |

### 3.3. `FL03` — Thuế TNCN, Bảo Hiểm 2026, Hộp Cát `Gross <-> Net`, `OT` & Thưởng Tự Động
- **Mục tiêu:** Quản lý toàn bộ tham số pháp lý dạng dữ liệu versioned, không hardcode trong mã nguồn.
- **Điều kiện tiên quyết:** Vai trò `hr_manager` / `hr_cb_specialist`.
- **Kết quả sau luồng:** Bộ thuế/BH/OT/thưởng sẵn sàng cho mọi kỳ lương.
- **Liên kết:** `US-T01..03`, `BR-P02`, `BR-P06`, `BR-P07`, `AC-T01..04`, `AC-R07`.

```mermaid
flowchart LR
    S01["FL03-S01: TaxConfig 7 bậc"] --> S03["FL03-S03: Hộp cát Gross<->Net"]
    S02["FL03-S02: InsuranceConfig"] --> S03
    S04["FL03-S04: Hệ số OT & Thưởng"]
```

**Bảng Thao Tác Chi Tiết (`FL03`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL03-S01` | `hr_manager` · Desktop | Quy tắc pháp lý -> Thuế TNCN | Xem bộ seed 2026 (`15.5tr/6.2tr`, 7 bậc), tạo phiên bản mới theo `effective_from`, bấm **Lưu** | Các bậc liên tục không hở/chồng lấn | Lưu `pay_tax_configs` + `pay_tax_slabs` | Bộ hiệu lực được chọn tự động theo ngày kỳ lương | Chồng lấn bậc thuế -> `400` |
| `FL03-S02` | `hr_manager` · Desktop | Quy tắc pháp lý -> Bảo hiểm | Chỉnh tỷ lệ `NLĐ`/`NSDLAO` (`BHXH`, `BHYT`, `BHTN`), trần đóng và lương tối thiểu vùng I–IV, bấm **Lưu** | Tỷ lệ trong `[0, 100]`, trần `>=` sàn | Lưu `pay_insurance_configs` | Hiển thị rõ tổng `%` mỗi bên | Trần `<` sàn -> lỗi inline |
| `FL03-S03` | `hr_cb_specialist` · Desktop | Quy tắc pháp lý -> Công cụ tính thử | Nhập mức `Gross` (hoặc `Net`), số người phụ thuộc, vùng bảo hiểm, bấm **Tính thử** | Áp dụng đúng thuật toán §1.5 (`tolerance <= 1 VND`) | Chạy pure engine trả breakdown từng bậc thuế & BH 2 phía | Bảng giải thích minh bạch từng đồng | `Net->Gross` không hội tụ -> `422 PAYROLL_NET_TO_GROSS_NOT_CONVERGED` |
| `FL03-S04` | `hr_manager` · Desktop | Quy tắc pháp lý -> `OT` & Thưởng tự động | Cấu hình hệ số `OT` (`150/200/300%`, đêm `+30%`) và quy tắc thưởng tự động (tháng 13, hiệu suất), bấm **Lưu** | Công thức thưởng kiểm AST không circular | Lưu `pay_ot_policies` & `pay_bonus_rules` | Sẵn sàng tự áp dụng khi chạy kỳ lương | Công thức sai -> lỗi inline |

### 3.4. `FL04` — Tạo Kỳ Lương, Nhận Công `S09`, Đầu Vào Tay & Kênh `KPI`
- **Mục tiêu:** Gom đủ dữ liệu công, thưởng, khấu trừ và KPI trước khi bấm tính lương.
- **Điều kiện tiên quyết:** Đã có cấu trúc lương & quy tắc pháp lý hiệu lực.
- **Kết quả sau luồng:** `PayrollRun` (chi tiết hoặc tổng hợp) đầy đủ đầu vào.
- **Liên kết:** `US-R01..03`, `BR-P03`, `AC-R01`, `AC-R03`, `AC-I03`, `AC-I05`.

```mermaid
flowchart LR
    S01["FL04-S01: Tạo PayrollRun"] --> S02["FL04-S02: Nhận công S09"]
    S02 --> S03["FL04-S03: Đầu vào thủ công"]
    S02 --> S04["FL04-S04: Kênh KPI mở"]
    S02 --> S05["FL04-S05: Thưởng tự động"]
```

**Bảng Thao Tác Chi Tiết (`FL04`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL04-S01` | `hr_cb_specialist` · Desktop | Kỳ lương -> Tạo kỳ mới | Chọn tháng/năm, loại (`CHI_TIET`/`TONG_HOP`), phạm vi (toàn tenant/phòng ban/nhóm NV), bấm **Khởi tạo** | Hỗ trợ nhiều bảng lương song song trong 1 tháng (`Q5`) | Tạo `pay_payroll_runs` (`DRAFT`), nạp danh sách NV active | Kỳ lương mới xuất hiện sẵn sàng nạp dữ liệu | Chồng lấn phạm vi trùng tên -> `409` |
| `FL04-S02` | `hr_cb_specialist`, Hệ thống · Desktop | Kỳ lương -> Thẻ Dữ liệu công | Bấm **Đồng bộ công từ Chấm công (S09)** hoặc tự nhận outbox `attendance.timesheet.locked` | Chỉ nhận bảng công đã khóa; NV thiếu công gắn cờ chờ | Gọi `AttendanceTimesheetQueryApi` (`PROPOSED`), idempotent qua `pay_inbox_events` | Bảng công chuẩn, công thực, `ot_minutes` đổ vào kỳ | `attendance` chưa chốt kỳ -> cảnh báo vàng rõ |
| `FL04-S03` | `hr_cb_specialist` · Desktop | Kỳ lương -> Thẻ Đầu vào kỳ | Nhập tay/import thưởng, khấu trừ khác, truy lĩnh/truy thu kèm ghi chú, bấm **Lưu** | Số tiền hợp lệ, ghi rõ lý do audit | Lưu `pay_period_inputs` (`MANUAL`) | Các khoản đầu vào hiển thị đúng cột nhân viên | Kỳ đã `LOCKED` -> chặn `409` |
| `FL04-S04` | Hệ thống / `hr_cb_specialist` · Desktop | Kỳ lương -> Thẻ Kênh `KPI` | Xem dữ liệu từ kênh input mở (`API/outbox` từ `kpi` S11 hoặc `project-task` S18) ánh xạ vào thành phần lương thưởng | Kiểm `idempotency_key` & chữ ký/quyền nội bộ | Ghi `pay_period_inputs` (`KPI_CHANNEL`) | Hiện điểm KPI & số tiền thưởng quy đổi | Chưa có module `kpi` -> trạng thái rỗng, nhập tay bình thường |
| `FL04-S05` | `hr_cb_specialist` · Desktop | Kỳ lương -> Chạy thưởng tự động | Tích chọn quy tắc thưởng (VD tháng 13), bấm **Áp dụng vào kỳ** | Lọc NV đủ điều kiện theo quy tắc | Đánh giá công thức thưởng, ghi `pay_period_inputs` (`AUTO_BONUS`) | Danh sách NV được thưởng & tổng quỹ thưởng | Chạy trùng quy tắc -> thay thế an toàn không cộng đúp |

### 3.5. `FL05` — Chạy Tính Lương (`Gross <-> Net`), Sửa Dòng, Duyệt & Khóa Kỳ
- **Mục tiêu:** Tính lương chính xác `BigDecimal`, kiểm soát sửa tay, duyệt đa cấp và khóa bất biến.
- **Điều kiện tiên quyết:** Đã tạo `PayrollRun` có dữ liệu NV & công.
- **Kết quả sau luồng:** Bảng lương `LOCKED` bất biến, phát `payroll.run.locked`.
- **Liên kết:** `US-R04..07`, `BR-P04`, `BR-P09`, `AC-R02`, `AC-R04..06`.

```mermaid
flowchart LR
    S01["FL05-S01: Chạy tính Gross<->Net"] --> S02["FL05-S02: Sửa dòng có audit"]
    S02 --> S03["FL05-S03: Tính lại toàn kỳ"]
    S01 --> S04["FL05-S04: Duyệt & Khóa kỳ"]
    S04 --> S05["FL05-S05: Mở khóa Admin"]
```

**Bảng Thao Tác Chi Tiết (`FL05`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL05-S01` | `hr_cb_specialist` · Desktop | Kỳ lương -> Bảng lương | Bấm **Chạy tính lương**, chọn bộ thuế/BH hiệu lực (tự chọn theo ngày kỳ), theo dõi thanh tiến độ | Áp dụng đầy đủ §1.5 (`Gross->Net`, `Net->Gross`, `OT`, trừ tạm ứng, chống âm Net) | Chạy pure engine, lưu `pay_run_lines` & `pay_run_line_items` | Bảng lương `CALCULATED` hiện đủ cột tổng chân bảng | Không hội tụ `Net->Gross` -> đánh dấu dòng lỗi rõ |
| `FL05-S02` | `hr_cb_specialist` · Desktop | Kỳ lương -> Chi tiết dòng NV | Nhấp sửa số tiền một thành phần ngoại lệ, bắt buộc nhập **lý do sửa**, bấm **Cập nhật** | Nếu bảng đã `PENDING_APPROVAL`/`APPROVED` tự đánh dấu cần duyệt lại | Ghi `pay_audit_diffs` Tầng 2 (`before/after`), tính lại thuế/net dòng đó | Dòng hiện cờ `Đã chỉnh tay` kèm biểu tượng audit | Thiếu lý do -> lỗi inline; kỳ `LOCKED` -> chặn `409` |
| `FL05-S03` | `hr_cb_specialist` · Desktop | Kỳ lương -> Bảng lương | Khi cấu hình/đầu vào đổi, bấm **Tính lại toàn kỳ (`Recompute`)**, xác nhận | Chống chạy đúp bằng `SELECT FOR UPDATE` trên `pay_payroll_runs` | Tính lại toàn bộ, hủy phiên bản payslip cũ nếu có | Dữ liệu cập nhật nhất quán, tăng `calc_version` | Kỳ đang `LOCKED` -> phải mở khóa trước |
| `FL05-S04` | `hr_manager`, `tenant_admin` · Desktop | Kỳ lương -> Thanh Phê duyệt | Gửi duyệt `workflow` `payroll.run_approval`; Admin duyệt cuối và bấm **Khóa kỳ** | `Maker != Checker` (`SoD`) | Đổi `LOCKED`, phát outbox `payroll.run.locked` sang `accounting` (S17) | Bảng lương bất biến, mở sinh `Payslip` & xuất kế toán | Tự duyệt -> `403 SoD`; còn dòng lỗi chưa xử lý -> chặn `409` |
| `FL05-S05` | `tenant_admin` · Desktop | Kỳ lương -> Mở khóa kỳ | Bấm **Mở khóa kỳ**, nhập lý do kiểm toán `>= 20` ký tự, bấm **Xác nhận** | Chỉ `tenant_admin` được phép | Đưa về `DRAFT`, ghi audit Tầng 2 mức `CRITICAL` | Cho phép tính lại & duyệt lại từ đầu | Sai quyền -> `403`; thiếu lý do -> lỗi inline |

### 3.6. `FL06` — Tạm Ứng Lương, Dư Nợ & Tự Cấn Trừ Kỳ Sau
- **Mục tiêu:** Kiểm soát đăng ký tạm ứng không vượt trần `% net` và tự động trừ vào kỳ lương kế tiếp.
- **Điều kiện tiên quyết:** Nhân viên đang hoạt động.
- **Kết quả sau luồng:** Sổ dư nợ chính xác, cấn trừ tự động & sạch.
- **Liên kết:** `BR-P12`, `AC-I04`.

```mermaid
flowchart LR
    S01["FL06-S01: Đăng ký tạm ứng"] --> S02["FL06-S02: Duyệt & Giải ngân"]
    S02 --> S03["FL06-S03: Sổ dư nợ tạm ứng"]
    S03 --> S04["FL06-S04: Tự trừ kỳ lương sau"]
```

**Bảng Thao Tác Chi Tiết (`FL06`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL06-S01` | `employee` · Desktop | Tạm ứng -> Đăng ký mới | Nhập số tiền tạm ứng, kỳ dự kiến trừ, lý do, bấm **Gửi duyệt** | Số tiền `<= prev_net * max_advance_pct` (mặc định `50%`) | Lưu `pay_employee_advances`, chạy `workflow` `payroll.advance` | Trạng thái `Chờ duyệt` | Vượt trần `% net` -> `409 PAYROLL_ADVANCE_LIMIT_EXCEEDED` |
| `FL06-S02` | `dept_manager`, `hr_manager` · Desktop | Tạm ứng -> Ngăn chi tiết | Bấm **Phê duyệt** (sau đó đánh dấu **Đã giải ngân**) | `approver_user_id != employee_user_id` (`SoD`) | Ghi sổ dư nợ tạm ứng tăng lên | Trạng thái `Đang dư nợ`, chờ cấn trừ | Tự duyệt -> `403 SoD` |
| `FL06-S03` | `hr_cb_specialist` · Desktop | Tạm ứng -> Sổ dư nợ | Lọc theo nhân viên/phòng ban/trạng thái; xem lịch sử vay & trừ nợ từng kỳ | Đồng bộ URL | Truy vấn `pay_advance_ledger` | Tổng dư nợ toàn công ty hiển thị cố định chân bảng | Rỗng -> thông báo chưa có dư nợ |
| `FL06-S04` | Hệ thống / `hr_cb_specialist` · Desktop | Chạy kỳ lương (`FL05-S01`) | Tự động lấy toàn bộ dư nợ đến hạn (kể cả `accounting.advance.payroll_deduct` nếu bật) để trừ khỏi `Net` | Nếu vượt Net, kích hoạt `pay_negative_net_carryovers` | Giảm dư nợ tạm ứng, cập nhật `SETTLED` khi dư nợ = `0` | Phiếu lương hiển thị rõ dòng khấu trừ tạm ứng | Kỳ lương bị mở khóa -> hoàn trả lại dư nợ tự động |

### 3.7. `FL07` — Sinh `Payslip`, Batch Mail-Merge (`S16`) & Xác Nhận Nhân Viên
- **Mục tiêu:** Minh bạch từng khoản thu nhập/khấu trừ/BH DN đến từng nhân viên và đóng vòng xác nhận trước chi trả.
- **Điều kiện tiên quyết:** Kỳ lương đã `APPROVED`/`LOCKED`.
- **Kết quả sau luồng:** Phiếu lương PDF gửi hàng loạt qua S16, ghi nhận xác nhận/từ chối.
- **Liên kết:** `US-P01..04`, `BR-P11`, `BR-P13`, `AC-P01`, `AC-P02`.

```mermaid
flowchart LR
    S01["FL07-S01: Sinh Payslip"] --> S02["FL07-S02: Batch Email S16"]
    S02 --> S03["FL07-S03: NV xem/tải PDF"]
    S03 --> S04["FL07-S04: NV xác nhận/từ chối"]
    S04 --> S05["FL07-S05: HR chốt quá hạn"]
```

**Bảng Thao Tác Chi Tiết (`FL07`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL07-S01` | `hr_cb_specialist` · Desktop | Phiếu lương -> Sinh hàng loạt | Chọn kỳ lương đã duyệt -> bấm **Sinh phiếu lương (`Publish`)** | Pin `structure_version` & `calc_version` | Tạo `pay_payslips`, phát `payroll.payslip.published` | Danh sách phiếu lương `PUBLISHED` sẵn sàng gửi | Kỳ chưa duyệt -> chặn `409` |
| `FL07-S02` | `hr_cb_specialist` · Desktop | Phiếu lương -> Gửi hàng loạt | Bấm **Gửi Email phiếu lương hàng loạt** qua Ngăn `doc-output` (`PAY_TPL_PAYSLIP`) | Mỗi NV chỉ nhận đúng 1 PDF của chính mình (cấm lộ chéo) | Gọi `DocumentEmailApi` (`document-template` S16) | Tiến độ gửi hiển thị rõ `Đã gửi / Lỗi` | `document-template` tắt -> khóa nút gửi |
| `FL07-S03` | `employee` · Desktop | Phiếu lương của tôi | Chọn tháng/năm, xem chi tiết thu nhập/khấu trừ/BH DN, bấm **Tải PDF** | Chỉ quyền `payroll:self:read` của chính `current_user_id` | Ghi log **xem** nhạy cảm (`pay_access_logs`), gọi `DocumentOutputApi` | Xem & tải phiếu lương cá nhân | Truy cập ID người khác -> `403` |
| `FL07-S04` | `employee` · Desktop | Phiếu lương của tôi | Bấm **Xác nhận đúng** hoặc **Phản hồi / Từ chối** (nhập ghi chú sai lệch) | Từ chối bắt buộc có ghi chú | Cập nhật `pay_payslips`, đẩy trạng thái ngược về bảng lương HR | Huy hiệu `Đã xác nhận` / `Có thắc mắc` kèm ghi chú | Bỏ trống ghi chú khi từ chối -> lỗi inline |
| `FL07-S05` | `hr_manager` · Desktop | Phiếu lương -> Theo dõi xác nhận | Lọc NV chưa xác nhận khi quá hạn -> bấm **Chốt quá hạn (`Force Close`)** | Ghi rõ ngày giờ chốt | Chuyển `FORCE_CLOSED` (`unconfirmed_flag = true`), không kẹt chi trả | Bảng lương sẵn sàng đóng thanh toán | Có NV đang `DISPUTED` -> cảnh báo kiểm tra trước khi chốt |

### 3.8. `FL08` — Phân Tích Chi Phí Lương, `Pay Band` & Báo Cáo Team
- **Mục tiêu:** Cung cấp góc nhìn chi phí lương tức thời, công bằng nội bộ theo khung lương và theo dõi ngân sách nhóm.
- **Điều kiện tiên quyết:** Đã có tối thiểu 1 kỳ lương `APPROVED`/`LOCKED`.
- **Kết quả sau luồng:** Dashboard, biểu đồ `PayBand` và file Excel phân tích.
- **Liên kết:** `US-A01..04`, `AC-A01..04`.

```mermaid
flowchart LR
    S01["FL08-S01: Dashboard chi phí"] --> S04["FL08-S04: Xuất Excel"]
    S02["FL08-S02: Pay Band Analytics"] --> S04
    S03["FL08-S03: Báo cáo team"] --> S04
```

**Bảng Thao Tác Chi Tiết (`FL08`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL08-S01` | `hr_manager`, `tenant_admin` · Desktop | Phân tích lương -> Tổng quan | Lọc theo kỳ/phòng ban/loại thành phần; xem chi phí theo thời gian, đơn vị & cấu trúc `Gross/BH DN/Net` | Đồng bộ URL | Truy vấn tổng hợp `pay_run_lines` có chỉ mục | Thẻ KPI tổng quỹ lương & biểu đồ cột/cơ cấu | Kỳ chưa khóa -> trạng thái rỗng |
| `FL08-S02` | `hr_manager` · Desktop | Phân tích lương -> `Pay Band` | Chọn chức danh/bậc, xem `min / mid / max`, trung vị thực tế & vị trí từng nhân viên (`Compa-Ratio %`) | Quyền `payroll:read` | Tính phân vị từ `pay_employee_assignments` & `pay_bands` | Tô nổi nhân sự dưới khung hoặc vượt khung | Chức danh chưa có `PayBand` -> cảnh báo cấu hình |
| `FL08-S03` | `dept_manager` · Desktop | Phân tích lương -> Nhóm của tôi | Lọc theo tháng, xem tổng quỹ lương & biến động nhóm thuộc phạm vi `DEPT` | Không lộ lương phòng ban khác | Áp `ScopeProjectionService` (`DEPT`) | Bảng tổng hợp team chuẩn quyền | Cố truyền `departmentId` ngoài scope -> `403` |
| `FL08-S04` | `hr_cb_specialist`, `hr_manager` · Desktop | Phân tích lương -> Xuất tệp | Bấm **Xuất Excel phân tích** | Ghi log tải dữ liệu nhạy cảm | Gọi `DocumentOutputApi` (`PAY_TPL_ANALYTICS`) | Tải file XLSX đúng bộ lọc hiện tại | `document-template` tắt -> khóa nút xuất |

### 3.9. `FL09` — Xuất Kế Toán `payroll-ready`, BHXH & Đồng Bộ `accounting` (S17)
- **Mục tiêu:** Bàn giao bảng lương sạch cho bộ phận kế toán qua Excel theo mẫu tenant và outbox tự động.
- **Điều kiện tiên quyết:** Kỳ lương đã `LOCKED`.
- **Kết quả sau luồng:** File XLSX chuẩn mẫu tenant, tổng hợp BHXH và trạng thái outbox sang `accounting`.
- **Liên kết:** `US-I01`, `BR-P11`, `BR-P13`, `AC-I01`.

```mermaid
flowchart LR
    S01["FL09-S01: Mẫu cột Excel"] --> S02["FL09-S02: Xuất payroll-ready / BHXH"]
    S02 --> S03["FL09-S03: Theo dõi outbox S17"]
```

**Bảng Thao Tác Chi Tiết (`FL09`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL09-S01` | `hr_cb_specialist` · Desktop | Xuất kế toán -> Mẫu cột | Chọn/sắp xếp cột cần xuất (`Mã NV, Họ tên, Phòng ban, Gross, BH NLĐ, BH DN, Thuế TNCN, Net, Tạm ứng`), bấm **Lưu mẫu** | Lưu theo tenant | Lưu `pay_export_templates` | Mẫu sẵn sàng dùng cho các kỳ sau | Không chọn cột nào -> lỗi inline |
| `FL09-S02` | `hr_cb_specialist` · Desktop | Xuất kế toán -> Xuất tệp | Chọn kỳ đã khóa, bấm **Xuất Excel kế toán** hoặc **Xuất tổng hợp BHXH** | Ghi audit xuất tệp nhạy cảm | Gọi `DocumentOutputApi` (`PAY_TPL_EXPORT_ACC` / `PAY_TPL_BHXH_SUMMARY`) | Tải file XLSX đúng định dạng | Kỳ chưa `LOCKED` -> chặn `409` |
| `FL09-S03` | `hr_cb_specialist`, `tenant_admin` · Desktop | Xuất kế toán -> Đồng bộ S17 | Xem trạng thái gửi sự kiện `payroll.run.locked` sang `accounting` (S17); bấm **Gửi lại** nếu lỗi | Idempotent theo `event_id` | Đọc `module_outbox_events` | Hiện rõ `Đã đồng bộ` / `Chờ accounting` | `accounting` chưa cài -> giữ trạng thái chờ an toàn |

### 3.10. `FL10` — Kiểm Toán Nhạy Cảm (`Xem/Sửa`), Tách Quyền & Chính Sách Tenant
- **Mục tiêu:** Bảo vệ tuyệt đối dữ liệu lương nhạy cảm, ghi nhận cả lượt xem lẫn lượt sửa.
- **Điều kiện tiên quyết:** Vai trò `payroll_auditor` / `tenant_admin`.
- **Kết quả sau luồng:** Xem trọn 4 tầng audit; lưu chính sách Tenant và xóa cache Redis.
- **Liên kết:** `BR-P05`, `BR-P10`, `BR-P19`, `AC-I07`.

```mermaid
flowchart LR
    S01["FL10-S01: Drawer Audit 4 tầng"] --> S02["FL10-S02: Log Xem payroll:read"]
    S02 --> S03["FL10-S03: Chính sách Tenant"]
```

**Bảng Thao Tác Chi Tiết (`FL10`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL10-S01` | `payroll_auditor`, `tenant_admin` · Desktop | Mọi chứng từ lương -> `?drawer=audit` | Chuyển 4 thẻ: **Lịch sử duyệt**, **Diff sửa lương**, **Chuỗi liên kết**, **Lịch sử xem dữ liệu** | Chỉ quyền `payroll:audit:read` | Đọc 4 bảng bất biến (`pay_approval_logs`, `pay_audit_diffs`, `pay_lineage`, `pay_access_logs`) | Hiển thị đầy đủ lịch sử không thể xóa | Thiếu quyền -> `403` |
| `FL10-S02` | Hệ thống (tự động) · Desktop | Mọi API đọc lương | Ghi nhận mỗi lần người dùng mở bảng lương, tải payslip hoặc xuất Excel | Cấm lưu số tiền nhạy cảm vào log plain-text ngoài bảng bảo vệ | Ghi `pay_access_logs` (`actor_user_id`, `action`, `target_id`, `client_ip`) | Kiểm toán thấy rõ ai đã xem lương ai lúc nào | Thiếu `payroll:read` -> `403` |
| `FL10-S03` | `tenant_admin` · Desktop | Cài đặt Lương -> Chính sách | Chỉnh làm tròn tiền, trần `% tạm ứng`, `carryover_negative_net`, chế độ chờ `S09`, và cờ `sod_relaxed_small_team`, bấm **Lưu** | Bật `sod_relaxed_small_team` bắt buộc lý do `>= 20` ký tự | Lưu `pay_tenant_policies`, ghi diff Tầng 2 (`CRITICAL`), xóa cache Redis | Toast thành công, áp dụng ngay | Thiếu lý do -> lỗi inline `400` |

### 3.11. `FL11` — Biểu Mẫu Động (`form` S08) & Xuất Mẫu (`document-template` S16)
- **Mục tiêu:** Tái sử dụng 100% hạ tầng Form Builder & Document Template.
- **Điều kiện tiên quyết:** Module `form`/`document-template` đang `ACTIVE`.
- **Kết quả sau luồng:** Form 3 tầng giữ nguyên trường lõi; bản in đúng `form_version`.
- **Liên kết:** `BR-P13`, `BR-P14`, `AC-S04`, `AC-P01`.

```mermaid
flowchart LR
    S01["FL11-S01: Form 3 tầng (S08)"] --> S02["FL11-S02: Render form_version"]
    S02 --> S03["FL11-S03: Drawer doc-output (S16)"]
```

**Bảng Thao Tác Chi Tiết (`FL11`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL11-S01` | `tenant_admin` · Desktop | Cài đặt Lương -> Biểu mẫu | Bấm **Mở thiết kế biểu mẫu** bên cạnh 1 trong 5 biểu mẫu mặc định | Khóa cứng trường lõi (số tiền, công, BH, thuế, net, ngày hiệu lực) | Điều hướng sang `/apps/form` với `moduleKey=payroll` | Trường phụ lưu `custom_fields_data JSONB` | `form` tắt -> khóa nút mở |
| `FL11-S02` | `hr_cb_specialist`, `employee` · Desktop & Mobile | Mọi ngăn chi tiết | Mở lại quyết định/đơn tạm ứng lịch sử để xem trường mở rộng | Đọc `form_id`, `form_version` | Gọi `FormDefinitionQueryApi` (in-process) | Hiển thị đúng cấu trúc thời điểm lập | Mất version cũ -> key-value localize |
| `FL11-S03` | `hr_cb_specialist`, `employee` · Desktop & Mobile | Ngăn `?drawer=doc-output` | Chọn mẫu (`Payslip`, `Quyết định`, `Excel kế toán`, `BHXH`, `Analytics`), bấm **Tải tệp / Gửi email** | Ghi log tải/gửi nhạy cảm | Gọi `DocumentOutputApi` / `DocumentEmailApi` | Xem trước/tải tệp chuẩn `QR Verify` | `document-template` tắt -> khóa nút xuất |

### 3.12. `FL12` — Lọc Bảng Lương, `Sticky Scroll Table`, `Split-View` & `Context Menu`
- **Mục tiêu:** Đảm bảo thao tác rà soát hàng trăm nhân viên mượt mà, cố định Header/Footer.
- **Điều kiện tiên quyết:** Có dữ liệu `PayrollRun`.
- **Kết quả sau luồng:** Bảng `100` dòng/trang đồng bộ URL, `Split-View` chi tiết & menu chuột phải.
- **Liên kết:** `AC-I07`.

```mermaid
flowchart LR
    S01["FL12-S01: Lọc URL"] --> S02["FL12-S02: Cột & 100/trang"]
    S02 --> S03["FL12-S03: Split-View dòng NV"]
    S02 --> S04["FL12-S04: Context Menu"]
```

**Bảng Thao Tác Chi Tiết (`FL12`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL12-S01` | `hr_cb_specialist`, `hr_manager` · Desktop | Bảng lương | Lọc theo tên/mã NV, phòng ban, trạng thái xác nhận, cờ chỉnh tay; F5 giữ nguyên bộ lọc | Đồng bộ 100% URL | Truy vấn `GET /runs/{id}/lines` có index | Bảng cập nhật tức thì | Enum lọc sai -> `400` |
| `FL12-S02` | `hr_cb_specialist` · Desktop | Bảng lương | Mở **Tùy chỉnh cột** để ẩn/hiện & đổi thứ tự cột, chọn `20/50/100/200` dòng (mặc định `100`) | Header & Footer tổng cộng cố định | Lưu tùy chọn cá nhân, gửi `size` tường minh | Chân bảng tổng quỹ luôn hiển thị đủ | Lọc rỗng -> hiện nút `Xóa lọc` |
| `FL12-S03` | `hr_cb_specialist` · Desktop | Bảng lương (`Split-View`) | Nhấp 1 dòng nhân viên -> mở khung phải đối chiếu công `S09`, `Gross/BH/Thuế/Net` & ghi chú chỉnh tay | Đọc `pay_run_line_items` | Đồng bộ `?selectedId=...` lên URL | Rà soát từng thành phần cực nhanh không đóng bảng | Thiếu quyền -> `403` |
| `FL12-S04` | `hr_cb_specialist` · Desktop | Bảng lương | Chuột phải dòng NV -> (*Sửa thành phần, Xem Audit, Xem Payslip, Gửi lại email*) | Ẩn mục không đủ quyền/trạng thái | Dùng `ContextMenuService` `@shared/*` | Mở nhanh ngăn tương ứng | Không emoji, 100% i18n |

### 3.13. `FL13` — Trải Nghiệm Di Động Ionic (`390x844px`, Touch Target `>= 40px`)
- **Mục tiêu:** Đảm bảo nhân viên xem/xác nhận phiếu lương, tạm ứng và sếp duyệt nhanh thuận tiện trên điện thoại.
- **Điều kiện tiên quyết:** Thiết bị emulating `390x844px`.
- **Kết quả sau luồng:** Thao tác mượt, `overflow = 0`, touch target `>= 40px`.
- **Liên kết:** `US-I02`, `AC-I06`, `AC-R05`.

```mermaid
flowchart LR
    S01["FL13-S01: Xem Payslip"] --> S02["FL13-S02: Tải/Chia sẻ PDF"]
    S01 --> S03["FL13-S03: Xác nhận/Từ chối"]
    S04["FL13-S04: Tạm ứng Mobile"]
    S05["FL13-S05: Duyệt nhanh"]
```

**Bảng Thao Tác Chi Tiết (`FL13`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL13-S01` | `employee` · Mobile | Mobile -> Tab Phiếu lương | Chọn tháng/năm, xem tóm tắt `Gross / BH / Thuế / Net` | Chỉ `payroll:self:read`, `overflow = 0` | Gọi `GET /my-payslips`, ghi `pay_access_logs` | Thẻ phiếu lương rõ gọn | Chưa có phiếu -> trạng thái rỗng |
| `FL13-S02` | `employee` · Mobile | Mobile -> Action Sheet `...` | Chạm `...` (`>= 40px`) -> **Tải / Chia sẻ PDF** | Kiểm quyền chính chủ | Gọi `DocumentOutputApi` (`PAY_TPL_PAYSLIP`) | Mở/chia sẻ file PDF | `document-template` tắt -> khóa nút |
| `FL13-S03` | `employee` · Mobile | Mobile -> Chi tiết phiếu lương | Chạm **Xác nhận đúng** hoặc **Từ chối** (nhập ghi chú) | Nút `>= 40x40px` | Gọi `POST /payslips/{id}/confirm` | Huy hiệu trạng thái cập nhật ngay | Thiếu ghi chú từ chối -> lỗi inline |
| `FL13-S04` | `employee` · Mobile | Mobile -> Tab Tạm ứng | Xem dư nợ và gửi đăng ký tạm ứng nhanh | Kiểm trần `% net` | Gọi `POST /advances` | Thẻ hiện trạng thái `Chờ duyệt` | Vượt trần -> báo rõ lý do |
| `FL13-S05` | `dept_manager`, `hr_manager`, `tenant_admin` · Mobile | Mobile -> Tab Cần duyệt | Mở thẻ chờ duyệt (`Bảng lương / Quyết định / Tạm ứng`), chạm **Duyệt / Từ chối** | Kiểm `SoD` đầy đủ | Gọi API quyết định `workflow` | Cập nhật số đếm hàng đợi | Tự duyệt -> `403 SoD` |

### 3.14. `FL14` — Gói Khởi Tạo DN Nhỏ (`SME Starter Pack`) & Dữ Liệu Mẫu Test 2 Lớp
- **Mục tiêu:** Bật `payroll` dùng ngay không cần nhập tay từ đầu; QA/chủ DN nạp & xóa dữ liệu mẫu an toàn.
- **Điều kiện tiên quyết:** Module `payroll` được bật.
- **Kết quả sau luồng:** Lớp A sẵn sàng 0 giao dịch giả; Lớp B (`Công ty Minh An`) nạp/xóa sạch `is_demo_data = true`.
- **Liên kết:** `US-D01..04`, `BR-P17..20`, `AC-D01..04`.

```mermaid
flowchart LR
    S01["FL14-S01: Tự bootstrap Lớp A"] --> S02["FL14-S02: Readiness & Đồng bộ"]
    S02 --> S03["FL14-S03: Nạp mẫu Lớp B (Minh An)"]
    S03 --> S04["FL14-S04: Xóa sạch DEMO"]
```

**Bảng Thao Tác Chi Tiết (`FL14`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL14-S01` | Hệ thống (tự động) | Cài đặt Lương -> Gói Khởi tạo SME | Tự chạy khi bật module | Idempotent; **0 giao dịch giả** | Chạy 6 seeders Lớp A (`Catalog`, `Components/Allowances`, `Tax/Ins 2026`, `Policy`, `Form/DocTpl`, `Workflow`) | 6 hạng mục báo `Sẵn sàng` | Module phụ thuộc tắt -> `Chờ đồng bộ` |
| `FL14-S02` | `tenant_admin` · Desktop | Cài đặt Lương -> Gói Khởi tạo SME | Xem **`SME Readiness Checklist`**, bấm **Đồng bộ phần thiếu** | Không ghi đè bản đã chỉnh | Gọi `POST /api/v1/payroll/settings/bootstrap-defaults` | Hiện số mục đã bổ sung | Lỗi DB -> rollback nhóm lỗi |
| `FL14-S03` | `tenant_admin` · Desktop | Cài đặt Lương -> Ngăn Nạp mẫu | Bấm **Nạp dữ liệu mẫu dùng thử** (`Công ty Minh An` — `DEMO-*`), bấm **Xác nhận** | Không chạy production; gắn `is_demo_data = true` | Gọi `POST /api/v1/payroll/settings/demo-data/seed` | Hiện số bản ghi mẫu & nút xóa sạch | Đã nạp -> idempotent không nhân đôi |
| `FL14-S04` | `tenant_admin` · Desktop | Cài đặt Lương -> Ngăn Xóa mẫu | Bấm **Xóa sạch dữ liệu mẫu**, nhập cụm xác nhận ngắn, bấm **Xác nhận xóa** | CHỈ xóa `is_demo_data = true` thuộc tenant | Gọi `POST /api/v1/payroll/settings/demo-data/reset` | Giữ nguyên 100% dữ liệu thật & Lớp A | Có bản ghi thật tham chiếu -> chặn phần vướng FK |

---

## 4. Bộ Quy Tắc (`BR-P01`–`BR-P20`), Edge Cases (`E01`–`E15`) & 29 User Stories

### 4.1. Quy Tắc Nghiệp Vụ (`BR-P01` – `BR-P20`)
- `BR-P01` đến `BR-P13`: **giữ nguyên từ `ANL-S10-001` v0.2** (thành phần thuần không circular; thuế/BH versioned; nhận công từ timesheet khóa; khóa kỳ 1 chiều; tách quyền `payroll:read` + audit; công thức OT; thuế lũy tiến slabs; quyết định `effective-dated`; làm tròn & không âm Net; cô lập multi-tenant; outbox `payroll.run.locked`/`payslip.published`; tạm ứng có dư nợ; ủy quyền `document-template` S16).
- **`BR-P14` (Bảo vệ trường lõi `form`):** khóa cứng trường số tiền, công, BH, thuế, net, ngày hiệu lực (`FL11-S01`).
- **`BR-P15` (`SoD` theo `userId`):** `PaySodGuard` cấm tự duyệt quyết định lương, bảng lương và tạm ứng (`FL02-S02`, `FL05-S04`, `FL06-S02`).
- **`BR-P16` (Nhật ký xem nhạy cảm `pay_access_logs`):** ghi nhận mọi lượt xem bảng lương, tải payslip, xuất Excel (`FL10-S02`).
- **`BR-P17` (Auto-Bootstrap Lớp A 0 giao dịch giả):** bật module tự tạo đủ 6 nhóm cấu hình SME mặc định (`FL14-S01`).
- **`BR-P18` (Không ghi đè tùy biến):** `bootstrap-defaults` chỉ bổ sung mục thiếu (`FL14-S02`).
- **`BR-P19` (`SoD` đội siêu nhỏ có kiểm toán):** mặc định `sod_relaxed_small_team = false`; bật `true` bắt buộc lý do `>= 20` ký tự + log `CRITICAL` (`FL10-S03`).
- **`BR-P20` (Cách ly dữ liệu mẫu Lớp B):** mọi dữ liệu mẫu gắn `is_demo_data = true` / `DEMO-*`; reset chỉ xóa dữ liệu mẫu (`FL14-S03`, `FL14-S04`).

### 4.2. Edge Cases (`E01` – `E15`)
- `E01`–`E10`: giữ nguyên từ `v0.2` (vào/nghỉ giữa kỳ; đổi cấu trúc giữa kỳ; luật thuế/BH đổi giữa năm; lương Net công ty chịu; phụ thuộc đổi giữa kỳ; chạy nhiều lần/tháng; thuế âm = 0; chạy lại sau duyệt; attendance chưa chốt kỳ; 1 đồng tiền VND/tenant).
- **`E11` (`Net->Gross` không hội tụ):** trả `422 PAYROLL_NET_TO_GROSS_NOT_CONVERGED`, đánh dấu dòng cần rà lại (`FL03-S03`, `FL05-S01`).
- **`E12` (Khấu trừ tạm ứng vượt `Net`):** áp `Net = 0`, đẩy phần dư vào `pay_negative_net_carryovers` (`FL06-S04`).
- **`E13` (Bootstrap khi module phụ thuộc tắt):** đánh dấu `Chờ đồng bộ` không lỗi giao dịch (`FL14-S01`).
- **`E14` (Dữ liệu thật tham chiếu `DEMO`):** reset chặn riêng phần vướng FK thật và báo rõ (`FL14-S04`).
- **`E15` (Hai quản trị viên bấm `Tính lại` / `Khóa kỳ` đồng thời):** khóa `SELECT FOR UPDATE` trên `pay_payroll_runs` (`FL05-S03`, `FL05-S04`).

### 4.3. Danh Sách 29 User Stories
- Giữ nguyên 25 US từ `v0.2`: `US-S01`–`US-S04`, `US-T01`–`US-T03`, `US-R01`–`US-R07`, `US-P01`–`US-P04`, `US-A01`–`US-A04`, `US-I01`–`US-I03`.
- Thêm 4 US Gói SME: **`US-D01`** (5 form & 5 mẫu in mặc định, `AC-D01`), **`US-D02`** (6 danh mục, 15 thành phần/10+ phụ cấp, bộ thuế/BH 2026 & chính sách SME, `AC-D02`), **`US-D03`** (6 quy trình `payroll.*` & `SoD` đội nhỏ có audit, `AC-D03`), **`US-D04`** (dữ liệu mẫu Minh An 2 lớp & reset sạch, `AC-D04`).

---

## 5. Yêu Cầu Giao Diện, Copy Nghiệp Vụ & Tiêu Chí Phi Chức Năng (`NFR Upfront`)

Tuân thủ [agent_ba.md](../../../../.agents/rules/agent_ba.md) §4–§5 và [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7–§13: 100% i18n `vi`/`en`, 0 emoji Unicode, 0 từ kỹ thuật trong copy; 1 `<h1>`/màn; control desktop `32±1px` / mobile `>= 40px`; `app-table` cố định Header/Footer mặc định `100` dòng/trang + `ContextMenuService`; key context `openerp.ctx.v1.payroll.<tenantId>.<userId>`; Stable ID `payroll-*`; `no-cache` cho `/modules/payroll/**`.

| Nhóm luồng | Desktop (`1440x1000`, `1366x768`, `840x700`) | Mobile (`390x844`, low `911x433`) | Ghi chú |
| :--- | :---: | :---: | :--- |
| `FL01`–`FL05`, `FL08`–`FL12`, `FL14` | Đầy đủ | Xem tóm tắt / khóa cấu hình | Tính lương & phân tích giữ trên Desktop |
| `FL06`, `FL07`, `FL13` (Payslip, Xác nhận, Tạm ứng, Duyệt nhanh) | Đầy đủ | Đầy đủ `>= 40px` | Tối ưu thao tác cá nhân & phê duyệt |

### Ghi chú kỹ thuật (không hiển thị UI)
- Module #15 `payroll`, `@PersistenceUnit("pu-payroll")`, schema `public`, **34 bảng `pay_*`** + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, Flyway `V12.22.0`/`V12.23.0`.
- Formula engine dùng parser AST an toàn (cấm `eval`/scripting engine không sandbox); tiền tệ dùng `BigDecimal` `NUMERIC(19,4)`.

---

## Phụ Lục A — 5 Biểu Mẫu Mặc Định (`form`) & 5 Mẫu In/Email Mặc Định (`document-template`)

### A.1. 5 Biểu Mẫu Mặc Định (Lớp A)
| Mã biểu mẫu | Đối tượng áp dụng | Trường lõi khóa (`system_locked`) | Trường mở rộng SME |
| :--- | :--- | :--- | :--- |
| `PAY_DECISION_FORM` | Quyết định lương | Số QĐ, loại, nhân viên, mức mới, ngày hiệu lực | Lý do đánh giá, người đề xuất, tệp đính kèm |
| `PAY_ADVANCE_FORM` | Đăng ký tạm ứng | Nhân viên, số tiền, kỳ trừ, lý do | Mục đích khẩn, tài khoản nhận |
| `PAY_INPUT_FORM` | Đầu vào kỳ thủ công | Kỳ lương, nhân viên, thành phần, số tiền | Diễn giải chứng từ, tệp minh chứng |
| `PAY_DISPUTE_FORM` | Phản hồi phiếu lương | Phiếu lương, lý do, ghi chú | Ảnh/tệp đối chiếu công |
| `PAY_COMPONENT_FORM` | Thành phần lương | Mã, loại, công thức, cờ miễn thuế | Ghi chú chính sách nội bộ |

### A.2. 5 Mẫu In & Email Mặc Định (`document-template`, Lớp A)
| Mã mẫu | Tên mẫu | Định dạng | Đặc tính động |
| :--- | :--- | :--- | :--- |
| `PAY_TPL_PAYSLIP` | Phiếu lương cá nhân (`Payslip`) | PDF + Email | Breakdown 3 nhóm + Batch Mail-Merge riêng từng NV |
| `PAY_TPL_DECISION` | Quyết định lương / thưởng | PDF / DOCX | Khung chữ ký giữ chỗ, `Watermark`, `QR Verify` |
| `PAY_TPL_EXPORT_ACC` | Bảng lương `payroll-ready` kế toán | XLSX | Theo mẫu cột `pay_export_templates` của tenant |
| `PAY_TPL_BHXH_SUMMARY` | Bảng tổng hợp BHXH/BHYT/BHTN | XLSX / PDF | Tách phía NLĐ & phía DN |
| `PAY_TPL_ANALYTICS` | Báo cáo phân tích chi phí lương | XLSX / PDF | Tổng hợp theo phòng ban & thành phần |

---

## Phụ Lục B — 6 Nhóm Danh Mục, 15 Thành Phần/10+ Phụ Cấp, Thuế/BH 2026 & Chính Sách SME

1. **6 Nhóm danh mục (`catalog` & seed nội bộ, Lớp A):** `PAY_COMPONENT_CATEGORY`, `PAY_DECISION_TYPE`, `PAY_ADVANCE_REASON`, `PAY_REGION_ZONE` (Vùng I–IV), `PAY_INSURANCE_TYPE` (`BHXH`, `BHYT`, `BHTN`), `PAY_EXPORT_COLUMN_PRESET`.
2. **15 Thành phần lương mặc định (gồm 10+ phụ cấp chuẩn):** `BASIC_SALARY`, `ALLOW_LUNCH` (miễn thuế trong định mức), `ALLOW_FUEL`, `ALLOW_PHONE`, `ALLOW_ATTENDANCE`, `ALLOW_RESPONSIBILITY`, `ALLOW_HOUSING`, `ALLOW_MATERNITY`, `ALLOW_SICKNESS`, `ALLOW_BUSINESS_TRIP`, `ALLOW_NIGHT_SHIFT`, `OT_PAY`, `BONUS_KPI`, `BONUS_13TH`, `ADVANCE_DEDUCTION`.
3. **Bộ Thuế & Bảo hiểm tham chiếu 2026:** giảm trừ bản thân `15.500.000`, phụ thuộc `6.200.000`, biểu 7 bậc (`5/10/15/20/25/30/35%`); `BH NLĐ 10.5%` / `BH DN 21.5%`; `OT 150/200/300% + đêm 30%`. *(Lưu ý: kiểm chứng văn bản pháp lý chính thức trước khi go-live production.)*
4. **Chính sách SME (`pay_tenant_policies`):** `round_mode = VND_INTEGER`, `max_advance_pct = 50.00`, `carryover_negative_net = true`, `require_attendance_lock = false` (cảnh báo khi chưa chốt), `sod_relaxed_small_team = false`.

---

## Phụ Lục C — 6 Quy Trình Phê Duyệt Cơ Bản Mặc Định (`workflow`, Lớp A)

| Definition Key | Nghiệp vụ áp dụng | Luồng duyệt DN nhỏ (`PUBLISHED v1`) | SLA |
| :--- | :--- | :--- | :--- |
| `payroll.salary_decision` | Quyết định tăng lương/thưởng | C&B lập -> Trưởng HR -> Admin/GĐ | 24h |
| `payroll.run_approval` | Duyệt bảng lương kỳ | C&B trình -> Trưởng HR -> Admin/GĐ khóa kỳ | 24h |
| `payroll.advance` | Đăng ký tạm ứng lương | NV lập -> QL BP -> Trưởng HR | 12h |
| `payroll.manual_adjustment` | Sửa dòng bảng lương sau tính | C&B đề xuất -> Trưởng HR xác nhận | 8h |
| `payroll.period_reopen` | Mở khóa kỳ lương đã khóa | Trưởng HR đề xuất -> Admin duyệt (`CRITICAL`) | 24h |
| `payroll.tax_ins_config` | Đổi quy tắc Thuế / Bảo hiểm | C&B/HR lập -> Admin duyệt (`Maker-Checker`) | 24h |

---

## Phụ Lục D — Bộ Dữ Liệu Mẫu Test 2 Lớp (`Công ty TNHH TM & SX Minh An` — Lớp B)

> Đồng nhất với Sprint 15, 17, 18. Toàn bộ gắn **`is_demo_data = true`** và tiền tố **`DEMO-*`**, không chạy trong Flyway production, chỉ nạp opt-in qua `FL14-S03` và xóa sạch qua `FL14-S04`.

- **3 `PayBand` mẫu:** `DEMO-PB-DEV` (Kỹ thuật), `DEMO-PB-SALES` (Kinh doanh), `DEMO-PB-OPS` (Vận hành) kèm `1` nhân viên dưới khung để test cảnh báo.
- **2 Cấu trúc lương:** `DEMO-STR-GROSS` (`Gross -> Net`) và `DEMO-STR-NET` (`Net -> Gross` công ty chịu thuế).
- **1 Quyết định lương** (`DEMO-QD-001`, tăng lương hiệu lực giữa tháng để test `E02`) & **1 Tạm ứng** (`DEMO-TU-001`, `50%` net).
- **1 Kỳ lương mẫu** (`DEMO-RUN-2026-11`, `6` nhân viên đủ các trường hợp: thường, OT cuối tuần/lễ, có người phụ thuộc, lương `Net`, có tạm ứng cấn trừ, và `1` nhân viên phản hồi `DISPUTED`).

---

## 6. Checklist Cổng Review Điểm 1 (BA Operational Flow Gate)

- [x] Đủ **14 luồng `FL01`–`FL14`** và **58 thao tác bảng 8 cột (`FL01-S01`..`FL14-S04`)**.
- [x] Đủ công thức pháp lý VN (§1.5), `BR-P01..20`, `E01..15`, 29 User Stories, `SoD` & Audit log cả lượt xem.
- [x] Đủ 4 Phụ lục SME Starter & Test Pack (5 form, 5 mẫu in, 6 danh mục/15 thành phần/thuế BH 2026, 6 quy trình, dữ liệu mẫu Minh An).
- [x] 0 emoji Unicode; 0 từ kỹ thuật trong copy nghiệp vụ đề xuất.

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-02 | Khởi tạo phân tích 21 US, 12 BR, 10 EC | `sdlc-ba` / Superseded by 0.2 |
| 0.2 | 2026-11-15 | Bổ sung `BR-P13` ủy quyền `document-template` S16 | `sdlc-ba` / Approved baseline |
| 1.0 | 2026-12-28 | Chuẩn hóa theo `BA_ANALYSIS_TEMPLATE.md` (**Điểm Review 1**): đồng bộ `ADR-S22-001` (Module #15), công thức §1.5, **14 luồng / 58 thao tác `FL01-S01..FL14-S04`**, `BR-P14..20`, `E11..15`, `US-D01..04`, 4 Phụ lục A–D SME | `sdlc-ba` (PM tuần tự) / In Review — Pending Owner Review (Self-reviewed) |
