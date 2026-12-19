# [TASK-765] PM — Gate `CONF-S13-004` & bàn giao Architect Rework 4

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-765 / Task / Sprint 13 — Rework 4 (2026-12-18) — kế hoạch |
| Severity / trạng thái | **Medium** / **Done — Verified (PM gate, 2026-12-18)** — gate `CONF-S13-004` **Accepted (Owner-directed)**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký) |
| Owner/agent / reviewer | `sdlc-pm` / Chủ dự án xác nhận phần câu hỏi mở (nếu cần); PM không tự ký khách hàng |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.7** §10.7 (bàn giao trên 1.6) · [HANDOFF-S13-REWORK4](./00_HANDOFF-S13-REWORK4.md) 0.1 · BA 00–04 (`RAW-S13-002`, `BENCH-S13-002`, `ANL-S13-002..006`, `CONF-S13-004` 0.1) · [HANDOFF-S13-REWORK4-ARCH](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 |
| depends_on / blocks / parent | TASK-761..764 / TASK-766 / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Mục tiêu và scope

PM kiểm gate bước 04: `RAW-S13-002`, `BENCH-S13-002`, `ANL-S13-002..006`, `CONF-S13-004` đủ nguồn, AC đo được, truy vết AC ↔ vai/luồng, ngoài phạm vi rõ (không mở `FEAT-76`/Blocked), trạng thái Owner-directed/Pending trung thực; link/ID/version đúng; `check-docs.mjs` sạch. Kiểm tra ảnh hưởng shared/Core/API/DB trước khi giao Architect; cập nhật ID reservation/reading guide và handoff Architect (`00_HANDOFF-S13-REWORK4-ARCH.md` hoặc ghi trong item) với write scope `SOL/ADR/DES` mới.

## 2. Các thao tác

- [x] Đối soát tài liệu BA, ma trận AC, câu hỏi mở; nêu rõ phần cần Chủ dự án trả lời (không bịa câu trả lời).
- [x] Xác nhận/điều chỉnh reserve ID `SOL-S13-002`, `ADR-S13-005+`, `DES-UI-S13-002`, `DES-API/DB/ARCH-S13-002/003` theo nhu cầu thực tế.
- [x] Tạo/cập nhật handoff cho `sdlc-architect` (input, write scope, output, dependency, kiểm chứng): [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 — Issued.
- [x] Không giao code trước khi có `DES` mới đủ DB/API/UI; không đổi trạng thái item ngoài xử lý gate (`TASK-761..767`).

## 3. Tiêu chí và kiểm chứng

- [x] Gate ghi rõ nguồn quyết định (Chủ dự án 2026-12-18, Owner-directed), baseline, phần Pending.
- [x] AC trong `CONF-S13-004` truy vết đủ RAW/BENCH/ANL; không có AC mồ côi; không tự ký khách hàng.
- [x] `check-docs.mjs` sạch; reading guide cập nhật trạng thái gate/handoff (1.7 §10.6/§10.7).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Gate CONF + handoff Architect | **Pass — Accepted (Owner-directed)**; handoff 0.1 Issued → `sdlc-architect` | `CONF-S13-004` 0.1 + 8 tài liệu BA; `00_HANDOFF-S13-REWORK4-ARCH.md` 0.1; bảng §5 |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | **Pass — 0 lỗi** (`134 markdownFiles / 1189 links / 829 items / 116 document IDs / errors: [] (sau cập nhật index 1.7 + handoff ARCH; trước cập nhật ở gate BA 133/1068)`) | Chạy PM 2026-12-18; `READ-S13-001` 1.7 §10.7 |
| Baseline/stack/tenant (kiểm trực tiếp) | **Pass** — `develop` HEAD `4b4bdda6`; 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend`, `openerp-web`); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) 10/10 `tenant_modules` ACTIVE gồm `inventory` | `docker ps`; query `tenant_modules` read-only 2026-12-18 |
| Đối soát điểm nhạy cảm trên code | **Pass (BA ghi đúng)** — F-01/F-02/policy Redis/UI gaps có AC/fallback | Chi tiết §5.4 |

## 4. Bàn giao và lịch sử

Kết quả gate → `sdlc-architect` (TASK-766). Không chuyển bước nếu BA còn thiếu input nghiêm trọng. Handoff: [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 — **Issued — Ready for `sdlc-architect`**; sau Architect bàn giao → PM gate DES [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) → Dev [TASK-768](./TASK-768_dev_backend_rework4.md)/[TASK-769](./TASK-769_dev_web_ui_rework4.md) → QA [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) → PM [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md).

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM lập kế hoạch gate (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | PM thực thi gate `CONF-S13-004`: **Accepted (Owner-directed)**; tạo handoff Architect 0.1; cập nhật `TASK-761..764` Done — Verified; `READ-S13-001` 1.7; chuyển `TASK-765` Done — Verified | Yêu cầu Chủ dự án 2026-12-18; BA 00–04 2026-12-18 |

---

## 5. Kết quả gate `CONF-S13-004` (2026-12-18)

### 5.1. Quyết định

- **Kết luận gate:** **Accepted (Owner-directed)** — chấp nhận gói BA 00–04 (`RAW-S13-002`, `BENCH-S13-002`, `ANL-S13-002..005`, `ANL-S13-006`, `CONF-S13-004` 0.1) làm baseline scope/AC thiết kế & triển khai Rework 4.
- **Nguồn quyết định:** Chủ dự án trực tiếp 2026-12-18 (phiên chính; nguyên văn tại [READ-S13-001 §10.1](../00_READING_GUIDE.md) và [00_HANDOFF-S13-REWORK4 §1](./00_HANDOFF-S13-REWORK4.md)). **Owner-directed** — không phải chữ ký nghiệm thu khách hàng/reviewer độc lập (hai bên **Pending**); PM không tự ký thay.
- **Baseline:** `develop` HEAD `4b4bdda6` + working tree tài liệu BA/handoff/PM chưa commit (không commit/push); 4 container healthy; tenant `qa-s22-demo` 10/10 module ACTIVE gồm `inventory`; kiến trúc **Modular Monolith SME** theo ADR-S22-001 1.0.
- **Phạm vi chốt:** **20 AC P0** (`AC-S13-004-01..14`, `16..20`, `24`) + **4 AC P1** (`AC-S13-004-15`, `21`, `22`, `23`) theo [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §4/§6.1. P1/P2/Blocked ngoài phạm vi trừ khi Chủ dự án yêu cầu riêng; `FEAT-76`/`CONF-S13-003`/`TASK-676..678` và items `Blocked` giữ nguyên, không mở.

### 5.2. Phương án thực thi mặc định (quyết định điều phối của PM — không phải approval khách hàng)

1. **Phạm vi:** chấp nhận 20 AC P0 + 4 AC P1 trong `CONF-S13-004` §4/§6.1 làm phạm vi thiết kế/triển khai đợt này; P1 chỉ làm khung nếu không cản trở P0; P1/P2/Blocked giữ ngoài phạm vi.
2. **Landing/task inbox theo permission** (không hardcode tên role): 4 vai V1–V4 = tập permission theo ma trận `CONF-S13-004` §1.4; QA tạo/quản lý role/user theo ma trận này (ghi rõ là **seed kiểm thử**, không sửa Core/seed production). `Q-R4-01`, `Q-R4-25` vẫn **Pending** cho Chủ dự án nhưng **không chặn** thiết kế/code.
3. **Câu hỏi không chặn P0:** dùng **mặc định an toàn/fallback** như BA đề xuất (`CONF-S13-004` §6.2); ghi rõ trong handoff Architect và `SOL/DES`; không tự ký xác nhận khách hàng.
4. **Ưu tiên UX/UI hoàn thiện, thân thiện thực chất cho 4 vai** (landing theo permission, nav nhóm tác vụ, task-first drawers/wizard cho nhập/QC/xuất/chuyển/kiểm kê, master data/policy/kỳ, bảng dữ liệu chuẩn, form/validation/feedback, mobile `390×844`); **không** thêm dịch vụ nặng/không đổi kiến trúc monolith/không sửa `src/frontend/shared`. Phụ thuộc Core/shared (`TASK-671/672/673/674/675/684/686/687`, `BUG-384/385/688`, `BUG-377`, `TASK-666`, `TASK-679`...) giữ nguyên trạng thái item, ghi dependency/fallback trong design, không nhận vào write scope `plugins/inventory`.
5. **Thiết kế tối giản-khả thi nhưng đầy đủ contract:** tận dụng API/service/component hiện có; delta backend additive nhỏ; không viết lại toàn bộ module; đủ chi tiết để Dev code ngay không cần đoán. PM **không** tự hạ AC P0 thành Done; QA sẽ đánh giá trung thực phần đạt/chưa.

### 5.3. Câu hỏi còn Pending (không chặn thiết kế/code; ghi rõ cho Architect)

- **Pending Chủ dự án, không chặn P0:** `Q-R4-01`, `Q-R4-25` (ánh xạ role IAM thật/tập permission) — mặc định dùng ma trận §1.4 + seed QA; `Q-R4-02`/`Q-R4-V1-06` (V1 làm gì trong module vs Core) — mặc định landing/policy/audit trong module prefix `inventory-*`, không sửa Core menu; các câu còn lại theo nhóm không chặn tại `CONF-S13-004` §7.3 nhóm 2 dùng fallback BA đã nêu.
- **PM chốt hướng xử lý (ghi trong handoff Architect):** `Q-R4-23` dùng canonical `GAP-R4-01..24`/`UXP-R4-01..20`; `Q-R4-24` không bịa `BR-R4-21..34`, bám `FL-R4-*` + quy tắc code đã kiểm chứng; `Q-R4-27` cho phép delta read contract chuyển kho/lệch trong khuôn khổ `DES-API-S13-003` nếu Architect thấy cần cho P0; `Q-R4-28` V4 chỉ thao tác phiếu được giao nếu không được cấp `voucher:manage` (nút tạo ẩn/disable); `Q-R4-29` delta backend additive tối thiểu (audit config/period/freeze, validate zone/rack/bin, enforce bin khóa, read contract, idempotency) được phép thiết kế trong `DES-API/DB/ARCH` mới; `Q-R4-30` mobile P0 = web responsive `390×844` + ô quét keyboard-wedge, barcode nguồn do Architect xác nhận; `Q-R4-31` P0 export CSV thật, XLSX/KPI/báo cáo chất lượng P1; `Q-R4-32` shared/Core giữ item, plugin fallback; `Q-R4-33` QA baseline `qa-s22-demo`, được seed role/user/dữ liệu mẫu, không reset DB; `Q-R4-34` không đổi route/ID canonical, item cũ chỉ đóng sau QA/`REV-S13-005`.
- **Nghiệm thu khách hàng/reviewer độc lập:** **Pending** cho tới khi có xác nhận riêng (người, thời gian, nội dung, phiên bản).

### 5.4. Đối soát điểm nhạy cảm (PM kiểm code trực tiếp 2026-12-18)

| Điểm | Kết quả kiểm thật | BA ghi nhận/AC |
| :--- | :--- | :--- |
| **F-01** `inventory:stock:write` | Khai báo `plugins/inventory/plugin.json:85` + `ModuleRegistry.java:319`; grep resource/service **không có** `@RequirePermission("inventory:stock:write")`/enforce | BA ghi đúng (`RAW §2.3a`, `ANL-006 GAP-R4-14`); `CONF-S13-004` §1.4/A-R4-13/AC-S13-004-02/24 loại khỏi căn cứ quyền hiệu lực tới khi Architect/Dev xử lý |
| **F-02** quyền đọc `manage` | `GET /period-locks` `inventory:period:manage` (`InventoryGovernanceResource.java:52`); `GET /config` `inventory:config:manage` (`:110`); `GET /reservations` `inventory:reservation:manage` (`InventoryReservationResource.java:37`) | BA ghi đúng; `CONF-S13-004` §1.4/A-R4-13/AC-02/14/15/16 yêu cầu xử lý/ghi rõ |
| **Policy Redis không backup** | `ReportService.java:533/549` đọc/ghi `inventory:config:<tenantId>` trên Redis; `scripts/sme/backup.mjs` chỉ `pg_dump -Fc` | BA ghi đúng (`A-R4-12`, `M-R4-08`, `GAP-R4-10`); AC-16 ghi rủi ro; chuyển DB/backup P1 |
| **UI thiếu chức năng** | `inventory-screen-configs.ts:232,260,287,310` `actions: []` cho receipts/issues/transfers/stocktakes; `SCREEN_KEYS` 10 màn (không config/reservation/reverse/QC); `DEFAULT_ROUTE='/stock'` (`inventory-plugin-shell.component.ts:14`); `newUuid()` client (`inventory-list-screen.component.ts:1219-1228`); chưa có read contract dòng/lệch chuyển kho | BA ghi đúng (`RAW §3.1/§3.2`, `GAP-R4-01..07,13,18,19`); phủ bởi AC-07..14/16/17 và điều kiện Architect |
| **Điểm `Chưa kiểm chứng`** | `PARTIAL_POSTED`, `ONE_STEP`, `scope_type`, `TRANSIT_STALE`, audit writers, nguồn `barcode`, `threshold_check` chưa được BA chạy runtime (`M-R4-06`, §10.4) | BA đánh dấu trung thực; handoff Architect yêu cầu tự kiểm code/ghi rõ trước Dev, không Pass khống |

### 5.5. Điều kiện chấp nhận (không phải approval khách hàng)

- Architect phải xác nhận/chốt trong `SOL/DES` mới: F-01/F-02, cơ chế idempotency (không UUID client làm identity), read contract chuyển kho/lệch, audit writer tối thiểu (config/period/freeze/voucher/stocktake nếu thiếu), validate chuỗi Zone/Rack/Bin + enforce bin khóa, rủi ro policy Redis/backup, fallback `TASK-683/685`/`warehouse_ids`; kiểm tra các điểm `Chưa kiểm chứng` và ghi rõ phần chuyển P1/ghi chú.
- Không code trước khi PM gate DES `TASK-767` đạt; không commit/push; không reset DB/container; không tự ký approval/QA; không mở `FEAT-76`/Blocked; không sửa shared/Core/BA/CONF/design/TR/guide ngoài write scope.

### 5.6. Kiểm chứng đã chạy (thật)

- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{ "markdownFiles": 134, "checkedLinks": 1189, "checkedItems": 829, "checkedDocumentIds": 116, "errors": [] }` (2026-12-18).
- Đối soát 8 tài liệu BA: đúng tên/ID/version 0.1/metadata; 0 emoji; 24 AC (`AC-S13-004-01..24`: 20 P0 + 4 P1); truy vết 24/24 trong §8.1; đối soát `AC-01..23`/`AC-24..33` giữ lịch sử; không mở `FEAT-76`/Blocked; trạng thái Owner-directed/Pending ghi rõ.
- `docker ps` → 4 container healthy; query read-only `tenant_modules` tenant `qa-s22-demo` → 10/10 `ACTIVE` gồm `inventory`.
- Không chạy code/QA/DB mutation; không commit/push; không restart/xóa DB.
