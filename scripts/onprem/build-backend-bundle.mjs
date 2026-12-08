#!/usr/bin/env node
/**
 * Sprint 20 / FEAT-68 (TASK-590, TASK-592): build the production on-premise
 * backend distribution and write onprem-bundle.json with SHA-256 pins.
 *
 * Steps:
 *   1. Build/install Core library JAR.
 *   2. Build/install every plugin library JAR.
 *   3. Run scripts/onprem/check-plugin-jar.mjs on all nine lib JARs.
 *   4. Build deployments/onprem/backend-bundle (Quarkus fast-jar).
 *   5. Assemble plugin manifests + onprem-bundle.json.
 *
 * Usage:
 *   node scripts/onprem/build-backend-bundle.mjs [--skip-build] [--out=<dir>]
 */
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { dirname, join, relative } from 'node:path';

const ROOT = process.cwd();
const PLUGINS = [
  { module: 'catalog', key: 'catalog', artifact: 'plugin-catalog', default: true, locked: true },
  { module: 'organization', key: 'org-structure', artifact: 'plugin-organization', default: true, locked: true },
  { module: 'employee', key: 'employee', artifact: 'plugin-employee', default: true, locked: true },
  { module: 'form', key: 'form', artifact: 'plugin-form', default: true, locked: true },
  { module: 'workflow', key: 'workflow', artifact: 'plugin-workflow', default: true, locked: true },
  { module: 'attendance', key: 'attendance', artifact: 'plugin-attendance', default: true, locked: false },
  { module: 'document-template', key: 'document-template', artifact: 'plugin-document-template', default: true, locked: false },
  { module: 'in-app-notification', key: 'in-app-notification', artifact: 'plugin-in-app-notification', default: true, locked: false },
  { module: 'office-webapp', key: 'office-webapp', artifact: 'plugin-office-webapp', default: true, locked: false },
];
const BUNDLE_VERSION = '1.0.0';
const APP_VERSION = '1.0.0';
const CORE_VERSION = '1.0.0';
const FLYWAY_MAX_VERSION = '10.3.4';
const PLUGIN_ARTIFACT_VERSION = '1.0.0';

const args = process.argv.slice(2);
const skipBuild = args.includes('--skip-build');
const outArg = args.find((arg) => arg.startsWith('--out='));
const outDir = outArg ? outArg.slice('--out='.length) : join(ROOT, 'logs', 'sprint20-onprem');

/**
 * Windows cannot spawn `.cmd` shims (mvn/npm) directly; run them through
 * cmd.exe. Arguments here are repository-relative paths/tags, so quoting is
 * limited to values that actually contain spaces.
 */
function runTool(name, toolArgs, options = {}) {
  if (process.platform === 'win32' && (name === 'mvn' || name === 'npm')) {
    const quoted = toolArgs
      .map((item) => (/[\s"]/.test(item) ? `"${String(item).replace(/"/g, '""')}"` : item))
      .join(' ');
    console.log(`\n==> ${name} ${toolArgs.join(' ')}`);
    const result = spawnSync('cmd.exe', ['/d', '/s', '/c', `${name} ${quoted}`], {
      cwd: ROOT,
      encoding: 'utf8',
      stdio: options.capture ? 'pipe' : 'inherit',
    });
    if (result.status !== 0) {
      if (options.capture) {
        console.error(result.stdout || '');
        console.error(result.stderr || '');
      }
      throw new Error(`${name} exited with ${result.status}`);
    }
    return result;
  }
  return run(name, toolArgs, options);
}

function run(command, commandArgs, options = {}) {
  console.log(`\n==> ${command} ${commandArgs.join(' ')}`);
  const result = spawnSync(command, commandArgs, {
    cwd: ROOT,
    encoding: 'utf8',
    stdio: options.capture ? 'pipe' : 'inherit',
  });
  if (result.status !== 0) {
    if (options.capture) {
      console.error(result.stdout || '');
      console.error(result.stderr || '');
    }
    throw new Error(`${command} exited with ${result.status}`);
  }
  return result;
}

function sha256(file) {
  return createHash('sha256').update(readFileSync(file)).digest('hex');
}

function migrationsHash(manifest) {
  const pairs = (manifest.migrations || [])
    .filter((migration) => migration.file && migration.checksum)
    .map((migration) => `${migration.file}:${migration.checksum}`)
    .sort();
  return createHash('sha256').update(pairs.join('\n'), 'utf8').digest('hex');
}

function libJar(plugin) {
  return join(ROOT, 'plugins', plugin.module, 'target',
    `${plugin.artifact}-${PLUGIN_ARTIFACT_VERSION}-lib.jar`);
}

function pluginManifest(plugin) {
  return JSON.parse(readFileSync(join(ROOT, 'plugins', plugin.module, 'plugin.json'), 'utf8'));
}

if (!skipBuild) {
  runTool('mvn', ['-q', '-f', 'src/backend/pom.xml', 'install', '-DskipTests']);
  runTool('mvn', ['-q', '-f', 'plugins/pom.xml', 'install', '-DskipTests']);
}

const jars = PLUGINS.map(libJar);
for (const jar of jars) {
  if (!existsSync(jar)) {
    throw new Error(`missing plugin library JAR: ${jar} (run without --skip-build)`);
  }
}
run('node', ['scripts/onprem/check-plugin-jar.mjs', ...jars]);

if (!skipBuild) {
  runTool('mvn', ['-q', '-f', 'deployments/onprem/backend-bundle/pom.xml', 'clean', 'package',
    '-DskipTests', '-Dquarkus.package.type=fast-jar']);
}

const distributionDir = join(ROOT, 'deployments/onprem/backend-bundle/target/quarkus-app');

/**
 * BUG-311: the Core library JAR still carries the known development key pair
 * for %dev/%test. The on-prem bundle only ever runs `prod` and must receive its
 * keys from /deploy/secrets/jwt. Strip the dev PEM entries from the composed
 * distribution with the JDK `jar --delete` tool, then run the AC-S20-07 guard
 * which fails on any remaining key or default credential.
 */
function sanitizeDistribution(dir) {
  if (!existsSync(dir)) {
    throw new Error(`missing distribution: ${dir}`);
  }
  const jars = [];
  const collect = (current) => {
    for (const entry of readdirSync(current)) {
      const full = join(current, entry);
      if (statSync(full).isDirectory()) {
        collect(full);
      } else if (entry.endsWith('.jar')) {
        jars.push(full);
      }
    }
  };
  collect(dir);
  for (const jar of jars) {
    const list = spawnSync('jar', ['tf', jar], { encoding: 'utf8' });
    if (list.status !== 0) {
      throw new Error(`jar tf failed for ${jar}: ${list.stderr}`);
    }
    const keys = list.stdout.split(/\r?\n/).filter((name) => /(^|\/)(privateKey|publicKey)\.pem$/i.test(name));
    if (keys.length > 0) {
      const deleted = spawnSync('jar', ['--delete', '--file', jar, ...keys], { encoding: 'utf8' });
      if (deleted.status !== 0) {
        throw new Error(`could not strip dev keys from ${relative(ROOT, jar)}: ${deleted.stderr}`);
      }
      console.log(`sanitize: removed ${keys.length} dev key entr${keys.length === 1 ? 'y' : 'ies'} from ${relative(ROOT, jar)}`);
    }
  }
  run('node', ['scripts/onprem/check-distribution.mjs', dir]);
}

sanitizeDistribution(distributionDir);

mkdirSync(outDir, { recursive: true });
const manifestsDir = join(outDir, 'plugin-manifests');
mkdirSync(manifestsDir, { recursive: true });

const plugins = PLUGINS.map((plugin) => {
  const manifest = pluginManifest(plugin);
  const jar = libJar(plugin);
  const manifestFile = join(ROOT, 'plugins', plugin.module, 'plugin.json');
  const bundledManifest = join(manifestsDir, `${plugin.key}.json`);
  copyFileSync(manifestFile, bundledManifest);
  return {
    key: plugin.key,
    module: plugin.module,
    version: manifest.version,
    core_version_compatibility: manifest.core_version_compatibility,
    distribution: { type: 'IN_PROCESS' },
    default: plugin.default,
    locked: plugin.locked,
    jar: `plugin-${plugin.key}-${manifest.version}-lib.jar`,
    jar_sha256: sha256(jar),
    manifest_sha256: sha256(manifestFile),
    migrations_sha256: migrationsHash(manifest),
    ui_sha256: existsSync(join(ROOT, 'plugins', plugin.module,
      'src/main/resources/META-INF/resources/main.js'))
      ? sha256(join(ROOT, 'plugins', plugin.module, 'src/main/resources/META-INF/resources/main.js'))
      : null,
  };
});

const bundle = {
  bundle_version: BUNDLE_VERSION,
  app_version: APP_VERSION,
  core_version: CORE_VERSION,
  flyway_max_version: FLYWAY_MAX_VERSION,
  created_at: new Date().toISOString(),
  distribution: 'IN_PROCESS',
  plugins,
  images: [],
};
const bundlePath = join(outDir, 'onprem-bundle.json');
writeFileSync(bundlePath, `${JSON.stringify(bundle, null, 2)}\n`, 'utf8');
// The Dockerfile copies the manifest from the module target.
const targetManifest = join(ROOT, 'deployments/onprem/backend-bundle/target/onprem-bundle.json');
mkdirSync(dirname(targetManifest), { recursive: true });
mkdirSync(join(ROOT, 'deployments/onprem/backend-bundle/target/plugin-manifests'), { recursive: true });
copyFileSync(bundlePath, targetManifest);
for (const plugin of PLUGINS) {
  copyFileSync(join(ROOT, 'plugins', plugin.module, 'plugin.json'),
    join(ROOT, 'deployments/onprem/backend-bundle/target/plugin-manifests', `${plugin.key}.json`));
}
console.log(`\nonprem-bundle.json: ${bundlePath}`);
console.log(`plugins=${plugins.length} check-plugin-jar=OK`);
