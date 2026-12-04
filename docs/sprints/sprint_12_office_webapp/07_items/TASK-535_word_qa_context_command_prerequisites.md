# TASK-535: Bổ sung tiền điều kiện để QA kiểm thử được 12 lệnh ribbon phụ thuộc ngữ cảnh

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-535` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Task (QA enablement / Test data) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | [BUG-241](./BUG-241_word_typing_duplicates_and_leaks_into_other_paragraphs.md) (soạn nội dung ổn định), `TASK-534` |
| **Owner** | QA Agent + Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` — sweep `p2` (cả 2 chế độ ribbon) |

## 1. Vấn đề

Sweep thật 182 lệnh ribbon (classic) + 113 lệnh (single) ghi nhận **12 lệnh không có hiệu ứng quan sát được** vì thiếu tiền điều kiện, nên QA **không kết luận** được là lỗi hay không:

| Tab | Lệnh | Tiền điều kiện còn thiếu |
| :--- | :--- | :--- |
| mailings | `checkErrors`, `finishMerge` | Đang có một phiên trộn thư (đã chọn nguồn dữ liệu + chèn merge field) |
| references | `updateToc`, `bibliography`, `updateIndex` | Tài liệu chưa có Mục lục / Thư mục tài liệu / Chỉ mục để cập nhật |
| review | `reviewCommentNew`, `reviewCommentPrev`, `reviewCommentNext`, `markAllRead` | Chưa có bình luận nào trong tài liệu (chuỗi điều hướng không có đích) |
| review | `inkHide`, `inkDeleteAll` | Chưa có nét mực (ink) nào trên trang |
| draw | `penFavorite`, `addPenFavorite`, `drawSelect`, `drawRuler`, `drawClear` | Chưa có nét vẽ/bút ưa thích và chưa bật canvas mực |
| home | `copy`, `paste` | Clipboard do QA kiểm soát (không đọc/ghi được clipboard hệ thống trong môi trường headless) |

## 2. Việc cần làm

- [ ] Bổ sung fixture `web/samples/qa-word-context.docx` có sẵn: mục lục, thư mục tài liệu, chỉ mục, 3 bình luận (1 đã giải quyết), 2 nét mực, 1 bảng để chạy `splitCells`.
- [ ] Bổ sung fixture `web/samples/qa-mailmerge.csv` + kịch bản 4 bước (chọn người nhận → chèn field → xem trước → hoàn tất) để chạy `checkErrors`/`finishMerge`.
- [ ] Cho driver QA ghi/đọc clipboard qua `Browser.grantPermissions({permissions:['clipboardReadWrite']})` để kiểm thử `copy`/`paste`/`cut`.
- [ ] Thêm phase `p6` (context commands) chạy 12 lệnh trên với tiền điều kiện đã có, phân loại `effect` như các phase khác.

## 3. Acceptance Criteria

- [ ] 12/12 lệnh trên được chạy với tiền điều kiện và có kết luận `pass`/`fail` rõ ràng (không còn `no-op` do thiếu dữ liệu).
- [ ] Báo cáo `word-full-qa-report.json` có mục `phases.p6` với đầy đủ 12 bước.
- [ ] Mọi lỗi phát hiện thêm được tách thành item riêng theo quy ước `BUG-24x`.

> Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) mục "Tồn đọng & phạm vi chưa kết luận".

## Kết luận QA (2026-11-30)

- Trạng thái: `Done` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (p6 14/14, p3 65/65), `08_testing/evidence/word-visual-qa-report.json`, `plugins/office-webapp/web/scripts/qa-word-visual-regression.mjs`.
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
