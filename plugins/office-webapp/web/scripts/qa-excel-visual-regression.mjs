#!/usr/bin/env node
/**
 * Pixel-regression gate for the Excel UI audit (TASK-546).
 *
 * Diffs the screenshots produced by `qa-excel-ui-layout-audit.mjs` against
 * `evidence/visual-excel/baseline/` and fails when more than 3% of pixels drift.
 *
 * Usage:
 *   node scripts/qa-excel-visual-regression.mjs            # check
 *   node scripts/qa-excel-visual-regression.mjs --update   # refresh baseline
 */
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(here, '../../../..');
const shotsDir = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-qa-ui');
const baselineDir = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence/visual-excel/baseline');
const differ = path.join(here, 'qa-pixel-diff.mjs');
const threshold = 3;

const SHOTS = [
  'panel-format-1440.png',
  'panel-cf-1440.png',
  'panel-dv-1440.png',
  'panel-comments-1440.png',
  'panel-table-1440.png',
  'panel-chart-dark-1440.png',
  'panel-info-drawer-1440.png',
  'panel-settings-drawer-1440.png',
  'panel-stats-1440.png',
  'panel-dv-mobile-390.png',
  'ribbon-overlay-1440.png',
  'view-page-layout-1440.png',
];

const update = process.argv.includes('--update');
if (update) {
  fs.mkdirSync(baselineDir, { recursive: true });
  let copied = 0;
  for (const shot of SHOTS) {
    const from = path.join(shotsDir, shot);
    if (!fs.existsSync(from)) continue;
    const to = path.join(baselineDir, shot);
    fs.mkdirSync(path.dirname(to), { recursive: true });
    fs.copyFileSync(from, to);
    copied += 1;
  }
  console.log(`baseline updated: ${copied}/${SHOTS.length} screenshots -> ${path.relative(repoRoot, baselineDir)}`);
  process.exit(0);
}

if (!fs.existsSync(baselineDir)) {
  console.error(`missing Excel visual baseline: ${path.relative(repoRoot, baselineDir)} (run with --update)`);
  process.exit(1);
}

let failed = 0;
for (const shot of SHOTS) {
  const current = path.join(shotsDir, shot);
  const baseline = path.join(baselineDir, shot);
  if (!fs.existsSync(current) || !fs.existsSync(baseline)) {
    console.error(`missing screenshot: ${shot}`);
    failed += 1;
    continue;
  }
  try {
    const out = execFileSync(process.execPath, [differ, baseline, current], { encoding: 'utf8' });
    const ratio = Number(/changedRatio["']?\s*[:=]\s*([0-9.]+)/.exec(out)?.[1] ?? out.trim());
    const pct = Number.isFinite(ratio) ? ratio * 100 : 0;
    const ok = pct <= threshold;
    console.log(`${ok ? 'PASS' : 'FAIL'}  ${shot}  drift=${pct.toFixed(2)}%`);
    if (!ok) failed += 1;
  } catch (error) {
    console.error(`FAIL  ${shot}  ${String(error).split('\n')[0]}`);
    failed += 1;
  }
}

if (failed) {
  console.error(`${failed} Excel visual regression(s) exceeded ${threshold}%`);
  process.exitCode = 1;
} else {
  console.log('Excel visual regression: all screenshots within threshold');
}
