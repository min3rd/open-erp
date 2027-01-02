/**
 * Canonical geometry helpers for the PowerPoint stage and SVG selection overlay.
 * All pointer conversions flow through `toStagePoint` so drag, resize and rotate
 * stay accurate within 1px across 50%-200% zoom and any devicePixelRatio.
 */

export interface PptRectBox {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface PptPoint {
  x: number;
  y: number;
}

export type PptResizeHandle = 'nw' | 'n' | 'ne' | 'e' | 'se' | 's' | 'sw' | 'w';

export type PptAlignMode = 'left' | 'center' | 'right' | 'top' | 'middle' | 'bottom';

export interface StageRectLike {
  left: number;
  top: number;
  width: number;
  height: number;
}

export const PPT_MIN_SHAPE_WIDTH = 16;
export const PPT_MIN_SHAPE_HEIGHT = 12;
export const PPT_SLIDE_16_9_EMU = { cx: 12192000, cy: 6858000 };
export const PPT_SLIDE_4_3_EMU = { cx: 9144000, cy: 6858000 };
export const PPT_EMU_PER_PX = 9525;

export function emuToPx(emu: number): number {
  return Math.round(emu / PPT_EMU_PER_PX);
}

export function pxToEmu(px: number): number {
  return Math.round(px * PPT_EMU_PER_PX);
}

/**
 * Single source of truth converting viewport client coordinates into slide
 * logical coordinates (`0..slideWidth`, `0..slideHeight`).
 */
export function toStagePoint(
  clientX: number,
  clientY: number,
  stageRect: StageRectLike,
  slideWidth: number,
  slideHeight: number,
): PptPoint {
  const safeW = stageRect.width > 0 ? stageRect.width : 1;
  const safeH = stageRect.height > 0 ? stageRect.height : 1;
  return {
    x: ((clientX - stageRect.left) / safeW) * slideWidth,
    y: ((clientY - stageRect.top) / safeH) * slideHeight,
  };
}

/**
 * Fits a slide into a viewport container at the given zoom percentage (50..200)
 * while strictly preserving slide aspect ratio.
 */
export function fitStageDimensions(
  containerWidth: number,
  containerHeight: number,
  slideWidth: number,
  slideHeight: number,
  zoomPct = 100,
): { width: number; height: number; scale: number } {
  const safeSlideW = Math.max(1, slideWidth);
  const safeSlideH = Math.max(1, slideHeight);
  const safeContainerW = Math.max(120, containerWidth);
  const safeContainerH = Math.max(90, containerHeight);
  const fitScale = Math.min(safeContainerW / safeSlideW, safeContainerH / safeSlideH, 1.5);
  const clampedZoom = Math.max(25, Math.min(250, zoomPct)) / 100;
  const scale = fitScale * clampedZoom;
  return {
    width: Math.round(safeSlideW * scale),
    height: Math.round(safeSlideH * scale),
    scale,
  };
}

/** Resizes a shape box using one of the 8 SVG selection handles. */
export function resizeBoxByHandle(
  box: PptRectBox,
  handle: PptResizeHandle,
  dx: number,
  dy: number,
  keepAspect = false,
): PptRectBox {
  let left = box.x;
  let top = box.y;
  let right = box.x + box.width;
  let bottom = box.y + box.height;

  const hasW = handle.includes('w');
  const hasE = handle.includes('e');
  const hasN = handle.includes('n');
  const hasS = handle.includes('s');

  if (hasW) left += dx;
  if (hasE) right += dx;
  if (hasN) top += dy;
  if (hasS) bottom += dy;

  if (right - left < PPT_MIN_SHAPE_WIDTH) {
    if (hasW && !hasE) left = right - PPT_MIN_SHAPE_WIDTH;
    else right = left + PPT_MIN_SHAPE_WIDTH;
  }
  if (bottom - top < PPT_MIN_SHAPE_HEIGHT) {
    if (hasN && !hasS) top = bottom - PPT_MIN_SHAPE_HEIGHT;
    else bottom = top + PPT_MIN_SHAPE_HEIGHT;
  }

  let width = right - left;
  let height = bottom - top;

  if (keepAspect && box.width > 0 && box.height > 0 && (hasW || hasE) && (hasN || hasS)) {
    const aspect = box.width / box.height;
    if (Math.abs(dx) >= Math.abs(dy)) {
      const nextHeight = Math.max(PPT_MIN_SHAPE_HEIGHT, width / aspect);
      if (hasN && !hasS) top = bottom - nextHeight;
      height = nextHeight;
    } else {
      const nextWidth = Math.max(PPT_MIN_SHAPE_WIDTH, height * aspect);
      if (hasW && !hasE) left = right - nextWidth;
      width = nextWidth;
    }
  }

  return {
    x: Math.round(left),
    y: Math.round(top),
    width: Math.round(width),
    height: Math.round(height),
  };
}

/** Computes rotation angle in degrees `[0, 360)` relative to shape center. */
export function computeRotationDeg(center: PptPoint, point: PptPoint, snap15 = false): number {
  const rad = Math.atan2(point.y - center.y, point.x - center.x);
  // Rotate handle sits directly above center (-90 deg in screen coordinates).
  let deg = (rad * 180) / Math.PI + 90;
  deg = ((deg % 360) + 360) % 360;
  if (snap15) deg = Math.round(deg / 15) * 15;
  return Math.round(deg) % 360;
}

export function normalizeBox(p1: PptPoint, p2: PptPoint): PptRectBox {
  const x = Math.min(p1.x, p2.x);
  const y = Math.min(p1.y, p2.y);
  return {
    x,
    y,
    width: Math.abs(p2.x - p1.x),
    height: Math.abs(p2.y - p1.y),
  };
}

export function boxesIntersect(a: PptRectBox, b: PptRectBox): boolean {
  return a.x <= b.x + b.width
    && a.x + a.width >= b.x
    && a.y <= b.y + b.height
    && a.y + a.height >= b.y;
}

export function alignShapeBoxes(
  boxes: PptRectBox[],
  mode: PptAlignMode,
  canvasWidth?: number,
  canvasHeight?: number,
): PptRectBox[] {
  if (!boxes.length) return [];
  if (boxes.length === 1 && canvasWidth !== undefined && canvasHeight !== undefined) {
    const b = boxes[0];
    switch (mode) {
      case 'left': return [{ ...b, x: 0 }];
      case 'center': return [{ ...b, x: Math.round((canvasWidth - b.width) / 2) }];
      case 'right': return [{ ...b, x: Math.round(canvasWidth - b.width) }];
      case 'top': return [{ ...b, y: 0 }];
      case 'middle': return [{ ...b, y: Math.round((canvasHeight - b.height) / 2) }];
      case 'bottom': return [{ ...b, y: Math.round(canvasHeight - b.height) }];
    }
  }
  const minX = Math.min(...boxes.map((b) => b.x));
  const maxX = Math.max(...boxes.map((b) => b.x + b.width));
  const minY = Math.min(...boxes.map((b) => b.y));
  const maxY = Math.max(...boxes.map((b) => b.y + b.height));
  const midX = (minX + maxX) / 2;
  const midY = (minY + maxY) / 2;
  return boxes.map((b) => {
    switch (mode) {
      case 'left': return { ...b, x: Math.round(minX) };
      case 'center': return { ...b, x: Math.round(midX - b.width / 2) };
      case 'right': return { ...b, x: Math.round(maxX - b.width) };
      case 'top': return { ...b, y: Math.round(minY) };
      case 'middle': return { ...b, y: Math.round(midY - b.height / 2) };
      case 'bottom': return { ...b, y: Math.round(maxY - b.height) };
    }
  });
}

export function distributeShapeBoxes(boxes: PptRectBox[], axis: 'horizontal' | 'vertical'): PptRectBox[] {
  if (boxes.length < 3) return boxes.map((b) => ({ ...b }));
  const indexed = boxes.map((box, index) => ({ box, index }));
  if (axis === 'horizontal') {
    indexed.sort((a, b) => a.box.x - b.box.x);
    const start = indexed[0].box.x;
    const end = indexed[indexed.length - 1].box.x + indexed[indexed.length - 1].box.width;
    const totalSize = indexed.reduce((sum, item) => sum + item.box.width, 0);
    const gap = (end - start - totalSize) / (indexed.length - 1);
    let cursor = start;
    const out = new Array<PptRectBox>(boxes.length);
    for (const item of indexed) {
      out[item.index] = { ...item.box, x: Math.round(cursor) };
      cursor += item.box.width + gap;
    }
    return out;
  }
  indexed.sort((a, b) => a.box.y - b.box.y);
  const start = indexed[0].box.y;
  const end = indexed[indexed.length - 1].box.y + indexed[indexed.length - 1].box.height;
  const totalSize = indexed.reduce((sum, item) => sum + item.box.height, 0);
  const gap = (end - start - totalSize) / (indexed.length - 1);
  let cursor = start;
  const out = new Array<PptRectBox>(boxes.length);
  for (const item of indexed) {
    out[item.index] = { ...item.box, y: Math.round(cursor) };
    cursor += item.box.height + gap;
  }
  return out;
}
