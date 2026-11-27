import { attr, findChild, parseXml, serializeXml } from '../binary/xml';
import { assignSectionIndexes, parseWordBlocks, relabelInlineNoteRuns } from './docx';
import { parseCitationSources } from './word-citations';
import { parseEquations } from './word-equation';
import { watermarkText } from './word-extra';
import { parseNumberingFormats } from './word-format';
import { parseInkStrokes } from './word-ink';
import { parseWordNotes } from './word-notes';
import { parseProtection } from './word-protect';
import { parseSections, headerFooterParts } from './word-section';
import { parseAutoHyphenation } from './word-settings';
import { parseWordStyles } from './word-styles';
import { parseStyleSet, parseWordTheme } from './word-theme';
import type { WordDocument } from './types';

export interface WordCaretSnapshot {
  paragraphIndex: number | null;
  offset?: number;
  cell?: { blockIndex: number; row: number; cell: number; paragraphIndex: number; offset: number };
}

export interface WordSnapshot {
  xml: string;
  entries: Map<string, Uint8Array>;
  wordCount: number;
  comments?: WordDocument['comments'];
  notes?: WordDocument['notes'];
  caret?: WordCaretSnapshot;
}

function relsPathForMain(mainPath: string): string {
  const clean = mainPath.replace(/^\/+/, '');
  const slash = clean.lastIndexOf('/');
  return slash < 0 ? `_rels/${clean}.rels` : `${clean.slice(0, slash)}/_rels/${clean.slice(slash + 1)}.rels`;
}

export function snapshotWord(document: WordDocument, caret?: WordCaretSnapshot): WordSnapshot | null {
  if (!document.xmlRoot) return null;
  const entries = new Map(document.packageEntries ?? []);
  const enc = new TextEncoder();
  for (const part of headerFooterParts(document)) {
    entries.set(part.name, enc.encode(part.data));
  }
  return {
    xml: serializeXml(document.xmlRoot),
    entries,
    wordCount: document.wordCount,
    comments: document.comments ? structuredClone(document.comments) : undefined,
    notes: document.notes ? structuredClone(document.notes) : undefined,
    caret: caret ? structuredClone(caret) : undefined,
  };
}

export function restoreWord(document: WordDocument, snapshot: WordSnapshot): void {
  const parsed = parseXml(snapshot.xml);
  document.xmlRoot = findChild(parsed, 'w:document') ?? parsed;
  document.packageEntries = new Map(snapshot.entries);
  const entries = document.packageEntries;
  const relsPath = relsPathForMain(document.mainDocumentPath ?? 'word/document.xml');
  const theme = parseWordTheme(entries);
  const styles = parseWordStyles(entries, theme);
  document.theme = theme;
  document.styleSet = parseStyleSet(entries);
  document.numberingFormats = parseNumberingFormats(entries);
  document.blocks = parseWordBlocks(document.xmlRoot, entries, relsPath, theme, styles);
  document.wordCount = snapshot.wordCount;
  document.sections = parseSections(document, entries);
  assignSectionIndexes(document);
  const bgColor = attr(findChild(document.xmlRoot, 'w:background'), 'w:color');
  document.pageColor = bgColor && bgColor !== 'auto' ? `#${bgColor.replace(/^#/, '')}` : undefined;
  document.watermark = watermarkText(document);
  document.protected = parseProtection(entries);
  document.sources = parseCitationSources(entries, document);
  document.equations = parseEquations(document);
  document.inkStrokes = parseInkStrokes(entries, document);
  document.autoHyphenation = parseAutoHyphenation(entries);
  document.comments = snapshot.comments ? structuredClone(snapshot.comments) : [];
  document.notes = snapshot.notes ? structuredClone(snapshot.notes) : parseWordNotes(document, entries);
  relabelInlineNoteRuns(document);
}
