import { attr, descendants, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import { findZipEntry } from '../binary/zip';
import type { WordDocument, WordNestedTable, WordParagraph } from './types';
import { CT_SECTPR_ORDER, ensureContentTypeXml, insertInSchemaOrder, insertRelationshipXml } from './word-ooxml-util';
import type { WordSectionInfo } from './word-section';
import { rewriteParagraphRuns } from './word-runs';

export type NoteKind = 'footnote' | 'endnote';
export type NoteNumberFormat = 'decimal' | 'lowerRoman' | 'upperRoman' | 'lowerLetter' | 'upperLetter';
export type NoteRestart = 'continuous' | 'eachSect' | 'eachPage';

export interface WordNote {
  id: number;
  kind: NoteKind;
  text: string;
  refParagraph: number;
  numbering: number;
}

export interface WordNotes {
  footnotes: WordNote[];
  endnotes: WordNote[];
  footnoteFormat: NoteNumberFormat;
  endnoteFormat: NoteNumberFormat;
  footnoteRestart: NoteRestart;
  endnoteRestart: NoteRestart;
  roots: { footnote: XmlNode | null; endnote: XmlNode | null };
}

const NS = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main';
const REL_NS = 'http://schemas.openxmlformats.org/package/2006/relationships';
const REL_TYPE = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
const CONTENT_TYPE = {
  footnote: 'application/vnd.openxmlformats-officedocument.wordprocessingml.footnotes+xml',
  endnote: 'application/vnd.openxmlformats-officedocument.wordprocessingml.endnotes+xml',
};

export function parseWordNotes(document: WordDocument, entries: Map<string, Uint8Array>): WordNotes {
  const rels = parseRelationships(entries);
  const footnotePart = parsePart('footnote', resolvePath(rels, 'footnotes.xml'), entries, document);
  const endnotePart = parsePart('endnote', resolvePath(rels, 'endnotes.xml'), entries, document);
  const section = document.sections?.[0];
  const settingsEntry = findZipEntry(entries, 'word/settings.xml');
  const settingsRoot = settingsEntry ? findChild(parseXml(new TextDecoder('utf-8').decode(settingsEntry.data)), 'w:settings') : null;
  return {
    footnotes: footnotePart.notes,
    endnotes: endnotePart.notes,
    footnoteFormat: readFormat(section, settingsRoot, 'footnote'),
    endnoteFormat: readFormat(section, settingsRoot, 'endnote'),
    footnoteRestart: readRestart(section, settingsRoot, 'footnote'),
    endnoteRestart: readRestart(section, settingsRoot, 'endnote'),
    roots: { footnote: footnotePart.root, endnote: endnotePart.root },
  };
}

export function ensureNote(
  document: WordDocument, notes: WordNotes, kind: NoteKind, text: string, paragraphIndex: number, atOffset?: number,
): WordNote | null {
  const block = document.blocks[paragraphIndex];
  if (!block || block.kind !== 'paragraph' || !block.paragraph.xmlNode) return null;
  const root = ensureNotesRoot(document, notes, kind);
  if (!root) return null;
  const list = kind === 'footnote' ? notes.footnotes : notes.endnotes;
  const id = list.reduce((max, note) => Math.max(max, note.id), 0) + 1;
  const numbering = list.length + 1;
  const refMarkerTag = kind === 'footnote' ? 'w:footnoteRef' : 'w:endnoteRef';
  const refStyleVal = kind === 'footnote' ? 'FootnoteReference' : 'EndnoteReference';
  const noteNode: XmlNode = {
    name: kind === 'footnote' ? 'w:footnote' : 'w:endnote',
    attrs: { 'w:id': String(id) },
    text: '',
    children: [{
      name: 'w:p', attrs: {}, text: '', children: [
        {
          name: 'w:r', attrs: {}, text: '', children: [
            { name: 'w:rPr', attrs: {}, text: '', children: [{ name: 'w:rStyle', attrs: { 'w:val': refStyleVal }, text: '', children: [] }] },
            { name: refMarkerTag, attrs: {}, text: '', children: [] },
          ],
        },
        {
          name: 'w:r', attrs: {}, text: '', children: [
            { name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: ` ${text}`, children: [] },
          ],
        },
      ],
    }],
  };
  root.children.push(noteNode);

  const reference: XmlNode = {
    name: 'w:r',
    attrs: {},
    text: '',
    children: [
      { name: 'w:rPr', attrs: {}, text: '', children: [{ name: 'w:rStyle', attrs: { 'w:val': refStyleVal }, text: '', children: [] }] },
      { name: kind === 'footnote' ? 'w:footnoteReference' : 'w:endnoteReference', attrs: { 'w:id': String(id) }, text: '', children: [] },
    ],
  };
  const noteRun = {
    text: '',
    noteRef: { kind, id, label: String(numbering) },
    xmlNode: reference,
  };
  if (atOffset !== undefined && atOffset >= 0) {
    let cursor = 0;
    let placed = false;
    const nextRuns: typeof block.paragraph.runs = [];
    for (const r of block.paragraph.runs) {
      const len = r.text?.length ?? 0;
      if (!placed && cursor + len >= atOffset) {
        const cut = Math.max(0, Math.min(len, atOffset - cursor));
        if (cut > 0) nextRuns.push({ ...r, text: r.text.slice(0, cut) });
        nextRuns.push(noteRun);
        if (cut < len) nextRuns.push({ ...r, text: r.text.slice(cut) });
        placed = true;
      } else {
        nextRuns.push(r);
      }
      cursor += len;
    }
    if (!placed) nextRuns.push(noteRun);
    block.paragraph.runs = nextRuns;
  } else {
    block.paragraph.runs.push(noteRun);
  }
  rewriteParagraphRuns(block.paragraph, document);

  const note: WordNote = {
    id,
    kind,
    text,
    refParagraph: paragraphIndex,
    numbering,
  };
  list.push(note);
  return note;
}

export function deleteNote(document: WordDocument, notes: WordNotes, kind: NoteKind, id: number): boolean {
  const root = notes.roots[kind];
  if (!root) return false;
  const name = kind === 'footnote' ? 'w:footnote' : 'w:endnote';
  root.children = root.children.filter((child) => !(child.name === name && attr(child, 'w:id') === String(id)));
  const list = kind === 'footnote' ? notes.footnotes : notes.endnotes;
  const index = list.findIndex((note) => note.id === id);
  if (index >= 0) list.splice(index, 1);
  const refTag = kind === 'footnote' ? 'w:footnoteReference' : 'w:endnoteReference';
  const stripXmlNoteRefs = (container: XmlNode): void => {
    container.children = container.children.filter((child) => {
      if (child.name === refTag && attr(child, 'w:id') === String(id)) return false;
      if (child.name === 'w:r') {
        child.children = child.children.filter((c) => !(c.name === refTag && attr(c, 'w:id') === String(id)));
        const hasRemainingContent = child.children.some((c) => c.name !== 'w:rPr');
        return hasRemainingContent;
      }
      stripXmlNoteRefs(child);
      return true;
    });
  };
  const visitParagraphs = (visitor: (p: WordParagraph) => void): void => {
    const walkNested = (nestedList?: WordNestedTable[]): void => {
      for (const item of nestedList ?? []) {
        for (const row of item.rows) for (const cell of row) for (const p of cell) visitor(p);
        walkNested(item.nested);
      }
    };
    for (const block of document.blocks) {
      if (block.kind === 'paragraph') visitor(block.paragraph);
      else {
        for (const row of block.rows) for (const cell of row) for (const p of cell) visitor(p);
        walkNested(block.nested);
      }
    }
  };
  visitParagraphs((p) => {
    p.runs = p.runs.filter((run) => !(run.noteRef?.kind === kind && run.noteRef.id === id));
    if (p.xmlNode) stripXmlNoteRefs(p.xmlNode);
  });
  relabel(list);
  const numberingById = new Map(list.map((n) => [n.id, String(n.numbering)]));
  visitParagraphs((p) => {
    for (const run of p.runs) {
      if (run.noteRef?.kind === kind) {
        const updated = numberingById.get(run.noteRef.id);
        if (updated) run.noteRef = { ...run.noteRef, label: updated };
      }
    }
  });
  return true;
}

export function updateNoteText(notes: WordNotes, kind: NoteKind, id: number, nextText: string): boolean {
  const list = kind === 'footnote' ? notes.footnotes : notes.endnotes;
  const note = list.find((item) => item.id === id);
  if (!note) return false;
  note.text = nextText;
  const root = notes.roots[kind];
  if (root) {
    const name = kind === 'footnote' ? 'w:footnote' : 'w:endnote';
    const noteNode = root.children.find((child) => child.name === name && attr(child, 'w:id') === String(id));
    if (noteNode) {
      const pNode = findChild(noteNode, 'w:p') ?? { name: 'w:p', attrs: {}, text: '', children: [] };
      if (!noteNode.children.includes(pNode)) noteNode.children.push(pNode);
      const tNodes = descendants(pNode, 'w:t');
      if (tNodes.length) {
        tNodes[0].text = nextText;
        for (let i = 1; i < tNodes.length; i++) tNodes[i].text = '';
      } else {
        pNode.children.push({
          name: 'w:r', attrs: {}, text: '',
          children: [{ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: nextText, children: [] }],
        });
      }
    }
  }
  return true;
}

export function setNoteNumbering(
  section: WordSectionInfo | null, notes: WordNotes, kind: NoteKind,
  format: NoteNumberFormat, restart: NoteRestart,
): void {
  const effectiveRestart: NoteRestart = kind === 'endnote' && restart === 'eachPage' ? 'eachSect' : restart;
  if (kind === 'footnote') {
    notes.footnoteFormat = format;
    notes.footnoteRestart = effectiveRestart;
  } else {
    notes.endnoteFormat = format;
    notes.endnoteRestart = effectiveRestart;
  }
  if (!section) return;
  const name = kind === 'footnote' ? 'w:footnotePr' : 'w:endnotePr';
  let node = findChild(section.node, name);
  if (!node) {
    node = { name, attrs: {}, text: '', children: [] };
    insertInSchemaOrder(section.node, node, CT_SECTPR_ORDER);
  }
  const NOTE_PR_ORDER = ['w:pos', 'w:numFmt', 'w:numStart', 'w:numRestart'];
  const kept = node.children.filter((c) => c.name !== 'w:numFmt' && c.name !== 'w:numRestart');
  kept.push(
    { name: 'w:numFmt', attrs: { 'w:val': format }, text: '', children: [] },
    { name: 'w:numRestart', attrs: { 'w:val': effectiveRestart }, text: '', children: [] },
  );
  kept.sort((a, b) => NOTE_PR_ORDER.indexOf(a.name) - NOTE_PR_ORDER.indexOf(b.name));
  node.children = kept;
}

export function notesParts(document: WordDocument): Array<{ name: string; data: string }> {
  const declaration = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
  const parts: Array<{ name: string; data: string }> = [];
  const notes = document.notes;
  if (!notes) return parts;
  for (const kind of ['footnote', 'endnote'] as NoteKind[]) {
    const root = notes.roots[kind];
    if (!root) continue;
    parts.push({
      name: kind === 'footnote' ? 'word/footnotes.xml' : 'word/endnotes.xml',
      data: declaration + serialize(root),
    });
  }
  return parts;
}

function parsePart(
  kind: NoteKind, path: string | null, entries: Map<string, Uint8Array>, document: WordDocument,
): { notes: WordNote[]; root: XmlNode | null } {
  if (!path) return { notes: [], root: null };
  const entry = findZipEntry(entries, path);
  if (!entry) return { notes: [], root: null };
  const root = findChild(parseXml(new TextDecoder('utf-8').decode(entry.data)), kind === 'footnote' ? 'w:footnotes' : 'w:endnotes');
  if (!root) return { notes: [], root: null };
  const references = referenceMap(document, kind);
  const name = kind === 'footnote' ? 'w:footnote' : 'w:endnote';
  const notes: WordNote[] = [];
  for (const node of findChildren(root, name)) {
    const type = attr(node, 'w:type');
    if (type === 'separator' || type === 'continuationSeparator' || type === 'continuationNotice') continue;
    const id = Number(attr(node, 'w:id'));
    if (!Number.isFinite(id) || id < 0) continue;
    notes.push({
      id,
      kind,
      text: findChildren(node, 'w:p').map((paragraph) => noteVisibleText(paragraph)).join('\n').trim(),
      refParagraph: references.get(id) ?? -1,
      numbering: notes.length + 1,
    });
  }
  return { notes, root };
}

function noteVisibleText(node: XmlNode): string {
  if (node.name === 'w:del' || node.name === 'w:delText' || node.name === 'w:instrText') return '';
  if (node.name === 'mc:AlternateContent') {
    const choice = node.children.find((child) => child.name === 'mc:Choice');
    const chosen = choice ?? node.children.find((child) => child.name === 'mc:Fallback');
    return chosen ? noteVisibleText(chosen) : '';
  }
  if (node.name === 'w:br' || node.name === 'w:cr') return '\n';
  if (node.name === 'w:tab') return '\t';
  if (node.name === 'w:t') return node.text ?? '';
  let out = '';
  for (const child of node.children) {
    out += noteVisibleText(child);
  }
  return out;
}
export function referenceMap(document: WordDocument, kind: NoteKind): Map<number, number> {
  const map = new Map<number, number>();
  const name = kind === 'footnote' ? 'w:footnoteReference' : 'w:endnoteReference';
  const scanParagraph = (paragraph: WordParagraph, index: number): void => {
    if (paragraph.xmlNode) {
      for (const node of descendants(paragraph.xmlNode, name)) {
        const id = Number(attr(node, 'w:id'));
        if (Number.isFinite(id)) map.set(id, index);
      }
    }
    for (const run of paragraph.runs) {
      if (run.noteRef?.kind === kind) map.set(run.noteRef.id, index);
    }
  };
  const scanNested = (nestedList: WordNestedTable[] | undefined, index: number): void => {
    for (const item of nestedList ?? []) {
      for (const row of item.rows) for (const cell of row) for (const p of cell) scanParagraph(p, index);
      scanNested(item.nested, index);
    }
  };
  document.blocks.forEach((block, index) => {
    if (block.kind === 'paragraph') {
      scanParagraph(block.paragraph, index);
      return;
    }
    for (const row of block.rows) {
      for (const cell of row) {
        for (const paragraph of cell) scanParagraph(paragraph, index);
      }
    }
    scanNested(block.nested, index);
  });
  return map;
}

export function formatNoteNumber(value: number, format: NoteNumberFormat | string = 'decimal'): string {
  const n = Math.max(1, Math.round(value));
  if (format === 'lowerRoman' || format === 'upperRoman') {
    const romans: Array<[number, string]> = [
      [1000, 'm'], [900, 'cm'], [500, 'd'], [400, 'cd'],
      [100, 'c'], [90, 'xc'], [50, 'l'], [40, 'xl'],
      [10, 'x'], [9, 'ix'], [5, 'v'], [4, 'iv'], [1, 'i'],
    ];
    let left = n;
    let out = '';
    for (const [unit, sym] of romans) {
      while (left >= unit) { out += sym; left -= unit; }
    }
    return format === 'upperRoman' ? out.toUpperCase() : out;
  }
  if (format === 'lowerLetter' || format === 'upperLetter') {
    const code = 97 + ((n - 1) % 26);
    const repeat = Math.floor((n - 1) / 26) + 1;
    const ch = String.fromCharCode(code).repeat(repeat);
    return format === 'upperLetter' ? ch.toUpperCase() : ch;
  }
  return String(n);
}

function ensureNotesRoot(document: WordDocument, notes: WordNotes, kind: NoteKind): XmlNode | null {
  const existing = notes.roots[kind];
  if (existing) return existing;
  const rootName = kind === 'footnote' ? 'w:footnotes' : 'w:endnotes';
  const root: XmlNode = { name: rootName, attrs: { 'xmlns:w': NS }, text: '', children: [] };
  const nodeName = kind === 'footnote' ? 'w:footnote' : 'w:endnote';
  const separator: XmlNode = {
    name: nodeName,
    attrs: { 'w:type': 'separator', 'w:id': '-1' },
    text: '',
    children: [{ name: 'w:p', attrs: {}, text: '', children: [{ name: 'w:r', attrs: {}, text: '', children: [{ name: 'w:separator', attrs: {}, text: '', children: [] }] }] }],
  };
  const continuation: XmlNode = {
    name: nodeName,
    attrs: { 'w:type': 'continuationSeparator', 'w:id': '0' },
    text: '',
    children: [{ name: 'w:p', attrs: {}, text: '', children: [{ name: 'w:r', attrs: {}, text: '', children: [{ name: 'w:continuationSeparator', attrs: {}, text: '', children: [] }] }] }],
  };
  root.children.push(separator, continuation);
  notes.roots[kind] = root;

  const relId = kind === 'footnote' ? 'rIdFootnotes' : 'rIdEndnotes';
  addRelationship(document.packageEntries, relId, `${REL_TYPE}/${kind === 'footnote' ? 'footnotes' : 'endnotes'}`,
    kind === 'footnote' ? 'footnotes.xml' : 'endnotes.xml');
  addContentType(document.packageEntries,
    kind === 'footnote' ? '/word/footnotes.xml' : '/word/endnotes.xml', CONTENT_TYPE[kind]);
  return root;
}

function readFormat(section: WordSectionInfo | undefined, settingsRoot: XmlNode | null, kind: NoteKind): NoteNumberFormat {
  const propName = kind === 'footnote' ? 'w:footnotePr' : 'w:endnotePr';
  const props = (section ? findChild(section.node, propName) : null) ?? (settingsRoot ? findChild(settingsRoot, propName) : null);
  return (attr(findChild(props, 'w:numFmt'), 'w:val') as NoteNumberFormat) ?? 'decimal';
}

function readRestart(section: WordSectionInfo | undefined, settingsRoot: XmlNode | null, kind: NoteKind): NoteRestart {
  const propName = kind === 'footnote' ? 'w:footnotePr' : 'w:endnotePr';
  const props = (section ? findChild(section.node, propName) : null) ?? (settingsRoot ? findChild(settingsRoot, propName) : null);
  return (attr(findChild(props, 'w:numRestart'), 'w:val') as NoteRestart) ?? 'continuous';
}

function relabel(list: WordNote[]): void {
  list.sort((a, b) => a.id - b.id).forEach((note, index) => { note.numbering = index + 1; });
}

function parseRelationships(entries: Map<string, Uint8Array>): Map<string, string> {
  const map = new Map<string, string>();
  const entry = findZipEntry(entries, 'word/_rels/document.xml.rels');
  if (!entry) return map;
  const root = parseXml(new TextDecoder('utf-8').decode(entry.data));
  for (const rel of descendants(root, 'Relationship')) {
    const id = attr(rel, 'Id');
    const target = attr(rel, 'Target');
    if (id && target) map.set(id, target);
  }
  return map;
}

function resolvePath(rels: Map<string, string>, file: string): string | null {
  for (const target of rels.values()) {
    if (target.endsWith(file)) {
      const clean = target.replace(/^\.\//, '');
      return clean.startsWith('word/') ? clean : `word/${clean}`;
    }
  }
  return null;
}

function addRelationship(entries: Map<string, Uint8Array> | undefined, id: string, type: string, target: string): void {
  if (!entries) return;
  const bytes = entries.get('word/_rels/document.xml.rels');
  const rels = bytes ? new TextDecoder('utf-8').decode(bytes) : '';
  if (rels.includes(`Target="${target}"`)) return;
  const { xml } = insertRelationshipXml(rels, type, target, { id });
  entries.set('word/_rels/document.xml.rels', new TextEncoder().encode(xml));
}

function addContentType(entries: Map<string, Uint8Array> | undefined, partName: string, contentType: string): void {
  if (!entries) return;
  const bytes = entries.get('[Content_Types].xml');
  if (!bytes) return;
  const xml = ensureContentTypeXml(new TextDecoder('utf-8').decode(bytes), 'Override', partName, contentType);
  entries.set('[Content_Types].xml', new TextEncoder().encode(xml));
}

function serialize(node: XmlNode): string {
  if (node.name === '#document') return node.children.map(serialize).join('');
  const attrs = Object.entries(node.attrs).map(([key, value]) => ` ${key}="${escapeAttr(value)}"`).join('');
  const body = `${escapeText(node.text)}${node.children.map(serialize).join('')}`;
  return body ? `<${node.name}${attrs}>${body}</${node.name}>` : `<${node.name}${attrs}/>`;
}

function escapeText(value: string): string {
  return value
    .replace(/[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/g, '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

function escapeAttr(value: string): string {
  return escapeText(value).replace(/"/g, '&quot;');
}
