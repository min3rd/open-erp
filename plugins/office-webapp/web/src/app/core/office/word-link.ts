import { attr, descendants, parseXml, type XmlNode } from '../binary/xml';
import type { WordDocument, WordParagraph, WordRun } from './types';
import { insertRelationshipXml } from './word-ooxml-util';
import { rewriteParagraphRuns } from './word-runs';

function relsPathForDocument(document?: WordDocument): string {
  const mainPath = document?.mainDocumentPath ?? 'word/document.xml';
  const slash = mainPath.lastIndexOf('/');
  return slash >= 0
    ? `${mainPath.slice(0, slash)}/_rels/${mainPath.slice(slash + 1)}.rels`
    : `_rels/${mainPath}.rels`;
}

export function insertHyperlink(document: WordDocument, blockIndex: number, text: string, url: string, atOffset?: number): boolean {
  const block = document.blocks[blockIndex];
  if (!block || block.kind !== 'paragraph' || !block.paragraph.xmlNode) return false;
  const value = text.trim() || url;
  if (!value || !url.trim()) return false;
  const trimmedUrl = url.trim();
  const docRoot = document.xmlRoot;
  if (docRoot && !docRoot.attrs['xmlns:r']) {
    docRoot.attrs['xmlns:r'] = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
  }
  if (atOffset !== undefined && atOffset >= 0) {
    let cursor = 0;
    const runs = block.paragraph.runs;
    const linkRun = { text: value, link: trimmedUrl, color: '#0563C1', underline: true };
    const nextRuns: typeof runs = [];
    let inserted = false;
    for (const r of runs) {
      const len = r.text?.length ?? 0;
      if (!inserted && cursor + len >= atOffset) {
        const cut = Math.max(0, Math.min(len, atOffset - cursor));
        if (cut > 0) nextRuns.push({ ...r, text: r.text.slice(0, cut) });
        nextRuns.push(linkRun);
        if (cut < len) nextRuns.push({ ...r, text: r.text.slice(cut) });
        inserted = true;
      } else {
        nextRuns.push(r);
      }
      cursor += len;
    }
    if (!inserted) nextRuns.push(linkRun);
    block.paragraph.runs = nextRuns;
    rewriteParagraphRuns(block.paragraph, document);
    return true;
  }
  const relId = trimmedUrl.startsWith('#') ? '' : ensureHyperlinkRel(document, trimmedUrl);
  const run: XmlNode = {
    name: 'w:r', attrs: {}, text: '', children: [
      { name: 'w:rPr', attrs: {}, text: '', children: [
        { name: 'w:color', attrs: { 'w:val': '0563C1' }, text: '', children: [] },
        { name: 'w:u', attrs: { 'w:val': 'single' }, text: '', children: [] },
      ] },
      { name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: value, children: [] },
    ],
  };
  block.paragraph.xmlNode.children.push({
    name: 'w:hyperlink',
    attrs: trimmedUrl.startsWith('#') ? { 'w:anchor': trimmedUrl.slice(1) } : { 'r:id': relId },
    text: '',
    children: [run],
  });
  block.paragraph.runs.push({ text: value, link: trimmedUrl, color: '#0563C1', underline: true, xmlNode: run });
  return true;
}

export function ensureHyperlinkRel(document: WordDocument, url: string): string {
  const entries = document.packageEntries ?? new Map<string, Uint8Array>();
  document.packageEntries = entries;
  const relsPath = relsPathForDocument(document);
  const relsBytes = entries.get(relsPath) ?? entries.get('word/_rels/document.xml.rels');
  const rels = relsBytes ? new TextDecoder('utf-8').decode(relsBytes) : '';
  const trimmed = url.trim();
  if (rels) {
    const parsed = parseXml(rels);
    for (const rel of descendants(parsed, 'Relationship')) {
      const type = attr(rel, 'Type') ?? '';
      const target = attr(rel, 'Target') ?? '';
      const id = attr(rel, 'Id');
      if (id && type.endsWith('/hyperlink') && target === trimmed) {
        return id;
      }
    }
  }
  const { xml, rId } = insertRelationshipXml(
    rels,
    'http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink',
    trimmed,
    { targetMode: 'External' },
  );
  entries.set(relsPath, new TextEncoder().encode(xml));
  return rId;
}

export function updateHyperlink(
  document: WordDocument,
  paragraph: WordParagraph,
  run: WordRun,
  nextUrl: string,
  nextText?: string,
): boolean {
  const url = nextUrl.trim();
  if (!url || !paragraph.runs.includes(run)) return false;
  run.link = url;
  if (nextText !== undefined && nextText.trim()) run.text = nextText;
  if (!url.startsWith('#')) ensureHyperlinkRel(document, url);
  if (paragraph.xmlNode) rewriteParagraphRuns(paragraph, document);
  return true;
}

export function removeHyperlink(
  document: WordDocument,
  paragraph: WordParagraph,
  run: WordRun,
): boolean {
  if (!run.link || !paragraph.runs.includes(run)) return false;
  delete run.link;
  if (run.color === '#0563C1') delete run.color;
  if (paragraph.xmlNode) rewriteParagraphRuns(paragraph, document);
  return true;
}
