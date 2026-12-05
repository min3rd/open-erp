# Kế hoạch chia gói hoàn thành Item đang mở — Sprint 12 (office-webapp)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `PLAN-S12-OPEN` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ngày lập** | `2026-11-27` |
| **Nguồn số liệu** | Cập nhật 2026-12-04: **toàn bộ item Word/Excel/PDF `Done`/`Resolved`** (Word 47/47 · Excel 26/26 · PDF `TASK-477` 13/13 AC); **0 `Critical`/`High`/`Medium`** tồn đọng. QA retest toàn Sprint 2026-12-04 ([TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) xác nhận `BUG-276`/`BUG-277`/`BUG-278` vẫn `Resolved`; `BUG-279` (dark URL standalone) và `BUG-280` (Excel context menu overflow) đã **`Resolved` & retest**; đợt kiểm chứng lại phát hiện và sửa tiếp `BUG-281` (formula engine lệch Office), `BUG-282` (table style gallery alias/audit), `BUG-283` (native spellcheck gạch sai), `BUG-284` (Shift+Click vùng ô bảng), `BUG-285` (thiếu phím tắt Excel), `BUG-286` (thiếu drag-move vùng ô). Còn **2 Open backlog PowerPoint**: `TASK-476` (tạm dừng) và `TASK-548` (QA/tài liệu PPT), **ngoài phạm vi đóng Sprint 12**. Sprint đủ điều kiện DoD `0 Critical/High` theo [REV-S12-001](../09_review/01_REV-S12-001_sprint_12_dod_review.md). |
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
| BUG-219 | Critical | plugin.json thiếu id, JSON casing, gateway auth | **Done (QA 2026-11-29)** |
| BUG-220 | Critical | XSS lưu/file, MIME backend, sanitizer frontend | **Done (QA 2026-11-29)** |
| BUG-225 | Critical | Zip bomb & OLE2 OOM (DoS) | **Done (QA 2026-11-29)** |
| BUG-226 | Critical | RBAC/ownership/soft-delete/share bypass | **Done (QA 2026-11-29)** |
| BUG-227 | High | List cắt 20 dòng, race upload, OOM 25MB vs gateway 10MB | **Done (QA 2026-11-29)** |

**DoD P2**: backend test trên PostgreSQL/Redis thật (không H2); có test cho từng bypass/limit; API trả đúng 4 khuôn mẫu + `code` UPPER_SNAKE_CASE. **ĐẠT 2026-11-29**: `office:server:test` 20/20, 0 skip trên PostgreSQL 16 + MinIO thật.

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
| BUG-237 | High | Ribbon Trang chủ: entry overflow chết, popover neo sai, gallery/Editing bị cắt, thiếu strike/sub/sup, icon mờ | **Resolved 2026-11-29** (QA evidence gắn, chờ QA ký) |
| BUG-238 | High | Layout tổng thể + ribbon 9 tab còn lại: dải 44 px cắt nội dung, classic mất ~40 % lệnh, 19/34 control chết, thiếu tab Vẽ/Thiết kế/Thư tín, nhãn classic chồng nhau | **Resolved 2026-11-29** (QA evidence gắn, chờ QA ký) |
| BUG-239 | High | Vỏ panel phải + lớp phủ + bố cục editor: reserve 344 lệch chiều rộng panel (hở 20–32 px / phủ 208 px), ESC và click-ngoài không đóng, mobile panel 321 px lệch x=69, `?drawer=` rơi (`clipboardPane`) hoặc không mở (`stylesPane`), 3 danh sách panel lệch nhau, z-index rải rác (toast dưới popover), popover tràn viewport | **Resolved 2026-11-29** (QA evidence gắn, chờ QA ký) |
| TASK-534 | High | Đào sâu Vẽ / Thiết kế / Thư tín + hết tràn nhóm WordArt ở 1440 px | **Resolved 2026-11-29** (chờ QA ký) |

**DoD P5**: dual-mode browser test (desktop ≥1280, mobile 390×844) 0 `console.error`, screenshot lưu; `qa-i18n-keys` 1222/0; pixel-diff 12 capture có bảng số cập nhật.

### P6 — Đóng umbrella Feature/Task (12 item)
| Item | Ghi chú |
| :--- | :--- |
| FEAT-48..51 | **FEAT-48/49/51 `Done` 2026-12-03** sau PDF gate; FEAT-50 giữ `Open` vì PowerPoint tạm dừng (ngoài phạm vi đóng Sprint 12) |
| TASK-471..478 | `TASK-474` (Word) + `TASK-475` (Excel) + `TASK-477` (PDF) **`Done`**; `TASK-478` **`Done`** phạm vi Word/Excel/PDF; `TASK-476` (PowerPoint) **⏸ tạm dừng** và `TASK-548` (QA/tài liệu PPT) giữ `Open` backlog, ngoài phạm vi đóng Sprint 12 |
| BUG-236 | Nested table order + chiều cao ô bảng — **`Done` (QA 2026-11-29)** (trang 1 khớp XML/Word) |
| TASK-533 | W-A21 final parity — **`Done` (QA 2026-11-29)**; body trang 2/27/545 lệch Word ≤ 0,5 px, 546 trang, bodyDice 0,9759; residual trang 510–520 được chấp nhận trong `TR-S12-005` |

**DoD P6**: mỗi FEAT/TASK có bảng đối chiếu AC ↔ bằng chứng (test/build/screenshot) trước khi chuyển `Done` (QA/PM Gate). Nhóm Word đã ký QA **47/47 `Done`**; backend đã chạy thật trên PostgreSQL 16 + MinIO (`office:server:test` 20/20, 0 skip).

## 3. Thứ tự thực thi & tiến độ

| Bước | Gói | Trạng thái | Bằng chứng |
| :--- | :--- | :--- | :--- |
| 1 | P0 baseline | **Xong** | smoke **516/516**, i18n **1055/0**, build PASS, parity **0 lỗi** |
| 2 | P1 (BUG-205..208, 222, 231, 232) | **Done (7/7; QA 2026-11-29)** | `BUG-207` hoàn thiện split-row live edit theo `sliceCellParagraphs` (`charStart`/`charEnd`) + nested table; smoke **568/568**, authoring E2E PASS (`COM_OK=True`) |
| 3 | P2 (BUG-219, 220, 225, 226, 227) | **Done (5/5; QA 2026-11-29)** | `npm run office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật (`OfficeDocumentResourceGatewayTest` `CREATE 200`, `OfficeDocumentServicePostgresTest` `POSTGRES_IT_OK`); smoke **568/568** |
| 4 | P3 (BUG-217, 221, 223, 224, 228..230) | **Done (7/7; QA 2026-11-29)** | `BUG-230` SFNT `/FontFile2` + `/CIDToGIDMap` + `/W` + `ToUnicode` + `Tz`; `BUG-217` multi-page comments PDF & OOXML fixes; `BUG-221` synthetic Word/Excel/PPT; `pypdf` trích tiếng Việt chuẩn; smoke **568/568** |
| 5 | P4 (BUG-209..216, 233..235) | **Done (11/11; QA 2026-11-29)** | Sửa dứt điểm `onWordPageFocusOut`/`wordStructureEdit` race cho multi-cell Delete & Undo/Redo (`clearedOk: true`, `undoRestoredCell: true`, `redoClearedCell: true`); `qa-word-authoring-e2e.mjs` & `qa-word-web-365-parity.mjs` exit **0** |
| 6 | P5 (TASK-525..532, BUG-218) | **Done (9/9; QA 2026-11-29)** | Quy tắc layout ONLYOFFICE (`w:cantSplit`, `w:keepLines`, `w:widowControl`), **546 = 546 trang** (`errors: 0`), `qa-i18n-keys` **1222/0**, `i18n:check:strict` **0** missing, `mobile:build` & `office:ui:build` PASS |
| 7 | P6 (TASK-474, BUG-236, TASK-533 & QA Gate) | **QA ACCEPTED — Word 47/47 `Done` (32 Bug + 15 Task)** | BUG-236 nested order + TASK-533 header/body alignment: 546 trang, bodyDice **0,9759**, trang 2/27/545 lệch ≤ **0,5 px**; bổ sung Table Properties/Split/nested merge; `office:test` **578/578**, `office:server:test` **20/20** trên PostgreSQL 16 + MinIO thật, 0 skip, i18n **1243/0**, authoring/parity/formats/table-props/merged-cells E2E PASS; sign-off [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 4. Cách kiểm chứng mỗi gói (gate chung)

```bash
npm run office:test                                         # 639 passed, 0 failed
npm run office:server:test                                  # 16 passed; PostgreSQL/MinIO skip khi Docker tắt
node plugins/office-webapp/web/scripts/qa-i18n-keys.mjs     # 1539 key x 13 locale + standalone, 0 missing
npm run i18n:check:strict                                   # web & mobile 3266 keys, 0 missing
npm run office:ui:build && npm run mobile:build             # build Web + Mobile PASS
node plugins/office-webapp/web/scripts/qa-word-authoring-e2e.mjs   # exit 0, COM_OK=True
node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs  # exit 0, desktop + mobile 390x844
node plugins/office-webapp/web/scripts/qa-word-formats.mjs         # 10 desktop + 5 mobile PASS
node plugins/office-webapp/web/scripts/qa-word-table-props-e2e.mjs # Table Properties/Split/nested merge PASS
node plugins/office-webapp/web/scripts/qa-word-merged-cells.mjs    # cần static server 4352; merge/split + 546 trang PASS
```

Riêng P2 thêm: `npm run office:server:test` trên PostgreSQL + MinIO thật (`docker compose up -d postgres-primary minio`). Gate backend 2026-11-29 đạt **20/20, 0 skip**; không còn bug backend `Resolved`.
Riêng P5 thêm: `qa-parity-capture.mjs verify546 base` giữ nguyên `546` trang (`errors: 0`).
Riêng Excel (2026-12-03): `qa-excel-full-ui-audit.mjs` (authoring/ribbon_sweep/shell_and_modes/persist/visual_mobile_dark) **0 finding**, `qa-excel-ui-layout-audit.mjs` **0 occlusion**, `qa-excel-visual-regression.mjs` **12/12 drift 0.00%**, `npm run office:evidence:excel` **155 case kỳ vọng độc lập PASS + 649 scalar/635 đánh giá + 38 array khớp Excel 16.0 COM, 0 lệch (486/505 hàm)** (505 hàm đăng ký; 746 probe tên hàm `UNVERIFIED`), recalc 10k **~94-101 ms**.

## 5. Lịch sử cập nhật

| Ngày | Nội dung |
| :--- | :--- |
| 2026-11-27 | Lập kế hoạch 6 gói; P0 baseline xanh; P1..P4 khởi đầu với BUG-205..214, BUG-221..224, BUG-231..232. |
| 2026-11-29 | **QA SIGN-OFF NHÓM WORD**: hoàn thiện Table Properties + Split Table + gộp ô chứa bảng lồng; 42 item Word frontend chuyển `Done`, 5 bug backend chờ integration; gate `office:test` 578/578, i18n 1243/0, backend 16/16 (PG/MinIO skip), 5 E2E Word PASS; residual trang 510–520 chấp nhận. Chi tiết: [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md). |
| 2026-11-29 | **BACKEND INTEGRATION THẬT — 47/47 item Word `Done`**: PostgreSQL 16 + MinIO thật; `office:server:test` **20/20, 0 skip** (`POSTGRES_IT_OK`, `MINIO_IT_OK`); 5 bug backend `BUG-219/220/225/226/227` chuyển `Done`; evidence [office-backend-it-2026-11-29.txt](../08_testing/evidence/office-backend-it-2026-11-29.txt). |
| 2026-11-29 | **BUG-237 — Ribbon Trang chủ (yêu cầu trực tiếp của chủ dự án)**: sửa 13 lỗi UI/chức năng của tab Home. Entry menu `...` hoạt động lại (`ribbonControl:*` + neo popover theo trigger, hết popover ở `(8,8)`); single-line đủ 5 nhóm ở 1440 với style pill, bỏ launcher giả, thêm strike/sub/sup (font box 118 px); classic 5 style card 64×56 + nhóm Editing 88×92 không tràn border/caption; Format Painter armed (`cursor: copy`); hết 404 calibration (manifest index); bỏ 2 mục thụt lề trùng; sửa 2 key i18n. Gates: `office:ui:build` PASS, `office:test` **578/578**, `i18n:check:strict` **0 missing**, `qa-word-web-365-parity.mjs` exit **0** (0 `console.error`, mobile 390×844 `overflow 0`, `minTouchH 40`); 6 screenshot `word-home-ribbon-*.png`. Chi tiết: [BUG-237](./BUG-237_word_home_ribbon_ui_and_command_gaps.md). |
| 2026-11-29 | **BUG-237 (bổ sung) — icon ribbon sắc nét**: thay artwork Word 2048×2048 và ảnh pixel-trace 13×14 bằng **Fluent UI System Icons (MIT)** trên lưới 16 px — 94 glyph ribbon + 57 glyph shell vendored trong `word-ribbon-icons.ts`, sinh bằng `npm run icons:word`; `currentColor` cho cả light/dark. Quét DOM 7 tab: 0 svg off-grid/pixel-trace. Gates lại: `office:test` **578/578**, parity exit **0** (0 `console.error`), `i18n:check:strict` **0 missing**; before/after 2× trong `word-home-icons-*.png`. |
| 2026-11-29 | **BUG-238 — Layout tổng thể + ribbon 9 tab còn lại (yêu cầu trực tiếp của chủ dự án)**: viết lại layout engine ribbon — single-line 44 px không còn cắt nội dung, classic **104 px** (body 74 + caption 16) có xếp **cột kiểu Word** (`column wrap`, 1 tile lớn hoặc 3 hàng 24 px/cột) nên hết nhãn chồng nhau ở Bố cục/Xem lại/Tham chiếu; bỏ toàn bộ `width`/`height` cứng theo `data-group` + hack `top:-11px`/`flex-wrap:nowrap`; `wordClassicGroups()` lấy thẳng tập desktop `WORD_RIBBON` (xoá `CLASSIC_EXTRA_ITEMS`) → classic có **42 nhóm / 216 control**; mở rộng dispatcher (**35 control, 31 popover + 5 action**, `uncapturedGroups 0`) + script audit tĩnh `qa-ribbon-audit.mjs`; thêm 3 tab còn thiếu (**Vẽ, Thiết kế, Thư tín**, tổng **10 tab**); sửa `select` Thu phóng luôn 50 %; thêm key `office.rb.notOnWeb` cho 13 locale × 4 bản mirror; gate mở rộng `ribbonTabsCheck` (10 tab × 2 chế độ). Gates: `office:ui:build` PASS, `office:test` **578/578**, `i18n:check:strict` **0 missing**, audit exit **0**, parity exit **0** (`clip:false` 10/10 tab, `labelClip 0`, `classicOverflow 0`, bảng 1→2, mobile 390×844 `overflow 0`/`minTouchH 40`); 21 screenshot `word-ui-365-tab-*.png`. Chi tiết: [BUG-238](./BUG-238_word_ribbon_tabs_layout_and_command_parity.md). |
| 2026-11-29 | **BUG-239 — Vỏ panel phải + lớp phủ + bố cục editor (yêu cầu trực tiếp của chủ dự án: "hoàn thiện layout tổng thể của word từ editor đến cách bố trí panel, modal")**: gom **3 danh sách panel lệch nhau** (48/47/24) về **một registry** `core/office/word-panels.ts` (50 panel: id, width, inset, url); reserve canvas bind từ TS (`--op-word-panel-w` = width + inset) và padding = reserve **+ 8 px** → hết hở 20–32 px và hết panel ERP phủ 208 px lên trang; `Escape` đóng panel + xoá `?drawer=` + trả focus; thêm `.op-panel-scrim` cho chế độ trôi dưới 1180 px (click ngoài đóng); mobile 390×844 panel **100 %** (hết 321 px lệch x=69), touch target ≥ 40 px; `?drawer=` round-trip **46/46** panel URL (4 panel vùng chọn cố ý không lên URL); sửa khoá chết `wordSettings`; **thang token z-index** (`--op-z-*` 15…100, toast > popover); popover `max-height` + `keepPopoverInViewport()`; Trộn thư thành **wizard 4 bước** đồng bộ `?mergeStep=`. Gate mới `qa-word-panels-modals.mjs` (50 panel + ESC + scrim 1024 + mobile 390 + z-index + popover + wizard). Gates: `office:ui:build` PASS, `office:test` **578/578**, `i18n:check:strict` **100 %**, `qa-ribbon-audit.mjs` OK, `qa-word-panels-modals.mjs` **PASS**, parity exit **0**; 4 screenshot `word-panels-*.png` + `word-mailmerge-wizard.png`. Chi tiết: [BUG-239](./BUG-239_word_panel_shell_overlay_and_editor_layout.md). |
| 2026-11-29 | **TASK-534 — Đào sâu Vẽ / Thiết kế / Thư tín**: tab Vẽ **3 nhóm** (Bút 7 / Chọn 2 / Công cụ nét 4), tab Thiết kế **3 nhóm** + gallery **6 kiểu** + control giãn cách dòng, nhóm `text` của tab Chèn hiển thị đủ tại 1440 px (đo gap 6 → 2, padding nhóm 2 → 1), Trộn thư wizard 4 bước. Gates: audit `failures []`, parity `overflow 0`, `office:test` **578/578**, i18n 13/13 100 %. Chi tiết: [TASK-534](./TASK-534_word_draw_design_mailings_depth_and_insert_overflow.md). |
| 2026-11-29 | **QA Word toàn chức năng (yêu cầu trực tiếp của chủ dự án)**: soạn 1 tài liệu Word đầy đủ bằng thao tác thật, sweep 182 lệnh ribbon (classic) + 113 lệnh (single), 41 panel, shell + mobile 390; ghi nhận **10 BUG + 1 TASK** (`BUG-240..249`, `TASK-535`) — 4 lỗi `Critical` đều là mất dữ liệu khi soạn. Bundle bằng chứng: `08_testing/evidence/word-full-qa-report.json`, `qa-word-full-feature.docx`, `qa-word-full-feature.pdf`, 25 ảnh chụp. |
| 2026-11-29 | **QA thị giác Word (yêu cầu trực tiếp: "ngoài kiểm tra tính năng pass/fail còn phải kiểm tra xem hiển thị đã phù hợp và đẹp chưa")**: driver mới `qa-word-visual-audit.mjs` (10 phase, 2 lớp đo + chấm ảnh), **117 bề mặt / 116 ảnh / 676 vi phạm**, phát hiện 3 `High` (dark mode 1.68:1, mobile chồng & cắt nội dung, mobile cắt ribbon/tab) + 8 `Medium`/`Low`; **0 tràn ngang, 0 lỗi console**; điểm thẩm mỹ TB **3.1/5**. Items `BUG-250..260`, `TASK-536..538`; báo cáo [TR-S12-007](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md). |
| 2026-11-27 | Tham khảo kiến trúc **ONLYOFFICE** (`sdkjs/word` split-row fragment slicing + `w:cantSplit`/`w:keepLines`/`w:widowControl`, `core/PdfWriter` SFNT `/FontFile2` + `/CIDToGIDMap` + `/W` + `ToUnicode` + `Tz`) hoàn thiện **toàn bộ 31 Bug + 8 Task Word + `TASK-474`** thành `Resolved` (chờ QA): `BUG-207`, `BUG-214..221`, `BUG-225..230`, `BUG-233..235`, `TASK-525..532`, `TASK-474`. Sửa lỗi `onWordPageFocusOut`/`wordStructureEdit` khi `wordDomVersion` tái tạo trang khiến multi-cell `Delete` & `Ctrl+Z/Y` ổn định. Gates: `office:test` **568/568**, `office:server:test` **19/19** (Postgres+Redis), `qa-i18n-keys` **1222/0**, `i18n:check:strict` **0**, `office:ui:build` & `mobile:build` PASS, `qa-word-authoring-e2e.mjs` (`clearedOk: true`, `undoRestoredCell: true`, `redoClearedCell: true`, `COM_OK=True`), `qa-word-web-365-parity.mjs` exit **0**, `qa-parity-capture.mjs` **546/546** (`errors: 0`). `QA Sign-off: Pending`. |

## 6. Đợt QA "Word toàn chức năng" — 2026-11-29 (ghi nhận, chưa sửa)

Nguồn: [TR-S12-006](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md). Phương pháp: mọi thao tác gửi qua CDP input (chuột/bàn phím/touch thật), không gọi hàm Angular, không chèn DOM giả lập. Driver: `plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs`.

| ID | Mức độ | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- |
| `BUG-240` | `Critical` | Tài liệu mới không có đoạn để nhập — bấm trang, gõ không ra chữ | `Open` |
| `BUG-241` | `Critical` | Gõ chữ nhân đôi / rò sang đoạn khác | `Open` |
| `BUG-242` | `High` | Con trỏ mất sau render — Enter/gõ tiếp bị bỏ qua | `Open` |
| `BUG-243` | `Critical` | Chèn ảnh xoá nội dung tài liệu | `Open` |
| `BUG-244` | `Critical` | Ngắt trang / Trang trống xoá nội dung | `Open` |
| `BUG-245` | `Critical` | Bố cục ▸ Ngắt (trang/cột/phần) xoá nội dung | `Open` |
| `BUG-246` | `Medium` | Bình luận không hiện lại khi mở tài liệu | `Open` |
| `BUG-247` | `Medium` | Tăng/Giảm cỡ chữ không tác dụng | `Open` |
| `BUG-248` | `High` | Change Case không mở menu | `Open` |
| `BUG-249` | `Medium` | Launcher hộp thoại nhóm bị ẩn ở ribbon rút gọn | `Open` |
| `TASK-535` | `Medium` | Bổ sung tiền điều kiện cho 12 lệnh ribbon phụ thuộc ngữ cảnh | `Open` |

## 7. Đợt QA **thị giác** Word — 2026-11-29 (ghi nhận, chưa sửa)

Nguồn: [TR-S12-007](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md). Phương pháp: 2 lớp — (A) đo computed style + hình học qua CDP trên **117 bề mặt** (116 ảnh, 65 ảnh chú thích) với ngưỡng token/typography/spacing/hit-target/bo góc/tương phản; (B) agent mở ảnh chấm rubric 1–5 và đối chiếu ảnh Word 365 Web thật. Driver: `plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs` (10 phase). Điểm thẩm mỹ trung bình **3.1/5**.

| ID | Mức độ | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- |
| `BUG-250` | `High` | Dark mode không đổi màu chữ tài liệu → tương phản 1.68:1, không đọc được | `Open` |
| `BUG-251` | `High` | Mobile 390: header chồng đoạn văn đầu (186×35 px) + nội dung bị cắt hai bên | `Open` |
| `BUG-252` | `High` | Mobile 390: ribbon cắt cụt control ở mép, tab cắt giữa từ, không có overflow | `Open` |
| `BUG-253` | `Medium` | Gallery Kiểu: nhãn phụ `#d2d0ce`/9 px (1.54:1) | `Open` |
| `BUG-254` | `Medium` | Vùng chạm quá nhỏ (stepper 14×9, launcher 12×12, ô lưới bảng 18×18) | `Open` |
| `BUG-255` | `Medium` | Thước mờ, nút "L" không rõ nghĩa, phủ toàn editor thay vì bám trang | `Open` |
| `BUG-256` | `Medium` | Nút nav float 32×32 đè thanh thước | `Open` |
| `BUG-257` | `Low` | Bo góc 6/8/10 px trái theme SHARP | `Open` |
| `BUG-258` | `Low` | Cỡ chữ 12.5/11.5/9 px trái thang 11/12/13 px | `Open` |
| `BUG-259` | `Low` | Padding 3/7 px trái lưới 2 px | `Open` |
| `BUG-260` | `Low` | Start screen: khoảng trống lớn, subtitle dài, zoom vô nghĩa | `Open` |
| `TASK-536` | `Low` | Thay chuỗi dài bằng icon + tooltip i18n | `Open` |
| `TASK-537` | `Low` | Đưa QA thị giác vào gate tự động + baseline ảnh | `Open` |
| `TASK-538` | `Low` | Rà soát hex cứng trong `styles.css` → token sáng/tối | `Open` |

**Ưu tiên khi sửa**: `BUG-250` + `BUG-253` (cùng gốc hex cứng/theme, sửa chung với `TASK-538`) → `BUG-251` + `BUG-252` (responsive) → `BUG-254`…`BUG-256` (khả năng truy cập/editor chrome) → `BUG-257`…`BUG-260` (token hoá).

---

## 8. Cập nhật đợt sửa lỗi `2026-11-30`

Toàn bộ 25 item `Open` ở §6–§7 đã được rà và sửa trong đợt "fix hết bug/task/feature phần Word". Trạng thái kiểm chứng chi tiết xem [08_TR-S12-008](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

| Nhóm | Item | Trạng thái sau đợt sửa |
| :--- | :--- | :--- |
| Mất dữ liệu khi soạn thảo | `BUG-240`, `BUG-241` | `Resolved` — `--phase=probe` PASS (`probe-002/003/009`) |
| Bình luận | `BUG-246` | `Resolved` — `--phase=comments` 4/4 PASS |
| Mất dữ liệu khi chèn/định dạng | `BUG-243`, `BUG-244`, `BUG-245`, `BUG-247` | Đã sửa trong mã, chờ chạy lại `p1/persist` để xác nhận |
| Caret sau render | `BUG-242` | Đã sửa một phần — `probe-007/008` vẫn fail (xem §4 của TR-S12-008) |
| Ribbon / hit target / theme | `BUG-248`, `BUG-249`, `BUG-253`…`BUG-259`, `TASK-536` | Đã sửa trong mã + `styles.css`, `--phase=mobile` không tràn ngang, `console.error = 0` |
| Chế độ tối | `BUG-250` | Đã sửa bằng `word-dark-contrast.ts` (≥ 4.5:1), chờ `--phase=dark` xác nhận |
| Responsive | `BUG-251`, `BUG-252`, `BUG-260` | Đã sửa; ảnh `visual/mobile/editor-page-390.png` |
| Khung QA / tính năng lớn | `TASK-530`, `TASK-532`…`TASK-535`, `TASK-537`, `TASK-538` | Chưa làm — khối lượng là tính năng mới, không phải lỗi hồi quy |

**Sprint DoD vẫn chưa đạt** vì còn `probe-007`, `probe-008` (mức `High`) và các `TASK` tính năng ở trên.

---

## 9. Chốt đợt 3 — `2026-11-30` (Word)

Bảng trạng thái ở §8 đã cũ; số liệu cuối cùng nằm trong [TR-S12-008 §7](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

| Nhóm | Item | Trạng thái cuối |
| :--- | :--- | :--- |
| Mất dữ liệu khi chèn/ngắt trang | `BUG-243`, `BUG-244`, `BUG-245` | `Resolved` — `p1` 20/20, `verify` 9/9, `probe` 12/12 |
| Bình luận / caret / cỡ chữ | `BUG-242`, `BUG-246`, `BUG-247` | `Resolved` — `probe`/`comments`/`persist` PASS |
| Ribbon / theme / responsive | `BUG-248`, `BUG-249`, `BUG-250`…`BUG-260` | `Resolved` — QA thị giác 0 High/Medium |
| QA enablement | `TASK-534`, `TASK-535`, `TASK-536` | `Done` — `p6` 14/14, tooltip i18n |
| Gate tự động | `TASK-537`, `TASK-538` | `Done` — `office:ui:visual` + baseline đo/ảnh, 12/12 ảnh ≤ 3% |

Tổng ma trận chức năng: **453 bước, 0 failed**. QA thị giác: **117 surface, 135 Low, 0 Critical/High/Medium**. **Sprint DoD phần Word đạt** (0 item `Critical`/`High`).

---

## 10. Chốt đợt 4 — `2026-12-03` (Excel)

Toàn bộ 26 item Excel `Open` của đợt QA `2026-12-01`..`2026-12-02` đã được rà và sửa trong đợt "fix nốt bug/task/feature phần Excel". Chi tiết kiểm chứng xem [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

| Nhóm | Item | Trạng thái sau đợt sửa |
| :--- | :--- | :--- |
| Mất dữ liệu / OOXML | `BUG-261`, `BUG-263` | `Resolved` — sheet mới có `xmlRoot`/`path`; Protect/DV/CF/Table hoạt động; save/reopen giữ 3 sheet |
| Ribbon / responsive | `BUG-262`, `BUG-265` | `Resolved` — Home 1440 hết scrollbar, nhóm `Chỉnh sửa` hiển thị; mobile 390 không overflow, 0 target < 40px |
| Data Validation / dữ liệu | `BUG-264`, `BUG-267`..`BUG-269` | `Resolved` — DV 3 tab + Stop alert, autofilter, autofit/header select, URL sync, formula bar ngày đúng |
| Chart / panel / chrome | `BUG-270`..`BUG-275` | `Resolved` — chart, status bar, z-index/docking, panel Fluent 2, data/format panel, popover/hint/single-line/page view |
| Tính năng Excel Web | `TASK-539`..`TASK-547` | `Done` — ribbon/function library, CF, DV/Data Tools, Table/Slicer/Chart/Media, Page Layout/Print/`.xls`, Review/threaded comments/protection, View/Ink, Worker calc, panel design system |
| Nền tảng | `TASK-475`, `FEAT-52` | `Done` — canvas grid + worker; 505 hàm đăng ký; 155 case kỳ vọng độc lập PASS; 10k formula recalc ~94-101 ms; visual gate Excel |

**Kiểm chứng cuối**: build PASS; smoke `639 passed, 0 failed`; `qa-excel-full-ui-audit.mjs` authoring `19/19`, classic `83` + single `68` control, `0` finding, `0` console/page error; `qa-excel-ui-layout-audit.mjs` `0` occlusion; visual regression `12/12` drift `0.00%`; i18n `missing=0 extra=0`.

**Sprint DoD phần Excel đạt** (0 item `Critical`/`High`/`Medium` còn Open). Sprint 12 vẫn chưa đóng toàn bộ vì PDF còn `Open`; PowerPoint đã tạm dừng theo §11 (ngoài phạm vi đóng Sprint 12).

---

## 11. Tạm dừng phần PowerPoint — `2026-12-03`

| Trường | Giá trị |
| :--- | :--- |
| **Quyết định** | Tạm dừng toàn bộ phạm vi PowerPoint của Sprint 12 |
| **Người quyết định / nguồn** | Chủ dự án — yêu cầu trực tiếp ngày `2026-12-03` |
| **Hiệu lực** | `TASK-476` và toàn bộ phần PowerPoint của `FEAT-50`, `TASK-478` **ra khỏi phạm vi đóng Sprint 12**; không tính `Done`, không dùng `Deferred` (mức `High`) |
| **Trạng thái item** | `TASK-476` giữ `Open` trong **backlog**; `FEAT-50` giữ `Open`; `TASK-478` tiếp tục phần Word/Excel/PDF trong sprint và hoãn phần QA/ảnh/User Guide PowerPoint |
| **Giữ nguyên** | Toàn bộ FR/AC/đặc tả `TASK-476`, `AC-12`, `R6`; mã PPT hiện có (`ppt-model`, `pptx-codec`, `ppt-edit`, `ppt-effects`, `pptx-save`, UI PPT) — **không xoá, không hồi quy** |
| **Không ảnh hưởng** | Word và Excel giữ nguyên gate đã ký (`TR-S12-005`, `TR-S12-011`); PDF (`TASK-477`) tiếp tục theo kế hoạch |
| **Điều kiện tiếp tục** | Chủ dự án mở lại ưu tiên, chốt mốc/nguồn lực; trước khi sửa tiếp phải chạy baseline `office:test`, `office:ui:build` và QA PPT hiện có |
| **Tác động DoD** | Sprint 12 chỉ còn phụ thuộc PDF và phần QA/tài liệu in-scope của `TASK-478`; phần PPT của `TASK-476`/`TASK-478` chuyển backlog. PM phải ghi rõ PowerPoint là **scope tạm hoãn được chủ dự án phê duyệt**, không được coi `TASK-476`/`TASK-478` là `Done` |

**Việc cần làm khi tiếp tục**: mở lại `TASK-476` theo đặc tả 0.4 (không tạo ID mới), chạy baseline test/QA, rà lại `TASK-478` cho phần ảnh/User Guide PPT, rồi mới lập kế hoạch sprint chứa PowerPoint.
| 2026-12-03 | **PDF GATE PASS + Sprint READY TO CLOSE**: `TASK-477` chuyển `Done` (13/13 AC, 0 finding, 0 console error), `TASK-478` đóng phạm vi Word/Excel/PDF, `FEAT-48/49/51` `Done`; tách PPT sang `TASK-548`; `office:test` 652/652, Web/Mobile build PASS, i18n 0 missing. Chi tiết: [TR-S12-012](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md), [REV-S12-001](../09_review/01_REV-S12-001_sprint_12_dod_review.md). |
| 2026-12-03 | **FEAT-53/TASK-549**: mở mọi tệp hệ thống bằng Office trong tab mới; deep-link `docId`/`fileUrl`, File Hub `?drawer=erp`, Employee button; `office:test` 659/659, build PASS. [TR-S12-013](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |
| 2026-12-03 | **QA hồi quy `TR-S12-014`**: các gate Word/Excel/PDF/Open chạy lại; phát hiện `BUG-276` High hit-target Excel Single/Review → **chưa đóng Sprint**; 659 smoke, backend 20/20 real PG/MinIO. |
| 2026-12-04 | **Sửa hậu QA**: `BUG-279`/`BUG-280` `Resolved`; tắt native spellcheck; Word parity/authoring/sub-range exit 0; Excel shell/ribbon 0 finding và gate exit 1 khi còn finding; function matrix minh bạch (155 case kỳ vọng độc lập/0 FAIL, sửa ISBLANK/WEEKDAY/ROUND/ROUNDUP/ROUNDDOWN/MOD/EDATE/TEXT/NUMBERVALUE/YEARFRAC/PRODUCT); table gallery 60/60; Shift+Click chọn 4 ô; phím tắt chọn cột/hàng; drag-move vùng ô; smoke **679/679**. |
