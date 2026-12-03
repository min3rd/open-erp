import { attr, findChild, findChildren, textOf, type XmlNode } from '../binary/xml';
import { parseUserCellInput } from './excel-input';
import { evaluateFormula } from './formula';
import type { ExcelDocument, ExcelSheet } from './types';
import { numberToColumn, parseCellRef } from './xlsx';

export type ValidationType = 'list' | 'whole' | 'decimal' | 'date' | 'time' | 'textLength' | 'custom' | 'none';

export interface ValidationRule {
  ranges: string[];
  type: ValidationType;
  operator: string;
  formula1?: string;
  formula2?: string;
  allowBlank: boolean;
  showErrorMessage: boolean;
  errorStyle?: 'stop' | 'warning' | 'information';
  errorTitle?: string;
  errorMessage?: string;
  promptTitle?: string;
  promptMessage?: string;
}

export interface ValidationResult {
  valid: boolean;
  code?: string;
  params?: Record<string, string | number>;
}

export function parseValidations(sheet: ExcelSheet): ValidationRule[] {
  if (!sheet.xmlRoot) return [];
  const container = findChild(sheet.xmlRoot, 'dataValidations');
  if (!container) return [];
  return findChildren(container, 'dataValidation').map((node) => {
    const rawStyle = attr(node, 'errorStyle');
    const errorStyle = rawStyle === 'warning' || rawStyle === 'information' ? rawStyle : 'stop';
    return {
      ranges: (attr(node, 'sqref') ?? '').split(/\s+/).filter(Boolean),
      type: (attr(node, 'type') as ValidationType) ?? 'none',
      operator: attr(node, 'operator') ?? 'between',
      formula1: textValue(findChild(node, 'formula1')),
      formula2: textValue(findChild(node, 'formula2')),
      allowBlank: attr(node, 'allowBlank') !== '0',
      showErrorMessage: attr(node, 'showErrorMessage') !== '0',
      errorStyle,
      errorTitle: attr(node, 'errorTitle'),
      errorMessage: attr(node, 'errorMessage') ?? attr(node, 'error'),
      promptTitle: attr(node, 'promptTitle'),
      promptMessage: attr(node, 'promptMessage') ?? attr(node, 'prompt'),
    };
  });
}

export function validate(
  rule: ValidationRule,
  value: string,
  sheet?: ExcelSheet,
  workbook?: ExcelDocument,
  ref?: string,
): ValidationResult {
  if (value.trim() === '') return { valid: rule.allowBlank, code: rule.allowBlank ? undefined : 'VALIDATION_REQUIRED' };
  switch (rule.type) {
    case 'list': {
      const items = listItems(rule, sheet, workbook);
      const valid = items.some((item) => item.toLowerCase() === value.trim().toLowerCase());
      return valid ? { valid: true } : { valid: false, code: 'VALIDATION_LIST', params: { value } };
    }
    case 'whole': {
      const numeric = Number(value);
      if (!Number.isFinite(numeric) || !Number.isInteger(numeric)) {
        return { valid: false, code: 'VALIDATION_WHOLE', params: { value } };
      }
      return compare(numeric, rule, 'VALIDATION_WHOLE');
    }
    case 'decimal': {
      const numeric = Number(value.replace(/,/g, ''));
      if (!Number.isFinite(numeric)) return { valid: false, code: 'VALIDATION_DECIMAL', params: { value } };
      return compare(numeric, rule, 'VALIDATION_DECIMAL');
    }
    case 'textLength': {
      const length = value.length;
      return compare(length, rule, 'VALIDATION_LENGTH');
    }
    case 'date': {
      const numeric = Number(value);
      const resolved = Number.isFinite(numeric) ? numeric : Number(parseUserCellInput(value).value);
      if (!Number.isFinite(resolved)) return { valid: false, code: 'VALIDATION_DATE', params: { value } };
      return compare(resolved, rule, 'VALIDATION_DATE');
    }
    case 'time': {
      const numeric = Number(value);
      const resolved = Number.isFinite(numeric) ? numeric : Number(parseUserCellInput(value).value);
      if (!Number.isFinite(resolved)) return { valid: false, code: 'VALIDATION_TIME', params: { value } };
      return compare(resolved, rule, 'VALIDATION_TIME');
    }
    case 'custom': {
      if (sheet && rule.formula1) {
        const expr = rule.formula1.startsWith('=') ? rule.formula1 : `=${rule.formula1}`;
        const result = evaluateFormula(sheet, expr, workbook, ref);
        const valid = result === 'TRUE' || result === '1';
        return valid ? { valid: true } : { valid: false, code: 'VALIDATION_CUSTOM' };
      }
      const valid = value.trim().toLowerCase() === 'true' || value.trim() === '1';
      return valid ? { valid: true } : { valid: false, code: 'VALIDATION_CUSTOM' };
    }
    default:
      return { valid: true };
  }
}

export function listItems(rule: ValidationRule, sheet?: ExcelSheet, workbook?: ExcelDocument): string[] {
  const raw = (rule.formula1 ?? '').trim();
  if (raw.startsWith('"') && raw.endsWith('"')) {
    return raw.slice(1, -1).split(',').map((item) => item.trim()).filter(Boolean);
  }
  if (!raw.startsWith('=') && raw.includes(',')) {
    return raw.split(',').map((item) => item.trim()).filter(Boolean);
  }
  const refExpr = raw.startsWith('=') ? raw.slice(1).trim() : raw;
  const exIdx = refExpr.indexOf('!');
  let targetSheet = sheet;
  let rangePart = refExpr;
  if (exIdx >= 0) {
    const sName = refExpr.slice(0, exIdx).replace(/^'(.*)'$/, '$1').toLowerCase();
    targetSheet = workbook?.sheets.find((s) => s.name.toLowerCase() === sName) ?? targetSheet;
    rangePart = refExpr.slice(exIdx + 1);
  }
  const clean = rangePart.replace(/\$/g, '');
  const parts = clean.split(':');
  const a = parseCellRef(parts[0] ?? '');
  const b = parts[1] ? parseCellRef(parts[1]) : a;
  if (!targetSheet || !a || !b) return [];
  const items: string[] = [];
  for (let r = Math.min(a.row, b.row); r <= Math.max(a.row, b.row); r++) {
    for (let c = Math.min(a.col, b.col); c <= Math.max(a.col, b.col); c++) {
      const val = targetSheet.cells.get(`${numberToColumn(c)}${r}`)?.value;
      if (val !== undefined && val !== '') items.push(val);
    }
  }
  return items;
}

function compare(value: number, rule: ValidationRule, code: string): ValidationResult {
  const low = bound(rule.formula1);
  const high = bound(rule.formula2);
  const operator = rule.operator;
  const valid = operator === 'notBetween'
    ? value < Math.min(low, high) || value > Math.max(low, high)
    : operator === 'equal' ? value === low
    : operator === 'notEqual' ? value !== low
    : operator === 'greaterThan' ? value > low
    : operator === 'lessThan' ? value < low
    : operator === 'greaterThanOrEqual' ? value >= low
    : operator === 'lessThanOrEqual' ? value <= low
    : value >= Math.min(low, high) && value <= Math.max(low, high);
  return valid ? { valid: true } : { valid: false, code, params: { value, min: low, max: high } };
}

function bound(formula: string | undefined): number {
  if (!formula) return 0;
  const parsed = Number(formula);
  return Number.isFinite(parsed) ? parsed : 0;
}

function textValue(node: XmlNode | null): string | undefined {
  if (!node) return undefined;
  const value = textOf(node).trim();
  return value === '' ? undefined : value;
}
