import { attr, descendants, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import { findZipEntry } from '../binary/zip';
import type { WordDocument } from './types';
import { CT_SECTPR_ORDER, CT_SETTINGS_ORDER, ensureContentTypeXml, insertInSchemaOrder, insertRelationshipXml } from './word-ooxml-util';
import { readSettingsRoot, writeSettingsRoot } from './word-settings';

export type HeaderFooterKind = 'header' | 'footer';
export type HeaderFooterType = 'default' | 'first' | 'even';

export type HeaderFooterLine = {
  text: string;
  bold?: boolean;
  italic?: boolean;
  align?: 'left' | 'center' | 'right';
};

export interface HeaderFooterRef {
  kind: HeaderFooterKind;
  type: HeaderFooterType;
  path: string;
  relId?: string;
  xmlRoot: XmlNode;
  text: string;
  lines?: HeaderFooterLine[];
  hasPageNumber: boolean;
  hasNumPages?: boolean;
  tableRows?: Array<Array<{ text: string; align?: 'left' | 'center' | 'right' }>>;
}

export interface WordSectionInfo {
  index: number;
  node: XmlNode;
  headers: HeaderFooterRef[];
  footers: HeaderFooterRef[];
  titlePg: boolean;
  pageNumberFormat: string;
  pageNumberStart?: number;
  columns: number;
  columnSpace: number;
  pageWidth: number;
  pageHeight: number;
  orientation: 'portrait' | 'landscape';
  margins: { top: number; right: number; bottom: number; left: number };
  /** w:pgMar/@w:header in twips; Word starts the header this far from the page edge. */
  headerDistance?: number;
  /** w:pgMar/@w:footer in twips. */
  footerDistance?: number;
  pageBorder?: { style: string; size: number; color: string };
  lineNumbering?: { restart: 'continuous' | 'newPage' | 'newSection'; countBy: number };
}

const NS = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main';
const REL_NS = 'http://schemas.openxmlformats.org/package/2006/relationships';
const REL_TYPE = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
const CONTENT_TYPE_HEADER = 'application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml';
const CONTENT_TYPE_FOOTER = 'application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml';

export function parseSections(document: WordDocument, entries: Map<string, Uint8Array>): WordSectionInfo[] {
  const root = document.xmlRoot;
  if (!root) return [];
  const body = findChild(root, 'w:body');
  const nodes = body ? descendants(body, 'w:sectPr') : [];
  if (!nodes.length) return [];
  const rels = parseDocumentRelationships(entries, document);
  return nodes.map((node, index) => {
    const headers: HeaderFooterRef[] = [];
    const footers: HeaderFooterRef[] = [];
    for (const reference of findChildren(node, 'w:headerReference')) {
      const ref = readReference('header', reference, rels, entries);
      if (ref) headers.push(ref);
    }
    for (const reference of findChildren(node, 'w:footerReference')) {
      const ref = readReference('footer', reference, rels, entries);
      if (ref) footers.push(ref);
    }
    const pgNumType = findChild(node, 'w:pgNumType');
    const cols = findChild(node, 'w:cols');
    const pgSz = findChild(node, 'w:pgSz');
    const pgMar = findChild(node, 'w:pgMar');
    const borders = findChild(node, 'w:pgBorders');
    const borderTop = findChild(borders, 'w:top');
    const lnNum = findChild(node, 'w:lnNumType');
    const numAttr = (nodeRef: XmlNode | null, attrName: string, fallback: number): number => {
      const raw = attr(nodeRef, attrName);
      if (raw === undefined) return fallback;
      const parsed = Number(raw);
      return Number.isFinite(parsed) ? parsed : fallback;
    };
    const titlePgNode = findChild(node, 'w:titlePg');
    const borderVal = attr(borderTop, 'w:val');
    return {
      index,
      node,
      headers,
      footers,
      titlePg: Boolean(titlePgNode) && attr(titlePgNode, 'w:val') !== '0' && attr(titlePgNode, 'w:val') !== 'false',
      pageNumberFormat: attr(pgNumType, 'w:fmt') ?? 'decimal',
      pageNumberStart: attr(pgNumType, 'w:start') ? Number(attr(pgNumType, 'w:start')) : undefined,
      columns: Math.max(1, numAttr(cols, 'w:num', 1)),
      columnSpace: Math.max(0, numAttr(cols, 'w:space', 720)),
      pageWidth: numAttr(pgSz, 'w:w', 12240) || 12240,
      pageHeight: numAttr(pgSz, 'w:h', 15840) || 15840,
      orientation: attr(pgSz, 'w:orient') === 'landscape' ? 'landscape' : 'portrait',
      margins: {
        top: Math.max(0, numAttr(pgMar, 'w:top', 1440)),
        right: Math.max(0, numAttr(pgMar, 'w:right', 1440)),
        bottom: Math.max(0, numAttr(pgMar, 'w:bottom', 1440)),
        left: Math.max(0, numAttr(pgMar, 'w:left', 1440)),
      },
      headerDistance: Math.max(0, numAttr(pgMar, 'w:header', 720)),
      footerDistance: Math.max(0, numAttr(pgMar, 'w:footer', 720)),
      pageBorder: borderTop && borderVal !== 'none' && borderVal !== 'nil'
        ? {
          style: borderVal ?? 'single',
          size: (Number(attr(borderTop, 'w:sz') ?? 4) || 4) / 8,
          color: attr(borderTop, 'w:color') ?? '000000',
        }
        : undefined,
      lineNumbering: lnNum
        ? {
          restart: (attr(lnNum, 'w:restart') ?? 'continuous') as 'continuous' | 'newPage' | 'newSection',
          countBy: Number(attr(lnNum, 'w:countBy') ?? 1) || 1,
        }
        : undefined,
    };
  });
}

export function sectionAt(document: WordDocument, index = 0): WordSectionInfo | null {
  return document.sections?.[index] ?? null;
}

export function ensureHeaderFooter(
  document: WordDocument, section: WordSectionInfo, kind: HeaderFooterKind,
  type: HeaderFooterType = 'default', entries?: Map<string, Uint8Array>,
): HeaderFooterRef {
  const existing = (kind === 'header' ? section.headers : section.footers).find((item) => item.type === type);
  if (existing) return existing;

  const targetEntries = entries ?? document.packageEntries ?? new Map<string, Uint8Array>();
  document.packageEntries = targetEntries;
  const docRoot = document.xmlRoot ? findChild(document.xmlRoot, 'w:document') ?? document.xmlRoot : null;
  if (docRoot && !docRoot.attrs['xmlns:r']) {
    docRoot.attrs['xmlns:r'] = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
  }

  const number = nextPartNumber(kind, targetEntries, document);
  const path = `word/${kind}${number}.xml`;
  const rootName = kind === 'header' ? 'w:hdr' : 'w:ftr';
  const xmlRoot: XmlNode = {
    name: rootName,
    attrs: { 'xmlns:w': NS },
    text: '',
    children: [{ name: 'w:p', attrs: {}, text: '', children: [{ name: 'w:r', attrs: {}, text: '', children: [{ name: 'w:t', attrs: {}, text: '', children: [] }] }] }],
  };
  const preferredRelId = `rId${kind === 'header' ? 'Hdr' : 'Ftr'}${number}`;
  const actualRelId = addRelationship(
    targetEntries,
    preferredRelId,
    `${REL_TYPE}/${kind}`,
    `${kind}${number}.xml`,
    relsPathForDocument(document),
  );
  const reference: XmlNode = {
    name: kind === 'header' ? 'w:headerReference' : 'w:footerReference',
    attrs: { 'w:type': type, 'r:id': actualRelId },
    text: '',
    children: [],
  };
  const firstContent = section.node.children.findIndex((child) =>
    !child.name.endsWith('Reference'));
  if (firstContent < 0) section.node.children.push(reference);
  else section.node.children.splice(firstContent, 0, reference);

  addContentType(targetEntries, `/word/${kind}${number}.xml`, kind === 'header' ? CONTENT_TYPE_HEADER : CONTENT_TYPE_FOOTER);
  const declaration = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
  targetEntries.set(path, new TextEncoder().encode(declaration + serialize(xmlRoot)));

  const ref: HeaderFooterRef = { kind, type, path, relId: actualRelId, xmlRoot, text: '', hasPageNumber: false };
  (kind === 'header' ? section.headers : section.footers).push(ref);
  return ref;
}

export function setHeaderFooterText(ref: HeaderFooterRef, text: string): void {
  const lines = text.split(/\r?\n/);
  const existingParagraphs = findChildren(ref.xmlRoot, 'w:p');
  const firstParagraph = existingParagraphs[0] ?? descendants(ref.xmlRoot, 'w:p')[0] ?? null;
  if (!firstParagraph) return;

  const writeLineText = (paragraph: XmlNode, value: string): void => {
    const fieldTextNodes = new Set<XmlNode>();
    for (const fld of descendants(paragraph, 'w:fldSimple')) {
      for (const t of descendants(fld, 'w:t')) fieldTextNodes.add(t);
    }
    let fldDepth = 0;
    for (const child of paragraph.children) {
      if (child.name !== 'w:r') continue;
      const fldChar = findChild(child, 'w:fldChar');
      const charType = attr(fldChar, 'w:fldCharType');
      if (charType === 'begin') fldDepth++;
      else if (charType === 'end') fldDepth = Math.max(0, fldDepth - 1);
      if (fldDepth > 0 || fldChar) {
        for (const t of descendants(child, 'w:t')) fieldTextNodes.add(t);
      }
    }
    const texts = descendants(paragraph, 'w:t').filter((t) => !fieldTextNodes.has(t));
    if (texts.length) {
      texts[0].text = value;
      for (let index = 1; index < texts.length; index++) texts[index].text = '';
    } else {
      const newRun: XmlNode = {
        name: 'w:r', attrs: {}, text: '', children: [{ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: value, children: [] }],
      };
      const pPrIdx = paragraph.children.findIndex((c) => c.name === 'w:pPr');
      if (pPrIdx >= 0) paragraph.children.splice(pPrIdx + 1, 0, newRun);
      else paragraph.children.unshift(newRun);
    }
  };

  writeLineText(firstParagraph, lines[0] ?? '');

  // Keep special paragraphs after line 0 that contain drawings, fields, or tables; rewrite plain text trailing lines.
  const hasSpecialContent = (p: XmlNode): boolean =>
    Boolean(descendants(p, 'w:drawing').length || descendants(p, 'w:pict').length
      || descendants(p, 'w:fldSimple').length || descendants(p, 'w:fldChar').length);
  ref.xmlRoot.children = ref.xmlRoot.children.filter((child) => {
    if (child === firstParagraph || child.name !== 'w:p') return true;
    return hasSpecialContent(child);
  });
  for (let i = 1; i < lines.length; i++) {
    ref.xmlRoot.children.push({
      name: 'w:p',
      attrs: {},
      text: '',
      children: [{
        name: 'w:r', attrs: {}, text: '',
        children: [{ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: lines[i], children: [] }],
      }],
    });
  }
  ref.text = lines.join('\n');
  ref.lines = lines.map((l, idx) => ({ ...(ref.lines?.[idx] ?? {}), text: l }));
}

export function setHeaderFooterRichText(ref: HeaderFooterRef, lines: HeaderFooterLine[]): void {
  const safeLines = lines.length ? lines : [{ text: '' }];
  const preserved = ref.xmlRoot.children.filter((c) => c.name !== 'w:p');
  const firstParagraph = findChild(ref.xmlRoot, 'w:p');
  const preservedFields: XmlNode[] = firstParagraph
    ? firstParagraph.children.filter((c) => c.name === 'w:fldSimple' || Boolean(findChild(c, 'w:fldChar')) || Boolean(descendants(c, 'w:drawing').length))
    : [];
  ref.xmlRoot.children = [
    ...safeLines.map((line, idx) => {
      const pPrChildren: XmlNode[] = [];
      if (line.align) pPrChildren.push({ name: 'w:jc', attrs: { 'w:val': line.align }, text: '', children: [] });
      const rPrChildren: XmlNode[] = [];
      if (line.bold) rPrChildren.push({ name: 'w:b', attrs: {}, text: '', children: [] });
      if (line.italic) rPrChildren.push({ name: 'w:i', attrs: {}, text: '', children: [] });
      const runChildren: XmlNode[] = [];
      if (rPrChildren.length) runChildren.push({ name: 'w:rPr', attrs: {}, text: '', children: rPrChildren });
      runChildren.push({ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: line.text, children: [] });
      const pChildren: XmlNode[] = [];
      if (pPrChildren.length) pChildren.push({ name: 'w:pPr', attrs: {}, text: '', children: pPrChildren });
      pChildren.push({ name: 'w:r', attrs: {}, text: '', children: runChildren });
      if (idx === 0 && preservedFields.length) pChildren.push(...preservedFields);
      return { name: 'w:p', attrs: {}, text: '', children: pChildren };
    }),
    ...preserved,
  ];
  ref.text = safeLines.map((l) => l.text).join('\n');
  ref.lines = safeLines.map((l) => ({ ...l }));
}

export function insertPageNumberField(ref: HeaderFooterRef): void {
  if (ref.hasPageNumber) return;
  const paragraph = findChild(ref.xmlRoot, 'w:p') ?? descendants(ref.xmlRoot, 'w:p')[0];
  if (!paragraph) return;
  paragraph.children.push({
    name: 'w:fldSimple',
    attrs: { 'w:instr': ' PAGE ' },
    text: '',
    children: [{
      name: 'w:r', attrs: {}, text: '', children: [{ name: 'w:t', attrs: {}, text: '1', children: [] }],
    }],
  });
  ref.hasPageNumber = true;
}

export function setPageNumbering(section: WordSectionInfo, format: string, start?: number): void {
  let node = findChild(section.node, 'w:pgNumType');
  if (!node) {
    node = { name: 'w:pgNumType', attrs: {}, text: '', children: [] };
    insertInSchemaOrder(section.node, node, CT_SECTPR_ORDER);
  }
  node.attrs['w:fmt'] = format;
  if (start !== undefined && Number.isFinite(start)) node.attrs['w:start'] = String(start);
  else delete node.attrs['w:start'];
  section.pageNumberFormat = format;
  section.pageNumberStart = start;
}

export function setTitlePage(section: WordSectionInfo, enabled: boolean): void {
  const existing = findChild(section.node, 'w:titlePg');
  if (enabled && !existing) {
    insertInSchemaOrder(section.node, { name: 'w:titlePg', attrs: {}, text: '', children: [] }, CT_SECTPR_ORDER);
  } else if (!enabled && existing) {
    section.node.children = section.node.children.filter((child) => child !== existing);
  }
  section.titlePg = enabled;
}

/** Serialize all header/footer parts referenced by any section. */
export interface PageSetupInput {
  pageWidth?: number;
  pageHeight?: number;
  orientation?: 'portrait' | 'landscape';
  margins?: { top: number; right: number; bottom: number; left: number };
}

export function setColumns(section: WordSectionInfo, count: number, space = 720): void {
  let cols = findChild(section.node, 'w:cols');
  if (!cols) {
    cols = { name: 'w:cols', attrs: {}, text: '', children: [] };
    insertInSchemaOrder(section.node, cols, CT_SECTPR_ORDER);
  }
  const safeCount = Math.max(1, Math.min(4, Math.round(count)));
  cols.attrs['w:num'] = String(safeCount);
  cols.attrs['w:space'] = String(Math.max(0, Math.round(space)));
  section.columns = safeCount;
  section.columnSpace = Math.max(0, Math.round(space));
}

export function setPageSetup(section: WordSectionInfo, input: PageSetupInput): void {
  let pgSz = findChild(section.node, 'w:pgSz');
  if (!pgSz) {
    pgSz = { name: 'w:pgSz', attrs: {}, text: '', children: [] };
    insertInSchemaOrder(section.node, pgSz, CT_SECTPR_ORDER);
  }
  const width = input.pageWidth ?? section.pageWidth;
  const height = input.pageHeight ?? section.pageHeight;
  const orientation = input.orientation ?? section.orientation;
  pgSz.attrs['w:w'] = String(Math.round(width));
  pgSz.attrs['w:h'] = String(Math.round(height));
  if (orientation === 'landscape') pgSz.attrs['w:orient'] = 'landscape';
  else delete pgSz.attrs['w:orient'];
  section.pageWidth = Math.round(width);
  section.pageHeight = Math.round(height);
  section.orientation = orientation;

  if (input.margins) {
    let pgMar = findChild(section.node, 'w:pgMar');
    if (!pgMar) {
      pgMar = { name: 'w:pgMar', attrs: {}, text: '', children: [] };
      insertInSchemaOrder(section.node, pgMar, CT_SECTPR_ORDER);
    }
    const margins = input.margins;
    pgMar.attrs['w:top'] = String(Math.round(margins.top));
    pgMar.attrs['w:right'] = String(Math.round(margins.right));
    pgMar.attrs['w:bottom'] = String(Math.round(margins.bottom));
    pgMar.attrs['w:left'] = String(Math.round(margins.left));
    section.margins = { ...margins };
  }
}

/**
 * Insert a paragraph-level section break at the cursor paragraph (or before final w:sectPr).
 * Returns the new number of sections.
 */
export type SectionBreakType = 'nextPage' | 'continuous' | 'evenPage' | 'oddPage';

export function insertSectionBreak(
  document: WordDocument,
  afterBlockIndex?: number,
  breakType: SectionBreakType = 'nextPage',
): number {
  const body = document.xmlRoot ? findChild(document.xmlRoot, 'w:body') : null;
  if (!body) return document.sections?.length ?? 0;
  const finalIndex = body.children.map((child) => child.name).lastIndexOf('w:sectPr');
  if (finalIndex < 0) return document.sections?.length ?? 0;
  const entries = (document.packageEntries ??= new Map<string, Uint8Array>());
  const enc = new TextEncoder();
  for (const part of headerFooterParts(document)) {
    entries.set(part.name, enc.encode(part.data));
  }
  const finalSection = body.children[finalIndex];
  const anchorBlock = afterBlockIndex !== undefined && afterBlockIndex >= 0 && afterBlockIndex < document.blocks.length
    ? document.blocks[afterBlockIndex]
    : undefined;
  const anchorNode = anchorBlock?.kind === 'paragraph'
    ? anchorBlock.paragraph.xmlNode
    : anchorBlock?.kind === 'table'
      ? anchorBlock.xmlNode
      : undefined;
  const anchorBodyPos = anchorNode ? body.children.indexOf(anchorNode) : -1;

  // Locate the w:sectPr ending the section that currently encloses anchorBodyPos (or finalSection).
  let enclosingSectPr: XmlNode = finalSection;
  if (anchorBodyPos >= 0) {
    for (let i = anchorBodyPos; i < body.children.length; i++) {
      const child = body.children[i];
      if (child.name === 'w:p') {
        const sp = findChild(findChild(child, 'w:pPr'), 'w:sectPr');
        if (sp) { enclosingSectPr = sp; break; }
      } else if (child.name === 'w:sectPr') {
        enclosingSectPr = child;
        break;
      }
    }
  }

  const prevSectPr = cloneNode(enclosingSectPr);
  if (enclosingSectPr === finalSection) {
    finalSection.children = finalSection.children.filter(
      (child) => child.name !== 'w:headerReference' && child.name !== 'w:footerReference',
    );
  }
  // In Word OOXML, <w:type> on the *following* section's w:sectPr controls how the new section starts.
  enclosingSectPr.children = enclosingSectPr.children.filter((c) => c.name !== 'w:type');
  if (breakType !== 'nextPage') {
    insertInSchemaOrder(enclosingSectPr, { name: 'w:type', attrs: { 'w:val': breakType }, text: '', children: [] }, CT_SECTPR_ORDER);
  }

  const paragraph: XmlNode = {
    name: 'w:p',
    attrs: {},
    text: '',
    children: [{ name: 'w:pPr', attrs: {}, text: '', children: [prevSectPr] }],
  };
  if (anchorBodyPos >= 0 && afterBlockIndex !== undefined) {
    body.children.splice(anchorBodyPos + 1, 0, paragraph);
    document.blocks.splice(afterBlockIndex + 1, 0, {
      kind: 'paragraph',
      paragraph: { runs: [], sectionBreakAfter: true, xmlNode: paragraph },
      sectionIndex: anchorBlock?.sectionIndex ?? 0,
    });
  } else {
    body.children.splice(finalIndex, 0, paragraph);
    document.blocks.push({
      kind: 'paragraph',
      paragraph: { runs: [], sectionBreakAfter: true, xmlNode: paragraph },
      sectionIndex: Math.max(0, (document.sections?.length ?? 1) - 1),
    });
  }
  let sec = 0;
  for (const b of document.blocks) {
    b.sectionIndex = sec;
    if (b.kind === 'paragraph' && b.paragraph.sectionBreakAfter) sec++;
  }
  document.sections = parseSections(document, entries);
  return document.sections.length;
}

function cloneNode(node: XmlNode): XmlNode {
  return { name: node.name, attrs: { ...node.attrs }, text: node.text, children: node.children.map(cloneNode) };
}

export function setPageBorder(section: WordSectionInfo, border: { style: string; size: number; color: string } | null): void {
  section.node.children = section.node.children.filter((child) => child.name !== 'w:pgBorders');
  if (!border) {
    delete section.pageBorder;
    return;
  }
  const style = border.style === 'none' ? 'none' : border.style;
  const side = (name: string) => ({
    name: `w:${name}`,
    attrs: { 'w:val': style, 'w:sz': String(Math.max(2, Math.round(border.size * 8))), 'w:space': '24', 'w:color': border.color.replace('#', '').toUpperCase() },
    text: '', children: [],
  });
  const node = {
    name: 'w:pgBorders',
    attrs: { 'w:offsetFrom': 'page' },
    text: '', children: [side('top'), side('left'), side('bottom'), side('right')],
  };
  insertInSchemaOrder(section.node, node, CT_SECTPR_ORDER);
  section.pageBorder = { style, size: border.size, color: border.color };
}

export function setLineNumbering(section: WordSectionInfo, mode: 'off' | 'continuous' | 'newPage' | 'newSection', countBy = 1): void {
  section.node.children = section.node.children.filter((child) => child.name !== 'w:lnNumType');
  if (mode === 'off') {
    delete section.lineNumbering;
    return;
  }
  const node = {
    name: 'w:lnNumType',
    attrs: { 'w:countBy': String(Math.max(1, countBy)), 'w:restart': mode === 'newPage' ? 'newPage' : mode === 'newSection' ? 'newSection' : 'continuous' },
    text: '', children: [],
  };
  insertInSchemaOrder(section.node, node, CT_SECTPR_ORDER);
  section.lineNumbering = { restart: mode, countBy };
}

export function setPageColor(document: WordDocument, color: string | null): void {
  const root = document.xmlRoot;
  if (!root) return;
  root.children = root.children.filter((child) => child.name !== 'w:background');
  const entries = document.packageEntries ?? new Map<string, Uint8Array>();
  document.packageEntries = entries;
  const settingsRoot = readSettingsRoot(entries);
  settingsRoot.children = settingsRoot.children.filter((child) => child.name !== 'w:displayBackgroundShape');
  if (!color) {
    delete document.pageColor;
    if (entries.has('word/settings.xml')) writeSettingsRoot(document, settingsRoot);
    return;
  }
  root.children.unshift({
    name: 'w:background',
    attrs: { 'w:color': color.replace('#', '').toUpperCase() },
    text: '', children: [],
  });
  insertInSchemaOrder(settingsRoot, { name: 'w:displayBackgroundShape', attrs: {}, text: '', children: [] }, CT_SETTINGS_ORDER);
  writeSettingsRoot(document, settingsRoot);
  document.pageColor = color;
}

export function headerFooterParts(document: WordDocument): Array<{ name: string; data: string }> {
  const parts = new Map<string, XmlNode>();
  for (const section of document.sections ?? []) {
    for (const ref of [...section.headers, ...section.footers]) parts.set(ref.path, ref.xmlRoot);
  }
  const declaration = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
  return [...parts.entries()].map(([name, root]) => ({ name, data: declaration + serialize(root) }));
}

function readReference(
  kind: HeaderFooterKind, reference: XmlNode, rels: Map<string, string>, entries: Map<string, Uint8Array>,
): HeaderFooterRef | null {
  const relId = attr(reference, 'r:id');
  const target = relId ? rels.get(relId) : undefined;
  if (!target) return null;
  const path = normalizeWordTarget(target);
  const entry = findZipEntry(entries, path);
  if (!entry) return null;
  const xmlRoot = findChild(parseXml(new TextDecoder('utf-8').decode(entry.data)), kind === 'header' ? 'w:hdr' : 'w:ftr');
  if (!xmlRoot) return null;
  const state = { hasPageNumber: false, hasNumPages: false };
  const pNodes = findChildren(xmlRoot, 'w:p');
  const lines: HeaderFooterLine[] = pNodes.map((paragraph) => {
    const lineText = collectFieldText(paragraph, state);
    const jc = attr(findChild(findChild(paragraph, 'w:pPr'), 'w:jc'), 'w:val');
    const align: 'left' | 'center' | 'right' | undefined =
      jc === 'center' ? 'center' : jc === 'right' ? 'right' : jc === 'left' ? 'left' : undefined;
    const firstRPr = findChild(findChild(paragraph, 'w:r'), 'w:rPr');
    const bold = Boolean(firstRPr && findChild(firstRPr, 'w:b') && attr(findChild(firstRPr, 'w:b'), 'w:val') !== '0');
    const italic = Boolean(firstRPr && findChild(firstRPr, 'w:i') && attr(findChild(firstRPr, 'w:i'), 'w:val') !== '0');
    return { text: lineText, ...(bold ? { bold: true } : {}), ...(italic ? { italic: true } : {}), ...(align ? { align } : {}) };
  });
  const text = lines.map((l) => l.text).join('\n').trim();
  const tables = findChildren(xmlRoot, 'w:tbl');
  const tableRows: HeaderFooterRef['tableRows'] = [];
  for (const tbl of tables) {
    for (const tr of findChildren(tbl, 'w:tr')) {
      const rowCells = findChildren(tr, 'w:tc').map((tc) => {
        const cellParagraphs = findChildren(tc, 'w:p');
        const cellText = cellParagraphs.map((p) => collectFieldText(p, state)).join('\n').trim();
        const jc = attr(findChild(findChild(cellParagraphs[0] ?? null, 'w:pPr'), 'w:jc'), 'w:val');
        const align: 'left' | 'center' | 'right' | undefined =
          jc === 'center' ? 'center' : jc === 'right' ? 'right' : jc === 'left' ? 'left' : undefined;
        return { text: cellText, align };
      });
      if (rowCells.length) tableRows.push(rowCells);
    }
  }
  return {
    kind,
    type: (attr(reference, 'w:type') as HeaderFooterType) ?? 'default',
    path: entry.path,
    relId,
    xmlRoot,
    text,
    lines: lines.length ? lines : undefined,
    hasPageNumber: state.hasPageNumber,
    hasNumPages: state.hasNumPages || undefined,
    tableRows: tableRows.length ? tableRows : undefined,
  };
}

/**
 * Collect visible text while detecting PAGE and NUMPAGES fields. Simple fields
 * (`w:fldSimple`) and complex fields (`w:fldChar begin`/`instrText`/`separate`/`end`)
 * both mark the reference as dynamic; cached field results are skipped so stale
 * page numbers from the original document never render as static text.
 */
function collectFieldText(node: XmlNode, state: { hasPageNumber: boolean; hasNumPages?: boolean }): string {
  let text = '';
  const stack: Array<{ instr: string; isPageOrNum: boolean; inResult: boolean }> = [];
  const walk = (current: XmlNode): void => {
    if (current.name === 'mc:AlternateContent') {
      const choice = findChild(current, 'mc:Choice');
      const fallback = findChild(current, 'mc:Fallback');
      const branch = choice && choice.children.length ? choice : fallback;
      if (branch) walk(branch);
      return;
    }
    if (current.name === 'w:delText' || current.name === 'w:del') return;
    if (current.name === 'w:fldChar') {
      const type = attr(current, 'w:fldCharType');
      if (type === 'begin') {
        stack.push({ instr: '', isPageOrNum: false, inResult: false });
      } else if (type === 'separate') {
        const top = stack[stack.length - 1];
        if (top) {
          if (/\bNUMPAGES\b/i.test(top.instr)) { top.isPageOrNum = true; state.hasNumPages = true; }
          else if (/\bPAGE\b/i.test(top.instr)) { top.isPageOrNum = true; state.hasPageNumber = true; }
          top.inResult = true;
        }
      } else if (type === 'end') {
        stack.pop();
      }
      return;
    }
    if (current.name === 'w:instrText') {
      const top = stack[stack.length - 1];
      if (top && !top.inResult) {
        top.instr += current.text;
        if (/\bNUMPAGES\b/i.test(top.instr)) state.hasNumPages = true;
        else if (/\bPAGE\b/i.test(top.instr)) state.hasPageNumber = true;
      }
      return;
    }
    if (current.name === 'w:fldSimple') {
      const instr = attr(current, 'w:instr') ?? '';
      if (/\bNUMPAGES\b/i.test(instr)) { state.hasNumPages = true; return; }
      if (/\bPAGE\b/i.test(instr)) { state.hasPageNumber = true; return; }
      for (const child of current.children) walk(child);
      return;
    }
    if (stack.some((f) => f.inResult && f.isPageOrNum)) return;
    if (current.name === 'w:t') {
      text += current.text;
      return;
    }
    if (current.name === 'w:tab') {
      text += '\t';
      return;
    }
    if (current.name === 'w:br') {
      text += '\n';
      return;
    }
    for (const child of current.children) walk(child);
  };
  walk(node);
  return text;
}

function relsPathForDocument(document?: WordDocument): string {
  const mainPath = document?.mainDocumentPath ?? 'word/document.xml';
  const slash = mainPath.lastIndexOf('/');
  return slash >= 0
    ? `${mainPath.slice(0, slash)}/_rels/${mainPath.slice(slash + 1)}.rels`
    : `_rels/${mainPath}.rels`;
}

function parseDocumentRelationships(entries: Map<string, Uint8Array>, document?: WordDocument): Map<string, string> {
  const map = new Map<string, string>();
  const bytes = entries.get(relsPathForDocument(document)) ?? entries.get('word/_rels/document.xml.rels');
  if (!bytes) return map;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  for (const rel of descendants(root, 'Relationship')) {
    const id = attr(rel, 'Id');
    const target = attr(rel, 'Target');
    if (id && target) map.set(id, target);
  }
  return map;
}

function addRelationship(
  entries: Map<string, Uint8Array> | undefined,
  id: string,
  type: string,
  target: string,
  relsPath = 'word/_rels/document.xml.rels',
): string {
  if (!entries) return id;
  const bytes = entries.get(relsPath);
  const rels = bytes ? new TextDecoder('utf-8').decode(bytes) : '';
  const result = insertRelationshipXml(rels, type, target, { id });
  entries.set(relsPath, new TextEncoder().encode(result.xml));
  return result.rId;
}

function addContentType(entries: Map<string, Uint8Array> | undefined, partName: string, contentType: string): void {
  if (!entries) return;
  const bytes = entries.get('[Content_Types].xml');
  if (!bytes) return;
  const xml = ensureContentTypeXml(new TextDecoder('utf-8').decode(bytes), 'Override', partName, contentType);
  entries.set('[Content_Types].xml', new TextEncoder().encode(xml));
}

function nextPartNumber(
  kind: HeaderFooterKind, entries?: Map<string, Uint8Array>, document?: WordDocument,
): number {
  let max = 0;
  const pattern = new RegExp(`^word/${kind}(\\d+)\\.xml$`);
  const consider = (name: string): void => {
    const match = pattern.exec(name);
    if (match) max = Math.max(max, Number(match[1]));
  };
  entries?.forEach((_value, name) => consider(name));
  // Refs created earlier in this session are not in `entries` until save, and
  // two sections added back-to-back must not share header1.xml.
  for (const section of document?.sections ?? []) {
    for (const ref of kind === 'header' ? section.headers : section.footers) consider(ref.path);
  }
  return max + 1;
}

function normalizeWordTarget(target: string): string {
  const clean = target.replace(/^\.\//, '');
  if (clean.startsWith('/')) return clean.slice(1);
  return clean.startsWith('word/') ? clean : `word/${clean}`;
}

function serialize(node: XmlNode): string {
  if (node.name === '#document') return node.children.map(serialize).join('');
  const attrs = Object.entries(node.attrs).map(([key, value]) => ` ${key}="${escapeAttr(value)}"`).join('');
  const body = `${escapeText(node.text)}${node.children.map(serialize).join('')}`;
  return `<${node.name}${attrs}>${body}</${node.name}>`;
}

function escapeText(value: string): string {
  return value
    .replace(/[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/g, '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

function escapeAttr(value: string): string {
  return escapeText(value).replace(/"/g, '&quot;');
}
