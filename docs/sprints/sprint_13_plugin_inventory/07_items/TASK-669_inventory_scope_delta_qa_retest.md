# [TASK-669] QA retest scope delta AC-24..AC-28 trong một TR canonical

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-669 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **High** / **Done** — TR-S13-001 4.5 (một TR canonical, giữ 1.0..4.4): 41/41 bước browser Pass, backend 26/0/0, API/IAM 18 Pass/0 Fail/3 Blocked; AC-25 Blocked ghi rõ, không sign-off |
| Reporter / owner-agent | PM / `sdlc-qa` |
| AC / dependency | `CONF-S13-002` AC-24..AC-28 · `DES-UI-S13-001` 0.6 · TR-S13-001 4.4 (baseline) |

## 1. Nhiệm vụ
- Chạy lại các luồng FL-01/03/04/05/06/07/08/10 theo baseline mới (working tree sau code), **Dual-Mode** Desktop 1440×1000 + Mobile emulation 390×844.
- Kiểm chứng từng AC mới: ngữ cảnh kho + `?warehouse` sống F5/Back; nhiều vai thật (TASK-668); 0 UUID thô/0 raw ISO + stepper `?step=`; toast vị trí mới không chắn footer; SKU picker chọn được từ danh mục.
- Chụp **before/after cùng viewport** cho mỗi cải tiến; nhúng toàn bộ ảnh vào **duy nhất** `01_TR-S13-001_inventory_acceptance.md`, tăng version (4.4 → bản mới), giữ lịch sử 1.0..4.4; KHÔNG tạo TR thứ hai, KHÔNG tách ảnh ra ngoài TR.
- Tiêu chí: 0 console.error, `scrollWidth <= innerWidth`, touch plugin-owned >=40px trên mobile, 0 emoji/raw key, 0 `.spec.ts`; backend JUnit/RestAssured PG/Redis thật vẫn Pass nếu backend đổi.

## 2. Điều kiện Done
- TR bản mới có verdict theo kết quả thật; 0 Critical/High mở mới; PM đối soát DoD. QA không tự ký thay PM/khách hàng.

## 2. Kết quả kiểm chứng QA (2026-12-16, TR-S13-001 **4.5**)

- **TR canonical duy nhất:** `docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md` tăng 4.4 → **4.5**, giữ nguyên lịch sử 1.0..4.4; không file TR thứ hai. Section mới §10 nhúng **41 ảnh after** (`08_testing/evidence/scope-delta-2026-12-16/`) + **12 ảnh before** (`rework2-2026-12-16/`, historical) cùng viewport/route.
- **Baseline thật:** HEAD `453e9017` + working tree scope delta (không commit/push); backend redeploy PID **13328** sau khi stop PID 14092 (verify command line) — health 200, login 200, `to_warehouse_name` có thật; served `main.js` md5 `09fbaa1cc03b6f9648777bdbdb7cbbeb`, `styles.css` `f2cb46c53a157ca78c6661971441cf6a` = source. Postgres/Redis/web :4200/CDP :9223 không restart/reset.
- **Backend:** 26 test / 0 fail / 0 error trên PG/Redis thật; static/i18n 358/358; API/IAM 18 Pass / 0 Fail / 3 Blocked (log `.tmp/s13-scope-delta-*`).
- **Dual-Mode browser:** `scripts/qa/inventory-scope-delta-browser.mjs flows` → **41 bước / 41 Pass / 0 Fail** (Desktop 1440×1000 + Mobile 390×844 + 1 lượt en). Mọi bước: `console.error=0`, `overflowPx=0`, 0 ID trùng, 0 raw key, 0 emoji.
- **Verdict từng AC:** AC-24 **Pass**; AC-25 **Blocked** (owner Core/IAM — thiếu role nghiệp vụ; không fake); AC-26(a/b/c/d) **Pass**; AC-27 **Pass** (TTL đo 6048/6016 ms; warning-live **Not Run**); AC-28 **Pass**.
- **Item High/Critical còn mở:** `TASK-669` (chính nó, chờ PM đóng), `BUG-379`, `BUG-380`, `BUG-382`, `TASK-667` ở trạng thái "QA verified, chờ PM"; `TASK-666` High Blocked/environment. → QA **không sign-off**, không đóng Sprint; khách hàng/reviewer độc lập Pending.
- QA không sửa code/CONF/DES/reading guide/guide; seed fixture user ghi rõ trong `.tmp/s13-scope-delta-api.log`; không commit/push.

## 3. Kết quả kiểm chứng QA bổ sung (2026-12-16, TR-S13-001 **4.6** — full-flow v2 đa vai)

- **Script/lệnh:** `node scripts/qa/inventory-fullflow-v2.mjs flows` (một lần cho 10 luồng × 2 mode); fresh pending fixtures seed qua API document có chủ (`scripts/qa/inventory-fullflow-v2.mjs` → `.tmp/s13-fullflow-v2-seed.json`). Log `.tmp/s13-fullflow-v2-run3.log`, kết quả `.tmp/s13-fullflow-v2-results.json`. Ảnh nguồn `08_testing/evidence/full-flow-ui-v2-2026-12-16/` (chỉ source images, nhúng trong TR §11).
- **Baseline không đổi bundle:** HEAD `453e9017`, served `main.js` md5 `09fbaa1c…`, `styles.css` `f2cb46c5…` = source; backend `:8088` PID 13328, PG `openerp_qa_s13` + Redis thật, web `:4200`, CDP `:9223`; 0 `.spec.ts`, 0 H2. Không backend change → không chạy lại JUnit (đã 26/0/0 ở 4.5).
- **10 luồng end-to-end theo đúng vai DES 0.6 §14.6:** FL-01 Quản trị kho, FL-02..06 Thủ kho (riêng FL-06 approve = **Checker thật**), FL-07 Quản trị kho tạo / **Checker thật** unlock, FL-08..10 Kế toán. Topbar ảnh hiện đúng email + RBAC role của từng vai.
- **Verdict kiểm chứng:** xem TR-S13-001 4.6 §11 (bảng AC mapping, expected/actual/verdict từng flow, role/user evidence, bug list, giới hạn). QA không tự ký PM/khách hàng; không đóng Sprint khi còn item High mở.

## 4. Ghi nhận TR-S13-001 **4.7** — retest BUG-383 (2026-12-16)

- Cùng **một TR canonical** `01_TR-S13-001_inventory_acceptance.md` tăng 4.6 → **4.7**, giữ nguyên 1.0..4.6 (kể cả 2 bước Fail duplicate-ID của 4.6); **không TR thứ hai**, không ảnh rời TR. §11.9 bổ sung baseline/md5/commands, permission before/after + JWT, expected/actual, 16 ảnh after nhúng.
- Thực thi 2 PM decision: rebuild artifact (package EXIT 0) + restart cùng jar QA env → served `main.js` md5 `e512169d…` ≠ `09fbaa1c…` = source (`rowKeyFields`); IAM REST grant duy nhất `inventory:warehouse:read` cho Checker (6→7)/Accountant (5→6), Staff 9 giữ, seed 49/49 Pass, SoD nguyên vẹn.
- Kết quả: Aging 20+70 dòng × Desktop/Mobile **4/4 Pass** (`rowCount==unique`, 0 duplicate `#id`, 185/185 & 635/635 ID duy nhất, 0 console.error — hết 403 warehouses, overflow=0, 0 emoji/raw key); XNT `<sku_id>` + warehouse/stock/receipt giữ ID; FL-06 (Checker) 6/6 + FL-03 (Thủ kho) 6/6 Pass; static 358/358. BUG-383 **Verified/Done**; ảnh `08_testing/evidence/aging-fix-2026-12-16/` (4 aging + `sod-flows/` 12).
- Trạng thái item giữ **Done** (bản 4.7 là bổ sung retest, không mở scope). Không sign-off/đóng Sprint: còn `TASK-666` High Blocked/environment + reviewer/khách hàng Pending. QA không sửa code/CONF/DES/guide, không commit/push.
