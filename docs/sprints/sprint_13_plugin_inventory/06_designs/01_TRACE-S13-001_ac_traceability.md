# [TRACE-S13-001] Ma Trận Truy Vết 23 AC → Thiết Kế → Item → Kiểm Chứng (Sprint 13)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TRACE-S13-001 / Truy vết (Bước 06) / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | Draft — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) **v1.0 APPROVED** (`AC-01`..`AC-23`, `Q1`–`Q13`) · [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md) 0.6 · [SOL-S13-001](../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [DES-ARCH-S13-001](./architecture/01_DES-ARCH-S13-001_inventory_architecture.md) 0.1 · [DES-DB-S13-001](./db/01_DES-DB-S13-001_inventory_schema.md) 0.1 · [DES-API-S13-001](./api/01_DES-API-S13-001_inventory_api.md) 0.1 · [DES-UI-S13-001](./ui/01_DES-UI-S13-001_inventory_ui.md) 0.1 |
| Đọc trước / đọc tiếp | SOL-S13-001 0.1 + 3 ADR 0.1 / `07_items/` (do PM/Developer tạo, chưa tồn tại) → `TR-S13-001` (QA tạo, một TR canonical) |

> **Nguyên tắc**: mọi dòng dưới đây là **thiết kế/kế hoạch**, không phải kết quả. Cột `Baseline/kết quả` = `Not Run — thiết kế 0.1`; `Evidence/REV` = `Chưa có`. Không suy ra Done/Pass từ tài liệu này. `P0/P1/P2` là mức triển khai dự kiến nội bộ theo SOL §6, **không đổi AC/scope** đã APPROVED. Task ID nằm trong khoảng PM reserve `TASK-652..663`; đây là gợi ý map, item thật do PM/Developer tạo.

---

## 1. Ma Trận 23 AC

| AC | Nguồn ANL/RAW/Q | Thiết kế (mục/version) | Mức | Task dự kiến | Kịch bản QA kiểm chứng (Bước 08) | Baseline/kết quả | Evidence/REV |
| :--- | :--- | :--- | :---: | :--- | :--- | :--- | :--- |
| **AC-01** Multi-tenant & scope | RAW §3, BR-W01, US-S13-01, Q1 | ADR-S13-001 §2.1; DES-ARCH §5; DES-DB §8; DES-API §1 | P0 | TASK-652, 653 | `BE-IT`: 2 tenant chồng data + scope `warehouse_ids`; thử truyền `tenantId` client bị bỏ qua; SELECT policy fail-closed; 0 cross-read | Not Run — thiết kế 0.1 | Chưa có |
| **AC-02** Độc lập & Entity Registry | RAW §1, BR-W14, US-S13-02, Q14 | ADR-S13-001 §2.3/2.4; DES-ARCH §4; DES-DB §7; DES-API §1 | P0 | TASK-652, 659 | Code review: 25 entity có `@RegisterEntity`; 0 REST plugin→plugin; `pageThrough >250` bản ghi; 0 `size=100` | Not Run | Chưa có |
| **AC-03** Topology & SKU/Multi-UoM | RAW §2.1/2.2, BR-W02, US-S13-01..04, Q1/Q2/Q3 | DES-DB §2; DES-API §2.1; DES-UI §4.2; ADR-S13-002 §2.1 | P0 | TASK-653 | `BE-IT` + `QA-Web`: tạo Warehouse/Zone/Rack/Bin, bật/tắt bin; SKU 2 cấp UoM (`1 Thùng=24 Cái`); đủ 3 tracking mode; EC-03 xuất 1 lon còn 23 | Not Run | Chưa có |
| **AC-04** 5 chỉ số & Ledger | ANL §1, BR-W02, EC-03, US-S13-03 | ADR-S13-002 §2.1/2.4; DES-DB §3; DES-API §2.2/§4.1 | P0 | TASK-654 | `BE-IT`: `SUM(qty_delta)` ledger == 5 chỉ số balance; `available = on_hand - reserved`; Base UoM không lệch làm tròn | Not Run | Chưa có |
| **AC-05** Nhập + QC + Backorder | ANL Luồng 2, BR-W05/07, US-S13-05..08, Q6 | DES-ARCH §3.2; DES-DB §4; DES-API §2.4 | P0 | TASK-656 | `BE-IT` + `QA-Web/Mobile`: 4 nguồn nhập; bật QC → QUARANTINE Available=0 → Pass → Available tăng; thiếu hàng → backorder đúng phần thiếu | Not Run | Chưa có |
| **AC-06** Giữ hàng & Concurrency | ANL Luồng 3, EC-01, BR-W04/06, US-S13-09, Q3 | ADR-S13-002 §2.2/2.3; DES-ARCH §3.1; DES-DB §3 | P0 | TASK-655 | `BE-IT` (PG+Redis thật): `Available=1`, 10 request đồng thời → đúng 1 success, 9 × `ERR_INSUFFICIENT_AVAILABLE_STOCK`; không âm | Not Run | Chưa có |
| **AC-07** Auto release reservation | ANL Luồng 3, BR-W13, EC-02, US-S13-10 | ADR-S13-002 §2.3; DES-DB §3; DES-API §2.3 | P0 | TASK-655 | `BE-IT`: hủy/giảm reservation trả `Available`; quá `hold_expires_at` scheduler nhả; POSTED → Reserved giảm | Not Run | Chưa có |
| **AC-08** FEFO/FIFO/Serial | ANL Luồng 3, Q2, US-S13-11 | ADR-S13-002 §2.1; DES-DB §2/§3; DES-API §2.5 | P0 | TASK-656 | `BE-IT`: LOT_EXPIRY gợi ý lô hạn gần nhất còn hạn, bỏ lô hết hạn/blocked; SERIAL chỉ xuất `IN_STOCK` đúng kho, chặn serial đang ở kho khác | Not Run | Chưa có |
| **AC-09** Kiểm soát âm kho | ANL BR-W05, Q4, US-S13-12 | ADR-S13-002 §2.1/2.5; DES-DB §3 trigger; DES-API §6 `ERR_NEGATIVE_STOCK_BLOCKED` | P0 | TASK-656 | `BE-IT`: STRICT_BLOCK chặn vượt on_hand; bật cờ kho → cho phép có audit; SERIAL vẫn chặn | Not Run | Chưa có |
| **AC-10** Chuyển 1 & 2 bước | ANL Luồng 4, BR-W08, EC-06, Q7, US-S13-13..15 | DES-ARCH §3.3; DES-DB §4; DES-API §2.6 | P0 | TASK-657 | `BE-IT`: Bin-to-Bin tức thì; 2 bước conservation `Δonhand+Δintransit=0`; nhận thiếu → DISCREPANCY, in_transit về 0 | Not Run | Chưa có |
| **AC-11** Kiểm kê & Blind Count | ANL Luồng 5, BR-W09, EC-07, US-S13-16/17, Q8 | DES-ARCH §3.4; DES-DB §4; DES-API §2.7; DES-UI §7 | P0 | TASK-657 | `BE-IT`: snapshot đúng; blind API **không có field** `system_qty`/`variance`; duyệt → GAIN/LOSS cân bằng 100% | Not Run | Chưa có |
| **AC-12** Bất biến & Đảo phiếu | ANL Luồng 6, BR-W10, EC-08, US-S13-18, Q11 | ADR-S13-002 §2.5; DES-DB §3/§5 trigger; DES-API §2.8/§6 | P0 | TASK-654 | `BE-IT`: UPDATE/DELETE ledger bị chặn; POSTED không sửa; REVERSE dấu ngược; đảo đã xuất dùng → `ERR_REVERSAL_WOULD_NEGATIVE` | Not Run | Chưa có |
| **AC-13** Khóa kỳ | ANL Luồng 6, BR-W11, US-S13-18, Q9 | ADR-S13-002 §2.5; DES-DB §3; DES-API §2.8/§6 | P0 | TASK-654 | `BE-IT`: đóng kỳ đến T; mọi post/reverse có `posting_at<=T` → `ERR_PERIOD_CLOSED`; unlock cần 2 mắt | Not Run | Chưa có |
| **AC-14** AVCO & bảo mật chi phí | ANL §1, BR-W12, Q5/Q9, US-S13-24 | ADR-S13-002 §2.4; DES-DB §3; DES-API §2.2/§4/§5 | P0 | TASK-654, 658 | `BE-IT`: AVCO sau mỗi nhập/xuất đúng công thức; user không có `INVENTORY_VIEW_COST` không nhận field cost (API + UI) | Not Run | Chưa có |
| **AC-15** Thẻ kho & XNT | ANL Luồng 7, US-S13-19, Q9 | DES-DB §10; DES-API §2.2; DES-UI §4.3 | P0 | TASK-658 | `BE-IT` + `QA-Web`: đối chiếu từng dòng `trước→biến động→sau`; XNT `Đầu+Nhập-Xuất=Cuối`; export đúng bộ lọc | Not Run | Chưa có |
| **AC-16** Notification | ANL Luồng 7, US-S13-20, Q8 | ADR-S13-003 §2.1; DES-API §8 (`inventory.low_stock`, `near_expiry`, `transit_stale`); DES-ARCH §3.6 | **P1** | TASK-658, 659 | `BE-IT`: kiểm tra outbox event phát ra (inventory side); `QA` đầu cuối khi notification sẵn: hiển thị đúng 3 loại cảnh báo | Not Run — P1 backlog | Chưa có |
| **AC-17** Workflow & API Contract | ANL BR-W14, US-S13-24, Q8/Q12 | DES-API §1–§7 (4 template, code, DTO record, ResponseKey); SOL §6.1 (API P0) / §6.2 (workflow P1) | **P0** (API) / **P1** (workflow callback) | TASK-652, 659 | `BE-IT`: schema validate 4 template, `UPPER_SNAKE_CASE`, 0 Map, message không tiếng Việt; (P1) duyệt phiếu qua workflow callback | Not Run | Chưa có |
| **AC-18** Data View & Sticky/Context Menu | ANL §6.1, BR-Rule33, US-S13-21/22 | DES-UI §1/§2/§4; ADR-S13-001 §2.7 | P0 | TASK-660 | `QA-Web` `>=1280px`: header/footer cố định, chỉ tbody cuộn, lọc/sort/ẩn-hiện/đổi cột/số hàng, URL sync, Context Menu đầy đủ; Mobile fallback `>=40px` | Not Run | Chưa có |
| **AC-19** Anti-Modal/Route/i18n/Zero-Emoji | ANL §6.2, US-S13-23, Q10 | DES-UI §1/§2/§6; ADR-S13-003 | P0 | TASK-660, 661 | `QA Dual-Mode` + static: F5 giữ state, Drawer xếp chồng, 0 Modal lạm dụng, 0 emoji Unicode, 100% vi/en, 0 `.spec.ts` | Not Run | Chưa có |
| **AC-20** Kiểm thử thực dụng & Dual-Mode QA | RAW §4, Q10, US-S13-23 | ADR-S13-002 §2.2; DES-ARCH §8; DES-DB §10; DES-UI §7 | P0 | TASK-662, 663 | `BE-IT` JUnit5+RestAssured trên **PG+Redis thật** (concurrency, seed/migrate); `QA` Desktop `>=1280px` + Ionic `390x844` (`overflow=0`, `>=40px`, 0 `console.error`, ảnh) | Not Run | Chưa có |
| **AC-21** SoD & Audit 4 tầng | ANL Luồng 8, BR-W15/16, US-S13-25, Q11 | ADR-S13-003 §2.3; DES-ARCH §6; DES-DB §5; DES-UI §4.3 Drawer audit | **P0** (chặn SoD + 4 bảng audit) / **P1** (workflow DOA + Drawer UI đầy đủ) | TASK-660, 659 | `BE-IT`: `maker==checker` → `403 SOD_VIOLATION`; 4 tầng có bản ghi; (P1) Drawer 3 tab đầy đủ | Not Run | Chưa có |
| **AC-22** Form Builder (plugins/form) | ANL Luồng 9, BR-W17/18, US-S13-26, Q12 | ADR-S13-003 §2.2; DES-DB §3/§5 (`custom_fields_data`, `form_version`, snapshot); SOL §6.2 | **P1** | TASK-659 | `BE-IT` (khi form sẵn): resolve `Branch/Warehouse→Tenant→System`; core fields khóa xóa/đổi kiểu; chứng từ cũ mở đúng `form_version`; custom field → workflow/table lọc | Not Run — P1 backlog | Chưa có |
| **AC-23** In/Email qua document-template | ANL Luồng 9.3, BR-W19, US-S13-27, Q13 | ADR-S13-003 §2.1/§2.4; DES-ARCH §3.6; DES-UI §4.3 (`op-doctpl-output-drawer`) | **P1** | TASK-659 | `BE-IT` + `QA-Web/Mobile` (sau S16 GA): merge core + `custom_fields_data` (`GRID/SIGNATURE`), watermark DRAFT/REVERSED, ẩn `system_qty` blind, Batch Print, email NCC — qua `?drawer=doc-output` | Not Run — P1 backlog | Chưa có |

---

## 2. Mức Triển Khai & Danh Mục Backlog (SOL §6)

| Mức | Số AC | Danh sách | Quy tắc |
| :--- | :---: | :--- | :--- |
| **P0** | 19 (có phần P1 ở AC-17, AC-21) | 01–15, 17(API), 18, 19, 20, 21(SoD+audit tables) | Code thật trong Sprint 13; QA Pass mới tính Done |
| **P1** | 5 (phần/whole) | 16 (toàn phần), 17(workflow), 21(workflow+drawer UI), 22, 23 | Đã có contract đầy đủ; **không** đánh Done/Pass; PM quyết đích |
| **P2** | 3 extension path | FIFO theo lô (Q5), Mobile offline batch hardening (EC-10), Aging nâng cao | Ngoài 23 AC, là điểm mở rộng đã chừa schema; backlog |

| Hạng mục P1/P2 | Lý do tách | Owner | Đích | Điều kiện nối lại |
| :--- | :--- | :--- | :--- | :--- |
| AC-16 | Inventory chỉ phát event; end-to-end cần fixture notification | PM + QA | Sprint kế / backlog | Fixture + kịch bản QA sẵn |
| AC-17 (workflow), AC-21 (workflow+drawer) | Cần callback `workflow` + slot drawer | PM | Sprint kế | Workflow callback + PM confirm |
| AC-22 | Resolve form 3 tầng cross-cutting | PM | Sprint kế | `api_form_response_v` ổn định |
| AC-23 | Ủy thác S16, cần slot `op-doctpl-output-drawer` GA | PM | Sau S16 GA | Slot + checklist S16 sẵn |
| P2 FIFO / offline / aging | Q5 chốt AVCO trước; EC-10 hardening; aging không có AC đo riêng | PM | Backlog | PM mở sprint mới |

> Không AC nào bị bỏ. Việc dời mức hoặc đổi AC phải qua PM + xác nhận phần thay đổi; tài liệu này **không** tự duyệt.

---

## 3. Fixture & Evidence Placeholder (`Not Run`)

| Fixture ID | Nội dung | Dùng cho AC | Điều kiện hợp lệ |
| :--- | :--- | :--- | :--- |
| `FIX-S13-TENANT-01` | 2 tenant chồng data + scope warehouse | AC-01, AC-02 | Seed PG thật, checksum SQL trong TR |
| `FIX-S13-CONC-01` | `Available=1`, 10 request đồng thời | AC-06, AC-09 | Chạy PG+Redis thật, log đúng 1/9 |
| `FIX-S13-UOM-01` | `1 Thùng=24 Lon`, xuất 1 lon (EC-03) | AC-03, AC-04 | BigDecimal, assert 23 |
| `FIX-S13-QC-01` | Nhập 100 expected / 80 actual / QC PASS 70 | AC-05, AC-11 | QUARANTINE, backorder 20 |
| `FIX-S13-TRANSFER-01` | Xuất 10, nhận 8 + hỏng 2 (EC-06) | AC-10 | in_transit = 0 |
| `FIX-S13-BLIND-01` | Session blind, API lines không có `system_qty` | AC-11 | So sánh keys payload |
| `FIX-S13-REVERSE-01` | Nhập 10 → xuất 8 → thử đảo nhập (EC-08) | AC-12, AC-13 | Chặn âm lịch sử |
| `FIX-S13-UI-01..05` | 5 luồng Desktop/Mobile (warehouse, stock, receipt, issue, stocktake) | AC-18, AC-19 | Ảnh nhúng TR, 0 console.error |

Fixture ID là placeholder thiết kế, **không** phải evidence nghiệm thu. Mọi dòng ở mục 1 vẫn `Not Run` tới khi QA chạy thật và cập nhật `TR-S13-001` (một file, tăng version, giữ lịch sử).

---

## 4. Đối Chiếu Phủ Sóng Input

| Nhóm đầu vào | Tổng | Phủ sóng thiết kế 0.1 | Thiếu |
| :--- | :---: | :--- | :--- |
| `AC-01`..`AC-23` | 23 | 23/23 có dòng truy vết + contract (DB/API/UI/ARCH) | 0 |
| `Q1`–`Q13` | 13 | 13/13 phản ánh trong ADR/SOL (Q1 bin, Q2 tracking, Q3 reservation, Q4 âm, Q5 AVCO, Q6 QC/backorder, Q7 transfer, Q8 workflow/notif, Q9 cost/period, Q10 mobile, Q11 SoD/audit, Q12 form, Q13 doc-template) | 0 |
| `US-S13-01..27` | 27 | 27/27 gán vào AC tương ứng (xem cột Nguồn) | 0 |
| `BR-W01..W19` | 19 | 19/19 nằm trong ADR/DES | 0 |
| `EC-01..EC-10` | 10 | 10/10 có xử lý trong thiết kế | 0 |

---

## 5. Trạng Thái & Bước Tiếp

- `Self-reviewed` bởi Solution Architect. **Chưa có** reviewer độc lập/khách hàng — gate `Pending`; không tự ghi `Approved`.
- Designer đã review kỹ thuật: contract DB (DDL), API (endpoint/DTO/enum/error/template), UI (route/stable ID/i18n), ARCH (tenant/luồng/registry/SoD) đủ để Developer code P0 mà không hỏi lại.
- Còn `Pending`: (1) PM xác nhận đích backlog P1/P2; (2) PM review độc lập; (3) khách hàng duyệt nếu có thay đổi sequencing; (4) QA baseline/chạy thật → cập nhật TR-S13-001.
- Bàn giao qua PM; Architect **không** gọi trực tiếp Developer/QA, **không** sửa item status/TR/confirmation/src/plugins/reading guide/entity_registry.
