import { existsSync, readFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { readManifest, validateManifest, validateMigrations } from '../lib/manifest.js';
import { sha256File } from '../lib/checksum.js';

/**
 * SOL-S21-001 section 8 rollout order. The mode API is only called after the
 * local checklist passes; DIRECT/SHADOW_READ additionally require a recorded
 * evidence file so a default/manual flip cannot silently bypass QA.
 */
export const ROLLOUT_ORDER = [
  'catalog',
  'org-structure',
  'in-app-notification',
  'employee',
  'workflow',
  'form',
  'attendance',
  'document-template',
  'office-webapp',
];

export const ROLLOUT_MODES = new Set(['GATEWAY', 'SHADOW_READ', 'DIRECT']);

const PHASES = [
  ['P0', 'Inventory query/table/cross-plugin and baseline the manifest; no change.'],
  ['P1', 'Integrate the SDK direct path behind the flag; test on real PostgreSQL.'],
  ['P2', 'SHADOW_READ on a test tenant: run direct + gateway, compare row count/hash; no dual-write.'],
  ['P3', 'DIRECT canary on one tenant: monitor errors/latency/audit; cross-tenant check.'],
  ['P4', 'DIRECT for all tenants of the plugin; keep gateway path until QA signs off.'],
  ['P5', 'Remove unused query descriptors/code only after all consumers are off the gateway.'],
];

export async function rolloutCommand(flags) {
  const dir = resolve(flags.dir || process.cwd());
  const manifest = readManifest(dir);
  const mode = String(flags.mode || 'GATEWAY').toUpperCase();
  const checks = preflight(dir, manifest, mode, Boolean(flags.evidence), Boolean(flags.apply));
  const failed = checks.some((item) => item.status === 'FAIL');

  if (flags.json) {
    console.log(JSON.stringify({
      ok: !failed,
      plugin: `${manifest.id}@${manifest.version}`,
      mode,
      order: rolloutPosition(manifest.id),
      checks,
      phases: PHASES,
    }, null, 2));
  } else {
    console.log(`Rollout preflight: ${manifest.id}@${manifest.version} -> ${mode}`);
    console.log(`  ORDER ${rolloutPosition(manifest.id)}`);
    for (const item of checks) {
      console.log(`  ${item.status} ${item.check}${item.message ? `: ${item.message}` : ''}`);
    }
    for (const [phase, description] of PHASES) {
      console.log(`  ${phase} ${description}`);
    }
    console.log('  DIRECT gate: shadow mismatch threshold, cross-tenant 0 leak, credential 0 leak,');
    console.log('    DDL denied, backup proof + restore drill pass, DBA settings APPLIED, no Critical/High.');
    console.log(`  Rollback: set plugin.data.mode=GATEWAY and plugin.data.direct-enabled=false; data stays.`);
  }

  if (failed) {
    process.exitCode = 1;
    return;
  }
  if (!flags.apply) {
    console.log('  DRY-RUN: pass --apply --core-url --tenant --token to call the mode API.');
    return;
  }
  await applyMode(flags, manifest, mode);
}

function preflight(dir, manifest, mode, hasEvidence, apply) {
  const checks = [];
  const valid = validateManifest(manifest, { projectDir: dir });
  const migrationErrors = validateMigrations(manifest.migrations || [], { projectDir: dir });
  const migrations = Array.isArray(manifest.migrations) ? manifest.migrations : [];
  const rollbackCount = migrations.filter((item) => item && item.rollback_file).length;
  const destructiveCount = migrations.filter((item) => item && (item.destructive === true || item.requires_backup === true)).length;
  checks.push({
    status: manifest.schema_version === '2.1' ? 'PASS' : 'FAIL',
    check: 'manifest schema 2.1',
    message: `got ${manifest.schema_version || '2.0'}`,
  });
  checks.push({
    status: valid.length === 0 ? 'PASS' : 'FAIL',
    check: 'manifest contract',
    message: valid.length === 0 ? 'no errors' : valid.join(' | '),
  });
  checks.push({
    status: migrationErrors.length === 0 ? 'PASS' : 'FAIL',
    check: 'migration checksums & rollback',
    message: migrationErrors.length === 0
      ? `${migrations.length} migration(s), ${rollbackCount} rollback(s)${destructiveCount > 0 ? `, ${destructiveCount} require(s) backup proof` : ''}`
      : migrationErrors.join(' | '),
  });
  if (!ROLLOUT_MODES.has(mode)) {
    checks.push({ status: 'FAIL', check: 'mode', message: `${mode} is not GATEWAY/SHADOW_READ/DIRECT` });
  }
  const access = String(manifest.database?.access || 'GATEWAY').toUpperCase();
  checks.push({
    status: access === 'DIRECT' ? 'PASS' : (mode === 'GATEWAY' ? 'PASS' : 'FAIL'),
    check: 'database.access capability',
    message: access,
  });
  checks.push({
    status: Array.isArray(manifest.cross_plugin_reads) ? 'PASS' : 'FAIL',
    check: 'cross_plugin_reads declared',
    message: `${Array.isArray(manifest.cross_plugin_reads) ? manifest.cross_plugin_reads.length : 0} contract(s)`,
  });

  const config = readDataPlaneConfig(dir);
  checks.push({
    status: config.mode === 'GATEWAY' ? 'PASS' : 'FAIL',
    check: 'rollback-safe default mode',
    message: `plugin.data.mode default ${config.mode}`,
  });
  checks.push({
    status: config.directEnabled === 'false' ? 'PASS' : 'FAIL',
    check: 'direct-enabled default false',
    message: config.directEnabled,
  });
  if (mode !== 'GATEWAY') {
    checks.push({
      status: hasEvidence ? 'PASS' : (apply ? 'FAIL' : 'WARN'),
      check: 'rollout evidence file',
      message: hasEvidence ? 'provided to --evidence' : 'required for SHADOW_READ/DIRECT',
    });
  }
  if (config.mode === 'DIRECT' || config.directEnabled === 'true') {
    checks.push({
      status: 'FAIL',
      check: 'DIRECT must not be a repository default',
      message: 'enable per tenant through the mode API after evidence',
    });
  }
  return checks;
}

function readDataPlaneConfig(dir) {
  const file = join(dir, 'src/main/resources/application.properties');
  let mode = 'GATEWAY';
  let directEnabled = 'false';
  if (!existsSync(file)) {
    return { mode, directEnabled };
  }
  for (const line of readFileSync(file, 'utf8').split(/\r?\n/)) {
    const trimmed = line.trim();
    if (trimmed.startsWith('plugin.data.mode=')) {
      mode = defaultOf(trimmed.slice('plugin.data.mode='.length)).toUpperCase();
    } else if (trimmed.startsWith('plugin.data.direct-enabled=')) {
      directEnabled = defaultOf(trimmed.slice('plugin.data.direct-enabled='.length)).toLowerCase();
    }
  }
  return { mode, directEnabled };
}

function defaultOf(value) {
  const match = /^\$\{[^:}]+:([^}]*)\}$/.exec(value.trim());
  return match ? match[1] : value.trim();
}

function rolloutPosition(pluginKey) {
  const index = ROLLOUT_ORDER.indexOf(pluginKey);
  return index < 0 ? `UNKNOWN (${pluginKey})` : `${index + 1}/${ROLLOUT_ORDER.length}`;
}

async function applyMode(flags, manifest, mode) {
  const coreUrl = String(flags.coreUrl || '').replace(/\/+$/, '');
  const tenant = String(flags.tenant || '');
  const token = String(flags.token || process.env.OPENERP_TOKEN || '');
  if (!coreUrl || !tenant || !token) {
    throw new Error('--apply requires --core-url, --tenant and --token (or OPENERP_TOKEN)');
  }
  if (mode !== 'GATEWAY') {
    if (!flags.evidence || !existsSync(flags.evidence)) {
      throw new Error(`${mode} requires an existing --evidence file; refusing to enable without recorded evidence`);
    }
    if (!flags.yes) {
      throw new Error(`${mode} requires --yes after reviewing the evidence and SOL section 8 checklist`);
    }
    const digest = await sha256File(flags.evidence);
    console.log(`  EVIDENCE sha256:${digest} ${flags.evidence}`);
  }
  const path = `/api/v1/platform/plugins/${encodeURIComponent(manifest.id)}`
    + `/tenants/${encodeURIComponent(tenant)}/data-access-mode`;
  const response = await fetch(`${coreUrl}${path}`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/json',
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ mode }),
    signal: AbortSignal.timeout(15000),
  });
  const body = await response.json().catch(() => null);
  console.log(`  MODE API ${response.status} ${body?.code || ''}`);
  if (!response.ok) {
    process.exitCode = 1;
  }
}
