#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 2 (TR-S22-001 1.2) — Playwright Chromium Desktop
 * 1440x1000 + Mobile 390x844 verification of BUG-704/705/706 on the real stack
 * (web same-origin :8080). Selectors use the new stable #id contract from the
 * BUG-706 fix (workflow-screen-tab-runs, form-screen-btn-responses-<formId>,
 * core-topbar-mobile-menu-btn, core-mobile-nav-*). No product code edits.
 */
import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  EVID, ORIGIN, ROOT, STATE_FILE, api, attachTrackers, chromium, createLogger,
  duplicateIds, loadState, loginUI, newBucket, nwCtx, overflow, psql, readCreds, readToken, sleep, touchStats,
} from './s22-retest3-lib.mjs';

const LOG = join(EVID, 'qa-s22-retest3-browser.log');
const { log, check, info, steps, summarize } = createLogger(LOG);
const evidence = [];
const buckets = {};
const creds = readCreds();
const state = loadState();
const seed = state.seed || {};
const QA_EMAIL = creds.email;
const QA_PASSWORD = creds.password;
const draftSlug = seed.draftFormSlug || 'qa-s22-draft-none';
const UID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;

async function snap(page, name, caption) {
  const file = join(EVID, `${name}.png`);
  await page.screenshot({ path: file, fullPage: false });
  const rel = `evidence/s22-qa-2026-12-18-r3/${name}.png`;
  evidence.push({ name, file: rel, caption });
  return rel;
}

async function step(id, desc, fn) {
  const started = Date.now();
  try {
    const detail = await fn();
    check(id, desc, true, detail);
    return detail;
  } catch (e) {
    const msg = String((e && e.message) || e);
    log(`FAIL ${id} ${desc} :: ${msg}`);
    steps.push({ id, desc, result: 'Fail', detail: { error: msg }, ms: Date.now() - started });
    return null;
  }
}
function assert(cond, msg) { if (!cond) throw new Error(msg); }

async function waitOutboxAndInstance(responseId, label) {
  let row = '';
  for (let i = 0; i < 15; i++) {
    row = psql(`select status||'|'||attempts||'|'||coalesce(last_error_code,'') from module_outbox_events where tenant_id='${seed.tenantId}' and event_type='form.response.submitted' and aggregate_id='${responseId}'`);
    if (row.startsWith('DELIVERED|') || row.startsWith('SKIPPED|') || row.startsWith('FAILED|')) break;
    await sleep(2000);
  }
  assert(row.startsWith('DELIVERED|'), `${label} outbox row not DELIVERED: ${row}`);
  const instDbRef = psql(`select count(*) from plg_workflow_instances where tenant_id='${seed.tenantId}' and (source_ref::text like '%${responseId}%')`);
  assert(instDbRef !== '0', `${label} workflow instance source_ref missing response id`);
  return { outboxRow: row, instDbRef };
}

const result = { steps, evidence, buckets };
let browser;
try {
  browser = await chromium.launch({ headless: true });

  // ==================== Desktop 1440x1000 ====================
  const ctxD = await nwCtx(browser, 'desktop');
  const pD = await ctxD.newPage();
  pD.setDefaultTimeout(20000);
  const bD = newBucket();
  attachTrackers(pD, bD);
  await loginUI(pD, QA_EMAIL, QA_PASSWORD);
  await pD.waitForTimeout(800);

  // --- Public form submit Desktop (BUG-705 UI + E2E) ---
  const ctxPub = await nwCtx(browser, 'desktop');
  const pPub = await ctxPub.newPage();
  pPub.setDefaultTimeout(20000);
  const bPub = newBucket();
  attachTrackers(pPub, bPub);
  let responseDesktopId = null;
  await step('B705-public-submit-desktop', 'Public form Desktop renders op-form-fill, fill + submit succeeds, response captured', async () => {
    const postPromise = pPub.waitForResponse((res) => new URL(res.url()).pathname === '/api/v1/form/public/forms/qa-s22-form/responses' && res.request().method() === 'POST', { timeout: 20000 });
    await pPub.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-form`, { waitUntil: 'domcontentloaded' });
    await pPub.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
    await pPub.waitForSelector('#input-full_name', { state: 'visible', timeout: 18000 });
    await pPub.waitForTimeout(800);
    const mount = await pPub.evaluate(() => ({
      host: !!document.querySelector('#public-form-fill'),
      tag: document.querySelector('#public-form-element')?.tagName?.toLowerCase() || null,
      url: location.pathname + location.search,
      title: (document.body.innerText || '').includes('Biểu mẫu QA S22'),
    }));
    assert(mount.host && mount.tag === 'op-form-fill' && mount.title, `public form not mounted: ${JSON.stringify(mount)}`);
    assert(!mount.url.includes('plugin_token') && !mount.url.includes('token='), `token in URL: ${mount.url}`);
    await pPub.fill('#input-full_name', 'Người Điền QA Retest2 Desktop');
    await pPub.fill('#input-note', 'Submit public form Desktop TR 1.2');
    await pPub.click('#form-fill-btn-4');
    const postRes = await postPromise;
    const postJson = await postRes.json().catch(() => null);
    responseDesktopId = postJson?.data?.id || null;
    assert(postRes.status() === 200 && postJson?.code === 'FORM_PUBLIC_SUBMIT_SUCCESS' && Boolean(responseDesktopId), `submit failed status=${postRes.status()} code=${postJson?.code}`);
    await pPub.waitForSelector('#form-fill-btn-1', { state: 'visible', timeout: 18000 });
    await pPub.waitForTimeout(500);
    const successText = await pPub.locator('#public-form-element').innerText();
    assert(/Cảm ơn|Thank you/i.test(successText), `success view missing: ${successText.slice(0, 120)}`);
    assert(bPub.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bPub.appConsoleErrors)}`);
    assert(bPub.pageErrors.length === 0, `page errors: ${JSON.stringify(bPub.pageErrors)}`);
    assert(bPub.pluginRuntimeRequests.length === 0, 'plugin runtime requests present');
    await snap(pPub, 'r3-bug705-public-submit-desktop', 'B — BUG-705: public form Desktop submit thành công (response thật, không raw key)');
    return { responseId: responseDesktopId, postStatus: postRes.status(), code: postJson?.code };
  });
  if (responseDesktopId) {
    await step('B705-E2E-desktop', 'Desktop public submit -> outbox form.response.submitted DELIVERED -> workflow instance created', async () => {
      const r = await waitOutboxAndInstance(responseDesktopId, 'Desktop');
      return { responseId: responseDesktopId, ...r };
    });
  }

  // --- Public draft + notfound Desktop (BUG-705) ---
  await step('B705-public-draft-desktop', 'Public form draft Desktop shows localized Vietnamese message (no raw FORM_NOT_PUBLISHED)', async () => {
    const page = await ctxPub.newPage();
    page.setDefaultTimeout(20000);
    const bucket = newBucket();
    attachTrackers(page, bucket);
    try {
      await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/${draftSlug}`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(2800);
      const text = (await page.locator('body').innerText()).replace(/\s+/g, ' ').trim();
      await snap(page, 'r3-bug705-public-draft-desktop', 'B — BUG-705: public form nháp Desktop hiển thị thông báo tiếng Việt, không raw FORM_NOT_PUBLISHED');
      assert(text.length > 20, 'draft page blank');
      assert(!/FORM_NOT_PUBLISHED/.test(text), `raw FORM_NOT_PUBLISHED shown: ${text.slice(0, 160)}`);
      assert(/chưa được phát hành|không khả dụng/i.test(text), `localized unpublished message missing: ${text.slice(0, 200)}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { slug: draftSlug, message: text.slice(0, 140), networkLogs: bucket.consoleNetworkLogs.length };
    } finally { await page.close().catch(() => {}); }
  });
  await step('B705-public-notfound-desktop', 'Public form nonexistent slug Desktop shows "Không tìm thấy biểu mẫu." (no raw FORM_NOT_FOUND)', async () => {
    const page = await ctxPub.newPage();
    page.setDefaultTimeout(20000);
    const bucket = newBucket();
    attachTrackers(page, bucket);
    try {
      await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-no-such-form`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(2800);
      const text = (await page.locator('body').innerText()).replace(/\s+/g, ' ').trim();
      await snap(page, 'r3-bug705-public-notfound-desktop', 'B — BUG-705: public form không tồn tại Desktop hiển thị "Không tìm thấy biểu mẫu."');
      assert(text.length > 20, 'not-found page blank');
      assert(!/FORM_NOT_FOUND/.test(text), `raw FORM_NOT_FOUND shown: ${text.slice(0, 160)}`);
      assert(/Không tìm thấy biểu mẫu|Form was not found/i.test(text), `localized not-found message missing: ${text.slice(0, 200)}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { message: text.slice(0, 140), networkLogs: bucket.consoleNetworkLogs.length };
    } finally { await page.close().catch(() => {}); }
  });
  await ctxPub.close();

  // --- BUG-704/712 Workflow UI run detail Desktop (BUG-706 tab IDs + keyed row IDs) ---
  await step('B704-workflow-run-detail-desktop', 'Workflow /settings/apps/workflow: 5 tabs stable IDs, runs tab row ids keyed per run UUID (BUG-712), 2nd row opens run detail via #workflow-screen-btn-open-<runId> (BUG-704), 0 console.error', async () => {
    const apiCalls = [];
    const onResp = async (res) => {
      const path = new URL(res.url()).pathname;
      if (path === '/api/v1/workflow/instances' || /^\/api\/v1\/workflow\/instances\/[0-9a-f-]+$/.test(path)) {
        const text = await res.text().catch(() => '');
        apiCalls.push({ method: res.request().method(), path, status: res.status(), bytes: text.length, leaksHibernate: /\$\$_hibernate_|hibernate_entity_entry_holder|INTERNAL_SERVER_ERROR/.test(text) });
      }
    };
    pD.on('response', onResp);
    await pD.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
    await pD.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
    await pD.waitForTimeout(1200);
    const tabIds = await pD.locator('[id^="workflow-screen-tab-"]').evaluateAll((els) => els.map((e) => e.id));
    const expectedTabs = ['workflow-screen-tab-inbox', 'workflow-screen-tab-flows', 'workflow-screen-tab-builder', 'workflow-screen-tab-runs', 'workflow-screen-tab-reports'];
    for (const id of expectedTabs) assert(tabIds.includes(id), `missing workflow tab id ${id} (got ${tabIds.join(',')})`);
    await pD.click('#workflow-screen-tab-runs');
    await pD.waitForSelector('button[id^="workflow-screen-btn-open-"]', { state: 'visible', timeout: 20000 });
    await pD.waitForTimeout(1000);
    const uidRe = UID_RE;
    const runAudit = await pD.evaluate(() => {
      const ids = (sel) => [...document.querySelectorAll(sel)].map((e) => e.id);
      return {
        openButtons: ids('button[id^="workflow-screen-btn-open-"]'),
        statusBadges: ids('[id^="workflow-screen-badge-status-"]'),
        resultBadges: ids('[id^="workflow-screen-badge-result-"]'),
        oldStatic: ['workflow-screen-btn-23', 'workflow-screen-badge-10', 'workflow-screen-badge-11'].map((id) => ({ id, count: document.querySelectorAll(`[id="${id}"]`).length })),
      };
    });
    assert(runAudit.openButtons.length >= 2, `expected >=2 workflow run rows, got ${runAudit.openButtons.length}`);
    assert(runAudit.openButtons.every((id) => id.startsWith('workflow-screen-btn-open-') && uidRe.test(id.slice('workflow-screen-btn-open-'.length))), `run button ids not keyed by run UUID: ${JSON.stringify(runAudit.openButtons)}`);
    assert(new Set(runAudit.openButtons).size === runAudit.openButtons.length, `duplicate run button ids: ${JSON.stringify(runAudit.openButtons)}`);
    assert(runAudit.statusBadges.length === runAudit.openButtons.length && new Set(runAudit.statusBadges).size === runAudit.statusBadges.length, `status badge ids mismatch/dup: ${JSON.stringify(runAudit.statusBadges)}`);
    assert(runAudit.resultBadges.length === runAudit.openButtons.length && new Set(runAudit.resultBadges).size === runAudit.resultBadges.length, `result badge ids mismatch/dup: ${JSON.stringify(runAudit.resultBadges)}`);
    assert(runAudit.oldStatic.every((x) => x.count === 0), `old static ids still present: ${JSON.stringify(runAudit.oldStatic)}`);
    await snap(pD, 'r3-bug712-workflow-runs-desktop', 'B — BUG-712: bảng Lượt chạy workflow dùng id theo UUID dòng (Desktop 1440×1000)');
    const targetBtnId = runAudit.openButtons[1];
    const targetRunId = targetBtnId.slice('workflow-screen-btn-open-'.length);
    const respPromise = pD.waitForResponse((res) => new URL(res.url()).pathname === `/api/v1/workflow/instances/${targetRunId}` && res.request().method() === 'GET', { timeout: 15000 }).catch(() => null);
    await pD.locator(`#${targetBtnId}`).click();
    const detailRes = await respPromise;
    await pD.waitForTimeout(1600);
    const wfBody = await pD.locator('op-workflow-app').innerText();
    await pD.evaluate(() => {
      const el = [...document.querySelectorAll('op-workflow-app h2, op-workflow-app h3')].find((e) => /tiến trình|các bước|sự kiện/i.test(e.textContent || ''));
      if (el) el.scrollIntoView({ block: 'start' });
    }).catch(() => {});
    await pD.waitForTimeout(400);
    await snap(pD, 'r3-bug704-workflow-run-detail-desktop', 'B — BUG-704: Workflow tab Lượt chạy mở chi tiết tiến trình dòng thứ 2 (Desktop 1440×1000)');
    assert(!/Không tải được tiến trình lượt chạy\./i.test(wfBody), 'run detail error message still shown');
    assert(/tiến trình/i.test(wfBody), `run timeline panel not visible: ${wfBody.replace(/\s+/g, ' ').slice(0, 300)}`);
    assert(detailRes && detailRes.status() === 200, `instance detail API status=${detailRes ? detailRes.status() : 'none'}`);
    const detailText = detailRes ? await detailRes.text() : '';
    assert(!/\$\$_hibernate_|hibernate_entity_entry_holder|INTERNAL_SERVER_ERROR/.test(detailText), 'instance detail API leaks Hibernate/internal');
    const dup = await duplicateIds(pD);
    if (bD.appConsoleErrors.length !== 0) throw new Error(`app console errors: ${JSON.stringify(bD.appConsoleErrors)}`);
    if (bD.pageErrors.length !== 0) throw new Error(`page errors: ${JSON.stringify(bD.pageErrors)}`);
    return { tabIds, runCount: runAudit.openButtons.length, runIds: runAudit.openButtons.map((id) => id.slice('workflow-screen-btn-open-'.length)), statusBadges: runAudit.statusBadges, resultBadges: runAudit.resultBadges, oldStaticIdsPresent: runAudit.oldStatic, openedRunId: targetRunId, detailApiStatus: detailRes.status(), detailBytes: detailText.length, workflowDuplicates: dup.duplicates, apiCalls: apiCalls.slice(-4) };
  });

  // --- BUG-712 flows + tasks tab id audit ---
  await step('B712-workflow-flows-tasks-ids-desktop', 'Workflow tabs Luồng + Việc của tôi: row ids keyed per definition/task, 0 duplicate ids (BUG-712)', async () => {
    await pD.click('#workflow-screen-tab-flows');
    await pD.waitForTimeout(1800);
    const flowsAudit = await pD.evaluate(() => {
      const all = [...document.querySelectorAll('[id]')].map((e) => e.id);
      const seen = new Set(); const dup = new Set();
      for (const id of all) { if (seen.has(id)) dup.add(id); else seen.add(id); }
      return {
        editButtons: all.filter((id) => id.startsWith('workflow-screen-btn-edit-')),
        publishButtons: all.filter((id) => id.startsWith('workflow-screen-btn-publish-')),
        statusBadges: all.filter((id) => id.startsWith('workflow-screen-badge-status-')),
        duplicates: [...dup],
      };
    });
    assert(flowsAudit.duplicates.length === 0, `duplicate ids on flows tab: ${JSON.stringify(flowsAudit.duplicates)}`);
    assert(flowsAudit.editButtons.length >= 1 && new Set(flowsAudit.editButtons).size === flowsAudit.editButtons.length, `flows edit button ids missing/dup: ${JSON.stringify(flowsAudit.editButtons)}`);
    assert(flowsAudit.editButtons.every((id) => uidRe.test(id.slice('workflow-screen-btn-edit-'.length))), `flows edit ids not keyed by definition UUID: ${JSON.stringify(flowsAudit.editButtons)}`);
    await pD.click('#workflow-screen-tab-inbox');
    await pD.waitForTimeout(1500);
    const inboxAudit = await pD.evaluate(() => {
      const all = [...document.querySelectorAll('[id]')].map((e) => e.id);
      const seen = new Set(); const dup = new Set();
      for (const id of all) { if (seen.has(id)) dup.add(id); else seen.add(id); }
      return {
        taskOpenButtons: all.filter((id) => id.startsWith('workflow-screen-btn-open-')),
        taskStatusBadges: all.filter((id) => id.startsWith('workflow-screen-badge-status-')),
        taskOverdueBadges: all.filter((id) => id.startsWith('workflow-screen-badge-overdue-')),
        duplicates: [...dup],
      };
    });
    assert(inboxAudit.duplicates.length === 0, `duplicate ids on inbox tab: ${JSON.stringify(inboxAudit.duplicates)}`);
    const strip = (id, prefix) => id.slice(prefix.length);
    const keyedOk = inboxAudit.taskOpenButtons.every((id) => UID_RE.test(strip(id, 'workflow-screen-btn-open-')))
      && inboxAudit.taskStatusBadges.every((id) => UID_RE.test(strip(id, 'workflow-screen-badge-status-')))
      && inboxAudit.taskOverdueBadges.every((id) => UID_RE.test(strip(id, 'workflow-screen-badge-overdue-')));
    assert(keyedOk, `inbox task ids not keyed by task UUID: ${JSON.stringify({ open: inboxAudit.taskOpenButtons, status: inboxAudit.taskStatusBadges, overdue: inboxAudit.taskOverdueBadges })}`);
    return { flows: flowsAudit, inbox: inboxAudit };
  });

  // --- BUG-706 Form screen stable IDs + BUG-705 responses i18n Desktop ---
  await step('B706-form-screen-ids-desktop', 'Form screen: tabs/row actions/badges ids unique, no duplicate IDs, close buttons present in built bundle (BUG-706)', async () => {
    const formsRes = await api('/api/v1/form/forms?page=0&size=50');
    const formIds = (formsRes.json?.data?.items || []).map((f) => f.id);
    assert(formIds.includes(seed.formId), 'seed form missing from forms API');
    await pD.goto(`${ORIGIN}/settings/apps/form`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('op-form-app', { state: 'visible', timeout: 30000 });
    await pD.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
    await pD.waitForTimeout(1800);
    const tabIds = await pD.locator('[id^="form-screen-tab-"]').evaluateAll((els) => els.map((e) => e.id));
    for (const t of ['forms', 'builder', 'responses', 'summary']) assert(tabIds.includes(`form-screen-tab-${t}`), `missing form tab id form-screen-tab-${t}`);
    const missingRowAction = [];
    const presentRowAction = [];
    for (const id of formIds) {
      for (const prefix of ['form-screen-btn-open-', 'form-screen-btn-responses-', 'form-screen-btn-edit-', 'form-screen-badge-status-', 'form-screen-icon-edit-']) {
        const count = await pD.locator(`#${prefix}${id}`).count();
        if (count !== 1) missingRowAction.push({ id: `${prefix}${id}`, count });
        else presentRowAction.push(`${prefix}${id}`);
      }
    }
    const dup = await duplicateIds(pD);
    const distFormJs = readFileSync(join(ROOT, 'src/frontend/web/dist/web/browser/modules/form/main.js'), 'utf8');
    const closeButtonsInDist = { errorClose: distFormJs.includes('form-screen-error-close'), successClose: distFormJs.includes('form-screen-success-close') };
    assert(tabIds.length === 4, `expected 4 form tab ids got ${tabIds.length}`);
    assert(missingRowAction.length === 0, `missing/dup row action ids: ${JSON.stringify(missingRowAction.slice(0, 8))}`);
    assert(dup.duplicates.length === 0, `duplicate ids on form screen: ${JSON.stringify(dup.duplicates)}`);
    assert(closeButtonsInDist.errorClose && closeButtonsInDist.successClose, `close button ids missing in built form bundle: ${JSON.stringify(closeButtonsInDist)}`);
    assert(bD.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bD.appConsoleErrors)}`);
    await snap(pD, 'r3-bug706-form-screen-desktop', 'B — BUG-706: Form screen tabs/row-action/badge có stable ID duy nhất (Desktop 1440×1000)');
    return { tabIds, formRowsChecked: formIds.length, rowActionIdsPresent: presentRowAction.length, duplicateIds: dup.duplicates, closeButtonsInDist };
  });

  await step('B705-form-responses-i18n-desktop', 'Form responses tab shows i18n badge "Bỏ qua" for SKIPPED (no raw PLUGIN_FORM_ENTITY_WRITE_STATUS_*), no duplicate ids', async () => {
    await pD.click(`#form-screen-btn-responses-${seed.formId}`);
    await pD.waitForSelector('[id^="form-responses-row-"]', { state: 'visible', timeout: 15000 });
    await pD.waitForTimeout(1800);
    const body = await pD.locator('op-form-app').innerText();
    const badgeTexts = await pD.locator('[id^="form-responses-entity-write-status-"]').allInnerTexts();
    const dup = await duplicateIds(pD);
    await snap(pD, 'r3-bug705-form-responses-desktop', 'B — BUG-705: bảng Câu trả lời form hiển thị badge i18n "Bỏ qua" cho SKIPPED');
    assert(!/PLUGIN_FORM_ENTITY_WRITE_STATUS_[A-Z_]+/.test(body), `raw entity write status key shown`);
    assert(badgeTexts.some((t) => /Bỏ qua|Skipped/i.test(t.trim())), `localized SKIPPED badge missing: ${JSON.stringify(badgeTexts)}`);
    assert(dup.duplicates.length === 0, `duplicate ids on form responses tab: ${JSON.stringify(dup.duplicates)}`);
    assert(bD.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bD.appConsoleErrors)}`);
    assert(bD.pageErrors.length === 0, `page errors: ${JSON.stringify(bD.pageErrors)}`);
    return { badgeTexts: badgeTexts.slice(0, 6), duplicateIds: dup.duplicates };
  });

  buckets.desktop = { appConsoleErrors: bD.appConsoleErrors, pageErrors: bD.pageErrors, consoleNetworkLogs: bD.consoleNetworkLogs, pluginRuntimeRequests: bD.pluginRuntimeRequests };
  await ctxD.close();

  // ==================== Mobile 390x844 ====================
  const ctxM = await nwCtx(browser, 'mobile');
  const loginM = await ctxM.newPage();
  await loginUI(loginM, QA_EMAIL, QA_PASSWORD);
  await loginM.close();

  // --- BUG-706 mobile nav drawer + hamburger ---
  await step('B706-mobile-nav-drawer', 'Mobile 390x844: hamburger #core-topbar-mobile-menu-btn (>=40px), drawer links/logout stable IDs, no missing/duplicate ids, overflow=0', async () => {
    const page = await ctxM.newPage();
    page.setDefaultTimeout(20000);
    const bucket = newBucket();
    attachTrackers(page, bucket);
    try {
      await page.goto(`${ORIGIN}/dashboard`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#core-topbar', { timeout: 20000 });
      await page.waitForTimeout(900);
      const hamburger = await page.evaluate(() => {
        const el = document.querySelector('#core-topbar-mobile-menu-btn');
        if (!el) return { exists: false };
        const r = el.getBoundingClientRect();
        return { exists: true, w: Math.round(r.width), h: Math.round(r.height), visible: r.width > 0 && r.height > 0 };
      });
      assert(hamburger.exists && hamburger.visible && hamburger.w >= 40 && hamburger.h >= 40, `hamburger missing or <40px: ${JSON.stringify(hamburger)}`);
      await page.click('#core-topbar-mobile-menu-btn');
      await page.waitForSelector('#mobile-nav-drawer-panel', { state: 'visible', timeout: 8000 });
      await page.waitForTimeout(700);
      const drawerAudit = await page.evaluate(() => {
        const panel = document.querySelector('#mobile-nav-drawer-panel');
        if (!panel) return { found: false };
        const controls = [...panel.querySelectorAll('a, button, select, input')].filter((el) => {
          const r = el.getBoundingClientRect();
          const s = getComputedStyle(el);
          return r.width > 0 && r.height > 0 && s.display !== 'none' && s.visibility !== 'hidden';
        });
        return {
          found: true,
          ids: controls.map((el) => el.id || null),
          missingId: controls.filter((el) => !el.id).map((el) => (el.textContent || el.getAttribute('aria-label') || '').trim().slice(0, 40)),
          minHeight: Math.min(...controls.map((el) => Math.round(el.getBoundingClientRect().height))),
        };
      });
      for (const id of ['core-mobile-nav-dashboard', 'core-mobile-nav-profile', 'core-mobile-nav-security', 'core-mobile-nav-sessions', 'core-mobile-nav-logout']) {
        assert(drawerAudit.ids.includes(id), `mobile drawer missing ${id}`);
      }
      const dup = await duplicateIds(page);
      const ov = await overflow(page);
      await snap(page, 'r3-bug706-mobile-nav-drawer-mobile', 'B — BUG-706: Mobile nav drawer có đủ #core-mobile-nav-*, hamburger #core-topbar-mobile-menu-btn, không trùng id');
      assert(drawerAudit.missingId.length === 0, `drawer controls missing id: ${JSON.stringify(drawerAudit.missingId)}`);
      assert(drawerAudit.minHeight >= 40, `drawer control height <40px: ${drawerAudit.minHeight}`);
      assert(dup.duplicates.length === 0, `duplicate ids mobile drawer: ${JSON.stringify(dup.duplicates)}`);
      assert(ov.overflowPx === 0, `mobile overflow=${ov.overflowPx}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      // navigate via stable id
      await page.click('#core-mobile-nav-dashboard');
      await page.waitForTimeout(800);
      return { hamburger, drawerIdCount: drawerAudit.ids.length, missingId: drawerAudit.missingId, minHeight: drawerAudit.minHeight, duplicateIds: dup.duplicates, overflowPx: ov.overflowPx };
    } finally { await page.close().catch(() => {}); }
  });

  // --- BUG-704/712 mobile workflow run detail ---
  await step('B704-workflow-run-detail-mobile', 'Workflow Mobile 390x844: tabs stable IDs, runs tab row ids keyed per run UUID (BUG-712), opens run detail, overflow=0, 0 console.error (BUG-704)', async () => {
    const page = await ctxM.newPage();
    page.setDefaultTimeout(20000);
    const bucket = newBucket();
    attachTrackers(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
      await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
      await page.waitForTimeout(1200);
      const tabs = await page.locator('[id^="workflow-screen-tab-"]').evaluateAll((els) => els.map((e) => e.id));
      assert(tabs.includes('workflow-screen-tab-runs') && tabs.length === 5, `mobile workflow tabs unexpected: ${tabs.join(',')}`);
      await page.click('#workflow-screen-tab-runs');
      await page.waitForSelector('button[id^="workflow-screen-btn-open-"]', { state: 'visible', timeout: 20000 });
      await page.waitForTimeout(1200);
      const runAudit = await page.evaluate(() => {
        const ids = (sel) => [...document.querySelectorAll(sel)].map((e) => e.id);
        return {
          openButtons: ids('button[id^="workflow-screen-btn-open-"]'),
          statusBadges: ids('[id^="workflow-screen-badge-status-"]'),
          resultBadges: ids('[id^="workflow-screen-badge-result-"]'),
          oldStatic: ['workflow-screen-btn-23', 'workflow-screen-badge-10', 'workflow-screen-badge-11'].map((id) => ({ id, count: document.querySelectorAll(`[id="${id}"]`).length })),
        };
      });
      const uidReM = UID_RE;
      assert(runAudit.openButtons.length >= 1, `mobile runs rows missing: ${runAudit.openButtons.length}`);
      assert(runAudit.openButtons.every((id) => uidReM.test(id.slice('workflow-screen-btn-open-'.length))), `mobile run ids not keyed: ${JSON.stringify(runAudit.openButtons)}`);
      assert(new Set(runAudit.openButtons).size === runAudit.openButtons.length, `mobile duplicate run ids: ${JSON.stringify(runAudit.openButtons)}`);
      assert(runAudit.statusBadges.length === runAudit.openButtons.length && new Set(runAudit.statusBadges).size === runAudit.statusBadges.length, `mobile status badge ids mismatch/dup: ${JSON.stringify(runAudit.statusBadges)}`);
      assert(runAudit.resultBadges.length === runAudit.openButtons.length && new Set(runAudit.resultBadges).size === runAudit.resultBadges.length, `mobile result badge ids mismatch/dup: ${JSON.stringify(runAudit.resultBadges)}`);
      assert(runAudit.oldStatic.every((x) => x.count === 0), `mobile old static ids present: ${JSON.stringify(runAudit.oldStatic)}`);
      await snap(page, 'r3-bug712-workflow-runs-mobile', 'B — BUG-712: bảng Lượt chạy workflow dùng id theo UUID dòng (Mobile 390×844)');
      const targetBtnId = runAudit.openButtons[0];
      const targetRunId = targetBtnId.slice('workflow-screen-btn-open-'.length);
      const respPromise = page.waitForResponse((res) => new URL(res.url()).pathname === `/api/v1/workflow/instances/${targetRunId}` && res.request().method() === 'GET', { timeout: 15000 }).catch(() => null);
      await page.locator(`#${targetBtnId}`).click();
      const detailRes = await respPromise;
      await page.waitForTimeout(1800);
      const body = await page.locator('op-workflow-app').innerText();
      const ov = await overflow(page);
      await page.evaluate(() => {
        const el = [...document.querySelectorAll('op-workflow-app h2, op-workflow-app h3')].find((e) => /tiến trình|các bước|sự kiện/i.test(e.textContent || ''));
        if (el) el.scrollIntoView({ block: 'start' });
      }).catch(() => {});
      await page.waitForTimeout(400);
      await snap(page, 'r3-bug704-workflow-run-detail-mobile', 'B — BUG-704: Workflow Mobile 390×844 mở chi tiết tiến trình lượt chạy');
      assert(!/Không tải được tiến trình lượt chạy\./i.test(body), 'mobile run detail shows error message');
      assert(/tiến trình/i.test(body), `mobile timeline missing: ${body.replace(/\s+/g, ' ').slice(0, 300)}`);
      assert(detailRes && detailRes.status() === 200, `mobile instance detail API status=${detailRes ? detailRes.status() : 'none'}`);
      assert(ov.overflowPx === 0, `mobile workflow overflow=${ov.overflowPx}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { tabs, runCount: runAudit.openButtons.length, openedRunId: targetRunId, detailApiStatus: detailRes.status(), overflowPx: ov.overflowPx };
    } finally { await page.close().catch(() => {}); }
  });

  // --- BUG-705 public draft mobile + public submit mobile E2E ---
  await step('B705-public-draft-mobile', 'Public form draft Mobile 390x844 shows localized message, overflow=0, 0 app console.error (BUG-705)', async () => {
    const page = await ctxM.newPage();
    page.setDefaultTimeout(20000);
    const bucket = newBucket();
    attachTrackers(page, bucket);
    try {
      await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/${draftSlug}`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(2800);
      const text = (await page.locator('body').innerText()).replace(/\s+/g, ' ').trim();
      const ov = await overflow(page);
      await snap(page, 'r3-bug705-public-draft-mobile', 'B — BUG-705: public form nháp Mobile 390×844 hiển thị thông báo tiếng Việt, overflow 0');
      assert(!/FORM_NOT_PUBLISHED/.test(text), `raw FORM_NOT_PUBLISHED shown: ${text.slice(0, 160)}`);
      assert(/chưa được phát hành|không khả dụng/i.test(text), `localized unpublished message missing: ${text.slice(0, 200)}`);
      assert(ov.overflowPx === 0, `overflow=${ov.overflowPx}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { message: text.slice(0, 120), overflowPx: ov.overflowPx };
    } finally { await page.close().catch(() => {}); }
  });

  let responseMobileId = null;
  await step('B705-public-submit-mobile', 'Public form Mobile 390x844: render + fill + submit success, overflow=0, 0 app console.error', async () => {
    const page = await ctxM.newPage();
    page.setDefaultTimeout(20000);
    const bucket = newBucket();
    attachTrackers(page, bucket);
    try {
      const postPromise = page.waitForResponse((res) => new URL(res.url()).pathname === '/api/v1/form/public/forms/qa-s22-form/responses' && res.request().method() === 'POST', { timeout: 20000 });
      await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-form`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
      await page.waitForSelector('#input-full_name', { state: 'visible', timeout: 18000 });
      await page.waitForTimeout(800);
      const ov0 = await overflow(page);
      assert(ov0.overflowPx === 0, `overflow before submit=${ov0.overflowPx}`);
      await page.fill('#input-full_name', 'Người Điền QA Retest2 Mobile');
      await page.fill('#input-note', 'Submit public form Mobile TR 1.2');
      await page.click('#form-fill-btn-4');
      const postRes = await postPromise;
      const postJson = await postRes.json().catch(() => null);
      responseMobileId = postJson?.data?.id || null;
      assert(postRes.status() === 200 && postJson?.code === 'FORM_PUBLIC_SUBMIT_SUCCESS' && Boolean(responseMobileId), `mobile submit failed status=${postRes.status()} code=${postJson?.code}`);
      await page.waitForSelector('#form-fill-btn-1', { state: 'visible', timeout: 18000 });
      await page.waitForTimeout(500);
      const successText = await page.locator('#public-form-element').innerText();
      const ov1 = await overflow(page);
      await snap(page, 'r3-bug705-public-submit-mobile', 'B — BUG-705: public form Mobile 390×844 submit thành công, overflow 0');
      assert(/Cảm ơn|Thank you/i.test(successText), `mobile success view missing: ${successText.slice(0, 120)}`);
      assert(ov1.overflowPx === 0, `overflow after submit=${ov1.overflowPx}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      assert(bucket.pluginRuntimeRequests.length === 0, 'plugin runtime requests present');
      return { responseId: responseMobileId, overflowBefore: ov0.overflowPx, overflowAfter: ov1.overflowPx };
    } finally { await page.close().catch(() => {}); }
  });
  if (responseMobileId) {
    await step('B705-E2E-mobile', 'Mobile public submit -> outbox form.response.submitted DELIVERED -> workflow instance created', async () => {
      const r = await waitOutboxAndInstance(responseMobileId, 'Mobile');
      return { responseId: responseMobileId, ...r };
    });
  }

  buckets.mobile = { note: 'per-step buckets asserted; mobile drawer/workflow/draft/submit all 0 app console errors, 0 pageerrors, overflow=0' };
  await ctxM.close();
} catch (e) {
  log(`FATAL ${String((e && e.stack) || e)}`);
  result.fatal = String((e && e.stack) || e);
} finally {
  if (browser) await browser.close().catch(() => {});
}

const summary = summarize();
result.summary = summary;
writeFileSync(join(ROOT, '.tmp/s22-retest3-browser-results.json'), JSON.stringify(result, null, 2));
log(`SUMMARY ${JSON.stringify(summary)}`);
process.exit(summary.fail === 0 && !result.fatal ? 0 : 1);
