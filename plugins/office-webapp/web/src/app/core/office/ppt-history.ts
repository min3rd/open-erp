import type { XmlNode } from '../binary/xml';
import type { PptDocument, PptShape, PptSlide } from './types';

export interface PptHistorySnapshot {
  width: number;
  height: number;
  selectedSlide: number;
  slides: PptSlide[];
  presentationRoot?: XmlNode;
  presentationRelsRaw?: string;
  removedParts: string[];
}

const DEFAULT_MAX_HISTORY = 50;

function cloneXmlNode(node: XmlNode): XmlNode {
  return {
    name: node.name,
    attrs: { ...node.attrs },
    text: node.text,
    children: node.children.map(cloneXmlNode),
  };
}

function cloneShape(shape: PptShape): PptShape {
  const copy: PptShape = {
    ...shape,
    tableRows: shape.tableRows ? shape.tableRows.map((row) => [...row]) : undefined,
    chartData: shape.chartData
      ? {
          ...shape.chartData,
          categories: [...shape.chartData.categories],
          series: shape.chartData.series.map((s) => ({ ...s, values: [...s.values] })),
        }
      : undefined,
    smartArtNodes: shape.smartArtNodes
      ? shape.smartArtNodes.map((n) => ({ text: n.text, node: n.node ? cloneXmlNode(n.node) : undefined }))
      : undefined,
    children: shape.children ? shape.children.map(cloneShape) : undefined,
    diagramRoot: shape.diagramRoot ? cloneXmlNode(shape.diagramRoot) : undefined,
    xmlNode: shape.xmlNode ? cloneXmlNode(shape.xmlNode) : undefined,
    textNode: shape.textNode ? cloneXmlNode(shape.textNode) : undefined,
  };
  return copy;
}

function cloneSlide(slide: PptSlide): PptSlide {
  return {
    ...slide,
    shapes: slide.shapes.map(cloneShape),
    xmlRoot: slide.xmlRoot ? cloneXmlNode(slide.xmlRoot) : undefined,
    transition: slide.transition ? { ...slide.transition } : undefined,
    animations: slide.animations ? slide.animations.map((a) => ({ ...a })) : undefined,
    comments: slide.comments
      ? slide.comments.map((c) => ({ ...c, replies: c.replies ? c.replies.map((r) => ({ ...r })) : undefined }))
      : undefined,
    headerFooter: slide.headerFooter ? { ...slide.headerFooter } : undefined,
    inkStrokes: slide.inkStrokes
      ? slide.inkStrokes.map((s) => ({ ...s, points: s.points.map((p) => ({ ...p })) }))
      : undefined,
  };
}

export function capturePptSnapshot(doc: PptDocument, selectedSlide: number): PptHistorySnapshot {
  return {
    width: doc.width,
    height: doc.height,
    selectedSlide,
    slides: doc.slides.map(cloneSlide),
    presentationRoot: doc.presentationRoot ? cloneXmlNode(doc.presentationRoot) : undefined,
    presentationRelsRaw: doc.presentationRelsRaw,
    removedParts: [...(doc.removedParts ?? [])],
  };
}

export function restorePptSnapshot(doc: PptDocument, snapshot: PptHistorySnapshot): number {
  doc.width = snapshot.width;
  doc.height = snapshot.height;
  doc.slides = snapshot.slides.map(cloneSlide);
  if (snapshot.presentationRoot) doc.presentationRoot = cloneXmlNode(snapshot.presentationRoot);
  if (snapshot.presentationRelsRaw !== undefined) {
    doc.presentationRelsRaw = snapshot.presentationRelsRaw;
    doc.packageEntries?.set('ppt/_rels/presentation.xml.rels', new TextEncoder().encode(snapshot.presentationRelsRaw));
  }
  doc.removedParts = new Set(snapshot.removedParts);
  return Math.max(0, Math.min(doc.slides.length - 1, snapshot.selectedSlide));
}

export class PptHistoryStack {
  private readonly undoStack: PptHistorySnapshot[] = [];
  private readonly redoStack: PptHistorySnapshot[] = [];
  private readonly maxSize: number;

  constructor(maxSize = DEFAULT_MAX_HISTORY) {
    this.maxSize = Math.max(5, maxSize);
  }

  get canUndo(): boolean {
    return this.undoStack.length > 0;
  }

  get canRedo(): boolean {
    return this.redoStack.length > 0;
  }

  clear(): void {
    this.undoStack.length = 0;
    this.redoStack.length = 0;
  }

  push(doc: PptDocument, selectedSlide: number): void {
    this.undoStack.push(capturePptSnapshot(doc, selectedSlide));
    if (this.undoStack.length > this.maxSize) this.undoStack.shift();
    this.redoStack.length = 0;
  }

  undo(doc: PptDocument, currentSelectedSlide: number): number | null {
    const prev = this.undoStack.pop();
    if (!prev) return null;
    this.redoStack.push(capturePptSnapshot(doc, currentSelectedSlide));
    return restorePptSnapshot(doc, prev);
  }

  redo(doc: PptDocument, currentSelectedSlide: number): number | null {
    const next = this.redoStack.pop();
    if (!next) return null;
    this.undoStack.push(capturePptSnapshot(doc, currentSelectedSlide));
    return restorePptSnapshot(doc, next);
  }
}
