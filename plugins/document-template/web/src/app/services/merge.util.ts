/** Client-side merge expressions used by the live designer preview. */

export function resolvePath(context: unknown, path: string): unknown {
  if (!path) return undefined;
  const segments = path.replace(/^this\./, '').split('.');
  let current: unknown = context;
  for (const segment of segments) {
    if (current == null) return undefined;
    if (Array.isArray(current)) {
      const index = Number(segment);
      current = Number.isFinite(index) ? current[index] : undefined;
    } else if (typeof current === 'object') {
      current = (current as Record<string, unknown>)[segment];
    } else {
      return undefined;
    }
  }
  return current;
}

export function resolveForItem(root: unknown, item: unknown, path: string): unknown {
  if (path.startsWith('this.')) {
    return resolvePath(item, path.slice(5));
  }
  const fromRoot = resolvePath(root, path);
  if (fromRoot !== undefined && fromRoot !== null) return fromRoot;
  return item == null ? fromRoot : resolvePath(item, path);
}

export function renderTemplate(template: string | null | undefined, context: unknown, page = 1, pages = 1): string {
  if (!template) return '';
  return renderSection(template, context, null, 0, page, pages);
}

function renderSection(template: string, root: unknown, item: unknown, index: number, page: number, pages: number): string {
  let output = '';
  let cursor = 0;
  while (cursor < template.length) {
    const each = template.indexOf('{{#each ', cursor);
    const condition = template.indexOf('{{#if ', cursor);
    let start = -1;
    let eachBlock = false;
    if (each >= 0 && (condition < 0 || each < condition)) {
      start = each;
      eachBlock = true;
    } else if (condition >= 0) {
      start = condition;
      eachBlock = false;
    }
    if (start < 0) {
      output += renderPlain(template.slice(cursor), root, item, index, page, pages);
      break;
    }
    output += renderPlain(template.slice(cursor, start), root, item, index, page, pages);
    const openEnd = template.indexOf('}}', start);
    if (openEnd < 0) {
      output += template.slice(start);
      break;
    }
    const blockTag = template.slice(start + 2, openEnd).trim();
    const endTag = eachBlock ? '{{/each}}' : '{{/if}}';
    const close = findMatching(template, openEnd + 2, eachBlock ? '{{#each ' : '{{#if ', endTag);
    if (close < 0) {
      output += template.slice(start);
      break;
    }
    const body = template.slice(openEnd + 2, close);
    const expression = blockTag.slice(blockTag.indexOf(' ') + 1).trim();
    if (eachBlock) {
      const collection = resolveForItem(root, item, expression);
      if (Array.isArray(collection)) {
        collection.forEach((entry, row) => {
          output += renderSection(body, root, entry, row, page, pages);
        });
      }
    } else if (truthy(resolveForItem(root, item, expression))) {
      output += renderSection(body, root, item, index, page, pages);
    }
    cursor = close + endTag.length;
  }
  return output;
}

function findMatching(template: string, from: number, openTag: string, closeTag: string): number {
  let depth = 1;
  let cursor = from;
  while (cursor < template.length) {
    const open = template.indexOf(openTag, cursor);
    const close = template.indexOf(closeTag, cursor);
    if (close < 0) return -1;
    if (open >= 0 && open < close) {
      depth++;
      cursor = open + openTag.length;
    } else {
      depth--;
      if (depth === 0) return close;
      cursor = close + closeTag.length;
    }
  }
  return -1;
}

function renderPlain(text: string, root: unknown, item: unknown, index: number, page: number, pages: number): string {
  let output = '';
  let cursor = 0;
  while (cursor < text.length) {
    const start = text.indexOf('{{', cursor);
    if (start < 0) {
      output += text.slice(cursor);
      break;
    }
    const end = text.indexOf('}}', start);
    if (end < 0) {
      output += text.slice(cursor);
      break;
    }
    output += text.slice(cursor, start);
    const tag = text.slice(start + 2, end).trim();
    if (tag.startsWith('#') || tag.startsWith('/')) {
      cursor = end + 2;
      continue;
    }
    output += renderTag(tag, root, item, index, page, pages);
    cursor = end + 2;
  }
  return output;
}

function renderTag(tag: string, root: unknown, item: unknown, index: number, page: number, pages: number): string {
  if (tag === 'page') return String(page);
  if (tag === 'pages') return String(pages);
  if (tag === '@index') return String(index + 1);
  const [rawPath, rawFormatter] = tag.split('|', 2).map((part) => part.trim());
  let value: unknown;
  if (rawPath.startsWith('sum ')) {
    const collection = resolveForItem(root, item, rawPath.slice(4).trim());
    value = Array.isArray(collection)
      ? collection.reduce((total, entry) => total + Number(entry ?? 0), 0)
      : 0;
  } else if (rawPath.startsWith('count ')) {
    const collection = resolveForItem(root, item, rawPath.slice(6).trim());
    value = Array.isArray(collection) ? collection.length : 0;
  } else {
    value = resolveForItem(root, item, rawPath);
  }
  return rawFormatter ? formatValue(value, rawFormatter) : scalar(value);
}

export function scalar(value: unknown): string {
  if (value === null || value === undefined) return '';
  if (Array.isArray(value)) return value.map((entry) => scalar(entry)).join(', ');
  if (typeof value === 'object') return JSON.stringify(value);
  return String(value);
}

export function formatValue(value: unknown, formatter: string): string {
  if (value === null || value === undefined) return '';
  const name = formatter.toLowerCase();
  switch (name) {
    case 'num2words_vi':
      return num2wordsVi(value);
    case 'num2words_en':
      return String(value);
    case 'formatcurrency':
    case 'currency':
      return new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 }).format(Number(value) || 0);
    case 'formatdate':
    case 'date':
      return formatDate(value);
    case 'formatdatetime':
    case 'datetime':
      return formatDateTime(value);
    case 'formatbytes':
    case 'bytes':
      return formatBytes(value);
    case 'formatnumber':
    case 'number':
      return new Intl.NumberFormat('vi-VN').format(Number(value) || 0);
    case 'uppercase':
    case 'upper':
      return String(value).toUpperCase();
    case 'lowercase':
    case 'lower':
      return String(value).toLowerCase();
    default:
      return scalar(value);
  }
}

export function formatDate(value: unknown): string {
  if (!value) return '';
  const date = new Date(String(value));
  if (Number.isNaN(date.getTime())) return String(value);
  return `${String(date.getDate()).padStart(2, '0')}/${String(date.getMonth() + 1).padStart(2, '0')}/${date.getFullYear()}`;
}

export function formatDateTime(value: unknown): string {
  if (!value) return '';
  const date = new Date(String(value));
  if (Number.isNaN(date.getTime())) return String(value);
  return `${formatDate(value)} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
}

export function formatBytes(value: unknown): string {
  const amount = Number(value) || 0;
  if (amount < 1024) return `${Math.round(amount)} B`;
  if (amount < 1024 * 1024) return `${(amount / 1024).toFixed(1)} KB`;
  return `${(amount / (1024 * 1024)).toFixed(1)} MB`;
}

const VI_ONES = ['không', 'một', 'hai', 'ba', 'bốn', 'năm', 'sáu', 'bảy', 'tám', 'chín'];

export function num2wordsVi(value: unknown): string {
  const number = Math.round(Number(value) || 0);
  if (number === 0) return 'Không';
  const text = readVi(number);
  return text.charAt(0).toUpperCase() + text.slice(1);
}

function readVi(number: number): string {
  if (number < 0) return `âm ${readVi(-number)}`;
  if (number === 0) return 'không';
  const units = ['', ' nghìn', ' triệu', ' tỷ', ' nghìn tỷ', ' triệu tỷ', ' tỷ tỷ'];
  const chunks: number[] = [];
  let value = number;
  while (value > 0) {
    chunks.push(value % 1000);
    value = Math.floor(value / 1000);
  }
  const parts: string[] = [];
  let higherNonZero = false;
  for (let i = chunks.length - 1; i >= 0; i--) {
    const chunk = chunks[i];
    if (chunk === 0) continue;
    parts.push(readViGroup(chunk, higherNonZero) + units[Math.min(i, units.length - 1)]);
    higherNonZero = true;
  }
  return parts.join(' ').replace(/\s+/g, ' ').trim();
}

function readViGroup(number: number, hasHigher: boolean): string {
  const hundreds = Math.floor(number / 100);
  const tens = Math.floor((number % 100) / 10);
  const ones = number % 10;
  const parts: string[] = [];
  if (hundreds > 0 || hasHigher) parts.push(`${VI_ONES[hundreds]} trăm`);
  if (tens > 1) {
    parts.push(`${VI_ONES[tens]} mươi`);
    if (ones === 1) parts.push('mốt');
    else if (ones === 5) parts.push('lăm');
    else if (ones > 0) parts.push(VI_ONES[ones]);
  } else if (tens === 1) {
    parts.push('mười');
    if (ones === 5) parts.push('lăm');
    else if (ones > 0) parts.push(VI_ONES[ones]);
  } else if (ones > 0) {
    if (parts.length) parts.push('linh');
    parts.push(VI_ONES[ones]);
  }
  return parts.join(' ').trim();
}

function truthy(value: unknown): boolean {
  if (value === null || value === undefined) return false;
  if (Array.isArray(value)) return value.length > 0;
  if (typeof value === 'string') return value.trim().length > 0;
  return Boolean(value);
}
