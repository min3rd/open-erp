import { attr, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import type { ExcelCommentReply, ExcelCommentThread, ExcelSheet } from './types';

const THREADED_NS = 'http://schemas.microsoft.com/office/spreadsheetml/2018/threadedcomments';
const THREADED_CONTENT_TYPE = 'application/vnd.ms-excel.threadedcomments+xml';
const THREADED_REL = 'http://schemas.microsoft.com/office/2017/10/relationships/threadedComment';
const PERSONS_CONTENT_TYPE = 'application/vnd.openxmlformats-officedocument.spreadsheetml.persons+xml';
const PERSONS_REL = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/person';
const XML_DECL = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';

const decoder = new TextDecoder('utf-8');
const encoder = new TextEncoder();

function read(bytes: Uint8Array | undefined): string {
  return bytes ? decoder.decode(bytes) : '';
}

function sheetRelsPath(sheetPath: string): string {
  const slash = sheetPath.lastIndexOf('/');
  return `${sheetPath.slice(0, slash)}/_rels/${sheetPath.slice(slash + 1)}.rels`;
}

function resolveTarget(basePart: string, target: string): string {
  if (target.startsWith('/')) return target.slice(1);
  const base = basePart.slice(0, basePart.lastIndexOf('/')).split('/');
  for (const segment of target.split('/')) {
    if (segment === '..') base.pop();
    else if (segment !== '.') base.push(segment);
  }
  return base.join('/');
}

function relativeTarget(basePart: string, target: string): string {
  const base = basePart.slice(0, basePart.lastIndexOf('/')).split('/');
  const parts = target.split('/');
  let common = 0;
  while (common < base.length && common < parts.length && base[common] === parts[common]) common++;
  return `${'../'.repeat(base.length - common)}${parts.slice(common).join('/')}`;
}

function relId(rels: string, type: string): string | null {
  const match = new RegExp(`<Relationship[^>]*Id="([^"]+)"[^>]*Type="${type.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}"`).exec(rels)
    ?? new RegExp(`<Relationship[^>]*Type="${type.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}"[^>]*Id="([^"]+)"`).exec(rels);
  return match ? match[1] : null;
}

function relTarget(rels: string, type: string): string | null {
  const escaped = type.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const match = new RegExp(`<Relationship[^>]*Target="([^"]+)"[^>]*Type="${escaped}"`).exec(rels)
    ?? new RegExp(`<Relationship[^>]*Type="${escaped}"[^>]*Target="([^"]+)"`).exec(rels);
  return match ? match[1] : null;
}

function personsPath(entries: Map<string, Uint8Array>): string {
  const rels = read(entries.get('xl/_rels/workbook.xml.rels'));
  const target = relTarget(rels, PERSONS_REL);
  return target ? resolveTarget('xl/workbook.xml', target) : 'xl/persons/person.xml';
}

function personNames(entries: Map<string, Uint8Array>): Map<string, string> {
  const names = new Map<string, string>();
  const raw = read(entries.get(personsPath(entries)));
  if (!raw) return names;
  for (const person of findChildren(findChild(parseXml(raw), 'personList'), 'person')) {
    const id = attr(person, 'id');
    if (id) names.set(id, attr(person, 'displayName') ?? 'Author');
  }
  return names;
}

function threadFilePath(entries: Map<string, Uint8Array>, sheetPath: string): string | null {
  const rels = read(entries.get(sheetRelsPath(sheetPath)));
  const target = relTarget(rels, THREADED_REL);
  return target ? resolveTarget(sheetPath, target) : null;
}

/** Parses `xl/threadedComments/*.xml` and resolves author names from `xl/persons/person.xml`. */
export function parseSheetThreads(entries: Map<string, Uint8Array>, sheetPath: string | undefined): Map<string, ExcelCommentThread> {
  const result = new Map<string, ExcelCommentThread>();
  if (!sheetPath) return result;
  const file = threadFilePath(entries, sheetPath);
  if (!file) return result;
  const bytes = entries.get(file);
  if (!bytes) return result;
  const root = parseXml(read(bytes));
  const container = findChild(root, 'ThreadedComments') ?? root;
  const persons = personNames(entries);

  const nodes = findChildren(container, 'threadedComment');
  const roots = new Map<string, ExcelCommentThread>();
  const replies: Array<{ parentId: string; reply: ExcelCommentReply }> = [];
  for (const node of nodes) {
    const ref = attr(node, 'ref');
    const id = attr(node, 'id');
    if (!ref) continue;
    const personId = attr(node, 'personId') ?? '';
    const text = textOf(findChild(node, 'text'));
    const parentId = attr(node, 'parentId');
    if (parentId) {
      replies.push({ parentId, reply: { authorId: personId, author: persons.get(personId) ?? 'Author', date: attr(node, 'dT'), text, id } });
      continue;
    }
    const thread: ExcelCommentThread = {
      ref,
      authorId: personId,
      author: persons.get(personId) ?? attr(node, 'author') ?? 'Author',
      date: attr(node, 'dT'),
      text,
      resolved: attr(node, 'resolved') === '1' || attr(node, 'done') === '1',
      replies: [],
    };
    roots.set(id ?? ref, thread);
    result.set(ref, thread);
  }
  for (const { parentId, reply } of replies) {
    const parent = roots.get(parentId);
    if (parent) parent.replies?.push(reply);
  }
  return result;
}

/** Writes threaded comments for one sheet plus the shared persons part and package relationships. */
export function writeSheetThreads(entries: Map<string, Uint8Array>, sheet: ExcelSheet): void {
  if (!sheet.path) return;
  const threads = [...(sheet.threads ?? new Map()).values()];
  const relsPath = sheetRelsPath(sheet.path);
  let rels = read(entries.get(relsPath)) || `${XML_DECL}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"></Relationships>`;
  const existingId = relId(rels, THREADED_REL);
  const existingFile = threadFilePath(entries, sheet.path);
  if (!threads.length) {
    if (existingId) rels = rels.replace(new RegExp(`<Relationship[^>]*Id="${existingId}"[^>]*/>`), '');
    if (existingFile) entries.delete(existingFile);
    entries.set(relsPath, encoder.encode(rels));
    return;
  }

  const id = existingId ?? 'rIdThreadedComments';
  const file = existingFile ?? `xl/threadedComments/threadedComment${sheetNumber(sheet.path)}.xml`;
  const personIds = new Map<string, string>();
  const personList: Array<{ id: string; name: string }> = [];
  const personFor = (name: string, id?: string): string => {
    const key = `${id ?? ''}|${name}`;
    const found = personIds.get(key);
    if (found) return found;
    const personId = id || newGuid();
    personIds.set(key, personId);
    personList.push({ id: personId, name });
    return personId;
  };

  const nodes: string[] = [];
  for (const thread of threads) {
    const rootId = newGuid();
    const personId = personFor(thread.author, thread.authorId);
    const attrs = [`ref="${thread.ref}"`, `dT="${escapeXml(thread.date ?? new Date().toISOString())}"`, `personId="${personId}"`, `id="${rootId}"`];
    if (thread.resolved) attrs.push('resolved="1"');
    nodes.push(`<threadedComment ${attrs.join(' ')}><text>${escapeXml(thread.text)}</text></threadedComment>`);
    for (const reply of thread.replies ?? []) {
      const replyPerson = personFor(reply.author, reply.authorId);
      nodes.push(`<threadedComment ref="${thread.ref}" dT="${escapeXml(reply.date ?? new Date().toISOString())}" personId="${replyPerson}" id="${reply.id || newGuid()}" parentId="${rootId}"><text>${escapeXml(reply.text)}</text></threadedComment>`);
    }
  }

  entries.set(file, encoder.encode(`${XML_DECL}<ThreadedComments xmlns="${THREADED_NS}">${nodes.join('')}</ThreadedComments>`));
  if (!existingId) {
    rels = rels.replace('</Relationships>', `<Relationship Id="${id}" Type="${THREADED_REL}" Target="${relativeTarget(sheet.path, file)}"/></Relationships>`);
  }
  entries.set(relsPath, encoder.encode(rels));

  writePersons(entries, personList);
  ensureThreadContentTypes(entries, file);
}

/** Adds a reply to the thread anchored at `ref`; returns the updated thread. */
export function addThreadReply(sheet: ExcelSheet, ref: string, author: string, text: string): ExcelCommentThread | null {
  const clean = text.trim();
  if (!clean) return sheet.threads?.get(ref) ?? null;
  if (!sheet.threads) sheet.threads = new Map();
  let thread = sheet.threads.get(ref);
  if (!thread) {
    thread = { ref, author, authorId: newGuid(), date: new Date().toISOString(), text: clean, replies: [] };
    sheet.threads.set(ref, thread);
    return thread;
  }
  thread.replies ??= [];
  thread.replies.push({ author, authorId: newGuid(), date: new Date().toISOString(), text: clean, id: newGuid() });
  return thread;
}

export function setThreadResolved(sheet: ExcelSheet, ref: string, resolved: boolean): boolean {
  const thread = sheet.threads?.get(ref);
  if (!thread) return false;
  thread.resolved = resolved;
  return true;
}

export function deleteThread(sheet: ExcelSheet, ref: string): boolean {
  return sheet.threads?.delete(ref) ?? false;
}

/** Every thread across the workbook with its owning sheet index and total reply count. */
export function workbookThreads(doc: { sheets: ExcelSheet[] }): Array<{ sheetIndex: number; sheetName: string; thread: ExcelCommentThread; count: number }> {
  const out: Array<{ sheetIndex: number; sheetName: string; thread: ExcelCommentThread; count: number }> = [];
  doc.sheets.forEach((sheet, sheetIndex) => {
    for (const thread of sheet.threads?.values() ?? []) {
      out.push({ sheetIndex, sheetName: sheet.name, thread, count: 1 + (thread.replies?.length ?? 0) });
    }
  });
  return out.sort((a, b) => a.sheetIndex - b.sheetIndex || a.thread.ref.localeCompare(b.thread.ref));
}

function sheetNumber(sheetPath: string): string {
  const match = /sheet(\d+)\.xml$/i.exec(sheetPath);
  return match ? match[1] : sheetPath.replace(/[^a-z0-9]/gi, '');
}

function writePersons(entries: Map<string, Uint8Array>, people: Array<{ id: string; name: string }>): void {
  if (!people.length) return;
  const path = personsPath(entries);
  const existing = read(entries.get(path));
  const merged = new Map<string, string>();
  if (existing) {
    for (const person of findChildren(findChild(parseXml(existing), 'personList'), 'person')) {
      const id = attr(person, 'id');
      if (id) merged.set(id, attr(person, 'displayName') ?? 'Author');
    }
  }
  for (const person of people) merged.set(person.id, person.name);
  const xml = `${XML_DECL}<personList xmlns="${THREADED_NS}">${[...merged].map(([id, name]) => `<person displayName="${escapeXml(name)}" id="${id}"/>`).join('')}</personList>`;
  entries.set(path, encoder.encode(xml));

  let rels = read(entries.get('xl/_rels/workbook.xml.rels'));
  if (!rels) return;
  if (!relId(rels, PERSONS_REL)) {
    rels = rels.replace('</Relationships>', `<Relationship Id="rIdPersons" Type="${PERSONS_REL}" Target="${relativeTarget('xl/workbook.xml', path)}"/></Relationships>`);
    entries.set('xl/_rels/workbook.xml.rels', encoder.encode(rels));
  }
}

function ensureThreadContentTypes(entries: Map<string, Uint8Array>, file: string): void {
  let types = read(entries.get('[Content_Types].xml')) || `${XML_DECL}<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"></Types>`;
  const override = `<Override PartName="/${file}" ContentType="${THREADED_CONTENT_TYPE}"/>`;
  if (!types.includes(`PartName="/${file}"`)) types = types.replace('</Types>', `${override}</Types>`);
  const persons = personsPath(entries);
  if (!types.includes(`PartName="/${persons}"`)) {
    types = types.replace('</Types>', `<Override PartName="/${persons}" ContentType="${PERSONS_CONTENT_TYPE}"/></Types>`);
  }
  entries.set('[Content_Types].xml', encoder.encode(types));
}

function newGuid(): string {
  const cryptoApi = (globalThis as { crypto?: { randomUUID?: () => string } }).crypto;
  if (cryptoApi?.randomUUID) return `{${cryptoApi.randomUUID()}}`;
  const bytes = new Uint8Array(16);
  for (let i = 0; i < 16; i++) bytes[i] = Math.floor(Math.random() * 256);
  const hex = [...bytes].map((b) => b.toString(16).padStart(2, '0')).join('');
  return `{${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}}`;
}

function escapeXml(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}
