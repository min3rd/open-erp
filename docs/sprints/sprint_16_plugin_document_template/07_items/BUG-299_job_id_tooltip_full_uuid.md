# BUG-299: Tooltip Job ID chứa UUID đầy đủ ở bảng Hàng loạt và drawer Lỗi lô

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-299` (PM xác nhận lại ID khi cập nhật index) |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Readable content (R6 UUID — tooltip) |
| **Mức độ** | `Low` — UUID chỉ lộ khi hover tooltip, không phải nội dung chính; vẫn vi phạm R6 và tiêu chí retest "0 UUID trong title/aria tại 2 drawer" |
| **Trạng thái** | `Done (QA)` — QA retest 4.2: `title` Job ID bảng + drawer = `52d4ee02…`; 0 UUID bảng Batch + drawer. Studio form ref không có fixture nên kiểm static |
| **Owner** | Developer Agent |
| **Phát hiện** | QA retest TR-S16-001 4.1 |
| **Bằng chứng** | DOM `#doctpl-batch-errors-drawer` span `title="52d4ee02-1181-47b3-b5aa-97eed3876d00"`; `pages/batch-jobs.component.html:57` (`[title]="row.job_id"`) và `:135` (`[title]="job.job_id"`) |
| **Liên quan** | `BUG-293` (retest 4.1), `DES-UI-S16-001` 0.5 §1.1 R6/§4.5 |

## 1. Hiện tượng

Job ID hiển thị dạng rút gọn `52d4ee02…` nhưng tooltip `title` chứa UUID đầy đủ:

- Bảng Hàng loạt: `#doctpl-batch-row-<jobId>` cột "MÃ LÔ" → `<td [title]="row.job_id">`.
- Drawer Lỗi lô: header `Mã lô` → `<span [title]="job.job_id">52d4ee02…</span>`.

Retest 4.1 yêu cầu: regex UUID trong text/title/aria-label tại drawer Kiểm toán và drawer Lỗi lô = 0 (chỉ cho phép tooltip mask 8 ký tự). Drawer Lỗi lô còn 1 title UUID đầy đủ.

## 2. Kỳ vọng / Thực tế

| Kỳ vọng | Thực tế |
| :--- | :--- |
| `title` chỉ chứa `maskId(job_id)` 8 ký tự; full UUID chỉ qua nút "Sao chép ID kỹ thuật" | `title` chứa UUID đầy đủ 36 ký tự |

## 3. Ảnh hưởng

- Hover làm lộ UUID kỹ thuật, trái R6 và mục tiêu "không hiển thị ID thô" của Chủ dự án.
- Không ảnh hưởng đọc hiểu chính; không chặn sign-off DoD (Low).

## 4. Hướng sửa

- Đổi `[title]="row.job_id"` / `[title]="job.job_id"` thành `[title]="maskId(row.job_id)"` và thêm nút copy ID kỹ thuật nếu cần full.
- Áp dụng cùng quy tắc cho các cột UUID khác còn `[title]` full (rà soát `row.<uuid>` trong template).

## 5. Kiểm chứng sau sửa

- Regex UUID trong text/title/aria-label tại bảng Batch + drawer Lỗi lô = 0.
- QA retest cập nhật cùng TR-S16-001, đóng bug khi Pass.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | QA retest 4.1 phát hiện tooltip Job ID chứa UUID đầy đủ; tạo bug `Low` | QA/QC |
| 0.2 | 2026-12-06 | Developer vòng sửa 3 đổi `[title]` Job ID sang `maskId()` ở bảng Hàng loạt + drawer Lỗi lô, mask thêm `form_id` ở Studio; static gates PASS → `Fixed (dev)` | Developer |
| 0.3 | 2026-12-06 | QA retest 4.2: bảng Batch `title="52d4ee02…"`, header drawer Lỗi lô `title="52d4ee02…"`; regex UUID trong title/aria bảng + drawer = 0; Studio form ref không có dữ liệu → kiểm static; `Done (QA)` | QA/QC |
| 0.4 | 2026-12-06 | QA retest 4.3 regression: bảng Batch + drawer Lỗi lô giữ `title` mask 8 ký tự; 0 UUID title/aria; `Done (QA)` giữ nguyên | QA/QC |

## 7. Bàn giao triển khai vòng 3 (Developer, 2026-12-06)

Các `[title]` UUID đã đổi sang mask trong write scope:

| File | Dòng/ngữ cảnh | Trước | Sau |
| :--- | :--- | :--- | :--- |
| `pages/batch-jobs.component.html` | bảng Hàng loạt, cột "MÃ LÔ" | `[title]="row.job_id"` | `[title]="jobIdShort(row)"` (= `maskId(row.job_id)`) |
| `pages/batch-jobs.component.html` | drawer Lỗi lô, header "Mã lô" | `[title]="job.job_id"` | `[title]="jobIdShort(job)"` (= `maskId(job.job_id)`) |
| `pages/studio.component.html` | tab Tham số, cột form ref | `[title]="item.form_id"` | `[title]="maskId(item.form_id)"` (expose `readonly maskId` từ util) |

- Full UUID chỉ còn qua nút "Sao chép ID kỹ thuật"/copy action tường minh; không còn trong text/title/aria của bảng Batch và drawer Lỗi lô.
- `source.named_query_id` giữ nguyên: là mã nghiệp vụ `^[a-z0-9_-]+\.[a-z0-9_.]+$` theo migration `V1.0.0` §`ck_doctpl_ds_query`, không phải UUID. `element.id` là slug deterministic, không phải UUID.
- **Ngoài write scope, chưa sửa (báo PM):** `drawers/output-drawer.component.html:31` (`[title]="recordId"`), `pages/template-registry.component.html:241` (`[title]="row.template_id"`), `pages/mail-log.component.html:57,113` (`[title]="row.provider_message_id"`), `studio/source-editor.component.html:95` (`[title]="data.named_query_id"`). Cùng loại R6, cần work order riêng nếu muốn đóng triệt để.
- Kiểm chứng static: build/audit PASS; **chưa chạy browser live** — QA retest regex UUID trong text/title/aria tại bảng Batch + drawer Lỗi lô (kỳ vọng 0).

## 8. Retest 4.2 (QA, 2026-12-06)

Baseline TR-S16-001 4.2. Kết quả DOM:

| Vị trí | Trước | Thực tế 4.2 |
| :--- | :--- | :--- |
| Bảng Hàng loạt, cột "MÃ LÔ" (`#doctpl-batch-row-52d4ee02…` td[0]) | `title=52d4ee02-1181-47b3-b5aa-97eed3876d00` | `title="52d4ee02…"` |
| Drawer Lỗi lô header "Mã lô" (`#doctpl-batch-errors-drawer` span) | `title` full UUID | `title="52d4ee02…"` |
| Regex UUID trong text/title/aria bảng Batch + drawer Lỗi lô | 1 | **0** |
| Studio tab Tham số `[title]="form_id"` | full UUID | `maskId(item.form_id)` trong template; không có fixture để hover |

Bằng chứng: `08_testing/evidence/bug-299-batch-table-v42.png`, `bug-298-batch-errors-v42.png`. **Kết luận:** `Done (QA)`; phần Studio form ref chỉ kiểm static vì tenant không có form tham số.
