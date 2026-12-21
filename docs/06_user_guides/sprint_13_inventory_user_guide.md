| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi / template | UG-S13-INV-001 / Sprint 13 — Rework 4 + Rework 5 (`sprint_13_plugin_inventory`) / theo [TEMPLATE](TEMPLATE.md) 1.3 |
| Trạng thái / phiên bản / cập nhật | Draft — đối soát `TR-S13-001` **7.0 §15** (Rework 4 Pass) + **8.1 §19** (Rework 5 FIX1 retest) + **8.5 §24/§22.9** (follow-up 2 Pass) + **8.6 §25** (follow-up 3 `BUG-789` **Verified — Done**) + **8.9 §27/§28** (follow-up 4 2026-12-21: **12/12 bug follow-up 4 `BUG-790..798`, `800..802` Verified — Done + `BUG-783` Verified**, TR 8.9 Pass, evidence mới `followup4d-2026-12-21/` 364 PNG + `followup4e-2026-12-21/` 6 PNG, cross-dir 8.9 = 0) + **8.11 §30** (follow-up 5 2026-12-22: `FEAT-87` Context Continuity & Minimal Actions **Done — Verified**, `AC-S13-006-01..08` 8/8 Pass, 6/6 `BUG-803..808` Verified — Done, 0 Critical/High mở; `BUG-809` Medium backlog; TR 8.10 Fail → 8.11 Pass phạm vi follow-up 5B; evidence mới `followup5b-2026-12-21/` 65 PNG + 24 dữ liệu, cross-dir 0) — PM gate `REV-S13-006` + `REV-S13-008` + `REV-S13-009` + `REV-S13-010` + `REV-S13-011` Owner-directed; reviewer/khách hàng độc lập **Pending** / **3.5** / 2026-12-22 |
| Lịch sử | 1.0 (57 ảnh TR 4.4, role cũ) → 1.1 (11 ảnh TR 4.5) → 1.2 (ảnh UI mới TR 4.7, 3 role tenant cũ) → 2.0 (Rework 4: 4 vai nhân sự V1–V4 + vai phủ định, luồng `AC-S13-004`, ảnh `TR-S13-001` 7.0 / `retest2/`) → 3.0 (bổ sung §3B Rework 5: 10 yêu cầu người dùng 2026-12-19 — 26 ảnh copy từ `TR-S13-001` 8.0 §18 / `rework5-2026-12-19/`) → **3.1** (đối soát `TR-S13-001` 8.1 §19 FIX1 retest Pass: cập nhật kết quả 13 bug Verified — Done, thay/bổ sung 9 ảnh cuối footer/phiên/off-canvas từ `rework5-fix1-2026-12-19/` tại `assets/sprint_13_inventory/r5/` — tổng 35 ảnh; giữ ảnh `r4/` và `v2/`). Bản cũ không xóa, ghi tại đây → **3.2** (follow-up 2 2026-12-21) → **3.3** (follow-up 3 2026-12-21: `BUG-789` static cache nginx/build token/cache-bust styles versioned; 13 ảnh mới `followup3-2026-12-21/`; hướng dẫn hard-refresh 1 lần cho client đã cache bản cũ tại §5) → **3.4** (follow-up 4 2026-12-21: đối soát `TR-S13-001` 8.9 §27/§28 — bổ sung §3C giao diện chuẩn hóa: Screen Header 1 h1, Information Copy nghiệp vụ, Filter/Toolbar căn chuẩn, Form/Drawer/Input-group/Footer chuẩn; 13 ảnh mới từ `followup4d-2026-12-21/` + `followup4e-2026-12-21/`; giữ toàn bộ ảnh lịch sử `r4/r5/f2/f3`) → **3.5** (follow-up 5 2026-12-22: đối soát `TR-S13-001` 8.11 §30 — bổ sung §3D Context Continuity & Minimal Actions `FEAT-87`: nhớ kho đang thao tác theo tenant+user, URL-first, ALL/quên ngữ cảnh, smart defaults, "Tạo phiếu mới cùng kho", quick action, home/scan, P1-A/P1-B; 18 ảnh mới từ `followup5b-2026-12-21/`; ghi rõ `BUG-809` Medium backlog/workaround; giữ toàn bộ ảnh lịch sử `r4/r5/f2/f3/f4`) |
| Owner / reviewer | `sdlc-pm` / **Self-reviewed** (không giả lập review độc lập, không ký thay khách hàng) |
| Đầu vào | [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) **7.0 §15** (Rework 4, QA Pass, 243 PNG `retest2/`) + **8.0 §18** (Rework 5 Fail, 140 PNG `rework5-2026-12-19/`, 3 token đã PM redact) + **8.1 §19** (Rework 5 FIX1 retest Pass, 149 PNG `rework5-fix1-2026-12-19/`) · [CONF-S13-004](../sprints/sprint_13_plugin_inventory/04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 (20 AC P0 + 4 AC P1) · [CONF-S13-005](../sprints/sprint_13_plugin_inventory/04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 (`AC-S13-005-01..12`) · [ANL-S13-002..006](../sprints/sprint_13_plugin_inventory/02_analysis/) 0.1 · [ANL-S13-007..009](../sprints/sprint_13_plugin_inventory/02_analysis/) 0.1 · [DES-UI-S13-002](../sprints/sprint_13_plugin_inventory/06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 · [DES-UI-S13-003](../sprints/sprint_13_plugin_inventory/06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [TRACE-S13-001](../sprints/sprint_13_plugin_inventory/06_designs/01_TRACE-S13-001_ac_traceability.md) 0.3 · [REV-S13-005](../sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0 · [REV-S13-006](../sprints/sprint_13_plugin_inventory/09_review/06_REV-S13-006_inventory_rework5_gate.md) 1.0 · [BUG-782](../sprints/sprint_13_plugin_inventory/07_items/BUG-782_settings_layout_menu_missing_768_1023.md)…[BUG-787](../sprints/sprint_13_plugin_inventory/07_items/BUG-787_module_screens_content_clipped_without_scroll.md) · [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) **8.5 §24/§22.9** · [REV-S13-008](../sprints/sprint_13_plugin_inventory/09_review/08_REV-S13-008_inventory_layout_footer_gate.md) 1.0 |
| Đọc trước / đọc tiếp | [TEMPLATE.md](TEMPLATE.md) 1.3 · [Sprint 13 reading guide](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) §10 · [Developer guide](../08_developer_guides/inventory_developer_guide.md) · [Deployment guide](../07_deployment_guides/inventory_deployment_guide.md) |

# Hướng dẫn sử dụng Phân hệ Quản lý Kho (`inventory`) — Sprint 13 Rework 4

Hướng dẫn đi theo **công việc thực tế của 4 vai nhân sự** (Quản trị hệ thống, Quản trị kho, Quản lý vận hành kho, Nhân sự vận hành kho) cùng vai phủ định để kiểm chứng phân quyền. Mỗi luồng chạy end-to-end trên giao diện mới của Rework 4, ảnh thật từ `TR-S13-001` bản **7.0** (`retest2/`), có khung đỏ đúng vùng thao tác; ảnh trong guide được copy và chú thích đỏ tại `assets/sprint_13_inventory/r4/`, bản gốc trong evidence không đổi.

## 1. Thông tin cơ bản

| Trường | Giá trị |
| :--- | :--- |
| Phiên bản | Guide **3.5** / 2026-12-22; đối soát `TR-S13-001` **7.0** (Rework 4 Pass) + **8.1 §19** (Rework 5 FIX1 retest Pass — 12/12 AC-S13-005, 13/13 bug Verified) + **8.5 §24/§22.9** (follow-up 2 Pass — 7/7 bug `BUG-781..787` Verified — Done, 179 ảnh mới) + **8.6 §25** (follow-up 3 Pass — `BUG-789` cache tĩnh Verified — Done) + **8.9 §27/§28** (follow-up 4 Pass — 12/12 bug `BUG-790..798`, `800..802` + `BUG-783` Verified — Done) + **8.11 §30** (follow-up 5 Pass phạm vi follow-up 5B — `FEAT-87` `AC-S13-006-01..08` 8/8 Pass, 6/6 `BUG-803..808` Verified — Done; 0 Critical/High mở; `BUG-809` Medium backlog; Not Run P2/T2/`mpy/mpm`/catalog system ghi rõ); PM gate `REV-S13-005`/`REV-S13-006`/`REV-S13-008`/`REV-S13-009`/`REV-S13-010`/`REV-S13-011` Owner-directed; khách hàng/reviewer độc lập Pending |
| Đối tượng / vai trò | **V1 Quản trị hệ thống**, **V2 Quản trị kho**, **V3 Quản lý vận hành kho**, **V4 Nhân sự vận hành kho**; vai phủ định **NEG** (chỉ có permission legacy `inventory:stock:write`, không hiệu lực) — chi tiết [§2.1](#21-vai-người-thực-hiện-và-phạm-vi-quyền) |
| Prerequisite | Module `inventory` đang ACTIVE cho tenant; tài khoản có permission theo vai; route `/settings/apps/inventory/<màn>` (ví dụ `/home`, `/warehouses`, `/skus`, `/stock`, `/reports`) |
| Tenant / CSDL | Ảnh chụp từ tenant QA `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) trên PostgreSQL thật + Redis thật; không H2/mock. Đơn vị dùng thực tế thay tenant/kho/dữ liệu của mình |
| Tài khoản mẫu | V1 `qa4-v1@example.com` (`QA4_V1_SYSADMIN`), V2 `qa4-v2@example.com` (`QA4_V2_WAREHOUSE_ADMIN`), V3 `qa4-v3@example.com` (`QA4_V3_OPS_MANAGER`), V4 `qa4-v4@example.com` (`QA4_V4_OPS_STAFF`), NEG `qa4-neg@example.com` (`QA4_NEG_STOCK_WRITE`). **Không ghi mật khẩu/token** |
| Nền tảng | Desktop `1440×1000` (`>= 1280px`) là luồng chính; Mobile emulation `390×844` tại [§4](#4-hướng-dẫn-dual-mode-mobile-390844) |
| Nguồn ảnh | Một TR canonical `TR-S13-001` 7.0 §15 (`retest2/`, 243 PNG — guide dùng 81 ảnh `r4/`), 8.0 §18 (`rework5-2026-12-19/`, 140 PNG), 8.1 §19 (`rework5-fix1-2026-12-19/`, 149 PNG) — guide dùng 35 ảnh copy tại `assets/sprint_13_inventory/r5/` · **Follow-up 2:** 8.5 §22/§24 — `evidence/followup2-2026-12-21/` **179 PNG**; guide dùng **18 ảnh** copy tại `assets/sprint_13_inventory/f2/` · **Follow-up 3:** 8.6 §25 — 13 ảnh mới `followup3-2026-12-21/` (guide dẫn TR §25) · **Follow-up 4:** 8.9 §27/§28 — `evidence/followup4-2026-12-21/` 285 PNG (QA 8.7), `evidence/followup4d-2026-12-21/` **364 PNG** (QA 8.8), `evidence/followup4e-2026-12-21/` **6 PNG** (QA 8.9, cross-dir md5 0); guide §3C nhúng **13 ảnh mới** chọn lọc từ 4D/4E, toàn bộ ảnh lịch sử được giữ |

## 2. Danh sách luồng nghiệp vụ

| STT | Luồng nghiệp vụ | Vai thực hiện | Bằng chứng TR 7.0 | Mục |
| :-- | :--- | :--- | :--- | :--- |
| 1 | Bật/tắt module theo tenant và kiểm tra phạm vi quyền | V1 Quản trị hệ thống | AC-03, AC-02 Pass | [3.1](#31-luồng-1--bậttắt-module-theo-tenant-và-kiểm-tra-phạm-vi-quyền) |
| 2 | Bảng điều phối việc cần làm, quét nhanh và chặn vai phủ định | V1 Quản trị hệ thống | AC-01, AC-02, AC-17 Pass | [3.2](#32-luồng-2--bảng-điều-phối-việc-cần-làm-quét-nhanh-và-chặn-vai-phủ-định) |
| 3 | Tạo kho, vị trí lưu trữ, đóng băng bin và kiểm lỗi inline | V2 Quản trị kho | AC-05, AC-18 Pass | [3.3](#33-luồng-3--tạo-kho-vị-trí-lưu-trữ-đóng-băng-bin-và-kiểm-lỗi-inline) |
| 4 | Tạo SKU, lô/hạn dùng và giữ lô không cho xuất | V2 Quản trị kho | AC-06 Pass | [3.4](#34-luồng-4--tạo-sku-lôhạn-dùng-và-giữ-lô-không-cho-xuất) |
| 5 | Cấu hình chính sách kho, khóa/mở kỳ và báo cáo XNT/Aging | V2 Quản trị kho | AC-14, AC-16, AC-19, AC-20 Pass | [3.5](#35-luồng-5--cấu-hình-chính-sách-kho-khóamở-kỳ-và-báo-cáo-xntaging) |
| 6 | Điều chuyển kho hai bước và xử lý chênh lệch | V3 Quản lý vận hành kho | AC-11 Pass | [3.6](#36-luồng-6--điều-chuyển-kho-hai-bước-và-xử-lý-chênh-lệch) |
| 7 | Kiểm kê mù và duyệt theo SoD | V3 Quản lý vận hành kho | AC-12 Pass | [3.7](#37-luồng-7--kiểm-kê-mù-và-duyệt-theo-sod) |
| 8 | Tạo phiếu xuất FEFO/FIFO, ghi sổ và đảo chứng từ | V4 Nhân sự vận hành kho | AC-10 Pass | [3.8](#38-luồng-8--tạo-phiếu-xuất-fefofifo-ghi-sổ-và-đảo-chứng-từ) |
| 9 | Nhập kho một phần, QC nhiều dòng, backorder và lỗi inline | V4 Nhân sự vận hành kho | AC-08, AC-18 Pass | [3.9](#39-luồng-9--nhập-kho-một-phần-qc-nhiều-dòng-backorder-và-lỗi-inline) |
| 10 | Tra cứu tồn, lọc/sort/F5, context menu, toast và tiếng Anh | V4 Nhân sự vận hành kho | AC-04, AC-17, AC-18, AC-19 Pass | [3.10](#310-luồng-10--tra-cứu-tồn-lọcsortf5-context-menu-toast-và-tiếng-anh) |

## 2.1. Vai người thực hiện và phạm vi quyền

Bốn vai và vai phủ định được tạo bằng IAM REST API và fixture user QA (không SQL nghiêng quyền, không wildcard), theo ma trận 15 permission hiệu lực tại [CONF-S13-004](../sprints/sprint_13_plugin_inventory/04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4; `inventory:stock:write` là legacy không hiệu lực.

| Vai / user QA | Phạm vi `inventory:*` (tóm tắt) | Bằng chứng chính | SoD / phủ định đã kiểm |
| :--- | :--- | :--- | :--- |
| V1 Quản trị hệ thống — `qa4-v1@example.com` | 7 permission inventory + 6 core: quản trị module, vai trò, chính sách, audit, xem kho | Ảnh luồng 1–2 | Bật/tắt module có hiệu lực ngay với V2/V4; truy cập trang quản trị theo quyền |
| V2 Quản trị kho — `qa4-v2@example.com` | 10 permission: quản trị kho/vị trí/SKU/lô, chính sách, khóa kỳ, chứng từ, báo cáo | Ảnh luồng 3–5 | Tạo/sửa danh mục, chính sách; không duyệt phiếu ngoài quyền |
| V3 Quản lý vận hành kho — `qa4-v3@example.com` | 11 permission: chuyển kho, kiểm kê, duyệt/ghi sổ, xử lý chênh lệch, báo cáo | Ảnh luồng 6–7 | Duyệt/ghi sổ theo SoD; ra soát chênh lệch; không tự duyệt việc do chính mình tạo |
| V4 Nhân sự vận hành kho — `qa4-v4@example.com` | 8 permission: xem kho/SKU/lô/tồn, nhặt hàng, nhập kho, đếm kiểm kê, không quản trị danh mục/khóa kỳ | Ảnh luồng 8–10, ảnh mobile | Không thấy nút tạo ngoài quyền; không thấy nút duyệt; chỉ thấy tab được phép |
| NEG — `qa4-neg@example.com` | 1 permission legacy `inventory:stock:write` (không hiệu lực) | Ảnh luồng 2 bước 6 | Vào ứng dụng bị chặn `403`; API từ chối |

## 3. Chi tiết từng luồng (Desktop 1440×1000, UI Rework 4)

### 3.1. Luồng 1 — Bật/tắt module theo tenant và kiểm tra phạm vi quyền
- **Vai người thực hiện:** V1 Quản trị hệ thống — quyền quản trị module/vai trò.
- **Mục đích:** Bật/tắt `inventory` cho tenant; khi tắt thì web ẩn module, khi bật lại thì người dùng vào được ngay.
- **Điều kiện trước:** Tenant có 10 module ACTIVE (trong đó có `inventory`); đăng nhập V1.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-03 (6 bước Pass), AC-02.

1. **Mở danh sách module của tenant tại trang quản trị module.**
   ![V1 luồng 1 bước 1 — danh sách module trước khi tắt](assets/sprint_13_inventory/r4/annot-v1-fl01-step01-danh-sach-module-truoc-khi-tat-desktop.png)
   *Kết quả:* danh sách module hiện trạng thái, `inventory` đang ACTIVE. Khung đỏ khoanh vùng danh sách module.
2. **Bấm tắt `inventory` và xác nhận trong drawer xác nhận.**
   ![V1 luồng 1 bước 2 — xác nhận tắt module](assets/sprint_13_inventory/r4/annot-v1-fl01-step02-xac-nhan-tat-module-desktop.png)
   *Kết quả:* drawer xác nhận nêu rõ hệ quả, nút xác nhận thực hiện tắt; dữ liệu tenant được giữ lại.
3. **Kiểm tra danh sách module sau khi tắt.**
   ![V1 luồng 1 bước 3 — module đã tắt](assets/sprint_13_inventory/r4/annot-v1-fl01-step03-module-da-tat-desktop.png)
   *Kết quả:* `inventory` chuyển INACTIVE; các module khác không đổi.
4. **Đăng nhập V2 mở web để xác nhận module bị ẩn khi tắt.**
   ![V1 luồng 1 bước 4 — web ẩn module khi tắt](assets/sprint_13_inventory/r4/annot-v1-fl01-step04-web-an-khi-module-tat-desktop.png)
   *Kết quả:* menu/route `inventory` không còn khả dụng; API trả `403 MODULE_DISABLED_FOR_TENANT`.
5. **Bật lại `inventory` và xem danh sách sau khi bật.**
   ![V1 luồng 1 bước 5 — module bật lại](assets/sprint_13_inventory/r4/annot-v1-fl01-step05-module-bat-lai-desktop.png)
   *Kết quả:* `inventory` ACTIVE trở lại, người dùng vào được bình thường; dữ liệu cũ vẫn còn.
6. **Đăng nhập V2 mở danh sách phiếu nhập để kiểm tra thao tác bị ẩn theo quyền.**
   ![V1 luồng 1 bước 6 — phân quyền V2 ẩn thao tác](assets/sprint_13_inventory/r4/annot-v1-fl01-step06-phan-quyen-v2-an-thao-tac-desktop.png)
   *Kết quả:* V2 chỉ thấy nút được phép, nút quản trị danh mục/duyệt phiếu không xuất hiện; URL/route giữ trạng thái. ID: `#inventory-navbar-tab-receipts`, `#inventory-receipt-list-table`.

### 3.2. Luồng 2 — Bảng điều phối việc cần làm, quét nhanh và chặn vai phủ định
- **Vai người thực hiện:** V1 Quản trị hệ thống (bước 1–2), V3 (bước 3), V4 (bước 4–5), NEG (bước 6).
- **Mục đích:** Mỗi vai vào thẳng việc cần làm, quét nhanh mã SKU/lô/vị trí; vai không có quyền bị chặn rõ ràng.
- **Điều kiện trước:** Có dữ liệu phiếu/kiểm kê theo vai; đăng nhập lần lượt từng tài khoản.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-01, AC-02, AC-17.

1. **Đăng nhập V1 mở bảng điều phối việc cần làm.**
   ![V1 luồng 2 bước 1 — bảng điều phối V1](assets/sprint_13_inventory/r4/annot-v1-fl02-step01-bang-dieu-phoi-v1-desktop.png)
   *Kết quả:* thẻ việc cần xử lý hiện theo quyền V1; ngày cập nhật `dd/MM/yyyy HH:mm`, không UUID thô. ID: `#inventory-home`, `#inventory-home-section-task`.
2. **Nhập mã vào ô quét nhanh để tìm SKU/lô/vị trí.**
   ![V1 luồng 2 bước 2 — quét nhanh V1](assets/sprint_13_inventory/r4/annot-v1-fl02-step02-quet-nhanh-v1-desktop.png)
   *Kết quả:* hệ thống điều hướng tới kết quả khớp; lỗi/không khớp có thông báo rõ. ID: `#inventory-home-quick-scan`.
3. **Đăng nhập V3 mở bảng điều phối để xem việc chờ duyệt/chênh lệch.**
   ![V1 luồng 2 bước 3 — bảng điều phối V3](assets/sprint_13_inventory/r4/annot-v1-fl02-step03-bang-dieu-phoi-v3-desktop.png)
   *Kết quả:* V3 thấy thẻ việc chờ duyệt/chênh lệch đúng quyền; không có thẻ quản trị danh mục. ID: `#inventory-home-section-transfers`.
4. **Đăng nhập V4 mở bảng điều phối việc vận hành.**
   ![V1 luồng 2 bước 4 — bảng điều phối V4](assets/sprint_13_inventory/r4/annot-v1-fl02-step04-bang-dieu-phoi-v4-desktop.png)
   *Kết quả:* V4 thấy việc nhập/xuất/kiểm kê được phép; thao tác nhanh hiện theo quyền. ID: `#inventory-home-section-quick`.
5. **Kiểm tra V4 không thấy nút tạo danh mục/khóa kỳ ngoài quyền.**
   ![V1 luồng 2 bước 5 — V4 ẩn nút tạo ngoài quyền](assets/sprint_13_inventory/r4/annot-v1-fl02-step05-v4-an-nut-tao-desktop.png)
   *Kết quả:* nút tạo bị ẩn, chỉ còn hành động V4 được phép; không lỗi console. ID: `#inventory-navbar-tab-receipts`.
6. **Đăng nhập vai phủ định NEG mở ứng dụng.**
   ![V1 luồng 2 bước 6 — vai phủ định bị chặn](assets/sprint_13_inventory/r4/annot-v1-fl02-step06-vai-phu-dinh-bi-chan-desktop.png)
   *Kết quả:* màn hình báo không có quyền truy cập; API từ chối bằng mã chuẩn; permission legacy `inventory:stock:write` không mở được chức năng.

### 3.3. Luồng 3 — Tạo kho, vị trí lưu trữ, đóng băng bin và kiểm lỗi inline
- **Vai người thực hiện:** V2 Quản trị kho — quyền quản trị kho/vị trí/bin.
- **Mục đích:** Tạo kho, thêm Zone/Rack/Bin, đóng băng bin; form kiểm lỗi inline và chuyển focus về trường lỗi đầu.
- **Điều kiện trước:** Có chi nhánh; đăng nhập V2.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.4/§15.10, flow AC-05, AC-18, BUG-745.

1. **Mở drawer tạo kho và bấm Lưu khi để trống để xem kiểm lỗi.**
   ![V2 luồng 3 bước 1 — tạo kho thiếu trường](assets/sprint_13_inventory/r4/annot-v2-fl03-step01-tao-kho-thieu-truong-desktop.png)
   *Kết quả:* lỗi inline đỏ tại các trường bắt buộc; không gửi request; dữ liệu không bị mất. ID: `#inventory-warehouse-drawer-panel`.
2. **Quan sát focus tự động về trường lỗi đầu tiên (Mã kho).**
   ![V2 luồng 3 bước 2 — focus trường lỗi đầu](assets/sprint_13_inventory/r4/annot-v2-fl03-step02-focus-truong-loi-dau-desktop.png)
   *Kết quả:* con trỏ nằm đúng ô `Mã kho`, lỗi inline hiện dưới trường. ID: `#inventory-warehouse-drawer-input-code`.
3. **Nhập Mã kho nhưng thiếu Tên rồi bấm Lưu lần nữa.**
   ![V2 luồng 3 bước 3 — focus trường Tên khi thiếu](assets/sprint_13_inventory/r4/annot-v2-fl03-step03-focus-ten-khi-thieu-name-desktop.png)
   *Kết quả:* focus chuyển về ô `Tên`, giữ nguyên Mã kho, không gửi request. ID: `#inventory-warehouse-drawer-input-name`.
4. **Điền đầy đủ thông tin kho và lưu.**
   ![V2 luồng 3 bước 4 — điền form tạo kho](assets/sprint_13_inventory/r4/annot-v2-fl03-step04-dien-form-tao-kho-desktop.png)
   *Kết quả:* kho được tạo, drawer chi tiết mở đúng kho mới. ID: `#inventory-warehouse-drawer-save`.
5. **Kiểm tra kho mới chưa có ô kệ và cảnh báo quản trị.**
   ![V2 luồng 3 bước 5 — kho mới chưa có ô](assets/sprint_13_inventory/r4/annot-v2-fl03-step05-kho-moi-chua-co-o-desktop.png)
   *Kết quả:* cảnh báo kho chưa có bin hiện rõ; bảng giữ header/footer cố định, chỉ cuộn vùng dữ liệu. ID: `#inventory-warehouse-bins-warning`.
6. **Thêm Zone, Rack, Bin cho kho mới.**
   ![V2 luồng 3 bước 6 — tạo Zone/Rack/Bin](assets/sprint_13_inventory/r4/annot-v2-fl03-step06-tao-zone-rack-bin-desktop.png)
   *Kết quả:* cây vị trí hiện đủ Zone/Rack/Bin; mã trùng báo lỗi inline. ID: `#inventory-warehouse-btn-add-zone`, `#inventory-bin-list-table`.
7. **Đóng băng một bin kèm lý do.**
   ![V2 luồng 3 bước 7 — đóng băng bin](assets/sprint_13_inventory/r4/annot-v2-fl03-step07-dong-bang-bin-desktop.png)
   *Kết quả:* bin chuyển trạng thái đóng băng, có lý do và người thực hiện. ID: `#inventory-bin-freeze-input-reason`, `#inventory-warehouse-chip-frozen-bins`.

### 3.4. Luồng 4 — Tạo SKU, lô/hạn dùng và giữ lô không cho xuất
- **Vai người thực hiện:** V2 Quản trị kho — quyền quản trị SKU/lô.
- **Mục đích:** Tạo SKU kèm UoM và cấu hình tồn; tìm lô, giữ lô để chặn xuất.
- **Điều kiện trước:** Đã có danh mục; đăng nhập V2.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-06.

1. **Mở drawer tạo SKU và bấm Lưu khi để trống.**
   ![V2 luồng 4 bước 1 — tạo SKU thiếu trường](assets/sprint_13_inventory/r4/annot-v2-fl04-step01-tao-sku-thieu-truong-desktop.png)
   *Kết quả:* lỗi inline tại trường bắt buộc; focus vào trường lỗi đầu; 0 request. ID: `#inventory-sku-drawer-panel`.
2. **Điền mã, tên, UoM, tồn min/max và lưu.**
   ![V2 luồng 4 bước 2 — điền form SKU + UoM](assets/sprint_13_inventory/r4/annot-v2-fl04-step02-dien-form-sku-va-uom-desktop.png)
   *Kết quả:* bảng UoM quy đổi hợp lệ, nút lưu hoạt động. ID: `#inventory-sku-drawer-input-code`, `#inventory-sku-drawer-save`.
3. **Kiểm tra SKU vừa tạo trong chi tiết.**
   ![V2 luồng 4 bước 3 — SKU đã tạo](assets/sprint_13_inventory/r4/annot-v2-fl04-step03-sku-da-tao-desktop.png)
   *Kết quả:* SKU hiện trong danh sách và drawer chi tiết, tồn min/max đúng. ID: `#inventory-sku-list-table`.
4. **Mở tab Lô & Serial, tìm lô theo mã.**
   ![V2 luồng 4 bước 4 — tìm lô theo mã](assets/sprint_13_inventory/r4/annot-v2-fl04-step04-tim-lo-theo-ma-desktop.png)
   *Kết quả:* bảng lô lọc đúng theo từ khóa; hạn dùng hiển thị `dd/MM/yyyy`. ID: `#inventory-navbar-tab-lots`.
5. **Mở context menu chuột phải trên dòng lô và chọn Giữ lô.**
   ![V2 luồng 4 bước 5 — menu giữ lô](assets/sprint_13_inventory/r4/annot-v2-fl04-step05-menu-giu-lo-desktop.png)
   *Kết quả:* menu ngữ cảnh đầy đủ (bàn phím/chuột phải), mở drawer nhập lý do giữ. ID: `#inventory-lot-btn-hold`.
6. **Nhập lý do giữ lô và kiểm tra lô bị chặn xuất.**
   ![V2 luồng 4 bước 6 — lô đã giữ bị chặn](assets/sprint_13_inventory/r4/annot-v2-fl04-step06-lo-da-giu-khong-xuat-duoc-desktop.png)
   *Kết quả:* lô hiện trạng thái đang giữ; khi tạo phiếu xuất lô này không được gợi ý. ID: `#inventory-lot-hold-input-reason`, `#inventory-lot-hold-btn-submit`.

### 3.5. Luồng 5 — Cấu hình chính sách kho, khóa/mở kỳ và báo cáo XNT/Aging
- **Vai người thực hiện:** V2 Quản trị kho (bước 1–4), V3/V1 được quyền (bước 5–6), báo cáo xem theo quyền (bước 7–9).
- **Mục đích:** Đổi chính sách kho theo tenant/kho, khóa kỳ kế toán, mở kỳ khi cần; xem XNT/Aging và xuất CSV.
- **Điều kiện trước:** Có dữ liệu nhập/xuất; đăng nhập đúng vai.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.3/§15.10, flow AC-14, AC-16, AC-19, AC-20, BUG-744.

1. **Mở màn Chính sách kho để xem giá trị hiện tại.**
   ![V2 luồng 5 bước 1 — chính sách kho hiện tại](assets/sprint_13_inventory/r4/annot-v2-fl05-step01-chinh-sach-kho-hien-tai-desktop.png)
   *Kết quả:* các giá trị costing method, near expiry, stale transit, require QC hiện rõ. ID: `#inventory-policy-screen`.
2. **Nhập giá trị khoảng hạn dùng không hợp lệ để kiểm lỗi.**
   ![V2 luồng 5 bước 2 — chính sách giá trị sai](assets/sprint_13_inventory/r4/annot-v2-fl05-step02-chinh-sach-gia-tri-sai-desktop.png)
   *Kết quả:* lỗi inline tại trường sai, focus đúng trường, 0 request. ID: `#inventory-policy-input-near-expiry-days`.
3. **Nhập giá trị hợp lệ và xác nhận lưu chính sách.**
   ![V2 luồng 5 bước 3 — xác nhận lưu chính sách](assets/sprint_13_inventory/r4/annot-v2-fl05-step03-xac-nhan-luu-chinh-sach-desktop.png)
   *Kết quả:* hộp xác nhận inline/CTA (không Modal); Esc hủy an toàn. ID: `#inventory-policy-btn-save`.
4. **Tải lại trang để kiểm tra chính sách đã lưu.**
   ![V2 luồng 5 bước 4 — chính sách đã lưu](assets/sprint_13_inventory/r4/annot-v2-fl05-step04-chinh-sach-da-luu-desktop.png)
   *Kết quả:* chính sách giữ giá trị mới sau reload; audit ghi nhận thay đổi. ID: `#inventory-policy-form`.
5. **Mở Khóa kỳ, tạo kỳ tháng mới.**
   ![V2 luồng 5 bước 5 — kỳ khóa đã tạo](assets/sprint_13_inventory/r4/annot-v2-fl05-step05-ky-khoa-da-tao-desktop.png)
   *Kết quả:* kỳ mới ở trạng thái ACTIVE, ngày giờ `dd/MM/yyyy HH:mm`. ID: `#inventory-period-input-month`.
6. **Mở khóa kỳ bằng người khác người tạo (Checker/V3) kèm lý do.**
   ![V2 luồng 5 bước 6 — xác nhận mở khóa kỳ](assets/sprint_13_inventory/r4/annot-v2-fl05-step06-xac-nhan-mo-khoa-ky-desktop.png)
   *Kết quả:* drawer xác nhận mở khóa, bắt buộc lý do; kỳ chuyển UNLOCKED. ID: `#inventory-period-input-unlock-reason`, `#inventory-period-btn-submit-unlock`.
7. **Mở báo cáo Xuất nhập tồn và đối chiếu công thức Đầu kỳ + Nhập − Xuất = Cuối kỳ.**
   ![V2 luồng 5 bước 7 — báo cáo XNT](assets/sprint_13_inventory/r4/annot-v2-fl05-step07-bao-cao-xnt-desktop.png)
   *Kết quả:* số liệu khớp API; cột giá vốn hiện theo quyền. ID: `#inventory-report-list-table`.
8. **Chuyển sang báo cáo Aging, lọc bucket NO_EXPIRY và kiểm tra ID dòng.**
   ![V2 luồng 5 bước 8 — Aging lọc bucket, ID duy nhất](assets/sprint_13_inventory/r4/annot-v2-fl05-step08-aging-loc-bucket-id-duy-nhat-desktop.png)
   *Kết quả:* mọi dòng/cell/menu có `#id` duy nhất (kể cả các dòng trùng nội dung chỉ khác kho); sort/F5/context menu hoạt động đúng. ID: `#inventory-report-filter-report`.
9. **Xuất CSV báo cáo XNT theo bộ lọc đang chọn.**
   ![V2 luồng 5 bước 9 — xuất CSV XNT](assets/sprint_13_inventory/r4/annot-v2-fl05-step09-xuat-csv-xnt-desktop.png)
   *Kết quả:* file CSV tải về đúng bộ lọc; lỗi khoảng ngày hiển thị inline + API 400. ID: `#inventory-report-export-error`.

### 3.6. Luồng 6 — Điều chuyển kho hai bước và xử lý chênh lệch
- **Vai người thực hiện:** V3 Quản lý vận hành kho (và V4 được phép nhặt/nhận theo quyền).
- **Mục đích:** Tạo phiếu chuyển TWO_STEP, xuất chuyển, nhận hàng ở kho đích; xử lý chênh lệch có lý do.
- **Điều kiện trước:** Có tồn ở kho nguồn; hai kho khác nhau; đăng nhập V3.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.10, flow AC-11.

1. **Mở drawer tạo phiếu chuyển kho, chọn kho đi/kho đến và dòng hàng.**
   ![V3 luồng 6 bước 1 — tạo phiếu chuyển kho](assets/sprint_13_inventory/r4/annot-v3-fl06-step01-tao-phieu-chuyen-kho-desktop.png)
   *Kết quả:* stepper 1-2-3 hiện rõ; kho đi/đến hiện mã - tên. ID: `#inventory-transfer-drawer-warehouse-from`, `#inventory-transfer-drawer-warehouse-to`.
2. **Bấm Xuất chuyển tại bước 1 để xác nhận xuất khỏi kho nguồn.**
   ![V3 luồng 6 bước 2 — xuất chuyển bước 1](assets/sprint_13_inventory/r4/annot-v3-fl06-step02-xuat-chuyen-buoc-1-desktop.png)
   *Kết quả:* tồn chuyển sang Đang đi đường; phiếu ở trạng thái IN_TRANSIT. ID: `#inventory-transfer-btn-dispatch`.
3. **Nhận hàng tại kho đích ở bước 2.**
   ![V3 luồng 6 bước 3 — nhận hàng kho đích](assets/sprint_13_inventory/r4/annot-v3-fl06-step03-nhan-hang-kho-dich-desktop.png)
   *Kết quả:* form nhận hiện số gửi/số nhận; nhập số thực nhận và lý do nếu lệch. ID: `#inventory-transfer-btn-receive`.
4. **Mở bảng chênh lệch để xem các dòng lệch cần xử lý.**
   ![V3 luồng 6 bước 4 — bảng chênh lệch V3](assets/sprint_13_inventory/r4/annot-v3-fl06-step04-bang-chenh-lech-v3-desktop.png)
   *Kết quả:* bảng chênh lệch lọc theo kho/trạng thái; giữ header/footer cố định. ID: `#inventory-transfer-discrepancy-table`.
5. **Mở drawer xử lý chênh lệch, chọn phương án và nhập lý do.**
   ![V3 luồng 6 bước 5 — drawer xử lý chênh lệch](assets/sprint_13_inventory/r4/annot-v3-fl06-step05-drawer-xu-ly-chenh-lech-desktop.png)
   *Kết quả:* drawer có phương án xử lý và trường lý do; nút xác nhận chỉ mở khi hợp lệ. ID: `#inventory-transfer-resolve-drawer-panel`.
6. **Bấm xác nhận khi chưa nhập lý do để kiểm lỗi inline.**
   ![V3 luồng 6 bước 6 — xử lý thiếu lý do báo lỗi](assets/sprint_13_inventory/r4/annot-v3-fl06-step06-xu-ly-khong-ly-do-loi-desktop.png)
   *Kết quả:* lỗi inline tại trường lý do, focus về trường, 0 request. ID: `#inventory-transfer-resolve-input-reason`.
7. **Nhập lý do hợp lệ và xác nhận; phiếu chuyển sang đã ghi sổ.**
   ![V3 luồng 6 bước 7 — đã xử lý chênh lệch](assets/sprint_13_inventory/r4/annot-v3-fl06-step07-da-xu-ly-xong-desktop.png)
   *Kết quả:* phiếu POSTED, tồn kho đích/nguồn cân đối; audit ghi nhận đủ. ID: `#inventory-transfer-resolve-btn-confirm`, `#inventory-toast-success`.

### 3.7. Luồng 7 — Kiểm kê mù và duyệt theo SoD
- **Vai người thực hiện:** V3 Quản lý vận hành kho tạo/ra soát/duyệt; V4 đếm (bước đếm dùng chung luồng nghiệp vụ).
- **Mục đích:** Tạo phiên kiểm kê mù, nhập số đếm, ra soát chênh lệch và duyệt/ghi sổ có kiểm soát ngưỡng.
- **Điều kiện trước:** Kho có hàng; người duyệt khác người đếm/người tạo (SoD); đăng nhập V3.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.9 (flow BUG-741), AC-12.

1. **Mở drawer tạo phiên kiểm kê mù (FULL) cho kho.**
   ![V3 luồng 7 bước 1 — tạo phiên kiểm kê mù](assets/sprint_13_inventory/r4/annot-v3-fl07-step01-tao-phien-kiem-ke-mu-desktop.png)
   *Kết quả:* form chọn kho/scope/blind; nhãn scope hiển thị tiếng Việt (`Toàn kho`). ID: `#inventory-create-toggle-blind`, `#inventory-create-select-scope`.
2. **Bắt đầu phiên để chuyển sang trạng thái đang đếm mù.**
   ![V3 luồng 7 bước 2 — phiên đang đếm mù](assets/sprint_13_inventory/r4/annot-v3-fl07-step02-phien-dang-dem-mu-desktop.png)
   *Kết quả:* phiên COUNTING; số hệ thống bị ẩn với người đếm (blind). ID: `#inventory-stocktake-btn-start`.
3. **Nhập số đếm từng dòng và bấm lưu số đếm.**
   ![V3 luồng 7 bước 3 — lưu số đếm](assets/sprint_13_inventory/r4/annot-v3-fl07-step03-luu-so-dem-desktop.png)
   *Kết quả:* các dòng đã đếm được tô rõ; lỗi inline nếu số âm/không hợp lệ. ID: `#inventory-stocktake-btn-save-count`.
4. **Trình duyệt để chuyển phiên sang chờ duyệt.**
   ![V3 luồng 7 bước 4 — phiên chờ duyệt](assets/sprint_13_inventory/r4/annot-v3-fl07-step04-phien-cho-duyet-desktop.png)
   *Kết quả:* phiên REVIEWING, hiện bảng chênh lệch số đếm vs hệ thống. ID: `#inventory-stocktake-btn-review`.
5. **V3 ra soát chênh lệch và ngưỡng duyệt.**
   ![V3 luồng 7 bước 5 — V3 ra soát chênh lệch](assets/sprint_13_inventory/r4/annot-v3-fl07-step05-v3-ra-soat-chenh-lech-desktop.png)
   *Kết quả:* bảng chênh lệch và bước xác nhận hiện đủ; SoD ngăn tự duyệt sai vai. ID: `#inventory-stocktake-review-table`.
6. **Bấm duyệt khi vượt ngưỡng để kiểm thông báo chặn.**
   ![V3 luồng 7 bước 6 — duyệt vượt ngưỡng bị chặn](assets/sprint_13_inventory/r4/annot-v3-fl07-step06-duyet-vuot-nguong-bi-chan-desktop.png)
   *Kết quả:* yêu cầu bật xác nhận ngưỡng/người duyệt phù hợp; thông báo lỗi inline rõ ràng, 0 request khi chưa đủ điều kiện. ID: `#inventory-stocktake-toggle-threshold-check`.
7. **Xác nhận duyệt hợp lệ; phiên POSTED và sinh chứng từ điều chỉnh.**
   ![V3 luồng 7 bước 7 — phiên đã ghi sổ](assets/sprint_13_inventory/r4/annot-v3-fl07-step07-phien-da-ghi-so-desktop.png)
   *Kết quả:* phiên POSTED, danh sách chứng từ điều chỉnh hiện đầy đủ; tồn kho cập nhật. ID: `#inventory-stocktake-btn-approve`, `#inventory-stocktake-vouchers-list`.

### 3.8. Luồng 8 — Tạo phiếu xuất FEFO/FIFO, ghi sổ và đảo chứng từ
- **Vai người thực hiện:** V4 Nhân sự vận hành kho — quyền tạo/nhặt/ghi sổ phiếu xuất.
- **Mục đích:** Tạo phiếu xuất, chọn chiến lược FEFO/FIFO, nhặt hàng, ghi sổ và đảo chứng từ khi cần (tồn phục hồi đúng).
- **Điều kiện trước:** Có tồn khả dụng ở kho; lô không bị giữ; đăng nhập V4.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.9/§15.10, flow AC-10, BUG-736.

1. **Mở drawer tạo phiếu xuất, chọn kho ngữ cảnh và dòng SKU.**
   ![V4 luồng 8 bước 1 — tạo phiếu xuất](assets/sprint_13_inventory/r4/annot-v4-fl08-step01-tao-phieu-xuat-desktop.png)
   *Kết quả:* stepper 1-2-3, kho hiện mã - tên; SKU chọn từ picker danh mục. ID: `#inventory-issue-drawer-panel`.
2. **Chọn chiến lược FEFO và xem gợi ý nhặt theo lô.**
   ![V4 luồng 8 bước 2 — gợi ý FEFO](assets/sprint_13_inventory/r4/annot-v4-fl08-step02-goi-y-fefo-desktop.png)
   *Kết quả:* gợi ý lô/hạn dùng theo FEFO, không chọn lô đang giữ. ID: `#inventory-issue-suggestions`.
3. **Nhập số lượng nhặt và xác nhận nhặt hàng.**
   ![V4 luồng 8 bước 3 — xác nhận nhặt hàng](assets/sprint_13_inventory/r4/annot-v4-fl08-step03-xac-nhan-nhat-hang-desktop.png)
   *Kết quả:* số nhặt được kiểm soát không vượt tồn khả dụng; lỗi inline khi thiếu. ID: `#inventory-issue-btn-pick`.
4. **Bấm ghi sổ phiếu xuất.**
   ![V4 luồng 8 bước 4 — phiếu xuất đã ghi sổ](assets/sprint_13_inventory/r4/annot-v4-fl08-step04-phieu-xuat-da-ghi-so-desktop.png)
   *Kết quả:* phiếu POSTED, tồn kho giảm đúng; toast góc trên phải. ID: `#inventory-issue-btn-post`, `#inventory-toast-success`.
5. **Mở drawer đảo chứng từ phiếu xuất, chọn thời điểm và nhập lý do.**
   ![V4 luồng 8 bước 5 — xác nhận đảo chứng từ](assets/sprint_13_inventory/r4/annot-v4-fl08-step05-xac-nhan-dao-chung-tu-desktop.png)
   *Kết quả:* ngày giờ hiển thị `dd/MM/yyyy HH:mm` (không ISO thô); lý do bắt buộc và focus đúng trường lỗi. ID: `#inventory-reverse-input-reason`, `#inventory-reverse-btn-confirm`.
6. **Kiểm tra tồn kho sau khi đảo phiếu xuất.**
   ![V4 luồng 8 bước 6 — tồn kho phục hồi sau đảo](assets/sprint_13_inventory/r4/annot-v4-fl08-step06-ton-kho-phuc-hoi-sau-dao-desktop.png)
   *Kết quả:* tồn kho và sổ cái khôi phục đúng số trước khi xuất; phiếu gốc vẫn giữ liên kết. ID: `#inventory-issue-detail-form`.

### 3.9. Luồng 9 — Nhập kho một phần, QC nhiều dòng, backorder và lỗi inline
- **Vai người thực hiện:** V4 Nhân sự vận hành kho — quyền nhận hàng/QC.
- **Mục đích:** Nhận một phần, tạo backorder, xử lý QC từng dòng và chỉ POSTED khi hết dòng chờ QC.
- **Điều kiện trước:** Có phiếu nhập DRAFT/READY; kho có chính sách require QC nếu kiểm QC; đăng nhập V4.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.9, flow BUG-733, BUG-734, BUG-735, BUG-732.

1. **Tạo phiếu nhập 2 dòng tại kho có kiểm QC.**
   ![V4 luồng 9 bước 1 — tạo phiếu nhập 2 dòng](assets/sprint_13_inventory/r4/annot-v4-fl09-step01-tao-phieu-nhap-2-dong-desktop.png)
   *Kết quả:* phiếu nhập mở ở bước nhận; 2 dòng hàng hiện từ picker. ID: `#inventory-create-drawer-panel`, `#inventory-create-btn-add-line`.
2. **Nhập thực nhận 8/10 cho dòng lô và xem trạng thái từng dòng.**
   ![V4 luồng 9 bước 2 — nhận một phần 8 trên 10](assets/sprint_13_inventory/r4/annot-v4-fl09-step02-nhan-mot-phan-8-tren-10-desktop.png)
   *Kết quả:* chênh lệch hiển thị inline; hệ thống gợi ý tạo phiếu nhập bù. ID: `#inventory-receipt-btn-receive`.
3. **Chọn tạo phiếu nhập bù (backorder) trong xác nhận.**
   ![V4 luồng 9 bước 3 — chọn tạo phiếu nhập bù](assets/sprint_13_inventory/r4/annot-v4-fl09-step03-chon-tao-phieu-nhap-bu-desktop.png)
   *Kết quả:* backorder được tạo nối vào phiếu gốc; xử lý được cả dòng có QC. ID: `#inventory-receipt-btn-backorder`.
4. **Mở hàng chờ QC và chỉ thấy các dòng đang PENDING.**
   ![V4 luồng 9 bước 4 — hàng chờ kiểm chất](assets/sprint_13_inventory/r4/annot-v4-fl09-step04-hang-cho-kiem-chat-desktop.png)
   *Kết quả:* form QC chỉ liệt kê dòng chờ; dòng đã QC không lặp lại. ID: `#inventory-receipt-qc-form`.
5. **Nhập kết quả QC (đạt/không đạt, lý do) và bấm xác nhận.**
   ![V4 luồng 9 bước 5 — xác nhận kết quả QC](assets/sprint_13_inventory/r4/annot-v4-fl09-step05-xac-nhan-ket-qua-qc-desktop.png)
   *Kết quả:* kết quả QC ghi nhận cho từng dòng; tổng lỗi QC không còn tồn đọng; nút Next mở khi hợp lệ. ID: `#inventory-receipt-btn-confirm-qc`.
6. **Kiểm tra phiếu đã POSTED khi tất cả dòng xử lý xong.**
   ![V4 luồng 9 bước 6 — phiếu nhập posted](assets/sprint_13_inventory/r4/annot-v4-fl09-step06-phieu-nhap-posted-desktop.png)
   *Kết quả:* phiếu POSTED đúng lúc; không lỗi 409 thừa; mã trạng thái chuẩn `IN_QC`/`POSTED`. ID: `#inventory-receipt-detail-form`.
7. **Ở phiếu nháp nhận hàng, bấm Next khi chưa nhập dữ liệu để kiểm lỗi.**
   ![V4 luồng 9 bước 7 — nhận hàng thiếu dữ liệu](assets/sprint_13_inventory/r4/annot-v4-fl09-step07-nhan-hang-thieu-du-lieu-desktop.png)
   *Kết quả:* lỗi validation hiển thị tại từng trường; focus trường lỗi đầu; 0 request. ID: `#inventory-receipt-confirm-receive`.
8. **Quan sát lỗi inline giữ dữ liệu đã nhập khi chuyển bước.**
   ![V4 luồng 9 bước 8 — lỗi inline giữ dữ liệu](assets/sprint_13_inventory/r4/annot-v4-fl09-step08-loi-inline-giu-du-lieu-desktop.png)
   *Kết quả:* dữ liệu đã nhập không mất, tổng hợp lỗi rõ ràng, không chặn sai; Esc đóng confirm an toàn. ID: `#inventory-receipt-confirm-error`.

### 3.10. Luồng 10 — Tra cứu tồn, lọc/sort/F5, context menu, toast và tiếng Anh
- **Vai người thực hiện:** V4 Nhân sự vận hành kho (có quyền xem tồn; kế toán/V3 xem theo quyền).
- **Mục đích:** Tra cứu tồn/bảng dữ liệu nhanh, giữ trạng thái lọc/sort trên URL, thao tác ngữ cảnh, đọc thông báo và chuyển ngôn ngữ Anh.
- **Điều kiện trước:** Có dữ liệu tồn/kho/phiếu; đăng nhập V4.
- **Bằng chứng:** `TR-S13-001` 7.0 §15.3/§15.10, flow AC-04, AC-17, AC-18, AC-19, AC-20.

1. **Mở bảng tồn kho để xem tồn thực tế/đang giữ/khả dụng.**
   ![V4 luồng 10 bước 1 — bảng tồn kho](assets/sprint_13_inventory/r4/annot-v4-fl10-step01-bang-ton-kho-desktop.png)
   *Kết quả:* dữ liệu tồn hiện đúng kho ngữ cảnh; cột số/ngày đúng định dạng; header/footer cố định. ID: `#inventory-stock-list-table`.
2. **Lọc theo từ khóa rồi nhấn F5.**
   ![V4 luồng 10 bước 2 — lọc F5 giữ trạng thái](assets/sprint_13_inventory/r4/annot-v4-fl10-step02-loc-f5-giu-trang-thai-desktop.png)
   *Kết quả:* bộ lọc/trang thái nằm trên URL, giữ nguyên sau F5/Back/Forward. ID: `#inventory-stock-filter-sku`.
3. **Mở context menu chuột phải trên dòng dữ liệu để thao tác.**
   ![V4 luồng 10 bước 3 — context menu chuột phải](assets/sprint_13_inventory/r4/annot-v4-fl10-step03-context-menu-chuot-phai-desktop.png)
   *Kết quả:* menu ngữ cảnh đủ hành động, i18n, không emoji; fallback nút 3 chấm trên mobile. ID: `#inventory-stock-row-menu-<rowKey>`.
4. **Mở drawer chi tiết dòng và nhấn F5 để kiểm tra khôi phục trạng thái.**
   ![V4 luồng 10 bước 4 — drawer chi tiết F5](assets/sprint_13_inventory/r4/annot-v4-fl10-step04-drawer-chi-tiet-f5-desktop.png)
   *Kết quả:* drawer mở đúng bản ghi qua URL, giữ sau reload; không dùng Modal. ID: `#inventory-stock-drawer-panel`.
5. **Thực hiện thao tác thành công để xem toast góc trên phải.**
   ![V4 luồng 10 bước 5 — toast góc trên phải](assets/sprint_13_inventory/r4/annot-v4-fl10-step05-toast-goc-tren-phai-desktop.png)
   *Kết quả:* toast thành công ở góc trên phải, tự ẩn, không đè footer bảng. ID: `#inventory-toast-success`.
6. **Mở form có kiểm lỗi để quan sát lỗi inline + focus giữ dữ liệu.**
   ![V4 luồng 10 bước 6 — lỗi inline giữ dữ liệu và focus](assets/sprint_13_inventory/r4/annot-v4-fl10-step06-loi-inline-giu-du-lieu-va-focus-desktop.png)
   *Kết quả:* lỗi ngay cạnh trường, focus trường lỗi đầu, dữ liệu giữ nguyên; 0 console.error. ID: `#inventory-warehouse-drawer-input-code`.
7. **Chuyển ngôn ngữ sang tiếng Anh để kiểm tra i18n hai chiều.**
   ![V4 luồng 10 bước 7 — giao diện tiếng Anh](assets/sprint_13_inventory/r4/annot-v4-fl10-step07-giao-dien-tieng-anh-desktop.png)
   *Kết quả:* nhãn/cột/nút chuyển tiếng Anh đầy đủ, 0 raw key; quay lại tiếng Việt vẫn giữ trạng thái. ID: `#inventory-navbar-tab-skus`.
8. **Mở báo cáo XNT với khoảng ngày sai để xem thông báo lỗi.**
   ![V4 luồng 10 bước 8 — báo cáo khoảng ngày sai](assets/sprint_13_inventory/r4/annot-v4-fl10-step08-bao-cao-khoang-ngay-sai-desktop.png)
   *Kết quả:* lỗi inline + API 400 `INV_DATE_RANGE_INVALID`, không hiển thị dữ liệu sai. ID: `#inventory-report-filter-from-error`.

## 3B. Rework 5 — 10 cải tiến theo phản hồi người dùng (Desktop 1440×1000, 2026-12-19)

Mười yêu cầu trực tiếp người dùng ngày 2026-12-19 được kiểm chứng theo `AC-S13-005-01..12`: QA 8.0 §18 phát hiện 13 bug `BUG-767..779`, FIX1 xử lý và **retest Pass tại `TR-S13-001` 8.1 §19** (13/13 bug Verified — Done, 12/12 AC Pass, 183 bước: 179 Pass / 0 Fail / 2 Blocked / 2 Not Run do môi trường). Ảnh dưới đây copy từ evidence `rework5-2026-12-19/` và `rework5-fix1-2026-12-19/` (bản gốc trong TR §18/§19, không sửa); ảnh cuối footer/phiên/off-canvas lấy từ 8.1.

### 3B.1. Điều hướng 2 tầng, phân nhóm và tab nội màn (`AC-S13-005-01`)

- **Vai / quyền:** mọi vai được cấp màn; mỗi nhóm chỉ hiện mục được phép (V2 đầy đủ, V4 rút gọn).
- **Mục đích:** 14 màn không còn dàn phẳng; nhóm cấp 1 + mục cấp 2 desktop; accordion mobile `?nav=1`; tab nội màn 2 tầng (Thông tin/Không gian & vị trí, Lịch sử/Chi tiết, Lô/Serial, Báo cáo) đồng bộ URL F5/Back/Forward.
- **Bằng chứng:** `TR-S13-001` 8.0 §18 `R5-F01` (20/20 Pass), `R5-F06`/`R5-F07`; `BUG-769` aria và `BUG-767` xung đột `?nav=1`/`?settingsNav=1` đã Verified — Done (8.1). Trên route plugin settings dùng `?settingsNav=1`, inventory giữ `?nav=1`, route settings thường vẫn `?nav=1`.
- **Bước chính:**
  1. Mở `/settings/apps/inventory/home` bằng V2: thanh nav có 5 nhóm cấp 1 (`Tổng quan`, `Danh mục`, `Chứng từ`, `Tồn & Báo cáo`, `Kiểm soát`), nhóm đang mở mới hiện mục cấp 2; nhóm rỗng bị ẩn. ID: `#inventory-nav-group-btn-<group>`, `#inventory-navbar-items`.
     ![Rework 5 — nav 5 nhóm desktop](assets/sprint_13_inventory/r5/r5-01-nav-5-groups-desktop.png)
     *Kết quả:* 5 nhóm rõ ràng, mục active có highlight + `aria-current="page"`, nhóm có `aria-expanded`/`aria-controls` (đã kiểm 8.1), không dàn phẳng 14 tab.
  2. Bấm nhóm `Danh mục`: tầng 2 hiện `Kho & vị trí`, `SKU & UoM`, `Lô & Serial`; chọn `Kho & vị trí`. ID: `#inventory-navbar-tab-warehouses`.
     ![Rework 5 — nhóm Danh mục active](assets/sprint_13_inventory/r5/r5-02-nav-group-catalog-desktop.png)
     *Kết quả:* URL `/warehouses`, nhóm `Danh mục` là nhóm active, chỉ mục của nhóm hiển thị.
  3. Mở drawer kho và chuyển tab 2 tầng `Không gian & vị trí`/`Thông tin` bằng chuột hoặc bàn phím (`Arrow`/`Home`/`End`): URL `?drawer=warehouse&id=...&tab=locations`; F5 giữ tab. ID: `#inventory-warehouse-tabs-group-general`, `#inventory-warehouse-tabs-group-space`, `#inventory-warehouse-tab-info`.
     ![Rework 5 — tab nội màn 2 tầng](assets/sprint_13_inventory/r5/r5-03-warehouse-tabs-2-tier.png)
     *Kết quả:* tab 2 tầng gọn, đúng URL, không tạo route mới; tab `Lịch sử`/`Chi tiết` của audit và `Lô`/`Serial`, `Báo cáo` áp dụng cùng chuẩn.

### 3B.2. Màn tổng quan bố cục theo vai (`AC-S13-005-02`)

- **Vai / quyền:** V4 Nhân sự vận hành kho (ưu tiên nút lớn), V3 Quản lý vận hành kho, V2 Quản trị kho, V1 Quản trị hệ thống (ưu tiên số liệu), fallback khi nhiều/không khớp vai.
- **Mục đích:** Nhân viên vận hành thấy nút hành động lớn highlight lên đầu; quản lý thấy số liệu/sức khỏe module trước.
- **Bằng chứng:** `TR-S13-001` 8.0 §18 `R5-F02` (11 bước, 4 biến thể + fallback); `BUG-768` nút V4 mobile 40px <48px (FIX1).
- **Bước chính:**
  1. Đăng nhập V4 mở `/home`: biến thể `data-home-variant="action-first"`, khối nút lớn `#inventory-home-v4-actions` (Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu/Quét) nằm trên cùng, nút `>=48px` mobile/`>=56px` desktop, tiếp theo là “Việc của tôi” (`#inventory-home-section-task`).
     ![Rework 5 — home V4 action-first](assets/sprint_13_inventory/r5/r5-04-home-v4-action-first.png)
     *Kết quả:* nút lớn dễ bấm, không lẫn nhiều số liệu phía trên; bấm nút mở drawer đúng quyền.
  2. Đăng nhập V3 mở home: `data-home-variant="data-ops"`, khối việc cần xử lý/duyệt & chênh lệch lên đầu, không có khối quản trị hệ thống.
     ![Rework 5 — home V3 data-ops](assets/sprint_13_inventory/r5/r5-05-home-v3-data-ops.png)
     *Kết quả:* ưu tiên việc vận hành cần xử lý; kiểm kê/điều chuyển mở đúng filter.
  3. Đăng nhập V2 mở home: `data-master`, ưu tiên danh mục/setup và số liệu kho; bấm thẻ `#inventory-home-card-master-warehouses_without_bins` mở danh sách có filter `?missing_bins=1` (giữ `warehouse` nếu chọn kho).
     ![Rework 5 — home V2 data-master](assets/sprint_13_inventory/r5/r5-06-home-v2-data-master.png)
     *Kết quả:* thẻ số liệu mở đúng filter; không số liệu giả.
  4. Đăng nhập V1 mở home: `data-admin`, khối “Sức khỏe module” (`#inventory-home-v1-health-title`) + quản trị module/vai trò/policy/audit.
     ![Rework 5 — home V1 data-admin](assets/sprint_13_inventory/r5/r5-07-home-v1-data-admin.png)
     *Kết quả:* quản lý thấy số liệu tổng quan trước khi xuống setup.

### 3B.3. Vị trí kho trên bản đồ Leaflet — chọn trực tiếp trên ứng dụng (`AC-S13-005-03`, cập nhật follow-up 2)

- **Vai / quyền:** V2/V3 quản trị kho (`inventory:warehouse:manage`) được chọn/lưu; V1/nhân sự chỉ đọc (`inventory:warehouse:read`) thấy marker + hint chỉ xem; thiếu quyền API trả 403. Ma trận quyền `CONF-S13-005` giữ nguyên.
- **Mục đích:** Chọn vị trí kho trực tiếp trên bản đồ Leaflet nhúng trong ứng dụng (click bản đồ/kéo ghim), tìm địa điểm hoặc nhập tay, lưu tọa độ/địa chỉ; không mở OpenStreetMap/tab ngoài; fallback offline + nhập tay khi mạng lỗi; không gửi token ra dịch vụ ngoài.
- **Bằng chứng:** `TR-S13-001` 8.5 §24 + §22.9 F03 (retest follow-up 2: `BUG-784` Verified — Done): tile **Esri ArcGIS World Street Map** thật 6/6 desktop + 3/3 mobile; attribution chỉ text (0 anchor/`target="_blank"`, 0 link OSM); click map + kéo ghim đổi lat/lng; tìm **Photon** 5 kết quả chọn được; lưu/F5 giữ tọa độ; V1 read-only hint; offline banner + nhập tay; 0 app `console.error`. Lịch sử: 8.0 §18 `R5-F03` (offline do DNS OSM).
- **Bước chính:**
  1. Mở drawer tạo/sửa kho (V2): bản đồ Leaflet (bundle same-origin) tải tile thật từ `server.arcgisonline.com` + attribution text Esri; có hint chọn trực tiếp `#inventory-warehouse-map-pick-hint`; khi tile lỗi/offline hiện banner offline + nút thử lại, form nhập `latitude`/`longitude`/`address` vẫn dùng được. ID: `#inventory-warehouse-map`, `#inventory-warehouse-drawer-input-latitude`, `#inventory-warehouse-drawer-input-longitude`, `#inventory-warehouse-drawer-input-address`.
     ![Follow-up 2 — bản đồ Esri thật + tìm địa điểm Photon](assets/sprint_13_inventory/f2/f2-07-map-photon-search-1440x1000.png)
     *Kết quả:* bản đồ hiển thị thật ngay trong ứng dụng; click trên bản đồ hoặc kéo ghim cập nhật tọa độ; tìm địa điểm bằng Photon thủ công (tối đa 5 kết quả, cooldown 1s, không autocomplete) chọn được kết quả; không còn link mở OSM.
  2. Nhập tay tọa độ (ví dụ `21.027764` / `105.83416`) + địa chỉ hoặc chọn kết quả tìm kiếm; nhập ngoài miền (`latitude=95`) thấy lỗi inline 1 nơi tại trường, `aria-invalid=true`, dữ liệu giữ nguyên. ID: `#inventory-warehouse-map`, `#inventory-warehouse-drawer-btn-search-location`, `#inventory-warehouse-drawer-btn-clear-location`.
     *Kết quả:* lưu gửi `latitude`/`longitude`/`address`; xóa vị trí gửi `clear_location=true`; validate cặp tọa độ/miền/độ dài địa chỉ.
  3. Lưu kho và mở lại chi tiết (kể cả F5): marker, tọa độ 6 chữ số và địa chỉ hiển thị đúng; V1 chỉ đọc thấy hint `#inventory-warehouse-map-readonly-hint`, không có nút chọn/kéo/tìm/xóa; mobile `390×844` bản đồ vừa khung, không tràn ngang. ID: `#inventory-warehouse-location-panel`.
     ![Follow-up 2 — chi tiết vị trí đã lưu](assets/sprint_13_inventory/f2/f2-08-map-saved-detail-1440x1000.png)
     ![Follow-up 2 — V1 chỉ đọc vị trí](assets/sprint_13_inventory/f2/f2-09-map-readonly-v1-1440x1000.png)
     ![Follow-up 2 — bản đồ mobile 390×844](assets/sprint_13_inventory/f2/f2-10-map-mobile-390x844.png)
     *Kết quả:* dữ liệu bền qua F5; read-only đúng quyền; mobile thao tác được vị trí, không tràn ngang; tìm kiếm chỉ chạy khi bấm nút (không autocomplete).

### 3B.4. Lưới cấu hình khu/kệ/ô (`AC-S13-005-04`)

- **Vai / quyền:** V2 quản trị kho tạo khu/kệ/ô, khóa/mở khóa, đặt mặc định; V1/V4 chỉ xem theo quyền.
- **Mục đích:** Cấu hình vị trí kho bằng lưới kệ × ô trực quan, tạo hàng loạt bằng wizard có xem trước, dữ liệu cũ vẫn fallback danh sách.
- **Bằng chứng:** `TR-S13-001` 8.0 §18 `R5-F04` (21/21 bước, API bulk Pass); `BUG-770` chọn khu mới sau wizard đã Verified — Done (8.1).
- **Bước chính:**
  1. Mở tab `Không gian & vị trí` của kho: mặc định `?view=grid`, chọn khu `?zone=...`; lưới kệ × ô hiển thị trạng thái ô, chọn ô xem chi tiết, khóa/mở khóa qua drawer khóa bin, đặt mặc định qua confirm summary. ID: `#inventory-location-grid`, `#inventory-location-grid-cell-<row>-<col>[-<level>]`.
     ![Rework 5 — lưới khu/kệ/ô](assets/sprint_13_inventory/r5/r5-14-grid-view-zone.png)
     *Kết quả:* URL giữ `view/zone/gridBin/gridWizard`; F5/Back/Forward giữ trạng thái; `view=list` giữ danh sách phẳng cũ.
  2. Khóa ô: drawer khóa hiện validate lý do inline, sau khi lưu ô đổi trạng thái; “Đặt mặc định” mở confirm summary. ID: `#inventory-location-grid-btn-freeze`, `#inventory-location-grid-confirm-default`.
     ![Rework 5 — khóa ô và validate](assets/sprint_13_inventory/r5/r5-15-grid-freeze-validation.png)
     ![Rework 5 — xác nhận đặt mặc định](assets/sprint_13_inventory/r5/r5-16-grid-default-confirm.png)
     *Kết quả:* thao tác ghi qua API chuẩn, lỗi 1 nơi, không mất trạng thái lọc.
  3. Tạo lưới bằng wizard `?gridWizard=1`: chọn khu hiện có hoặc tạo khu mới, khai báo kệ/ô + token mẫu mã, xem trước (kiểm trùng, giới hạn 100 kệ/2.000 ô), lưu bulk all-or-nothing; sau khi lưu chọn khu mới `zone=<newId>` (đã kiểm 8.1 `BUG-770`).
     ![Rework 5 — wizard lưới xem trước](assets/sprint_13_inventory/r5/r5-17-grid-wizard-preview.png)
     *Kết quả:* 6 ô mới hiện đúng lưới; khu cũ không mất; lỗi field `zone.code`/`zone.name` inline, lỗi khác global ≤5 + more.

### 3B.5. Khoảng cách label–giá trị chi tiết (`AC-S13-005-05`)

- **Vai / quyền:** mọi vai xem chi tiết theo quyền.
- **Mục đích:** Nhãn và giá trị tách rõ ràng (nhãn 11px muted, giá trị 12px ink, gutter 12/16px, cách dòng 6px), rỗng hiển thị `—`, mobile không tràn.
- **Bằng chứng:** `TR-S13-001` 8.0 §18 `R5-F05` (24 bước Pass — 12 drawer desktop + 12 mobile).
- **Bước chính:** mở chi tiết kho/SKU/tồn/thẻ kho/phiếu/kỳ/lô/audit/confirm-summary; kiểm nhãn không dính giá trị, chuỗi dài wrap/tooltip, giá trị rỗng `—`. ID shared `app-detail-list` (`listId`), `app-detail-item` (`valueId`).
  ![Rework 5 — chi tiết tồn kho](assets/sprint_13_inventory/r5/r5-19-detail-stock.png)
  ![Rework 5 — chi tiết thẻ kho](assets/sprint_13_inventory/r5/r5-20-detail-stock-card.png)
  ![Rework 5 — confirm summary](assets/sprint_13_inventory/r5/r5-21-detail-confirm-summary.png)
  *Kết quả:* khoảng cách đồng nhất mọi drawer, mobile không tràn ngang.

### 3B.6. Footer bảng luôn hiển thị, chỉ cuộn dữ liệu (`AC-S13-005-06`)

- **Vai / quyền:** mọi màn danh sách/bảng (inventory + core + 6 module UI khác).
- **Mục đích:** Header và footer (phân trang/tổng) cố định trong khung; chỉ vùng dữ liệu cuộn; footer không bị che kể cả viewport thấp; footer dàn trái–phải; áp dụng cả desktop và mobile.
- **Bằng chứng:** `TR-S13-001` 8.5 §24 + §22.9 F02/F06/F08 — `BUG-781` (footer inventory dồn trái) + `BUG-783` (footer bị cắt viewport thấp 911×433/900×450/860×440/800×420/390×420) **Verified — Done**; 8.1 §19 `R5-F06`/`R5-F07` lịch sử; 0 `console.error` do app; consumer `app-pagination` không hồi quy (F07: 12 Pass, 3 Not Run/Blocked).
- **Bước chính:** mở bảng Tồn kho/Audit/SKU/core sample-records/doc-template/catalog/attendance; cuộn đến hết dòng và đổi trang: footer phân trang luôn trong viewport, header sticky, `overflow=0`; desktop + mobile (390×844/390×420) footer trọn vẹn (mobile wrap 2 dòng như consumer chuẩn); viewport thấp 911×433/900×450/860×440/800×420/840×700 footer vẫn trọn trong `main`; context menu/ẩn cột/đổi thứ tự cột vẫn hoạt động; đổi trang 2 vẫn thấy footer. ID: `#inventory-stock-scroll`, `#inventory-stock-table-footer`, `#inventory-stock-pagination-size`.
  ![Follow-up 2 — footer tồn kho desktop trái–phải](assets/sprint_13_inventory/f2/f2-04-footer-stock-1440x1000.png)
  ![Follow-up 2 — footer tồn kho viewport thấp 911×433](assets/sprint_13_inventory/f2/f2-05-footer-stock-911x433.png)
  ![Follow-up 2 — footer tồn kho mobile 390×844](assets/sprint_13_inventory/f2/f2-06-footer-stock-390x844.png)
  ![Rework 5 — footer audit sau cuộn (lịch sử 8.1)](assets/sprint_13_inventory/r5/r5-28-footer-audit-desktop.png)
  *Kết quả:* footer luôn hiển thị trong khung, trái–phải đúng, không bị che ở viewport thấp; chỉ vùng dữ liệu cuộn; consumer doctpl/catalog/attendance cũng đạt (trừ platform screens Blocked do môi trường).

### 3B.7. Mặc định 100 bản ghi/trang và đồng bộ rule (`AC-S13-005-07`)

- **Mục đích:** Mọi màn danh sách mở mặc định **100 bản ghi/trang**, tùy chọn `[20, 50, 100, 200]`, `size` lưu URL; backend API vẫn mặc định 20/MAX 200 (`size=100` hợp lệ).
- **Bằng chứng:** `TR-S13-001` 8.0 §18 `R5-F07` (11 bước Pass); rule `.agents/rules/ui_ux_standards.md` §7.1 + `AGENTS.md` (Data View & Sticky Scroll Table) — phân biệt rõ với điều 25 cấm fix cứng `size=100` trong service/`pageThrough`.
- **Bước chính:** mở danh sách SKU/Audit/core sample-records: request `size=100`, label `Trang 1/N`, `Tổng: ... bản ghi`; đổi cỡ 20/50/200 lưu URL F5/Back; bấm trang 2 reload đúng. ID: `#inventory-sku-pagination-size`, `#inventory-audit-pagination-size`, `#settings-sample-records-pagination-size`.
  ![Rework 5 — mặc định 100 SKU](assets/sprint_13_inventory/r5/r5-23-default-100-skus.png)
  *Kết quả:* mặc định 100 thật trên mọi bảng; không cắt dữ liệu; tổng và số trang chính xác.

### 3B.8. Hiển thị mã + tên, không chỉ mã (`AC-S13-005-08`)

- **Mục đích:** Mọi nơi tham chiếu kho/SKU/bin/lô hiển thị `mã - tên` (hoặc 2 dòng mã/tên) thay vì chỉ mã/UUID/enum thô; fallback khi tên rỗng; không lặp `code - code`.
- **Bằng chứng:** `TR-S13-001` 8.0 §18 `R5-F08` (16 bước Pass — 16 ảnh desktop + mobile) + backend DTO enrichment `InventoryDtoEnricher` (batch, không N+1).
- **Bước chính:** kiểm bảng tồn, serial, aging, XNT, thẻ kho, phiếu nhập/xuất/chuyển/kiểm kê, lô, bin, picker kho/SKU/lô/bin, recent audit home; tooltip hiển thị đầy đủ `mã - tên`. ID shared `entityLabel`; cột `code_name`.
  ![Rework 5 — mã + tên tồn kho](assets/sprint_13_inventory/r5/r5-22-code-name-stock.png)
  ![Rework 5 — mã + tên mobile](assets/sprint_13_inventory/r5/r5-26-mobile-code-name.png)
  *Kết quả:* người dùng hiểu ngay bản ghi là kho/SKU nào; không còn UUID thô.

### 3B.9. Một lỗi một nơi, form không xô lệch (`AC-S13-005-09`)

- **Mục đích:** Mỗi lỗi chỉ hiển thị 1 nơi (inline dưới trường hoặc global slot), slot lỗi cố định 18px nên form không nhảy; focus trường lỗi đầu; `aria-invalid`/`aria-describedby`; không toast trùng/không ID lỗi trùng.
- **Bằng chứng:** `TR-S13-001` 8.0 §18 `R5-F09` (7 bước Pass); shared `sharp-input/select/textarea/date/month` `reserveErrorSpace=true`.
- **Bước chính:** submit kho/SKU/vị trí thiếu trường hoặc trùng mã (server 400/409): lỗi inline tại trường, đo chiều cao/vị trí trường trước-sau không đổi, không toast lỗi trùng, dữ liệu giữ, focus đúng trường đầu; lỗi không map field hiện global slot cố định. ID: `#inventory-warehouse-drawer-input-code-error`, `#inventory-sku-drawer-input-code-error`, `#inventory-location-drawer-input-code-error`.
  ![Rework 5 — một lỗi một nơi, không xô lệch](assets/sprint_13_inventory/r5/r5-24-validation-single-inline.png)
  *Kết quả:* form ổn định, dễ đọc, không lặp lỗi.

### 3B.10. Phiên đăng nhập không bị thoát sau 15 phút (`AC-S13-005-10`)

- **Mục đích:** Access token vẫn 15 phút nhưng khi hết hạn, client tự refresh single-flight **1 lần** và retry request gốc, không bắt người dùng đăng nhập lại; phiên idle trượt 8 giờ, tối đa tuyệt đối 7 ngày, refresh token xoay vòng; refresh sai/reuse mới về `/login?expired=true` một lần.
- **Bằng chứng:** `TR-S13-001` 8.1 §19 `R5-F10` s1–s5 Pass (plugin inventory + core web 401 → 1 refresh 200 → retry 200 ở lại màn; 2 request đồng thời chỉ 1 refresh; refresh token sai → 401 → xóa 4 key + `/login?expired=true` 1 lần + `AUTH_SESSION_EXPIRED`; API 10/10 checks rotation/sliding/absolute/grace/reuse/logout; backend auth 36 test) — `BUG-772` do Angular 22 FetchBackend `HttpEventType.Sent` làm abort refresh đã Verified — Done; mobile Ionic Not Run do không có server mobile trong cụm 4 container (`npm run mobile:build` EXIT 0).
- **Bước chính:** mở core web/module inventory khi access token hết hạn → 1 `POST /api/v1/auth/refresh` 200, token mới + refresh token xoay vòng được lưu, request 401 cũ được retry 200, giữ màn/dữ liệu; nhiều request đồng thời vẫn chỉ 1 refresh; refresh token sai → xóa storage + `/login?expired=true` một lần + thông báo `AUTH_SESSION_EXPIRED` (mobile đọc `expired=true`).
  ![Rework 5 — tự refresh và retry, ở lại màn](assets/sprint_13_inventory/r5/r5-31-session-refresh-retry.png)
  ![Rework 5 — refresh token sai về login một lần](assets/sprint_13_inventory/r5/r5-32-session-expired-login.png)
  *Kết quả:* không còn bị thoát sau 15 phút; phiên idle trượt 8 giờ, tối đa 7 ngày; cấu hình TTL ở deployment guide §8.2.

### 3B.11. Layout menu 768–1023px & mobile off-canvas (`AC-S13-005-11`, cập nhật follow-up 2)

- **Mục đích:** Ở dải cửa sổ `768–1023px` (ví dụ `840×700` khi dock DevTools/Edge), rail/menu layout tổng **hiện đầy đủ** (không còn ẩn) và dùng được để vào `Quản lý kho` → Danh mục kho/SKU → mở drawer; Role Matrix/settings khác không vỡ/không tràn ngang. Trên mobile `<768px` (`390×844`), sidebar ẩn hoàn toàn mặc định; bấm nút menu mở off-canvas `?settingsNav=1`/`?nav=1`, đóng bằng chọn mục/Esc/overlay, F5/Back/Forward giữ trạng thái, không xung đột nav inventory.
- **Bằng chứng:** `TR-S13-001` 8.5 §24 + §22.9 F01 — `BUG-782` **Verified — Done**: rail 256px + `settings-layout-nav-2` hiện tại 768×700, 840×700, 900×800, 1440×1000; menu `Quản lý kho` → Danh mục kho/SKU → drawer; Role Matrix + `/settings/modules` 840×700 không vỡ; mobile off-canvas giữ nguyên, touch `<40px` = 0, `overflow=0`. Lịch sử 8.1 §19 `R5-F11` (`BUG-767/773/774/775`).
- **Bước chính:**
  1. Mở `/settings/roles` hoặc `/settings/apps/inventory/warehouses` ở `840×700`: rail bên trái hiện đủ menu layout tổng; bấm nhóm `Quản lý kho` → `Danh mục kho`/`SKU` → mở drawer; nút mobile ẩn. ID: `#settings-layout-nav-2`, `#settings-mobile-nav-btn`.
     ![Follow-up 2 — rail/menu layout tổng 840×700](assets/sprint_13_inventory/f2/f2-01-rail-layout-840x700.png)
     ![Follow-up 2 — menu layout tổng → Quản lý kho → drawer 840×700](assets/sprint_13_inventory/f2/f2-02-menu-inventory-drawer-840x700.png)
     ![Follow-up 2 — Role Matrix 840×700 không vỡ](assets/sprint_13_inventory/f2/f2-03-role-matrix-840x700.png)
     *Kết quả:* không còn mất menu layout tổng khi vào plugin; nội dung không tràn ngang.
  2. Trên mobile `390×844`, mở `/settings/roles`: không thấy sidebar, nút `#settings-mobile-nav-btn` `>=40px`; bấm mở panel `#settings-mobile-nav-panel` (`?nav=1`), chọn mục điều hướng đúng và panel tự đóng; trên `/settings/apps/inventory/home`, nút inventory chỉ mở panel inventory (`?nav=1`), nút settings chỉ mở panel settings (`?settingsNav=1`); 0 ID trùng, control `>=40px`.
     ![Rework 5 — mobile settings ẩn sidebar mặc định (lịch sử)](assets/sprint_13_inventory/r5/r5-25-mobile-settings-closed.png)
     ![Rework 5 — plugin route: chỉ settings panel (lịch sử)](assets/sprint_13_inventory/r5/r5-34-mobile-settings-only-plugin-route.png)
     *Kết quả:* nội dung không bị menu đẩy xuống; panel off-canvas gọn, route-driven, không xung đột settings/inventory.

### 3B.12. Cuộn nội dung toàn màn module & core settings (`BUG-787`, follow-up 2)

- **Mục đích:** Mọi màn module (Nhân sự, Office WebApp, Quy trình phê duyệt, Biểu mẫu động, Chấm công, Danh mục, Tài liệu, Thông báo, Cơ cấu tổ chức, Quản lý kho) và core settings phải cuộn được tới nội dung cuối khi vượt viewport; không còn nội dung bị che khuất bởi khung `overflow-hidden` mà không cuộn được.
- **Bằng chứng:** `TR-S13-001` 8.5 §24 + §22.9 F08 — `BUG-787` **Verified — Done**: matrix 28 màn × 5 viewport (`1440×1000`, `1366×768`, `840×700`, `840×560`, `390×844`) = 139 Pass / 0 Fail / 1 N/A (`form` desktop-only); tab/subpage 128 Pass / 0 Fail / 17 Not Run; 0 cắt nội dung/0 vùng cuộn quá nhỏ/0 app `console.error`; 22 ảnh f08 trên bundle cuối.
- **Bước chính:**
  1. Mở `Nhân sự` ở `840×700` hoặc `390×844`: cuộn (wheel/touch) xuống hết danh sách nhân viên — dòng cuối và phân trang hiển thị; trên mobile cuộn chạm tới cuối.
     ![Follow-up 2 — Nhân sự cuộn tới cuối 840×700](assets/sprint_13_inventory/f2/f2-13-employee-scroll-bottom-840x700.png)
     ![Follow-up 2 — Nhân sự mobile cuộn tới cuối](assets/sprint_13_inventory/f2/f2-17-employee-scroll-bottom-390x844.png)
     *Kết quả:* nội dung dưới không còn bị cắt; cuộn bằng chuột/cảm ứng tới được cuối.
  2. Mở `Office WebApp` ở `840×700`: tiêu đề, "Thông tin", "Sẵn sàng" hiển thị đủ, không tràn ngang; ở `840×560` workspace cuộn tới cuối; mobile hiển thị đủ trạng thái.
     ![Follow-up 2 — Office WebApp 840×700 đã sửa](assets/sprint_13_inventory/f2/f2-14-office-fixed-840x700.png)
     ![Follow-up 2 — Office WebApp mobile](assets/sprint_13_inventory/f2/f2-18-office-fixed-390x844.png)
     *Kết quả:* không còn cắt "Thông tin"/"Sẵn sàng"; thanh tiêu đề co giãn theo khung.
  3. Mở `Quy trình phê duyệt`/`Biểu mẫu động` ở `840×560`: bảng và builder cuộn được tới cuối (trước đây vùng bảng chỉ còn 17px/45px); builder ở `840×700` cuộn dọc trong tab.
     ![Follow-up 2 — Workflow bảng cuộn tới cuối 840×560](assets/sprint_13_inventory/f2/f2-15-workflow-table-bottom-840x560.png)
     ![Follow-up 2 — Form bảng cuộn tới cuối 840×560](assets/sprint_13_inventory/f2/f2-16-form-table-bottom-840x560.png)
     *Kết quả:* viewport thấp vẫn thao tác được; không mất header/nội dung.
  4. Kiểm nhanh các module còn lại (Chấm công, Danh mục, Tài liệu, Thông báo, Cơ cấu tổ chức), 14 màn inventory và core settings ở cùng bộ viewport: nội dung vượt khung đều có vùng cuộn; bảng inventory giữ inner scroll + footer, không double scrollbar.
     *Kết quả:* toàn bộ 28 màn đạt; màn Platform chưa kiểm do thiếu credential platform-admin (ghi rõ giới hạn).

## 3C. Follow-up 4 — Giao diện chuẩn hóa toàn màn & toàn form (2026-12-21, `TR-S13-001` 8.9)

Bổ sung theo phản hồi trực tiếp Chủ dự án 2026-12-21: mọi màn dùng **một Screen Header duy nhất** (1 `<h1>`, tối đa 1 subtitle hoặc 1 info tooltip nghiệp vụ), **Information Copy** chỉ giải thích nghiệp vụ (không lộ rule lập trình/kiến trúc/route/UUID), **Filter/Search Toolbar** căn chuẩn chiều cao `32px` desktop / `≥40px` mobile, **Form/Drawer** dùng chung grid/field/toggle/input-group/footer (không cắt field/nút, lỗi không xô lệch). Ảnh dưới là ảnh mới từ bundle cuối (QA 8.8/8.9); toàn bộ danh sách ảnh trong [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) §27–§28.

| Nhóm | Nội dung đã chuẩn hóa | Ảnh minh họa mới |
| :--- | :--- | :--- |
| A — Screen Header (`BUG-790`) | Mỗi màn 1 tiêu đề cấp trang; bỏ subtitle/section-bar/breadcrumb/workspace-label lặp; giữ tab phân tầng + URL/F5/Back | Kho (header + nút Tạo mới), Nhân sự, Quy trình |
| B — Information Copy (`BUG-791`) | Tooltip/info/hint viết lại thuần nghiệp vụ; 0 chuỗi kỹ thuật; parity vi/en 100% | Chính sách kho, Kho (tooltip), Form builder |
| C — Filter/Search Toolbar (`BUG-792/794/802`) | Control/button cùng hàng/cùng chiều cao ±1px; desktop `32px`, mobile `≥40px`; mobile inventory thu gọn filter (`?filters=1`) để bảng còn vùng cuộn | Danh mục kho (filter), Tồn kho mobile 390×844 |
| D — Form/Drawer (`BUG-793/794/796/798/800`) | Form grid/field/toggle/input-group/section/actions dùng chung; nút phụ trước – chính cuối; footer không che field; lỗi 1 nơi không xô lệch; mobile panel trong viewport | Tạo kho (toggle + Tìm vị trí), Chi tiết SKU (Đơn vị quy đổi), Nhân sự, Chấm công, Form builder (3 toggle mới), Document template Studio, Workflow builder, Office settings, Catalog API |
| Đối tượng đặc thù | `BUG-795` Document-template API↔UI snake_case (Kho mẫu hiển thị đủ cột, Studio mở đúng version); `BUG-797` Employee documents API 200; `BUG-801` nút Tạo mới/Xuất/Khóa kỳ header inventory hiển thị theo quyền; `BUG-783` footer bảng trong viewport thấp | Kho mẫu, Chi tiết nhân viên |

![Follow-up 4 — Danh mục kho: 1 h1, nút Tạo mới hiển thị, filter toolbar căn chuẩn — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f01-matrix-ab/1440x1000/02-inventory-warehouses.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f01-matrix-ab/1440x1000/02-inventory-warehouses.png)

*Hình 3C.1 — 1440×1000 — Danh mục kho: 1 `<h1>`, nút Tạo mới/Xuất/Làm mới hiển thị; filter toolbar căn chuẩn (`BUG-790/792/801`).*

![Follow-up 4 — Danh mục kho filter/search toolbar desktop 32px — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f02-filters-c/1440x1000/002-inv-warehouses.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f02-filters-c/1440x1000/002-inv-warehouses.png)

*Hình 3C.2 — 1440×1000 — Filter/search toolbar đồng nhất chiều cao control/button (`BUG-792/794`).*

![Follow-up 4 — Drawer Tạo kho: toggle field chuẩn, input-group Tìm vị trí, footer Đóng trước Lưu sau — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/001-inv-warehouse-create.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/001-inv-warehouse-create.png)

*Hình 3C.3 — 1440×1000 — Drawer Tạo kho: toggle có label row, ô địa điểm + nút Tìm vị trí cùng hàng, footer Đóng trước – Lưu cuối (`BUG-793/794/796`).*

![Follow-up 4 — Drawer Chi tiết SKU: Đơn vị quy đổi cùng hàng — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/003-inv-sku-detail.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/003-inv-sku-detail.png)

*Hình 3C.4 — 1440×1000 — Chi tiết SKU: Mã đơn vị/Hệ số quy đổi/nút Thêm đơn vị cùng hàng, cùng chiều cao (`BUG-793`).*

![Follow-up 4 — Drawer Nhân sự: form grid/field chuẩn + tab có ID ổn định — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/016-employee-create-drawer.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/016-employee-create-drawer.png)

*Hình 3C.5 — 1440×1000 — Form tạo nhân sự dùng shared field/toggle/footer; tab drawer có `employee-drawer-tab-*` (`BUG-793/800`).*

![Follow-up 4 — Drawer Chấm công: form grid + footer actions chuẩn — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/018-attendance-request-drawer.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/018-attendance-request-drawer.png)

*Hình 3C.6 — 1440×1000 — Drawer yêu cầu chấm công: form grid/input-group/footer chuẩn (`BUG-793`).*

![Follow-up 4 — Form builder: 3 toggle Bắt buộc/Ngắt dòng/Ẩn mobile có label row chuẩn — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4e-2026-12-21/f01-form-builder/1440x1000/01-form-builder-default.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4e-2026-12-21/f01-form-builder/1440x1000/01-form-builder-default.png)

*Hình 3C.7 — 1440×1000 — Form builder (bundle 4E/TR 8.9): `form-screen-tgl-1/2/3` có label row 16px, control 32px, topDelta=0 với sibling (`BUG-793`).*

![Follow-up 4 — Document-template Studio: header/filter/form chuẩn, dữ liệu snake_case — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/028-doctpl-studio.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/028-doctpl-studio.png)

*Hình 3C.8 — 1440×1000 — Document-template Studio: mở đúng active version, 0 lỗi 405 (`BUG-795`).*

![Follow-up 4 — Workflow builder: form grid/section/actions chuẩn — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/040-workflow-builder.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/040-workflow-builder.png)

*Hình 3C.9 — 1440×1000 — Workflow builder: control 32px desktop, input-group cùng hàng, footer chuẩn (`BUG-793/794`).*

![Follow-up 4 — Office WebApp: panel cài đặt dùng form/filters chuẩn — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/045-office-settings-panel.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/045-office-settings-panel.png)

*Hình 3C.10 — 1440×1000 — Office WebApp: panel cài đặt dùng shared control; ribbon/canvas đồng nhất 32px/≥40px (`BUG-793`).*

![Follow-up 4 — Catalog API drawer: textarea/pre chuẩn mobile, không tràn — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/049-catalog-api-drawer.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f03-forms-d/1440x1000/049-catalog-api-drawer.png)

*Hình 3C.11 — 1440×1000 — Catalog API drawer: panel mobile `x=8,w=374` trong viewport (`BUG-798`).*

![Follow-up 4 — Mobile 390×844: inventory filter thu gọn, bảng còn vùng cuộn — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f01-matrix-ab/390x844/05-inventory-stock.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f01-matrix-ab/390x844/05-inventory-stock.png)

*Hình 3C.12 — 390×844 — Tồn kho mobile: filter thu gọn mặc định (nút `inventory-stock-filters-toggle` + `?filters=1`), bảng còn vùng cuộn, footer luôn hiển thị (`BUG-802`).*

![Follow-up 4 — Footer bảng viewport thấp 911×433: footer nằm trong main/viewport — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f05-regression/911x433/03-inventory-stock-footer-911x433.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f05-regression/911x433/03-inventory-stock-footer-911x433.png)

*Hình 3C.13 — 911×433 — Tồn kho: footer y=374..420 trong main/viewport, chỉ vùng dữ liệu cuộn (`BUG-783`).*

**Lưu ý sử dụng:** các màn inventory dùng chung mẫu trên; thao tác filter/tab/drawer vẫn giữ URL để F5/Back/Forward không mất trạng thái; `BUG-799` (Medium backlog: search Employee/Workflow/Form và tab Organization/Workflow/Form chưa đồng bộ URL) chưa xử lý trong đợt này và được ghi nhận tại backlog.

## 3D. Follow-up 5 — Context Continuity & Minimal Actions (2026-12-22, `TR-S13-001` 8.11)

Đợt follow-up 5 giải quyết phản hồi trực tiếp của Chủ dự án: *"tối ưu và các thao tác người dùng vận hành để không bị thao tác lặp lại nhiều, ví dụ đang làm cho kho A, nhập kho, xong quay lại lại phải chọn lại kho A à? tương tự thì xử lý hết các thao tác để giúp người dùng tối giản thao tác nhất có thể"* (`FEAT-87`, `CONF-S13-006`, `DES-UI-S13-005`; QA `TR-S13-001` 8.10 Fail → 8.11 Pass phạm vi follow-up 5B).

**Người dùng thấy gì và dùng thế nào:**

- **Nhớ kho đang thao tác (theo tenant + tài khoản, trên trình duyệt hiện tại):** chọn kho A một lần (ví dụ `QA4-W1`) ở Tổng quan/Danh mục kho/Tồn kho/… → mọi màn inventory (14 màn), form Tạo phiếu nhập/xuất/chuyển/kiểm kê, drawer chi tiết, thẻ kho đều tự dùng kho A; F5, Back/Forward, rời module sang Cài đặt/tài khoản rồi vào lại `/apps/inventory` hoặc `/apps/inventory/home`, đóng/mở lại trình duyệt hoặc logout-login cùng tài khoản vẫn giữ kho A — không phải chọn lại.
- **URL luôn thắng bộ nhớ:** link chia sẻ `?warehouse=QA4-W2` mở đúng kho B (không nháy kho A), sau đó bộ nhớ ghi nhận kho B; hydrate bằng replace nên không tạo thêm lịch sử Back.
- **"Tất cả kho" và quên ngữ cảnh:** chọn "Tất cả kho" được lưu tường minh, không tự áp lại kho A; nút quên ngữ cảnh (biểu tượng bên chip "Kho đang thao tác") xóa cả bộ nhớ và `?warehouse` trên URL; màn không lọc theo kho (ví dụ Danh mục kho, Báo cáo) chỉ hiển thị chip ngữ cảnh, không âm thầm lọc dữ liệu.
- **An toàn:** bộ nhớ chỉ lưu mã kho/thiết lập an toàn (không lưu token, mật khẩu, email, số lượng, giá, lý do, serial, lô, từ khóa tìm kiếm); tài khoản khác cùng trình duyệt không thấy ngữ cảnh của nhau; kho bị khóa/thu hồi quyền tự bỏ về "Tất cả kho" không hiện lỗi khó hiểu; nút/ngữ cảnh không hiện với tài khoản không có quyền kho.
- **Mặc định thông minh:** form tạo mới tự điền sẵn kho đang thao tác, loại phiếu, kho đích chuyển, loại kho, chế độ bin, chi nhánh theo kho, đơn vị cơ bản, ngày hôm nay — chỉ ở form tạo mới, không áp vào bộ lọc danh sách/Tổng quan.
- **Tối giản thao tác:** sau khi lưu/ghi sổ có nút "Tạo phiếu mới cùng kho" (form sạch, giữ kho/loại/ngày, giữ nguyên filter/sort/page/cột của danh sách); chi tiết kho có 4 thao tác nhanh Nhập/Xuất/Kiểm kê/Xem tồn (theo quyền); bấm dòng SKU/lô/tồn mở phiếu/thẻ kho đúng SKU+kho; Tổng quan có ô quét mã ưu tiên kho đang thao tác kèm "Tìm trong tất cả kho" (kết quả mỗi kho có `id` riêng).
- **P1-A/P1-B:** Chấm công nhớ tab/kỳ (không áp dụng ở kiosk), Danh mục (catalog) nhớ bộ lọc/status/as_of/quan hệ/view, Kho mẫu (document-template) nhớ status/scope/module, Nhân sự nhớ tab/status/type (không nhớ từ khóa tìm kiếm); Cài đặt › Module nhớ status/nền tảng/số dòng/cột, Bản ghi mẫu nhớ số dòng/trang, Báo cáo XNT nhớ kỳ `from`/`to` — tất cả đồng bộ URL (replace) và an toàn theo quyền.

![Follow-up 5 — Tổng quan inventory: chip kho A và form tạo phiếu sẵn kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/01-home-context-A-selected.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/01-home-context-A-selected.png)

*Hình 3D.1 — 1440×1000 — Tổng quan: chip "Kho đang thao tác" kho A (`QA4-W1`) và nút quên ngữ cảnh.*

![Follow-up 5 — Form Tạo phiếu nhập prefill kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/02-receipt-ready-to-receive-context-A.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/02-receipt-ready-to-receive-context-A.png)

*Hình 3D.2 — 1440×1000 — Phiếu nhập tạo mới đã prefill đúng kho A, không phải chọn lại.*

![Follow-up 5 — Tồn kho giữ kho A và URL hydrate — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/03-stock-context-A-hydrated.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/03-stock-context-A-hydrated.png)

*Hình 3D.3 — 1440×1000 — Tồn kho: URL `?warehouse=QA4-W1` được hydrate bằng replace, chip kho A.*

![Follow-up 5 — Rời module sang Cài đặt rồi quay lại vẫn kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/06-return-from-settings-home-A.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/06-return-from-settings-home-A.png)

*Hình 3D.4 — 1440×1000 — Rời module sang `/account`, mở lại `/apps/inventory` vẫn giữ kho A (replace, 1 request).*

![Follow-up 5 — Đóng/mở lại trình duyệt vẫn kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/07-reopened-browser-receipts-A.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1440x1000/07-reopened-browser-receipts-A.png)

*Hình 3D.5 — 1440×1000 — Mở lại trình duyệt cùng profile: danh sách Phiếu nhập vẫn giữ kho A.*

![Follow-up 5 — Logout/login qua UI thật vẫn giữ kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1366x768/08-after-ui-relogin-receipts-A-1366x768.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f01-context-continuity/1366x768/08-after-ui-relogin-receipts-A-1366x768.png)

*Hình 3D.6 — 1366×768 — Đăng xuất rồi đăng nhập lại cùng tài khoản: bộ nhớ theo tenant+user vẫn khôi phục kho A.*

![Follow-up 5 — Deep link kho B thắng bộ nhớ kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f02-url-first-history/1366x768/01-deeplink-B-wins-over-memory-A-1366x768.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f02-url-first-history/1366x768/01-deeplink-B-wins-over-memory-A-1366x768.png)

*Hình 3D.7 — 1366×768 — Mở link `?warehouse=QA4-W2` khi đang nhớ A: URL thắng, hiển thị B, không nháy A.*

![Follow-up 5 — Kho bị giới hạn chi nhánh: tự về Tất cả kho, không lỗi — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f03-security-storage/1440x1000/02-branch-forbidden-memory-fallback-ALL.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f03-security-storage/1440x1000/02-branch-forbidden-memory-fallback-ALL.png)

*Hình 3D.8 — 1440×1000 — Bộ nhớ trỏ kho bị thu hồi quyền: 1 lần retry rồi tự chuyển "Tất cả kho", không hiện banner lỗi, không gửi thêm request tới kho cấm.*

![Follow-up 5 — Smart defaults: form tạo kho prefill chi nhánh — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f04-smart-defaults/1440x1000/02-warehouse-create-prefilled-branch.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f04-smart-defaults/1440x1000/02-warehouse-create-prefilled-branch.png)

*Hình 3D.9 — 1440×1000 — Form tạo kho mới: mặc định an toàn prefill chi nhánh/loại kho theo thiết lập.*

![Follow-up 5 — Sau ghi sổ: nút Tạo phiếu mới cùng kho — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-continue-quick/1440x1000/01-receipt-posted-create-next-visible.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-continue-quick/1440x1000/01-receipt-posted-create-next-visible.png)

*Hình 3D.10 — 1440×1000 — Phiếu nhập sau khi ghi sổ (`POSTED`): nút "Tạo phiếu mới cùng kho".*

![Follow-up 5 — Tạo phiếu mới cùng kho: form sạch prefill kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-continue-quick/1440x1000/02-create-next-clean-prefill-A.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-continue-quick/1440x1000/02-create-next-clean-prefill-A.png)

*Hình 3D.11 — 1440×1000 — "Tạo phiếu mới cùng kho": form sạch, kho/loại/ngày mặc định đúng kho A.*

![Follow-up 5 — Thao tác nhanh tại chi tiết kho — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-continue-quick/1440x1000/04-quick-receipt-from-warehouse-detail.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-continue-quick/1440x1000/04-quick-receipt-from-warehouse-detail.png)

*Hình 3D.12 — 1440×1000 — Chi tiết kho: 4 thao tác nhanh Nhập/Xuất/Kiểm kê/Xem tồn theo quyền.*

![Follow-up 5 — Tìm trong tất cả kho từ Tổng quan — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f06-home-scan/1440x1000/02-scan-search-all-warehouses-result.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f06-home-scan/1440x1000/02-scan-search-all-warehouses-result.png)

*Hình 3D.13 — 1440×1000 — Quét mã ở Tổng quan: ưu tiên kho đang thao tác, có nút "Tìm trong tất cả kho".*

![Follow-up 5 — Kết quả quét ALL có id duy nhất theo kho — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f04-bug805-scan-all/1440x1000/01-scan-all-6-unique-result-ids.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f04-bug805-scan-all/1440x1000/01-scan-all-6-unique-result-ids.png)

*Hình 3D.14 — 1440×1000 — 6 kết quả cùng mã ô kệ ở 6 kho: mỗi dòng có `id` riêng theo kho (`BUG-805`).*

![Follow-up 5 — Chấm công route gốc hydrate tab đã nhớ — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-bug807-attendance-root/1366x768/01-attendance-root-hydrates-requests-tab-1366x768.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f05-bug807-attendance-root/1366x768/01-attendance-root-hydrates-requests-tab-1366x768.png)

*Hình 3D.15 — 1366×768 — Chấm công: mở route gốc tự áp tab "Đơn từ" đã nhớ bằng replace (`BUG-807`).*

![Follow-up 5 — Nhân sự: bộ lọc tab/status/type hydrate từ URL/bộ nhớ — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f07-p1-quickwins/1366x768/06-employee-list-filters-hydrated-1366x768.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f07-p1-quickwins/1366x768/06-employee-list-filters-hydrated-1366x768.png)

*Hình 3D.16 — 1366×768 — Nhân sự: tab/status/type đồng bộ URL và bộ nhớ, không nhớ từ khóa tìm kiếm.*

![Follow-up 5 — Mobile 390×844: Tổng quan giữ chip kho A — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f08-mobile/390x844/02-mobile-home-context-A.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f08-mobile/390x844/02-mobile-home-context-A.png)

*Hình 3D.17 — 390×844 — Mobile: Tổng quan giữ chip kho A, không tràn ngang, menu off-canvas.*

![Follow-up 5 — Regression: footer bảng inventory vẫn hiển thị đủ — ../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f09-regression/1440x1000/01-inventory-receipts-footer-state.png](../sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/f09-regression/1440x1000/01-inventory-receipts-footer-state.png)

*Hình 3D.18 — 1440×1000 — Hồi quy: danh sách Phiếu nhập giữ footer phân trang/trạng thái đầy đủ sau follow-up 5.*

**Kết quả đo (QA TR 8.11 §30):** lần chọn kho lặp lại giảm **8 → 0 (-100%)**, tổng số lần chọn kho cho kịch bản chính giảm **9 → 1 (-88.9%)** (mục tiêu ≥80%); `S-F87-11` 3→1, `S-F87-12` 9→3; P0 chính 32/32, regression 25/25, mobile 13/13; backend catalog 4/4 test PostgreSQL/Redis thật.

**Lưu ý & giới hạn (ghi nhận trung thực):**

- **`BUG-809` (Medium — backlog, chưa sửa trong đợt này):** mở trực tiếp đường dẫn gốc `/settings/apps/inventory` (hoặc có `/`) khi đã có bộ nhớ kho sẽ vẫn áp dụng đúng kho A và hiển thị đúng URL `.../home?warehouse=A`, nhưng có thêm 1 bước lịch sử (Back có thể dừng ở home) và tải Tổng quan 2 lần. **Cách dùng tránh:** vào qua `/apps/inventory`, `/apps/inventory/home` hoặc menu ứng dụng — các đường này hoạt động đúng (replace, 1 lần tải, Back đúng). Owner `sdlc-developer`, đích follow-up 6/backlog.
- **Chưa kiểm chứng (Not Run):** đăng nhập với tenant thứ hai thật trên cùng trình duyệt (đã kiểm bằng khóa giả lập + cross-user thật); kỳ Chấm công `mpy/mpm` (tài khoản admin không có bản ghi, V1–V4 không quyền); Danh mục scope `system` (yêu cầu quyền nền tảng `PLATFORM_ACCESS_DENIED`); tổ chức/form/workflow nhớ bộ lọc URL (P2), thông báo trong ứng dụng, office-webapp, khóa localStorage cũ, recent/presets, mobile Ionic native, đồng bộ tùy chọn phía server (P2); nền tảng `/platform/*` và kiosk runtime.
- **Quyền:** không có thay đổi phân quyền/RLS/API nghiệp vụ mới; bộ nhớ chỉ là lớp gợi ý phía trình duyệt, mọi kiểm tra quyền vẫn do máy chủ quyết định.

## 4. Hướng dẫn Dual-Mode (Mobile 390×844)

Ảnh mobile thật từ `retest2/mobile/` (Playwright device emulation `390×844`), mỗi ảnh là một màn/thao tác trong luồng tương ứng; không có ảnh chức năng rời rạc.

1. **V1 mở bảng điều phối việc cần làm trên mobile.**
   ![Mobile — V1 task inbox](assets/sprint_13_inventory/r4/annot-mob-01-v1-task-inbox-mobile.png)
   *Kết quả:* thẻ việc hiện một cột, không tràn ngang, `overflow=0`, vùng bấm >=40px. ID: `#inventory-home`.
2. **V2 mở bảng điều phối trên mobile.**
   ![Mobile — V2 task inbox](assets/sprint_13_inventory/r4/annot-mob-02-v2-task-inbox-mobile.png)
   *Kết quả:* thao tác nhanh theo quyền V2 hiện đủ, không cắt chữ. ID: `#inventory-home-section-quick`.
3. **V4 dùng thao tác nhanh Nhập kho từ bảng điều phối.**
   ![Mobile — thao tác nhanh](assets/sprint_13_inventory/r4/annot-mob-03-thao-tac-nhanh-mobile.png)
   *Kết quả:* drawer tạo phiếu mở toàn màn trên mobile, nút đóng >=40px. ID: `#inventory-create-drawer-panel`.
4. **Mở menu điều hướng trên mobile và chọn màn cần làm.**
   ![Mobile — menu điều hướng](assets/sprint_13_inventory/r4/annot-mob-04-menu-dieu-huong-mobile.png)
   *Kết quả:* menu cuộn tới cuối không cắt chữ; tab được phép theo quyền; đóng menu giữ route. ID: `#inventory-navbar-btn-mobile-menu`.
5. **V2 mở drawer tạo kho toàn màn và kiểm lỗi focus.**
   ![Mobile — drawer tạo kho](assets/sprint_13_inventory/r4/annot-mob-05-drawer-tao-kho-toan-man-mobile.png)
   *Kết quả:* panel toàn màn `390×844`, focus đúng trường lỗi đầu, nút đóng >=40px, 0 overflow. ID: `#inventory-warehouse-drawer-input-code`.
6. **Mở báo cáo Aging trên mobile.**
   ![Mobile — báo cáo Aging](assets/sprint_13_inventory/r4/annot-mob-06-bao-cao-aging-mobile.png)
   *Kết quả:* bảng cuộn ngang trong khung, mọi dòng có ID duy nhất, header/footer cố định. ID: `#inventory-report-list-table`.
7. **Mở phiên kiểm kê đếm mù trên mobile.**
   ![Mobile — kiểm kê đếm mù](assets/sprint_13_inventory/r4/annot-mob-07-kiem-ke-dem-mu-mobile.png)
   *Kết quả:* form đếm gọn, input >=40px, lưu số đếm hoạt động. ID: `#inventory-stocktake-count-form`.
8. **Mở luồng nhặt hàng xuất kho bước 1 trên mobile.**
   ![Mobile — xuất kho nhặt hàng](assets/sprint_13_inventory/r4/annot-mob-08-xuat-kho-nhat-hang-mobile.png)
   *Kết quả:* stepper và dòng gợi ý đọc được, nút thao tác >=40px. ID: `#inventory-issue-stepper`.
9. **Kiểm lỗi nhập hàng trống trên mobile.**
   ![Mobile — lỗi inline nhập hàng](assets/sprint_13_inventory/r4/annot-mob-09-loi-inline-mobile.png)
   *Kết quả:* lỗi inline hiện cạnh trường, dữ liệu giữ, 0 request, 0 overflow. ID: `#inventory-receipt-confirm-error`.
10. **Cuộn ngang bảng SKU trên mobile.**
    ![Mobile — bảng SKU cuộn ngang](assets/sprint_13_inventory/r4/annot-mob-10-bang-cuon-ngang-mobile.png)
    *Kết quả:* bảng cuộn ngang trong khung, header/footer cố định, touch target >=40px. ID: `#inventory-sku-list-table`.
11. **Xem toast thành công ở đầu màn mobile.**
    ![Mobile — toast đầu màn](assets/sprint_13_inventory/r4/annot-mob-11-toast-dau-man-mobile.png)
    *Kết quả:* toast top, tự ẩn, không che nút thao tác chính; 0 console.error. ID: `#inventory-toast-success`.

### 4.1. Bổ sung Rework 5 trên mobile (390×844)

1. **V4 mở home mobile:** khối nút hành động lớn `#inventory-home-v4-actions` lên đầu, nút `>=48px` (đã kiểm 8.1, `BUG-768` Verified — Done), “Việc của tôi” tiếp sau; `overflow=0`.
   ![Rework 5 mobile — V4 home](assets/sprint_13_inventory/r5/r5-08-home-v4-mobile.png)
   *Kết quả:* nhân viên vận hành bấm nhanh Nhập/Xuất/Chuyển/Kiểm kê trên điện thoại, chữ rõ, không tràn.
2. **Tạo kho có bản đồ thật trên mobile:** mở drawer tạo kho (V2), bản đồ Leaflet tải tile Esri ArcGIS + attribution text (không link OSM), click/kéo ghim hoặc nhập tay tọa độ/địa chỉ, cuộn dọc trong drawer, `overflow=0`, touch `>=40px`; khi chặn tile có banner offline + nhập tay.
   ![Follow-up 2 mobile — bản đồ tile thật đã lưu](assets/sprint_13_inventory/f2/f2-10-map-mobile-390x844.png)
   *Kết quả:* lưu được vị trí trực tiếp trong app trên mobile; không tràn ngang; không cần mở OpenStreetMap.
3. **Lưới khu/kệ/ô mobile:** chuyển `?view=grid`, chọn ô, mở wizard tạo lưới; lưới cuộn trong khung, không tràn ngang.
   ![Rework 5 mobile — lưới vị trí](assets/sprint_13_inventory/r5/r5-18-grid-mobile.png)
   *Kết quả:* thao tác lưới đầy đủ trên mobile, URL giữ `view/zone/gridBin/gridWizard`.
4. **Bảng mã + tên trên mobile:** cột hiển thị mã và tên, cuộn ngang trong khung, footer phân trang luôn thấy (đã kiểm 8.1, `BUG-771` Verified — Done).
   ![Rework 5 mobile — mã + tên](assets/sprint_13_inventory/r5/r5-26-mobile-code-name.png)
   *Kết quả:* đọc được tên kho/SKU ngay trên mobile, không cắt chữ.
5. **Cuộn màn module trên mobile (follow-up 2):** mở `Nhân sự` ở `390×844`, cuộn chạm tới dòng cuối bảng nhân viên; mở `Office WebApp` kiểm trạng thái hiển thị đủ; các màn Chấm công/Danh mục/Tài liệu/Thông báo/Cơ cấu tổ chức cuộn được khi nội dung vượt khung.
   ![Follow-up 2 mobile — Nhân sự cuộn tới cuối](assets/sprint_13_inventory/f2/f2-17-employee-scroll-bottom-390x844.png)
   ![Follow-up 2 mobile — Office WebApp hiển thị đủ](assets/sprint_13_inventory/f2/f2-18-office-fixed-390x844.png)
   *Kết quả:* không còn màn nội dung bị che khuất không cuộn được; `overflow=0`, touch `>=40px`.

## 4A. Đối chiếu v1.2 → v2.0 (không dùng làm luồng hướng dẫn)

| Thay đổi Rework 4 | Ảnh bản cũ (v1.2, giữ tham chiếu) | Ảnh bản mới (v2.0) |
| :--- | :--- | :--- |
| Từ 3 role cũ sang 4 vai nhân sự + vai phủ định, bảng điều phối theo quyền | [Ảnh v1.2 — danh mục kho](assets/sprint_13_inventory/v2/annot-FL-01-AC-03-s01-mo-danh-muc-kho-admin-desktop-1440x1000-20261216T115209.png) | [Ảnh v2.0 — kho & vị trí](assets/sprint_13_inventory/r4/annot-v2-fl03-step05-kho-moi-chua-co-o-desktop.png) |
| Form kiểm lỗi inline + focus trường lỗi đầu | [Ảnh v1.2 — danh mục SKU](assets/sprint_13_inventory/v2/annot-FL-01-AC-03-s04-danh-muc-sku-admin-desktop-1440x1000-20261216T115215.png) | [Ảnh v2.0 — focus lỗi đầu](assets/sprint_13_inventory/r4/annot-v2-fl03-step02-focus-truong-loi-dau-desktop.png) |
| Aging nhiều kho cùng SKU/lô/bucket: ID duy nhất | [Ảnh v1.2 — Aging](assets/sprint_13_inventory/v2/annot-FL-09-AC-18-aging-size200-desktop-1440x1000-20261216T122938.png) | [Ảnh v2.0 — Aging lọc bucket](assets/sprint_13_inventory/r4/annot-v2-fl05-step08-aging-loc-bucket-id-duy-nhat-desktop.png) |
| Mobile drawer toàn màn + touch target >=40px | [Ảnh v1.2 — mobile kiểm kê](assets/sprint_13_inventory/v2/annot-FL-06-AC-11-s01-danh-sach-kiem-ke-staff-mobile-390x844-20261216T115317.png) | [Ảnh v2.0 — drawer kho mobile](assets/sprint_13_inventory/r4/annot-mob-05-drawer-tao-kho-toan-man-mobile.png) |

Bản cũ (ảnh minh họa UI trước Rework 4) nằm tại `assets/sprint_13_inventory/v2/`; không xóa, không dùng làm hướng dẫn thao tác.

## 5. Giới hạn hiện tại

| Hạng mục | Trạng thái | Ghi chú / đích |
| :--- | :--- | :--- |
| AC P1 `AC-S13-004-15, 21, 22, 23` (reservation UI, notification/KPI, workflow mở rộng, data quality/XLSX/camera/Ionic/offline) | **Not Run khung** | Theo `CONF-S13-004` §4.3; không tính Pass P0 |
| 413 `INV_EXPORT_TOO_LARGE` qua UI | Not Run dạng bước | Backend test thật assert 413 trên PostgreSQL/Redis; QA không seed 20.000 dòng |
| Aging API thiếu `warehouse_id`/`warehouse_code` | Giới hạn đã biết | Các dòng trùng nội dung hoàn toàn phân biệt bằng hậu tố xác định (`-2`, `-3`…) trên trang; đề xuất Architect bổ sung trường kho vòng sau |
| Kỳ `period_month` hiển thị `YYYY-MM-01`; thiếu `unlock_approver_name` | Giới hạn UX/P1 | Fallback không hiện UUID thô; dependency P1/TASK-685 |
| Nút `Xuất CSV` vẫn bật khi khoảng ngày sai | Ghi chú UX | Đã có lỗi inline + API 400 `INV_DATE_RANGE_INVALID`; cải thiện disable nút vòng sau |
| Mobile là emulation web `390×844` trong module shell | Phạm vi kiểm thử | Không phải bản Ionic native riêng; bảng rộng cuộn ngang trong khung |
| `TASK-666` (môi trường Chủ dự án), `BUG-377` (font nút Core 16px), `TASK-685`/`TASK-683` (Core/catalog/IAM) | Ngoài scope Rework 4 | Giữ trạng thái lịch sử; owner Core/shared |
| Follow-up 2 — Bản đồ Esri ArcGIS + Photon | **Verified (TR 8.5 §24/§22.9 F03)** | Default chuyển sang Esri ArcGIS World Street Map + Photon do OSM/Nominatim không resolve; tile thật + Photon search + lưu/F5 + V1 read-only + offline fallback đã kiểm; provider công khai không SLA, cần Internet, override qua `INVENTORY_MAP_*` (deployment guide §8.2); chưa kiểm riêng kịch bản chặn Photon |
| Rework 5 — Platform mobile `/platform/*` | Blocked | Không có credential platform admin trong QA local; dùng chung cơ chế `platform-mobile-nav-btn`/`?nav=1` với settings (kiểm lại khi có tài khoản platform) |
| Rework 5 — Mobile Ionic app | Not Run | Cụm 4 container SME không phục vụ mobile app; đã build `npm run mobile:build` EXIT 0 và sửa refresh/login expired; kiểm device thật khi có môi trường |
| Rework 5 — Hồi quy chứng từ P0 UI đầy đủ | Not Run (một phần) | QA 8.1: luồng tạo→post đầy đủ trên UI Not Run; đã bù bằng luồng đại diện đọc V4 4/4 Pass + backend voucher tests 49 + API 47/47; full UI Pass ở TR 7.1 |
| Rework 5 — `BUG-767..779` | **Verified — Done (8.1)** | QA 8.0 verdict Fail (5 High/8 Medium) → FIX1 sửa 2 gói → QA retest `TR-S13-001` 8.1 §19: 13/13 Verified — Done, 0 Critical/High/Medium mở, 12/12 AC-S13-005 Pass; `BUG-776/777/778/779` pre-existing cũng được sửa để đạt `0 console.error`/stable ID/touch |
| Follow-up 2 — `BUG-781..787` | **Verified — Done (TR 8.5 §24/§22.9)** | `BUG-781` footer trái–phải, `BUG-782` rail/menu 768–1023px, `BUG-783` footer viewport thấp, `BUG-784` map Esri/Photon + bỏ link OSM, `BUG-785` zero-reload drawer/tab, `BUG-786` context menu nút `...`, `BUG-787` scroll toàn màn module/core settings; 179 ảnh `followup2-2026-12-21/` (157 ảnh 8.4 + 22 ảnh f08 bundle cuối, cross-dir md5 0); 0 Critical/High mở trong phạm vi |
| Follow-up 2 — OBS-8/`BUG-788` (`inventory-policy` wheel scroll chaining) | **Medium — To Do backlog** | `overscroll-behavior: contain` có sẵn từ HEAD trên `.inventory-table-scroll` khiến wheel/touch đặt trên bảng kho không chuyền cuộn ra trang policy; nội dung vẫn tới cuối bằng scrollbar/gutter 8px/keyboard `End`; không cắt nội dung, ngoài 6 file sửa `BUG-787`; owner `sdlc-developer`, đích backlog follow-up kế tiếp — [BUG-788](../sprints/sprint_13_plugin_inventory/07_items/BUG-788_inventory_policy_wheel_scroll_chaining.md) |
| Follow-up 3 — Static cache & cập nhật bản mới (`BUG-789`) | **Verified — Done (TR 8.6 §25)** | Sau deploy, nếu trình duyệt đang mở từ bản cũ vẫn thấy giao diện cũ, cần **hard-refresh 1 lần (Ctrl+Shift+R / Empty Cache and Hard Reload hoặc cửa sổ ẩn danh)** để lấy `index.html` + CSS module mới; các deploy sau tự cập nhật (index `no-cache`, asset root có hash `immutable`, `/modules/**` `no-cache`, URL CSS module có `?v=<build token>`); 13 ảnh mới `evidence/followup3-2026-12-21/`; OBS-9 backend public form bootstrap hardcode styles không query (client cũ cần hard-refresh 1 lần như trên) |
| Follow-up 2 — Platform screens & `form` mobile | **Not Run / Not Applicable** | Platform screens không kiểm do không có credential platform-admin local; `/settings/apps/form` tại `390×844` trả forbidden theo manifest desktop-only (N/A); quan sát 404 `GET /api/v1/employee/me` (admin, pre-existing, backend ngoài phạm vi) |
| Rework 5 — Platform screens (tenant-list/platform-module-admin…) | **Blocked** | QA 8.1: không có credential platform admin; dùng chung cơ chế layout với settings đã kiểm; kiểm lại khi có tài khoản platform |
| Reviewer độc lập / nghiệm thu khách hàng | **Pending** | PM không tự ký; guide Self-reviewed; gate `REV-S13-005` (Rework 4) + `REV-S13-006` (Rework 5) Owner-directed; khách hàng/reviewer độc lập Pending |

## 6. Tra cứu ID phần tử

ID lấy từ source `plugins/inventory/web/src/app/` (không bịa): shell `#inventory-shell`; nav tab `#inventory-navbar-tab-<screenKey>` (ví dụ `warehouses`, `skus`, `lots`, `receipts`, `issues`, `transfers`, `stocktakes`, `reports`, `stock-card`, `period-locks`, `policy`, `audit`); mobile menu `#inventory-navbar-btn-mobile-menu`; bảng `<module>-<prefix>-list-table` (`#inventory-warehouse-list-table`, `#inventory-sku-list-table`, `#inventory-stock-list-table`, `#inventory-report-list-table`, `#inventory-audit-list-table`); form/drawer `<module>-<domain>-drawer-panel` (ví dụ `#inventory-warehouse-drawer-panel`, `#inventory-sku-drawer-panel`, `#inventory-issue-drawer-panel`, `#inventory-receipt-drawer-panel`, `#inventory-transfer-drawer-panel`, `#inventory-stocktake-drawer-panel`, `#inventory-period-drawer-panel`); nút `#inventory-<domain>-btn-<action>`; toast `#inventory-toast-{success|error|warning}`; home `#inventory-home` cùng `#inventory-home-section-*`/`#inventory-home-quick-*`. Màn quản trị module dùng prefix `platform-modules-*`/`platform-tenant-modules-*`. Chuẩn đặt tên tại [UI/UX Mục 8](../../.agents/rules/ui_ux_standards.md). **Bổ sung Rework 5:** nav nhóm `#inventory-nav-group-btn-<group>` + `#inventory-navbar-mobile-panel`/`#inventory-navbar-mobile-group-toggle-<group>`; home `#inventory-home-v4-actions`/`#inventory-home-v4-hint`/`#inventory-home-quick-*`/`#inventory-home-v1-health-title`; tab 2 tầng `#inventory-warehouse-tabs-group-<general|space>`/`#inventory-warehouse-tab-<info|locations>`, `#inventory-audit-tabs-group-<history|detail>`/`#inventory-audit-tab-<timeline|approval|diff|lineage>`; bản đồ `#inventory-warehouse-map`, `#inventory-warehouse-drawer-input-latitude|-longitude|-address`, `#inventory-warehouse-drawer-btn-search-location|-btn-clear-location`; lưới `#inventory-location-grid`, `#inventory-location-grid-cell-<row>-<col>[-<level>]`, `#inventory-location-grid-btn-freeze`, `#inventory-location-grid-confirm-default`, `#inventory-location-grid-wizard-*`; bảng `#inventory-<screen>-table-footer`/`-scroll`/`-pagination-size`; mobile layout `#settings-mobile-nav-btn`/`#settings-mobile-nav-panel`/`#platform-mobile-nav-btn`/`#platform-mobile-nav-panel`. **Bổ sung follow-up 2:** bản đồ `#inventory-warehouse-map-pick-hint` (hint chọn trực tiếp) và `#inventory-warehouse-map-readonly-hint` (V1 read-only); context menu `#inventory-context-menu` + item `#inventory-warehouse-context-menu-view-detail/-edit/-toggle-status/-filter-value/-audit/-columns`, nút dòng `#inventory-warehouse-row-menu-<id>`/`#inventory-sku-row-menu-<id>`; module host `#module-screen-root`, `#module-screen-host-mount` (vùng cuộn màn module); settings rail `#settings-layout-nav-2`.

## 7. Checklist tự kiểm tra

| # | Tiêu chí | Đạt | Chưa |
| :-- | :--- | :---: | :---: |
| 1 | Mỗi luồng có tên nghiệp vụ, vai người thực hiện, mục đích, điều kiện trước | [x] | [ ] |
| 2 | Mỗi bước có đúng một câu mô tả (động từ + đối tượng + nơi thao tác) | [x] | [ ] |
| 3 | Mỗi bước có ảnh màn hình thật, không bước chỉ có chữ | [x] | [ ] |
| 4 | Ảnh có khung đỏ đậm đúng vùng thao tác (81 ảnh `r4/`), không frame trống | [x] | [ ] |
| 5 | Ảnh đủ phân giải, caption ghi luồng/bước/mode | [x] | [ ] |
| 6 | Ảnh là luồng end-to-end từ `TR-S13-001` 7.0 (`retest2/`), không chức năng rời rạc | [x] | [ ] |
| 7 | Nhãn khớp i18n vi/en, không raw key, không emoji | [x] | [ ] |
| 8 | Có mục Dual-Mode desktop/mobile (11 ảnh mobile thật) | [x] | [ ] |
| 9 | ID phần tử ghi đúng source (`#id` ổn định), không bịa | [x] | [ ] |
| 10 | Không wall-of-text, không lặp TR, có mục giới hạn/Not Run | [x] | [ ] |
| 11 | Link ảnh tồn tại; `check-docs.mjs` 0 lỗi | [x] | [ ] |
| 12 | Mỗi luồng có vai người thực hiện; có ảnh thật cho cả 4 vai V1–V4 + NEG, không một admin chung cho mọi luồng | [x] | [ ] |
| 13 | Luồng nhập/xuất/chuyển/kiểm kê thấy mã - tên kho (không UUID), đúng nguồn/đích | [x] | [ ] |
| 14 | 0 UUID thô trong văn bản/ảnh; ngày giờ `dd/MM/yyyy HH:mm` (ghi chú `period_month` date-only tại §5) | [x] | [ ] |
| 15 | Có stepper đánh số, bước hiện tại rõ, đồng bộ URL khi có | [x] | [ ] |
| 16 | Thông báo không nằm dưới chân bảng/không chắn footer; có phân loại + tự ẩn | [x] | [ ] |
| 17 | Chọn hàng qua picker danh mục, không nhập tay mã tự do | [x] | [ ] |
| 18 | Có ảnh before/after cùng viewport cho cải tiến giao diện (§4A) | [x] | [ ] |
| 19 | Đối soát `TR-S13-001` 7.0 (Rework 4: 20/20 AC P0) + 8.1 §19 (Rework 5: 12/12 AC-S13-005 Pass, 13/13 bug Verified, 0 Critical/High/Medium mở, 2 Blocked/2 Not Run ghi rõ) | [x] | [ ] |
| 20 | Gate Owner-directed ghi nguồn; khách hàng/reviewer độc lập Pending; không tự ký thay | [x] | [ ] |
| 21 | Rework 5: đủ 10 yêu cầu người dùng → §3B (nav, home vai, bản đồ, lưới, spacing, footer, 100, mã+tên, lỗi 1 nơi, phiên, mobile off-canvas) | [x] | [ ] |
| 22 | Rework 5: ảnh thật từ `TR-S13-001` 8.0 §18 + 8.1 §19, copy 35 ảnh `r5/` (gồm 9 ảnh cuối footer/phiên/off-canvas), link tồn tại, không ảnh lỗi gây hiểu nhầm | [x] | [ ] |
| 23 | Rework 5: rule mặc định 100/footer/lỗi form/detail/mã+tên đã đồng bộ `ui_ux_standards.md` + `AGENTS.md` (phân biệt điều 25) | [x] | [ ] |
| 24 | Rework 5: ghi rõ giới hạn (OSM online Not Run, platform screens/mobile Blocked, mobile Ionic Not Run, hồi quy chứng từ UI Not Run) và kết quả FIX1/retest TR 8.1 | [x] | [ ] |
| 25 | Rework 5: ID mới ghi đúng source (map/grid/tab/footer/mobile nav), không bịa | [x] | [ ] |
| 26 | Follow-up 2: đối soát `TR-S13-001` 8.5 §24/§22.9 — 7/7 bug `BUG-781..787` Verified — Done, 179 ảnh mới (`followup2-2026-12-21/`), 18 ảnh copy `assets/sprint_13_inventory/f2/`, 0 Critical/High mở | [x] | [ ] |
| 27 | Follow-up 2: map Esri ArcGIS + Photon chọn trực tiếp, bỏ link OSM, read-only hint V1, offline fallback; không gửi token ra geocoder | [x] | [ ] |
| 28 | Follow-up 2: footer trái–phải + viewport thấp; rail/menu 768–1023px; zero-reload drawer/tab; context menu `...`; scroll toàn màn module/core settings (139 Pass/0 Fail/1 N/A) | [x] | [ ] |
| 29 | Follow-up 2: ghi rõ giới hạn (Platform not run, form mobile N/A, OBS-8/BUG-788 backlog Medium, employee/me 404 observed) và link ảnh tồn tại; `check-docs` 0 lỗi | [x] | [ ] |
| 26 | Rework 5: không chứa secret/token/password; dùng tài khoản mẫu không kèm mật khẩu | [x] | [ ] |
