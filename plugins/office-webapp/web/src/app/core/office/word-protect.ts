import { findChild, parseXml } from '../binary/xml';
import type { WordDocument } from './types';
import { CT_SETTINGS_ORDER, insertInSchemaOrder } from './word-ooxml-util';
import { readSettingsRoot, writeSettingsRoot } from './word-settings';

const SETTINGS_PATH = 'word/settings.xml';

export function parseProtection(entries: Map<string, Uint8Array>): boolean {
  const bytes = entries.get(SETTINGS_PATH);
  if (!bytes) return false;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const settings = findChild(root, 'w:settings') ?? root;
  const protection = findChild(settings, 'w:documentProtection');
  const enforcement = protection?.attrs['w:enforcement'];
  return Boolean(protection) && (enforcement === '1' || enforcement === 'true');
}

export function setDocumentProtection(
  document: WordDocument,
  enabled: boolean,
  options?: { forceUnlock?: boolean },
): boolean {
  const entries = document.packageEntries ?? new Map<string, Uint8Array>();
  document.packageEntries = entries;
  const root = readSettingsRoot(entries);
  const existing = findChild(root, 'w:documentProtection');
  if (!enabled && existing?.attrs['w:hash'] && !options?.forceUnlock) {
    return false;
  }
  root.children = root.children.filter((child) => child.name !== 'w:documentProtection');
  if (enabled) {
    insertInSchemaOrder(root, {
      name: 'w:documentProtection',
      attrs: { 'w:edit': 'readOnly', 'w:enforcement': '1' },
      text: '', children: [],
    }, CT_SETTINGS_ORDER);
  }
  writeSettingsRoot(document, root);
  document.protected = enabled;
  return true;
}

export function docVar(document: WordDocument, name: string): string | undefined {
  const entries = document.packageEntries ?? new Map<string, Uint8Array>();
  const bytes = entries.get(SETTINGS_PATH);
  if (!bytes) return undefined;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const settings = findChild(root, 'w:settings') ?? root;
  for (const variable of findChild(settings, 'w:docVars')?.children ?? []) {
    if (variable.attrs['w:name'] === name) return variable.attrs['w:val'];
  }
  return undefined;
}

export function setDocVar(document: WordDocument, name: string, value: string): void {
  const entries = document.packageEntries ?? new Map<string, Uint8Array>();
  document.packageEntries = entries;
  const root = readSettingsRoot(entries);
  let vars = findChild(root, 'w:docVars');
  if (!vars) {
    vars = { name: 'w:docVars', attrs: {}, text: '', children: [] };
    insertInSchemaOrder(root, vars, CT_SETTINGS_ORDER);
  }
  vars.children = vars.children.filter((child) => child.attrs['w:name'] !== name);
  vars.children.push({ name: 'w:docVar', attrs: { 'w:name': name, 'w:val': value }, text: '', children: [] });
  writeSettingsRoot(document, root);
}
