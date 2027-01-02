import { readOle2 } from '../binary/ole2';
import { OfficeBinaryError } from '../binary/magic-bytes';
import type { PptDocument, PptShape, PptSlide } from './types';

// PowerPoint binary record type IDs ([MS-PPT] §2.1)
const RT_SLIDE = 0x03ee;
const RT_SLIDE_PERSIST_ATOM = 0x03f3;
const RT_TEXT_CHARS_ATOM = 0x0fa0;
const RT_TEXT_BYTES_ATOM = 0x0fa8;
const RT_CSTRING = 0x0fba;
const RT_DOCUMENT = 0x03e8;
const RT_SLIDE_LIST_WITH_TEXT = 0x0ff0;
const RT_MAIN_MASTER = 0x03f8;
const RT_NOTES = 0x03f0;

const CONTAINER_TYPES = new Set<number>([
  RT_DOCUMENT,
  RT_SLIDE,
  RT_SLIDE_LIST_WITH_TEXT,
  RT_MAIN_MASTER,
  RT_NOTES,
  0x03ea, // RT_SLIDE_BASE
  0x03f2, // RT_ENVIRONMENT
  0x040c, // RT_DRAWING
  0x0f9f, // RT_TEXT_HEADER_ATOM container? (actually atom)
  0x0fb7, // RT_PROG_TAGS
  0x1388, // RT_PROG_BINARY_TAG
  0x138a, // RT_BINARY_TAG_DATA
  0xf002, // OfficeArtDgContainer
  0xf003, // OfficeArtSpgrContainer
  0xf004, // OfficeArtSpContainer
  0xf00d, // OfficeArtClientTextbox
]);

const DEFAULT_WIDTH = 1280;
const DEFAULT_HEIGHT = 720;

interface SlideTextBucket {
  texts: string[];
  notes: string[];
}

/**
 * Pure TypeScript reader for legacy PowerPoint 97-2003 (`.ppt`, OLE2 CFBF).
 * Extracts readable slide text in read-only mode and flags the document with
 * `OFFICE_LEGACY_EXPORT_AS_OOXML` so saving exports a modern `.pptx`.
 */
export function parsePpt(buffer: ArrayBuffer | Uint8Array): PptDocument {
  let archive;
  try {
    archive = readOle2(buffer);
  } catch {
    throw new OfficeBinaryError('OFFICE_PPTX_PARSE_FAILED', { format: 'ppt' });
  }

  const stream = findPowerPointStream(archive.entries);
  if (!stream || stream.byteLength < 8) {
    throw new OfficeBinaryError('OFFICE_PPTX_PARSE_FAILED', { format: 'ppt', reason: 'missing-stream' });
  }

  const view = new DataView(stream.buffer, stream.byteOffset, stream.byteLength);
  const buckets: SlideTextBucket[] = [];
  let current: SlideTextBucket | null = null;
  let inNotes = false;
  let inMaster = false;

  const ensureBucket = (): SlideTextBucket => {
    if (!current) {
      current = { texts: [], notes: [] };
      buckets.push(current);
    }
    return current;
  };

  const walk = (start: number, end: number, depth: number): void => {
    if (depth > 24) return;
    let offset = start;
    while (offset + 8 <= end) {
      const verAndInst = view.getUint16(offset, true);
      const recVer = verAndInst & 0x0f;
      const recType = view.getUint16(offset + 2, true);
      const recLen = view.getUint32(offset + 4, true);
      const bodyStart = offset + 8;
      const bodyEnd = bodyStart + recLen;
      if (recLen < 0 || bodyEnd > end) break;

      const isContainer = recVer === 0x0f || CONTAINER_TYPES.has(recType);
      if (recType === RT_SLIDE_PERSIST_ATOM) {
        // SlideListWithText uses SlidePersistAtom to separate slides
        current = { texts: [], notes: [] };
        buckets.push(current);
      } else if (recType === RT_SLIDE) {
        const prevMaster = inMaster;
        const prevNotes = inNotes;
        inMaster = false;
        inNotes = false;
        current = { texts: [], notes: [] };
        buckets.push(current);
        if (isContainer) walk(bodyStart, bodyEnd, depth + 1);
        inMaster = prevMaster;
        inNotes = prevNotes;
        offset = bodyEnd;
        continue;
      } else if (recType === RT_MAIN_MASTER) {
        const prev = inMaster;
        inMaster = true;
        if (isContainer) walk(bodyStart, bodyEnd, depth + 1);
        inMaster = prev;
        offset = bodyEnd;
        continue;
      } else if (recType === RT_NOTES) {
        const prev = inNotes;
        inNotes = true;
        if (isContainer) walk(bodyStart, bodyEnd, depth + 1);
        inNotes = prev;
        offset = bodyEnd;
        continue;
      } else if (recType === RT_TEXT_CHARS_ATOM) {
        const text = decodeUtf16Le(stream.subarray(bodyStart, bodyEnd));
        if (text && !inMaster) {
          const bucket = ensureBucket();
          if (inNotes) bucket.notes.push(text);
          else bucket.texts.push(text);
        }
      } else if (recType === RT_TEXT_BYTES_ATOM) {
        const text = decodeLatin1(stream.subarray(bodyStart, bodyEnd));
        if (text && !inMaster) {
          const bucket = ensureBucket();
          if (inNotes) bucket.notes.push(text);
          else bucket.texts.push(text);
        }
      } else if (recType === RT_CSTRING && depth <= 4) {
        // Skip metadata strings (fonts, themes) unless nothing else exists
      } else if (isContainer) {
        walk(bodyStart, bodyEnd, depth + 1);
      }

      offset = bodyEnd;
    }
  };

  walk(0, stream.byteLength, 0);

  const nonEmpty = buckets.filter((b) => b.texts.length > 0 || b.notes.length > 0);
  const effectiveBuckets = nonEmpty.length > 0 ? nonEmpty : [{ texts: [], notes: [] }];

  const slides: PptSlide[] = effectiveBuckets.map((bucket, idx) => {
    const shapes: PptShape[] = bucket.texts.map((raw, shapeIdx) => {
      const cleaned = raw.replace(/\r\n|\r/g, '\n').trim();
      const isTitle = shapeIdx === 0;
      return {
        id: `ppt-legacy-${idx + 1}-${shapeIdx + 1}`,
        name: isTitle ? `Title ${idx + 1}` : `Text ${shapeIdx + 1}`,
        kind: 'text',
        shapeType: 'textbox',
        text: cleaned,
        x: 80,
        y: isTitle ? 72 : Math.min(560, 176 + (shapeIdx - 1) * 112),
        width: DEFAULT_WIDTH - 160,
        height: isTitle ? 88 : 96,
        fontSizePt: isTitle ? 32 : 18,
        bold: isTitle,
        color: '#1f2937',
        align: 'left',
      };
    });
    const notesText = bucket.notes.map((t) => t.replace(/\r\n|\r/g, '\n').trim()).filter(Boolean).join('\n');
    return {
      index: idx + 1,
      shapes,
      background: '#FFFFFF',
      notes: notesText || undefined,
    };
  });

  return {
    slides,
    width: DEFAULT_WIDTH,
    height: DEFAULT_HEIGHT,
    warnings: ['OFFICE_LEGACY_EXPORT_AS_OOXML'],
    readOnlyLegacy: true,
    packageEntries: new Map(),
    removedParts: new Set(),
  };
}

function findPowerPointStream(entries: Map<string, Uint8Array>): Uint8Array | undefined {
  for (const [name, data] of entries) {
    if (name.toLowerCase() === 'powerpoint document') return data;
  }
  return undefined;
}

function decodeUtf16Le(bytes: Uint8Array): string {
  const usable = bytes.byteLength - (bytes.byteLength % 2);
  if (usable <= 0) return '';
  try {
    return new TextDecoder('utf-16le').decode(bytes.subarray(0, usable)).replace(/\0/g, '').trim();
  } catch {
    return '';
  }
}

function decodeLatin1(bytes: Uint8Array): string {
  if (!bytes.byteLength) return '';
  let out = '';
  for (let i = 0; i < bytes.byteLength; i++) {
    const code = bytes[i];
    if (code === 0) continue;
    out += String.fromCharCode(code);
  }
  return out.trim();
}
