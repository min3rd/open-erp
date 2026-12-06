# BUG-298: Drawer Lỗi lô hiển thị mã lỗi thô ở cột "CHỨNG TỪ" thay vì mã chứng từ/mask + copy

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-298` (PM xác nhận lại ID khi cập nhật index) |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Readable content (R6 UUID/ID, R8 mã lỗi) |
| **Mức độ** | `Medium` — không còn UUID đầy đủ, nhưng cột "CHỨNG TỪ" hiển thị mã lỗi `UPPER_SNAKE_CASE` thô, sai ngữ nghĩa cột và mất hành động "Sao chép ID kỹ thuật" |
| **Trạng thái** | `Done (QA)` — QA retest TR-S16-001 4.2: cột "CHỨNG TỪ" = `—`, tooltip mask `6faa0712…`, copy toast hoạt động; cột chi tiết dịch; 0 UUID, 0 mã lỗi ở cột chứng từ |
| **Owner** | Developer Agent |
| **Phát hiện** | QA retest TR-S16-001 4.1 (baseline `611174c1` + working tree; image `ed49bab2`, container `8bd3baf5`) |
| **Bằng chứng** | `08_testing/evidence/bug-293-batch-errors-v41.png`; DOM `#doctpl-batch-errors-table` |
| **Liên quan** | `BUG-293` (đã đóng phần UUID text), `TASK-551` §4.1, `DES-UI-S16-001` 0.5 §4.5 / R8 |

## 1. Hiện tượng

Mở Hàng loạt → job `THẤT BẠI` (`52d4ee02-1181-47b3-b5aa-97eed3876d00`) → Xem lỗi. Bảng lỗi có 2 cột `CHỨNG TỪ` / `CHI TIẾT LỖI`:

```text
CHỨNG TỪ                     CHI TIẾT LỖI
DOCTPL_TEMPLATE_NOT_PUBLISHED   Mẫu tài liệu chưa được phát hành
DOCTPL_TEMPLATE_NOT_PUBLISHED   Mẫu tài liệu chưa được phát hành
```

`error_items` thực tế chỉ có `{ "code": "DOCTPL_TEMPLATE_NOT_PUBLISHED", "record_id": "6faa0712-…" }` (xem `<details>` "Thông tin kỹ thuật"). Vì vậy:

- Cột "CHỨNG TỪ" đang render **mã lỗi** (`item.code`) chứ không phải mã chứng từ.
- Không có tooltip mask 8 ký tự cho `record_id` và **không có nút "Sao chép ID kỹ thuật"** như `BUG-293` §7 bàn giao.

## 2. Nguyên nhân (mã nguồn)

`plugins/document-template/web/src/app/pages/batch-jobs.component.ts`:

```ts
const rawCode = record['record_code'] ?? record['source_doc_code'] ?? record['code'] ?? record['label'];
```

`code` trong `error_items` là **mã lỗi**, không phải mã chứng từ. Do `code` có giá trị nên `label` được set và nhánh `item.recordId` (mask + tooltip + copy) không bao giờ chạy.

## 3. Kỳ vọng / Thực tế

| Kỳ vọng | Thực tế |
| :--- | :--- |
| Cột "CHỨNG TỪ" ưu tiên `record_code`/`source_doc_code`/`document_code`; nếu chỉ có `record_id` thì `—` + tooltip `maskId(record_id)` + nút copy ID kỹ thuật; mã lỗi chỉ ở cột "CHI TIẾT LỖI" qua `doctplError` | Cột "CHỨNG TỪ" in `DOCTPL_TEMPLATE_NOT_PUBLISHED`; không mask/copy |

## 4. Ảnh hưởng

- Người dùng đọc sai: tưởng mã lỗi là mã chứng từ; hai dòng lỗi trông giống nhau.
- Vi phạm R8 (mã trần chỉ trong tooltip/chi tiết) và R6 (không có affordance xem ID kỹ thuật khi chỉ có UUID).
- Không còn UUID thô trong text node nên không tái phát mức `High` của `BUG-293`.

## 5. Hướng sửa

- Tách rõ: mã chứng từ chỉ từ `record_code`/`source_doc_code`/`document_code`/`label`; **không** dùng `code`/`error_code` cho cột chứng từ.
- Nếu chỉ có `record_id` (UUID): render `doctpl.common.none` + tooltip `maskId(record_id)` (`doctpl.tooltip.batch.record`) + nút copy ID kỹ thuật như audit drawer.
- Cột "CHI TIẾT LỖI" giữ `doctplError(code)` + `detail`.
- Bổ sung assertion QA: cột chứng từ không chứa `^[A-Z][A-Z0-9_]+$` (mã lỗi) và có copy-button khi chỉ có `record_id`.

## 6. Kiểm chứng sau sửa

- Job lỗi mở drawer: cột "CHỨNG TỪ" = `—` + tooltip 8 ký tự + nút copy; cột chi tiết hiển thị bản dịch; 0 UUID/mã trần trong text.
- QA retest cập nhật cùng TR-S16-001, đóng bug khi Pass.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | QA retest 4.1 phát hiện cột "CHỨNG TỪ" in mã lỗi thô, thiếu mask/copy; tạo bug `Medium` | QA/QC |
| 0.2 | 2026-12-06 | Developer vòng sửa 3 tách logic cột chứng từ khỏi mã lỗi; khi chỉ có `record_id` render `doctpl.common.none` + tooltip mask 8 ký tự + nút copy ID kỹ thuật; mã lỗi chỉ ở cột "CHI TIẾT LỖI"; static gates PASS → `Fixed (dev)` | Developer |
| 0.3 | 2026-12-06 | QA retest 4.2 (desktop + mobile): cột "CHỨNG TỪ" = `—` + `title="6faa0712…"` + copy toast; "CHI TIẾT LỖI" = "Mẫu tài liệu chưa được phát hành"; 0 UUID text/title/aria; 0 mã lỗi `^[A-Z][A-Z0-9_]+$` → `Done (QA)` | QA/QC |
| 0.4 | 2026-12-06 | QA retest 4.3 regression (image `a93f8af1`, container `ad702fbf`): giữ `—` + `title="6faa0712…"` + nút copy; drawer 34 control mobile 0 <40×40; 0 UUID; `Done (QA)` giữ nguyên | QA/QC |

## 8. Bàn giao triển khai vòng 3 (Developer, 2026-12-06)

`batch-jobs.component.ts` — `errorRows()` sau sửa (trích):

```ts
const firstText = (keys: string[]): string => {
  for (const key of keys) {
    const value = record[key];
    if (value != null && String(value).trim() !== '') return String(value).trim();
  }
  return '';
};
const labelCandidate = firstText(['record_code', 'source_doc_code', 'document_code', 'label']);
const idCandidate = firstText(['record_id', 'recordId']);
const readable = labelCandidate && !isUuid(labelCandidate) ? labelCandidate : '';
const recordId = readable ? '' : (idCandidate || (isUuid(labelCandidate) ? labelCandidate : ''));
```

- **Không còn** `code`/`error_code` trong nguồn cột "CHỨNG TỪ"; `code` chỉ lấy `error_code ?? code` để render cột "CHI TIẾT LỖI" qua `doctplError`. Không dùng `??` trần vì chuỗi rỗng sẽ che mất khóa hợp lệ phía sau.
- Khi chỉ có `record_id`: cột "CHỨNG TỪ" = `doctpl.common.none`, `[title]="maskId(record_id)"` (8 ký tự + `…`), icon `info` tooltip `doctpl.tooltip.batch.record`, nút `doctpl-batch-errors-copy-record-<n>` gọi `ui.copy(record_id, 'doctpl.toast.copyTechnical')`.
- Khi có mã chứng từ đọc hiểu: hiển thị nguyên văn, không tooltip UUID.
- Không có cả hai: hiển thị số thứ tự dòng (giữ hành vi cũ), không lộ mã lỗi.
- Không thêm i18n key (dùng key đã có: `doctpl.table.recordCode`, `doctpl.table.errorDetail`, `doctpl.common.none`, `doctpl.tooltip.batch.record`, `doctpl.common.copyTechnicalId`, `doctpl.toast.copyTechnical`).
- Kiểm chứng static: build/audit PASS; **chưa chạy browser live** — QA cần mở job lỗi tại 390×844/desktop, xác nhận cột chứng từ không khớp `^[A-Z][A-Z0-9_]+$`, có tooltip mask + copy, 0 UUID/mã trần trong text.

## 9. Retest 4.2 (QA, 2026-12-06)

Baseline TR-S16-001 4.2 (`611174c1` + working tree; image `7c351e40`; container `743ba084`). Mở `/batch-jobs?drawer=job&jobId=52d4ee02-1181-47b3-b5aa-97eed3876d00` ở 1440×1000 và 390×844:

| Kiểm tra | Kết quả |
| :--- | :--- |
| Cột "CHỨNG TỪ" text | `—` (2/2 dòng), không khớp `^[A-Z][A-Z0-9_]+$` |
| Tooltip cột chứng từ | `title="6faa0712…"` (8 ký tự + `…`) |
| Nút copy | `doctpl-batch-errors-copy-record-0/1`, `title="Sao chép ID kỹ thuật"`; click → toast "Đã sao chép mã kỹ thuật" |
| Cột "CHI TIẾT LỖI" | "Mẫu tài liệu chưa được phát hành"; mã `DOCTPL_TEMPLATE_NOT_PUBLISHED` chỉ trong `title` (R8) |
| UUID 36 ký tự trong text/title/aria drawer | 0 |
| Mobile 390×844 | 0 control <40×40, `scrollWidth=390`, 0 UUID |

Bằng chứng: `08_testing/evidence/bug-298-batch-errors-v42.png`, `bug-298-batch-errors-mobile-v42.png`. **Kết luận:** `Done (QA)`.
