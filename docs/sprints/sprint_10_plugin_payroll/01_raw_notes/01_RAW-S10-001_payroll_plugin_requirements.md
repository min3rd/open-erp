# [RAW-S10-001] Yêu cầu gốc: Sprint 10 — Plugin Payroll (Quản lý & tính lương + công cụ phân tích lương)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | RAW-S10-001 / Yêu cầu gốc / Sprint 10 |
| Trạng thái / phiên bản / cập nhật | Updated (v0.2 Baseline Approved via CONF-S10-001 1.0 + Delta 2026-12-28 Pending) / 0.3 / 2026-12-28 |
| Owner / reviewer | BA Agent / Chưa review |
| Đầu vào | Hội thoại trực tiếp với chủ dự án 2026-11-02 |
| Đọc trước / đọc tiếp | [Sprint 09 — đang thực hiện](../../sprint_09_plugin_attendance_timesheet/00_READING_GUIDE.md) (DES approved, đang code), [Sprint 07](../../sprint_07_plugin_employee/00_READING_GUIDE.md) (đã đóng) / [ANL-S10-001](../02_analysis/01_ANL-S10-001_payroll_plugin.md), [BENCH-S10-001](../03_benchmarks/01_BENCH-S10-001_payroll_benchmarks.md) |

## 1. Nguồn yêu cầu

Nguồn duy nhất: hội thoại trực tiếp giữa chủ dự án và Agent điều phối, ngày 2026-11-02, khi Sprint 09 đang ở bước 07 (implementation — TASK-443/444 Done dev). Chủ dự án yêu cầu chạy phân tích BA của Sprint 10 song song.

## 2. Nguyên văn lời khách hàng

> "tiếp tục phân tích cho sprint 10: plugin quản lý, tính lương và các công cụ phân tích lương cần thiết. Hãy phân tích các đối thủ xem đang làm thế nào"

Phần cuối của lời nhắn là chỉ định nghiên cứu đối thủ — đã thực hiện tại [BENCH-S10-001](../03_benchmarks/01_BENCH-S10-001_payroll_benchmarks.md). Scope chi tiết (mô hình cấu trúc lương, thuế/bảo hiểm, quy trình duyệt, phiếu lương, bộ công cụ phân tích) chưa phát biểu → thuộc bước 02 phân tích và bước 04 xác nhận.

## 3. Bóc tách yêu cầu thô

| # | Yêu cầu thô | Nguồn |
| :--- | :--- | :--- |
| R1 | Xây **plugin quản lý lương** — cấu trúc lương, phụ cấp, khấu trừ, quản trị dữ liệu lương của tenant | Hội thoại 2026-11-02 |
| R2 | Xây **plugin tính lương** — chạy kỳ lương, tính gross/net, thuế TNCN, bảo hiểm, phiếu lương | Hội thoại 2026-11-02 |
| R3 | Xây **các công cụ phân tích lương cần thiết** — dashboard/báo cáo chi phí lương, phân tích Compensation | Hội thoại 2026-11-02 |
| R4 | Nghiên cứu cách **các đối thủ** xử lý payroll trước khi chốt scope | Hội thoại 2026-11-02 |

Mục tiêu sprint phát biểu bởi khách hàng là **plugin payroll chạy được** — Sprint 10 bàn giao plugin nghiệp vụ độc lập. Chuỗi giá trị tự nhiên: **attendance (S09) chốt bảng công → payroll (S10) nhận công → tính lương → phiếu lương + xuất kế toán**, đúng mô hình MISA AMIS (Chấm công → Tiền lương) và Frappe (Attendance → Payroll).

## 4. Diễn giải BA (tách bạch khỏi lời khách hàng)

- "Quản lý lương" hiểu là **quản trị cấu trúc lương**: thành phần thu nhập (cơ bản, phụ cấp, thưởng), khấu trừ, cấu trúc gán cho nhân viên, quyết định lương/thay đổi lương. **Chưa rõ**: component-based với công thức (Frappe/Odoo) hay bảng cột cố định (Excel-style), quản lý pay band/grade.
- "Tính lương" hiểu là **chạy kỳ lương**: nhận công từ bảng công đã chốt (S09) + cấu trúc lương → gross → đóng bảo hiểm → giảm trừ → thuế TNCN lũy tiến → net; sinh phiếu lương. **Chưa rõ**: gross→net một chiều hay cả net→gross; trần/định mức bảo hiểm; tạm ứng/khấu trừ khác; nhiều kỳ lương trong tháng.
- "Công cụ phân tích lương" hiểu là **payroll analytics**: chi phí lương theo thời gian/đơn vị, cấu trúc tổng thu nhập, pay band/so sánh nội bộ. **Chưa rõ**: mức sâu (dashboard cơ bản → pay equity → benchmark thị trường → dự báo chi phí).
- Ràng buộc pháp lý VN (đối chuẩn BENCH §3.6): thuế TNCN lũy tiến + giảm trừ gia cảnh thay đổi theo nghị quyết (2026: 15.5 triệu/6.2 triệu theo NQ 110/2025/UBTVQH15 — cần kiểm chứng pháp lý khi triển khai); bảo hiểm NLĐ 10.5% (BHXH 8 + BHYT 1.5 + BHTN 1), phần NSDLAO khác; OT 150/200/300%, làm đêm +30%; mức lương vùng tối thiểu. Các tỷ lệ này **bắt buộc cấu hình được**, không hardcode.
- Câu hỏi kiến trúc nổi bật: attendance→payroll qua event `attendance.timesheet.locked` (đã thiết kế Sprint 09); duyệt bảng lương qua workflow engine; công thức tính lương là **engine thuần test được** (pattern ADR-S09-003).

## 5. Ràng buộc đã biết (từ guardrails dự án, không phải yêu cầu mới)

1. Plugin độc lập, schema riêng, đăng ký Entity Registry; không đưa nghiệp vụ vào Core.
2. Multi-tenant: mọi bảng/job/query mang tenant context đã xác thực; dữ liệu lương là dữ liệu **nhạy cảm nhất** — quyền xem lương phải tách bạch (self-read lương của mình; HR theo scope; chặn rò rỉ chéo).
3. Backend Quarkus Java, frontend Angular 22 + Ionic 8; UI shared library, Drawer/Split-view, anti-modal; 100% i18n; 4 khuôn mẫu API; DTO/enum/ResponseKey chuẩn.
4. Employee (S07) là nguồn hồ sơ + hợp đồng; attendance (S09, đang code) là nguồn công đã chốt; workflow (S08, đang review) là cơ chế duyệt; notification (S06) là kênh thông báo.
5. Không viết unit test frontend; backend test trên PostgreSQL/Redis thật (No H2); engine công thức phải là hàm thuần test được.
6. Mobile Ionic tối giản; plugin khai báo minh bạch Desktop/Mobile.

## 6. Câu hỏi mở cần làm rõ (chuyển sang ANL/CONF)

1. **Cấu trúc lương**: component-based + công thức (Frappe/Odoo style) hay bảng cột cố định; pay band/grade có cần không?
2. **Nguồn dữ liệu**: attendance đã chốt + cấu hình là đủ, hay cần đầu vào thủ công khác (KPI, doanh số, thưởng ngoài attendance)?
3. **Gross/Net**: một chiều gross→net hay cấu hình 2 chiều (net→gross hoàn nguyên)?
4. **Thuế & bảo hiểm VN**: bộ quy tắc VN (7 bậc, giảm trừ, tỷ lệ đóng) cấu hình theo luật thay đổi; có cần dùng ngay bản 2026 (15.5tr/6.2tr)?
5. **Kỳ lương**: 1 kỳ/tháng hay nhiều kỳ chi tiết → bảng tổng hợp (MISA)?
6. **Duyệt bảng lương**: workflow engine nhiều cấp, 1 cấp HR→Admin, hay không cần?
7. **Phiếu lương (payslip)**: PDF + gửi nhân viên; nhân viên xác nhận lương hàng tháng?
8. **Quyết định lương**: tạo/duyệt/lưu quyết định tăng lương/thưởng có cần ở v1?
9. **Bộ phụ cấp mặc định**: ăn trưa, xăng xe, điện thoại, chuyên cần, trách nhiệm, nhà ở — seed nào?
10. **OT & thưởng**: OT tự tính từ attendance (150/200/300 + làm đêm) hay nhập tay; thưởng lễ Tết/13 tháng?
11. **BHXH & báo cáo**: trần đóng, sổ nhân viên tham gia; có cần sinh file báo cáo D02-LT/TMX61-LS hay chỉ Excel tổng hợp?
12. **Tạm ứng & khấu trừ**: tạm ứng lương, hoàn ứng, khấu trừ khác có cần v1?
13. **Công cụ phân tích lương**: mức nào ở v1 (dashboard chi phí / pay band & pay equity / benchmark / dự báo)?
14. **Xuất kế toán**: chỉ Excel payroll-ready hay thêm bút toán hạch toán chi phí lương?
15. **Mobile Ionic**: xem phiếu lương + xác nhận + duyệt?
16. **Tích hợp attendance**: nhận bảng công đã chốt qua event ngay v1 (rủi ro phụ thuộc Sprint 09 đang code)?

> Danh sách câu hỏi trên là đầu vào thô; [ANL-S10-001](../02_analysis/01_ANL-S10-001_payroll_plugin.md) phân tích, [BENCH-S10-001](../03_benchmarks/01_BENCH-S10-001_payroll_benchmarks.md) đối chuẩn, [CONF-S10-001](../04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md) chuẩn hóa thành câu hỏi tương tác + AC và xin duyệt.

## 7. Kết quả trả lời câu hỏi (cập nhật 0.2)

Toàn bộ 16 câu hỏi mở ở §6 đã được chủ dự án trả lời qua **hội thoại tương tác, 2026-11-02** (4 vòng theo 4 nhóm A–D). Bảng trả lời đầy đủ tại [CONF-S10-001 §2](../04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md). Tóm tắt: component + công thức + **pay band ngay**; nguồn attendance + đầu vào tay + **kênh KPI mở**; **gross/net 2 chiều**; seed thuế/BH 2026 tenant chỉnh; **nhiều kỳ chi tiết → tổng hợp**; duyệt qua workflow engine Sprint 08; payslip PDF + xác nhận; quyết định lương đầy đủ + PDF + **giữ chỗ chữ ký số**; phụ cấp seed mở rộng 10+; OT tự nhận + **quy tắc thưởng tự động**; BHXH cấu hình + Excel; tạm ứng có dư nợ; analytics dashboard + pay band; xuất Excel template; mobile xem + xác nhận; **chờ Sprint 09 release** cho tích hợp attendance. Gate vẫn Pending — chờ duyệt scope & AC tại CONF.

| Lịch sử | Ngày | Thay đổi |
| :--- | :--- | :--- |
| 0.1 | 2026-11-02 | Khởi tạo: nguyên văn yêu cầu, R1–R4, diễn giải, ràng buộc, 16 câu hỏi mở |
| 0.2 | 2026-11-02 | Bổ sung §7: 16/16 câu đã trả lời qua hội thoại tương tác 4 vòng; dẫn CONF-S10-001 0.2 |
| 0.3 | 2026-12-28 | Bổ sung §8: đồng bộ Modular Monolith SME (Module #15), chuẩn Review 2 điểm, công thức pháp lý & Gói Khởi tạo DN nhỏ 2 lớp |

## 8. Yêu Cầu Hoàn Thiện Bộ Tài Liệu & Gói Khởi Tạo DN Nhỏ (2026-12-28)

> Nguyên văn chỉ thị từ Chủ dự án (`2026-12-28`): *"tiếp tục xử lý sprint tiếp theo và tạo PR đi"* (áp dụng đồng nhất chuẩn Modular Monolith SME, Cổng Review 2 Điểm và Gói Khởi tạo DN nhỏ 2 lớp đã hoàn thiện tại Sprint 15, 17, 18).

1. **Đồng bộ kiến trúc Modular Monolith SME (`ADR-S22-001` 1.0, áp dụng từ `2026-12-17`):**
   - Module `payroll` là **Module nghiệp vụ #15 chạy in-process** (`ModuleKey.PAYROLL`, đường dẫn legacy `plugins/payroll/`, package `com.vn9melody.openerp.plugins.payroll.*`, `@PersistenceUnit("pu-payroll")`).
   - Một schema PostgreSQL thống nhất `public`, **34 bảng `pay_*`**, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`; Flyway `V12.22.0__payroll_module_schema.sql` & `V12.23.0__payroll_module_seed.sql`.
   - Giao tiếp liên module **chỉ in-process** qua interface CDI công bố trong package `api/` (DTO `record`) và outbox `module_outbox_events` (idempotent qua `pay_inbox_events`). Cấm REST nội bộ, gRPC (`PluginDataServiceGrpc`) và Kafka data plane.
   - API trực tiếp `/api/v1/payroll/**`, UI tĩnh same-origin `/modules/payroll/main.js`, routes `/apps/payroll/*` và `/settings/apps/payroll`.
   - Ghi nhận hiện trạng: Sprint 09 (`attendance`) đã hoàn tất và có mặt trong monolith (cần bổ sung contract đọc bảng công `AttendanceTimesheetQueryApi` & outbox `attendance.timesheet.locked` dạng `PROPOSED` khi triển khai Sprint 10).
2. **Áp dụng Cổng Review 2 Điểm cho Chủ dự án:**
   - **Điểm Review 1 — BA (`ANL-S10-001` v1.0):** chi tiết hóa 14 luồng `FL01`–`FL14` / **58 thao tác `FL01-S01`..`FL14-S04`** dạng bảng 8 cột theo [BA_ANALYSIS_TEMPLATE.md](../../../system/templates/BA_ANALYSIS_TEMPLATE.md).
   - **Điểm Review 2 — SA (`DES-UI-S10-001` v0.1):** thiết kế 16 màn hình `SCR-S10-00`..`SCR-S10-15` và **58 nút bấm/hành động `ACT-S10-001`..`ACT-S10-058`** ánh xạ 1-1 đủ 58/58 thao tác BA theo [SA_UI_DESIGN_TEMPLATE.md](../../../system/templates/SA_UI_DESIGN_TEMPLATE.md).
3. **Đào sâu công thức tính toán & ngưỡng nghiệp vụ:**
   - Đặc tả công thức chính xác `Gross -> Net`, thuật toán lặp nhị phân `Net -> Gross` (`BigDecimal`, `tolerance <= 1 VND`, tối đa 60 vòng), `BH NLĐ 10.5% / DN 21.5%`, thuế TNCN lũy tiến 7 bậc versioned (giảm trừ `15.5tr / 6.2tr` bản 2026 — cần kiểm chứng văn bản pháp lý khi seed production), `OT 150/200/300% + đêm 30%`, `Pay Band Compa-Ratio`, `Tạm ứng <= % net kỳ trước`, và xử lý không âm Net (`pay_negative_net_carryovers`).
4. **Bổ sung Gói Khởi tạo DN nhỏ (`SME Starter & Test Pack` — tách 2 lớp):**
   - **Lớp A (`Production Default Seed`):** chạy tự động khi bật module, idempotent, **0 giao dịch giả** — gồm 5 biểu mẫu mặc định (`form`), 5 mẫu in/email mặc định (`document-template`), 6 nhóm danh mục + 15 thành phần lương/10+ phụ cấp chuẩn + bộ thuế/BH 2026 + chính sách SME, và 6 quy trình duyệt cơ bản (`workflow` `payroll.*`, `PUBLISHED v1`).
   - **Lớp B (`SME Demo/QA Test Dataset` — Công ty TNHH TM & SX Minh An, đồng nhất Sprint 15, 17, 18):** chỉ nạp opt-in, gắn `is_demo_data = true` / mã `DEMO-*`, reset chỉ xóa dữ liệu mẫu mà giữ nguyên 100% dữ liệu thật.
