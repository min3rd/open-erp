import fs from 'node:fs';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const scriptDir = path.dirname(fileURLToPath(import.meta.url));
const webDir = path.resolve(scriptDir, '..');
const repoRoot = path.resolve(webDir, '..', '..', '..');
const isStandalone = fs.existsSync(path.join(webDir, 'node_modules', 'esbuild', 'bin', 'esbuild'));
const samplesDir = isStandalone
  ? path.join(webDir, 'samples')
  : path.join(webDir, 'samples');
const tmpDir = path.join(webDir, '.tmp');
fs.mkdirSync(tmpDir, { recursive: true });

const esbuild = isStandalone
  ? path.join(webDir, 'node_modules', 'esbuild', 'bin', 'esbuild')
  : path.join(repoRoot, 'src', 'frontend', 'web', 'node_modules', 'esbuild', 'bin', 'esbuild');

const entryFile = path.join(tmpDir, 'part-coverage-runner.mts');
const bundleFile = path.join(tmpDir, 'part-coverage-runner.mjs');

const officePrefix = isStandalone ? '../src/app/core/office' : '../src/app/core/office';
const binaryPrefix = isStandalone ? '../src/app/core/binary' : '../src/app/core/binary';

fs.writeFileSync(entryFile, `
import fs from 'node:fs';
import path from 'node:path';
import { readZip } from '${binaryPrefix}/zip.ts';
import { parseDocx } from '${officePrefix}/docx.ts';
import { saveDocx } from '${officePrefix}/docx-save.ts';
import { parseXlsx } from '${officePrefix}/xlsx.ts';
import { saveXlsx } from '${officePrefix}/xlsx-save.ts';
import { parsePptx } from '${officePrefix}/pptx.ts';
import { savePptx } from '${officePrefix}/pptx-save.ts';

const samplesDir = ${JSON.stringify(samplesDir)};
const fixtures = [
  { file: 'sample.docx', kind: 'docx' },
  { file: 'sample-header-footer.docx', kind: 'docx' },
  { file: 'sample-merged-cells.docx', kind: 'docx' },
  { file: 'sample-real-proposal.docx', kind: 'docx' },
  { file: 'sample-image-real.docx', kind: 'docx' },
  { file: 'sample-shape-real.docx', kind: 'docx' },
  { file: 'qa-formats-rich.docx', kind: 'docx' },
  { file: 'sample.xlsx', kind: 'xlsx' },
  { file: 'sample-cf-dv.xlsx', kind: 'xlsx' },
  { file: 'sample.pptx', kind: 'pptx' },
  { file: 'sample-smartart.pptx', kind: 'pptx' },
];

async function run() {
  const results = [];
  let failed = 0;
  for (const fx of fixtures) {
    const full = path.join(samplesDir, fx.file);
    if (!fs.existsSync(full)) continue;
    const raw = fs.readFileSync(full);
    const ab = raw.buffer.slice(raw.byteOffset, raw.byteOffset + raw.byteLength);
    const beforeZip = await readZip(ab);
    const beforeParts = [...beforeZip.entries.keys()].sort();
    let savedBytes;
    if (fx.kind === 'docx') {
      const doc = await parseDocx(ab);
      savedBytes = await saveDocx(doc, ab);
    } else if (fx.kind === 'xlsx') {
      const doc = await parseXlsx(ab);
      savedBytes = await saveXlsx(doc, ab);
    } else {
      const doc = await parsePptx(ab);
      savedBytes = await savePptx(doc, ab);
    }
    const afterZip = await readZip(savedBytes);
    const afterSet = new Set(afterZip.entries.keys());
    const droppedParts = beforeParts.filter((p) => !afterSet.has(p));
    const addedParts = [...afterSet].filter((p) => !beforeZip.entries.has(p)).sort();
    const preserved = beforeParts.length - droppedParts.length;
    const coveragePct = beforeParts.length ? Math.round((preserved / beforeParts.length) * 10000) / 100 : 100;
    const ok = droppedParts.length === 0;
    if (!ok) failed++;
    results.push({
      fixture: fx.file,
      kind: fx.kind,
      beforeCount: beforeParts.length,
      afterCount: afterSet.size,
      preservedCount: preserved,
      coveragePct,
      droppedParts,
      addedParts,
      status: ok ? 'PASS' : 'FAIL',
    });
    console.log((ok ? 'PASS' : 'FAIL') + ' ' + fx.file + ' ' + preserved + '/' + beforeParts.length + ' (' + coveragePct + '%)' + (droppedParts.length ? ' dropped=' + droppedParts.join(',') : ''));
  }
  const report = {
    generatedAt: new Date().toISOString(),
    fixturesChecked: results.length,
    allPassed: failed === 0,
    totalBeforeParts: results.reduce((s, r) => s + r.beforeCount, 0),
    totalPreservedParts: results.reduce((s, r) => s + r.preservedCount, 0),
    results,
  };
  const outPath = ${JSON.stringify(
    isStandalone
      ? path.join(webDir, '.tmp', 'part-coverage.json')
      : path.join(repoRoot, 'docs', 'sprints', 'sprint_12_office_webapp', '08_testing', 'evidence', 'part-coverage.json'),
  )};
  fs.mkdirSync(path.dirname(outPath), { recursive: true });
  fs.writeFileSync(outPath, JSON.stringify(report, null, 2) + '\\n', 'utf8');
  console.log('Wrote part coverage report:', outPath);
  console.log('Summary:', report.totalPreservedParts + '/' + report.totalBeforeParts, 'parts preserved across', report.fixturesChecked, 'fixtures');
  process.exit(failed ? 1 : 0);
}
run().catch((err) => { console.error(err); process.exit(1); });
`, 'utf8');

const build = spawnSync(process.execPath, [
  esbuild, entryFile, '--bundle', '--platform=node', '--format=esm', `--outfile=${bundleFile}`,
], { cwd: webDir, stdio: 'inherit' });
if (build.status !== 0) process.exit(build.status ?? 1);

const run = spawnSync(process.execPath, [bundleFile], { cwd: webDir, stdio: 'inherit' });
process.exit(run.status ?? 1);
