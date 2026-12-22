# [TASK-665] QA lại toàn bộ luồng inventory Dual-Mode kèm ảnh đối chứng sau rework 2

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-665 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **High** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Owner / reviewer | `sdlc-qa` / PM (`REV-S13-003`) |
| AC / dependency | AC-01..AC-23 (P0 theo phạm vi đã duyệt), nhất là AC-18/19/20 / `BUG-365..369`, `REFACTOR-13`, DES-UI bản mới, dev handoff |
| Input | `CONF-S13-001` 1.0 (không đổi), `DES-UI-S13-001` bản mới, `TP-S13-001`, `TR-S13-001` 3.1 (chỉ để đối chiếu lịch sử) |

## 1. Mục tiêu

Chạy lại **toàn bộ** luồng end-to-end trên dữ liệu thật sau khi Developer sửa rework 2, ghi kết quả vào **một TR canonical duy nhất** `TR-S13-001` với version mới (không tạo TR khác, không ghi đè lịch sử 3.1).

## 2. Phạm vi bắt buộc

1. Backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật; API contract thật (`localhost:8088`). Không H2/mock DB, không `.spec.ts`.
2. Browser Dual-Mode: Desktop `1440×1000` + Mobile `390×844` (isMobile/hasTouch), chọn bằng `#id`; **mỗi bước test có ảnh riêng** nhúng trong TR; không chụp chức năng rời rạc.
3. Chạy lại đủ 12 luồng FL-01..FL-12 của bản 3.1 (sửa route nếu script cũ dùng `/warehouse` thay vì `/warehouses` — `SCREEN_KEYS` trong `inventory-plugin-shell.component.ts` dùng số nhiều; assertion URL phải so sánh đúng segment, không `includes()` lỏng).
4. **Ảnh đối chứng bắt buộc** (mỗi ảnh nhúng TR, ghi chú nguồn): trước/sau rework 2 cùng route + viewport; inventory vs 2 màn sprint chuẩn (S05 catalog, S07 employee, S12 office). Nếu plugin đối chứng không cài trong tenant QA, dùng ảnh lịch sử của sprint đó và ghi rõ "không phải runtime hiện tại"; không giả vờ.
5. Tiêu chí nhìn thấy được phải có số đo: chiều cao vùng bảng/footer theo viewport, header dính khi cuộn thật, tab strip `scrollWidth/clientWidth`, số ô/badge gập dòng, safe-area padding, font-size/border-radius/spacing, raw key/dấu tiếng Việt bằng mắt + DOM, touch target mobile `>=40px`, `0 console.error`.
6. Ghi rõ ảnh TR 3.1 nào vô hiệu (chụp sai route/vùng trống) và lý do; giải thích tại sao lần này đạt/chưa đạt tiêu chí người dùng. Không tự nhận PASS khống.

## 3. Bàn giao

- Cập nhật `TP-S13-001` version mới; cập nhật `TR-S13-001` tại chỗ, giữ lịch sử; evidence index khớp file thật; chạy `check-docs.mjs` phạm vi `08_testing`.
- Trả PM: baseline (HEAD + working tree + file đổi), lệnh đã/chưa chạy, số luồng/số bước/số ảnh, bug mới nếu có, giới hạn môi trường; **không** ký thay PM/khách hàng, không commit/push.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `TASK-665` Done; QA `TR-S13-001` 4.4 Pass 198/198 (file từng ghi To Do — đã đối soát theo nguồn TR/REV).
