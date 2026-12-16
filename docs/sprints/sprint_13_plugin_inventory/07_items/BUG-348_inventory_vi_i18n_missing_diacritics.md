# [BUG-348] Tiếng Việt trong plugin inventory thiếu dấu (i18n `vi.json` ASCII hóa)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-348 / Sprint 13 (reopen 2026-12-15) / Sprint 13 (`feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **High** (toàn bộ nhãn giao diện tiếng Việt sai/không dấu; người dùng từ chối nghiệm thu) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` (chẩn đoán từ yêu cầu trực tiếp của người dùng) / `sdlc-developer` |
| AC / dependency | AC-19 (100% i18n `vi/en`), AC-20 (browser QA) / DES-UI-S13-001 0.2, BUG-351 |
| Môi trường | Source `plugins/inventory/web/src/i18n/vi.json`, `plugins/inventory/src/main/resources/META-INF/resources/i18n/vi.json`; runtime Web `:4200` → backend `:8088`, Playwright Desktop/Mobile |

## 1. Hiện tượng và bằng chứng (baseline `e1b88749` + working tree cũ)

- `python` audit ngày 2026-12-15: `plugins/inventory/web/src/i18n/vi.json` có **316/320 giá trị không chứa ký tự Unicode** (ASCII hóa, mất dấu); chỉ 4 giá trị có dấu rời rạc (`Giữ`, `SL đã nhặt`, ...). Ví dụ thực tế: `"Dong"`, `"Dang tai"`, `"Tim kiem"`, `"Kho"`→`"Quan ly kho"`, `"Tồn kho"`→`"Ton kho"`, `"Lich su & truy vet"`, `"Tong {count} ban ghi"`.
- Bản backend `plugins/inventory/src/main/resources/META-INF/resources/i18n/vi.json` cũng ASCII (chỉ 5/321 giá trị có dấu), và bundle đã build phục vụ `main.js`/i18n từ các file này.
- Ảnh nghiệm thu cũ `08_testing/evidence/acceptance-desktop-inventory.png`, `acceptance-mobile-inventory.png` chụp đúng nhãn không dấu (`TON KHO`, `Tim kiem`, `Lich su & truy vet`, `Tong {count} ban ghi`, `Trang 1 / {total}`).
- Trang `/apps/inventory/stock` hiển thị tiếng Việt không dấu trên toàn bộ nav, tiêu đề, tab, bộ lọc, cột bảng, badge enum, nút, drawer, thông báo lỗi.

## 2. Expected / Actual

- **Expected:** 100% chuỗi tiếng Việt có dấu đầy đủ, đúng chuẩn UTF-8, thuật ngữ nhất quán với các sprint khác (Kho, Nhập kho, Xuất kho, Tồn kho, Kiểm kê, Chuyển kho, Khóa kỳ, Thẻ kho...). Không có chuỗi ASCII không dấu trừ mã kỹ thuật/placeholder (FEFO/FIFO/SKU/UoM/CSV/XLSX).
- **Actual:** gần như 100% chuỗi hiển thị bị ASCII hóa, mất dấu tiếng Việt; không đạt AC-19 và bị người dùng từ chối nghiệm thu Sprint 13.

## 3. Phạm vi sửa (write scope)

- `plugins/inventory/web/src/i18n/vi.json`, `.../en.json`.
- `plugins/inventory/src/main/resources/META-INF/resources/i18n/vi.json`, `.../en.json` (đồng bộ sau build; không để bản backend cũ).
- Bổ sung kiểm tra tự động/QA cho tiếng Việt có dấu trên DOM runtime; rebuild `inventory-plugin` và bundle backend QA thật.
- Không đổi scope/AC `CONF-S13-001` 1.0; mọi key/ID hiện hữu giữ ổn định cho QA script (trừ khi DES-UI 0.2 cập nhật có ghi rõ).

## 4. Cách kiểm chứng / điều kiện Done

- Desktop `1440×1000` và Mobile `390×844` trên backend/DB thật: tiêu đề, nav, tab, bộ lọc, header bảng, badge, nút, placeholder, tooltip, drawer, toast, lỗi API đều tiếng Việt có dấu; 0 raw key `inventory.*`/`enum.inventory.*`.
- `scripts/check-i18n-parity.mjs`/audit plugin: `vi`/`en` parity; không còn value tiếng Việt ASCII hóa ngoài allowlist kỹ thuật.
- QA retest trong `TR-S13-001` (một TR canonical, tăng version) kèm ảnh từng bước; chỉ Done khi QA xác nhận trên baseline mới.
