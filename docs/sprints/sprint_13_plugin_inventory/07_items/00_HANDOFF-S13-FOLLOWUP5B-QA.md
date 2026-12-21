# [HANDOFF-S13-FOLLOWUP5B-QA] Work order PM → `sdlc-qa` — Retest follow-up 5B (`BUG-803..808`) trên bundle 5B, TR canonical 8.10 → 8.11 §30, evidence mới

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP5B-QA / 0.1 / **Issued — Ready for `sdlc-qa`** (Dev 5B đã bàn giao 0.2 + deploy bản chốt) |
| Ngày / owner / người giao | 2026-12-22 / `sdlc-pm` → `sdlc-qa` |
| Input hiện hành | [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) (Fail — 203 check 188 Pass/15 Fail; 6 bug `BUG-803..808`) · [TP-S13-001 5.9 §23](../08_testing/01_TP-S13-001_inventory_test_plan.md) · [HANDOFF-S13-FOLLOWUP5B-DEV](./00_HANDOFF-S13-FOLLOWUP5B-DEV.md) **0.2 Delivery** · `BUG-803`, `BUG-804`, `BUG-805`, `BUG-806`, `BUG-807`, `BUG-808` · [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md) · [TASK-797](./TASK-797_qa_followup5_context_continuity_e2e.md) · [DES-UI-S13-005](../06_designs/ui/05_DES-UI-S13-005_context_continuity_minimal_actions.md) 0.1 · [CONF-S13-006](../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) |
| Baseline / môi trường | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C+4E+5+5B chưa commit; 4 container healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), `/healthz` 200, backend ready 200; **served `/index.html` md5 `653fefec6870a22d12389fa82987ec85`, token `eb0ffb0ef2dfea89`**, 10/10 module `main.js` served==local: catalog **`a98c19ea3a5451b2a19b956fe0a2ff3c`**, attendance **`5c4b015912e5ca21e1a233bc643b2792`**, inventory **`a24c7320d87bd2f2389b4a4dc727f75f`**; cache BUG-789 intact; backend đã rebuild/redeploy (BUG-806), DB/Redis/volume giữ nguyên |
| depends_on / blocks | depends: Dev 5B delivery `HANDOFF-S13-FOLLOWUP5B-DEV` 0.2; blocks: PM gate `REV-S13-011` + delivery gộp follow-up 3+4+5 commit/push/PR #176 |

## 1. Mục tiêu

QA retest thật 6 bug `BUG-803..808` trên bundle served 5B + chạy lại đầy đủ regression follow-up 5 (không chỉ smoke), cập nhật **một TR canonical duy nhất** `TR-S13-001` 8.10 → **8.11** (§30, giữ §29 8.10 Fail làm lịch sử), evidence **mới 100%** tại `08_testing/evidence/followup5b-2026-12-21/` (không sửa/copy evidence cũ, cross-dir md5 overlap 0), TP 5.9 → 5.10 nếu thêm test case, cập nhật `BUG-803..808`, `FEAT-87`, `TASK-797`, `TASK-796` nếu cần; check-docs 0 lỗi. **Không Pass khống**; P2/Not Run ghi rõ.

**Không sửa code/config/nginx/loader/DB schema; không commit/push; không reset/xóa DB/Redis/volume/container; không in credential/JWT/token/password/email PII vào TR/evidence/log; không tái sử dụng/sửa ảnh cũ; không tạo TR thứ hai.** Được tạo additive fixture QA (kho/phiếu/chứng từ) nếu cần, ghi rõ write; ưu tiên fixture QA local hiện có.

## 2. Phạm vi retest bắt buộc

### A. `BUG-803..808` (trên bundle served 5B)
- **`BUG-803` High:** `/apps/inventory` bare + `/apps/inventory/` (cả `/settings/apps/inventory` nếu áp dụng) với memory `QA4-W1`, ALL và không memory: URL cuối `?warehouse=QA4-W1` (hoặc không param khi ALL/trống), hydrate **replace** (0 push, history +1), **1 request** overview scoped A, Back về trang trước (`/account/detail`), không loop; giữ chip/picker A, drawer prefill A; control `/apps/inventory/home` giữ đạt; regression các entry khác.
- **`BUG-806` High:** API `GET /api/v1/catalog/types/COMMUNE/items?relation_type=HIERARCHY|CLASSIFICATION|ALLOCATION|CUSTOM` (kèm `status`, paging) → **200** đúng envelope + dữ liệu; giá trị sai → **400** đúng 4 khuôn mẫu (không 500, không hardcode tiếng Việt); UI catalog relation filter tải danh sách, 0 response 500/console error; URL/memory `relation_type` giữ đạt; chạy/ghi nhận backend test PG/Redis thật do Dev thêm (không H2/mock).
- **`BUG-804` Medium:** envelope 3076 B → bỏ qua, fallback `Tất cả kho`, 0 console.error; chọn `QA4-W2` ghi đè envelope sạch; section `evil`/field lạ bị loại; corrupt/v2/unsafe/blocked giữ đạt.
- **`BUG-805` Medium:** scan ALL 6 kết quả cùng mã `QA4-B1` → 6 `id` duy nhất có kho/dòng, không trùng DOM, `track` unique; click `#...-<warehouse>` điều hướng đúng kho; giữ ID các control đã chốt.
- **`BUG-807` Medium:** memory `tab=requests` (và `my-timesheet` sau kiosk) → mở `/settings/apps/attendance` hydrate tab nhớ bằng **replace** (0 push), F5 giữ, không ghi đè memory; localStorage trống → `self`; deep link thắng; kiosk không đọc/ghi memory.
- **`BUG-808` Medium:** memory `{filter:COMMUNE,status:INACTIVE,relation_type:HIERARCHY,view:tree}` → mở `/settings/apps/catalog` và `/all/-/100/1/-/list` hydrate URL `COMMUNE/...?status=...&relation_type=...&view=...` bằng **replace** (0 push) trước khi tải dữ liệu; control/URL khớp; deep link thắng + cập nhật memory; query-only edits/click type không gãy (đối chứng).

### B. Regression đầy đủ follow-up 5 (không chỉ smoke)
- Chạy lại các kịch bản P0 chính (`p0-main`/E2E chọn kho A một lần → nhập kho/lưu-ghi sổ → 14 màn → F5/Back/Forward → rời module → logout-login UI thật vẫn A), `screens-v1`, `forbidden-branch` (memory forbidden fallback), `smart-defaults-continue`, `home-scan-row`, `url-first-security`, `entry-legacy-apps`, `mobile-dyad`; P1-A (attendance/catalog/document-template/employee), P1-B (`/settings/modules`, `/settings/sample-records`, XNT `from`/`to`); cross-user/cross-tenant key isolation; localStorage whitelist/≤2048/0 nhạy cảm; before/after metrics `S-F87-01..14` giữ ≥80%; 0 `console.error`/pageerror ngoài baseline đã phân loại (known `/api/v1/employee/me` 404, 403 forbidden fallback có chủ đích).
- Regression follow-up 3/4: cache BUG-789 (`index no-cache`, root hashed `immutable`, modules `no-cache`, `?v=` styles), shared header/filter/form, BUG-791 0 hit, footer `911×433`, rail `840×700`, map Esri/Photon, drawer tab 0 reload, login, mobile `390×844` overflow 0/touch ≥40/off-canvas.
- Không đánh `Done — Verified` cho bug nào nếu chưa pass thật; nếu còn lỗi, ghi thực tế + tạo BUG mới (PM đã reserve tiếp từ `BUG-809`; không tái sử dụng ID).

### C. Evidence & tài liệu
- Evidence **mới** `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup5b-2026-12-21/`: PNG mới full viewport + JSON/TXT số đo/network/history/localStorage/backend test; **cross-dir md5 overlap = 0** với toàn bộ thư mục cũ (kể cả `followup5-2026-12-21/`); 0 file evidence cũ bị sửa; 0 credential/PII (che token cache-bust; fixture email mask như 8.10).
- Cập nhật **một TR canonical** `TR-S13-001` 8.10 → **8.11** tại chỗ: thêm **§30**, giữ §29 8.10 Fail + toàn bộ lịch sử 1.0–8.10/§1–§29; cập nhật title/metadata/banner đầu TR nêu **"Ảnh nghiệm thu mới nhất đợt follow-up 5B/TR 8.11 ngày 2026-12-22: §30 — `evidence/followup5b-2026-12-21/` (N ảnh mới)"**, giữ banner 8.10 lịch sử; thêm dòng lịch sử 8.11; nhúng đủ ảnh mới §30; ghi rõ bundle served md5/token/backend test.
- Cập nhật `TP-S13-001` 5.9 → 5.10 (nếu thêm test case); `BUG-803..808` (`Verified — Done` nếu Pass thật; 0 Critical/High mở), `FEAT-87` (`Done — Verified` nếu đủ AC; P2/Not Run ghi rõ), `TASK-797`/`TASK-796` trạng thái QA verdict; `.agents/rules/agent_qa.md` §2.6 nếu cần bổ sung checklist; chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` ghi kết quả; không sửa code/guides/reading guide/logs/REV (PM làm sau); không commit/push.

## 3. Trả về PM

Verdict 8.11 (Pass/Fail/Partial — trung thực), kết quả từng `BUG-803..808` (Pass/Fail + evidence), bảng `AC-S13-006-01..08` Pass/Fail/Not Run, kết quả regression P0/P1/security/forbidden/cache/mobile, backend test PG/Redis thật kết quả, số đo before/after, số PNG + file dữ liệu + folder + cross-dir md5 overlap, check-docs, BUG mới (nếu có), limitation/Not Run và việc PM cần làm tiếp.
