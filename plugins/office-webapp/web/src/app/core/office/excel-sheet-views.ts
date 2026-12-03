import type { ExcelDocument, ExcelSheet, ExcelSheetViewConfig } from './types';
import { saveAnalysis, type ExcelAnalysis } from './xlsx-analysis';

export interface ExcelSheetViewState {
  filter?: { column: number; value: string } | null;
  filterValue?: string;
  sortLevels?: Array<{ column: number; ascending: boolean }>;
  hiddenRows?: number[];
  hiddenCols?: number[];
  selectedCell?: string;
  viewMode?: 'normal' | 'pageLayout' | 'pageBreakPreview';
}

export function captureSheetView(name: string, state: ExcelSheetViewState): ExcelSheetViewConfig {
  return {
    name: name.trim() || 'View 1',
    filter: state.filter ?? null,
    filterValue: state.filterValue ?? '',
    sortLevels: (state.sortLevels ?? []).map((level) => ({ ...level })),
    hiddenRows: [...(state.hiddenRows ?? [])],
    hiddenCols: [...(state.hiddenCols ?? [])],
    selectedCell: state.selectedCell ?? 'A1',
    viewMode: state.viewMode ?? 'normal',
  };
}

/** Persists the sheet's named views in the workbook analysis part (survives reload/save). */
export function saveSheetViews(doc: ExcelDocument, analysis: ExcelAnalysis, sheetIndex: number, views: ExcelSheetViewConfig[]): void {
  analysis.sheetViews ??= {};
  if (views.length) analysis.sheetViews[String(sheetIndex)] = views.map((view) => ({ ...view }));
  else delete analysis.sheetViews[String(sheetIndex)];
  saveAnalysis(doc, analysis);
}

export function sheetViewsFor(analysis: ExcelAnalysis | undefined, sheetIndex: number): ExcelSheetViewConfig[] {
  return analysis?.sheetViews?.[String(sheetIndex)] ?? [];
}

/** Applies a stored view to a sheet (hidden rows/cols); selection and filter are handled by the UI. */
export function applyViewToSheet(sheet: ExcelSheet, view: ExcelSheetViewConfig): void {
  if (view.hiddenRows?.length) sheet.hiddenRows = new Set(view.hiddenRows);
  else delete sheet.hiddenRows;
  if (view.hiddenCols?.length) sheet.hiddenCols = new Set(view.hiddenCols);
  else delete sheet.hiddenCols;
}

/** Restores the default (unfiltered, all rows/cols visible) state for a sheet. */
export function exitSheetView(sheet: ExcelSheet): void {
  delete sheet.hiddenRows;
  delete sheet.hiddenCols;
}
