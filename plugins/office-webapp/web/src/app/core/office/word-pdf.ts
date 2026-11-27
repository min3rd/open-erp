/** Minimal PDF writer for Word page raster export (no third-party code). */
export interface PdfTextLine {
  text: string;
  x: number;
  y: number;
  size: number;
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

/** Builds ISO 32000-1 §9.10.3 compliant `beginbfchar` ToUnicode CMap blocks. */
function buildToUnicodeCmap(pages: PdfRasterPage[]): {
  cmap: string;
  encode: (text: string) => string;
} {
  const cidMap = new Map<number, number>(); // codePoint -> 2-byte CID
  const dstMap = new Map<number, string>(); // 2-byte CID -> UTF-16BE hex
  let nextPua = 0xE000;
  const puaUsed = new Set<number>();

  for (const page of pages) {
    for (const line of page.textLines ?? []) {
      for (const ch of line.text) {
        const cp = ch.codePointAt(0);
        if (cp === undefined || cidMap.has(cp)) continue;
        if (cp <= 0xFFFF && !(cp >= 0xE000 && cp <= 0xF8FF) && !(cp >= 0xD800 && cp <= 0xDFFF)) {
          cidMap.set(cp, cp);
          dstMap.set(cp, toUtf16BeHex(cp));
        } else {
          while (puaUsed.has(nextPua) && nextPua <= 0xF8FF) nextPua++;
          const cid = nextPua <= 0xF8FF ? nextPua++ : (cp & 0xFFFF);
          puaUsed.add(cid);
          cidMap.set(cp, cid);
          dstMap.set(cid, toUtf16BeHex(cp));
        }
      }
    }
  }
  if (dstMap.size === 0) {
    dstMap.set(0x0020, '0020');
  }

  const entries = [...dstMap.entries()].sort((a, b) => a[0] - b[0]);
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

  const encode = (text: string): string => {
    let hex = '';
    for (const character of text) {
      const cp = character.codePointAt(0) ?? 0x3F;
      const cid = cidMap.get(cp) ?? (cp <= 0xFFFF ? cp : 0x003F);
      hex += cid.toString(16).padStart(4, '0');
    }
    return hex;
  };

  return { cmap, encode };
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
  const cidFontId = emit('<< /Type /Font /Subtype /CIDFontType2 /BaseFont /OpenERPText '
    + '/CIDSystemInfo << /Registry (Adobe) /Ordering (Identity) /Supplement 0 >> '
    + `/FontDescriptor ${objects.length + 2} 0 R /DW 520 /CIDToGIDMap /Identity >>`);
  const descriptorId = emit('<< /Type /FontDescriptor /FontName /OpenERPText /Flags 4 '
    + '/FontBBox [0 -200 1000 900] /ItalicAngle 0 /Ascent 900 /Descent -200 /CapHeight 700 /StemV 80 >>');
  const { cmap, encode } = buildToUnicodeCmap(pages);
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
    const textOps = (page.textLines ?? []).filter((line) => line.text.trim()).map((line) =>
      `BT 3 Tr /F1 ${pdfNumber(line.size)} Tf 1 0 0 1 ${pdfNumber(line.x)} ${pdfNumber(line.y)} Tm <${encode(line.text)}> Tj ET`).join('\n');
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
