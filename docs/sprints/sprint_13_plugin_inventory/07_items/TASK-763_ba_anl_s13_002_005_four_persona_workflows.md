# [TASK-763] BA — Phân tích luồng công việc 4 vai nhân sự (`ANL-S13-002..005`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-763 / Task / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Done — Verified (PM gate `TASK-765`, 2026-12-18)** — BA hoàn tất `ANL-S13-002..005` 0.1; gate `CONF-S13-004` **Accepted (Owner-directed)**; nghiệm thu khách hàng/reviewer độc lập **Pending** |
| Owner/agent / reviewer | `sdlc-ba` / `sdlc-pm` (gate `CONF-S13-004`) |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.7** §10.7 (bàn giao trên 1.6) · [HANDOFF-S13-REWORK4](./00_HANDOFF-S13-REWORK4.md) 0.1 · [HANDOFF-S13-REWORK4-ARCH](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 · gate [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md) |
| depends_on / blocks / parent | TASK-761, TASK-762 / TASK-764 / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Write scope / baseline | `docs/sprints/sprint_13_plugin_inventory/02_analysis/02_ANL-S13-002_system_admin_workflows.md`, `03_ANL-S13-003_warehouse_admin_workflows.md`, `04_ANL-S13-004_warehouse_operations_manager_workflows.md`, `05_ANL-S13-005_warehouse_operations_staff_workflows.md` (chỉ 4 file này + mục bàn giao của item này) / `develop` HEAD `4b4bdda6` clean |

## 1. Mục tiêu và scope

Đặc tả luồng làm việc thực tế cho **4 nhóm vai** (mỗi vai một file `ANL` riêng, ID `ANL-S13-002..005`):

1. `ANL-S13-002` — **Quản trị hệ thống (System Admin)**: quản trị tenant/người dùng/vai trò/permission, bật/tắt module, cấu hình chính sách kho, danh mục dùng chung, audit/giám sát, sao lưu/khôi phục (phần liên quan hệ thống — không xung đột Core, không đưa nghiệp vụ vào Core).
2. `ANL-S13-003` — **Quản trị kho (Warehouse Admin)**: master kho/Zone/Rack/Bin, SKU/UoM/lô/serial, chính sách lưu kho (FEFO/FIFO, âm tồn, kỳ khóa), phân quyền kho, cấu hình cảnh báo.
3. `ANL-S13-004` — **Quản lý vận hành kho (Warehouse Operations Manager)**: kế hoạch/điều phối, duyệt/ngoại lệ, theo dõi tiến độ, xử lý lệch/thiếu/thừa, KPI, báo cáo, thay mặt duyệt/điều chỉnh, chuyển giao ca.
4. `ANL-S13-005` — **Nhân sự vận hành kho (Warehouse Operations Staff)**: nhập kho/nhận hàng/QC, cất hàng, lấy hàng/đóng gói/xuất, chuyển kho, kiểm kê (đếm mù), quét mã/lô/serial, xử lý lỗi/thiếu, mobile-first.

Mỗi file tối thiểu: persona/JTBD; trách nhiệm & quyền hạn/màn hình/menu/landing mong đợi; luồng công việc theo nhịp ngày/tuần/tháng + luồng bất thường; **từng luồng end-to-end** (bước, tác nhân, dữ liệu vào, trạng thái/chuyển trạng thái, phản hồi hệ thống/UI, thông báo/lỗi, điểm bàn giao cho vai khác); ma trận quyền theo permission hiện có + đề xuất bổ sung; KPI/cảnh báo; Desktop & Mobile; **UX/UI pain point hiện tại & yêu cầu cải thiện cụ thể**; AC đề xuất đo được; câu hỏi/giả định. Dùng đúng nghiệp vụ kho hiện hành (ledger bất biến, 5 chỉ số, reservation, FEFO/FIFO, reversal, kỳ khóa, RLS/tenant, audit) và kiến trúc monolith in-process; không mô tả lại plugin/gRPC/Kafka.

## 2. Các thao tác

- [x] Tạo 4 file `02_ANL-S13-002..005` đúng metadata/version 0.1 (Draft), US/BR/FL có ID nội bộ và link RAW/BENCH.
- [x] Với mỗi vai: ma trận quyền (permission hiện có + đề xuất), luồng chính + bất thường, điểm bàn giao liên vai, yêu cầu UI/UX Desktop/Mobile, AC đề xuất.
- [x] Ghi rõ khác biệt so với hiện trạng/UI hiện tại và điều kiện khả thi trên monolith; không tự quyết thay khách hàng.
- [x] Không sửa file ngoài 4 file trên; không đổi trạng thái item khác; không mở khóa `FEAT-76`.

## 3. Tiêu chí và kiểm chứng theo loại thay đổi

- [x] 4 file tồn tại đúng ID/tên; metadata + lịch sử version; link tương đối; tiếng Việt có dấu; không emoji.
- [x] Mỗi vai có JTBD, quyền, luồng end-to-end, UX pain point, AC đề xuất và câu hỏi/giả định.
- [ ] `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` không lỗi mới — **Not Run trong phiên BA (bộ công cụ không có shell/Bash)**; rà soát thủ công; đề nghị PM chạy lại.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Tạo `ANL-S13-002..005` 0.1 (Draft) | **Pass** | `docs/sprints/sprint_13_plugin_inventory/02_analysis/02_ANL-S13-002_system_admin_workflows.md` (V1), `03_ANL-S13-003_warehouse_admin_workflows.md` (V2), `04_ANL-S13-004_warehouse_operations_manager_workflows.md` (V3), `05_ANL-S13-005_warehouse_operations_staff_workflows.md` (V4): đúng tên/ID/version 0.1 Draft; persona/JTBD, ma trận 16 permission + đề xuất, luồng FL end-to-end + ngoại lệ, bàn giao vai, UX pain point/line, AC đề xuất, câu hỏi mở |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | **Not Run** — phiên BA không có shell/Bash; rà soát thủ công link/ID OK | Đề nghị PM/QA chạy lệnh thật tại gate `TASK-765` |

## 4. Bàn giao và lịch sử

Bàn giao cho `sdlc-pm` (gate `TASK-765`): hoàn tất 4 tài liệu `ANL-S13-002..005` 0.1, chuyển trạng thái item `In Review`; **không chuyển `Done`**. Nguồn Owner-directed 2026-12-18; khách hàng/reviewer độc lập **Pending**; các câu hỏi `Q-R4-*`/`Q-R4-V1/V3/V4-*` chuyển PM/Chủ dự án (tổng hợp tại `ANL-S13-006`/`CONF-S13-004`). Giới hạn: BA chưa chạy runtime/DB/browser; `check-docs` Not Run do thiếu shell; các điểm `Chưa kiểm chứng` nêu trong từng file cần Architect/QA xác nhận. Không tự ký.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM tạo item + phân công trong HANDOFF-S13-REWORK4 0.1 (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | `sdlc-ba` hoàn tất `ANL-S13-002..005` 0.1; cập nhật `In Review` (chờ `TASK-765`), kiểm chứng/giới hạn; giữ lịch sử, không Done | HANDOFF-S13-REWORK4 0.1; yêu cầu Chủ dự án 2026-12-18 |
| 0.3 | 2026-12-18 | PM gate `TASK-765`: **Accepted (Owner-directed)**; chuyển `Done — Verified`; PM chạy lại `check-docs` thật 0 lỗi; giữ lịch sử | `CONF-S13-004` 0.1; `READ-S13-001` 1.7 §10.7 |

## 5. PM gate `TASK-765` — Kết quả & kiểm chứng (2026-12-18)

- **Quyết định:** **Accepted (Owner-directed)** cho `ANL-S13-002..005` 0.1; nguồn: Chủ dự án trực tiếp 2026-12-18 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập **Pending** — PM không tự ký thay.
- **Kiểm chứng (PM):** 4 file đúng tên/ID (`ANL-S13-002` V1 Quản trị hệ thống, `ANL-S13-003` V2 Quản trị kho, `ANL-S13-004` V3 Quản lý vận hành kho, `ANL-S13-005` V4 Nhân sự vận hành kho)/version 0.1/Draft/metadata; mỗi vai có persona/JTBD, ma trận 16 permission hiện có + đề xuất, điều hướng/landing mong đợi, nhịp ngày/tuần/tháng + đầu/giữa/cuối ca, luồng end-to-end có ID nội bộ (`FL-R4-V*-xx`), trạng thái, KPI/cảnh báo, Desktop + Mobile, đau điểm UX/UI hiện tại có `file:line`, AC đề xuất, giả định/câu hỏi; giới hạn `Chưa kiểm chứng` trung thực. Ghi nhận `M-R4-03`/`Q-R4-24` (ANL-003 tham chiếu `BR-R4-21..34` chưa có bảng định nghĩa): không bịa; PM chốt dùng mô tả `FL-R4-*` + quy tắc code đã kiểm chứng, Architect ghi rõ quy tắc chốt trong DES.
- **Evidence:** `docs/sprints/sprint_13_plugin_inventory/02_analysis/02_ANL-S13-002_system_admin_workflows.md`, `03_ANL-S13-003_warehouse_admin_workflows.md`, `04_ANL-S13-004_warehouse_operations_manager_workflows.md`, `05_ANL-S13-005_warehouse_operations_staff_workflows.md`; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → **134 markdownFiles / 1189 links / 829 items / 116 document IDs / errors: [] (sau cập nhật index 1.7 + handoff ARCH; trước cập nhật ở gate BA 133/1068)** (2026-12-18); kết quả gate đầy đủ tại [READ-S13-001 §10.7](../00_READING_GUIDE.md) và [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) §5.
