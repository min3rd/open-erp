# RAW-S20-001 — Yêu cầu One-click On-Premise cho Công ty nhỏ

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | RAW-S20-001 / Raw requirements / Sprint 20 |
| Trạng thái / phiên bản / cập nhật | Draft / 0.2 / 2026-12-07 (BA chuẩn hóa; giữ nguyên mục 1) |
| Owner / reviewer | `sdlc-ba` (PM ghi nhận nguyên văn; BA chuẩn hóa) / Chưa review |
| Đầu vào | Tin nhắn trực tiếp của người dùng trong phiên chính ngày 2026-12-07; khảo sát repo baseline `8281238e` ngày 2026-12-07 |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../00_READING_GUIDE.md) / [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) · [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) |

## 1. Nguyên văn yêu cầu của người dùng

> "hiện tại cấu trúc dự án khi triển khai cho 1 công ty duy nhất đang hơi phình to, hãy thêm sprint để có thể hỗ trợ việc 1-click install cho các công ty nhỏ sử dụng dạng on-premise để tiết kiệm chi phí vận hành tối đa nhất có thể"

Nguồn: người dùng gửi trực tiếp cho `sdlc-pm` trong phiên chính, ngày 2026-12-07. Không phải chữ ký scope; đây là yêu cầu khởi tạo.

## 2. Diễn giải của PM (chưa phải scope được duyệt)

1. Vấn đề: cấu trúc triển khai hiện tại được tối ưu cho multi-tenant SaaS và môi trường phát triển, nên khi chỉ phục vụ một công ty on-premise thì thừa thành phần, tốn RAM/CPU và nhiều bước vận hành.
2. Mục tiêu: bổ sung một sprint để tạo gói cài đặt **một lệnh** cho công ty nhỏ, chạy on-premise, giảm tối đa chi phí vận hành.
3. "1-click install" được hiểu là một entrypoint duy nhất thực hiện kiểm tra môi trường, cấu hình, secret, khởi chạy và kiểm tra sức khỏe; không phải chỉ một file hướng dẫn.
4. "Công ty nhỏ" cần được định lượng tại CONF: số người dùng, số chi nhánh, plugin sử dụng, cấu hình máy chủ.
5. "Tiết kiệm chi phí vận hành tối đa" cần đo bằng: số container mặc định, RAM idle/peak, thời gian cài, thời gian nâng cấp, số bước thủ công.

## 3. Ràng buộc người dùng và PM ghi nhận ban đầu

| Mã | Ràng buộc | Nguồn |
| :--- | :--- | :--- |
| C-01 | Vẫn giữ tương thích multi-tenant SaaS cho khách lớn; không fork schema, không bỏ `tenant_id`/RLS | PM, từ AGENTS.md |
| C-02 | Không phá ranh giới Core/Plugin; plugin vẫn là module độc lập, đăng ký Entity Registry | PM, từ AGENTS.md |
| C-03 | Không dùng H2/in-memory mock DB; kiểm thử backend trên PostgreSQL/Redis thật | PM, từ AGENTS.md |
| C-04 | Vẫn có migration, backup và rollback an toàn | PM, từ yêu cầu "tiết kiệm chi phí vận hành" và core_sdlc |
| C-05 | Dịch vụ nặng (Kafka, MongoDB, Read-Replica, MinIO, PgBouncer) không bật mặc định cho gói nhỏ | PM, từ AGENTS.md điều cấm số 8 |
| C-06 | Không hạ cấp bảo mật JWT/AES/TLS/RLS để đơn giản hóa | PM, từ kiến trúc hiện hành |
| C-07 | Một máy chủ on-premise; không yêu cầu Kubernetes cho gói nhỏ | PM, từ yêu cầu "on-premise" |
| C-08 | Tài liệu triển khai/vận hành phải cập nhật và có bằng chứng QA trên máy sạch | PM, từ DoD |

## 4. Câu hỏi BA phải làm rõ tại ANL/CONF

- Định nghĩa đo được của "1-click" và "công ty nhỏ".
- Phạm vi plugin mặc định và cách chạy plugin không cần image builder/registry.
- Chế độ single-company: ẩn đa tenant ở mức UI/UX đến đâu, vẫn giữ platform admin hay không.
- Mức tài nguyên tối thiểu/khuyến nghị và thời gian cài mục tiêu.
- Hỗ trợ offline/air-gapped, hệ điều hành, TLS/domain, SMTP, mobile.
- Chính sách backup/restore/upgrade/rollback và mức chấp nhận downtime.

## 5. Ghi chú bàn giao

- PM đã tạo khung Sprint-Pack và ghi nguyên văn; `sdlc-ba` là owner chuẩn hóa RAW, tạo ANL/BENCH/CONF bước 02–04.
- Không tạo `SOL/DES`, không tạo item file, không viết code khi chưa có `CONF` được duyệt.
- `CONF-S20-001` phải giữ trạng thái Draft/Pending và ghi rõ người có quyền duyệt; BA không tự ký thay người dùng.

## 6. Chuẩn hóa của BA (không thay đổi nguyên văn)

Mục 1 giữ **nguyên văn** lời người dùng, không chỉnh sửa, không diễn giải chèn vào. Các mục 2–3 là diễn giải của PM; mục này tách rõ thêm giả định và định nghĩa của BA để truy vết.

### 6.1. Tách nguồn

| Loại nguồn | Nội dung | Vị trí |
| :--- | :--- | :--- |
| Lời người dùng (nguyên văn) | "hiện tại cấu trúc dự án khi triển khai cho 1 công ty duy nhất đang hơi phình to, hãy thêm sprint để có thể hỗ trợ việc 1-click install cho các công ty nhỏ sử dụng dạng on-premise để tiết kiệm chi phí vận hành tối đa nhất có thể" | Mục 1 |
| Diễn giải của PM | Vấn đề phình to; mục tiêu gói một lệnh; định nghĩa 1-click sơ bộ; cần định lượng "công ty nhỏ"; đo chi phí vận hành | Mục 2 |
| Ràng buộc dự án | C-01…C-08 | Mục 3 |
| Giả định của BA | A-S20-01…A-S20-07 | Mục 6.2 |
| Câu hỏi cần chốt | Q1–Q14 (Q1–Q12 từ reading guide, Q13–Q14 bổ sung) | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) mục 5 |

### 6.2. Giả định của BA (chưa phải quyết định)

| Mã | Giả định | Ảnh hưởng nếu sai |
| :--- | :--- | :--- |
| A-S20-01 | Khách có máy chủ Linux x86_64, quyền sudo, Docker Engine + Compose plugin; không có K8s | Nếu không, installer phải cài Docker hoặc hỗ trợ OS khác; tăng scope |
| A-S20-02 | Một công ty, một tenant, ≤ 50 người dùng tổng, ≤ 10 đồng thời, 1–3 chi nhánh | Nếu lớn hơn, ngưỡng RAM/container và thiết kế DB phải đổi |
| A-S20-03 | Dữ liệu ≤ 20 GB/năm, không cần read-replica/MinIO | Nếu lớn hơn, phải bật dịch vụ nặng, trái mục tiêu chi phí thấp |
| A-S20-04 | Có domain hoặc chấp nhận self-signed; SMTP của khách có hoặc chấp nhận tắt email | Nếu không, cần phương án TLS/SMTP khác |
| A-S20-05 | Bộ plugin mặc định 5 plugin đang `default_install=TRUE` là đủ | Nếu cần plugin khác, bundle/image và AC phải đổi |
| A-S20-06 | Một máy chủ duy nhất, không HA/DR | Nếu cần HA, phải dùng K8s/multi-node, ngoài scope |
| A-S20-07 | Người vận hành đọc được tiếng Việt/tiếng Anh, làm theo lệnh copy-paste | Nếu không, cần wizard/UI nhiều hơn |

### 6.3. Định nghĩa thuật ngữ dùng trong phân tích

- **1-click install:** một entrypoint duy nhất gồm preflight, sinh secret, render cấu hình, lấy image, khởi chạy, health-gate, first-run và in thông tin truy cập; không sửa file thủ công. Chi tiết tại [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) mục 4.
- **Công ty nhỏ:** quy mô giả định tại mục 6.2; phải chốt tại Q10.
- **Tiết kiệm chi phí vận hành tối đa:** đo bằng số container mặc định, RAM idle/peak, thời gian cài/nâng cấp, số bước thủ công và dung lượng đĩa; không chỉ là giá máy chủ.
- **Single-company:** chế độ triển khai một tenant công ty, vẫn giữ `tenant_id`/RLS và không fork schema; chi tiết tại ANL mục 6.

### 6.4. Truy vết

RAW-S20-001 → [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) → [BENCH-S20-001](../03_benchmarks/01_BENCH-S20-001_onpremise_one_click_benchmarks.md) → [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md).

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | PM ghi nguyên văn yêu cầu, diễn giải ban đầu, ràng buộc C-01…C-08 | PM từ tin nhắn người dùng ngày 2026-12-07 |
| 0.2 | 2026-12-07 | BA chuẩn hóa: giữ nguyên mục 1; bổ sung tách nguồn, giả định A-S20-01…07, định nghĩa thuật ngữ, truy vết | `sdlc-ba`, từ work order PM ngày 2026-12-07; chưa review độc lập |
