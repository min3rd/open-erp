/**
 * Cross-checks dynamic-array / spill behaviour against Microsoft Excel desktop.
 * Every formula is entered with Formula2 in a real workbook; the spilled matrix
 * is compared cell-by-cell with the OfficeWebApp engine matrix.
 *
 *   node scripts/qa-excel-array-oracle.mjs
 */
import { execFileSync, spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const root = path.resolve(import.meta.dirname, '..', '..', '..', '..');
const scriptsDir = path.resolve(import.meta.dirname);
const tmpDir = path.join(scriptsDir, '..', '.tmp');
const formulasPath = path.join(scriptsDir, 'excel-array-formulas.json');
const resultsPath = path.join(tmpDir, 'excel-array-results.json');
const compareBundle = path.join(tmpDir, 'compare-excel-array.mjs');
const evidencePath = path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-desktop-array-oracle.json');
const esbuild = path.join(root, 'src/frontend/web/node_modules/esbuild/bin/esbuild');

fs.mkdirSync(tmpDir, { recursive: true });
if (!fs.existsSync(esbuild)) {
  console.error('Missing esbuild. Run npm install in src/frontend/web first.');
  process.exit(1);
}

execFileSync('powershell', [
  '-NoProfile', '-ExecutionPolicy', 'Bypass',
  '-File', path.join(scriptsDir, 'excel-array-oracle.ps1'),
  '-InputPath', formulasPath,
  '-OutputPath', resultsPath,
], { stdio: 'inherit' });

const build = spawnSync(process.execPath, [
  esbuild,
  path.join(scriptsDir, 'compare-excel-array.mts'),
  '--bundle', '--platform=node', '--format=esm',
  `--outfile=${compareBundle}`,
], { stdio: 'inherit' });
if (build.status !== 0) process.exit(build.status ?? 1);

const compare = spawnSync(process.execPath, [compareBundle], {
  env: { ...process.env, ARRAY_FORMULAS: formulasPath, ARRAY_RESULTS: resultsPath },
  encoding: 'utf8',
});
if (compare.status !== 0) {
  console.error(compare.stderr || compare.stdout);
  process.exit(compare.status ?? 1);
}

const report = JSON.parse(compare.stdout);
const formulas = JSON.parse(fs.readFileSync(formulasPath, 'utf8'));
const evidence = {
  generatedAt: new Date().toISOString(),
  oracle: 'Microsoft Excel 16.0 desktop (COM automation, Formula2 spill matrices)',
  method: 'Each array formula entered with Formula2; the spilled A1:J10 matrix is compared cell-by-cell with the app engine matrix (numeric tolerance 1e-6, errors/text/booleans exact).',
  formulas: formulas.length,
  mismatches: report.mismatches,
  details: report.details,
  formulaList: formulas,
};
fs.mkdirSync(path.dirname(evidencePath), { recursive: true });
fs.writeFileSync(evidencePath, JSON.stringify(evidence, null, 2));
console.log(JSON.stringify({ formulas: evidence.formulas, mismatches: evidence.mismatches }, null, 2));
process.exit(evidence.mismatches > 0 ? 1 : 0);
