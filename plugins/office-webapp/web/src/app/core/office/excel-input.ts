import { shiftFormulaRefs } from './formula';
import type { CellStyle, ExcelCell, ExcelSheet } from './types';
import { numberToColumn, parseCellRef } from './xlsx';

export interface ParsedCellInput {
  formula?: string;
  value: string;
  type: ExcelCell['type'];
  suggestedFormat?: string;
  literalText?: boolean;
}

export interface AutoFillUpdate {
  ref: string;
  row: number;
  col: number;
  formula?: string;
  value: string;
  type: ExcelCell['type'];
  style?: CellStyle;
}

const EXCEL_EPOCH = Date.UTC(1899, 11, 30);

export function toExcelSerial(year: number, month: number, day: number): number {
  return Math.round((Date.UTC(year, month - 1, day) - EXCEL_EPOCH) / 86400000);
}

export function isValidCalendarDate(year: number, month: number, day: number): boolean {
  if (month < 1 || month > 12 || day < 1 || day > 31) return false;
  const d = new Date(Date.UTC(year, month - 1, day));
  return d.getUTCFullYear() === year && d.getUTCMonth() === month - 1 && d.getUTCDate() === day;
}

export function parseUserCellInput(raw: string): ParsedCellInput {
  if (raw === '') return { value: '', type: 'empty' };
  if (raw.startsWith('=')) return { formula: raw, value: raw, type: 'empty' };
  if (raw.startsWith("'")) return { value: raw.slice(1), type: 'string', literalText: true };

  const trimmed = raw.trim();
  if (trimmed === '') return { value: raw, type: 'string' };

  if (/^(TRUE|FALSE)$/i.test(trimmed)) {
    return { value: trimmed.toUpperCase(), type: 'boolean' };
  }

  // Percentage: `15%`, `12.5%`, `-3,000%`
  const pctMatch = /^(-?[\d,]+(?:\.\d+)?)\s*%$/.exec(trimmed);
  if (pctMatch) {
    const num = Number(pctMatch[1].replace(/,/g, ''));
    if (Number.isFinite(num)) {
      const hasDecimals = pctMatch[1].includes('.');
      return {
        value: String(num / 100),
        type: 'number',
        suggestedFormat: hasDecimals ? '0.00%' : '0%',
      };
    }
  }

  // Currency USD `$1,200.50` or VND `500,000 ₫` / `500000đ`
  const usdMatch = /^\$\s*(-?[\d,]+(?:\.\d+)?)$/.exec(trimmed);
  if (usdMatch) {
    const num = Number(usdMatch[1].replace(/,/g, ''));
    if (Number.isFinite(num)) {
      return { value: String(num), type: 'number', suggestedFormat: '$#,##0.00' };
    }
  }
  const vndMatch = /^(-?[\d,]+(?:\.\d+)?)\s*(?:₫|đ)$/i.exec(trimmed);
  if (vndMatch) {
    const num = Number(vndMatch[1].replace(/,/g, ''));
    if (Number.isFinite(num)) {
      return { value: String(num), type: 'number', suggestedFormat: '#,##0 ₫' };
    }
  }

  // ISO date YYYY-MM-DD or YYYY/MM/DD
  const isoDate = /^(\d{4})[-/](\d{1,2})[-/](\d{1,2})$/.exec(trimmed);
  if (isoDate) {
    const y = Number(isoDate[1]);
    const m = Number(isoDate[2]);
    const d = Number(isoDate[3]);
    if (isValidCalendarDate(y, m, d)) {
      return { value: String(toExcelSerial(y, m, d)), type: 'number', suggestedFormat: 'yyyy-mm-dd' };
    }
  }

  // Day/Month/Year DD/MM/YYYY (or MM/DD/YYYY if middle > 12)
  const slashDate = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(trimmed);
  if (slashDate) {
    const p1 = Number(slashDate[1]);
    const p2 = Number(slashDate[2]);
    const y = Number(slashDate[3]);
    const [d, m] = p2 > 12 && p1 <= 12 ? [p2, p1] : [p1, p2];
    if (isValidCalendarDate(y, m, d)) {
      return { value: String(toExcelSerial(y, m, d)), type: 'number', suggestedFormat: 'dd/mm/yyyy' };
    }
  }

  // Time HH:MM or HH:MM:SS
  const timeMatch = /^(\d{1,2}):(\d{2})(?::(\d{2}))?$/.exec(trimmed);
  if (timeMatch) {
    const h = Number(timeMatch[1]);
    const m = Number(timeMatch[2]);
    const s = timeMatch[3] ? Number(timeMatch[3]) : 0;
    if (h >= 0 && h <= 23 && m >= 0 && m <= 59 && s >= 0 && s <= 59) {
      const serial = (h * 3600 + m * 60 + s) / 86400;
      return { value: String(serial), type: 'number', suggestedFormat: timeMatch[3] ? 'h:mm:ss' : 'h:mm' };
    }
  }

  // Plain or comma-grouped number
  if (/^-?(?:\d+(?:\.\d+)?|\d{1,3}(?:,\d{3})+(?:\.\d+)?|\.\d+)$/.test(trimmed)) {
    const num = Number(trimmed.replace(/,/g, ''));
    if (Number.isFinite(num)) {
      return {
        value: String(num),
        type: 'number',
        suggestedFormat: trimmed.includes(',') ? '#,##0' : undefined,
      };
    }
  }

  return { value: raw, type: 'string' };
}

const CYCLES: string[][] = [
  ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
  ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'],
  ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'],
  ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'],
  ['Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7', 'Chủ nhật'],
];

function findCycleMatch(text: string): { list: string[]; index: number } | null {
  const lower = text.trim().toLowerCase();
  for (const list of CYCLES) {
    const idx = list.findIndex((item) => item.toLowerCase() === lower);
    if (idx >= 0) return { list, index: idx };
  }
  return null;
}

function parseRangeBounds(range: string): { r1: number; c1: number; r2: number; c2: number } | null {
  const parts = range.split(':');
  const a = parseCellRef(parts[0] ?? '');
  const b = parts[1] ? parseCellRef(parts[1]) : a;
  if (!a || !b) return null;
  return {
    r1: Math.min(a.row, b.row),
    c1: Math.min(a.col, b.col),
    r2: Math.max(a.row, b.row),
    c2: Math.max(a.col, b.col),
  };
}

function fillSequenceStep(
  samples: Array<ExcelCell | undefined>,
  stepFromStart: number,
  dRow: number,
  dCol: number,
): { formula?: string; value: string; type: ExcelCell['type']; style?: CellStyle } {
  const len = samples.length;
  const modIdx = ((stepFromStart % len) + len) % len;
  const sample = samples[modIdx];
  const style = sample?.style ? { ...sample.style } : undefined;

  if (sample?.formula) {
    return {
      formula: shiftFormulaRefs(sample.formula, dRow, dCol),
      value: sample.formula,
      type: sample.type,
      style,
    };
  }

  // Numeric series detection across the 1D slice
  const numericVals = samples.map((c) => (c && c.type === 'number' ? Number(c.value.replace(/,/g, '')) : NaN));
  if (numericVals.every((n) => Number.isFinite(n))) {
    if (len >= 2) {
      const diffs = numericVals.slice(1).map((v, i) => v - numericVals[i]);
      const avgStep = diffs.reduce((a, b) => a + b, 0) / diffs.length;
      const next = numericVals[0] + stepFromStart * avgStep;
      const rounded = Math.abs(next - Math.round(next)) < 1e-10 ? Math.round(next) : Number(next.toFixed(10));
      return { value: String(rounded), type: 'number', style };
    }
    if (len === 1 && sample) {
      const fmt = (sample.style?.numberFormat ?? '').toLowerCase();
      const isDate = fmt.includes('yy') || fmt.includes('dd') || fmt.includes('mm-');
      if (isDate) {
        return { value: String(numericVals[0] + stepFromStart), type: 'number', style };
      }
      return { value: sample.value, type: 'number', style };
    }
  }

  // Text + trailing digits pattern (`Q1`, `Tháng 1`, `Item 01`)
  const textPatterns = samples.map((c) => (c ? /^(.*?)(\d+)$/.exec(c.value) : null));
  if (textPatterns.every((m) => m !== null && m[1].toLowerCase() === textPatterns[0]![1].toLowerCase())) {
    const first = textPatterns[0]!;
    const nums = textPatterns.map((m) => Number(m![2]));
    const step = len >= 2 ? nums[1] - nums[0] : 1;
    const nextNum = Math.max(0, nums[0] + stepFromStart * step);
    const width = first[2].length;
    const formatted = first[2].startsWith('0') ? String(nextNum).padStart(width, '0') : String(nextNum);
    return { value: `${first[1]}${formatted}`, type: 'string', style };
  }

  // Cyclic calendar names (`Mon` -> `Tue`, `Thứ 2` -> `Thứ 3`)
  if (len === 1 && sample) {
    const cycle = findCycleMatch(sample.value);
    if (cycle) {
      const idx = (((cycle.index + stepFromStart) % cycle.list.length) + cycle.list.length) % cycle.list.length;
      return { value: cycle.list[idx], type: 'string', style };
    }
    return { value: sample.value, type: sample.type, style };
  }

  if (!sample) return { value: '', type: 'empty' };
  return { value: sample.value, type: sample.type, style };
}

export function computeAutoFill(sheet: ExcelSheet, sourceRange: string, targetRange: string): AutoFillUpdate[] {
  const src = parseRangeBounds(sourceRange);
  const dst = parseRangeBounds(targetRange);
  if (!src || !dst) return [];

  const updates: AutoFillUpdate[] = [];
  const vertical = dst.r2 > src.r2 || dst.r1 < src.r1;
  const horizontal = !vertical && (dst.c2 > src.c2 || dst.c1 < src.c1);
  if (!vertical && !horizontal) return [];

  if (vertical) {
    const srcLen = src.r2 - src.r1 + 1;
    for (let col = src.c1; col <= src.c2; col++) {
      const colSamples: Array<ExcelCell | undefined> = [];
      for (let r = src.r1; r <= src.r2; r++) {
        colSamples.push(sheet.cells.get(`${numberToColumn(col)}${r}`));
      }
      const rowsToFill: number[] = [];
      for (let r = src.r2 + 1; r <= dst.r2; r++) rowsToFill.push(r);
      for (let r = src.r1 - 1; r >= dst.r1; r--) rowsToFill.push(r);
      for (const r of rowsToFill) {
        const stepFromStart = r - src.r1;
        const modRow = src.r1 + (((stepFromStart % srcLen) + srcLen) % srcLen);
        const filled = fillSequenceStep(colSamples, stepFromStart, r - modRow, 0);
        updates.push({
          ref: `${numberToColumn(col)}${r}`,
          row: r,
          col,
          ...filled,
        });
      }
    }
  } else {
    const srcLen = src.c2 - src.c1 + 1;
    for (let row = src.r1; row <= src.r2; row++) {
      const rowSamples: Array<ExcelCell | undefined> = [];
      for (let c = src.c1; c <= src.c2; c++) {
        rowSamples.push(sheet.cells.get(`${numberToColumn(c)}${row}`));
      }
      const colsToFill: number[] = [];
      for (let c = src.c2 + 1; c <= dst.c2; c++) colsToFill.push(c);
      for (let c = src.c1 - 1; c >= dst.c1; c--) colsToFill.push(c);
      for (const c of colsToFill) {
        const stepFromStart = c - src.c1;
        const modCol = src.c1 + (((stepFromStart % srcLen) + srcLen) % srcLen);
        const filled = fillSequenceStep(rowSamples, stepFromStart, 0, c - modCol);
        updates.push({
          ref: `${numberToColumn(c)}${row}`,
          row,
          col: c,
          ...filled,
        });
      }
    }
  }
  return updates;
}
