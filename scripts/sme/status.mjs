#!/usr/bin/env node
/**
 * `npm run sme:status` — show the default 4-service SME stack status.
 *
 * Usage: node scripts/sme/status.mjs [--json] [--help]
 */
import {
  compose,
  configValue,
  CONTAINERS,
  dockerHealth,
  ensureDocker,
  hasHelp,
  log,
  SERVICES,
} from './lib/common.mjs';

const args = process.argv.slice(2);

if (hasHelp(args)) {
  console.log(`Usage: node scripts/sme/status.mjs [options]

Options:
  --json    Print machine-readable status
  --help    Show this help`);
  process.exit(0);
}

function main() {
  ensureDocker();
  const states = {};
  for (const service of SERVICES) {
    states[service] = { container: CONTAINERS[service], ...dockerHealth(CONTAINERS[service]) };
  }

  if (args.includes('--json')) {
    console.log(JSON.stringify({
      services: states,
      urls: {
        web: `http://localhost:${configValue('OPENERP_HTTP_PORT', '8080')}/`,
        backend: `http://localhost:${configValue('OPENERP_BACKEND_PORT', '8088')}/q/health/ready`,
      },
    }, null, 2));
    return;
  }

  compose(['ps'], { allowFailure: true });
  console.log('');
  console.log('Service           Container                  State     Health');
  console.log('----------------  -------------------------  --------  --------');
  for (const service of SERVICES) {
    const state = states[service];
    console.log(
      `${service.padEnd(16)}  ${state.container.padEnd(25)}  ${String(state.status).padEnd(8)}  ${state.health}`,
    );
  }
  console.log('');
  console.log(`Web UI:   http://localhost:${configValue('OPENERP_HTTP_PORT', '8080')}/`);
  console.log(`Backend:  http://localhost:${configValue('OPENERP_BACKEND_PORT', '8088')}/q/health/ready`);
  log('all 4 services healthy: ' + (SERVICES.every((s) => states[s].status === 'running' && states[s].health === 'healthy') ? 'yes' : 'no'));
}

main();
