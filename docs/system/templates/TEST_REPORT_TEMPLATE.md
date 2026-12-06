# [TR-SXX-NNN] Báo cáo kiểm thử Sprint XX — <Tên sprint>

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-SXX-NNN / Test Report / Sprint XX |
| Trạng thái / phiên bản / cập nhật | Draft / 1.0 / YYYY-MM-DD |
| Owner / tester / reviewer | <QA Agent> / <người chạy> / Chưa review |
| Baseline | <commit/build/image + ngày> |
| Môi trường | <OS, browser, PostgreSQL, Redis, plugin container...> |
| Tenant / tài khoản / role | <tenant, user, role dùng kiểm thử> |
| Báo cáo canonical | **File này là TR duy nhất của sprint** |
| Đọc trước / đọc tiếp | <CONF, TP, DES, item> / <REV, backlog> |

> **Quy tắc bất biến (theo [agent_qa.md](../../../.agents/rules/agent_qa.md) §2):** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại, retest, sửa bug, bổ sung ảnh hoặc QA lại UI đều cập nhật **file này**, tăng version và ghi lịch sử; không tạo report thứ hai.

## 1. Tóm tắt và verdict

<Tóm tắt phạm vi, kết quả chính, verdict: PASS / FAIL / CONDITIONAL; nêu rõ Critical/High còn mở.>

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | <n> |
| Pass / Fail / Blocked / Not Run | <n/n/n/n> |
| Critical / High mở | <n/n> |
| Medium / Low mở | <n/n> |
| Baseline/build đã kiểm | <commit/build> |

## 2. Phạm vi và truy vết AC

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 | F-01 <tên flow> | <bước/TC> | Not Run | <Hình n / log> |
| ... | ... | ... | ... | ... |

Chỉ ghi Pass khi có baseline, actual/expected và ảnh/log tương ứng. Not Run/Blocked không thay Pass.

## 3. Môi trường, baseline và dữ liệu

- **Baseline:** <commit, build image, ngày giờ, working tree sạch/bẩn>.
- **Hạ tầng thật:** <PostgreSQL, Redis, MinIO, Mailpit, Kafka...>; ghi rõ dịch vụ nào chưa bật.
- **Dữ liệu:** <seed/migration/fixture, tenant, branch, user, role, bản ghi mẫu>.
- **Công cụ:** <browser/CDP, viewport, script, lệnh test>; selector `#id` theo UI/UX Mục 8 và ID prefix/coverage của phần tử AC.
- **Giới hạn môi trường:** <dịch vụ thiếu, quyền, dữ liệu không có>.

## 4. Kiểm thử theo luồng sử dụng

Mỗi flow là một hành trình end-to-end của người dùng; không tách thành danh sách chức năng rời rạc. Mỗi flow phải có ít nhất một happy path và nhánh lỗi/negative quan trọng.

### F-01 — <Tên luồng nghiệp vụ>

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | <role> / <mục tiêu nghiệp vụ> |
| Tiền điều kiện | <dữ liệu, quyền, trạng thái> |
| AC liên quan | <AC-...> |
| Kết quả | Not Run |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | <thao tác UI/API> | <kết quả> | <kết quả thực> | Not Run |
| 2 | ... | ... | ... | ... |

**Bằng chứng**

![Hình 1 — F-01 — <trạng thái>](evidence/flow-01-<slug>.png)

*Hình 1 — F-01 — <mô tả ngắn trạng thái nhìn thấy trong ảnh>.*

> Ảnh phải là ảnh full viewport của luồng, chụp đúng baseline/version hiện hành. Mọi ảnh nghiệm thu phải được nhúng trong mục này; không để ảnh chỉ nằm trong thư mục evidence.

### F-02 — <Tên luồng nghiệp vụ>

<Lặp cấu trúc F-01.>

## 5. Defect phát hiện

| ID | Severity | Mô tả | Bước tái hiện | Expected / Actual | Trạng thái | Retest |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| BUG-xxx | Critical/High/Medium/Low | <mô tả> | <bước> | <expected/actual> | Open/Fixed/Resolved | <version + kết quả> |

Không đóng Sprint khi còn Critical/High. Giữ lịch sử Fail/Blocked cũ khi retest.

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh/cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Build web/plugin | <lệnh> | Not Run | Không thay browser QA |
| Backend tests PostgreSQL/Redis thật | <lệnh> | Not Run | Không dùng H2/mock DB |
| i18n strict / static checks | <lệnh> | Not Run | |
| Stable ID coverage (màn hình/phần tử AC) | Rà `#id` trong template và luồng script | Not Run | Thiếu ID là defect |
| API smoke | <lệnh/endpoint> | Not Run | |

## 7. Evidence index

| Hình | File | Flow | Viewport | Ngày / version |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `evidence/flow-01-<slug>.png` | F-01 | 1440×1000 | YYYY-MM-DD / 1.0 |
| 2 | ... | ... | ... | ... |

Tất cả file trong bảng phải tồn tại, được nhúng trong mục 4 và thuộc đúng baseline/version.

## 8. Rủi ro tồn đọng và giới hạn

- <Rủi ro/Medium/Low, owner, đích backlog/sprint>.
- <Phần chưa kiểm chứng, lý do, cách kiểm sau>.

## 9. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | Pending | <QA> / YYYY-MM-DD | <version TR> |
| PM DoD | Pending | <PM> / YYYY-MM-DD | <REV> |
| Customer acceptance | Pending | <khách hàng> / YYYY-MM-DD | <nguồn> |

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | YYYY-MM-DD | <QA> | <commit/build> | Lần chạy đầu | Not Run |
| 1.1 | YYYY-MM-DD | <QA> | <commit/build> | <retest/bổ sung ảnh/UI change> | <Pass/Fail> |
