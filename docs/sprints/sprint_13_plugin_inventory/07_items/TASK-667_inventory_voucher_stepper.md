# [TASK-667] Stepper đánh số 1-2-3 cho luồng nhập/xuất/chuyển/kiểm kê

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-667 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **High** / **Verified/Done** — QA TR 4.5 §10.5: AC-26(c) Pass, `?step=` sống F5/Back/Forward, active `aria-current=step`, mỗi bước một nhóm action |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 ("các bước thao tác thì không theo step nào cả") / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` **AC-26(c)** · `DES-UI-S13-001` 0.6 · block TASK-669 |

## 1. Vấn đề
Drawer receipt/issue/transfer/stocktake hiện xếp tất cả nút (Bắt đầu/Rà soát/Duyệt/Lưu, Lấy hàng/Ghi sổ, Ghi nhận/Tạo backorder, Xuất chuyển/Nhận hàng) thành một cụm tự do, không có bước nào được đánh số hay lưu trên URL.

## 2. Kỳ vọng
- Stepper có số 1-2-3, bước hiện tại nổi bật; mỗi bước chỉ có nhóm hành động tương ứng (chọn kho/SKU → nhập số liệu → ghi sổ/duyệt).
- Trạng thái đồng bộ `?step=` trên URL, sống sau F5/Back/Forward; không Modal, dùng Drawer/route con; stable id `inventory-<screen>-stepper` / `inventory-<screen>-step-<n>`.
- Dual-Mode: Desktop 1440×1000 + Mobile 390×844 (hitbox >=40px, overflow=0); i18n 100%, Zero-Emoji.

## 3. Điều kiện Done
- QA retest bước stepper trong TR canonical bản mới kèm ảnh; guide v1.1 mô tả stepper theo số thứ tự; 0 Critical/High mở.

## 4. Triển khai Developer (2026-12-16)
- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD thực tế `453e9017` (gói việc ghi `f5bbe582`); không dùng `app-period-stepper` shared, không sửa shared.
- **Thay đổi:** component plugin-owned `inventory-stepper` (`.ts`/`.html` riêng), ID root `inventory-<prefix>-stepper`, bước `inventory-<prefix>-step-1|2|3`, điều hướng `-stepper-prev/-next`; `?step=` là truth (`state.getNumber('step',1)` clamp 1..3, `state.patch({step})`), F5/Back/Forward khôi phục; active nổi bật bằng `ColorVariant.PRIMARY`, shape sharp, nhãn `inventory.step.<prefix>.<n>` i18n. Mỗi bước chỉ render 1 nhóm action theo bảng DES §14.3.3; giữ nguyên mọi button ID cũ; mutation gated bởi permission có thật (`inventory:voucher:manage`, `:approve`, `stocktake:manage`, `period:manage`, master-data manage), chuyển bước không gọi API.
- Kiểm chứng: `npm run inventory:ui:build` EXIT 0; static-check sạch; browser self-check 4 drawer (receipt/issue/transfer/stocktake): `stepperCount=1`, `step-2` tồn tại, active bước 1, 0 UUID/0 `console.error`; ảnh `.tmp/scope-delta-*.png`. Chưa đánh Done/Pass; QA kiểm chứng `?step=` qua F5/Back/Forward và hitbox mobile trong TR bản mới.

## 5. Kết quả kiểm chứng QA (2026-12-16, TR-S13-001 4.5)

- **Verification status: QA verified — chờ PM; KHÔNG tự Done.**
- **AC-26(c) Pass:** 3 step có `#id` ổn định, bước 1 `aria-current=step` khi mở, Next → URL `?step=2` và step-2 active, F5 giữ `step=2`, Back về URL không có `step` (=bước 1), Forward khôi phục `step=2` + `aria-current=step` (hành vi đúng؛ F5 tạo entry lịch sử mới). Mỗi bước chỉ render một nhóm action; mọi button ID cũ vẫn hiện diện.
- Phân bổ action đúng DES §14.3.3: issue step-2 là nơi có gợi ý/pick (QA đã vào step-2 để kiểm gợi ý SKU); chuyển bước không gọi mutation API.
- Dual-Mode Desktop 1440×1000 + Mobile 390×844: 0 overflow, 0 `console.error`, hitbox plugin-owned trên mobile >=40px. Ảnh before/after cùng viewport nhúng TR 4.5.


- **Retest 4.6 (full-flow v2):** FL-03/04/05 stepper hoạt động thật — step1 nhập liệu, step2 lộ nút receive/pick/dispatch; QA điều hướng Next theo đúng action group. Xem TR 4.6 §11.
