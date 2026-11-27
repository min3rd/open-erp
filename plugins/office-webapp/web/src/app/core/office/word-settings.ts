import { findChild, parseXml, serializeXml, type XmlNode } from '../binary/xml';
import type { WordDocument } from './types';
import { CT_SETTINGS_ORDER, ensureContentTypeXml, insertInSchemaOrder, insertRelationshipXml } from './word-ooxml-util';

const SETTINGS_PATH = 'word/settings.xml';
const SETTINGS_TYPE = 'application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml';
const SETTINGS_REL = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings';
const W_NS = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main';

/** Parse word/settings.xml, creating an empty settings root when the part is absent. */
export function readSettingsRoot(entries: Map<string, Uint8Array>): XmlNode {
  const bytes = entries.get(SETTINGS_PATH);
  if (bytes) {
    const parsed = parseXml(new TextDecoder('utf-8').decode(bytes));
    return findChild(parsed, 'w:settings') ?? parsed;
  }
  return { name: 'w:settings', attrs: { 'xmlns:w': W_NS }, text: '', children: [] };
}

/** Serialize the settings root and make sure the package wires the part. */
export function writeSettingsRoot(document: WordDocument, root: XmlNode): void {
  const entries = document.packageEntries ?? new Map<string, Uint8Array>();
  document.packageEntries = entries;
  entries.set(SETTINGS_PATH, new TextEncoder().encode(
    '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' + serializeXml(root)));
  ensureRelationship(entries);
  ensureContentType(entries);
}

function ensureRelationship(entries: Map<string, Uint8Array>): void {
  const path = 'word/_rels/document.xml.rels';
  const rels = entries.get(path) ? new TextDecoder('utf-8').decode(entries.get(path)) : '';
  if (rels.includes('settings.xml')) return;
  const { xml } = insertRelationshipXml(rels, SETTINGS_REL, 'settings.xml', { id: 'rIdSettings' });
  entries.set(path, new TextEncoder().encode(xml));
}

function ensureContentType(entries: Map<string, Uint8Array>): void {
  const path = '[Content_Types].xml';
  const types = entries.get(path) ? new TextDecoder('utf-8').decode(entries.get(path)) : '';
  const xml = ensureContentTypeXml(types, 'Override', '/word/settings.xml', SETTINGS_TYPE);
  entries.set(path, new TextEncoder().encode(xml));
}

export function parseAutoHyphenation(entries: Map<string, Uint8Array>): boolean {
  const bytes = entries.get(SETTINGS_PATH);
  if (!bytes) return false;
  const settings = findChild(parseXml(new TextDecoder('utf-8').decode(bytes)), 'w:settings');
  const node = settings ? findChild(settings, 'w:autoHyphenation') : null;
  const val = node?.attrs['w:val'];
  return Boolean(node) && val !== '0' && val !== 'false';
}

export function setAutoHyphenation(document: WordDocument, enabled: boolean): void {
  const entries = document.packageEntries ?? new Map<string, Uint8Array>();
  document.packageEntries = entries;
  const root = readSettingsRoot(entries);
  root.children = root.children.filter((child) => child.name !== 'w:autoHyphenation');
  if (enabled) {
    insertInSchemaOrder(root, { name: 'w:autoHyphenation', attrs: { 'w:val': '1' }, text: '', children: [] }, CT_SETTINGS_ORDER);
  }
  writeSettingsRoot(document, root);
  document.autoHyphenation = enabled;
}
