# [BUG-788] `inventory-policy`: wheel/touch trên bảng kho lồng nhau không chuyền cuộn ra trang do `overscroll-behavior: contain` (tồn tại trước, có workaround)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-788 / Bug UX scroll chaining — màn `inventory-policy` / Sprint 13 — follow-up 2 (2026-12-21) |
| Severity / trạng thái | **Medium** / **To Do — backlog Medium** (owner `sdlc-developer`, đích **follow-up 6/backlog**; không chặn verdict 8.5; QA ghi OBS-8; rollover tại `09_review/sprint_review.md`) |
| Reporter / owner-agent | QA retest `BUG-787` (`TR-S13-001` 8.5 §24.8, OBS-8) / `sdlc-developer` (đích backlog); PM theo dõi |
| AC / flow / mức | Bất biến Scroll Reachability (`ui_ux_standards.md` §7.3) · **Medium** (vùng cuộn Policy vẫn tới cuối bằng scrollbar/gutter 8px/keyboard `End`; nội dung không bị cắt; nhưng wheel/touch đặt trên bảng kho không cuộn tiếp trang) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 **8.5**](../08_testing/01_TR-S13-001_inventory_acceptance.md) §24.8 · [BUG-787](./BUG-787_module_screens_content_clipped_without_scroll.md) 0.3 |
| Input / baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 (bundle cuối `ba0f7cc0…`, `modules/inventory/main.js` `e402d8f6…`); `overscroll-behavior: contain` có sẵn từ HEAD trong `plugins/inventory/web/src/styles.css:77` (`.inventory-table-scroll`), ngoài 6 file sửa `BUG-787` |
| depends / blocks / parent | parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md); không block gate `REV-S13-008` (Medium, có workaround, ghi rõ trong REV) |

## 1. Vấn đề & kỳ vọng

- Tại `/settings/apps/inventory/policy` (đặc biệt viewport `840×700`/`390×844`), khi con trỏ/ngón tay nằm trên bảng kho lồng nhau (`.inventory-table-scroll` có `overscroll-behavior: contain`), wheel/touch cuộn bảng trước rồi **dừng**, không chuyền cuộn ra vùng cuộn ngoài của trang; vùng ngoài vẫn cuộn được khi con trỏ ở gutter 8px/scrollbar hoặc dùng bàn phím `End`. Nội dung không bị cắt và tới được cuối, nhưng trải nghiệm giống "không cuộn được" nếu người dùng đặt chuột giữa bảng.
- Kỳ vọng: khi bảng con hết vùng cuộn, wheel/touch chuyền tiếp ra vùng cuộn cha (hoặc bỏ `overscroll-behavior: contain` cho bảng policy) mà không phá các bảng inventory khác; giữ `contain: paint` chống tràn viewport mobile và inner scroll/footer của list screen. Cân nhắc `overscroll-behavior-y: auto` scoped theo màn policy hoặc bỏ contain dọc toàn cục sau khi kiểm hồi quy.

## 2. Bằng chứng & việc tiếp theo

- QA 8.5 §24.8: `inventory-policy` 5 dòng matrix ghi `Pass*`; nội dung cuộn tới cuối được bằng scrollbar/keyboard, 0 cắt nội dung; đã đo raw.
- Đề xuất xử lý: `sdlc-developer` sửa CSS scoped (không selector `#id`), rebuild/redeploy web, QA retest `inventory-policy` desktop/mobile + regression các bảng inventory; đưa vào backlog follow-up kế tiếp (không mở lại phạm vi 8.5 đã Pass).
- Không phải nguyên nhân từ 6 file sửa `BUG-787` (đã kiểm diff); không ảnh hưởng 7 bug `BUG-781..787` Verified — Done.

## 3. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-pm` | **To Do — backlog** | Cấp ID từ QA OBS-8 (`TR-S13-001` 8.5 §24.8); ghi rõ pre-existing/có workaround, không chặn gate `REV-S13-008` |
