# [BUG-372] Inventory lệch ngôn ngữ thị giác so với sprint đã chấp nhận (title/nav/tab/density/footer/badge/drawer)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-372 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **High** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / nguồn | `sdlc-pm` — tổng hợp từ workflow kiểm chứng độc lập (result `wf_c205d2f7-330`) + QA chẩn đoán browser thật |
| Owner | `sdlc-developer` (code) / `sdlc-architect` (DES-UI bổ sung) / `sdlc-qa` (ảnh đối chứng trong TR) |
| AC / dependency | AC-18, AC-19, AC-20 / DES-UI 0.5 (bổ sung mục visual-language) · `REFACTOR-13` |
| Input ảnh | `08_testing/evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png`, `FL-11-step-01-man-warehouses-desktop.png`, `FL-01-step-01-mo-danh-muc-kho-mobile.png`, `FL-04-step-01-danh-sach-phieu-xuat-desktop.png`, `FL-02-step-07-phan-trang-size-2-desktop.png`, `FL-03-step-01...png`, `FL-11-step-09-man-reports-desktop.png`, `FL-01-step-08/09...png`; đối chứng `docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png`, `sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png`, Sprint 02 evidence |

## 1. Các gap nhìn thấy được (nguồn workflow độc lập, cần QA xác nhận lại bằng ảnh đối chứng trong TR)

1. **Tiêu đề/điều hướng:** inventory dùng title ~13px ALL-CAPS đặt ngay trên card (`DANH MỤC KHO`, `TỒN KHO`), không breadcrumb/icon/khu action rõ ràng; Sprint 07 có breadcrumb có icon + title lớn hơn + nhóm action bên phải.
2. **Tab strip:** 10 tab nén thành hàng ngắn ngay dưới topbar, active không gạch chân/icon/số đếm; mobile cắt giữa chữ ("Phiếu nhập kh..."). Đối chứng Sprint 07 có icon + count + underline rõ. (Đo được QA: `scrollWidth=972/clientWidth=374`.)
3. **Mật độ dòng/bảng:** row ~30px, chữ một dòng, một số cột trống, action chỉ icon; đối chứng Sprint 07 row ~48px có avatar initials, name/code 2 dòng và nút "Sửa" có nhãn. Cần cân bằng: chuẩn high-density của dự án là `text-xs`/`p-1`, **không** sao chép máy móc row 48px — QA phải đối chiếu cùng host/theme.
4. **Khoảng trống:** bảng kết thúc ~y=470 trên viewport ~900px; catalog/employee lấp đầy vùng dữ liệu. Lưu ý phản biện đã đo: Core `/settings/roles` cũng trống 722px — phải phân biệt "đặc điểm host" và "data view inventory không giãn" (xem BUG-365).
5. **Footer/phân trang:** pager nhỏ nổi góc phải, tách khỏi viền bảng; đối chứng Sprint 05/02 footer full-width, tổng bên trái, pager bên phải.
6. **Badge/strip lỗi:** badge nhợt, gập 2 dòng trong row 30px; màn Báo cáo có dải đỏ full-width (`FL-11-step-09-man-reports-desktop.png`) cần kiểm tra có phải error strip do tự gọi API hay hiển thị có chủ đích.
7. **Drawer:** title nhỏ + nút ×, 3 field dồn trên cùng, phần dưới trống ~700px, footer mỏng; đối chứng Sprint 05 có band "CHI TIẾT BẢN GHI" + status + metadata block, Sprint 07 có section bar + bảng.

## 2. Yêu cầu xử lý

- Architect bổ sung vào DES-UI 0.5 một mục "ngôn ngữ thị giác đối chứng": title/breadcrumb, tab strip (icon/underline/count hoặc tối thiểu không cắt), row density phù hợp high-density, cột ẩn/hiện thay vì cột trống, footer full-width, badge/strip lỗi, drawer section/metadata.
- Developer chỉnh trong phạm vi plugin/shared-permitted; **không** đụng Core chrome, không cài lib, giữ stable ID; ưu tiên dùng component shared hiện có (`app-tab-strip`, `app-drawer`, `app-badge`, `app-pagination`).
- QA chụp ảnh đối chứng cùng viewport giữa inventory (sau sửa) và 2 sprint chuẩn; ghi rõ ảnh đối chứng là live hay lịch sử; mỗi nhận định gap có ảnh kèm theo.

## 3. Điều kiện Done

- DES-UI có mục đối chứng và truy vết tới item này.
- Ảnh TR bản mới thể hiện từng gap đã được thu hẹp hoặc giải thích trung thực lý do giữ nguyên (ví dụ row 30px là chuẩn high-density có chủ đích); KHÔNG tự nhận PASS khi ảnh vẫn cho thấy cắt chữ/badge gập/footer lệch.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: Theo `DES-UI-S13-001` 0.5 **§11.9** (được Architect bổ sung trong phiên): (a) breadcrumb + title/subtitle + action group phải; (b) tab nowrap + underline sẵn của shared + edge mask; (c) 5 stat cards Tồn kho từ DTO có sẵn + section bar ngắn màn khác; (d) nhãn i18n hiển thị cho action chính, row 28–34px; (e) footer full-width sẵn; (f) badge 1 dòng + error strip i18n chỉ khi có lỗi; (g) section band/metadata trong drawer. Thêm 2 key i18n (`inventory.common.list_subtitle`, `inventory.common.detail_section`) vào 4 file dictionary.
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: C1/dependency: icon/count của `app-tab-strip`, component `stat-card` shared (dùng div plugin-owned, không lib/native control), hook padding/section của `app-drawer`; ảnh đối chứng S05/S07 là ảnh lịch sử. Không tự đánh PASS.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; ngôn ngữ thị giác sau đó tiếp tục chuẩn hóa bởi Rework 4/5 + follow-up 4 (TR 8.9).
