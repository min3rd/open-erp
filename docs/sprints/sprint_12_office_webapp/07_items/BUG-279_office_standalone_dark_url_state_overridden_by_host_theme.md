# BUG-279: Office standalone bỏ qua `?dark=1` khi mở/F5 vì effect host theme ghi đè

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-279` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Route-driven state |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Open` — QA phát hiện `2026-12-04`, chưa sửa |
| **Owner** | Developer Agent |
| **Bằng chứng** | `08_testing/evidence/word-web-365-parity-report.json` (`urlHydrateCheck`), log `qa-word-web-365-parity.mjs` ngày `2026-12-04` |

---

## 1. Môi trường

- Office WebApp bundle build từ HEAD `cc88a8d8` (`office:ui:build`, `main.js` 2.78 MB).
- Chạy standalone qua `serve-qa.mjs` (`http://127.0.0.1:4399/index.html`), Edge headless CDP `1440×1000`.
- Đối chứng trong Core: theme host light/dark vẫn hoạt động (`qa-plugin-office-theme.mjs`).

## 2. Các bước tái lập

1. Mở `index.html?zoom=120&dark=1&ribbon=classic` (tương đương F5 trên URL có `dark=1`).
2. Kéo-thả `sample.docx` vào màn hình bắt đầu để mở tài liệu.
3. Đo `document.querySelector('.op-word-stage').classList.contains('op-word-dark')` và `location.search`.

## 3. Kết quả thực tế

- `urlHydrateCheck.dark = false`; stage không có `op-word-dark`.
- URL sau khi app đồng bộ còn `?zoom=120&ribbon=classic` — tham số `dark=1` bị xóa.
- Các tham số khác vẫn hydrate đúng: `stageZoom=1.2`, `ribbon=classic`.
- Back/Forward trong cùng phiên và toggle dark trên UI vẫn đúng (`urlStateCheck.written.darkClass=true`, `back.darkClass=true`), nên lỗi chỉ xảy ra khi **nạp mới/F5** hoặc khi `app()` đổi (effect chạy lại).

## 4. Kỳ vọng

- `?dark=1` phải được áp dụng khi nạp mới (AC-1/AC-2 của `BUG-210`), và không bị xóa khỏi URL khi người dùng chưa tắt dark.
- Trong Core, theme host vẫn là nguồn sự thật; chỉ khi host thực sự truyền `theme` mới được ghi đè lựa chọn standalone.

## 5. Nguyên nhân

`cc88a8d8` thêm effect:

```ts
effect(() => {
  const dark = this.hostTheme() === 'dark';
  this.wordChromeDark.set(dark);
  const app = this.app();
  if (!app || app === 'word' || app === 'excel') this.wordDark.set(dark);
});
```

`hostTheme` mặc định `light` khi không có Core host. Effect chạy sau `applyUrlState(params)` nên ghi đè `wordDark=true` vừa đọc từ `?dark=1`; `syncUrlState()` sau đó xóa `dark` khỏi URL.

## 6. Đề xuất sửa

- Chỉ đồng bộ `wordDark` từ `hostTheme` khi host đã truyền `theme` (cờ `hostThemeProvided`), hoặc bỏ qua khi URL có `dark`/`bg` tường minh.
- Giữ nguyên hành vi hiện tại khi plugin chạy trong Core shell.

## 7. Xác nhận sau sửa (dự kiến)

- `node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs` trả `urlHydrateCheck.dark=true`, exit `0`.
- `npm run office:ui:build` + `npm run office:test` vẫn PASS.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | QA retest toàn Sprint 12 phát hiện hồi quy từ `cc88a8d8`; ghi nhận `Medium`, chưa sửa | QA/QC Agent |
