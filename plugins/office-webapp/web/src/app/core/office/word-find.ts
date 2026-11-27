import { acceptedText } from './word-markup';
import type { WordBlock, WordDocument, WordNestedTable } from './types';

export interface WordFindMatch {
  blockIndex: number;
  rowIndex?: number;
  colIndex?: number;
  cellParagraphIndex?: number;
  scope?: 'body' | 'table' | 'nestedTable' | 'header' | 'footer' | 'footnote' | 'endnote' | 'textBox';
  nestedPath?: string;
  sectionIndex?: number;
  noteId?: number;
  start: number;
  end: number;
  before: string;
  match: string;
  after: string;
}

export interface WordFindOptions {
  matchCase?: boolean;
  wholeWord?: boolean;
}

export function paragraphVisibleText(block: WordBlock): string {
  return block.kind === 'paragraph' ? acceptedText(block.paragraph) : '';
}

function collectParagraphMatches(
  text: string,
  needle: string,
  options: WordFindOptions,
  coords: Omit<WordFindMatch, 'start' | 'end' | 'before' | 'match' | 'after'>,
  out: WordFindMatch[],
): void {
  if (!text) return;
  const haystack = options.matchCase ? text : text.toLowerCase();
  const target = options.matchCase ? needle : needle.toLowerCase();
  let from = 0;
  while (from <= haystack.length) {
    const at = haystack.indexOf(target, from);
    if (at < 0) break;
    const end = at + target.length;
    if (!options.wholeWord || (isBoundary(text[at - 1]) && isBoundary(text[end]))) {
      out.push({
        ...coords,
        start: at,
        end,
        before: text.slice(Math.max(0, at - 28), at),
        match: text.slice(at, end),
        after: text.slice(end, Math.min(text.length, end + 28)),
      });
      from = at + Math.max(1, target.length);
    } else {
      from = at + 1;
    }
  }
}

export function findWordMatches(
  source: WordBlock[] | WordDocument,
  query: string,
  options: WordFindOptions = {},
): WordFindMatch[] {
  if (!query) return [];
  const needle = query;
  const blocks = Array.isArray(source) ? source : source.blocks;
  const document = Array.isArray(source) ? null : source;
  const matches: WordFindMatch[] = [];

  const scanNested = (nestedList: WordNestedTable[] | undefined, blockIndex: number, prefix: string): void => {
    (nestedList ?? []).forEach((item, idx) => {
      const nestedPath = prefix ? `${prefix}/${idx}` : `${blockIndex}:${idx}`;
      item.rows.forEach((row, rowIndex) => {
        row.forEach((cell, colIndex) => {
          cell.forEach((paragraph, cellParagraphIndex) => {
            collectParagraphMatches(
              acceptedText(paragraph),
              needle,
              options,
              { blockIndex, rowIndex, colIndex, cellParagraphIndex, scope: 'nestedTable', nestedPath },
              matches,
            );
          });
        });
      });
      scanNested(item.nested, blockIndex, nestedPath);
    });
  };

  blocks.forEach((block, blockIndex) => {
    if (block.kind === 'paragraph') {
      collectParagraphMatches(acceptedText(block.paragraph), needle, options, { blockIndex, scope: 'body' }, matches);
      for (const run of block.paragraph.runs) {
        if (run.textBox?.text) {
          collectParagraphMatches(run.textBox.text, needle, options, { blockIndex, scope: 'textBox' }, matches);
        }
      }
    } else if (block.kind === 'table') {
      block.rows.forEach((row, rowIndex) => {
        row.forEach((cell, colIndex) => {
          cell.forEach((paragraph, cellParagraphIndex) => {
            collectParagraphMatches(
              acceptedText(paragraph),
              needle,
              options,
              { blockIndex, rowIndex, colIndex, cellParagraphIndex, scope: 'table' },
              matches,
            );
          });
        });
      });
      scanNested(block.nested, blockIndex, '');
    }
  });

  if (document?.sections?.length) {
    document.sections.forEach((section, sectionIndex) => {
      for (const header of section.headers) {
        if (header.text) {
          collectParagraphMatches(header.text, needle, options, { blockIndex: 0, scope: 'header', sectionIndex }, matches);
        }
      }
      for (const footer of section.footers) {
        if (footer.text) {
          collectParagraphMatches(footer.text, needle, options, { blockIndex: 0, scope: 'footer', sectionIndex }, matches);
        }
      }
    });
  }

  if (document?.notes) {
    for (const note of document.notes.footnotes) {
      if (note.text) {
        collectParagraphMatches(note.text, needle, options, {
          blockIndex: Math.max(0, note.refParagraph), scope: 'footnote', noteId: note.id,
        }, matches);
      }
    }
    for (const note of document.notes.endnotes) {
      if (note.text) {
        collectParagraphMatches(note.text, needle, options, {
          blockIndex: Math.max(0, note.refParagraph), scope: 'endnote', noteId: note.id,
        }, matches);
      }
    }
  }
  return matches;
}

export function replaceWordText(text: string, query: string, replacement: string, options: WordFindOptions = {}): string {
  if (!query) return text;
  const needle = query;
  const haystack = options.matchCase ? text : text.toLowerCase();
  const target = options.matchCase ? needle : needle.toLowerCase();
  let result = '';
  let from = 0;
  while (from <= haystack.length) {
    const at = haystack.indexOf(target, from);
    if (at < 0) break;
    const end = at + target.length;
    if (!options.wholeWord || (isBoundary(text[at - 1]) && isBoundary(text[end]))) {
      result += text.slice(from, at) + replacement;
      from = end;
    } else {
      result += text.slice(from, at + 1);
      from = at + 1;
    }
  }
  return result + text.slice(from);
}

function isBoundary(value: string | undefined): boolean {
  return value === undefined || !/[\p{L}\p{N}_]/u.test(value);
}
