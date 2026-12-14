#!/usr/bin/env node
/**
 * Zero-dependency helper for Sprint 21 real-container E2E harnesses
 * (TASK-629: Q13 backup/restore/health + T21-11/T21-08 3-container E2E).
 *
 * Subcommands:
 *   jwt-service <privateKeyPem> <tenantId> <pluginKey> [aud]
 *   jwt-runtime <privateKeyPem> <tenantId> <pluginKey> <userId> [permissionsCsv]
 *   jwt-platform <privateKeyPem> <userId> <email> <platformRole>
 *   sha256 <filePath>
 *   s3-ensure-bucket <endpoint> <bucket>
 *   s3-put <endpoint> <bucket> <key> <filePath>
 *   s3-get <endpoint> <bucket> <key> <destPath>
 *   s3-delete <endpoint> <bucket> <key>
 *
 * MinIO credentials are read strictly from env vars S3_ACCESS_KEY / S3_SECRET_KEY
 * (never passed on CLI argv and never printed).
 */
import crypto from 'node:crypto';
import fs from 'node:fs';
import http from 'node:http';
import https from 'node:https';

const ISSUER = process.env.JWT_ISSUER || 'https://openerp.9ms.io.vn/auth';

function b64url(input) {
  const buf = Buffer.isBuffer(input) ? input : Buffer.from(String(input), 'utf8');
  return buf.toString('base64').replace(/=/g, '').replace(/\+/g, '-').replace(/\//g, '_');
}

function signJwt(privateKeyPath, payload) {
  const key = fs.readFileSync(privateKeyPath, 'utf8');
  const header = { alg: 'RS256', typ: 'JWT' };
  const now = Math.floor(Date.now() / 1000);
  const fullPayload = {
    iss: ISSUER,
    iat: now,
    exp: now + 900,
    jti: crypto.randomUUID(),
    ...payload,
  };
  const signingInput = `${b64url(JSON.stringify(header))}.${b64url(JSON.stringify(fullPayload))}`;
  const signer = crypto.createSign('RSA-SHA256');
  signer.update(signingInput);
  signer.end();
  const signature = signer.sign(key);
  return `${signingInput}.${b64url(signature)}`;
}

function sha256Hex(buf) {
  return crypto.createHash('sha256').update(buf).digest('hex');
}

function hmac(key, data) {
  return crypto.createHmac('sha256', key).update(data, 'utf8').digest();
}

function awsEncodeSegment(seg) {
  return encodeURIComponent(seg).replace(/[!'()*]/g, (c) => '%' + c.charCodeAt(0).toString(16).toUpperCase());
}

function buildCanonicalUri(bucket, key) {
  if (!key) return `/${awsEncodeSegment(bucket)}`;
  const normalized = key.replace(/^\/+/, '');
  const encodedKey = normalized.split('/').map(awsEncodeSegment).join('/');
  return `/${awsEncodeSegment(bucket)}/${encodedKey}`;
}

function s3Request(method, endpoint, bucket, key, bodyBuf = Buffer.alloc(0)) {
  const accessKey = process.env.S3_ACCESS_KEY;
  const secretKey = process.env.S3_SECRET_KEY;
  const region = process.env.S3_REGION || 'us-east-1';
  if (!accessKey || !secretKey) {
    throw new Error('S3_ACCESS_KEY and S3_SECRET_KEY env vars are required');
  }
  const base = new URL(endpoint.replace(/\/+$/, ''));
  const canonicalUri = buildCanonicalUri(bucket, key);
  const payloadHash = sha256Hex(bodyBuf);
  const now = new Date();
  const amzDate = now.toISOString().replace(/[:-]|\.\d{3}/g, '');
  const dateStamp = amzDate.slice(0, 8);
  const hostHeader = base.port ? `${base.hostname.toLowerCase()}:${base.port}` : base.hostname.toLowerCase();
  const canonicalHeaders = `host:${hostHeader}\nx-amz-content-sha256:${payloadHash}\nx-amz-date:${amzDate}\n`;
  const signedHeaders = 'host;x-amz-content-sha256;x-amz-date';
  const canonicalRequest = `${method}\n${canonicalUri}\n\n${canonicalHeaders}\n${signedHeaders}\n${payloadHash}`;
  const scope = `${dateStamp}/${region}/s3/aws4_request`;
  const stringToSign = `AWS4-HMAC-SHA256\n${amzDate}\n${scope}\n${sha256Hex(Buffer.from(canonicalRequest, 'utf8'))}`;
  const kDate = hmac(`AWS4${secretKey}`, dateStamp);
  const kRegion = hmac(kDate, region);
  const kService = hmac(kRegion, 's3');
  const kSigning = hmac(kService, 'aws4_request');
  const signature = hmac(kSigning, stringToSign).toString('hex');
  const authorization = `AWS4-HMAC-SHA256 Credential=${accessKey}/${scope}, SignedHeaders=${signedHeaders}, Signature=${signature}`;

  const headers = {
    Host: hostHeader,
    'x-amz-date': amzDate,
    'x-amz-content-sha256': payloadHash,
    Authorization: authorization,
  };
  if (method === 'PUT' && bodyBuf.length > 0) {
    headers['Content-Type'] = 'application/octet-stream';
    headers['Content-Length'] = bodyBuf.length;
  }

  return new Promise((resolve, reject) => {
    const client = base.protocol === 'https:' ? https : http;
    const req = client.request({
      protocol: base.protocol,
      hostname: base.hostname,
      port: base.port || (base.protocol === 'https:' ? 443 : 80),
      method,
      path: canonicalUri,
      headers,
    }, (res) => {
      const chunks = [];
      res.on('data', (c) => chunks.push(c));
      res.on('end', () => resolve({ status: res.statusCode || 0, body: Buffer.concat(chunks) }));
    });
    req.on('error', reject);
    if (bodyBuf.length > 0) req.write(bodyBuf);
    req.end();
  });
}

async function main() {
  const [cmd, ...args] = process.argv.slice(2);
  if (cmd === 'jwt-service') {
    const [pem, tenantId, pluginKey, aud = 'plugin-db'] = args;
    process.stdout.write(signJwt(pem, {
      sub: `plugin-service:${pluginKey}`,
      type: 'PLUGIN_SERVICE',
      aud,
      scope: 'TENANT',
      tenant_id: tenantId,
      plugin_key: pluginKey,
    }));
    return;
  }
  if (cmd === 'jwt-runtime') {
    const [pem, tenantId, pluginKey, userId, permsCsv = ''] = args;
    const permissions = permsCsv ? permsCsv.split(',').map((s) => s.trim()).filter(Boolean) : [];
    process.stdout.write(signJwt(pem, {
      sub: userId || '',
      type: 'PLUGIN_RUNTIME',
      tenant_id: tenantId,
      plugin_key: pluginKey,
      permissions,
      roles: ['ADMIN'],
    }));
    return;
  }
  if (cmd === 'jwt-platform') {
    const [pem, userId, email, role = 'SUPER_ADMIN', sessionId = ''] = args;
    const claims = {
      sub: userId,
      upn: email,
      email,
      scope: 'PLATFORM',
      platform_role: role,
      is_impersonation: false,
      must_change_password: false,
      groups: [role],
    };
    if (sessionId) {
      claims.session_id = sessionId;
    }
    process.stdout.write(signJwt(pem, claims));
    return;
  }
  if (cmd === 'sha256') {
    const [filePath] = args;
    process.stdout.write(sha256Hex(fs.readFileSync(filePath)));
    return;
  }
  if (cmd === 's3-ensure-bucket') {
    const [endpoint, bucket] = args;
    const head = await s3Request('HEAD', endpoint, bucket, '');
    if (head.status >= 200 && head.status < 300) return;
    const create = await s3Request('PUT', endpoint, bucket, '');
    if (create.status >= 200 && create.status < 300 || create.status === 409) return;
    throw new Error(`s3-ensure-bucket failed status=${create.status}`);
  }
  if (cmd === 's3-put') {
    const [endpoint, bucket, key, filePath] = args;
    const data = fs.readFileSync(filePath);
    const res = await s3Request('PUT', endpoint, bucket, key, data);
    if (res.status < 200 || res.status >= 300) {
      throw new Error(`s3-put failed status=${res.status}`);
    }
    process.stdout.write(sha256Hex(data));
    return;
  }
  if (cmd === 's3-get') {
    const [endpoint, bucket, key, destPath] = args;
    const res = await s3Request('GET', endpoint, bucket, key);
    if (res.status < 200 || res.status >= 300) {
      throw new Error(`s3-get failed status=${res.status}`);
    }
    fs.writeFileSync(destPath, res.body);
    process.stdout.write(sha256Hex(res.body));
    return;
  }
  if (cmd === 's3-delete') {
    const [endpoint, bucket, key] = args;
    const res = await s3Request('DELETE', endpoint, bucket, key);
    if (res.status !== 404 && (res.status < 200 || res.status >= 300)) {
      throw new Error(`s3-delete failed status=${res.status}`);
    }
    return;
  }
  throw new Error(`Unknown command: ${cmd}`);
}

main().catch((err) => {
  process.stderr.write(`${err.message}\n`);
  process.exit(1);
});
