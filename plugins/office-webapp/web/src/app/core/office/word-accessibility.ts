import { attr, descendants, findChild, findChildren, type XmlNode } from '../binary/xml';
import type { WordDocument } from './types';

export type AccessibilityCode =
  | 'IMAGE_ALT_MISSING'
  | 'HEADING_SKIP'
  | 'EMPTY_HEADING'
  | 'TABLE_NO_HEADER';

export interface AccessibilityIssue {
  code: AccessibilityCode;
  paragraphIndex: number;
  node?: XmlNode;
  context?: string;
}

const IMAGE_NODE = 'pic:cNvPr';

const drawingOwnerByNode = new WeakMap<XmlNode, XmlNode>();

export function scanAccessibility(document: WordDocument): AccessibilityIssue[] {
  const issues: AccessibilityIssue[] = [];
  let previousHeading = 0;
  const seenDrawings = new Set<XmlNode>();
  const seenTables = new Set<XmlNode>();

  const inspectDrawing = (drawing: XmlNode, blockIndex: number): void => {
    if (seenDrawings.has(drawing)) return;
    seenDrawings.add(drawing);
    const picCnvPr = descendants(drawing, IMAGE_NODE)[0];
    const docPr = descendants(drawing, 'wp:docPr')[0];
    const targetNode = picCnvPr ?? docPr;
    if (!targetNode) return;
    if (picCnvPr) drawingOwnerByNode.set(picCnvPr, drawing);
    if (docPr) drawingOwnerByNode.set(docPr, drawing);
    const hasDescr = Boolean(attr(picCnvPr ?? null, 'descr') || attr(docPr ?? null, 'descr'));
    if (!hasDescr) {
      issues.push({
        code: 'IMAGE_ALT_MISSING',
        paragraphIndex: blockIndex,
        node: targetNode,
        context: attr(targetNode, 'name') ?? '',
      });
    }
  };

  document.blocks.forEach((block, index) => {
    if (block.kind === 'paragraph') {
      const level = block.paragraph.headingLevel ?? 0;
      const text = block.paragraph.runs.map((run) => run.text).join('').trim();
      if (level > 0) {
        if (!text) issues.push({ code: 'EMPTY_HEADING', paragraphIndex: index });
        if (previousHeading > 0 && level > previousHeading + 1) {
          issues.push({ code: 'HEADING_SKIP', paragraphIndex: index, context: `H${previousHeading} → H${level}` });
        }
        previousHeading = level;
      }
      if (block.paragraph.xmlNode) {
        for (const drawing of descendants(block.paragraph.xmlNode, 'w:drawing')) {
          inspectDrawing(drawing, index);
        }
      }
      return;
    }
    if (block.xmlNode) {
      for (const drawing of descendants(block.xmlNode, 'w:drawing')) inspectDrawing(drawing, index);
      seenTables.add(block.xmlNode);
      const firstRow = findChildren(block.xmlNode, 'w:tr')[0];
      const header = findChild(findChild(firstRow, 'w:trPr'), 'w:tblHeader');
      if (!header && !block.headerRows) {
        issues.push({ code: 'TABLE_NO_HEADER', paragraphIndex: index, node: block.xmlNode });
      }
    }
  });

  const root = document.xmlRoot;
  if (!root) return issues;

  for (const drawing of descendants(root, 'w:drawing')) {
    inspectDrawing(drawing, -1);
  }
  for (const table of descendants(root, 'w:tbl')) {
    if (seenTables.has(table)) continue;
    const firstRow = findChildren(table, 'w:tr')[0];
    const header = findChild(findChild(firstRow, 'w:trPr'), 'w:tblHeader');
    if (!header) issues.push({ code: 'TABLE_NO_HEADER', paragraphIndex: -1, node: table });
  }
  return issues;
}

export function setImageAlt(node: XmlNode, alt: string): void {
  const value = alt.trim();
  const applyAttr = (target: XmlNode): void => {
    if (!value) delete target.attrs['descr'];
    else target.attrs['descr'] = value;
  };
  applyAttr(node);
  const ownerDrawing = drawingOwnerByNode.get(node);
  if (ownerDrawing) {
    for (const sibling of [...descendants(ownerDrawing, IMAGE_NODE), ...descendants(ownerDrawing, 'wp:docPr')]) {
      applyAttr(sibling);
    }
  }
}

export function markTableHeader(table: XmlNode): boolean {
  const firstRow = findChildren(table, 'w:tr')[0];
  if (!firstRow) return false;
  let trPr = findChild(firstRow, 'w:trPr');
  if (!trPr) {
    trPr = { name: 'w:trPr', attrs: {}, text: '', children: [] };
    firstRow.children.unshift(trPr);
  }
  if (!findChild(trPr, 'w:tblHeader')) {
    trPr.children.push({ name: 'w:tblHeader', attrs: {}, text: '', children: [] });
  }
  return true;
}

export function accessibilitySummary(issues: AccessibilityIssue[]): Record<AccessibilityCode, number> {
  const summary: Record<AccessibilityCode, number> = {
    IMAGE_ALT_MISSING: 0,
    HEADING_SKIP: 0,
    EMPTY_HEADING: 0,
    TABLE_NO_HEADER: 0,
  };
  for (const issue of issues) summary[issue.code]++;
  return summary;
}
