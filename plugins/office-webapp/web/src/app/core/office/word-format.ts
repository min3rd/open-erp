import { attr, descendants, findChild, parseXml, type XmlNode } from '../binary/xml';
import type { WordBlock, WordDocument, WordParagraph, WordNumberingFormat, WordNumberingLevel } from './types';
import { ensureContentTypeXml, insertRelationshipXml } from './word-ooxml-util';

export type WordStyle = 'Normal' | 'NoSpacing' | 'Title' | 'Subtitle' | 'Heading1' | 'Heading2' | 'Heading3'
  | 'Heading4' | 'Heading5' | 'Heading6' | 'Quote';

export type ListVariant =
  | 'disc' | 'circle' | 'square' | 'diamond' | 'check'
  | 'decimal' | 'lowerAlpha' | 'upperAlpha' | 'lowerRoman' | 'upperRoman';

export interface ParagraphFormatInput {
  align?: 'left' | 'center' | 'right' | 'justify';
  indent?: number;
  indentRight?: number;
  indentDelta?: number;
  lineSpacing?: number;
  spaceBeforePx?: number;
  spaceAfterPx?: number;
  style?: WordStyle;
  listType?: 'bullet' | 'number' | null;
  /** Optional specific bullet/number style for Word's gallery (persisted in word/numbering.xml). */
  listVariant?: ListVariant;
  shading?: string;
  /** w:bidi: right-to-left paragraph direction. */
  bidi?: boolean;
  /** w:ind firstLine/hanging; 'none' removes both. */
  specialIndent?: 'none' | 'firstLine' | 'hanging';
  /** Direct twips value for w:ind/@w:firstLine (null clears both firstLine & hanging). */
  firstLineIndent?: number | null;
  /** Direct twips value for w:ind/@w:hanging (null clears both firstLine & hanging). */
  hangingIndent?: number | null;
  /** Explicit paragraph tab stops (null clears w:tabs). */
  tabs?: Array<{ posPx: number; align: 'left' | 'center' | 'right' | 'decimal'; leader?: 'none' | 'dot' | 'hyphen' | 'underscore' }> | null;
  /** Apply a multi-level numbering definition (Word's List Library). */
  multilevel?: 'outline' | 'paren' | 'bullet';
}

export type ParagraphBorderMode = 'bottom' | 'top' | 'left' | 'right' | 'outside' | 'horizontal' | 'none';

const PPR_ORDER = [
  'w:pStyle', 'w:keepNext', 'w:keepLines', 'w:pageBreakBefore', 'w:numPr',
  'w:pBdr', 'w:shd', 'w:tabs', 'w:bidi', 'w:spacing', 'w:ind', 'w:jc',
];
const BULLET_NUM_ID = 9001;
const NUMBER_NUM_ID = 9002;
const MULTILEVEL_NUM_ID = 9003;
const REL_NUMBERING = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering';
const CONTENT_TYPE_NUMBERING = 'application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml';

export function parseNumbering(entries: Map<string, Uint8Array>): Map<string, 'bullet' | 'number'> {
  const result = new Map<string, 'bullet' | 'number'>();
  const bytes = entries.get('word/numbering.xml');
  if (!bytes) return result;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const abstract = new Map<string, 'bullet' | 'number'>();
  for (const node of descendants(root, 'w:abstractNum')) {
    const id = attr(node, 'w:abstractNumId');
    const format = attr(descendants(node, 'w:numFmt')[0], 'w:val');
    if (id) abstract.set(id, format === 'bullet' ? 'bullet' : 'number');
  }
  for (const node of descendants(root, 'w:num')) {
    const id = attr(node, 'w:numId');
    const abstractId = attr(findChild(node, 'w:abstractNumId'), 'w:val');
    if (!id || !abstractId) continue;
    result.set(id, abstract.get(abstractId) ?? 'number');
  }
  return result;
}

/** Decode Wingdings/Symbol/Courier PUA bullet glyphs from w:lvlText into clean Unicode. */
export function decodeNumberingBulletText(fontName: string | undefined, rawText: string): string {
  if (!rawText) return '';
  const font = (fontName ?? '').toLowerCase();
  const wingdingsMap: Record<number, string> = {
    0x6c: '●', 0x6d: '○', 0x6e: '■', 0x6f: '□', 0x70: '▪', 0x71: '▫',
    0x76: '❖', 0xa7: '▪', 0xa8: '❑', 0xd8: '➢', 0xe0: '➔', 0xe8: '➔',
    0xfc: '✓', 0xfd: '✗', 0xfe: '☑',
  };
  const symbolMap: Record<number, string> = {
    0x2d: '-', 0x6f: '○', 0xb0: '°', 0xb7: '•',
  };
  if (font.includes('courier') && rawText === 'o') return '○';
  let out = '';
  for (const ch of rawText) {
    const code = ch.codePointAt(0) ?? 0;
    const low = code & 0xff;
    if (code >= 0xf000 && code <= 0xf0ff) {
      if (font.includes('wingdings') && wingdingsMap[low]) out += wingdingsMap[low];
      else if (font.includes('symbol') && symbolMap[low]) out += symbolMap[low];
      else if (wingdingsMap[low]) out += wingdingsMap[low];
      else out += '•';
    } else {
      out += ch;
    }
  }
  return out;
}

/**
 * Level formats of every numbered list, so a paragraph whose numbering comes
 * from its style (headings) can be labelled the way Word labels it.
 */
export function parseNumberingFormats(entries: Map<string, Uint8Array>): Map<string, WordNumberingFormat> {
  const result = new Map<string, WordNumberingFormat>();
  const bytes = entries.get('word/numbering.xml');
  if (!bytes) return result;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const abstract = new Map<string, Map<number, WordNumberingLevel>>();
  for (const node of descendants(root, 'w:abstractNum')) {
    const id = attr(node, 'w:abstractNumId');
    if (!id) continue;
    const levels = new Map<number, WordNumberingLevel>();
    for (const lvl of descendants(node, 'w:lvl')) {
      const ind = findChild(findChild(lvl, 'w:pPr'), 'w:ind');
      const left = Number(attr(ind, 'w:left') ?? attr(ind, 'w:start') ?? 0);
      const hanging = Number(attr(ind, 'w:hanging') ?? 0);
      const firstLine = Number(attr(ind, 'w:firstLine') ?? 0);
      const format = attr(findChild(lvl, 'w:numFmt'), 'w:val') ?? 'decimal';
      const rFonts = findChild(findChild(lvl, 'w:rPr'), 'w:rFonts');
      const font = attr(rFonts, 'w:ascii') ?? attr(rFonts, 'w:hAnsi') ?? attr(rFonts, 'w:cs') ?? undefined;
      const rawText = attr(findChild(lvl, 'w:lvlText'), 'w:val') ?? '';
      const text = format === 'bullet' ? decodeNumberingBulletText(font, rawText) : rawText;
      levels.set(Number(attr(lvl, 'w:ilvl') ?? 0), {
        format,
        text,
        start: Number(attr(findChild(lvl, 'w:start'), 'w:val') ?? 1),
        indentTwips: left > 0 ? left : undefined,
        hangingTwips: hanging > 0 ? hanging : undefined,
        firstLineTwips: firstLine > 0 ? firstLine : undefined,
        font,
      });
    }
    abstract.set(id, levels);
  }
  for (const node of descendants(root, 'w:num')) {
    const id = attr(node, 'w:numId');
    const abstractId = attr(findChild(node, 'w:abstractNumId'), 'w:val');
    if (!id || !abstractId) continue;
    const baseLevels = abstract.get(abstractId);
    const levels = new Map<number, WordNumberingLevel>();
    if (baseLevels) {
      for (const [lvl, cfg] of baseLevels) levels.set(lvl, { ...cfg });
    }
    for (const override of descendants(node, 'w:lvlOverride')) {
      const ilvl = Number(attr(override, 'w:ilvl') ?? 0);
      const startOverride = attr(findChild(override, 'w:startOverride'), 'w:val');
      const existing = levels.get(ilvl);
      if (existing && startOverride !== undefined) {
        existing.start = Number(startOverride);
        existing.hasStartOverride = true;
      }
    }
    result.set(id, { abstractId, levels });
  }
  return result;
}

export function applyParagraphFormat(document: WordDocument, blockIndex: number, input: ParagraphFormatInput): boolean {
  const block: WordBlock | undefined = document.blocks[blockIndex];
  if (!block || block.kind !== 'paragraph') return false;
  return applyParagraphFormatToParagraph(document, block.paragraph, input);
}

/** Same formatting for a paragraph inside a table cell (no block index). */
export function applyParagraphFormatToParagraph(
  document: WordDocument, paragraph: WordParagraph, input: ParagraphFormatInput,
): boolean {
  const node = paragraph.xmlNode;
  if (!node) return false;
  const pPr = ensureParagraphProperties(node);

  if (input.align) {
    setPPrChild(pPr, 'w:jc', { 'w:val': input.align === 'justify' ? 'both' : input.align });
    paragraph.align = input.align;
  }

  if (input.indentDelta !== undefined || input.indent !== undefined) {
    const next = Math.max(0, Math.min(4320, input.indent ?? (paragraph.indent ?? 0) + (input.indentDelta ?? 0)));
    const ind = setPPrChild(pPr, 'w:ind', {});
    ind.attrs['w:left'] = String(next);
    paragraph.indent = next;
  }

  if (input.indentRight !== undefined) {
    const next = Math.max(0, Math.min(4320, input.indentRight));
    const ind = setPPrChild(pPr, 'w:ind', {});
    ind.attrs['w:right'] = String(next);
    paragraph.indentRight = next;
  }

  // Word stores paragraph spacing in twips; 1 px = 15 twips at 96 dpi.
  if (input.spaceBeforePx !== undefined) {
    const px = Math.max(0, Math.min(400, input.spaceBeforePx));
    const spacing = setPPrChild(pPr, 'w:spacing', {});
    spacing.attrs['w:before'] = String(Math.round(px * 15));
    paragraph.spaceBeforePx = px;
  }

  if (input.spaceAfterPx !== undefined) {
    const px = Math.max(0, Math.min(400, input.spaceAfterPx));
    const spacing = setPPrChild(pPr, 'w:spacing', {});
    spacing.attrs['w:after'] = String(Math.round(px * 15));
    paragraph.spaceAfterPx = px;
  }

  if (input.lineSpacing !== undefined) {
    const line = Math.round(input.lineSpacing * 240);
    const spacing = setPPrChild(pPr, 'w:spacing', {});
    spacing.attrs['w:line'] = String(line);
    spacing.attrs['w:lineRule'] = 'auto';
    paragraph.lineSpacing = input.lineSpacing;
  }

  if (input.style !== undefined) {
    if (input.style === 'Normal') {
      removePPrChild(pPr, 'w:pStyle');
      removePPrChild(pPr, 'w:jc');
      removePPrChild(pPr, 'w:ind');
      removePPrChild(pPr, 'w:spacing');
      removePPrChild(pPr, 'w:numPr');
      paragraph.style = undefined;
      paragraph.headingLevel = undefined;
      paragraph.align = 'left';
      paragraph.indent = undefined;
      paragraph.indentRight = undefined;
      paragraph.firstLineIndent = undefined;
      paragraph.hangingIndent = undefined;
      paragraph.spaceBeforePx = undefined;
      paragraph.spaceAfterPx = undefined;
      paragraph.lineSpacing = undefined;
      paragraph.listType = undefined;
      paragraph.listNumId = undefined;
      paragraph.listLevel = undefined;
    } else if (input.style === 'NoSpacing') {
      setPPrChild(pPr, 'w:pStyle', { 'w:val': 'NoSpacing' });
      removePPrChild(pPr, 'w:ind');
      removePPrChild(pPr, 'w:spacing');
      removePPrChild(pPr, 'w:jc');
      paragraph.style = 'NoSpacing';
      paragraph.headingLevel = undefined;
      paragraph.align = 'left';
      paragraph.indent = undefined;
      paragraph.lineSpacing = undefined;
    } else {
      setPPrChild(pPr, 'w:pStyle', { 'w:val': input.style });
      paragraph.style = input.style;
      const heading = /^Heading([1-6])$/.exec(input.style);
      paragraph.headingLevel = heading ? Number(heading[1]) : undefined;
    }
  }

  if (input.shading !== undefined) {
    const trimmed = input.shading.trim();
    if (!trimmed) {
      removePPrChild(pPr, 'w:shd');
      paragraph.shading = undefined;
    } else {
      const fill = trimmed.replace('#', '').toUpperCase();
      const shd = setPPrChild(pPr, 'w:shd', { 'w:val': 'clear', 'w:color': 'auto', 'w:fill': fill });
      shd.attrs['w:fill'] = fill;
      paragraph.shading = `#${fill}`;
    }
  }

  if (input.listType !== undefined) {
    if (input.listType === null) {
      removePPrChild(pPr, 'w:numPr');
      if (paragraph.indent === 720 && paragraph.hangingIndent === 360) {
        paragraph.indent = undefined;
        paragraph.hangingIndent = undefined;
        removePPrChild(pPr, 'w:ind');
      }
      paragraph.listType = undefined;
      paragraph.listNumId = undefined;
      paragraph.listLevel = undefined;
    } else {
      const entries = (document.packageEntries ??= new Map());
      const ids = ensureNumberingPart(entries, input.listVariant);
      const chosenNumId = input.listVariant && ids.variantId
        ? ids.variantId
        : (input.listType === 'bullet' ? ids.bullet : ids.number);
      const numPr: XmlNode = {
        name: 'w:numPr', attrs: {}, text: '', children: [
          { name: 'w:ilvl', attrs: { 'w:val': '0' }, text: '', children: [] },
          { name: 'w:numId', attrs: { 'w:val': String(chosenNumId) }, text: '', children: [] },
        ],
      };
      removePPrChild(pPr, 'w:numPr');
      insertOrdered(pPr, numPr);
      if (!paragraph.indent && !findChild(pPr, 'w:ind')) {
        paragraph.indent = 720;
        paragraph.hangingIndent = 360;
        setPPrChild(pPr, 'w:ind', { 'w:left': '720', 'w:hanging': '360' });
      }
      paragraph.listType = input.listType;
      paragraph.listNumId = String(chosenNumId);
      paragraph.listLevel = 0;
      document.numberingFormats = parseNumberingFormats(entries);
    }
  }

  if (input.multilevel) {
    const entries = (document.packageEntries ??= new Map());
    const ids = ensureNumberingPart(entries);
    const level = Math.max(0, Math.min(8, paragraph.listLevel ?? 0));
    const numId = input.multilevel === 'paren' ? ids.parenList : input.multilevel === 'bullet' ? ids.bulletList : ids.multilevel;
    const numPr: XmlNode = {
      name: 'w:numPr', attrs: {}, text: '', children: [
        { name: 'w:ilvl', attrs: { 'w:val': String(level) }, text: '', children: [] },
        { name: 'w:numId', attrs: { 'w:val': String(numId) }, text: '', children: [] },
      ],
    };
    removePPrChild(pPr, 'w:numPr');
    insertOrdered(pPr, numPr);
    paragraph.listType = 'number';
    paragraph.listLevel = level;
    paragraph.listNumId = String(numId);
  }

  if (input.bidi !== undefined) {
    if (input.bidi) {
      setPPrChild(pPr, 'w:bidi', { 'w:val': '1' });
      paragraph.rtl = true;
    } else {
      removePPrChild(pPr, 'w:bidi');
      paragraph.rtl = undefined;
    }
  }

  if (input.specialIndent !== undefined) {
    const ind = setPPrChild(pPr, 'w:ind', {});
    delete ind.attrs['w:firstLine'];
    delete ind.attrs['w:hanging'];
    paragraph.firstLineIndent = undefined;
    paragraph.hangingIndent = undefined;
    if (input.specialIndent === 'firstLine') {
      ind.attrs['w:firstLine'] = '720';
      paragraph.firstLineIndent = 720;
    } else if (input.specialIndent === 'hanging') {
      ind.attrs['w:hanging'] = '720';
      paragraph.hangingIndent = 720;
    }
  }

  if (input.firstLineIndent !== undefined) {
    const ind = setPPrChild(pPr, 'w:ind', {});
    delete ind.attrs['w:firstLine'];
    delete ind.attrs['w:hanging'];
    paragraph.hangingIndent = undefined;
    if (input.firstLineIndent && input.firstLineIndent > 0) {
      const val = Math.max(0, Math.min(4320, Math.round(input.firstLineIndent)));
      ind.attrs['w:firstLine'] = String(val);
      paragraph.firstLineIndent = val;
    } else {
      paragraph.firstLineIndent = undefined;
    }
  }

  if (input.hangingIndent !== undefined) {
    const ind = setPPrChild(pPr, 'w:ind', {});
    delete ind.attrs['w:firstLine'];
    delete ind.attrs['w:hanging'];
    paragraph.firstLineIndent = undefined;
    if (input.hangingIndent && input.hangingIndent > 0) {
      const val = Math.max(0, Math.min(4320, Math.round(input.hangingIndent)));
      ind.attrs['w:hanging'] = String(val);
      paragraph.hangingIndent = val;
    } else {
      paragraph.hangingIndent = undefined;
    }
  }

  if (input.tabs !== undefined) {
    removePPrChild(pPr, 'w:tabs');
    if (input.tabs && input.tabs.length > 0) {
      const normalized = [...input.tabs]
        .filter((t) => Number.isFinite(t.posPx) && t.posPx > 0)
        .sort((a, b) => a.posPx - b.posPx);
      if (normalized.length) {
        const tabsNode: XmlNode = {
          name: 'w:tabs',
          attrs: {},
          text: '',
          children: normalized.map((t) => {
            const attrs: Record<string, string> = {
              'w:val': t.align,
              'w:pos': String(Math.round(t.posPx * 15)),
            };
            if (t.leader && t.leader !== 'none') attrs['w:leader'] = t.leader;
            return { name: 'w:tab', attrs, text: '', children: [] };
          }),
        };
        insertOrdered(pPr, tabsNode);
        paragraph.tabs = normalized.map((t) => ({ ...t }));
      } else {
        paragraph.tabs = undefined;
      }
    } else {
      paragraph.tabs = undefined;
    }
  }

  return true;
}

export function insertPageBreak(document: WordDocument, afterBlockIndex?: number): number {
  const body = document.xmlRoot ? findChild(document.xmlRoot, 'w:body') : null;
  if (!body) return -1;
  const paragraph: XmlNode = {
    name: 'w:p', attrs: {}, text: '', children: [
      {
        name: 'w:r', attrs: {}, text: '', children: [
          { name: 'w:br', attrs: { 'w:type': 'page' }, text: '', children: [] },
        ]
      },
    ],
  };
  const anchorBlock = afterBlockIndex !== undefined && afterBlockIndex >= 0 && afterBlockIndex < document.blocks.length
    ? document.blocks[afterBlockIndex]
    : undefined;
  const anchorNode = anchorBlock?.kind === 'paragraph' ? anchorBlock.paragraph.xmlNode : anchorBlock?.kind === 'table' ? anchorBlock.xmlNode : undefined;
  const anchorPos = anchorNode ? body.children.indexOf(anchorNode) : -1;
  if (anchorPos >= 0 && afterBlockIndex !== undefined) {
    body.children.splice(anchorPos + 1, 0, paragraph);
    document.blocks.splice(afterBlockIndex + 1, 0, { kind: 'paragraph', paragraph: { runs: [{ text: '', pageBreak: true }], xmlNode: paragraph }, sectionIndex: anchorBlock?.sectionIndex });
    return afterBlockIndex + 1;
  }
  const sections = body.children
    .map((child, index) => (child.name === 'w:sectPr' ? index : -1))
    .filter((index) => index >= 0);
  const at = sections.length ? sections[sections.length - 1] : body.children.length;
  body.children.splice(at, 0, paragraph);
  const lastSec = document.blocks[document.blocks.length - 1]?.sectionIndex;
  document.blocks.push({ kind: 'paragraph', paragraph: { runs: [{ text: '', pageBreak: true }], xmlNode: paragraph }, sectionIndex: lastSec });
  return document.blocks.length - 1;
}

/** Insert a column break (&lt;w:br w:type="column"/&gt;) after the active block. */
export function insertColumnBreak(document: WordDocument, afterBlockIndex?: number): number {
  const body = document.xmlRoot ? findChild(document.xmlRoot, 'w:body') : null;
  if (!body) return -1;
  const paragraph: XmlNode = {
    name: 'w:p', attrs: {}, text: '', children: [
      {
        name: 'w:r', attrs: {}, text: '', children: [
          { name: 'w:br', attrs: { 'w:type': 'column' }, text: '', children: [] },
        ],
      },
    ],
  };
  const anchorBlock = afterBlockIndex !== undefined && afterBlockIndex >= 0 && afterBlockIndex < document.blocks.length
    ? document.blocks[afterBlockIndex]
    : undefined;
  const anchorNode = anchorBlock?.kind === 'paragraph' ? anchorBlock.paragraph.xmlNode : anchorBlock?.kind === 'table' ? anchorBlock.xmlNode : undefined;
  const anchorPos = anchorNode ? body.children.indexOf(anchorNode) : -1;
  if (anchorPos >= 0 && afterBlockIndex !== undefined) {
    body.children.splice(anchorPos + 1, 0, paragraph);
    document.blocks.splice(afterBlockIndex + 1, 0, {
      kind: 'paragraph',
      paragraph: { runs: [{ text: '', columnBreak: true }], xmlNode: paragraph },
      sectionIndex: anchorBlock?.sectionIndex,
    });
    return afterBlockIndex + 1;
  }
  const sections = body.children
    .map((child, index) => (child.name === 'w:sectPr' ? index : -1))
    .filter((index) => index >= 0);
  const at = sections.length ? sections[sections.length - 1] : body.children.length;
  body.children.splice(at, 0, paragraph);
  const lastSec = document.blocks[document.blocks.length - 1]?.sectionIndex;
  document.blocks.push({
    kind: 'paragraph',
    paragraph: { runs: [{ text: '', columnBreak: true }], xmlNode: paragraph },
    sectionIndex: lastSec,
  });
  return document.blocks.length - 1;
}

/** Inserts an editable blank page at the cursor (or end of document). */
export function insertBlankPage(document: WordDocument, afterBlockIndex?: number): number {
  const body = document.xmlRoot ? findChild(document.xmlRoot, 'w:body') : null;
  if (!body) return -1;
  const atEnd = afterBlockIndex === undefined || afterBlockIndex < 0 || afterBlockIndex >= document.blocks.length - 1;
  const breakIndex = insertPageBreak(document, afterBlockIndex);
  if (breakIndex < 0) return -1;
  const blankNode: XmlNode = {
    name: 'w:p', attrs: {}, text: '', children: [
      { name: 'w:r', attrs: {}, text: '', children: [{ name: 'w:t', attrs: {}, text: '', children: [] }] },
    ],
  };
  const breakBlock = document.blocks[breakIndex];
  const breakNode = breakBlock?.kind === 'paragraph' ? breakBlock.paragraph.xmlNode : undefined;
  const bodyBreakPos = breakNode ? body.children.indexOf(breakNode) : -1;
  if (bodyBreakPos >= 0) {
    body.children.splice(bodyBreakPos + 1, 0, blankNode);
  } else {
    const sections = body.children.map((c, idx) => (c.name === 'w:sectPr' ? idx : -1)).filter((idx) => idx >= 0);
    body.children.splice(sections.length ? sections[sections.length - 1] : body.children.length, 0, blankNode);
  }
  const blankPos = breakIndex + 1;
  document.blocks.splice(blankPos, 0, { kind: 'paragraph', paragraph: { runs: [{ text: '' }], xmlNode: blankNode } });
  if (!atEnd) insertPageBreak(document, blankPos);
  return blankPos;
}

export function paragraphHasPageBreak(paragraph: WordParagraph): boolean {
  return paragraph.runs.some((run) => run.pageBreak);
}

export function sortBodyParagraphs(document: WordDocument, fromIndex: number): boolean {
  const body = document.xmlRoot ? findChild(document.xmlRoot, 'w:body') : null;
  if (!body) return false;
  const targets: Array<{ blockIndex: number; node: XmlNode; text: string }> = [];
  document.blocks.forEach((block, index) => {
    if (index < fromIndex || block.kind !== 'paragraph' || !block.paragraph.xmlNode) return;
    targets.push({ blockIndex: index, node: block.paragraph.xmlNode, text: acceptedTextOf(block.paragraph) });
  });
  if (targets.length < 2) return false;
  const sorted = [...targets].sort((left, right) => left.text.localeCompare(right.text, 'vi'));
  const nodes = new Set(targets.map((item) => item.node));
  let cursor = 0;
  body.children = body.children.map((child) => nodes.has(child) ? sorted[cursor++].node : child);
  const slots = targets.map((item) => item.blockIndex);
  const ordered = sorted.map((item) => document.blocks[item.blockIndex]);
  slots.forEach((slot, index) => { document.blocks[slot] = ordered[index]; });
  return true;
}

function acceptedTextOf(paragraph: WordParagraph): string {
  return paragraph.runs.filter((run) => !run.imagePath && !run.videoUrl && !run.textBox && !run.pageBreak)
    .map((run) => run.text).join('');
}

function ensureParagraphProperties(node: XmlNode): XmlNode {
  let pPr = findChild(node, 'w:pPr');
  if (!pPr) {
    pPr = { name: 'w:pPr', attrs: {}, text: '', children: [] };
    node.children.unshift(pPr);
  }
  return pPr;
}

function setPPrChild(pPr: XmlNode, name: string, attrs: Record<string, string>): XmlNode {
  const existing = findChild(pPr, name);
  if (existing) {
    for (const [key, value] of Object.entries(attrs)) existing.attrs[key] = value;
    return existing;
  }
  const node: XmlNode = { name, attrs: { ...attrs }, text: '', children: [] };
  insertOrdered(pPr, node);
  return node;
}

function insertOrdered(pPr: XmlNode, node: XmlNode): void {
  const order = PPR_ORDER.indexOf(node.name);
  const at = pPr.children.findIndex((child) => {
    const childOrder = PPR_ORDER.indexOf(child.name);
    return childOrder >= 0 && order >= 0 && childOrder > order;
  });
  pPr.children.splice(at < 0 ? pPr.children.length : at, 0, node);
}

function removePPrChild(pPr: XmlNode, name: string): void {
  pPr.children = pPr.children.filter((child) => child.name !== name);
}

const LIST_VARIANT_DEFS: Record<ListVariant, { numId: number; numFmt: string; lvlText: string }> = {
  disc: { numId: 9001, numFmt: 'bullet', lvlText: '•' },
  circle: { numId: 9010, numFmt: 'bullet', lvlText: '◦' },
  square: { numId: 9011, numFmt: 'bullet', lvlText: '▪' },
  diamond: { numId: 9012, numFmt: 'bullet', lvlText: '❖' },
  check: { numId: 9013, numFmt: 'bullet', lvlText: '✓' },
  decimal: { numId: 9002, numFmt: 'decimal', lvlText: '%1.' },
  lowerAlpha: { numId: 9014, numFmt: 'lowerLetter', lvlText: '%1.' },
  upperAlpha: { numId: 9015, numFmt: 'upperLetter', lvlText: '%1.' },
  lowerRoman: { numId: 9016, numFmt: 'lowerRoman', lvlText: '%1.' },
  upperRoman: { numId: 9017, numFmt: 'upperRoman', lvlText: '%1.' },
};

function ensureNumberingPart(entries: Map<string, Uint8Array>, variant?: ListVariant): {
  bullet: number; number: number; multilevel: number; parenList: number; bulletList: number; variantId?: number;
} {
  const path = 'word/numbering.xml';
  let xml = entries.get(path) ? new TextDecoder('utf-8').decode(entries.get(path)) : '';
  if (!xml) {
    xml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"></w:numbering>';
  } else if (/<w:numbering([^>]*)\/>/.test(xml)) {
    xml = xml.replace(/<w:numbering([^>]*)\/>/, '<w:numbering$1></w:numbering>');
  }

  const usedIds = new Set<number>();
  for (const match of xml.matchAll(/\bw:(?:abstractNumId|numId)="(\d+)"/g)) {
    usedIds.add(Number(match[1]));
  }
  const hasNumWithTag = (id: number, tag: string): boolean => {
    const absMatch = new RegExp(`<w:num\\b[^>]*\\bw:numId="${id}"[^>]*>[\\s\\S]*?<w:abstractNumId\\b[^>]*\\bw:val="(\\d+)"`).exec(xml);
    if (!absMatch) return false;
    const absSection = new RegExp(`<w:abstractNum\\b[^>]*\\bw:abstractNumId="${absMatch[1]}"[\\s\\S]*?</w:abstractNum>`).exec(xml);
    return Boolean(absSection?.[0].includes(tag));
  };
  const allocateId = (preferred: number, markerText: string): { id: number; exists: boolean } => {
    if (hasNumWithTag(preferred, markerText)) return { id: preferred, exists: true };
    if (!usedIds.has(preferred)) {
      usedIds.add(preferred);
      return { id: preferred, exists: false };
    }
    let next = Math.max(9020, ...usedIds) + 1;
    while (usedIds.has(next)) next++;
    usedIds.add(next);
    return { id: next, exists: false };
  };
  const insertDef = (abstractXml: string, numId: number): void => {
    const firstNumMatch = /<w:num[\s>]/.exec(xml);
    if (firstNumMatch) {
      xml = xml.slice(0, firstNumMatch.index) + abstractXml + xml.slice(firstNumMatch.index);
    } else if (xml.includes('</w:numbering>')) {
      xml = xml.replace('</w:numbering>', `${abstractXml}</w:numbering>`);
    } else {
      xml += abstractXml;
    }
    const numXml = `<w:num w:numId="${numId}"><w:abstractNumId w:val="${numId}"/></w:num>`;
    xml = xml.includes('</w:numbering>') ? xml.replace('</w:numbering>', `${numXml}</w:numbering>`) : `${xml}${numXml}`;
  };

  const bulletAlloc = allocateId(BULLET_NUM_ID, '<w:numFmt w:val="bullet"/><w:lvlText w:val="•"/>');
  if (!bulletAlloc.exists) {
    insertDef(singleLevelAbstract(bulletAlloc.id, 'bullet', '•'), bulletAlloc.id);
  }
  const numberAlloc = allocateId(NUMBER_NUM_ID, '<w:numFmt w:val="decimal"/><w:lvlText w:val="%1."/>');
  if (!numberAlloc.exists) {
    insertDef(singleLevelAbstract(numberAlloc.id, 'decimal', '%1.'), numberAlloc.id);
  }

  let variantId: number | undefined;
  if (variant) {
    const def = LIST_VARIANT_DEFS[variant];
    const marker = `<w:numFmt w:val="${def.numFmt}"/><w:lvlText w:val="${def.lvlText}"/>`;
    const alloc = allocateId(def.numId, marker);
    if (!alloc.exists) {
      insertDef(singleLevelAbstract(alloc.id, def.numFmt, def.lvlText), alloc.id);
    }
    variantId = alloc.id;
  }

  const multiIds: number[] = [];
  for (const def of MULTILEVEL_DEFS) {
    const marker = `<w:numFmt w:val="${def.levels[0][0]}"/><w:lvlText w:val="${def.levels[0][1]}"/>`;
    const alloc = allocateId(def.id, marker);
    if (!alloc.exists) {
      insertDef(multilevelNumbering({ ...def, id: alloc.id }), alloc.id);
    }
    multiIds.push(alloc.id);
  }

  entries.set(path, new TextEncoder().encode(xml));
  ensureNumberingRelationship(entries);
  ensureNumberingContentType(entries);
  return {
    bullet: bulletAlloc.id,
    number: numberAlloc.id,
    multilevel: multiIds[0],
    parenList: multiIds[1],
    bulletList: multiIds[2],
    variantId,
  };
}

type MultilevelDef = { id: number; levels: Array<[format: string, text: string]> };

/** Word's List Library: 1./1.1./1.1.1., 1)/a)/i) and a bullet outline. */
const MULTILEVEL_DEFS: MultilevelDef[] = [
  { id: MULTILEVEL_NUM_ID, levels: [['decimal', '%1.'], ['lowerLetter', '%1.%2.'], ['lowerRoman', '%1.%2.%3.']] },
  { id: 9004, levels: [['decimal', '%1)'], ['lowerLetter', '%2)'], ['lowerRoman', '%3)']] },
  { id: 9005, levels: [['bullet', '❖'], ['bullet', '➢'], ['bullet', '▪']] },
];

function singleLevelAbstract(id: number, numFmt: string, lvlText: string): string {
  return `<w:abstractNum w:abstractNumId="${id}"><w:lvl w:ilvl="0"><w:start w:val="1"/>`
    + `<w:numFmt w:val="${numFmt}"/><w:lvlText w:val="${lvlText}"/><w:lvlJc w:val="left"/>`
    + `<w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr></w:lvl></w:abstractNum>`;
}

function multilevelNumbering(def: MultilevelDef): string {
  const level = ([format, text]: [string, string], ilvl: number): string =>
    `<w:lvl w:ilvl="${ilvl}"><w:start w:val="1"/><w:numFmt w:val="${format}"/>`
    + `<w:lvlText w:val="${text}"/><w:lvlJc w:val="left"/>`
    + `<w:pPr><w:ind w:left="${720 * (ilvl + 1)}" w:hanging="360"/></w:pPr></w:lvl>`;
  return `<w:abstractNum w:abstractNumId="${def.id}">`
    + def.levels.map(level).join('')
    + '</w:abstractNum>';
}

function ensureNumberingRelationship(entries: Map<string, Uint8Array>): void {
  const path = 'word/_rels/document.xml.rels';
  const rels = entries.get(path) ? new TextDecoder('utf-8').decode(entries.get(path)) : '';
  if (!rels.includes('numbering.xml')) {
    const { xml } = insertRelationshipXml(rels, REL_NUMBERING, 'numbering.xml', { id: 'rIdNumbering' });
    entries.set(path, new TextEncoder().encode(xml));
  }
}

function ensureNumberingContentType(entries: Map<string, Uint8Array>): void {
  const path = '[Content_Types].xml';
  const types = entries.get(path) ? new TextDecoder('utf-8').decode(entries.get(path)) : '';
  const xml = ensureContentTypeXml(types, 'Override', '/word/numbering.xml', CONTENT_TYPE_NUMBERING);
  entries.set(path, new TextEncoder().encode(xml));
}

export function setParagraphBorders(document: WordDocument, blockIndex: number, mode: ParagraphBorderMode): boolean {
  const block = document.blocks[blockIndex];
  if (!block || block.kind !== 'paragraph') return false;
  const node = block.paragraph.xmlNode;
  if (!node) return false;
  const paragraph = block.paragraph;
  const pPr = ensureParagraphProperties(node);
  removePPrChild(pPr, 'w:pBdr');
  if (mode === 'none') {
    paragraph.borders = undefined;
    paragraph.borderSides = undefined;
    return true;
  }
  const edges: Array<'top' | 'bottom' | 'left' | 'right'> = mode === 'bottom' ? ['bottom']
    : mode === 'top' ? ['top']
      : mode === 'left' ? ['left']
        : mode === 'right' ? ['right']
          : mode === 'horizontal' ? ['top', 'bottom']
            : ['top', 'left', 'bottom', 'right'];
  const borders: XmlNode = {
    name: 'w:pBdr', attrs: {}, text: '',
    children: edges.map((side) => ({
      name: `w:${side}`,
      attrs: { 'w:val': 'single', 'w:sz': '4', 'w:space': '1', 'w:color': '000000' },
      text: '', children: [],
    })),
  };
  insertOrdered(pPr, borders);
  const sides: NonNullable<WordParagraph['borderSides']> = {};
  for (const side of edges) sides[side] = '1px solid #000000';
  paragraph.borderSides = sides;
  paragraph.borders = true;
  return true;
}

export function toggleParagraphBorders(document: WordDocument, blockIndex: number): boolean {
  const block = document.blocks[blockIndex];
  if (!block || block.kind !== 'paragraph') return false;
  return setParagraphBorders(document, blockIndex, block.paragraph.borders ? 'none' : 'outside');
}
