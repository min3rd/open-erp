#!/usr/bin/env node
/**
 * Sprint 13 scope delta — update the ONE canonical TR-S13-001 from 4.4 to 4.5.
 * Reads real results from .tmp/s13-scope-delta-browser-results.json and embeds
 * every new screenshot plus matched historical "before" images. No new TR file.
 */
import { readFileSync, writeFileSync, existsSync } from 'node:fs';

const TR = 'D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md';
const RES = 'D:/Projects/open-erp/.tmp/s13-scope-delta-browser-results.json';
const r = JSON.parse(readFileSync(RES, 'utf8'));
let tr = readFileSync(TR, 'utf8');
const pass = r.steps.filter((s) => s.result === 'Pass').length;
const fail = r.steps.filter((s) => s.result === 'Fail').length;
const nSteps = r.steps.length;
const byAc = {};
for (const s of r.steps) (byAc[s.ac] ||= []).push(s);
const md5main = '09fbaa1cc03b6f9648777bdbdb7cbbeb';
const md5css = 'f2cb46c53a157ca78c6661971441cf6a';
const img = (file, caption) => `![${caption}](evidence/scope-delta-2026-12-16/${file})\n\nHình — ${caption}\n`;
const before = (file, caption) => `![${caption}](evidence/rework2-2026-12-16/${file})\n\nHình — ${caption} (before, lịch sử TR 4.4, cùng viewport/route)\n`;
const cap = (s) => `${s.ac}/${s.flow}/step-${s.step}/${s.mode}/${s.caption.split('/')[4] || ''}/${s.caption.split('/')[5] || ''} — ${s.slug}`;
const listSteps = (ac) => (byAc[ac] || []).map((s) => img(s.screenshot, cap(s))).join('\n');

const beforeImages = {
  'AC-24': [
    before('FL-03-step-01-danh-sach-phieu-nhap-desktop.png', 'AC-24/FL-03/step-01/desktop/1440x1000/historical — danh sách nhập trước scope delta'),
    before('FL-03-step-01-danh-sach-phieu-nhap-mobile.png', 'AC-24/FL-03/step-01/mobile/390x844/historical — danh sách nhập trước scope delta'),
    before('FL-05-step-01-danh-sach-chuyen-kho-desktop.png', 'AC-24/FL-05/step-01/desktop/1440x1000/historical — chuyển kho trước scope delta'),
    before('FL-06-step-01-danh-sach-kiem-ke-desktop.png', 'AC-24/FL-06/step-01/desktop/1440x1000/historical — kiểm kê trước scope delta'),
  ],
  'AC-26': [
    before('FL-10-step-01-mo-audit-tab-approval-desktop.png', 'AC-26(a)/FL-10/step-01/desktop/1440x1000/historical — audit trước bỏ UUID'),
    before('FL-10-step-03-tab-lineage-desktop.png', 'AC-26(a)/FL-10/step-03/desktop/1440x1000/historical — lineage trước bỏ UUID'),
    before('FL-08-step-01-the-kho-du-lieu-that-desktop.png', 'AC-26(b)/FL-08/step-01/desktop/1440x1000/historical — ngày trước chuẩn hóa'),
    before('FL-04-step-05-nhap-so-luong-nhat-desktop.png', 'AC-26(a)/FL-04/step-05/desktop/1440x1000/historical — gợi ý trước bỏ UUID'),
  ],
  'AC-27': [
    before('FL-03-step-08-tao-backorder-desktop.png', 'AC-27/FL-03/step-08/desktop/1440x1000/historical — toast ở cuối bảng'),
    before('FL-05-step-04-dispatch-chuyen-kho-desktop.png', 'AC-27/FL-05/step-04/desktop/1440x1000/historical — toast đè footer'),
  ],
  'AC-28': [
    before('FL-04-step-05-nhap-so-luong-nhat-mobile.png', 'AC-28/FL-04/step-05/mobile/390x844/historical — nhập tay mã trước có picker'),
    before('FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png', 'AC-28/FL-03/step-03/desktop/1440x1000/historical — dòng SKU trước có picker'),
  ],
};
for (const [k, arr] of Object.entries(beforeImages)) {
  for (const f of arr) {
    const m = f.match(/evidence\/rework2-2026-12-16\/([^)]+)/);
    if (m && !existsSync('D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework2-2026-12-16/' + m[1])) {
      throw new Error('missing before image ' + m[1]);
    }
  }
}
for (const s of r.steps) {
  if (!existsSync('D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/scope-delta-2026-12-16/' + s.screenshot)) {
    throw new Error('missing after image ' + s.screenshot);
  }
}

const section = `## 10. Scope Delta AC-24..28 (bản 4.5, 2026-12-16)

> Phần này là **kết quả chạy thật mới nhất**, không kế thừa Pass của phần 1–9 (đó là lịch sử baseline rework 4.4). Mọi ảnh dưới là full-viewport chụp trên runtime đã redeploy, nhúng trực tiếp TR này; ảnh \`rework2-2026-12-16/\` là **before lịch sử** cùng viewport/route, không phải ảnh nghiệm thu hiện hành. Không tạo TR thứ hai.

### 10.1. Baseline, redeploy & lệnh đã chạy

| Hạng mục | Giá trị thật |
| :--- | :--- |
| Git | branch \`feat/sprint-13-plugin-inventory\`, HEAD \`453e9017\` + working tree scope delta (không commit/push) |
| Backend trước redeploy | PID \`14092\` (đã verify command line \`-Dquarkus.profile=dev -Dquarkus.http.port=8088 ... quarkus-run.jar\`); API \`receipts\` **không** có \`to_warehouse_name\` — \`.tmp/s13-scope-delta-api-before.json\` |
| Lệnh redeploy (PM decision 1) | \`Stop-Process -Id 14092\` (và instance tự respawn 19588) → \`mvn -f plugins/pom.xml -pl inventory install -DskipTests\` (EXIT 0, cập nhật lib jar chứa DTO mới) → \`mvn -q -f D:/Projects/open-erp/.tmp/s13-onprem-minimal/pom.xml -DskipTests package\` (lần đầu FileSystemException do jar lock, retry EXIT 0) → start detached cùng QA env (profile dev, port 8088, JWT key path tuyệt đối, \`OPENERP_PLUGIN_RUNTIME_MODE=inprocess\`, bundle manifest) |
| Backend sau redeploy | **PID thật 13328**; \`/q/health\`=200; login 200; \`to_warehouse_name="Kho Hồ Chí Minh"\` có thật trong \`GET /receipts\`; stdout/stderr \`.tmp/s13-scope-delta-backend-restart{,.err}.log\` (có 2 dòng warning config master-key/aes-key, không ảnh hưởng luồng đã chạy) |
| Served bundle md5 | \`plugins-runtime/inventory/main.js\` = \`${md5main}\`, \`styles.css\` = \`${md5css}\` — đều **khớp source** \`plugins/inventory/src/main/resources/META-INF/resources/\` |
| Infra | Postgres/Redis containers \`openerp-postgres-primary\`/\`openerp-redis\` không restart/reset; web \`:4200\` 200, CDP \`:9223\` nguyên vẹn |
| Backend test | \`mvn -f plugins/pom.xml -pl inventory test\` → **26 test / 0 fail / 0 error**, BUILD SUCCESS (\`.tmp/s13-scope-delta-backend-test.log\`). Dev báo 27; QA đếm được 26 theo 4 class — ghi số thật |
| Static/i18n | \`node scripts/qa/inventory-rework2-static-check.mjs\` → **358/358 key** vi/en web = backend, 0 emoji, 0 \`.spec.ts\`, 0 native control, 0 fetch, 0 inline template (\`.tmp/s13-scope-delta-static-check.log\`) |
| API/IAM/static | \`node scripts/qa/inventory-scope-delta-api.mjs\` → **18 Pass / 0 Fail / 3 Blocked** (\`.tmp/s13-scope-delta-api-results.json\`) |
| Browser | \`node scripts/qa/inventory-scope-delta-browser.mjs flows\` → **${nSteps} bước / ${pass} Pass / ${fail} Fail**, Desktop \`1440×1000\` + Mobile emulation \`390×844\` (+1 lượt \`lang=en\` cho AC-26(b)); log \`.tmp/s13-scope-delta-browser.log\`, results \`.tmp/s13-scope-delta-browser-results.json\` |
| Selector | Bộ stable ID **DES-UI 0.6 §14.7 / PM canonical (00_READING_GUIDE §9)**; alias CONF chỉ lịch sử. Ngoại lệ PM decision 2: \`app-sharp-select\` native \`<select>\` chọn option bằng \`value=<mã kho>\` trên \`#inventory-<prefix>-warehouse-picker\` |

### 10.2. Truy vết AC → flow → TC → kết quả

| AC | Flow / script | TC kiểm chứng | Kết quả | Evidence |
| :--- | :--- | :--- | :--- | :--- |
| AC-24 | SD-01 (\`AC24\`), API | deep-link 4 màn, band/dòng \`code - name\`, 0 UUID, đổi kho → URL → F5/Back/Forward, mọi trang đúng kho, picker pageThrough, transfer from/to khác nhau | **Pass** | 10 ảnh SD-01 (5 desktop + 5 mobile), API \`ac24.*\`, backend test |
| AC-25 | API/IAM | 16 permission có thật; fixture user + role query; seed Staff fixture (4 bảng user); Staff login/JWT 0 perm + API 403 | **Blocked** (thiếu role nghiệp vụ trong IAM) | \`.tmp/s13-scope-delta-api-results.json\` (\`ac25.*\`), \`.tmp/s13-scope-delta-api.log\` |
| AC-26(a) | SD-02 (\`AC26\`) | 7 vị trí UUID → code/tên/số; suggestion có skuCode/skuName/lotNo; audit actor tên | **Pass** | 6 ảnh (\`band-khong-uuid\`, \`goi-y-issue\` desktop/mobile + en) |
| AC-26(b) | SD-02 (\`AC26\`) | mọi ô ngày = \`dd/MM/yyyy HH:mm\`, vi + en, 0 ISO | **Pass** | 3 ảnh \`ngay-ddMMyyyy\` (desktop, mobile, en) |
| AC-26(c) | SD-02 (\`AC26\`) | \`?step=\` đổi qua Next, F5/Back/Forward, \`aria-current=step\`, 1 nhóm action/bước, ID cũ giữ | **Pass** | 3 ảnh \`stepper-url-f5\` |
| AC-26(d) | SD-02 (\`AC26\`) | 0 emoji/raw key/Modal/ID trùng; sticky/filter/sort/columns/context-menu; drawer-footer sạch | **Pass** | 3 ảnh \`chuuan-ui-giu-nguyen\` |
| AC-27 | SD-03 (\`AC27\`) | stack góc trên phải/inline drawer, không đè footer; ID+i18n; TTL đo thật; 0 \`bg-*\`/\`border-t\` trong footer | **Pass** (riêng toast \`warning\` live: **Not Run**) | 8 ảnh SD-03; TTL 6048/6016 ms |
| AC-28 | SD-04 (\`AC28\`) | gõ mã/tên, debounce đo, option code+tên+UoM+tracking, Arrow/Enter/Esc, mã lạ reject, hitbox >=40px, 0 REST/SQL string | **Pass** | 8 ảnh SD-04; static API check |

Tổng AC mới: **AC-24 Pass · AC-25 Blocked · AC-26(a/b/c/d) Pass · AC-27 Pass · AC-28 Pass**. Không AC nào được Pass khi thiếu evidence.

### 10.3. AC-24 — Ngữ cảnh kho (Pass)

**Expected:** band/dòng drawer hiện \`<mã> - <tên>\` không UUID; \`?warehouse=<code>\` sống F5/Back/Forward; mọi dòng mọi trang thuộc kho; picker pageThrough; chuyển kho nguồn≠đích. **Actual:** đúng như expected trên runtime đã redeploy; chọn \`KHO-HCM\`/\`KHO-HN\` bằng \`value=<code>\` trên \`#inventory-receipt-warehouse-picker\` (native select exception); API lọc \`receipts\` 242 dòng/3 trang cho KHO-HCM, 0 dòng kho khác; \`KHO-HN\` có 0 receipt → danh sách rỗng đúng, không âm thầm hiện hết.

**Before (TR 4.4, lịch sử):**

${beforeImages['AC-24'].join('\n')}

**After (bản 4.5):**

${listSteps('AC-24')}

### 10.4. AC-25 — Vai trò nghiệp vụ thật (Blocked)

**Expected:** 4 vai Thủ kho/Checker/Kế toán/Quản trị kho có user + permission thật, ảnh chụp đúng vai; nếu thiếu role thì seed có tài liệu, không fake. **Actual:** 16 permission \`inventory:*\` có thật trong manifest + DB; chỉ role \`Tenant Administrator\`/\`Tenant Owner\` có 16 perm, mọi role còn lại 0; 2 user QA hiện có đều \`TENANT_ADMIN\` (checker là fixture clone). QA seed **chỉ fixture user** \`qa-s13-staff@example.com\` (role Staff, 0 perm inventory) → login 200 + API 403 thật. Không có role nghiệp vụ để chụp luồng Thủ kho/Checker/Kế toán mà không vi phạm write scope (cần sửa \`roles\`/\`role_permissions\`, chỉ Core/IAM được quyết). Không dùng token admin đóng vai nghiệp vụ trong ảnh.

**Verdict: Blocked**, owner **Core/IAM (qua PM)**. Không đánh Fail vì đây là dependency môi trường, cũng không đánh Pass vì thiếu evidence 4 vai. SoD maker≠checker vẫn có bằng chứng backend test + TR 4.4 FL-06/07. Không có riêng ảnh cho AC (không có vai thật để chụp) — đây là giới hạn trung thực, không phải thiếu sót cố ý.

### 10.5. AC-26 — Định dạng, stepper & chuẩn UI (Pass)

**Expected/Actual (a):** 7 vị trí UUID → mã/tên/số; suggestion issue step-2 hiện \`SP-003 - Sản phẩm theo lô & hạn dùng - LOT-NEAR\`; audit actor là tên. **Lưu ý:** \`#id\` option chứa UUID là hợp lệ theo DES §14.1 (chỉ text bị cấm); \`unlockApproverName\` null → ô trống có nhãn i18n, dependency Core/IAM, không Fail.
**(b):** mọi ô date khớp regex, chạy thêm \`lang=en\` → cùng pattern \`dd/MM/yyyy HH:mm\`.
**(c):** Next → \`step=2\`, F5 giữ, Back (về entry trước F5, không có \`step\` = bước 1), Forward khôi phục \`step=2\` + \`aria-current=step\`; mỗi bước 1 nhóm action, ID nút cũ giữ.
**(d):** 0 emoji/raw key/duplicate ID, overflow=0, \`[drawer-footer]\` chỉ \`flex items-center gap-2\`, sticky/filter/sort/columns/context-menu nguyên vẹn.

**Before (TR 4.4, lịch sử):**

${beforeImages['AC-26'].join('\n')}

**After (bản 4.5):**

${listSteps('AC-26(a)')}
${listSteps('AC-26(b)')}
${listSteps('AC-26(c)')}
${listSteps('AC-26(d)')}

### 10.6. AC-27 — Toast (Pass)

**Expected/Actual:** error toast Desktop \`x=1048,y=8\` (khớp PM), Mobile \`x=8,y=48\`; \`overlapsPagination=false\`; \`role="alert"\`; nội dung đã dịch \`Kho này không nằm trong phạm vi được cấp\`; auto-hide đo thật **6048 ms** (desktop) / **6016 ms** (mobile), config 6000 ms; \`[drawer-footer]\` không \`bg-*\`/\`border-t\`/\`p-*\`. Biến thể \`warning\` có ID/key i18n trong 4 file nhưng **không kích hoạt live** trong đợt này → \`Not Run\` riêng ca warning (không tạo nghiệp vụ trùng kho); success có evidence TR 4.4 FL-03/05.

**Before (TR 4.4, lịch sử):**

${beforeImages['AC-27'].join('\n')}

**After (bản 4.5):**

${listSteps('AC-27')}

### 10.7. AC-28 — SKU picker (Pass)

**Expected/Actual:** gõ \`SP-0\` → option \`SP-003 - Sản phẩm theo lô & hạn dùng - CAI - Theo lô & hạn sử dụng\`; debounce đo **356 ms** (ngưỡng 250 ms + render); ArrowDown đổi highlight (index 1), Enter chọn \`SP-004\` và đóng listbox, Escape đóng listbox; mã lạ \`ZZ-KHONG-TON-TAI-999\` bị reject → input xoá + toast i18n, 0 raw key; hitbox mobile \`327×40\` (desktop \`128×26\` là high-density, N/A); static 0 REST liên plugin/0 SQL string/0 \`size=100\`/0 H2. Escape trên input đồng thời đóng drawer (handler chung) — QA mở lại drawer cho ca âm tính, ghi rõ không phải lỗi chặn luồng.

**Before (TR 4.4, lịch sử):**

${beforeImages['AC-28'].join('\n')}

**After (bản 4.5):**

${listSteps('AC-28')}

### 10.8. Kiểm chứng bổ trợ, bug, rủi ro & dependency

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Global console.error | **0** trên ${nSteps}/${nSteps} bước (tổng \`consoleErrorsAtStep=0\`); không tính dòng Chrome 400/403 của assert âm tính vì đợt này không phát sinh |
| Global overflow | \`scrollWidth - innerWidth = 0\` trên mọi bước, cả desktop lẫn mobile |
| Global stable ID / i18n | 0 ID trùng, 0 raw key, 0 emoji trên mọi bước; parity vi/en 358/358; key mới (\`inventory.format.datetime\`, \`inventory.notification.warning\`, \`inventory.warehouse.*\`, \`inventory.step.*\`, \`inventory.sku.picker.placeholder\`) có trong cả 4 file |
| Build / test | UI build EXIT 0 (Developer, artifact được QA kiểm md5 served=source); backend 26/0/0 PG/Redis thật; 0 H2, 0 \`.spec.ts\` |
| Bug scope delta | \`BUG-379\` High (AC-24) QA verified, chờ PM; \`BUG-380\` High (AC-26a/b/d) QA verified; \`TASK-667\` High (AC-26c) QA verified; \`BUG-381\` Medium (AC-27) QA verified; \`BUG-382\` High (AC-28) QA verified; \`TASK-668\` Medium (AC-25) **Blocked**; \`TASK-669\` High (QA retest) hoàn thành, verdict nêu trên; \`TASK-670\` Medium (guide v1.1) ngoài write scope QA |
| Item Critical/High còn mở | **Có**: \`TASK-669\` (High) chưa PM đóng; \`BUG-379/380/382\` High + \`TASK-667\` High ở trạng thái "QA verified, chờ PM". Thêm \`TASK-666\` High **Blocked**/environment (ngoài P0, giữ nguyên). → **KHÔNG sign-off/đóng sprint** |
| Dependency | (1) \`TASK-666\` xác nhận môi trường plugin ACTIVE; (2) \`BUG-377\` Medium/C1 font nút Core 16px; (3) Core/IAM: role nghiệp vụ cho AC-25 + \`unlockApproverName\` (user-directory); (4) PM decision 2 native-select exception; (5) build-generated assets trong \`META-INF/resources/\` và \`public/i18n-inventory/\` là runtime artifact được PM xác nhận, giữ nguyên |
| Giới hạn trung thực | Dòng bảng \`STOCKTAKE_GAIN\` thiếu cột \`warehouse_code\` (có \`from_warehouse_code\`, API lọc đúng; drawer line vẫn \`code - name\`) — backlog cột bảng; toast warning live Not Run; \`unlockApproverName\` ô trống có nhãn; không có role nghiệp vụ thật nên AC-25 Blocked; restart backend có 2 warning config master-key/aes-key nhưng mọi luồng đã chạy Pass |

**Verdict bản 4.5: \`Pass\` cho AC-24, AC-26(a/b/c/d), AC-27, AC-28; \`Blocked\` cho AC-25; \`Not Run\` riêng ca toast warning live. QA xác nhận kết quả thật, KHÔNG ký thay PM/khách hàng. Còn item Critical/High mở → không sign-off, không đóng Sprint.**

`;

const anchor = '## 10. Lịch sử phiên bản';
if (!tr.includes(anchor)) throw new Error('history anchor not found');
tr = tr.replace(anchor, section + '## 11. Lịch sử phiên bản');

const oldHeader = '| Trạng thái / phiên bản / cập nhật | **Pass — QA xác nhận 13 luồng / 0 Fail sau re-seed + harness ổn định size (PM/khách hàng chưa ký)** / **4.4** / 2026-12-16 (+07) |';
const newHeader = '| Trạng thái / phiên bản / cập nhật | **Scope delta: Pass AC-24/26/27/28 · Blocked AC-25 (IAM) — còn High mở, KHÔNG sign-off** / **4.5** / 2026-12-16 (+07) |';
if (!tr.includes(oldHeader)) throw new Error('status header anchor not found');
tr = tr.replace(oldHeader, newHeader);

const oldBaseline = '| Baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `f5bbe582` + working tree **rework 4** (CSS viewport fix, không commit/push). Backend `:8088` `/q/health` 200, login 200, web `:4200` 200; `main.js` served md5 `511eafbc01de971dc982fe2141950b77` = source, `styles.css` served md5 `503db0f7cc539ce4bb6e19de8e26f825` = source. QA DB `openerp_qa_s13` (PostgreSQL thật), Redis thật. |';
const newBaseline = '| Baseline | **Bản 4.5 (hiện hành):** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push); backend redeploy PID **13328**, `/q/health` 200, login 200, served `main.js` md5 `' + md5main + '`, `styles.css` md5 `' + md5css + '` = source; QA DB `openerp_qa_s13` (PostgreSQL thật) + Redis thật, web `:4200`/CDP `:9223` untouched. Baseline lịch sử 4.4: HEAD `f5bbe582` + rework 4, md5 `511eafbc…`/`503db0f7…` — xem §10.1 để đối chiếu. |';
if (!tr.includes(oldBaseline)) throw new Error('baseline anchor not found');
tr = tr.replace(oldBaseline, newBaseline);

tr = tr.replace('cập nhật tại chỗ 4.0 → 4.1 → 4.2 → 4.3 → **4.4**, giữ nguyên lịch sử',
  'cập nhật tại chỗ 4.0 → 4.1 → 4.2 → 4.3 → 4.4 → **4.5** (scope delta), giữ nguyên lịch sử');

tr = tr.replace('## 1. Tóm tắt và verdict\n',
  '## 1. Tóm tắt và verdict\n\n> **Cập nhật bản 4.5 (xem §10):** scope delta AC-24..AC-28 chạy trên backend đã redeploy — `AC-24 Pass · AC-25 Blocked (thiếu role IAM) · AC-26(a/b/c/d) Pass · AC-27 Pass · AC-28 Pass`; 41/41 bước browser Pass, backend 26/0/0, API/IAM 18 Pass/0 Fail/3 Blocked. Còn item High mở → **không sign-off**. Phần 1–9 dưới đây là baseline rework 4.4, giữ nguyên làm lịch sử.\n');

const histRow = '| **4.5** | **2026-12-16 18:06 (+07)** | **`sdlc-qa`** | **HEAD `453e9017` + working tree scope delta; backend redeploy PID 13328 (sau khi stop 14092), health/login 200, `main.js` md5 `09fbaa1c…`, `styles.css` `f2cb46c5…` = served/source; PG/Redis/web/CDP untouched** | **Chạy thật scope delta AC-24..AC-28: redeploy backend để enrichment landing; backend 26/0/0; static/i18n 358/358; API/IAM 18 Pass/0 Fail/3 Blocked (seed fixture Staff, API 403 thật); Dual-Mode 41 bước/41 Pass/0 Fail, nhúng 41 ảnh after + 12 ảnh before cùng viewport/route trong §10. Giữ nguyên 1.0..4.4.** | **Pass AC-24/26/27/28 · Blocked AC-25 · Not Run warning-live; KHÔNG sign-off (còn High mở)** |\n';
tr = tr.replace('> Giữ nguyên ID `TR-S13-001` qua mọi lần chạy;', histRow + '\n> Giữ nguyên ID `TR-S13-001` qua mọi lần chạy;');

writeFileSync(TR, tr);
console.log(`TR updated to 4.5: section images=${r.steps.length}, before=${Object.values(beforeImages).reduce((a, x) => a + x.length, 0)}, totalLines=${tr.split('\n').length}`);
