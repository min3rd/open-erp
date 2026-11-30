#!/usr/bin/env node
/**
 * Pixel-regression check for the Word visual audit (TASK-537).
 *
 * The measurement gate in `qa-word-visual-audit.mjs` compares rule keys against
 * `evidence/visual/baseline.json`. This script covers the other half: a small,
 * stable set of screenshots is diffed against `evidence/visual/baseline/` and
 * fails when more than 3% of pixels drift by more than 16/255.
 *
 * Usage:
 *   node scripts/qa-word-visual-regression.mjs            # check
 *   node scripts/qa-word-visual-regression.mjs --update   # refresh baseline
 */
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(here, '../../../..');
const evidence = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence/visual');
const baselineDir = path.join(evidence, 'baseline');
const differ = path.join(here, 'qa-pixel-diff.mjs');
const threshold = 3;

const SHOTS = [
  'shell/word-home-1440.png',
  'shell/tabstrip-1440.png',
  'shell/statusbar-1440.png',
  'ribbon/home-classic-1440.png',
  'ribbon/home-single-1440.png',
  'ribbon/insert-classic-1440.png',
  'panels/notes-1440.png',
  'panels/stylesPane-1440.png',
  'dialogs/context-paragraph-1440.png',
  'editor/page-1440.png',
  'mobile/word-home-390.png',
  'dark/word-home-1440.png',
];

const update = process.argv.includes('--update');
if (update) {
  fs.mkdirSync(baselineDir, { recursive: true });
  let copied = 0;
  for (const shot of SHOTS) {
    const from = path.join(evidence, shot);
    if (!fs.existsSync(from)) {
      console.error(`missing current screenshot: ${shot}`);
      process.exitCode = 2;
      continue;
    }
    const to = path.join(baselineDir, shot);
    fs.mkdirSync(path.dirname(to), { recursive: true });
    fs.copyFileSync(from, to);
    copied++;
  }
  console.log(`baseline updated: ${copied}/${SHOTS.length} screenshots -> ${path.relative(repoRoot, baselineDir)}`);
  process.exit();
}

if (!fs.existsSync(baselineDir)) {
  console.error(`no baseline: run with --update after a green visual audit (${path.relative(repoRoot, baselineDir)})`);
  process.exit(2);
}

let failed = 0;
for (const shot of SHOTS) {
  const base = path.join(baselineDir, shot);
  const current = path.join(evidence, shot);
  if (!fs.existsSync(base)) {
    console.log(`SKIP ${shot} (not in baseline)`);
    continue;
  }
  if (!fs.existsSync(current)) {
    console.log(`FAIL ${shot} (current screenshot missing)`);
    failed++;
    continue;
  }
  const raw = execFileSync(process.execPath, [differ, base, current], { encoding: 'utf8' });
  const diff = JSON.parse(raw);
  const sameSize = diff.a.size[0] === diff.b.size[0] && diff.a.size[1] === diff.b.size[1];
  const drifted = diff.pixelsOver16 > threshold;
  if (!sameSize || drifted) {
    failed++;
    console.log(
      `FAIL ${shot} size ${diff.a.size.join('x')} -> ${diff.b.size.join('x')} ` +
        `pixelsOver16=${diff.pixelsOver16}% meanAbsDiff=${diff.meanAbsDiff}`,
    );
  } else {
    console.log(`PASS ${shot} pixelsOver16=${diff.pixelsOver16}% meanAbsDiff=${diff.meanAbsDiff}`);
  }
}

console.log(`\n${SHOTS.length - failed}/${SHOTS.length} baseline screenshots within ${threshold}%`);
if (failed) process.exitCode = 1;
