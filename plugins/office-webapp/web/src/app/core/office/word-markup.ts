import { descendants, findChild, type XmlNode } from '../binary/xml';
import { replaceRangeInParagraph } from './word-runs';
import { syncParagraphModel } from './track-changes';
import type { WordDocument, WordParagraph } from './types';

export type MarkupMode = 'all' | 'simple' | 'none';
export type MarkupKind = 'normal' | 'insert' | 'delete';

export interface MarkupSegment {
  text: string;
  kind: MarkupKind;
}

const SKIP = new Set(['w:pPr', 'w:bookmarkStart', 'w:bookmarkEnd', 'w:commentRangeStart', 'w:commentRangeEnd']);

export function paragraphSegments(paragraph: WordParagraph, mode: MarkupMode): MarkupSegment[] {
  const node = paragraph.xmlNode;
  if (!node) {
    return paragraph.runs
      .map((run) => run.text)
      .filter(Boolean)
      .map((text) => ({ text, kind: 'normal' as MarkupKind }));
  }
  const raw = collectSegments(node);
  if (mode === 'all') return raw;
  return raw
    .filter((segment) => segment.kind !== 'delete')
    .map((segment) => ({ text: segment.text, kind: 'normal' as MarkupKind }));
}

export function paragraphHasRevision(paragraph: WordParagraph): boolean {
  const node = paragraph.xmlNode;
  if (!node) return false;
  return containsRevision(node);
}

export function acceptedText(paragraph: WordParagraph): string {
  return paragraphSegments(paragraph, 'simple').map((segment) => segment.text).join('');
}

/**
 * Replace the paragraph with the accepted text (drop deletions, unwrap insertions)
 * while keeping non-text runs and surrounding inline run formatting intact.
 */
export function setAcceptedText(paragraph: WordParagraph, value: string, document?: WordDocument): void {
  const node = paragraph.xmlNode;
  if (!node) {
    const nonText = paragraph.runs.filter((run) => run.imagePath || run.noteRef || run.equation || run.chart || run.textBox || run.smartArt || run.group || run.pageBreak);
    paragraph.runs = [...(value ? [{ text: value }] : []), ...nonText];
    return;
  }
  if (containsRevision(node)) {
    const stripRevisions = (nodes: XmlNode[]): XmlNode[] => {
      const next: XmlNode[] = [];
      for (const child of nodes) {
        if (child.name === 'w:del') continue;
        if (child.name === 'w:ins') {
          next.push(...stripRevisions(child.children));
        } else {
          if (child.children.length) child.children = stripRevisions(child.children);
          next.push(child);
        }
      }
      return next;
    };
    node.children = stripRevisions(node.children);
    syncParagraphModel(paragraph, document);
  }

  const current = paragraph.runs
    .filter((run) => !run.imagePath && !run.pageBreak && !run.noteRef && !run.equation && !run.chart && !run.textBox && !run.smartArt && !run.group && !run.videoUrl)
    .map((run) => run.text)
    .join('');
  if (current === value) return;
  let prefix = 0;
  const maxPrefix = Math.min(current.length, value.length);
  while (prefix < maxPrefix && current[prefix] === value[prefix]) prefix++;
  let suffix = 0;
  while (
    suffix < (current.length - prefix)
    && suffix < (value.length - prefix)
    && current[current.length - 1 - suffix] === value[value.length - 1 - suffix]
  ) {
    suffix++;
  }
  replaceRangeInParagraph(document, paragraph, prefix, current.length - suffix, value.slice(prefix, value.length - suffix));
}

function collectSegments(node: XmlNode): MarkupSegment[] {
  const segments: MarkupSegment[] = [];
  for (const child of node.children) {
    if (SKIP.has(child.name)) continue;
    if (child.name === 'w:ins') {
      const text = textOfChildren(child, 'w:t');
      if (text) segments.push({ text, kind: 'insert' });
    } else if (child.name === 'w:del') {
      const text = textOfChildren(child, 'w:delText');
      if (text) segments.push({ text, kind: 'delete' });
    } else if (child.name === 'w:r') {
      const text = runText(child);
      if (text) segments.push({ text, kind: 'normal' });
    } else if (child.name === 'w:hyperlink') {
      for (const run of child.children) {
        if (run.name !== 'w:r') continue;
        const text = runText(run);
        if (text) segments.push({ text, kind: 'normal' });
      }
    } else if (child.name === 'w:fldSimple') {
      for (const run of child.children) {
        if (run.name !== 'w:r') continue;
        const text = runText(run);
        if (text) segments.push({ text, kind: 'normal' });
      }
    } else if (child.name === 'm:oMath') {
      continue;
    } else {
      segments.push(...collectSegments(child));
    }
  }
  return segments;
}

function runText(run: XmlNode): string {
  let text = '';
  for (const child of run.children) {
    if (child.name === 'w:t') text += child.text;
    else if (child.name === 'w:delText') text += child.text;
    else if (child.name === 'w:tab') text += '\t';
    else if (child.name === 'w:br') text += '\n';
  }
  return text;
}

function textOfChildren(node: XmlNode, name: string): string {
  let text = '';
  for (const child of node.children) {
    if (child.name === name) text += child.text;
    else text += textOfChildren(child, name);
  }
  return text;
}

function containsRevision(node: XmlNode): boolean {
  for (const child of node.children) {
    if (child.name === 'w:ins' || child.name === 'w:del' || child.name === 'w:rPrChange' || child.name === 'w:pPrChange') return true;
    if (containsRevision(child)) return true;
  }
  return false;
}

export function revisionStyle(kind: MarkupKind): string {
  if (kind === 'insert') return 'op-markup-insert';
  if (kind === 'delete') return 'op-markup-delete';
  return '';
}

export { findChild };
