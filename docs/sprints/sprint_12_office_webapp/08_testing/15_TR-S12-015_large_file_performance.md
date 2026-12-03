# [TR-S12-015] Tối ưu hiệu năng xử lý file Office lớn — PDF 546 trang, DOCX 1,2 MB

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S12-015 / Performance test report / Sprint 12 |
| Trạng thái / phiên bản / ngày | ✅ **ĐẠT** / 1.0 / 2026-12-03 |
| Baseline | `cb109510` + thay đổi tối ưu trong working tree |
| Dữ liệu đo | `word-real-proposal.pdf` (5.533.633 B, 546 trang), `sample-real-proposal.docx` (1.202.637 B), `sample-smartart.pptx` |
| Công cụ | `plugins/office-webapp/web/scripts/bench-office-large.mts` (`npm run office:bench:large`) |

---

## 1. Thay đổi hiệu năng

| # | Thay đổi | Tác động |
| :--- | :--- | :--- |
| P1 | **Lazy PDF search index** trên Desktop/Mobile: không trích toàn bộ 546 trang khi mở file; chỉ lập chỉ mục khi người dùng mở Find, chia lô 8/16 trang và nhường main thread | File lớn mở ngay; không còn 5–6 s parse nền + cache toàn bộ run khi mở |
| P2 | `PdfDocument.pageContent` dùng **LRU 16 trang** thay vì cache vô hạn | Giảm bộ nhớ khi duyệt/tìm file nhiều trang |
| P3 | `ClientPdfReader` cache **chuỗi text** thay vì cache `PdfTextRun` cho mọi trang | Bộ nhớ thấp hơn; tìm lại toàn file gần như tức thời |
| P4 | `PdfPageRenderer` chạy được trong Node không có `Path2D` (path op thành no-op khi chỉ trích text) | Cho phép benchmark/CI text extraction trên file thật |
| P5 | Mobile thumbnail: chỉ tải trang hiện tại ±4 và theo vùng cuộn, thay vì enqueue toàn bộ 546 ảnh khi mở panel | Không treo/ngốn RAM khi mở thumbnail drawer file lớn |

## 2. Kết quả đo (Node 24, cùng máy)

| Chỉ số | Trước tối ưu | Sau tối ưu | Ghi chú |
| :--- | ---: | ---: | :--- |
| PDF open (546 trang) | 1.052 ms | 1.157 ms | Không đổi đáng kể (parse object/page tree) |
| Trích text trang đầu | 22,3 ms | 22,2 ms | |
| Trích text trang đã cache | 0,1 ms | **0,0 ms** | |
| Text runs trang 100 | 22,0 ms | 27,3 ms | |
| Text runs trang 100 (cache) | 0,1 ms | 9,0 ms | Không cache run nữa để giảm RAM |
| **Toàn bộ 546 trang text** | **6.209,8 ms** | **4.980,3 ms** | Nhanh hơn **~20%** |
| Text toàn bộ lần 2 (cache) | 10,6 ms | **0,3 ms** | Cache chuỗi text |
| RAM sau khi trích 546 trang | 408,34 MB | **361,13 MB** | Giảm **~11,5%** |
| DOCX 1,2 MB open | 978,9 ms | 846,6 ms | 543 block / 11.366 từ |
| PPTX sample open | 14,2 ms | 6,7 ms | |

> Điểm quan trọng: UI **không còn gọi** `textPages()` khi mở PDF. Với file 546 trang, người dùng thấy trang 1 ngay sau ~1,2 s parse; việc lập chỉ mục 5 s chỉ xảy ra khi bấm `Ctrl+F`, chia lô và không chặn thao tác xem/zoom.

## 3. Kiểm chứng hồi quy

| Gate | Kết quả |
| :--- | :--- |
| `npm run office:test` | **659/659** |
| `qa-pdf-viewer.mjs` | **PASS** 20 nhóm, 0 console error (search vẫn đúng sau lazy index) |
| `qa-office-open.mjs` | **PASS** |
| `office:ui:build` / `mobile:build` | **PASS** |
| Excel visual/layout + Word regression | Không đổi (thay đổi PDF/thumbnail) |

## 4. Cách tái lập

```bash
npm run office:bench:large
```

Kết quả ghi `docs/sprints/sprint_12_office_webapp/08_testing/evidence/office-large-file-bench.json`.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-03 | Đo trước/sau, lazy index, LRU, text-string cache, thumbnail lazy | Developer/QA |
