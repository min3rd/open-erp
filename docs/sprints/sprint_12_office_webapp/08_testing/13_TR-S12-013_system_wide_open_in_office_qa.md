# [TR-S12-013] QA — Mở mọi tệp trong hệ thống bằng Office WebApp trong tab mới

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S12-013 / Test report — feature QA / Sprint 12 |
| Trạng thái / phiên bản / ngày | **ĐẠT** / 1.0 / 2026-12-03 |
| Baseline | Branch `fix/office-excel-sort-filter` + working tree 2026-12-03 |
| Phạm vi | `FEAT-53`, `TASK-549`; Office File Hub, deep-link `docId`/`fileUrl`, tab mới, Employee Documents |
| Bằng chứng | [`office-open-in-new-tab.json`](evidence/office-open-in-new-tab.json), `office-open-*.png` |
| Script | [`qa-office-open.mjs`](../../../../plugins/office-webapp/web/scripts/qa-office-open.mjs) |

---

## 1. Kết quả

| Hạng mục | Lệnh / ca | Kết quả |
| :--- | :--- | :--- |
| Unit shared | `npm run office:test` | **659 passed, 0 failed** (thêm 7 ca URL/tab/allowlist) |
| Office Web build | `npm run office:ui:build` | **PASS** |
| Employee Web build | `npx ng build employee-plugin` | **PASS** |
| Core Web build | `npm run web:build` | **PASS** |
| QA deep-link | `qa-office-open.mjs` | **PASS** |
| Console | CDP | **0 error / 0 exception** |

### 1.1. Deep-link `?fileUrl` (tệp từ plugin khác)

- Mở `index.html?fileUrl=/samples/pdf-qa-text.pdf&fileName=pdf-qa-text.pdf`.
- Canvas PDF hiển thị; 2 trang; text layer `Open-ERP Office WebApp - Page 1`.
- Ảnh: `office-open-linked-file-1440.png`.

### 1.2. File Hub toàn hệ thống (`?drawer=erp`)

- API danh sách được mock 2 trang (2 tài liệu: PDF `doc-1` v2 và Excel `doc-2` v1).
- Drawer mở tự động; client duyệt hết 2 trang → bảng có 2 dòng; URL giữ `?drawer=erp`.
- Ảnh: `office-file-hub-1440.png`.

### 1.3. Nhấn mở tab mới

- `window.open` bị stub để ghi URL.
- Click dòng File Hub → URL:
  `http://127.0.0.1:<port>/settings/apps/office-webapp?docId=doc-1&version=2`
- Không đổi tài liệu/draft của tab hiện tại; toast “đã mở tab mới” theo cơ chế `newWindowHint`.

### 1.4. Deep-link `?docId` trong tab mới

- Mở URL trên (mô phỏng bằng `index.html?docId=doc-1&version=2` trên static QA server).
- API metadata + content mock trả đúng bytes PDF.
- Canvas hiển thị 2 trang; text `Page 1`; 0 lỗi.
- Ảnh: `office-open-docid-tab-1440.png`.

### 1.5. Link tệp toàn Core

- `App.onFileLinkClick` chặn link tệp Office cùng origin và mở Office tab mới; bỏ qua link có `download`, modifier key, link trong custom element `op-*`; có `data-office-ignore`.
- Helper `officeTargetFromLink()` có unit test cho link có đuôi, signed URL dùng text label, cross-origin và ảnh.
- Full browser click cần Core đăng nhập + plugin runtime; trong phạm vi này xác nhận bằng Core build và unit test helper.

### 1.6. Employee Documents

- Build Employee plugin PASS; template chỉ render nút khi `officeAvailable()` (screen `office-webapp` trong `ui-manifest`) và `isOfficeDocument(item)`.
- Nút lấy signed URL hiện có (`documentSignedUrl`/`myDocumentSignedUrl`) rồi gọi `openOfficeTarget({fileUrl, fileName})`.
- Không gọi REST API Office; không copy parser.

---

## 2. Đối chiếu AC

| AC | Nội dung | Kết quả |
| :--- | :--- | :--- |
| AC-53-01 | File Hub liệt kê đủ tài liệu qua tất cả trang API, URL state | **PASS** (2 trang → 2 dòng) |
| AC-53-02 | Nhấn dòng mở tab mới `docId`/`version` | **PASS** |
| AC-53-03 | Deep-link `docId` mở đúng tài liệu | **PASS** (2 trang) |
| AC-53-04 | Deep-link `fileUrl` mở tệp cùng origin | **PASS** |
| AC-53-05 | Nút chỉ hiện khi plugin active | **PASS** (manifest + build) |
| AC-53-06 | 0 console error, không đổi draft tab hiện tại | **PASS** |
| AC-53-07 | Allowlist phần mở rộng | **PASS** (unit) |
| AC-53-08 | Link tệp Office trong Core | **PASS** (build + unit; xem mục 1.5) |

---

## 3. Ghi chú & ngoài phạm vi

- Form public attachment không có phiên tenant nên không dùng Office; vẫn tải xuống bình thường.
- Kiểm thử Employee UI đầy đủ cần Core + plugin runtime + dữ liệu thật; trong phạm vi này xác nhận bằng type/build và logic dùng chung `openOfficeTarget` đã test.
- URL deep-link giữ router base (`/erp/...`) đã có unit test.

---

## 4. Kết luận

`TASK-549` và `FEAT-53` **ĐẠT**. Không có finding `Critical`/`High`/`Medium`/`Low`.

QA/QC Agent — 2026-12-03.
