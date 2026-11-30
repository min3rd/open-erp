/**
 * Builds `web/samples/qa-word-context.docx` for TASK-535: a document that already
 * contains every precondition the context-dependent ribbon commands need —
 * TOC, bibliography + citation, index entries and a generated index, three
 * comments (one resolved), two ink strokes and a table.
 *
 * The fixture is generated from the in-memory Word model and saved through the
 * product's own `saveDocx()` so the QA harness never hand-crafts OOXML that the
 * editor cannot reopen.
 */
import fs from 'node:fs';
import path from 'node:path';
import { buildSyntheticWordPackage } from '../src/app/core/office/word-synthetic.ts';
import { saveDocx } from '../src/app/core/office/docx-save.ts';
import { parseDocx } from '../src/app/core/office/docx.ts';
import { insertToc, tocEntries } from '../src/app/core/office/word-toc.ts';
import { insertIndex, markIndexEntry, parseIndexEntries } from '../src/app/core/office/word-index.ts';
import {
  addCitationSource,
  insertBibliography,
  insertCitation,
  type CitationSource,
} from '../src/app/core/office/word-citations.ts';
import {
  applyCommentAnchor,
  createComment,
  setResolved,
  type WordComment,
} from '../src/app/core/office/comments.ts';
import { addInkStroke, type InkStroke } from '../src/app/core/office/word-ink.ts';
import type { WordBlock, WordDocument, WordParagraph } from '../src/app/core/office/types.ts';

const here = path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1'));
const outPath = path.resolve(here, '../samples/qa-word-context.docx');

const txt = (value: string): string => value;

const paragraph = (text: string): WordBlock => ({
  kind: 'paragraph',
  paragraph: { runs: [{ text: txt(text) }] },
});

const heading = (text: string, level: number): WordBlock => ({
  kind: 'paragraph',
  paragraph: {
    style: `Heading${level}`,
    headingLevel: level,
    runs: [{ text: txt(text), bold: true }],
  },
});

const cell = (text: string): WordParagraph[] => [{ runs: [{ text: txt(text) }] }];

async function main(): Promise<void> {
  const blocks: WordBlock[] = [
    heading('B\u00e1o c\u00e1o ng\u1eef c\u1ea3nh QA', 1),
    paragraph('T\u00e0i li\u1ec7u n\u00e0y cung c\u1ea5p s\u1eb5n m\u1ee5c l\u1ee5c, th\u01b0 m\u1ee5c t\u00e0i li\u1ec7u, ch\u1ec9 m\u1ee5c, b\u00ecnh lu\u1eadn, n\u00e9t m\u1ef1c v\u00e0 b\u1ea3ng \u0111\u1ec3 QA ch\u1ea1y c\u00e1c l\u1ec7nh ph\u1ee5 thu\u1ed9c ng\u1eef c\u1ea3nh.'),
    heading('M\u1ee5c ti\u00eau ki\u1ec3m th\u1eed', 2),
    paragraph('\u0110\u1ed1i t\u01b0\u1ee3ng ki\u1ec3m th\u1eed l\u00e0 tr\u00ecnh so\u1ea1n th\u1ea3o Word WebApp v\u00e0 kh\u1ea3 n\u0103ng c\u1eadp nh\u1eadt m\u1ee5c l\u1ee5c, th\u01b0 m\u1ee5c t\u00e0i li\u1ec7u, ch\u1ec9 m\u1ee5c c\u00f9ng c\u00e1c l\u1ec7nh b\u00ecnh lu\u1eadn, m\u1ef1c v\u00e0 tr\u1ed9n th\u01b0.'),
    heading('K\u1ebft lu\u1eadn', 2),
    paragraph('M\u1ecdi ti\u1ec1n \u0111i\u1ec1u ki\u1ec7n \u0111\u01b0\u1ee3c t\u1ea1o b\u1eb1ng ch\u00ednh m\u00f4 h\u00ecnh v\u00e0 b\u1ed9 ghi DOCX c\u1ee7a s\u1ea3n ph\u1ea9m.'),
    {
      kind: 'table',
      grid: [3120, 3120],
      rows: [
        [cell('H\u1ea1ng m\u1ee5c'), cell('Tr\u1ea1ng th\u00e1i')],
        [cell('M\u1ee5c l\u1ee5c'), cell('C\u00f3 s\u1eb5n')],
        [cell('Ch\u1ec9 m\u1ee5c'), cell('C\u00f3 s\u1eb5n')],
      ],
    },
  ];

  const doc: WordDocument = {
    blocks,
    wordCount: 0,
    pageSize: { width: 816, height: 1056 },
    pageMargins: { top: 96, bottom: 96, left: 96, right: 96 },
    warnings: [],
    sourceFormat: 'docx',
  };

  buildSyntheticWordPackage(doc);

  insertToc(doc, 'M\u1ee5c l\u1ee5c');

  const sources: CitationSource[] = [];
  const source = addCitationSource(doc, sources, {
    type: 'book',
    author: 'Nguy\u1ec5n V\u0103n A',
    title: 'Qu\u1ea3n tr\u1ecb doanh nghi\u1ec7p',
    year: '2024',
    publisher: 'NXB Gi\u00e1o d\u1ee5c',
  });
  insertCitation(doc, sources, [source.tag], 3);
  insertBibliography(doc, sources);

  markIndexEntry(doc, 3, 'Office WebApp');
  markIndexEntry(doc, 3, 'M\u1ee5c l\u1ee5c');
  insertIndex(doc, [{ term: 'M\u1ee5c l\u1ee5c', page: 1 }, { term: 'Office WebApp', page: 1 }], 'Ch\u1ec9 m\u1ee5c');

  const comments: WordComment[] = [];
  const first = createComment(comments, {
    author: 'QA Agent',
    initials: 'QA',
    text: 'B\u00ecnh lu\u1eadn ng\u1eef c\u1ea3nh s\u1ed1 1: ki\u1ec3m tra \u0111i\u1ec1u h\u01b0\u1edbng b\u00ecnh lu\u1eadn.',
    paragraphIndex: 1,
  });
  const second = createComment(comments, {
    author: 'QA Agent',
    initials: 'QA',
    text: 'B\u00ecnh lu\u1eadn ng\u1eef c\u1ea3nh s\u1ed1 2: \u0111\u00e1nh d\u1ea5u \u0111\u00e3 \u0111\u1ecdc.',
    paragraphIndex: 3,
  });
  const third = createComment(comments, {
    author: 'BA Agent',
    initials: 'BA',
    text: 'B\u00ecnh lu\u1eadn ng\u1eef c\u1ea3nh s\u1ed1 3: \u0111\u00e3 gi\u1ea3i quy\u1ebft.',
    paragraphIndex: 5,
  });
  setResolved(comments, third.id, true);
  for (const comment of [first, second, third]) applyCommentAnchor(doc, comment);
  doc.comments = comments;

  const strokes: InkStroke[] = [];
  addInkStroke(doc, strokes, {
    color: '#c00000',
    width: 2,
    style: 'pen',
    paragraphIndex: 1,
    page: 0,
    points: [{ x: 0.18, y: 0.22, pressure: 0.6 }, { x: 0.38, y: 0.38, pressure: 0.7 }],
  });
  addInkStroke(doc, strokes, {
    color: '#107c10',
    width: 3,
    style: 'highlighter',
    paragraphIndex: 3,
    page: 0,
    points: [{ x: 0.2, y: 0.55, pressure: 0.5 }, { x: 0.6, y: 0.55, pressure: 0.5 }],
  });

  const bytes = await saveDocx(doc);
  fs.mkdirSync(path.dirname(outPath), { recursive: true });
  fs.writeFileSync(outPath, bytes);

  const check = await parseDocx(bytes);
  const summary = {
    file: path.relative(path.resolve(here, '../../..'), outPath),
    size: bytes.length,
    headings: tocEntries(check).length,
    indexEntries: parseIndexEntries(check).length,
    comments: check.comments?.length ?? 0,
    resolved: check.comments?.filter((comment) => comment.resolved).length ?? 0,
    commentParagraphs: check.comments?.map((comment) => comment.paragraphIndex) ?? [],
    sources: check.sources?.length ?? 0,
    ink: check.inkStrokes?.length ?? 0,
    tables: check.blocks.filter((block) => block.kind === 'table').length,
    toc: check.blocks.filter((block) => /^TOC/.test(block.kind === 'paragraph' ? block.paragraph.style ?? '' : '')).length,
    index: check.blocks.filter((block) => /^Index/.test(block.kind === 'paragraph' ? block.paragraph.style ?? '' : '')).length,
    bibliography: check.blocks.filter((block) => block.kind === 'paragraph' && block.paragraph.runs.some((run) => run.text.includes('NXB'))).length,
  };
  console.log(JSON.stringify(summary, null, 1));
  if (!summary.headings || !summary.indexEntries || summary.comments !== 3 || summary.resolved !== 1
    || summary.sources !== 1 || summary.ink !== 2 || summary.tables !== 1) {
    throw new Error(`invalid fixture: ${JSON.stringify(summary)}`);
  }
}

main().catch((error) => {
  console.error(error?.stack ?? error);
  process.exit(1);
});
