import type { WordBlock, WordDocument, WordParagraph, WordRun } from './types';
import { sanitizeLinkUrl } from './url-safety';

type WordTableBlock = Extract<WordBlock, { kind: 'table' }>;

function wrapEmphasis(text: string, marker: string): string {
  const lead = /^\s*/.exec(text)?.[0] ?? '';
  const trail = /\s*$/.exec(text)?.[0] ?? '';
  const core = text.slice(lead.length, text.length - trail.length);
  if (!core) return text;
  return `${lead}${marker}${core}${marker}${trail}`;
}

/** Inline Markdown for one run, mirroring Word's formatting (474-F25). */
function runMarkdown(run: WordRun): string {
  if (run.pageBreak) return '\n\n---\n\n';
  if (run.imagePath) return `![${run.alt ?? ''}](${run.imagePath})`;
  if (run.videoUrl) {
    const safeVideo = sanitizeLinkUrl(run.videoUrl);
    return safeVideo ? `[${run.text || safeVideo}](${safeVideo})` : (run.text ?? '');
  }
  if (run.equation) {
    return run.equation.display ? `\n$$\n${run.equation.label}\n$$\n` : `$${run.equation.label}$`;
  }
  if (run.textBox) return run.textBox.text;
  if (run.noteRef) return `[^${run.noteRef.kind === 'endnote' ? 'en' : 'fn'}${run.noteRef.id}]`;
  let text = run.text ?? '';
  if (!text) return '';
  const safeLink = run.link ? sanitizeLinkUrl(run.link) : undefined;
  if (safeLink) text = `[${text}](${safeLink})`;
  if (run.bold) text = wrapEmphasis(text, '**');
  if (run.italic) text = wrapEmphasis(text, '*');
  if (run.strike) text = wrapEmphasis(text, '~~');
  return text;
}

export function paragraphMarkdown(paragraph: WordParagraph): string {
  const text = paragraph.runs.map(runMarkdown).join('').trim();
  if (!text) return '';
  const indent = '  '.repeat(Math.max(0, paragraph.listLevel ?? 0));
  if (paragraph.listType === 'bullet') return `${indent}- ${text}`;
  if (paragraph.listType === 'number') return `${indent}1. ${text}`;
  if (paragraph.headingLevel) return `${'#'.repeat(Math.min(paragraph.headingLevel, 6))} ${text}`;
  if (paragraph.style === 'Title') return `# ${text}`;
  if (paragraph.style === 'Subtitle') return `## ${text}`;
  if (paragraph.style === 'Quote') return `> ${text}`;
  return text;
}

const cellText = (paragraphs: WordParagraph[]): string =>
  paragraphs
    .map((paragraph) => paragraph.runs.map(runMarkdown).join('').replace(/\r?\n/g, '<br>'))
    .join('<br>')
    .replace(/\|/g, '\\|')
    .trim();

function tableMarkdown(table: WordTableBlock): string {
  const rows = table.rows.map((row) => row.map(cellText));
  const columns = Math.max(1, ...rows.map((row) => row.length));
  const line = (cells: string[]): string =>
    `| ${Array.from({ length: columns }, (_, index) => cells[index] ?? '').join(' | ')} |`;
  if (!rows.length) return '';
  // GFM needs a header row; a docx table without one keeps its first row as header.
  const [header, ...body] = rows;
  return [line(header), `| ${Array.from({ length: columns }, () => '---').join(' | ')} |`, ...body.map(line)].join('\n');
}

function blockMarkdown(block: WordBlock): string {
  if (block.kind === 'paragraph') return paragraphMarkdown(block.paragraph);
  return tableMarkdown(block);
}

export function wordToMarkdown(document: WordDocument): string {
  const blocks = document.blocks.map(blockMarkdown).filter(Boolean);
  const notesLines: string[] = [];
  for (const fn of document.notes?.footnotes ?? []) {
    if (fn.text.trim()) notesLines.push(`[^fn${fn.id}]: ${fn.text.trim()}`);
  }
  for (const en of document.notes?.endnotes ?? []) {
    if (en.text.trim()) notesLines.push(`[^en${en.id}]: ${en.text.trim()}`);
  }
  if (notesLines.length) blocks.push(notesLines.join('\n'));
  return `${blocks.join('\n\n')}\n`;
}
