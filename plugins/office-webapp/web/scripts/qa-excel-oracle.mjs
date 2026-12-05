/**
 * Cross-checks the OfficeWebApp formula engine against Microsoft Excel desktop
 * (COM automation). Excel is the independent oracle: every formula is evaluated
 * in a real workbook and in the app engine, then compared with numeric
 * tolerance. Requires Microsoft Excel installed on Windows.
 *
 *   node scripts/qa-excel-oracle.mjs
 *
 * Evidence: docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-desktop-oracle.json
 */
import { execFileSync, spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const root = path.resolve(import.meta.dirname, '..', '..', '..', '..');
const scriptsDir = path.resolve(import.meta.dirname);
const tmpDir = path.join(scriptsDir, '..', '.tmp');
const formulasPath = path.join(scriptsDir, 'excel-oracle-formulas.json');
const resultsPath = path.join(tmpDir, 'excel-oracle-results.json');
const compareBundle = path.join(tmpDir, 'compare-excel-oracle.mjs');
const evidencePath = path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-desktop-oracle.json');
const esbuild = path.join(root, 'src/frontend/web/node_modules/esbuild/bin/esbuild');

fs.mkdirSync(tmpDir, { recursive: true });
if (!fs.existsSync(esbuild)) {
  console.error('Missing esbuild. Run npm install in src/frontend/web first.');
  process.exit(1);
}

execFileSync('powershell', [
  '-NoProfile', '-ExecutionPolicy', 'Bypass',
  '-File', path.join(scriptsDir, 'excel-oracle.ps1'),
  '-InputPath', formulasPath,
  '-OutputPath', resultsPath,
], { stdio: 'inherit' });

const build = spawnSync(process.execPath, [
  esbuild,
  path.join(scriptsDir, 'compare-excel-oracle.mts'),
  '--bundle', '--platform=node', '--format=esm',
  `--outfile=${compareBundle}`,
], { stdio: 'inherit' });
if (build.status !== 0) process.exit(build.status ?? 1);

const compare = spawnSync(process.execPath, [compareBundle], {
  env: { ...process.env, ORACLE_FORMULAS: formulasPath, ORACLE_RESULTS: resultsPath },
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
  oracle: 'Microsoft Excel 16.0 desktop (COM automation)',
  method: 'Each formula evaluated in Excel and in the OfficeWebApp formula engine; numeric tolerance 1e-9 relative, errors/text/booleans exact.',
  formulas: formulas.length,
  evaluated: report.total - report.skipped,
  skippedUnsupportedByExcel: report.skipped,
  skippedFormulas: report.skippedFormulas,
  mismatches: report.mismatches,
  details: report.details,
  formulaList: formulas,
};
fs.mkdirSync(path.dirname(evidencePath), { recursive: true });
fs.writeFileSync(evidencePath, JSON.stringify(evidence, null, 2));
console.log(JSON.stringify({
  formulas: evidence.formulas,
  evaluated: evidence.evaluated,
  skipped: evidence.skippedUnsupportedByExcel,
  mismatches: evidence.mismatches,
}, null, 2));
process.exit(evidence.mismatches > 0 ? 1 : 0);
