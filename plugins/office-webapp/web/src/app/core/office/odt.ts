import { attr, descendants, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import { findZipEntry, readZip } from '../binary/zip';
import type { WordBlock, WordCellSpan, WordCellStyle, WordDocument, WordParagraph, WordRun } from './types';
import { sanitizeLinkUrl } from './url-safety';
import type { WordNote } from './word-notes';
import { buildSyntheticWordPackage } from './word-synthetic';

interface OdtStyleDef {
  parent?: string;
  align?: WordParagraph['align'];
  indentTwips?: number;
  indentRightTwips?: number;
  firstLineTwips?: number;
  spaceBeforePx?: number;
  spaceAfterPx?: number;
  lineSpacing?: number;
  pageBreakBefore?: boolean;
  shading?: string;
  bold?: boolean;
  italic?: boolean;
  underline?: boolean;
  strike?: boolean;
  caps?: boolean;
  smallCaps?: boolean;
  color?: string;
  runShading?: string;
  sizePt?: number;
  font?: string;
  vertAlign?: 'superscript' | 'subscript';
  colWidthPx?: number;
  cellStyle?: WordCellStyle;
}

/**
 * Pure TypeScript OpenDocument Text (`.odt`) reader supporting `styles.xml`,
 * `content.xml`, headings, multi-level bullet/numbered lists, spans, links,
 * tables with column widths and merged cells, embedded images, headers/footers,
 * and footnotes/endnotes.
 */
export async function parseOdt(buffer: ArrayBuffer | Uint8Array): Promise<WordDocument> {
  const zip = await readZip(buffer);
  const contentEntry = findZipEntry(zip.entries, 'content.xml');
  if (!contentEntry) {
    throw new Error('OFFICE_DOCX_PARSE_FAILED');
  }
  const stylesEntry = findZipEntry(zip.entries, 'styles.xml');
  const contentRoot = parseXml(new TextDecoder('utf-8').decode(contentEntry.data));
  const stylesRoot = stylesEntry ? parseXml(new TextDecoder('utf-8').decode(stylesEntry.data)) : null;

  const styles = new Map<string, OdtStyleDef>();
  const listKinds = new Map<string, 'bullet' | 'number'>();
  let pageSize = { width: 816, height: 1056 };
  let pageMargins = { top: 96, bottom: 96, left: 96, right: 96 };
  let headerText = '';
  let footerText = '';

  const readStyleContainer = (root: XmlNode | null): void => {
    if (!root) return;
    for (const st of descendants(root, 'style:style')) {
      const name = attr(st, 'style:name');
      if (!name) continue;
      const family = attr(st, 'style:family') ?? '';
      const parsed = parseOdtStyleNode(st);
      if (family) styles.set(`${family}:${name}`, parsed);
      if (!styles.has(name) || family === 'paragraph' || family === 'text') styles.set(name, parsed);
    }
    for (const ls of descendants(root, 'text:list-style')) {
      const name = attr(ls, 'style:name');
      if (!name) continue;
      const hasNum = descendants(ls, 'text:list-level-style-number').length > 0;
      listKinds.set(name, hasNum ? 'number' : 'bullet');
    }
    const pageProps = descendants(root, 'style:page-layout-properties')[0];
    if (pageProps) {
      const w = lengthToPx(attr(pageProps, 'fo:page-width'));
      const h = lengthToPx(attr(pageProps, 'fo:page-height'));
      if (w && h) pageSize = { width: Math.round(w), height: Math.round(h) };
      const mt = lengthToPx(attr(pageProps, 'fo:margin-top'));
      const mb = lengthToPx(attr(pageProps, 'fo:margin-bottom'));
      const ml = lengthToPx(attr(pageProps, 'fo:margin-left'));
      const mr = lengthToPx(attr(pageProps, 'fo:margin-right'));
      pageMargins = {
        top: mt ? Math.round(mt) : 96,
        bottom: mb ? Math.round(mb) : 96,
        left: ml ? Math.round(ml) : 96,
        right: mr ? Math.round(mr) : 96,
      };
    }
    const masterPage = descendants(root, 'style:master-page')[0];
    if (masterPage) {
      const hdr = findChild(masterPage, 'style:header');
      const ftr = findChild(masterPage, 'style:footer');
      if (hdr && !headerText) headerText = textOf(hdr).trim();
      if (ftr && !footerText) footerText = textOf(ftr).trim();
    }
  };
  readStyleContainer(stylesRoot);
  readStyleContainer(contentRoot);

  const resolveStyle = (name: string | undefined, family?: string): OdtStyleDef => {
    const chain: OdtStyleDef[] = [];
    let current = name;
    const seen = new Set<string>();
    while (current && !seen.has(current)) {
      seen.add(current);
      const def = (family ? styles.get(`${family}:${current}`) : undefined) ?? styles.get(current);
      if (!def) break;
      chain.push(def);
      current = def.parent;
    }
    const merged: OdtStyleDef = {};
    for (const def of chain.reverse()) {
      for (const [k, v] of Object.entries(def)) {
        if (v !== undefined && k !== 'parent') (merged as Record<string, unknown>)[k] = v;
      }
    }
    return merged;
  };

  const packageEntries = new Map<string, Uint8Array>();
  const warnings = [...(zip.warnings ?? []), 'OFFICE_LEGACY_FORMAT_READONLY'];
  let mediaIndex = 1;
  const footnotes: WordNote[] = [];
  const endnotes: WordNote[] = [];
  const blocks: WordBlock[] = [];

  const copyPicture = (href: string | undefined): { path: string; unsupported?: string } | null => {
    if (!href) return null;
    const entry = findZipEntry(zip.entries, href);
    if (!entry) return null;
    const extMatch = /\.([a-zA-Z0-9]+)$/.exec(entry.path);
    const ext = extMatch ? extMatch[1].toLowerCase() : 'png';
    if (ext === 'emf' || ext === 'wmf') {
      if (!warnings.includes('OFFICE_VECTOR_IMAGE_UNSUPPORTED')) warnings.push('OFFICE_VECTOR_IMAGE_UNSUPPORTED');
      return { path: `word/media/image${mediaIndex++}.${ext}`, unsupported: ext.toUpperCase() };
    }
    const target = `word/media/image${mediaIndex++}.${ext}`;
    packageEntries.set(target, entry.data);
    return { path: target };
  };

  const rawContentXml = new TextDecoder('utf-8').decode(contentEntry.data);
  const orderedRoot = parseXmlOrderedTree(rawContentXml);

  const parseOdtParagraph = (
    pNode: OrderedElement,
    listCtx?: { kind: 'bullet' | 'number'; level: number },
  ): WordParagraph => {
    const styleName = pNode.attrs['text:style-name'];
    const resolved = resolveStyle(styleName, 'paragraph');
    const isHeading = pNode.name === 'text:h';
    const headingLevel = isHeading ? Math.min(6, Math.max(1, Number(pNode.attrs['text:outline-level'] ?? 1))) : undefined;
    const blockIdx = blocks.length;
    const runs = parseOrderedOdtInline(
      pNode.children,
      resolved,
      (n) => resolveStyle(n, 'text'),
      copyPicture,
      footnotes,
      endnotes,
      blockIdx,
    );

    return {
      style: headingLevel ? `Heading${headingLevel}` : styleName,
      headingLevel,
      align: resolved.align,
      indent: resolved.indentTwips,
      indentRight: resolved.indentRightTwips,
      firstLineIndent: resolved.firstLineTwips,
      spaceBeforePx: resolved.spaceBeforePx,
      spaceAfterPx: resolved.spaceAfterPx,
      lineSpacing: resolved.lineSpacing,
      pageBreakBefore: resolved.pageBreakBefore || undefined,
      shading: resolved.shading,
      listType: listCtx?.kind,
      listLevel: listCtx ? listCtx.level : undefined,
      runs: runs.length ? runs : [{ text: '' }],
    };
  };

  const walkTextChildren = (container: OrderedElement, listDepth = 0, listTypeOverride?: 'bullet' | 'number'): void => {
    for (const child of orderedChildElements(container)) {
      if (child.name === 'text:tracked-changes' || child.name === 'office:annotation') {
        continue;
      }
      if (child.name === 'text:p' || child.name === 'text:h') {
        blocks.push({
          kind: 'paragraph',
          paragraph: parseOdtParagraph(child, listTypeOverride ? { kind: listTypeOverride, level: Math.max(0, listDepth - 1) } : undefined),
        });
      } else if (child.name === 'text:list') {
        const listStyle = child.attrs['text:style-name'];
        const kind = (listStyle ? listKinds.get(listStyle) : undefined) ?? listTypeOverride ?? 'bullet';
        for (const item of orderedChildElements(child, 'text:list-item')) {
          walkTextChildren(item, listDepth + 1, kind);
        }
      } else if (child.name === 'table:table') {
        blocks.push(parseOdtTable(child));
      } else if (child.name === 'text:section' || child.name === 'text:table-of-content'
        || child.name === 'text:index-body' || child.name === 'text:index-title') {
        walkTextChildren(child, listDepth, listTypeOverride);
      }
    }
  };

  const parseOdtTable = (tblNode: OrderedElement): Extract<WordBlock, { kind: 'table' }> => {
    const colWidthsPx: number[] = [];
    const columnNodes = [
      ...orderedChildElements(tblNode, 'table:table-column'),
      ...orderedChildElements(tblNode, 'table:table-columns').flatMap((grp) => orderedChildElements(grp, 'table:table-column')),
    ];
    for (const col of columnNodes) {
      const repeat = Math.max(1, Number(col.attrs['table:number-columns-repeated'] ?? 1));
      const styleDef = resolveStyle(col.attrs['table:style-name'], 'table-column');
      const width = styleDef.colWidthPx ?? 120;
      for (let r = 0; r < Math.min(repeat, 64); r++) colWidthsPx.push(width);
    }
    const gridTotal = colWidthsPx.reduce((s, w) => s + w, 0);
    const grid = colWidthsPx.length && gridTotal > 0
      ? colWidthsPx.map((w) => Math.round((w / gridTotal) * 10000) / 100)
      : undefined;

    const rows: WordParagraph[][][] = [];
    const cellStyles: (WordCellStyle | undefined)[][] = [];
    const cellSpans: (WordCellSpan | undefined)[][] = [];
    let headerRows = 0;

    const collectRow = (tr: OrderedElement, isHeader: boolean): void => {
      if (isHeader) headerRows++;
      const rowCells: WordParagraph[][] = [];
      const rowStyle: (WordCellStyle | undefined)[] = [];
      const rowSpan: (WordCellSpan | undefined)[] = [];
      let horizCoverRemaining = 0;
      for (const cell of orderedChildElements(tr)) {
        if (cell.name === 'table:table-cell') {
          const repeat = Math.max(1, Number(cell.attrs['table:number-columns-repeated'] ?? 1));
          const colSpan = Number(cell.attrs['table:number-columns-spanned'] ?? 1);
          const rowSpanAttr = Number(cell.attrs['table:number-rows-spanned'] ?? 1);
          const styleDef = resolveStyle(cell.attrs['table:style-name'], 'table-cell');
          const paragraphs: WordParagraph[] = [];
          const walkCellList = (listNode: OrderedElement, depth: number, inheritedKind?: 'bullet' | 'number'): void => {
            const ls = listNode.attrs['text:style-name'];
            const kind = (ls ? listKinds.get(ls) : undefined) ?? inheritedKind ?? 'bullet';
            for (const item of orderedChildElements(listNode, 'text:list-item')) {
              for (const lc of orderedChildElements(item)) {
                if (lc.name === 'text:p' || lc.name === 'text:h') {
                  paragraphs.push(parseOdtParagraph(lc, { kind, level: depth }));
                } else if (lc.name === 'text:list') {
                  walkCellList(lc, depth + 1, kind);
                }
              }
            }
          };
          for (const child of orderedChildElements(cell)) {
            if (child.name === 'text:p' || child.name === 'text:h') {
              paragraphs.push(parseOdtParagraph(child));
            } else if (child.name === 'text:list') {
              walkCellList(child, 0);
            }
          }
          const spanObj: WordCellSpan | undefined = (colSpan > 1 || rowSpanAttr > 1) ? {
            ...(colSpan > 1 ? { colSpan } : {}),
            ...(rowSpanAttr > 1 ? { vMerge: 'restart' } : {}),
          } : undefined;
          for (let r = 0; r < Math.min(repeat, 32); r++) {
            const cloned = paragraphs.length
              ? paragraphs.map((p) => ({ ...p, runs: p.runs.map((run) => ({ ...run })) }))
              : [{ runs: [{ text: '' }] }];
            rowCells.push(cloned);
            rowStyle.push(styleDef.cellStyle ? { ...styleDef.cellStyle } : undefined);
            rowSpan.push(spanObj ? { ...spanObj } : undefined);
          }
          horizCoverRemaining = Math.max(0, colSpan - 1);
        } else if (cell.name === 'table:covered-table-cell') {
          const repeat = Math.max(1, Math.min(32, Number(cell.attrs['table:number-columns-repeated'] ?? 1)));
          for (let r = 0; r < repeat; r++) {
            if (horizCoverRemaining > 0) {
              horizCoverRemaining--;
              continue;
            }
            rowCells.push([{ runs: [{ text: '' }] }]);
            rowStyle.push(undefined);
            rowSpan.push({ vMerge: 'continue' });
          }
        }
      }
      if (rowCells.length) {
        rows.push(rowCells);
        cellStyles.push(rowStyle);
        cellSpans.push(rowSpan);
      }
    };

    for (const child of orderedChildElements(tblNode)) {
      if (child.name === 'table:table-header-rows') {
        for (const tr of orderedChildElements(child, 'table:table-row')) collectRow(tr, true);
      } else if (child.name === 'table:table-row') {
        collectRow(child, false);
      }
    }

    return {
      kind: 'table',
      rows,
      grid,
      colWidthsPx: colWidthsPx.length ? colWidthsPx : undefined,
      tableWidthPx: colWidthsPx.length ? Math.round(colWidthsPx.reduce((s, w) => s + w, 0) * 100) / 100 : undefined,
      headerRows: headerRows || undefined,
      cellStyles,
      cellSpans,
    };
  };

  const officeText = findFirstOrderedElement(orderedRoot, 'office:text');
  if (officeText) walkTextChildren(officeText);
  if (!blocks.length) blocks.push({ kind: 'paragraph', paragraph: { runs: [] } });

  const wordCount = blocks.reduce((sum, b) => {
    const countP = (p: WordParagraph) => {
      const t = p.runs.map((r) => r.text).join(' ').trim();
      return t ? t.split(/\s+/).length : 0;
    };
    if (b.kind === 'paragraph') return sum + countP(b.paragraph);
    return sum + b.rows.reduce((rs, r) => rs + r.reduce((cs, c) => cs + c.reduce((ps, p) => ps + countP(p), 0), 0), 0);
  }, 0);

  const document: WordDocument = {
    blocks,
    wordCount,
    pageSize,
    pageMargins,
    warnings,
    sourceFormat: 'odt',
    readOnlyLegacy: true,
    packageEntries,
  };
  if (footnotes.length || endnotes.length) {
    document.notes = {
      footnotes,
      endnotes,
      footnoteFormat: 'decimal',
      endnoteFormat: 'lowerRoman',
      footnoteRestart: 'continuous',
      endnoteRestart: 'continuous',
      roots: { footnote: null, endnote: null },
    };
  }
  if (headerText || footerText) {
    document.sections = [{
      index: 0,
      node: { name: 'w:sectPr', attrs: {}, text: '', children: [] },
      headers: headerText ? [{
        kind: 'header', type: 'default', path: 'word/header1.xml',
        xmlRoot: { name: 'w:hdr', attrs: {}, text: '', children: [] },
        text: headerText, hasPageNumber: false,
      }] : [],
      footers: footerText ? [{
        kind: 'footer', type: 'default', path: 'word/footer1.xml',
        xmlRoot: { name: 'w:ftr', attrs: {}, text: '', children: [] },
        text: footerText, hasPageNumber: false,
      }] : [],
      titlePg: false,
      pageNumberFormat: 'decimal',
      columns: 1,
      columnSpace: 720,
      pageWidth: Math.round((pageSize.width / 96) * 1440),
      pageHeight: Math.round((pageSize.height / 96) * 1440),
      orientation: pageSize.width > pageSize.height ? 'landscape' : 'portrait',
      margins: {
        top: Math.round((pageMargins.top / 96) * 1440),
        right: Math.round((pageMargins.right / 96) * 1440),
        bottom: Math.round((pageMargins.bottom / 96) * 1440),
        left: Math.round((pageMargins.left / 96) * 1440),
      },
    }];
  }
  buildSyntheticWordPackage(document);
  return document;
}

function parseOrderedOdtInline(
  nodes: OrderedNode[],
  baseStyle: OdtStyleDef,
  resolveStyle: (name: string | undefined) => OdtStyleDef,
  copyPicture: (href: string | undefined) => { path: string; unsupported?: string } | null,
  footnotes: WordNote[],
  endnotes: WordNote[],
  blockIndexHint: number,
): WordRun[] {
  const runs: WordRun[] = [];
  const walk = (children: OrderedNode[], style: OdtStyleDef, link?: string): void => {
    for (const item of children) {
      if (typeof item === 'string') {
        if (!item) continue;
        runs.push({
          text: item,
          bold: style.bold,
          italic: style.italic,
          underline: style.underline,
          strike: style.strike,
          caps: style.caps,
          smallCaps: style.smallCaps,
          color: style.color,
          shading: style.runShading,
          sizePt: style.sizePt,
          font: style.font,
          vertAlign: style.vertAlign,
          link,
        });
        continue;
      }
      if (item.name === 'office:annotation' || item.name === 'text:tracked-changes' || item.name === 'svg:title' || item.name === 'svg:desc') {
        continue;
      }
      if (item.name === 'text:s') {
        const count = Math.max(1, Number(item.attrs['text:c'] ?? 1));
        runs.push({ text: ' '.repeat(count), font: style.font, sizePt: style.sizePt, link });
      } else if (item.name === 'text:tab') {
        runs.push({ text: '\t', font: style.font, sizePt: style.sizePt, link });
      } else if (item.name === 'text:line-break') {
        runs.push({ text: '\n', font: style.font, sizePt: style.sizePt, link });
      } else if (item.name === 'text:span') {
        walk(item.children, mergeOdtStyles(style, resolveStyle(item.attrs['text:style-name'])), link);
      } else if (item.name === 'text:a') {
        const href = sanitizeLinkUrl(item.attrs['xlink:href']) ?? link;
        walk(item.children, mergeOdtStyles(style, resolveStyle(item.attrs['text:style-name'])), href);
      } else if (item.name === 'draw:frame') {
        const img = item.children.find((c): c is OrderedElement => typeof c !== 'string' && c.name === 'draw:image');
        const pic = copyPicture(img?.attrs['xlink:href']);
        if (pic) {
          const w = lengthToPx(item.attrs['svg:width']);
          const h = lengthToPx(item.attrs['svg:height']);
          const titleNode = item.children.find((c): c is OrderedElement => typeof c !== 'string' && c.name === 'svg:title')
            ?? item.children.find((c): c is OrderedElement => typeof c !== 'string' && c.name === 'svg:desc');
          const alt = titleNode ? orderedText(titleNode).trim() || undefined : undefined;
          runs.push({
            text: '',
            imagePath: pic.path,
            imageWidth: w ? Math.round(w) : 240,
            imageHeight: h ? Math.round(h) : 160,
            unsupportedImageFormat: pic.unsupported,
            alt,
          });
        }
      } else if (item.name === 'text:note') {
        const noteClass = item.attrs['text:note-class'] === 'endnote' ? 'endnote' : 'footnote';
        const body = item.children.find((c): c is OrderedElement => typeof c !== 'string' && c.name === 'text:note-body');
        const noteText = body ? orderedText(body).trim() : '';
        const list = noteClass === 'endnote' ? endnotes : footnotes;
        const id = list.length + 1;
        list.push({ id, kind: noteClass, text: noteText, refParagraph: blockIndexHint, numbering: id });
        runs.push({ text: '', noteRef: { kind: noteClass, id, label: String(id) } });
      } else {
        walk(item.children, style, link);
      }
    }
  };
  walk(nodes, baseStyle);
  return runs;
}

type OrderedNode = string | OrderedElement;
interface OrderedElement {
  name: string;
  attrs: Record<string, string>;
  children: OrderedNode[];
}

function orderedChildElements(node: OrderedElement, name?: string): OrderedElement[] {
  const out: OrderedElement[] = [];
  for (const child of node.children) {
    if (typeof child !== 'string' && (!name || child.name === name)) out.push(child);
  }
  return out;
}

function findFirstOrderedElement(node: OrderedElement, name: string): OrderedElement | undefined {
  for (const child of node.children) {
    if (typeof child === 'string') continue;
    if (child.name === name) return child;
    const nested = findFirstOrderedElement(child, name);
    if (nested) return nested;
  }
  return undefined;
}

function decodeOdtEntities(value: string): string {
  return value.replace(/&(#[xX][0-9a-fA-F]+|#[0-9]+|lt|gt|quot|apos|amp);/g, (match, code: string) => {
    if (code.startsWith('#x') || code.startsWith('#X')) {
      const cp = parseInt(code.slice(2), 16);
      return cp > 0 && cp <= 0x10FFFF && !(cp >= 0xD800 && cp <= 0xDFFF) ? String.fromCodePoint(cp) : '';
    }
    if (code.startsWith('#')) {
      const cp = parseInt(code.slice(1), 10);
      return cp > 0 && cp <= 0x10FFFF && !(cp >= 0xD800 && cp <= 0xDFFF) ? String.fromCodePoint(cp) : '';
    }
    switch (code) {
      case 'lt': return '<';
      case 'gt': return '>';
      case 'quot': return '"';
      case 'apos': return "'";
      case 'amp': return '&';
      default: return match;
    }
  });
}

function parseXmlOrderedTree(source: string): OrderedElement {
  const cleaned = source
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, (_m, c: string) =>
      c.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'))
    .replace(/<!--[\s\S]*?-->/g, '')
    .replace(/<\?[\s\S]*?\?>/g, '');
  const root: OrderedElement = { name: '#root', attrs: {}, children: [] };
  const stack: OrderedElement[] = [root];
  const tokenRe = /(<\/?[A-Za-z0-9_.:-]+(?:\s+(?:[^>"']|"[^"]*"|'[^']*')*)?\/?>)|([^<]+)/g;
  for (const m of cleaned.matchAll(tokenRe)) {
    const tag = m[1];
    const txt = m[2];
    if (txt !== undefined) {
      stack[stack.length - 1].children.push(decodeOdtEntities(txt));
      continue;
    }
    if (tag.startsWith('</')) {
      const closeMatch = /^<\/([A-Za-z0-9_.:-]+)/.exec(tag);
      const closeName = closeMatch?.[1];
      if (closeName && stack.length > 1) {
        for (let i = stack.length - 1; i >= 1; i--) {
          if (stack[i].name === closeName) {
            stack.length = i;
            break;
          }
        }
      }
      continue;
    }
    const selfClosing = tag.endsWith('/>');
    const nameMatch = /^<([A-Za-z0-9_.:-]+)/.exec(tag);
    if (!nameMatch) continue;
    const attrs: Record<string, string> = {};
    for (const am of tag.matchAll(/([A-Za-z0-9_.:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')/g)) {
      attrs[am[1]] = decodeOdtEntities(am[2] ?? am[3] ?? '');
    }
    const el: OrderedElement = { name: nameMatch[1], attrs, children: [] };
    stack[stack.length - 1].children.push(el);
    if (!selfClosing) stack.push(el);
  }
  return root;
}

function orderedText(node: OrderedElement): string {
  return node.children.map((c) => (typeof c === 'string' ? c : orderedText(c))).join(' ');
}

function parseOdtStyleNode(st: XmlNode): OdtStyleDef {
  const def: OdtStyleDef = { parent: attr(st, 'style:parent-style-name') ?? undefined };
  const pProps = findChild(st, 'style:paragraph-properties');
  if (pProps) {
    const ta = attr(pProps, 'fo:text-align');
    def.align = ta === 'center' ? 'center' : (ta === 'right' || ta === 'end') ? 'right' : ta === 'justify' ? 'justify' : (ta === 'left' || ta === 'start') ? 'left' : undefined;
    def.indentTwips = lengthToTwips(attr(pProps, 'fo:margin-left'));
    def.indentRightTwips = lengthToTwips(attr(pProps, 'fo:margin-right'));
    def.firstLineTwips = lengthToTwips(attr(pProps, 'fo:text-indent'));
    def.spaceBeforePx = lengthToPx(attr(pProps, 'fo:margin-top'));
    def.spaceAfterPx = lengthToPx(attr(pProps, 'fo:margin-bottom'));
    const lh = attr(pProps, 'fo:line-height');
    if (lh && lh.endsWith('%')) def.lineSpacing = Math.round((Number(lh.slice(0, -1)) / 100) * 100) / 100;
    if (attr(pProps, 'fo:break-before') === 'page') def.pageBreakBefore = true;
    const bg = attr(pProps, 'fo:background-color');
    if (bg && bg !== 'transparent') def.shading = bg;
  }
  const tProps = findChild(st, 'style:text-properties');
  if (tProps) {
    const fw = attr(tProps, 'fo:font-weight');
    if (fw) def.bold = fw === 'bold' || Number(fw) >= 600;
    const fs = attr(tProps, 'fo:font-style');
    if (fs) def.italic = fs === 'italic' || fs === 'oblique';
    const ul = attr(tProps, 'style:text-underline-style');
    if (ul) def.underline = ul !== 'none';
    const stLine = attr(tProps, 'style:text-line-through-style');
    if (stLine) def.strike = stLine !== 'none';
    const col = attr(tProps, 'fo:color');
    if (col && col.startsWith('#')) def.color = col;
    const rbg = attr(tProps, 'fo:background-color');
    if (rbg && rbg !== 'transparent') def.runShading = rbg;
    const pt = lengthToPt(attr(tProps, 'fo:font-size'));
    if (pt) def.sizePt = pt;
    def.font = attr(tProps, 'style:font-name') ?? attr(tProps, 'fo:font-family')?.replace(/['"]/g, '') ?? undefined;
    if (attr(tProps, 'fo:text-transform') === 'uppercase') def.caps = true;
    if (attr(tProps, 'fo:font-variant') === 'small-caps') def.smallCaps = true;
    const pos = attr(tProps, 'style:text-position');
    if (pos) {
      if (pos.startsWith('super') || (parseFloat(pos) > 0)) def.vertAlign = 'superscript';
      else if (pos.startsWith('sub') || (parseFloat(pos) < 0)) def.vertAlign = 'subscript';
    }
  }
  const colProps = findChild(st, 'style:table-column-properties');
  if (colProps) {
    def.colWidthPx = lengthToPx(attr(colProps, 'style:column-width'));
  }
  const cellProps = findChild(st, 'style:table-cell-properties');
  if (cellProps) {
    const cs: WordCellStyle = {};
    const bg = attr(cellProps, 'fo:background-color');
    if (bg && bg !== 'transparent') cs.fill = bg;
    const va = attr(cellProps, 'style:vertical-align');
    if (va === 'middle') cs.valign = 'center';
    else if (va === 'bottom') cs.valign = 'bottom';
    const allBorder = attr(cellProps, 'fo:border');
    if (allBorder) {
      const on = allBorder !== 'none';
      cs.borderTop = on; cs.borderBottom = on; cs.borderLeft = on; cs.borderRight = on;
    }
    for (const edge of ['top', 'bottom', 'left', 'right'] as const) {
      const b = attr(cellProps, `fo:border-${edge}`);
      if (!b) continue;
      const on = b !== 'none';
      if (edge === 'top') cs.borderTop = on;
      else if (edge === 'bottom') cs.borderBottom = on;
      else if (edge === 'left') cs.borderLeft = on;
      else cs.borderRight = on;
    }
    if (Object.keys(cs).length) def.cellStyle = cs;
  }
  return def;
}

function mergeOdtStyles(base: OdtStyleDef, over: OdtStyleDef): OdtStyleDef {
  const out: OdtStyleDef = { ...base };
  for (const [k, v] of Object.entries(over)) {
    if (v !== undefined && k !== 'parent') (out as Record<string, unknown>)[k] = v;
  }
  return out;
}

function lengthToPx(raw: string | undefined): number | undefined {
  if (!raw) return undefined;
  const m = /^(-?[\d.]+)\s*(cm|mm|in|pt|px)$/i.exec(raw.trim());
  if (!m) return undefined;
  const val = Number(m[1]);
  const unit = m[2].toLowerCase();
  if (unit === 'cm') return (val / 2.54) * 96;
  if (unit === 'mm') return (val / 25.4) * 96;
  if (unit === 'in') return val * 96;
  if (unit === 'pt') return (val / 72) * 96;
  return val;
}

function lengthToPt(raw: string | undefined): number | undefined {
  if (!raw) return undefined;
  const px = lengthToPx(raw);
  return px ? Math.round(((px * 72) / 96) * 10) / 10 : undefined;
}

function lengthToTwips(raw: string | undefined): number | undefined {
  const px = lengthToPx(raw);
  return px !== undefined ? Math.round(px * 15) : undefined;
}
