import { attr, descendants, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import { findZipEntry } from '../binary/zip';
import type { WordDocument } from './types';
import { ensureContentTypeXml, insertRelationshipXml } from './word-ooxml-util';

export interface WordComment {
  id: number;
  parentId: number | null;
  author: string;
  initials: string;
  date: string;
  text: string;
  resolved: boolean;
  paragraphIndex: number;
  paraId?: string;
}

const COMMENTS_NS = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main';
const W14_NS = 'http://schemas.microsoft.com/office/word/2010/wordml';

export function parseWordComments(entries: Map<string, Uint8Array>, document: WordDocument): WordComment[] {
  const entry = findZipEntry(entries, 'word/comments.xml');
  if (!entry) return [];
  const root = parseXml(new TextDecoder('utf-8').decode(entry.data));
  const paragraphs = findChild(root, 'w:comments') ?? root;
  const anchors = anchorMap(document);
  const extEntry = findZipEntry(entries, 'word/commentsExtended.xml');
  const extended = parseExtended(extEntry?.data);
  const parentByPara = new Map<string, string>();
  const doneByPara = new Map<string, boolean>();
  for (const node of extended) {
    const paraId = attr(node, 'w15:paraId') ?? attr(node, 'w14:paraId');
    const parent = attr(node, 'w15:paraIdParent') ?? attr(node, 'w14:paraIdParent');
    if (paraId && parent) parentByPara.set(paraId, parent);
    if (paraId) doneByPara.set(paraId, attr(node, 'w15:done') === '1' || attr(node, 'w14:done') === '1');
  }

  const byPara = new Map<string, number>();
  const comments: WordComment[] = [];
  for (const node of findChildren(paragraphs, 'w:comment')) {
    const id = Number(attr(node, 'w:id') ?? '-1');
    if (!Number.isFinite(id) || id < 0) continue;
    const paragraphNodes = findChildren(node, 'w:p');
    const last = paragraphNodes[paragraphNodes.length - 1];
    const paraId = last?.attrs['w14:paraId'] ?? last?.attrs['w15:paraId'];
    if (paraId) byPara.set(paraId, id);
    const text = paragraphNodes.map((paragraph) => visibleCommentText(paragraph)).join('\n').trim();
    comments.push({
      id,
      parentId: null,
      author: attr(node, 'w:author') ?? '',
      initials: attr(node, 'w:initials') ?? '',
      date: attr(node, 'w:date') ?? '',
      text,
      resolved: paraId ? doneByPara.get(paraId) === true : false,
      paragraphIndex: anchors.get(String(id)) ?? -1,
      paraId,
    });
  }
  for (const comment of comments) {
    if (!comment.paraId) continue;
    const parentPara = parentByPara.get(comment.paraId);
    if (parentPara && byPara.has(parentPara)) comment.parentId = byPara.get(parentPara)!;
  }
  for (const comment of comments) {
    if (comment.parentId === null) continue;
    const parent = comments.find((item) => item.id === comment.parentId);
    if (parent && comment.paragraphIndex < 0 && parent.paragraphIndex >= 0) {
      comment.paragraphIndex = parent.paragraphIndex;
    }
  }
  return comments;
}

export function parseExtended(bytes: Uint8Array | undefined): XmlNode[] {
  if (!bytes) return [];
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  return findChildren(root, 'w15:commentsEx').length
    ? findChildren(findChild(root, 'w15:commentsEx'), 'w15:commentEx')
    : findChildren(root, 'w15:commentEx');
}

function anchorMap(document: WordDocument): Map<string, number> {
  const map = new Map<string, number>();
  const scanNode = (xmlNode: XmlNode | undefined, blockIndex: number): void => {
    if (!xmlNode) return;
    for (const node of descendants(xmlNode, 'w:commentRangeStart')) {
      const id = attr(node, 'w:id');
      if (id !== undefined && !map.has(id)) map.set(id, blockIndex);
    }
  };
  document.blocks.forEach((block, index) => {
    if (block.kind === 'paragraph') {
      scanNode(block.paragraph.xmlNode, index);
    } else {
      scanNode(block.xmlNode, index);
    }
  });
  return map;
}

export function createComment(
  comments: WordComment[], input: { author: string; initials: string; text: string; paragraphIndex: number },
  now = new Date(),
): WordComment {
  const id = comments.reduce((max, comment) => Math.max(max, comment.id), -1) + 1;
  const paraId = randomParaId();
  const comment: WordComment = {
    id,
    parentId: null,
    author: input.author,
    initials: input.initials,
    date: now.toISOString(),
    text: input.text,
    resolved: false,
    paragraphIndex: input.paragraphIndex,
    paraId,
  };
  comments.push(comment);
  return comment;
}

export function replyToComment(
  comments: WordComment[], parent: WordComment, input: { author: string; initials: string; text: string },
  now = new Date(),
): WordComment {
  const id = comments.reduce((max, comment) => Math.max(max, comment.id), -1) + 1;
  const reply: WordComment = {
    id,
    parentId: parent.id,
    author: input.author,
    initials: input.initials,
    date: now.toISOString(),
    text: input.text,
    resolved: parent.resolved,
    paragraphIndex: parent.paragraphIndex,
    paraId: randomParaId(),
  };
  comments.push(reply);
  return reply;
}

function collectThreadIds(comments: WordComment[], rootId: number): Set<number> {
  const ids = new Set<number>([rootId]);
  let expanded = true;
  while (expanded) {
    expanded = false;
    for (const c of comments) {
      if (c.parentId !== null && ids.has(c.parentId) && !ids.has(c.id)) {
        ids.add(c.id);
        expanded = true;
      }
    }
  }
  return ids;
}

export function setResolved(comments: WordComment[], id: number, resolved: boolean): void {
  const target = comments.find((comment) => comment.id === id);
  if (!target) return;
  const targetIds = collectThreadIds(comments, id);
  for (const comment of comments) {
    if (targetIds.has(comment.id)) comment.resolved = resolved;
  }
}

export function deleteThread(comments: WordComment[], id: number): number[] {
  const removed: number[] = [];
  const root = comments.find((comment) => comment.id === id);
  if (!root) return removed;
  const targetIds = collectThreadIds(comments, id);
  for (let index = comments.length - 1; index >= 0; index--) {
    const comment = comments[index];
    if (targetIds.has(comment.id)) {
      removed.push(comment.id);
      comments.splice(index, 1);
    }
  }
  return removed;
}

export function threadOf(comments: WordComment[]): Array<{ root: WordComment; replies: WordComment[] }> {
  const ids = new Set(comments.map((c) => c.id));
  return comments
    .filter((comment) => comment.parentId === null || !ids.has(comment.parentId))
    .sort((a, b) => a.paragraphIndex - b.paragraphIndex || a.id - b.id)
    .map((root) => {
      const descendantsIds = collectThreadIds(comments, root.id);
      descendantsIds.delete(root.id);
      return {
        root,
        replies: comments.filter((comment) => descendantsIds.has(comment.id)).sort((a, b) => a.id - b.id),
      };
    });
}

export function buildCommentsXml(comments: WordComment[]): string {
  const parts = comments.map((comment) => {
    if (!comment.paraId) comment.paraId = randomParaId();
    const lines = comment.text.split(/\r?\n/);
    const paragraphs = lines.map((line, lineIdx) => {
      const paraId = lineIdx === lines.length - 1 ? comment.paraId! : randomParaId();
      return `<w:p w14:paraId="${escapeXml(paraId)}"><w:r><w:t xml:space="preserve">${escapeXml(line)}</w:t></w:r></w:p>`;
    });
    return `<w:comment w:id="${comment.id}" w:author="${escapeXml(comment.author)}" w:initials="${escapeXml(comment.initials)}" w:date="${escapeXml(comment.date)}">${paragraphs.join('')}</w:comment>`;
  });
  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>`
    + `<w:comments xmlns:w="${COMMENTS_NS}" xmlns:w14="${W14_NS}">${parts.join('')}</w:comments>`;
}

export function buildCommentsExtendedXml(comments: WordComment[]): string {
  const parts = comments.filter((comment) => comment.paraId).map((comment) => {
    const parentPara = comment.parentId === null
      ? null
      : comments.find((item) => item.id === comment.parentId)?.paraId;
    const parent = parentPara ? ` w15:paraIdParent="${escapeXml(parentPara)}"` : '';
    const done = comment.resolved ? ' w15:done="1"' : '';
    return `<w15:commentEx w15:paraId="${escapeXml(comment.paraId!)}"${parent}${done}/>`;
  });
  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>`
    + `<w15:commentsEx xmlns:w15="http://schemas.microsoft.com/office/word/2012/wordml">${parts.join('')}</w15:commentsEx>`;
}

/** Insert commentRangeStart/End + reference into the anchored paragraph (including table cells). */
export function applyCommentAnchor(document: WordDocument, comment: WordComment): void {
  if (comment.parentId !== null) return;
  const block = document.blocks[comment.paragraphIndex];
  let paragraph: XmlNode | undefined;
  if (block?.kind === 'paragraph') paragraph = block.paragraph.xmlNode;
  else if (block?.kind === 'table') paragraph = block.rows.flat(2).find((p) => p.xmlNode)?.xmlNode;
  if (!paragraph) return;
  const id = String(comment.id);
  const already = descendants(paragraph, 'w:commentRangeStart').some((node) => attr(node, 'w:id') === id);
  if (already) return;
  const insertAt = paragraph.children.findIndex((child) => child.name !== 'w:pPr');
  const start: XmlNode = { name: 'w:commentRangeStart', attrs: { 'w:id': id }, text: '', children: [] };
  if (insertAt < 0) paragraph.children.push(start);
  else paragraph.children.splice(insertAt, 0, start);
  const end: XmlNode = { name: 'w:commentRangeEnd', attrs: { 'w:id': id }, text: '', children: [] };
  const reference: XmlNode = {
    name: 'w:r', attrs: {}, text: '', children: [
      { name: 'w:commentReference', attrs: { 'w:id': id }, text: '', children: [] },
    ],
  };
  paragraph.children.push(end, reference);
}

/** Remove all anchors/references belonging to a deleted thread. */
export function removeCommentAnchors(document: WordDocument, ids: number[]): void {
  const idSet = new Set(ids.map(String));
  for (const block of document.blocks) {
    if (block.kind === 'paragraph' && block.paragraph.xmlNode) {
      stripAnchors(block.paragraph.xmlNode, idSet);
    } else if (block.kind === 'table' && block.xmlNode) {
      stripAnchors(block.xmlNode, idSet);
    }
  }
  if (document.xmlRoot) {
    const body = findChild(document.xmlRoot, 'w:body');
    if (body) stripAnchors(body, idSet);
  }
}

function stripAnchors(node: XmlNode, ids: Set<string>): void {
  node.children = node.children.filter((child) => {
    if ((child.name === 'w:commentRangeStart' || child.name === 'w:commentRangeEnd' || child.name === 'w:commentReference')) {
      const id = attr(child, 'w:id');
      if (id !== undefined && ids.has(id)) return false;
    }
    if (child.name === 'w:r') {
      child.children = child.children.filter((c) => !(c.name === 'w:commentReference' && ids.has(attr(c, 'w:id') ?? '')));
      return child.children.some((c) => c.name !== 'w:rPr');
    }
    stripAnchors(child, ids);
    return true;
  });
}

/** Ensure comments/commentsExtended parts, relationships and content types exist. */
export function buildCommentsParts(comments: WordComment[]): Array<{ name: string; data: string }> {
  return [
    { name: 'word/comments.xml', data: buildCommentsXml(comments) },
    { name: 'word/commentsExtended.xml', data: buildCommentsExtendedXml(comments) },
  ];
}

export function ensureCommentsRelationships(entries: Map<string, Uint8Array>, writer: (name: string, data: string) => void): void {
  const relsBytes = findZipEntry(entries, 'word/_rels/document.xml.rels')?.data;
  let rels = relsBytes ? new TextDecoder('utf-8').decode(relsBytes) : '';
  if (!rels.includes('comments.xml')) {
    rels = insertRelationshipXml(rels, 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/comments', 'comments.xml', { id: 'rIdComments' }).xml;
  }
  if (!rels.includes('commentsExtended.xml')) {
    rels = insertRelationshipXml(rels, 'http://schemas.microsoft.com/office/2011/relationships/commentsExtended', 'commentsExtended.xml', { id: 'rIdCommentsExtended' }).xml;
  }
  writer('word/_rels/document.xml.rels', rels);
  const typesBytes = findZipEntry(entries, '[Content_Types].xml')?.data;
  if (typesBytes) {
    let types = new TextDecoder('utf-8').decode(typesBytes);
    types = ensureContentTypeXml(types, 'Override', '/word/comments.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.comments+xml');
    types = ensureContentTypeXml(types, 'Override', '/word/commentsExtended.xml', 'application/vnd.openxmlformats-officedocument.wordprocessingml.commentsExtended+xml');
    writer('[Content_Types].xml', types);
  }
}

export function escapeXml(value: string): string {
  return value
    .replace(/[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/g, '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function visibleCommentText(node: XmlNode): string {
  if (node.name === 'w:del' || node.name === 'w:delText' || node.name === 'w:instrText') return '';
  if (node.name === 'mc:AlternateContent') {
    const choice = node.children.find((child) => child.name === 'mc:Choice');
    const chosen = choice ?? node.children.find((child) => child.name === 'mc:Fallback');
    return chosen ? visibleCommentText(chosen) : '';
  }
  if (node.name === 'w:br' || node.name === 'w:cr') return '\n';
  if (node.name === 'w:tab') return '\t';
  if (node.name === 'w:t') return node.text ?? '';
  let out = '';
  for (const child of node.children) {
    out += visibleCommentText(child);
  }
  return out;
}

function randomParaId(): string {
  return Math.floor(Math.random() * 0xffffffff).toString(16).padStart(8, '0').toUpperCase();
}
