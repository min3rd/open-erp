/**
 * Large-file performance benchmark for the Office WebApp core.
 *
 *   node scripts/bench-office-large.mts   (bundled by run-bench script)
 *
 * Reports parse/open time, cached vs uncached PDF text extraction and peak RSS.
 */
import fs from 'node:fs';
import path from 'node:path';
import { openOfficeFile } from '../src/app/core/office/parser.ts';
import { ClientPdfReader } from '../src/app/core/office/pdf.ts';

const root = process.cwd();
const samples = path.join(root, 'plugins/office-webapp/web/samples');
const measure = async <T>(label: string, run: () => Promise<T> | T): Promise<{ label: string; ms: number; value: T }> => {
  const started = performance.now();
  const value = await run();
  return { label, ms: Math.round((performance.now() - started) * 10) / 10, value };
};
const mb = (bytes: number): string => `${(bytes / 1024 / 1024).toFixed(2)} MB`;

const report: Record<string, unknown> = {
  generatedAt: new Date().toISOString(),
  node: process.version,
  memoryBefore: mb(process.memoryUsage().rss),
};

const pdfPath = fs.existsSync(path.join(samples, 'word-real-proposal.pdf'))
  ? path.join(samples, 'word-real-proposal.pdf')
  : path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence/word-real-proposal.pdf');
const pdfBytes = fs.readFileSync(pdfPath);
const pdfOpen = await measure('pdf.open', () => ClientPdfReader.open(pdfBytes));
const reader = pdfOpen.value as ClientPdfReader;
const firstPageText = await measure('pdf.pageText.first', () => reader.pageText(0));
const secondPageText = await measure('pdf.pageText.cached', () => reader.pageText(0));
const pageRuns = await measure('pdf.textRuns.first', () => reader.textRuns(100));
const pageRunsCached = await measure('pdf.textRuns.cached', () => reader.textRuns(100));
const allText = await measure('pdf.textPages.all', () => reader.textPages());
const allTextCached = await measure('pdf.textPages.cached', () => reader.textPages());
report.pdf = {
  bytes: pdfBytes.length,
  pages: reader.pageCount,
  openMs: pdfOpen.ms,
  firstPageTextMs: firstPageText.ms,
  cachedPageTextMs: secondPageText.ms,
  firstTextRunsMs: pageRuns.ms,
  cachedTextRunsMs: pageRunsCached.ms,
  allPagesTextMs: allText.ms,
  allPagesTextCachedMs: allTextCached.ms,
  pagesWithText: (allText.value as Array<{ text: string }>).filter((page) => page.text.trim().length > 0).length,
};

const docxBytes = fs.readFileSync(path.join(samples, 'sample-real-proposal.docx'));
const docxOpen = await measure('docx.open', () => openOfficeFile('sample-real-proposal.docx', docxBytes.buffer.slice(docxBytes.byteOffset, docxBytes.byteOffset + docxBytes.byteLength)));
const doc = docxOpen.value as Awaited<ReturnType<typeof openOfficeFile>>;
report.docx = {
  bytes: docxBytes.length,
  openMs: docxOpen.ms,
  blocks: doc.word?.blocks.length ?? 0,
  words: doc.word?.blocks.reduce((total, block) => total + (block.kind === 'paragraph'
    ? block.paragraph.runs.reduce((sum, run) => sum + (run.text ? run.text.split(/\s+/).filter(Boolean).length : 0), 0)
    : block.rows.length), 0) ?? 0,
};

const pptxBytes = fs.readFileSync(path.join(samples, 'sample-smartart.pptx'));
const pptxOpen = await measure('pptx.open', () => openOfficeFile('sample-smartart.pptx', pptxBytes.buffer.slice(pptxBytes.byteOffset, pptxBytes.byteOffset + pptxBytes.byteLength)));
report.pptx = { bytes: pptxBytes.length, openMs: pptxOpen.ms, slides: (pptxOpen.value as Awaited<ReturnType<typeof openOfficeFile>>).ppt?.slides.length ?? 0 };
report.memoryAfter = mb(process.memoryUsage().rss);

console.log(JSON.stringify(report, null, 2));
fs.mkdirSync(path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence'), { recursive: true });
fs.writeFileSync(
  path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence/office-large-file-bench.json'),
  JSON.stringify(report, null, 2),
);
