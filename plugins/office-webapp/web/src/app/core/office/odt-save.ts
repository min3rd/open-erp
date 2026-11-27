import { writeZip } from '../binary/zip';
import type { WordBlock, WordCellStyle, WordDocument, WordParagraph, WordRun } from './types';
import { sanitizeLinkUrl } from './url-safety';

const enc = new TextEncoder();

function escapeXml(text: string): string {
  return text
    .replace(/[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/g, '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

function pxToCm(px: number): string {
  return `${Math.round(((px * 2.54) / 96) * 1000) / 1000}cm`;
}

function twipsToCm(twips: number): string {
  return `${Math.round(((twips * 2.54) / 1440) * 1000) / 1000}cm`;
}

function highlightToHex(name: string | undefined): string | undefined {
  if (!name || name === 'none') return undefined;
  const map: Record<string, string> = {
    yellow: '#FFFF00',
    green: '#00FF00',
    cyan: '#00FFFF',
    magenta: '#FF00FF',
    red: '#FF0000',
    blue: '#0000FF',
    darkblue: '#000080',
    darkcyan: '#008080',
    darkgreen: '#008000',
    darkmagenta: '#800080',
    darkred: '#800000',
    darkyellow: '#808000',
    darkgray: '#808080',
    lightgray: '#C0C0C0',
    black: '#000000',
    white: '#FFFFFF',
  };
  const key = name.toLowerCase();
  if (map[key]) return map[key];
  return name.startsWith('#') ? name : `#${name}`;
}

function normalizeColor(color: string | undefined): string | undefined {
  if (!color) return undefined;
  const clean = color.trim();
  if (!clean || clean === 'auto' || clean === 'transparent') return undefined;
  return clean.startsWith('#') ? clean : `#${clean}`;
}

/** Pure-TypeScript OpenDocument Text (.odt) serializer compatible with LibreOffice, Word, and `parseOdt`. */
export async function saveOdt(doc: WordDocument): Promise<Uint8Array> {
  const autoStyles: string[] = [];
  const pStyleCache = new Map<string, string>();
  const tStyleCache = new Map<string, string>();
  const cStyleCache = new Map<string, string>();
  const colStyleCache = new Map<number, string>();
  let pCounter = 0;
  let tCounter = 0;
  let cCounter = 0;
  let colCounter = 0;

  const pageWidthPx = doc.pageSize?.width || 816;
  const pageHeightPx = doc.pageSize?.height || 1056;
  const mTop = doc.pageMargins?.top ?? 96;
  const mBottom = doc.pageMargins?.bottom ?? 96;
  const mLeft = doc.pageMargins?.left ?? 96;
  const mRight = doc.pageMargins?.right ?? 96;

  const paragraphStyleName = (p: WordParagraph): string => {
    const align = p.align === 'center' ? 'center' : p.align === 'right' ? 'right' : p.align === 'justify' ? 'justify' : p.align === 'left' ? 'left' : undefined;
    const key = JSON.stringify([
      p.style ?? '',
      p.headingLevel ?? 0,
      align ?? '',
      p.indent ?? 0,
      p.indentRight ?? 0,
      p.firstLineIndent ?? 0,
      p.spaceBeforePx ?? 0,
      p.spaceAfterPx ?? 0,
      p.lineSpacing ?? 0,
      Boolean(p.pageBreakBefore),
      p.shading ?? '',
      p.fontSizePt ?? 0,
      p.fontFamily ?? '',
    ]);
    const existing = pStyleCache.get(key);
    if (existing) return existing;
    const name = `P${++pCounter}`;
    pStyleCache.set(key, name);

    const parent = p.headingLevel
      ? `Heading_20_${p.headingLevel}`
      : p.style === 'Title' || p.style === 'Subtitle' || p.style === 'Quote'
        ? p.style
        : 'Standard';

    const attrs: string[] = [];
    if (align) attrs.push(`fo:text-align="${align}"`);
    if (p.indent) attrs.push(`fo:margin-left="${twipsToCm(p.indent)}"`);
    if (p.indentRight) attrs.push(`fo:margin-right="${twipsToCm(p.indentRight)}"`);
    if (p.firstLineIndent) attrs.push(`fo:text-indent="${twipsToCm(p.firstLineIndent)}"`);
    if (p.spaceBeforePx) attrs.push(`fo:margin-top="${pxToCm(p.spaceBeforePx)}"`);
    if (p.spaceAfterPx !== undefined) attrs.push(`fo:margin-bottom="${pxToCm(p.spaceAfterPx)}"`);
    if (p.lineSpacing) attrs.push(`fo:line-height="${Math.round(p.lineSpacing * 100)}%"`);
    if (p.pageBreakBefore) attrs.push(`fo:break-before="page"`);
    const pShade = normalizeColor(p.shading);
    if (pShade) attrs.push(`fo:background-color="${escapeXml(pShade)}"`);

    const pProps = attrs.length ? `<style:paragraph-properties ${attrs.join(' ')}/>` : '';
    const textAttrs: string[] = [];
    if (p.fontSizePt) textAttrs.push(`fo:font-size="${p.fontSizePt}pt"`);
    if (p.fontFamily) textAttrs.push(`fo:font-family="'${escapeXml(p.fontFamily)}'"`);
    const tProps = textAttrs.length ? `<style:text-properties ${textAttrs.join(' ')}/>` : '';
    autoStyles.push(`<style:style style:name="${name}" style:family="paragraph" style:parent-style-name="${parent}">${pProps}${tProps}</style:style>`);
    return name;
  };

  const textStyleName = (run: WordRun): string | undefined => {
    const color = normalizeColor(run.color);
    const bg = normalizeColor(run.shading) ?? highlightToHex(run.highlight);
    if (!run.bold && !run.italic && !run.underline && !run.strike && !run.caps && !run.smallCaps && !run.vertAlign && !color && !bg && !run.sizePt && !run.font) {
      return undefined;
    }
    const key = JSON.stringify([
      Boolean(run.bold), Boolean(run.italic), Boolean(run.underline), Boolean(run.strike),
      Boolean(run.caps), Boolean(run.smallCaps), run.vertAlign ?? '',
      color ?? '', bg ?? '', run.sizePt ?? 0, run.font ?? '',
    ]);
    const existing = tStyleCache.get(key);
    if (existing) return existing;
    const name = `T${++tCounter}`;
    tStyleCache.set(key, name);

    const attrs: string[] = [];
    if (run.bold) attrs.push('fo:font-weight="bold"');
    if (run.italic) attrs.push('fo:font-style="italic"');
    if (run.underline) attrs.push('style:text-underline-style="solid" style:text-underline-width="auto"');
    if (run.strike) attrs.push('style:text-line-through-style="solid"');
    if (run.caps) attrs.push('fo:text-transform="uppercase"');
    if (run.smallCaps) attrs.push('fo:font-variant="small-caps"');
    if (run.vertAlign === 'superscript') attrs.push('style:text-position="super 58%"');
    else if (run.vertAlign === 'subscript') attrs.push('style:text-position="sub 58%"');
    if (color) attrs.push(`fo:color="${escapeXml(color)}"`);
    if (bg) attrs.push(`fo:background-color="${escapeXml(bg)}"`);
    if (run.sizePt) attrs.push(`fo:font-size="${run.sizePt}pt"`);
    if (run.font) attrs.push(`fo:font-family="'${escapeXml(run.font)}'"`);
    autoStyles.push(`<style:style style:name="${name}" style:family="text"><style:text-properties ${attrs.join(' ')}/></style:style>`);
    return name;
  };

  const cellStyleName = (cs: WordCellStyle | undefined, borderless = false): string => {
    const key = JSON.stringify([cs ?? {}, borderless]);
    const existing = cStyleCache.get(key);
    if (existing) return existing;
    const name = `Cell${++cCounter}`;
    cStyleCache.set(key, name);
    const attrs: string[] = ['fo:padding="0.1cm"'];
    const fill = normalizeColor(cs?.fill);
    if (fill) attrs.push(`fo:background-color="${escapeXml(fill)}"`);
    if (cs?.valign === 'center') attrs.push('style:vertical-align="middle"');
    else if (cs?.valign === 'bottom') attrs.push('style:vertical-align="bottom"');
    else attrs.push('style:vertical-align="top"');
    const bw = cs?.borderWidthPx ? `${Math.round(((cs.borderWidthPx * 72) / 96) * 10) / 10}pt` : '0.5pt';
    const bc = normalizeColor(cs?.borderColor) ?? '#000000';
    const rule = `${bw} solid ${escapeXml(bc)}`;
    attrs.push(`fo:border-top="${borderless && cs?.borderTop !== true ? 'none' : cs?.borderTop === false ? 'none' : rule}"`);
    attrs.push(`fo:border-bottom="${borderless && cs?.borderBottom !== true ? 'none' : cs?.borderBottom === false ? 'none' : rule}"`);
    attrs.push(`fo:border-left="${borderless && cs?.borderLeft !== true ? 'none' : cs?.borderLeft === false ? 'none' : rule}"`);
    attrs.push(`fo:border-right="${borderless && cs?.borderRight !== true ? 'none' : cs?.borderRight === false ? 'none' : rule}"`);
    autoStyles.push(`<style:style style:name="${name}" style:family="table-cell"><style:table-cell-properties ${attrs.join(' ')}/></style:style>`);
    return name;
  };

  const colStyleName = (widthPx: number): string => {
    const rounded = Math.max(24, Math.round(widthPx));
    const existing = colStyleCache.get(rounded);
    if (existing) return existing;
    const name = `Col${++colCounter}`;
    colStyleCache.set(rounded, name);
    autoStyles.push(`<style:style style:name="${name}" style:family="table-column"><style:table-column-properties style:column-width="${pxToCm(rounded)}"/></style:style>`);
    return name;
  };

  const renderInlineText = (raw: string): string => {
    if (!raw) return '';
    return escapeXml(raw)
      .replace(/\t/g, '<text:tab/>')
      .replace(/\n/g, '<text:line-break/>')
      .replace(/ {2,}/g, (spaces) => ` <text:s text:c="${spaces.length - 1}"/>`);
  };

  const mediaEntries: Array<{ path: string; data: Uint8Array; mime: string }> = [];
  const mediaPathMap = new Map<string, string>();
  let picSeq = 1;
  const noteTextByKey = new Map<string, string>();
  for (const fn of doc.notes?.footnotes ?? []) noteTextByKey.set(`footnote:${fn.id}`, fn.text);
  for (const en of doc.notes?.endnotes ?? []) noteTextByKey.set(`endnote:${en.id}`, en.text);

  const renderRuns = (runs: WordRun[]): string => runs.map((run) => {
    if (run.pageBreak) {
      return '';
    }
    if (run.imagePath && !run.unsupportedImageFormat && doc.packageEntries?.has(run.imagePath)) {
      let odtPic = mediaPathMap.get(run.imagePath);
      if (!odtPic) {
        const ext = run.imagePath.slice(run.imagePath.lastIndexOf('.') + 1).toLowerCase() || 'png';
        odtPic = `Pictures/image${picSeq++}.${ext}`;
        const mime = ext === 'jpg' || ext === 'jpeg' ? 'image/jpeg' : ext === 'gif' ? 'image/gif' : ext === 'svg' ? 'image/svg+xml' : 'image/png';
        mediaEntries.push({ path: odtPic, data: doc.packageEntries.get(run.imagePath)!, mime });
        mediaPathMap.set(run.imagePath, odtPic);
      }
      const wCm = pxToCm(run.imageWidth ?? 240);
      const hCm = pxToCm(run.imageHeight ?? 160);
      const title = run.alt ? `<svg:title>${escapeXml(run.alt)}</svg:title>` : '';
      return `<draw:frame text:anchor-type="as-char" svg:width="${wCm}" svg:height="${hCm}">`
        + `<draw:image xlink:href="${escapeXml(odtPic)}" xlink:type="simple" xlink:show="embed" xlink:actuate="onLoad"/>`
        + `${title}</draw:frame>`;
    }
    if (run.noteRef) {
      const noteBody = noteTextByKey.get(`${run.noteRef.kind}:${run.noteRef.id}`) ?? '';
      const idPrefix = run.noteRef.kind === 'endnote' ? 'edn' : 'ftn';
      return `<text:note text:id="${idPrefix}${run.noteRef.id}" text:note-class="${run.noteRef.kind}">`
        + `<text:note-citation>${escapeXml(run.noteRef.label)}</text:note-citation>`
        + `<text:note-body><text:p>${escapeXml(noteBody)}</text:p></text:note-body></text:note>`;
    }
    const innerText = run.equation
      ? `[${run.equation.label}]`
      : run.textBox
        ? run.textBox.text
        : run.text ?? '';
    if (!innerText) return '';
    const style = textStyleName(run);
    const body = renderInlineText(innerText);
    const span = style ? `<text:span text:style-name="${style}">${body}</text:span>` : body;
    const safeHref = run.link ? sanitizeLinkUrl(run.link) : undefined;
    if (safeHref) {
      return `<text:a xlink:type="simple" xlink:href="${escapeXml(safeHref)}">${span}</text:a>`;
    }
    return span;
  }).join('');

  const renderParagraph = (p: WordParagraph): string => {
    const hasRunPageBreak = p.runs.some((r) => r.pageBreak);
    const sName = paragraphStyleName(hasRunPageBreak && !p.pageBreakBefore ? { ...p, pageBreakBefore: true } : p);
    const inline = renderRuns(p.runs);
    if (p.headingLevel && !p.listType) {
      return `<text:h text:style-name="${sName}" text:outline-level="${Math.min(6, Math.max(1, p.headingLevel))}">${inline}</text:h>`;
    }
    return `<text:p text:style-name="${sName}">${inline}</text:p>`;
  };

  const bodyParts: string[] = [];
  let idx = 0;
  let tableSeq = 0;
  while (idx < doc.blocks.length) {
    const block: WordBlock = doc.blocks[idx];
    if (block.kind === 'paragraph') {
      const listType = block.paragraph.listType;
      if (listType) {
        const styleName = listType === 'number' ? 'NumberingList' : 'BulletList';
        const items: string[] = [];
        while (idx < doc.blocks.length) {
          const cur = doc.blocks[idx];
          if (cur.kind !== 'paragraph' || cur.paragraph.listType !== listType) break;
          const level = Math.max(0, Math.min(4, cur.paragraph.listLevel ?? 0));
          let itemXml = `<text:list-item>${renderParagraph(cur.paragraph)}</text:list-item>`;
          for (let d = 0; d < level; d++) {
            itemXml = `<text:list-item><text:list text:style-name="${styleName}">${itemXml}</text:list></text:list-item>`;
          }
          items.push(itemXml);
          idx++;
        }
        bodyParts.push(`<text:list text:style-name="${styleName}">${items.join('')}</text:list>`);
        continue;
      }
      bodyParts.push(renderParagraph(block.paragraph));
      idx++;
      continue;
    }

    const serializeTable = (tbl: { rows: WordParagraph[][][]; cellSpans?: any[][]; cellStyles?: any[][]; colWidthsPx?: number[]; grid?: number[]; headerRows?: number; borderless?: boolean; nested?: any[] }): string => {
      tableSeq++;
      const colCount = Math.max(1, ...tbl.rows.map((r, ri) =>
        r.reduce((sum, _c, ci) => sum + Math.max(1, tbl.cellSpans?.[ri]?.[ci]?.colSpan ?? 1), 0)));
      const colWidths = tbl.colWidthsPx?.length
        ? tbl.colWidthsPx
        : Array.from({ length: colCount }, (_, c) => {
            const pct = tbl.grid?.[c];
            return pct ? Math.round(((pageWidthPx - mLeft - mRight) * pct) / 100) : Math.round((pageWidthPx - mLeft - mRight) / colCount);
          });
      const colsXml = colWidths.slice(0, colCount).map((w) => `<table:table-column table:style-name="${colStyleName(w)}"/>`).join('');
      const headerCount = tbl.headerRows ?? 0;
      const gridColOf = (ri: number, ci: number): number => {
        let col = 0;
        for (let i = 0; i < ci; i++) col += Math.max(1, tbl.cellSpans?.[ri]?.[i]?.colSpan ?? 1);
        return col;
      };
      const cellAtGridCol = (ri: number, targetCol: number): number => {
        let col = 0;
        const row = tbl.rows[ri] ?? [];
        for (let i = 0; i < row.length; i++) {
          const w = Math.max(1, tbl.cellSpans?.[ri]?.[i]?.colSpan ?? 1);
          if (targetCol < col + w) return i;
          col += w;
        }
        return -1;
      };
      const renderRow = (rIdx: number): string => {
        const row = tbl.rows[rIdx];
        const cellsXml = row.map((cellParas, cIdx) => {
          const span = tbl.cellSpans?.[rIdx]?.[cIdx];
          const cSpan = Math.max(1, span?.colSpan ?? 1);
          if (span?.vMerge === 'continue') return '<table:covered-table-cell/>'.repeat(cSpan);
          const csName = cellStyleName(tbl.cellStyles?.[rIdx]?.[cIdx], Boolean(tbl.borderless));
          const spanAttrs: string[] = [`table:style-name="${csName}"`];
          if (cSpan > 1) spanAttrs.push(`table:number-columns-spanned="${cSpan}"`);
          if (span?.vMerge === 'restart') {
            const gCol = gridColOf(rIdx, cIdx);
            let rSpan = 1;
            for (let nr = rIdx + 1; nr < tbl.rows.length; nr++) {
              const belowIdx = cellAtGridCol(nr, gCol);
              if (belowIdx >= 0 && tbl.cellSpans?.[nr]?.[belowIdx]?.vMerge === 'continue') rSpan++;
              else break;
            }
            if (rSpan > 1) spanAttrs.push(`table:number-rows-spanned="${rSpan}"`);
          }
          const parasXml = (cellParas.length ? cellParas : [{ runs: [{ text: '' }] }])
            .map((cp) => renderParagraph(cp)).join('');
          const nestedXml = (tbl.nested ?? [])
            .filter((n) => n.row === rIdx && n.col === cIdx)
            .map((n) => serializeTable(n))
            .join('');
          const coveredFollows = cSpan > 1
            ? '<table:covered-table-cell/>'.repeat(cSpan - 1)
            : '';
          return `<table:table-cell ${spanAttrs.join(' ')}>${parasXml}${nestedXml}</table:table-cell>${coveredFollows}`;
        }).join('');
        return `<table:table-row>${cellsXml}</table:table-row>`;
      };

      const headerRowsXml = headerCount > 0
        ? `<table:table-header-rows>${Array.from({ length: Math.min(headerCount, tbl.rows.length) }, (_, r) => renderRow(r)).join('')}</table:table-header-rows>`
        : '';
      const dataRowsXml = Array.from(
        { length: Math.max(0, tbl.rows.length - headerCount) },
        (_, offset) => renderRow(headerCount + offset),
      ).join('');
      return `<table:table table:name="Table${tableSeq}">${colsXml}${headerRowsXml}${dataRowsXml}</table:table>`;
    };
    bodyParts.push(serializeTable(block));
    idx++;
  }

  const headerText = doc.sections?.[0]?.headers.find((h) => h.type === 'default')?.text ?? '';
  const footerText = doc.sections?.[0]?.footers.find((f) => f.type === 'default')?.text ?? '';

  const stylesXml = `<?xml version="1.0" encoding="UTF-8"?>
<office:document-styles xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0"
  xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0"
  xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0"
  xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0"
  office:version="1.2">
  <office:styles>
    <style:style style:name="Standard" style:family="paragraph" style:class="text">
      <style:paragraph-properties fo:margin-bottom="0.21cm"/>
      <style:text-properties fo:font-size="11pt" fo:font-family="'Calibri'"/>
    </style:style>
    <style:style style:name="Title" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="22pt" fo:font-weight="bold"/>
    </style:style>
    <style:style style:name="Subtitle" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="15pt" fo:color="#4B5563"/>
    </style:style>
    <style:style style:name="Quote" style:family="paragraph" style:parent-style-name="Standard">
      <style:paragraph-properties fo:margin-left="0.5cm"/>
      <style:text-properties fo:font-style="italic"/>
    </style:style>
    <style:style style:name="Heading_20_1" style:display-name="Heading 1" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="20pt" fo:font-weight="bold" fo:color="#1F4E79"/>
    </style:style>
    <style:style style:name="Heading_20_2" style:display-name="Heading 2" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="16pt" fo:font-weight="bold" fo:color="#1F4E79"/>
    </style:style>
    <style:style style:name="Heading_20_3" style:display-name="Heading 3" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="13pt" fo:font-weight="bold" fo:color="#1F3864"/>
    </style:style>
    <style:style style:name="Heading_20_4" style:display-name="Heading 4" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="11pt" fo:font-weight="bold" fo:font-style="italic"/>
    </style:style>
    <style:style style:name="Heading_20_5" style:display-name="Heading 5" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="10.5pt" fo:font-weight="bold"/>
    </style:style>
    <style:style style:name="Heading_20_6" style:display-name="Heading 6" style:family="paragraph" style:parent-style-name="Standard">
      <style:text-properties fo:font-size="10pt" fo:font-weight="bold" fo:color="#4B5563"/>
    </style:style>
    <text:list-style style:name="BulletList">
      <text:list-level-style-bullet text:level="1" text:bullet-char="•"/>
    </text:list-style>
    <text:list-style style:name="NumberingList">
      <text:list-level-style-number text:level="1" style:num-format="1"/>
    </text:list-style>
  </office:styles>
  <office:automatic-styles>
    <style:page-layout style:name="Mpm1">
      <style:page-layout-properties fo:page-width="${pxToCm(pageWidthPx)}" fo:page-height="${pxToCm(pageHeightPx)}"
        fo:margin-top="${pxToCm(mTop)}" fo:margin-bottom="${pxToCm(mBottom)}"
        fo:margin-left="${pxToCm(mLeft)}" fo:margin-right="${pxToCm(mRight)}"/>
    </style:page-layout>
  </office:automatic-styles>
  <office:master-styles>
    <style:master-page style:name="Standard" style:page-layout-name="Mpm1">
      ${headerText ? `<style:header><text:p>${escapeXml(headerText)}</text:p></style:header>` : ''}
      ${footerText ? `<style:footer><text:p>${escapeXml(footerText)}</text:p></style:footer>` : ''}
    </style:master-page>
  </office:master-styles>
</office:document-styles>`;

  const contentXml = `<?xml version="1.0" encoding="UTF-8"?>
<office:document-content xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0"
  xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0"
  xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0"
  xmlns:table="urn:oasis:names:tc:opendocument:xmlns:table:1.0"
  xmlns:draw="urn:oasis:names:tc:opendocument:xmlns:drawing:1.0"
  xmlns:svg="urn:oasis:names:tc:opendocument:xmlns:svg-compatible:1.0"
  xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0"
  xmlns:xlink="http://www.w3.org/1999/xlink"
  office:version="1.2">
  <office:automatic-styles>
    ${autoStyles.join('\n    ')}
  </office:automatic-styles>
  <office:body>
    <office:text>
      ${bodyParts.join('\n      ')}
    </office:text>
  </office:body>
</office:document-content>`;

  const mediaManifest = mediaEntries
    .map((m) => `  <manifest:file-entry manifest:full-path="${escapeXml(m.path)}" manifest:media-type="${m.mime}"/>`)
    .join('\n');
  const manifestXml = `<?xml version="1.0" encoding="UTF-8"?>
<manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0" manifest:version="1.2">
  <manifest:file-entry manifest:full-path="/" manifest:version="1.2" manifest:media-type="application/vnd.oasis.opendocument.text"/>
  <manifest:file-entry manifest:full-path="content.xml" manifest:media-type="text/xml"/>
  <manifest:file-entry manifest:full-path="styles.xml" manifest:media-type="text/xml"/>
${mediaManifest}
</manifest:manifest>`;

  return writeZip([
    { name: 'mimetype', data: enc.encode('application/vnd.oasis.opendocument.text'), store: true },
    { name: 'content.xml', data: enc.encode(contentXml) },
    { name: 'styles.xml', data: enc.encode(stylesXml) },
    ...mediaEntries.map((m) => ({ name: m.path, data: m.data })),
    { name: 'META-INF/manifest.xml', data: enc.encode(manifestXml) },
  ]);
}
