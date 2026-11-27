import { crc32 } from './crc32';
import { OfficeBinaryError } from './magic-bytes';

export interface ZipEntry {
  name: string;
  data: Uint8Array;
}

export interface ZipArchive {
  entries: Map<string, Uint8Array>;
  order: string[];
  warnings?: string[];
}

export interface ZipWriteEntry {
  name: string;
  data: Uint8Array;
  store?: boolean;
}

const MAX_TOTAL_UNCOMPRESSED = 200 * 1024 * 1024;
const MAX_RATIO = 120;
const EOCD_SIGNATURE = 0x06054b50;
const CENTRAL_SIGNATURE = 0x02014b50;
const LOCAL_SIGNATURE = 0x04034b50;
const UTF8_FLAG = 0x0800;

const encoder = new TextEncoder();
const utf8Decoder = new TextDecoder('utf-8');
const utf8StrictDecoder = new TextDecoder('utf-8', { fatal: true });
const legacyDecoder = new TextDecoder('windows-1252');

function decodeEntryName(rawBytes: Uint8Array, flags: number): string {
  if ((flags & UTF8_FLAG) !== 0) {
    return utf8Decoder.decode(rawBytes);
  }
  try {
    return utf8StrictDecoder.decode(rawBytes);
  } catch {
    return legacyDecoder.decode(rawBytes);
  }
}

export async function readZip(buffer: ArrayBuffer | Uint8Array): Promise<ZipArchive> {
  const bytes = buffer instanceof Uint8Array ? buffer : new Uint8Array(buffer);
  const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  const eocd = findEocd(view);
  if (eocd < 0) {
    throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'eocd-not-found' });
  }
  const total = view.getUint16(eocd + 10, true);
  const centralOffset = view.getUint32(eocd + 16, true);
  if (total === 0xffff || centralOffset === 0xffffffff) {
    throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'zip64' });
  }
  let offset = centralOffset;
  const entries = new Map<string, Uint8Array>();
  const order: string[] = [];
  const warnings: string[] = [];
  let declaredTotal = 0;
  let actualTotal = 0;

  for (let index = 0; index < total; index++) {
    if (offset + 46 > bytes.byteLength || view.getUint32(offset, true) !== CENTRAL_SIGNATURE) {
      throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'central-directory' });
    }
    const flags = view.getUint16(offset + 8, true);
    const method = view.getUint16(offset + 10, true);
    const expectedCrc = view.getUint32(offset + 16, true);
    const compressedSize = view.getUint32(offset + 20, true);
    const uncompressedSize = view.getUint32(offset + 24, true);
    const nameLength = view.getUint16(offset + 28, true);
    const extraLength = view.getUint16(offset + 30, true);
    const commentLength = view.getUint16(offset + 32, true);
    const localOffset = view.getUint32(offset + 42, true);
    const rawName = decodeEntryName(bytes.subarray(offset + 46, offset + 46 + nameLength), flags);
    offset += 46 + nameLength + extraLength + commentLength;

    const normalizedRaw = rawName.replace(/\\/g, '/');
    const segments = normalizedRaw.split('/');
    if (segments.some((seg) => seg === '..') || normalizedRaw.startsWith('/') || /^[A-Za-z]:/.test(rawName)) {
      throw new OfficeBinaryError('OFFICE_ZIP_UNSAFE_PATH', { name: rawName });
    }
    const name = normalizedRaw;
    if (name.endsWith('/')) continue;
    if ((flags & 0x0001) !== 0) {
      throw new OfficeBinaryError('OFFICE_ENCRYPTED_FILE_UNSUPPORTED', { name });
    }
    if (method !== 0 && method !== 8) {
      throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'method', method });
    }
    if (compressedSize === 0xffffffff
      || uncompressedSize === 0xffffffff
      || localOffset === 0xffffffff
      || (compressedSize === 0 && uncompressedSize > 0)) {
      throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'zip64' });
    }
    declaredTotal += uncompressedSize;
    if (declaredTotal > MAX_TOTAL_UNCOMPRESSED) {
      throw new OfficeBinaryError('OFFICE_ZIP_TOO_LARGE', { limit_mb: 200 });
    }
    if (compressedSize > 0 && uncompressedSize / compressedSize > MAX_RATIO) {
      throw new OfficeBinaryError('OFFICE_ZIP_TOO_LARGE', { reason: 'ratio' });
    }

    if (localOffset + 30 > bytes.byteLength || view.getUint32(localOffset, true) !== LOCAL_SIGNATURE) {
      throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'local-header', name });
    }
    const localNameLength = view.getUint16(localOffset + 26, true);
    const localExtraLength = view.getUint16(localOffset + 28, true);
    const dataStart = localOffset + 30 + localNameLength + localExtraLength;
    const raw = bytes.subarray(dataStart, dataStart + compressedSize);
    const remainingBudget = Math.max(0, MAX_TOTAL_UNCOMPRESSED - actualTotal);
    const ratioBudget = compressedSize > 0 ? Math.max(compressedSize * MAX_RATIO, 1024 * 1024) : MAX_TOTAL_UNCOMPRESSED;
    const entryMaxBytes = Math.min(remainingBudget, ratioBudget);
    const data = method === 0 ? raw.slice() : await inflateRaw(raw, entryMaxBytes);
    actualTotal += data.length;
    if (actualTotal > MAX_TOTAL_UNCOMPRESSED) {
      throw new OfficeBinaryError('OFFICE_ZIP_TOO_LARGE', { limit_mb: 200 });
    }
    if (data.length !== uncompressedSize) {
      throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'size-mismatch', name });
    }
    if (expectedCrc !== 0 && crc32(data) !== expectedCrc) {
      throw new OfficeBinaryError('OFFICE_ZIP_UNSUPPORTED', { reason: 'crc-mismatch', name });
    }
    if (entries.has(name)) {
      if (!warnings.includes('DUPLICATE_ENTRY')) warnings.push('DUPLICATE_ENTRY');
    } else {
      order.push(name);
    }
    entries.set(name, data);
  }
  return warnings.length ? { entries, order, warnings } : { entries, order };
}

export async function writeZip(entries: ZipWriteEntry[]): Promise<Uint8Array> {
  const locals: Uint8Array[] = [];
  const centrals: Uint8Array[] = [];
  let localOffset = 0;
  const fixedTime = 0;
  const fixedDate = ((2026 - 1980) << 9) | (1 << 5) | 1;

  for (const entry of entries) {
    const nameBytes = encoder.encode(entry.name);
    const crc = crc32(entry.data);
    const forceStore = Boolean(entry.store) || entry.name === 'mimetype';
    const deflated = !forceStore && entry.data.length > 32 ? await deflateRaw(entry.data) : entry.data;
    const useDeflate = !forceStore && deflated.length < entry.data.length;
    const payload = useDeflate ? deflated : entry.data;
    const method = useDeflate ? 8 : 0;

    const local = new Uint8Array(30 + nameBytes.length + payload.length);
    const lv = new DataView(local.buffer);
    lv.setUint32(0, LOCAL_SIGNATURE, true);
    lv.setUint16(4, 20, true);
    lv.setUint16(6, UTF8_FLAG, true);
    lv.setUint16(8, method, true);
    lv.setUint16(10, fixedTime, true);
    lv.setUint16(12, fixedDate, true);
    lv.setUint32(14, crc, true);
    lv.setUint32(18, payload.length, true);
    lv.setUint32(22, entry.data.length, true);
    lv.setUint16(26, nameBytes.length, true);
    lv.setUint16(28, 0, true);
    local.set(nameBytes, 30);
    local.set(payload, 30 + nameBytes.length);

    const central = new Uint8Array(46 + nameBytes.length);
    const cv = new DataView(central.buffer);
    cv.setUint32(0, CENTRAL_SIGNATURE, true);
    cv.setUint16(4, 20, true);
    cv.setUint16(6, 20, true);
    cv.setUint16(8, UTF8_FLAG, true);
    cv.setUint16(10, method, true);
    cv.setUint16(12, fixedTime, true);
    cv.setUint16(14, fixedDate, true);
    cv.setUint32(16, crc, true);
    cv.setUint32(20, payload.length, true);
    cv.setUint32(24, entry.data.length, true);
    cv.setUint16(28, nameBytes.length, true);
    cv.setUint32(42, localOffset, true);
    central.set(nameBytes, 46);

    locals.push(local);
    centrals.push(central);
    localOffset += local.length;
  }

  const centralSize = centrals.reduce((sum, part) => sum + part.length, 0);
  const eocd = new Uint8Array(22);
  const ev = new DataView(eocd.buffer);
  ev.setUint32(0, EOCD_SIGNATURE, true);
  ev.setUint16(8, entries.length, true);
  ev.setUint16(10, entries.length, true);
  ev.setUint32(12, centralSize, true);
  ev.setUint32(16, localOffset, true);

  const totalSize = localOffset + centralSize + eocd.length;
  const output = new Uint8Array(totalSize);
  let cursor = 0;
  for (const local of locals) { output.set(local, cursor); cursor += local.length; }
  for (const central of centrals) { output.set(central, cursor); cursor += central.length; }
  output.set(eocd, cursor);
  return output;
}

function findEocd(view: DataView): number {
  const min = Math.max(0, view.byteLength - 65557);
  let fallback = -1;
  for (let i = view.byteLength - 22; i >= min; i--) {
    if (view.getUint32(i, true) === EOCD_SIGNATURE) {
      const commentLen = view.getUint16(i + 20, true);
      if (i + 22 + commentLen === view.byteLength) return i;
      if (fallback < 0) fallback = i;
    }
  }
  return fallback;
}

export function findZipEntry(
  entries: Map<string, Uint8Array>,
  targetPath: string,
): { path: string; data: Uint8Array } | undefined {
  const direct = entries.get(targetPath);
  if (direct) return { path: targetPath, data: direct };
  const normalized = targetPath.replace(/^\.\//, '').replace(/^\/+/, '');
  const normHit = entries.get(normalized);
  if (normHit) return { path: normalized, data: normHit };
  const lower = normalized.toLowerCase();
  for (const [key, value] of entries) {
    if (key.replace(/^\.\//, '').replace(/^\/+/, '').toLowerCase() === lower) {
      return { path: key, data: value };
    }
  }
  return undefined;
}

async function deflateRaw(data: Uint8Array): Promise<Uint8Array> {
  const stream = new Blob([data as BlobPart]).stream().pipeThrough(new CompressionStream('deflate-raw'));
  return new Uint8Array(await new Response(stream).arrayBuffer());
}

async function inflateRaw(data: Uint8Array, maxBytes: number): Promise<Uint8Array> {
  const stream = new Blob([data as BlobPart]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
  const reader = stream.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      if (!value || value.byteLength === 0) continue;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel();
        throw new OfficeBinaryError('OFFICE_ZIP_TOO_LARGE', { limit_mb: 200 });
      }
      chunks.push(value);
    }
  } finally {
    try { reader.releaseLock(); } catch { /* ignore */ }
  }
  const out = new Uint8Array(total);
  let cursor = 0;
  for (const chunk of chunks) {
    out.set(chunk, cursor);
    cursor += chunk.byteLength;
  }
  return out;
}
