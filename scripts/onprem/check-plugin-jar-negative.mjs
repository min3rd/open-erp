#!/usr/bin/env node
/**
 * TASK-592 negative proof: a JAR that leaks `application.properties` and a
 * global `quarkus.*` key MUST make check-plugin-jar.mjs exit 1.
 */
import { spawnSync } from 'node:child_process';
import { mkdtempSync, mkdirSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const dir = mkdtempSync(join(tmpdir(), 'openerp-guard-negative-'));
try {
  mkdirSync(join(dir, 'META-INF/openerp/plugin-config'), { recursive: true });
  writeFileSync(join(dir, 'application.properties'), 'quarkus.rest.path=/api/v1/bad\n');
  writeFileSync(join(dir, 'META-INF/openerp/plugin-config/catalog.properties'),
    'quarkus.http.port=8080\nplugin.key=catalog\n');
  const jar = join(dir, 'bad-plugin.jar');
  const created = spawnSync('jar', ['cf', jar, '-C', dir, '.'], { encoding: 'utf8' });
  if (created.status !== 0) {
    console.error(created.stderr || created.stdout);
    process.exit(2);
  }
  const checked = spawnSync('node', ['scripts/onprem/check-plugin-jar.mjs', jar],
    { encoding: 'utf8' });
  process.stdout.write(checked.stdout || '');
  process.stdout.write(checked.stderr || '');
  if (checked.status === 1) {
    console.log('negative check: PASS (guard rejected the leaked JAR)');
    process.exit(0);
  }
  console.error(`negative check: FAIL (guard exit ${checked.status}, expected 1)`);
  process.exit(1);
} finally {
  rmSync(dir, { recursive: true, force: true });
}
