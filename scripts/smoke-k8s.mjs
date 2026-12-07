#!/usr/bin/env node
/**
 * Sprint 19 K8s/OCI smoke runner (TASK-574 / AC-S19-30).
 *
 * Modes:
 *   --dry-run      Render/validate manifests only. Never claims a deploy PASS.
 *   --registry-only Build/push/pull images against a real OCI registry.
 *   --cluster      Deploy the smoke stack and wait for the probe Job.
 *
 * The script never uses the Quarkus `%test` profile and never enables the
 * `noop` plugin deployer/image builder. Missing infrastructure is reported as
 * BLOCKED, not PASS.
 */
import { spawnSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const SMOKE_DIR = join(ROOT, 'deployments/k8s/smoke');
const MANIFEST_FILES = [
  'namespace.yaml',
  'postgres.yaml',
  'redis.yaml',
  'backend.yaml',
  'web.yaml',
  'smoke-job.yaml',
];
const SECRET_NAME = 'openerp-smoke-secrets';

const options = {
  mode: 'dry-run',
  namespace: process.env.SMOKE_NAMESPACE || 'openerp-smoke',
  backendImage: process.env.SMOKE_BACKEND_IMAGE || 'openerp-backend:smoke',
  webImage: process.env.SMOKE_WEB_IMAGE || 'openerp-web:smoke',
  registry: process.env.SMOKE_REGISTRY || '',
  tag: process.env.SMOKE_TAG || 's19-smoke',
  build: false,
  push: false,
  skipBuild: false,
  createKindCluster: false,
  skipKindLoad: false,
  kindCluster: process.env.SMOKE_KIND_CLUSTER || '',
  keep: false,
  timeoutSeconds: Number(process.env.SMOKE_TIMEOUT_SECONDS || 600),
  requireCluster: false,
  help: false,
};

function parseArgs(argv) {
  for (let index = 0; index < argv.length; index += 1) {
    const argument = argv[index];
    const equalsIndex = argument.indexOf('=');
    const flag = equalsIndex === -1 ? argument : argument.slice(0, equalsIndex);
    const inlineValue = equalsIndex === -1 ? undefined : argument.slice(equalsIndex + 1);
    const readValue = () => {
      if (inlineValue !== undefined) {
        return inlineValue;
      }
      index += 1;
      if (index >= argv.length) {
        fail(`Missing value for ${flag}`);
      }
      return argv[index];
    };

    switch (flag) {
      case '--dry-run':
        options.mode = 'dry-run';
        break;
      case '--registry-only':
        options.mode = 'registry';
        break;
      case '--cluster':
        options.mode = 'cluster';
        break;
      case '--build':
        options.build = true;
        break;
      case '--skip-build':
        options.skipBuild = true;
        break;
      case '--push':
        options.push = true;
        break;
      case '--create-kind-cluster':
        options.createKindCluster = true;
        break;
      case '--skip-kind-load':
        options.skipKindLoad = true;
        break;
      case '--keep':
        options.keep = true;
        break;
      case '--require-cluster':
        options.requireCluster = true;
        break;
      case '--namespace':
        options.namespace = readValue();
        break;
      case '--backend-image':
        options.backendImage = readValue();
        break;
      case '--web-image':
        options.webImage = readValue();
        break;
      case '--registry':
        options.registry = readValue();
        break;
      case '--tag':
        options.tag = readValue();
        break;
      case '--kind-cluster':
        options.kindCluster = readValue();
        break;
      case '--timeout':
        options.timeoutSeconds = Number(readValue());
        break;
      case '--help':
      case '-h':
        options.help = true;
        break;
      default:
        fail(`Unknown argument: ${argument}. Use --help.`);
    }
  }

  if (!Number.isFinite(options.timeoutSeconds) || options.timeoutSeconds < 30) {
    fail('--timeout must be a number >= 30 seconds');
  }
  if (options.build && options.skipBuild) {
    fail('--build and --skip-build are mutually exclusive');
  }
}

function help() {
  console.log(`Sprint 19 K8s/OCI smoke runner

Usage:
  node scripts/smoke-k8s.mjs [options]

Modes:
  --dry-run                 Render and validate manifests (default)
  --registry-only           Push/pull images against --registry
  --cluster                 Deploy smoke stack to the current cluster

Options:
  --build                   Build backend and web smoke images
  --skip-build              Do not build; use existing images
  --push                    Push target images to --registry
  --registry <host[:port]>  OCI registry prefix (for example localhost:5001)
  --tag <tag>               Image tag (default: s19-smoke)
  --backend-image <ref>     Backend image when no registry is used
  --web-image <ref>         Web image when no registry is used
  --create-kind-cluster     Create a kind cluster when none is reachable
  --kind-cluster <name>     kind cluster name for image loading
  --skip-kind-load          Do not run kind load docker-image
  --namespace <name>        Smoke namespace (default: openerp-smoke)
  --timeout <seconds>       Rollout/probe timeout (default: 600)
  --keep                    Keep namespace and kind cluster after the run
  --require-cluster         Exit 2 when a cluster is required but unavailable
  -h, --help                Show this help

Environment:
  SMOKE_REGISTRY, SMOKE_TAG, SMOKE_BACKEND_IMAGE, SMOKE_WEB_IMAGE,
  SMOKE_NAMESPACE, SMOKE_KIND_CLUSTER, SMOKE_TIMEOUT_SECONDS,
  SMOKE_POSTGRES_PASSWORD, SMOKE_REDIS_PASSWORD, SMOKE_AES_KEY

Notes:
  - The script creates ${SECRET_NAME} with random values unless the
    SMOKE_* password variables are supplied. Secrets are never logged.
  - Missing cluster/kind/registry produces BLOCKED, never PASS.
`);
}

function fail(message) {
  console.error(`[smoke-k8s] FAIL: ${message}`);
  process.exit(1);
}

function blocked(message) {
  console.error(`[smoke-k8s] RESULT: BLOCKED - ${message}`);
  console.error('[smoke-k8s] No PASS is claimed for the blocked part.');
  process.exit(options.requireCluster || options.mode === 'cluster' ? 2 : 0);
}

function hasCommand(command) {
  const args = command === 'kubectl' ? ['version', '--client=true'] : ['--version'];
  const result = spawnSync(command, args, { stdio: 'ignore', windowsHide: true });
  return !result.error && result.status === 0;
}

function run(command, args, settings = {}) {
  const {
    cwd = ROOT,
    timeout = 0,
    input,
    inherit = false,
    allowFailure = false,
  } = settings;

  const result = spawnSync(command, args, {
    cwd,
    input,
    encoding: 'utf8',
    timeout: timeout || undefined,
    windowsHide: true,
    stdio: inherit ? 'inherit' : ['pipe', 'pipe', 'pipe'],
  });

  if (result.error) {
    if (allowFailure) {
      return { status: 1, stdout: '', stderr: result.error.message };
    }
    throw new Error(`Unable to run ${command}: ${result.error.message}`);
  }

  const status = result.status ?? 1;
  const stdout = result.stdout?.toString() ?? '';
  const stderr = result.stderr?.toString() ?? '';

  if (status !== 0 && !allowFailure) {
    const detail = inherit ? '' : `\n${stderr.trim()}`;
    throw new Error(`${command} ${args.join(' ')} exited with ${status}${detail}`);
  }

  return { status, stdout, stderr };
}

function step(message) {
  console.log(`[smoke-k8s] ${message}`);
}

function finalImages() {
  if (options.registry) {
    const registry = options.registry.replace(/\/+$/, '');
    return {
      backend: `${registry}/openerp-backend:${options.tag}`,
      web: `${registry}/openerp-web:${options.tag}`,
    };
  }
  return {
    backend: options.backendImage,
    web: options.webImage,
  };
}

function sourceImages() {
  return {
    backend: options.backendImage,
    web: options.webImage,
  };
}

function ensureDocker() {
  if (!hasCommand('docker')) {
    throw new Error('docker is required for image build/push/pull/kind load');
  }
}

function imageExists(image) {
  ensureDocker();
  return run('docker', ['image', 'inspect', image], { allowFailure: true }).status === 0;
}

function buildImages(images) {
  ensureDocker();
  const jwtPrivateKey = join(ROOT, 'src/backend/src/main/resources/privateKey.pem');
  const jwtPublicKey = join(ROOT, 'src/backend/src/main/resources/publicKey.pem');
  if (!existsSync(jwtPrivateKey) || !existsSync(jwtPublicKey)) {
    throw new Error(
      'JWT key pair is missing in src/backend/src/main/resources. Run "npm run keys:jwt" before --build.',
    );
  }
  step(`Building backend image ${images.backend}`);
  run('docker', ['build', '-f', 'src/backend/Dockerfile', '-t', images.backend, 'src/backend'], { inherit: true });
  step(`Building web image ${images.web}`);
  run(
    'docker',
    ['build', '-f', 'deployments/k8s/smoke/images/Dockerfile.web', '-t', images.web, '.'],
    { inherit: true },
  );
}

function pushImages(images) {
  ensureDocker();
  if (!options.registry) {
    throw new Error('--push requires --registry');
  }
  for (const image of [images.backend, images.web]) {
    step(`Pushing ${image}`);
    run('docker', ['push', image], { inherit: true });
    step(`Verifying pull of ${image}`);
    run('docker', ['pull', image], { inherit: true });
  }
}

function registryHost(registry) {
  return registry
    .replace(/^https?:\/\//, '')
    .replace(/\/+$/, '')
    .split('/')[0];
}

async function registryReachable(registry) {
  const host = registryHost(registry);
  const scheme = process.env.SMOKE_REGISTRY_SCHEME || (host.includes('localhost') || host.includes('127.0.0.1') ? 'http' : 'https');
  try {
    const response = await fetch(`${scheme}://${host}/v2/`, { signal: AbortSignal.timeout(5_000) });
    return response.status === 200 || response.status === 401;
  } catch {
    return false;
  }
}

function validateRenderedYaml(rendered, images) {
  const documents = rendered
    .split(/^---\s*$/m)
    .map((document) => document.trim())
    .filter(Boolean);

  if (documents.length < 8) {
    throw new Error(`rendered manifest contains only ${documents.length} documents`);
  }

  const kinds = new Set();
  for (const document of documents) {
    if (!/^apiVersion:\s*\S+/m.test(document)) {
      throw new Error('rendered document is missing apiVersion');
    }
    if (!/^kind:\s*\S+/m.test(document)) {
      throw new Error('rendered document is missing kind');
    }
    if (!/^metadata:\s*$/m.test(document) || !/^\s{2}name:\s*\S+/m.test(document)) {
      throw new Error('rendered document is missing metadata.name');
    }
    kinds.add(document.match(/^kind:\s*(\S+)/m)[1]);
  }

  for (const required of ['Namespace', 'Deployment', 'Service', 'Job']) {
    if (!kinds.has(required)) {
      throw new Error(`rendered manifest is missing kind ${required}`);
    }
  }

  if (!rendered.includes(`image: ${images.backend}`)) {
    throw new Error(`rendered manifest is missing backend image ${images.backend}`);
  }
  if (!rendered.includes(`image: ${images.web}`)) {
    throw new Error(`rendered manifest is missing web image ${images.web}`);
  }

  return {
    count: documents.length,
    kinds: [...kinds].sort(),
  };
}

function renderManifests(images) {
  let rendered;
  if (hasCommand('kubectl')) {
    const result = run('kubectl', ['kustomize', SMOKE_DIR], { allowFailure: true });
    if (result.status !== 0) {
      throw new Error(`kubectl kustomize failed:\n${result.stderr.trim()}`);
    }
    rendered = result.stdout;
  } else {
    console.warn('[smoke-k8s] kubectl not found; concatenating raw files without namespace transform.');
    rendered = MANIFEST_FILES.map((file) => readFileSync(join(SMOKE_DIR, file), 'utf8')).join('\n---\n');
  }

  rendered = rendered
    .replaceAll('image: openerp-backend:smoke', `image: ${images.backend}`)
    .replaceAll('image: openerp-web:smoke', `image: ${images.web}`);

  const summary = validateRenderedYaml(rendered, images);
  step(`Manifest validation: ${summary.count} objects (${summary.kinds.join(', ')})`);
  return rendered;
}

function clusterReachable() {
  const context = run('kubectl', ['config', 'current-context'], { allowFailure: true, timeout: 10_000 });
  if (context.status !== 0 || !context.stdout.trim()) {
    return false;
  }
  const version = run('kubectl', ['version', '--request-timeout=5s', '-o', 'json'], {
    allowFailure: true,
    timeout: 10_000,
  });
  return version.status === 0 && version.stdout.includes('serverVersion');
}

function currentKindCluster() {
  if (options.kindCluster) {
    return options.kindCluster;
  }
  const context = run('kubectl', ['config', 'current-context'], { allowFailure: true });
  const value = context.stdout.trim();
  return value.startsWith('kind-') ? value.slice('kind-'.length) : '';
}

function ensureCluster() {
  if (!hasCommand('kubectl')) {
    blocked('kubectl is not installed');
  }

  if (clusterReachable()) {
    return { created: false, kindCluster: currentKindCluster() };
  }

  if (!options.createKindCluster) {
    blocked(
      'no reachable Kubernetes cluster. Configure kubeconfig or pass --create-kind-cluster.',
    );
  }

  if (!hasCommand('kind')) {
    blocked('no reachable cluster and kind is not installed');
  }

  const clusterName = options.kindCluster || 'openerp-smoke';
  step(`Creating kind cluster ${clusterName}`);
  run('kind', ['create', 'cluster', '--name', clusterName, '--wait', '180s'], { inherit: true });

  if (!clusterReachable()) {
    run('kind', ['delete', 'cluster', '--name', clusterName], { allowFailure: true, inherit: true });
    blocked(`kind cluster ${clusterName} was created but kubectl cannot reach it`);
  }

  return { created: true, kindCluster: clusterName };
}

function ensureImagesForCluster(images, kindCluster) {
  if (options.build) {
    buildImages(images);
  }

  if (options.push) {
    pushImages(images);
  }

  if (options.skipKindLoad) {
    return;
  }

  if (!kindCluster) {
    step('Current cluster is not kind; images must be pullable by the cluster.');
    if (!options.registry && !imageExists(images.backend)) {
      throw new Error(`backend image ${images.backend} does not exist locally and no --registry was provided`);
    }
    if (!options.registry && !imageExists(images.web)) {
      throw new Error(`web image ${images.web} does not exist locally and no --registry was provided`);
    }
    return;
  }

  ensureDocker();
  for (const image of [images.backend, images.web]) {
    if (!imageExists(image)) {
      if (!options.registry) {
        throw new Error(`image ${image} does not exist locally. Build it or pass --registry.`);
      }
      step(`Pulling ${image} for kind load`);
      run('docker', ['pull', image], { inherit: true });
    }
  }

  step(`Loading images into kind cluster ${kindCluster}`);
  run(
    'kind',
    ['load', 'docker-image', images.backend, images.web, '--name', kindCluster],
    { inherit: true },
  );
}

function createNamespaceAndSecret() {
  step(`Ensuring namespace ${options.namespace}`);
  const namespaceYaml = run('kubectl', [
    'create',
    'namespace',
    options.namespace,
    '--dry-run=client',
    '-o',
    'yaml',
  ]).stdout;
  run('kubectl', ['apply', '-f', '-'], { input: namespaceYaml });

  const postgresPassword = process.env.SMOKE_POSTGRES_PASSWORD || randomBytes(24).toString('hex');
  const redisPassword = process.env.SMOKE_REDIS_PASSWORD || randomBytes(24).toString('hex');
  const aesKey = process.env.SMOKE_AES_KEY || randomBytes(32).toString('base64');

  // The Secret is applied through stdin so generated values never appear in
  // process arguments or logs. JSON strings are valid YAML scalars.
  const yamlString = (value) => JSON.stringify(value);
  const secretManifest = [
    'apiVersion: v1',
    'kind: Secret',
    'metadata:',
    `  name: ${SECRET_NAME}`,
    `  namespace: ${options.namespace}`,
    'type: Opaque',
    'stringData:',
    `  postgres-password: ${yamlString(postgresPassword)}`,
    `  redis-password: ${yamlString(redisPassword)}`,
    `  aes-key: ${yamlString(aesKey)}`,
    '',
  ].join('\n');

  step(`Ensuring smoke Secret ${SECRET_NAME} (values not logged)`);
  run('kubectl', ['apply', '-f', '-'], { input: secretManifest });
}

function waitForRollout(kind, name) {
  step(`Waiting for ${kind}/${name}`);
  run(
    'kubectl',
    [
      'rollout',
      'status',
      `${kind}/${name}`,
      '-n',
      options.namespace,
      `--timeout=${options.timeoutSeconds}s`,
    ],
    { timeout: (options.timeoutSeconds + 30) * 1_000 },
  );
}

function runClusterSmoke(rendered) {
  const tempDir = mkdtempSync(join(tmpdir(), 'openerp-s19-smoke-'));
  const manifestPath = join(tempDir, 'smoke.yaml');
  writeFileSync(manifestPath, rendered, 'utf8');

  try {
    createNamespaceAndSecret();

    step('Applying smoke manifests');
    run('kubectl', ['apply', '-n', options.namespace, '-f', manifestPath], { inherit: true });

    waitForRollout('deployment', 'openerp-smoke-postgres');
    waitForRollout('deployment', 'openerp-smoke-redis');
    waitForRollout('deployment', 'openerp-backend');
    waitForRollout('deployment', 'openerp-web');

    step('Waiting for smoke probe Job');
    const jobWait = run(
      'kubectl',
      [
        'wait',
        '--for=condition=complete',
        'job/openerp-smoke-probe',
        '-n',
        options.namespace,
        `--timeout=${options.timeoutSeconds}s`,
      ],
      { allowFailure: true, timeout: (options.timeoutSeconds + 30) * 1_000 },
    );

    const logs = run(
      'kubectl',
      ['logs', 'job/openerp-smoke-probe', '-n', options.namespace, '--tail=200'],
      { allowFailure: true },
    );
    if (logs.stdout.trim()) {
      console.log(logs.stdout.trim());
    }

    if (jobWait.status !== 0) {
      const pods = run(
        'kubectl',
        ['get', 'pods', '-n', options.namespace, '-o', 'wide'],
        { allowFailure: true },
      );
      if (pods.stdout.trim()) {
        console.error(pods.stdout.trim());
      }
      throw new Error('smoke probe Job did not complete');
    }

    const pods = run(
      'kubectl',
      ['get', 'pods', '-n', options.namespace, '-o', 'wide'],
      { allowFailure: true },
    );
    if (pods.stdout.trim()) {
      console.log(pods.stdout.trim());
    }

    console.log(`[smoke-k8s] RESULT: PASS - cluster smoke completed in namespace ${options.namespace}`);
  } finally {
    rmSync(tempDir, { recursive: true, force: true });
  }
}

function cleanup(createdKindCluster, kindCluster) {
  if (options.keep) {
    console.log(`[smoke-k8s] Keeping namespace ${options.namespace} and cluster state (--keep).`);
    return;
  }

  step(`Deleting namespace ${options.namespace}`);
  run(
    'kubectl',
    ['delete', 'namespace', options.namespace, '--ignore-not-found', '--wait=false'],
    { allowFailure: true },
  );

  if (createdKindCluster && kindCluster) {
    step(`Deleting kind cluster ${kindCluster}`);
    run('kind', ['delete', 'cluster', '--name', kindCluster], { allowFailure: true, inherit: true });
  }
}

async function dryRun() {
  const images = finalImages();
  const rendered = renderManifests(images);

  if (options.requireCluster) {
    blocked('--require-cluster was requested but the script ran in dry-run mode');
  }

  if (hasCommand('kubectl') && clusterReachable()) {
    console.log('[smoke-k8s] A cluster is reachable; pass --cluster to run deploy/health smoke.');
  } else {
    console.log('[smoke-k8s] Kubernetes cluster is not configured.');
  }
  console.log('[smoke-k8s] Rendered images:');
  console.log(`  backend: ${images.backend}`);
  console.log(`  web:     ${images.web}`);
  console.log(
    `[smoke-k8s] RESULT: BLOCKED - manifest validation only; no K8s deploy/health smoke executed (${rendered.length} bytes rendered).`,
  );
  console.log('[smoke-k8s] No PASS is claimed for the blocked part.');
}

async function registryOnly() {
  if (!options.registry) {
    fail('--registry-only requires --registry');
  }
  ensureDocker();

  if (!(await registryReachable(options.registry))) {
    fail(`OCI registry ${options.registry} is not reachable from this host`);
  }

  const target = finalImages();
  const source = sourceImages();

  if (options.build) {
    buildImages(target);
  } else {
    for (const [label, image] of [['backend', source.backend], ['web', source.web]]) {
      if (!imageExists(image)) {
        fail(`${label} source image ${image} does not exist locally. Build it or pass --build.`);
      }
    }
    if (source.backend !== target.backend) {
      step(`Tagging ${source.backend} -> ${target.backend}`);
      run('docker', ['tag', source.backend, target.backend]);
    }
    if (source.web !== target.web) {
      step(`Tagging ${source.web} -> ${target.web}`);
      run('docker', ['tag', source.web, target.web]);
    }
  }

  for (const image of [target.backend, target.web]) {
    step(`Pushing ${image}`);
    run('docker', ['push', image], { inherit: true });
    step(`Pulling ${image} back from the registry`);
    run('docker', ['pull', image], { inherit: true });
  }

  console.log('[smoke-k8s] RESULT: PARTIAL PASS - OCI push/pull verified against a real registry.');
  console.log('[smoke-k8s] Kubernetes deploy/health smoke was NOT executed.');
  if (options.requireCluster) {
    process.exit(2);
  }
}

async function clusterMode() {
  const cluster = ensureCluster();
  const images = finalImages();

  try {
    ensureImagesForCluster(images, cluster.kindCluster);
    const rendered = renderManifests(images);
    runClusterSmoke(rendered);
  } finally {
    cleanup(cluster.created, cluster.kindCluster);
  }
}

async function main() {
  parseArgs(process.argv.slice(2));

  if (options.help) {
    help();
    return;
  }

  if (!existsSync(join(SMOKE_DIR, 'kustomization.yaml'))) {
    fail(`missing ${join(SMOKE_DIR, 'kustomization.yaml')}`);
  }

  if (options.mode === 'registry') {
    await registryOnly();
    return;
  }

  if (options.mode === 'cluster') {
    await clusterMode();
    return;
  }

  await dryRun();
}

main().catch((error) => {
  console.error(`[smoke-k8s] FAIL: ${error instanceof Error ? error.message : String(error)}`);
  process.exit(1);
});
