#!/usr/bin/env node
/**
 * Sprint 20 / FEAT-65 (TASK-585, AC-S20-11): offline image bundle.
 *
 * Commands:
 *   node scripts/onprem/bundle-images.mjs --out=<dir>
 *       docker save every required image, write manifest.json + SHA256SUMS.
 *   node scripts/onprem/bundle-images.mjs --verify=<dir>
 *       verify SHA256SUMS before any docker load (fail closed).
 *   node scripts/onprem/bundle-images.mjs --load=<dir>
 *       verify then docker load every image.
 *
 * Required images: backend, web, proxy, postgres, redis. No plugin image.
 */
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';

const args = process.argv.slice(2);
const value = (name, fallback) => {
  const found = args.find((arg) => arg.startsWith(`--${name}=`));
  return found ? found.slice(name.length + 3) : fallback;
};
const outDir = resolve(value('out', join('dist', 'onprem-bundle')));
const verifyDir = value('verify', '');
const loadDir = value('load', '');
const version = value('version', '1.0.0');

const IMAGES = [
  { role: 'backend', ref: process.env.OPENERP_BACKEND_IMAGE || 'openerp-backend-onprem:1.0.0' },
  { role: 'web', ref: process.env.OPENERP_WEB_IMAGE || 'openerp-web-onprem:1.0.0' },
  { role: 'proxy', ref: process.env.OPENERP_PROXY_IMAGE || 'nginx:1.27-alpine' },
  { role: 'postgres', ref: process.env.OPENERP_POSTGRES_IMAGE || 'postgres:16-alpine' },
  { role: 'redis', ref: process.env.OPENERP_REDIS_IMAGE || 'redis:7.2-alpine' },
];

function sha256(file) {
  return createHash('sha256').update(readFileSync(file)).digest('hex');
}

function imageExists(ref) {
  return spawnSync('docker', ['image', 'inspect', ref], { stdio: 'ignore' }).status === 0;
}

function saveImages() {
  mkdirSync(outDir, { recursive: true });
  const images = [];
  for (const image of IMAGES) {
    if (!imageExists(image.ref)) {
      console.error(`bundle: MISSING_IMAGE ${image.role} ${image.ref}`);
      process.exit(20);
    }
    const file = join(outDir, `image-${image.role}.tar`);
    const saved = spawnSync('docker', ['save', '-o', file, image.ref], { encoding: 'utf8' });
    if (saved.status !== 0) {
      console.error(`bundle: SAVE_FAILED ${image.ref}: ${saved.stderr || saved.stdout}`);
      process.exit(20);
    }
    images.push({ role: image.role, ref: image.ref, file, sha256: sha256(file) });
    console.log(`saved ${image.role} -> ${file}`);
  }
  const manifest = {
    bundle_version: version,
    created_at: new Date().toISOString(),
    image_count: images.length,
    images: images.map((image) => ({
      role: image.role, ref: image.ref, file: `image-${image.role}.tar`, sha256: image.sha256,
    })),
  };
  writeFileSync(join(outDir, 'manifest.json'), `${JSON.stringify(manifest, null, 2)}\n`);
  writeFileSync(join(outDir, 'SHA256SUMS'),
    images.map((image) => `${image.sha256}  image-${image.role}.tar`).join('\n') + '\n');
  writeFileSync(join(outDir, 'VERSION'), `${version}\n`);
  console.log(`bundle: OK images=${images.length} dir=${outDir}`);
}

function readManifest(dir) {
  const manifestPath = join(dir, 'manifest.json');
  if (!existsSync(manifestPath)) {
    console.error(`bundle: MANIFEST_MISSING ${manifestPath}`);
    process.exit(20);
  }
  return JSON.parse(readFileSync(manifestPath, 'utf8'));
}

function verifyAndLoad(dir, load) {
  const manifest = readManifest(dir);
  for (const image of manifest.images) {
    const file = join(dir, image.file);
    if (!existsSync(file)) {
      console.error(`bundle: MISSING_FILE ${image.file}`);
      process.exit(20);
    }
    const actual = sha256(file);
    if (actual !== image.sha256) {
      console.error(`bundle: CHECKSUM_MISMATCH ${image.file}`);
      process.exit(20);
    }
    if (load) {
      const loaded = spawnSync('docker', ['load', '-i', file], { encoding: 'utf8' });
      if (loaded.status !== 0) {
        console.error(`bundle: LOAD_FAILED ${image.file}: ${loaded.stderr || loaded.stdout}`);
        process.exit(20);
      }
      console.log(`loaded ${image.role}`);
    }
  }
  console.log(`bundle: VERIFY_OK images=${manifest.images.length}${load ? ' loaded' : ''}`);
}

if (verifyDir) {
  verifyAndLoad(resolve(verifyDir), false);
} else if (loadDir) {
  verifyAndLoad(resolve(loadDir), true);
} else {
  saveImages();
}
