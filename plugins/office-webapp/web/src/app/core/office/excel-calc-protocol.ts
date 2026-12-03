export interface ExcelCalcCell {
  ref: string;
  value: string;
  formula?: string;
  type: string;
}

export interface ExcelCalcSheet {
  name: string;
  cells: ExcelCalcCell[];
}

export type ExcelCalcRequest =
  | { type: 'EXCEL_INIT_WORKBOOK'; id: number; sheets: ExcelCalcSheet[] }
  | { type: 'EXCEL_SET_CELL'; id: number; sheetIndex: number; cell: ExcelCalcCell }
  | { type: 'EXCEL_SET_RANGE'; id: number; sheetIndex: number; cells: ExcelCalcCell[] }
  | { type: 'EXCEL_INSERT_ROWS'; id: number; sheetIndex: number; start: number; count: number }
  | { type: 'EXCEL_DELETE_ROWS'; id: number; sheetIndex: number; start: number; count: number }
  | { type: 'EXCEL_INSERT_COLS'; id: number; sheetIndex: number; start: number; count: number }
  | { type: 'EXCEL_DELETE_COLS'; id: number; sheetIndex: number; start: number; count: number }
  | { type: 'EXCEL_RECALC'; id: number; sheetIndex?: number };

export interface ExcelCalcDone {
  type: 'EXCEL_CALC_DONE';
  id: number;
  sheetIndex: number;
  changed: string[];
  order: string[];
  values: Record<string, string>;
  durationMs: number;
  usedWorker: boolean;
}
