# [TRACE-SXX-NNN] Truy vết yêu cầu tới bằng chứng

| Trường | Giá trị |
| :--- | :--- |
| ID / trạng thái / phiên bản | TRACE-SXX-NNN / Draft / 0.1 |
| Owner / reviewer / cập nhật | <điều phối> / Chưa review / YYYY-MM-DD |
| Đầu vào / đọc trước / đọc tiếp | <CONF + version> / <ANL link> / <TP hoặc REV link> |

Đặt trong 06_designs, cập nhật khi thiết kế/item/test đổi. Một AC có nhiều dòng nếu cần nhiều kịch bản; dùng ID đầy đủ và link thật. Không đánh Pass nếu chưa có baseline và kết quả thực thi.

| Nguồn RAW/US/BR | Mã thao tác BA (OP ID) | CONF/AC | Thiết kế/version | Màn hình / Nút bấm SA (SCR / ACT / #id) | Item/dependency | Test case | Baseline/kết quả | Evidence/REV |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| <link> | `FL01-S01` | <id cha/AC-01> | <link> | `SCR-SXX-01` / `ACT-SXX-001` / `#<id>` | <file item> | <TP/TC-01> | Not Run | Chưa có |

Phần chưa covered: lý do, owner, blocker và kế hoạch. Deferred không đồng nghĩa covered.
