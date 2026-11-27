import { escapeXml, serializeXml } from '../binary/xml';
import { readZip, writeZip, type ZipWriteEntry } from '../binary/zip';
import { buildCommentsParts, ensureCommentsRelationships } from './comments';
import { headerFooterParts } from './word-section';
import { notesParts } from './word-notes';
import { citationPart } from './word-citations';
import { inkPart } from './word-ink';
import { smartArtParts } from './word-smartart';
import { buildSyntheticWordPackage } from './word-synthetic';
import type { WordDocument } from './types';

const XML_DECL = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';

function isZipBytes(buffer: ArrayBuffer | null | undefined): boolean {
  if (!buffer || buffer.byteLength < 4) return false;
  const view = new Uint8Array(buffer, 0, 4);
  return view[0] === 0x50 && view[1] === 0x4b && view[2] === 0x03 && view[3] === 0x04;
}

function relsPathForMain(mainPath: string): string {
  const clean = mainPath.replace(/^\/+/, '');
  const slash = clean.lastIndexOf('/');
  if (slash < 0) return `_rels/${clean}.rels`;
  return `${clean.slice(0, slash)}/_rels/${clean.slice(slash + 1)}.rels`;
}

export async function saveDocx(doc: WordDocument, original?: ArrayBuffer | null): Promise<Uint8Array> {
  let entries: ZipWriteEntry[];
  let zipEntriesMap: Map<string, Uint8Array>;
  if (isZipBytes(original) && !doc.readOnlyLegacy && doc.sourceFormat !== 'odt') {
    if (!doc.xmlRoot) throw new Error('OFFICE_DOCX_SAVE_FAILED');
    const zip = await readZip(original!);
    entries = toEntries(zip);
    zipEntriesMap = zip.entries;
  } else {
    if (!doc.xmlRoot || !doc.packageEntries?.has('_rels/.rels')) {
      buildSyntheticWordPackage(doc);
    }
    if (!doc.xmlRoot || !doc.packageEntries) throw new Error('OFFICE_DOCX_SAVE_FAILED');
    zipEntriesMap = new Map(doc.packageEntries);
    entries = [...zipEntriesMap.entries()].map(([name, data]) => ({ name, data }));
  }
  const mainPath = doc.mainDocumentPath ?? 'word/document.xml';
  const mainRelsPath = relsPathForMain(mainPath);
  const mainXml = serializeXml(doc.xmlRoot);
  if (mainXml.includes('wp14:') && !doc.xmlRoot.attrs['xmlns:wp14']) {
    doc.xmlRoot.attrs['xmlns:wp14'] = 'http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing';
  }
  replaceEntry(entries, mainPath, XML_DECL + serializeXml(doc.xmlRoot));
  for (const [name, bytes] of doc.packageEntries ?? []) {
    if (name.startsWith('word/media/')
      || name === 'word/numbering.xml'
      || name === 'word/settings.xml'
      || name === 'word/styles.xml'
      || /^word\/theme\/[^/]+\.xml$/i.test(name)
      || /^word\/_rels\/[^/]+\.rels$/i.test(name)
      || name === mainRelsPath
      || name === '[Content_Types].xml') {
      replaceBinary(entries, name, bytes);
      zipEntriesMap.set(name, bytes);
    }
  }
  if (doc.comments && doc.comments.length) {
    for (const part of buildCommentsParts(doc.comments)) replaceEntry(entries, part.name, part.data);
    ensureCommentsRelationships(zipEntriesMap, (name, data) => replaceEntry(entries, name, data));
  } else if (doc.comments && doc.comments.length === 0) {
    for (const dead of ['word/comments.xml', 'word/commentsExtended.xml']) {
      const idx = entries.findIndex((e) => e.name === dead);
      if (idx >= 0) entries.splice(idx, 1);
    }
    stripCommentsRefs(entries, mainRelsPath);
  }
  for (const part of headerFooterParts(doc)) replaceEntry(entries, part.name, part.data);
  for (const part of notesParts(doc)) replaceEntry(entries, part.name, part.data);
  const bibliography = citationPart(doc);
  if (bibliography) replaceEntry(entries, bibliography.name, bibliography.data);
  const ink = inkPart(doc);
  if (ink) replaceEntry(entries, ink.name, ink.data);
  for (const part of smartArtParts(doc)) replaceEntry(entries, part.name, part.data);
  ensurePackageRels(entries, mainPath);
  ensureContentTypes(entries, mainPath);
  return writeZip(entries);
}

function stripCommentsRefs(entries: ZipWriteEntry[], mainRelsPath: string): void {
  for (const relsName of new Set(['word/_rels/document.xml.rels', mainRelsPath])) {
    const relsEntry = entries.find((e) => e.name === relsName);
    if (!relsEntry) continue;
    const relsXml = new TextDecoder('utf-8').decode(relsEntry.data);
    const cleaned = relsXml
      .replace(/<Relationship\b[^>]*Target="(?:\/?word\/)?comments(?:Extended)?\.xml"[^>]*\/?>(?:\s*<\/Relationship>)?/gi, '')
      .replace(/<Relationship\b[^>]*Type="[^"]*\/comments(?:Extended)?"[^>]*\/?>(?:\s*<\/Relationship>)?/gi, '');
    if (cleaned !== relsXml) relsEntry.data = new TextEncoder().encode(cleaned);
  }
  const ctEntry = entries.find((e) => e.name === '[Content_Types].xml');
  if (ctEntry) {
    const ctXml = new TextDecoder('utf-8').decode(ctEntry.data);
    const cleanedCt = ctXml.replace(/<Override\b[^>]*PartName="\/word\/comments(?:Extended)?\.xml"[^>]*\/?>/gi, '');
    if (cleanedCt !== ctXml) ctEntry.data = new TextEncoder().encode(cleanedCt);
  }
}

const PKG_RELS_NS = 'http://schemas.openxmlformats.org/package/2006/relationships';
const OFFICE_DOC_REL = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument';

/** Word requires `_rels/.rels` pointing to the main document part; minimal fixtures may omit it. */
function ensurePackageRels(entries: ZipWriteEntry[], mainPath = 'word/document.xml'): void {
  const found = entries.find((entry) => entry.name === '_rels/.rels');
  const existing = found ? new TextDecoder('utf-8').decode(found.data) : '';
  if (existing.includes(OFFICE_DOC_REL) || existing.includes('relationships/officeDocument')) return;
  const target = mainPath.replace(/^\/+/, '');
  replaceEntry(
    entries,
    '_rels/.rels',
    `${XML_DECL}<Relationships xmlns="${PKG_RELS_NS}"><Relationship Id="rId1" Type="${OFFICE_DOC_REL}" Target="${escapeXml(target)}"/></Relationships>`,
  );
}

const CT_NS = 'http://schemas.openxmlformats.org/package/2006/content-types';
const PART_TYPES: Array<[string, string]> = [
  ['/word/styles.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml'],
  ['/word/numbering.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml'],
  ['/word/settings.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml'],
  ['/word/comments.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.comments+xml'],
  ['/word/commentsExtended.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.commentsExtended+xml'],
  ['/word/footnotes.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.footnotes+xml'],
  ['/word/endnotes.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.endnotes+xml'],
  ['/word/theme/theme1.xml', 'application/vnd.openxmlformats-officedocument.theme+xml'],
];

/** A minimal docx (or synthetic fixture) can arrive with empty/absent content types; Word rejects that. */
function ensureContentTypes(entries: ZipWriteEntry[], mainPath = 'word/document.xml'): void {
  const found = entries.find((entry) => entry.name === '[Content_Types].xml');
  let xml = found ? new TextDecoder('utf-8').decode(found.data) : '';
  if (!xml.includes('<Types')) xml = `<Types xmlns="${CT_NS}"></Types>`;
  const add = (fragment: string, marker: string): void => {
    if (xml.includes(marker)) return;
    if (xml.includes('</Types>')) xml = xml.replace('</Types>', `${fragment}</Types>`);
    else xml = xml.replace(/<Types([^>]*)\/>/, `<Types$1>${fragment}</Types>`);
  };
  add('<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>', 'Extension="rels"');
  add('<Default Extension="xml" ContentType="application/xml"/>', 'Extension="xml"');
  const mainPart = mainPath.startsWith('/') ? mainPath : `/${mainPath}`;
  add(`<Override PartName="${escapeXml(mainPart)}" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>`, `PartName="${escapeXml(mainPart)}"`);
  for (const [partName, contentType] of PART_TYPES) {
    if (!entries.some((entry) => `/${entry.name}` === partName)) continue;
    add(`<Override PartName="${escapeXml(partName)}" ContentType="${escapeXml(contentType)}"/>`, `PartName="${escapeXml(partName)}"`);
  }
  for (const entry of entries) {
    const partName = `/${entry.name}`;
    const escapedPart = escapeXml(partName);
    if (/^\/word\/header\d+\.xml$/i.test(partName)) {
      add(`<Override PartName="${escapedPart}" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>`, `PartName="${escapedPart}"`);
    } else if (/^\/word\/footer\d+\.xml$/i.test(partName)) {
      add(`<Override PartName="${escapedPart}" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>`, `PartName="${escapedPart}"`);
    } else if (/^\/word\/diagrams\/data\d+\.xml$/i.test(partName)) {
      add(`<Override PartName="${escapedPart}" ContentType="application/vnd.openxmlformats-officedocument.drawingml.diagramData+xml"/>`, `PartName="${escapedPart}"`);
    } else if (/^\/word\/diagrams\/layout\d+\.xml$/i.test(partName)) {
      add(`<Override PartName="${escapedPart}" ContentType="application/vnd.openxmlformats-officedocument.drawingml.diagramLayout+xml"/>`, `PartName="${escapedPart}"`);
    } else if (/^\/word\/ink\/ink\d+\.xml$/i.test(partName)) {
      add(`<Override PartName="${escapedPart}" ContentType="application/inkml+xml"/>`, `PartName="${escapedPart}"`);
    } else if (/^\/word\/theme\/[^/]+\.xml$/i.test(partName)) {
      add(`<Override PartName="${escapedPart}" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>`, `PartName="${escapedPart}"`);
    }
  }
  replaceBinary(entries, '[Content_Types].xml', new TextEncoder().encode(xml));
}

function replaceBinary(entries: ZipWriteEntry[], name: string, data: Uint8Array): void {
  const found = entries.find((entry) => entry.name === name);
  if (found) found.data = data;
  else entries.push({ name, data });
}

function toEntries(zip: Awaited<ReturnType<typeof readZip>>): ZipWriteEntry[] {
  return zip.order.map((name) => ({ name, data: zip.entries.get(name) ?? new Uint8Array() }));
}

function replaceEntry(entries: ZipWriteEntry[], name: string, xml: string): void {
  const data = new TextEncoder().encode(xml);
  const found = entries.find((entry) => entry.name === name);
  if (found) found.data = data;
  else entries.push({ name, data });
}
