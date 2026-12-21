# [TASK-784] QA — Cập nhật `TR-S13-001` 8.1 → 8.2: sửa lỗi bảng metadata, đưa tài khoản + dữ liệu test lên đầu TR

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-784 / Task QA / Sprint 13 — follow-up 2026-12-21 |
| Severity / trạng thái | **High** (yêu cầu trực tiếp Chủ dự án về khả năng manual test) / **Done — Verified (PM gate `REV-S13-007` 1.0, 2026-12-21)**; phần còn lại `BUG-781` browser retest vẫn **Blocked/Not Run** do Docker Desktop STOPPED — không tuyên bố Verified/Done cho footer fix |
| Owner/agent / reviewer | `sdlc-qa` / `sdlc-pm` gate (`TASK-785`, `REV-S13-007`) |
| Cập nhật / input version | 2026-12-21 / [READ-S13-001](../00_READING_GUIDE.md) 3.3 · [TR-S13-001 **8.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-REWORK5-FOLLOWUP-QA](./00_HANDOFF-S13-REWORK5-FOLLOWUP-QA.md) 0.1 |
| depends_on / blocks / parent | depends: `BUG-781` (Dev build result để ghi trạng thái kiểm chứng footer thật; kết quả Dev thực tế ghi tại TR §21.3/handoff Dev; QA browser retest **Blocked/Not Run** do Docker STOPPED) · parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Phạm vi

- Cập nhật tại chỗ **một** TR canonical `docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md` từ **8.1 → 8.2** (ngày 2026-12-21), giữ nguyên ID, toàn bộ lịch sử 1.0–8.1 và §1–§20; không xóa/sửa kết quả cũ; không tạo TR thứ hai.
- Sửa dòng 6 bảng metadata đầu TR (đang có 4 pipe → 3 ô thay vì 2) cho đúng markdown; quét toàn bộ bảng trong TR và không còn dòng lệch cột.
- Thêm mục đầu tài liệu `## 0. Tài khoản test và dữ liệu test (đọc trước khi test)` ngay sau metadata/trước `## 1. Tóm tắt và verdict`, gồm môi trường/URL/tenant, bảng 6 tài khoản test QA local (email, password QA local, role claim, vai trò, permission chính, userId/roleId nếu cần), fixture nền QA4 + dữ liệu additive Rework 5/FIX1, cách seed lại, cảnh báo repo public/chỉ local QA; giữ §17 làm phụ lục lịch sử.
- Ghi trạng thái kiểm chứng footer follow-up `BUG-781` đúng thực tế (Dev build/static nếu có; browser retest **Blocked/Not Run** do Docker STOPPED — không Pass khống).

## 2. Acceptance Criteria

- Dòng 6 là bảng 2 cột hợp lệ; quét toàn bộ bảng TR báo 0 dòng lệch cột.
- `## 0` xuất hiện trước `## 1`; đủ 6 tài khoản + dữ liệu test + seed note + cảnh báo public repo; không JWT/refresh token/hash/mật khẩu DB.
- Lịch sử phiên bản (§16) có dòng 8.2; thêm mục follow-up cuối TR (ví dụ §21) mô tả thay đổi 8.2 + trạng thái `BUG-781`; verdict 8.1 Pass Rework 5 giữ nguyên, không tuyên bố footer Verified/Done.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` và ghi kết quả thật vào TR §21 (0 lỗi mới).

## 3. Write scope

`08_testing/01_TR-S13-001_inventory_acceptance.md`, file item này, `07_items/00_HANDOFF-S13-REWORK5-FOLLOWUP-QA.md` §5. Không sửa code/rules/template/reading guide/REV/guide/evidence cũ.

## 4. Kết quả thực hiện (2026-12-21) — Done — Verified (PM gate `REV-S13-007` 1.0)

- **Trạng thái:** **Done — Verified (PM gate `REV-S13-007` 1.0, 2026-12-21)**; QA đã hoàn tất toàn bộ phạm vi tài liệu trong write scope; không commit/push. Phần còn lại `BUG-781` browser retest vẫn **Blocked/Not Run** do Docker Desktop STOPPED — không tuyên bố Verified/Done cho footer fix.
- **Follow-up sau PM gate (QA, 2026-12-21):** sửa định dạng bullet **Check-docs** tại TR §21.4 (bỏ backtick thừa cuối câu, viết lại đúng markdown inline code, giữ nguyên nội dung/số liệu) và ghi nhận PM chạy lại check-docs sau cập nhật cuối lúc 08:52 SEAST; QA chạy lại thật lệnh `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` lúc **2026-12-21 08:53 SEAST** → **EXIT 0**, `markdownFiles=236`, `checkedLinks=4513`, `checkedItems=881`, `checkedDocumentIds=194`, `errors=[]` (0 lỗi, khớp số liệu PM 08:52). Không sửa `BUG-781`/reading guide/REV/rules/template/guides/evidence/code; không tạo evidence/ảnh; một TR canonical 8.2.
- **File đã sửa (đúng write scope):** `08_testing/01_TR-S13-001_inventory_acceptance.md` (8.1 → **8.2** tại chỗ, giữ lịch sử 1.0–8.1 và §1–§20; không tạo TR thứ hai), file item này, `07_items/00_HANDOFF-S13-REWORK5-FOLLOWUP-QA.md` (§5). Script/log tạm chỉ trong `.tmp/s13-tr82-*` (không commit). Không sửa code/rules/template/reading guide/REV/guide/BUG-781/evidence cũ.
- **Sửa lỗi định dạng metadata:** dòng 6 bảng 2 cột đang 4 pipe (3 ô) do cuối dòng thừa ` | **8.1** / 2026-12-19 |` → đã gộp version/ngày vào ô giá trị (đúng 2 cột), bổ sung khối **8.2 HIỆN HÀNH (2026-12-21 — xem §21)**, giữ nguyên toàn bộ thông tin lịch sử 8.1/8.0/7.1/7.0 + 1.0–6.0.
- **Quét bảng toàn TR (script `.tmp/s13-tr82-table-scan.mjs`, chạy thật):**
  - Trước sửa: 170 bảng; 1401 dòng dữ liệu; **2 dòng lệch cột** — dòng 6 (3 ô/header 2) và dòng 2351 (§11.9.1, 4 ô/header 2 do `|` thô trong inline code); 3 dòng trống ngắt bảng §16 làm 9 dòng lịch sử nằm ngoài bảng.
  - Đã sửa thêm 2 lỗi thật: escape `\|` ở §11.9.1 (dòng 2351 → 2420, nội dung hiển thị không đổi); bỏ 3 dòng trống ngắt bảng §16 (nội dung không đổi).
  - Sau sửa: **174 bảng** (170 cũ + 4 bảng §0); **1437 dòng dữ liệu**; **0 dòng lệch cột**; 0 LF lệch CRLF.
- **Mục §0 đã thêm:** `## 0. Tài khoản test và dữ liệu test (đọc trước khi test)` ở dòng 27, ngay sau metadata/blockquote đầu và trước `## 1` (dòng 92); gồm §0.1 môi trường/URL/tenant `qa-s22-demo`/`inventory` ACTIVE/cảnh báo repo public, §0.2 bảng 6 tài khoản QA local (đối chiếu script 6/6 khớp email/password/role claim/permission/userId/roleId §17.2), §0.3 fixture QA4 (7/7 khớp §17.3) + additive Rework 5/FIX1 (SKU QA5 105/tổng 114, sample-records tổng 128, kho map/grid, zone, audit 683) + seed lại qua `.tmp/s13-qa-rework4-setup.mjs`, §0.4 lưu ý an toàn (không JWT/refresh token/access token/hash/mật khẩu DB; mật khẩu QA local theo ngoại lệ Owner-directed + cảnh báo public repo/chỉ local QA). §17 giữ làm phụ lục lịch sử. Không tạo dữ liệu mới trong round 8.2.
- **Version/header:** tiêu đề dòng 1, metadata, blockquote đầu và §1 note ghi bản **8.2 HIỆN HÀNH (2026-12-21)**; §16 thêm dòng `8.2` (ngày 2026-12-21, tester `sdlc-qa`, baseline HEAD `486e18f5` + working tree chưa commit, Docker STOPPED, giữ verdict Pass 8.1 Rework 5 + footer follow-up Blocked); thêm §21 cuối TR. Verdict 8.1 **Pass Rework 5** giữ nguyên (13/13 bug `BUG-767..779` Verified — Done; AC-S13-005 12/12 Pass; 0 Critical/High mở).
- **`BUG-781` footer:** Dev đã bàn giao **Fixed — chờ QA retest** (theo `BUG-781` 0.2 §7–§8 / `HANDOFF-S13-REWORK5-FOLLOWUP-DEV` §5): sửa `pagination.component.ts` host class `block w-full min-w-0` + wrapper `inventory-data-view-footer w-full min-w-0`; `inventory:ui:build` EXIT 0 (130s), `web:build` EXIT 0 (215s), bundle inventory md5 `dae0ab1081c9ed0f18ca31590a01799f`, static 0 `.spec.ts`/inline/emoji/`#id` CSS mới. **Browser retest: Blocked/Not Run do môi trường** — Docker daemon STOPPED (`docker ps` lỗi kết nối; `localhost:8080`/`:8088` HTTP 000); **không tuyên bố Verified/Done/Pass**; QA retest khi môi trường được dậy. Chi tiết TR §21.3.
- **Check-docs (chạy thật 2026-12-21 08:52 SEAST):** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` → **EXIT 0**, `markdownFiles=236`, `checkedLinks=4513`, `checkedItems=881`, `checkedDocumentIds=194`, `errors=[]` (**0 lỗi tại thời điểm QA chạy**). Lần chạy đầu 08:48 có 1 lỗi broken link `09_review/07_REV-S13-007_inventory_followup_gate.md` do PM chưa tạo file (ngoài write scope QA); sau khi PM tạo file chạy lại đạt EXIT 0. PM có thể còn sửa reading guide sau thời điểm này.
- **Giới hạn/Blocked:** không chạy lại browser/backend/API/seed trong round 8.2 (Docker Desktop STOPPED); `BUG-781` browser retest **Blocked/Not Run**; các giới hạn môi trường của 8.1 (platform credential, mobile Ionic, OSM online, hồi quy UI chứng từ đầy đủ) giữ nguyên trong TR §19.9.
