import { attr, findChild, findChildren, type XmlNode } from '../binary/xml';
import type { ExcelDocument, ExcelProtectionOptions, ExcelSheet } from './types';
import { ensureSheetXmlPart, ensureWorkbookXmlStructure } from './xlsx-xml-sync';

export interface DefinedName {
  name: string;
  formula: string;
  localSheetId?: number;
}

export function parseDefinedNames(document: ExcelDocument): DefinedName[] {
  const root = workbookNode(document);
  if (!root) return [];
  return findChildren(findChild(root, 'definedNames'), 'definedName').map((node) => ({
    name: attr(node, 'name') ?? '',
    formula: node.text,
    localSheetId: attr(node, 'localSheetId') !== undefined ? Number(attr(node, 'localSheetId')) : undefined,
  })).filter((item) => item.name);
}

export function addDefinedName(document: ExcelDocument, name: string, formula: string, localSheetId?: number): boolean {
  const root = workbookNode(document);
  const cleanName = name.trim().replace(/\s+/g, '_');
  if (!root || !cleanName || !formula.trim()) return false;
  let container = findChild(root, 'definedNames');
  if (!container) {
    container = { name: 'definedNames', attrs: {}, text: '', children: [] };
    root.children.push(container);
  }
  const existing = container.children.find((node) => attr(node, 'name') === cleanName);
  const attrs: Record<string, string> = { name: cleanName };
  if (localSheetId !== undefined) attrs['localSheetId'] = String(localSheetId);
  if (existing) {
    existing.attrs = attrs;
    existing.text = formula.trim();
  } else {
    container.children.push({ name: 'definedName', attrs, text: formula.trim(), children: [] });
  }
  return true;
}

export function removeDefinedName(document: ExcelDocument, name: string): boolean {
  const root = workbookNode(document);
  const container = root ? findChild(root, 'definedNames') : null;
  if (!container) return false;
  const before = container.children.length;
  container.children = container.children.filter((node) => attr(node, 'name') !== name);
  return container.children.length !== before;
}

export function setWorkbookProtection(document: ExcelDocument, enabled: boolean): void {
  ensureWorkbookXmlStructure(document);
  const root = workbookNode(document);
  if (!root) return;
  root.children = root.children.filter((child) => child.name !== 'workbookProtection');
  if (enabled) {
    root.children.push({ name: 'workbookProtection', attrs: { lockStructure: '1' }, text: '', children: [] });
  }
}

export function workbookProtected(document: ExcelDocument): boolean {
  const root = workbookNode(document);
  return Boolean(root && findChild(root, 'workbookProtection'));
}

export function setSheetProtection(sheet: ExcelSheet, enabled: boolean, options: ExcelProtectionOptions = {}): void {
  const root = sheet.xmlRoot ?? ensureSheetXmlPart(sheet);
  root.children = root.children.filter((child) => child.name !== 'sheetProtection');
  sheet.protectionOptions = { ...options };
  if (enabled) {
    const attrs: Record<string, string> = { sheet: '1', objects: '1', scenarios: '1' };
    if (options.passwordHash) attrs['password'] = options.passwordHash;
    // OOXML protection attributes are "1 = blocked": write 0 for permissions the user keeps.
    if (options.allowFormatCells) attrs['formatCells'] = '0';
    if (options.allowInsertRows) attrs['insertRows'] = '0';
    if (options.allowInsertCols) attrs['insertColumns'] = '0';
    if (options.allowDeleteRows) attrs['deleteRows'] = '0';
    if (options.allowDeleteCols) attrs['deleteColumns'] = '0';
    if (options.allowSort) attrs['sort'] = '0';
    if (options.allowAutoFilter) attrs['autoFilter'] = '0';
    root.children.unshift({ name: 'sheetProtection', attrs, text: '', children: [] });
    sheet.protected = true;
    if (options.paused) {
      delete sheet.protected;
      root.children = root.children.filter((child) => child.name !== 'sheetProtection');
    }
  } else {
    delete sheet.protected;
  }
}

/** Excel's legacy 16-bit sheet-password hash (the value stored in the `password` attribute). */
export function hashExcelPassword(password: string): string {
  let hash = 0;
  for (let i = 0; i < password.length; i++) {
    hash = ((hash >> 14) & 1) | ((hash << 1) & 0x7fff);
    hash ^= password.charCodeAt(i);
  }
  hash = ((hash >> 14) & 1) | ((hash << 1) & 0x7fff);
  hash ^= password.length;
  hash ^= 0xce4b;
  return (hash & 0xffff).toString(16).toUpperCase().padStart(4, '0');
}

/** Reads sheetProtection attributes into `sheet.protected` / `sheet.protectionOptions`. */
export function parseSheetProtection(sheet: ExcelSheet): void {
  const root = sheet.xmlRoot;
  const node = root ? findChild(root, 'sheetProtection') : null;
  if (!node) return;
  const blocked = (name: string): boolean | undefined => {
    const value = attr(node, name);
    return value === undefined ? undefined : value !== '0' && value !== 'false';
  };
  sheet.protected = attr(node, 'sheet') === '1' || attr(node, 'sheet') === 'true' || Boolean(attr(node, 'password'));
  sheet.protectionOptions = {
    passwordHash: attr(node, 'password') || undefined,
    allowFormatCells: blocked('formatCells') === false,
    allowInsertRows: blocked('insertRows') === false,
    allowInsertCols: blocked('insertColumns') === false,
    allowDeleteRows: blocked('deleteRows') === false,
    allowDeleteCols: blocked('deleteColumns') === false,
    allowSort: blocked('sort') === false,
    allowAutoFilter: blocked('autoFilter') === false,
  };
}

export function pauseSheetProtection(sheet: ExcelSheet, paused: boolean): void {
  const options = { ...(sheet.protectionOptions ?? {}), paused };
  const root = sheet.xmlRoot ?? ensureSheetXmlPart(sheet);
  if (paused) {
    root.children = root.children.filter((child) => child.name !== 'sheetProtection');
    delete sheet.protected;
  } else {
    sheet.protected = true;
    setSheetProtection(sheet, true, options);
  }
  sheet.protectionOptions = options;
}

function workbookNode(document: ExcelDocument): XmlNode | null {
  const root = document.workbookRoot;
  if (!root) return null;
  return findChild(root, 'workbook') ?? root;
}
