import { attr, findChild, findChildren, type XmlNode } from '../binary/xml';
import type { ExcelSheet } from './types';

export type ConditionalOperator =
  | 'greaterThan' | 'lessThan' | 'between' | 'equal' | 'notEqual'
  | 'greaterThanOrEqual' | 'lessThanOrEqual' | 'containsText' | 'notContains';

export type IconSetName = '3Arrows' | '3TrafficLights' | '3Flags' | '3Symbols';

export interface ConditionalRule {
  range: string;
  type:
    | 'cellIs'
    | 'containsText'
    | 'duplicateValues'
    | 'uniqueValues'
    | 'top10'
    | 'aboveAverage'
    | 'dataBar'
    | 'colorScale'
    | 'iconSet'
    | 'expression';
  operator?: ConditionalOperator;
  formulas: string[];
  text?: string;
  /** 0-based count or % rank for top10/bottom10 rules. */
  rank?: number;
  percent?: boolean;
  bottom?: boolean;
  aboveAverage?: boolean;
  equalAverage?: boolean;
  gradient?: boolean;
  colors?: string[];
  iconSetName?: IconSetName;
  style?: { background?: string; color?: string; bold?: boolean; barColor?: string };
}

export interface ConditionalStyle {
  background?: string;
  color?: string;
  fontWeight?: string;
  barRatio?: number;
  barColor?: string;
  barGradient?: boolean;
  icon?: { set: IconSetName; level: 0 | 1 | 2 };
}

export function parseConditionalRules(sheet: ExcelSheet): ConditionalRule[] {
  if (!sheet.xmlRoot) return [];
  const rules: ConditionalRule[] = [];
  for (const block of findChildren(sheet.xmlRoot, 'conditionalFormatting')) {
    const range = attr(block, 'sqref');
    if (!range) continue;
    for (const node of findChildren(block, 'cfRule')) {
      rules.push(parseRule(range, node));
    }
  }
  return rules;
}

export function removeConditionalRule(sheet: ExcelSheet, index: number): boolean {
  if (!sheet.xmlRoot) return false;
  let counter = 0;
  for (const block of findChildren(sheet.xmlRoot, 'conditionalFormatting')) {
    const ruleIndex = block.children.findIndex((child) => child.name === 'cfRule' && counter++ === index);
    if (ruleIndex >= 0) {
      block.children.splice(ruleIndex, 1);
      if (!block.children.some((child) => child.name === 'cfRule')) {
        sheet.xmlRoot.children = sheet.xmlRoot.children.filter((child) => child !== block);
      }
      return true;
    }
  }
  return false;
}

export function clearConditionalRules(sheet: ExcelSheet): number {
  if (!sheet.xmlRoot) return 0;
  const blocks = findChildren(sheet.xmlRoot, 'conditionalFormatting');
  const count = blocks.reduce((sum, block) => sum + findChildren(block, 'cfRule').length, 0);
  sheet.xmlRoot.children = sheet.xmlRoot.children.filter((child) => child.name !== 'conditionalFormatting');
  return count;
}

function parseRule(range: string, node: XmlNode): ConditionalRule {
  const type = attr(node, 'type') ?? 'expression';
  const operator = attr(node, 'operator') as ConditionalOperator | undefined;
  const formulas = findChildren(node, 'formula').map((formula) => formula.text || '');
  const text = attr(node, 'text');
  const rank = attr(node, 'rank') ? Number(attr(node, 'rank')) : undefined;
  const percent = attr(node, 'percent') === '1';
  const bottom = attr(node, 'bottom') === '1';
  const aboveAverage = attr(node, 'aboveAverage') !== '0';
  const equalAverage = attr(node, 'equalAverage') === '1';
  const colors: string[] = [];
  const colorScale = findChild(node, 'colorScale');
  for (const value of findChildren(colorScale, 'cfvo')) {
    if (attr(value, 'rgb')) colors.push(`#${attr(value, 'rgb')!.slice(-6)}`);
  }
  for (const color of findChildren(colorScale, 'color')) {
    const rgb = attr(color, 'rgb');
    if (rgb) colors.push(`#${rgb.slice(-6)}`);
  }
  const dataBar = findChild(node, 'dataBar');
  const barColor = attr(findChild(dataBar, 'color'), 'rgb');
  const gradientAttr = attr(dataBar, 'gradient');
  const gradient = gradientAttr === undefined ? true : gradientAttr !== '0';
  const iconNode = findChild(node, 'iconSet');
  const rawIconSet = attr(iconNode, 'iconSet') as IconSetName | undefined;
  const customBg = attr(node, 'bgColor');
  const customFg = attr(node, 'fgColor');
  const customBold = attr(node, 'bold') === '1';

  const base: ConditionalRule = {
    range,
    type: type as ConditionalRule['type'],
    operator,
    formulas,
    text,
    rank,
    percent,
    bottom,
    aboveAverage,
    equalAverage,
    gradient,
    colors: colors.length ? colors : undefined,
    iconSetName: rawIconSet ?? (type === 'iconSet' ? '3TrafficLights' : undefined),
  };
  if (customBg || customFg || customBold) {
    base.style = { background: customBg, color: customFg, bold: customBold || undefined };
  } else if (type === 'cellIs') {
    base.style = { background: '#ffc7ce', color: '#9c0006', bold: operator === 'lessThan' };
  } else if (type === 'containsText' || type === 'duplicateValues') {
    base.style = { background: '#ffc7ce', color: '#9c0006' };
  } else if (type === 'uniqueValues' || type === 'top10' || type === 'aboveAverage') {
    base.style = { background: '#c6efce', color: '#006100' };
  } else if (type === 'dataBar') {
    base.style = { barColor: barColor ? `#${barColor.slice(-6)}` : '#638ec6' };
  }
  return base;
}

export function styleFor(rules: ConditionalRule[], ref: string, value: string | number | null, context: ExcelSheet): ConditionalStyle {
  let style: ConditionalStyle = {};
  const fallbackRaw = value === null ? (context.cells.get(ref)?.value ?? '') : value;
  for (const rule of rules) {
    if (!rangeContains(rule.range, ref)) continue;
    if (rule.type === 'colorScale') {
      const scale = evaluateColorScale(rule, fallbackRaw, context);
      if (scale) style = { ...style, ...scale };
      continue;
    }
    if (rule.type === 'dataBar') {
      const ratio = evaluateDataBarRatio(rule, fallbackRaw, context);
      if (ratio !== null) {
        style = {
          ...style,
          barColor: rule.style?.barColor ?? '#638ec6',
          barRatio: ratio,
          barGradient: rule.gradient !== false,
        };
      }
      continue;
    }
    if (rule.type === 'iconSet') {
      const icon = evaluateIconSet(rule, fallbackRaw, context);
      if (icon) style = { ...style, icon };
      continue;
    }
    if (matches(rule, fallbackRaw, context)) {
      const next = rule.style ?? {};
      style = {
        ...style,
        background: next.background ?? style.background,
        color: next.color ?? style.color,
        fontWeight: next.bold ? '700' : style.fontWeight,
      };
    }
  }
  return style;
}

export function rangeContains(range: string, ref: string): boolean {
  for (const part of range.split(/\s+/)) {
    const match = /^([A-Z]+)(\d+)(?::([A-Z]+)(\d+))?$/i.exec(part);
    if (!match) continue;
    const a = position(match[1], match[2]);
    const b = match[3] && match[4] ? position(match[3], match[4]) : a;
    const target = /^([A-Z]+)(\d+)$/i.exec(ref);
    if (!a || !b || !target) continue;
    const at = position(target[1], target[2])!;
    if (at.row >= Math.min(a.row, b.row) && at.row <= Math.max(a.row, b.row)
      && at.col >= Math.min(a.col, b.col) && at.col <= Math.max(a.col, b.col)) return true;
  }
  return false;
}

function toNumeric(value: string | number | null): { usable: boolean; num: number } {
  if (typeof value === 'number') return { usable: Number.isFinite(value), num: value };
  const raw = String(value ?? '').replace(/,/g, '').trim();
  if (raw === '') return { usable: false, num: 0 };
  const num = Number(raw);
  return { usable: Number.isFinite(num), num };
}

function rangeValues(range: string, context: ExcelSheet): { numerics: number[]; texts: string[] } {
  const numerics: number[] = [];
  const texts: string[] = [];
  context.cells.forEach((cell, cellRef) => {
    if (!rangeContains(range, cellRef)) return;
    const val = (cell.value ?? '').trim();
    if (val === '') return;
    texts.push(val.toLowerCase());
    const parsed = toNumeric(cell.value);
    if (cell.type === 'number' || parsed.usable) numerics.push(parsed.num);
  });
  return { numerics, texts };
}

function matches(rule: ConditionalRule, value: string | number | null, context: ExcelSheet): boolean {
  const { usable, num: numericVal } = toNumeric(value);
  const target = number(rule.formulas[0], context);
  const upper = number(rule.formulas[1], context);
  switch (rule.type) {
    case 'cellIs':
      if (!usable) return false;
      switch (rule.operator) {
        case 'greaterThan': return numericVal > target;
        case 'lessThan': return numericVal < target;
        case 'greaterThanOrEqual': return numericVal >= target;
        case 'lessThanOrEqual': return numericVal <= target;
        case 'equal': return numericVal === target;
        case 'notEqual': return numericVal !== target;
        case 'between': return numericVal >= Math.min(target, upper) && numericVal <= Math.max(target, upper);
        default: return false;
      }
    case 'containsText': {
      const haystack = String(value ?? '').toLowerCase();
      const needle = (rule.text ?? rule.formulas[0] ?? '').toLowerCase();
      return needle.length > 0 && (rule.operator === 'notContains' ? !haystack.includes(needle) : haystack.includes(needle));
    }
    case 'duplicateValues':
    case 'uniqueValues': {
      const key = String(value ?? '').trim().toLowerCase();
      if (!key) return false;
      const { texts } = rangeValues(rule.range, context);
      let count = 0;
      for (const item of texts) {
        if (item === key) count++;
      }
      return rule.type === 'duplicateValues' ? count > 1 : count === 1;
    }
    case 'expression':
      return evaluateExpression(rule.formulas[0] ?? '', context) === true;
    case 'top10': {
      if (!usable) return false;
      const { numerics } = rangeValues(rule.range, context);
      if (!numerics.length) return false;
      const sorted = numerics.slice().sort((a, b) => rule.bottom ? a - b : b - a);
      const rankVal = rule.rank ?? 10;
      const count = rule.percent
        ? Math.max(1, Math.min(sorted.length, Math.ceil((sorted.length * rankVal) / 100)))
        : Math.max(1, Math.min(sorted.length, Math.round(rankVal)));
      const cutoff = sorted[count - 1];
      return rule.bottom ? numericVal <= cutoff : numericVal >= cutoff;
    }
    case 'aboveAverage': {
      if (!usable) return false;
      const { numerics } = rangeValues(rule.range, context);
      if (!numerics.length) return false;
      const avg = numerics.reduce((sum, n) => sum + n, 0) / numerics.length;
      if (rule.aboveAverage === false) {
        return rule.equalAverage ? numericVal <= avg : numericVal < avg;
      }
      return rule.equalAverage ? numericVal >= avg : numericVal > avg;
    }
    default:
      return false;
  }
}

function cellRatioInRange(rule: ConditionalRule, value: string | number | null, context: ExcelSheet): number | null {
  const { usable, num } = toNumeric(value);
  if (!usable) return null;
  const { numerics } = rangeValues(rule.range, context);
  if (!numerics.length) return null;
  const min = Math.min(...numerics);
  const max = Math.max(...numerics);
  if (max === min) return 0.5;
  return Math.max(0, Math.min(1, (num - min) / (max - min)));
}

function evaluateColorScale(rule: ConditionalRule, value: string | number | null, context: ExcelSheet): ConditionalStyle | null {
  const ratio = cellRatioInRange(rule, value, context);
  if (ratio === null) return null;
  const colors = rule.colors?.length ? rule.colors : ['#f8696b', '#ffeb84', '#63be7b'];
  if (colors.length === 1) return { background: colors[0] };
  const scaled = ratio * (colors.length - 1);
  const idx = Math.min(colors.length - 2, Math.floor(scaled));
  const localT = scaled - idx;
  return { background: interpolateHex(colors[idx], colors[idx + 1], localT) };
}

function evaluateDataBarRatio(rule: ConditionalRule, value: string | number | null, context: ExcelSheet): number | null {
  const { usable, num } = toNumeric(value);
  if (!usable) return null;
  const { numerics } = rangeValues(rule.range, context);
  if (!numerics.length) return null;
  const min = Math.min(...numerics, 0);
  const max = Math.max(...numerics);
  if (max === min) return num > 0 ? 1 : 0;
  return Math.max(0, Math.min(1, (num - min) / (max - min)));
}

function evaluateIconSet(
  rule: ConditionalRule,
  value: string | number | null,
  context: ExcelSheet,
): { set: IconSetName; level: 0 | 1 | 2 } | null {
  const ratio = cellRatioInRange(rule, value, context);
  if (ratio === null) return null;
  const set: IconSetName = rule.iconSetName ?? '3TrafficLights';
  const level: 0 | 1 | 2 = ratio >= 2 / 3 ? 2 : ratio >= 1 / 3 ? 1 : 0;
  return { set, level };
}

function interpolateHex(a: string, b: string, t: number): string {
  const parse = (hex: string): [number, number, number] => {
    const clean = hex.replace('#', '').padStart(6, '0').slice(-6);
    return [parseInt(clean.slice(0, 2), 16), parseInt(clean.slice(2, 4), 16), parseInt(clean.slice(4, 6), 16)];
  };
  const [r1, g1, b1] = parse(a);
  const [r2, g2, b2] = parse(b);
  const mix = (c1: number, c2: number) => Math.round(c1 + (c2 - c1) * t).toString(16).padStart(2, '0');
  return `#${mix(r1, r2)}${mix(g1, g2)}${mix(b1, b2)}`;
}

function evaluateExpression(expression: string, context: ExcelSheet): boolean {
  const ref = /([A-Z]+\d+)\s*(=|<>|>=|<=|>|<)\s*("?[^"]*"?)/i.exec(expression);
  if (!ref) return false;
  const cell = context.cells.get(ref[1].toUpperCase());
  if (!cell) return false;
  const left = Number(cell.value.replace(/,/g, ''));
  const right = Number(ref[3].replace(/"/g, ''));
  if (!Number.isFinite(left) || !Number.isFinite(right)) return false;
  switch (ref[2]) {
    case '=': return left === right;
    case '<>': return left !== right;
    case '>': return left > right;
    case '<': return left < right;
    case '>=': return left >= right;
    default: return left <= right;
  }
}

function number(formula: string | undefined, context: ExcelSheet): number {
  if (!formula) return 0;
  const ref = /^([A-Z]+\d+)$/i.exec(formula);
  if (ref) {
    const cell = context.cells.get(ref[1].toUpperCase());
    return cell ? Number(cell.value.replace(/,/g, '')) || 0 : 0;
  }
  return Number(formula) || 0;
}

function position(letters: string, digits: string): { row: number; col: number } | null {
  const row = Number(digits);
  if (!Number.isFinite(row) || row < 1) return null;
  let col = 0;
  for (const char of letters.toUpperCase()) col = col * 26 + (char.charCodeAt(0) - 64);
  return { row, col };
}
