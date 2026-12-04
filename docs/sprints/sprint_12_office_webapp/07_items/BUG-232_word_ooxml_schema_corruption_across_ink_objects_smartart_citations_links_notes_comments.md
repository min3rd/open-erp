# BUG-232: Sai chuẩn XSD OOXML trên các module Ink, Video, Object, Arrange, SmartArt, Citations, Section, Theme, Link, TOC, Notes và Comments gây Word báo lỗi hỏng file

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-232` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md), [BUG-217](./BUG-217_word_pdf_export_text_layer_offset_and_docx_save_roundtrip.md) |
| **Owner** | Frontend OOXML Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Rà soát 25 module OOXML authoring phát hiện nhiều vị trí xuất XML sai thứ tự/thiếu thuộc tính bắt buộc theo ECMA-376 hoặc để lại `r:id` treo, khiến Microsoft Word hiện hộp thoại *"We found a problem with some content"* hoặc làm biến dạng đối tượng khi mở lại:

1. **Ink (`word-ink.ts`)**: `WORD_INK_Y_OFFSET = 0.2216` kẹp toàn bộ nét vẽ nằm ở 22.16% phía trên trang về `y = 0` khi lưu rồi kéo xuống `22.16%` khi mở lại (**làm bẹp chữ ký/nét vẽ đầu trang thành đường thẳng ngang**). Ngoài ra bounding box không bao giờ cập nhật sau nét đầu tiên (do lọc `mc:AlternateContent` trực tiếp trên `w:p` thay vì bên trong `<w:r>`), `addRelationship` lỗi nếu `.rels` tự đóng `<Relationships .../>`, và `clearInk` để sót `<w14:contentPart>` + `_InkStrokes`.
2. **Video, Shape/Picture & Group (`word-insert.ts`, `word-object.ts`, `word-arrange.ts`, `word-smartart.ts`)**:
   - `insertWordVideo` tạo `<a:hlinkClick/>` thiếu `r:id`, `<wp15:webVideoPr>` sai parent/namespace bên trong `pic:cNvPicPr`, và `<a:blip/>` thiếu `r:embed`.
   - `word-object.ts`: `setPictureTransparency`, `setPrst`, `writePictureLine`, `writePictureEffects`, `writeStyleMarker` dùng `.push()` chèn node sau `<a:extLst>`, vi phạm thứ tự XSD `CT_ShapeProperties` & `CT_Blip`.
   - `word-arrange.ts`: tạo `<wpg:wgpPr>` không tồn tại trong chuẩn `[MS-ODRAWXML]`, gán `wp:anchor/@hidden` không tồn tại (chuẩn dùng `wp:docPr/@hidden`), `wp14:anchorId` ghi số thập phân thay vì 8 ký tự hex, `ensureFloating` ghi đè wrap mode (`square`/`tight`) & góc xoay về mặc định, group/ungroup đánh rơi thuộc tính `pictureStyle`/`border`/`crop`/`smartArt`.
   - `word-smartart.ts`: nhánh `if (!smartArt?.dataRoot) return;` biến vòng lặp đệ quy `if (run.group)` thành dead code (mất SmartArt trong nhóm khi save), `<dgm:relIds>` thiếu `r:qs` & `r:cs` bắt buộc, `wp:docPr/@id` dùng `.length + 1` dễ trùng ID, `addRelationship` bỏ qua `rId` trả về.
3. **Citations, Section, Theme, Settings, Save & Synthetic (`word-citations.ts`, `word-section.ts`, `word-theme.ts`, `word-settings.ts`, `docx-save.ts`, `word-synthetic.ts`)**:
   - `word-citations.ts`: thiếu `<b:NameList><b:Person>` trong cả parser và writer (không đọc được tác giả Word); `ensureSourcesRoot` ghi cứng `customXml/item1.xml` **ghi đè phá hủy XML trang bìa/metadata có sẵn của Word**.
   - `word-section.ts`: `setHeaderFooterText` `.unshift(<w:r>)` đặt run **trước `<w:pPr>`** (vi phạm `CT_P`) và ghi đè nhầm `w:fldChar` `PAGE` phức hợp; `setColumns`/`setPageBorder`/`setLineNumbering`/`setPageSetup`/`setPageNumbering` dùng anchor thủ công sai thứ tự `CT_SectPr`; `setPageColor` không bật `<w:displayBackgroundShape/>` trong `settings.xml`.
   - `word-theme.ts`: `applyStyleSet` nhân đôi cỡ chữ `HEADING_SIZES` vốn đã ở đơn vị half-points (`32 * 2 = 64` = 32pt) và không dùng `CT_RPR_ORDER`; `word-synthetic.ts` đẩy `w:shd` trước `w:u` và bỏ `block.nested`; `word-settings.ts` sai thứ tự `CT_Settings` và viết nhầm `w:mathPr`; `docx-save.ts` chỉ whitelist `word/_rels/document.xml.rels` và `word/theme/theme1.xml` (mất sửa đổi khi `mainDocumentPath`/`theme` khác tên).
4. **Hyperlinks, Bookmarks, Notes, Comments & Ký tự điều khiển XML**:
   - `word-link.ts`: khi `<Relationship Type="..." Target="..." Id="rId5"/>` có `Id` đứng sau `Target`, regex `existing[0]` dừng tại `Target`, `Id` trả `null` và rớt về `'rIdLink1'` giả (dangling `r:id`); `atOffset === undefined` thiếu `xmlns:r` và `xmlNode`.
   - `word-toc.ts`: `addBookmark` bỏ qua bookmark `_Toc*`/`_GoBack`/bảng khi tính max ID -> trùng `w:id`; `removeBookmark` để lại `bookmarkEnd` mồ côi khi vắt nhiều đoạn; `insertToc` dùng `atBlockIndex` cũ sau `removeToc` làm chèn lệch vị trí.
   - `word-notes.ts`: `deleteNote` chỉ lọc con trực tiếp của `w:p` (sót reference trong `w:ins`/`w:hyperlink`) và không đánh số lại superscript trên thân bài; `setNoteNumbering` xóa sạch `w:pos`/`w:numStart` cũ và cho phép `eachPage` trên endnotes.
   - `comments.ts`: `applyCommentAnchor` bỏ qua comment trên block bảng (`comments.xml` bị mồ côi); không escape `paraId`/`parentPara`; sinh `randomParaId()` tạm làm đứt `commentsExtended.xml`; reply cấp 2 bị ẩn khi xem/xóa; `stripAnchors` xóa nguyên cả `<w:r>` nếu run vừa chứa text/ảnh vừa chứa `commentReference`.
   - `odt-save.ts`, `comments.ts`, `word-notes.ts`, `word-section.ts`, `docx-save.ts`: thiếu thoát XML / loại bỏ ký tự điều khiển XML 1.0 cấm (`\x00-\x08\x0B\x0C\x0E-\x1F\x7F`).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `word-ink.ts:35-38, 140-141, 197-207, 327-334, 424-436, 586-594`
- `word-insert.ts:186-220`; `word-object.ts:206-219, 277-349`; `word-arrange.ts:45-56, 65, 142-148, 250-269, 282, 320-381`; `word-smartart.ts:68-77, 152-167, 200-208`
- `word-citations.ts:21, 34-37, 146-168, 192-204`; `word-section.ts:154-174, 225-272, 301-353`; `word-theme.ts:205-239`; `word-synthetic.ts:373-383, 445-564`; `word-settings.ts:54-75`; `docx-save.ts:42-53, 87, 116, 124-132`
- `word-link.ts:8-73`; `word-toc.ts:17-68, 104-134`; `word-notes.ts:130-186, 382-388`; `comments.ts:144-285`; `odt-save.ts:6-13, 112`

## 3. Các bước tái hiện

1. Vẽ ink ở 2 inch đầu trang -> Lưu `.docx` -> Mở lại: nét vẽ bị bẹp thẳng ngang tại `y = 22.16%`.
2. Thêm viền/độ trong suốt vào ảnh Word có `<a:extLst>` hoặc Group 2 hình hoặc chèn Video/SmartArt -> Lưu `.docx` -> mở bằng Microsoft Word (báo lỗi XML).
3. Chỉnh Section có `titlePg` bật 2 cột hoặc mở file có Cover Page (`customXml/item1.xml`) rồi thêm Citation -> Save `.docx`.

## 4. Kết quả thực tế vs. Kỳ vọng

| Nhóm module | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Ink / Objects / Arrange / SmartArt | Mất nét đầu trang, chèn element ngoài chuẩn XSD sau `extLst`, thẻ không tồn tại `<wpg:wgpPr>`, thiếu `r:qs`/`r:cs` | Chuẩn hóa tọa độ Ink không cắt phần đầu trang, luôn dùng `insertInSchemaOrder`, phát sinh XML đúng chuẩn `[MS-ODRAWXML]`/ECMA-376 |
| Citations / Section / Theme / Settings / Save | Ghi đè `item1.xml`, đặt `<w:r>` trước `<w:pPr>`, nhân đôi cỡ heading | Tìm đúng part `<b:Sources>` hoặc `itemN.xml` trống, dùng `CT_SECTPR_ORDER`/`CT_RPR_ORDER`/`CT_SETTINGS_ORDER`, giữ nguyên cỡ half-point |
| Link / TOC / Notes / Comments | Trùng bookmark/rId giả, comment mồ côi trên bảng, mất text khi xóa comment | Quét đầy đủ ID XML hiện có (kể cả `_Toc*` và lồng), neo comment cả trên ô bảng, thoát XML & lọc control char toàn cục |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Sửa chuẩn hóa Ink `buildInkml`/`parseInkml` giữ nguyên tọa độ `y < 0.2216`, cập nhật bounding box sau mọi nét vẽ và dọn sạch anchor khi `clearInk`.
- **AC-2**: Áp dụng `insertInSchemaOrder` cho `word-object.ts`, `word-section.ts`, `word-theme.ts`, `word-settings.ts`, `word-synthetic.ts`; sửa XML schema cho `insertWordVideo`, `word-arrange.ts`, `word-smartart.ts`, `word-citations.ts`, `word-link.ts`.
- **AC-3**: Sửa toàn bộ lỗi quản lý ID/cleanup ở `word-toc.ts`, `word-notes.ts`, `comments.ts` và thêm bộ lọc ký tự điều khiển XML 1.0 + escape attribute ở mọi nơi serialize XML thủ công; kiểm chứng mở lại toàn bộ kịch bản trên **Microsoft Word thật (`COM_OK=True`)**.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Nội dung | Cơ chế trong mã | Bằng chứng (smoke) |
| :--- | :--- | :--- | :--- |
| AC-1 | Ink giữ `y` đầu trang, bbox cập nhật, `clearInk` dọn anchor | `buildInkml` ghi `oerp:calibrated="exact"` và scale `y` theo toàn trang; offset `0.2216` chỉ còn áp cho file legacy `calibrated="word"`; `inkBounds()` tính lại từ `document.inkStrokes` mỗi lần vẽ; `clearInk` xoá `w14:contentPart`/`w:contentPart` + bookmark `_InkStrokes` + part InkML | `BUG-232 word-ink preserves top y=0.05, updates bounds on stroke 2, clearInk removes anchor & bookmark` → `topPointY 0.05`, `firstPosY 483870`, `updatedExtentCy 9090660` |
| AC-2 | `insertInSchemaOrder` + schema Video/Arrange/SmartArt/Citations/Link/Theme/Synthetic | `word-object.ts` dùng `insertInSchemaOrder` cho `a:ln`/`a:extLst`/`a:srcRect`; `insertWordVideo` có `a:hlinkClick/@r:id`, `a:blip/@r:embed`, `wp15:webVideoPr` trong `pic:cNvPr/a:extLst`; `word-arrange.ts` bỏ `wpg:wgpPr`, `wp:docPr/@hidden`, `wp14:anchorId` 8 hex; `word-smartart.ts` có `r:qs`/`r:cs`; `word-citations.ts` đọc/ghi `b:NameList` và cấp `customXml/itemN.xml` mới; `word-theme.ts` dùng half-point trực tiếp (không ×2); `word-synthetic.ts` phát `w:u` trước `w:shd` trước `w:vertAlign` và giữ `block.nested` | `BUG-232 insertWordVideo …`, `BUG-232 arrange …`, `BUG-232 citations …`, test mới `BUG-232 word-object inserts a:ln and a:alphaModFix before a:extLst` (`spNames [a:xfrm,a:prstGeom,a:ln,a:extLst]`, `blipNames [a:alphaModFix,a:extLst]`) và `BUG-232 synthetic save emits run properties in CT_RPr order` (`[w:u,w:shd,w:vertAlign]`); theme đã phủ bởi `word style set round-trip` (`w:val="36"`) |
| AC-3 | ID/cleanup TOC–notes–comments + escape/control char | `word-toc.ts` lấy max id từ **mọi** `bookmarkStart/End` trong `xmlRoot` (gồm `_Toc*`) và xoá start/end theo id xuyên đoạn; `word-notes.ts` `deleteNote` đệ quy vào `w:ins`/`w:hyperlink`, đánh số lại label, `setNoteNumbering` giữ `w:pos`/`w:numStart` và ép endnote `eachPage`→`eachSect`; `comments.ts` neo được block bảng, `threadOf` gom reply cấp 2, `stripAnchors` giữ text trong run hỗn hợp, `paraId` đồng bộ giữa `comments.xml` và `commentsExtended.xml`; `xml.ts` `escapeXml` lọc `\x00-\x08\x0B\x0C\x0E-\x1F\x7F` và escape `&<>"` | `BUG-232 bookmark …`, `BUG-232 comments …`, `BUG-232 word-link reverse attrs, word-notes …` (`rel rIdRev99`, `label 1`, `restart eachSect`) |
| AC-3 (Word thật) | Mở lại trên Microsoft Word (`COM_OK=True`) | — | **Chưa chạy được trong CI headless** — chuyển QA thực hiện trên Word 16 cùng bộ file mẫu; phần logic đã phủ 10 smoke test |

Tổng: **10 test BUG-232** (8 có sẵn + 2 thêm), `npm run office:test` → **530 passed, 0 failed**; i18n **1055/0**, build PASS, parity **0 lỗi**. Trạng thái `Resolved`, chờ QA xác nhận `Done` (kèm phép thử Word COM).

