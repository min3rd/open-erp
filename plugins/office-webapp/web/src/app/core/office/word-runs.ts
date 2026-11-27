import { attr, findChild, type XmlNode } from '../binary/xml';
import type { WordDocument, WordParagraph, WordRun } from './types';
import { ensureHyperlinkRel } from './word-link';

export interface RunFormatInput {
  bold?: boolean;
  italic?: boolean;
  underline?: boolean;
  underlineStyle?: WordRun['underlineStyle'];
  strike?: boolean;
  dstrike?: boolean;
  vertAlign?: 'superscript' | 'subscript' | '';
  caps?: boolean;
  smallCaps?: boolean;
  font?: string;
  sizePt?: number;
  color?: string;
  highlight?: string;
  shading?: string;
  clear?: boolean;
}

interface Segment {
  text: string;
  run: WordRun;
  start: number;
  end: number;
}

export function isNonTextRun(run: WordRun): boolean {
  return Boolean(
    run.imagePath || run.videoUrl || run.textBox || run.pageBreak || run.columnBreak
    || run.chart || run.equation || run.noteRef || run.smartArt || run.group
    || run.mergeField || run.mergeRule,
  );
}

/** Splits an array of runs at a character offset, preserving inline formatting and non-text runs. */
export function splitRunsAtOffset(runs: WordRun[], offset: number): [WordRun[], WordRun[]] {
  const pos = Math.max(0, offset);
  const before: WordRun[] = [];
  const after: WordRun[] = [];
  let cursor = 0;
  for (const run of runs) {
    if (isNonTextRun(run)) {
      if (cursor <= pos) before.push({ ...run });
      else after.push({ ...run });
      continue;
    }
    const text = run.text ?? '';
    const end = cursor + text.length;
    if (end <= pos) {
      before.push({ ...run, text });
    } else if (cursor >= pos) {
      after.push({ ...run, text });
    } else {
      const cut = pos - cursor;
      if (cut > 0) before.push({ ...run, text: text.slice(0, cut) });
      if (cut < text.length) after.push({ ...run, text: text.slice(cut) });
    }
    cursor = end;
  }
  return [mergeRuns(before), mergeRuns(after)];
}

/** Deletes [from, to) across runs while keeping surrounding formatting and non-text runs intact. */
export function deleteRunsRange(runs: WordRun[], from: number, to: number): WordRun[] {
  const start = Math.max(0, Math.min(from, to));
  const end = Math.max(0, Math.max(from, to));
  if (start === end) return runs.map((r) => ({ ...r }));
  const next: WordRun[] = [];
  let cursor = 0;
  for (const run of runs) {
    if (isNonTextRun(run)) {
      if (cursor <= start || cursor >= end) next.push({ ...run });
      continue;
    }
    const text = run.text ?? '';
    const runEnd = cursor + text.length;
    if (runEnd <= start || cursor >= end) {
      next.push({ ...run, text });
    } else {
      const left = start > cursor ? text.slice(0, start - cursor) : '';
      const right = end < runEnd ? text.slice(end - cursor) : '';
      if (left || right) next.push({ ...run, text: left + right });
    }
    cursor = runEnd;
  }
  return mergeRuns(next);
}

/** Returns a formatted slice of runs between [from, to) for clipboard / range operations. */
export function sliceRunsRange(runs: WordRun[], from: number, to: number): WordRun[] {
  const start = Math.max(0, Math.min(from, to));
  const end = Math.max(0, Math.max(from, to));
  if (start === end) return [];
  const next: WordRun[] = [];
  let cursor = 0;
  for (const run of runs) {
    if (isNonTextRun(run)) {
      if (cursor >= start && cursor <= end) next.push({ ...run });
      continue;
    }
    const text = run.text ?? '';
    const runEnd = cursor + text.length;
    if (runEnd > start && cursor < end) {
      const sliceStart = Math.max(0, start - cursor);
      const sliceEnd = Math.min(text.length, end - cursor);
      const piece = text.slice(sliceStart, sliceEnd);
      if (piece) next.push({ ...run, text: piece });
    }
    cursor = runEnd;
  }
  return mergeRuns(next);
}

export function applyRunFormat(document: WordDocument, blockIndex: number, start: number, end: number, input: RunFormatInput): boolean {
  const paragraph = paragraphAt(document, blockIndex);
  if (!paragraph) return false;
  return applyFormatToParagraph(document, paragraph, start, end, input);
}

/** Applies run formatting to any paragraph (body or table cell) at [start, end). */
export function applyFormatToParagraph(
  document: WordDocument, paragraph: WordParagraph, start: number, end: number, input: RunFormatInput,
): boolean {
  const segments = textSegments(paragraph);
  if (!segments.length) return false;
  const total = segments[segments.length - 1].end;
  const from = Math.max(0, Math.min(total, Math.min(start, end)));
  const to = Math.max(0, Math.min(total, Math.max(start, end)));
  if (from === to) return false;
  const next: WordRun[] = [];
  let cursor = 0;
  for (const run of paragraph.runs) {
    if (isNonTextRun(run) || !run.text) {
      next.push({ ...run });
      continue;
    }
    const runStart = cursor;
    const runEnd = cursor + run.text.length;
    cursor = runEnd;
    if (runEnd <= from || runStart >= to) {
      next.push({ ...run });
      continue;
    }
    if (runStart < from) next.push({ ...run, text: run.text.slice(0, from - runStart) });
    const midStart = Math.max(runStart, from) - runStart;
    const midEnd = Math.min(runEnd, to) - runStart;
    next.push(formatRun({ ...run, text: run.text.slice(midStart, midEnd) }, input));
    if (runEnd > to) next.push({ ...run, text: run.text.slice(to - runStart) });
  }
  paragraph.runs = mergeRuns(next);
  rewriteParagraphRuns(paragraph, document);
  return true;
}

export function clearRunFormat(document: WordDocument, blockIndex: number, start: number, end: number): boolean {
  return applyRunFormat(document, blockIndex, start, end, { clear: true });
}

export function replaceParagraphRange(
  document: WordDocument, blockIndex: number, start: number, end: number, text: string,
): boolean {
  const paragraph = paragraphAt(document, blockIndex);
  if (!paragraph) return false;
  return replaceRangeInParagraph(document, paragraph, start, end, text);
}

export function replaceRangeInParagraph(
  document: WordDocument | undefined, paragraph: WordParagraph, start: number, end: number, text: string,
): boolean {
  const segments = textSegments(paragraph);
  if (!segments.length && start === 0 && end === 0) {
    paragraph.runs = [...paragraph.runs, { text }];
    rewriteParagraphRuns(paragraph, document);
    return true;
  }
  if (!segments.length) return false;
  const total = segments[segments.length - 1].end;
  const from = Math.max(0, Math.min(total, Math.min(start, end)));
  const to = Math.max(0, Math.min(total, Math.max(start, end)));
  const next: WordRun[] = [];
  let inserted = false;
  let cursor = 0;
  for (const run of paragraph.runs) {
    if (isNonTextRun(run) || !run.text) {
      next.push({ ...run });
      continue;
    }
    const runStart = cursor;
    const runEnd = cursor + run.text.length;
    cursor = runEnd;
    if (runEnd < from || (runEnd === from && !inserted && from !== to)) {
      next.push({ ...run });
      continue;
    }
    if (runStart > to || (runStart === to && inserted)) {
      next.push({ ...run });
      continue;
    }
    if (runStart < from) next.push({ ...run, text: run.text.slice(0, from - runStart) });
    if (!inserted) {
      if (text) next.push({ ...run, text });
      inserted = true;
    }
    if (runEnd > to) next.push({ ...run, text: run.text.slice(to - runStart) });
  }
  if (!inserted && text) next.push({ text });
  paragraph.runs = mergeRuns(next);
  rewriteParagraphRuns(paragraph, document);
  return true;
}

export function paragraphPlainText(paragraph: WordParagraph): string {
  return textSegments(paragraph).map((segment) => segment.text).join('');
}

/**
 * Applies the DOM text of one page's fragment(s) of a paragraph that flows over several
 * pages. Each fragment owns exactly the [start, end) slice of the paragraph text, so only
 * that slice is replaced: text living on the other pages and the run styling outside the
 * slice survive. Fragments are applied last-to-first so earlier offsets stay valid.
 */
export function applyParagraphFragmentTexts(
  document: WordDocument | undefined,
  paragraph: WordParagraph,
  fragments: Array<{ start: number; end: number; text: string }>,
): boolean {
  if (!fragments.length) return false;
  let changed = false;
  for (const fragment of [...fragments].sort((a, b) => b.start - a.start)) {
    const plain = paragraphPlainText(paragraph);
    const end = Math.min(plain.length, Math.max(fragment.start, fragment.end));
    const start = Math.min(fragment.start, end);
    if (plain.slice(start, end) === fragment.text) continue;
    if (replaceRangeInParagraph(document, paragraph, start, end, fragment.text)) changed = true;
  }
  return changed;
}

/** Inserts already-formatted runs (rich paste) at a character offset. */
export function insertFormattedRuns(
  document: WordDocument, blockIndex: number, at: number, runs: WordRun[],
): boolean {
  const paragraph = paragraphAt(document, blockIndex);
  if (!paragraph || !runs.length) return false;
  return insertFormattedRunsInParagraph(document, paragraph, at, runs);
}

export function insertFormattedRunsInParagraph(
  document: WordDocument, paragraph: WordParagraph, at: number, runs: WordRun[],
): boolean {
  if (!runs.length) return false;
  const segments = textSegments(paragraph);
  const total = segments.length ? segments[segments.length - 1].end : 0;
  const pos = Math.max(0, Math.min(total, at));
  const [before, after] = splitRunsAtOffset(paragraph.runs, pos);
  paragraph.runs = mergeRuns([...before, ...runs.map((run) => ({ ...run })), ...after]);
  rewriteParagraphRuns(paragraph, document);
  return true;
}

/** Table styles bold the header row: every text run of the cell paragraph. */
export function setParagraphRunBold(paragraph: WordParagraph, document: WordDocument, bold: boolean): void {
  setParagraphRunStyle(paragraph, document, { bold });
}

/** Header typography for table styles: bold and/or a font colour on every run. */
export function setParagraphRunStyle(
  paragraph: WordParagraph, document: WordDocument, patch: { bold?: boolean; color?: string; font?: string },
): void {
  let changed = false;
  for (const run of paragraph.runs) {
    if (isNonTextRun(run)) continue;
    if (patch.bold !== undefined && run.bold !== patch.bold) {
      run.bold = patch.bold;
      changed = true;
    }
    if (patch.color !== undefined && run.color !== patch.color) {
      run.color = patch.color;
      changed = true;
    }
    if (patch.font !== undefined && run.font !== patch.font) {
      run.font = patch.font;
      changed = true;
    }
  }
  if (changed) rewriteParagraphRuns(paragraph, document);
}

function paragraphAt(document: WordDocument, index: number): WordParagraph | null {
  const block = document.blocks[index];
  return block?.kind === 'paragraph' ? block.paragraph : null;
}

function textSegments(paragraph: WordParagraph): Segment[] {
  const segments: Segment[] = [];
  let offset = 0;
  for (const run of paragraph.runs) {
    if (isNonTextRun(run) || !run.text) continue;
    segments.push({ text: run.text, run, start: offset, end: offset + run.text.length });
    offset += run.text.length;
  }
  return segments;
}

function formatRun(run: WordRun, input: RunFormatInput): WordRun {
  if (input.clear) {
    return { text: run.text, link: run.link };
  }
  const next: WordRun = { ...run };
  if (input.bold !== undefined) next.bold = input.bold;
  if (input.italic !== undefined) next.italic = input.italic;
  if (input.underline !== undefined) next.underline = input.underline;
  if (input.underlineStyle !== undefined) next.underlineStyle = input.underlineStyle;
  if (input.strike !== undefined) next.strike = input.strike;
  if (input.dstrike !== undefined) next.dstrike = input.dstrike;
  if (input.vertAlign !== undefined) next.vertAlign = input.vertAlign === '' ? undefined : input.vertAlign;
  if (input.caps !== undefined) next.caps = input.caps;
  if (input.smallCaps !== undefined) next.smallCaps = input.smallCaps;
  if (input.font !== undefined) next.font = input.font;
  if (input.sizePt !== undefined) next.sizePt = input.sizePt;
  if (input.color !== undefined) next.color = input.color;
  if (input.highlight !== undefined) next.highlight = input.highlight;
  if (input.shading !== undefined) next.shading = input.shading;
  return next;
}

export function mergeRuns(runs: WordRun[]): WordRun[] {
  const merged: WordRun[] = [];
  for (const run of runs) {
    const previous = merged[merged.length - 1];
    if (previous && sameFormat(previous, run) && previous.text && run.text
      && !isNonTextRun(previous) && !isNonTextRun(run)) {
      previous.text += run.text;
    } else {
      merged.push({ ...run });
    }
  }
  return merged;
}

function sameFormat(left: WordRun, right: WordRun): boolean {
  return left.bold === right.bold
    && left.italic === right.italic
    && left.underline === right.underline
    && left.underlineStyle === right.underlineStyle
    && left.strike === right.strike
    && left.dstrike === right.dstrike
    && left.caps === right.caps
    && left.smallCaps === right.smallCaps
    && left.vertAlign === right.vertAlign
    && left.color === right.color
    && left.shading === right.shading
    && left.sizePt === right.sizePt
    && left.font === right.font
    && left.highlight === right.highlight
    && left.charSpacingPx === right.charSpacingPx
    && left.hidden === right.hidden
    && left.link === right.link
    && left.noteRef === right.noteRef
    && left.mergeField === right.mergeField
    && left.mergeRule === right.mergeRule;
}

const PRESERVED_BOUNDARY_START = new Set(['w:commentRangeStart', 'w:bookmarkStart']);
const PRESERVED_BOUNDARY_END = new Set(['w:commentRangeEnd', 'w:bookmarkEnd']);
const MEDIA_OR_NOTE_CHILDREN = new Set([
  'w:drawing', 'w:pict', 'w:object', 'w:footnoteReference', 'w:endnoteReference', 'w:commentReference',
]);

function visibleRunXmlLength(runNode: XmlNode): number {
  let len = 0;
  for (const ch of runNode.children) {
    if (ch.name === 'w:t') len += ch.text.length;
    else if (ch.name === 'w:tab' || ch.name === 'w:br' || ch.name === 'w:cr') len += 1;
  }
  return len;
}

export function rewriteParagraphRuns(paragraph: WordParagraph, document?: WordDocument): void {
  const node = paragraph.xmlNode;
  if (!node) return;
  const pPr = findChild(node, 'w:pPr');
  const markers: Array<{ offset: number; node: XmlNode; isEnd: boolean }> = [];
  const existingLinkAttrs = new Map<XmlNode, Record<string, string>>();
  const orphanSpecials: XmlNode[] = [];
  const emittedXmlNodes = new Set<XmlNode>();
  for (const run of paragraph.runs) {
    if (run.xmlNode) emittedXmlNodes.add(run.xmlNode);
  }

  let charOffset = 0;
  const scanContainer = (container: XmlNode, inDeleted = false): void => {
    for (const child of container.children) {
      if (child.name === 'w:pPr') continue;
      if (child.name === 'w:del') continue;
      if (PRESERVED_BOUNDARY_START.has(child.name)) {
        markers.push({ offset: charOffset, node: child, isEnd: false });
        continue;
      }
      if (PRESERVED_BOUNDARY_END.has(child.name)) {
        markers.push({ offset: charOffset, node: child, isEnd: true });
        continue;
      }
      if (child.name === 'w:r' && child.children.some((c) => c.name === 'w:commentReference')
        && !child.children.some((c) => c.name === 'w:t' || c.name === 'w:drawing' || c.name === 'w:pict')) {
        markers.push({ offset: charOffset, node: child, isEnd: true });
        continue;
      }
      if (child.name === 'w:hyperlink') {
        for (const inner of child.children) {
          if (inner.name === 'w:r') existingLinkAttrs.set(inner, { ...child.attrs });
        }
        scanContainer(child, inDeleted);
        continue;
      }
      if (child.name === 'w:ins' || child.name === 'w:fldSimple' || child.name === 'w:sdt' || child.name === 'w:sdtContent') {
        if (!emittedXmlNodes.has(child) && child.name === 'w:fldSimple' && container === node) {
          orphanSpecials.push(child);
        } else {
          scanContainer(child, inDeleted);
        }
        continue;
      }
      if (child.name === 'w:r') {
        if (!inDeleted) charOffset += visibleRunXmlLength(child);
        if (container === node && !emittedXmlNodes.has(child)
          && child.children.some((item) => MEDIA_OR_NOTE_CHILDREN.has(item.name))) {
          orphanSpecials.push(child);
        }
        continue;
      }
      if (container === node && !emittedXmlNodes.has(child)
        && (child.name === 'm:oMath' || child.name === 'm:oMathPara' || child.name === 'mc:AlternateContent')) {
        orphanSpecials.push(child);
      }
    }
  };
  scanContainer(node);

  const totalNewTextLen = paragraph.runs.reduce(
    (sum, run) => sum + (isNonTextRun(run) ? 0 : (run.text ?? '').length),
    0,
  );
  const clampedMarkers = markers.map((marker) => ({
    node: marker.node,
    isEnd: marker.isEnd,
    offset: Math.min(totalNewTextLen, Math.max(0, marker.offset)),
  }));

  const children: XmlNode[] = [];
  if (pPr) children.push(pPr);

  let mIdx = 0;
  const flushMarkersAtOrBefore = (limit: number): void => {
    while (mIdx < clampedMarkers.length && clampedMarkers[mIdx].offset <= limit) {
      children.push(clampedMarkers[mIdx++].node);
    }
  };

  const emitTextRunNode = (run: WordRun): XmlNode => {
    const built = runNode(run);
    if (run.link) {
      if (run.link.startsWith('#')) {
        return { name: 'w:hyperlink', attrs: { 'w:anchor': run.link.slice(1) }, text: '', children: [built] };
      }
      if (document) {
        const relId = ensureHyperlinkRel(document, run.link);
        return { name: 'w:hyperlink', attrs: { 'r:id': relId }, text: '', children: [built] };
      }
      const preservedAttrs = run.xmlNode ? existingLinkAttrs.get(run.xmlNode) : undefined;
      if (preservedAttrs) {
        return { name: 'w:hyperlink', attrs: preservedAttrs, text: '', children: [built] };
      }
    }
    return built;
  };

  let cursor = 0;
  for (const run of paragraph.runs) {
    flushMarkersAtOrBefore(cursor);
    if (isNonTextRun(run)) {
      if (run.xmlNode && run.xmlNode.name !== 'w:p') {
        children.push(run.xmlNode);
      } else if (run.pageBreak) {
        children.push({
          name: 'w:r', attrs: {}, text: '', children: [
            { name: 'w:br', attrs: { 'w:type': 'page' }, text: '', children: [] },
          ],
        });
      } else if (run.columnBreak) {
        children.push({
          name: 'w:r', attrs: {}, text: '', children: [
            { name: 'w:br', attrs: { 'w:type': 'column' }, text: '', children: [] },
          ],
        });
      } else if (run.noteRef) {
        children.push({
          name: 'w:r', attrs: {}, text: '', children: [
            {
              name: 'w:rPr', attrs: {}, text: '', children: [
                {
                  name: 'w:rStyle',
                  attrs: { 'w:val': run.noteRef.kind === 'footnote' ? 'FootnoteReference' : 'EndnoteReference' },
                  text: '', children: [],
                },
              ],
            },
            {
              name: run.noteRef.kind === 'footnote' ? 'w:footnoteReference' : 'w:endnoteReference',
              attrs: { 'w:id': String(run.noteRef.id) },
              text: '', children: [],
            },
          ],
        });
      }
      continue;
    }

    const rawText = run.text ?? '';
    if (!rawText.length) {
      children.push(emitTextRunNode(run));
      continue;
    }

    let chunkStart = 0;
    while (chunkStart < rawText.length) {
      let nextSplitOffset: number | null = null;
      if (mIdx < clampedMarkers.length) {
        const candidate = clampedMarkers[mIdx].offset;
        if (candidate > cursor + chunkStart && candidate < cursor + rawText.length) {
          nextSplitOffset = candidate;
        }
      }
      if (nextSplitOffset === null) {
        children.push(emitTextRunNode({ ...run, text: rawText.slice(chunkStart) }));
        chunkStart = rawText.length;
      } else {
        const splitPos = nextSplitOffset - cursor;
        children.push(emitTextRunNode({ ...run, text: rawText.slice(chunkStart, splitPos) }));
        flushMarkersAtOrBefore(nextSplitOffset);
        chunkStart = splitPos;
      }
    }
    cursor += rawText.length;
  }

  for (const orphan of orphanSpecials) {
    if (orphan.name === 'w:r' && (findChild(orphan, 'w:drawing') || findChild(orphan, 'w:pict') || findChild(orphan, 'w:object'))) {
      const hasMediaRun = paragraph.runs.some((r) => Boolean(r.imagePath || r.textBox || r.chart || r.smartArt || r.group || r.videoUrl));
      if (!hasMediaRun) continue;
    }
    children.push(orphan);
  }
  while (mIdx < clampedMarkers.length) {
    children.push(clampedMarkers[mIdx++].node);
  }
  void attr;
  node.children = children;
}

function runNode(run: WordRun): XmlNode {
  // ECMA-376 CT_RPr sequence: rStyle -> rFonts -> b -> bCs -> i -> iCs -> caps -> smallCaps -> strike -> dstrike
  // -> vanish -> color -> spacing -> sz -> szCs -> highlight -> u -> shd -> vertAlign
  const rPr: XmlNode[] = [];
  if (run.rStyle) {
    rPr.push({ name: 'w:rStyle', attrs: { 'w:val': run.rStyle }, text: '', children: [] });
  }
  if (run.font) {
    rPr.push({ name: 'w:rFonts', attrs: { 'w:ascii': run.font, 'w:eastAsia': run.font, 'w:hAnsi': run.font, 'w:cs': run.font }, text: '', children: [] });
  }
  if (run.bold === true) rPr.push({ name: 'w:b', attrs: {}, text: '', children: [] });
  else if (run.bold === false) rPr.push({ name: 'w:b', attrs: { 'w:val': '0' }, text: '', children: [] });
  if (run.italic === true) rPr.push({ name: 'w:i', attrs: {}, text: '', children: [] });
  else if (run.italic === false) rPr.push({ name: 'w:i', attrs: { 'w:val': '0' }, text: '', children: [] });
  if (run.caps) rPr.push({ name: 'w:caps', attrs: {}, text: '', children: [] });
  if (run.smallCaps) rPr.push({ name: 'w:smallCaps', attrs: {}, text: '', children: [] });
  if (run.strike === true) rPr.push({ name: 'w:strike', attrs: {}, text: '', children: [] });
  else if (run.strike === false) rPr.push({ name: 'w:strike', attrs: { 'w:val': '0' }, text: '', children: [] });
  if (run.dstrike) rPr.push({ name: 'w:dstrike', attrs: {}, text: '', children: [] });
  if (run.hidden) rPr.push({ name: 'w:vanish', attrs: {}, text: '', children: [] });
  if (run.color) rPr.push({ name: 'w:color', attrs: { 'w:val': run.color.replace('#', '').toUpperCase() }, text: '', children: [] });
  if (run.charSpacingPx) {
    rPr.push({ name: 'w:spacing', attrs: { 'w:val': String(Math.round(run.charSpacingPx * 15)) }, text: '', children: [] });
  }
  if (run.sizePt) {
    const halfPts = String(Math.round(run.sizePt * 2));
    rPr.push({ name: 'w:sz', attrs: { 'w:val': halfPts }, text: '', children: [] });
    rPr.push({ name: 'w:szCs', attrs: { 'w:val': halfPts }, text: '', children: [] });
  }
  if (run.highlight) rPr.push({ name: 'w:highlight', attrs: { 'w:val': run.highlight }, text: '', children: [] });
  if (run.underline === true) rPr.push({ name: 'w:u', attrs: { 'w:val': run.underlineStyle ?? 'single' }, text: '', children: [] });
  else if (run.underline === false) rPr.push({ name: 'w:u', attrs: { 'w:val': 'none' }, text: '', children: [] });
  if (run.shading) {
    rPr.push({ name: 'w:shd', attrs: { 'w:val': 'clear', 'w:color': 'auto', 'w:fill': run.shading.replace('#', '').toUpperCase() }, text: '', children: [] });
  }
  if (run.vertAlign) rPr.push({ name: 'w:vertAlign', attrs: { 'w:val': run.vertAlign }, text: '', children: [] });
  const children: XmlNode[] = [];
  if (rPr.length) children.push({ name: 'w:rPr', attrs: {}, text: '', children: rPr });
  const text = run.text ?? '';
  if (!text.includes('\n') && !text.includes('\t')) {
    children.push({ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text, children: [] });
  } else {
    const tokens = text.split(/(\n|\t)/);
    for (const token of tokens) {
      if (!token) continue;
      if (token === '\n') children.push({ name: 'w:br', attrs: {}, text: '', children: [] });
      else if (token === '\t') children.push({ name: 'w:tab', attrs: {}, text: '', children: [] });
      else children.push({ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: token, children: [] });
    }
  }
  return { name: 'w:r', attrs: {}, text: '', children };
}

