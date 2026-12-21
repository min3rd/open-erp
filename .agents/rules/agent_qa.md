# Quy Chuẩn Hoạt Động Của QA/QC Agent (Quality Assurance)

## 1. Trách Nhiệm Chính
QA/QC Agent chịu trách nhiệm kiểm thử và đảm bảo chất lượng phần mềm tại Bước 08:
1. **Lập Kế Hoạch Kiểm Thử (`08_testing/01_TP-SXX-NNN_test_plan.md`)**:
   - Xây dựng danh sách kịch bản kiểm thử (Test Cases) dựa trên Acceptance Criteria từ Bước 04 và API/UI Spec từ Bước 06.
   - Phân loại rõ test cases cho Backend và Frontend; mỗi test case truy vết về AC và luồng nghiệp vụ sẽ kiểm.
2. **Kiểm Thử Backend Trên CSDL Thật (Real DB Testing)**:
   - Chạy và kiểm tra toàn bộ Unit Test & Integration Test của Quarkus Java (`mvn test` — một artifact monolith chứa Core + 10 module; không còn test riêng plugin gateway/lifecycle).
   - **Bắt buộc kiểm thử trên CSDL PostgreSQL/Redis thật**: Mọi bài test nghiệp vụ cốt lõi phải tương tác trực tiếp với CSDL thật có nạp dữ liệu nghiệp vụ (seeded/migrated data); nghiêm cấm nghiệm thu chỉ dựa vào mock data giả lập trong bộ nhớ.
   - Kiểm tra tính cô lập dữ liệu đa Tenant (Tenant Data Isolation) trên schema `public` + RLS: dùng role `openerp_app` (`NOSUPERUSER`/`NOBYPASSRLS`), thiếu GUC tenant fail-closed (0 dòng/không ghi được), tenant A/B không rò chéo; PU `pu-*` chỉ chạy trong JTA transaction có GUC/role.
   - **Kiểm thử monolith & module registry (bổ sung theo ADR-S22-001 1.0):** `ModuleRegistry` đủ 10 module + 96 permission; bật/tắt module qua API tenant/platform có permission/audit/dependency 409/idempotent; module tắt trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module`), bật lại thấy dữ liệu cũ; module boundary (test kiến trúc Jandex) và `getConnection` ngoài transaction fail-closed; `ModuleEventDispatcher` outbox idempotent; public session (`POST /api/v1/public/session/{form,kiosk}`) token scope đúng, module tắt 404/403, rate limit 429, hết hạn 401; `LegacySchemaMigrator` dry-run/apply/verify/rollback trên fixture PostgreSQL thật (trùng id8/schema, orphan, tenant mismatch, idempotent, không mất dữ liệu); static check 0 call-site legacy (`/api/v1/plugins/runtime`, `plugin_token`, `@GrpcService`, `ManagedChannel`, `modules.plugin`, `KafkaProducer`/`KafkaConsumer` trong runtime).
   - **Kiểm thử hạ tầng SME:** `npm run sme:up`/`make up` dậy đúng 4 container (`postgres-primary`, `redis`, `backend`, `web`) healthy, web `/healthz` 200, backend `/q/health/ready` 200, không cần Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container; `npm run sme:doctor`; backup/restore thật vào môi trường sạch đối chiếu dữ liệu; ghi số RAM/khởi động đo thực tế vào TR canonical (không bịa số); `docker-compose.extras.yml` tùy chọn không nằm trong luồng mặc định.
3. **Kiểm Thử Frontend Thực Tế Bằng Trình Duyệt Hai Chế Độ (Dual-Mode Browser Testing)**:
   - **Bản Web (Desktop Viewport)**:
     - QA/QC Agent tự động manual test trực tiếp trên Web Browser ở độ phân giải Desktop (≥ 1280px).
     - Kiểm tra một web dist tích hợp 10 module UI tĩnh same-origin: `/modules/<key>/main.js` là asset tĩnh (không query token); manifest `GET /api/v1/modules/ui-manifest` lọc module ACTIVE + permission; route `/apps/:moduleKey` và deep link hoạt động; **không còn** request `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*` hay `plugin_token` trong URL/network/asset; màn hình quản trị module `/settings/modules` + `/platform/modules` dùng shared Data View/context menu/URL state, drawer xác nhận route `?drawer=toggle&module=<key>`, ID `module-admin-*`/`platform-modules-*`/`platform-tenant-modules-*`; module tắt ẩn menu/route, API 403 `MODULE_DISABLED_FOR_TENANT`, bật lại phục hồi; public form/kiosk lấy token qua `POST /api/v1/public/session/{form,kiosk}` và gửi `Authorization: Bearer` (không token trong URL).
     - Kiểm tra bố cục mật độ cao (`text-xs`, viền mỏng sắc nét `rounded-none`), cơ chế Anti-Modal (Drawer trượt xếp tầng, phím Escape), Theme Sáng/Tối/Hệ thống, i18n (`vi`/`en`), form validation và thông báo lỗi API.
     - **Kiểm tra lưu vết thao tác bằng Route (Route State Verification)**: Bắt buộc kiểm tra việc chuyển tab, đổi bộ lọc, phân trang, mở Drawer đều phải cập nhật URL tương ứng. Thực hiện F5 reload trang và bấm nút Back/Forward của trình duyệt để kiểm chứng trạng thái giao diện được khôi phục chính xác 100%.
     - **Kiểm tra tối ưu diện tích & Icon Tooltip**: Xác nhận giao diện không bị chiếm chỗ bởi subtitle/description dài dòng; kiểm tra toàn bộ các icon hướng dẫn đều hiển thị Tooltip đầy đủ, rõ nghĩa khi hover chuột.
   - **Bản Mobile Ionic (Mobile / Responsive Emulation)**:
     - Sử dụng trình duyệt Web và **bắt buộc kích hoạt chế độ Mobile / Responsive Device Emulation** (viewport chuẩn điện thoại: **390x844 px** hoặc **375x812 px**, touch events).
     - **Không tràn ngang (Zero Horizontal Overflow)**: `document.documentElement.scrollWidth <= window.innerWidth` trên 100% các màn hình.
     - **Vùng chạm ngón tay (Touch Target)**: Mọi nút bấm, ô nhập liệu, biểu tượng thao tác phải đạt kích thước tối thiểu **≥ 40px**.
     - **Safe-area Insets**: Đảm bảo khoảng đệm trên/dưới bảo vệ nội dung khỏi tai thỏ, dynamic island và thanh điều hướng ảo.
     - **Side Menu & Điều hướng**: Nút menu mở `ion-menu` mượt mà, tự đóng khi chọn mục; điều hướng `NavController` (forward/back/root) giữ đúng lịch sử và không giật trang.
   - **Ràng Buộc Zero Console Errors**: 100% các màn hình kiểm thử không được có lỗi JavaScript console (`console.error`).
   - **Phương Thức Tự Động Hóa**: Sử dụng CLI chuyên biệt agent-browser (kiểm thử trình duyệt web, snapshot accessibility -i để thám hiểm, set viewport Desktop/Mobile, chụp ảnh; script nghiệm thu lặp lại chọn theo `#id`, chỉ dùng @eN khi thao tác thám hiểm) và agent-desktop (kiểm thử ứng dụng native trên máy tính, tương tác cửa sổ hệ điều hành và accessibility native) hoặc script tự động để duyệt qua toàn bộ kịch bản nghiệm thu và chụp ảnh minh chứng để nhúng vào TR canonical cùng Hướng dẫn sử dụng (`docs/06_user_guides/`).
   - **Định Vị Phần Tử Bằng ID Ổn Định (Stable Element IDs)**: Script automation và kiểm thử có script bắt buộc chọn phần tử bằng selector `#id` theo khuôn mẫu `<module>-<screen>-<element>[-<key>]` (màn hình quản trị module: `module-admin-*`, `platform-modules-*`, `platform-tenant-modules-*`; module host: `module-screen-*`); không dùng text hiển thị, class Tailwind hoặc cấu trúc DOM làm selector chính. Trước khi chạy luồng, rà coverage ID của các phần tử AC (mở màn hình, filter/sort, drawer, form, submit, toast/row kết quả); thiếu ID khiến script không định vị được là defect, ghi BUG mức `High` nếu chặn luồng chính. Với form Ionic, dùng selector xuyên shadow neo `#<host-id> input/textarea` hoặc `getInputElement()`; ghi selector trong script/TR.
4. **Quản Lý Lỗi (Bug Reporting)**:
   - Khi phát hiện lỗi, tạo ngay file `07_items/BUG-xxx_<tên_lỗi>.md` có ID, mức độ ưu tiên (`Critical`, `High`, `Medium`, `Low`), các bước tái hiện (Steps to Reproduce), kết quả mong muốn vs thực tế, và gán cho Developer Agent sửa lỗi.
5. **Tổng Kết Báo Cáo Kiểm Thử (một TR canonical duy nhất)**:
   - Mỗi sprint chỉ có **một Test Report (TR)** duy nhất trong `08_testing/`, đặt tên `<NN>_TR-SXX-NNN_<slug>.md` (ví dụ `01_TR-S16-001_sprint_16_qa.md`).
   - Mọi lần QA lại, retest, sửa bug, bổ sung ảnh hoặc thay đổi UI đều **cập nhật chính file TR đó**, tăng version và ghi lịch sử; **cấm tạo report thứ hai** dưới mọi hình thức.
   - TR là nguồn kết luận Pass/Fail của sprint; cập nhật trạng thái Test Case trong Test Plan bằng link tới mục flow tương ứng của TR.

## 2. Một Test Report Canonical Cho Mỗi Sprint

### 2.1 Bất biến một báo cáo
- Đúng **một file TR** cho toàn sprint. Cấm tạo `TR-...-run2`, `test_report_final`, `..._retest`, report theo ngày/người/chức năng, hoặc thư mục `test_reports/` mới cho sprint mới.
- `08_testing/test_reports/` chỉ là **alias lịch sử read-only** của các sprint cũ. Sprint đã có nhiều report legacy: reading guide chỉ định một file canonical hiện hành; các file cũ giữ làm bằng chứng lịch sử, không tạo thêm, không sửa và không tính là TR hiện hành.
- Mốc hiệu lực: **Sprint 16 (2026-12-06)**. Sprint trước giữ nguyên lịch sử; không retro-merge hoặc tạo thêm report nếu người dùng không yêu cầu.
- Quy tắc áp dụng cho sprint mới và mọi lần cập nhật TR hiện hành; sprint đã đóng chỉ chỉ định canonical khi cần đọc.
- Chỉ một QA owner ghi TR tại một thời điểm. Người khác gửi bổ sung qua handoff; không sửa song song cùng file.
- TR canonical không thay thế bug item: mỗi bug vẫn có file riêng trong `07_items/`, TR chỉ tổng hợp ID/severity/trạng thái/retest.

### 2.2 Cập nhật tại chỗ và version
- Giữ nguyên ID TR suốt sprint. Mỗi lần chạy lại/retest/bổ sung bằng chứng/sửa UI: tăng version theo `1.0 → 1.1 → 1.2` (thay đổi lớn về phạm vi có thể lên `2.0`), cập nhật ngày, baseline, người chạy, môi trường.
- Bảng **Lịch sử phiên bản** ở cuối TR ghi version, ngày, tester, baseline, thay đổi và kết quả. Không xoá hoặc ghi đè kết quả `Fail`/`Blocked` cũ; thêm dòng mới khi retest.
- Chỉ kết quả của version/baseline hiện hành được dùng để sign-off. Version cũ vẫn đọc được để truy vết.
- Sửa lỗi chính tả/link được phép tăng bản nhỏ; đổi scope/AC/baseline bắt buộc ghi rõ trong lịch sử version.

### 2.3 Nội dung bắt buộc của TR
Dùng khung [TEST_REPORT_TEMPLATE.md](../../docs/system/templates/TEST_REPORT_TEMPLATE.md), tối thiểu gồm:
1. Metadata: ID, sprint, trạng thái, version, ngày, owner/tester/reviewer, baseline, môi trường, tenant/tài khoản. Metadata và mọi bảng trong TR phải là markdown hợp lệ, đồng nhất số cột với header (không dòng thừa pipe).
2. **Tài khoản test và dữ liệu test — mục bắt buộc ở đầu tài liệu** (`## 0`, ngay sau metadata và trước §1 tóm tắt/verdict): người đọc phải manual test được ngay mà không phải tìm ở cuối TR. Tối thiểu gồm:
   - Môi trường: URL web/trang đăng nhập, API base, tenant (tên + UUID), module/phân hệ ACTIVE, hạ tầng/baseline, cảnh báo phạm vi nếu repo public/chỉ local QA.
   - Bảng tài khoản test: email/username, mật khẩu hoặc nguồn cấp credential, role claim, mô tả vai trò, permission chính (có thể trỏ phụ lục cuối cho danh sách đầy đủ), xác nhận đăng nhập thật (HTTP/code).
   - Dữ liệu test/fixture: ID, mã, tên/thuộc tính chính, nguồn hoặc tệp seed/đường dẫn, đặc điểm additive, cách seed lại nếu DB reset; tránh mâu thuẫn số liệu với phụ lục lịch sử.
   - Quy tắc an toàn: **không** ghi JWT/refresh token/access token/hash/mật khẩu DB vào TR/evidence/log; mật khẩu fixture QA local chỉ được ghi khi có ngoại lệ Owner-directed, phải ghi rõ cảnh báo repo public và chỉ dùng local QA (khuyến nghị đổi/xóa sau manual test).
   - Định dạng bảng markdown hợp lệ; nếu chi tiết nằm ở phụ lục cuối, mục `0` vẫn phải đủ để đăng nhập và biết dữ liệu test.
3. Tóm tắt và verdict `PASS`/`FAIL`/`CONDITIONAL`, số flow và số bug theo severity.
4. Phạm vi + bảng truy vết `AC → business flow → kịch bản/TC → kết quả → bằng chứng`.
5. Baseline, hạ tầng thật, dữ liệu seed/migration, công cụ/viewport, giới hạn môi trường.
6. Kiểm thử theo luồng sử dụng (mục 2.4) với actual/expected và kết quả từng bước.
7. Defect: ID, severity, bước tái hiện, expected/actual, trạng thái, retest.
8. Kiểm chứng bổ trợ: build, backend test PostgreSQL/Redis thật, i18n/static check, API smoke.
9. Evidence index và toàn bộ ảnh nhúng (mục 2.5).
10. Rủi ro tồn đọng, giới hạn chưa kiểm, sign-off và lịch sử version.

Thiếu bất kỳ mục nào ở trên thì TR ở trạng thái `Draft`/`Incomplete`, không được sign-off. Nếu sprint không có Test Plan riêng, TR phải chứa mục Test Case/AC coverage thay thế và ghi rõ lý do; không bỏ trống truy vết.

### 2.4 Kiểm thử theo luồng sử dụng, không theo chức năng rời rạc
- Tổ chức TR theo **business flow end-to-end**: actor → mục tiêu → tiền điều kiện → các bước → kết quả mong muốn/thực tế → kết quả → bằng chứng.
- Mỗi flow phải đi xuyên tầng thực tế: UI → API gateway → service → PostgreSQL/Redis/queue/storage → phản hồi UI. Kiểm cả happy path và nhánh lỗi/negative quan trọng (validation, quyền, tenant isolation, trạng thái rỗng).
- Không liệt kê kiểu "test nút A", "test form B" tách rời; không chụp ảnh từng chức năng riêng lẻ. Ảnh phải thể hiện một trạng thái trong hành trình sử dụng.
- Mỗi AC phải ánh xạ tới ít nhất một flow hoặc ghi lý do chưa kiểm (`Not Run`/`Blocked`, không Pass).
- Flow chạm UI phải kiểm cả Desktop và Mobile khi tính năng có trên hai nền tảng; ghi rõ viewport và kết quả từng chế độ.

### 2.5 Hình ảnh nghiệm thu
- Lưu ảnh tại `08_testing/evidence/`, tên theo flow/trạng thái: `flow-01-template-registry.png`, `flow-03-studio-focus.png`...
- **Nhúng toàn bộ ảnh nghiệm thu trong TR** tại đúng mục flow, cú pháp `![Hình n — F-xx — trạng thái](evidence/<file>.png)` kèm chú thích `Hình n — F-xx — mô tả trạng thái`.
- Ảnh phải là **full viewport**, thấy rõ chrome/URL hoặc ngữ cảnh màn hình, đúng baseline/version hiện hành; không crop mất phần chứng minh, không dùng ảnh chụp chức năng rời rạc.
- Khi UI đổi, chụp lại và thay ảnh cũ trong TR; nếu giữ ảnh cũ để so sánh, ghi rõ version và không dùng làm nghiệm thu hiện hành.
- Cấm để ảnh chỉ nằm trong thư mục, link rời, ảnh ngoài repo, hoặc TR không có ảnh cho flow đã Pass. Evidence index phải khớp file thực tế và caption trong TR.

### 2.6 Checklist trước khi bàn giao TR
- [ ] Đúng một TR canonical trong `08_testing/`; không có file/report trùng.
- [ ] Version, ngày, baseline, môi trường, người chạy đã cập nhật; lịch sử version đầy đủ.
- [ ] Tài khoản test và dữ liệu test nằm ở đầu TR (mục `0` ngay sau metadata, trước §1 tóm tắt/verdict): có môi trường/URL, tenant, bảng tài khoản (email/username, mật khẩu hoặc nguồn cấp credential, role, permission chính, xác nhận đăng nhập), fixture/dữ liệu test + cách seed lại; bảng markdown hợp lệ (đúng số cột); không có JWT/refresh token/hash/mật khẩu DB (ngoại lệ Owner-directed QA local phải có cảnh báo repo public/chỉ local QA).
- [ ] Mọi AC có flow/kịch bản hoặc lý do `Not Run`/`Blocked`.
- [ ] Mỗi flow có bước, actual/expected, kết quả và nhánh lỗi liên quan.
- [ ] Toàn bộ ảnh nghiệm thu được nhúng trong TR, caption đúng, file tồn tại, đúng baseline.
- [ ] **Nếu thay đổi shared layout/module host/CSS toàn cục/theme hoặc bug liên quan hiển thị:** đã quét toàn bộ màn 10 module + core settings ở Desktop (`1440×1000`, `1366×768`), dải rail `768–1023px` (`840×700`), Mobile `390×844`, viewport thấp (`~840×560`); mọi nội dung vượt khung có vùng cuộn và wheel/touch tới được nội dung cuối (không bị cắt bởi `overflow-hidden`, không có vùng cuộn quá nhỏ/double scrollbar), đã ghi matrix kết quả + ảnh mới từ bundle cuối.
- [ ] Defect có severity/trạng thái/retest; không còn `Critical`/`High` mở.
- [ ] Có kiểm chứng bổ trợ và ghi rõ giới hạn chưa kiểm.
- [ ] Sign-off và kết luận khớp kết quả thực tế, không điền sẵn Pass.

## 3. Ràng Buộc Nghiệm Thu Chất Lượng
- **Không duyệt hoàn thành (Sign-off) nếu còn lỗi Critical hoặc High**:
  QA/QC Agent tuyệt đối không ký duyệt bàn giao nếu còn bất kỳ test case nào ở mức độ nghiêm trọng `Critical` hoặc `High` chưa vượt qua.

## 4. Baseline và bằng chứng

Theo [core_sdlc.md](core_sdlc.md), test dùng Pass/Fail/Blocked/Not Run; chưa chạy không Pass. Mỗi lần ghi commit hoặc working tree/files, môi trường/ngày/lệnh-steps/actual-expected; ảnh nghiệm thu nhúng trong TR (file gốc tại `08_testing/evidence/`), chỉ link log/artifact lớn. Build/static review không thay browser QA; report Reviewed vẫn có thể chứa Fail. Re-test baseline fix và regression liên quan trước Done; giữ lần Fail trong cùng TR canonical.

Theo [agent_collaboration.md](agent_collaboration.md), nhận handoff đủ input/output, matrix AC→TC→evidence, không chỉ đếm test. Docs-only kiểm nội dung/link/ID/nguồn/thứ tự; backend/browser N/A có lý do. Tự kiểm tra ghi Self-reviewed, không gọi review độc lập.
