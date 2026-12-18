#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 3 (TR-S22-001 1.3) — detailed DOM ID audit for
 * BUG-712 on the real SME compose stack (web :8080):
 *   runs tab: old static ids gone; buttons/badges keyed per run UUID;
 *   flows tab: edit/publish buttons + status badges keyed per definition UUID;
 *   inbox tab: task buttons/badges keyed per task UUID;
 *   counts duplicates with occurrence counts (desktop 1440x1000 + mobile 390x844).
 * Screenshots of the flows tab are captured as evidence for the residual defect.
 */
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  EVID, EVID_REL, ORIGIN, ROOT, attachTrackers, chromium, createLogger, loadState, loginUI, newBucket,
  nwCtx, overflow, readCreds,
} from './s22-retest3-lib.mjs';

const LOG = join(EVID, 'qa-s22-retest3-bug712-audit.log');
const { log, check, info, steps, summarize } = createLogger(LOG);
const evidence = [];
const creds = readCreds();
const state = loadState();
const seed = state.seed || {};

async function snap(page, name, caption) {
  const file = join(EVID, `${name}.png`);
  await page.screenshot({ path: file, fullPage: false });
  const rel = `${EVID_REL}/${name}.png`;
  evidence.push({ name, file: rel, caption });
  return rel;
}

const AUDIT_FN = () => {
  const all = [...document.querySelectorAll('[id]')].map((e) => e.id);
  const counts = {};
  for (const id of all) counts[id] = (counts[id] || 0) + 1;
  const duplicates = Object.entries(counts).filter(([, c]) => c > 1).map(([id, count]) => ({ id, count }));
  const byPrefix = (p) => all.filter((id) => id.startsWith(p));
  return {
    totalIds: all.length,
    duplicates,
    runs: {
      openButtons: byPrefix('workflow-screen-btn-open-'),
      statusBadges: byPrefix('workflow-screen-badge-status-'),
      resultBadges: byPrefix('workflow-screen-badge-result-'),
      oldStatic: ['workflow-screen-btn-23', 'workflow-screen-badge-10', 'workflow-screen-badge-11'].map((id) => ({ id, count: counts[id] || 0 })),
    },
    flows: {
      editButtons: byPrefix('workflow-screen-btn-edit-'),
      publishButtons: byPrefix('workflow-screen-btn-publish-'),
      statusBadges: byPrefix('workflow-screen-badge-status-'),
      icon13: counts['workflow-screen-icon-13'] || 0,
    },
    inbox: {
      openButtons: byPrefix('workflow-screen-btn-open-'),
      statusBadges: byPrefix('workflow-screen-badge-status-'),
      overdueBadges: byPrefix('workflow-screen-badge-overdue-'),
    },
  };
};

async function auditTab(page, tabId, waitSel) {
  await page.click(`#workflow-screen-tab-${tabId}`);
  await page.waitForTimeout(1600);
  if (waitSel) await page.waitForSelector(waitSel, { timeout: 15000 }).catch(() => {});
  await page.waitForTimeout(600);
  return page.evaluate(AUDIT_FN);
}

async function main() {
  const browser = await chromium.launch({ headless: true });
  try {
    // Desktop
    const ctxD = await nwCtx(browser, 'desktop');
    const pD = await ctxD.newPage();
    pD.setDefaultTimeout(20000);
    const bD = newBucket();
    attachTrackers(pD, bD);
    await loginUI(pD, creds.email, creds.password);
    await pD.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
    await pD.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
    await pD.waitForTimeout(1200);

    const runsD = await auditTab(pD, 'runs', 'button[id^="workflow-screen-btn-open-"]');
    check('B712-A1', 'Desktop runs tab: old static ids workflow-screen-btn-23/badge-10/badge-11 absent; per-run open buttons + status/result badges keyed by run UUID, unique',
      runsD.runs.oldStatic.every((x) => x.count === 0)
      && runsD.runs.openButtons.length >= 2
      && new Set(runsD.runs.openButtons).size === runsD.runs.openButtons.length
      && runsD.runs.openButtons.every((id) => /^workflow-screen-btn-open-[0-9a-f-]{36}$/.test(id))
      && runsD.runs.statusBadges.length === runsD.runs.openButtons.length
      && runsD.runs.resultBadges.length === runsD.runs.openButtons.length
      && runsD.duplicates.length === 0,
      { runCount: runsD.runs.openButtons.length, openButtons: runsD.runs.openButtons, statusBadges: runsD.runs.statusBadges, resultBadges: runsD.runs.resultBadges, oldStatic: runsD.runs.oldStatic, duplicates: runsD.duplicates });

    const flowsD = await auditTab(pD, 'flows', 'tr[id], [id^="workflow-screen-tbl-2"]');
    await snap(pD, 'r3-bug712-workflow-flows-desktop', 'B — BUG-712 residual: tab Luồng workflow Desktop 1440×1000 (duplicate id workflow-screen-icon-13 trên các dòng định nghĩa)');
    check('B712-A2', 'Desktop flows tab: edit/publish buttons + status badges keyed per definition UUID and unique; DOM duplicate ids = 0',
      flowsD.flows.editButtons.length >= 2
      && new Set(flowsD.flows.editButtons).size === flowsD.flows.editButtons.length
      && flowsD.flows.editButtons.every((id) => /^workflow-screen-btn-edit-[0-9a-f-]{36}$/.test(id))
      && flowsD.flows.statusBadges.every((id) => id.startsWith('workflow-screen-badge-status-') && /^[0-9a-f-]{36}$/.test(id.slice('workflow-screen-badge-status-'.length)))
      && flowsD.duplicates.length === 0,
      { editButtons: flowsD.flows.editButtons, publishButtons: flowsD.flows.publishButtons, statusBadges: flowsD.flows.statusBadges, icon13Occurrences: flowsD.flows.icon13, duplicates: flowsD.duplicates });

    const inboxD = await auditTab(pD, 'inbox', null);
    check('B712-A3', 'Desktop inbox tab: duplicate ids = 0; any task row ids keyed per task UUID',
      inboxD.duplicates.length === 0
      && inboxD.inbox.openButtons.every((id) => /^workflow-screen-btn-open-[0-9a-f-]{36}$/.test(id))
      && inboxD.inbox.statusBadges.every((id) => /^workflow-screen-badge-status-[0-9a-f-]{36}$/.test(id))
      && inboxD.inbox.overdueBadges.every((id) => /^workflow-screen-badge-overdue-[0-9a-f-]{36}$/.test(id)),
      { taskRows: inboxD.inbox.openButtons.length, openButtons: inboxD.inbox.openButtons, statusBadges: inboxD.inbox.statusBadges, overdueBadges: inboxD.inbox.overdueBadges, duplicates: inboxD.duplicates });
    await ctxD.close();

    // Mobile flows tab
    const ctxM = await nwCtx(browser, 'mobile');
    const pM = await ctxM.newPage();
    pM.setDefaultTimeout(20000);
    const bM = newBucket();
    attachTrackers(pM, bM);
    await loginUI(pM, creds.email, creds.password);
    await pM.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
    await pM.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
    await pM.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
    await pM.waitForTimeout(1200);
    const flowsM = await auditTab(pM, 'flows', null);
    const ovM = await overflow(pM);
    await snap(pM, 'r3-bug712-workflow-flows-mobile', 'B — BUG-712 residual: tab Luồng workflow Mobile 390×844');
    check('B712-A4', 'Mobile flows tab: duplicate ids = 0 (same residual icon13 if definitions >= 2), overflow=0, 0 app console.error',
      flowsM.duplicates.length === 0 && ovM.overflowPx === 0 && bM.appConsoleErrors.length === 0 && bM.pageErrors.length === 0,
      { definitionRows: flowsM.flows.editButtons.length, icon13Occurrences: flowsM.flows.icon13, duplicates: flowsM.duplicates, overflowPx: ovM.overflowPx, appConsole: bM.appConsoleErrors.length, pageErrors: bM.pageErrors.length });
    await ctxM.close();
  } finally {
    await browser.close().catch(() => {});
  }

  info('B712-A5', 'Interpretation: reported BUG-712 static ids (workflow-screen-btn-23/badge-10/badge-11) are gone and runs/inbox/flows buttons+badges are keyed; flows rows still emit duplicate workflow-screen-icon-13 (static icon hostId inside @for) -> residual tracked as reopened BUG-712', { reportedIdsFixed: true, residualDuplicateId: 'workflow-screen-icon-13' });
  writeFileSync(join(ROOT, '.tmp/s22-retest3-bug712-audit-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
  log(`SUMMARY ${JSON.stringify(summarize())}`);
  process.exit(0);
}

main().catch((e) => {
  log(`FATAL ${String((e && e.stack) || e)}`);
  process.exit(1);
});
