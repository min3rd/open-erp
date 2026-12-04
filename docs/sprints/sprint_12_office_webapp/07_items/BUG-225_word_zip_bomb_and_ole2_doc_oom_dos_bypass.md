# BUG-225: Vượt rào Zip Bomb, phóng đại bộ nhớ OLE2/`.doc` gây crash OOM trình duyệt và bypass kiểm tra file macro trên Backend

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-225` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Security / DoS) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` |
| **Phụ thuộc** | [FEAT-48](./FEAT-48_office_storage_and_pure_ts_binary_core.md), [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Backend & Binary Core Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Hệ thống phân tích file nhị phân (Frontend) và xác thực upload (Backend) tồn tại 4 lỗ hổng cho phép làm sập tab trình duyệt (OOM DoS) bằng file nhỏ vài MB hoặc lọt file macro/giả mạo lên ERP:

1. **Vượt rào Zip Bomb trong `zip.ts`**: `readZip` kiểm tra `MAX_TOTAL_UNCOMPRESSED` (`200 MB`) và `MAX_RATIO` (`120`) chỉ dựa trên trường `uncompressedSize` khai báo trong Central Directory (có thể giả mạo), rồi gọi `inflateRaw(raw)` nạp toàn bộ luồng giải nén vào RAM trước khi kiểm tra `data.length !== uncompressedSize`. Một file ZIP 1 MB khai báo `uncompressedSize = 1000` nhưng giải nén ra 1 GB sẽ cấp phát hết RAM và crash tab.
2. **Phóng đại bảng FAT trong `ole2.ts` (4 MB -> 4 GB RAM)**: DIFAT slot trong `.doc` OLE2 v4 không loại trùng và không chặn theo tổng số sector thực tế của file. Một file ~4.1 MB khai báo `numFatSectors = 1_000_000` lặp lại ID sector `0` khiến dòng `new Uint32Array(fatSectorIds.length * entriesPerFat)` cấp phát **4 GB RAM**.
3. **Phóng đại Piece Table trong `doc.ts` & lệch format `cp`/`fc`**: `parsePieceTable` không giới hạn tổng số ký tự giải mã (10.000 mảnh cùng trỏ tới 100 KB trong `WordDocument` tạo chuỗi ~2 GB JS); khi mảnh bị cắt vượt `wordDoc.byteLength`, `pieces` vẫn push `{ cpStart, cpEnd }` nhưng không nối chuỗi vào `fullText`, làm sai lệch toàn bộ tra cứu `findPap(cp)`/`findChp(cp)`.
4. **Backend `validateMagic()` chỉ kiểm tra 4 byte `PK` và cho phép lệch extension/docType**: File `.docm`/`.xlsm`/`.pptm` chứa `word/vbaProject.bin` nếu đổi đuôi thành `.docx` (hoặc zip bomb <10 MB) hoàn toàn vượt qua kiểm tra `OFFICE_MACRO_FILE_UNSUPPORTED` ở Backend; hàm `create()` cũng không kiểm tra tính nhất quán giữa `originalFilename`, `fileExtension` và `docType`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/binary/zip.ts:56, 81-99, 212-215`: kiểm tra giới hạn trước khi giải nén dựa vào header, thiếu giới hạn byte trong stream `inflateRaw()`.
- `plugins/office-webapp/web/src/app/core/binary/ole2.ts:46, 55-75`: `fatSectorIds` không kiểm tra giới hạn `sectorCount` của buffer đầu vào hay độ dài tối đa thực tế.
- `plugins/office-webapp/web/src/app/core/office/doc.ts:185-192, 563-591`: `parsePieceTable` không tổng hợp giới hạn ký tự và xử lý lệch chỉ số khi truncated.
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/service/OfficeDocumentService.java:28-30, 68-76, 301-329`.

## 3. Các bước tái hiện

1. Tạo file ZIP/DOCX ~1 MB có 1 entry nén raw-deflate 500 MB dữ liệu 0x00, sửa Central Directory `uncompressedSize = 1000` -> mở trong editor -> `inflateRaw` cấp phát tràn RAM.
2. Tạo OLE2 v4 ~4.1 MB chứa 980 DIFAT sector với các slot trỏ lặp sector `0` -> mở như `.doc` -> cấp phát `Uint32Array(1_000_000 * 1024)`.
3. Đổi tên một file `.docm` (có `word/vbaProject.bin`) thành `payload.docx` rồi upload lên Backend ERP -> `validateMagic` cho qua hợp lệ.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Giải nén ZIP (`zip.ts`) | Tin `uncompressedSize` ở Central Directory, buffer không giới hạn | Đọc `DecompressionStream` theo từng chunk và hủy ngay (`controller.terminate`/abort) nếu tổng byte thực vượt `MAX_TOTAL_UNCOMPRESSED` hoặc tỷ lệ giải nén thực vượt `MAX_RATIO` |
| Đọc OLE2 / Piece Table (`ole2.ts`, `doc.ts`) | Cho phép cấp phát 2–4 GB từ vài trăm KB/4 MB đầu vào | Giới hạn số FAT sector hợp lệ theo kích thước file, đặt trần tổng ký tự giải mã trong `parsePieceTable`, giữ đồng bộ `cp` khi piece lỗi |
| Backend `validateMagic()` & `create()` | Chỉ xem 4 byte `PK`, bỏ lọt `.docm` đổi tên & zip bomb | Kiểm tra entry ZIP thực tế (`vbaProject.bin`, tỷ lệ & kích thước giải nén tối đa), ràng buộc `fileExtension` khớp `originalFilename` & `docType` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `inflateRaw()` trong `zip.ts` giới hạn cứng kích thước giải nén thực trên từng entry và tổng toàn file trước khi ghép buffer hoàn chỉnh.
- **AC-2**: `ole2.ts` và `doc.ts` chặn mọi cấu trúc lặp sector / piece amplification vượt ngưỡng an toàn (trả lỗi đọc file sạch, không OOM), đồng thời giữ khớp offset `cp` với `fullText`.
- **AC-3**: Backend `OfficeDocumentService.validateMagic()` đọc cấu trúc ZIP an toàn để từ chối file chứa `vbaProject.bin` (mã lỗi `OFFICE_MACRO_FILE_UNSUPPORTED`), chặn zip bomb, và đồng bộ kiểm tra extension/docType ở `create()`.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: `zip.ts` giới hạn kích thước giải nén thực trên từng entry và tổng package trước khi ghép buffer; `ole2.ts`/`doc.ts` chặn vòng lặp sector / piece amplification vượt ngưỡng và giữ đúng ánh xạ offset `cp`; Backend `OfficeDocumentService` kiểm tra cấu trúc ZIP từ chối `vbaProject.bin` (`OFFICE_MACRO_FILE_UNSUPPORTED`), zip bomb và đồng bộ phần mở rộng.
- **Kiểm chứng**: `npm run office:test` **568/568** PASS; `npm run office:server:test` (`OfficeDocumentValidationTest` và integration test) **19/19** PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
- **QA (`2026-11-29`)**: `npm run office:test` **578/578** gồm giới hạn inflate thực tế, chặn sector/piece OLE2 và giữ offset `cp`; `npm run office:server:test` **20/20, 0 skip** — `OfficeDocumentValidationTest` từ chối `vbaProject.bin`, zip bomb, magic sai; `OfficeDocumentServicePostgresTest` từ chối `.docm`/`.dotm` bằng `OFFICE_MACRO_FILE_UNSUPPORTED` và magic OLE2/RTF sai bằng `OFFICE_INVALID_MAGIC_BYTES`. Ký tại [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
