import { attr, descendants, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import type { WordBlock, WordDocument, WordParagraph } from './types';

export type RevisionType = 'insert' | 'delete' | 'format';

export interface Revision {
  id: number;
  type: RevisionType;
  author: string;
  date: string;
  text: string;
  paragraphIndex: number;
}

interface Located {
  node: XmlNode;
  parent: XmlNode;
  paragraphIndex: number;
  paragraph: WordParagraph;
}

const FORMAT_NODES = new Set(['w:rPrChange', 'w:pPrChange']);

function forEachDocumentParagraph(
  blocks: WordBlock[],
  visit: (paragraph: WordParagraph, blockIndex: number) => void,
): void {
  const walkNested = (items: WordDocument['blocks'][number] extends never ? never : import('./types').WordNestedTable[] | undefined, blockIndex: number): void => {
    for (const nested of items ?? []) {
      for (const subRow of nested.rows) {
        for (const subCell of subRow) {
          for (const paragraph of subCell) visit(paragraph, blockIndex);
        }
      }
      walkNested(nested.nested, blockIndex);
    }
  };
  blocks.forEach((block, blockIndex) => {
    if (block.kind === 'paragraph') {
      visit(block.paragraph, blockIndex);
    } else if (block.kind === 'table') {
      for (const row of block.rows) {
        for (const cell of row) {
          for (const paragraph of cell) visit(paragraph, blockIndex);
        }
      }
      walkNested(block.nested, blockIndex);
    }
  });
}

let nextRevisionSeq = 1000;

function collectUsedRevisionIds(root: XmlNode): Set<number> {
  const used = new Set<number>();
  walk(root, (n) => {
    if (n.name === 'w:ins' || n.name === 'w:del' || FORMAT_NODES.has(n.name)) {
      const id = Number(attr(n, 'w:id') ?? Number.NaN);
      if (Number.isFinite(id)) used.add(id);
    }
  });
  return used;
}

function allocateRevisionId(used: Set<number>, requested?: number): number {
  if (requested !== undefined) {
    let candidate = requested;
    while (used.has(candidate)) candidate++;
    used.add(candidate);
    return candidate;
  }
  let maxUsed = 0;
  for (const id of used) {
    if (id > maxUsed) maxUsed = id;
  }
  if (nextRevisionSeq <= maxUsed) nextRevisionSeq = maxUsed + 1;
  while (used.has(nextRevisionSeq)) nextRevisionSeq++;
  const id = nextRevisionSeq++;
  used.add(id);
  return id;
}

export function listRevisions(document: WordDocument, root: XmlNode | undefined = document.xmlRoot): Revision[] {
  if (!root) return [];
  const revisions: Revision[] = [];
  let fallbackId = -1;
  forEachDocumentParagraph(document.blocks, (paragraph, paragraphIndex) => {
    if (!paragraph.xmlNode) return;
    walk(paragraph.xmlNode, (node, parent, grandparent) => {
      if (node.name !== 'w:ins' && node.name !== 'w:del' && !FORMAT_NODES.has(node.name)) return;
      const rawId = attr(node, 'w:id');
      const id = rawId !== undefined ? Number(rawId) : fallbackId--;
      const type: RevisionType = node.name === 'w:ins' ? 'insert'
        : node.name === 'w:del' ? 'delete' : 'format';
      const text = type === 'format'
        ? textOf(grandparent ?? parent)
        : descendants(node, node.name === 'w:del' ? 'w:delText' : 'w:t').map((item) => item.text).join('');
      revisions.push({
        id,
        type,
        author: attr(node, 'w:author') ?? '',
        date: attr(node, 'w:date') ?? '',
        text: type === 'format' ? textOf(grandparent ?? parent).slice(0, 80) : text,
        paragraphIndex,
      });
    });
  });
  return revisions;
}

export function acceptRevision(document: WordDocument, id: number): boolean {
  const located = locate(document, id);
  if (!located) return false;
  const { node, parent, paragraph } = located;
  if (node.name === 'w:ins') {
    unwrap(node, parent);
    syncParagraphModel(paragraph, document);
  } else if (node.name === 'w:del') {
    remove(node, parent);
    syncParagraphModel(paragraph, document);
  } else {
    remove(node, parent);
    syncParagraphModel(paragraph, document);
  }
  return true;
}

export function rejectRevision(document: WordDocument, id: number): boolean {
  const located = locate(document, id);
  if (!located) return false;
  const { node, parent, paragraph } = located;
  if (node.name === 'w:ins') {
    remove(node, parent);
    syncParagraphModel(paragraph, document);
  } else if (node.name === 'w:del') {
    unwrapDeleted(node, parent);
    syncParagraphModel(paragraph, document);
  } else {
    restoreFormat(node, parent);
    syncParagraphModel(paragraph, document);
  }
  return true;
}

function resolveDocumentHyperlinkMap(document?: WordDocument): Map<string, string> {
  const map = new Map<string, string>();
  const entries = document?.packageEntries;
  if (!entries) return map;
  const mainPath = document?.mainDocumentPath ?? 'word/document.xml';
  const slash = mainPath.lastIndexOf('/');
  const relsPath = slash >= 0
    ? `${mainPath.slice(0, slash)}/_rels/${mainPath.slice(slash + 1)}.rels`
    : `_rels/${mainPath}.rels`;
  const bytes = entries.get(relsPath) ?? entries.get('word/_rels/document.xml.rels');
  if (!bytes) return map;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  for (const rel of descendants(root, 'Relationship')) {
    const id = attr(rel, 'Id');
    const target = attr(rel, 'Target');
    if (id && target) map.set(id, target);
  }
  return map;
}

/**
 * Re-read paragraph properties and run formatting from XML after a revision is accepted or
 * rejected, so alignment/indent/spacing/style/shading/run styles/hyperlinks/non-text runs stay in place.
 */
export function syncParagraphModel(paragraph: WordParagraph, document?: WordDocument): void {
  if (!paragraph.xmlNode) return;
  const pPr = findChild(paragraph.xmlNode, 'w:pPr');
  const style = attr(findChild(pPr, 'w:pStyle'), 'w:val');
  const headingMatch = style ? /heading\s*([1-6])/i.exec(style) : null;
  paragraph.style = style ?? undefined;
  paragraph.headingLevel = headingMatch ? Number(headingMatch[1]) : undefined;
  const jc = attr(findChild(pPr, 'w:jc'), 'w:val');
  paragraph.align = jc === 'both' ? 'justify' : jc === 'center' ? 'center' : jc === 'right' ? 'right' : 'left';
  paragraph.indent = Number(attr(findChild(pPr, 'w:ind'), 'w:left') ?? 0) || undefined;
  const line = Number(attr(findChild(pPr, 'w:spacing'), 'w:line') ?? 0);
  paragraph.lineSpacing = line > 0 ? line / 240 : undefined;
  const shadingFill = attr(findChild(pPr, 'w:shd'), 'w:fill');
  paragraph.shading = shadingFill ? `#${shadingFill}` : undefined;
  paragraph.borders = Boolean(findChild(pPr, 'w:pBdr')) || undefined;
  if (!findChild(pPr, 'w:numPr')) paragraph.listType = undefined;

  const isNonText = (run: WordParagraph['runs'][number]): boolean => Boolean(
    run.imagePath || run.videoUrl || run.pageBreak || run.columnBreak || run.noteRef
    || run.equation || run.chart || run.textBox || run.smartArt || run.group,
  );
  const relLinks = resolveDocumentHyperlinkMap(document);
  const existingRunByNode = new Map<XmlNode, WordParagraph['runs'][number]>();
  const remainingNonText: WordParagraph['runs'] = [];
  for (const run of paragraph.runs) {
    if (run.xmlNode) existingRunByNode.set(run.xmlNode, run);
    if (isNonText(run)) remainingNonText.push(run);
  }
  const consumeNonText = (xmlNode: XmlNode): WordParagraph['runs'][number] | undefined => {
    const matched = existingRunByNode.get(xmlNode);
    if (matched && isNonText(matched)) {
      const idx = remainingNonText.indexOf(matched);
      if (idx >= 0) remainingNonText.splice(idx, 1);
      return matched;
    }
    return undefined;
  };

  const parsedRuns: WordParagraph['runs'] = [];
  const collectRuns = (container: XmlNode, activeLink?: string): void => {
    for (const child of container.children) {
      if (
        child.name === 'w:del' || child.name === 'w:pPr'
        || child.name === 'w:bookmarkStart' || child.name === 'w:bookmarkEnd'
        || child.name === 'w:commentRangeStart' || child.name === 'w:commentRangeEnd'
      ) continue;
      if (child.name === 'w:hyperlink') {
        const anchor = attr(child, 'w:anchor');
        const rId = attr(child, 'r:id');
        const existingHyperlinkRun = child.children.map((c) => existingRunByNode.get(c)).find((r) => Boolean(r?.link));
        const href = anchor ? `#${anchor}` : (rId ? (relLinks.get(rId) ?? existingHyperlinkRun?.link) : undefined);
        collectRuns(child, href ?? activeLink);
        continue;
      }
      if (child.name === 'w:ins' || child.name === 'w:fldSimple' || child.name === 'w:sdt' || child.name === 'w:sdtContent') {
        collectRuns(child, activeLink);
        continue;
      }
      if (child.name === 'm:oMath' || child.name === 'm:oMathPara' || child.name === 'mc:AlternateContent') {
        const matched = consumeNonText(child);
        if (matched) parsedRuns.push(matched);
        continue;
      }
      if (child.name !== 'w:r') continue;
      const nonTextMatch = consumeNonText(child);
      if (nonTextMatch) {
        parsedRuns.push(nonTextMatch);
        continue;
      }
      if (child.children.some((c) =>
        c.name === 'w:drawing' || c.name === 'w:pict' || c.name === 'w:object'
        || c.name === 'w:commentReference' || c.name === 'w:footnoteReference' || c.name === 'w:endnoteReference'
        || (c.name === 'w:br' && attr(c, 'w:type') === 'page'))) {
        continue;
      }
      const text = child.children
        .map((c) => (c.name === 'w:t' ? c.text : c.name === 'w:tab' ? '\t' : c.name === 'w:br' || c.name === 'w:cr' ? '\n' : ''))
        .join('');
      if (!text) continue;
      const rPr = findChild(child, 'w:rPr');
      const sz = Number(attr(findChild(rPr, 'w:sz'), 'w:val') ?? 0);
      const color = attr(findChild(rPr, 'w:color'), 'w:val');
      const highlight = attr(findChild(rPr, 'w:highlight'), 'w:val');
      const font = attr(findChild(rPr, 'w:rFonts'), 'w:ascii') ?? attr(findChild(rPr, 'w:rFonts'), 'w:hAnsi');
      const uVal = attr(findChild(rPr, 'w:u'), 'w:val');
      const bVal = attr(findChild(rPr, 'w:b'), 'w:val');
      const iVal = attr(findChild(rPr, 'w:i'), 'w:val');
      const sVal = attr(findChild(rPr, 'w:strike'), 'w:val');
      const dsVal = attr(findChild(rPr, 'w:dstrike'), 'w:val');
      const capsNode = findChild(rPr, 'w:caps');
      const smallCapsNode = findChild(rPr, 'w:smallCaps');
      const shdFill = attr(findChild(rPr, 'w:shd'), 'w:fill');
      const vertVal = attr(findChild(rPr, 'w:vertAlign'), 'w:val');
      const rStyle = attr(findChild(rPr, 'w:rStyle'), 'w:val');
      parsedRuns.push({
        text,
        rStyle: rStyle ?? undefined,
        bold: findChild(rPr, 'w:b') ? bVal !== '0' && bVal !== 'false' : undefined,
        italic: findChild(rPr, 'w:i') ? iVal !== '0' && iVal !== 'false' : undefined,
        underline: findChild(rPr, 'w:u') ? uVal !== 'none' : undefined,
        underlineStyle: uVal && uVal !== 'none' ? uVal as WordParagraph['runs'][number]['underlineStyle'] : undefined,
        strike: findChild(rPr, 'w:strike') ? sVal !== '0' && sVal !== 'false' : undefined,
        dstrike: findChild(rPr, 'w:dstrike') ? dsVal !== '0' && dsVal !== 'false' : undefined,
        caps: capsNode ? attr(capsNode, 'w:val') !== '0' && attr(capsNode, 'w:val') !== 'false' : undefined,
        smallCaps: smallCapsNode ? attr(smallCapsNode, 'w:val') !== '0' && attr(smallCapsNode, 'w:val') !== 'false' : undefined,
        color: color && color !== 'auto' ? `#${color.replace(/^#/, '')}` : undefined,
        highlight: highlight && highlight !== 'none' ? highlight : undefined,
        shading: shdFill && shdFill !== 'auto' ? `#${shdFill.replace(/^#/, '')}` : undefined,
        vertAlign: vertVal === 'superscript' || vertVal === 'subscript' ? vertVal : undefined,
        font: font ?? undefined,
        sizePt: sz > 0 ? sz / 2 : undefined,
        link: activeLink ?? existingRunByNode.get(child)?.link,
        xmlNode: child,
      });
    }
  };
  collectRuns(paragraph.xmlNode);
  paragraph.runs = [...parsedRuns, ...remainingNonText];
}

export function acceptAll(document: WordDocument): number {
  let count = 0;
  for (const revision of listRevisions(document)) {
    if (acceptRevision(document, revision.id)) count++;
  }
  return count;
}

export function rejectAll(document: WordDocument): number {
  let count = 0;
  for (const revision of [...listRevisions(document)].reverse()) {
    if (rejectRevision(document, revision.id)) count++;
  }
  return count;
}

/**
 * Record a text edit as a tracked insertion + deletion of the previous runs
 * while preserving the first run's formatting.
 */
export function trackEdit(
  paragraph: XmlNode, newText: string, author: string, date = new Date().toISOString(),
  nextId?: number,
): void {
  const oldTexts = descendants(paragraph, 'w:t').map((node) => node.text).join('');
  if (oldTexts === newText) return;
  const usedIds = collectUsedRevisionIds(paragraph);
  const insId = allocateRevisionId(usedIds, nextId);
  const delId = allocateRevisionId(usedIds, nextId !== undefined ? insId + 1 : undefined);
  const pPr = findChild(paragraph, 'w:pPr');
  const preserved: XmlNode[] = pPr ? [pPr] : [];
  const media = paragraph.children.filter((child) =>
    child.name === 'w:r' && child.children.some((item) =>
      item.name === 'w:drawing' || item.name === 'w:pict' || item.name === 'w:object'));
  const textRuns = paragraph.children.filter((child) =>
    child.name === 'w:r' && !child.children.some((item) =>
      item.name === 'w:drawing' || item.name === 'w:pict' || item.name === 'w:object'));
  const firstRPr = textRuns.length ? findChild(textRuns[0], 'w:rPr') : undefined;
  const makeRun = (textName: string, text: string): XmlNode => ({
    name: 'w:r',
    attrs: {},
    text: '',
    children: [
      ...(firstRPr ? [clone(firstRPr)] : []),
      { name: textName, attrs: { 'xml:space': 'preserve' }, text, children: [] },
    ],
  });
  const insertion: XmlNode = {
    name: 'w:ins',
    attrs: { 'w:id': String(insId), 'w:author': author, 'w:date': date },
    text: '', children: [makeRun('w:t', newText)],
  };
  const deletion: XmlNode = {
    name: 'w:del',
    attrs: { 'w:id': String(delId), 'w:author': author, 'w:date': date },
    text: '', children: [makeRun('w:delText', oldTexts)],
  };
  paragraph.children = [...preserved, insertion, deletion, ...media];
}

function buildTextRun(textName: 'w:t' | 'w:delText', value: string, rPr?: XmlNode | null): XmlNode {
  const children: XmlNode[] = [];
  if (rPr) children.push(clone(rPr));
  if (textName === 'w:delText') {
    children.push({ name: 'w:delText', attrs: { 'xml:space': 'preserve' }, text: value, children: [] });
  } else {
    const tokens = value.split(/(\n|\t)/);
    for (const token of tokens) {
      if (!token) continue;
      if (token === '\n') children.push({ name: 'w:br', attrs: {}, text: '', children: [] });
      else if (token === '\t') children.push({ name: 'w:tab', attrs: {}, text: '', children: [] });
      else children.push({ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: token, children: [] });
    }
  }
  return { name: 'w:r', attrs: {}, text: '', children };
}

function runVisibleText(runNode: XmlNode): string {
  if (runNode.children.some((item) =>
    item.name === 'w:drawing' || item.name === 'w:pict' || item.name === 'w:object' || item.name === 'w:commentReference')) {
    return '';
  }
  let out = '';
  for (const ch of runNode.children) {
    if (ch.name === 'w:t') out += ch.text;
    else if (ch.name === 'w:tab') out += '\t';
    else if (ch.name === 'w:br' || ch.name === 'w:cr') out += '\n';
  }
  return out;
}

function collectAcceptedText(node: XmlNode): string {
  if (
    node.name === 'w:pPr' || node.name === 'w:del'
    || node.name === 'w:commentRangeStart' || node.name === 'w:commentRangeEnd'
    || node.name === 'w:bookmarkStart' || node.name === 'w:bookmarkEnd'
  ) {
    return '';
  }
  if (node.name === 'w:r') return runVisibleText(node);
  let out = '';
  for (const child of node.children) out += collectAcceptedText(child);
  return out;
}

/**
 * Record a text edit as tracked insertion + deletion while preserving unchanged
 * surrounding runs, existing w:ins/w:del nodes, formatting, and w:hyperlink wrappers.
 */
export function trackWordDiffEdit(
  paragraph: XmlNode, newText: string, author: string, date = new Date().toISOString(),
  nextId?: number,
): void {
  const oldTexts = collectAcceptedText(paragraph);
  if (oldTexts === newText) return;
  let prefix = 0;
  const maxPrefix = Math.min(oldTexts.length, newText.length);
  while (prefix < maxPrefix && oldTexts[prefix] === newText[prefix]) prefix++;
  let suffix = 0;
  while (
    suffix < (oldTexts.length - prefix)
    && suffix < (newText.length - prefix)
    && oldTexts[oldTexts.length - 1 - suffix] === newText[newText.length - 1 - suffix]
  ) {
    suffix++;
  }
  const delStart = prefix;
  const delEnd = oldTexts.length - suffix;
  const insertedSlice = newText.slice(prefix, newText.length - suffix);

  const usedIds = collectUsedRevisionIds(paragraph);
  const insId = allocateRevisionId(usedIds, nextId);
  const delId = allocateRevisionId(usedIds, nextId !== undefined ? insId + 1 : undefined);

  let fallbackRPr: XmlNode | null = null;
  let cursor = 0;
  let insEmitted = !insertedSlice;
  let delRuns: Array<{ text: string; rPr: XmlNode | null }> = [];
  let delEmitted = delStart === delEnd;

  const makeInsNode = (rPr: XmlNode | null): XmlNode => ({
    name: 'w:ins',
    attrs: { 'w:id': String(insId), 'w:author': author, 'w:date': date },
    text: '',
    children: [buildTextRun('w:t', insertedSlice, rPr)],
  });
  const makeDelNode = (): XmlNode | null => {
    if (!delRuns.length) return null;
    return {
      name: 'w:del',
      attrs: { 'w:id': String(delId), 'w:author': author, 'w:date': date },
      text: '',
      children: delRuns.map((entry) => buildTextRun('w:delText', entry.text, entry.rPr)),
    };
  };

  const transformNodes = (nodes: XmlNode[], target: XmlNode[]): void => {
    for (const child of nodes) {
      if (
        child.name === 'w:pPr' || child.name === 'w:del'
        || child.name === 'w:commentRangeStart' || child.name === 'w:commentRangeEnd'
        || child.name === 'w:bookmarkStart' || child.name === 'w:bookmarkEnd'
      ) {
        target.push(child);
        continue;
      }

      if (child.name === 'w:r') {
        const text = runVisibleText(child);
        if (!text) {
          target.push(child);
          continue;
        }
        const rPr = findChild(child, 'w:rPr');
        if (!fallbackRPr && rPr) fallbackRPr = rPr;
        const start = cursor;
        const end = cursor + text.length;
        cursor = end;

        if (end < delStart || (end === delStart && (delStart < delEnd || start === end))) {
          target.push(child);
          if (end === delStart && delStart === delEnd && !insEmitted) {
            target.push(makeInsNode(rPr ?? fallbackRPr));
            insEmitted = true;
          }
          continue;
        }
        if (start >= delEnd) {
          if (!insEmitted) {
            target.push(makeInsNode(fallbackRPr ?? rPr));
            insEmitted = true;
          }
          if (!delEmitted) {
            const dn = makeDelNode();
            if (dn) target.push(dn);
            delEmitted = true;
          }
          target.push(child);
          continue;
        }

        const beforeLen = Math.max(0, delStart - start);
        const midFrom = beforeLen;
        const midTo = Math.min(text.length, delEnd - start);
        if (beforeLen > 0) {
          target.push(buildTextRun('w:t', text.slice(0, beforeLen), rPr));
        }
        if (!insEmitted) {
          target.push(makeInsNode(rPr ?? fallbackRPr));
          insEmitted = true;
        }
        if (midTo > midFrom) {
          delRuns.push({ text: text.slice(midFrom, midTo), rPr });
        }
        if (end >= delEnd) {
          if (!delEmitted) {
            const dn = makeDelNode();
            if (dn) target.push(dn);
            delEmitted = true;
          }
          if (midTo < text.length) {
            target.push(buildTextRun('w:t', text.slice(midTo), rPr));
          }
        }
        continue;
      }

      if (child.name === 'w:hyperlink' || child.name === 'w:ins' || child.name === 'w:fldSimple' || child.name === 'w:sdt' || child.name === 'w:sdtContent') {
        const innerText = collectAcceptedText(child);
        const start = cursor;
        const end = start + innerText.length;
        if (end < delStart || (end === delStart && delStart < delEnd)) {
          cursor = end;
          target.push(child);
          continue;
        }
        if (start >= delEnd) {
          if (!insEmitted) {
            target.push(makeInsNode(fallbackRPr));
            insEmitted = true;
          }
          if (!delEmitted) {
            const dn = makeDelNode();
            if (dn) target.push(dn);
            delEmitted = true;
          }
          cursor = end;
          target.push(child);
          continue;
        }
        if (child.name === 'w:ins') {
          const beforeChildren: XmlNode[] = [];
          const afterChildren: XmlNode[] = [];
          const collectSplit = (sub: XmlNode[]): void => {
            for (const subChild of sub) {
              if (subChild.name === 'w:r') {
                const subText = runVisibleText(subChild);
                const rPr = findChild(subChild, 'w:rPr');
                const s = cursor;
                const e = cursor + subText.length;
                cursor = e;
                if (e <= delStart) {
                  beforeChildren.push(subChild);
                } else if (s >= delEnd) {
                  afterChildren.push(subChild);
                } else {
                  const cutA = Math.max(0, delStart - s);
                  const cutB = Math.min(subText.length, delEnd - s);
                  if (cutA > 0) beforeChildren.push(buildTextRun('w:t', subText.slice(0, cutA), rPr));
                  if (cutB > cutA) delRuns.push({ text: subText.slice(cutA, cutB), rPr });
                  if (cutB < subText.length) afterChildren.push(buildTextRun('w:t', subText.slice(cutB), rPr));
                }
              } else {
                beforeChildren.push(subChild);
              }
            }
          };
          collectSplit(child.children);
          if (beforeChildren.length) target.push({ ...child, children: beforeChildren });
          if (!insEmitted) {
            target.push(makeInsNode(fallbackRPr));
            insEmitted = true;
          }
          if (!delEmitted && cursor >= delEnd) {
            const dn = makeDelNode();
            if (dn) target.push(dn);
            delEmitted = true;
          }
          if (afterChildren.length) target.push({ ...child, children: afterChildren });
        } else {
          const rebuilt: XmlNode[] = [];
          transformNodes(child.children, rebuilt);
          if (rebuilt.length) target.push({ ...child, children: rebuilt });
        }
        continue;
      }

      target.push(child);
    }
  };

  const nextChildren: XmlNode[] = [];
  transformNodes(paragraph.children, nextChildren);
  if (!insEmitted) {
    const pPrIdx = nextChildren[0]?.name === 'w:pPr' ? 1 : 0;
    const insertAt = nextChildren.length > pPrIdx ? nextChildren.length : pPrIdx;
    nextChildren.splice(insertAt, 0, makeInsNode(fallbackRPr));
    insEmitted = true;
  }
  if (!delEmitted) {
    const dn = makeDelNode();
    if (dn) nextChildren.push(dn);
  }
  paragraph.children = nextChildren;
}

function locate(document: WordDocument, id: number): Located | null {
  const root = document.xmlRoot;
  if (!root) return null;
  let found: Located | null = null;
  let fallbackId = -1;
  forEachDocumentParagraph(document.blocks, (paragraph, paragraphIndex) => {
    if (found || !paragraph.xmlNode) return;
    walk(paragraph.xmlNode, (node, parent) => {
      if (found) return;
      if (node.name !== 'w:ins' && node.name !== 'w:del' && !FORMAT_NODES.has(node.name)) return;
      const rawId = attr(node, 'w:id');
      const nodeId = rawId !== undefined ? Number(rawId) : fallbackId--;
      if (nodeId === id) found = { node, parent, paragraphIndex, paragraph };
    });
  });
  return found;
}

function walk(
  node: XmlNode,
  visit: (node: XmlNode, parent: XmlNode, grandparent: XmlNode | null) => void,
  parent: XmlNode | null = null,
  grandparent: XmlNode | null = null,
): void {
  if (parent) visit(node, parent, grandparent);
  for (const child of [...node.children]) walk(child, visit, node, parent);
}

function remove(node: XmlNode, parent: XmlNode): void {
  parent.children = parent.children.filter((child) => child !== node);
}

function unwrap(node: XmlNode, parent: XmlNode): void {
  const index = parent.children.indexOf(node);
  if (index < 0) return;
  parent.children.splice(index, 1, ...node.children);
}

function unwrapDeleted(node: XmlNode, parent: XmlNode): void {
  for (const text of descendants(node, 'w:delText')) text.name = 'w:t';
  unwrap(node, parent);
}

function restoreFormat(node: XmlNode, parent: XmlNode): void {
  const old = node.name === 'w:rPrChange' ? findChild(node, 'w:rPr') : findChild(node, 'w:pPr');
  if (old) {
    const sectPrs = node.name === 'w:pPrChange'
      ? parent.children.filter((child) => child.name === 'w:sectPr')
      : [];
    const nextChildren = old.children.map((child) => clone(child));
    if (sectPrs.length && !nextChildren.some((child) => child.name === 'w:sectPr')) {
      nextChildren.push(...sectPrs);
    }
    parent.children = nextChildren;
    parent.attrs = { ...old.attrs };
  }
  remove(node, parent);
}

function clone(node: XmlNode): XmlNode {
  return { name: node.name, attrs: { ...node.attrs }, text: node.text, children: node.children.map(clone) };
}

export function revisionCounts(revisions: Revision[]): Record<RevisionType, number> {
  const counts: Record<RevisionType, number> = { insert: 0, delete: 0, format: 0 };
  for (const revision of revisions) counts[revision.type]++;
  return counts;
}

export function revisionNodes(document: WordDocument): XmlNode[] {
  const root = document.xmlRoot;
  if (!root) return [];
  const nodes: XmlNode[] = [];
  walk(root, (node) => {
    if (node.name === 'w:ins' || node.name === 'w:del' || FORMAT_NODES.has(node.name)) nodes.push(node);
  });
  return nodes;
}

export { findChildren };
