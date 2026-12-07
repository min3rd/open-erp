#!/usr/bin/env node
/**
 * Sprint 19 / G4 (TASK-564): converge outbox/DLQ topic retention.
 *
 * Kafka retention is broker-side configuration, not application code. This
 * operator script creates the topics when missing and always alters the three
 * reviewed settings, then verifies them via `kafka-configs --describe`.
 *
 * Usage:
 *   node scripts/ops/kafka-topic-provision.mjs [--bootstrap host:port]
 *
 * Environment:
 *   KAFKA_CONTAINER   docker container running Kafka (default openerp-kafka)
 *   KAFKA_BOOTSTRAP   broker address as seen inside the container (localhost:9092)
 *
 * Retention defaults mirror application.properties (`openerp.outbox.topic.*`
 * and `openerp.outbox.dlq-topic.*`).
 */
import { spawnSync } from 'node:child_process';

const CONTAINER = process.env.KAFKA_CONTAINER || 'openerp-kafka';
const BOOTSTRAP = process.env.KAFKA_BOOTSTRAP || 'localhost:9092';
const args = process.argv.slice(2);

function flag(name, fallback) {
  const index = args.indexOf(`--${name}`);
  return index >= 0 && args[index + 1] && !args[index + 1].startsWith('--')
    ? args[index + 1]
    : fallback;
}

const topics = [
  {
    topic: flag('topic', 'openerp.events'),
    retentionMs: flag('retention-ms', '604800000'),
    retentionBytes: flag('retention-bytes', '10737418240'),
  },
  {
    topic: flag('dlq-topic', 'openerp.events.dlq'),
    retentionMs: flag('dlq-retention-ms', '2592000000'),
    retentionBytes: flag('dlq-retention-bytes', '5368709120'),
  },
];

function run(toolArgs) {
  const result = spawnSync('docker', ['exec', CONTAINER, ...toolArgs], { encoding: 'utf8' });
  if (result.error) {
    fail(`cannot run docker exec: ${result.error.message}`);
  }
  if (result.status !== 0) {
    fail(`${toolArgs.slice(0, 2).join(' ')} failed: ${(result.stderr || result.stdout || '').trim()}`);
  }
  return result.stdout || '';
}

function fail(message) {
  console.error(`[kafka-topics] ${message}`);
  process.exit(1);
}

for (const entry of topics) {
  const config = `retention.ms=${entry.retentionMs},retention.bytes=${entry.retentionBytes},cleanup.policy=delete`;
  run([
    'kafka-topics',
    '--bootstrap-server', BOOTSTRAP,
    '--create', '--if-not-exists',
    '--topic', entry.topic,
    '--partitions', '1',
    '--replication-factor', '1',
    '--config', `retention.ms=${entry.retentionMs}`,
    '--config', `retention.bytes=${entry.retentionBytes}`,
    '--config', 'cleanup.policy=delete',
  ]);
  // --create --if-not-exists does not update an existing topic; kafka-configs
  // --alter is idempotent and accepts the comma-separated key=value list.
  run([
    'kafka-configs',
    '--bootstrap-server', BOOTSTRAP,
    '--alter',
    '--entity-type', 'topics',
    '--entity-name', entry.topic,
    '--add-config', config,
  ]);
  const describe = run([
    'kafka-configs',
    '--bootstrap-server', BOOTSTRAP,
    '--describe',
    '--entity-type', 'topics',
    '--entity-name', entry.topic,
  ]);
  console.log(`[kafka-topics] ${entry.topic}: ${describe.trim()}`);
  for (const expected of [
    `retention.ms=${entry.retentionMs}`,
    `retention.bytes=${entry.retentionBytes}`,
    'cleanup.policy=delete',
  ]) {
    if (!describe.includes(expected)) {
      fail(`${entry.topic} does not expose ${expected}`);
    }
  }
  const details = run([
    'kafka-topics',
    '--bootstrap-server', BOOTSTRAP,
    '--describe',
    '--topic', entry.topic,
  ]);
  console.log(`[kafka-topics] ${details.trim()}`);
}

console.log('[kafka-topics] retention configuration converged and verified');
