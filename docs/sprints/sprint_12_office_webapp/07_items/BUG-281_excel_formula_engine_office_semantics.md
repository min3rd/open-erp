# BUG-281: Formula engine lệch kết quả Office ở các hàm ngày/ làm tròn/ định dạng

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-281` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | Correctness / Excel formula |
| **Mức độ** | `Medium` — sai kết quả tính toán, không mất dữ liệu |
| **Trạng thái** | ✅ `Resolved` — sửa & retest `2026-12-04` |
| **Owner** | Developer Agent |
| **Bằng chứng** | `08_testing/evidence/task-475-functions-summary.json`, `08_testing/evidence/task-475-functions.csv`, `npm run office:test` **671/671**, `npm run office:evidence:excel` **155 case/0 FAIL** |

---

## 1. Hiện tượng

Bộ "function matrix" cũ đánh dấu **1.010 case PASS** nhưng chỉ kiểm tra hàm **không trả `#NAME?`**, không so kết quả với Excel. Kiểm chứng lại bằng giá trị kỳ vọng độc lập phát hiện các lệch sau:

| Hàm | Công thức | Kỳ vọng Excel | Trước khi sửa |
| :--- | :--- | :--- | :--- |
| `ISBLANK` | `ISBLANK("")` | `FALSE` | `TRUE` |
| `WEEKDAY` | `WEEKDAY(DATE(2026,1,1),2)` | `4` | `5` (bỏ qua `return_type`) |
| `ROUND` | `ROUND(-2.5,0)` | `-3` | `-2` (Math.round về +∞) |
| `ROUNDUP` | `ROUNDUP(-1.2,0)` | `-2` | `-1` |
| `ROUNDDOWN` | `ROUNDDOWN(-1.8,0)` | `-1` | `-2` |
| `MOD` | `MOD(-3,2)` / `MOD(3,-2)` | `1` / `-1` | `-1` / `1` |
| `EDATE` | `EDATE(DATE(2026,1,31),1)` | `46081` (28/02) | `46084` (03/03, tràn tháng) |
| `TEXT` | `TEXT(0.5,"0%")` | `"50%"` | `"0.5"` |
| `TEXT` | `TEXT(1234.5,"#,##0.00")` | `"1,234.50"` | `"1234.50"` |
| `NUMBERVALUE` | `NUMBERVALUE("1.234,5",",",".")` | `1234.5` | `1.2345` |
| `YEARFRAC` | `YEARFRAC(DATE(2026,1,1),DATE(2026,7,1))` | `0.5` (basis 30/360) | `0.49555099…` |
| `PRODUCT` | `PRODUCT()` | `0` | `1` |
| `AND`/`OR`/`XOR` | `AND(TRUE,1/0)` | `#DIV/0!` | lỗi bị nuốt thành `FALSE` |
| `AND`/`OR` | `AND(TRUE,"x")` | `#VALUE!` | text bị coi là TRUE |
| `TRUNC` | `TRUNC(1.987,2)` | `1.98` | `1` (bỏ qua `num_digits`) |
| `ODD` | `ODD(-2.5)` | `-3` | `-2.5` |
| `N` | `N("x")` | `0` | `#VALUE!` |
| `ROWS` / `COLUMNS` | `ROWS(H1:H4)` / `COLUMNS(H1:J4)` | `4` / `3` | `1` / `1` |
| `QUARTILE.EXC` | `QUARTILE.EXC(H1:H4,1)` | `12.5` | `17.5` (dùng INC) |
| `DB` | `DB(1000,100,5,1)` | `369` (rate làm tròn 3 lẻ) | `369.0426…` |
| `IPMT` / `PPMT` | `IPMT(0.05/12,1,360,100000)` / `PPMT(...)` | `-416,67` / `-120,15` | `+416,67` / `-953,49` |
| `TIMEVALUE` | `TIMEVALUE("12:00")` | `0.5` | `0.1666…` (lệch múi giờ) |
| `AND`/`OR` | `AND(TRUE,"x")` / `OR(FALSE,"x")` | `TRUE` / `FALSE` | `#VALUE!` |
| `PRODUCT` | `PRODUCT()` | Excel từ chối công thức | `0` |

## 2. Bản sửa

- `ISBLANK` chỉ TRUE với ô rỗng thật (`null`), không tính chuỗi rỗng.
- `WEEKDAY` hỗ trợ `return_type` 1/2/3/11..17.
- `ROUND`/`ROUNDUP`/`ROUNDDOWN` làm tròn nửa/ra xa 0 theo quy ước Excel.
- `MOD` lấy dấu theo số chia: `n - d * floor(n/d)`.
- `EDATE` clamp về ngày cuối tháng đích.
- `TEXT` hỗ trợ `%`, `#,##0`, số thập phân theo format.
- `TRUNC` nhận `num_digits`; `ODD` làm tròn xa 0; `N(text)=0`; `ROWS/COLUMNS` đọc range thật; `PERCENTILE/QUARTILE.EXC` dùng nội suy exclusive; `DB` làm tròn rate 3 lẻ; `IPMT/PPMT` đúng dấu dòng tiền; `TIMEVALUE` parse theo UTC; `STEYX` đúng vai trò x/y; `CUMPRINC` cộng đúng phần gốc; `MIRR` giữ vị trí dòng tiền; `BESSELY` dùng xấp xỉ Numerical Recipes; `DBCS` chỉ chuyển half-width katakana; `CELL("width")`, `INFO("system")`, coupon/price day-count 30/360 (ACCRINT/PRICEDISC/YIELDDISC/PRICEMAT/YIELDMAT/COUPDAYSNC), dynamic arrays/`LAMBDA`/`LET`/`MAP`/`REDUCE`/`BYROW/BYCOL`/`HSTACK/VSTACK` khớp ma trận spill Excel.
- `NUMBERVALUE` tôn trọng dấu thập phân/nhóm tùy biến và `%`.
- `YEARFRAC` hỗ trợ basis 0/1/2/3/4, mặc định US 30/360.
- `AND`/`OR`/`XOR` lan truyền lỗi; text trong range bị bỏ qua, text literal không hợp lệ trả `#VALUE!`.

## 3. Kiểm chứng

- `npm run office:evidence:excel`: 505 hàm đăng ký; **155 case có kỳ vọng độc lập — 155 PASS, 0 FAIL**; 746 probe tên hàm ghi `UNVERIFIED` (không tính PASS).
- **Excel 16.0 COM oracle**: scalar **649 công thức, 635 đánh giá được, 0 lệch** + array/spill **38 công thức, 0 lệch**; phủ **486/505 hàm**. 14 công thức scalar dùng array-constant/function mà Excel desktop từ chối (đã cover bằng bộ range thật hoặc ghi nhận). Thêm 10 hàm được kiểm chứng định nghĩa/tính chất (NOW/TODAY, RAND/RANDBETWEEN/RANDARRAY, IMTANH, JIS, EUROCONVERT, TRIMRANGE, ISOMITTED) → **500/505 hàm có kiểm chứng** (ODDFPRICE/ODDFYIELD và ODDLPRICE/ODDLYIELD đã sửa, khớp Excel). **5 hàm còn lại** (FORECAST.ETS×4, TBILLEQ) chưa kiểm chứng — không tính là đã đạt. Evidence: `08_testing/evidence/excel-desktop-oracle.json`.
- `npm run office:test`: **679/679** PASS, gồm regression riêng cho `ROUND`, `ROUNDUP`, `ROUNDDOWN`, `MOD`, `ISBLANK`, `WEEKDAY`, `EDATE`, `TEXT`, `NUMBERVALUE`, `YEARFRAC`, `PRODUCT`.
- `task-475-perf.json` đã bỏ các trường chưa đo (`fps`, `mainThreadLongTaskMs`, `syncBaselineMs`) và chỉ giữ số đo thật.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Phát hiện khi thay "đếm tên hàm" bằng kiểm chứng giá trị kỳ vọng; sửa 15 hành vi (12 hàm + AND/OR/XOR); evidence 155 case/0 FAIL | Developer + QA/QC |
