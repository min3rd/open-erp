# Quy Trình SDLC Chuẩn Mực & Bản Đồ Quy Tắc Multi-Agent (Master Index)

Dự án này áp dụng mô hình **Multi-Agent hướng tài liệu (Docs-driven SDLC)** với 9 bước chuẩn mực đóng gói theo từng Sprint.

Hệ thống quy tắc đã được phân rã thành các file chuyên biệt theo từng vai trò Agent và lĩnh vực kỹ thuật trong `.agents/rules/`:

## 1. Bản Đồ Quy Tắc Chuyên Biệt (Modular Rules Map)

| File Quy Tắc | Phạm Vi Áp Dụng | Nội Dung Trọng Tâm |
| :--- | :--- | :--- |
| [core_sdlc.md](core_sdlc.md) | **Toàn bộ Agent** | 3 nguyên tắc bất di bất dịch, mô hình Sprint-Pack (00-09), file-based item tracking, điều kiện đóng Sprint (DoD Gate). |
| [agent_collaboration.md](agent_collaboration.md) | **Điều phối & mọi vai trò** | Owner/write scope, dependency, baseline, handoff và tích hợp song song. |
| [documentation_standards.md](documentation_standards.md) | **Agent & dev con người** | Thứ tự đọc, namespace ID, version, aliases legacy, metadata và cách viết. |
| [agent_ba.md](agent_ba.md) | **BA Agent** | Ghi chép yêu cầu thô (01), Phân tích User Story (02), Benchmarks Odoo/ERPNext (03), Chốt Confirmation Gate (04). |
| [agent_architect.md](agent_architect.md) | **Solution Architect** | Nghiên cứu giải pháp (05), Thiết kế chi tiết DB/API/UI (06), Core minimal invariant, Tenant data isolation/RLS, Modular Monolith: Core vs Business Modules, Module Registry. |
| [agent_developer.md](agent_developer.md) | **Developer Agent** | Lập trình Quarkus Java & Angular 22 / Ionic 8 (07), No H2 policy, Config-driven URL, Type-safe Enums, Zero .spec.ts frontend. |
| [agent_qa.md](agent_qa.md) | **QA/QC Agent** | Lập Test Plan (08), một TR canonical duy nhất cập nhật theo version, test theo luồng với ảnh nhúng, Test Backend trên PostgreSQL/Redis thật, Browser Manual Testing, Bug report. |
| [agent_pm.md](agent_pm.md) | **PM Agent** | Khởi tạo Sprint (00), Quản lý Task Board, Kiểm tra DoD Gate, Nghiệm thu đóng Sprint (09). |
| [ui_ux_standards.md](ui_ux_standards.md) | **Architect & Dev** | Mật độ thông tin cao (High density), góc sắc nét vuông vắn (Sharp), triết lý Anti-Modal (Drawer xếp tầng, Split-screen), Stable Element ID (`#id`) cho QA/automation. |
| [api_standards.md](api_standards.md) | **Architect, Dev, QA** | Code-driven i18n (`code` UPPER_SNAKE_CASE), Khung phản hồi chuẩn, Chuẩn hóa `ResponseKey` enum. |

---

## 2. Thứ Tự Đọc Quy Tắc & Nguồn Chính

Master Index → core_sdlc → agent_collaboration → documentation_standards → rules vai trò/lĩnh vực → reading guide sprint. Skill là playbook, templates là khung điền; chúng dẫn tới nguồn chính sách chuẩn. AGENTS.md giữ guardrails; nếu mâu thuẫn phải ghi nhận/đồng bộ, không tự bỏ guardrail.

Scope/approval tại CONF; contract tại DES; trạng thái item tại file riêng; QA tại TR canonical duy nhất có baseline/evidence; closure tại REV. Task board/reading guide tổng hợp bằng link. Không suy ra approval từ checkbox/số test.

Dev mới đọc [Developer Reading Guide](../../docs/08_developer_guides/00_READING_GUIDE.md). Rules phục vụ agent; guides giải thích hệ thống/code cho con người.

## 3. Quy Trình 9 Bước Tuần Tự Trong Sprint-Pack
Mỗi Sprint được đóng gói trọn gói trong `docs/sprints/sprint_XX_<tên_sprint>/`:
- **00. Bản đồ đọc & Xác nhận** (`00_READING_GUIDE.md`) - Cổng giao tiếp bắt đầu duy nhất cho Khách hàng & Reviewer
- **01. Nhận yêu cầu truyền miệng** (`01_raw_notes/`) - Phụ trách: BA Agent
- **02. Phân tích yêu cầu** (`02_analysis/`) - Phụ trách: BA Agent (**Điểm Review 1**: chi tiết từng luồng nghiệp vụ theo từng thao tác `FLxx-Syy` theo [BA_ANALYSIS_TEMPLATE.md](../../docs/system/templates/BA_ANALYSIS_TEMPLATE.md))
- **03. Tham khảo phần mềm tương tự** (`03_benchmarks/`) - Phụ trách: BA Agent
- **04. Xác nhận với khách hàng** (`04_confirmation/`) - Phụ trách: BA Agent & Khách hàng ký duyệt (Confirmation Gate)
- **05. Nghiên cứu giải pháp** (`05_solutions/`) - Phụ trách: Solution Architect
- **06. Thiết kế giải pháp chi tiết** (`06_designs/`) - Phụ trách: Solution Architect (DB, API, UI — **Điểm Review 2**: từng màn hình & từng nút bấm ánh xạ 1-1 theo `FLxx-Syy` tại [SA_UI_DESIGN_TEMPLATE.md](../../docs/system/templates/SA_UI_DESIGN_TEMPLATE.md))
- **07. Phân rã nhiệm vụ & Lập trình** (`07_items/` & `src/`) - Phụ trách: Developer Agent (tạo & cập nhật đồng bộ ticket trên GitHub Issues qua GitHub CLI `gh` theo [core_sdlc.md](core_sdlc.md) §3.1)
- **08. Kiểm thử** (`08_testing/`) - Phụ trách: QA/QC Agent; một TR canonical duy nhất, cập nhật version, test theo luồng sử dụng và nhúng đủ ảnh nghiệm thu
- **09. Nghiệm thu & Đóng Sprint** (`09_review/`) - Phụ trách: PM Agent

---

## 4. Danh Mục Các Điều Nghiêm Cấm Tuyệt Đối (Immutable Prohibitions)

> **Ghi chú hiệu lực (2026-12-17):** các điều khoản kiến trúc cập nhật theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17 — Modular Monolith SME (một backend artifact, một web dist, một PostgreSQL schema `public` + RLS, một Redis, 4 container mặc định). Các bất biến nền tảng giữ nguyên.

1. Nhảy cóc trực tiếp sang bước Lập trình khi chưa có xác nhận từ khách hàng và tài liệu thiết kế chi tiết trong thư mục `docs/`.
2. Đóng Sprint hoặc bàn giao release khi vẫn còn tồn đọng task/bug ở mức `Critical` hoặc `High`.
3. Đưa nghiệp vụ chuyên biệt vào Core hoặc truy vấn dữ liệu tenant thiếu context `tenant_id` đã xác thực; auth/platform toàn cục phải theo scope/phân quyền trong thiết kế, không làm lối bỏ tenant isolation/RLS.
4. Cập nhật schema/module hoặc bật/tắt module làm phá vỡ cấu trúc CSDL hoặc làm mất dữ liệu của Tenant mà không qua Flyway Migration/Backup an toàn; tắt module phải giữ dữ liệu.
5. Viết UI component ad-hoc rải rác bên ngoài thư viện giao diện dùng chung hoặc tự ý cài đặt thư viện UI bên thứ 3.
6. Khai báo Entity CSDL trong module mà không đăng ký vào Entity Registry chung của hệ thống (`@RegisterEntity`, `module_key`).
7. Bàn giao tính năng hoặc đóng Sprint mà thiếu tài liệu hướng dẫn sử dụng (kèm hình ảnh minh họa) hoặc thiếu tài liệu triển khai liên quan.
8. Bắt buộc Kafka/MongoDB/Read-Replica/MinIO/PgBouncer/ClamAV/Vault/registry hoặc plugin container cho luồng mặc định; dịch vụ nặng chỉ chạy qua profile tùy chọn khi thật cần.
9. Viết unit test cho Frontend (Angular/Ionic) làm lãng phí thời gian hoặc tự ý thêm thư viện kiểm thử frontend.
10. Lạm dụng pop-up Modal để hiển thị chi tiết hoặc biểu mẫu nhập liệu khi có thể sử dụng Drawer trượt, chia màn hình (Split-View) hoặc Router con.
11. Thiết kế hoặc trả về API response chứa message văn bản cứng đại diện cho kết quả nghiệp vụ mà không có mã định danh `code` chuẩn hóa cho Frontend đa ngôn ngữ.
12. Lưu trữ tài liệu Sprint rải rác ngoài thư mục Sprint-Pack (`docs/sprints/sprint_XX/`) hoặc thiếu file điều hướng `00_READING_GUIDE.md` dẫn đến việc người đọc không biết thứ tự tuần tự và bỏ sót bước xác nhận của khách hàng.
13. Sử dụng CSDL H2 hoặc các in-memory mock DB để kiểm thử backend thay vì kết nối trực tiếp PostgreSQL và Redis thật của môi trường dev.
14. Viết inline template HTML trong file component `.ts` của Frontend hoặc hardcode văn bản tĩnh mà không qua hệ thống đa ngôn ngữ i18n.
15. Sử dụng chuỗi tự do (string literal) cho các thuộc tính style, option, status, role thay vì khai báo và sử dụng Enum chuẩn hóa.
16. Đặt mã nguồn UI component dùng chung vào bên trong riêng thư mục Web hoặc Mobile làm mất khả năng tái sử dụng giữa hai nền tảng.
17. Hardcode URL frontend hoặc đường dẫn liên kết trong mã nguồn Backend thay vì nạp qua cấu hình Quarkus `@ConfigProperty`.
18. Tạo enum style/variant riêng biệt phân mảnh cho từng component thay vì dùng chung bộ Design Token Enums (`ColorVariant`, `SizeVariant`).
19. Viết trực tiếp mã markup lặp lại cho các thành phần giao diện dùng chung thay vì đóng gói component dùng chung.
20. Hardcode các chuỗi string literals cho response data keys thay vì sử dụng Java/TypeScript enum `ResponseKey`.
21. Viết service backend trả về Map<String, Object> tự do cho dữ liệu nghiệp vụ thay vì định nghĩa class DTO cố định.
22. Tạo nhiều test report trong một sprint, tách ảnh nghiệm thu ra ngoài TR, hoặc kiểm thử/chụp ảnh từng chức năng rời rạc thay vì luồng sử dụng end-to-end.
23. Thiếu `id` ổn định trên thành phần giao diện/phần tử thuộc luồng nghiệp vụ, dùng ID ngẫu nhiên/trùng/text hiển thị làm selector khiến script QA không định vị được.

> **Bổ sung 2026-12-22 (Sprint 13 lessons):** các điều cấm vận hành lặp lại tại [AGENTS.md](../../AGENTS.md) điều 36–44 và checklist [core_sdlc.md](core_sdlc.md) §5 có hiệu lực toàn repo; chi tiết theo vai tại `agent_developer/agent_qa/agent_pm/agent_ba/agent_architect`, [ui_ux_standards.md](ui_ux_standards.md) §9–§13, [api_standards.md](api_standards.md) §6.
