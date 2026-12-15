# HANDOFF-S21-041 — Work order Architect: mở lại thiết kế Sprint 21 (2026-12-14)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-041 / Work order (PM → Architect) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Dispatched 1.0 / 2026-12-14** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` nhận; PM đối soát |
| Baseline | working tree sạch tại `931df4fd`; trước khi sửa đọc `git status` |
| Nguồn quyết định | Chỉ thị trực tiếp của người dùng 2026-12-14 (RAW-S21-002 mục 1), `CONF-S21-001` 1.4 |

## 1. Mục tiêu / AC / phạm vi
Sửa toàn bộ thiết kế Sprint 21 theo Q6/Q7 bị đảo ngược: (a) cross-plugin data chỉ gRPC/Kafka, **zero REST**; (b) bỏ khai báo bảng/cột bằng chuỗi, dùng **Entity + Repository** type-safe; (c) ghi primary/đọc replica + read-after-write + fail-closed; (d) bằng chứng **auto scale**. AC điều chỉnh: AC-S21-08/10/13 (viết lại), AC-S21-18/19/20 (mới). Không hạ AC-S21-01…07/09/11/12/14…17.

## 2. Input / ID / phiên bản
- `CONF-S21-001` **1.4** (block "Reopen amendment" + AC-S21-08/10/13/18/19/20).
- `RAW-S21-002` 0.1, `ANL-S21-002` 0.1, `BENCH-S21-002` 0.1.
- Inventory code (đếm trước sửa): `09_review/evidence_reopen/00_code_inventory_2026_12_14.md` 0.1 — 24 REST call-site, 9 manifest/351 descriptor/80 table/25 columns, 87 SQL factory, 0 entity trong plugin, 284 raw SQL Core, routing primary/replica đã có, gRPC/Kafka tái dùng được, **chưa có load test**.
- SOL 1.0, ADR-001 0.9, ADR-002 0.8, ADR-003 1.2, DES-ARCH 0.12, DES-DB 0.12, DES-API 1.4, DES-UI 0.8.

## 3. Owner / write scope / dependency
- Owner: `sdlc-architect`. Reviewer: `sdlc-pm` + reviewer độc lập (sẽ giao sau).
- **Write scope:** `05_solutions/10_ADR-S21-004_*.md` (mới), `11_DELIVERY-S21-004_architect_rework.md` (mới), cập nhật `SOL-S21-001` → 1.1, `ADR-001` → 0.10, `ADR-002` → 0.9, `ADR-003` → 1.3, `DES-ARCH` → 0.13, `DES-DB` → 0.13, `DES-API` → 1.5, `DES-UI` → 0.9.
- **Không ghi:** `AGENTS.md`, `.agents/rules/**`, `06_designs/ui` ngoài file trên, `07_items/**`, `08_testing/**`, `09_review/**` (trừ evidence_reopen do PM giữ), `00_READING_GUIDE.md`, task board/work log/changelog, code.
- `depends_on`: CONF 1.4 + inventory. `blocks`: item ID `TASK-631+`/`REFACTOR-10+`, code, QA retest, DoD.

## 4. Output
- ADR-S21-004 với: supersede ADR-003 §2.2/§2.4, map 24 REST call-site → gRPC/Kafka, lý do bỏ SQL builder/string descriptor, primary/replica + fail-closed, thiết kế scale-out + câu trả lời CÓ/KHÔNG có điều kiện kèm evidence QA phải tạo, **text thay thế chính xác** cho `AGENTS.md` #24 / `agent_architect.md` §2.7 / `agent_developer.md` §35, verification IDs, history.
- SOL/ADR/DES cập nhật theo đúng version; Delivery note nêu residual + những gì PM phải áp rule.

## 5. Kiểm chứng / điều kiện hoàn thành
- `check-docs.mjs` 0 lỗi trên file đã sửa; metadata/version/lịch sử đúng; relative link resolve; mọi AC mới có thiết kế tương ứng.
- Design ready **vẫn Pending** cho đến khi PM đối soát + reviewer độc lập ký; không tuyên bố PASS/Approved; không code/item.
- PM decision trên O-R21-01…05 đã gửi kèm work order: contract view = DB-level read (không tính REST); rollback qua cờ gRPC (không dùng proxy REST); HTTP điều khiển thuần túy liệt kê/tối thiểu; Panache hay JPA do Architect chọn có lý do; ngưỡng scale ghi "đề xuất, chờ xác nhận", không bịa số liệu.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | PM giao Architect mở lại thiết kế sau chỉ thị người dùng | Chỉ thị 2026-12-14; CONF 1.4; inventory |
