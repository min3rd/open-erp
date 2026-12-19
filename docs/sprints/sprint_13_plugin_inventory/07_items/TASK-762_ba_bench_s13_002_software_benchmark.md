# [TASK-762] BA — Đối chuẩn phần mềm quản lý kho/ERP khác (`BENCH-S13-002`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-762 / Task / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **Medium** / **Done — Verified (PM gate `TASK-765`, 2026-12-18)** — BA hoàn tất `BENCH-S13-002` 0.1; gate `CONF-S13-004` **Accepted (Owner-directed)**; nghiệm thu khách hàng/reviewer độc lập **Pending** |
| Owner/agent / reviewer | `sdlc-ba` / `sdlc-pm` (gate `CONF-S13-004`) |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.7** §10.7 (bàn giao trên 1.6) · [HANDOFF-S13-REWORK4](./00_HANDOFF-S13-REWORK4.md) 0.1 · [HANDOFF-S13-REWORK4-ARCH](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 · gate [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md) |
| depends_on / blocks / parent | TASK-761 / TASK-763, TASK-764 / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Write scope / baseline | `docs/sprints/sprint_13_plugin_inventory/03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md` (chỉ file này + mục bàn giao của item này) / `develop` HEAD `4b4bdda6` clean |

## 1. Mục tiêu và scope

Khảo sát/đối chuẩn **tối thiểu 8–12 sản phẩm** WMS/ERP/quản lý kho quốc tế và Việt Nam (ví dụ Odoo Inventory, ERPNext, SAP EWM/MM, NetSuite WMS, Zoho Inventory, InvenTree, Fishbowl, Cin7, MISA AMIS Kho, KiotViet, Sapo, 1Office, Haravan... tuỳ nguồn truy cập được) bằng nguồn thật đã kiểm chứng (WebSearch/WebFetch, kèm URL/ngày truy cập; nếu không truy cập được ghi rõ, không bịa). Phân tích: mô hình vai & phân quyền; luồng nhập/đặt cất/QC, xuất/lấy hàng/đóng gói/giao, chuyển kho, kiểm kê, trả hàng/điều chỉnh/hủy; báo cáo/dashboard; trải nghiệm UI/UX, mobile/barcode/scan; quy trình thực tế SME. Rút ra **bài học chọn/lọc** áp dụng vào `open-erp` Modular Monolith (không copy nguyên xi, không đưa dịch vụ nặng trở lại).

## 2. Các thao tác

- [x] Tạo `03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md` theo metadata/version 0.1 (Draft).
- [x] Lập bảng đối chuẩn theo tiêu chí thống nhất; ghi nguồn + ngày truy cập cho từng nhận định; đánh dấu `Chưa kiểm chứng` nếu chỉ suy luận.
- [x] Chốt danh sách bài học BL-R4-01… có mức ưu tiên và điều kiện khả thi trên monolith/open-erp.
- [x] Không sửa file ngoài write scope; không đổi trạng thái item khác.

## 3. Tiêu chí và kiểm chứng theo loại thay đổi

- [x] File tồn tại, đúng ID `BENCH-S13-002`, metadata, link tương đối, tiếng Việt có dấu, không emoji.
- [x] Tối thiểu 8 sản phẩm có nguồn thật; tổng hợp bài học áp dụng được và nêu rõ phần không áp dụng.
- [ ] `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` không lỗi mới — **Not Run trong phiên BA (bộ công cụ không có shell/Bash)**; đã rà soát thủ công; đề nghị PM chạy lại.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Tạo `BENCH-S13-002` 0.1 (Draft) | **Pass** | `docs/sprints/sprint_13_plugin_inventory/03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md` (đúng tên/ID `BENCH-S13-002`, version 0.1, Draft; 12 sản phẩm — 8 quốc tế + 4 Việt Nam — 33 URL WebFetch ngày 2026-12-18; 20 `BL-R4-xx`; 4 sản phẩm không mở được ghi rõ SAP/NetSuite/KiotViet/FAST) |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | **Not Run** — phiên BA không có shell/Bash; rà soát thủ công link/ID OK | Đề nghị PM/QA chạy lệnh thật tại gate `TASK-765` |

## 4. Bàn giao và lịch sử

Bàn giao cho `sdlc-pm` (gate `TASK-765`): hoàn tất `BENCH-S13-002` 0.1, chuyển trạng thái item `In Review`; **không chuyển `Done`**. Nguồn: 33 URL chính thức truy cập ngày 2026-12-18 qua WebFetch; WebSearch không dùng làm nguồn; 4 sản phẩm không mở được (SAP, NetSuite, KiotViet, FAST) ghi rõ chưa kiểm chứng. Khách hàng/reviewer độc lập **Pending**; không tự ký.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM tạo item + phân công trong HANDOFF-S13-REWORK4 0.1 (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | `sdlc-ba` hoàn tất `BENCH-S13-002` 0.1; cập nhật `In Review` (chờ gate `TASK-765`), kiểm chứng và giới hạn nguồn; giữ lịch sử, không Done | HANDOFF-S13-REWORK4 0.1; yêu cầu Chủ dự án 2026-12-18 |
| 0.3 | 2026-12-18 | PM gate `TASK-765`: **Accepted (Owner-directed)**; chuyển `Done — Verified`; PM chạy lại `check-docs` thật 0 lỗi; giữ lịch sử | `CONF-S13-004` 0.1; `READ-S13-001` 1.7 §10.7 |

## 5. PM gate `TASK-765` — Kết quả & kiểm chứng (2026-12-18)

- **Quyết định:** **Accepted (Owner-directed)** cho `BENCH-S13-002` 0.1; nguồn: Chủ dự án trực tiếp 2026-12-18 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập **Pending** — PM không tự ký thay.
- **Kiểm chứng (PM):** đúng tên/ID `BENCH-S13-002`/version 0.1/Draft/metadata; **12 sản phẩm** (8 quốc tế: Odoo, ERPNext, Zoho, InvenTree, Fishbowl, Cin7 Core, ShipHero, Extensiv + 4 Việt Nam: MISA AMIS Kho, Sapo, 1Office, Haravan) với **33 URL chính thức** truy cập bằng WebFetch ngày 2026-12-18; 4 sản phẩm không mở được ghi rõ (SAP, NetSuite, KiotViet, FAST) không bịa; 20 bài học `BL-R4-01..20` phân loại áp dụng/chuyển thể/không áp dụng; không có số liệu không kiểm chứng; ghi rõ `check-docs` Not Run trong phiên BA do thiếu shell và không dùng WebSearch làm nguồn.
- **Evidence:** `docs/sprints/sprint_13_plugin_inventory/03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md`; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → **134 markdownFiles / 1189 links / 829 items / 116 document IDs / errors: [] (sau cập nhật index 1.7 + handoff ARCH; trước cập nhật ở gate BA 133/1068)** (2026-12-18); kết quả gate đầy đủ tại [READ-S13-001 §10.7](../00_READING_GUIDE.md) và [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) §5.
