#!/usr/bin/env node
/**
 * TASK-648: mint a Core user access token for the business-path scale harness.
 * Zero-dependency RS256 signer; reads the repo dev-only private key passed as
 * argv[0] (never printed). Mirrors JwtTokenService.issueAccessToken claim shape:
 * no `type` claim (else AccessTokenVerifier rejects it), issuer from config,
 * sub/tenant_id drive the request-scoped tenant security context.
 *
 *   node s21r_mint_jwt.mjs <privateKeyPem> <tenantId> <userId> <email>
 */
import crypto from 'node:crypto';
import fs from 'node:fs';

const ISSUER = process.env.JWT_ISSUER || 'https://openerp.9ms.io.vn/auth';

function b64url(input) {
  const buf = Buffer.isBuffer(input) ? input : Buffer.from(String(input), 'utf8');
  return buf.toString('base64').replace(/=/g, '').replace(/\+/g, '-').replace(/\//g, '_');
}

const [pem, tenantId, userId, email] = process.argv.slice(2);
if (!pem || !tenantId || !userId || !email) {
  process.stderr.write('usage: s21r_mint_jwt.mjs <privateKeyPem> <tenantId> <userId> <email>\n');
  process.exit(2);
}
const key = fs.readFileSync(pem, 'utf8');
const header = { alg: 'RS256', typ: 'JWT' };
const now = Math.floor(Date.now() / 1000);
const payload = {
  iss: ISSUER,
  iat: now,
  exp: now + 3600,
  jti: crypto.randomUUID(),
  sub: userId,
  upn: email,
  email,
  tenant_id: tenantId,
  role: 'TENANT_OWNER',
  session_id: 's21-073-scale-session',
  permissions: ['core:sample-record:read', 'core:sample-record:create'],
};
const signingInput = `${b64url(JSON.stringify(header))}.${b64url(JSON.stringify(payload))}`;
const signer = crypto.createSign('RSA-SHA256');
signer.update(signingInput);
signer.end();
const signature = signer.sign(key);
process.stdout.write(`${signingInput}.${b64url(signature)}`);
