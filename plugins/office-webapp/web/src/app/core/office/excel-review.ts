import type { ExcelDocument, ExcelSheet, WordBlock, WordDocument } from './types';
import { checkWordSpelling } from './word-spell';

export interface ExcelSpellIssue {
  ref: string;
  text: string;
  kind: 'spelling' | 'repeated' | 'grammar';
  word: string;
  start: number;
  end: number;
  suggestion?: string;
}

export interface ExcelA11yIssue {
  code: 'MERGED_RANGE' | 'CHART_NO_TITLE' | 'LOW_CONTRAST' | 'DEFAULT_SHEET_NAME' | 'MISSING_ALT';
  sheetIndex: number;
  sheetName: string;
  ref?: string;
  detail: string;
}

export interface ExcelPerfReport {
  sheets: number;
  populatedCells: number;
  formulaCells: number;
  styledCells: number;
  styledEmptyCells: number;
  styledOutsideData: number;
  charts: number;
  tables: number;
  recommendations: string[];
}

const statisticCache = new Map<string, { report: ExcelPerfReport; stamp: string }>();

function cellRefOrder(a: string, b: string): number {
  const parse = (ref: string): [number, number] => {
    const match = /^([A-Z]+)(\d+)$/i.exec(ref);
    if (!match) return [0, 0];
    let col = 0;
    for (const char of match[1].toUpperCase()) col = col * 26 + char.charCodeAt(0) - 64;
    return [Number(match[2]), col];
  };
  const [ar, ac] = parse(a);
  const [br, bc] = parse(b);
  return ar - br || ac - bc;
}

/** Runs the offline Word spell dictionary over every string cell of a sheet. */
export function checkExcelSpelling(sheet: ExcelSheet, ignored: Set<string> = new Set()): ExcelSpellIssue[] {
  const strings = [...sheet.cells.values()].filter((cell) => cell.type === 'string' && cell.value.trim() && !cell.formula);
  if (!strings.length) return [];
  const blocks: WordBlock[] = strings.map((cell) => ({
    kind: 'paragraph',
    paragraph: { runs: [{ text: cell.value }] },
  }));
  const doc: WordDocument = {
    blocks,
    wordCount: 0,
    pageSize: { width: 595, height: 842 },
    warnings: [],
  };
  const issues = checkWordSpelling(doc, ignored);
  const out: ExcelSpellIssue[] = [];
  for (const issue of issues) {
    const cell = strings[issue.paragraphIndex];
    if (!cell) continue;
    out.push({
      ref: cell.ref, text: cell.value, kind: issue.kind, word: issue.word,
      start: issue.start, end: issue.end, suggestion: issue.suggestion,
    });
  }
  return out.sort((a, b) => cellRefOrder(a.ref, b.ref));
}

export function applyExcelSpellFix(sheet: ExcelSheet, issue: ExcelSpellIssue, replacement = issue.suggestion): boolean {
  const cell = sheet.cells.get(issue.ref);
  if (!cell || !replacement) return false;
  cell.value = `${cell.value.slice(0, issue.start)}${replacement}${cell.value.slice(issue.end)}`;
  return true;
}

function contrastRatio(a: string, b: string): number {
  const luminance = (hex: string): number => {
    const clean = hex.replace('#', '');
    if (clean.length < 6) return 0;
    const channel = (offset: number): number => {
      const value = parseInt(clean.slice(offset, offset + 2), 16) / 255;
      return value <= 0.03928 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
    };
    return 0.2126 * channel(0) + 0.7152 * channel(2) + 0.0722 * channel(4);
  };
  const l1 = luminance(a);
  const l2 = luminance(b);
  return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
}

/** Offline accessibility scan: merged ranges, untitled charts, low-contrast cells, default sheet names, missing alt text. */
export function scanExcelAccessibility(doc: ExcelDocument): ExcelA11yIssue[] {
  const issues: ExcelA11yIssue[] = [];
  doc.sheets.forEach((sheet, sheetIndex) => {
    if (/^sheet\d+$/i.test(sheet.name)) {
      issues.push({ code: 'DEFAULT_SHEET_NAME', sheetIndex, sheetName: sheet.name, detail: sheet.name });
    }
    for (const merge of sheet.merges) {
      if (!merge.includes(':')) continue;
      const [start] = merge.split(':');
      issues.push({ code: 'MERGED_RANGE', sheetIndex, sheetName: sheet.name, ref: start, detail: merge });
    }
    for (const cell of sheet.cells.values()) {
      if (!cell.style?.fill || !cell.style?.color || cell.type !== 'string') continue;
      if (contrastRatio(cell.style.fill, cell.style.color) < 4.5) {
        issues.push({ code: 'LOW_CONTRAST', sheetIndex, sheetName: sheet.name, ref: cell.ref, detail: `${cell.style.color} / ${cell.style.fill}` });
      }
    }
  });
  for (const chart of doc.analysis?.charts ?? []) {
    if (chart.title?.trim()) continue;
    const sheetName = chart.categories.includes('!') ? chart.categories.split('!')[0].replace(/^'|'$/g, '') : '';
    const sheetIndex = Math.max(0, doc.sheets.findIndex((sheet) => sheet.name === sheetName));
    const sheet = doc.sheets[sheetIndex] ?? doc.sheets[0];
    issues.push({ code: 'CHART_NO_TITLE', sheetIndex, sheetName: sheet?.name ?? '', detail: chart.id });
  }
  for (const object of doc.analysis?.objects ?? []) {
    if (object.kind !== 'picture' || object.title?.trim()) continue;
    const sheet = doc.sheets[object.sheetIndex] ?? doc.sheets[0];
    issues.push({ code: 'MISSING_ALT', sheetIndex: object.sheetIndex, sheetName: sheet?.name ?? '', detail: object.id });
  }
  return issues;
}

/** Static performance probe: styled empty cells and formatting far outside the populated data region. */
export function checkExcelPerformance(doc: ExcelDocument): ExcelPerfReport {
  let populatedCells = 0;
  let formulaCells = 0;
  let styledCells = 0;
  let styledEmptyCells = 0;
  let styledOutsideData = 0;
  for (const sheet of doc.sheets) {
    let maxRow = 1;
    let maxCol = 1;
    for (const cell of sheet.cells.values()) {
      if (cell.value !== '' || cell.formula) {
        populatedCells += 1;
        maxRow = Math.max(maxRow, cell.row);
        maxCol = Math.max(maxCol, cell.col);
      }
      if (cell.formula) formulaCells += 1;
    }
    for (const cell of sheet.cells.values()) {
      if (!cell.style || Object.keys(cell.style).length === 0) continue;
      styledCells += 1;
      if (cell.value === '' && !cell.formula) styledEmptyCells += 1;
      if (cell.row > maxRow + 200 || cell.col > maxCol + 50) styledOutsideData += 1;
    }
  }
  const charts = doc.analysis?.charts.length ?? 0;
  const tables = doc.analysis?.tables.length ?? 0;
  const recommendations: string[] = [];
  if (styledEmptyCells > 0) recommendations.push(`${styledEmptyCells} styled empty cells`);
  if (styledOutsideData > 0) recommendations.push(`${styledOutsideData} styled cells far outside used range`);
  if (charts > 20) recommendations.push(`${charts} charts may slow rendering`);
  if (formulaCells > 50000) recommendations.push(`${formulaCells} formulas exceed the fast recalculation budget`);
  return { sheets: doc.sheets.length, populatedCells, formulaCells, styledCells, styledEmptyCells, styledOutsideData, charts, tables, recommendations };
}

/** Memoized performance probe keyed by a caller-provided revision stamp. */
export function cachedExcelPerformance(doc: ExcelDocument, stamp: string): ExcelPerfReport {
  const cached = statisticCache.get(stamp);
  if (cached) return cached.report;
  const report = checkExcelPerformance(doc);
  statisticCache.set(stamp, { report, stamp });
  if (statisticCache.size > 4) statisticCache.delete(statisticCache.keys().next().value as string);
  return report;
}
