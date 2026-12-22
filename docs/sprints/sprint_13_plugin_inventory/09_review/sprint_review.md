# [REV-13] Biên Bản Tổng Kết Nghiệm Thu Sprint 13 — Plugin Quản Lý Kho (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| Mã tài liệu / tên Sprint | REV-13 / Sprint 13 — Plugin Quản Lý Kho, Xuất/Nhập Kho & Tồn Kho (`sprint_13_plugin_inventory`) |
| Phụ trách / ngày lập | `sdlc-pm` (PM Agent) / 2026-12-22 — **0.3 (2026-12-22):** ghi nhận **xác nhận nghiệm thu Chủ dự án/khách hàng (Accepted 2026-12-22 — nguyên văn "đóng và tạp pr đi")** và **đóng Sprint 13 (`Closed`)**; giữ lịch sử 0.1/0.2. **0.2 (2026-12-22):** đính chính sau rà soát coordinator — khôi phục severity **High** cho `BUG-341` và `TASK-792` (2 dòng từng thành `****` do regex reconciliation); quét lại toàn bộ 189 item (175 dòng `Severity / trạng thái` + 13 file checklist + `FEAT-85` format bảng riêng) — **0 dòng mất severity**; xem §3.1/§10 |
| Trạng thái Sprint Review | **`Closed` (2026-12-22 — Owner acceptance; 0 Critical/High mở; backlog rollover giữ nguyên)** — PM DoD Gate **ĐẠT**; **Owner acceptance: Accepted 2026-12-22** (§8.1 — nguyên văn "đóng và tạp pr đi"); **independent reviewer: Pending** (không thay thế xác nhận khách hàng); PR #176 open/mergeable clean — **chưa merge** (chờ chỉ thị merge riêng) |
| Baseline đánh giá | Nhánh `feat/sprint-13-rework4-inventory`, baseline kỹ thuật HEAD `7c126c06008d8ed7e870efcc0c8b07bb302d002b` tại thời điểm đánh giá 0.1; các đợt docs-only 2026-12-22 sau đó (`fff462f3` reconciliation, `ff1718a7` đính chính severity, commit closure docs-only này) không đổi code; PR #176 `open`, base `develop`, head `ff1718a7` trước commit closure docs-only, mergeable clean; 4 container local healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), `/healthz` 200; served `/index.html` md5 `653fefec6870a22d12389fa82987ec85`, token `eb0ffb0ef2dfea89`, 10/10 module `main.js` served==local |
| Nguồn QA canonical | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **bản 8.11 §30** (giữ lịch sử 1.0–8.10/§1–§29) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.10 §24** — một TR canonical duy nhất trong `08_testing/` (file còn lại là TP) |
| Gates liên quan | `REV-S13-001` 1.0 CLOSED lịch sử (2026-12-15) · `REV-S13-002` 1.0 PASS lịch sử · `REV-S13-003` 0.1 NOT PASS lịch sử · `REV-S13-004` 1.0 PASS P0 lịch sử · [REV-S13-005](./05_REV-S13-005_inventory_rework4_gate.md) 1.0 PASS P0 Rework 4 · [REV-S13-006](./06_REV-S13-006_inventory_rework5_gate.md) 1.0 PASS Rework 5 · [REV-S13-007](./07_REV-S13-007_inventory_followup_gate.md) 1.1 PASS follow-up 1 · [REV-S13-008](./08_REV-S13-008_inventory_layout_footer_gate.md) 1.1 PASS follow-up 2 · [REV-S13-009](./09_REV-S13-009_static_cache_gate.md) 1.1 PASS follow-up 3 · [REV-S13-010](./10_REV-S13-010_followup4_ui_standardization_gate.md) 1.1 PASS follow-up 4 · [REV-S13-011](./11_REV-S13-011_followup5_context_continuity_gate.md) 1.1 PASS follow-up 5 |
| Đọc trước / đọc tiếp | [00_READING_GUIDE](../00_READING_GUIDE.md) 4.1 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (lịch sử) · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · [CONF-S13-006](../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) 0.1 · [User guide](../../../06_user_guides/sprint_13_inventory_user_guide.md) 3.5 · [Deployment guide](../../../07_deployment_guides/inventory_deployment_guide.md) 0.9 · [Developer guide](../../../08_developer_guides/inventory_developer_guide.md) 0.9 |

> **Ghi chú trung thực:** Biên bản này là **đánh giá của PM** theo `.agents/rules/core_sdlc.md` §4 và `.agents/rules/agent_pm.md` §1.3/§2/§3. Các gate từ 2026-12-16 trở đi là **Owner-directed** (phản hồi trực tiếp của Chủ dự án trong phiên chính, điều phối viên chuyển tiếp). **Xác nhận nghiệm thu Chủ dự án/khách hàng được ghi nhận ngày 2026-12-22 tại §8.1** (nguyên văn *"đóng và tạp pr đi"*, do điều phối viên chuyển tiếp chỉ thị Chủ dự án trong phiên chính); **independent reviewer vẫn Pending** và không thay thế xác nhận khách hàng. PM chỉ ghi `Closed` sau khi có xác nhận này; không tự ký thay khách hàng và không suy chữ ký từ việc hoàn tất kỹ thuật.

---

## 1. Kết luận nhanh

- **Sprint 13 `Closed` ngày 2026-12-22** — Chủ dự án xác nhận nghiệm thu (**Owner acceptance: Accepted 2026-12-22**, nguyên văn *"đóng và tạp pr đi"* tại §8.1; phạm vi nghiệm thu = Sprint 13 theo biên bản 0.2/`TR-S13-001` 8.11 §30) và PM DoD Gate **ĐẠT** (0 Critical/High mở; một TR canonical 8.11; AC cam kết P0/feature QA Pass; Medium/Low có owner/đích + rollover; guides/ảnh/check-docs đạt).
- **Điều kiện sau đóng (không chặn `Closed`):** (1) **merge PR #176 vào `develop`** — PR đang open/mergeable clean (head `ff1718a7` trước commit closure docs-only), **chưa merge** vì Chủ dự án chưa có chỉ thị merge riêng; PM không tự merge/force-push. (2) Triển khai production nếu yêu cầu — theo deployment guide (mục 8.3). (3) Tiếp nhận backlog rollover (mục 6) khi có sprint/follow-up kế tiếp (chưa có Sprint 23).
- Không còn blocker kỹ thuật hay item High/Critical nào; 12 item còn lại đều **Medium/Low** (4 bug backlog/deferred `BUG-377/788/799/809`, 3 task Low backlog Core/shared `TASK-680..682`, 1 task Medium blocked Core/IAM `TASK-685`, 4 item kho lạnh `FEAT-76`/`TASK-676..678` chưa được phê duyệt — không thuộc phạm vi cam kết).

---

## 2. Lịch sử phạm vi, QA và gate

| Đợt | Phạm vi cam kết | Kết quả QA (một TR canonical) | Kết quả bug | Gate PM |
| :--- | :--- | :--- | :--- | :--- |
| Sprint 13 v1.0 (2026-12-15) | `FEAT-75`, `FEAT-76` (chưa duyệt), `TASK-652..664`, `BUG-341..355`; `CONF-S13-001` 23 AC | TR 2.1/3.1–3.1 (sau đó bị Chủ dự án bác bỏ giao diện 2026-12-16) | `BUG-341..364` Done (lịch sử) | `REV-S13-001` 1.0 CLOSED lịch sử; sau đó mở lại/rework |
| Rework 2 (2026-12-16) | `BUG-365..372`, `REFACTOR-13`, `TASK-665/666/668` | TR 4.0 Fail → 4.4 Pass 198/198 | `BUG-365..376`, `REFACTOR-13` Done (lịch sử) | `REV-S13-003` NOT PASS → `REV-S13-004` PASS P0 lịch sử |
| Scope delta 2026-12-16 | `BUG-379..385`, `TASK-667..679`, `BUG-688`, `FEAT-76` Blocked | TR 4.5–4.7 (lịch sử) | `BUG-379..383`, `BUG-384/385/688`, `TASK-667..675` đối soát Done (lịch sử — mục 3.3) | `REV-S13-004` (lịch sử) |
| **Rework 4** (2026-12-18/19) | `FEAT-85`, `TASK-761..771`, `BUG-731..745`; `CONF-S13-004`: 24 AC (20 P0 + 4 P1) | TR 5.0 Fail → 6.0 Fail → **7.0 Pass** (P0 20/20; P1 4 Not Run khung) | `BUG-731..745` 15/15 Verified — Done | **`REV-S13-005` 1.0 PASS P0 (Owner-directed)** |
| **Rework 5** (2026-12-19) | `FEAT-86`, `TASK-772..783`, `BUG-761..779`, `REFACTOR-31`; `CONF-S13-005`: 12 AC | TR 8.0 Fail → **8.1 Pass** (12/12 AC-S13-005; 183 bước 179 Pass/0 Fail/2 Blocked/2 Not Run) | `BUG-761..779` 19/19 Verified — Done | **`REV-S13-006` 1.0 PASS (Owner-directed)** |
| **Follow-up 1** (2026-12-21) | `TASK-784..786`: TR 8.2 format/§0 tài khoản-dữ liệu test + rule QA/template | Không chạy lại QA (docs/rule; 8.2 giữ verdict 8.1) | `BUG-781` chuyển follow-up 2 | **`REV-S13-007` 1.1 PASS (tài liệu/rule)** |
| **Follow-up 2** (2026-12-21) | `BUG-781..787` (footer, layout 768–1023, map Esri/Photon, zero-reload, context menu, scroll module) | TR 8.3 → 8.4 → **8.5 Pass** (matrix 28 màn×5 VP 139 Pass/0 Fail/1 NA; tab 128/0/17 NR) | `BUG-781..787` 7/7 Verified — Done | **`REV-S13-008` 1.1 PASS (Owner-directed)** |
| **Follow-up 3** (2026-12-21) | `BUG-789`: static cache nginx + build token + `?v=` styles | TR **8.6 §25 Pass** (headers 57/57 root immutable, 306/306 modules no-cache, warm/old-cache) | `BUG-789` Verified — Done | **`REV-S13-009` 1.1 PASS (Owner-directed)** |
| **Follow-up 4** (2026-12-21) | `BUG-783/790..798/800..802` (13 bug): UX/UI toàn màn + toàn form A/B/C/D | TR 8.7 Fail → 8.8 Fail → **8.9 §28 Pass phạm vi 4E** (A 98/98, B 0 hit, C 146/146, D 127/127) | 13 bug Verified — Done | **`REV-S13-010` 1.1 PASS (Owner-directed)** |
| **Follow-up 5 + 5B** (2026-12-21/22) | `FEAT-87`, `TASK-795..798`, `CONF-S13-006`: `AC-S13-006-01..08` | TR 8.10 Fail → fix 5B → **8.11 §30 Pass phạm vi follow-up 5B** (278/278 check; AC 8/8; before/after 8→0, 9→1) | `BUG-803..808` 6/6 Verified — Done; `BUG-809` Medium backlog | **`REV-S13-011` 1.1 PASS (Owner-directed)** |

- **Phạm vi hiện hành của Sprint 13** = Rework 4 (P0) + Rework 5 + follow-up 2/3/4 + follow-up 5 (`FEAT-87`); các đợt trước là lịch sử được giữ nguyên, không tính trùng.
- Không có TR thứ hai trong `08_testing/`; các lần Fail được giữ trong lịch sử cùng file.

---

## 3. Số liệu item thực tế (đối soát `07_items/` ngày 2026-12-22)

### 3.1. Tổng hợp theo loại và trạng thái hiện hành

| Loại | Tổng file item | Done / Verified | Backlog/Deferred (Medium/Low) | Blocked / chưa cam kết |
| :--- | :---: | :---: | :---: | :---: |
| BUG | **108** | **104** | **4** (`BUG-377`, `BUG-788`, `BUG-799`, `BUG-809`) | 0 |
| TASK | **73** | **66** | **3** (`TASK-680..682` Low) + **1** (`TASK-685` Medium rollover backlog) | **3** (`TASK-676..678` — kho lạnh chưa được duyệt) |
| FEAT | **5** | **4** (`FEAT-75`, `FEAT-85`, `FEAT-86`, `FEAT-87`) | 0 | **1** (`FEAT-76` — chưa được phê duyệt) |
| REFACTOR | **3** | **3** (`REFACTOR-12`, `REFACTOR-13`, `REFACTOR-31`) | 0 | 0 |
| **Tổng** | **189** | **177** | **8** | **4** |

- **0 item Critical, 0 item High còn mở** (kể cả Blocked/Deferred). Tất cả 12 item chưa Done đều **Medium/Low** và thuộc nhóm backlog/rollover hoặc chưa được phê duyệt, không phải AC cam kết của phạm vi hiện hành.
- **Đính chính severity (0.2):** sau rà soát của coordinator, 2 dòng từng bị mất severity trong đợt reconciliation được khôi phục: `BUG-341` → `**High** (build-blocker lịch sử) / **Verified — Done (historical)**`; `TASK-792` → `**High** (theo BUG-790..793) / **Done — Verified**`. Quét lại toàn bộ 189 item file: 175 file dùng dòng `Severity / trạng thái` (không còn `****`/rỗng), 13 file format checklist có `Mức Độ Ưu Tiên` + `Trạng Thái` đầy đủ, `FEAT-85` dùng bảng riêng có `**High**`; **0 dòng mất severity/trạng thái**.
- Cách đếm: đếm **file item thật** trong `07_items/` (không đếm 50 file handoff/`00_HANDOFF-*`); trạng thái lấy từ dòng trạng thái đầu file sau đối soát.

### 3.2. Đối soát trạng thái item lịch sử (49 file cập nhật ngày 2026-12-22, có nguồn — không bịa)

Trước đối soát, một số file lịch sử còn ghi trạng thái cũ (`In Review`/`Testing`/`To Do`/`Blocked`) do PM chưa chốt lại sau các đợt. Đã rà từng file theo nguồn TR/REV/code thực tế, giữ nguyên lịch sử và thêm mục **PM reconciliation 2026-12-22** ở cuối mỗi file:

| Nhóm file | Trạng thái trước | Trạng thái hiện hành | Nguồn đối soát |
| :--- | :--- | :--- | :--- |
| `FEAT-75`, `TASK-652..658`, `TASK-660..663`, `BUG-341` | In Review/Testing/Resolved | **Done — Verified (historical)** | `TR-S13-001` 2.1/3.1; `REV-S13-001` 1.0 CLOSED 2026-12-15 |
| `BUG-365..372`, `REFACTOR-13`, `TASK-665`, `TASK-666` | In Review/Blocked | **Done / Verified — Done (historical)** | `REV-S13-004` 1.0 PASS P0; `TR-S13-001` 4.4 Pass 198/198; riêng `TASK-666`: blocker môi trường hết hiệu lực sau `ADR-S22-001` + QA 8.11 trên stack 4 container |
| `TASK-668` | Blocked | **Done — Verified (historical)** | `TR-S13-001` 4.6/§11 + 5.x; Rework 4 xác nhận 4 vai thật (TR 7.0), follow-up 5 (TR 8.11) |
| `BUG-384`, `BUG-385`, `BUG-688` | Open | **Verified — Done (historical)** | Code hiện hành (`app-pagination` `totalId/showTotal`, `onRowClick`, context menu, aria-label); `TR-S13-001` 7.0 AC-17 Pass (`BUG-688 plugin check`); QA follow-up 4/5 (TR 8.9/8.11) |
| `TASK-671`, `TASK-672`, `TASK-673`, `TASK-674`, `TASK-675`, `TASK-679`, `TASK-683`, `TASK-684`, `TASK-686`, `TASK-687` | Open/Blocked | **Done — Verified (historical)** | Code hiện hành (`pagination.totalId/showTotal`, `sharp-button.ariaLabel`, `section-nav.itemId`+`[attr.id]`, `app-catalog-picker`, SKU `safety_stock`/lô-HSD-serial); kiến trúc Module Registry `/api/v1/modules/ui-manifest` + `/apps/:moduleKey` (`ADR-S22-001` 1.0, endpoint `/api/v1/plugins/ui-manifest` đã bỏ); TR 7.0/8.9/8.11 |
| `TASK-792` | In Review chờ 8.8 | **Done — Verified** | QA TR 8.9 Pass phạm vi follow-up 4E; `REV-S13-010` 1.0; 12/12 bug follow-up 4 Verified — Done |
| `TASK-680..682`, `TASK-685`, `BUG-377` | Backlog/Blocked/Deferred | Giữ **Low backlog / Medium rollover backlog / Deferred** kèm owner + đích `follow-up 6/backlog` | `CONF-S13-004` §2.2 (ngoài phạm vi Rework 4); mục 6 biên bản này |
| `FEAT-76`, `TASK-676..678` | Blocked | Giữ **Blocked (chưa cam kết) — pending approval**, owner PM/BA, đích `follow-up 6/backlog` khi có phê duyệt | `CONF-S13-003` 1.0 chưa được phê duyệt; không mở khoá kho lạnh |
| `BUG-788`, `BUG-799`, `BUG-809` | Backlog | Giữ **Medium backlog**, owner `sdlc-developer`, đích `follow-up 6/backlog` | QA TR 8.5 OBS-8 / pre-existing / TR 8.11 §30; `REV-S13-011` |

### 3.3. Feature / hạng mục lớn

| Mã | Tên | Trạng thái hiện hành | Nguồn |
| :--- | :--- | :--- | :--- |
| `FEAT-75` | Plugin Inventory backend P0 (v1.0) | **Done — Verified (historical)** | TR 2.1/3.1; `REV-S13-001` 1.0 |
| `FEAT-85` | Rework 4 — 4 vai nghiệp vụ & UX/UI | **Done — Verified (phạm vi P0 Rework 4)** | TR 7.0; `REV-S13-005` 1.0 |
| `FEAT-86` | Rework 5 — 10 yêu cầu phản hồi 2026-12-19 | **Done — Verified (phạm vi Rework 5)** | TR 8.1; `REV-S13-006` 1.0 |
| `FEAT-87` | Follow-up 5 — Context Continuity & Minimal Actions | **Done — Verified** (`BUG-809` Medium backlog) | TR 8.11 §30; `REV-S13-011` 1.0 |
| `FEAT-76` | Kho lạnh/shelf-life/cận hạn nâng cao | **Blocked — chưa cam kết** (chờ phê duyệt `CONF-S13-003`) | `CONF-S13-004` §2.2 |

---

## 4. QC / QA nguồn và số liệu kiểm chứng

### 4.1. Nguồn QA
- **Một TR canonical duy nhất:** [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) bản **8.11 §30** (giữ lịch sử 1.0–8.10/§1–§29; không có TR thứ hai; mọi Fail/Blocked giữ nguyên trong lịch sử).
- **TP canonical:** [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.10 §24**.
- **Ảnh nghiệm thu:** ảnh mới 100% từng đợt, nhúng trong TR; không tái sử dụng/sửa ảnh cũ:
  - `evidence/rework-2026-12-15/` 217 file (196 PNG); `rework2-2026-12-16/` 212 (209 PNG); `rework4-2026-12-18/` 699 (678 PNG); `rework5-2026-12-19/` 148 (140 PNG); `rework5-fix1-2026-12-19/` 157 (149 PNG); `followup2-2026-12-21/` 179 PNG.
  - `followup3-2026-12-21/` 21 (13 PNG + 8 dữ liệu, cross-dir md5 0); `followup4-2026-12-21/` 313 (285 PNG); `followup4d-2026-12-21/` 391 (364 PNG; deviation 76 md5 trùng thư mục 8.7 do màn không đổi — ghi rõ ở `REV-S13-010` §5); `followup4e-2026-12-21/` 26 (6 PNG + 20 dữ liệu, cross-dir md5 0).
  - `followup5-2026-12-21/` 64 (50 PNG + 14 dữ liệu, cross-dir md5 0); `followup5b-2026-12-21/` 89 (**65 PNG + 24 dữ liệu**, cross-dir md5 overlap **0** với 2.582 file cũ, 0 file cũ sửa, 65/65 ảnh nhúng §30, secret/PII 0).
- **Một số thư mục lịch sử khác** (`aging-fix`, `diagnosis`, `full-flow-ui-v2`, `scope-delta`...) giữ nguyên trong `evidence/`; không dùng làm ảnh nghiệm thu hiện hành.

### 4.2. AC cam kết — trạng thái QA

| Nhóm AC | Tổng | Kết quả QA | Ghi chú |
| :--- | :---: | :--- | :--- |
| `CONF-S13-001` (v1.0, lịch sử) | 23 | P0 Pass tại TR 2.1 (31 Pass/0 Fail/13 Not Run cấp AC); sau bị thay bởi Rework 4/5 | Không kế thừa Pass cho phạm vi mới; giữ lịch sử |
| `CONF-S13-004` — Rework 4 | 24 (20 P0 + 4 P1) | **P0 20/20 Pass** (`TR-S13-001` 7.0); **P1 4 Not Run khung** (`AC-S13-004-15,21,22,23`) | P0 là phạm vi gate PASS P0 (`REV-S13-005`); P1 ghi rõ backlog/Not Run, không Pass khống |
| `CONF-S13-005` — Rework 5 | 12 | **12/12 Pass** (`TR-S13-001` 8.1 §19) | 12 flow/183 bước: 179 Pass/0 Fail/2 Blocked/2 Not Run (platform credential) |
| `CONF-S13-006` — Follow-up 5 (`FEAT-87`) | 8 | **8/8 Pass** (`TR-S13-001` 8.11 §30) | Các tiểu mục Not Run ghi rõ: real cross-tenant T2, `Q-F87-04`, attendance `mpy/mpm`, catalog `system`, P2, backend ngoài catalog |

### 4.3. Kiểm chứng kỹ thuật khác
- **Backend PostgreSQL + Redis thật (không H2/mock):** v1.0 21–25 test (TR 2.1/4.4); Rework 4 Rework 5 ghi nhận 39 test inventory (TR 7.0) và 93 test = inventory 49 + auth 36 + doctpl 8 (TR 8.1/`REV-S13-006`); follow-up 5B QA tự chạy lại `mvn -f plugins/pom.xml -pl catalog test` **4/0/0/0** (DB test riêng `openerp_test_s13_5b_catalog`, Redis DB 1, `CatalogRelationFilterIntegrationTest`). Không chạy lại toàn bộ suite ngoài catalog ở đợt 8.11 — ghi rõ.
- **Build/static:** `npm run web:build` EXIT 0 (10/10 module bundle), `npm run inventory:ui:build` EXIT 0, `npm run i18n:check` EXIT 0; 0 `.spec.ts`, 0 inline template, 0 emoji, 0 raw key thiếu (inventory vi/en 1116/1116 parity, public mirror khớp), static copy kỹ thuật 0 hit.
- **Dual-Mode:** Desktop `1440×1000` (thêm `1366×768`, `1024×800`, low `911×433`, rail `840×700`) + Mobile **Ionic emulation** `390×844` (`isMobile/hasTouch`, thêm `375×812`); `overflow=0`, touch target `≥40px`, 0 `console.error` ứng dụng (trừ baseline `/api/v1/employee/me` 404 và 403 forbidden có chủ đích đã phân loại).
- **Static cache (BUG-789):** served `/index.html` `no-cache`, root hashed `styles-7HG2JV2N.css` `public, max-age=31536000, immutable`, `/modules/*/main.js` + `styles.css` `no-cache`, token `eb0ffb0ef2dfea89`, 10/10 module `main.js` served==local.

### 4.4. Not Run / Blocked — phân loại committed AC hay ngoài phạm vi

| Hạng mục Not Run/Blocked | Có phải AC cam kết? | Đánh giá |
| :--- | :--- | :--- |
| **Mobile Ionic native app** (`inventory-m-*`, camera QR, offline) | **Không** — P2 theo `CONF-S13-004` §2.2; Sprint 13 scope UI web/module host; QA dùng Ionic device **emulation `390×844`** (đúng yêu cầu DoD cho UI) | Hợp lệ; không phải Pass khống — ghi limitation/backlog |
| Platform `/platform/*` (thiếu credential platform-admin) | Không — ngoài sprint 13/tenant scope; ghi `Blocked` ở QA Rework 5 | Limitation môi trường; không phải AC cam kết |
| Real cross-tenant T2 (chỉ 1 tenant; kiểm cross-user thật + key tenant khác giả lập) | Không — AC-S13-006-02 kiểm scoped key/cross-user/forbidden; T2 thật ghi Not Run | Limitation; đã cover bằng key isolation + backend RLS tests |
| Attendance `mpy/mpm` (admin 0 bản ghi, V1–V4 403); catalog scope `system` (403 platform) | Không — tiểu mục P1-A của `AC-S13-006-07`; P1-A còn lại Pass | Limitation dữ liệu/quyền fixture |
| P1 `AC-S13-004-15,21,22,23` (reservation UI, notification/KPI, workflow mở rộng, form động/in ấn) | **P1 khung, Not Run** theo `CONF-S13-004` §4.3 — gate Rework 4 chỉ PASS P0 | Ghi rõ ở mục 6; nếu Chủ dự án muốn tính P1 là cam kết bắt buộc thì cần mở lại (xem mục 8) |
| P2: organization/form/workflow URL state, in-app-notification, office-webapp, legacy localStorage keys, recent/presets, server preference, kiosk runtime | Không — P2/backlog theo `CONF-S13-006` / follow-up 5 | Limitation/backlog |
| Backend suite ngoài catalog ở 8.11; platform kiosk runtime; OBS-9 `PublicFormPageResource` hardcode `/modules/form/styles.css` | Không — không đổi backend ngoài catalog ở 5B; OBS-9 theo dõi (client mới `no-cache`, client cũ hard-refresh 1 lần) | Ghi rõ limitation |
| Production deployment thật | Không phải điều kiện QA; workspace chỉ có stack local/SME 4 container | Điều kiện bàn giao production ở mục 8.3 |

---

## 5. Đối soát DoD Gate theo `.agents/rules/core_sdlc.md` §4

| Điều kiện DoD | Thực tế (nguồn) | Kết luận |
| :--- | :--- | :---: |
| 1. Không có Critical/High khác Done (kể cả Blocked/Deferred/task con cam kết) | 189 item: 177 Done/Verified; 0 Critical/High mở; 12 chưa Done đều Medium/Low backlog/blocked (không cam kết) — mục 3 & 6 | **Đạt** |
| 2. Một TR canonical duy nhất trong `08_testing/`: giữ ID, version/lịch sử, test end-to-end, toàn bộ ảnh nhúng, không report thứ hai | 1 file `01_TR-S13-001_inventory_acceptance.md` **8.11 §30** (giữ 1.0–8.10); file còn lại là `01_TP-S13-001`; 65/65 ảnh 8.11 + ảnh các đợt nhúng TR; không TR thứ hai | **Đạt** |
| 3. AC cam kết đã QA Pass: backend tests/suite PostgreSQL/Redis thật; Desktop + Ionic emulation cho UI; build/static không thay browser QA | Rework 4 P0 20/20 Pass (TR 7.0); Rework 5 12/12 Pass (TR 8.1); FEAT-87 8/8 Pass (TR 8.11); backend PG/Redis thật (21/25 → 39 → 93 test; catalog 4/4 đợt 8.11); Desktop + Mobile Ionic emulation `390×844` thật; build/static + browser QA tách riêng | **Đạt** (P1 4 Not Run khung ghi rõ) |
| 4. Not Run/Blocked/thiếu ảnh-log/baseline chưa rõ không đánh Pass; N/A có lý do/reviewer, không bỏ kiểm tra bắt buộc | Not Run/Blocked được liệt kê mục 4.4 kèm lý do; cấp AC không có Not Run (Rework 4 P1 4 Not Run khung ngoài P0 gate; FEAT-87 8/8 Pass, tiểu mục ghi rõ); baseline/commands/evidence đầy đủ mỗi đợt | **Đạt** |
| 5. Medium/Low còn lại có lý do, owner, đích cụ thể; chưa có sprint tiếp thì bảng backlog tại review sprint nguồn | 12 item Medium/Low + OBS/P2 liệt kê **bảng rollover mục 6** (owner + đích `follow-up 6/backlog`; `docs/sprints/` hiện chỉ có đến Sprint 22, **chưa có Sprint 23/kế tiếp**) | **Đạt** (bảng rollover tại biên bản này) |
| 6. User guide có ảnh, deployment/developer guides liên quan đồng bộ; link/truy vết đủ | User guide **3.5** (ảnh §3C/§3D mới + ảnh lịch sử), deployment **0.9** (§11), developer **0.9** (§8.9), reading guide **4.4**; `check-docs.mjs` 0 lỗi (số liệu ghi ở mục 10) | **Đạt** |
| 7. Review ghi số item thực tế, QA nguồn, quyết định PM và xác nhận khách hàng riêng biệt | Biên bản này: mục 3 (số item), mục 4 (QA nguồn), mục 8.1 (Owner acceptance **Accepted 2026-12-22**, nguyên văn "đóng và tạp pr đi"), mục 9 (PM DoD Đạt / Owner Accepted / independent reviewer Pending tách riêng) | **Đạt** |
| 8. Chỉ ghi `Closed` sau xác nhận nghiệm thu khách hàng; PM đủ DoD dùng `Ready for Closure` | PM DoD Đạt (0.1/0.2) → Chủ dự án/khách hàng xác nhận nghiệm thu **Accepted 2026-12-22** (§8.1) → PM ghi **`Closed` 2026-12-22**; independent reviewer **Pending** ghi chú riêng | **Đạt — `Closed` (Owner acceptance 2026-12-22)** |

**Kết luận DoD:** **ĐẠT — Sprint 13 `Closed` ngày 2026-12-22** (Owner acceptance Accepted 2026-12-22 tại §8.1; independent reviewer Pending ghi chú riêng; backlog rollover giữ nguyên mục 6).

---

## 6. Bảng backlog rollover Sprint 13 (chưa có Sprint 23/kế tiếp → backlog tại biên bản nguồn này)

> Căn cứ `core_sdlc.md` §4 + `agent_pm.md` §2/§3: Medium/Low chưa xong phải ghi rõ lý do, owner nhận và đích cụ thể; chưa có sprint kế tiếp thì lập bảng backlog tại review sprint nguồn. Khi mở Sprint kế tiếp (nếu có), PM tách/ghi nhận các mục này trước khi phân công; ID giữ nguyên, không tạo trùng.

| ID / hạng mục | Mức | Lý do / hiện trạng | Owner nhận | Đích cụ thể | Trạng thái |
| :--- | :---: | :--- | :--- | :--- | :--- |
| [BUG-809](../07_items/BUG-809_settings_apps_inventory_root_push_and_back_loop.md) | Medium | Root `/settings/apps/inventory` (+ trailing slash) với memory còn replace+push (+2), 2 request overview, Back kẹt home; workaround `/apps/inventory` hoặc `/settings/apps/inventory/home`; không phải route menu | `sdlc-developer` | **Follow-up 6 / backlog** (root `inventory-plugin-shell` + Core host route) | **Open — backlog** |
| [BUG-799](../07_items/BUG-799_filter_tab_state_not_url_driven.md) | Medium | Search Employee/Workflow/Form và tab Organization/Workflow/Form chưa đồng bộ URL (pre-existing, ngoài scope follow-up 4/5) | `sdlc-developer` | **Follow-up 6 / backlog** | **Open — backlog** |
| [BUG-788](../07_items/BUG-788_inventory_policy_wheel_scroll_chaining.md) | Medium | OBS-8: wheel scroll chaining tại inventory policy (pre-existing; có workaround) | `sdlc-developer` | **Follow-up 6 / backlog** | **To Do — backlog** |
| [BUG-377](../07_items/BUG-377_inventory_mobile_touch_labels_and_button_font.md) | Medium | Phần plugin đạt (`under40Count=0`, `untaggedCount=0`, label có `#id`); còn font nút Core "Thu gọn menu" 16px (C1) | Core/shared UI owner | **Follow-up 6 / backlog Core/shared UI** | **Deferred — backlog** |
| [TASK-685](../07_items/TASK-685_blocked_iam_user_directory_contract.md) | Medium | Chờ Core/IAM cung cấp contract đọc danh mục user cho user-picker mở kỳ (P1/DEP); P0 có fallback không nhập UUID, actor filter chỉ API | Core/IAM owner | **Follow-up 6 / backlog** | **Blocked — rollover backlog** |
| [TASK-680](../07_items/TASK-680_backlog_document_template_footer.md) | Low | Core/shared: footer document-template (backlog từ scope delta; ngoài `CONF-S13-004`) | Core/shared owner | **Follow-up 6 / backlog** | **Backlog** |
| [TASK-681](../07_items/TASK-681_backlog_shared_toast.md) | Low | Core/shared: toast (backlog) | Core/shared owner | **Follow-up 6 / backlog** | **Backlog** |
| [TASK-682](../07_items/TASK-682_backlog_keyboard_table_fallback.md) | Low | Core/shared table: keyboard fallback (backlog) | Core/shared owner | **Follow-up 6 / backlog** | **Backlog** |
| [FEAT-76](../07_items/FEAT-76_inventory_cold_chain_shelf_life.md) + [TASK-676](../07_items/TASK-676_inventory_cold_chain_db_api.md) / [TASK-677](../07_items/TASK-677_inventory_cold_chain_ui.md) / [TASK-678](../07_items/TASK-678_inventory_expiry_scan_notification.md) | Medium (chưa cam kết) | Kho lạnh/shelf-life/cận hạn nâng cao — chờ Chủ dự án/khách hàng phê duyệt `CONF-S13-003` 1.0 (chưa duyệt); **không thuộc phạm vi cam kết Sprint 13** | PM/BA (xin approval) | **Pending approval → Follow-up 6/backlog** khi được duyệt | **Blocked — chưa cam kết** |
| OBS-9 — `PublicFormPageResource.java` hardcode `/modules/form/styles.css` không query | OBS (không phải bug sản phẩm) | Backend bootstrap public form chưa versioned; `/modules/**` đã `no-cache`, client cũ hard-refresh 1 lần; SPA public form đã versioned | `sdlc-developer` | **Follow-up 6 / backlog** | Theo dõi (REV-S13-009) |
| P1 `AC-S13-004-15,21,22,23` (reservation UI, notification/KPI, workflow mở rộng, form động/in ấn) | P1 (Not Run khung) | Theo `CONF-S13-004` §4.3: P1 khung, phụ thuộc scheduler/workflow/form/document-template; không Pass khống | PM + module liên quan | **Backlog P1 (follow-up 6/backlog)** — cần quyết định phạm vi ở sprint sau | Not Run khung |
| P2 follow-up 5: organization/form/workflow URL state, in-app-notification, office-webapp, legacy localStorage keys, recent/presets, mobile Ionic native, server preference | P2 | Ngoài scope `CONF-S13-006`/DES-UI-S13-005; mobile Ionic native là P2 từ `CONF-S13-004` §2.2 | PM / Core/shared | **Backlog P2 (follow-up 6/backlog)** | Not Run / backlog |

**Không còn item Critical/High nào trong backlog rollover.**

---

## 7. Giới hạn / Not Run còn lại (không phải lỗi chặn)

- **Môi trường:** QA chạy trên stack local/SME 4 container (`http://localhost:8080`) với tenant `qa-s22-demo`; chưa có môi trường staging/production riêng. Platform `/platform/*`, kiosk runtime, attendance `mpy/mpm`, catalog scope `system` Not Run do thiếu credential/quyền/dữ liệu fixture (ghi rõ trong TR 8.1/8.9/8.11).
- **Real cross-tenant T2:** chỉ có 1 tenant thật trong môi trường; đã kiểm cross-user thật + key tenant khác giả lập + backend RLS tests; real T2 ghi Not Run.
- **Backend suite:** đợt 8.11 chỉ chạy lại catalog 4/4 PG/Redis thật (5B chỉ sửa catalog backend + frontend store/route); các suite khác không re-run — dựa vào kết quả Rework 4/5 (39/93 test) và Rework 4C (21/21 combined).
- **Local web `dist` khác bundle served** về CSS/token do Tailwind scan `.tmp`/docs; artifact QA là bundle served (10/10 module `main.js` served==local; CSS served chứa đủ utility mới); token local khác served — đã ghi rõ trong handoff/REV.
- **Hình thức `Closed`:** các gate từ 2026-12-16 là Owner-directed; **xác nhận nghiệm thu Chủ dự án/khách hàng ghi ngày 2026-12-22 tại §8.1** (nguyên văn tương tác trong phiên chính, điều phối viên chuyển tiếp); **chưa có chữ ký của reviewer độc lập** — nếu cần nghiệm thu độc lập phải chạy lại checklist/review riêng, không suy từ biên bản này.
- **Production:** workspace chỉ triển khai local/SME; chưa deploy production thật.

---

## 8. Xác nhận nghiệm thu, điều kiện sau đóng & bàn giao

### 8.1. Xác nhận nghiệm thu của Chủ dự án/khách hàng — **ACCEPTED 2026-12-22**
- **Ngày xác nhận:** 2026-12-22 (phiên chính). **Người xác nhận:** Chủ dự án/khách hàng (nguồn: chỉ thị trực tiếp trong phiên chính, điều phối viên chuyển tiếp cho PM).
- **Nguyên văn:** > *"đóng và tạp pr đi"*
- **Diễn giải:** đồng ý nghiệm thu và đóng Sprint 13; "tạp pr" hiểu là hoàn tất/chuẩn bị PR bàn giao — PR #176 đã tồn tại cho nhánh `feat/sprint-13-rework4-inventory` → `develop` nên dùng chính PR #176 (không tạo PR trùng); **PM không tự merge** vì chưa có chỉ thị merge riêng.
- **Phạm vi nghiệm thu:** Sprint 13 theo biên bản này bản 0.2 và `TR-S13-001` **8.11 §30** (Rework 4 P0 20/20 Pass; Rework 5 12/12 Pass; `FEAT-87` 8/8 Pass; 0 Critical/High mở; backlog rollover mục 6 giữ nguyên).
- **Tách biệt vai:** PM DoD Gate: **ĐẠT** (mục 5) · Owner acceptance: **Accepted 2026-12-22** (mục này) · independent reviewer: **Pending** — không thay thế xác nhận khách hàng.
- **Ghi nhận của PM:** nguyên văn/ngày do điều phối viên chuyển tiếp từ phiên chính; PM không tự tạo chữ ký hay suy diễn thêm ngoài nội dung trên.

### 8.2. Merge PR #176 vào `develop` (điều kiện sau đóng — chưa merge)
- PR #176 (`min3rd/open-erp#176`) đang **open, mergeable clean**, base `develop`, head `ff1718a7` trước commit closure docs-only (nhánh `feat/sprint-13-rework4-inventory`: **9 commit** trước commit closure docs-only; sau commit closure docs-only là 10 commit); **chưa merge**.
- Cần **Chủ dự án quyết định/chỉ thị merge** (hoặc tự merge trên GitHub); PM không tự merge/force-push/rewrite lịch sử. Sau merge, xác nhận `develop` chứa commit head và CI/build theo quy trình repo.
- Lưu ý phạm vi PR lớn (gộp Rework 4/5 + follow-ups) — nếu Owner muốn tách PR/review độc lập, cần quyết trước khi merge; mặc định hiện tại là merge nguyên nhánh theo chỉ thị coordinator.

### 8.3. Bàn giao production (nếu Chủ dự án yêu cầu triển khai thật)
- Chưa deploy production; cần triển khai theo [Deployment guide](../../../07_deployment_guides/inventory_deployment_guide.md) **0.9** (SME 4 container; cấu hình env/CSP map Esri/Photon; backup trước; migration hiện có `V12.13.0` từ Rework 5 — follow-up 4/5 không có migration mới; verify `/healthz`, ready, cache headers, 10/10 module bundle, smoke sau deploy) và xác nhận môi trường/credential thật. Đây là điều kiện vận hành bàn giao, **không phải lỗi kỹ thuật của Sprint 13**.

---

## 9. Bảng quyết định & xác nhận (tách biệt từng vai)

| Vai trò / quyết định | Kết quả | Người / ngày / nguồn |
| :--- | :--- | :--- |
| QA sign-off (kết quả kiểm thử) | **Pass phạm vi follow-up 5B** — `TR-S13-001` 8.11 §30; QA **không** tự ký thay PM/khách hàng | `sdlc-qa` / 2026-12-22 / TR 8.11 |
| PM DoD Gate (Sprint 13 hiện hành) | **PASS kỹ thuật — `Ready for Closure`** (các gate `REV-S13-005..011` Owner-directed; 0 Critical/High mở; bảng rollover mục 6) | `sdlc-pm` / 2026-12-22 / biên bản này (0.1/0.2) |
| Xác nhận khách hàng/Chủ dự án (nghiệm thu Sprint 13) | **ACCEPTED 2026-12-22** — nguyên văn *"đóng và tạp pr đi"* (phiên chính, điều phối viên chuyển tiếp); phạm vi Sprint 13 theo biên bản 0.2/`TR-S13-001` 8.11 §30 | Chủ dự án (phiên chính) / 2026-12-22 / §8.1 |
| Reviewer độc lập | **PENDING** (các gate kỹ thuật là Owner-directed + Self-reviewed/QA agent; không có chữ ký người thứ ba) — không thay thế xác nhận khách hàng | — |
| Merge PR #176 vào `develop` | **PENDING** — PR open, mergeable clean, head `ff1718a7` trước commit closure docs-only; chưa merge, chờ chỉ thị merge riêng | Chủ dự án/PM theo chỉ thị |
| Sprint closure (`Closed`) | **CLOSED 2026-12-22** — Owner acceptance Accepted 2026-12-22 (§8.1) + PM DoD Đạt | `sdlc-pm` / 2026-12-22 / biên bản này 0.3 |
| Triển khai production | **Chưa thực hiện** (workspace local/SME) | Theo mục 8.3 nếu Owner yêu cầu |

---

## 10. Kiểm chứng tài liệu & lịch sử phiên bản

- **Check-docs:** chạy lại sau cập nhật biên bản + 49 item reconciliation + reading guide/logs: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` → **EXIT 0**, `markdownFiles=307`, `checkedLinks=6455`, `checkedItems=922`, `checkedDocumentIds=243`, `errors=[]`.
- **Không thay đổi code/DB/nginx** trong đợt đánh giá/đóng Sprint này; chỉ docs → item reconciliation (49 file), tạo `sprint_review.md` (0.1 → 0.3), cập nhật reading guide 4.4/work log/changelog/task board; không chạy lại QA/code.

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-22 | `sdlc-pm` | Lập biên bản tổng kết nghiệm thu Sprint 13 theo `core_sdlc.md` §4: đối soát 189 item (177 Done/Verified; 12 Medium/Low backlog/blocked; 0 Critical/High mở), 49 file lịch sử reconciled có nguồn; QA canonical 8.11 §30; gates REV-S13-001..011; bảng rollover; quyết định **Ready for Closure — chưa Closed**; khách hàng/reviewer **Pending**; điều kiện còn lại: xác nhận khách hàng + merge PR #176 (+ production nếu yêu cầu) | **Ready for Closure — PM DoD đạt; khách hàng Pending; chưa Closed** |
| 0.2 | 2026-12-22 | `sdlc-pm` | Đính chính sau rà soát coordinator: khôi phục severity **High** cho 2 file bị `****` khi reconciliation (`BUG-341` — build-blocker lịch sử; `TASK-792` — theo BUG-790..793); quét lại 189 item file không còn dòng mất severity (175 dòng Severity + 13 checklist + `FEAT-85` bảng riêng); `check-docs` EXIT 0; commit docs-only correction `ff1718a7` sau `fff462f3`; không đổi code/QA | **Ready for Closure — PM DoD đạt; khách hàng Pending; chưa Closed** |
| 0.3 | 2026-12-22 | `sdlc-pm` | Ghi nhận **xác nhận nghiệm thu Chủ dự án/khách hàng ngày 2026-12-22** (phiên chính, điều phối viên chuyển tiếp; nguyên văn *"đóng và tạp pr đi"*; phạm vi Sprint 13 theo biên bản 0.2/`TR-S13-001` 8.11 §30); tách rõ PM DoD Gate ĐẠT / Owner acceptance Accepted 2026-12-22 / independent reviewer Pending; cập nhật trạng thái Sprint Review **`Closed` (2026-12-22 — Owner acceptance; 0 Critical/High mở; backlog rollover giữ nguyên)**; checklist DoD 1–8 đủ bằng chứng; PR #176 open/mergeable clean head `ff1718a7` trước commit closure docs-only — **không tự merge**, chờ chỉ thị merge riêng; cập nhật reading guide 4.4/work log/changelog/task board; `check-docs` EXIT 0 | **Closed (2026-12-22 — Owner acceptance; independent reviewer Pending)** |
