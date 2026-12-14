import { createHash } from 'node:crypto';
import { createReadStream, readFileSync } from 'node:fs';

export function sha256Text(text) {
  return createHash('sha256').update(text, 'utf8').digest('hex');
}

export function sha256File(filePath) {
  return new Promise((resolve, reject) => {
    const hash = createHash('sha256');
    const stream = createReadStream(filePath);
    stream.on('data', (chunk) => hash.update(chunk));
    stream.on('error', reject);
    stream.on('end', () => resolve(hash.digest('hex')));
  });
}

/**
 * Normalizes migration SQL text for deterministic cross-platform hashing,
 * matching PluginMigrationExecutor.checksum(byte[]) in the Quarkus backend:
 * decodes UTF-8, strips a leading UTF-8 BOM (U+FEFF), and normalizes CRLF/CR to LF.
 */
export function normalizeMigrationText(input) {
  let text = Buffer.isBuffer(input) || input instanceof Uint8Array
    ? Buffer.from(input).toString('utf8')
    : String(input);
  if (text.startsWith('\uFEFF')) {
    text = text.slice(1);
  }
  return text.replaceAll('\r\n', '\n').replaceAll('\r', '\n');
}

/**
 * Computes normalized SHA-256 checksum with `sha256:` prefix and 64 lowercase hex chars.
 */
export function normalizedMigrationChecksum(input) {
  const normalized = normalizeMigrationText(input);
  return `sha256:${createHash('sha256').update(normalized, 'utf8').digest('hex')}`;
}

export function normalizedMigrationChecksumFile(filePath) {
  return normalizedMigrationChecksum(readFileSync(filePath));
}
