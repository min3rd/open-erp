import type { ExcelCell, ExcelDocument, ExcelSheet } from './types';
import { numberToColumn } from './xlsx';
import { recalculateWorkbook } from './formula';

const OLE2_MAGIC = [0xd0, 0xcf, 0x11, 0xe0, 0xa1, 0xb1, 0x1a, 0xe1];
const FREESECT = 0xffffffff;
const ENDOFCHAIN = 0xfffffffe;
const FATSECT = 0xfffffffd;
const DIFSECT = 0xfffffffc;

interface OleEntry {
  name: string;
  type: number;
  startSector: number;
  size: number;
}

/** Parses a legacy BIFF8 binary `.xls` (OLE2 Compound Binary File) workbook into `ExcelDocument`. */
export function parseXls(buffer: ArrayBuffer): ExcelDocument {
  const bytes = new Uint8Array(buffer);
  const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  if (bytes.length < 512 || !OLE2_MAGIC.every((b, i) => bytes[i] === b)) {
    throw new Error('INVALID_XLS_OLE2_HEADER');
  }

  const sectorShift = view.getUint16(30, true);
  const sectorSize = 1 << Math.max(9, Math.min(12, sectorShift));
  const miniSectorShift = view.getUint16(32, true);
  const miniSectorSize = 1 << Math.max(6, Math.min(9, miniSectorShift));
  const totalFatSectors = view.getUint32(44, true);
  const firstDirSector = view.getUint32(48, true);
  const miniCutoff = view.getUint32(56, true);
  const firstMiniFatSector = view.getUint32(60, true);
  const totalMiniFatSectors = view.getUint32(64, true);
  let nextDifatSector = view.getUint32(68, true);

  const sectorSlice = (secId: number): Uint8Array => {
    const start = 512 + secId * sectorSize;
    if (start < 0 || start >= bytes.length) return new Uint8Array(0);
    return bytes.subarray(start, Math.min(bytes.length, start + sectorSize));
  };

  // Build FAT sector index list from header (up to 109 entries) + DIFAT chain.
  const fatSectorIds: number[] = [];
  for (let i = 0; i < 109 && fatSectorIds.length < totalFatSectors; i++) {
    const id = view.getUint32(76 + i * 4, true);
    if (id !== FREESECT && id !== FATSECT && id !== DIFSECT && id !== ENDOFCHAIN) {
      fatSectorIds.push(id);
    }
  }
  let guard = 0;
  while (nextDifatSector !== ENDOFCHAIN && nextDifatSector !== FREESECT && fatSectorIds.length < totalFatSectors && guard++ < 256) {
    const sec = sectorSlice(nextDifatSector);
    const dv = new DataView(sec.buffer, sec.byteOffset, sec.byteLength);
    const count = Math.floor((sec.length - 4) / 4);
    for (let i = 0; i < count && fatSectorIds.length < totalFatSectors; i++) {
      const id = dv.getUint32(i * 4, true);
      if (id !== FREESECT) fatSectorIds.push(id);
    }
    nextDifatSector = sec.length >= 4 ? dv.getUint32(sec.length - 4, true) : ENDOFCHAIN;
  }

  const fat: number[] = [];
  for (const fatId of fatSectorIds) {
    const sec = sectorSlice(fatId);
    const dv = new DataView(sec.buffer, sec.byteOffset, sec.byteLength);
    for (let off = 0; off + 4 <= sec.length; off += 4) {
      fat.push(dv.getUint32(off, true));
    }
  }

  const readChain = (startSector: number, maxSize?: number): Uint8Array => {
    if (startSector === ENDOFCHAIN || startSector === FREESECT) return new Uint8Array(0);
    const chunks: Uint8Array[] = [];
    let cur = startSector;
    let total = 0;
    const seen = new Set<number>();
    while (cur !== ENDOFCHAIN && cur !== FREESECT && !seen.has(cur) && seen.size < 65536) {
      seen.add(cur);
      const sec = sectorSlice(cur);
      chunks.push(sec);
      total += sec.length;
      if (maxSize !== undefined && total >= maxSize) break;
      cur = fat[cur] ?? ENDOFCHAIN;
    }
    const targetLen = maxSize !== undefined ? Math.min(maxSize, total) : total;
    const out = new Uint8Array(targetLen);
    let pos = 0;
    for (const c of chunks) {
      const take = Math.min(c.length, targetLen - pos);
      if (take <= 0) break;
      out.set(c.subarray(0, take), pos);
      pos += take;
    }
    return out;
  };

  // Read directory entries (128 bytes each)
  const dirBytes = readChain(firstDirSector);
  const dirView = new DataView(dirBytes.buffer, dirBytes.byteOffset, dirBytes.byteLength);
  const entries: OleEntry[] = [];
  for (let off = 0; off + 128 <= dirBytes.length; off += 128) {
    const nameLen = dirView.getUint16(off + 64, true);
    const type = dirBytes[off + 66];
    if (type === 0 || nameLen < 2 || nameLen > 64) continue;
    let name = '';
    for (let c = 0; c + 2 <= nameLen - 2; c += 2) {
      name += String.fromCharCode(dirView.getUint16(off + c, true));
    }
    const startSector = dirView.getUint32(off + 116, true);
    const size = dirView.getUint32(off + 120, true);
    entries.push({ name, type, startSector, size });
  }

  const targetEntry = entries.find((e) => e.type === 2 && /^(workbook|book)$/i.test(e.name));
  if (!targetEntry) {
    return { sheets: [{ name: 'Sheet1', cells: new Map(), merges: [], maxRow: 0, maxCol: 0 }], warnings: ['XLS_WORKBOOK_STREAM_NOT_FOUND'] };
  }

  let workbookStream: Uint8Array;
  if (targetEntry.size < miniCutoff && firstMiniFatSector !== ENDOFCHAIN && totalMiniFatSectors > 0) {
    const rootEntry = entries.find((e) => e.type === 5);
    const miniContainer = rootEntry ? readChain(rootEntry.startSector, rootEntry.size) : new Uint8Array(0);
    const miniFatBytes = readChain(firstMiniFatSector);
    const mfView = new DataView(miniFatBytes.buffer, miniFatBytes.byteOffset, miniFatBytes.byteLength);
    const miniFat: number[] = [];
    for (let o = 0; o + 4 <= miniFatBytes.length; o += 4) miniFat.push(mfView.getUint32(o, true));
    const out = new Uint8Array(targetEntry.size);
    let cur = targetEntry.startSector;
    let written = 0;
    const seen = new Set<number>();
    while (cur !== ENDOFCHAIN && cur !== FREESECT && written < targetEntry.size && !seen.has(cur)) {
      seen.add(cur);
      const srcStart = cur * miniSectorSize;
      const take = Math.min(miniSectorSize, targetEntry.size - written, Math.max(0, miniContainer.length - srcStart));
      if (take > 0) out.set(miniContainer.subarray(srcStart, srcStart + take), written);
      written += miniSectorSize;
      cur = miniFat[cur] ?? ENDOFCHAIN;
    }
    workbookStream = out;
  } else {
    workbookStream = readChain(targetEntry.startSector, targetEntry.size);
  }

  return parseBiff8Stream(workbookStream);
}

interface BiffRecord {
  id: number;
  offset: number;
  data: Uint8Array;
}

function scanBiffRecords(stream: Uint8Array): BiffRecord[] {
  const dv = new DataView(stream.buffer, stream.byteOffset, stream.byteLength);
  const records: BiffRecord[] = [];
  let pos = 0;
  while (pos + 4 <= stream.length) {
    const id = dv.getUint16(pos, true);
    const len = dv.getUint16(pos + 2, true);
    if (pos + 4 + len > stream.length) break;
    records.push({ id, offset: pos, data: stream.subarray(pos + 4, pos + 4 + len) });
    pos += 4 + len;
  }
  return records;
}

function decodeRkNumber(rk: number): number {
  const isDiv100 = (rk & 1) !== 0;
  const isInt = (rk & 2) !== 0;
  let val = 0;
  if (isInt) {
    val = rk >> 2;
  } else {
    const buf = new ArrayBuffer(8);
    const dv = new DataView(buf);
    dv.setUint32(0, 0, true);
    dv.setUint32(4, rk & 0xfffffffc, true);
    val = dv.getFloat64(0, true);
  }
  return isDiv100 ? val / 100 : val;
}

function parseShortBiffString(data: Uint8Array, offset: number, twoByteLen: boolean): { text: string; next: number } {
  if (offset >= data.length) return { text: '', next: offset };
  const dv = new DataView(data.buffer, data.byteOffset, data.byteLength);
  const cch = twoByteLen ? dv.getUint16(offset, true) : data[offset];
  let p = offset + (twoByteLen ? 2 : 1);
  if (p >= data.length) return { text: '', next: p };
  const flags = data[p++];
  const highByte = (flags & 1) !== 0;
  const hasExt = (flags & 4) !== 0;
  const hasRich = (flags & 8) !== 0;
  let rt = 0;
  let extSz = 0;
  if (hasRich && p + 2 <= data.length) { rt = dv.getUint16(p, true); p += 2; }
  if (hasExt && p + 4 <= data.length) { extSz = dv.getUint32(p, true); p += 4; }

  let text = '';
  for (let i = 0; i < cch && p < data.length; i++) {
    if (highByte) {
      if (p + 2 > data.length) break;
      text += String.fromCharCode(dv.getUint16(p, true));
      p += 2;
    } else {
      text += String.fromCharCode(data[p++]);
    }
  }
  p += rt * 4 + extSz;
  return { text, next: p };
}

function parseSstTable(records: BiffRecord[], sstIdx: number): string[] {
  const sstRec = records[sstIdx];
  const segments: Uint8Array[] = [sstRec.data];
  for (let i = sstIdx + 1; i < records.length && records[i].id === 0x003c; i++) {
    segments.push(records[i].data);
  }
  let segIdx = 0;
  let pos = 8; // skip cstTotal(4) + cstUnique(4)
  if (sstRec.data.length < 8) return [];
  const totalUnique = new DataView(sstRec.data.buffer, sstRec.data.byteOffset, sstRec.data.byteLength).getUint32(4, true);

  const ensureAvail = (): boolean => {
    while (segIdx < segments.length && pos >= segments[segIdx].length) {
      segIdx++;
      pos = 0;
    }
    return segIdx < segments.length;
  };
  const readByte = (): number => {
    if (!ensureAvail()) return 0;
    return segments[segIdx][pos++];
  };
  const readU16 = (): number => readByte() | (readByte() << 8);
  const readU32 = (): number => (readU16() | (readU16() << 16)) >>> 0;

  const out: string[] = [];
  for (let s = 0; s < totalUnique && ensureAvail(); s++) {
    const cch = readU16();
    let flags = readByte();
    let high = (flags & 1) !== 0;
    const ext = (flags & 4) !== 0;
    const rich = (flags & 8) !== 0;
    const rt = rich ? readU16() : 0;
    const extSz = ext ? readU32() : 0;
    let str = '';
    for (let i = 0; i < cch; i++) {
      if (pos >= segments[segIdx].length) {
        if (!ensureAvail()) break;
        // Per BIFF8 spec, a CONTINUE record inside a string starts with 1-byte high/low flag.
        flags = readByte();
        high = (flags & 1) !== 0;
      }
      str += high ? String.fromCharCode(readU16()) : String.fromCharCode(readByte());
    }
    const skip = rt * 4 + extSz;
    for (let k = 0; k < skip; k++) readByte();
    out.push(str);
  }
  return out;
}

function parseBiff8Stream(stream: Uint8Array): ExcelDocument {
  const records = scanBiffRecords(stream);
  const sst: string[] = [];
  const sheetHeaders: Array<{ name: string; offset: number }> = [];

  for (let i = 0; i < records.length; i++) {
    const rec = records[i];
    if (rec.id === 0x0085 && rec.data.length >= 8) { // BOUNDSHEET
      const dv = new DataView(rec.data.buffer, rec.data.byteOffset, rec.data.byteLength);
      const bofOffset = dv.getUint32(0, true);
      const { text } = parseShortBiffString(rec.data, 6, false);
      sheetHeaders.push({ name: text || `Sheet${sheetHeaders.length + 1}`, offset: bofOffset });
    } else if (rec.id === 0x00fc && !sst.length) { // SST
      sst.push(...parseSstTable(records, i));
    }
  }

  const sheets: ExcelSheet[] = [];
  const offsetToStartIdx = new Map<number, number>();
  records.forEach((r, idx) => offsetToStartIdx.set(r.offset, idx));

  const parseSheetSlice = (name: string, startIdx: number): ExcelSheet => {
    const sheet: ExcelSheet = { name, cells: new Map(), merges: [], maxRow: 0, maxCol: 0 };
    const setCell = (row1: number, col1: number, value: string, type: ExcelCell['type'], formula?: string) => {
      if (row1 < 1 || col1 < 1) return;
      const ref = `${numberToColumn(col1)}${row1}`;
      sheet.cells.set(ref, { ref, row: row1, col: col1, value, type, formula });
      sheet.maxRow = Math.max(sheet.maxRow, row1);
      sheet.maxCol = Math.max(sheet.maxCol, col1);
    };
    let lastFormulaRef: { row: number; col: number } | null = null;

    for (let idx = startIdx + 1; idx < records.length; idx++) {
      const rec = records[idx];
      if (rec.id === 0x000a) break; // EOF
      const dv = new DataView(rec.data.buffer, rec.data.byteOffset, rec.data.byteLength);
      if (rec.id === 0x00fd && rec.data.length >= 10) { // LABELSST
        const r = dv.getUint16(0, true) + 1;
        const c = dv.getUint16(2, true) + 1;
        const sstIdx = dv.getUint32(6, true);
        setCell(r, c, sst[sstIdx] ?? '', 'string');
      } else if (rec.id === 0x0204 && rec.data.length >= 9) { // LABEL
        const r = dv.getUint16(0, true) + 1;
        const c = dv.getUint16(2, true) + 1;
        const { text } = parseShortBiffString(rec.data, 6, true);
        setCell(r, c, text, 'string');
      } else if (rec.id === 0x0203 && rec.data.length >= 14) { // NUMBER
        const r = dv.getUint16(0, true) + 1;
        const c = dv.getUint16(2, true) + 1;
        const num = dv.getFloat64(6, true);
        setCell(r, c, String(num), 'number');
      } else if (rec.id === 0x027e && rec.data.length >= 10) { // RK
        const r = dv.getUint16(0, true) + 1;
        const c = dv.getUint16(2, true) + 1;
        setCell(r, c, String(decodeRkNumber(dv.getInt32(6, true))), 'number');
      } else if (rec.id === 0x00bd && rec.data.length >= 10) { // MULRK
        const r = dv.getUint16(0, true) + 1;
        const colFirst = dv.getUint16(2, true) + 1;
        const colLast = dv.getUint16(rec.data.length - 2, true) + 1;
        let off = 4;
        for (let col = colFirst; col <= colLast && off + 6 <= rec.data.length - 2; col++, off += 6) {
          setCell(r, col, String(decodeRkNumber(dv.getInt32(off + 2, true))), 'number');
        }
      } else if (rec.id === 0x0205 && rec.data.length >= 8) { // BOOLERR
        const r = dv.getUint16(0, true) + 1;
        const c = dv.getUint16(2, true) + 1;
        const val = rec.data[6];
        const isErr = rec.data[7] === 1;
        setCell(r, c, isErr ? biffErrorText(val) : (val ? 'TRUE' : 'FALSE'), isErr ? 'error' : 'boolean');
      } else if (rec.id === 0x0006 && rec.data.length >= 14) { // FORMULA cached IEEE754/special
        const r = dv.getUint16(0, true) + 1;
        const c = dv.getUint16(2, true) + 1;
        lastFormulaRef = { row: r, col: c };
        const marker = dv.getUint16(12, true);
        if (marker === 0xffff) {
          const kind = rec.data[6];
          const val = rec.data[8];
          if (kind === 1) setCell(r, c, val ? 'TRUE' : 'FALSE', 'boolean');
          else if (kind === 2) setCell(r, c, biffErrorText(val), 'error');
          else if (kind === 3) setCell(r, c, '', 'empty');
        } else {
          setCell(r, c, String(dv.getFloat64(6, true)), 'number');
        }
      } else if (rec.id === 0x0207 && lastFormulaRef) { // STRING following FORMULA
        const { text } = parseShortBiffString(rec.data, 0, true);
        setCell(lastFormulaRef.row, lastFormulaRef.col, text, 'string');
      } else if (rec.id === 0x00e5 && rec.data.length >= 10) { // MERGEDCELLS
        const cnt = dv.getUint16(0, true);
        let off = 2;
        for (let m = 0; m < cnt && off + 8 <= rec.data.length; m++, off += 8) {
          const r1 = dv.getUint16(off, true) + 1;
          const r2 = dv.getUint16(off + 2, true) + 1;
          const c1 = dv.getUint16(off + 4, true) + 1;
          const c2 = dv.getUint16(off + 6, true) + 1;
          sheet.merges.push(`${numberToColumn(c1)}${r1}:${numberToColumn(c2)}${r2}`);
        }
      } else if (rec.id === 0x007d && rec.data.length >= 6) { // COLINFO
        const c1 = dv.getUint16(0, true) + 1;
        const c2 = dv.getUint16(2, true) + 1;
        const widthChars = dv.getUint16(4, true) / 256;
        if (!sheet.colWidths) sheet.colWidths = new Map();
        const px = Math.max(24, Math.min(400, Math.round(widthChars * 7 + 8)));
        for (let c = c1; c <= c2; c++) sheet.colWidths.set(c, px);
      } else if (rec.id === 0x0208 && rec.data.length >= 8) { // ROW
        const r = dv.getUint16(0, true) + 1;
        const miyRw = dv.getUint16(6, true) & 0x7fff;
        if (miyRw > 0) {
          if (!sheet.rowHeights) sheet.rowHeights = new Map();
          sheet.rowHeights.set(r, Math.max(16, Math.min(300, Math.round((miyRw / 20) * 1.33))));
        }
      }
    }
    return sheet;
  };

  if (sheetHeaders.length) {
    for (const hdr of sheetHeaders) {
      const idx = offsetToStartIdx.get(hdr.offset);
      if (idx !== undefined) sheets.push(parseSheetSlice(hdr.name, idx));
    }
  }
  if (!sheets.length) {
    sheets.push({ name: 'Sheet1', cells: new Map(), merges: [], maxRow: 0, maxCol: 0 });
  }
  const doc: ExcelDocument = {
    sheets,
    warnings: ['OFFICE_LEGACY_EXPORT_AS_OOXML'],
    readOnlyLegacy: true,
  };
  recalculateWorkbook(doc);
  return doc;
}

function biffErrorText(code: number): string {
  switch (code) {
    case 0x00: return '#NULL!';
    case 0x07: return '#DIV/0!';
    case 0x0f: return '#VALUE!';
    case 0x17: return '#REF!';
    case 0x1d: return '#NAME?';
    case 0x24: return '#NUM!';
    case 0x2a: return '#N/A';
    default: return '#VALUE!';
  }
}
