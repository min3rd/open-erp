import { attr, findChild, findChildren, type XmlNode } from '../binary/xml';
import type { IconSetName } from './conditional';
import type { ExcelSheet } from './types';
import { ensureSheetXmlPart } from './xlsx-xml-sync';

export interface ConditionalRuleInput {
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
    | 'iconSet';
  operator?: 'greaterThan' | 'lessThan' | 'between' | 'equal' | 'notEqual' | 'greaterThanOrEqual' | 'lessThanOrEqual' | 'notContains';
  value?: string;
  value2?: string;
  text?: string;
  color?: string;
  colors?: string[];
  gradient?: boolean;
  rank?: number;
  percent?: boolean;
  bottom?: boolean;
  aboveAverage?: boolean;
  equalAverage?: boolean;
  iconSetName?: IconSetName;
  bgColor?: string;
  fgColor?: string;
  bold?: boolean;
}

export interface ValidationRuleInput {
  ranges: string;
  type: 'any' | 'none' | 'list' | 'whole' | 'decimal' | 'date' | 'time' | 'textLength' | 'custom';
  operator?: 'between' | 'notBetween' | 'equal' | 'notEqual' | 'greaterThan' | 'lessThan' | 'greaterThanOrEqual' | 'lessThanOrEqual';
  formula1: string;
  formula2?: string;
  allowBlank?: boolean;
  errorStyle?: 'stop' | 'warning' | 'information';
  errorTitle?: string;
  errorMessage?: string;
  promptTitle?: string;
  promptMessage?: string;
  showInputMessage?: boolean;
}

export function addConditionalRule(sheet: ExcelSheet, input: ConditionalRuleInput): boolean {
  const root = sheet.xmlRoot ?? ensureSheetXmlPart(sheet);
  const existingBlocks = findChildren(root, 'conditionalFormatting');
  const existingCount = existingBlocks.reduce((sum, b) => sum + findChildren(b, 'cfRule').length, 0);
  let block = existingBlocks.find((b) => attr(b, 'sqref') === input.range);
  if (!block) {
    block = { name: 'conditionalFormatting', attrs: { sqref: input.range }, text: '', children: [] };
    insertBeforeTail(root, block);
  }
  const rule: XmlNode = {
    name: 'cfRule',
    attrs: { type: input.type, priority: String(existingCount + 1) },
    text: '',
    children: [],
  };
  if (input.operator) rule.attrs['operator'] = input.operator;
  if (input.text) rule.attrs['text'] = input.text;
  if (input.bgColor) rule.attrs['bgColor'] = input.bgColor;
  if (input.fgColor) rule.attrs['fgColor'] = input.fgColor;
  if (input.bold) rule.attrs['bold'] = '1';

  if (input.type === 'colorScale') {
    const scaleColors = input.colors?.length ? input.colors : ['#f8696b', '#ffeb84', '#63be7b'];
    const cfvos: XmlNode[] = scaleColors.length === 2
      ? [{ name: 'cfvo', attrs: { type: 'min' }, text: '', children: [] }, { name: 'cfvo', attrs: { type: 'max' }, text: '', children: [] }]
      : [
          { name: 'cfvo', attrs: { type: 'min' }, text: '', children: [] },
          { name: 'cfvo', attrs: { type: 'percentile', val: '50' }, text: '', children: [] },
          { name: 'cfvo', attrs: { type: 'max' }, text: '', children: [] },
        ];
    rule.children.push({
      name: 'colorScale',
      attrs: {},
      text: '',
      children: [
        ...cfvos,
        ...scaleColors.map((hex) => ({ name: 'color', attrs: { rgb: normalizeColor(hex) }, text: '', children: [] })),
      ],
    });
  } else if (input.type === 'dataBar') {
    rule.children.push({
      name: 'dataBar',
      attrs: { gradient: input.gradient === false ? '0' : '1' },
      text: '',
      children: [
        { name: 'cfvo', attrs: { type: 'min' }, text: '', children: [] },
        { name: 'cfvo', attrs: { type: 'max' }, text: '', children: [] },
        { name: 'color', attrs: { rgb: normalizeColor(input.color ?? '#638ec6') }, text: '', children: [] },
      ],
    });
  } else if (input.type === 'iconSet') {
    rule.children.push({
      name: 'iconSet',
      attrs: { iconSet: input.iconSetName ?? '3TrafficLights' },
      text: '',
      children: [
        { name: 'cfvo', attrs: { type: 'percent', val: '0' }, text: '', children: [] },
        { name: 'cfvo', attrs: { type: 'percent', val: '33' }, text: '', children: [] },
        { name: 'cfvo', attrs: { type: 'percent', val: '67' }, text: '', children: [] },
      ],
    });
  } else if (input.type === 'top10') {
    rule.attrs['rank'] = String(input.rank ?? 10);
    if (input.percent) rule.attrs['percent'] = '1';
    if (input.bottom) rule.attrs['bottom'] = '1';
  } else if (input.type === 'aboveAverage') {
    rule.attrs['aboveAverage'] = input.aboveAverage === false ? '0' : '1';
    if (input.equalAverage) rule.attrs['equalAverage'] = '1';
  } else {
    if (input.value) rule.children.push({ name: 'formula', attrs: {}, text: input.value, children: [] });
    if (input.value2) rule.children.push({ name: 'formula', attrs: {}, text: input.value2, children: [] });
  }
  block.children.push(rule);
  return true;
}

/** Reorders conditional formatting rule priority across blocks in `sheet.xmlRoot`. */
export function moveConditionalRule(sheet: ExcelSheet, fromIndex: number, toIndex: number): boolean {
  if (!sheet.xmlRoot || fromIndex === toIndex || fromIndex < 0 || toIndex < 0) return false;
  const blocks = findChildren(sheet.xmlRoot, 'conditionalFormatting');
  const flat: Array<{ sqref: string; rule: XmlNode }> = [];
  for (const block of blocks) {
    const sqref = attr(block, 'sqref') ?? 'A1';
    for (const rule of findChildren(block, 'cfRule')) {
      flat.push({ sqref, rule });
    }
  }
  if (fromIndex >= flat.length || toIndex >= flat.length) return false;
  const [moved] = flat.splice(fromIndex, 1);
  flat.splice(toIndex, 0, moved);
  sheet.xmlRoot.children = sheet.xmlRoot.children.filter((c) => c.name !== 'conditionalFormatting');
  flat.forEach((entry, idx) => {
    entry.rule.attrs['priority'] = String(idx + 1);
    const prevBlock = findChildren(sheet.xmlRoot!, 'conditionalFormatting').at(-1);
    if (prevBlock && attr(prevBlock, 'sqref') === entry.sqref) {
      prevBlock.children.push(entry.rule);
    } else {
      insertBeforeTail(sheet.xmlRoot!, {
        name: 'conditionalFormatting',
        attrs: { sqref: entry.sqref },
        text: '',
        children: [entry.rule],
      });
    }
  });
  return true;
}

export function addValidationRule(sheet: ExcelSheet, input: ValidationRuleInput): boolean {
  const root = sheet.xmlRoot ?? ensureSheetXmlPart(sheet);
  let container = findChild(root, 'dataValidations');
  if (!container) {
    container = { name: 'dataValidations', attrs: { count: '1' }, text: '', children: [] };
    insertBeforeTail(root, container);
  }
  const xmlType = input.type === 'any' ? 'none' : input.type;
  const rule: XmlNode = {
    name: 'dataValidation',
    attrs: {
      type: xmlType,
      operator: input.operator ?? 'between',
      sqref: input.ranges,
      allowBlank: input.allowBlank === false ? '0' : '1',
      showErrorMessage: '1',
    },
    text: '',
    children: [{ name: 'formula1', attrs: {}, text: input.formula1, children: [] }],
  };
  if (input.errorStyle) rule.attrs['errorStyle'] = input.errorStyle;
  if (input.errorTitle) rule.attrs['errorTitle'] = input.errorTitle;
  if (input.errorMessage) {
    rule.attrs['error'] = input.errorMessage;
    rule.attrs['errorMessage'] = input.errorMessage;
  }
  if (input.promptTitle || input.promptMessage || input.showInputMessage) {
    rule.attrs['showInputMessage'] = '1';
    if (input.promptTitle) rule.attrs['promptTitle'] = input.promptTitle;
    if (input.promptMessage) {
      rule.attrs['prompt'] = input.promptMessage;
      rule.attrs['promptMessage'] = input.promptMessage;
    }
  }
  if (input.formula2) rule.children.push({ name: 'formula2', attrs: {}, text: input.formula2, children: [] });
  container.children.push(rule);
  container.attrs['count'] = String(container.children.length);
  sheet.validations = [
    ...(sheet.validations ?? []),
    {
      sqref: input.ranges.split(/\s+/).filter(Boolean),
      type: xmlType,
      operator: input.operator ?? 'between',
      allowBlank: input.allowBlank !== false,
      showErrorMessage: true,
      errorStyle: input.errorStyle ?? 'stop',
      errorTitle: input.errorTitle,
      error: input.errorMessage,
      formula1: input.formula1,
      formula2: input.formula2,
    },
  ];
  return true;
}

function insertBeforeTail(root: XmlNode, node: XmlNode): void {
  const tail = root.children.findIndex((child) => child.name === 'tableParts' || child.name === 'extLst');
  if (tail < 0) root.children.push(node);
  else root.children.splice(tail, 0, node);
}

function normalizeColor(color: string): string {
  const hex = color.replace('#', '').toUpperCase();
  return `FF${hex.padStart(6, '0').slice(-6)}`;
}
