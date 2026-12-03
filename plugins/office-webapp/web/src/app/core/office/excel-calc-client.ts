import type { ExcelCalcCell, ExcelCalcDone, ExcelCalcRequest, ExcelCalcSheet } from './excel-calc-protocol';
import type { ExcelDocument, ExcelSheet } from './types';

let worker: Worker | null = null;
let sequence = 0;
const pending = new Map<number, (message: ExcelCalcDone) => void>();

function ensureWorker(): Worker | null {
  if (worker) return worker;
  if (typeof Worker === 'undefined') return null;
  try {
    worker = new Worker(new URL('./office-calc.worker', import.meta.url), { type: 'module' });
    worker.onmessage = (event: MessageEvent<ExcelCalcDone>) => {
      const message = event.data;
      const resolve = pending.get(message.id);
      if (!resolve) return;
      pending.delete(message.id);
      resolve(message);
    };
    worker.onerror = () => {
      for (const resolve of pending.values()) {
        resolve({ type: 'EXCEL_CALC_DONE', id: 0, sheetIndex: 0, changed: [], order: [], values: {}, durationMs: 0, usedWorker: false });
      }
      pending.clear();
      worker = null;
    };
    return worker;
  } catch {
    worker = null;
    return null;
  }
}

export function excelCalcWorkerAvailable(): boolean {
  return typeof Worker !== 'undefined';
}

type ExcelCalcRequestInput = ExcelCalcRequest extends infer T
  ? T extends ExcelCalcRequest ? Omit<T, 'id'> : never
  : never;

/** Sends a request to the background calc worker; resolves null when unavailable. */
export function excelCalcRequest(request: ExcelCalcRequestInput, timeoutMs = 4000): Promise<ExcelCalcDone | null> {
  const instance = ensureWorker();
  if (!instance) return Promise.resolve(null);
  const id = ++sequence;
  return new Promise((resolve) => {
    const timer = setTimeout(() => {
      pending.delete(id);
      resolve(null);
    }, timeoutMs);
    pending.set(id, (message) => {
      clearTimeout(timer);
      resolve(message.usedWorker ? message : null);
    });
    instance.postMessage({ ...request, id } as ExcelCalcRequest);
  });
}

/** Initializes the worker with a workbook, then recalculates the requested sheet. */
export async function recalcDocumentInWorker(doc: ExcelDocument, sheetIndex = 0): Promise<ExcelCalcDone | null> {
  const init = await excelCalcRequest({ type: 'EXCEL_INIT_WORKBOOK', sheets: serializeDocument(doc) });
  if (!init) return null;
  return excelCalcRequest({ type: 'EXCEL_RECALC', sheetIndex });
}

/** Applies worker-computed values back to a sheet without touching unrelated cells. */
export function applyWorkerValues(sheet: ExcelSheet, result: ExcelCalcDone): void {
  for (const [ref, value] of Object.entries(result.values)) {
    const cell = sheet.cells.get(ref);
    if (cell) cell.value = value;
  }
}

export function serializeSheet(sheet: ExcelSheet): ExcelCalcSheet {
  return {
    name: sheet.name,
    cells: [...sheet.cells.values()].map((cell): ExcelCalcCell => ({
      ref: cell.ref, value: cell.value, formula: cell.formula, type: cell.type,
    })),
  };
}

export function serializeDocument(doc: ExcelDocument): ExcelCalcSheet[] {
  return doc.sheets.map(serializeSheet);
}
