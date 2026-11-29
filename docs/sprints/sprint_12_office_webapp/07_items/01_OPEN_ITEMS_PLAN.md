# Kế hoạch chia gói hoàn thành Item đang mở — Sprint 12 (office-webapp)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `PLAN-S12-OPEN` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ngày lập** | `2026-11-27` |
| **Nguồn số liệu** | 56 item trong `07_items/`: **51 Open**, **5 Done** (TASK-520..524) |
| **Owner** | Điều phối viên (Developer Agent thực thi từng gói) |
| **Liên quan** | [00_ITEM_REVIEW_S12.md](./00_ITEM_REVIEW_S12.md), [00_READING_GUIDE.md](../00_READING_GUIDE.md) |

## 1. Nguyên tắc chia gói

1. **Critical trước, phụ thuộc sau**: không mở gói có Critical còn Open khi gói trước chưa đóng Critical.
2. **Mỗi gói là một nhóm sửa được độc lập** (cùng vùng mã/tầng), để một lượt build + test là kiểm chứng được.
3. **Mỗi item khi đóng phải có**: sửa mã + test hồi quy (smoke hoặc browser) + gate xanh + cập nhật trạng thái item kèm bằng chứng.
4. Trạng thái chỉ chuyển `Open → Resolved` (Developer) rồi QA mới đánh `Done`; build/test xanh **không** thay QA Done.

## 2. Sáu gói thực thi

### P1 — Toàn vẹn dữ liệu soạn thảo (7 item, 5 Critical)
| Item | Mức độ | Nội dung ngắn | Trạng thái |
| :--- | :--- | :--- | :--- |
| BUG-205 | Critical | Sửa đoạn chảy qua 2 trang làm mất nửa đoạn + mất định dạng run | **Resolved 2026-11-27** |
| BUG-206 | Critical | Áp danh sách làm hỏng numbering.xml | **Resolved 2026-11-27** |
| BUG-207 | Critical | Tách hàng bảng lồng nhau gây mất dữ liệu | **Resolved 2026-11-27 (ONLYOFFICE fragment split-row + nested table edit)** |
| BUG-208 | Critical | Edit làm mất track changes/comments/hyperlinks | **Resolved 2026-11-27** |
| BUG-222 | Critical | Bảng mới chèn mất toàn bộ sửa ô khi lưu | **Resolved 2026-11-27** |
| BUG-231 | High | Parser docx/toc/odt/rtf lệch và crash XML | **Resolved 2026-11-27** |
| BUG-232 | High | OOXML hỏng schema (ink/object/smartart/citation/link/notes/comments) | **Resolved 2026-11-27** |

**DoD P1**: mọi thao tác gõ/xóa/Enter/Backspace/dán trong đoạn & bảng đều bảo toàn nội dung và định dạng; smoke có test hồi quy cho từng bug; không còn Critical trong gói.

### P2 — An toàn & Backend (5 item, 4 Critical)
| Item | Mức độ | Nội dung ngắn | Trạng thái |
| :--- | :--- | :--- | :--- |
| BUG-219 | Critical | plugin.json thiếu id, JSON casing, gateway auth | **Resolved 2026-11-27** |
| BUG-220 | Critical | XSS lưu/file, MIME backend, sanitizer frontend | **Resolved 2026-11-27** |
| BUG-225 | Critical | Zip bomb & OLE2 OOM (DoS) | **Resolved 2026-11-27** |
| BUG-226 | Critical | RBAC/ownership/soft-delete/share bypass | **Resolved 2026-11-27** |
| BUG-227 | High | List cắt 20 dòng, race upload, OOM 25MB vs gateway 10MB | **Resolved 2026-11-27** |

**DoD P2**: backend test trên PostgreSQL/Redis thật (không H2); có test cho từng bypass/limit; API trả đúng 4 khuôn mẫu + `code` UPPER_SNAKE_CASE.

### P3 — Lưu, xuất & tài liệu (7 item, 3 Critical)
| Item | Mức độ | Nội dung ngắn | Trạng thái |
| :--- | :--- | :--- | :--- |
| BUG-221 | Critical | Ghi đè chéo tài liệu ERP, tài liệu mới không lưu được | **Resolved 2026-11-27 (Word + Excel + PPT synthetic)** |
| BUG-223 | Critical | Chèn section break xóa header/footer/watermark, hỏng rels | **Resolved 2026-11-27** |
| BUG-224 | Critical | Mail merge bỏ qua người nhận đã chọn, hỏng IF field | **Resolved 2026-11-27** |
| BUG-217 | High | PDF export lệch text layer, round-trip docx | **Resolved 2026-11-27** |
| BUG-229 | High | ERP save/export/dirty/discard race + rò rỉ bộ nhớ | **Resolved 2026-11-27** |
| BUG-230 | High | PDF tiếng Việt hỏng unicode, sai font spec | **Resolved 2026-11-27 (SFNT `/FontFile2` + `/CIDToGIDMap` + `ToUnicode`)** |
| BUG-228 | High | IME tiếng Việt & track changes khi gõ trực tiếp | **Resolved 2026-11-27** |

**DoD P3**: round-trip docx/odt/rtf giữ nguyên cấu trúc; PDF tiếng Việt đúng; không mất dữ liệu khi save/export.

### P4 — Trải nghiệm soạn thảo & phím (10 item, 7 High)
| Item | Mức độ | Nội dung ngắn | Trạng thái |
| :--- | :--- | :--- | :--- |
| BUG-209 | Critical | Nút split trên ribbon bảng không làm gì + dump drawing | **Resolved 2026-11-27** |
| BUG-210 | Critical | Mất trạng thái route-driven khi F5/Back | **Resolved 2026-11-27** |
| BUG-211 | High | Light mode hỏng tab bảng & lọc bình luận | **Resolved 2026-11-27** |
| BUG-212 | High | Ribbon tràn/bị cắt, thiếu nút Home | **Resolved 2026-11-27** |
| BUG-213 | High | Chế độ xem không khóa lệnh sửa | **Resolved 2026-11-27** |
| BUG-214 | High | Định dạng ô bảng, cut/paste, lưới gộp | **Resolved 2026-11-27** |
| BUG-215 | High | Live sync lệch selection, rich paste | **Resolved 2026-11-27** |
| BUG-216 | High | Undo/redo, thu gọn section, thiếu hook history | **Resolved 2026-11-27 (`focusout`/DOM teardown race fixed)** |
| BUG-233 | High | Phím tắt toàn cục bị chiếm, bẫy focus | **Resolved 2026-11-27** |
| BUG-234 | Medium | Print stylesheet, ink, zoom, kéo thả, header/footer, PDF viewer | **Resolved 2026-11-27** |
| BUG-235 | Medium | Chart, equation, metrics, markdown, find, spell, protect, a11y | **Resolved 2026-11-27** |

**DoD P4**: mọi lệnh ribbon có tác dụng; trạng thái URL khôi phục đúng sau F5/Back; bàn phím không bị chiếm; parity UI đo bằng `qa-word-web-365-parity.mjs` = 0 lỗi.

### P5 — Parity UI Word 365 & Mobile (9 item, 6 High)
| Item | Mức độ | Nội dung ngắn | Trạng thái |
| :--- | :--- | :--- | :--- |
| TASK-525 | High | Shell: title bar, search, File, ERP, Settings | **Resolved 2026-11-27** |
| TASK-526 | High | Ribbon overflow, classic parity, lệnh thiếu | **Resolved 2026-11-27** |
| TASK-527 | High | Đa cột, phân trang, column break (+ ONLYOFFICE layout rules) | **Resolved 2026-11-27** |
| TASK-528 | Medium | Resize bảng trên canvas, điều hướng phím | **Resolved 2026-11-27** |
| TASK-529 | Medium | Object canvas, ruler, tab, inline link | **Resolved 2026-11-27** |
| TASK-530 | Medium | Find highlight, spellcheck squiggle, authoring | **Resolved 2026-11-27** |
| TASK-531 | High | Chuẩn ERP: i18n, HttpClient, shared UI | **Resolved 2026-11-27** |
| TASK-532 | Medium | Mobile responsive + Ionic viewer parity | **Resolved 2026-11-27** |
| BUG-218 | High | Mobile: tab chết, statusbar bị cắt, bảng tràn | **Resolved 2026-11-27** |

**DoD P5**: dual-mode browser test (desktop ≥1280, mobile 390×844) 0 `console.error`, screenshot lưu; `qa-i18n-keys` 1222/0; pixel-diff 12 capture có bảng số cập nhật.

### P6 — Đóng umbrella Feature/Task (12 item)
| Item | Ghi chú |
| :--- | :--- |
| FEAT-48..51 | Feature cha; chỉ đóng khi P1–P5 và phần Excel/PPT/QA gate hoàn tất |
| TASK-471..478 | `TASK-474` (Word) đã `Resolved` chờ QA xác nhận; `TASK-475`/`TASK-476` (Excel/PPT) & QA gate giữ nguyên trạng thái riêng |
| BUG-236 | Nested table order + chiều cao ô bảng — `Resolved 2026-11-28` (trang 1 khớp XML/Word) |
| TASK-533 | W-A21 final parity — `Resolved 2026-11-28`; body trang 2/27/545 lệch Word ≤ 0,5 px, 546 trang, bodyDice 0,9759; chờ QA |

**DoD P6**: mỗi FEAT/TASK có bảng đối chiếu AC ↔ bằng chứng (test/build/screenshot) trước khi chuyển `Done` (QA/PM Gate).

## 3. Thứ tự thực thi & tiến độ

| Bước | Gói | Trạng thái | Bằng chứng |
| :--- | :--- | :--- | :--- |
| 1 | P0 baseline | **Xong** | smoke **516/516**, i18n **1055/0**, build PASS, parity **0 lỗi** |
| 2 | P1 (BUG-205..208, 222, 231, 232) | **Resolved (7/7)** | `BUG-207` hoàn thiện split-row live edit theo `sliceCellParagraphs` (`charStart`/`charEnd`) + nested table; smoke **568/568**, authoring E2E PASS (`COM_OK=True`) |
| 3 | P2 (BUG-219, 220, 225, 226, 227) | **Resolved (5/5)** | `npm run office:server:test` **19/19** trên PostgreSQL + Redis thật (`OfficeDocumentResourceGatewayTest` `CREATE 200`, `OfficeDocumentServicePostgresTest` `POSTGRES_IT_OK`); smoke **568/568** |
| 4 | P3 (BUG-217, 221, 223, 224, 228..230) | **Resolved (7/7)** | `BUG-230` SFNT `/FontFile2` + `/CIDToGIDMap` + `/W` + `ToUnicode` + `Tz`; `BUG-217` multi-page comments PDF & OOXML fixes; `BUG-221` synthetic Word/Excel/PPT; `pypdf` trích tiếng Việt chuẩn; smoke **568/568** |
| 5 | P4 (BUG-209..216, 233..235) | **Resolved (11/11)** | Sửa dứt điểm `onWordPageFocusOut`/`wordStructureEdit` race cho multi-cell Delete & Undo/Redo (`clearedOk: true`, `undoRestoredCell: true`, `redoClearedCell: true`); `qa-word-authoring-e2e.mjs` & `qa-word-web-365-parity.mjs` exit **0** |
| 6 | P5 (TASK-525..532, BUG-218) | **Resolved (9/9)** | Quy tắc layout ONLYOFFICE (`w:cantSplit`, `w:keepLines`, `w:widowControl`), **546 = 546 trang** (`errors: 0`), `qa-i18n-keys` **1222/0**, `i18n:check:strict` **0** missing, `mobile:build` & `office:ui:build` PASS |
| 7 | P6 (TASK-474, BUG-236, TASK-533 & QA Gate) | **Resolved; QA Pending** | BUG-236 nested order + TASK-533 header/body alignment: 546 trang, bodyDice **0,9759**, trang 2/27/545 lệch ≤ **0,5 px**; `office:test` **572/572**, parity & authoring E2E PASS; giữ `QA Sign-off: Pending` |

## 4. Cách kiểm chứng mỗi gói (gate chung)

```bash
npm run office:test                                         # 568 passed, 0 failed
npm run office:server:test                                  # 19 passed trên PostgreSQL + Redis thật
node plugins/office-webapp/web/scripts/qa-i18n-keys.mjs     # 1222 key x 13 locale + standalone, 0 missing
npm run i18n:check:strict                                   # web & mobile 3266 keys, 0 missing
npm run office:ui:build && npm run mobile:build             # build Web + Mobile PASS
node plugins/office-webapp/web/scripts/qa-word-authoring-e2e.mjs   # exit 0, COM_OK=True
node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs  # exit 0, desktop + mobile 390x844
```

Riêng P2 thêm: `./mvnw -pl plugins/office-webapp test` trên PostgreSQL + Redis thật (`npm run infra`).
Riêng P5 thêm: `qa-parity-capture.mjs verify546 base` giữ nguyên `546` trang (`errors: 0`).

## 5. Lịch sử cập nhật

| Ngày | Nội dung |
| :--- | :--- |
| 2026-11-27 | Lập kế hoạch 6 gói; P0 baseline xanh; P1..P4 khởi đầu với BUG-205..214, BUG-221..224, BUG-231..232. |
| 2026-11-27 | Tham khảo kiến trúc **ONLYOFFICE** (`sdkjs/word` split-row fragment slicing + `w:cantSplit`/`w:keepLines`/`w:widowControl`, `core/PdfWriter` SFNT `/FontFile2` + `/CIDToGIDMap` + `/W` + `ToUnicode` + `Tz`) hoàn thiện **toàn bộ 31 Bug + 8 Task Word + `TASK-474`** thành `Resolved` (chờ QA): `BUG-207`, `BUG-214..221`, `BUG-225..230`, `BUG-233..235`, `TASK-525..532`, `TASK-474`. Sửa lỗi `onWordPageFocusOut`/`wordStructureEdit` khi `wordDomVersion` tái tạo trang khiến multi-cell `Delete` & `Ctrl+Z/Y` ổn định. Gates: `office:test` **568/568**, `office:server:test` **19/19** (Postgres+Redis), `qa-i18n-keys` **1222/0**, `i18n:check:strict` **0**, `office:ui:build` & `mobile:build` PASS, `qa-word-authoring-e2e.mjs` (`clearedOk: true`, `undoRestoredCell: true`, `redoClearedCell: true`, `COM_OK=True`), `qa-word-web-365-parity.mjs` exit **0**, `qa-parity-capture.mjs` **546/546** (`errors: 0`). `QA Sign-off: Pending`. |
