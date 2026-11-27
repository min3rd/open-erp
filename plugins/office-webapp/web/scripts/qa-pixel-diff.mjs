#!/usr/bin/env node
/**
 * Pixel diff for Word-vs-app parity captures.
 *
 * Usage:
 *   node scripts/qa-pixel-diff.mjs <a.png> <b.png> [--a-crop x,y,w,h] [--b-crop x,y,w,h]
 *
 * Decodes 8-bit RGB/RGBA non-interlaced PNGs (the format browse/Playwright
 * emits) and reports mean absolute channel difference plus the share of pixels
 * whose worst channel differs by more than 16/255.
 */
import fs from 'node:fs';
import zlib from 'node:zlib';

function decodePng(path) {
  const buf = fs.readFileSync(path);
  if (buf.readUInt32BE(0) !== 0x89504e47) throw new Error(`${path}: not a PNG`);
  let pos = 8;
  let width = 0;
  let height = 0;
  let bitDepth = 0;
  let colorType = 0;
  let interlace = 0;
  const idat = [];
  while (pos < buf.length) {
    const length = buf.readUInt32BE(pos);
    const type = buf.toString('ascii', pos + 4, pos + 8);
    const data = buf.subarray(pos + 8, pos + 8 + length);
    if (type === 'IHDR') {
      width = data.readUInt32BE(0);
      height = data.readUInt32BE(4);
      bitDepth = data[8];
      colorType = data[9];
      interlace = data[12];
    } else if (type === 'IDAT') {
      idat.push(data);
    } else if (type === 'IEND') {
      break;
    }
    pos += 12 + length;
  }
  if (bitDepth !== 8 || interlace !== 0 || (colorType !== 2 && colorType !== 6)) {
    throw new Error(`${path}: unsupported PNG (depth ${bitDepth}, color ${colorType}, interlace ${interlace})`);
  }
  const channels = colorType === 6 ? 4 : 3;
  const raw = zlib.inflateSync(Buffer.concat(idat));
  const stride = width * channels;
  const pixels = Buffer.alloc(stride * height);
  let source = 0;
  for (let y = 0; y < height; y++) {
    const filter = raw[source++];
    const row = raw.subarray(source, source + stride);
    source += stride;
    const out = pixels.subarray(y * stride, (y + 1) * stride);
    const prev = y > 0 ? pixels.subarray((y - 1) * stride, y * stride) : null;
    for (let x = 0; x < stride; x++) {
      const left = x >= channels ? out[x - channels] : 0;
      const up = prev ? prev[x] : 0;
      const upLeft = prev && x >= channels ? prev[x - channels] : 0;
      let value = row[x];
      if (filter === 1) value += left;
      else if (filter === 2) value += up;
      else if (filter === 3) value += Math.floor((left + up) / 2);
      else if (filter === 4) {
        const p = left + up - upLeft;
        const pa = Math.abs(p - left);
        const pb = Math.abs(p - up);
        const pc = Math.abs(p - upLeft);
        value += pa <= pb && pa <= pc ? left : pb <= pc ? up : upLeft;
      }
      out[x] = value & 0xff;
    }
  }
  return { width, height, channels, pixels };
}

function crop(image, crop) {
  if (!crop) return image;
  const [x0, y0, w, h] = crop;
  const width = Math.min(w, image.width - x0);
  const height = Math.min(h, image.height - y0);
  const stride = width * image.channels;
  const pixels = Buffer.alloc(stride * height);
  for (let y = 0; y < height; y++) {
    image.pixels.copy(pixels, y * stride, ((y0 + y) * image.width + x0) * image.channels,
      ((y0 + y) * image.width + x0 + width) * image.channels);
  }
  return { width, height, channels: image.channels, pixels };
}

const args = process.argv.slice(2);
const positional = args.filter((value, index) => !value.startsWith('--') && !(args[index - 1] || '').startsWith('--'));
const opts = (name) => {
  const index = args.indexOf(name);
  if (index < 0) return null;
  const [x, y, w, h] = (args[index + 1] || '').split(',').map(Number);
  return [x, y, w, h];
};
const [aPath, bPath] = positional;
if (!aPath || !bPath) {
  console.error('usage: node scripts/qa-pixel-diff.mjs <a.png> <b.png> [--a-crop x,y,w,h] [--b-crop x,y,w,h]');
  process.exit(2);
}

const a = crop(decodePng(aPath), opts('--a-crop'));
const b = crop(decodePng(bPath), opts('--b-crop'));
const width = Math.min(a.width, b.width);
const height = Math.min(a.height, b.height);
if (!width || !height) throw new Error('empty crop');
const channelCount = Math.min(a.channels, b.channels);
let sum = 0;
let worst = 0;
let over = 0;
let compared = 0;
for (let y = 0; y < height; y++) {
  for (let x = 0; x < width; x++) {
    const ia = (y * a.width + x) * a.channels;
    const ib = (y * b.width + x) * b.channels;
    let pixelMax = 0;
    for (let c = 0; c < channelCount; c++) {
      const diff = Math.abs(a.pixels[ia + c] - b.pixels[ib + c]);
      sum += diff;
      if (diff > pixelMax) pixelMax = diff;
      compared++;
    }
    if (pixelMax > worst) worst = pixelMax;
    if (pixelMax > 16) over++;
  }
}
const pixels = width * height;
console.log(JSON.stringify({
  a: { path: aPath, size: [a.width, a.height] },
  b: { path: bPath, size: [b.width, b.height] },
  compared: [width, height],
  meanAbsDiff: Number((sum / compared).toFixed(2)),
  worstChannelDiff: worst,
  pixelsOver16: Number(((over / pixels) * 100).toFixed(1)),
}, null, 2));
