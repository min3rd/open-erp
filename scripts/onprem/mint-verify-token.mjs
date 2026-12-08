#!/usr/bin/env node
/**
 * Development verification helper (never ship): signs a Core access token or a
 * plugin runtime token with the repository dev key so gate/permission tests can
 * run against the real filters. No secrets are printed beyond the caller-visible
 * token; do not use in production.
 *
 * Usage:
 *   node scripts/onprem/mint-verify-token.mjs access --tenant=<uuid> [--user=<uuid>]
 *   node scripts/onprem/mint-verify-token.mjs plugin --tenant=<uuid> --plugin=catalog \
 *        [--user=<uuid>] [--permissions=a,b] [--roles=TENANT_ADMIN]
 */
import { createSign, randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';

const args = process.argv.slice(2);
const kind = args[0];
const options = Object.fromEntries(args.slice(1).map((arg) => {
  const [key, value] = arg.replace(/^--/, '').split('=');
  return [key, value ?? ''];
}));
const tenantId = options.tenant;
const userId = options.user || '4c69522b-826a-4c14-8aa0-fd33a4992116';
if (!kind || !tenantId) {
  console.error('usage: mint-verify-token.mjs <access|plugin> --tenant=<uuid> ...');
  process.exit(2);
}
const privateKey = readFileSync(
  new URL('../../src/backend/src/main/resources/privateKey.pem', import.meta.url), 'utf8');
const now = Math.floor(Date.now() / 1000);
const header = { alg: 'RS256', typ: 'JWT' };
const base = {
  iss: 'https://openerp.9ms.io.vn/auth',
  sub: userId,
  iat: now,
  exp: now + 900,
  jti: randomUUID(),
  tenant_id: tenantId,
};
let payload;
if (kind === 'service') {
  payload = {
    ...base,
    type: 'PLUGIN_SERVICE',
    plugin_key: options.plugin || 'catalog',
    scope: options.scope || 'TENANT',
    aud: 'plugin-data',
  };
} else if (kind === 'plugin') {
  payload = {
    ...base,
    type: 'PLUGIN_RUNTIME',
    plugin_key: options.plugin || 'catalog',
    permissions: (options.permissions || '').split(',').filter(Boolean),
    roles: (options.roles || '').split(',').filter(Boolean),
  };
} else {
  payload = {
    ...base,
    role: options.role || 'TENANT_ADMIN',
    session_id: randomUUID(),
  };
}
const encode = (value) => Buffer.from(JSON.stringify(value)).toString('base64url');
const signingInput = `${encode(header)}.${encode(payload)}`;
const signer = createSign('RSA-SHA256');
signer.update(signingInput);
signer.end();
process.stdout.write(`${signingInput}.${signer.sign(privateKey).toString('base64url')}`);
