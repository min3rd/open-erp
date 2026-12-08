#!/usr/bin/env node
// TASK-577: build the SaaS plugin-container images that back the on-premise
// SAAS regression. This is the shared pipeline reused by all six plugins that
// gained a deploy/Dockerfile in Sprint 20.
import { spawnSync } from 'node:child_process';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';

const ROOT = process.cwd();
const PLUGINS = [
  { module: 'organization', key: 'org-structure', project: 'organization-plugin' },
  { module: 'employee', key: 'employee', project: 'employee-plugin' },
  { module: 'form', key: 'form', project: 'form-plugin' },
  { module: 'workflow', key: 'workflow', project: 'workflow-plugin' },
  { module: 'attendance', key: 'attendance', project: 'attendance-plugin' },
  { module: 'office-webapp', key: 'office-webapp', project: 'office-webapp-plugin' },
];

const args = process.argv.slice(2);
const onlyArg = args.find((arg) => arg.startsWith('--only='));
const only = onlyArg ? new Set(onlyArg.slice('--only='.length).split(',')) : null;
const noCache = args.includes('--no-cache');
const manifestArg = args.find((arg) => arg.startsWith('--manifest='));
const manifestPath = manifestArg
  ? manifestArg.slice('--manifest='.length)
  : join(ROOT, 'logs', 'sprint20-spike', 'plugin-images', 'manifest.json');

const selected = only ? PLUGINS.filter((item) => only.has(item.key) || only.has(item.module)) : PLUGINS;
if (selected.length === 0) {
  console.error(`No plugin matched --only=${onlyArg}`);
  process.exit(2);
}

function pluginVersion(module) {
  const manifest = JSON.parse(readFileSync(join(ROOT, 'plugins', module, 'plugin.json'), 'utf8'));
  return manifest.version;
}

function docker(argsToRun, capture = false) {
  return spawnSync('docker', argsToRun, {
    cwd: ROOT,
    encoding: 'utf8',
    stdio: capture ? 'pipe' : 'inherit',
  });
}

const results = [];
for (const item of selected) {
  const version = pluginVersion(item.module);
  const image = `open-erp/plugin-${item.key}:${version}`;
  const file = join(ROOT, 'plugins', item.module, 'deploy', 'Dockerfile');
  const started = Date.now();
  const buildArgs = ['build', '-f', file, '-t', image];
  if (noCache) buildArgs.push('--no-cache');
  buildArgs.push(ROOT);
  console.log(`\n==> building ${image}`);
  const build = docker(buildArgs);
  const durationMs = Date.now() - started;
  if (build.status !== 0) {
    results.push({ module: item.module, key: item.key, image, status: 'FAILED', durationMs });
    console.error(`FAILED ${image} (exit ${build.status})`);
    continue;
  }
  const inspect = docker(['inspect', '--format', '{{.Id}}', image], true);
  const imageId = inspect.status === 0 ? inspect.stdout.trim() : '';
  results.push({ module: item.module, key: item.key, image, image_id: imageId, status: 'BUILT', durationMs });
  console.log(`BUILT ${image} ${imageId}`);
}

mkdirSync(dirname(manifestPath), { recursive: true });
const manifest = {
  generated_at: new Date().toISOString(),
  host: process.platform,
  images: results,
  built: results.filter((item) => item.status === 'BUILT').length,
  failed: results.filter((item) => item.status === 'FAILED').length,
};
writeFileSync(manifestPath, `${JSON.stringify(manifest, null, 2)}\n`, 'utf8');
console.log(`\nmanifest: ${manifestPath}`);
console.log(`built=${manifest.built} failed=${manifest.failed}`);
process.exit(manifest.failed === 0 ? 0 : 1);
