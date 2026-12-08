#!/usr/bin/env node
// Spike-only helper: signs an RS256 access token with the repository's DEV key
// so the composed app can be exercised over its real Core security filters.
// It never prints or stores anything; the token is written to stdout for the
// caller to put in an environment variable. Do not use in production.
import { createSign } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { randomUUID } from 'node:crypto';

const tenantId = process.argv[2];
const userId = process.argv[3] || '22222222-2222-2222-2222-222222222222';
const role = process.argv[4] || 'TENANT_ADMIN';
if (!tenantId) {
  console.error('usage: mint-token.mjs <tenant-id> [user-id] [role]');
  process.exit(2);
}

const privateKey = readFileSync(
  new URL('../../../src/backend/src/main/resources/privateKey.pem', import.meta.url), 'utf8');
const now = Math.floor(Date.now() / 1000);
const header = { alg: 'RS256', typ: 'JWT' };
const payload = {
  iss: 'https://openerp.9ms.io.vn',
  sub: userId,
  iat: now,
  exp: now + 3600,
  jti: randomUUID(),
  session_id: randomUUID(),
  tenant_id: tenantId,
  role,
};
const encode = (value) => Buffer.from(JSON.stringify(value)).toString('base64url');
const signingInput = `${encode(header)}.${encode(payload)}`;
const signer = createSign('RSA-SHA256');
signer.update(signingInput);
signer.end();
process.stdout.write(`${signingInput}.${signer.sign(privateKey).toString('base64url')}`);
