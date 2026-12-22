# [BUG-365] Data view inventory không lấp đầy viewport: bảng/footer nằm lửng, phần lớn màn hình trống

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-365 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **High** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-pm` (chẩn đoán browser thật) / `sdlc-developer` |
| AC / dependency | AC-18, AC-20 / `DES-UI-S13-001` bản mới (viết trước code) · `REFACTOR-13` |
| Input / baseline | Chẩn đoán browser thật HEAD `f5bbe582`, web `:4200`, backend `:8088`, PG `openerp_qa_s13`; `.tmp/s13-ui-diagnosis-metrics.json`; ảnh `08_testing/evidence/diagnosis-2026-12-16/inventory-stock-desktop.png`; `compare-current-warehouse-desktop.png` |

## 1. Bằng chứng nhìn thấy được

- Desktop `1440×1000`, route `/settings/apps/inventory/apps/inventory/stock`: bảng `1158×218px` từ `y=241` tới `y=459`; footer từ `y=460` tới `y=522`; phần còn lại của viewport là nền trống. Ảnh TR cũ `FL-01-step-01-mo-danh-muc-kho-desktop.png` là ảnh thật, cùng bố cục.
- **Hiệu chỉnh trung thực:** khoảng trống dưới nội dung là đặc điểm chung của Core host (màn `/settings/roles` đối chứng trống 722px) — KHÔNG tự coi đây là lỗi riêng inventory. Vấn đề cần sửa là chuỗi chiều cao không lan xuống data view: bảng/footer không chiếm vùng nội dung host và sticky không thể kiểm chứng vì desktop không có vùng cuộn thực (`scrollTop=0`). Không dùng "nửa dưới trống" làm tiêu chí Pass/Fail riêng.
- Cùng chẩn đoán: `overflow=0`, 0 `console.error`, tiếng Việt có dấu — tức là các assertion máy của TR 3.1 vẫn Pass trong khi **bố cục nhìn thấy sai**. TR 3.1 vì thế không phải bằng chứng nghiệm thu.

## 2. Yêu cầu sửa

- Root màn hình và data view phải có chiều cao khả dụng của vùng nội dung host (`flex h-full min-h-0 flex-col`), không auto-height theo số dòng.
- Vùng bảng tự co dãn (`min-h-0 flex-1`, chỉ vùng này `overflow:auto`); footer dính dưới cùng vùng nội dung ngay cả khi chỉ có 5–6 dòng.
- Header/footer sticky phải được **kiểm chứng bằng cuộn thật**, không phải suy từ "scrollTop=0 vì không đủ dòng".
- Giữ nguyên stable ID (`inventory-<screen>-screen`, `-toolbar`, `-list-table`, `-footer`, `-scroll`) để QA/script không vỡ.

## 3. Điều kiện Done

- Ảnh đối chứng Desktop `1440×1000` sau sửa: bảng/footer phủ vùng nội dung, không còn khoảng trống lớn vô nghĩa; đo được chiều cao vùng bảng thay đổi theo viewport (`resize` 1000 → 720).
- QA ghi số đo trước/sau vào **một TR canonical** `TR-S13-001` bản mới, nhúng ảnh đối chứng; không chỉ khẳng định bằng text.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: `plugins/inventory/web/src/app/screens/inventory-list-screen.component.html` (thêm class flex lên host data view); `plugins/inventory/web/src/app/components/inventory-data-view.component.{ts,html}` (`host: { class: "flex min-h-0 flex-1 flex-col" }`, inner root bỏ `h-full`); `styles.css` (bỏ rule `tfoot`, `.inventory-table-scroll` là vùng cuộn duy nhất).
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: Không đụng Core `MAIN`; resize/sticky đo thật và ảnh đối chứng chờ QA (TASK-665).

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; UI sau đó được tái chuẩn hóa bởi Rework 4/5 (TR 7.0/8.9/8.11).
