# [HANDOFF-S13-REWORK5-FOLLOWUP-QA] Work order PM → `sdlc-qa`: cập nhật **cùng** `TR-S13-001` 8.1 → 8.2 (sửa bảng metadata + mục 0 tài khoản/dữ liệu test ở đầu TR + trạng thái footer `BUG-781`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK5-FOLLOWUP-QA / Sprint 13 — follow-up 2026-12-21 / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-qa`** |
| Ngày giao / người giao / người nhận | 2026-12-21 / `sdlc-pm` / `sdlc-qa`; kết quả báo PM (`TASK-785`, `REV-S13-007`) |
| Nguồn quyết định | Phản hồi trực tiếp Chủ dự án 2026-12-21 (phiên chính): *"TR thì lỗi định dạng, thiếu thông tin tài khoản test và dữ liệu test -> thêm vào rule cho QA để luôn phải để ở đầu tài liệu để còn biết mà test chứ"*; Owner-directed cho phép commit/push/PR theo `TASK-786` |
| Input bắt buộc đọc | [TASK-784](./TASK-784_qa_tr_8_2_test_accounts_top_and_format.md) · [TR-S13-001 8.1](../08_testing/01_TR-S13-001_inventory_acceptance.md) (đặc biệt dòng 6 metadata, §16 lịch sử, §17 tài khoản/fixture, §18.1/§19.1 dữ liệu additive, §20) · [BUG-781](./BUG-781_table_footer_pagination_left_clustered.md) · [00_HANDOFF-S13-REWORK5-FOLLOWUP-DEV](./00_HANDOFF-S13-REWORK5-FOLLOWUP-DEV.md) (kết quả Dev) |
| Baseline kỹ thuật | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f52bc802a9e2686e60ba436b4854bab4f0` + working tree chưa commit; Docker Desktop **STOPPED** (localhost:8080/8088 không phản hồi) → QA **không** chạy browser retest được; chỉ cập nhật tài liệu + ghi trạng thái thực tế |

## 1. Mục tiêu / AC

- Sửa lỗi định dạng dòng 6 bảng metadata đầu TR (có 4 pipe → 3 ô thay vì 2); quét toàn bộ bảng trong TR để chắc chắn 0 dòng lệch cột (chỉ sửa lỗi thật, giữ nội dung lịch sử).
- Thêm `## 0. Tài khoản test và dữ liệu test (đọc trước khi test)` ngay sau metadata/trước `## 1. Tóm tắt và verdict`, gồm tối thiểu:
  - Môi trường: web `http://localhost:8080/login` (local), backend `http://localhost:8088`, tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`), 10/10 module ACTIVE gồm `inventory`; cảnh báo repo `min3rd/open-erp` public/chỉ dùng local QA (theo ngoại lệ Owner-directed §17.1).
  - Bảng 6 tài khoản test đúng từ §17.2 (email, password QA local, role claim, mô tả vai trò, permission chính/đủ, userId/roleId nếu cần) — đủ để manual test ngay; có thể trỏ §17.2 cho permission đầy đủ nhưng bảng đầu phải đủ tối thiểu để đăng nhập và biết vai.
  - Dữ liệu test: fixture nền QA4 (branch, kho `QA4-W1/W2/W3`, SKU `QA4-SKU-NONE/LOT/SERIAL`, lô/chứng từ POSTED, stocktake, kỳ, audit) + dữ liệu additive Rework 5/FIX1 (SKU `QA5-PAGE-001..105` tổng 114; sample-records `QA5-SR-PAGE-001..103` tổng 128; kho map `QA5-MAP-780132A`; kho grid `QA5-GRID-780132`; zone `QA5-WZ-*`/`QA5-FIX1-WZ-458321`; audit 683) — QA đối chiếu lại §17.3/§18.1/§19.1 để ghi chính xác, kèm ghi chú seed lại qua `.tmp/s13-qa-rework4-setup.mjs` (không commit) nếu DB reset + link §17.3/§17.4; không mâu thuẫn số liệu với §17–§19.
  - Lưu ý an toàn: không ghi JWT/refresh token/hash/mật khẩu DB; mật khẩu QA local chỉ ghi theo ngoại lệ Owner-directed + cảnh báo public repo/chỉ local QA.
- Cập nhật version **8.1 → 8.2** ngày **2026-12-21**: tiêu đề/metadata/blockquote đầu TR ghi bản 8.2 hiện hành giữ lịch sử 8.1; thêm dòng 8.2 vào §16 Lịch sử phiên bản; thêm mục cuối TR (ví dụ `## 21. Follow-up 2026-12-21 — ... (bản 8.2)`) mô tả:
  - Sửa định dạng metadata + kết quả quét bảng (0 dòng lệch cột).
  - Thêm §0 tài khoản/dữ liệu test ở đầu (trích §17 + additive).
  - Trạng thái `BUG-781`: ghi đúng thực tế — Dev fixed + build/static result (từ handoff Dev); browser retest **Blocked/Not Run do Docker daemon STOPPED**, không tuyên bố Verified/Done/Pass cho footer fix; verdict 8.1 Pass của Rework 5 giữ nguyên (không chạy lại QA).
  - Kết quả chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` (ghi số liệu thật, 0 lỗi).
- Cập nhật `TASK-784` (trạng thái `In Review — chờ PM gate`/Done nếu đủ) và §5 handoff; không sửa code/rules/template/reading guide/REV/guide/evidence cũ/§1–§20 lịch sử (chỉ sửa dòng 6 metadata + thêm note 8.2 ở đầu như trên; nếu sửa metadata dòng 6 làm gọn cần giữ đầy đủ thông tin 8.1/8.0/7.1/7.0 lịch sử).

## 2. Giới hạn / write scope

Chỉ sửa:
- `docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md`
- `docs/sprints/sprint_13_plugin_inventory/07_items/TASK-784_qa_tr_8_2_test_accounts_top_and_format.md`
- `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK5-FOLLOWUP-QA.md` (§5)

Không tạo TR thứ hai, không xóa kết quả Fail/Blocked lịch sử, không sửa evidence cũ, không tạo ảnh/evidence giả, không chạy browser khống khi Docker STOPPED, không commit/push, không ghi secret/JWT.

## 3. Cách kiểm chứng / điều kiện hoàn thành

- Kiểm tra bằng script (đọc/ghi file tạm trong `.tmp/`) rằng mọi bảng markdown trong TR có số pipe nhất quán theo header (0 dòng lệch cột), `## 0` đứng trước `## 1`, dòng 8.2 có trong §16, không mất lịch sử 1.0–8.1.
- Chạy `check-docs.mjs` theo lệnh trên; ghi output thật (EXIT, markdownFiles/checkedLinks/errors) vào TR §21 + TASK-784.
- Trả về PM: version TR, vị trí §0, kết quả quét bảng, trạng thái BUG-781 ghi trong TR, kết quả check-docs, file đã sửa.

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-qa` | 2026-12-21 | Accepted — hoàn tất TR-S13-001 **8.2** tại chỗ (giữ lịch sử 1.0–8.1, verdict 8.1 Pass Rework 5) | Đã sửa `08_testing/01_TR-S13-001_inventory_acceptance.md`: dòng 6 metadata → 2 cột hợp lệ (giữ thông tin 8.1/8.0/7.1/7.0); quét bảng trước 170 bảng/1401 dòng/2 lệch cột (dòng 6 + §11.9.1 dòng 2351) → sau 174 bảng/1437 dòng/**0 lệch cột** (sửa thêm pipe thô §11.9.1 + 3 dòng trống ngắt bảng §16, không đổi nội dung); thêm `## 0` ở dòng 27 trước `## 1` (môi trường, bảng 6 tài khoản khớp §17.2, fixture QA4 + additive Rework 5/FIX1, seed `.tmp/s13-qa-rework4-setup.mjs`, lưu ý an toàn); cập nhật title/metadata/blockquote/§1 note, §16 thêm dòng 8.2, thêm §21; `BUG-781`: Dev bàn giao **Fixed — chờ QA retest** (`inventory:ui:build` EXIT 0 130s, `web:build` EXIT 0 215s, bundle inventory md5 `dae0ab1081c9ed0f18ca31590a01799f`, static đạt) ghi tại TR §21.3; **browser retest Blocked/Not Run do Docker STOPPED**, không Verified/Done/Pass; check-docs chạy thật 2026-12-21 08:52 SEAST: **EXIT 0**, markdownFiles=236, checkedLinks=4513, checkedItems=881, checkedDocumentIds=194, errors=[] (lần đầu 08:48 báo 1 lỗi link `REV-S13-007` chưa tồn tại, PM tạo file xong hết lỗi); `TASK-784` → **In Review — chờ PM gate** `TASK-785`/`REV-S13-007`; write scope chỉ 3 file + `.tmp/`, không commit/push |
