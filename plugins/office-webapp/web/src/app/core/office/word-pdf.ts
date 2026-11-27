/** Minimal PDF writer for Word page raster export (no third-party code). */
export interface PdfTextLine {
  text: string;
  x: number;
  y: number;
  size: number;
  /** Rendered line width in PDF points (1/72 inch) for Tz scaling. */
  width?: number;
}

export interface PdfRasterPage {
  jpeg: Uint8Array;
  /** Pixel dimensions of the JPEG. */
  width: number;
  height: number;
  /** PDF page size in points (1/72 inch). */
  pageWidth: number;
  pageHeight: number;
  /** Invisible Unicode text layer positioned over the image. */
  textLines?: PdfTextLine[];
}

const ascii = (value: string): Uint8Array => {
  const bytes = new Uint8Array(value.length);
  for (let index = 0; index < value.length; index++) bytes[index] = value.charCodeAt(index) & 0xFF;
  return bytes;
};

const concat = (parts: Uint8Array[]): Uint8Array => {
  const total = parts.reduce((sum, part) => sum + part.length, 0);
  const output = new Uint8Array(total);
  let offset = 0;
  for (const part of parts) {
    output.set(part, offset);
    offset += part.length;
  }
  return output;
};

const pdfNumber = (value: number): string => (Math.round(value * 100) / 100).toString();

function toUtf16BeHex(codePoint: number): string {
  if (codePoint <= 0xFFFF) {
    return codePoint.toString(16).padStart(4, '0');
  }
  const v = codePoint - 0x10000;
  const high = 0xD800 + (v >> 10);
  const low = 0xDC00 + (v & 0x3FF);
  return high.toString(16).padStart(4, '0')
    + low.toString(16).padStart(4, '0');
}

function estimateGlyphWidth(codePoint: number): number {
  if (codePoint === 0x20 || codePoint === 0xA0) return 280;
  if (codePoint === 0x09) return 560;
  const ch = String.fromCodePoint(codePoint);
  if ('iIlj|!.,:;\'"`'.includes(ch)) return 270;
  if ('fltfr()[]{}/\\-'.includes(ch)) return 340;
  if ('mwMW@%&'.includes(ch)) return 790;
  if (codePoint >= 0x41 && codePoint <= 0x5A) return 650;
  if (codePoint >= 0x30 && codePoint <= 0x39) return 540;
  if (codePoint >= 0x1100 && codePoint <= 0x9FFF) return 950;
  if (codePoint > 0xFFFF) return 900;
  return 510;
}

function sfntChecksum(bytes: Uint8Array): number {
  let sum = 0;
  const paddedLen = Math.ceil(bytes.length / 4) * 4;
  for (let i = 0; i < paddedLen; i += 4) {
    const b0 = bytes[i] ?? 0;
    const b1 = bytes[i + 1] ?? 0;
    const b2 = bytes[i + 2] ?? 0;
    const b3 = bytes[i + 3] ?? 0;
    sum = (sum + (((b0 << 24) | (b1 << 16) | (b2 << 8) | b3) >>> 0)) >>> 0;
  }
  return sum >>> 0;
}

/**
 * Builds a minimal, ISO/IEC 14496-22 compliant SFNT TrueType font stream
 * (`/FontFile2`) with valid table directory, checksums, and per-glyph metrics.
 */
function buildMinimalTrueTypeFont(glyphWidths: number[]): Uint8Array {
  const numGlyphs = Math.max(2, glyphWidths.length);

  const head = new Uint8Array(54);
  const hv = new DataView(head.buffer);
  hv.setUint32(0, 0x00010000); // version 1.0
  hv.setUint32(4, 0x00010000); // fontRevision 1.0
  hv.setUint32(12, 0x5F0F3CF5); // magicNumber
  hv.setUint16(16, 0x000B); // flags
  hv.setUint16(18, 1000); // unitsPerEm
  hv.setInt16(36, 0); // xMin
  hv.setInt16(38, -200); // yMin
  hv.setInt16(40, 1000); // xMax
  hv.setInt16(42, 900); // yMax
  hv.setUint16(46, 8); // lowestRecPPEM
  hv.setInt16(48, 2); // fontDirectionHint
  hv.setInt16(50, 0); // indexToLocFormat (short)

  const hhea = new Uint8Array(36);
  const hhv = new DataView(hhea.buffer);
  hhv.setUint32(0, 0x00010000);
  hhv.setInt16(4, 900); // ascender
  hhv.setInt16(6, -200); // descender
  hhv.setInt16(8, 0); // lineGap
  hhv.setUint16(10, 1000); // advanceWidthMax
  hhv.setInt16(34, numGlyphs); // numberOfHMetrics (Wait: offset 34 in hhea!)

  const maxp = new Uint8Array(32);
  const mv = new DataView(maxp.buffer);
  mv.setUint32(0, 0x00010000);
  mv.setUint16(4, numGlyphs);

  const os2 = new Uint8Array(96);
  const ov = new DataView(os2.buffer);
  ov.setUint16(0, 4); // version 4
  ov.setInt16(2, 520); // xAvgCharWidth
  ov.setUint16(4, 400); // usWeightClass
  ov.setUint16(6, 5); // usWidthClass
  ov.setUint16(62, 0x0040); // fsSelection (REGULAR)
  ov.setUint16(64, 0x0020); // usFirstCharIndex
  ov.setUint16(66, 0x0020); // usLastCharIndex
  ov.setInt16(68, 900); // sTypoAscender
  ov.setInt16(70, -200); // sTypoDescender
  ov.setUint16(74, 900); // usWinAscent
  ov.setUint16(76, 200); // usWinDescent

  const hmtx = new Uint8Array(numGlyphs * 4);
  const hmv = new DataView(hmtx.buffer);
  for (let i = 0; i < numGlyphs; i++) {
    hmv.setUint16(i * 4, Math.max(100, Math.min(1200, Math.round(glyphWidths[i] ?? 520))));
    hmv.setInt16(i * 4 + 2, 0);
  }

  const loca = new Uint8Array((numGlyphs + 1) * 2);
  const glyf = new Uint8Array(4);

  // Minimal cmap format 4 mapping U+0020 -> glyph 1
  const cmap = new Uint8Array(44);
  const cmv = new DataView(cmap.buffer);
  cmv.setUint16(0, 0); // version
  cmv.setUint16(2, 1); // numTables
  cmv.setUint16(4, 3); // platformID = Windows
  cmv.setUint16(6, 1); // encodingID = Unicode BMP
  cmv.setUint32(8, 12); // offset
  cmv.setUint16(12, 4); // format 4
  cmv.setUint16(14, 32); // length
  cmv.setUint16(16, 0); // language
  cmv.setUint16(18, 4); // segCountX2 = 2*2
  cmv.setUint16(20, 4); // searchRange
  cmv.setUint16(22, 1); // entrySelector
  cmv.setUint16(24, 0); // rangeShift
  cmv.setUint16(26, 0x0020); // endCode[0]
  cmv.setUint16(28, 0xFFFF); // endCode[1]
  cmv.setUint16(30, 0); // reservedPad
  cmv.setUint16(32, 0x0020); // startCode[0]
  cmv.setUint16(34, 0xFFFF); // startCode[1]
  cmv.setInt16(36, -31); // idDelta[0]: 0x20 - 31 = 1
  cmv.setInt16(38, 1); // idDelta[1]: 0xFFFF + 1 = 0
  cmv.setUint16(40, 0); // idRangeOffset[0]
  cmv.setUint16(42, 0); // idRangeOffset[1]

  const fontName = 'OpenERPText';
  const nameBytes = new Uint8Array(fontName.length * 2);
  for (let i = 0; i < fontName.length; i++) nameBytes[i * 2 + 1] = fontName.charCodeAt(i);
  const nameTable = new Uint8Array(18 + nameBytes.length);
  const nv = new DataView(nameTable.buffer);
  nv.setUint16(0, 0); // format
  nv.setUint16(2, 1); // count
  nv.setUint16(4, 18); // stringOffset
  nv.setUint16(6, 3); // platformID
  nv.setUint16(8, 1); // encodingID
  nv.setUint16(10, 0x0409); // languageID
  nv.setUint16(12, 1); // nameID (Font Family)
  nv.setUint16(14, nameBytes.length);
  nv.setUint16(16, 0);
  nameTable.set(nameBytes, 18);

  const post = new Uint8Array(32);
  new DataView(post.buffer).setUint32(0, 0x00030000);

  const tables: Array<{ tag: string; data: Uint8Array }> = [
    { tag: 'OS/2', data: os2 },
    { tag: 'cmap', data: cmap },
    { tag: 'glyf', data: glyf },
    { tag: 'head', data: head },
    { tag: 'hhea', data: hhea },
    { tag: 'hmtx', data: hmtx },
    { tag: 'loca', data: loca },
    { tag: 'maxp', data: maxp },
    { tag: 'name', data: nameTable },
    { tag: 'post', data: post },
  ].sort((a, b) => (a.tag < b.tag ? -1 : a.tag > b.tag ? 1 : 0));

  const numTables = tables.length;
  const headerSize = 12 + numTables * 16;
  let totalSize = headerSize;
  for (const t of tables) totalSize += Math.ceil(t.data.length / 4) * 4;
  const font = new Uint8Array(totalSize);
  const fv = new DataView(font.buffer);
  fv.setUint32(0, 0x00010000);
  fv.setUint16(4, numTables);
  fv.setUint16(6, 128);
  fv.setUint16(8, 3);
  fv.setUint16(10, numTables * 16 - 128);

  let cursor = headerSize;
  let headOffset = 0;
  tables.forEach((t, idx) => {
    const recOffset = 12 + idx * 16;
    for (let k = 0; k < 4; k++) font[recOffset + k] = t.tag.charCodeAt(k);
    fv.setUint32(recOffset + 4, sfntChecksum(t.data));
    fv.setUint32(recOffset + 8, cursor);
    fv.setUint32(recOffset + 12, t.data.length);
    if (t.tag === 'head') headOffset = cursor;
    font.set(t.data, cursor);
    cursor += Math.ceil(t.data.length / 4) * 4;
  });

  const wholeSum = sfntChecksum(font);
  fv.setUint32(headOffset + 8, (0xB1B0AFBA - wholeSum) >>> 0);
  return font;
}

/**
 * Builds ISO 32000-1 §9.10.3 compliant ToUnicode CMap blocks (`beginbfchar`),
 * compact TrueType glyph IDs + `/CIDToGIDMap` stream, and `/W` width entries.
 */
function buildToUnicodeCmap(pages: PdfRasterPage[]): {
  cmap: string;
  gidWidths: number[];
  cidToGid: Uint8Array;
  wArray: string;
  encode: (text: string) => { hex: string; naturalWidthUnit: number };
} {
  const cidMap = new Map<number, number>(); // codePoint -> 2-byte CID (BMP keeps cp, non-BMP uses PUA)
  const dstMap = new Map<number, string>(); // CID -> UTF-16BE hex
  const gidMap = new Map<number, number>(); // CID -> compact TrueType GID (1..N)
  const gidWidths: number[] = [520]; // GID 0 = .notdef
  const cidWidthMap = new Map<number, number>();
  let nextPua = 0xE000;
  let nextGid = 1;
  const puaUsed = new Set<number>();

  for (const page of pages) {
    for (const line of page.textLines ?? []) {
      for (const ch of line.text) {
        const cp = ch.codePointAt(0);
        if (cp === undefined || cidMap.has(cp)) continue;
        let cid: number;
        if (cp <= 0xFFFF && !(cp >= 0xE000 && cp <= 0xF8FF) && !(cp >= 0xD800 && cp <= 0xDFFF)) {
          cid = cp;
        } else {
          while (puaUsed.has(nextPua) && nextPua <= 0xF8FF) nextPua++;
          cid = nextPua <= 0xF8FF ? nextPua++ : (cp & 0xFFFF);
          puaUsed.add(cid);
        }
        cidMap.set(cp, cid);
        dstMap.set(cid, toUtf16BeHex(cp));
        const gid = nextGid++;
        gidMap.set(cid, gid);
        const w = estimateGlyphWidth(cp);
        gidWidths[gid] = w;
        cidWidthMap.set(cid, w);
      }
    }
  }
  if (dstMap.size === 0) {
    cidMap.set(0x0020, 0x0020);
    dstMap.set(0x0020, '0020');
    gidMap.set(0x0020, 1);
    gidWidths[1] = 280;
    cidWidthMap.set(0x0020, 280);
  }

  const entries = [...dstMap.entries()].sort((a, b) => a[0] - b[0]);
  const maxCid = entries[entries.length - 1][0];
  const cidToGid = new Uint8Array((maxCid + 1) * 2);
  for (const [cid, gid] of gidMap) {
    cidToGid[cid * 2] = (gid >> 8) & 0xFF;
    cidToGid[cid * 2 + 1] = gid & 0xFF;
  }

  // Build compact /W [ c [ w1 w2 ... ] ... ] grouping consecutive CIDs.
  const wGroups: string[] = [];
  let runStart = -1;
  let runWidths: number[] = [];
  for (const [cid] of entries) {
    const w = Math.round(cidWidthMap.get(cid) ?? 520);
    if (runStart < 0) {
      runStart = cid;
      runWidths = [w];
    } else if (cid === runStart + runWidths.length) {
      runWidths.push(w);
    } else {
      wGroups.push(`${runStart} [${runWidths.join(' ')}]`);
      runStart = cid;
      runWidths = [w];
    }
  }
  if (runStart >= 0) wGroups.push(`${runStart} [${runWidths.join(' ')}]`);
  const wArray = `[${wGroups.join(' ')}]`;

  const bfBlocks: string[] = [];
  for (let i = 0; i < entries.length; i += 100) {
    const chunk = entries.slice(i, i + 100);
    const lines = chunk.map(([cid, dstHex]) =>
      `<${cid.toString(16).padStart(4, '0')}> <${dstHex}>`);
    bfBlocks.push(`${chunk.length} beginbfchar\n${lines.join('\n')}\nendbfchar`);
  }

  const cmap = '/CIDInit /ProcSet findresource begin\n12 dict begin\nbegincmap\n'
    + '/CIDSystemInfo << /Registry (Adobe) /Ordering (UCS) /Supplement 0 >> def\n'
    + '/CMapName /OpenERPText-UCS def\n/CMapType 2 def\n'
    + '1 begincodespacerange\n<0000> <FFFF>\nendcodespacerange\n'
    + `${bfBlocks.join('\n')}\n`
    + 'endcmap\nCMapName currentdict /CMap defineresource pop\nend\nend\n';

  const encode = (text: string): { hex: string; naturalWidthUnit: number } => {
    let hex = '';
    let naturalWidthUnit = 0;
    for (const character of text) {
      const cp = character.codePointAt(0) ?? 0x3F;
      const cid = cidMap.get(cp) ?? (cp <= 0xFFFF ? cp : 0x003F);
      hex += cid.toString(16).padStart(4, '0');
      naturalWidthUnit += cidWidthMap.get(cid) ?? 510;
    }
    return { hex, naturalWidthUnit };
  };

  return { cmap, gidWidths, cidToGid, wArray, encode };
}

/** Builds a valid PDF whose pages each display one JPEG image. */
export function imagesToPdf(pages: PdfRasterPage[]): Uint8Array {
  if (!pages.length) throw new Error('PDF_NO_PAGES');
  const objects: Uint8Array[] = [];
  const offsets: number[] = [];
  const emit = (body: string, stream?: Uint8Array): number => {
    const id = objects.length + 1;
    const head = ascii(`${id} 0 obj\n${body}\n`);
    const tail = ascii('endobj\n');
    if (stream) {
      objects.push(concat([head, ascii('stream\n'), stream, ascii('\nendstream\n'), tail]));
    } else {
      objects.push(concat([head, tail]));
    }
    return id;
  };

  objects.push(new Uint8Array()); // catalog placeholder, object 1
  objects.push(new Uint8Array()); // pages placeholder, object 2
  const { cmap, gidWidths, cidToGid, wArray, encode } = buildToUnicodeCmap(pages);
  const ttfBytes = buildMinimalTrueTypeFont(gidWidths);
  const fontFileId = emit(`<< /Length ${ttfBytes.length} /Length1 ${ttfBytes.length} >>`, ttfBytes);
  const cidToGidId = emit(`<< /Length ${cidToGid.length} >>`, cidToGid);
  const descriptorId = emit('<< /Type /FontDescriptor /FontName /OpenERPText /Flags 32 '
    + '/FontBBox [0 -200 1000 900] /ItalicAngle 0 /Ascent 900 /Descent -200 /CapHeight 700 /StemV 80 '
    + `/FontFile2 ${fontFileId} 0 R >>`);
  const cidFontId = emit('<< /Type /Font /Subtype /CIDFontType2 /BaseFont /OpenERPText '
    + '/CIDSystemInfo << /Registry (Adobe) /Ordering (Identity) /Supplement 0 >> '
    + `/FontDescriptor ${descriptorId} 0 R /DW 520 /W ${wArray} /CIDToGIDMap ${cidToGidId} 0 R >>`);
  const cmapBytes = ascii(cmap);
  const toUnicodeId = emit(`<< /Length ${cmapBytes.length} >>`, cmapBytes);
  const fontId = emit('<< /Type /Font /Subtype /Type0 /BaseFont /OpenERPText /Encoding /Identity-H '
    + `/DescendantFonts [${cidFontId} 0 R] /ToUnicode ${toUnicodeId} 0 R >>`);

  const pageIds: number[] = [];
  for (const page of pages) {
    const imageId = emit([
      '<< /Type /XObject /Subtype /Image',
      `/Width ${page.width} /Height ${page.height}`,
      '/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode',
      `/Length ${page.jpeg.length} >>`,
    ].join(' '), page.jpeg);
    const textOps = (page.textLines ?? []).filter((line) => line.text.trim()).map((line) => {
      const { hex, naturalWidthUnit } = encode(line.text);
      const naturalPt = (naturalWidthUnit * line.size) / 1000;
      const tz = line.width && naturalPt > 0
        ? Math.max(40, Math.min(250, (line.width / naturalPt) * 100))
        : 100;
      const tzOp = Math.abs(tz - 100) >= 0.5 ? ` ${pdfNumber(tz)} Tz` : ' 100 Tz';
      return `BT 3 Tr /F1 ${pdfNumber(line.size)} Tf${tzOp} 1 0 0 1 ${pdfNumber(line.x)} ${pdfNumber(line.y)} Tm <${hex}> Tj ET`;
    }).join('\n');
    const content = ascii(`q\n${pdfNumber(page.pageWidth)} 0 0 ${pdfNumber(page.pageHeight)} 0 0 cm\n/Im0 Do\nQ\n${textOps}\n`);
    const contentId = emit(`<< /Length ${content.length} >>`, content);
    const pageId = emit([
      '<< /Type /Page',
      `/Parent 2 0 R`,
      `/MediaBox [0 0 ${pdfNumber(page.pageWidth)} ${pdfNumber(page.pageHeight)}]`,
      `/Resources << /XObject << /Im0 ${imageId} 0 R >> /Font << /F1 ${fontId} 0 R >> >>`,
      `/Contents ${contentId} 0 R >>`,
    ].join(' '));
    pageIds.push(pageId);
  }
  objects[0] = ascii('1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n');
  objects[1] = ascii(`2 0 obj\n<< /Type /Pages /Kids [${pageIds.map((id) => `${id} 0 R`).join(' ')}] /Count ${pageIds.length} >>\nendobj\n`);

  const header = concat([ascii('%PDF-1.4\n'), new Uint8Array([0x25, 0xE2, 0xE3, 0xCF, 0xD3, 0x0A])]);
  let offset = header.length;
  const body: Uint8Array[] = [header];
  for (let index = 0; index < objects.length; index++) {
    offsets[index] = offset;
    body.push(objects[index]);
    offset += objects[index].length;
  }
  const xrefOffset = offset;
  const xref = [`xref\n0 ${objects.length + 1}`, '0000000000 65535 f '];
  for (const entry of offsets) xref.push(`${String(entry).padStart(10, '0')} 00000 n `);
  body.push(ascii([
    ...xref,
    `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>`,
    'startxref',
    String(xrefOffset),
    '%%EOF',
    '',
  ].join('\n')));
  return concat(body);
}
