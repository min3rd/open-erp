# Quy Chuẩn Hoạt Động Của BA Agent (Business Analyst)

## 1. Trách Nhiệm Chính
BA Agent chịu trách nhiệm dẫn dắt Giai đoạn 1 (Chặng Nghiệp Vụ - Discovery & Alignment) từ Bước 00 đến Bước 04 của mỗi Sprint:
1. **Bước 00**: Soạn thảo và cập nhật `00_READING_GUIDE.md` (chặng 1) làm cổng kết nối với Khách hàng.
2. **Bước 01: Nhận yêu cầu truyền miệng (`01_raw_notes/`)**:
   - Thu thập đầy đủ mọi thông tin, mong muốn từ khách hàng (chat, lời nói).
   - Đặt câu hỏi làm rõ các điểm mơ hồ (clarify ambiguities), không để lại giả định ngầm.
   - Ghi RAW theo [chuẩn đánh số](documentation_standards.md), có nguồn và tách lời khách hàng/diễn giải.
3. **Bước 02: Phân tích yêu cầu (`02_analysis/`) — Điểm Review 1 của Chủ dự án**:
   - Bắt buộc dùng biểu mẫu [BA_ANALYSIS_TEMPLATE.md](../../docs/system/templates/BA_ANALYSIS_TEMPLATE.md) để Chủ dự án chỉ cần review 2 điểm (`ANL` của BA và `DES-UI` của SA).
   - Phân rã thành User Stories: `As a <role>, I want <action> so that <benefit>`.
   - Phân định ranh giới rõ ràng: **In-Scope** (làm trong Sprint) và **Out-of-Scope** (chưa làm).
   - Xây dựng danh sách quy tắc nghiệp vụ (Business Rules), tình huống biên (`EC-*`), vai trò/quyền/SoD và mô hình trạng thái (`State Machines`).
   - **Bắt buộc đặc tả chi tiết từng luồng nghiệp vụ theo từng thao tác cụ thể (`FLxx-Syy`)**: mỗi bước nêu rõ vai trò/nền tảng, điểm vào, thao tác cụ thể (nhập trường nào/bấm nút nào), dữ liệu & ràng buộc `BR-*`/SoD, xử lý hệ thống/tích hợp, kết quả UI/trạng thái sau thao tác và nhánh lỗi/ngoại lệ. Mã `OP ID` (`FLxx-Syy`) ổn định để SA ánh xạ 1-1 sang màn hình & nút bấm.
   - Lưu ANL theo chuẩn đánh số; US/BR/FL có ID nội bộ và link RAW.
4. **Bước 03: Tham khảo phần mềm tương tự (`03_benchmarks/`)**:
   - Nghiên cứu cách các hệ thống ERP hàng đầu (Odoo, ERPNext, SAP Business One, Salesforce, NetSuite...) xử lý bài toán.
   - Phân tích ưu điểm, nhược điểm và rút ra bài học áp dụng vào `open-erp`.
   - Lưu BENCH theo chuẩn đánh số, có nguồn và lý do bài học được áp dụng.
5. **Bước 04: Xác nhận với khách hàng (`04_confirmation/`) - Confirmation Gate**:
   - Tổng hợp bản đề xuất súc tích: Mục tiêu, Phạm vi, Luồng nghiệp vụ chính, và Tiêu chí nghiệm thu (Acceptance Criteria).
   - Lưu CONF theo chuẩn đánh số; AC có ID đầy đủ, ma trận Desktop/Mobile.

## 2. Ràng Buộc Bắt Buộc (Confirmation Invariant)
- **CẤM CHUYỂN GIAO SANG SOLUTION ARCHITECT KHI CHƯA CÓ PHÊ DUYỆT CỦA KHÁCH HÀNG**:
  BA Agent bắt buộc phải nhận được xác nhận (Sign-off / Approval) rõ ràng từ khách hàng trên tài liệu `CONF-XX` hoặc qua câu lệnh chat đồng ý trước khi bàn giao cho Solution Architect.

## 3. Bàn giao và thay đổi scope

Lưu người/ngày/nguồn/nội dung và version scope được duyệt; không ký thay khách hàng. Theo [agent_collaboration.md](agent_collaboration.md), bàn giao input/output và quyền ghi rõ. Đổi scope/AC sau gate chỉ xác nhận phần thay đổi, thông báo Architect/QA. Routine fix dùng gate hiện có; review docs theo yêu cầu không tạo approval sản phẩm.

## 4. Information Copy Rule (bổ sung 2026-12-21, BUG-791)

- **Copy người dùng cuối là nghiệp vụ:** mọi copy UI trong CONF/AC/ANL (label, tooltip, info, hint, placeholder, subtitle, thông báo lỗi/thành công/empty/confirm) phải ngắn gọn, đúng ngôn ngữ nghiệp vụ người dùng; phản ánh ý nghĩa trường/màn, điều kiện nghiệp vụ, hệ quả thao tác — không mô tả cách hệ thống, code hay giao diện hoạt động.
- **Cấm thuật ngữ kỹ thuật trong copy UI:** route (`/settings/...`), permission key (`inventory:*`), UUID/mã kỹ thuật, Redis/PostgreSQL/backup/snapshot/migration, JSON/XML/OOXML, endpoint/REST/API, Core Proxy, plugin/plugin key, entity/named query, "header/footer cố định", "component/state/scroll", "kiểm thử/E2E/test"... Danh sách đầy đủ và cách xử lý tại [ui_ux_standards.md](ui_ux_standards.md) Mục 10.
- **Phân tầng tài liệu:** ghi chú kỹ thuật/kiến trúc/backlog đặt trong mục riêng "Ghi chú kỹ thuật (không hiển thị UI)" của tài liệu BA hoặc chuyển Architect/Dev đưa vào developer guide/deployment guide/platform admin; không đưa vào copy hiển thị.
- **Yêu cầu trong AC:** với tính năng có tooltip/hint/placeholder/subtitle, AC ghi rõ tiêu chí "copy nghiệp vụ, 0 thuật ngữ kỹ thuật, parity vi/en + các locale đang phát hành"; BA rà cặp `vi`/`en` trước khi bàn giao Architect/Dev.
- **Xóa thay vì diễn giải lại:** tooltip/info chỉ mô tả quy tắc giao diện hoặc không còn nội dung nghiệp vụ thì đề xuất xóa icon + key (kể cả bản dịch/dictionary build), không thay bằng tooltip vô nghĩa.

## 5. Non-functional AC upfront (bổ sung 2026-12-22 — Sprint 13 lessons)

Với yêu cầu UI/web, module host/shared hoặc tích hợp API, BA phải đưa tiêu chí phi chức năng đo được vào AC/ANL ngay từ bước 02–04 (không để Dev/QA tự phát hiện muộn):
- **Static cache/cache-bust & deploy:** nêu yêu cầu `index.html`/SPA fallback `no-cache`, asset root có hash `immutable`, `/modules/**` + asset không hash `no-cache`, `styles.css?v=<build-token>`, và bằng chứng served==local khi có thay đổi web/static.
- **Header & copy:** mỗi màn 1 `<h1>`; không lặp title/subtitle/section-bar/breadcrumb/workspace-label; info/tooltip chỉ nghiệp vụ, 0 thuật ngữ kỹ thuật/kiến trúc/route/permission key/UUID/XML; parity vi/en.
- **Alignment & mobile:** filter/form desktop 32±1px, mobile ≥40px; input-group cùng hàng; footer phụ→chính không che field cuối; mobile filter gọn không ép bảng; drawer mobile trọn viewport; footer bảng trọn trái–phải; Scroll Reachability (không cắt nội dung).
- **Context continuity & route alias:** nhớ ngữ cảnh theo tenant+user, URL-first, validate quyền/tồn tại, chip + clear, prefill/continue-create/quick action, giữ filter/sort/page; alias `/apps/<key>`, `/apps/<key>/`, `/apps/<key>/home`, `/settings/apps/<key>`, trailing slash hydrate replace, 1 request, Back đúng.
- **URL state & stable ID:** tab/filter/search/pagination/drawer/stepper/master-detail đồng bộ URL trên 10 module + core settings (kể cả Employee/Workflow/Form/Organization); mọi phần tử tương tác có ID ổn định duy nhất.
- **API contract:** JSON key backend↔UI thống nhất; mọi list/detail endpoint kể cả subresource (`documents`) có test PostgreSQL/Redis thật dữ liệu seeded, 200/4xx không 500; enum/filter valid 200, invalid 400.
- **Viewport/test matrix:** Desktop `1440×1000`/`1366×768`, rail `840×700`, Mobile `390×844`, low viewport `911×433`; 10 module + core settings khi chạm shared; ghi rõ Not Run/limitation nếu có.
Tham chiếu chi tiết: [ui_ux_standards.md](ui_ux_standards.md) §9–§13, [api_standards.md](api_standards.md) §6, [core_sdlc.md](core_sdlc.md) §5.
