import { mediaMimeType } from './pptx';
import { imagesToPdf, type PdfRasterPage, type PdfTextLine } from './word-pdf';
import type { PptDocument, PptShape, PptSlide } from './types';

function wrapCanvasText(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string[] {
  const lines: string[] = [];
  for (const para of text.split(/\r?\n/)) {
    const words = para.split(/\s+/).filter(Boolean);
    if (!words.length) {
      lines.push('');
      continue;
    }
    let current = words[0];
    for (let i = 1; i < words.length; i++) {
      const candidate = `${current} ${words[i]}`;
      if (ctx.measureText(candidate).width <= maxWidth) {
        current = candidate;
      } else {
        lines.push(current);
        current = words[i];
      }
    }
    lines.push(current);
  }
  return lines;
}

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number,
): void {
  const rad = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + rad, y);
  ctx.lineTo(x + w - rad, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
  ctx.lineTo(x + w, y + h - rad);
  ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
  ctx.lineTo(x + rad, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
  ctx.lineTo(x, y + rad);
  ctx.quadraticCurveTo(x, y, x + rad, y);
  ctx.closePath();
}

async function loadImageFromBytes(bytes: Uint8Array, mime: string): Promise<HTMLImageElement | null> {
  if (typeof Image === 'undefined' || typeof URL === 'undefined') return null;
  const url = URL.createObjectURL(new Blob([bytes as BlobPart], { type: mime }));
  try {
    const img = new Image();
    await new Promise<void>((resolve, reject) => {
      img.onload = () => resolve();
      img.onerror = () => reject(new Error('IMG_LOAD_FAILED'));
      img.src = url;
    });
    return img;
  } catch {
    return null;
  } finally {
    URL.revokeObjectURL(url);
  }
}

export async function renderPptSlideToCanvas(
  slide: PptSlide,
  doc: PptDocument,
  canvas: HTMLCanvasElement,
  targetWidth = 1280,
  targetHeight = 720,
): Promise<PdfTextLine[]> {
  canvas.width = Math.max(1, Math.round(targetWidth));
  canvas.height = Math.max(1, Math.round(targetHeight));
  const ctx = canvas.getContext('2d');
  if (!ctx) return [];

  const slideW = doc.width || 1280;
  const slideH = doc.height || 720;
  const sx = canvas.width / slideW;
  const sy = canvas.height / slideH;
  const ptScale = 72 / 96;
  const textLines: PdfTextLine[] = [];

  // Background
  if (slide.backgroundGradient) {
    const colors = slide.backgroundGradient.match(/#[0-9A-Fa-f]{6}/g) ?? ['#FFFFFF', '#E2E8F0'];
    const grad = ctx.createLinearGradient(0, 0, canvas.width, canvas.height);
    grad.addColorStop(0, colors[0]);
    grad.addColorStop(1, colors[colors.length - 1]);
    ctx.fillStyle = grad;
  } else {
    ctx.fillStyle = slide.background ?? doc.theme?.background ?? '#FFFFFF';
  }
  ctx.fillRect(0, 0, canvas.width, canvas.height);

  const drawShape = async (shape: PptShape, offsetX = 0, offsetY = 0) => {
    if (shape.hidden) return;
    const x = (shape.x + offsetX) * sx;
    const y = (shape.y + offsetY) * sy;
    const w = Math.max(1, shape.width * sx);
    const h = Math.max(1, shape.height * sy);

    ctx.save();
    if (shape.opacity !== undefined) ctx.globalAlpha = shape.opacity;
    if (shape.rotation) {
      ctx.translate(x + w / 2, y + h / 2);
      ctx.rotate((shape.rotation * Math.PI) / 180);
      ctx.translate(-(x + w / 2), -(y + h / 2));
    }

    if (shape.kind === 'group' && shape.children) {
      for (const child of shape.children) {
        await drawShape(child, shape.x + offsetX, shape.y + offsetY);
      }
      ctx.restore();
      return;
    }

    if (shape.kind === 'line') {
      ctx.strokeStyle = shape.stroke ?? '#1E293B';
      ctx.lineWidth = Math.max(1, (shape.strokeWidth ?? 2) * sx);
      ctx.beginPath();
      ctx.moveTo(x, y + h / 2);
      ctx.lineTo(x + w, y + h / 2);
      ctx.stroke();
      if (shape.shapeType === 'arrow') {
        const head = Math.max(8, 12 * sx);
        ctx.fillStyle = shape.stroke ?? '#1E293B';
        ctx.beginPath();
        ctx.moveTo(x + w, y + h / 2);
        ctx.lineTo(x + w - head, y + h / 2 - head * 0.5);
        ctx.lineTo(x + w - head, y + h / 2 + head * 0.5);
        ctx.closePath();
        ctx.fill();
      }
      ctx.restore();
      return;
    }

    if ((shape.kind === 'image' || shape.kind === 'icon') && shape.imagePath) {
      const bytes = doc.packageEntries?.get(shape.imagePath);
      if (bytes) {
        const img = await loadImageFromBytes(bytes, mediaMimeType(shape.imagePath));
        if (img) {
          ctx.drawImage(img, x, y, w, h);
          ctx.restore();
          return;
        }
      }
    }

    if (shape.kind === 'table' && shape.tableRows?.length) {
      const rows = shape.tableRows;
      const cols = Math.max(1, ...rows.map((r) => r.length));
      const rowH = h / rows.length;
      const colW = w / cols;
      rows.forEach((row, rIdx) => {
        row.forEach((cell, cIdx) => {
          const cx = x + cIdx * colW;
          const cy = y + rIdx * rowH;
          ctx.fillStyle = rIdx === 0 ? '#1D4ED8' : (rIdx % 2 === 0 ? '#F8FAFC' : '#FFFFFF');
          ctx.fillRect(cx, cy, colW, rowH);
          ctx.strokeStyle = '#CBD5E1';
          ctx.lineWidth = 1;
          ctx.strokeRect(cx, cy, colW, rowH);
          ctx.fillStyle = rIdx === 0 ? '#FFFFFF' : '#1E293B';
          ctx.font = `${rIdx === 0 ? 'bold ' : ''}${Math.round(13 * sy)}px Calibri, Arial, sans-serif`;
          ctx.textBaseline = 'middle';
          ctx.fillText(cell, cx + 6 * sx, cy + rowH / 2, colW - 12 * sx);
        });
      });
      ctx.restore();
      return;
    }

    if (shape.kind === 'chart' && shape.chartData) {
      const data = shape.chartData;
      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(x, y, w, h);
      ctx.strokeStyle = '#E2E8F0';
      ctx.strokeRect(x, y, w, h);
      if (data.title) {
        ctx.fillStyle = '#0F172A';
        ctx.font = `bold ${Math.round(16 * sy)}px Calibri, Arial, sans-serif`;
        ctx.textAlign = 'center';
        ctx.fillText(data.title, x + w / 2, y + 26 * sy);
      }
      const vals = data.series.flatMap((s) => s.values);
      const maxVal = Math.max(1, ...vals, 0);
      const plotX = x + 48 * sx;
      const plotY = y + 48 * sy;
      const plotW = Math.max(40, w - 72 * sx);
      const plotH = Math.max(40, h - 88 * sy);
      const catCount = Math.max(1, data.categories.length);
      const serCount = Math.max(1, data.series.length);
      const groupW = plotW / catCount;
      const barW = Math.max(6, (groupW * 0.72) / serCount);
      data.series.forEach((s, sIdx) => {
        ctx.fillStyle = s.color || '#2563EB';
        data.categories.forEach((_, cIdx) => {
          const v = Math.max(0, s.values[cIdx] ?? 0);
          const bh = (v / maxVal) * plotH;
          const bx = plotX + cIdx * groupW + groupW * 0.14 + sIdx * barW;
          ctx.fillRect(bx, plotY + plotH - bh, barW - 2, bh);
        });
      });
      ctx.fillStyle = '#475569';
      ctx.font = `${Math.round(11 * sy)}px Calibri, Arial, sans-serif`;
      ctx.textAlign = 'center';
      data.categories.forEach((cat, cIdx) => {
        ctx.fillText(cat, plotX + cIdx * groupW + groupW / 2, plotY + plotH + 18 * sy);
      });
      ctx.restore();
      return;
    }

    if (shape.kind === 'smartart' && shape.smartArtNodes?.length) {
      const nodes = shape.smartArtNodes;
      const gap = 14 * sx;
      const nodeW = (w - gap * (nodes.length - 1)) / nodes.length;
      const fillClr = shape.smartArtColor ?? doc.theme?.primary ?? '#1D4ED8';
      nodes.forEach((node, idx) => {
        const nx = x + idx * (nodeW + gap);
        ctx.fillStyle = fillClr;
        drawRoundedRect(ctx, nx, y + h * 0.2, nodeW, h * 0.6, 6 * sx);
        ctx.fill();
        ctx.fillStyle = '#FFFFFF';
        ctx.font = `bold ${Math.round(14 * sy)}px Calibri, Arial, sans-serif`;
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillText(node.text, nx + nodeW / 2, y + h * 0.5, nodeW - 12 * sx);
      });
      ctx.restore();
      return;
    }

    // Shape fill/stroke
    if (shape.fill) {
      ctx.fillStyle = shape.fill;
      if (shape.shapeType === 'ellipse') {
        ctx.beginPath();
        ctx.ellipse(x + w / 2, y + h / 2, w / 2, h / 2, 0, 0, Math.PI * 2);
        ctx.fill();
      } else if (shape.shapeType === 'roundRect') {
        drawRoundedRect(ctx, x, y, w, h, Math.min(14 * sx, h * 0.2));
        ctx.fill();
      } else if (shape.shapeType === 'triangle') {
        ctx.beginPath();
        ctx.moveTo(x + w / 2, y);
        ctx.lineTo(x + w, y + h);
        ctx.lineTo(x, y + h);
        ctx.closePath();
        ctx.fill();
      } else if (shape.shapeType === 'diamond') {
        ctx.beginPath();
        ctx.moveTo(x + w / 2, y);
        ctx.lineTo(x + w, y + h / 2);
        ctx.lineTo(x + w / 2, y + h);
        ctx.lineTo(x, y + h / 2);
        ctx.closePath();
        ctx.fill();
      } else {
        ctx.fillRect(x, y, w, h);
      }
    }
    if (shape.stroke && (shape.strokeWidth ?? 0) > 0) {
      ctx.strokeStyle = shape.stroke;
      ctx.lineWidth = Math.max(1, (shape.strokeWidth ?? 1) * sx);
      if (shape.shapeType === 'ellipse') {
        ctx.beginPath();
        ctx.ellipse(x + w / 2, y + h / 2, w / 2, h / 2, 0, 0, Math.PI * 2);
        ctx.stroke();
      } else {
        ctx.strokeRect(x, y, w, h);
      }
    }

    // Text
    if (shape.text) {
      const fontPx = Math.max(10, Math.round(((shape.fontSizePt ?? 16) * 96) / 72 * sy));
      const fontFamily = shape.fontFamily || doc.theme?.fontFamily || 'Calibri, Arial, sans-serif';
      ctx.font = `${shape.italic ? 'italic ' : ''}${shape.bold ? 'bold ' : ''}${fontPx}px ${fontFamily}`;
      ctx.fillStyle = shape.color ?? (shape.fill ? '#FFFFFF' : '#1E293B');
      ctx.textBaseline = 'top';
      const pad = 8 * sx;
      const align = shape.align ?? 'left';
      ctx.textAlign = align === 'center' ? 'center' : align === 'right' ? 'right' : 'left';
      const lines = wrapCanvasText(ctx, shape.text, Math.max(20, w - pad * 2));
      const lineH = fontPx * 1.28;
      lines.forEach((line, lineIdx) => {
        const ty = y + pad + lineIdx * lineH;
        const tx = align === 'center' ? x + w / 2 : align === 'right' ? x + w - pad : x + pad;
        ctx.fillText(line, tx, ty);
        textLines.push({
          text: line,
          x: (align === 'center' ? x + pad : tx) * ptScale,
          y: (canvas.height - ty - fontPx) * ptScale,
          size: fontPx * ptScale,
          width: Math.max(8, (w - pad * 2) * ptScale),
        });
      });
    }
    ctx.restore();
  };

  for (const shape of slide.shapes) {
    await drawShape(shape);
  }

  // Ink strokes
  for (const stroke of slide.inkStrokes ?? []) {
    if (stroke.points.length < 2) continue;
    ctx.save();
    ctx.strokeStyle = stroke.color;
    ctx.lineWidth = Math.max(1, stroke.width * sx);
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    if (stroke.tool === 'highlighter') ctx.globalAlpha = 0.4;
    ctx.beginPath();
    ctx.moveTo(stroke.points[0].x * sx, stroke.points[0].y * sy);
    for (let i = 1; i < stroke.points.length; i++) {
      ctx.lineTo(stroke.points[i].x * sx, stroke.points[i].y * sy);
    }
    ctx.stroke();
    ctx.restore();
  }

  // Header / Footer / Slide Number
  const hf = slide.headerFooter ?? doc.headerFooter;
  if (hf && !(hf.hideOnTitle && slide.index === 1)) {
    ctx.save();
    ctx.fillStyle = '#64748B';
    ctx.font = `${Math.round(12 * sy)}px Calibri, Arial, sans-serif`;
    ctx.textBaseline = 'bottom';
    const fy = canvas.height - 14 * sy;
    if (hf.showDate && hf.dateText) {
      ctx.textAlign = 'left';
      ctx.fillText(hf.dateText, 36 * sx, fy);
    }
    if (hf.showFooter && hf.footerText) {
      ctx.textAlign = 'center';
      ctx.fillText(hf.footerText, canvas.width / 2, fy);
    }
    if (hf.showSlideNumber) {
      ctx.textAlign = 'right';
      ctx.fillText(String(slide.index), canvas.width - 36 * sx, fy);
    }
    ctx.restore();
  }

  return textLines;
}

function canvasToJpegBytes(canvas: HTMLCanvasElement, quality = 0.92): Promise<Uint8Array> {
  return new Promise<Uint8Array>((resolve, reject) => {
    canvas.toBlob(
      async (blob) => {
        if (!blob) { reject(new Error('PPT_JPEG_EXPORT_FAILED')); return; }
        resolve(new Uint8Array(await blob.arrayBuffer()));
      },
      'image/jpeg',
      quality,
    );
  });
}

export async function exportPptSlideJpeg(
  slide: PptSlide,
  doc: PptDocument,
  width = 1280,
  height = 720,
): Promise<Uint8Array> {
  const safeW = Math.max(1280, Math.round(width));
  const safeH = Math.max(720, Math.round(height));
  const canvas = document.createElement('canvas');
  await renderPptSlideToCanvas(slide, doc, canvas, safeW, safeH);
  return canvasToJpegBytes(canvas, 0.92);
}

export async function exportPptToPdf(doc: PptDocument): Promise<Uint8Array> {
  const width = Math.max(1280, doc.width || 1280);
  const height = Math.round(width * ((doc.height || 720) / (doc.width || 1280)));
  const pageWidthPt = (width * 72) / 96;
  const pageHeightPt = (height * 72) / 96;
  const pages: PdfRasterPage[] = [];
  const canvas = document.createElement('canvas');
  for (const slide of doc.slides) {
    const textLines = await renderPptSlideToCanvas(slide, doc, canvas, width, height);
    const jpeg = await canvasToJpegBytes(canvas, 0.9);
    pages.push({ jpeg, width, height, pageWidth: pageWidthPt, pageHeight: pageHeightPt, textLines });
  }
  return imagesToPdf(pages);
}
